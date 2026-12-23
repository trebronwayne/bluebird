package io.github.norbertweb.bluebird.ui.components

import io.github.norbertweb.bluebird.R

// ─────────────────────────────────────────────────────────────────
// Wallpaper mode
// APPARENT  – animated gradient colours (5 presets, cycles automatically)
// DEFAULT   – bundled bitmap wallpaper(s) from res/drawable. With a single
//             wallpaper selected it's static; if the user selects more than
//             one from Settings, they rotate automatically every hour (fixed
//             interval, not user-configurable — see WALLPAPER_CYCLE_MS in
//             Desktop.kt and DesktopPreferences.defaultWallpaperSelection).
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

