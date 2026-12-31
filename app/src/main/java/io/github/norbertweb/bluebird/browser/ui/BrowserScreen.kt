package io.github.norbertweb.bluebird.browser.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.print.PrintManager
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import io.github.norbertweb.bluebird.i18n.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.browser.data.BrowserRepository
import io.github.norbertweb.bluebird.browser.model.*
import io.github.norbertweb.bluebird.browser.pwa.*
import io.github.norbertweb.bluebird.browser.ui.components.*
import io.github.norbertweb.bluebird.browser.ui.panels.BrowserPanelView
import io.github.norbertweb.bluebird.browser.ui.theme.*
import io.github.norbertweb.bluebird.browser.ui.webview.BrowserWebView
import io.github.norbertweb.bluebird.browser.ui.webview.WebTabEvents
import io.github.norbertweb.bluebird.browser.ui.webview.WebViewStore
import io.github.norbertweb.bluebird.browser.utils.DownloadHelper
import io.github.norbertweb.bluebird.browser.utils.UrlUtils
import io.github.norbertweb.bluebird.webapps.WebAppLauncher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ZOOM_STEPS = listOf(50, 67, 75, 80, 90, 100, 110, 125, 150, 175, 200)
/**
 * Bluebird Browser, styled after Microsoft Edge on Windows 11 (dark + light).
 * Same entry point as before: BrowserScreen(isDark).
 */
@Composable
fun BrowserScreen(isDark1: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { BrowserRepository(context.applicationContext) }
    val pwaRepo = remember { PwaRepository(context.applicationContext) }
    val downloader = remember { DownloadHelper(context.applicationContext) }
    val store = remember { WebViewStore() }

    val initial = remember { repo.loadTabs() }
    var settings by remember { mutableStateOf(repo.loadSettings()) }
    var tabs by remember { mutableStateOf(initial.first.ifEmpty { listOf(BrowserTab()) }) }
    var activeId by remember { mutableStateOf(initial.second.takeIf { id -> tabs.any { it.id == id } } ?: tabs.first().id) }
    var bookmarks by remember { mutableStateOf(repo.loadBookmarks()) }
    var history by remember { mutableStateOf(repo.loadHistory()) }
    var downloads by remember { mutableStateOf(emptyList<DownloadItem>()) }
    var apps by remember { mutableStateOf(pwaRepo.all()) }
    var panel by remember { mutableStateOf(BrowserPanel.NONE) }
    var address by remember { mutableStateOf("") }
    var addressFocused by remember { mutableStateOf(false) }
    var errorFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var tabMenuFor by remember { mutableStateOf<BrowserTab?>(null) }
    var findOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findLabel by remember { mutableStateOf("") }
    var customView by remember { mutableStateOf<View?>(null) }
    var customCb by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var fileCb by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var probe by remember { mutableStateOf<Pair<String, String?>?>(null) }     // url -> page probe JSON
    var candidate by remember { mutableStateOf<PwaCandidate?>(null) }
    var installBusy by remember { mutableStateOf(false) }

    val colors = edgeColors(isDark1)
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)); fileCb = null
    }

    val activeTab = tabs.firstOrNull { it.id == activeId } ?: tabs.first()
    val isNtp = activeTab.url == NEWTAB_URL || (activeTab.url == BLANK_URL && !store.has(activeTab.id))
    fun wv(): WebView? = if (isNtp) null else store.get(activeTab.id)

    // ───────── state helpers ─────────
    fun persist() { repo.saveTabs(tabs, activeId); repo.saveBookmarks(bookmarks); repo.saveHistory(history); repo.saveSettings(settings) }
    fun updateTab(id: String, change: BrowserTab.() -> BrowserTab) {
        // Many WebView callbacks (title, favicon, navigation state) repeat the same values. Only publish a new
        // list when something really changed, so the browser is not recomposed for nothing.
        var changed = false
        val next = tabs.map { t -> if (t.id == id) t.change().also { if (it != t) changed = true } else t }
        if (changed) tabs = next
    }

    fun navigate(raw: String) {
        val resolved = UrlUtils.resolveUrl(raw, settings.searchEngine)
        if (resolved == NEWTAB_URL) return
        errorFor = null
        if (resolved == activeTab.url && !isNtp) wv()?.reload()
        else updateTab(activeId) {
            copy(url = resolved, displayUrl = UrlUtils.displayUrl(resolved), lastVisited = System.currentTimeMillis(),
                loadRequest = resolved, loadNonce = loadNonce + 1)
        }
        address = UrlUtils.displayUrl(resolved)
        addressFocused = false
        persist()
    }
    fun newTab(url: String = NEWTAB_URL) {
        if (tabs.size >= MAX_TABS) return
        val tab = BrowserTab(url = url, displayUrl = UrlUtils.displayUrl(url), loadRequest = url.takeIf { it.startsWith("http", true) }, loadNonce = 1)
        tabs = tabs + tab; activeId = tab.id; address = UrlUtils.displayUrl(url); panel = BrowserPanel.NONE; persist()
    }
    fun closeTabById(id: String) {
        // Same crash guard as closing a window: the tab's WebView must not hold focus while it is removed.
        io.github.norbertweb.bluebird.ui.components.ViewFocusGuard.releaseFocus()
        store.destroy(id)
        val idx = tabs.indexOfFirst { it.id == id }.takeIf { it >= 0 } ?: return
        if (tabs.size == 1) { val r = BrowserTab(); tabs = listOf(r); activeId = r.id; address = "" }
        else {
            tabs = tabs.filterNot { it.id == id }
            if (activeId == id) { val next = tabs[idx.coerceAtMost(tabs.lastIndex)]; activeId = next.id; address = UrlUtils.displayUrl(next.url) }
        }
        persist()
    }
    fun toggleBookmark() {
        if (!UrlUtils.isWebUrl(activeTab.url)) return
        val existing = bookmarks.firstOrNull { it.url == activeTab.url }
        bookmarks = if (existing != null) bookmarks.filterNot { it.id == existing.id }
        else bookmarks + Bookmark(title = activeTab.title, url = activeTab.url, faviconUrl = activeTab.faviconUrl, faviconColor = activeTab.faviconColor)
        persist()
    }
    fun goHome() { errorFor = null; updateTab(activeId) { copy(url = NEWTAB_URL, title = "New tab", displayUrl = "", isLoading = false) }; address = ""; persist() }
    fun setZoom(delta: Int) {
        val i = ZOOM_STEPS.indexOfFirst { it >= activeTab.zoomPercent }.let { if (it < 0) ZOOM_STEPS.lastIndex else it }
        val z = ZOOM_STEPS[(i + delta).coerceIn(0, ZOOM_STEPS.lastIndex)]
        updateTab(activeId) { copy(zoomPercent = z) }
    }
    fun toggleDesktop() { updateTab(activeId) { copy(desktopMode = !desktopMode) } }
    fun share() {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, activeTab.url).putExtra(Intent.EXTRA_SUBJECT, activeTab.title)
        runCatching { context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    fun print() {
        val w = wv() ?: return
        runCatching {
            (context.getSystemService(Context.PRINT_SERVICE) as PrintManager)
                .print(activeTab.title.ifBlank { "Page" }, w.createPrintDocumentAdapter(activeTab.title.ifBlank { "Page" }), null)
        }
    }
    fun runFind(q: String) {
        findQuery = q
        val w = wv() ?: return
        w.setFindListener { active, count, _ -> findLabel = if (count == 0) "0/0" else "${active + 1}/$count" }
        if (q.isBlank()) { w.clearMatches(); findLabel = "" } else w.findAllAsync(q)
    }
    fun closeFind() { findOpen = false; findQuery = ""; findLabel = ""; wv()?.clearMatches() }

    fun startInstall() {
        if (!UrlUtils.isWebUrl(activeTab.url) || installBusy) return
        scope.launch {
            installBusy = true
            val url = activeTab.url
            val json = probe?.takeIf { it.first == url }?.second ?: wv()?.let { PwaInspector.probe(it) }
            candidate = runCatching { PwaInspector.inspect(context.applicationContext, url, json) }.getOrNull()
            installBusy = false
        }
    }
    fun confirmInstall(name: String) {
        val c = candidate ?: return
        scope.launch {
            // The site becomes a normal Bluebird app (Start, All apps, taskbar, desktop). We also still try to
            // pin an Android launcher shortcut, which only does anything when another launcher is the home app.
            PwaInstaller.install(context.applicationContext, c, name)
            apps = pwaRepo.all(); candidate = null
            Toast.makeText(context, context.getString(R.string.edge_installed_local), Toast.LENGTH_LONG).show()
        }
    }

    // Links handed over from elsewhere in Bluebird (e.g. a notification button). Opens in a new tab;
    // if the tab limit is reached the active tab is used instead. Runs when the browser first appears
    // as well, so a link sent while the window was closed is not lost.
    val pendingLink = BrowserLinks.pendingUrl
    LaunchedEffect(pendingLink) {
        val url = pendingLink ?: return@LaunchedEffect
        if (tabs.size < MAX_TABS) newTab(url) else navigate(url)
        BrowserLinks.consume()
    }

    // ───────── WebView events (tab-id based, safe for background tabs) ─────────
    val events = remember {
        object : WebTabEvents {
            override fun onPageStarted(tabId: String, url: String) {
                updateTab(tabId) { copy(isLoading = true, url = url, displayUrl = UrlUtils.displayUrl(url), loadProgress = 0.05f) }
                if (errorFor?.first == tabId) errorFor = null
                if (tabId == activeId) address = UrlUtils.displayUrl(url)
            }
            override fun onProgress(tabId: String, percent: Int) {
                val now = percent / 100f
                val before = tabs.firstOrNull { it.id == tabId }?.loadProgress ?: 0f
                // Recomposing the whole browser for every 1% was a source of visible flicker.
                if (percent >= 100 || kotlin.math.abs(now - before) >= 0.08f) updateTab(tabId) { copy(loadProgress = now) }
            }
            override fun onPageFinished(tabId: String, url: String, title: String?) {
                updateTab(tabId) {
                    copy(isLoading = false, loadProgress = 1f, url = url, displayUrl = UrlUtils.displayUrl(url),
                        title = title?.takeIf { it.isNotBlank() } ?: UrlUtils.host(url).orEmpty().ifBlank { "Web page" },
                        faviconUrl = UrlUtils.faviconUrl(url), faviconColor = UrlUtils.colorForUrl(url), lastVisited = System.currentTimeMillis())
                }
                if (tabId == activeId) address = UrlUtils.displayUrl(url)
                if (UrlUtils.isWebUrl(url)) {
                    val t = tabs.firstOrNull { it.id == tabId }
                    val entry = HistoryEntry(title = t?.title.orEmpty(), url = url, faviconUrl = t?.faviconUrl, faviconColor = t?.faviconColor ?: 0xFF1A73E8)
                    history = (history.filterNot { it.url == url } + entry).takeLast(MAX_HISTORY_ENTRIES)
                    repo.saveHistory(history); repo.saveTabs(tabs, activeId)
                }
            }
            override fun onError(tabId: String, url: String, message: String) { updateTab(tabId) { copy(isLoading = false) }; errorFor = tabId to message }
            override fun onTitle(tabId: String, title: String) { updateTab(tabId) { copy(title = title.ifBlank { "Web page" }) } }
            override fun onUrl(tabId: String, url: String) {
                if (UrlUtils.isWebUrl(url)) { updateTab(tabId) { copy(url = url, displayUrl = UrlUtils.displayUrl(url)) }; if (tabId == activeId && !addressFocused) address = UrlUtils.displayUrl(url) }
            }
            override fun onFavicon(tabId: String, icon: Bitmap?) {
                if (icon != null) updateTab(tabId) { copy(faviconUrl = UrlUtils.faviconUrl(url), faviconColor = UrlUtils.colorForUrl(url)) }
            }
            override fun onNavState(tabId: String, canBack: Boolean, canForward: Boolean) { updateTab(tabId) { copy(canGoBack = canBack, canGoForward = canForward) } }
            override fun onDownload(url: String, ua: String, cd: String, mime: String, len: Long) {
                val item = downloader.enqueue(url, ua, cd, mime, len,
                    { p, b -> downloads = downloads.map { if (it.url == url) it.copy(progress = p, bytesDownloaded = b) else it } },
                    { s -> downloads = downloads.map { if (it.url == url) it.copy(status = s, progress = if (s == DownloadStatus.COMPLETED) 1f else it.progress) else it } })
                downloads = (downloads + item).takeLast(MAX_DOWNLOAD_ENTRIES)
                // A download address is not a page. Keep the tab on the page it was showing, or reopening
                // the browser would load the address again and download the file a second time.
                tabs.filter { it.url == url || it.loadRequest == url || (it.id == activeId && it.isLoading) }.forEach { t ->
                    val page = store.get(t.id)?.copyBackForwardList()?.currentItem?.url
                        ?.takeIf { UrlUtils.isWebUrl(it) && it != url } ?: NEWTAB_URL
                    updateTab(t.id) { copy(url = page, displayUrl = UrlUtils.displayUrl(page), loadRequest = null, isLoading = false) }
                    if (t.id == activeId) address = UrlUtils.displayUrl(page)
                }
                persist()
                panel = BrowserPanel.DOWNLOADS
            }
            override fun onNewWindow(): String? {
                if (tabs.size >= MAX_TABS) return null
                val t = BrowserTab(url = BLANK_URL, title = "")
                tabs = tabs + t; activeId = t.id
                return t.id
            }
            override fun onCloseWindow(tabId: String) { closeTabById(tabId) }
            override fun onShowCustomView(view: View, cb: WebChromeClient.CustomViewCallback) { customView = view; customCb = cb }
            override fun onHideCustomView() { customView = null; customCb?.onCustomViewHidden(); customCb = null }
            override fun onFileChooser(cb: ValueCallback<Array<Uri>>, params: WebChromeClient.FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null); fileCb = cb
                return runCatching { fileLauncher.launch(params.createIntent()); true }.getOrElse { fileCb = null; cb.onReceiveValue(null); false }
            }
        }
    }

    DisposableEffect(Unit) { onDispose { downloader.destroy(); store.destroyAll() } }
    // Links that a web app window sent to Bluebird Browser.
    val linkFromApp by io.github.norbertweb.bluebird.webapps.BrowserLinkBus.pending.collectAsState()
    LaunchedEffect(linkFromApp) {
        linkFromApp?.let { newTab(it); io.github.norbertweb.bluebird.webapps.BrowserLinkBus.pending.value = null }
    }
    LaunchedEffect(activeId) { if (!addressFocused) address = UrlUtils.displayUrl(activeTab.url); closeFind(); candidate = null }
    // zoom + desktop-site are per tab and re-applied when the tab becomes active
    LaunchedEffect(activeId, activeTab.zoomPercent, isNtp) {
        wv()?.settings?.let { if (it.textZoom != activeTab.zoomPercent) it.textZoom = activeTab.zoomPercent }
    }
    // after a page settles, peek (cheaply, inside the page) for a web-app manifest to show the "App available" icon
    LaunchedEffect(activeId, activeTab.url, activeTab.isLoading) {
        probe = null
        val w = wv()
        if (!activeTab.isLoading && w != null && UrlUtils.isSecure(activeTab.url)) {
            delay(700)
            probe = activeTab.url to PwaInspector.probe(w)
        }
    }

    val installedHere = apps.firstOrNull { it.inScope(activeTab.url) }
    val appAvailable = installedHere == null && probe?.first == activeTab.url && probe?.second?.contains("\"manifest\":\"http") == true

    fun suggestions(): List<Suggestion> {
        val q = address.trim()
        if (!addressFocused || q.isEmpty() || q == UrlUtils.displayUrl(activeTab.url)) return emptyList()
        val matches = (bookmarks.map { Suggestion(it.title, it.url, it.faviconUrl, it.faviconColor) } +
            history.asReversed().map { Suggestion(it.title, it.url, it.faviconUrl, it.faviconColor) })
            .filter { it.title.contains(q, true) || it.url.contains(q, true) }.distinctBy { it.url }.take(5)
        return listOf(Suggestion(q, q, null, 0, isSearch = true)) + matches
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(colors.frame)
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    e.isCtrlPressed && e.key == Key.T -> { newTab(); true }
                    e.isCtrlPressed && e.key == Key.W -> { closeTabById(activeId); true }
                    e.isCtrlPressed && e.key == Key.F -> { findOpen = true; true }
                    (e.isCtrlPressed && e.key == Key.R) || e.key == Key.F5 -> { wv()?.reload(); true }
                    e.isCtrlPressed && e.key == Key.H -> { panel = BrowserPanel.HISTORY; true }
                    e.isCtrlPressed && e.key == Key.J -> { panel = BrowserPanel.DOWNLOADS; true }
                    e.isCtrlPressed && e.isShiftPressed && e.key == Key.O -> { panel = BrowserPanel.BOOKMARKS; true }
                    e.isCtrlPressed && e.key == Key.D -> { toggleBookmark(); true }
                    e.isCtrlPressed && e.key == Key.P -> { print(); true }
                    e.isAltPressed && e.key == Key.DirectionLeft -> { wv()?.goBack(); true }
                    e.isAltPressed && e.key == Key.DirectionRight -> { wv()?.goForward(); true }
                    e.isCtrlPressed && e.key == Key.Tab -> {
                        val i = tabs.indexOfFirst { it.id == activeId }; activeId = tabs[(i + 1) % tabs.size].id; true
                    }
                    else -> false
                }
            }
    ) {
        val boxWidth = maxWidth
        val size = edgeSizeFor(boxWidth)
        val m = edgeMetrics(size)
        val docked = size == EdgeSize.EXPANDED
        val topOffset = m.tabStripHeight + m.toolbarHeight

        Column(Modifier.fillMaxSize()) {
            EdgeTabStrip(
                tabs = tabs, activeId = activeTab.id, colors = colors, metrics = m,
                onSelect = { activeId = it; panel = BrowserPanel.NONE; persist() },
                onClose = { closeTabById(it.id) }, onNew = { newTab() }, onLongPress = { tabMenuFor = it }
            )
            EdgeToolbar(
                tab = activeTab, address = address, colors = colors, metrics = m, size = size,
                isBookmarked = bookmarks.any { it.url == activeTab.url }, appAvailable = appAvailable,
                onAddressChange = { address = it }, onGo = { navigate(it) }, onFocusChange = { addressFocused = it },
                onBack = { wv()?.goBack() }, onForward = { wv()?.goForward() },
                onReload = { if (activeTab.isLoading) wv()?.stopLoading() else if (isNtp) Unit else wv()?.reload() },
                onHome = { goHome() }, onToggleBookmark = { toggleBookmark() }, onInstallApp = { startInstall() },
                onFavorites = { panel = if (panel == BrowserPanel.BOOKMARKS) BrowserPanel.NONE else BrowserPanel.BOOKMARKS },
                onDownloads = { panel = if (panel == BrowserPanel.DOWNLOADS) BrowserPanel.NONE else BrowserPanel.DOWNLOADS },
                onMenu = { menuOpen = true }
            )
            if (settings.showBookmarksBar && bookmarks.isNotEmpty())
                EdgeFavoritesBar(bookmarks, colors, m, onOpen = { navigate(it) })

            Row(Modifier.fillMaxWidth().weight(1f)) {
                Box(Modifier.weight(1f).fillMaxHeight().background(colors.page)) {
                    if (isNtp) {
                        NewTabPage(
                            colors = colors, engine = settings.searchEngine, showWallpaper = settings.showWallpaper, showQuickLinks = settings.showQuickLinks,
                            quickLinks = remember(bookmarks, history) { buildQuickLinks(bookmarks, history) },
                            onSearch = { navigate(it) }, onOpen = { navigate(it) }, onPersonalize = { panel = BrowserPanel.SETTINGS }
                        )
                    } else {
                        key(activeTab.id) {
                            BrowserWebView(
                                tabId = activeTab.id, initialUrl = activeTab.url, loadRequest = activeTab.loadRequest, loadNonce = activeTab.loadNonce,
                                desktopMode = activeTab.desktopMode, store = store, events = events, modifier = Modifier.fillMaxSize(), onReady = {}
                            )
                        }
                    }
                    errorFor?.takeIf { it.first == activeTab.id }?.let { (_, msg) ->
                        val shape = RoundedCornerShape(10.dp)
                        Column(
                            Modifier.align(Alignment.Center).padding(24.dp).shadow(8.dp, shape).background(colors.flyout, shape).border(1.dp, colors.flyoutBorder, shape).padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FluentIcon(FluentIcons.Warning, null, tint = colors.icon, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            EdgeText(msg, colors.text, size = 13.sp, maxLines = 4)
                            Spacer(Modifier.height(10.dp))
                            EdgeText(stringResource(R.string.common_dismiss), colors.accent, Modifier.clickableNoRipple { errorFor = null }.padding(8.dp), 13.sp)
                        }
                    }
                    // overlay panel on narrower windows
                    if (!docked && panel != BrowserPanel.NONE) {
                        Box(Modifier.fillMaxSize().background(colors.scrim).clickableNoRipple { panel = BrowserPanel.NONE })
                        Box(Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(if (size == EdgeSize.COMPACT) 0.94f else 0.6f).widthIn(max = 380.dp).shadow(12.dp)) {
                            PanelHost(panel, bookmarks, history, downloads, apps, pwaRepo, settings, colors, context,
                                onNavigate = { panel = BrowserPanel.NONE; navigate(it) },
                                onBookmarks = { bookmarks = it; persist() }, onClearHistory = { history = emptyList(); repo.clearHistory() },
                                onSettings = { settings = it; repo.saveSettings(it) }, downloader = downloader,
                                onDownloads = { downloads = it }, onApps = { apps = pwaRepo.all() }, onClose = { panel = BrowserPanel.NONE })
                        }
                    }
                }
                // docked side panel on wide windows / tablets
                if (docked && panel != BrowserPanel.NONE) {
                    Box(Modifier.width(360.dp).fillMaxHeight().background(colors.flyout).border(1.dp, colors.divider)) {
                        PanelHost(panel, bookmarks, history, downloads, apps, pwaRepo, settings, colors, context,
                            onNavigate = { navigate(it) },
                            onBookmarks = { bookmarks = it; persist() }, onClearHistory = { history = emptyList(); repo.clearHistory() },
                            onSettings = { settings = it; repo.saveSettings(it) }, downloader = downloader,
                            onDownloads = { downloads = it }, onApps = { apps = pwaRepo.all() }, onClose = { panel = BrowserPanel.NONE })
                    }
                }
            }
        }

        // ───────── floating layers ─────────
        val sugg = suggestions()
        if (sugg.isNotEmpty()) {
            EdgeSuggestions(sugg, colors, onPick = { s -> navigate(s.url) },
                modifier = Modifier.align(Alignment.TopStart).padding(top = topOffset - 2.dp, start = if (size == EdgeSize.COMPACT) 8.dp else 96.dp, end = if (size == EdgeSize.COMPACT) 8.dp else 120.dp))
        }
        if (findOpen) EdgeFindBar(findQuery, { runFind(it) }, findLabel, colors,
            onNext = { wv()?.findNext(true) }, onPrev = { wv()?.findNext(false) }, onClose = { closeFind() },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = topOffset + 6.dp, end = 12.dp))

        if (menuOpen) EdgeFlyoutHost(colors, { menuOpen = false }) {
            val web = UrlUtils.isWebUrl(activeTab.url)
            EdgeMenu(
                entries = listOf(
                    MenuEntry.Item(stringResource(R.string.new_tab), { newTab() }, icon = FluentIcons.Add, shortcut = "Ctrl+T"),
                    MenuEntry.Divider,
                    MenuEntry.Zoom(activeTab.zoomPercent, { setZoom(-1) }, { setZoom(1) }),
                    MenuEntry.Divider,
                    MenuEntry.Item(stringResource(R.string.browser_bookmarks), { panel = BrowserPanel.BOOKMARKS }, icon = FluentIcons.BookmarkBorder, shortcut = "Ctrl+Shift+O"),
                    MenuEntry.Item(stringResource(R.string.browser_history), { panel = BrowserPanel.HISTORY }, icon = FluentIcons.History, shortcut = "Ctrl+H"),
                    MenuEntry.Item(stringResource(R.string.browser_downloads), { panel = BrowserPanel.DOWNLOADS }, icon = FluentIcons.Download, shortcut = "Ctrl+J"),
                    MenuEntry.Item(stringResource(R.string.edge_apps), { panel = BrowserPanel.APPS }, glyph = EdgeGlyph.APPS_GRID),
                    MenuEntry.Item(stringResource(R.string.edge_install_site), { startInstall() }, glyph = EdgeGlyph.APPS_GRID, enabled = web && installedHere == null, indent = true),
                    MenuEntry.Item(stringResource(R.string.edge_install_chrome), {
                        val i = Intent(Intent.ACTION_VIEW, Uri.parse(activeTab.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(Intent(i).setPackage("com.android.chrome")) }
                            .recoverCatching { context.startActivity(i) }
                    }, glyph = EdgeGlyph.APPS_GRID, enabled = web, indent = true),
                    MenuEntry.Divider,
                    MenuEntry.Item(stringResource(R.string.edge_print), { print() }, icon = FluentIcons.Print, shortcut = "Ctrl+P", enabled = web),
                    MenuEntry.Item(stringResource(R.string.edge_share), { share() }, icon = FluentIcons.Share, enabled = web),
                    MenuEntry.Item(stringResource(R.string.edge_find), { findOpen = true }, icon = FluentIcons.FindInPage, shortcut = "Ctrl+F", enabled = web),
                    MenuEntry.Item(stringResource(if (activeTab.desktopMode) R.string.edge_mobile_site else R.string.edge_desktop_site), { toggleDesktop() }, icon = FluentIcons.Language, enabled = web),
                    MenuEntry.Divider,
                    MenuEntry.Item(stringResource(R.string.browser_settings), { panel = BrowserPanel.SETTINGS }, icon = FluentIcons.Settings)
                ),
                colors = colors, width = minOf(310.dp, boxWidth - 16.dp), onDismiss = { menuOpen = false },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = topOffset - 4.dp, end = 8.dp)
            )
        }

        tabMenuFor?.let { t ->
            EdgeFlyoutHost(colors, { tabMenuFor = null }) {
                val idx = tabs.indexOfFirst { it.id == t.id }
                EdgeMenu(
                    entries = listOf(
                        MenuEntry.Item(stringResource(R.string.new_tab), { newTab() }, icon = FluentIcons.Add),
                        MenuEntry.Item(stringResource(R.string.edge_duplicate_tab), { newTab(t.url) }, icon = FluentIcons.Article, enabled = t.url != NEWTAB_URL),
                        MenuEntry.Item(stringResource(R.string.reload), { activeId = t.id; store.get(t.id)?.reload() }, icon = FluentIcons.Refresh, enabled = t.url != NEWTAB_URL),
                        MenuEntry.Divider,
                        MenuEntry.Item(stringResource(R.string.close_tab), { closeTabById(t.id) }, icon = FluentIcons.Close, shortcut = "Ctrl+W"),
                        MenuEntry.Item(stringResource(R.string.edge_close_others), { tabs.filter { it.id != t.id }.forEach { store.destroy(it.id) }; tabs = listOf(t); activeId = t.id; persist() }, enabled = tabs.size > 1),
                        MenuEntry.Item(stringResource(R.string.edge_close_right), { tabs.drop(idx + 1).forEach { store.destroy(it.id) }; tabs = tabs.take(idx + 1); if (tabs.none { it.id == activeId }) activeId = t.id; persist() }, enabled = idx in 0 until tabs.lastIndex),
                        MenuEntry.Divider,
                        MenuEntry.Item(stringResource(R.string.edge_add_all_favorites), {
                            val fresh = tabs.filter { UrlUtils.isWebUrl(it.url) && bookmarks.none { b -> b.url == it.url } }
                            bookmarks = bookmarks + fresh.map { Bookmark(title = it.title, url = it.url, faviconUrl = it.faviconUrl, faviconColor = it.faviconColor) }; persist()
                        }, icon = FluentIcons.StarBorder)
                    ),
                    colors = colors, width = minOf(270.dp, boxWidth - 16.dp), onDismiss = { tabMenuFor = null },
                    modifier = Modifier.align(Alignment.TopStart).padding(top = m.tabStripHeight, start = 8.dp)
                )
            }
        }

        candidate?.let { c ->
            EdgeFlyoutHost(colors, { candidate = null }) {
                EdgeInstallAppCard(c, colors, installBusy, onInstall = { confirmInstall(it) }, onCancel = { candidate = null },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = topOffset + 4.dp, end = 12.dp, start = 12.dp))
            }
        }

        customView?.let { v ->
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(factory = { (v.parent as? android.view.ViewGroup)?.removeView(v); v }, modifier = Modifier.fillMaxSize())
                EdgeIconButton(FluentIcons.Close, null, colors, 40.dp, 18.dp, Modifier.align(Alignment.TopEnd).padding(12.dp), tint = Color.White) { events.onHideCustomView() }
            }
        }
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.pointerInput(Unit) { detectTapGestures { onClick() } }

@Composable
private fun PanelHost(
    panel: BrowserPanel, bookmarks: List<Bookmark>, history: List<HistoryEntry>, downloads: List<DownloadItem>,
    apps: List<PwaApp>, pwaRepo: PwaRepository, settings: BrowserSettings, colors: EdgeColors, context: Context,
    onNavigate: (String) -> Unit, onBookmarks: (List<Bookmark>) -> Unit, onClearHistory: () -> Unit,
    onSettings: (BrowserSettings) -> Unit, downloader: DownloadHelper, onDownloads: (List<DownloadItem>) -> Unit,
    onApps: () -> Unit, onClose: () -> Unit
) {
    BrowserPanelView(
        panel = panel, bookmarks = bookmarks, history = history, downloads = downloads, apps = apps,
        appIcon = { pwaRepo.loadIcon(it) }, settings = settings, colors = colors,
        onNavigate = onNavigate,
        onBookmarkDelete = { b -> onBookmarks(bookmarks.filterNot { it.id == b.id }) },
        onClearHistory = onClearHistory, onSettingsChange = onSettings,
        onDownloadOpen = { downloader.open(it.downloadManagerId) },
        onDownloadRemove = { d -> downloader.remove(d.downloadManagerId); onDownloads(downloads.filterNot { it.id == d.id }) },
        onAppOpen = { WebAppLauncher.openPwaFromContext(context, it.id) },
        onAppPin = {
            val r = PwaInstaller.pin(context, it)
            Toast.makeText(context, context.getString(if (r == PwaInstaller.Result.PIN_REQUESTED) R.string.edge_installed_pin else R.string.edge_pin_unsupported), Toast.LENGTH_LONG).show()
        },
        onAppUninstall = { WebAppLauncher.uninstallPwa(context, it.id); onApps() },
        onClose = onClose
    )
}
