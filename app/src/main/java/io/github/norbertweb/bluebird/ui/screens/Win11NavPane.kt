package io.github.norbertweb.bluebird.ui.screens

import android.os.Environment
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.fileIconRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ════════════════════════════════════════════════════════════════════════════
//  Navigation pane (the "side panel")
//
//  Shots 22 / 27: Home, Gallery, divider, pinned folders with a 📌 at the right edge,
//  divider, "This PC" as an expandable tree. Selected row = flat grey fill, no accent bar.
//
//  Behaviour kept from the previous pane: width follows `expandProgress` (auto-collapse to an
//  icon rail), any tap re-opens it, double-tap on empty space collapses it.
//  New: on Compact windows the pane floats OVER the content (see `overlay`) instead of
//  squeezing it, and folders are a lazily-loaded tree.
// ════════════════════════════════════════════════════════════════════════════

private class NavPin(val label: String, val dir: File, val icon: Int)

@Composable
internal fun Win11NavigationPane(
    currentDir: File,
    isHomeDashboard: Boolean,
    isDeviceDashboard: Boolean,
    isGallery: Boolean,
    volumes: List<ExplorerVolume>,
    prefs: ExplorerPrefs,
    isDark: Boolean,
    navWidth: Dp,
    expandProgress: Float,
    labelAlpha: Float,
    overlay: Boolean,
    scrollState: ScrollState,
    onNavigate: (File) -> Unit,
    onHome: () -> Unit,
    onGallery: () -> Unit,
    onDevice: () -> Unit,
    onInteract: () -> Unit,
    onCollapse: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    val home = Environment.getExternalStorageDirectory()
    val pins = remember {
        listOf(
            NavPin("Desktop", File(home, "Desktop"), R.drawable.ic_explorer_desktop),
            NavPin("Downloads", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), R.drawable.ic_explorer_downloads),
            NavPin("Documents", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), R.drawable.ic_explorer_documents),
            NavPin("Pictures", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), R.drawable.ic_explorer_pictures),
            NavPin("Music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), R.drawable.ic_explorer_music),
            NavPin("Videos", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), R.drawable.ic_explorer_videos)
        ).filter { it.dir.exists() }
    }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val children = remember { mutableStateMapOf<String, List<File>>() }
    var thisPcOpen by remember { mutableStateOf(true) }
    val showLetters = prefs.showDriveLetters
    val inTree = !isHomeDashboard && !isDeviceDashboard && !isGallery
    fun isHere(dir: File) = inTree && ExplorerPaths.same(currentDir, dir)

    // Auto-expand the ancestors of the current folder so the tree always shows "where you are".
    LaunchedEffect(currentDir.absolutePath, inTree) {
        if (inTree) {
            var f: File? = currentDir.parentFile
            while (f != null) {
                if (volumes.any { ExplorerPaths.same(it.root, f!!) } ) { expanded[ExplorerPaths.canonical(f)] = true; break }
                if (volumes.none { ExplorerPaths.isInside(it.root, f!!) }) break
                expanded[ExplorerPaths.canonical(f)] = true
                f = f.parentFile
            }
        }
    }

    Box(
        modifier = Modifier
            .width(navWidth)
            .fillMaxHeight()
            .then(if (overlay && expandProgress > 0.05f) Modifier.shadow(12.dp) else Modifier)
            .background(p.nav)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .pointerInput(Unit) { detectTapGestures(onTap = { onInteract() }, onDoubleTap = { onCollapse() }) }
                .verticalScroll(scrollState)
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            NavRow(p, "Home", null, R.drawable.ic_explorer_home, 0, isHomeDashboard, false, false, expandProgress, labelAlpha, null, false) { onInteract(); onHome() }
            NavRow(p, "Gallery", null, R.drawable.ic_explorer_gallery, 0, isGallery, false, false, expandProgress, labelAlpha, null, false) { onInteract(); onGallery() }

            NavDivider(p, expandProgress)

            pins.forEach { pin ->
                val key = ExplorerPaths.canonical(pin.dir)
                NavRow(
                    p, pin.label, null, pin.icon, 0, isHere(pin.dir), expandable = true, expanded = expanded[key] == true,
                    expandProgress, labelAlpha, pinned = true, pinIcon = true,
                    onToggle = { onInteract(); toggleNode(expanded, key) }
                ) { onInteract(); onNavigate(pin.dir) }
                if (expanded[key] == true) NavChildren(p, pin.dir, 1, expanded, children, ::isHere, expandProgress, labelAlpha, onInteract, onNavigate, volumes)
            }

            NavDivider(p, expandProgress)

            NavRow(
                p, "This PC", null, R.drawable.ic_explorer_device, 0, isDeviceDashboard, expandable = true, expanded = thisPcOpen,
                expandProgress, labelAlpha, pinned = false, pinIcon = false,
                onToggle = { onInteract(); thisPcOpen = !thisPcOpen }
            ) { onInteract(); onDevice() }

            if (thisPcOpen) {
                volumes.forEach { v ->
                    val key = ExplorerPaths.canonical(v.root)
                    NavRow(
                        p, v.label(showLetters), v.label(showLetters), v.iconRes, 1, isHere(v.root), expandable = true,
                        expanded = expanded[key] == true, expandProgress, labelAlpha, pinned = false, pinIcon = false,
                        onToggle = { onInteract(); toggleNode(expanded, key) }
                    ) { onInteract(); onNavigate(v.root) }
                    if (expanded[key] == true) NavChildren(p, v.root, 2, expanded, children, ::isHere, expandProgress, labelAlpha, onInteract, onNavigate, volumes)
                }
            }
        }
        Win11Scrollbar(scrollState, p, Modifier.align(Alignment.CenterEnd))
    }
}

private fun toggleNode(map: MutableMap<String, Boolean>, key: String) { map[key] = !(map[key] ?: false) }

@Composable
private fun NavChildren(
    p: Win11Palette,
    dir: File,
    depth: Int,
    expanded: MutableMap<String, Boolean>,
    cache: MutableMap<String, List<File>>,
    isHere: (File) -> Boolean,
    expandProgress: Float,
    labelAlpha: Float,
    onInteract: () -> Unit,
    onNavigate: (File) -> Unit,
    volumes: List<ExplorerVolume>
) {
    val key = ExplorerPaths.canonical(dir)
    val showHidden = volumes.firstOrNull { ExplorerPaths.isInside(it.root, dir) }?.alwaysShowHidden == true
    LaunchedEffect(key) {
        if (cache[key] == null) {
            // Lazy, one level at a time – never walks the whole disk.
            cache[key] = withContext(Dispatchers.IO) {
                runCatching {
                    dir.listFiles { f -> f.isDirectory && (showHidden || !f.name.startsWith(".")) }
                        ?.sortedBy { it.name.lowercase() }?.take(300)
                }.getOrNull() ?: emptyList()
            }
        }
    }
    cache[key].orEmpty().forEach { child ->
        val ck = ExplorerPaths.canonical(child)
        NavRow(
            p, child.name, null, null, depth, isHere(child), expandable = true, expanded = expanded[ck] == true,
            expandProgress, labelAlpha, pinned = false, pinIcon = false,
            onToggle = { onInteract(); toggleNode(expanded, ck) }
        ) { onInteract(); onNavigate(child) }
        if (expanded[ck] == true && depth < 8) {
            NavChildren(p, child, depth + 1, expanded, cache, isHere, expandProgress, labelAlpha, onInteract, onNavigate, volumes)
        }
    }
}

@Composable
private fun NavDivider(p: Win11Palette, expandProgress: Float) {
    Spacer(
        Modifier
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(p.divider)
    )
}

/**
 * One row. Icon is a PNG resource when [iconRes] is given, otherwise the generic folder icon
 * (tree children). [pinIcon] draws the 📌 shown at the right of pinned folders in the shots.
 */
@Composable
private fun NavRow(
    p: Win11Palette,
    label: String,
    @Suppress("UNUSED_PARAMETER") rawLabel: String?,
    iconRes: Int?,
    depth: Int,
    selected: Boolean,
    expandable: Boolean,
    expanded: Boolean,
    expandProgress: Float,
    labelAlpha: Float,
    pinned: Boolean?,
    pinIcon: Boolean,
    onToggle: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val showText = expandProgress > 0.001f
    // Indent follows the same progress curve as the width so icons never jump while collapsing.
    val indent = (depth * 14).dp * expandProgress
    val chevronWidth = 16.dp * labelAlpha

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Win11Metrics.NavItemHeight)
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    selected -> p.navSelected
                    hovered -> p.hover
                    else -> Color.Transparent
                }
            )
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 4.dp + indent, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showText) {
            Box(
                Modifier
                    .width(chevronWidth)
                    .fillMaxHeight()
                    .then(if (expandable && onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                if (expandable && labelAlpha > 0.4f) {
                    Icon(
                        Win11Icons.Chevron, null, tint = p.textSecondary.copy(alpha = labelAlpha),
                        modifier = Modifier
                            .size(11.dp)
                            .then(if (expanded) Modifier.rotate(90f) else Modifier)
                    )
                }
            }
        } else {
            Spacer(Modifier.width(6.dp))
        }
        if (iconRes != null) {
            Icon(painterResource(iconRes), label, tint = Color.Unspecified, modifier = Modifier.size(18.dp))
        } else {
            PngIcon(res = fileIconRes(true, ""), modifier = Modifier.size(18.dp))
        }
        if (showText) {
            Spacer(Modifier.width(8.dp))
            Text(
                ui(label),
                color = p.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).alpha(labelAlpha)
            )
            if (pinIcon) {
                Icon(Win11Icons.Pin, null, tint = p.textTertiary, modifier = Modifier.padding(start = 4.dp).size(12.dp).alpha(labelAlpha))
            }
        }
    }
}
