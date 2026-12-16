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
from foods import FOODS, CONTAINER, INFUSE_FOODS, MATERIALS  # noqa: E402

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

# neutral metal ramp for ore infusions: the game multiplies it by the ore's colour
GRAY = [
    (0.00, (40, 40, 42)),
    (0.18, (84, 84, 88)),
    (0.38, (130, 130, 136)),
    (0.58, (178, 178, 184)),
    (0.78, (216, 216, 220)),
    (0.92, (240, 240, 242)),
    (1.00, (255, 255, 255)),
]
INFUSED_OUT = "src/main/resources/assets/goldenfeast/textures/item/infused"


def fetch_jar():
    def get(url):
        with urllib.request.urlopen(url, timeout=60) as r:
            return r.read()

    manifest = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
    entry = next(v for v in manifest["versions"] if v["id"] == VERSION)
    version = json.loads(get(entry["url"]))
    print("downloading client jar", VERSION)
    return get(version["downloads"]["client"]["url"])


def ramp(t, stops=RAMP):
    t = min(1.0, max(0.0, t))
    for (t0, c0), (t1, c1) in zip(stops, stops[1:]):
        if t <= t1:
            k = (t - t0) / (t1 - t0) if t1 > t0 else 0.0
            return tuple(c0[i] + (c1[i] - c0[i]) * k for i in range(3))
    return stops[-1][1]


def lum(p):
    # mix of perceived brightness and the strongest channel, so bright reds
    # (melon, berries) don't turn into dark gold
    l = (0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]) / 255.0
    return 0.5 * l + 0.5 * max(p[0], p[1], p[2]) / 255.0


def gild(img, container=None, stops=RAMP, warm=True, info=None):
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
        cr, cg, cb = ramp(t, stops)
        if warm:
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
    else:
        picked = []
    if info is not None:
        info["cells"] = set(cells)
        info["shine"] = set(picked)
    return out


# fixed seed points for the marbled alloy pattern (same for every food, so it's stable)
_rng = __import__("random").Random(7)
_SEEDS = [(_rng.uniform(0, 16), _rng.uniform(0, 16)) for _ in range(30)]


def band(x, y, n):
    """Which ore colour a pixel gets in an n-ore mix: marbled patches like a real alloy."""
    # slightly stretched distance gives veins that run diagonally, like ore streaks
    best = min(range(len(_SEEDS)),
               key=lambda i: (x - _SEEDS[i][0]) ** 2 + 0.6 * (y - _SEEDS[i][1]) ** 2 + 0.8 * (x - _SEEDS[i][0]) * (y - _SEEDS[i][1]))
    return best % n


def infused_layers(img, container=None):
    """Silver version of the food split into the layers the item model tints."""
    info = {}
    metal = gild(img, container, stops=GRAY, warm=False, info=info)
    w, h = metal.size
    m = metal.load()
    layers = {name: Image.new("RGBA", (w, h), (0, 0, 0, 0))
              for name in ["full", "m2_0", "m2_1", "m3_0", "m3_1", "m3_2", "fixed"]}
    px = {k: v.load() for k, v in layers.items()}
    for y in range(h):
        for x in range(w):
            p = m[x, y]
            if p[3] == 0:
                continue
            if (x, y) not in info["cells"] or (x, y) in info["shine"]:
                px["fixed"][x, y] = p  # bowl, bottle and shine stay as they are
                continue
            px["full"][x, y] = p
            px[f"m2_{band(x, y, 2)}"][x, y] = p
            px[f"m3_{band(x, y, 3)}"][x, y] = p
    return layers


def tint(layer, color):
    r, g, b = (color >> 16) & 255, (color >> 8) & 255, color & 255
    out = layer.copy()
    o = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            p = o[x, y]
            if p[3]:
                o[x, y] = (p[0] * r // 255, p[1] * g // 255, p[2] * b // 255, p[3])
    return out


def render(layers, colors):
    """What the game draws for a stack with these ore colours (for the preview)."""
    n = len(colors)
    img = Image.new("RGBA", layers["full"].size, (0, 0, 0, 0))
    parts = ["full"] if n == 1 else [f"m{n}_{i}" for i in range(n)]
    for part, c in zip(parts, colors):
        img.alpha_composite(tint(layers[part], c))
    img.alpha_composite(layers["fixed"])
    return img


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

    # ore infusions
    os.makedirs(INFUSED_OUT, exist_ok=True)
    infused = {}
    for fid, texname, _name in INFUSE_FOODS:
        container = tex(CONTAINER[fid]) if fid in CONTAINER else None
        layers = infused_layers(tex(texname), container)
        for part, im in layers.items():
            im.save(f"{INFUSED_OUT}/{fid}_{part}.png")
        infused[fid] = layers
    print("made infused layers for", len(infused), "foods")

    color = {m: c for m, _n, c in MATERIALS}
    rows = [[m] for m, _n, _c in MATERIALS] + [
        ["diamond", "redstone"], ["emerald", "lapis"], ["iron", "coal"], ["copper", "quartz"],
        ["gold", "redstone", "diamond"], ["netherite", "quartz", "copper"], ["lapis", "emerald", "redstone"]]
    cell = 64
    pad = 8
    sheet = Image.new("RGBA", (len(INFUSE_FOODS) * (cell + pad) + pad, len(rows) * (cell + pad) + pad),
                      (139, 139, 139, 255))
    for r, mats in enumerate(rows):
        for c, (fid, _t, _n) in enumerate(INFUSE_FOODS):
            im = render(infused[fid], [color[m] for m in mats]).resize((cell, cell), Image.NEAREST)
            sheet.alpha_composite(im, (pad + c * (cell + pad), pad + r * (cell + pad)))
    os.makedirs("build", exist_ok=True)
    sheet.save("build/infusion-preview.png")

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
