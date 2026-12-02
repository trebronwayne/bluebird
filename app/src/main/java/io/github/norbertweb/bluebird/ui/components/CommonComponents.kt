package io.github.norbertweb.bluebird.ui.components

import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.R
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import dev.chrisbanes.haze.HazeState
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    cornerRadius: Dp = 12.dp,
    blur: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = if (isDark) bluebirdColors.GlassDark else bluebirdColors.GlassLight
    val borderColor = if (isDark) bluebirdColors.GlassBorderDark else bluebirdColors.GlassBorderLight

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .border(
                width = 0.5.dp,
                color = borderColor,
                shape = RoundedCornerShape(cornerRadius)
            ),
        content = content
    )
}

/**
 * Shared "floating glass panel" surface — used by Action Center, Widgets
 * Panel, and Notification Toasts.
 *
 * Uses real Windows 11 Acrylic (see HazeBlurSetup.kt's windowsAcrylic —
 * Haze's FluentMaterials, values from Microsoft's own WinUI 3 Figma spec)
 * tinted by [accent] — a muted color sampled from Bluebird's own active
 * wallpaper (see WallpaperAccent.kt), the same as every other flyout.
 *
 * Pass [hazeState] (the shared one from DesktopScreen) to opt a caller
 * into the real backdrop blur + soft floating shadow. Callers that don't
 * have a HazeState handy (or don't want the blur cost — e.g. a toast
 * that's on/off screen fast) can omit it; they get a flat but still
 * accent-tinted fallback color instead of a fixed hardcoded palette.
 */
@Composable
fun AcrylicSurface(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    accent: Color = DS.accentStart,
    cornerRadius: Dp = 8.dp,
    hazeState: HazeState? = null,
    /** Flat colour used when Transparency is off (e.g. a darker backdrop so cards on it stand out). */
    solidBody: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (isDark) DS.borderDark else DS.borderLight

    Box(
        modifier = modifier
            .then(
                if (hazeState != null)
                    Modifier.softShadow(cornerRadius = cornerRadius, blurRadius = 28.dp, alpha = 0.24f, offsetY = 10.dp)
                else Modifier
            )
            .then(
                if (hazeState != null)
                    // Blur on: Haze Acrylic. Off: the Add app dialog's flat solid surface.
                    Modifier.shellPanelFill(hazeState, accent, isDark, shape, solidBody)
                else {
                    // No HazeState: flat fallback, still tonally tied to the wallpaper
                    // accent (blended toward the neutral surface base) instead of a
                    // fixed hardcoded color.
                    val base = if (isDark) DS.surfaceDark else DS.surfaceLight
                    val fallback = lerp(base, accent, 0.12f).copy(alpha = if (isDark) 0.92f else 0.94f)
                    Modifier.clip(shape).background(fallback)
                }
            )
            .border(width = 0.5.dp, color = if (!LocalTransparencyEnabled.current && isDark) Color.Transparent else borderColor, shape = shape),
        content = content
    )
}

@Composable
fun bluebirdButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    val bgColor = if (isPressed)
        bluebirdColors.AccentBlue.copy(alpha = 0.3f)
    else if (isDark)
        bluebirdColors.HoverBg
    else
        bluebirdColors.HoverBgLight

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() }
                )
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun TaskbarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    isHovered: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    var hovered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                when {
                    isActive -> bluebirdColors.AccentBlue.copy(alpha = 0.3f)
                    hovered -> bluebirdColors.HoverBg
                    else -> Color.Transparent
                }
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClick() })
            }
            .padding(6.dp),
        contentAlignment = Alignment.Center,
        content = content
    )

    // Active indicator line
    if (isActive) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(3.dp)
                .background(
                    bluebirdColors.AccentBlue,
                    RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
                )
        )
    }
}

@Composable
fun WindowTitleBar(
    title: String,
    isDark: Boolean = true,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onClose: () -> Unit
) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
    val btnHover = if (isDark) Color(0x20FFFFFF) else Color(0x20000000)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(if (isDark) Color(0xFF2C2C2C) else Color(0xFFEFEFEF)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )

        // Window controls
        listOf(
            Triple(FluentIcon.Minimize, stringResource(R.string.minimize), onMinimize),
            Triple(FluentIcon.CropSquare, stringResource(R.string.maximize), onMaximize),
            Triple(FluentIcon.Close, stringResource(R.string.close), onClose)
        ).forEachIndexed { index, (icon, desc, action) ->
            var hovered by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .size(46.dp, 32.dp)
                    .background(
                        if (hovered && index == 2) bluebirdColors.Error
                        else if (hovered) btnHover
                        else Color.Transparent
                    )
                    .pointerInput(Unit) { detectTapGestures(onTap = { action() }) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = desc,
                    tint = if (hovered && index == 2) Color.White else textColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun QuickToggle(
    label: String,
    icon: @Composable () -> Unit,
    isActive: Boolean,
    onClick: () -> Unit,
    isDark: Boolean = true
) {
    val bgColor = if (isActive) bluebirdColors.AccentBlue.copy(alpha = 0.25f)
    else if (isDark) Color(0xFF3C3C3C) else Color(0xFFE5E5E5)

    val borderColor = if (isActive) bluebirdColors.AccentBlue.copy(alpha = 0.6f)
    else if (isDark) Color(0x20FFFFFF) else Color(0x20000000)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(0.5.dp, borderColor, RoundedCornerShape(8.dp))
            .pointerInput(Unit) { detectTapGestures(onTap = { onClick() }) }
            .padding(8.dp)
    ) {
        icon()
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun SliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    leadingIcon: @Composable () -> Unit,
    isDark: Boolean = true
) {
    val textColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        leadingIcon()
        Spacer(modifier = Modifier.width(8.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = bluebirdColors.AccentBlue,
                activeTrackColor = bluebirdColors.AccentBlue
            )
        )
    }
}

@Composable
fun AppIconSmall(
    drawable: android.graphics.drawable.Drawable?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    if (drawable != null) {
        val bitmap = remember(drawable) {
            val bmp = android.graphics.Bitmap.createBitmap(
                drawable.intrinsicWidth.coerceAtLeast(1),
                drawable.intrinsicHeight.coerceAtLeast(1),
                android.graphics.Bitmap.Config.ARGB_8888
            )
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(bluebirdColors.AccentBlue, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = contentDescription.firstOrNull()?.toString() ?: "?",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
