"""女王シリーズ（10階のボス「忘却の女王」のレア。職業ごと。エピック）の見た目：6職業の防具（GeckoLib）と武器6（11月30日【補完】）。

  python3 tools/artgen/make_queen_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前> で、持ち物の絵を32×32に）

シリーズの印（忘却の女王の姿から）：白銀の金具（細い銀線の飾り）・透きとおる氷（面の明るい筋）・白いドレスの段・夜の藍・
**紫の記憶の結晶**（中に小さな人影）と**オーロラの帯**（緑から紫へ）。結晶とオーロラは光る（エピックの光る部分）：
  ナイト    ＝氷の冠をいただく白銀の兜（冠のまん中に紫の結晶）・ドレスの段を写した3段の垂れ・氷の結晶の肩当て・背のオーロラの短い帳
  ウィザード＝夜の藍の尖り帽と、頭の上に浮かぶ氷の冠の輪（まん中に紫の結晶）・段の白い長衣・背と肩のオーロラの帯・氷の棘の襟
  ヒーラー  ＝白いヴェールに小さな氷の冠と額の涙の結晶（背に2本のオーロラの帯）・三段のすその白い法衣・胸の紫の結晶・
              すその氷の鈴・腰の後ろの氷の結び目
  アーチャー＝片側に氷の結晶の羽根3枚の帽子・氷青の革の胴と白銀の小札・弓を引く右肩の氷の肩当て・背の氷の結晶の矢筒（オーロラの矢羽根）
  ローグ    ＝夜の藍の頭巾と、何も描かれていない白い面（紫の涙の線）・白銀のレースと、ななめのオーロラの帯
  モンク    ＝冠のかけらを結んだ白い鉢巻と氷のリボン・白い道着と氷青の段の帯・紫の記憶の玉の数珠・すそに氷の房の袴
武器：氷冠剣（冠の形の鍔・氷の刃とオーロラのすじ・紫の柄頭）・記憶杖（氷の冠の輪の中に浮かぶ紫の結晶）・雪鈴杖（銀の三日月から下がる
氷の鈴とオーロラのリボン）・霜月弓（三日月の氷の腕と紫の弭）・双氷刃（細い氷の刃と紫の柄頭）・氷華拳（甲に六つの花びらの氷華）。
1つの職業＝1つのモデル（geo/armor/queen_<職業>.geo.json。光る所は queen_<職業>_glowmask.png）。持ち物の絵は queen_icons.py。
仕様書：docs/gear/queen.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, ARMOR_BONES, H, B, RA, LA, RL, LL, RB, LB, PIECE_BONES, VIEWS, \
    pair, subset  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
from guardian_common import GuardianPaint  # noqa: E402
import weapons  # noqa: E402
from make_gear_ancient_stone import weapon_display  # noqa: E402
from make_gear_phase6 import display as phase6_display, BOW_STRING_X  # noqa: E402

CREDIT = "AMEMARU: 女王シリーズ（11月30日。tools/artgen/make_queen_gear.py で生成。紫の結晶とオーロラは光る）"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "qsilver": ramp("#2E3442", "#4A5266", "#6C768C", "#939DB2", "#BAC3D4", "#DCE3EE", "#F7FAFD"),
    "qice": ramp("#2C4E73", "#3F6A94", "#5A8BB6", "#7FAED3", "#A8CDE8", "#D0E7F6", "#F2FAFF"),
    "qgown": ramp("#7C8796", "#9AA6B6", "#B8C3D1", "#D2DBE6", "#E6ECF3", "#F3F6FA", "#FFFFFF"),
    "qnavy": ramp("#0D1322", "#151E33", "#1F2B47", "#2A3A5D", "#374A74", "#475D8C", "#5A72A4"),
    "qleather": ramp("#22384C", "#2F4B63", "#3E5F7C", "#4F7393", "#5D84A3", "#76A0BE", "#8FB4CF"),
    "qaurora": ramp("#1F7A5E", "#2E9C78", "#43BC93", "#64D6AE", "#8CEAC8", "#B8F6DF", "#E4FFF4"),
    "qviolet": ramp("#3A2466", "#523487", "#6C47A8", "#8A61C4", "#A884DA", "#C8AAEC", "#ECDDFC"),
})


class QueenPaint:
    """女王シリーズの材質。武器と防具の両方に混ぜて使う。"""

    def filigree(self, c):
        """銀線の飾り（tags: filigree = 間の広さ）：表の面に、ななめに交わる細い明るい線。"""
        step = c.el.tags.get("filigree")
        if not step or c.face.d in ("up", "down"):
            return 0.0
        a = (c.i + c.j) % step == 0
        b = (c.i - c.j) % step == 0
        return 0.9 if a and b else 0.45 if a or b else 0.0

    def paint_qsilver(self, c):
        tags = c.el.tags
        tone = self.std(c, "qsilver", base=tags.get("base", 4.3), noise=0.1, blob=0.15, up=1.3, down=1.1, specks=0.01)
        tone += self.filigree(c)
        if tags.get("edge_bright") and c.face.d not in ("up", "down") and c.edge_dist()[tags["edge_bright"]] == 0:
            tone += 1.0
        return pick(RAMPS["qsilver"], tone)

    def paint_qice(self, c):
        """氷：左上が明るい面、ななめの明るい筋（面の割れ目）、ふちが白い。"""
        tags = c.el.tags
        tone = tags.get("base", 3.9) + self.bevel(c, up=1.1, down=0.9) + (self.tex(c, 331) - 0.5) * 0.35
        if (c.i + 2 * c.j) % 7 == 0:
            tone += 0.9
        d = c.edge_dist()
        if min(d.values()) == 0:
            tone += 0.6
        return pick(RAMPS["qice"], tone)

    def qcloth(self, c, ramp_name, base):
        """布（ドレスの段 tiers・すその氷の粒 beads）。守護者の布の塗り方（trim・border・split）も使える。"""
        col = self.gcloth(c, ramp_name, base)
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        tiers = tags.get("tiers")
        if tiers and side and c.j % tiers == tiers - 1:
            col = pick(RAMPS[ramp_name], base - 1.2)
        beads = tags.get("beads")
        if beads and side and c.edge_dist()["bottom"] == 0 and c.i % 2 == 0:
            col = pick(RAMPS[beads], 5.0)
        return col

    def paint_qgown(self, c):
        return self.qcloth(c, "qgown", 4.3)

    def paint_qnavy(self, c):
        return self.qcloth(c, "qnavy", 3.4)

    def paint_qleather(self, c):
        return self.qcloth(c, "qleather", 3.6)

    def paint_qaurora(self, c):
        """オーロラの帯：上が緑、下へいくほど紫（光る部品）。ゆらぎの明るい点。"""
        t = c.j / max(1, c.H - 1)
        tone = 4.2 + (self.tex(c, 341) - 0.5) * 0.5 + (0.6 if (c.i + c.j) % 5 == 0 else 0.0)
        green = pick(RAMPS["qaurora"], tone)
        violet = pick(RAMPS["qviolet"], tone)
        return tuple(int(round(green[k] * (1 - t) + violet[k] * t)) for k in range(3))

    def paint_qviolet(self, c):
        """紫の記憶の結晶：左上が明るい面。大きな面のまん中に、小さな暗い人影（tags: figure）。"""
        tone = 4.1 + self.bevel(c, up=1.0, down=1.0) + (self.tex(c, 351) - 0.5) * 0.3
        if c.i + c.j == 0:
            tone += 1.4
        col = pick(RAMPS["qviolet"], tone)
        if c.el.tags.get("figure") and c.W >= 3 and c.H >= 4 and c.face.d in ("north", "south"):
            mx = c.W // 2
            if (c.i == mx and c.j in (c.H // 2 - 1, c.H // 2, c.H // 2 + 1)):
                col = pick(RAMPS["qviolet"], 1.0)
        return col


class QueenArmorPainter(QueenPaint, GuardianPaint, RyumonPaint, ArmorPainter):
    pass


class QueenWeaponPainter(QueenPaint, GuardianPaint, RyumonPaint, Painter):
    pass


def new_armor(name, tex_h=128):
    g = GeoModel(name, 128, tex_h)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    return g


def crown_ring(g, bone, name, center, radius, y, n=8, h=2, mat="qice", glow=False):
    """氷の冠の輪：n 本の氷の棘を、輪の中心のまわりに立てる（Bedrock の座標。高さは1本おきに1高い）。"""
    cx, cz = center
    for k in range(n):
        a = 2 * math.pi * k / n
        x, z = cx + radius * math.cos(a), cz + radius * math.sin(a)
        tall = h + (1 if k % 2 == 0 else 0)
        g.cube(bone, f"{name}_{k}", (x - 0.5, y, z - 0.5), (1, tall, 1), mat, glow=glow, tags={"base": 4.4})


# ================================================================ ナイト

def build_knight():
    g = new_armor("queen_knight")
    # 兜：白銀の兜（銀線の飾り）・額の上の氷の冠（前のまん中が高い）と紫の結晶・横一本の暗い覗き穴・頬当て
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "qsilver", inflate=1.0, tags={"filigree": 4})
    g.cube(H, "crown_band", (-4.5, 32, -4.5), (9, 1, 9), "qsilver", inflate=0.1, tags={"edge_bright": "top", "base": 4.8})
    for k, (x, z, h) in enumerate(((-4.4, -4.6, 2), (-2.2, -4.8, 3), (1.2, -4.8, 3), (3.4, -4.6, 2),
                                   (-4.4, 3.6, 2), (3.4, 3.6, 2))):
        g.cube(H, f"crown_spike_{k}", (x, 33, z), (1, h, 1), "qice")
    g.cube(H, "crown_front", (-0.5, 33, -5.0), (1, 4, 1), "qice", tags={"base": 4.5})
    g.cube(H, "crown_gem", (-1, 33.5, -5.6), (2, 2, 1), "qviolet", glow=True)
    g.cube(H, "visor", (-4, 27.5, -5.25), (8, 1, 1), "qnavy", tags={"base": 1.6})
    pair(g, H, H, "cheek", (-5.4, 24, -5.2), (2, 4, 3), "qsilver", tags={"edge_bright": "bottom"})
    g.cube(H, "nape", (-5, 22.5, 4.4), (10, 2, 1), "qsilver", inflate=0.3)
    # 霜衣（重鎧）：白銀の胴（銀線）・胸の冠の形の枠と紫の結晶（中に人影）・3段の垂れ（ドレスのすそ）・背のオーロラの短い帳
    g.cube(B, "cuirass", (-4, 12, -2), (8, 12, 4), "qsilver", inflate=1.01, tags={"filigree": 4})
    g.cube(B, "chest_frame", (-2, 16.5, -4.4), (4, 4, 1), "qsilver", inflate=0.25, tags={"base": 5.0})
    pair(g, B, B, "frame_tip", (-2.4, 21, -4.4), (1, 1, 1), "qice", inflate=0.25)
    g.cube(B, "chest_gem", (-1.5, 17, -4.95), (3, 4, 1), "qviolet", glow=True, tags={"figure": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "qsilver", inflate=0.25, tags={"base": 3.6})
    for k, (w, y, z) in enumerate(((9, 9.0, -3.6), (10, 6.5, -3.9), (11, 4.0, -4.2))):
        mat = "qice" if k == 1 else "qsilver"
        g.cube(B, f"tier_front_{k}", (-w / 2, y, z), (w, 2, 1), mat, inflate=0.25, tags={"edge_bright": "bottom"})
        g.cube(B, f"tier_back_{k}", (-w / 2, y, -z - 1), (w, 2, 1), mat, inflate=0.25, tags={"edge_bright": "bottom"})
    for k, x in enumerate((-3.5, -1.0, 1.5)):
        g.cube(B, f"aurora_{k}", (x, 7 + (k % 2), 3.4), (2, 15 - (k % 2), 1), "qaurora", glow=True)
    # 腕：白銀の籠手・氷の結晶の肩当て（上に3本の氷の棘）・氷の腕輪
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "qsilver", inflate=0.5, tags={"filigree": 4})
    pair(g, RA, LA, "pauldron", (-10, 19, -3.5), (6, 4, 7), "qsilver", tags={"edge_bright": "bottom", "base": 4.6})
    for k, (x, z, h) in enumerate(((-9.5, -2.5, 3), (-8.0, -0.5, 4), (-9.5, 1.5, 3))):
        pair(g, RA, LA, f"shard_{k}", (x, 23, z), (1, h, 1), "qice", inflate=0.1, rot=(0, 0, 14), pivot=(x + 0.5, 23, z + 0.5))
    pair(g, RA, LA, "bracer", (-9, 12, -3), (6, 3, 6), "qice")
    # 脚甲：白銀の腿と膝の氷の棘
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "qsilver", inflate=0.5, tags={"filigree": 4})
    pair(g, RL, LL, "knee", (-3.4, 5, -3.4), (3, 2, 1), "qice")
    pair(g, RL, LL, "knee_spike", (-2.4, 7, -3.6), (1, 2, 1), "qice", tags={"base": 4.6})
    # 鉄靴：白銀の靴とつま先の氷の結晶
    pair(g, RB, LB, "boot", (-4.1, 0, -2.6), (4, 4, 5), "qsilver", inflate=0.5)
    pair(g, RB, LB, "toe_gem", (-2.6, 0, -3.9), (1, 1, 1), "qviolet", inflate=0.25, glow=True)
    pair(g, RB, LB, "toe_ice", (-3.6, -0.5, -3.6), (3, 1, 1), "qice")
    return g


# ================================================================ ウィザード

def build_wizard():
    g = new_armor("queen_wizard")
    # 尖り帽：夜の藍の段の尖り帽（オーロラの筋）・頭の上に浮かぶ氷の冠の輪と、まん中の紫の結晶（人影）
    g.cube(H, "brim", (-6, 29, -6), (12, 1, 12), "qnavy", tags={"trim": "qsilver"})
    for k, (s, y) in enumerate(((9, 30), (7, 32.5), (5, 35), (3, 37.5))):
        g.cube(H, f"tier_{k}", (-s / 2, y, -s / 2), (s, 2, s), "qnavy", inflate=0.25, tags={"trim": "qsilver"} if k == 0 else {})
    g.cube(H, "tip", (-0.5, 40, -0.5), (1, 1, 1), "qnavy", inflate=0.25)
    g.cube(H, "hat_aurora", (-0.5, 30.5, -4.7), (1, 5, 1), "qaurora", glow=True)
    crown_ring(g, H, "halo", (0.0, 0.0), 4.2, 43.0, n=8, h=1)
    g.cube(H, "halo_gem", (-1, 44, -1), (2, 3, 2), "qviolet", glow=True, tags={"figure": True})
    # 霜衣（法衣）：段の白い長衣（ドレスの段）・氷の棘の襟・背と両肩のオーロラの帯（光る）・紫の結晶の留め具
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "qgown", inflate=0.75, tags={"tiers": 4, "split": "qsilver"})
    for k, x in enumerate((-4.5, -2.25, 0.0, 2.25, 4.5)):
        g.cube(B, f"collar_{k}", (x - 0.5, 23, -3.0 if k % 4 == 0 else -3.4), (1, 2, 1), "qice", inflate=0.25)
    g.cube(B, "clasp", (-1, 20, -3.4), (2, 2, 1), "qviolet", glow=True)
    for k, x in enumerate((-3.5, -0.5, 2.5)):
        g.cube(B, f"aurora_back_{k}", (x, 6 + k % 2, 3.0), (1, 17, 1), "qaurora", inflate=0.25, glow=True)
    pair(g, RA, LA, "aurora_shoulder", (-8.6, 15, -0.5), (1, 9, 1), "qaurora", inflate=0.25, glow=True)
    g.cube(B, "sash", (-5, 11.5, -3.5), (10, 1, 7), "qsilver", inflate=0.1)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "qgown", inflate=0.5, tags={"tiers": 4})
    pair(g, RA, LA, "cuff", (-9, 12, -3), (6, 2, 6), "qgown", inflate=0.25, tags={"trim": "qice", "beads": "qice"})
    # 下衣：すそが鐘の形に広がる白い下衣（氷の粒）
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "qgown", inflate=0.8, tags={"tiers": 3})
    pair(g, RL, LL, "hem", (-4.4, 1.5, -2.5), (5, 2, 5), "qgown", inflate=0.3, tags={"beads": "qice", "trim_top": "qsilver"})
    # 布靴：白い靴と氷の粒
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 2, 4), "qgown", inflate=0.6)
    pair(g, RB, LB, "toe_bead", (-2.4, 0.5, -2.9), (1, 1, 1), "qice")
    return g


# ================================================================ ヒーラー

def build_healer():
    g = new_armor("queen_healer")
    # 白頭巾：肩までの白いヴェール・小さな氷の冠（3本）・額の涙の形の紫の結晶
    g.cube(H, "veil_top", (-5, 32, -5), (10, 1, 10), "qgown")
    pair(g, H, H, "veil_side", (-5, 21, -5), (1, 11, 10), "qgown", tags={"trim": "qsilver"})
    g.cube(H, "veil_back", (-4, 21, 4), (8, 11, 1), "qgown", tags={"trim": "qsilver", "tiers": 4})
    g.cube(H, "circlet", (-4.5, 30, -5.3), (9, 1, 1), "qsilver", tags={"base": 5.0})
    for k, (x, h) in enumerate(((-3.0, 2), (-0.5, 3), (2.0, 2))):
        g.cube(H, f"tiara_{k}", (x, 31, -5.4), (1, h, 1), "qice")
    g.cube(H, "tear", (-0.5, 28.2, -5.7), (1, 1, 1), "qviolet", inflate=0.3, glow=True)
    # 後ろから見ても女王の白衣と分かるように：ヴェールの背に下がる2本のオーロラの帯（はじめは後ろが白一色だった）
    for k, x in enumerate((-2.5, 1.5)):
        g.cube(H, f"veil_aurora_{k}", (x, 21.5, 4.7), (1, 9, 1), "qaurora", inflate=0.1, glow=True)
    # 霜衣（白衣）：三段のすその白い法衣（段ごとに広がる）・胸の白銀の枠と紫の結晶（人影）・すその氷の鈴・肩の白銀の掛け
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "qgown", inflate=0.75, tags={"split": "qsilver"})
    g.cube(B, "mantle", (-5.5, 21, -3.5), (11, 2, 7), "qgown", inflate=0.25, tags={"trim": "qsilver"})
    g.cube(B, "gem_frame", (-2, 16, -4.2), (4, 4, 1), "qsilver", inflate=0.25, tags={"base": 5.0})
    g.cube(B, "gem", (-1.5, 16.5, -4.7), (3, 4, 1), "qviolet", glow=True, tags={"figure": True})
    for k, (w, d, y) in enumerate(((10, 6, 9.0), (11, 7, 6.0), (12, 8, 3.0))):
        g.cube(B, f"skirt_{k}", (-w / 2, y, -d / 2), (w, 3, d), "qgown",
               tags={"trim": "qsilver", "beads": "qice" if k == 2 else None})
    g.cube(B, "aurora_sash", (-0.5, 10, -4.6), (1, 11, 1), "qaurora", glow=True, rot=(0, 0, 25), pivot=(0, 15, -4.1))
    # 腰の後ろの、氷の結び目（左右の輪と、まん中の結び）
    pair(g, B, B, "back_bow", (-3.5, 11.5, 2.9), (2, 2, 1), "qice", tags={"base": 4.4})
    g.cube(B, "back_knot", (-0.5, 11.5, 3.1), (1, 2, 1), "qsilver", tags={"base": 4.8})
    pair(g, RA, LA, "sleeve", (-8, 13, -2), (4, 11, 4), "qgown", inflate=0.5)
    pair(g, RA, LA, "wide_cuff", (-9, 11.5, -3), (6, 3, 6), "qgown", tags={"trim": "qice", "beads": "qice"})
    # 白下衣：すそに氷の鈴を並べた白い下衣
    pair(g, RL, LL, "skirt", (-3.9, 2, -2), (4, 10, 4), "qgown", inflate=0.75, tags={"tiers": 4, "beads": "qice"})
    pair(g, RL, LL, "bell", (-2.4, 0.6, -3.2), (1, 1, 1), "qice", inflate=0.1, tags={"base": 4.6})
    # 白靴：白い靴と銀の紐
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 2, 4), "qgown", inflate=0.5)
    pair(g, RB, LB, "lace", (-4.4, 1.2, -2.5), (5, 1, 5), "qsilver", inflate=0.1)
    pair(g, RB, LB, "lace_gem", (-2.4, 1.3, -3.2), (1, 1, 1), "qviolet", glow=True)
    return g


# ================================================================ アーチャー

def build_archer():
    g = new_armor("queen_archer")
    # 羽根帽：氷青の革の帽子と前のつば・左に氷の結晶の羽根3枚（先が紫。光る）
    g.cube(H, "cap", (-4.5, 29.5, -4.5), (9, 3, 9), "qleather", inflate=0.1, tags={"trim": "qsilver"})
    g.cube(H, "cap_top", (-3.5, 32.5, -3.5), (7, 1, 7), "qleather")
    g.cube(H, "brim", (-4.5, 29, -6.2), (9, 1, 2), "qleather", tags={"trim": "qsilver"})
    for k, (z, h, ang) in enumerate(((-1.5, 6, -12), (0.0, 7, -26), (1.5, 6, -40))):
        g.cube(H, f"plume_{k}", (4.5, 30, z), (1, h, 1), "qice", inflate=0.1, rot=(0, 0, ang), pivot=(5, 30, z + 0.5))
        g.cube(H, f"plume_tip_{k}", (4.5, 30 + h, z), (1, 1, 1), "qviolet", inflate=0.1, rot=(0, 0, ang), pivot=(5, 30, z + 0.5),
               glow=True)
    # 霜衣（革鎧）：氷青の革の胴・白銀の小札（銀線）と紫の留め金・右肩だけの氷の肩当て・背の氷の結晶の矢筒とオーロラの矢羽根
    g.cube(B, "vest", (-4, 12, -2), (8, 12, 4), "qleather", inflate=0.6, tags={"trim": "qsilver"})
    g.cube(B, "lamellar", (-4.5, 14, -3.6), (9, 8, 1), "qsilver", tags={"filigree": 3})
    g.cube(B, "clasp", (-1, 17, -4.1), (2, 2, 1), "qviolet", glow=True)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "qsilver", inflate=0.25)
    g.cube(B, "quiver", (0, 12, 3.4), (3, 11, 3), "qice", rot=(0, 0, -16), pivot=(1.5, 17.5, 4.9))
    g.cube(B, "quiver_tip", (0.5, 11, 3.9), (2, 1, 2), "qice", rot=(0, 0, -16), pivot=(1.5, 17.5, 4.9), tags={"base": 4.6})
    g.cube(B, "fletching", (0.5, 23, 3.9), (2, 3, 2), "qaurora", inflate=0.25, glow=True, rot=(0, 0, -16), pivot=(1.5, 17.5, 4.9))
    g.cube(RA, "shoulder_ice", (-10, 20.5, -3), (6, 3, 6), "qice", inflate=0.2, rot=(0, 0, -16), pivot=(-5, 22, 0))
    for k, z in enumerate((-2.0, 0.5)):
        g.cube(RA, f"shoulder_shard_{k}", (-9.2, 23, z), (1, 2, 1), "qice", inflate=0.25, rot=(0, 0, 10),
               pivot=(-8.7, 23, z + 0.5), tags={"base": 4.6})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "qleather", inflate=0.4)
    g.cube(LA, "bracer", (3.5, 12, -2.5), (5, 4, 5), "qsilver", tags={"filigree": 3})
    # 革脚絆：氷青の革と、すねの氷の板
    pair(g, RL, LL, "leggings", (-3.9, 3, -2), (4, 9, 4), "qleather", inflate=0.45)
    pair(g, RL, LL, "shin_ice", (-3.4, 4, -3.0), (3, 5, 1), "qice")
    # 長靴：白い毛皮の折り返しと氷の留め金
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "qleather", inflate=0.55)
    pair(g, RB, LB, "cuff_fur", (-4.4, 4.2, -2.5), (5, 1, 5), "qgown", inflate=0.3)
    pair(g, RB, LB, "buckle", (-2.6, 2.2, -2.85), (1, 1, 1), "qice", inflate=0.1, tags={"base": 4.8})
    return g


# ================================================================ ローグ

def build_rogue():
    g = new_armor("queen_rogue")
    # 覆面：夜の藍の頭巾・何も描かれていない白い面（ふちは白銀）と、紫の涙の線（光る）
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), "qnavy")
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), "qnavy", tags={"trim": "qsilver"})
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), "qnavy")
    g.cube(H, "hood_peak", (-2.5, 33, -4), (5, 1, 7), "qnavy")
    g.cube(H, "mask_rim", (-4.5, 23, -5.0), (9, 9, 1), "qsilver", inflate=-0.05)
    g.cube(H, "mask", (-4, 23.5, -5.4), (8, 8, 1), "qgown", tags={"base": 5.2})
    pair(g, H, H, "eye", (-3.0, 27.3, -5.75), (2, 1, 1), "qnavy", inflate=-0.25, tags={"base": 1.2})
    g.cube(H, "tear", (1.5, 24.6, -5.75), (1, 2, 1), "qviolet", inflate=-0.15, glow=True)
    # 霜衣（黒装束）：夜の藍の装束・白銀のレースの縁・ななめのオーロラの帯（光る）・紫の留め具・背の短い藍の肩掛け
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "qnavy", inflate=0.6, tags={"trim": "qsilver", "trim_top": "qsilver"})
    g.cube(B, "sash", (-0.5, 10.5, -3.9), (1, 15, 1), "qaurora", inflate=0.25, glow=True, rot=(0, 0, 35), pivot=(0, 18, -3.4))
    g.cube(B, "sash_gem", (-1, 17, -4.4), (2, 2, 1), "qviolet", glow=True)
    g.cube(B, "lace", (-4.5, 21, -3), (9, 1, 6), "qsilver", inflate=0.2, tags={"filigree": 2})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "qnavy", inflate=0.3, tags={"trim": "qsilver"})
    g.cube(B, "mantle", (-4.5, 15, 2.8), (9, 8, 1), "qnavy", tags={"trim": "qsilver"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "qnavy", inflate=0.4)
    pair(g, RA, LA, "lace_cuff", (-8.5, 12, -2.5), (5, 1, 5), "qsilver", inflate=0.3, tags={"filigree": 2})
    # 黒脚絆：藍の脚絆と、すねの白銀のレース
    pair(g, RL, LL, "leggings", (-3.9, 3, -2), (4, 9, 4), "qnavy", inflate=0.45)
    pair(g, RL, LL, "lace_wrap", (-3.9, 5, -2), (4, 1, 4), "qsilver", inflate=0.6)
    pair(g, RL, LL, "lace_wrap_2", (-3.9, 7.5, -2), (4, 1, 4), "qsilver", inflate=0.6)
    # 足袋：藍の足袋と氷の薄板の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 3, 4), "qnavy", inflate=0.55)
    pair(g, RB, LB, "sole", (-3.9, -0.7, -2.6), (4, 1, 5), "qice")
    return g


# ================================================================ モンク

def build_monk():
    g = new_armor("queen_monk")
    # 鉢巻：白い鉢巻・前に結んだ冠のかけら（紫の結晶。光る）・後ろの氷のリボン2本
    g.cube(H, "band", (-4.5, 28, -4.5), (9, 2, 9), "qgown", inflate=0.15, tags={"trim": "qsilver"})
    g.cube(H, "shard", (-1, 28, -5.7), (2, 3, 1), "qviolet", glow=True, tags={"figure": True})
    g.cube(H, "shard_tip", (-0.5, 31, -5.6), (1, 1, 1), "qviolet", glow=True)
    pair(g, H, H, "ribbon", (-1.7, 23, 4.6), (1, 5, 1), "qice", inflate=-0.2, rot=(10, 0, 8), pivot=(-1.2, 28.5, 5.1))
    # 霜衣（道着）：白い道着・氷青の段の帯・首から下がる紫の記憶の玉の数珠（光る）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "qgown", inflate=0.7, tags={"trim": "qsilver", "split": "qsilver"})
    for side in ("r", "l"):
        sx = 1 if side == "l" else -1
        for k, (x, y, z) in enumerate(((4.0, 21.5, -2.5), (3.1, 20.0, -3.7), (1.7, 18.6, -4.0))):
            g.cube(B, f"bead_{side}_{k}", (x * sx - 0.5, y, z - 0.5), (1, 1, 1), "qviolet", inflate=0.25, glow=True)
    g.cube(B, "bead_main", (-1, 16.5, -5.0), (2, 2, 2), "qviolet", glow=True, tags={"figure": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "qice", tags={"tiers": 2})
    g.cube(B, "belt_2", (-5, 9.5, -3.5), (10, 1, 7), "qice", inflate=0.4, tags={"base": 3.2})
    pair(g, RA, LA, "shoulder", (-8.5, 22, -2.5), (5, 2, 5), "qgown", tags={"trim": "qsilver"})
    pair(g, RA, LA, "ring_ice", (-8.5, 13, -2.5), (5, 1, 5), "qice", inflate=0.2)
    pair(g, RA, LA, "ring_silver", (-8.5, 15, -2.5), (5, 1, 5), "qsilver", inflate=0.2)
    # 袴：氷青の袴（ひだ）と、すその氷の房
    pair(g, RL, LL, "hakama", (-3.9, 3, -2), (4, 9, 4), "qleather", inflate=0.9, tags={"pleats": True, "border": "qice"})
    pair(g, RL, LL, "tassel", (-4.9, 1.4, -3.1), (1, 2, 1), "qice", tags={"base": 4.6})
    # 草鞋：白い草鞋と氷の鼻緒
    pair(g, RB, LB, "wrap", (-3.9, 0.5, -2), (4, 2, 4), "qgown", inflate=0.5)
    pair(g, RB, LB, "sole", (-3.9, -0.6, -2.6), (4, 1, 5), "qgown", tags={"base": 3.2})
    pair(g, RB, LB, "thong", (-2.4, 0.4, -2.95), (1, 1, 1), "qice", tags={"base": 4.8})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "女王の霜衣（ナイト）",
               "pieces": (("兜", "head", "queen_knight_helm"), ("霜衣（重鎧）", "chest", "queen_knight_mantle"),
                          ("脚甲", "legs", "queen_knight_greaves"), ("鉄靴", "feet", "queen_knight_sabatons")),
               "note": "氷の冠をいただく白銀の兜\n（冠のまん中に紫の記憶の結晶）。\nドレスのすそを写した3段の垂れ。\n氷の肩当て・背のオーロラの帳。"},
    "wizard": {"build": build_wizard, "title": "女王の霜衣（ウィザード）",
               "pieces": (("尖り帽", "head", "queen_wizard_hat"), ("霜衣（法衣）", "chest", "queen_wizard_mantle"),
                          ("下衣", "legs", "queen_wizard_legwear"), ("布靴", "feet", "queen_wizard_shoes")),
               "note": "夜の藍の尖り帽と、頭の上に浮かぶ\n氷の冠の輪（紫の結晶）。\n段の白い長衣・氷の棘の襟。\n背と肩にオーロラの帯。"},
    "healer": {"build": build_healer, "title": "女王の霜衣（ヒーラー）",
               "pieces": (("白頭巾", "head", "queen_healer_hood"), ("霜衣（白衣）", "chest", "queen_healer_mantle"),
                          ("白下衣", "legs", "queen_healer_legwear"), ("白靴", "feet", "queen_healer_shoes")),
               "note": "白いヴェールに小さな氷の冠と、\n額の涙の結晶。三段のすその法衣、\n胸の紫の結晶・すその氷の鈴。\nななめのオーロラの帯。"},
    "archer": {"build": build_archer, "title": "女王の霜衣（アーチャー）",
               "pieces": (("羽根帽", "head", "queen_archer_cap"), ("霜衣（革鎧）", "chest", "queen_archer_mantle"),
                          ("革脚絆", "legs", "queen_archer_leggings"), ("長靴", "feet", "queen_archer_boots")),
               "note": "片側に氷の結晶の羽根3枚（先が紫）。\n氷青の革と白銀の小札。\n右肩だけの氷の肩当て。\n背に氷の矢筒とオーロラの矢羽根。"},
    "rogue": {"build": build_rogue, "title": "女王の霜衣（ローグ）",
              "pieces": (("覆面", "head", "queen_rogue_mask"), ("霜衣（黒装束）", "chest", "queen_rogue_mantle"),
                         ("黒脚絆", "legs", "queen_rogue_leggings"), ("足袋", "feet", "queen_rogue_tabi")),
              "note": "藍の頭巾と、何も描かれていない\n白い面（紫の涙の線）。\n白銀のレースの縁と、\nななめのオーロラの帯。"},
    "monk": {"build": build_monk, "title": "女王の霜衣（モンク）",
             "pieces": (("鉢巻", "head", "queen_monk_headband"), ("霜衣（道着）", "chest", "queen_monk_mantle"),
                        ("袴", "legs", "queen_monk_hakama"), ("草鞋", "feet", "queen_monk_sandals")),
             "note": "冠のかけらを結んだ白い鉢巻と\n氷のリボン。白い道着と氷青の段の帯。\n紫の記憶の玉の数珠。\n氷青の袴と、すその氷の房。"},
}


# ================================================================ 武器

def violet(m, name, frm, to, rot=None, tags=None):
    m.box(name, frm, to, "qviolet", rot=rot, glow=True, tags=tags or {})


def aurora(m, name, frm, to, rot=None):
    m.box(name, frm, to, "qaurora", rot=rot, glow=True)


def build_greatsword():
    m = JavaModel("queen_greatsword", 64, 64)
    violet(m, "pommel", (7.0, -5.6, 7.0), (9.0, -3.2, 9.0), tags={"figure": True})
    m.box("pommel_cap", (7.25, -3.2, 7.25), (8.75, -2.5, 8.75), "qsilver")
    m.box("grip", (7.4, -2.5, 7.4), (8.6, 7.5, 8.6), "qnavy", tags={"wrap": True})
    for k, y in enumerate((0.0, 4.0)):
        m.box(f"band_{k}", (7.1, y, 7.1), (8.9, y + 0.7, 8.9), "qsilver")
    # 冠の形の鍔：白銀の横木と、上に立つ3本の氷の棘
    m.box("guard", (3.5, 7.5, 7.0), (12.5, 8.75, 9.0), "qsilver", tags={"edge_bright": "top", "base": 4.8})
    for k, (x, h) in enumerate(((4.0, 2.0), (7.25, 3.0), (10.5, 2.0))):
        m.box(f"crown_{k}", (x, 8.75, 7.4), (x + 1.5, 8.75 + h, 8.6), "qice")
    # 氷の刃とオーロラのすじ
    m.box("blade", (5.75, 8.75, 7.35), (10.25, 27.5, 8.65), "qice", tags={"base": 4.2})
    aurora(m, "inlay", (7.7, 10.5, 7.2), (8.3, 25.5, 8.8))
    m.box("tip", (6.4, 26.5, 7.45), (9.6, 29.5, 8.55), "qice", rot=((8.0, 28.0, 8.0), "z", 45.0), tags={"base": 4.6})
    return m


def build_staff():
    m = JavaModel("queen_staff", 64, 64)
    m.box("foot", (7.4, -8.5, 7.4), (8.6, -6.5, 8.6), "qice")
    m.box("shaft", (7.6, -6.5, 7.6), (8.4, 16.0, 8.4), "qsilver", tags={"filigree": 3})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "qnavy", tags={"wrap": True})
    for k, y in enumerate((-5.0, 7.0, 13.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "qsilver")
    # 先：白銀の受けと、氷の冠の輪（8本の棘）、輪の中に浮かぶ紫の記憶の結晶
    m.box("cup", (6.6, 16.0, 6.6), (9.4, 17.0, 9.4), "qsilver", tags={"base": 4.8})
    for k in range(8):
        a = 2 * math.pi * k / 8
        x, z = 8.0 + 3.0 * math.cos(a), 8.0 + 3.0 * math.sin(a)
        h = 4.0 if k % 2 == 0 else 3.0
        m.box(f"crown_{k}", (x - 0.5, 17.0, z - 0.5), (x + 0.5, 17.0 + h, z + 0.5), "qice")
    violet(m, "gem", (6.9, 19.0, 6.9), (9.1, 22.5, 9.1), tags={"figure": True})
    m.box("ring_base", (5.2, 16.6, 5.2), (10.8, 17.2, 10.8), "qsilver")
    return m


def build_bell_staff():
    m = JavaModel("queen_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "qice")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 17.0, 8.4), "qsilver", tags={"filigree": 3})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "qgown", tags={"wrap": True})
    # 先：白銀の三日月（横木）から下がる氷の鈴と紫の舌・左右のオーロラのリボン
    m.box("crescent", (4.5, 21.5, 7.4), (11.5, 22.5, 8.6), "qsilver", tags={"base": 4.8})
    m.box("crescent_l", (4.0, 22.5, 7.4), (5.0, 24.0, 8.6), "qsilver")
    m.box("crescent_r", (11.0, 22.5, 7.4), (12.0, 24.0, 8.6), "qsilver")
    m.box("hanger", (7.6, 20.0, 7.6), (8.4, 21.5, 8.4), "qsilver")
    m.box("bell_top", (7.0, 19.0, 7.0), (9.0, 20.0, 9.0), "qice")
    m.box("bell_mid", (6.5, 17.5, 6.5), (9.5, 19.0, 9.5), "qice")
    m.box("bell_lip", (6.0, 16.75, 6.0), (10.0, 17.5, 10.0), "qice", tags={"base": 4.6})
    violet(m, "clapper", (7.5, 15.75, 7.5), (8.5, 16.75, 8.5))
    aurora(m, "ribbon_l", (4.2, 17.0, 7.85), (4.8, 21.5, 8.15))
    aurora(m, "ribbon_r", (11.2, 17.0, 7.85), (11.8, 21.5, 8.15))
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。三日月の氷の腕と、紫の弭。"""
    m = JavaModel("queen_bow", 64, 64)
    m.box("grip", (6.9, 0, 7.1), (8.9, 5, 8.9), "qsilver", tags={"filigree": 2})
    m.box("grip_wrap", (6.7, 1.5, 6.9), (9.1, 3.5, 9.1), "qnavy")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.7, y0, 7.35), (x + 0.7, y1, 8.65), "qice", tags={"base": 4.0 + 0.2 * k})
        m.box(f"lower_{k}", (x - 0.7, -y1 + 5.0, 7.35), (x + 0.7, -y0 + 5.0, 8.65), "qice", tags={"base": 4.0 + 0.2 * k})
    aurora(m, "line_up", (7.2, 6.0, 7.25), (7.6, 12.0, 8.75))
    aurora(m, "line_dn", (7.2, -7.0, 7.25), (7.6, -1.0, 8.75))
    violet(m, "tip_top", (9.8, 19.0, 7.4), (11.2, 20.8, 8.6))
    violet(m, "tip_bottom", (9.8, -15.8, 7.4), (11.2, -14.0, 8.6))
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "qgown")
    return m


def build_daggers():
    """大きさは流紋の双短剣と同じ。細く薄い氷の刃と、白銀の鍔・紫の柄頭。"""
    m = JavaModel("queen_daggers", 64, 64)
    violet(m, "pommel", (7.3, -3.0, 7.3), (8.7, -1.6, 8.7))
    m.box("pommel_cap", (7.2, -1.6, 7.2), (8.8, -1.2, 8.8), "qsilver")
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "qnavy", tags={"wrap": True})
    m.box("guard", (5.5, 4.0, 7.2), (10.5, 4.9, 8.8), "qsilver", tags={"base": 4.8})
    m.box("guard_l", (5.0, 4.4, 7.4), (5.5, 5.6, 8.6), "qice")
    m.box("guard_r", (10.5, 4.4, 7.4), (11.0, 5.6, 8.6), "qice")
    for k, (x0, y0, x1, y1) in enumerate(((6.9, 4.9, 9.1, 9.0), (7.1, 9.0, 8.9, 13.0), (7.35, 13.0, 8.65, 16.5),
                                         (7.6, 16.5, 8.4, 18.5))):
        m.box(f"blade_{k}", (x0, y0, 7.7), (x1, y1, 8.3), "qice", tags={"base": 4.2})
    aurora(m, "edge", (7.85, 5.5, 7.6), (8.15, 15.5, 8.4))
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。白銀の筒と拳、甲に六つの花びらの氷華（紫のしべ）。"""
    m = JavaModel("queen_gauntlets", 64, 64)
    m.box("cuff", (5.4, 4.2, 5.4), (10.6, 7.6, 10.6), "qsilver", tags={"filigree": 3})
    m.box("cuff_ring", (5.2, 4.0, 5.2), (10.8, 4.8, 10.8), "qice")
    m.box("wrist_ring", (5.3, 7.4, 5.3), (10.7, 8.0, 10.7), "qsilver", tags={"base": 4.8})
    m.box("fist", (5.5, 8.0, 5.5), (10.5, 11.0, 10.5), "qsilver", tags={"edge_bright": "top"})
    for k, x in enumerate((5.8, 7.45, 9.1)):
        m.box(f"knuckle_{k}", (x, 9.8, 5.0), (x + 1.1, 11.0, 5.5), "qice")
    # 氷華：甲の6枚の花びら（縦と、ななめ2本）と、まん中の紫のしべ
    # （ブロックのモデルは45度までしか傾けられないので、縦と、左右のななめ45度の3本で6つの花びらにする）
    for k, ang in enumerate((0.0, 45.0, -45.0)):
        m.box(f"petal_{k}", (7.7, 7.4, 10.5), (8.3, 11.6, 11.1), "qice", rot=((8.0, 9.5, 10.8), "z", ang), tags={"base": 4.6})
    violet(m, "pistil", (7.4, 8.9, 10.9), (8.6, 10.1, 11.4))
    return m


WEAPONS = (
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "女王の氷冠剣（ナイト）",
     "冠の形の白銀の鍔と、氷の刃のオーロラのすじ\n柄頭の紫の記憶の結晶（中に人影）"),
    (build_staff, "staff", lambda: weapon_display("staff"), "女王の記憶杖（ウィザード）",
     "白銀の杖の先の氷の冠の輪と\nその中に浮かぶ紫の記憶の結晶"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "女王の雪鈴杖（ヒーラー）",
     "白銀の三日月から下がる氷の鈴と紫の舌\n左右のオーロラのリボン"),
    (build_bow, "bow", lambda: phase6_display("bow"), "女王の霜月弓（アーチャー）",
     "三日月に反った氷の腕と紫の弭\n握りのそばのオーロラのすじ"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "女王の双氷刃（ローグ）",
     "細く薄い氷の刃とオーロラの刃先\n白銀の鍔・紫の柄頭"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "女王の氷華拳（モンク）",
     "白銀の筒と拳・氷の拳頭\n甲に六つの花びらの氷華（紫のしべ）"),
)


# ================================================================ 書き出し

def paint_armor(g):
    g.pack()
    return g.paint(QueenArmorPainter(g), frames=1)


def preview(g, tex, path, scale=10):
    from render import render_many
    from PIL import Image
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    ims = [render_many([(man, mtex), (g, tex)], yaw=y, pitch=p, scale=scale, size=(260, 460), center=(0, 20, 0))
           for y, p, _ in VIEWS]
    s = Image.new("RGBA", (260 * 4, 460), (40, 44, 52, 255))
    for k, im in enumerate(ims):
        s.alpha_composite(im, (260 * k, 0))
    s.save(path)


def make_armor_sheet(key, g, tex, path):
    import queen_icons
    from setsheet import make_set_sheet
    cfg = SETS[key]
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    full = [(man, mtex), (g, tex)]
    icons = [(label, queen_icons.icon(item)) for label, _, item in cfg["pieces"]]
    piece_views = [(label, -145, 14, [(man, mtex), (subset(g, PIECE_BONES[slot]), tex)])
                   for label, slot, _ in cfg["pieces"]]
    job = cfg["title"].split("（")[1].rstrip("）")
    items = [
        {"label": "フルセット", "rarity": "エピック・Lv42・" + job + "専用", "note": cfg["note"], "pairs": full,
         "views": [(lab, y, p) for y, p, lab in VIEWS], "icons": icons},
        {"label": "部位ごと", "rarity": "着た場所だけ表示（紫とオーロラは光る）", "note": "", "pairs": full, "views": piece_views,
         "icons": icons, "icon_cell": 40},
    ]
    make_set_sheet(path, cfg["title"], "女王シリーズ（10階・忘却の女王のレア）／ 11月30日【補完】／ 128×128の絵", items, row_h=460)


def save_icons(repo):
    import json
    import queen_icons
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    for name in queen_icons.ARMOR_NAMES:
        queen_icons.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        with open(os.path.join(base, "models/item", name + ".json"), "w", encoding="utf-8") as fp:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}}, fp,
                      ensure_ascii=False, indent=2)
            fp.write("\n")


def make_weapons(repo, out):
    import queen_icons
    rows = []
    for build, kind, disp, label, note in WEAPONS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        frames = m.paint(QueenWeaponPainter(m), frames=1)
        icon = queen_icons.icon(m.name)
        weapons.export_weapon(repo, m.name, m, frames, icon, kind, CREDIT, display=disp())
        rows.append({"label": label, "rarity": "エピック（忘却の女王のレア）", "note": note, "model": m, "tex": frames[0], "icon": icon})
        print("wrote", m.name, "部品", len(m.elements), "光る部品", sum(1 for e in m.elements if e.glow))
    from setsheet import make_set_sheet
    palette = [
        ("白銀・氷", [RAMPS["qsilver"][i] for i in (2, 4, 6)] + [RAMPS["qice"][i] for i in (2, 4, 6)]),
        ("紫の記憶の結晶（光る）", [RAMPS["qviolet"][i] for i in (2, 3, 4, 5)]),
        ("オーロラ（光る）・藍・白", [RAMPS["qaurora"][3], RAMPS["qaurora"][5], RAMPS["qnavy"][3], RAMPS["qgown"][5]]),
    ]
    path = os.path.join(repo, "docs", "gear", "queen_sheet.png")
    make_set_sheet(path, "女王シリーズの武器（10階・忘却の女王のレア）",
                   "エピック・紫の結晶とオーロラは光る｜11月30日【補完】：白銀・氷・冠・記憶の結晶・オーロラ", rows, palette=palette)
    import shutil
    shutil.copy(path, os.path.join(out, "queen_weapons_sheet.png"))


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_queen"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    for key in SETS:
        g = SETS[key]["build"]()
        frames = paint_armor(g)
        used = max(c.uv[1] + c.block()[1] for c in g.elements)
        print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
        preview(g, frames[0], os.path.join(out, "queen_%s_preview.png" % key))
        if preview_only:
            continue
        g.save(repo, "armor", frames)
        make_armor_sheet(key, g, frames[0], os.path.join(repo, "docs/gear", "queen_%s_sheet.png" % key))
    if not preview_only:
        save_icons(repo)
        make_weapons(repo, out)


if __name__ == "__main__":
    main()
