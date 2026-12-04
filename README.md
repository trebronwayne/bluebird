# Bluebird BPK Samples

Twelve Windows 11–styled **React** apps, packaged as ready-to-install `.bpk` files, plus six reusable **installer templates**.

```bash
npm install
npm run build        # -> dist/*.bpk and dist/catalog.json (SHA-256 for every package)
npm test             # 60+ automated checks (needs Chromium; set CHROME_BIN if Playwright can't find it)
```

Copy any file from `dist/` to your phone and open it in Bluebird.

## Apps

| App | Installer template | Permissions |
|---|---|---|
| Notepad | `win11-store` | `app_storage` |
| Calculator | `win11-flyout` | – |
| To Do | `installshield-xp` | `app_storage` |
| Clock | `windows7` | `app_storage` |
| Paint | `inno-classic` | `app_storage` |
| Sticky Notes | `vista-wizard` | `app_storage` |
| Minesweeper | `win11-store` | `app_storage` |
| 2048 | `win11-flyout` | `app_storage` |
| Markdown Pad | `installshield-xp` | `app_storage` |
| Converter | `windows7` | – |
| Wallet | `inno-classic` | `app_storage` |
| Boards | `vista-wizard` | `app_storage` |

All apps work offline, follow the system light/dark theme (with a theme button in each header), adapt from phone portrait to desktop windows, and keep working if the user taps **Don't allow** on a permission prompt (data then stays in `localStorage`).

## Add your own app

1. `apps/<slug>/app.jsx`, `app.css`, `meta.json` (`slug`, `name`, `description`, `color`, `template`, `permissions`).
2. Import the shared layer: `import { mount, usePersist, AppHeader, ... } from "../../shared/lib.jsx"`.
3. `python3 tools/make-icons.py` (or drop your own 256×256 `icon.png` in the app folder).
4. `npm run build`.

## Installer templates

`installer-templates/<name>/{index.html,style.css,installer.js}` + the shared `_sdk/sdk.js`. Pick one with `"template"` in `meta.json`. Optional in `meta.json`: `installerAccent`, `tile`, `titleBar` (draws the XP title bar).

Open `build/<slug>/installer/index.html` directly in a desktop browser to preview a template: with no Bluebird host present, the SDK installs a mock that plays the whole flow.

## Runtime rules this project follows

* One **classic** script bundle (`format: iife`); Bluebird's runtime cannot load `file://` ES modules.
* JavaScript stays in an external file; no inline scripts.
* No descendant-plus-pseudo CSS selectors (`.a :hover`); `build.mjs` fails if one appears.
