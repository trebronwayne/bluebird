package io.github.norbertweb.bluebird.ui.components

import io.github.norbertweb.bluebird.i18n.localizedAppName
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R

// Icons come from the shared FluentIcon object (FluentIcon.kt), which wraps
// the io.github.niyajali:fluentui-system-icons Compose Multiplatform library.
// Dependency (module build.gradle.kts):
//     implementation("io.github.niyajali:fluentui-system-icons:1.0.1")
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.AppInfo
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.WindowState
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Taskbar Settings State
// ─────────────────────────────────────────────────────────────────────────────
private object TaskbarPrefs {
    const val FILE = "taskbar_settings"
    private const val K_HIDDEN = "taskbarHidden"
    private const val K_SHOW_DESKTOP_ICONS = "show_desktop_icons"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun setHidden(context: Context, hidden: Boolean) {
        prefs(context).edit().putBoolean(K_HIDDEN, hidden).apply()
    }

    fun isHidden(context: Context): Boolean =
        prefs(context).getBoolean(K_HIDDEN, false)

    fun showDesktopIcons(context: Context): Boolean =
        prefs(context).getBoolean(K_SHOW_DESKTOP_ICONS, true)

    fun setShowDesktopIcons(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(K_SHOW_DESKTOP_ICONS, show).apply()
    }
}

// Icon lookups (including `iconForKey`) now come from the shared FluentIcon.kt,
// used by every UI file in this package (Start Menu, Desktop, TaskBar, WindowManager, Settings).

/**
 * Resolves a window's real bitmap icon (e.g. a fetched favicon) off the main thread.
 * Returns null while loading or on any failure/absence, so callers should keep the
 * Material-icon fallback visible until this resolves.
 */
@Composable
fun rememberWindowBitmapIcon(customIconPath: String?): androidx.compose.ui.graphics.ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, customIconPath) {
        value = if (!customIconPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                try {
                    val f = java.io.File(context.filesDir, customIconPath)
                    if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.absolutePath) else null
                } catch (_: Exception) { null }
            }
        } else null
    }
    return bitmap?.asImageBitmap()
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Taskbar
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun bluebirdTaskbar(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    // The production Taskbar intentionally has one fixed, compact form.
    // It follows the Start Menu material and never switches into launcher-style
    // alternate layouts that could crowd narrow screens.
    // One preset (Settings → Appearance → Taskbar) sizes the bar and everything on it together.
    val metricsVersion = TaskbarSizePrefs.version
    val metrics = remember(metricsVersion) { TaskbarSizePrefs.metrics(context) }
    val taskbarHeight = metrics.heightDp.dp
    // Height of the system navigation bar (3 buttons or gesture pill). The taskbar grows by this much so its
    // background fills behind the bar while the icons stay above it. DesktopScreen measures the real height, so
    // every flyout and the desktop icon area clear the navigation bar automatically.
    // Only when the taskbar owns that space: if DesktopScreen already keeps the navigation bar outside
    // the desktop (black / contrast bar, landscape boundary) the taskbar must not add it a second time.
    val taskbarExtends = LocalSystemBarStyle.current.taskbarExtendsUnderNav
    val navBarBottom = if (taskbarExtends) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else 0.dp
    val iconSize = metrics.iconDp.dp
    val taskbarShape = RectangleShape
    val taskbarBorderColor = if (isDark) DS.borderDark else DS.borderLight
    val taskbarEdgeColor = if (isDark) Color(0x1FFFFFFF) else Color(0x1F171A21)
    val showDesktopIcons = remember { TaskbarPrefs.showDesktopIcons(context) }
    var desktopIconsVisible by remember(showDesktopIcons) { mutableStateOf(showDesktopIcons) }

    CompositionLocalProvider(LocalTaskbarMetrics provides metrics) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(taskbarHeight + navBarBottom)
            .hazeMaterial(hazeState, windowsTaskbarMaterial(isDark), taskbarShape)
            // Windows 11: a single hairline on the top edge, no gradient wash and no outline.
            .drawBehind {
                drawLine(
                    color = if (isDark) Color(0x1AFFFFFF) else Color(0x1F000000),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
    ) {
        val wide = TaskbarAlignment.isWide()
        val aligned = TaskbarAlignment.applies()
        val leftAligned = TaskbarAlignment.leftActive()

        // Settings → Personalization → Taskbar. Re-read as soon as something is changed there.
        val itemsVersion = TaskbarItems.version
        val items = remember(itemsVersion) { TaskbarItems.load(context) }

        val widgetsButton: @Composable () -> Unit = {
            if (items.showWidgets) Row(verticalAlignment = Alignment.CenterVertically) {
                TaskbarIconButton(
                    // Left-aligned, Widgets sits by the tray as the weather button, like Windows 11.
                    iconRes = if (leftAligned) R.drawable.ic_taskbar_weather else R.drawable.ic_taskbar_widgets,
                    contentDescription = stringResource(R.string.widgets),
                    isActive = uiState.isWidgetsOpen,
                    isDark = isDark,
                    onClick = { viewModel.toggleWidgets() },
                    iconSize = iconSize
                )
                Spacer(Modifier.width(8.dp))
            }
        }
        val startAndSearch: @Composable () -> Unit = {
            StartButton(
                isActive = uiState.isStartMenuOpen,
                isDark = isDark,
                onClick = { viewModel.toggleStartMenu() }
            )
            Spacer(Modifier.width(6.dp))
            // An aligned bar on a narrow screen has no room for the search box: use the icon.
            val searchStyle = if (!wide && aligned && items.searchStyle == TaskbarSearchStyle.BOX)
                TaskbarSearchStyle.ICON else items.searchStyle
            when (searchStyle) {
                TaskbarSearchStyle.BOX -> SearchPill(
                    isDark = isDark,
                    onClick = { viewModel.toggleSearch() },
                    // Left-aligned, the weather button is already on the right of the bar.
                    onWeatherClick = if (items.showWidgets && !leftAligned) ({ viewModel.toggleWidgets() }) else null
                )
                TaskbarSearchStyle.ICON_AND_LABEL -> SearchLabelButton(
                    isDark = isDark,
                    isActive = uiState.isSearchOpen,
                    onClick = { viewModel.toggleSearch() }
                )
                TaskbarSearchStyle.ICON -> TaskbarIconButton(
                    iconRes = R.drawable.ic_taskbar_search,
                    contentDescription = stringResource(R.string.search),
                    isActive = uiState.isSearchOpen,
                    isDark = isDark,
                    onClick = { viewModel.toggleSearch() },
                    iconSize = iconSize
                )
                TaskbarSearchStyle.HIDDEN -> Unit
            }
            if (items.searchStyle != TaskbarSearchStyle.HIDDEN) Spacer(Modifier.width(6.dp))
        }
        val strip: @Composable (Modifier) -> Unit = { m ->
            TaskbarWindowStrip(
                uiState = uiState,
                viewModel = viewModel,
                iconSize = iconSize,
                isDark = isDark,
                context = context,
                modifier = m.fillMaxHeight()
            )
        }
        val tray: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (items.showDesktopButton) TaskbarIconButton(
                    iconRes = R.drawable.ic_taskbar_show_desktop,
                    contentDescription = if (desktopIconsVisible) stringResource(R.string.hide_desktop_icons) else stringResource(R.string.show_desktop_icons),
                    isDark = isDark,
                    onClick = {
                        val next = !desktopIconsVisible
                        desktopIconsVisible = next
                        TaskbarPrefs.setShowDesktopIcons(context, next)
                    },
                    iconSize = iconSize
                )
                SystemTray(
                    uiState = uiState,
                    settings = items,
                    isDark = isDark,
                    onClickActionCenter = { viewModel.toggleActionCenter() },
                    onClickCalendar = { viewModel.toggleCalendar() }
                )
            }
        }
        val barModifier = Modifier
            .fillMaxSize()
            .then(
                if (taskbarExtends) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                else Modifier
            )
            .padding(horizontal = 6.dp)

        if (aligned && !leftAligned) {
            // Windows 11 "Center": Widgets at the far left, Start + Search + apps in the middle.
            CenteredBar(
                modifier = barModifier,
                start = { widgetsButton() },
                center = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        startAndSearch()
                        strip(Modifier.weight(1f, fill = false))
                    }
                },
                end = { tray() }
            )
        } else {
            // Portrait phones with alignment switched off, and Windows 11 "Left": Start comes first, Widgets goes to the right.
            Row(modifier = barModifier, verticalAlignment = Alignment.CenterVertically) {
                if (!leftAligned) widgetsButton()
                startAndSearch()
                strip(Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                if (leftAligned) widgetsButton()
                tray()
            }
        }
    }
    }
}

@Composable
private fun TaskbarWindowStrip(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    iconSize: Dp,
    isDark: Boolean,
    context: Context,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val pinnedApps = uiState.pinnedTaskbarApps.distinctBy { it.packageName }

    val itemsVersion = TaskbarItems.version
    val items = remember(itemsVersion) { TaskbarItems.load(context) }
    val history = if (items.showRecentApps) rememberRecentDisplays(uiState, viewModel, context) else emptyList()
    // Apps already on the bar (pinned or open) are not repeated.
    val recent = history.filter { r ->
        pinnedApps.none { r.key == "app:${it.packageName}" || r.key == it.packageName } &&
            uiState.openWindows.none { it.title.contains(r.title, ignoreCase = true) }
    }.take(items.recentAppsMax)

    Row(
        modifier = modifier
            .horizontalScroll(scrollState)
            .padding(horizontal = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        pinnedApps.forEach { app ->
            val runningWindowsForApp = remember(uiState.openWindows, app.packageName, app.name) {
                uiState.openWindows.filter { it.title.contains(app.name, ignoreCase = true) }
            }
            val runningWindow = runningWindowsForApp.firstOrNull { !it.isMinimized }
            val isRunning = runningWindowsForApp.isNotEmpty()
            val isActive = runningWindow != null && runningWindow.id == uiState.activeWindowId
            val isMinimized = isRunning && runningWindow == null

            TaskbarAppIcon(
                appInfo = app,
                showLabel = false,
                isRunning = isRunning,
                isActive = isActive,
                isMinimized = isMinimized,
                isDark = isDark,
                onClick = {
                    val existing = uiState.openWindows.firstOrNull { it.title.contains(app.name, true) }
                    if (existing != null) {
                        if (existing.isMinimized) viewModel.restoreWindow(existing.id)
                        else if (existing.id == uiState.activeWindowId) viewModel.minimizeWindow(existing.id)
                        else viewModel.setActiveWindow(existing.id)
                    } else {
                        viewModel.openApp(context, app)
                    }
                },
                onLongClick = {}
            )
        }

        uiState.openWindows.forEach { window ->
            if (pinnedApps.none { window.title.contains(it.name, ignoreCase = true) }) {
                TaskbarWindowIcon(
                    windowState = window,
                    showLabel = false,
                    isActive = window.id == uiState.activeWindowId,
                    isDark = isDark,
                    onClick = {
                        if (window.isMinimized) viewModel.restoreWindow(window.id)
                        else if (window.id == uiState.activeWindowId) viewModel.minimizeWindow(window.id)
                        else viewModel.setActiveWindow(window.id)
                    }
                )
            }
        }

        if (recent.isNotEmpty()) {
            Box(
                Modifier.padding(horizontal = 4.dp).width(1.dp).height(20.dp)
                    .background(if (isDark) Color(0x33FFFFFF) else Color(0x26000000))
            )
            recent.forEach { item -> TaskbarRecentIcon(item, context) }
        }
    }
}
@Composable
private fun TaskbarRecentIcon(item: RecentDisplay, context: Context) {
    val metrics = LocalTaskbarMetrics.current
    var menu by remember(item.key) { mutableStateOf(false) }
    Box(
        Modifier
            .size(metrics.buttonDp.dp)
            .clip(RoundedCornerShape(6.dp))
            .pointerInput(item.key) { detectTapGestures(onTap = { item.open() }, onLongPress = { menu = true }) },
        contentAlignment = Alignment.Center
    ) {
        if (item.iconRes != null) {
            Image(painterResource(item.iconRes), contentDescription = item.title, modifier = Modifier.size(metrics.iconDp.dp))
        } else {
            AppIconSmall(drawable = item.iconDrawable, contentDescription = item.title,
                modifier = Modifier.size(metrics.iconDp.dp).clip(RoundedCornerShape(4.dp)))
        }
        BluebirdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { menu = false; item.open() })
            BluebirdMenuItem(text = { Text(stringResource(R.string.clear)) }, onClick = { menu = false; RecentAppsStore.remove(context, item.key) })
        }
    }
}

@Composable
private fun StartButton(isActive: Boolean, isDark: Boolean, onClick: () -> Unit) {
    val metrics = LocalTaskbarMetrics.current
    var pressed by remember { mutableStateOf(false) }
    // Windows 11 gives the Start button a soft accent glow while the menu is
    // open, plus a lighter press flash — now an instant state switch instead
    // of a spring/tween animation.
    val bgAlpha = if (isActive) 1f else if (pressed) 0.6f else 0f
    val hoverBg = if (isDark) bluebirdColors.HoverBg else bluebirdColors.HoverBgLight
    Box(
        modifier = Modifier
            .size(metrics.startDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isActive) DS.accentStart.copy(alpha = 0.22f * bgAlpha)
                else hoverBg.copy(alpha = bgAlpha)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        StartLogo(
            description = stringResource(R.string.start),
            modifier = Modifier.size(metrics.startLogoDp.dp)
        )
    }
}

/**
 * The four-square Start logo, DRAWN instead of scaled from a 250 px picture. The old picture has
 * gaps only 6 px wide (2.4 % of the logo); shrunk to 28-36 dp the gaps came out about one screen
 * pixel wide and uneven, so the squares looked squeezed together. Here the gap is at least two
 * whole pixels and every square sits on a whole pixel, so the logo stays crisp at every taskbar size.
 */
@Composable
private fun StartLogo(description: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(
        modifier = modifier.semantics { contentDescription = description }
    ) {
        val side = kotlin.math.floor(minOf(size.width, size.height))
        val gap = maxOf(2f, kotlin.math.round(side * 0.05f))
        val tile = kotlin.math.floor((side - gap) / 2f)
        val total = tile * 2f + gap
        val left = kotlin.math.round((size.width - total) / 2f)
        val top = kotlin.math.round((size.height - total) / 2f)
        val radius = androidx.compose.ui.geometry.CornerRadius(tile * 0.16f)
        val none = androidx.compose.ui.geometry.CornerRadius.Zero
        val brush = androidx.compose.ui.graphics.Brush.linearGradient(
            colors = listOf(Color(0xFF4ACFFD), Color(0xFF0179D4)),
            start = androidx.compose.ui.geometry.Offset(left, top),
            end = androidx.compose.ui.geometry.Offset(left + total, top + total)
        )
        fun square(x: Float, y: Float, tl: androidx.compose.ui.geometry.CornerRadius,
                   tr: androidx.compose.ui.geometry.CornerRadius,
                   br: androidx.compose.ui.geometry.CornerRadius,
                   bl: androidx.compose.ui.geometry.CornerRadius) {
            val path = androidx.compose.ui.graphics.Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = x, top = y, right = x + tile, bottom = y + tile,
                        topLeftCornerRadius = tl, topRightCornerRadius = tr,
                        bottomRightCornerRadius = br, bottomLeftCornerRadius = bl
                    )
                )
            }
            drawPath(path, brush)
        }
        // Only the outer corner of each square is rounded, like the Windows 11 logo.
        square(left, top, radius, none, none, none)
        square(left + tile + gap, top, none, radius, none, none)
        square(left, top + tile + gap, none, none, none, radius)
        square(left + tile + gap, top + tile + gap, none, none, radius, none)
    }
}

// (WindowsLogo Canvas glyph removed — StartButton now renders the custom
// ic_taskbar_start_logo.xml gradient logo via painterResource instead.)

// ─────────────────────────────────────────────────────────────────────────────
// Search Pill
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SearchPill(isDark: Boolean, onClick: () -> Unit, onWeatherClick: (() -> Unit)?) {
    val metrics = LocalTaskbarMetrics.current
    var pressed by remember { mutableStateOf(false) }
    val bgColor = if (isDark) {
        if (pressed) Color(0x1FFFFFFF) else Color(0x14FFFFFF)
    } else {
        if (pressed) Color(0x14171A21) else Color(0x0A171A21)
    }
    val borderColor = if (isDark) DS.borderDark else DS.borderLight
    val mutedText = if (isDark) Color(0xFFAAAAAA) else Color(0xFF6B7280)
    val mutedIcon = if (isDark) Color(0xFFBBBBBB) else Color(0xFF6B7280)
    Row(
        modifier = Modifier
            .width(metrics.searchWidthDp.dp).height(metrics.searchHeightDp.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(0.5.dp, borderColor.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Image(painter = painterResource(id = R.drawable.ic_taskbar_search), contentDescription = stringResource(R.string.search), modifier = Modifier.size(metrics.searchIconDp.dp))
        Text(stringResource(R.string.search), color = mutedText, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        // Weather icon inside the bar (like Windows' search highlights) — opens the widgets panel.
        if (onWeatherClick != null) Image(
            painter = painterResource(id = R.drawable.ic_taskbar_weather),
            contentDescription = stringResource(R.string.weather),
            modifier = Modifier
                .size(20.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { onWeatherClick() }) }
        )
    }
}

/** "Search icon and label": the magnifier and the word, without the box. */
@Composable
private fun SearchLabelButton(isDark: Boolean, isActive: Boolean, onClick: () -> Unit) {
    val metrics = LocalTaskbarMetrics.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val hoverBg = if (isDark) bluebirdColors.HoverBg else bluebirdColors.HoverBgLight
    Row(
        modifier = Modifier
            .height(metrics.buttonDp.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) hoverBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Image(painterResource(R.drawable.ic_taskbar_search), contentDescription = null, modifier = Modifier.size(metrics.searchIconDp.dp))
        Text(stringResource(R.string.search), color = textColor, fontSize = 12.sp, maxLines = 1)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Generic Taskbar Icon Button
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun TaskbarIconButton(
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    @androidx.annotation.DrawableRes iconRes: Int? = null,
    isActive: Boolean = false,
    isDark: Boolean = true,
    onClick: () -> Unit,
    iconSize: Dp = 15.dp,
    modifier: Modifier = Modifier
) {
    val metrics = LocalTaskbarMetrics.current
    var pressed by remember { mutableStateOf(false) }
    // Was `val scale = if (pressed) 0.88f else 1f` — an instant hard-cut with
    // no animation at all between the two values, so every icon press in the
    // taskbar (Start, Search, Widgets, Desktop toggle, pinned apps) snapped
    // rather than moved. This is the single most-touched interaction in the
    // whole shell, so it's the highest-leverage place to actually use the
    // Motion spring system (previously defined in SoftUI.kt but never
    // referenced anywhere in the app).
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = Motion.micro(),
        label = "taskbarIconPress"
    )
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val hoverBg = if (isDark) bluebirdColors.HoverBg else bluebirdColors.HoverBgLight
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = modifier
                .size(metrics.buttonDp.dp).scale(scale)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isActive) hoverBg else Color.Transparent)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap   = { onClick() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (iconRes != null) {
                // Colored PNG — drawn with Image so it keeps its own colors (no tint).
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    modifier = Modifier.size(iconSize + 4.dp)
                )
            } else if (icon != null) {
                Icon(imageVector = icon, contentDescription = contentDescription, tint = textColor, modifier = Modifier.size(iconSize))
            }
        }
        if (isActive) {
            Box(Modifier.width(12.dp).height(2.dp)
                .clip(RoundedCornerShape(1.dp)).background(bluebirdColors.AccentBlue))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Pinned App Icon
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun TaskbarAppIcon(
    appInfo: AppInfo,
    showLabel: Boolean,
    isRunning: Boolean,
    isActive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isMinimized: Boolean = false
) {
    val metrics = LocalTaskbarMetrics.current
    var showMenu by remember { mutableStateOf(false) }
    var pressed  by remember { mutableStateOf(false) }
    // Same fix as TaskbarIconButton above — was an instant hard-cut scale.
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = Motion.micro(),
        label = "taskbarAppIconPress"
    )
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val hoverBg = if (isDark) Color(0x12FFFFFF) else Color(0x0A171A21)
    // This is a Material3 DropdownMenu, which renders its own internal
    // Surface that isn't reachable to redirect through hazeMaterial without
    // replacing DropdownMenu with a custom Popup()-based menu (a bigger
    // follow-up, not done in this pass) — so it stays a flat, neutral tint
    // rather than an accent-tinted or blurred one.
    val menuBg = (if (isDark) DS.surfaceDark else DS.surfaceLight).copy(alpha = 0.96f)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .then(if (showLabel) Modifier.width((metrics.buttonDp + 24).dp) else Modifier.size(metrics.buttonDp.dp))
                .height(metrics.buttonDp.dp).scale(scale)
                .clip(RoundedCornerShape(6.dp))
                // Windows 11 states, now clearly readable: the focused app gets a firm lighter
                // button, a running (or minimised) app gets a soft one, and both carry the blue
                // indicator bar underneath. A not-running pinned app stays flat.
                .background(when {
                    isActive  -> if (isDark) Color(0x2EFFFFFF) else Color(0x1F171A21)
                    pressed   -> if (isDark) Color(0x24FFFFFF) else Color(0x16171A21)
                    isRunning -> if (isDark) Color(0x14FFFFFF) else Color(0x0E171A21)
                    else      -> Color.Transparent
                })
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress     = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap       = { onClick() },
                        onLongPress = { showMenu = true }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (showLabel) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    AppIconSmall(drawable = appInfo.icon, contentDescription = appInfo.name,
                        modifier = Modifier.size(metrics.iconDp.dp).clip(RoundedCornerShape(3.dp)))
                    Text(localizedAppName(appInfo.name), color = textColor, fontSize = 10.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                AppIconSmall(drawable = appInfo.icon, contentDescription = appInfo.name,
                    modifier = Modifier.size(metrics.iconDp.dp).clip(RoundedCornerShape(4.dp)))
            }

            BluebirdDropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                BluebirdMenuItem(
                    text = { Text(stringResource(R.string.open), color = textColor, fontSize = 12.sp) },
                    onClick = { showMenu = false; onClick() },
                    leadingIcon = { Icon(imageVector = FluentIcon.Open, contentDescription = null, tint = textColor,
                        modifier = Modifier.size(13.dp)) }
                )
                BluebirdMenuItem(
                    text = { Text(stringResource(R.string.unpin_from_taskbar), color = textColor, fontSize = 12.sp) },
                    onClick = { showMenu = false; onLongClick() },
                    leadingIcon = { Icon(imageVector = FluentIcon.Pin, contentDescription = null, tint = textColor,
                        modifier = Modifier.size(13.dp)) }
                )
                BluebirdMenuItem(
                    text = { Text(stringResource(R.string.close_window), color = DS.badgeRed, fontSize = 12.sp) },
                    onClick = { showMenu = false },
                    leadingIcon = { Icon(imageVector = FluentIcon.Dismiss, contentDescription = null, tint = DS.badgeRed,
                        modifier = Modifier.size(13.dp)) }
                )
            
            AppSystemMenuItems(appInfo.packageName, onDismiss = { showMenu = false }, textColor = textColor)
        }
        }

        TaskbarRunningIndicator(isRunning = isRunning, isActive = isActive, isMinimized = isMinimized, isDark = isDark)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Running Window Icon (supports group badge)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun TaskbarWindowIcon(
    windowState: WindowState,
    showLabel: Boolean,
    isActive: Boolean,
    windowCount: Int = 1,
    isDark: Boolean = true,
    onClick: () -> Unit
) {
    val metrics = LocalTaskbarMetrics.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val hoverBg = if (isDark) bluebirdColors.HoverBg else bluebirdColors.HoverBgLight
    // Focused = firm lighter button, running/minimised = soft one (matches TaskbarAppIcon).
    val bgColor = when {
        isActive -> if (isDark) Color(0x2EFFFFFF) else Color(0x1F171A21)
        else     -> if (isDark) Color(0x14FFFFFF) else Color(0x0E171A21)
    }
    val bmpIcon = rememberWindowBitmapIcon(windowState.customIconPath)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .wrapContentWidth().height(metrics.buttonDp.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(bgColor)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box {
                    if (bmpIcon != null) {
                        Image(bmpIcon, contentDescription = windowState.title,
                            modifier = Modifier.size(metrics.iconDp.dp).clip(RoundedCornerShape(3.dp)))
                    } else {
                        // Now checks for the same custom SVG Start Menu/Desktop use before
                        // falling back to iconForKey()'s Fluent glyph.
                        PngIcon(res = windowIconRes(windowState.iconKey), modifier = Modifier.size(metrics.iconDp.dp))
                    }
                    if (windowCount > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(bluebirdColors.AccentBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$windowCount", color = Color.White, fontSize = 7.sp,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (showLabel) {
                    Text(text = windowState.title,
                        color = if (isActive) textColor else textColor.copy(alpha = 0.8f),
                        fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        TaskbarRunningIndicator(
            isRunning = true, isActive = isActive, isMinimized = windowState.isMinimized, isDark = isDark
        )
    }
}

/**
 * The Windows 11 running-app indicator under a taskbar icon, always in the accent blue:
 *   focused    → long, bright blue bar
 *   running    → short blue bar (softer)
 *   minimized  → the same short bar, dimmer
 *   not running→ nothing (the slot keeps its height so icons never jump)
 * The bar animates between short and long as focus moves.
 */
@Composable
private fun TaskbarRunningIndicator(isRunning: Boolean, isActive: Boolean, isMinimized: Boolean, isDark: Boolean) {
    val width by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isActive) 18.dp else 8.dp,
        animationSpec = androidx.compose.animation.core.tween(160),
        label = "taskbarIndicatorWidth"
    )
    val blue = if (isDark) Color(0xFF60CDFF) else Color(0xFF005FB8)
    val color = when {
        isActive    -> blue
        isMinimized -> blue.copy(alpha = 0.45f)
        else        -> blue.copy(alpha = 0.75f)
    }
    Spacer(Modifier.height(2.dp))
    Box(
        modifier = Modifier
            .width(width).height(3.dp)
            .clip(RoundedCornerShape(1.5.dp))
            .background(if (isRunning || isActive) color else Color.Transparent)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// System Tray
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SystemTray(
    uiState: LauncherUiState,
    settings: TaskbarSettings,
    isDark: Boolean,
    onClickActionCenter: () -> Unit,
    onClickCalendar: () -> Unit
) {
    val metrics = LocalTaskbarMetrics.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        // Wifi + volume + battery are one tap target -> Action Center
        // (quick settings only; no notifications live here anymore).
        if (settings.showNetwork || settings.showVolume || settings.showBattery) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClickActionCenter)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (settings.showNetwork) {
                    Icon(
                        imageVector = if (uiState.isWifiOn) FluentIcon.Wifi else FluentIcon.WifiOff,
                        contentDescription = "Wi-Fi",
                        tint = textColor,
                        modifier = Modifier.size(metrics.trayIconDp.dp)
                    )
                }
                if (settings.showVolume) {
                    Icon(
                        imageVector = when {
                                uiState.volume < 0.01f -> FluentIcon.SpeakerMute
                                uiState.volume < 0.5f  -> FluentIcon.Speaker1
                                else                   -> FluentIcon.Speaker2
                            },
                        contentDescription = stringResource(R.string.media_volume),
                        tint = textColor,
                        modifier = Modifier.size(metrics.trayIconDp.dp)
                    )
                }
                if (settings.showBattery) {
                    Icon(imageVector = FluentIcon.Battery10, contentDescription = stringResource(R.string.battery), tint = textColor,
                        modifier = Modifier.size(metrics.trayIconDp.dp))
                }
            }
        }

        // With all three hidden, a chevron keeps Action Center reachable.
        if (!settings.showNetwork && !settings.showVolume && !settings.showBattery) {
            Box(
                Modifier
                    .size(metrics.buttonDp.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClickActionCenter),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    FluentIcon.ArrowUpward, contentDescription = "Quick settings",
                    tint = textColor, modifier = Modifier.size(metrics.trayIconDp.dp)
                )
            }
        }

        // Clock + date is its own tap target -> Calendar flyout.
        if (settings.showClock) {
            val nowText by produceState(initialValue = "") {
                while (true) {
                    val cal = Calendar.getInstance()
                    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
                    val minute = cal.get(Calendar.MINUTE)
                    val time = if (uiState.use24HourClock) {
                        "${hour24.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
                    } else {
                        val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
                        val amPm = if (hour24 < 12) "AM" else "PM"
                        "$hour12:${minute.toString().padStart(2, '0')} $amPm"
                    }
                    val date = SimpleDateFormat("M/d/yyyy", Locale.getDefault()).format(cal.time)
                    value = "$time\u0000$date"
                    kotlinx.coroutines.delay(30_000)
                }
            }
            val parts = nowText.split('\u0000', limit = 2)
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onClickCalendar)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(parts.getOrElse(0) { "" }, color = textColor, fontSize = 10.sp,
                    fontWeight = FontWeight.Medium, lineHeight = 12.sp)
                Text(parts.getOrElse(1) { "" }, color = textColor.copy(alpha = 0.55f),
                    fontSize = 8.5.sp, lineHeight = 10.sp)
            }
        }
    }
}
