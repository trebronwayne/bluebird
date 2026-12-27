# Architecture

How Bluebird is put together: state management, data flow, tech stack, and where everything lives in the codebase.

---

## Overview

Bluebird uses a single-ViewModel, unidirectional data flow architecture. There's no navigation library and no Room database — the whole shell (Desktop, Taskbar, Start Menu, every overlay, every built-in app) reads from one `LauncherUiState`, and all persistence goes through `SharedPreferences`/`DataStore`.

```
+-----------------------------------------------------------------+
|                          MainActivity                             |
|  +----------------------+     +------------------------------+  |
|  |   SetupScreen        |     |        DesktopScreen          |  |
|  |   (OOBE Wizard)      |     |                                |  |
|  +----------------------+     |  +----------+   +-----------+  |  |
|                                |  | Desktop  |   |  Windows  |  |  |
|                                |  | (Icons,  |   |  Manager  |  |  |
|                                |  | Wallpaper|   |           |  |  |
|                                |  | Context  |   |  Floating |  |  |
|                                |  | Menu)    |   |  Windows  |  |  |
|                                |  +----------+   +-----------+  |  |
|                                |  +--------------------------+  |  |
|                                |  |         Taskbar           |  |  |
|                                |  |   Start | Apps | Tray     |  |  |
|                                |  +--------------------------+  |  |
|                                |  +--------------------------+  |  |
|                                |  |    Overlays (animated)     |  |  |
|                                |  |  Start Menu | Search       |  |  |
|                                |  |  Action Center | Power     |  |  |
|                                |  +--------------------------+  |  |
|                                +--------------------------------+  |
+-----------------------------------------------------------------+
                               |
                    +----------v-----------+
                    |   LauncherViewModel   |
                    |                       |
                    |   LauncherUiState     |
                    |   +-----------------+ |
                    |   | wallpaper       | |
                    |   | userProfile     | |
                    |   | installedApps   | |
                    |   | pinnedApps      | |
                    |   | openWindows     | |
                    |   | notifications   | |
                    |   | desktopShortcuts| |
                    |   | recycleBinItems | |
                    |   | webApps         | |
                    |   | overlayStates   | |
                    |   +-----------------+ |
                    +----------+------------+
                               |
               +---------------+---------------+
               |               |               |
     +---------v------+  +-----v------+  +----v--------+
     |  SharedPrefs   |  |  Android   |  |   System    |
     |  (persistence) |  |   APIs     |  |  Services   |
     |                |  |  File, SMS |  |  Wallpaper  |
     |  - wallpaper   |  |  Contacts  |  |  AudioMgr   |
     |  - username    |  |  CallLog   |  |  Notif.     |
     |  - pinned apps |  |  PackageMgr|  |  Listener   |
     |  - shortcuts   |  |  Media3    |  |  BatteryMgr |
     |  - recycle bin |  +------------+  +-------------+
     +----------------+
```

## Data Flow

```
User Gesture -> Composable -> ViewModel.action() -> UiState update -> Recompose
```

All state lives in a single `LauncherUiState` data class, collected as `StateFlow` by Compose. State mutations always go through `LauncherViewModel` — composables never mutate state directly. No Room database; all persistence is through `SharedPreferences` and `DataStore`, with Gson serialization for complex objects.

## Materials & Theming

Glass surfaces (Taskbar, Start Menu, Search, Action Center, Widgets, Power Menu) use real Windows 11 Mica/Acrylic via the [Haze](https://github.com/chrisbanes/haze) library's `FluentMaterials`, tinted by a muted color sampled from Bluebird's own active wallpaper (`WallpaperAccent.kt`) — not the Android system wallpaper, and not a manual opacity slider. The taskbar itself uses Mica (persistent shell chrome); everything that flies out over it uses Acrylic. Dark/light theme is always the dominant signal — the wallpaper only ever contributes a small tint on top, never enough to override it.

---

## Tech Stack

| Category | Technology | Version |
|----------|-----------|---------|
| **Language** | Kotlin | 2.0.0 |
| **UI Framework** | Jetpack Compose | BOM 2024.08.00 |
| **Architecture** | MVVM + StateFlow | — |
| **Build System** | Gradle (KTS) | 8.5.2 |
| **Navigation** | None (custom window manager) | — |
| **Media** | Media3 (ExoPlayer) | 1.4.1 |
| **Image Loading** | Coil | 2.7.0 |
| **Backdrop Blur** | Haze (Mica/Acrylic materials) | 1.6.10 |
| **JSON** | Gson | 2.11.0 |
| **Persistence** | SharedPreferences + DataStore | 1.1.1 |
| **Icons** | Fluent UI System Icons + Material Icons Extended | BOM |
| **Splash Screen** | AndroidX Core SplashScreen | 1.0.1 |
| **Min SDK** | Android 8.0 (Oreo) | API 26 |
| **Target SDK** | Android 15 | API 35 |
| **Compile SDK** | 36 | — |
| **Java Version** | 17 | — |
| **Telemetry** | foss edition: none. Uptodown edition: Firebase analytics, crash reports, update check and feedback, analytics, crash reports and update check on by default (see [EDITIONS.md](EDITIONS.md)) | — |

---

## Project Structure

```
Bluebird/
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   ├── proguard-full.pro                 # Uptodown edition only (keeps the feedback outbox readable under R8)
│   ├── src/foss/                         # foss edition: an Edition that does nothing, empty stand-in screens
│   ├── src/full/                         # Uptodown edition: Firebase Edition, BackgroundJobs (update check, feedback
│   │                                     #   delivery), Privacy / Update / Feedback pages, manifest with collection off
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/                              # Strings (26 languages), fonts, drawables, icons
│       └── java/io/github/norbertweb/bluebird/
│           ├── MainActivity.kt               # Entry point, OOBE routing, immersive mode
│           ├── LauncherViewModel.kt          # Core logic, LauncherUiState
│           ├── LauncherApplication.kt        # Installs the local crash handler
│           ├── AppActions.kt, AppLinks.kt, DesktopModeHelper.kt, PopupSchedule.kt
│           ├── FeedbackMailer.kt             # Feedback and crash reports: opens the user's email app
│           ├── edition/FeedbackDelivery.kt   # Result of sending feedback; the Edition object itself is per edition
│           │
│           ├── crash/
│           │   ├── CrashReporter.kt          # Saves a crash report on the device, never uploads it
│           │   └── CrashReportActivity.kt    # "Bluebird crashed" window with email / copy buttons
│           │
│           ├── browser/                      # WebView-based browser, PWA install, ad blocking
│           ├── data/NotificationListener.kt  # Inert service stub (media-session access for Now Playing)
│           ├── editor/                       # Text/code editor with syntax highlighting
│           ├── i18n/                         # UiText.kt, AppNames.kt, Plurals.kt, BluebirdLanguages.kt
│           ├── media/                        # MediaLibraryRepository.kt, PlaybackService.kt (Media3)
│           ├── notebook/                     # Notebook app (Nb*.kt)
│           ├── store/                        # Bluebird Store (BPK app catalog)
│           ├── webapps/                      # Web App Manager, WebAPK window and launcher
│           ├── wordprocessor/                # Word Impress: RichTextEngine, Pagination, PdfExport, Wdoc*
│           │
│           └── ui/
│               ├── components/
│               │   ├── ActionCenter.kt, CalendarFlyout.kt, StartMenu.kt, Taskbar.kt, PowerMenu.kt
│               │   ├── Desktop.kt, WindowManager.kt, WidgetsPanel.kt, SearchOverlay.kt
│               │   ├── Win11DesktopMenu.kt     # Windows 11 desktop menu rows, colours and icons
│               │   ├── NotificationCenter.kt   # In-app notifications, stored on the device only
│               │   ├── NotificationToast.kt    # Compact Windows 11 style toasts
│               │   ├── Bpk*.kt, ProgramManager.kt  # BPK package manager and runtime
│               │   ├── HazeBlurSetup.kt, WallpaperAccent.kt, FluentDesignSystem.kt, FluentIcon.kt
│               │   └── DesktopPreferences.kt, DesktopWallpaperState.kt, ...
│               ├── screens/
│               │   ├── DesktopScreen.kt, SetupScreen.kt (OOBE), FeedbackPrompt.kt
│               │   ├── SettingsScreen.kt, SettingsPages.kt, SettingsSystemPages.kt  # incl. Privacy, About and feedback, Themes
│               │   ├── FileExplorerScreen.kt, ImageViewerScreen.kt, MediaPlayerScreen.kt, RecycleBinScreen.kt
│               │   ├── DisclaimerScreen.kt          # First-run legal notice (fixed-size window)
│               │   ├── AddAppsWizardScreen.kt       # "Add apps to desktop" wizard (fixed-size window)
│               │   └── Win11*.kt, WinComponents.kt, WinTheme.kt   # Windows 11 style building blocks
│               └── theme/                    # Theme.kt (light/dark mode, Material3 schemes), ThemeStyles.kt (Bluebird, Windows 11, Ocean, ...)
│
├── fastlane/metadata/android/en-US/          # F-Droid / IzzyOnDroid store listing
├── fdroid/io.github.trebronwayne.bluebird.yml  # Draft fdroiddata recipe
├── gradle/libs.versions.toml, wrapper/
├── .github/                                  # workflows/ (release build), ISSUE_TEMPLATE/, PULL_REQUEST_TEMPLATE.md
├── build.gradle.kts, settings.gradle.kts, gradle.properties, version.properties
├── CHANGELOG.md, CONTRIBUTING.md, ARCHITECTURE.md, FEATURES.md, BUILDING.md, FDROID.md
├── PRIVACY_POLICY.md, TERMS_AND_CONDITIONS.md, SECURITY.md, CODE_OF_CONDUCT.md, ACCESSIBILITY.md, LICENSE, README.md
├── bpk_samples/                              # Example BPK apps
└── screenshots/, docs/
```

See [FEATURES.md](FEATURES.md) for the full feature list, [BUILDING.md](BUILDING.md) for build/run instructions and permissions, and [CHANGELOG.md](CHANGELOG.md) for release history.
