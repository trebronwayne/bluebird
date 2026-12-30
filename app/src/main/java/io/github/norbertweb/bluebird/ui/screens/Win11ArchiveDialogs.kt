package io.github.norbertweb.bluebird.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.components.PngIcon
import io.github.norbertweb.bluebird.ui.components.fileIconRes
import io.github.norbertweb.bluebird.wordprocessor.formatFileSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ════════════════════════════════════════════════════════════════════════════
//  Extract Compressed (Zipped) Folders
//
//  Windows 11's "Extract All…" first asks where to extract (default: a folder named after the archive, next to
//  it) and whether to open the result when finished — only then does the transfer window start.
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11ExtractAllDialog(
    isDark: Boolean,
    zipName: String,
    initialDestination: String,
    volumes: List<ExplorerVolume>,
    onExtract: (destination: File, showWhenComplete: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    var path by remember { mutableStateOf(initialDestination) }
    var showWhenDone by remember { mutableStateOf(true) }
    var browsing by remember { mutableStateOf(false) }

    Win11DialogFrame(
        isDark = isDark,
        title = "Extract Compressed (Zipped) Folders",
        onDismiss = onDismiss,
        titleIcon = { Icon(Win11Icons.Compress, null, tint = p.accent, modifier = Modifier.padding(end = 8.dp).size(16.dp)) },
        footer = {
            Win11Button(ui("Extract"), { if (path.isNotBlank()) onExtract(File(path.trim()), showWhenDone) }, p, isDefault = true, enabled = path.isNotBlank())
            Win11Button(ui("Cancel"), onDismiss, p)
        }
    ) {
        Text(ui("Select a Destination and Extract Files"), color = p.accent, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        Text(ui("Files will be extracted to this folder:"), color = p.textPrimary, fontSize = 12.5.sp)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(4.dp)).background(p.dialogField)
                    .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = path, onValueChange = { path = it }, singleLine = true,
                    textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(p.accent), modifier = Modifier.fillMaxWidth()
                )
            }
            Win11Button(ui("Browse…"), { browsing = true }, p)
        }
        Spacer(Modifier.height(10.dp))
        Text(zipName, color = p.textTertiary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        Win11ChoiceRow(
            ui("Show extracted files when complete"), p,
            control = { Win11Checkbox(showWhenDone, null, p) }
        ) { showWhenDone = !showWhenDone }
        Spacer(Modifier.height(6.dp))
    }

    if (browsing) {
        Win11FolderPickerDialog(
            isDark = isDark,
            volumes = volumes,
            start = File(path.trim()).takeIf { it.isDirectory } ?: File(path.trim()).parentFile?.takeIf { it.isDirectory },
            onPick = { path = it.absolutePath; browsing = false },
            onDismiss = { browsing = false }
        )
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  "Select a destination" folder picker (Browse…)
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11FolderPickerDialog(
    isDark: Boolean,
    volumes: List<ExplorerVolume>,
    start: File?,
    onPick: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    // null = "This PC" (the list of drives).
    var current by remember { mutableStateOf(start) }
    var reload by remember { mutableStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("New folder") }
    val folders by produceState<List<File>>(emptyList(), current, reload) {
        val dir = current
        value = withContext(Dispatchers.IO) {
            if (dir == null) volumes.map { it.root }
            else (dir.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: emptyList())
                .sortedBy { it.name.lowercase() }
        }
    }
    val title = current?.let { ExplorerVolumes.windowsPath(volumes, it) } ?: ui("This PC")

    Win11DialogFrame(
        isDark = isDark,
        title = "Select a destination.",
        onDismiss = onDismiss,
        footer = {
            Win11Button(ui("Make New Folder"), { creating = true }, p, enabled = current != null)
            Win11Button(ui("Select Folder"), { current?.let(onPick) }, p, isDefault = true, enabled = current != null)
            Win11Button(ui("Cancel"), onDismiss, p)
        }
    ) {
        Text(title, color = p.textPrimary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 6.dp))
        Column(
            Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(4.dp)).background(p.dialogField)
                .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp))
        ) {
            if (current != null) {
                Row(
                    Modifier.fillMaxWidth().height(34.dp).clickable {
                        val here = current!!
                        val vol = ExplorerVolumes.volumeOf(volumes, here)
                        current = if (vol == null || ExplorerPaths.same(vol.root, here)) null else here.parentFile
                    }.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("..", color = p.textSecondary, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(ui("Up one level"), color = p.textTertiary, fontSize = 12.sp)
                }
            }
            LazyColumn(Modifier.heightIn(max = 260.dp)) {
                items(folders, key = { it.absolutePath }) { dir ->
                    val vol = if (current == null) volumes.firstOrNull { it.root == dir } else null
                    Row(
                        Modifier.fillMaxWidth().height(34.dp).clickable { current = dir }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PngIcon(res = vol?.iconRes ?: fileIconRes(true, ""), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(vol?.label(true) ?: dir.name, color = p.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (folders.isEmpty() && current != null) {
                Text(ui("This folder has no subfolders."), color = p.textTertiary, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
            }
        }
        if (creating) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(4.dp)).background(p.dialogField)
                        .border(1.dp, p.dialogBorder, RoundedCornerShape(4.dp)).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = newName, onValueChange = { newName = it }, singleLine = true,
                        textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp),
                        cursorBrush = SolidColor(p.accent), modifier = Modifier.fillMaxWidth()
                    )
                }
                Win11Button(ui("Create"), {
                    val dir = current
                    if (dir != null && newName.isNotBlank() && !newName.contains('/')) {
                        val f = File(dir, newName.trim())
                        if (f.mkdirs() || f.isDirectory) { current = f; creating = false; reload++ }
                    }
                }, p, isDefault = true)
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  Properties for several selected items ("3 Files, 2 Folders")
// ════════════════════════════════════════════════════════════════════════════

@Composable
internal fun Win11MultiPropertiesDialog(
    isDark: Boolean,
    targets: List<RealFileItem>,
    volumes: List<ExplorerVolume>,
    onDismiss: () -> Unit
) {
    val p = Win11Palettes.of(isDark)
    val stats by produceState<Triple<Long, Int, Int>?>(null, targets) {
        value = withContext(Dispatchers.IO) {
            var bytes = 0L
            var files = 0
            var folders = 0
            targets.forEach { t ->
                if (!t.isDirectory) { files++; bytes += t.size }
                else {
                    folders++
                    if (!ExplorerArchive.isVirtual(t.file)) {
                        t.file.walkTopDown().drop(1).forEach { f -> if (f.isDirectory) folders++ else { files++; bytes += f.length() } }
                    }
                }
            }
            Triple(bytes, files, folders)
        }
    }
    val topFolders = targets.count { it.isDirectory }
    val topFiles = targets.size - topFolders
    val types = targets.map { if (it.isDirectory) "folder" else it.extension }.toSet()
    val typeText = when {
        types.size == 1 && types.first() == "folder" -> ui("File folder")
        types.size == 1 -> "${types.first().uppercase().ifEmpty { ui("File") }} ${ui("File")}"
        else -> ui("Multiple types")
    }
    val parents = targets.mapNotNull { it.file.parentFile?.absolutePath }.toSet()
    val location = if (parents.size == 1) {
        "${ui("All in")} ${ExplorerVolumes.windowsPath(volumes, File(parents.first()))}"
    } else ui("Multiple locations")

    Win11DialogFrame(
        isDark = isDark,
        title = "${targets.size} ${ui("items")} ${ui("Properties")}",
        onDismiss = onDismiss,
        footer = { Win11Button(ui("OK"), onDismiss, p, isDefault = true) }
    ) {
        Text(
            buildString {
                append(topFiles).append(' ').append(ui(if (topFiles == 1) "File" else "Files"))
                append(", ").append(topFolders).append(' ').append(ui(if (topFolders == 1) "Folder" else "Folders"))
            },
            color = p.textPrimary, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp)
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
        @Composable fun line(label: String, value: String) {
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(ui(label), color = p.textSecondary, fontSize = 12.5.sp, modifier = Modifier.width(110.dp))
                Text(value, color = p.textPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
            }
        }
        line("Type:", typeText)
        line("Location:", location)
        line("Size:", stats?.let { "${formatFileSize(it.first)} (${"%,d".format(it.first)} bytes)" } ?: ui("Calculating…"))
        line("Contains:", stats?.let { "${it.second} ${ui("Files")}, ${it.third} ${ui("Folders")}" } ?: ui("Calculating…"))
        Spacer(Modifier.height(6.dp))
    }
}
