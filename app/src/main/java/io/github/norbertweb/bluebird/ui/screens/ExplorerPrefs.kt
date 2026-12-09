package io.github.norbertweb.bluebird.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Every option in the Windows 11 "Folder Options" dialog (General / View / Search).
 *
 *  Key                    Windows wording                                   Wired?
 *  ─────────────────────  ────────────────────────────────────────────────  ──────
 *  OPEN_TO                Open File Explorer to                             yes
 *  SINGLE_CLICK/UNDERLINE Click items as follows                            yes
 *  SHOW_RECENT …          Privacy                                           yes (Home)
 *  SHOW_HIDDEN            Show hidden files, folders, and drives            yes
 *  HIDE_EXTENSIONS        Hide extensions for known file types              yes
 *  SHOW_DRIVE_LETTERS     Show drive letters                                yes
 *  HIDE_EMPTY_DRIVES      Hide empty drives                                 yes
 *  STATUS_BAR             Show status bar                                   yes
 *  CHECK_BOXES            Use check boxes to select items                   yes
 *  ALWAYS_ICONS           Always show icons, never thumbnails               yes
 *  FULL_PATH_TITLE        Display the full path in the title bar            yes (tab title)
 *  everything else        –                                                 placeholder (stored, ready to wire)
 */
enum class PrefKey(val def: Any) {
    // General
    OPEN_TO("home"),                 // "home" | "device"
    SAME_WINDOW(true),
    SINGLE_CLICK(false),
    UNDERLINE("hover"),              // "browser" | "hover"
    SHOW_RECENT(true),
    SHOW_FREQUENT(true),
    SHOW_RECOMMENDED(true),
    ACCOUNT_INSIGHTS(true),

    // View
    ALWAYS_ICONS(false),
    ALWAYS_MENUS(false),
    ICON_ON_THUMBS(true),
    FOLDER_TIPS_SIZE(true),
    FULL_PATH_TITLE(false),
    SHOW_HIDDEN(false),
    HIDE_EMPTY_DRIVES(false),
    SHOW_DRIVE_LETTERS(true),
    HIDE_EXTENSIONS(false),          // Windows ships `true`; Android users expect to see extensions
    HIDE_MERGE_CONFLICTS(true),
    HIDE_PROTECTED(true),
    SEPARATE_PROCESS(false),
    RESTORE_WINDOWS(false),
    COLOR_COMPRESSED(true),
    POPUP_DESC(true),
    PREVIEW_HANDLERS(true),
    STATUS_BAR(true),
    SYNC_NOTIFICATIONS(true),
    CHECK_BOXES(false),
    SHARING_WIZARD(true),
    TYPING("select"),                // "select" | "search"

    // Search (placeholders – no screenshot supplied)
    SEARCH_NO_INDEX(false),
    SEARCH_SYSTEM_DIRS(false),
    SEARCH_COMPRESSED(false),
    SEARCH_ALWAYS_CONTENTS(false),

    // Not shown in the dialog as a checkbox – written by "Apply to Folders" / "Reset Folders".
    // Key of the ExplorerViewMode every folder without its own choice opens in.
    VIEW_MODE("details")
}

/** Observable, persisted Folder Options. One shared instance per process. */
@Stable
class ExplorerPrefs private constructor(private val sp: SharedPreferences) {

    private val map = mutableStateMapOf<String, Any>().apply {
        val valid = PrefKey.values().map { it.name }.toSet()
        sp.all.forEach { (k, v) -> if (k in valid && v != null) put(k, v) }
    }

    fun bool(k: PrefKey): Boolean = (map[k.name] as? Boolean) ?: (k.def as Boolean)
    fun str(k: PrefKey): String = (map[k.name] as? String) ?: (k.def as String)

    fun set(k: PrefKey, v: Any) {
        map[k.name] = v
        sp.edit().also {
            when (v) {
                is Boolean -> it.putBoolean(k.name, v)
                is String -> it.putString(k.name, v)
            }
        }.apply()
    }

    fun toggle(k: PrefKey) = set(k, !bool(k))

    // "Clear File Explorer history" – Home's Recent list only shows files changed after this moment.
    private var recentClearedState by androidx.compose.runtime.mutableLongStateOf(sp.getLong("RECENT_CLEARED_AT", 0L))
    val recentClearedAt: Long get() = recentClearedState
    fun clearRecentHistory() {
        recentClearedState = System.currentTimeMillis()
        sp.edit().putLong("RECENT_CLEARED_AT", recentClearedState).apply()
    }

    /** Plain copy for the dialog's "OK / Apply / Cancel" staging. */
    fun snapshot(): Map<String, Any> = PrefKey.values().associate { it.name to (map[it.name] ?: it.def) }

    fun commit(values: Map<String, Any>) {
        PrefKey.values().forEach { k -> values[k.name]?.let { if (it != (map[k.name] ?: k.def)) set(k, it) } }
    }

    fun restoreDefaults() = PrefKey.values().forEach { set(it, it.def) }

    // Convenience accessors used all over the explorer.
    val openToDevice: Boolean get() = str(PrefKey.OPEN_TO) == "device"
    val singleClick: Boolean get() = bool(PrefKey.SINGLE_CLICK)
    val underlineAlways: Boolean get() = str(PrefKey.UNDERLINE) == "browser"
    val showHidden: Boolean get() = bool(PrefKey.SHOW_HIDDEN)
    val hideExtensions: Boolean get() = bool(PrefKey.HIDE_EXTENSIONS)
    val showDriveLetters: Boolean get() = bool(PrefKey.SHOW_DRIVE_LETTERS)
    val hideEmptyDrives: Boolean get() = bool(PrefKey.HIDE_EMPTY_DRIVES)
    val showStatusBar: Boolean get() = bool(PrefKey.STATUS_BAR)
    val useCheckBoxes: Boolean get() = bool(PrefKey.CHECK_BOXES)
    val alwaysIcons: Boolean get() = bool(PrefKey.ALWAYS_ICONS)
    val fullPathInTitle: Boolean get() = bool(PrefKey.FULL_PATH_TITLE)
    val defaultViewMode: ExplorerViewMode get() = ExplorerViewMode.fromKey(str(PrefKey.VIEW_MODE))

    companion object {
        @Volatile private var instance: ExplorerPrefs? = null

        fun get(context: Context): ExplorerPrefs =
            instance ?: synchronized(this) {
                instance ?: ExplorerPrefs(
                    context.applicationContext.getSharedPreferences("bluebird_explorer_prefs", Context.MODE_PRIVATE)
                ).also { instance = it }
            }
    }
}

@Composable
fun rememberExplorerPrefs(): ExplorerPrefs {
    val context = LocalContext.current
    return remember(context) { ExplorerPrefs.get(context) }
}

/** Windows hides the extension only for "known" types; unknown ones always show it. */
private val KnownExtensions = setOf(
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "mp4", "mkv", "avi", "mov", "webm", "3gp",
    "mp3", "wav", "ogg", "flac", "aac", "m4a", "pdf", "txt", "log", "md", "xml", "json", "csv",
    "zip", "rar", "7z", "tar", "gz", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "html", "htm", "apk"
)

fun displayFileName(item: RealFileItem, prefs: ExplorerPrefs): String =
    if (prefs.hideExtensions && !item.isDirectory && item.extension in KnownExtensions && item.name.contains('.'))
        item.name.substringBeforeLast('.')
    else item.name
