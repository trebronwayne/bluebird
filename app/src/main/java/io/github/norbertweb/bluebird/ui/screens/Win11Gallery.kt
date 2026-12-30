package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.fileIconRes
import io.github.norbertweb.bluebird.wordprocessor.formatDate
import io.github.norbertweb.bluebird.wordprocessor.formatFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ════════════════════════════════════════════════════════════════════════════
//  Gallery  (shots 26-29: photos grouped under "Month Year" headers, tick box top-right on hover)
// ════════════════════════════════════════════════════════════════════════════

private val GalleryExt = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")

private sealed interface GalleryRow {
    data class Header(val label: String) : GalleryRow
    data class Photo(val item: RealFileItem) : GalleryRow
}

private fun scanPhotos(root: File, out: MutableList<RealFileItem>, depth: Int) {
    if (depth > 5 || out.size >= 6000) return
    val children = runCatching { root.listFiles() }.getOrNull() ?: return
    for (f in children) {
        if (f.name.startsWith(".")) continue            // .thumbnails, .trashed-… never belong in a gallery
        if (f.isDirectory) scanPhotos(f, out, depth + 1)
        else if (f.extension.lowercase() in GalleryExt) out += RealFileItem(f)
    }
}

@Composable
internal fun Win11GalleryView(
    roots: List<File>,
    isDark: Boolean,
    width: Win11Width,
    selected: Set<String>,
    refreshKey: Int,
    onToggleSelect: (String) -> Unit,
    onOpen: (RealFileItem) -> Unit,
    onContextMenu: (RealFileItem, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    val rootsKey = roots.joinToString("|") { it.absolutePath }
    val rows by produceState<List<GalleryRow>?>(null, rootsKey, refreshKey) {
        value = withContext(Dispatchers.IO) {
            val all = mutableListOf<RealFileItem>()
            roots.distinctBy { ExplorerPaths.canonical(it) }.filter { it.isDirectory }.forEach { scanPhotos(it, all, 0) }
            val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            val out = mutableListOf<GalleryRow>()
            all.distinctBy { it.file.absolutePath }
                .sortedByDescending { it.lastModified }
                .groupBy { fmt.format(Date(it.lastModified)) }
                .forEach { (label, photos) ->
                    out += GalleryRow.Header(label)
                    photos.forEach { out += GalleryRow.Photo(it) }
                }
            out
        }
    }
    val gridState = rememberLazyGridState()

    Box(modifier.fillMaxSize().background(p.content)) {
        when {
            rows == null -> Text(ui("Loading…"), color = p.textTertiary, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            rows!!.isEmpty() -> Text(ui("No photos found"), color = p.textTertiary, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            else -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(if (width == Win11Width.Compact) 92.dp else 148.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        rows!!,
                        key = { if (it is GalleryRow.Photo) it.item.file.absolutePath else (it as GalleryRow.Header).label },
                        span = { if (it is GalleryRow.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) }
                    ) { row ->
                        when (row) {
                            is GalleryRow.Header -> Text(
                                row.label,
                                color = p.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                            )
                            is GalleryRow.Photo -> GalleryTile(
                                p, row.item, row.item.file.absolutePath in selected, selected.isNotEmpty(),
                                onToggleSelect, onOpen, onContextMenu
                            )
                        }
                    }
                }
                Win11Scrollbar(gridState, p, Modifier.align(Alignment.CenterEnd))
            }
        }
    }
}

@Composable
private fun GalleryTile(
    p: Win11Palette,
    item: RealFileItem,
    selected: Boolean,
    anySelected: Boolean,
    onToggleSelect: (String) -> Unit,
    onOpen: (RealFileItem) -> Unit,
    onContextMenu: (RealFileItem, Offset) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(4.dp))
            .background(p.fieldBg)
            .then(if (selected) Modifier.border(2.dp, p.accent, RoundedCornerShape(4.dp)) else Modifier)
            .onGloballyPositioned { origin = it.positionInWindow() }
            .hoverable(interaction)
            .pointerInput(item.file.absolutePath) {
                detectTapGestures(
                    onTap = { onToggleSelect(item.file.absolutePath) },
                    onDoubleTap = { onOpen(item) },
                    onLongPress = { onContextMenu(item, origin + it) }
                )
            }
    ) {
        coil.compose.AsyncImage(
            model = item.file,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Tick box: visible on hover, while selecting, or when this tile is selected.
        if (hovered || selected || anySelected) {
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                    Win11Checkbox(selected, { onToggleSelect(item.file.absolutePath) }, p)
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Details pane  (shot 28: preview, Share button, Type / Size / File location / Date modified)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11DetailsPane(
    item: RealFileItem?,
    selectionCount: Int,
    isDark: Boolean,
    volumes: List<ExplorerVolume>,
    onShare: () -> Unit,
    onProperties: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    val scroll = rememberScrollState()
    Row(modifier.fillMaxHeight().width(280.dp).background(p.content)) {
        Box(Modifier.width(1.dp).fillMaxHeight().background(p.divider))
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(scroll).padding(16.dp)) {
            when {
                selectionCount > 1 -> {
                    Text("$selectionCount ${ui("items selected")}", color = p.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                item == null -> {
                    Text(
                        ui("Select a single file to get more information and share cloud files."),
                        color = p.textTertiary, fontSize = 13.sp, textAlign = TextAlign.Start
                    )
                }
                else -> {
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        if (!item.isDirectory && item.extension in GalleryExt) {
                            coil.compose.AsyncImage(
                                model = item.file, contentDescription = null, contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp))
                            )
                        } else {
                            PngIcon(res = fileIconRes(item.isDirectory, item.extension), modifier = Modifier.size(72.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(item.name, color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!item.isDirectory) PaneButton(p, ui("Share"), Win11Icons.Share, onShare)
                        PaneButton(p, ui("Properties"), Win11Icons.Settings, onProperties)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(ui("Details"), color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    DetailRow(p, "Type", if (item.isDirectory) ui("File folder") else item.extension.uppercase().ifEmpty { ui("File") } + " " + ui("File"))
                    if (!item.isDirectory) DetailRow(p, "Size", formatFileSize(item.size))
                    DetailRow(p, "File location", ExplorerVolumes.windowsPath(volumes, item.file.parentFile ?: item.file))
                    DetailRow(p, "Date modified", formatDate(item.lastModified))
                }
            }
        }
    }
}

@Composable
private fun PaneButton(p: Win11Palette, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(p.buttonBg)
            .border(1.dp, p.buttonBorder, RoundedCornerShape(4.dp))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = p.textPrimary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = p.textPrimary, fontSize = 12.5.sp)
    }
}

@Composable
private fun DetailRow(p: Win11Palette, label: String, value: String) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(ui(label), color = p.textTertiary, fontSize = 12.sp)
        Text(value, color = p.textPrimary, fontSize = 13.sp)
    }
}
