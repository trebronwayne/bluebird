package io.github.norbertweb.bluebird.browser.pwa

import android.content.Context
import android.graphics.*
import android.webkit.CookieManager
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

data class PwaCandidate(
    val app: PwaApp,
    val icon: Bitmap,
    /** True when the site meets installability rules (HTTPS + manifest + name + icon + start_url + app display mode). */
    val installable: Boolean,
    val hasManifest: Boolean
)

/** Reads what a page says about itself and turns it into an installable PwaApp. */
object PwaInspector {

    private const val PROBE_JS = """
(function(){
  function abs(u){try{return new URL(u,document.baseURI).href}catch(e){return null}}
  var m=document.querySelector('link[rel~="manifest"]');
  var t=document.querySelector('meta[name="theme-color"]');
  var n=document.querySelector('meta[name="application-name"]')||document.querySelector('meta[name="apple-mobile-web-app-title"]');
  var icons=[].slice.call(document.querySelectorAll('link[rel~="icon"],link[rel="apple-touch-icon"],link[rel="apple-touch-icon-precomposed"]')).map(function(l){
    return {href:abs(l.getAttribute('href')),sizes:l.getAttribute('sizes')||'',rel:l.rel};
  }).filter(function(i){return i.href});
  return JSON.stringify({manifest:m?abs(m.getAttribute('href')):null,theme:t?t.content:null,
    title:document.title,appName:n?n.content:null,icons:icons});
})()
"""

    /** Runs the probe inside the page. Must be called on the main thread. */
    suspend fun probe(webView: WebView): String? = suspendCancellableCoroutine { cont ->
        webView.evaluateJavascript(PROBE_JS) { raw ->
            val decoded = runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull()
            if (cont.isActive) cont.resume(decoded)
        }
    }

    suspend fun inspect(context: Context, pageUrl: String, probeJson: String?): PwaCandidate = withContext(Dispatchers.IO) {
        val probe = runCatching { JSONObject(probeJson ?: "{}") }.getOrDefault(JSONObject())
        val pageTitle = probe.optString("title").trim()
        val appName = probe.optString("appName").trim()
        val manifestUrl = probe.optString("manifest").takeIf { it.isNotBlank() && it != "null" }
        val manifest = manifestUrl?.let { fetchText(it) }?.let { runCatching { JSONObject(it) }.getOrNull() }

        val name = manifest?.optString("name")?.trim().orEmpty()
            .ifBlank { manifest?.optString("short_name")?.trim().orEmpty() }
            .ifBlank { appName }
            .ifBlank { pageTitle.substringBefore(" - ").substringBefore(" | ").trim() }
            .ifBlank { runCatching { URL(pageUrl).host }.getOrDefault("Web app") }
        val shortName = manifest?.optString("short_name")?.trim().orEmpty().ifBlank { name }.take(24)

        val base = manifestUrl ?: pageUrl
        val startUrl = manifest?.optString("start_url")?.takeIf { it.isNotBlank() }?.let { resolve(base, it) } ?: pageUrl
        val scope = manifest?.optString("scope")?.takeIf { it.isNotBlank() }?.let { resolve(base, it) }
            ?: startUrl.substringBeforeLast('/', PwaApp.originOf(startUrl)).let { if (it.length < PwaApp.originOf(startUrl).length) PwaApp.originOf(startUrl) else it }
        val display = manifest?.optString("display")?.ifBlank { null } ?: "browser"
        val theme = parseColor(manifest?.optString("theme_color")) ?: parseColor(probe.optString("theme"))
        val bg = parseColor(manifest?.optString("background_color"))
        val orientation = manifest?.optString("orientation")?.ifBlank { null } ?: "any"

        // ---- icon ----
        var icon: Bitmap? = null
        var maskable = false
        val manifestIcons = manifest?.optJSONArray("icons")
        if (manifestIcons != null) {
            data class Cand(val url: String, val size: Int, val maskable: Boolean)
            val cands = (0 until manifestIcons.length()).mapNotNull { i ->
                val o = manifestIcons.optJSONObject(i) ?: return@mapNotNull null
                val src = o.optString("src").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val type = o.optString("type").lowercase(Locale.ROOT)
                if (type.contains("svg") || src.substringBefore('?').endsWith(".svg", true)) return@mapNotNull null
                Cand(resolve(base, src), maxSize(o.optString("sizes")), o.optString("purpose").contains("maskable"))
            }
            val ordered = cands.sortedWith(
                compareByDescending<Cand> { it.maskable && it.size >= 192 }
                    .thenByDescending { it.size in 192..512 }
                    .thenByDescending { if (it.size <= 512) it.size else 0 }
            )
            for (c in ordered.take(3)) {
                icon = fetchBitmap(c.url)
                if (icon != null) { maskable = c.maskable; break }
            }
        }
        if (icon == null) {
            val links = probe.optJSONArray("icons")
            if (links != null) {
                val list = (0 until links.length()).mapNotNull { links.optJSONObject(it) }
                    .sortedByDescending { (if (it.optString("rel").contains("apple")) 1000 else 0) + maxSize(it.optString("sizes")) }
                for (o in list.take(3)) {
                    val href = o.optString("href")
                    if (href.substringBefore('?').endsWith(".svg", true)) continue
                    icon = fetchBitmap(href); if (icon != null) break
                }
            }
        }
        if (icon == null) icon = fetchBitmap(PwaApp.originOf(pageUrl) + "/favicon.ico")
        val finalIcon = icon ?: letterIcon(name, theme ?: 0xFF0F6CBD.toInt())

        val installable = pageUrl.startsWith("https://", true) && manifest != null &&
            (manifest.optString("name").isNotBlank() || manifest.optString("short_name").isNotBlank()) &&
            manifestIcons != null && manifestIcons.length() > 0 &&
            display in setOf("standalone", "fullscreen", "minimal-ui")

        val id = UUID.nameUUIDFromBytes(startUrl.toByteArray()).toString().take(13)
        PwaCandidate(
            app = PwaApp(id, name, shortName, startUrl, scope, if (display == "browser") "standalone" else display,
                theme, bg, orientation, "$id.png", maskable, manifestUrl),
            icon = finalIcon, installable = installable, hasManifest = manifest != null
        )
    }

    // ---------- helpers ----------
    private fun resolve(base: String, rel: String) = runCatching { URL(URL(base), rel).toString() }.getOrDefault(rel)

    private fun maxSize(sizes: String): Int =
        sizes.split(' ').mapNotNull { it.lowercase(Locale.ROOT).substringBefore('x').toIntOrNull() }.maxOrNull() ?: 0

    private fun parseColor(raw: String?): Int? {
        var s = raw?.trim().orEmpty()
        if (s.isEmpty()) return null
        if (s.startsWith("#") && s.length == 4) s = "#" + s.drop(1).map { "$it$it" }.joinToString("")
        return runCatching { Color.parseColor(s) }.getOrNull()
    }

    private fun open(url: String): HttpURLConnection? {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) return null
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000; readTimeout = 8000; instanceFollowRedirects = true
            runCatching { CookieManager.getInstance().getCookie(url) }.getOrNull()?.let { setRequestProperty("Cookie", it) }
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
        }
    }

    private fun fetchBytes(url: String, max: Int = 2_000_000): ByteArray? = runCatching {
        val c = open(url) ?: return null
        try {
            if (c.responseCode !in 200..299) return null
            c.inputStream.use { ins ->
                val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(8192); var total = 0
                while (true) { val n = ins.read(buf); if (n < 0) break; total += n; if (total > max) return null; out.write(buf, 0, n) }
                out.toByteArray()
            }
        } finally { c.disconnect() }
    }.getOrNull()

    private fun fetchText(url: String): String? = fetchBytes(url, 500_000)?.toString(Charsets.UTF_8)
    private fun fetchBitmap(url: String): Bitmap? = fetchBytes(url)?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size) }.getOrNull() }

    fun letterIcon(name: String, color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color; c.drawRoundRect(0f, 0f, 192f, 192f, 36f, 36f, p)
        p.color = Color.WHITE; p.textSize = 110f; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText(name.trim().take(1).uppercase(), 96f, 96f - (p.descent() + p.ascent()) / 2, p)
        return bmp
    }
}
