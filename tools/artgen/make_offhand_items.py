"""左手の品（戦扇・香炉・手鏡 × 4章。1月2日）の絵（32×32）とモデルを作る。形は3つで、色を章の素材に合わせる【補完】。

使い方: python3 tools/artgen/make_offhand_items.py [--preview 見本の画像]
"""
import json
import math
import os
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "amemaru")
# 縁・暗い・中・明るい・かざり・かざりの明るい
TIERS = {
    "bronze": ["#2A1C12", "#6E4526", "#A96F3A", "#DDA45E", "#2F8F86", "#8FE3D2"],
    "silent_ice": ["#16243A", "#3F6E96", "#7FB4D6", "#D8F1FB", "#8C7BC8", "#E4DCFF"],
    "forged_iron": ["#15151B", "#34363F", "#5C616D", "#9BA2AF", "#D9541E", "#FFC062"],
    "skyglow": ["#3A3148", "#8E8BAE", "#D5D8EC", "#FFFFFF", "#D9A640", "#FFEFAE"],
}
N = 32


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) + (255,)


def fan(put):
    ox, oy = 7.0, 26.0
    for y in range(N):
        for x in range(N):
            dx, dy = x - ox, oy - y
            r, a = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx))
            if not -8 <= a <= 98:
                continue
            fold = int((a + 8) // 10.7)
            inner = (a + 8) % 10.7
            if 11 <= r <= 23.5 - (1.2 if inner < 2.2 else 0):
                shade = 3 if inner > 6.5 else 2 if inner > 2.6 else 1
                if 18.2 <= r <= 20.2:
                    shade = 5 if fold % 2 == 0 else 4
                put(x, y, shade)
            elif 2 <= r < 11 and inner < 3.2:
                put(x, y, 2 if fold % 2 else 1)
            elif r < 2:
                put(x, y, 5)
    for x, y in ((5, 28), (4, 29), (4, 30), (6, 29)):
        put(x, y, 4)


def mirror(put):
    cx, cy = 18.5, 12.5
    for y in range(N):
        for x in range(N):
            r = math.hypot(x - cx, y - cy)
            if r <= 7.3:
                s = (x - cx) + (y - cy)
                put(x, y, 5 if -3.2 < s < -0.8 or 1.5 < s < 2.8 else 4)
            elif r <= 10.2:
                light = (cx - x) + (cy - y)
                put(x, y, 3 if light > 4 else 2 if light > -5 else 1)
    for k in range(12):
        x, y = 11 - k * 0.75, 20 + k * 0.75
        for d in (-1, 0, 1):
            put(int(round(x + d * 0.7)), int(round(y + d * 0.7)), 2 + (d < 0) - (d > 0))
    for x, y in ((2, 29), (3, 30), (2, 30), (18, 1), (19, 1)):
        put(x, y, 5)


def censer(put):
    for y in range(15, 26):
        w = 10.5 * math.sqrt(max(0.0, 1 - ((y - 17) / 9.0) ** 2)) if y > 17 else 10.5
        for x in range(N):
            d = x - 15.5
            if abs(d) <= w:
                put(x, y, 3 if d < -w * 0.45 else 2 if d < w * 0.4 else 1)
    for x in range(4, 28):
        put(x, 14, 3 if x < 14 else 2)
        put(x, 15, 1)
    for x in range(7, 25):
        if (x // 2) % 2:
            put(x, 19, 4)
            put(x, 20, 5)
    for x0 in (8, 15, 22):
        for y in range(25, 30):
            put(x0, y, 2)
            put(x0 + 1, y, 1)
    for y in range(3, 14):
        x = 15.5 + 3.2 * math.sin(y * 0.75)
        put(int(round(x)), y, 5)
        if y % 3:
            put(int(round(x)) + 1, y, 4)
    for x in range(11, 21):
        put(x, 13, 5 if x % 2 else 4)


SHAPES = {"fan": fan, "censer": censer, "mirror": mirror}


def draw(shape, colors):
    grid = {}

    def put(x, y, c):
        if 0 <= x < N and 0 <= y < N:
            grid[(x, y)] = c

    SHAPES[shape](put)
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for (x, y) in grid:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            p = (x + dx, y + dy)
            if p not in grid and 0 <= p[0] < N and 0 <= p[1] < N:
                img.putpixel(p, rgb(colors[0]))
    for p, c in grid.items():
        img.putpixel(p, rgb(colors[c]))
    return img


def main():
    sheet = Image.new("RGBA", (4 * 136 + 8, 3 * 136 + 8), (70, 74, 84, 255))
    for row, shape in enumerate(SHAPES):
        for col, (tier, colors) in enumerate(TIERS.items()):
            name = tier + "_" + shape
            img = draw(shape, colors)
            img.save(os.path.join(ROOT, "textures", "item", name + ".png"))
            parent = "minecraft:item/generated" if shape == "censer" else "minecraft:item/handheld"
            with open(os.path.join(ROOT, "models", "item", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                f.write(json.dumps({"parent": parent, "textures": {"layer0": "amemaru:item/" + name}}, indent=2) + "\n")
            big = img.resize((128, 128), Image.NEAREST)
            sheet.paste(big, (8 + col * 136, 8 + row * 136), big)
    if "--preview" in sys.argv:
        sheet.save(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
