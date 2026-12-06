# Bluebird Store — update guide

Only new or changed files are included, at the same paths as your repo.

## Apply

```
app/src/main/java/io/github/norbertweb/bluebird/store/          NEW (10 files)
    StoreModels.kt  StoreCatalogParser.kt  StoreRanker.kt        pure Kotlin: catalog types, strict parser, recommender
    StoreProfileStore.kt  StoreRepository.kt  StoreHub.kt         local profile · https download + SHA-256 · process-wide state
    StoreTheme.kt  StoreComponents.kt  StorePages.kt  StoreScreen.kt   Windows-11 Store UI
app/src/main/java/io/github/norbertweb/bluebird/ui/components/
    StartMenu.kt         +1 line   Triple("Bluebird Store", FluentIcon.Storefront, LauncherScreen.BLUEBIRD_STORE)
    WindowManager.kt     +4 −1     import StoreScreen · route BLUEBIRD_STORE -> StoreScreen(isDark, viewModel) · default size 920×640
app/src/main/res/values/store_strings.xml                         NEW (82 strings)
PRIVACY_POLICY.md  TERMS_AND_CONDITIONS.md                        changed (Store disclosures)
bpk_samples/                                                      NEW structure: catalog.json, categories.json, apps/<slug>/…, _tools/, README.md
tools/store-tests/                                                optional: the tests described below
```

If `StartMenu.kt` / `WindowManager.kt` changed since I copied them, apply just these edits instead of overwriting:

```kotlin
// StartMenu.kt, in builtInApps (after the Browser line)
Triple("Bluebird Store", FluentIcon.Storefront, LauncherScreen.BLUEBIRD_STORE),
// WindowManager.kt
import io.github.norbertweb.bluebird.store.StoreScreen
LauncherScreen.BLUEBIRD_STORE -> 920f to 640f                          // in defaultSizeFor (was 500f to 560f)
LauncherScreen.BLUEBIRD_STORE -> StoreScreen(isDark, viewModel)        // next to RECYCLE_BIN in the window content `when`
```
The name **must** be `"Bluebird Store"` — your icon resolver matches on it, and the enum entry, icon and `appname_store` string were already in the repo.

### Move the existing sample BPKs (keeps git history)

```bash
cd bpk_samples
for p in "2048:game2048" "Boards:boards" "Calculator:calculator" "Clock:clock" "Converter:converter" "MarkdownPad:markdownpad" \
         "Minesweeper:minesweeper" "Notepad:notepad" "Paint:paint" "StickyNotes:stickynotes" "ToDo:tasks" "Wallet:wallet"; do
  git rm -q "Bluebird${p%%:*}.bpk"        # the identical copy now lives in apps/${p##*:}/
done
```
(The copies in `apps/` are byte-identical to what you committed — verified by hash.)

## Install flow

Tap **Get** → download with live progress → SHA-256, size and app-id verified → Bluebird's **installer window opens automatically** (the same `openWindow(PROGRAM_MANAGER, bpkPath)` call the file manager uses) → when you finish, the button becomes **Open**. Closing the Store mid-download does not lose it (the state lives in `StoreHub`). If you close the installer without installing, the button says **Install** and reopens it without downloading again. New version in the catalog → **Update**.

## What was verified, and what was not

**Run and passed (real Kotlin compiler + real HTTPS server):** 49 engine checks and 30 network/profile checks, `tools/store-tests/`. Highlights: 40 fresh profiles got 40 different front pages (stable within a day, different the next); installed and "Not interested" apps never reappear; tampered hash, spoofed app id, oversize/truncated file, plain-http URL, `../` and `file:` paths in the catalog are all rejected; cancelling leaves no partial file; offline falls back to the cached catalog.
**Checked statically:** all 10 Store files parse with a Kotlin grammar; every external symbol (21 icons, ViewModel members, `InstalledBpkApp` fields, `getAppOpenCount`, `bpkCapabilityLabel`) exists in your repo; 82 string keys used = 82 defined, none collide.
**NOT verified:** the Compose UI has not been compiled (no Compose artifacts offline) or rendered. Expect `./gradlew assembleDebug` to possibly flag a small type error, and the layout (nav rail ↔ bottom bar at 640 dp, hero, shelves) has not been seen on screen. Please screenshot it; I'll tune from that.

## Notes and limits

* **No ratings or reviews.** There is no backend, and invented numbers would be dishonest. Shelves use real signals only.
* The sample catalog's `released`/`updated` dates and "What's new" lines are placeholders I wrote; edit each `listing.json`.
* **Update all** starts one install per app, so several installer windows can open at once.
* Uninstall stays in Program Manager. The Store is in the Start menu and app list; it is not added to existing users' desktops or taskbars.
* GitHub's raw host caches files for a few minutes, so a new catalog can take that long to appear.

## Suggested CHANGELOG entry

```
### Added
- Bluebird Store: browse, search and install BPK apps; hero carousel, categories, screenshots, library with updates
- Local, private recommendations (interests, history and daily variety stay on the device; can be turned off)
- Downloads are verified (https, SHA-256, size, package id) before Bluebird's installer opens automatically
- bpk_samples/ catalog structure with categories, per-app listings, generated screenshots and banners
```
