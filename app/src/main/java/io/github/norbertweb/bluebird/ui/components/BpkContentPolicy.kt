package io.github.norbertweb.bluebird.ui.components

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Locale

/**
 * Serves the pages of a .bpk package with a Content-Security-Policy that the package cannot remove.
 *
 * The request interceptor alone does not see WebSocket connections, and a remote page that reached a
 * frame or a form target would get the native bridge. The policy closes both. It does not cover WebRTC
 * completely: the constructors are removed from each served page, but a page can reach them again
 * through an empty child frame.
 */
internal object BpkContentPolicy {

    fun isInside(uri: Uri, root: File): Boolean {
        if (!uri.scheme.equals("file", ignoreCase = true)) return false
        val file = runCatching { File(uri.path ?: return false).canonicalFile }.getOrNull() ?: return false
        val base = runCatching { root.canonicalFile }.getOrNull() ?: return false
        return file.path == base.path || file.path.startsWith(base.path + File.separator)
    }

    fun forbidden(): WebResourceResponse =
        WebResourceResponse("text/plain", "UTF-8", 403, "Forbidden", emptyMap(), ByteArrayInputStream(ByteArray(0)))

    private fun policy(internet: Boolean): String {
        // Always: no remote frames, no remote form targets, no plug-in content.
        val common = "form-action file:; object-src 'none'; base-uri file:"
        return if (internet) "frame-src file: data: blob:; $common"
        else "default-src file: data: blob: 'unsafe-inline' 'unsafe-eval'; connect-src file: data: blob:; $common"
    }

    private const val NO_WEBRTC = "<script>['RTCPeerConnection','webkitRTCPeerConnection'].forEach(function(n){" +
        "try{Object.defineProperty(window,n,{value:undefined,writable:false,configurable:false})}catch(e){}})</script>"

    /** Puts the policy ahead of everything in the page, after the doctype so the layout mode stays the same. */
    fun guardHtml(html: String, internet: Boolean): String {
        val text = html.removePrefix("\uFEFF")
        val doctype = Regex("^\\s*(<!--[\\s\\S]*?-->\\s*)*<!doctype[^>]*>", RegexOption.IGNORE_CASE).find(text)?.value.orEmpty()
        val guard = "<meta charset=\"utf-8\"><meta http-equiv=\"Content-Security-Policy\" content=\"${policy(internet)}\">" +
            if (internet) "" else NO_WEBRTC
        return doctype + guard + text.substring(doctype.length)
    }

    /**
     * The response for a file: request inside the package, or null to let the WebView read the file itself
     * (scripts, styles, pictures, fonts and media, none of which are opened as a page).
     */
    fun serve(uri: Uri, internet: Boolean): WebResourceResponse? {
        val file = File(uri.path ?: return forbidden())
        if (!file.isFile) return null
        val headers = mapOf("Content-Security-Policy" to policy(internet))
        fun respond(mime: String, body: ByteArray) =
            WebResourceResponse(mime, "UTF-8", 200, "OK", headers, ByteArrayInputStream(body))
        return when (file.extension.lowercase(Locale.ROOT)) {
            "html", "htm" -> respond("text/html", guardHtml(file.readText(Charsets.UTF_8), internet).toByteArray(Charsets.UTF_8))
            "svg" -> {
                // An SVG opened in a frame can run script, and it cannot carry a policy tag.
                val body = file.readBytes()
                if (Regex("<script|\\son[a-z]+\\s*=", RegexOption.IGNORE_CASE).containsMatchIn(String(body, Charsets.UTF_8))) forbidden()
                else respond("image/svg+xml", body)
            }
            "js", "mjs", "css", "json", "wasm", "map",
            "png", "jpg", "jpeg", "gif", "webp", "bmp", "ico", "avif",
            "woff", "woff2", "ttf", "otf",
            "mp3", "wav", "ogg", "m4a", "aac", "flac", "mp4", "webm", "mkv" -> null
            // Anything else must not be guessed to be a page.
            else -> respond("text/plain", file.readBytes())
        }
    }
}
