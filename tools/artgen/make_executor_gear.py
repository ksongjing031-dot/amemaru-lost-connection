"""執行者シリーズ（15階のボス「断絶の執行者」のレア。職業ごと。エピック）の見た目（12月1日【補完】）。

  python3 tools/artgen/make_executor_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（Phase 0-A 10章の断絶の執行者：白い仮面の長身の処刑人。外套は切れた糸の束。両手に白い大鋏。色は白・灰・切れ目の黒）：
**白い仮面**（つるりとした白。目の切れ目が一つ）・**白い板**（ふちに細い溝）・**切れ目**（黒い溝と、その奥で白く光る線）・
**切れた糸の束**（灰白の縦の糸。すそはちぎれて不ぞろい）・**白い大鋏の刃**（白い鋼。研ぎ目と明るい刃先）・灰色の布と革・黒。
プレイヤーの品は「断ち切る者の品を、結び直す者の品にした」形（【補完】）で、ところどころの**結び目が青緑に光る**（結び直しの色。
15階の結び直しの光の糸と同じ）。エピックなので、切れ目の白い光と結び目の青緑だけが光る（GeckoLib の `_glowmask`）。
15階の工房の星見シリーズ（黒い回路石・夜空の色・星）とは、地の色（白と灰と黒・色みなし）と、仮面と糸の束と切れ目の形で見分ける。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、ボスのレアも
職業ごとに一段豪華な形（GeckoLib で描く。回る・浮かぶ部品と光る筋。技の仕組みは変えない）：
  ナイト    ＝断ち大剣：白い大鋏のもう片方の刃（断ち鋏の双剣と対）。刃を斜めに横切る切れ目で上と下に分かれ、上の刃は少し浮いて、
              また合わさる。鍔は大鋏の指輪と、青緑に光る鋲の結び目。まわりを、切れた糸がめぐる
  ウィザード＝断章書（魔導書）：白い表紙を黒い切れ目が横切る書。切り離された四枚の頁が上で輪になって回り、青緑の糸で書とつながる
  ヒーラー  ＝籠鈴杖：杖の先に、白い糸を編んだ小さな鳥かご（扉がひらいている）。中で白い鈴がゆれ、上に青緑の結び目
  アーチャー＝双鋏弓：二枚の白い鋏の刃を腕にした弓。握りのまん中に大きな鋲（青緑の結び目）。弦は白く光る糸、腕の先に糸の房
  ローグ    ＝仮面刃：白い仮面のかけらを研いだ、反りのある刃（目の切れ目が一つ残る。奥が白く光る）。手のまわりを三つの仮面のかけらがめぐる
  モンク    ＝束糸拳：切れた糸の束を幾重にも巻いた籠手。白い板の拳と切れ目、手の甲の三つの青緑の結び目、垂れる糸の端

座標：武器は Java 版のモデルと同じ座標（make_scorch_steel_gear.py の Weapon）。魔導書は灼鋼の魔導書と同じまん中と向き。
仕様書：docs/gear/executor.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick, plane_uv, repeat  # noqa: E402
from make_halo_gear import seg_ring  # noqa: E402

CREDIT = "AMEMARU: 執行者シリーズ（12月1日。tools/artgen/make_executor_gear.py で生成）"
PREFIX = "executor"
LEVEL = 64


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 白い仮面（つるりとした白）
    "ex_mask": ramp("#7C858F", "#979FA9", "#B2B9C2", "#CBD1D8", "#E0E5EA", "#F0F3F6", "#FFFFFF"),
    # 白い板（鎧）
    "ex_plate": ramp("#5A626C", "#747D88", "#909AA4", "#ADB6BF", "#C8CFD6", "#DFE4E9", "#F3F6F8"),
    # 灰色の布
    "ex_garb": ramp("#3E444C", "#535A63", "#69717B", "#808892", "#98A0A9", "#B1B8C0", "#CBD1D7"),
    # 切れた糸の束（灰白）
    "ex_thread": ramp("#5C636C", "#747C86", "#8E96A0", "#A8B0B9", "#C1C8D0", "#D8DDE3", "#EEF1F4"),
    # 切れ目の黒
    "ex_black": ramp("#000000", "#040508", "#080A10", "#0D1018", "#131722", "#1A1F2C", "#232938"),
    # 白い大鋏の鋼
    "ex_steel": ramp("#56606C", "#717C88", "#8E99A5", "#ABB5BF", "#C6CED6", "#DEE4EA", "#F4F7FA"),
    # 灰色の革
    "ex_leather": ramp("#2E3236", "#3B4046", "#4A5057", "#5A6168", "#6C737B", "#80878F", "#959CA3"),
    # 頁（白い紙）
    "ex_page": ramp("#8C939B", "#A3AAB1", "#BAC0C6", "#CFD4D9", "#E1E5E8", "#EEF1F3", "#FAFBFC"),
})
# 光る所の色（光の絵にそのまま写す）
CUT_GLOW = ramp("#B4BECA", "#C4CCD6", "#D2D9E1", "#E0E5EB", "#F0F3F6", "#FFFFFF")
KNOT_GLOW = ramp("#1F9585", "#38B9A6", "#6FE3D0", "#B0F5EA", "#E0FFF8", "#FFFFFF")


class ExecutorPaint:
    """執行者シリーズの塗り方（防具と武器で共通）。"""

    def paint_ex_mask(self, c):
        """白い仮面：つるりとした白（ふちだけ少し暗い）。"""
        d = c.edge_dist()
        tone = c.el.tags.get("base", 5.1) + (self.tex(c, 1701) - 0.5) * 0.12 + self.bevel(c, up=0.4, down=0.9)
        if min(d.values()) == 0 and c.W > 2 and c.H > 2:
            tone -= 0.35
        return pick(RAMPS["ex_mask"], tone)

    def paint_ex_plate(self, c):
        """白い板：ふちに細い溝。cut で、面を斜めに横切る黒い切れ目（光る線は別の部品）。"""
        tags = c.el.tags
        d = c.edge_dist()
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.2, down=1.1) + (self.tex(c, 1711) - 0.5) * 0.15 \
            + (self.blob(c, 2.4, 1712 + self.eid(c)) - 0.5) * 0.2
        if min(d.values()) == 1 and c.W > 3 and c.H > 3:
            tone -= 0.8
        if tags.get("cut") and c.face.d not in ("up", "down") and c.W >= 4 and c.H >= 4:
            if abs((c.i - c.W / 2.0) - (c.j - c.H / 2.0) * 0.8) < 0.55:
                return pick(RAMPS["ex_black"], 2.0)
        return pick(RAMPS["ex_plate"], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・pleats・toe_split・wrap。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 1791) - 0.5) * 0.16 + (self.blob(c, 2.0, 1792) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], tags.get("trim_tone", 4.2))
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], tags.get("trim_tone", 4.2))
        return col

    def paint_ex_garb(self, c):
        return self.cloth(c, "ex_garb", c.el.tags.get("base", 3.8))

    def paint_ex_leather(self, c):
        """灰色の革：stitch で縫い目の点。"""
        tags = c.el.tags
        col = self.cloth(c, "ex_leather", tags.get("base", 3.6))
        if tags.get("stitch") and c.face.d not in ("up", "down") and c.edge_dist()["top"] == 1 and c.i % 2 == 0:
            col = pick(RAMPS["ex_thread"], 4.4)
        return col

    def paint_ex_thread(self, c):
        """切れた糸の束：縦の糸の筋（1ピクセルごとに明るさがちがう。ところどころ灰の糸）。frayed で、下のふちがちぎれて不ぞろい。"""
        tags = c.el.tags
        tone = tags.get("base", 4.3) + (self.tex(c, 1721) - 0.5) * 0.3 + self.bevel(c, up=0.5, down=0.7)
        u, v = plane_uv(c)
        strand = ((int(math.floor(u * 2.0)) * 37 + self.eid(c) * 11) % 13) / 13.0
        tone += (strand - 0.5) * 1.2
        if strand < 0.12:
            tone -= 1.0
        if tags.get("frayed") and c.face.d not in ("up", "down"):
            bottom = c.edge_dist()["bottom"]
            reach = int(strand * 3)
            if bottom < reach:
                return None
        return pick(RAMPS["ex_thread"], tone)

    def paint_ex_black(self, c):
        tone = c.el.tags.get("base", 2.0) + (self.tex(c, 1731) - 0.5) * 0.4 + self.bevel(c, up=0.6, down=0.3)
        return pick(RAMPS["ex_black"], tone)

    def paint_ex_steel(self, c):
        """白い大鋏の鋼：縦の研ぎ目と、edge で刃先（左か右の1ピクセル）が明るい。"""
        tags = c.el.tags
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.2, down=1.0) + (self.tex(c, 1741) - 0.5) * 0.15
        if abs(float(c.n[2])) > 0.6 and c.j % 4 == 1:
            tone -= 0.35
        d = c.edge_dist()
        edge = tags.get("edge")
        if edge and ((edge == "left" and d["left"] == 0) or (edge == "right" and d["right"] == 0)):
            tone += 1.6
        return pick(RAMPS["ex_steel"], tone)

    def paint_ex_page(self, c):
        """頁（白い紙）：stack で横の面に紙の重なり、text で灰色の行。"""
        tags = c.el.tags
        tone = tags.get("base", 4.8) + (self.tex(c, 1751) - 0.5) * 0.3
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.4 + (0.6 if c.j % 2 else -0.4)
        elif tags.get("text") and c.face.d in ("front", "back") and c.j % 2 == 1 and 0 < c.i < c.W - 1 and (c.i + self.eid(c)) % 5:
            tone = 2.6
        return pick(RAMPS["ex_page"], tone)

    # ---------------------------------------------------------------- 光る所

    def paint_ex_cut(self, c):
        """切れ目の奥の白い光。"""
        tone = c.el.tags.get("base", 3.6) + (self.tex(c, 1761) - 0.5) * 0.5
        return glow_pick(CUT_GLOW, tone)

    def paint_ex_knot(self, c):
        """結び目の青緑の光：まん中ほど明るい。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.6) + inner * 1.0 + (self.tex(c, 1762) - 0.5) * 0.4
        return glow_pick(KNOT_GLOW, tone)


class ExecutorArmorPainter(ExecutorPaint, RyumonPaint, ArmorPainter):
    pass


class ExecutorWeaponPainter(ExecutorPaint, RyumonPaint, Painter):
    pass


# ================================================================ 防具（エピック：切れ目の白と、結び目の青緑だけが光る。動かない）

def seam(g, bone, name, center, length, angle, front=True):
    """光る切れ目：黒い溝（細い棒）と、その前の白い光の線。center は溝のまん中、angle は z のまわりの傾き（度）。
    front なら −z の面（前）に、そうでなければ +z の面（うしろ）に向ける。"""
    cx, cy, cz = center
    out = -1.0 if front else 1.0
    g.cube(bone, name, (cx - length / 2.0, cy - 0.5, cz - 0.5), (length, 1, 1), "ex_black", inflate=-0.16,
           rot=(0, 0, angle), pivot=(cx, cy, cz), tags={"base": 1.8})
    g.cube(bone, name + "_glow", (cx - length / 2.0, cy - 0.5, cz + out * 0.3 - 0.5), (length, 1, 1), "ex_cut", inflate=-0.33,
           rot=(0, 0, angle), pivot=(cx, cy, cz + out * 0.3), glow=True, tags={"base": 4.0})


def knot(g, bone, name, center, size=1, inflate=-0.1, base=2.8):
    cx, cy, cz = center
    g.cube(bone, name, (cx - size / 2.0, cy - size / 2.0, cz - size / 2.0), (size, size, size), "ex_knot", inflate=inflate, glow=True,
           tags={"base": base})


def strands(g, bone, name, x0, x1, y_top, z0, lengths, depth=1, mat="ex_thread", knots=(), base=4.3, step=1.0):
    """切れた糸の束：x0 から x1 まで、1ピクセルずつの縦の糸（長さは lengths をくり返す）。knots は（何本目, 上からの高さ）。"""
    n = int(round((x1 - x0) / step))
    for k in range(n):
        length = lengths[k % len(lengths)]
        x = x0 + k * step
        g.cube(bone, f"{name}_{k}", (x, y_top - length, z0), (1, length, depth), mat, inflate=-0.05 if k % 2 else 0.0,
               tags={"base": base + (0.3 if k % 3 == 0 else -0.2), "frayed": True})
    for idx, (k, dy) in enumerate(knots):
        x = x0 + k * step + 0.5
        knot(g, bone, f"{name}_knot_{idx}", (x, y_top - dy, z0 + depth / 2.0 + (0.45 if depth == 1 else 0.0)), inflate=-0.05)


def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 仮面兜：のっぺりとした白い仮面の兜・目の切れ目が一つ（奥が白く光る）・頭の上の、大鋏の刃のような白いとさか
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "ex_mask", inflate=1.0, tags={"base": 5.0})
    seam(g, H, "eye", (0.0, 27.6, -5.05), 7, 0)
    g.cube(H, "crest", (-0.5, 32.6, -4.0), (1, 4, 8), "ex_steel", inflate=0.0, rot=(-10, 0, 0), pivot=(0, 33, 0),
           tags={"base": 4.7, "edge": "right"})
    g.cube(H, "crest_spine", (-0.5, 32.4, 2.6), (1, 5, 1), "ex_black", inflate=0.05, rot=(-10, 0, 0), pivot=(0, 33, 0), tags={"base": 2.4})
    g.cube(H, "crest_tip", (-0.5, 35.8, -5.4), (1, 1, 2), "ex_steel", inflate=-0.1, rot=(-10, 0, 0), pivot=(0, 33, 0), tags={"base": 5.3})
    pair(g, H, H, "cheek", (-5.2, 24.2, -4.6), (1, 4, 5), "ex_plate", tags={"base": 4.2})
    # 糸衣（重鎧）：黒い切れ目の走る白い板の胴・胸の斜めの切れ目（光る）・黒い帯と結び目の留め具・背の切れた糸の外套
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "ex_plate", inflate=1.0, tags={"base": 4.5})
    seam(g, B, "chest_cut", (0.0, 18.5, -3.05), 10, 32)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "ex_black", inflate=-0.2, tags={"base": 2.2})
    knot(g, B, "belt_knot", (0.0, 12.0, -3.9), size=2, inflate=-0.35, base=3.0)
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "ex_plate", tags={"base": 4.2, "cut": True})
    strands(g, B, "cape", -4.5, 4.5, 23.6, 3.0, (12, 10, 13, 11, 9, 12, 10, 13, 11), knots=((1, 4), (4, 7), (7, 3)))
    g.cube(B, "cape_bar", (-5, 22.6, 2.6), (10, 1, 2), "ex_black", inflate=0.0, tags={"base": 2.6})
    # 腕：灰の下着に白い板の二の腕と小手・2段の肩当て（白い板と、切れ目の板）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "ex_garb", inflate=0.55, tags={"base": 3.2})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "ex_plate", inflate=-0.3, tags={"base": 4.4})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "ex_plate", inflate=-0.3, tags={"base": 4.6})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "ex_plate", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 4.8, "cut": True})
    pair(g, RA, LA, "pauldron_1", (-9.8, 20.0, -3.0), (6, 2, 6), "ex_black", rot=(0, 0, -20), pivot=(-5, 23, 0), tags={"base": 2.6})
    # 脚：白い板の脚甲・膝の切れ目
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "ex_plate", inflate=0.6, tags={"base": 4.4})
    pair(g, RL, LL, "knee", (-3.4, 5.0, -3.1), (3, 3, 1), "ex_plate", tags={"base": 4.8})
    pair(g, RL, LL, "knee_cut", (-2.4, 6.3, -3.35), (1, 1, 1), "ex_cut", inflate=-0.28, glow=True, tags={"base": 4.0})
    # 足：白い鉄靴・黒い底・足首の糸の房
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "ex_plate", inflate=0.8, tags={"base": 4.3})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "ex_black", inflate=-0.05, tags={"base": 2.4})
    pair(g, RB, LB, "tassel", (-5.0, 1.0, -0.5), (1, 3, 1), "ex_thread", inflate=-0.1, tags={"base": 4.6, "frayed": True})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 半面帽：高い灰色の帽子（三段に細くなる）と、左目をおおう白い半面（目の切れ目）
    g.cube(H, "brim", (-5.5, 31, -5.5), (11, 1, 11), "ex_garb", inflate=0.1, tags={"base": 3.2})
    g.cube(H, "crown_0", (-4, 32, -4), (8, 3, 8), "ex_garb", inflate=0.2, tags={"base": 3.6, "trim": "ex_thread"})
    g.cube(H, "crown_1", (-3, 35, -3), (6, 3, 6), "ex_garb", inflate=0.1, tags={"base": 3.8})
    g.cube(H, "crown_2", (-2, 38, -2), (4, 2, 4), "ex_garb", inflate=0.0, rot=(0, 0, 8), pivot=(0, 38, 0), tags={"base": 4.0})
    knot(g, H, "crown_knot", (1.0, 40.6, 0.0), inflate=-0.05, base=3.0)
    g.cube(H, "half_mask", (0.0, 25.0, -5.2), (4, 5, 1), "ex_mask", inflate=0.05, tags={"base": 5.2})
    seam(g, H, "mask_eye", (2.0, 27.8, -5.45), 3, 0)
    # 糸衣（法衣）：灰色の長衣・白い襟・胸の斜めの切れ目・帯・幾重にも垂らした糸の束（前のすそとうしろ）
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "ex_garb", inflate=0.75, tags={"base": 3.6})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "ex_mask", inflate=0.3, tags={"base": 4.8})
    seam(g, B, "robe_cut", (0.5, 17.5, -2.85), 7, -35)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "ex_black", inflate=0.12, tags={"base": 2.4})
    strands(g, B, "front_tassels", -4.0, 4.0, 11.4, -3.6, (5, 4, 6, 5, 4, 6, 5, 4), knots=((2, 3), (5, 4)))
    strands(g, B, "back_tassels", -4.0, 4.0, 22.0, 2.75, (16, 14, 17, 15, 14, 16, 15, 17), knots=((1, 6), (4, 10), (6, 4)))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ex_garb", inflate=0.5, tags={"base": 3.6})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "ex_mask", inflate=-0.4, tags={"base": 4.8})
    pair(g, RA, LA, "sleeve_tassel", (-8.8, 8.6, -0.5), (1, 3, 1), "ex_thread", inflate=-0.05, tags={"base": 4.4, "frayed": True})
    # 下衣：灰色と、すその糸の房
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "ex_garb", inflate=0.75, tags={"base": 3.4})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "ex_thread", inflate=0.5, tags={"base": 4.2, "frayed": True})
    # 布靴：白い布と、つま先の黒い切れ目
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "ex_mask", inflate=0.6, tags={"base": 4.6})
    pair(g, RB, LB, "toe_cut", (-2.9, 0.8, -2.95), (2, 1, 1), "ex_black", inflate=-0.2, tags={"base": 2.0})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 白ヴェール：白い薄布のヴェール・目もとの細い切れ目（白く光る）・額の青緑の結び目
    hood(g, "ex_thread", tags={"base": 4.9})
    g.cube(H, "veil", (-4, 23.2, -5.1), (8, 4, 1), "ex_thread", inflate=-0.05, tags={"base": 5.0, "frayed": True})
    seam(g, H, "veil_eye", (0.0, 27.4, -5.15), 7, 0)
    knot(g, H, "brow_knot", (0.0, 29.4, -5.5), size=2, inflate=-0.4, base=3.2)
    # 糸衣（白衣）：結び直した白い糸の法衣・肩から背へ並ぶ結び目・白い襟・帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "ex_thread", inflate=0.75, tags={"base": 4.7})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "ex_mask", inflate=0.3, tags={"base": 4.9})
    for k, (x, y, z) in enumerate(((-3.5, 23.6, -1.5), (3.5, 23.6, -1.5), (-2.6, 21.0, 2.9), (2.6, 21.0, 2.9),
                                   (-1.4, 18.2, 2.9), (1.4, 18.2, 2.9), (0.0, 15.4, 2.9))):
        knot(g, B, f"knot_{k}", (x, y, z), inflate=-0.12, base=2.8)
    for k, (x, y) in enumerate(((-2.6, 21.0), (2.6, 21.0), (-1.4, 18.4), (1.4, 18.4), (0.0, 15.8))):
        knot(g, B, f"front_knot_{k}", (x, y, -2.9), inflate=-0.12, base=2.8)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "ex_garb", inflate=0.12, tags={"base": 3.2})
    knot(g, B, "belt_knot", (0.0, 11.5, -3.6), inflate=-0.05, base=3.2)
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "ex_thread", tags={"base": 4.6, "frayed": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ex_thread", inflate=0.5, tags={"base": 4.6})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "ex_mask", inflate=-0.4, tags={"base": 4.9})
    # 白下衣：すそに小さな結び目
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "ex_thread", inflate=0.75, tags={"base": 4.6})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "ex_mask", inflate=0.5, tags={"base": 4.6})
    pair(g, RL, LL, "hem_knot", (-2.4, 2.0, -3.75), (1, 1, 1), "ex_knot", inflate=-0.15, glow=True, tags={"base": 2.8})
    # 白靴：糸の紐
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "ex_mask", inflate=0.6, tags={"base": 4.7})
    pair(g, RB, LB, "lace", (-3.4, 1.6, -2.85), (3, 1, 1), "ex_thread", inflate=-0.1, tags={"base": 3.8})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 刃羽根帽：灰色の革の帽子と、片側に立てた二枚の小さな鋏の刃（羽根のように）
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "ex_leather", inflate=0.75, tags={"base": 3.8, "stitch": True})
    g.cube(H, "visor", (-4, 28.6, -6.6), (8, 1, 2), "ex_leather", tags={"base": 3.4})
    for k, (rz, h) in enumerate(((-16, 8), (-34, 7))):
        g.cube(H, f"blade_{k}", (4.4, 30.0, -1.0 + k * 1.6), (1, h, 1), "ex_steel", inflate=-0.08, rot=(0, 0, rz),
               pivot=(4.9, 30.0, -0.5 + k * 1.6), tags={"base": 4.8, "edge": "left"})
    knot(g, H, "blade_knot", (5.0, 30.3, 0.3), inflate=-0.15, base=3.0)
    # 糸衣（革鎧）：灰色の革の胴・右の肩の白い板・背に結んだ糸の束・矢筒（白い大鋏の指輪の形）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "ex_leather", inflate=0.6, tags={"base": 3.8, "stitch": True})
    seam(g, B, "jerkin_cut", (1.0, 17.0, -2.75), 6, 40)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "ex_black", tags={"base": 2.4})
    strands(g, B, "back_bundle", -3.0, 1.0, 21.6, 2.65, (9, 8, 10, 8), knots=((1, 2),))
    g.cube(B, "quiver", (1.4, 13, 2.6), (2, 9, 2), "ex_steel", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 4.4})
    seg_ring_armor(g, B, "quiver_ring", (3.8, 23.2, 3.6), 1.4, 8, rot_z=22.5, pivot=(2.5, 17.5, 3.6))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ex_leather", inflate=0.45, tags={"base": 3.6})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "ex_plate", inflate=-0.35, tags={"base": 4.4})
    g.cube(RA, "shoulder_plate", (-9.6, 21.8, -3.2), (6, 2, 6), "ex_plate", rot=(0, 0, -15), pivot=(-5, 23, 0), tags={"base": 4.8, "cut": True})
    # 革脚絆：灰色と、すねの白い板
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "ex_leather", inflate=0.45, tags={"base": 3.6})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "ex_plate", tags={"base": 4.6})
    # 長靴：灰色と、折り返しの糸の房
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "ex_leather", inflate=0.7, tags={"base": 3.4})
    pair(g, RB, LB, "cuff", (-4.4, 4.2, -2.5), (5, 1, 5), "ex_leather", inflate=0.3, tags={"base": 4.0})
    pair(g, RB, LB, "tassel", (-4.9, 2.0, -1.0), (1, 2, 1), "ex_thread", inflate=-0.08, tags={"base": 4.6, "frayed": True})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "ex_black", inflate=-0.1)
    return g


def seg_ring_armor(g, bone, name, center, radius, count, rot_z=0.0, pivot=None):
    """防具の小さな輪（x を向く輪。矢筒の指輪）：輪にそって向いた短い棒。"""
    cx, cy, cz = center
    for k in range(count):
        a_deg = 360.0 / count * k
        a = math.radians(a_deg)
        y, z = cy + math.sin(a) * radius, cz + math.cos(a) * radius
        g.cube(bone, f"{name}_{k}", (cx - 0.5, y - 0.5, z - 1.0), (1, 1, 2), "ex_steel", inflate=-0.22,
               rot=(-(a_deg + 90), 0, 0), pivot=(cx, y, z), tags={"base": 4.8})


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 白面：黒い頭巾と、顔ぜんぶをおおう白い仮面（目の切れ目が一つ）
    hood(g, "ex_black", tags={"base": 2.6})
    g.cube(H, "mask", (-4, 23.4, -5.15), (8, 8, 1), "ex_mask", tags={"base": 5.2})
    seam(g, H, "mask_eye", (0.0, 27.6, -5.4), 6, 0)
    # 糸衣（黒装束）：黒い装束・肩から垂らした切れた糸の束・胸を交差する帯と、白い刃のかけら・腰の袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "ex_black", inflate=0.6, tags={"base": 3.0})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "ex_garb", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.4})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "ex_garb", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.4})
    g.cube(B, "shard", (-1.0, 16.8, -3.9), (2, 3, 1), "ex_steel", inflate=-0.05, rot=(0, 0, 15), pivot=(0, 18.3, -3.4),
           tags={"base": 5.0, "edge": "left"})
    knot(g, B, "strap_knot", (0.0, 18.0, -3.95), inflate=-0.12, base=3.0)
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "ex_garb", inflate=0.05, tags={"base": 3.2})
    strands(g, B, "shoulder_bundle_r", -4.6, -1.6, 23.8, 2.75, (10, 12, 9), knots=((1, 3),))
    strands(g, B, "shoulder_bundle_l", 1.6, 4.6, 23.8, 2.75, (11, 9, 12), knots=((1, 5),))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "ex_black", inflate=0.45, tags={"base": 2.8})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "ex_thread", inflate=-0.35, tags={"base": 4.4})
    # 黒脚絆：すねに巻いた糸
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "ex_black", inflate=0.45, tags={"base": 2.6})
    for k, y in enumerate((5.4, 8.4)):
        pair(g, RL, LL, f"wrap_{k}", (-4.4, y, -2.5), (5, 1, 5), "ex_thread", inflate=-0.05, tags={"base": 3.4 - 0.2 * k})
    # 足袋：黒と、白い薄板の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "ex_black", inflate=0.6, tags={"toe_split": True, "base": 2.6})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "ex_plate", inflate=-0.2, tags={"base": 4.6})
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 糸鉢巻：より合わせた糸の鉢巻と、うしろで結んで長く垂れる端（青緑の結び目）
    g.cube(H, "band", (-4, 29.05, -4), (8, 1, 8), "ex_thread", inflate=1.05, tags={"base": 4.4})
    knot(g, H, "band_knot", (0.0, 29.5, 5.4), size=2, inflate=-0.35, base=3.0)
    for k, (x, rz) in enumerate(((-1.5, 10), (0.5, -12))):
        g.cube(H, f"tail_{k}", (x, 21.0, 5.0), (1, 8, 1), "ex_thread", inflate=-0.05, rot=(12, 0, rz), pivot=(x + 0.5, 29.0, 5.2),
               tags={"base": 4.4, "frayed": True})
    # 糸衣（道着）：白い道着・黒い切れ目の帯（光る線）・胸を斜めに渡る糸のたすきと結び目
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "ex_mask", inflate=0.6, tags={"base": 4.9})
    g.cube(B, "lapel", (-0.5, 15.5, -2.75), (1, 8, 1), "ex_garb", inflate=-0.2, rot=(0, 0, 20), pivot=(0, 23, -2.7), tags={"base": 3.0})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "ex_black", inflate=-0.2, tags={"base": 2.2})
    g.cube(B, "belt_glow", (-4.6, 11.7, -3.15), (9, 1, 1), "ex_cut", inflate=-0.42, glow=True, tags={"base": 3.6})
    g.cube(B, "sash", (-6, 17.5, -3.3), (12, 1, 1), "ex_thread", inflate=0.0, rot=(0, 0, -40), pivot=(0, 18, -2.9), tags={"base": 4.2})
    for k, t in enumerate((-3.0, 0.0, 3.0)):
        a = math.radians(-40)
        knot(g, B, f"sash_knot_{k}", (t * math.cos(a), 18.0 + t * math.sin(a), -3.85), inflate=-0.12, base=2.8)
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "ex_mask", inflate=0.45, tags={"base": 4.8})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "ex_thread", inflate=0.4, tags={"wrap": True, "base": 4.0})
    # 袴：灰色の袴（ひだ）と、すその糸の房
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "ex_garb", inflate=0.8, tags={"pleats": True, "base": 3.6})
    pair(g, RL, LL, "hem", (-4.9, 1.0, -3), (6, 2, 6), "ex_thread", inflate=-0.05, tags={"base": 4.2, "frayed": True})
    # 草鞋：白い底と糸の鼻緒
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "ex_mask", inflate=-0.2, tags={"base": 4.6})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "ex_thread", tags={"base": 4.2})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "ex_thread", inflate=-0.05, tags={"base": 4.0})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "執行者の重鎧（ナイト）",
               "pieces": (("仮面兜", "head", PREFIX + "_knight_helm"), ("糸衣（重鎧）", "chest", PREFIX + "_knight_mantle"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "目の切れ目が一つの白い仮面の兜と、\n大鋏の刃のようなとさか。\n胸を斜めに横切る光る切れ目と、\n背の切れた糸の外套（青緑の結び目）。"},
    "wizard": {"build": build_wizard, "title": "執行者の法衣（ウィザード）",
               "pieces": (("半面帽", "head", PREFIX + "_wizard_hat"), ("糸衣（法衣）", "chest", PREFIX + "_wizard_mantle"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "三段に細くなる高い帽子と、\n左目をおおう白い半面。\n幾重にも垂らした糸の束の長衣と、\n胸の光る切れ目。"},
    "healer": {"build": build_healer, "title": "執行者の白衣（ヒーラー）",
               "pieces": (("白ヴェール", "head", PREFIX + "_healer_hood"), ("糸衣（白衣）", "chest", PREFIX + "_healer_mantle"),
                          ("白下衣", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "目もとに細い光る切れ目の\n白いヴェールと、額の結び目。\n肩から背へ星のように並ぶ\n青緑の結び目の白い法衣。"},
    "archer": {"build": build_archer, "title": "執行者の革鎧（アーチャー）",
               "pieces": (("刃羽根帽", "head", PREFIX + "_archer_cap"), ("糸衣（革鎧）", "chest", PREFIX + "_archer_mantle"),
                          ("革脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "片側に二枚の小さな鋏の刃を\n立てた灰色の革の帽子。\n右の肩の白い板・背の糸の束と、\n大鋏の指輪の形の矢筒。"},
    "rogue": {"build": build_rogue, "title": "執行者の黒装束（ローグ）",
              "pieces": (("白面", "head", PREFIX + "_rogue_mask"), ("糸衣（黒装束）", "chest", PREFIX + "_rogue_mantle"),
                         ("黒脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "顔ぜんぶをおおう白い仮面と、\n奥の光る目の切れ目。\n肩から垂らした糸の束と、\n胸の帯に留めた白い刃のかけら。"},
    "monk": {"build": build_monk, "title": "執行者の道着（モンク）",
             "pieces": (("糸鉢巻", "head", PREFIX + "_monk_headband"), ("糸衣（道着）", "chest", PREFIX + "_monk_mantle"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "より合わせた糸の鉢巻と、\nうしろの結び目・長い垂れ。\n白い道着の光る切れ目の帯と、\n結び目を並べた糸のたすき。"},
}


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def build_greatsword():
    """断ち大剣：白い大鋏のもう片方の刃（片刃。左が厚い背、右が明るい刃先）。刃を斜めに横切る切れ目で上と下に分かれ、上の刃は
    少し浮いて、また合わさる（切れ目の奥が白く光る）。鍔は大鋏の指輪（白い鋼の輪）と、まん中の青緑に光る鋲の結び目。刃のまわりを、
    切れた糸の輪がめぐる。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("upper", (8, 21, 8), parent="root")
    w.bone("threads", (8, 16, 8), parent="root")
    w.bone("rivet", (8, 8.5, 6.6), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "ex_steel", inflate=-0.15, tags={"base": 4.6})
    w.box("root", "pommel_knot", (7.5, -5.6, 7.5), (1, 1, 1), "ex_knot", inflate=-0.1, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "ex_black", inflate=0.12, tags={"wrap": True, "base": 2.6})
    w.box("root", "grip_wrap", (7.5, 0, 7.5), (1, 4, 1), "ex_thread", inflate=0.2, tags={"base": 4.2})
    # 鍔：大鋏の指輪（前を向く白い輪）と、まん中の鋲
    seg_ring(w, "root", "ring", (8, 8.5, 8), 2.7, 14, plane="xy", mat="ex_steel", glow=False, thick=1.0, base=4.6)
    w.centered("rivet", "rivet", (8, 8.5, 6.6), (2, 2, 1), "ex_knot", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.centered("rivet", "rivet_back", (8, 8.5, 9.4), (2, 2, 1), "ex_knot", inflate=-0.15, glow=True, tags={"base": 3.0})
    # 刃（下）：根もとから切れ目まで。背（左）は厚く、刃先（右）は明るい
    w.box("root", "blade_low", (5, 11.4, 7.5), (6, 9, 1), "ex_steel", inflate=0.0, tags={"base": 4.5, "edge": "right"})
    w.box("root", "spine_low", (4.6, 11.4, 7.3), (1, 9, 1), "ex_steel", inflate=0.1, tags={"base": 3.8})
    # 切れ目（黒い溝と、奥の白い光）
    w.centered("root", "cut", (8, 20.8, 8), (8, 1, 1), "ex_black", inflate=-0.25, rot_deg=-18, axis="z", tags={"base": 1.6})
    w.centered("root", "cut_glow", (8, 20.8, 8), (8, 1, 1), "ex_cut", inflate=-0.38, rot_deg=-18, axis="z", glow=True, tags={"base": 4.0})
    # 刃（上）：切れ目から切っ先まで（少し浮く）
    w.box("upper", "blade_up", (5.2, 21.4, 7.5), (6, 8, 1), "ex_steel", inflate=-0.05, tags={"base": 4.7, "edge": "right"})
    w.box("upper", "spine_up", (4.8, 21.4, 7.3), (1, 8, 1), "ex_steel", inflate=0.08, tags={"base": 3.9})
    w.box("upper", "tip_0", (5.6, 29.4, 7.5), (5, 1, 1), "ex_steel", inflate=-0.1, tags={"base": 4.9, "edge": "right"})
    w.box("upper", "tip_1", (6.4, 30.4, 7.5), (4, 1, 1), "ex_steel", inflate=-0.14, tags={"base": 5.1, "edge": "right"})
    w.box("upper", "tip_2", (7.4, 31.4, 7.5), (3, 1, 1), "ex_steel", inflate=-0.18, tags={"base": 5.3})
    w.box("upper", "tip_3", (8.6, 32.4, 7.5), (2, 1, 1), "ex_steel", inflate=-0.22, tags={"base": 5.5})
    # 刃のまわりをめぐる、切れた糸の輪（ところどころ切れていて、青緑の結び目で結び直されている）
    for k in range(10):
        if k in (3, 7):
            continue
        a = math.radians(36 * k)
        w.centered("threads", f"thread_{k}", (8 + math.sin(a) * 4.6, 16 + (0.6 if k % 2 else -0.6), 8 + math.cos(a) * 4.6), (2, 1, 1),
                   "ex_thread", inflate=-0.32, rot_deg=36 * k, axis="y", tags={"base": 4.6})
    for k in (2, 8):
        a = math.radians(36 * k + 18)
        w.centered("threads", f"tknot_{k}", (8 + math.sin(a) * 4.6, 16, 8 + math.cos(a) * 4.6), (1, 1, 1), "ex_knot", inflate=-0.2,
                   glow=True, tags={"base": 3.2})
    idle = {"upper": {"position": {"0.0": [0, 0, 0], "1.0": [0, 0.5, 0], "2.0": [0, 0, 0], "3.0": [0, 0.5, 0], "4.0": [0, 0, 0]}},
            "threads": spin("y", 4.0),
            "rivet": {"scale": {"0.0": [1, 1, 1], "1.0": [1.25, 1.25, 1.25], "2.0": [1, 1, 1], "3.0": [1.25, 1.25, 1.25],
                                "4.0": [1, 1, 1]}}}
    use = {"upper": {"position": {"0.0": [0, 0, 0], "0.12": [0, 1.6, 0], "0.3": [0, 0, 0], "0.6": [0, 0, 0]}},
           "threads": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 720, 0]},
                       "scale": {"0.0": [1, 1, 1], "0.15": [1.4, 1.2, 1.4], "0.6": [1, 1, 1]}},
           "rivet": {"scale": {"0.0": [1, 1, 1], "0.25": [1.9, 1.9, 1.9], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


def build_grimoire():
    """断章書（杖から魔導書）：白い表紙を、黒い切れ目が斜めに横切る書（切れ目の奥が白く光る）。灰色の背と白い鋼の角。白い頁に
    灰色の行。上に、切り離された四枚の頁が輪になって浮かんで回り、青緑の糸で書とつながる。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    w.bone("orbit", (cx, cy + 8.5, cz))
    w.bone("tether", (cx, cy + 4.5, cz))
    # 表紙（裏が +z）と背・角・裏の切れ目
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "ex_mask", tags={"base": 5.0})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "ex_mask", tags={"base": 4.8})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "ex_garb", inflate=0.05, tags={"base": 3.2})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "ex_steel", inflate=0.06, tags={"base": 4.6})
    w.centered("book", "back_cut", (8, 8.5, 9.15), (12, 1, 1), "ex_black", inflate=-0.25, rot_deg=30, axis="z", tags={"base": 1.6})
    w.centered("book", "back_cut_glow", (8, 8.5, 9.35), (12, 1, 1), "ex_cut", inflate=-0.38, rot_deg=30, axis="z", glow=True,
               tags={"base": 4.0})
    # 頁と、頁の切れ目
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "ex_page", tags={"stack": True, "text": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "ex_page", tags={"stack": True, "text": True})
    w.centered("book", "page_cut", (8, 8.5, 6.85), (10, 1, 0), "ex_cut", rot_deg=30, axis="z", glow=True, tags={"base": 3.6})
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "ex_page", tags={"base": 4.9, "text": True})
    # 上で輪になって回る、切り離された四枚の頁（白い紙と、青緑の結び目）
    for k in range(4):
        a = math.radians(90 * k)
        px, pz = cx + math.sin(a) * 3.6, cz + math.cos(a) * 3.6
        w.centered("orbit", f"leaf_{k}", (px, cy + 8.5, pz), (2, 3, 0), "ex_page", rot_deg=90 * k, axis="y", tags={"base": 4.9})
        w.centered("orbit", f"leaf_knot_{k}", (px, cy + 7.0, pz), (1, 1, 1), "ex_knot", inflate=-0.25, glow=True, tags={"base": 3.0})
    # 書と頁の輪をつなぐ、青緑の糸（4本）
    for k in range(4):
        a = math.radians(90 * k)
        px, pz = cx + math.sin(a) * 1.8, cz + math.cos(a) * 1.8
        w.centered("tether", f"tether_{k}", (px, cy + 4.6, pz), (1, 3, 1), "ex_knot", inflate=-0.42, glow=True, tags={"base": 2.4})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    idle = {"book": bob, "page": turn,
            "orbit": {"rotation": spin("y", 6.0)["rotation"],
                      "position": {"0.0": [0, 0, 0], "1.5": [0, 0.8, 0], "3.0": [0, 0, 0], "4.5": [0, 0.8, 0], "6.0": [0, 0, 0]}},
            "tether": {"scale": {"0.0": [1, 1, 1], "1.5": [1, 1.3, 1], "3.0": [1, 1, 1], "4.5": [1, 1.3, 1], "6.0": [1, 1, 1]}}}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "orbit": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                  "scale": {"0.0": [1, 1, 1], "0.15": [1.6, 1.2, 1.6], "0.7": [1, 1, 1]}},
        "tether": {"scale": {"0.0": [1, 1, 1], "0.15": [1.8, 1.5, 1.8], "0.7": [1, 1, 1]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """籠鈴杖：灰色の鋼の柄（白い鋼の輪・糸を巻いた握り）の先に、白い糸を編んだ小さな鳥かご（縦の格子と丸い屋根・底の輪）。前の
    扉はひらいている。中で白い鈴がゆれ、舌は青緑に光る。屋根の上に青緑の結び目。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("cage", (8, 21, 8), parent="root")
    w.bone("bell", (8, 23.5, 8), parent="cage")
    w.bone("door", (6.0, 21, 5.9), parent="cage")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "ex_steel", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 23, 1), "ex_garb", inflate=-0.05, tags={"base": 3.4})
    for k, y in enumerate((-4, 7, 14)):
        w.box("root", f"ring_{k}", (7, y, 7), (2, 1, 2), "ex_steel", inflate=-0.15, tags={"base": 4.8})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "ex_thread", inflate=-0.3, tags={"wrap": True, "base": 4.2})
    # 鳥かご：底の輪・縦の格子（前の扉のところはあく）・丸い屋根・屋根の上の輪と結び目
    seg_ring(w, "cage", "base_ring", (8, 17.6, 8), 2.6, 12, plane="xz", mat="ex_steel", glow=False, thick=0.6, base=4.6)
    seg_ring(w, "cage", "mid_ring", (8, 21.6, 8), 2.6, 12, plane="xz", mat="ex_thread", glow=False, thick=0.4, base=4.8)
    for k in range(8):
        if k == 4:
            continue  # 前（−z）の扉のところ
        a = math.radians(45 * k)
        w.centered("cage", f"bar_{k}", (8 + math.sin(a) * 2.6, 21.0, 8 + math.cos(a) * 2.6), (1, 7, 1), "ex_thread", inflate=-0.3,
                   tags={"base": 4.8})
    for k in range(4):
        a = math.radians(90 * k + 45)
        w.centered("cage", f"dome_{k}", (8 + math.sin(a) * 1.3, 25.2, 8 + math.cos(a) * 1.3), (1, 3, 1), "ex_thread", inflate=-0.3,
                   rot_deg=35 if k < 2 else -35, axis="x" if k % 2 else "z", tags={"base": 4.6})
    w.box("cage", "top", (7.5, 26.2, 7.5), (1, 1, 1), "ex_steel", inflate=-0.05, tags={"base": 4.8})
    w.centered("cage", "top_knot", (8, 27.4, 8), (1, 1, 1), "ex_knot", inflate=0.05, glow=True, tags={"base": 3.2})
    w.box("root", "neck", (7.5, 16.6, 7.5), (1, 1, 1), "ex_steel", inflate=-0.05, tags={"base": 4.6})
    # ひらいた扉（前の左に、外へひらく）
    w.box("door", "door", (6.0, 18.4, 5.4), (2, 5, 0), "ex_thread", tags={"base": 4.4})
    w.box("door", "door_bar", (6.9, 18.4, 5.4), (1, 5, 0), "ex_steel", tags={"base": 4.8})
    # 白い鈴（上が細く、下のふちが広い）と、青緑の舌
    w.centered("bell", "bell_top", (8, 23.6, 8), (1, 1, 1), "ex_mask", inflate=0.05, tags={"base": 5.2})
    w.centered("bell", "bell_body", (8, 22.4, 8), (2, 2, 2), "ex_mask", inflate=0.0, tags={"base": 5.0})
    w.centered("bell", "bell_lip", (8, 21.3, 8), (3, 1, 3), "ex_mask", inflate=-0.15, tags={"base": 4.6})
    w.centered("bell", "clapper", (8, 20.4, 8), (1, 1, 1), "ex_knot", inflate=-0.1, glow=True, tags={"base": 3.4})
    idle = {"cage": {"rotation": {"0.0": [0, 0, 0], "6.0": [0, 360, 0]}},
            "bell": repeat({"bell": {"rotation": {"0.0": [0, 0, 0], "0.75": [0, 0, 9], "1.5": [0, 0, 0], "2.25": [0, 0, -9],
                                                  "3.0": [0, 0, 0]}}}, 3.0, 2)["bell"],
            "door": {"rotation": {"0.0": [0, -70, 0], "3.0": [0, -62, 0], "6.0": [0, -70, 0]}}}
    use = {"bell": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 26], "0.3": [0, 0, -20], "0.5": [0, 0, 9], "0.8": [0, 0, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.15": [1.3, 1.3, 1.3], "0.8": [1, 1, 1]}},
           "door": {"rotation": {"0.0": [0, -70, 0], "0.2": [0, -100, 0], "0.8": [0, -70, 0]}}}
    return w, anim(w.name, 6.0, idle, 0.8, use)


BOW_SEGS = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))


def build_bow():
    """双鋏弓：二枚の白い鋏の刃を腕にした弓（腕の外側が明るい刃先）。握りのまん中に大きな鋲（青緑の結び目）。弦は白く光る糸。
    腕の先に、切れた糸の房（青緑の結び目）。弦の位置と持ち方は、ほかの弓と同じ。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("tassel_u", (10.4, 20.6, 8), parent="upper")
    w.bone("tassel_l", (10.4, -15.6, 8), parent="lower")
    w.bone("rivet", (6.6, 2.5, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "ex_thread", inflate=-0.1, tags={"wrap": True, "base": 4.0})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "ex_steel", inflate=-0.05, tags={"base": 4.8})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "ex_steel", inflate=-0.05, tags={"base": 4.8})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "ex_knot", inflate=-0.1, glow=True, tags={"base": 3.0})
    # 握りのまん中の大きな鋲（大鋏の要）
    w.centered("rivet", "rivet", (6.6, 2.5, 8), (1, 3, 3), "ex_steel", inflate=0.0, tags={"base": 4.6})
    w.centered("rivet", "rivet_knot", (6.1, 2.5, 8), (1, 1, 1), "ex_knot", inflate=0.05, glow=True, tags={"base": 3.4})
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "ex_steel", inflate=0.2, tags={"base": 4.4})
            w.box(bone, f"edge_{k}", (x - 1.1, yy + 0.3, 7.5), (1, h, 1), "ex_steel", inflate=-0.25, tags={"base": 5.4})
        w.box("upper", f"joint_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "ex_black", inflate=0.0, tags={"base": 2.2})
        w.box("lower", f"joint_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "ex_black", inflate=0.0, tags={"base": 2.2})
    # 腕の先：切れた糸の房と結び目
    for bone, tassel, y in (("upper", "tassel_u", 20.6), ("lower", "tassel_l", -15.6)):
        w.centered(bone, "tip_cap", (10.4, y, 8.0), (1, 1, 1), "ex_steel", inflate=0.1, tags={"base": 5.0})
        sign = 1 if y > 0 else -1
        w.centered(tassel, "tassel_knot", (10.4, y + sign * 0.9, 8.0), (1, 1, 1), "ex_knot", inflate=-0.05, glow=True, tags={"base": 3.0})
        for k, dz in enumerate((-0.5, 0.0, 0.5)):
            w.centered(tassel, f"tassel_{k}", (10.9, y + sign * 0.9 - 1.6, 8.0 + dz), (1, 3, 1), "ex_thread", inflate=-0.38,
                       tags={"base": 4.6})
    # 白く光る糸の弦（x 10.75〜11.0。ほかの弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "ex_cut", inflate=-0.38, glow=True, tags={"base": 3.6})
    sway = {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 10], "1.5": [0, 0, -10], "2.0": [0, 0, 0]}}
    idle = {"tassel_u": sway, "tassel_l": sway,
            "rivet": {"scale": {"0.0": [1, 1, 1], "1.0": [1.25, 1.25, 1.25], "2.0": [1, 1, 1]}},
            "upper": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0.8], "2.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, -0.8], "2.0": [0, 0, 0]}}}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "rivet": {"scale": {"0.0": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}},
           "tassel_u": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 28], "0.3": [0, 0, -14], "0.5": [0, 0, 0]}},
           "tassel_l": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -28], "0.3": [0, 0, 14], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 2.0, idle, 0.5, use)


def build_daggers():
    """仮面刃：白い仮面のかけらを研いだ、少し反った刃（つるりとした白。刃先が明るい）。刃のつけ根に、目の切れ目が一つ残る（奥が白く
    光る）。黒い握りに糸を巻き、柄頭から糸の房。手のまわりを、三つの仮面のかけらがめぐる。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("shards", (8, 4.0, 8), parent="root")
    w.bone("tassel", (8, -2.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "ex_steel", inflate=-0.15, tags={"base": 4.4})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "ex_black", inflate=0.15, tags={"wrap": True, "base": 2.6})
    w.box("root", "grip_wrap", (7.5, 0.4, 7.5), (1, 2, 1), "ex_thread", inflate=0.22, tags={"base": 4.2})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "ex_mask", inflate=-0.15, tags={"base": 4.8})
    # 反った刃（段ごとに少し右へ。すき間なく重ねる）
    segs = ((4.8, 3, 0.0), (7.2, 3, 0.2), (9.6, 3, 0.5), (12.0, 3, 0.9))
    for k, (y0, h, dx) in enumerate(segs):
        w.box("root", f"blade_{k}", (6.9 + dx, y0, 7.5), (2, h, 1), "ex_mask", inflate=-0.22 - 0.02 * k, tags={"base": 5.0})
        w.box("root", f"edge_{k}", (8.4 + dx, y0 + 0.2, 7.5), (1, h, 1), "ex_steel", inflate=-0.36, tags={"base": 5.6})
    w.box("root", "tip", (8.2, 14.8, 7.5), (1, 1, 1), "ex_mask", inflate=-0.26, tags={"base": 5.4})
    # 目の切れ目（黒い溝と、奥の白い光）
    w.box("root", "eye", (7.0, 6.2, 7.2), (2, 1, 1), "ex_black", inflate=-0.28, tags={"base": 1.6})
    w.box("root", "eye_glow", (7.0, 6.2, 6.98), (2, 1, 1), "ex_cut", inflate=-0.38, glow=True, tags={"base": 4.2})
    w.box("root", "eye_glow_b", (7.0, 6.2, 7.42), (2, 1, 1), "ex_cut", inflate=-0.38, glow=True, tags={"base": 4.2})
    # 柄頭の糸の房と結び目
    w.centered("tassel", "tassel_knot", (8, -2.6, 8), (1, 1, 1), "ex_knot", inflate=-0.1, glow=True, tags={"base": 3.0})
    for k, dx in enumerate((-0.4, 0.0, 0.4)):
        w.centered("tassel", f"tassel_{k}", (8 + dx, -4.4, 8), (1, 3, 1), "ex_thread", inflate=-0.38, tags={"base": 4.6})
    # めぐる三つの仮面のかけら（小さな白い板。ひとつに目の切れ目）
    for k in range(3):
        a = math.radians(120 * k)
        sx, sz = 8 + math.sin(a) * 4.0, 8 + math.cos(a) * 4.0
        w.centered("shards", f"shard_{k}", (sx, 4.0 + (k - 1) * 1.0, sz), (2, 2, 0), "ex_mask", rot_deg=120 * k + 90, axis="y",
                   tags={"base": 5.0})
        w.centered("shards", f"shard_eye_{k}", (sx, 4.2 + (k - 1) * 1.0, sz), (1, 1, 1), "ex_cut", inflate=-0.38, glow=True,
                   tags={"base": 4.0})
    idle = {"shards": spin("y", 4.0),
            "tassel": repeat({"tassel": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 8], "1.5": [0, 0, -8], "2.0": [0, 0, 0]}}},
                             2.0, 2)["tassel"]}
    use = {"shards": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.2, 1.5], "0.5": [1, 1, 1]}},
           "tassel": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 26], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


def build_gauntlets():
    """束糸拳（腕の座標。Java 版の籠手と同じ。両手にはめる）：切れた糸の束を幾重にも巻いた籠手（横の糸の帯）。白い板の拳と、
    拳を横切る黒い切れ目（奥が白く光る）。手の甲に三つの青緑の結び目。手首から、ほどけた糸の端が垂れる。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("knots", (8, 7.8, 4.4), parent="root")
    w.bone("ends", (8, 4.0, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "ex_thread", inflate=0.25, tags={"base": 4.0})
    for k, y in enumerate((6.0, 7.0, 8.0)):
        w.box("root", f"wrap_{k}", (5.5, y, 5.5), (5, 1, 5), "ex_thread", inflate=0.12 + 0.08 * (k % 2), tags={"base": 4.9 - 1.1 * (k % 2)})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "ex_thread", inflate=-0.05, tags={"base": 4.2})
    w.box("root", "knuckle_joint", (5.5, 9.0, 5.5), (5, 1, 5), "ex_black", inflate=0.12, tags={"base": 2.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "ex_plate", inflate=0.2, tags={"base": 4.6})
    # 拳を一周する切れ目（黒い帯）と、前とうしろの奥の白い光
    w.box("root", "cut", (5.5, 10.0, 5.5), (5, 1, 5), "ex_black", inflate=0.24, tags={"base": 1.6})
    w.box("root", "cut_glow_f", (6.5, 10.0, 4.6), (3, 1, 1), "ex_cut", inflate=-0.28, glow=True, tags={"base": 4.2})
    w.box("root", "cut_glow_b", (6.5, 10.0, 10.4), (3, 1, 1), "ex_cut", inflate=-0.28, glow=True, tags={"base": 4.2})
    # 手の甲の三つの結び目
    for k, x in enumerate((6.6, 8.0, 9.4)):
        w.centered("knots", f"knot_{k}", (x, 7.6 + (0.4 if k == 1 else 0.0), 4.6), (1, 1, 1), "ex_knot", inflate=0.02, glow=True,
                   tags={"base": 3.0})
    # 手首から垂れる、ほどけた糸の端
    for k, (x, z) in enumerate(((6.0, 8.5), (8.5, 5.2), (10.2, 8.0))):
        w.centered("ends", f"end_{k}", (x, 2.6, z), (1, 3, 1), "ex_thread", inflate=-0.36, tags={"base": 4.6})
    idle = repeat({"knots": {"scale": {"0.0": [1, 1, 1], "0.3": [1.4, 1.4, 1.4], "1.0": [1, 1, 1]}}}, 1.0, 4)
    idle["ends"] = {"rotation": {"0.0": [0, 0, 0], "1.0": [6, 0, 4], "2.0": [0, 0, 0], "3.0": [-6, 0, -4], "4.0": [0, 0, 0]}}
    use = {"knots": {"scale": {"0.0": [1, 1, 1], "0.08": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}},
           "root": {"scale": {"0.0": [1, 1, 1], "0.08": [1.04, 0.96, 1.04], "0.25": [1, 1, 1], "0.5": [1, 1, 1]}},
           "ends": {"rotation": {"0.0": [0, 0, 0], "0.12": [18, 0, 10], "0.3": [-10, 0, -6], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


WEAPONS = (
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "執行者の断ち大剣（ナイト）",
     "白い大鋏のもう片方の刃。斜めの光る切れ目で上の刃が浮き、\nまた合わさる・大鋏の指輪の鍔と青緑の鋲・めぐる糸の輪"),
    (build_grimoire, "staff", grimoire_display, "執行者の断章書（ウィザード）",
     "白い表紙を横切る光る切れ目の書と、上で輪になって\n回る四枚の頁・頁と書をつなぐ青緑の糸"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "執行者の籠鈴杖（ヒーラー）",
     "杖の先の、白い糸を編んだ扉のひらいた鳥かご\n中でゆれる白い鈴と青緑の舌・屋根の結び目"),
    (build_bow, "bow", lambda: java_display("bow"), "執行者の双鋏弓（アーチャー）",
     "二枚の白い鋏の刃の腕と、握りの大きな鋲の結び目\n白く光る糸の弦・腕の先の糸の房"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "執行者の仮面刃（ローグ）",
     "白い仮面のかけらを研いだ反りのある刃と、光る目の切れ目\n柄頭の糸の房・めぐる三つの仮面のかけら"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "執行者の束糸拳（モンク）",
     "糸の束を幾重にも巻いた籠手と、白い板の拳の光る切れ目\n手の甲の三つの青緑の結び目・垂れる糸の端（両手にはめる）"),
)


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), ExecutorWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "エピック（15階のボスのレア・4%%）・Lv%d" % LEVEL, "note": note, "model": w.g,
                     "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


def palette():
    return [
        ("白い仮面・白い板・白い鋼", [RAMPS["ex_mask"][i] for i in (3, 5)] + [RAMPS["ex_plate"][i] for i in (2, 4)]
         + [RAMPS["ex_steel"][4], RAMPS["ex_page"][4]]),
        ("灰色の布と革・切れた糸・切れ目の黒", [RAMPS["ex_garb"][3], RAMPS["ex_garb"][5], RAMPS["ex_leather"][4],
                                   RAMPS["ex_thread"][3], RAMPS["ex_thread"][5], RAMPS["ex_black"][3]]),
        ("光る切れ目の白・結び目の青緑", [CUT_GLOW[1], CUT_GLOW[3], CUT_GLOW[5], KNOT_GLOW[1], KNOT_GLOW[2], KNOT_GLOW[3]]),
    ]


def main():
    import executor_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_executor"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "執行者シリーズ（15階のボスのレア）／ 12月1日【補完】／ エピック・切れ目の白と結び目の青緑が光る ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, ExecutorArmorPainter, PREFIX, title, "エピック（15階のボスのレア・各3%）", LEVEL, icons.icon,
                      palette=palette(), preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS),
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "執行者シリーズの武器（15階のボスのレア）",
                   "エピック・Lv%d｜12月1日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）・"
                   "結び手の刃（結び直してから10秒、与えるダメージ +15%%）" % LEVEL,
                   rows, palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
