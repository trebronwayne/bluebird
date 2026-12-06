package io.github.norbertweb.bluebird.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Add
import fluent.ui.system.icons.regular.Airplane
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.Bluetooth
import fluent.ui.system.icons.regular.Cast
import fluent.ui.system.icons.regular.CellularData4
import fluent.ui.system.icons.regular.Checkmark
import fluent.ui.system.icons.regular.Color as ColorIcon
import fluent.ui.system.icons.regular.DataUsage
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Dismiss
import fluent.ui.system.icons.regular.Games
import fluent.ui.system.icons.regular.Home
import fluent.ui.system.icons.regular.Keyboard
import fluent.ui.system.icons.regular.LockClosedKey
import fluent.ui.system.icons.regular.Open
import fluent.ui.system.icons.regular.PaintBrush
import fluent.ui.system.icons.regular.Print
import fluent.ui.system.icons.regular.Speaker2
import fluent.ui.system.icons.regular.TextFont
import fluent.ui.system.icons.regular.Video
import fluent.ui.system.icons.regular.Wallpaper
import fluent.ui.system.icons.regular.WiFi1
import io.github.norbertweb.bluebird.AppTheme
import io.github.norbertweb.bluebird.BackgroundEffectsState
import io.github.norbertweb.bluebird.BgAnimationType
import io.github.norbertweb.bluebird.LiveWallpaperType
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.DEFAULT_WALLPAPERS
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.DesktopWallpaperMode
import io.github.norbertweb.bluebird.ui.components.LiveWallpaperRenderer
import io.github.norbertweb.bluebird.ui.components.ShellSizePrefs
import io.github.norbertweb.bluebird.ui.components.TaskbarSizePrefs
import io.github.norbertweb.bluebird.ui.components.TaskbarSizeSetting
import io.github.norbertweb.bluebird.ui.components.TaskbarSizes
import io.github.norbertweb.bluebird.ui.components.bgAnimationEmoji
import io.github.norbertweb.bluebird.ui.components.bgAnimationLabel
import io.github.norbertweb.bluebird.ui.components.wallpaperGradients
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ─────────────────────────────────────────────────────────────────────────────
// Personalization, Accessibility, and the "Android owns this" pages
// (Bluetooth & devices, Network & internet, Gaming).
// Structure follows Windows 11:  Personalization → Background / Colors / Themes / Start / Taskbar.
// Everything drawn through the WinComponents kit; all behaviour (prefs, ViewModel calls) is the original's.
// ─────────────────────────────────────────────────────────────────────────────

internal enum class PersoSub(val key: String, val title: String) {
    BACKGROUND("background", "Background"),
    EFFECTS("effects", "Background effects"),
    COLORS("colors", "Colors"),
    THEMES("themes", "Themes"),
    START("start", "Start"),
    TASKBAR("taskbar", "Taskbar")
}

internal fun persoTitle(key: String?): String? = PersoSub.entries.firstOrNull { it.key == key }?.title

// ── Small shared pieces ──────────────────────────────────────────────────────

/** A card-coloured panel for content that is not a single row (thumbnail grids, previews). */
@Composable
private fun WinPanel(a: ScreenArgs, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().then(modifier).winSurface(a, a.w.card).padding(16.dp)) { content() }
}

/** The monitor frame with the live desktop preview. Re-reads prefs when [stamp] changes. */
@Composable
private fun PreviewMonitor(a: ScreenArgs, modifier: Modifier = Modifier, stamp: Any? = null) {
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(a.w.bezel).padding(4.dp)) {
        key(stamp) { DesktopThumbnail(a.isDark, a.accent, Modifier.fillMaxWidth(), corner = 4.dp) }
    }
}

/** A selectable thumbnail: 2 dp accent ring + check badge when chosen. */
@Composable
private fun PickTile(
    a: ScreenArgs,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 96.dp,
    height: Dp = 60.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier.size(width, height).clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) a.w.accent else a.w.cardStroke, shape)
            .clickable(onClick = onClick)
    ) {
        content()
        if (selected) {
            Box(
                Modifier.align(Alignment.BottomEnd).padding(4.dp).size(16.dp).background(a.w.accent, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(FluentIcons.Regular.Checkmark, null, tint = a.w.onAccent, modifier = Modifier.size(11.dp)) }
        }
    }
}

// ── Themes ───────────────────────────────────────────────────────────────────

private data class ThemeDef(val name: String, val wallpaper: Int, val dark: Boolean)

private val bluebirdThemes = listOf(
    ThemeDef("Bluebird (light)", 0, false),
    ThemeDef("Bluebird (dark)", 0, true),
    ThemeDef("Horizon (light)", 1, false),
    ThemeDef("Horizon (dark)", 1, true)
)

private fun currentThemeName(a: ScreenArgs, wallpaper: Int): String {
    val theme = a.uiState?.appTheme
    if (theme == AppTheme.SYSTEM) return "System"
    val dark = a.uiState?.isDarkTheme ?: a.isDark
    val wp = wallpaper.coerceIn(0, 1)
    return bluebirdThemes.firstOrNull { it.wallpaper == wp && it.dark == dark }?.name
        ?: if (dark) "Bluebird (dark)" else "Bluebird (light)"
}

/** The row of theme thumbnails (Windows 11's "Select a theme to apply"). */
@Composable
private fun ThemeStrip(a: ScreenArgs, onApplied: () -> Unit = {}) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    var wallpaper by remember { mutableStateOf(prefs.wallpaperImageIndex) }
    val appTheme = a.uiState?.appTheme
    val dark = a.uiState?.isDarkTheme ?: a.isDark
    val systemDark = isSystemInDarkTheme()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        bluebirdThemes.forEach { t ->
            val sel = appTheme != AppTheme.SYSTEM && wallpaper.coerceIn(0, 1) == t.wallpaper && dark == t.dark
            ThemeTile(a, t.name, previewDark = t.dark, wallpaperIndex = t.wallpaper, split = false, selected = sel) {
                val idx = t.wallpaper.coerceIn(0, DEFAULT_WALLPAPERS.lastIndex)
                prefs.wallpaperMode = DesktopWallpaperMode.DEFAULT
                prefs.wallpaperModeEverSet = true
                prefs.defaultWallpaperSelection = setOf(idx)
                prefs.wallpaperImageIndex = idx
                wallpaper = idx
                a.vm?.setAppTheme(if (t.dark) AppTheme.DARK else AppTheme.LIGHT)
                onApplied()
            }
        }
        ThemeTile(a, "System", previewDark = true, wallpaperIndex = null, split = true, selected = appTheme == AppTheme.SYSTEM) {
            a.vm?.setAppTheme(AppTheme.SYSTEM)
            if (a.uiState?.isDarkTheme != systemDark) a.vm?.toggleTheme()
            onApplied()
        }
    }
}

@Composable
private fun ThemeTile(
    a: ScreenArgs,
    name: String,
    previewDark: Boolean,
    wallpaperIndex: Int?,
    split: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val outer = RoundedCornerShape(8.dp)
    Column(
        Modifier.width(120.dp).clip(outer).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.fillMaxWidth()
                .border(if (selected) 2.dp else 1.dp, if (selected) a.w.accent else a.w.cardStroke, outer)
                .padding(3.dp)
        ) {
            DesktopThumbnail(previewDark, a.accent, Modifier.fillMaxWidth(), corner = 5.dp, split = split, wallpaperIndex = wallpaperIndex)
        }
        WinText(
            ui(name), a, Modifier.padding(horizontal = 3.dp), type = WinType.Caption,
            color = if (selected) a.w.text1 else a.w.text2,
            weight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1
        )
    }
}

// ── Personalization ──────────────────────────────────────────────────────────

@Composable
internal fun PersonalizationPage(a: ScreenArgs) {
    when (a.subParts.firstOrNull()) {
        PersoSub.THEMES.key -> ThemesPage(a)
        PersoSub.COLORS.key -> ColorsPage(a)
        PersoSub.BACKGROUND.key -> BackgroundPage(a)
        PersoSub.EFFECTS.key -> BackgroundEffectsPage(a)
        PersoSub.START.key -> StartPage(a)
        PersoSub.TASKBAR.key -> TaskbarPage(a)
        else -> PersonalizationHome(a)
    }
}

@Composable
private fun PersonalizationHome(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    val stamp = a.uiState?.appTheme to a.isDark
    if (a.compact) {
        PreviewMonitor(a, Modifier.fillMaxWidth(), stamp)
        WinText(ui("Select a theme to apply"), a, weight = FontWeight.SemiBold)
        ThemeStrip(a)
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
            PreviewMonitor(a, Modifier.width(280.dp), stamp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WinText(ui("Select a theme to apply"), a, weight = FontWeight.SemiBold)
                ThemeStrip(a)
            }
        }
    }
    WinStack {
        WinCard(a, ui("Background"), description = ui("Background image, gradient or picture, effects"), icon = FluentIcons.Regular.Wallpaper, chevron = true, onClick = { a.onSub(PersoSub.BACKGROUND.key) })
        WinCard(a, ui("Colors"), description = ui("Accent color, transparency effects, light or dark mode"), icon = FluentIcons.Regular.ColorIcon, chevron = true, onClick = { a.onSub(PersoSub.COLORS.key) })
        WinCard(a, ui("Themes"), description = ui("Install, create, manage"), icon = FluentIcons.Regular.PaintBrush, chevron = true, onClick = { a.onSub(PersoSub.THEMES.key) })
        WinCard(a, ui("Start"), description = ui("Size of the Start menu and Search"), icon = FluentIcons.Regular.Home, chevron = true, onClick = { a.onSub(PersoSub.START.key) })
        WinCard(a, ui("Taskbar"), description = ui("Taskbar size"), icon = FluentIcons.Regular.Desktop, chevron = true, onClick = { a.onSub(PersoSub.TASKBAR.key) })
    }
}

@Composable
private fun ThemesPage(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    PreviewMonitor(a, Modifier.fillMaxWidth(if (a.compact) 1f else 0.5f), a.uiState?.appTheme to a.isDark)
    WinExpander(
        a, ui("Current theme:"),
        description = ui("Choose a combination of wallpaper and colors to give your desktop more personality"),
        initiallyOpen = true,
        headerTrailing = { WinText(ui(currentThemeName(a, prefs.wallpaperImageIndex)), a, type = WinType.Caption, color = a.w.text2) }
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) { ThemeStrip(a) }
        WinDivider(a)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            WinText(ui("Pick your own wallpaper or picture"), a, Modifier.weight(1f))
            WinButton(a, ui("Browse"), { a.onSub(PersoSub.BACKGROUND.key) })
        }
    }
    WinSection(a, ui("Related settings")) {
        WinCard(a, ui("Colors"), description = ui("Accent color, transparency effects"), icon = FluentIcons.Regular.ColorIcon, chevron = true, onClick = { a.onSub(PersoSub.COLORS.key) })
        WinCard(a, ui("Background"), description = ui("Wallpaper, effects"), icon = FluentIcons.Regular.Wallpaper, chevron = true, onClick = { a.onSub(PersoSub.BACKGROUND.key) })
    }
}

// ── Colors ───────────────────────────────────────────────────────────────────

private val accentSamples = listOf(
    0xFFFFB900, 0xFFFF8C00, 0xFFF7630C, 0xFFCA5010, 0xFFDA3B01, 0xFFEF6950,
    0xFFD13438, 0xFFFF4343, 0xFFE74856, 0xFFE81123, 0xFFEA005E, 0xFFC30052,
    0xFFE3008C, 0xFFBF0077, 0xFFC239B3, 0xFF9A0089, 0xFF0078D4, 0xFF0063B1,
    0xFF8E8CD8, 0xFF6B69D6, 0xFF8764B8, 0xFF744DA9, 0xFFB146C2, 0xFF881798
).map { Color(it) }

@Composable
private fun ColorsPage(a: ScreenArgs) {
    val transparencyOn = a.uiState?.transparencyEffects ?: true
    val appTheme = a.uiState?.appTheme ?: AppTheme.SYSTEM
    val systemDark = isSystemInDarkTheme()
    val modes = listOf("Light", "Dark", "Use system setting")
    val modeLabel = when (appTheme) {
        AppTheme.LIGHT -> "Light"
        AppTheme.DARK -> "Dark"
        else -> "Use system setting"
    }
    PreviewMonitor(a, Modifier.fillMaxWidth(if (a.compact) 1f else 0.5f), appTheme to a.isDark)
    WinStack {
        WinDropdownCard(
            a, ui("Choose your mode"), modes, modeLabel,
            onSelect = { choice ->
                when (choice) {
                    "Light" -> a.vm?.setAppTheme(AppTheme.LIGHT)
                    "Dark" -> a.vm?.setAppTheme(AppTheme.DARK)
                    else -> {
                        a.vm?.setAppTheme(AppTheme.SYSTEM)
                        if (a.uiState?.isDarkTheme != systemDark) a.vm?.toggleTheme()
                    }
                }
            },
            description = ui("Change the colors that appear in Bluebird and your apps"),
            icon = FluentIcons.Regular.ColorIcon,
            label = { ui(it) }
        )
        WinToggleCard(
            a, ui("Transparency effects"), transparencyOn,
            onToggle = { a.vm?.setTransparencyEffects(!transparencyOn) },
            description = ui("Windows and surfaces appear translucent with a blur"),
            icon = FluentIcons.Regular.Speaker2
        )
        // PLACEHOLDER — accent picker. Bluebird's accent comes from your theme system (bluebirdColors.AccentBlue).
        // Wire the swatches below to it when that exists, then drop the info bar and the 0.5 alpha.
        WinExpander(
            a, ui("Accent color"),
            description = ui("Choose an accent color for buttons and highlights"),
            icon = FluentIcons.Regular.ColorIcon,
            headerTrailing = { Box(Modifier.size(20.dp).background(a.accent, CircleShape)) }
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WinInfoBar(a, ui("Accent colors aren't connected yet. Bluebird currently uses one accent everywhere."))
                WinText(ui("Windows colors"), a, type = WinType.Caption, color = a.w.text2)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).alpha(0.5f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    accentSamples.take(12).forEach { c -> WinSwatch(a, c, selected = false, onClick = {}) }
                }
            }
        }
    }
    WinSection(a, ui("Related settings")) {
        WinCard(a, ui("Themes"), description = ui("Light, dark and system themes with wallpapers"), icon = FluentIcons.Regular.PaintBrush, chevron = true, onClick = { a.onSub(PersoSub.THEMES.key) })
    }
}

// ── Background ───────────────────────────────────────────────────────────────

@Composable
private fun BackgroundPage(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    var wallpaperMode by remember { mutableStateOf(prefs.wallpaperMode) }
    var gradientIdx by remember { mutableStateOf(prefs.wallpaperGradientIndex) }
    var imageIdx by remember { mutableStateOf(prefs.wallpaperImageIndex) }
    // More than one selected = Desktop rotates through them automatically every hour (fixed interval).
    var imageSelection by remember { mutableStateOf(prefs.defaultWallpaperSelection) }
    var customHistory by remember { mutableStateOf(prefs.customWallpaperHistory) }
    var activeCustomUri by remember { mutableStateOf(prefs.customWallpaperUri) }
    val gradientNames = remember { listOf("Ocean Depth", "Midnight Blue", "Carbon", "Sunset Tricolor", "Forest Lime") }
    val scope = rememberCoroutineScope()

    // GetContent() opens the gallery directly. The picked image is copied into app-private storage with its own
    // timestamped name and APPENDED to the history, so the choice survives restarts and past picks stay selectable.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val dest = File(a.ctx.filesDir, "desktop_custom_wallpaper_${System.currentTimeMillis()}.jpg")
                    a.ctx.contentResolver.openInputStream(uri)?.use { input -> dest.outputStream().use { input.copyTo(it) } }
                    val persisted = Uri.fromFile(dest).toString()
                    withContext(Dispatchers.Main) {
                        val updated = prefs.customWallpaperHistory + persisted
                        prefs.customWallpaperHistory = updated
                        prefs.customWallpaperUri = persisted
                        prefs.wallpaperMode = DesktopWallpaperMode.CUSTOM
                        prefs.wallpaperModeEverSet = true
                        customHistory = updated
                        activeCustomUri = persisted
                        wallpaperMode = DesktopWallpaperMode.CUSTOM
                    }
                } catch (_: Exception) { /* keep the previous wallpaper */ }
            }
        }
    }
    val removeCustom: (String) -> Unit = { u ->
        val updated = customHistory - u
        prefs.customWallpaperHistory = updated
        customHistory = updated
        runCatching { Uri.parse(u).path?.let { File(it).delete() } }
        if (activeCustomUri == u) {
            val fallback = updated.lastOrNull() ?: ""
            prefs.customWallpaperUri = fallback
            activeCustomUri = fallback
        }
    }

    val modeOptions = listOf(
        DesktopWallpaperMode.APPARENT to stringResource(R.string.apparent),
        DesktopWallpaperMode.DEFAULT to stringResource(R.string.default_label),
        DesktopWallpaperMode.CUSTOM to stringResource(R.string.custom)
    )
    PreviewMonitor(a, Modifier.fillMaxWidth(if (a.compact) 1f else 0.5f), listOf(wallpaperMode, gradientIdx, imageIdx, activeCustomUri))

    WinStack {
        WinDropdownCard(
            a, stringResource(R.string.wallpaper_type),
            options = modeOptions.map { it.second },
            selected = (modeOptions.firstOrNull { it.first == wallpaperMode } ?: modeOptions[0]).second,
            onSelect = { label ->
                val mode = (modeOptions.firstOrNull { it.second == label } ?: modeOptions[0]).first
                wallpaperMode = mode
                prefs.wallpaperMode = mode
                prefs.wallpaperModeEverSet = true
                // Switching away from Custom clears the stored custom image so a stale URI doesn't linger.
                if (mode != DesktopWallpaperMode.CUSTOM) prefs.customWallpaperUri = ""
            },
            description = ui("Personalize your background"),
            icon = FluentIcons.Regular.Wallpaper
        )

        when (wallpaperMode) {
            DesktopWallpaperMode.APPARENT -> {
                wallpaperGradients.forEachIndexed { idx, gradient ->
                    WinCard(
                        a, ui(gradientNames.getOrElse(idx) { stringResource(R.string.preset_n, idx + 1) }),
                        leading = {
                            Box(
                                Modifier.size(36.dp, 22.dp).clip(RoundedCornerShape(4.dp))
                                    .background(Brush.linearGradient(gradient, start = Offset(0f, 0f), end = Offset(200f, 100f)))
                            )
                        },
                        onClick = { gradientIdx = idx; prefs.wallpaperGradientIndex = idx }
                    ) { WinRadio(a, idx == gradientIdx) }
                }
            }
            DesktopWallpaperMode.DEFAULT -> {
                WinPanel(a) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WinText(stringResource(R.string.wallpaper_image), a, weight = FontWeight.SemiBold)
                        WinText(stringResource(R.string.select_one_or_more_with_more_than_one), a, type = WinType.Caption, color = a.w.text2)
                        if (DEFAULT_WALLPAPERS.all { it == 0 }) {
                            Box(Modifier.fillMaxWidth().height(80.dp).clip(WinShapes.Control).background(a.w.subtleHover), contentAlignment = Alignment.Center) {
                                WinText(stringResource(R.string.add_wallpapers_to_res_drawable_nas), a, type = WinType.Caption, color = a.w.text2, textAlign = TextAlign.Center)
                            }
                        } else {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DEFAULT_WALLPAPERS.forEachIndexed { idx, resId ->
                                    val isSelected = idx in imageSelection
                                    PickTile(a, isSelected, {
                                        // Never allow the last selection to be removed: DEFAULT mode always needs one.
                                        val updated = if (isSelected) {
                                            if (imageSelection.size > 1) imageSelection - idx else imageSelection
                                        } else imageSelection + idx
                                        imageSelection = updated
                                        prefs.defaultWallpaperSelection = updated
                                        if (imageIdx !in updated) {
                                            val first = updated.minOrNull() ?: 0
                                            imageIdx = first
                                            prefs.wallpaperImageIndex = first
                                        }
                                    }) {
                                        if (resId != 0) {
                                            Image(painterResource(id = resId), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        } else {
                                            Box(Modifier.fillMaxSize().background(Color(0xFF1A1A2E)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DesktopWallpaperMode.CUSTOM -> {
                WinPanel(a) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WinText(stringResource(R.string.your_wallpapers), a, weight = FontWeight.SemiBold)
                        WinText(stringResource(R.string.tap_one_to_use_it_or_add_another_from), a, type = WinType.Caption, color = a.w.text2)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            customHistory.forEach { u ->
                                val isActive = u == activeCustomUri
                                PickTile(a, isActive, { prefs.customWallpaperUri = u; activeCustomUri = u }) {
                                    AsyncImage(Uri.parse(u), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    // Delete only when more than one exists so Custom always has something to show.
                                    if (customHistory.size > 1) {
                                        Box(
                                            Modifier.align(Alignment.TopEnd).padding(3.dp).size(18.dp).clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.55f)).clickable { removeCustom(u) },
                                            contentAlignment = Alignment.Center
                                        ) { Icon(FluentIcons.Regular.Dismiss, null, tint = Color.White, modifier = Modifier.size(10.dp)) }
                                    }
                                }
                            }
                            Box(
                                Modifier.size(96.dp, 60.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, a.w.controlStrong, RoundedCornerShape(6.dp))
                                    .clickable { launcher.launch("image/*") },
                                contentAlignment = Alignment.Center
                            ) { Icon(FluentIcons.Regular.Add, null, tint = a.w.text2, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
            else -> {}
        }
    }

    WinSection(a, ui("Related settings")) {
        WinCard(a, ui("Background effects"), description = ui("Animations and live wallpapers"), icon = FluentIcons.Regular.PaintBrush, chevron = true, onClick = { a.onSub(PersoSub.EFFECTS.key) })
        WinCard(a, ui("Themes"), description = ui("Wallpaper and color combinations"), icon = FluentIcons.Regular.ColorIcon, chevron = true, onClick = { a.onSub(PersoSub.THEMES.key) })
    }
}

@Composable
private fun BackgroundEffectsPage(a: ScreenArgs) {
    val bg = a.uiState?.backgroundEffects ?: BackgroundEffectsState()
    val liveActive = bg.liveWallpaper != LiveWallpaperType.NONE

    WinSection(a, stringResource(R.string.background_animation)) {
        WinText(stringResource(R.string.select_one_or_more_to_mix_them), a, type = WinType.Caption, color = a.w.text2, modifier = Modifier.padding(bottom = 4.dp))
        BgAnimationType.entries.forEach { type ->
            WinToggleCard(
                a, ui(bgAnimationLabel(type)), type in bg.activeAnimations,
                onToggle = { a.vm?.toggleBgAnimation(type) },
                enabled = !liveActive,
                icon = null
            )
        }
        WinCard(a, stringResource(R.string.intensity), enabled = !liveActive, stack = true) {
            WinText("${bg.intensity}%", a, type = WinType.Caption, color = a.w.text2)
            WinSlider(a, bg.intensity.toFloat(), { a.vm?.setBgAnimationIntensity(it.toInt()) }, Modifier.width(220.dp), 10f..100f)
        }
        if (bg.activeAnimations.isNotEmpty()) {
            WinCard(a, stringResource(R.string.turn_off_animations), stack = true) {
                WinButton(a, ui("Turn off"), { a.vm?.clearBgAnimations() })
            }
        }
    }

    WinSection(a, stringResource(R.string.live_wallpaper)) {
        WinText(stringResource(R.string.replaces_the_static_wallpaper_and), a, type = WinType.Caption, color = a.w.text2, modifier = Modifier.padding(bottom = 4.dp))
        WinPanel(a) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val offActive = bg.liveWallpaper == LiveWallpaperType.NONE
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PickTile(a, offActive, { a.vm?.setLiveWallpaper(LiveWallpaperType.NONE) }) {
                        Box(Modifier.fillMaxSize().background(a.w.subtleHover), contentAlignment = Alignment.Center) {
                            Icon(FluentIcons.Regular.Dismiss, null, tint = a.w.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                    WinText(stringResource(R.string.off), a, type = WinType.Caption, color = if (offActive) a.w.text1 else a.w.text2)
                }
                listOf(
                    LiveWallpaperType.AURORA to stringResource(R.string.aurora),
                    LiveWallpaperType.NEBULA to stringResource(R.string.nebula),
                    LiveWallpaperType.WAVES to stringResource(R.string.waves),
                    LiveWallpaperType.BOKEH to stringResource(R.string.bokeh)
                ).forEach { (lw, label) ->
                    val isActive = bg.liveWallpaper == lw
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PickTile(a, isActive, { a.vm?.setLiveWallpaper(lw) }) {
                            LiveWallpaperRenderer(type = lw, modifier = Modifier.fillMaxSize(), animated = false)
                        }
                        WinText(label, a, type = WinType.Caption, color = if (isActive) a.w.text1 else a.w.text2)
                    }
                }
            }
        }
    }
}

// ── Start / Taskbar ──────────────────────────────────────────────────────────

@Composable
private fun StartPage(a: ScreenArgs) {
    var large by remember { mutableStateOf(ShellSizePrefs.isLarge(a.ctx)) }
    WinStack {
        WinToggleCard(
            a, ui("Larger Start and Search"), large,
            onToggle = { large = !large; ShellSizePrefs.setLarge(a.ctx, large) },
            description = ui("Make the Start menu and Search panel bigger. Off keeps them compact, like Windows 11"),
            icon = FluentIcons.Regular.Apps
        )
    }
}

/**
 * Taskbar size: Automatic (picked from the screen) or Small / Medium / Large / Extra large.
 * Everything around the taskbar follows the real bar, so changing this never leaves a gap or overlap.
 */
@Composable
internal fun TaskbarPage(a: ScreenArgs) {
    val ctx = a.ctx
    var selected by remember { mutableStateOf(TaskbarSizePrefs.get(ctx)) }
    val automatic = remember { TaskbarSizePrefs.automaticLevel() }

    fun nameOf(level: TaskbarSizeSetting) = when (level) {
        TaskbarSizeSetting.AUTOMATIC -> "Automatic"
        TaskbarSizeSetting.SMALL -> "Small"
        TaskbarSizeSetting.MEDIUM -> "Medium"
        TaskbarSizeSetting.LARGE -> "Large"
        TaskbarSizeSetting.EXTRA_LARGE -> "Extra large"
    }

    WinStack {
        TaskbarSizeSetting.entries.forEach { option ->
            val detail = when (option) {
                TaskbarSizeSetting.AUTOMATIC ->
                    ui("Best fit for this screen (now ${nameOf(automatic)}, ${TaskbarSizes.forLevel(automatic).heightDp} dp) — recommended")
                TaskbarSizeSetting.SMALL -> "${TaskbarSizes.SMALL.heightDp} dp"
                else -> "${TaskbarSizes.forLevel(option).heightDp} dp"
            }
            WinRadioCard(
                a, ui(nameOf(option)), selected == option,
                onClick = { selected = option; TaskbarSizePrefs.set(ctx, option) },
                description = detail
            )
        }
    }
}

/** Old name, kept for any caller outside the Settings folder. */
@Composable
internal fun TaskbarSizeSection(a: ScreenArgs) = TaskbarPage(a)

/** Old name: the Background page. */
@Composable
internal fun PersonalizationSection(a: ScreenArgs) = BackgroundPage(a)

// ── Accessibility ────────────────────────────────────────────────────────────

@Composable
internal fun AccessibilityPage(a: ScreenArgs) {
    var size by remember { mutableStateOf(a.uiState?.textScale ?: 1f) }
    val transparencyOn = a.uiState?.transparencyEffects ?: true
    WinSection(a, ui("Vision")) {
        WinCard(
            a, ui("Text size"), description = ui("Make the text in Settings bigger or smaller"),
            icon = FluentIcons.Regular.TextFont, stack = true
        ) {
            WinText("${(size * 100).toInt()}%", a, type = WinType.Caption, color = a.w.text2)
            WinSlider(a, size, { size = it; a.vm?.setTextScale(it) }, Modifier.width(220.dp), 0.8f..1.4f)
        }
        WinPanel(a) {
            Box(Modifier.fillMaxWidth().clip(WinShapes.Control).background(a.w.subtleHover).padding(12.dp)) {
                Text(ui("Sample text"), color = a.w.text1, fontSize = (14 * size).sp)
            }
        }
        WinToggleCard(
            a, ui("Transparency effects"), transparencyOn,
            onToggle = { a.vm?.setTransparencyEffects(!transparencyOn) },
            description = ui("Windows and surfaces appear translucent with a blur"),
            icon = FluentIcons.Regular.Speaker2
        )
    }
    WinSection(a, ui("Interaction")) {
        AndroidLinkCard(a, ui("Keyboard"), ui("On-screen and hardware keyboard settings in Android"), FluentIcons.Regular.Keyboard, "android.settings.HARD_KEYBOARD_SETTINGS")
        AndroidLinkCard(a, ui("Android accessibility"), ui("TalkBack, display size and more in Android"), FluentIcons.Regular.Open, Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }
}

// ── Pages Android owns: each card opens the matching system screen ───────────

@Composable
internal fun AndroidLinkCard(a: ScreenArgs, title: String, subtitle: String, icon: ImageVector, action: String) {
    WinCard(a, title, description = subtitle, icon = icon, external = true, onClick = {
        runCatching { a.ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    })
}

@Composable
internal fun BluetoothDevicesPage(a: ScreenArgs) {
    WinInfoBar(a, ui("Bluebird runs on Android, so Android manages your devices. These open the matching Android screen."))
    WinStack {
        AndroidLinkCard(a, ui("Bluetooth"), ui("Pair and manage Bluetooth devices"), FluentIcons.Regular.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS)
        AndroidLinkCard(a, ui("Printers & scanners"), ui("Add printers and manage printing"), FluentIcons.Regular.Print, Settings.ACTION_PRINT_SETTINGS)
        AndroidLinkCard(a, ui("Cast"), ui("Cast the screen to a display"), FluentIcons.Regular.Cast, Settings.ACTION_CAST_SETTINGS)
        AndroidLinkCard(a, ui("Keyboard"), ui("Hardware keyboard settings"), FluentIcons.Regular.Keyboard, "android.settings.HARD_KEYBOARD_SETTINGS")
    }
}

@Composable
internal fun NetworkInternetPage(a: ScreenArgs) {
    WinInfoBar(a, ui("Bluebird runs on Android, so Android manages your connections. These open the matching Android screen."))
    WinStack {
        AndroidLinkCard(a, ui("Wi-Fi"), ui("Connect to and manage Wi-Fi networks"), FluentIcons.Regular.WiFi1, Settings.ACTION_WIFI_SETTINGS)
        AndroidLinkCard(a, ui("Mobile network"), ui("Mobile data and network preferences"), FluentIcons.Regular.CellularData4, Settings.ACTION_WIRELESS_SETTINGS)
        AndroidLinkCard(a, ui("Airplane mode"), ui("Stop all wireless communication"), FluentIcons.Regular.Airplane, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        AndroidLinkCard(a, ui("Data usage"), ui("See which apps use data"), FluentIcons.Regular.DataUsage, "android.settings.DATA_USAGE_SETTINGS")
        AndroidLinkCard(a, ui("VPN"), ui("Add and manage VPN connections"), FluentIcons.Regular.LockClosedKey, "android.settings.VPN_SETTINGS")
    }
}

// PLACEHOLDER — Gaming. Replace the "Coming soon" chips with real controls once Game Mode / captures exist.
@Composable
internal fun GamingPage(a: ScreenArgs) {
    WinStack {
        WinCard(
            a, ui("Game Mode"), description = ui("Not available yet. Bluebird will optimize performance for games here"),
            icon = FluentIcons.Regular.Games, enabled = false
        ) { WinChip(a, ui("Coming soon")) }
        WinCard(
            a, ui("Captures"), description = ui("Not available yet. Screenshot and recording options will appear here"),
            icon = FluentIcons.Regular.Video, enabled = false
        ) { WinChip(a, ui("Coming soon")) }
    }
}
