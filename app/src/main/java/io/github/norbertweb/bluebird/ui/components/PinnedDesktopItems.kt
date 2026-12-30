package io.github.norbertweb.bluebird.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ─────────────────────────────────────────────────────────────────────────────
// START MENU → desktop items pinned to Start
//
// Any desktop item can be pinned: a shortcut (shown with ITS custom icon and name, so two
// shortcuts to the same app stay distinct), a folder (opens exactly that folder in File
// Explorer) or a file (opens in the matching Bluebird app). Opening goes through the same
// openDesktopItem() the desktop and File Explorer use, so a pin never behaves differently from
// the item it points to.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun PinnedDesktopItemsGrid(
    isDark: Boolean,
    editMode: Boolean,
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    // Re-read when pins or any custom icon / name changes.
    val pinVersion = StartPinnedItems.version
    val customVersion = ItemCustomization.version
    val files = remember(pinVersion, customVersion) { StartPinnedItems.existing(context) }
    if (files.isEmpty()) return

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / 72.dp).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            files.chunked(columns).forEach { row ->
                Row {
                    row.forEach { file ->
                        PinnedDesktopTile(file, isDark, editMode, viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun PinnedDesktopTile(
    file: File,
    isDark: Boolean,
    editMode: Boolean,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier.width(72.dp)
) {
    val context = LocalContext.current
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    var pressed by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showProps by remember { mutableStateOf(false) }
    val customVersion = ItemCustomization.version

    // Load what the item looks like (custom icon, shortcut name, target icon) off the main thread.
    val info by produceState<DesktopFileInfo?>(null, file.absolutePath, file.lastModified(), customVersion) {
        value = withContext(Dispatchers.IO) { loadDesktopFileInfo(file, context) }
    }
    val displayName = info?.name ?: file.nameWithoutExtension.ifBlank { file.name }
    val iconBitmap = info?.iconBitmap
    val fallbackRes = remember(info) {
        info?.builtInScreen?.let { io.github.norbertweb.bluebird.ui.components.appIconRes(it) }
            ?: if (info?.type == DesktopItemType.APP_SHORTCUT && info?.targetFilePath == null) R.drawable.ic_app_generic
            else fileIconRes(info?.targetFilePath?.let(::File) ?: file)
    }

    Box(contentAlignment = Alignment.TopEnd) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .clip(RoundedCornerShape(DS.sectionCorner))
                .background(if (pressed) (if (isDark) DS.pressedDark else DS.pressedLight) else Color.Transparent)
                .pointerInput(file.absolutePath) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap = { info?.let { openDesktopItem(it, context, viewModel) } },
                        onLongPress = { showMenu = true }
                    )
                }
                .padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                if (iconBitmap != null) {
                    Image(bitmap = iconBitmap.asImageBitmap(), contentDescription = displayName, modifier = Modifier.size(34.dp))
                } else {
                    PngIcon(res = fallbackRes, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                displayName, fontSize = 10.sp, color = textColor.copy(alpha = 0.9f),
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth()
            )
        }

        if (editMode) {
            Box(
                modifier = Modifier
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(15.dp)
                    .background(DS.badgeRed, CircleShape)
                    .clickable { StartPinnedItems.unpin(context, file) },
                contentAlignment = Alignment.Center
            ) { Icon(FluentIcon.Subtract, null, tint = Color.White, modifier = Modifier.size(10.dp)) }
        }

        BluebirdDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.open)) },
                onClick = { showMenu = false; info?.let { openDesktopItem(it, context, viewModel) } }
            )
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.unpin_from_start)) },
                onClick = { showMenu = false; StartPinnedItems.unpin(context, file) }
            )
            BluebirdMenuItem(
                text = { Text(stringResource(R.string.properties)) },
                onClick = { showMenu = false; showProps = true }
            )
            info?.packageName?.let { AppSystemMenuItems(it, onDismiss = { showMenu = false }, textColor = textColor) }
        }
    }

    if (showProps) {
        androidx.compose.runtime.LaunchedEffect(file) {
            viewModel.openWindow(
                io.github.norbertweb.bluebird.LauncherScreen.PROPERTIES,
                mapOf("path" to file.absolutePath)
            )
            showProps = false
        }
    }
}
