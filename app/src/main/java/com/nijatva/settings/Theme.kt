package com.nijatva.settings

import android.content.Context
import android.content.SharedPreferences

/** One palette shape for all three themes; the app never writes a colour inline. */
data class Palette(
    val bg: Int,
    val surface: Int,
    val surfaceContainer: Int,
    val outline: Int,
    val text: Int,
    val muted: Int,
    val accent: Int,
)

object Theme {
    private const val PREFS = "nij_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_ACCENT = "accent"

    val THEMES = listOf("amoled", "dark", "light")
    val ACCENTS = listOf("terracotta", "haldi", "indigo", "forest")

    private fun prefs(c: Context): SharedPreferences =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun theme(c: Context): String = prefs(c).getString(KEY_THEME, "amoled") ?: "amoled"
    fun accent(c: Context): String = prefs(c).getString(KEY_ACCENT, "terracotta") ?: "terracotta"

    fun setTheme(c: Context, value: String) = prefs(c).edit().putString(KEY_THEME, value).apply()
    fun setAccent(c: Context, value: String) = prefs(c).edit().putString(KEY_ACCENT, value).apply()

    /**
     * Accent colours are chosen so the contrast holds in both directions:
     * 6.1+ on AMOLED black, 5.3+ on white. The light values are the darker twin.
     */
    fun accentColor(c: Context): Int {
        val light = theme(c) == "light"
        return when (accent(c)) {
            "haldi" -> if (light) 0xFF8A5A00.toInt() else 0xFFE5A93C.toInt()
            "indigo" -> if (light) 0xFF3B54C4.toInt() else 0xFF6C86FF.toInt()
            "forest" -> if (light) 0xFF1F7A4C.toInt() else 0xFF45B376.toInt()
            else -> if (light) 0xFFA8492F.toInt() else 0xFFC2664B.toInt()
        }
    }

    fun palette(c: Context): Palette = when (theme(c)) {
        "light" -> Palette(
            0xFFFFFFFF.toInt(), 0xFFF7F5F3.toInt(), 0xFFEFEBE8.toInt(),
            0xFFDCD5D0.toInt(), 0xFF1A1714.toInt(), 0xFF6B625C.toInt(), accentColor(c))
        "dark" -> Palette(
            0xFF0E0E0E.toInt(), 0xFF161616.toInt(), 0xFF1F1F1F.toInt(),
            0xFF2C2C2C.toInt(), 0xFFEDEDED.toInt(), 0xFFA8A8A8.toInt(), accentColor(c))
        else -> Palette(
            0xFF000000.toInt(), 0xFF0E0E0E.toInt(), 0xFF161616.toInt(),
            0xFF242424.toInt(), 0xFFF2F2F2.toInt(), 0xFF9E9E9E.toInt(), accentColor(c))
    }
}
