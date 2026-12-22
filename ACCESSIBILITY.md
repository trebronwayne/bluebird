# Accessibility statement

Bluebird should be usable by as many people as possible. This page explains what we are committed to, what is supported today, what is known not to work well yet, and how to tell us about a barrier.

_Last reviewed: 21 December 2026._

## Our commitment

- Treat accessibility problems as bugs, not as feature requests.
- Check new screens and controls for a text label, a readable contrast and a touch target of a usable size before they are merged.
- Keep working through the known limitations below, starting with the ones that stop people from using core features.
- Answer accessibility reports personally, and credit people in the release notes when they agree.

Bluebird is a solo-maintained open-source project. No formal audit against WCAG, EN 301 549 or Android's accessibility guidelines has been done yet, so please read this statement as an honest status report, not as a claim of conformance.

## Supported environments

| | |
|---|---|
| Operating system | Android 8.0 (API 26) and newer |
| Devices | Phones and tablets, in portrait and landscape |
| Input | Touch. An external keyboard works for text fields and the built-in apps that take typed input |
| Assistive technology | TalkBack is the intended screen reader. It has been tried only lightly (see the limitations below). Other tools, such as Switch Access and Voice Access, have not been tested |

## What helps today

- **Light and dark mode.** Settings → Personalization → Colors → *Choose your mode*. It follows the system by default, or you can force Light or Dark.
- **Display size.** Settings → Accessibility → *Display size* sets how large everything is drawn: Compact (the default), Comfortable, Large, or System size, which uses your phone's own size with no scaling. Larger options make text and buttons bigger and easier to tap, at the cost of fitting less on screen. Nothing is ever drawn smaller than 60% of the phone's own size.
- **Text size.** Settings → Accessibility → *Text size*.
- **Transparency effects.** Settings → Accessibility lets you turn off the blur and transparency effects, which gives plainer, higher-contrast surfaces.
- **System settings.** Bluebird is built with Jetpack Compose, which passes semantic information to Android's accessibility services. Many icon buttons carry a text label, but not all of them yet.
- **Plain-language notices.** The first-run disclaimer and the crash window are plain text with large buttons. The crash window and the feedback page let you contact the developer by email, with no account.
- **No time limits, flashing content or sounds that are required to use the launcher.** Notification pop-ups are off by default and can be turned on in Settings → System → Notifications.

## Known limitations

We would rather list these than hide them.

- **Screen reader.** Some icons and custom-drawn controls, such as parts of the window title bar, desktop icons and the resize and snap handles, have no label or have a label that is not helpful. Some actions, such as moving and resizing windows and dragging icons, need touch gestures, and there is not yet an equivalent that a screen reader user can trigger with a single tap.
- **Focus order and keyboard.** Keyboard and D-pad focus order has not been designed or tested for the desktop, taskbar and windows. Keyboard shortcuts are limited.
- **Touch targets.** Some window controls, taskbar items and Settings rows are smaller than Android's recommended 48 dp, because they copy the compact size of the Windows 11 desktop. The default Compact display size makes this worse by drawing everything about 30% smaller than the phone's own size on a typical phone. Choose **Large** or **System size** in Display size for bigger targets.
- **Text size.** The text size setting does not reach every built-in app, and large sizes can make some windows scroll or clip.
- **Contrast.** Translucent surfaces over a busy wallpaper can lower text contrast. Turning transparency effects off improves this. Some secondary text and disabled controls may fall below the WCAG 2.2 AA ratio of 4.5:1.
- **Motion.** Windows animate when they open, close, minimise and snap. Bluebird does not yet have its own reduced-motion switch that is guaranteed to stop every animation.
- **Translations.** The app is available in 26 languages, but some screens are only partly translated, and the crash window and some new text are English only.
- **Web content.** Pages in the built-in browser and in web apps are outside our control. Their accessibility depends on the site, and the browser pane may not expose every page feature to a screen reader.
- **Orientation.** Bluebird supports both orientations, but the desktop is designed for a wide layout, and the portrait layout is more cramped.

## How to report a barrier

Please tell us even if you are unsure it counts. You do not have to share any details about your disability.

- **GitHub:** open an [accessibility barrier issue](https://github.com/trebronwayne/bluebird/issues/new?template=accessibility_barrier.yml).
- **Email:** trebronwayne@gmail.com with the subject `Accessibility - Bluebird`.

It helps if you include what you were trying to do, what stopped you, your assistive technology and its settings, the Bluebird version, and your device and Android version. We will reply within **7 days**, say whether we can fix it, and tell you roughly when.

## Contributing accessibility fixes

Fixes are very welcome. Good first changes include adding a `contentDescription` or a semantic role to a control, enlarging a touch target without changing the layout, and raising text contrast. See [CONTRIBUTING.md](CONTRIBUTING.md); the pull request checklist asks whether new controls have an accessibility label.

## Standards we use as a guide

- [Android accessibility guidelines](https://developer.android.com/guide/topics/ui/accessibility)
- [WCAG 2.2](https://www.w3.org/TR/WCAG22/), level AA, as a target for contrast, text and target size
