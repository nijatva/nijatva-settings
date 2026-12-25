package com.nijatva.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.luminance
import android.os.Build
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
    // Int, not Long: setTextColor, setBackgroundColor and GradientDrawable.setColor all take an
    // Int, and every screen passes these fields straight in. Declaring them Long made Ui.kt fail
    // to compile in eighteen places at once.
    val bg: Int, val surface: Int, val surfaceContainer: Int, val outline: Int,
    val text: Int, val muted: Int, val accent: Int,
) {
    fun color(v: Int) = Color(v)
}

object Theme {
    private const val PREFS = "nij_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_ACCENT = "accent"

    val THEMES = listOf("pixel")
    val ACCENTS = listOf("terracotta", "haldi", "indigo", "forest")

    private fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun theme(c: Context): String = prefs(c).getString(KEY_THEME, "pixel") ?: "pixel"
    fun accent(c: Context): String = prefs(c).getString(KEY_ACCENT, "terracotta") ?: "terracotta"
    fun setTheme(c: Context, v: String) = prefs(c).edit().putString(KEY_THEME, v).apply()
    fun setAccent(c: Context, v: String) = prefs(c).edit().putString(KEY_ACCENT, v).apply()

    /**
     * Every accent clears 4.5:1 against both AMOLED black and white — that is why the light
     * value is a darker twin, not the same hex.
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
        "light" -> Palette(0xFFFFFFFF.toInt(), 0xFFF7F5F3.toInt(), 0xFFEFEBE8.toInt(), 0xFFDCD5D0.toInt(), 0xFF1A1714.toInt(), 0xFF6B625C.toInt(), accentColor(c))
        "dark" -> Palette(0xFF0E0E0E.toInt(), 0xFF161616.toInt(), 0xFF1F1F1F.toInt(), 0xFF2C2C2C.toInt(), 0xFFEDEDED.toInt(), 0xFFA8A8A8.toInt(), accentColor(c))
        else -> Palette(0xFF000000.toInt(), 0xFF0E0E0E.toInt(), 0xFF161616.toInt(), 0xFF242424.toInt(), 0xFFF2F2F2.toInt(), 0xFF9E9E9E.toInt(), accentColor(c))
    }
}

@Composable
fun NijatvaTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current

    // One theme, and it is the system's.
    //
    // Material You reads the palette the person already chose with their wallpaper. That is what
    // makes the suite feel like one system — not a palette of ours that happens to be similar.
    //
    // Below Android 12 there is no system palette to read, so Material 3's own baseline stands in.
    // Not the Nijatva palette: a phone that cannot do Material You should still look like Material,
    // not like a third thing that is neither.
    val systemDark = isSystemInDarkTheme()
    val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (systemDark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        NijatvaPalette.scheme(systemDark)
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/**
 * The suite's own scheme, built from the tokens.
 *
 * onPrimary is measured, not assumed: white on a light accent is unreadable, and two of the four
 * accents are light. Compose can tell us which it is.
 */
/**
 * The suite's own scheme. Dormant: nothing calls it now that the fallback is Material 3's
 * baseline, and it is kept so the day the suite wants its own colours back, the four accents
 * and the measured on-colour logic are still here rather than in a git history.
 */
@Suppress("unused")
private fun nijatvaScheme(p: Palette, dark: Boolean): ColorScheme {
    val accent = p.color(p.accent)
    val onAccent = if (accent.luminance() > 0.5f) Color(0xFF101010) else Color.White
    return if (dark) {
        darkColorScheme(
            primary = accent, onPrimary = onAccent,
            background = p.color(p.bg), onBackground = p.color(p.text),
            surface = p.color(p.surface), onSurface = p.color(p.text),
            surfaceVariant = p.color(p.surfaceContainer), onSurfaceVariant = p.color(p.muted),
            outline = p.color(p.outline),
        )
    } else {
        lightColorScheme(
            primary = accent, onPrimary = onAccent,
            background = p.color(p.bg), onBackground = p.color(p.text),
            surface = p.color(p.surface), onSurface = p.color(p.text),
            surfaceVariant = p.color(p.surfaceContainer), onSurfaceVariant = p.color(p.muted),
            outline = p.color(p.outline),
        )
    }
}
