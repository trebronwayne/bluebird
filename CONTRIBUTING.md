# Contributing to Bluebird

First off, thank you for considering contributing to Bluebird. This project recreates a full Windows 11 desktop experience on Android using Jetpack Compose, and there's plenty of room to help — from testing a release on another device to fixing a layout bug or building out a built-in app.

This guide covers how to set up the project, the standards we follow, and how to submit changes.

---

## Table of Contents

- [Code of Conduct](#code-of-conduct)
- [Ways to Contribute](#ways-to-contribute)
- [Development Setup](#development-setup)
- [Project Conventions](#project-conventions)
- [Bug Reports](#bug-reports)
- [Feature Requests](#feature-requests)
- [Pull Requests](#pull-requests)
- [Branching Strategy](#branching-strategy)
- [Testing Your Changes](#testing-your-changes)
- [Commit Message Style](#commit-message-style)
- [Questions](#questions)

---

## Code of Conduct

Everyone taking part in this project is expected to follow the [Code of Conduct](CODE_OF_CONDUCT.md). In short: be respectful, be constructive, and assume good intent. Disagreements about implementation are fine and expected, personal attacks are not. Report problems to **trebronwayne@gmail.com**.

Security problems are the exception to "open an issue": report them privately, as described in [SECURITY.md](SECURITY.md). Accessibility barriers are welcome as issues; see [ACCESSIBILITY.md](ACCESSIBILITY.md).

---

## Ways to Contribute

You don't need to write Kotlin to help:

- **Device testing** — try Bluebird on your Android device and share your model, Android version, and any issues
- **Bug reports** — a clear description with device/Android version is valuable
- **Design feedback** — screenshots comparing Bluebird to real Windows 11 behavior are especially useful, since visual/behavioral parity is a core goal
- **Documentation** — README clarity, code comments, this file
- **Translations** — localization is available; open an issue to discuss or contribute
- **Code** — bug fixes, new features, performance improvements

If you're not sure whether something is worth doing, open an issue first and ask — it saves everyone time versus a PR that doesn't align with the project direction.

---

## Development Setup

### Prerequisites

- Android Studio **Hedgehog (2023.1.1)** or newer
- JDK **17** or newer
- Gradle **8.5.2** (wrapper included, no manual install needed)
- A physical Android device or emulator running **Android 8.0+ (API 26+)**

> **Note:** Some launcher-specific behavior (default home app selection, boot receiver, notification listener access) does not reliably work on emulators. Test on a real device before opening a PR touching those areas.

### Getting the code running

```bash
git clone https://github.com/trebronwayne/bluebird.git
cd bluebird
```

Open the repository folder in Android Studio and let Gradle sync complete.

1. Connect a device or start an emulator (API 26+).
2. Run `./gradlew installDebug` or use the Run button.
3. When prompted, set Bluebird as your default launcher to test the full experience.

To go back to your normal launcher at any point: **Settings → System → Default launcher → Home App**, and pick something else.

---

## Project Conventions

- Follow standard [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use Jetpack Compose best practices — hoisted state, stable parameters, small and focused composables
- **All state mutations go through `LauncherViewModel`.** Never mutate `LauncherUiState` directly from a composable — this is the single most important architectural rule in the codebase, since the entire shell relies on unidirectional data flow through one `StateFlow`
- Add `@Preview` annotations to new composables where it's useful for reviewing UI in isolation
- New icons should use **Fluent UI System Icons** to stay visually consistent with the v2.x "Windows 11 parity" direction — avoid introducing Material icons for new UI unless no Fluent equivalent exists
- New text goes through `ui("…")` or a string resource, and every new icon button needs a `contentDescription` (see [ACCESSIBILITY.md](ACCESSIBILITY.md))
- **No tracking, analytics, advertising SDKs, remote config or proprietary dependencies in `app/src/main` or `app/src/foss`.** The foss edition must stay buildable for F-Droid (see [FDROID.md](FDROID.md)). Anything that needs Firebase or another proprietary service belongs in `app/src/full` and the `FULL-FLAVOR-ONLY` Gradle lines, must be off until the user agrees, and must be listed in [EDITIONS.md](EDITIONS.md)
- Colours come from the theme (`LocalIsDarkTheme`, `bluebirdColors`, `DS`), never hard-coded for one mode, so every theme style and the light/dark mode keep working. The file-transfer window is the one deliberate exception: like Windows, it stays light
- Keep new built-in apps self-contained in their own package (see `wordprocessor/`, `editor/`, `browser/` for examples of the existing pattern)

---

## Bug Reports

[Open an issue](https://github.com/trebronwayne/bluebird/issues/new/choose) using the bug report form, and include:

- Android version and device model (RAM matters too — Bluebird targets low-RAM devices, so this helps a lot)
- Steps to reproduce
- Expected vs. actual behavior
- Screenshot or screen recording if it's a visual bug
- Logcat output filtered by `io.github.norbertweb.bluebird`, if available

---

## Feature Requests

Check [existing issues](https://github.com/trebronwayne/bluebird/issues) first. If your idea isn't already there, open an issue describing the feature and, ideally, how it maps to real Windows 11 behavior (since visual/behavioral fidelity to Windows 11 is the project's north star).

---

## Pull Requests

1. Fork the repository.
2. Create a focused branch from `master`, for example: `git checkout -b fix/your-fix-name`.
3. Make your changes, following the conventions above.
4. Test on a real device when possible. Emulators can miss launcher-specific behavior — see the note under Development Setup.
5. Commit with a clear, descriptive message (see style below).
6. Push your branch and open a Pull Request against `master`.
7. In the PR description, explain *what* changed and *why*, and include before/after screenshots for any visual change.

Small, focused PRs are much easier to review than large ones touching many unrelated areas — if a change spans multiple concerns, consider splitting it into separate PRs.

---

## Branching Strategy

The default branch is `master`; use focused `feature/*`, `fix/*`, or `docs/*` branches and target pull requests at `master`.

---

## Testing Your Changes

```bash
./gradlew test          # Unit tests
./gradlew connectedTest # Instrumented tests (requires a connected device/emulator)
```

There isn't full test coverage across the shell yet — if you're adding a non-trivial piece of logic (especially anything in `LauncherViewModel`), tests are appreciated but not blocking. Manual verification on-device is the current baseline expectation for UI changes.

---

## Commit Message Style

Prefix commits with a type, similar to Conventional Commits:

```
feat: add window resize handles
fix: correct desktop icon scaling on tablets
docs: clarify permissions section in README
refactor: simplify recycle bin state handling
```

This isn't strictly enforced, but it makes the commit history and future changelogs easier to generate.

---

## Questions

Not sure where something belongs? [Open an issue](https://github.com/trebronwayne/bluebird/issues) or email **trebronwayne@gmail.com**.

Thanks again for taking the time to help — every issue, PR, and piece of feedback helps Bluebird get closer to the real thing.
