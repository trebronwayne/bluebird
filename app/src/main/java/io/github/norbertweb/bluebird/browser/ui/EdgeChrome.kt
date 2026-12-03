@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.norbertweb.bluebird.browser.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import io.github.norbertweb.bluebird.R
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.browser.model.Bookmark
import io.github.norbertweb.bluebird.browser.model.BrowserTab
import io.github.norbertweb.bluebird.browser.model.NEWTAB_URL
import io.github.norbertweb.bluebird.browser.pwa.PwaCandidate
import io.github.norbertweb.bluebird.browser.ui.components.*
import io.github.norbertweb.bluebird.browser.ui.theme.EdgeColors
import io.github.norbertweb.bluebird.browser.ui.theme.EdgeMetrics
import io.github.norbertweb.bluebird.browser.ui.theme.EdgeSize
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily

// ───────────────────────────── Tab strip ─────────────────────────────

@Composable
fun EdgeTabStrip(
    tabs: List<BrowserTab>,
    activeId: String,
    colors: EdgeColors,
    metrics: EdgeMetrics,
    onSelect: (String) -> Unit,
    onClose: (BrowserTab) -> Unit,
    onNew: () -> Unit,
    onLongPress: (BrowserTab) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier.fillMaxWidth().height(metrics.tabStripHeight).background(colors.frame)) {
        val newBtn = 34.dp
        val available = maxWidth - newBtn - 12.dp
        val minTab = 44.dp
        val tabWidth = (available / tabs.size.coerceAtLeast(1)).coerceIn(minTab, 240.dp)
        val scroll = rememberScrollState()
        Row(Modifier.fillMaxSize().padding(start = 6.dp), verticalAlignment = Alignment.Bottom) {
            Row(Modifier.horizontalScroll(scroll), verticalAlignment = Alignment.Bottom) {
                tabs.forEach { tab ->
                    EdgeTab(tab, tab.id == activeId, tabWidth, colors, metrics,
                        onClick = { onSelect(tab.id) }, onClose = { onClose(tab) }, onLongPress = { onLongPress(tab) })
                }
            }
            Box(Modifier.height(metrics.tabStripHeight), contentAlignment = Alignment.Center) {
                EdgeIconButton(FluentIcons.Add, stringResource(R.string.new_tab), colors, newBtn, 16.dp, onClick = onNew)
            }
        }
    }
}

@Composable
private fun EdgeTab(
    tab: BrowserTab, active: Boolean, width: Dp, colors: EdgeColors, metrics: EdgeMetrics,
    onClick: () -> Unit, onClose: () -> Unit, onLongPress: () -> Unit
) {
    val shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
    val narrow = width < 80.dp
    Box(Modifier.padding(end = 2.dp, top = 6.dp).width(width - 2.dp).height(metrics.tabHeight)) {
        Row(
            Modifier.fillMaxSize().clip(shape)
                .background(if (active) colors.tabActive else Color.Transparent, shape)
                .combinedClickable(onClick = onClick, onLongClick = onLongPress)
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (tab.isLoading) CircularProgressIndicator(Modifier.size(14.dp), color = colors.accent, strokeWidth = 2.dp)
            else if (tab.url == NEWTAB_URL) FluentIcon(FluentIcons.Language, null, tint = colors.icon, modifier = Modifier.size(16.dp))
            else SiteIcon(tab.faviconUrl, tab.title, tab.faviconColor, 16.dp)
            if (!narrow || active) {
                Spacer(Modifier.width(8.dp))
                EdgeText(tab.title.ifBlank { stringResource(R.string.new_tab) }, if (active) colors.text else colors.textSecondary, Modifier.weight(1f), 12.sp)
            } else Spacer(Modifier.weight(1f))
            if (!narrow || active) EdgeButton(22.dp, onClose) {
                FluentIcon(FluentIcons.Close, stringResource(R.string.close_tab), tint = colors.icon, modifier = Modifier.size(12.dp))
            }
        }
    }
}

// ───────────────────────────── Toolbar ─────────────────────────────

@Composable
fun EdgeToolbar(
    tab: BrowserTab,
    address: String,
    colors: EdgeColors,
    metrics: EdgeMetrics,
    size: EdgeSize,
    isBookmarked: Boolean,
    appAvailable: Boolean,
    onAddressChange: (String) -> Unit,
    onGo: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onHome: () -> Unit,
    onToggleBookmark: () -> Unit,
    onInstallApp: () -> Unit,
    onFavorites: () -> Unit,
    onDownloads: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWeb = tab.url.startsWith("http", true)
    Box(modifier.fillMaxWidth().height(metrics.toolbarHeight).background(colors.toolbar)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            EdgeIconButton(FluentIcons.ArrowBack, stringResource(R.string.setup_back), colors, metrics.button, metrics.icon, enabled = tab.canGoBack, onClick = onBack)
            if (size != EdgeSize.COMPACT) EdgeIconButton(FluentIcons.ArrowForward, stringResource(R.string.forward), colors, metrics.button, metrics.icon, enabled = tab.canGoForward, onClick = onForward)
            EdgeIconButton(if (tab.isLoading) FluentIcons.Close else FluentIcons.Refresh, stringResource(R.string.reload), colors, metrics.button, metrics.icon, onClick = onReload)
            if (size == EdgeSize.EXPANDED) EdgeButton(metrics.button, onHome) { EdgeGlyphIcon(EdgeGlyph.HOME, colors.icon, metrics.icon) }
            Spacer(Modifier.width(4.dp))
            EdgeOmnibox(
                value = address, onValueChange = onAddressChange,
                placeholder = stringResource(R.string.search_or_enter_web_address),
                colors = colors, height = metrics.omniboxHeight,
                secure = tab.url.startsWith("https://", true), showSiteGlyph = isWeb,
                modifier = Modifier.weight(1f), onGo = onGo, onFocusChange = onFocusChange
            ) {
                if (appAvailable) EdgeButton(metrics.omniboxHeight - 6.dp, onInstallApp) { EdgeGlyphIcon(EdgeGlyph.APPS_GRID, colors.accent, 16.dp) }
                if (isWeb) EdgeButton(metrics.omniboxHeight - 6.dp, onToggleBookmark) {
                    FluentIcon(if (isBookmarked) FluentIcons.Star else FluentIcons.StarBorder, stringResource(R.string.bookmark),
                        tint = if (isBookmarked) colors.accent else colors.icon, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(4.dp))
            if (size != EdgeSize.COMPACT) EdgeIconButton(FluentIcons.BookmarkBorder, stringResource(R.string.browser_bookmarks), colors, metrics.button, metrics.icon, onClick = onFavorites)
            if (size == EdgeSize.EXPANDED) EdgeIconButton(FluentIcons.Download, stringResource(R.string.browser_downloads), colors, metrics.button, metrics.icon, onClick = onDownloads)
            EdgeButton(metrics.button, onMenu) { EdgeGlyphIcon(EdgeGlyph.DOTS_HORIZONTAL, colors.icon, metrics.icon + 2.dp) }
        }
        if (tab.isLoading) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(tab.loadProgress.coerceIn(.04f, 1f)).height(2.dp).background(colors.accent))
    }
}

@Composable
fun EdgeFavoritesBar(
    bookmarks: List<Bookmark>, colors: EdgeColors, metrics: EdgeMetrics, onOpen: (String) -> Unit, modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().height(metrics.favoritesHeight).background(colors.toolbar)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bookmarks.take(30).forEach { b ->
            Row(
                Modifier.height(metrics.favoritesHeight - 6.dp).clip(RoundedCornerShape(6.dp)).clickable { onOpen(b.url) }
                    .padding(horizontal = 8.dp).widthIn(max = 180.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SiteIcon(b.faviconUrl, b.title, b.faviconColor, 16.dp)
                Spacer(Modifier.width(6.dp))
                EdgeText(b.title.ifBlank { b.url }, colors.text, size = 12.sp)
            }
        }
    }
}

// ───────────────────────────── Menus ─────────────────────────────

sealed interface MenuEntry {
    data class Item(
        val label: String, val onClick: () -> Unit,
        val icon: ImageVector? = null, val glyph: EdgeGlyph? = null,
        val shortcut: String? = null, val enabled: Boolean = true, val indent: Boolean = false
    ) : MenuEntry
    data object Divider : MenuEntry
    data class Zoom(val percent: Int, val onMinus: () -> Unit, val onPlus: () -> Unit) : MenuEntry
}

/** Full-window click-away layer + a flyout card anchored to a corner. */
@Composable
fun EdgeFlyoutHost(
    colors: EdgeColors,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onDismiss() } }, content = content)
}

@Composable
fun EdgeMenu(
    entries: List<MenuEntry>, colors: EdgeColors, width: Dp, onDismiss: () -> Unit, modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier.width(width).shadow(12.dp, shape).clip(shape).background(colors.flyout, shape)
            .border(1.dp, colors.flyoutBorder, shape)
            .pointerInput(Unit) { detectTapGestures { } }          // swallow taps so the card itself doesn't dismiss
            .verticalScroll(rememberScrollState()).padding(vertical = 6.dp)
    ) {
        entries.forEach { e ->
            when (e) {
                is MenuEntry.Divider -> Box(Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 8.dp).height(1.dp).background(colors.divider))
                is MenuEntry.Zoom -> Row(Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon(FluentIcons.ZoomIn, null, tint = colors.icon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(12.dp))
                    EdgeText(stringResource(R.string.edge_zoom), colors.text, Modifier.weight(1f), 13.sp)
                    EdgeButton(30.dp, e.onMinus) { FluentIcon(FluentIcons.Remove, null, tint = colors.icon, modifier = Modifier.size(14.dp)) }
                    EdgeText("${e.percent}%", colors.text, Modifier.width(46.dp), 13.sp)
                    EdgeButton(30.dp, e.onPlus) { FluentIcon(FluentIcons.Add, null, tint = colors.icon, modifier = Modifier.size(14.dp)) }
                }
                is MenuEntry.Item -> Row(
                    Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 4.dp).clip(RoundedCornerShape(5.dp))
                        .clickable(enabled = e.enabled) { onDismiss(); e.onClick() }
                        .padding(start = if (e.indent) 40.dp else 8.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tint = if (e.enabled) colors.icon else colors.icon.copy(alpha = .35f)
                    if (!e.indent) Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                        when {
                            e.icon != null -> FluentIcon(e.icon, null, tint = tint, modifier = Modifier.size(18.dp))
                            e.glyph != null -> EdgeGlyphIcon(e.glyph, tint, 18.dp)
                        }
                    }
                    Spacer(Modifier.width(if (e.indent) 0.dp else 12.dp))
                    EdgeText(e.label, if (e.enabled) colors.text else colors.textSecondary, Modifier.weight(1f), 13.sp)
                    e.shortcut?.let { EdgeText(it, colors.textSecondary, size = 11.sp) }
                }
            }
        }
    }
}

// ───────────────────────────── Find bar ─────────────────────────────

@Composable
fun EdgeFindBar(
    query: String, onQuery: (String) -> Unit, matchLabel: String, colors: EdgeColors,
    onNext: () -> Unit, onPrev: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        modifier.shadow(10.dp, shape).clip(shape).background(colors.flyout, shape).border(1.dp, colors.flyoutBorder, shape).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = query, onValueChange = onQuery, singleLine = true,
            textStyle = TextStyle(color = colors.text, fontSize = 13.sp, fontFamily = LocalBluebirdFontFamily.current),
            cursorBrush = SolidColor(colors.focusRing),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onNext() }),
            modifier = Modifier.width(150.dp).focusRequester(focus)
        )
        EdgeText(matchLabel, colors.textSecondary, Modifier.padding(horizontal = 8.dp), 12.sp)
        EdgeIconButton(FluentIcons.KeyboardArrowUp, null, colors, 30.dp, 16.dp, onClick = onPrev)
        EdgeIconButton(FluentIcons.KeyboardArrowDown, null, colors, 30.dp, 16.dp, onClick = onNext)
        EdgeIconButton(FluentIcons.Close, null, colors, 30.dp, 14.dp, onClick = onClose)
    }
}

// ───────────────────────────── Omnibox suggestions ─────────────────────────────

data class Suggestion(val title: String, val url: String, val faviconUrl: String?, val color: Long, val isSearch: Boolean = false)

@Composable
fun EdgeSuggestions(
    suggestions: List<Suggestion>, colors: EdgeColors, onPick: (Suggestion) -> Unit, modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    LazyColumn(
        modifier.shadow(12.dp, shape).clip(shape).background(colors.flyout, shape).border(1.dp, colors.flyoutBorder, shape)
            .heightIn(max = 340.dp).padding(vertical = 6.dp)
    ) {
        items(suggestions, key = { it.url + it.isSearch }) { s ->
            Row(Modifier.fillMaxWidth().height(40.dp).clickable { onPick(s) }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (s.isSearch) FluentIcon(FluentIcons.Search, null, tint = colors.icon, modifier = Modifier.size(16.dp))
                else SiteIcon(s.faviconUrl, s.title, s.color, 16.dp)
                Spacer(Modifier.width(12.dp))
                EdgeText(s.title, colors.text, Modifier.weight(1f, fill = false), 13.sp)
                if (!s.isSearch) {
                    Spacer(Modifier.width(8.dp))
                    EdgeText("— " + s.url.removePrefix("https://").removePrefix("http://").trimEnd('/'), colors.textSecondary, Modifier.weight(1f, fill = false), 12.sp)
                }
            }
        }
    }
}

// ───────────────────────────── Install-as-app dialog ─────────────────────────────

@Composable
fun EdgeInstallAppCard(
    candidate: PwaCandidate, colors: EdgeColors, busy: Boolean,
    onInstall: (String) -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    var name by remember(candidate.app.id) { mutableStateOf(candidate.app.name) }
    Column(
        modifier.width(340.dp).shadow(14.dp, shape).clip(shape).background(colors.flyout, shape).border(1.dp, colors.flyoutBorder, shape)
            .pointerInput(Unit) { detectTapGestures { } }.padding(20.dp)
    ) {
        EdgeText(stringResource(R.string.edge_install_title), colors.text, size = 16.sp, weight = FontWeight.SemiBold)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(
                bitmap = candidate.icon.asImageBitmap(), contentDescription = null,
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                BasicTextField(
                    value = name, onValueChange = { name = it.take(40) }, singleLine = true,
                    textStyle = TextStyle(color = colors.text, fontSize = 14.sp, fontFamily = LocalBluebirdFontFamily.current),
                    cursorBrush = SolidColor(colors.focusRing),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(colors.omnibox).border(1.dp, colors.omniboxBorder, RoundedCornerShape(4.dp)).padding(8.dp)
                )
                Spacer(Modifier.height(4.dp))
                EdgeText(candidate.app.origin.substringAfter("://"), colors.textSecondary, size = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        EdgeText(
            stringResource(if (candidate.installable) R.string.edge_install_body else R.string.edge_install_body_basic),
            colors.textSecondary, size = 12.sp, maxLines = 4
        )
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            Box(
                Modifier.height(34.dp).clip(RoundedCornerShape(5.dp)).background(colors.accent).clickable(enabled = !busy) { onInstall(name) }.padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) { EdgeText(stringResource(R.string.edge_install), colors.onAccent, size = 13.sp, weight = FontWeight.SemiBold) }
            Box(
                Modifier.height(34.dp).clip(RoundedCornerShape(5.dp)).border(1.dp, colors.omniboxBorder, RoundedCornerShape(5.dp)).clickable(onClick = onCancel).padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) { EdgeText(stringResource(R.string.edge_cancel), colors.text, size = 13.sp) }
        }
    }
}
