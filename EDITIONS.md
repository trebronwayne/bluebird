# Bluebird editions

Bluebird is one project and one codebase that builds **two editions**. Both are built from this repository, and the source of both is public.

| | **foss** edition | **Uptodown** edition (`full`) |
|---|---|---|
| Where to get it | F-Droid, IzzyOnDroid, GitHub releases (`Bluebird-X.Y.Z-foss.apk`) | Uptodown (`Bluebird-X.Y.Z-uptodown.apk`, also attached to GitHub releases) |
| Analytics and tracking | None | Google Firebase Analytics, **only if you allow it** |
| Crash reports | Saved on your device; you can email them | Same, plus upload through Firebase Crashlytics, **on by default; you can turn it off** |
| Update check | None. Update through your app store | Firebase Remote Config: a button in Settings, plus an optional daily check |
| Feedback | Opens a draft in your email app | Sent to the developer through Firebase Firestore, with the email route still available |
| Your choices | Nothing to choose | Asked on first start and changeable any time in Settings → Privacy & security. Crash reports are **on** until you turn them off; usage statistics and update checks are **off** until you turn them on |
| Application ID | `io.github.trebronwayne.bluebird` | `io.github.trebronwayne.bluebird` (the same) |

## What the Uptodown edition can send

Usage statistics and the daily update check only after you allow the matching switch; crash reports unless you turn the switch off. Nothing is sent about your files, contacts, photos, messages or the list of apps you have installed.

**Usage statistics** (Settings → Privacy & security → Usage statistics)

| Event | When | Extra detail |
|---|---|---|
| `app_open` | Bluebird starts | none |
| `setup_completed` | The first-run setup finishes | none |
| `window_open` | A built-in app or window opens | `screen`: the built-in app's name, such as `SETTINGS`. Never a third-party app |
| `display_size_changed` | You change Display size | `size`: compact, comfortable, large or system |
| `theme_changed` | You change the colour style | `style`: the style name |
| `wallpaper_slideshow` | You switch the wallpaper slideshow on or off | `on`: true or false |
| `feedback_submitted` | You send feedback | `category`: Bug, Idea or Other (not the message) |

Firebase itself also adds standard fields such as the device model, Android version, country and language, and an anonymous app-instance id. Advertising-id collection and ad personalisation are switched off. Turning Usage statistics off stops collection and deletes the data Firebase kept on the device.

**Crash reports** (Crashlytics), on by default, switch in Settings → Privacy & security: the technical error, the app version, the device model and Android version, and a few recent internal activity notes.

**Update checks**: Bluebird asks Firebase Remote Config for the newest version number, notes and download link. Checking by hand in Settings → Feedback & updates → Bluebird Update is your own request and always works. The daily background check runs only if you allowed it.

**Feedback**: the message you wrote, the category, your email address only if you typed it, the app version, and the device model and Android version, stored in the developer's Firebase project.

## How it is built

- `app/src/main` is shared by both editions. It never mentions Firebase; it only calls a small `Edition` object.
- `app/src/foss` has an `Edition` that does nothing, plus empty stand-in screens.
- `app/src/full` has the real `Edition` (Firebase), the update and feedback code, the Settings pages for them and a manifest that switches every kind of collection off by default.
- The Gradle lines that add Firebase are tagged `FULL-FLAVOR-ONLY`. The F-Droid recipe deletes `app/src/full` and those lines before it builds, so F-Droid builds code with no Firebase in it at all (see [FDROID.md](FDROID.md)).

```bash
./gradlew assembleFossRelease     # foss edition, needs nothing else
./gradlew assembleFullRelease     # Uptodown edition, needs app/src/full/google-services.json (kept out of git)
```

Run the two builds as separate Gradle commands. The Firebase build plugin is applied only when a task with `full` in its name is requested.

## Release checklist

1. Add the repository secret `GOOGLE_SERVICES_JSON_BASE64` (the base64 of `google-services.json`) so the workflow can build the Uptodown edition. Without it, the workflow builds only the foss edition.
2. Run the release workflow. It publishes both APKs on the GitHub release, signed with your key.
3. Upload `Bluebird-X.Y.Z-uptodown.apk` to Uptodown, and mention the optional analytics in the store description.
4. F-Droid and IzzyOnDroid use the foss edition.

## Keeping the two editions honest

- Each store listing and [PRIVACY_POLICY.md](PRIVACY_POLICY.md) describe the edition that store distributes.
- A phone with the foss edition installed can be updated with the Uptodown edition, because the application ID and signing key are the same. That is why the Uptodown edition asks for consent on its first start after the update, and collects nothing until you agree.
- F-Droid signs its build with its own key, so it cannot be updated from or to the other sources without uninstalling first.
