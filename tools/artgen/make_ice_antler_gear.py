"""氷角シリーズ（7階「氷の森林」の職業ごとの装備。コモン）の見た目：6職業の防具（GeckoLib）と武器7・盾（11月30日【補完】）。

  python3 tools/artgen/make_ice_antler_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で足した7階のシリーズ。
シリーズの印（氷の森林の生きものから）：枝分かれした**氷角**（氷角鹿の角。淡い氷の青）・**鏡氷**（白銀に、ななめの映り込み）・
**つらら蝙蝠の翼の革**（夜の色。骨の筋と、波打つふち）・**プリズムの欠片**（見る向きで色が変わる）・鹿革。
6階の霜銀シリーズ（雪と毛皮と雪の結晶）・10階の女王シリーズ（冠とオーロラ）とは、形（角と翼）で分ける：
  ナイト    ＝鏡氷の兜の両わきから大きく立つ、枝分かれした氷角・肩当ての外の角の枝・下の蝙蝠の翼の革
  ウィザード＝蝙蝠の翼の革の頭巾（顔のまわりは鏡氷）と額のプリズム・肩から下がる翼の肩掛け・胸の鏡氷の板
  ヒーラー  ＝白い鹿革の頭巾の上の小さな氷角の冠と額のプリズムの雫・肩から下がる氷角の色の二本の帯
  アーチャー＝子鹿のような短い氷角の、斑点のある鹿革の頭巾・鏡氷の胸当て・氷角の矢の矢筒・長靴の角の飾り
  ローグ    ＝蝙蝠のとがった耳の頭巾と鏡氷の目の覆い・肩の鏡氷のかけら・プリズムの色の腰の布
  モンク    ＝額に氷角の短い枝を三本並べた鉢巻・淡い氷の色の道着とプリズムの珠の数珠
武器：剣（二本の角の鍔）・大剣（枝分かれした角の鍔）・杖（枝を交互に出す角の杖とプリズム）・鈴杖（ふたまたの角のあいだの
プリズムの鈴）・弓（二本の氷角の腕）・双短剣（蝙蝠の翼の鍔）・籠手（拳の角の枝）・盾（鏡氷の凧形と角の紋）。
仕様書：docs/gear/ice_antler.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
from make_gear_ancient_stone import weapon_display  # noqa: E402
from make_gear_phase6 import display as phase6_display, BOW_STRING_X  # noqa: E402
import floor_gear_art as fga  # noqa: E402

CREDIT = "AMEMARU: 氷角シリーズ（11月30日。tools/artgen/make_ice_antler_gear.py で生成）"
PREFIX = "ice_antler"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "ia_mirror": ramp("#4E5A6C", "#6C7A8E", "#8C9AAE", "#AEBBCC", "#CCD7E4", "#E6EDF4", "#FFFFFF"),
    "ia_antler": ramp("#4E7EA6", "#6A98BE", "#8CB4D6", "#AECDE8", "#CFE6F6", "#E8F4FC", "#FFFFFF"),
    "ia_bat": ramp("#0C1018", "#141A26", "#1E2636", "#2A3448", "#38445C", "#4A5874", "#5E6E8E"),
    "ia_hide": ramp("#7C8088", "#989CA4", "#B4B8C0", "#CDD1D8", "#E1E4E9", "#F0F2F5", "#FFFFFF"),
    "ia_fawn": ramp("#4A3A30", "#64503F", "#80684F", "#9C8262", "#B89C78", "#D0B692", "#E6D0B0"),
    "ia_ice": ramp("#5E7486", "#7A90A2", "#98ACBC", "#B6C8D4", "#D0DEE8", "#E6EEF4", "#F8FBFD"),
})
PRISM = [hexc(h) for h in ("#FF8FCF", "#7FE3FF", "#B39BFF", "#FFE27A")]


class AntlerPaint:
    def paint_ia_mirror(self, c):
        """鏡氷：なめらかな白銀に、ななめの明るい映り込みの帯（7点ごとに2点の幅）。"""
        tone = c.el.tags.get("base", 4.0) + self.bevel(c, up=1.4, down=1.0) + (self.tex(c, 471) - 0.5) * 0.15
        band = (c.i + c.j + self.eid(c)) % 7
        if band == 0:
            tone += 1.4
        elif band == 1:
            tone += 0.7
        return pick(RAMPS["ia_mirror"], tone)

    def paint_ia_antler(self, c):
        """氷角：淡い氷の青。横に細い節、先ほど白い。"""
        tone = 4.1 + self.bevel(c, up=1.3, down=0.9) + (self.tex(c, 472) - 0.5) * 0.3
        if c.face.d not in ("up", "down") and c.j % 3 == 2:
            tone -= 0.6
        if c.face.d not in ("up", "down") and c.edge_dist()["top"] == 0:
            tone += 0.8
        return pick(RAMPS["ia_antler"], tone)

    def paint_ia_bat(self, c):
        """つらら蝙蝠の翼の革：夜の色に、翼の骨の明るい筋（tags bones）。tags scallop で、すそを波打たせる（3点ごとに1点ぬく）。"""
        tags = c.el.tags
        if tags.get("scallop") and c.face.d not in ("up", "down") and c.edge_dist()["bottom"] == 0 and c.i % 3 == 1:
            return None
        tone = tags.get("base", 3.4) + (self.tex(c, 473) - 0.5) * 0.2 + self.bevel(c, up=0.9, down=0.7)
        if tags.get("bones") and c.face.d not in ("up", "down") and c.i % 3 == 0:
            tone += 1.4
        return pick(RAMPS["ia_bat"], tone)

    def paint_ia_prism(self, c):
        """プリズムの欠片：見る向きで色が変わる（桃・水・藤・黄の淡い色が、ななめにずれて並ぶ）。"""
        col = PRISM[(c.i + c.j + self.eid(c)) % len(PRISM)]
        if c.W > 1 and c.H > 1 and c.i + c.j == 0:
            return (255, 255, 255)  # 大きな面だけ、角に白いきらめき
        return col

    def paint_ia_hide(self, c):
        return self.cloth(c, "ia_hide", 4.7)

    def paint_ia_fawn(self, c):
        """鹿革。tags spots で、子鹿の白い斑点をまばらに。"""
        col = self.cloth(c, "ia_fawn", 3.8)
        if c.el.tags.get("spots") and c.face.d not in ("up", "down") and self.tex(c, 474) < 0.07:
            return pick(RAMPS["ia_hide"], 5.2)
        return col

    def paint_ia_ice(self, c):
        return self.cloth(c, "ia_ice", 4.3)


class AntlerArmorPainter(AntlerPaint, RyumonPaint, ArmorPainter):
    pass


class AntlerWeaponPainter(AntlerPaint, RyumonPaint, Painter):
    pass


def hood(g, mat, tags=None):
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


def antler(g, name, x, y, scale=1.0):
    """頭の右の横から立つ、枝分かれした氷角（左には写す）。x,y は根もと（右の側。体の右は −x）。"""
    h1 = max(2, int(round(4 * scale)))
    pair(g, H, H, name + "_beam", (x - 0.5, y, -0.5), (1, h1, 1), "ia_antler", rot=(0, 0, -22.5), pivot=(x, y, 0))
    tx = x - h1 * 0.383
    ty = y + h1 * 0.924
    pair(g, H, H, name + "_top", (tx - 0.5, ty - 0.3, -0.5), (1, max(2, int(round(3 * scale))), 1), "ia_antler",
         rot=(0, 0, 11.25), pivot=(tx, ty, 0))
    mx = x - h1 * 0.19
    my = y + h1 * 0.46
    pair(g, H, H, name + "_tine", (mx - 0.5, my, -0.5), (1, 2, 1), "ia_antler", rot=(0, 0, 30), pivot=(mx, my, 0))
    pair(g, H, H, name + "_brow", (x - 0.5, y + 0.5, -2.4), (1, 1, 2), "ia_antler", inflate=-0.05)


# ================================================================ ナイト

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：鏡氷の兜（映り込み）・暗い覗き穴・両わきから大きく立つ、枝分かれした氷角
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "ia_mirror", inflate=1.0)
    g.cube(H, "visor", (-4, 27, -5.2), (8, 1, 1), "ia_bat", tags={"base": 1.2})
    g.cube(H, "crest", (-0.5, 32.5, -4.5), (1, 1, 9), "ia_antler")
    antler(g, "antler", -5.4, 29.5, 1.25)
    # 胴：鏡氷の胴・胸のプリズム・下の蝙蝠の翼の革の垂れ（波打つすそ・骨の筋）・肩当ての外に並ぶ角の枝
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "ia_mirror", inflate=1.0)
    g.cube(B, "prism", (-0.5, 18, -3.55), (1, 2, 1), "ia_prism", inflate=0.1)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "ia_bat", inflate=-0.2, tags={"base": 2.6})
    g.cube(B, "fauld", (-4.5, 6, -3.4), (9, 5, 1), "ia_bat", tags={"scallop": True, "bones": True})
    g.cube(B, "fauld_back", (-4.5, 6, 2.4), (9, 5, 1), "ia_bat", tags={"scallop": True, "bones": True})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "ia_mirror", inflate=0.6)
    pair(g, RA, LA, "pauldron", (-9.5, 20, -3.5), (5, 3, 7), "ia_mirror", rot=(0, 0, -22.5), pivot=(-5, 24, 0))
    for k, z in enumerate((-2.5, -0.5, 1.5)):
        pair(g, RA, LA, f"tine_{k}", (-9.6, 22.2, z), (1, 2, 1), "ia_antler", rot=(0, 0, -45), pivot=(-9.1, 22.2, z + 0.5))
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "ia_bat", inflate=0.1, tags={"bones": True})
    # 脚：鏡氷の腿と、膝の氷角の板
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "ia_mirror", inflate=0.6)
    pair(g, RL, LL, "knee", (-3.4, 5, -3.1), (3, 3, 1), "ia_antler")
    # 足：鏡氷の鉄靴と、氷角のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "ia_mirror", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 2, 1), "ia_antler")
    return g


# ================================================================ ウィザード

def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 翼頭巾：蝙蝠の翼の革（骨の筋）・顔のまわりの鏡氷の縁・額のプリズム・うしろの角のつめ・うしろへ垂れる、ふちの波打つ翼
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), "ia_bat", tags={"base": 2.8})
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), "ia_bat", tags={"base": 2.8, "bones": True})
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), "ia_bat", tags={"base": 2.8, "bones": True})
    g.cube(H, "brim", (-4, 31, -5.3), (8, 1, 1), "ia_mirror")
    pair(g, H, H, "brim_side", (-5, 23, -5.3), (1, 9, 1), "ia_mirror", inflate=0.05)
    g.cube(H, "prism", (-0.5, 30, -5.45), (1, 1, 1), "ia_prism", inflate=0.12)
    pair(g, H, H, "claw", (-5.6, 32.4, 3.0), (1, 2, 1), "ia_antler", rot=(0, 0, -22.5), pivot=(-5.0, 32.4, 3.5))
    g.cube(H, "tail", (-3, 18, 4.5), (6, 6, 1), "ia_bat", tags={"scallop": True, "bones": True, "base": 4.0})
    # 長衣：夜の色（まん中に鏡氷の線）・胸の鏡氷の板・両肩から下がる、明るい翼の肩掛け（骨の筋・波打つすそ）
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "ia_bat", inflate=0.75, tags={"base": 2.4})
    g.cube(B, "placket", (-0.5, 11.5, -3.0), (1, 5, 1), "ia_mirror", inflate=-0.1)
    g.cube(B, "plate", (-2, 16, -3.3), (4, 5, 1), "ia_mirror")
    g.cube(B, "plate_prism", (-0.5, 17.5, -3.55), (1, 2, 1), "ia_prism", inflate=0.1)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "ia_mirror", inflate=0.12, tags={"base": 3.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ia_bat", inflate=0.5, tags={"base": 2.4})
    pair(g, RA, LA, "wing", (-10, 15, -3.0), (5, 8, 6), "ia_bat", inflate=-0.1,
         tags={"scallop": True, "bones": True, "base": 4.2})
    pair(g, RA, LA, "wing_claw", (-10.4, 22.6, -0.5), (1, 2, 1), "ia_antler", rot=(0, 0, -22.5), pivot=(-9.9, 22.6, 0))
    # 下衣：夜の色の長い裾（すそは翼のふちのように波打つ）
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "ia_bat", inflate=0.75, tags={"base": 2.4})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "ia_bat", inflate=0.5, tags={"scallop": True, "bones": True, "base": 4.0})
    # 布靴：夜の色と、鏡氷の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "ia_bat", inflate=0.6, tags={"base": 2.6})
    pair(g, RB, LB, "clip", (-2.4, 1.5, -3.2), (1, 1, 1), "ia_mirror")
    return g


# ================================================================ ヒーラー

def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 白頭巾：白い鹿革（ふちは氷角の色）・頭の上の、枝を出す小さな氷角の冠・額のプリズムの雫
    hood(g, "ia_hide", tags={"trim": "ia_antler"})
    pair(g, H, H, "crown", (-3.3, 32.5, -0.5), (1, 3, 1), "ia_antler", rot=(0, 0, -22.5), pivot=(-2.8, 32.5, 0))
    pair(g, H, H, "crown_tine", (-4.6, 34.0, -0.5), (1, 1, 1), "ia_antler", rot=(0, 0, -45), pivot=(-4.1, 34.0, 0))
    g.cube(H, "crown_mid", (-0.5, 32.5, -0.5), (1, 3, 1), "ia_antler")
    g.cube(H, "crown_band", (-3, 32.2, -1.0), (6, 1, 2), "ia_antler", inflate=-0.1)
    g.cube(H, "drop", (-0.5, 28.6, -5.45), (1, 2, 1), "ia_prism", inflate=0.05)
    # 白法衣：白い鹿革・肩から下がる氷角の色の二本の帯（ストラ）・胸のプリズムの首飾り・すその小さな角の飾り・夜の色の帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "ia_hide", inflate=0.75, tags={"trim": "ia_antler"})
    pair(g, B, B, "stole", (-3.0, 12, -3.0), (1, 12, 1), "ia_antler", inflate=-0.05)
    g.cube(B, "cord", (-2.0, 20, -3.0), (4, 1, 1), "ia_mirror", inflate=-0.3)
    g.cube(B, "pendant", (-0.5, 17.6, -3.35), (1, 2, 1), "ia_prism", inflate=0.08)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "ia_bat", inflate=0.12)
    for k, x in enumerate((-1.5, 0.5)):
        g.cube(B, f"charm_{k}", (x, 9.0, -3.3), (1, 2, 1), "ia_antler", inflate=-0.12)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ia_hide", inflate=0.5)
    pair(g, RA, LA, "cuff", (-9, 11, -3), (6, 2, 6), "ia_hide", tags={"trim": "ia_antler"})
    # 白下衣：すそを氷角の色と夜の色で縁どった長い下衣
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "ia_hide", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "ia_hide", inflate=0.5, tags={"trim": "ia_bat", "trim_top": "ia_antler"})
    # 白靴：鹿革と鏡氷の留め金
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "ia_hide", inflate=0.6)
    pair(g, RB, LB, "clasp", (-2.4, 1.5, -3.2), (1, 1, 1), "ia_mirror")
    return g


# ================================================================ アーチャー

def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 角帽：子鹿の斑点のある鹿革の頭巾（白い毛皮のふち）と、頭の上の子鹿のような短い氷角二本
    g.cube(H, "cap", (-4, 28, -4), (8, 4, 8), "ia_fawn", inflate=0.9, tags={"spots": True, "trim": "ia_hide"})
    pair(g, H, H, "flap", (-5.1, 24, -2), (1, 4, 4), "ia_fawn", tags={"base": 3.4})
    pair(g, H, H, "prong", (-3, 32.6, -0.5), (1, 2, 1), "ia_antler", rot=(0, 0, -11.25), pivot=(-2.5, 32.6, 0))
    pair(g, H, H, "prong_tip", (-3.6, 34.4, -1.2), (1, 1, 1), "ia_antler", inflate=-0.1)
    # 狩り胴着：子鹿の斑点のある鹿革・鏡氷の胸当て・夜の色の帯・背の矢筒と氷角の矢じり
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "ia_fawn", inflate=0.6, tags={"spots": True})
    g.cube(B, "breast", (-3, 15, -3.1), (6, 6, 1), "ia_mirror")
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "ia_bat", tags={"base": 2.6})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "ia_fawn", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 3.2})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"arrow_{k}", (x, 22, 3.1), (1, 1, 1), "ia_antler", inflate=-0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ia_fawn", inflate=0.45)
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "ia_mirror", inflate=0.1)
    # 革脚絆：鹿革と、膝の鏡氷
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "ia_fawn", inflate=0.45)
    pair(g, RL, LL, "knee", (-3.4, 6, -2.8), (3, 2, 1), "ia_mirror")
    # 長靴：ひざ下までの鹿革と、外の氷角の小さな枝
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "ia_fawn", inflate=0.7)
    pair(g, RB, LB, "cuff", (-4.4, 5, -2.5), (5, 1, 5), "ia_hide", inflate=0.25)
    pair(g, RB, LB, "tine", (-5.1, 2, -0.5), (1, 2, 1), "ia_antler", rot=(0, 0, -22.5), pivot=(-4.6, 2, 0))
    return g


# ================================================================ ローグ

def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 蝙蝠頭巾：翼の革の頭巾と、頭の上の蝙蝠のとがった耳・目のまわりの鏡氷の覆い（暗い目の穴）
    hood(g, "ia_bat", tags={"bones": True})
    for k, (w, x) in enumerate(((3, -4.5), (2, -4.2), (1, -3.9))):
        pair(g, H, H, f"ear_{k}", (x, 33 + k, -1), (w, 1, 1), "ia_bat", rot=(0, 0, -15), pivot=(-3.0, 33, -0.5),
             tags={"base": 3.0 + k * 0.5})
    pair(g, H, H, "ear_in", (-3.9, 33, -1.2), (1, 1, 1), "ia_prism", rot=(0, 0, -15), pivot=(-3.0, 33, -0.5), inflate=-0.1)
    g.cube(H, "mask", (-4, 26.5, -5.1), (8, 2, 1), "ia_mirror")
    pair(g, H, H, "eye", (-3, 27, -5.35), (2, 1, 1), "ia_bat", tags={"base": 0.8})
    # 黒装束：夜の色・肩の鏡氷のかけら・プリズムの色の腰の布と垂れ
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "ia_bat", inflate=0.6, tags={"base": 3.0})
    pair(g, RA, LA, "shard", (-8.8, 21.5, -1.5), (2, 3, 3), "ia_mirror", rot=(0, 0, -22.5), pivot=(-6, 23, 0))
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "ia_prism", inflate=0.05)
    g.cube(B, "sash_tail", (2.5, 7, -3.6), (1, 4, 1), "ia_prism")
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ia_bat", inflate=0.45, tags={"base": 3.0, "bones": True})
    pair(g, RA, LA, "wrist", (-8.5, 12, -2.5), (5, 2, 5), "ia_mirror", inflate=0.05)
    # 黒脚絆：すねの鏡氷の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "ia_bat", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "ia_mirror")
    # 足袋：夜の色と鏡氷の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "ia_bat", inflate=0.6, tags={"toe_split": True, "base": 2.6})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "ia_mirror", inflate=0.05)
    return g


# ================================================================ モンク

def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：夜の色と、額に並べた氷角の短い枝三本
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "ia_bat", inflate=1.05)
    for k, (x, h) in enumerate(((-2.0, 2), (-0.5, 3), (1.0, 2))):
        g.cube(H, f"tine_{k}", (x, 28.6, -5.4), (1, h, 1), "ia_antler", inflate=-0.05)
    for k, x in enumerate((-2.0, 1.0)):
        g.cube(H, f"tail_{k}", (x, 23, 4.7), (1, 5, 1), "ia_bat", inflate=0.05)
    # 道着：淡い氷の色（打ち合わせは夜の色）・夜の色の帯・プリズムの珠の数珠（V の字）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "ia_ice", inflate=0.6, tags={"lapel": "ia_bat"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "ia_bat", inflate=-0.2)
    for k, (x, y) in enumerate(((-3.0, 22.4), (-2.3, 21.1), (-1.3, 20.0), (0.0, 19.4), (1.3, 20.0), (2.3, 21.1), (3.0, 22.4))):
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.3), (1, 1, 1), "ia_prism", inflate=0.12 if k == 3 else 0.02)
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "ia_ice", inflate=0.45)
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "ia_bat", inflate=0.4, tags={"bones": True})
    # 袴：夜の色のひだと、鏡氷のすそ
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "ia_bat", inflate=0.8, tags={"pleats": True, "base": 3.0})
    pair(g, RL, LL, "hem", (-4.6, 2, -2.7), (5, 1, 5), "ia_mirror", inflate=0.2)
    # 草鞋：鏡氷の底と夜の色の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "ia_mirror", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "ia_bat")
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "ia_bat", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "氷角の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "鏡氷の兜の両わきから大きく立つ、\n枝分かれした氷角。\n肩当ての外に並ぶ角の枝、\n下の蝙蝠の翼の革の垂れ。"},
    "wizard": {"build": build_wizard, "title": "氷角の法衣（ウィザード）",
               "pieces": (("翼頭巾", "head", PREFIX + "_wizard_hat"), ("長衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "蝙蝠の翼の革の頭巾（顔のまわりは鏡氷）と\n額のプリズム・うしろへ垂れる翼。\n両肩から下がる明るい翼の肩掛け、\n胸の鏡氷の板。"},
    "healer": {"build": build_healer, "title": "氷角の白法衣（ヒーラー）",
               "pieces": (("白頭巾", "head", PREFIX + "_healer_hood"), ("白法衣", "chest", PREFIX + "_healer_robe"),
                          ("白下衣", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い鹿革の頭巾の上の\n枝を出す小さな氷角の冠と、額のプリズムの雫。\n肩から下がる氷角の色の二本の帯、\n胸のプリズムの首飾り。"},
    "archer": {"build": build_archer, "title": "氷角の狩り装束（アーチャー）",
               "pieces": (("角帽", "head", PREFIX + "_archer_cap"), ("狩り胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("革脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "子鹿のような短い氷角の\n斑点のある鹿革の頭巾。\n鏡氷の胸当てと、氷角の矢の矢筒・\n長靴の外の角の枝。"},
    "rogue": {"build": build_rogue, "title": "氷角の黒装束（ローグ）",
              "pieces": (("蝙蝠頭巾", "head", PREFIX + "_rogue_mask"), ("黒装束", "chest", PREFIX + "_rogue_garb"),
                         ("黒脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "蝙蝠のとがった耳の頭巾と、\n目のまわりの鏡氷の覆い。\n肩の鏡氷のかけら、\nプリズムの色の腰の布。"},
    "monk": {"build": build_monk, "title": "氷角の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額に氷角の短い枝を三本並べた鉢巻。\n淡い氷の色の道着と\nプリズムの珠の数珠。\n鏡氷のすその夜の色の袴。"},
}


# ================================================================ 武器（持ち方と大きさは流紋・霜銀と同じ）

def build_sword():
    m = JavaModel(PREFIX + "_sword", 64, 64)
    m.box("pommel", (7.3, -3.0, 7.3), (8.7, -1.6, 8.7), "ia_prism")
    m.box("grip", (7.4, -1.6, 7.4), (8.6, 3.6, 8.6), "ia_bat", tags={"wrap": True})
    m.box("guard", (6.0, 3.8, 7.3), (10.0, 5.0, 8.7), "ia_antler")
    m.box("tine_l", (5.2, 4.6, 7.5), (6.2, 7.6, 8.5), "ia_antler", rot=((6.0, 4.8, 8.0), "z", 22.5))
    m.box("tine_r", (9.8, 4.6, 7.5), (10.8, 7.6, 8.5), "ia_antler", rot=((10.0, 4.8, 8.0), "z", -22.5))
    m.box("blade", (6.5, 5.0, 7.6), (9.5, 19.5, 8.4), "ia_mirror")
    m.box("tip_0", (7.0, 19.5, 7.7), (9.0, 20.75, 8.3), "ia_mirror")
    m.box("tip_1", (7.45, 20.75, 7.75), (8.55, 21.75, 8.25), "ia_mirror", tags={"base": 4.6})
    m.box("tip_2", (7.8, 21.75, 7.8), (8.2, 22.5, 8.2), "ia_antler")
    return m


def build_greatsword():
    m = JavaModel(PREFIX + "_greatsword", 64, 64)
    m.box("pommel", (6.9, -5.5, 6.9), (9.1, -3.0, 9.1), "ia_prism")
    m.box("grip", (7.4, -3.0, 7.4), (8.6, 7.4, 8.6), "ia_bat", tags={"wrap": True})
    m.box("guard", (4.4, 7.4, 7.0), (11.6, 9.0, 9.0), "ia_antler")
    m.box("tine_l0", (3.4, 8.2, 7.4), (4.4, 12.2, 8.6), "ia_antler", rot=((4.4, 8.4, 8.0), "z", 22.5))
    m.box("tine_r0", (11.6, 8.2, 7.4), (12.6, 12.2, 8.6), "ia_antler", rot=((11.6, 8.4, 8.0), "z", -22.5))
    m.box("tine_l1", (4.6, 9.0, 7.5), (5.4, 11.0, 8.5), "ia_antler")
    m.box("tine_r1", (10.6, 9.0, 7.5), (11.4, 11.0, 8.5), "ia_antler")
    m.box("blade", (5.6, 9.0, 7.3), (10.4, 27.0, 8.7), "ia_mirror")
    m.box("ridge", (7.6, 10.0, 7.15), (8.4, 25.5, 8.85), "ia_antler")
    m.box("tip_0", (6.3, 27.0, 7.4), (9.7, 28.5, 8.6), "ia_mirror")
    m.box("tip_1", (7.1, 28.5, 7.5), (8.9, 29.75, 8.5), "ia_mirror", tags={"base": 4.6})
    m.box("tip_2", (7.7, 29.75, 7.7), (8.3, 30.5, 8.3), "ia_antler")
    return m


def build_staff():
    """枝を左右へ交互に出す、一本の氷角の杖。てっぺんにプリズムの欠片。"""
    m = JavaModel(PREFIX + "_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.5, 8.6), "ia_mirror")
    m.box("shaft", (7.6, -6.5, 7.6), (8.4, 23.5, 8.4), "ia_antler")
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "ia_bat", tags={"wrap": True})
    for k, y in enumerate((-5.0, 7.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "ia_mirror")
    for k, (y, side) in enumerate(((13.0, -1), (16.0, 1), (19.0, -1), (21.5, 1))):
        x0 = 8.0 + side * 0.3
        if side < 0:
            m.box(f"branch_{k}", (x0 - 3.0, y, 7.6), (x0, y + 0.9, 8.4), "ia_antler", rot=((x0, y, 8.0), "z", -45.0))
        else:
            m.box(f"branch_{k}", (x0, y, 7.6), (x0 + 3.0, y + 0.9, 8.4), "ia_antler", rot=((x0, y, 8.0), "z", 45.0))
    m.box("gem", (7.1, 23.5, 7.1), (8.9, 26.0, 8.9), "ia_prism")
    m.box("gem_tip", (7.6, 26.0, 7.6), (8.4, 26.8, 8.4), "ia_prism")
    return m


def build_bell_staff():
    """ふたまたの氷角のあいだに、鏡氷の横木から吊ったプリズムの鈴。"""
    m = JavaModel(PREFIX + "_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "ia_mirror")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 16.5, 8.4), "ia_antler")
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "ia_hide", tags={"wrap": True})
    m.box("fork", (6.6, 16.0, 7.4), (9.4, 17.0, 8.6), "ia_antler")
    m.box("beam_l", (5.8, 16.5, 7.5), (6.8, 24.0, 8.5), "ia_antler", rot=((6.8, 16.5, 8.0), "z", 22.5))
    m.box("beam_r", (9.2, 16.5, 7.5), (10.2, 24.0, 8.5), "ia_antler", rot=((9.2, 16.5, 8.0), "z", -22.5))
    m.box("tine_l", (2.8, 20.6, 7.6), (3.6, 22.6, 8.4), "ia_antler")
    m.box("tine_r", (12.4, 20.6, 7.6), (13.2, 22.6, 8.4), "ia_antler")
    m.box("bar", (5.0, 21.4, 7.6), (11.0, 22.2, 8.4), "ia_mirror")
    m.box("hanger", (7.7, 20.4, 7.7), (8.3, 21.4, 8.3), "ia_mirror")
    m.box("bell_top", (7.1, 19.6, 7.1), (8.9, 20.4, 8.9), "ia_prism")
    m.box("bell", (6.6, 18.0, 6.6), (9.4, 19.6, 9.4), "ia_prism")
    m.box("bell_lip", (6.3, 17.5, 6.3), (9.7, 18.0, 9.7), "ia_antler")
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。二本の氷角の腕と、弭の近くの角の枝。"""
    m = JavaModel(PREFIX + "_bow", 64, 64)
    m.box("grip", (7.0, 0, 7.2), (8.8, 5, 8.8), "ia_bat", tags={"wrap": True})
    m.box("rest", (8.8, 2.0, 7.5), (9.4, 3.0, 8.5), "ia_prism")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.65, y0, 7.35), (x + 0.65, y1, 8.65), "ia_antler")
        m.box(f"lower_{k}", (x - 0.65, -y1 + 5, 7.35), (x + 0.65, -y0 + 5, 8.65), "ia_antler")
    # 弭の近くの角の枝：腕の背（−x）の面から、外へ傾いて伸びる
    m.box("tine_top", (7.95, 14.0, 7.6), (8.75, 16.75, 8.4), "ia_antler", rot=((8.75, 14.0, 8.0), "z", 22.5))
    m.box("tine_bottom", (7.95, -11.75, 7.6), (8.75, -9.0, 8.4), "ia_antler", rot=((8.75, -9.0, 8.0), "z", -22.5))
    m.box("tip_top", (9.9, 19.0, 7.5), (11.1, 20.4, 8.5), "ia_antler", tags={"base": 4.6})
    m.box("tip_bottom", (9.9, -15.4, 7.5), (11.1, -14.0, 8.5), "ia_antler", tags={"base": 4.6})
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "ia_hide")
    return m


def build_daggers():
    """大きさは流紋の双短剣と同じ。鏡氷の細い刃と、つらら蝙蝠の翼の形の鍔（骨の筋）。"""
    m = JavaModel(PREFIX + "_daggers", 64, 64)
    m.box("pommel", (7.3, -2.6, 7.3), (8.7, -1.2, 8.7), "ia_prism")
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "ia_bat", tags={"wrap": True})
    m.box("guard", (6.8, 4.0, 7.4), (9.2, 4.8, 8.6), "ia_mirror")
    m.box("wing_l", (4.4, 4.0, 7.6), (6.8, 5.8, 8.4), "ia_bat", tags={"bones": True}, rot=((6.8, 4.4, 8.0), "z", -22.5))
    m.box("wing_r", (9.2, 4.0, 7.6), (11.6, 5.8, 8.4), "ia_bat", tags={"bones": True}, rot=((9.2, 4.4, 8.0), "z", 22.5))
    for k, (x0, y0, x1, y1, z) in enumerate(((6.9, 4.8, 9.1, 9.5, 0.32), (7.15, 9.5, 8.85, 13.0, 0.3),
                                             (7.4, 13.0, 8.6, 15.75, 0.26), (7.7, 15.75, 8.3, 17.75, 0.2))):
        m.box(f"blade_{k}", (x0, y0, 8 - z), (x1, y1, 8 + z), "ia_mirror")
    m.box("tip", (7.85, 17.75, 7.85), (8.15, 18.5, 8.15), "ia_antler")
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。翼の革の籠手・鏡氷の口と拳の板・拳の上の氷角の短い枝。"""
    m = JavaModel(PREFIX + "_gauntlets", 64, 64)
    m.box("cuff", (5.3, 4.0, 5.3), (10.7, 6.0, 10.7), "ia_mirror")
    m.box("mitt", (5.6, 6.0, 5.6), (10.4, 10.4, 10.4), "ia_bat", tags={"bones": True})
    m.box("thumb", (10.4, 7.0, 6.4), (11.3, 9.4, 8.4), "ia_bat")
    m.box("knuckles", (5.35, 9.4, 5.35), (10.65, 11.0, 10.65), "ia_mirror")
    for k, x in enumerate((5.8, 7.5, 9.2)):
        m.box(f"tine_{k}", (x, 10.4, 4.9), (x + 1.0, 12.0, 5.9), "ia_antler")
    m.box("back_plate", (6.4, 6.8, 5.1), (9.6, 9.0, 5.6), "ia_mirror")
    m.box("prism", (7.5, 7.4, 4.8), (8.5, 8.4, 5.1), "ia_prism")
    return m


def build_shield():
    """鏡氷の凧形の盾（上が広く、下がとがる）。表（+z）に、枝分かれした氷角の紋と、まん中のプリズム。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((4.5, 7.5, 5.5), (-1.0, 4.5, 6.0), (-4.0, -1.0, 4.75), (-6.0, -4.0, 3.25), (-7.5, -6.0, 1.75))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "ia_mirror")
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "ia_antler")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "ia_antler")
    m.box("rim_top", (-5.5, 7.5, 0.9), (5.5, 8.0, 2.9), "ia_antler")
    m.box("rim_bottom", (-1.75, -8.0, 0.9), (1.75, -7.5, 2.9), "ia_antler")
    # 表：氷角の紋（縦の幹と、左右へ開く枝）と、まん中のプリズム
    m.box("beam", (-0.5, -5.0, 2.75), (0.5, 5.5, 3.15), "ia_antler")
    for k, (y, ang) in enumerate(((0.5, 45.0), (3.0, 45.0))):
        m.box(f"branch_l_{k}", (-3.5, y, 2.75), (-0.5, y + 0.9, 3.1), "ia_antler", rot=((-0.5, y, 2.9), "z", -ang))
        m.box(f"branch_r_{k}", (0.5, y, 2.75), (3.5, y + 0.9, 3.1), "ia_antler", rot=((0.5, y, 2.9), "z", ang))
    m.box("prism", (-1.0, -2.5, 2.75), (1.0, -0.5, 3.35), "ia_prism")
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "ia_bat")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "ia_bat")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "ia_bat", tags={"wrap": True, "base": 4.0})
    return m


WEAPONS = (
    (build_sword, "sword", lambda: weapon_display("sword"), "氷角の剣（ナイト）",
     "鏡氷の刃（ななめの映り込み）\n左右へ分かれる二本の角の鍔・プリズムの柄頭"),
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "氷角の大剣（ナイト）",
     "幅の広い鏡氷の刃とまん中の角の稜\n枝分かれした角の鍔・プリズムの柄頭"),
    (build_staff, "staff", lambda: weapon_display("staff"), "氷角の杖（ウィザード）",
     "枝を左右へ交互に出す一本の氷角\nてっぺんのプリズムの欠片"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "氷角の鈴杖（ヒーラー）",
     "ふたまたの氷角のあいだに\n鏡氷の横木から吊ったプリズムの鈴"),
    (build_bow, "bow", lambda: phase6_display("bow"), "氷角の弓（アーチャー）",
     "二本の氷角をそのまま腕にした弓\n弭の近くの角の枝・プリズムの矢置き"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "氷角の双短剣（ローグ）",
     "鏡氷の細い刃\nつらら蝙蝠の翼の形の鍔・プリズムの柄頭"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "氷角の籠手（モンク）",
     "翼の革の籠手と鏡氷の板\n拳の上の氷角の短い枝（両手にはめる）"),
)
SHIELD = (build_shield, PREFIX + "_shield", "氷角の盾（ナイト）", "鏡氷の凧形の盾と氷角のふち\n枝分かれした角の紋とプリズム")


def palette():
    return [
        ("鏡氷・氷角", [RAMPS["ia_mirror"][i] for i in (2, 4, 6)] + [RAMPS["ia_antler"][i] for i in (1, 3, 5)]),
        ("つらら蝙蝠の翼・プリズム", [RAMPS["ia_bat"][i] for i in (1, 3, 5)] + PRISM[:3]),
        ("鹿革・淡い氷の色", [RAMPS["ia_hide"][4], RAMPS["ia_hide"][6], RAMPS["ia_fawn"][3], RAMPS["ia_fawn"][5],
                       RAMPS["ia_ice"][3], RAMPS["ia_ice"][5]]),
    ]


def main():
    import ice_antler_icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_ice_antler"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    title = "氷角シリーズ（7階の工房の装備）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵"
    fga.run_armor(repo, out, SETS, AntlerArmorPainter, PREFIX, title, "コモン", 28, ice_antler_icons.icon, palette=palette(),
                  preview_only=preview_only)
    if preview_only:
        return
    fga.save_item_icons(repo, ice_antler_icons.ARMOR_NAMES, ice_antler_icons.icon)
    fga.run_weapons(repo, out, WEAPONS, SHIELD, AntlerWeaponPainter, ice_antler_icons.icon, CREDIT,
                    os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png"), "氷角シリーズの武器と盾（7階）",
                    "コモン（工房で作る）・Lv28｜11月30日【補完】：枝分かれした氷角・鏡氷・つらら蝙蝠の翼・プリズム",
                    "コモン（工房で作る）・Lv28", palette=palette())


if __name__ == "__main__":
    main()
