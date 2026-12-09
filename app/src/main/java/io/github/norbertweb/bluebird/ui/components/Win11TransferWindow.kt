package io.github.norbertweb.bluebird.ui.components

// ─────────────────────────────────────────────────────────────────────────────
// Windows 11 file-transfer window ("47% complete" / "3 Running Actions").
//
// Behaviour that mirrors Explorer:
//   • ONE block per transfer. Pasting ten files at once is one block ("Copying 10 items …");
//     starting another transfer while one runs adds another block to the SAME window.
//   • Fixed width (449 dp), height follows the content, no resize, maximize button dimmed.
//   • Opens collapsed ("More details": heading, percent, bar, pause, cancel). "More details"
//     expands every block to the speed graph + Name / Time remaining / Items remaining.
//   • Title: "47% complete" for one transfer, "N Running Actions" for several.
//
// Measurements (1 px = 1 dp) were taken from real Windows 11 / Windows 10 screenshots.
// ─────────────────────────────────────────────────────────────────────────────

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.norbertweb.bluebird.CopyJob
import io.github.norbertweb.bluebird.CopyJobStatus
import io.github.norbertweb.bluebird.CopyOpType
import io.github.norbertweb.bluebird.LauncherScreen
import io.github.norbertweb.bluebird.LauncherViewModel
import io.github.norbertweb.bluebird.i18n.ui
import java.io.File
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.text.NumberFormat

/** Window-level state and geometry of the transfer window. */
object TransferWindowUi {
    /** "More details" (expanded) vs "Fewer details". Windows opens collapsed. */
    var expanded by mutableStateOf(false)

    const val WIDTH_DP = 449f
    const val TITLE_BAR_DP = 34f
    private const val BLOCK_COLLAPSED_DP = 89f
    private const val BLOCK_EXPANDED_DP = 216f
    private const val FOOTER_DP = 44f

    /** Client area height (below the title bar) for [jobCount] blocks. */
    fun clientHeightDp(jobCount: Int, expanded: Boolean): Float {
        val n = jobCount.coerceAtLeast(1)
        return n * (if (expanded) BLOCK_EXPANDED_DP else BLOCK_COLLAPSED_DP) + FOOTER_DP
    }

    /** Whole window height, title bar included. */
    /** Extra height per block whose heading needs a second line (job id → dp). */
    val headingExtra = androidx.compose.runtime.mutableStateMapOf<String, Float>()

    fun windowHeightDp(jobCount: Int, expanded: Boolean): Float =
        TITLE_BAR_DP + clientHeightDp(jobCount, expanded) + headingExtra.values.sum()
}

// ── Palette ──────────────────────────────────────────────────────────────────
private class TransferColors(
    val body: Color,
    val text: Color,
    val link: Color,
    val divider: Color,
    val barBorder: Color,
    val barTrack: Color,
    val barFill: Color,
    val barPaused: Color,
    val barError: Color,
    val graphBg: Color,
    val graphBorder: Color,
    val graphBlock: Color,
    val graphBlockLine: Color,
    val graphGrid: Color,
    val graphFill: Color,
    val graphSpeedLine: Color,
    val glyph: Color
)

private val LightTransfer = TransferColors(
    body = Color(0xFFFFFFFF), text = Color(0xFF000000), link = Color(0xFF0066CC),
    divider = Color(0xFFE3E3E3), barBorder = Color(0xFFBCBCBC), barTrack = Color(0xFFE6E6E6),
    barFill = Color(0xFF06B025), barPaused = Color(0xFFDAA520), barError = Color(0xFFC42B1C),
    graphBg = Color(0xFFFFFFFF), graphBorder = Color(0xFFBCBCBC), graphBlock = Color(0xFFA7E591),
    graphBlockLine = Color(0xFF8EDD7B), graphGrid = Color(0xFFCDEFD3), graphFill = Color(0xFF06B025),
    graphSpeedLine = Color(0xFF000000), glyph = Color(0xFF000000)
)

private val DarkTransfer = TransferColors(
    body = Color(0xFF2C2C2C), text = Color(0xFFFFFFFF), link = Color(0xFF60CDFF),
    divider = Color(0xFF4D4D4D), barBorder = Color(0xFF6B6B6B), barTrack = Color(0xFF3D3D3D),
    barFill = Color(0xFF60CDFF), barPaused = Color(0xFFFCE100), barError = Color(0xFFFF99A4),
    graphBg = Color(0xFF242424), graphBorder = Color(0xFF505050), graphBlock = Color(0xFF3E6374),
    graphBlockLine = Color(0xFF4A7388), graphGrid = Color(0xFF2F3437), graphFill = Color(0xFF60CDFF),
    graphSpeedLine = Color(0xFFBDBDBD), glyph = Color(0xFFFFFFFF)
)

// ── Formatting ───────────────────────────────────────────────────────────────

private fun jobFraction(job: CopyJob): Float = when {
    job.status == CopyJobStatus.DONE -> 1f
    job.totalBytes > 0L -> (job.copiedBytes.toFloat() / job.totalBytes).coerceIn(0f, 1f)
    job.totalFiles > 0 -> (job.filesDone.toFloat() / job.totalFiles).coerceIn(0f, 1f)
    else -> 0f
}

private fun jobPercent(job: CopyJob): Int = (jobFraction(job) * 100f).toInt().coerceIn(0, 100)

private fun jobItemCount(job: CopyJob): Int =
    if (job.totalFiles > 0) job.totalFiles else job.sourceNames.size

private fun groupedInt(n: Long): String = NumberFormat.getIntegerInstance().format(n)

/** Windows style size: 3 significant digits ("5.26 GB", "52.6 MB", "526 KB", "12 bytes"). */
private fun winSize(bytes: Long): String {
    fun three(v: Double) = when {
        v >= 100.0 -> "%.0f".format(v)
        v >= 10.0 -> "%.1f".format(v)
        else -> "%.2f".format(v)
    }
    return when {
        bytes >= 1_073_741_824L -> three(bytes / 1_073_741_824.0) + " GB"
        bytes >= 1_048_576L -> three(bytes / 1_048_576.0) + " MB"
        bytes >= 1024L -> three(bytes / 1024.0) + " KB"
        else -> "$bytes bytes"
    }
}

private fun smoothedSpeed(job: CopyJob): Long {
    val tail = job.speedHistory.takeLast(8)
    return if (tail.isEmpty()) job.speedBytesPerSec else tail.sum() / tail.size
}

private fun remainingText(context: android.content.Context, job: CopyJob): String {
    if (job.status == CopyJobStatus.SCANNING) return ui(context, "Calculating…")
    if (job.paused) return ui(context, "Paused")
    val speed = smoothedSpeed(job)
    val remainingBytes = (job.totalBytes - job.copiedBytes).coerceAtLeast(0L)
    if (job.totalBytes <= 0L || speed <= 0L) {
        return if (job.totalBytes <= 0L && job.status == CopyJobStatus.RUNNING)
            ui(context, "A few seconds") else ui(context, "Calculating…")
    }
    val secs = remainingBytes / speed
    return when {
        secs < 1L -> ui(context, "A few seconds")
        secs < 60L -> ui(context, "About") + " " + secs + " " + ui(context, if (secs == 1L) "second" else "seconds")
        secs < 3600L -> {
            val m = (secs + 30) / 60
            ui(context, "About") + " " + m + " " + ui(context, if (m == 1L) "minute" else "minutes")
        }
        secs < 86_400L -> {
            val h = (secs + 1800) / 3600
            ui(context, "About") + " " + h + " " + ui(context, if (h == 1L) "hour" else "hours")
        }
        else -> ui(context, "More than 1 day")
    }
}

private fun speedText(context: android.content.Context, job: CopyJob): String {
    val s = if (job.paused || job.status != CopyJobStatus.RUNNING) 0L else job.speedBytesPerSec
    return ui(context, "Speed") + ": " + (if (job.totalBytes <= 0L && s == 0L) "0 bytes/s" else winSize(s) + "/s")
}

private fun verbOf(context: android.content.Context, op: CopyOpType): String = when (op) {
    CopyOpType.MOVE -> ui(context, "Moving")
    CopyOpType.EXTRACT -> ui(context, "Extracting")
    CopyOpType.COMPRESS -> ui(context, "Compressing")
    CopyOpType.DELETE -> ui(context, "Deleting")
    else -> ui(context, "Copying")
}

private fun dirLabel(context: android.content.Context, path: String): String {
    if (path.isBlank()) return ""
    val f = File(path)
    return f.name.ifBlank { ui(context, "Internal storage") }
}

/** The title-bar text: "47% complete" or "N Running Actions". */
fun transferWindowTitle(context: android.content.Context, jobs: List<CopyJob>): String = when {
    jobs.isEmpty() -> ui(context, "File operation")
    jobs.size == 1 -> {
        val j = jobs[0]
        if (j.status == CopyJobStatus.ERROR) ui(context, "Operation failed")
        else jobPercent(j).toString() + "% " + ui(context, "complete")
    }
    else -> jobs.size.toString() + " " + ui(context, "Running Actions")
}

// ── Window content ───────────────────────────────────────────────────────────

@Composable
fun Win11TransferWindowContent(isDark: Boolean, viewModel: LauncherViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val jobs = uiState.copyJobs
    val c = if (isDark) DarkTransfer else LightTransfer
    val expanded = TransferWindowUi.expanded

    Column(Modifier.fillMaxSize().background(c.body)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                jobs.forEach { job ->
                    androidx.compose.runtime.key(job.id) {
                        TransferBlock(job = job, expanded = expanded, c = c, viewModel = viewModel)
                    }
                }
            }
        }
        TransferFooter(expanded = expanded, c = c, onToggle = { TransferWindowUi.expanded = !expanded })
    }
}

@Composable
private fun TransferBlock(job: CopyJob, expanded: Boolean, c: TransferColors, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val fraction = jobFraction(job)
    val isError = job.status == CopyJobStatus.ERROR
    val finished = job.status == CopyJobStatus.DONE || job.status == CopyJobStatus.CANCELLED || isError
    val extra = TransferWindowUi.headingExtra[job.id] ?: 0f
    val blockHeight = (if (expanded) 216f else 89f).dp + extra.dp
    androidx.compose.runtime.DisposableEffect(job.id) { onDispose { TransferWindowUi.headingExtra.remove(job.id) } }

    Box(Modifier.fillMaxWidth().height(blockHeight)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 26.dp)) {
            Spacer(Modifier.height(11.dp))
            TransferHeading(job, c, onOpenDir = { path ->
                // A link to a file (a .zip) opens the folder that holds it.
                val f = File(path)
                val dir = if (f.isDirectory) f else f.parentFile ?: f
                viewModel.openWindow(LauncherScreen.FILE_EXPLORER, mapOf("path" to dir.absolutePath))
            })
            // Percent row with pause / cancel on the right.
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                val label = when {
                    isError -> job.error ?: ui(context, "Operation failed")
                    job.status == CopyJobStatus.CANCELLED -> ui(context, "Cancelled")
                    job.status == CopyJobStatus.SCANNING -> ui(context, "Discovering items…")
                    job.paused -> jobPercent(job).toString() + "% " + ui(context, "complete") + " - " + ui(context, "Paused")
                    else -> jobPercent(job).toString() + "% " + ui(context, "complete")
                }
                Text(
                    text = label,
                    color = if (isError) c.barError else c.text,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!finished || isError) {
                    if (!finished) {
                        GlyphButton(c, paused = job.paused, isPause = true) {
                            if (job.paused) viewModel.resumeCopyJob(job.id) else viewModel.pauseCopyJob(job.id)
                        }
                    }
                    GlyphButton(c, paused = false, isPause = false) {
                        if (isError) viewModel.dismissCopyJob(job.id) else viewModel.cancelCopyJob(job.id)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            if (expanded) {
                SpeedGraph(job, fraction, c)
                Spacer(Modifier.height(10.dp))
                val nameLine = job.currentFileName.ifBlank { job.sourceNames.firstOrNull().orEmpty() }
                val itemsLeft = (jobItemCount(job) - job.filesDone).coerceAtLeast(0)
                val itemsText = if (job.totalBytes > 0L)
                    groupedInt(itemsLeft.toLong()) + " (" + winSize((job.totalBytes - job.copiedBytes).coerceAtLeast(0L)) + ")"
                else groupedInt(itemsLeft.toLong())
                DetailLine(ui(context, "Name") + ":", nameLine, c)
                DetailLine(ui(context, "Time remaining") + ":", remainingText(context, job), c)
                DetailLine(ui(context, "Items remaining") + ":", itemsText, c)
            } else {
                ProgressBar(fraction, job, c)
            }
        }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(c.divider))
    }
}

@Composable
private fun TransferHeading(job: CopyJob, c: TransferColors, onOpenDir: (String) -> Unit) {
    val context = LocalContext.current
    val count = jobItemCount(job)
    val itemWord = ui(context, if (count == 1) "item" else "items")
    val from = dirLabel(context, job.sourceDir)
    val to = dirLabel(context, job.destDir)
    val text = remember(job.operation, count, job.sourceDir, job.destDir, c) {
        buildAnnotatedString {
            append(verbOf(context, job.operation) + " " + groupedInt(count.toLong()) + " " + itemWord)
            if (job.operation != CopyOpType.DELETE) {
                if (from.isNotEmpty()) {
                    append(" " + ui(context, "from") + " ")
                    val s = length
                    pushStyle(SpanStyle(color = c.link))
                    append(from)
                    pop()
                    addStringAnnotation("dir", job.sourceDir, s, length)
                }
                if (to.isNotEmpty()) {
                    append(" " + ui(context, "to") + " ")
                    val s = length
                    pushStyle(SpanStyle(color = c.link))
                    append(to)
                    pop()
                    addStringAnnotation("dir", job.destDir, s, length)
                }
            } else if (from.isNotEmpty()) {
                append(" " + ui(context, "from") + " ")
                val s = length
                pushStyle(SpanStyle(color = c.link))
                append(from)
                pop()
                addStringAnnotation("dir", job.sourceDir, s, length)
            }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = text,
        color = c.text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        // Long names wrap onto a second line (the block and the window grow by one line) instead of
        // being squeezed into one clipped line.
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = {
            layout = it
            val extraDp = if (it.lineCount >= 2) 16f else 0f
            if (TransferWindowUi.headingExtra[job.id] != extraDp) TransferWindowUi.headingExtra[job.id] = extraDp
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 16.dp)
            .pointerInput(text) {
                detectTapGestures { pos ->
                    val l = layout ?: return@detectTapGestures
                    val off = l.getOffsetForPosition(pos)
                    text.getStringAnnotations("dir", off, off).firstOrNull()?.let { onOpenDir(it.item) }
                }
            }
    )
}

@Composable
private fun GlyphButton(c: TransferColors, paused: Boolean, isPause: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.width(44.dp).height(24.dp).clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(10.dp)) {
            val sw = 1.4.dp.toPx()
            if (isPause && paused) {
                // Resume: small right-pointing triangle.
                val p = Path().apply {
                    moveTo(size.width * 0.15f, 0f); lineTo(size.width * 0.95f, size.height / 2f)
                    lineTo(size.width * 0.15f, size.height); close()
                }
                drawPath(p, c.glyph)
            } else if (isPause) {
                val bw = 2.2.dp.toPx()
                drawRect(c.glyph, Offset(size.width * 0.15f, 0f), Size(bw, size.height))
                drawRect(c.glyph, Offset(size.width * 0.85f - bw, 0f), Size(bw, size.height))
            } else {
                drawLine(c.glyph, Offset(0f, 0f), Offset(size.width, size.height), sw, StrokeCap.Butt)
                drawLine(c.glyph, Offset(size.width, 0f), Offset(0f, size.height), sw, StrokeCap.Butt)
            }
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float, job: CopyJob, c: TransferColors) {
    val fill = when {
        job.status == CopyJobStatus.ERROR -> c.barError
        job.paused -> c.barPaused
        else -> c.barFill
    }
    Box(
        Modifier.fillMaxWidth().height(15.dp)
            .background(c.barTrack)
            .border(1.dp, c.barBorder)
    ) {
        Canvas(Modifier.fillMaxSize().padding(1.dp)) {
            drawRect(fill, Offset.Zero, Size(size.width * fraction, size.height))
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, c: TransferColors) {
    Row(Modifier.fillMaxWidth().height(17.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = c.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.width(108.dp))
        Text(value, color = c.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SpeedGraph(job: CopyJob, fraction: Float, c: TransferColors) {
    val context = LocalContext.current
    val speedLabel = speedText(context, job)
    Box(Modifier.fillMaxWidth().height(82.dp).background(c.graphBg).border(1.dp, c.graphBorder)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val doneW = w * fraction
            val gridDx = 39.dp.toPx()
            val gridDy = 15.dp.toPx()
            val line = 1.dp.toPx()
            // Progress block.
            drawRect(c.graphBlock, Offset.Zero, Size(doneW, h))
            // Grid: darker green lines inside the block, pale green outside.
            var x = gridDx
            while (x < w) {
                drawLine(if (x < doneW) c.graphBlockLine else c.graphGrid, Offset(x, 0f), Offset(x, h), line)
                x += gridDx
            }
            var y = h - gridDy
            while (y > 0f) {
                drawLine(c.graphGrid, Offset(doneW, y), Offset(w, y), line)
                drawLine(c.graphBlockLine, Offset(0f, y), Offset(doneW, y), line)
                y -= gridDy
            }
            // Throughput area chart across the finished part.
            val samples = job.speedHistory
            val peak = (samples.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat() * 1.15f
            if (samples.size >= 2 && doneW > 2f) {
                val path = Path()
                path.moveTo(0f, h)
                samples.forEachIndexed { i, s ->
                    val px = doneW * i / (samples.size - 1)
                    val py = h - (s / peak) * (h - 6.dp.toPx())
                    path.lineTo(px, py)
                }
                path.lineTo(doneW, h)
                path.close()
                drawPath(path, c.graphFill)
            }
            // Speed line at the current throughput.
            val cur = if (job.paused || job.status != CopyJobStatus.RUNNING) 0L else job.speedBytesPerSec
            val ly = (h - (cur / peak) * (h - 6.dp.toPx())).coerceIn(2.dp.toPx(), h - 1f)
            drawLine(c.graphSpeedLine, Offset(0f, ly), Offset(w, ly), line)
        }
        Text(
            text = speedLabel,
            color = c.text,
            fontSize = 11.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 3.dp)
        )
    }
}

@Composable
private fun TransferFooter(expanded: Boolean, c: TransferColors, onToggle: () -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().height(44.dp).clickable(onClick = onToggle).padding(start = 26.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(20.dp).border(1.dp, c.glyph.copy(alpha = 0.75f), CircleShape), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(8.dp)) {
                val sw = 1.3.dp.toPx()
                val path = Path()
                if (expanded) { // chevron up
                    path.moveTo(0f, size.height * 0.7f); path.lineTo(size.width / 2f, size.height * 0.25f); path.lineTo(size.width, size.height * 0.7f)
                } else { // chevron down
                    path.moveTo(0f, size.height * 0.3f); path.lineTo(size.width / 2f, size.height * 0.75f); path.lineTo(size.width, size.height * 0.3f)
                }
                drawPath(path, c.glyph, style = Stroke(width = sw, cap = StrokeCap.Round))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(ui(context, if (expanded) "Fewer details" else "More details"), color = c.text, fontSize = 12.sp)
    }
}

/** Small title-bar glyph: a clock for one transfer, two arrows for several. */
@Composable
fun TransferTitleIcon(multiple: Boolean, tint: Color) {
    Canvas(Modifier.size(14.dp)) {
        val sw = 1.2.dp.toPx()
        if (!multiple) {
            drawCircle(tint, radius = size.minDimension / 2f - sw / 2f, style = Stroke(sw))
            drawLine(tint, Offset(size.width / 2f, size.height / 2f), Offset(size.width / 2f, size.height * 0.22f), sw)
            drawLine(tint, Offset(size.width / 2f, size.height / 2f), Offset(size.width * 0.72f, size.height / 2f), sw)
        } else {
            val green = Color(0xFF2E9B3E)
            val blue = Color(0xFF3A78D0)
            drawLine(green, Offset(0f, size.height * 0.3f), Offset(size.width * 0.9f, size.height * 0.3f), sw * 1.4f)
            drawLine(green, Offset(size.width * 0.9f, size.height * 0.3f), Offset(size.width * 0.65f, size.height * 0.08f), sw * 1.4f)
            drawLine(green, Offset(size.width * 0.9f, size.height * 0.3f), Offset(size.width * 0.65f, size.height * 0.52f), sw * 1.4f)
            drawLine(blue, Offset(size.width, size.height * 0.72f), Offset(size.width * 0.1f, size.height * 0.72f), sw * 1.4f)
            drawLine(blue, Offset(size.width * 0.1f, size.height * 0.72f), Offset(size.width * 0.35f, size.height * 0.5f), sw * 1.4f)
            drawLine(blue, Offset(size.width * 0.1f, size.height * 0.72f), Offset(size.width * 0.35f, size.height * 0.94f), sw * 1.4f)
        }
    }
}

data class TransferTitleInfo(val title: String, val multiple: Boolean)

/** Live title for the window's title bar ("47% complete" / "3 Running Actions"). */
@Composable
fun rememberTransferTitleInfo(viewModel: LauncherViewModel): TransferTitleInfo {
    val context = LocalContext.current
    val flow = remember(viewModel) {
        viewModel.uiState
            .map { TransferTitleInfo(transferWindowTitle(context, it.copyJobs), it.copyJobs.size > 1) }
            .distinctUntilChanged()
    }
    val info by flow.collectAsStateWithLifecycle(initialValue = TransferTitleInfo("", false))
    return info
}

/** Number of blocks currently in the window (drives the window height). */
@Composable
fun rememberTransferJobCount(viewModel: LauncherViewModel): Int {
    val flow = remember(viewModel) { viewModel.uiState.map { it.copyJobs.size }.distinctUntilChanged() }
    val n by flow.collectAsStateWithLifecycle(initialValue = 1)
    return n
}
