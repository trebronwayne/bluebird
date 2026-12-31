package io.github.norbertweb.bluebird

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import io.github.norbertweb.bluebird.edition.Edition
import android.util.DisplayMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import io.github.norbertweb.bluebird.ui.components.DesktopPreferences

/**
 * How large Bluebird draws everything. A phone is much narrower than the screen Windows 11 was designed
 * for, so Bluebird lays itself out as if the screen's SHORTER side were [targetDp] dp wide. A smaller
 * target packs more onto the screen and makes text and buttons physically smaller. A larger target is
 * easier to read and tap but fits less. Text and icons are always re-drawn at the final size, so none of
 * these options blur anything.
 *
 * COMPACT is the original behaviour and stays the default.
 */
enum class DisplaySize(val id: String, val label: String, val targetDp: Float) {
    COMPACT("compact", "Compact", 600f),
    COMFORTABLE("comfortable", "Comfortable", 500f),
    LARGE("large", "Large", 420f),
    /** Use the phone's own density: no scaling at all. */
    SYSTEM("system", "System size", 0f);

    companion object {
        fun byId(id: String?): DisplaySize = entries.firstOrNull { it.id == id } ?: COMPACT
        fun byLabel(label: String?): DisplaySize = entries.firstOrNull { it.label == label } ?: COMPACT
    }
}

/**
 * The chosen size as Compose state, so changing it in Settings re-lays out the whole app at once.
 * Saved in [DesktopPreferences.displaySize]. [load] runs before the first frame.
 */
object DisplaySettings {
    var size: DisplaySize by mutableStateOf(DisplaySize.COMPACT)
        private set

    fun load(context: Context) {
        size = DisplaySize.byId(DesktopPreferences(context).displaySize)
    }

    fun apply(context: Context, newSize: DisplaySize) {
        size = newSize
        DesktopPreferences(context).displaySize = newSize.id
        Edition.event("display_size_changed", "size" to newSize.id)
        Edition.property("display_size", newSize.id)
    }
}

object DesktopModeHelper {

    /**
     * Bluebird never draws smaller than this share of the phone's own density, however small the screen.
     * At 0.6 the default (Compact) is unchanged on ordinary phones, and only very small or low-resolution
     * screens (for example 480 x 854) are stopped from shrinking further. For larger controls, pick
     * Comfortable, Large or System size in Settings → Accessibility → Display size.
     */
    const val MIN_DENSITY_FRACTION = 0.6f

    /** The phone's real density. [Resources.getSystem] ignores the wrapped context, which is already scaled. */
    private fun nativeDensity(): Float = Resources.getSystem().displayMetrics.density

    /**
     * density = shorter side in pixels / target dp, but never denser than the phone's own density
     * (that would shrink the interface to be smaller than it needs to be) and never below
     * [MIN_DENSITY_FRACTION] of it.
     *
     * Example: a 1080 x 2400 phone at density 2.625 (411 dp wide):
     *   Compact     1080 / 600 = 1.80  (everything 31% smaller than the phone's own size)
     *   Comfortable 1080 / 500 = 2.16  (18% smaller)
     *   Large       1080 / 420 = 2.57  (2% smaller)
     *   System size 2.625              (no scaling)
     */
    fun densityFor(size: DisplaySize, smallestAxisPx: Float, nativeDensity: Float): Float {
        if (size.targetDp <= 0f) return nativeDensity
        return (smallestAxisPx / size.targetDp)
            .coerceAtMost(nativeDensity)
            .coerceAtLeast(nativeDensity * MIN_DENSITY_FRACTION)
    }

    fun computeTargetDensity(context: Context, size: DisplaySize): Float {
        val dm = context.resources.displayMetrics
        val smallestAxisPx = minOf(dm.widthPixels, dm.heightPixels).toFloat()
        return densityFor(size, smallestAxisPx, nativeDensity())
    }

    /** For code that runs before Compose (attachBaseContext): reads the saved choice directly. */
    fun computeTargetDensity(context: Context): Float =
        computeTargetDensity(context, DisplaySize.byId(DesktopPreferences(context).displaySize))

    /**
     * Wraps a Context with the chosen density baked into its Configuration.
     * Use in Application.attachBaseContext and Activity.attachBaseContext.
     * This affects Views, XML inflation, and dp→px conversions outside Compose. It is read when the
     * activity starts, so a few View-based screens pick up a new Display size on the next start.
     */
    fun buildDesktopContext(base: Context): Context {
        val native = nativeDensity()
        val targetDensity = computeTargetDensity(base)

        if (targetDensity >= native) return base // already as large as it can be

        val targetDpi = (targetDensity * DisplayMetrics.DENSITY_DEFAULT).toInt()
        // Override only the density. Copying the whole Configuration would also pin the system's
        // light/dark setting until the next start.
        val config = Configuration()
        config.fontScale = 0f // 0 = not overridden
        config.densityDpi = targetDpi
        return base.createConfigurationContext(config)
    }
}

/**
 * Wrap the entire app content in this. Compose reads density from LocalDensity, not from the
 * resources, so this is what actually changes how every dp, sp and icon is measured.
 */
@Composable
fun DesktopDensityOverride(context: Context, content: @Composable () -> Unit) {
    // Reading DisplaySettings.size here makes the whole tree re-measure when the user changes it.
    val targetDensity = DesktopModeHelper.computeTargetDensity(context, DisplaySettings.size)
    val fontScale = context.resources.configuration.fontScale

    CompositionLocalProvider(
        LocalDensity provides Density(
            density = targetDensity,
            fontScale = fontScale
        ),
        content = content
    )
}
