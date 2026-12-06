"""Builds bpk_samples/catalog.json — the single index the Bluebird Store downloads.

  python3 _tools/make_catalog.py          write catalog.json
  python3 _tools/make_catalog.py --check  validate only (exit 1 on any problem; use in CI)

Truth comes from three places: the .bpk itself (id, name, version, publisher, permissions, size, SHA-256),
apps/<slug>/listing.json (category, tags, text, flags) and apps/<slug>/media/ (icon, hero, screenshots).
"""
import json, os, sys, glob, re, zipfile, hashlib, datetime

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
KNOWN_PERMS = {"logs", "app_storage", "internet", "media_picker", "file_picker", "video_playback", "audio_playback", "brightness_control"}
errors, warnings = [], []
def err(slug, msg): errors.append(f"{slug}: {msg}")
def warn(slug, msg): warnings.append(f"{slug}: {msg}")
def rel(*p): return "/".join(p)

def main():
    check = "--check" in sys.argv
    cats = json.load(open(os.path.join(ROOT, "categories.json"), encoding="utf-8"))["categories"]
    cat_ids = {c["id"] for c in cats}
    apps, seen_ids = [], set()
    for d in sorted(glob.glob(os.path.join(ROOT, "apps", "*"))):
        slug = os.path.basename(d)
        bpks = [f for f in os.listdir(d) if f.endswith(".bpk")]
        if len(bpks) != 1: err(slug, f"expected exactly one .bpk, found {len(bpks)}"); continue
        path = os.path.join(d, bpks[0]); data = open(path, "rb").read()
        try: z = zipfile.ZipFile(path); m = json.loads(z.read("manifest.json"))
        except Exception as e: err(slug, f"cannot read manifest.json: {e}"); continue
        for k in ("id", "name", "version", "publisher"):
            if not str(m.get(k, "")).strip(): err(slug, f"manifest missing {k}")
        if not re.fullmatch(r"[A-Za-z0-9._-]{2,128}", m.get("id", "")): err(slug, "manifest id has invalid characters")
        if m.get("id") in seen_ids: err(slug, "duplicate app id " + str(m.get("id")))
        seen_ids.add(m.get("id"))
        if len(data) > 100 * 1024 * 1024: err(slug, "package larger than Bluebird's 100 MB limit")
        perms = m.get("permissions", [])
        for p in perms:
            if p not in KNOWN_PERMS: err(slug, f"unknown permission {p}")
        try: L = json.load(open(os.path.join(d, "listing.json"), encoding="utf-8"))
        except Exception as e: err(slug, f"listing.json: {e}"); continue
        if L.get("category") not in cat_ids: err(slug, f"unknown category {L.get('category')!r} (see categories.json)")
        for k in ("summary", "description"):
            if not L.get(k, "").strip(): err(slug, f"listing.json missing {k}")
        if len(L.get("summary", "")) > 90: warn(slug, "summary is long (>90 chars); it is shown on cards")
        for k in ("released", "updated"):
            try: datetime.date.fromisoformat(L.get(k, ""))
            except Exception: err(slug, f"listing.json {k} must be YYYY-MM-DD")
        media = os.path.join(d, "media")
        shots = []
        try: shots = json.load(open(os.path.join(media, "shots.json"), encoding="utf-8"))
        except Exception: warn(slug, "no media/shots.json")
        shots = L.get("screenshots", shots)
        for s in shots:
            if not os.path.isfile(os.path.join(d, s["file"])): err(slug, f"screenshot missing: {s['file']}")
        if len(shots) < 3: warn(slug, f"only {len(shots)} screenshots (3+ recommended)")
        for need in ("icon.png", "hero.webp"):
            if not os.path.isfile(os.path.join(media, need)): err(slug, f"media/{need} missing")
        base = rel("apps", slug)
        apps.append({
            "id": m.get("id"), "slug": slug, "name": m.get("name"), "publisher": m.get("publisher"), "version": m.get("version"),
            "summary": L.get("summary", ""), "description": L.get("description", ""), "whatsNew": L.get("whatsNew", ""),
            "category": L.get("category"), "tags": L.get("tags", []), "permissions": perms, "ageRating": L.get("ageRating", "3+"),
            "featured": bool(L.get("featured", False)), "editorsChoice": bool(L.get("editorsChoice", False)),
            "released": L.get("released"), "updated": L.get("updated"), "heroColor": L.get("heroColor", "#0067c0"),
            "icon": rel(base, "media/icon.png"), "hero": rel(base, "media/hero.webp"),
            "screenshots": [{"url": rel(base, s["file"]), "caption": s.get("caption", ""), "style": s.get("style", "")} for s in shots],
            "package": rel(base, bpks[0]), "sizeBytes": len(data), "sha256": hashlib.sha256(data).hexdigest(),
        })
    used = {a["category"] for a in apps}
    out = {"schema": 1, "generated": datetime.date.today().isoformat(), "categories": cats, "apps": apps}
    for w in warnings: print("warning:", w)
    for e in errors: print("ERROR:  ", e)
    print(f"{len(apps)} apps, {len(used)} categories in use, {sum(len(a['screenshots']) for a in apps)} screenshots, "
          f"{sum(a['sizeBytes'] for a in apps)//1024} KB of packages")
    if errors: sys.exit(1)
    if not check:
        with open(os.path.join(ROOT, "catalog.json"), "w", encoding="utf-8") as f: json.dump(out, f, indent=2, ensure_ascii=False); f.write("\n")
        print("wrote catalog.json", os.path.getsize(os.path.join(ROOT, "catalog.json")), "bytes")
main()
