"""Makes the golden food textures from the real vanilla textures.

It downloads the Minecraft 1.21.11 client jar from Mojang (only in GitHub Actions),
reads each food's vanilla texture and turns it into polished gold: same pixel
shapes and outline as vanilla, so it looks like it belongs in the game, with a gold
colour ramp, light from the top-left (like vanilla items), and a couple of shine
pixels. Bowls and glass bottles keep their vanilla look; only the food is gilded.

Usage:  python3 tools/make_textures.py [path/to/client.jar]
"""
import io
import json
import os
import sys
import urllib.request
import zipfile

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from foods import FOODS, CONTAINER  # noqa: E402

VERSION = "1.21.11"
OUT = "src/main/resources/assets/goldenfeast/textures/item"
ICON = "src/main/resources/assets/goldenfeast/icon.png"

# gold colour ramp, dark -> bright (matched to the vanilla gold ingot / golden apple feel)
RAMP = [
    (0.00, (66, 32, 4)),
    (0.18, (128, 70, 8)),
    (0.38, (192, 126, 16)),
    (0.58, (234, 180, 32)),
    (0.78, (251, 221, 82)),
    (0.92, (255, 243, 160)),
    (1.00, (255, 254, 220)),
]
SHINE = (255, 255, 236)


def fetch_jar():
    def get(url):
        with urllib.request.urlopen(url, timeout=60) as r:
            return r.read()

    manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    entry = next(v for v in manifest["versions"] if v["id"] == VERSION)
    version = json.loads(get(entry["url"]))
    print("downloading client jar", VERSION)
    return get(version["downloads"]["client"]["url"])


def ramp(t):
    t = min(1.0, max(0.0, t))
    for (t0, c0), (t1, c1) in zip(RAMP, RAMP[1:]):
        if t <= t1:
            k = (t - t0) / (t1 - t0) if t1 > t0 else 0.0
            return tuple(c0[i] + (c1[i] - c0[i]) * k for i in range(3))
    return RAMP[-1][1]


def lum(p):
    # mix of perceived brightness and the strongest channel, so bright reds
    # (melon, berries) don't turn into dark gold
    l = (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255.0
    return 0.5 * l + 0.5 * max(p[0], p[1], p[2]) / 255.0


def gild(img, container=None):
    img = img.convert("RGBA")
    w, h = img.size
    src = img.load()
    keep = container.convert("RGBA").load() if container is not None else None

    def is_food(x, y):
        if not (0 <= x < w and 0 <= y < h):
            return False
        p = src[x, y]
        if p[3] == 0:
            return False
        if keep is not None and container.size == img.size:
            c = keep[x, y]
            if c[3] > 0 and max(abs(c[i] - p[i]) for i in range(4)) <= 6:
                return False  # this pixel is the bowl / bottle
        return True

    cells = [(x, y) for y in range(h) for x in range(w) if is_food(x, y)]
    if not cells:
        return img

    L = {c: lum(src[c]) for c in cells}
    vals = sorted(L.values())
    lo = vals[int(len(vals) * 0.03)]
    hi = vals[min(len(vals) - 1, int(len(vals) * 0.97))]
    span = max(0.08, hi - lo)

    out = img.copy()
    o = out.load()
    tone = {}
    for (x, y) in cells:
        r, g, b, a = src[x, y]
        t = (L[(x, y)] - lo) / span
        t = 0.55 * t + 0.45 * (t * t * (3 - 2 * min(1, max(0, t))))  # a bit of metal contrast

        # light from the top-left: brighter where the pixel is lighter than the one below-right
        nb = (x + 1, y + 1)
        if nb in L:
            t += 0.45 * (L[(x, y)] - L[nb])
        # rim light on top-left edges (not on the dark outline)
        if not is_food(x - 1, y) or not is_food(x, y - 1):
            if L[(x, y)] > lo + 0.25 * span:
                t += 0.10
        # shade on bottom-right edges
        if not is_food(x + 1, y) or not is_food(x, y + 1):
            t -= 0.08

        # keep a little of the original colour variety: warm parts go richer, cool parts paler
        warmth = (r - b) / 255.0
        cr, cg, cb = ramp(t)
        cg *= 1.0 - 0.07 * max(0.0, warmth)
        cb *= 1.0 - 0.25 * max(0.0, warmth)
        if warmth < 0:
            cb = min(255, cb + 30 * -warmth)
        tone[(x, y)] = t
        o[x, y] = (int(round(min(255, cr))), int(round(min(255, cg))), int(round(min(255, cb))), a)

    # shine pixels: the brightest spots, preferring the upper-left, kept apart
    if len(cells) >= 24:
        ranked = sorted(cells, key=lambda c: tone[c] - 0.015 * (c[0] + c[1]), reverse=True)
        picked = []
        for c in ranked:
            if all(abs(c[0] - p[0]) + abs(c[1] - p[1]) >= 5 for p in picked):
                # only on pixels with food all around, so the outline stays clean
                if all(is_food(c[0] + dx, c[1] + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    picked.append(c)
            if len(picked) == (2 if len(cells) >= 70 else 1):
                break
        for (x, y) in picked:
            o[x, y] = SHINE + (src[x, y][3],)
    return out


def main():
    if len(sys.argv) > 1:
        jar = open(sys.argv[1], "rb").read()
    else:
        jar = fetch_jar()
    z = zipfile.ZipFile(io.BytesIO(jar))

    def tex(name):
        return Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/item/{name}.png")))

    os.makedirs(OUT, exist_ok=True)
    made = {}
    for suffix, _base, texname, _name, _tier in FOODS:
        container = tex(CONTAINER[suffix]) if suffix in CONTAINER else None
        g = gild(tex(texname), container)
        g.save(f"{OUT}/golden_{suffix}.png")
        made[suffix] = g
        print("made", f"golden_{suffix}.png", g.size)

    # mod icon: the golden steak, scaled up with sharp pixels
    made["steak"].resize((128, 128), Image.NEAREST).save(ICON)

    # contact sheet for previewing: vanilla on top, gold below, 8x
    n = len(FOODS)
    sheet = Image.new("RGBA", (n * 18 * 8, 36 * 8), (139, 139, 139, 255))
    for i, (suffix, _b, texname, _n, _t) in enumerate(FOODS):
        v = tex(texname).convert("RGBA").resize((128, 128), Image.NEAREST)
        gg = made[suffix].resize((128, 128), Image.NEAREST)
        sheet.alpha_composite(v, (i * 144 + 8, 8))
        sheet.alpha_composite(gg, (i * 144 + 8, 152))
    os.makedirs("build", exist_ok=True)
    sheet.save("build/texture-preview.png")


if __name__ == "__main__":
    main()
