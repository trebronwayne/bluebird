package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.material3.OutlinedTextField
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.localizedAppName
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.DesktopShortcuts
import io.github.norbertweb.bluebird.ui.components.DesktopStorageAccess
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.builtInApps
import io.github.norbertweb.bluebird.ui.components.builtInPngIconRes
import io.github.norbertweb.bluebird.ui.components.hasDesktopFileAccess
import io.github.norbertweb.bluebird.ui.components.rememberAppIconBitmap
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme

// ─────────────────────────────────────────────────────────────────────────────
// "Add apps to desktop" wizard. A fixed-size window (no resize, no maximise) with three pages:
//   0  Welcome   what it does, and the two other ways to add apps (desktop menu, Start)
//   1  Choose    search and tick apps (Bluebird's own and installed ones)
//   2  Finish    how many shortcuts were made, or how to allow file access
//
// It makes shortcuts with DesktopShortcuts.addMany, exactly like "Add to desktop" does: one new
// .desktop file per app, "Calculator", "Calculator (2)", ..., so an app that is already on the
// desktop is added again, the way Windows 11 does it.
// Opens once after the first-run disclaimer, from the desktop menu (New → Add apps wizard…),
// and from Start → All apps → Add Apps Wizard.
// ─────────────────────────────────────────────────────────────────────────────

const val WIZARD_WINDOW_W = 440f
const val WIZARD_WINDOW_H = 600f

private const val BLUEBIRD_PREFIX = "bluebird:"

@Composable
fun AddAppsWizardScreen(isDark: Boolean, viewModel: LauncherViewModel, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val dark = isDark || LocalIsDarkTheme.current
    val body = if (dark) Color(0xFF2B2B2B) else Color(0xFFFFFFFF)
    val footer = if (dark) Color(0xFF202020) else Color(0xFFF3F3F3)
    val text1 = if (dark) Color(0xFFFFFFFF) else Color(0xFF1A1A1A)
    val text2 = if (dark) Color(0xFFCFCFCF) else Color(0xFF5C5C5C)
    val line = if (dark) Color(0xFF3D3D3D) else Color(0xFFE0E0E0)
    val hover = if (dark) Color(0xFF383838) else Color(0xFFF0F0F0)
    val accent = Color(0xFF0067C0)
    val family = LocalBluebirdFontFamily.current

    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.ensureInstalledAppsLoaded() }

    var step by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }
    var added by remember { mutableIntStateOf(0) }
    var requested by remember { mutableIntStateOf(0) }
    var noAccess by remember { mutableStateOf(false) }

    // Bluebird's own apps, then installed apps. The key is what DesktopShortcuts.addMany expects.
    val ownApps = remember { builtInApps.map { Triple("$BLUEBIRD_PREFIX${it.third.name}", it.first, it.third) } }
    val installed = remember(state.installedApps) {
        state.installedApps.sortedBy { it.name.lowercase() }
    }
    val labels: Map<String, String> = remember(ownApps, installed) {
        buildMap {
            ownApps.forEach { put(it.first, it.second) }
            installed.forEach { put(it.packageName, it.name) }
        }
    }

    fun addSelected() {
        val entries = selected.map { key -> key to (labels[key] ?: key) }
        requested = entries.size
        if (!hasDesktopFileAccess(ctx)) {
            noAccess = true; added = 0
        } else {
            noAccess = false
            added = DesktopShortcuts.addMany(entries)
        }
        step = 2
    }

    Column(Modifier.fillMaxSize().background(body)) {
        // ── Page content ─────────────────────────────────────────────────────
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (step) {
                0 -> WelcomePage(text1, text2, line, accent, family)
                1 -> ChoosePage(
                    query = query, onQuery = { query = it },
                    ownApps = ownApps, installed = installed, selected = selected,
                    text1 = text1, text2 = text2, line = line, hover = hover, accent = accent, family = family
                )
                else -> FinishPage(
                    added = added, requested = requested, noAccess = noAccess,
                    text1 = text1, text2 = text2, line = line, accent = accent, family = family,
                    onAllowAccess = { DesktopStorageAccess.openGrantScreen(ctx) }
                )
            }
        }

        // ── Buttons ─────────────────────────────────────────────────────────
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Row(
            Modifier.fillMaxWidth().background(footer).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (step) {
                0 -> {
                    WizButton(ui("Cancel"), primary = false, accent = accent, text1 = text1, line = line, family = family, onClick = onClose)
                    Spacer(Modifier.weight(1f))
                    WizButton(ui("Next"), primary = true, accent = accent, text1 = text1, line = line, family = family) { step = 1 }
                }
                1 -> {
                    Text(
                        "${selected.size} ${ui("selected")}", color = text2, fontSize = 13.sp, fontFamily = family,
                        modifier = Modifier.weight(1f)
                    )
                    WizButton(ui("Back"), primary = false, accent = accent, text1 = text1, line = line, family = family) { step = 0 }
                    WizButton(
                        ui("Add to desktop"), primary = true, enabled = selected.isNotEmpty(),
                        accent = accent, text1 = text1, line = line, family = family
                    ) { addSelected() }
                }
                else -> {
                    if (noAccess) {
                        WizButton(ui("Back"), primary = false, accent = accent, text1 = text1, line = line, family = family) { step = 1 }
                        Spacer(Modifier.weight(1f))
                        WizButton(ui("Try again"), primary = true, accent = accent, text1 = text1, line = line, family = family) { addSelected() }
                    } else {
                        WizButton(ui("Add more"), primary = false, accent = accent, text1 = text1, line = line, family = family) {
                            selected.clear(); query = ""; step = 1
                        }
                        Spacer(Modifier.weight(1f))
                        WizButton(ui("Finish"), primary = true, accent = accent, text1 = text1, line = line, family = family, onClick = onClose)
                    }
                }
            }
        }
    }
}

// ── Page 0: welcome and how else to add apps ─────────────────────────────────
@Composable
private fun WelcomePage(text1: Color, text2: Color, line: Color, accent: Color, family: FontFamily) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PngIcon(res = R.drawable.ic_app_wizard, modifier = Modifier.size(56.dp))
            Column {
                Text(ui("Add apps to your desktop"), color = text1, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
                Text(ui("This wizard will help you."), color = text2, fontSize = 13.sp, fontFamily = family)
            }
        }
        Text(
            ui("Choose the apps you use most and Bluebird puts a shortcut to each one on your desktop, so you can open them with one tap."),
            color = text2, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = family
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        Text(ui("You can also add apps at any time"), color = text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
        Tip(1, ui("From the desktop"), ui("Press and hold an empty spot on the desktop (or right-click), choose New, then Add installed app shortcut, or Add apps wizard to open this wizard again."), text1, text2, accent, family)
        Tip(2, ui("From Start"), ui("Open Start, then All apps. Press and hold an app (or right-click it) and choose Add to desktop."), text1, text2, accent, family)
        Tip(3, ui("Add an app twice"), ui("Adding an app that is already on the desktop makes another shortcut, just like Windows 11. Each shortcut is its own file: rename it, give it a different icon in Properties, or delete it."), text1, text2, accent, family)
    }
}

@Composable
private fun Tip(n: Int, title: String, body: String, text1: Color, text2: Color, accent: Color, family: FontFamily) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(12.dp)).background(accent),
            contentAlignment = Alignment.Center
        ) { Text("$n", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = family) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            Text(title, color = text1, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            Text(body, color = text2, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = family)
        }
    }
}

// ── Page 1: choose apps ──────────────────────────────────────────────────────
@Composable
private fun ChoosePage(
    query: String, onQuery: (String) -> Unit,
    ownApps: List<Triple<String, String, LauncherScreen>>,
    installed: List<io.github.norbertweb.bluebird.AppInfo>,
    selected: MutableList<String>,
    text1: Color, text2: Color, line: Color, hover: Color, accent: Color, family: FontFamily
) {
    fun toggle(key: String) { if (key in selected) selected.remove(key) else selected.add(key) }
    val own = ownApps.filter { query.isBlank() || it.second.contains(query, true) }
    val apps = installed.filter { query.isBlank() || it.name.contains(query, true) || it.packageName.contains(query, true) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(ui("Choose apps to add"), color = text1, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
        Text(ui("Tick as many as you like."), color = text2, fontSize = 13.sp, fontFamily = family, modifier = Modifier.padding(bottom = 10.dp))
        OutlinedTextField(
            value = query, onValueChange = onQuery, singleLine = true,
            placeholder = { Text(ui("Search apps")) },
            leadingIcon = { Icon(FluentIcon.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            shape = RoundedCornerShape(6.dp)
        )
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            if (own.isNotEmpty()) {
                item(key = "h_own") { SectionLabel(ui("Bluebird apps"), text2, family) }
                items(own, key = { it.first }) { (key, name, _) ->
                    AppRow(
                        title = localizedAppName(name), subtitle = null,
                        checked = key in selected, onToggle = { toggle(key) },
                        text1 = text1, text2 = text2, hover = hover, accent = accent, family = family
                    ) {
                        val res = builtInPngIconRes(name)
                        if (res != null) PngIcon(res = res, modifier = Modifier.size(32.dp))
                        else Icon(FluentIcon.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                    }
                }
            }
            if (apps.isNotEmpty()) {
                item(key = "h_apps") { SectionLabel(ui("Installed apps"), text2, family) }
                items(apps, key = { "app:${it.packageName}" }) { app ->
                    AppRow(
                        title = app.name, subtitle = null,
                        checked = app.packageName in selected, onToggle = { toggle(app.packageName) },
                        text1 = text1, text2 = text2, hover = hover, accent = accent, family = family
                    ) {
                        val bmp = rememberAppIconBitmap(app)
                        if (bmp != null) Image(bitmap = bmp, contentDescription = null, modifier = Modifier.size(32.dp))
                        else Icon(FluentIcon.Apps, contentDescription = null, tint = text2, modifier = Modifier.size(28.dp))
                    }
                }
            }
            if (own.isEmpty() && apps.isEmpty()) {
                item(key = "empty") {
                    Text(ui("No apps found"), color = text2, fontSize = 13.sp, fontFamily = family, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(label: String, color: Color, family: FontFamily) {
    Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = family, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp))
}

@Composable
private fun AppRow(
    title: String, subtitle: String?, checked: Boolean, onToggle: () -> Unit,
    text1: Color, text2: Color, hover: Color, accent: Color, family: FontFamily,
    icon: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) hover else Color.Transparent)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked, onCheckedChange = null,
            colors = CheckboxDefaults.colors(checkedColor = accent, uncheckedColor = text2)
        )
        Spacer(Modifier.width(6.dp))
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = text1, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = family)
            if (subtitle != null) Text(subtitle, color = text2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = family)
        }
    }
}

// ── Page 2: finish ───────────────────────────────────────────────────────────
@Composable
private fun FinishPage(
    added: Int, requested: Int, noAccess: Boolean,
    text1: Color, text2: Color, line: Color, accent: Color, family: FontFamily,
    onAllowAccess: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (noAccess) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PngIcon(res = R.drawable.ic_app_wizard, modifier = Modifier.size(48.dp))
                Text(ui("Bluebird can't reach the desktop yet"), color = text1, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, fontFamily = family, modifier = Modifier.weight(1f))
            }
            Text(
                ui("Shortcuts are small files kept in the Desktop folder, so Bluebird needs permission to manage files. Allow it, come back here and choose Try again. Your choices are kept."),
                color = text2, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = family
            )
            WizButton(ui("Allow file access"), primary = true, accent = accent, text1 = text1, line = line, family = family, onClick = onAllowAccess)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PngIcon(res = R.drawable.ic_app_wizard, modifier = Modifier.size(48.dp))
                Text(ui("All done"), color = text1, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            }
            Text(
                "$added " + if (added == 1) ui("shortcut was added to your desktop.") else ui("shortcuts were added to your desktop."),
                color = text1, fontSize = 15.sp, fontFamily = family
            )
            if (added < requested) {
                Text(
                    "${requested - added} " + ui("could not be added. Please try again."),
                    color = Color(0xFFC42B1C), fontSize = 13.sp, fontFamily = family
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(line))
            Text(ui("Good to know"), color = text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = family)
            Tip(1, ui("Add more later"), ui("Press and hold the desktop, then New, then Add installed app shortcut. Or open Start, All apps, press and hold an app and choose Add to desktop."), text1, text2, accent, family)
            Tip(2, ui("Need a second copy?"), ui("Add the app again. Each shortcut is separate, so you can rename it or change its icon in Properties."), text1, text2, accent, family)
            Tip(3, ui("Remove a shortcut"), ui("Press and hold it and choose Delete. The app itself stays installed."), text1, text2, accent, family)
        }
    }
}

// ── Windows-style button ─────────────────────────────────────────────────────
@Composable
private fun WizButton(
    label: String, primary: Boolean, accent: Color, text1: Color, line: Color, family: FontFamily,
    enabled: Boolean = true, onClick: () -> Unit
) {
    val bg = if (primary) accent else Color.Transparent
    val fg = if (primary) Color.White else text1
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (primary) bg.copy(alpha = if (enabled) 1f else 0.4f) else bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, color = if (enabled) fg else fg.copy(alpha = 0.6f), fontSize = 14.sp,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal, fontFamily = family
        )
    }
}
