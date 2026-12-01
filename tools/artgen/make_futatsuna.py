"""結び打ちの剣「ふたつ名」（6つの形）・贈る前の剣・鍛冶の金槌「エミルの一打」の見た目（12月1日【補完】。Phase 0-A 23章のユニーク）。

  python3 tools/artgen/make_futatsuna.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

23章の見た目（確定）：**黒鉄と銀の二色の鋼を編んだ刃**。**二つの名前（ドランとエミル）が刻まれ**、共鳴Ⅲで三つ目の名前（打った職人）
が浮かぶ（共鳴はユニーク装備の仕上げの組で足す）。金槌は**二つの名前が刻まれた小ぶりの金槌。打つたびに青い火花**。

形は受け取る人の職業に合わせて6つ【補完】（11月30日のご指示「11層からは…役職の武器をもっと豪華なものにして」の GeckoLib の形）：
  ナイト    ＝剣：黒鉄と銀を斜めに編んだ刃。根もとに二つの名前（光る刻み）。鍔のまわりを、黒と銀の二本の糸の輪が逆向きにめぐる
  ウィザード＝魔導書：黒鉄の表紙に銀の糸の編み目。表紙のまん中に二つの名前。頁から黒と銀の二本の糸が立ちのぼり、結び目をつくる
  ヒーラー  ＝鈴杖：編んだ柄の先の横木に、黒い鈴と銀の鈴（青い舌）。まわりを二本の糸の輪
  アーチャー＝弓：黒鉄の上腕と銀の下腕。握りの上下に名前。弦は黒と銀をより合わせた青い光
  ローグ    ＝双刃：黒と銀を縦に分けた細い刃。根もとに名前。柄頭から黒と銀の糸
  モンク    ＝籠手：黒鉄の板と銀の板を編むように重ねた拳。手の甲に二つの名前。まわりを黒と銀の玉がめぐる
贈る前の剣と金槌は、持ち物の絵（手に持つと平らな絵）。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向き。仕様書：docs/phase8_sword.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick  # noqa: E402

CREDIT = "AMEMARU: 結び打ちの剣「ふたつ名」（12月1日。tools/artgen/make_futatsuna.py で生成）"
PREFIX = "futatsuna"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "ft_black": ramp("#07080B", "#0E1015", "#16191F", "#1F232B", "#2A2F39", "#363C48", "#454C5A"),
    "ft_silver": ramp("#5C6470", "#7A838F", "#98A1AC", "#B4BCC6", "#CDD4DC", "#E3E8EE", "#F6F8FB"),
    "ft_grip": ramp("#140D0A", "#20150F", "#2D1D15", "#3B271C", "#4A3223", "#5B3E2C", "#6E4C37"),
    "ft_paper": ramp("#6E6658", "#89806F", "#A39A87", "#BCB39F", "#D2CAB6", "#E4DECD", "#F4F0E4"),
})
#: 光る青（糸の光・弦・鈴の舌・刻まれた名前のふち）
BLUE_GLOW = ramp("#1A4C8C", "#2A6AB4", "#4290DA", "#6EB2F0", "#A6D4FA", "#DCEFFF")
#: 刻まれた名前の光（銀に青）
NAME_GLOW = ramp("#5A6E8C", "#7890B0", "#98B0CE", "#B8CCE4", "#D6E4F4", "#F2F8FF")


class FutatsunaPainter(RyumonPaint, Painter):
    """黒鉄と銀の二色の鋼を編んだ塗り方。"""

    def weave_at(self, c):
        """編み目（tags の weave）：縦の面に、斜めの帯が交互に黒鉄と銀になる。True なら銀。"""
        if c.face.d in ("up", "down"):
            return (c.i + self.eid(c)) % 2 == 0
        return ((c.i + c.j + self.eid(c)) // 2) % 2 == 0

    def paint_ft_black(self, c):
        """黒鉄：深い黒に、青みのふち。weave で銀と斜めに編む。lines で細い横の筋。"""
        tags = c.el.tags
        if tags.get("weave") and self.weave_at(c):
            return self.paint_ft_silver(c)
        tone = tags.get("base", 3.2) + self.bevel(c, up=1.3, down=0.9) + (self.tex(c, 1301) - 0.5) * 0.3
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.6
        return pick(RAMPS["ft_black"], tone)

    def paint_ft_silver(self, c):
        """銀：明るい灰に、左上の光の筋。"""
        tags = c.el.tags
        tone = tags.get("silver", 4.4) + self.bevel(c, up=1.2, down=1.1) + (self.tex(c, 1311) - 0.5) * 0.22 \
            + (0.6 if c.W >= 3 and c.face.d not in ("up", "down") and c.i + c.j == 1 else 0.0)
        return pick(RAMPS["ft_silver"], tone)

    def paint_ft_grip(self, c):
        return self.cloth(c, "ft_grip", c.el.tags.get("base", 3.0))

    def paint_ft_paper(self, c):
        tags = c.el.tags
        tone = tags.get("base", 4.4) + (self.tex(c, 1321) - 0.5) * 0.4
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.6 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["ft_paper"], tone)

    def paint_ft_glow(self, c):
        """光る青（糸の光・弦・鈴の舌・結び目）。"""
        tone = c.el.tags.get("base", 2.8) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1331) - 0.5) * 0.5
        return glow_pick(BLUE_GLOW, tone)

    def paint_ft_name(self, c):
        """刻まれた二つの名前（光る刻み。文字のない所は透明）：表と裏の面に、2つの縦の文字の列。"""
        if c.face.d not in ("front", "back"):
            return None
        i, j, W = c.i, c.j, c.W
        col_a, col_b = W // 4, W - 1 - W // 4
        if i not in (col_a, col_b) or j == 0 or j == c.H - 1:
            return None
        seed = (j * 7 + (3 if i == col_b else 0) + self.eid(c)) % 5
        if seed == 0:
            return None
        return NAME_GLOW[2 + (j % 3)]


# ================================================================ 部品

def threads(w, bone_a, bone_b, center, radius, count=8, tilt_y=0.0):
    """黒と銀の二本の糸の輪（玉を並べる。それぞれの輪のひとつは光る結び目）。"""
    cx, cy, cz = center
    for bone, mat, phase, dy in ((bone_a, "ft_black", 0.0, tilt_y), (bone_b, "ft_silver", 180.0 / count, -tilt_y)):
        for k in range(count):
            a = math.radians(360.0 / count * k + phase)
            pos = (cx + math.sin(a) * radius, cy + math.sin(a) * dy, cz + math.cos(a) * radius)
            lit = k == 0
            w.centered(bone, f"{bone}_{k}", pos, (1, 1, 1), "ft_glow" if lit else mat, inflate=0.0 if lit else -0.15,
                       glow=lit, tags={"base": 3.6 if lit else 4.0})


def twin_spin(period):
    return spin("y", period), spin("y", period, sign=-1)


# ================================================================ 6つの形

def build_sword():
    """剣：黒鉄と銀を斜めに編んだ刃・銀のふち・根もとの二つの名前・黒鉄の鍔の両はしに銀の玉。
    鍔のまわりを、黒と銀の二本の糸の輪が逆向きにめぐる。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("thread_a", (8, 9, 8), parent="root")
    w.bone("thread_b", (8, 9, 8), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "ft_silver", inflate=-0.15, tags={"silver": 4.6})
    w.box("root", "pommel_knot", (7.5, -3.6, 7.5), (1, 1, 1), "ft_glow", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "ft_grip", inflate=0.12, tags={"wrap": True})
    w.box("root", "guard", (5, 4, 7), (6, 2, 2), "ft_black", inflate=-0.05, tags={"base": 3.4, "lines": True})
    w.box("root", "guard_end_l", (4, 4.3, 7.3), (1, 1, 1), "ft_silver", inflate=0.1, tags={"silver": 4.8})
    w.box("root", "guard_end_r", (11, 4.3, 7.3), (1, 1, 1), "ft_silver", inflate=0.1, tags={"silver": 4.8})
    w.box("root", "guard_knot", (7.5, 4.5, 6.6), (1, 1, 1), "ft_glow", inflate=-0.1, glow=True, tags={"base": 3.4})
    w.box("root", "blade", (6, 6, 7.5), (4, 15, 1), "ft_black", inflate=-0.2, tags={"base": 3.5, "weave": True})
    w.box("root", "edge_l", (6, 6, 7.5), (1, 15, 1), "ft_silver", inflate=-0.12, tags={"silver": 4.7})
    w.box("root", "edge_r", (9, 6, 7.5), (1, 15, 1), "ft_silver", inflate=-0.12, tags={"silver": 4.7})
    # 根もとの二つの名前（光る刻み。表と裏）
    w.box("root", "names", (6.5, 6.5, 7.35), (3, 5, 0), "ft_name", glow=True)
    w.box("root", "names_b", (6.5, 6.5, 8.65), (3, 5, 0), "ft_name", glow=True)
    w.box("root", "tip_0", (6.5, 21, 7.5), (3, 1, 1), "ft_silver", inflate=-0.2, tags={"silver": 4.8})
    w.box("root", "tip_1", (7, 22, 7.5), (2, 1, 1), "ft_silver", inflate=-0.22, tags={"silver": 5.0})
    w.box("root", "tip_2", (7.5, 23, 7.5), (1, 1, 1), "ft_silver", inflate=-0.26, tags={"silver": 5.2})
    threads(w, "thread_a", "thread_b", (8, 9, 8), 4.2, tilt_y=1.2)
    a, b = twin_spin(4.0)
    idle = {"thread_a": a, "thread_b": b}
    use = {"thread_a": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 720, 0]},
                        "scale": {"0.0": [1, 1, 1], "0.2": [1.35, 1.2, 1.35], "0.6": [1, 1, 1]}},
           "thread_b": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, -720, 0]},
                        "scale": {"0.0": [1, 1, 1], "0.2": [1.35, 1.2, 1.35], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


def build_tome():
    """魔導書：黒鉄の表紙に銀の糸の編み目・銀の背と角・表紙のまん中の二つの名前。頁から黒と銀の二本の糸が立ちのぼり、
    まわりを二本の糸の輪がめぐる。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_tome", 64, 64)
    w.bone("book", GRIMOIRE_C)
    w.bone("rise_a", (5.5, 12.5, 6.9), parent="book")
    w.bone("rise_b", (10.5, 12.5, 6.9), parent="book")
    w.bone("thread_a", GRIMOIRE_C, parent="book")
    w.bone("thread_b", GRIMOIRE_C, parent="book")
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "ft_black", tags={"base": 3.4, "weave": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "ft_black", tags={"base": 3.4, "weave": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "ft_silver", inflate=0.05, tags={"silver": 4.4})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "ft_silver", inflate=0.08, tags={"silver": 4.8})
    w.box("book", "names", (6, 6, 9.05), (4, 5, 0), "ft_name", glow=True)
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "ft_paper", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "ft_paper", tags={"stack": True})
    # 頁から立ちのぼる二本の糸（黒と銀の玉の列。先が光る結び目）
    for bone, x, mat in (("rise_a", 5.5, "ft_black"), ("rise_b", 10.5, "ft_silver")):
        for k in range(3):
            w.centered(bone, f"{bone}_{k}", (x, 12.0 + k * 1.2, 6.9), (1, 1, 1), mat, inflate=-0.2, tags={"base": 4.0})
        w.centered(bone, f"{bone}_knot", (x, 15.6, 6.9), (1, 1, 1), "ft_glow", inflate=-0.05, glow=True, tags={"base": 3.4})
    threads(w, "thread_a", "thread_b", GRIMOIRE_C, 9.0, count=10, tilt_y=0.8)
    a, b = twin_spin(6.0)
    rise = {"position": {"0.0": [0, 0, 0], "1.5": [0, 1.2, 0], "3.0": [0, 0, 0]}}
    rise_b = {"position": {"0.0": [0, 1.2, 0], "1.5": [0, 0, 0], "3.0": [0, 1.2, 0]}}
    idle = {"book": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}},
            "thread_a": a, "thread_b": b, "rise_a": rise, "rise_b": rise_b}
    use = {"thread_a": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                        "scale": {"0.0": [1, 1, 1], "0.2": [1.25, 1.25, 1.25], "0.7": [1, 1, 1]}},
           "thread_b": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, -720, 0]},
                        "scale": {"0.0": [1, 1, 1], "0.2": [1.25, 1.25, 1.25], "0.7": [1, 1, 1]}},
           "rise_a": {"position": {"0.0": [0, 0, 0], "0.3": [1.2, 3.0, 0], "0.7": [0, 0, 0]}},
           "rise_b": {"position": {"0.0": [0, 0, 0], "0.3": [-1.2, 3.0, 0], "0.7": [0, 0, 0]}}}
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """鈴杖：黒鉄と銀を編んだ柄・銀の節・てっぺんの横木から、黒い鈴と銀の鈴（青い舌）が下がる。鈴の上に二つの名前の札。
    まわりを黒と銀の二本の糸の輪がめぐる。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("bells", (8, 19.5, 8), parent="root")
    w.bone("thread_a", (8, 20, 8), parent="root")
    w.bone("thread_b", (8, 20, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "ft_silver", inflate=-0.3, tags={"silver": 4.6})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 25, 1), "ft_black", inflate=0.05, tags={"base": 3.4, "weave": True})
    for k, y in enumerate((-4, 8, 14)):
        w.box("root", f"node_{k}", (7, y, 7), (2, 1, 2), "ft_silver", inflate=-0.1, tags={"silver": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "ft_grip", inflate=-0.3, tags={"wrap": True})
    w.box("root", "crossbar", (3, 19, 7.5), (10, 1, 1), "ft_black", inflate=0.05, tags={"base": 3.6, "lines": True})
    w.box("root", "plate", (6.5, 20, 7.5), (3, 3, 1), "ft_silver", inflate=-0.05, tags={"silver": 4.2})
    w.box("root", "names", (6.5, 20, 7.35), (3, 3, 0), "ft_name", glow=True)
    w.box("root", "top_knot", (7.5, 23, 7.5), (1, 1, 1), "ft_glow", inflate=0.0, glow=True, tags={"base": 3.6})
    for side, x0, mat in (("l", 4.0, "ft_black"), ("r", 12.0, "ft_silver")):
        w.centered("bells", f"cord_{side}", (x0, 18.3, 8), (1, 1, 1), "ft_silver", inflate=-0.35)
        w.centered("bells", f"bell_{side}", (x0, 17.1, 8), (2, 2, 2), mat, inflate=-0.05, tags={"base": 3.6, "silver": 4.6})
        w.centered("bells", f"lip_{side}", (x0, 15.95, 8), (2, 1, 2), mat, inflate=0.12, tags={"base": 3.2, "silver": 4.0})
        w.centered("bells", f"clapper_{side}", (x0, 15.3, 8), (1, 1, 1), "ft_glow", inflate=-0.3, glow=True)
    threads(w, "thread_a", "thread_b", (8, 20, 8), 4.6, count=10, tilt_y=0.9)
    a, b = twin_spin(4.0)
    idle = {"thread_a": a, "thread_b": b,
            "bells": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 3], "2.0": [0, 0, 0], "3.0": [0, 0, -3], "4.0": [0, 0, 0]}}}
    use = {"thread_a": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 720, 0]},
                        "scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.1, 1.3], "0.8": [1, 1, 1]}},
           "thread_b": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, -720, 0]},
                        "scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.1, 1.3], "0.8": [1, 1, 1]}},
           "bells": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, 10], "0.35": [0, 0, -8], "0.55": [0, 0, 4], "0.8": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.8, use)


def build_bow():
    """弓：黒鉄の上腕と銀の下腕（継ぎ目は反対の色）・握りの上下の名前の札・黒と銀をより合わせた青く光る弦。
    握りの前を、黒と銀の二本の糸の小さな輪がめぐる。弦の位置と持ち方は灼鋼・鍛鉄の弓と同じ。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("thread_a", (5.0, 2.5, 8), parent="root")
    w.bone("thread_b", (5.0, 2.5, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "ft_grip", inflate=-0.1, tags={"wrap": True})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "ft_silver", inflate=-0.05, tags={"silver": 4.6})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "ft_black", inflate=-0.05, tags={"base": 3.6})
    w.box("root", "names", (6.85, 0.5, 7.5), (0, 4, 1), "ft_name", glow=True)
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "ft_glow", inflate=-0.1, glow=True)
    segs = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))
    for k, (y0, h, x) in enumerate(segs):
        w.box("upper", f"limb_{k}", (x - 0.5, y0, 7.5), (1, h, 1), "ft_black", inflate=0.15, tags={"base": 3.5})
        w.box("lower", f"limb_{k}", (x - 0.5, 5 - y0 - h, 7.5), (1, h, 1), "ft_silver", inflate=0.15, tags={"silver": 4.5})
        w.box("upper", f"joint_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "ft_silver", inflate=0.08, tags={"silver": 4.8})
        w.box("lower", f"joint_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "ft_black", inflate=0.08, tags={"base": 3.0})
    for bone, y, mat in (("upper", 20.6, "ft_black"), ("lower", -15.6, "ft_silver")):
        w.centered(bone, "tip_cap", (10.4, y, 8.0), (2, 2, 1), mat, inflate=-0.15, tags={"base": 3.6, "silver": 4.8})
        w.centered(bone, "tip_node", (10.4, y, 8.0), (1, 1, 1), "ft_glow", inflate=0.08, glow=True, tags={"base": 3.6})
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "ft_glow", inflate=-0.38, glow=True, tags={"base": 3.0})
    threads(w, "thread_a", "thread_b", (5.0, 2.5, 8), 2.2, count=6, tilt_y=0.6)
    a, b = twin_spin(3.0)
    sway = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, 1.5], "3.0": [0, 0, 0]}}
    sway_l = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, -1.5], "3.0": [0, 0, 0]}}
    idle = {"upper": sway, "lower": sway_l, "thread_a": a, "thread_b": b}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "thread_a": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]}},
           "thread_b": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, -720, 0]}}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


def build_daggers():
    """双刃：黒と銀を縦に分けた細い刃（まん中に青い線）・根もとの名前・黒鉄の鍔・柄頭から下がる黒と銀の二本の糸
    （先が光る結び目）。手のまわりを、黒と銀の玉が逆向きにめぐる。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("thread_a", (8, 3.0, 8), parent="root")
    w.bone("thread_b", (8, 3.0, 8), parent="root")
    w.bone("tassel", (8, -2.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "ft_silver", inflate=-0.15, tags={"silver": 4.6})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "ft_grip", inflate=0.15, tags={"wrap": True})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "ft_black", inflate=-0.15, tags={"base": 3.4})
    w.box("root", "guard_knot", (7.5, 3.8, 6.6), (1, 1, 1), "ft_glow", inflate=-0.12, glow=True)
    w.box("root", "blade_black", (7, 4.8, 7.5), (1, 10, 1), "ft_black", inflate=-0.25, tags={"base": 3.6})
    w.box("root", "blade_silver", (8, 4.8, 7.5), (1, 10, 1), "ft_silver", inflate=-0.25, tags={"silver": 4.8})
    w.box("root", "seam", (7.5, 5.2, 7.5), (1, 9, 1), "ft_glow", inflate=-0.42, glow=True, tags={"base": 3.2})
    w.box("root", "names", (7, 5.2, 7.2), (2, 4, 0), "ft_name", glow=True)
    w.box("root", "tip_0", (7, 14.8, 7.5), (2, 1, 1), "ft_silver", inflate=-0.27, tags={"silver": 5.0})
    w.box("root", "tip_1", (7.5, 15.6, 7.5), (1, 1, 1), "ft_silver", inflate=-0.3, tags={"silver": 5.2})
    for k, (x, mat) in enumerate(((7.4, "ft_black"), (8.6, "ft_silver"))):
        w.box("tassel", f"cord_{k}", (x - 0.5, -6, 8.2), (1, 4, 0), mat, tags={"base": 3.4, "silver": 4.4})
        w.box("tassel", f"knot_{k}", (x - 0.5, -7, 8.2), (1, 1, 0), "ft_glow", glow=True, tags={"base": 3.6})
    threads(w, "thread_a", "thread_b", (8, 3.0, 8), 4.3, count=6, tilt_y=1.0)
    a, b = twin_spin(1.6)
    idle = {"thread_a": a, "thread_b": b,
            "tassel": {"rotation": {"0.0": [0, 0, 0], "0.4": [0, 0, 8], "1.2": [0, 0, -8], "1.6": [0, 0, 0]}}}
    use = {"thread_a": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]}},
           "thread_b": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, -720, 0]}},
           "tassel": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 24], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 1.6, idle, 0.5, use)


def build_gauntlets():
    """籠手（腕の座標。Java 版の籠手と同じ。両手にはめる）：黒鉄の板と銀の板を編むように重ねた拳・銀の拳の甲・手の甲の二つの名前と
    光る結び目。まわりを、黒と銀の玉が逆向きにめぐる。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("knot", (8, 7.7, 4.6), parent="root")
    w.bone("thread_a", (8, 5, 8), parent="root")
    w.bone("thread_b", (8, 5, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "ft_black", inflate=0.2, tags={"base": 3.0, "lines": True})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "ft_silver", inflate=0.3, tags={"silver": 4.4})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "ft_black", inflate=0.05, tags={"base": 3.4, "weave": True})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "ft_silver", inflate=-0.05, tags={"silver": 4.3})
    w.box("root", "knuckle_joint", (5.5, 9.0, 5.5), (5, 1, 5), "ft_black", inflate=0.12, tags={"base": 2.8})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "ft_silver", inflate=0.2, tags={"silver": 4.8})
    w.box("root", "plate", (6.5, 6.2, 4.7), (3, 3, 1), "ft_silver", inflate=-0.05, tags={"silver": 4.0})
    w.box("root", "names", (6.5, 6.2, 4.55), (3, 3, 0), "ft_name", glow=True)
    w.centered("knot", "knot", (8, 9.6, 4.6), (1, 1, 1), "ft_glow", inflate=0.05, glow=True, tags={"base": 3.2})
    threads(w, "thread_a", "thread_b", (8, 5, 8), 4.6, count=8, tilt_y=0.5)
    pulse = {"scale": {"0.0": [1, 1, 1], "0.3": [1.4, 1.4, 1.4], "1.0": [1, 1, 1]}}
    a, b = twin_spin(4.0)
    idle = {"knot": pulse, "thread_a": a, "thread_b": b}
    use = {"thread_a": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 540, 0]}},
           "thread_b": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, -540, 0]}},
           "knot": {"scale": {"0.0": [1, 1, 1], "0.1": [1.9, 1.9, 1.9], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 1.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, lambda: java_display("sword"), "結び打ちの剣「ふたつ名」（ナイトの剣）",
     "黒鉄と銀を編んだ刃・根もとの二つの名前\n鍔のまわりを逆向きにめぐる、黒と銀の二本の糸の輪"),
    (build_tome, grimoire_display, "結び打ちの剣「ふたつ名」（ウィザードの魔導書）",
     "黒鉄の表紙の銀の編み目・まん中の二つの名前\n頁から立ちのぼる黒と銀の糸と、めぐる二本の糸の輪"),
    (build_bell_staff, lambda: java_display("bell_staff"), "結び打ちの剣「ふたつ名」（ヒーラーの鈴杖）",
     "編んだ柄の先の横木に、黒い鈴と銀の鈴（青い舌）\n名前の札と、めぐる二本の糸の輪"),
    (build_bow, lambda: java_display("bow"), "結び打ちの剣「ふたつ名」（アーチャーの弓）",
     "黒鉄の上腕と銀の下腕・握りの名前\n黒と銀をより合わせた青い弦と、握りの前の二本の糸の輪"),
    (build_daggers, lambda: java_display("daggers"), "結び打ちの剣「ふたつ名」（ローグの双刃）",
     "黒と銀を縦に分けた刃（まん中に青い線）・根もとの名前\n柄頭から下がる黒と銀の糸と、手のまわりの玉"),
    (build_gauntlets, lambda: java_display("gauntlets"), "結び打ちの剣「ふたつ名」（モンクの籠手）",
     "黒鉄の板と銀の板を編むように重ねた拳・手の甲の名前\n脈を打つ光る結び目と、めぐる黒と銀の玉（両手にはめる）"),
)

# ================================================================ 持ち物の絵（16×16）

PAL = {
    "K": "#2A2F39", "k": "#16191F", "x": "#07080B",          # 黒鉄
    "S": "#F6F8FB", "s": "#CDD4DC", "a": "#98A1AC",          # 銀
    "B": "#A6D4FA", "b": "#4290DA",                          # 光る青
    "N": "#D6E4F4",                                          # 刻まれた名前
    "G": "#5B3E2C", "g": "#2D1D15",                          # 握りの革
    "P": "#E4DECD", "p": "#A39A87",                          # 頁
    "W": "#8A6A4A", "w": "#5A4230",                          # 金槌の柄（木）
}
KIT = IconKit(PAL)
E = "................"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(name, "\n".join(rows))


add("futatsuna_sword", "..........B.....", ".........sSa....", "........sKSk....", ".......sKSKa....", "......sSKSk.....",
    ".....sKSKa......", "....sSNSk.......", "..b.aNSKa.......", ".kSkkNKa........", "..kSKKa.........", "..gk..k.........",
    ".gG.............", "gG..............", "Sg..............", E, E)
add("futatsuna_tome", E, E, ".b..........B...", "..b.kKkSKkKk.B..", "...kKSKkSKSKk...", "...KSKNNNNKSK...",
    "...kKSNKKNSKk...", "...KSKNNNNKSK...", "...kKSKkSKSKk...", "...KSKkSKkSKk...", "...SSSSSSSSSS...", "...PpPpPpPpPp...",
    E, E, E, E)
add("futatsuna_bell_staff", E, "......B.........", "...k.sNs.S......", "..kKk.s..sSs....", "..kxk.k..aSa....",
    "...b..s...b.....", "......k.........", "......s.........", "......k.........", "......G.........", "......g.........",
    "......G.........", "......k.........", "......s.........", "......a.........", E)
add("futatsuna_bow", E, ".........kK.....", "........kKkB....", ".......kKk.B....", "......kKk..B....", ".....sKk...B....",
    ".....SN....B....", "..b..gG....B....", ".bBb.gG....B....", "..b..gG....B....", ".....SN....B....", ".....aSs...B....",
    "......sSa..B....", ".......sSa.B....", "........sSaB....", ".........sS.....")
add("futatsuna_daggers", "..........kS....", "..........kS....", ".........kSB....", ".........kS.....", "........kNS.....",
    "........kS......", ".......kNS......", "......kKSk..b...", ".......g........", "...B...G....B...", ".......g........",
    "......sSs.......", ".....k...S......", "....b.....b.....", E, E)
add("futatsuna_gauntlets", E, E, "....aSSSSSSa....", "...sSSSSSSSSs...", "...kKSKSKSKSk...", "...KSKNNNSKSK...",
    "...kKSNBNSKSk...", "...KSKNNNSKSK...", "...kKSKSKSKSk...", ".b.kkkkkkkkkk.B.", "..sSaSSaSSaSs...", ".B.aSSaSSaSSa.b.",
    E, E, E, E)
add("futatsuna_blade", "..........S.....", ".........sSa....", "........sKSk....", ".......sKSKa....", "......sSKSk.....",
    ".....sKSKa......", "....sSNSk.......", "....aNSKa.......", ".kSkkNKa........", "..kSKKa.........", "..gk..k.........",
    ".gG.............", "gG..............", "Sg..............", E, E)
add("emil_strike_hammer", E, "...b.......B....", "....kKKKKKk.....", ".b.kKSNNSKKk.B..", "...kKKKKKKKk....", "....kkkwkkk.....",
    ".......W........", ".......w........", ".......W........", ".......w........", ".......W........", ".......w........",
    ".......W........", "......sws.......", E, E)

ICON_NAMES = [n for n in KIT.names()]


def write_flat(repo, name):
    """平らな絵だけの品（贈る前の剣・金槌）：手に持つと、剣と同じ持ち方の平らな絵。"""
    import json
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
    with open(os.path.join(base, "models/item", name + ".json"), "w", encoding="utf-8") as fp:
        json.dump({"credit": CREDIT, "parent": "minecraft:item/handheld", "textures": {"layer0": "amemaru:item/" + name}}, fp,
                  ensure_ascii=False, indent=2)
        fp.write("\n")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/futatsuna"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "futatsuna_icons.png"))
    rows = []
    hold = []
    for build, disp, label, note in WEAPONS:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, KIT.icon(w.name), disp(), FutatsunaPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "ユニーク（14日目の二人打ち）・Lv56", "note": note, "model": w.g, "tex": tex,
                     "icon": KIT.icon(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(os.path.join(out, "futatsuna_hold_sheet.png"), hold)
    for name in ("futatsuna_blade", "emil_strike_hammer"):
        write_flat(repo, name)
    from setsheet import make_set_sheet
    make_set_sheet(os.path.join(out, "futatsuna_sheet.png"), "結び打ちの剣「ふたつ名」（6つの形）",
                   "ユニーク・Lv56｜12月1日【補完】：黒鉄と銀の二色の鋼を編んだ刃・二つの名前・黒と銀の二本の糸の輪", rows)
    print("ok", len(rows))


if __name__ == "__main__":
    main()
