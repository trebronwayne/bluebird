package io.github.norbertweb.bluebird.ui.components

// ─────────────────────────────────────────────────────────────────────────────
// Wallpaper slideshow
//
// The slideshow is driven by a saved timestamp, not by a timer that lives and dies with the screen.
// The old version waited one hour inside a coroutine that restarted every time the app was opened,
// so on a phone where the launcher is opened for a few minutes at a time it never got to fire.
//
// Desktop calls advanceWallpaperIfDue every few seconds while it is on screen, and once as soon as it
// starts, so a change that fell due while the app was closed happens immediately on the next open.
// ─────────────────────────────────────────────────────────────────────────────

/** The intervals offered in Settings, in minutes. */
val WALLPAPER_SLIDESHOW_MINUTES = listOf(1, 5, 15, 30, 60, 180, 360, 1440)

/** "1 minute", "30 minutes", "1 hour", "6 hours", "1 day". */
fun slideshowIntervalLabel(minutes: Int): String = when {
    minutes % 1440 == 0 -> if (minutes == 1440) "1 day" else "${minutes / 1440} days"
    minutes % 60 == 0 -> if (minutes == 60) "1 hour" else "${minutes / 60} hours"
    minutes == 1 -> "1 minute"
    else -> "$minutes minutes"
}

/** The inverse of [slideshowIntervalLabel] for the dropdown. Unknown text gives the 30 minute default. */
fun slideshowIntervalFromLabel(label: String): Int =
    WALLPAPER_SLIDESHOW_MINUTES.firstOrNull { slideshowIntervalLabel(it) == label } ?: 30

/** The item after [current] in [items], wrapping round. An unknown [current] gives the first item. */
internal fun <T> nextInRotation(items: List<T>, current: T): T? {
    if (items.isEmpty()) return null
    val pos = items.indexOf(current)
    return items[if (pos == -1) 0 else (pos + 1) % items.size]
}

/**
 * Moves to the next wallpaper if the chosen time has passed since the last change.
 * Changes are written to [DesktopPreferences]; Desktop and Settings both listen for them.
 *
 * [mode] is passed in because Desktop may have remapped the stored mode on a fresh install.
 * Returns true when the wallpaper changed.
 */
fun advanceWallpaperIfDue(
    prefs: DesktopPreferences,
    mode: DesktopWallpaperMode,
    nowMs: Long = System.currentTimeMillis(),
    /** "Next desktop background": change now, without waiting for the interval. */
    force: Boolean = false
): Boolean {
    if (!prefs.wallpaperSlideshow) return false

    val last = prefs.wallpaperLastChangeMs
    // Clock not started yet, or the phone's clock was set back: start counting from now.
    if (!force && (last <= 0L || nowMs < last)) {
        prefs.wallpaperLastChangeMs = nowMs
        return false
    }
    if (!force && nowMs - last < prefs.wallpaperSlideshowMinutes * 60_000L) return false

    val moved = when (mode) {
        DesktopWallpaperMode.APPARENT -> {
            val next = nextInRotation((0 until wallpaperGradients.size).toList(), prefs.wallpaperGradientIndex)
            if (next != null) { prefs.wallpaperGradientIndex = next; true } else false
        }
        DesktopWallpaperMode.DEFAULT -> {
            val picks = prefs.defaultWallpaperSelection.filter { it in DEFAULT_WALLPAPERS.indices }.sorted()
            if (picks.size < 2) false
            else nextInRotation(picks, prefs.wallpaperImageIndex)?.let { prefs.wallpaperImageIndex = it; true } ?: false
        }
        DesktopWallpaperMode.CUSTOM -> {
            val pics = prefs.customWallpaperHistory
            if (pics.size < 2) false
            else nextInRotation(pics, prefs.customWallpaperUri)?.let { prefs.customWallpaperUri = it; true } ?: false
        }
    }
    // Restart the count even when there was nothing to change to, so it does not re-check every tick.
    prefs.wallpaperLastChangeMs = nowMs
    return moved
}
