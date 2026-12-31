package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.ui.components.AppDirection
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Accessibility
import fluent.ui.system.icons.regular.Info
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.Bluetooth
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.Games
import fluent.ui.system.icons.regular.Globe
import fluent.ui.system.icons.regular.Home
import fluent.ui.system.icons.regular.PaintBrush
import fluent.ui.system.icons.regular.Person
import fluent.ui.system.icons.regular.Shield
import fluent.ui.system.icons.regular.ShieldCheckmark
import fluent.ui.system.icons.regular.WiFi1
import io.github.norbertweb.bluebird.AppLinks
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.BpkPackageManager
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.menuBlurActive
import io.github.norbertweb.bluebird.ui.components.micaOr
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ─────────────────────────────────────────────────────────────────────────────
// SETTINGS — Windows 11 layout
//
//   ≥ 1008 dp  expanded: 296 dp navigation rail + page
//   640–1007   expanded with a narrower (248 dp) rail
//   < 640      minimal: no rail. A top bar with back + hamburger; the hamburger opens the same rail as a
//              drawer. This is exactly how SwUI NavigationView (and the Settings app) collapses.
//
// Pages are a path: selected category + `sub` ("installed", "installed/<appId>", …). Back goes up one
// level; the breadcrumb in the page header shows the whole path (last item only on narrow screens).
// ─────────────────────────────────────────────────────────────────────────────

// Order, names and colours follow the Windows 11 Settings rail. ABOUT and WEB_APPS are not listed on
// their own (they live inside System / Apps) but the constants stay so existing deep links keep
// working (openWindow extras, DesktopPreferences.consumeSettingsStartCategory).
internal enum class SettingsCategory(val label: String, val icon: ImageVector, val tint: Color) {
    SYSTEM          ("System",              FluentIcons.Regular.Desktop,       Color(0xFF3FA9F5)),
    BLUETOOTH       ("Bluetooth & devices", FluentIcons.Regular.Bluetooth,     Color(0xFF2F80ED)),
    NETWORK         ("Network & internet",  FluentIcons.Regular.WiFi1,         Color(0xFF2AA7E8)),
    APPEARANCE      ("Personalization",     FluentIcons.Regular.PaintBrush,    Color(0xFFE8943A)),
    BPK_APPS        ("Apps",                FluentIcons.Regular.Apps,          Color(0xFF5B90D8)),
    WEB_APPS        ("Apps",                FluentIcons.Regular.Apps,          Color(0xFF5B90D8)),
    ACCOUNTS        ("Accounts",            FluentIcons.Regular.Person,        Color(0xFF2DB88C)),
    LANGUAGE        ("Time & language",     FluentIcons.Regular.Globe,         Color(0xFF3C9DE3)),
    GAMING          ("Gaming",              FluentIcons.Regular.Games,         Color(0xFFA7ADB5)),
    ACCESSIBILITY   ("Accessibility",       FluentIcons.Regular.Accessibility, Color(0xFF2C90F5)),
    PRIVACY_SECURITY("Privacy & security",  FluentIcons.Regular.Shield,        Color(0xFF9EA5AD)),
    FEEDBACK_UPDATES("About and feedback",    FluentIcons.Regular.Info,          Color(0xFF2E9FE6)),
    ABOUT           ("System",              FluentIcons.Regular.Desktop,       Color(0xFF3FA9F5))
}

/** Categories listed in the rail / Home cards. */
internal val listedCategories: List<SettingsCategory> =
    SettingsCategory.entries.filter { it != SettingsCategory.ABOUT && it != SettingsCategory.WEB_APPS }

/** One-line summary under each Home card. English source text: shown through ui(). */
internal fun SettingsCategory.summary(): String = when (this) {
    SettingsCategory.SYSTEM           -> "Default launcher, notifications, about"
    SettingsCategory.BLUETOOTH        -> "Bluetooth, printers, keyboard"
    SettingsCategory.NETWORK          -> "Wi-Fi, mobile network, VPN"
    SettingsCategory.APPEARANCE       -> "Background, colors, themes, taskbar"
    SettingsCategory.BPK_APPS,
    SettingsCategory.WEB_APPS         -> "Installed apps, web apps, freeform windows"
    SettingsCategory.ACCOUNTS         -> "Your name, picture and sign-in"
    SettingsCategory.LANGUAGE         -> "Display language and region"
    SettingsCategory.GAMING           -> "Game Mode and captures"
    SettingsCategory.ACCESSIBILITY    -> "Text size, visual effects"
    SettingsCategory.PRIVACY_SECURITY -> "Data and crash reports"
    SettingsCategory.FEEDBACK_UPDATES -> "Version, send feedback"
    SettingsCategory.ABOUT            -> "Device, version and support"
}

private fun normalize(cat: SettingsCategory?, sub: String?): Pair<SettingsCategory?, String?> = when {
    cat == SettingsCategory.ABOUT -> SettingsCategory.SYSTEM to (sub ?: "about")
    cat == SettingsCategory.WEB_APPS -> SettingsCategory.BPK_APPS to (sub ?: "webapps")
    else -> cat to sub
}

private fun resolveStart(name: String?): Pair<SettingsCategory?, String?>? {
    val cat = name?.let { n -> SettingsCategory.entries.find { it.name == n } } ?: return null
    return normalize(cat, null)
}

/** Fixed sub-page titles. Dynamic ones (an app's name) arrive through ScreenArgs.subTitles. */
internal fun staticSubTitle(cat: SettingsCategory, key: String): String? = when (cat) {
    SettingsCategory.SYSTEM -> when (key) {
        "launcher" -> "Default launcher"
        "notifications" -> "Notifications"
        "support" -> "Support Bluebird"
        "about" -> "About"
        else -> null
    }
    SettingsCategory.APPEARANCE -> persoTitle(key)
    SettingsCategory.BPK_APPS, SettingsCategory.WEB_APPS -> when (key) {
        "installed" -> "Installed apps"
        "webapps" -> "Web apps"
        "webdefaults" -> "Web app defaults"
        "freeform" -> "Freeform windows"
        "develop" -> "Build apps for Bluebird"
        else -> null
    }
    SettingsCategory.FEEDBACK_UPDATES -> when (key) {
        "feedback" -> "Send feedback"
        "update" -> "Bluebird Update"
        else -> null
    }
    else -> null
}

// Everything findable from "Find a setting": pages and sub-pages, not only the categories.
private class SearchEntry(val title: String, val blurb: String, val cat: SettingsCategory, val sub: String? = null)

private val searchIndex = listOf(
    SearchEntry("Mouse pointer", "Show a pointer on touch screens", SettingsCategory.BLUETOOTH),
    SearchEntry("Default launcher", "Set Bluebird as your home app", SettingsCategory.SYSTEM, "launcher"),
    SearchEntry("Notifications", "Notification pop-ups and sound", SettingsCategory.SYSTEM, "notifications"),
    SearchEntry("Support Bluebird", "Share, star, donate", SettingsCategory.SYSTEM, "support"),
    SearchEntry("About", "Device specifications, version", SettingsCategory.SYSTEM, "about"),
    SearchEntry("Background", "Wallpaper, gradient, picture", SettingsCategory.APPEARANCE, "background"),
    SearchEntry("Background effects", "Animations and live wallpapers", SettingsCategory.APPEARANCE, "effects"),
    SearchEntry("Colors", "Light or dark mode, transparency, accent", SettingsCategory.APPEARANCE, "colors"),
    SearchEntry("Themes", "Wallpaper and color combinations", SettingsCategory.APPEARANCE, "themes"),
    SearchEntry("Start", "Size of the Start menu and Search", SettingsCategory.APPEARANCE, "start"),
    SearchEntry("Taskbar", "Search, widgets, system tray, alignment, size", SettingsCategory.APPEARANCE, "taskbar"),
    SearchEntry("Installed apps", "Manage and uninstall BPK apps", SettingsCategory.BPK_APPS, "installed"),
    SearchEntry("Web apps", "Chrome web apps and sites", SettingsCategory.BPK_APPS, "webapps"),
    SearchEntry("Web app defaults", "Open mode, site layout, links", SettingsCategory.BPK_APPS, "webdefaults"),
    SearchEntry("Freeform windows", "Window size and behavior", SettingsCategory.BPK_APPS, "freeform"),
    SearchEntry("Build apps for Bluebird", "BPK developer guide", SettingsCategory.BPK_APPS, "develop"),
    SearchEntry("Send feedback", "Report a bug or share an idea", SettingsCategory.FEEDBACK_UPDATES, "feedback"),
    SearchEntry("Display size", "Make everything larger or smaller", SettingsCategory.ACCESSIBILITY),
    SearchEntry("Text size", "Make text bigger or smaller", SettingsCategory.ACCESSIBILITY),
    SearchEntry("Transparency effects", "Blur and translucent surfaces", SettingsCategory.ACCESSIBILITY),
    SearchEntry("Language", "Display language", SettingsCategory.LANGUAGE),
    SearchEntry("Crash reports", "Last crash report and privacy", SettingsCategory.PRIVACY_SECURITY),
    SearchEntry("Change profile picture", "Pick a photo", SettingsCategory.ACCOUNTS),
    SearchEntry("Change username", "Update your display name", SettingsCategory.ACCOUNTS)
)

// ─────────────────────────────────────────────────────────────────────────────
// ScreenArgs — what every page receives
// ─────────────────────────────────────────────────────────────────────────────

internal data class ScreenArgs(
    val isDark    : Boolean,
    /** Pure black / white "ink"; derive tints with .copy(alpha). New code should use [w] instead. */
    val textColor : Color,
    /** Card fill (translucent when blur is on). */
    val surfaceBg : Color,
    val accent    : Color,
    val uiState   : LauncherUiState?,
    val vm        : LauncherViewModel?,
    val ctx       : Context,
    val scale     : Float = uiState?.textScale ?: 1f,
    /** Path inside the category: "installed", "installed/<appId>" … null = the category's own page. */
    val sub       : String? = null,
    val onSub     : (String?) -> Unit = {},
    val w         : SwColors = swColors(isDark, false),
    /** Narrow content area: cards stack their controls, buttons are taller. */
    val compact   : Boolean = false,
    /** Jump to another category / sub-page (Home links, "Related settings"). */
    val goTo      : (SettingsCategory?, String?) -> Unit = { _, _ -> },
    /** Names for dynamic breadcrumb items, keyed by sub path. */
    val subTitles : Map<String, String> = emptyMap(),
    val setSubTitle: (String, String) -> Unit = { _, _ -> }
) {
    /** The path split into segments. */
    val subParts: List<String> get() = sub?.split('/')?.filter { it.isNotEmpty() } ?: emptyList()
}

/** Device name for the Home hero (user-set name when readable, else the model). */
private fun deviceDisplayName(ctx: Context): String {
    val named = runCatching {
        android.provider.Settings.Global.getString(ctx.contentResolver, "device_name")
    }.getOrNull()
    return named?.takeIf { it.isNotBlank() } ?: Build.MODEL
}

// ─────────────────────────────────────────────────────────────────────────────
// ROOT
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SettingsScreen(
    isDark: Boolean, // kept for source compatibility with existing call sites; ignored — see effectiveDark below
    viewModel: LauncherViewModel? = null,
    // Optional deep link (SettingsCategory enum name), passed through
    // openWindow(LauncherScreen.SETTINGS, extras = mapOf("category" to "...")). Null = Home.
    initialCategory: String? = null
) {
    val context = LocalContext.current
    val uiState = viewModel?.uiState?.collectAsState()?.value
    val effectiveDark = LocalIsDarkTheme.current
    val translucent = menuBlurActive()
    val w = remember(effectiveDark, translucent) { swColors(effectiveDark, translucent, bluebirdColors.AccentBlue) }
    val scale = uiState?.textScale ?: 1f

    val start = remember {
        resolveStart(initialCategory) ?: resolveStart(DesktopPreferences(context).consumeSettingsStartCategory())
    }
    var selected by remember { mutableStateOf(start?.first) }
    var sub by remember { mutableStateOf(start?.second) }
    var query by remember { mutableStateOf("") }
    var drawerOpen by remember { mutableStateOf(false) }
    val titles = remember { mutableStateMapOf<String, String>() }

    val goTo: (SettingsCategory?, String?) -> Unit = { c, s ->
        val (cc, ss) = normalize(c, s)
        selected = cc; sub = ss; query = ""; drawerOpen = false
    }
    val canGoUp = selected != null || query.isNotEmpty()
    val goUp: () -> Unit = {
        val s = sub
        when {
            query.isNotEmpty() -> query = ""
            s != null -> sub = s.substringBeforeLast('/', "").ifEmpty { null }
            else -> selected = null
        }
    }
    BackHandler(enabled = drawerOpen || canGoUp) { if (drawerOpen) drawerOpen = false else goUp() }

    val args = ScreenArgs(
        isDark = effectiveDark, textColor = w.ink, surfaceBg = w.card, accent = w.accent,
        uiState = uiState, vm = viewModel, ctx = context, scale = scale,
        sub = sub, onSub = { sub = it }, w = w,
        goTo = goTo, subTitles = titles, setSubTitle = { k, v -> if (titles[k] != v) titles[k] = v }
    )

    BoxWithConstraints(Modifier.fillMaxSize().background(micaOr(w.base))) {
        val minimal = maxWidth < SwBreak.Minimal
        val railWidth = if (maxWidth >= SwBreak.Expanded) 296.dp else 248.dp
        val drawerWidth = if (maxWidth * 0.86f < 320.dp) maxWidth * 0.86f else 320.dp
        if (!minimal) {
            Row(Modifier.fillMaxSize()) {
                SettingsRail(
                    Modifier.width(railWidth).fillMaxHeight(), args, selected, goTo,
                    query, { query = it }, canGoUp, goUp, touch = false
                )
                SettingsPage(
                    Modifier.weight(1f).fillMaxHeight(), args, minimal = false, selected = selected,
                    query = query, onQuery = { query = it }, canGoUp = canGoUp, onBack = goUp, onMenu = {}
                )
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                SettingsPage(
                    Modifier.fillMaxSize(), args, minimal = true, selected = selected,
                    query = query, onQuery = { query = it }, canGoUp = canGoUp, onBack = goUp,
                    onMenu = { drawerOpen = true }
                )
                AnimatedVisibility(visible = drawerOpen, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        Modifier.fillMaxSize().background(w.scrim)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { drawerOpen = false }
                    )
                }
                AnimatedVisibility(
                    visible = drawerOpen,
                    enter = slideInHorizontally(initialOffsetX = { AppDirection.sign * -it }),
                    exit = slideOutHorizontally(targetOffsetX = { AppDirection.sign * -it })
                ) {
                    Box(
                        Modifier
                            .width(drawerWidth).fillMaxHeight()
                            .background(w.flyout)
                            .border(1.dp, w.flyoutStroke)
                            .pointerInput(Unit) { detectTapGestures { } }
                    ) {
                        SettingsRail(
                            Modifier.fillMaxSize(), args.copy(compact = true), selected, goTo,
                            query, { query = it }, canGoUp = false, onBack = {}, touch = true,
                            onClose = { drawerOpen = false }, showSearch = false
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NAVIGATION RAIL / DRAWER
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun SettingsAvatar(a: ScreenArgs, size: Dp) {
    Box(Modifier.size(size)) {
        val pic = a.uiState?.userProfile?.profilePicturePath.orEmpty()
        if (pic.isNotEmpty()) {
            AsyncImage(
                model = Uri.parse(pic), contentDescription = stringResource(R.string.profile_picture),
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Box(Modifier.fillMaxSize().background(a.accent, CircleShape), contentAlignment = Alignment.Center) {
                Image(painter = painterResource(R.drawable.ic_user), contentDescription = null, modifier = Modifier.size(size / 2))
            }
        }
    }
}

@Composable
private fun SettingsProfileBlock(a: ScreenArgs, size: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(SwShapes.NavItem).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsAvatar(a, size)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            SwText(a.uiState?.userProfile?.userName ?: "Settings", a, weight = FontWeight.SemiBold, maxLines = 1)
            SwText(stringResource(R.string.local_account), a, type = SwType.Caption, color = a.w.text2, maxLines = 1)
        }
    }
}

@Composable
private fun RailItem(a: ScreenArgs, label: String, icon: ImageVector, tint: Color, selected: Boolean, touch: Boolean, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val pressed by src.collectIsPressedAsState()
    val bg = when {
        pressed -> a.w.subtlePressed
        selected -> a.w.navSelected
        hovered -> a.w.subtleHover
        else -> Color.Transparent
    }
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = if (touch) 44.dp else 38.dp)
            .clip(SwShapes.NavItem)
            .background(bg)
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(Modifier.padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(16.dp))
            SwText(label, a, maxLines = 1)
        }
        if (selected) {
            Box(Modifier.padding(start = 0.dp).size(width = 3.dp, height = 16.dp).background(a.w.accent, RoundedCornerShape(1.5.dp)))
        }
    }
}

/** The rail (also the drawer body): back, profile, "Find a setting", Home and every category. */
@Composable
private fun SettingsRail(
    modifier: Modifier,
    a: ScreenArgs,
    selected: SettingsCategory?,
    goTo: (SettingsCategory?, String?) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    canGoUp: Boolean,
    onBack: () -> Unit,
    touch: Boolean,
    onClose: (() -> Unit)? = null,
    showSearch: Boolean = true
) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (onClose != null) {
            SwIconButton(a, SwIcons.Hamburger, onClose, size = 40.dp, iconSize = 20.dp)
        } else {
            SwIconButton(a, SwIcons.Back, onBack, size = 36.dp, iconSize = 18.dp, enabled = canGoUp)
        }
        Spacer(Modifier.height(8.dp))
        SettingsProfileBlock(a, 60.dp, onClick = { goTo(SettingsCategory.ACCOUNTS, null) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        if (showSearch) {
            SwSearchBox(a, query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
            Spacer(Modifier.height(10.dp))
        }
        RailItem(a, ui("Home"), FluentIcons.Regular.Home, Color(0xFFE8943A), selected == null && query.isEmpty(), touch) { goTo(null, null) }
        listedCategories.forEach { cat ->
            RailItem(a, ui(cat.label), cat.icon, cat.tint, selected == cat && query.isEmpty(), touch) { goTo(cat, null) }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PAGE AREA
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SettingsPage(
    modifier: Modifier,
    a: ScreenArgs,
    minimal: Boolean,
    selected: SettingsCategory?,
    query: String,
    onQuery: (String) -> Unit,
    canGoUp: Boolean,
    onBack: () -> Unit,
    onMenu: () -> Unit
) {
    Column(modifier) {
        if (minimal) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SwIconButton(a, SwIcons.Back, onBack, size = 44.dp, iconSize = 20.dp, enabled = canGoUp)
                SwIconButton(a, SwIcons.Hamburger, onMenu, size = 44.dp, iconSize = 20.dp)
            }
            // Lives here, outside the swapped page content, so it stays on screen (and keeps focus and the
            // keyboard) while the page changes from Home to the search results as you type.
            SwSearchBox(
                a.copy(compact = true), query, onQuery,
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 4.dp)
            )
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val compact = maxWidth < SwBreak.CompactContent
            val pad = if (compact) 16.dp else 32.dp
            val pa = a.copy(compact = compact)
            val scroll = remember(selected, a.sub, query.isEmpty()) { ScrollState(0) }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = pad)
                    .padding(top = if (minimal) 4.dp else 24.dp, bottom = 32.dp)
            ) {
                Column(
                    Modifier.widthIn(max = SwBreak.MaxContent).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    when {
                        query.isNotBlank() -> SearchResultsPage(pa, query)
                        selected == null -> HomePage(pa, showProfile = minimal)
                        else -> {
                            PageHeader(pa, selected)
                            CategoryContent(pa, selected)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryContent(a: ScreenArgs, cat: SettingsCategory) {
    when (cat) {
        SettingsCategory.SYSTEM, SettingsCategory.ABOUT -> SystemPage(a)
        SettingsCategory.BLUETOOTH        -> BluetoothDevicesPage(a)
        SettingsCategory.NETWORK          -> NetworkInternetPage(a)
        SettingsCategory.APPEARANCE       -> PersonalizationPage(a)
        SettingsCategory.BPK_APPS, SettingsCategory.WEB_APPS -> AppsSettingsPage(a)
        SettingsCategory.ACCOUNTS         -> AccountsPage(a)
        SettingsCategory.LANGUAGE         -> LanguageSettings(a)
        SettingsCategory.GAMING           -> GamingPage(a)
        SettingsCategory.ACCESSIBILITY    -> AccessibilityPage(a)
        SettingsCategory.PRIVACY_SECURITY -> PrivacyPage(a)
        SettingsCategory.FEEDBACK_UPDATES -> FeedbackHubPage(a)
    }
}

/** "Apps › Installed apps › Notepad" — 28 sp semibold, parents dimmed and clickable. Last item only on narrow screens. */
@Composable
private fun PageHeader(a: ScreenArgs, cat: SettingsCategory) {
    val parts = a.subParts
    val crumbs = buildList {
        add(ui(cat.label) to (null as String?))
        parts.forEachIndexed { i, key ->
            val path = parts.take(i + 1).joinToString("/")
            val title = a.subTitles[path] ?: staticSubTitle(cat, key)?.let { ui(it) } ?: key
            add(title to path)
        }
    }
    val type = if (a.compact) SwType.TitleCompact else SwType.Title
    val shown = if (a.compact) crumbs.takeLast(1) else crumbs
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        shown.forEachIndexed { i, (title, path) ->
            val last = i == shown.lastIndex
            if (i > 0) {
                Icon(SwIcons.ChevronRight, null, tint = a.w.text2, modifier = Modifier.padding(horizontal = 10.dp).size(16.dp))
            }
            if (last) {
                SwText(title, a, Modifier.weight(1f, fill = false), type = type, weight = FontWeight.SemiBold, maxLines = 1)
            } else {
                SwText(
                    title, a,
                    Modifier.clip(SwShapes.Control).clickable(role = Role.Button) { a.onSub(path) },
                    type = type, color = a.w.text2, weight = FontWeight.SemiBold, maxLines = 1
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SEARCH RESULTS
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SearchResultsPage(a: ScreenArgs, query: String) {
    val q = query.trim()
    val pages = searchIndex.filter {
        it.title.contains(q, true) || it.blurb.contains(q, true) || ui(it.title).contains(q, true) || ui(it.blurb).contains(q, true)
    }
    val cats = listedCategories.filter {
        it.label.contains(q, true) || it.summary().contains(q, true) || ui(it.label).contains(q, true)
    }
    SwText(ui("Search results"), a, type = if (a.compact) SwType.TitleCompact else SwType.Title, weight = FontWeight.SemiBold)
    if (pages.isEmpty() && cats.isEmpty()) {
        SwText(ui("No settings found"), a, color = a.w.text2)
    } else {
        SwStack {
            cats.forEach { c ->
                SwCard(a, ui(c.label), description = ui(c.summary()), icon = c.icon, iconTint = c.tint, chevron = true, onClick = { a.goTo(c, null) })
            }
            pages.forEach { e ->
                SwCard(
                    a, ui(e.title), description = ui(e.cat.label) + "  ›  " + ui(e.blurb),
                    icon = e.cat.icon, iconTint = e.cat.tint, chevron = true,
                    onClick = { a.goTo(e.cat, e.sub) }
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HOME
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun HomePage(a: ScreenArgs, showProfile: Boolean) {
    if (showProfile) {
        SettingsProfileBlock(a, 60.dp, onClick = { a.goTo(SettingsCategory.ACCOUNTS, null) }, modifier = Modifier.fillMaxWidth())
    }
    DeviceHero(a)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 720.dp) 2 else 1
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listedCategories.chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { cat ->
                        SwCard(
                            a, ui(cat.label), Modifier.weight(1f), description = ui(cat.summary()),
                            icon = cat.icon, iconTint = cat.tint, chevron = true,
                            onClick = { a.goTo(cat, null) }
                        )
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Windows 11's System/Home hero: the desktop in a monitor frame, the device name, then three quick links. */
@Composable
internal fun DeviceHero(a: ScreenArgs) {
    val ctx = a.ctx
    val name = remember { deviceDisplayName(ctx) }
    val model = remember { "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}" }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(if (a.compact) 128.dp else 200.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(a.w.bezel)
                .padding(3.dp)
        ) { DesktopThumbnail(a.isDark, a.accent, Modifier.fillMaxWidth(), corner = 3.dp) }
        Spacer(Modifier.width(if (a.compact) 16.dp else 24.dp))
        Column(Modifier.weight(1f)) {
            SwText(name, a, type = SwType.Subtitle, weight = FontWeight.SemiBold, maxLines = 2)
            SwText(model, a, type = SwType.Caption, color = a.w.text2, maxLines = 1)
            SwText("Android ${Build.VERSION.RELEASE}", a, type = SwType.Caption, color = a.w.text2, maxLines = 1)
        }
    }
    QuickLinks(a)
}

@Composable
private fun QuickLinks(a: ScreenArgs) {
    val ctx = a.ctx
    val isDefault = remember { AppLinks.isDefaultLauncher(ctx) }
    val bpkCount by produceState(initialValue = -1, ctx) {
        value = withContext(Dispatchers.IO) { runCatching { BpkPackageManager(ctx).apps().size }.getOrDefault(0) }
    }
    val tiles = listOf(
        QuickTile(
            FluentIcons.Regular.Info, Color(0xFF2E9FE6), ui("About and feedback"),
            ui("Version and send feedback")
        ) { a.goTo(SettingsCategory.FEEDBACK_UPDATES, null) },
        QuickTile(
            FluentIcons.Regular.ShieldCheckmark, if (isDefault) a.w.success else Color(0xFFE8943A), ui("Default launcher"),
            if (isDefault) ui("Active") else ui("Not set")
        ) { a.goTo(SettingsCategory.SYSTEM, "launcher") },
        QuickTile(
            FluentIcons.Regular.Apps, Color(0xFF5B90D8), ui("BPK apps"),
            if (bpkCount < 0) "…" else if (bpkCount == 1) ui("1 installed") else ui("$bpkCount installed")
        ) { a.goTo(SettingsCategory.BPK_APPS, "installed") }
    )
    if (a.compact) {
        Column(Modifier.fillMaxWidth()) {
            tiles.forEach { QuickTileView(a, it, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.forEach { QuickTileView(a, it, Modifier.weight(1f)) }
        }
    }
}

private class QuickTile(val icon: ImageVector, val tint: Color, val title: String, val subtitle: String, val onClick: () -> Unit)

@Composable
private fun QuickTileView(a: ScreenArgs, t: QuickTile, modifier: Modifier) {
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Row(
        modifier.clip(SwShapes.Card)
            .background(if (hovered) a.w.subtleHover else Color.Transparent)
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = t.onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(t.icon, null, tint = t.tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            SwText(t.title, a, type = 13f to 18f, weight = FontWeight.SemiBold, maxLines = 1)
            SwText(t.subtitle, a, type = SwType.Caption, color = a.w.text2, maxLines = 1)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Legacy building blocks
//
// The old Settings built every page from these. They are kept (same signatures) so any code outside
// the Settings folder that still calls them keeps compiling, and now draw in the Windows 11 style:
// rows with no surface of their own that live inside one SwGroupCard.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
internal fun settingsStroke(@Suppress("UNUSED_PARAMETER") dark: Boolean): Color =
    if (dark) Color(0x19000000) else Color(0x0F000000)

internal fun divColor(a: ScreenArgs) = a.w.divider

@Composable
internal fun SettingsGroup(title: String, a: ScreenArgs, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwText(title, a, weight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        SwGroupCard(a, content = content)
    }
}

@Composable
private fun LegacyRow(a: ScreenArgs, icon: ImageVector, label: String, sub: String, onClick: (() -> Unit)?, trailing: @Composable () -> Unit) {
    var m = Modifier.fillMaxWidth()
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Row(m.heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = a.w.text1, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            SwText(label, a)
            if (sub.isNotEmpty()) SwText(sub, a, type = SwType.Caption, color = a.w.text2)
        }
        trailing()
    }
}

@Composable
internal fun SToggle(icon: ImageVector, label: String, sub: String = "", a: ScreenArgs, checked: Boolean, onToggle: () -> Unit) {
    LegacyRow(a, icon, label, sub, onToggle) { SwToggle(a, checked) }
}

@Composable
internal fun SNav(icon: ImageVector, label: String, sub: String = "", value: String = "", a: ScreenArgs, onClick: () -> Unit = {}) {
    LegacyRow(a, icon, label, sub, onClick) {
        if (value.isNotEmpty()) SwText(value, a, type = SwType.Caption, color = a.w.text2)
        Spacer(Modifier.width(12.dp))
        Icon(SwIcons.ChevronRight, null, tint = a.w.text2, modifier = Modifier.size(14.dp))
    }
}

@Composable
internal fun SSlider(
    icon: ImageVector, label: String, sub: String = "", value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f, valueLabel: String = "", a: ScreenArgs, onValueChange: (Float) -> Unit
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        LegacyRow(a, icon, label, sub, null) { SwText(valueLabel, a, type = SwType.Caption, color = a.w.text2) }
        SwSlider(a, value, onValueChange, Modifier.padding(start = 36.dp), range)
    }
}

@Composable
internal fun SDropdown(
    icon: ImageVector, label: String, sub: String = "", options: List<String>, selected: String,
    a: ScreenArgs, onSelect: (String) -> Unit
) {
    LegacyRow(a, icon, label, sub, null) { SwDropdown(a, options, selected, onSelect) }
}
