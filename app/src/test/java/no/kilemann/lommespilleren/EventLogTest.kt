package no.kilemann.lommespilleren

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventLogTest {
    @Test fun linjeHarDatoOgKlokkeslett() {
        assertTrue(Regex("""^\d\d\.\d\d \d\d:\d\d:\d\d  Pause \(app-knapp\)$""").matches(EventLog.line(0L, "Pause (app-knapp)")))
    }

    @Test fun linjeskiftIMeldingBlirMellomrom() {
        assertTrue(EventLog.line(0L, "a\nb").endsWith("  a b"))
    }

    @Test fun beholderBareDeSisteLinjene() {
        val l = (1..305).map { "l$it" }
        val t = EventLog.trim(l)
        assertEquals(300, t.size)
        assertEquals("l6", t.first())
        assertEquals("l305", t.last())
        assertEquals(listOf("a"), EventLog.trim(listOf("a")))
    }

    @Test fun kopiertTekstHarVersjonOgEldsteFørst() {
        val t = EventLog.copyText("0.2.0", listOf("09.12 10:00:00  a", "09.12 10:00:01  b")).split("\n")
        assertEquals("Lommespilleren v0.2.0 · logg (2 linjer, eldste først)", t[0])
        assertEquals("09.12 10:00:00  a", t[1])
    }
}
