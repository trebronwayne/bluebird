package io.github.norbertweb.bluebird.notebook

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ============================================================================================
// NbFiles.kt — everything the Notebook needs to know about turning a Uri into a library entry.
// ============================================================================================

/** MIME filter handed to the system file picker. wdoc has no registered type, so octet-stream is included. */
internal val NbPickerMimeTypes = arrayOf("application/pdf", "text/*", "application/octet-stream", "application/zip")

internal fun nbKindFor(name: String, mime: String?): NbFileKind? {
    val n = name.lowercase(Locale.ROOT)
    return when {
        mime == "application/pdf" || n.endsWith(".pdf") -> NbFileKind.PDF
        n.endsWith(".wdoc") -> NbFileKind.WDOC
        n.endsWith(".txt") || n.endsWith(".md") || n.endsWith(".log") || n.endsWith(".csv") ||
            n.endsWith(".json") || n.endsWith(".xml") || (mime != null && mime.startsWith("text/")) -> NbFileKind.TEXT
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
}

internal fun nbKindColor(kind: NbFileKind): Color = when (kind) {
    NbFileKind.PDF -> Color(0xFFD13438)
    NbFileKind.WDOC -> Color(0xFF2B579A)
    NbFileKind.TEXT -> Color(0xFF6B6B6B)
}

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
