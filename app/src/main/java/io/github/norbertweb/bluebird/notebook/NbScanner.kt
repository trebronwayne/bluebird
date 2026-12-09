package io.github.norbertweb.bluebird.notebook

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

// ============================================================================================
// NbScanner.kt — finds every PDF, document and other document-type file on the device.
//
// Speed:
//   • Walks the real file system (not MediaStore, which misses un-indexed and recent files) with
//     several workers pulling folders off a shared queue.
//   • Never does a directory check on names that are obviously media/archives/code (the large
//     majority of files on a phone), and skips hidden folders, caches, trash and Android/data.
//     Android/media is still searched: that is where WhatsApp & friends keep received documents.
// Accuracy:
//   • Real size and modified time come from the file itself.
//   • Whether a file is gone is decided by checking the disk, never by "not seen in this scan".
//
// The scanner is a singleton so a running scan survives the Notebook window being closed.
// ============================================================================================

internal object NbScanner {
    var running by mutableStateOf(false)
        private set
    var dirsScanned by mutableIntStateOf(0)
        private set
    var filesFound by mutableIntStateOf(0)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set

    private var job: Job? = null

    private const val WORKERS = 6
    private const val MAX_DEPTH = 24
    private const val MAX_FILES = 250_000
    private const val DAY = 24L * 60 * 60 * 1000

    private val skipDirs = setOf(
        "cache", "thumbnails", "lost.dir", "node_modules", "\$recycle.bin", "system volume information",
        "trash", "trashbin", ".trash", "code_cache",
    )

    // ── access ─────────────────────────────────────────────────────────────

    fun hasAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    /** Opens the system screen where the user grants "All files access" (Android 11+). */
    fun accessSettingsIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val app = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
        val any = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        val pm = context.packageManager
        val chosen = if (app.resolveActivity(pm) != null) app else any
        return chosen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** True when the stored scan is older than [days] (or there never was one). */
    fun isStale(days: Int = 7): Boolean {
        val last = NbStore.prefs.lastScan
        return last == 0L || System.currentTimeMillis() - last > days * DAY
    }

    /** Auto-scan policy: only after the user has scanned once themselves, at most once a day. */
    fun shouldAutoScan(): Boolean {
        val p = NbStore.prefs
        return p.autoScan && p.lastScan > 0L && System.currentTimeMillis() - p.lastScan > DAY && !running
    }

    // ── running a scan ───────────────────────────────────────────────────────

    fun cancel() {
        job?.cancel()
    }

    /** Starts a scan unless one is already running. [onFinished] runs on the main thread (null diff = cancelled/failed). */
    fun start(context: Context, onFinished: (NbScanDiff?) -> Unit = {}) {
        if (running) return
        val app = context.applicationContext
        if (!hasAccess(app)) {
            lastError = "access"
            onFinished(null)
            return
        }
        lastError = null
        running = true
        dirsScanned = 0
        filesFound = 0
        job = NbStore.ioScope.launch {
            val t0 = SystemClock.elapsedRealtime()
            var diff: NbScanDiff? = null
            try {
                val found = walk(roots(app))
                val elapsed = SystemClock.elapsedRealtime() - t0
                diff = withContext(Dispatchers.Main) { NbStore.applyScan(found, accessOk = true, elapsedMs = elapsed) }
            } catch (e: CancellationException) {
                diff = null
            } catch (e: Throwable) {
                lastError = e.message ?: "failed"
            } finally {
                withContext(NonCancellable + Dispatchers.Main) {
                    running = false
                    onFinished(diff)
                }
            }
        }
    }

    private fun roots(context: Context): List<File> {
        val out = LinkedHashSet<File>()
        out.add(Environment.getExternalStorageDirectory())
        // Other volumes (SD cards, USB): their app dir is /<volume>/Android/data/<pkg>/files, so cut at /Android/.
        runCatching {
            context.getExternalFilesDirs(null).forEach { dir ->
                dir?.absolutePath?.substringBefore("/Android/", "")?.takeIf { it.isNotEmpty() }?.let { out.add(File(it)) }
            }
        }
        return out.filter { it.exists() && it.canRead() }
    }

    private suspend fun walk(roots: List<File>): List<NbScanFile> = coroutineScope {
        val queue = ConcurrentLinkedQueue<Pair<File, Int>>()
        val pending = AtomicInteger(0)
        val dirs = AtomicInteger(0)
        val hits = AtomicInteger(0)
        val buckets = ConcurrentLinkedQueue<List<NbScanFile>>()
        roots.forEach { pending.incrementAndGet(); queue.add(it to 0) }

        // Progress is published from one place, a few times a second, instead of from every worker.
        val ticker = launch {
            while (isActive) {
                delay(150)
                dirsScanned = dirs.get()
                filesFound = hits.get()
            }
        }
        val workers = List(WORKERS) {
            async(Dispatchers.IO) {
                val mine = ArrayList<NbScanFile>()
                while (isActive) {
                    val next = queue.poll()
                    if (next == null) {
                        if (pending.get() == 0) break
                        delay(3)
                        continue
                    }
                    try {
                        if (hits.get() < MAX_FILES) scanDir(next.first, next.second, queue, pending, mine, dirs, hits)
                    } finally {
                        pending.decrementAndGet()
                    }
                }
                buckets.add(mine)
            }
        }
        workers.awaitAll()
        ticker.cancel()
        dirsScanned = dirs.get()
        filesFound = hits.get()
        buckets.flatten()
    }

    private fun scanDir(
        dir: File,
        depth: Int,
        queue: ConcurrentLinkedQueue<Pair<File, Int>>,
        pending: AtomicInteger,
        out: MutableList<NbScanFile>,
        dirs: AtomicInteger,
        hits: AtomicInteger,
    ) {
        dirs.incrementAndGet()
        val children = dir.listFiles() ?: return // unreadable folder: skip, never fail the whole scan
        val androidRoot = depth == 1 && dir.name == "Android"
        for (child in children) {
            val name = child.name
            if (name.isEmpty() || name[0] == '.' || name.startsWith("~\$")) continue
            val ext = nbExtOf(name)
            val kind = if (ext.isEmpty()) null else NbExt.kindOf(ext)
            if (kind != null) {
                if (!child.isFile) continue
                val size = child.length()
                if (size <= 0L) continue
                out.add(NbScanFile(child.absolutePath, size, child.lastModified(), kind))
                hits.incrementAndGet()
                continue
            }
            if (ext.isNotEmpty() && ext in NbExt.skip) continue // media, archives, code: not a folder, no stat needed
            if (depth >= MAX_DEPTH) continue
            if (androidRoot && name != "media") continue // Android/data & obb are private to apps
            if (name.lowercase(Locale.ROOT) in skipDirs) continue
            if (!child.isDirectory) continue
            pending.incrementAndGet()
            queue.add(child to depth + 1)
        }
    }
}
