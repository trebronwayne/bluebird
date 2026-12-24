# Building & Running Bluebird

## Prerequisites

- Android Studio **Hedgehog (2023.1.1)** or newer
- JDK **17** or newer
- Android device or emulator running **Android 8.0+ (API 26+)**
- Gradle **8.5.2**

## Clone & Open

```bash
git clone https://github.com/trebronwayne/bluebird.git
cd bluebird
```

Open the repository folder in Android Studio (**File → Open**), wait for Gradle sync, then run on a device or emulator.

## Set as Default Launcher

After installing, Android will prompt you to select a default launcher — choose **Bluebird → Always**. If not prompted: **Settings → Apps → Default Apps → Home App → Bluebird**.

---

## Building from Source

### Debug

```bash
./gradlew assembleFossDebug
```

Use `assembleFossDebug` for the foss edition (output under `app/build/outputs/apk/foss/debug/`) or `assembleFullDebug`
for the Uptodown edition. In Android Studio pick the build variant `fossDebug` or `fullDebug`.

### Release

Bluebird has two editions (see [EDITIONS.md](EDITIONS.md)). The **foss** edition builds from source with **no keystore,
no `google-services.json` and no accounts**. Without a keystore the release APK is simply left unsigned, which is what
F-Droid expects:

```bash
./gradlew assembleFossRelease
```

The **Uptodown** edition adds Firebase and needs your own `app/src/full/google-services.json` (it is kept out of git).
Build it in a separate command, because the Firebase build plugin is applied only when a task with `full` in its name is
requested:

```bash
./gradlew assembleFullRelease
```

Always name the edition. A plain `assembleRelease` or `assembleDebug` also builds the Uptodown edition, but without the
Firebase plugin, so that APK would have no Firebase config.

To sign it yourself, either create a `keystore.properties` file in the project root:

```properties
storeFile=../my-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

or set the environment variables `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` (this is what the
GitHub workflow does), then run the same command again.

Output: `app/build/outputs/apk/foss/release/` or `app/build/outputs/apk/full/release/` (an `-unsigned` file name means no
keystore was set).

See [FDROID.md](FDROID.md) for F-Droid and IzzyOnDroid.

### Install / Test

```bash
./gradlew installDebug                 # install debug build
adb install -r path/to/app.apk         # or install any APK manually
./gradlew test                         # unit tests
./gradlew connectedTest                # instrumented tests (needs device/emulator)
```

---

## Configuration

All user preferences live in `SharedPreferences` under `launcher_prefs_v2` — no config file; everything is set through the in-app **Settings** and **OOBE wizard**.

**Reset to defaults:**
```bash
adb shell pm clear io.github.norbertweb.bluebird
```
Or: **Android Settings → Apps → Bluebird → Storage → Clear Data**

**Publishing your own fork?** Change the package name in `app/build.gradle.kts` (`namespace`/`applicationId`), the `FileProvider` authority in `AndroidManifest.xml`, and rename the `io/github/norbertweb/bluebird/` package directory.

---

## Permissions

| Permission | Why it's needed |
|-----------|-----------------|
| `QUERY_ALL_PACKAGES` | List installed apps in Start Menu |
| `READ_MEDIA_IMAGES` / `_VIDEO` / `_AUDIO` / `_VISUAL_USER_SELECTED` | Browse media in File Explorer and Media Player |
| `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` | Filesystem access on older Android versions |
| `MANAGE_EXTERNAL_STORAGE` | Full filesystem access for File Explorer (manual grant, API 30+) |
| `REORDER_TASKS` / `EXPAND_STATUS_BAR` | Launcher-level window/status-bar behavior |
| `INTERNET` / `ACCESS_NETWORK_STATE` / `ACCESS_WIFI_STATE` | Browser, Bluebird Store and web apps |
| `POST_NOTIFICATIONS` | Show system and toast notifications |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Background media playback |
| `WRITE_SETTINGS` | Adjust screen brightness (manual grant) |

Bluebird has no location, camera, microphone or contacts permission of its own. The foss edition has no analytics or tracking; the Uptodown edition's analytics (on by default) use only the `INTERNET` permission above.

> `MANAGE_EXTERNAL_STORAGE` and `WRITE_SETTINGS` must be granted manually in Android Settings.

> `CAMERA` and `RECORD_AUDIO` are currently unused by any implemented feature and are under review for removal in a future release.

---

## Known Limitations

Most of these aren't Bluebird-specific bugs — they're restrictions Android places on any third-party app, launcher or not.

| Limitation | Reason | Workaround |
|-----------|--------|-----------|
| **Wi-Fi can't be toggled programmatically** | Removed in Android 10 (API 29) by Google | Tapping Wi-Fi opens system Wi-Fi Settings |
| **Bluetooth toggle** | Deprecated for third-party apps in Android 13 | Tapping opens system Bluetooth Settings |
| **MANAGE_EXTERNAL_STORAGE** | Requires manual grant on Android 11+ | OOBE wizard provides a direct link |
| **File deletions are permanent** | Recycle Bin tracks metadata but `File.delete()` can't be reliably undone on all devices | Items appear in Recycle Bin with restore option |
| **Screen brightness control** | Requires `WRITE_SETTINGS`, granted manually | Settings → Display → System permissions |
| **Wallpaper on lock screen** | The Android system lock screen is separate from Bluebird's in-app lock screen | Use the in-app lock (Start → Power → Lock) |
| **Web apps run in a sandboxed WebView** | Not native apps, limited to WebView-supported APIs | Use native Android apps for anything outside WebView's scope |


---

## Automated releases (GitHub Actions)

The **Build Signed Release APK** workflow versions, builds, signs and publishes for you.

1. Open **Actions > Build Signed Release APK > Run workflow**.
2. Either type a **version** (for example `2.4.1`; leave it blank to use the release type) or choose a **release type**:

| Type | Example | Use for |
| --- | --- | --- |
| `none` | no tag | CI build only (APK artifact) |
| `baseline` | creates `2.4.0` | one-time: tag where you stopped releasing |
| `patch` | 2.4.0 to 2.4.1 | bug fixes |
| `minor` | 2.4.1 to 2.5.0 | new features |
| `major` | 2.5.0 to 3.0.0 | big or breaking changes |

A typed version must be higher than the latest tag. `2.4` is read as `2.4.0`, and the build number is worked out from it.

First time: run `baseline` (set `baseline_ref` to the commit of your last 2.4 release if it is not the current
one), then run `patch`, `minor` or `major` as needed. If you skip `baseline`, the first patch/minor/major run
creates the `2.4.0` tag itself.

The version lives in `version.properties`. `versionName` is the version you type or choose (2.4.1). `versionCode` is a
plain build number that goes up by 1 on every release, starting after the last published build (15, so the next
release is 16). The workflow counts from the number recorded in each release tag (`Bluebird 2.4.1 (build 16)`), not from
`version.properties`, so an old copy of that file can never make the build number jump or go back. If the last published build changes, edit `MIN_PUBLISHED_BUILD` in the workflow. The APK is signed with your keystore secrets and its signature is verified
in the run summary. Tags are plain git tags created by `github-actions[bot]`; they are independent of APK signing.
