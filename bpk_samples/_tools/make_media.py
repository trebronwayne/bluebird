"""Converts raw screenshots to WebP, extracts each app's icon, and renders a store hero banner.
   Run from bpk_samples/ after shoot.mjs:   python3 _tools/make_media.py [slug]"""
import json, os, sys, glob, shutil, zipfile, textwrap
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import matplotlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
FB = os.path.join(matplotlib.get_data_path(), "fonts/ttf/DejaVuSans-Bold.ttf")
FR = os.path.join(matplotlib.get_data_path(), "fonts/ttf/DejaVuSans.ttf")
def hexrgb(h): h = h.lstrip("#"); return tuple(int(h[i:i+2], 16) for i in (0, 2, 4))
def mix(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def hero(slug, d, listing, icon, shot):
    W, H = 1600, 560
    base = hexrgb(listing.get("heroColor", "#0067c0"))
    img = Image.new("RGB", (W, H)); px = ImageDraw.Draw(img)
    left, right = mix(base, (0, 0, 0), .42), mix(base, (255, 255, 255), .12)
    for x in range(W): px.line([(x, 0), (x, H)], fill=mix(left, right, x / W))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0)); g = ImageDraw.Draw(glow)
    g.ellipse([W * .45, -H * .6, W * 1.15, H * .9], fill=(255, 255, 255, 38)); g.ellipse([-W * .1, H * .4, W * .3, H * 1.4], fill=(255, 255, 255, 22))
    img = Image.alpha_composite(img.convert("RGBA"), glow.filter(ImageFilter.GaussianBlur(60)))
    # window screenshot on the right, bleeding off the bottom edge
    sh = Image.open(shot).convert("RGBA"); sw = 760; sh = sh.resize((sw, int(sh.height * sw / sh.width)), Image.LANCZOS)
    mask = Image.new("L", sh.size, 0); ImageDraw.Draw(mask).rounded_rectangle([0, 0, sh.width - 1, sh.height - 1], radius=18, fill=255)
    pos = (W - sw - 90, 110)
    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0)); ImageDraw.Draw(shadow).rounded_rectangle([pos[0], pos[1] + 18, pos[0] + sw, pos[1] + sh.height + 18], radius=18, fill=(0, 0, 0, 150))
    img = Image.alpha_composite(img, shadow.filter(ImageFilter.GaussianBlur(26)))
    img.paste(sh, pos, mask)
    dr = ImageDraw.Draw(img)
    # icon, title, summary, pills
    ic = Image.open(icon).convert("RGBA").resize((150, 150), Image.LANCZOS)
    sh2 = Image.new("RGBA", (W, H), (0, 0, 0, 0)); ImageDraw.Draw(sh2).rounded_rectangle([90, 118, 240, 268], radius=34, fill=(0, 0, 0, 120))
    img = Image.alpha_composite(img, sh2.filter(ImageFilter.GaussianBlur(14))); img.alpha_composite(ic, (90, 100)); dr = ImageDraw.Draw(img)
    name = listing["_name"]; size = 76
    while size > 36 and dr.textlength(name, font=ImageFont.truetype(FB, size)) > 640: size -= 2   # never run under the screenshot
    dr.text((90, 296), name, font=ImageFont.truetype(FB, size), fill="white")
    fs = ImageFont.truetype(FR, 29); y = 392
    for line in textwrap.wrap(listing["summary"], 36)[:2]: dr.text((92, y), line, font=fs, fill=(255, 255, 255, 225)); y += 40
    fp = ImageFont.truetype(FB, 22); x = 92; y = 486
    pills = Image.new("RGBA", (W, H), (0, 0, 0, 0)); pd = ImageDraw.Draw(pills); spots = []
    for label in (listing["_category"], "Free"):
        w = int(dr.textlength(label, font=fp) + 40)
        pd.rounded_rectangle([x, y, x + w, y + 44], radius=22, fill=(255, 255, 255, 54), outline=(255, 255, 255, 150), width=2)
        spots.append((x + 20, y + 8, label)); x += w + 14
    img = Image.alpha_composite(img, pills); dr = ImageDraw.Draw(img)   # blend the translucent pills, THEN draw their text
    for (tx, ty, label) in spots: dr.text((tx, ty), label, font=fp, fill="white")
    return img.convert("RGB")

def main():
    only = sys.argv[1] if len(sys.argv) > 1 else None
    cats = {c["id"]: c["name"] for c in json.load(open(os.path.join(ROOT, "categories.json")))["categories"]}
    for d in sorted(glob.glob(os.path.join(ROOT, "apps", "*"))):
        slug = os.path.basename(d)
        if only and slug != only: continue
        media = os.path.join(d, "media"); raw = os.path.join(media, "_raw")
        bpk = next(f for f in os.listdir(d) if f.endswith(".bpk"))
        z = zipfile.ZipFile(os.path.join(d, bpk)); manifest = json.loads(z.read("manifest.json"))
        with open(os.path.join(media, "icon.png"), "wb") as f: f.write(z.read(manifest["icon"]))
        for p in sorted(glob.glob(os.path.join(raw, "shot-*.png"))):
            Image.open(p).convert("RGB").save(os.path.join(media, os.path.basename(p)[:-4] + ".webp"), "WEBP", quality=82, method=6)
        listing = json.load(open(os.path.join(d, "listing.json"))); listing["_name"] = manifest["name"]; listing["_category"] = cats.get(listing["category"], listing["category"])
        hero(slug, d, listing, os.path.join(media, "icon.png"), os.path.join(media, "shot-1.webp")).save(os.path.join(media, "hero.webp"), "WEBP", quality=86, method=6)
        shutil.rmtree(raw, ignore_errors=True); print("media", slug, sorted(os.listdir(media)))
main()
