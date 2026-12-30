@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.norbertweb.bluebird.notebook

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.norbertweb.bluebird.i18n.ui

// ============================================================================================
// NbLibrary.kt — the document organiser.
//
// Files are never moved or copied: the library keeps a reference plus your organisation data
// (folder, favourite, notes). Folders, favourites, sorting and multi-select all live here; the
// same screen also serves the PDFs, Favourites and Recent views of the navigation pane.
// ============================================================================================

internal enum class NbLibMode { DOCUMENTS, PDFS, FAVORITES, RECENT, DEVICE }

private sealed class LibDialog {
    class NewFolder(val parentId: String?) : LibDialog()
    class RenameFolder(val folder: NbFolder) : LibDialog()
    class RenameFile(val fileId: String) : LibDialog()
    class Move(val ids: List<String>) : LibDialog()
    class Details(val fileId: String) : LibDialog()
    class NewDoc(val folderId: String?) : LibDialog()
}

private fun sortedFiles(list: List<NbFileItem>, sort: NbSort): List<NbFileItem> = when (sort) {
    NbSort.NAME -> list.sortedBy { it.name.lowercase() }
    NbSort.ADDED -> list.sortedByDescending { it.added }
    NbSort.OPENED -> list.sortedByDescending { it.lastOpened }
    NbSort.SIZE -> list.sortedByDescending { it.size }
}

@Composable
internal fun NbLibraryScreen(
    mode: NbLibMode,
    folderId: String?,
    onFolder: (String?) -> Unit,
    onMenu: (() -> Unit)?,
    onOpen: (String) -> Unit,
) {
    val c = LocalNb.current
    val context = LocalContext.current
    val toasts = LocalNbToasts.current
    val prefs = NbStore.prefs

    var query by remember(mode) { mutableStateOf("") }
    var typeFilter by remember(mode) { mutableStateOf<NbFileKind?>(null) }
    var selected by remember(mode, folderId) { mutableStateOf(setOf<String>()) }
    var dialog by remember { mutableStateOf<LibDialog?>(null) }
    var showSort by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }
    val selecting = selected.isNotEmpty()

    BackHandler(enabled = selecting) { selected = emptySet() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        var added = 0
        var skipped = 0
        uris.forEach { uri -> if (nbImport(context, uri, if (mode == NbLibMode.DOCUMENTS) folderId else null) != null) added++ else skipped++ }
        val msg = buildString {
            append(ui(context, "Added")).append(" $added")
            if (skipped > 0) append(" · ").append(ui(context, "Skipped")).append(" $skipped ").append(ui(context, "unsupported"))
        }
        toasts.show(msg)
    }

    // ── data ──────────────────────────────────────────────────────────────────
    val searching = query.isNotBlank()
    val device = mode == NbLibMode.DEVICE
    val live = NbStore.files.filter { !it.trashed }
    val files = sortedFiles(
        when (mode) {
            // Scanned files stay out of the curated library root; they appear in folders you move them to.
            NbLibMode.DOCUMENTS -> live.filter {
                (searching || it.folderId == folderId) && (searching || folderId != null || !it.discovered) &&
                    (typeFilter == null || it.kind == typeFilter)
            }
            NbLibMode.DEVICE -> live.filter {
                typeFilter == null || it.kind == typeFilter || (typeFilter == NbFileKind.WDOC && it.kind == NbFileKind.TEXT)
            }
            NbLibMode.PDFS -> live.filter { it.kind == NbFileKind.PDF }
            NbLibMode.FAVORITES -> live.filter { it.favorite }
            NbLibMode.RECENT -> live.filter { it.lastOpened > 0 }
        }.filter { !searching || it.name.contains(query, true) || it.note.contains(query, true) },
        if (mode == NbLibMode.RECENT) NbSort.OPENED else prefs.libSort,
    ).let { if (mode == NbLibMode.RECENT) it.take(60) else it }
    val subfolders = if (mode == NbLibMode.DOCUMENTS && !searching) {
        NbStore.folders.filter { it.parentId == folderId }.sortedBy { it.name.lowercase() }
    } else emptyList()
    val path = if (mode == NbLibMode.DOCUMENTS) NbStore.folderPath(folderId) else emptyList()
    // "On this device" groups what the scan found: PDFs, then documents, then every other file type.
    val sections: List<Pair<String, List<NbFileItem>>> = if (device && typeFilter == null) {
        listOf(
            ui("PDFs") to files.filter { it.kind == NbFileKind.PDF },
            ui("Documents") to files.filter { it.kind == NbFileKind.WDOC || it.kind == NbFileKind.TEXT },
            ui("Other files") to files.filter { it.kind == NbFileKind.OTHER },
        ).filter { it.second.isNotEmpty() }
    } else listOf("" to files)

    val title = when (mode) {
        NbLibMode.DOCUMENTS -> path.lastOrNull()?.name ?: ui("Documents")
        NbLibMode.PDFS -> ui("PDFs")
        NbLibMode.FAVORITES -> ui("Favorites")
        NbLibMode.RECENT -> ui("Recent")
        NbLibMode.DEVICE -> ui("On this device")
    }

    fun remove(ids: Collection<String>) {
        ids.forEach { NbStore.trashFile(it) }
        selected = emptySet()
        toasts.show(
            ui(context, "Moved to trash") + " (${ids.size})", ui(context, "Undo"),
        ) { ids.forEach { NbStore.restoreFile(it) } }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // ── header ────────────────────────────────────────────────────────
            if (selecting) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    NbIconButton(NbIcons.Close, ui("Clear selection"), { selected = emptySet() })
                    NbText("${selected.size} " + ui("selected"), Modifier.weight(1f).padding(horizontal = 8.dp), size = NbType.BodyLarge, weight = FontWeight.SemiBold)
                    val allFav = selected.all { NbStore.fileById(it)?.favorite == true }
                    NbIconButton(NbIcons.Star, ui("Favorite"), {
                        selected.forEach { id -> NbStore.updateFile(id) { it.copy(favorite = !allFav) } }
                        selected = emptySet()
                    }, active = allFav)
                    NbIconButton(NbIcons.Move, ui("Move to folder"), { dialog = LibDialog.Move(selected.toList()) })
                    NbIconButton(NbIcons.Trash, ui("Remove"), { remove(selected.toList()) }, tint = c.critical)
                }
            } else {
                NbPageHeader(
                    title = title, large = true, onMenu = onMenu,
                    subtitle = if (mode == NbLibMode.DOCUMENTS && path.isNotEmpty()) null else "${files.size + subfolders.size} " + ui("items"),
                    actions = {
                        NbIconButton(if (prefs.libGrid) NbIcons.ListView else NbIcons.Grid, ui("Change view"), { NbStore.updatePrefs { it.copy(libGrid = !it.libGrid) } })
                        if (mode != NbLibMode.RECENT) {
                            Box {
                                NbIconButton(NbIcons.Sort, ui("Sort"), { showSort = true })
                                NbMenu(showSort, { showSort = false }) {
                                    NbSort.values().forEach { s ->
                                        NbMenuItem(ui(s.label), { NbStore.updatePrefs { p -> p.copy(libSort = s) }; showSort = false }, checked = prefs.libSort == s)
                                    }
                                }
                            }
                        }
                        Box {
                            NbButton(ui("Add"), { showAdd = true }, accent = true, icon = NbIcons.Plus)
                            NbMenu(showAdd, { showAdd = false }) {
                                NbMenuItem(ui("Add files…"), { showAdd = false; picker.launch(NbPickerMimeTypes) }, NbIcons.Open)
                                NbMenuItem(ui("New document"), { showAdd = false; dialog = LibDialog.NewDoc(if (mode == NbLibMode.DOCUMENTS) folderId else null) }, NbIcons.DocPlus)
                                if (mode == NbLibMode.DOCUMENTS) NbMenuItem(ui("New folder"), { showAdd = false; dialog = LibDialog.NewFolder(folderId) }, NbIcons.FolderPlus)
                            }
                        }
                    },
                )
                if (mode == NbLibMode.DOCUMENTS && path.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        NbText(ui("Documents"), Modifier.clip(NbShapes.Control).clickable { onFolder(null) }.padding(4.dp), color = c.accent)
                        path.forEach { f ->
                            Icon(NbIcons.ChevronRight, null, Modifier.size(14.dp), tint = c.text3)
                            NbText(f.name, Modifier.clip(NbShapes.Control).clickable { onFolder(f.id) }.padding(4.dp), color = if (f.id == folderId) c.text1 else c.accent, maxLines = 1)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NbSearchBox(query, { query = it }, Modifier.weight(1f), placeholder = ui("Search files and notes"))
            }
            if (device) {
                NbScanPanel(Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NbChip(ui("All"), typeFilter == null, { typeFilter = null })
                    NbChip("PDF", typeFilter == NbFileKind.PDF, { typeFilter = NbFileKind.PDF })
                    NbChip(ui("Documents"), typeFilter == NbFileKind.WDOC, { typeFilter = NbFileKind.WDOC })
                    NbChip(ui("Other files"), typeFilter == NbFileKind.OTHER, { typeFilter = NbFileKind.OTHER })
                }
            }
            if (mode == NbLibMode.DOCUMENTS) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NbChip(ui("All"), typeFilter == null, { typeFilter = null })
                    NbChip(ui("Documents"), typeFilter == NbFileKind.WDOC, { typeFilter = NbFileKind.WDOC })
                    NbChip("PDF", typeFilter == NbFileKind.PDF, { typeFilter = NbFileKind.PDF })
                    NbChip(ui("Text"), typeFilter == NbFileKind.TEXT, { typeFilter = NbFileKind.TEXT })
                }
            }
            Spacer(Modifier.height(8.dp))

            // ── content ───────────────────────────────────────────────────────
            if (files.isEmpty() && subfolders.isEmpty()) {
                NbEmptyState(
                    icon = if (mode == NbLibMode.FAVORITES) NbIcons.Star else NbIcons.Folder,
                    title = when {
                        searching -> ui("Nothing found")
                        mode == NbLibMode.FAVORITES -> ui("No favorites yet")
                        mode == NbLibMode.RECENT -> ui("Nothing opened recently")
                        mode == NbLibMode.PDFS -> ui("No PDFs yet")
                        device -> ui("Nothing here yet")
                        else -> ui("This folder is empty")
                    },
                    subtitle = when {
                        searching -> ui("Try a different search.")
                        mode == NbLibMode.FAVORITES -> ui("Tap the star on a file to keep it here.")
                        mode == NbLibMode.RECENT -> ui("Files you open will show up here.")
                        device -> ui("Run a scan above to find the PDFs and documents on this device.")
                        else -> ui("Add files from your device or create a new document.")
                    },
                    action = {
                        if (!searching && (mode == NbLibMode.DOCUMENTS || mode == NbLibMode.PDFS)) {
                            NbButton(ui("Add files…"), { picker.launch(NbPickerMimeTypes) }, accent = true, icon = NbIcons.Open)
                        }
                    },
                )
            } else {
                val grid = prefs.libGrid
                LazyVerticalGrid(
                    columns = if (grid) GridCells.Adaptive(168.dp) else GridCells.Fixed(1),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (subfolders.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { NbSectionTitle(ui("Folders")) }
                        items(subfolders, key = { "f" + it.id }) { folder ->
                            NbFolderCard(folder, grid, onClick = { onFolder(folder.id) },
                                onRename = { dialog = LibDialog.RenameFolder(folder) },
                                onDelete = {
                                    NbStore.deleteFolder(folder.id)
                                    toasts.show(ui(context, "Folder deleted. Its files were moved up."))
                                })
                        }
                        if (files.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { NbSectionTitle(ui("Files")) }
                    }
                    sections.forEach { (sectionTitle, list) ->
                        if (sectionTitle.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { NbSectionTitle("$sectionTitle (${list.size})") }
                        items(list, key = { it.id }) { file ->
                            NbFileCard(
                                file = file, grid = grid, selected = file.id in selected, selecting = selecting,
                                showFolder = device,
                                onClick = { if (selecting) selected = if (file.id in selected) selected - file.id else selected + file.id else onOpen(file.id) },
                                onLongClick = { selected = if (file.id in selected) selected - file.id else selected + file.id },
                                onOpen = { onOpen(file.id) },
                                onOpenWith = {
                                    if (!nbOpenExternal(context, file, chooser = true)) toasts.show(ui(context, "No app can open this file"))
                                },
                                onFavorite = { NbStore.updateFile(file.id) { it.copy(favorite = !it.favorite) } },
                                onAddToLibrary = { NbStore.updateFile(file.id) { it.copy(discovered = false) }; toasts.show(ui(context, "Added to Documents")) },
                                onDetails = { dialog = LibDialog.Details(file.id) },
                                onRename = { dialog = LibDialog.RenameFile(file.id) },
                                onMove = { dialog = LibDialog.Move(listOf(file.id)) },
                                onRemove = { remove(listOf(file.id)) },
                            )
                        }
                    }
                }
            }
        }

        // ── dialogs ───────────────────────────────────────────────────────────
        when (val d = dialog) {
            is LibDialog.NewFolder -> {
                var name by remember { mutableStateOf("") }
                NbDialog(ui("New folder"), { dialog = null }, confirmText = ui("Create"), confirmEnabled = name.isNotBlank(),
                    onConfirm = { NbStore.addFolder(name, d.parentId); dialog = null }) {
                    NbTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = ui("Folder name"))
                }
            }
            is LibDialog.RenameFolder -> {
                var name by remember { mutableStateOf(d.folder.name) }
                NbDialog(ui("Rename folder"), { dialog = null }, confirmText = ui("Rename"), confirmEnabled = name.isNotBlank(),
                    onConfirm = { NbStore.renameFolder(d.folder.id, name); dialog = null }) {
                    NbTextField(name, { name = it }, Modifier.fillMaxWidth())
                }
            }
            is LibDialog.RenameFile -> {
                val file = NbStore.fileById(d.fileId)
                if (file != null) {
                    var name by remember { mutableStateOf(file.name) }
                    NbDialog(ui("Rename"), { dialog = null }, confirmText = ui("Rename"), confirmEnabled = name.isNotBlank(),
                        onConfirm = { NbStore.updateFile(file.id) { it.copy(name = name.trim()) }; dialog = null }) {
                        NbTextField(name, { name = it }, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        NbText(ui("This renames the file in your library. The file on your device keeps its own name."), size = NbType.Caption, color = c.text2)
                    }
                }
            }
            is LibDialog.Move -> {
                NbDialog(ui("Move to"), { dialog = null }) {
                    val move: (String?) -> Unit = { target ->
                        d.ids.forEach { id -> NbStore.updateFile(id) { it.copy(folderId = target) } }
                        selected = emptySet()
                        dialog = null
                        toasts.show(ui(context, "Moved"))
                    }
                    NbFolderChoice(ui("Documents"), 0) { move(null) }
                    flattenFolders().forEach { (folder, depth) -> NbFolderChoice(folder.name, depth) { move(folder.id) } }
                }
            }
            is LibDialog.Details -> {
                val file = NbStore.fileById(d.fileId)
                if (file != null) NbFileDetails(file, onOpen = { dialog = null; onOpen(file.id) }, onClose = { dialog = null })
            }
            is LibDialog.NewDoc -> {
                var name by remember { mutableStateOf("") }
                var kind by remember { mutableStateOf(NbFileKind.WDOC) }
                NbDialog(ui("New document"), { dialog = null }, confirmText = ui("Create"),
                    onConfirm = {
                        val created = NbStore.createOwnedDocument(name.ifBlank { ui(context, "Untitled") }, kind, d.folderId)
                        dialog = null
                        onOpen(created.id)
                    }) {
                    NbTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = ui("Name"))
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NbChip(ui("Document"), kind == NbFileKind.WDOC, { kind = NbFileKind.WDOC })
                        NbChip(ui("Plain text"), kind == NbFileKind.TEXT, { kind = NbFileKind.TEXT })
                    }
                }
            }
            null -> {}
        }
    }
}

private fun flattenFolders(): List<Pair<NbFolder, Int>> {
    val out = ArrayList<Pair<NbFolder, Int>>()
    fun walk(parent: String?, depth: Int) {
        NbStore.folders.filter { it.parentId == parent }.sortedBy { it.name.lowercase() }.forEach {
            out.add(it to depth)
            if (depth < 12) walk(it.id, depth + 1)
        }
    }
    walk(null, 1)
    return out
}

@Composable
private fun NbFolderChoice(name: String, depth: Int, onClick: () -> Unit) {
    val c = LocalNb.current
    Row(
        Modifier.fillMaxWidth().clip(NbShapes.Control).clickable(onClick = onClick).padding(start = (depth * 16).dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NbIcons.Folder, null, Modifier.size(18.dp), tint = c.accent)
        NbText(name, Modifier.padding(start = 12.dp), maxLines = 1)
    }
}

@Composable
private fun NbFolderCard(folder: NbFolder, grid: Boolean, onClick: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val c = LocalNb.current
    var menu by remember { mutableStateOf(false) }
    val count = NbStore.files.count { it.folderId == folder.id && !it.trashed } + NbStore.folders.count { it.parentId == folder.id }
    NbCard(Modifier.fillMaxWidth(), onClick = onClick, padding = if (grid) 14.dp else 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(NbIcons.Folder, null, Modifier.size(26.dp), tint = c.accent)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                NbText(folder.name, weight = FontWeight.SemiBold, maxLines = 1)
                NbText("$count " + ui("items"), size = NbType.Caption, color = c.text2, maxLines = 1)
            }
            Box {
                NbIconButton(NbIcons.More, ui("More"), { menu = true }, size = 30.dp, tint = c.text2)
                NbMenu(menu, { menu = false }) {
                    NbMenuItem(ui("Rename"), { menu = false; onRename() }, NbIcons.Edit)
                    NbMenuItem(ui("Delete folder"), { menu = false; onDelete() }, NbIcons.Trash, destructive = true)
                }
            }
        }
    }
}

@Composable
private fun NbFileCard(
    file: NbFileItem,
    grid: Boolean,
    selected: Boolean,
    selecting: Boolean,
    showFolder: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpen: () -> Unit,
    onOpenWith: () -> Unit,
    onAddToLibrary: () -> Unit,
    onFavorite: () -> Unit,
    onDetails: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = LocalNb.current
    var menu by remember { mutableStateOf(false) }
    val meta = buildString {
        if (file.missing) append(ui("Missing") + " · ")
        if (showFolder) nbParentFolder(file)?.let { append(it).append(" · ") }
        append(nbSize(file.size))
        append(" · ")
        append(nbDate(if (file.lastOpened > 0) file.lastOpened else file.added))
        if (file.kind == NbFileKind.PDF && file.pageCount > 0) append(" · ${file.pageCount} p")
    }
    val more: @Composable () -> Unit = {
        Box {
            NbIconButton(NbIcons.More, ui("More"), { menu = true }, size = 30.dp, tint = c.text2, enabled = !selecting)
            NbMenu(menu, { menu = false }) {
                NbMenuItem(ui("Open"), { menu = false; onOpen() }, NbIcons.Open)
                NbMenuItem(ui("Open with…"), { menu = false; onOpenWith() }, NbIcons.Share)
                if (file.discovered) NbMenuItem(ui("Add to Documents"), { menu = false; onAddToLibrary() }, NbIcons.Plus)
                NbMenuItem(if (file.favorite) ui("Remove from favorites") else ui("Add to favorites"), { menu = false; onFavorite() }, NbIcons.Star)
                NbMenuItem(ui("Notes and details"), { menu = false; onDetails() }, NbIcons.Info)
                NbMenuItem(ui("Rename"), { menu = false; onRename() }, NbIcons.Edit)
                NbMenuItem(ui("Move to folder"), { menu = false; onMove() }, NbIcons.Move)
                NbMenuItem(ui("Remove"), { menu = false; onRemove() }, NbIcons.Trash, destructive = true)
            }
        }
    }
    val star: @Composable () -> Unit = {
        if (file.favorite) Icon(NbIcons.Star, null, Modifier.size(14.dp), tint = c.caution)
    }

    if (grid) {
        NbCard(Modifier.fillMaxWidth(), onClick = onClick, onLongClick = onLongClick, selected = selected, padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NbFileBadge(file, 36.dp)
                Spacer(Modifier.weight(1f))
                star()
                if (file.note.isNotBlank()) Icon(NbIcons.Note, null, Modifier.padding(start = 6.dp).size(14.dp), tint = c.accent)
                more()
            }
            Spacer(Modifier.height(8.dp))
            NbText(file.name, weight = FontWeight.SemiBold, maxLines = 2)
            Spacer(Modifier.height(2.dp))
            NbText(meta, size = NbType.Caption, color = if (file.missing) c.critical else c.text2, maxLines = 1)
        }
    } else {
        NbCard(Modifier.fillMaxWidth(), onClick = onClick, onLongClick = onLongClick, selected = selected, padding = 10.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NbFileBadge(file, 36.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    NbText(file.name, weight = FontWeight.SemiBold, maxLines = 1)
                    NbText(meta, size = NbType.Caption, color = if (file.missing) c.critical else c.text2, maxLines = 1)
                }
                star()
                if (file.note.isNotBlank()) Icon(NbIcons.Note, null, Modifier.padding(start = 6.dp).size(14.dp), tint = c.accent)
                more()
            }
        }
    }
}

@Composable
private fun NbFileDetails(file: NbFileItem, onOpen: () -> Unit, onClose: () -> Unit) {
    val c = LocalNb.current
    var note by remember(file.id) { mutableStateOf(file.note) }
    val location = when {
        file.ownedPath != null -> ui("Notebook storage")
        else -> Uri.parse(file.uriString).let { it.path ?: file.uriString }
    }
    NbDialog(file.name, onClose, confirmText = ui("Open"), onConfirm = onOpen, cancelText = ui("Close")) {
        @Composable
        fun row(label: String, value: String) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                NbText(label, Modifier.width(96.dp), size = NbType.Caption, color = c.text2)
                NbText(value, Modifier.weight(1f), size = NbType.Caption, maxLines = 3)
            }
        }
        row(ui("Type"), nbBadgeLabel(file))
        row(ui("Size"), nbSize(file.size))
        row(ui("Location"), location)
        row(ui("Added"), nbFullDate(file.added))
        row(ui("Last opened"), nbFullDate(file.lastOpened))
        if (file.kind == NbFileKind.PDF && file.pageCount > 0) row(ui("Pages"), "${file.pageCount}")
        if (file.bookmarks.isNotEmpty()) row(ui("Bookmarks"), file.bookmarks.joinToString { "${it + 1}" })
        Spacer(Modifier.height(12.dp))
        NbSectionTitle(ui("Note"))
        NbTextField(
            note, { note = it; NbStore.updateFile(file.id) { f -> f.copy(note = it) } },
            Modifier.fillMaxWidth(), placeholder = ui("Add a note about this file…"), singleLine = false, minLines = 4,
        )
    }
}
