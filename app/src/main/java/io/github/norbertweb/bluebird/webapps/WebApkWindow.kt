package io.github.norbertweb.bluebird.webapps

import androidx.compose.ui.draw.clipToBounds
import io.github.norbertweb.bluebird.ui.components.KeepWebViewOutOfBlur
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.ColorUtils
import io.github.norbertweb.bluebird.browser.utils.DownloadHelper
import kotlinx.coroutines.delay
import java.net.URL

private fun sameSite(a: String, b: String): Boolean {
    fun root(h: String) = h.lowercase().split('.').takeLast(2).joinToString(".")
    return root(a) == root(b)
}

private fun isOnline(context: Context): Boolean = runCatching {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}.getOrDefault(true)

/**
 * A web app running inside a Bluebird window - used for Chrome-installed web apps ("webapk:<pkg>") and
 * for sites installed from Bluebird Browser ("pwa:<id>"). No address bar: only back, forward and reload.
 *
 * - Caching is on (offline launches fall back to the cache).
 * - A splash screen (the app icon) covers the very first paint and goes away the moment the page shows;
 *   it is skipped when the app was closed less than 30 seconds ago.
 * - Sign-in pages (Google, Microsoft, ...) stay in this window; any other link that leaves the app asks
 *   whether to open it in Bluebird Browser or the Android default browser.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebAppWindowScreen(isDark: Boolean, windowId: String) {
    val context = LocalContext.current
    val entry = remember(windowId) { WebApps.resolve(context, windowId) }
    if (entry == null) {
        Box(Modifier.fillMaxSize().background(if (isDark) Color(0xFF202020) else Color(0xFFF7F7F7)), contentAlignment = Alignment.Center) {
            Text("This web app is no longer installed.", color = if (isDark) Color.White else Color.Black, fontSize = 14.sp)
        }
        return
    }

    val surface = if (isDark) Color(0xFF1F1F1F) else Color(0xFFF3F3F3)
    val themed = entry.themeColor?.let { Color(it or (0xFF shl 24)) }
    val headerColor = themed ?: surface
    val onHeader = if (ColorUtils.calculateLuminance(headerColor.toArgb()) > 0.5) Color(0xFF1B1B1B) else Color.White
    val splashColor = entry.backgroundColor?.let { Color(it or (0xFF shl 24)) } ?: themed ?: surface
    val icon = remember(windowId) { WebAppIcons.forEntry(context, entry) }

    var web by remember(windowId) { mutableStateOf<WebView?>(null) }
    var popup by remember(windowId) { mutableStateOf<WebView?>(null) }
    var progress by remember(windowId) { mutableIntStateOf(0) }
    var canBack by remember(windowId) { mutableStateOf(false) }
    var canForward by remember(windowId) { mutableStateOf(false) }
    var customView by remember(windowId) { mutableStateOf<View?>(null) }
    var customCb by remember(windowId) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var fileCb by remember(windowId) { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingExternal by remember(windowId) { mutableStateOf<Uri?>(null) }
    var failed by remember(windowId) { mutableStateOf<Pair<Int, String>?>(null) }
    var splash by remember(windowId) { mutableStateOf(!WebAppSession.wasJustClosed(entry.key)) }
    val downloader = remember { DownloadHelper(context.applicationContext) }

    val desktop = WebAppSettings.desktopFor(context, entry.key)     // reads settings version, so edits apply live
    val appliedDesktop = remember(windowId) { booleanArrayOf(desktop) }
    val defaultUa = remember { WebSettings.getDefaultUserAgent(context) }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)); fileCb = null
    }

    fun applyUa(w: WebView, on: Boolean) {
        w.settings.userAgentString = if (on) WebDesktop.UA else WebAuth.chromeLikeUa(defaultUa)
    }

    fun routeExternal(uri: Uri, mode: ExternalLinkMode) {
        when (mode) {
            ExternalLinkMode.BLUEBIRD_BROWSER -> WebAppLauncher.openInBluebirdBrowser(context, uri.toString())
            ExternalLinkMode.SYSTEM_BROWSER -> WebAppLauncher.openInSystemBrowser(context, uri)
            ExternalLinkMode.ASK -> pendingExternal = uri
        }
    }

    fun configure(w: WebView, isPopup: Boolean) {
        w.setBackgroundColor(entry.backgroundColor?.let { it or (0xFF shl 24) } ?: AColor.WHITE)
        CookieManager.getInstance().apply { setAcceptCookie(true); setAcceptThirdPartyCookies(w, true) }
        w.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true
            allowFileAccess = false; allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true); javaScriptCanOpenWindowsAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            safeBrowsingEnabled = true
            useWideViewPort = true; loadWithOverviewMode = true
            setSupportZoom(desktop); builtInZoomControls = desktop; displayZoomControls = false
            // Caching on: normal HTTP caching online, cache first when offline.
            cacheMode = if (isOnline(context)) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
        }
        applyUa(w, desktop)
        w.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url.toString()
                val http = request.url.scheme.let { it == "http" || it == "https" }
                if (!http) { WebAppLauncher.openInSystemBrowser(context, request.url); return true }   // tel:, mailto:, intent:
                if (!request.isForMainFrame || isPopup) return false
                val host = request.url.host.orEmpty()
                if (entry.inScope(u) || sameSite(host, entry.host) || WebAuth.isAuthUrl(u)) return false
                routeExternal(request.url, WebAppSettings.externalLinks(context))
                return true
            }
            override fun onReceivedError(view: WebView, request: android.webkit.WebResourceRequest, error: android.webkit.WebResourceError) {
                if (!isPopup && request.isForMainFrame) { failed = error.errorCode to request.url.toString(); splash = false }
            }
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (!isPopup) failed = null
                if (!isPopup) progress = 5
                if (appliedDesktop[0]) view.evaluateJavascript(WebDesktop.JS, null)
            }
            override fun onPageCommitVisible(view: WebView, url: String) {
                if (!isPopup) splash = false
                if (appliedDesktop[0]) view.evaluateJavascript(WebDesktop.JS, null)
            }
            override fun onPageFinished(view: WebView, url: String) {
                if (!isPopup) { progress = 100; canBack = view.canGoBack(); canForward = view.canGoForward(); splash = false }
                if (appliedDesktop[0]) view.evaluateJavascript(WebDesktop.JS, null)
            }
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                if (!isPopup) { canBack = view.canGoBack(); canForward = view.canGoForward() }
            }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) = handler.cancel()
        }
        w.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, p: Int) {
                if (isPopup) return
                if (p >= 100 || p - progress >= 10) progress = p
                if (p >= 70) splash = false
            }
            override fun onPermissionRequest(request: PermissionRequest) = request.deny()
            override fun onGeolocationPermissionsShowPrompt(origin: String, cb: GeolocationPermissions.Callback) = cb.invoke(origin, false, false)
            override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null); fileCb = cb
                return runCatching { fileLauncher.launch(params.createIntent()); true }.getOrElse { fileCb = null; cb.onReceiveValue(null); false }
            }
            override fun onShowCustomView(view: View, cb: CustomViewCallback) { customView = view; customCb = cb }
            override fun onHideCustomView() { customView = null; customCb?.onCustomViewHidden(); customCb = null }
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                val child = WebView(context); configure(child, true); popup = child
                (resultMsg.obj as WebView.WebViewTransport).webView = child; resultMsg.sendToTarget(); return true
            }
            override fun onCloseWindow(window: WebView) { if (window === popup) { popup = null; window.destroy() } }
        }
        w.setDownloadListener { url, ua, cd, mime, len -> downloader.enqueue(url, ua, cd, mime, len, { _, _ -> }, { }) }
    }

    // Desktop-site setting changed while the window is open.
    LaunchedEffect(desktop) {
        val w = web ?: return@LaunchedEffect
        if (appliedDesktop[0] != desktop) {
            appliedDesktop[0] = desktop; applyUa(w, desktop)
            w.settings.setSupportZoom(desktop); w.settings.builtInZoomControls = desktop
            w.reload()
        }
    }
    // Never let the splash get stuck on a slow site.
    LaunchedEffect(windowId) { delay(1800); splash = false }

    DisposableEffect(windowId) {
        onDispose {
            WebAppSession.markClosed(entry.key)
            downloader.destroy()
            popup?.destroy(); popup = null
            web?.apply { stopLoading(); (parent as? ViewGroup)?.removeView(this); destroy() }
            web = null
        }
    }

    Box(Modifier.fillMaxSize().background(headerColor)) {
        Column(Modifier.fillMaxSize()) {
            if (entry.display != "fullscreen") {
                Row(Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderButton("‹", onHeader, canBack) { web?.goBack() }
                    HeaderButton("›", onHeader, canForward) { web?.goForward() }
                    HeaderButton("↻", onHeader, true) { web?.reload() }
                    Text(entry.name, color = onHeader.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                }
                if (progress in 1..99) Box(Modifier.fillMaxWidth(progress / 100f).height(2.dp).background(Color(0xFF3A96DD)))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                KeepWebViewOutOfBlur()
                AndroidView(
                    modifier = Modifier.fillMaxSize().clipToBounds(),
                    factory = { ctx -> WebView(ctx).also { w -> configure(w, false); web = w; w.loadUrl(entry.startUrl) } }
                )
                failed?.let { (code, url) ->
                    io.github.norbertweb.bluebird.browser.ui.WebErrorPage(code, url, isDark, onRetry = { failed = null; web?.reload() })
                }
                popup?.let { p -> AndroidView(modifier = Modifier.fillMaxSize(), factory = { (p.parent as? ViewGroup)?.removeView(p); p }) }
                customView?.let { v ->
                    Box(Modifier.fillMaxSize().background(Color.Black)) {
                        AndroidView(modifier = Modifier.fillMaxSize(), factory = { (v.parent as? ViewGroup)?.removeView(v); v })
                        HeaderButton("✕", Color.White, true) { customView = null; customCb?.onCustomViewHidden(); customCb = null }
                    }
                }
            }
        }

        // Splash: the page is already loading underneath; this only hides the blank first frame.
        AnimatedVisibility(visible = splash, exit = fadeOut(tween(140))) {
            Box(Modifier.fillMaxSize().background(splashColor), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (icon != null) Image(icon.asImageBitmap(), null, Modifier.size(84.dp).clip(RoundedCornerShape(18.dp)))
                    Text(entry.name, color = if (ColorUtils.calculateLuminance(splashColor.toArgb()) > 0.5) Color(0xFF1B1B1B) else Color.White,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        pendingExternal?.let { uri ->
            ExternalLinkChooser(isDark, uri, onChoose = { mode, always ->
                pendingExternal = null
                if (always) WebAppSettings.setExternalLinks(context, mode)
                routeExternal(uri, mode)
            }, onCancel = { pendingExternal = null })
        }
    }
}

@Composable
private fun ExternalLinkChooser(isDark: Boolean, uri: Uri, onChoose: (ExternalLinkMode, Boolean) -> Unit, onCancel: () -> Unit) {
    val card = if (isDark) Color(0xFF2B2B2B) else Color.White
    val text = if (isDark) Color(0xFFE6E6E6) else Color(0xFF1B1B1B)
    var always by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(onClick = onCancel), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(24.dp).widthIn(max = 380.dp).clip(RoundedCornerShape(12.dp)).background(card)
                .clickable(enabled = false) {}.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Open this link in…", color = text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(uri.host ?: uri.toString(), color = text.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ChooserButton("Bluebird Browser", true, text) { onChoose(ExternalLinkMode.BLUEBIRD_BROWSER, always) }
            ChooserButton("Android default browser", false, text) { onChoose(ExternalLinkMode.SYSTEM_BROWSER, always) }
            Row(Modifier.clip(RoundedCornerShape(6.dp)).clickable { always = !always }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (always) "☑" else "☐", color = text, fontSize = 18.sp)
                Spacer(Modifier.width(8.dp))
                Text("Always do this (change later in Settings)", color = text, fontSize = 12.sp)
            }
            Text("Cancel", color = Color(0xFF3A96DD), fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onCancel).padding(8.dp))
        }
    }
}

@Composable
private fun ChooserButton(label: String, primary: Boolean, textColor: Color, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(38.dp).clip(RoundedCornerShape(6.dp))
            .background(if (primary) Color(0xFF3A96DD) else Color(0x22808080)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, color = if (primary) Color.White else textColor, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun HeaderButton(glyph: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(glyph, color = if (enabled) color else color.copy(alpha = 0.35f), fontSize = 18.sp) }
}
