package no.kilemann.lommespilleren

/** En sang i valgt mappe. [uri] peker rett på fila på telefonen, ingenting kopieres. */
data class Track(val uri: String, val fileName: String, val folder: String) {
    val title: String get() = Tracks.niceName(fileName)
}

/** Ren logikk uten Android, så den kan testes med vanlige enhetstester. */
object Tracks {
    val AUDIO_EXT = setOf("mp3", "m4a", "aac", "ogg", "oga", "opus", "flac", "wav", "mka", "weba", "amr")

    fun ext(name: String): String = name.substringAfterLast('.', "").lowercase()

    /** Lydfil? Skjulte filer (som starter med punktum) tas ikke med. */
    fun isAudio(name: String, mime: String?): Boolean {
        if (name.startsWith(".")) return false
        return ext(name) in AUDIO_EXT || (mime?.startsWith("audio/") == true)
    }

    /** Filnavn uten endelse, til visning. */
    fun niceName(name: String): String {
        val base = if (name.contains('.')) name.substringBeforeLast('.') else name
        return base.trim().ifEmpty { name }
    }

    /** Sortering: mappe, så filnavn, uten forskjell på store og små bokstaver. */
    fun sorted(tracks: List<Track>): List<Track> =
        tracks.sortedWith(compareBy({ it.folder.lowercase() }, { it.fileName.lowercase() }))
}
