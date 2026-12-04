package io.github.norbertweb.bluebird.webapps

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import java.net.URL

/** Clearing cached files and saved data for a web app. Call on the main thread (WebView rule). */
object WebAppData {

    /**
     * Clears the shared web cache (files, images, scripts). Android keeps ONE HTTP cache for all web
     * content in Bluebird, so this affects every web app and the browser; it never signs you out.
     */
    fun clearCache(context: Context) {
        runCatching { WebView(context.applicationContext).apply { clearCache(true); destroy() } }
    }

    /**
     * Removes what the site stored for this app: local storage, IndexedDB, service-worker caches and
     * cookies (so you are signed out). Scoped to the app's own site, other sites are untouched.
     */
    fun clearAppData(entry: WebAppEntry) {
        val origin = entry.origin
        runCatching { WebStorage.getInstance().deleteOrigin(origin) }
        val cm = CookieManager.getInstance()
        val host = runCatching { URL(origin).host }.getOrNull() ?: return
        val labels = host.split('.')
        // "a.b.example.com" -> a.b.example.com, b.example.com, example.com (never a bare TLD)
        val domains = (0..(labels.size - 2).coerceAtLeast(0)).map { labels.drop(it).joinToString(".") }
        listOf(origin, "$origin/").distinct().forEach { url ->
            cm.getCookie(url)?.split(';')?.mapNotNull { it.substringBefore('=').trim().takeIf(String::isNotEmpty) }?.forEach { name ->
                cm.setCookie(url, "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/")
                domains.forEach { d ->
                    cm.setCookie(url, "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Domain=$d")
                    cm.setCookie(url, "$name=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=/; Domain=.$d")
                }
            }
        }
        cm.flush()
    }
}
