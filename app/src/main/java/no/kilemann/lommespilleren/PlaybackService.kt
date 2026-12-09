package no.kilemann.lommespilleren

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionResult

/**
 * Avspillingen kjører her, i en bakgrunnstjeneste med varsel, slik Android forventer for musikk.
 * Da får den spille og bytte sang med låst skjerm. Headset og låseskjerm styres via MediaSession.
 */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private var errorsInRow = 0
    private lateinit var exo: ExoPlayer
    private val h = Handler(Looper.getMainLooper())
    private var gainFor: String? = null
    /** Lagrer sang og posisjon hvert 10. s mens den spiller, så appen kan fortsette der du slapp */
    private val saver = object : Runnable {
        override fun run() { if (exo.isPlaying) saveLast(); h.postDelayed(this, 10_000) }
    }

    private fun saveLast() {
        val id = exo.currentMediaItem?.mediaId ?: return
        Prefs.saveLast(this, id, exo.currentPosition)
    }

    /** Jevnt lydnivå: les lydnivået fra fila og demp sterke sanger. */
    private fun applyGain(tracks: androidx.media3.common.Tracks) {
        val id = exo.currentMediaItem?.mediaId ?: return
        if (!Prefs.evenVolume(this)) { exo.volume = 1f; gainFor = null; return }
        if (tracks.isEmpty || id == gainFor) return
        val entries = ArrayList<String>()
        for (g in tracks.groups) for (i in 0 until g.length) {
            val md = g.getTrackFormat(i).metadata ?: continue
            for (j in 0 until md.length()) entries += md.get(j).toString()
        }
        val gain = Loudness.trackGain(entries)
        exo.volume = Loudness.factor(gain)
        gainFor = id
        EventLog.add(this, "  " + Loudness.describe(gain))
    }

    override fun onCreate() {
        super.onCreate()
        exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)   // headsettet kobles fra: pause, ikke fortsett på høyttaleren
            .setWakeMode(C.WAKE_MODE_LOCAL)      // holder CPU våken mens den spiller (lokale filer, ikke nett)
            .build()
        exo.repeatMode = Player.REPEAT_MODE_ALL
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val name = exo.currentMediaItem?.mediaMetadata?.title ?: "ukjent"
                errorsInRow++
                // Fil som ikke kan spilles: hopp videre, men ikke i ring hvis ingenting virker
                if (errorsInRow < 5 && exo.mediaItemCount > 1) {
                    EventLog.add(this@PlaybackService, "Filfeil: $name (${error.errorCodeName}), hopper over")
                    exo.seekToNextMediaItem()
                    exo.prepare()
                    exo.play()
                } else EventLog.add(this@PlaybackService, "Filfeil: $name (${error.errorCodeName}), stopper")
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) { if (isPlaying) errorsInRow = 0 else saveLast() }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) = applyGain(tracks)
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val t = mediaItem?.mediaMetadata?.title ?: return
                val how = if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) " (automatisk)" else ""
                EventLog.add(this@PlaybackService, "Ny sang: $t$how")
                saveLast()
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) return
                when (reason) {
                    Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> EventLog.add(this@PlaybackService, "Pause: en annen app tok lyden")
                    Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> EventLog.add(this@PlaybackService, "Pause: headsettet ble koblet fra")
                }
            }
            override fun onPlaybackSuppressionReasonChanged(reason: Int) {
                if (reason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS)
                    EventLog.add(this@PlaybackService, "Lyden avbrutt et øyeblikk (varsel eller samtale)")
            }
        })
        h.postDelayed(saver, 10_000)
        val player = HeadsetPlayer(this, exo, Voice(this))
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .setCallback(object : MediaSession.Callback {
                // Kalles rett før hver kommando: merk om den kommer fra appens egne knapper eller utenfra (headset, låseskjerm, varsel)
                override fun onPlayerCommandRequest(
                    session: MediaSession, controller: MediaSession.ControllerInfo, playerCommand: Int,
                ): Int {
                    player.external = !controller.connectionHints.getBoolean(MainActivity.HINT_APP, false)
                    return SessionResult.RESULT_SUCCESS
                }
            })
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Appen sveipet bort: fortsett hvis musikken spiller, ellers stopp tjenesten. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        h.removeCallbacks(saver)
        saveLast()
        session?.run { player.release(); release() }
        session = null
        super.onDestroy()
    }
}
