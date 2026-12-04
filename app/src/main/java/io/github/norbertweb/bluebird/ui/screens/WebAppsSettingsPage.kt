package io.github.norbertweb.bluebird.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Globe
import io.github.norbertweb.bluebird.AppActions
import io.github.norbertweb.bluebird.webapps.ExternalLinkMode
import io.github.norbertweb.bluebird.webapps.WebAppData
import io.github.norbertweb.bluebird.webapps.WebAppEntry
import io.github.norbertweb.bluebird.webapps.WebAppIcons
import io.github.norbertweb.bluebird.webapps.WebAppLaunchMode
import io.github.norbertweb.bluebird.webapps.WebAppLauncher
import io.github.norbertweb.bluebird.webapps.WebAppSettings
import io.github.norbertweb.bluebird.webapps.WebApps
import io.github.norbertweb.bluebird.webapps.WebAppsRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val USE_DEFAULT = "Use default"
private const val MOBILE = "Mobile site"
private const val DESKTOP = "Desktop site"

/** Settings > Web apps & freeform. */
@Composable
internal fun WebAppsSettings(a: ScreenArgs) {
    val ctx = a.ctx
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version     // re-read prefs whenever anything changes
    var entries by remember { mutableStateOf<List<WebAppEntry>>(emptyList()) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) { entries = withContext(Dispatchers.IO) { WebApps.all(ctx) } }
    LaunchedEffect(Unit) { WebAppsRegistry.changes.collect { reload++ } }       // installs/uninstalls from the browser

    val modeLabels = WebAppLaunchMode.entries.map { it.label }
    fun modeOf(label: String) = WebAppLaunchMode.entries.first { it.label == label }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsGroup("Defaults for every web app", a) {
            SDropdown(
                icon = FluentIcons.Regular.Apps, label = "Open web apps",
                sub = "In a Bluebird window the app gets its own taskbar entry and can be pinned to Start or the desktop. Each app can override this below.",
                options = modeLabels, selected = WebAppSettings.defaultMode(ctx).label, a = a,
                onSelect = { WebAppSettings.setDefaultMode(ctx, modeOf(it)) }
            )
            SDropdown(
                icon = FluentIcons.Regular.Desktop, label = "Site layout",
                sub = "Desktop site loads the full computer version of websites.",
                options = listOf(MOBILE, DESKTOP), selected = if (WebAppSettings.defaultDesktop(ctx)) DESKTOP else MOBILE, a = a,
                onSelect = { WebAppSettings.setDefaultDesktop(ctx, it == DESKTOP) }
            )
            SDropdown(
                icon = FluentIcons.Regular.Globe, label = "Links that leave an app",
                sub = "Sign-in pages (Google, Microsoft, ...) always stay inside the app. This is where other outside links open.",
                options = ExternalLinkMode.entries.map { it.label }, selected = WebAppSettings.externalLinks(ctx).label, a = a,
                onSelect = { l -> WebAppSettings.setExternalLinks(ctx, ExternalLinkMode.entries.first { it.label == l }) }
            )
        }

        SettingsGroup("Freeform windows", a) {
            SToggle(
                icon = FluentIcons.Regular.Desktop, label = "Open all Android apps in freeform windows",
                sub = "Every app you start from Bluebird opens as a resizable window instead of full screen.", a = a,
                checked = WebAppSettings.freeformAllApps(ctx),
                onToggle = { WebAppSettings.setFreeformAllApps(ctx, !WebAppSettings.freeformAllApps(ctx)) }
            )
            SSlider(
                icon = FluentIcons.Regular.Desktop, label = "Starting window size",
                sub = "Percentage of the screen a freeform window opens at.",
                value = WebAppSettings.freeformPercent(ctx) / 100f, range = 0.4f..0.95f,
                valueLabel = "${WebAppSettings.freeformPercent(ctx)}%", a = a,
                onValueChange = { WebAppSettings.setFreeformPercent(ctx, (it * 100).toInt()) }
            )
            Text(
                "Android only honours freeform windows when the device allows it. Turn on Settings > Developer options > Enable freeform windows (and Force activities to be resizable), then restart. Otherwise apps open full screen.",
                color = a.textColor.copy(alpha = 0.7f), fontSize = (12 * a.scale).sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        if (entries.isEmpty()) {
            SettingsGroup("Web apps", a) {
                Text(
                    "No web apps yet. Install one from Bluebird Browser (Menu › Apps › Install this site as an app), or in Chrome (menu › Install app).",
                    color = a.textColor.copy(alpha = 0.75f), fontSize = (13 * a.scale).sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
        entries.forEach { e -> WebAppCard(e, a, modeLabels, ::modeOf) { reload++ } }
    }
}

@Composable
private fun WebAppCard(e: WebAppEntry, a: ScreenArgs, modeLabels: List<String>, modeOf: (String) -> WebAppLaunchMode, onChanged: () -> Unit) {
    val ctx = a.ctx
    val icon by produceState<Bitmap?>(null, e.key) { value = withContext(Dispatchers.IO) { WebAppIcons.forEntry(ctx, e) } }
    SettingsGroup(e.name, a) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            icon?.let { Image(it.asImageBitmap(), null, Modifier.size(40.dp).clip(RoundedCornerShape(9.dp))) } ?: Spacer(Modifier.size(40.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(e.kind.label, color = a.accent, fontSize = (12 * a.scale).sp)
                Text(e.host, color = a.textColor.copy(alpha = 0.7f), fontSize = (12 * a.scale).sp)
            }
        }
        SDropdown(
            icon = FluentIcons.Regular.Apps, label = "Open in",
            sub = "Overrides the default for this app only.",
            options = listOf(USE_DEFAULT) + modeLabels,
            selected = WebAppSettings.overrideFor(ctx, e.key)?.label ?: USE_DEFAULT, a = a,
            onSelect = { WebAppSettings.setOverride(ctx, e.key, if (it == USE_DEFAULT) null else modeOf(it)) }
        )
        SDropdown(
            icon = FluentIcons.Regular.Desktop, label = "Site layout",
            sub = "Desktop site loads the computer version of this app's website. Only applies to Bluebird windows.",
            options = listOf(USE_DEFAULT, MOBILE, DESKTOP),
            selected = when (WebAppSettings.desktopOverride(ctx, e.key)) { null -> USE_DEFAULT; true -> DESKTOP; false -> MOBILE }, a = a,
            onSelect = { WebAppSettings.setDesktopOverride(ctx, e.key, when (it) { DESKTOP -> true; MOBILE -> false; else -> null }) }
        )
        ActionRow("Clear cache", "Frees saved files. Shared by all web apps in Bluebird. You stay signed in.", a) {
            WebAppData.clearCache(ctx); Toast.makeText(ctx, "Cache cleared", Toast.LENGTH_SHORT).show()
        }
        ActionRow("Clear app data", "Signs out of ${e.host} and removes its saved data and offline files.", a) {
            WebAppData.clearAppData(e); Toast.makeText(ctx, "${e.name} data cleared", Toast.LENGTH_SHORT).show()
        }
        if (e.kind == WebAppEntry.Kind.CHROME) {
            ActionRow("Open the real Chrome app", "Ignores Bluebird's window settings.", a) { WebAppLauncher.launchAndroid(ctx, e.key) }
            ActionRow("Uninstall", "Removes the app from Android.", a) { AppActions.requestUninstall(ctx, e.key); onChanged() }
        } else {
            ActionRow("Uninstall", "Removes it from Start, the taskbar and the desktop.", a) {
                WebAppLauncher.uninstallPwa(ctx, e.pwaId.orEmpty()); onChanged()
            }
        }
    }
}

@Composable
private fun ActionRow(label: String, sub: String, a: ScreenArgs, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(label, color = a.accent, fontSize = (14 * a.scale).sp)
        Text(sub, color = a.textColor.copy(alpha = 0.65f), fontSize = (12 * a.scale).sp)
    }
}
