package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fluent.ui.system.icons.FluentIcons
import fluent.ui.system.icons.regular.ArrowClockwise
import fluent.ui.system.icons.regular.ArrowLeft
import fluent.ui.system.icons.regular.ArrowUp
import fluent.ui.system.icons.regular.ChevronDown
import fluent.ui.system.icons.regular.ClipboardPaste
import fluent.ui.system.icons.regular.Copy
import fluent.ui.system.icons.regular.Cut
import fluent.ui.system.icons.regular.Delete
import fluent.ui.system.icons.regular.DiamondDismiss
import fluent.ui.system.icons.regular.Document
import fluent.ui.system.icons.regular.Eye
import fluent.ui.system.icons.regular.FolderAdd
import fluent.ui.system.icons.regular.Info
import fluent.ui.system.icons.regular.Link
import fluent.ui.system.icons.regular.Rename
import fluent.ui.system.icons.regular.Search
import fluent.ui.system.icons.regular.SelectAllOn
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.pluralText
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.wordprocessor.formatFileSize

// ════════════════════════════════════════════════════════════════════════════
//  Shared hover-aware icon button (Win11 "subtle" button: transparent → hover fill)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun W11IconButton(
    icon: ImageVector,
    description: String,
    p: Win11Palette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    size: androidx.compose.ui.unit.Dp = 34.dp,
    iconSize: androidx.compose.ui.unit.Dp = 16.dp,
    tint: Color? = null,
    onBounds: ((Rect) -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Win11Metrics.ControlRadius))
            .background(
                when {
                    !enabled -> Color.Transparent
                    pressed -> p.pressed
                    selected -> p.hover
                    hovered -> p.hover
                    else -> Color.Transparent
                }
            )
            .then(if (onBounds != null) Modifier.onGloballyPositioned { onBounds(it.boundsInWindow()) } else Modifier)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, description,
            tint = tint ?: if (enabled) p.textPrimary else p.textDisabled,
            modifier = Modifier.size(iconSize)
        )
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Tab strip  (shots: "Home ×  +", right-click → Close tab / Close other tabs / Close tabs to the right)
// ════════════════════════════════════════════════════════════════════════════

data class Win11TabInfo(val title: String, val iconRes: Int?)

@Composable
internal fun Win11TabStrip(
    tabs: List<Win11TabInfo>,
    activeIndex: Int,
    isDark: Boolean,
    width: Win11Width,
    onSelect: (Int) -> Unit,
    onClose: (Int) -> Unit,
    onNew: () -> Unit,
    onTabMenu: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    val tabWidth = if (width == Win11Width.Compact) 128.dp else 176.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Win11Metrics.TabStripHeight)
            .background(p.tabStrip)
            .padding(start = 8.dp, top = 4.dp, end = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.Bottom
        ) {
            tabs.forEachIndexed { index, tab ->
                val active = index == activeIndex
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                var origin by remember { mutableStateOf(Offset.Zero) }
                Row(
                    modifier = Modifier
                        .width(tabWidth)
                        .height(32.dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(
                            when {
                                active -> p.addressRow
                                hovered -> p.hover
                                else -> Color.Transparent
                            }
                        )
                        .onGloballyPositioned { origin = it.positionInWindow() }
                        .hoverable(interaction)
                        .pointerInput(index) {
                            detectTapGestures(
                                onTap = { onSelect(index) },
                                onLongPress = { onTabMenu(index, origin + it) }
                            )
                        }
                        .padding(start = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (tab.iconRes != null) {
                        Icon(painterResource(tab.iconRes), null, tint = Color.Unspecified, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Win11Icons.Home, null, tint = p.accent, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tab.title,
                        color = if (active) p.textPrimary else p.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // The × is always present on the active tab and on hover for the rest.
                    if (active || hovered || tabs.size > 1) {
                        W11IconButton(Win11Icons.Close, ui("Close tab"), p, onClick = { onClose(index) }, size = 24.dp, iconSize = 12.dp,
                            tint = if (active) p.textSecondary else p.textTertiary)
                    }
                }
            }
        }
        W11IconButton(Win11Icons.Plus, ui("New tab"), p, onClick = onNew, size = 30.dp, iconSize = 14.dp,
            modifier = Modifier.padding(start = 4.dp, bottom = 1.dp))
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Address row  ( ←  →  ⌄  ↑ | address box | search )
// ════════════════════════════════════════════════════════════════════════════

data class Win11Crumb(val label: String, val onClick: () -> Unit)

@Composable
internal fun Win11AddressRow(
    isDark: Boolean,
    width: Win11Width,
    canBack: Boolean,
    canForward: Boolean,
    canUp: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onUp: () -> Unit,
    onRefresh: () -> Unit,
    crumbs: List<Win11Crumb>,
    leadingIconRes: Int?,
    editablePath: String,
    onSubmitPath: (String) -> Unit,
    onChevron: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    searchHint: String,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    var compactSearchOpen by remember { mutableStateOf(false) }
    val searchShownAsField = width != Win11Width.Compact || compactSearchOpen || searchQuery.isNotEmpty()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Win11Metrics.AddressRowHeight)
            .background(p.addressRow)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val compactSearching = width == Win11Width.Compact && searchShownAsField
        if (!compactSearching) {
            W11IconButton(FluentIcons.Regular.ArrowLeft, ui("Back"), p, onBack, enabled = canBack)
            if (width != Win11Width.Compact) {
                W11IconButton(Win11Icons.Forward, ui("Forward"), p, onForward, enabled = canForward)
            }
            W11IconButton(FluentIcons.Regular.ArrowUp, ui("Up"), p, onUp, enabled = canUp)
            Spacer(Modifier.width(4.dp))
            Win11AddressBox(
                p = p,
                crumbs = crumbs,
                leadingIconRes = leadingIconRes,
                editablePath = editablePath,
                onSubmitPath = onSubmitPath,
                onChevron = onChevron,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f)
            )
        }
        if (searchShownAsField) {
            if (compactSearching) {
                W11IconButton(FluentIcons.Regular.ArrowLeft, ui("Back"), p, {
                    onSearchChange(""); compactSearchOpen = false
                })
            }
            Spacer(Modifier.width(if (compactSearching) 4.dp else 8.dp))
            Win11SearchBox(
                p = p, query = searchQuery, hint = searchHint, onChange = onSearchChange,
                autoFocus = compactSearchOpen,
                modifier = if (compactSearching) Modifier.weight(1f)
                else Modifier.width(if (width == Win11Width.Expanded) 260.dp else 180.dp)
            )
        } else {
            W11IconButton(FluentIcons.Regular.Search, ui("Search"), p, { compactSearchOpen = true })
        }
    }
}

@Composable
private fun Win11AddressBox(
    p: Win11Palette,
    crumbs: List<Win11Crumb>,
    leadingIconRes: Int?,
    editablePath: String,
    onSubmitPath: (String) -> Unit,
    onChevron: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier
) {
    var editing by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(TextFieldValue("")) }
    val focus = remember { FocusRequester() }
    val scroll = rememberScrollState()
    LaunchedEffect(crumbs.size, crumbs.lastOrNull()?.label) { scroll.animateScrollTo(scroll.maxValue) }
    LaunchedEffect(editing) {
        if (editing) {
            draft = TextFieldValue(editablePath, TextRange(0, editablePath.length))
            androidx.compose.runtime.withFrameNanos { }
            runCatching { focus.requestFocus() }
        }
    }

    Row(
        modifier = modifier
            .height(Win11Metrics.FieldHeight)
            .clip(RoundedCornerShape(Win11Metrics.ControlRadius))
            .background(p.fieldBg)
            .border(1.dp, if (editing) p.fieldBorderFocus else p.fieldBorder, RoundedCornerShape(Win11Metrics.ControlRadius))
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIconRes != null) {
            Icon(painterResource(leadingIconRes), null, tint = Color.Unspecified, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        if (editing) {
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                cursorBrush = SolidColor(p.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { editing = false; onSubmitPath(draft.text) }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .onFocusChanged { if (!it.isFocused && editing) editing = false }
                    .onKeyEvent {
                        if (it.type == KeyEventType.KeyDown && it.key == Key.Escape) { editing = false; true } else false
                    }
            )
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(scroll)
                    // Clicking the empty part of the bar switches to the editable path, as in Explorer.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { editing = true },
                verticalAlignment = Alignment.CenterVertically
            ) {
                crumbs.forEachIndexed { index, crumb ->
                    if (index > 0) {
                        Icon(Win11Icons.Chevron, null, tint = p.textTertiary, modifier = Modifier.size(12.dp))
                    }
                    val interaction = remember { MutableInteractionSource() }
                    val hovered by interaction.collectIsHoveredAsState()
                    Text(
                        ui(crumb.label),
                        color = p.textPrimary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (hovered) p.hover else Color.Transparent)
                            .hoverable(interaction)
                            .clickable(interactionSource = interaction, indication = null, onClick = crumb.onClick)
                            .padding(horizontal = 6.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.width(24.dp))
            }
        }
        W11IconButton(FluentIcons.Regular.ChevronDown, ui("Show commands"), p, onChevron, size = 28.dp, iconSize = 12.dp, tint = p.textSecondary)
        W11IconButton(FluentIcons.Regular.ArrowClockwise, ui("Refresh"), p, onRefresh, size = 28.dp, iconSize = 14.dp, tint = p.textSecondary,
            modifier = Modifier.padding(end = 2.dp))
    }
}

@Composable
private fun Win11SearchBox(
    p: Win11Palette,
    query: String,
    hint: String,
    onChange: (String) -> Unit,
    autoFocus: Boolean,
    modifier: Modifier
) {
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            androidx.compose.runtime.withFrameNanos { }
            runCatching { focus.requestFocus() }
        }
    }
    val line by animateDpAsState(if (focused) 2.dp else 0.dp, label = "w11SearchLine")
    Box(
        modifier = modifier
            .height(Win11Metrics.FieldHeight)
            .clip(RoundedCornerShape(Win11Metrics.ControlRadius))
            .background(p.fieldBg)
            .border(1.dp, p.fieldBorder, RoundedCornerShape(Win11Metrics.ControlRadius))
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(hint, color = p.textTertiary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }
                )
            }
            if (query.isNotEmpty()) {
                W11IconButton(FluentIcons.Regular.DiamondDismiss, ui("Clear search"), p, { onChange("") }, size = 26.dp, iconSize = 13.dp, tint = p.textSecondary)
            }
            Icon(FluentIcons.Regular.Search, null, tint = p.textSecondary, modifier = Modifier.padding(horizontal = 6.dp).size(14.dp))
        }
        // WinUI's text box shows a 2dp accent underline while focused.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(line).background(p.accent))
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Command bar  (shots: ⊕ New | ✂ ⧉ 📋 ⌸ ⇪ 🗑 | ⇅ Sort ⌄ | ▭ View ⌄ | ⋯ ………… Details)
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun CmdButton(
    p: Win11Palette,
    icon: ImageVector,
    label: String?,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dropdown: Boolean = false,
    selected: Boolean = false,
    accentIcon: Boolean = false,
    onBounds: ((Rect) -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    val tint = when {
        !enabled -> p.textDisabled
        accentIcon -> p.accent
        else -> p.textPrimary
    }
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(Win11Metrics.ControlRadius))
            .background(
                when {
                    !enabled -> Color.Transparent
                    pressed -> p.pressed
                    hovered || selected -> p.hover
                    else -> Color.Transparent
                }
            )
            .then(if (onBounds != null) Modifier.onGloballyPositioned { onBounds(it.boundsInWindow()) } else Modifier)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = if (label == null && !dropdown) 9.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(16.dp))
        if (label != null) {
            Spacer(Modifier.width(6.dp))
            Text(label, color = if (enabled) p.textPrimary else p.textDisabled, fontSize = 13.sp, maxLines = 1)
        }
        if (dropdown) {
            Spacer(Modifier.width(if (label != null) 4.dp else 2.dp))
            Icon(FluentIcons.Regular.ChevronDown, null, tint = if (enabled) p.textSecondary else p.textDisabled, modifier = Modifier.size(10.dp))
        }
    }
}

@Composable
private fun CmdDivider(p: Win11Palette) {
    Box(
        Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(20.dp)
            .background(p.divider)
    )
}

@Composable
internal fun Win11CommandBar(
    isDark: Boolean,
    width: Win11Width,
    hasSelection: Boolean,
    isSingleSelection: Boolean,
    selectionIsFile: Boolean,
    clipboardActive: Boolean,
    viewMode: ExplorerViewMode,
    selectionMode: Boolean,
    extractAllVisible: Boolean,
    /** Inside a .zip: Cut / Rename / Share / Delete / New / Properties are not offered. */
    readOnly: Boolean = false,
    sortBy: String,
    sortAscending: Boolean,
    showHidden: Boolean,
    showExtensions: Boolean,
    useCheckBoxes: Boolean,
    navVisible: Boolean,
    detailsVisible: Boolean,
    detailsAvailable: Boolean,
    onNewFolder: () -> Unit,
    onNewTextFile: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onSortChange: (String, Boolean) -> Unit,
    onSetViewMode: (ExplorerViewMode) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    onInvertSelection: () -> Unit,
    onToggleSelectionMode: () -> Unit,
    onExtractAll: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleExtensions: () -> Unit,
    onToggleCheckBoxes: () -> Unit,
    onToggleNav: () -> Unit,
    onToggleDetails: () -> Unit,
    onProperties: () -> Unit,
    onOptions: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    val compact = width == Win11Width.Compact
    val expanded = width == Win11Width.Expanded

    var openMenu by remember { mutableStateOf<String?>(null) }
    var newBounds by remember { mutableStateOf(Rect.Zero) }
    var sortBounds by remember { mutableStateOf(Rect.Zero) }
    var viewBounds by remember { mutableStateOf(Rect.Zero) }
    var moreBounds by remember { mutableStateOf(Rect.Zero) }
    fun close() { openMenu = null }
    fun act(a: () -> Unit): () -> Unit = { onInteraction(); a() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Win11Metrics.CommandBarHeight)
            .background(p.commandBar)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The left group scrolls rather than clips if a very narrow window still can't fit it.
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CmdButton(
                p, Win11Icons.PlusCircle, if (compact) null else ui("New"), ui("New"),
                onClick = { onInteraction(); openMenu = "new" }, dropdown = true, accentIcon = true, enabled = !readOnly,
                onBounds = { newBounds = it }
            )
            CmdDivider(p)
            CmdButton(p, FluentIcons.Regular.Cut, null, ui("Cut"), act(onCut), enabled = hasSelection && !readOnly)
            CmdButton(p, FluentIcons.Regular.Copy, null, ui("Copy"), act(onCopy), enabled = hasSelection)
            CmdButton(p, FluentIcons.Regular.ClipboardPaste, null, ui("Paste"), act(onPaste), enabled = clipboardActive)
            // Rename and Share are the first tools to disappear on small windows (they live in "…").
            if (!compact) {
                CmdButton(p, FluentIcons.Regular.Rename, null, ui("Rename"), act(onRename), enabled = hasSelection && !readOnly)
                CmdButton(p, Win11Icons.Share, null, ui("Share"), act(onShare), enabled = hasSelection && selectionIsFile && !readOnly)
            }
            CmdButton(p, FluentIcons.Regular.Delete, null, ui("Delete"), act(onDelete), enabled = hasSelection && !readOnly)
            // Explorer shows "Extract all" when a .zip is selected or you are inside one.
            if (extractAllVisible) {
                CmdDivider(p)
                CmdButton(p, Win11Icons.Compress, if (compact) null else ui("Extract all"), ui("Extract all"), act(onExtractAll))
            }

            if (!compact) {
                CmdDivider(p)
                CmdButton(
                    p, Win11Icons.Sort, if (expanded) ui("Sort") else null, ui("Sort"),
                    onClick = { onInteraction(); openMenu = "sort" }, dropdown = true, onBounds = { sortBounds = it }
                )
                CmdButton(
                    p, if (viewMode.isGrid) Win11Icons.TilesView else Win11Icons.ListView,
                    if (expanded) ui("View") else null, ui("View"),
                    onClick = { onInteraction(); openMenu = "view" }, dropdown = true, onBounds = { viewBounds = it }
                )
            }
            CmdButton(
                p, Win11Icons.MoreHorizontal, null, ui("See more"),
                onClick = { onInteraction(); openMenu = "more" }, onBounds = { moreBounds = it }
            )
        }
        if (expanded && detailsAvailable) {
            CmdButton(
                p, Win11Icons.DetailsPane, ui("Details"), ui("Details"),
                onClick = act(onToggleDetails), selected = detailsVisible
            )
        }
    }

    // ── Flyouts ────────────────────────────────────────────────────────────
    val below = 2f
    if (openMenu == "new") {
        Win11Flyout(Offset(newBounds.left, newBounds.bottom + below), isDark, onDismiss = ::close, width = 200.dp) {
            Win11MenuItem(ui("Folder"), p, icon = FluentIcons.Regular.FolderAdd, onClick = { close(); onNewFolder() })
            Win11MenuItem(ui("Text Document"), p, icon = FluentIcons.Regular.Document, onClick = { close(); onNewTextFile() })
            Win11MenuDivider(p)
            Win11MenuItem(ui("Shortcut"), p, icon = FluentIcons.Regular.Link, enabled = false, onClick = {})
        }
    }
    if (openMenu == "sort") {
        Win11Flyout(Offset(sortBounds.left, sortBounds.bottom + below), isDark, onDismiss = ::close, width = 210.dp) {
            Win11SortItems(p, sortBy, sortAscending, onSortChange) { close() }
        }
    }
    if (openMenu == "view") {
        Win11Flyout(Offset(viewBounds.left, viewBounds.bottom + below), isDark, onDismiss = ::close, width = 220.dp) {
            Win11ViewItems(
                p, viewMode, navVisible, detailsVisible && detailsAvailable, useCheckBoxes, showExtensions, showHidden,
                onSetViewMode, onToggleNav, onToggleDetails, onToggleCheckBoxes, onToggleExtensions, onToggleHidden
            ) { close() }
        }
    }
    if (openMenu == "more") {
        var section by remember { mutableStateOf<String?>(null) }
        Win11Flyout(Offset(moreBounds.right, moreBounds.bottom + below), isDark, onDismiss = ::close, width = 224.dp, alignEnd = true) {
            if (compact) {
                Win11MenuItem(ui("Rename"), p, icon = FluentIcons.Regular.Rename, enabled = hasSelection && !readOnly, onClick = { close(); onRename() })
                Win11MenuItem(ui("Share"), p, icon = Win11Icons.Share, enabled = hasSelection && selectionIsFile && !readOnly, onClick = { close(); onShare() })
                Win11MenuDivider(p)
                Win11MenuItem(ui("Sort"), p, icon = Win11Icons.Sort, chevron = true, onClick = { section = if (section == "sort") null else "sort" })
                if (section == "sort") Win11SortItems(p, sortBy, sortAscending, onSortChange) { close() }
                Win11MenuItem(ui("View"), p, icon = Win11Icons.TilesView, chevron = true, onClick = { section = if (section == "view") null else "view" })
                if (section == "view") {
                    Win11ViewItems(
                        p, viewMode, navVisible, false, useCheckBoxes, showExtensions, showHidden,
                        onSetViewMode, onToggleNav, onToggleDetails, onToggleCheckBoxes, onToggleExtensions, onToggleHidden
                    ) { close() }
                }
                Win11MenuDivider(p)
            }
            // Exactly the "…" menu from the winaero shot.
            // "Select" opens its own list: the three Explorer choices plus Selection mode (check boxes on every
            // item, a tap toggles it instead of opening it).
            Win11MenuItem(
                ui("Select"), p, icon = FluentIcons.Regular.SelectAllOn, chevron = true,
                onClick = { section = if (section == "select") null else "select" }
            )
            if (section == "select") {
                Win11MenuItem(ui("Select all"), p, icon = FluentIcons.Regular.SelectAllOn, onClick = { close(); onSelectAll() })
                Win11MenuItem(ui("Select none"), p, icon = Win11Icons.SelectNone, onClick = { close(); onSelectNone() })
                Win11MenuItem(ui("Invert selection"), p, icon = Win11Icons.InvertSelection, onClick = { close(); onInvertSelection() })
                Win11MenuDivider(p)
                Win11MenuItem(
                    ui(if (selectionMode) "Exit selection mode" else "Enter selection mode"), p,
                    mark = MenuMark.Check, marked = selectionMode, onClick = { close(); onToggleSelectionMode() }
                )
            }
            Win11MenuDivider(p)
            Win11MenuItem(ui("Undo"), p, icon = Win11Icons.Undo, enabled = false, onClick = {})
            Win11MenuItem(ui("Properties"), p, icon = FluentIcons.Regular.Info, enabled = !readOnly, onClick = { close(); onProperties() })
            Win11MenuItem(ui("Options"), p, icon = Win11Icons.Settings, onClick = { close(); onOptions() })
        }
    }
}

@Composable
private fun Win11SortItems(
    p: Win11Palette,
    sortBy: String,
    sortAscending: Boolean,
    onSortChange: (String, Boolean) -> Unit,
    close: () -> Unit
) {
    Win11SortFields.forEach { (key, label) ->
        Win11MenuItem(ui(label), p, mark = MenuMark.Dot, marked = sortBy == key, onClick = { close(); onSortChange(key, sortAscending) })
    }
    Win11MenuDivider(p)
    Win11MenuItem(ui("Ascending"), p, mark = MenuMark.Dot, marked = sortAscending, onClick = { close(); onSortChange(sortBy, true) })
    Win11MenuItem(ui("Descending"), p, mark = MenuMark.Dot, marked = !sortAscending, onClick = { close(); onSortChange(sortBy, false) })
}

@Composable
private fun Win11ViewItems(
    p: Win11Palette,
    viewMode: ExplorerViewMode,
    navVisible: Boolean,
    detailsVisible: Boolean,
    useCheckBoxes: Boolean,
    showExtensions: Boolean,
    showHidden: Boolean,
    onSetViewMode: (ExplorerViewMode) -> Unit,
    onToggleNav: () -> Unit,
    onToggleDetails: () -> Unit,
    onToggleCheckBoxes: () -> Unit,
    onToggleExtensions: () -> Unit,
    onToggleHidden: () -> Unit,
    close: () -> Unit
) {
    ExplorerViewMode.MenuOrder.forEach { mode ->
        Win11MenuItem(
            ui(mode.label), p,
            icon = if (mode.isIconGrid || mode == ExplorerViewMode.Tiles) Win11Icons.TilesView else Win11Icons.ListView,
            mark = MenuMark.Dot, marked = viewMode == mode, onClick = { close(); onSetViewMode(mode) }
        )
    }
    Win11MenuDivider(p)
    Win11MenuHeader(ui("Show"), p)
    Win11MenuItem(ui("Navigation pane"), p, mark = MenuMark.Check, marked = navVisible, onClick = { close(); onToggleNav() })
    Win11MenuItem(ui("Details pane"), p, mark = MenuMark.Check, marked = detailsVisible, onClick = { close(); onToggleDetails() })
    Win11MenuItem(ui("Item check boxes"), p, mark = MenuMark.Check, marked = useCheckBoxes, onClick = { close(); onToggleCheckBoxes() })
    Win11MenuItem(ui("File name extensions"), p, mark = MenuMark.Check, marked = showExtensions, onClick = { close(); onToggleExtensions() })
    Win11MenuItem(ui("Hidden items"), p, icon = null, mark = MenuMark.Check, marked = showHidden, onClick = { close(); onToggleHidden() })
}

// ════════════════════════════════════════════════════════════════════════════
//  Status bar  ("7 items   |  1 item selected  452 KB"   …………   ☰ ▣)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11StatusBar(
    isDark: Boolean,
    width: Win11Width,
    itemCount: Int,
    selectedCount: Int,
    selectedBytes: Long?,
    viewMode: ExplorerViewMode,
    onSetViewMode: (ExplorerViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(Win11Metrics.StatusBarHeight + 4.dp)
            .background(p.statusBar)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(pluralText(R.plurals.plural_items, itemCount), color = p.textSecondary, fontSize = 12.sp, maxLines = 1)
        if (selectedCount > 0) {
            Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(12.dp).background(p.divider))
            Text(
                if (selectedCount == 1) "1 ${ui("item selected")}" else "$selectedCount ${ui("items selected")}",
                color = p.textSecondary, fontSize = 12.sp, maxLines = 1
            )
            if (selectedBytes != null && selectedBytes > 0) {
                Spacer(Modifier.width(10.dp))
                Text(formatFileSize(selectedBytes), color = p.textSecondary, fontSize = 12.sp, maxLines = 1)
            }
        }
        Spacer(Modifier.weight(1f))
        if (width != Win11Width.Compact) {
            // The active layout button carries the accent outline seen in the hero shot.
            listOf(false to Win11Icons.ListView, true to Win11Icons.TilesView).forEach { (grid, icon) ->
                val active = grid == viewMode.isGrid
                Box(
                    Modifier
                        .padding(start = 2.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .border(if (active) 1.dp else 0.dp, if (active) p.accent else Color.Transparent, RoundedCornerShape(3.dp))
                        .background(if (active) p.hover else Color.Transparent)
                        .clickable { onSetViewMode(if (grid) ExplorerViewMode.Large else ExplorerViewMode.Details) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = p.textPrimary, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
