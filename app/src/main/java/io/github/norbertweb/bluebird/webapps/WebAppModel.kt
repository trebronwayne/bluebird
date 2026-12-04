package io.github.norbertweb.bluebird.webapps

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.browser.pwa.PwaApp
import io.github.norbertweb.bluebird.browser.pwa.PwaRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import java.net.URL

/** One web app, whether Chrome installed it (real Android package) or Bluebird Browser did. */
data class WebAppEntry(
    val kind: Kind,
    /** Key used for per-app settings: the package name (Chrome) or "pwa:<id>" (Bluebird). */
    val key: String,
    /** Id of its Bluebird window: "webapk:<package>" or "pwa:<id>". */
    val windowId: String,
    val name: String,
    val startUrl: String,
    val scope: String,
    val display: String,
    val themeColor: Int?,
    val backgroundColor: Int?
) {
    enum class Kind(val label: String) { CHROME("Real app (Chrome)"), BLUEBIRD("Bluebird Browser app") }

    val host: String get() = runCatching { URL(startUrl).host }.getOrDefault(startUrl)
    val origin: String get() = runCatching { URL(startUrl).let { "${it.protocol}://${it.authority}" } }.getOrDefault(startUrl)
    val packageName: String? get() = if (kind == Kind.CHROME) key else null
    val pwaId: String? get() = if (kind == Kind.BLUEBIRD) key.removePrefix("pwa:") else null

    fun inScope(url: String): Boolean {
        val s = if (scope.endsWith("/")) scope else "$scope/"
        return url == scope || url.startsWith(s) || (scope.trimEnd('/') == origin && url.startsWith(origin))
    }
}

object WebApps {
    fun fromWebApk(w: WebApkInfo) = WebAppEntry(WebAppEntry.Kind.CHROME, w.packageName, "webapk:${w.packageName}", w.name, w.startUrl, w.scope, w.display, w.themeColor, w.backgroundColor)
    fun fromPwa(a: PwaApp) = WebAppEntry(WebAppEntry.Kind.BLUEBIRD, "pwa:${a.id}", "pwa:${a.id}", a.name, a.startUrl, a.scope, a.display, a.themeColor, a.backgroundColor)

    /** Everything installed, Chrome apps first by name then Bluebird apps by name. Does I/O; call off the main thread. */
    fun all(context: Context): List<WebAppEntry> =
        WebApks.scan(context).map(::fromWebApk) + PwaRepository(context).all().sortedBy { it.name.lowercase() }.map(::fromPwa)

    fun resolve(context: Context, windowId: String): WebAppEntry? = when {
        windowId.startsWith("webapk:") -> WebApks.read(context, windowId.removePrefix("webapk:"))?.let(::fromWebApk)
        windowId.startsWith("pwa:") -> PwaRepository(context).find(windowId.removePrefix("pwa:"))?.let(::fromPwa)
        else -> null
    }
}

object WebAppIcons {
    fun toBitmap(d: Drawable, size: Int = 192): Bitmap {
        if (d is BitmapDrawable && d.bitmap != null) return d.bitmap
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); d.setBounds(0, 0, size, size); d.draw(c)
        return b
    }

    fun forEntry(context: Context, e: WebAppEntry): Bitmap? = runCatching {
        when (e.kind) {
            WebAppEntry.Kind.CHROME -> toBitmap(context.packageManager.getApplicationIcon(e.key))
            WebAppEntry.Kind.BLUEBIRD -> PwaRepository(context).find(e.key.removePrefix("pwa:"))?.let { PwaRepository(context).loadIcon(it) }
        }
    }.getOrNull()

    /** Icon for a "pwa:<id>" key (desktop shortcuts store the key as their package). */
    fun forPwaKey(context: Context, key: String): Bitmap? =
        PwaRepository(context).find(key.removePrefix("pwa:"))?.let { PwaRepository(context).loadIcon(it) }

    /** Bluebird's own launcher icon, for the browser's new-tab page. */
    fun bluebird(context: Context): Bitmap? = runCatching { toBitmap(context.packageManager.getApplicationIcon(context.packageName), 256) }.getOrNull()
}

/** Tells Start / Taskbar / Desktop lists that a Bluebird-installed web app was added or removed. */
object WebAppsRegistry {
    val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    fun notifyChanged() { changes.tryEmit(Unit) }
}

/** Lets the browser ask Bluebird to open a link in a new Bluebird Browser tab. */
object BrowserLinkBus {
    val pending = MutableStateFlow<String?>(null)
}

/** Remembers when each web app window last closed, so a quick reopen skips the splash screen. */
object WebAppSession {
    private val lastClosed = HashMap<String, Long>()
    private const val FRESH_MS = 30_000L
    fun markClosed(key: String) { synchronized(lastClosed) { lastClosed[key] = System.currentTimeMillis() } }
    fun wasJustClosed(key: String) = synchronized(lastClosed) { (lastClosed[key] ?: 0L) + FRESH_MS > System.currentTimeMillis() }
}

/** Sign-in pages stay inside the app window so cookies end up in the app, not in another browser. */
object WebAuth {
    private val hosts = setOf(
        "accounts.google.com", "accounts.youtube.com", "login.microsoftonline.com", "login.live.com", "login.microsoft.com",
        "appleid.apple.com", "idmsa.apple.com", "www.facebook.com", "m.facebook.com", "github.com", "api.twitter.com",
        "twitter.com", "x.com", "id.atlassian.com", "auth.openai.com", "discord.com", "www.linkedin.com", "signin.aws.amazon.com"
    )
    private val hostSuffixes = listOf(".okta.com", ".auth0.com", ".b2clogin.com", ".firebaseapp.com", ".onelogin.com")
    private val authPaths = listOf("/oauth", "/o/oauth2", "/signin", "/sign-in", "/login", "/log-in", "/auth", "/session", "/sso", "/saml", "/authorize", "/consent", "/v2/auth", "/servicelogin")

    fun isAuthUrl(url: String): Boolean = runCatching {
        val u = URL(url)
        val host = u.host.lowercase()
        val path = u.path.lowercase()
        if (host == "accounts.google.com" || host == "login.microsoftonline.com" || host == "login.live.com" || host == "appleid.apple.com") return true
        if (hostSuffixes.any { host.endsWith(it) }) return true
        host in hosts && authPaths.any { path.startsWith(it) || path.contains(it) }
    }.getOrDefault(false)

    /** A Chrome-looking user-agent. Google refuses sign-in from agents that say "wv" (embedded WebView). */
    fun chromeLikeUa(default: String): String = default.replace("; wv", "").replace(" Version/4.0", "")
}

object LauncherVmAccess {
    /** The same LauncherViewModel MainActivity uses, found from any Compose/Android context. */
    fun from(context: Context): LauncherViewModel? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is ComponentActivity) return runCatching { ViewModelProvider(c)[LauncherViewModel::class.java] }.getOrNull()
            c = c.baseContext
        }
        return null
    }
}

/** Desktop-site emulation shared by every web app window. */
object WebDesktop {
    const val UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36 Edg/124.0.0.0"
    const val JS = """(function(){try{
 var c='width=1280';var m=document.querySelector('meta[name=viewport]');
 if(m){if(m.getAttribute('content')!==c)m.setAttribute('content',c);}
 else if(document.head){m=document.createElement('meta');m.name='viewport';m.content=c;document.head.appendChild(m);}
 if(!window.__bbDesktop){window.__bbDesktop=1;
  try{Object.defineProperty(navigator,'userAgentData',{get:function(){return undefined}});}catch(e){}
  try{Object.defineProperty(navigator,'maxTouchPoints',{get:function(){return 0}});}catch(e){}
  try{Object.defineProperty(navigator,'platform',{get:function(){return 'Win32'}});}catch(e){}
 }}catch(e){}})();"""
}
