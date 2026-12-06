package io.github.norbertweb.bluebird.store

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.zip.ZipFile

class StoreException(message: String) : Exception(message)

/**
 * Talks to the network on the Store's behalf.
 *
 * Safety rules, in order of importance:
 *  1. https only, no exceptions (no plain http, no file:, no cross-protocol redirects);
 *  2. a downloaded package is thrown away unless its SHA-256 matches the catalog;
 *  3. …and unless the manifest inside it carries the same app id the catalog advertised;
 *  4. sizes are capped, so a hostile server cannot fill the device.
 */
class StoreRepository(context: Context) {
    private val ctx = context.applicationContext
    private val dir = File(ctx.filesDir, "store").apply { mkdirs() }
    private val cacheFile = File(dir, "catalog.json")
    private val metaFile = File(dir, "catalog.meta")
    private val downloads = File(ctx.cacheDir, "store-downloads").apply { mkdirs() }

    class Loaded(val catalog: StoreCatalog, val offline: Boolean)

    /** Cached for 10 minutes; after that a conditional request (ETag) so unchanged catalogs cost almost nothing. */
    suspend fun loadCatalog(url: String, force: Boolean): Loaded = withContext(Dispatchers.IO) { loadBlocking(url, force) }

    private fun loadBlocking(url: String, force: Boolean): Loaded {
        if (!StoreUrl.isHttps(url)) throw StoreException("The Store source must use https.")
        val meta = readMeta()
        val sameSource = meta?.optString("url", "") == url
        val cached = if (sameSource && cacheFile.isFile) runCatching { StoreCatalogParser.parse(cacheFile.readText(), url) }.getOrNull() else null
        val age = System.currentTimeMillis() - (meta?.optLong("fetchedAt", 0L) ?: 0L)
        if (!force && cached != null && age in 0 until FRESH_MS) return Loaded(cached, false)
        try {
            val conn = open(url)
            val etag = meta?.optString("etag", "") ?: ""
            if (cached != null && etag.isNotEmpty()) conn.setRequestProperty("If-None-Match", etag)
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_NOT_MODIFIED && cached != null) {
                writeMeta(url, etag); return Loaded(cached, false)
            }
            if (code !in 200..299) throw StoreException("The Store server answered with error $code.")
            val body = conn.inputStream.use { readLimited(it, StoreCatalogParser.MAX_BYTES) }
            val parsed = StoreCatalogParser.parse(body, url) // validate BEFORE it can replace a good cache
            val tmp = File(dir, "catalog.json.tmp"); tmp.writeText(body)
            if (!tmp.renameTo(cacheFile)) { cacheFile.delete(); tmp.renameTo(cacheFile) }
            writeMeta(url, conn.getHeaderField("ETag") ?: "")
            return Loaded(parsed, false)
        } catch (e: Exception) {
            if (cached != null) return Loaded(cached, true) // offline or server trouble: keep browsing the last good catalog
            throw if (e is StoreException || e is StoreCatalogParser.CatalogException) e else StoreException(friendly(e))
        }
    }

    /**
     * Downloads, verifies and returns the .bpk for [app]. [onProgress] receives (bytesDone, bytesTotal)
     * from a background thread. Cancelling the coroutine stops the transfer and removes the partial file.
     */
    suspend fun download(app: StoreApp, onProgress: (Long, Long) -> Unit): File = withContext(Dispatchers.IO) {
        val target = File(downloads, "${safe(app.slug)}-${safe(app.version)}.bpk")
        val part = File(downloads, target.name + ".part")
        if (target.isFile && sha256Of(target) == app.sha256) { onProgress(app.sizeBytes, app.sizeBytes); return@withContext target }
        target.delete(); part.delete()
        try {
            val conn = open(app.packageUrl)
            val code = conn.responseCode
            if (code !in 200..299) throw StoreException("The download failed (server error $code).")
            val digest = MessageDigest.getInstance("SHA-256")
            var done = 0L; var lastTick = 0L
            conn.inputStream.use { input ->
                FileOutputStream(part).use { out ->
                    val buf = ByteArray(32 * 1024)
                    while (true) {
                        ensureActive()
                        val n = input.read(buf); if (n < 0) break
                        done += n
                        if (done > app.sizeBytes || done > StoreCatalogParser.MAX_PACKAGE_BYTES) throw StoreException("The file is larger than the catalog says. Download stopped.")
                        digest.update(buf, 0, n); out.write(buf, 0, n)
                        val t = System.nanoTime()
                        if (t - lastTick > 80_000_000L) { lastTick = t; onProgress(done, app.sizeBytes) }
                    }
                }
            }
            if (done != app.sizeBytes) throw StoreException("The download was incomplete. Please try again.")
            if (hex(digest.digest()) != app.sha256) throw StoreException("The downloaded file does not match the catalog (integrity check failed). It was discarded and not installed.")
            val id = manifestId(part)
            if (id != app.id) throw StoreException("The package inside is not the app the Store listed. It was discarded and not installed.")
            if (!part.renameTo(target)) throw StoreException("Could not save the downloaded file.")
            onProgress(app.sizeBytes, app.sizeBytes)
            target
        } catch (e: Exception) {
            part.delete()
            throw if (e is StoreException || e is kotlinx.coroutines.CancellationException) e else StoreException(friendly(e))
        }
    }

    /** Remove installers older than a day (a finished install keeps its own cached copy inside Bluebird). */
    fun cleanup() {
        val cutoff = System.currentTimeMillis() - 24L * 3600_000L
        downloads.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    }

    fun clearDownloads(): Int { var n = 0; downloads.listFiles()?.forEach { if (it.delete()) n++ }; return n }

    /* ------------------------------ helpers ------------------------------ */

    private fun open(url: String): HttpURLConnection {
        if (!StoreUrl.isHttps(url)) throw StoreException("Blocked a connection that was not https.")
        val c = java.net.URI(url).toURL().openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "BluebirdStore/1.0 (Android)")
        c.setRequestProperty("Accept-Encoding", "identity") // exact bytes, so Content-Length and SHA-256 are meaningful
        return c
    }

    private fun readLimited(input: java.io.InputStream, max: Int): String {
        val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192)
        while (true) {
            val n = input.read(buf); if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > max) throw StoreException("The catalog is too large.")
        }
        return out.toString("UTF-8")
    }

    private fun manifestId(file: File): String = ZipFile(file).use { z ->
        if (z.size() > 5000) throw StoreException("The package has too many files.")
        val entry = z.getEntry("manifest.json") ?: throw StoreException("The package has no manifest.json.")
        if (entry.size !in 1..65_536L) throw StoreException("The package manifest has an unexpected size.")
        JSONObject(z.getInputStream(entry).use { String(it.readBytes(), Charsets.UTF_8) }).optString("id", "")
    }

    private fun sha256Of(f: File): String {
        val d = MessageDigest.getInstance("SHA-256"); val buf = ByteArray(32 * 1024)
        f.inputStream().use { i -> while (true) { val n = i.read(buf); if (n < 0) break; d.update(buf, 0, n) } }
        return hex(d.digest())
    }

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
    private fun safe(s: String) = s.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private fun readMeta(): JSONObject? = runCatching { if (metaFile.isFile) JSONObject(metaFile.readText()) else null }.getOrNull()
    private fun writeMeta(url: String, etag: String) {
        runCatching { metaFile.writeText(JSONObject().put("url", url).put("etag", etag).put("fetchedAt", System.currentTimeMillis()).toString()) }
    }

    companion object {
        const val FRESH_MS = 10 * 60 * 1000L
        fun friendly(e: Throwable): String = when (e) {
            is UnknownHostException -> "You appear to be offline, or the Store can't be reached."
            is SocketTimeoutException -> "The Store took too long to respond."
            is javax.net.ssl.SSLException -> "A secure connection to the Store could not be made."
            is StoreException -> e.message ?: "Something went wrong."
            else -> e.message?.takeIf { it.isNotBlank() } ?: "Something went wrong."
        }
    }
}
