package io.github.norbertweb.bluebird.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import io.github.norbertweb.bluebird.R
import kotlin.math.max

// ─────────────────────────────────────────────────────────────────────────────
// The built-in wallpapers: what each one is, who made it, and how it is fitted to the screen.
//
// The ORDER MATTERS. A saved wallpaper index and the theme presets (SettingsPages.kt) refer to a
// position in this list, so only ever append to it. DEFAULT_WALLPAPERS (DesktopWallpaperState.kt)
// is built from this list.
//
// Credits for every entry are repeated in THIRD_PARTY_ASSETS.md.
// ─────────────────────────────────────────────────────────────────────────────

/** How a picture is fitted to the desktop. */
enum class WallpaperFit {
    /** Fill the screen and cut off whatever overflows (the picture is never distorted). */
    CROP,

    /** Stretch to fill the screen, and turn the picture a quarter turn when that distorts it less. */
    SMART_STRETCH
}

enum class WallpaperTurn { NONE, CLOCKWISE, COUNTER_CLOCKWISE }

data class WallpaperInfo(
    val res: Int,
    val title: String,
    val author: String,
    val source: String,
    val licence: String,
    /** Page of the original picture (or of its author), if there is one. */
    val link: String? = null,
    val licenceUrl: String? = null,
    val about: String,
    /** Pixel size of the bundled file. Only its shape (width / height) is used, to decide how to fit it. */
    val widthPx: Int,
    val heightPx: Int,
    val fit: WallpaperFit = WallpaperFit.CROP,
    /** May the picture be turned a quarter turn? Scenery photographs never are. */
    val mayRotate: Boolean = false,
    /**
     * Which way to turn it when it has to be turned, if the default (landscape pictures counter-clockwise,
     * portrait pictures clockwise) is not the right one for this picture. The taskbar is always at the
     * bottom of the desktop, so pick the direction that leaves the picture resting on the taskbar side.
     */
    val preferredTurn: WallpaperTurn? = null
)

private const val BLUEBIRD = "Bluebird"
private const val ORIGINAL = "Original artwork"
private const val APACHE = "Apache License 2.0"
private const val UNSPLASH_LICENCE = "Unsplash License"
private const val UNSPLASH_URL = "https://unsplash.com/license"
private const val PEXELS_LICENCE = "Pexels License"
private const val PEXELS_URL = "https://www.pexels.com/license/"

val WALLPAPER_CATALOG: List<WallpaperInfo> = listOf(
    // 0
    WallpaperInfo(
        R.drawable.desktop_wp_2, "Milky Way over a river", "Pixabay contributor", "Pixabay",
        "Pixabay Content Licence", "https://pixabay.com", "https://pixabay.com/service/license-summary/",
        "A night-sky photograph of the Milky Way above a river.", 1920, 1345
    ),
    // 1
    WallpaperInfo(
        R.drawable.desktop_wp_1, "Red soil", "Bluebird developer", ORIGINAL,
        "Own work, shared with Bluebird", null, null,
        "A textured red-soil picture, made by the developer of Bluebird.", 908, 1614
    ),
    // 2 .. 7: drawn for Bluebird (square, centred artwork, so Crop looks right on any screen shape)
    WallpaperInfo(
        R.drawable.desktop_wp_3, "Bluebird Bloom", BLUEBIRD, ORIGINAL, APACHE, null, null,
        "Layered petals in bright blue, drawn for Bluebird. The Windows 11 (light) theme uses it.", 2800, 2800
    ),
    WallpaperInfo(
        R.drawable.desktop_wp_4, "Bluebird Bloom Night", BLUEBIRD, ORIGINAL, APACHE, null, null,
        "The same bloom in deep midnight blue. The Windows 11 (dark) theme uses it.", 2800, 2800
    ),
    WallpaperInfo(
        R.drawable.desktop_wp_5, "Ocean", BLUEBIRD, ORIGINAL, APACHE, null, null,
        "Petals in teal and sea green, drawn for Bluebird. The Ocean theme uses it.", 2800, 2800
    ),
    WallpaperInfo(
        R.drawable.desktop_wp_6, "Forest", BLUEBIRD, ORIGINAL, APACHE, null, null,
        "Petals in leaf green, drawn for Bluebird. The Forest theme uses it.", 2800, 2800
    ),
    WallpaperInfo(
        R.drawable.desktop_wp_7, "Sunset", BLUEBIRD, ORIGINAL, APACHE, null, null,
        "Petals in coral, orange and gold, drawn for Bluebird. The Sunset theme uses it.", 2800, 2800
    ),
    WallpaperInfo(
        R.drawable.desktop_wp_8, "Violet", BLUEBIRD, ORIGINAL, APACHE, null, null,
        "Petals in purple and lilac, drawn for Bluebird. The Violet theme uses it.", 2800, 2800
    ),

    // 8 .. 16: pictures by other creators. They are stretched to fill the screen (see wallpaperTurn).
    // The two scenery photographs are stretched but never turned.
    WallpaperInfo(
        R.drawable.vestrahorn_twilight, "Vestrahorn Twilight", "Luca Micheli", "Unsplash",
        UNSPLASH_LICENCE,
        "https://unsplash.com/photos/vestrahorn-mountain-reflected-on-icelandic-beach-ruWkmt3nU58",
        UNSPLASH_URL,
        "The Vestrahorn mountain reflected on a wet Icelandic beach at dusk.", 3840, 2560,
        WallpaperFit.SMART_STRETCH, mayRotate = false
    ),
    WallpaperInfo(
        R.drawable.boulder_lake, "Boulder Lake", "Valeriia Miller", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/photo/photo-of-boulders-on-lake-2527560/", PEXELS_URL,
        "Large boulders on the shore of a clear mountain lake.", 3840, 2880,
        WallpaperFit.SMART_STRETCH, mayRotate = false
    ),
    WallpaperInfo(
        R.drawable.ivory_ribs, "Ivory Ribs", "gdtography (Amanda Ropiak)", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/photo/white-textile-911738/", PEXELS_URL,
        "The curved white ribs of a modern building, photographed from inside.", 3840, 2563,
        WallpaperFit.SMART_STRETCH, mayRotate = true
    ),
    WallpaperInfo(
        R.drawable.crimson_ribbon, "Crimson Ribbon", "Steve A Johnson", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/photo/vibrant-abstract-3d-wave-in-purple-and-red-29612111/", PEXELS_URL,
        "A red and purple 3D ribbon floating on a lilac background.", 3840, 2160,
        WallpaperFit.SMART_STRETCH, mayRotate = true
    ),
    WallpaperInfo(
        R.drawable.pastel_tides, "Pastel Tides", "Ace Visuals Co", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/photo/win-11-wallpaper-19931186/", PEXELS_URL,
        "Soft layered waves in pink and blue on white.", 3840, 2160,
        WallpaperFit.SMART_STRETCH, mayRotate = true
    ),
    WallpaperInfo(
        R.drawable.dusk_folds, "Dusk Folds", "Mahmoud Ramadan", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/photo/abstract-layered-waves-in-soft-colors-31622984/", PEXELS_URL,
        "Layered paper-like folds in warm peach and dark plum.", 3840, 2160,
        WallpaperFit.SMART_STRETCH, mayRotate = true
    ),
    WallpaperInfo(
        R.drawable.rose_folds, "Rose Folds", "Mahmoud Ramadan", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/@mahmoudramadan/", PEXELS_URL,
        "Layered folds in rose and red.", 3840, 2160,
        WallpaperFit.SMART_STRETCH, mayRotate = true
    ),
    WallpaperInfo(
        R.drawable.jade_folds, "Jade Folds", "Mahmoud Ramadan", "Pexels", PEXELS_LICENCE,
        "https://www.pexels.com/@mahmoudramadan/", PEXELS_URL,
        "Layered folds in jade green.", 3840, 2160,
        WallpaperFit.SMART_STRETCH, mayRotate = true
    ),
    WallpaperInfo(
        R.drawable.midnight_bloom, "Midnight Bloom", "Tiago Wolf", "Unsplash", UNSPLASH_LICENCE,
        "https://unsplash.com/photos/a-computer-generated-image-of-a-blue-object-W4CTDtL2LQo",
        UNSPLASH_URL,
        "A blue 3D bloom of curled petals on deep navy.", 2160, 3840,
        // Turned clockwise, the bloom rises from the taskbar side of a landscape desktop. (Counter-
        // clockwise would hang it from the top edge.) The turn is made in the desktop's own frame, which
        // Android already re-rotates when the phone is turned either way, so it faces the taskbar in both.
        WallpaperFit.SMART_STRETCH, mayRotate = true, preferredTurn = WallpaperTurn.CLOCKWISE
    )
)

/** The catalogue entry for a saved wallpaper index (wraps around, like the rest of the wallpaper code). */
fun wallpaperInfo(index: Int): WallpaperInfo = WALLPAPER_CATALOG[index.mod(WALLPAPER_CATALOG.size)]

// ─────────────────────────────────────────────────────────────────────────────
// Smart stretch to fill
//
//  1. Stretch the picture to fill the desktop.
//  2. If stretching it upright distorts it by more than 1.5x, and turning it a quarter turn would
//     distort it less, turn it. Landscape pictures turn counter-clockwise, portrait ones clockwise.
//  3. Pictures that may not turn (the scenery photographs) are never turned.
//  4. The decision uses the desktop's current width and height, not the phone model, so it follows
//     the screen when the phone rotates or a window is resized.
// ─────────────────────────────────────────────────────────────────────────────

/** How many times the picture is stretched more in one direction than the other (always 1 or more). */
internal fun stretchDistortion(screenAspect: Float, imageAspect: Float): Float =
    max(screenAspect / imageAspect, imageAspect / screenAspect)

internal const val MAX_COMFORTABLE_DISTORTION = 1.5f

/** Pure function, so the rule is easy to read and to test. Aspects are width / height. */
fun wallpaperTurn(
    imageAspect: Float,
    screenAspect: Float,
    mayRotate: Boolean,
    preferred: WallpaperTurn? = null
): WallpaperTurn {
    if (!mayRotate || imageAspect <= 0f || screenAspect <= 0f) return WallpaperTurn.NONE
    val upright = stretchDistortion(screenAspect, imageAspect)
    val turned = stretchDistortion(screenAspect, 1f / imageAspect)
    if (upright <= MAX_COMFORTABLE_DISTORTION || turned >= upright) return WallpaperTurn.NONE
    return preferred ?: if (imageAspect >= 1f) WallpaperTurn.COUNTER_CLOCKWISE else WallpaperTurn.CLOCKWISE
}

/**
 * Draws one catalogue wallpaper so that it fills its box.
 *
 * AsyncImage (not painterResource) is used on purpose: it decodes the picture at the size it is drawn.
 * painterResource decoded a 3840x2400 wallpaper at full size, which Android 8.1 refuses to draw.
 */
@Composable
fun WallpaperImage(info: WallpaperInfo, modifier: Modifier = Modifier.fillMaxSize()) {
    if (info.fit == WallpaperFit.CROP) {
        AsyncImage(
            model = info.res, contentDescription = null,
            modifier = modifier, contentScale = ContentScale.Crop
        )
        return
    }
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        val w = maxWidth
        val h = maxHeight
        val screenAspect = if (h.value > 0f) w.value / h.value else 1f
        val imageAspect = info.widthPx.toFloat() / info.heightPx.toFloat()
        val turn = wallpaperTurn(imageAspect, screenAspect, info.mayRotate, info.preferredTurn)
        if (turn == WallpaperTurn.NONE) {
            AsyncImage(
                model = info.res, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds
            )
        } else {
            // Draw the picture into a box with the width and height swapped, then turn that box a
            // quarter turn about its centre. It then covers the desktop exactly.
            AsyncImage(
                model = info.res, contentDescription = null,
                modifier = Modifier
                    .requiredSize(width = h, height = w)
                    .graphicsLayer { rotationZ = if (turn == WallpaperTurn.CLOCKWISE) 90f else -90f },
                contentScale = ContentScale.FillBounds
            )
        }
    }
}
