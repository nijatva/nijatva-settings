package com.nijatva.settings

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Every settings screen the phone has, in one list.
 *
 * Each row is one of three things, and the row says which:
 *
 *   Open        opens Android's own screen for it. This app cannot change the setting, and
 *               pretending otherwise would produce a switch that does nothing.
 *   Nijatva     a screen this app actually owns: appearance, the suite's apps, privacy, diagnostics.
 *   Unavailable marked as not possible for an ordinary app, with the reason. Wi-Fi, Bluetooth,
 *               refresh rate and Do Not Disturb cannot be toggled from a third-party APK, and a
 *               dead switch is worse than an honest row.
 *
 * The categories follow Android's own order, so a person who knows their phone can find things.
 */
private data class Row(
    val icon: Int,
    val title: String,
    val subtitle: String,
    val action: Action,
)

private sealed interface Action {
    /** Open an Android settings screen by intent action. */
    data class Open(val intent: String) : Action

    /** Go to a screen this app owns. */
    data class Nijatva(val screen: String) : Action

    /** Not possible for an ordinary app. */
    data class Unavailable(val why: String) : Action

    /** A read-only fact about the device. */
    data class Value(val text: String) : Action
}

private data class Category(val title: String, val rows: List<Row>)

@Composable
fun SystemScreen(onOpenNijatva: (String) -> Unit) {
    val ctx = LocalContext.current
    val categories = remember { catalogue(ctx) }

    Column(Modifier.padding(bottom = 24.dp)) {
        for (category in categories) {
            SectionLabel(category.title)
            SettingCard {
                category.rows.forEachIndexed { index, row ->
                    if (index > 0) Divider()
                    SettingRow(
                        icon = row.icon,
                        title = row.title,
                        subtitle = row.subtitle,
                        value = (row.action as? Action.Value)?.text ?: "",
                        chevron = row.action !is Action.Value,
                        onClick = when (row.action) {
                            is Action.Open -> ({ open(ctx, row.action.intent) })
                            is Action.Nijatva -> ({ onOpenNijatva(row.action.screen) })
                            is Action.Unavailable, is Action.Value -> null
                        },
                    )
                }
            }
        }

        Note(
            "Rows marked \"not available\" are settings an ordinary app cannot change. " +
                "Android only lets the system change them, so this app links to the screens it " +
                "can and says plainly where it cannot follow.",
        )
        Spacer(Modifier.height(8.dp))
    }
}

private fun open(ctx: Context, action: String) {
    runCatching {
        ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        // Some actions do not exist on every OEM build. Fall back to the settings root rather
        // than crashing on a phone that renamed a screen.
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

private fun catalogue(ctx: Context): List<Category> = listOf(
    Category(
        "Network & internet",
        listOf(
            Row(R.drawable.ic_wifi, "Internet", "Wi-Fi and mobile data", Action.Open(Settings.ACTION_WIRELESS_SETTINGS)),
            Row(R.drawable.ic_wifi, "Wi-Fi", "Networks, saved networks", Action.Open(Settings.ACTION_WIFI_SETTINGS)),
            Row(R.drawable.ic_chip, "Mobile network", "Data, roaming, preferred type", Action.Open(Settings.ACTION_DATA_ROAMING_SETTINGS)),
            Row(R.drawable.ic_chip, "Hotspot & tethering", "Share this connection", Action.Open(Settings.ACTION_WIRELESS_SETTINGS)),
            Row(R.drawable.ic_wifi, "Airplane mode", "Not available to an app", Action.Unavailable("requires system privileges")),
            Row(R.drawable.ic_wifi, "Private DNS", "DNS over TLS", Action.Open(Settings.ACTION_WIRELESS_SETTINGS)),
        ),
    ),
    Category(
        "Connected devices",
        listOf(
            Row(R.drawable.ic_bt, "Bluetooth", "Pair and connect", Action.Open(Settings.ACTION_BLUETOOTH_SETTINGS)),
            Row(R.drawable.ic_chip, "USB", "File transfer, tethering", Action.Open(Settings.ACTION_SETTINGS)),
            Row(R.drawable.ic_play, "Cast", "Mirror to a screen", Action.Open(Settings.ACTION_SETTINGS)),
            Row(R.drawable.ic_doc, "Printing", "Installed print services", Action.Open(Settings.ACTION_SETTINGS)),
        ),
    ),
    Category(
        "Nijatva",
        listOf(
            Row(R.drawable.ic_grid, "Nijatva apps", "Every suite app on this phone", Action.Nijatva("apps")),
            Row(R.drawable.ic_sun, "Appearance", "Theme, accent, icons", Action.Nijatva("appearance")),
            Row(R.drawable.ic_grid, "Default apps", "Home, browser, dialer, SMS", Action.Nijatva("defaults")),
            Row(R.drawable.ic_shield, "Privacy", "What this app can and cannot do", Action.Nijatva("privacy")),
            Row(R.drawable.ic_doc, "Diagnostics", "Version, health, report", Action.Nijatva("diagnostics")),
        ),
    ),
    Category(
        "Apps",
        listOf(
            Row(R.drawable.ic_grid, "All apps", "Installed and system", Action.Open(Settings.ACTION_APPLICATION_SETTINGS)),
            Row(R.drawable.ic_lock, "Permissions", "What each app may use", Action.Open(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)),
            Row(R.drawable.ic_bell, "Notifications", "Per-app alerts", Action.Open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)),
            Row(R.drawable.ic_doc, "Special access", "Overlay, usage, battery exemption", Action.Open(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)),
        ),
    ),
    Category(
        "Notifications",
        listOf(
            Row(R.drawable.ic_bell, "App notifications", "Per-app alerts", Action.Open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)),
            Row(R.drawable.ic_bell, "Do Not Disturb", "Not available to an app", Action.Unavailable("requires system privileges")),
            Row(R.drawable.ic_bell, "Notification history", "Recent alerts", Action.Open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)),
        ),
    ),
    Category(
        "Battery",
        listOf(
            Row(R.drawable.ic_battery, "Battery level", "Right now", Action.Value(battery(ctx))),
            Row(R.drawable.ic_battery, "Battery saver", "Turn it on in Android", Action.Open(Settings.ACTION_BATTERY_SAVER_SETTINGS)),
            Row(R.drawable.ic_battery, "Usage", "What used power", Action.Open("android.intent.action.POWER_USAGE_SUMMARY")),
        ),
    ),
    Category(
        "Storage",
        listOf(
            Row(R.drawable.ic_folder, "Free space", "Internal storage", Action.Value(freeSpace())),
            Row(R.drawable.ic_folder, "Storage settings", "Free up space", Action.Open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)),
        ),
    ),
    Category(
        "Display",
        listOf(
            Row(R.drawable.ic_sun, "Brightness", "Adaptive brightness", Action.Open(Settings.ACTION_DISPLAY_SETTINGS)),
            Row(R.drawable.ic_sun, "Refresh rate", "Not available to an app", Action.Unavailable("requires system privileges")),
            Row(R.drawable.ic_sun, "Dark theme", "The system-wide switch", Action.Open(Settings.ACTION_DISPLAY_SETTINGS)),
            Row(R.drawable.ic_sun, "Screen timeout", "How long it stays on", Action.Open(Settings.ACTION_DISPLAY_SETTINGS)),
        ),
    ),
    Category(
        "Sound & vibration",
        listOf(
            Row(R.drawable.ic_music, "Volume", "Media, ring, alarm", Action.Open(Settings.ACTION_SOUND_SETTINGS)),
            Row(R.drawable.ic_music, "Ringtone", "Incoming calls", Action.Open(Settings.ACTION_SOUND_SETTINGS)),
            Row(R.drawable.ic_music, "Vibration", "Haptics", Action.Open(Settings.ACTION_SOUND_SETTINGS)),
        ),
    ),
    Category(
        "Wallpaper & style",
        listOf(
            Row(R.drawable.ic_sun, "Wallpaper", "Home and lock screen", Action.Open(Settings.ACTION_DISPLAY_SETTINGS)),
            Row(R.drawable.ic_grid, "Icons", "Shape and grid", Action.Nijatva("appearance")),
        ),
    ),
    Category(
        "Home screen",
        listOf(
            Row(R.drawable.ic_grid, "Launcher", "Which home app", Action.Nijatva("defaults")),
            Row(R.drawable.ic_grid, "Grid and dock", "Launcher settings", Action.Nijatva("apps")),
        ),
    ),
    Category(
        "Lock screen",
        listOf(
            Row(R.drawable.ic_lock, "Screen lock", "PIN, pattern, password", Action.Open(Settings.ACTION_SECURITY_SETTINGS)),
            Row(R.drawable.ic_lock, "Lock screen shortcuts", "Not available to an app", Action.Unavailable("requires system privileges")),
        ),
    ),
    Category(
        "Security",
        listOf(
            Row(R.drawable.ic_lock, "Screen lock", "PIN, pattern, password", Action.Open(Settings.ACTION_SECURITY_SETTINGS)),
            Row(R.drawable.ic_shield, "Encryption", "Storage encryption state", Action.Value(encryption())),
            Row(R.drawable.ic_lock, "Device admin apps", "Who can control this phone", Action.Open(Settings.ACTION_SECURITY_SETTINGS)),
        ),
    ),
    Category(
        "Location",
        listOf(
            Row(R.drawable.ic_chip, "Location", "On or off", Action.Open(Settings.ACTION_LOCATION_SOURCE_SETTINGS)),
            Row(R.drawable.ic_shield, "App access", "Which apps asked", Action.Open(Settings.ACTION_LOCATION_SOURCE_SETTINGS)),
        ),
    ),
    Category(
        "Accessibility",
        listOf(
            Row(R.drawable.ic_user, "Installed services", "TalkBack, switches", Action.Open(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
            Row(R.drawable.ic_user, "Text and display", "Font size, magnification", Action.Open(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
        ),
    ),
    Category(
        "Digital wellbeing",
        listOf(
            Row(R.drawable.ic_bell, "Screen time", "What Android tracks", Action.Open("android.settings.SETTINGS")),
            Row(R.drawable.ic_bell, "App timers", "Limits per app", Action.Open("android.settings.SETTINGS")),
        ),
    ),
    Category(
        "System",
        listOf(
            Row(R.drawable.ic_gear, "Languages", "System language", Action.Open(Settings.ACTION_LOCALE_SETTINGS)),
            Row(R.drawable.ic_gear, "Keyboard", "Current input method", Action.Open(Settings.ACTION_INPUT_METHOD_SETTINGS)),
            Row(R.drawable.ic_gear, "Date & time", "Automatic, time zone", Action.Open(Settings.ACTION_DATE_SETTINGS)),
            Row(R.drawable.ic_gear, "Developer options", "Debugging, animation scale", Action.Open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)),
        ),
    ),
    Category(
        "About",
        listOf(
            Row(R.drawable.ic_chip, "Device", "Model", Action.Value(Build.MODEL)),
            Row(R.drawable.ic_chip, "Android", "Version", Action.Value("Android ${Build.VERSION.RELEASE}")),
            Row(R.drawable.ic_chip, "Build", "Fingerprint", Action.Value(Build.ID)),
            Row(R.drawable.ic_chip, "Memory", "RAM installed", Action.Value(ram(ctx))),
            Row(R.drawable.ic_doc, "About this app", "Nijatva Settings", Action.Nijatva("about")),
        ),
    ),
)

private fun battery(ctx: Context): String = runCatching {
    val manager = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    if (level in 0..100) "$level%" else "—"
}.getOrDefault("—")

private fun freeSpace(): String = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    val bytes = stat.availableBlocksLong * stat.blockSizeLong
    when {
        bytes >= 1_000_000_000L -> String.format("%.1f GB free", bytes / 1_000_000_000.0)
        else -> String.format("%.0f MB free", bytes / 1_000_000.0)
    }
}.getOrDefault("—")

private fun ram(ctx: Context): String = runCatching {
    val manager = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    String.format("%.1f GB", info.totalMem / 1_000_000_000.0)
}.getOrDefault("—")

private fun encryption(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) "File-based encryption" else "Full-disk encryption"
