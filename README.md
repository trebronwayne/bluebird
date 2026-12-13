<div align="center">

# Bluebird

### A full Windows 11 desktop experience — on Android.

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-brightgreen?style=flat-square&logo=android)](https://android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square&logo=kotlin)](https://kotlinlang.org)
[![License](https://img.shields.io/badge/License-Apache--2.0-blue?style=flat-square)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/trebronwayne/bluebird?style=flat-square)](https://github.com/trebronwayne/bluebird/releases/latest)
[![Build Signed Release APK](https://github.com/trebronwayne/bluebird/actions/workflows/build-release.yml/badge.svg?branch=master)](https://github.com/trebronwayne/bluebird/actions/workflows/build-release.yml)

<br/>

<!-- One portrait shot + two landscape shots: a table keeps every image at its real proportions. -->
<table>
  <tr>
    <td rowspan="2" width="34%" align="center" valign="middle">
      <img src="screenshots/desktop.png" alt="Bluebird desktop in portrait" width="100%"><br/>
      <sub><b>Desktop</b></sub>
    </td>
    <td width="66%" align="center">
      <img src="screenshots/startmenu.png" alt="Bluebird Start menu" width="100%"><br/>
      <sub><b>Start menu</b></sub>
    </td>
  </tr>
  <tr>
    <td width="66%" align="center">
      <img src="screenshots/explorer.png" alt="Bluebird File Explorer window" width="100%"><br/>
      <sub><b>File Explorer</b></sub>
    </td>
  </tr>
</table>

<br/>

[**Download**](https://github.com/trebronwayne/bluebird/releases/latest) &nbsp;·&nbsp; [**Features**](FEATURES.md) &nbsp;·&nbsp; [**Build it**](BUILDING.md) &nbsp;·&nbsp; [**Changelog**](CHANGELOG.md)

</div>

---

Bluebird turns your phone into a Windows 11 desktop — a real home screen launcher, not a themed wallpaper. Every window, icon, and menu is built from scratch in Jetpack Compose: floating windows you can drag and stack, a real file system underneath, a taskbar that tracks what's actually running, and Mica/Acrylic materials tinted by your own wallpaper.

Most desktop-style launchers are designed for landscape or tablets and fall apart the moment someone opens them one-handed in portrait — which is how most people actually hold their phone. Bluebird's icon grid, windows, and text scale to the device's real size and density, so it looks intentional on any screen.

**Highlights:**

- Floating, draggable, resizable windows with a real taskbar and Start Menu
- A genuine file explorer, terminal, and rich-text word processor (Word Impress)
- A built-in BPK manager for installing custom HTML/CSS/JS web apps as first-class desktop programs
- Live wallpapers, desktop particle effects, and wallpaper-driven Mica/Acrylic theming
- Windows 11 style taskbar with running-app indicators, Start menu, search and widgets

See **[FEATURES.md](FEATURES.md)** for the full list.

---

## Get Started

**Want to try Bluebird?** [Download the latest APK](https://github.com/trebronwayne/bluebird/releases/latest) and install it on an Android 8.0+ device. Bluebird is a home-screen launcher; Android will ask you to set it as your default launcher.

To build from source instead:

```bash
git clone https://github.com/trebronwayne/bluebird.git
cd bluebird
./gradlew installDebug
```

Full build/signing instructions, permissions, and known limitations: **[BUILDING.md](BUILDING.md)**.

---

## Documentation

| | |
|---|---|
| **[FEATURES.md](FEATURES.md)** | Full feature list, section by section |
| **[ARCHITECTURE.md](ARCHITECTURE.md)** | State management, data flow, tech stack, project structure |
| **[BUILDING.md](BUILDING.md)** | Build/run instructions, permissions, known limitations |
| **[CHANGELOG.md](CHANGELOG.md)** | Release history |
| **[CONTRIBUTING.md](CONTRIBUTING.md)** | Dev setup, code style, PR process |
| **[SECURITY.md](SECURITY.md)** | Reporting vulnerabilities |

---

## Contributing

Contributions are welcome, including testing on different Android devices, clear bug reports, documentation, and code. **[Browse good first issues](https://github.com/trebronwayne/bluebird/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22)** or read **[CONTRIBUTING.md](CONTRIBUTING.md)** to get started. Bug reports are most useful with your device model, Android version, and steps to reproduce.

## Credits

Built with [Jetpack Compose](https://developer.android.com/jetpack/compose), [Media3](https://developer.android.com/media/media3), [Coil](https://coil-kt.github.io/coil/), [Haze](https://github.com/chrisbanes/haze), and [Fluent UI System Icons](https://github.com/microsoft/fluentui-system-icons). Design language inspired by [Windows 11](https://www.microsoft.com/en-us/windows/windows-11).

<a href="https://github.com/trebronwayne/bluebird/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=trebronwayne/bluebird" />
</a>

## License

Apache License 2.0 — see [LICENSE](LICENSE).

## Contact

[Report a bug or request a feature](https://github.com/trebronwayne/bluebird/issues) · trebronwayne@gmail.com

<div align="center">

<br/>

Bluebird · [Back to top](#bluebird)

</div>
