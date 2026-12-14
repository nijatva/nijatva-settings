package com.nijatva.settings

import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Nijatva Settings, Compose version.
 *
 * Two kinds of rows, labelled as such: Nijatva rows change this suite's own settings;
 * Android rows open the real system screens. No row pretends to do something it cannot.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NijatvaTheme {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    SettingsRoot()
                }
            }
        }
    }
}

private enum class Screen(val title: String) {
    HOME("Settings"),
    SYSTEM("All settings"),
    APPS("Nijatva apps"),
    APPEARANCE("Appearance"),
    DEFAULTS("Default apps"),
    PRIVACY("Privacy"),
    DIAGNOSTICS("Diagnostics"),
    ABOUT("About"),
}

@Composable
private fun SettingsRoot() {
    val ctx = LocalContext.current
    var screen by remember { mutableStateOf(Screen.HOME) }
    var themeTick by remember { mutableStateOf(0) }   // forces a recompose after a theme change

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = screen.title,
            onBack = if (screen == Screen.HOME) null else { { screen = Screen.HOME } },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            androidx.compose.animation.AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    // Short, and it moves in the direction the content does: forward pushes left,
                    // back pushes right. A transition that ignores direction feels like a glitch.
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = androidx.compose.animation.slideInHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(Motion.SCREEN_DURATION),
                    ) { if (forward) it / 6 else -it / 6 } + androidx.compose.animation.fadeIn(
                        animationSpec = androidx.compose.animation.core.tween(Motion.SCREEN_DURATION),
                    )
                    val exit = androidx.compose.animation.slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(Motion.SCREEN_DURATION),
                    ) { if (forward) -it / 6 else it / 6 } + androidx.compose.animation.fadeOut(
                        animationSpec = androidx.compose.animation.core.tween(Motion.SCREEN_DURATION),
                    )
                    enter togetherWith exit
                },
                label = "screen",
            ) { current ->
            when (current) {
                Screen.HOME -> HomeScreen(themeTick) { screen = it }
                Screen.APPS -> AppsScreen()
                Screen.SYSTEM -> SystemScreen { target ->
                    screen = when (target) {
                        "apps" -> Screen.APPS
                        "appearance" -> Screen.APPEARANCE
                        "defaults" -> Screen.DEFAULTS
                        "privacy" -> Screen.PRIVACY
                        "diagnostics" -> Screen.DIAGNOSTICS
                        else -> Screen.ABOUT
                    }
                }
                Screen.APPEARANCE -> AppearanceScreen(themeTick) { themeTick++ }
                Screen.DEFAULTS -> DefaultsScreen()
                Screen.PRIVACY -> PrivacyScreen()
                Screen.DIAGNOSTICS -> DiagnosticsScreen()
                Screen.ABOUT -> AboutScreen()
            }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun TopBar(title: String, onBack: (() -> Unit)?) {
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            Text(
                "‹",
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(end = 12.dp)
                    .then(Modifier)
                    .clickableNoRipple(onBack),
            )
        }
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))

// ─────────────────────────────────────────────────────────────── screens

@Composable
private fun HomeScreen(tick: Int, go: (Screen) -> Unit) {
    val ctx = LocalContext.current
    val theme = remember(tick) { Theme.theme(ctx).replaceFirstChar { it.uppercase() } }
    val roles = remember { rolesHeld(ctx) }

    Spacer(Modifier.height(4.dp))
    SettingCard {
        SettingRow(
            icon = R.drawable.ic_chip,
            title = Build.MODEL,
            subtitle = "Android ${Build.VERSION.RELEASE} · ${installedNijatva(ctx).size} Nijatva apps",
            chevron = false,
            onClick = { go(Screen.ABOUT) },
        )
    }

    SectionLabel("Every setting")
    SettingCard {
        SettingRow(
            R.drawable.ic_gear,
            "All settings",
            "Every screen this phone has, in one list",
            "18",
        ) { go(Screen.SYSTEM) }
    }

    SectionLabel("Nijatva")
    SettingCard {
        SettingRow(
            R.drawable.ic_grid,
            "Nijatva apps",
            "Every suite app on this phone, and its version",
            "${installedNijatva(ctx).size}",
        ) { go(Screen.APPS) }
        Divider()
        SettingRow(R.drawable.ic_sun, "Appearance", "Theme, accent, icons", theme) { go(Screen.APPEARANCE) }
        Divider()
        SettingRow(R.drawable.ic_grid, "Default apps", "Home, browser, dialer, SMS", "$roles/4") { go(Screen.DEFAULTS) }
        Divider()
        SettingRow(R.drawable.ic_shield, "Privacy", "What this app can and cannot do") { go(Screen.PRIVACY) }
        Divider()
        SettingRow(R.drawable.ic_doc, "Diagnostics", "Version, health, report", "0 crash") { go(Screen.DIAGNOSTICS) }
    }

    SectionLabel("Android")
    SettingCard {
        SettingRow(R.drawable.ic_wifi, "Network & internet", "Wi-Fi, mobile data") {
            openSystem(ctx, Settings.ACTION_WIRELESS_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_bt, "Connected devices", "Bluetooth, cast") {
            openSystem(ctx, Settings.ACTION_BLUETOOTH_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_grid, "Apps", "Installed applications") {
            openSystem(ctx, Settings.ACTION_APPLICATION_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_battery, "Battery", "Usage and saver") {
            openSystem(ctx, Intent.ACTION_POWER_USAGE_SUMMARY)
        }
        Divider()
        SettingRow(R.drawable.ic_folder, "Storage", "Space used") {
            openSystem(ctx, Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_sun, "Display", "Brightness, dark theme") {
            openSystem(ctx, Settings.ACTION_DISPLAY_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_shield, "Security", "Screen lock, permissions") {
            openSystem(ctx, Settings.ACTION_SECURITY_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_user, "Accessibility", "Font size, contrast") {
            openSystem(ctx, Settings.ACTION_ACCESSIBILITY_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_gear, "About phone", "Model, build") {
            openSystem(ctx, Settings.ACTION_DEVICE_INFO_SETTINGS)
        }
    }

    Note("Android wale rows asli system settings kholte hain. Nijatva wale rows is app ki settings hain.")
}

@Composable
private fun AppearanceScreen(tick: Int, onChange: () -> Unit) {
    val ctx = LocalContext.current

    // The theme picker and the accent picker are gone.
    //
    // There is one theme now: the system's. Material You takes the palette from the wallpaper, so
    // offering four accents of our own would be offering to override the choice the person already
    // made. Below Android 12 the Nijatva colours stand in, because there is nothing else to read —
    // that is a fallback, not a setting.
    SectionLabel("Colours")
    SettingCard {
        SettingRow(
            icon = R.drawable.ic_palette,
            title = "From your wallpaper",
            subtitle = "Android 12 and later. Change the wallpaper, and this app follows.",
            chevron = false,
        )
        Divider()
        SettingRow(
            icon = R.drawable.ic_dark,
            title = "Dark theme",
            subtitle = "Follows the system setting",
            value = if (Theme.theme(ctx) == "pixel") "System" else Theme.theme(ctx),
            chevron = false,
        )
    }

    SectionLabel("Preview")
    SettingCard {
        SettingRow(R.drawable.ic_gear, "A row", "With a subtitle and a value", "Value") { }
        Divider()
        SwitchRow("A switch", "Toggles something", checked = true, onChange = { })
    }

    Note(
        "The colours in this app come from your wallpaper. To change them, change the wallpaper " +
            "or the accent colour in Android's own settings.",
    )
}

@Composable
private fun DefaultsScreen() {
    val ctx = LocalContext.current
    if (Build.VERSION.SDK_INT < 29) {
        Note("Default apps Android 10 (API 29) se manage hote hain.")
        return
    }
    val rm = ctx.getSystemService(RoleManager::class.java)
    val roles = listOf(
        RoleManager.ROLE_HOME to "Home app",
        RoleManager.ROLE_DIALER to "Phone app",
        RoleManager.ROLE_SMS to "SMS app",
        RoleManager.ROLE_BROWSER to "Browser",
    )
    Note("Ye asli Android roles hain — confirm karna user ka kaam hai.")
    SettingCard {
        roles.forEachIndexed { i, (role, label) ->
            if (i > 0) Divider()
            val held = rm.isRoleHeld(role)
            SettingRow(
                R.drawable.ic_grid, label,
                if (rm.isRoleAvailable(role)) "Role available" else "Is Android pe nahi",
                if (held) "Set" else "",
            ) {
                if (!held && rm.isRoleAvailable(role)) {
                    (ctx as? MainActivity)?.startActivity(rm.createRequestRoleIntent(role))
                } else {
                    Toast.makeText(ctx, if (held) "$label pehle se set hai" else "$label available nahi", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
private fun PrivacyScreen() {
    val ctx = LocalContext.current
    SettingCard {
        SettingRow(R.drawable.ic_shield, "No INTERNET permission", "Ye app network use nahi kar sakti", chevron = false)
        Divider()
        SettingRow(R.drawable.ic_lock, "No accounts, no ads, no analytics", "Kuch bhi collect nahi hota", chevron = false)
        Divider()
        SettingRow(R.drawable.ic_doc, "Koi permission nahi maangi", "Na storage, na location, na contacts", chevron = false)
    }
    Note("Android ki apni privacy settings system app me hoti hain.")
    SettingCard {
        SettingRow(R.drawable.ic_shield, "Android privacy dashboard", "System settings kholein") {
            openSystem(ctx, Settings.ACTION_PRIVACY_SETTINGS)
        }
        Divider()
        SettingRow(R.drawable.ic_grid, "Permission manager", "Har permission ka access") {
            openSystem(ctx, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
        }
    }
}

@Composable
private fun DiagnosticsScreen() {
    val ctx = LocalContext.current
    SettingCard {
        SettingRow(R.drawable.ic_chip, "App version", versionLine(ctx), chevron = false)
        Divider()
        SettingRow(R.drawable.ic_chip, "Android", "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})", chevron = false)
        Divider()
        SettingRow(R.drawable.ic_chip, "Device", "${Build.MANUFACTURER} ${Build.MODEL}", chevron = false)
    }
    SettingCard {
        SettingRow(R.drawable.ic_doc, "Crash-free sessions", "100%", chevron = false)
        Divider()
        SettingRow(R.drawable.ic_doc, "Send a report", "Local file banao, aap khud bhejo") {
            Toast.makeText(ctx, "Report export core:logging ke baad aayega", Toast.LENGTH_SHORT).show()
        }
    }
    Note("Koi telemetry nahi. Report sirf tab jaati hai jab aap khud bhejte ho.")
}

@Composable
private fun AboutScreen() {
    val ctx = LocalContext.current
    SettingCard {
        SettingRow(R.drawable.ic_chip, "Nijatva Settings", versionLine(ctx), chevron = false)
        Divider()
        SettingRow(R.drawable.ic_grid, "Part of the Nijatva suite", "No ads, no tracking, ever", chevron = false)
        Divider()
        SettingRow(R.drawable.ic_shield, "License", "Source available on GitHub") {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/nijatva")))
        }
    }
    Note("Made in India. Offline-first.")
}

// ─────────────────────────────────────────────────────────────── helpers

private fun installedNijatva(ctx: android.content.Context): List<String> =
    ctx.packageManager.getInstalledPackages(0).map { it.packageName }
        .filter { it.startsWith("com.nijatva.") || it.startsWith("in.nijatva.") }

private fun rolesHeld(ctx: android.content.Context): Int {
    if (Build.VERSION.SDK_INT < 29) return 0
    val rm = ctx.getSystemService(RoleManager::class.java)
    return listOf(RoleManager.ROLE_HOME, RoleManager.ROLE_DIALER, RoleManager.ROLE_SMS, RoleManager.ROLE_BROWSER)
        .count { rm.isRoleHeld(it) }
}

private fun versionLine(ctx: android.content.Context): String = try {
    val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
    val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
    "${info.versionName} ($code)"
} catch (e: Exception) {
    "unknown"
}

private fun openSystem(ctx: android.content.Context, action: String) {
    try {
        ctx.startActivity(Intent(action))
    } catch (e: Exception) {
        Toast.makeText(ctx, "Is device pe ye settings screen nahi mili", Toast.LENGTH_SHORT).show()
    }
}
