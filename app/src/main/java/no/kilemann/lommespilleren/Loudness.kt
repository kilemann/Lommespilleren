package no.kilemann.lommespilleren

import kotlin.math.pow

/**
 * Jevnt lydnivå: bruker lydnivået som er lagret i fila (ReplayGain, eller R128 i Opus).
 * Sterke sanger dempes ned mot samme nivå. Svake sanger kan ikke forsterkes (volumet er allerede fullt),
 * så de spilles som de er. Filer uten slik merking spilles uendret.
 */
object Loudness {
    private val rg = Regex("""REPLAYGAIN_TRACK_GAIN[^-+\d]*([-+]?\d+(?:[.,]\d+)?)""", RegexOption.IGNORE_CASE)
    private val r128 = Regex("""R128_TRACK_GAIN[^-+\d]*([-+]?\d+)""", RegexOption.IGNORE_CASE)

    /** Lydnivå-justering i dB fra metadata i fila (tekstform av hver oppføring), eller null. */
    fun trackGain(entries: List<String>): Double? {
        for (e in entries) rg.find(e)?.let { return it.groupValues[1].replace(',', '.').toDoubleOrNull() }
        // R128 er i 1/256 dB mot -23 LUFS; ReplayGain mot ca. -18 LUFS, derfor +5 dB
        for (e in entries) r128.find(e)?.let { m -> m.groupValues[1].toIntOrNull()?.let { return it / 256.0 + 5.0 } }
        return null
    }

    /** Volum (0–1) for en justering. Bare demping, maks 15 dB. */
    fun factor(gainDb: Double?): Float =
        if (gainDb == null) 1f else 10.0.pow(gainDb.coerceIn(-15.0, 0.0) / 20.0).toFloat()

    fun describe(gainDb: Double?): String =
        if (gainDb == null) "uten lydnivå i fila" else "lydnivå %+.1f dB".format(gainDb)
}
