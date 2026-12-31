package io.github.norbertweb.bluebird.browser.pwa

import android.content.Context
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Message
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.norbertweb.bluebird.browser.utils.DownloadHelper
import io.github.norbertweb.bluebird.webapps.ExternalLinkMode
import io.github.norbertweb.bluebird.webapps.WebAppLauncher
import io.github.norbertweb.bluebird.webapps.WebAppSession
import io.github.norbertweb.bluebird.webapps.WebAppSettings
import io.github.norbertweb.bluebird.webapps.WebAuth
import io.github.norbertweb.bluebird.webapps.WebDesktop
import java.net.URL

/**
 * Standalone window for an installed web app. No address bar (standalone), full screen
 * (fullscreen) or a thin origin bar (minimal-ui). Navigation outside the app's scope opens
 * in the real browser. Pure Views so it starts instantly and works at any window size.
 */
class PwaActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(io.github.norbertweb.bluebird.i18n.BluebirdLanguages.wrapContext(newBase))
    }

    private lateinit var app: PwaApp
    private lateinit var root: LinearLayout
    private lateinit var holder: FrameLayout
    private lateinit var web: WebView
    private lateinit var progress: ProgressBar
    private lateinit var downloader: DownloadHelper
    private var popup: WebView? = null
    private var splash: View? = null
    private var desktop = false
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var customView: View? = null
    private var customCb: WebChromeClient.CustomViewCallback? = null
    private var fileCb: ValueCallback<Array<Uri>>? = null

    private val fileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        fileCb?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r.resultCode, r.data)); fileCb = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A broken icon, theme or WebView must never take the whole app down - say so and close instead.
        try { setUp() } catch (t: Throwable) {
            io.github.norbertweb.bluebird.i18n.Toast.makeText(this, "Couldn't open this app (${t.javaClass.simpleName})", io.github.norbertweb.bluebird.i18n.Toast.LENGTH_LONG).show()
            finish()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setUp() {
        val id = intent.getStringExtra(PwaInstaller.EXTRA_PWA_ID) ?: intent.data?.host
        val found = id?.let { PwaRepository(this).find(it) }
        if (found == null) { finish(); return }
        app = found
        downloader = DownloadHelper(applicationContext)

        val theme = app.themeColor ?: app.backgroundColor ?: Color.WHITE
        val lightBars = ColorUtils.calculateLuminance(theme) > 0.5
        title = app.name
        when {
            app.orientation.startsWith("portrait") -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT
            app.orientation.startsWith("landscape") -> requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE
        }
        @Suppress("DEPRECATION")
        setTaskDescription(ActivityManager.TaskDescription(app.name, PwaRepository(this).loadIcon(app), theme or (0xFF shl 24)))

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = lightBars
        controller.isAppearanceLightNavigationBars = lightBars
        val fullscreen = app.display == "fullscreen"

        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(theme) }
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            if (fullscreen) v.setPadding(0, 0, 0, ime.bottom)
            else v.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        web = WebView(this)
        holder = FrameLayout(this)
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3), Gravity.TOP)
        }
        if (app.display == "minimal-ui") root.addView(buildMiniBar(theme, lightBars))
        holder.addView(web, FrameLayout.LayoutParams(-1, -1))
        holder.addView(progress)
        desktop = WebAppSettings.desktopFor(this, "pwa:${app.id}")
        if (!WebAppSession.wasJustClosed("pwa:${app.id}")) {
            val bg = (app.backgroundColor ?: theme) or (0xFF shl 24)
            splash = FrameLayout(this).apply {
                setBackgroundColor(bg)
                addView(android.widget.ImageView(context).apply {
                    PwaRepository(context).loadIcon(app)?.let { setImageBitmap(it) }
                    layoutParams = FrameLayout.LayoutParams(dp(84), dp(84), Gravity.CENTER)
                })
            }
            holder.addView(splash, FrameLayout.LayoutParams(-1, -1))
            handler.postDelayed({ hideSplash() }, 1800)   // never let it stick on a slow site
        }
        root.addView(holder, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        configure(web)
        web.loadUrl(app.startUrl)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    customView != null -> hideCustom()
                    popup != null -> closePopup()
                    web.canGoBack() -> web.goBack()
                    else -> finish()
                }
            }
        })
    }

    private fun online(): Boolean = runCatching {
        val cm = getSystemService(android.net.ConnectivityManager::class.java)
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(true)

    private var errorPage: View? = null

    private fun hideError() { errorPage?.let { holder.removeView(it) }; errorPage = null }

    private fun showError(code: Int, url: String) {
        hideError(); hideSplash()
        val dark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        errorPage = androidx.compose.ui.platform.ComposeView(this).apply {
            setContent {
                io.github.norbertweb.bluebird.ui.components.BluebirdDirection {
                    io.github.norbertweb.bluebird.browser.ui.WebErrorPage(code, url, dark, onRetry = { hideError(); web.reload() })
                }
            }
        }
        holder.addView(errorPage, FrameLayout.LayoutParams(-1, -1))
    }

    private fun hideSplash() {
        val v = splash ?: return
        splash = null
        v.animate().alpha(0f).setDuration(140).withEndAction { (v.parent as? ViewGroup)?.removeView(v) }.start()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildMiniBar(theme: Int, light: Boolean): View {
        val fg = if (light) Color.parseColor("#1B1B1B") else Color.WHITE
        fun btn(glyph: String, onClick: () -> Unit) = TextView(this).apply {
            text = glyph; textSize = 20f; setTextColor(fg); gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(40)); setOnClickListener { onClick() }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(theme)
            addView(btn("\u2039") { if (web.canGoBack()) web.goBack() })
            addView(TextView(context).apply {
                text = "\uD83D\uDD12 ${app.origin.substringAfter("://")}"; setTextColor(fg); textSize = 12f; maxLines = 1
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(btn("\u21BB") { web.reload() })
            addView(btn("\u2197") { openExternal(Uri.parse(web.url ?: app.startUrl)) })
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure(w: WebView) {
        w.setBackgroundColor(app.backgroundColor ?: Color.WHITE)
        CookieManager.getInstance().apply { setAcceptCookie(true); setAcceptThirdPartyCookies(w, true) }
        w.settings.apply {
            javaScriptEnabled = true; domStorageEnabled = true
            allowFileAccess = false; allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
            setSupportMultipleWindows(true); javaScriptCanOpenWindowsAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            safeBrowsingEnabled = true
            builtInZoomControls = false; displayZoomControls = false
            useWideViewPort = true; loadWithOverviewMode = true
            userAgentString = if (desktop) WebDesktop.UA else WebAuth.chromeLikeUa(userAgentString)   // looks like Chrome so sign-in works
            cacheMode = if (online()) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
            if (desktop) { setSupportZoom(true); builtInZoomControls = true; displayZoomControls = false }
        }
        w.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url.toString()
                val http = request.url.scheme.let { it == "http" || it == "https" }
                if (!http) { openExternal(request.url); return true }              // tel:, mailto:, intent:
                if (!request.isForMainFrame || view === popup) return false        // sub-resources and sign-in popups
                val host = request.url.host.orEmpty()
                if (app.inScope(url) || host.split('.').takeLast(2) == URL(app.origin).host.split('.').takeLast(2) || WebAuth.isAuthUrl(url)) return false
                if (WebAppSettings.externalLinks(this@PwaActivity) == ExternalLinkMode.BLUEBIRD_BROWSER) WebAppLauncher.openInBluebirdBrowser(this@PwaActivity, url)
                else openExternal(request.url)
                return true
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                if (view === web && request.isForMainFrame) showError(error.errorCode, request.url.toString())
            }
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (view === web) { hideError(); progress.visibility = View.VISIBLE }
                if (desktop) view.evaluateJavascript(WebDesktop.JS, null)
            }
            override fun onPageCommitVisible(view: WebView, url: String) { if (view === web) hideSplash(); if (desktop) view.evaluateJavascript(WebDesktop.JS, null) }
            override fun onPageFinished(view: WebView, url: String) {
                if (view === web) { progress.visibility = View.GONE; hideSplash() }
                if (desktop) view.evaluateJavascript(WebDesktop.JS, null)
            }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) = handler.cancel()
        }
        w.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, p: Int) { if (view === web) { progress.progress = p; if (p >= 70) hideSplash() } }
            override fun onPermissionRequest(request: PermissionRequest) = request.deny()  // camera/mic permissions are not declared by Bluebird
            override fun onGeolocationPermissionsShowPrompt(origin: String, cb: GeolocationPermissions.Callback) = cb.invoke(origin, false, false)
            override fun onShowFileChooser(view: WebView, cb: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                fileCb?.onReceiveValue(null); fileCb = cb
                return runCatching { fileLauncher.launch(params.createIntent()); true }.getOrElse { fileCb = null; cb.onReceiveValue(null); false }
            }
            override fun onShowCustomView(view: View, cb: CustomViewCallback) {
                if (customView != null) { cb.onCustomViewHidden(); return }
                customView = view; customCb = cb
                view.setBackgroundColor(Color.BLACK)
                root.addView(view, LinearLayout.LayoutParams(-1, -1))
                holder.visibility = View.GONE
            }
            override fun onHideCustomView() = hideCustom()
            override fun onCreateWindow(view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message): Boolean {
                val child = WebView(this@PwaActivity)
                configure(child)
                popup = child
                holder.addView(child, FrameLayout.LayoutParams(-1, -1))
                (resultMsg.obj as WebView.WebViewTransport).webView = child
                resultMsg.sendToTarget()
                return true
            }
            override fun onCloseWindow(window: WebView) { if (window === popup) closePopup() }
        }
        w.setDownloadListener { url, ua, cd, mime, len ->
            downloader.enqueue(url, ua, cd, mime, len, { _, _ -> }, { })
        }
    }

    private fun hideCustom() {
        customView?.let { root.removeView(it) }
        customView = null; customCb?.onCustomViewHidden(); customCb = null
        holder.visibility = View.VISIBLE
    }

    private fun closePopup() {
        popup?.let { holder.removeView(it); it.destroy() }
        popup = null
    }

    private fun openExternal(uri: Uri) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)) }
    }

    override fun onResume() { super.onResume(); if (::web.isInitialized) web.onResume() }
    override fun onPause() { if (::web.isInitialized) web.onPause(); super.onPause() }
    override fun onDestroy() {
        if (::app.isInitialized) WebAppSession.markClosed("pwa:${app.id}")
        handler.removeCallbacksAndMessages(null)
        if (::downloader.isInitialized) downloader.destroy()
        if (::web.isInitialized) { closePopup(); (web.parent as? ViewGroup)?.removeView(web); web.destroy() }
        super.onDestroy()
    }
}
