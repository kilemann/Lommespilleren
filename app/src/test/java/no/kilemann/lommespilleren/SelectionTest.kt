package no.kilemann.lommespilleren

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionTest {
    private val t = listOf(
        Track("u1", "a.mp3", ""), Track("u2", "b.mp3", "Kassett"), Track("u3", "c.mp3", "Kassett/Gamle"),
        Track("u4", "d.mp3", "Rock"), Track("u5", "e.mp3", "Rock/Deep Purple"),
    )

    @Test fun undermappeValgtBortTarMedSegUndermapperSine() {
        assertEquals(listOf("u1", "u4", "u5"), Tracks.filter(t, setOf("Kassett"), emptySet()).map { it.uri })
    }

    @Test fun sangMerketSpillAldriTasUt() {
        assertEquals(listOf("u1", "u2", "u3", "u5"), Tracks.filter(t, emptySet(), setOf("u4")).map { it.uri })
    }

    @Test fun øversteUndermapperMedAntall() {
        assertEquals(listOf("" to 1, "Kassett" to 2, "Rock" to 2), Tracks.topFolders(t))
    }

    @Test fun lydnivåFraId3OgVorbis() {
        assertEquals(-6.2, Loudness.trackGain(listOf("TIT2: value=X", "TXXX: description=REPLAYGAIN_TRACK_GAIN: values=[-6.20 dB]"))!!, 1e-9)
        assertEquals(-3.5, Loudness.trackGain(listOf("VC: REPLAYGAIN_TRACK_GAIN=-3,50 dB"))!!, 1e-9)
        assertEquals(+2.0, Loudness.trackGain(listOf("VC: replaygain_track_gain=+2.00 dB"))!!, 1e-9)
        assertNull(Loudness.trackGain(listOf("TXXX: description=REPLAYGAIN_ALBUM_GAIN: values=[-6.20 dB]")))
        assertNull(Loudness.trackGain(emptyList()))
    }

    @Test fun lydnivåFraOpusR128() {
        assertEquals(-256 / 256.0 + 5.0, Loudness.trackGain(listOf("VC: R128_TRACK_GAIN=-256"))!!, 1e-9)
    }

    @Test fun bareDempingMaks15dB() {
        assertEquals(1f, Loudness.factor(null), 0f)
        assertEquals(1f, Loudness.factor(4.0), 0f)
        assertEquals(0.5012f, Loudness.factor(-6.0), 0.001f)
        assertEquals(Loudness.factor(-15.0), Loudness.factor(-30.0), 0f)
    }

    @Test fun versjonSammenlikning() {
        assertTrue(Update.isNewer("v0.5.0", "0.4.0"))
        assertTrue(Update.isNewer("v1.0.0", "0.9.9"))
        assertTrue(Update.isNewer("v0.4.10", "0.4.9"))
        assertFalse(Update.isNewer("v0.4.0", "0.4.0"))
        assertFalse(Update.isNewer("v0.3.9", "0.4.0"))
    }

    @Test fun versjonFraGitHubSvar() {
        assertEquals("v0.5.0", Update.tagFrom("""{"url":"x","tag_name": "v0.5.0","name":"y"}"""))
        assertNull(Update.tagFrom("{}"))
    }
}
