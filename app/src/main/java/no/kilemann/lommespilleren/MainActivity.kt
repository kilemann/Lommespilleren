package no.kilemann.lommespilleren

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.animation.LinearInterpolator
import android.widget.SeekBar
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlin.random.Random

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("lommespilleren", MODE_PRIVATE) }
    private val ui = Handler(Looper.getMainLooper())
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var loading = false
    private val voice by lazy { Voice(this) }
    private lateinit var logView: TextView
    private var logOpen = false
    private var dragging = false
    private val reels = ArrayList<ObjectAnimator>()
    private lateinit var seek: SeekBar
    private val tick = object : Runnable {
        private var n = 0
        override fun run() {
            renderPosition()
            if (logOpen && n++ % 4 == 0) renderLog()
            ui.postDelayed(this, 500)
        }
    }

    private lateinit var title: TextView
    private lateinit var sub: TextView
    private lateinit var folder: TextView
    private lateinit var status: TextView
    private lateinit var play: ImageButton
    private lateinit var shuffle: TextView

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        // Android 15+ tegner appen helt ut til kantene: gi plass til statuslinja og navigasjonslinja (0.1.1)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById<View>(R.id.root)) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }
        title = findViewById(R.id.title)
        sub = findViewById(R.id.sub)
        folder = findViewById(R.id.folder)
        status = findViewById(R.id.status)
        play = findViewById(R.id.play)
        shuffle = findViewById(R.id.shuffle)
        logView = findViewById(R.id.log)
        seek = findViewById(R.id.seek)
        for (id in intArrayOf(R.id.reelL, R.id.reelR)) {
            reels += ObjectAnimator.ofFloat(findViewById<View>(id), View.ROTATION, 0f, -360f).apply {
                duration = 2600; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
            }
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) { if (fromUser) findViewById<TextView>(R.id.cur).text = Tracks.time(p.toLong()) }
            override fun onStartTrackingTouch(sb: SeekBar) { dragging = true }
            override fun onStopTrackingTouch(sb: SeekBar) { dragging = false; controller?.seekTo(sb.progress.toLong()) }
        })
        findViewById<TextView>(R.id.logHeader).setOnClickListener {
            logOpen = !logOpen
            findViewById<View>(R.id.logBox).visibility = if (logOpen) View.VISIBLE else View.GONE
            renderLog()
        }
        findViewById<TextView>(R.id.voiceOn).setOnClickListener { Prefs.setVoice(this, !Prefs.voice(this)); render() }
        findViewById<TextView>(R.id.voiceTest).setOnClickListener { voice.say("resume", force = true) }
        findViewById<TextView>(R.id.copyLog).setOnClickListener { copyLog() }
        findViewById<TextView>(R.id.clearLog).setOnClickListener { EventLog.clear(this); renderLog() }
        findViewById<TextView>(R.id.ver).text = "v" + BuildConfig.VERSION_NAME
        findViewById<TextView>(R.id.info).setOnClickListener { showInfo() }
        findViewById<TextView>(R.id.pick).setOnClickListener { pickFolder() }
        play.setOnClickListener { togglePlay() }
        findViewById<ImageButton>(R.id.next).setOnClickListener { controller?.seekToNextMediaItem() }
        findViewById<ImageButton>(R.id.prev).setOnClickListener { controller?.seekToPrevious() }
        shuffle.setOnClickListener {
            val on = !prefs.getBoolean(KEY_SHUFFLE, true)
            prefs.edit().putBoolean(KEY_SHUFFLE, on).apply()
            controller?.shuffleModeEnabled = on
            render()
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_NOTIF)
        render()
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val hints = Bundle().apply { putBoolean(HINT_APP, true) }   // tjenesten skiller appens knapper fra headsettet
        val f = MediaController.Builder(this, token).setConnectionHints(hints).buildAsync()
        future = f
        f.addListener({
            val c = try { f.get() } catch (e: Exception) { null } ?: return@addListener
            controller = c
            c.addListener(listener)
            if (c.mediaItemCount == 0) loadSavedFolder()
            render()
        }, ContextCompat.getMainExecutor(this))
        ui.post(tick)
    }

    override fun onStop() {
        ui.removeCallbacks(tick)
        controller?.removeListener(listener)
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
        super.onStop()
    }

    /* ---------- mappe ---------- */
    private fun pickFolder() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
        startActivityForResult(i, REQ_TREE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_TREE || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        // Bare én mappe huskes: gi slipp på den forrige
        contentResolver.persistedUriPermissions.filter { it.uri != uri }.forEach {
            try { contentResolver.releasePersistableUriPermission(it.uri, flags) } catch (_: Exception) {}
        }
        contentResolver.takePersistableUriPermission(uri, flags)
        prefs.edit().putString(KEY_FOLDER, uri.toString()).apply()
        loadFolder(uri, autoplay = false)
    }

    private fun loadSavedFolder() {
        val s = prefs.getString(KEY_FOLDER, null) ?: return
        val uri = Uri.parse(s)
        if (contentResolver.persistedUriPermissions.none { it.uri == uri && it.isReadPermission }) {
            status.text = getString(R.string.folder_lost)
            return
        }
        loadFolder(uri, autoplay = false)
    }

    private fun loadFolder(uri: Uri, autoplay: Boolean) {
        if (loading) return
        loading = true
        status.text = getString(R.string.reading)
        Thread {
            val tracks = try { FolderScan.scan(contentResolver, uri) } catch (e: Exception) { null }
            ui.post {
                loading = false
                val c = controller
                when {
                    tracks == null -> status.text = getString(R.string.read_failed)
                    tracks.isEmpty() -> status.text = getString(R.string.no_songs)
                    c == null -> status.text = ""
                    else -> {
                        val name = FolderScan.folderName(uri)
                        prefs.edit().putString(KEY_FOLDER_NAME, name).putInt(KEY_COUNT, tracks.size).apply()
                        EventLog.add(this, "Mappe valgt: $name (${tracks.size} sanger)")
                        val shuffleOn = prefs.getBoolean(KEY_SHUFFLE, true)
                        val start = if (shuffleOn) Random.nextInt(tracks.size) else 0
                        c.setMediaItems(tracks.map { toItem(it, name) }, start, 0L)
                        c.shuffleModeEnabled = shuffleOn
                        c.repeatMode = Player.REPEAT_MODE_ALL
                        c.prepare()
                        if (autoplay) c.play()
                        status.text = ""
                    }
                }
                render()
            }
        }.start()
    }

    private fun toItem(t: Track, folderName: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(t.uri)
            .setUri(t.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setArtist(if (t.folder.isEmpty()) folderName else "$folderName/${t.folder}")
                    .build()
            )
            .build()

    /* ---------- avspilling ---------- */
    private fun togglePlay() {
        val c = controller ?: return
        if (c.mediaItemCount == 0) { pickFolder(); return }
        if (c.isPlaying) c.pause() else { if (c.playbackState == Player.STATE_IDLE) c.prepare(); c.play() }
    }

    private fun render() {
        val c = controller
        val name = prefs.getString(KEY_FOLDER_NAME, null)
        val count = prefs.getInt(KEY_COUNT, 0)
        folder.text = if (name == null) getString(R.string.no_folder) else getString(R.string.folder_info, name, count)
        findViewById<TextView>(R.id.pick).text = if (name == null) getString(R.string.pick) else "📁  " + getString(R.string.folder_info, name, count)
        val md = c?.mediaMetadata
        title.text = md?.title ?: getString(R.string.no_song)
        sub.text = md?.artist ?: ""
        play.setImageResource(if (c?.isPlaying == true) R.drawable.ic_pause else R.drawable.ic_play)
        val on = prefs.getBoolean(KEY_SHUFFLE, true)
        shuffle.text = getString(if (on) R.string.shuffle_on else R.string.shuffle_off)
        shuffle.setTextColor(getColor(if (on) R.color.accent else R.color.muted))
        val spinning = c?.isPlaying == true
        for (a in reels) when {
            spinning && !a.isStarted -> a.start()
            spinning && a.isPaused -> a.resume()
            !spinning && a.isRunning -> a.pause()
        }
        renderPosition()
        findViewById<TextView>(R.id.voiceOn).text = getString(if (Prefs.voice(this)) R.string.voice_on else R.string.voice_off)
    }

    private fun renderPosition() {
        val c = controller ?: return
        val dur = c.duration.takeIf { it > 0 } ?: 0L
        val pos = c.currentPosition.coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
        if (!dragging) {
            seek.max = dur.toInt().coerceAtLeast(1)
            seek.progress = pos.toInt()
            findViewById<TextView>(R.id.cur).text = Tracks.time(pos)
        }
        findViewById<TextView>(R.id.dur).text = Tracks.time(dur)
    }

    private fun renderLog() {
        val lines = EventLog.read(this)
        findViewById<TextView>(R.id.logHeader).text = (if (logOpen) "▾  " else "▸  ") + getString(R.string.log_head) + "  (${lines.size})"
        if (!logOpen) return
        logView.text = if (lines.isEmpty()) getString(R.string.log_empty) else lines.asReversed().joinToString("\n")
    }

    private fun copyLog() {
        val text = EventLog.copyText(BuildConfig.VERSION_NAME, EventLog.read(this))
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Lommespilleren logg", text))
        val b = findViewById<TextView>(R.id.copyLog)
        b.text = getString(R.string.copied)
        ui.postDelayed({ b.text = getString(R.string.copy_log) }, 2000)
    }

    private fun showInfo() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.app_name) + " v" + BuildConfig.VERSION_NAME)
            .setMessage(getString(R.string.info_text))
            .setPositiveButton("OK", null)
            .show()
    }

    companion object {
        const val HINT_APP = "lommespilleren.app"
        private const val REQ_TREE = 1
        private const val REQ_NOTIF = 2
        private const val KEY_FOLDER = "folder"
        private const val KEY_FOLDER_NAME = "folderName"
        private const val KEY_COUNT = "count"
        private const val KEY_SHUFFLE = "shuffle"
    }
}
