package io.github.norbertweb.bluebird.notebook

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.ui
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ============================================================================================
// NbPdfReader.kt — continuous-scroll PDF reader built on android.graphics.pdf.PdfRenderer.
//
// Reading only: PdfRenderer can't edit or search text, so the Notebook adds its own layer on top:
// bookmarks, a note for each page, and a note for the whole file, all stored in NbStore (never in
// the PDF itself, so the original file is never modified).
// ============================================================================================

private class NbPdfSession(uri: Uri, context: android.content.Context) : AutoCloseable {
    private val descriptor: ParcelFileDescriptor =
        requireNotNull(context.contentResolver.openFileDescriptor(uri, "r")) { "cannot open" }
    private val renderer = PdfRenderer(descriptor)
    val pageCount: Int get() = renderer.pageCount

    /** Rendered pages, shared by every NbPdfPage of this session. Sized in KB. */
    private val cache = object : LruCache<String, Bitmap>(max(8 * 1024, (Runtime.getRuntime().maxMemory() / 1024 / 6).toInt())) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun cached(index: Int, width: Int): Bitmap? = cache.get("$index@$width")

    /** page height / width for every page, read once on a background thread. */
    fun aspects(): List<Float> = synchronized(renderer) {
        List(renderer.pageCount) { i ->
            val p = renderer.openPage(i)
            try { p.height.toFloat() / max(1, p.width) } finally { p.close() }
        }
    }

    fun render(index: Int, width: Int): Bitmap = synchronized(renderer) {
        cache.get("$index@$width")?.let { return it }
        val page = renderer.openPage(index)
        try {
            val w = max(240, width)
            val h = max(1, (w.toFloat() * page.height / max(1, page.width)).roundToInt())
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            cache.put("$index@$width", bmp)
            bmp
        } catch (oom: OutOfMemoryError) {
            cache.evictAll() // free everything we hold, then let the caller show a blank page instead of crashing
            throw oom
        } finally {
            page.close()
        }
    }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { descriptor.close() }
        cache.evictAll()
    }
}

private enum class PdfPanel(val label: String) { PAGES("Pages"), BOOKMARKS("Bookmarks"), NOTES("Notes") }

private val InvertMatrix = ColorMatrix(
    floatArrayOf(
        -0.9f, 0f, 0f, 0f, 240f,
        0f, -0.9f, 0f, 0f, 240f,
        0f, 0f, -0.9f, 0f, 240f,
        0f, 0f, 0f, 1f, 0f,
    )
)

@Composable
internal fun NbPdfReader(fileId: String, onBack: () -> Unit) {
    val c = LocalNb.current
    val compact = LocalNbCompact.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val item = NbStore.fileById(fileId)

    if (item == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val session = remember(fileId) {
        runCatching { NbPdfSession(Uri.parse(item.uriString), context) }.getOrNull()
    }
    DisposableEffect(session) { onDispose { session?.close() } }
    LaunchedEffect(fileId) { NbStore.markOpened(fileId) }

    if (session == null) {
        Column(Modifier.fillMaxSize().background(c.base)) {
            NbReaderBar(item.name, onBack) {}
            NbEmptyState(
                icon = NbIcons.Doc, title = ui("Couldn't open this PDF"),
                subtitle = ui("The file may have been moved, deleted or is not a valid PDF."),
                modifier = Modifier.weight(1f),
                action = { NbButton(ui("Remove from library"), { NbStore.trashFile(fileId); onBack() }) },
            )
        }
        return
    }

    val pageCount = session.pageCount
    val aspects by produceState(emptyList<Float>(), session) {
        value = withContext(Dispatchers.IO) { runCatching { session.aspects() }.getOrDefault(emptyList()) }
    }
    LaunchedEffect(pageCount) {
        if (item.pageCount != pageCount) NbStore.updateFile(fileId) { it.copy(pageCount = pageCount) }
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = item.lastPage.coerceIn(0, max(0, pageCount - 1)))
    var zoom by remember { mutableFloatStateOf(1f) }
    var night by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<PdfPanel?>(null) }
    var tab by remember { mutableStateOf(PdfPanel.PAGES) }
    var showGoTo by remember { mutableStateOf(false) }

    val currentPage by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) listState.firstVisibleItemIndex
            else visible.maxByOrNull {
                min(it.offset + it.size, info.viewportEndOffset) - max(it.offset, info.viewportStartOffset)
            }?.index ?: 0
        }
    }

    // Remember where the reader stopped.
    LaunchedEffect(currentPage) {
        delay(700)
        if (NbStore.fileById(fileId)?.lastPage != currentPage) NbStore.updateFile(fileId) { it.copy(lastPage = currentPage) }
    }

    fun goTo(page: Int) {
        val target = page.coerceIn(0, max(0, pageCount - 1))
        scope.launch {
            // Animating across hundreds of pages is slow and wasteful: jump when it is far away.
            if (kotlin.math.abs(target - listState.firstVisibleItemIndex) > 25) listState.scrollToItem(target)
            else listState.animateScrollToItem(target)
        }
    }

    val bookmarked = currentPage in item.bookmarks
    BackHandler(enabled = panel != null) { panel = null }

    Box(Modifier.fillMaxSize().background(c.base)) {
        Column(Modifier.fillMaxSize()) {
            NbReaderBar(item.name, onBack) {
                NbText(
                    "${currentPage + 1} / $pageCount",
                    Modifier.clip(NbShapes.Control).clickable { showGoTo = true }.padding(horizontal = 10.dp, vertical = 8.dp),
                    size = NbType.Caption, color = c.text2, maxLines = 1,
                )
                NbIconButton(NbIcons.ZoomOut, ui("Zoom out"), { zoom = (zoom / 1.25f).coerceIn(1f, 4f) }, enabled = zoom > 1.01f)
                NbIconButton(NbIcons.ZoomIn, ui("Zoom in"), { zoom = (zoom * 1.25f).coerceIn(1f, 4f) }, enabled = zoom < 3.99f)
                if (!compact) NbIconButton(NbIcons.FitWidth, ui("Fit to width"), { zoom = 1f })
                NbIconButton(NbIcons.Moon, ui("Night mode"), { night = !night }, active = night)
                NbIconButton(
                    NbIcons.Bookmark, if (bookmarked) ui("Remove bookmark") else ui("Bookmark this page"),
                    {
                        NbStore.updateFile(fileId) {
                            it.copy(bookmarks = if (bookmarked) it.bookmarks - currentPage else (it.bookmarks + currentPage).distinct().sorted())
                        }
                    },
                    active = bookmarked,
                )
                NbIconButton(
                    NbIcons.Sidebar, ui("Pages, bookmarks and notes"),
                    { panel = if (panel == null) tab else null }, active = panel != null,
                )
            }

            Row(Modifier.weight(1f).fillMaxWidth()) {
                // ── pages ─────────────────────────────────────────────────
                BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().background(if (night) Color(0xFF121212) else c.base)) {
                    val viewport = maxWidth
                    val pageWidth: Dp = (viewport - 24.dp) * zoom
                    val hScroll = rememberScrollState()
                    Box(
                        Modifier
                            .fillMaxSize()
                            // Two-finger pinch zoom. Single-finger drags are left alone so the list still scrolls.
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                    do {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.changes.size >= 2) {
                                            val change = event.calculateZoom()
                                            if (change != 1f) {
                                                zoom = (zoom * change).coerceIn(1f, 4f)
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            .horizontalScroll(hScroll),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.width(pageWidth + 24.dp).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            itemsIndexed(List(pageCount) { it }, key = { _, p -> p }) { _, p ->
                                NbPdfPage(session, p, pageWidth, aspects.getOrNull(p) ?: 1.414f, night, hasNote = item.pageNotes.any { it.page == p })
                            }
                        }
                    }
                }

                // ── side panel (wide) ─────────────────────────────────────
                if (panel != null && !compact) {
                    Box(Modifier.width(1.dp).fillMaxHeight().background(c.divider))
                    Box(Modifier.width(320.dp).fillMaxHeight().background(c.pane)) {
                        NbPdfPanel(item, session, aspects, currentPage, tab, { tab = it; panel = it }, ::goTo)
                    }
                }
            }
        }

        // ── side panel (compact = bottom sheet) ───────────────────────────
        if (panel != null && compact) {
            Box(Modifier.fillMaxSize().background(c.scrim).clickable { panel = null })
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.62f)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).background(c.pane)
                    .border(1.dp, c.flyoutStroke, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    .clickable(enabled = false) {},
            ) {
                NbPdfPanel(item, session, aspects, currentPage, tab, { tab = it; panel = it }, { goTo(it); panel = null })
            }
        }

        if (showGoTo) {
            var text by remember { mutableStateOf((currentPage + 1).toString()) }
            val target = text.toIntOrNull()
            NbDialog(
                title = ui("Go to page"), onDismiss = { showGoTo = false },
                confirmText = ui("Go"), confirmEnabled = target != null && target in 1..pageCount,
                onConfirm = { goTo((target ?: 1) - 1); showGoTo = false },
            ) {
                NbText(ui("Enter a page from 1 to") + " $pageCount", color = c.text2)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().clip(NbShapes.Control).background(c.controlFill)
                        .border(1.dp, c.controlStroke, NbShapes.Control).padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    BasicTextField(
                        value = text, onValueChange = { text = it.filter(Char::isDigit).take(6) }, singleLine = true,
                        textStyle = nbStyle(NbType.Body, c.text1), cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun NbReaderBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit) {
    val c = LocalNb.current
    Row(
        Modifier.fillMaxWidth().height(52.dp).background(c.pane).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NbIconButton(NbIcons.Back, ui("Back"), onBack)
        NbText(title, Modifier.weight(1f).padding(horizontal = 8.dp), size = NbType.Body, weight = FontWeight.SemiBold, maxLines = 1)
        actions()
    }
    NbDivider()
}

@Composable
private fun NbPdfPage(session: NbPdfSession, index: Int, width: Dp, aspect: Float, night: Boolean, hasNote: Boolean) {
    val c = LocalNb.current
    val density = LocalDensity.current
    val px = with(density) { width.toPx() }.roundToInt()
    // Quantise the render size so a pinch gesture doesn't re-render the page on every frame.
    val renderWidth = ((px / 256f).roundToInt().coerceAtLeast(2) * 256).coerceIn(512, 1920)
    val bitmap by produceState<Bitmap?>(session.cached(index, renderWidth), session, index, renderWidth) {
        value = session.cached(index, renderWidth)
            ?: withContext(Dispatchers.Default) { runCatching { session.render(index, renderWidth) }.getOrNull() }
    }
    Box(
        Modifier.width(width).height(width * aspect).clip(RoundedCornerShape(2.dp))
            .background(Color.White).border(1.dp, c.cardStroke, RoundedCornerShape(2.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = bitmap
        if (bmp == null) {
            CircularProgressIndicator(Modifier.size(26.dp), color = c.accent, strokeWidth = 2.dp)
        } else {
            Image(
                bitmap = bmp.asImageBitmap(), contentDescription = ui("Page") + " ${index + 1}",
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds,
                colorFilter = if (night) ColorFilter.colorMatrix(InvertMatrix) else null,
            )
        }
        if (hasNote) {
            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(10.dp).clip(RoundedCornerShape(5.dp)).background(c.accent))
        }
    }
}

@Composable
private fun NbPdfPanel(
    item: NbFileItem,
    session: NbPdfSession,
    aspects: List<Float>,
    currentPage: Int,
    tab: PdfPanel,
    onTab: (PdfPanel) -> Unit,
    onGoTo: (Int) -> Unit,
) {
    val c = LocalNb.current
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfPanel.values().forEach { p -> NbChip(ui(p.label), tab == p, { onTab(p) }) }
        }
        NbDivider()
        when (tab) {
            PdfPanel.PAGES -> LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                itemsIndexed(List(session.pageCount) { it }, key = { _, p -> p }) { _, p ->
                    val aspect = aspects.getOrNull(p) ?: 1.414f
                    val w = 150.dp
                    val bitmap by produceState<Bitmap?>(session.cached(p, 256), session, p) {
                        value = session.cached(p, 256) ?: withContext(Dispatchers.Default) { runCatching { session.render(p, 256) }.getOrNull() }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.width(w).height(w * aspect).clip(RoundedCornerShape(2.dp)).background(Color.White)
                                .border(if (p == currentPage) 2.dp else 1.dp, if (p == currentPage) c.accent else c.cardStroke, RoundedCornerShape(2.dp))
                                .clickable { onGoTo(p) },
                            contentAlignment = Alignment.Center,
                        ) {
                            val bmp = bitmap
                            if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                        }
                        Spacer(Modifier.height(4.dp))
                        NbText("${p + 1}", size = NbType.Caption, color = if (p == currentPage) c.accent else c.text2)
                    }
                }
            }

            PdfPanel.BOOKMARKS -> {
                if (item.bookmarks.isEmpty()) {
                    NbEmptyState(NbIcons.Bookmark, ui("No bookmarks yet"), ui("Tap the bookmark button to save a page."))
                } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(item.bookmarks, key = { _, p -> p }) { _, p ->
                        NbCard(Modifier.fillMaxWidth(), onClick = { onGoTo(p) }, padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(NbIcons.Bookmark, null, Modifier.size(16.dp), tint = c.accent)
                                NbText(ui("Page") + " ${p + 1}", Modifier.weight(1f).padding(horizontal = 10.dp))
                                NbIconButton(NbIcons.Close, ui("Remove bookmark"), {
                                    NbStore.updateFile(item.id) { it.copy(bookmarks = it.bookmarks - p) }
                                }, size = 30.dp, tint = c.text2)
                            }
                        }
                    }
                }
            }

            PdfPanel.NOTES -> NbPdfNotes(item, currentPage, onGoTo)
        }
    }
}

@Composable
private fun NbPdfNotes(item: NbFileItem, currentPage: Int, onGoTo: (Int) -> Unit) {
    val c = LocalNb.current
    var fileNote by remember(item.id) { mutableStateOf(item.note) }
    val pageNote = item.pageNotes.firstOrNull { it.page == currentPage }?.text.orEmpty()
    var pageText by remember(item.id, currentPage) { mutableStateOf(pageNote) }

    LaunchedEffect(fileNote) {
        if (fileNote != item.note) { delay(350); NbStore.updateFile(item.id) { it.copy(note = fileNote) } }
    }
    LaunchedEffect(pageText, currentPage) {
        if (pageText != pageNote) {
            delay(350)
            NbStore.updateFile(item.id) { f ->
                val others = f.pageNotes.filter { it.page != currentPage }
                f.copy(pageNotes = if (pageText.isBlank()) others else (others + NbPageNote(currentPage, pageText)).sortedBy { it.page })
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NbSectionTitle(ui("About this file"))
        NbTextField(fileNote, { fileNote = it }, Modifier.fillMaxWidth(), placeholder = ui("Add a note about this file…"), singleLine = false, minLines = 3)
        NbSectionTitle(ui("Note for page") + " ${currentPage + 1}")
        NbTextField(pageText, { pageText = it }, Modifier.fillMaxWidth(), placeholder = ui("Write a note for this page…"), singleLine = false, minLines = 3)
        val others = item.pageNotes.filter { it.page != currentPage }
        if (others.isNotEmpty()) {
            NbSectionTitle(ui("Other page notes"))
            others.forEach { n ->
                NbCard(Modifier.fillMaxWidth(), onClick = { onGoTo(n.page) }, padding = 12.dp) {
                    NbText(ui("Page") + " ${n.page + 1}", size = NbType.Caption, color = c.accent, weight = FontWeight.SemiBold)
                    NbText(n.text, maxLines = 4, color = c.text2)
                }
            }
        }
    }
}
