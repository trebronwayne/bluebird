package io.github.norbertweb.bluebird.notebook

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.BluebirdDropdownMenu

// ============================================================================================
// NbNotes.kt — quick notes: text or checklist, colour-coded, pinned, grouped in notebooks.
// Wide window: list on the left, editor on the right. Narrow window: one at a time.
// ============================================================================================

private fun matchesNote(n: NbNote, q: String): Boolean {
    if (q.isBlank()) return true
    return n.title.contains(q, true) || n.body.contains(q, true) || n.items.any { it.text.contains(q, true) }
}

internal fun sortedNotes(list: List<NbNote>, sort: NbNoteSort): List<NbNote> {
    val base = when (sort) {
        NbNoteSort.MODIFIED -> list.sortedByDescending { it.modified }
        NbNoteSort.CREATED -> list.sortedByDescending { it.created }
        NbNoteSort.TITLE -> list.sortedBy { it.title.ifBlank { "~" }.lowercase() }
    }
    return base.sortedByDescending { it.pinned } // stable: pinned notes first, order kept inside each group
}

@Composable
internal fun NbNotesScreen(
    notebookId: String?,
    initialSelectedId: String?,
    onMenu: (() -> Unit)?,
    onOpenFile: (String) -> Unit,
) {
    val c = LocalNb.current
    val compact = LocalNbCompact.current
    var selectedId by remember(notebookId, initialSelectedId) { mutableStateOf(initialSelectedId) }
    var query by remember(notebookId) { mutableStateOf("") }
    val selected = NbStore.noteById(selectedId)?.takeIf { !it.trashed }

    BackHandler(enabled = compact && selected != null) { selectedId = null }

    val list: @Composable () -> Unit = {
        NbNotesList(
            notebookId = notebookId, query = query, onQuery = { query = it },
            selectedId = selected?.id, onSelect = { selectedId = it },
            onMenu = onMenu,
        )
    }
    val editor: @Composable () -> Unit = {
        val note = selected
        if (note != null) {
            NbNoteEditor(
                noteId = note.id, showBack = compact, onClose = { selectedId = null }, onOpenFile = onOpenFile,
            )
        } else {
            NbEmptyState(
                icon = NbIcons.Note, title = ui("Select a note"),
                subtitle = ui("Pick a note from the list, or create a new one."),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    if (compact) {
        if (selected != null) editor() else list()
    } else {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(340.dp).fillMaxHeight()) { list() }
            Box(Modifier.width(1.dp).fillMaxHeight().background(c.divider))
            Box(Modifier.weight(1f).fillMaxHeight()) { editor() }
        }
    }
}

@Composable
private fun NbNotesList(
    notebookId: String?,
    query: String,
    onQuery: (String) -> Unit,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onMenu: (() -> Unit)?,
) {
    val c = LocalNb.current
    val prefs = NbStore.prefs
    var showSort by remember { mutableStateOf(false) }
    val notebook = NbStore.notebooks.firstOrNull { it.id == notebookId }

    val visible = sortedNotes(
        NbStore.notes.filter { !it.trashed && (notebookId == null || it.notebookId == notebookId) && matchesNote(it, query) },
        prefs.notesSort,
    )

    Column(Modifier.fillMaxSize()) {
        NbPageHeader(
            title = notebook?.name ?: ui("All notes"),
            subtitle = "${visible.size} " + if (visible.size == 1) ui("note") else ui("notes"),
            onMenu = onMenu,
            actions = {
                Box {
                    NbIconButton(NbIcons.Sort, ui("Sort"), { showSort = true })
                    BluebirdDropdownMenu(showSort, { showSort = false }) {
                        NbNoteSort.values().forEach { s ->
                            NbMenuItem(ui(s.label), { NbStore.updatePrefs { p -> p.copy(notesSort = s) }; showSort = false }, checked = prefs.notesSort == s)
                        }
                    }
                }
                NbIconButton(NbIcons.Plus, ui("New note"), { onSelect(NbStore.addNote(notebookId).id) }, tint = c.accent)
            },
        )
        NbSearchBox(query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 16.dp), placeholder = ui("Search notes"))
        Spacer(Modifier.height(10.dp))

        if (visible.isEmpty()) {
            NbEmptyState(
                icon = NbIcons.Note,
                title = if (query.isBlank()) ui("No notes yet") else ui("No matching notes"),
                subtitle = if (query.isBlank()) ui("Capture a thought, a list or an idea.") else ui("Try a different search."),
                action = {
                    if (query.isBlank()) NbButton(ui("New note"), { onSelect(NbStore.addNote(notebookId).id) }, accent = true, icon = NbIcons.Plus)
                },
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(visible, key = { it.id }) { note ->
                    NbNoteCard(note, note.id == selectedId) { onSelect(note.id) }
                }
            }
        }
    }
}

@Composable
internal fun NbNoteCard(note: NbNote, selected: Boolean, onClick: () -> Unit) {
    val c = LocalNb.current
    val fill = if (note.colorIndex == 0) c.card else noteFill(note.colorIndex, c.dark)
    NbCard(Modifier.fillMaxWidth(), onClick = onClick, fill = fill, selected = selected, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NbText(
                note.title.ifBlank { ui("Untitled note") }, Modifier.weight(1f),
                weight = FontWeight.SemiBold, maxLines = 1, color = if (note.title.isBlank()) c.text3 else c.text1,
            )
            if (note.pinned) Icon(NbIcons.Pin, null, Modifier.size(14.dp), tint = c.accent)
        }
        val preview = if (note.isChecklist) {
            val done = note.items.count { it.done }
            val first = note.items.firstOrNull { !it.done && it.text.isNotBlank() }?.text.orEmpty()
            if (note.items.isEmpty()) "" else "$done/${note.items.size} ✓  $first"
        } else note.body.trim().replace('\n', ' ')
        if (preview.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            NbText(preview, color = c.text2, maxLines = 2, size = NbType.Caption)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (note.isChecklist) {
                Icon(NbIcons.Checklist, null, Modifier.size(12.dp), tint = c.text3)
                Spacer(Modifier.width(4.dp))
            }
            NbText(nbDate(note.modified), size = NbType.Caption, color = c.text3, maxLines = 1)
            val nb = NbStore.notebooks.firstOrNull { it.id == note.notebookId }
            if (nb != null) NbText("  ·  ${nb.name}", size = NbType.Caption, color = c.text3, maxLines = 1)
        }
    }
}

@Composable
private fun NbNoteEditor(noteId: String, showBack: Boolean, onClose: () -> Unit, onOpenFile: (String) -> Unit) {
    val c = LocalNb.current
    val context = LocalContext.current
    val toasts = LocalNbToasts.current
    val note = NbStore.noteById(noteId)
    if (note == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    var showColors by remember { mutableStateOf(false) }
    var showBooks by remember { mutableStateOf(false) }
    var title by remember(noteId) { mutableStateOf(note.title) }
    var body by remember(noteId, note.isChecklist) { mutableStateOf(note.body) }
    var focusItemId by remember(noteId) { mutableStateOf<String?>(null) }

    val surface = if (note.colorIndex == 0) c.base else noteFill(note.colorIndex, c.dark)
    val notebook = NbStore.notebooks.firstOrNull { it.id == note.notebookId }

    fun toggleChecklist() {
        NbStore.updateNote(noteId) { n ->
            if (!n.isChecklist) {
                val lines = n.body.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { NbCheckItem(text = it) }
                n.copy(isChecklist = true, items = lines.ifEmpty { listOf(NbCheckItem()) })
            } else {
                n.copy(isChecklist = false, body = n.items.filter { it.text.isNotBlank() }.joinToString("\n") { (if (it.done) "☑ " else "☐ ") + it.text })
            }
        }
    }

    fun share() {
        val text = buildString {
            if (note.title.isNotBlank()) appendLine(note.title).appendLine()
            if (note.isChecklist) note.items.forEach { appendLine((if (it.done) "[x] " else "[ ] ") + it.text) } else append(note.body)
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    fun convertToDocument() {
        val text = if (note.isChecklist) note.items.joinToString("\n\n") { (if (it.done) "☑ " else "☐ ") + it.text } else note.body
        val name = note.title.ifBlank { ui(context, "Untitled note") }
        val created = NbStore.createOwnedDocument(name, NbFileKind.WDOC, null, initialText = text)
        toasts.show(ui(context, "Saved as a document"), ui(context, "Open")) { onOpenFile(created.id) }
    }

    Column(Modifier.fillMaxSize().background(surface)) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBack) NbIconButton(NbIcons.Back, ui("Back"), onClose)
            Box {
                Row(
                    Modifier.clip(NbShapes.Control).clickable { showBooks = true }.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(NbIcons.Folder, null, Modifier.size(16.dp), tint = c.text2)
                    NbText(notebook?.name ?: ui("No notebook"), Modifier.padding(horizontal = 8.dp), color = c.text2, maxLines = 1)
                    Icon(NbIcons.ChevronDown, null, Modifier.size(14.dp), tint = c.text3)
                }
                BluebirdDropdownMenu(showBooks, { showBooks = false }) {
                    NbMenuItem(ui("No notebook"), { NbStore.updateNote(noteId, touch = false) { it.copy(notebookId = null) }; showBooks = false }, checked = note.notebookId == null)
                    NbStore.notebooks.forEach { nb ->
                        NbMenuItem(nb.name, { NbStore.updateNote(noteId, touch = false) { it.copy(notebookId = nb.id) }; showBooks = false }, checked = note.notebookId == nb.id)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            NbIconButton(NbIcons.Checklist, ui("Checklist"), { toggleChecklist() }, active = note.isChecklist)
            NbIconButton(NbIcons.Pin, ui("Pin"), { NbStore.updateNote(noteId, touch = false) { it.copy(pinned = !it.pinned) } }, active = note.pinned)
            Box {
                NbIconButton(NbIcons.Edit, ui("Colour"), { showColors = true })
                BluebirdDropdownMenu(showColors, { showColors = false }) {
                    NbColorDots(note.colorIndex, { i -> NbStore.updateNote(noteId, touch = false) { it.copy(colorIndex = i) }; showColors = false }, Modifier.padding(14.dp))
                }
            }
            NbIconButton(NbIcons.DocPlus, ui("Save as document"), { convertToDocument() })
            NbIconButton(NbIcons.Share, ui("Share"), { share() })
            NbIconButton(NbIcons.Trash, ui("Delete"), {
                NbStore.trashNote(noteId)
                toasts.show(ui(context, "Note moved to trash"), ui(context, "Undo")) { NbStore.restoreNote(noteId) }
                onClose()
            }, tint = c.critical)
        }
        NbDivider()

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
            Box(Modifier.fillMaxWidth()) {
                if (title.isEmpty()) NbText(ui("Title"), size = NbType.TitleCompact, color = c.text3, weight = FontWeight.SemiBold)
                BasicTextField(
                    value = title, onValueChange = { title = it; NbStore.updateNote(noteId) { n -> n.copy(title = it) } },
                    textStyle = nbStyle(NbType.TitleCompact, c.text1, FontWeight.SemiBold), cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            NbText(
                ui("Edited") + " " + nbFullDate(note.modified), Modifier.padding(top = 2.dp, bottom = 14.dp),
                size = NbType.Caption, color = c.text3,
            )

            if (note.isChecklist) {
                note.items.forEach { entry ->
                    key(entry.id) {
                        NbChecklistRow(
                            noteId = noteId, entry = entry, focus = focusItemId == entry.id,
                            onFocused = { focusItemId = null },
                            onEnter = {
                                val fresh = NbCheckItem()
                                NbStore.updateNote(noteId) { n ->
                                    val idx = n.items.indexOfFirst { it.id == entry.id }
                                    n.copy(items = n.items.toMutableList().also { it.add(idx + 1, fresh) })
                                }
                                focusItemId = fresh.id
                            },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(NbShapes.Control).clickable {
                        val fresh = NbCheckItem()
                        NbStore.updateNote(noteId) { it.copy(items = it.items + fresh) }
                        focusItemId = fresh.id
                    }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(NbIcons.Plus, null, Modifier.size(18.dp), tint = c.accent)
                    NbText(ui("Add item"), Modifier.padding(start = 12.dp), color = c.accent)
                }
            } else {
                Box(Modifier.fillMaxWidth().heightIn(min = 260.dp)) {
                    if (body.isEmpty()) NbText(ui("Start typing…"), size = NbType.BodyLarge, color = c.text3)
                    BasicTextField(
                        value = body, onValueChange = { body = it; NbStore.updateNote(noteId) { n -> n.copy(body = it) } },
                        textStyle = nbStyle(NbType.BodyLarge, c.text1).copy(lineHeight = 26.sp),
                        cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun NbChecklistRow(
    noteId: String,
    entry: NbCheckItem,
    focus: Boolean,
    onFocused: () -> Unit,
    onEnter: () -> Unit,
) {
    val c = LocalNb.current
    var text by remember(entry.id) { mutableStateOf(entry.text) }
    val requester = remember { FocusRequester() }
    LaunchedEffect(focus) {
        if (focus) {
            runCatching { requester.requestFocus() }
            onFocused()
        }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(22.dp).clip(CircleShape)
                .background(if (entry.done) c.accent else androidx.compose.ui.graphics.Color.Transparent)
                .border(1.5.dp, if (entry.done) c.accent else c.controlStrong, CircleShape)
                .clickable {
                    NbStore.updateNote(noteId) { n -> n.copy(items = n.items.map { if (it.id == entry.id) it.copy(done = !it.done) else it }) }
                },
            contentAlignment = Alignment.Center,
        ) {
            if (entry.done) Icon(NbIcons.Check, null, Modifier.size(14.dp), tint = c.onAccent)
        }
        Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (text.isEmpty()) NbText(ui("List item"), color = c.text3)
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it.replace("\n", "")
                    NbStore.updateNote(noteId) { n -> n.copy(items = n.items.map { i -> if (i.id == entry.id) i.copy(text = text) else i }) }
                },
                singleLine = true,
                textStyle = nbStyle(NbType.BodyLarge, if (entry.done) c.text3 else c.text1).copy(
                    textDecoration = if (entry.done) TextDecoration.LineThrough else TextDecoration.None,
                ),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { onEnter() }),
                modifier = Modifier.fillMaxWidth().focusRequester(requester),
            )
        }
        NbIconButton(NbIcons.Close, ui("Remove item"), {
            NbStore.updateNote(noteId) { n ->
                val rest = n.items.filter { it.id != entry.id }
                n.copy(items = rest.ifEmpty { listOf(NbCheckItem()) })
            }
        }, size = 30.dp, tint = c.text3)
    }
}
