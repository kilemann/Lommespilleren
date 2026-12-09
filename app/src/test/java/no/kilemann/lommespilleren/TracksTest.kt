package no.kilemann.lommespilleren

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TracksTest {
    @Test fun vanligeLydfilerTasMed() {
        for (n in listOf("a.mp3", "B.MP3", "c.m4a", "d.flac", "e.ogg", "f.opus", "g.wav", "h.aac")) assertTrue(n, Tracks.isAudio(n, null))
    }

    @Test fun andreFilerOgSkjulteFilerTasIkkeMed() {
        assertFalse(Tracks.isAudio("cover.jpg", "image/jpeg"))
        assertFalse(Tracks.isAudio("liste.m3u", null))
        assertFalse(Tracks.isAudio(".skjult.mp3", "audio/mpeg"))
    }

    @Test fun ukjentEndelseMenLydtypeTasMed() {
        assertTrue(Tracks.isAudio("sang.xyz", "audio/x-something"))
    }

    @Test fun visningsnavnUtenEndelse() {
        assertEquals("01 - Deep Purple - Burn", Tracks.niceName("01 - Deep Purple - Burn.mp3"))
        assertEquals("Uten endelse", Tracks.niceName("Uten endelse"))
        assertEquals(".mp3", Tracks.niceName(".mp3"))
    }

    @Test fun sorteresEtterMappeOgNavnUtenHensynTilStoreBokstaver() {
        val t = listOf(Track("3", "b.mp3", "Z"), Track("1", "B.mp3", ""), Track("2", "a.mp3", ""), Track("4", "a.mp3", "z"))
        assertEquals(listOf("2", "1", "4", "3"), Tracks.sorted(t).map { it.uri })
    }
}
