package io.github.norbertweb.bluebird.ui.components

import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.norbertweb.bluebird.AppInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ─────────────────────────────────────────────────────────
// APP ICON CACHE
// Bug fix: every icon tile previously did
//     remember(pkg) { app.icon!!.toBitmap().asImageBitmap() }
// which runs the Drawable→Bitmap conversion synchronously on the UI thread
// the first time each icon composes — this is what caused the jank when
// opening Start Menu, switching Mobile Home pages, or scrolling All Apps,
// since dozens of conversions could land on the same frame.
//
// This cache does the conversion once per app, off the main thread, and
// is shared process-wide so Start Menu, Search, and Mobile Home never
// redo work for the same package.
// ─────────────────────────────────────────────────────────
private val iconBitmapCache = object : LruCache<String, ImageBitmap>(150) {}

/**
 * Called when Android is short on memory. A launcher that holds less memory is a lighter process, so it is
 * less likely to be the one Android stops. Icons are decoded again on demand, so nothing is lost.
 * [keep] is how many icons to hold on to (0 empties the cache).
 */
fun trimAppIconCache(keep: Int) {
    if (keep <= 0) iconBitmapCache.evictAll() else iconBitmapCache.trimToSize(keep)
}

/**
 * Returns the cached ImageBitmap for [app] once ready, or null while it's
 * still being decoded on a background dispatcher. Use with a placeholder
 * (e.g. the Fluent "Apps" glyph) for the null case so the tile never blocks
 * layout waiting on icon decode.
 */
@Composable
fun rememberAppIconBitmap(app: AppInfo): ImageBitmap? {
    val state = produceState<ImageBitmap?>(initialValue = iconBitmapCache.get(app.packageName), key1 = app.packageName) {
        if (value == null) {
            val drawable = app.icon
            if (drawable != null) {
                val bmp = safeIconBitmap(drawable)
                if (bmp != null) {
                    iconBitmapCache.put(app.packageName, bmp)
                    value = bmp
                }
                // else: the tile keeps its placeholder glyph. One odd icon must never take the app down.
            }
        }
    }
    return state.value
}

/**
 * Converts an icon off the main thread. If that throws (an animated icon that insists on the UI thread,
 * a driver quirk...) it is retried once on the main thread, and if that fails too the caller just gets
 * null and shows its placeholder instead of crashing.
 */
private suspend fun safeIconBitmap(drawable: Drawable): ImageBitmap? {
    suspend fun attempt(dispatcher: CoroutineDispatcher): ImageBitmap? = try {
        withContext(dispatcher) { drawable.toBitmap().asImageBitmap() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
    return attempt(Dispatchers.Default) ?: attempt(Dispatchers.Main)
}

/** Call when an app is uninstalled/updated so a stale icon isn't served. */
fun invalidateAppIcon(packageName: String) {
    iconBitmapCache.remove(packageName)
}
