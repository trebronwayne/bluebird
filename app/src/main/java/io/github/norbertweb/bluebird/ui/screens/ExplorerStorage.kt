package io.github.norbertweb.bluebird.ui.screens

import android.content.BroadcastReceiver
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.os.Build
import android.os.Environment
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import io.github.norbertweb.bluebird.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext

// ════════════════════════════════════════════════════════════════════════════
//  Volumes ("drives")
//
//  Windows lists every volume under This PC. Bluebird now does the same:
//
//      C:  Internal Storage   – the shared storage the user browses
//      D:  App Data           – Bluebird's private data, now a drive of its own
//      E:… SD cards / USB     – anything mounted under /storage
//
//  App Data used to be navigated *as a sub-folder of the C: tree* (its breadcrumb
//  started at "Home"), which is why path comparisons, selection, refresh and the
//  copy/delete jobs disagreed about which folder was "current".
// ════════════════════════════════════════════════════════════════════════════

enum class VolumeKind { INTERNAL, APP_DATA, REMOVABLE }

@Immutable
data class ExplorerVolume(
    val letter: Char,
    val name: String,
    val root: File,
    val kind: VolumeKind,
    val iconRes: Int
) {
    fun label(showLetter: Boolean): String = if (showLetter) "$name ($letter:)" else name

    /** App Data is full of dot-folders and extension-less files; hiding them makes it look empty. */
    val alwaysShowHidden: Boolean get() = kind == VolumeKind.APP_DATA

    /** App Data lives on the private /data partition – the shared recycle bin cannot rename across it. */
    val supportsRecycleBin: Boolean get() = kind != VolumeKind.APP_DATA
}

object ExplorerPaths {
    /**
     * Canonical path (symlinks resolved). `/data/data/<pkg>` and `/data/user/0/<pkg>` are the
     * SAME folder on Android, as are `/sdcard` and `/storage/emulated/0` – comparing raw
     * absolute paths made "is this the current folder?" checks fail randomly.
     */
    fun canonical(f: File): String = try { f.canonicalPath } catch (_: Exception) { f.absolutePath }

    fun same(a: File, b: File): Boolean = canonical(a) == canonical(b)

    fun isInside(root: File, f: File): Boolean {
        val r = canonical(root)
        val c = canonical(f)
        return c == r || c.startsWith(r + File.separator)
    }
}

object ExplorerVolumes {

    /**
     * App Data gets its own drive glyph. Drop the picture into res/drawable as `ic_explorer_appdata`
     * (png / webp / xml). It is looked up by NAME at run time, so the project builds with or without it and
     * falls back to the Internal Storage glyph until the file exists.
     */
    private fun appDataIcon(context: android.content.Context?): Int {
        if (context == null) return R.drawable.ic_explorer_storage
        val id = context.resources.getIdentifier("ic_explorer_appdata", "drawable", context.packageName)
        return if (id != 0) id else R.drawable.ic_explorer_storage
    }

    fun discover(appDataRoot: File, context: android.content.Context? = null): List<ExplorerVolume> {
        val list = mutableListOf<ExplorerVolume>()
        list += ExplorerVolume('C', "Internal Storage", Environment.getExternalStorageDirectory(), VolumeKind.INTERNAL, R.drawable.ic_explorer_storage)
        list += ExplorerVolume('D', "App Data", appDataRoot, VolumeKind.APP_DATA, appDataIcon(context))
        val internalCanonical = ExplorerPaths.canonical(Environment.getExternalStorageDirectory())
        var letter = 'E'
        removableRoots(context).forEach { (dir, name) ->
            if (letter <= 'Z' && ExplorerPaths.canonical(dir) != internalCanonical)
                list += ExplorerVolume(letter++, name, dir, VolumeKind.REMOVABLE, R.drawable.ic_explorer_sd_card)
        }
        return list
    }

    /** SD cards and USB (OTG) drives that Android has mounted, with the system's own names for them. */
    private fun removableRoots(context: android.content.Context?): List<Pair<File, String>> {
        val manager = context?.getSystemService(android.os.storage.StorageManager::class.java) ?: return emptyList()
        return manager.storageVolumes
            .filter { !it.isPrimary && it.state in setOf(Environment.MEDIA_MOUNTED, Environment.MEDIA_MOUNTED_READ_ONLY) }
            .mapNotNull { v ->
                val dir = if (Build.VERSION.SDK_INT >= 30) v.directory
                    else runCatching { File(v.javaClass.getMethod("getPath").invoke(v) as String) }.getOrNull()
                dir?.let { it to (v.getDescription(context) ?: "Removable storage") }
            }
    }

    /** The most specific volume that contains [file] (App Data wins over a parent mount). */
    fun volumeOf(volumes: List<ExplorerVolume>, file: File): ExplorerVolume? =
        volumes.filter { ExplorerPaths.isInside(it.root, file) }
            .maxByOrNull { ExplorerPaths.canonical(it.root).length }

    /** `D:\cache\x.db` – what the Properties dialog and tooltips show. */
    fun windowsPath(volumes: List<ExplorerVolume>, file: File): String {
        val v = volumeOf(volumes, file) ?: return file.absolutePath
        val rel = ExplorerPaths.canonical(file).removePrefix(ExplorerPaths.canonical(v.root)).trimStart(File.separatorChar)
        return if (rel.isEmpty()) "${v.letter}:\\" else "${v.letter}:\\" + rel.replace(File.separatorChar, '\\')
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  File operations that do not depend on a particular filesystem
// ════════════════════════════════════════════════════════════════════════════

object ExplorerFileOps {

    data class OpResult(val done: Int, val failed: List<String>) {
        val ok: Boolean get() = failed.isEmpty()
    }

    data class Stats(val files: Int, val folders: Int, val bytes: Long)

    /** "name - Copy", "name - Copy (2)" … exactly like Explorer. */
    fun uniqueTarget(dir: File, name: String): File {
        var target = File(dir, name)
        if (!target.exists()) return target
        val dot = name.lastIndexOf('.')
        val hasExt = dot > 0 && !File(dir, name).isDirectory
        val base = if (hasExt) name.substring(0, dot) else name
        val ext = if (hasExt) name.substring(dot) else ""
        var n = 1
        while (target.exists()) {
            val suffix = if (n == 1) " - Copy" else " - Copy ($n)"
            target = File(dir, "$base$suffix$ext")
            n++
        }
        return target
    }

    suspend fun copy(
        sources: List<File>,
        destDir: File,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): OpResult = withContext(Dispatchers.IO) {
        val failed = mutableListOf<String>()
        var done = 0
        sources.forEachIndexed { index, src ->
            coroutineContext.ensureActive()
            try {
                if (!src.exists()) throw IOException("missing")
                if (src.isDirectory && ExplorerPaths.isInside(src, destDir)) throw IOException("into itself")
                copyRecursive(src, uniqueTarget(destDir, src.name))
                done++
            } catch (e: Exception) {
                failed += "${src.name}: ${e.message ?: e.javaClass.simpleName}"
            }
            onProgress(index + 1, sources.size)
        }
        OpResult(done, failed)
    }

    suspend fun move(sources: List<File>, destDir: File): OpResult = withContext(Dispatchers.IO) {
        val failed = mutableListOf<String>()
        var done = 0
        sources.forEach { src ->
            coroutineContext.ensureActive()
            try {
                if (!src.exists()) throw IOException("missing")
                // Dropping a file back into its own folder is a no-op in Explorer.
                if (src.parentFile != null && ExplorerPaths.same(src.parentFile!!, destDir)) { done++; return@forEach }
                if (src.isDirectory && ExplorerPaths.isInside(src, destDir)) throw IOException("into itself")
                val target = uniqueTarget(destDir, src.name)
                // renameTo() is atomic but fails across filesystems (shared storage ⇄ app data).
                // The previous delete/cut code treated that failure as "nothing happened".
                if (!src.renameTo(target)) {
                    copyRecursive(src, target)
                    if (!deleteStrict(src)) throw IOException("copied, but the original could not be removed")
                }
                done++
            } catch (e: Exception) {
                failed += "${src.name}: ${e.message ?: e.javaClass.simpleName}"
            }
        }
        OpResult(done, failed)
    }

    suspend fun delete(targets: List<File>): OpResult = withContext(Dispatchers.IO) {
        val failed = mutableListOf<String>()
        var done = 0
        targets.forEach {
            coroutineContext.ensureActive()
            if (!it.exists() || deleteStrict(it)) done++ else failed += it.name
        }
        OpResult(done, failed)
    }

    suspend fun zip(sources: List<File>, destZip: File): Boolean = withContext(Dispatchers.IO) {
        try {
            ZipOutputStream(destZip.outputStream().buffered()).use { zos ->
                fun add(file: File, entryName: String) {
                    if (ExplorerPaths.same(file, destZip)) return
                    if (file.isDirectory) {
                        zos.putNextEntry(ZipEntry("$entryName/"))
                        zos.closeEntry()
                        file.listFiles()?.forEach { add(it, "$entryName/${it.name}") }
                    } else {
                        zos.putNextEntry(ZipEntry(entryName).apply { time = file.lastModified() })
                        file.inputStream().use { it.copyTo(zos, 64 * 1024) }
                        zos.closeEntry()
                    }
                }
                sources.forEach { add(it, it.name) }
            }
            true
        } catch (_: Exception) {
            destZip.delete()
            false
        }
    }

    suspend fun stats(file: File): Stats = withContext(Dispatchers.IO) {
        var files = 0
        var folders = 0
        var bytes = 0L
        fun walk(f: File) {
            if (f.isDirectory) {
                folders++
                f.listFiles()?.forEach { c -> walk(c) }
            } else {
                files++
                bytes += f.length()
            }
        }
        if (file.isDirectory) {
            file.listFiles()?.forEach { walk(it) }
        } else {
            files = 1; bytes = file.length()
        }
        Stats(files, folders, bytes)
    }

    // ── internals ─────────────────────────────────────────────────────────

    private fun copyRecursive(src: File, dst: File) {
        if (src.isDirectory) {
            if (!dst.exists() && !dst.mkdirs()) throw IOException("cannot create ${dst.name}")
            src.listFiles()?.forEach { copyRecursive(it, File(dst, it.name)) }
        } else {
            dst.parentFile?.mkdirs()
            src.inputStream().use { input -> dst.outputStream().use { out -> input.copyTo(out, 64 * 1024) } }
            dst.setLastModified(src.lastModified())
        }
    }

    private fun isSymlink(f: File): Boolean = try {
        f.canonicalPath != File(f.parentFile?.canonicalFile, f.name).path
    } catch (_: Exception) { false }

    /** Depth-first delete that never follows symlinks and reports failure honestly. */
    fun deleteStrict(f: File): Boolean {
        if (f.isDirectory && !isSymlink(f)) {
            f.listFiles()?.forEach { deleteStrict(it) }
        }
        if (f.delete()) return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) java.nio.file.Files.deleteIfExists(f.toPath()) else !f.exists()
        } catch (_: Exception) { !f.exists() }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Explorer clipboard mirror
//
//  The shared clipboard lives in LauncherViewModel (shared with Desktop). Its job
//  engine cannot move files between shared storage and app data, so Explorer keeps a
//  mirror of whatever *it* copied/cut and runs those particular pastes through
//  ExplorerFileOps. Everything else still goes through the view-model unchanged.
// ════════════════════════════════════════════════════════════════════════════

object ExplorerClipboard {
    var files by mutableStateOf<List<File>>(emptyList())
        private set
    var cut by mutableStateOf(false)
        private set

    fun set(files: List<File>, cut: Boolean) { this.files = files; this.cut = cut }
    fun clear() { files = emptyList(); cut = false }

    fun touchesAppData(volumes: List<ExplorerVolume>, dest: File): Boolean {
        if (files.isEmpty()) return false
        val destVolume = ExplorerVolumes.volumeOf(volumes, dest)
        return destVolume?.kind == VolumeKind.APP_DATA ||
            files.any { ExplorerVolumes.volumeOf(volumes, it)?.kind == VolumeKind.APP_DATA }
    }

    suspend fun pasteInto(dest: File): ExplorerFileOps.OpResult {
        val sources = files
        val result = if (cut) ExplorerFileOps.move(sources, dest) else ExplorerFileOps.copy(sources, dest)
        if (cut && result.ok) clear()
        return result
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Live folder watching – keeps the list in sync with the real folder contents
//  (files created/deleted/moved by a copy job, another window, another app …).
// ════════════════════════════════════════════════════════════════════════════

@Suppress("DEPRECATION")
@Composable
fun DirectoryWatcher(dir: File, enabled: Boolean = true, onChanged: () -> Unit) {
    val latest by rememberUpdatedState(onChanged)
    DisposableEffect(ExplorerPaths.canonical(dir), enabled) {
        if (!enabled || !dir.isDirectory) return@DisposableEffect onDispose { }
        val handler = Handler(Looper.getMainLooper())
        val fire = Runnable { latest() }
        val mask = FileObserver.CREATE or FileObserver.DELETE or FileObserver.MOVED_FROM or
            FileObserver.MOVED_TO or FileObserver.CLOSE_WRITE or FileObserver.DELETE_SELF or FileObserver.MOVE_SELF
        val observer = object : FileObserver(dir.absolutePath, mask) {
            override fun onEvent(event: Int, path: String?) {
                // Coalesce bursts (a 500-file copy fires 500 events) into one refresh.
                handler.removeCallbacks(fire)
                handler.postDelayed(fire, 300)
            }
        }
        runCatching { observer.startWatching() }
        onDispose {
            runCatching { observer.stopWatching() }
            handler.removeCallbacks(fire)
        }
    }
}

/** The drive list, refreshed when a card or USB drive is inserted or removed. */
@Composable
fun rememberExplorerVolumes(appDataRoot: File): List<ExplorerVolume> {
    val context = LocalContext.current
    var changes by remember { mutableStateOf(0) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: android.content.Context, intent: Intent) { changes++ }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return remember(appDataRoot, changes) { ExplorerVolumes.discover(appDataRoot, context) }
}
