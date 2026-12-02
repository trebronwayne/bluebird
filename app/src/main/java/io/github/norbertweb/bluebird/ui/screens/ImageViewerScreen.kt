package io.github.norbertweb.bluebird.ui.screens

import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.i18n.pluralText
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.WallpaperTarget
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Bluebird Photos — Windows 11 Photos (WinUI 3 / Fluent 2) look and navigation.
 *
 * IMPORTANT FOR BLUEBIRD DESKTOP + FILE EXPLORER:
 * Pass either:
 *   - a content Uri string: "content://..."
 *   - an absolute image path when available
 * into initialPath.
 *
 *   ImageViewerScreen(isDark, initialPath = uri.toString())
 *   ImageViewerScreen(isDark, initialPath = file.absolutePath)
 *
 * Layout follows the WinUI NavigationView breakpoints, measured on the width of
 * this window (so it also reacts when a Bluebird floating window is resized):
 *   >= 1008dp  Expanded : full navigation pane (256dp), hamburger collapses it
 *   >=  641dp  Compact  : 48dp icon rail, hamburger opens the pane as an overlay
 *   <   641dp  Minimal  : no rail, hamburger in the title bar opens the overlay pane
 */

// -----------------------------------------------------------------------------
// Windows 11 design tokens (WinUI 3 dark + light)
// -----------------------------------------------------------------------------

@Immutable
private class WinPalette(
    val mica: Color,              // window / title bar / navigation pane
    val layer: Color,             // content layer on top of mica
    val layerStroke: Color,
    val card: Color,
    val cardStroke: Color,
    val flyout: Color,            // menus, toasts, floating toolbars, overlay pane
    val flyoutStroke: Color,
    val dialog: Color,
    val dialogCommandArea: Color,
    val dialogStroke: Color,
    val viewer: Color,            // photo viewer backdrop
    val side: Color,              // viewer info pane
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val controlFill: Color,
    val controlFillPressed: Color,
    val controlStroke: Color,
    val controlStrongStroke: Color,
    val inputFocusedFill: Color,
    val subtlePressed: Color,
    val subtleSelected: Color,
    val divider: Color,
    val critical: Color,
    val scrim: Color,
    val placeholder: Color
)

private val DarkPalette = WinPalette(
    mica = Color(0xFF202020),
    layer = Color(0xFF282828),
    layerStroke = Color(0x19000000),
    card = Color(0x0DFFFFFF),
    cardStroke = Color(0x19000000),
    flyout = Color(0xFF2C2C2C),
    flyoutStroke = Color(0xFF3D3D3D),
    dialog = Color(0xFF202020),
    dialogCommandArea = Color(0xFF1C1C1C),
    dialogStroke = Color(0x66757575),
    viewer = Color(0xFF1C1C1C),
    side = Color(0xFF282828),
    text = Color(0xFFFFFFFF),
    textSecondary = Color(0xC5FFFFFF),
    textTertiary = Color(0x87FFFFFF),
    accent = Color(0xFF60CDFF),
    accentPressed = Color(0xCC60CDFF),
    onAccent = Color(0xFF000000),
    controlFill = Color(0x0FFFFFFF),
    controlFillPressed = Color(0x08FFFFFF),
    controlStroke = Color(0x12FFFFFF),
    controlStrongStroke = Color(0x9BFFFFFF),
    inputFocusedFill = Color(0xFF1F1F1F),
    subtlePressed = Color(0x0AFFFFFF),
    subtleSelected = Color(0x0FFFFFFF),
    divider = Color(0x15FFFFFF),
    critical = Color(0xFFFF99A4),
    scrim = Color(0x4D000000),
    placeholder = Color(0xFF2F2F2F)
)

private val LightPalette = WinPalette(
    mica = Color(0xFFF3F3F3),
    layer = Color(0xFFF9F9F9),
    layerStroke = Color(0x0F000000),
    card = Color(0xB3FFFFFF),
    cardStroke = Color(0x0F000000),
    flyout = Color(0xFFFCFCFC),
    flyoutStroke = Color(0xFFE5E5E5),
    dialog = Color(0xFFF9F9F9),
    dialogCommandArea = Color(0xFFF3F3F3),
    dialogStroke = Color(0x66757575),
    viewer = Color(0xFFF3F3F3),
    side = Color(0xFFF9F9F9),
    text = Color(0xE4000000),
    textSecondary = Color(0x9E000000),
    textTertiary = Color(0x72000000),
    accent = Color(0xFF0067C0),
    accentPressed = Color(0xCC0067C0),
    onAccent = Color(0xFFFFFFFF),
    controlFill = Color(0xB3FFFFFF),
    controlFillPressed = Color(0x80F9F9F9),
    controlStroke = Color(0x0F000000),
    controlStrongStroke = Color(0x72000000),
    inputFocusedFill = Color(0xFFFFFFFF),
    subtlePressed = Color(0x06000000),
    subtleSelected = Color(0x09000000),
    divider = Color(0x0F000000),
    critical = Color(0xFFC42B1C),
    scrim = Color(0x4D000000),
    placeholder = Color(0xFFE6E6E6)
)

private fun win(isDark: Boolean): WinPalette = if (isDark) DarkPalette else LightPalette

// Windows 11 type ramp (Segoe UI Variable sizes; the font itself is Bluebird's own family)
private object WinType {
    val Caption = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val Body = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
    val BodyStrong = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val Subtitle = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
    val Title = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
}

private fun winIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

// Glyphs that FluentIcon doesn't expose yet (24dp viewport, tinted at draw time)
private object WinIcons {
    val Menu by lazy { winIcon("Menu", "M3,18h18v-2H3v2zM3,13h18v-2H3v2zM3,6v2h18V6H3z") }
    val Folder by lazy {
        winIcon(
            "Folder",
            "M10,4H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2h-8l-2,-2z"
        )
    }
    val ChevronDown by lazy { winIcon("ChevronDown", "M16.59,8.59L12,13.17 7.41,8.59 6,10l6,6 6,-6z") }
    val ChevronUp by lazy { winIcon("ChevronUp", "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6 -6,6z") }
    val Filter by lazy { winIcon("Filter", "M10,18h4v-2h-4v2zM3,6v2h18V6H3zM6,13h12v-2H6v2z") }
    val Fullscreen by lazy {
        winIcon(
            "Fullscreen",
            "M7,14H5v5h5v-2H7v-3zM5,10h2V7h3V5H5v5zM17,17h-3v2h5v-5h-2v3zM14,5v2h3v3h2V5h-5z"
        )
    }
    val More by lazy {
        winIcon(
            "More",
            "M6,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM18,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM12,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2z"
        )
    }
    val Add by lazy { winIcon("Add", "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z") }
    val Remove by lazy { winIcon("Remove", "M19,13H5v-2h14v2z") }
    val Edit by lazy {
        winIcon(
            "Edit",
            "M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z"
        )
    }
    val Select by lazy {
        winIcon(
            "Select",
            "M22,5.18L10.59,16.6l-4.24,-4.24 1.41,-1.41 2.83,2.83 10,-10L22,5.18zM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8c1.57,0 3.04,0.46 4.28,1.25l1.45,-1.45C16.1,2.67 14.13,2 12,2 6.48,2 2,6.48 2,12s4.48,10 10,10c1.73,0 3.36,-0.44 4.78,-1.22l-1.5,-1.5c-1,0.46 -2.11,0.72 -3.28,0.72z"
        )
    }
}

// -----------------------------------------------------------------------------
// Models
// -----------------------------------------------------------------------------

data class PhotoItem(
    val uri: Uri,
    val file: java.io.File?,
    val name: String,
    val extension: String,
    val sizeBytes: Long = 0L,
    val lastModified: Long = 0L,
    val relativePath: String = "",
    val aspect: Float = 1f
) {
    val key: String get() = uri.toString()
    val parentKey: String get() = relativePath.trimEnd('/')
    val displayPath: String
        get() = file?.parent
            ?: relativePath.trimEnd('/').ifBlank { "Device storage" }
}

private val PhotoItem.safeAspect: Float get() = aspect.coerceIn(0.5f, 2.2f)

data class PhotoAlbum(
    val name: String,
    val key: String,
    val coverUri: Uri?,
    val count: Int
)

private enum class PhotoView {
    BROWSE,
    VIEWER
}

private enum class PaneMode {
    EXPANDED,
    COMPACT,
    MINIMAL
}

private fun paneModeFor(width: Dp): PaneMode = when {
    width >= 1008.dp -> PaneMode.EXPANDED
    width >= 641.dp -> PaneMode.COMPACT
    else -> PaneMode.MINIMAL
}

private enum class GridSize {
    SMALL,
    MEDIUM,
    LARGE
}

private enum class PhotoSort {
    DATE_NEW,
    DATE_OLD,
    NAME,
    SIZE
}

private enum class PhotoFilter {
    ALL,
    FAVORITES
}

private val PHOTO_EXTS = setOf(
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "tif", "tiff", "avif"
)

private fun formatSize(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1_048_576L -> "%.1f KB".format(Locale.getDefault(), bytes / 1024f)
    bytes < 1_073_741_824L -> "%.1f MB".format(Locale.getDefault(), bytes / 1_048_576f)
    else -> "%.2f GB".format(Locale.getDefault(), bytes / 1_073_741_824f)
}

private fun formatDate(ms: Long): String =
    if (ms <= 0L) "Unknown date"
    else SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.getDefault()).format(Date(ms))

private fun formatMonth(ms: Long): String =
    if (ms <= 0L) "Undated"
    else SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(ms))

private fun formatLongDate(ms: Long): String =
    if (ms <= 0L) "Undated"
    else SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(ms))

// -----------------------------------------------------------------------------
// State
// -----------------------------------------------------------------------------

private class PhotosState {
    var allPhotos by mutableStateOf(emptyList<PhotoItem>())
    var albums by mutableStateOf(emptyList<PhotoAlbum>())
    var favorites by mutableStateOf(emptySet<String>())
    var selected by mutableStateOf(emptySet<String>())

    var loading by mutableStateOf(false)
    var loaded by mutableStateOf(false)

    var view by mutableStateOf(PhotoView.BROWSE)
    var activeAlbum by mutableStateOf<PhotoAlbum?>(null)
    var viewerIndex by mutableStateOf(0)

    var searchQuery by mutableStateOf("")
    var filter by mutableStateOf(PhotoFilter.ALL)
    var sort by mutableStateOf(PhotoSort.DATE_NEW)
    var gridSize by mutableStateOf(GridSize.MEDIUM)

    var selectionMode by mutableStateOf(false)
    var showInfo by mutableStateOf(false)
    var controlsVisible by mutableStateOf(true)
    var pendingDelete by mutableStateOf(emptySet<String>())
    var message by mutableStateOf<String?>(null)

    // Navigation shell
    var paneOpen by mutableStateOf(true)
    var overlayPaneOpen by mutableStateOf(false)
    var foldersExpanded by mutableStateOf(true)
    var highlightsVisible by mutableStateOf(true)

    val isSearching: Boolean get() = searchQuery.isNotBlank()

    fun toggleFavorite(key: String) {
        favorites = if (key in favorites) favorites - key else favorites + key
    }

    fun toggleSelection(key: String) {
        selected = if (key in selected) selected - key else selected + key
        if (selected.isEmpty()) selectionMode = false
    }

    fun clearSelection() {
        selected = emptySet()
        selectionMode = false
    }

    fun showAll() {
        activeAlbum = null
        filter = PhotoFilter.ALL
        searchQuery = ""
        clearSelection()
    }

    fun showFavorites() {
        activeAlbum = null
        filter = PhotoFilter.FAVORITES
        searchQuery = ""
        clearSelection()
    }

    fun showAlbum(album: PhotoAlbum) {
        activeAlbum = album
        filter = PhotoFilter.ALL
        searchQuery = ""
        clearSelection()
    }

    val displayed: List<PhotoItem> by derivedStateOf {
        val albumKey = activeAlbum?.key
        val query = searchQuery.trim()

        val filtered = allPhotos.asSequence()
            .filter { albumKey == null || it.parentKey == albumKey }
            .filter { filter == PhotoFilter.ALL || it.key in favorites }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            .toList()

        when (sort) {
            PhotoSort.DATE_NEW -> filtered.sortedByDescending { it.lastModified }
            PhotoSort.DATE_OLD -> filtered.sortedBy { it.lastModified }
            PhotoSort.NAME -> filtered.sortedBy { it.name.lowercase(Locale.getDefault()) }
            PhotoSort.SIZE -> filtered.sortedByDescending { it.sizeBytes }
        }
    }
}

private fun hasImageAccess(context: Context): Boolean {
    return when {
        Build.VERSION.SDK_INT >= 34 -> {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
                ) == PackageManager.PERMISSION_GRANTED
        }

        Build.VERSION.SDK_INT >= 33 -> {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        }

        else -> {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}

// -----------------------------------------------------------------------------
// Permission gate — images only
// -----------------------------------------------------------------------------

@Composable
private fun PhotoPermissionGate(
    isDark: Boolean,
    onGranted: () -> Unit
) {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(hasImageAccess(context)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = hasImageAccess(context)
        if (granted) onGranted()
    }

    fun requestAccess() {
        when {
            Build.VERSION.SDK_INT >= 34 -> launcher.launch(
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
                )
            )

            Build.VERSION.SDK_INT >= 33 -> launcher.launch(
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
            )

            else -> launcher.launch(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            )
        }
    }

    LaunchedEffect(Unit) {
        if (!granted) requestAccess()
    }

    val p = win(isDark)
    val shape = RoundedCornerShape(8.dp)

    Box(
        Modifier
            .fillMaxSize()
            .background(p.mica),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(p.layer)
                .border(1.dp, p.dialogStroke, shape)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bluebird_photos),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(48.dp)
            )

            WinText(
                stringResource(R.string.let_bluebird_photos_access_your),
                WinType.Subtitle,
                p.text,
                textAlign = TextAlign.Center
            )

            WinText(
                stringResource(R.string.bluebird_only_needs_image_access_on),
                WinType.Body,
                p.textSecondary,
                textAlign = TextAlign.Center
            )

            WinButton(
                text = stringResource(R.string.photos_choose_pictures),
                isDark = isDark,
                accent = true,
                onClick = { requestAccess() }
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Entry point
// -----------------------------------------------------------------------------

@Composable
fun ImageViewerScreen(
    isDark: Boolean,
    initialPath: String = "",
    viewModel: LauncherViewModel? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { PhotosState() }

    var hasAccess by remember { mutableStateOf(hasImageAccess(context)) }

    if (!hasAccess) {
        PhotoPermissionGate(isDark = isDark) {
            hasAccess = true
        }
        return
    }

    val p = win(isDark)

    suspend fun loadPhotos() {
        state.loading = true

        val photos = withContext(Dispatchers.IO) {
            // RELATIVE_PATH only exists on API 29+. Asking for it on API 26-28 (our minSdk is 26)
            // made the whole query fail with "no such column: relative_path" and crashed the app.
            val baseProjection = buildList {
                add(MediaStore.MediaColumns._ID)
                add(MediaStore.MediaColumns.DISPLAY_NAME)
                add(MediaStore.MediaColumns.SIZE)
                add(MediaStore.MediaColumns.DATE_MODIFIED)
                add(MediaStore.MediaColumns.WIDTH)
                add(MediaStore.MediaColumns.HEIGHT)
                add(MediaStore.Images.Media.ORIENTATION)
                if (Build.VERSION.SDK_INT >= 29) add(MediaStore.MediaColumns.RELATIVE_PATH)
                add(MediaStore.MediaColumns.MIME_TYPE)
            }.toTypedArray()

            val projection = if (initialPath.isNotBlank()) {
                baseProjection + MediaStore.MediaColumns.DATA
            } else {
                baseProjection
            }

            val collection =
                if (Build.VERSION.SDK_INT >= 29) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }

            val found = LinkedHashMap<String, PhotoItem>()

            // A vendor MediaProvider can still reject the query (missing column, revoked
            // permission). Treat that as "no photos" instead of crashing the launcher.
            val photoCursor = try {
                context.contentResolver.query(
                    collection,
                    projection,
                    null,
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )
            } catch (_: android.database.sqlite.SQLiteException) {
                null
            } catch (_: SecurityException) {
                null
            }
            photoCursor?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                val widthCol = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                val orientationCol = cursor.getColumnIndex(MediaStore.Images.Media.ORIENTATION)
                val relativeCol = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)

                while (cursor.moveToNext()) {
                    if (idCol < 0) continue

                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    val filename = if (nameCol >= 0) {
                        cursor.getString(nameCol).orEmpty()
                    } else {
                        "Image"
                    }

                    val extension = filename.substringAfterLast('.', "").lowercase()
                    if (extension !in PHOTO_EXTS) continue

                    val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) {
                        cursor.getLong(sizeCol)
                    } else {
                        0L
                    }

                    val modified = if (dateCol >= 0 && !cursor.isNull(dateCol)) {
                        cursor.getLong(dateCol) * 1000L
                    } else {
                        0L
                    }

                    val w = if (widthCol >= 0 && !cursor.isNull(widthCol)) cursor.getInt(widthCol) else 0
                    val h = if (heightCol >= 0 && !cursor.isNull(heightCol)) cursor.getInt(heightCol) else 0
                    val orientation =
                        if (orientationCol >= 0 && !cursor.isNull(orientationCol)) cursor.getInt(orientationCol) else 0
                    val aspect = when {
                        w <= 0 || h <= 0 -> 1f
                        orientation == 90 || orientation == 270 -> h.toFloat() / w.toFloat()
                        else -> w.toFloat() / h.toFloat()
                    }

                    val relativePath =
                        if (relativeCol >= 0) cursor.getString(relativeCol).orEmpty() else ""

                    val absolutePath =
                        if (dataCol >= 0 && !cursor.isNull(dataCol)) cursor.getString(dataCol) else null

                    found[uri.toString()] = PhotoItem(
                        uri = uri,
                        file = absolutePath?.let { java.io.File(it) },
                        name = filename.substringBeforeLast('.', filename),
                        extension = extension,
                        sizeBytes = size,
                        lastModified = modified,
                        relativePath = relativePath,
                        aspect = aspect
                    )
                }
            }

            found.values.sortedByDescending { it.lastModified }
        }

        state.allPhotos = photos
        state.albums = rebuildAlbums(photos)
        state.loading = false
        state.loaded = true

        val directIndex = findInitialPhotoIndex(
            context = context,
            photos = state.allPhotos,
            initialPath = initialPath
        )

        if (directIndex >= 0) {
            state.activeAlbum = null
            state.searchQuery = ""
            state.filter = PhotoFilter.ALL
            state.viewerIndex = directIndex
            state.view = PhotoView.VIEWER
            state.controlsVisible = true
        }
    }

    // Keyed on initialPath rather than Unit: when this same window instance
    // gets reused for a different photo (WindowManager keeps one Image Viewer
    // window and swaps its extras instead of opening a new window), this needs
    // to re-run and jump to the new photo — not just load once and sit still.
    LaunchedEffect(initialPath) {
        loadPhotos()
    }

    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(2200)
            state.message = null
        }
    }

    fun performDelete() {
        val keys = state.pendingDelete
        val removed = HashSet<String>()

        keys.forEach { key ->
            val photo = state.allPhotos.firstOrNull { it.key == key }
            if (photo != null && deletePhoto(context, viewModel, photo)) removed += key
        }

        state.pendingDelete = emptySet()
        state.clearSelection()

        if (removed.isEmpty()) {
            state.message = "Couldn't delete"
            return
        }

        state.allPhotos = state.allPhotos.filterNot { it.key in removed }
        state.albums = rebuildAlbums(state.allPhotos)
        state.favorites = state.favorites - removed

        val album = state.activeAlbum
        if (album != null && state.albums.none { it.key == album.key }) {
            state.activeAlbum = null
        }

        if (state.view == PhotoView.VIEWER) {
            val remaining = state.displayed
            if (remaining.isEmpty()) {
                state.showInfo = false
                state.view = PhotoView.BROWSE
            } else {
                state.viewerIndex = state.viewerIndex.coerceAtMost(remaining.lastIndex)
            }
        }

        state.message = "Deleted"
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (state.view == PhotoView.VIEWER) p.viewer else p.mica)
    ) {
        when (state.view) {
            PhotoView.BROWSE -> PhotosShell(
                state = state,
                isDark = isDark,
                context = context,
                onOpenPhoto = { index ->
                    state.viewerIndex = index
                    state.view = PhotoView.VIEWER
                    state.controlsVisible = true
                },
                onRescan = { scope.launch { loadPhotos() } }
            )

            PhotoView.VIEWER -> PhotoViewer(
                state = state,
                isDark = isDark,
                context = context,
                viewModel = viewModel,
                onBack = {
                    state.showInfo = false
                    state.view = PhotoView.BROWSE
                    state.controlsVisible = true
                }
            )
        }

        state.message?.let { msg ->
            val toastShape = RoundedCornerShape(8.dp)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (state.view == PhotoView.VIEWER) 112.dp else 16.dp
                    )
                    .shadow(8.dp, toastShape)
                    .clip(toastShape)
                    .background(p.flyout)
                    .border(1.dp, p.flyoutStroke, toastShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                WinText(ui(msg), WinType.Body, p.text)
            }
        }

        if (state.pendingDelete.isNotEmpty()) {
            WinContentDialog(
                isDark = isDark,
                title = pluralText(R.plurals.plural_delete_photos, state.pendingDelete.size),
                body = stringResource(R.string.the_selected_photos_will_be_removed),
                primaryText = stringResource(R.string.common_delete),
                secondaryText = stringResource(R.string.common_cancel),
                onPrimary = { performDelete() },
                onDismiss = { state.pendingDelete = emptySet() }
            )
        }
    }
}

private fun findInitialPhotoIndex(
    context: Context,
    photos: List<PhotoItem>,
    initialPath: String
): Int {
    if (initialPath.isBlank()) return -1

    val normalized = initialPath.trim()

    val direct = photos.indexOfFirst { photo ->
        photo.uri.toString() == normalized ||
            photo.file?.absolutePath == normalized
    }

    if (direct >= 0) return direct

    val maybeUri = runCatching { Uri.parse(normalized) }.getOrNull()
    if (maybeUri != null && maybeUri.scheme == "content") {
        val name = runCatching {
            context.contentResolver.query(
                maybeUri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()

        if (!name.isNullOrBlank()) {
            val byName = photos.indexOfFirst {
                it.name.equals(name.substringBeforeLast('.', name), ignoreCase = true)
            }
            if (byName >= 0) return byName
        }
    }

    val filename = normalized.substringAfterLast('/').substringAfterLast('\\')
    if (filename.isNotBlank()) {
        return photos.indexOfFirst {
            "${it.name}.${it.extension}".equals(filename, ignoreCase = true)
        }
    }

    return -1
}

// -----------------------------------------------------------------------------
// Fluent primitives
// -----------------------------------------------------------------------------

@Composable
private fun WinText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = style.copy(fontFamily = LocalBluebirdFontFamily.current),
        maxLines = maxLines,
        overflow = overflow,
        textAlign = textAlign
    )
}

/** WinUI "subtle" button behaviour: transparent, fills on press / when selected, no ripple. */
@Composable
private fun Modifier.subtleClickable(
    isDark: Boolean,
    shape: Shape = RoundedCornerShape(4.dp),
    selected: Boolean = false,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val p = win(isDark)
    return this
        .clip(shape)
        .background(
            when {
                pressed -> p.subtlePressed
                selected -> p.subtleSelected
                else -> Color.Transparent
            }
        )
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

@Composable
private fun WinIconButton(
    icon: ImageVector,
    contentDescription: String?,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = win(isDark).text,
    size: Dp = 36.dp,
    iconSize: Dp = 16.dp
) {
    Box(
        modifier
            .size(size)
            .subtleClickable(isDark, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun WinButton(
    text: String?,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val p = win(isDark)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)

    val fill = when {
        accent -> if (pressed) p.accentPressed else p.accent
        pressed -> p.controlFillPressed
        else -> p.controlFill
    }
    val content = when {
        accent -> p.onAccent
        pressed -> p.textSecondary
        else -> p.text
    }

    Row(
        modifier
            .heightIn(min = 32.dp)
            .clip(shape)
            .background(fill)
            .then(if (accent) Modifier else Modifier.border(1.dp, p.controlStroke, shape))
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = if (text == null) 8.dp else 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(16.dp))
        }
        if (text != null) {
            WinText(text, WinType.Body, content, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** WinUI ComboBox look (used for "Sort by"). */
@Composable
private fun WinComboBox(
    label: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = win(isDark)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(4.dp)

    Row(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(if (pressed) p.controlFillPressed else p.controlFill)
            .border(1.dp, p.controlStroke, shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(start = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WinText(label, WinType.Body, p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(WinIcons.ChevronDown, null, tint = p.textSecondary, modifier = Modifier.size(12.dp))
    }
}

/** Menu flyout (Win11 context-menu look). Call inside a Box that wraps the anchor. */
@Composable
private fun WinFlyout(
    expanded: Boolean,
    onDismiss: () -> Unit,
    isDark: Boolean,
    alignEnd: Boolean = false,
    anchorHeight: Dp = 32.dp,
    minWidth: Dp = 176.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return

    val p = win(isDark)
    val density = LocalDensity.current
    val shape = RoundedCornerShape(8.dp)
    val yOffset = with(density) { (anchorHeight + 4.dp).roundToPx() }

    Popup(
        alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
        offset = IntOffset(0, yOffset),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            Modifier
                .padding(bottom = 12.dp, start = 8.dp, end = 8.dp)
                .widthIn(min = minWidth, max = 280.dp)
                .shadow(16.dp, shape)
                .clip(shape)
                .background(p.flyout)
                .border(1.dp, p.flyoutStroke, shape)
                .padding(4.dp),
            content = content
        )
    }
}

@Composable
private fun WinMenuItem(
    text: String,
    isDark: Boolean,
    icon: ImageVector? = null,
    checked: Boolean = false,
    reserveIcon: Boolean = false,
    onClick: () -> Unit
) {
    val p = win(isDark)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .subtleClickable(isDark, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (checked) {
            Icon(FluentIcon.Checkmark, null, tint = p.text, modifier = Modifier.size(16.dp))
        } else if (icon != null) {
            Icon(icon, null, tint = p.text, modifier = Modifier.size(16.dp))
        } else if (reserveIcon) {
            Spacer(Modifier.size(16.dp))
        }
        WinText(text, WinType.Body, p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** WinUI AutoSuggestBox / TextBox. */
@Composable
private fun WinSearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val p = win(isDark)
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(4.dp)
    val density = LocalDensity.current

    Row(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(if (focused) p.inputFocusedFill else p.controlFill)
            .border(1.dp, p.controlStroke, shape)
            .drawBehind {
                val lineH = with(density) { (if (focused) 2.dp else 1.dp).toPx() }
                drawRect(
                    color = if (focused) p.accent else p.controlStrongStroke,
                    topLeft = Offset(0f, size.height - lineH),
                    size = Size(size.width, lineH)
                )
            }
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            FluentIcon.Search,
            contentDescription = stringResource(R.string.search),
            tint = p.textTertiary,
            modifier = Modifier.size(14.dp)
        )

        Spacer(Modifier.width(8.dp))

        Box(
            Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                WinText(
                    stringResource(R.string.search_your_photos),
                    WinType.Body,
                    p.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                textStyle = WinType.Body.copy(
                    fontFamily = LocalBluebirdFontFamily.current,
                    color = p.text
                ),
                cursorBrush = SolidColor(p.text),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }

        if (value.isNotEmpty()) {
            WinIconButton(
                icon = FluentIcon.Close,
                contentDescription = stringResource(R.string.clear_search),
                isDark = isDark,
                tint = p.textSecondary,
                size = 26.dp,
                iconSize = 12.dp,
                onClick = { onValueChange("") }
            )
        }
    }
}

@Composable
private fun WinContentDialog(
    isDark: Boolean,
    title: String,
    body: String,
    primaryText: String,
    secondaryText: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = win(isDark)
    val shape = RoundedCornerShape(8.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .shadow(32.dp, shape)
                .clip(shape)
                .background(p.dialog)
                .border(1.dp, p.dialogStroke, shape)
        ) {
            Column(
                Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WinText(title, WinType.Subtitle, p.text)
                WinText(body, WinType.Body, p.text)
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(p.dialogCommandArea)
                    .padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WinButton(
                    text = primaryText,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    accent = true,
                    onClick = onPrimary
                )
                WinButton(
                    text = secondaryText,
                    isDark = isDark,
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss
                )
            }
        }
    }
}

@Composable
private fun WinProgressRing(isDark: Boolean, size: Dp = 32.dp) {
    CircularProgressIndicator(
        modifier = Modifier.size(size),
        color = win(isDark).accent,
        strokeWidth = 3.dp
    )
}

// -----------------------------------------------------------------------------
// Shell: title bar + NavigationView (Expanded / Compact / Minimal)
// -----------------------------------------------------------------------------

@Composable
private fun PhotosShell(
    state: PhotosState,
    isDark: Boolean,
    context: Context,
    onOpenPhoto: (Int) -> Unit,
    onRescan: () -> Unit
) {
    val p = win(isDark)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(p.mica)
    ) {
        val mode = paneModeFor(maxWidth)
        val overlayWidth = minOf(320.dp, maxWidth * 0.86f)

        LaunchedEffect(mode) {
            if (mode == PaneMode.EXPANDED) state.overlayPaneOpen = false
        }

        val onHamburger = {
            if (mode == PaneMode.EXPANDED) {
                state.paneOpen = !state.paneOpen
            } else {
                state.overlayPaneOpen = !state.overlayPaneOpen
            }
        }

        Column(Modifier.fillMaxSize()) {
            PhotosTitleBar(
                state = state,
                isDark = isDark,
                minimal = mode == PaneMode.MINIMAL,
                onHamburger = onHamburger,
                onRescan = onRescan
            )

            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (mode) {
                    PaneMode.EXPANDED -> NavPane(
                        state = state,
                        isDark = isDark,
                        expanded = state.paneOpen,
                        onHamburger = onHamburger,
                        onNavigated = {},
                        modifier = Modifier
                    )

                    PaneMode.COMPACT -> NavPane(
                        state = state,
                        isDark = isDark,
                        expanded = false,
                        onHamburger = onHamburger,
                        onNavigated = {},
                        modifier = Modifier
                    )

                    PaneMode.MINIMAL -> Unit
                }

                val layerShape = if (mode == PaneMode.MINIMAL) {
                    RoundedCornerShape(0.dp)
                } else {
                    RoundedCornerShape(topStart = 8.dp)
                }

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(layerShape)
                        .background(p.layer)
                        .border(1.dp, p.layerStroke, layerShape)
                ) {
                    GalleryPage(
                        state = state,
                        isDark = isDark,
                        context = context,
                        onOpenPhoto = onOpenPhoto,
                        onRescan = onRescan
                    )
                }
            }
        }

        // Overlay pane (Compact / Minimal, or Expanded collapsed to rail)
        AnimatedVisibility(
            visible = state.overlayPaneOpen && mode != PaneMode.EXPANDED,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(p.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { state.overlayPaneOpen = false }
            )
        }

        AnimatedVisibility(
            visible = state.overlayPaneOpen && mode != PaneMode.EXPANDED,
            enter = slideInHorizontally(tween(200)) { -it },
            exit = slideOutHorizontally(tween(160)) { -it },
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            NavPane(
                state = state,
                isDark = isDark,
                expanded = true,
                onHamburger = { state.overlayPaneOpen = false },
                onNavigated = { state.overlayPaneOpen = false },
                modifier = Modifier
                    .width(overlayWidth)
                    .shadow(16.dp)
                    .background(p.flyout),
                overlay = true
            )
        }
    }
}

@Composable
private fun PhotosTitleBar(
    state: PhotosState,
    isDark: Boolean,
    minimal: Boolean,
    onHamburger: () -> Unit,
    onRescan: () -> Unit
) {
    val p = win(isDark)

    Box(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 8.dp)
    ) {
        if (minimal) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WinIconButton(
                    icon = WinIcons.Menu,
                    contentDescription = ui("Navigation"),
                    isDark = isDark,
                    onClick = onHamburger
                )
                WinSearchBox(
                    value = state.searchQuery,
                    onValueChange = { text ->
                        state.searchQuery = text
                        if (text.isNotBlank()) {
                            state.activeAlbum = null
                            state.filter = PhotoFilter.ALL
                        }
                    },
                    isDark = isDark,
                    modifier = Modifier.weight(1f)
                )
                WinIconButton(
                    icon = FluentIcon.Refresh,
                    contentDescription = stringResource(R.string.common_refresh),
                    isDark = isDark,
                    onClick = onRescan
                )
            }
        } else {
            Row(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_bluebird_photos),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp)
                )
                WinText(stringResource(R.string.photos_2), WinType.Caption, p.text)
            }

            WinSearchBox(
                value = state.searchQuery,
                onValueChange = { text ->
                    state.searchQuery = text
                    if (text.isNotBlank()) {
                        state.activeAlbum = null
                        state.filter = PhotoFilter.ALL
                    }
                },
                isDark = isDark,
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(min = 200.dp, max = 480.dp)
                    .fillMaxWidth(0.42f)
            )

            WinIconButton(
                icon = FluentIcon.Refresh,
                contentDescription = stringResource(R.string.common_refresh),
                isDark = isDark,
                onClick = onRescan,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

@Composable
private fun NavPane(
    state: PhotosState,
    isDark: Boolean,
    expanded: Boolean,
    onHamburger: () -> Unit,
    onNavigated: () -> Unit,
    modifier: Modifier,
    overlay: Boolean = false
) {
    val p = win(isDark)

    val selectedAll = state.activeAlbum == null && state.filter == PhotoFilter.ALL && !state.isSearching
    val selectedFavorites = state.activeAlbum == null && state.filter == PhotoFilter.FAVORITES && !state.isSearching

    val paneWidth by animateDpAsState(
        targetValue = if (expanded) 256.dp else 48.dp,
        animationSpec = tween(160)
    )

    val widthModifier = if (overlay) Modifier else Modifier.width(paneWidth)

    Column(
        modifier
            .then(widthModifier)
            .fillMaxHeight()
            .padding(horizontal = 4.dp)
            .padding(top = 2.dp, bottom = 4.dp)
    ) {
        NavRow(
            icon = WinIcons.Menu,
            label = null,
            expanded = expanded,
            selected = false,
            isDark = isDark,
            showIndicator = false,
            onClick = onHamburger
        )

        Spacer(Modifier.height(4.dp))

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            NavRow(
                icon = FluentIcon.ImageMultiple,
                label = stringResource(R.string.all_photos),
                expanded = expanded,
                selected = selectedAll,
                isDark = isDark,
                onClick = {
                    state.showAll()
                    onNavigated()
                }
            )

            NavRow(
                icon = FluentIcon.FavoriteBorder,
                label = stringResource(R.string.favorites),
                expanded = expanded,
                selected = selectedFavorites,
                isDark = isDark,
                onClick = {
                    state.showFavorites()
                    onNavigated()
                }
            )

            val foldersSelected = state.activeAlbum != null && !state.isSearching && !(expanded && state.foldersExpanded)

            NavRow(
                icon = WinIcons.Folder,
                label = ui("Folders"),
                expanded = expanded,
                selected = foldersSelected,
                isDark = isDark,
                trailing = {
                    val angle by animateFloatAsState(
                        targetValue = if (state.foldersExpanded) 180f else 0f,
                        animationSpec = tween(150)
                    )
                    Icon(
                        WinIcons.ChevronDown,
                        null,
                        tint = p.textSecondary,
                        modifier = Modifier
                            .size(12.dp)
                            .rotate(angle)
                    )
                },
                onClick = {
                    if (expanded) {
                        state.foldersExpanded = !state.foldersExpanded
                    } else {
                        // Compact rail: show the folder list in the overlay pane
                        state.foldersExpanded = true
                        state.overlayPaneOpen = true
                    }
                }
            )

            if (expanded && state.foldersExpanded) {
                state.albums.forEach { album ->
                    NavRow(
                        icon = WinIcons.Folder,
                        label = album.name,
                        expanded = true,
                        selected = state.activeAlbum?.key == album.key && !state.isSearching,
                        isDark = isDark,
                        indent = 20.dp,
                        onClick = {
                            state.showAlbum(album)
                            onNavigated()
                        }
                    )
                }
            }
        }

        if (expanded) {
            StorageMeter(state = state, isDark = isDark)
        }
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    label: String?,
    expanded: Boolean,
    selected: Boolean,
    isDark: Boolean,
    showIndicator: Boolean = true,
    indent: Dp = 0.dp,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val p = win(isDark)
    val density = LocalDensity.current

    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .subtleClickable(isDark, selected = selected, onClick = onClick)
            .drawBehind {
                if (selected && showIndicator) {
                    val h = with(density) { 16.dp.toPx() }
                    val w = with(density) { 3.dp.toPx() }
                    drawRoundRect(
                        color = p.accent,
                        topLeft = Offset(0f, (size.height - h) / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(w / 2f)
                    )
                }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indent > 0.dp) Spacer(Modifier.width(indent))

        Box(
            Modifier
                .width(40.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = p.text, modifier = Modifier.size(16.dp))
        }

        if (expanded && label != null) {
            WinText(
                label,
                WinType.Body,
                p.text,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailing != null) {
                Box(Modifier.padding(end = 14.dp)) { trailing() }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}

/** The Win11 Photos storage meter at the bottom of the pane, applied to device storage. */
@Composable
private fun StorageMeter(state: PhotosState, isDark: Boolean) {
    val p = win(isDark)

    val total = remember {
        runCatching { StatFs(Environment.getExternalStorageDirectory().path).totalBytes }
            .getOrDefault(0L)
    }
    if (total <= 0L) return

    val used = remember(state.allPhotos) { state.allPhotos.sumOf { it.sizeBytes } }
    val fraction = (used.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WinText(ui("Device storage"), WinType.Caption, p.text)
        WinText(
            "${formatSize(used)} / ${formatSize(total)}",
            WinType.Caption,
            p.textSecondary
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(p.controlStrongStroke.copy(alpha = 0.25f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(p.accent)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Gallery (Collection) page
// -----------------------------------------------------------------------------

private sealed interface GalleryEntry {
    object Highlights : GalleryEntry
    data class Header(val label: String, val year: String, val count: Int) : GalleryEntry
    class Strip(val photos: List<PhotoItem>, val heightDp: Float, val stretch: Boolean) : GalleryEntry
}

private fun entryKey(entry: GalleryEntry, index: Int): String = when (entry) {
    GalleryEntry.Highlights -> "highlights"
    is GalleryEntry.Header -> "h$index"
    is GalleryEntry.Strip -> "s${entry.photos.first().key}"
}

private fun groupByMonth(photos: List<PhotoItem>): List<Pair<GalleryEntry.Header, List<PhotoItem>>> {
    if (photos.isEmpty()) return emptyList()

    val cal = Calendar.getInstance()
    val result = ArrayList<Pair<GalleryEntry.Header, List<PhotoItem>>>()
    var bucket = ArrayList<PhotoItem>()
    var bucketKey = Int.MIN_VALUE
    var bucketMs = 0L

    fun flush() {
        if (bucket.isEmpty()) return
        val year = if (bucketMs <= 0L) {
            ""
        } else {
            cal.timeInMillis = bucketMs
            cal.get(Calendar.YEAR).toString()
        }
        result += GalleryEntry.Header(formatMonth(bucketMs), year, bucket.size) to bucket
    }

    for (photo in photos) {
        val ms = photo.lastModified
        val key = if (ms <= 0L) {
            -1
        } else {
            cal.timeInMillis = ms
            cal.get(Calendar.YEAR) * 12 + cal.get(Calendar.MONTH)
        }
        if (key != bucketKey) {
            flush()
            bucket = ArrayList()
            bucketKey = key
            bucketMs = ms
        }
        bucket.add(photo)
    }
    flush()

    return result
}

/** Justified rows (like Windows Photos): every row is filled edge to edge, keeping aspect ratios. */
private fun justify(
    items: List<PhotoItem>,
    widthDp: Float,
    targetDp: Float,
    gapDp: Float
): List<GalleryEntry.Strip> {
    if (widthDp <= 0f) return emptyList()

    val rows = ArrayList<GalleryEntry.Strip>()
    var row = ArrayList<PhotoItem>()
    var sum = 0f

    for (photo in items) {
        row.add(photo)
        sum += photo.safeAspect
        val h = (widthDp - gapDp * (row.size - 1)) / sum
        if (h <= targetDp) {
            rows += GalleryEntry.Strip(row, h, true)
            row = ArrayList()
            sum = 0f
        }
    }
    if (row.isNotEmpty()) rows += GalleryEntry.Strip(row, targetDp, false)

    return rows
}

private fun buildGalleryEntries(
    photos: List<PhotoItem>,
    widthDp: Float,
    targetDp: Float,
    gapDp: Float,
    groupByDate: Boolean,
    hasHighlights: Boolean
): List<GalleryEntry> {
    val out = ArrayList<GalleryEntry>()
    if (hasHighlights) out += GalleryEntry.Highlights

    if (groupByDate) {
        for ((header, items) in groupByMonth(photos)) {
            out += header
            out += justify(items, widthDp, targetDp, gapDp)
        }
    } else {
        out += justify(photos, widthDp, targetDp, gapDp)
    }

    return out
}

@Composable
private fun GalleryPage(
    state: PhotosState,
    isDark: Boolean,
    context: Context,
    onOpenPhoto: (Int) -> Unit,
    onRescan: () -> Unit
) {
    val p = win(isDark)

    if (!state.loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WinProgressRing(isDark, 40.dp)
                WinText(stringResource(R.string.loading_your_photos), WinType.Body, p.text)
                WinText(stringResource(R.string.building_your_photo_library), WinType.Caption, p.textSecondary)
            }
        }
        return
    }

    if (state.allPhotos.isEmpty()) {
        EmptyLibraryState(isDark = isDark, onRefresh = onRescan)
        return
    }

    val photos = state.displayed
    val indexByKey = remember(photos) {
        HashMap<String, Int>().also { map -> photos.forEachIndexed { i, photo -> map[photo.key] = i } }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 640.dp
        val sidePad = if (wide) 32.dp else 12.dp
        val endPad = if (wide) 44.dp else 12.dp
        val gap = 4.dp

        val album = state.activeAlbum
        val title = when {
            state.isSearching -> ui("Search results")
            album != null -> album.name
            state.filter == PhotoFilter.FAVORITES -> stringResource(R.string.favorites)
            else -> ui("Gallery")
        }

        val targetDp = when (state.gridSize) {
            GridSize.SMALL -> if (wide) 112f else 84f
            GridSize.MEDIUM -> if (wide) 164f else 124f
            GridSize.LARGE -> if (wide) 248f else 190f
        }

        val dateSorted = state.sort == PhotoSort.DATE_NEW || state.sort == PhotoSort.DATE_OLD
        val hasHighlights = !state.isSearching && album == null && state.filter == PhotoFilter.ALL
        val gridWidth = (maxWidth - sidePad - endPad).value

        val entries = remember(photos, gridWidth.roundToInt(), state.gridSize, state.sort, hasHighlights, wide) {
            buildGalleryEntries(
                photos = photos,
                widthDp = gridWidth,
                targetDp = targetDp,
                gapDp = gap.value,
                groupByDate = dateSorted,
                hasHighlights = hasHighlights
            )
        }

        val yearAnchors = remember(entries) {
            buildList<Pair<String, Int>> {
                var last = ""
                entries.forEachIndexed { i, entry ->
                    if (entry is GalleryEntry.Header && entry.year.isNotBlank() && entry.year != last) {
                        add(entry.year to i)
                        last = entry.year
                    }
                }
            }
        }

        val datePill by remember(entries) {
            derivedStateOf {
                var i = listState.firstVisibleItemIndex
                var text: String? = null
                while (i < entries.size) {
                    val entry = entries[i]
                    if (entry is GalleryEntry.Strip) {
                        text = formatLongDate(entry.photos.first().lastModified)
                        break
                    }
                    i++
                }
                text
            }
        }

        val currentYear by remember(entries) {
            derivedStateOf {
                var i = min(listState.firstVisibleItemIndex, entries.lastIndex)
                var year = ""
                while (i >= 0) {
                    val entry = entries[i]
                    if (entry is GalleryEntry.Header) {
                        year = entry.year
                        break
                    }
                    i--
                }
                year
            }
        }

        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            ) {
                if (state.loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxSize(),
                        color = p.accent,
                        trackColor = Color.Transparent
                    )
                }
            }

            if (state.selectionMode) {
                SelectionHeader(
                    count = state.selected.size,
                    wide = wide,
                    sidePad = sidePad,
                    isDark = isDark,
                    onSelectAll = { state.selected = photos.map { it.key }.toSet() },
                    onShare = {
                        sharePhotos(
                            context,
                            state.allPhotos.filter { it.key in state.selected }.map { it.uri }
                        )
                    },
                    onDelete = { state.pendingDelete = state.selected },
                    onClear = { state.clearSelection() }
                )
            } else {
                GalleryHeader(
                    title = title,
                    datePill = if (wide && dateSorted) datePill else null,
                    wide = wide,
                    sidePad = sidePad,
                    isDark = isDark,
                    state = state
                )
            }

            GalleryCommandBar(
                state = state,
                isDark = isDark,
                sidePad = sidePad,
                endPad = endPad,
                count = photos.size
            )

            if (photos.isEmpty()) {
                PhotoNoResults(isDark = isDark, hasSearch = state.searchQuery.isNotBlank())
            } else {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = sidePad, end = endPad, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        items(
                            count = entries.size,
                            key = { i -> entryKey(entries[i], i) },
                            contentType = { i -> entries[i]::class }
                        ) { i ->
                            when (val entry = entries[i]) {
                                GalleryEntry.Highlights -> HighlightsSection(
                                    state = state,
                                    isDark = isDark,
                                    wide = wide,
                                    onShowAll = {
                                        state.showAll()
                                        scope.launch { listState.animateScrollToItem(0) }
                                    }
                                )

                                is GalleryEntry.Header -> SectionHeader(
                                    label = entry.label,
                                    count = entry.count,
                                    isDark = isDark
                                )

                                is GalleryEntry.Strip -> PhotoStrip(
                                    strip = entry,
                                    gap = gap,
                                    isDark = isDark,
                                    state = state,
                                    onOpen = { photo -> onOpenPhoto(indexByKey[photo.key] ?: 0) }
                                )
                            }
                        }
                    }

                    if (wide && yearAnchors.size >= 2) {
                        YearScrubber(
                            years = yearAnchors.map { it.first },
                            current = currentYear.ifBlank { yearAnchors.first().first },
                            isDark = isDark,
                            modifier = Modifier.align(Alignment.CenterEnd),
                            onSelect = { year ->
                                val target = yearAnchors.firstOrNull { it.first == year }?.second
                                if (target != null) {
                                    scope.launch { listState.animateScrollToItem(target) }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryHeader(
    title: String,
    datePill: String?,
    wide: Boolean,
    sidePad: Dp,
    isDark: Boolean,
    state: PhotosState
) {
    val p = win(isDark)
    var filterOpen by remember { mutableStateOf(false) }

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = sidePad, end = sidePad - 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WinText(
            title,
            if (wide) WinType.Title else WinType.Subtitle,
            p.text,
            modifier = Modifier.weight(1f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (datePill != null) {
            val pillShape = RoundedCornerShape(50)
            Box(
                Modifier
                    .clip(pillShape)
                    .background(p.controlFill)
                    .border(1.dp, p.controlStroke, pillShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                WinText(datePill, WinType.Body, p.text, maxLines = 1)
            }
        }

        Spacer(Modifier.weight(1f))

        Box {
            WinButton(
                text = if (wide) ui("Filter") else null,
                isDark = isDark,
                icon = WinIcons.Filter,
                onClick = { filterOpen = true }
            )
            WinFlyout(
                expanded = filterOpen,
                onDismiss = { filterOpen = false },
                isDark = isDark,
                alignEnd = true
            ) {
                WinMenuItem(
                    text = stringResource(R.string.all_photos),
                    isDark = isDark,
                    checked = state.filter == PhotoFilter.ALL,
                    reserveIcon = true,
                    onClick = {
                        state.filter = PhotoFilter.ALL
                        filterOpen = false
                    }
                )
                WinMenuItem(
                    text = stringResource(R.string.favorites),
                    isDark = isDark,
                    checked = state.filter == PhotoFilter.FAVORITES,
                    reserveIcon = true,
                    onClick = {
                        state.filter = PhotoFilter.FAVORITES
                        filterOpen = false
                    }
                )
            }
        }

        WinButton(
            text = if (wide) ui("Select") else null,
            isDark = isDark,
            icon = WinIcons.Select,
            onClick = { state.selectionMode = true }
        )
    }
}

@Composable
private fun SelectionHeader(
    count: Int,
    wide: Boolean,
    sidePad: Dp,
    isDark: Boolean,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit
) {
    val p = win(isDark)

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = sidePad - 8.dp, end = sidePad - 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WinIconButton(
            icon = FluentIcon.Close,
            contentDescription = stringResource(R.string.cancel_selection),
            isDark = isDark,
            onClick = onClear
        )

        WinText(
            stringResource(R.string.selected, count),
            WinType.BodyStrong,
            p.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        WinButton(
            text = if (wide) ui("Select all") else null,
            isDark = isDark,
            icon = WinIcons.Select,
            onClick = onSelectAll
        )
        WinButton(
            text = if (wide) stringResource(R.string.share) else null,
            isDark = isDark,
            icon = FluentIcon.Share,
            onClick = onShare
        )
        WinButton(
            text = if (wide) stringResource(R.string.delete) else null,
            isDark = isDark,
            icon = FluentIcon.Delete,
            onClick = onDelete
        )
    }
}

@Composable
private fun GalleryCommandBar(
    state: PhotosState,
    isDark: Boolean,
    sidePad: Dp,
    endPad: Dp,
    count: Int
) {
    val p = win(isDark)
    var sortOpen by remember { mutableStateOf(false) }

    val sortLabel = when (state.sort) {
        PhotoSort.DATE_NEW -> stringResource(R.string.newest_first)
        PhotoSort.DATE_OLD -> stringResource(R.string.oldest_first)
        PhotoSort.NAME -> stringResource(R.string.name)
        PhotoSort.SIZE -> stringResource(R.string.size)
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = sidePad, end = endPad, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box {
            WinComboBox(
                label = "${ui("Sort by")}: $sortLabel",
                isDark = isDark,
                onClick = { sortOpen = true }
            )
            WinFlyout(
                expanded = sortOpen,
                onDismiss = { sortOpen = false },
                isDark = isDark
            ) {
                listOf(
                    PhotoSort.DATE_NEW to stringResource(R.string.newest_first),
                    PhotoSort.DATE_OLD to stringResource(R.string.oldest_first),
                    PhotoSort.NAME to stringResource(R.string.name),
                    PhotoSort.SIZE to stringResource(R.string.size)
                ).forEach { (sort, label) ->
                    WinMenuItem(
                        text = label,
                        isDark = isDark,
                        checked = state.sort == sort,
                        reserveIcon = true,
                        onClick = {
                            state.sort = sort
                            sortOpen = false
                        }
                    )
                }
            }
        }

        WinText(
            pluralText(R.plurals.plural_items, count),
            WinType.Caption,
            p.textSecondary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Thumbnail size, like the Win11 Photos view switcher
        val switcherShape = RoundedCornerShape(4.dp)
        Row(
            Modifier
                .clip(switcherShape)
                .border(1.dp, p.controlStroke, switcherShape)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                GridSize.SMALL to FluentIcon.GridSmall,
                GridSize.MEDIUM to FluentIcon.GridMedium,
                GridSize.LARGE to FluentIcon.GridLarge
            ).forEach { (size, icon) ->
                val active = state.gridSize == size
                Box(
                    Modifier
                        .size(width = 32.dp, height = 28.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) p.accent else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { state.gridSize = size },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon,
                        contentDescription = stringResource(R.string.grid_size),
                        tint = if (active) p.onAccent else p.text,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    label: String,
    count: Int,
    isDark: Boolean
) {
    val p = win(isDark)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WinText(label, WinType.BodyStrong, p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        WinText(
            pluralText(R.plurals.plural_items, count),
            WinType.Caption,
            p.textTertiary,
            maxLines = 1
        )
    }
}

@Composable
private fun PhotoStrip(
    strip: GalleryEntry.Strip,
    gap: Dp,
    isDark: Boolean,
    state: PhotosState,
    onOpen: (PhotoItem) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(strip.heightDp.dp),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        strip.photos.forEach { photo ->
            val sizeModifier = if (strip.stretch) {
                Modifier.weight(photo.safeAspect)
            } else {
                Modifier.width((photo.safeAspect * strip.heightDp).dp)
            }

            PhotoTile(
                photo = photo,
                isDark = isDark,
                isSelected = photo.key in state.selected,
                isFavorite = photo.key in state.favorites,
                selectionMode = state.selectionMode,
                modifier = sizeModifier.fillMaxHeight(),
                onClick = {
                    if (state.selectionMode) state.toggleSelection(photo.key) else onOpen(photo)
                },
                onLongPress = {
                    state.selectionMode = true
                    state.toggleSelection(photo.key)
                }
            )
        }
    }
}

@Composable
private fun PhotoTile(
    photo: PhotoItem,
    isDark: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    selectionMode: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val p = win(isDark)
    val shape = RoundedCornerShape(4.dp)

    Box(
        modifier
            .clip(shape)
            .pointerInput(photo.key) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongPress() }
                )
            }
    ) {
        SubcomposeAsyncImage(
            model = photo.uri,
            contentDescription = photo.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            loading = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(p.placeholder)
                )
            },
            error = { PhotoBrokenState(isDark) }
        )

        if (isFavorite && !selectionMode) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .background(Color(0x66000000), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    FluentIcon.Favorite,
                    contentDescription = stringResource(R.string.favorite),
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (selectionMode) {
            if (isSelected) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(2.dp, p.accent, shape)
                )
            }

            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(20.dp)
                    .background(
                        if (isSelected) p.accent else Color(0x66000000),
                        CircleShape
                    )
                    .then(
                        if (isSelected) Modifier else Modifier.border(1.5.dp, Color.White, CircleShape)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        FluentIcon.Checkmark,
                        null,
                        tint = p.onAccent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

// Highlights: the card row from the Win11 Collection / Memories pages ---------

@Composable
private fun HighlightsSection(
    state: PhotosState,
    isDark: Boolean,
    wide: Boolean,
    onShowAll: () -> Unit
) {
    val p = win(isDark)
    val cardWidth = if (wide) 224.dp else 168.dp
    val cardHeight = cardWidth * 0.62f

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WinText(ui("Highlights"), WinType.BodyStrong, p.text, modifier = Modifier.weight(1f))
            Row(
                Modifier
                    .subtleClickable(isDark) { state.highlightsVisible = !state.highlightsVisible }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WinText(
                    if (state.highlightsVisible) ui("Hide") else ui("Show"),
                    WinType.Caption,
                    p.textSecondary
                )
                Icon(
                    if (state.highlightsVisible) WinIcons.ChevronUp else WinIcons.ChevronDown,
                    null,
                    tint = p.textSecondary,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        if (state.highlightsVisible) {
            val newest = state.allPhotos.firstOrNull()
            val favoriteCover = state.allPhotos.firstOrNull { it.key in state.favorites }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                if (newest != null) {
                    item(key = "hl-recent") {
                        HighlightCard(
                            title = stringResource(R.string.recent),
                            subtitle = pluralText(R.plurals.plural_items, state.allPhotos.size),
                            cover = newest.uri,
                            width = cardWidth,
                            height = cardHeight,
                            isDark = isDark,
                            onClick = onShowAll
                        )
                    }
                }

                if (favoriteCover != null) {
                    item(key = "hl-favorites") {
                        HighlightCard(
                            title = stringResource(R.string.favorites),
                            subtitle = pluralText(R.plurals.plural_items, state.favorites.size),
                            cover = favoriteCover.uri,
                            width = cardWidth,
                            height = cardHeight,
                            isDark = isDark,
                            onClick = { state.showFavorites() }
                        )
                    }
                }

                items(state.albums.take(5), key = { "hl-${it.key}" }) { album ->
                    HighlightCard(
                        title = album.name,
                        subtitle = pluralText(R.plurals.plural_items, album.count),
                        cover = album.coverUri,
                        width = cardWidth,
                        height = cardHeight,
                        isDark = isDark,
                        onClick = { state.showAlbum(album) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightCard(
    title: String,
    subtitle: String,
    cover: Uri?,
    width: Dp,
    height: Dp,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val p = win(isDark)
    val shape = RoundedCornerShape(8.dp)

    Box(
        Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(p.placeholder)
            .border(1.dp, p.cardStroke, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Column(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xB3000000))
                    )
                )
                .padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp)
        ) {
            WinText(
                title,
                WinType.BodyStrong,
                Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            WinText(
                subtitle,
                WinType.Caption,
                Color(0xCCFFFFFF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// Timeline scrubber on the right edge ------------------------------------------

@Composable
private fun YearScrubber(
    years: List<String>,
    current: String,
    isDark: Boolean,
    modifier: Modifier,
    onSelect: (String) -> Unit
) {
    val p = win(isDark)

    Column(
        modifier
            .padding(end = 4.dp)
            .width(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        years.forEach { year ->
            val active = year == current
            Box(
                Modifier
                    .subtleClickable(isDark) { onSelect(year) }
                    .padding(horizontal = 4.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                WinText(
                    year,
                    if (active) WinType.Caption.copy(fontWeight = FontWeight.SemiBold) else WinType.Caption,
                    if (active) p.text else p.textTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Photo viewer (Win11 Photos viewer: back + app icon, floating command pill,
// Full Screen, side navigation, filmstrip, info pane)
// -----------------------------------------------------------------------------

private class ViewerTransform {
    var scale by mutableStateOf(1f)
    var offsetX by mutableStateOf(0f)
    var offsetY by mutableStateOf(0f)
    var quarterTurns by mutableStateOf(0)

    fun reset() {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    fun zoomBy(factor: Float) {
        scale = (scale * factor).coerceIn(1f, 8f)
        if (scale <= 1f) {
            offsetX = 0f
            offsetY = 0f
        }
    }
}

@Composable
private fun PhotoViewer(
    state: PhotosState,
    isDark: Boolean,
    context: Context,
    viewModel: LauncherViewModel?,
    onBack: () -> Unit
) {
    val p = win(isDark)
    val photos = state.displayed

    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val index = state.viewerIndex.coerceIn(0, photos.lastIndex)
    val photo = photos[index]
    val transform = remember(photo.key) { ViewerTransform() }

    var editOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    val menuOpen = editOpen || moreOpen

    // The Win11 viewer fades its chrome after a few idle seconds.
    LaunchedEffect(state.controlsVisible, menuOpen, photo.key) {
        if (state.controlsVisible && !menuOpen) {
            delay(5000)
            state.controlsVisible = false
        }
    }

    fun go(delta: Int) {
        val next = (index + delta).coerceIn(0, photos.lastIndex)
        if (next != index) state.viewerIndex = next
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(p.viewer)
    ) {
        val narrow = maxWidth < 560.dp
        val inlineInfo = maxWidth >= 720.dp
        val chrome = state.controlsVisible

        val topInset by animateDpAsState(
            targetValue = when {
                !chrome -> 0.dp
                narrow -> 104.dp
                else -> 60.dp
            },
            animationSpec = tween(150)
        )
        val bottomInset by animateDpAsState(
            targetValue = if (chrome) 92.dp else 0.dp,
            animationSpec = tween(150)
        )
        val sideInset by animateDpAsState(
            targetValue = if (chrome) 16.dp else 0.dp,
            animationSpec = tween(150)
        )

        Row(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                key(photo.key) {
                    ViewerStage(
                        photo = photo,
                        transform = transform,
                        contentPadding = PaddingValues(
                            start = sideInset,
                            end = sideInset,
                            top = topInset,
                            bottom = bottomInset
                        ),
                        onTap = { state.controlsVisible = !state.controlsVisible }
                    )
                }

                AnimatedVisibility(
                    visible = chrome,
                    enter = fadeIn(tween(150)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(Modifier.fillMaxSize()) {
                        ViewerTopRow(
                            photo = photo,
                            index = index,
                            total = photos.size,
                            narrow = narrow,
                            isDark = isDark,
                            onBack = onBack,
                            onFullScreen = { state.controlsVisible = false },
                            modifier = Modifier.align(Alignment.TopStart)
                        )

                        ViewerCommandPill(
                            isDark = isDark,
                            isFavorite = photo.key in state.favorites,
                            editOpen = editOpen,
                            moreOpen = moreOpen,
                            onEditOpenChange = { editOpen = it },
                            onMoreOpenChange = { moreOpen = it },
                            onFavorite = { state.toggleFavorite(photo.key) },
                            onRotate = { transform.quarterTurns += 1 },
                            onRotateLeft = { transform.quarterTurns -= 1 },
                            onDelete = { state.pendingDelete = setOf(photo.key) },
                            onInfo = { state.showInfo = !state.showInfo },
                            onShare = { sharePhoto(context, photo.uri) },
                            onWallpaper = {
                                viewModel?.setCustomWallpaper(
                                    photo.uri.toString(),
                                    WallpaperTarget.HOME,
                                    context
                                )
                                state.message = "Wallpaper updated"
                            },
                            onOpenWith = { openWith(context, photo.uri) },
                            onResetZoom = { transform.reset() },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (narrow) 52.dp else 6.dp)
                                .widthIn(max = maxWidth - 16.dp)
                        )

                        if (index > 0) {
                            ViewerNavButton(
                                icon = FluentIcon.ChevronLeft,
                                contentDescription = stringResource(R.string.previous),
                                isDark = isDark,
                                modifier = Modifier.align(Alignment.CenterStart),
                                onClick = { go(-1) }
                            )
                        }

                        if (index < photos.lastIndex) {
                            ViewerNavButton(
                                icon = FluentIcon.ChevronRight,
                                contentDescription = stringResource(R.string.next),
                                isDark = isDark,
                                modifier = Modifier.align(Alignment.CenterEnd),
                                onClick = { go(1) }
                            )
                        }

                        Column(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            if (transform.scale != 1f) {
                                ZoomControl(
                                    scale = transform.scale,
                                    isDark = isDark,
                                    onZoomOut = { transform.zoomBy(0.8f) },
                                    onZoomIn = { transform.zoomBy(1.25f) },
                                    onReset = { transform.reset() },
                                    modifier = Modifier.padding(end = 12.dp, bottom = 6.dp)
                                )
                            }

                            Filmstrip(
                                photos = photos,
                                index = index,
                                isDark = isDark,
                                onSelect = { state.viewerIndex = it }
                            )
                        }
                    }
                }

                if (!inlineInfo) {
                    AnimatedVisibility(
                        visible = state.showInfo,
                        enter = slideInHorizontally(tween(200)) { it } + fadeIn(),
                        exit = slideOutHorizontally(tween(160)) { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        PhotoInfoPane(
                            photo = photo,
                            zoom = transform.scale,
                            isDark = isDark,
                            onClose = { state.showInfo = false },
                            modifier = Modifier
                                .width(minOf(320.dp, maxWidth * 0.9f))
                                .fillMaxHeight()
                                .shadow(16.dp)
                        )
                    }
                }
            }

            if (inlineInfo) {
                AnimatedVisibility(
                    visible = state.showInfo,
                    enter = expandHorizontally(tween(200)) + fadeIn(),
                    exit = shrinkHorizontally(tween(160)) + fadeOut()
                ) {
                    PhotoInfoPane(
                        photo = photo,
                        zoom = transform.scale,
                        isDark = isDark,
                        onClose = { state.showInfo = false },
                        modifier = Modifier
                            .width(320.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerStage(
    photo: PhotoItem,
    transform: ViewerTransform,
    contentPadding: PaddingValues,
    onTap: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = transform.quarterTurns * 90f,
        animationSpec = tween(180)
    )

    Box(
        Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(photo.key) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = {
                        if (transform.scale > 1.5f) {
                            transform.reset()
                        } else {
                            transform.scale = 2.5f
                            transform.offsetX = 0f
                            transform.offsetY = 0f
                        }
                    }
                )
            }
            .pointerInput(photo.key) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (transform.scale * zoom).coerceIn(1f, 8f)
                    transform.scale = newScale
                    if (newScale > 1f) {
                        val maxX = size.width * (newScale - 1f) / 2f
                        val maxY = size.height * (newScale - 1f) / 2f
                        transform.offsetX = (transform.offsetX + pan.x).coerceIn(-maxX, maxX)
                        transform.offsetY = (transform.offsetY + pan.y).coerceIn(-maxY, maxY)
                    } else {
                        transform.offsetX = 0f
                        transform.offsetY = 0f
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = photo.uri,
            contentDescription = photo.name,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .graphicsLayer {
                    // Keep the whole image visible while it is turned a quarter
                    val radians = Math.toRadians(rotation.toDouble())
                    val c = abs(cos(radians)).toFloat()
                    val s = abs(sin(radians)).toFloat()
                    val boxW = size.width
                    val boxH = size.height
                    val ar = photo.aspect.coerceAtLeast(0.01f)
                    val widthLimited = boxH > 0f && ar > boxW / boxH
                    val fitW = if (widthLimited) boxW else boxH * ar
                    val fitH = if (widthLimited) boxW / ar else boxH
                    val turnedW = fitW * c + fitH * s
                    val turnedH = fitW * s + fitH * c
                    val fit = if (turnedW > 0f && turnedH > 0f) {
                        min(1f, min(boxW / turnedW, boxH / turnedH))
                    } else {
                        1f
                    }

                    val z = transform.scale * fit
                    scaleX = z
                    scaleY = z
                    translationX = transform.offsetX
                    translationY = transform.offsetY
                    rotationZ = rotation
                },
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun ViewerTopRow(
    photo: PhotoItem,
    index: Int,
    total: Int,
    narrow: Boolean,
    isDark: Boolean,
    onBack: () -> Unit,
    onFullScreen: () -> Unit,
    modifier: Modifier
) {
    val p = win(isDark)

    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WinIconButton(
            icon = FluentIcon.ArrowBack,
            contentDescription = stringResource(R.string.setup_back),
            isDark = isDark,
            onClick = onBack
        )

        Icon(
            painter = painterResource(R.drawable.ic_bluebird_photos),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(16.dp)
        )

        if (narrow) {
            Column(Modifier.weight(1f)) {
                WinText(
                    photo.name,
                    WinType.Body,
                    p.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                WinText("${index + 1} / $total", WinType.Caption, p.textSecondary)
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        Row(
            Modifier
                .height(32.dp)
                .subtleClickable(isDark, onClick = onFullScreen)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                WinIcons.Fullscreen,
                contentDescription = ui("Full Screen"),
                tint = p.text,
                modifier = Modifier.size(12.dp)
            )
            if (!narrow) {
                WinText(ui("Full Screen"), WinType.Caption, p.text, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PillButton(
    icon: ImageVector,
    contentDescription: String,
    isDark: Boolean,
    tint: Color = win(isDark).text,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(width = 40.dp, height = 36.dp)
            .subtleClickable(isDark, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ViewerCommandPill(
    isDark: Boolean,
    isFavorite: Boolean,
    editOpen: Boolean,
    moreOpen: Boolean,
    onEditOpenChange: (Boolean) -> Unit,
    onMoreOpenChange: (Boolean) -> Unit,
    onFavorite: () -> Unit,
    onRotate: () -> Unit,
    onRotateLeft: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit,
    onShare: () -> Unit,
    onWallpaper: () -> Unit,
    onOpenWith: () -> Unit,
    onResetZoom: () -> Unit,
    modifier: Modifier
) {
    val p = win(isDark)
    val shape = RoundedCornerShape(6.dp)

    Row(
        modifier
            .shadow(8.dp, shape)
            .clip(shape)
            .background(p.flyout)
            .border(1.dp, p.flyoutStroke, shape)
            .horizontalScroll(rememberScrollState())
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Edit & create
        Box {
            Row(
                Modifier
                    .height(36.dp)
                    .subtleClickable(isDark) { onEditOpenChange(true) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    WinIcons.Edit,
                    contentDescription = ui("Edit & create"),
                    tint = p.text,
                    modifier = Modifier.size(16.dp)
                )
                Icon(WinIcons.ChevronDown, null, tint = p.textSecondary, modifier = Modifier.size(10.dp))
            }

            WinFlyout(
                expanded = editOpen,
                onDismiss = { onEditOpenChange(false) },
                isDark = isDark,
                anchorHeight = 36.dp
            ) {
                WinMenuItem(
                    text = stringResource(R.string.open_with),
                    isDark = isDark,
                    icon = FluentIcon.OpenWith,
                    onClick = {
                        onEditOpenChange(false)
                        onOpenWith()
                    }
                )
                WinMenuItem(
                    text = stringResource(R.string.wallpaper),
                    isDark = isDark,
                    icon = FluentIcon.WallpaperIcon,
                    onClick = {
                        onEditOpenChange(false)
                        onWallpaper()
                    }
                )
            }
        }

        Box(
            Modifier
                .padding(horizontal = 2.dp)
                .width(1.dp)
                .height(16.dp)
                .background(p.divider)
        )

        PillButton(
            icon = if (isFavorite) FluentIcon.Favorite else FluentIcon.FavoriteBorder,
            contentDescription = stringResource(R.string.favorite),
            isDark = isDark,
            tint = if (isFavorite) p.critical else p.text,
            onClick = onFavorite
        )
        PillButton(
            icon = FluentIcon.RotateRight,
            contentDescription = stringResource(R.string.rotate),
            isDark = isDark,
            onClick = onRotate
        )
        PillButton(
            icon = FluentIcon.Delete,
            contentDescription = stringResource(R.string.delete),
            isDark = isDark,
            onClick = onDelete
        )
        PillButton(
            icon = FluentIcon.Info,
            contentDescription = stringResource(R.string.photo_information),
            isDark = isDark,
            onClick = onInfo
        )

        Box {
            PillButton(
                icon = WinIcons.More,
                contentDescription = ui("More"),
                isDark = isDark,
                onClick = { onMoreOpenChange(true) }
            )

            WinFlyout(
                expanded = moreOpen,
                onDismiss = { onMoreOpenChange(false) },
                isDark = isDark,
                alignEnd = true,
                anchorHeight = 36.dp
            ) {
                WinMenuItem(
                    text = stringResource(R.string.share),
                    isDark = isDark,
                    icon = FluentIcon.Share,
                    onClick = {
                        onMoreOpenChange(false)
                        onShare()
                    }
                )
                WinMenuItem(
                    text = "${stringResource(R.string.rotate)} ←",
                    isDark = isDark,
                    icon = FluentIcon.RotateLeft,
                    onClick = {
                        onMoreOpenChange(false)
                        onRotateLeft()
                    }
                )
                WinMenuItem(
                    text = ui("Actual size"),
                    isDark = isDark,
                    icon = WinIcons.Fullscreen,
                    onClick = {
                        onMoreOpenChange(false)
                        onResetZoom()
                    }
                )
            }
        }
    }
}

@Composable
private fun ViewerNavButton(
    icon: ImageVector,
    contentDescription: String,
    isDark: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val p = win(isDark)
    Box(
        modifier
            .padding(horizontal = 8.dp)
            .size(40.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(p.flyout.copy(alpha = 0.92f))
            .border(1.dp, p.flyoutStroke, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = p.text, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ZoomControl(
    scale: Float,
    isDark: Boolean,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier
) {
    val p = win(isDark)
    val shape = RoundedCornerShape(6.dp)

    Row(
        modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(p.flyout)
            .border(1.dp, p.flyoutStroke, shape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WinIconButton(
            icon = WinIcons.Remove,
            contentDescription = ui("Zoom out"),
            isDark = isDark,
            onClick = onZoomOut,
            size = 32.dp,
            iconSize = 12.dp
        )
        Box(
            Modifier
                .subtleClickable(isDark, onClick = onReset)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            WinText("${(scale * 100).roundToInt()}%", WinType.Caption, p.text, maxLines = 1)
        }
        WinIconButton(
            icon = WinIcons.Add,
            contentDescription = ui("Zoom in"),
            isDark = isDark,
            onClick = onZoomIn,
            size = 32.dp,
            iconSize = 12.dp
        )
    }
}

@Composable
private fun Filmstrip(
    photos: List<PhotoItem>,
    index: Int,
    isDark: Boolean,
    onSelect: (Int) -> Unit
) {
    val listState = rememberLazyListState()

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(bottom = 8.dp)
    ) {
        val edge = ((maxWidth - 48.dp) / 2).coerceAtLeast(0.dp)

        LaunchedEffect(index, photos.size) {
            listState.animateScrollToItem(index.coerceIn(0, photos.lastIndex))
        }

        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = edge),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(photos, key = { _, photo -> photo.key }) { i, photo ->
                FilmThumb(
                    photo = photo,
                    selected = i == index,
                    isDark = isDark,
                    onClick = { onSelect(i) }
                )
            }
        }
    }
}

@Composable
private fun FilmThumb(
    photo: PhotoItem,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val p = win(isDark)
    val shape = RoundedCornerShape(4.dp)
    val width by animateDpAsState(if (selected) 48.dp else 34.dp, tween(120))
    val height by animateDpAsState(if (selected) 52.dp else 44.dp, tween(120))

    Box(
        Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(p.placeholder)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        AsyncImage(
            model = photo.uri,
            contentDescription = photo.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        if (selected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .border(2.dp, p.accent, shape)
            )
        }
    }
}

@Composable
private fun PhotoInfoPane(
    photo: PhotoItem,
    zoom: Float,
    isDark: Boolean,
    onClose: () -> Unit,
    modifier: Modifier
) {
    val p = win(isDark)

    Column(
        modifier
            .background(p.side)
            .drawBehind {
                drawRect(
                    color = p.divider,
                    topLeft = Offset.Zero,
                    size = Size(1f, size.height)
                )
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WinText(ui("Info"), WinType.Subtitle, p.text, modifier = Modifier.weight(1f))
            WinIconButton(
                icon = FluentIcon.Close,
                contentDescription = stringResource(R.string.close),
                isDark = isDark,
                onClick = onClose,
                size = 32.dp,
                iconSize = 14.dp
            )
        }

        HorizontalDivider(color = p.divider)

        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PhotoInfoRow(stringResource(R.string.name), photo.name, isDark)
            PhotoInfoRow(stringResource(R.string.type), photo.extension.uppercase(Locale.getDefault()), isDark)
            PhotoInfoRow(stringResource(R.string.size), formatSize(photo.sizeBytes), isDark)
            PhotoInfoRow(stringResource(R.string.modified), formatDate(photo.lastModified), isDark)
            PhotoInfoRow(stringResource(R.string.location), photo.displayPath, isDark)
            PhotoInfoRow(stringResource(R.string.zoom), "${(zoom * 100).roundToInt()}%", isDark)
        }
    }
}

@Composable
private fun PhotoInfoRow(
    label: String,
    value: String,
    isDark: Boolean
) {
    val p = win(isDark)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        WinText(label, WinType.Caption, p.textSecondary)
        WinText(
            value.ifBlank { "—" },
            WinType.Body,
            p.text,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// -----------------------------------------------------------------------------
// Empty / error states
// -----------------------------------------------------------------------------

@Composable
private fun EmptyLibraryState(
    isDark: Boolean,
    onRefresh: () -> Unit
) {
    val p = win(isDark)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                FluentIcon.ImageMultiple,
                null,
                tint = p.textTertiary,
                modifier = Modifier.size(56.dp)
            )
            WinText(
                stringResource(R.string.no_photos_found),
                WinType.Subtitle,
                p.text,
                textAlign = TextAlign.Center
            )
            WinText(
                stringResource(R.string.add_pictures_to_your_device_then),
                WinType.Body,
                p.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            WinButton(
                text = stringResource(R.string.common_refresh),
                isDark = isDark,
                icon = FluentIcon.Refresh,
                accent = true,
                onClick = onRefresh
            )
        }
    }
}

@Composable
private fun PhotoNoResults(
    isDark: Boolean,
    hasSearch: Boolean
) {
    val p = win(isDark)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                FluentIcon.Search,
                null,
                tint = p.textTertiary,
                modifier = Modifier.size(40.dp)
            )
            WinText(
                if (hasSearch) stringResource(R.string.no_matching_photos) else stringResource(R.string.no_photos_in_this_view),
                WinType.BodyStrong,
                p.text,
                textAlign = TextAlign.Center
            )
            if (hasSearch) {
                WinText(
                    stringResource(R.string.try_another_search_term),
                    WinType.Caption,
                    p.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PhotoBrokenState(isDark: Boolean) {
    val p = win(isDark)
    Box(
        Modifier
            .fillMaxSize()
            .background(p.placeholder),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            FluentIcon.BrokenImage,
            null,
            tint = p.textTertiary,
            modifier = Modifier.size(24.dp)
        )
    }
}

// -----------------------------------------------------------------------------
// Actions / helpers
// -----------------------------------------------------------------------------

private fun rebuildAlbums(photos: List<PhotoItem>): List<PhotoAlbum> {
    return photos
        .groupBy { it.parentKey.ifBlank { "Pictures" } }
        .map { (key, items) ->
            PhotoAlbum(
                name = key.trimEnd('/').substringAfterLast('/').ifBlank { "Pictures" },
                key = key,
                coverUri = items.firstOrNull()?.uri,
                count = items.size
            )
        }
        .sortedByDescending { it.count }
}

private fun deletePhoto(
    context: Context,
    viewModel: LauncherViewModel?,
    photo: PhotoItem
): Boolean {
    return runCatching {
        if (photo.file != null && viewModel != null) {
            viewModel.deleteToRecycleBin(photo.file.absolutePath)
            true
        } else {
            context.contentResolver.delete(photo.uri, null, null) > 0
        }
    }.getOrDefault(false)
}

private fun sharePhoto(context: Context, uri: Uri) {
    runCatching {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(send, ui(context, "Share photo")).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )
    }
}

private fun sharePhotos(context: Context, uris: List<Uri>) {
    if (uris.isEmpty()) return

    runCatching {
        val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                ArrayList(uris)
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(send, ui(context, "Share photos")).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )
    }
}

private fun openWith(context: Context, uri: Uri) {
    runCatching {
        val open = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(open, ui(context, "Open with")).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
        )
    }
}
