package io.github.norbertweb.bluebird.ui.screens

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.material3.Surface
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.fileIconRes
import io.github.norbertweb.bluebird.wordprocessor.formatFileSize
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ════════════════════════════════════════════════════════════════════════════
//  Dialog frame – title bar with ✕, scrolling body, right-aligned OK / Cancel / Apply
//  (shots 31-35: Folder Options and Properties)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11DialogFrame(
    isDark: Boolean,
    title: String,
    onDismiss: () -> Unit,
    footer: @Composable () -> Unit,
    titleIcon: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Win11Palettes.of(isDark)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onDismiss() }
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { },
                shape = RoundedCornerShape(Win11Metrics.DialogRadius),
                color = p.dialogBody,
                border = androidx.compose.foundation.BorderStroke(1.dp, p.dialogBorder),
                shadowElevation = 24.dp
            ) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().height(40.dp).background(p.dialogTitle).padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        titleIcon()
                        Text(ui(title), color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        W11IconButton(Win11Icons.Close, ui("Close"), p, onDismiss, size = 40.dp, iconSize = 14.dp)
                    }
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                        content = content
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) { footer() }
                }
            }
        }
    }
}

@Composable
private fun GroupBox(p: Win11Palette, title: String, pageBg: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .padding(top = 9.dp)
                .fillMaxWidth()
                .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp))
                .padding(start = 10.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
            content = content
        )
        Text(
            ui(title), color = p.textPrimary, fontSize = 12.5.sp,
            modifier = Modifier.padding(start = 10.dp).background(pageBg).padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun DialogTabs(p: Win11Palette, tabs: List<String>, selected: Int, pageBg: Color, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp)) {
        tabs.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .height(30.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(if (active) pageBg else Color.Transparent)
                    .then(if (active) Modifier.border(1.dp, p.dialogBorder, RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)) else Modifier)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(ui(label), color = if (active) p.textPrimary else p.textSecondary, fontSize = 12.5.sp)
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Folder Options   ·   General | View | Search
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11FolderOptionsDialog(
    isDark: Boolean,
    prefs: ExplorerPrefs,
    viewModeNow: ExplorerViewMode,
    onDismiss: () -> Unit,
    onApplyViewToFolders: (ExplorerViewMode) -> Unit,
    onResetFolders: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    val pageBg = p.dialogField
    val draft = remember { mutableStateMapOf<String, Any>().apply { putAll(prefs.snapshot()) } }
    var tab by remember { mutableStateOf(0) }
    fun b(k: PrefKey): Boolean = draft[k.name] as? Boolean ?: (k.def as Boolean)
    fun s(k: PrefKey): String = draft[k.name] as? String ?: (k.def as String)
    fun put(k: PrefKey, v: Any) { draft[k.name] = v }
    val dirty = prefs.snapshot().any { (k, v) -> draft[k] != v }
    fun applyDraft() = prefs.commit(draft.toMap())

    Win11DialogFrame(
        isDark = isDark,
        title = "Folder Options",
        onDismiss = onDismiss,
        titleIcon = { Icon(Win11Icons.Settings, null, tint = p.accent, modifier = Modifier.padding(end = 8.dp).size(16.dp)) },
        footer = {
            Win11Button(ui("OK"), { applyDraft(); onDismiss() }, p, isDefault = true)
            Win11Button(ui("Cancel"), onDismiss, p)
            Win11Button(ui("Apply"), { applyDraft() }, p, enabled = dirty)
        }
    ) {
        DialogTabs(p, listOf("General", "View", "Search"), tab, pageBg) { tab = it }
        Column(
            Modifier
                .fillMaxWidth()
                .border(1.dp, p.dialogBorder, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp, topEnd = 4.dp))
                .background(pageBg, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp, topEnd = 4.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (tab) {
                0 -> GeneralTab(p, pageBg, ::b, ::s, ::put, prefs, { prefs.clearRecentHistory() }) {
                    PrefKey.values().forEach { k -> put(k, k.def) }
                }
                1 -> ViewTab(p, pageBg, ::b, ::s, ::put, viewModeNow, onApplyViewToFolders, onResetFolders) {
                    PrefKey.values().filter { it.ordinal >= PrefKey.ALWAYS_ICONS.ordinal && it.ordinal <= PrefKey.TYPING.ordinal }.forEach { k -> put(k, k.def) }
                }
                else -> SearchTab(p, pageBg, ::b, ::put)
            }
        }
    }
}

@Composable
private fun ChoiceCheck(p: Win11Palette, label: String, checked: Boolean, indent: Dp = 0.dp, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Win11ChoiceRow(ui(label), p, Modifier.padding(start = indent), enabled = enabled, control = { Win11Checkbox(checked, null, p, enabled = enabled) }) { onChange(!checked) }
}

@Composable
private fun ChoiceRadio(p: Win11Palette, label: String, selected: Boolean, indent: Dp = 0.dp, enabled: Boolean = true, onClick: () -> Unit) {
    Win11ChoiceRow(ui(label), p, Modifier.padding(start = indent), enabled = enabled, control = { Win11RadioButton(selected, null, p, enabled = enabled) }, onClick = onClick)
}

@Composable
private fun GeneralTab(
    p: Win11Palette, pageBg: Color,
    b: (PrefKey) -> Boolean, s: (PrefKey) -> String, put: (PrefKey, Any) -> Unit,
    prefs: ExplorerPrefs, onClearHistory: () -> Unit, onRestore: () -> Unit
) {
    var cleared by remember { mutableStateOf(false) }
    Text(ui("Open File Explorer to:"), color = p.textPrimary, fontSize = 12.5.sp)
    Win11ComboBox(
        valueLabel = ui(if (s(PrefKey.OPEN_TO) == "device") "This PC" else "Home"),
        options = listOf("home" to ui("Home"), "device" to ui("This PC")),
        onSelect = { put(PrefKey.OPEN_TO, it) }, p = p, modifier = Modifier.fillMaxWidth()
    )
    GroupBox(p, "Browse folders", pageBg) {
        ChoiceRadio(p, "Open each folder in the same window", b(PrefKey.SAME_WINDOW)) { put(PrefKey.SAME_WINDOW, true) }
        ChoiceRadio(p, "Open each folder in its own window", !b(PrefKey.SAME_WINDOW)) { put(PrefKey.SAME_WINDOW, false) }
    }
    GroupBox(p, "Click items as follows", pageBg) {
        ChoiceRadio(p, "Single-click to open an item (point to select)", b(PrefKey.SINGLE_CLICK)) { put(PrefKey.SINGLE_CLICK, true) }
        ChoiceRadio(p, "Underline icon titles consistent with my browser", s(PrefKey.UNDERLINE) == "browser", indent = 24.dp, enabled = b(PrefKey.SINGLE_CLICK)) { put(PrefKey.UNDERLINE, "browser") }
        ChoiceRadio(p, "Underline icon titles only when I point at them", s(PrefKey.UNDERLINE) == "hover", indent = 24.dp, enabled = b(PrefKey.SINGLE_CLICK)) { put(PrefKey.UNDERLINE, "hover") }
        ChoiceRadio(p, "Double-click to open an item (single-click to select)", !b(PrefKey.SINGLE_CLICK)) { put(PrefKey.SINGLE_CLICK, false) }
    }
    GroupBox(p, "Privacy", pageBg) {
        ChoiceCheck(p, "Show recently used files in Quick access", b(PrefKey.SHOW_RECENT)) { put(PrefKey.SHOW_RECENT, it) }
        ChoiceCheck(p, "Show frequently used folders in Quick access", b(PrefKey.SHOW_FREQUENT)) { put(PrefKey.SHOW_FREQUENT, it) }
        ChoiceCheck(p, "Show recommended section", b(PrefKey.SHOW_RECOMMENDED)) { put(PrefKey.SHOW_RECOMMENDED, it) }
        ChoiceCheck(p, "Show files from Office.com", b(PrefKey.ACCOUNT_INSIGHTS)) { put(PrefKey.ACCOUNT_INSIGHTS, it) }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ui("Clear File Explorer history"), color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
            Win11Button(if (cleared) ui("Cleared") else ui("Clear"), { onClearHistory(); cleared = true }, p, enabled = !cleared)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Win11Button(ui("Restore Defaults"), onRestore, p)
    }
}

@Composable
private fun ViewTab(
    p: Win11Palette, pageBg: Color,
    b: (PrefKey) -> Boolean, s: (PrefKey) -> String, put: (PrefKey, Any) -> Unit,
    viewModeNow: ExplorerViewMode, onApply: (ExplorerViewMode) -> Unit, onReset: () -> Unit, onRestore: () -> Unit
) {
    GroupBox(p, "Folder views", pageBg) {
        Text(
            ui("You can apply the view (such as Details or Icons) that you are using for this folder to all folders of this type."),
            color = p.textPrimary, fontSize = 12.5.sp, lineHeight = 17.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Win11Button(ui("Apply to Folders"), { onApply(viewModeNow) }, p)
            Win11Button(ui("Reset Folders"), onReset, p)
        }
    }
    Text(ui("Advanced settings:"), color = p.textPrimary, fontSize = 12.5.sp)

    val listScroll = rememberScrollState()
    Box(
        Modifier
            .fillMaxWidth()
            .height(280.dp)
            .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp))
            .background(pageBg, RoundedCornerShape(4.dp))
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(listScroll).padding(horizontal = 6.dp, vertical = 4.dp)) {
            // Tree header: "Files and Folders"
            Row(Modifier.padding(vertical = 4.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                PngIcon(res = fileIconRes(true, ""), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(ui("Files and Folders"), color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }
            val ind = 20.dp
            ChoiceCheck(p, "Always show icons, never thumbnails", b(PrefKey.ALWAYS_ICONS), ind) { put(PrefKey.ALWAYS_ICONS, it) }
            ChoiceCheck(p, "Always show menus", b(PrefKey.ALWAYS_MENUS), ind) { put(PrefKey.ALWAYS_MENUS, it) }
            ChoiceCheck(p, "Display file icon on thumbnails", b(PrefKey.ICON_ON_THUMBS), ind) { put(PrefKey.ICON_ON_THUMBS, it) }
            ChoiceCheck(p, "Display file size information in folder tips", b(PrefKey.FOLDER_TIPS_SIZE), ind) { put(PrefKey.FOLDER_TIPS_SIZE, it) }
            ChoiceCheck(p, "Display the full path in the title bar", b(PrefKey.FULL_PATH_TITLE), ind) { put(PrefKey.FULL_PATH_TITLE, it) }
            Text(ui("Hidden files and folders"), color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.padding(start = ind + 4.dp, top = 4.dp, bottom = 2.dp))
            ChoiceRadio(p, "Don't show hidden files, folders, or drives", !b(PrefKey.SHOW_HIDDEN), ind + 24.dp) { put(PrefKey.SHOW_HIDDEN, false) }
            ChoiceRadio(p, "Show hidden files, folders, and drives", b(PrefKey.SHOW_HIDDEN), ind + 24.dp) { put(PrefKey.SHOW_HIDDEN, true) }
            ChoiceCheck(p, "Hide empty drives", b(PrefKey.HIDE_EMPTY_DRIVES), ind) { put(PrefKey.HIDE_EMPTY_DRIVES, it) }
            ChoiceCheck(p, "Hide extensions for known file types", b(PrefKey.HIDE_EXTENSIONS), ind) { put(PrefKey.HIDE_EXTENSIONS, it) }
            ChoiceCheck(p, "Hide folder merge conflicts", b(PrefKey.HIDE_MERGE_CONFLICTS), ind) { put(PrefKey.HIDE_MERGE_CONFLICTS, it) }
            ChoiceCheck(p, "Hide protected operating system files (Recommended)", b(PrefKey.HIDE_PROTECTED), ind) { put(PrefKey.HIDE_PROTECTED, it) }
            ChoiceCheck(p, "Launch folder windows in a separate process", b(PrefKey.SEPARATE_PROCESS), ind) { put(PrefKey.SEPARATE_PROCESS, it) }
            ChoiceCheck(p, "Restore previous folder windows at logon", b(PrefKey.RESTORE_WINDOWS), ind) { put(PrefKey.RESTORE_WINDOWS, it) }
            ChoiceCheck(p, "Show drive letters", b(PrefKey.SHOW_DRIVE_LETTERS), ind) { put(PrefKey.SHOW_DRIVE_LETTERS, it) }
            ChoiceCheck(p, "Show encrypted or compressed NTFS files in color", b(PrefKey.COLOR_COMPRESSED), ind) { put(PrefKey.COLOR_COMPRESSED, it) }
            ChoiceCheck(p, "Show pop-up description for folder and desktop items", b(PrefKey.POPUP_DESC), ind) { put(PrefKey.POPUP_DESC, it) }
            ChoiceCheck(p, "Show preview handlers in preview pane", b(PrefKey.PREVIEW_HANDLERS), ind) { put(PrefKey.PREVIEW_HANDLERS, it) }
            ChoiceCheck(p, "Show status bar", b(PrefKey.STATUS_BAR), ind) { put(PrefKey.STATUS_BAR, it) }
            ChoiceCheck(p, "Show sync provider notifications", b(PrefKey.SYNC_NOTIFICATIONS), ind) { put(PrefKey.SYNC_NOTIFICATIONS, it) }
            ChoiceCheck(p, "Use check boxes to select items", b(PrefKey.CHECK_BOXES), ind) { put(PrefKey.CHECK_BOXES, it) }
            ChoiceCheck(p, "Use Sharing Wizard (Recommended)", b(PrefKey.SHARING_WIZARD), ind) { put(PrefKey.SHARING_WIZARD, it) }
            Text(ui("When typing into list view"), color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.padding(start = ind + 4.dp, top = 4.dp, bottom = 2.dp))
            ChoiceRadio(p, "Select the typed item in the view", s(PrefKey.TYPING) == "select", ind + 24.dp) { put(PrefKey.TYPING, "select") }
            ChoiceRadio(p, "Automatically type into the Search Box", s(PrefKey.TYPING) == "search", ind + 24.dp) { put(PrefKey.TYPING, "search") }
        }
        Win11Scrollbar(listScroll, p, Modifier.align(Alignment.CenterEnd))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Win11Button(ui("Restore Defaults"), onRestore, p)
    }
}

/** Placeholder page – the screenshots didn't include the Search tab, so only the controls are stored. */
@Composable
private fun SearchTab(p: Win11Palette, pageBg: Color, b: (PrefKey) -> Boolean, put: (PrefKey, Any) -> Unit) {
    GroupBox(p, "How to search", pageBg) {
        ChoiceCheck(p, "Don't use the index when searching in file folders for system files (searches might take longer)", b(PrefKey.SEARCH_NO_INDEX)) { put(PrefKey.SEARCH_NO_INDEX, it) }
        Text(ui("Placeholder: connect to the search service."), color = p.textTertiary, fontSize = 11.5.sp, modifier = Modifier.padding(start = 4.dp, top = 2.dp))
    }
    GroupBox(p, "When searching non-indexed locations:", pageBg) {
        ChoiceCheck(p, "Include system directories", b(PrefKey.SEARCH_SYSTEM_DIRS)) { put(PrefKey.SEARCH_SYSTEM_DIRS, it) }
        ChoiceCheck(p, "Include compressed files (ZIP, CAB...)", b(PrefKey.SEARCH_COMPRESSED)) { put(PrefKey.SEARCH_COMPRESSED, it) }
        ChoiceCheck(p, "Always search file names and contents (this might take several minutes)", b(PrefKey.SEARCH_ALWAYS_CONTENTS)) { put(PrefKey.SEARCH_ALWAYS_CONTENTS, it) }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Properties   ·   General | Security | Details | Previous Versions   (shot 35)
// ════════════════════════════════════════════════════════════════════════════

private val FullDate = SimpleDateFormat("EEEE, MMMM d, yyyy, h:mm:ss a", Locale.getDefault())

private data class FileTimes(val created: Long?, val modified: Long, val accessed: Long?)

private fun readTimes(f: File): FileTimes {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            val a = java.nio.file.Files.readAttributes(f.toPath(), java.nio.file.attribute.BasicFileAttributes::class.java)
            return FileTimes(a.creationTime().toMillis(), a.lastModifiedTime().toMillis(), a.lastAccessTime().toMillis())
        }
    }
    return FileTimes(null, f.lastModified(), null)
}

@Composable
internal fun Win11PropertiesDialog(
    target: RealFileItem,
    volumes: List<ExplorerVolume>,
    isDark: Boolean,
    onDismiss: () -> Unit,
    /** Return true when the rename (or hidden-flag change) succeeded. Called with the full new name. */
    onRename: (File, String) -> Boolean,
    onChangeOpensWith: () -> Unit,
    /** Opens the older Properties window (change icon, shortcut options …). */
    onAdvanced: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    val file = target.file
    var tab by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(target.name) }
    var hidden by remember { mutableStateOf(file.name.startsWith(".")) }
    var readOnly by remember { mutableStateOf(!file.canWrite()) }
    val stats by produceState<ExplorerFileOps.Stats?>(null, file.absolutePath) { value = ExplorerFileOps.stats(file) }
    val times = remember(file.absolutePath) { readTimes(file) }
    val sizeBytes = if (target.isDirectory) stats?.bytes else target.size
    val onDisk = sizeBytes?.let { ((it + 4095) / 4096) * 4096 }
    val pageBg = p.dialogField
    val kind = when {
        target.isDirectory -> ui("File folder")
        target.extension.isEmpty() -> ui("File")
        else -> "${target.extension.uppercase()} ${ui("File")} (.${target.extension})"
    }

    fun commit(): Boolean {
        val base = name.trim()
        val finalName = if (hidden && !base.startsWith(".")) ".$base" else if (!hidden && base.startsWith(".") && file.name.startsWith(".")) base.removePrefix(".") else base
        var ok = true
        if (finalName != file.name) ok = onRename(file, finalName)
        val current = if (ok && finalName != file.name) File(file.parentFile, finalName) else file
        if (readOnly != !current.canWrite()) runCatching { current.setWritable(!readOnly, false) }
        return ok
    }

    Win11DialogFrame(
        isDark = isDark,
        title = "${target.name} Properties",
        onDismiss = onDismiss,
        titleIcon = { PngIcon(res = fileIconRes(target.isDirectory, target.extension), modifier = Modifier.padding(end = 8.dp).size(16.dp)) },
        footer = {
            Win11Button(ui("OK"), { if (commit()) onDismiss() }, p, isDefault = true)
            Win11Button(ui("Cancel"), onDismiss, p)
            Win11Button(ui("Apply"), { commit() }, p)
        }
    ) {
        DialogTabs(p, listOf("General", "Security", "Details", "Previous Versions"), tab, pageBg) { tab = it }
        Column(
            Modifier
                .fillMaxWidth()
                .border(1.dp, p.dialogBorder, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp, topEnd = 4.dp))
                .background(pageBg, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp, topEnd = 4.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (tab) {
                0 -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PngIcon(res = fileIconRes(target.isDirectory, target.extension), modifier = Modifier.size(36.dp))
                        Spacer(Modifier.width(12.dp))
                        Box(
                            Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(4.dp))
                                .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = name, onValueChange = { name = it }, singleLine = true,
                                textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(p.accent), modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    PropRule(p)
                    PropLine(p, "Type of file:", kind)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { PropLine(p, "Opens with:", ui("Default app")) }
                        if (!target.isDirectory) Win11Button(ui("Change…"), onChangeOpensWith, p)
                    }
                    PropRule(p)
                    PropLine(p, "Location:", ExplorerVolumes.windowsPath(volumes, file.parentFile ?: file))
                    PropLine(p, "Size:", sizeBytes?.let { "${formatFileSize(it)} (${"%,d".format(it)} bytes)" } ?: ui("Calculating…"))
                    PropLine(p, "Size on disk:", onDisk?.let { "${formatFileSize(it)} (${"%,d".format(it)} bytes)" } ?: ui("Calculating…"))
                    if (target.isDirectory) {
                        PropLine(p, "Contains:", stats?.let { "${it.files} ${ui("Files")}, ${it.folders} ${ui("Folders")}" } ?: ui("Calculating…"))
                    }
                    PropRule(p)
                    times.created?.let { PropLine(p, "Created:", FullDate.format(Date(it))) }
                    PropLine(p, "Modified:", FullDate.format(Date(times.modified)))
                    times.accessed?.let { PropLine(p, "Accessed:", FullDate.format(Date(it))) }
                    PropRule(p)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(ui("Attributes:"), color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.width(96.dp))
                        Column(Modifier.weight(1f)) {
                            ChoiceCheck(p, "Read-only", readOnly) { readOnly = it }
                            ChoiceCheck(p, "Hidden", hidden) { hidden = it }
                        }
                        Win11Button(ui("Advanced…"), onAdvanced, p)
                    }
                }
                1 -> {
                    Text(ui("Permissions on this item"), color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    ChoiceCheck(p, "Read", file.canRead(), enabled = false) {}
                    ChoiceCheck(p, "Write", file.canWrite(), enabled = false) {}
                    ChoiceCheck(p, "Execute", file.canExecute(), enabled = false) {}
                    Text(ui("Placeholder: owner and access-control editing will be connected to the permission system."), color = p.textTertiary, fontSize = 11.5.sp)
                }
                2 -> {
                    val dims = remember(file.absolutePath) {
                        if (!target.isDirectory && target.extension in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")) {
                            runCatching {
                                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                BitmapFactory.decodeFile(file.absolutePath, o)
                                if (o.outWidth > 0) "${o.outWidth} x ${o.outHeight}" else null
                            }.getOrNull()
                        } else null
                    }
                    PropLine(p, "Name:", target.name, 120.dp)
                    PropLine(p, "Item type:", kind, 120.dp)
                    PropLine(p, "Folder path:", ExplorerVolumes.windowsPath(volumes, file.parentFile ?: file), 120.dp)
                    sizeBytes?.let { PropLine(p, "Size:", formatFileSize(it), 120.dp) }
                    dims?.let { PropLine(p, "Dimensions:", it, 120.dp) }
                    times.created?.let { PropLine(p, "Date created:", FullDate.format(Date(it)), 120.dp) }
                    PropLine(p, "Date modified:", FullDate.format(Date(times.modified)), 120.dp)
                    PropLine(p, "Attributes:", buildList {
                        if (!file.canWrite()) add("R")
                        if (file.name.startsWith(".")) add("H")
                        if (target.isDirectory) add("D") else add("A")
                    }.joinToString(""), 120.dp)
                    PropLine(p, "Availability:", ui("Available offline"), 120.dp)
                }
                else -> {
                    Text(ui("Previous versions come from restore points or backups."), color = p.textPrimary, fontSize = 12.5.sp)
                    Text(ui("There are no previous versions available."), color = p.textTertiary, fontSize = 12.5.sp)
                }
            }
        }
    }
}

@Composable
private fun PropRule(p: Win11Palette) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
}

@Composable
private fun PropLine(p: Win11Palette, label: String, value: String, labelWidth: Dp = 96.dp) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.Top) {
        Text(ui(label), color = p.textSecondary, fontSize = 12.5.sp, modifier = Modifier.width(labelWidth))
        Text(value, color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Delete confirmation  (Win11 style: question + Yes / No)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11DeleteDialog(
    targets: List<File>,
    permanent: Boolean,
    isDark: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    val single = targets.size == 1
    val title = when {
        !single -> "Delete multiple items"
        targets[0].isDirectory -> "Delete folder"
        else -> "Delete file"
    }
    val what = when {
        !single -> "these ${targets.size} items"
        targets[0].isDirectory -> "this folder"
        else -> "this file"
    }
    Win11DialogFrame(
        isDark = isDark,
        title = title,
        onDismiss = onDismiss,
        footer = {
            Win11Button(ui("Yes"), onConfirm, p, isDefault = true)
            Win11Button(ui("No"), onDismiss, p)
        }
    ) {
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
            if (single) {
                PngIcon(res = fileIconRes(targets[0].isDirectory, targets[0].extension), modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (permanent) "${ui("Are you sure you want to permanently delete")} $what?"
                    else "${ui("Are you sure you want to move")} $what ${ui("to the Recycle Bin?")}",
                    color = p.textPrimary, fontSize = 13.sp, lineHeight = 18.sp
                )
                if (single) {
                    Spacer(Modifier.height(8.dp))
                    Text(targets[0].name, color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (permanent) {
                    Spacer(Modifier.height(8.dp))
                    Text(ui("This can't be undone."), color = p.textTertiary, fontSize = 12.sp)
                }
            }
        }
    }
}
