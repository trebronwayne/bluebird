# Third-party assets and credits

This page says where Bluebird's artwork, icons, wallpapers and fonts come from. Code is under the
Apache License 2.0 (see `LICENSE`). Fonts and libraries stay under their own licences.

Bluebird is not affiliated with, endorsed by or sponsored by Microsoft Corporation. Windows and related
names and logos are trademarks of Microsoft. They are used only to describe the design Bluebird takes
inspiration from, and Bluebird does not include Microsoft's icons, logos or wallpapers.

## Original artwork made for Bluebird

These are original works. They are covered by the same licence as the rest of the project.

| Asset | Files |
|---|---|
| Wallpapers: Bluebird Bloom, Bloom Night, Ocean, Forest, Sunset, Violet | `app/src/main/res/drawable/desktop_wp_3.webp` to `desktop_wp_8.webp` |
| App icons: Bluebird Store, Browser, Notebook | `app/src/main/res/drawable-nodpi/ic_app_bluebird_store.png`, `ic_app_browser.png`, `ic_app_word_impress.png` |
| Start logo | `app/src/main/res/drawable-nodpi/ic_taskbar_start_logo.png` |
| App icons: File Explorer, Recycle Bin, Settings, Text Editor, This PC, Calculator, Calendar, Image Viewer, Media Player | `drawable-nodpi/ic_app_file_explorer.png`, `ic_app_recycle_bin_*.png`, `ic_app_settings.png`, `ic_app_text_editor.png`, `ic_app_this_pc.png`, `ic_app_calculator.png`, `ic_app_calendar.png`, `ic_app_image_viewer.png`, `ic_app_media_player.png` |
| Folder and location icons | `drawable-nodpi/ic_folder*.png`, `ic_file_zip.png`, `ic_explorer_*.png` except `ic_explorer_sd_card.png` |
| File icon: PDF | `app/src/main/res/drawable-nodpi/ic_file_pdf.png` |
| App icons: Disclaimer (shield), Add apps wizard (wand) | `app/src/main/res/drawable/ic_app_disclaimer.xml`, `ic_app_wizard.xml` |

The `ic_app_word_impress.png` file name is kept for compatibility; the app is now called Notebook.

## Photographs

| Asset | File | Source and licence                                                                                                     |
|---|---|------------------------------------------------------------------------------------------------------------------------|
| Wallpaper, Milky Way over a river | `desktop_wp_2.webp` | Free stock photo from Pixabay, used under the [Pixabay Content Licence](https://pixabay.com/service/license-summary/). |
| Wallpaper, red soil | `desktop_wp_1.webp` | Image created by the bluebird team.                                                                                    |

### Wallpapers by other creators

Converted to WebP for Bluebird. The pictures are used under the licence of the site they came from, and
each author is credited in the app too (the small picture button on a desktop with hidden icons).

| Wallpaper | Author | Source and licence | File |
|---|---|---|---|
| Vestrahorn Twilight | Luca Micheli | [Unsplash](https://unsplash.com/photos/vestrahorn-mountain-reflected-on-icelandic-beach-ruWkmt3nU58), [Unsplash License](https://unsplash.com/license) | `vestrahorn_twilight.webp` |
| Boulder Lake | Valeriia Miller | [Pexels](https://www.pexels.com/photo/photo-of-boulders-on-lake-2527560/), [Pexels License](https://www.pexels.com/license/) | `boulder_lake.webp` |
| Ivory Ribs | gdtography (Amanda Ropiak) | [Pexels](https://www.pexels.com/photo/white-textile-911738/), Pexels License | `ivory_ribs.webp` |
| Crimson Ribbon | Steve A Johnson | [Pexels](https://www.pexels.com/photo/vibrant-abstract-3d-wave-in-purple-and-red-29612111/), Pexels License | `crimson_ribbon.webp` |
| Pastel Tides | Ace Visuals Co | [Pexels](https://www.pexels.com/photo/win-11-wallpaper-19931186/), Pexels License | `pastel_tides.webp` |
| Dusk Folds | Mahmoud Ramadan | [Pexels](https://www.pexels.com/photo/abstract-layered-waves-in-soft-colors-31622984/), Pexels License | `dusk_folds.webp` |
| Rose Folds | Mahmoud Ramadan | [Pexels profile](https://www.pexels.com/@mahmoudramadan/), Pexels License | `rose_folds.webp` |
| Jade Folds | Mahmoud Ramadan | [Pexels profile](https://www.pexels.com/@mahmoudramadan/), Pexels License | `jade_folds.webp` |
| Midnight Bloom | Tiago Wolf | [Unsplash](https://unsplash.com/photos/a-computer-generated-image-of-a-blue-object-W4CTDtL2LQo), Unsplash License | `midnight_bloom.webp` |

The files are in `app/src/main/res/drawable-nodpi/`. Their titles, authors and links are also listed in
`ui/components/WallpaperCatalog.kt`, which is what the app shows.

The line icons drawn in code come from the
[Fluent UI System Icons](https://github.com/microsoft/fluentui-system-icons) (MIT licence) through the
`compose-fluent-ui` library.

## Fonts

See [THIRD_PARTY_FONTS.md](THIRD_PARTY_FONTS.md). Selawik and the Noto fonts are under the SIL Open Font
License 1.1.

## Reporting a problem

If you believe an asset here is used without permission, please open an issue or email
trebronwayne@gmail.com, and it will be replaced or removed promptly.
