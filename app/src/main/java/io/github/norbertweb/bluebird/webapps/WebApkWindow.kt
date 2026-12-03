package io.github.norbertweb.bluebird.webapps

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.ColorUtils
import io.github.norbertweb.bluebird.browser.utils.DownloadHelper

/**
 * Renders a Chrome-installed web app inside a Bluebird window. The package is only used to learn the
 * app's start URL, scope, name and colours; the page itself runs in a Bluebird WebView, so it behaves
 * like a standalone app (no address bar, links outside the app's scope open outside the window).
 *
 * Note: this WebView has its own cookie jar, separate from Chrome's. Sites may ask you to sign in again.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebApkWindowScreen(isDark: Boolean, packageName: String) {
    val context = LocalContext.current
    val info = remember(packageName) { WebApks.read(context, packageName) }
    if (info == null) {
        Box(Modifier.fillMaxSize().background(if (isDark) Color(0xFF202020) else Color(0xFFF7F7F7)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("This web app could not be read.", color = if (isDark) Color.White else Color.Black, fontSize = 14.sp)
                Text("Open the Android app instead", color = Color(0xFF3A96DD), fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { WebAppLauncher.launchAndroid(context, packageName) }.padding(10.dp))
            }
        }
        return
    }

    val theme = info.themeColor?.let { it or (0xFF shl 24) }
    val headerColor = theme?.let { Color(it) } ?: if (isDark) Color(0xFF1F1F1F) else Color(0xFFF3F3F3)
    val onHeader = if (ColorUtils.calculateLuminance(headerColor.toArgb()) > 0.5) Color(0xFF1B1B1B) else Color.White

    var web by remember(packageName) { mutableStateOf<WebView?>(null) }
    var popup by remember(packageName) { mutableStateOf<WebView?>(null) }
    var progress by remember(packageName) { mutableIntStateOf(0) }
    var canBack by remember(packageName) { mutableStateOf(false) }
    var customView by remember(packageName) { mutableStateOf<View?>(null) }
    var customCb by remember(packageName) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var fileCb by remember(packageName) { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val downloader = remember { DownloadHelper(context.applicationContext) }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)); fileCb = null
    }

    fun openOutside(uri: Uri) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }

    fun configure(w: WebView, isPopup: Boolean) {
        w.setBackgroundColor(info.backgroundColor?.let { it or (0xFF shl 24) } ?: AColor.WHITE)
        CookieManager.getInstance().apply { setAcceptCookie(true); setAcceptThirdPartyCookies(w, true) }
        w.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true
            allowFileAccess = false; allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true); javaScriptCanOpenWindowsAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            safeBrowsingEnabled = true
            useWideViewPort = true; loadWithOverviewMode = true
            setSupportZoom(false); builtInZoomControls = false; displayZoomControls = false
            userAgentString = userAgentString.replace("; wv", "")
        }
        w.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url.toString()
                val http = request.url.scheme.let { it == "http" || it == "https" }
                if (http && (!request.isForMainFrame || info.inScope(u) || isPopup)) return false
                openOutside(request.url); return true
            }
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { if (!isPopup) progress = 5 }
            override fun onPageFinished(view: WebView, url: String) { if (!isPopup) { progress = 100; canBack = view.canGoBack() } }
            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) { if (!isPopup) canBack = view.canGoBack() }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) = handler.cancel()
        }
        w.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, p: Int) { if (!isPopup && (p >= 100 || p - progress >= 10)) progress = p }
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

    DisposableEffect(packageName) {
        onDispose {
            downloader.destroy()
            popup?.destroy(); popup = null
            web?.apply { stopLoading(); (parent as? ViewGroup)?.removeView(this); destroy() }
            web = null
        }
    }

    Column(Modifier.fillMaxSize().background(headerColor)) {
        if (info.display != "fullscreen") {
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderButton("‹", onHeader, enabled = canBack) { web?.goBack() }
                HeaderButton("↻", onHeader, enabled = true) { web?.reload() }
                Text("🔒 ${info.host}", color = onHeader.copy(alpha = 0.8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                HeaderButton("↗", onHeader, enabled = true) { WebAppLauncher.launchAndroid(context, packageName) }
            }
            if (progress in 1..99) Box(Modifier.fillMaxWidth(progress / 100f).height(2.dp).background(Color(0xFF3A96DD)))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).also { w -> configure(w, false); web = w; w.loadUrl(info.startUrl) }
                }
            )
            popup?.let { p ->
                AndroidView(modifier = Modifier.fillMaxSize(), factory = { (p.parent as? ViewGroup)?.removeView(p); p })
            }
            customView?.let { v ->
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(modifier = Modifier.fillMaxSize(), factory = { (v.parent as? ViewGroup)?.removeView(v); v })
                    HeaderButton("✕", Color.White, enabled = true) { customView = null; customCb?.onCustomViewHidden(); customCb = null }
                }
            }
        }
    }
}

@Composable
private fun HeaderButton(glyph: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(glyph, color = if (enabled) color else color.copy(alpha = 0.35f), fontSize = 17.sp) }
}
