package no.kilemann.lommespilleren

import android.content.Context

/** Innstillinger som både skjermen og avspillingstjenesten leser. */
object Prefs {
    private const val NAME = "lommespilleren"
    fun get(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    fun voice(ctx: Context) = get(ctx).getBoolean("voice", true)
    fun setVoice(ctx: Context, on: Boolean) = get(ctx).edit().putBoolean("voice", on).apply()
}
