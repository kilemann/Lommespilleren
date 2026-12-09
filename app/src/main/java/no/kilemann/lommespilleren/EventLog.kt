package no.kilemann.lommespilleren

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Hendelseslogg: hva som startet, stoppet eller byttet musikken. Lagres i appens egen mappe, maks 300 linjer. */
object EventLog {
    const val MAX = 300
    private const val FILE = "logg.txt"
    private val fmt = SimpleDateFormat("dd.MM HH:mm:ss", Locale.ROOT)

    @Synchronized
    fun line(time: Long, msg: String): String = fmt.format(Date(time)) + "  " + msg.replace('\n', ' ')

    fun trim(lines: List<String>, max: Int = MAX): List<String> = if (lines.size > max) lines.takeLast(max) else lines

    /** Teksten som kopieres: eldste først, med versjon øverst. */
    fun copyText(version: String, lines: List<String>): String =
        "Lommespilleren v$version · logg (${lines.size} linjer, eldste først)\n" + lines.joinToString("\n")

    @Synchronized
    fun add(ctx: Context, msg: String) {
        val f = File(ctx.filesDir, FILE)
        val lines = if (f.exists()) f.readLines().filter { it.isNotBlank() } else emptyList()
        f.writeText(trim(lines + line(System.currentTimeMillis(), msg)).joinToString("\n") + "\n")
    }

    @Synchronized
    fun read(ctx: Context): List<String> {
        val f = File(ctx.filesDir, FILE)
        return if (f.exists()) f.readLines().filter { it.isNotBlank() } else emptyList()
    }

    @Synchronized
    fun clear(ctx: Context) { File(ctx.filesDir, FILE).delete() }
}
