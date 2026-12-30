package io.github.norbertweb.bluebird.notebook

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.norbertweb.bluebird.i18n.ui
import java.util.Calendar

// ============================================================================================
// NbHome.kt — Home dashboard, global search results and the Trash.
// ============================================================================================

@Composable
internal fun NbHome(
    compact: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onMenu: (() -> Unit)?,
    onOpenNote: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    onNavigate: (NbSection) -> Unit,
) {
    val c = LocalNb.current
    val context = LocalContext.current
    val toasts = LocalNbToasts.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        var added = 0
        uris.forEach { if (nbImport(context, it, null) != null) added++ }
        toasts.show(if (added > 0) ui(context, "Added") + " $added" else ui(context, "Those file types can't be opened here"))
        if (added > 0) onNavigate(NbSection.DOCUMENTS)
    }

    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> ui("Good morning")
        hour < 18 -> ui("Good afternoon")
        else -> ui("Good evening")
    }
    val recentFiles = NbStore.files.filter { !it.trashed && it.lastOpened > 0 }.sortedByDescending { it.lastOpened }.take(8)
    val notes = sortedNotes(NbStore.notes.filter { !it.trashed }, NbNoteSort.MODIFIED).take(4)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.widthIn(max = 980.dp).fillMaxWidth().align(Alignment.CenterHorizontally)) {
            NbPageHeader(title = greeting, subtitle = ui("What would you like to do?"), large = true, onMenu = onMenu)
            Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (compact) NbSearchBox(query, onQuery, Modifier.fillMaxWidth(), placeholder = ui("Search notes and files"))

                // Quick actions
                val actions = listOf<Triple<ImageVector, String, () -> Unit>>(
                    Triple(NbIcons.Note, ui("New note"), { onOpenNote(NbStore.addNote(null).id) }),
                    Triple(NbIcons.Checklist, ui("New checklist"), { onOpenNote(NbStore.addNote(null, checklist = true).id) }),
                    Triple(
                        NbIcons.DocPlus, ui("New document"),
                        { onOpenFile(NbStore.createOwnedDocument(ui(context, "Untitled document"), NbFileKind.WDOC, null).id) },
                    ),
                    Triple(NbIcons.Open, ui("Add files"), { picker.launch(NbPickerMimeTypes) }),
                )
                if (compact) {
                    actions.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { (icon, label, run) -> NbActionCard(icon, label, run, Modifier.weight(1f)) }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        actions.forEach { (icon, label, run) -> NbActionCard(icon, label, run, Modifier.weight(1f)) }
                    }
                }

                // Scan recommendation: first-time invite, then a weekly nudge to rescan.
                val lastScan = NbStore.prefs.lastScan
                if (!NbScanner.running && (lastScan == 0L || NbScanner.isStale())) {
                    val canScan = NbScanner.hasAccess(context)
                    val days = ((System.currentTimeMillis() - lastScan) / (24L * 60 * 60 * 1000)).toInt()
                    NbCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(NbIcons.Scan, null, Modifier.size(18.dp), tint = c.accent)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                NbText(
                                    if (lastScan == 0L) ui("Find all your documents") else ui("Time to rescan"),
                                    weight = FontWeight.SemiBold,
                                )
                                NbText(
                                    if (lastScan == 0L) ui("Scan this device for PDFs, documents and other files.")
                                    else ui("Your last scan was") + " $days " + ui("days ago. Files change, so rescan to keep your library accurate."),
                                    size = NbType.Caption, color = c.text2,
                                )
                            }
                            NbButton(
                                if (canScan) ui("Scan now") else ui("Set up"),
                                { if (canScan) nbRunScan(context, toasts); onNavigate(NbSection.DEVICE) },
                                accent = true,
                            )
                        }
                    }
                }

                // Continue reading / editing
                Column {
                    NbSectionTitle(ui("Continue where you left off"))
                    if (recentFiles.isEmpty()) {
                        NbCard(Modifier.fillMaxWidth()) {
                            NbText(ui("Files you open will appear here so you can jump straight back in."), color = c.text2)
                        }
                    } else {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            recentFiles.forEach { f -> NbRecentFileCard(f) { onOpenFile(f.id) } }
                        }
                    }
                }

                // Notes
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NbSectionTitle(ui("Notes"), Modifier.weight(1f))
                        if (notes.isNotEmpty()) NbText(ui("See all"), Modifier.clip(NbShapes.Control).clickable { onNavigate(NbSection.NOTES) }.padding(8.dp), color = c.accent)
                    }
                    if (notes.isEmpty()) {
                        NbCard(Modifier.fillMaxWidth()) {
                            NbText(ui("No notes yet. Create one to capture a thought, a list or an idea."), color = c.text2)
                        }
                    } else if (compact) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            notes.forEach { n -> NbNoteCard(n, false) { onOpenNote(n.id) } }
                        }
                    } else {
                        notes.chunked(2).forEach { pair ->
                            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { n -> Box(Modifier.weight(1f)) { NbNoteCard(n, false) { onOpenNote(n.id) } } }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Overview
                Column {
                    NbSectionTitle(ui("Overview"))
                    val live = NbStore.files.filter { !it.trashed }
                    val stats = listOf(
                        ui("Notes") to NbStore.notes.count { !it.trashed },
                        ui("Documents") to live.count { it.kind == NbFileKind.WDOC || it.kind == NbFileKind.TEXT },
                        "PDF" to live.count { it.kind == NbFileKind.PDF },
                        ui("Favorites") to live.count { it.favorite },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        stats.forEach { (label, value) ->
                            NbCard(Modifier.weight(1f), padding = 12.dp) {
                                NbText("$value", size = NbType.Subtitle, weight = FontWeight.SemiBold)
                                NbText(label, size = NbType.Caption, color = c.text2, maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun NbActionCard(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalNb.current
    NbCard(modifier, onClick = onClick, padding = 14.dp) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(18.dp), tint = c.accent)
        }
        Spacer(Modifier.height(10.dp))
        NbText(label, weight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun NbRecentFileCard(file: NbFileItem, onClick: () -> Unit) {
    val c = LocalNb.current
    NbCard(Modifier.width(210.dp), onClick = onClick, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NbFileBadge(file, 36.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                NbText(file.name, weight = FontWeight.SemiBold, maxLines = 1)
                NbText(nbDate(file.lastOpened), size = NbType.Caption, color = c.text2, maxLines = 1)
            }
        }
        if (file.kind == NbFileKind.PDF && file.pageCount > 0) {
            Spacer(Modifier.height(8.dp))
            NbText(ui("Page") + " ${file.lastPage + 1} / ${file.pageCount}", size = NbType.Caption, color = c.text3)
        }
    }
}

// ── search ───────────────────────────────────────────────────────────────────

@Composable
internal fun NbSearchResults(
    query: String,
    onQuery: (String) -> Unit,
    onMenu: (() -> Unit)?,
    onOpenNote: (String) -> Unit,
    onOpenFile: (String) -> Unit,
) {
    val c = LocalNb.current
    val notes = NbStore.notes.filter {
        !it.trashed && (it.title.contains(query, true) || it.body.contains(query, true) || it.items.any { i -> i.text.contains(query, true) })
    }
    val files = NbStore.files.filter { !it.trashed && (it.name.contains(query, true) || it.note.contains(query, true) || it.pageNotes.any { p -> p.text.contains(query, true) }) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.widthIn(max = 980.dp).fillMaxWidth().align(Alignment.CenterHorizontally)) {
            NbPageHeader(title = ui("Search"), subtitle = "${notes.size + files.size} " + ui("results"), large = true, onMenu = onMenu)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NbSearchBox(query, onQuery, Modifier.fillMaxWidth(), placeholder = ui("Search notes and files"))
                if (notes.isEmpty() && files.isEmpty()) {
                    NbEmptyState(NbIcons.Search, ui("Nothing found"), ui("Try a different word."))
                }
                if (files.isNotEmpty()) {
                    NbSectionTitle(ui("Files"), Modifier.padding(top = 8.dp))
                    files.forEach { f ->
                        NbCard(Modifier.fillMaxWidth(), onClick = { onOpenFile(f.id) }, padding = 10.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NbFileBadge(f, 36.dp)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    NbText(f.name, weight = FontWeight.SemiBold, maxLines = 1)
                                    if (f.note.contains(query, true)) NbText(f.note, size = NbType.Caption, color = c.text2, maxLines = 1)
                                    else NbText(nbSize(f.size) + " · " + nbDate(f.lastOpened.takeIf { it > 0 } ?: f.added), size = NbType.Caption, color = c.text2, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                if (notes.isNotEmpty()) {
                    NbSectionTitle(ui("Notes"), Modifier.padding(top = 8.dp))
                    notes.forEach { n -> NbNoteCard(n, false) { onOpenNote(n.id) } }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ── trash ────────────────────────────────────────────────────────────────────

@Composable
internal fun NbTrashScreen(onMenu: (() -> Unit)?) {
    val c = LocalNb.current
    val toasts = LocalNbToasts.current
    val context = LocalContext.current
    var confirmEmpty by remember { mutableStateOf(false) }
    val notes = NbStore.notes.filter { it.trashed }.sortedByDescending { it.modified }
    val files = NbStore.files.filter { it.trashed }.sortedByDescending { it.added }
    val empty = notes.isEmpty() && files.isEmpty()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(Modifier.widthIn(max = 980.dp).fillMaxWidth().align(Alignment.CenterHorizontally)) {
                NbPageHeader(
                    title = ui("Trash"), large = true, onMenu = onMenu,
                    subtitle = ui("Removing a file only removes it from the library. Your original file is not touched."),
                    actions = { if (!empty) NbButton(ui("Empty trash"), { confirmEmpty = true }, destructive = true, icon = NbIcons.Trash) },
                )
                if (empty) {
                    NbEmptyState(NbIcons.Trash, ui("Trash is empty"), ui("Notes and files you remove show up here."))
                }
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    notes.forEach { n ->
                        NbCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(NbIcons.Note, null, Modifier.size(20.dp), tint = c.text2)
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    NbText(n.title.ifBlank { ui("Untitled note") }, weight = FontWeight.SemiBold, maxLines = 1)
                                    NbText(ui("Note") + " · " + nbDate(n.modified), size = NbType.Caption, color = c.text2)
                                }
                                NbIconButton(NbIcons.Restore, ui("Restore"), { NbStore.restoreNote(n.id) }, tint = c.accent)
                                NbIconButton(NbIcons.Trash, ui("Delete forever"), { NbStore.deleteNoteForever(n.id) }, tint = c.critical)
                            }
                        }
                    }
                    files.forEach { f ->
                        NbCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NbFileBadge(f, 32.dp)
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    NbText(f.name, weight = FontWeight.SemiBold, maxLines = 1)
                                    NbText(
                                        when {
                                            f.ownedPath != null -> ui("Created in Notebook · deleting removes the file")
                                            f.discovered -> ui("Found by scan · deleting hides it from the library")
                                            else -> ui("Library entry only")
                                        },
                                        size = NbType.Caption, color = c.text2, maxLines = 1,
                                    )
                                }
                                NbIconButton(NbIcons.Restore, ui("Restore"), { NbStore.restoreFile(f.id) }, tint = c.accent)
                                NbIconButton(NbIcons.Trash, ui("Delete forever"), { NbStore.deleteFileForever(f.id) }, tint = c.critical)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        if (confirmEmpty) {
            NbDialog(
                ui("Empty trash?"), { confirmEmpty = false }, confirmText = ui("Empty trash"), destructive = true,
                onConfirm = { NbStore.emptyTrash(); confirmEmpty = false; toasts.show(ui(context, "Trash emptied")) },
            ) {
                NbText(ui("Notes will be deleted for good. Files created in Notebook are deleted too; files you added from your device stay where they are."), color = c.text2)
            }
        }
    }
}
