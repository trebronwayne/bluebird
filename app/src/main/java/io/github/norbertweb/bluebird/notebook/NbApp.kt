package io.github.norbertweb.bluebird.notebook

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import kotlinx.coroutines.delay
import io.github.norbertweb.bluebird.i18n.ui
import java.io.File

// ============================================================================================
// NbApp.kt — the Notebook shell.
//
// Wide window  → Windows 11 NavigationView "expanded": a 280 dp pane on the left.
// Narrow window → "minimal": a hamburger opens the same pane as a drawer.
// Opening a PDF or document takes over the whole window (reader / editor) and Back returns.
// ============================================================================================

internal enum class NbSection { HOME, NOTES, DOCUMENTS, PDFS, DEVICE, RECENT, FAVORITES, TRASH }

private data class NbNav(
    val section: NbSection = NbSection.HOME,
    val notebookId: String? = null,
    val folderId: String? = null,
)

/**
 * Entry point of the Notebook (formerly called Word Impress).
 * [initialPath] is a file the launcher asked us to open (from File Explorer, a desktop icon, …).
 */
@Composable
fun NotebookApp(isDark: Boolean, initialPath: String = "") {
    val context = LocalContext.current
    remember { NbStore.init(context); true }
    val colors = remember(isDark) { nbColors(isDark) }
    val toasts = remember { NbToasts() }

    // Make sure a pending save is written when the window goes away.
    DisposableEffect(Unit) { onDispose { NbStore.flushNow() } }

    // Keep the library in sync: once the user has scanned, rescan quietly (at most once a day).
    LaunchedEffect(Unit) {
        delay(1500)
        if (NbScanner.shouldAutoScan() && NbScanner.hasAccess(context)) nbRunScan(context, toasts, silent = true)
    }

    CompositionLocalProvider(LocalNb provides colors, LocalNbToasts provides toasts) {
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.base).navigationBarsPadding()) {
            val wide = maxWidth >= 720.dp
            CompositionLocalProvider(LocalNbCompact provides !wide) {
                NbShell(wide = wide, initialPath = initialPath)
                NbToastHost(Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun NbShell(wide: Boolean, initialPath: String) {
    val c = LocalNb.current
    val context = LocalContext.current
    val toasts = LocalNbToasts.current

    var nav by remember { mutableStateOf(NbNav()) }
    var openFileId by remember { mutableStateOf<String?>(null) }
    var noteToSelect by remember { mutableStateOf<String?>(null) }
    var drawer by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var newNotebook by remember { mutableStateOf(false) }
    var newFolder by remember { mutableStateOf(false) }
    var renameNotebook by remember { mutableStateOf<NbNotebook?>(null) }
    var deleteNotebook by remember { mutableStateOf<NbNotebook?>(null) }

    /**
     * The one way every screen opens a file: checks it still exists, sends PDFs to the reader,
     * documents and text to the editor, and other types to whichever app handles them.
     */
    fun openFile(id: String) {
        val f = NbStore.fileById(id) ?: return
        if (!nbExists(f)) {
            NbStore.markMissing(id, true)
            toasts.show(ui(context, "This file is no longer on the device"), ui(context, "Rescan")) { nbRunScan(context, toasts) }
            return
        }
        if (f.missing) NbStore.markMissing(id, false)
        if (f.kind == NbFileKind.OTHER) {
            NbStore.markOpened(id)
            if (!nbOpenExternal(context, f)) toasts.show(ui(context, "No app can open this file"))
            return
        }
        openFileId = id
    }

    // A file handed to us by the launcher: add it to the library and open it straight away.
    LaunchedEffect(initialPath) {
        if (initialPath.isNotBlank()) {
            val uri = nbResolveUri(initialPath)
            val item = uri?.let { nbImport(context, it, null) }
            if (item != null) openFile(item.id)
            else toasts.show(ui(context, "This file type can't be opened in Notebook"))
        }
    }

    BackHandler(enabled = drawer) { drawer = false }
    BackHandler(enabled = openFileId != null) { openFileId = null }

    fun go(section: NbSection, notebookId: String? = null, folderId: String? = null) {
        nav = NbNav(section, notebookId, folderId)
        noteToSelect = null
        query = ""
        drawer = false
    }

    fun openNote(id: String) {
        noteToSelect = id
        nav = NbNav(NbSection.NOTES)
        query = ""
    }

    val menu: (() -> Unit)? = if (wide) null else ({ drawer = true })

    val viewing = openFileId
    if (viewing != null) {
        val file = NbStore.fileById(viewing)
        if (file?.kind == NbFileKind.PDF) NbPdfReader(viewing) { openFileId = null }
        else NbDocEditor(viewing) { openFileId = null }
        return
    }

    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            if (wide) {
                Box(Modifier.width(280.dp).fillMaxHeight().background(c.pane)) {
                    NbPane(
                        nav = nav, query = query, onQuery = { query = it },
                        onGo = ::go, onNewNotebook = { newNotebook = true }, onNewFolder = { newFolder = true },
                        onRenameNotebook = { renameNotebook = it }, onDeleteNotebook = { deleteNotebook = it },
                    )
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(c.divider))
            }

            Box(Modifier.weight(1f).fillMaxHeight()) {
                when {
                    query.isNotBlank() -> NbSearchResults(query, { query = it }, menu, ::openNote, ::openFile)
                    else -> when (nav.section) {
                        NbSection.HOME -> NbHome(
                            compact = !wide, query = query, onQuery = { query = it }, onMenu = menu,
                            onOpenNote = ::openNote, onOpenFile = ::openFile, onNavigate = { go(it) },
                        )
                        NbSection.NOTES -> NbNotesScreen(nav.notebookId, noteToSelect, menu) { openFile(it) }
                        NbSection.DOCUMENTS -> NbLibraryScreen(
                            NbLibMode.DOCUMENTS, nav.folderId, { f -> nav = nav.copy(folderId = f) }, menu, ::openFile,
                        )
                        NbSection.PDFS -> NbLibraryScreen(NbLibMode.PDFS, null, {}, menu, ::openFile)
                        NbSection.DEVICE -> NbLibraryScreen(NbLibMode.DEVICE, null, {}, menu, ::openFile)
                        NbSection.RECENT -> NbLibraryScreen(NbLibMode.RECENT, null, {}, menu, ::openFile)
                        NbSection.FAVORITES -> NbLibraryScreen(NbLibMode.FAVORITES, null, {}, menu, ::openFile)
                        NbSection.TRASH -> NbTrashScreen(menu)
                    }
                }
            }
        }

        // Drawer (narrow windows)
        if (!wide && drawer) {
            Box(
                Modifier.fillMaxSize().background(c.scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { drawer = false },
            )
            Box(Modifier.width(300.dp).fillMaxHeight().background(c.pane)) {
                NbPane(
                    nav = nav, query = query, onQuery = { query = it },
                    onGo = ::go, onNewNotebook = { newNotebook = true }, onNewFolder = { newFolder = true },
                    onRenameNotebook = { renameNotebook = it }, onDeleteNotebook = { deleteNotebook = it },
                )
            }
        }

        // Pane dialogs
        if (newNotebook) {
            var name by remember { mutableStateOf("") }
            NbDialog(ui("New notebook"), { newNotebook = false }, confirmText = ui("Create"), confirmEnabled = name.isNotBlank(),
                onConfirm = { val nb = NbStore.addNotebook(name); newNotebook = false; go(NbSection.NOTES, nb.id) }) {
                NbTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = ui("Notebook name"))
            }
        }
        if (newFolder) {
            var name by remember { mutableStateOf("") }
            NbDialog(ui("New folder"), { newFolder = false }, confirmText = ui("Create"), confirmEnabled = name.isNotBlank(),
                onConfirm = { val f = NbStore.addFolder(name, null); newFolder = false; go(NbSection.DOCUMENTS, folderId = f.id) }) {
                NbTextField(name, { name = it }, Modifier.fillMaxWidth(), placeholder = ui("Folder name"))
            }
        }
        renameNotebook?.let { nb ->
            var name by remember(nb.id) { mutableStateOf(nb.name) }
            NbDialog(ui("Rename notebook"), { renameNotebook = null }, confirmText = ui("Rename"), confirmEnabled = name.isNotBlank(),
                onConfirm = { NbStore.renameNotebook(nb.id, name); renameNotebook = null }) {
                NbTextField(name, { name = it }, Modifier.fillMaxWidth())
            }
        }
        deleteNotebook?.let { nb ->
            NbDialog(ui("Delete notebook?"), { deleteNotebook = null }, confirmText = ui("Delete"), destructive = true,
                onConfirm = {
                    NbStore.deleteNotebook(nb.id)
                    deleteNotebook = null
                    if (nav.notebookId == nb.id) go(NbSection.NOTES)
                }) {
                NbText(ui("The notes inside are kept. They just won't belong to a notebook any more."), color = c.text2)
            }
        }
    }
}

// ── page header (shared by every screen) ─────────────────────────────────────

@Composable
internal fun NbPageHeader(
    title: String,
    onMenu: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    large: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = LocalNb.current
    val compact = LocalNbCompact.current
    Row(
        modifier.fillMaxWidth().padding(start = if (onMenu != null) 8.dp else 20.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onMenu != null) NbIconButton(NbIcons.Hamburger, ui("Menu"), onMenu)
        Column(Modifier.weight(1f).padding(horizontal = if (onMenu != null) 8.dp else 0.dp)) {
            NbText(
                title,
                size = if (large) (if (compact) NbType.TitleCompact else NbType.Title) else NbType.Subtitle,
                weight = FontWeight.SemiBold, maxLines = 1,
            )
            if (subtitle != null) NbText(subtitle, size = NbType.Caption, color = c.text2, maxLines = 2)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), content = actions)
    }
}

// ── navigation pane ──────────────────────────────────────────────────────────

@Composable
private fun NbPane(
    nav: NbNav,
    query: String,
    onQuery: (String) -> Unit,
    onGo: (NbSection, String?, String?) -> Unit,
    onNewNotebook: () -> Unit,
    onNewFolder: () -> Unit,
    onRenameNotebook: (NbNotebook) -> Unit,
    onDeleteNotebook: (NbNotebook) -> Unit,
) {
    val c = LocalNb.current
    val noteCount = NbStore.notes.count { !it.trashed }
    val trashCount = NbStore.notes.count { it.trashed } + NbStore.files.count { it.trashed }
    val rootFolders = NbStore.folders.filter { it.parentId == null }.sortedBy { it.name.lowercase() }

    fun isIn(section: NbSection) = nav.section == section && query.isBlank()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 12.dp)) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(NbIcons.Note, null, Modifier.size(22.dp), tint = c.accent)
            NbText(ui("Notebook"), Modifier.padding(start = 10.dp), size = NbType.BodyLarge, weight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        NbSearchBox(query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 4.dp), placeholder = ui("Search"))
        Spacer(Modifier.height(10.dp))

        NbNavItem(NbIcons.Home, ui("Home"), isIn(NbSection.HOME)) { onGo(NbSection.HOME, null, null) }
        NbNavItem(NbIcons.Note, ui("Notes"), isIn(NbSection.NOTES) && nav.notebookId == null, badge = noteCount) { onGo(NbSection.NOTES, null, null) }
        NbNavItem(NbIcons.Doc, ui("Documents"), isIn(NbSection.DOCUMENTS) && nav.folderId == null) { onGo(NbSection.DOCUMENTS, null, null) }
        NbNavItem(NbIcons.Pages, "PDF", isIn(NbSection.PDFS)) { onGo(NbSection.PDFS, null, null) }
        NbNavItem(
            NbIcons.Scan, ui("On this device"), isIn(NbSection.DEVICE),
            badge = NbStore.files.count { !it.trashed && it.discovered },
        ) { onGo(NbSection.DEVICE, null, null) }
        NbNavItem(NbIcons.Restore, ui("Recent"), isIn(NbSection.RECENT)) { onGo(NbSection.RECENT, null, null) }
        NbNavItem(NbIcons.Star, ui("Favorites"), isIn(NbSection.FAVORITES)) { onGo(NbSection.FAVORITES, null, null) }

        NbPaneHeading(ui("Notebooks"), onAdd = onNewNotebook, addDesc = ui("New notebook"))
        if (NbStore.notebooks.isEmpty()) NbText(ui("Group related notes together."), Modifier.padding(horizontal = 12.dp, vertical = 4.dp), size = NbType.Caption, color = c.text3)
        NbStore.notebooks.forEach { nb ->
            key(nb.id) {
                var menu by remember { mutableStateOf(false) }
                NbNavItem(
                    NbIcons.Folder, nb.name, isIn(NbSection.NOTES) && nav.notebookId == nb.id,
                    badge = NbStore.notes.count { !it.trashed && it.notebookId == nb.id },
                    trailing = {
                        Box {
                            NbIconButton(NbIcons.More, ui("More"), { menu = true }, size = 28.dp, tint = c.text3)
                            NbMenu(menu, { menu = false }) {
                                NbMenuItem(ui("Rename"), { menu = false; onRenameNotebook(nb) }, NbIcons.Edit)
                                NbMenuItem(ui("Delete notebook"), { menu = false; onDeleteNotebook(nb) }, NbIcons.Trash, destructive = true)
                            }
                        }
                    },
                ) { onGo(NbSection.NOTES, nb.id, null) }
            }
        }

        NbPaneHeading(ui("Folders"), onAdd = onNewFolder, addDesc = ui("New folder"))
        if (rootFolders.isEmpty()) NbText(ui("Organise your files into folders."), Modifier.padding(horizontal = 12.dp, vertical = 4.dp), size = NbType.Caption, color = c.text3)
        rootFolders.forEach { f ->
            NbNavItem(NbIcons.Folder, f.name, isIn(NbSection.DOCUMENTS) && nav.folderId == f.id) { onGo(NbSection.DOCUMENTS, null, f.id) }
        }

        Spacer(Modifier.height(12.dp))
        NbNavItem(NbIcons.Trash, ui("Trash"), isIn(NbSection.TRASH), badge = trashCount.takeIf { it > 0 }) { onGo(NbSection.TRASH, null, null) }
    }
}

@Composable
private fun NbPaneHeading(text: String, onAdd: () -> Unit, addDesc: String) {
    val c = LocalNb.current
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 16.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        NbText(text, Modifier.weight(1f), size = NbType.Caption, color = c.text2, weight = FontWeight.SemiBold)
        NbIconButton(NbIcons.Plus, addDesc, onAdd, size = 28.dp, tint = c.text2)
    }
}

/** Windows 11 NavigationViewItem: rounded row, subtle fill when selected, accent pill on the left edge. */
@Composable
private fun NbNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badge: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = LocalNb.current
    Box(
        Modifier.fillMaxWidth().padding(vertical = 1.dp).height(40.dp).clip(NbShapes.Control)
            .background(if (selected) c.navSelected else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (selected) {
            Box(Modifier.padding(start = 0.dp).width(3.dp).height(16.dp).clip(RoundedCornerShape(2.dp)).background(c.accent))
        }
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(18.dp), tint = if (selected) c.accent else c.text1)
            NbText(label, Modifier.weight(1f).padding(horizontal = 12.dp), color = c.text1, maxLines = 1, weight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            if (badge != null && badge > 0) NbText("$badge", Modifier.padding(end = 8.dp), size = NbType.Caption, color = c.text3)
            trailing?.invoke()
        }
    }
}
