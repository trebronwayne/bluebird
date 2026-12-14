# Getting Bluebird on F-Droid and IzzyOnDroid

Bluebird has no Firebase, no Google services, no analytics, no JitPack and no update checker, and the release
build works without a keystore, so it can be built from source by F-Droid.

## Before you tag a release

1. In `version.properties` set `versionName=2.4.9` and `versionCode=22` (or any higher pair). The fastlane changelog
   is `fastlane/metadata/android/en-US/changelogs/22.txt`, and the file name must match the `versionCode`.
2. Make sure the Gradle build works from a clean checkout: `./gradlew assembleRelease` (no keystore, no
   `google-services.json`). It produces an unsigned APK.
3. Add store images (binary files, so they are not included here):
   - copy `screenshots/*.png` to `fastlane/metadata/android/en-US/images/phoneScreenshots/`
   - add a 512x512 PNG icon as `fastlane/metadata/android/en-US/images/icon.png`
4. Tag the release `v2.4.9` and push the tag.

## F-Droid

1. Fork https://gitlab.com/fdroid/fdroiddata.
2. Copy `fdroid/io.github.trebronwayne.bluebird.yml` to `metadata/io.github.trebronwayne.bluebird.yml`, and change
   the version, commit and author name to match.
3. Open a merge request. The F-Droid bot builds it and reports problems. Expect questions about the `.bpk` sample
   files in `bpk_samples/`.

F-Droid signs the APK with its own key. Users who installed the GitHub APK can not update over it, because the
signatures differ. Mention this in the release notes.

## IzzyOnDroid

IzzyOnDroid serves the APK from your GitHub release, signed with your own key (so it updates over the GitHub APK).
Open an inclusion request at https://gitlab.com/IzzyOnDroid/repo/-/issues with the repository link. Your release workflow
already uploads a signed APK to GitHub releases, which is what it needs.

## Things to check

- Bluebird makes no network request on its own: no update check, no analytics, no widgets that fetch data. The only
  network use is what you start yourself (browser, Bluebird Store catalog from GitHub, web apps), so no anti-feature is
  declared in the recipe. F-Droid may still add `NonFreeNet` if they decide the Store counts.
- Tag releases `v<versionName>` (for example `v2.4.9`) and attach the APK, because F-Droid (`UpdateCheckMode: Tags`)
  and IzzyOnDroid read them.
- `app/release/output-metadata.json` and `.idea/` are committed build and IDE files. Remove them with `git rm -r --cached`
  and add them to `.gitignore`.
