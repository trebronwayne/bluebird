package io.github.norbertweb.bluebird.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.ui.components.DEFAULT_WALLPAPERS
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences
import io.github.norbertweb.bluebird.ui.components.DesktopWallpaperMode
import io.github.norbertweb.bluebird.ui.components.wallpaperGradients

// ─────────────────────────────────────────────────────────────────────────────
// Little desktop pictures for Settings, drawn with Compose (no bitmaps): the Settings home hero
// ("This device" with the real wallpaper) and the theme previews under Personalization → Themes,
// like Windows 11's Settings. A mini desktop = wallpaper + one window + a centred taskbar.
// ─────────────────────────────────────────────────────────────────────────────

/** One mini desktop. [split] draws the left half light and the right half dark ("system" theme). */
@Composable
internal fun DesktopThumbnail(
    previewDark: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    corner: Dp = 8.dp,
    split: Boolean = false,
    /** Show this bundled wallpaper instead of the one currently applied (theme tiles). */
    wallpaperIndex: Int? = null
) {
    val ctx = LocalContext.current
    val prefs = remember { DesktopPreferences(ctx) }
    val mode = if (wallpaperIndex != null) DesktopWallpaperMode.DEFAULT else remember { prefs.wallpaperMode }
    val customUri = remember { prefs.customWallpaperUri }
    val imageIdx = wallpaperIndex ?: remember { prefs.wallpaperImageIndex }
    val gradIdx = remember { prefs.wallpaperGradientIndex }
    val shape = RoundedCornerShape(corner)

    Box(modifier.aspectRatio(16f / 10f).clip(shape)) {
        when {
            mode == DesktopWallpaperMode.CUSTOM && customUri.isNotEmpty() ->
                AsyncImage(
                    model = Uri.parse(customUri), contentDescription = null,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                )
            mode == DesktopWallpaperMode.DEFAULT && DEFAULT_WALLPAPERS.isNotEmpty() ->
                Image(
                    painter = painterResource(DEFAULT_WALLPAPERS[imageIdx.mod(DEFAULT_WALLPAPERS.size)]),
                    contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            else -> Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(wallpaperGradients[gradIdx.mod(wallpaperGradients.size)])
                )
            )
        }
        if (split) {
            Box(Modifier.fillMaxSize().clip(HalfShape(left = true))) { MiniDesktopChrome(false, accent, Modifier.fillMaxSize()) }
            Box(Modifier.fillMaxSize().clip(HalfShape(left = false))) { MiniDesktopChrome(true, accent, Modifier.fillMaxSize()) }
        } else {
            MiniDesktopChrome(previewDark, accent, Modifier.fillMaxSize())
        }
    }
}

private class HalfShape(private val left: Boolean) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline =
        androidx.compose.ui.graphics.Outline.Rectangle(
            if (left) androidx.compose.ui.geometry.Rect(0f, 0f, size.width / 2f, size.height)
            else androidx.compose.ui.geometry.Rect(size.width / 2f, 0f, size.width, size.height)
        )
}

/** Window + taskbar for one theme. Positions are proportional so it reads at any thumbnail size. */
@Composable
private fun MiniDesktopChrome(dark: Boolean, accent: Color, modifier: Modifier) {
    val windowFill = if (dark) Color(0xFF202020) else Color(0xFFF8F8F8)
    val title = if (dark) Color(0xFF2B2B2B) else Color(0xFFFFFFFF)
    val line = if (dark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f)
    val taskbar = if (dark) Color(0xE61C1C1C) else Color(0xE6F3F3F3)
    Box(modifier) {
        // Window
        Column(
            Modifier
                .align(Alignment.Center)
                .offset(y = (-6).dp)
                .fillMaxWidth(0.62f)
                .fillMaxHeight(0.58f)
                .clip(RoundedCornerShape(5.dp))
                .background(windowFill)
                .border(0.5.dp, line, RoundedCornerShape(5.dp))
        ) {
            Row(
                Modifier.fillMaxWidth().height(10.dp).background(title).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                repeat(3) { Box(Modifier.padding(start = 3.dp).size(3.dp).background(line, CircleShape)) }
            }
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth(0.7f).height(3.dp).background(line, CircleShape))
                Box(Modifier.fillMaxWidth(0.5f).height(3.dp).background(line, CircleShape))
                Box(Modifier.width(22.dp).height(7.dp).background(accent, RoundedCornerShape(2.dp)))
            }
        }
        // Taskbar with a centred Start button and a few app dots
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(11.dp).background(taskbar),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(5.dp).background(accent, RoundedCornerShape(1.dp)))
            repeat(3) { Box(Modifier.padding(start = 4.dp).size(5.dp).background(line, RoundedCornerShape(1.dp))) }
        }
    }
}

/** A theme tile: preview picture with an accent outline when applied, and a label under it. */
@Composable
internal fun ThemePreviewCard(
    label: String,
    previewDark: Boolean,
    split: Boolean,
    selected: Boolean,
    accent: Color,
    textColor: Color,
    scale: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val outer = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier.clip(outer).clickable(onClick = onClick).padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .border(if (selected) 2.dp else 1.dp, if (selected) accent else textColor.copy(alpha = 0.14f), outer)
                .padding(4.dp)
        ) {
            DesktopThumbnail(previewDark, accent, Modifier.fillMaxWidth(), corner = 6.dp, split = split)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(16.dp)
                    .border(if (selected) 5.dp else 1.5.dp, if (selected) accent else textColor.copy(alpha = 0.55f), CircleShape)
            )
            Text(
                label, color = textColor, fontSize = (12.5f * scale).sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
