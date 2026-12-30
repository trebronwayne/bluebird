package io.github.norbertweb.bluebird.notebook

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.wordprocessor.BuiltInStyles
import io.github.norbertweb.bluebird.wordprocessor.ParagraphBlock
import io.github.norbertweb.bluebird.wordprocessor.SimpleDocumentEditor
import io.github.norbertweb.bluebird.wordprocessor.SimpleEditorController
import io.github.norbertweb.bluebird.wordprocessor.StyleAttrs
import io.github.norbertweb.bluebird.wordprocessor.WordDocument
import io.github.norbertweb.bluebird.wordprocessor.applyStyle
import io.github.norbertweb.bluebird.wordprocessor.flattenParagraphsForEditor
import io.github.norbertweb.bluebird.wordprocessor.openAnyDocument
import io.github.norbertweb.bluebird.wordprocessor.plainTextOf
import io.github.norbertweb.bluebird.wordprocessor.pushUndoSnapshot
import io.github.norbertweb.bluebird.wordprocessor.redo
import io.github.norbertweb.bluebird.wordprocessor.serializeDocumentZip
import io.github.norbertweb.bluebird.wordprocessor.syncEditorTextToDocument
import io.github.norbertweb.bluebird.wordprocessor.undo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ============================================================================================
// NbDocEditor.kt — opens a library .wdoc / text file for editing.
//
// The document engine (WordDocument, SimpleDocumentEditor, wdoc zip IO) is the existing
// wordprocessor package, unchanged; only the chrome around it is new. Files are auto-saved back
// to wherever they live, and flushed one last time when the editor closes.
// ============================================================================================

private enum class SaveState(val label: String) {
    SAVED("Saved"), SAVING("Saving…"), UNSAVED("Unsaved changes"), FAILED("Couldn't save")
}

@Composable
internal fun NbDocEditor(fileId: String, onBack: () -> Unit) {
    val c = LocalNb.current
    val context = LocalContext.current
    val item = NbStore.fileById(fileId)
    if (item == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var doc by remember(fileId) { mutableStateOf<WordDocument?>(null) }
    var failed by remember(fileId) { mutableStateOf(false) }
    var tooLarge by remember(fileId) { mutableStateOf(false) }

    LaunchedEffect(fileId) {
        NbStore.markOpened(fileId)
        val bytes = withContext(Dispatchers.IO) { nbReadBytes(context, item) }
        val limit = if (item.kind == NbFileKind.TEXT) 1_500_000 else 20_000_000
        if (bytes == null) {
            failed = true
        } else if (bytes.size > limit) {
            // A multi-megabyte text box would freeze the editor; hand it to another app instead.
            tooLarge = true
            failed = true
        } else {
            val loaded = withContext(Dispatchers.Default) {
                runCatching { openAnyDocument(bytes, item.name.substringBeforeLast('.')) }.getOrNull()
            }
            if (loaded == null) failed = true else { loaded.isDirty = false; doc = loaded }
        }
    }

    val current = doc
    when {
        current != null -> NbDocEditorBody(fileId, current, onBack)
        failed -> Column(Modifier.fillMaxSize().background(c.base)) {
            NbDocBar(item.name, onBack) {}
            NbEmptyState(
                icon = NbIcons.Doc,
                title = if (tooLarge) ui("This file is too large to edit here") else ui("Couldn't open this file"),
                subtitle = if (tooLarge) ui("Open it in another app instead.")
                else ui("It may have been moved or deleted, or the app no longer has permission to read it."),
                modifier = Modifier.weight(1f),
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tooLarge) NbButton(ui("Open with…"), { nbOpenExternal(context, item, chooser = true) }, accent = true)
                        NbButton(ui("Remove from library"), { NbStore.trashFile(fileId); onBack() })
                    }
                },
            )
        }
        else -> Column(Modifier.fillMaxSize().background(c.base)) {
            NbDocBar(item.name, onBack) {}
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.accent, strokeWidth = 3.dp)
            }
        }
    }
}

@Composable
private fun NbDocBar(title: String, onBack: () -> Unit, actions: @Composable () -> Unit) {
    val c = LocalNb.current
    Row(
        Modifier.fillMaxWidth().height(52.dp).background(c.pane).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NbIconButton(NbIcons.Back, ui("Back"), onBack)
        NbText(title, Modifier.weight(1f).padding(horizontal = 8.dp), weight = FontWeight.SemiBold, maxLines = 1)
        actions()
    }
    NbDivider()
}

private fun countOf(text: String, query: String): Int {
    if (query.isEmpty()) return 0
    var i = 0
    var n = 0
    while (true) {
        i = text.indexOf(query, i, ignoreCase = true)
        if (i < 0) break
        n++
        i += query.length
    }
    return n
}

@Composable
private fun NbDocEditorBody(fileId: String, doc: WordDocument, onBack: () -> Unit) {
    val c = LocalNb.current
    val compact = LocalNbCompact.current
    val context = LocalContext.current
    val appContext = remember { context.applicationContext }
    val scope = rememberCoroutineScope()
    val toasts = LocalNbToasts.current
    val item = NbStore.fileById(fileId) ?: return
    val isText = item.kind == NbFileKind.TEXT

    val editor = remember(doc.id) { SimpleEditorController() }
    var zoom by remember { mutableStateOf(1f) }
    var saveState by remember { mutableStateOf(SaveState.SAVED) }
    var showStyles by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showFind by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceWith by remember { mutableStateOf("") }

    /** Pushes whatever is in the text field into the document model (it lags typing by ~250 ms). */
    fun syncDoc() {
        if (editor.revision > 0) syncEditorTextToDocument(doc, editor.value.text)
    }

    fun serialize(): ByteArray {
        syncDoc()
        return if (isText) plainTextOf(doc).toByteArray(Charsets.UTF_8) else serializeDocumentZip(doc)
    }

    suspend fun saveNow() {
        saveState = SaveState.SAVING
        val bytes = serialize()
        val ok = withContext(Dispatchers.IO) { nbWriteBytes(appContext, item.uriString, bytes) }
        if (ok) {
            doc.isDirty = false
            saveState = SaveState.SAVED
            NbStore.updateFile(fileId) { it.copy(size = bytes.size.toLong()) }
        } else {
            saveState = SaveState.FAILED
        }
    }

    // Auto-save while editing.
    LaunchedEffect(doc.id) {
        while (true) {
            delay(2500)
            if (doc.isDirty) {
                if (saveState != SaveState.SAVING) saveNow()
            }
        }
    }
    LaunchedEffect(doc.isDirty) { if (doc.isDirty) saveState = SaveState.UNSAVED }

    // Final flush when the editor leaves the screen.
    DisposableEffect(doc.id) {
        onDispose {
            if (doc.isDirty) {
                val bytes = runCatching { serialize() }.getOrNull()
                if (bytes != null) NbStore.ioScope.launch { nbWriteBytes(appContext, item.uriString, bytes) }
            }
        }
    }

    // ── formatting (ported from the original Word Impress screen) ─────────────

    fun selectedRange(): IntRange? = editor.value.selection.takeIf { !it.collapsed }?.let { it.min until it.max }

    fun paragraphAt(offset: Int): ParagraphBlock? {
        var cursor = 0
        val paragraphs = doc.blocks.filterIsInstance<ParagraphBlock>()
        for (p in paragraphs) {
            val end = cursor + p.field.text.length
            if (offset in cursor..end) return p
            cursor = end + 2
        }
        return paragraphs.lastOrNull()
    }

    fun touch() {
        doc.isDirty = true
        doc.lastModified = System.currentTimeMillis()
        editor.revision++
    }

    fun applyInline(transform: (StyleAttrs) -> StyleAttrs) {
        val range = selectedRange() ?: run { toasts.show(ui(context, "Select some text first")); return }
        syncDoc()
        doc.pushUndoSnapshot()
        var cursor = 0
        doc.blocks.filterIsInstance<ParagraphBlock>().forEach { p ->
            val start = cursor
            val end = cursor + p.field.text.length
            val from = maxOf(range.first, start)
            val to = minOf(range.last + 1, end)
            if (from < to) {
                val base = BuiltInStyles.byId(p.styleId).baseAttrs()
                p.spans = applyStyle(p.spans, from - start, to - start, p.field.text.length, base, transform)
            }
            cursor = end + 2
        }
        touch()
    }

    fun applyParagraphStyle(styleId: String) {
        syncDoc()
        paragraphAt(editor.value.selection.start)?.let {
            doc.pushUndoSnapshot()
            it.styleId = styleId
            touch()
        }
        showStyles = false
    }

    fun undoRedo(undo: Boolean) {
        syncDoc()
        val done = if (undo) doc.undo() else doc.redo()
        if (done) {
            editor.value = TextFieldValue(flattenParagraphsForEditor(doc))
            touch()
        } else {
            toasts.show(ui(context, if (undo) "Nothing to undo" else "Nothing to redo"))
        }
    }

    fun replaceAll() {
        if (findQuery.isBlank()) return
        val text = editor.value.text
        val replaced = text.replace(findQuery, replaceWith, ignoreCase = true)
        if (replaced == text) { toasts.show(ui(context, "No matches")); return }
        syncDoc()
        doc.pushUndoSnapshot()
        editor.value = TextFieldValue(replaced, TextRange(replaced.length))
        syncEditorTextToDocument(doc, replaced)
        touch()
        toasts.show(ui(context, "Replaced all matches"))
    }

    // ── export / share ────────────────────────────────────────────────────────

    val copyLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val bytes = serialize()
        scope.launch {
            val ok = withContext(Dispatchers.IO) { nbWriteBytes(appContext, uri.toString(), bytes) }
            toasts.show(ui(context, if (ok) "Copy saved" else "Couldn't save the copy"))
        }
    }
    val textLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        syncDoc()
        val bytes = plainTextOf(doc).toByteArray(Charsets.UTF_8)
        scope.launch {
            val ok = withContext(Dispatchers.IO) { nbWriteBytes(appContext, uri.toString(), bytes) }
            toasts.show(ui(context, if (ok) "Exported as text" else "Couldn't export"))
        }
    }

    fun shareText() {
        syncDoc()
        val text = plainTextOf(doc)
        if (text.length > 200_000) { toasts.show(ui(context, "This document is too large to share as text")); return }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, item.name)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(send, item.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    // ── layout ────────────────────────────────────────────────────────────────

    Column(Modifier.fillMaxSize().background(c.base)) {
        NbDocBar(item.name, onBack) {
            NbText(
                ui(saveState.label), size = NbType.Caption,
                color = if (saveState == SaveState.FAILED) c.critical else c.text3, maxLines = 1,
                modifier = Modifier.padding(end = 4.dp),
            )
            NbIconButton(NbIcons.Save, ui("Save now"), { scope.launch { saveNow() } })
            Box {
                NbIconButton(NbIcons.More, ui("More"), { showMore = true })
                NbMenu(showMore, { showMore = false }) {
                    NbMenuItem(ui("Share as text"), { showMore = false; shareText() }, NbIcons.Share)
                    NbMenuItem(ui("Save a copy…"), { showMore = false; copyLauncher.launch(if (isText) item.name else item.name.substringBeforeLast('.') + ".wdoc") }, NbIcons.Open)
                    if (!isText) NbMenuItem(ui("Export as .txt"), { showMore = false; textLauncher.launch(item.name.substringBeforeLast('.') + ".txt") }, NbIcons.Doc)
                }
            }
        }

        // Command bar
        Row(
            Modifier.fillMaxWidth().background(c.pane).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NbIconButton(NbIcons.Undo, ui("Undo"), { undoRedo(true) })
            NbIconButton(NbIcons.Redo, ui("Redo"), { undoRedo(false) })
            if (!isText) {
                Box {
                    val label = BuiltInStyles.byId(paragraphAt(editor.value.selection.start)?.styleId ?: "normal").name
                    NbButton(label, { showStyles = true }, Modifier.width(118.dp).padding(horizontal = 4.dp))
                    NbMenu(showStyles, { showStyles = false }) {
                        listOf("normal", "title", "subtitle", "heading1", "heading2", "heading3", "quote").forEach { id ->
                            NbMenuItem(BuiltInStyles.byId(id).name, { applyParagraphStyle(id) })
                        }
                    }
                }
                NbIconButton(NbIcons.Bold, ui("Bold"), { applyInline { it.copy(bold = !it.bold) } })
                NbIconButton(NbIcons.Italic, ui("Italic"), { applyInline { it.copy(italic = !it.italic) } })
                NbIconButton(NbIcons.Underline, ui("Underline"), { applyInline { it.copy(underline = !it.underline) } })
            }
            NbIconButton(NbIcons.Search, ui("Find and replace"), { showFind = !showFind }, active = showFind)
            NbIconButton(NbIcons.ZoomOut, ui("Zoom out"), { zoom = (zoom - 0.1f).coerceIn(0.8f, 1.8f) })
            NbText("${(zoom * 100).toInt()}%", size = NbType.Caption, color = c.text2)
            NbIconButton(NbIcons.ZoomIn, ui("Zoom in"), { zoom = (zoom + 0.1f).coerceIn(0.8f, 1.8f) })
        }
        NbDivider()

        if (showFind) {
            Row(
                Modifier.fillMaxWidth().background(c.pane).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NbTextField(findQuery, { findQuery = it }, Modifier.weight(1f), placeholder = ui("Find"))
                if (!compact) NbTextField(replaceWith, { replaceWith = it }, Modifier.weight(1f), placeholder = ui("Replace with"))
                val matches = countOf(editor.value.text, findQuery)
                NbText("$matches", size = NbType.Caption, color = c.text2)
                NbButton(ui("Replace all"), { replaceAll() }, enabled = findQuery.isNotBlank() && matches > 0)
            }
            if (compact) {
                Row(Modifier.fillMaxWidth().background(c.pane).padding(start = 12.dp, end = 12.dp, bottom = 8.dp)) {
                    NbTextField(replaceWith, { replaceWith = it }, Modifier.fillMaxWidth(), placeholder = ui("Replace with"))
                }
            }
            NbDivider()
        }

        // The page. It stays paper-white in dark mode, exactly like printing it would.
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (compact) 8.dp else 16.dp, vertical = 10.dp), contentAlignment = Alignment.TopCenter) {
            Box(
                Modifier.widthIn(max = 860.dp).fillMaxWidth().fillMaxHeight()
                    .clip(NbShapes.Card).background(Color.White).border(1.dp, c.cardStroke, NbShapes.Card),
            ) {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * zoom)) {
                    SimpleDocumentEditor(doc, Color(0xFF202020), editor, Modifier.fillMaxSize(), onChanged = {})
                }
            }
        }

        NbDocStatus(editor, if (isText) ui("Plain text") else ui("Document"))
    }
}

@Composable
private fun NbDocStatus(editor: SimpleEditorController, kindLabel: String) {
    val c = LocalNb.current
    // Own composable so only the status bar recomposes on each keystroke.
    val text = editor.value.text
    val words = remember(text) { text.split(Regex("\\s+")).count { it.isNotBlank() } }
    NbDivider()
    Row(Modifier.fillMaxWidth().background(c.pane).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        NbText("$words " + ui("words") + " · ${text.length} " + ui("characters"), Modifier.weight(1f), size = NbType.Caption, color = c.text2, maxLines = 1)
        NbText(kindLabel, size = NbType.Caption, color = c.text2, maxLines = 1)
    }
}
