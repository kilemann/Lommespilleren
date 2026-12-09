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

    /** Øverste undermappe sangen ligger i («» = rett i valgt mappe). */
    fun top(folder: String): String = folder.substringBefore('/')

    /** Sangene som skal spilles: uten valgte bort undermapper og uten sanger merket «spill aldri». */
    fun filter(tracks: List<Track>, skipFolders: Set<String>, skipUris: Set<String>): List<Track> =
        tracks.filter { top(it.folder) !in skipFolders && it.uri !in skipUris }

    /** Øverste undermapper med antall sanger, sortert («» først). */
    fun topFolders(tracks: List<Track>): List<Pair<String, Int>> =
        tracks.groupingBy { top(it.folder) }.eachCount().toList().sortedBy { it.first.lowercase() }

    /** Tid som m:ss (eller t:mm:ss over en time). */
    fun time(ms: Long): String {
        val s = (ms.coerceAtLeast(0) / 1000).toInt()
        val h = s / 3600; val m = s / 60 % 60; val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }

    /** Sortering: mappe, så filnavn, uten forskjell på store og små bokstaver. */
    fun sorted(tracks: List<Track>): List<Track> =
        tracks.sortedWith(compareBy({ it.folder.lowercase() }, { it.fileName.lowercase() }))
}
