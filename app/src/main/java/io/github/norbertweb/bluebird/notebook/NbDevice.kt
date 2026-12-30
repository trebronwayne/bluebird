package io.github.norbertweb.bluebird.notebook

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.norbertweb.bluebird.i18n.ui
import kotlinx.coroutines.delay

// ============================================================================================
// NbDevice.kt — the "On this device" scan panel: permission prompt, live progress, last-scan
// summary, the rescan recommendation and the auto-scan switch.
// ============================================================================================

/** Human text for a finished scan, used by toasts and the summary card. */
internal fun nbScanSummary(context: android.content.Context, d: NbScanDiff): String {
    val parts = ArrayList<String>()
    parts.add("${d.total} " + ui(context, "files found"))
    if (d.added > 0) parts.add("${d.added} " + ui(context, "new"))
    if (d.removed > 0) parts.add("${d.removed} " + ui(context, "removed"))
    if (d.missing > 0) parts.add("${d.missing} " + ui(context, "missing"))
    return parts.joinToString(" · ")
}

/** Runs a scan and reports the result as a toast. Safe to call from any screen. */
internal fun nbRunScan(context: android.content.Context, toasts: NbToasts, silent: Boolean = false) {
    NbScanner.start(context) { diff ->
        if (diff != null) {
            if (!silent || diff.added > 0 || diff.removed > 0 || diff.missing > 0) toasts.show(nbScanSummary(context, diff))
        } else if (NbScanner.lastError == "access") {
            toasts.show(ui(context, "Allow access to all files to scan this device"))
        }
    }
}

@Composable
internal fun NbScanPanel(modifier: Modifier = Modifier) {
    val c = LocalNb.current
    val context = LocalContext.current
    val toasts = LocalNbToasts.current
    val prefs = NbStore.prefs

    var access by remember { mutableStateOf(NbScanner.hasAccess(context)) }
    // The permission is granted on a system screen; notice when the user comes back.
    LaunchedEffect(access) {
        while (!access) {
            delay(1200)
            access = NbScanner.hasAccess(context)
        }
    }
    val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        access = granted || NbScanner.hasAccess(context)
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            !access -> NbCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(NbIcons.Scan, null, Modifier.size(22.dp), tint = c.accent)
                    NbText(ui("Find all your documents"), Modifier.padding(start = 12.dp), weight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
                NbText(
                    ui("Allow access to all files and Notebook can find every PDF and document on this device. Nothing is uploaded or changed."),
                    color = c.text2, size = NbType.Caption,
                )
                Spacer(Modifier.height(12.dp))
                NbButton(ui("Allow access"), {
                    val intent = NbScanner.accessSettingsIntent(context)
                    if (intent != null) runCatching { context.startActivity(intent) }
                    else legacyPermission.launch(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                }, accent = true)
            }

            NbScanner.running -> NbCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NbText(ui("Scanning…"), Modifier.weight(1f), weight = FontWeight.SemiBold)
                    NbButton(ui("Cancel"), { NbScanner.cancel() })
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = c.accent, trackColor = c.controlFill)
                Spacer(Modifier.height(8.dp))
                NbText(
                    "${NbScanner.filesFound} " + ui("documents found") + " · ${NbScanner.dirsScanned} " + ui("folders checked"),
                    size = NbType.Caption, color = c.text2,
                )
            }

            else -> NbCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        NbText(
                            if (prefs.lastScan == 0L) ui("Find all your documents") else ui("Device scan"),
                            weight = FontWeight.SemiBold,
                        )
                        NbText(
                            if (prefs.lastScan == 0L) ui("Search this device for PDFs, documents and other files in seconds.")
                            else ui("Last scan") + " " + nbFullDate(prefs.lastScan) + " · ${prefs.scanTotal} " + ui("files") +
                                " · " + String.format("%.1f", prefs.scanMs / 1000.0) + " s",
                            size = NbType.Caption, color = c.text2,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    NbButton(
                        if (prefs.lastScan == 0L) ui("Scan now") else ui("Scan again"),
                        { nbRunScan(context, toasts) }, accent = true, icon = NbIcons.Scan,
                    )
                }
                if (NbStore.ignored.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    NbText(
                        ui("Restore hidden files") + " (${NbStore.ignored.size})",
                        Modifier.clickable { NbStore.clearIgnored(); toasts.show(ui(context, "Hidden files will return on the next scan")) },
                        size = NbType.Caption, color = c.accent,
                    )
                }
                if (prefs.lastScan > 0L && (prefs.scanAdded > 0 || prefs.scanRemoved > 0)) {
                    Spacer(Modifier.height(6.dp))
                    NbText(
                        "+${prefs.scanAdded} " + ui("new") + " · −${prefs.scanRemoved} " + ui("removed") + " " + ui("in the last scan"),
                        size = NbType.Caption, color = c.text3,
                    )
                }
            }
        }

        // Recommendation: files change outside the app, so keep the library in sync.
        if (access && !NbScanner.running) {
            val stale = NbScanner.isStale()
            NbCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(NbIcons.Info, null, Modifier.size(18.dp), tint = if (stale) c.caution else c.accent)
                    NbText(
                        if (stale) ui("Time to rescan. Files get added, moved and deleted outside Notebook, so scan about once a week to keep this list accurate.")
                        else ui("Tip: scan again after you download or delete files. Files that disappear are flagged, never silently lost."),
                        Modifier.weight(1f).padding(start = 12.dp), size = NbType.Caption, color = c.text2,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NbText(ui("Auto-scan when I open Notebook (at most once a day)"), Modifier.weight(1f), size = NbType.Caption)
                    NbSwitch(prefs.autoScan, { on -> NbStore.updatePrefs { it.copy(autoScan = on) } })
                }
            }
        }
    }
}
