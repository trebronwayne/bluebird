package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.ui.components.rememberBlurBehindSupported
import io.github.norbertweb.bluebird.ui.components.BluebirdDropdownMenu
import io.github.norbertweb.bluebird.ui.components.menuHaze
import io.github.norbertweb.bluebird.ui.components.LocalTransparencyEnabled
import io.github.norbertweb.bluebird.ui.components.micaLayerOr
import io.github.norbertweb.bluebird.ui.components.micaOr
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.i18n.pluralText
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import io.github.norbertweb.bluebird.i18n.Text
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider

import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.ui.components.BluebirdExecutable
import io.github.norbertweb.bluebird.ui.components.BpkPackageIcon
import io.github.norbertweb.bluebird.ui.components.BluebirdStorage
import io.github.norbertweb.bluebird.ui.components.hazeMaterial
import io.github.norbertweb.bluebird.ui.components.windowsAcrylic
import io.github.norbertweb.bluebird.ui.components.windowsMica
import dev.chrisbanes.haze.HazeState
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.fileIconRes
import io.github.norbertweb.bluebird.LauncherScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.Apps
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ArrowDownload
import fluent.ui.system.icons.regular.ArrowLeft
import fluent.ui.system.icons.regular.ArrowUp
import fluent.ui.system.icons.regular.Camera
import fluent.ui.system.icons.regular.ChevronDown
import fluent.ui.system.icons.regular.ChevronRight
import fluent.ui.system.icons.regular.ChevronUp
import fluent.ui.system.icons.regular.ClipboardPaste
import fluent.ui.system.icons.regular.Code
import fluent.ui.system.icons.regular.Copy
import fluent.ui.system.icons.regular.Cut
import fluent.ui.system.icons.regular.Delete
import fluent.ui.system.icons.regular.Desktop
import fluent.ui.system.icons.regular.DiamondDismiss
import fluent.ui.system.icons.regular.Document
import fluent.ui.system.icons.regular.DocumentOnePage
import fluent.ui.system.icons.regular.DocumentPdf
import fluent.ui.system.icons.regular.Eye
import fluent.ui.system.icons.regular.EyeOff
import fluent.ui.system.icons.regular.Folder
import fluent.ui.system.icons.regular.FolderAdd
//import fluent.ui.system.icons.regular.FolderOff
import fluent.ui.system.icons.regular.FolderOpen
import fluent.ui.system.icons.regular.FolderZip
import fluent.ui.system.icons.regular.Globe
import fluent.ui.system.icons.regular.Grid
import fluent.ui.system.icons.regular.HardDrive
import fluent.ui.system.icons.regular.Image
import fluent.ui.system.icons.regular.Info
import fluent.ui.system.icons.regular.Link

import fluent.ui.system.icons.regular.MusicNote2

import fluent.ui.system.icons.regular.Phone
import fluent.ui.system.icons.regular.Rename
import fluent.ui.system.icons.regular.Search

import fluent.ui.system.icons.regular.SelectAllOn
import fluent.ui.system.icons.regular.SlideLayout
import fluent.ui.system.icons.regular.Table
import fluent.ui.system.icons.regular.VideoClip
import fluent.ui.system.icons.filled.Play
import fluent.ui.system.icons.regular.FolderProhibited
import fluent.ui.system.icons.regular.List
import fluent.ui.system.icons.regular.Open
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import io.github.norbertweb.bluebird.wordprocessor.formatDate
import io.github.norbertweb.bluebird.wordprocessor.formatFileSize

// ────────────────────────────────────────────────────────
// Windows 11 Fluent palette — tuned to match real Explorer's Mica layering:
// a slightly translucent-feeling background, a marginally lighter/darker
// "card" surface for panes and the command surfaces, and a crisp accent
// with distinct hover/pressed/selected states (Fluent uses 4 states, not 2).
// ────────────────────────────────────────────────────────
private val ExplorerLightBackground = Color(0xFFFAFAFA)   // Mica base
private val ExplorerLightNav = Color(0xFFF3F3F3)          // Nav pane (slightly recessed)
private val ExplorerLightSurface = Color(0xFFF9F9F9)      // Ribbon / header strip
private val ExplorerLightField = Color(0xFFFFFFFF)        // Text fields, search box
private val ExplorerLightBorder = Color(0xFFE9EDF2)
private val ExplorerLightText = Color(0xFF1A1A1A)
private val ExplorerLightSecondaryText = Color(0xFF5F5F5F)
private val ExplorerAccentBlue = Color(0xFF0067C0)        // Win11 system accent (default blue)
private val ExplorerAccentBlueLight = Color(0xFF2899F5)
private val ExplorerSelectionBlue = Color(0xFFEAF3FB)
private val ExplorerHoverLight = Color(0xFF000000)        // used with low alpha for hover
private val ExplorerPressedLight = Color(0xFF000000)      // used with slightly higher alpha

private val ExplorerDarkBackground = Color(0xFF202020)    // Win11 dark Mica base
private val ExplorerDarkNav = Color(0xFF272727)
private val ExplorerDarkSurface = Color(0xFF2C2C2C)
private val ExplorerDarkField = Color(0xFF1E1E1E)
private val ExplorerDarkBorder = Color(0xFF35383C)
private val ExplorerDarkText = Color(0xFFFFFFFF)
private val ExplorerDarkSecondaryText = Color(0xFFC5C5C5)
private val ExplorerDarkAccent = Color(0xFF60CDFF)        // Win11 dark-mode accent
private val ExplorerDarkAccentLight = Color(0xFF98D9FF)
private val ExplorerDarkSelection = Color(0xFF303B45)
private val ExplorerHoverDark = Color(0xFFFFFFFF)
private val ExplorerPressedDark = Color(0xFFFFFFFF)

// Fluent's four interaction-state alphas, shared across light/dark since only the
// base hover/pressed color (black vs white) differs.
private const val FluentHoverAlpha = 0.06f
private const val FluentPressedAlpha = 0.09f
private const val FluentSelectedHoverAlpha = 0.10f

// ────────────────────────────────────────────────────────
// Data & Helpers
// ────────────────────────────────────────────────────────

data class RealFileItem(
    val file: File,
    val name: String = file.name,
    val isDirectory: Boolean = file.isDirectory,
    val size: Long = if (file.isFile) file.length() else 0L,
    val lastModified: Long = file.lastModified(),
    val extension: String = file.extension.lowercase(),
    val iconBitmap: Bitmap? = null
)


private data class ExplorerNavDestination(
    val label: String,
    val directory: File,
    val icon: Int
)



fun getFileIcon(item: RealFileItem): ImageVector = when {
    item.isDirectory -> FluentIcons.Regular.Folder
    item.extension in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp") -> FluentIcons.Regular.Image
    item.extension in listOf("mp4", "mkv", "avi", "mov", "webm", "3gp") -> FluentIcons.Regular.VideoClip
    item.extension in listOf("mp3", "wav", "ogg", "flac", "aac", "m4a") -> FluentIcons.Regular.MusicNote2
    item.extension in listOf("pdf") -> FluentIcons.Regular.DocumentPdf
    item.extension in listOf("txt", "log", "md", "xml", "json", "csv") -> FluentIcons.Regular.Document
    item.extension in listOf("zip", "rar", "7z", "tar", "gz") -> FluentIcons.Regular.FolderZip
    item.extension in listOf("apk") -> FluentIcons.Regular.Phone
    item.extension in listOf("doc", "docx") -> FluentIcons.Regular.DocumentOnePage
    item.extension in listOf("xls", "xlsx") -> FluentIcons.Regular.Table
    item.extension in listOf("ppt", "pptx") -> FluentIcons.Regular.SlideLayout
    item.extension in listOf("html", "htm") -> FluentIcons.Regular.Code
    item.extension == "webapp" -> FluentIcons.Regular.Globe
    item.extension == "bpk" -> FluentIcons.Regular.FolderZip
    item.extension == "exe" -> FluentIcons.Regular.Apps
    item.extension == "io.github.norbertweb.io.github.norbertweb.bluebird" -> FluentIcons.Regular.Apps
    else -> FluentIcons.Regular.Document
}

fun getFileIconColor(item: RealFileItem): Color = when {
    item.isDirectory -> ExplorerAccentBlue
    item.extension in listOf("jpg", "jpeg", "png", "gif", "webp", "bmp") -> Color(0xFF168FE5)
    item.extension in listOf("mp4", "mkv", "avi", "mov", "webm", "3gp") -> Color(0xFF6F58D9)
    item.extension in listOf("mp3", "wav", "ogg", "flac", "aac", "m4a") -> Color(0xFFE26596)
    item.extension == "pdf" -> Color(0xFFD83B01)
    item.extension == "apk" -> Color(0xFF107C10)
    item.extension in listOf("doc", "docx") -> Color(0xFF2B88D8)
    item.extension in listOf("xls", "xlsx") -> Color(0xFF107C10)
    item.extension in listOf("webapp", "bpk", "exe", "io.github.norbertweb.io.github.norbertweb.bluebird") -> ExplorerAccentBlue
    else -> Color(0xFF667A90)
}

fun getMimeType(file: File): String {
    val ext = file.extension.lowercase()
    return when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "flac" -> "audio/flac"
        "aac" -> "audio/aac"
        "pdf" -> "application/pdf"
        "txt", "log", "md" -> "text/plain"
        "html", "htm" -> "text/html"
        "xml" -> "text/xml"
        "json" -> "application/json"
        "csv" -> "text/csv"
        "zip" -> "application/zip"
        "rar" -> "application/x-rar-compressed"
        "7z" -> "application/x-7z-compressed"
        "apk" -> "application/vnd.android.package-archive"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        else -> "*/*"
    }
}

// ────────────────────────────────────────────────────────
// Permission Helper
// ────────────────────────────────────────────────────────

private fun hasStorageAccess(context: android.content.Context): Boolean {
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
            Environment.isExternalStorageManager()
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            Environment.isExternalStorageManager() ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        else ->
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

// ────────────────────────────────────────────────────────
// State Holder  ← KEY FIX: moves all mutableStateOf out of
// the root composable so the compiler emits far fewer
// registers in FileExplorerScreen itself.
// ────────────────────────────────────────────────────────

private enum class ExplorerPage { FOLDER, HOME, THIS_PC, GALLERY }

/** One place the user can be: a folder, or one of the virtual pages (Home / This PC / Gallery). */
private data class ExplorerLoc(val dir: File, val page: ExplorerPage = ExplorerPage.FOLDER)

private data class ExplorerTabSnap(
    val loc: ExplorerLoc,
    val back: List<ExplorerLoc>,
    val forward: List<ExplorerLoc>
)

private class FileExplorerState(initialDir: File, startAtThisPc: Boolean, startMode: ExplorerViewMode) {
    private val externalRoot = Environment.getExternalStorageDirectory()

    /** Set by the composable every frame – used for "Up" at a drive root and path labels. */
    var volumes: List<ExplorerVolume> = emptyList()

    var currentDir by mutableStateOf(initialDir)
    var isHomeDashboard by mutableStateOf(!startAtThisPc && initialDir.absolutePath == externalRoot.absolutePath)
    var isDeviceDashboard by mutableStateOf(startAtThisPc)
    var isGallery by mutableStateOf(false)

    /** Back / Forward history. Holds pages as well as folders, so Back from a folder returns to Home. */
    var backStack by mutableStateOf(listOf<ExplorerLoc>())
    var forwardStack by mutableStateOf(listOf<ExplorerLoc>())

    var allFiles by mutableStateOf(listOf<RealFileItem>())

    /**
     * Derived listing: search/sort never touches the filesystem.
     *
     * Memoized because Compose can ask for `files` many times while a lazy list/grid
     * is measuring.
     */
    private var cachedAllFiles: List<RealFileItem>? = null
    private var cachedQuery = ""
    private var cachedSortBy = ""
    private var cachedSortAscending = true
    private var cachedFiles: List<RealFileItem> = emptyList()

    val files: List<RealFileItem>
        get() {
            val source = allFiles
            val query = searchQuery.trim()
            if (source === cachedAllFiles && query == cachedQuery &&
                sortBy == cachedSortBy && sortAscending == cachedSortAscending) {
                return cachedFiles
            }

            val filtered = if (query.isEmpty()) source else source.filter {
                it.name.contains(query, ignoreCase = true)
            }
            val sorted = when (sortBy) {
                "name" -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                "size" -> filtered.sortedBy { it.size }
                "date" -> filtered.sortedBy { it.lastModified }
                "type" -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.extension })
                else -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            }
            val dirs = sorted.filter { it.isDirectory }
            // FIX (App Data): this used to be `it.file.isFile`, which silently dropped every entry
            // that is neither a regular file nor a directory – broken symlinks, sockets, FIFOs and
            // anything the app-data sandbox reports oddly. They are listed now.
            val filesOnly = sorted.filter { !it.isDirectory }
            cachedFiles = if (sortAscending) dirs + filesOnly else dirs.reversed() + filesOnly.reversed()

            cachedAllFiles = source
            cachedQuery = query
            cachedSortBy = sortBy
            cachedSortAscending = sortAscending
            return cachedFiles
        }
    var isLoading by mutableStateOf(true)
    /** "denied" / "missing" when the folder could not be listed, so the UI can say why it is empty. */
    var loadError by mutableStateOf<String?>(null)

    // UI toggles
    /** Windows 11 view layout. Remembered per folder (see [setView] / [loadViewFor]). */
    var viewMode by mutableStateOf(startMode)
    val isGridView: Boolean get() = viewMode.isGrid
    /** Per-folder memory + defaults; set by the composable like [volumes]. */
    var prefsRef: ExplorerPrefs? = null
    var folderViews: ExplorerFolderViews? = null

    /** "Selection mode": check boxes on every item and a tap toggles the item instead of opening it. */
    var selectionMode by mutableStateOf(false)
    /** Paths being renamed together (several items selected + Rename): they become "Name (1)", "Name (2)" … */
    var batchRenamePaths by mutableStateOf<List<String>?>(null)
    /** The .zip the "Extract All…" dialog is open for. */
    var extractZip by mutableStateOf<File?>(null)
    /** Properties of a multi-selection. */
    var multiProperties by mutableStateOf<List<RealFileItem>?>(null)

    fun loadViewFor(dir: File) {
        val saved = folderViews?.get(dir.absolutePath)
        viewMode = saved ?: prefsRef?.defaultViewMode ?: viewMode
    }

    fun setView(mode: ExplorerViewMode) {
        viewMode = mode
        if (page == ExplorerPage.FOLDER) folderViews?.set(currentDir.absolutePath, mode)
    }

    fun endRename() {
        renamingPath = null
        renamingDraft = null
        batchRenamePaths = null
    }
    var searchQuery by mutableStateOf("")
    var selectedFiles by mutableStateOf(setOf<String>())
    var sortBy by mutableStateOf("name")
    var sortAscending by mutableStateOf(true)
    var navHidden by mutableStateOf(false)
    var detailsOpen by mutableStateOf(false)

    // Dialogs
    var contextMenuFile by mutableStateOf<RealFileItem?>(null)
    var contextMenuOffset by mutableStateOf(Offset.Zero)
    var showBackgroundContextMenu by mutableStateOf(false)
    var showDeleteDialog by mutableStateOf(false)
    var deleteTargetsOverride by mutableStateOf<List<File>?>(null)
    var propertiesTarget by mutableStateOf<RealFileItem?>(null)
    var showFolderOptions by mutableStateOf(false)
    var tabMenuIndex by mutableStateOf<Int?>(null)
    var tabMenuOffset by mutableStateOf(Offset.Zero)

    // Inline rename — F2/"Rename" turns the item's own label into an editable field in place.
    var renamingPath by mutableStateOf<String?>(null)
    var renamingDraft by mutableStateOf<String?>(null)
    // Clipboard lives in the ViewModel (shared with Desktop) — see vmUiState.clipboardFiles

    // ── Location ─────────────────────────────────────────────────────────────
    val page: ExplorerPage
        get() = when {
            isHomeDashboard -> ExplorerPage.HOME
            isDeviceDashboard -> ExplorerPage.THIS_PC
            isGallery -> ExplorerPage.GALLERY
            else -> ExplorerPage.FOLDER
        }

    fun loc() = ExplorerLoc(currentDir, page)

    private fun show(l: ExplorerLoc) {
        currentDir = l.dir
        isHomeDashboard = l.page == ExplorerPage.HOME
        isDeviceDashboard = l.page == ExplorerPage.THIS_PC
        isGallery = l.page == ExplorerPage.GALLERY
        searchQuery = ""
        selectedFiles = emptySet()
        renamingPath = null
        renamingDraft = null
        batchRenamePaths = null
        if (l.page == ExplorerPage.FOLDER) loadViewFor(l.dir)
    }

    fun navigate(l: ExplorerLoc) {
        val here = loc()
        if (l == here) return
        backStack = (backStack + here).takeLast(100)
        forwardStack = emptyList()
        show(l)
    }

    fun navigateTo(dir: File) = navigate(ExplorerLoc(dir, ExplorerPage.FOLDER))
    fun navigateHome() = navigate(ExplorerLoc(externalRoot, ExplorerPage.HOME))
    fun navigateDevice() = navigate(ExplorerLoc(externalRoot, ExplorerPage.THIS_PC))
    fun navigateGallery() = navigate(ExplorerLoc(externalRoot, ExplorerPage.GALLERY))

    val canGoBack: Boolean get() = backStack.isNotEmpty()
    val canGoForward: Boolean get() = forwardStack.isNotEmpty()
    val canGoUp: Boolean get() = page == ExplorerPage.FOLDER

    fun goBack() {
        val prev = backStack.lastOrNull() ?: return
        forwardStack = forwardStack + loc()
        backStack = backStack.dropLast(1)
        show(prev)
    }

    fun goForward() {
        val next = forwardStack.lastOrNull() ?: return
        backStack = backStack + loc()
        forwardStack = forwardStack.dropLast(1)
        show(next)
    }

    fun goUp() {
        if (page != ExplorerPage.FOLDER) return
        // Inside a .zip: up one folder of the archive; from its root, to the folder that holds the .zip.
        ExplorerArchive.parse(currentDir)?.let { loc ->
            if (loc.inner.isEmpty()) loc.zip.parentFile?.let { navigateTo(it) }
            else navigateTo(ExplorerArchive.virtual(loc.zip, loc.inner.substringBeforeLast('/', "")))
            return
        }
        val volume = ExplorerVolumes.volumeOf(volumes, currentDir)
        // At the top of a drive "Up" leads to This PC, exactly like Explorer.
        if (volume == null || ExplorerPaths.same(volume.root, currentDir)) {
            navigateDevice()
            return
        }
        currentDir.parentFile?.let { navigateTo(it) }
    }

    // ── Tabs ─────────────────────────────────────────────────────────────────
    private fun snap() = ExplorerTabSnap(loc(), backStack, forwardStack)
    private fun restore(s: ExplorerTabSnap) {
        show(s.loc)
        backStack = s.back
        forwardStack = s.forward
    }

    var tabs by mutableStateOf(listOf(ExplorerTabSnap(loc(), emptyList(), emptyList())))
    var activeTab by mutableStateOf(0)

    private fun saveTab() {
        tabs = tabs.toMutableList().also { it[activeTab] = snap() }
    }

    fun selectTab(i: Int) {
        if (i !in tabs.indices || i == activeTab) return
        saveTab()
        activeTab = i
        restore(tabs[i])
    }

    fun newTab(l: ExplorerLoc = ExplorerLoc(externalRoot, ExplorerPage.HOME)) {
        saveTab()
        tabs = tabs + ExplorerTabSnap(l, emptyList(), emptyList())
        activeTab = tabs.lastIndex
        restore(tabs[activeTab])
    }

    fun closeTab(i: Int) {
        if (tabs.size <= 1 || i !in tabs.indices) return
        saveTab()
        val wasActive = i == activeTab
        val list = tabs.toMutableList().also { it.removeAt(i) }
        activeTab = when {
            i < activeTab -> activeTab - 1
            wasActive -> minOf(i, list.lastIndex)
            else -> activeTab
        }
        tabs = list
        if (wasActive) restore(tabs[activeTab])
    }

    fun closeOtherTabs(i: Int) {
        if (i !in tabs.indices) return
        saveTab()
        val keep = tabs[i]
        tabs = listOf(keep)
        activeTab = 0
        restore(keep)
    }

    fun closeTabsToRight(i: Int) {
        if (i !in tabs.indices) return
        saveTab()
        tabs = tabs.take(i + 1)
        if (activeTab > i) {
            activeTab = i
            restore(tabs[i])
        }
    }
}

@Composable
private fun rememberFileExplorerState(
    initialDir: File = Environment.getExternalStorageDirectory(),
    startAtThisPc: Boolean = false,
    startMode: ExplorerViewMode = ExplorerViewMode.Default
): FileExplorerState {
    return remember(initialDir.absolutePath) { FileExplorerState(initialDir, startAtThisPc, startMode) }
}

/** Text shown on a tab / in the window title. */
private fun explorerLocTitle(l: ExplorerLoc, volumes: List<ExplorerVolume>, prefs: ExplorerPrefs): String = when (l.page) {
    ExplorerPage.HOME -> "Home"
    ExplorerPage.THIS_PC -> "This PC"
    ExplorerPage.GALLERY -> "Gallery"
    ExplorerPage.FOLDER -> {
        val v = ExplorerVolumes.volumeOf(volumes, l.dir)
        val archive = ExplorerArchive.parse(l.dir)
        when {
            archive != null -> if (archive.inner.isEmpty()) archive.zip.name else archive.inner.substringAfterLast('/')
            prefs.fullPathInTitle -> ExplorerVolumes.windowsPath(volumes, l.dir)
            v != null && ExplorerPaths.same(v.root, l.dir) -> v.label(prefs.showDriveLetters)
            else -> l.dir.name.ifEmpty { l.dir.absolutePath }
        }
    }
}

private fun explorerLocIcon(l: ExplorerLoc, volumes: List<ExplorerVolume>): Int = when (l.page) {
    ExplorerPage.HOME -> R.drawable.ic_explorer_home
    ExplorerPage.THIS_PC -> R.drawable.ic_explorer_device
    ExplorerPage.GALLERY -> R.drawable.ic_explorer_gallery
    ExplorerPage.FOLDER -> {
        val v = ExplorerVolumes.volumeOf(volumes, l.dir)
        if (ExplorerArchive.isVirtual(l.dir)) fileIconRes(true, "")
        else if (v != null && ExplorerPaths.same(v.root, l.dir)) v.iconRes else fileIconRes(true, "")
    }
}

private fun buildCrumbs(state: FileExplorerState, volumes: List<ExplorerVolume>, showLetters: Boolean): List<Win11Crumb> {
    return when (state.page) {
        ExplorerPage.HOME -> listOf(Win11Crumb("Home") { state.navigateHome() })
        ExplorerPage.THIS_PC -> listOf(Win11Crumb("This PC") { state.navigateDevice() })
        ExplorerPage.GALLERY -> listOf(Win11Crumb("Gallery") { state.navigateGallery() })
        ExplorerPage.FOLDER -> {
            val list = mutableListOf(Win11Crumb("This PC") { state.navigateDevice() })
            val archive = ExplorerArchive.parse(state.currentDir)
            // Inside a .zip the real part of the path ends at the folder that holds the archive.
            val dir = archive?.zip?.parentFile ?: state.currentDir
            val v = ExplorerVolumes.volumeOf(volumes, dir)
            if (v == null) {
                list += Win11Crumb(dir.name.ifEmpty { dir.absolutePath }) { state.navigateTo(dir) }
            } else {
                list += Win11Crumb(v.label(showLetters)) { state.navigateTo(v.root) }
                val rel = ExplorerPaths.canonical(dir).removePrefix(ExplorerPaths.canonical(v.root)).trimStart(File.separatorChar)
                var cur = v.root
                rel.split(File.separatorChar).filter { it.isNotEmpty() }.forEach { part ->
                    cur = File(cur, part)
                    val target = cur
                    list += Win11Crumb(part) { state.navigateTo(target) }
                }
            }
            if (archive != null) {
                list += Win11Crumb(archive.zip.name) { state.navigateTo(ExplorerArchive.virtual(archive.zip, "")) }
                var acc = ""
                archive.inner.split('/').filter { it.isNotEmpty() }.forEach { part ->
                    acc = if (acc.isEmpty()) part else "$acc/$part"
                    val target = ExplorerArchive.virtual(archive.zip, acc)
                    list += Win11Crumb(part) { state.navigateTo(target) }
                }
            }
            list
        }
    }
}

/**
 * Accepts what people type into Explorer's address bar: `D:\cache`, `C:\Download`, `/storage/emulated/0/DCIM`,
 * a path relative to the current folder, or the names "Home" / "This PC".
 */
private sealed class TypedPath {
    data class Dir(val dir: File) : TypedPath()
    data class FileIn(val file: File) : TypedPath()
    object ThisPc : TypedPath()
    object Home : TypedPath()
    object NotFound : TypedPath()
}

private fun resolveTypedPath(raw: String, current: File, volumes: List<ExplorerVolume>): TypedPath {
    val text = raw.trim().trim('"')
    if (text.isEmpty()) return TypedPath.NotFound
    when (text.lowercase()) {
        "this pc", "this device", "computer" -> return TypedPath.ThisPc
        "home", "quick access" -> return TypedPath.Home
    }
    val candidate: File = when {
        text.length >= 2 && text[1] == ':' && text[0].isLetter() -> {
            val v = volumes.firstOrNull { it.letter.equals(text[0], ignoreCase = true) } ?: return TypedPath.NotFound
            val rel = text.substring(2).replace('\\', '/').trim('/')
            if (rel.isEmpty()) v.root else File(v.root, rel)
        }
        text.startsWith("/") -> File(text)
        else -> File(current, text.replace('\\', '/'))
    }
    return when {
        candidate.isDirectory -> TypedPath.Dir(candidate)
        candidate.exists() -> TypedPath.FileIn(candidate)
        else -> TypedPath.NotFound
    }
}


// ────────────────────────────────────────────────────────
// Main Entry Point — now tiny, delegates everything
// ────────────────────────────────────────────────────────

@Composable
fun FileExplorerScreen(
    isDark: Boolean,
    viewModel: LauncherViewModel? = null,
    // Optional starting folder — e.g. when opened by double-clicking a folder on the
    // Desktop, this is that folder's path instead of always defaulting to the storage root.
    startPath: String? = null,
    /** Shared desktop wallpaper haze source. Pass the shell's HazeState for real backdrop blur. */
    hazeState: HazeState? = null,
    wallpaperAccent: Color = ExplorerAccentBlue
) {
    val context = LocalContext.current
    var hasStoragePermission by remember { mutableStateOf(hasStorageAccess(context)) }

    if (!hasStoragePermission) {
        PermissionGate(
            isDark = isDark,
            onPermissionGranted = { hasStoragePermission = true }
        )
        return
    }

    val startDir = remember(startPath, viewModel) {
        val resolved = startPath?.let { raw ->
            if (raw.startsWith("content://")) {
                viewModel?.resolveSafUriToFilePath(context, Uri.parse(raw))
            } else raw
        }
        val f = resolved?.let { File(it) }
        if (f != null && f.isDirectory) f else Environment.getExternalStorageDirectory()
    }
    FileExplorerContent(
        isDark = isDark,
        viewModel = viewModel,
        startDir = startDir,
        // "Open File Explorer to: This PC" (Folder Options → General) – only when no folder was requested.
        startAtThisPc = startPath == null && ExplorerPrefs.get(context).openToDevice,
        hazeState = hazeState,
        wallpaperAccent = wallpaperAccent
    )
}

// ────────────────────────────────────────────────────────
// Permission Gate — extracted composable
// ────────────────────────────────────────────────────────

@Composable
private fun PermissionGate(
    isDark: Boolean,
    onPermissionGranted: () -> Unit
) {
    val context = LocalContext.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val bgColor = if (isDark) Color(0xFF1C1C1C) else Color(0xFFFAFAFA)

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted || hasStorageAccess(context)) onPermissionGranted()
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.values.any { it } || hasStorageAccess(context)) onPermissionGranted()
    }

    fun requestPermission() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                mediaPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VIDEO,
                        Manifest.permission.READ_MEDIA_AUDIO
                    )
                )
            }
            else -> legacyPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    LaunchedEffect(Unit) { requestPermission() }

    Box(Modifier.fillMaxSize().background(bgColor), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
PngIcon(res = R.drawable.ic_folder_locked, modifier = Modifier.size(48.dp))
            Text(stringResource(R.string.storage_access_required), color = textColor, style = MaterialTheme.typography.titleMedium)
            Text(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                    stringResource(R.string.tap_below_to_grant_all_files_access_in)
                else
                    stringResource(R.string.tap_below_to_grant_storage_permission),
                color = textColor.copy(alpha = 0.6f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            Button(onClick = { requestPermission() }) {
                Text(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) stringResource(R.string.setup_open_settings)
                    else stringResource(R.string.grant_storage_access)
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                OutlinedButton(onClick = {
                    if (hasStorageAccess(context)) onPermissionGranted()
                }) {
                    Text(stringResource(R.string.ive_granted_access_retry))
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────
// Main Content — measures the window, then hands the width bucket to the body
// ────────────────────────────────────────────────────────

@Composable
private fun FileExplorerContent(
    isDark: Boolean,
    viewModel: LauncherViewModel?,
    startDir: File = Environment.getExternalStorageDirectory(),
    startAtThisPc: Boolean = false,
    hazeState: HazeState? = null,
    wallpaperAccent: Color = ExplorerAccentBlue
) {
    // The Explorer is a resizable window inside the desktop shell, so the layout follows the
    // WINDOW's width, not the screen's: Compact < 520dp, Medium < 880dp, Expanded beyond.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        ExplorerBody(
            isDark = isDark,
            viewModel = viewModel,
            startDir = startDir,
            startAtThisPc = startAtThisPc,
            width = win11WidthFor(maxWidth)
        )
    }
}

/** Everything the dialogs / menus / list need to call back into the screen. */
private class ExplorerActions(
    val reload: () -> Unit,
    val copy: (List<File>, Boolean) -> Unit,
    val paste: (File) -> Unit,
    val newFolder: () -> Unit,
    val newTextFile: () -> Unit,
    val beginRename: (RealFileItem) -> Unit,
    val share: (List<File>) -> Unit,
    val compress: (List<File>) -> Unit,
    val copyPath: (List<File>) -> Unit,
    val open: (RealFileItem) -> Unit,
    val delete: (List<File>) -> Unit,
    val toast: (String) -> Unit,
    val openMany: (List<RealFileItem>) -> Unit,
    val beginBatchRename: (List<RealFileItem>) -> Unit,
    val requestExtract: (File) -> Unit,
    val runExtract: (File, File, Boolean) -> Unit
)

@Composable
private fun ExplorerBody(
    isDark: Boolean,
    viewModel: LauncherViewModel?,
    startDir: File,
    startAtThisPc: Boolean,
    width: Win11Width
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = rememberExplorerPrefs()
    val p = Win11Palettes.of(isDark)
    val compact = width == Win11Width.Compact

    val appDataRoot = remember(context) { BluebirdStorage.appDataRoot(context) }
    val volumes = rememberExplorerVolumes(appDataRoot)
    val folderViews = remember(context) { ExplorerFolderViews.get(context) }
    val state = rememberFileExplorerState(
        startDir, startAtThisPc,
        folderViews.get(startDir.absolutePath) ?: prefs.defaultViewMode
    )
    state.volumes = volumes
    state.prefsRef = prefs
    state.folderViews = folderViews

    // Shared clipboard state (same one Desktop reads/writes) — collected here so the
    // Paste button reacts live to a cut/copy made on Desktop or in another window.
    val vmUiState = viewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val clipboardActive = vmUiState?.clipboardFiles?.isNotEmpty() == true

    // App Data is full of dot-files; it is always listed completely (see ExplorerVolume.alwaysShowHidden).
    val currentVolume = ExplorerVolumes.volumeOf(volumes, state.currentDir)
    val showHiddenNow = prefs.showHidden || currentVolume?.alwaysShowHidden == true
    val hiddenNow by rememberUpdatedState(showHiddenNow)

    // ── Auto-collapsing nav pane (same behaviour as before, new widths) ──────
    val navScrollState = rememberScrollState()
    var navInteractionTick by remember { mutableStateOf(0) }
    var isNavExpanded by remember { mutableStateOf(!compact) }
    val pokeNav: () -> Unit = { navInteractionTick++ }
    LaunchedEffect(navInteractionTick, navScrollState.isScrollInProgress) {
        if (navInteractionTick > 0) isNavExpanded = true
        if (!navScrollState.isScrollInProgress && isNavExpanded) {
            // Phone-sized windows fold the pane back into its icon rail after a few seconds;
            // bigger windows keep it open for a minute. Double-tap empty space to collapse now.
            delay(if (compact) 4_000L else 60_000L)
            isNavExpanded = false
        }
    }
    val navExpandProgress by animateFloatAsState(
        targetValue = if (isNavExpanded) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "explorerNavExpandProgress"
    )
    val navWidth = lerp(Win11Metrics.NavWidthRail, Win11Metrics.NavWidthExpanded, navExpandProgress)
    val navLabelAlpha = ((navExpandProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)

    val explorerFocusRequester = remember { FocusRequester() }
    var ctrlMouseSelection by remember { mutableStateOf(false) }
    var shiftMouseSelection by remember { mutableStateOf(false) }
    var selectionAnchor by remember { mutableStateOf<String?>(null) }
    var galleryRefresh by remember { mutableIntStateOf(0) }

    fun toast(msg: String) = io.github.norbertweb.bluebird.i18n.Toast.makeText(context, msg, io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT).show()

    val quickAccess = remember {
        listOf(
            "Downloads" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Documents" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
            "Pictures" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "Music" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            "Movies" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
            "DCIM" to Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
            "Internal Storage" to Environment.getExternalStorageDirectory()
        ).filter { (_, dir) -> dir.exists() }
    }
    val galleryRoots = remember {
        listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)
        ).filter { it.exists() }
    }

    // ── File Loading ──
    // `silent = true` (our own operations, the folder watcher, ON_RESUME) leaves `isLoading`
    // alone so the list never blanks to a spinner when a row is added or removed in place.
    var loadGeneration by remember { mutableIntStateOf(0) }
    val loadFiles: (File, Boolean) -> Unit = { dir, silent ->
        val generation = loadGeneration + 1
        loadGeneration = generation
        val includeHidden = hiddenNow
        scope.launch {
            if (!silent) state.isLoading = true
            // FIX (App Data): an unreadable folder used to come back as an *empty* list with no
            // explanation. The reason is now reported and shown by the list area.
            val archiveLoc = ExplorerArchive.parse(dir)
            val result: Pair<List<RealFileItem>, String?> = withContext(Dispatchers.IO) {
                try {
                    if (archiveLoc != null) {
                        // A .zip browsed like a folder: entries become virtual items "<zip>!/<path>".
                        try {
                            val zipTime = archiveLoc.zip.lastModified()
                            Pair(
                                ExplorerArchive.list(archiveLoc.zip, archiveLoc.inner)
                                    .filter { includeHidden || !it.name.startsWith(".") }
                                    .map { e ->
                                        RealFileItem(
                                            file = ExplorerArchive.virtual(archiveLoc.zip, e.path),
                                            name = e.name,
                                            isDirectory = e.isDirectory,
                                            size = e.size,
                                            lastModified = if (e.time > 0L) e.time else zipTime,
                                            extension = if (e.isDirectory) "" else e.name.substringAfterLast('.', "").lowercase()
                                        )
                                    },
                                null
                            )
                        } catch (e: Exception) {
                            Pair(emptyList(), "badzip")
                        }
                    } else if (!dir.exists()) {
                        Pair(emptyList(), "missing")
                    } else {
                        val raw = dir.listFiles()
                        if (raw == null) Pair(emptyList(), "denied")
                        else Pair(
                            raw.asSequence()
                                .filter { includeHidden || !it.name.startsWith(".") }
                                .map { RealFileItem(it) }
                                .toList(),
                            null
                        )
                    }
                } catch (e: SecurityException) {
                    Pair(emptyList(), "denied")
                }
            }
            if (generation == loadGeneration && dir == state.currentDir) {
                val loaded = result.first
                state.allFiles = loaded
                state.loadError = result.second
                val loadedPaths = loaded.asSequence().map { it.file.absolutePath }.toHashSet()
                state.selectedFiles = state.selectedFiles.filterTo(linkedSetOf()) { it in loadedPaths }
                if (state.renamingPath != null && state.renamingPath !in loadedPaths) {
                    state.renamingPath = null
                    state.renamingDraft = null
                }
                state.isLoading = false
            }
        }
    }

    fun reload() {
        if (state.page == ExplorerPage.FOLDER) loadFiles(state.currentDir, true) else galleryRefresh++
    }

    LaunchedEffect(state.currentDir, state.page, hiddenNow) {
        if (state.page == ExplorerPage.FOLDER) loadFiles(state.currentDir, false)
    }

    // Windows re-reads the folder whenever its window regains focus (ON_RESUME on Android).
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state.currentDir) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && state.page == ExplorerPage.FOLDER) {
                loadFiles(state.currentDir, true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // FIX (App Data): the folder is now watched live. Anything that changes it – a copy job, another
    // window, the app itself writing a cache file – refreshes the list without a manual refresh.
    DirectoryWatcher(state.currentDir, enabled = state.page == ExplorerPage.FOLDER) {
        loadFiles(state.currentDir, true)
    }

    // Refresh once a copy/move job that targets this folder finishes.
    LaunchedEffect(vmUiState?.copyJobs, state.currentDir) {
        val justFinished = vmUiState?.copyJobs?.any {
            it.destDir == state.currentDir.absolutePath &&
                it.status != io.github.norbertweb.bluebird.CopyJobStatus.RUNNING &&
                it.status != io.github.norbertweb.bluebird.CopyJobStatus.SCANNING
        } ?: false
        if (justFinished && state.page == ExplorerPage.FOLDER) loadFiles(state.currentDir, true)
    }

    // ── Actions ──────────────────────────────────────────────────────────────
    fun selectedItems(): List<RealFileItem> = state.files.filter { it.file.absolutePath in state.selectedFiles }
    fun primarySelection(): RealFileItem? = selectedItems().firstOrNull()

    fun openItem(item: RealFileItem) {
        val inArchive = ExplorerArchive.parse(item.file)
        when {
            item.isDirectory -> state.navigateTo(item.file)
            inArchive != null -> scope.launch {
                // A file inside a .zip is unpacked to the cache, then opened like any other file.
                val real = withContext(Dispatchers.IO) {
                    runCatching { ExplorerArchive.extractToCache(context, inArchive.zip, inArchive.inner) }.getOrNull()
                }
                if (real != null) openFileFromExplorer(RealFileItem(real), context, viewModel)
                else toast(ui(context, "Could not open this item"))
            }
            // Windows opens a .zip like a folder.
            ExplorerArchive.isZipFile(item.file) -> state.navigateTo(ExplorerArchive.virtual(item.file, ""))
            else -> openFileFromExplorer(item, context, viewModel)
        }
    }

    /** Enter / "Open" with several items selected: files open one by one, folders open in new tabs. */
    fun openMany(items: List<RealFileItem>) {
        if (items.size == 1) { openItem(items[0]); return }
        items.filter { it.isDirectory }.forEach { state.newTab(ExplorerLoc(it.file, ExplorerPage.FOLDER)) }
        items.filter { !it.isDirectory }.forEach { openItem(it) }
    }

    fun beginRename(item: RealFileItem) {
        state.batchRenamePaths = null
        state.selectedFiles = setOf(item.file.absolutePath)
        state.renamingPath = item.file.absolutePath
        state.renamingDraft = item.name
        state.contextMenuFile = null
        state.showBackgroundContextMenu = false
    }

    /**
     * Windows 11 "rename several": the first item's name goes into edit mode; the typed name is applied to every
     * selected item, numbered "Name (1).ext", "Name (2).ext" … each keeping its own extension.
     */
    fun beginBatchRename(items: List<RealFileItem>) {
        if (items.size < 2) { items.firstOrNull()?.let { beginRename(it) }; return }
        val ordered = state.files.filter { f -> items.any { it.file.absolutePath == f.file.absolutePath } }
        state.batchRenamePaths = ordered.map { it.file.absolutePath }
        state.selectedFiles = ordered.mapTo(linkedSetOf()) { it.file.absolutePath }
        state.renamingPath = ordered.first().file.absolutePath
        state.renamingDraft = ordered.first().name
        state.contextMenuFile = null
        state.showBackgroundContextMenu = false
    }

    fun commitBatchRename(typed: String): Boolean {
        val paths = state.batchRenamePaths ?: return true
        val items = state.files.filter { it.file.absolutePath in paths }
        if (items.isEmpty()) { state.endRename(); return true }
        var base = typed.trim()
        val firstExt = items.first().file.extension
        if (firstExt.isNotEmpty() && base.endsWith(".$firstExt", ignoreCase = true)) base = base.dropLast(firstExt.length + 1).trim()
        if (base.isEmpty() || base.any { it in "\\/:*?\"<>|" }) {
            toast(ui(context, "The file name you typed is not valid"))
            return false
        }
        if (ExplorerArchive.isVirtual(items.first().file)) {
            toast(ui(context, "Rename items one at a time inside a compressed folder"))
            state.endRename()
            return true
        }
        val dir = items.first().file.parentFile ?: return true
        val moving = items.map { it.file.absolutePath }.toSet()
        // Numbers are skipped when a name is already taken by something that is NOT being renamed.
        val plan = ArrayList<Pair<File, File>>()
        var n = 1
        val taken = HashSet<String>()
        for (it in items) {
            val ext = it.file.extension
            var target: File
            do {
                target = File(dir, "$base ($n)" + if (!it.isDirectory && ext.isNotEmpty()) ".$ext" else "")
                n++
            } while ((target.exists() && target.absolutePath !in moving) || !taken.add(target.absolutePath.lowercase()))
            plan += it.file to target
        }
        state.endRename()
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                // Two steps so "a → x (2)" cannot collide with a not-yet-renamed "x (2)" of the same selection.
                val temps = plan.mapIndexed { i, (from, _) -> from to File(dir, ".bluebird-rename-${System.nanoTime()}-$i") }
                var good = true
                temps.forEach { (from, tmp) -> if (!from.renameTo(tmp)) good = false }
                if (!good) { temps.forEach { (from, tmp) -> if (tmp.exists()) tmp.renameTo(from) }; return@withContext false }
                temps.forEachIndexed { i, (_, tmp) -> if (!tmp.renameTo(plan[i].second)) good = false }
                good
            }
            if (!ok) toast(ui(context, "Some items could not be renamed"))
            plan.forEach { (from, to) ->
                io.github.norbertweb.bluebird.ui.components.ItemCustomization.migrate(context, from, to)
                io.github.norbertweb.bluebird.ui.components.StartPinnedItems.migrate(context, from, to)
            }
            state.selectedFiles = plan.mapTo(linkedSetOf()) { it.second.absolutePath }
            reload()
        }
        return true
    }

    /** Rename of an entry INSIDE a .zip (rewrites the archive). */
    fun renameInArchive(item: RealFileItem, newName: String): Boolean {
        val loc = ExplorerArchive.parse(item.file) ?: return false
        val clean = newName.trim()
        if (clean.isEmpty() || clean.any { it in "\\/:*?\"<>|" }) {
            toast(ui(context, "The file name you typed is not valid"))
            return false
        }
        if (clean == item.name) { state.endRename(); return true }
        if (state.files.any { it.name.equals(clean, true) && it.file.absolutePath != item.file.absolutePath }) {
            toast(ui(context, "A file with that name already exists"))
            return false
        }
        state.endRename()
        val newVirtual = ExplorerArchive.virtual(loc.zip, loc.inner.substringBeforeLast('/', "").let { if (it.isEmpty() || !loc.inner.contains('/')) clean else "$it/$clean" })
        scope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { ExplorerArchive.rename(loc.zip, loc.inner, clean) }.isSuccess }
            if (!ok) toast(ui(context, "Could not rename inside the compressed folder"))
            else state.selectedFiles = setOf(newVirtual.absolutePath)
            reload()
        }
        return true
    }

    fun openFolderWindow(dest: File) {
        if (viewModel != null) viewModel.openWindow(LauncherScreen.FILE_EXPLORER, mapOf("path" to dest.absolutePath))
        else state.navigateTo(dest)
    }

    /** Extract All: runs in the transfer window as its own block, then (optionally) shows the result. */
    fun runExtract(zip: File, dest: File, showWhenDone: Boolean) {
        val after: (Boolean) -> Unit = { ok ->
            if (ok && showWhenDone) openFolderWindow(dest)
            reload()
        }
        if (viewModel != null) {
            viewModel.enqueueCustomTransfer(
                operation = io.github.norbertweb.bluebird.CopyOpType.EXTRACT,
                sourceNames = listOf(zip.name),
                sourceDir = zip.absolutePath,
                destDir = dest.absolutePath,
                work = { c -> ExplorerArchive.extract(zip, emptyList(), dest, c) },
                onFinished = after
            )
        } else {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { ExplorerArchive.extract(zip, emptyList(), dest, null) }.isSuccess }
                after(ok)
            }
        }
    }

    fun copyToClipboard(files: List<File>, cut: Boolean) {
        if (files.isEmpty()) return
        ExplorerClipboard.set(files, cut)
        viewModel?.setClipboard(files, cut = cut)
    }

    // Pastes that involve App Data go through ExplorerFileOps (copy+delete across filesystems,
    // canonical paths, honest failure reporting). Everything else still uses the shared engine.
    // Pastes that involve a .zip: out of one (extract), into one (add), or between two.
    fun pasteArchive(dest: File, sources: List<File>, cut: Boolean) {
        val destLoc = ExplorerArchive.parse(dest)
        val srcLocs = sources.mapNotNull { ExplorerArchive.parse(it) }
        val destPath = destLoc?.zip?.absolutePath ?: dest.absolutePath
        val sourceDir = srcLocs.firstOrNull()?.zip?.absolutePath ?: sources.first().parentFile?.absolutePath.orEmpty()
        val work: suspend (io.github.norbertweb.bluebird.TransferControl) -> Unit = { c ->
            val realSources: List<File>
            val stage = File(context.cacheDir, "zip-stage/${System.nanoTime()}")
            if (destLoc == null) {
                // zip → folder: extract each archive's selected entries straight into the destination.
                srcLocs.groupBy { it.zip.absolutePath }.values.forEach { group ->
                    ExplorerArchive.extract(group.first().zip, group.map { it.inner }, dest, c)
                }
                realSources = emptyList()
            } else {
                realSources = ExplorerArchive.materialize(sources, stage, c)
                ExplorerArchive.addFiles(destLoc.zip, destLoc.inner, realSources, c)
            }
            try {
                if (cut) {
                    // A cut is a move: remove the originals once the copy succeeded.
                    srcLocs.groupBy { it.zip.absolutePath }.values.forEach { group ->
                        ExplorerArchive.deleteEntries(group.first().zip, group.map { it.inner }, c)
                    }
                    sources.filter { !ExplorerArchive.isVirtual(it) }.forEach { ExplorerFileOps.deleteStrict(it) }
                }
            } finally {
                stage.deleteRecursively()
            }
        }
        val finished: (Boolean) -> Unit = { ok ->
            if (ok && cut) { ExplorerClipboard.clear(); viewModel?.setClipboard(emptyList(), cut = false) }
            reload()
        }
        if (viewModel != null) {
            viewModel.enqueueCustomTransfer(
                operation = if (cut) io.github.norbertweb.bluebird.CopyOpType.MOVE else io.github.norbertweb.bluebird.CopyOpType.COPY,
                sourceNames = sources.map { it.name },
                sourceDir = sourceDir,
                destDir = destPath,
                work = work,
                onFinished = finished
            )
        } else {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { work(ExplorerArchive.NoControl) }.isSuccess }
                finished(ok)
            }
        }
    }

    fun paste(dest: File) {
        val mirror = ExplorerClipboard.files
        val mirrorValid = mirror.isNotEmpty() && vmUiState?.clipboardFiles?.size == mirror.size
        if (mirrorValid && (ExplorerArchive.isVirtual(dest) || mirror.any { ExplorerArchive.isVirtual(it) })) {
            pasteArchive(dest, mirror, ExplorerClipboard.cut)
            return
        }
        if (mirrorValid && ExplorerClipboard.touchesAppData(volumes, dest)) {
            scope.launch {
                val r = ExplorerClipboard.pasteInto(dest)
                if (!r.ok) toast("${ui(context, "Some items could not be pasted")}: ${r.failed.first()}")
                if (ExplorerClipboard.files.isEmpty()) viewModel?.setClipboard(emptyList(), cut = false)
                reload()
            }
        } else {
            viewModel?.pasteClipboard(dest)
        }
    }

    fun deleteFiles(targets: List<File>) {
        if (targets.isEmpty()) return
        if (targets.any { ExplorerArchive.isVirtual(it) }) {
            // Inside a .zip there is no recycle bin: the entries are removed from the archive.
            val locs = targets.mapNotNull { ExplorerArchive.parse(it) }
            val zip = locs.firstOrNull()?.zip ?: return
            val paths = locs.map { it.inner }
            val finished: (Boolean) -> Unit = { reload() }
            if (viewModel != null) {
                viewModel.enqueueCustomTransfer(
                    operation = io.github.norbertweb.bluebird.CopyOpType.DELETE,
                    sourceNames = targets.map { it.name },
                    sourceDir = zip.absolutePath,
                    destDir = zip.absolutePath,
                    work = { c -> ExplorerArchive.deleteEntries(zip, paths, c) },
                    onFinished = finished
                )
            } else {
                scope.launch {
                    withContext(Dispatchers.IO) { runCatching { ExplorerArchive.deleteEntries(zip, paths, null) } }
                    reload()
                }
            }
            state.selectedFiles = state.selectedFiles - targets.map { it.absolutePath }.toSet()
            return
        }
        val needsPermanent = targets.any { ExplorerVolumes.volumeOf(volumes, it)?.supportsRecycleBin == false }
        if (!needsPermanent && viewModel != null) {
            targets.forEach { viewModel.deleteToRecycleBin(it.absolutePath) }
            val label = if (targets.size == 1) "Deleted \"${targets[0].name}\"" else "Deleted ${targets.size} items"
            viewModel.showUndoAction(label) {
                targets.forEach { viewModel.restoreFromRecycleBinByOriginalPath(it.absolutePath) }
            }
            reload()
        } else {
            // FIX (App Data): the recycle bin cannot rename across onto the private /data partition, so
            // deletes there used to fail silently. They are real, recursive and verified now.
            scope.launch {
                val r = ExplorerFileOps.delete(targets)
                if (!r.ok) toast("${ui(context, "Could not delete")}: ${r.failed.first()}")
                reload()
            }
        }
        state.selectedFiles = state.selectedFiles - targets.map { it.absolutePath }.toSet()
    }

    fun createNewFolder() {
        ExplorerArchive.parse(state.currentDir)?.let { loc ->
            scope.launch {
                val name = withContext(Dispatchers.IO) {
                    val n = ExplorerArchive.uniqueNewFolderName(loc.zip, loc.inner)
                    if (runCatching { ExplorerArchive.newFolder(loc.zip, loc.inner, n) }.isSuccess) n else null
                }
                if (name == null) { toast(ui(context, "Could not create folder")); return@launch }
                val path = ExplorerArchive.virtual(loc.zip, if (loc.inner.isEmpty()) name else "${loc.inner}/$name")
                state.selectedFiles = setOf(path.absolutePath)
                state.renamingPath = path.absolutePath
                state.renamingDraft = name
                loadFiles(state.currentDir, true)
            }
            return
        }
        // Explorer numbers these "New folder (2)", not "New folder - Copy".
        var name = "New folder"
        var suffix = 2
        while (File(state.currentDir, name).exists()) { name = "New folder ($suffix)"; suffix++ }
        val folder = File(state.currentDir, name)
        if (folder.mkdir()) {
            state.selectedFiles = setOf(folder.absolutePath)
            state.renamingPath = folder.absolutePath
            state.renamingDraft = folder.name
            loadFiles(state.currentDir, true)
        } else {
            toast(ui(context, "Could not create folder"))
        }
    }

    fun createNewTextFile() {
        if (ExplorerArchive.isVirtual(state.currentDir)) {
            toast(ui(context, "You can only create folders in a compressed folder"))
            return
        }
        var index = 0
        var name: String
        do {
            name = if (index == 0) "New Text Document.txt" else "New Text Document ($index).txt"
            index++
        } while (File(state.currentDir, name).exists())
        val created = File(state.currentDir, name)
        if (runCatching { created.createNewFile() }.getOrDefault(false)) {
            state.selectedFiles = setOf(created.absolutePath)
            state.renamingPath = created.absolutePath
            state.renamingDraft = name
        } else {
            toast(ui(context, "Could not create file"))
        }
        loadFiles(state.currentDir, true)
    }

    fun shareFiles(files: List<File>) {
        if (files.any { ExplorerArchive.isVirtual(it) }) {
            toast(ui(context, "Extract the files first to share them"))
            return
        }
        val list = files.filter { it.isFile }
        if (list.isEmpty()) { toast(ui(context, "Only files can be shared")); return }
        try {
            val uris = ArrayList(list.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) })
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply { type = getMimeType(list[0]); putExtra(Intent.EXTRA_STREAM, uris[0]) }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "*/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris) }
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(intent, ui(context, "Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            toast(ui(context, "This item can't be shared"))
        }
    }

    fun compressFiles(files: List<File>) {
        if (files.isEmpty()) return
        val base = if (files.size == 1) files[0].nameWithoutExtension.ifEmpty { files[0].name } else "Archive"
        if (ExplorerArchive.isVirtual(state.currentDir) || files.any { ExplorerArchive.isVirtual(it) }) {
            toast(ui(context, "Extract the items first to compress them"))
            return
        }
        val dest = ExplorerFileOps.uniqueTarget(state.currentDir, "$base.zip")
        if (viewModel != null) {
            // Compressing gets its own block in the transfer window, like Explorer.
            viewModel.enqueueCustomTransfer(
                operation = io.github.norbertweb.bluebird.CopyOpType.COMPRESS,
                sourceNames = files.map { it.name },
                sourceDir = files.first().parentFile?.absolutePath.orEmpty(),
                destDir = dest.absolutePath,
                work = { c -> ExplorerArchive.createZip(files, dest, c) },
                onFinished = { ok ->
                    if (ok) state.selectedFiles = setOf(dest.absolutePath)
                    else toast(ui(context, "Could not compress"))
                    reload()
                }
            )
        } else scope.launch {
            val ok = ExplorerFileOps.zip(files, dest)
            toast(if (ok) "${ui(context, "Created")} ${dest.name}" else ui(context, "Could not compress"))
            reload()
        }
    }

    fun copyPathOf(files: List<File>) {
        if (files.isEmpty()) return
        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("path", files.joinToString("\n") { "\"${it.absolutePath.replace(Regex("(?i)\\.zip!"), ".zip")}\"" }))
        toast(ui(context, "Path copied"))
    }

    fun submitPath(text: String) {
        // "C:\\Downloads\\a.zip\\docs" — a path that runs through a .zip.
        Regex("(?i)^(.*?\\.zip)[\\\\/]+(.*)$").find(text.trim())?.let { m ->
            val zipPart = resolveTypedPath(m.groupValues[1], state.currentDir, volumes)
            if (zipPart is TypedPath.FileIn && ExplorerArchive.isZipFile(zipPart.file)) {
                state.navigateTo(ExplorerArchive.virtual(zipPart.file, m.groupValues[2].replace('\\', '/')))
                return
            }
        }
        when (val r = resolveTypedPath(text, state.currentDir, volumes)) {
            is TypedPath.Dir -> state.navigateTo(r.dir)
            is TypedPath.FileIn -> {
                r.file.parentFile?.let { state.navigateTo(it) }
                state.selectedFiles = setOf(r.file.absolutePath)
            }
            TypedPath.ThisPc -> state.navigateDevice()
            TypedPath.Home -> state.navigateHome()
            TypedPath.NotFound -> toast("${ui(context, "Windows can't find")} '${text.trim()}'")
        }
    }

    val actions = ExplorerActions(
        reload = { reload() },
        copy = { files, cut -> copyToClipboard(files, cut) },
        paste = { dest -> paste(dest) },
        newFolder = { createNewFolder() },
        newTextFile = { createNewTextFile() },
        beginRename = { beginRename(it) },
        share = { shareFiles(it) },
        compress = { compressFiles(it) },
        copyPath = { copyPathOf(it) },
        open = { openItem(it) },
        delete = { deleteFiles(it) },
        toast = { toast(it) },
        openMany = { openMany(it) },
        beginBatchRename = { beginBatchRename(it) },
        requestExtract = { state.extractZip = it },
        runExtract = { zip, dest, show -> runExtract(zip, dest, show) }
    )

    fun selectFile(path: String) {
        val items = state.files
        val index = items.indexOfFirst { it.file.absolutePath == path }
        if (index < 0) return
        when {
            shiftMouseSelection -> {
                val anchor = selectionAnchor ?: state.selectedFiles.firstOrNull() ?: path
                val anchorIndex = items.indexOfFirst { it.file.absolutePath == anchor }.takeIf { it >= 0 } ?: index
                val range = (minOf(anchorIndex, index)..maxOf(anchorIndex, index))
                    .mapTo(linkedSetOf()) { items[it].file.absolutePath }
                state.selectedFiles = if (ctrlMouseSelection) state.selectedFiles + range else range
                selectionAnchor = anchor
            }
            ctrlMouseSelection -> {
                state.selectedFiles = if (path in state.selectedFiles) state.selectedFiles - path
                else state.selectedFiles + path
                if (selectionAnchor == null) selectionAnchor = path
            }
            else -> {
                state.selectedFiles = setOf(path)
                selectionAnchor = path
            }
        }
    }

    fun toggleSelect(path: String) {
        state.selectedFiles = if (path in state.selectedFiles) state.selectedFiles - path else state.selectedFiles + path
        selectionAnchor = path
    }

    fun moveSelection(delta: Int, extend: Boolean = false) {
        val items = state.files
        if (items.isEmpty()) return
        val current = state.selectedFiles.firstOrNull()?.let { path ->
            items.indexOfFirst { it.file.absolutePath == path }
        } ?: -1
        val next = when {
            current < 0 -> if (delta >= 0) 0 else items.lastIndex
            else -> (current + delta).coerceIn(0, items.lastIndex)
        }
        val nextPath = items[next].file.absolutePath
        if (extend) {
            val anchor = selectionAnchor ?: state.selectedFiles.firstOrNull() ?: nextPath
            val anchorIndex = items.indexOfFirst { it.file.absolutePath == anchor }.takeIf { it >= 0 } ?: next
            val range = if (anchorIndex <= next) anchorIndex..next else next..anchorIndex
            state.selectedFiles = range.mapTo(linkedSetOf()) { items[it].file.absolutePath }
            selectionAnchor = anchor
        } else {
            state.selectedFiles = setOf(nextPath)
            selectionAnchor = nextPath
        }
    }

    fun selectedFilesList(): List<File> = state.selectedFiles.map { File(it) }

    fun requestDelete() {
        if (state.selectedFiles.isNotEmpty()) {
            state.contextMenuFile = null
            state.deleteTargetsOverride = null
            state.showDeleteDialog = true
        }
    }

    fun openProperties() {
        val sel = selectedItems()
        if (sel.size > 1) { state.multiProperties = sel; return }
        val target = sel.firstOrNull() ?: RealFileItem(state.currentDir)
        state.propertiesTarget = target
    }

    // Keep the title bar / tab text and address field in step with the location.
    val currentTitle = explorerLocTitle(state.loc(), volumes, prefs)
    val tabInfos = state.tabs.mapIndexed { i, snap ->
        val l = if (i == state.activeTab) state.loc() else snap.loc
        Win11TabInfo(explorerLocTitle(l, volumes, prefs), explorerLocIcon(l, volumes))
    }
    val crumbs = remember(state.currentDir, state.page, volumes, prefs.showDriveLetters) {
        buildCrumbs(state, volumes, prefs.showDriveLetters)
    }

    val selectedItemsNow = selectedItems()
    val selectedBytes: Long? = if (selectedItemsNow.isNotEmpty() && selectedItemsNow.none { it.isDirectory })
        selectedItemsNow.sumOf { it.size } else null
    // "Extract all" shows in the command bar when a single .zip is selected or when inside one (like Explorer).
    val extractAllTarget: File? = run {
        val inside = ExplorerArchive.parse(state.currentDir)?.zip
        val sel = selectedItemsNow.singleOrNull()?.takeIf { !it.isDirectory && ExplorerArchive.isZipFile(it.file) }?.file
        sel ?: inside
    }
    val navShown = !state.navHidden
    val detailsAvailable = !compact
    // A .zip is (almost) read-only in Windows: copy out and paste in, nothing else.
    val inZip = ExplorerArchive.isVirtual(state.currentDir)

    // ── Layout ──
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(micaOr(p.tabStrip))
            .focusRequester(explorerFocusRequester)
            .onKeyEvent { event ->
                ctrlMouseSelection = event.nativeKeyEvent.isCtrlPressed
                shiftMouseSelection = event.nativeKeyEvent.isShiftPressed
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val ctrl = event.nativeKeyEvent.isCtrlPressed
                val shift = event.nativeKeyEvent.isShiftPressed
                val alt = event.nativeKeyEvent.isAltPressed
                when {
                    alt && event.key == Key.DirectionUp -> { state.goUp(); true }
                    alt && event.key == Key.DirectionLeft -> { state.goBack(); true }
                    alt && event.key == Key.DirectionRight -> { state.goForward(); true }
                    alt && event.key == Key.Enter -> { if (!inZip) openProperties(); true }
                    ctrl && event.key == Key.T -> { state.newTab(); true }
                    ctrl && event.key == Key.W -> { state.closeTab(state.activeTab); true }
                    ctrl && shift && event.key == Key.N -> { if (!inZip) createNewFolder(); true }
                    ctrl && shift && event.key == Key.C -> { copyPathOf(selectedFilesList()); true }
                    ctrl && event.key == Key.A -> {
                        state.selectedFiles = state.files.mapTo(linkedSetOf()) { it.file.absolutePath }
                        selectionAnchor = state.files.firstOrNull()?.file?.absolutePath
                        true
                    }
                    ctrl && event.key == Key.C -> { copyToClipboard(selectedFilesList(), false); true }
                    ctrl && event.key == Key.X -> { if (!inZip) copyToClipboard(selectedFilesList(), true); true }
                    ctrl && event.key == Key.V -> { if (state.page == ExplorerPage.FOLDER) paste(state.currentDir); true }
                    event.key == Key.F5 -> { reload(); true }
                    event.key == Key.F2 -> {
                        if (inZip) return@onKeyEvent true
                        if (state.selectedFiles.size > 1) beginBatchRename(selectedItems()) else primarySelection()?.let { beginRename(it) }
                        true
                    }
                    event.key == Key.Delete -> { if (!inZip) requestDelete(); true }
                    event.key == Key.Enter -> {
                        if (state.selectedFiles.size > 1) openMany(selectedItems()) else primarySelection()?.let { openItem(it) }
                        true
                    }
                    event.key == Key.DirectionDown || event.key == Key.DirectionRight -> {
                        moveSelection(1, extend = shift); true
                    }
                    event.key == Key.DirectionUp || event.key == Key.DirectionLeft -> {
                        moveSelection(-1, extend = shift); true
                    }
                    event.key == Key.MoveHome -> {
                        state.files.firstOrNull()?.let { state.selectedFiles = setOf(it.file.absolutePath); selectionAnchor = it.file.absolutePath }; true
                    }
                    event.key == Key.MoveEnd -> {
                        state.files.lastOrNull()?.let { state.selectedFiles = setOf(it.file.absolutePath); selectionAnchor = it.file.absolutePath }; true
                    }
                    event.key == Key.Escape -> {
                        if (state.renamingPath != null) {
                            state.renamingPath = null
                            state.renamingDraft = null
                        } else {
                            state.contextMenuFile = null
                            state.selectedFiles = emptySet()
                            state.showDeleteDialog = false
                            state.propertiesTarget = null
                        }
                        true
                    }
                    event.key == Key.Backspace && !ctrl && !shift -> { state.goBack(); true }
                    else -> false
                }
            }
    ) {
        Win11TabStrip(
            tabs = tabInfos,
            activeIndex = state.activeTab,
            isDark = isDark,
            width = width,
            onSelect = { state.selectTab(it) },
            onClose = { state.closeTab(it) },
            onNew = { state.newTab() },
            onTabMenu = { index, offset -> state.tabMenuIndex = index; state.tabMenuOffset = offset }
        )

        Win11AddressRow(
            isDark = isDark,
            width = width,
            canBack = state.canGoBack,
            canForward = state.canGoForward,
            canUp = state.canGoUp,
            onBack = { state.goBack() },
            onForward = { state.goForward() },
            onUp = { state.goUp() },
            onRefresh = { reload() },
            crumbs = crumbs,
            leadingIconRes = explorerLocIcon(state.loc(), volumes),
            editablePath = when (state.page) {
                ExplorerPage.FOLDER -> ExplorerVolumes.windowsPath(volumes, state.currentDir)
                    .replace(Regex("(?i)\\.zip!"), ".zip")
                else -> currentTitle
            },
            onSubmitPath = { submitPath(it) },
            // Placeholder: Explorer's "recent locations" drop-down. Connect to your history store.
            onChevron = { },
            searchQuery = state.searchQuery,
            onSearchChange = { state.searchQuery = it },
            searchHint = "${ui(context, "Search")} $currentTitle"
        )

        Win11CommandBar(
            isDark = isDark,
            width = width,
            hasSelection = state.selectedFiles.isNotEmpty(),
            isSingleSelection = state.selectedFiles.size == 1,
            selectionIsFile = selectedItemsNow.isNotEmpty() && selectedItemsNow.none { it.isDirectory },
            clipboardActive = clipboardActive,
            viewMode = state.viewMode,
            selectionMode = state.selectionMode,
            extractAllVisible = extractAllTarget != null,
            readOnly = inZip,
            sortBy = state.sortBy,
            sortAscending = state.sortAscending,
            showHidden = prefs.showHidden,
            showExtensions = !prefs.hideExtensions,
            useCheckBoxes = prefs.useCheckBoxes,
            navVisible = navShown,
            detailsVisible = state.detailsOpen && detailsAvailable,
            detailsAvailable = detailsAvailable,
            onNewFolder = { createNewFolder() },
            onNewTextFile = { createNewTextFile() },
            onCut = { copyToClipboard(selectedFilesList(), true) },
            onCopy = { copyToClipboard(selectedFilesList(), false) },
            onPaste = { if (state.page == ExplorerPage.FOLDER) paste(state.currentDir) },
            onRename = {
                if (state.selectedFiles.size > 1) beginBatchRename(selectedItems()) else primarySelection()?.let { beginRename(it) }
            },
            onShare = { shareFiles(selectedFilesList()) },
            onDelete = { requestDelete() },
            onSortChange = { by, asc -> state.sortBy = by; state.sortAscending = asc },
            onSetViewMode = { state.setView(it) },
            onToggleSelectionMode = { state.selectionMode = !state.selectionMode },
            onExtractAll = { extractAllTarget?.let { state.extractZip = it } },
            onSelectAll = {
                state.selectedFiles = state.files.mapTo(linkedSetOf()) { it.file.absolutePath }
            },
            onSelectNone = { state.selectedFiles = emptySet() },
            onInvertSelection = {
                val all = state.files.mapTo(linkedSetOf()) { it.file.absolutePath }
                state.selectedFiles = all - state.selectedFiles
            },
            onToggleHidden = { prefs.toggle(PrefKey.SHOW_HIDDEN) },
            onToggleExtensions = { prefs.toggle(PrefKey.HIDE_EXTENSIONS) },
            onToggleCheckBoxes = { prefs.toggle(PrefKey.CHECK_BOXES) },
            onToggleNav = { state.navHidden = !state.navHidden },
            onToggleDetails = { state.detailsOpen = !state.detailsOpen },
            onProperties = { openProperties() },
            onOptions = { state.showFolderOptions = true },
            onInteraction = pokeNav
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(p.content)
        ) {
            if (navShown && !compact) {
                Win11NavigationPane(
                    currentDir = state.currentDir,
                    isHomeDashboard = state.isHomeDashboard,
                    isDeviceDashboard = state.isDeviceDashboard,
                    isGallery = state.isGallery,
                    volumes = volumes,
                    prefs = prefs,
                    isDark = isDark,
                    navWidth = navWidth,
                    expandProgress = navExpandProgress,
                    labelAlpha = navLabelAlpha,
                    overlay = false,
                    scrollState = navScrollState,
                    onNavigate = { state.navigateTo(it) },
                    onHome = { state.navigateHome() },
                    onGallery = { state.navigateGallery() },
                    onDevice = { state.navigateDevice() },
                    onInteract = pokeNav,
                    onCollapse = { isNavExpanded = false }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    Modifier
                        .fillMaxSize()
                        // Phone-sized windows keep a permanent icon rail; the expanded pane floats over this.
                        .padding(start = if (navShown && compact) Win11Metrics.NavWidthRail else 0.dp)
                ) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        when (state.page) {
                            ExplorerPage.HOME -> Win11HomeDashboard(
                                isDark = isDark,
                                prefs = prefs,
                                quickAccess = quickAccess,
                                onNavigate = { state.navigateTo(it) },
                                onOpenFile = { openItem(it) },
                                modifier = Modifier.fillMaxSize()
                            )
                            ExplorerPage.THIS_PC -> Win11ThisPcDashboard(
                                isDark = isDark,
                                prefs = prefs,
                                volumes = volumes,
                                onNavigate = { state.navigateTo(it) },
                                modifier = Modifier.fillMaxSize()
                            )
                            ExplorerPage.GALLERY -> Win11GalleryView(
                                roots = galleryRoots,
                                isDark = isDark,
                                width = width,
                                selected = state.selectedFiles,
                                refreshKey = galleryRefresh,
                                onToggleSelect = { toggleSelect(it) },
                                onOpen = { openItem(it) },
                                onContextMenu = { item, offset ->
                                    if (item.file.absolutePath !in state.selectedFiles) state.selectedFiles = setOf(item.file.absolutePath)
                                    state.contextMenuOffset = offset
                                    state.contextMenuFile = item
                                    state.showBackgroundContextMenu = false
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            ExplorerPage.FOLDER -> FileListArea(
                                state = state,
                                prefs = prefs,
                                isDark = isDark,
                                width = width,
                                context = context,
                                onSelectFile = { selectFile(it) },
                                onToggleSelect = { toggleSelect(it) },
                                onOpenItem = { openItem(it) },
                                onBackgroundContextMenu = { offset ->
                                    state.contextMenuOffset = offset
                                    state.showBackgroundContextMenu = true
                                    state.contextMenuFile = null
                                },
                                onReload = { reload() },
                                onBatchRename = { commitBatchRename(it) },
                                onRenameVirtual = { item, name -> renameInArchive(item, name) }
                            )
                        }
                    }

                    if (state.detailsOpen && detailsAvailable &&
                        (state.page == ExplorerPage.FOLDER || state.page == ExplorerPage.GALLERY)
                    ) {
                        val detailPath = state.selectedFiles.firstOrNull()
                        val detailItem = remember(detailPath, state.allFiles) {
                            detailPath?.let { path ->
                                state.allFiles.firstOrNull { it.file.absolutePath == path } ?: RealFileItem(File(path))
                            }
                        }
                        Win11DetailsPane(
                            item = detailItem,
                            selectionCount = state.selectedFiles.size,
                            isDark = isDark,
                            volumes = volumes,
                            onShare = { shareFiles(selectedFilesList()) },
                            onProperties = { openProperties() }
                        )
                    }
                }

                if (navShown && compact) {
                    Win11NavigationPane(
                        currentDir = state.currentDir,
                        isHomeDashboard = state.isHomeDashboard,
                        isDeviceDashboard = state.isDeviceDashboard,
                        isGallery = state.isGallery,
                        volumes = volumes,
                        prefs = prefs,
                        isDark = isDark,
                        navWidth = navWidth,
                        expandProgress = navExpandProgress,
                        labelAlpha = navLabelAlpha,
                        overlay = true,
                        scrollState = navScrollState,
                        onNavigate = { state.navigateTo(it) },
                        onHome = { state.navigateHome() },
                        onGallery = { state.navigateGallery() },
                        onDevice = { state.navigateDevice() },
                        onInteract = pokeNav,
                        onCollapse = { isNavExpanded = false }
                    )
                }
            }
        }

        if (prefs.showStatusBar && state.page != ExplorerPage.GALLERY) {
            Win11StatusBar(
                isDark = isDark,
                width = width,
                itemCount = when (state.page) {
                    ExplorerPage.HOME -> quickAccess.size
                    ExplorerPage.THIS_PC -> volumes.size
                    else -> state.files.size
                },
                selectedCount = if (state.page == ExplorerPage.FOLDER) state.selectedFiles.size else 0,
                selectedBytes = selectedBytes,
                viewMode = state.viewMode,
                onSetViewMode = { state.setView(it) }
            )
        }
    }

    // ── Overlays (menus, dialogs) ──
    ExplorerOverlays(
        state = state,
        prefs = prefs,
        volumes = volumes,
        isDark = isDark,
        viewModel = viewModel,
        context = context,
        clipboardActive = clipboardActive,
        actions = actions
    )
}

// ────────────────────────────────────────────────────────
// File List Area — Details list / icon grid, Windows 11 style
// ────────────────────────────────────────────────────────

// A Compose Popup's PopupPositionProvider always works in *window-relative*
// coordinates, so plain positionInWindow() is the correct value for menu anchors.
private fun LayoutCoordinates.windowRelativePosition(): Offset = positionInWindow()

private val ExplorerRowDate: java.text.DateFormat by lazy {
    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT)
}

/** Mouse right-click → context menu (touch long-press is handled by detectTapGestures). */
private fun Modifier.onSecondaryClick(key: Any?, onClick: (Offset) -> Unit): Modifier =
    pointerInput(key) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                    event.changes.firstOrNull()?.let { change ->
                        onClick(change.position)
                        change.consume()
                    }
                }
            }
        }
    }

private class ListColumns(val date: Dp, val type: Dp, val size: Dp)

private fun listColumnsFor(width: Win11Width): ListColumns? = when (width) {
    Win11Width.Expanded -> ListColumns(date = 150.dp, type = 112.dp, size = 80.dp)
    Win11Width.Medium -> ListColumns(date = 136.dp, type = 0.dp, size = 76.dp)
    Win11Width.Compact -> null
}

@Composable
private fun FileListArea(
    state: FileExplorerState,
    prefs: ExplorerPrefs,
    isDark: Boolean,
    width: Win11Width,
    context: android.content.Context,
    onSelectFile: (String) -> Unit,
    onToggleSelect: (String) -> Unit,
    onOpenItem: (RealFileItem) -> Unit,
    onBackgroundContextMenu: (Offset) -> Unit,
    onReload: () -> Unit,
    onBatchRename: (String) -> Boolean,
    onRenameVirtual: (RealFileItem, String) -> Boolean
) {
    val p = Win11Palettes.of(isDark)
    val checks = prefs.useCheckBoxes || state.selectionMode
    val checksAlways = state.selectionMode
    val mode = state.viewMode
    var listOrigin by remember { mutableStateOf(Offset.Zero) }
    val focusManager = LocalFocusManager.current

    // Validates + performs the rename, updates selection/renaming state, and reloads the folder.
    fun commitRename(fileItem: RealFileItem, newName: String): Boolean {
        if (state.batchRenamePaths != null) return onBatchRename(newName)
        if (ExplorerArchive.isVirtual(fileItem.file)) return onRenameVirtual(fileItem, newName)
        val target = fileItem.file
        if (target.isFile && target.extension.equals("desktop", ignoreCase = true)) {
            // A shortcut shows its `label=` everywhere (desktop, Start, here), so renaming one
            // changes that label, and keeps the file name in step with it.
            val label = newName.trim().removeSuffix(".desktop").replace('/', '_').trim()
            if (label.isEmpty()) return false
            val renamed = File(target.parentFile, "$label.desktop")
            if (!renamed.exists() || renamed.absolutePath == target.absolutePath) {
                io.github.norbertweb.bluebird.ui.components.ItemCustomization.setShortcutLabel(target, label)
                var dest = target
                if (renamed.absolutePath != target.absolutePath && target.renameTo(renamed)) {
                    io.github.norbertweb.bluebird.ui.components.ItemCustomization.migrate(context, target, renamed)
                    io.github.norbertweb.bluebird.ui.components.StartPinnedItems.migrate(context, target, renamed)
                    dest = renamed
                }
                state.renamingPath = null
                state.renamingDraft = null
                state.selectedFiles = state.selectedFiles.mapTo(linkedSetOf()) {
                    if (it == target.absolutePath) dest.absolutePath else it
                }
                onReload()
                return true
            }
            io.github.norbertweb.bluebird.i18n.Toast.makeText(context, ui(context, "A file with that name already exists"), io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT).show()
            return false
        }
        return commitInlineRename(target, newName, context) { dest ->
            io.github.norbertweb.bluebird.ui.components.ItemCustomization.migrate(context, target, dest)
            io.github.norbertweb.bluebird.ui.components.StartPinnedItems.migrate(context, target, dest)
            state.renamingPath = null
            state.renamingDraft = null
            state.selectedFiles = state.selectedFiles.mapTo(linkedSetOf()) {
                if (it == target.absolutePath) dest.absolutePath else it
            }
            onReload()
        }
    }

    fun commitActiveRenameBeforeInteraction(): Boolean {
        if (state.renamingPath == null) return true
        focusManager.clearFocus(force = true)
        return state.renamingPath == null
    }

    fun showItemContextMenu(fileItem: RealFileItem, offset: Offset) {
        val path = fileItem.file.absolutePath
        // Explorer selects an unselected item before opening its menu; an item that is already part
        // of a multi-selection keeps that selection.
        if (path !in state.selectedFiles) state.selectedFiles = setOf(path)
        state.contextMenuOffset = offset
        state.contextMenuFile = fileItem
        state.showBackgroundContextMenu = false
    }

    val singleClick = prefs.singleClick
    fun clickItem(item: RealFileItem) {
        if (!commitActiveRenameBeforeInteraction()) return
        when {
            state.selectionMode -> onToggleSelect(item.file.absolutePath)
            singleClick -> onOpenItem(item)
            else -> onSelectFile(item.file.absolutePath)
        }
    }
    fun doubleClickItem(item: RealFileItem) {
        if (commitActiveRenameBeforeInteraction()) onOpenItem(item)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.content)
            .onGloballyPositioned { coords -> listOrigin = coords.windowRelativePosition() }
            .onSecondaryClick(state.renamingPath) { onBackgroundContextMenu(listOrigin + it) }
            .pointerInput(state.renamingPath, state.renamingDraft) {
                detectTapGestures(
                    onTap = {
                        // Clicking empty space commits an open rename (through its focus-loss handler)
                        // and clears the selection, like Explorer.
                        if (commitActiveRenameBeforeInteraction()) state.selectedFiles = emptySet()
                    },
                    onLongPress = { onBackgroundContextMenu(listOrigin + it) }
                )
            }
    ) {
        when {
            state.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = p.textTertiary, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(R.string.loading), color = p.textTertiary, fontSize = 12.5.sp)
                    }
                }
            }
            state.files.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text(
                            when {
                                state.loadError == "denied" -> ui("This folder can't be opened")
                                state.loadError == "missing" -> ui("This folder no longer exists")
                                state.loadError == "badzip" -> ui("This compressed (zipped) folder is invalid.")
                                state.searchQuery.isNotBlank() -> stringResource(R.string.no_matching_files)
                                else -> ui("This folder is empty.")
                            },
                            color = p.textSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        if (state.loadError == "denied") {
                            Text(
                                ui("Bluebird doesn't have permission to list its contents."),
                                color = p.textTertiary,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        } else if (state.searchQuery.isNotBlank()) {
                            Text(stringResource(R.string.try_a_different_search), color = p.textTertiary, fontSize = 12.sp)
                        }
                    }
                }
            }
            mode.isIconGrid -> {
                val gridState = rememberLazyGridState()
                Box(Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = if (width == Win11Width.Compact && mode != ExplorerViewMode.ExtraLarge) mode.cellMinDp - 8.dp else mode.cellMinDp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(state.files, key = { it.file.absolutePath }) { fileItem ->
                            val path = fileItem.file.absolutePath
                            Win11GridTile(
                                item = fileItem,
                                isSelected = path in state.selectedFiles,
                                isRenaming = path == state.renamingPath,
                                isDark = isDark,
                                prefs = prefs,
                                iconDp = mode.iconDp,
                                checks = checks,
                                checksAlways = checksAlways,
                                onClick = { clickItem(fileItem) },
                                onDoubleClick = if (singleClick || state.selectionMode) null else ({ doubleClickItem(fileItem) }),
                                onLongPress = { offset -> showItemContextMenu(fileItem, offset) },
                                onToggleCheck = { onToggleSelect(path) },
                                onCommitRename = { newName -> commitRename(fileItem, newName) },
                                onDraftChange = { state.renamingDraft = it },
                                onCancelRename = { state.endRename() }
                            )
                        }
                    }
                    Win11Scrollbar(gridState, p, Modifier.align(Alignment.CenterEnd))
                }
            }
            mode.isRowGrid || mode == ExplorerViewMode.Tiles -> {
                val gridState = rememberLazyGridState()
                Box(Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = if (width == Win11Width.Compact) mode.cellMinDp - 40.dp else mode.cellMinDp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(state.files, key = { it.file.absolutePath }) { fileItem ->
                            val path = fileItem.file.absolutePath
                            Win11CompactTile(
                                item = fileItem,
                                mode = mode,
                                isSelected = path in state.selectedFiles,
                                isRenaming = path == state.renamingPath,
                                isDark = isDark,
                                prefs = prefs,
                                checks = checks,
                                checksAlways = checksAlways,
                                onClick = { clickItem(fileItem) },
                                onDoubleClick = if (singleClick || state.selectionMode) null else ({ doubleClickItem(fileItem) }),
                                onLongPress = { offset -> showItemContextMenu(fileItem, offset) },
                                onToggleCheck = { onToggleSelect(path) },
                                onCommitRename = { newName -> commitRename(fileItem, newName) },
                                onDraftChange = { state.renamingDraft = it },
                                onCancelRename = { state.endRename() }
                            )
                        }
                    }
                    Win11Scrollbar(gridState, p, Modifier.align(Alignment.CenterEnd))
                }
            }
            mode == ExplorerViewMode.Content -> {
                val listState = rememberLazyListState()
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 4.dp, end = 14.dp, top = 2.dp, bottom = 8.dp)
                    ) {
                        items(state.files, key = { it.file.absolutePath }) { fileItem ->
                            val path = fileItem.file.absolutePath
                            Win11CompactTile(
                                item = fileItem,
                                mode = mode,
                                isSelected = path in state.selectedFiles,
                                isRenaming = path == state.renamingPath,
                                isDark = isDark,
                                prefs = prefs,
                                checks = checks,
                                checksAlways = checksAlways,
                                onClick = { clickItem(fileItem) },
                                onDoubleClick = if (singleClick || state.selectionMode) null else ({ doubleClickItem(fileItem) }),
                                onLongPress = { offset -> showItemContextMenu(fileItem, offset) },
                                onToggleCheck = { onToggleSelect(path) },
                                onCommitRename = { newName -> commitRename(fileItem, newName) },
                                onDraftChange = { state.renamingDraft = it },
                                onCancelRename = { state.endRename() }
                            )
                        }
                    }
                    Win11Scrollbar(listState, p, Modifier.align(Alignment.CenterEnd))
                }
            }
            else -> {
                val listState = rememberLazyListState()
                val columns = listColumnsFor(width)
                Column(Modifier.fillMaxSize()) {
                    if (columns != null) {
                        Win11ListHeader(
                            p = p,
                            columns = columns,
                            showType = width == Win11Width.Expanded,
                            checkSpace = checks,
                            sortBy = state.sortBy,
                            ascending = state.sortAscending,
                            onSort = { key ->
                                if (state.sortBy == key) state.sortAscending = !state.sortAscending
                                else { state.sortBy = key; state.sortAscending = true }
                            }
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 4.dp, end = 14.dp, top = 2.dp, bottom = 8.dp)
                        ) {
                            items(state.files, key = { it.file.absolutePath }) { fileItem ->
                                val path = fileItem.file.absolutePath
                                Win11ListRow(
                                    item = fileItem,
                                    isSelected = path in state.selectedFiles,
                                    isRenaming = path == state.renamingPath,
                                    isDark = isDark,
                                    width = width,
                                    columns = columns,
                                    prefs = prefs,
                                    checks = checks,
                                    checksAlways = checksAlways,
                                    onClick = { clickItem(fileItem) },
                                    onDoubleClick = if (singleClick || state.selectionMode) null else ({ doubleClickItem(fileItem) }),
                                    onLongPress = { offset -> showItemContextMenu(fileItem, offset) },
                                    onToggleCheck = { onToggleSelect(path) },
                                    onCommitRename = { newName -> commitRename(fileItem, newName) },
                                    onDraftChange = { state.renamingDraft = it },
                                    onCancelRename = { state.endRename() }
                                )
                            }
                        }
                        Win11Scrollbar(listState, p, Modifier.align(Alignment.CenterEnd))
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────
// Column header (Name | Date modified | Type | Size) — clicking a column sorts by it
// ────────────────────────────────────────────────────────

@Composable
private fun Win11ListHeader(
    p: Win11Palette,
    columns: ListColumns,
    showType: Boolean,
    checkSpace: Boolean,
    sortBy: String,
    ascending: Boolean,
    onSort: (String) -> Unit
) {
    @Composable
    fun Cell(label: String, key: String, modifier: Modifier, alignEnd: Boolean = false) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        Row(
            modifier = modifier
                .fillMaxHeight()
                .background(if (hovered) p.hover else Color.Transparent)
                .hoverable(interaction)
                .clickable(interactionSource = interaction, indication = null) { onSort(key) }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
        ) {
            Text(ui(label), color = p.textSecondary, fontSize = 12.sp, maxLines = 1)
            if (sortBy == key) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (ascending) FluentIcons.Regular.ChevronUp else FluentIcons.Regular.ChevronDown,
                    null, tint = p.textSecondary, modifier = Modifier.size(10.dp)
                )
            }
        }
    }

    @Composable
    fun Separator() = Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 5.dp).background(p.divider))

    Row(
        modifier = Modifier.fillMaxWidth().height(28.dp).background(p.content).padding(start = 4.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Name sits over the file names: row padding (8) + [check box (26)] + icon (20) + gap (8) – cell padding (8)
        Cell("Name", "name", Modifier.weight(1f).padding(start = if (checkSpace) 26.dp else 0.dp))
        Separator()
        Cell("Date modified", "date", Modifier.width(columns.date))
        Separator()
        if (showType) {
            Cell("Type", "type", Modifier.width(columns.type))
            Separator()
        }
        Cell("Size", "size", Modifier.width(columns.size), alignEnd = true)
    }
}

// ────────────────────────────────────────────────────────
// List row
// ────────────────────────────────────────────────────────

@Composable
private fun Win11ListRow(
    item: RealFileItem,
    isSelected: Boolean,
    isRenaming: Boolean,
    isDark: Boolean,
    width: Win11Width,
    columns: ListColumns?,
    prefs: ExplorerPrefs,
    checks: Boolean,
    checksAlways: Boolean,
    onClick: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onLongPress: (Offset) -> Unit,
    onToggleCheck: () -> Unit,
    onCommitRename: (String) -> Boolean,
    onDraftChange: (String) -> Unit,
    onCancelRename: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    var rowOrigin by remember { mutableStateOf(Offset.Zero) }
    // hoverable() only fires for a real pointer; plain touch taps never set it, so this is purely additive.
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val rowColor = when {
        isRenaming -> p.itemSelected
        isSelected && isHovered -> p.itemSelectedHover
        isSelected -> p.itemSelected
        isHovered -> p.itemHover
        else -> Color.Transparent
    }
    val compactRow = columns == null
    val shown = remember(item.file.absolutePath, item.lastModified, prefs.hideExtensions) {
        io.github.norbertweb.bluebird.ui.components.ItemCustomization.shortcutLabel(item.file) ?: displayFileName(item, prefs)
    }
    val underline = prefs.singleClick && (prefs.underlineAlways || isHovered)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compactRow) 48.dp else Win11Metrics.ListRowHeight)
            .padding(vertical = 1.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(rowColor)
            .hoverable(hoverSource)
            .focusable()
            .onGloballyPositioned { coords -> rowOrigin = coords.windowRelativePosition() }
            .onSecondaryClick(item.file.absolutePath) { onLongPress(rowOrigin + it) }
            .pointerInput(item.file.absolutePath, isRenaming, onDoubleClick == null) {
                if (isRenaming) return@pointerInput
                detectTapGestures(
                    onTap = { onClick() },
                    onDoubleTap = onDoubleClick?.let { dbl -> { _: Offset -> dbl() } },
                    onLongPress = { offset -> onLongPress(rowOrigin + offset) }
                )
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checks) {
            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                if (checksAlways || isHovered || isSelected) Win11Checkbox(isSelected, { onToggleCheck() }, p)
            }
            Spacer(Modifier.width(8.dp))
        }
        FileExplorerThumbnail(
            item = item,
            modifier = Modifier.size(if (compactRow) 28.dp else 22.dp).clip(RoundedCornerShape(3.dp)),
            iconSize = if (compactRow) 24.dp else 20.dp,
            thumbnails = !prefs.alwaysIcons
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            if (isRenaming) {
                InlineRenameField(
                    item = item,
                    isDark = isDark,
                    isGrid = false,
                    modifier = Modifier.fillMaxWidth(),
                    onCommit = onCommitRename,
                    onDraftChange = onDraftChange,
                    onCancel = onCancelRename
                )
            } else {
                Text(
                    shown,
                    color = p.textPrimary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else null
                )
            }
            if (compactRow && !isRenaming) {
                Text(
                    buildString {
                        append(ExplorerRowDate.format(java.util.Date(item.lastModified)))
                        if (!item.isDirectory) append("  ·  ").append(formatFileSize(item.size))
                    },
                    color = p.textTertiary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (columns != null) {
            Text(
                ExplorerRowDate.format(java.util.Date(item.lastModified)),
                color = p.textSecondary, fontSize = 12.sp, maxLines = 1,
                modifier = Modifier.width(columns.date).padding(horizontal = 8.dp)
            )
            if (width == Win11Width.Expanded) {
                Text(
                    ui(explorerTypeLabel(item)),
                    color = p.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(columns.type).padding(horizontal = 8.dp)
                )
            }
            Text(
                if (item.isDirectory) "" else formatFileSize(item.size),
                color = p.textSecondary, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.End,
                modifier = Modifier.width(columns.size).padding(horizontal = 8.dp)
            )
        }
    }
}

// ────────────────────────────────────────────────────────
// Icon tile (Medium icons)
// ────────────────────────────────────────────────────────

@Composable
private fun Win11GridTile(
    item: RealFileItem,
    isSelected: Boolean,
    isRenaming: Boolean,
    isDark: Boolean,
    prefs: ExplorerPrefs,
    iconDp: androidx.compose.ui.unit.Dp,
    checks: Boolean,
    checksAlways: Boolean,
    onClick: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onLongPress: (Offset) -> Unit,
    onToggleCheck: () -> Unit,
    onCommitRename: (String) -> Boolean,
    onDraftChange: (String) -> Unit,
    onCancelRename: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    // The tap offset is local to THIS tile; the menu needs a window-relative point.
    var tileOrigin by remember { mutableStateOf(Offset.Zero) }
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val cardColor = when {
        isRenaming -> p.itemSelected
        isSelected && isHovered -> p.itemSelectedHover
        isSelected -> p.itemSelected
        isHovered -> p.itemHover
        else -> Color.Transparent
    }
    val shown = remember(item.file.absolutePath, item.lastModified, prefs.hideExtensions) {
        io.github.norbertweb.bluebird.ui.components.ItemCustomization.shortcutLabel(item.file) ?: displayFileName(item, prefs)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = iconDp + 40.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(cardColor)
            .then(if (isSelected) Modifier.border(1.dp, p.itemSelectedBorder, RoundedCornerShape(4.dp)) else Modifier)
            .hoverable(hoverSource)
            .focusable()
            .onGloballyPositioned { coords -> tileOrigin = coords.windowRelativePosition() }
            .onSecondaryClick(item.file.absolutePath) { onLongPress(tileOrigin + it) }
            .pointerInput(item.file.absolutePath, isRenaming, onDoubleClick == null) {
                if (isRenaming) return@pointerInput
                detectTapGestures(
                    onTap = { onClick() },
                    onDoubleTap = onDoubleClick?.let { dbl -> { _: Offset -> dbl() } },
                    onLongPress = { offset -> onLongPress(tileOrigin + offset) }
                )
            }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            FileExplorerThumbnail(
                item = item,
                modifier = Modifier.size(iconDp + 2.dp),
                iconSize = iconDp,
                thumbnails = !prefs.alwaysIcons
            )
            Spacer(Modifier.height(4.dp))
            if (isRenaming) {
                InlineRenameField(
                    item = item,
                    isDark = isDark,
                    isGrid = true,
                    modifier = Modifier.fillMaxWidth(),
                    onCommit = onCommitRename,
                    onDraftChange = onDraftChange,
                    onCancel = onCancelRename
                )
            } else {
                Text(
                    shown,
                    color = p.textPrimary,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    textDecoration = if (prefs.singleClick && (prefs.underlineAlways || isHovered))
                        androidx.compose.ui.text.style.TextDecoration.Underline else null
                )
            }
        }
        if (checks && (checksAlways || isHovered || isSelected)) {
            Win11Checkbox(isSelected, { onToggleCheck() }, p, Modifier.align(Alignment.TopStart).padding(4.dp))
        }
    }
}

/** Windows' type column text ("File folder", "Compressed (zipped) Folder", "JPG File" …). */
private fun explorerTypeLabel(item: RealFileItem): String = when {
    item.isDirectory -> "File folder"
    item.extension == "zip" -> "Compressed (zipped) Folder"
    item.extension.isEmpty() -> "File"
    else -> "${item.extension.uppercase()} File"
}

// ────────────────────────────────────────────────────────
// Small icons / List / Tiles / Content — one tile for the four "row" layouts
// ────────────────────────────────────────────────────────

@Composable
private fun Win11CompactTile(
    item: RealFileItem,
    mode: ExplorerViewMode,
    isSelected: Boolean,
    isRenaming: Boolean,
    isDark: Boolean,
    prefs: ExplorerPrefs,
    checks: Boolean,
    checksAlways: Boolean,
    onClick: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onLongPress: (Offset) -> Unit,
    onToggleCheck: () -> Unit,
    onCommitRename: (String) -> Boolean,
    onDraftChange: (String) -> Unit,
    onCancelRename: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    var origin by remember { mutableStateOf(Offset.Zero) }
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val bg = when {
        isRenaming -> p.itemSelected
        isSelected && isHovered -> p.itemSelectedHover
        isSelected -> p.itemSelected
        isHovered -> p.itemHover
        else -> Color.Transparent
    }
    val shown = remember(item.file.absolutePath, item.lastModified, prefs.hideExtensions) {
        io.github.norbertweb.bluebird.ui.components.ItemCustomization.shortcutLabel(item.file) ?: displayFileName(item, prefs)
    }
    val rowHeight = when (mode) {
        ExplorerViewMode.Tiles -> 56.dp
        ExplorerViewMode.Content -> 64.dp
        ExplorerViewMode.Small -> 28.dp
        else -> 26.dp
    }
    val underline = prefs.singleClick && (prefs.underlineAlways || isHovered)
    val dateText = ExplorerRowDate.format(java.util.Date(item.lastModified))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .then(if (isSelected) Modifier.border(1.dp, p.itemSelectedBorder, RoundedCornerShape(4.dp)) else Modifier)
            .hoverable(hoverSource)
            .focusable()
            .onGloballyPositioned { coords -> origin = coords.windowRelativePosition() }
            .onSecondaryClick(item.file.absolutePath) { onLongPress(origin + it) }
            .pointerInput(item.file.absolutePath, isRenaming, onDoubleClick == null) {
                if (isRenaming) return@pointerInput
                detectTapGestures(
                    onTap = { onClick() },
                    onDoubleTap = onDoubleClick?.let { dbl -> { _: Offset -> dbl() } },
                    onLongPress = { offset -> onLongPress(origin + offset) }
                )
            }
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checks) {
            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                if (checksAlways || isHovered || isSelected) Win11Checkbox(isSelected, { onToggleCheck() }, p)
            }
            Spacer(Modifier.width(6.dp))
        }
        FileExplorerThumbnail(
            item = item,
            modifier = Modifier.size(mode.iconDp + 2.dp).clip(RoundedCornerShape(3.dp)),
            iconSize = mode.iconDp,
            thumbnails = !prefs.alwaysIcons
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            if (isRenaming) {
                InlineRenameField(
                    item = item, isDark = isDark, isGrid = false, modifier = Modifier.fillMaxWidth(),
                    onCommit = onCommitRename, onDraftChange = onDraftChange, onCancel = onCancelRename
                )
            } else {
                Text(
                    shown, color = p.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (underline) androidx.compose.ui.text.style.TextDecoration.Underline else null
                )
                when (mode) {
                    ExplorerViewMode.Tiles -> {
                        Text(ui(explorerTypeLabel(item)), color = p.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!item.isDirectory) Text(formatFileSize(item.size), color = p.textTertiary, fontSize = 11.5.sp, maxLines = 1)
                    }
                    ExplorerViewMode.Content -> {
                        Text(
                            "${ui("Date modified")}: $dateText" + if (!item.isDirectory) "   ${ui("Size")}: ${formatFileSize(item.size)}" else "",
                            color = p.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(ui(explorerTypeLabel(item)), color = p.textTertiary, fontSize = 11.5.sp, maxLines = 1)
                    }
                    else -> {}
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────
// All menus and dialogs — extracted composable
// ────────────────────────────────────────────────────────

@Composable
private fun ExplorerOverlays(
    state: FileExplorerState,
    prefs: ExplorerPrefs,
    volumes: List<ExplorerVolume>,
    isDark: Boolean,
    viewModel: LauncherViewModel?,
    context: android.content.Context,
    clipboardActive: Boolean,
    actions: ExplorerActions
) {
    // ── Item context menu ──
    state.contextMenuFile?.let { fileItem ->
        val isPartOfMultiSelection = fileItem.file.absolutePath in state.selectedFiles && state.selectedFiles.size > 1
        val targets: List<File> = if (isPartOfMultiSelection) state.selectedFiles.map { File(it) } else listOf(fileItem.file)
        val close = { state.contextMenuFile = null }
        val targetItems = state.files.filter { f -> targets.any { it.absolutePath == f.file.absolutePath } }
        val inArchive = ExplorerArchive.isVirtual(state.currentDir)
        Win11FileContextMenu(
            fileItem = fileItem,
            selectionCount = targets.size,
            selectionHasFolder = targetItems.any { it.isDirectory },
            offset = state.contextMenuOffset,
            isDark = isDark,
            onDismiss = { close() },
            onOpen = { close(); if (isPartOfMultiSelection) actions.openMany(targetItems) else actions.open(fileItem) },
            readOnly = inArchive,
            onExtractAll = if (!inArchive && !isPartOfMultiSelection && !fileItem.isDirectory && ExplorerArchive.isZipFile(fileItem.file)) ({
                close()
                actions.requestExtract(fileItem.file)
            }) else null,
            onOpenInNewTab = if (fileItem.isDirectory && !isPartOfMultiSelection) ({
                close()
                state.newTab(ExplorerLoc(fileItem.file, ExplorerPage.FOLDER))
            }) else null,
            onOpenWith = if (!fileItem.isDirectory && !isPartOfMultiSelection) ({
                close()
                viewModel?.openFileWithSystem(context, fileItem.file.absolutePath)
            }) else null,
            onCut = { actions.copy(targets, true); close() },
            onCopy = { actions.copy(targets, false); close() },
            onPaste = if (fileItem.isDirectory && !isPartOfMultiSelection && clipboardActive) ({
                actions.paste(fileItem.file)
                close()
            }) else null,
            onRename = { if (isPartOfMultiSelection) actions.beginBatchRename(targetItems) else actions.beginRename(fileItem) },
            onShare = { actions.share(targets); close() },
            onDelete = {
                state.deleteTargetsOverride = targets
                state.contextMenuFile = null
                state.showDeleteDialog = true
            },
            onCompress = { actions.compress(targets); close() },
            onCopyPath = { actions.copyPath(targets); close() },
            onCreateShortcut = {
                viewModel?.addDesktopShortcutFromFile(fileItem.file.absolutePath, fileItem.name)
                close()
            },
            // Placeholder: wire to your Quick access / Favorites store.
            onAddToFavorites = { actions.toast(ui(context, "Favorites will be connected to your Quick access")); close() },
            onProperties = {
                if (isPartOfMultiSelection) state.multiProperties = targetItems else state.propertiesTarget = fileItem
                close()
            }
        )
    }

    // ── Empty-space context menu ──
    if (state.showBackgroundContextMenu) {
        Win11BackgroundContextMenu(
            offset = state.contextMenuOffset,
            isDark = isDark,
            hasPaste = clipboardActive,
            viewMode = state.viewMode,
            readOnly = ExplorerArchive.isVirtual(state.currentDir),
            sortBy = state.sortBy,
            sortAscending = state.sortAscending,
            showHidden = prefs.showHidden,
            onDismiss = { state.showBackgroundContextMenu = false },
            onSetViewMode = { state.setView(it) },
            onSortChange = { by, asc -> state.sortBy = by; state.sortAscending = asc },
            onRefresh = { actions.reload() },
            onPaste = { actions.paste(state.currentDir) },
            onNewFolder = { actions.newFolder() },
            onNewTextFile = { actions.newTextFile() },
            onSelectAll = { state.selectedFiles = state.files.mapTo(linkedSetOf()) { it.file.absolutePath } },
            onToggleHidden = { prefs.toggle(PrefKey.SHOW_HIDDEN) },
            onProperties = { state.propertiesTarget = RealFileItem(state.currentDir) }
        )
    }

    // ── Tab context menu ──
    state.tabMenuIndex?.let { index ->
        Win11TabContextMenu(
            offset = state.tabMenuOffset,
            isDark = isDark,
            canCloseOthers = state.tabs.size > 1,
            canCloseRight = index < state.tabs.lastIndex,
            onDismiss = { state.tabMenuIndex = null },
            onClose = { state.closeTab(index) },
            onCloseOthers = { state.closeOtherTabs(index) },
            onCloseRight = { state.closeTabsToRight(index) }
        )
    }

    // ── Delete confirmation ──
    // Deletes the right-clicked item (or the whole multi-selection if it is part of one).
    val deleteTargets: List<File> =
        if (state.showDeleteDialog) state.deleteTargetsOverride ?: state.selectedFiles.map { File(it) } else emptyList()
    if (state.showDeleteDialog && deleteTargets.isNotEmpty()) {
        Win11DeleteDialog(
            targets = deleteTargets,
            // App Data lives on the private partition – there is no recycle bin there, so say so.
            permanent = deleteTargets.any { ExplorerVolumes.volumeOf(volumes, it)?.supportsRecycleBin == false || ExplorerArchive.isVirtual(it) },
            isDark = isDark,
            onConfirm = {
                actions.delete(deleteTargets)
                state.showDeleteDialog = false
                state.deleteTargetsOverride = null
            },
            onDismiss = { state.showDeleteDialog = false; state.deleteTargetsOverride = null }
        )
    }

    // ── Properties ──
    state.propertiesTarget?.let { target ->
        Win11PropertiesDialog(
            target = target,
            volumes = volumes,
            isDark = isDark,
            onDismiss = { state.propertiesTarget = null },
            onRename = { file, newName ->
                commitInlineRename(file, newName, context) { dest ->
                    io.github.norbertweb.bluebird.ui.components.ItemCustomization.migrate(context, file, dest)
                    io.github.norbertweb.bluebird.ui.components.StartPinnedItems.migrate(context, file, dest)
                    state.selectedFiles = state.selectedFiles.mapTo(linkedSetOf()) {
                        if (it == file.absolutePath) dest.absolutePath else it
                    }
                    actions.reload()
                }
            },
            onChangeOpensWith = { viewModel?.openFileWithSystem(context, target.file.absolutePath) },
            // The old Properties window still owns Change icon, shortcut options, etc.
            onAdvanced = {
                viewModel?.openWindow(LauncherScreen.PROPERTIES, mapOf("path" to target.file.absolutePath))
                state.propertiesTarget = null
            }
        )
    }
    // Reload after the Properties window applied a rename / icon change.
    LaunchedEffect(io.github.norbertweb.bluebird.ui.components.ItemPropertiesBus.version) {
        if (io.github.norbertweb.bluebird.ui.components.ItemPropertiesBus.version > 0) actions.reload()
    }

    // ── Folder Options ──
    if (state.showFolderOptions) {
        Win11FolderOptionsDialog(
            isDark = isDark,
            prefs = prefs,
            viewModeNow = state.viewMode,
            onDismiss = { state.showFolderOptions = false },
            // Windows: "Apply to Folders" makes this layout the default and forgets every per-folder choice.
            onApplyViewToFolders = { mode -> prefs.set(PrefKey.VIEW_MODE, mode.key); state.folderViews?.clear() },
            onResetFolders = {
                prefs.set(PrefKey.VIEW_MODE, ExplorerViewMode.Default.key)
                state.folderViews?.clear()
                state.viewMode = ExplorerViewMode.Default
            }
        )
    }

    // ── Several items' Properties ──
    state.multiProperties?.let { items ->
        Win11MultiPropertiesDialog(isDark = isDark, targets = items, volumes = volumes, onDismiss = { state.multiProperties = null })
    }

    // ── Extract All… ──
    state.extractZip?.let { zip ->
        Win11ExtractAllDialog(
            isDark = isDark,
            zipName = zip.name,
            initialDestination = File(zip.parentFile, zip.nameWithoutExtension).absolutePath,
            volumes = volumes,
            onExtract = { dest, show -> state.extractZip = null; actions.runExtract(zip, dest, show) },
            onDismiss = { state.extractZip = null }
        )
    }
}


// ────────────────────────────────────────────────────────
// Inline Rename Commit — shared by ListFileItem/GridFileItem's inline text field
// ────────────────────────────────────────────────────────

/**
 * Validates and applies a rename typed into an inline text field, matching the
 * same rules the old Rename dialog enforced (no blank/"."/".."/path separators,
 * no clobbering an existing different file). Returns true on success so the
 * caller can drop out of edit mode; on failure it toasts and stays in edit mode,
 * exactly like Windows 11 Explorer keeps the field open and re-selects the text
 * on an invalid name instead of silently closing.
 */
private fun commitInlineRename(
    target: File,
    newName: String,
    context: android.content.Context,
    onSuccess: (File) -> Unit
): Boolean {
    val cleanName = newName.trim()
    if (cleanName == target.name) {
        onSuccess(target)
        return true
    }
    if (cleanName.isBlank() || cleanName == "." || cleanName == ".." ||
        cleanName.contains('/') || cleanName.contains('\\') || cleanName.any { it.code < 32 }) {
        io.github.norbertweb.bluebird.i18n.Toast.makeText(context, ui(context, "Invalid file name"), io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT).show()
        return false
    }
    val dest = File(target.parentFile, cleanName)
    if (dest.exists() && !dest.absolutePath.equals(target.absolutePath, ignoreCase = true)) {
        io.github.norbertweb.bluebird.i18n.Toast.makeText(context, ui(context, "A file with that name already exists"), io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT).show()
        return false
    }
    if (!target.renameTo(dest)) {
        io.github.norbertweb.bluebird.i18n.Toast.makeText(context, ui(context, "Rename failed"), io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT).show()
        return false
    }
    onSuccess(dest)
    return true
}

// ────────────────────────────────────────────────────────
// File Opening Logic
// ────────────────────────────────────────────────────────

private fun openFileFromExplorer(
    item: RealFileItem,
    context: android.content.Context,
    viewModel: LauncherViewModel?
) {
    if (item.isDirectory) return

    if (item.file.extension.equals("exe", ignoreCase = true) && viewModel != null) {
        val descriptor = BluebirdExecutable.read(item.file)
        if (descriptor != null) {
            val root = runCatching { BluebirdExecutable.resolveSourceRoot(item.file, descriptor) }.getOrNull()
            val entry = runCatching { BluebirdExecutable.resolveEntry(item.file, descriptor) }.getOrNull()
            if (root != null && entry != null &&
                (entry.path == root.path || entry.path.startsWith(root.path + File.separator)) &&
                entry.isFile
            ) {
                val iconFile = BluebirdExecutable.resolveIcon(item.file, descriptor)
                viewModel.openWindow(
                    screen = LauncherScreen.WEB_APP_VIEWER,
                    extras = mapOf(
                        "bpkAppId" to descriptor.appId,
                        "bpkAppName" to descriptor.name,
                        "bpkAppLocalDir" to root.absolutePath,
                        "bpkAppEntry" to entry.relativeTo(root).path
                    ),
                    customIconPath = iconFile.takeIf { it.isFile }?.absolutePath
                )
                return
            }
        }
    }

    if (item.file.extension.equals("bpk", ignoreCase = true) && viewModel != null) {
        val packageIcon = BpkPackageIcon.decode(item.file)
        val iconCache = File(context.cacheDir, "bluebird/bpk-icons")
        val packageIconFile = BpkPackageIcon.cache(item.file, iconCache)
        viewModel.openWindow(
            screen = LauncherScreen.PROGRAM_MANAGER,
            extras = buildMap {
                put("bpkPath", item.file.absolutePath)
                put("windowTitle", "Install ${item.file.nameWithoutExtension}")
            },
            customIconPath = packageIconFile?.absolutePath
        )
        return
    }

    if (viewModel?.openFileInternally(context, item.file.absolutePath) == true) return

    // Unsupported formats still get normal Android handling.
    viewModel?.openFileWithSystem(context, item.file.absolutePath) ?: run {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", item.file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, getMimeType(item.file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, ui(context, "Open with")))
        } catch (_: Exception) {
            io.github.norbertweb.bluebird.i18n.Toast.makeText(context, context.getString(R.string.no_app_can_open, item.name), io.github.norbertweb.bluebird.i18n.Toast.LENGTH_SHORT).show()
        }
    }
}

// ────────────────────────────────────────────────────────
// List & Grid Items
// ────────────────────────────────────────────────────────


// Ask Android's media provider for small video thumbnails. Bluebird never persists
// video frames or copies video files into app storage.
private suspend fun loadExplorerVideoThumbnail(context: android.content.Context, file: File): Bitmap? {
    if (!file.isFile || file.length() <= 0L || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
    return try {
        val uri = context.contentResolver.query(
            android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            arrayOf(android.provider.MediaStore.Video.Media._ID),
            "${android.provider.MediaStore.Video.Media.DATA} = ?",
            arrayOf(file.absolutePath),
            null
        )?.use { c ->
            if (c.moveToFirst()) {
                android.content.ContentUris.withAppendedId(
                    android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    c.getLong(0)
                )
            } else null
        } ?: return null
        context.contentResolver.loadThumbnail(uri, android.util.Size(160, 90), null)
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun FileExplorerThumbnail(
    item: RealFileItem,
    modifier: Modifier,
    iconSize: Dp,
    /** Folder Options → "Always show icons, never thumbnails" turns this off. */
    thumbnails: Boolean = true
) {
    val context = LocalContext.current
    val extension = item.extension
    val isImage = thumbnails && !item.isDirectory && extension in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
    val isVideo = thumbnails && !item.isDirectory && extension in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")
    val needsPackageIcon = !item.isDirectory && extension in setOf("exe", "bpk")

    // Custom package artwork is now loaded only for visible Explorer tiles. This keeps
    // opening a directory with hundreds/thousands of files responsive.
    val lazyPackageIcon by produceState<Bitmap?>(
        initialValue = item.iconBitmap,
        item.file.absolutePath,
        item.lastModified,
        item.size,
        needsPackageIcon
    ) {
        if (!needsPackageIcon || value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            when (extension) {
                "exe" -> runCatching {
                    BluebirdExecutable.read(item.file)?.let { descriptor ->
                        BluebirdExecutable.resolveIcon(item.file, descriptor)
                            .takeIf { it.isFile }
                            ?.let { BitmapFactory.decodeFile(it.absolutePath) }
                    }
                }.getOrNull()
                "bpk" -> runCatching { BpkPackageIcon.decode(item.file) }.getOrNull()
                else -> null
            }
        }
    }
    // Custom icon (Properties → Change Icon), or — for shortcuts — the icon the shortcut shows on
    // the desktop, so Explorer sees exactly the same icon and name.
    val customVersion = io.github.norbertweb.bluebird.ui.components.ItemCustomization.version
    val customIcon by produceState<Bitmap?>(null, item.file.absolutePath, item.lastModified, customVersion) {
        value = withContext(Dispatchers.IO) {
            io.github.norbertweb.bluebird.ui.components.ItemCustomization.loadIcon(context, item.file)
                ?: if (!item.isDirectory && extension == "desktop")
                    runCatching { io.github.norbertweb.bluebird.ui.components.loadDesktopFileInfo(item.file, context)?.iconBitmap }.getOrNull()
                else null
        }
    }
    val videoThumbnail by produceState<Bitmap?>(
        initialValue = null,
        item.file.absolutePath,
        item.lastModified,
        item.size,
        isVideo
    ) {
        if (!isVideo) return@produceState
        value = withContext(Dispatchers.IO) { loadExplorerVideoThumbnail(context, item.file) }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            customIcon != null -> {
                Image(
                    bitmap = customIcon!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(iconSize),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
            }
            isImage -> {
                // Coil handles decoding/downsampling off the UI thread. This is a
                // thumbnail only; Explorer never renders the file itself.
                coil.compose.AsyncImage(
                    model = item.file,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            isVideo && videoThumbnail != null -> {
                androidx.compose.foundation.Image(
                    bitmap = videoThumbnail!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.size(iconSize.coerceAtMost(28.dp))
                ) {
                    Icon(FluentIcons.Filled.Play, null, tint = Color.White, modifier = Modifier.padding(4.dp))
                }
            }
            lazyPackageIcon != null -> {
                Image(
                    bitmap = lazyPackageIcon!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(iconSize).clip(RoundedCornerShape(6.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            else -> {
                PngIcon(res = fileIconRes(item.isDirectory, item.extension), modifier = Modifier.size(iconSize))
            }
        }
    }
}

// ────────────────────────────────────────────────────────
// Inline Rename Field — the actual "type over the name in place" editor,
// matching Windows 11 Explorer: the base name is pre-selected (not the
// extension), Enter/Done and normal focus loss commit, Escape cancels, and
// invalid names keep the field open with the text re-selected.
// ────────────────────────────────────────────────────────
@Composable
private fun InlineRenameField(
    item: RealFileItem,
    isDark: Boolean,
    isGrid: Boolean,
    modifier: Modifier = Modifier,
    onCommit: (String) -> Boolean,
    onDraftChange: (String) -> Unit = {},
    onCancel: () -> Unit
) {
    val dotIndex = item.name.lastIndexOf('.')
    val baseNameEnd = if (!item.isDirectory && dotIndex > 0) dotIndex else item.name.length
    var value by remember(item.file.absolutePath) {
        mutableStateOf(
            androidx.compose.ui.text.input.TextFieldValue(
                text = item.name,
                selection = androidx.compose.ui.text.TextRange(0, baseNameEnd)
            )
        )
    }
    val focusRequester = remember { FocusRequester() }
    var hadFocus by remember { mutableStateOf(false) }
    var commitInProgress by remember { mutableStateOf(false) }
    var cancelInProgress by remember { mutableStateOf(false) }

    LaunchedEffect(item.file.absolutePath) {
        onDraftChange(item.name)
        // Wait one frame so the BasicTextField's focus node is attached before asking for focus.
        // Requesting focus on a node that is mid-attach/detach (list scrolled, item recomposed,
        // window closed) threw "visitAncestors called on an unattached node".
        androidx.compose.runtime.withFrameNanos { }
        runCatching { focusRequester.requestFocus() }
    }

    val wp = Win11Palettes.of(isDark)
    val accent = wp.accent
    val fieldBg = wp.fieldBg
    val textColor = wp.textPrimary

    fun commit() {
        if (commitInProgress) return
        commitInProgress = true
        val succeeded = onCommit(value.text)
        if (!succeeded) {
            commitInProgress = false
            // Keep edit mode open and focus the field again on invalid/duplicate names.
            value = value.copy(selection = androidx.compose.ui.text.TextRange(0, value.text.length))
            runCatching { focusRequester.requestFocus() }
        }
    }

    BasicTextField(
        value = value,
        onValueChange = {
            value = it
            onDraftChange(it.text)
        },
        singleLine = true,
        textStyle = TextStyle(fontFamily = io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily.current,
            color = textColor,
            fontSize = if (isGrid) 12.sp else 13.sp,
            fontWeight = FontWeight.Normal,
            textAlign = if (isGrid) TextAlign.Center else TextAlign.Start
        ),
        cursorBrush = SolidColor(accent),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
        modifier = modifier
            .background(fieldBg, RoundedCornerShape(4.dp))
            .border(1.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    hadFocus = true
                } else if (hadFocus && !commitInProgress && !cancelInProgress) {
                    // Moving focus away is a commit, not a cancellation.
                    commit()
                }
            }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.Enter, Key.NumPadEnter -> { commit(); true }
                    Key.Escape -> { cancelInProgress = true; onCancel(); true }
                    else -> false
                }
            }
    )
}
