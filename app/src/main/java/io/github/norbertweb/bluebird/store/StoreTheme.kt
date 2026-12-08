package io.github.norbertweb.bluebird.store

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.norbertweb.bluebird.ui.components.cardHaze
import io.github.norbertweb.bluebird.ui.screens.SwColors
import io.github.norbertweb.bluebird.ui.screens.SwShapes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.InstalledBpkApp

/**
 * Store palette. Now a thin wrapper over the Settings design tokens ([SwColors]) so the Store, Settings and
 * the text editor always share the same surfaces, strokes, text ramp and accent colour.
 */
@Immutable
class StorePalette internal constructor(internal val w: SwColors, val scale: Float = 1f) {
    val isDark = w.dark
    val accent = w.accent
    val bg = w.base
    /** Navigation rail sits directly on the page, exactly like the Settings rail. */
    val nav = Color.Transparent
    val navSelected = w.navSelected
    val card = w.card
    val cardHover = w.cardHover
    val cardAlt = w.controlFill
    val stroke = w.cardStroke
    val text = w.text1
    val text2 = w.text2
    val text3 = w.text3
    val onAccent = w.onAccent
    val danger = w.critical
    val ok = w.success
    val flyout = w.flyout
    val flyoutStroke = w.flyoutStroke
    val scrim = w.scrim
    val cardShape = SwShapes.Card
    val controlShape = SwShapes.Control
    val flyoutShape = SwShapes.Flyout

    /** Scaled font size, honouring the user's text-size setting like Settings does. */
    fun sp(size: Float) = (size * scale).sp
}

/** Card surface identical to Settings' `swSurface`: clip, blur haze, fill, 1 dp stroke, 4 dp corners. */
@androidx.compose.runtime.Composable
fun Modifier.storeCard(p: StorePalette, fill: Color = p.card, shape: RoundedCornerShape = p.cardShape): Modifier =
    this.clip(shape).cardHaze(p.isDark, shape).background(fill).border(1.dp, p.stroke, shape)

/** Category icon names in categories.json map to icons already shipped in FluentIcon. */
fun storeIcon(name: String): ImageVector = when (name) {
    "Work" -> FluentIcon.Work
    "Build" -> FluentIcon.Build
    "SportsEsports" -> FluentIcon.SportsEsports
    "Brush" -> FluentIcon.Brush
    "Analytics" -> FluentIcon.Analytics
    "Science" -> FluentIcon.Science
    "Code" -> FluentIcon.Code
    else -> FluentIcon.Apps
}

/** What the button on an app shows. */
sealed interface Status {
    object Get : Status
    object Update : Status
    object Open : Status
    /** Downloaded + verified; the installer window is (or was) open. */
    object InstallReady : Status
    data class Downloading(val progress: Float) : Status
    object Verifying : Status
    data class Failed(val message: String) : Status
}

fun statusOf(app: StoreApp, installed: InstalledBpkApp?, op: StoreOp?): Status {
    val upToDate = installed != null && !StoreVersion.isNewer(app.version, installed.version)
    return when (op) {
        is StoreOp.Downloading -> Status.Downloading(op.progress)
        is StoreOp.Verifying -> Status.Verifying
        is StoreOp.Failed -> Status.Failed(op.message)
        is StoreOp.Launched -> if (upToDate) Status.Open else Status.InstallReady
        null -> when {
            installed == null -> Status.Get
            upToDate -> Status.Open
            else -> Status.Update
        }
    }
}

/** Everything a card or row needs, so composables take one parameter instead of seven. */
class StoreUi(
    val p: StorePalette,
    val catalog: StoreCatalog,
    val statusOf: (StoreApp) -> Status,
    val openDetail: (StoreApp) -> Unit,
    val get: (StoreApp) -> Unit,
    val launch: (StoreApp) -> Unit,
    val cancel: (StoreApp) -> Unit
)
