package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import androidx.compose.material3.Surface
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupPositionProvider
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ClipboardPaste
import fluent.ui.system.icons.regular.Copy
import fluent.ui.system.icons.regular.Cut
import fluent.ui.system.icons.regular.Delete
import fluent.ui.system.icons.regular.Document
import fluent.ui.system.icons.regular.Eye
import fluent.ui.system.icons.regular.FolderAdd
import fluent.ui.system.icons.regular.Info
import fluent.ui.system.icons.regular.Link
import fluent.ui.system.icons.regular.Open
import fluent.ui.system.icons.regular.Rename
import fluent.ui.system.icons.regular.SelectAllOn
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.HostedPopup
import io.github.norbertweb.bluebird.ui.components.menuElevation
import io.github.norbertweb.bluebird.ui.components.menuHaze
import kotlin.math.roundToInt

// ════════════════════════════════════════════════════════════════════════════
//  Windows 11 flyout / context-menu primitives
//
//  Measured from the screenshots:
//    • 8dp corner radius, 1dp border, soft shadow
//    • 4dp inset around the item column, items with 4dp radius and a subtle hover fill
//    • 16dp glyphs, 13.5sp label, shortcut hint right-aligned in the tertiary colour
//    • top "icon row" (Cut · Copy · Rename · Share · Delete) above a hairline
//    • "Show more options  Shift+F10" as the last row, which swaps in the classic menu
// ════════════════════════════════════════════════════════════════════════════

/** Where a flyout opens: a tap point (context menu) or the bottom-right corner of a button. */
@Composable
internal fun Win11Flyout(
    position: Offset,
    isDark: Boolean,
    onDismiss: () -> Unit,
    width: Dp = Win11Metrics.MenuWidth,
    alignEnd: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Win11Palettes.of(isDark)
    val anchor = IntOffset(position.x.roundToInt(), position.y.roundToInt())
    HostedPopup(
        popupPositionProvider = object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                // Same rule Windows uses: pin the top-left corner to the pointer, flip to the other
                // side of it (never slide along an edge) when the menu would leave the window.
                val margin = 8
                val startX = if (alignEnd) anchor.x - popupContentSize.width else anchor.x
                val x = when {
                    startX + popupContentSize.width <= windowSize.width - margin && startX >= margin -> startX
                    alignEnd -> margin
                    else -> anchor.x - popupContentSize.width
                }
                val fitsBelow = anchor.y + popupContentSize.height <= windowSize.height - margin
                val y = if (fitsBelow) anchor.y else anchor.y - popupContentSize.height
                return IntOffset(
                    x.coerceIn(margin, (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)),
                    y.coerceIn(margin, (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin))
                )
            }
        },
        onDismissRequest = onDismiss
    ) {
        Surface(
            modifier = Modifier
                .width(width)
                .menuHaze(isDark, RoundedCornerShape(Win11Metrics.FlyoutRadius)),
            shape = RoundedCornerShape(Win11Metrics.FlyoutRadius),
            color = p.menuBg.copy(alpha = 0.98f),
            shadowElevation = menuElevation(),
            border = BorderStroke(1.dp, p.menuBorder)
        ) {
            Column(
                Modifier
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                content = content
            )
        }
    }
}

enum class MenuMark { None, Check, Dot }

@Composable
internal fun Win11MenuItem(
    label: String,
    p: Win11Palette,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    shortcut: String? = null,
    chevron: Boolean = false,
    mark: MenuMark = MenuMark.None,
    marked: Boolean = false,
    enabled: Boolean = true,
    bold: Boolean = false,
    reserveIconSlot: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val textColor = if (enabled) p.textPrimary else p.textDisabled
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Win11Metrics.MenuItemHeight)
            .clip(RoundedCornerShape(4.dp))
            .background(if (hovered && enabled) p.menuHover else Color.Transparent)
            .hoverable(interaction)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (mark != MenuMark.None) {
            Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                if (marked) {
                    if (mark == MenuMark.Check) Icon(Win11Icons.Check, null, tint = textColor, modifier = Modifier.size(15.dp))
                    else Box(Modifier.size(6.dp).clip(CircleShape).background(textColor))
                }
            }
            Spacer(Modifier.width(12.dp))
        } else if (icon != null) {
            Icon(icon, null, tint = textColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(12.dp))
        } else if (reserveIconSlot) {
            Spacer(Modifier.width(28.dp))
        }
        Text(
            label,
            color = textColor,
            fontSize = 13.5.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (shortcut != null) {
            Spacer(Modifier.width(12.dp))
            Text(shortcut, color = if (enabled) p.textTertiary else p.textDisabled, fontSize = 12.sp, maxLines = 1)
        }
        if (chevron) {
            Spacer(Modifier.width(8.dp))
            Icon(Win11Icons.Chevron, null, tint = p.textSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
internal fun Win11MenuDivider(p: Win11Palette) {
    Spacer(
        Modifier
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(p.menuDivider)
    )
}

@Composable
internal fun Win11MenuHeader(label: String, p: Win11Palette) {
    Text(
        label,
        color = p.textTertiary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

private class IconCmd(val label: String, val icon: ImageVector, val enabled: Boolean, val onClick: () -> Unit)

/** Cut · Copy · Rename · Share · Delete – the icon strip at the very top of the Win11 menu. */
@Composable
private fun Win11MenuIconRow(p: Win11Palette, commands: List<IconCmd>) {
    Row(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
        commands.forEach { c ->
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (hovered && c.enabled) p.menuHover else Color.Transparent)
                    .hoverable(interaction)
                    .clickable(enabled = c.enabled, onClick = c.onClick),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(c.icon, c.label, tint = if (c.enabled) p.textPrimary else p.textDisabled, modifier = Modifier.size(18.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    c.label,
                    color = if (c.enabled) p.textSecondary else p.textDisabled,
                    fontSize = 10.5.sp,
                    maxLines = 1
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  File / folder context menu
// ════════════════════════════════════════════════════════════════════════════

/**
 * Modern Win11 menu with an expandable "Show more options" that swaps in the classic text menu.
 * Every row stays visible and is dimmed when it cannot apply (never hidden), as Explorer does.
 */
@Composable
internal fun Win11FileContextMenu(
    fileItem: RealFileItem,
    selectionCount: Int,
    /** True when the multi-selection contains a folder (a folder cannot be shared). */
    selectionHasFolder: Boolean = false,
    offset: Offset,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onOpenInNewTab: (() -> Unit)?,
    onOpenWith: (() -> Unit)?,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: (() -> Unit)?,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCompress: () -> Unit,
    onCopyPath: () -> Unit,
    onCreateShortcut: () -> Unit,
    onAddToFavorites: () -> Unit,
    onProperties: () -> Unit,
    onExtractAll: (() -> Unit)? = null,
    /** Inside a .zip: Windows shows a short, almost read-only menu (Open / Copy / Copy as path). */
    readOnly: Boolean = false
) {
    val p = Win11Palettes.of(isDark)
    val multi = selectionCount > 1
    var showMore by remember { mutableStateOf(false) }
    val openLabel = when {
        fileItem.isDirectory -> ui("Open")
        fileItem.extension in setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "mp3", "wav", "ogg", "flac", "aac", "m4a") -> ui("Play")
        fileItem.extension in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp") -> ui("Preview")
        else -> ui("Open")
    }
    fun run(action: () -> Unit): () -> Unit = { action(); onDismiss() }

    Win11Flyout(position = offset, isDark = isDark, onDismiss = onDismiss, width = if (showMore) 224.dp else Win11Metrics.MenuWidth) {
        if (multi) Win11MenuHeader("$selectionCount ${ui("items selected")}", p)

        if (readOnly) {
            Win11MenuIconRow(p, listOf(IconCmd(ui("Copy"), FluentIcons.Regular.Copy, true, run(onCopy))))
            Win11MenuDivider(p)
            Win11MenuItem(openLabel, p, icon = FluentIcons.Regular.Open, shortcut = "Enter", bold = true, onClick = run(onOpen))
            if (onOpenInNewTab != null) {
                Win11MenuItem(ui("Open in new tab"), p, icon = Win11Icons.Plus, enabled = !multi, onClick = run(onOpenInNewTab))
            }
            Win11MenuItem(ui("Copy as path"), p, icon = Win11Icons.CopyPath, shortcut = "Ctrl+Shift+C", onClick = run(onCopyPath))
        } else if (!showMore) {
            Win11MenuIconRow(
                p,
                listOf(
                    IconCmd(ui("Cut"), FluentIcons.Regular.Cut, true, run(onCut)),
                    IconCmd(ui("Copy"), FluentIcons.Regular.Copy, true, run(onCopy)),
                    // Windows 11: with several items selected Rename stays on (numbers them) and Share is
                    // available as long as there is no folder in the selection.
                    IconCmd(ui("Rename"), FluentIcons.Regular.Rename, true, run(onRename)),
                    IconCmd(ui("Share"), Win11Icons.Share, if (multi) !selectionHasFolder else !fileItem.isDirectory, run(onShare)),
                    IconCmd(ui("Delete"), FluentIcons.Regular.Delete, true, onDelete)
                )
            )
            Win11MenuDivider(p)
            Win11MenuItem(openLabel, p, icon = FluentIcons.Regular.Open, shortcut = "Enter", bold = true, onClick = run(onOpen))
            if (onOpenInNewTab != null) {
                Win11MenuItem(ui("Open in new tab"), p, icon = Win11Icons.Plus, enabled = !multi, onClick = run(onOpenInNewTab))
            }
            if (onOpenWith != null) {
                Win11MenuItem(ui("Open with"), p, icon = FluentIcons.Regular.Open, chevron = true, enabled = !multi, onClick = run(onOpenWith))
            }
            if (onPaste != null) {
                Win11MenuItem(ui("Paste"), p, icon = FluentIcons.Regular.ClipboardPaste, shortcut = "Ctrl+V", onClick = run(onPaste))
            }
            // "Extract All…" for a single .zip, exactly where Windows 11 puts it.
            if (onExtractAll != null) {
                Win11MenuItem(ui("Extract All…"), p, icon = Win11Icons.Compress, onClick = run(onExtractAll))
            }
            // Several items selected: Windows drops the single-item rows (Open with, Add to Favorites, …).
            if (!multi) {
                Win11MenuItem(ui("Add to Favorites"), p, icon = Win11Icons.Star, onClick = run(onAddToFavorites))
            }
            Win11MenuItem(ui("Compress to ZIP file"), p, icon = Win11Icons.Compress, onClick = run(onCompress))
            Win11MenuItem(ui("Copy as path"), p, icon = Win11Icons.CopyPath, shortcut = "Ctrl+Shift+C", onClick = run(onCopyPath))
            Win11MenuItem(ui("Properties"), p, icon = FluentIcons.Regular.Info, shortcut = "Alt+Enter", onClick = run(onProperties))
            Win11MenuDivider(p)
            Win11MenuItem(
                ui("Show more options"), p, icon = Win11Icons.MoreHorizontal, shortcut = "Shift+F10",
                onClick = { showMore = true }
            )
        } else {
            // Classic (Win10-style) menu: text only, bold default verb.
            Win11MenuItem(openLabel, p, bold = true, reserveIconSlot = false, onClick = run(onOpen))
            if (onOpenWith != null) Win11MenuItem(ui("Open with"), p, chevron = true, enabled = !multi, reserveIconSlot = false, onClick = run(onOpenWith))
            Win11MenuDivider(p)
            Win11MenuItem(ui("Cut"), p, reserveIconSlot = false, onClick = run(onCut))
            Win11MenuItem(ui("Copy"), p, reserveIconSlot = false, onClick = run(onCopy))
            if (onPaste != null) Win11MenuItem(ui("Paste"), p, reserveIconSlot = false, onClick = run(onPaste))
            Win11MenuDivider(p)
            Win11MenuItem(ui("Create shortcut"), p, enabled = !multi, reserveIconSlot = false, onClick = run(onCreateShortcut))
            Win11MenuItem(ui("Delete"), p, reserveIconSlot = false, onClick = onDelete)
            Win11MenuItem(ui("Rename"), p, reserveIconSlot = false, onClick = run(onRename))
            Win11MenuDivider(p)
            Win11MenuItem(ui("Properties"), p, reserveIconSlot = false, onClick = run(onProperties))
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Empty-space (background) context menu
// ════════════════════════════════════════════════════════════════════════════

internal val Win11SortFields = listOf("name" to "Name", "date" to "Date modified", "type" to "Type", "size" to "Size")

@Composable
internal fun Win11BackgroundContextMenu(
    offset: Offset,
    isDark: Boolean,
    hasPaste: Boolean,
    viewMode: ExplorerViewMode,
    sortBy: String,
    sortAscending: Boolean,
    showHidden: Boolean,
    onDismiss: () -> Unit,
    onSetViewMode: (ExplorerViewMode) -> Unit,
    onSortChange: (String, Boolean) -> Unit,
    onRefresh: () -> Unit,
    onPaste: () -> Unit,
    onNewFolder: () -> Unit,
    onNewTextFile: () -> Unit,
    onSelectAll: () -> Unit,
    onToggleHidden: () -> Unit,
    onProperties: () -> Unit,
    /** Inside a .zip: no New, no Properties, no classic menu. */
    readOnly: Boolean = false
) {
    val p = Win11Palettes.of(isDark)
    var section by remember { mutableStateOf<String?>(null) }
    var showMore by remember { mutableStateOf(false) }
    fun toggle(name: String) { section = if (section == name) null else name }
    fun run(action: () -> Unit): () -> Unit = { action(); onDismiss() }

    Win11Flyout(position = offset, isDark = isDark, onDismiss = onDismiss) {
        // View ▸
        Win11MenuItem(ui("View"), p, icon = Win11Icons.TilesView, chevron = true, onClick = { toggle("view") })
        if (section == "view") {
            ExplorerViewMode.MenuOrder.forEach { mode ->
                Win11MenuItem(ui(mode.label), p, mark = MenuMark.Dot, marked = viewMode == mode, onClick = run { onSetViewMode(mode) })
            }
        }
        // Sort by ▸
        Win11MenuItem(ui("Sort by"), p, icon = Win11Icons.Sort, chevron = true, onClick = { toggle("sort") })
        if (section == "sort") {
            Win11SortFields.forEach { (key, label) ->
                Win11MenuItem(ui(label), p, mark = MenuMark.Dot, marked = sortBy == key, onClick = run { onSortChange(key, sortAscending) })
            }
            Win11MenuDivider(p)
            Win11MenuItem(ui("Ascending"), p, mark = MenuMark.Dot, marked = sortAscending, onClick = run { onSortChange(sortBy, true) })
            Win11MenuItem(ui("Descending"), p, mark = MenuMark.Dot, marked = !sortAscending, onClick = run { onSortChange(sortBy, false) })
        }
        Win11MenuItem(ui("Refresh"), p, icon = FluentIcons.Regular.ArrowClockwise, shortcut = "F5", onClick = run(onRefresh))
        Win11MenuDivider(p)
        Win11MenuItem(ui("Paste"), p, icon = FluentIcons.Regular.ClipboardPaste, shortcut = "Ctrl+V", enabled = hasPaste, onClick = run(onPaste))
        // New ▸
        if (!readOnly) Win11MenuItem(ui("New"), p, icon = Win11Icons.PlusCircle, chevron = true, onClick = { toggle("new") })
        if (!readOnly && section == "new") {
            Win11MenuItem(ui("Folder"), p, icon = FluentIcons.Regular.FolderAdd, onClick = run(onNewFolder))
            Win11MenuItem(ui("Text Document"), p, icon = FluentIcons.Regular.Document, onClick = run(onNewTextFile))
        }
        Win11MenuItem(ui("Select all"), p, icon = FluentIcons.Regular.SelectAllOn, shortcut = "Ctrl+A", onClick = run(onSelectAll))
        Win11MenuItem(ui("Show hidden items"), p, icon = FluentIcons.Regular.Eye, mark = MenuMark.Check, marked = showHidden, onClick = run(onToggleHidden))
        if (!readOnly) {
            Win11MenuDivider(p)
            Win11MenuItem(ui("Properties"), p, icon = FluentIcons.Regular.Info, shortcut = "Alt+Enter", onClick = run(onProperties))
        }
        if (readOnly) {
            // nothing more: the zip folder has no classic menu
        } else if (!showMore) {
            Win11MenuDivider(p)
            Win11MenuItem(ui("Show more options"), p, icon = Win11Icons.MoreHorizontal, shortcut = "Shift+F10", onClick = { showMore = true })
        } else {
            Win11MenuDivider(p)
            Win11MenuHeader(ui("More options"), p)
            Win11MenuItem(ui("Create shortcut"), p, enabled = false, reserveIconSlot = false, onClick = {})
            Win11MenuItem(ui("Undo"), p, enabled = false, reserveIconSlot = false, onClick = {})
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Tab context menu (Close tab / Close other tabs / Close tabs to the right)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11TabContextMenu(
    offset: Offset,
    isDark: Boolean,
    canCloseOthers: Boolean,
    canCloseRight: Boolean,
    onDismiss: () -> Unit,
    onClose: () -> Unit,
    onCloseOthers: () -> Unit,
    onCloseRight: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    Win11Flyout(position = offset, isDark = isDark, onDismiss = onDismiss, width = 220.dp) {
        Win11MenuItem(ui("Close tab"), p, icon = Win11Icons.Close, shortcut = "Ctrl+W", onClick = { onClose(); onDismiss() })
        Win11MenuItem(ui("Close other tabs"), p, enabled = canCloseOthers, onClick = { onCloseOthers(); onDismiss() })
        Win11MenuItem(ui("Close tabs to the right"), p, enabled = canCloseRight, onClick = { onCloseRight(); onDismiss() })
    }
}
