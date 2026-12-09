package io.github.norbertweb.bluebird.ui.screens

import android.content.Context
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The eight Windows 11 "View" layouts. Windows remembers the layout PER FOLDER ("Apply to Folders" in
 * Folder Options makes the current one the default for every folder, "Reset Folders" clears them all).
 */
enum class ExplorerViewMode(
    val key: String,
    val label: String,
    /** Icon / thumbnail edge in dp. */
    val iconDp: Dp,
    /** Minimum cell width in dp for the grid layouts (0 = not a grid). */
    val cellMinDp: Dp
) {
    ExtraLarge("xl", "Extra large icons", 96.dp, 140.dp),
    Large("l", "Large icons", 64.dp, 104.dp),
    Medium("m", "Medium icons", 44.dp, 92.dp),
    Small("s", "Small icons", 18.dp, 190.dp),
    Listing("list", "List", 16.dp, 200.dp),
    Details("details", "Details", 20.dp, 0.dp),
    Tiles("tiles", "Tiles", 40.dp, 240.dp),
    Content("content", "Content", 44.dp, 0.dp);

    /** Big icons with the name underneath. */
    val isIconGrid: Boolean get() = this == ExtraLarge || this == Large || this == Medium
    /** One line per item laid out in several columns (Small icons, List). */
    val isRowGrid: Boolean get() = this == Small || this == Listing
    /** True when the layout is a grid rather than a single column of rows. */
    val isGrid: Boolean get() = isIconGrid || isRowGrid || this == Tiles

    companion object {
        val Default = Details
        fun fromKey(k: String?): ExplorerViewMode = values().firstOrNull { it.key == k } ?: Default
        /** The order Windows lists them in the View menu. */
        val MenuOrder = listOf(ExtraLarge, Large, Medium, Small, Listing, Details, Tiles, Content)
    }
}

/** Per-folder view memory. Kept in its own preference file so it never mixes with Folder Options. */
class ExplorerFolderViews private constructor(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("bluebird_explorer_views", Context.MODE_PRIVATE)

    fun get(path: String): ExplorerViewMode? = sp.getString(path, null)?.let { ExplorerViewMode.fromKey(it) }

    fun set(path: String, mode: ExplorerViewMode) {
        sp.edit().putString(path, mode.key).apply()
    }

    /** "Reset Folders" / "Apply to Folders": forget every per-folder choice. */
    fun clear() {
        sp.edit().clear().apply()
    }

    companion object {
        @Volatile private var instance: ExplorerFolderViews? = null
        fun get(context: Context): ExplorerFolderViews =
            instance ?: synchronized(this) { instance ?: ExplorerFolderViews(context).also { instance = it } }
    }
}
