"""ギャンブラー装備（12月14日。カジノの景品。帽子・上着・ズボン・靴）の体のモデル・絵と、持ち物の絵（32×32）を作る。

  python3 tools/artgen/make_gambler_gear.py <リポジトリ>

見た目【補完】：つばの広い黒い帽子（赤い帯と、さしたカード）・黒い上着と赤い胴着（白い襟と袖口、金の鎖の先のさいころ）・
細い縞の黒いズボン・よく磨いた黒い靴（つま先の金のチップの飾り）。
"""
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel  # noqa: E402
from materials import RAMPS, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from make_gear_rare_reshape import RareArmorPainter  # noqa: E402


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "gambler_black": ramp("#0A0A10", "#14141C", "#1E1E2A", "#292938", "#353548", "#44445A", "#56566E"),
    "gambler_red": ramp("#45080F", "#640E17", "#84161F", "#A21F28", "#BE2E35", "#D6484C", "#EC6E6F"),
    "card_white": ramp("#9C988E", "#B6B2A8", "#CCC8BE", "#DEDBD2", "#ECEAE2", "#F6F5F0", "#FFFFFF"),
})


class GamblerPainter(RareArmorPainter):
    def paint_gambler_black(self, c):
        tone = self.std(c, "gambler_black", base=3.0, noise=0.2, blob=0.25, up=1.3, down=1.0)
        if c.el.tags.get("stripes") and abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(math.floor(along * 2.0 + 0.001)) % 3 == 0:
                tone += 1.1   # 細い縞
        if c.el.tags.get("shine") and float(c.n[1]) > 0.5:
            tone += 1.2       # よく磨いた靴のつや
        return pick(RAMPS["gambler_black"], tone)

    def paint_gambler_red(self, c):
        tone = self.std(c, "gambler_red", base=3.4, noise=0.2, blob=0.25, up=1.3, down=1.0)
        return pick(RAMPS["gambler_red"], tone)

    def paint_card_white(self, c):
        tone = self.std(c, "card_white", base=4.2, noise=0.1, blob=0.1, up=1.0, down=0.8)
        col = pick(RAMPS["card_white"], tone)
        pips = c.el.tags.get("pips")
        if pips and abs(float(c.n[2])) > 0.6 and (c.i, c.j) in pips:
            return (190, 30, 40)   # カードのハートの印・さいころの目
        return col


def build_gambler():
    g = GeoModel("gambler", 128, 128)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    # 帽子：つばの広い黒い帽子・赤い帯・帯にさしたカード
    g.cube(H, "hat_cap", (-4.5, 28.5, -4.5), (9, 5, 9), "gambler_black", inflate=0.15)
    g.cube(H, "hat_brim", (-7, 31.0, -7), (14, 1, 14), "gambler_black")
    g.cube(H, "hat_crown", (-4, 32.0, -4), (8, 4, 8), "gambler_black")
    g.cube(H, "hat_band", (-4, 32.0, -4), (8, 1, 8), "gambler_red", inflate=0.12)
    g.cube(H, "hat_card", (1.5, 32.5, -4.7), (2, 3, 1), "card_white", inflate=-0.3, tags={"pips": [(0, 1), (1, 1)]})
    # 上着：黒い上着（ひだ）・赤い胴着・白い襟・金の鎖と、さいころ
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "gambler_black", inflate=0.85)
    g.cube(B, "vest", (-2.5, 13.5, -3.0), (5, 8, 1), "gambler_red")
    g.cube(B, "collar", (-1.5, 20.5, -3.2), (3, 3, 1), "card_white")
    for k, (x, y) in enumerate(((-1.5, 17.0), (-0.5, 16.4), (0.5, 16.2), (1.5, 16.6))):
        g.cube(B, f"chain_{k}", (x - 0.5, y, -3.6), (1, 1, 1), "gold", inflate=-0.15)
    g.cube(B, "die", (1.5, 15.0, -3.85), (1, 1, 1), "card_white", inflate=0.1, tags={"pips": [(0, 0)]})
    for k, y in enumerate((19.0, 17.0, 15.0)):
        g.cube(B, f"button_{k}", (-0.5, y, -3.35), (1, 1, 1), "gold", inflate=-0.2)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "gambler_black", inflate=0.6)
    pair(g, RA, LA, "cuff", (-8, 12, -2), (4, 2, 4), "card_white", inflate=0.75)
    # ズボン：細い縞の黒いズボン・すその金の縁取り
    pair(g, RL, LL, "trouser", (-3.9, 1, -2), (4, 11, 4), "gambler_black", inflate=0.5, tags={"stripes": True})
    pair(g, RL, LL, "trouser_hem", (-3.9, 1, -2), (4, 1, 4), "gold", inflate=0.62)
    # 靴：よく磨いた黒い靴・つま先の金のチップの飾り
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "gambler_black", inflate=0.55, tags={"shine": True})
    pair(g, RB, LB, "shoe_toe", (-3.4, -0.6, -3.6), (3, 2, 1), "gambler_black", tags={"shine": True})
    pair(g, RB, LB, "shoe_chip", (-2.4, 0.7, -4.0), (1, 1, 1), "gold", inflate=-0.3)
    return g


# ---------------------------------------------------------------- 持ち物の絵（32×32）

OUT = (24, 16, 22, 255)


def _outline(img):
    w, h = img.size
    src = img.load()
    out = img.copy()
    dst = out.load()
    for y in range(h):
        for x in range(w):
            if src[x, y][3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3]:
                    dst[x, y] = OUT
                    break
    return out


BLACK, BLACK_LIT, BLACK_DARK = (40, 40, 54, 255), (74, 74, 96, 255), (22, 22, 30, 255)
RED, RED_LIT = (170, 32, 40, 255), (220, 72, 76, 255)
WHITE, GOLD, GOLD_LIT = (236, 234, 226, 255), (214, 160, 52, 255), (255, 222, 120, 255)


def icon_hat():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((2, 17, 29, 25), fill=BLACK)            # つば
    d.ellipse((3, 17, 28, 22), fill=BLACK_LIT)
    d.rectangle((9, 7, 22, 20), fill=BLACK)            # 山
    d.rectangle((9, 7, 11, 20), fill=BLACK_LIT)
    d.rectangle((9, 15, 22, 17), fill=RED)             # 帯
    d.line([(9, 15), (22, 15)], fill=RED_LIT)
    d.rectangle((18, 10, 21, 15), fill=WHITE)          # さしたカード
    d.point((19, 12), RED)
    d.point((20, 12), RED)
    return _outline(img)


def icon_coat():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(6, 6), (12, 4), (20, 4), (26, 6), (28, 28), (4, 28)], fill=BLACK)   # 上着
    d.polygon([(4, 9), (7, 7), (8, 22), (4, 22)], fill=BLACK_LIT)                    # 袖の光
    d.polygon([(12, 5), (20, 5), (19, 27), (13, 27)], fill=RED)                       # 胴着
    d.polygon([(13, 5), (16, 10), (19, 5)], fill=WHITE)                               # 襟
    for y in (13, 18, 23):
        d.point((16, y), GOLD_LIT)                                                     # ボタン
    d.line([(13, 15), (15, 17), (18, 16)], fill=GOLD)                                  # 鎖
    d.rectangle((18, 16, 20, 18), fill=WHITE)                                          # さいころ
    d.point((19, 17), RED)
    return _outline(img)


def icon_trousers():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(8, 4), (24, 4), (25, 28), (18, 28), (16, 12), (14, 28), (7, 28)], fill=BLACK)
    for x in (10, 13, 19, 22):
        d.line([(x, 6), (x, 26)], fill=BLACK_LIT)                                      # 縞
    d.rectangle((8, 4, 24, 6), fill=BLACK_DARK)                                         # 腰
    d.line([(7, 27), (14, 27)], fill=GOLD)                                              # すその金
    d.line([(18, 27), (25, 27)], fill=GOLD)
    return _outline(img)


def icon_shoes():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for ox in (2, 16):
        d.polygon([(ox + 2, 10), (ox + 8, 10), (ox + 9, 20), (ox + 13, 22), (ox + 13, 26), (ox + 1, 26)], fill=BLACK)
        d.line([(ox + 3, 12), (ox + 3, 24)], fill=BLACK_LIT)                            # つや
        d.line([(ox + 9, 21), (ox + 12, 23)], fill=BLACK_LIT)
        d.rectangle((ox + 10, 23, ox + 11, 24), fill=GOLD_LIT)                           # チップの飾り
    return _outline(img)


ICONS = {"gambler_hat": icon_hat, "gambler_coat": icon_coat, "gambler_trousers": icon_trousers, "gambler_shoes": icon_shoes}


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    g = build_gambler()
    g.pack()
    frames = g.paint(GamblerPainter(g), frames=1)
    g.save(repo, "armor", frames)
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    import json
    for name, fn in ICONS.items():
        fn().save(os.path.join(base, "textures/item", name + ".png"))
        with open(os.path.join(base, "models/item", name + ".json"), "w", encoding="utf-8") as fp:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}}, fp,
                      ensure_ascii=False, indent=2)
            fp.write("\n")
    print("wrote gambler 部品", len(g.elements))


if __name__ == "__main__":
    np.seterr(all="ignore")
    main()
