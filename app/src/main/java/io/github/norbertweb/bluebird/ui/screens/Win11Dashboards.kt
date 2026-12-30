package io.github.norbertweb.bluebird.ui.screens

import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import io.github.norbertweb.bluebird.i18n.Icon
import io.github.norbertweb.bluebird.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.fileIconRes
import io.github.norbertweb.bluebird.wordprocessor.formatDate
import io.github.norbertweb.bluebird.wordprocessor.formatFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ════════════════════════════════════════════════════════════════════════════
//  Shared bits
// ════════════════════════════════════════════════════════════════════════════

@Composable
private fun SectionHeader(
    p: Win11Palette,
    title: String,
    collapsible: Boolean,
    open: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .then(if (collapsible) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (collapsible) {
            Icon(
                Win11Icons.Chevron, null, tint = p.textSecondary,
                modifier = Modifier.size(14.dp).rotate(if (open) 90f else 0f)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(ui(title), color = p.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** "Folders (6)" ───────────  – the navy group header + rule from the This PC shot. */
@Composable
private fun GroupHeader(p: Win11Palette, title: String, count: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Win11Icons.Chevron, null, tint = p.textSecondary, modifier = Modifier.size(12.dp).rotate(90f))
        Spacer(Modifier.width(8.dp))
        Text("${ui(title)} ($count)", color = p.groupHeader, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(p.divider))
    }
}

@Composable
private fun FolderTile(
    p: Win11Palette,
    iconRes: Int,
    title: String,
    subtitle: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (hovered) p.hover else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(iconRes), title, tint = Color.Unspecified, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(ui(title), color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ui(subtitle), color = p.textTertiary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Rows of [columns] equal tiles; the last row is padded so tiles keep their width. */
@Composable
private fun <T> TileGrid(columns: Int, items: List<T>, gap: androidx.compose.ui.unit.Dp = 4.dp, tile: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { item -> tile(item, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private fun columnsFor(maxWidthDp: Int, tileMin: Int): Int = (maxWidthDp / tileMin).coerceIn(1, 4)

// ════════════════════════════════════════════════════════════════════════════
//  Home  (shot 22: Quick access tiles → pill tabs → Recent table)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11HomeDashboard(
    isDark: Boolean,
    prefs: ExplorerPrefs,
    quickAccess: List<Pair<String, File>>,
    onNavigate: (File) -> Unit,
    onOpenFile: (RealFileItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    val iconFor = remember {
        mapOf(
            "Downloads" to R.drawable.ic_explorer_downloads,
            "Documents" to R.drawable.ic_explorer_documents,
            "Pictures" to R.drawable.ic_explorer_pictures,
            "Music" to R.drawable.ic_explorer_music,
            "Movies" to R.drawable.ic_explorer_videos
        )
    }
    val links = remember(quickAccess) {
        quickAccess.filter { it.first in iconFor.keys && it.second.exists() }
    }
    var quickOpen by remember { mutableStateOf(true) }
    var tab by remember { mutableStateOf("recent") }
    var recent by remember { mutableStateOf<List<RealFileItem>>(emptyList()) }
    val rootsKey = remember(quickAccess) { quickAccess.map { it.second.absolutePath } }
    val clearedAt = prefs.recentClearedAt
    val showRecent = prefs.bool(PrefKey.SHOW_RECENT)

    LaunchedEffect(rootsKey, clearedAt, showRecent) {
        recent = if (!showRecent) emptyList() else withContext(Dispatchers.IO) {
            quickAccess.filter { it.second.isDirectory }.flatMap { (_, dir) ->
                runCatching {
                    dir.listFiles()?.asSequence()
                        ?.filter { it.isFile && !it.name.startsWith(".") && it.lastModified() > clearedAt }
                        ?.map { RealFileItem(it) }?.toList()
                }.getOrNull() ?: emptyList()
            }.sortedByDescending { it.lastModified }.take(12)
        }
    }

    val scroll = rememberScrollState()
    BoxWithConstraints(modifier.fillMaxSize().background(p.content)) {
        val w = maxWidth.value.toInt()
        val columns = columnsFor(w - 32, 260)
        val showLocation = w >= 560
        val showDate = w >= 380

        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SectionHeader(p, "Quick access", true, quickOpen) { quickOpen = !quickOpen }
            if (quickOpen) {
                TileGrid(columns, links) { (label, dir), m ->
                    FolderTile(p, iconFor[label] ?: R.drawable.ic_explorer_storage, if (label == "Movies") "Videos" else label, "Stored locally", m) { onNavigate(dir) }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Pill tabs: the selected one is the filled accent pill from the dark shot.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(p, "Recent", Win11Icons.Clock, tab == "recent") { tab = "recent" }
                Pill(p, "Favorites", Win11Icons.Star, tab == "favorites") { tab = "favorites" }
                Pill(p, "Shared", Win11Icons.People, tab == "shared") { tab = "shared" }
            }
            Spacer(Modifier.height(8.dp))

            when (tab) {
                "recent" -> {
                    // Column header row – "Name | Date accessed | File location"
                    Row(Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ui("Name"), color = p.textSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        if (showDate) Text(ui("Date modified"), color = p.textSecondary, fontSize = 12.sp, modifier = Modifier.width(150.dp))
                        if (showLocation) Text(ui("File location"), color = p.textSecondary, fontSize = 12.sp, modifier = Modifier.width(150.dp))
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
                    if (!showRecent) {
                        Placeholder(p, "Recent files are turned off in Folder Options.")
                    } else if (recent.isEmpty()) {
                        Placeholder(p, "After you've opened some files, we'll show the most recent ones here.")
                    } else {
                        recent.forEach { item ->
                            val interaction = remember { MutableInteractionSource() }
                            val hovered by interaction.collectIsHoveredAsState()
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (hovered) p.itemHover else Color.Transparent)
                                    .hoverable(interaction)
                                    .clickable(interactionSource = interaction, indication = null) { onOpenFile(item) }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PngIcon(res = fileIconRes(false, item.extension), modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(displayFileName(item, prefs), color = p.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (showDate) Text(formatDate(item.lastModified), color = p.textSecondary, fontSize = 12.sp, maxLines = 1, modifier = Modifier.width(150.dp))
                                if (showLocation) Text(item.file.parentFile?.name ?: "", color = p.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
                            }
                        }
                    }
                }
                // Placeholders – to be connected to the pin / share systems.
                "favorites" -> Placeholder(p, "After you've favorited some files, we'll show them here.")
                else -> Placeholder(p, "Files shared with you will show up here.")
            }
            Spacer(Modifier.height(16.dp))
        }
        Win11Scrollbar(scroll, p, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun Placeholder(p: Win11Palette, text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
        Text(ui(text), color = p.textTertiary, fontSize = 13.sp)
    }
}

@Composable
private fun Pill(p: Win11Palette, label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg = when {
        selected -> p.accentFill
        hovered -> p.fieldBg
        else -> if (p.isDark) p.fieldBg.copy(alpha = 0.8f) else Color(0xFFF3F3F3)
    }
    val fg = if (selected) p.onAccentFill else p.textPrimary
    Row(
        Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(bg)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(ui(label), color = fg, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  This PC  (shot 25: "Folders (6)" tiles → "Devices and drives (n)" with capacity bars)
// ════════════════════════════════════════════════════════════════════════════

private data class DriveStats(val total: Long, val free: Long, val appBytes: Long?)

@Composable
internal fun Win11ThisPcDashboard(
    isDark: Boolean,
    prefs: ExplorerPrefs,
    volumes: List<ExplorerVolume>,
    onNavigate: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = Win11Palettes.of(isDark)
    val home = Environment.getExternalStorageDirectory()
    val folders = remember {
        listOf(
            Triple("Desktop", File(home, "Desktop"), R.drawable.ic_explorer_desktop),
            Triple("Documents", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), R.drawable.ic_explorer_documents),
            Triple("Downloads", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), R.drawable.ic_explorer_downloads),
            Triple("Music", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), R.drawable.ic_explorer_music),
            Triple("Pictures", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), R.drawable.ic_explorer_pictures),
            Triple("Videos", Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), R.drawable.ic_explorer_videos)
        ).filter { it.second.exists() }
    }
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier.fillMaxSize().background(p.content)) {
        val w = maxWidth.value.toInt()
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 6.dp)) {
            GroupHeader(p, "Folders", folders.size)
            TileGrid(columnsFor(w - 32, 240), folders) { (label, dir, icon), m ->
                FolderTile(p, icon, label, "Stored locally", m) { onNavigate(dir) }
            }

            val shown = volumes.filter { v ->
                !prefs.hideEmptyDrives || runCatching { StatFs(v.root.path).totalBytes > 0L }.getOrDefault(false)
            }
            GroupHeader(p, "Devices and drives", shown.size)
            TileGrid(columnsFor(w - 32, 300), shown) { v, m -> DriveTile(p, v, prefs.showDriveLetters, m) { onNavigate(v.root) } }
            Spacer(Modifier.height(16.dp))
        }
        Win11Scrollbar(scroll, p, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun DriveTile(p: Win11Palette, v: ExplorerVolume, showLetter: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val stats by produceState(DriveStats(0, 0, null), v.root.absolutePath) {
        value = withContext(Dispatchers.IO) {
            val st = runCatching { StatFs(v.root.path) }.getOrNull()
            val app = if (v.kind == VolumeKind.APP_DATA) ExplorerFileOps.stats(v.root).bytes else null
            DriveStats(st?.totalBytes ?: 0L, st?.availableBytes ?: 0L, app)
        }
    }
    val appBytes = stats.appBytes
    val used = appBytes ?: (stats.total - stats.free).coerceAtLeast(0L)
    // App Data lives on the shared /data partition, so its bar shows "share of what's there", not the whole disk.
    val fraction = when {
        appBytes != null -> if (appBytes + stats.free > 0) appBytes.toFloat() / (appBytes + stats.free) else 0f
        stats.total > 0 -> used.toFloat() / stats.total
        else -> 0f
    }.coerceIn(0f, 1f)
    val warn = v.kind != VolumeKind.APP_DATA && fraction >= 0.9f

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (hovered) p.hover else Color.Transparent)
            .hoverable(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(v.iconRes), v.name, tint = Color.Unspecified, modifier = Modifier.size(48.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(ui(v.label(showLetter)), color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(p.driveBarTrack)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .background(if (warn) p.driveBarWarn else p.driveBarFill)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (appBytes != null) "${formatFileSize(appBytes)} used by Bluebird · ${formatFileSize(stats.free)} free"
                else "${formatFileSize(stats.free)} free of ${formatFileSize(stats.total)}",
                color = p.textTertiary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
