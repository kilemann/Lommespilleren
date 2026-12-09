package no.kilemann.lommespilleren

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper

/**
 * Stemmen: korte innebygde klipp («Pause», «Resume», «Next», «Play») når du trykker på headsettet.
 * Spilles uten å be om lydfokus, så den ikke tar over for musikken. Kommandoen utføres alltid,
 * når klippet er ferdig, ved feil, eller senest etter 2 s.
 */
class Voice(private val ctx: Context) {
    private val h = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var pending: (() -> Unit)? = null
    private var pendingId = 0
    private var seq = 0

    fun enabled(): Boolean = Prefs.voice(ctx)

    fun say(word: String, force: Boolean = false, then: (() -> Unit)? = null) {
        flush()
        val res = when (word) {
            "pause" -> R.raw.pause
            "resume" -> R.raw.resume
            "next" -> R.raw.next
            "play" -> R.raw.play
            else -> 0
        }
        if (res == 0 || !(force || enabled())) { then?.invoke(); return }
        var done = false
        val id = ++seq
        lateinit var timeout: Runnable
        val finish: () -> Unit = {
            if (!done) {
                done = true
                h.removeCallbacks(timeout)
                release()
                if (pendingId == id) pending = null
                then?.invoke()
            }
        }
        timeout = Runnable { finish() }
        pending = finish
        pendingId = id
        try {
            val p = MediaPlayer()
            player = p
            p.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
            )
            ctx.resources.openRawResourceFd(res).use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            p.setOnCompletionListener { finish() }
            p.setOnErrorListener { _, what, _ -> EventLog.add(ctx, "Stemme feilet ($what)"); finish(); true }
            p.prepare()
            p.start()
            h.postDelayed(timeout, 2000)
        } catch (e: Exception) {
            EventLog.add(ctx, "Stemme feilet (${e.javaClass.simpleName})")
            finish()
        }
    }

    /** En ny kommando kom før stemmen var ferdig: utfør den forrige med en gang. */
    private fun flush() { val p = pending; pending = null; p?.invoke() }

    private fun release() { player?.let { try { it.release() } catch (_: Exception) {} }; player = null }
}
