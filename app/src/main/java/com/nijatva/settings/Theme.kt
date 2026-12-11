package com.nijatva.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * The suite tokens, 1.2.0. Three themes and four accents, chosen once and applied to every
 * screen. No screen writes a colour of its own.
 */
data class Palette(
    val bg: Long, val surface: Long, val surfaceContainer: Long, val outline: Long,
    val text: Long, val muted: Long, val accent: Long,
) {
    fun color(v: Long) = Color(v.toInt())
}

object Theme {
    private const val PREFS = "nij_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_ACCENT = "accent"

    val THEMES = listOf("amoled", "dark", "light")
    val ACCENTS = listOf("terracotta", "haldi", "indigo", "forest")

    private fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun theme(c: Context): String = prefs(c).getString(KEY_THEME, "amoled") ?: "amoled"
    fun accent(c: Context): String = prefs(c).getString(KEY_ACCENT, "terracotta") ?: "terracotta"
    fun setTheme(c: Context, v: String) = prefs(c).edit().putString(KEY_THEME, v).apply()
    fun setAccent(c: Context, v: String) = prefs(c).edit().putString(KEY_ACCENT, v).apply()

    /**
     * Every accent clears 4.5:1 against both AMOLED black and white — that is why the light
     * value is a darker twin, not the same hex.
     */
    fun accentColor(c: Context): Long {
        val light = theme(c) == "light"
        return when (accent(c)) {
            "haldi" -> if (light) 0xFF8A5A00 else 0xFFE5A93C
            "indigo" -> if (light) 0xFF3B54C4 else 0xFF6C86FF
            "forest" -> if (light) 0xFF1F7A4C else 0xFF45B376
            else -> if (light) 0xFFA8492F else 0xFFC2664B
        }
    }

    fun palette(c: Context): Palette = when (theme(c)) {
        "light" -> Palette(0xFFFFFFFF, 0xFFF7F5F3, 0xFFEFEBE8, 0xFFDCD5D0, 0xFF1A1714, 0xFF6B625C, accentColor(c))
        "dark" -> Palette(0xFF0E0E0E, 0xFF161616, 0xFF1F1F1F, 0xFF2C2C2C, 0xFFEDEDED, 0xFFA8A8A8, accentColor(c))
        else -> Palette(0xFF000000, 0xFF0E0E0E, 0xFF161616, 0xFF242424, 0xFFF2F2F2, 0xFF9E9E9E, accentColor(c))
    }
}

@Composable
fun NijatvaTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val p = Theme.palette(ctx)
    val scheme = if (Theme.theme(ctx) == "light") {
        lightColorScheme(
            primary = p.color(p.accent), onPrimary = Color.White,
            background = p.color(p.bg), onBackground = p.color(p.text),
            surface = p.color(p.surface), onSurface = p.color(p.text),
            surfaceVariant = p.color(p.surfaceContainer), onSurfaceVariant = p.color(p.muted),
            outline = p.color(p.outline),
        )
    } else {
        darkColorScheme(
            primary = p.color(p.accent), onPrimary = Color.White,
            background = p.color(p.bg), onBackground = p.color(p.text),
            surface = p.color(p.surface), onSurface = p.color(p.text),
            surfaceVariant = p.color(p.surfaceContainer), onSurfaceVariant = p.color(p.muted),
            outline = p.color(p.outline),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
