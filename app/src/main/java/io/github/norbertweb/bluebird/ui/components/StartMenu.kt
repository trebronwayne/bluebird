package io.github.norbertweb.bluebird.ui.components

import io.github.norbertweb.bluebird.i18n.localizedAppName
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R

// Icons come from the shared FluentIcon object (FluentIcon.kt), which wraps
// the io.github.niyajali:fluentui-system-icons Compose Multiplatform library.
// Dependency (module build.gradle.kts):
//     implementation("io.github.niyajali:fluentui-system-icons:1.0.1")
// All icons used by this file are centralized in the `FluentIcon` object —
// if a name doesn't exist in the version you pull in, Android Studio's
// FluentIcons.Regular.… autocomplete will show the closest real name.
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.material3.MaterialTheme
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.AppInfo
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

// ─────────────────────────────────────────────────────────
// Helper: Drawable → Bitmap
// ─────────────────────────────────────────────────────────
fun Drawable.toBitmap(): Bitmap {
    if (this is BitmapDrawable) return bitmap
    val w = if (intrinsicWidth > 0) intrinsicWidth else 1
    val h = if (intrinsicHeight > 0) intrinsicHeight else 1
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    // Draw a private copy, never the shared icon instance. Some apps ship an AnimatedVectorDrawable icon;
    // if the shared one has been started anywhere else, drawing it into this bitmap makes Android start the
    // animation on the UI thread, and that crashes ("Animators may only be run on Looper threads") when this
    // runs on a background thread, which is where icons are converted. A fresh copy has no pending animation.
    val target = constantState?.newDrawable()?.mutate() ?: this
    val c = Canvas(bmp); target.setBounds(0, 0, c.width, c.height); target.draw(c)
    return bmp
}

// ─────────────────────────────────────────────────────────
// Layout Mode & Preferences
// ─────────────────────────────────────────────────────────
enum class LayoutMode {
    COMPACT_GRID,
    LARGE_GRID,
    LIST_VIEW,
    HORIZONTAL_SCROLL,
    FAVORITES_BAR,
    MOBILE_HOME
}

enum class AppCategory {
    PINNED, RECENT, SYSTEM, FREQUENT, ALL
}

data class LayoutPreferences(
    val mode: LayoutMode = LayoutMode.COMPACT_GRID,
    val columns: Int = 6,
    val showRecentApps: Boolean = true,
    val iconSize: Int = 38,
    val showLabels: Boolean = true,
    val compactSpacing: Boolean = false,
    val enableCollapsibleGroups: Boolean = true
)

// ─────────────────────────────────────────────────────────
// App usage persistent tracker functions
// ─────────────────────────────────────────────────────────
// Was file-private — MobileHomeView.kt (different file, same module) needs
// this for its new "most-launched" Recent row, so widened to internal
// rather than duplicating the read logic against the same prefs file.
internal fun getAppOpenCount(context: Context, packageName: String): Int {
    val prefs = context.getSharedPreferences("start_menu_usage_prefs", Context.MODE_PRIVATE)
    return prefs.getInt("open_cnt_$packageName", 0)
}

private fun incrementAppOpenCount(context: Context, packageName: String) {
    val prefs = context.getSharedPreferences("start_menu_usage_prefs", Context.MODE_PRIVATE)
    val current = prefs.getInt("open_cnt_$packageName", 0)
    prefs.edit().putInt("open_cnt_$packageName", current + 1).apply()
}

// ─────────────────────────────────────────────────────────
// Pinned built-in (system) apps — lets "Add to Start" on a system app
// (Settings, Terminal, etc.) actually put it in the Pinned tab, the
// same way pinning a regular installed app does.
// ─────────────────────────────────────────────────────────
private const val PINNED_BUILTIN_KEY = "pinned_builtin_apps"

internal fun getPinnedBuiltInAppNames(context: Context): Set<String> {
    val prefs = context.getSharedPreferences(START_MENU_PREFS, Context.MODE_PRIVATE)
    val stored = prefs.getStringSet(PINNED_BUILTIN_KEY, emptySet()) ?: emptySet()
    // "Word Impress" was renamed "Notebook". Pins are saved by name, so keep the old ones working.
    return stored.map { if (it == LEGACY_WORD_IMPRESS) "Notebook" else it }.toSet()
}

private const val LEGACY_WORD_IMPRESS = "Word Impress"

internal fun pinBuiltInApp(context: Context, name: String) {
    val prefs = context.getSharedPreferences(START_MENU_PREFS, Context.MODE_PRIVATE)
    val updated = (prefs.getStringSet(PINNED_BUILTIN_KEY, emptySet()) ?: emptySet()).toMutableSet()
    updated.add(name)
    prefs.edit().putStringSet(PINNED_BUILTIN_KEY, updated).apply()
}

internal fun unpinBuiltInApp(context: Context, name: String) {
    val prefs = context.getSharedPreferences(START_MENU_PREFS, Context.MODE_PRIVATE)
    val updated = (prefs.getStringSet(PINNED_BUILTIN_KEY, emptySet()) ?: emptySet()).toMutableSet()
    updated.remove(name)
    if (name == "Notebook") updated.remove(LEGACY_WORD_IMPRESS)   // an old pin saved under the old name
    prefs.edit().putStringSet(PINNED_BUILTIN_KEY, updated).apply()
}

// ─────────────────────────────────────────────────────────
// Pinned real (device-installed) apps — apps from All Apps whose
// packageName is NOT "bpk:"-prefixed have no ViewModel-backed Start
// list the way bpk apps (pinnedBpkStartIds) and built-in apps
// (PINNED_BUILTIN_KEY above) do. "Add to Start" on these used to fall
// through to pinAppToTaskbar(), which is why it silently pinned to the
// Taskbar instead — the same call the "Pin to Taskbar" option makes.
// This gives them their own persisted Start-pin list, same pattern as
// built-in apps.
// ─────────────────────────────────────────────────────────
private const val PINNED_INSTALLED_START_KEY = "pinned_installed_start_apps"

internal fun getPinnedInstalledStartPackages(context: Context): Set<String> {
    val prefs = context.getSharedPreferences(START_MENU_PREFS, Context.MODE_PRIVATE)
    return prefs.getStringSet(PINNED_INSTALLED_START_KEY, emptySet()) ?: emptySet()
}

internal fun pinInstalledAppToStart(context: Context, packageName: String) {
    val prefs = context.getSharedPreferences(START_MENU_PREFS, Context.MODE_PRIVATE)
    val updated = (prefs.getStringSet(PINNED_INSTALLED_START_KEY, emptySet()) ?: emptySet()).toMutableSet()
    updated.add(packageName)
    prefs.edit().putStringSet(PINNED_INSTALLED_START_KEY, updated).apply()
}

internal fun unpinInstalledAppFromStart(context: Context, packageName: String) {
    val prefs = context.getSharedPreferences(START_MENU_PREFS, Context.MODE_PRIVATE)
    val updated = (prefs.getStringSet(PINNED_INSTALLED_START_KEY, emptySet()) ?: emptySet()).toMutableSet()
    updated.remove(packageName)
    prefs.edit().putStringSet(PINNED_INSTALLED_START_KEY, updated).apply()
}

// ─────────────────────────────────────────────────────────
// Start Menu preferences
// ─────────────────────────────────────────────────────────
private const val START_MENU_PREFS = "start_menu_layout_prefs"

// ─────────────────────────────────────────────────────────
// Design Tokens — Professional Blue / Enterprise
// ─────────────────────────────────────────────────────────
// `DS` (design tokens) now lives in FluentDesignSystem.kt and is shared with
// SearchOverlay.kt — this used to be a private copy that had drifted from
// SearchOverlay's own hardcoded colors/corner-radius, which is why the two
// surfaces looked like different apps. Glass material is now real Fluent
// Acrylic (see HazeBlurSetup.kt) tinted by Bluebird's own wallpaper accent
// (see WallpaperAccent.kt), not a manual opacity setting.

// Icon lookups now come from the shared `FluentIcon` object in FluentIcon.kt,
// used by every UI file in this package (Start Menu, Desktop, TaskBar, Settings).

private enum class StartMenuTab { PINNED, ALL_APPS, RECENT, SEARCH }

private fun timeGreetingRes(): Int {
    return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11  -> R.string.good_morning
        in 12..16 -> R.string.good_afternoon
        else      -> R.string.good_evening
    }
}

// ─────────────────────────────────────────────────────────
// Built-In System Apps Definition
// ─────────────────────────────────────────────────────────
internal val builtInApps = listOf(
    Triple("Settings", FluentIcon.Settings, LauncherScreen.SETTINGS),
    Triple("Calculator", FluentIcon.Calculator, LauncherScreen.CALCULATOR),
    Triple("Calendar", FluentIcon.Calendar, LauncherScreen.CALENDAR),

    Triple("Notebook", FluentIcon.DocumentText, LauncherScreen.WORD_IMPRESS),

    Triple("Files",        FluentIcon.Folder,       LauncherScreen.FILE_EXPLORER),
    Triple("Browser",      FluentIcon.Globe,        LauncherScreen.BROWSER),
    Triple("Bluebird Store", FluentIcon.Storefront,  LauncherScreen.BLUEBIRD_STORE),



    Triple("Media Player", FluentIcon.PlayCircle, LauncherScreen.MEDIA_PLAYER),
    Triple("Recycle Bin",  FluentIcon.Delete,        LauncherScreen.RECYCLE_BIN),
    Triple("Image Viewer", FluentIcon.Image,         LauncherScreen.IMAGE_VIEWER),
    Triple("Text Editor",  FluentIcon.TextFont,      LauncherScreen.PremiumTextEditorScreen),
    Triple("Add Apps Wizard", FluentIcon.Apps,       LauncherScreen.ADD_APPS_WIZARD),





)

/** Colored PNG for a built-in (system) app in Start, or null if it has none. Installed apps are unaffected. */
@androidx.annotation.DrawableRes
internal fun builtInPngIconRes(name: String): Int? =
    builtInApps.firstOrNull { it.first == name }?.let { appIconRes(it.third) }

// ─────────────────────────────────────────────────────────
// MAIN START MENU — WINDOWS 11 STYLE
// The Start surface deliberately follows the Windows 11 visual hierarchy:
// search at the top, pinned apps as the primary content, a lightweight
// All apps switch, and account/power controls at the bottom. Launcher-only
// controls such as layout mode, phone mode, size selectors and edit buttons
// are intentionally removed from the visible surface.
// ─────────────────────────────────────────────────────────
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun StartMenu(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Load installed apps only when Start becomes visible. This keeps launcher
    // startup light while still making All apps and pinning immediately useful.
    LaunchedEffect(Unit) { viewModel.ensureInstalledAppsLoaded() }

    var activeTab by rememberSaveable { mutableStateOf(StartMenuTab.PINNED) }
    // Start's search box always starts blank and owns its own text
    // independently of Search's overlay field. Do NOT seed this from
    // uiState.searchQuery: both Start and Search used to read/write that
    // same shared field, so whichever one you typed in last would leak
    // its text into the other the moment the field was focused.
    var localSearchQuery by rememberSaveable { mutableStateOf("") }
    val isDark = LocalIsDarkTheme.current
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val textSecondary = textPrimary.copy(alpha = 0.62f)
    val panelShape = RoundedCornerShape(DS.cornerRadius)
    val controlShape = RoundedCornerShape(6.dp)

    // One-way only: still publish to the shared ViewModel field in case other
    // UI wants to observe it, but never pull it back into our own local
    // state - that pull is what caused the leak.
    LaunchedEffect(localSearchQuery) {
        delay(100)
        if (localSearchQuery != uiState.searchQuery) viewModel.updateSearchQuery(localSearchQuery)
    }

    // Reset the shared field when Start closes so a stale query can't leak
    // into Search (or back into Start) the next time either one opens.
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { viewModel.updateSearchQuery("") }
    }

    val styleVersion = StartLayoutPrefs.version
    val startStyle = remember(styleVersion) { StartLayoutPrefs.style(context) }
    if (startStyle != StartStyle.CLASSIC) {
        ModernStartMenu(startStyle, uiState, viewModel, hazeState, accent, modifier)
        return
    }

    // Landscape phones are only ~360 dp tall. A fixed 520 dp minimum made Start taller than the
    // screen, so the bottom (Recommended + user/power bar) was pushed off-screen under the pinned
    // grid. Size from the real screen instead, and drop Recommended when space is short.
    val liveDensity = androidx.compose.ui.platform.LocalDensity.current
    val liveHeightDp = with(liveDensity) { androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height.toDp().value }
    val compactHeight = liveHeightDp < 600f
    // Short + wide (landscape phone): put Recommended beside Pinned instead of dropping it, so
    // neither section is squeezed and no icon gets clipped.
    val sideBySide = false // landscape Start is a slim tall column now; Recommended stays hidden when short
    Box(
        modifier = modifier
            .shellPanelSize()
            .shellPanel(hazeState, accent, isDark, panelShape)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Distinct header band with its own boundary (Windows 11 style).
            Win11SearchHeader(isDark = isDark) {
                Windows11StartSearchBar(
                    query = localSearchQuery,
                    isDark = isDark,
                    accent = accent,
                    onQueryChange = {
                        localSearchQuery = it
                        activeTab = if (it.isBlank()) StartMenuTab.PINNED else StartMenuTab.SEARCH
                    }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = if (compactHeight) 16.dp else 24.dp,
                        end = if (compactHeight) 16.dp else 24.dp,
                        top = if (compactHeight) 8.dp else 16.dp,
                        bottom = if (compactHeight) 6.dp else 12.dp
                    )
            ) {
                if (activeTab == StartMenuTab.SEARCH) {
                    SearchResultsView(
                        query = localSearchQuery,
                        uiState = uiState,
                        viewModel = viewModel,
                        isDark = isDark,
                        onClearSearch = {
                            localSearchQuery = ""
                            activeTab = StartMenuTab.PINNED
                        },
                        context = context,
                        layoutPrefs = LayoutPreferences(
                            mode = LayoutMode.COMPACT_GRID,
                            columns = 5,
                            iconSize = 40,
                            showLabels = true
                        )
                    )
                } else if (activeTab == StartMenuTab.ALL_APPS) {
                    Windows11SectionHeader(
                        title = stringResource(R.string.all_apps),
                        actionLabel = stringResource(R.string.setup_back),
                        isDark = isDark,
                        onAction = { activeTab = StartMenuTab.PINNED }
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.weight(1f)) {
                        AllAppsView(
                            uiState = uiState,
                            viewModel = viewModel,
                            isDark = isDark,
                            isExpanded = true,
                            context = context,
                            layoutPrefs = LayoutPreferences(
                                mode = LayoutMode.LIST_VIEW,
                                columns = 1,
                                iconSize = 34,
                                showLabels = true,
                                enableCollapsibleGroups = true
                            )
                        )
                    }
                } else {
                    if (sideBySide) {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1.6f).fillMaxHeight()) {
                                Windows11SectionHeader(
                                    title = stringResource(R.string.pinned),
                                    actionLabel = stringResource(R.string.all_apps_3),
                                    isDark = isDark,
                                    onAction = { activeTab = StartMenuTab.ALL_APPS }
                                )
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.weight(1f)) {
                                    Windows11PinnedContent(uiState, viewModel, context, isDark, textSecondary)
                                }
                            }
                            Column(
                                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                            ) {
                                Windows11RecommendedRow(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    context = context,
                                    isDark = isDark,
                                    textSecondary = textSecondary,
                                    forcedColumns = 1
                                )
                            }
                        }
                    } else {
                        // Pinned always gets first claim on the height; Recommended takes what is left:
                        // a list with as many rows as fit, a single strip of icons when it is tight,
                        // or nothing when even that does not fit.
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                            val bodyH = maxHeight
                            val pinnedMin = 150.dp          // header + one full row of pinned tiles
                            val recoChrome = 50.dp          // its header + gaps
                            val rowsFit = ((bodyH - pinnedMin - recoChrome) / 50.dp).toInt()
                            val stripFits = bodyH - pinnedMin >= recoChrome + 74.dp
                            val recoMode = when {
                                rowsFit >= 2 -> 1           // list
                                stripFits -> 2              // icon strip
                                else -> 0                   // hidden
                            }
                            Column(Modifier.fillMaxSize()) {
                                Windows11SectionHeader(
                                    title = stringResource(R.string.pinned),
                                    actionLabel = stringResource(R.string.all_apps_3),
                                    isDark = isDark,
                                    onAction = { activeTab = StartMenuTab.ALL_APPS }
                                )
                                Spacer(Modifier.height(8.dp))

                                Box(Modifier.weight(1f)) {
                                    Windows11PinnedContent(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        context = context,
                                        isDark = isDark,
                                        textSecondary = textSecondary
                                    )
                                }

                                if (recoMode != 0) {
                                    Spacer(Modifier.height(12.dp))
                                    Windows11RecommendedRow(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        context = context,
                                        isDark = isDark,
                                        textSecondary = textSecondary,
                                        maxRows = if (recoMode == 1) rowsFit.coerceAtMost(6) else 1,
                                        strip = recoMode == 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Windows 11 footer/chrome is a continuous full-width boundary.
            // It should visually belong to the Start surface, not sit inside
            // the content inset like a rounded floating card.
            Windows11StartFooter(
                uiState = uiState,
                viewModel = viewModel,
                isDark = isDark,
                textPrimary = textPrimary,
                controlShape = controlShape
            )
        }
    }
}

@Composable
private fun Windows11StartSearchBar(
    query: String,
    isDark: Boolean,
    accent: Color,
    onQueryChange: (String) -> Unit
) {
    Win11SearchBox(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(R.string.search_apps_settings_documents),
        isDark = isDark,
        accent = accent
    )
}

@Composable
private fun Windows11SectionHeader(
    title: String,
    actionLabel: String? ,
    isDark: Boolean,
    onAction: () -> Unit
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            title,
            color = textPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (!actionLabel.isNullOrBlank()) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)
            ) {
                Text(
                    actionLabel,
                    color = textPrimary.copy(alpha = 0.74f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun Windows11PinnedContent(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    context: Context,
    isDark: Boolean,
    textSecondary: Color
) {
    var pinnedBuiltInNames by remember { mutableStateOf(getPinnedBuiltInAppNames(context)) }
    var pinnedInstalledPackages by remember { mutableStateOf(getPinnedInstalledStartPackages(context)) }

    val pinnedBuiltIns = remember(pinnedBuiltInNames) {
        builtInApps.filter { it.first in pinnedBuiltInNames }
    }
    val pinnedInstalled = remember(pinnedInstalledPackages, uiState.installedApps) {
        uiState.installedApps.filter { it.packageName in pinnedInstalledPackages }
    }
    val bpkPinned = remember(uiState.installedBpkApps, uiState.pinnedBpkStartIds) {
        uiState.installedBpkApps
            .filter { it.id in uiState.pinnedBpkStartIds }
            .map { viewModel.bpkAppInfo(it) }
    }

    val allPinned = remember(bpkPinned, pinnedInstalled) {
        (bpkPinned + pinnedInstalled).distinctBy { it.packageName }
    }

    // Desktop shortcuts / folders / files pinned from the desktop context menu.
    val desktopPinVersion = StartPinnedItems.version
    val customIconVersion = ItemCustomization.version
    val pinnedDesktopFiles = remember(desktopPinVersion, customIconVersion) { StartPinnedItems.existing(context) }

    fun openApp(app: AppInfo) {
        incrementAppOpenCount(context, app.packageName)
        viewModel.openApp(context, app)
    }

    if (allPinned.isEmpty() && pinnedBuiltIns.isEmpty() && pinnedDesktopFiles.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    FluentIcon.Pin,
                    contentDescription = null,
                    tint = textSecondary.copy(alpha = 0.35f),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.pin_apps_to_start),
                    color = textSecondary.copy(alpha = 0.62f),
                    fontSize = 13.sp
                )
                Text(
                    stringResource(R.string.long_press_an_app_and_choose_add_to),
                    color = textSecondary.copy(alpha = 0.38f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    LazyVerticalGrid(
        // Adaptive, not Fixed(5): five 72 dp tiles overflow a 360 dp phone, and leave unused
        // space on a wide tablet or landscape screen.
        columns = GridCells.Adaptive(minSize = 72.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        items(allPinned, key = { "win11_pinned_${it.packageName}" }) { app ->
          Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            AnimatedPinnedIcon(
                app = app,
                isDark = isDark,
                editMode = false,
                onClick = { openApp(app) },
                onUnpin = {
                    if (app.packageName in pinnedInstalledPackages) {
                        unpinInstalledAppFromStart(context, app.packageName)
                        pinnedInstalledPackages = getPinnedInstalledStartPackages(context)
                    } else {
                        viewModel.unpinAppFromTaskbar(app)
                    }
                },
                onPinToTaskbar = { viewModel.pinAppToTaskbar(app) },
                isPinnedToTaskbar = true,
                iconSize = 40,
                showLabel = true,
                category = AppCategory.PINNED
            )
          }
        }

        items(pinnedBuiltIns, key = { "win11_builtin_${it.first}" }) { (name, icon, screen) ->
          Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            AnimatedBuiltInIcon(
                name = name,
                icon = icon,
                isDark = isDark,
                editMode = false,
                onClick = { viewModel.openWindow(screen) },
                onAddToDesktop = {},
                isPinnedToStart = true,
                onTogglePinToStart = {
                    unpinBuiltInApp(context, name)
                    pinnedBuiltInNames = getPinnedBuiltInAppNames(context)
                },
                iconSize = 40,
                showLabel = true
            )
          }
        }

        items(pinnedDesktopFiles, key = { "win11_desktop_item_${it.absolutePath}" }) { file ->
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                PinnedDesktopTile(file = file, isDark = isDark, editMode = false, viewModel = viewModel)
            }
        }
    }
}

internal data class RecentDisplay(
    val key: String,
    val title: String,
    val timestamp: Long,
    val iconRes: Int?,
    val iconDrawable: Drawable?,
    val open: () -> Unit
)

/** The real launch history, newest first, turned into things that can be drawn and opened. */
@Composable
internal fun rememberRecentDisplays(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    context: Context,
    historyVersion: Int = 0
): List<RecentDisplay> {
    // Re-read the real launch history whenever Start opens or the app lists change.
    val entries = remember(uiState.installedApps, uiState.installedBpkApps, uiState.recentApps, historyVersion, RecentAppsStore.version) {
        RecentAppsStore.load(context)
    }
    return remember(entries, uiState.installedApps, uiState.installedBpkApps) {
        entries.mapNotNull { e ->
            when {
                e.key.startsWith("win:") -> {
                    val screen = runCatching { LauncherScreen.valueOf(e.key.removePrefix("win:")) }.getOrNull()
                        ?: return@mapNotNull null
                    RecentDisplay(e.key, e.label, e.timestamp, appIconRes(screen), null) { viewModel.openWindow(screen) }
                }
                e.key.startsWith("bpk:") -> {
                    val id = e.key.removePrefix("bpk:")
                    val app = uiState.installedBpkApps.firstOrNull { it.id == id } ?: return@mapNotNull null
                    val info = viewModel.bpkAppInfo(app)
                    RecentDisplay(e.key, app.name, e.timestamp, null, info.icon) { viewModel.launchBpkApp(id) }
                }
                e.key.startsWith("app:") -> {
                    val pkg = e.key.removePrefix("app:")
                    val app = uiState.installedApps.firstOrNull { it.packageName == pkg } ?: return@mapNotNull null
                    RecentDisplay(e.key, app.name, e.timestamp, null, app.icon) {
                        incrementAppOpenCount(context, app.packageName)
                        viewModel.openApp(context, app)
                    }
                }
                else -> null
            }
        }
    }
}

@Composable
private fun Windows11RecommendedRow(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    context: Context,
    isDark: Boolean,
    textSecondary: Color,
    forcedColumns: Int? = null,
    /** How many rows of the list fit (the caller measured the free height). */
    maxRows: Int = 3,
    /** Tight space: one row of icon tiles (4–6 depending on width) instead of the list. */
    strip: Boolean = false
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    var historyVersion by remember { mutableStateOf(0) }
    val resolved = rememberRecentDisplays(uiState, viewModel, context, historyVersion)

    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val baseCap = if (showAll) 12 else 6

    // Columns follow the real width (about one per 230 dp, 1..3) instead of a fixed pair of
    // stretched halves, so wide panels don't leave huge empty boundaries around each item.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val columns = forcedColumns ?: (maxWidth.value / 230f).toInt().coerceIn(1, 3)
    val stripCount = (maxWidth.value / 76f).toInt().coerceIn(2, 6)
    val visible = if (strip) resolved.take(stripCount)
        else resolved.take(minOf(baseCap, columns * maxRows.coerceAtLeast(1)))
    val canToggle = !strip && resolved.size > 6 && columns * maxRows >= 6
    Column {
        Windows11SectionHeader(
            title = stringResource(R.string.recommended),
            actionLabel = if (canToggle) (if (showAll) stringResource(R.string.less) else stringResource(R.string.more_2)) else "",
            isDark = isDark,
            onAction = { if (canToggle) showAll = !showAll }
        )
        Spacer(Modifier.height(6.dp))

        if (resolved.isEmpty()) {
            // Honest empty state instead of fake, alphabetically-seeded "recent" apps.
            Text(
                stringResource(R.string.no_recent_activities_detected),
                color = textPrimary.copy(alpha = 0.55f),
                fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 4.dp),
                textAlign = TextAlign.Center
            )
        } else if (strip) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                visible.forEach { item ->
                    Windows11RecommendedTile(
                        item = item, isDark = isDark, onClick = item.open,
                        onRemove = { RecentAppsStore.remove(context, item.key); historyVersion++ },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(stripCount - visible.size) { Spacer(Modifier.weight(1f)) }
            }
        } else {
            visible.chunked(columns).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    rowItems.forEach { item ->
                        Windows11RecommendedItem(
                            item = item,
                            isDark = isDark,
                            onClick = item.open,
                            onRemove = {
                                RecentAppsStore.remove(context, item.key)
                                historyVersion++
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    }
}

/** Icon + name tile for the one-row Recommended strip shown when height is tight. */
@Composable
private fun Windows11RecommendedTile(
    item: RecentDisplay,
    isDark: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DS.tileCorner))
                .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }, onLongPress = { menu = true }) }
                .padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (item.iconRes != null) {
                PngIcon(res = item.iconRes, contentDescription = item.title, modifier = Modifier.size(30.dp))
            } else {
                AsyncImage(model = item.iconDrawable, contentDescription = item.title,
                    modifier = Modifier.size(30.dp), contentScale = ContentScale.Fit)
            }
            Text(item.title, color = textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BluebirdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { menu = false; onClick() })
            BluebirdMenuItem(text = { Text(stringResource(R.string.clear)) }, onClick = { menu = false; onRemove() })
        }
    }
}

@Composable
internal fun Windows11RecommendedItem(
    item: RecentDisplay,
    isDark: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    /** The new Start layouts use fixed-height rows: tighter lines and a stronger time label. */
    compact: Boolean = false
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    var menu by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val subtitle = android.text.format.DateUtils.getRelativeTimeSpanString(
        item.timestamp, now, android.text.format.DateUtils.MINUTE_IN_MILLIS,
        android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE
    ).toString()

    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DS.tileCorner))
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onClick() }, onLongPress = { menu = true })
                }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (item.iconRes != null) {
                PngIcon(res = item.iconRes, contentDescription = item.title, modifier = Modifier.size(32.dp))
            } else {
                AsyncImage(
                    model = item.iconDrawable,
                    contentDescription = item.title,
                    modifier = Modifier.size(32.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Column(Modifier.weight(1f)) {
                val line = if (compact) 16.sp else androidx.compose.ui.unit.TextUnit.Unspecified
                Text(item.title, color = textPrimary, fontSize = 12.5.sp, lineHeight = line, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = textPrimary.copy(alpha = if (compact) 0.78f else 0.58f), fontSize = if (compact) 12.sp else 11.sp, lineHeight = line, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        BluebirdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { menu = false; onClick() })
            BluebirdMenuItem(text = { Text(stringResource(R.string.clear)) }, onClick = { menu = false; onRemove() })
        }
    }
}

@Composable
internal fun Windows11StartFooter(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    isDark: Boolean,
    textPrimary: Color,
    controlShape: RoundedCornerShape
) {
    val topBorder = shellZoneDivider(isDark)
    val footerFill = shellFooterFill(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // One continuous footer plane, with a straight full-width divider
            // instead of a rounded inner-card boundary. This matches the way
            // the Windows 11 Start footer reads as structural chrome.
            .background(footerFill)
            .drawBehind {
                drawRect(
                    color = topBorder,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, 1.dp.toPx())
                )
            }
            .padding(horizontal = 20.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.openWindow(LauncherScreen.SETTINGS) }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (uiState.userProfile.profilePicturePath.isNotEmpty()) {
                        AsyncImage(
                            model = Uri.parse(uiState.userProfile.profilePicturePath),
                            contentDescription = stringResource(R.string.user_profile),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DS.accentStart),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                uiState.userProfile.userName.firstOrNull()?.uppercase() ?: "U",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Text(
                    uiState.userProfile.userName.ifBlank { stringResource(R.string.user) },
                    color = textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PowerMenuButton(
                isDark = isDark,
                textPrimary = textPrimary
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Tab Row
// ─────────────────────────────────────────────────────────
@Composable
private fun PremiumTabRow(
    activeTab: StartMenuTab,
    onTabChange: (StartMenuTab) -> Unit,
    isDark: Boolean
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val tabs = listOf(
        StartMenuTab.PINNED   to stringResource(R.string.pinned),
        StartMenuTab.ALL_APPS to stringResource(R.string.all_apps_2),
        StartMenuTab.RECENT   to stringResource(R.string.recent)
    )
    val density = LocalDensity.current
    // Was a fixed 40dp/16dp indicator width regardless of label — under
    // "All Apps" (longest label) that fixed width sat well short of center,
    // reading as if it belonged to "Recent" next to it. Each Text now
    // reports its own real x-position + width via onGloballyPositioned, so
    // the indicator is placed under the label it actually belongs to.
    val tabBounds = remember { mutableStateMapOf<StartMenuTab, Pair<Float, Float>>() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            tabs.forEach { (tab, label) ->
                val isActive = activeTab == tab
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isActive) DS.accentStart else textPrimary.copy(alpha = 0.55f),
                    letterSpacing = 0.3.sp,
                    modifier = Modifier
                        .clickable { onTabChange(tab) }
                        .onGloballyPositioned { coords ->
                            tabBounds[tab] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .padding(vertical = 4.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        val bounds = tabBounds[activeTab]
        if (bounds != null) {
            val targetX = with(density) { bounds.first.toDp() }
            val targetW = with(density) { bounds.second.toDp() }
            val animX by animateDpAsState(targetValue = targetX, label = "tabIndicatorX")
            val animW by animateDpAsState(targetValue = targetW, label = "tabIndicatorW")
            Box(
                modifier = Modifier
                    .offset(x = animX)
                    .width(animW)
                    .height(2.dp)
                    .background(DS.accentStart, RoundedCornerShape(1.dp))
            )
        } else {
            Spacer(Modifier.height(2.dp))
        }
    }
    HorizontalDivider(
        color = if (isDark) DS.borderDark else DS.borderLight,
        thickness = 0.5.dp
    )
}

@Composable
private fun SectionHeader(
    title: String,
    isDark: Boolean,
    rightContent: (@Composable () -> Unit)? = null
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Spacer(Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textPrimary.copy(alpha = 0.5f),
            letterSpacing = 0.5.sp
        )
        rightContent?.invoke()
    }
}

@Composable
private fun EmptyStateView(message: String, isDark: Boolean) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                FluentIcon.Apps, null,
                tint = textPrimary.copy(alpha = 0.12f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(message, color = textPrimary.copy(alpha = 0.28f), fontSize = 13.sp, letterSpacing = 0.3.sp)
        }
    }
}

// ─────────────────────────────────────────────────────────
// PINNED VIEW
// ─────────────────────────────────────────────────────────
@Composable
private fun PinnedView(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    isDark: Boolean,
    isExpanded: Boolean,
    editMode: Boolean,
    onEditModeToggle: () -> Unit,
    context: Context,
    layoutPrefs: LayoutPreferences
) {
    // Only the "Pinned" tab now exists on this screen — no System tray, no
    // Recommended (recent files) tray. A system app reaches this list the
    // same way a regular app does: "Add to Start" from All Apps.
    var pinnedBuiltInNames by remember { mutableStateOf(getPinnedBuiltInAppNames(context)) }
    val pinnedBuiltInApps = remember(pinnedBuiltInNames) {
        builtInApps.filter { it.first in pinnedBuiltInNames }
    }
    // Real (device-installed, non-"bpk:") apps pinned via "Add to Start"
    // in All Apps / search — tracked separately from bpk apps since they
    // don't have a pinnedBpkStartIds entry.
    var pinnedInstalledStartPackages by remember { mutableStateOf(getPinnedInstalledStartPackages(context)) }
    val pinnedInstalledApps = remember(pinnedInstalledStartPackages, uiState.installedApps) {
        uiState.installedApps.filter { it.packageName in pinnedInstalledStartPackages }
    }
    val pinnedApps = (
        uiState.installedBpkApps
            .filter { it.id in uiState.pinnedBpkStartIds }
            .map { viewModel.bpkAppInfo(it) }
        + pinnedInstalledApps
    ).distinctBy { it.packageName }

    fun addToDesktop(label: String, screen: LauncherScreen) {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "Desktop").apply { mkdirs() }
        var file = File(dir, "$label.desktop")
        var n = 2
        while (file.exists()) { file = File(dir, "$label ($n).desktop"); n++ }
        val ok = runCatching { file.writeText("type=app\nlabel=$label\nbluebirdScreen=${screen.name}\n") }.isSuccess
        if (!ok) io.github.norbertweb.bluebird.i18n.Toast.makeText(
            context, "Could not add to desktop. Check Bluebird's file access.", io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT
        ).show()
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            SectionHeader(
                title = stringResource(R.string.pinned),
                isDark = isDark,
                rightContent = {
                    CompactActionChip(
                        label = if (editMode) "Done" else "Edit",
                        icon  = if (editMode) FluentIcon.Checkmark else FluentIcon.Edit,
                        isDark = isDark,
                        onClick = onEditModeToggle
                    )
                }
            )
            Spacer(Modifier.height(10.dp))
        }

        item {
            val pinnedDesktopVersion = StartPinnedItems.version
            val pinnedDesktopItemCount = remember(pinnedDesktopVersion) { StartPinnedItems.existing(context).size }
            if (pinnedApps.isEmpty() && pinnedBuiltInApps.isEmpty() && pinnedDesktopItemCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(RoundedCornerShape(DS.sectionCorner))
                        .border(1.dp, if (isDark) DS.borderDark else DS.borderLight, RoundedCornerShape(DS.sectionCorner)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.no_pinned_apps_long_press_any_app_and),
                        color = (if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight).copy(alpha = 0.25f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                if (pinnedApps.isNotEmpty()) {
                    AppGridLayout(
                        apps = pinnedApps,
                        isDark = isDark,
                        editMode = editMode,
                        layoutPrefs = layoutPrefs,
                        onAppClick = { app ->
                            incrementAppOpenCount(context, app.packageName)
                            viewModel.openApp(context, app)
                        },
                        onAppUnpin   = { app ->
                            if (app.packageName in pinnedInstalledStartPackages) {
                                unpinInstalledAppFromStart(context, app.packageName)
                                pinnedInstalledStartPackages = getPinnedInstalledStartPackages(context)
                            } else {
                                viewModel.unpinAppFromTaskbar(app)
                            }
                        },
                        onAppPin     = { app -> viewModel.pinAppToTaskbar(app) },
                        isBuiltIn    = false,
                        category     = AppCategory.PINNED
                    )
                }
                if (pinnedBuiltInApps.isNotEmpty()) {
                    if (pinnedApps.isNotEmpty()) Spacer(Modifier.height(6.dp))
                    BuiltInAppGridLayout(
                        apps       = pinnedBuiltInApps,
                        isDark     = isDark,
                        editMode   = editMode,
                        layoutPrefs = layoutPrefs,
                        onAppClick = { screen -> viewModel.openWindow(screen) },
                        onAddToDesktop = { label, screen -> addToDesktop(label, screen) },
                        isPinnedToStart = { name -> name in pinnedBuiltInNames },
                        onTogglePinToStart = { name ->
                            if (name in pinnedBuiltInNames) unpinBuiltInApp(context, name) else pinBuiltInApp(context, name)
                            pinnedBuiltInNames = getPinnedBuiltInAppNames(context)
                        },
                        category   = AppCategory.SYSTEM
                    )
                }
                // Desktop shortcuts, folders and files pinned from the desktop context menu.
                if (pinnedDesktopItemCount > 0) {
                    if (pinnedApps.isNotEmpty() || pinnedBuiltInApps.isNotEmpty()) Spacer(Modifier.height(6.dp))
                    PinnedDesktopItemsGrid(isDark = isDark, editMode = editMode, viewModel = viewModel)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}


// ─────────────────────────────────────────────────────────
// ALL APPS VIEW
// ─────────────────────────────────────────────────────────
@Composable
private fun AllAppsView(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    isDark: Boolean,
    isExpanded: Boolean,
    context: Context,
    layoutPrefs: LayoutPreferences
) {
    val sortedApps = remember(uiState.installedApps) {
        uiState.installedApps.sortedBy { it.name.lowercase() }
    }
    val grouped = remember(sortedApps) {
        sortedApps.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' }
    }
    val listState   = rememberLazyListState()
    val scope       = rememberCoroutineScope()
    val jumpLetters = remember(grouped) { grouped.keys.sorted() }
    var expandedGroups by remember(grouped) { mutableStateOf(grouped.keys.toSet()) }
    var pinnedBuiltInNames by remember { mutableStateOf(getPinnedBuiltInAppNames(context)) }
    fun addBuiltInToDesktop(label: String, screen: LauncherScreen) {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), "Desktop").apply { mkdirs() }
        var file = File(dir, "$label.desktop")
        var n = 2
        while (file.exists()) { file = File(dir, "$label ($n).desktop"); n++ }
        val ok = runCatching { file.writeText("type=app\nlabel=$label\nbluebirdScreen=${screen.name}\n") }.isSuccess
        if (!ok) io.github.norbertweb.bluebird.i18n.Toast.makeText(
            context, "Could not add to desktop. Check Bluebird's file access.", io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT
        ).show()
    }

    Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (layoutPrefs.enableCollapsibleGroups) {
                item(key = "sys_header") {
                    CollapsibleGroupHeader(
                        letter = "⚙",
                        label = stringResource(R.string.system),
                        appCount = builtInApps.size,
                        isDark = isDark,
                        isExpanded = '⚙' in expandedGroups,
                        onToggle = {
                            expandedGroups = if ('⚙' in expandedGroups) expandedGroups - '⚙' else expandedGroups + '⚙'
                        }
                    )
                }
            }
            if (!layoutPrefs.enableCollapsibleGroups || '⚙' in expandedGroups) {
                items(builtInApps, key = { "built_in_" + it.first }) { (name, icon, screen) ->
                    BuiltInAppListRow(
                        name = name,
                        icon = icon,
                        isDark = isDark,
                        onClick = { viewModel.openWindow(screen) },
                        onAddToDesktop = { addBuiltInToDesktop(name, screen) },
                        isPinnedToStart = name in pinnedBuiltInNames,
                        onTogglePinToStart = {
                            if (name in pinnedBuiltInNames) unpinBuiltInApp(context, name) else pinBuiltInApp(context, name)
                            pinnedBuiltInNames = getPinnedBuiltInAppNames(context)
                        }
                    )
                }
            }
            item { Spacer(Modifier.height(4.dp)) }

            grouped.forEach { (letter, apps) ->
                if (layoutPrefs.enableCollapsibleGroups) {
                    item(key = "header_$letter") {
                        CollapsibleGroupHeader(
                            letter = letter.toString(),
                            label = null,
                            appCount = apps.size,
                            isDark = isDark,
                            isExpanded = letter in expandedGroups,
                            onToggle = {
                                expandedGroups = if (letter in expandedGroups) expandedGroups - letter else expandedGroups + letter
                            }
                        )
                    }
                }
                if (!layoutPrefs.enableCollapsibleGroups || letter in expandedGroups) {
                    items(apps.distinctBy { it.packageName }, key = { app -> "app_" + app.packageName }) { app ->
                        AllAppsRow(
                            app = app,
                            isDark = isDark,
                            onClick = {
                                incrementAppOpenCount(context, app.packageName)
                                viewModel.openApp(context, app)
                            },
                            onPinToStart = {
                                if (app.packageName.startsWith("bpk:")) {
                                    viewModel.pinBpkToStart(app.packageName.removePrefix("bpk:"))
                                } else {
                                    pinInstalledAppToStart(context, app.packageName)
                                }
                            },
                            onPinToTaskbar = { viewModel.pinAppToTaskbar(app) },
                            category = AppCategory.ALL
                        )
                    }
                }
                item { Spacer(Modifier.height(4.dp)) }
            }
        }

        // Alphabetical Jump Sidebar
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                jumpLetters.forEach { letter ->
                    Text(
                        letter.toString(),
                        fontSize = 9.sp,
                        color = DS.accentStart,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                scope.launch {
                                    var itemsIndexBefore = 0
                                    if (layoutPrefs.enableCollapsibleGroups) {
                                        itemsIndexBefore += 1
                                    }
                                    if (!layoutPrefs.enableCollapsibleGroups || '⚙' in expandedGroups) {
                                        itemsIndexBefore += builtInApps.size
                                    }
                                    itemsIndexBefore += 1

                                    for (currentLetter in jumpLetters) {
                                        if (currentLetter == letter) break
                                        if (layoutPrefs.enableCollapsibleGroups) {
                                            itemsIndexBefore += 1
                                        }
                                        if (!layoutPrefs.enableCollapsibleGroups || currentLetter in expandedGroups) {
                                            itemsIndexBefore += grouped[currentLetter]?.size ?: 0
                                        }
                                        itemsIndexBefore += 1
                                    }
                                    listState.animateScrollToItem(itemsIndexBefore)
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// RECENT APPS VIEW
// ─────────────────────────────────────────────────────────
@Composable
private fun RecentAppsView(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    isDark: Boolean,
    context: Context,
    layoutPrefs: LayoutPreferences
) {
    // PackageManager and preference reads can be surprisingly expensive on some devices.
    // Do not perform them synchronously during Start Menu composition.
    val recentAndFrequent = produceState(
        initialValue = emptyList<AppInfo>() to emptyList<AppInfo>(),
        key1 = uiState.installedApps
    ) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val recent = uiState.installedApps.sortedByDescending { app ->
                try {
                    pm.getPackageInfo(app.packageName, 0).firstInstallTime
                } catch (_: Exception) {
                    0L
                }
            }.take(6)

            val openCounts = uiState.installedApps.associate { app ->
                app.packageName to getAppOpenCount(context, app.packageName)
            }
            val frequent = uiState.installedApps
                .mapNotNull { app ->
                    val count = openCounts[app.packageName] ?: 0
                    if (count > 0) app to count else null
                }
                .sortedByDescending { it.second }
                .take(6)
                .map { it.first }

            recent to frequent
        }
    }
    val recentApps = recentAndFrequent.value.first
    val frequentApps = recentAndFrequent.value.second

    if (recentApps.isEmpty() && frequentApps.isEmpty()) {
        EmptyStateView(stringResource(R.string.no_recent_activities_detected), isDark)
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize()) {
        if (frequentApps.isNotEmpty()) {
            item {
                SectionHeader(title = stringResource(R.string.most_used), isDark = isDark)
                Spacer(Modifier.height(10.dp))
            }
            item {
                AppGridLayout(
                    apps = frequentApps,
                    isDark = isDark,
                    editMode = false,
                    layoutPrefs = layoutPrefs,
                    onAppClick = { app ->
                        incrementAppOpenCount(context, app.packageName)
                        viewModel.openApp(context, app)
                    },
                    onAppUnpin = {},
                    onAppPin   = { app -> viewModel.pinAppToTaskbar(app) },
                    isBuiltIn  = false,
                    category   = AppCategory.FREQUENT
                )
                Spacer(Modifier.height(18.dp))
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.recently_installed), isDark = isDark)
            Spacer(Modifier.height(10.dp))
        }
        item {
            AppGridLayout(
                apps = recentApps,
                isDark = isDark,
                editMode = false,
                layoutPrefs = layoutPrefs,
                onAppClick = { app ->
                    incrementAppOpenCount(context, app.packageName)
                    viewModel.openApp(context, app)
                },
                onAppUnpin = {},
                onAppPin   = { app -> viewModel.pinAppToTaskbar(app) },
                isBuiltIn  = false,
                category   = AppCategory.RECENT
            )
        }
    }
}

private val SEARCH_SETTING_KEYWORDS = listOf(
    "wifi", "bluetooth", "brightness", "sound", "display", "theme",
    "language", "notification", "battery", "storage", "account",
    "password", "lock", "airplane"
)

// ─────────────────────────────────────────────────────────
// SEARCH RESULTS VIEW
// ─────────────────────────────────────────────────────────
@Composable
internal fun SearchResultsView(
    query: String,
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    isDark: Boolean,
    onClearSearch: () -> Unit,
    context: Context,
    layoutPrefs: LayoutPreferences
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    val normalizedQuery = remember(query) { query.trim().lowercase() }
    val appResults = remember(uiState.installedApps, normalizedQuery) {
        if (normalizedQuery.isEmpty()) emptyList()
        else uiState.installedApps.filter {
            it.name.contains(normalizedQuery, ignoreCase = true) ||
                    it.packageName.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val systemResults = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) emptyList()
        else builtInApps.filter { it.first.contains(normalizedQuery, ignoreCase = true) }
    }
    val settingResults = remember(normalizedQuery) {
        if (normalizedQuery.isEmpty()) emptyList()
        else SEARCH_SETTING_KEYWORDS.filter { it.contains(normalizedQuery, ignoreCase = true) }
    }

    val totalCount = appResults.size + systemResults.size + settingResults.size

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (totalCount > 0) "Results for \"$query\" ($totalCount)" else "No results for \"$query\"",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = textPrimary.copy(alpha = 0.5f),
                letterSpacing = 0.3.sp
            )
            TextButton(onClick = onClearSearch) {
                Text(stringResource(R.string.clear), color = DS.accentStart, fontSize = 11.sp)
            }
        }

        if (totalCount == 0) {
            EmptyStateView(stringResource(R.string.try_a_different_search_term), isDark)
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (appResults.isNotEmpty()) {
                item {
                    SearchCategoryChip(label = stringResource(R.string.apps), isDark = isDark)
                    Spacer(Modifier.height(4.dp))
                }
                items(appResults.distinctBy { it.packageName }, key = { "search_app_" + it.packageName }) { app ->
                    AllAppsRow(
                        app = app,
                        isDark = isDark,
                        onClick = {
                            incrementAppOpenCount(context, app.packageName)
                            viewModel.openApp(context, app)
                        },
                        onPinToStart = {
                            if (app.packageName.startsWith("bpk:")) {
                                viewModel.pinBpkToStart(app.packageName.removePrefix("bpk:"))
                            } else {
                                pinInstalledAppToStart(context, app.packageName)
                            }
                        },
                        onPinToTaskbar = { viewModel.pinAppToTaskbar(app) },
                        category = AppCategory.ALL
                    )
                }
                item { Spacer(Modifier.height(8.dp)) }
            }

            if (systemResults.isNotEmpty()) {
                item {
                    SearchCategoryChip(label = stringResource(R.string.system_actions), isDark = isDark)
                    Spacer(Modifier.height(4.dp))
                }
                items(systemResults, key = { "search_sys_" + it.first }) { (name, icon, screen) ->
                    BuiltInAppListRow(name = name, icon = icon, isDark = isDark, onClick = { viewModel.openWindow(screen) })
                }
                item { Spacer(Modifier.height(8.dp)) }
            }

            if (settingResults.isNotEmpty()) {
                item {
                    SearchCategoryChip(label = stringResource(R.string.settings_links), isDark = isDark)
                    Spacer(Modifier.height(4.dp))
                }
                items(settingResults, key = { "search_sett_" + it }) { kw ->
                    SettingsKeywordRow(keyword = kw, isDark = isDark, onClick = {
                        val actionIntent = when (kw) {
                            "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
                            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                            "airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
                            else -> Intent(Settings.ACTION_SETTINGS)
                        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        try { context.startActivity(actionIntent) } catch (e: Exception) {}
                    })
                }
            }
        }
    }
}

@Composable
private fun SearchCategoryChip(label: String, isDark: Boolean) {
    Text(
        label,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = DS.accentStart,
        modifier = Modifier
            .background(DS.accentStart.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun SettingsKeywordRow(keyword: String, isDark: Boolean, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DS.sectionCorner))
            .background(if (pressed) (if (isDark) DS.pressedDark else DS.pressedLight) else Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(DS.tileCorner))
                .background(DS.accentStart),
            contentAlignment = Alignment.Center
        ) {
            Icon(FluentIcon.Settings, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(keyword.replaceFirstChar { it.uppercase() }, fontSize = 13.sp, color = textPrimary, fontWeight = FontWeight.Normal, maxLines = 1)
            Text(stringResource(R.string.system_settings_link), fontSize = 10.sp, color = textPrimary.copy(alpha = 0.35f), maxLines = 1)
        }
    }
}

// ─────────────────────────────────────────────────────────
// Collapsible Group Header
// ─────────────────────────────────────────────────────────
@Composable
private fun CollapsibleGroupHeader(
    letter: String,
    label: String?,
    appCount: Int,
    isDark: Boolean,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp, start = 4.dp, end = 4.dp)
            .clickable { onToggle() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            if (isExpanded) FluentIcon.ChevronUp else FluentIcon.ChevronDown,
            null,
            tint = DS.accentStart,
            modifier = Modifier.size(14.dp)
        )
        Text(
            label ?: letter,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
        Text(
            "($appCount)",
            fontSize = 10.sp,
            color = textPrimary.copy(alpha = 0.4f)
        )
    }
}

// ─────────────────────────────────────────────────────────
// App Grid Layout
// ─────────────────────────────────────────────────────────
@Composable
private fun AppGridLayout(
    apps: List<AppInfo>,
    isDark: Boolean,
    editMode: Boolean,
    layoutPrefs: LayoutPreferences,
    onAppClick: (AppInfo) -> Unit,
    onAppUnpin: (AppInfo) -> Unit,
    onAppPin: (AppInfo) -> Unit,
    isBuiltIn: Boolean,
    category: AppCategory
) {
    if (apps.isEmpty()) return
    when (layoutPrefs.mode) {
        LayoutMode.COMPACT_GRID, LayoutMode.LARGE_GRID, LayoutMode.MOBILE_HOME -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(layoutPrefs.columns),
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(apps, key = { "grid_" + category.name + "_" + it.packageName }) { app ->
                    AnimatedPinnedIcon(
                        app = app,
                        isDark = isDark,
                        editMode = editMode,
                        onClick = { onAppClick(app) },
                        onUnpin = { onAppUnpin(app) },
                        onPinToTaskbar = { onAppPin(app) },
                        isPinnedToTaskbar = (category == AppCategory.PINNED),
                        iconSize = layoutPrefs.iconSize,
                        showLabel = layoutPrefs.showLabels,
                        category = category
                    )
                }
            }
        }
        LayoutMode.LIST_VIEW -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.forEach { app ->
                    AllAppsRow(
                        app = app,
                        isDark = isDark,
                        onClick = { onAppClick(app) },
                        onPinToStart = { onAppPin(app) },
                        onPinToTaskbar = { onAppPin(app) },
                        category = category
                    )
                }
            }
        }
        LayoutMode.HORIZONTAL_SCROLL -> {
            LazyRow(
                modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
            ) {
                items(apps, key = { "horiz_" + category.name + "_" + it.packageName }) { app ->
                    HorizontalAppCard(app = app, isDark = isDark, onClick = { onAppClick(app) }, onPin = { onAppPin(app) })
                }
            }
        }
        LayoutMode.FAVORITES_BAR -> {
            LazyRow(
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp, max = 70.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
            ) {
                items(apps, key = { "fav_" + category.name + "_" + it.packageName }) { app ->
                    CompactAppIcon(app = app, isDark = isDark, onClick = { onAppClick(app) })
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Built-in App Grid Layout
// ─────────────────────────────────────────────────────────
@Composable
private fun BuiltInAppGridLayout(
    apps: List<Triple<String, androidx.compose.ui.graphics.vector.ImageVector, LauncherScreen>>,
    isDark: Boolean,
    editMode: Boolean,
    layoutPrefs: LayoutPreferences,
    onAppClick: (LauncherScreen) -> Unit,
    onAddToDesktop: (String, LauncherScreen) -> Unit = { _, _ -> },
    isPinnedToStart: (String) -> Boolean = { false },
    onTogglePinToStart: (String) -> Unit = {},
    category: AppCategory = AppCategory.SYSTEM
) {
    if (apps.isEmpty()) return
    when (layoutPrefs.mode) {
        LayoutMode.COMPACT_GRID, LayoutMode.LARGE_GRID -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(layoutPrefs.columns),
                modifier = Modifier.fillMaxWidth().heightIn(max = 130.dp),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(apps, key = { "builtin_grid_" + it.first }) { (name, icon, screen) ->
                    AnimatedBuiltInIcon(
                        name = name,
                        icon = icon,
                        isDark = isDark,
                        editMode = editMode,
                        onClick = { onAppClick(screen) },
                        onAddToDesktop = { onAddToDesktop(name, screen) },
                        isPinnedToStart = isPinnedToStart(name),
                        onTogglePinToStart = { onTogglePinToStart(name) },
                        iconSize = layoutPrefs.iconSize,
                        showLabel = layoutPrefs.showLabels
                    )
                }
            }
        }
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                apps.forEach { (name, icon, screen) ->
                    BuiltInAppListRow(
                        name = name,
                        icon = icon,
                        isDark = isDark,
                        onClick = { onAppClick(screen) },
                        onAddToDesktop = { onAddToDesktop(name, screen) },
                        isPinnedToStart = isPinnedToStart(name),
                        onTogglePinToStart = { onTogglePinToStart(name) }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Premium Search Bar
// ─────────────────────────────────────────────────────────
@Composable
fun PremiumSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    // Was a flat, fully opaque DS.surfaceDark/Light — a solid color glued on
    // top of the panel's translucent Acrylic, which is why it looked like a
    // different surface instead of a recessed control on the *same* one.
    // controlFill() is a translucent scrim over whatever's already blurred
    // behind it (the panel's hazeMaterial), so the search box reads as the
    // same material, just sunk a level — the Windows 11 search-box look.
    val borderColor = if (isDark) DS.borderDark else DS.borderLight
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(DS.sectionCorner))
            .background(if (isFocused) DS.controlFillFocused(isDark) else DS.controlFill(isDark))
            .border(
                width = 1.dp,
                color = if (isFocused) DS.accentStart else borderColor.copy(alpha = 0.6f),
                shape = RoundedCornerShape(DS.sectionCorner)
            )
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                FluentIcon.Search, null,
                tint = if (isFocused) DS.accentStart else textColor.copy(alpha = 0.35f),
                modifier = Modifier.size(15.dp)
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f).onFocusEvent { isFocused = it.isFocused },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = textColor, fontSize = 13.sp),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_apps_files_settings), color = textColor.copy(alpha = 0.3f), fontSize = 13.sp)
                    }
                    inner()
                }
            )
            if (query.isNotEmpty()) {
                Icon(
                    FluentIcon.Dismiss, stringResource(R.string.clear),
                    tint = textColor.copy(alpha = 0.4f),
                    modifier = Modifier.size(14.dp).clickable { onQueryChange("") }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// Animated Pinned Icon
// ─────────────────────────────────────────────────────────
@Composable
fun AnimatedPinnedIcon(
    app: AppInfo,
    isDark: Boolean,
    editMode: Boolean,
    onClick: () -> Unit,
    onUnpin: () -> Unit,
    onPinToTaskbar: () -> Unit,
    isPinnedToTaskbar: Boolean,
    iconSize: Int = 38,
    showLabel: Boolean = true,
    category: AppCategory = AppCategory.PINNED
) {
    var pressed by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    Box(contentAlignment = Alignment.TopEnd) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(72.dp)
                .clip(RoundedCornerShape(DS.sectionCorner))
                .background(if (pressed) (if (isDark) DS.pressedDark else DS.pressedLight) else Color.Transparent)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap = { onClick() },
                        onLongPress = { showMenu = true }
                    )
                }
                .padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Box(modifier = Modifier.size(iconSize.dp), contentAlignment = Alignment.Center) {
                val cachedBmp = rememberAppIconBitmap(app)
                if (cachedBmp != null) {
                    Image(bitmap = cachedBmp, contentDescription = app.name, modifier = Modifier.size((iconSize - 4).dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size((iconSize - 4).dp)
                            .clip(RoundedCornerShape(DS.sectionCorner))
                            .background(if (isDark) DS.surfaceDark else DS.surfaceLight)
                            .border(1.dp, if (isDark) DS.borderDark else DS.borderLight, RoundedCornerShape(DS.sectionCorner)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(FluentIcon.Apps, null, tint = DS.accentStart, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (showLabel) {
                Spacer(Modifier.height(4.dp))
                Text(
                    app.name, fontSize = 10.sp, color = textColor.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (editMode && category == AppCategory.PINNED) {
            Box(
                modifier = Modifier
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(15.dp)
                    .background(DS.badgeRed, CircleShape)
                    .clickable { onUnpin() },
                contentAlignment = Alignment.Center
            ) {
                Icon(FluentIcon.Subtract, null, tint = Color.White, modifier = Modifier.size(10.dp))
            }
        }

        BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.open_application)) },
                onClick = { showMenu = false; onClick() }
            )
            BluebirdMenuItem(
                text = { Text(if (isPinnedToTaskbar) stringResource(R.string.unpin_from_start) else stringResource(R.string.pin_to_start)) },
                onClick = { showMenu = false; if (isPinnedToTaskbar) onUnpin() else onPinToTaskbar() }
            )
        
            AppSystemMenuItems(app.packageName, onDismiss = { showMenu = false })
        }
    }
}

// ─────────────────────────────────────────────────────────
// Animated Built-in App Icon
// ─────────────────────────────────────────────────────────
@Composable
fun AnimatedBuiltInIcon(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    editMode: Boolean,
    onClick: () -> Unit,
    onAddToDesktop: () -> Unit = {},
    isPinnedToStart: Boolean = false,
    onTogglePinToStart: () -> Unit = {},
    iconSize: Int = 38,
    showLabel: Boolean = true
) {
    var pressed by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(DS.sectionCorner))
            .background(if (pressed) (if (isDark) DS.pressedDark else DS.pressedLight) else Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    onTap = { onClick() },
                    onLongPress = { showMenu = true }
                )
            }
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        // Built-in apps use the shared colored PNG set (ic_app_*); anything without
        // a PNG falls back to the accent tile + white Fluent glyph.
        val pngRes = builtInPngIconRes(name)
        if (pngRes != null) {
            PngIcon(res = pngRes, contentDescription = name, modifier = Modifier.size(iconSize.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize.dp)
                    .clip(RoundedCornerShape(DS.sectionCorner))
                    .background(DS.accentStart),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = name, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                name, fontSize = 10.sp, color = (if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight).copy(alpha = 0.9f),
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth()
            )
        }
        BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { showMenu = false; onClick() })
            BluebirdMenuItem(text = { Text(stringResource(R.string.add_to_desktop)) }, onClick = { showMenu = false; onAddToDesktop() })
            BluebirdMenuItem(
                text = { Text(if (isPinnedToStart) stringResource(R.string.remove_from_start) else stringResource(R.string.add_to_start)) },
                onClick = { showMenu = false; onTogglePinToStart() }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
// Horizontal App Card
// ─────────────────────────────────────────────────────────
@Composable
private fun HorizontalAppCard(app: AppInfo, isDark: Boolean, onClick: () -> Unit, onPin: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val cardBg = if (isDark) DS.surfaceDark else DS.surfaceLight
    Box {
        Row(
            modifier = Modifier
                .width(120.dp)
                .clip(RoundedCornerShape(DS.sectionCorner))
                .background(cardBg)
                .border(0.5.dp, if (isDark) DS.borderDark else DS.borderLight, RoundedCornerShape(DS.sectionCorner))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap = { onClick() },
                        onLongPress = { showMenu = true }
                    )
                }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    val cachedBmp = rememberAppIconBitmap(app)
                if (cachedBmp != null) {
                    Image(bitmap = cachedBmp, contentDescription = app.name, modifier = Modifier.size(28.dp))
                } else {
                    Icon(FluentIcon.Apps, null, tint = DS.accentStart, modifier = Modifier.size(18.dp))
                }
                }
                Spacer(Modifier.height(4.dp))
                Text(localizedAppName(app.name), fontSize = 9.sp, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            }
        }
        BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.pin_to_start_layer)) }, onClick = { showMenu = false; onPin() })
        
            AppSystemMenuItems(app.packageName, onDismiss = { showMenu = false })
        }
    }
}

@Composable
private fun CompactAppIcon(app: AppInfo, isDark: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(DS.chipCorner))
            .background(if (isDark) DS.surfaceDark else DS.surfaceLight)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val cachedBmp = rememberAppIconBitmap(app)
                if (cachedBmp != null) {
                    Image(bitmap = cachedBmp, contentDescription = app.name, modifier = Modifier.size(24.dp))
                } else {
                    Icon(FluentIcon.Apps, null, tint = DS.accentStart, modifier = Modifier.size(16.dp))
                }
    }
}

// ─────────────────────────────────────────────────────────
// All Apps Row
// ─────────────────────────────────────────────────────────
@Composable
private fun AllAppsRow(
    app: AppInfo,
    isDark: Boolean,
    onClick: () -> Unit,
    onPinToStart: () -> Unit,
    onPinToTaskbar: () -> Unit,
    category: AppCategory = AppCategory.ALL
) {
    var pressed by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DS.sectionCorner))
                .background(if (pressed) (if (isDark) DS.pressedDark else DS.pressedLight) else Color.Transparent)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap = { onClick() },
                        onLongPress = { showMenu = true }
                    )
                }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                val cachedBmp = rememberAppIconBitmap(app)
                if (cachedBmp != null) {
                    Image(bitmap = cachedBmp, contentDescription = app.name, modifier = Modifier.size(28.dp))
                } else {
                    Icon(FluentIcon.Apps, null, tint = DS.accentStart, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(localizedAppName(app.name), fontSize = 13.sp, color = textPrimary, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // Was app.packageName (e.g. "com.android.chrome") — not
                // something an end user needs to see in a launcher list row.
                Text(stringResource(R.string.app), fontSize = 10.sp, color = textPrimary.copy(alpha = 0.35f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.pin_to_start_menu)) }, onClick = { showMenu = false; onPinToStart() })
            BluebirdMenuItem(text = { Text(stringResource(R.string.pin_to_taskbar)) }, onClick = { showMenu = false; onPinToTaskbar() })
        
            AppSystemMenuItems(app.packageName, onDismiss = { showMenu = false })
        }
    }
}

@Composable
private fun BuiltInAppListRow(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isDark: Boolean,
    onClick: () -> Unit,
    onAddToDesktop: (() -> Unit)? = null,
    isPinnedToStart: Boolean = false,
    onTogglePinToStart: (() -> Unit)? = null
) {
    var pressed by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val hasMenu = onAddToDesktop != null || onTogglePinToStart != null
    val pngRes = builtInPngIconRes(name)
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(DS.sectionCorner))
                .background(if (pressed) (if (isDark) DS.pressedDark else DS.pressedLight) else Color.Transparent)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap = { onClick() },
                        onLongPress = { if (hasMenu) showMenu = true }
                    )
                }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pngRes != null) {
                PngIcon(res = pngRes, contentDescription = null, modifier = Modifier.size(30.dp))
            } else {
                Box(
                    modifier = Modifier.size(30.dp).clip(RoundedCornerShape(DS.tileCorner)).background(DS.accentStart),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(localizedAppName(name), fontSize = 13.sp, color = textPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.system_app), fontSize = 10.sp, color = textPrimary.copy(alpha = 0.4f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (hasMenu) {
            BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                BluebirdMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { showMenu = false; onClick() })
                onAddToDesktop?.let { addToDesktop ->
                    BluebirdMenuItem(text = { Text(stringResource(R.string.add_to_desktop)) }, onClick = { showMenu = false; addToDesktop() })
                }
                onTogglePinToStart?.let { togglePin ->
                    BluebirdMenuItem(
                        text = { Text(if (isPinnedToStart) stringResource(R.string.remove_from_start) else stringResource(R.string.add_to_start)) },
                        onClick = { showMenu = false; togglePin() }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────
// (Recommended / recent-files tray and the Wi-Fi/Bluetooth/etc. Quick
// Actions strip have been removed entirely — Pinned is the only tray now,
// and the quick-action toggles were non-functional placeholders that
// didn't reflect real system state.)
// ─────────────────────────────────────────────────────────

// ─────────────────────────────────────────────────────────
// Compact Action Chip
// ─────────────────────────────────────────────────────────
@Composable
private fun CompactActionChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, isDark: Boolean, onClick: () -> Unit) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(DS.chipCorner))
            .border(0.5.dp, if (isDark) DS.borderDark else DS.borderLight, RoundedCornerShape(DS.chipCorner))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = DS.accentStart.copy(alpha = 0.8f), modifier = Modifier.size(11.dp))
        Text(label, fontSize = 10.sp, color = textColor.copy(alpha = 0.85f), fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
    }
}

// ─────────────────────────────────────────────────────────
// BOTTOM USER BAR & POWER SELECTION
// ─────────────────────────────────────────────────────────
@Composable
private fun BottomUserBar(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    isDark: Boolean
) {
    val textPrimary = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val greeting    = stringResource(remember { timeGreetingRes() })

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // User tile
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(DS.sectionCorner))
                .clickable { viewModel.openWindow(LauncherScreen.SETTINGS) }
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(32.dp)) {
                if (uiState.userProfile.profilePicturePath.isNotEmpty()) {
                    AsyncImage(
                        model = Uri.parse(uiState.userProfile.profilePicturePath),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(DS.accentStart, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            uiState.userProfile.userName.firstOrNull()?.uppercase() ?: "U",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                // Online indicator
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .align(Alignment.BottomEnd)
                        .background(DS.successGreen, CircleShape)
                        .border(1.5.dp, if (isDark) DS.surfaceDark else DS.surfaceLight, CircleShape)
                )
            }
            Column {
                Text(
                    "$greeting, ${uiState.userProfile.userName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(R.string.account_settings),
                    fontSize = 9.sp,
                    color = DS.accentStart,
                    maxLines = 1,
                    letterSpacing = 0.2.sp
                )
            }
        }

        // Power button — extracted to PowerMenu.kt (PowerMenuButton) so it can
        // be reused elsewhere without duplicating the sleep/restart/shutdown logic.
        PowerMenuButton(isDark = isDark, textPrimary = textPrimary)
    }
}

// ─────────────────────────────────────────────────────────
// Legacy Compatibility Functions
// ─────────────────────────────────────────────────────────
@Composable
fun StartMenuAppIcon(
    app: AppInfo,
    isDark: Boolean,
    onClick: () -> Unit,
    onAddToDesktop: () -> Unit = {},
    onPinToTaskbar: () -> Unit = {},
    isPinnedToTaskbar: Boolean = false
) {
    AnimatedPinnedIcon(
        app = app, isDark = isDark, editMode = false, onClick = onClick,
        onUnpin = {}, onPinToTaskbar = onPinToTaskbar, isPinnedToTaskbar = isPinnedToTaskbar
    )
}

// Renamed from `BuiltInAppIcon` to avoid colliding with the new
// BuiltInAppIcon(appName, fallback, tint, modifier) in BuiltInAppIcons.kt.
// If other files in the project still call the old `BuiltInAppIcon(name, icon, isDark, onClick)`
// signature, update those call sites to this name.
@Composable
fun LegacyBuiltInAppIconCompat(name: String, icon: androidx.compose.ui.graphics.vector.ImageVector, isDark: Boolean, onClick: () -> Unit) {
    AnimatedBuiltInIcon(name = name, icon = icon, isDark = isDark, editMode = false, onClick = onClick)
}

// (formatFileSize / getFileIcon / getRecentFiles removed along with the
// Recommended tray — they had no other caller.)
