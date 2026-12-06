# bpk_samples — the Bluebird Store catalog

This folder is the Store's shelf. The Bluebird Store app downloads **one file, `catalog.json`**, shows everything in it, and fetches a `.bpk` only when someone taps **Get**. Everything else here exists to produce that file.

```
bpk_samples/
├── catalog.json                  ← GENERATED. The only file the Store needs to browse.
├── categories.json               ← hand-written: the shelves (name, icon, colour, blurb)
├── README.md
├── apps/
│   └── <slug>/                   ← one folder per app; slug = last part of the app id
│       ├── <Name>.bpk            ← exactly one package (the real, installable file)
│       ├── listing.json          ← hand-written: how the app is presented
│       └── media/
│           ├── icon.png          ← generated (extracted from the .bpk)
│           ├── hero.webp         ← generated banner, 1600×560
│           ├── shot-1..5.webp    ← screenshots (desktop 1100×690, phone 400×820)
│           └── shots.json        ← captions + styles for the screenshots
└── _tools/                       ← scripts that make the generated files
    ├── shoot.mjs                 ← screenshots every app in 5 styles (Playwright)
    ├── make_media.py             ← WebP conversion, icon extraction, hero banners
    └── make_catalog.py           ← validates everything and writes catalog.json
```

## Why this structure

**One folder per app, not per category.** An app has one *home* but may belong on several shelves; if the folder were the category, changing a category would mean moving binaries and breaking URLs and git history. Here the folder is permanent (`apps/notepad/`) and the category is just data.

**Category is metadata, and it needs exactly one small file.** `categories.json` defines the shelves once (id, display name, icon, colour, one-line blurb). Each `listing.json` points at a category id. Empty categories simply do not appear in the Store, so you can define `education` or `developer` now and they show up the day the first app lands.

**Truth comes from three places, so nothing is typed twice:**

| Fact | Comes from |
|---|---|
| id, name, version, publisher, permissions | the `.bpk` itself (`manifest.json`) |
| size and SHA-256 | computed from the `.bpk` file |
| category, tags, summary, description, what's new, flags | `listing.json` |
| icon, banner, screenshots | `media/` |

The generator reads the package, so a listing can never advertise a different version or permission list than the package really has.

## `categories.json`

```json
{ "schema": 1, "categories": [
  { "id": "productivity", "name": "Productivity", "icon": "Work", "color": "#0067c0", "blurb": "Notes, tasks and everyday work" }
]}
```

`icon` must be one of: `Work`, `Build`, `SportsEsports`, `Brush`, `Analytics`, `Science`, `Code` (anything else shows the generic Apps icon).

## `listing.json`

| Field | Required | Notes |
|---|---|---|
| `schema` | yes | `1` |
| `category` | yes | an `id` from `categories.json` |
| `summary` | yes | one line, ≤ 90 characters, shown on cards |
| `description` | yes | a few sentences, plain text |
| `whatsNew` | no | shown for the current version |
| `tags` | no | 3–6 lowercase words. **These drive "Because you use…" and "More like this".** |
| `ageRating` | no | e.g. `"3+"` (default `3+`) |
| `heroColor` | no | `#RRGGBB`, background of the banner |
| `featured` | no | eligible for the front-page carousel (needs `media/hero.webp`) |
| `editorsChoice` | no | appears in "Editor's choice" |
| `released`, `updated` | yes | `YYYY-MM-DD`; freshness feeds "New & noteworthy" |
| `screenshots` | no | overrides `media/shots.json` if you want to hand-pick |

## Publishing an app, or a new version

1. Build the `.bpk` and put it in `apps/<slug>/`. **Bump `version` in its manifest** — the Store shows *Update* only when the catalog version is newer than the installed one.
2. Create or edit `apps/<slug>/listing.json`.
3. Screenshots: `node _tools/shoot.mjs --only <slug>` (seed data and the 5 styles are defined at the top of that script), then `python3 _tools/make_media.py <slug>`. Or drop your own WebP files in `media/` and list them in `shots.json`.
4. `python3 _tools/make_catalog.py` — validates, then writes `catalog.json`. Use `--check` in CI to fail a pull request instead of writing.
5. Commit the app folder **and** `catalog.json`.

Requirements for the tools: `pip install pillow matplotlib` and, for screenshots, `npm install playwright` (+ `npx playwright install chromium`).

### Screenshot guidance

| Style | Size | Why |
|---|---|---|
| `desktop-light`, `desktop-dark`, `desktop-feature` | 1100×690 | what the app looks like in a Bluebird window |
| `phone-light`, `phone-dark` | 400×820 | portrait use (shown narrower in the carousel) |

Use **3 to 8** images. Show a populated app, not an empty one. The generator warns when an app has fewer than three.

## What the Store checks before it installs anything

1. The catalog and every URL are **https** only; relative paths cannot contain `..` or escape this folder.
2. A downloaded package must match the catalog's **SHA-256** and **size**, or it is deleted and nothing is installed.
3. The package's own `manifest.json` must carry the **same app id** the catalog advertised.
4. Only then is Bluebird's normal installer opened, which still shows the publisher, version and capabilities and still asks for runtime permissions.

## How the Store personalises (all on the device)

The catalog is identical for everyone. The Store orders it locally from: interests you tick, apps you view / search for / install (scores that fade with a 3-week half-life), which Bluebird apps you have installed and how often you open them, how new each app is, an *Editor's choice* bonus, and a small daily variation seeded by a random local profile id so two people with no history still see different shelves. It keeps at most three apps of one category in the first six slots and injects one deliberate "something different" slot. Nothing about this is uploaded; turning personalisation off shows everyone the same neutral list.

## Hosting somewhere else

The Store's account panel has a **Store source** field. Point it at any https `catalog.json` that follows this schema (relative `package`/`icon`/`hero`/`url` paths are resolved against the catalog's own folder), for example a GitHub Pages site or your own server.
