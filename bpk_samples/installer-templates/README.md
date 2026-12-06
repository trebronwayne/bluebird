# Bluebird Installer Templates

Ready-made **custom installers** for Bluebird `.bpk` packages. Each one imitates a classic Windows installer; you copy a folder into your package's `installer/` directory and Bluebird shows it instead of the built-in install dialog.

Six templates: `win11-store`, `win11-flyout`, `installshield-xp`, `windows7`, `inno-classic`, `vista-wizard`.

<table>
<tr><td><a href="#1-win11-store"><img src="win11-store/preview.png" width="250" alt="win11-store"></a></td><td><b><a href="#1-win11-store"><code>win11-store</code></a></b><br>Windows 11 App Installer<br><sub>524 × 428 dp · light + dark</sub></td></tr>
<tr><td><a href="#2-win11-flyout"><img src="win11-flyout/preview.png" width="250" alt="win11-flyout"></a></td><td><b><a href="#2-win11-flyout"><code>win11-flyout</code></a></b><br>Windows 11 Flyout<br><sub>480 × 392 dp · light + dark</sub></td></tr>
<tr><td><a href="#3-installshield-xp"><img src="installshield-xp/preview.png" width="250" alt="installshield-xp"></a></td><td><b><a href="#3-installshield-xp"><code>installshield-xp</code></a></b><br>InstallShield Wizard (Windows XP)<br><sub>503 × 392 dp · light</sub></td></tr>
<tr><td><a href="#4-windows7"><img src="windows7/preview.png" width="250" alt="windows7"></a></td><td><b><a href="#4-windows7"><code>windows7</code></a></b><br>Windows 7 Task Dialog<br><sub>500 × 340 dp · light</sub></td></tr>
<tr><td><a href="#5-inno-classic"><img src="inno-classic/preview.png" width="250" alt="inno-classic"></a></td><td><b><a href="#5-inno-classic"><code>inno-classic</code></a></b><br>Inno Setup (classic)<br><sub>503 × 404 dp · light</sub></td></tr>
<tr><td><a href="#6-vista-wizard"><img src="vista-wizard/preview.png" width="250" alt="vista-wizard"></a></td><td><b><a href="#6-vista-wizard"><code>vista-wizard</code></a></b><br>Windows Vista Express / Custom<br><sub>520 × 396 dp · light</sub></td></tr>
</table>

Every template:

- is **three files** (`index.html`, `style.css`, `installer.js`) and needs no build step;
- runs in a **desktop browser** with a built-in mock host and sample app data, so you can design and screenshot it without a phone;
- works with the old (`install()` only) and the rich Bluebird installer bridge;
- has a **fixed window size** and **never scrolls**, so every page is laid out to fit.

---

## Quick start

1. **Pick a template** and copy its three files into your package:

   ```text
   MyApp/
   ├── manifest.json
   ├── app/…
   ├── icon/icon.png
   ├── installer/            ← copy index.html, style.css, installer.js here
   └── metadata/
       └── installer.json    ← the template's size (see its section below)
   ```

2. **Declare the window size** in `metadata/installer.json`, using the numbers from the template's section:

   ```json
   { "width": 524, "height": 428 }
   ```

   Bluebird opens the installer window at exactly this client size (plus its title bar), not resizable and not maximizable. On a screen smaller than that (a phone), the installer scales itself down so every page still fits.

3. **Preview** by opening `installer/index.html` in a desktop browser. Click through the pages; *Install* runs a short simulated install.

4. **Zip** the package folder to a `.bpk` and install it in Bluebird (see the BPK Developer Guide).

Bluebird fills in the real app name, publisher, version, icon, capabilities and install location. You only choose the look.

---

## What is in a template folder

```text
win11-store/
├── index.html        markup: one <section data-page="…"> per page
├── style.css         the look (already fixed-size, non-scrolling)
├── installer.js      the shared Installer SDK + this template's page flow
├── template.json     name, pages, design size, themes
├── preview.png       the first page (README thumbnail)
└── screenshots/      one image per page
```

`installer.js` is the **shared SDK followed by the template's page flow**. The only part that differs between templates is the `BBFlow.start({ … })` call (and a few small helpers) just below the SDK. The block at the very top adds default data for browser previews and the design size; inside Bluebird the host supplies the real values.

---

## Customising

### Markup hooks

Put these attributes in `index.html`; the SDK fills and wires them.

| Attribute | What it does |
|---|---|
| `data-page="id"` | A page. Only one is visible at a time. The ids come from `pages` in `BBFlow.start`. |
| `data-fill="name"` | Text from the app: `name`, `publisher`, `version`, `id`, `description`, `path`, `size`, `pkg`, `hash`. |
| `data-fill-icon` | An `<img>` that receives the app icon. |
| `data-perms="li"` | A list of the capabilities the app asks for. The value is the item tag. At most 4 are shown, then `+N more`. |
| `data-if-desc` | Hidden when the app has no description. |
| `data-opt="addToStart"` | A checkbox bound to an option: `addToStart`, `pinToTaskbar`, `createDesktopShortcut`. |
| `data-bind-path` | An `<input>` holding the install location; it is validated when *Install* is pressed. |
| `data-path-error` | Shows the message when the location is not valid. |
| `data-folders` | Container for the *Browse* list (at most 4 entries). `data-go="browse"` toggles it. |
| `data-go="…"` | An action: `next`, `back`, `install`, `retry`, `cancel`, `finish`, `browse`, or `page:<id>`. |
| `data-btn="back\|next\|cancel"` | Footer buttons configured per page by `footer` (below). |
| `data-progress` | The progress bar: sets the CSS variable `--p` (0%–100%). |
| `data-percent`, `data-label`, `data-elapsed` | `45%`, the stage text, and `mm:ss` elapsed. |
| `data-fill-error` | Receives the error text on the error page. |
| `data-express` | Radio inputs (Express / Custom style choices); changes call `onExpress`. |
| `data-autofocus` | Focused when its page opens. |

### Page flow

```javascript
BBFlow.start({
  pages: ["welcome", "options", "progress", "done", "error"],
  footer: { welcome: { next: "Next >", cancel: "Cancel" } },   // optional: labels and actions of data-btn buttons
  skip: function (page, direction) { /* return a page id to jump */ },
  onPage: function (id) { /* a page was shown */ },
  onProgress: function (fraction, state) { /* 0..1 */ },
  onExpress: function (mode) { /* a data-express input changed */ }
});
```

The SDK also exposes `window.BB` (`manifest()`, `info()`, `theme()`, `path()`, `options()`, `folders()`, `capLabel()`, `install()`, `finish()`, `cancel()`, `retry()`) for custom logic.

### Colours

Templates with a dark theme (see each template's section) follow the host theme through `data-theme` on `<html>`. To recolour a template that supports it, add this under the size line at the top of `installer.js`:

```javascript
window.__BRAND.accent = "#0067c0";   // buttons and toggles
window.__BRAND.tile   = "#e8f1fb";   // square behind the app icon
```

Templates with an accent colour: `win11-store`. The others keep their fixed period colours.

---

## Rules every installer follows

Keep these when you edit a template or make your own:

1. **Fixed size, no scrolling.** Every page must fit the declared `width` × `height` with the most content it can show. Never use `overflow: auto` or `scroll`. At most 4 capabilities (then `+N more`), 3 description lines, 4 folders in the Browse list.
2. **Anchor to the viewport.** `style.css` makes `html` fixed and `body` fill it. Do not replace that with a `height: 100%` chain; it can leave the installer drawn in a small box inside the window.
3. **Do not fake progress.** Bluebird paces the install (5 to 15 seconds) and sends `progress`, the stage text and the `done` / `error` phases. Draw what you receive; add no timers or delays.
4. **Measure your size** if you change a layout: for every page, find the smallest window height where nothing is clipped (Browse list open, 4 entries), add 14 dp, round up to a multiple of 4, then update `metadata/installer.json`, the size line in `installer.js` and `template.json`.

More detail is in the BPK Developer Guide (sections 4A, 6, 6A and Appendix A).

---

## The templates

### 1. `win11-store`

**Windows 11 App Installer** — Install / Cancel buttons, a capabilities list, a "Learn more" link and a security band.

| | |
|---|---|
| Client size | **524 × 428 dp** (the window adds the 34 dp title bar) |
| `metadata/installer.json` | `{ "width": 524, "height": 428 }` |
| Pages | `welcome` → `details` → `options` → `progress` → `done` (+ `error`) |
| Themes | light and dark (follows the host theme) |
| Accent colour | set `accent` / `tile` (see Customising) |

<table><tr>
<td align="center"><img src="win11-store/preview.png" width="300" alt="win11-store"><br><sub>light</sub></td>
<td align="center"><img src="win11-store/preview-dark.png" width="300" alt="win11-store dark"><br><sub>dark</sub></td>
</tr></table>

All pages:

<table>
<tr><td align="center"><img src="win11-store/screenshots/01-welcome.png" width="230" alt="win11-store - welcome"><br><sub><code>welcome</code></sub></td><td align="center"><img src="win11-store/screenshots/02-details.png" width="230" alt="win11-store - details"><br><sub><code>details</code></sub></td><td align="center"><img src="win11-store/screenshots/03-options.png" width="230" alt="win11-store - options"><br><sub><code>options</code></sub></td></tr>
<tr><td align="center"><img src="win11-store/screenshots/04-progress.png" width="230" alt="win11-store - progress"><br><sub><code>progress</code></sub></td><td align="center"><img src="win11-store/screenshots/05-done.png" width="230" alt="win11-store - done"><br><sub><code>done</code></sub></td><td align="center"><img src="win11-store/screenshots/06-error.png" width="230" alt="win11-store - error"><br><sub><code>error</code></sub></td></tr>
</table>

Files: [`index.html`](win11-store/index.html) · [`style.css`](win11-store/style.css) · [`installer.js`](win11-store/installer.js) · [`template.json`](win11-store/template.json)

### 2. `win11-flyout`

**Windows 11 Flyout** — A rounded Windows 11 flyout with a slim green progress bar.

| | |
|---|---|
| Client size | **480 × 392 dp** (the window adds the 34 dp title bar) |
| `metadata/installer.json` | `{ "width": 480, "height": 392 }` |
| Pages | `welcome` → `options` → `progress` → `done` (+ `error`) |
| Themes | light and dark (follows the host theme) |
| Accent colour | fixed, matches the period look |

<table><tr>
<td align="center"><img src="win11-flyout/preview.png" width="300" alt="win11-flyout"><br><sub>light</sub></td>
<td align="center"><img src="win11-flyout/preview-dark.png" width="300" alt="win11-flyout dark"><br><sub>dark</sub></td>
</tr></table>

All pages:

<table>
<tr><td align="center"><img src="win11-flyout/screenshots/01-welcome.png" width="230" alt="win11-flyout - welcome"><br><sub><code>welcome</code></sub></td><td align="center"><img src="win11-flyout/screenshots/02-options.png" width="230" alt="win11-flyout - options"><br><sub><code>options</code></sub></td><td align="center"><img src="win11-flyout/screenshots/03-progress.png" width="230" alt="win11-flyout - progress"><br><sub><code>progress</code></sub></td></tr>
<tr><td align="center"><img src="win11-flyout/screenshots/04-done.png" width="230" alt="win11-flyout - done"><br><sub><code>done</code></sub></td><td align="center"><img src="win11-flyout/screenshots/05-error.png" width="230" alt="win11-flyout - error"><br><sub><code>error</code></sub></td></tr>
</table>

Files: [`index.html`](win11-flyout/index.html) · [`style.css`](win11-flyout/style.css) · [`installer.js`](win11-flyout/installer.js) · [`template.json`](win11-flyout/template.json)

### 3. `installshield-xp`

**InstallShield Wizard (Windows XP)** — The classic XP wizard with a segmented green progress bar.

| | |
|---|---|
| Client size | **503 × 392 dp** (the window adds the 34 dp title bar) |
| `metadata/installer.json` | `{ "width": 503, "height": 392 }` |
| Pages | `welcome` → `options` → `progress` → `done` (+ `error`) |
| Themes | light only |
| Accent colour | fixed, matches the period look |

<table><tr>
<td align="center"><img src="installshield-xp/preview.png" width="420" alt="installshield-xp"><br><sub>light</sub></td>
</tr></table>

All pages:

<table>
<tr><td align="center"><img src="installshield-xp/screenshots/01-welcome.png" width="230" alt="installshield-xp - welcome"><br><sub><code>welcome</code></sub></td><td align="center"><img src="installshield-xp/screenshots/02-options.png" width="230" alt="installshield-xp - options"><br><sub><code>options</code></sub></td><td align="center"><img src="installshield-xp/screenshots/03-progress.png" width="230" alt="installshield-xp - progress"><br><sub><code>progress</code></sub></td></tr>
<tr><td align="center"><img src="installshield-xp/screenshots/04-done.png" width="230" alt="installshield-xp - done"><br><sub><code>done</code></sub></td><td align="center"><img src="installshield-xp/screenshots/05-error.png" width="230" alt="installshield-xp - error"><br><sub><code>error</code></sub></td></tr>
</table>

Files: [`index.html`](installshield-xp/index.html) · [`style.css`](installshield-xp/style.css) · [`installer.js`](installshield-xp/installer.js) · [`template.json`](installshield-xp/template.json)

### 4. `windows7`

**Windows 7 Task Dialog** — A Windows 7 task dialog with the glossy green progress bar.

| | |
|---|---|
| Client size | **500 × 340 dp** (the window adds the 34 dp title bar) |
| `metadata/installer.json` | `{ "width": 500, "height": 340 }` |
| Pages | `welcome` → `options` → `progress` → `done` (+ `error`) |
| Themes | light only |
| Accent colour | fixed, matches the period look |

<table><tr>
<td align="center"><img src="windows7/preview.png" width="420" alt="windows7"><br><sub>light</sub></td>
</tr></table>

All pages:

<table>
<tr><td align="center"><img src="windows7/screenshots/01-welcome.png" width="230" alt="windows7 - welcome"><br><sub><code>welcome</code></sub></td><td align="center"><img src="windows7/screenshots/02-options.png" width="230" alt="windows7 - options"><br><sub><code>options</code></sub></td><td align="center"><img src="windows7/screenshots/03-progress.png" width="230" alt="windows7 - progress"><br><sub><code>progress</code></sub></td></tr>
<tr><td align="center"><img src="windows7/screenshots/04-done.png" width="230" alt="windows7 - done"><br><sub><code>done</code></sub></td><td align="center"><img src="windows7/screenshots/05-error.png" width="230" alt="windows7 - error"><br><sub><code>error</code></sub></td></tr>
</table>

Files: [`index.html`](windows7/index.html) · [`style.css`](windows7/style.css) · [`installer.js`](windows7/installer.js) · [`template.json`](windows7/template.json)

### 5. `inno-classic`

**Inno Setup (classic)** — Welcome, location, tasks, a Ready to Install memo and progress.

| | |
|---|---|
| Client size | **503 × 404 dp** (the window adds the 34 dp title bar) |
| `metadata/installer.json` | `{ "width": 503, "height": 404 }` |
| Pages | `welcome` → `location` → `tasks` → `ready` → `progress` → `done` (+ `error`) |
| Themes | light only |
| Accent colour | fixed, matches the period look |

<table><tr>
<td align="center"><img src="inno-classic/preview.png" width="420" alt="inno-classic"><br><sub>light</sub></td>
</tr></table>

All pages:

<table>
<tr><td align="center"><img src="inno-classic/screenshots/01-welcome.png" width="230" alt="inno-classic - welcome"><br><sub><code>welcome</code></sub></td><td align="center"><img src="inno-classic/screenshots/02-location.png" width="230" alt="inno-classic - location"><br><sub><code>location</code></sub></td><td align="center"><img src="inno-classic/screenshots/03-tasks.png" width="230" alt="inno-classic - tasks"><br><sub><code>tasks</code></sub></td></tr>
<tr><td align="center"><img src="inno-classic/screenshots/04-ready.png" width="230" alt="inno-classic - ready"><br><sub><code>ready</code></sub></td><td align="center"><img src="inno-classic/screenshots/05-progress.png" width="230" alt="inno-classic - progress"><br><sub><code>progress</code></sub></td><td align="center"><img src="inno-classic/screenshots/06-done.png" width="230" alt="inno-classic - done"><br><sub><code>done</code></sub></td></tr>
<tr><td align="center"><img src="inno-classic/screenshots/07-error.png" width="230" alt="inno-classic - error"><br><sub><code>error</code></sub></td></tr>
</table>

Files: [`index.html`](inno-classic/index.html) · [`style.css`](inno-classic/style.css) · [`installer.js`](inno-classic/installer.js) · [`template.json`](inno-classic/template.json)

### 6. `vista-wizard`

**Windows Vista Express / Custom** — An Express or Custom choice and a WiX-style Completing page.

| | |
|---|---|
| Client size | **520 × 396 dp** (the window adds the 34 dp title bar) |
| `metadata/installer.json` | `{ "width": 520, "height": 396 }` |
| Pages | `welcome` → `custom` → `progress` → `done` (+ `error`) |
| Themes | light only |
| Accent colour | fixed, matches the period look |

<table><tr>
<td align="center"><img src="vista-wizard/preview.png" width="420" alt="vista-wizard"><br><sub>light</sub></td>
</tr></table>

All pages:

<table>
<tr><td align="center"><img src="vista-wizard/screenshots/01-welcome.png" width="230" alt="vista-wizard - welcome"><br><sub><code>welcome</code></sub></td><td align="center"><img src="vista-wizard/screenshots/02-custom.png" width="230" alt="vista-wizard - custom"><br><sub><code>custom</code></sub></td><td align="center"><img src="vista-wizard/screenshots/03-progress.png" width="230" alt="vista-wizard - progress"><br><sub><code>progress</code></sub></td></tr>
<tr><td align="center"><img src="vista-wizard/screenshots/04-done.png" width="230" alt="vista-wizard - done"><br><sub><code>done</code></sub></td><td align="center"><img src="vista-wizard/screenshots/05-error.png" width="230" alt="vista-wizard - error"><br><sub><code>error</code></sub></td></tr>
</table>

Files: [`index.html`](vista-wizard/index.html) · [`style.css`](vista-wizard/style.css) · [`installer.js`](vista-wizard/installer.js) · [`template.json`](vista-wizard/template.json)

---

## Testing a template

- [ ] Opens in a desktop browser without console errors.
- [ ] Every page is visible without clipping, at the declared size.
- [ ] The Browse list (if there is one) fits with 4 entries.
- [ ] A long app name, a long description and 5+ capabilities still fit.
- [ ] Looks right when the window is smaller than the design (the installer scales down).
- [ ] No timers, delays or fake progress in your own code.
- [ ] In Bluebird: the installer fills its window with no empty band, and the maximize button is dimmed.

## Notes

The templates are visual homages to well-known installers. Windows, Windows 11, Windows Vista, Windows 7 and Windows XP are trademarks of Microsoft Corporation; InstallShield is a trademark of Flexera; Inno Setup is the name of an independent project. This repository is not affiliated with or endorsed by any of them, and the names are used only to describe the look each template imitates.
