# Bluebird BPK Developer Guide

This guide explains how to build, package, test, distribute, and maintain a Bluebird `.bpk` application.

The BPK model turns a web application into a first-class Bluebird application rather than a browser bookmark or ordinary web tab.

---

# 1. What you are building

A BPK is a ZIP-based application package:

```text
MyApp.bpk
├── manifest.json
├── icon/
│   └── icon.png
└── app/
    └── index.html
```

The package is installed into Bluebird Storage, registered as an application, and represented by a generated Bluebird `.exe` launch descriptor.

The web app itself runs in Bluebird's web runtime inside a normal Bluebird application window.

There is no browser address bar, back button, or forward button in the application's Bluebird window.

---

# 2. Recommended project layout

Keep your source project separate from the final package:

```text
my-app/
├── src/
│   ├── index.html
│   ├── css/
│   ├── js/
│   └── assets/
├── package/
│   ├── manifest.json
│   ├── icon/
│   │   └── icon.png
│   ├── app/
│   │   └── index.html
│   └── installer/
│       ├── index.html
│       ├── style.css
│       └── installer.js
└── README.md
```

The final `.bpk` should contain the **contents of `package/`**, not the `package` directory itself.

---

# 3. Create the manifest

Start with:

```json
{
  "id": "io.example.myapp",
  "name": "My App",
  "version": "1.0.0",
  "publisher": "Example",
  "runtime": "web",
  "entry": "app/index.html",
  "icon": "icon/icon.png",
  "description": "A Bluebird application."
}
```

Required fields:

```text
id
name
version
publisher
runtime
entry
icon
```

Use a stable application ID. Do not change it for every release.

## Declaring permissions

List the capabilities your app may use in an optional `permissions` array:

```json
{
  "permissions": ["app_storage", "internet"]
}
```

| Capability | Lets the app… |
|---|---|
| `app_storage` | save its own data (`Bluebird.storageGet` / `storageSet`) |
| `internet` | make `http(s)` requests |
| `file_picker` | ask the user to open a file |
| `media_picker` | ask the user to open a photo, video or audio file |
| `brightness_control` | change screen brightness |
| `video_playback`, `audio_playback` | play media |
| `logs` | write diagnostic logs |

The installer shows this list to the user as **Capabilities** before they install. Declaring a capability does **not** grant it: the user is asked at the moment the app first needs it (see section 13A). A package that declares a `permissions` array may only ask for those capabilities; older packages with no array may still be asked about any known capability. Unknown names are ignored.

---

# 4. Build the web application

Use ordinary HTML/CSS/JavaScript.

Example `app/index.html`:

```html
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <link rel="stylesheet" href="css/app.css">
  <title>My App</title>
</head>
<body>
  <main>
    <h1>My App</h1>
    <button id="hello">Hello</button>
  </main>
  <script src="js/app.js"></script>
</body>
</html>
```

Use relative asset paths:

```html
<link rel="stylesheet" href="css/app.css">
<script src="js/app.js"></script>
```

Avoid hard-coding an absolute Bluebird Storage path.

### Runtime rules that affect your build

The runtime loads your app from `file://` with `allowFileAccessFromFileURLs` turned **off**. In practice:

- **Do not use `<script type="module">`** or ES-module imports: browsers refuse to load module scripts from `file://`. Bundle to **one classic script** (for example an esbuild `format: "iife"` bundle, or Vite with a non-module output) and load it with a plain `<script src="js/app.js"></script>`.
- **Do not `fetch()` local files** (`fetch("data.json")` fails on `file://`). Inline the data or import it at build time.
- **Keep JavaScript in external files.** Bluebird compacts `app/**/*.html` and `*.css` when installing. `<script>`, `<style>`, `<pre>` and `<textarea>` blocks are protected, but external `.js` is the safest option and is never modified.
- **CSS compaction:** `.a :hover` (descendant + pseudo-class) used to be rewritten to `.a:hover`. This is fixed, but if you must support older Bluebird builds write `.a *:hover` instead.
- Use relative URLs and no remote fonts, scripts or images unless you declare `internet`.

The `bpk-samples` project in the Bluebird repository contains a ready-made build script that follows all of these rules for React apps.

---

# 4A. Layout rules that prevent squeezed and blinking windows

Bluebird shows your app in a WebView whose size is decided by the window, and a window can change size (opening, a phone rotating, the keyboard). A page that only works once the WebView is already at its final size can end up drawn in a small box with a large empty area around it: an "imaginary boundary", with the content looking squeezed. This happened to every new sample app and installer until the rules below were applied.

We could not reproduce the exact WebView behaviour outside Bluebird, so the trigger is not proven. What is proven is that anchoring the page to the viewport (rule 2) made the problem disappear in Bluebird, for both the installer and the app.

## Rules

1. **Keep the viewport tag plain.**

   ```html
   <meta name="viewport" content="width=device-width,initial-scale=1">
   ```

   Do **not** add `viewport-fit=cover`. It is the one viewport difference between the old packages that worked and the new ones that did not.

2. **Anchor the root to the viewport.** Do not rely only on a `height: 100%` chain (`html, body, #root`): it only works if every ancestor already has its final height.

   ```css
   html, body { width: 100%; height: 100%; margin: 0; }
   #root      { position: fixed; inset: 0; overflow: hidden; }  /* your app's root element */
   ```

   `position: fixed; inset: 0` is measured against the window itself, so it stays correct when the window is resized after the page loaded. Installer pages use the stronger form in Appendix A.

3. **Do not let the whole page grow wider than the window.** Wide content (tables, canvases, code) should scroll inside its own container. Page-level horizontal overflow can make an Android WebView re-zoom the page to fit, which shows up as a blink. Bluebird now turns zoom-to-fit off, but older builds do not.

4. **Give `html` / `body` a real background colour** that matches your light or dark theme. Bluebird tints the WebView with the window colour so there is no white flash while the page paints, and a transparent page shows that tint.

5. **Precaution: keep transitions small.** Animate colour, opacity and `transform` on small controls. Do not animate the size or position of window-sized containers or use `transition: all` on them. (The sample apps do not do this; it is listed because it is a common source of blinking in WebViews.)

## How to check

Install the **BPK Viewport Lab** test package (`dev.bluebird.bpk.viewport-lab`). It draws coloured outlines at the edges of the `<html>` element and of a fixed full-window box, and prints the real size the WebView reports. If the outlines do not touch the window edges, the WebView is being sized wrongly by the host and your CSS is not the cause.

---

# 5. Add the icon

Place your application icon at:

```text
icon/icon.png
```

The manifest points to it:

```json
"icon": "icon/icon.png"
```

Bluebird can read this icon from a BPK so File Explorer/Desktop can display the package's actual icon before installation.

The installed application uses the same application identity/icon throughout Bluebird's shell.

---

# 6. Add a custom installer

A custom installer is optional.

Use:

```text
installer/
├── index.html
├── style.css
└── installer.js
```

All three are required if the folder exists.

The installer is rendered inside Bluebird's installation window. That window has **one fixed size per package**, cannot be resized or maximized, and never scrolls. Size, content limits and timing are covered in section 6A.

You design:

- welcome screen;
- artwork;
- information layout;
- installation-location presentation;
- options;
- progress presentation;
- completion screen.

Bluebird performs the actual installation operations.

### Installer templates

`bpk-samples/installer-templates/` contains ready-made installers. Each is just the three files above and shares one small SDK (`_sdk/sdk.js`), so switching style is a one-line change:

| Template | Look |
|---|---|
| `win11-store` | Windows 11 *App Installer* — Install / Cancel, capabilities, "Learn more" |
| `win11-flyout` | Windows 11 flyout with a slim green progress bar |
| `installshield-xp` | InstallShield Wizard (Windows XP) with segmented green progress |
| `windows7` | Windows 7 task dialog with the glossy green progress bar |
| `inno-classic` | Inno Setup: welcome, location, tasks, *Ready to Install* memo, progress |
| `vista-wizard` | Windows Vista Express / Custom choice and a WiX-style *Completing* page |

Set `"template"` in an app's `meta.json` and run `node build.mjs`. Every template works in a desktop browser (it falls back to a built-in mock host), so you can design and screenshot it without a phone.

### Branding and sizing: `metadata/installer.json`

Optional. It works for packages with and without a custom `installer/` folder:

```json
{ "accent": "#496925", "tile": "#5d822f", "installSeconds": 9, "width": 524, "height": 428 }
```

| Key | Meaning |
|---|---|
| `accent` | Colour of the buttons and toggles (built-in installer). |
| `tile` | The square behind the app icon (built-in installer). |
| `installSeconds` | How long the install progress screen runs. Allowed 3 to 30. If absent, Bluebird picks a time from the app (see 6A). |
| `width`, `height` | The installer's **client size in dp**: the area below the title bar. Strongly recommended for a custom installer (without it the installer gets a 524 x 428 fallback that may leave empty space). Both must be at least 320 and 220 or they are ignored. |

Every key may be omitted, and unknown keys are ignored.

---

# 6A. Installer window, size and install timing

## The window

Like the Windows 11 App Installer, a Bluebird installer window is a dialog, not a normal app window:

- It has **one fixed size** and the user cannot resize it. The maximize button is shown **dimmed** and does nothing; dragging the window against the top edge does not maximize it, and no snap hint appears.
- Its size is the package's client size (`width` x `height` in `metadata/installer.json`) **plus the 34 dp title bar**. The window is clamped to the screen.
- If the screen is smaller than the window (a phone), the installer is **scaled down as a whole** so every page and button still fits. It never scrolls.
- Packages without a declared size get a size computed from what the built-in pages show: 524 dp wide, and a height of at least 343 dp that grows with a long app name (2 title lines), the number of capabilities (up to 4 shown) and the description (up to 3 lines). Custom installers without a size get 524 x 428.

Sizes of the sample installers (measured; the window is each height plus the title bar):

| Template | Client size (dp) | Used by |
|---|---|---|
| `win11-flyout` | 480 x 392 | 2048, Calculator |
| `vista-wizard` | 520 x 396 | Boards, StickyNotes |
| `installshield-xp` | 503 x 392 | MarkdownPad, ToDo |
| `inno-classic` | 503 x 404 | Paint, Wallet |
| `win11-store` | 524 x 428 | Minesweeper, Notepad |
| `windows7` | 500 x 340 | Clock, Converter |

## No scrolling: content limits

Because nothing scrolls, every page must fit its window with the most content it can show. The built-in installer and all sample templates follow these limits; a custom installer should too:

- At most **4 capabilities**, then a line `+N more`.
- Description: at most **3 lines** (clamp it).
- Folder (Browse) list: at most **4 entries**, one line each. Hide the secondary path line; the chosen path appears in the location field.
- Error text: at most about 6 lines; allow long words to wrap.
- No `overflow: auto` or `overflow: scroll` anywhere in `installer/style.css`. Use `overflow: hidden` and make the content fit.

## Choosing and measuring the size

1. Pick your design width (the samples use 480 to 524).
2. Open `installer/index.html` in a desktop browser at that width (the SDK uses its mock host). Use a font that matches Android's fallback (Roboto), not Segoe UI.
3. For **every page** (welcome, details, options, ready, progress, done, error) find the smallest window height at which nothing is clipped. On pages with a Browse button, measure with the list open and 4 entries.
4. Height = the tallest page + 14, rounded up to a multiple of 4.
5. Write `width` and `height` into `metadata/installer.json`, **and** into the `size` field of `window.__BRAND` in `installer/installer.js`. The second one tells the installer how to scale itself down on a small screen (Appendix A).

## Install timing

A real install of a small package takes well under a second, which feels like a phone, not a PC. Bluebird therefore **paces the progress screen on purpose**:

- The bar and the stage text (copying, optimizing, launcher, cache, register) follow a clock with a few small stalls, not the file copy. The page reaches 100% and `phase: "done"` only when the real install has finished **and** the clock has run out.
- Default duration, 5 to 15 seconds:
  - developer test packages (`dev.bluebird.bpk.*`): 5 s;
  - everything else: 6 s, plus 1.5 s for each capability, plus up to 4 s for package size.
- A package can pin the time with `installSeconds` in `metadata/installer.json` (clamped to 3 to 30 s).
- **Failures are shown immediately.** There is nothing to wait for.
- Custom installers must **not** add their own delay or fake progress. Draw whatever `progress` and `stage` the host sends. The SDK's built-in timer exists only for the desktop-browser mock.

## Which Bluebird file does what

| File | Responsibility |
|---|---|
| `WindowManager.kt` | Opens installer windows at the package size, disables resize/maximize/snap, dims the maximize button. |
| `BpkInstallerDialog.kt` | The installer UI and controller: built-in pages (no scrolling, scale-to-fit), the custom-installer WebView, install pacing, and `bpkInstallerWindowSize()`. |
| `WebAppViewer.kt` | Runs apps: themed WebView background, zoom-to-fit off, delayed loading bar. |

---

# 7. Installer bridge

`window.BluebirdInstaller` is available inside `installer/index.html`. Check `getApiVersion()` (absent on hosts older than API 2).

## API 1 (all versions)

```javascript
BluebirdInstaller.getManifest();      // JSON string
BluebirdInstaller.getInstallPath();
BluebirdInstaller.setInstallPath(path);
BluebirdInstaller.install();          // Bluebird then shows its own "installed" page
BluebirdInstaller.cancel();
```

## API 2

| Call | Returns / does |
|---|---|
| `getApiVersion()` | `2` |
| `getManifest()` | manifest JSON, now including `permissions` |
| `getPackageInfo()` | `{ fileName, sizeBytes, installedBytes, sha256, hasCustomInstaller }` |
| `getTheme()` | `"light"` or `"dark"` |
| `getInstallPath()` / `getDefaultInstallPath()` | current / default location |
| `setInstallPath(path)` | `{ ok, error }` — rejects paths outside Bluebird Storage with a readable message |
| `getStorageFolders()` | `[{ name, path, target }]` for a Browse list; use `target` as the path |
| `getInstallOptions()` / `setInstallOptions(json)` | `{ addToStart, pinToTaskbar, createDesktopShortcut }` |
| `getProgress()` | current state (same shape as the event below) |
| `installSelfManaged()` | install, then **wait** for your page to call `finish()` |
| `retry()` | try again after an error |
| `finish()` | apply the chosen shortcuts and close (only after a successful install) |
| `cancel()` | close (ignored while installing) |

Progress and results are pushed to the page as a window event:

```javascript
window.addEventListener("bluebird-installer", (e) => {
  const s = e.detail; // { type:"state", phase, progress, stage, label, error }
  // phase: "installing" | "done" | "error"   progress: 0..1
  // stage: copying | optimizing | launcher | cache | register | done | failed
});
```

### Recommended flow

```javascript
const B = window.BluebirdInstaller;
B.setInstallOptions(JSON.stringify({ addToStart: true }));
B.installSelfManaged();
window.addEventListener("bluebird-installer", (e) => {
  if (e.detail.phase === "done") showFinishPage();      // your own UI
  if (e.detail.phase === "error") showError(e.detail.error);
});
finishButton.onclick = () => B.finish();
retryButton.onclick = () => B.retry();
```

Do not add timers of your own: `progress` and the `done` phase are paced by Bluebird (see 6A), so `done` can arrive several seconds after `installSelfManaged()`.

`install()` still works exactly as before: Bluebird shows its native completion page. Failures are now reported in both modes (previously a failed custom install was silent), and **Retry works after a failure**.

### Use the SDK instead of calling the bridge directly

`installer-templates/_sdk/sdk.js` wraps both API versions, simulates progress on API 1 hosts, and provides a browser mock:

```javascript
BB.manifest(); BB.info(); BB.options(); BB.setOptions({...});
BB.setPath(p); BB.folders(); BB.install(); BB.finish(); BB.on(state => {...});
```

---

# 8. Installation options

The Bluebird installation experience separates shell destinations.

A package can request, through its installer UI or Bluebird's standard controls:

```javascript
{
  addToStart: false,
  pinToTaskbar: false,
  createDesktopShortcut: false
}
```

These are independent choices.

A user who selects **Pin to Start** must not automatically pin the application to Taskbar.

A user who selects **Create desktop shortcut** does not uninstall or move the application when the shortcut is later deleted.

---

# 9. Installation path

The default location is conceptually:

```text
Bluebird Storage/
└── Program Files/
    └── My App/
```

The user may select a different valid Bluebird installation directory during installation.

Your application must therefore work regardless of the selected path.

Never assume:

```text
/storage/emulated/0/.../Program Files/My App
```

or any other device-specific absolute path.

---

# 10. Installed application

After installation:

```text
Program Files/
└── My App/
    ├── My App.exe
    ├── manifest.json
    ├── icon/
    ├── app/
    └── installer/
```

`My App.exe` is the Bluebird launch descriptor.

It is not native Windows code.

---

# 11. How launching works

Every launch surface resolves the same installed application identity.

```text
Start ───────────┐
Taskbar ─────────┤
Desktop ─────────┤
File Explorer ───┤
Program Manager ┤
Store ───────────┤
                ▼
        Bluebird application
                │
                ▼
        Bluebird Launcher
                │
                ▼
          Window Manager
                │
                ▼
           Web runtime
                │
                ▼
       app/index.html
```

Opening the `.exe` from its own application folder is also a supported launch model.

---

# 12. Do not treat the application as a browser

Do not design the application around a visible URL field.

The Bluebird window already provides application identity through its title bar and shell integration.

Internal links work normally inside your application.

For an app that needs navigation, implement navigation controls inside your own UI instead of expecting Bluebird to provide browser controls.

---

# 13. User data

Do not write user-generated settings, documents, caches, or databases into your installed `Program Files` payload.

Prefer a user-data location conceptually like:

```text
Bluebird Storage/
└── Users/
    └── <user>/
        └── AppData/
            └── io.example.myapp/
```

For purely browser-style applications, runtime-supported `localStorage`/IndexedDB-style storage may be appropriate where available.

The important rule is to distinguish:

```text
Application payload ≠ User data
```

This makes updates, repair and reinstall safer.

---

# 13A. Runtime API and permission prompts

Installed apps get `window.Bluebird` (API version 2).

```javascript
Bluebird.getAppInfo();                 // { id, apiVersion: 2 }
Bluebird.capabilityGranted("internet");// boolean
Bluebird.requestPermission("app_storage");
Bluebird.storageGet(key);              // JSON string { ok, value, error }
Bluebird.storageSet(key, value);       // values up to 256 KB; keys: letters, digits . _ - and space
Bluebird.requestFilePicker();  Bluebird.requestMediaPicker();  Bluebird.setBrightness(1..255);
Bluebird.log(level, message);
```

## How permission prompts work

Bluebird behaves like Windows or Android: the first time your app needs a capability that the user has not decided on, Bluebird shows a prompt over your app ("Allow *My App* to save its data in Bluebird Storage?"). Capabilities are never granted silently.

- A blocked call returns `{ ok:false, error:"permission_required" }` and the prompt appears. Blocked network requests (`http(s)` without `internet`) are refused and also trigger the prompt.
- `Bluebird.requestPermission(name)` asks explicitly. It returns `{ ok:true }` if already granted, or `{ ok:false, error:"permission_pending" }` while the prompt is showing.
- The decision arrives as a window event; retry your action when you receive it:

```javascript
window.addEventListener("bluebird-permission", (e) => {
  const { capability, granted } = e.detail;
  if (granted && capability === "app_storage") loadSavedData();
});
```

- After the user chooses **Don't allow** twice, the prompt no longer appears for that capability; calls return `permission_denied` and the user can enable it in Bluebird's settings for BPK apps. A denied prompt is not repeated for 30 seconds.
- Other error codes: `permission_not_declared` (the capability is missing from your manifest's `permissions`), `unknown_capability`, `invalid_key`, `value_too_large`.

**Always design for denial.** The sample apps fall back to `localStorage` when `app_storage` is not granted, and never break the app because of a "Don't allow".

---

# 14. Designing for updates

Do not embed the version into the application ID.

Good:

```text
id = io.example.notes
version = 1.0.0
```

then:

```text
id = io.example.notes
version = 1.1.0
```

Bad:

```text
io.example.notes.v1
io.example.notes.v2
```

unless you are intentionally publishing a completely different application.

---

# 15. Uninstall/reinstall/repair expectations

An application should remain self-contained and replaceable.

### Uninstall

Expect Bluebird to remove its installed application files and shell references.

### Reinstall

Expect the same application identity to be retained.

### Repair

Expect the application payload to be restored without intentionally destroying user data.

Do not make your app's user data depend on files inside `Program Files`.

---

# 16. Security rules

Treat all package input as untrusted.

Do not attempt to:

- access Bluebird's internal registry directly;
- access arbitrary Android filesystem paths from installer JavaScript;
- escape the package root with `../`;
- assume a package can execute native Android code;
- assume a BPK `.exe` is a real Windows executable.

Only use explicitly documented Bluebird APIs.

---

# 17. File paths that break packages

Avoid:

```text
../config.json
../../secret.txt
/storage/emulated/0/MyApp/data.db
C:\something\file.txt
```

Prefer:

```text
assets/data.json
css/app.css
js/app.js
```

---

# 18. Build the BPK

The final ZIP structure must be:

```text
manifest.json
icon/icon.png
app/index.html
...
```

Do **not** accidentally produce:

```text
MyApp/
  manifest.json
  icon/
  app/
```

inside the ZIP unless Bluebird's package tool explicitly strips that outer directory.

Then rename:

```text
MyApp.zip
```

to:

```text
MyApp.bpk
```

---

# 19. Test checklist

Before distributing:

```text
[ ] Opens as .bpk in Bluebird
[ ] Manifest validates
[ ] Icon displays correctly
[ ] Installer opens
[ ] Installer uses one Bluebird window
[ ] Installer window is fixed: maximize is dimmed, resizing and dragging to the top edge do nothing
[ ] Installer has no scrolling; every page fits (with the Browse list open)
[ ] metadata/installer.json has width and height; window__BRAND.size matches
[ ] Installer scales down and stays usable on a narrow phone and in landscape
[ ] Install progress takes 5 to 15 seconds and the done page appears only at the end
[ ] Install path is displayed correctly
[ ] User can change installation location where supported
[ ] Install completes
[ ] Generated .exe exists
[ ] Start shortcut works when selected
[ ] Taskbar pin works when selected
[ ] Desktop shortcut works when selected
[ ] Selecting Start does not silently select Taskbar
[ ] App opens from File Explorer .exe
[ ] App opens from its installed folder
[ ] App window has no browser URL bar
[ ] App fills the whole window (no empty band or imaginary boundary) in portrait, landscape and after resizing
[ ] No blinking while typing, tapping and resizing the window
[ ] Viewport tag has no viewport-fit=cover; root is anchored (section 4A)
[ ] Application works after Bluebird restart
[ ] User data survives application update/reinstall where applicable
[ ] Uninstall removes the application correctly
```

---

# 20. Recommended development workflow

```text
1. Build web app
2. Test it as a normal web application
3. Add manifest
4. Add icon
5. Put entry point under app/
6. Optionally build installer/ and measure its size (section 6A)
7. Package as ZIP
8. Rename to .bpk
9. Install into a clean Bluebird environment
10. Test Start/Taskbar/Desktop/File Explorer paths
11. Test reinstall/uninstall behavior
12. Publish
```

---

# 21. Store-ready release

The same `.bpk` can be hosted outside Bluebird Store.

Possible channels:

```text
Bluebird Store
GitHub Releases
Developer website
Direct download
```

Store metadata can add:

- screenshots;
- category;
- release notes;
- license;
- source URL;
- package hash;
- minimum Bluebird version.

Keep the runtime manifest usable even when the package is installed directly.

---

# 22. Example complete package

```text
BluebirdNotes.bpk
├── manifest.json
├── icon/
│   └── icon.png
├── app/
│   ├── index.html
│   ├── css/
│   │   └── notes.css
│   ├── js/
│   │   └── notes.js
│   └── assets/
│       └── empty.png
└── installer/
    ├── index.html
    ├── style.css
    └── installer.js
```

Manifest:

```json
{
  "id": "io.example.bluebirdnotes",
  "name": "Bluebird Notes",
  "version": "1.0.0",
  "publisher": "Example Studio",
  "runtime": "web",
  "entry": "app/index.html",
  "icon": "icon/icon.png",
  "description": "A simple offline notes application."
}
```

---

# 23. Store submission preparation

Before submitting a BPK to a community catalog, prepare:

```text
Application name
Application ID
Version
Publisher
Description
License
Source repository
Homepage
Screenshots
BPK download/release
SHA-256 hash
Minimum Bluebird version (when supported)
```

The Store should be able to validate the package independently of its listing metadata.

---

# 24. Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| App or installer drawn in a small box with empty space around it | Root sized only by a `height: 100%` chain, or `viewport-fit=cover` in the viewport tag | Section 4A rules 1 and 2; verify with the Viewport Lab |
| Installer shows tiny content and a large empty gap | The window was larger than the installer's design (installer windows used to be a fixed 520 x 620 for every package) | Declare `width` and `height` in `metadata/installer.json` (6A) |
| Installer scrolls | `overflow: auto` in the template, or more content than the window holds | Content limits and `overflow: hidden` (6A, Appendix A) |
| Installer is cut off on a phone | The window is clamped to the screen but the installer has no design size to scale from | Add `size` to `window.__BRAND` and the fit routine (Appendix A) |
| The window blinks | White WebView flash, zoom-to-fit re-scaling, or a loading bar flashing on a fast load | Section 4A rules 3 and 4; keep `WebAppViewer.kt` current |
| Installation finishes in an instant | Pacing disabled, or `installSeconds` set very low | Remove the override, or set 5 to 15 (6A) |
| Maximize looks active on an installer | Old `WindowManager.kt` (only the hover colour was dimmed) | Use the current `WindowManager.kt` |
| Fix works in the built package but is gone after a rebuild | The fix was applied to the `.bpk` and not to the source templates | Apply Appendix A to `bpk-samples` (templates, SDK, app shell, build script) |

---

# Appendix A. Reference snippets

Apply these in the **source** project (`bpk-samples`: the app shell, `installer-templates/*`, `_sdk/sdk.js` and `build.mjs`), not only in built packages, or the next build brings the problems back.

## A1. App shell CSS (append to the app's stylesheet)

```css
html, body { width: 100%; height: 100%; min-height: 100%; margin: 0; }
#root      { position: fixed; inset: 0; width: auto; height: auto; min-width: 0; min-height: 0; overflow: hidden; }
```

Also remove `viewport-fit=cover` from `app/index.html` and `installer/index.html`.

## A2. Installer CSS (append to every `installer/style.css`)

First change every `overflow: auto` (and `overflow-y: auto`) in the template to `overflow: hidden`, then append:

```css
/* Fixed-size window, never scrolls, anchored to the viewport (all templates) */
html { position: fixed; inset: 0; width: 100%; height: 100%; overflow: hidden; }
body { position: absolute; inset: 0; margin: 0; height: auto; overflow: hidden;
  -webkit-user-select: none; user-select: none; -webkit-tap-highlight-color: transparent; overscroll-behavior: none; }
input, textarea { -webkit-user-select: text; user-select: text; }
[data-fill="description"] { display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
[data-fill="description"][hidden] { display: none; }
[data-fill-error] { overflow-wrap: anywhere; max-height: 7.5em; overflow: hidden; }
.folders { max-height: none !important; overflow: visible !important; }
.folder small { display: none !important; }
```

## A3. SDK changes (`_sdk/sdk.js`)

Show at most 4 capabilities, then `+N more` (in the capability list fill):

```javascript
perms.slice(0, 4).forEach(function (c) { var n = document.createElement(tpl); n.textContent = api.capLabel(c); e.appendChild(n); });
if (perms.length > 4) { var more = document.createElement(tpl); more.textContent = "+" + (perms.length - 4) + " more"; e.appendChild(more); }
```

Show at most 4 folders: `api.folders().slice(0, 4).forEach(function (f) { ... })`.

Scale the installer down on a small screen. Append at the end of the SDK:

```javascript
(function () {
  var d = (window.__BRAND || {}).size;            // { width, height } = the design size
  if (!d || !d.width || !d.height) return;
  var b = document.body;
  function fit() {
    var s = Math.min(innerWidth / d.width, innerHeight / d.height);
    if (!isFinite(s) || s >= 0.995) { b.style.cssText = ""; return; }
    s = Math.max(s, 0.4);
    var left = Math.max(0, (innerWidth - d.width * s) / 2), top = Math.max(0, (innerHeight - d.height * s) / 2);
    b.style.cssText = "position:absolute;right:auto;bottom:auto;left:" + left + "px;top:" + top + "px;width:" + d.width +
      "px;height:" + d.height + "px;transform:scale(" + s + ");transform-origin:0 0";
  }
  addEventListener("resize", fit);
  fit();
})();
```

## A4. Build script (`build.mjs`)

For each app, take the measured `width` and `height` and:

- write them to `metadata/installer.json` (`{ "width": W, "height": H }`);
- add `"size": { "width": W, "height": H }` to the `window.__BRAND` object the build prepends to `installer/installer.js`.

---

# Changelog

- **December 2026** — Added sections 4A (layout rules), 6A (fixed installer window, content limits, measuring, install timing), `metadata/installer.json` keys, a troubleshooting table and Appendix A. Test checklist and workflow updated.
