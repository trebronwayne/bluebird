# Third-party assets and credits

This page says where Bluebird's artwork, icons, wallpapers and fonts come from. Code is under the
Apache License 2.0 (see `LICENSE`). Fonts and libraries stay under their own licences.

Bluebird is not affiliated with, endorsed by or sponsored by Microsoft Corporation. Windows and related
names and logos are trademarks of Microsoft. Bluebird takes inspiration from the Windows 11 design.

## Original artwork made for Bluebird

These are original works. They are covered by the same licence as the rest of the project.

| Asset | Files |
|---|---|
| Wallpapers: Bluebird Bloom, Bloom Night, Ocean, Forest, Sunset, Violet | `app/src/main/res/drawable/desktop_wp_3.webp` to `desktop_wp_8.webp` |
| Start logo (the Bluebird bird) | `drawable-nodpi/ic_taskbar_start_logo.png` |
| App icons: Bluebird Store, Browser, Notebook | `drawable-nodpi/ic_app_bluebird_store.png`, `ic_app_browser.png`, `ic_app_word_impress.png` |
| App icons: File Explorer, Recycle Bin, Settings, Text Editor | `drawable-nodpi/ic_app_file_explorer.png`, `ic_app_recycle_bin_*.png`, `ic_app_settings.png`, `ic_app_text_editor.png` |
| Location icons: Desktop, Documents, Downloads, Home, Music, Videos, Storage | `drawable-nodpi/ic_explorer_desktop.png`, `ic_explorer_documents.png`, `ic_explorer_downloads.png`, `ic_explorer_home.png`, `ic_explorer_music.png`, `ic_explorer_videos.png`, `ic_explorer_storage.png` |
| File icons: APK, HTML, PDF | `drawable-nodpi/ic_file_apk.png`, `ic_file_html.png`, `ic_file_pdf.png` |
| App icons: Disclaimer (shield), Add apps wizard (wand) | `drawable/ic_app_disclaimer.xml`, `ic_app_wizard.xml` |

The `ic_app_word_impress.png` file name is kept for compatibility; the app is now called Notebook.

## Wallpapers

| Asset | File | Source |
|---|---|---|
| Red soil | `drawable/desktop_wp_1.webp` | Image created by the Bluebird team. |

### Wallpapers by other creators

Converted to WebP for Bluebird and used under the [Unsplash License](https://unsplash.com/license). Each
author is credited in the app too (the small picture button on a desktop with hidden icons).

| Wallpaper | Author | Source and licence | File |
|---|---|---|---|
| Midnight Bloom | Tiago Wolf | [Unsplash](https://unsplash.com/photos/a-computer-generated-image-of-a-blue-object-W4CTDtL2LQo), Unsplash License | `midnight_bloom.webp` |
| Vestrahorn Twilight | Luca Micheli | [Unsplash](https://unsplash.com/photos/vestrahorn-mountain-reflected-on-icelandic-beach-ruWkmt3nU58), [Unsplash License](https://unsplash.com/license) | `vestrahorn_twilight.webp` |

Midnight Bloom is the default wallpaper. The files are in `app/src/main/res/drawable-nodpi/`. Their
titles, authors and links are also listed in `ui/components/WallpaperCatalog.kt`.

## Icons from Icons8

All other PNG icons in `app/src/main/res/drawable/` and `drawable-nodpi/` (for example the folders, most
file-type icons, This PC, Photos, Media Player, Calculator and Calendar) are from
[Icons8](https://icons8.com). They are used under [Icons8's free licence](https://icons8.com/license), which
asks for a link (shown in the app in Settings → System → About) and covers PNG files up to 100×100 pixels,
so they are bundled no larger than that.

These icons are **not** original to Bluebird, are **not** covered by its Apache licence, and Icons8's
licence is not a free-software licence.

## Line icons

The line icons drawn in code come from the
[Fluent UI System Icons](https://github.com/microsoft/fluentui-system-icons) (MIT licence) through the
`compose-fluent-ui` library.

## Fonts

See [THIRD_PARTY_FONTS.md](THIRD_PARTY_FONTS.md). Selawik and the Noto fonts are under the SIL Open Font
License 1.1.

## Reporting a problem

If you believe an asset here is used without permission, please open an issue or email
trebronwayne@gmail.com, and it will be replaced or removed promptly.
