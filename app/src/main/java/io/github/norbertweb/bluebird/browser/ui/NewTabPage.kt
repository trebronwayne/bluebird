package io.github.norbertweb.bluebird.browser.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.R
import io.github.norbertweb.bluebird.browser.model.Bookmark
import io.github.norbertweb.bluebird.browser.model.HistoryEntry
import io.github.norbertweb.bluebird.browser.model.SearchEngine
import io.github.norbertweb.bluebird.browser.ui.components.*
import io.github.norbertweb.bluebird.browser.ui.theme.EdgeColors
import io.github.norbertweb.bluebird.browser.utils.UrlUtils
import io.github.norbertweb.bluebird.ui.theme.LocalBluebirdFontFamily

data class QuickLink(val title: String, val url: String, val faviconUrl: String?, val color: Long)

/** Favorites first, then your most-visited sites, then Edge-style defaults. */
fun buildQuickLinks(bookmarks: List<Bookmark>, history: List<HistoryEntry>, max: Int = 10): List<QuickLink> {
    val out = LinkedHashMap<String, QuickLink>()
    fun add(title: String, url: String, icon: String? = UrlUtils.faviconUrl(url)) {
        val host = UrlUtils.host(url)?.removePrefix("www.") ?: return
        if (out.size < max && host !in out) out[host] = QuickLink(title.ifBlank { host }, url, icon, UrlUtils.colorForUrl(url))
    }
    bookmarks.forEach { add(it.title, it.url) }
    history.groupBy { UrlUtils.host(it.url)?.removePrefix("www.") }.entries
        .filter { it.key != null }.sortedByDescending { it.value.size }
        .forEach { (_, v) -> add(v.first().title.substringBefore(" - ").substringBefore(" | "), v.first().url) }
    // Built-in suggestions show a letter: nothing is fetched from a site you have not opened.
    listOf(
        "Microsoft 365" to "https://www.microsoft365.com", "YouTube" to "https://www.youtube.com",
        "Bing" to "https://www.bing.com", "Outlook" to "https://outlook.live.com",
        "GitHub" to "https://github.com", "Wikipedia" to "https://www.wikipedia.org",
        "WhatsApp" to "https://web.whatsapp.com", "Google" to "https://www.google.com",
        "LinkedIn" to "https://www.linkedin.com", "X" to "https://x.com"
    ).forEach { add(it.first, it.second, icon = null) }
    return out.values.toList()
}

/** Edge new-tab page: optional scenic wallpaper, centred search box, quick links, Personalize. */
@Composable
fun NewTabPage(
    colors: EdgeColors,
    engine: SearchEngine,
    showWallpaper: Boolean,
    showQuickLinks: Boolean,
    quickLinks: List<QuickLink>,
    onSearch: (String) -> Unit,
    onOpen: (String) -> Unit,
    onPersonalize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = colors.isDark
    BoxWithConstraints(modifier.fillMaxSize().background(colors.page)) {
        if (showWallpaper) Wallpaper(dark)
        val boxWidth = maxWidth
        val boxHeight = maxHeight
        val compact = boxWidth < 520.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(if (compact) 36.dp else (boxHeight * 0.1f).coerceIn(28.dp, 90.dp)))
            val onWall = showWallpaper
            val brandColor = if (onWall) Color.White else colors.text
            Row(verticalAlignment = Alignment.CenterVertically) {
                BluebirdLogo(if (compact) 34.dp else 44.dp)
                Spacer(Modifier.width(12.dp))
                EdgeText("Bluebird", brandColor, size = if (compact) 28.sp else 36.sp, weight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(if (compact) 20.dp else 28.dp))

            NtpSearchBox(colors, onWall, engine, onSearch, Modifier.widthIn(max = 640.dp).fillMaxWidth())

            if (showQuickLinks) {
                Spacer(Modifier.height(if (compact) 24.dp else 36.dp))
                val cols = (((boxWidth - 32.dp) / 96.dp).toInt()).coerceIn(2, 5)
                Column(Modifier.widthIn(max = 96.dp * 5).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    quickLinks.take(cols * 2).chunked(cols).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { QuickTile(it, colors, onWall, onOpen) }
                            repeat(cols - row.size) { Spacer(Modifier.width(88.dp)) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            Pill(stringResource(R.string.edge_personalize), colors, onWall, onPersonalize)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NtpSearchBox(colors: EdgeColors, onWall: Boolean, engine: SearchEngine, onSearch: (String) -> Unit, modifier: Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var query by remember { mutableStateOf("") }
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(onSearch)
    }
    val shape = RoundedCornerShape(28.dp)
    val fill = if (onWall && colors.isDark) Color(0xCC3B3B3B) else colors.field
    Row(
        modifier.height(52.dp)
            .shadow(if (colors.isDark) 0.dp else 3.dp, shape)
            .clip(shape).background(fill, shape)
            .then(if (colors.isDark) Modifier else Modifier.border(1.dp, colors.chipBorder, shape))
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FluentIcon(FluentIcons.Search, null, tint = colors.icon, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) EdgeText(stringResource(R.string.edge_search_the_web), colors.textSecondary, size = 15.sp)
            BasicTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                textStyle = TextStyle(color = colors.text, fontSize = 15.sp, fontFamily = LocalBluebirdFontFamily.current),
                cursorBrush = SolidColor(colors.focusRing),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, keyboardType = KeyboardType.Uri),
                keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank()) onSearch(query) }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        EdgeButton(40.dp, {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            runCatching { voice.launch(intent) }
        }) { EdgeGlyphIcon(EdgeGlyph.MIC, colors.icon, 20.dp) }
        EdgeButton(40.dp, { if (query.isNotBlank()) onSearch(query) }) { FluentIcon(FluentIcons.Search, stringResource(R.string.edge_search), tint = colors.icon, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun QuickTile(link: QuickLink, colors: EdgeColors, onWall: Boolean, onOpen: (String) -> Unit) {
    Column(
        Modifier.width(88.dp).clip(RoundedCornerShape(10.dp)).clickable { onOpen(link.url) }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(if (onWall && colors.isDark) Color(0xCC3B3B3B) else colors.field)
                .then(if (colors.isDark) Modifier else Modifier.border(1.dp, colors.chipBorder, RoundedCornerShape(10.dp))),
            contentAlignment = Alignment.Center
        ) { SiteIcon(link.faviconUrl, link.title, link.color, 26.dp) }
        Spacer(Modifier.height(6.dp))
        EdgeText(link.title, if (onWall) Color.White else colors.text, size = 11.sp)
    }
}

@Composable
private fun Pill(label: String, colors: EdgeColors, onWall: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.height(36.dp).clip(shape).background(if (onWall && colors.isDark) Color(0xCC1F1F1F) else colors.chip, shape)
            .border(1.dp, colors.chipBorder, shape).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FluentIcon(FluentIcons.Sparkle, null, tint = colors.icon, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        EdgeText(label, colors.text, size = 13.sp)
    }
}

/** Bluebird's own launcher icon (read from the app, so it always matches the real icon). */
@Composable
private fun BluebirdLogo(size: androidx.compose.ui.unit.Dp) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val bmp = remember { io.github.norbertweb.bluebird.webapps.WebAppIcons.bluebird(context) }
    if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)))
}

/** Edge's calm lake-and-hills wallpaper, drawn in code (no image download). Dimmed in dark mode. */
@Composable
private fun Wallpaper(dark: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val sky = if (dark) listOf(Color(0xFF0B1626), Color(0xFF1B3550), Color(0xFF2D5876))
                  else listOf(Color(0xFF2F6DB5), Color(0xFF7FB4E5), Color(0xFFD4E8F6))
        drawRect(Brush.verticalGradient(sky, 0f, h * .62f), size = Size(w, h * .62f))
        fun hills(base: Float, amp: Float, color: Color, phase: Float) {
            val p = Path().apply {
                moveTo(0f, h)
                lineTo(0f, base)
                var x = 0f
                while (x <= w) { lineTo(x, base - amp * kotlin.math.sin((x / w) * 6.28f * 1.2f + phase).toFloat().let { (it + 1f) / 2f }); x += w / 40f }
                lineTo(w, h); close()
            }
            drawPath(p, color)
        }
        hills(h * .60f, h * .10f, if (dark) Color(0xFF16222F) else Color(0xFF7C8FA6), 0.6f)
        hills(h * .62f, h * .07f, if (dark) Color(0xFF3A2A25) else Color(0xFFB67B5C), 2.1f)
        val lake = if (dark) listOf(Color(0xFF254A66), Color(0xFF0E1D2C)) else listOf(Color(0xFF8CC3EA), Color(0xFF3C86C6))
        drawRect(Brush.verticalGradient(lake, h * .64f, h), Offset(0f, h * .64f), Size(w, h * .36f))
        drawRect(Color.Black.copy(alpha = if (dark) .25f else 0f), size = Size(w, h))
    }
}
