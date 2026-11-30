"""真鍮シリーズ（5階「古代守護者の祭壇」の職業ごとの装備。コモン）の見た目：6職業の防具（GeckoLib）と武器7・盾（11月30日【補完】）。

  python3 tools/artgen/make_brass_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で足した5階のシリーズ。
シリーズの印（祭壇を守る古代の機械から）：鋲を打った**真鍮**の板と、その**継ぎ目の模様**・暗い**鋼**・**監視眼のレンズ**
（まるいガラスの眼）・**ぜんまい**（巻いたばね）・小さな**翠の核片**・**炭色**の布。
5階のボスのレアの守護者シリーズ（白い石の格子・翠の記録核・角ばった後光）とは、材質（真鍮と鋼とガラス）と見せ場
（レンズの眼とぜんまい）で分け、3階の流紋シリーズ（緑青の青銅・流れる水の筋・歯車）とは、色（黄色い真鍮と炭色）と、
歯車を使わないことで分ける：
  ナイト    ＝鋼の兜に真鍮の面頬と、顔のまん中のレンズの単眼・頭の上の真鍮のひれ・耳のぜんまい・四角い真鍮の大きな肩板
  ウィザード＝炭色の頭巾と真鍮の片眼鏡・前の鋲を打った真鍮の背骨の板・胸のレンズ
  ヒーラー  ＝白い頭巾と、額の上にはね上げた拡大鏡・二列の真鍮のボタンの白い上衣・腰の道具帯（小袋とぜんまい）
  アーチャー＝革の帽子に二つのレンズの真鍮のゴーグル・左の肩の真鍮の板・真鍮のふちの矢筒
  ローグ    ＝顔をおおう真鍮の面と、まるいレンズの両眼・ななめの真鍮の帯と小さな刃の鞘
  モンク    ＝真鍮の鉢金と翠の核片・右の肩の真鍮の肩当て・前腕に巻いたぜんまい
武器：剣（レンズの鍔）・大剣（ぜんまいの鍔と翠の柄頭）・杖（遠眼鏡の筒とレンズ）・鈴杖（ぜんまいの枠の鈴）・弓（弭のぜんまい）・
双短剣（翠の柄頭）・籠手（手首のぜんまいと甲のレンズ）・盾（縦長の防衛兵の盾と大きなレンズの眼）。仕様書：docs/gear/brass.md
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

CREDIT = "AMEMARU: 真鍮シリーズ（11月30日。tools/artgen/make_brass_gear.py で生成）"
PREFIX = "brass"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "br_brass": ramp("#3A2A0E", "#5A4416", "#7E6222", "#A28232", "#C4A248", "#DEC06A", "#F2DC98"),
    "br_iron": ramp("#14161A", "#1E2126", "#2A2E35", "#373C45", "#474D57", "#5C636E", "#767E8A"),
    "br_lens": ramp("#1E3A52", "#2C5676", "#3E7698", "#5E9CBC", "#8CC2DA", "#BFE2F0", "#EEF9FF"),
    "br_jade": ramp("#0B3A24", "#11563A", "#1A7A52", "#26A06C", "#48C488", "#86E2AE", "#C8F6DC"),
    "br_cloth": ramp("#16171A", "#202226", "#2C2F34", "#393D43", "#484D54", "#5B6169", "#71777F"),
    "br_white": ramp("#86827A", "#A29E95", "#BDB9AF", "#D4D0C7", "#E6E2DA", "#F2EFE9", "#FFFFFF"),
    "br_leather": ramp("#22160E", "#352218", "#4A3022", "#60402E", "#78523A", "#92684A", "#AE805E"),
})


class BrassPaint:
    def paint_br_brass(self, c):
        """真鍮：黄色い金属。tags seams で、古代の継ぎ目の模様（間をおいた横の暗い線と、その両はしの鋲）。"""
        tags = c.el.tags
        tone = self.std(c, "br_brass", base=tags.get("base", 4.1), noise=0.12, blob=0.2, up=1.6, down=1.0)
        if c.i + c.j == 0:
            tone += 0.6
        step = tags.get("seams")
        if step and c.face.d not in ("up", "down"):
            if c.j % step == step - 1:
                tone -= 1.2
            elif c.j % step == 0 and c.i in (1, c.W - 2):
                tone += 1.3   # 鋲
        return pick(RAMPS["br_brass"], tone)

    def paint_br_iron(self, c):
        tags = c.el.tags
        tone = self.std(c, "br_iron", base=tags.get("base", 3.8), noise=0.15, blob=0.2, up=1.5, down=0.9)
        if tags.get("edge_bright") and c.face.d not in ("up", "down") and min(c.edge_dist().values()) == 0:
            tone += 0.8
        return pick(RAMPS["br_iron"], tone)

    def paint_br_lens(self, c):
        """監視眼のレンズ：まるいガラス。ふちは暗く、左上に白いつや、まん中ほど明るい。"""
        d = c.edge_dist()
        tone = 4.0 + min(d.values()) * 0.5 + self.bevel(c, up=0.8, down=0.6)
        if (c.i, c.j) in ((1, 1), (0, 0)) and c.W >= 2:
            tone += 1.6
        return pick(RAMPS["br_lens"], tone)

    def paint_br_jade(self, c):
        tone = 4.0 + self.bevel(c, up=1.3, down=0.9)
        if c.i + c.j == 0:
            tone += 1.3
        return pick(RAMPS["br_jade"], tone)

    def paint_br_spring(self, c):
        """ぜんまい（巻いたばね）：真鍮の、明るい線と暗い溝の縞。"""
        tone = 4.6 if c.j % 2 == 0 else 2.4
        if c.face.d in ("up", "down"):
            tone = 3.6
        return pick(RAMPS["br_brass"], tone + (self.tex(c, 461) - 0.5) * 0.3)

    def paint_br_cloth(self, c):
        return self.cloth(c, "br_cloth", 3.5)

    def paint_br_white(self, c):
        tags = c.el.tags
        col = self.cloth(c, "br_white", 4.8)
        buttons = tags.get("buttons")
        if buttons and c.n[2] < -0.6 and c.i in buttons and c.j % 3 == 1:
            col = pick(RAMPS["br_brass"], 4.8)
        return col

    def paint_br_leather(self, c):
        tags = c.el.tags
        tone = self.std(c, "br_leather", base=tags.get("base", 3.6), noise=0.22, blob=0.2, up=0.9, down=0.7)
        if tags.get("stitch") and c.face.d not in ("up", "down"):
            if min(c.edge_dist().values()) == 1 and (c.i + c.j) % 2 == 0:
                tone += 1.0
        return pick(RAMPS["br_leather"], tone)


class BrassArmorPainter(BrassPaint, RyumonPaint, ArmorPainter):
    pass


class BrassWeaponPainter(BrassPaint, RyumonPaint, Painter):
    pass


def hood(g, mat, tags=None):
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


# ================================================================ ナイト

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：鋼の兜・真鍮の面頬（継ぎ目）と顔のまん中のレンズの単眼・頭の上の真鍮のひれ・耳のぜんまい
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "br_iron", inflate=1.0)
    g.cube(H, "face", (-4, 24, -5.3), (8, 6, 1), "br_brass", tags={"seams": 3})
    g.cube(H, "eye_rim", (-1.5, 26.5, -5.6), (3, 3, 1), "br_iron", tags={"edge_bright": True})
    g.cube(H, "eye", (-1, 27, -5.85), (2, 2, 1), "br_lens", inflate=0.05)
    g.cube(H, "fin", (-0.5, 32.5, -4), (1, 2, 9), "br_brass", tags={"seams": 2})
    pair(g, H, H, "ear_coil", (-5.8, 26, -1), (1, 3, 2), "br_spring")
    # 胴：鋼の胴・鋲を打った真鍮の胸板と翠の核片・四角い真鍮の大きな肩板（防衛兵の盾）・鋼の帯と真鍮の留め金・真鍮の草摺
    g.cube(B, "body", (-4, 12, -2), (8, 12, 4), "br_iron", inflate=1.0)
    g.cube(B, "breast", (-3.5, 15, -3.25), (7, 8, 1), "br_brass", tags={"seams": 4})
    g.cube(B, "core", (-0.5, 18, -3.55), (1, 2, 1), "br_jade", inflate=0.1)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "br_iron", inflate=-0.2, tags={"base": 3.0})
    g.cube(B, "buckle", (-1, 11, -3.8), (2, 2, 1), "br_brass")
    pair(g, B, B, "tasset", (-4.5, 8, -3.4), (4, 3, 1), "br_brass", tags={"seams": 3})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "br_iron", inflate=0.6)
    pair(g, RA, LA, "shoulder", (-9.8, 18, -3.6), (5, 6, 7), "br_brass", tags={"seams": 3})
    pair(g, RA, LA, "vambrace", (-8.75, 12, -2.75), (5, 4, 5), "br_brass", inflate=0.1, tags={"seams": 4})
    # 脚：鋼の脚・真鍮の膝当て・すねのぜんまいの輪
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "br_iron", inflate=0.6)
    pair(g, RL, LL, "knee", (-3.4, 5, -3.1), (3, 3, 1), "br_brass")
    pair(g, RL, LL, "shin_coil", (-4.4, 4, -2.5), (5, 1, 5), "br_spring", inflate=0.15)
    # 足：鋼の鉄靴と真鍮のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "br_iron", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 2, 1), "br_brass")
    return g


# ================================================================ ウィザード

def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 頭巾：炭色（顔まわりは真鍮の色の裏地）・真鍮の鉢巻き・右の目の片眼鏡（真鍮の輪とレンズ）と鎖
    hood(g, "br_cloth", tags={"lining": "br_brass"})
    g.cube(H, "band", (-5, 30, -5), (10, 1, 10), "br_brass", inflate=0.1)
    g.cube(H, "monocle_rim", (-3.6, 26.3, -5.3), (2, 2, 1), "br_brass")
    g.cube(H, "monocle", (-3.1, 26.8, -5.55), (1, 1, 1), "br_lens", inflate=0.12)
    g.cube(H, "monocle_chain", (-4.4, 24.5, -4.9), (1, 2, 1), "br_brass", inflate=-0.35)
    # 長衣：炭色・前の鋲を打った真鍮の背骨の板・胸のレンズの飾り（真鍮の枠）・炭色の肩掛け（すそは真鍮）
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "br_cloth", inflate=0.75)
    g.cube(B, "spine", (-0.5, 9, -3.0), (1, 10, 1), "br_brass", tags={"seams": 2})
    g.cube(B, "lens_frame", (-1.5, 18.5, -3.3), (3, 3, 1), "br_brass")
    g.cube(B, "lens", (-1, 19, -3.55), (2, 2, 1), "br_lens")
    g.cube(B, "capelet", (-5, 20, -3.5), (10, 3, 7), "br_cloth", tags={"trim": "br_brass"})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "br_iron", inflate=0.15)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "br_cloth", inflate=0.5)
    pair(g, RA, LA, "cuff", (-8.75, 11, -2.75), (5, 2, 5), "br_brass", inflate=0.1)
    # 下衣：炭色の長い裾と、真鍮のすそ
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "br_cloth", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "br_cloth", inflate=0.5, tags={"trim": "br_brass"})
    # 布靴：炭色の布と鋼の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "br_cloth", inflate=0.6, tags={"base": 2.6})
    pair(g, RB, LB, "clip", (-2.4, 1.5, -3.2), (1, 1, 1), "br_iron", tags={"base": 5.0})
    return g


# ================================================================ ヒーラー

def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 白頭巾：真鍮の鉢巻きと、額の上にはね上げた拡大鏡（真鍮の腕とレンズ）
    hood(g, "br_white")
    g.cube(H, "band", (-5, 29, -5), (10, 1, 10), "br_brass", inflate=0.1)
    g.cube(H, "loupe_arm", (-0.5, 30, -5.6), (1, 2, 1), "br_brass", inflate=-0.1)
    g.cube(H, "loupe_rim", (-1.5, 31.5, -6.0), (3, 3, 1), "br_brass", rot=(-22.5, 0, 0), pivot=(0, 31.5, -5.5))
    g.cube(H, "loupe", (-1, 32, -6.25), (2, 2, 1), "br_lens", rot=(-22.5, 0, 0), pivot=(0, 31.5, -5.5))
    # 白い上衣：二列の真鍮のボタン・腰の道具帯（革）と小袋・下がったぜんまい・炭色の襟
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "br_white", inflate=0.75, tags={"buttons": (2, 6)})
    g.cube(B, "collar", (-4.5, 22, -3), (9, 2, 6), "br_cloth")
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "br_leather", inflate=-0.15, tags={"stitch": True})
    pair(g, B, B, "pouch", (-4.5, 9, -3.9), (2, 2, 1), "br_leather", tags={"stitch": True})
    g.cube(B, "coil", (2.5, 8.5, -3.6), (1, 3, 1), "br_spring")
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "br_white", inflate=0.5)
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "br_brass", inflate=0.1)
    # 白下衣：すそを炭色で縁どった長い下衣
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "br_white", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "br_white", inflate=0.5, tags={"trim": "br_cloth"})
    # 白靴：革と真鍮の留め金
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "br_leather", inflate=0.6)
    pair(g, RB, LB, "buckle", (-2.4, 1.5, -3.2), (1, 1, 1), "br_brass")
    return g


# ================================================================ アーチャー

def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # ゴーグル帽：革の帽子・額の真鍮のゴーグル（両眼のレンズ）と革の帯
    g.cube(H, "cap", (-4, 28, -4), (8, 4, 8), "br_leather", inflate=0.9, tags={"stitch": True})
    g.cube(H, "strap", (-4, 28, -4), (8, 1, 8), "br_leather", inflate=1.0, tags={"base": 2.6})
    pair(g, H, H, "goggle", (-3.6, 28.4, -5.4), (3, 2, 1), "br_brass")
    pair(g, H, H, "goggle_lens", (-3.1, 28.9, -5.65), (2, 1, 1), "br_lens", inflate=0.12)
    # 狩り胴着：革・胸の革帯と翠の石・左の肩の真鍮の板（継ぎ目）・背の矢筒（真鍮のふち・鋼の矢じり）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "br_leather", inflate=0.6, tags={"stitch": True})
    g.cube(B, "chest_strap", (-0.5, 10, -3.0), (1, 15, 1), "br_leather", rot=(0, 0, -35), pivot=(0, 17, -2.5),
           tags={"base": 2.4})
    g.cube(B, "strap_stone", (-1.5, 18, -3.4), (1, 1, 1), "br_jade", inflate=0.1)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "br_leather", tags={"base": 2.4})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "br_leather", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    g.cube(B, "quiver_rim", (1, 21, 2.6), (3, 1, 2), "br_brass", inflate=0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"arrow_{k}", (x, 22, 3.1), (1, 1, 1), "br_iron", inflate=-0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 5.0})
    g.cube(LA, "pauldron", (4, 20, -3), (5, 4, 6), "br_brass", rot=(0, 0, 22.5), pivot=(5, 24, 0), tags={"seams": 2})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "br_leather", inflate=0.45)
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "br_brass", inflate=0.1, tags={"seams": 2})
    # 脚：炭色の脚絆と真鍮の膝当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "br_cloth", inflate=0.45)
    pair(g, RL, LL, "knee", (-3.4, 6, -2.8), (3, 2, 1), "br_brass")
    # 長靴：ひざ下までの革と、真鍮の留め金三つ
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "br_leather", inflate=0.7)
    for k, y in enumerate((0.8, 2.2, 3.6)):
        pair(g, RB, LB, f"clasp_{k}", (-4.9, y, -1), (1, 1, 2), "br_brass", inflate=-0.1)
    return g


# ================================================================ ローグ

def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 眼鏡面：炭色の頭巾と、顔をおおう真鍮の面（継ぎ目）・まるいレンズの両眼
    hood(g, "br_cloth")
    g.cube(H, "mask", (-4, 24, -5), (8, 7, 1), "br_brass", tags={"seams": 3})
    pair(g, H, H, "eye_rim", (-3.4, 27, -5.3), (2, 2, 1), "br_iron")
    pair(g, H, H, "eye", (-3.15, 27.25, -5.55), (1, 1, 1), "br_lens", inflate=0.2)
    # 黒装束：炭色・ななめの真鍮の帯（前と後ろ）と、帯の小さな刃の鞘・鋼の帯
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "br_cloth", inflate=0.6, tags={"base": 3.0})
    g.cube(B, "bandolier", (-0.5, 8, -3.0), (1, 18, 1), "br_brass", rot=(0, 0, 35), pivot=(0, 17, -2.5))
    g.cube(B, "bandolier_back", (-0.5, 8, 2.0), (1, 18, 1), "br_brass", rot=(0, 0, -35), pivot=(0, 17, 2.5))
    for k, (x, y) in enumerate(((-2.6, 13.5), (-0.4, 16.6), (1.8, 19.7))):
        g.cube(B, f"sheath_{k}", (x - 0.5, y - 1, -3.45), (1, 2, 1), "br_iron", inflate=-0.05, rot=(0, 0, 35),
               pivot=(x, y, -3.0), tags={"edge_bright": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "br_iron", tags={"base": 3.0})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "br_cloth", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "wrist", (-8.5, 12, -2.5), (5, 2, 5), "br_brass", inflate=0.05)
    # 黒脚絆：すねの真鍮の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "br_cloth", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "br_brass", tags={"seams": 2})
    # 足袋：炭色と鋼の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "br_cloth", inflate=0.6, tags={"toe_split": True, "base": 2.6})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "br_iron", inflate=0.05)
    return g


# ================================================================ モンク

def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢金：炭色の布の鉢巻きと、額の真鍮の板（継ぎ目）・翠の核片・うしろに垂れる布の端
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "br_cloth", inflate=1.05)
    g.cube(H, "plate", (-2.5, 27.4, -5.4), (5, 2, 1), "br_brass", tags={"seams": 2})
    g.cube(H, "core", (-0.5, 27.9, -5.7), (1, 1, 1), "br_jade", inflate=0.05)
    for k, x in enumerate((-2.0, 1.0)):
        g.cube(H, f"tail_{k}", (x, 23, 4.7), (1, 5, 1), "br_cloth", inflate=0.05)
    # 道着：生成り（打ち合わせは炭色）・炭色の帯・右の肩の真鍮の肩当て・前腕に巻いたぜんまい
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "br_white", inflate=0.6, tags={"lapel": "br_cloth"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "br_cloth", inflate=-0.2)
    g.cube(RA, "shoulder", (-9.2, 20, -3), (5, 4, 6), "br_brass", rot=(0, 0, -22.5), pivot=(-5, 24, 0), tags={"seams": 2})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "br_white", inflate=0.45)
    pair(g, RA, LA, "coil", (-8, 12, -2), (4, 5, 4), "br_spring", inflate=0.45)
    # 袴：炭色のひだと、真鍮のすそ
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "br_cloth", inflate=0.8, tags={"pleats": True, "trim": "br_brass"})
    # 草鞋：鋼の底と炭色の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "br_iron", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "br_cloth")
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "br_cloth", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "真鍮の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "鋼の兜に真鍮の面頬と、\n顔のまん中のレンズの単眼。\n頭の上のひれ・耳のぜんまい。\n四角い真鍮の大きな肩板と翠の核片。"},
    "wizard": {"build": build_wizard, "title": "真鍮の法衣（ウィザード）",
               "pieces": (("頭巾", "head", PREFIX + "_wizard_hat"), ("長衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "炭色の頭巾と真鍮の鉢巻き、\n右の目の片眼鏡。\n前の鋲を打った真鍮の背骨の板と、\n胸のレンズの飾り。"},
    "healer": {"build": build_healer, "title": "真鍮の白衣（ヒーラー）",
               "pieces": (("白頭巾", "head", PREFIX + "_healer_hood"), ("白衣", "chest", PREFIX + "_healer_robe"),
                          ("白下衣", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾と、額の上に\nはね上げた拡大鏡。\n二列の真鍮のボタンの白い上衣、\n腰の道具帯と小袋・ぜんまい。"},
    "archer": {"build": build_archer, "title": "真鍮の狩り装束（アーチャー）",
               "pieces": (("ゴーグル帽", "head", PREFIX + "_archer_cap"), ("狩り胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("革脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "革の帽子に、二つのレンズの\n真鍮のゴーグル。\n左の肩の真鍮の板・胸の翠の石、\n真鍮のふちの矢筒。"},
    "rogue": {"build": build_rogue, "title": "真鍮の黒装束（ローグ）",
              "pieces": (("眼鏡面", "head", PREFIX + "_rogue_mask"), ("黒装束", "chest", PREFIX + "_rogue_garb"),
                         ("黒脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "炭色の頭巾と、顔をおおう\n真鍮の面とまるいレンズの両眼。\nななめの真鍮の帯と、\n小さな刃の鞘。"},
    "monk": {"build": build_monk, "title": "真鍮の道着（モンク）",
             "pieces": (("鉢金", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "真鍮の鉢金と翠の核片。\n生成りの道着と右の肩の真鍮、\n前腕に巻いたぜんまい。\n真鍮のすその炭色の袴。"},
}


# ================================================================ 武器（持ち方と大きさは流紋・霜銀と同じ）

def build_sword():
    m = JavaModel(PREFIX + "_sword", 64, 64)
    m.box("pommel", (7.3, -3.0, 7.3), (8.7, -1.6, 8.7), "br_brass")
    m.box("grip", (7.4, -1.6, 7.4), (8.6, 3.6, 8.6), "br_leather", tags={"wrap": True})
    m.box("guard", (4.8, 3.8, 7.3), (11.2, 5.2, 8.7), "br_brass", tags={"seams": 2})
    m.box("guard_eye_rim", (6.9, 3.6, 6.95), (9.1, 5.4, 9.05), "br_iron")
    m.box("guard_eye", (7.3, 4.0, 6.85), (8.7, 5.0, 9.15), "br_lens")
    m.box("blade", (6.5, 5.2, 7.6), (9.5, 19.5, 8.4), "br_iron", tags={"edge_bright": True, "base": 4.3})
    m.box("spine", (7.4, 6.0, 7.45), (8.6, 17.5, 8.55), "br_brass", tags={"seams": 3})
    m.box("tip_0", (7.0, 19.5, 7.7), (9.0, 20.75, 8.3), "br_iron", tags={"edge_bright": True, "base": 4.3})
    m.box("tip_1", (7.45, 20.75, 7.75), (8.55, 21.75, 8.25), "br_iron", tags={"base": 4.5})
    m.box("tip_2", (7.8, 21.75, 7.8), (8.2, 22.5, 8.2), "br_brass")
    return m


def build_greatsword():
    m = JavaModel(PREFIX + "_greatsword", 64, 64)
    m.box("pommel", (6.9, -5.5, 6.9), (9.1, -3.0, 9.1), "br_brass")
    m.box("pommel_core", (7.5, -6.1, 7.5), (8.5, -5.5, 8.5), "br_jade")
    m.box("grip", (7.4, -3.0, 7.4), (8.6, 7.4, 8.6), "br_leather", tags={"wrap": True})
    m.box("guard", (4.6, 7.4, 6.8), (11.4, 9.6, 9.2), "br_brass", tags={"seams": 3})
    m.box("coil_l", (3.4, 7.6, 7.2), (4.6, 9.4, 8.8), "br_spring")
    m.box("coil_r", (11.4, 7.6, 7.2), (12.6, 9.4, 8.8), "br_spring")
    m.box("blade", (5.6, 9.6, 7.3), (10.4, 27.0, 8.7), "br_iron", tags={"edge_bright": True, "base": 4.3})
    m.box("plate_0", (6.6, 10.5, 7.15), (9.4, 15.0, 8.85), "br_brass", tags={"seams": 3})
    m.box("plate_1", (6.9, 15.0, 7.15), (9.1, 20.0, 8.85), "br_brass", tags={"seams": 3})
    m.box("plate_2", (7.2, 20.0, 7.15), (8.8, 25.0, 8.85), "br_brass", tags={"seams": 3})
    m.box("tip_0", (6.3, 27.0, 7.4), (9.7, 28.5, 8.6), "br_iron", tags={"edge_bright": True, "base": 4.3})
    m.box("tip_1", (7.1, 28.5, 7.5), (8.9, 29.75, 8.5), "br_iron", tags={"base": 4.5})
    m.box("tip_2", (7.7, 29.75, 7.7), (8.3, 30.5, 8.3), "br_brass")
    return m


def build_staff():
    m = JavaModel(PREFIX + "_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.5, 8.6), "br_brass")
    m.box("shaft", (7.6, -6.5, 7.6), (8.4, 15.5, 8.4), "br_iron", tags={"base": 4.0})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "br_cloth", tags={"wrap": True})
    for k, y in enumerate((-5.0, 7.0, 12.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "br_brass")
    # 先：遠眼鏡のような真鍮の筒（2段）と、上のレンズ・横の窓からのぞく翠の核片
    m.box("collar", (6.8, 15.5, 6.8), (9.2, 16.5, 9.2), "br_brass")
    m.box("tube_0", (6.2, 16.5, 6.2), (9.8, 20.5, 9.8), "br_brass", tags={"seams": 2})
    m.box("tube_1", (6.6, 20.5, 6.6), (9.4, 23.0, 9.4), "br_brass", tags={"seams": 2})
    m.box("lens", (7.0, 23.0, 7.0), (9.0, 23.6, 9.0), "br_lens")
    m.box("window", (7.3, 17.5, 6.0), (8.7, 19.5, 6.3), "br_jade")
    m.box("window_b", (7.3, 17.5, 9.7), (8.7, 19.5, 10.0), "br_jade")
    return m


def build_bell_staff():
    m = JavaModel(PREFIX + "_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "br_brass")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 16.0, 8.4), "br_iron", tags={"base": 4.0})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "br_white", tags={"wrap": True})
    for k, y in enumerate((-4.0, 7.0, 12.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "br_brass")
    # 先：真鍮の枠（台・左右の柱・横木）と、柱に巻いたぜんまい・横木から吊った真鍮の鈴とレンズの舌
    m.box("base", (5.0, 16.0, 7.4), (11.0, 17.0, 8.6), "br_brass")
    m.box("post_l", (5.0, 17.0, 7.5), (6.0, 23.0, 8.5), "br_brass")
    m.box("post_r", (10.0, 17.0, 7.5), (11.0, 23.0, 8.5), "br_brass")
    m.box("coil_l", (4.6, 18.0, 7.1), (6.4, 21.5, 8.9), "br_spring")
    m.box("coil_r", (9.6, 18.0, 7.1), (11.4, 21.5, 8.9), "br_spring")
    m.box("lintel", (4.6, 23.0, 7.3), (11.4, 24.0, 8.7), "br_brass", tags={"seams": 2})
    m.box("hanger", (7.7, 22.0, 7.7), (8.3, 23.0, 8.3), "br_iron")
    m.box("bell_top", (7.1, 21.2, 7.1), (8.9, 22.0, 8.9), "br_brass")
    m.box("bell", (6.6, 19.0, 6.6), (9.4, 21.2, 9.4), "br_brass", tags={"base": 4.4})
    m.box("bell_lip", (6.3, 18.5, 6.3), (9.7, 19.0, 9.7), "br_brass")
    m.box("clapper", (7.6, 17.6, 7.6), (8.4, 18.5, 8.4), "br_lens")
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。鋼の腕に真鍮の板、弭の近くにぜんまい。"""
    m = JavaModel(PREFIX + "_bow", 64, 64)
    m.box("grip", (7.0, 0, 7.2), (8.8, 5, 8.8), "br_leather", tags={"wrap": True})
    m.box("rest", (8.8, 2.0, 7.5), (9.4, 3.0, 8.5), "br_jade")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.6, y0, 7.4), (x + 0.6, y1, 8.6), "br_iron", tags={"base": 4.2})
        m.box(f"lower_{k}", (x - 0.6, -y1 + 5, 7.4), (x + 0.6, -y0 + 5, 8.6), "br_iron", tags={"base": 4.2})
    m.box("plate_up", (7.2, 6.0, 7.25), (8.8, 11.0, 8.75), "br_brass", tags={"seams": 2})
    m.box("plate_dn", (7.2, -6.0, 7.25), (8.8, -1.0, 8.75), "br_brass", tags={"seams": 2})
    m.box("coil_top", (9.0, 14.5, 7.1), (10.6, 16.5, 8.9), "br_spring")
    m.box("coil_bottom", (9.0, -11.5, 7.1), (10.6, -9.5, 8.9), "br_spring")
    m.box("tip_top", (9.9, 19.0, 7.5), (11.1, 20.2, 8.5), "br_brass")
    m.box("tip_bottom", (9.9, -15.2, 7.5), (11.1, -14.0, 8.5), "br_brass")
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "br_iron", tags={"base": 5.0})
    return m


def build_daggers():
    """大きさは流紋の双短剣と同じ。鋼の刃と真鍮の鍔・翠の柄頭・握りのぜんまい。"""
    m = JavaModel(PREFIX + "_daggers", 64, 64)
    m.box("pommel", (7.3, -2.6, 7.3), (8.7, -1.2, 8.7), "br_jade")
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "br_spring")
    m.box("guard", (5.6, 4.0, 7.3), (10.4, 5.0, 8.7), "br_brass", tags={"seams": 2})
    m.box("guard_l", (5.2, 3.4, 7.5), (5.6, 5.4, 8.5), "br_brass")
    m.box("guard_r", (10.4, 3.4, 7.5), (10.8, 5.4, 8.5), "br_brass")
    for k, (x0, y0, x1, y1, z) in enumerate(((6.8, 5.0, 9.2, 9.5, 0.35), (7.1, 9.5, 8.9, 13.0, 0.32),
                                             (7.4, 13.0, 8.6, 15.75, 0.28), (7.7, 15.75, 8.3, 17.5, 0.22))):
        m.box(f"blade_{k}", (x0, y0, 8 - z), (x1, y1, 8 + z), "br_iron", tags={"edge_bright": True, "base": 4.3})
    m.box("spine", (7.85, 5.5, 7.55), (8.15, 14.0, 8.45), "br_brass")
    m.box("tip", (7.85, 17.5, 7.85), (8.15, 18.25, 8.15), "br_brass")
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。鋼の拳に真鍮の板・手首のぜんまい・甲の小さなレンズ。"""
    m = JavaModel(PREFIX + "_gauntlets", 64, 64)
    m.box("cuff", (5.3, 4.0, 5.3), (10.7, 6.4, 10.7), "br_spring")
    m.box("hand", (5.6, 6.4, 5.6), (10.4, 10.4, 10.4), "br_iron", tags={"base": 3.6})
    m.box("thumb", (10.4, 7.0, 6.4), (11.3, 9.4, 8.4), "br_iron", tags={"base": 3.6})
    m.box("knuckles", (5.35, 9.4, 5.35), (10.65, 11.0, 10.65), "br_brass", tags={"seams": 2})
    m.box("back_plate", (6.4, 6.8, 5.1), (9.6, 9.0, 5.6), "br_brass")
    m.box("lens", (7.5, 7.4, 4.8), (8.5, 8.4, 5.1), "br_lens")
    return m


def build_shield():
    """縦長の防衛兵の盾（角を落とした長方形）。表（+z）に継ぎ目の模様と鋲・鋼のふち・まん中に翠の核をのぞかせる大きなレンズの眼。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    m.box("body", (-5.0, -7.0, 1.0), (5.0, 7.0, 2.75), "br_brass", tags={"seams": 4})
    m.box("body_top", (-4.0, 7.0, 1.0), (4.0, 7.75, 2.75), "br_brass")
    m.box("body_bottom", (-4.0, -7.75, 1.0), (4.0, -7.0, 2.75), "br_brass")
    m.box("rim_l", (-5.5, -7.0, 0.85), (-5.0, 7.0, 2.95), "br_iron", tags={"edge_bright": True})
    m.box("rim_r", (5.0, -7.0, 0.85), (5.5, 7.0, 2.95), "br_iron", tags={"edge_bright": True})
    m.box("rim_top", (-4.0, 7.75, 0.85), (4.0, 8.25, 2.95), "br_iron", tags={"edge_bright": True})
    m.box("rim_bottom", (-4.0, -8.25, 0.85), (4.0, -7.75, 2.95), "br_iron", tags={"edge_bright": True})
    for k, (x, y) in enumerate(((-4.5, 7.0), (4.0, 7.0), (-4.5, -7.75), (4.0, -7.75))):
        m.box(f"corner_{k}", (x, y, 0.9), (x + 0.5, y + 0.75, 2.9), "br_iron")
    m.box("eye_rim", (-2.5, -1.5, 2.75), (2.5, 3.5, 3.3), "br_iron", tags={"edge_bright": True})
    m.box("eye", (-2.0, -1.0, 2.75), (2.0, 3.0, 3.45), "br_lens")
    m.box("core", (-0.75, 0.25, 3.45), (0.75, 1.75, 3.6), "br_jade")
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "br_iron")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "br_iron")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "br_leather", tags={"wrap": True})
    return m


WEAPONS = (
    (build_sword, "sword", lambda: weapon_display("sword"), "真鍮の剣（ナイト）",
     "暗い鋼の刃と、背の鋲を打った真鍮の板\n鍔のまん中のレンズの眼"),
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "真鍮の大剣（ナイト）",
     "幅の広い鋼の刃に、真鍮の継ぎ目の板\n鍔の両はしのぜんまい・翠の柄頭"),
    (build_staff, "staff", lambda: weapon_display("staff"), "真鍮の杖（ウィザード）",
     "鋼の柄の先の、遠眼鏡のような真鍮の筒\n上のレンズ・窓からのぞく翠の核片"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "真鍮の鈴杖（ヒーラー）",
     "ぜんまいを巻いた真鍮の枠と\n吊った真鍮の鈴・レンズの舌"),
    (build_bow, "bow", lambda: phase6_display("bow"), "真鍮の弓（アーチャー）",
     "鋼の腕と真鍮の板\n弭の近くのぜんまい・翠の矢置き"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "真鍮の双短剣（ローグ）",
     "鋼の刃と真鍮の背・鍔\n翠の柄頭・ぜんまいの握り"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "真鍮の籠手（モンク）",
     "手首のぜんまいと鋼の拳\n真鍮の板と甲のレンズ（両手にはめる）"),
)
SHIELD = (build_shield, PREFIX + "_shield", "真鍮の盾（ナイト）", "縦長の防衛兵の盾・継ぎ目の模様と鋲\nまん中の大きなレンズの眼と翠の核")


def palette():
    return [
        ("真鍮・鋼", [RAMPS["br_brass"][i] for i in (2, 4, 6)] + [RAMPS["br_iron"][i] for i in (2, 4, 6)]),
        ("レンズ・翠の核", [RAMPS["br_lens"][i] for i in (2, 4, 6)] + [RAMPS["br_jade"][i] for i in (3, 5)]),
        ("炭色・白・革", [RAMPS["br_cloth"][3], RAMPS["br_cloth"][5], RAMPS["br_white"][4], RAMPS["br_white"][6],
                     RAMPS["br_leather"][3], RAMPS["br_leather"][5]]),
    ]


def main():
    import brass_icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_brass"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    title = "真鍮シリーズ（5階の工房の装備）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵"
    fga.run_armor(repo, out, SETS, BrassArmorPainter, PREFIX, title, "コモン", 21, brass_icons.icon, palette=palette(),
                  preview_only=preview_only)
    if preview_only:
        return
    fga.save_item_icons(repo, brass_icons.ARMOR_NAMES, brass_icons.icon)
    fga.run_weapons(repo, out, WEAPONS, SHIELD, BrassWeaponPainter, brass_icons.icon, CREDIT,
                    os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png"), "真鍮シリーズの武器と盾（5階）",
                    "コモン（工房で作る）・Lv21｜11月30日【補完】：鋲の真鍮と継ぎ目・暗い鋼・レンズの眼・ぜんまい・翠の核片",
                    "コモン（工房で作る）・Lv21", palette=palette())


if __name__ == "__main__":
    main()
