package io.github.norbertweb.bluebird.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Add
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.Code
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Globe
import fluent.ui.system.icons.regular.Open
import io.github.norbertweb.bluebird.AppActions
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.BpkPackageManager
import io.github.norbertweb.bluebird.ui.components.BpkReminderPrefs
import io.github.norbertweb.bluebird.ui.components.InstalledBpkApp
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

// ─────────────────────────────────────────────────────────────────────────────
// APPS
//
// Apps (hub)
//   ├─ Installed apps          BPK apps: search, sort, list ─▶ App detail (info, permissions, reinstall, uninstall)
//   ├─ Web apps                list ─▶ Web app detail (open mode, site layout, clear data, uninstall)
//   ├─ Web app defaults        defaults that every web app inherits
//   ├─ Freeform windows
//   └─ Build apps for Bluebird developer guide links
//
// Lists show one compact row per app. Everything else about an app lives on its own screen, so nothing is
// "all open at once".
//
// PLACEHOLDERS for your system (search "HOOK"):
//   • SettingsHooks.openBpkApp      — launch an installed BPK app (the button stays disabled until you set it)
//   • per-permission switches       — permissions are shown as declared in the manifest; granting/revoking
//                                     needs your permission store
// ─────────────────────────────────────────────────────────────────────────────

/** HOOK: set these from the part of your system that owns launching and permissions. */
internal object SettingsHooks {
    /** Launch an installed BPK app. Null = the "Open" button is disabled. */
    var openBpkApp: ((android.content.Context, InstalledBpkApp) -> Unit)? = null
}

private const val USE_DEFAULT = "Use default"
private const val MOBILE = "Mobile site"
private const val DESKTOP = "Desktop site"

@Composable
internal fun AppsSettingsPage(a: ScreenArgs) {
    val parts = a.subParts
    when (parts.firstOrNull()) {
        "installed" -> if (parts.size > 1) BpkAppDetail(a, parts[1]) else BpkInstalledList(a)
        "webapps" -> if (parts.size > 1) WebAppDetail(a, parts[1]) else WebAppsList(a)
        "webdefaults" -> WebDefaultsPage(a)
        "freeform" -> FreeformPage(a)
        "develop" -> DevelopPage(a)
        else -> AppsHub(a)
    }
}

// ── Small helpers ────────────────────────────────────────────────────────────

private fun dirSize(f: File): Long =
    runCatching { f.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)

private fun fmtSize(b: Long): String = when {
    b >= 1L shl 30 -> String.format("%.1f GB", b / 1073741824.0)
    b >= 1L shl 20 -> String.format("%.1f MB", b / 1048576.0)
    b >= 1024L -> "${b / 1024} KB"
    else -> "$b B"
}

private fun fmtDate(ms: Long): String =
    if (ms <= 0L) "" else DateFormat.getDateInstance(DateFormat.SHORT).format(Date(ms))

private fun prettyPermission(name: String): String =
    name.replace('.', ' ').replace('_', ' ').replace('-', ' ').trim().replaceFirstChar { it.uppercase() }

@Composable
private fun BpkIcon(a: ScreenArgs, app: InstalledBpkApp, size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(if (size > 40.dp) 8.dp else 4.dp)).background(a.w.subtleHover)) {
        AsyncImage(File(app.iconPath), null, Modifier.size(size), contentScale = ContentScale.Fit)
    }
}

@Composable
private fun WebIcon(a: ScreenArgs, e: WebAppEntry, size: Dp) {
    val ctx = a.ctx
    val icon by produceState<Bitmap?>(null, e.key) { value = withContext(Dispatchers.IO) { WebAppIcons.forEntry(ctx, e) } }
    Box(Modifier.size(size).clip(RoundedCornerShape(if (size > 40.dp) 8.dp else 4.dp)).background(a.w.subtleHover)) {
        icon?.let { Image(it.asImageBitmap(), null, Modifier.size(size)) }
    }
}

/** "⋯" button with a menu under it. */
@Composable
private fun MoreMenu(a: ScreenArgs, content: @Composable (close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        WinIconButton(a, WinIcons.More, { open = true }, size = 32.dp, iconSize = 16.dp, tint = a.w.text2)
        if (open) WinFlyout(a, onDismiss = { open = false }, minWidth = 160.dp) { content { open = false } }
    }
}

// ── Hub ──────────────────────────────────────────────────────────────────────

@Composable
private fun AppsHub(a: ScreenArgs) {
    val ctx = a.ctx
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version
    val bpkCount by produceState(-1, ctx) {
        value = withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).apps().size }.getOrDefault(0) }
    }
    val webCount by produceState(-1, ctx) {
        value = withContext(Dispatchers.IO) { runCatching { WebApps.all(ctx).size }.getOrDefault(0) }
    }
    fun countText(n: Int, one: String, many: String) = when {
        n < 0 -> ""
        n == 1 -> ui(one)
        else -> ui(many.replace("%d", n.toString()))
    }
    WinStack {
        WinCard(
            a, ui("Installed apps"),
            description = listOf(countText(bpkCount, "1 BPK app", "%d BPK apps"), ui("Manage and uninstall BPK apps")).filter { it.isNotEmpty() }.joinToString(" · "),
            icon = FluentIcons.Regular.Apps, chevron = true, onClick = { a.onSub("installed") }
        )
        WinCard(
            a, ui("Web apps"),
            description = listOf(countText(webCount, "1 web app", "%d web apps"), ui("Chrome web apps and sites")).filter { it.isNotEmpty() }.joinToString(" · "),
            icon = FluentIcons.Regular.Globe, chevron = true, onClick = { a.onSub("webapps") }
        )
    }
    WinSection(a, ui("Advanced app settings")) {
        WinCard(a, ui("Web app defaults"), description = ui("Open mode, site layout, links"), icon = FluentIcons.Regular.Desktop, chevron = true, onClick = { a.onSub("webdefaults") })
        WinCard(a, ui("Freeform windows"), description = ui("Window size and behavior"), icon = FluentIcons.Regular.Desktop, chevron = true, onClick = { a.onSub("freeform") })
        WinCard(a, ui("Build apps for Bluebird"), description = ui("BPK developer guide and reminders"), icon = FluentIcons.Regular.Code, chevron = true, onClick = { a.onSub("develop") })
    }
}

// ── BPK: installed apps list ─────────────────────────────────────────────────

@Composable
private fun BpkInstalledList(a: ScreenArgs) {
    val ctx = a.ctx
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf<List<InstalledBpkApp>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("Name") }
    var installing by remember { mutableStateOf(false) }
    var installError by remember { mutableStateOf<String?>(null) }
    var removeTarget by remember { mutableStateOf<InstalledBpkApp?>(null) }

    LaunchedEffect(reload) {
        apps = withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).apps() }.getOrDefault(emptyList()) }
        loaded = true
    }
    val sizes by produceState<Map<String, Long>>(emptyMap(), apps) {
        value = withContext(Dispatchers.IO) { apps.associate { it.id to dirSize(File(it.installDir)) } }
    }

    // Install from a .bpk file: copy it out of the picker, then hand it to BpkPackageManager.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            installing = true; installError = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val tmp = File(ctx.cacheDir, "install_${System.currentTimeMillis()}.bpk")
                    ctx.contentResolver.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                        ?: error("Could not read the file")
                    try { BpkPackageManager(ctx).install(tmp) } finally { tmp.delete() }
                }
            }
            installing = false
            result.onSuccess { reload++ }.onFailure { installError = it.message ?: "Install failed" }
        }
    }

    WinCard(
        a, ui("Install a BPK app"), description = ui("Choose a .bpk package from your device"),
        icon = FluentIcons.Regular.Add, stack = true
    ) {
        WinButton(a, if (installing) ui("Installing…") else ui("Choose file"), { picker.launch("*/*") }, accent = true, enabled = !installing, minWidth = 120.dp)
    }
    installError?.let { WinInfoBar(a, it, title = ui("Couldn't install this package")) }

    val shown = remember(apps, query, sort, sizes) {
        val q = query.trim()
        val f = if (q.isEmpty()) apps else apps.filter { it.name.contains(q, true) || it.publisher.contains(q, true) }
        when (sort) {
            "Size" -> f.sortedByDescending { sizes[it.id] ?: 0L }
            "Install date" -> f.sortedByDescending { it.installedAt }
            else -> f.sortedBy { it.name.lowercase() }
        }
    }

    // Search + sort, like Windows 11's Installed apps.
    if (a.compact) {
        WinSearchBox(a, query, { query = it }, Modifier.fillMaxWidth(), placeholder = ui("Search apps"))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WinText(ui("Sort by:"), a, type = WinType.Caption, color = a.w.text2)
            Spacer(Modifier.width(8.dp))
            WinDropdown(a, listOf("Name", "Size", "Install date"), sort, { sort = it }, label = { ui(it) }, minWidth = 140.dp)
        }
    } else {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WinSearchBox(a, query, { query = it }, Modifier.weight(1f), placeholder = ui("Search apps"))
            WinText(ui("Sort by:"), a, type = WinType.Caption, color = a.w.text2)
            WinDropdown(a, listOf("Name", "Size", "Install date"), sort, { sort = it }, label = { ui(it) }, minWidth = 140.dp)
        }
    }

    if (loaded) {
        WinText(
            if (shown.size == 1) ui("1 app found") else ui("${shown.size} apps found"),
            a, type = WinType.Caption, color = a.w.text2
        )
    }

    if (loaded && shown.isEmpty()) {
        WinInfoBar(
            a,
            if (apps.isEmpty()) ui("No BPK apps are installed yet. Use Choose file above to install one.")
            else ui("No apps match your search.")
        )
    }

    WinStack {
        shown.forEach { app ->
            val size = sizes[app.id]
            val meta = listOf(
                app.version, app.publisher, fmtDate(app.installedAt),
                if (a.compact && size != null) fmtSize(size) else ""
            ).filter { it.isNotBlank() }.joinToString("  |  ")
            WinCard(
                a, app.name, description = meta, leading = { BpkIcon(a, app, 32.dp) },
                onClick = { a.onSub("installed/${app.id}") }
            ) {
                if (!a.compact && size != null) WinText(fmtSize(size), a, type = WinType.Caption, color = a.w.text2)
                MoreMenu(a) { close ->
                    WinMenuItem(a, ui("App details"), { close(); a.onSub("installed/${app.id}") })
                    WinMenuItem(a, ui("Uninstall"), { close(); removeTarget = app }, danger = true)
                }
            }
        }
    }

    removeTarget?.let { app ->
        WinDialog(
            a, ui("Uninstall ${app.name}?"),
            ui("This app and its data will be removed from Bluebird."),
            primaryText = ui("Uninstall"),
            onPrimary = {
                val id = app.id
                removeTarget = null
                scope.launch {
                    withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).uninstall(id) } }
                    reload++
                }
            },
            onDismiss = { removeTarget = null }
        )
    }
}

// ── BPK: app detail ──────────────────────────────────────────────────────────

@Composable
private fun BpkAppDetail(a: ScreenArgs, appId: String) {
    val ctx = a.ctx
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    var app by remember { mutableStateOf<InstalledBpkApp?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }
    val msgReinstalled = ui("Reinstalled.")
    val msgPackageMissing = ui("The saved package was not found.")
    val msgReinstallFailed = ui("Reinstall failed")

    LaunchedEffect(appId, reload) {
        app = withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).apps().firstOrNull { it.id == appId } }.getOrNull() }
        loaded = true
    }
    val current = app
    LaunchedEffect(current?.name) { current?.let { a.setSubTitle("installed/$appId", it.name) } }

    if (current == null) {
        if (loaded) {
            WinInfoBar(a, ui("This app is no longer installed."))
            WinButton(a, ui("Back to installed apps"), { a.onSub("installed") })
        }
        return
    }

    val manifest by produceState<io.github.norbertweb.bluebird.ui.components.BpkManifest?>(null, current.installDir, current.version) {
        value = withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).readManifestFromInstall(File(current.installDir)) }.getOrNull() }
    }
    val size by produceState<Long?>(null, current.installDir, current.version) {
        value = withContext(Dispatchers.IO) { dirSize(File(current.installDir)) }
    }

    // Header
    WinCard(
        a, current.name, description = listOf(current.publisher, "v${current.version}").filter { it.isNotBlank() }.joinToString("  |  "),
        leading = { BpkIcon(a, current, 48.dp) }, stack = true
    ) {
        val open = SettingsHooks.openBpkApp
        // HOOK: SettingsHooks.openBpkApp
        WinButton(a, ui("Open"), { open?.invoke(ctx, current) }, accent = true, enabled = open != null, minWidth = 96.dp)
    }
    message?.let { WinInfoBar(a, it) }

    WinSection(a, ui("App information")) {
        WinInfoRow(a, ui("Version"), current.version)
        WinInfoRow(a, ui("Publisher"), current.publisher)
        if (current.installedAt > 0) WinInfoRow(a, ui("Installed on"), fmtDate(current.installedAt))
        size?.let { WinInfoRow(a, ui("Size"), fmtSize(it)) }
        WinInfoRow(a, ui("Install location"), current.installDir, onCopy = { copyToClipboard(ctx, current.installDir) })
        WinInfoRow(a, ui("App ID"), current.id, onCopy = { copyToClipboard(ctx, current.id) })
    }

    val m = manifest
    if (m != null && (m.description.isNotBlank() || m.homepage.isNotBlank())) {
        WinSection(a, ui("About this app")) {
            if (m.description.isNotBlank()) WinCard(a, ui("Description"), description = m.description)
            if (m.homepage.isNotBlank()) {
                WinCard(a, ui("Website"), description = m.homepage, icon = FluentIcons.Regular.Globe, external = true, onClick = { AppLinks.openUrl(ctx, m.homepage) })
            }
        }
    }

    // Permissions are what the package declares in its manifest.
    // HOOK: switches for granting / revoking need your permission store; until then they are listed read-only.
    WinSection(a, ui("Permissions")) {
        val perms = m?.permissions.orEmpty()
        if (m != null && perms.isEmpty()) {
            WinCard(a, if (m.permissionsDeclared) ui("This app doesn't request any permissions") else ui("This app doesn't declare permissions"), icon = WinIcons.Lock)
        }
        perms.forEach { p ->
            WinCard(a, prettyPermission(p), description = p, icon = WinIcons.Lock) { WinChip(a, ui("Declared")) }
        }
    }

    WinSection(a, ui("Manage")) {
        if (current.canReinstall) {
            WinCard(
                a, ui("Reinstall"), description = ui("Repair this app from its saved package. Your files stay."),
                icon = FluentIcons.Regular.ArrowClockwise, stack = true
            ) {
                WinButton(a, if (working) ui("Working…") else ui("Reinstall"), {
                    scope.launch {
                        working = true; message = null
                        val r = withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).reinstall(current.id) } }
                        working = false
                        r.onSuccess { message = if (it != null) msgReinstalled else msgPackageMissing; reload++ }
                            .onFailure { message = it.message ?: msgReinstallFailed }
                    }
                }, enabled = !working, minWidth = 120.dp)
            }
        }
        WinCard(
            a, ui("Uninstall"), description = ui("Remove this app and its data from Bluebird."),
            icon = WinIcons.Trash, stack = true
        ) { WinButton(a, ui("Uninstall"), { confirmRemove = true }, enabled = !working, minWidth = 120.dp) }
    }

    if (confirmRemove) {
        WinDialog(
            a, ui("Uninstall ${current.name}?"), ui("This app and its data will be removed from Bluebird."),
            primaryText = ui("Uninstall"),
            onPrimary = {
                confirmRemove = false
                scope.launch {
                    withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).uninstall(current.id) } }
                    a.onSub("installed")
                }
            },
            onDismiss = { confirmRemove = false }
        )
    }
}

private fun copyToClipboard(ctx: android.content.Context, text: String) {
    runCatching {
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("Bluebird", text))
    }
}

// ── Web apps ─────────────────────────────────────────────────────────────────

/** Loads the web app list and reloads when installs/uninstalls happen elsewhere. */
@Composable
private fun rememberWebApps(a: ScreenArgs, reloadKey: Int = 0): Pair<List<WebAppEntry>, Boolean> {
    val ctx = a.ctx
    var entries by remember { mutableStateOf<List<WebAppEntry>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload, reloadKey) {
        entries = withContext(Dispatchers.IO) { runCatching { WebApps.all(ctx) }.getOrDefault(emptyList()) }
        loaded = true
    }
    LaunchedEffect(Unit) { WebAppsRegistry.changes.collect { reload++ } } // installs/uninstalls from the browser
    return entries to loaded
}

@Composable
private fun WebAppsList(a: ScreenArgs) {
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version
    val (entries, loaded) = rememberWebApps(a)
    var query by remember { mutableStateOf("") }
    val shown = remember(entries, query) {
        val q = query.trim()
        (if (q.isEmpty()) entries else entries.filter { it.name.contains(q, true) || it.host.contains(q, true) })
            .sortedBy { it.name.lowercase() }
    }
    if (entries.size > 5) WinSearchBox(a, query, { query = it }, Modifier.fillMaxWidth(), placeholder = ui("Search apps"))
    if (loaded) {
        WinText(if (shown.size == 1) ui("1 app found") else ui("${shown.size} apps found"), a, type = WinType.Caption, color = a.w.text2)
    }
    if (loaded && entries.isEmpty()) {
        WinInfoBar(a, ui("No web apps yet. Install one from Bluebird Browser (Menu › Apps › Install this site as an app), or in Chrome (menu › Install app)."))
    }
    WinStack {
        shown.forEach { e ->
            WinCard(
                a, e.name, description = e.host + "  |  " + e.kind.label,
                leading = { WebIcon(a, e, 32.dp) }, chevron = true, onClick = { a.onSub("webapps/${e.key}") }
            )
        }
    }
}

@Composable
private fun WebAppDetail(a: ScreenArgs, key: String) {
    val ctx = a.ctx
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version
    var changed by remember { mutableIntStateOf(0) }
    val (entries, loaded) = rememberWebApps(a, changed)
    val e = entries.firstOrNull { it.key == key }
    LaunchedEffect(e?.name) { e?.let { a.setSubTitle("webapps/$key", it.name) } }
    var confirmRemove by remember { mutableStateOf(false) }

    if (e == null) {
        if (loaded) {
            WinInfoBar(a, ui("This web app is no longer installed."))
            WinButton(a, ui("Back to web apps"), { a.onSub("webapps") })
        }
        return
    }
    val modeLabels = WebAppLaunchMode.entries.map { it.label }
    fun modeOf(label: String) = WebAppLaunchMode.entries.first { it.label == label }
    val toastCache = ui("Cache cleared")
    val toastData = ui("${e.name} data cleared")

    WinCard(a, e.name, description = e.host + "  |  " + e.kind.label, leading = { WebIcon(a, e, 48.dp) })

    WinSection(a, ui("Behavior")) {
        WinDropdownCard(
            a, ui("Open in"), listOf(USE_DEFAULT) + modeLabels,
            WebAppSettings.overrideFor(ctx, e.key)?.label ?: USE_DEFAULT,
            onSelect = { WebAppSettings.setOverride(ctx, e.key, if (it == USE_DEFAULT) null else modeOf(it)) },
            description = ui("Overrides the default for this app only."),
            icon = FluentIcons.Regular.Apps, minWidth = 170.dp,
            label = { if (it == USE_DEFAULT) ui(it) else it }
        )
        WinDropdownCard(
            a, ui("Site layout"), listOf(USE_DEFAULT, MOBILE, DESKTOP),
            when (WebAppSettings.desktopOverride(ctx, e.key)) { null -> USE_DEFAULT; true -> DESKTOP; false -> MOBILE },
            onSelect = { WebAppSettings.setDesktopOverride(ctx, e.key, when (it) { DESKTOP -> true; MOBILE -> false; else -> null }) },
            description = ui("Desktop site loads the computer version of this app's website. Only applies to Bluebird windows."),
            icon = FluentIcons.Regular.Desktop, minWidth = 170.dp,
            label = { ui(it) }
        )
    }

    WinSection(a, ui("Storage")) {
        WinCard(a, ui("Clear cache"), description = ui("Frees saved files. Shared by all web apps in Bluebird. You stay signed in."), stack = true) {
            WinButton(a, ui("Clear"), { WebAppData.clearCache(ctx); Toast.makeText(ctx, toastCache, Toast.LENGTH_SHORT).show() }, minWidth = 96.dp)
        }
        WinCard(a, ui("Clear app data"), description = ui("Signs out of ${e.host} and removes its saved data and offline files."), stack = true) {
            WinButton(a, ui("Clear"), { WebAppData.clearAppData(e); Toast.makeText(ctx, toastData, Toast.LENGTH_SHORT).show() }, minWidth = 96.dp)
        }
    }

    WinSection(a, ui("Manage")) {
        if (e.kind == WebAppEntry.Kind.CHROME) {
            WinCard(
                a, ui("Open the real Chrome app"), description = ui("Ignores Bluebird's window settings."),
                icon = FluentIcons.Regular.Open, external = true, onClick = { WebAppLauncher.launchAndroid(ctx, e.key) }
            )
        }
        WinCard(
            a, ui("Uninstall"),
            description = if (e.kind == WebAppEntry.Kind.CHROME) ui("Removes the app from Android.") else ui("Removes it from Start, the taskbar and the desktop."),
            icon = WinIcons.Trash, stack = true
        ) { WinButton(a, ui("Uninstall"), { confirmRemove = true }, minWidth = 120.dp) }
    }

    if (confirmRemove) {
        WinDialog(
            a, ui("Uninstall ${e.name}?"), ui("This web app will be removed."), primaryText = ui("Uninstall"),
            onPrimary = {
                confirmRemove = false
                if (e.kind == WebAppEntry.Kind.CHROME) AppActions.requestUninstall(ctx, e.key)
                else WebAppLauncher.uninstallPwa(ctx, e.pwaId.orEmpty())
                changed++
                a.onSub("webapps")
            },
            onDismiss = { confirmRemove = false }
        )
    }
}

@Composable
private fun WebDefaultsPage(a: ScreenArgs) {
    val ctx = a.ctx
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version
    val modeLabels = WebAppLaunchMode.entries.map { it.label }
    WinStack {
        WinDropdownCard(
            a, ui("Open web apps"), modeLabels, WebAppSettings.defaultMode(ctx).label,
            onSelect = { l -> WebAppSettings.setDefaultMode(ctx, WebAppLaunchMode.entries.first { it.label == l }) },
            description = ui("In a Bluebird window the app gets its own taskbar entry and can be pinned to Start or the desktop. Each app can override this."),
            icon = FluentIcons.Regular.Apps, minWidth = 170.dp
        )
        WinDropdownCard(
            a, ui("Site layout"), listOf(MOBILE, DESKTOP), if (WebAppSettings.defaultDesktop(ctx)) DESKTOP else MOBILE,
            onSelect = { WebAppSettings.setDefaultDesktop(ctx, it == DESKTOP) },
            description = ui("Desktop site loads the full computer version of websites."),
            icon = FluentIcons.Regular.Desktop, minWidth = 170.dp, label = { ui(it) }
        )
        WinDropdownCard(
            a, ui("Links that leave an app"), ExternalLinkMode.entries.map { it.label }, WebAppSettings.externalLinks(ctx).label,
            onSelect = { l -> WebAppSettings.setExternalLinks(ctx, ExternalLinkMode.entries.first { it.label == l }) },
            description = ui("Sign-in pages (Google, Microsoft, ...) always stay inside the app. This is where other outside links open."),
            icon = FluentIcons.Regular.Globe, minWidth = 170.dp
        )
    }
}

@Composable
private fun FreeformPage(a: ScreenArgs) {
    val ctx = a.ctx
    @Suppress("UNUSED_VARIABLE") val refresh = WebAppSettings.version
    WinStack {
        WinToggleCard(
            a, ui("Open all Android apps in freeform windows"), WebAppSettings.freeformAllApps(ctx),
            onToggle = { WebAppSettings.setFreeformAllApps(ctx, !WebAppSettings.freeformAllApps(ctx)) },
            description = ui("Every app you start from Bluebird opens as a resizable window instead of full screen."),
            icon = FluentIcons.Regular.Desktop
        )
        WinCard(
            a, ui("Starting window size"), description = ui("Percentage of the screen a freeform window opens at."),
            icon = FluentIcons.Regular.Desktop, stack = true
        ) {
            WinText("${WebAppSettings.freeformPercent(ctx)}%", a, type = WinType.Caption, color = a.w.text2)
            WinSlider(
                a, WebAppSettings.freeformPercent(ctx) / 100f,
                { WebAppSettings.setFreeformPercent(ctx, (it * 100).toInt()) },
                Modifier.width(220.dp), 0.4f..0.95f
            )
        }
    }
    WinInfoBar(a, ui("Android only honours freeform windows when the device allows it. Turn on Settings > Developer options > Enable freeform windows (and Force activities to be resizable), then restart. Otherwise apps open full screen."))
}

// ── Build apps for Bluebird ──────────────────────────────────────────────────

@Composable
private fun DevelopPage(a: ScreenArgs) {
    val ctx = a.ctx
    var remindersOn by remember { mutableStateOf(BpkReminderPrefs.isEnabled(ctx)) }
    WinInfoBar(
        a,
        title = ui("Build apps for Bluebird"),
        text = ui("BPK packages turn a web app into an installable Bluebird app. The developer guide covers the manifest, permissions, the JavaScript bridge, packaging and updates. It is kept in the Bluebird repository so it is always current.")
    )
    WinStack {
        WinCard(a, ui("Open BPK developer guide"), icon = FluentIcons.Regular.Code, external = true, onClick = { AppLinks.openBpkGuide(ctx) })
        WinCard(a, ui("All documentation"), icon = FluentIcons.Regular.Globe, external = true, onClick = { AppLinks.openUrl(ctx, AppLinks.BPK_DOCS_URL) })
        WinToggleCard(
            a, ui("BPK tips and reminders"), remindersOn,
            onToggle = { remindersOn = !remindersOn; BpkReminderPrefs.setEnabled(ctx, remindersOn) },
            description = ui("Occasional tips about building apps for Bluebird. Tap one to open the guide."),
            icon = FluentIcons.Regular.ArrowClockwise
        )
    }
}
