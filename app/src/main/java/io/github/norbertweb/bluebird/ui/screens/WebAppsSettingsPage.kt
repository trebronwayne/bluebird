package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Globe
import io.github.norbertweb.bluebird.webapps.WebApkInfo
import io.github.norbertweb.bluebird.webapps.WebApks
import io.github.norbertweb.bluebird.webapps.WebAppLaunchMode
import io.github.norbertweb.bluebird.webapps.WebAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val USE_DEFAULT = "Use default"

/** Settings > Web apps & freeform. */
@Composable
internal fun WebAppsSettings(a: ScreenArgs) {
    val ctx = a.ctx
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version     // re-read prefs whenever anything changes
    var apps by remember { mutableStateOf<List<WebApkInfo>>(emptyList()) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { WebApks.scan(ctx) } }

    val modeLabels = WebAppLaunchMode.entries.map { it.label }
    fun modeOf(label: String) = WebAppLaunchMode.entries.first { it.label == label }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroup("Web apps installed from Chrome or Edge", a) {
            SDropdown(
                icon = FluentIcons.Regular.Apps,
                label = "Open web apps",
                sub = "Chrome-installed apps can run inside a Bluebird window (taskbar, Start and desktop all work), as a freeform Android window, or the normal full-screen way.",
                options = modeLabels,
                selected = WebAppSettings.defaultMode(ctx).label,
                a = a,
                onSelect = { WebAppSettings.setDefaultMode(ctx, modeOf(it)) }
            )
        }

        SettingsGroup("Freeform windows", a) {
            SToggle(
                icon = FluentIcons.Regular.Desktop,
                label = "Open all Android apps in freeform windows",
                sub = "Every app you start from Bluebird opens as a resizable window instead of full screen.",
                a = a,
                checked = WebAppSettings.freeformAllApps(ctx),
                onToggle = { WebAppSettings.setFreeformAllApps(ctx, !WebAppSettings.freeformAllApps(ctx)) }
            )
            SSlider(
                icon = FluentIcons.Regular.Desktop,
                label = "Starting window size",
                sub = "Percentage of the screen a freeform window opens at.",
                value = WebAppSettings.freeformPercent(ctx) / 100f,
                range = 0.4f..0.95f,
                valueLabel = "${WebAppSettings.freeformPercent(ctx)}%",
                a = a,
                onValueChange = { WebAppSettings.setFreeformPercent(ctx, (it * 100).toInt()) }
            )
            Text(
                "Android only honours freeform windows when the device allows it. On most phones and tablets turn on Settings > Developer options > Enable freeform windows (and Force activities to be resizable), then restart. Otherwise apps simply open full screen.",
                color = a.textColor.copy(alpha = 0.7f), fontSize = (12 * a.scale).sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        SettingsGroup("Web apps on this device (${apps.size})", a) {
            if (apps.isEmpty()) {
                Text(
                    "No Chrome-installed web apps found. In Chrome open a site, choose the menu > Install app, then come back here.",
                    color = a.textColor.copy(alpha = 0.75f), fontSize = (13 * a.scale).sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
            apps.forEach { app ->
                SDropdown(
                    icon = FluentIcons.Regular.Globe,
                    label = app.name,
                    sub = app.host,
                    options = listOf(USE_DEFAULT) + modeLabels,
                    selected = WebAppSettings.overrideFor(ctx, app.packageName)?.label ?: USE_DEFAULT,
                    a = a,
                    onSelect = { WebAppSettings.setOverride(ctx, app.packageName, if (it == USE_DEFAULT) null else modeOf(it)) }
                )
            }
        }
    }
}
