package no.kilemann.lommespilleren

import android.content.Context
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player

/**
 * Spilleren som MediaSession styrer. Skiller mellom trykk i appen og trykk fra headset/låseskjerm
 * ([external] settes av tjenesten for hver kommando), logger kilden, og legger på stemmen for headset.
 */
class HeadsetPlayer(private val ctx: Context, player: Player, private val voice: Voice) : ForwardingPlayer(player) {
    /** Satt rett før kommandoen kjøres: true = headset/låseskjerm/varsel, false = knappene i appen. */
    var external = false
    private var started = false

    private fun src() = if (external) "headset/låseskjerm" else "app-knapp"
    private fun takeExternal(): Boolean { val e = external; external = false; return e }

    override fun play() {
        val ext = external
        val s = src(); takeExternal()
        EventLog.add(ctx, "Spill ($s)")
        if (ext && !wrappedPlayer.isPlaying && wrappedPlayer.mediaItemCount > 0) {
            voice.say(if (started) "resume" else "play") { started = true; wrappedPlayer.play() }
        } else { started = true; wrappedPlayer.play() }
    }

    override fun pause() {
        val ext = external
        val s = src(); takeExternal()
        val wasPlaying = wrappedPlayer.isPlaying
        wrappedPlayer.pause()
        if (wasPlaying) EventLog.add(ctx, "Pause ($s)")
        if (ext && wasPlaying) voice.say("pause")
    }

    override fun seekToNext() = goNext()
    override fun seekToNextMediaItem() = goNext()
    @Deprecated("Gammelt navn i Player, sendes samme vei")
    @Suppress("OVERRIDE_DEPRECATION")
    override fun next() = goNext()

    private fun goNext() {
        val ext = external
        val s = src(); takeExternal()
        EventLog.add(ctx, "Neste ($s)")
        val wasPlaying = wrappedPlayer.playWhenReady
        if (ext && voice.enabled() && wasPlaying) {
            wrappedPlayer.pause()                        // musikk og stemme overlapper ikke
            voice.say("next") { wrappedPlayer.seekToNextMediaItem(); wrappedPlayer.play() }
        } else if (ext) {
            voice.say("next") { wrappedPlayer.seekToNextMediaItem() }
        } else wrappedPlayer.seekToNextMediaItem()
    }

    override fun seekToPrevious() { EventLog.add(ctx, "Forrige (${src()})"); takeExternal(); wrappedPlayer.seekToPrevious() }
    override fun seekToPreviousMediaItem() { EventLog.add(ctx, "Forrige (${src()})"); takeExternal(); wrappedPlayer.seekToPreviousMediaItem() }
}
