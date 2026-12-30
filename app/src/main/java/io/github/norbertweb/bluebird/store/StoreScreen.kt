package io.github.norbertweb.bluebird.store

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.getAppOpenCount
import io.github.norbertweb.bluebird.ui.components.menuBlurActive
import io.github.norbertweb.bluebird.ui.components.micaOr
import io.github.norbertweb.bluebird.ui.screens.ScreenArgs
import io.github.norbertweb.bluebird.ui.screens.SwSearchBox
import io.github.norbertweb.bluebird.ui.screens.swColors
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors

sealed interface StoreRoute {
    object Home : StoreRoute
    object Apps : StoreRoute
    object Games : StoreRoute
    object Library : StoreRoute
    data class Category(val id: String) : StoreRoute
    data class Detail(val appId: String) : StoreRoute
}

/**
 * The Bluebird Store window: browse a catalog, tap Get, and Bluebird's own installer opens automatically.
 *
 * Personalised locally (see [StoreRanker]) — the "account" is the local Bluebird user, and nothing about
 * what you view or install leaves the device.
 */
@Composable
fun StoreScreen(isDark: Boolean, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    remember(context) { StoreHub.start(context) }          // idempotent; creates the repository and loads the catalog
    val profile = StoreHub.profile
    val ui by viewModel.uiState.collectAsState()
    val catalogState by StoreHub.catalog.collectAsState()
    val ops by StoreHub.ops.collectAsState()

    // Same tokens as Settings: follow the window theme, translucent cards when blur is on, Settings accent.
    val effectiveDark = LocalIsDarkTheme.current
    val translucent = menuBlurActive()
    val w = remember(effectiveDark, translucent) { swColors(effectiveDark, translucent, bluebirdColors.AccentBlue) }
    val p = remember(w, ui.textScale) { StorePalette(w, ui.textScale) }
    val args = remember(w, context, ui.textScale) {
        ScreenArgs(isDark = effectiveDark, textColor = w.ink, surfaceBg = w.card, accent = w.accent, uiState = null, vm = null, ctx = context, scale = ui.textScale, w = w)
    }
    val catalog = (catalogState as? CatalogState.Ready)?.catalog
    val offline = (catalogState as? CatalogState.Ready)?.offline == true

    // ---- installed apps + local signals --------------------------------------------------------------
    val installed = ui.installedBpkApps
    val installedMap = remember(installed) { installed.associateBy { it.id } }
    val installedIds = remember(installed) { installed.map { it.id }.toSet() }
    var epoch by remember { mutableStateOf(0) }           // bump after explicit profile changes to re-rank shelves
    val now = remember(epoch) { System.currentTimeMillis() }
    val opens = remember(installedIds) { installedIds.associateWith { getAppOpenCount(context, "bpk:$it") } }
    val signals = remember(epoch, installedIds) { profile.signals(opens) }

    // ---- navigation ----------------------------------------------------------------------------------
    val stack = remember { mutableStateListOf<StoreRoute>(StoreRoute.Home) }
    var query by remember { mutableStateOf("") }
    var panelOpen by remember { mutableStateOf(false) }
    var lightbox by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var sort by remember { mutableStateOf(SortMode.RECOMMENDED) }
    var appsFilter by remember { mutableStateOf<String?>(null) }
    var gamesFilter by remember { mutableStateOf<String?>(null) }
    val route = stack.last()
    fun goTop(r: StoreRoute) { stack.clear(); stack.add(r); query = "" }
    fun push(r: StoreRoute) { stack.add(r); query = "" }
    fun back() { if (query.isNotEmpty()) query = "" else if (stack.size > 1) stack.removeAt(stack.lastIndex) }

    // ---- actions: Get downloads+verifies, then opens Bluebird's installer window automatically ----------
    val doGet: (StoreApp) -> Unit = { app ->
        StoreHub.get(app) { file -> viewModel.openWindow(LauncherScreen.PROGRAM_MANAGER, mapOf("bpkPath" to file.absolutePath)) }
    }
    val doLaunch: (StoreApp) -> Unit = { app -> viewModel.launchBpkApp(app.id) }
    val doCancel: (StoreApp) -> Unit = { app -> StoreHub.cancel(app.id) }

    // When an install we started finishes, learn from it and clear the "Install" state.
    LaunchedEffect(installed, ops, catalogState) {
        val c = (catalogState as? CatalogState.Ready)?.catalog ?: return@LaunchedEffect
        var changed = false
        ops.forEach { (id, op) ->
            val app = c.app(id)
            val inst = installedMap[id]
            if (op is StoreOp.Launched && app != null && inst != null && !StoreVersion.isNewer(app.version, inst.version)) {
                profile.recordInstall(app); StoreHub.clearOp(id); changed = true
            }
        }
        if (changed) epoch++
    }
    LaunchedEffect(route) {
        if (route is StoreRoute.Detail) catalog?.app(route.appId)?.let { profile.recordView(it) }
        if (route is StoreRoute.Category) profile.recordCategoryBrowse(route.id)
    }

    val storeUi = remember(catalog, installedMap, ops, p) {
        catalog?.let { c ->
            StoreUi(
                p = p, catalog = c,
                statusOf = { a -> statusOf(a, installedMap[a.id], ops[a.id]) },
                openDetail = { a -> push(StoreRoute.Detail(a.id)) },
                get = doGet, launch = doLaunch, cancel = doCancel
            )
        }
    }
    val home = remember(catalog, signals, installedIds) { catalog?.let { buildHome(it, signals, installedIds, now) } }
    LaunchedEffect(home) { home?.let { profile.markShown(it.shownIds) } }

    val updates = remember(installed, catalog) {
        installed.count { inst -> catalog?.app(inst.id)?.let { StoreVersion.isNewer(it.version, inst.version) } == true }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(micaOr(p.bg))) {
        val wide = maxWidth >= 640.dp
        val navItems = listOf(
            Triple(StoreRoute.Home as StoreRoute, FluentIcon.Storefront, R.string.store_nav_home),
            Triple(StoreRoute.Apps as StoreRoute, FluentIcon.Apps, R.string.store_nav_apps),
            Triple(StoreRoute.Games as StoreRoute, FluentIcon.SportsEsports, R.string.store_nav_games),
            Triple(StoreRoute.Library as StoreRoute, FluentIcon.Folder, R.string.store_nav_library)
        )
        val selectedTop = when (route) {
            is StoreRoute.Detail -> null
            is StoreRoute.Category -> if (route.id == "games") StoreRoute.Games else StoreRoute.Apps
            else -> route
        }
        Column(Modifier.fillMaxSize()) {
            StoreTopBar(
                p = p, args = args, query = query, onQuery = { query = it }, canGoBack = query.isNotEmpty() || stack.size > 1, onBack = { back() },
                userName = ui.userProfile.userName, avatarPath = ui.userProfile.profilePicturePath, onAccount = { panelOpen = true }
            )
            if (wide) {
                Row(Modifier.weight(1f)) {
                    Column(Modifier.width(76.dp).fillMaxHeight().background(p.nav).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        navItems.forEach { (r, icon, label) -> StoreNavItem(stringResource(label), icon, selectedTop == r && query.isEmpty(), p, if (r == StoreRoute.Library) updates else 0, false) { goTop(r) } }
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) { StoreContent(catalogState, catalog, storeUi, home, route, query, signals, now, installed, installedMap, offline, profile, p, ops, sort, { sort = it }, appsFilter, { appsFilter = it }, gamesFilter, { gamesFilter = it }, epoch, { epoch++ }, { push(it) }, { goTop(it) }, { lightbox = it }, { panelOpen = true }, doGet, viewModel) }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth()) { StoreContent(catalogState, catalog, storeUi, home, route, query, signals, now, installed, installedMap, offline, profile, p, ops, sort, { sort = it }, appsFilter, { appsFilter = it }, gamesFilter, { gamesFilter = it }, epoch, { epoch++ }, { push(it) }, { goTop(it) }, { lightbox = it }, { panelOpen = true }, doGet, viewModel) }
                Row(Modifier.fillMaxWidth().background(p.nav).padding(vertical = 4.dp)) {
                    navItems.forEach { (r, icon, label) -> StoreNavItem(stringResource(label), icon, selectedTop == r && query.isEmpty(), p, if (r == StoreRoute.Library) updates else 0, true, Modifier.weight(1f)) { goTop(r) } }
                }
            }
        }
        if (panelOpen) StoreAccountPanel(
            p = p, userName = ui.userProfile.userName, avatarPath = ui.userProfile.profilePicturePath, catalog = catalog, profile = profile,
            onChanged = { epoch++ }, onSourceChanged = { StoreHub.refresh(true); epoch++ }, onClose = { panelOpen = false }
        )
        val box = lightbox
        if (box != null) catalog?.app(box.first)?.let { StoreLightbox(it, box.second, p) { lightbox = null } }
    }
}

@Composable
private fun StoreContent(
    state: CatalogState, catalog: StoreCatalog?, ui: StoreUi?, home: HomeModel?, route: StoreRoute, query: String,
    signals: StoreSignals, now: Long, installed: List<io.github.norbertweb.bluebird.ui.components.InstalledBpkApp>,
    installedMap: Map<String, io.github.norbertweb.bluebird.ui.components.InstalledBpkApp>, offline: Boolean,
    profile: StoreProfileStore, p: StorePalette, ops: Map<String, StoreOp>,
    sort: SortMode, onSort: (SortMode) -> Unit, appsFilter: String?, onAppsFilter: (String?) -> Unit, gamesFilter: String?, onGamesFilter: (String?) -> Unit,
    epoch: Int, bump: () -> Unit, push: (StoreRoute) -> Unit, goTop: (StoreRoute) -> Unit, onLightbox: (Pair<String, Int>) -> Unit,
    onManage: () -> Unit, doGet: (StoreApp) -> Unit, viewModel: LauncherViewModel
) {
    val library: @Composable () -> Unit = {
        StoreLibraryPage(
            installed = installed, ui = ui, p = p, offline = offline,
            onCheckUpdates = { StoreHub.refresh(true) },
            onUpdateAll = { list -> list.forEach { doGet(it) } },
            onLaunchId = { id -> viewModel.launchBpkApp(id) },
            onOpenDetail = { push(StoreRoute.Detail(it.id)) }
        )
    }
    if (route == StoreRoute.Library && query.isEmpty()) { library(); return }
    when {
        state is CatalogState.Loading -> Box(Modifier.fillMaxSize().padding(16.dp)) { StoreSkeleton(p) }
        state is CatalogState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            StoreEmpty(FluentIcon.WifiOff, stringResource(R.string.store_error_title), state.message, p, stringResource(R.string.store_retry)) { StoreHub.refresh(true) }
        }
        catalog == null || ui == null -> Unit
        query.isNotBlank() -> {
            val results = remember(query, signals, catalog) { StoreRanker.search(catalog, query, signals, now) }
            StoreSearchPage(query.trim(), results, ui)
        }
        else -> when (route) {
            is StoreRoute.Home -> if (home != null) StoreHomePage(
                model = home, ui = ui, offline = offline,
                showOnboarding = !profile.onboarded && profile.personalize,
                interests = profile.interests,
                onToggleInterest = { id -> val cur = profile.interests; profile.interests = if (id in cur) cur - id else cur + id; bump() },
                onFinishOnboarding = { profile.onboarded = true; bump() },
                onSeeCategory = { id -> push(StoreRoute.Category(id)) },
                onManage = onManage
            )
            is StoreRoute.Apps -> {
                val pool = remember(catalog) { catalog.apps.filter { it.category != "games" } }
                StoreBrowsePage(stringResource(R.string.store_apps_title), null, pool, catalog.usedCategories.filter { it.id != "games" }, appsFilter, { c -> onAppsFilter(c); if (c != null) profile.recordCategoryBrowse(c) }, sort, onSort, ui, signals, now)
            }
            is StoreRoute.Games -> {
                val pool = remember(catalog) { catalog.apps.filter { it.category == "games" } }
                StoreBrowsePage(stringResource(R.string.store_games_title), catalog.category("games")?.blurb, pool, emptyList(), null, { onGamesFilter(it) }, sort, onSort, ui, signals, now)
            }
            is StoreRoute.Category -> {
                val cat = catalog.category(route.id)
                val pool = remember(catalog, route.id) { catalog.apps.filter { it.category == route.id } }
                StoreBrowsePage(cat?.name ?: route.id, cat?.blurb?.ifBlank { null }, pool, emptyList(), null, {}, sort, onSort, ui, signals, now)
            }
            is StoreRoute.Detail -> {
                val app = catalog.app(route.appId)
                if (app == null) Unit else {
                    val similar = remember(app.id, signals, catalog) { StoreRanker.similar(app, catalog, signals, installed.map { it.id }.toSet()) }
                    StoreDetailPage(
                        app = app, installed = installedMap[app.id], op = ops[app.id], similar = similar, ui = ui,
                        onShot = { i -> onLightbox(app.id to i) },
                        onNotInterested = { profile.dismiss(app); bump(); goTop(StoreRoute.Home) },
                        onOpenCategory = { c -> push(StoreRoute.Category(c)) }
                    )
                }
            }
            is StoreRoute.Library -> library()
        }
    }
}

@Composable
private fun StoreTopBar(
    p: StorePalette, args: ScreenArgs, query: String, onQuery: (String) -> Unit, canGoBack: Boolean, onBack: () -> Unit,
    userName: String, avatarPath: String, onAccount: () -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (canGoBack) Box(Modifier.size(36.dp).clip(p.controlShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) { StoreIcon(FluentIcon.ArrowBack, p.text, 18.dp) }
        else Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { StoreIcon(FluentIcon.Storefront, p.accent, 22.dp) }
        SwSearchBox(
            args, query, onQuery,
            Modifier.weight(1f).widthIn(max = 560.dp),
            placeholder = stringResource(R.string.store_search_hint)
        )
        Spacer(Modifier.weight(0.001f))
        Box(Modifier.clip(CircleShape).clickable(onClick = onAccount).padding(2.dp)) { StoreAvatar(userName, avatarPath, 32.dp, p) }
    }
}

@Composable
private fun StoreNavItem(label: String, icon: ImageVector, selected: Boolean, p: StorePalette, badge: Int, horizontal: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(horizontal = if (horizontal) 2.dp else 6.dp).clip(p.controlShape)
            .background(if (selected) p.navSelected else Color.Transparent).clickable(onClick = onClick).padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Box(
            Modifier.align(if (horizontal) Alignment.BottomCenter else Alignment.CenterStart)
                .then(if (horizontal) Modifier.size(width = 16.dp, height = 3.dp) else Modifier.size(width = 3.dp, height = 16.dp))
                .background(p.accent, RoundedCornerShape(1.5.dp))
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Box {
                StoreIcon(icon, if (selected) p.accent else p.text, 22.dp)
                if (badge > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp).size(14.dp).clip(CircleShape).background(p.accent), contentAlignment = Alignment.Center) {
                    Text(if (badge > 9) "9+" else badge.toString(), color = p.onAccent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(label, color = if (selected) p.text else p.text2, fontSize = p.sp(11f), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
        }
    }
}
