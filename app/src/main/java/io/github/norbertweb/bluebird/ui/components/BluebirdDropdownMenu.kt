package io.github.norbertweb.bluebird.ui.components

import androidx.compose.foundation.BorderStroke
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.norbertweb.bluebird.R
import androidx.compose.ui.res.stringResource
import io.github.norbertweb.bluebird.ui.theme.LocalIsDarkTheme
import io.github.norbertweb.bluebird.ui.theme.bluebirdColors
import kotlin.math.max

/**
 * Drop-in replacement for Material3 `DropdownMenu` with a Windows 11 acrylic look.
 *
 * Material's DropdownMenu paints an opaque container we cannot make translucent without a newer
 * Material3 API, so this builds the same thing on `Popup`: anchored to its parent like Material's,
 * flipped above the anchor / kept on-screen when there is no room, rounded 8 dp with a hairline
 * border, translucent over a real compositor blur ([PopupWindowBlur]). Same call shape:
 * `expanded`, `onDismissRequest`, optional `modifier` (applied to the inner Column, like Material).
 * Menu items are still the standard `DropdownMenuItem`s.
 */
@Composable
fun BluebirdDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    /**
     * true = always place the menu against the layout this menu is declared in (a button's own
     * bounds) and never at the last touch point. Use it for menus that belong to one control, such
     * as the power menu: it must open beside its button, not wherever a stale touch was recorded.
     */
    anchorToParent: Boolean = false,
    /** With [anchorToParent]: open above the anchor (falls back to below when there is no room). */
    preferAbove: Boolean = false,
    /** With [anchorToParent]: line the menu's right edge up with the anchor's right edge. */
    alignEnd: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return
    val density = LocalDensity.current
    val isDark = LocalIsDarkTheme.current
    // Strong surface: nearly solid fill, visible hairline, deep shadow (same family as the Add app dialog).
    val fill = menuSurfaceColor(isDark)
    // Where the touch that opened this menu was (null if nothing recent: then fall back to the
    // old "below the parent" placement). Captured once per opening.
    val touchPoint = remember(expanded, anchorToParent) { if (anchorToParent) null else MenuTouchTracker.recent() }
    val provider = remember(offset, density, touchPoint, preferAbove, alignEnd) {
        val margin = with(density) { 8.dp.roundToPx() }
        if (touchPoint != null) {
            ScreenPointMenuPosition(IntOffset(touchPoint.x.roundToInt(), touchPoint.y.roundToInt()), margin)
        } else {
            AnchoredMenuPositionProvider(
                offset = with(density) { IntOffset(offset.x.roundToPx(), offset.y.roundToPx()) },
                margin = margin,
                preferAbove = preferAbove,
                alignEnd = alignEnd
            )
        }
    }
    HostedPopup(
        popupPositionProvider = provider,
        onDismissRequest = onDismissRequest
    ) {
        Surface(
            modifier = Modifier.menuHaze(isDark, RoundedCornerShape(8.dp)),
            shape = RoundedCornerShape(8.dp),
            color = fill,
            border = BorderStroke(1.dp, menuEdge(isDark)),
            shadowElevation = menuElevation()
        ) {
            val itemTextColor = if (isDark) bluebirdColors.TextPrimary else bluebirdColors.TextPrimaryLight
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides itemTextColor
            ) {
                Column(
                    modifier = modifier
                        .width(IntrinsicSize.Max)
                        .widthIn(min = 168.dp, max = 300.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Where the user last touched, in SCREEN coordinates.
 *
 * Popups in this app are positioned in screen space (the desktop menus already do it this way, with
 * `trueScreenPosition`). The default "anchor under the parent layout" placement uses the parent's
 * bounds in WINDOW space, which on a tablet with a desktop-style window, or inside a panel that is
 * animating in, lands a long-pressed tile's menu hundreds of pixels away from the tile (it opened
 * near the Start panel's left edge instead of at the tile). Menus now open where the finger is,
 * exactly like the desktop icon menu, so they can never end up away from what was pressed.
 */
object MenuTouchTracker {
    @Volatile private var lastPos: Offset? = null
    @Volatile private var lastTimeMs = 0L

    fun record(screenPos: Offset) { lastPos = screenPos; lastTimeMs = System.currentTimeMillis() }

    /** The last touch if it is recent enough to be the one that opened the menu. */
    fun recent(maxAgeMs: Long = 15_000L): Offset? =
        lastPos?.takeIf { System.currentTimeMillis() - lastTimeMs <= maxAgeMs }
}

/**
 * Records every touch's screen position (without consuming it) for [MenuTouchTracker]. Put this on
 * the root container that every menu-opening surface lives inside.
 */
fun Modifier.trackMenuTouch(view: android.view.View): Modifier = pointerInput(view) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // WINDOW coordinates, not screen coordinates: a Popup is positioned relative to the window it
        // belongs to. On a phone the two are the same, but in a freeform / desktop-mode window, with
        // split screen or with a display cutout the window does not start at the screen's corner, and
        // screen coordinates put the menu far away from the finger.
        val origin = IntArray(2)
        view.getLocationInWindow(origin)
        MenuTouchTracker.record(Offset(origin[0] + down.position.x, origin[1] + down.position.y))
    }
}

/** Opens at a fixed point (the touch), nudged on-screen. Same placement the desktop menus use. */
private class ScreenPointMenuPosition(
    private val pointPx: IntOffset,
    private val margin: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        var x = if (layoutDirection == LayoutDirection.Rtl) pointPx.x - popupContentSize.width else pointPx.x
        var y = pointPx.y
        if (x + popupContentSize.width > windowSize.width - margin) x = windowSize.width - popupContentSize.width - margin
        if (y + popupContentSize.height > windowSize.height - margin) y = windowSize.height - popupContentSize.height - margin
        return IntOffset(x.coerceAtLeast(margin), y.coerceAtLeast(margin))
    }
}

/**
 * Below the anchor, flipped above if it would overflow; always clamped inside the window.
 * [preferAbove] tries above the anchor first (a button near the bottom of the screen, like the
 * power button in Start), [alignEnd] lines the menu's right edge up with the anchor's.
 */
private class AnchoredMenuPositionProvider(
    private val offset: IntOffset,
    private val margin: Int,
    private val preferAbove: Boolean = false,
    private val alignEnd: Boolean = false
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        var x = if (alignEnd != (layoutDirection == LayoutDirection.Rtl)) anchorBounds.right - popupContentSize.width + offset.x
                else anchorBounds.left + offset.x
        val below = anchorBounds.bottom + offset.y
        val above = anchorBounds.top - popupContentSize.height - offset.y
        var y: Int
        if (preferAbove) {
            y = when {
                above >= margin -> above
                below + popupContentSize.height <= windowSize.height - margin -> below
                else -> max(margin, windowSize.height - popupContentSize.height - margin)
            }
        } else {
            y = below
            if (y + popupContentSize.height > windowSize.height - margin) {
                y = if (above >= margin) above else max(margin, windowSize.height - popupContentSize.height - margin)
            }
        }
        x = x.coerceIn(margin, max(margin, windowSize.width - popupContentSize.width - margin))
        return IntOffset(x, y)
    }
}

/**
 * "App info" and "Uninstall" rows for a menu belonging to an INSTALLED Android app. Renders
 * nothing for built-in apps and BPK web apps; Uninstall is hidden where Android won't allow it
 * (system apps, Bluebird itself). Call inside any BluebirdDropdownMenu / DropdownMenu.
 */
@Composable
fun AppSystemMenuItems(
    packageName: String,
    onDismiss: () -> Unit,
    textColor: Color = Color.Unspecified,
    destructiveColor: Color = Color(0xFFE5484D)
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val isAndroidApp = remember(packageName) { io.github.norbertweb.bluebird.AppActions.isInstalledAndroidApp(ctx, packageName) }
    if (!isAndroidApp) return
    val canUninstall = remember(packageName) { io.github.norbertweb.bluebird.AppActions.canUninstall(ctx, packageName) }
    // Always makes a new shortcut, so the same app can be added to the desktop more than once.
    BluebirdMenuItem(
        text = { io.github.norbertweb.bluebird.i18n.Text(stringResource(R.string.add_to_desktop), color = textColor) },
        onClick = { onDismiss(); DesktopShortcuts.addApp(ctx, packageName) }
    )
    BluebirdMenuDivider()
    BluebirdMenuItem(
        text = { io.github.norbertweb.bluebird.i18n.Text(stringResource(R.string.app_info), color = textColor) },
        onClick = { onDismiss(); io.github.norbertweb.bluebird.AppActions.openAppInfo(ctx, packageName) }
    )
    if (canUninstall) {
        BluebirdMenuItem(
            text = { io.github.norbertweb.bluebird.i18n.Text(stringResource(R.string.program_uninstall), color = destructiveColor) },
            onClick = { onDismiss(); io.github.norbertweb.bluebird.AppActions.requestUninstall(ctx, packageName) }
        )
    }
}


/**
 * Windows 11 flyout menu item: 36 dp tall, 4 dp rounded highlight inset from the menu edge,
 * subtle hover / press fill, 13 sp label, optional leading icon. Drop-in for the Material3
 * `DropdownMenuItem` call shape (`text`, `onClick`, `leadingIcon`).
 */
@Composable
fun BluebirdMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true
) {
    val isDark = LocalIsDarkTheme.current
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    // Firm, clearly visible highlight (the old fills were ~10% and nearly invisible on a menu).
    val fill = when {
        !enabled -> Color.Transparent
        pressed  -> strongMenuPressed(isDark)
        hovered  -> strongMenuHover(isDark)
        else     -> Color.Transparent
    }
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(fill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
    ) {
        if (leadingIcon != null) {
            Box(Modifier.size(16.dp), contentAlignment = androidx.compose.ui.Alignment.Center) { leadingIcon() }
        }
        Box(Modifier.weight(1f)) {
            androidx.compose.material3.ProvideTextStyle(
                androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            ) { text() }
        }
    }
}

/** Thin Windows 11 menu separator with side margins. */
@Composable
fun BluebirdMenuDivider() {
    val isDark = LocalIsDarkTheme.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .height(1.dp)
            .background(strongMenuDivider(isDark))
    )
}
