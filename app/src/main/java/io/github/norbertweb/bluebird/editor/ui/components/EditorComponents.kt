package io.github.norbertweb.bluebird.editor.ui.components

import io.github.norbertweb.bluebird.ui.components.BluebirdDropdownMenu
import io.github.norbertweb.bluebird.ui.components.micaOr
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.editor.editor.core.PremiumEditorState
import io.github.norbertweb.bluebird.editor.ui.theme.EditorColors
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.BluebirdMenuItem
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember as rememberOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.norbertweb.bluebird.ui.screens.ScreenArgs
import io.github.norbertweb.bluebird.ui.screens.SwButton
import io.github.norbertweb.bluebird.ui.screens.SwCard
import io.github.norbertweb.bluebird.ui.screens.SwIconButton
import io.github.norbertweb.bluebird.ui.screens.SwShapes
import io.github.norbertweb.bluebird.ui.screens.SwSlider
import io.github.norbertweb.bluebird.ui.screens.SwText
import io.github.norbertweb.bluebird.ui.screens.SwTextBox
import io.github.norbertweb.bluebird.ui.screens.SwToggle
import io.github.norbertweb.bluebird.ui.screens.SwType

/** The Settings screen's ScreenArgs, built from the editor palette so Sw* controls render identically. */
@Composable
private fun edArgs(c: EditorColors): ScreenArgs {
    val ctx = LocalContext.current
    return rememberOf(c, ctx) {
        ScreenArgs(isDark = c.isDark, textColor = c.sw.ink, surfaceBg = c.sw.card, accent = c.sw.accent, uiState = null, vm = null, ctx = ctx, w = c.sw)
    }
}

@Composable
internal fun NotepadTabBar(s: PremiumEditorState, c: EditorColors, onNew: () -> Unit, onClose: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(44.dp).background(micaOr(c.chrome)),
        verticalAlignment = Alignment.Bottom
    ) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.Bottom) {
            s.tabs.forEachIndexed { index, tab ->
                val active = index == s.activeTabIndex
                Row(
                    Modifier.widthIn(min = 132.dp, max = 230.dp).height(40.dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (active) c.activeTab else micaOr(c.chrome))
                        .then(if (active) Modifier.border(1.dp, c.sw.cardStroke, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)) else Modifier)
                        .clickable { s.selectTab(index) }
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(FluentIcon.Document, null, tint = c.secondaryText, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = tab.fileName + if (tab.isModified) " •" else "",
                        color = c.text,
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(FluentIcon.Close, stringResource(R.string.close), tint = c.secondaryText, modifier = Modifier.size(22.dp).clip(SwShapes.Control).clickable { onClose(index) }.padding(3.dp))
                }
            }
        }
        Icon(FluentIcon.Add, stringResource(R.string.new_tab), tint = c.text, modifier = Modifier.size(40.dp).clip(SwShapes.Control).clickable { onNew() }.padding(11.dp))
    }
}

@Composable
internal fun NotepadMenuBar(
    s: PremiumEditorState,
    c: EditorColors,
    onNew: () -> Unit,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onSaveAs: () -> Unit,
    onClose: () -> Unit,
    onExit: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(42.dp).background(micaOr(c.chrome)), verticalAlignment = Alignment.CenterVertically) {
        Menu(stringResource(R.string.file), c) {
            MenuItem(stringResource(R.string.new_tab), FluentIcon.Add, onNew)
            MenuItem(stringResource(R.string.open), FluentIcon.FolderOpen, onOpen)
            MenuItem(stringResource(R.string.save), FluentIcon.Save, onSave)
            MenuItem(stringResource(R.string.save_as), FluentIcon.SaveAs, onSaveAs)
            MenuItem(stringResource(R.string.close_tab), FluentIcon.Close, onClose)
            MenuItem(stringResource(R.string.exit), null, onExit)
        }
        Menu(stringResource(R.string.edit), c) {
            MenuItem(stringResource(R.string.undo), FluentIcon.Undo, s::undo)
            MenuItem(stringResource(R.string.redo), FluentIcon.Redo, s::redo)
            MenuItem(stringResource(R.string.cut), FluentIcon.ContentCut, onCut)
            MenuItem(stringResource(R.string.copy), FluentIcon.ContentCopy, onCopy)
            MenuItem(stringResource(R.string.paste), FluentIcon.ContentPaste, onPaste)
            MenuItem(stringResource(R.string.find), FluentIcon.Search) { s.findVisible = true }
            MenuItem(stringResource(R.string.replace), FluentIcon.FindReplace) { s.findVisible = true }
            MenuItem(stringResource(R.string.select_all), FluentIcon.SelectAll, s::selectAll)
        }
        Menu(stringResource(R.string.view), c) {
            MenuCheckItem(stringResource(R.string.word_wrap), s.settings.wordWrap, c) { s.updateSettings { copy(wordWrap = !wordWrap) } }
            MenuCheckItem(stringResource(R.string.status_bar), s.settings.showStatusBar, c) { s.updateSettings { copy(showStatusBar = !showStatusBar) } }
            MenuItem(stringResource(R.string.zoom_in), FluentIcon.ZoomIn) { s.updateSettings { copy(fontSize = (fontSize + 1f).coerceAtMost(32f)) } }
            MenuItem(stringResource(R.string.zoom_out), FluentIcon.ZoomOut) { s.updateSettings { copy(fontSize = (fontSize - 1f).coerceAtLeast(9f)) } }
            MenuItem(stringResource(R.string.reset_zoom), FluentIcon.Restore) { s.updateSettings { copy(fontSize = 14f) } }
        }
        Spacer(Modifier.weight(1f))
        Icon(FluentIcon.Settings, stringResource(R.string.media_settings), tint = c.text, modifier = Modifier.size(40.dp).clip(SwShapes.Control).clickable { s.showSettings = true }.padding(11.dp))
    }
}

/** Lets items close the menu they live in after they run. */
private val LocalMenuDismiss = androidx.compose.runtime.compositionLocalOf<() -> Unit> { {} }

/**
 * One menu-bar entry. The popup surface (fill, hairline, shadow, padding, text colour) comes from the shared
 * [BluebirdDropdownMenu], so the items go straight in: wrapping them in a second surface is what produced the
 * doubled panels.
 */
@Composable
private fun Menu(label: String, c: EditorColors, content: @Composable () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Text(
            label, color = c.text, fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 2.dp).clip(SwShapes.Control)
                .background(if (expanded) c.sw.subtleHover else androidx.compose.ui.graphics.Color.Transparent)
                .clickable { expanded = true }.padding(horizontal = 11.dp, vertical = 8.dp)
        )
        BluebirdDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, anchorToParent = true) {
            androidx.compose.runtime.CompositionLocalProvider(LocalMenuDismiss provides { expanded = false }) { content() }
        }
    }
}

@Composable
private fun MenuItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector?, onClick: () -> Unit) {
    val dismiss = LocalMenuDismiss.current
    BluebirdMenuItem(
        text = { Text(label, fontSize = 13.sp) },
        onClick = { dismiss(); onClick() },
        leadingIcon = icon?.let { { Icon(it, null, Modifier.size(16.dp)) } }
    )
}

@Composable
private fun MenuCheckItem(label: String, checked: Boolean, c: EditorColors, onClick: () -> Unit) {
    val dismiss = LocalMenuDismiss.current
    BluebirdMenuItem(
        text = { Text(label, fontSize = 13.sp) },
        onClick = { dismiss(); onClick() },
        leadingIcon = { if (checked) Icon(FluentIcon.Checkmark, null, Modifier.size(16.dp), tint = c.accent) }
    )
}

@Composable
internal fun FindBar(s: PremiumEditorState, c: EditorColors, onDismiss: () -> Unit) {
    val a = edArgs(c)
    Row(
        Modifier.fillMaxWidth().background(micaOr(c.chrome)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SwTextBox(a, s.findQuery, { s.findQuery = it }, Modifier.widthIn(min = 170.dp, max = 300.dp).weight(1f), placeholder = stringResource(R.string.find))
        SwTextBox(a, s.replaceQuery, { s.replaceQuery = it }, Modifier.widthIn(min = 150.dp, max = 260.dp).weight(1f), placeholder = stringResource(R.string.replace))
        SwIconButton(a, FluentIcon.NavigateBefore, { s.findPrevious() })
        SwIconButton(a, FluentIcon.NavigateNext, { s.findNext() })
        SwButton(a, stringResource(R.string.replace_all), s::replaceAll)
        SwIconButton(a, FluentIcon.Close, onDismiss)
    }
}

@Composable
internal fun NotepadStatusBar(s: PremiumEditorState, c: EditorColors) {
    if (!s.settings.showStatusBar) return
    Column(Modifier.fillMaxWidth().background(micaOr(c.status))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.border))
        Row(Modifier.fillMaxWidth().height(31.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ln_col, s.currentLine, s.currentColumn), color = c.secondaryText, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("${s.settings.fontSize.toInt()}%", color = c.secondaryText, fontSize = 12.sp)
            Spacer(Modifier.width(18.dp))
            Text("${s.activeTab.lineEnding.label}", color = c.secondaryText, fontSize = 12.sp)
            Spacer(Modifier.width(18.dp))
            Text(s.activeTab.encoding.label, color = c.secondaryText, fontSize = 12.sp)
        }
    }
}

/** ContentDialog frame identical to Settings' SwDialog (title/body on the top surface, buttons on the command bar). */
@Composable
private fun EdDialog(a: ScreenArgs, title: String, onDismiss: () -> Unit, buttons: @Composable RowScope.() -> Unit, body: @Composable () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(24.dp).widthIn(max = 440.dp).fillMaxWidth()
                .shadow(16.dp, SwShapes.Dialog).clip(SwShapes.Dialog)
                .border(1.dp, a.w.flyoutStroke, SwShapes.Dialog)
        ) {
            Column(Modifier.fillMaxWidth().background(a.w.dialogTop).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SwText(title, a, type = SwType.Subtitle, weight = FontWeight.SemiBold)
                body()
            }
            Row(
                Modifier.fillMaxWidth().background(a.w.dialogBottom).padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = buttons
            )
        }
    }
}

@Composable
internal fun SettingsDialog(s: PremiumEditorState, c: EditorColors) {
    if (!s.showSettings) return
    val a = edArgs(c)
    EdDialog(
        a, stringResource(R.string.notepad_settings), onDismiss = { s.showSettings = false },
        buttons = { SwButton(a, stringResource(R.string.program_done), { s.showSettings = false }, Modifier.weight(1f), accent = true) }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SwCard(a, stringResource(R.string.font_size), description = "${s.settings.fontSize.toInt()} sp")
            SwSlider(a, s.settings.fontSize, { s.updateSettings { copy(fontSize = it.toInt().toFloat()) } }, range = 9f..32f)
            SwCard(
                a, stringResource(R.string.word_wrap),
                onClick = { s.updateSettings { copy(wordWrap = !wordWrap) } }
            ) { SwToggle(a, s.settings.wordWrap) }
            SwCard(
                a, stringResource(R.string.status_bar),
                onClick = { s.updateSettings { copy(showStatusBar = !showStatusBar) } }
            ) { SwToggle(a, s.settings.showStatusBar) }
        }
    }
}

@Composable
internal fun UnsavedChangesDialog(s: PremiumEditorState, c: EditorColors, onSave: () -> Unit, onDiscard: () -> Unit, onCancel: () -> Unit) {
    if (!s.showUnsavedDialog) return
    val a = edArgs(c)
    EdDialog(
        a, stringResource(R.string.save_changes), onDismiss = onCancel,
        buttons = {
            SwButton(a, stringResource(R.string.save), onSave, Modifier.weight(1f), accent = true)
            SwButton(a, stringResource(R.string.dont_save), onDiscard, Modifier.weight(1f))
            SwButton(a, stringResource(R.string.cancel), onCancel, Modifier.weight(1f))
        }
    ) {
        SwText(stringResource(R.string.your_changes_to_havent_been_saved, s.activeTab.fileName), a)
    }
}
