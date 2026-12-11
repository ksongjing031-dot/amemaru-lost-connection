"""Phase 7 その4：ペトラ・ポムの料理屋の料理の絵（32×32。ほかの持ち物と同じ細かさ）を描く。

使い方: python3 tools/artgen/make_dishes.py [--preview 出力.png]
作るもの：textures/item/dish/<名前>.png と、models/item/<名前>.json
"""
import json
import os
import sys

from PIL import Image, ImageDraw

ROOT = "src/main/resources/assets/amemaru"
OUT = os.path.join(ROOT, "textures", "item", "dish")


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def plate(d, color="#F4F1EA", rim="#C9C2B4", shadow="#9E968A", y0=12, y1=29):
    d.ellipse((2, y0 + 1, 29, y1 + 1), fill=rgb(shadow))
    d.ellipse((2, y0, 29, y1), fill=rgb(rim))
    d.ellipse((4, y0 + 2, 27, y1 - 2), fill=rgb(color))


def bowl(d, color="#8A5A34", dark="#5E3B21", y0=14):
    d.ellipse((3, y0, 28, y0 + 8), fill=rgb(dark))
    d.chord((3, y0 - 6, 28, y0 + 16), 0, 180, fill=rgb(color))
    d.ellipse((3, y0, 28, y0 + 8), fill=rgb(dark))


def fish(d, x0, y0, x1, y1, body, back, belly, eye="#202020", tail=True, flip=False):
    w = x1 - x0
    h = y1 - y0
    if tail:
        tx = x1 - 1 if not flip else x0 + 1
        d.polygon([(tx, y0 + h // 2), (tx + (5 if not flip else -5), y0 - 1), (tx + (5 if not flip else -5), y1 + 1)], fill=rgb(back))
    d.ellipse((x0, y0, x1 - (3 if not flip else 0) + (0 if not flip else 3), y1), fill=rgb(body))
    d.chord((x0, y0, x1, y1 + h // 2), 180, 360, fill=rgb(back))
    d.chord((x0 + 2, y0 + h // 2, x1 - 2, y1), 0, 180, fill=rgb(belly))
    ex = x0 + 3 if not flip else x1 - 4
    d.point((ex, y0 + h // 2 - 1), fill=rgb(eye))
    return w


def grilled_fish(d):
    plate(d)
    fish(d, 6, 15, 23, 23, "#C9A27A", "#8C6A48", "#E8D2B4")
    for x in (10, 14, 18):
        d.line((x, 16, x - 2, 22), fill=rgb("#4A3322"))
    d.ellipse((22, 22, 27, 26), fill=rgb("#F2D64B"))      # 檸檬
    d.point((24, 23), fill=rgb("#FFF4A0"))


def fish_soup(d):
    bowl(d)
    d.ellipse((5, 15, 26, 21), fill=rgb("#E8B46A"))
    for (x, y, c) in ((9, 17, "#F4F1EA"), (14, 16, "#E07A3A"), (19, 18, "#F4F1EA"), (12, 19, "#7CB04A"), (21, 16, "#E07A3A")):
        d.rectangle((x, y, x + 1, y + 1), fill=rgb(c))
    for x, h in ((10, 5), (16, 7), (21, 4)):                   # 湯気
        d.line((x, 12 - h, x + 1, 12), fill=(255, 255, 255, 150))


def herb_trout(d):
    plate(d, color="#EEF2E8")
    fish(d, 6, 15, 24, 23, "#B9C4C8", "#6F8A94", "#E4EAEA")
    for (x, y) in ((9, 17), (13, 18), (17, 17), (20, 19), (11, 21)):
        d.rectangle((x, y, x + 1, y), fill=rgb("#3E8A3A"))
    d.rectangle((24, 22, 26, 23), fill=rgb("#B83A5A"))         # ビーツ
    d.rectangle((23, 24, 25, 25), fill=rgb("#8E2A46"))


def simmered_fish(d):
    bowl(d, color="#3A3A44", dark="#26262E")
    d.ellipse((5, 15, 26, 21), fill=rgb("#6A3A1E"))
    fish(d, 8, 15, 22, 20, "#8A4A22", "#5A2E14", "#B06A3A", tail=True)
    d.point((12, 16), fill=rgb("#F0C080"))
    d.point((16, 17), fill=rgb("#F0C080"))


def honey_glazed(d):
    plate(d, color="#F6EFD8")
    fish(d, 6, 15, 24, 23, "#E6A93A", "#B87820", "#F6D27A")
    for (x, y) in ((10, 23), (15, 24), (19, 23)):
        d.line((x, y, x, y + 2), fill=rgb("#F2B830"))          # はちみつのしずく
    d.point((12, 17), fill=rgb("#FFF0B0"))
    d.point((17, 16), fill=rgb("#FFF0B0"))


def lake_feast(d):
    d.ellipse((1, 13, 30, 30), fill=rgb("#7A5A3A"))           # 木の大皿
    d.ellipse((3, 14, 28, 28), fill=rgb("#A67C52"))
    fish(d, 5, 15, 21, 22, "#D69A5A", "#9A6A38", "#F0CFA0")
    d.rectangle((19, 21, 25, 25), fill=rgb("#C98A3E"))         # パン
    d.line((20, 22, 24, 22), fill=rgb("#E8B470"))
    d.ellipse((7, 22, 12, 27), fill=rgb("#C8302E"))            # りんご
    d.point((9, 22), fill=rgb("#4A8A3A"))


# ---------------------------------------------------------------- 12月7日：前夜祭「結びの夜」の決戦用の料理（屋台）


def festival_skewer(d):
    """前夜の焼き串：木の板に、魚の身と人参を刺した串が3本。紅白の結び紐を板の角に結ぶ。"""
    d.rectangle((2, 14, 29, 29), fill=rgb("#6A4A2A"))                           # 木の板
    d.rectangle((3, 15, 28, 27), fill=rgb("#A67C52"))
    d.line((3, 21, 28, 21), fill=rgb("#94704A"))                                # 木目
    for y in (16, 20, 24):
        d.line((4, y + 1, 27, y + 1), fill=rgb("#E8D8B0"))                     # 串
        for k, (c, dark) in enumerate((("#D69A5A", "#8A5A2E"), ("#E8762E", "#A84E22"), ("#D69A5A", "#8A5A2E"),
                                       ("#E8762E", "#A84E22"))):
            x = 7 + k * 5
            d.rectangle((x, y, x + 3, y + 2), fill=rgb(c))
            d.point((x + 1, y), fill=rgb(dark))                                 # 焼き目
            d.point((x + 3, y + 2), fill=rgb(dark))
    d.line((26, 12, 28, 16), fill=rgb("#D8434F"))                               # 紅白の結び紐
    d.line((27, 12, 29, 16), fill=rgb("#F4F1EA"))
    d.point((25, 12), fill=rgb("#D8434F"))
    d.point((29, 12), fill=rgb("#F4F1EA"))


def festival_herbfish(d):
    """星見の香草包み：大きな葉で包んで焼いた魚。結んだ紐と、葉のすき間から見える身。"""
    plate(d, color="#E9EEF2", rim="#B8C2CC", shadow="#8E98A4")
    d.ellipse((5, 14, 26, 25), fill=rgb("#3E7A3A"))                             # 包んだ葉
    d.ellipse((6, 15, 25, 23), fill=rgb("#5A9A48"))
    d.line((7, 19, 24, 19), fill=rgb("#2E5E2A"))                                # 葉すじ
    for x in (10, 14, 18, 21):
        d.line((x, 19, x - 2, 16), fill=rgb("#2E5E2A"))
    d.rectangle((12, 20, 17, 22), fill=rgb("#F0CFA0"))                          # 見える身
    d.line((15, 14, 15, 25), fill=rgb("#C9A85E"))                               # 結んだ紐
    d.point((14, 14), fill=rgb("#C9A85E"))
    d.point((16, 13), fill=rgb("#C9A85E"))
    for (x, y) in ((24, 13), (27, 16), (22, 11)):                               # 星のような香草の花
        d.point((x, y), fill=rgb("#FFF4A0"))


def festival_stew(d):
    """灯の大鍋汁：黒い鉄鍋に、魚と根菜の汁。縁に小さな灯（ろうそく）を立てる。"""
    d.ellipse((2, 15, 29, 25), fill=rgb("#1E1E24"))
    d.chord((2, 9, 29, 31), 0, 180, fill=rgb("#33333C"))
    d.ellipse((2, 15, 29, 25), fill=rgb("#26262E"))
    d.ellipse((4, 16, 27, 23), fill=rgb("#D9893A"))                             # 汁
    for (x, y, c) in ((8, 18, "#F4F1EA"), (13, 19, "#E07A3A"), (18, 18, "#F4F1EA"), (11, 21, "#B83A5A"), (21, 20, "#E8C15A"),
                      (16, 21, "#7CB04A")):
        d.rectangle((x, y, x + 1, y + 1), fill=rgb(c))
    d.rectangle((1, 18, 2, 20), fill=rgb("#33333C"))                            # 取っ手
    d.rectangle((29, 18, 30, 20), fill=rgb("#33333C"))
    d.rectangle((24, 11, 25, 15), fill=rgb("#F4F1EA"))                          # 灯（ろうそく）
    d.point((24, 10), fill=rgb("#FFD27A"))
    d.point((25, 9), fill=rgb("#FFF0B0"))
    for x, h in ((9, 4), (15, 6)):                                              # 湯気
        d.line((x, 13 - h, x + 1, 13), fill=(255, 255, 255, 150))


def festival_glaze(d):
    """結びの甘露煮：朱の小鉢に、照りのある魚の甘露煮。紅白の水引を添える。"""
    d.ellipse((4, 17, 27, 26), fill=rgb("#7A1E1E"))
    d.chord((4, 11, 27, 31), 0, 180, fill=rgb("#B8342C"))
    d.ellipse((4, 17, 27, 26), fill=rgb("#7A1E1E"))
    d.ellipse((6, 18, 25, 24), fill=rgb("#5A2E14"))                             # たれ
    fish(d, 8, 17, 22, 22, "#9A5A22", "#6A3A14", "#C07A3A")
    d.point((12, 18), fill=rgb("#FFE0A0"))                                      # 照り
    d.point((17, 18), fill=rgb("#FFE0A0"))
    d.arc((20, 8, 28, 16), 180, 360, fill=rgb("#D8434F"))                       # 水引（紅白）
    d.arc((21, 9, 29, 17), 180, 360, fill=rgb("#F4F1EA"))
    d.line((24, 12, 24, 15), fill=rgb("#D8434F"))


DISHES = {
    "dish_grilled_fish": grilled_fish,
    "dish_fish_soup": fish_soup,
    "dish_herb_trout": herb_trout,
    "dish_simmered_fish": simmered_fish,
    "dish_honey_glazed": honey_glazed,
    "dish_lake_feast": lake_feast,
    "dish_festival_skewer": festival_skewer,
    "dish_festival_herbfish": festival_herbfish,
    "dish_festival_stew": festival_stew,
    "dish_festival_glaze": festival_glaze,
}


def build():
    os.makedirs(OUT, exist_ok=True)
    paths = []
    for name, draw in DISHES.items():
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        draw(ImageDraw.Draw(img))
        # 皿は下に寄せて描いたので、持ち物の枠の真ん中に見えるよう4つ上へずらす
        img = img.transform((32, 32), Image.AFFINE, (1, 0, 0, 0, 1, 4), resample=Image.NEAREST)
        path = os.path.join(OUT, name + ".png")
        img.save(path)
        paths.append(path)
        model = {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/dish/" + name}}
        with open(os.path.join(ROOT, "models", "item", name + ".json"), "w", encoding="utf-8") as f:
            f.write(json.dumps(model, indent=2) + "\n")
    return paths


if __name__ == "__main__":
    written = build()
    if "--preview" in sys.argv:
        out = sys.argv[sys.argv.index("--preview") + 1]
        sheet = Image.new("RGBA", (len(written) * 136, 136), (60, 70, 85, 255))
        for i, p in enumerate(written):
            sheet.paste(Image.open(p).resize((128, 128), Image.NEAREST), (i * 136 + 4, 4), Image.open(p).resize((128, 128), Image.NEAREST))
        sheet.save(out)
    print("\n".join(written))
