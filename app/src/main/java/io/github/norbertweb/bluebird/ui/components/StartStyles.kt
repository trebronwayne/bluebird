package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.AppInfo
import io.github.norbertweb.bluebird.LauncherUiState
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.localizedAppName
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors

// ─────────────────────────────────────────────────────────────────────────────
// The two extra Start layouts (Settings → Personalization → Start). Classic stays in StartMenu.kt.
//   SCROLL  one scrolling page: Pinned, Recommended, All (Grid / Category / List)
//   CARDS   no outer panel: search, Pinned and Recommended float as separate cards
// Sizes are Windows 11 effective pixels read off a 125% scale screenshot (1 epx = 1 dp).
// ─────────────────────────────────────────────────────────────────────────────

enum class StartStyle(val label: String) { CLASSIC("Classic"), SCROLL("All in one"), CARDS("Floating cards") }
enum class StartAllView(val label: String) { GRID("Grid"), CATEGORY("Category"), LIST("List") }

object StartLayoutPrefs {
    var version by mutableStateOf(0)
        private set

    private fun prefs(c: Context) = c.getSharedPreferences("start_style", Context.MODE_PRIVATE)

    fun style(c: Context) = prefs(c).getString("style", null)
        .let { s -> StartStyle.entries.firstOrNull { it.name == s } ?: StartStyle.CLASSIC }

    fun allView(c: Context) = prefs(c).getString("allView", null)
        .let { s -> StartAllView.entries.firstOrNull { it.name == s } ?: StartAllView.GRID }

    fun setStyle(c: Context, v: StartStyle) { prefs(c).edit().putString("style", v.name).apply(); version++ }
    fun setAllView(c: Context, v: StartAllView) { prefs(c).edit().putString("allView", v.name).apply(); version++ }
}

/** One launchable thing: an installed app, a BPK app or a built-in Bluebird app. */
private class StartEntry(
    val key: String,
    val name: String,
    val app: AppInfo?,
    val iconRes: Int?,
    val category: String,
    val open: () -> Unit,
    val pinned: Boolean,
    val togglePin: () -> Unit
)

private class Block(val key: String, val height: Dp, val content: @Composable () -> Unit)

@Composable
private fun textColor() = if (LocalIsDarkTheme.current) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

private const val CAT_PRODUCTIVITY = "Productivity"
private const val CAT_TOOLS = "Utilities & Tools"
private const val CAT_ENTERTAINMENT = "Entertainment"
private const val CAT_CREATIVITY = "Creativity"
private const val CAT_SOCIAL = "Social"
private const val CAT_OTHER = "Other"
private val categoryOrder =
    listOf(CAT_PRODUCTIVITY, CAT_TOOLS, CAT_ENTERTAINMENT, CAT_CREATIVITY, CAT_SOCIAL, CAT_OTHER)

/** Android only knows a category for apps that declare one, so common package words fill the gap. */
private fun categoryOf(context: Context, pkg: String): String {
    val declared = runCatching { context.packageManager.getApplicationInfo(pkg, 0).category }
        .getOrDefault(ApplicationInfo.CATEGORY_UNDEFINED)
    when (declared) {
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> return CAT_PRODUCTIVITY
        ApplicationInfo.CATEGORY_GAME, ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> return CAT_ENTERTAINMENT
        ApplicationInfo.CATEGORY_IMAGE -> return CAT_CREATIVITY
        ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_NEWS -> return CAT_SOCIAL
        ApplicationInfo.CATEGORY_MAPS -> return CAT_TOOLS
    }
    val p = pkg.lowercase()
    fun has(vararg words: String) = words.any { it in p }
    return when {
        has("camera", "gallery", "photo", "paint", "draw", "editor.video") -> CAT_CREATIVITY
        has("whatsapp", "telegram", "messag", "facebook", "instagram", "twitter", "snapchat") -> CAT_SOCIAL
        has("music", "video", "player", "youtube", "netflix", "spotify", "game", "tiktok") -> CAT_ENTERTAINMENT
        has("office", "docs", "sheets", "mail", "gm", "calendar", "note", "drive") -> CAT_PRODUCTIVITY
        has("setting", "calc", "clock", "file", "browser", "chrome", "vending", "tool") -> CAT_TOOLS
        else -> CAT_OTHER
    }
}

private fun builtInCategory(name: String) = when (name) {
    "Notebook", "Calendar", "Text Editor" -> CAT_PRODUCTIVITY
    "Media Player" -> CAT_ENTERTAINMENT
    "Image Viewer" -> CAT_CREATIVITY
    else -> CAT_TOOLS
}

/** Every app plus what is pinned, in the same order Classic Start uses for Pinned. */
@Composable
private fun rememberEntries(uiState: LauncherUiState, viewModel: LauncherViewModel): Pair<List<StartEntry>, List<StartEntry>> {
    val context = LocalContext.current
    var pinVersion by remember { mutableStateOf(0) }
    return remember(uiState.installedApps, uiState.installedBpkApps, uiState.pinnedBpkStartIds, pinVersion) {
        val pinnedPackages = getPinnedInstalledStartPackages(context)
        val pinnedNames = getPinnedBuiltInAppNames(context)

        val apps = (uiState.installedApps + uiState.installedBpkApps.map { viewModel.bpkAppInfo(it) })
            .distinctBy { it.packageName }
            .map { app ->
                val bpkId = app.packageName.takeIf { it.startsWith("bpk:") }?.removePrefix("bpk:")
                val pinned = if (bpkId != null) bpkId in uiState.pinnedBpkStartIds else app.packageName in pinnedPackages
                StartEntry(
                    key = app.packageName, name = app.name, app = app, iconRes = null,
                    category = if (bpkId != null) CAT_OTHER else categoryOf(context, app.packageName),
                    open = { viewModel.openApp(context, app) },
                    pinned = pinned,
                    togglePin = {
                        when {
                            bpkId != null && pinned -> viewModel.unpinBpkFromStart(bpkId)
                            bpkId != null -> viewModel.pinBpkToStart(bpkId)
                            pinned -> unpinInstalledAppFromStart(context, app.packageName)
                            else -> pinInstalledAppToStart(context, app.packageName)
                        }
                        pinVersion++
                    }
                )
            }
        val builtIns = builtInApps.map { (name, _, screen) ->
            val pinned = name in pinnedNames
            StartEntry(
                key = "builtin:$name", name = name, app = null, iconRes = appIconRes(screen),
                category = builtInCategory(name),
                open = { viewModel.openWindow(screen) },
                pinned = pinned,
                togglePin = {
                    if (pinned) unpinBuiltInApp(context, name) else pinBuiltInApp(context, name)
                    pinVersion++
                }
            )
        }
        val all = (apps + builtIns).sortedBy { it.name.lowercase() }
        all to (apps.filter { it.pinned } + builtIns.filter { it.pinned })
    }
}

@Composable
private fun EntryIcon(e: StartEntry, size: Dp) {
    if (e.iconRes != null) {
        PngIcon(res = e.iconRes, contentDescription = e.name, modifier = Modifier.size(size))
    } else {
        val bmp = e.app?.let { rememberAppIconBitmap(it) }
        if (bmp != null) Image(bitmap = bmp, contentDescription = e.name, modifier = Modifier.size(size))
        else Box(Modifier.size(size)) {
            androidx.compose.material3.Icon(FluentIcon.Apps, e.name, tint = textColor(), modifier = Modifier.fillMaxSize())
        }
    }
}

/** Tap opens, long-press shows the menu. [asRow] is the List view. */
@Composable
private fun EntryTile(e: StartEntry, viewModel: LauncherViewModel, asRow: Boolean, modifier: Modifier = Modifier) {
    var menu by remember { mutableStateOf(false) }
    val color = textColor()
    val label = localizedAppName(e.name)
    val touch = modifier
        .clip(RoundedCornerShape(4.dp))
        .pointerInput(e.key, e.pinned) { detectTapGestures(onTap = { e.open() }, onLongPress = { menu = true }) }
    Box {
        if (asRow) {
            Row(touch.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                EntryIcon(e, 24.dp)
                Text(label, color = color, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
            }
        } else {
            Column(touch.fillMaxWidth().padding(top = 8.dp, start = 2.dp, end = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                EntryIcon(e, 32.dp)
                Spacer(Modifier.height(4.dp))
                Text(label, color = color, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
            }
        }
        BluebirdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            BluebirdMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { menu = false; e.open() })
            BluebirdMenuItem(
                text = { Text(stringResource(if (e.pinned) R.string.unpin_from_start else R.string.pin_to_start)) },
                onClick = { menu = false; e.togglePin() }
            )
            val app = e.app
            if (app != null) {
                BluebirdMenuItem(text = { Text(ui("Pin to taskbar")) }, onClick = { menu = false; viewModel.pinAppToTaskbar(app) })
                AppSystemMenuItems(app.packageName, onDismiss = { menu = false })
            }
        }
    }
}

private fun sectionBlock(key: String, title: String, trailing: (@Composable () -> Unit)? = null) = Block(key, 48.dp) {
    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = textColor(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(text, color = textColor(), fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(8.dp))
}

private fun gridBlocks(prefix: String, entries: List<StartEntry>, columns: Int, rowHeight: Dp, viewModel: LauncherViewModel) =
    entries.chunked(columns).mapIndexed { i, row ->
        Block("$prefix$i", rowHeight) {
            Row(Modifier.fillMaxSize()) {
                row.forEach { EntryTile(it, viewModel, asRow = false, modifier = Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

private fun recommendedBlocks(recent: List<RecentDisplay>, columns: Int, rowHeight: Dp, onRemove: (String) -> Unit) =
    recent.take(3 * columns).chunked(columns).mapIndexed { i, row ->
        Block("reco$i", rowHeight) {
            Row(Modifier.fillMaxSize()) {
                row.forEach { item ->
                    Windows11RecommendedItem(
                        item = item, isDark = LocalIsDarkTheme.current, onClick = item.open,
                        onRemove = { onRemove(item.key) }, modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

/** A 155 dp category tile: three large icons, and a fourth slot that holds up to four small ones. */
@Composable
private fun CategoryTile(name: String, apps: List<StartEntry>, onOpenCategory: () -> Unit) {
    val dark = LocalIsDarkTheme.current
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, maxHeight, 155.dp)
            val big = side * 0.206f       // 32 dp at full size
            val shape = RoundedCornerShape(8.dp)
            Column(
                Modifier
                    .size(side)
                    .clip(shape)
                    .background(Color.White.copy(alpha = if (dark) 0.05f else 0.35f))
                    .border(1.dp, if (dark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.06f), shape)
                    .padding(side * 0.1f)
            ) {
                for (r in 0..1) {
                    Row(Modifier.fillMaxWidth().weight(1f)) {
                        for (c in 0..1) {
                            val i = r * 2 + c
                            Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (i == 3 && apps.size > 4) {
                                    Column(Modifier.clickable(onClick = onOpenCategory), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        apps.drop(3).take(4).chunked(2).forEach { pair ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { pair.forEach { EntryIcon(it, big / 2) } }
                                        }
                                    }
                                } else apps.getOrNull(i)?.let { e ->
                                    Box(Modifier.clip(RoundedCornerShape(4.dp)).clickable { e.open() }.padding(2.dp)) { EntryIcon(e, big) }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(ui(name), color = textColor(), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable(onClick = onOpenCategory).padding(vertical = 6.dp))
    }
}

/**
 * The Windows 11 scroll indicator: a 2 dp rounded thumb, 3 dp from the edge, 45% black on light and
 * 55% white on dark. Every row has a fixed height, so its size and position are exact.
 */
private fun Modifier.win11Scrollbar(state: LazyListState, heights: List<Dp>, dark: Boolean): Modifier = drawWithContent {
    drawContent()
    val px = heights.map { it.roundToPx() }
    val total = px.sum().toFloat()
    val view = size.height
    if (total <= view) return@drawWithContent
    val scrolled = px.take(state.firstVisibleItemIndex).sum() + state.firstVisibleItemScrollOffset
    val inset = 16.dp.toPx()
    val track = view - inset * 2
    if (track <= 0f) return@drawWithContent
    val thumb = (track * view / total).coerceIn(minOf(32.dp.toPx(), track), track)
    val y = inset + (track - thumb) * (scrolled / (total - view)).coerceIn(0f, 1f)
    drawRoundRect(
        color = if (dark) Color(0x8BFFFFFF) else Color(0x72000000),
        topLeft = Offset(size.width - 5.dp.toPx(), y),
        size = Size(2.dp.toPx(), thumb),
        cornerRadius = CornerRadius(1.dp.toPx())
    )
}

@Composable
internal fun ModernStartMenu(
    style: StartStyle,
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val cards = style == StartStyle.CARDS
    var query by rememberSaveable { mutableStateOf("") }
    var showAllApps by rememberSaveable { mutableStateOf(false) }   // Cards: "All apps"
    var openCategory by rememberSaveable { mutableStateOf<String?>(null) }

    val (all, pinned) = rememberEntries(uiState, viewModel)
    var removed by remember { mutableStateOf(0) }
    val recent = rememberRecentDisplays(uiState, viewModel, context, removed)
    val viewVersion = StartLayoutPrefs.version
    val allView = remember(viewVersion) { StartLayoutPrefs.allView(context) }
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

    val panelShape = RoundedCornerShape(DS.cornerRadius)
    val panel = modifier.shellPanelSize()

    val search: @Composable () -> Unit = {
        Win11SearchBox(
            query = query, onQueryChange = { query = it },
            placeholder = stringResource(R.string.search_apps_settings_documents),
            isDark = isDark, accent = accent
        )
    }

    // [inCards] is false for the single panel; true when each section is its own card.
    val body: @Composable (Modifier, Boolean) -> Unit = { bodyModifier, inCards ->
        BoxWithConstraints(bodyModifier) {
            val narrow = maxWidth < 500.dp
            val columns = ((maxWidth - 24.dp) / (if (narrow) 76.dp else 96.dp)).toInt().coerceIn(3, 8)
            val side = if (narrow) 8.dp else ((maxWidth - 96.dp * columns) / 2).coerceIn(12.dp, 48.dp)
            val rowHeight = 84.dp * fontScale
            val recoHeight = 52.dp * fontScale
            val recoColumns = if (narrow) 1 else 2
            val onRemove: (String) -> Unit = { RecentAppsStore.remove(context, it); removed++ }

            val pinnedTitle = stringResource(R.string.pinned)
            val recoTitle = stringResource(R.string.recommended)
            val allTitle = stringResource(R.string.all_apps)
            val back = stringResource(R.string.setup_back)
            val empty = stringResource(R.string.no_recent_activities_detected)
            val pinHint = stringResource(R.string.long_press_an_app_and_choose_add_to)

            fun emptyBlock(key: String, text: String) = Block(key, 56.dp * fontScale) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text, color = textColor().copy(alpha = 0.6f), fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }

            val pinnedTrailing: (@Composable () -> Unit)? = if (inCards) ({ LinkText(ui("All apps") + "  ›") { showAllApps = true } }) else null
            val pinnedBlocks = listOf(sectionBlock("pinnedHead", pinnedTitle, pinnedTrailing)) +
                if (pinned.isEmpty()) listOf(emptyBlock("pinnedEmpty", pinHint))
                else gridBlocks("pin", pinned, columns, rowHeight, viewModel)
            val recoBlocks = listOf(sectionBlock("recoHead", recoTitle)) +
                if (recent.isEmpty()) listOf(emptyBlock("recoEmpty", empty))
                else recommendedBlocks(recent, recoColumns, recoHeight, onRemove)

            val viewPicker: @Composable () -> Unit = {
                var open by remember { mutableStateOf(false) }
                Box {
                    LinkText(ui("View") + ": " + ui(allView.label) + "  ⌄") { open = true }
                    BluebirdDropdownMenu(expanded = open, onDismissRequest = { open = false }, anchorToParent = true) {
                        StartAllView.entries.forEach { v ->
                            BluebirdMenuItem(text = { Text(ui(v.label)) }, onClick = { open = false; StartLayoutPrefs.setAllView(context, v) })
                        }
                    }
                }
            }

            fun allBlocks(): List<Block> {
                val head = sectionBlock("allHead", allTitle, viewPicker)
                return listOf(head) + when (allView) {
                    StartAllView.GRID -> gridBlocks("all", all, columns, rowHeight, viewModel)
                    StartAllView.LIST -> all.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' }.flatMap { (letter, group) ->
                        listOf(sectionBlock("letter$letter", letter.toString())) + group.map { e ->
                            Block("row:${e.key}", 40.dp * fontScale) { EntryTile(e, viewModel, asRow = true) }
                        }
                    }
                    StartAllView.CATEGORY -> {
                        val tileColumns = ((maxWidth - side * 2) / 150.dp).toInt().coerceIn(2, 4)
                        val byCategory = all.groupBy { it.category }
                        categoryOrder.filter { it in byCategory }.chunked(tileColumns).mapIndexed { i, row ->
                            Block("cat$i", 196.dp) {
                                Row(Modifier.fillMaxSize()) {
                                    row.forEach { name ->
                                        Box(Modifier.weight(1f)) { CategoryTile(name, byCategory.getValue(name)) { openCategory = name } }
                                    }
                                    repeat(tileColumns - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }
            }

            fun backHead(title: String, onBack: () -> Unit) = sectionBlock("backHead", title) { LinkText("‹  $back", onBack) }
            val category = openCategory
            val single: List<Block>? = when {
                category != null -> listOf(backHead(ui(category)) { openCategory = null }) +
                    gridBlocks("folder", all.filter { it.category == category }, columns, rowHeight, viewModel)
                inCards && showAllApps -> listOf(backHead(allTitle) { showAllApps = false }) + allBlocks().drop(1)
                else -> null
            }

            val listState = rememberLazyListState()
            LaunchedEffect(openCategory, showAllApps) { listState.scrollToItem(0) }

            if (!inCards) {
                val blocks = single ?: (pinnedBlocks + recoBlocks + allBlocks())
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().win11Scrollbar(listState, blocks.map { it.height }, isDark),
                    contentPadding = PaddingValues(horizontal = side)
                ) {
                    items(blocks.size, key = { blocks[it].key }) { i ->
                        Box(Modifier.fillMaxWidth().height(blocks[i].height)) { blocks[i].content() }
                    }
                }
            } else {
                // No scroll bar here: the cards just slide under the pinned search box.
                val groups = if (single != null) listOf(single) else listOf(pinnedBlocks, recoBlocks)
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // All apps and folders can be long, so they get one full-height card with its own lazy list.
                    if (single != null) item(key = "single") {
                        StartCard(hazeState, accent, isDark, Modifier.fillParentMaxSize()) {
                            LazyColumn(contentPadding = PaddingValues(horizontal = side, vertical = 8.dp)) {
                                items(single.size, key = { single[it].key }) { i ->
                                    Box(Modifier.fillMaxWidth().height(single[i].height)) { single[i].content() }
                                }
                            }
                        }
                    } else items(groups.size, key = { "card$it" }) { g ->
                        StartCard(hazeState, accent, isDark) {
                            Column(Modifier.padding(horizontal = side, vertical = 8.dp)) {
                                groups[g].forEach { b -> Box(Modifier.fillMaxWidth().height(b.height)) { b.content() } }
                            }
                        }
                    }
                }
            }
        }
    }

    val searching = query.isNotBlank()
    val results: @Composable () -> Unit = {
        SearchResultsView(
            query = query, uiState = uiState, viewModel = viewModel, isDark = isDark,
            onClearSearch = { query = "" }, context = context,
            layoutPrefs = LayoutPreferences(mode = LayoutMode.COMPACT_GRID, columns = 5, iconSize = 40, showLabels = true)
        )
    }
    val footer: @Composable () -> Unit = {
        Windows11StartFooter(uiState, viewModel, isDark, textColor(), RoundedCornerShape(6.dp))
    }

    if (!cards) {
        Column(panel.shellPanel(hazeState, accent, isDark, panelShape)) {
            Win11SearchHeader(isDark = isDark) { search() }
            val area = Modifier.fillMaxWidth().weight(1f)
            if (searching) Box(area.padding(16.dp)) { results() } else body(area, false)
            footer()
        }
    } else {
        // Tapping a gap between the cards closes Start, like tapping the desktop.
        Column(
            panel.pointerInput(Unit) { detectTapGestures { viewModel.toggleStartMenu() } },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StartCard(hazeState, accent, isDark) { Box(Modifier.padding(8.dp)) { search() } }
            val area = Modifier.fillMaxWidth().weight(1f)
            if (searching) StartCard(hazeState, accent, isDark, area) { Box(Modifier.padding(16.dp)) { results() } }
            else body(area, true)
            StartCard(hazeState, accent, isDark) { footer() }
        }
    }
}

@Composable
private fun StartCard(
    hazeState: dev.chrisbanes.haze.HazeState,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .shellPanel(hazeState, accent, isDark, RoundedCornerShape(DS.cornerRadius))
            .pointerInput(Unit) { detectTapGestures { /* keep taps on the card */ } }
    ) { content() }
}
