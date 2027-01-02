package io.github.norbertweb.bluebird.ui.screens

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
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
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import fluent.ui.system.icons.regular.ClockAlarm
import fluent.ui.system.icons.regular.Battery10
import fluent.ui.system.icons.regular.Search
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
import fluent.ui.system.icons.regular.Window
import io.github.norbertweb.bluebird.ui.components.TaskbarSettings
import io.github.norbertweb.bluebird.ui.components.StartLayoutPrefs
import io.github.norbertweb.bluebird.ui.components.StartStyle
import io.github.norbertweb.bluebird.ui.components.StartAllView
import io.github.norbertweb.bluebird.ui.components.BlurPrefs
import io.github.norbertweb.bluebird.ui.components.BlurStyle
import io.github.norbertweb.bluebird.ui.components.TaskbarIconStyle
import io.github.norbertweb.bluebird.ui.components.TaskbarSearchStyle
import io.github.norbertweb.bluebird.ui.components.TaskbarItems
import io.github.norbertweb.bluebird.ui.components.TaskbarAlignment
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
import io.github.norbertweb.bluebird.ui.components.NavBarColorMode
import io.github.norbertweb.bluebird.ui.components.NavigationStyle
import io.github.norbertweb.bluebird.ui.components.SystemBarsPrefs
import io.github.norbertweb.bluebird.ui.components.rememberNavigationStyle
import io.github.norbertweb.bluebird.ui.components.TaskbarSizeSetting
import io.github.norbertweb.bluebird.ui.components.TaskbarSizes
import io.github.norbertweb.bluebird.edition.Edition
import io.github.norbertweb.bluebird.ui.components.WALLPAPER_SLIDESHOW_MINUTES
import io.github.norbertweb.bluebird.ui.components.slideshowIntervalFromLabel
import io.github.norbertweb.bluebird.ui.components.slideshowIntervalLabel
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
// Everything drawn through the SwComponents kit; all behaviour (prefs, ViewModel calls) is the original's.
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
private fun SwPanel(a: ScreenArgs, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().then(modifier).swSurface(a, a.w.card).padding(16.dp)) { content() }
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

/** [dark] null = keep the user's current light/dark mode and only change the colour style. */
private data class ThemeDef(
    val name: String, val wallpaper: Int, val dark: Boolean?,
    val style: io.github.norbertweb.bluebird.ui.theme.ThemeStyle = io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Bluebird
)

private val bluebirdThemes = listOf(
    ThemeDef("Bluebird (light)", 0, false),
    ThemeDef("Bluebird (dark)", 0, true),
    ThemeDef("Horizon (light)", 1, false),
    ThemeDef("Horizon (dark)", 1, true),
    // Windows 11 palette (WinUI surface and accent values) with Bluebird's own original wallpapers; no Microsoft artwork.
    ThemeDef("Windows 11 (light)", 2, false, io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Windows11),
    ThemeDef("Windows 11 (dark)", 3, true, io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Windows11),
    // Bluebird's own colour styles; they keep the current light/dark mode.
    ThemeDef("Ocean", 4, null, io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Ocean),
    ThemeDef("Forest", 5, null, io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Forest),
    ThemeDef("Sunset", 6, null, io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Sunset),
    ThemeDef("Violet", 7, null, io.github.norbertweb.bluebird.ui.theme.ThemeStyles.Violet)
)

private fun ThemeDef.isSelected(appTheme: AppTheme?, dark: Boolean, wallpaper: Int): Boolean =
    io.github.norbertweb.bluebird.ui.theme.ThemeSettings.style.id == style.id &&
        wallpaper.coerceIn(0, DEFAULT_WALLPAPERS.lastIndex) == this.wallpaper &&
        (this.dark == null || (appTheme != AppTheme.SYSTEM && dark == this.dark))

private fun currentThemeName(a: ScreenArgs, wallpaper: Int): String {
    val theme = a.uiState?.appTheme
    val dark = a.isDark
    val wp = wallpaper.coerceIn(0, DEFAULT_WALLPAPERS.lastIndex)
    bluebirdThemes.firstOrNull { it.isSelected(theme, dark, wp) }?.let { return it.name }
    if (theme == AppTheme.SYSTEM) return "System"
    return if (dark) "Bluebird (dark)" else "Bluebird (light)"
}

/** The row of theme thumbnails (Windows 11's "Select a theme to apply"). */
@Composable
private fun ThemeStrip(a: ScreenArgs, onApplied: () -> Unit = {}) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    var wallpaper by remember { mutableStateOf(prefs.wallpaperImageIndex) }
    // A running slideshow changes the wallpaper; keep the highlighted theme in step with it.
    DisposableEffect(prefs) {
        val shared = a.ctx.getSharedPreferences("desktop_prefs", Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> wallpaper = prefs.wallpaperImageIndex }
        shared.registerOnSharedPreferenceChangeListener(listener)
        onDispose { shared.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val appTheme = a.uiState?.appTheme
    val dark = a.isDark
    val systemDark = isSystemInDarkTheme()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        bluebirdThemes.forEach { t ->
            val sel = t.isSelected(appTheme, dark, wallpaper)
            ThemeTile(a, t.name, previewDark = t.dark ?: dark, wallpaperIndex = t.wallpaper, split = false, selected = sel, accent = t.style.accent) {
                val idx = t.wallpaper.coerceIn(0, DEFAULT_WALLPAPERS.lastIndex)
                prefs.wallpaperMode = DesktopWallpaperMode.DEFAULT
                prefs.wallpaperModeEverSet = true
                prefs.defaultWallpaperSelection = setOf(idx)
                prefs.wallpaperImageIndex = idx
                // A theme brings its own wallpaper, so a running slideshow would swap it away again.
                prefs.wallpaperSlideshow = false
                wallpaper = idx
                io.github.norbertweb.bluebird.ui.theme.ThemeSettings.apply(a.ctx, t.style)
                // A style that names a mode (Windows 11 light/dark) switches to it; the others keep the current mode.
                t.dark?.let { a.vm?.setAppTheme(if (it) AppTheme.DARK else AppTheme.LIGHT) }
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
    accent: Color = a.accent,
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
            DesktopThumbnail(previewDark, accent, Modifier.fillMaxWidth(), corner = 5.dp, split = split, wallpaperIndex = wallpaperIndex)
        }
        SwText(
            ui(name), a, Modifier.padding(horizontal = 3.dp), type = SwType.Caption,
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
        SwText(ui("Select a theme to apply"), a, weight = FontWeight.SemiBold)
        ThemeStrip(a)
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
            PreviewMonitor(a, Modifier.width(280.dp), stamp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SwText(ui("Select a theme to apply"), a, weight = FontWeight.SemiBold)
                ThemeStrip(a)
            }
        }
    }
    SwStack {
        SwCard(a, ui("Background"), description = ui("Background image, gradient or picture, effects"), icon = FluentIcons.Regular.Wallpaper, chevron = true, onClick = { a.onSub(PersoSub.BACKGROUND.key) })
        SwCard(a, ui("Colors"), description = ui("Accent color, transparency effects, light or dark mode"), icon = FluentIcons.Regular.ColorIcon, chevron = true, onClick = { a.onSub(PersoSub.COLORS.key) })
        SwCard(a, ui("Themes"), description = ui("Install, create, manage"), icon = FluentIcons.Regular.PaintBrush, chevron = true, onClick = { a.onSub(PersoSub.THEMES.key) })
        SwCard(a, ui("Start"), description = ui("Layout and size of the Start menu"), icon = FluentIcons.Regular.Home, chevron = true, onClick = { a.onSub(PersoSub.START.key) })
        SwCard(a, ui("Taskbar"), description = ui("Taskbar items, system tray, alignment and size"), icon = FluentIcons.Regular.Desktop, chevron = true, onClick = { a.onSub(PersoSub.TASKBAR.key) })
    }
}

@Composable
private fun ThemesPage(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    PreviewMonitor(a, Modifier.fillMaxWidth(if (a.compact) 1f else 0.5f), a.uiState?.appTheme to a.isDark)
    SwExpander(
        a, ui("Current theme:"),
        description = ui("Choose a combination of wallpaper and colors to give your desktop more personality"),
        initiallyOpen = true,
        headerTrailing = { SwText(ui(currentThemeName(a, prefs.wallpaperImageIndex)), a, type = SwType.Caption, color = a.w.text2) }
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) { ThemeStrip(a) }
        SwDivider(a)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            SwText(ui("Pick your own wallpaper or picture"), a, Modifier.weight(1f))
            SwButton(a, ui("Browse"), { a.onSub(PersoSub.BACKGROUND.key) })
        }
    }
    SwSection(a, ui("Related settings")) {
        SwCard(a, ui("Colors"), description = ui("Accent color, transparency effects"), icon = FluentIcons.Regular.ColorIcon, chevron = true, onClick = { a.onSub(PersoSub.COLORS.key) })
        SwCard(a, ui("Background"), description = ui("Wallpaper, effects"), icon = FluentIcons.Regular.Wallpaper, chevron = true, onClick = { a.onSub(PersoSub.BACKGROUND.key) })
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
    SwStack {
        SwDropdownCard(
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
        SwToggleCard(
            a, ui("Transparency effects"), transparencyOn,
            onToggle = { a.vm?.setTransparencyEffects(!transparencyOn) },
            description = ui("Windows and surfaces appear translucent with a blur"),
            icon = FluentIcons.Regular.Speaker2
        )
        if (transparencyOn) {
            SwDropdownCard(
                a, ui("Blur style"), BlurStyle.entries.map { it.label }, BlurPrefs.style.label,
                onSelect = { c -> BlurPrefs.set(a.ctx, BlurStyle.entries.first { it.label == c }) },
                description = ui("Windows 11 keeps the colours behind a surface vivid, like real Acrylic"),
                icon = FluentIcons.Regular.ColorIcon,
                label = { ui(it) }
            )
        }
        // PLACEHOLDER — accent picker. Bluebird's accent comes from your theme system (bluebirdColors.AccentBlue).
        // Wire the swatches below to it when that exists, then drop the info bar and the 0.5 alpha.
        SwExpander(
            a, ui("Accent color"),
            description = ui("Choose an accent color for buttons and highlights"),
            icon = FluentIcons.Regular.ColorIcon,
            headerTrailing = { Box(Modifier.size(20.dp).background(a.accent, CircleShape)) }
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwInfoBar(a, ui("Accent colors aren't connected yet. Bluebird currently uses one accent everywhere."))
                SwText(ui("Windows colors"), a, type = SwType.Caption, color = a.w.text2)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).alpha(0.5f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    accentSamples.take(12).forEach { c -> SwSwatch(a, c, selected = false, onClick = {}) }
                }
            }
        }
    }
    SwSection(a, ui("Related settings")) {
        SwCard(a, ui("Themes"), description = ui("Light, dark and system themes with wallpapers"), icon = FluentIcons.Regular.PaintBrush, chevron = true, onClick = { a.onSub(PersoSub.THEMES.key) })
    }
}

// ── Background ───────────────────────────────────────────────────────────────

@Composable
private fun BackgroundPage(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    // Same first-install remap the desktop uses: an untouched install shows Default, not Apparent.
    var wallpaperMode by remember {
        mutableStateOf(
            if (prefs.wallpaperMode == DesktopWallpaperMode.APPARENT && !prefs.wallpaperModeEverSet) DesktopWallpaperMode.DEFAULT
            else prefs.wallpaperMode
        )
    }
    var gradientIdx by remember { mutableStateOf(prefs.wallpaperGradientIndex) }
    var imageIdx by remember { mutableStateOf(prefs.wallpaperImageIndex) }
    // Slideshow OFF: just imageIdx is used and this holds only that index. Slideshow ON: the ticked pictures
    // (at least two) that the desktop rotates through.
    var imageSelection by remember { mutableStateOf(prefs.defaultWallpaperSelection) }
    var slideshow by remember { mutableStateOf(prefs.wallpaperSlideshow) }
    var slideshowMin by remember { mutableStateOf(prefs.wallpaperSlideshowMinutes) }
    var customHistory by remember { mutableStateOf(prefs.customWallpaperHistory) }
    var activeCustomUri by remember { mutableStateOf(prefs.customWallpaperUri) }
    val gradientNames = remember { listOf("Ocean Depth", "Midnight Blue", "Carbon", "Sunset Tricolor", "Forest Lime") }
    val scope = rememberCoroutineScope()
    // Choosing a picture yourself restarts the slideshow clock, so it is not swapped a moment later.
    val restartClock: () -> Unit = { prefs.wallpaperLastChangeMs = System.currentTimeMillis() }

    // The slideshow changes the wallpaper in the background; keep the tiles in step with it.
    DisposableEffect(prefs) {
        val shared = a.ctx.getSharedPreferences("desktop_prefs", Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            gradientIdx = prefs.wallpaperGradientIndex
            imageIdx = prefs.wallpaperImageIndex
            activeCustomUri = prefs.customWallpaperUri
            imageSelection = prefs.defaultWallpaperSelection
        }
        shared.registerOnSharedPreferenceChangeListener(listener)
        onDispose { shared.unregisterOnSharedPreferenceChangeListener(listener) }
    }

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
                        restartClock()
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

    SwStack {
        SwDropdownCard(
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
                // Switching to Custom shows the newest of the user's pictures instead of an empty background.
                else if (prefs.customWallpaperUri.isEmpty()) {
                    prefs.customWallpaperHistory.lastOrNull()?.let { prefs.customWallpaperUri = it }
                }
                restartClock()
            },
            description = ui("Personalize your background"),
            icon = FluentIcons.Regular.Wallpaper
        )

        val slideshowHint = when {
            !slideshow -> ui("Off. The wallpaper you pick stays until you change it.")
            wallpaperMode == DesktopWallpaperMode.APPARENT -> ui("Rotates through the colour presets.")
            wallpaperMode == DesktopWallpaperMode.CUSTOM && customHistory.size < 2 -> ui("Add at least two pictures of your own to rotate them.")
            wallpaperMode == DesktopWallpaperMode.CUSTOM -> ui("Rotates through all your own pictures.")
            else -> ui("Rotates through the pictures you tick below.")
        }
        SwToggleCard(
            a, ui("Slideshow"), checked = slideshow,
            onToggle = {
                val on = !slideshow
                slideshow = on
                prefs.wallpaperSlideshow = on
                Edition.event("wallpaper_slideshow", "on" to on)
                // Turning it on with one picture ticked would never change anything: start with all of them
                // ticked, the user can untick. Turning it off keeps just the picture now showing.
                val set = if (on) { if (imageSelection.size < 2) DEFAULT_WALLPAPERS.indices.toSet() else imageSelection } else setOf(imageIdx)
                imageSelection = set
                prefs.defaultWallpaperSelection = set
                restartClock()
            },
            description = slideshowHint,
            icon = FluentIcons.Regular.Wallpaper
        )
        if (slideshow) {
            SwDropdownCard(
                a, ui("Change picture every"),
                options = WALLPAPER_SLIDESHOW_MINUTES.map { slideshowIntervalLabel(it) },
                selected = slideshowIntervalLabel(slideshowMin),
                onSelect = { label ->
                    val m = slideshowIntervalFromLabel(label)
                    slideshowMin = m
                    prefs.wallpaperSlideshowMinutes = m
                    restartClock()
                },
                description = ui("The countdown restarts whenever you change a setting here.")
            )
        }

        when (wallpaperMode) {
            DesktopWallpaperMode.APPARENT -> {
                wallpaperGradients.forEachIndexed { idx, gradient ->
                    SwCard(
                        a, ui(gradientNames.getOrElse(idx) { stringResource(R.string.preset_n, idx + 1) }),
                        leading = {
                            Box(
                                Modifier.size(36.dp, 22.dp).clip(RoundedCornerShape(4.dp))
                                    .background(Brush.linearGradient(gradient, start = Offset(0f, 0f), end = Offset(200f, 100f)))
                            )
                        },
                        onClick = { gradientIdx = idx; prefs.wallpaperGradientIndex = idx; restartClock() }
                    ) { SwRadio(a, idx == gradientIdx) }
                }
            }
            DesktopWallpaperMode.DEFAULT -> {
                SwPanel(a) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SwText(stringResource(R.string.wallpaper_image), a, weight = FontWeight.SemiBold)
                        SwText(
                            if (slideshow) ui("Tick the pictures to rotate through. Keep at least two ticked.")
                            else ui("Tap a picture to use it as your wallpaper."),
                            a, type = SwType.Caption, color = a.w.text2
                        )
                        if (DEFAULT_WALLPAPERS.all { it == 0 }) {
                            Box(Modifier.fillMaxWidth().height(80.dp).clip(SwShapes.Control).background(a.w.subtleHover), contentAlignment = Alignment.Center) {
                                SwText(stringResource(R.string.add_wallpapers_to_res_drawable_nas), a, type = SwType.Caption, color = a.w.text2, textAlign = TextAlign.Center)
                            }
                        } else {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DEFAULT_WALLPAPERS.forEachIndexed { idx, resId ->
                                    // Slideshow off: one picture, the one in use. Slideshow on: every ticked picture.
                                    val isSelected = if (slideshow) idx in imageSelection else idx == imageIdx
                                    PickTile(a, isSelected, {
                                        if (slideshow) {
                                            // A slideshow needs at least two pictures; turn the slideshow off to use just one.
                                            val updated = if (idx in imageSelection) {
                                                if (imageSelection.size > 2) imageSelection - idx else imageSelection
                                            } else imageSelection + idx
                                            imageSelection = updated
                                            prefs.defaultWallpaperSelection = updated
                                            if (imageIdx !in updated) {
                                                val first = updated.minOrNull() ?: 0
                                                imageIdx = first
                                                prefs.wallpaperImageIndex = first
                                            }
                                        } else {
                                            imageIdx = idx
                                            prefs.wallpaperImageIndex = idx
                                            imageSelection = setOf(idx)
                                            prefs.defaultWallpaperSelection = setOf(idx)
                                            restartClock()
                                        }
                                    }) {
                                        if (resId != 0) {
                                            AsyncImage(resId, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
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
                SwPanel(a) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SwText(stringResource(R.string.your_wallpapers), a, weight = FontWeight.SemiBold)
                        SwText(stringResource(R.string.tap_one_to_use_it_or_add_another_from), a, type = SwType.Caption, color = a.w.text2)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            customHistory.forEach { u ->
                                val isActive = u == activeCustomUri
                                PickTile(a, isActive, { prefs.customWallpaperUri = u; activeCustomUri = u; restartClock() }) {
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

    SwSection(a, ui("Related settings")) {
        SwCard(a, ui("Background effects"), description = ui("Animations and live wallpapers"), icon = FluentIcons.Regular.PaintBrush, chevron = true, onClick = { a.onSub(PersoSub.EFFECTS.key) })
        SwCard(a, ui("Themes"), description = ui("Wallpaper and color combinations"), icon = FluentIcons.Regular.ColorIcon, chevron = true, onClick = { a.onSub(PersoSub.THEMES.key) })
    }
}

@Composable
private fun BackgroundEffectsPage(a: ScreenArgs) {
    val bg = a.uiState?.backgroundEffects ?: BackgroundEffectsState()
    val liveActive = bg.liveWallpaper != LiveWallpaperType.NONE

    SwSection(a, stringResource(R.string.background_animation)) {
        SwText(stringResource(R.string.select_one_or_more_to_mix_them), a, type = SwType.Caption, color = a.w.text2, modifier = Modifier.padding(bottom = 4.dp))
        BgAnimationType.entries.forEach { type ->
            SwToggleCard(
                a, ui(bgAnimationLabel(type)), type in bg.activeAnimations,
                onToggle = { a.vm?.toggleBgAnimation(type) },
                enabled = !liveActive,
                icon = null
            )
        }
        SwCard(a, stringResource(R.string.intensity), enabled = !liveActive, stack = true) {
            SwText("${bg.intensity}%", a, type = SwType.Caption, color = a.w.text2)
            SwSlider(a, bg.intensity.toFloat(), { a.vm?.setBgAnimationIntensity(it.toInt()) }, Modifier.width(220.dp), 10f..100f)
        }
        if (bg.activeAnimations.isNotEmpty()) {
            SwCard(a, stringResource(R.string.turn_off_animations), stack = true) {
                SwButton(a, ui("Turn off"), { a.vm?.clearBgAnimations() })
            }
        }
    }

    SwSection(a, stringResource(R.string.live_wallpaper)) {
        SwText(stringResource(R.string.replaces_the_static_wallpaper_and), a, type = SwType.Caption, color = a.w.text2, modifier = Modifier.padding(bottom = 4.dp))
        SwPanel(a) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val offActive = bg.liveWallpaper == LiveWallpaperType.NONE
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PickTile(a, offActive, { a.vm?.setLiveWallpaper(LiveWallpaperType.NONE) }) {
                        Box(Modifier.fillMaxSize().background(a.w.subtleHover), contentAlignment = Alignment.Center) {
                            Icon(FluentIcons.Regular.Dismiss, null, tint = a.w.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                    SwText(stringResource(R.string.off), a, type = SwType.Caption, color = if (offActive) a.w.text1 else a.w.text2)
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
                        SwText(label, a, type = SwType.Caption, color = if (isActive) a.w.text1 else a.w.text2)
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
    val layoutVersion = StartLayoutPrefs.version
    val layout = remember(layoutVersion) { StartLayoutPrefs.style(a.ctx) }
    val allView = remember(layoutVersion) { StartLayoutPrefs.allView(a.ctx) }
    SwStack {
        SwDropdownCard(
            a, ui("Start layout"), StartStyle.entries.map { it.label }, layout.label,
            onSelect = { c -> StartLayoutPrefs.setStyle(a.ctx, StartStyle.entries.first { it.label == c }) },
            description = ui("All in one scrolls Pinned, Recommended and All together. Floating cards has no outer panel"),
            icon = FluentIcons.Regular.Home,
            label = { ui(it) }
        )
        if (layout != StartStyle.CLASSIC) {
            SwDropdownCard(
                a, ui("All apps view"), StartAllView.entries.map { it.label }, allView.label,
                onSelect = { c -> StartLayoutPrefs.setAllView(a.ctx, StartAllView.entries.first { it.label == c }) },
                description = ui("How apps are arranged under All"),
                icon = FluentIcons.Regular.Apps,
                label = { ui(it) }
            )
        }
        SwToggleCard(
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

    val itemsVersion = TaskbarItems.version
    val items = remember(itemsVersion) { TaskbarItems.load(ctx) }
    fun save(next: TaskbarSettings) = TaskbarItems.save(ctx, next)

    // Same three groups, in the same order, as Windows 11.
    SwExpander(
        a, ui("Taskbar items"),
        description = ui("Show or hide buttons that appear on the taskbar"),
        initiallyOpen = true
    ) {
        TaskbarRow(a, ui("Search"), FluentIcons.Regular.Search, first = true) {
            SwDropdown(
                a, TaskbarSearchStyle.entries.map { it.label }, items.searchStyle.label,
                onSelect = { choice -> save(items.copy(searchStyle = TaskbarSearchStyle.entries.first { it.label == choice })) },
                minWidth = 180.dp, label = { ui(it) }
            )
        }
        TaskbarRow(a, ui("Start and search icons"), FluentIcons.Regular.Apps) {
            SwDropdown(
                a, TaskbarIconStyle.entries.map { it.label }, items.iconStyle.label,
                onSelect = { choice -> save(items.copy(iconStyle = TaskbarIconStyle.entries.first { it.label == choice })) },
                minWidth = 180.dp, label = { ui(it) }
            )
        }
        TaskbarRow(a, ui("Widgets"), FluentIcons.Regular.Apps) {
            SwToggle(a, items.showWidgets, onCheckedChange = { save(items.copy(showWidgets = it)) })
        }
        TaskbarRow(a, ui("Show desktop icons button"), FluentIcons.Regular.Desktop) {
            SwToggle(a, items.showDesktopButton, onCheckedChange = { save(items.copy(showDesktopButton = it)) })
        }
        TaskbarRow(a, ui("Recent apps"), FluentIcons.Regular.Apps, description = ui("Show the apps from Start's Recommended on the taskbar")) {
            SwToggle(a, items.showRecentApps, onCheckedChange = { save(items.copy(showRecentApps = it)) })
        }
        if (items.showRecentApps) {
            TaskbarRow(a, ui("Most recent apps shown"), description = ui("From 2 to 6")) {
                SwDropdown(
                    a, (2..6).map { it.toString() }, items.recentAppsMax.toString(),
                    onSelect = { save(items.copy(recentAppsMax = it.toInt())) }
                )
            }
        }
    }

    SwExpander(a, ui("System tray icons"), description = ui("Choose which icons can appear in the system tray")) {
        TaskbarRow(a, ui("Wi-Fi"), FluentIcons.Regular.WiFi1, first = true) {
            SwToggle(a, items.showNetwork, onCheckedChange = { save(items.copy(showNetwork = it)) })
        }
        TaskbarRow(a, ui("Volume"), FluentIcons.Regular.Speaker2) {
            SwToggle(a, items.showVolume, onCheckedChange = { save(items.copy(showVolume = it)) })
        }
        TaskbarRow(a, ui("Battery"), FluentIcons.Regular.Battery10) {
            SwToggle(a, items.showBattery, onCheckedChange = { save(items.copy(showBattery = it)) })
        }
        TaskbarRow(a, ui("Clock and date"), FluentIcons.Regular.ClockAlarm) {
            SwToggle(a, items.showClock, onCheckedChange = { save(items.copy(showClock = it)) })
        }
    }

    SwExpander(a, ui("Taskbar behaviors"), description = ui("Taskbar alignment and size"), initiallyOpen = true) {
        val alignLeft = TaskbarAlignment.isLeft(ctx)
        TaskbarRow(
            a, ui("Taskbar alignment"), first = true,
            description = ui("Where Start, Search and the apps sit")
        ) {
            SwDropdown(
                a, listOf("Left", "Center"), if (alignLeft) "Left" else "Center",
                onSelect = { TaskbarAlignment.setLeft(ctx, it == "Left") },
                label = { ui(it) }
            )
        }
        TaskbarRow(
            a, ui("Use alignment in portrait"),
            description = ui("Off keeps the compact taskbar on portrait phones")
        ) {
            SwToggle(a, TaskbarAlignment.inPortrait(ctx), onCheckedChange = { TaskbarAlignment.setInPortrait(ctx, it) })
        }
        TaskbarRow(
            a, ui("Taskbar size"),
            description = ui("Automatic picks the best fit (now ${nameOf(automatic)}, ${TaskbarSizes.forLevel(automatic).heightDp} dp)")
        ) {
            SwDropdown(
                a, TaskbarSizeSetting.entries.map { nameOf(it) }, nameOf(selected),
                onSelect = { choice ->
                    selected = TaskbarSizeSetting.entries.first { nameOf(it) == choice }
                    TaskbarSizePrefs.set(ctx, selected)
                },
                label = { ui(it) }
            )
        }
    }

    // ── Status bar and navigation bar ────────────────────────────────────────
    var showStatus by remember { mutableStateOf(SystemBarsPrefs.showStatusBar(ctx)) }
    var immersive by remember { mutableStateOf(SystemBarsPrefs.immersiveNavBar(ctx)) }
    var barColor by remember { mutableStateOf(SystemBarsPrefs.navBarColorMode(ctx)) }
    var landscapeBoundary by remember { mutableStateOf(SystemBarsPrefs.landscapeBoundary(ctx)) }
    val navigationStyle = rememberNavigationStyle()

    SwSection(a, ui("Status bar")) {
        SwToggleCard(
            a, ui("Show status bar"), showStatus,
            onToggle = { showStatus = !showStatus; SystemBarsPrefs.setShowStatusBar(ctx, showStatus) },
            description = ui("Keep the Android status bar (clock, battery, signal) visible above the desktop. Off hides it for a full-screen look")
        )
    }

    SwSection(a, ui("Navigation bar")) {
        if (navigationStyle == NavigationStyle.GESTURE) {
            SwInfoBar(
                a,
                ui("You are using gesture navigation. The options below are made for the 3-button bar (Back, Home, Recents), so they are not recommended with gestures and have little or no effect.")
            )
        }
        SwToggleCard(
            a, ui("Immersive navigation bar"), immersive,
            onToggle = { immersive = !immersive; SystemBarsPrefs.setImmersiveNavBar(ctx, immersive) },
            description = ui("Hide Back, Home and Recents until you swipe in from the edge. They can pop back up when a menu opens")
        )
        SwRadioCard(
            a, ui("Black bar"), barColor == NavBarColorMode.BLACK,
            onClick = { barColor = NavBarColorMode.BLACK; SystemBarsPrefs.setNavBarColorMode(ctx, barColor) },
            description = ui("Default. A solid black bar keeps the taskbar easy to see")
        )
        SwRadioCard(
            a, ui("Contrasting bar"), barColor == NavBarColorMode.CONTRAST,
            onClick = { barColor = NavBarColorMode.CONTRAST; SystemBarsPrefs.setNavBarColorMode(ctx, barColor) },
            description = ui("A shade close to the taskbar colour that still sets it apart, in light and dark theme")
        )
        SwRadioCard(
            a, ui("Match the taskbar"), barColor == NavBarColorMode.TASKBAR,
            onClick = { barColor = NavBarColorMode.TASKBAR; SystemBarsPrefs.setNavBarColorMode(ctx, barColor) },
            description = ui("The taskbar colour continues behind the buttons")
        )
        SwToggleCard(
            a, ui("Keep the bar outside the desktop in landscape"), landscapeBoundary,
            onToggle = {
                landscapeBoundary = !landscapeBoundary
                SystemBarsPrefs.setLandscapeBoundary(ctx, landscapeBoundary)
            },
            description = ui("In landscape the bar stays at the edge of the screen, in black, instead of sitting under the taskbar. Adapts to the bar on the side (most phones) or at the bottom (most tablets)")
        )
    }
}

/** One row inside a Taskbar expander: label on the left, control on the right. */
@Composable
private fun TaskbarRow(
    a: ScreenArgs,
    title: String,
    icon: ImageVector? = null,
    description: String? = null,
    first: Boolean = false,
    control: @Composable () -> Unit
) {
    if (!first) SwDivider(a)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) Icon(icon, null, tint = a.w.text1, modifier = Modifier.size(20.dp))
        else Spacer(Modifier.width(20.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            SwText(title, a)
            if (description != null) SwText(description, a, type = SwType.Caption, color = a.w.text2)
        }
        Spacer(Modifier.width(12.dp))
        control()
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
    SwSection(a, ui("Vision")) {
        SwDropdownCard(
            a, ui("Display size"),
            options = io.github.norbertweb.bluebird.DisplaySize.entries.map { it.label },
            selected = io.github.norbertweb.bluebird.DisplaySettings.size.label,
            onSelect = { choice ->
                io.github.norbertweb.bluebird.DisplaySettings.apply(
                    a.ctx, io.github.norbertweb.bluebird.DisplaySize.byLabel(choice)
                )
            },
            description = ui("How large everything is drawn. Larger is easier to read and tap, but fits less on screen"),
            icon = FluentIcons.Regular.Window,
            label = { ui(it) }
        )
        SwInfoBar(a, ui("Compact is the default. System size uses your phone's own size, so text and buttons are largest. Nothing is ever drawn smaller than 60% of your phone's own size."))
        SwCard(
            a, ui("Text size"), description = ui("Make the text in Settings bigger or smaller"),
            icon = FluentIcons.Regular.TextFont, stack = true
        ) {
            SwText("${(size * 100).toInt()}%", a, type = SwType.Caption, color = a.w.text2)
            SwSlider(a, size, { size = it; a.vm?.setTextScale(it) }, Modifier.width(220.dp), 0.8f..1.4f)
        }
        SwPanel(a) {
            Box(Modifier.fillMaxWidth().clip(SwShapes.Control).background(a.w.subtleHover).padding(12.dp)) {
                Text(ui("Sample text"), color = a.w.text1, fontSize = (14 * size).sp)
            }
        }
        SwToggleCard(
            a, ui("Transparency effects"), transparencyOn,
            onToggle = { a.vm?.setTransparencyEffects(!transparencyOn) },
            description = ui("Windows and surfaces appear translucent with a blur"),
            icon = FluentIcons.Regular.Speaker2
        )
    }
    SwSection(a, ui("Interaction")) {
        AndroidLinkCard(a, ui("Keyboard"), ui("On-screen and hardware keyboard settings in Android"), FluentIcons.Regular.Keyboard, "android.settings.HARD_KEYBOARD_SETTINGS")
        AndroidLinkCard(a, ui("Android accessibility"), ui("TalkBack, display size and more in Android"), FluentIcons.Regular.Open, Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }
}

// ── Pages Android owns: each card opens the matching system screen ───────────

@Composable
internal fun AndroidLinkCard(a: ScreenArgs, title: String, subtitle: String, icon: ImageVector, action: String) {
    SwCard(a, title, description = subtitle, icon = icon, external = true, onClick = {
        runCatching { a.ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    })
}

@Composable
internal fun BluetoothDevicesPage(a: ScreenArgs) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val mouse = io.github.norbertweb.bluebird.ui.components.MousePointer
    androidx.compose.runtime.remember { mouse.load(context) }
    SwStack {
        SwToggleCard(
            a, ui("Mouse pointer"), mouse.enabled, { mouse.set(context, !mouse.enabled) },
            description = ui("Show a pointer that moves to where you touch")
        )
    }
    SwInfoBar(a, ui("Bluebird runs on Android, so Android manages your devices. These open the matching Android screen."))
    SwStack {
        AndroidLinkCard(a, ui("Bluetooth"), ui("Pair and manage Bluetooth devices"), FluentIcons.Regular.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS)
        AndroidLinkCard(a, ui("Printers & scanners"), ui("Add printers and manage printing"), FluentIcons.Regular.Print, Settings.ACTION_PRINT_SETTINGS)
        AndroidLinkCard(a, ui("Cast"), ui("Cast the screen to a display"), FluentIcons.Regular.Cast, Settings.ACTION_CAST_SETTINGS)
        AndroidLinkCard(a, ui("Keyboard"), ui("Hardware keyboard settings"), FluentIcons.Regular.Keyboard, "android.settings.HARD_KEYBOARD_SETTINGS")
    }
}

@Composable
internal fun NetworkInternetPage(a: ScreenArgs) {
    SwInfoBar(a, ui("Bluebird runs on Android, so Android manages your connections. These open the matching Android screen."))
    SwStack {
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
    SwStack {
        SwCard(
            a, ui("Game Mode"), description = ui("Not available yet. Bluebird will optimize performance for games here"),
            icon = FluentIcons.Regular.Games, enabled = false
        ) { SwChip(a, ui("Coming soon")) }
        SwCard(
            a, ui("Captures"), description = ui("Not available yet. Screenshot and recording options will appear here"),
            icon = FluentIcons.Regular.Video, enabled = false
        ) { SwChip(a, ui("Coming soon")) }
    }
}
