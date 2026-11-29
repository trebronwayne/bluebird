# Bundled fonts

Bluebird ships its UI fonts inside the app (`app/src/main/res/font/`) so text looks the same on every
device and works offline.

| Font | Used for | License |
|---|---|---|
| **Selawik** (Microsoft, Segoe UI-compatible) | Latin-script languages, plus Latin text inside Chinese, Japanese and Korean | SIL Open Font License 1.1 — https://github.com/microsoft/Selawik |
| **Noto Sans** | Cyrillic (Russian, Ukrainian), Greek, Vietnamese, Hausa and Acholi | SIL Open Font License 1.1 — https://github.com/notofonts |
| **Noto Sans Arabic** | Arabic, Urdu | SIL Open Font License 1.1 |
| **Noto Sans Devanagari** | Hindi | SIL Open Font License 1.1 |
| **Noto Sans Bengali** | Bengali | SIL Open Font License 1.1 |
| **Noto Sans Ethiopic** | Amharic | SIL Open Font License 1.1 |

The font for each language is chosen in `ui/theme/Theme.kt` (`fontFamilyForLanguage`). Chinese, Japanese and
Korean ideographs use the system CJK font, because bundling one would add tens of megabytes.
