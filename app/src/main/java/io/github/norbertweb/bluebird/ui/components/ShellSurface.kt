package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect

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
            // Windows 11 has no extra wash over its Acrylic; it would grey the colours out.
            .then(
                if (BlurPrefs.style == BlurStyle.WINDOWS11) Modifier
                else Modifier.background(if (isDark) ShellScrimDark else ShellScrimLight, shape)
            )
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
fun Modifier.shellPanelSize(
    /** The new Start layouts grow further on big screens (Windows 11's Start is 832 wide). */
    wide: Boolean = false
): Modifier {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ver = ShellSizePrefs.version
    // Cached: reading SharedPreferences on every recomposition (Start/Search recompose a lot while
    // they animate in) was slow, and a stale cached Configuration kept the OLD size until restart.
    val large = remember(ver) { ShellSizePrefs.isLarge(ctx) }
    // Live window size (updates the moment the window resizes / rotates), not Configuration.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val box = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val w = with(density) { box.width.toDp().value.toInt() }
    val h = with(density) { box.height.toDp().value.toInt() }
    val landscape = w > h
    // Sizes are worked out in dp from the REAL window, one continuous rule instead of device classes:
    //  • Width: 94% of the window on narrow screens, never wider than a comfortable Start width.
    //  • Height: as tall as the content wants (a fixed comfortable height), but on SHORT windows it
    //    takes nearly the whole height (minus the taskbar) so Pinned is never squeezed out. On a tall
    //    window it stops growing; it never stretches with the screen.
    //  • Very short landscape phones keep the slim tall column.
    val targetW: Float
    val targetH: Float
    // The default size is the former "large" size; turning on "Larger Start and Search" adds ~12%
    // on top of it, on every screen size.
    val boost = if (large) 1.12f else 1f
    if (landscape && h < 500) {
        targetW = if (wide) minOf(w * 0.75f * boost, 720f * boost, w * 0.96f)
                  else minOf(w * 0.62f * boost, 560f * boost, w * 0.96f)
        // a few dp of air above, so the panel's edge is visible
        targetH = minOf(h * 0.90f, 700f)
    } else {
        val capW = (if (wide) 832f else 720f) * boost
        val capH = 840f * boost
        // Width: ~100% of a narrow window easing down to about half of a wide one, then capped.
        val t = ((w - 450f) / 390f).coerceIn(0f, 1f)
        val frac = maxOf((0.94f - 0.44f * t) * 1.1f, if (wide) 0.65f else 0f) * boost
        targetW = minOf((w * frac).coerceAtLeast(minOf(512f * boost, w * 0.96f)), capW, w * 0.96f)
        // Height: comfortable fixed height; on a short window nearly all of it, but keep a gap on top.
        targetH = minOf(capH, maxOf(h - 84f, h * 0.86f))
    }
    val outW = targetW.coerceAtLeast(minOf(300f, w * 0.94f))
    val outH = targetH.coerceAtLeast(minOf(240f, h * 0.94f))
    return this.width(outW.dp).height(outH.dp)
}

/** Fill only (no scrim / edge): Haze Acrylic with blur on, the dialog's flat solid colour with it off. */
fun Modifier.shellPanelFill(
    hazeState: HazeState,
    accent: Color,
    isDark: Boolean,
    shape: Shape,
    solidBody: Color? = null
): Modifier = composed {
    if (LocalTransparencyEnabled.current) {
        this.hazeMaterial(hazeState, windowsAcrylic(accent, isDark), shape)
    } else {
        this.clip(shape).background(solidBody ?: shellSolidBody(isDark))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// MENU / CARD BLUR — popups are separate windows, but Haze 1.6 lets an effect in another window
// consume the SAME HazeState's sources (the wallpaper + icons registered by DesktopScreen). So menus
// get the same real Haze blur as the taskbar and flyouts instead of the compositor blur-behind flag,
// which many phones (e.g. TECNO/HiOS) disable and which left menus "just transparent".
// ─────────────────────────────────────────────────────────────────────────────

/** The desktop's HazeState, published by DesktopScreen so popups and cards can blur the wallpaper. */
object MenuHaze {
    var state by androidx.compose.runtime.mutableStateOf<HazeState?>(null)
}

/** True when menus/cards should draw a real Haze blur (Transparency on and a HazeState published). */
@Composable
fun menuBlurActive(): Boolean = LocalTransparencyEnabled.current && MenuHaze.state != null

/**
 * Fill to hand to a menu's Surface/background. Blur on → transparent (the Haze layer from
 * [menuHaze] does the fill); blur off → the Add app dialog's flat solid colour.
 */
@Composable
fun menuSurfaceColor(isDark: Boolean): Color = when {
    menuBlurActive() -> Color.Transparent
    LocalTransparencyEnabled.current -> if (isDark) Color(0xF01F1F1F) else Color(0xF0F8F8F8)
    else -> shellSolidBody(isDark)
}

/** Real, moderate Haze blur for a menu (16 dp radius, light dialog-coloured tint). */
@Composable
fun Modifier.menuHaze(isDark: Boolean, shape: Shape): Modifier =
    softHaze(isDark, shape, blur = 2.dp, tintAlpha = if (isDark) 0.90f else 0.92f, underlay = 0.78f)

/** Cards (Settings, Widgets): the same dialog colour with only a very small real blur behind it. */
@Composable
fun Modifier.cardHaze(isDark: Boolean, shape: Shape): Modifier =
    softHaze(isDark, shape, blur = 1.5.dp, tintAlpha = if (isDark) 0.93f else 0.94f, underlay = 0.80f)

/**
 * No-op when blur is off or no HazeState is published. A faint underlay keeps the surface readable
 * even if a device can't draw the effect.
 */
@Composable
private fun Modifier.softHaze(
    isDark: Boolean,
    shape: Shape,
    blur: androidx.compose.ui.unit.Dp,
    tintAlpha: Float,
    underlay: Float
): Modifier {
    val hz = MenuHaze.state
    if (!LocalTransparencyEnabled.current || hz == null) return this
    val base = shellSolidBody(isDark)
    val style = androidx.compose.runtime.remember(isDark, blur, tintAlpha) {
        dev.chrisbanes.haze.HazeStyle(
            blurRadius = blur,
            noiseFactor = 0.02f,
            backgroundColor = base,
            tints = listOf(dev.chrisbanes.haze.HazeTint(color = base.copy(alpha = tintAlpha))),
            fallbackTint = dev.chrisbanes.haze.HazeTint(base)
        )
    }
    return this
        .clip(shape)
        .background(base.copy(alpha = underlay))
        .hazeEffect(state = hz, style = style)
}

/** Menus drop their elevation shadow when blurred (a shadow under a see-through fill looks like a smudge). */
@Composable
fun menuElevation(): androidx.compose.ui.unit.Dp =
    if (menuBlurActive()) 0.dp else StrongMenuElevation

/** Faint edge for blurred menus; the usual dialog edge otherwise. */
@Composable
fun menuEdge(isDark: Boolean): Color =
    if (menuBlurActive()) { if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.09f) }
    else strongMenuBorder(isDark)
