package com.nijatva.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Every Nijatva app on the phone, in one list.
 *
 * This is the screen that makes the suite feel like a system rather than a folder of apps: one
 * place that knows what is installed, what version it is, and whether the phone can reach it.
 *
 * It reads the package list, nothing else. No network, no analytics, and no app's data.
 */
private data class SuiteApp(
    val label: String,
    val pkg: String,
    val version: String,
    val permissions: Int,
    val isLauncher: Boolean,
)

@Composable
fun AppsScreen() {
    val context = LocalContext.current
    val apps = remember { installedSuiteApps(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 24.dp),
    ) {
        if (apps.isEmpty()) {
            Note("No Nijatva apps found on this device.")
            return@Column
        }

        SectionLabel("${apps.size} installed")
        SettingCard {
            apps.forEachIndexed { index, app ->
                if (index > 0) Divider()
                SettingRow(
                    icon = null,
                    title = app.label,
                    subtitle = buildString {
                        append(app.pkg)
                        if (app.version.isNotEmpty()) append("  ·  v").append(app.version)
                        if (app.permissions > 0) {
                            append("  ·  ").append(app.permissions).append(" permission")
                            if (app.permissions != 1) append("s")
                        } else {
                            append("  ·  no permissions")
                        }
                    },
                    chevron = true,
                    onClick = { openApp(context, app.pkg) },
                )
            }
        }

        Note(
            "Tap an app to open it. Its own Appearance screen is inside the app, " +
                "under Settings → Appearance.",
        )

        Spacer(Modifier.height(8.dp))

        SectionLabel("What this list is not")
        SettingCard {
            SettingRow(
                icon = null,
                title = "Not a permission manager",
                subtitle = "Each app's permissions are shown, not changed here",
                chevron = false,
            )
            Divider()
            SettingRow(
                icon = null,
                title = "Not a store",
                subtitle = "Updates come from Nijatva Appstore",
                chevron = false,
            )
        }
    }
}

/** Everything that is part of the suite, by package prefix, minus this app. */
private fun installedSuiteApps(context: Context): List<SuiteApp> {
    val pm = context.packageManager
    val self = context.packageName

    val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
    return packages.mapNotNull { info ->
        val pkg = info.packageName
        val ours = pkg.startsWith("com.nijatva.") || pkg.startsWith("in.nijatva.")
        if (!ours || pkg == self) return@mapNotNull null

        val label = runCatching {
            pm.getApplicationLabel(info.applicationInfo!!).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))

        SuiteApp(
            label = label,
            pkg = pkg,
            version = info.versionName.orEmpty(),
            permissions = info.requestedPermissions?.size ?: 0,
            isLauncher = pm.getLaunchIntentForPackage(pkg) != null,
        )
    }.sortedBy { it.label.lowercase() }
}

private fun openApp(context: Context, pkg: String) {
    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
    if (launch != null) {
        runCatching { context.startActivity(launch) }
        return
    }
    // Installed but not launchable: the app's own info page is the useful place to land.
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
