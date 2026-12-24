<div align="center">

# Bluebird

### A Windows 11 style desktop launcher for Android

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-brightgreen?style=flat-square&logo=android)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-Apache--2.0-blue?style=flat-square)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/trebronwayne/bluebird?style=flat-square)](https://github.com/trebronwayne/bluebird/releases/latest)
[![Build](https://github.com/trebronwayne/bluebird/actions/workflows/build-release.yml/badge.svg?branch=master)](https://github.com/trebronwayne/bluebird/actions/workflows/build-release.yml)

<br/>

<img src="docs/bluebird-showcase.webp" alt="Bluebird on a laptop and on a phone: a Windows 11 style desktop with a Calculator window, Settings, a taskbar, and the Quick Settings panel on the phone" width="900">

<br/>
<br/>

[![Get it on GitHub](https://img.shields.io/badge/GET_IT_ON-GitHub-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/trebronwayne/bluebird/releases/latest)
[![Get it on Uptodown](https://img.shields.io/badge/GET_IT_ON-Uptodown-1B7EE3?style=for-the-badge)](https://bluebird-desktop-pc-launcher.en.uptodown.com/android)
[![Get it on F-Droid](https://img.shields.io/badge/GET_IT_ON-F--Droid-1976D2?style=for-the-badge&logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.github.trebronwayne.bluebird)
[![Get it on IzzyOnDroid](https://img.shields.io/badge/GET_IT_ON-IzzyOnDroid-4F5BD5?style=for-the-badge)](https://apt.izzysoft.de/fdroid/index/apk/io.github.trebronwayne.bluebird)

<sub>F-Droid and IzzyOnDroid listings are pending review. Their links become active once the listings are published.</sub>

<br/>

[**Features**](FEATURES.md) &nbsp;·&nbsp; [**Privacy**](PRIVACY_POLICY.md) &nbsp;·&nbsp; [**Build from source**](BUILDING.md) &nbsp;·&nbsp; [**Changelog**](CHANGELOG.md)

</div>

---

## Overview

Bluebird is an open-source home screen launcher that presents an Android phone as a Windows 11 style desktop. It is a complete launcher, not a theme: every window, icon and menu is implemented from scratch in Jetpack Compose.

Desktop-style launchers are usually designed for tablets and landscape orientation, and they degrade on a phone held in portrait. Bluebird scales its icon grid, windows and typography to the real size and density of the device, so the layout remains usable one-handed on a standard phone.

## Screenshots

<div align="center">
<img src="docs/screenshot-desktop.webp" alt="Bluebird desktop in portrait" height="300">
&nbsp;
<img src="docs/screenshot-explorer.webp" alt="File Explorer" height="300">
&nbsp;
<img src="docs/screenshot-startmenu.webp" alt="Start menu" height="300">
</div>

<details>
<summary><b>Animated demo</b></summary>
<br/>
<div align="center">
<img src="docs/bluebird-demo.webp" alt="Bluebird running on a smartphone: Start menu, File Explorer, Program Manager, built-in apps, rotation between landscape and portrait" width="420" loading="lazy">
</div>
</details>

## Key features

| Area | Description |
|---|---|
| **Window management** | Floating, draggable and resizable windows, a taskbar that tracks running apps, a Start menu and system search. |
| **Built-in applications** | File Explorer on the real Android filesystem with a recycle bin, a terminal, a rich-text word processor (Notebook), a text editor, a media player, an image viewer and a web browser. |
| **BPK packages** | Install your own HTML, CSS and JavaScript applications as first-class desktop programs. |
| **Appearance** | Mica and Acrylic materials tinted by your wallpaper, live wallpapers, desktop effects, light and dark themes. |
| **Notifications** | Windows 11 style notification pop-ups (off by default) and an Action Center for Bluebird's own notifications. |
| **Localization** | 26 languages, some partially translated. |

The complete list is in [FEATURES.md](FEATURES.md).

## Privacy and security

- The F-Droid, IzzyOnDroid and GitHub edition has no advertising, analytics, telemetry or trackers, and no Google services.
- The Uptodown edition sends anonymous crash reports through Google Firebase by default (you can turn that off), and sends usage statistics and checks for updates **only if you turn those on**. See [EDITIONS.md](EDITIONS.md).
- The foss edition does not check for updates and makes no network request on its own.
- If the application crashes, the next launch shows a report window. Nothing is sent automatically; you decide whether to email the report to the developer.
- Source code under the Apache License 2.0, buildable without proprietary dependencies, accounts or signing keys.

Details are in [PRIVACY_POLICY.md](PRIVACY_POLICY.md). To report a vulnerability, see [SECURITY.md](SECURITY.md).

## Disclaimer

Bluebird is an independent, open-source project. It is not affiliated with, endorsed by or sponsored by Microsoft Corporation. Windows and Windows 11 are trademarks of Microsoft and are named only to describe the design that Bluebird takes inspiration from. Bluebird is an Android launcher, not an operating system, and it cannot run Windows programs. The software is provided without warranty under the Apache License 2.0. The same notice is shown in the app the first time it starts.

## Installation

**Requirements:** Android 8.0 (API 26) or newer.

1. Install Bluebird from one of the sources above.
2. Open it and complete the short setup.
3. When Android asks, set Bluebird as the default home app.

Updates are delivered by the source you installed from. The F-Droid build is signed by F-Droid, while the GitHub, Uptodown and IzzyOnDroid builds are signed by the developer. Android does not allow an app to be updated across different signatures, so choose one source and keep using it, or uninstall before switching.

## Build from source

```bash
git clone https://github.com/trebronwayne/bluebird.git
cd bluebird
./gradlew installDebug
```

No keystore or `google-services.json` is needed. See [BUILDING.md](BUILDING.md) for release builds, permissions and known limitations, and [FDROID.md](FDROID.md) for F-Droid and IzzyOnDroid packaging.

## Documentation

| Document | Contents |
|---|---|
| [FEATURES.md](FEATURES.md) | Full feature list |
| [ARCHITECTURE.md](ARCHITECTURE.md) | State management, data flow, technology stack, project structure |
| [BUILDING.md](BUILDING.md) | Build and run instructions, permissions, known limitations |
| [FDROID.md](FDROID.md) | F-Droid and IzzyOnDroid distribution |
| [CHANGELOG.md](CHANGELOG.md) | Release history |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Development setup, code style, pull request process |
| [PRIVACY_POLICY.md](PRIVACY_POLICY.md) | Data handling |
| [EDITIONS.md](EDITIONS.md) | The foss and Uptodown editions, and what the Uptodown edition can send |
| [TERMS_AND_CONDITIONS.md](TERMS_AND_CONDITIONS.md) | Terms of use |
| [SECURITY.md](SECURITY.md) | Reporting vulnerabilities |
| [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) | Community standards and how to report conduct problems |
| [ACCESSIBILITY.md](ACCESSIBILITY.md) | Accessibility commitment, supported environments, known limitations, reporting a barrier |
| [THIRD_PARTY_ASSETS.md](THIRD_PARTY_ASSETS.md) | Where the icons, wallpapers and fonts come from, and under what licence |

## Contributing

Contributions are welcome: testing on different devices, clear bug reports, documentation and code. Start with the [good first issues](https://github.com/trebronwayne/bluebird/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22) or read [CONTRIBUTING.md](CONTRIBUTING.md). A useful bug report includes the device model, Android version and steps to reproduce.

## Acknowledgements

Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Media3](https://developer.android.com/media/media3), [Coil](https://coil-kt.github.io/coil/), [Haze](https://github.com/chrisbanes/haze) and [Fluent UI System Icons](https://github.com/microsoft/fluentui-system-icons). The design language is inspired by Windows 11.

<a href="https://github.com/trebronwayne/bluebird/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=trebronwayne/bluebird" alt="Contributors" />
</a>

## Support

If Bluebird is useful to you, you can support its development on [Ko-fi](https://ko-fi.com/nobertlamn).

## License

Licensed under the Apache License 2.0. See [LICENSE](LICENSE).

## Contact

[Issues and feature requests](https://github.com/trebronwayne/bluebird/issues) · trebronwayne@gmail.com

<div align="center">

<br/>

Bluebird · [Back to top](#bluebird)

</div>
