package io.github.norbertweb.bluebird.store

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.norbertweb.bluebird.ui.components.FluentIcon
import io.github.norbertweb.bluebird.ui.components.InstalledBpkApp

/** Windows 11 Microsoft Store look: Mica-like page, white cards, 8dp corners, accent-filled "Get". */
@Immutable
class StorePalette(val isDark: Boolean, val accent: Color) {
    val bg = if (isDark) Color(0xFF202020) else Color(0xFFF3F3F3)
    val nav = if (isDark) Color(0xFF1C1C1C) else Color(0xFFEBEBEB)
    val card = if (isDark) Color(0xFF2B2B2B) else Color.White
    val cardAlt = if (isDark) Color(0xFF333333) else Color(0xFFF5F5F5)
    val stroke = if (isDark) Color(0x1FFFFFFF) else Color(0x14000000)
    val text = if (isDark) Color.White else Color(0xFF1A1A1A)
    val text2 = if (isDark) Color(0xCCFFFFFF) else Color(0x99000000)
    val text3 = if (isDark) Color(0x80FFFFFF) else Color(0x73000000)
    val onAccent = if (accent.luminance() > 0.55f) Color.Black else Color.White
    val danger = if (isDark) Color(0xFFFF99A4) else Color(0xFFC42B1C)
    val ok = if (isDark) Color(0xFF6CCB5F) else Color(0xFF0F7B0F)
}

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
