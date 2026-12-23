package io.github.norbertweb.bluebird.ui.components

import io.github.norbertweb.bluebird.R

// ─────────────────────────────────────────────────────────────────
// Wallpaper mode
// APPARENT  – gradient colours (5 presets)
// DEFAULT   – bundled bitmap wallpaper(s) from res/drawable. One picture is used until the
//             user turns on the Slideshow in Settings, which rotates through the ticked ones.
// Slideshow (all modes) – on/off and interval are set in Settings → Personalization → Background;
//             see WallpaperSlideshow.kt and DesktopPreferences.wallpaperSlideshow.
// CUSTOM    – user-chosen image from gallery / file picker (URI stored in prefs)
// ─────────────────────────────────────────────────────────────────
enum class DesktopWallpaperMode { APPARENT, DEFAULT, CUSTOM }

// ─────────────────────────────────────────────────────────────────
// Default wallpaper drawable resource IDs, built from WALLPAPER_CATALOG (WallpaperCatalog.kt), which
// also holds each picture's title, author, source and licence and how it is fitted to the screen.
// The order matters: a saved index and the theme presets in SettingsPages.kt refer to positions
// in that list, so only ever append to it.
// ─────────────────────────────────────────────────────────────────
val DEFAULT_WALLPAPERS: List<Int> = WALLPAPER_CATALOG.map { it.res }

