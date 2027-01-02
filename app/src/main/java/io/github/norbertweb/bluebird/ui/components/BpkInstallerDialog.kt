package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.SystemClock
import android.os.Looper
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.norbertweb.bluebird.R
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.i18n.ui
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipFile
import kotlin.math.ceil

data class BpkInstallActions(
    val addToStart: Boolean = true,
    val pinToTaskbar: Boolean = false,
    val createDesktopShortcut: Boolean = false
)

/**
 * Windows 11 "App Installer" palette (named InstallerPalette so it never clashes with the private W11 in WidgetsPanel.kt).
 * Every value below was measured from the reference screenshot (524×343 window):
 * page #F3F3F3 · button #496925 with #436615 / #365C00 borders · tile #5D822F ·
 * progress fill #05B024 on #E6E6E6 with a #CECECE border · secondary text #616161.
 */
private object InstallerPalette {
    val bgLight = Color(0xFFF3F3F3)
    val bgDark = Color(0xFF202020)
    val secLight = Color(0xFF616161)
    val secDark = Color(0xFFC8C8C8)
    val linkLight = Color(0xFF0067C0)
    val linkDark = Color(0xFF60CDFF)
    val button = Color(0xFF496925)
    val buttonBorder = Color(0xFF436615)
    val buttonBorderBottom = Color(0xFF365C00)
    val tile = Color(0xFF5D822F)
    val progressFill = Color(0xFF05B024)
    val trackLight = Color(0xFFE6E6E6)
    val trackBorderLight = Color(0xFFCECECE)
    val trackDark = Color(0xFF3A3A3A)
    val trackBorderDark = Color(0xFF505050)
    val shield = Color(0xFFFFC83D)
    val shieldEdge = Color(0xFFD9A21B)
    val error = Color(0xFFC42B1C)
    val errorDark = Color(0xFFFF99A4)
}

/**
 * The installer window has ONE fixed size per app (see [bpkInstallerWindowSize]) and is not resizable, like the
 * Windows 11 App Installer. Pages therefore never scroll: each page is laid out to fit, and anything that could
 * still overflow is clipped or truncated. Only NARROW (a phone narrower than the window) restacks the buttons.
 */
private class InstallerFit(val narrow: Boolean)
private val LocalInstallerFit = compositionLocalOf { InstallerFit(narrow = false) }

/** The content block: fills the space above the button rows and is clipped, never scrolled. */
private fun ColumnScope.contentModifier(): Modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds()

/** Pushes the buttons to the bottom of the fixed window. */
@Composable
private fun ColumnScope.FlexSpacer() { Spacer(Modifier.weight(1f)) }

private val PACE_POINTS = listOf(
    0.00f to 0.02f, 0.10f to 0.12f, 0.40f to 0.45f, 0.48f to 0.47f, 0.62f to 0.66f,
    0.70f to 0.72f, 0.74f to 0.74f, 0.90f to 0.93f, 1.00f to 1.00f
)

internal enum class InstallPhase { LOADING, INVALID, READY, INSTALLING, DONE, FAILED }

internal data class BpkFolderChoice(val name: String, val path: String, val target: String)

/**
 * Single source of truth for one installation. Both the built-in Windows 11 screens and the
 * JS bridge used by developer-designed installers talk to this class, so they can never disagree.
 *
 * Fixes over the previous implementation:
 *  - a failed install no longer leaves the package unusable (the stage folder is rebuilt on retry);
 *  - failures are reported to custom installers instead of being swallowed;
 *  - install location and shortcut choices made in a custom installer are honoured;
 *  - the install location is validated before work starts, with a readable message.
 */
internal class BpkInstallerController(
    context: Context,
    val packageFile: File,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private val manager = BpkPackageManager(appContext)

    var phase by mutableStateOf(InstallPhase.LOADING)
        private set
    var staged by mutableStateOf<StagedBpkPackage?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf(0f)
        private set
    var stageLabel by mutableStateOf(appContext.getString(R.string.bpk_install_preparing))
        private set
    var installed by mutableStateOf<InstalledBpkApp?>(null)
        private set
    var installedBytes by mutableStateOf(0L)
        private set
    var accent by mutableStateOf(InstallerPalette.button)
        private set
    var tile by mutableStateOf(InstallerPalette.tile)
        private set

    var installPath by mutableStateOf("")
    private var installSecondsOverride: Int? = null
    var options by mutableStateOf(BpkInstallActions(addToStart = false))

    /** True once a custom installer used installSelfManaged(): it shows its own finish page. */
    @Volatile var selfManaged = false
        private set

    /** Set by the WebView host so progress can be pushed to the page. */
    @Volatile var emit: ((String) -> Unit)? = null

    private var stageKey = ""
    private var lastEmitted = -1f
    @Volatile private var cachedSha256: String? = null

    /** SHA-256 of the .bpk file (computed once, off the UI thread by the callers). */
    fun sha256(): String {
        cachedSha256?.let { return it }
        val computed = runCatching { manager.sha256(packageFile) }.getOrDefault("")
        cachedSha256 = computed
        return computed
    }

    val manifest: BpkManifest? get() = staged?.manifest
    val hasCustomInstaller: Boolean get() = staged?.hasCustomInstaller == true

    fun load() {
        phase = InstallPhase.LOADING
        error = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val s = manager.stage(packageFile)
                    Triple(s, directorySize(s.stageDir), readInstallerMeta(s.stageDir))
                }
            }
            result.onSuccess { (s, bytes, brand) ->
                staged = s
                installedBytes = bytes
                brand.accent?.let { accent = it }
                brand.tile?.let { tile = it }
                installSecondsOverride = brand.installSeconds
                installPath = defaultPath(s.manifest)
                phase = InstallPhase.READY
                emitState()
            }.onFailure {
                error = it.message ?: "Invalid Bluebird package"
                phase = InstallPhase.INVALID
                emitState()
            }
        }
    }

    fun defaultPath(m: BpkManifest): String = File(manager.programFilesDir, sanitizePathPart(m.name)).absolutePath

    /** Returns a user-readable problem, or null if [path] is acceptable. */
    fun validatePath(path: String): String? {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return appContext.getString(R.string.bpk2_path_empty)
        val root = runCatching { manager.bluebirdRoot.canonicalFile }.getOrNull()
            ?: return appContext.getString(R.string.bpk2_path_invalid)
        val chosen = runCatching { File(trimmed).canonicalFile }.getOrNull()
            ?: return appContext.getString(R.string.bpk2_path_invalid)
        if (chosen.path == root.path) return appContext.getString(R.string.bpk2_path_root)
        if (!chosen.path.startsWith(root.path + File.separator)) return appContext.getString(R.string.bpk2_path_outside)
        if (BpkPackageManager.isSystemFolder(root, chosen)) return appContext.getString(R.string.bpk2_path_invalid)
        return null
    }

    /** Folders offered by "Browse". Hidden folders (such as .staging) are never listed. */
    fun folders(): List<BpkFolderChoice> {
        val root = manager.bluebirdRoot
        val part = sanitizePathPart(manifest?.name ?: "App")
        val dirs = buildList {
            add(root)
            root.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") && !BpkPackageManager.isSystemFolder(root, it) }
                ?.sortedBy { it.name.lowercase() }?.forEach { add(it) }
        }.distinctBy { it.absolutePath }
        return dirs.map { folder ->
            val target = if (folder == root) File(root, "Program Files/$part") else File(folder, part)
            BpkFolderChoice(
                name = folder.name.ifBlank { appContext.getString(R.string.bpk_storage_default_folder) },
                path = folder.absolutePath,
                target = target.absolutePath
            )
        }
    }

    /**
     * How long the progress screen runs. The real copy takes well under a second, which feels like a phone,
     * not a PC, so the screen is paced on purpose (5–15 s). A package can pin it with "installSeconds" in
     * metadata/installer.json. Otherwise it depends on the app: developer test packages are short (5 s);
     * everything else grows with its size and with the number of capabilities it asks for.
     */
    fun installDurationMs(): Long {
        installSecondsOverride?.let { return it.coerceIn(3, 30) * 1000L }
        val m = manifest
        if (m?.id?.startsWith("dev.bluebird.bpk") == true) return 5_000L
        val megabytes = installedBytes / 1_048_576.0
        val seconds = 6.0 + (m?.permissions?.size ?: 0) * 1.5 + (megabytes * 2.0).coerceAtMost(4.0)
        return (seconds.coerceIn(5.0, 15.0) * 1000).toLong()
    }

    /** Set while Bluebird's own "Install?" question is on screen; the value is the self-managed flag. */
    var confirmSelfManaged by mutableStateOf<Boolean?>(null)
        private set

    /** A package's own installer page may only ask. The person answers in a dialog the page cannot draw. */
    fun askToInstall(selfManagedMode: Boolean) {
        if (phase == InstallPhase.INSTALLING || phase == InstallPhase.DONE || staged == null) return
        confirmSelfManaged = selfManagedMode
    }

    fun answerInstall(yes: Boolean) {
        val mode = confirmSelfManaged ?: return
        confirmSelfManaged = null
        if (yes) install(mode) else emitState()
    }

    fun install(selfManagedMode: Boolean = false) {
        if (phase == InstallPhase.INSTALLING || phase == InstallPhase.DONE) return
        val base = staged ?: return
        validatePath(installPath)?.let { fail(it); return }
        selfManaged = selfManagedMode
        error = null
        lastEmitted = -1f
        progress = 0.02f
        stageKey = "preparing"
        stageLabel = appContext.getString(R.string.bpk_install_preparing)
        phase = InstallPhase.INSTALLING
        emitState()
        val target = File(installPath.trim())
        val startedAt = SystemClock.elapsedRealtime()
        val minMs = installDurationMs()

        // Pacing: the bar and the stage text follow a clock, not the (near-instant) file copy.
        // It never reaches 100% by itself: only a finished install AND an elapsed clock complete the page.
        scope.launch {
            while (phase == InstallPhase.INSTALLING) {
                val f = ((SystemClock.elapsedRealtime() - startedAt).toFloat() / minMs).coerceIn(0f, 1f)
                applyPace(pace(f))
                delay(120)
            }
        }

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    // BpkPackageManager.install() deletes its staging folder when it finishes, success or not.
                    // After a failure the folder is gone, so rebuild it before trying again.
                    val usable = if (base.stageDir.isDirectory) base else manager.stage(packageFile)
                    if (usable !== base) staged = usable
                    manager.install(usable, target) { _, _ -> /* real progress is ignored: pacing drives the UI */ }
                }
            }
            val failure = result.exceptionOrNull()
            if (failure == null) {
                val remaining = minMs - (SystemClock.elapsedRealtime() - startedAt)
                if (remaining > 0) delay(remaining)
                installed = result.getOrNull()
                progress = 1f
                stageKey = "done"
                stageLabel = appContext.getString(R.string.bpk_install_complete)
                phase = InstallPhase.DONE
                emitState()
            } else {
                // Failures are shown immediately; there is nothing to wait for.
                error = failure.message ?: appContext.getString(R.string.bpk_install_failed)
                progress = 0f
                stageKey = "failed"
                stageLabel = appContext.getString(R.string.bpk_install_failed)
                phase = InstallPhase.FAILED
                emitState()
            }
        }
    }

    private fun fail(message: String) {
        error = message
        phase = InstallPhase.FAILED
        stageLabel = appContext.getString(R.string.bpk_install_failed)
        emitState()
    }

    /** Time (0..1) to displayed progress, with a couple of small stalls so it behaves like a real installer. */
    private fun pace(f: Float): Float {
        for (i in 1 until PACE_POINTS.size) {
            val (x1, y1) = PACE_POINTS[i]
            if (f <= x1) {
                val (x0, y0) = PACE_POINTS[i - 1]
                return y0 + (y1 - y0) * ((f - x0) / (x1 - x0)).coerceIn(0f, 1f)
            }
        }
        return 1f
    }

    private fun applyPace(p: Float) {
        val (key, label) = when {
            p < 0.60f -> "copying" to R.string.bpk_stage_copying
            p < 0.74f -> "optimizing" to R.string.bpk_stage_optimizing
            p < 0.86f -> "launcher" to R.string.bpk_stage_launcher
            p < 0.93f -> "cache" to R.string.bpk_stage_cache
            else -> "register" to R.string.bpk_stage_register
        }
        val changedStage = key != stageKey
        stageKey = key
        if (changedStage) stageLabel = appContext.getString(label)
        progress = p.coerceIn(0f, 0.99f)
        if (changedStage || progress - lastEmitted >= 0.005f) emitState()
    }

    fun phaseName(): String = when (phase) {
        InstallPhase.LOADING -> "loading"
        InstallPhase.INVALID, InstallPhase.FAILED -> "error"
        InstallPhase.READY -> "ready"
        InstallPhase.INSTALLING -> "installing"
        InstallPhase.DONE -> "done"
    }

    fun stateJson(): String = JSONObject()
        .put("type", "state")
        .put("phase", phaseName())
        .put("progress", progress.toDouble())
        .put("stage", stageKey)
        .put("label", stageLabel)
        .put("error", error.orEmpty())
        .toString()

    private fun emitState() {
        lastEmitted = progress
        emit?.invoke(stateJson())
    }

    /** Remove the stage folder if no install is using it. */
    fun release() {
        if (phase != InstallPhase.INSTALLING) staged?.stageDir?.deleteRecursively()
    }

    private class InstallerMeta(val accent: Color?, val tile: Color?, val installSeconds: Int?)

    // Optional metadata/installer.json:
    //   { "accent": "#496925", "tile": "#5d822f", "installSeconds": 9, "width": 524, "height": 428 }
    // (width/height are read by [bpkInstallerWindowSize] before the window opens.)
    private fun readInstallerMeta(stageDir: File): InstallerMeta = runCatching {
        val f = File(stageDir, "metadata/installer.json")
        if (!f.isFile || f.length() > 16 * 1024) return@runCatching InstallerMeta(null, null, null)
        val o = JSONObject(f.readText())
        fun color(key: String): Color? = o.optString(key).takeIf { it.isNotBlank() }
            ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
        InstallerMeta(color("accent"), color("tile"), o.optInt("installSeconds", -1).takeIf { it > 0 })
    }.getOrDefault(InstallerMeta(null, null, null))

    private fun directorySize(dir: File): Long = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}

private fun sanitizePathPart(value: String): String =
    value.trim().replace(Regex("[\\/:*?\"<>|]"), "_").ifBlank { "BluebirdApp" }

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB")
    var v = bytes.toDouble()
    var i = 0
    while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
    return if (i == 0) "${v.toInt()} ${units[i]}" else String.format(java.util.Locale.US, "%.1f %s", v, units[i])
}

/**
 * Single-window BPK installation wizard.
 *
 * Important: this is NOT an AlertDialog. It is rendered directly inside WindowManager's existing
 * floating window, preventing the old "two windows" effect. Packages without their own installer get
 * the built-in Windows 11 App Installer screens; packages that ship installer/ get a WebView.
 */
@Composable
fun BpkInstallerDialog(
    packageFile: File,
    isDark: Boolean,
    onInstalled: (InstalledBpkApp, BpkInstallActions) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(packageFile.absolutePath) { BpkInstallerController(context, packageFile, scope) }
    // Decode the icon once, off the main thread (it used to be decoded on every recomposition).
    val icon by produceState<Bitmap?>(initialValue = null, packageFile.absolutePath) {
        value = withContext(Dispatchers.IO) { BpkPackageIcon.decode(packageFile) }
    }

    LaunchedEffect(controller) { controller.load() }
    DisposableEffect(controller) { onDispose { controller.release() } }

    val c = controller
    val bg = if (isDark) InstallerPalette.bgDark else InstallerPalette.bgLight
    val finish: () -> Unit = {
        c.installed?.let { onInstalled(it, c.options) }
        onDismiss()
    }

    val design = remember(packageFile.absolutePath) { bpkInstallerWindowSize(packageFile) }
    BoxWithConstraints(Modifier.fillMaxSize().background(bg)) {
        // The window opens at exactly the design size. On a smaller canvas (a phone) the built-in pages are
        // scaled down as a whole, so every page still fits without scrolling. Custom installers do the same
        // in JavaScript (a WebView ignores Compose's density), so they are left alone here.
        val scale = if (c.hasCustomInstaller) 1f
        else minOf(1f, maxWidth / design.width, maxHeight / design.height).coerceAtLeast(0.5f)
        val base = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(base.density * scale, base.fontScale)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
        val fit = InstallerFit(narrow = maxWidth < 440.dp)
        CompositionLocalProvider(LocalInstallerFit provides fit) {
        when {
            c.phase == InstallPhase.LOADING -> Column(
                Modifier.fillMaxSize().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(30.dp), color = c.accent)
                Spacer(Modifier.height(12.dp))
                Text(context.getString(R.string.bpk_install_preparing), color = textColor(isDark), fontSize = 14.sp)
            }

            c.phase == InstallPhase.INVALID -> InvalidPackagePage(c, isDark, onDismiss)

            c.hasCustomInstaller -> CustomInstallerHost(c, isDark, icon, onDismiss, finish)

            else -> NativeInstallerFlow(c, isDark, icon, onDismiss, finish)
        }
        }
        }
        }
    }
}

private fun textColor(isDark: Boolean) = if (isDark) Color.White else Color.Black
private fun secColor(isDark: Boolean) = if (isDark) InstallerPalette.secDark else InstallerPalette.secLight

/* ------------------------------------------------------------------------------------------ *
 *  Built-in screens — Windows 11 App Installer
 * ------------------------------------------------------------------------------------------ */

@Composable
private fun NativeInstallerFlow(
    c: BpkInstallerController,
    isDark: Boolean,
    icon: Bitmap?,
    onDismiss: () -> Unit,
    onFinish: () -> Unit
) {
    var step by remember(c) { mutableStateOf(0) }          // 0 = install prompt, 1 = customize
    var showDetails by remember(c) { mutableStateOf(false) }
    if (c.manifest == null) return

    when {
        c.phase == InstallPhase.INSTALLING -> ProgressPage(c, isDark, icon)
        c.phase == InstallPhase.DONE -> DonePage(c, isDark, icon, showPlacement = false, onFinish = onFinish)
        c.phase == InstallPhase.FAILED -> FailedPage(c, isDark, onClose = onDismiss, onRetry = { c.install(false) })
        showDetails -> DetailsPage(c, isDark, onBack = { showDetails = false })
        step == 1 -> CustomizePage(c, isDark, onBack = { step = 0 }, onInstall = { c.install(false) })
        else -> PromptPage(
            c = c, isDark = isDark, icon = icon,
            onInstall = { c.install(false) },
            onCancel = onDismiss,
            onCustomize = { step = 1 },
            onLearnMore = { showDetails = true }
        )
    }
}

/** Page 1 — "Install <app>?" exactly as measured from the Windows 11 App Installer. */
@Composable
private fun PromptPage(
    c: BpkInstallerController,
    isDark: Boolean,
    icon: Bitmap?,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onCustomize: () -> Unit,
    onLearnMore: () -> Unit
) {
    val ctx = LocalContext.current
    val m = c.manifest ?: return
    val text = textColor(isDark)
    val sec = secColor(isDark)
    val link = if (isDark) InstallerPalette.linkDark else InstallerPalette.linkLight
    val caps = m.permissions

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = contentModifier()
                .padding(start = 21.dp, end = 21.dp, top = 16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        ctx.getString(R.string.bpk2_install_title, m.name),
                        color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        ctx.getString(R.string.bpk2_kind), color = link, fontSize = 12.sp, lineHeight = 15.sp,
                        modifier = Modifier.clickable(onClick = onCustomize)
                    )
                    Text(ctx.getString(R.string.bpk2_publisher, m.publisher), color = text, fontSize = 12.sp, lineHeight = 15.sp)
                    Text(ctx.getString(R.string.bpk2_version, m.version), color = text, fontSize = 12.sp, lineHeight = 15.sp)
                }
                Tile(icon, c.tile)
            }
            Spacer(Modifier.height(15.dp))
            Text(ctx.getString(R.string.bpk2_capabilities), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
            if (caps.isEmpty()) {
                Text("• " + ctx.getString(R.string.bpk2_no_capabilities), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
            } else {
                caps.take(4).forEach { cap ->
                    Text("• " + bpkCapabilityLabel(ctx, cap), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
                }
                if (caps.size > 4) {
                    Text("• +${caps.size - 4} more", color = sec, fontSize = 12.sp, lineHeight = 15.sp)
                }
            }
            if (m.description.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(m.description, color = sec, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }

        // controls row: checkbox left, Install / Cancel right (95×25, 12 gap, 22 below)
        if (LocalInstallerFit.current.narrow) {
            // Narrow window: checkbox on its own line, buttons below it (side by side they squeezed the label).
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                W11Check(ctx.getString(R.string.bpk_add_start_menu), c.options.addToStart, c.accent, text, sec) {
                    c.options = c.options.copy(addToStart = it)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                    W11Button(ctx.getString(R.string.bpk_install), c.accent) { onInstall() }
                    W11Button(ctx.getString(R.string.bpk_cancel), c.accent) { onCancel() }
                }
            }
        } else Row(
            modifier = Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            W11Check(ctx.getString(R.string.bpk_add_start_menu), c.options.addToStart, c.accent, text, sec) {
                c.options = c.options.copy(addToStart = it)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                W11Button(ctx.getString(R.string.bpk_install), c.accent) { onInstall() }
                W11Button(ctx.getString(R.string.bpk_cancel), c.accent) { onCancel() }
            }
        }

        // info band with shield (y≈298 in the reference)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 21.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ⓘ", color = sec, fontSize = 16.sp)
            Shield()
            Text(
                buildAnnotatedString {
                    append(ctx.getString(R.string.bpk2_trust_warning))
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append(ctx.getString(R.string.bpk2_learn_more)) }
                },
                color = text, fontSize = 12.sp, lineHeight = 15.sp,
                modifier = Modifier.weight(1f).clickable(onClick = onLearnMore)
            )
        }
    }
}

/** Page 2 — location and shortcuts. */
@Composable
private fun CustomizePage(
    c: BpkInstallerController,
    isDark: Boolean,
    onBack: () -> Unit,
    onInstall: () -> Unit
) {
    val ctx = LocalContext.current
    val m = c.manifest ?: return
    val text = textColor(isDark)
    val sec = secColor(isDark)
    var browsing by remember(c) { mutableStateOf(false) }
    val problem = remember(c.installPath) { c.validatePath(c.installPath) }
    val fieldBg = if (isDark) Color(0xFF2D2D2D) else Color.White
    val stroke = if (isDark) Color(0x29FFFFFF) else Color(0x24000000)

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = contentModifier()
                .padding(start = 21.dp, end = 21.dp, top = 16.dp)
        ) {
            Text(ctx.getString(R.string.bpk2_customize_title), color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(ctx.getString(R.string.bpk2_customize_sub, m.name), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(16.dp))
            Text(ctx.getString(R.string.bpk_install_location), color = text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = c.installPath,
                    onValueChange = { c.installPath = it },
                    singleLine = true,
                    textStyle = TextStyle(color = text, fontSize = 12.sp),
                    cursorBrush = SolidColor(text),
                    modifier = Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(4.dp)).background(fieldBg)
                        .border(1.dp, if (problem != null) (if (isDark) InstallerPalette.errorDark else InstallerPalette.error) else stroke, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                W11Button(ctx.getString(R.string.bpk_browse), c.accent, width = 80.dp, height = 28.dp) { browsing = !browsing }
            }
            if (browsing) {
                Spacer(Modifier.height(6.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(fieldBg).border(1.dp, stroke, RoundedCornerShape(4.dp))
                ) {
                    c.folders().take(4).forEach { f ->
                        Column(
                            Modifier.fillMaxWidth().clickable { c.installPath = f.target; browsing = false }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(f.name, color = text, fontSize = 12.sp)
                        }
                    }
                }
            }
            if (problem != null) {
                Spacer(Modifier.height(8.dp))
                Text(problem, color = if (isDark) InstallerPalette.errorDark else InstallerPalette.error, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            if (!browsing) {
                W11ToggleRow(ctx.getString(R.string.bpk_add_start_menu), c.options.addToStart, c.accent, text, sec, isDark) { c.options = c.options.copy(addToStart = it) }
                W11ToggleRow(ctx.getString(R.string.bpk_pin_taskbar), c.options.pinToTaskbar, c.accent, text, sec, isDark) { c.options = c.options.copy(pinToTaskbar = it) }
                W11ToggleRow(ctx.getString(R.string.bpk_desktop_shortcut), c.options.createDesktopShortcut, c.accent, text, sec, isDark) { c.options = c.options.copy(createDesktopShortcut = it) }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
        ) {
            W11Button(ctx.getString(R.string.bpk_install), c.accent, enabled = problem == null) { onInstall() }
            W11Button(ctx.getString(R.string.bpk2_back), c.accent) { onBack() }
        }
    }
}

/** Page 3 — progress, in the Windows 11 flyout style (15px bar, #05B024 on #E6E6E6, #CECECE border). */
@Composable
private fun ProgressPage(c: BpkInstallerController, isDark: Boolean, icon: Bitmap?) {
    val ctx = LocalContext.current
    val m = c.manifest ?: return
    val text = textColor(isDark)
    val sec = secColor(isDark)
    val animated by animateFloatAsState(c.progress, tween(260), label = "bpk-progress")
    var elapsed by remember(c) { mutableStateOf(0) }
    LaunchedEffect(c.phase) {
        elapsed = 0
        while (c.phase == InstallPhase.INSTALLING) { delay(1000); elapsed++ }
    }
    val clock = String.format(java.util.Locale.US, "%02d:%02d", elapsed / 60, elapsed % 60)

    Column(Modifier.fillMaxSize().padding(start = 21.dp, end = 21.dp, top = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(ctx.getString(R.string.bpk2_installing_title, m.name), color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(ctx.getString(R.string.bpk2_busy, clock), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
            }
            Tile(icon, c.tile)
        }
        FlexSpacer()
        val track = if (isDark) InstallerPalette.trackDark else InstallerPalette.trackLight
        val trackBorder = if (isDark) InstallerPalette.trackBorderDark else InstallerPalette.trackBorderLight
        Box(Modifier.fillMaxWidth().height(15.dp).background(track).border(1.dp, trackBorder)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(animated.coerceIn(0f, 1f)).background(InstallerPalette.progressFill))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(c.stageLabel, color = text, fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.weight(1f))
            Text("${(animated * 100).toInt()}%", color = text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.End) {
            W11Button(ctx.getString(R.string.bpk_cancel), c.accent, enabled = false) {}
        }
    }
}

/** Final page. [showPlacement] is true only for legacy custom installers that never chose shortcuts. */
@Composable
private fun DonePage(
    c: BpkInstallerController,
    isDark: Boolean,
    icon: Bitmap?,
    showPlacement: Boolean,
    onFinish: () -> Unit
) {
    val ctx = LocalContext.current
    val m = c.manifest ?: return
    val text = textColor(isDark)
    val sec = secColor(isDark)
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = contentModifier()
                .padding(start = 21.dp, end = 21.dp, top = 16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(ctx.getString(R.string.bpk2_ready_title, m.name), color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text(ctx.getString(R.string.bpk2_ready_sub), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("• " + ctx.getString(R.string.bpk2_version, m.version), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
                    Text("• " + (c.installed?.installDir ?: c.installPath), color = sec, fontSize = 12.sp, lineHeight = 15.sp)
                }
                Tile(icon, c.tile)
            }
            if (showPlacement) {
                Spacer(Modifier.height(16.dp))
                Text(ctx.getString(R.string.bpk_choose_placement), color = text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                W11ToggleRow(ctx.getString(R.string.bpk_add_start_menu), c.options.addToStart, c.accent, text, sec, isDark) { c.options = c.options.copy(addToStart = it) }
                W11ToggleRow(ctx.getString(R.string.bpk_pin_taskbar), c.options.pinToTaskbar, c.accent, text, sec, isDark) { c.options = c.options.copy(pinToTaskbar = it) }
                W11ToggleRow(ctx.getString(R.string.bpk_desktop_shortcut), c.options.createDesktopShortcut, c.accent, text, sec, isDark) { c.options = c.options.copy(createDesktopShortcut = it) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 22.dp), horizontalArrangement = Arrangement.End) {
            W11Button(ctx.getString(R.string.bpk_finish), c.accent) { onFinish() }
        }
    }
}

@Composable
private fun FailedPage(c: BpkInstallerController, isDark: Boolean, onClose: () -> Unit, onRetry: () -> Unit) {
    val ctx = LocalContext.current
    val text = textColor(isDark)
    Column(Modifier.fillMaxSize().padding(start = 21.dp, end = 21.dp, top = 16.dp)) {
        Text(ctx.getString(R.string.bpk2_failed_title, c.manifest?.name.orEmpty()), color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(c.error.orEmpty(), color = if (isDark) InstallerPalette.errorDark else InstallerPalette.error, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
        FlexSpacer()
        Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            W11Button(ctx.getString(R.string.bpk2_try_again), c.accent) { onRetry() }
            W11Button(ctx.getString(R.string.bpk_close), c.accent) { onClose() }
        }
    }
}

@Composable
private fun InvalidPackagePage(c: BpkInstallerController, isDark: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val text = textColor(isDark)
    Column(Modifier.fillMaxSize().padding(start = 21.dp, end = 21.dp, top = 16.dp)) {
        Text(ctx.getString(R.string.bpk_install_invalid_title), color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(c.error.orEmpty(), color = secColor(isDark), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
        FlexSpacer()
        Row(Modifier.fillMaxWidth().padding(bottom = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
            W11Button(ctx.getString(R.string.bpk_retry), c.accent) { c.load() }
            W11Button(ctx.getString(R.string.bpk_close), c.accent) { onClose() }
        }
    }
}

/** "Learn more" — shows exactly what is about to be installed, including the package hash. */
@Composable
private fun DetailsPage(c: BpkInstallerController, isDark: Boolean, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val m = c.manifest ?: return
    val text = textColor(isDark)
    val sec = secColor(isDark)
    val hash by produceState("…", c.packageFile.absolutePath) {
        value = withContext(Dispatchers.IO) { c.sha256().ifBlank { "—" } }
    }
    @Composable fun row(label: String, value: String) {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text(label, color = sec, fontSize = 12.sp, lineHeight = 15.sp, modifier = Modifier.width(100.dp))
            Text(value, color = text, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
    }
    Column(Modifier.fillMaxSize()) {
        Column(contentModifier().padding(start = 21.dp, end = 21.dp, top = 16.dp)) {
            Text(ctx.getString(R.string.bpk2_details_title), color = text, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            row(ctx.getString(R.string.bpk2_detail_name), m.name)
            row(ctx.getString(R.string.bpk2_detail_id), m.id)
            row(ctx.getString(R.string.bpk2_detail_file), c.packageFile.name)
            row(ctx.getString(R.string.bpk2_detail_size), formatBytes(c.installedBytes))
            row(ctx.getString(R.string.bpk2_detail_location), c.installPath)
            row(ctx.getString(R.string.bpk2_detail_sha), hash)
        }
        Row(Modifier.fillMaxWidth().padding(start = 21.dp, end = 21.dp, top = 8.dp, bottom = 22.dp), horizontalArrangement = Arrangement.End) {
            W11Button(ctx.getString(R.string.bpk2_back), c.accent) { onBack() }
        }
    }
}

/* ------------------------------------------------------------------------------------------ *
 *  Small Windows 11 controls
 * ------------------------------------------------------------------------------------------ */

/** Install / Cancel button: 95×25, radius 4, #496925 with #436615 → #365C00 border. */
@Composable
private fun W11Button(
    label: String,
    accent: Color,
    enabled: Boolean = true,
    width: androidx.compose.ui.unit.Dp = 95.dp,
    height: androidx.compose.ui.unit.Dp = 25.dp,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = Modifier.width(width).height(height).alpha(if (enabled) 1f else 0.45f)
            .clip(shape).background(accent)
            .border(1.dp, Brush.verticalGradient(listOf(InstallerPalette.buttonBorder, InstallerPalette.buttonBorderBottom)), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color.White, fontSize = 12.sp) }
}

/** 15×15 checkbox, filled with the accent colour when checked. */
@Composable
private fun W11Check(label: String, checked: Boolean, accent: Color, text: Color, sec: Color, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier.size(15.dp).clip(RoundedCornerShape(3.dp))
                .background(if (checked) accent else Color.Transparent)
                .border(1.dp, if (checked) accent else sec, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) { if (checked) Text("✓", color = Color.White, fontSize = 11.sp) }
        Text(label, color = text, fontSize = 12.sp)
    }
}

@Composable
private fun W11ToggleRow(label: String, on: Boolean, accent: Color, text: Color, sec: Color, isDark: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = text, fontSize = 12.sp)
        Box(
            modifier = Modifier.size(width = 38.dp, height = 18.dp).clip(RoundedCornerShape(9.dp))
                .background(if (on) accent else Color.Transparent)
                .border(1.dp, if (on) accent else sec, RoundedCornerShape(9.dp)),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(Modifier.padding(horizontal = 4.dp).size(10.dp).clip(CircleShape).background(if (on) Color.White else sec))
        }
    }
}

/** 71×71 app tile at the top-right, #5D822F by default. */
@Composable
private fun Tile(icon: Bitmap?, color: Color) {
    Box(Modifier.size(71.dp).background(color), contentAlignment = Alignment.Center) {
        if (icon != null) Image(bitmap = icon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(44.dp))
    }
}

/** The yellow shield used in the Windows info band. */
@Composable
private fun Shield() {
    Canvas(Modifier.size(width = 32.dp, height = 36.dp)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.5f, h * 0.03f)
            lineTo(w * 0.06f, h * 0.17f)
            lineTo(w * 0.06f, h * 0.45f)
            cubicTo(w * 0.06f, h * 0.70f, w * 0.25f, h * 0.90f, w * 0.5f, h * 0.97f)
            cubicTo(w * 0.75f, h * 0.90f, w * 0.94f, h * 0.70f, w * 0.94f, h * 0.45f)
            lineTo(w * 0.94f, h * 0.17f)
            close()
        }
        drawPath(p, InstallerPalette.shield)
        drawPath(p, InstallerPalette.shieldEdge, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f))
        drawRoundRect(
            Color(0xFF222222), topLeft = Offset(w * 0.45f, h * 0.25f),
            size = androidx.compose.ui.geometry.Size(w * 0.10f, h * 0.33f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f)
        )
        drawCircle(Color(0xFF222222), radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.71f))
    }
}

/* ------------------------------------------------------------------------------------------ *
 *  Developer-designed installers (installer/index.html) + JS bridge v2
 * ------------------------------------------------------------------------------------------ */

@Composable
private fun CustomInstallerHost(
    c: BpkInstallerController,
    isDark: Boolean,
    icon: Bitmap?,
    onDismiss: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var webView by remember(c) { mutableStateOf<WebView?>(null) }

    DisposableEffect(c) {
        onDispose {
            c.emit = null
            webView?.apply {
                stopLoading()
                removeJavascriptInterface("BluebirdInstaller")
                loadUrl("about:blank")
                removeAllViews()
                destroy()
            }
            webView = null
        }
    }

    // Legacy installers (install() only) get the native result pages; self-managed ones draw their own.
    val legacyDone = c.phase == InstallPhase.DONE && !c.selfManaged
    val legacyFailed = c.phase == InstallPhase.FAILED && !c.selfManaged

    val asked = c.manifest
    if (c.confirmSelfManaged != null && asked != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { c.answerInstall(false) },
            title = { Text(stringResource(R.string.bpk2_install_title, asked.name)) },
            text = {
                val capabilities = asked.permissions.joinToString("\n") { "• " + bpkCapabilityLabel(context, it) }
                Text(
                    stringResource(R.string.bpk2_publisher, asked.publisher) + "\n" +
                        stringResource(R.string.bpk2_version, asked.version) + "\n\n" +
                        if (capabilities.isEmpty()) stringResource(R.string.bpk2_no_capabilities)
                        else stringResource(R.string.bpk2_capabilities) + "\n" + capabilities
                )
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { c.answerInstall(true) }) { Text(ui("Install")) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { c.answerInstall(false) }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    Box(Modifier.fillMaxSize()) {
        val stage = c.staged
        if (stage != null) {
            KeepWebViewOutOfBlur()
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    WebView(viewContext).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = true
                        settings.allowContentAccess = false
                        // A package's installer page is untrusted: it must not be able to read other files.
                        settings.allowFileAccessFromFileURLs = false
                        settings.allowUniversalAccessFromFileURLs = false
                        settings.blockNetworkLoads = true
                        settings.setSupportZoom(false)
                        settings.cacheMode = WebSettings.LOAD_NO_CACHE
                        // Fixed-size installer window: nothing scrolls, and no white flash before the page paints.
                        setBackgroundColor((if (isDark) InstallerPalette.bgDark else InstallerPalette.bgLight).toArgb())
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        overScrollMode = View.OVER_SCROLL_NEVER
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(view: WebView?, request: android.webkit.WebResourceRequest?): android.webkit.WebResourceResponse? {
                                val uri = request?.url ?: return null
                                return when (uri.scheme?.lowercase()) {
                                    "file" -> if (BpkContentPolicy.isInside(uri, stage.stageDir)) BpkContentPolicy.serve(uri, false)
                                        else BpkContentPolicy.forbidden()
                                    "data", "blob" -> null
                                    else -> BpkContentPolicy.forbidden()
                                }
                            }

                            override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                                val requested = request?.url ?: return true
                                val stageRoot = runCatching { stage.stageDir.canonicalFile }.getOrNull() ?: return true
                                val path = runCatching { File(requested.path ?: "").canonicalFile }.getOrNull()
                                return requested.scheme != "file" || path == null ||
                                    !(path.path == stageRoot.path || path.path.startsWith(stageRoot.path + File.separator))
                            }
                        }
                        val main = Handler(Looper.getMainLooper())
                        c.emit = { json ->
                            main.post {
                                evaluateJavascript(
                                    "window.dispatchEvent(new CustomEvent('bluebird-installer',{detail:JSON.parse(${JSONObject.quote(json)})}));",
                                    null
                                )
                            }
                        }
                        // The page may only start an install right after the person has tapped, clicked or pressed a key.
                        var lastInput = 0L
                        setOnTouchListener { _, event ->
                            if (event.actionMasked == android.view.MotionEvent.ACTION_UP) lastInput = SystemClock.elapsedRealtime()
                            false
                        }
                        setOnKeyListener { _, _, event ->
                            if (event.action == android.view.KeyEvent.ACTION_UP) lastInput = SystemClock.elapsedRealtime()
                            false
                        }
                        addJavascriptInterface(
                            BpkInstallerJavascriptBridge(
                                userActed = { lastInput > 0L && SystemClock.elapsedRealtime() - lastInput < 3_000L },
                                controller = c,
                                isDark = isDark,
                                onFinish = { main.post { onFinish() } },
                                onCancel = { main.post { onDismiss() } }
                            ),
                            "BluebirdInstaller"
                        )
                        webView = this
                        loadUrl(android.net.Uri.fromFile(File(stage.stageDir, "installer/index.html")).toString())
                    }
                }
            )
        }
        if (legacyDone) {
            Box(Modifier.fillMaxSize().background(if (isDark) InstallerPalette.bgDark else InstallerPalette.bgLight)) {
                DonePage(c, isDark, icon, showPlacement = true, onFinish = onFinish)
            }
        }
        if (legacyFailed) {
            Box(Modifier.fillMaxSize().background(if (isDark) InstallerPalette.bgDark else InstallerPalette.bgLight)) {
                FailedPage(c, isDark, onClose = onDismiss, onRetry = { c.install(false) })
            }
        }
    }
}

/**
 * JavaScript API for installer/installer.js (window.BluebirdInstaller).
 *
 * v1 (still supported): getManifest, getInstallPath, setInstallPath, install, cancel.
 * v2 adds: getApiVersion, getPackageInfo, getTheme, getDefaultInstallPath, getStorageFolders,
 * get/setInstallOptions, getProgress, installSelfManaged, finish, retry — plus a `bluebird-installer`
 * window event carrying {type:"state", phase, progress, stage, label, error}.
 */
private class BpkInstallerJavascriptBridge(
    private val userActed: () -> Boolean,
    private val controller: BpkInstallerController,
    private val isDark: Boolean,
    private val onFinish: () -> Unit,
    private val onCancel: () -> Unit
) {
    private val c = controller
    private val main = Handler(Looper.getMainLooper())
    @JavascriptInterface fun getApiVersion(): Int = 2

    @JavascriptInterface fun getManifest(): String {
        val m = c.manifest ?: return "{}"
        return JSONObject().apply {
            put("id", m.id); put("name", m.name); put("version", m.version); put("publisher", m.publisher)
            put("entry", m.entry); put("icon", m.icon); put("description", m.description)
            put("homepage", m.homepage); put("runtime", m.runtime)
            put("permissions", JSONArray(m.permissions))
        }.toString()
    }

    @JavascriptInterface fun getPackageInfo(): String {
        return JSONObject()
            .put("fileName", c.packageFile.name)
            .put("sizeBytes", c.packageFile.length())
            .put("installedBytes", c.installedBytes)
            .put("sha256", c.sha256())
            .put("hasCustomInstaller", true)
            .toString()
    }

    @JavascriptInterface fun getTheme(): String = if (isDark) "dark" else "light"

    @JavascriptInterface fun getInstallPath(): String = c.installPath

    @JavascriptInterface fun getDefaultInstallPath(): String = c.manifest?.let { c.defaultPath(it) } ?: ""

    /** Returns {"ok":true} or {"ok":false,"error":"…"}; v1 callers ignored the return value, so this is compatible. */
    @JavascriptInterface fun setInstallPath(path: String): String {
        val problem = c.validatePath(path)
        if (problem == null) c.installPath = path.trim()
        return JSONObject().put("ok", problem == null).put("error", problem.orEmpty()).toString()
    }

    @JavascriptInterface fun getStorageFolders(): String = JSONArray().apply {
        c.folders().forEach { put(JSONObject().put("name", it.name).put("path", it.path).put("target", it.target)) }
    }.toString()

    @JavascriptInterface fun getInstallOptions(): String = JSONObject()
        .put("addToStart", c.options.addToStart)
        .put("pinToTaskbar", c.options.pinToTaskbar)
        .put("createDesktopShortcut", c.options.createDesktopShortcut)
        .toString()

    @JavascriptInterface fun setInstallOptions(json: String) {
        runCatching {
            val o = JSONObject(json)
            c.options = BpkInstallActions(
                addToStart = o.optBoolean("addToStart", c.options.addToStart),
                pinToTaskbar = o.optBoolean("pinToTaskbar", c.options.pinToTaskbar),
                createDesktopShortcut = o.optBoolean("createDesktopShortcut", c.options.createDesktopShortcut)
            )
        }
    }

    @JavascriptInterface fun getProgress(): String = c.stateJson()

    /** v1 behaviour: install, then Bluebird shows its own "installed" page. */
    @JavascriptInterface fun install() { main.post { if (userActed()) c.askToInstall(false) } }

    /** v2: install, then wait for the page to call finish() — the page owns the whole experience. */
    @JavascriptInterface fun installSelfManaged() { main.post { if (userActed()) c.askToInstall(true) } }

    @JavascriptInterface fun retry() { main.post { if (userActed()) c.askToInstall(c.selfManaged) } }

    /** Apply the chosen shortcuts and close the installer. Only valid after a successful install. */
    @JavascriptInterface fun finish() { if (c.phase == InstallPhase.DONE) onFinish() }

    @JavascriptInterface fun cancel() { if (c.phase != InstallPhase.INSTALLING) onCancel() }
}

/* ------------------------------------------------------------------------------------------ *
 *  Fixed installer window size
 * ------------------------------------------------------------------------------------------ */

/**
 * The ONE client size (the area below the title bar) of the installer window for [packageFile]. The window
 * manager opens the window at this size plus its title bar, with resizing and maximise switched off (Windows
 * installers are never resizable) and clamps it to the screen; on a smaller screen the installer scales down.
 *
 *  - Packages with a custom installer/ carry their measured size in metadata/installer.json {"width":…, "height":…}.
 *  - Packages without it (the built-in Windows 11 screens, and the old dev.* packages) get a height computed from
 *    what the pages show: title lines, up to 4 capabilities (+ "n more"), up to 3 description lines.
 *
 * It only reads two small entries of the .bpk; nothing is extracted.
 */
fun bpkInstallerWindowSize(packageFile: File): DpSize {
    val fallback = DpSize(524.dp, 343.dp)
    return runCatching {
        ZipFile(packageFile).use { zip ->
            fun text(name: String): String? = zip.getEntry(name)?.takeIf { it.size in 1L..65536L }
                ?.let { e -> zip.getInputStream(e).bufferedReader().use { it.readText() } }

            val meta = text("metadata/installer.json")?.let { runCatching { JSONObject(it) }.getOrNull() }
            val w = meta?.optInt("width", 0) ?: 0
            val h = meta?.optInt("height", 0) ?: 0
            if (w >= 320 && h >= 220) return@use DpSize(w.dp, h.dp)
            // Custom installer without a declared size: be generous rather than clip it.
            if (zip.getEntry("installer/index.html") != null) return@use DpSize(524.dp, 428.dp)

            val m = text("manifest.json")?.let { JSONObject(it) } ?: return@use fallback
            val name = m.optString("name")
            val desc = m.optString("description")
            val caps = m.optJSONArray("permissions")?.length() ?: 0
            val capLines = if (caps == 0) 1 else minOf(caps, 4) + (if (caps > 4) 1 else 0)
            val titleLines = if (name.length > 24) 2 else 1
            val descLines = if (desc.isBlank()) 0 else minOf(3, ceil(desc.length / 70.0).toInt())
            // Install prompt page: padding + title + kind/publisher/version + capabilities + description + buttons + info band
            val prompt = 16 + 28 * titleLines + 6 + 45 + 15 + 15 + 15 * capLines +
                (if (descLines > 0) 10 + 15 * descLines else 0) + 12 + 55 + 56
            val height = maxOf(343, prompt).let { ((it + 3) / 4) * 4 }
            DpSize(524.dp, height.dp)
        }
    }.getOrDefault(fallback)
}
