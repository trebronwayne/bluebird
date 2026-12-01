package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

// ─────────────────────────────────────────────────────────────────────────────
// SHELL SURFACES — Start, Search, Widgets, Calendar, Action Center
//
// One recipe for every big flyout, taken from the Add app dialog:
//   • Transparency OFF → a flat, solid surface: dark #202020 / light #F8F8F8, smooth rounded edge,
//     NO outline in dark mode. (This is exactly the dialog's container colour.)
//   • Transparency ON  → real Haze Acrylic with a legibility scrim, as before.
//
// Inside a panel the header (search bar band) sits one step LIGHTER than the body and the footer
// one step DARKER, so the three zones read as elevations of the same surface in both modes.
// ─────────────────────────────────────────────────────────────────────────────

/** Solid body colour used whenever Transparency effects is off. Same value as the Add app dialog. */
fun shellSolidBody(isDark: Boolean): Color = if (isDark) Color(0xFF202020) else Color(0xFFF8F8F8)

/** Header band (the zone holding the search bar): one step lighter than the body. */
@Composable
fun shellHeaderFill(isDark: Boolean): Color =
    if (LocalTransparencyEnabled.current) {
        if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.45f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.035f) else Color.White.copy(alpha = 0.75f)
    }

/** Footer band (user / power bar): one step darker than the body. */
@Composable
fun shellFooterFill(isDark: Boolean): Color =
    if (LocalTransparencyEnabled.current) {
        if (isDark) Color.Black.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.045f)
    } else {
        if (isDark) Color.Black.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.04f)
    }

/** Hairline between header / body / footer. Quieter on the flat dialog-style surface. */
@Composable
fun shellZoneDivider(isDark: Boolean): Color =
    if (LocalTransparencyEnabled.current) {
        if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.09f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)
    }

/** Search field fill that sits on the header band. */
@Composable
fun shellSearchFieldFill(isDark: Boolean, focused: Boolean): Color =
    if (LocalTransparencyEnabled.current) {
        when {
            isDark && focused -> Color.White.copy(alpha = 0.13f)
            isDark -> Color.White.copy(alpha = 0.09f)
            focused -> Color.White.copy(alpha = 0.95f)
            else -> Color.White.copy(alpha = 0.72f)
        }
    } else {
        when {
            isDark && focused -> Color(0xFF2E2E2E)
            isDark -> Color(0xFF2A2A2A)
            focused -> Color.White
            else -> Color(0xFFFFFFFF).copy(alpha = 0.9f)
        }
    }

/**
 * The surface of a big shell flyout (Start, Search, Widgets, Calendar, Action Center).
 * Transparency on: Haze Acrylic + scrim + faint edge. Off: the Add app dialog's flat solid surface.
 */
fun Modifier.shellPanel(
    hazeState: HazeState?,
    accent: Color,
    isDark: Boolean,
    shape: Shape
): Modifier = composed {
    if (LocalTransparencyEnabled.current && hazeState != null) {
        this
            .hazeMaterial(hazeState, windowsAcrylic(accent, isDark), shape)
            .background(if (isDark) ShellScrimDark else ShellScrimLight, shape)
            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f), shape)
    } else {
        this
            .clip(shape)
            .background(shellSolidBody(isDark))
            .border(1.dp, if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.06f), shape)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SIZE — Start and Search are compact by default (like Windows 11, they do not fill the screen);
// Settings → Personalization → "Larger Start and Search" restores the big layout.
// ─────────────────────────────────────────────────────────────────────────────

object ShellSizePrefs {
    private const val FILE = "shell_settings"
    private const val KEY_LARGE = "startSearchLarge"

    /** Bumps on every change so Start / Search resize immediately. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isLarge(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_LARGE, false)

    fun setLarge(ctx: Context, large: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_LARGE, large).apply()
        version++
    }
}

/**
 * Sizes a Start / Search panel from the real screen and the Larger-panels setting.
 * Short screens (landscape phones) always use nearly the full height so nothing gets squeezed.
 */
@Composable
fun Modifier.shellPanelSize(): Modifier {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    @Suppress("UNUSED_VARIABLE") val v = ShellSizePrefs.version
    val large = ShellSizePrefs.isLarge(ctx)
    val cfg = LocalConfiguration.current
    val short = cfg.screenHeightDp < 600
    val wide = cfg.screenWidthDp >= 900
    val maxW = if (large) (if (wide) 720 else 640) else (if (wide) 600 else 560)
    val heightFraction = when {
        short -> 0.94f
        large -> 0.82f
        else -> 0.70f
    }
    val maxH = if (large) 760 else 640
    return this
        .fillMaxWidth(0.94f)
        .fillMaxHeight(heightFraction)
        .widthIn(min = 300.dp, max = maxW.dp)
        .heightIn(min = 240.dp, max = maxH.dp)
}

/** Fill only (no scrim / edge): Haze Acrylic with blur on, the dialog's flat solid colour with it off. */
fun Modifier.shellPanelFill(
    hazeState: HazeState,
    accent: Color,
    isDark: Boolean,
    shape: Shape
): Modifier = composed {
    if (LocalTransparencyEnabled.current) {
        this.hazeMaterial(hazeState, windowsAcrylic(accent, isDark), shape)
    } else {
        this.clip(shape).background(shellSolidBody(isDark))
    }
}
