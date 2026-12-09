package no.kilemann.lommespilleren

import android.content.Context

/** Innstillinger som både skjermen og avspillingstjenesten leser. */
object Prefs {
    private const val NAME = "lommespilleren"
    fun get(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun voice(ctx: Context) = get(ctx).getBoolean("voice", true)
    fun setVoice(ctx: Context, on: Boolean) = get(ctx).edit().putBoolean("voice", on).apply()

    fun evenVolume(ctx: Context) = get(ctx).getBoolean("evenVolume", true)
    fun setEvenVolume(ctx: Context, on: Boolean) = get(ctx).edit().putBoolean("evenVolume", on).apply()

    /** Sist spilte sang og posisjon, så appen kan fortsette der du slapp. */
    fun saveLast(ctx: Context, uri: String, posMs: Long) =
        get(ctx).edit().putString("lastUri", uri).putLong("lastPos", posMs).apply()
    fun lastUri(ctx: Context): String? = get(ctx).getString("lastUri", null)
    fun lastPos(ctx: Context): Long = get(ctx).getLong("lastPos", 0L)

    /** Undermapper som er valgt bort. */
    fun skipFolders(ctx: Context): Set<String> = get(ctx).getStringSet("skipFolders", emptySet())!!.toSet()
    fun setSkipFolders(ctx: Context, s: Set<String>) = get(ctx).edit().putStringSet("skipFolders", HashSet(s)).apply()

    /** Sanger merket «spill aldri»: uri -> navn (lagret som «uri<TAB>navn»). */
    fun skipSongs(ctx: Context): Map<String, String> =
        get(ctx).getStringSet("skipSongs", emptySet())!!.associate { it.substringBefore('\t') to it.substringAfter('\t', "") }
    fun setSkipSongs(ctx: Context, m: Map<String, String>) =
        get(ctx).edit().putStringSet("skipSongs", m.map { "${it.key}\t${it.value}" }.toHashSet()).apply()
}
