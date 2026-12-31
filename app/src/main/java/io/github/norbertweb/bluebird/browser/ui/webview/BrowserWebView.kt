package io.github.norbertweb.bluebird.browser.ui.webview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clipToBounds
import io.github.norbertweb.bluebird.browser.ui.WebLoading
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.norbertweb.bluebird.ui.components.KeepWebViewOutOfBlur

/** Everything a tab's WebView reports back. All callbacks carry the tab id (tabs can load in the background). */
interface WebTabEvents {
    fun onPageStarted(tabId: String, url: String)
    fun onProgress(tabId: String, percent: Int)
    fun onPageFinished(tabId: String, url: String, title: String?)
    fun onError(tabId: String, url: String, errorCode: Int)
    fun onTitle(tabId: String, title: String)
    fun onUrl(tabId: String, url: String)
    fun onFavicon(tabId: String, icon: Bitmap?)
    fun onNavState(tabId: String, canBack: Boolean, canForward: Boolean)
    fun onDownload(url: String, ua: String, cd: String, mime: String, len: Long)
    fun onNewWindow(): String?                              // creates a tab and returns its id
    fun onCloseWindow(tabId: String)
    fun onShowCustomView(view: View, cb: WebChromeClient.CustomViewCallback)
    fun onHideCustomView()
    fun onFileChooser(cb: ValueCallback<Array<Uri>>, params: WebChromeClient.FileChooserParams): Boolean
}

const val DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36 Edg/124.0.0.0"

/**
 * Chrome-style "Desktop site": besides the user-agent, force a wide layout viewport and hide the
 * "mobile" signals that responsive sites read from JavaScript.
 */
private const val DESKTOP_JS = """(function(){try{
 var c='width=1280';var m=document.querySelector('meta[name=viewport]');
 if(m){if(m.getAttribute('content')!==c)m.setAttribute('content',c);}
 else if(document.head){m=document.createElement('meta');m.name='viewport';m.content=c;document.head.appendChild(m);}
 if(!window.__bbDesktop){window.__bbDesktop=1;
  try{Object.defineProperty(navigator,'userAgentData',{get:function(){return undefined}});}catch(e){}
  try{Object.defineProperty(navigator,'maxTouchPoints',{get:function(){return 0}});}catch(e){}
  try{Object.defineProperty(navigator,'platform',{get:function(){return 'Win32'}});}catch(e){}
 }}catch(e){}})();"""

/** Keeps one live WebView per tab so switching tabs keeps scroll position, forms and video state. */
class WebViewStore {
    private val views = HashMap<String, WebView>()
    /** Tabs whose WebView already had its first load (or was created by window.open and loads itself). */
    internal val started = HashSet<String>()
    internal val lastNonce = HashMap<String, Int>()
    internal val desktop = HashMap<String, Boolean>()
    /** Tabs whose WebView has drawn a page at least once. */
    internal val painted = mutableStateMapOf<String, Boolean>()
    fun get(id: String): WebView? = views[id]
    fun has(id: String) = views.containsKey(id)
    fun markStarted(id: String) { started.add(id) }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(context: android.content.Context, tabId: String, events: () -> WebTabEvents): WebView =
        views.getOrPut(tabId) {
            WebView(context).apply {
                val self = this
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true            // required by most PWAs
                    databaseEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    setSupportMultipleWindows(true)     // window.open / target=_blank / sign-in popups become tabs
                    // Only a real tap may open a new window. Pages (ads, trackers) that call window.open on their
                    // own used to create and switch to a new tab behind your back, which looked like random flashing.
                    javaScriptCanOpenWindowsAutomatically = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    mediaPlaybackRequiresUserGesture = true
                    safeBrowsingEnabled = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportZoom(true)
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
                CookieManager.getInstance().apply { setAcceptCookie(true); setAcceptThirdPartyCookies(self, true) }
                webViewClient = object : WebViewClient() {
                    private var pageUrl: String? = null
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val scheme = request.url.scheme?.lowercase()
                        return scheme != "http" && scheme != "https"
                    }
                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        pageUrl = url; events().onPageStarted(tabId, url); events().onNavState(tabId, view.canGoBack(), view.canGoForward())
                        if (desktop[tabId] == true) view.evaluateJavascript(DESKTOP_JS, null)
                    }
                    override fun onPageCommitVisible(view: WebView, url: String) {
                        painted[tabId] = true
                        if (desktop[tabId] == true) view.evaluateJavascript(DESKTOP_JS, null)
                    }
                    override fun onPageFinished(view: WebView, url: String) {
                        painted[tabId] = true
                        events().onPageFinished(tabId, url, view.title); events().onNavState(tabId, view.canGoBack(), view.canGoForward())
                        if (desktop[tabId] == true) view.evaluateJavascript(DESKTOP_JS, null)
                    }
                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        events().onUrl(tabId, url); events().onNavState(tabId, view.canGoBack(), view.canGoForward())
                    }
                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) events().onError(tabId, request.url.toString(), error.errorCode)
                    }
                    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                        handler.cancel()                // never bypass certificate errors
                        // A blocked picture or script must not replace the whole page with an error.
                        if (error.url == pageUrl || error.url == view.url) events().onError(tabId, error.url, ERROR_FAILED_SSL_HANDSHAKE)
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView, p: Int) = events().onProgress(tabId, p)
                    override fun onReceivedTitle(view: WebView, title: String?) = events().onTitle(tabId, title.orEmpty())
                    override fun onReceivedIcon(view: WebView, icon: Bitmap?) = events().onFavicon(tabId, icon)
                    // Camera, microphone and location aren't declared by Bluebird, so sites can't get them.
                    override fun onPermissionRequest(request: PermissionRequest) = request.deny()
                    override fun onGeolocationPermissionsShowPrompt(origin: String, cb: GeolocationPermissions.Callback) = cb.invoke(origin, false, false)
                    override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams) = events().onFileChooser(cb, params)
                    override fun onShowCustomView(view: View, cb: CustomViewCallback) = events().onShowCustomView(view, cb)
                    override fun onHideCustomView() = events().onHideCustomView()
                    override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                        if (!isUserGesture) return false
                        val newId = events().onNewWindow() ?: return false
                        markStarted(newId)
                        val child = getOrCreate(view.context, newId, events)
                        (resultMsg.obj as WebView.WebViewTransport).webView = child
                        resultMsg.sendToTarget()
                        return true
                    }
                    override fun onCloseWindow(window: WebView) { events().onCloseWindow(tabId) }
                }
                setDownloadListener { u, ua, cd, mime, len -> events().onDownload(u, ua, cd, mime, len) }
            }
        }

    fun destroy(id: String) { painted.remove(id); views.remove(id)?.let { runCatching { (it.parent as? ViewGroup)?.removeView(it); it.stopLoading(); it.destroy() } } }
    fun destroyAll() { views.keys.toList().forEach(::destroy) }
}

/**
 * Shows (and pauses/resumes) the WebView that belongs to one tab.
 *
 * Loading is driven by an explicit request ([loadRequest] + [loadNonce]) and NEVER by the page's own
 * URL. The previous version re-loaded whenever the tab's URL differed from webView.url, but while a
 * navigation is pending webView.url still holds the OLD page, so every link click or SPA route change
 * restarted the load - that was the random flashing.
 */
@Composable
fun BrowserWebView(
    tabId: String,
    initialUrl: String,
    loadRequest: String?,
    loadNonce: Int,
    desktopMode: Boolean,
    store: WebViewStore,
    events: WebTabEvents,
    modifier: Modifier = Modifier,
    isDark: Boolean = false,
    onReady: (WebView) -> Unit
) {
    val context = LocalContext.current
    val latest = rememberUpdatedState(events)
    val webView = remember(tabId) { store.getOrCreate(context, tabId) { latest.value } }

    LaunchedEffect(tabId, loadNonce, desktopMode) {
        val first = store.started.add(tabId)
        val previousDesktop = store.desktop.put(tabId, desktopMode) ?: false
        // User agent first, so the very first request already carries it. Untouched when nothing changed:
        // re-writing WebView settings can trigger a relayout.
        if (first || previousDesktop != desktopMode) webView.settings.userAgentString = if (desktopMode) DESKTOP_UA else null
        when {
            first -> (loadRequest ?: initialUrl).takeIf { it.startsWith("http", true) }?.let { webView.loadUrl(it) }
            store.lastNonce[tabId] != loadNonce -> loadRequest?.takeIf { it.startsWith("http", true) }?.let { webView.loadUrl(it) }
            previousDesktop != desktopMode -> webView.reload()
        }
        store.lastNonce[tabId] = loadNonce
    }
    DisposableEffect(tabId) {
        webView.onResume(); onReady(webView)
        onDispose { webView.onPause() }
    }
    KeepWebViewOutOfBlur()
    // clipToBounds: before its first frame a WebView can paint outside its own area and darken the
    // whole browser. The loading layer then keeps the unfinished page hidden.
    Box(modifier.clipToBounds()) {
        AndroidView(
            factory = { (webView.parent as? ViewGroup)?.removeView(webView); webView },
            modifier = Modifier.fillMaxSize().clipToBounds(), update = {}
        )
        if (store.painted[tabId] != true) WebLoading(isDark)
    }
}
