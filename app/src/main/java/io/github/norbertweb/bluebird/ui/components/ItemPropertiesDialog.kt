package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.res.ResourcesCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.norbertweb.bluebird.AppActions
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.i18n.ui
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ─────────────────────────────────────────────────────────────────────────────
// ITEM PROPERTIES — laid out like the Windows 11 / 10 Properties dialog
//
//   General    icon + editable name, Type, Location, Size, Contains, Created / Modified /
//              Accessed, Attributes
//   Shortcut   (shortcuts only) Target type / location / target, Start in, Comment,
//              [App info] [Change Icon…]
//   Customize  (folders and files) icon preview, [Change Icon…] [Restore Default]
//   [ OK ] [ Cancel ] [ Apply ]
//
// Shared by the Desktop and File Explorer, so a rename or icon chosen in one is what the other
// shows. Shortcut name and icon live inside the shortcut file (see ItemCustomization), which is
// what lets two shortcuts to the same app have different names and icons.
// ─────────────────────────────────────────────────────────────────────────────

private enum class PropsTab { GENERAL, SHORTCUT, CUSTOMIZE }

@Composable
fun ItemPropertiesDialog(
    file: File,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onChanged: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val surface = if (isDark) Color(0xFF2B2B2B) else Color(0xFFF9F9F9)
    val text = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val dim = text.copy(alpha = 0.62f)
    val line = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val accent = bluebirdColors.AccentBlue

    var current by remember { mutableStateOf(file) }
    val isShortcut = current.isFile && current.extension.equals("desktop", ignoreCase = true)

    // Everything a shortcut stores about itself.
    val pkg = if (isShortcut) ItemCustomization.shortcutField(current, "package") else null
    val shortcutType = if (isShortcut) ItemCustomization.shortcutField(current, "type") else null
    val targetPath = if (isShortcut) ItemCustomization.shortcutField(current, "path") else null
    val targetUri = if (isShortcut) ItemCustomization.shortcutField(current, "uri") else null
    val builtInScreen = if (isShortcut) ItemCustomization.shortcutField(current, "bluebirdScreen") else null

    val originalName = remember(current) {
        if (isShortcut) ItemCustomization.shortcutLabel(current) ?: current.nameWithoutExtension else current.name
    }
    var nameDraft by remember(current) { mutableStateOf(originalName) }
    var commentDraft by remember(current) { mutableStateOf(ItemCustomization.shortcutField(current, "comment").orEmpty()) }
    val originalComment = remember(current) { ItemCustomization.shortcutField(current, "comment").orEmpty() }
    val originalReadOnly = remember(current) { current.isFile && !current.canWrite() }
    var readOnly by remember(current) { mutableStateOf(originalReadOnly) }
    var pendingIcon by remember { mutableStateOf<Bitmap?>(null) }
    var resetIcon by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showIconPicker by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(PropsTab.GENERAL) }

    // Size / contents are walked off the main thread (a folder can be large).
    var size by remember(current) { mutableStateOf(0L) }
    var fileCount by remember(current) { mutableStateOf(0) }
    var folderCount by remember(current) { mutableStateOf(0) }
    LaunchedEffect(current) {
        withContext(Dispatchers.IO) {
            if (current.isDirectory) {
                var bytes = 0L; var files = 0; var folders = 0
                current.walkTopDown().drop(1).forEach { if (it.isDirectory) folders++ else { files++; bytes += it.length() } }
                size = bytes; fileCount = files; folderCount = folders
            } else size = current.length()
        }
    }

    val attrs = remember(current) {
        runCatching { Files.readAttributes(current.toPath(), BasicFileAttributes::class.java) }.getOrNull()
    }
    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM d, yyyy, h:mm:ss a", Locale.getDefault()) }
    fun fmt(ms: Long?) = ms?.let { dateFormat.format(Date(it)) } ?: "—"

    val currentIcon: Bitmap? = pendingIcon
        ?: if (resetIcon) null else ItemCustomization.loadIcon(ctx, current)
    val dirty = nameDraft.trim() != originalName || commentDraft != originalComment ||
        readOnly != originalReadOnly || pendingIcon != null || resetIcon

    fun apply(): Boolean {
        error = null
        var f = current
        val wanted = nameDraft.trim().replace('/', '_')
        if (wanted.isEmpty()) { error = "The name cannot be empty."; return false }
        val parent = f.parentFile
        if (isShortcut) {
            if (wanted != originalName) {
                ItemCustomization.setShortcutLabel(f, wanted)
                // Keep the file name in step with the shortcut name, so File Explorer and the
                // desktop agree. A clash only skips the file rename; the shown name still changes.
                val renamed = File(parent, "$wanted.desktop")
                if (parent != null && !renamed.exists() && f.renameTo(renamed)) {
                    ItemCustomization.migrate(ctx, f, renamed); StartPinnedItems.migrate(ctx, f, renamed); f = renamed
                }
            }
            if (commentDraft != originalComment) ItemCustomization.setShortcutField(f, "comment", commentDraft.trim())
        } else if (wanted != f.name) {
            val dest = File(parent, wanted)
            if (dest.exists()) { error = "A file or folder with that name already exists."; return false }
            if (parent == null || !f.renameTo(dest)) { error = "The name could not be changed."; return false }
            ItemCustomization.migrate(ctx, f, dest); StartPinnedItems.migrate(ctx, f, dest); f = dest
        }
        when {
            pendingIcon != null -> if (!ItemCustomization.setIcon(ctx, f, pendingIcon!!)) { error = "The icon could not be saved." }
            resetIcon -> ItemCustomization.resetIcon(ctx, f)
        }
        if (readOnly != originalReadOnly && f.isFile) { if (readOnly) f.setReadOnly() else f.setWritable(true) }
        pendingIcon = null; resetIcon = false
        current = f
        onChanged()
        return error == null
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 430.dp),
            shape = RoundedCornerShape(8.dp),
            color = surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, line),
            shadowElevation = 16.dp
        ) {
            Column {
                // Title bar
                Text(
                    "${originalName} ${stringResource(R.string.properties)}",
                    color = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
                )

                // Tabs
                val tabs = buildList {
                    add(PropsTab.GENERAL to "General")
                    add(if (isShortcut) PropsTab.SHORTCUT to "Shortcut" else PropsTab.CUSTOMIZE to "Customize")
                }
                Row(Modifier.padding(horizontal = 12.dp)) {
                    tabs.forEach { (t, label) ->
                        val selected = tab == t
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { tab = t }.padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(ui(label), color = if (selected) text else dim, fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                            Spacer(Modifier.height(4.dp))
                            Box(Modifier.width(34.dp).height(2.dp).background(if (selected) accent else Color.Transparent))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(line))

                // Body
                Column(
                    Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    @Composable fun Row2(label: String, value: String) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(ui(label), color = dim, fontSize = 12.5.sp, modifier = Modifier.width(112.dp))
                            Text(value, color = text, fontSize = 12.5.sp, modifier = Modifier.weight(1f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    @Composable fun Rule() { Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(line)) }

                    when (tab) {
                        PropsTab.GENERAL -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                ItemIconPreview(current, currentIcon, isDark, Modifier.size(40.dp))
                                PropsTextField(nameDraft, { nameDraft = it; error = null }, text, line, accent, Modifier.weight(1f))
                            }
                            Rule()
                            Row2("Type of file:", describeType(current, isShortcut, shortcutType, pkg, builtInScreen))
                            Row2("Location:", current.parent ?: "/")
                            Rule()
                            Row2("Size:", sizeText(size))
                            if (current.isDirectory) Row2("Contains:", "$fileCount Files, $folderCount Folders")
                            Rule()
                            Row2("Created:", fmt(attrs?.creationTime()?.toMillis()))
                            Row2("Modified:", fmt(current.lastModified()))
                            Row2("Accessed:", fmt(attrs?.lastAccessTime()?.toMillis()))
                            if (current.isFile) {
                                Rule()
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(ui("Attributes:"), color = dim, fontSize = 12.5.sp, modifier = Modifier.width(112.dp))
                                    Checkbox(
                                        checked = readOnly, onCheckedChange = { readOnly = it },
                                        colors = CheckboxDefaults.colors(checkedColor = accent),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(ui("Read-only"), color = text, fontSize = 12.5.sp)
                                }
                            }
                        }

                        PropsTab.SHORTCUT -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                ItemIconPreview(current, currentIcon, isDark, Modifier.size(40.dp))
                                Text(nameDraft.ifBlank { originalName }, color = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Rule()
                            Row2("Target type:", when {
                                pkg != null -> "Application"
                                builtInScreen != null -> "Bluebird app"
                                shortcutType == "folder" || (targetPath?.let(::File)?.isDirectory == true) -> "File folder"
                                else -> "File"
                            })
                            val targetFile = targetPath?.let(::File)
                            Row2("Target location:", when {
                                pkg != null -> runCatching {
                                    ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
                                }.getOrDefault(pkg)
                                builtInScreen != null -> "Bluebird"
                                targetFile != null -> targetFile.parent ?: "/"
                                else -> "—"
                            })
                            Row2("Target:", pkg ?: builtInScreen?.let { runCatching { LauncherScreen.valueOf(it).name }.getOrDefault(it) } ?: targetPath ?: targetUri ?: "—")
                            Row2("Start in:", if (targetFile != null) (if (targetFile.isDirectory) targetFile.path else targetFile.parent ?: "/") else "—")
                            Rule()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(ui("Comment:"), color = dim, fontSize = 12.5.sp, modifier = Modifier.width(112.dp))
                                PropsTextField(commentDraft, { commentDraft = it }, text, line, accent, Modifier.weight(1f))
                            }
                            Rule()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (pkg != null && AppActions.isInstalledAndroidApp(ctx, pkg)) {
                                    PropsButton(ui("App info"), text, line) { AppActions.openAppInfo(ctx, pkg) }
                                }
                                PropsButton(ui("Change Icon…"), text, line) { showIconPicker = true }
                                if (currentIcon != null && !resetIcon) PropsButton(ui("Restore Default"), text, line) { pendingIcon = null; resetIcon = true }
                            }
                        }

                        PropsTab.CUSTOMIZE -> {
                            Text(
                                ui("You can change the icon this item shows on the desktop and in File Explorer. The file itself is not changed."),
                                color = dim, fontSize = 12.5.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                ItemIconPreview(current, currentIcon, isDark, Modifier.size(48.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PropsButton(ui("Change Icon…"), text, line) { showIconPicker = true }
                                        if (currentIcon != null && !resetIcon) PropsButton(ui("Restore Default"), text, line) { pendingIcon = null; resetIcon = true }
                                    }
                                }
                            }
                        }
                    }

                    error?.let { Text(ui(it), color = Color(0xFFE5484D), fontSize = 12.sp) }
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(line))
                // OK / Cancel / Apply
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    PropsButton(stringResource(R.string.ok), Color.White, accent, filled = true) {
                        if (!dirty || apply()) onDismiss()
                    }
                    PropsButton(ui("Cancel"), text, line) { onDismiss() }
                    PropsButton(ui("Apply"), if (dirty) text else dim, line, enabled = dirty) { apply() }
                }
            }
        }
    }

    if (showIconPicker) {
        ChangeIconDialog(
            isDark = isDark,
            onDismiss = { showIconPicker = false },
            onPicked = { bmp -> pendingIcon = bmp; resetIcon = false; showIconPicker = false }
        )
    }
}

// ── Change Icon ──────────────────────────────────────────────────────────────────────────────

/** "Change Icon" — choose one of Bluebird's icons or browse for any image on the device. */
@Composable
fun ChangeIconDialog(isDark: Boolean, onDismiss: () -> Unit, onPicked: (Bitmap) -> Unit) {
    val ctx = LocalContext.current
    val surface = if (isDark) Color(0xFF2B2B2B) else Color(0xFFF9F9F9)
    val text = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val line = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f)
    val accent = bluebirdColors.AccentBlue

    val builtIn = remember {
        (listOf(R.drawable.ic_folder) +
            listOf("txt", "pdf", "docx", "xlsx", "pptx", "html", "json", "zip", "png", "jpg", "mp3", "mp4", "exe").map { fileIconResForExtension(it) } +
            LauncherScreen.entries.mapNotNull { appIconRes(it) }).distinct()
    }
    var selectedRes by remember { mutableStateOf<Int?>(null) }
    var browsed by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) decodeSampled(ctx, uri, 768)?.let { browsed = it; selectedRes = null }
    }

    val chosen: Bitmap? = browsed ?: selectedRes?.let { drawableBitmap(ctx, it) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 400.dp),
            shape = RoundedCornerShape(8.dp), color = surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, line), shadowElevation = 16.dp
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(ui("Change Icon"), color = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(ui("Select an icon from the list below, or browse for an image."), color = text.copy(alpha = 0.7f), fontSize = 12.5.sp)

                Column(Modifier.heightIn(max = 230.dp).verticalScroll(rememberScrollState())) {
                    builtIn.chunked(6).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                            row.forEach { res ->
                                val sel = selectedRes == res && browsed == null
                                Box(
                                    Modifier.size(46.dp).clip(RoundedCornerShape(6.dp))
                                        .background(if (sel) accent.copy(alpha = 0.18f) else Color.Transparent)
                                        .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(6.dp))
                                        .clickable { selectedRes = res; browsed = null },
                                    contentAlignment = Alignment.Center
                                ) { PngIcon(res = res, modifier = Modifier.size(34.dp)) }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PropsButton(ui("Browse…"), text, line) { picker.launch("image/*") }
                    if (browsed != null) {
                        Image(bitmap = browsed!!.asImageBitmap(), contentDescription = null,
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)))
                        Text(ui("Selected image"), color = text.copy(alpha = 0.75f), fontSize = 12.sp)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    PropsButton(stringResource(R.string.ok), Color.White, accent, filled = true, enabled = chosen != null) { chosen?.let(onPicked) }
                    PropsButton(ui("Cancel"), text, line) { onDismiss() }
                }
            }
        }
    }
}

// ── Pieces ───────────────────────────────────────────────────────────────────────────────────

/** The item's icon as it will look: custom icon if any, otherwise its normal icon. */
@Composable
private fun ItemIconPreview(file: File, custom: Bitmap?, isDark: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val fallback = remember(file) {
        if (file.isFile && file.extension.equals("desktop", ignoreCase = true))
            runCatching { loadDesktopFileInfo(file, ctx) }.getOrNull()?.takeIf { !ItemCustomization.hasCustomIcon(ctx, file) }?.iconBitmap
        else null
    }
    val bmp = custom ?: fallback
    Box(modifier, contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
        else PngIcon(res = fileIconRes(file), modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun PropsTextField(value: String, onChange: (String) -> Unit, text: Color, line: Color, accent: Color, modifier: Modifier) {
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true,
        textStyle = TextStyle(fontFamily = LocalBluebirdFontFamily.current, color = text, fontSize = 13.sp),
        cursorBrush = SolidColor(accent),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).border(1.dp, line, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) { inner() }
        }
    )
}

@Composable
private fun PropsButton(
    label: String, contentColor: Color, borderOrFill: Color,
    filled: Boolean = false, enabled: Boolean = true, onClick: () -> Unit
) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (filled) borderOrFill.copy(alpha = if (enabled) 1f else 0.4f) else Color.Transparent)
            .border(1.dp, if (filled) Color.Transparent else borderOrFill, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = contentColor, fontSize = 12.5.sp, maxLines = 1) }
}

// ── Helpers ──────────────────────────────────────────────────────────────────────────────────

private fun describeType(file: File, isShortcut: Boolean, shortcutType: String?, pkg: String?, screen: String?): String = when {
    file.isDirectory -> "File folder"
    isShortcut -> "Shortcut (.desktop)"
    file.extension.isBlank() -> "File"
    else -> "${file.extension.uppercase()} File (.${file.extension.lowercase()})"
}

private fun sizeText(bytes: Long): String {
    val human = when {
        bytes < 1024L -> "$bytes bytes"
        bytes < 1_048_576L -> "%.1f KB".format(bytes / 1024f)
        bytes < 1_073_741_824L -> "%.1f MB".format(bytes / 1_048_576f)
        else -> "%.2f GB".format(bytes / 1_073_741_824f)
    }
    return if (bytes >= 1024L) "$human (${"%,d".format(bytes)} bytes)" else human
}

private fun drawableBitmap(ctx: Context, res: Int): Bitmap? = runCatching {
    val d = ResourcesCompat.getDrawable(ctx.resources, res, ctx.theme) ?: return null
    val out = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
    d.setBounds(0, 0, 256, 256)
    d.draw(Canvas(out))
    out
}.getOrNull()

/** Decodes an image from [uri], scaled down so its longest side is at most [maxSide]. */
private fun decodeSampled(ctx: Context, uri: Uri, maxSide: Int): Bitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}.getOrNull()
