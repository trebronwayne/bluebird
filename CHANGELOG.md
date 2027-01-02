# Changelog

All notable changes to **Bluebird** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

### Security
- Hardened how `.bpk` apps are installed, opened and run.

### Added
- Settings → Personalization → Taskbar → Start and search icons: Bluebird or Fluent color.

### Changed
- A larger Start bird and a new search magnifier.
- A package's own installer page now needs your answer in Bluebird's "Install?" dialog.
- `.bpk` apps can no longer show remote pages in frames or send forms to web addresses.
- Uninstalling a `.bpk` app also removes its permissions, saved data and log.
- Only the launcher file Bluebird created for an installed app can open it; copies of `.exe` files no longer run.

## [2.5.1] - 2026-12-31

### Arabic, right-to-left and browser
- Bengali is complete, and more Spanish and French text is translated
- Arabic is complete, and follows Bluebird's language setting rather than Android's
- Right-to-left: dragging windows and icons, sliders, swipes and menus now follow the finger
- Web pages show a clean loading state instead of darkening the browser, and a Bluebird error page replaces Android's

### Fixed
- Restoring from the Recycle Bin no longer overwrites a newer file with the same name.
- Deleting a folder permanently, or emptying the Recycle Bin, now removes the folder's contents.
- Downloads finish correctly, and reopening the browser no longer downloads a file again.
- The text editor keeps a file's encoding instead of replacing accented letters.
- The Home button closes the Start menu and other flyouts.
- Switching the system between light and dark applies without a restart.
- Setup asks for a permission only after you tap Allow.
- Tighter checks on .bpk packages and their installers.

### Added
- Spanish, French, Hindi, Portuguese and Simplified Chinese translations.
- A credit link to Icons8 in Settings → System → About.
- Text that was written directly in the code is now translatable, including screens, menus, pop-up messages, the Store and the BPK installer
- Calendar day letters follow the chosen language

### Changed
- New Start logo: the Bluebird bird.
- New original icons for File Explorer, Recycle Bin, Settings, Text Editor, several locations, and APK and HTML files.
- Icons from Icons8 are bundled at up to 100×100 pixels.
- Midnight Bloom is now the default wallpaper.
- The browser's built-in quick links show a letter instead of loading each site's icon.
- The store text and documents no longer list a terminal or PDF export.

### Removed
- Several stock photo wallpapers.

### Start, taskbar and menu fixes
- Fixed the app grid in the new Start layouts showing one app per row, and the clipped time in Recommended
- New layouts use more width on big screens; Floating cards no longer leaves empty space under the cards
- Removed the Category view
- Taskbar alignment follows rotation, and can apply to portrait phones too (new switch, on by default)
- New Start search icon; a slightly smaller, fully solid desktop context menu
- Windows 11 blur style no longer makes menus and cards see-through

---

## [2.5.0] - 2026-12-27

### Apps, files and media
- Apps from work and clone profiles are listed and can be opened and pinned
- File Explorer shows SD cards and USB drives that Android makes available
- **Mouse pointer** for touch screens (Settings → Bluetooth & devices), off by default
- Bluebird no longer lists itself among apps, and the app list loads faster
- Media player: icons for missing thumbnails, search across every view, natural A–Z and album track order
- Uptodown edition: **What's new** under Bluebird Update, and a data notice during setup
- The disclaimer no longer opens on first launch

### Web page flicker
- Fixed the screen flickering after a website or BPK app opened. Web pages are no longer drawn into the blur behind the taskbar and flyouts

### Start layouts, recent apps and blur
- Two new Start layouts (Settings → Personalization → Start): **All in one** and **Floating cards**, with Grid, Category and List views for All apps. Classic stays the default
- **Recent apps on the taskbar** (off by default), showing 2 to 6
- **Blur style** (Settings → Personalization → Colors): the current Bluebird blur, or a Windows 11 Acrylic recipe

### Fixes
- Fixed a build error in Action Center, and the music card now follows playback as described below
- Fixed a crash on Android 11 and older when the Widgets panel showed a widget from another app
- Turned off R8 optimisation to stop a taskbar `VerifyError` crash in release builds
- Uptodown edition: usage statistics stay off on phones without the Google Services Framework, which crashed there

### Windows 11 desktop menu, taskbar settings and flyouts
- **Desktop menu redesigned** to match Windows 11: new sizes, spacing, colours and icons for light and dark mode, flyout submenus, shortcut hints and a text-only **Show more options** menu. The icon menu uses the same style
- **Next desktop background** is in the desktop menu while the wallpaper slideshow is on (and no live wallpaper is active)
- **Undo Delete** (Ctrl+Z) restores what was last deleted from the desktop icon menu. **Ctrl+Shift+2 / 3 / 4** change the icon size
- **Paste** appears in the desktop menu only when there is something to paste
- **Sort by** also works with Auto arrange off: the icons are lined up once in the chosen order
- **Taskbar settings reorganised** under Settings → Personalization → Taskbar into Taskbar items, System tray icons and Taskbar behaviors
- **Search on the taskbar** can be hidden, an icon, an icon and label, or the search box (the default)
- **Show or hide** Widgets, the Show desktop icons button, Wi-Fi, volume, battery, and the clock and date
- **Left alignment** (landscape and large screens): Widgets becomes a weather button beside the system tray and its panel opens from the right. The Widgets link in Action Center is gone. Portrait phones keep the compact layout
- **Notifications card** is hidden each time the calendar opens; the bell button shows it
- **Music card** appears in Action Center only while something is playing, or when the ♪ button is tapped
- The "Notifications card" and "Music card" switches were removed from the flyouts' appearance panel

### Two editions: foss and Uptodown
- **One codebase, two Gradle flavors.** `foss` (F-Droid, IzzyOnDroid, GitHub) has no Firebase at all. `full` (Uptodown) adds Firebase Analytics, Crashlytics, Remote Config and Firestore. Shared code never mentions Firebase: it calls a small `Edition` object, which does nothing in `foss`. See [EDITIONS.md](EDITIONS.md)
- **Defaults.** In the Uptodown edition usage statistics, crash reports and the daily update check are **on by default**, each with its own switch in Settings → Privacy & security. The choices prompt is no longer shown, and the disclaimer window no longer opens on first launch (it stays under Settings → About and feedback). Turning usage statistics off deletes the data Firebase kept on the device. Advertising ids and ad personalisation are disabled
- **Update prompt.** When a newer version is found, the Uptodown edition shows it with **Download** and **Remind me later** (quiet for a day, notification included)
- **Back in the Uptodown edition:** the update check (a Check for updates button in Settings → Feedback & updates → Bluebird Update, plus an optional daily check and reminder), in-app feedback delivered to the developer with a queue for when you are offline, and the feedback popup sending the same way
- **Usage events:** `app_open`, `setup_completed`, `window_open` (built-in app name only), `display_size_changed`, `theme_changed`, `wallpaper_slideshow` and `feedback_submitted`
- **F-Droid:** the recipe builds `foss` only, deletes `app/src/full` and strips the lines tagged `FULL-FLAVOR-ONLY`
- **Release workflow** builds both editions and attaches `Bluebird-X.Y.Z-foss.apk` and `Bluebird-X.Y.Z-uptodown.apk` to the GitHub release. Add the secret `GOOGLE_SERVICES_JSON_BASE64` to build the Uptodown edition
- The privacy policy has a new section 3.7 for the Uptodown edition

### Wallpaper picker and slideshow fixes
- **Tapping a wallpaper now uses it.** Before, every tap ticked another picture, so choosing one wallpaper was awkward. With the slideshow off, tapping a picture selects just that one
- **Slideshow is a separate switch** under Settings → Personalization → Background, with a **Change picture every** choice (1 minute, 5, 15, 30 minutes, 1, 3, 6 hours or 1 day). With it on, default wallpapers show tick marks and at least two must stay ticked. It also works for your own pictures and for the colour presets
- **The slideshow now actually changes the wallpaper.** The old one waited a fixed hour inside a timer that restarted every time the desktop was opened, so on a phone used in short bursts it never fired. The last change time is now saved and checked every 15 seconds and when the desktop starts, so it survives the app being closed or the phone restarting. Choosing a wallpaper yourself restarts the countdown
- **Changing Display size refreshes the wallpaper straight away**, without restarting the app
- **Applying a theme turns the slideshow off**, because a theme brings its own wallpaper
- Switching to **Custom** now shows your newest picture instead of an empty background

### Disclaimer, themes and community files
- **First-run disclaimer window.** On first launch Bluebird opens a fixed-size "Disclaimer" window with its own shield icon on the taskbar. It says Bluebird is not affiliated with, endorsed by or sponsored by Microsoft, that Windows and related names are Microsoft trademarks used only to describe the design inspiration, that Bluebird is an Android launcher and not Windows, that file operations act on real files, that it collects no data, and that it comes with no warranty (Apache-2.0). It cannot be resized, maximised or snapped. It shows once, and you can open it again from Settings → About and feedback → Legal disclaimer
- **The file-transfer (copy, move, delete) window is always light**, like the Windows copy dialog, in dark mode and in every theme
- **Light / dark mode is now a real setting.** Settings → Personalization → Colors → *Choose your mode* offers System (the default), Light and Dark, and the whole launcher follows it. Before, Bluebird only followed the device
- **Theme styles.** Settings → Personalization → Themes adds **Windows 11 (light)** and **Windows 11 (dark)**, which use the Windows 11 surface and accent values, plus Bluebird's own **Ocean, Forest, Sunset and Violet** styles. The Ocean, Forest, Sunset and Violet styles keep your current light or dark mode. The style is saved and applies at once. Each style comes with its own original wallpaper (see below)
- **Add apps to desktop wizard.** A new fixed-size window with its own wand icon. Page 1 explains what it does and the two other ways to add apps: from the desktop (press and hold, New, Add installed app shortcut) and from Start (All apps, press and hold an app, Add to desktop). Page 2 lets you search and tick Bluebird's own apps and installed apps. Page 3 reports how many shortcuts were made, or how to allow file access. It uses the same shortcut files as "Add to desktop", so adding an app that is already on the desktop makes another shortcut, like Windows 11. It opens once after the first-run disclaimer, from the desktop menu (New, Add apps wizard) and from Start (All apps, Add Apps Wizard)
- **Display size setting.** Settings → Accessibility → *Display size* lets you choose how large Bluebird draws everything: Compact (the default, unchanged), Comfortable, Large, or System size (the phone's own size, no scaling). It applies immediately. Bluebird also never draws smaller than 60% of the phone's own size, which only affects very small or low-resolution screens
- **GitHub community standards.** Added `CODE_OF_CONDUCT.md` (Contributor Covenant 2.1), `ACCESSIBILITY.md`, issue forms for bugs, feature requests and accessibility barriers, a pull request template, and a rewritten `SECURITY.md` (the old one still described SMS, contacts and camera permissions that Bluebird no longer has)

### Original artwork, Notebook and a new disclaimer
- **New original wallpapers.** The blue ribbon wallpaper (`desktop_wp_3`), which looked too much like a Windows 11 wallpaper, is replaced by **Bluebird Bloom**, and five more are added: **Bloom Night, Ocean, Forest, Sunset and Violet** (`desktop_wp_4` to `desktop_wp_8`). All six are square, centred artwork, so the picture stays well composed when it is cropped for a portrait phone, a landscape tablet or a desktop display. Windows 11 (light) uses Bloom, Windows 11 (dark) uses Bloom Night, and Ocean, Forest, Sunset and Violet each use their own. Each is about 90 to 125 KB
- **New original icons** for Bluebird Store (a bluebird on a shopping bag), Browser (a globe), Notebook (a ring-bound notebook) and PDF files. They replace icons that looked too much like the Microsoft Store, Microsoft Edge, Microsoft Word and Adobe Acrobat icons. The Store icon is also much lighter, 60 KB instead of 228 KB
- **Wallpapers from other creators**: Vestrahorn Twilight and Midnight Bloom, credited to their authors in `THIRD_PARTY_ASSETS.md` and in the app
- **Smart stretch to fill.** These are stretched to fill the whole desktop. When stretching a picture upright would distort it by more than 1.5 times, and turning it a quarter turn would distort it less, Bluebird turns it (landscape pictures counter-clockwise, portrait pictures clockwise). Scenery photographs are never turned. The decision uses the desktop's current width and height, so it follows the screen when the phone is turned. Midnight Bloom turns clockwise, so it rests on the taskbar side on a landscape desktop. The other wallpapers are still cropped
- **About this wallpaper.** While the desktop icons are hidden, a small picture button appears in the top-right corner. It fades out after 5 seconds without a touch on the desktop and comes back with the next touch. Tapping it opens a card with the picture's title, author, source and licence, and links to the original and to the licence
- **Display size is now part of setup**, as the second page, straight after Language. The choice applies at once, so the page itself grows or shrinks, and it says the size can be changed later in Settings → Accessibility → Display size. Setup now has 8 pages
- **Word Impress is now called Notebook** in Start, the desktop, the taskbar, search and the add-apps picker. Shortcuts already on the desktop under the old name keep working and show the new name
- **The disclaimer window is redesigned**: a header with Bluebird wallpaper art, a highlighted "Not affiliated with Microsoft" card, and one card per point with its own icon. The "Third-party material" paragraph now describes the assets accurately. The window is still fixed in size
- **`THIRD_PARTY_ASSETS.md`** lists where the icons, wallpapers and fonts come from

### Privacy, F-Droid and IzzyOnDroid
- Bluebird now has **no tracking of any kind**: Firebase Analytics, Crashlytics, Firestore, Remote Config and the Google services plugin are gone, and so is the JitPack dependency. The app needs no secret `google-services.json` and no keystore to build from source, which is what F-Droid and IzzyOnDroid need
- **If Bluebird crashes**, the next start opens a Windows 11 style "Bluebird crashed" window. It shows what happened and lets you email the report to the developer (trebronwayne@gmail.com) or copy it. Nothing is sent automatically, and the report is stored only on your device. You can open the last report again in Settings → Privacy & security
- Settings → Privacy & security no longer has a usage-diagnostics switch (there is nothing to switch off); it says plainly that no data is collected
- **Feedback** (Settings → About and feedback → Send feedback, and the rating pop-up) now opens a draft in your email app instead of uploading it. The "Want a reply?" step is gone, because replies come to your own address
- **Bluebird has no update checker.** The old Firebase Remote Config check is gone and nothing replaces it. The update step in the setup wizard is removed, and Settings → Bluebird Update is now **About and feedback** (version and send feedback). Update through F-Droid, IzzyOnDroid or the GitHub releases page
- The Action Center no longer has any server-fed notifications (the old Firestore feed). Bluebird's own notifications (calendar reminders and so on) stay on the device, and anything older builds copied from the server is removed once on first start
- Removed the unused weather, finance (Stooq) and news (BBC) widget code and the OpenWeatherMap API key that was still in the source. Bluebird has no location permission and makes no network request on its own
- **Notification pop-ups are off by default.** Turn them on in Settings → System → Notifications. While they are off, tips and battery alerts are not shown
- Settings search no longer loses the search box and keyboard when you type on a phone. The box stays at the top, and the drawer no longer hides the results
- Docs updated: ARCHITECTURE, BUILDING (permissions now match the manifest), FEATURES, README, privacy policy and terms; added FDROID.md
- **Notification toasts** now follow the Windows 11 notification layout and are smaller: 280 dp wide instead of 340 dp, with a small app header, a bold title, a short body and a compact action button, and no countdown bar
- **Aubree is removed completely**, including the welcome pop-up, the "Welcome back" card and the mascot on toasts and empty screens (empty screens now use plain text or a simple icon)
- Release builds are unsigned when no keystore is available, and the Google dependency-metadata block is left out of the APK
- Privacy policy rewritten to match

### Fixes and changes
- Media player: every list is now newest first (by when the file was last modified). Music shows mp3 files only; other audio types (voice notes, recordings, wav, m4a, ogg and so on) are on the new Others tab. Playlists, the queue and Recent keep their own order
- Notification toasts now follow the light theme (they used a dark-only flag that ignored the system theme)
- The greeting on the clock widget is bigger and bolder, with a blue-to-violet gradient that reads well in light and dark
- Support: a Ko-fi card (a sentence with the link, and a button) at the top of Settings → About → Support Bluebird
- Notification sound: toasts play a short sound (res/raw/notification_sound.ogg). On by default; turn it off in Settings → System → Notifications. It stays silent when the phone is on silent or vibrate
- Translations for the new text in the same 18 languages as before
- Tips: tapping "Show a tip" repeatedly no longer leaves tips stuck replaying. The toast list is capped at what the screen can show, and a repeated message replaces itself
- Widgets panel now closes when you open Start, Search, Action Center, Calendar or Power, and each of those closes the widgets panel
- "Share Bluebird" now shares the Uptodown page, and a new tip asks for a rating on Uptodown
- The clock widget greets you by time of day (Night owl, Late night, Good evening and many more)
- Settings → System → "Keep Bluebird running" opens Android's battery optimization list, so you can pick Bluebird and choose "Don't optimize"; Bluebird also lets go of cached icons when Android is short on memory, so it is less likely to be stopped
- Translations for the greetings, the review tip and the keep-running setting in Arabic, Bengali, Chinese (Simplified), Dutch, French, German, Hindi, Italian, Japanese, Korean, Polish, Portuguese, Russian, Spanish, Swahili, Turkish, Ukrainian and Urdu. Amharic, Hausa, Kinyarwanda, Somali, Luganda and Acholi show English for these until someone translates them
- Release workflow: you can type a version (for example 2.4.1) instead of choosing patch, minor or major. The build number is a plain counter that goes up by 1 on every release, continuing from the last published build (15, so the next is 16)

### Added
- Windows 11 search field shared by Start and Search, with a distinct header band and boundary
- Start "Recommended" now shows real recently opened apps (installed, built-in and BPK) with times
- Settings > BPK apps rebuilt: one-tap "Copy AI prompt", idea box, collapsible documentation, readable in blur mode
- Periodic BPK reminders (toggle in Settings > BPK apps); tapping one opens the BPK page
- Release workflow: choose patch / minor / major to tag, bump version, build, sign and publish automatically

### Media player
- Player can collapse into a full-width bottom dock (live video preview, transport, seek line, volume); tap it to expand
- Always-visible "Recent" strip above the library, and a home screen with recent items when nothing is playing
- Tracks and playlists are rounded cards; the library becomes a multi-column card grid when the player is collapsed
- Smaller Windows 11 style controls: 40dp accent play button, slim seek bar with time labels, compact volume

- Media player: tap "Films & TV" at the top of the library to hide/show the player (animated, with a state chip)
- Media player: smooth spring press feedback, animated active-card colour blend, saturated per-track art gradients
- Media player: short-screen (landscape phone) layout: slimmer chrome, smaller cards, Recent scrolls with the list, side-by-side art/title

### Changed
- Settings and File Explorer side panels now collapse after 1 minute, or on double-tap of empty space
- Settings cards no longer draw shadows or icon tiles that showed through blur
- Version now lives in `version.properties`

### Planned
- Resizable floating windows with drag handles
- Remote Schools learning app (Uganda curriculum P1–S6)
- Taskbar auto-hide mode
- Multiple virtual desktops

---

## [1.6.0] - 2026-05-28

### Added
- Official Bluebird Software Team notification system
- New media player features and expanded functionality
- Improved start menu capabilities and interactions
- Text scaling system for better accessibility

### Changed
- Removed taskbar peek strips
- Redesigned parts of the start menu with improved layouts and visuals
- Polished action center interface for cleaner appearance

### Fixed
- Start menu duplicate entries and bugs
- Multiple media player playback issues
- Improved reliability of desktop interactions
- Resolved minor UI inconsistencies
- Setup screen now properly saves before closing

### Improved
- Action bar design for more professional appearance
- Overall interface consistency and polish
- Media player stability and responsiveness
- App responsiveness and multitasking behavior
- Setup screen to meet App Store requirements

---

## [1.5.0] - 2026-05-27

### Added
- Advanced window management system with smoother interactions
- Snap layout picker (Windows 11–style)
- Scrollable desktop when the screen becomes full

### Changed
- Replaced macOS-style traffic light window controls with a more native experience
- Modernized overall desktop interaction and appearance
- Default wallpaper mode now automatically appears on first app launch

### Fixed
- Desktop mode handling for large numbers of desktop items

### Improved
- More stable desktop environment
- Smoother multitasking and dragging behavior
- Improved first-launch appearance
- Window responsiveness and layout handling under heavy usage

---

## [1.4.0] - 2026-05-26

### Fixed
- App update system HTTPS 404 errors
- Invisible desktop "dead zones" where icons could not be dragged
- Icon movement limitations across certain screen areas
- Icon overlapping when adding many icons to the desktop
- Corrected desktop pixel dimension calculations in BoxWithConstraints

### Improved
- Desktop stability and responsiveness
- Drag-and-drop experience and icon placement handling
- Update checking reliability and handling of GitHub-hosted update files
- Overall UI consistency
- Default wallpaper on first install

---

## [1.3.0] - 2026-05-24

### Added
- Complete in-app update system — Bluebird can now check for and download updates directly from GitHub
- Automatic update availability detection
- Post notifications for update availability, download completion, and update status feedback
- Expanded settings and app management options

### Improved
- Start menu polished for a more formal and professional appearance
- Settings layout and interaction feedback
- Background task handling and update checking process
- Overall app stability

---

## [1.2.0] - 2026-05-24

### Added
- Brand-new Start Menu with a cleaner, more modern design
- Syntax / code highlighting support in the text editor
- Enhanced text editing capabilities
- Multi-tab text editor support
- Undo/redo history with debounce functionality
- Auto-save feature for text files

### Improved
- Overall app appearance and visual consistency
- Navigation experience
- Editor responsiveness and rendering performance
- Smoother transitions and interactions
- Wallpaper storage efficiency (converted PNG assets to WebP format)

### Fixed
- Minor UI inconsistencies and stability issues
- Text editor scrollbar thumb calculation mismatch
- Undo/redo menu items now functional (were previously stubs)

---

## [1.1.0] - 2026-05-24

### Added
- Multiple wallpaper modes (Default, 5 built-in wallpapers, Automatic cycling)

### Improved
- Stability and responsiveness across Android devices
- Overall user experience and visual consistency

### Fixed
- App icons going off-screen on some devices
- Minor UI rendering issues

---

## [1.0.0] - 2026-05-23

### 🎉 Initial Release

#### Added

**Core Desktop**
- Windows 11–style desktop with glassmorphism / acrylic UI
- Floating windowed app system — every built-in app opens in a draggable window
- Multi-window management — stack and focus multiple windows simultaneously
- Desktop icon grid: This PC, Recycle Bin, Settings, Network
- Desktop shortcut system — pin files, folders, and apps to desktop
- Right-click (long-press) desktop context menu: New Folder, New Text File, Personalize, Refresh, Display Settings
- 5 built-in gradient wallpapers: Blue Bloom, Sunset Purple, Forest Green, Deep Space, Aurora
- Custom wallpaper picker for home screen and lock screen independently
- Wallpaper persistence — custom images survive app restarts and device reboots
- Double-tap desktop to hide/show taskbar (immersive mode)
- Full dark and light theme support with live switching

**Taskbar**
- Windows 11–style centered taskbar with Start button, pinned apps, running window indicators, system tray
- Pin apps to taskbar via long-press in Start Menu
- Unpin from taskbar via long-press on taskbar icon
- Running window dot indicator
- Window focus/restore by tapping taskbar icon
- System tray: battery level, Wi-Fi status, Bluetooth, clock, date

**Start Menu**
- 6-column pinned app grid with all built-in apps visible
- All Apps view — scroll through every installed app
- Real-time app search
- Real username and avatar in bottom bar (sourced from OOBE)
- Long-press any app → Open / Add to Desktop / Pin to Taskbar
- Power menu: Sleep, Lock, Restart, Shut Down

**First-Launch Setup (OOBE)**
- 4-step animated wizard: Welcome → Permissions → Username → Profile Picture
- Per-permission grant flow: Storage, Contacts, SMS, Camera, Notification Access
- Username entry — shown in Start Menu, Lock Screen, Settings
- Profile picture picker from Gallery — copied to internal storage
- Skip support for every step

**Lock Screen**
- Separate lock screen wallpaper (independent from desktop wallpaper)
- Live clock (12-hour format) and date
- User avatar and name display
- Tap-to-unlock

**File Explorer (Real Filesystem)**
- Full `File` API integration — real files, sizes, dates
- Clickable breadcrumb navigation bar
- List view and grid view with toggle
- Sort by Name, Date, Size, Type — ascending/descending
- Hidden files toggle (dotfiles)
- File search within current directory
- File operations: Copy, Cut, Paste, Rename, Delete (to Recycle Bin)
- Long-press file context menu: Open / Copy / Cut / Rename / Create Desktop Shortcut / Delete
- New Folder creation
- Open files with correct system intent (images, video, audio, PDF, APK, etc.)
- Quick Access panel: Desktop, Downloads, Documents, Pictures, Music, Movies, DCIM, Storage
- Real storage usage progress bar in left panel
- Color-coded file type icons: images (green), video (purple), audio (orange), PDF (red), text (blue), folders (amber), archives (grey), APK (green)
- Create desktop shortcut from any file or folder

**Recycle Bin**
- All File Explorer deletions routed to Recycle Bin
- Desktop icon with badge count
- Restore items to original path
- Permanently delete individual items
- Empty entire bin with confirmation
- Multi-select with checkboxes for bulk operations
- Metadata display: original path, deletion date, file size

**Image Viewer**
- Full-screen immersive viewer
- Pinch-to-zoom, pan, double-tap 2.5× zoom
- Swipe left/right to navigate all images in folder
- Scrollable thumbnail strip at bottom
- Rotate 90° CW / CCW
- Share via system share sheet
- Set as home screen wallpaper
- Delete to Recycle Bin from inside viewer
- Image info panel (name, size, date, path)

**Media Player**
- Audio playback: MP3, WAV, OGG, FLAC, AAC, M4A via Android `MediaPlayer`
- Video support: MP4, MKV, AVI, MOV, WebM
- Auto-playlist from same folder
- Seek bar with real-time position
- Track metadata from file tags via `MediaMetadataRetriever`
- Play/Pause, Previous, Next, Shuffle, Repeat (Off / All / One)
- Playlist panel with now-playing indicator
- Track duration and current position display

**Phone App**
- Real contacts from `ContactsContract`
- Call log (last 100 entries) with type indicators (incoming/outgoing/missed)
- Full numeric keypad → `ACTION_CALL` intent
- Contact search by name or number
- One-tap call from any contact or call log entry

**Messages App**
- Real SMS threads from `Telephony.Sms.Conversations`
- Full conversation view with sent/received bubbles
- Compose and send SMS via `ACTION_SENDTO`
- Contact name resolution from phone number
- New conversation composer
- Thread search by name or content

**Notifications**
- Live system notifications via `NotificationListenerService`
- Action Center panel with grouped notifications
- App name, title, body, timestamp per notification
- Dismiss individual or clear all
- Badge count on Action Center button
- Callbacks re-registered on every `onResume()` for reliability

**Settings (12 categories)**
- Personalization: wallpaper picker, accent color (8 presets), dark/light mode
- Display: brightness slider → `Settings.System.SCREEN_BRIGHTNESS`
- Sound: volume slider → `AudioManager.STREAM_MUSIC`
- Network: Wi-Fi → opens system Wi-Fi Settings; Bluetooth → opens system Bluetooth Settings
- Battery: real level + charging status with progress bar
- Storage: real used/free with labeled progress bar
- Apps: installed apps list with tap-to-App-Info
- Accounts: user profile display
- About: device model, manufacturer, Android version, API level, RAM, app version

**Architecture**
- Single `LauncherUiState` data class — all UI state in one place
- `StateFlow` + Compose `collectAsStateWithLifecycle()`
- Persistent state in `SharedPreferences` with Gson serialization
- Wallpaper files copied to `filesDir` for restart persistence
- Pinned apps stored by package name list
- Boot receiver for auto-launch after device restart

---

## [0.9.0-beta] - 2026-04-15

### Added
- Initial beta with basic desktop, taskbar, and Start Menu
- File Explorer (simulated — replaced in 1.0.0 with real filesystem)
- Basic settings stubs

### Changed
- Replaced simulated file system with real Android `File` API
- Rewrote Start Menu with proper app pinning

### Fixed
- Animation spec errors from old Compose API (positional → named parameters)
- DrawablePainter import resolution
- Wallpaper content URI not surviving restarts

---

[Unreleased]: https://github.com/norbert-web/bluebird/compare/v1.6.0...HEAD
[1.6.0]: https://github.com/norbert-web/bluebird/releases/tag/v1.6
[1.5.0]: https://github.com/norbert-web/bluebird/releases/tag/v1.5.0
[1.4.0]: https://github.com/norbert-web/bluebird/releases/tag/v1.4.0
[1.3.0]: https://github.com/norbert-web/bluebird/releases/tag/v1.3.0
[1.2.0]: https://github.com/norbert-web/bluebird/releases/tag/v1.2.0
[1.1.0]: https://github.com/norbert-web/bluebird/releases/tag/V1.1
[1.0.0]: https://github.com/norbert-web/bluebird/releases/tag/v1.0.0
[0.9.0-beta]: https://github.com/norbert-web/bluebird/releases/tag/v0.9.0-beta
