package io.github.norbertweb.bluebird.notebook

import android.content.Context
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import androidx.compose.ui.graphics.Color
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ============================================================================================
// NbFiles.kt — everything the Notebook needs to know about turning a Uri into a library entry.
// ============================================================================================

/** The picker accepts everything; unsupported types are filtered by extension afterwards. */
internal val NbPickerMimeTypes = arrayOf("*/*")

/**
 * Which file types the Notebook knows. PDFs, wdoc and text open inside the app; the "other"
 * document types (Office, ebooks, CSV…) are indexed and grouped separately and open in whichever
 * app the user has for them.
 */
internal object NbExt {
    private val text = setOf("txt", "md", "markdown")
    private val other = setOf(
        "doc", "docx", "dot", "dotx", "odt", "rtf", "xls", "xlsx", "ods", "csv",
        "ppt", "pptx", "odp", "epub",
    )

    /** Extensions that are never documents. Names with these are skipped without a directory check (big speed-up). */
    val skip = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "svg", "mp3", "m4a", "aac", "wav", "ogg", "flac", "opus",
        "mp4", "mkv", "avi", "mov", "3gp", "webm", "apk", "xapk", "zip", "rar", "7z", "gz", "tar", "tmp", "cache",
        "db", "so", "dex", "log", "json", "xml", "html", "js", "css", "ttf", "otf", "thumb", "bin", "dat", "obb",
        "jar", "class", "bak", "crdownload", "part",
    )

    fun kindOf(ext: String): NbFileKind? = when {
        ext == "pdf" -> NbFileKind.PDF
        ext == "wdoc" -> NbFileKind.WDOC
        ext in text -> NbFileKind.TEXT
        ext in other -> NbFileKind.OTHER
        else -> null
    }
}

internal fun nbExtOf(name: String): String {
    val dot = name.lastIndexOf('.')
    return if (dot in 1 until name.length - 1) name.substring(dot + 1).lowercase(Locale.ROOT) else ""
}

internal fun nbKindFor(name: String, mime: String?): NbFileKind? {
    NbExt.kindOf(nbExtOf(name))?.let { return it }
    return when {
        mime == "application/pdf" -> NbFileKind.PDF
        mime != null && mime.startsWith("text/") && !mime.contains("html") -> NbFileKind.TEXT
        else -> null
    }
}

internal fun nbResolveUri(path: String): Uri? = runCatching {
    if (path.startsWith("content://") || path.startsWith("file://")) Uri.parse(path) else Uri.fromFile(File(path))
}.getOrNull()

internal fun nbDisplayName(context: Context, uri: Uri): String {
    if (uri.scheme == "file") return File(uri.path.orEmpty()).name.ifBlank { "File" }
    val fromProvider = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
    return fromProvider?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "File"
}

internal fun nbFileSize(context: Context, uri: Uri): Long {
    if (uri.scheme == "file") return runCatching { File(uri.path.orEmpty()).length() }.getOrDefault(0L)
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L
        }
    }.getOrNull() ?: 0L
}

private fun takePermission(context: Context, uri: Uri) {
    if (uri.scheme != "content") return
    val rw = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    val granted = runCatching { context.contentResolver.takePersistableUriPermission(uri, rw) }.isSuccess
    if (!granted) runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
}

/**
 * Adds [uri] to the library (or returns the existing entry for it). Returns null when the file type
 * isn't one the Notebook can open.
 */
internal fun nbImport(context: Context, uri: Uri, folderId: String?): NbFileItem? {
    NbStore.findByUri(uri.toString())?.let { existing ->
        if (existing.trashed) NbStore.restoreFile(existing.id)
        return NbStore.fileById(existing.id)
    }
    val name = nbDisplayName(context, uri)
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val kind = nbKindFor(name, mime) ?: return null
    takePermission(context, uri)
    return NbStore.addFile(
        NbFileItem(
            uriString = uri.toString(), name = name, kind = kind, folderId = folderId,
            size = nbFileSize(context, uri),
            ownedPath = if (uri.scheme == "file" && uri.path.orEmpty().startsWith(NbStore.documentsDir.absolutePath)) uri.path else null,
        )
    )
}

internal fun nbReadBytes(context: Context, item: NbFileItem): ByteArray? = runCatching {
    val uri = Uri.parse(item.uriString)
    if (uri.scheme == "file") File(uri.path.orEmpty()).readBytes()
    else context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
}.getOrNull()

/** Blocking write (call from a background thread). Returns true on success. */
internal fun nbWriteBytes(context: Context, uriString: String, bytes: ByteArray): Boolean = runCatching {
    val uri = Uri.parse(uriString)
    if (uri.scheme == "file") {
        File(uri.path.orEmpty()).writeBytes(bytes)
    } else {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } ?: error("no stream")
    }
    true
}.getOrDefault(false)

// ── presentation helpers ─────────────────────────────────────────────────────

internal fun nbKindLabel(kind: NbFileKind): String = when (kind) {
    NbFileKind.PDF -> "PDF"
    NbFileKind.WDOC -> "DOC"
    NbFileKind.TEXT -> "TXT"
    NbFileKind.OTHER -> "FILE"
}

internal fun nbKindColor(kind: NbFileKind): Color = when (kind) {
    NbFileKind.PDF -> Color(0xFFD13438)
    NbFileKind.WDOC -> Color(0xFF2B579A)
    NbFileKind.TEXT -> Color(0xFF6B6B6B)
    NbFileKind.OTHER -> Color(0xFF7A5C99)
}

/** Badge text: the real extension for "other" files (DOCX, XLSX…), otherwise the kind label. */
internal fun nbBadgeLabel(file: NbFileItem): String =
    if (file.kind == NbFileKind.OTHER) nbExtOf(file.name).uppercase(Locale.ROOT).take(4).ifBlank { "FILE" } else nbKindLabel(file.kind)

internal fun nbBadgeColor(file: NbFileItem): Color {
    if (file.kind != NbFileKind.OTHER) return nbKindColor(file.kind)
    return when (nbExtOf(file.name)) {
        "doc", "docx", "dot", "dotx", "odt", "rtf" -> Color(0xFF2B579A)
        "xls", "xlsx", "ods", "csv" -> Color(0xFF217346)
        "ppt", "pptx", "odp" -> Color(0xFFC43E1C)
        else -> Color(0xFF7A5C99)
    }
}

/** The folder a scanned file sits in, for showing "where is this?" in lists. */
internal fun nbParentFolder(file: NbFileItem): String? {
    if (!file.uriString.startsWith("file:")) return null
    val path = Uri.parse(file.uriString).path ?: return null
    return File(path).parentFile?.name
}

internal fun nbFilePath(file: NbFileItem): String? =
    if (file.uriString.startsWith("file:")) Uri.parse(file.uriString).path else null

internal fun nbSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    else -> "%.1f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}

internal fun nbDate(ms: Long): String {
    if (ms <= 0L) return "—"
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ms }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))
    val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) && yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)) return "Yesterday"
    val pattern = if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) "d MMM" else "d MMM yyyy"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))
}

internal fun nbFullDate(ms: Long): String =
    if (ms <= 0L) "—" else SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ms))

// ── opening in other apps ────────────────────────────────────────────────────

private fun mediaStoreUri(context: Context, path: String): Uri? = runCatching {
    context.contentResolver.query(
        MediaStore.Files.getContentUri("external"), arrayOf(MediaStore.Files.FileColumns._ID),
        MediaStore.Files.FileColumns.DATA + "=?", arrayOf(path), null,
    )?.use { c -> if (c.moveToFirst()) ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), c.getLong(0)) else null }
}.getOrNull()

/** A content:// uri another app may read, for any library file. Null when none can be made. */
internal fun nbShareableUri(context: Context, item: NbFileItem): Uri? {
    val uri = Uri.parse(item.uriString)
    if (uri.scheme != "file") return uri
    val path = uri.path ?: return null
    val file = File(path)
    return runCatching { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file) }.getOrNull()
        ?: mediaStoreUri(context, path)
}

/** Opens a file in another app. Returns false when nothing could handle it. */
internal fun nbOpenExternal(context: Context, item: NbFileItem, chooser: Boolean = false): Boolean {
    val uri = nbShareableUri(context, item) ?: return false
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(nbExtOf(item.name)) ?: "*/*"
    val view = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(if (chooser) Intent.createChooser(view, item.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else view)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

/** Cheap existence check for file:// entries (content:// entries can't be judged and count as present). */
internal fun nbExists(item: NbFileItem): Boolean {
    val path = nbFilePath(item) ?: return true
    return File(path).exists()
}
