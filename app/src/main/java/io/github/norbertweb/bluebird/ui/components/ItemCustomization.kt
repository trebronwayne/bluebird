package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.UUID

// ─────────────────────────────────────────────────────────────────────────────
// ITEM CUSTOMIZATION — custom icons (and shortcut names) for desktop items
//
// Like Windows' shortcut Properties → "Change Icon…", any desktop item can carry its own icon:
//   • A `.desktop` shortcut keeps its icon (`icon=<path>`) and name (`label=`) INSIDE the
//     shortcut file, so two shortcuts to the same app are fully independent: one can be a
//     renamed "TikTok (work)" with a different icon while the other stays untouched.
//   • Folders and ordinary files cannot hold metadata, so their icon is recorded here, keyed by
//     path, and moved along when the item is renamed.
//
// Everything that draws an item (Desktop, File Explorer, Start's pinned tiles) asks this object,
// so a change made in one place shows up everywhere.
// ─────────────────────────────────────────────────────────────────────────────
object ItemCustomization {
    private const val PREFS = "item_customization"
    private const val KEY_ICONS = "icons"
    private const val ICON_SIZE = 256
    private val gson = Gson()

    private var iconMap: MutableMap<String, String>? = null
    private val bitmapCache = LruCache<String, Bitmap>(96)

    /** Bumps whenever any customization changes, so Compose readers can re-resolve their icon. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Synchronized
    private fun icons(ctx: Context): MutableMap<String, String> {
        iconMap?.let { return it }
        val loaded: MutableMap<String, String> = try {
            val type = object : TypeToken<MutableMap<String, String>>() {}.type
            gson.fromJson<MutableMap<String, String>>(prefs(ctx).getString(KEY_ICONS, "{}"), type) ?: mutableMapOf()
        } catch (_: Exception) { mutableMapOf() }
        iconMap = loaded
        return loaded
    }

    private fun persist(ctx: Context) {
        prefs(ctx).edit().putString(KEY_ICONS, gson.toJson(icons(ctx))).apply()
        version++
    }

    private fun iconsDir(ctx: Context): File = File(ctx.filesDir, "custom_icons").apply { mkdirs() }

    // ── Shortcut file helpers (.desktop is a plain key=value text file) ─────────────────────

    private fun isShortcut(file: File) = file.isFile && file.extension.equals("desktop", ignoreCase = true)

    private fun shortcutValue(file: File, key: String): String? = runCatching {
        file.readLines().firstOrNull { it.startsWith("$key=") }?.removePrefix("$key=")?.trim()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    /** Sets or removes a `key=value` line in a shortcut, preserving every other line. */
    private fun writeShortcutValue(file: File, key: String, value: String?) {
        val lines = file.readLines().filterNot { it.startsWith("$key=") }.toMutableList()
        if (value != null) lines += "$key=$value"
        file.writeText(lines.joinToString("\n", postfix = "\n"))
    }

    // ── Lookup ───────────────────────────────────────────────────────────────────────────────

    /** The custom icon file for [file], or null when it uses its normal icon. */
    fun iconFile(ctx: Context, file: File): File? {
        val path = if (isShortcut(file)) shortcutValue(file, "icon") else icons(ctx)[file.absolutePath]
        return path?.let(::File)?.takeIf { it.isFile }
    }

    fun hasCustomIcon(ctx: Context, file: File): Boolean = iconFile(ctx, file) != null

    /** Changes whenever the item's custom icon changes (used to invalidate cached item info). */
    fun stamp(ctx: Context, file: File): Long =
        iconFile(ctx, file)?.let { it.lastModified() xor it.absolutePath.hashCode().toLong() } ?: 0L

    /** Decoded custom icon (cached), or null. Safe to call from any thread. */
    fun loadIcon(ctx: Context, file: File): Bitmap? {
        val f = iconFile(ctx, file) ?: return null
        val key = "${f.absolutePath}:${f.lastModified()}"
        bitmapCache.get(key)?.let { return it }
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()?.also { bitmapCache.put(key, it) }
    }

    /** Display name of a shortcut (its `label=`), or null for anything else. */
    fun shortcutLabel(file: File): String? = if (isShortcut(file)) shortcutValue(file, "label") else null

    // ── Changes ──────────────────────────────────────────────────────────────────────────────

    /** Centre-crops [src] to a square and scales it to 256 px so every custom icon is uniform. */
    fun normalize(src: Bitmap): Bitmap {
        val side = minOf(src.width, src.height)
        val srcRect = Rect((src.width - side) / 2, (src.height - side) / 2, (src.width + side) / 2, (src.height + side) / 2)
        val out = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, srcRect, Rect(0, 0, ICON_SIZE, ICON_SIZE), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    /** Gives [file] the icon in [bitmap]. Returns false if it could not be saved. */
    fun setIcon(ctx: Context, file: File, bitmap: Bitmap): Boolean = runCatching {
        val png = File(iconsDir(ctx), "${UUID.randomUUID()}.png")
        png.outputStream().use { normalize(bitmap).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val old = iconFile(ctx, file)
        if (isShortcut(file)) writeShortcutValue(file, "icon", png.absolutePath)
        else { icons(ctx)[file.absolutePath] = png.absolutePath; persist(ctx) }
        if (old != null && old != png) old.delete()
        version++
        true
    }.getOrDefault(false)

    /** Back to the item's normal icon. */
    fun resetIcon(ctx: Context, file: File) {
        val old = iconFile(ctx, file)
        runCatching {
            if (isShortcut(file)) writeShortcutValue(file, "icon", null)
            else if (icons(ctx).remove(file.absolutePath) != null) persist(ctx)
        }
        old?.delete()
        version++
    }

    /** Changes a shortcut's displayed name. */
    fun setShortcutLabel(file: File, label: String): Boolean =
        isShortcut(file) && runCatching { writeShortcutValue(file, "label", label) }.isSuccess

    /** Reads any `key=value` line from a `.desktop` shortcut (null if absent). */
    fun shortcutField(file: File, key: String): String? = if (isShortcut(file)) shortcutValue(file, key) else null

    /** Sets (or, with null/blank, removes) any `key=value` line of a `.desktop` shortcut. */
    fun setShortcutField(file: File, key: String, value: String?): Boolean =
        isShortcut(file) && runCatching { writeShortcutValue(file, key, value?.takeIf { it.isNotBlank() }) }.isSuccess

    /** Keep a folder/file's custom icon when the item is renamed or moved. */
    fun migrate(ctx: Context, from: File, to: File) {
        val map = icons(ctx)
        val icon = map.remove(from.absolutePath) ?: return
        map[to.absolutePath] = icon
        persist(ctx)
    }

    /** Forget a deleted item's custom icon. */
    fun forget(ctx: Context, file: File) {
        if (isShortcut(file)) { iconFile(ctx, file)?.delete(); return }
        val removed = icons(ctx).remove(file.absolutePath) ?: return
        File(removed).delete()
        persist(ctx)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// START MENU — desktop items pinned to Start (shortcuts, folders and files)
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Desktop items pinned to Start, stored by path. A pinned shortcut keeps showing its custom icon
 * and name because Start reads them from the shortcut itself (see [ItemCustomization]).
 */
object StartPinnedItems {
    private const val PREFS = "start_pinned_items"
    private const val KEY = "paths"
    private val gson = Gson()

    /** Bumps whenever the pinned set changes, so the Start menu re-reads it. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(ctx: Context): List<String> = try {
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson<List<String>>(prefs(ctx).getString(KEY, "[]"), type) ?: emptyList()
    } catch (_: Exception) { emptyList() }

    private fun save(ctx: Context, list: List<String>) {
        prefs(ctx).edit().putString(KEY, gson.toJson(list)).apply()
        version++
    }

    fun isPinned(ctx: Context, file: File): Boolean = file.absolutePath in get(ctx)

    fun pin(ctx: Context, file: File) {
        val current = get(ctx)
        if (file.absolutePath !in current) save(ctx, current + file.absolutePath)
    }

    fun unpin(ctx: Context, file: File) = unpin(ctx, file.absolutePath)

    fun unpin(ctx: Context, path: String) {
        val current = get(ctx)
        if (path in current) save(ctx, current - path)
    }

    fun migrate(ctx: Context, from: File, to: File) {
        val current = get(ctx)
        if (from.absolutePath in current) save(ctx, current.map { if (it == from.absolutePath) to.absolutePath else it })
    }

    /** Pinned items that still exist on disk, in pin order. */
    fun existing(ctx: Context): List<File> = get(ctx).map(::File).filter { it.exists() }
}
