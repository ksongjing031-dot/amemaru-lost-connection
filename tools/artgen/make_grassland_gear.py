"""草原シリーズ（1階の防具。重鎧・法衣・軽装の3系統。コモン）の見た目（11月30日【補完】）。

  python3 tools/artgen/make_grassland_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（1階からそろえる）で、防具のなかった1階に足した。
シリーズの印（1階の草原と、そこの生きものから）：ツノモフの白い毛（ふわふわのふち・毛の玉）と柔らかな角・草の色の布・
菱目に縫った綿入れ・欠け牙の狼の革・小さな苔鉄の板・結晶蜂の琥珀の粒。見習いの次に着る、軽くてやさしい形
（2階の古代石シリーズの「段の石と苔鉄の枠」とは、形も色も分ける）：
  重鎧（ナイト）＝つばの広い苔鉄の鍋兜と、両わきのツノモフの角の飾り・下に綿入れの頭巾。菱目の綿入れ鎧と小さな苔鉄の胸板・
                 草の色の垂れ布・丸い革の肩当て。綿入れの脚衣と苔鉄の膝当て。口に白い毛のふちの鉄靴
  法衣（ウィザード・ヒーラー）＝草を編んだ、つばの広い旅帽（草の色のリボンと毛の玉）。生成りの長衣と草の色の肩掛け（琥珀の留め具）・
                 背の麦の穂の縫い取り・縄の帯と結晶蜂の飾り。すそを草の色で縁どった長い裾。甲に毛の玉の布靴
  軽装（アーチャー・ローグ・モンク）＝革の帽子とツノモフの毛の耳当て・額の牙の飾り。草の色の上着と前の開いた革の胴着・
                 毛の襟・牙の首飾り。草の色の当て布の革脚絆。足首に草の紐を巻いた革靴
1つの系統＝1つのモデル（geo/armor/grassland_<系統>.geo.json）。持ち物の絵は grassland_icons.py。仕様書：docs/gear/grassland.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from materials import RAMPS, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, ARMOR_BONES, H, B, RA, LA, RL, LL, RB, LB, PIECE_BONES, VIEWS, \
    pair, subset  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "gl_quilt": ramp("#6E6650", "#8E846A", "#ACA284", "#C6BC9C", "#DAD1B2", "#EAE3C9", "#F7F2E2"),
    "gl_cream": ramp("#76705E", "#958E78", "#B2AA92", "#CCC4AA", "#DED7BF", "#ECE6D2", "#F8F4E8"),
    "gl_wool": ramp("#8A8678", "#A8A494", "#C4C0B0", "#DAD7CA", "#EAE8DE", "#F5F4EE", "#FFFFFF"),
    "gl_grass": ramp("#1E3A12", "#2C5418", "#3D7020", "#4F8A2A", "#68A636", "#86C24A", "#A8DA6A"),
    "gl_leather": ramp("#2E1E10", "#4A321C", "#664628", "#845C36", "#A07446", "#BA8E5A", "#D2A874"),
    "gl_horn": ramp("#6E6248", "#8C7E60", "#AA9C7A", "#C6B896", "#DCD0B0", "#ECE4CC", "#FAF6EA"),
    "gl_amber": ramp("#6A3A06", "#8E540C", "#B47216", "#D69424", "#F0B43C", "#FFD270", "#FFEDB0"),
    "gl_iron": ramp("#1A201C", "#283028", "#384238", "#4A564A", "#5E6C5E", "#7A887A", "#9AA69A"),
})

MOSS = (92, 118, 70)

# 背の麦の穂の縫い取り（法衣。'#' は麦わら色の糸、'@' は明るい糸）
WHEAT = ("..#..",
         ".#@#.",
         "..#..",
         ".#@#.",
         "..#..",
         "..#..")


class GrassPaint:
    def paint_gl_quilt(self, c):
        """綿入れ：生成りの布に、菱目の縫い目（tags: quilt = 目の大きさ）。縫い目の間はふくらんで明るい。"""
        tags = c.el.tags
        tone = tags.get("base", 4.2) + (self.tex(c, 401) - 0.5) * 0.25 + self.bevel(c, up=0.7, down=0.8)
        step = tags.get("quilt")
        if step and c.face.d not in ("up", "down"):
            a = (c.i + c.j) % step == 0
            b = (c.i - c.j) % step == 0
            tone += -1.0 if (a or b) else 0.3
        return pick(RAMPS["gl_quilt"], tone)

    def paint_gl_cream(self, c):
        return self.cloth(c, "gl_cream", 4.3)

    def paint_gl_grass(self, c):
        return self.cloth(c, "gl_grass", 3.8)

    def paint_gl_wool(self, c):
        """ツノモフの毛：白くふわふわ。明るい点とくぼみがまだらに散る。"""
        tone = 4.6 + (self.tex(c, 411) - 0.5) * 0.9 + (self.blob(c, 1.5, 412) - 0.5) * 0.6 + self.bevel(c, up=0.6, down=0.9)
        return pick(RAMPS["gl_wool"], tone)

    def paint_gl_leather(self, c):
        tags = c.el.tags
        tone = self.std(c, "gl_leather", base=tags.get("base", 3.4), noise=0.25, blob=0.25, up=0.9, down=0.7)
        if tags.get("stitch") and c.face.d not in ("up", "down"):
            d = c.edge_dist()
            if min(d.values()) == 1 and (c.i + c.j) % 2 == 0:
                tone += 1.0   # ふちの縫い目
        return pick(RAMPS["gl_leather"], tone)

    def paint_gl_horn(self, c):
        """ツノモフの柔らかな角・欠けた牙：象牙色。角は1段ごとに細い節。"""
        tone = 4.3 + self.bevel(c, up=1.2, down=0.9)
        if c.el.tags.get("ridges") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.8
        return pick(RAMPS["gl_horn"], tone)

    def paint_gl_amber(self, c):
        tone = 4.2 + self.bevel(c, up=1.4, down=0.8)
        if c.i + c.j == 0:
            tone += 1.2
        return pick(RAMPS["gl_amber"], tone)

    def paint_gl_iron(self, c):
        """苔鉄：緑がかった暗い鉄。上の面に苔のしみ。tags edge で、ふちを明るく。"""
        tags = c.el.tags
        tone = self.std(c, "gl_iron", base=tags.get("base", 3.6), noise=0.2, blob=0.3, up=1.5, down=0.9)
        if tags.get("edge"):
            tone += self.edge(c, 1.2)
        col = pick(RAMPS["gl_iron"], tone)
        if c.n[1] > 0.6 and self.blob(c, 1.0, 420 + self.eid(c)) < 0.2:
            col = MOSS
        return col


class GrassArmorPainter(GrassPaint, RyumonPaint, ArmorPainter):
    pass


def new_armor(name, tex_h=128):
    g = GeoModel(name, 128, tex_h)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    return g


# ================================================================ 重鎧（ナイト）

def build_plate():
    g = new_armor("grassland_plate")
    # 兜：つばの広い苔鉄の鍋兜（鉢・革の鉢巻き・つば・てっぺんのつまみ）と、両わきのツノモフの角の飾り（節のある象牙色）。
    #     下に、菱目の綿入れの頭巾（顔は開ける）
    g.cube(H, "bowl", (-4, 28, -4), (8, 4, 8), "gl_iron", inflate=1.0)
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "gl_leather", inflate=1.15, tags={"stitch": True})
    g.cube(H, "brim", (-7, 28, -7), (14, 1, 14), "gl_iron", tags={"edge": "both", "base": 3.8})
    g.cube(H, "knob", (-0.5, 33, -0.5), (1, 1, 1), "gl_iron", inflate=0.1)
    pair(g, H, H, "horn", (-6.6, 29.4, -0.5), (1, 2, 1), "gl_horn", rot=(0, 0, -22.5), pivot=(-5.4, 29.4, 0),
         tags={"ridges": True})
    pair(g, H, H, "horn_tip", (-7.6, 31.0, -0.5), (1, 1, 1), "gl_horn", inflate=-0.15)
    pair(g, H, H, "coif_side", (-5, 23, -4), (1, 5, 8), "gl_quilt", tags={"quilt": 4})
    g.cube(H, "coif_back", (-4, 23, 4), (8, 5, 1), "gl_quilt", tags={"quilt": 4})
    # 胴：菱目の綿入れ・小さな苔鉄の胸板（ふちが明るい）と背板・革の帯と苔鉄の留め金・草の色の垂れ布（前と後ろ。ふちは麦わら色）
    g.cube(B, "gambeson", (-4, 12, -2), (8, 12, 4), "gl_quilt", inflate=0.75, tags={"quilt": 4})
    g.cube(B, "breastplate", (-3, 17, -3.25), (6, 6, 1), "gl_iron", tags={"edge": "both"})
    g.cube(B, "backplate", (-3, 18, 2.25), (6, 5, 1), "gl_iron", tags={"edge": "both"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "gl_leather", inflate=-0.25, tags={"stitch": True})
    g.cube(B, "buckle", (-1, 11, -3.75), (2, 2, 1), "gl_iron", tags={"base": 4.4})
    g.cube(B, "tabard", (-2.5, 6, -3.1), (5, 5, 1), "gl_grass", tags={"trim": "straw"})
    g.cube(B, "tabard_back", (-2.5, 6, 2.1), (5, 5, 1), "gl_grass", tags={"trim": "straw"})
    # 腕：綿入れの袖・丸い革の肩当て（外へ下がる。上に苔鉄の小板）・革の小手
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "gl_quilt", inflate=0.5, tags={"quilt": 4})
    pair(g, RA, LA, "pauldron", (-9, 21, -3), (5, 3, 6), "gl_leather", rot=(0, 0, -22.5), pivot=(-5, 24, 0),
         tags={"stitch": True})
    pair(g, RA, LA, "pauldron_plate", (-8.5, 23.5, -2), (3, 1, 4), "gl_iron", rot=(0, 0, -22.5), pivot=(-5, 24, 0))
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 3, 5), "gl_leather", inflate=0.12, tags={"stitch": True})
    # 脚：綿入れの脚衣・苔鉄の膝当て・腿の革の帯
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "gl_quilt", inflate=0.5, tags={"quilt": 4})
    pair(g, RL, LL, "knee", (-3.4, 5, -3), (3, 3, 1), "gl_iron", tags={"edge": "both"})
    pair(g, RL, LL, "strap", (-4.4, 9, -2.5), (5, 1, 5), "gl_leather", inflate=0.12)
    # 鉄靴：革の靴・苔鉄のつま先・口の白い毛のふち
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "gl_leather", inflate=0.8)
    pair(g, RB, LB, "toecap", (-3.4, -0.8, -3.7), (3, 2, 1), "gl_iron")
    pair(g, RB, LB, "fluff", (-4.9, 4, -3), (6, 1, 6), "gl_wool", inflate=0.15)
    return g


# ================================================================ 法衣（ウィザード・ヒーラー）

def build_cloth():
    g = new_armor("grassland_cloth")
    # 旅帽：草を編んだ、つばの広い帽子（低い山・広いつば）・草の色のリボン・左の毛の玉
    g.cube(H, "crown", (-4, 32, -4), (8, 2, 8), "straw", inflate=0.6)
    g.cube(H, "brim", (-7, 31, -7), (14, 1, 14), "straw")
    g.cube(H, "ribbon", (-5, 32, -5), (10, 1, 10), "gl_grass", inflate=-0.3)
    g.cube(H, "pompom", (3.7, 32, -2), (2, 2, 2), "gl_wool", inflate=-0.05)
    # 長衣：生成りの毛（背に麦の穂の縫い取り）・草の色の肩掛け（すそは麦わら色）と琥珀の留め具・縄の帯と結晶蜂の針の飾り
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "gl_cream", inflate=0.75, tags={"emblem": (WHEAT, "straw", 3)})
    g.cube(B, "shawl", (-5, 19, -3.5), (10, 4, 7), "gl_grass", tags={"trim": "straw"})
    g.cube(B, "shawl_top", (-4.5, 22, -3), (9, 2, 6), "gl_grass")
    g.cube(B, "clasp", (-0.5, 20.5, -3.85), (1, 1, 1), "gl_amber", inflate=0.05)
    g.cube(B, "placket", (-1, 12, -3.0), (2, 7, 1), "gl_grass", inflate=-0.1, tags={"base": 3.4})
    for k, y in enumerate((17, 14.5)):
        g.cube(B, f"toggle_{k}", (-0.5, y, -3.25), (1, 1, 1), "gl_amber", inflate=-0.05)
    g.cube(B, "rope", (-5, 11, -3), (10, 1, 6), "straw", inflate=0.12)
    g.cube(B, "charm_cord", (-3.5, 9, -3.35), (1, 2, 1), "straw", inflate=-0.32)
    g.cube(B, "charm", (-3.5, 8, -3.4), (1, 1, 1), "gl_amber", inflate=-0.08)
    # 袖：生成りの袖と、草の色の広い袖口（ふちは麦わら色）
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "gl_cream", inflate=0.5)
    pair(g, RA, LA, "cuff", (-9, 11, -3), (6, 2, 6), "gl_grass", tags={"trim": "straw"})
    # 長裾：生成りの裾と、草の色のすそ
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "gl_cream", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "gl_grass", inflate=0.5, tags={"trim": "straw"})
    # 布靴：やわらかな革と、甲の毛の玉
    pair(g, RB, LB, "slipper", (-3.9, 0, -2), (4, 3, 4), "gl_leather", inflate=0.6)
    pair(g, RB, LB, "puff", (-2.4, 2.6, -3.4), (1, 1, 1), "gl_wool", inflate=0.15)
    return g


# ================================================================ 軽装（アーチャー・ローグ・モンク）

def build_light():
    g = new_armor("grassland_light")
    # 耳当て帽：欠け牙の狼の革の帽子（前のつば・てっぺんの毛の玉）・ツノモフの毛の耳当て・額の欠けた牙の飾り
    g.cube(H, "cap", (-4, 29, -4), (8, 3, 8), "gl_leather", inflate=0.9, tags={"stitch": True})
    g.cube(H, "cap_band", (-4, 29, -4), (8, 1, 8), "gl_grass", inflate=1.0)
    g.cube(H, "visor", (-4, 29, -6), (8, 1, 2), "gl_leather", inflate=0.1, tags={"base": 3.0})
    g.cube(H, "tuft", (-1, 33, -1), (2, 1, 2), "gl_wool", inflate=0.25)
    pair(g, H, H, "flap", (-5.25, 24, -2.5), (1, 5, 5), "gl_wool", inflate=0.15)
    g.cube(H, "fang", (-0.5, 30.2, -5.25), (1, 2, 1), "gl_horn", inflate=-0.1)
    # 胴：草の色の上着（すそは麦わら色）・前の開いた革の胴着（前の2枚・背・両わき）・毛の襟・牙の首飾り・革の帯と腰の袋
    g.cube(B, "tunic", (-4, 12, -2), (8, 12, 4), "gl_grass", inflate=0.55, tags={"trim": "straw"})
    pair(g, B, B, "vest", (-4.5, 13, -3), (3, 10, 1), "gl_leather", tags={"stitch": True})
    g.cube(B, "vest_back", (-4.5, 13, 2), (9, 10, 1), "gl_leather", tags={"stitch": True})
    pair(g, B, B, "vest_side", (-5, 13, -2), (1, 10, 4), "gl_leather")
    g.cube(B, "collar", (-4.5, 22, -3), (9, 2, 6), "gl_wool", inflate=0.2)
    g.cube(B, "pendant", (-0.5, 18, -3.4), (1, 2, 1), "gl_horn", inflate=-0.1)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "gl_leather", tags={"base": 2.8})
    g.cube(B, "pouch", (2, 9, -3.75), (2, 2, 1), "gl_leather", tags={"stitch": True})
    # 腕：草の色の袖と、革を巻いた小手
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "gl_grass", inflate=0.4)
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "gl_leather", inflate=0.45)
    # 脚：革の脚絆と、膝の草の色の当て布
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "gl_leather", inflate=0.45)
    pair(g, RL, LL, "knee", (-3.4, 6, -2.75), (3, 2, 1), "gl_grass")
    # 足：軽い革靴と、足首に巻いた草の紐
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "gl_leather", inflate=0.6)
    pair(g, RB, LB, "lace", (-4.4, 2, -2.5), (5, 1, 5), "straw", inflate=0.22)
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.4), (3, 1, 1), "gl_leather", tags={"base": 3.0})
    return g


SETS = {
    "plate": {"build": build_plate, "title": "草原の重鎧（ナイト）", "jobs": "ナイト",
              "pieces": (("鍋兜", "head", "grassland_helm"), ("綿入れ鎧", "chest", "grassland_cuirass"),
                         ("脚当て", "legs", "grassland_greaves"), ("鉄靴", "feet", "grassland_sabatons")),
              "note": "つばの広い苔鉄の鍋兜と、\n両わきのツノモフの角の飾り。\n菱目の綿入れと小さな苔鉄の胸板、\n草の色の垂れ布・丸い革の肩当て。"},
    "cloth": {"build": build_cloth, "title": "草原の法衣（ウィザード・ヒーラー）", "jobs": "ウィザード・ヒーラー",
              "pieces": (("旅帽", "head", "grassland_hat"), ("旅衣", "chest", "grassland_robe"),
                         ("長裾", "legs", "grassland_skirt"), ("布靴", "feet", "grassland_slippers")),
              "note": "草を編んだ、つばの広い旅帽\n（草の色のリボンと毛の玉）。\n生成りの長衣と草の色の肩掛け、\n琥珀の留め具・背の麦の穂。"},
    "light": {"build": build_light, "title": "草原の軽装（アーチャー・ローグ・モンク）", "jobs": "アーチャー・ローグ・モンク",
              "pieces": (("耳当て帽", "head", "grassland_cap"), ("革胴着", "chest", "grassland_vest"),
                         ("革脚絆", "legs", "grassland_leggings"), ("巻き革靴", "feet", "grassland_shoes")),
              "note": "革の帽子と、ツノモフの毛の耳当て\n（額に欠けた牙の飾り）。\n草の色の上着と前の開いた革の胴着、\n毛の襟・牙の首飾り。"},
}


# ================================================================ 書き出し

def paint_armor(g):
    g.pack()
    return g.paint(GrassArmorPainter(g), frames=1)


def preview(g, tex, path, scale=10):
    from render import render_many
    from PIL import Image
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    ims = [render_many([(man, mtex), (g, tex)], yaw=y, pitch=p, scale=scale, size=(260, 440), center=(0, 18, 0))
           for y, p, _ in VIEWS]
    s = Image.new("RGBA", (260 * 4, 440), (40, 44, 52, 255))
    for k, im in enumerate(ims):
        s.alpha_composite(im, (260 * k, 0))
    s.save(path)


def make_armor_sheet(key, g, tex, path):
    import grassland_icons
    from setsheet import make_set_sheet
    cfg = SETS[key]
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    full = [(man, mtex), (g, tex)]
    icons = [(label, grassland_icons.icon(item)) for label, _, item in cfg["pieces"]]
    piece_views = [(label, -145, 14, [(man, mtex), (subset(g, PIECE_BONES[slot]), tex)])
                   for label, slot, _ in cfg["pieces"]]
    items = [
        {"label": "フルセット", "rarity": "コモン・Lv3・" + cfg["jobs"], "note": cfg["note"], "pairs": full,
         "views": [(lab, y, p) for y, p, lab in VIEWS], "icons": icons},
        {"label": "部位ごと", "rarity": "着た場所だけ表示", "note": "", "pairs": full, "views": piece_views,
         "icons": icons, "icon_cell": 40},
    ]
    palette = [
        ("ツノモフの毛・綿入れ・生成り", [RAMPS["gl_wool"][i] for i in (3, 5, 6)] + [RAMPS["gl_quilt"][i] for i in (2, 4, 5)]),
        ("草の色・麦わら", [RAMPS["gl_grass"][i] for i in (2, 4, 5)] + [RAMPS["straw"][i] for i in (2, 4, 6)]),
        ("革・苔鉄・角・琥珀", [RAMPS["gl_leather"][3], RAMPS["gl_leather"][5], RAMPS["gl_iron"][3], RAMPS["gl_iron"][5],
                         RAMPS["gl_horn"][5], RAMPS["gl_amber"][4]]),
    ]
    make_set_sheet(path, cfg["title"], "草原シリーズ（1階の防具）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵", items,
                   palette=palette, row_h=440)


def save_icons(repo):
    import json
    import grassland_icons
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    for name in grassland_icons.NAMES:
        grassland_icons.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        with open(os.path.join(base, "models/item", name + ".json"), "w", encoding="utf-8") as fp:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}}, fp,
                      ensure_ascii=False, indent=2)
            fp.write("\n")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_grassland"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    for key in SETS:
        g = SETS[key]["build"]()
        frames = paint_armor(g)
        used = max(c.uv[1] + c.block()[1] for c in g.elements)
        print(g.name, "部品", len(g.elements), "絵の使った高さ", used, "/", g.tex_h)
        preview(g, frames[0], os.path.join(out, "grassland_%s_preview.png" % key))
        if preview_only:
            continue
        g.save(repo, "armor", frames)
        make_armor_sheet(key, g, frames[0], os.path.join(repo, "docs/gear", "grassland_%s_sheet.png" % key))
    if not preview_only:
        save_icons(repo)


if __name__ == "__main__":
    main()
