package io.github.norbertweb.bluebird.notebook

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.norbertweb.bluebird.wordprocessor.WordDocument
import io.github.norbertweb.bluebird.wordprocessor.serializeDocumentZip
import io.github.norbertweb.bluebird.wordprocessor.syncEditorTextToDocument
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

// ============================================================================================
// NbStore.kt — the Notebook's data model and its one source of truth.
//
// Everything is immutable data classes held in snapshot-state lists, replaced by id on change, so
// Compose recomposes exactly what changed. Persistence is a single JSON file in app storage,
// written atomically and debounced (see scheduleSave). Documents themselves are NOT stored here:
// the library only keeps a reference (uri) plus the user's organisation data (folder, favourite,
// notes, bookmarks) so the actual files stay normal files.
// ============================================================================================

internal enum class NbFileKind { WDOC, PDF, TEXT, OTHER }

internal enum class NbSort(val label: String) {
    NAME("Name"), ADDED("Date added"), OPENED("Last opened"), SIZE("Size")
}

internal enum class NbNoteSort(val label: String) {
    MODIFIED("Date modified"), CREATED("Date created"), TITLE("Title")
}

internal fun newId(): String = UUID.randomUUID().toString()

internal data class NbNotebook(val id: String = newId(), val name: String, val created: Long = System.currentTimeMillis())

internal data class NbCheckItem(val id: String = newId(), val text: String = "", val done: Boolean = false)

internal data class NbNote(
    val id: String = newId(),
    val notebookId: String? = null,
    val title: String = "",
    val body: String = "",
    val isChecklist: Boolean = false,
    val items: List<NbCheckItem> = emptyList(),
    val colorIndex: Int = 0,
    val pinned: Boolean = false,
    val trashed: Boolean = false,
    val created: Long = System.currentTimeMillis(),
    val modified: Long = System.currentTimeMillis(),
)

internal data class NbFolder(
    val id: String = newId(),
    val name: String,
    val parentId: String? = null,
    val created: Long = System.currentTimeMillis(),
)

internal data class NbPageNote(val page: Int, val text: String)

internal data class NbFileItem(
    val id: String = newId(),
    val uriString: String,
    val name: String,
    val kind: NbFileKind,
    val folderId: String? = null,
    val favorite: Boolean = false,
    val trashed: Boolean = false,
    val added: Long = System.currentTimeMillis(),
    val lastOpened: Long = 0L,
    val size: Long = 0L,
    /** Absolute path when the file lives in the Notebook's own storage (created here). */
    val ownedPath: String? = null,
    /** "File note": free text attached to the file itself. */
    val note: String = "",
    val pageNotes: List<NbPageNote> = emptyList(),
    val bookmarks: List<Int> = emptyList(),
    val lastPage: Int = 0,
    val pageCount: Int = 0,
    /** Found by a device scan (as opposed to added or created by the user). */
    val discovered: Boolean = false,
    /** The file was not found on disk at the last check. */
    val missing: Boolean = false,
    /** File's last-modified time on disk, from the scan. */
    val modified: Long = 0L,
)

internal data class NbPrefs(
    val libGrid: Boolean = true,
    val libSort: NbSort = NbSort.OPENED,
    val notesSort: NbNoteSort = NbNoteSort.MODIFIED,
    val autoScan: Boolean = true,
    val lastScan: Long = 0L,
    val scanTotal: Int = 0,
    val scanAdded: Int = 0,
    val scanRemoved: Int = 0,
    val scanMs: Long = 0L,
)

/** What a scan changed; shown to the user afterwards. */
internal data class NbScanDiff(
    val total: Int, val pdfs: Int, val docs: Int, val others: Int,
    val added: Int, val removed: Int, val updated: Int, val missing: Int, val durationMs: Long,
)

internal data class NbScanFile(val path: String, val size: Long, val modified: Long, val kind: NbFileKind)

internal object NbStore {
    val notebooks = mutableStateListOf<NbNotebook>()
    val notes = mutableStateListOf<NbNote>()
    val folders = mutableStateListOf<NbFolder>()
    val files = mutableStateListOf<NbFileItem>()
    var prefs by mutableStateOf(NbPrefs())
        private set

    /** Scanned files the user deleted for good: a rescan must not bring them back. */
    val ignored = mutableStateListOf<String>()

    /** Survives the Notebook window closing so a pending save always completes. */
    val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var loaded = false
    private lateinit var root: File
    private var saveJob: Job? = null

    val documentsDir: File get() = File(root, "documents").apply { mkdirs() }

    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        root = File(context.applicationContext.filesDir, "notebook").apply { mkdirs() }
        val main = File(root, "notebook.json")
        val backup = File(root, "notebook.json.bak")
        if (main.exists() && !tryLoad(main)) {
            // The data file is damaged. Keep it for inspection and fall back to the last good copy.
            runCatching { main.copyTo(File(root, "notebook.corrupt-${System.currentTimeMillis()}.json"), overwrite = true) }
            if (!(backup.exists() && tryLoad(backup))) clearAll()
        }
        loaded = true
    }

    private fun clearAll() {
        notebooks.clear(); notes.clear(); folders.clear(); files.clear(); ignored.clear()
        prefs = NbPrefs()
    }

    private fun tryLoad(f: File): Boolean {
        clearAll()
        return runCatching { parse(f.readText()) }.isSuccess.also { ok -> if (!ok) clearAll() }
    }

    // ── persistence ─────────────────────────────────────────────────────────

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = ioScope.launch {
            delay(400)
            // Snapshot lists are safe to read from a background thread and their items are immutable,
            // so a large library (thousands of scanned files) never janks the UI while saving.
            writeAtomically(toJson())
        }
    }

    /** Writes immediately (used when a window is closing). */
    fun flushNow() {
        saveJob?.cancel()
        val json = toJson()
        ioScope.launch { writeAtomically(json) }
    }

    private fun writeAtomically(json: String) {
        runCatching {
            val target = File(root, "notebook.json")
            val tmp = File(root, "notebook.json.tmp")
            tmp.writeText(json)
            // Keep the previous version as a safety net before replacing it.
            if (target.exists()) runCatching { target.copyTo(File(root, "notebook.json.bak"), overwrite = true) }
            if (!tmp.renameTo(target)) {
                target.delete()
                tmp.renameTo(target)
            }
        }
    }

    private fun toJson(): String = JSONObject().apply {
        put("version", 1)
        put("prefs", JSONObject().apply {
            put("libGrid", prefs.libGrid)
            put("libSort", prefs.libSort.name)
            put("notesSort", prefs.notesSort.name)
            put("autoScan", prefs.autoScan)
            put("lastScan", prefs.lastScan)
            put("scanTotal", prefs.scanTotal)
            put("scanAdded", prefs.scanAdded)
            put("scanRemoved", prefs.scanRemoved)
            put("scanMs", prefs.scanMs)
        })
        put("ignored", JSONArray().also { arr -> ignored.forEach { arr.put(it) } })
        put("notebooks", JSONArray().also { arr ->
            notebooks.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("created", it.created)) }
        })
        put("folders", JSONArray().also { arr ->
            folders.forEach {
                arr.put(JSONObject().put("id", it.id).put("name", it.name).put("parentId", it.parentId ?: JSONObject.NULL).put("created", it.created))
            }
        })
        put("notes", JSONArray().also { arr ->
            notes.forEach { n ->
                arr.put(JSONObject().apply {
                    put("id", n.id); put("notebookId", n.notebookId ?: JSONObject.NULL)
                    put("title", n.title); put("body", n.body); put("isChecklist", n.isChecklist)
                    put("items", JSONArray().also { a ->
                        n.items.forEach { a.put(JSONObject().put("id", it.id).put("text", it.text).put("done", it.done)) }
                    })
                    put("color", n.colorIndex); put("pinned", n.pinned); put("trashed", n.trashed)
                    put("created", n.created); put("modified", n.modified)
                })
            }
        })
        put("files", JSONArray().also { arr ->
            files.forEach { f ->
                arr.put(JSONObject().apply {
                    put("id", f.id); put("uri", f.uriString); put("name", f.name); put("kind", f.kind.name)
                    put("folderId", f.folderId ?: JSONObject.NULL)
                    put("favorite", f.favorite); put("trashed", f.trashed)
                    put("added", f.added); put("lastOpened", f.lastOpened); put("size", f.size)
                    put("ownedPath", f.ownedPath ?: JSONObject.NULL)
                    put("note", f.note)
                    put("pageNotes", JSONArray().also { a ->
                        f.pageNotes.forEach { a.put(JSONObject().put("page", it.page).put("text", it.text)) }
                    })
                    put("bookmarks", JSONArray().also { a -> f.bookmarks.forEach { a.put(it) } })
                    put("lastPage", f.lastPage); put("pageCount", f.pageCount)
                    put("discovered", f.discovered); put("missing", f.missing); put("modified", f.modified)
                })
            }
        })
    }.toString()

    private fun JSONObject.strOrNull(key: String): String? =
        if (isNull(key) || !has(key)) null else optString(key).takeIf { it.isNotEmpty() }

    private fun parse(text: String) {
        if (text.isBlank()) return
        val root = JSONObject(text)
        root.optJSONObject("prefs")?.let { p ->
            prefs = NbPrefs(
                libGrid = p.optBoolean("libGrid", true),
                libSort = runCatching { NbSort.valueOf(p.optString("libSort")) }.getOrDefault(NbSort.OPENED),
                notesSort = runCatching { NbNoteSort.valueOf(p.optString("notesSort")) }.getOrDefault(NbNoteSort.MODIFIED),
                autoScan = p.optBoolean("autoScan", true),
                lastScan = p.optLong("lastScan"), scanTotal = p.optInt("scanTotal"),
                scanAdded = p.optInt("scanAdded"), scanRemoved = p.optInt("scanRemoved"), scanMs = p.optLong("scanMs"),
            )
        }
        root.optJSONArray("ignored")?.let { a -> for (i in 0 until a.length()) ignored.add(a.getString(i)) }
        root.optJSONArray("notebooks")?.let { a ->
            for (i in 0 until a.length()) a.getJSONObject(i).let {
                notebooks.add(NbNotebook(it.getString("id"), it.optString("name"), it.optLong("created")))
            }
        }
        root.optJSONArray("folders")?.let { a ->
            for (i in 0 until a.length()) a.getJSONObject(i).let {
                folders.add(NbFolder(it.getString("id"), it.optString("name"), it.strOrNull("parentId"), it.optLong("created")))
            }
        }
        root.optJSONArray("notes")?.let { a ->
            for (i in 0 until a.length()) a.getJSONObject(i).let { o ->
                val items = mutableListOf<NbCheckItem>()
                o.optJSONArray("items")?.let { ia ->
                    for (j in 0 until ia.length()) ia.getJSONObject(j).let {
                        items.add(NbCheckItem(it.optString("id", newId()), it.optString("text"), it.optBoolean("done")))
                    }
                }
                notes.add(
                    NbNote(
                        id = o.getString("id"), notebookId = o.strOrNull("notebookId"),
                        title = o.optString("title"), body = o.optString("body"),
                        isChecklist = o.optBoolean("isChecklist"), items = items,
                        colorIndex = o.optInt("color"), pinned = o.optBoolean("pinned"),
                        trashed = o.optBoolean("trashed"),
                        created = o.optLong("created"), modified = o.optLong("modified"),
                    )
                )
            }
        }
        root.optJSONArray("files")?.let { a ->
            for (i in 0 until a.length()) a.getJSONObject(i).let { o ->
                val pageNotes = mutableListOf<NbPageNote>()
                o.optJSONArray("pageNotes")?.let { pa ->
                    for (j in 0 until pa.length()) pa.getJSONObject(j).let { pageNotes.add(NbPageNote(it.optInt("page"), it.optString("text"))) }
                }
                val bookmarks = mutableListOf<Int>()
                o.optJSONArray("bookmarks")?.let { ba -> for (j in 0 until ba.length()) bookmarks.add(ba.getInt(j)) }
                val kind = runCatching { NbFileKind.valueOf(o.optString("kind")) }.getOrNull() ?: return@let
                files.add(
                    NbFileItem(
                        id = o.getString("id"), uriString = o.getString("uri"), name = o.optString("name"), kind = kind,
                        folderId = o.strOrNull("folderId"), favorite = o.optBoolean("favorite"), trashed = o.optBoolean("trashed"),
                        added = o.optLong("added"), lastOpened = o.optLong("lastOpened"), size = o.optLong("size"),
                        ownedPath = o.strOrNull("ownedPath"), note = o.optString("note"),
                        pageNotes = pageNotes, bookmarks = bookmarks,
                        lastPage = o.optInt("lastPage"), pageCount = o.optInt("pageCount"),
                        discovered = o.optBoolean("discovered"), missing = o.optBoolean("missing"), modified = o.optLong("modified"),
                    )
                )
            }
        }
    }

    // ── prefs ───────────────────────────────────────────────────────────────

    fun updatePrefs(f: (NbPrefs) -> NbPrefs) {
        prefs = f(prefs)
        scheduleSave()
    }

    // ── notes ───────────────────────────────────────────────────────────────

    fun addNote(notebookId: String?, checklist: Boolean = false, title: String = "", body: String = ""): NbNote {
        val note = NbNote(
            notebookId = notebookId, isChecklist = checklist, title = title, body = body,
            items = if (checklist) listOf(NbCheckItem()) else emptyList(),
        )
        notes.add(0, note)
        scheduleSave()
        return note
    }

    fun updateNote(id: String, touch: Boolean = true, f: (NbNote) -> NbNote) {
        val i = notes.indexOfFirst { it.id == id }
        if (i < 0) return
        val updated = f(notes[i])
        notes[i] = if (touch) updated.copy(modified = System.currentTimeMillis()) else updated
        scheduleSave()
    }

    fun noteById(id: String?): NbNote? = if (id == null) null else notes.firstOrNull { it.id == id }

    fun trashNote(id: String) = updateNote(id, touch = false) { it.copy(trashed = true, pinned = false) }
    fun restoreNote(id: String) = updateNote(id, touch = false) { it.copy(trashed = false) }
    fun deleteNoteForever(id: String) {
        notes.removeAll { it.id == id }
        scheduleSave()
    }

    // ── notebooks ───────────────────────────────────────────────────────────

    fun addNotebook(name: String): NbNotebook {
        val nb = NbNotebook(name = name.trim().ifBlank { "Untitled notebook" })
        notebooks.add(nb)
        scheduleSave()
        return nb
    }

    fun renameNotebook(id: String, name: String) {
        val i = notebooks.indexOfFirst { it.id == id }
        if (i >= 0 && name.isNotBlank()) { notebooks[i] = notebooks[i].copy(name = name.trim()); scheduleSave() }
    }

    fun deleteNotebook(id: String) {
        notebooks.removeAll { it.id == id }
        for (i in notes.indices) if (notes[i].notebookId == id) notes[i] = notes[i].copy(notebookId = null)
        scheduleSave()
    }

    // ── folders ─────────────────────────────────────────────────────────────

    fun addFolder(name: String, parentId: String?): NbFolder {
        val folder = NbFolder(name = name.trim().ifBlank { "New folder" }, parentId = parentId)
        folders.add(folder)
        scheduleSave()
        return folder
    }

    fun renameFolder(id: String, name: String) {
        val i = folders.indexOfFirst { it.id == id }
        if (i >= 0 && name.isNotBlank()) { folders[i] = folders[i].copy(name = name.trim()); scheduleSave() }
    }

    /** Deleting a folder never deletes files: its contents move up to the parent folder. */
    fun deleteFolder(id: String) {
        val parent = folders.firstOrNull { it.id == id }?.parentId
        for (i in folders.indices) if (folders[i].parentId == id) folders[i] = folders[i].copy(parentId = parent)
        for (i in files.indices) if (files[i].folderId == id) files[i] = files[i].copy(folderId = parent)
        folders.removeAll { it.id == id }
        scheduleSave()
    }

    fun folderPath(id: String?): List<NbFolder> {
        val out = ArrayList<NbFolder>()
        var cur = id
        var guard = 0
        while (cur != null && guard++ < 32) {
            val f = folders.firstOrNull { it.id == cur } ?: break
            out.add(0, f)
            cur = f.parentId
        }
        return out
    }

    /** All folder ids that are [id] or live below it (used to stop a folder being moved into itself). */
    fun descendantsOf(id: String): Set<String> {
        val out = mutableSetOf(id)
        var changed = true
        while (changed) {
            changed = false
            folders.forEach { if (it.parentId in out && out.add(it.id)) changed = true }
        }
        return out
    }

    // ── files ───────────────────────────────────────────────────────────────

    fun fileById(id: String?): NbFileItem? = if (id == null) null else files.firstOrNull { it.id == id }
    fun findByUri(uri: String): NbFileItem? = files.firstOrNull { it.uriString == uri }

    fun addFile(item: NbFileItem): NbFileItem {
        files.add(0, item)
        scheduleSave()
        return item
    }

    fun updateFile(id: String, f: (NbFileItem) -> NbFileItem) {
        val i = files.indexOfFirst { it.id == id }
        if (i < 0) return
        files[i] = f(files[i])
        scheduleSave()
    }

    fun markOpened(id: String) = updateFile(id) { it.copy(lastOpened = System.currentTimeMillis(), trashed = false) }

    fun trashFile(id: String) = updateFile(id) { it.copy(trashed = true) }
    fun restoreFile(id: String) = updateFile(id) { it.copy(trashed = false) }

    /** Removes the library entry; also deletes the file itself if it was created inside the Notebook. */
    fun deleteFileForever(id: String) {
        val item = fileById(id) ?: return
        item.ownedPath?.let { path -> ioScope.launch { runCatching { File(path).delete() } } }
        if (item.discovered && item.ownedPath == null && item.uriString !in ignored) ignored.add(item.uriString)
        files.removeAll { it.id == id }
        scheduleSave()
    }

    /** Creates a brand-new, empty document inside the Notebook's own storage and adds it to the library. */
    fun createOwnedDocument(name: String, kind: NbFileKind, folderId: String?, initialText: String? = null): NbFileItem {
        val base = name.trim().ifBlank { "Untitled" }
        val ext = if (kind == NbFileKind.TEXT) ".txt" else ".wdoc"
        val file = File(documentsDir, "${newId()}$ext")
        val bytes = if (kind == NbFileKind.TEXT) {
            (initialText ?: "").toByteArray(Charsets.UTF_8)
        } else {
            val d = WordDocument(base)
            if (!initialText.isNullOrEmpty()) syncEditorTextToDocument(d, initialText)
            serializeDocumentZip(d)
        }
        runCatching { file.writeBytes(bytes) }
        return addFile(
            NbFileItem(
                uriString = android.net.Uri.fromFile(file).toString(),
                name = if (base.endsWith(ext, true)) base else base + ext,
                kind = kind, folderId = folderId, size = bytes.size.toLong(),
                ownedPath = file.absolutePath, lastOpened = System.currentTimeMillis(),
            )
        )
    }

    fun emptyTrash() {
        notes.filter { it.trashed }.forEach { n -> notes.removeAll { it.id == n.id } }
        files.filter { it.trashed }.forEach { deleteFileForever(it.id) }
        scheduleSave()
    }

    fun clearIgnored() {
        ignored.clear()
        scheduleSave()
    }

    fun markMissing(id: String, missing: Boolean) = updateFile(id) { if (it.missing == missing) it else it.copy(missing = missing) }

    /**
     * Merges the result of a device scan into the library (call on the main thread; it is O(n) and fast).
     *
     * - New files are added as "discovered".
     * - Known files get their size/date refreshed.
     * - Files that are really gone are detected by checking the disk, not by their absence from the
     *   scan, so a scan that skipped a folder can never wrongly remove anything. A gone file with no
     *   user data (note, favourite, bookmark, folder) is dropped; one with user data is kept and
     *   flagged "missing" so nothing the user wrote is lost.
     */
    fun applyScan(found: List<NbScanFile>, accessOk: Boolean, elapsedMs: Long): NbScanDiff {
        val foundByUri = HashMap<String, NbScanFile>(found.size * 2)
        found.forEach { foundByUri[android.net.Uri.fromFile(File(it.path)).toString()] = it }
        val ignoredSet = ignored.toHashSet()
        val seen = HashSet<String>()
        val next = ArrayList<NbFileItem>(files.size + found.size)
        var removed = 0
        var updated = 0
        var missingCount = 0
        for (item in files) {
            val hit = foundByUri[item.uriString]
            if (hit != null) {
                seen.add(item.uriString)
                if (item.size != hit.size || item.modified != hit.modified || item.missing) {
                    updated++
                    next.add(item.copy(size = hit.size, modified = hit.modified, missing = false))
                } else next.add(item)
                continue
            }
            if (!item.uriString.startsWith("file:") || !accessOk) { next.add(item); continue }
            val path = android.net.Uri.parse(item.uriString).path.orEmpty()
            if (File(path).exists()) { next.add(if (item.missing) item.copy(missing = false) else item); continue }
            val userData = item.favorite || item.note.isNotBlank() || item.bookmarks.isNotEmpty() ||
                item.pageNotes.isNotEmpty() || item.folderId != null || !item.discovered
            if (item.discovered && !userData) {
                removed++
            } else {
                missingCount++
                next.add(if (item.missing) item else item.copy(missing = true))
            }
        }
        var added = 0
        val fresh = ArrayList<NbFileItem>()
        val now = System.currentTimeMillis()
        for ((uri, f) in foundByUri) {
            if (uri in seen || uri in ignoredSet) continue
            added++
            fresh.add(
                NbFileItem(
                    uriString = uri, name = File(f.path).name, kind = f.kind, discovered = true,
                    size = f.size, modified = f.modified, added = now,
                )
            )
        }
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
            files.clear()
            files.addAll(fresh.sortedByDescending { it.modified })
            files.addAll(next)
        }
        val live = files.filter { !it.trashed }
        val diff = NbScanDiff(
            total = found.size,
            pdfs = found.count { it.kind == NbFileKind.PDF },
            docs = found.count { it.kind == NbFileKind.WDOC || it.kind == NbFileKind.TEXT },
            others = found.count { it.kind == NbFileKind.OTHER },
            added = added, removed = removed, updated = updated, missing = missingCount, durationMs = elapsedMs,
        )
        prefs = prefs.copy(lastScan = now, scanTotal = live.size, scanAdded = added, scanRemoved = removed, scanMs = elapsedMs)
        scheduleSave()
        return diff
    }
}
