package io.github.norbertweb.bluebird.ui.screens

import android.content.Context
import io.github.norbertweb.bluebird.TransferControl
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * ZIP archives the way Windows 11 treats them ("compressed folders"):
 *   • a .zip opens like a folder; you can open files in it and copy them out,
 *   • you can paste / drop files into it, create folders, rename and delete inside it,
 *   • "Extract All…" unpacks the whole archive.
 *
 * A place inside an archive is addressed with a virtual path:  `/storage/emulated/0/a.zip!/docs/x`
 * (the archive root is `…/a.zip!`). Nothing here touches the UI; every function blocks and must run on a
 * background thread — wrap them in LauncherViewModel.enqueueCustomTransfer to get a progress block.
 */
object ExplorerArchive {

    class Loc(val zip: File, val inner: String)

    class Entry(
        /** Full path inside the archive, '/' separated, no trailing slash. */
        val path: String,
        val name: String,
        val isDirectory: Boolean,
        val size: Long,
        val compressedSize: Long,
        val time: Long
    )

    val NoControl = object : TransferControl {
        override fun setTotals(totalBytes: Long, totalFiles: Int) {}
        override fun addBytes(bytes: Long, currentName: String) {}
        override fun fileDone() {}
        override fun checkpoint() {}
    }

    fun isZipFile(f: File): Boolean = f.isFile && f.name.endsWith(".zip", ignoreCase = true)

    fun virtual(zip: File, inner: String): File {
        val clean = inner.trim('/')
        return if (clean.isEmpty()) File(zip.absolutePath + "!") else File(zip.absolutePath + "!/" + clean)
    }

    fun parse(f: File): Loc? = parse(f.path)

    fun parse(path: String): Loc? {
        var idx = path.indexOf("!/")
        while (idx >= 0) {
            val z = File(path.substring(0, idx))
            if (isZipFile(z)) return Loc(z, path.substring(idx + 2).trim('/'))
            idx = path.indexOf("!/", idx + 1)
        }
        if (path.endsWith("!")) {
            val z = File(path.dropLast(1))
            if (isZipFile(z)) return Loc(z, "")
        }
        return null
    }

    fun isVirtual(f: File): Boolean = parse(f) != null

    private fun normalize(raw: String): String =
        raw.replace('\\', '/').trimStart('/').removePrefix("./").trimEnd('/')

    private fun openZip(zip: File): ZipFile =
        try { ZipFile(zip) } catch (e: IllegalArgumentException) { ZipFile(zip, Charsets.ISO_8859_1) }

    // ── Listing ───────────────────────────────────────────────────────────────

    /** The immediate children of [inner] ("" = archive root): folders first (implicit ones included). */
    fun list(zip: File, inner: String): List<Entry> {
        val prefix = if (inner.isEmpty()) "" else "$inner/"
        val dirs = linkedMapOf<String, Entry>()
        val files = mutableListOf<Entry>()
        openZip(zip).use { zf ->
            val en = zf.entries()
            while (en.hasMoreElements()) {
                val ze = en.nextElement()
                val isDirEntry = ze.isDirectory || ze.name.endsWith("\\")
                val name = normalize(ze.name)
                if (name.isEmpty() || name == inner || !name.startsWith(prefix)) continue
                val rest = name.substring(prefix.length)
                val slash = rest.indexOf('/')
                val time = ze.time.coerceAtLeast(0L)
                when {
                    slash >= 0 -> {
                        val d = rest.substring(0, slash)
                        dirs.getOrPut(prefix + d) { Entry(prefix + d, d, true, 0L, 0L, time) }
                    }
                    isDirEntry -> dirs.getOrPut(name) { Entry(name, rest, true, 0L, 0L, time) }
                    else -> files += Entry(name, rest, false, ze.size.coerceAtLeast(0L), ze.compressedSize.coerceAtLeast(0L), time)
                }
            }
        }
        return dirs.values.toList() + files
    }

    /** Every file entry at or below any of [paths] (a path may be a file or a folder). */
    private fun expand(zf: ZipFile, paths: List<String>): List<ZipEntry> {
        val out = mutableListOf<ZipEntry>()
        val en = zf.entries()
        while (en.hasMoreElements()) {
            val ze = en.nextElement()
            val name = normalize(ze.name)
            if (name.isEmpty()) continue
            if (paths.isEmpty() || paths.any { name == it || name.startsWith("$it/") }) out += ze
        }
        return out
    }

    // ── Extract ───────────────────────────────────────────────────────────────

    private fun uniqueFile(target: File): File {
        if (!target.exists()) return target
        val dot = target.name.lastIndexOf('.')
        val base = if (dot > 0) target.name.substring(0, dot) else target.name
        val ext = if (dot > 0) target.name.substring(dot) else ""
        var i = 1
        while (true) {
            val f = File(target.parentFile, "$base ($i)$ext")
            if (!f.exists()) return f
            i++
        }
    }

    private fun copyStream(input: InputStream, output: OutputStream, name: String, control: TransferControl) {
        val buf = ByteArray(64 * 1024)
        while (true) {
            control.checkpoint()
            val n = input.read(buf)
            if (n < 0) break
            output.write(buf, 0, n)
            control.addBytes(n.toLong(), name)
        }
    }

    /**
     * Extracts [paths] (empty = the whole archive) into [dest]. Each selected item lands in [dest] under its own
     * name (a folder keeps its structure). Files that already exist are kept and the new one is numbered
     * "name (1).ext". Returns the top-level files / folders that were created.
     */
    fun extract(zip: File, paths: List<String>, dest: File, control: TransferControl? = null): List<File> {
        val c = control ?: NoControl
        dest.mkdirs()
        val destCanon = dest.canonicalFile
        val created = mutableListOf<File>()
        // Windows keeps everything that was already copied when you cancel; only the file that was being
        // written is removed.
        var partial: File? = null
        try {
            openZip(zip).use { zf ->
                val entries = expand(zf, paths)
                var total = 0L
                var count = 0
                entries.forEach { if (!it.isDirectory) { total += it.size.coerceAtLeast(0L); count++ } }
                c.setTotals(total, count)
                // Items are placed relative to the folder that held the selected path.
                val bases = paths.associateWith { it.substringBeforeLast('/', "") }
                val topTargets = HashMap<String, File>()
                for (ze in entries) {
                    c.checkpoint()
                    val name = normalize(ze.name)
                    val owner = paths.firstOrNull { name == it || name.startsWith("$it/") }
                    val base = if (owner == null) "" else bases.getValue(owner)
                    val rel = if (base.isEmpty()) name else name.removePrefix("$base/")
                    val topName = rel.substringBefore('/')
                    val topIsFolder = ze.isDirectory || rel.contains('/')
                    val topTarget = topTargets.getOrPut(topName) {
                        val t = File(dest, topName)
                        // A file that clashes is numbered; a folder is merged into the existing one.
                        val target = if (!topIsFolder && t.exists()) uniqueFile(t) else t
                        if (target !in created) created += target
                        target
                    }
                    var out = if (rel == topName) topTarget else File(topTarget, rel.substringAfter('/'))
                    // zip-slip guard: nothing may land outside the destination.
                    val outCanon = out.canonicalFile
                    if (outCanon != destCanon && !outCanon.path.startsWith(destCanon.path + File.separator)) {
                        throw IOException("Blocked unsafe path in archive: ${ze.name}")
                    }
                    if (ze.isDirectory) { out.mkdirs(); continue }
                    if (rel != topName && out.exists()) out = uniqueFile(out)
                    out.parentFile?.mkdirs()
                    partial = out
                    zf.getInputStream(ze).use { input -> out.outputStream().use { o -> copyStream(input, o, out.name, c) } }
                    partial = null
                    if (ze.time > 0) out.setLastModified(ze.time)
                    c.fileDone()
                }
            }
        } catch (e: IOException) {
            partial?.delete()
            throw e
        }
        return created
    }

    // ── Rewrite (add / delete / rename / new folder) ─────────────────────────

    private class Addition(val source: File?, val entryName: String, val isDir: Boolean)

    /** Streams [zip] into a temp file through [mapName] (null drops the entry), appends [extras], swaps it in. */
    private fun rewrite(zip: File, control: TransferControl, mapName: (String) -> String?, extras: List<Addition>) {
        val tmp = File(zip.parentFile, ".${zip.name}.${System.nanoTime()}.tmp")
        try {
            openZip(zip).use { zf ->
                var total = 0L
                var count = 0
                val en0 = zf.entries()
                while (en0.hasMoreElements()) { val e = en0.nextElement(); if (!e.isDirectory) { total += e.size.coerceAtLeast(0L); count++ } }
                extras.forEach { a -> if (!a.isDir && a.source != null) { total += a.source.length(); count++ } }
                control.setTotals(total, count)
                ZipOutputStream(tmp.outputStream().buffered()).use { zos ->
                    val used = HashSet<String>()
                    val en = zf.entries()
                    while (en.hasMoreElements()) {
                        control.checkpoint()
                        val ze = en.nextElement()
                        val isDir = ze.isDirectory
                        val mapped = mapName(normalize(ze.name)) ?: continue
                        val entryName = if (isDir) "$mapped/" else mapped
                        if (!used.add(entryName)) continue
                        val ne = ZipEntry(entryName).apply { if (ze.time > 0) time = ze.time }
                        zos.putNextEntry(ne)
                        if (!isDir) {
                            zf.getInputStream(ze).use { copyStream(it, zos, mapped.substringAfterLast('/'), control) }
                            control.fileDone()
                        }
                        zos.closeEntry()
                    }
                    for (a in extras) {
                        control.checkpoint()
                        val entryName = if (a.isDir) a.entryName.trimEnd('/') + "/" else a.entryName
                        if (!used.add(entryName)) continue
                        val ne = ZipEntry(entryName).apply { a.source?.let { time = it.lastModified() } }
                        zos.putNextEntry(ne)
                        if (!a.isDir && a.source != null) {
                            a.source.inputStream().use { copyStream(it, zos, a.source.name, control) }
                            control.fileDone()
                        }
                        zos.closeEntry()
                    }
                }
            }
            if (!tmp.renameTo(zip)) {
                tmp.copyTo(zip, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            tmp.delete()
            throw e
        }
    }

    private fun existingNames(zip: File): Set<String> {
        val s = HashSet<String>()
        openZip(zip).use { zf ->
            val en = zf.entries()
            while (en.hasMoreElements()) s += normalize(en.nextElement().name)
        }
        return s
    }

    private fun uniqueEntryName(existing: Set<String>, parent: String, name: String, taken: MutableSet<String>): String {
        fun full(n: String) = if (parent.isEmpty()) n else "$parent/$n"
        if (full(name) !in existing && full(name) !in taken) { taken += full(name); return name }
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (full("$base ($i)$ext") in existing || full("$base ($i)$ext") in taken) i++
        taken += full("$base ($i)$ext")
        return "$base ($i)$ext"
    }

    /** Adds [sources] (files and folders) into the folder [inner] of [zip]. */
    fun addFiles(zip: File, inner: String, sources: List<File>, control: TransferControl? = null) {
        val c = control ?: NoControl
        val existing = existingNames(zip)
        val taken = HashSet<String>()
        val extras = mutableListOf<Addition>()
        for (src in sources) {
            val top = uniqueEntryName(existing, inner, src.name, taken)
            val topPath = if (inner.isEmpty()) top else "$inner/$top"
            if (src.isDirectory) {
                extras += Addition(null, topPath, true)
                src.walkTopDown().drop(1).forEach { f ->
                    val rel = f.relativeTo(src).path.replace(File.separatorChar, '/')
                    extras += Addition(if (f.isFile) f else null, "$topPath/$rel", f.isDirectory)
                }
            } else {
                extras += Addition(src, topPath, false)
            }
        }
        rewrite(zip, c, { it }, extras)
    }

    fun deleteEntries(zip: File, paths: List<String>, control: TransferControl? = null) {
        rewrite(zip, control ?: NoControl, { n -> if (paths.any { n == it || n.startsWith("$it/") }) null else n }, emptyList())
    }

    fun rename(zip: File, path: String, newName: String, control: TransferControl? = null) {
        val parent = path.substringBeforeLast('/', "")
        val target = if (parent.isEmpty()) newName else "$parent/$newName"
        rewrite(zip, control ?: NoControl, { n ->
            when {
                n == path -> target
                n.startsWith("$path/") -> target + n.removePrefix(path)
                else -> n
            }
        }, emptyList())
    }

    fun newFolder(zip: File, inner: String, name: String, control: TransferControl? = null) {
        val path = if (inner.isEmpty()) name else "$inner/$name"
        rewrite(zip, control ?: NoControl, { it }, listOf(Addition(null, path, true)))
    }

    /** A name for a new folder inside [inner]: "New folder", "New folder (2)", … */
    fun uniqueNewFolderName(zip: File, inner: String): String {
        val existing = existingNames(zip)
        var name = "New folder"
        var i = 2
        while ((if (inner.isEmpty()) name else "$inner/$name") in existing) { name = "New folder ($i)"; i++ }
        return name
    }

    // ── Create ────────────────────────────────────────────────────────────────

    /** "Compress to ZIP file": each of [sources] goes in under its own name. */
    fun createZip(sources: List<File>, dest: File, control: TransferControl? = null) {
        val c = control ?: NoControl
        val all = mutableListOf<Pair<File, String>>()
        for (src in sources) {
            if (src.isDirectory) {
                src.walkTopDown().forEach { f ->
                    val rel = f.relativeTo(src.parentFile ?: src).path.replace(File.separatorChar, '/')
                    all += f to rel
                }
            } else all += src to src.name
        }
        var total = 0L
        var count = 0
        all.forEach { (f, _) -> if (f.isFile) { total += f.length(); count++ } }
        c.setTotals(total, count)
        try {
            ZipOutputStream(dest.outputStream().buffered()).use { zos ->
                for ((f, rel) in all) {
                    c.checkpoint()
                    if (f.isDirectory) {
                        zos.putNextEntry(ZipEntry(rel.trimEnd('/') + "/").apply { time = f.lastModified() })
                        zos.closeEntry()
                    } else {
                        zos.putNextEntry(ZipEntry(rel).apply { time = f.lastModified() })
                        f.inputStream().use { copyStream(it, zos, f.name, c) }
                        zos.closeEntry()
                        c.fileDone()
                    }
                }
            }
        } catch (e: Exception) {
            dest.delete()
            throw e
        }
    }

    // ── Opening a file that lives inside an archive ───────────────────────────

    /** Extracts one entry to the app cache so a normal app can open it. Reuses a copy that is still current. */
    fun extractToCache(context: Context, zip: File, entryPath: String): File {
        val root = File(context.cacheDir, "zip-open/" + Integer.toHexString((zip.absolutePath + zip.lastModified()).hashCode()))
        val out = File(root, entryPath)
        if (out.isFile) return out
        extract(zip, listOf(entryPath), root.also { it.mkdirs() }, null)
        // `extract` places the item under its own name; move it to the nested location we promised.
        val flat = File(root, entryPath.substringAfterLast('/'))
        if (flat != out && flat.isFile) {
            out.parentFile?.mkdirs()
            flat.renameTo(out)
        }
        return out
    }

    /**
     * Makes real files out of any virtual [sources] (extracting them under [stageDir]); real files pass through.
     * Used when something inside an archive is copied into another archive.
     */
    fun materialize(sources: List<File>, stageDir: File, control: TransferControl? = null): List<File> =
        sources.flatMap { f ->
            val loc = parse(f)
            if (loc == null) listOf(f) else extract(loc.zip, listOf(loc.inner), stageDir, control)
        }
}
