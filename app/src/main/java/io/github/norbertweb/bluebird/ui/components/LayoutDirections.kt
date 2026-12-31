package io.github.norbertweb.bluebird.ui.components

import android.content.Context
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

// Right-to-left (Arabic, Urdu).
//
// In right-to-left layouts Compose mirrors Modifier.offset, but touch positions and drag distances are
// always physical. Anything placed from coordinates (windows, desktop icons, sliders) therefore moved
// the opposite way to the finger. The rule here:
//   * surfaces positioned by coordinates are wrapped in PhysicalCoordinates (always left-to-right);
//   * what is inside them (window content, title bars, menus, dialogs) is wrapped in ReadingDirection.
//
// The direction comes from Bluebird's own language setting, not Android's, so an Arabic phone with
// Bluebird in English stays left-to-right, and the reverse works too. It is provided once at the root,
// so the two can never mirror twice.

/** The direction of the language Bluebird is showing. */
object AppDirection {
    var isRtl = false
        private set

    /** Multiply a horizontal slide distance by this so panels come from the matching side. */
    val sign: Int get() = if (isRtl) -1 else 1

    fun of(context: Context): LayoutDirection {
        isRtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        return if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    }
}

private val LocalAppDirection = staticCompositionLocalOf { LayoutDirection.Ltr }

/** Wrap each Activity's whole content in this. */
@Composable
fun BluebirdDirection(content: @Composable () -> Unit) {
    val direction = AppDirection.of(LocalContext.current)
    CompositionLocalProvider(LocalAppDirection provides direction, LocalLayoutDirection provides direction, content = content)
}

@Composable
fun PhysicalCoordinates(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

@Composable
fun ReadingDirection(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LocalAppDirection.current, content = content)
}
