package io.github.norbertweb.bluebird.browser.ui.webview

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

/** Everything a tab's WebView reports back. All callbacks carry the tab id (tabs can load in the background). */
interface WebTabEvents {
    fun onPageStarted(tabId: String, url: String)
    fun onProgress(tabId: String, percent: Int)
    fun onPageFinished(tabId: String, url: String, title: String?)
    fun onError(tabId: String, url: String, message: String)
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

/** Keeps one live WebView per tab so switching tabs keeps scroll position, forms and video state. */
class WebViewStore {
    private val views = HashMap<String, WebView>()
    fun get(id: String): WebView? = views[id]
    fun has(id: String) = views.containsKey(id)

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
                    javaScriptCanOpenWindowsAutomatically = true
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
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val scheme = request.url.scheme?.lowercase()
                        return scheme != "http" && scheme != "https"
                    }
                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        events().onPageStarted(tabId, url); events().onNavState(tabId, view.canGoBack(), view.canGoForward())
                    }
                    override fun onPageFinished(view: WebView, url: String) {
                        events().onPageFinished(tabId, url, view.title); events().onNavState(tabId, view.canGoBack(), view.canGoForward())
                    }
                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        events().onUrl(tabId, url); events().onNavState(tabId, view.canGoBack(), view.canGoForward())
                    }
                    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                        if (request.isForMainFrame) events().onError(tabId, request.url.toString(), error.description?.toString() ?: "Unable to load page")
                    }
                    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                        handler.cancel()                // never bypass certificate errors
                        events().onError(tabId, view.url.orEmpty(), "Secure connection could not be verified")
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
                        val newId = events().onNewWindow() ?: return false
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

    fun destroy(id: String) { views.remove(id)?.let { runCatching { (it.parent as? ViewGroup)?.removeView(it); it.stopLoading(); it.destroy() } } }
    fun destroyAll() { views.keys.toList().forEach(::destroy) }
}

/** Shows (and pauses/resumes) the WebView that belongs to one tab. */
@Composable
fun BrowserWebView(
    tabId: String,
    url: String,
    store: WebViewStore,
    events: WebTabEvents,
    modifier: Modifier = Modifier,
    onReady: (WebView) -> Unit
) {
    val context = LocalContext.current
    val latest = rememberUpdatedState(events)
    val webView = remember(tabId) { store.getOrCreate(context, tabId) { latest.value } }

    LaunchedEffect(tabId, url) {
        // New tabs opened by window.open() have no URL yet; the engine loads them itself.
        if (url.startsWith("http", true) && webView.url != url) webView.loadUrl(url)
    }
    DisposableEffect(tabId) {
        webView.onResume(); onReady(webView)
        onDispose { webView.onPause() }
    }
    AndroidView(
        factory = { (webView.parent as? ViewGroup)?.removeView(webView); webView },
        modifier = modifier, update = {}
    )
}
