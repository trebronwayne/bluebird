package io.github.norbertweb.bluebird.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Airplane
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.Bluetooth
import fluent.ui.system.icons.regular.Cast
import fluent.ui.system.icons.regular.CellularData4
import fluent.ui.system.icons.regular.DataUsage
import fluent.ui.system.icons.regular.Games
import fluent.ui.system.icons.regular.LockClosedKey
import fluent.ui.system.icons.regular.Print
import fluent.ui.system.icons.regular.Video
import fluent.ui.system.icons.regular.WiFi1
import fluent.ui.system.icons.regular.ChevronDown
import fluent.ui.system.icons.regular.ChevronRight
import fluent.ui.system.icons.regular.ChevronUp
import fluent.ui.system.icons.regular.Color as ColorIcon
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Home
import fluent.ui.system.icons.regular.Keyboard
import fluent.ui.system.icons.regular.Open
import fluent.ui.system.icons.regular.PaintBrush
import fluent.ui.system.icons.regular.Speaker2
import fluent.ui.system.icons.regular.TextFont
import fluent.ui.system.icons.regular.Wallpaper
import io.github.norbertweb.bluebird.AppTheme
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.DEFAULT_WALLPAPERS
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.DesktopWallpaperMode
import io.github.norbertweb.bluebird.ui.components.ShellSizePrefs
import io.github.norbertweb.bluebird.ui.components.cardHaze

// ─────────────────────────────────────────────────────────────────────────────
// Windows 11 style Settings pages: Personalization (home, Themes, Colors, Background, Start,
// Taskbar), Accessibility, and the "Android handles this" pages (Bluetooth, Network, Gaming).
// Every card is the Add app dialog's flat solid surface (8 dp, no dark outline); with blur on the
// same colour sits over a very light real blur.
// ─────────────────────────────────────────────────────────────────────────────

internal enum class PersoSub(val key: String, val title: String) {
    BACKGROUND("background", "Background"),
    COLORS("colors", "Colors"),
    THEMES("themes", "Themes"),
    START("start", "Start"),
    TASKBAR("taskbar", "Taskbar")
}

internal fun persoTitle(key: String?): String? = PersoSub.entries.firstOrNull { it.key == key }?.title

// ── Row primitives ───────────────────────────────────────────────────────────

/** One Windows 11 settings row card: [icon] title / description ........ trailing  [>] */
@Composable
internal fun WinRow(
    a: ScreenArgs,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: ImageVector? = null,
    iconTint: Color = a.accent,
    chevron: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .cardHaze(a.isDark, shape)
            .background(a.surfaceBg)
            .border(1.dp, settingsStroke(a.isDark), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (icon != null) Icon(icon, null, tint = iconTint, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = a.textColor, fontSize = (14 * a.scale).sp)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, color = a.textColor.copy(alpha = 0.62f), fontSize = (12 * a.scale).sp, lineHeight = (16 * a.scale).sp)
            }
        }
        trailing?.invoke()
        if (chevron) Icon(FluentIcons.Regular.ChevronRight, null, tint = a.textColor.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
    }
}

/** Toggle row with the "On"/"Off" word beside the switch, as in Windows 11. */
@Composable
internal fun WinToggleRow(
    a: ScreenArgs,
    title: String,
    subtitle: String = "",
    icon: ImageVector? = null,
    checked: Boolean,
    onToggle: () -> Unit
) {
    WinRow(a, title, subtitle = subtitle, icon = icon, onClick = onToggle, trailing = {
        Text(
            if (checked) ui("On") else ui("Off"),
            color = a.textColor.copy(alpha = 0.8f), fontSize = (12.5f * a.scale).sp
        )
        Switch(
            checked = checked, onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = a.accent, checkedBorderColor = a.accent,
                uncheckedThumbColor = a.textColor.copy(alpha = 0.75f), uncheckedTrackColor = Color.Transparent,
                uncheckedBorderColor = a.textColor.copy(alpha = 0.55f)
            )
        )
    })
}

@Composable
internal fun SectionLabel(a: ScreenArgs, text: String) {
    Text(
        text, color = a.textColor, fontSize = (14 * a.scale).sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun CardStack(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { content() }
}

// ── Hero: monitor preview + four facts (Personalization home and Themes) ─────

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

@Composable
private fun ThemeHero(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    val mode = prefs.wallpaperMode
    val wp = prefs.wallpaperImageIndex
    val transparency = a.uiState?.transparencyEffects ?: true
    val bgName = when (mode) {
        DesktopWallpaperMode.CUSTOM -> "Picture"
        DesktopWallpaperMode.DEFAULT -> "Bluebird default"
        else -> "Gradient"
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 560.dp
        @Composable fun Monitor(m: Modifier) {
            Box(
                m
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0B0B0B))
                    .padding(6.dp)
            ) { DesktopThumbnail(a.isDark, a.accent, Modifier.fillMaxWidth(), corner = 6.dp) }
        }
        @Composable fun Fact(icon: ImageVector, label: String, value: String, m: Modifier) {
            Row(m, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Icon(icon, null, tint = a.accent, modifier = Modifier.size(20.dp))
                Column {
                    Text(label, color = a.textColor, fontSize = (13 * a.scale).sp)
                    Text(value, color = a.textColor.copy(alpha = 0.7f), fontSize = (12.5f * a.scale).sp)
                }
            }
        }
        @Composable fun Facts(m: Modifier) {
            Column(m, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Fact(FluentIcons.Regular.Wallpaper, ui("Background"), ui(bgName), Modifier.weight(1f))
                    Fact(FluentIcons.Regular.ColorIcon, ui("Color"), ui("Blue"), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    Fact(FluentIcons.Regular.PaintBrush, ui("Theme"), ui(currentThemeName(a, wp)), Modifier.weight(1f))
                    Fact(FluentIcons.Regular.Speaker2, ui("Transparency"), if (transparency) ui("On") else ui("Off"), Modifier.weight(1f))
                }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.Top) {
                Monitor(Modifier.width(300.dp))
                Facts(Modifier.weight(1f).padding(top = 6.dp))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Monitor(Modifier.fillMaxWidth())
                Facts(Modifier.fillMaxWidth())
            }
        }
    }
}

// ── Personalization ─────────────────────────────────────────────────────────

@Composable
internal fun PersonalizationPage(a: ScreenArgs) {
    when (a.sub) {
        PersoSub.THEMES.key -> ThemesPage(a)
        PersoSub.COLORS.key -> ColorsPage(a)
        PersoSub.BACKGROUND.key -> PersonalizationSection(a)
        PersoSub.START.key -> StartPage(a)
        PersoSub.TASKBAR.key -> TaskbarSizeSection(a)
        else -> PersonalizationHome(a)
    }
}

@Composable
private fun PersonalizationHome(a: ScreenArgs) {
    ThemeHero(a)
    SectionLabel(a, ui("Select a theme to apply"))
    ThemeStrip(a)
    CardStack {
        WinRow(a, ui("Background"), subtitle = ui("Background image, gradient or picture, effects"), icon = FluentIcons.Regular.Wallpaper, chevron = true) { a.onSub(PersoSub.BACKGROUND.key) }
        WinRow(a, ui("Colors"), subtitle = ui("Accent color, transparency effects, light or dark mode"), icon = FluentIcons.Regular.ColorIcon, chevron = true) { a.onSub(PersoSub.COLORS.key) }
        WinRow(a, ui("Themes"), subtitle = ui("Install, create, manage"), icon = FluentIcons.Regular.PaintBrush, chevron = true) { a.onSub(PersoSub.THEMES.key) }
        WinRow(a, ui("Start"), subtitle = ui("Size of the Start menu and Search"), icon = FluentIcons.Regular.Home, chevron = true) { a.onSub(PersoSub.START.key) }
        WinRow(a, ui("Taskbar"), subtitle = ui("Taskbar size"), icon = FluentIcons.Regular.Desktop, chevron = true) { a.onSub(PersoSub.TASKBAR.key) }
    }
}

/** The row of theme thumbnails (Windows 11's "Current theme" strip). */
@Composable
private fun ThemeStrip(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    var wallpaper by remember { mutableStateOf(prefs.wallpaperImageIndex) }
    val appTheme = a.uiState?.appTheme
    val dark = a.uiState?.isDarkTheme ?: a.isDark
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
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
            }
        }
        ThemeTile(a, "System", previewDark = true, wallpaperIndex = null, split = true, selected = appTheme == AppTheme.SYSTEM) {
            a.vm?.setAppTheme(AppTheme.SYSTEM)
            if (a.uiState?.isDarkTheme != systemDark) a.vm?.toggleTheme()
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
        Modifier.width(128.dp).clip(outer).clickable(onClick = onClick).padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.fillMaxWidth()
                .border(if (selected) 2.dp else 0.dp, if (selected) a.accent else Color.Transparent, outer)
                .padding(3.dp)
        ) {
            DesktopThumbnail(previewDark, a.accent, Modifier.fillMaxWidth(), corner = 5.dp, split = split, wallpaperIndex = wallpaperIndex)
        }
        Text(
            ui(name), color = a.textColor.copy(alpha = if (selected) 1f else 0.8f), fontSize = (11.5f * a.scale).sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 3.dp)
        )
    }
}

@Composable
private fun ThemesPage(a: ScreenArgs) {
    val prefs = remember { DesktopPreferences(a.ctx) }
    var expanded by remember { mutableStateOf(true) }
    ThemeHero(a)
    // "Current theme:" card — header row, then the thumbnail strip and a footer row.
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).cardHaze(a.isDark, shape).background(a.surfaceBg)
            .border(1.dp, settingsStroke(a.isDark), shape)
    ) {
        Row(
            Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(ui("Current theme:"), color = a.textColor, fontSize = (14 * a.scale).sp)
                Text(
                    ui("Choose a combination of wallpaper and colors to give your desktop more personality"),
                    color = a.textColor.copy(alpha = 0.62f), fontSize = (12 * a.scale).sp
                )
            }
            Text(ui(currentThemeName(a, prefs.wallpaperImageIndex)), color = a.textColor.copy(alpha = 0.8f), fontSize = (12.5f * a.scale).sp)
            Icon(
                if (expanded) FluentIcons.Regular.ChevronUp else FluentIcons.Regular.ChevronDown, null,
                tint = a.textColor.copy(alpha = 0.7f), modifier = Modifier.padding(start = 12.dp).size(14.dp)
            )
        }
        if (expanded) {
            Box(Modifier.fillMaxWidth().background(a.textColor.copy(alpha = 0.035f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                ThemeStrip(a)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(ui("Pick your own wallpaper or picture"), color = a.textColor, fontSize = (13.5f * a.scale).sp, modifier = Modifier.weight(1f))
                Box(
                    Modifier.clip(RoundedCornerShape(6.dp))
                        .background(a.textColor.copy(alpha = 0.08f))
                        .border(1.dp, a.textColor.copy(alpha = 0.06f), RoundedCornerShape(6.dp))
                        .clickable { a.onSub(PersoSub.BACKGROUND.key) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) { Text(ui("Browse"), color = a.textColor, fontSize = (13 * a.scale).sp) }
            }
        }
    }
    SectionLabel(a, ui("Related settings"))
    CardStack {
        WinRow(a, ui("Colors"), subtitle = ui("Accent color, transparency effects"), icon = FluentIcons.Regular.ColorIcon, chevron = true) { a.onSub(PersoSub.COLORS.key) }
        WinRow(a, ui("Background"), subtitle = ui("Wallpaper, effects"), icon = FluentIcons.Regular.Wallpaper, chevron = true) { a.onSub(PersoSub.BACKGROUND.key) }
    }
}

@Composable
private fun ColorsPage(a: ScreenArgs) {
    val transparencyOn = a.uiState?.transparencyEffects ?: true
    val appTheme = a.uiState?.appTheme ?: AppTheme.SYSTEM
    val modeLabel = when (appTheme) {
        AppTheme.LIGHT -> "Light"
        AppTheme.DARK -> "Dark"
        else -> "Use system setting"
    }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    ThemeHero(a)
    CardStack {
        SDropdown(
            icon = FluentIcons.Regular.ColorIcon,
            label = ui("Choose your mode"),
            sub = ui("Change the colors that appear in Bluebird and your apps"),
            options = listOf("Light", "Dark", "Use system setting"),
            selected = modeLabel,
            a = a
        ) { choice ->
            when (choice) {
                "Light" -> a.vm?.setAppTheme(AppTheme.LIGHT)
                "Dark" -> a.vm?.setAppTheme(AppTheme.DARK)
                else -> {
                    a.vm?.setAppTheme(AppTheme.SYSTEM)
                    if (a.uiState?.isDarkTheme != systemDark) a.vm?.toggleTheme()
                }
            }
        }
        WinToggleRow(
            a, ui("Transparency effects"), ui("Windows and surfaces appear translucent with a blur"),
            icon = FluentIcons.Regular.Speaker2, checked = transparencyOn
        ) { a.vm?.setTransparencyEffects(!transparencyOn) }
        WinRow(
            a, ui("Accent color"), subtitle = ui("Bluebird blue. More colors are coming"),
            icon = FluentIcons.Regular.ColorIcon,
            trailing = { Box(Modifier.size(20.dp).background(a.accent, CircleShape)) }
        )
    }
    SectionLabel(a, ui("Related settings"))
    CardStack {
        WinRow(a, ui("Themes"), subtitle = ui("Light, dark and system themes with wallpapers"), icon = FluentIcons.Regular.PaintBrush, chevron = true) { a.onSub(PersoSub.THEMES.key) }
    }
}

@Composable
private fun StartPage(a: ScreenArgs) {
    var large by remember { mutableStateOf(ShellSizePrefs.isLarge(a.ctx)) }
    CardStack {
        WinToggleRow(
            a, ui("Larger Start and Search"),
            ui("Make the Start menu and Search panel bigger. Off keeps them compact, like Windows 11"),
            icon = FluentIcons.Regular.Apps, checked = large
        ) {
            large = !large
            ShellSizePrefs.setLarge(a.ctx, large)
        }
    }
}

// ── Accessibility ───────────────────────────────────────────────────────────

@Composable
internal fun AccessibilityPage(a: ScreenArgs) {
    var size by remember { mutableStateOf(a.uiState?.textScale ?: 1f) }
    val transparencyOn = a.uiState?.transparencyEffects ?: true
    SectionLabel(a, ui("Vision"))
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).cardHaze(a.isDark, shape).background(a.surfaceBg)
            .border(1.dp, settingsStroke(a.isDark), shape)
    ) {
        SSlider(
            icon = FluentIcons.Regular.TextFont,
            label = ui("Text size"),
            sub = ui("Make the text in Settings bigger or smaller"),
            value = size, range = 0.8f..1.4f,
            valueLabel = "${(size * 100).toInt()}%", a = a
        ) {
            size = it
            a.vm?.setTextScale(it)
        }
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 14.dp)
                .clip(RoundedCornerShape(6.dp)).background(a.textColor.copy(alpha = 0.05f)).padding(12.dp)
        ) { Text(ui("Sample text"), color = a.textColor, fontSize = (14 * size).sp) }
    }
    SectionLabel(a, ui("Visual effects"))
    CardStack {
        WinToggleRow(
            a, ui("Transparency effects"), ui("Windows and surfaces appear translucent with a blur"),
            icon = FluentIcons.Regular.Speaker2, checked = transparencyOn
        ) { a.vm?.setTransparencyEffects(!transparencyOn) }
    }
    SectionLabel(a, ui("Interaction"))
    CardStack {
        AndroidLinkRow(a, ui("Keyboard"), ui("On-screen and hardware keyboard settings in Android"), FluentIcons.Regular.Keyboard, "android.settings.HARD_KEYBOARD_SETTINGS")
        AndroidLinkRow(a, ui("Android accessibility"), ui("TalkBack, display size and more in Android"), FluentIcons.Regular.Open, Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }
}

// ── Pages Android owns: open the matching system screen ─────────────────────

@Composable
private fun AndroidLinkRow(a: ScreenArgs, title: String, subtitle: String, icon: ImageVector, action: String) {
    WinRow(a, title, subtitle = subtitle, icon = icon, chevron = true) {
        runCatching {
            a.ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
internal fun BluetoothDevicesPage(a: ScreenArgs) {
    Text(
        ui("Bluebird runs on Android, so Android manages your devices. These open the matching Android screen."),
        color = a.textColor.copy(alpha = 0.65f), fontSize = (12.5f * a.scale).sp
    )
    CardStack {
        AndroidLinkRow(a, ui("Bluetooth"), ui("Pair and manage Bluetooth devices"), FluentIcons.Regular.Bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS)
        AndroidLinkRow(a, ui("Printers & scanners"), ui("Add printers and manage printing"), FluentIcons.Regular.Print, Settings.ACTION_PRINT_SETTINGS)
        AndroidLinkRow(a, ui("Cast"), ui("Cast the screen to a display"), FluentIcons.Regular.Cast, Settings.ACTION_CAST_SETTINGS)
        AndroidLinkRow(a, ui("Keyboard"), ui("Hardware keyboard settings"), FluentIcons.Regular.Keyboard, "android.settings.HARD_KEYBOARD_SETTINGS")
    }
}

@Composable
internal fun NetworkInternetPage(a: ScreenArgs) {
    Text(
        ui("Bluebird runs on Android, so Android manages your connections. These open the matching Android screen."),
        color = a.textColor.copy(alpha = 0.65f), fontSize = (12.5f * a.scale).sp
    )
    CardStack {
        AndroidLinkRow(a, ui("Wi-Fi"), ui("Connect to and manage Wi-Fi networks"), FluentIcons.Regular.WiFi1, Settings.ACTION_WIFI_SETTINGS)
        AndroidLinkRow(a, ui("Mobile network"), ui("Mobile data and network preferences"), FluentIcons.Regular.CellularData4, Settings.ACTION_WIRELESS_SETTINGS)
        AndroidLinkRow(a, ui("Airplane mode"), ui("Stop all wireless communication"), FluentIcons.Regular.Airplane, Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        AndroidLinkRow(a, ui("Data usage"), ui("See which apps use data"), FluentIcons.Regular.DataUsage, "android.settings.DATA_USAGE_SETTINGS")
        AndroidLinkRow(a, ui("VPN"), ui("Add and manage VPN connections"), FluentIcons.Regular.LockClosedKey, "android.settings.VPN_SETTINGS")
    }
}

@Composable
internal fun GamingPage(a: ScreenArgs) {
    CardStack {
        WinRow(
            a, ui("Game Mode"), subtitle = ui("Not available yet. Bluebird will optimize performance for games here"),
            icon = FluentIcons.Regular.Games,
            trailing = { Text(ui("Coming soon"), color = a.textColor.copy(alpha = 0.55f), fontSize = (12.5f * a.scale).sp) }
        )
        WinRow(
            a, ui("Captures"), subtitle = ui("Not available yet. Screenshot and recording options will appear here"),
            icon = FluentIcons.Regular.Video,
            trailing = { Text(ui("Coming soon"), color = a.textColor.copy(alpha = 0.55f), fontSize = (12.5f * a.scale).sp) }
        )
    }
}
