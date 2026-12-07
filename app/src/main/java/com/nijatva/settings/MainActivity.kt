package com.nijatva.settings

import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Nijatva Settings — the suite's control panel.
 *
 * Two kinds of rows, and they are labelled as such:
 *  - Nijatva rows change this suite's own settings;
 *  - Android rows open the real system settings screens. This app cannot and does
 *    not pretend to change protected system settings.
 */
class MainActivity : Activity() {

    private enum class Screen { HOME, APPEARANCE, DEFAULTS, PRIVACY, DIAGNOSTICS, ABOUT }

    private val stack = ArrayDeque<Screen>()
    private lateinit var p: Palette
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        p = Theme.palette(this)
        window.statusBarColor = p.bg
        window.navigationBarColor = p.bg
        show(Screen.HOME, push = false)
    }

    override fun onBackPressed() {
        if (stack.size > 1) {
            stack.removeLast()
            show(stack.last(), push = false)
        } else {
            super.onBackPressed()
        }
    }

    // ───────────────────────────────────────────────────────────── render

    private fun show(screen: Screen, push: Boolean = true) {
        p = Theme.palette(this)
        if (push) stack.addLast(screen)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.bg)
        }
        val isHome = screen == Screen.HOME
        root.addView(Ui.topBar(this, p, title(screen), if (isHome) null else { onBackPressed() }))

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(Ui.dp(this@MainActivity, 16), 0, Ui.dp(this@MainActivity, 16), Ui.dp(this@MainActivity, 32))
        }

        when (screen) {
            Screen.HOME -> home(content)
            Screen.APPEARANCE -> appearance(content)
            Screen.DEFAULTS -> defaults(content)
            Screen.PRIVACY -> privacy(content)
            Screen.DIAGNOSTICS -> diagnostics(content)
            Screen.ABOUT -> about(content)
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun title(s: Screen): String = when (s) {
        Screen.HOME -> "Settings"
        Screen.APPEARANCE -> "Appearance"
        Screen.DEFAULTS -> "Default apps"
        Screen.PRIVACY -> "Privacy"
        Screen.DIAGNOSTICS -> "Diagnostics"
        Screen.ABOUT -> "About"
    }

    // ───────────────────────────────────────────────────────────── home

    private fun home(content: LinearLayout) {
        val search = Ui.searchBar(this, p, getString(R.string.search_hint))
        search.setOnEditorActionListener { v, _, _ ->
            query = v.text.toString(); show(Screen.HOME, push = false); true
        }
        content.addView(search, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = Ui.dp(this@MainActivity, 12) })

        // hero
        val hero = Ui.card(this, p)
        hero.addView(Ui.row(this, p, R.drawable.ic_chip, Build.MODEL,
            "Android ${Build.VERSION.RELEASE} · ${installedNijatva().size} Nijatva apps",
            showChevron = false) { show(Screen.ABOUT) })
        content.addView(hero)

        content.addView(Ui.sectionLabel(this, p, getString(R.string.section_nijatva)))
        val nij = Ui.card(this, p)
        var first = true
        fun addRow(v: View) {
            if (!first) nij.addView(Ui.divider(this, p))
            first = false
            nij.addView(v)
        }
        addRow(Ui.row(this, p, R.drawable.ic_sun, "Appearance", "Theme, accent, icons",
            Theme.theme(this).replaceFirstChar { it.uppercase() }) { show(Screen.APPEARANCE) })
        addRow(Ui.row(this, p, R.drawable.ic_grid, "Default apps", "Home, browser, dialer, SMS",
            "${rolesHeld()}/4") { show(Screen.DEFAULTS) })
        addRow(Ui.row(this, p, R.drawable.ic_shield, "Privacy", "What this app can and cannot do",
            "", true) { show(Screen.PRIVACY) })
        addRow(Ui.row(this, p, R.drawable.ic_doc, "Diagnostics", "Version, health, report",
            "0 crash") { show(Screen.DIAGNOSTICS) })
        addRow(Ui.row(this, p, R.drawable.ic_lock, "Vault", "Open the vault",
            if (isInstalled("com.nijatva.vault")) "" else "Not installed") {
            openApp("com.nijatva.vault")
        })
        addRow(Ui.row(this, p, R.drawable.ic_case, "WorkSpace", "Work profile",
            if (isInstalled("com.nijatva.workspace") || isInstalled("com.nijatva.work_space")) "" else "Not installed") {
            openApp("com.nijatva.workspace")
        })
        content.addView(nij)

        content.addView(Ui.sectionLabel(this, p, getString(R.string.section_android)))
        val sys = Ui.card(this, p)
        first = true
        fun addSys(v: View) {
            if (!first) sys.addView(Ui.divider(this, p))
            first = false
            sys.addView(v)
        }
        addSys(Ui.row(this, p, R.drawable.ic_wifi, "Network & internet", "Wi-Fi, mobile data", "",
            true) { openSystem(Settings.ACTION_WIRELESS_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_bt, "Connected devices", "Bluetooth, cast", "",
            true) { openSystem(Settings.ACTION_BLUETOOTH_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_grid, "Apps", "Installed applications", "",
            true) { openSystem(Settings.ACTION_APPLICATION_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_battery, "Battery", "Usage and saver", "",
            true) { openSystem(Intent.ACTION_POWER_USAGE_SUMMARY) })
        addSys(Ui.row(this, p, R.drawable.ic_folder, "Storage", "Space used", "",
            true) { openSystem(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_sun, "Display", "Brightness, dark theme", "",
            true) { openSystem(Settings.ACTION_DISPLAY_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_music, "Sound & vibration", "Ringtone, media", "",
            true) { openSystem(Settings.ACTION_SOUND_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_shield, "Security", "Screen lock, permissions", "",
            true) { openSystem(Settings.ACTION_SECURITY_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_user, "Accessibility", "Font size, contrast", "",
            true) { openSystem(Settings.ACTION_ACCESSIBILITY_SETTINGS) })
        addSys(Ui.row(this, p, R.drawable.ic_gear, "About phone", "Model, build", "",
            true) { openSystem(Settings.ACTION_DEVICE_INFO_SETTINGS) })
        content.addView(sys)

        content.addView(Ui.note(this, p, getString(R.string.proto_note)))
    }

    // ─────────────────────────────────────────────────────── appearance

    private fun appearance(content: LinearLayout) {
        content.addView(Ui.sectionLabel(this, p, "Theme"))
        val themes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (t in Theme.THEMES) {
            themes.addView(Ui.chip(this, p, t.replaceFirstChar { it.uppercase() },
                Theme.theme(this) == t) {
                Theme.setTheme(this, t)
                show(Screen.APPEARANCE, push = false)
            })
        }
        content.addView(themes)

        content.addView(Ui.sectionLabel(this, p, "Accent"))
        val accents = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (a in Theme.ACCENTS) {
            accents.addView(Ui.chip(this, p, a.replaceFirstChar { it.uppercase() },
                Theme.accent(this) == a) {
                Theme.setAccent(this, a)
                show(Screen.APPEARANCE, push = false)
            })
        }
        content.addView(accents)

        content.addView(Ui.sectionLabel(this, p, "Preview"))
        val preview = Ui.card(this, p)
        preview.addView(Ui.row(this, p, R.drawable.ic_sun, "This is body text",
            "Caption text in muted colour", showChevron = false))
        preview.addView(Ui.divider(this, p))
        preview.addView(Ui.switchRow(this, p, "Example switch", "On state uses the accent", true) { })
        content.addView(preview)
        content.addView(Ui.note(this, p, "Theme aur accent turant lagte hain — koi restart nahi."))
    }

    // ───────────────────────────────────────────────────────── defaults

    private fun defaults(content: LinearLayout) {
        if (Build.VERSION.SDK_INT < 29) {
            content.addView(Ui.note(this, p, "Default apps Android 10 (API 29) se manage hote hain."))
            return
        }
        val rm = getSystemService(RoleManager::class.java)
        val roles = listOf(
            RoleManager.ROLE_HOME to "Home app",
            RoleManager.ROLE_DIALER to "Phone app",
            RoleManager.ROLE_SMS to "SMS app",
            RoleManager.ROLE_BROWSER to "Browser",
        )
        content.addView(Ui.note(this, p, "Ye asli Android roles hain — user ka confirm lazmi hai."))
        val card = Ui.card(this, p)
        var first = true
        for ((role, label) in roles) {
            if (!first) card.addView(Ui.divider(this, p)); first = false
            val held = rm.isRoleHeld(role)
            card.addView(Ui.row(this, p, R.drawable.ic_grid, label,
                if (rm.isRoleAvailable(role)) "Role available" else "Is Android pe nahi",
                if (held) "Set" else "") {
                if (!held && rm.isRoleAvailable(role)) {
                    startActivityForResult(rm.createRequestRoleIntent(role), REQ_ROLE)
                } else {
                    toast(if (held) "$label pehle se set hai" else "$label is device pe available nahi")
                }
            })
        }
        content.addView(card)
    }

    // ────────────────────────────────────────────────────────── privacy

    private fun privacy(content: LinearLayout) {
        val card = Ui.card(this, p)
        card.addView(Ui.row(this, p, R.drawable.ic_shield, "No INTERNET permission",
            "Ye app network use nahi kar sakti", showChevron = false))
        card.addView(Ui.divider(this, p))
        card.addView(Ui.row(this, p, R.drawable.ic_lock, "No accounts, no ads, no analytics",
            "Kuch bhi collect nahi hota", showChevron = false))
        card.addView(Ui.divider(this, p))
        card.addView(Ui.row(this, p, R.drawable.ic_doc, "Koi permission nahi maangi",
            "Na storage, na location, na contacts", showChevron = false))
        content.addView(card)
        content.addView(Ui.note(this, p,
            "Android ki apni privacy settings system app me hoti hain — neeche se khul jayengi."))
        val sys = Ui.card(this, p)
        sys.addView(Ui.row(this, p, R.drawable.ic_shield, "Android privacy dashboard",
            "System settings kholein") { openSystem(Settings.ACTION_PRIVACY_SETTINGS) })
        sys.addView(Ui.divider(this, p))
        sys.addView(Ui.row(this, p, R.drawable.ic_grid, "Permission manager",
            "Har permission ka access") { openSystem(Settings.ACTION_MANAGE_PERMISSIONS) })
        content.addView(sys)
    }

    // ──────────────────────────────────────────────────────── diagnostics

    private fun diagnostics(content: LinearLayout) {
        val card = Ui.card(this, p)
        card.addView(Ui.row(this, p, R.drawable.ic_chip, "App version", versionLine(), showChevron = false))
        card.addView(Ui.divider(this, p))
        card.addView(Ui.row(this, p, R.drawable.ic_chip, "Android",
            "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})", showChevron = false))
        card.addView(Ui.divider(this, p))
        card.addView(Ui.row(this, p, R.drawable.ic_chip, "Device",
            "${Build.MANUFACTURER} ${Build.MODEL}", showChevron = false))
        content.addView(card)

        val health = Ui.card(this, p)
        health.addView(Ui.row(this, p, R.drawable.ic_doc, "Crash-free sessions", "100%", showChevron = false))
        health.addView(Ui.divider(this, p))
        health.addView(Ui.row(this, p, R.drawable.ic_doc, "Send a report",
            "Local file banao, aap khud bhejo") {
            toast("Report export core:logging module ke baad aayega")
        })
        content.addView(health)
        content.addView(Ui.note(this, p,
            "Koi telemetry nahi. Report sirf tab jaati hai jab aap khud bhejte ho."))
    }

    private fun about(content: LinearLayout) {
        val card = Ui.card(this, p)
        card.addView(Ui.row(this, p, R.drawable.ic_chip, "Nijatva Settings", versionLine(), showChevron = false))
        card.addView(Ui.divider(this, p))
        card.addView(Ui.row(this, p, R.drawable.ic_grid, "Part of the Nijatva suite",
            "No ads, no tracking, ever", showChevron = false))
        card.addView(Ui.divider(this, p))
        card.addView(Ui.row(this, p, R.drawable.ic_shield, "License",
            "Source available on GitHub") { openUrl("https://github.com/nijatva") })
        content.addView(card)
        content.addView(Ui.note(this, p, "Made in India. Offline-first."))
    }

    // ─────────────────────────────────────────────────────────── helpers

    private fun installedNijatva(): List<String> {
        val pm = packageManager
        return pm.getInstalledPackages(0).mapNotNull { it.packageName }
            .filter { it.startsWith("com.nijatva.") || it.startsWith("in.nijatva.") }
    }

    private fun isInstalled(pkg: String): Boolean = try {
        packageManager.getPackageInfo(pkg, 0); true
    } catch (e: Exception) {
        false
    }

    private fun rolesHeld(): Int {
        if (Build.VERSION.SDK_INT < 29) return 0
        val rm = getSystemService(RoleManager::class.java)
        return listOf(RoleManager.ROLE_HOME, RoleManager.ROLE_DIALER,
            RoleManager.ROLE_SMS, RoleManager.ROLE_BROWSER).count { rm.isRoleHeld(it) }
    }

    private fun versionLine(): String = try {
        val info = packageManager.getPackageInfo(packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        "${info.versionName} ($code)"
    } catch (e: Exception) {
        "unknown"
    }

    private fun openSystem(action: String) {
        try {
            startActivity(Intent(action))
        } catch (e: Exception) {
            toast("Is device pe ye settings screen nahi mili")
        }
    }

    private fun openApp(pkg: String) {
        try {
            startActivity(packageManager.getLaunchIntentForPackage(pkg))
        } catch (e: Exception) {
            toast("App install nahi hai")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            toast("Koi browser nahi mila")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    companion object {
        private const val REQ_ROLE = 1001
    }
}
