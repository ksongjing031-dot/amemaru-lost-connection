"""灼鋼シリーズ（11階「灼熱の坑道」の職業ごとの装備。コモン）と、11階のボスのレア「掘削の拳」の見た目（12月1日【補完】）。

  python3 tools/artgen/make_scorch_steel_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

Phase 0-A 20章（確定）：第3章の世代「灼熱の鍛造」（灼鋼・溶岩核・古代回路）。第3章の色は赤橙・真鍮・黒曜石・青い回路。
シリーズの印（11階の坑道から）：**灼鋼**（青みの黒い鋼に、赤橙の熱の筋）・**真鍮**の帯と鋲・**黒曜石**の板・**青い回路**の線・
溶岩の核（赤橙の宝玉）・煤の色と赤橙の布・溶岩トカゲの鱗・火喰いコウモリの翼膜・坑夫の灯。
防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・浮かぶ部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝真鍮の翼の鍔と溶岩の核の宝玉の剣／大剣（大剣は刃のわきに、青い回路の光の紋章が浮かんで回る）
  ウィザード＝杖から魔導書：手の前に開いて浮かぶ本（黒曜石の表紙・真鍮の角・溶岩の核）。ページを青い回路の文字が走り、
              まわりを光る文字の輪が回り、ページがひとりでにめくれる
  ヒーラー  ＝聖鈴の杖：柄の先の光の輪から下がる三つの真鍮の鈴が、輪にそって回る
  アーチャー＝翼の長弓：火の粉の翼膜の羽根の板・赤橙に光る弦
  ローグ    ＝三日月の双刃と、手のまわりを回る二つの飛び刃
  モンク    ＝黒曜石の拳の籠手と、手首のまわりをめぐる光の数珠
レアリティとの兼ね合い【補完】：コモンでも形は豪華にするが、光は控えめ（細い筋と小さな玉）で、粒（パーティクル）は出さない。
掘削の拳（エピック）は、拳の先の掘削の刃が回り、青い回路が光る。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組み、Bedrock の座標へ直して書き出す
（GeckoLib は (0.5, 0.51, 0.5) ずらして描くので、持ち方の値は Java 版の武器と同じものが使える）。籠手は Java 版と同じ腕の座標。
仕様書：docs/gear/scorch_steel.md
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402

CREDIT = "AMEMARU: 灼鋼シリーズ（12月1日。tools/artgen/make_scorch_steel_gear.py で生成）"
PREFIX = "scorch_steel"
REPO_ITEM = "src/main/resources/assets/amemaru/models/item"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "sc_steel": ramp("#17171D", "#212129", "#2D2D37", "#3B3B48", "#4D4D5C", "#636374", "#7E7E90"),
    "sc_heat": ramp("#5A1406", "#8A2408", "#B8400C", "#E06418", "#F68C2E", "#FFB458", "#FFE6B0"),
    "sc_brass": ramp("#4E3410", "#6E4E1C", "#906C2A", "#B48C3C", "#D2AC54", "#EAC874", "#FAE6A8"),
    "sc_obsidian": ramp("#0A0710", "#120D1C", "#1C1529", "#281F3A", "#35294C", "#45375F", "#5A4A78"),
    "sc_circuit": ramp("#0A2440", "#103A66", "#18548E", "#2272B6", "#3092D4", "#58B2EA", "#9AD8FA"),
    "sc_soot": ramp("#141210", "#1E1B18", "#2A2622", "#37322C", "#463F38", "#574E45", "#6C6156"),
    "sc_ember": ramp("#4A1608", "#68200A", "#8A2E0E", "#AA4014", "#C8541C", "#E06C2A", "#F48C44"),
    "sc_white": ramp("#A39C8E", "#BCB4A4", "#D2CAB9", "#E3DDCF", "#EEEADF", "#F7F4EC", "#FFFEF9"),
    "sc_parch": ramp("#7E6C4E", "#9C8862", "#B8A47C", "#CEBC94", "#E0D2AE", "#EEE4C8", "#FAF4E2"),
    "sc_wing": ramp("#34120A", "#4C1A0E", "#662414", "#82301A", "#9E3E22", "#BA502C", "#D4683A"),
    "sc_glass": ramp("#3A1A04", "#5C2C08", "#85440E", "#B06018", "#D48024", "#EEA23C", "#FFD27A"),
})
# 光る所の色（光の絵にそのまま写す）
HEAT_GLOW = ramp("#C2400E", "#E8601A", "#FF8A2C", "#FFB25A", "#FFD898", "#FFF2D8")
BLUE_GLOW = ramp("#1E6CC0", "#2E8EE4", "#4AB0F6", "#7ECFFF", "#B8E8FF", "#E8F8FF")


def mix(a, b, t):
    return tuple(int(round(a[k] * (1.0 - t) + b[k] * t)) for k in range(3))


def glow_pick(r, tone):
    return r[max(0, min(len(r) - 1, int(round(tone))))]


class ScorchPaint:
    """灼鋼シリーズの塗り方（防具と武器で共通）。"""

    def paint_sc_steel(self, c):
        """灼鋼：青みの黒い鋼。veins（タグ）で、赤橙の熱の筋（塗った色。光らない）。"""
        tags = c.el.tags
        tone = tags.get("base", 3.3) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 611) - 0.5) * 0.3 \
            + (self.blob(c, 2.0, 612 + self.eid(c)) - 0.5) * 0.3
        col = pick(RAMPS["sc_steel"], tone)
        if tags.get("veins") and c.face.d not in ("up", "down"):
            q = c.p
            # 割れ目のような細い筋：ななめにゆれる線を、ところどころ途切れさせる（コモンなので塗った色だけ）
            v = math.sin(q[1] * 0.55 + q[0] * 1.1 + q[2] * 0.9 + self.eid(c) * 1.3) + 0.6 * math.sin(q[1] * 0.23 - q[0] * 0.5 + q[2] * 0.7)
            broken = self.blob(c, 3.0, 613 + self.eid(c)) < 0.45
            if abs(v) < 0.12 and not broken:
                col = mix(col, RAMPS["sc_heat"][4], 0.8)
            elif abs(v) < 0.24 and not broken:
                col = mix(col, RAMPS["sc_heat"][1], 0.45)
        return col

    def paint_sc_brass(self, c):
        """真鍮：明るい面取り。rivets（タグ）で鋲、lines（タグ）で彫りの線。"""
        tags = c.el.tags
        tone = tags.get("base", 3.9) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 621) - 0.5) * 0.25
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.8
        if tags.get("studs") and c.face.d not in ("up", "down") and (c.i + 1) % 3 == 0 and c.j == c.H // 2:
            tone += 1.6
        return pick(RAMPS["sc_brass"], tone)

    def paint_sc_obsidian(self, c):
        """黒曜石：深い紫黒に、きらりとした割れ面。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.6, down=0.8) + (self.tex(c, 631) - 0.5) * 0.4
        r = self.tex(c, 632)
        if r > 0.93:
            tone += 1.6
        col = pick(RAMPS["sc_obsidian"], tone)
        if c.el.tags.get("frame") and c.face.d not in ("up", "down") and c.W >= 4 and c.H >= 4:
            d = c.edge_dist()
            if min(d["left"], d["right"], d["top"], d["bottom"]) == 0:
                col = pick(RAMPS["sc_brass"], 3.8 + self.bevel(c, up=1.0, down=0.8))
        if c.el.tags.get("circuit") and c.face.d not in ("up", "down"):
            col = self.circuit_on(c, col, glow=False)
        return col

    def circuit_on(self, c, col, glow):
        """青い回路の線（面の中に、直角に折れる線と点）。"""
        i, j = c.i, c.j
        W, H_ = c.W, c.H
        if W < 3 or H_ < 3:
            return col
        on = False
        if j == H_ // 2 and 1 <= i <= W - 2:
            on = True
        if i == 1 and 1 <= j <= H_ // 2:
            on = True
        if i == W - 2 and H_ // 2 <= j <= H_ - 2:
            on = True
        if (i, j) in ((1, 1), (W - 2, H_ - 2)):
            return (BLUE_GLOW[4] if glow else RAMPS["sc_circuit"][6])
        if on:
            return BLUE_GLOW[2] if glow else mix(col, RAMPS["sc_circuit"][4], 0.8)
        return col

    def paint_sc_circuit(self, c):
        """光る青い回路（武器の光る部品）。"""
        tone = 2.0 + self.bevel(c, up=1.2, down=0.6) + (self.tex(c, 641) - 0.5) * 0.6
        return glow_pick(BLUE_GLOW, tone)

    def paint_sc_glow(self, c):
        """光る赤橙（熱の筋・光の輪・光る弦・数珠）。"""
        tone = c.el.tags.get("base", 2.0) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 642) - 0.5) * 0.5
        return glow_pick(HEAT_GLOW, tone)

    def paint_sc_core(self, c):
        """溶岩の核の宝玉：まん中が明るい赤橙（光る）。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = 1.4 + inner * 1.4 + (self.tex(c, 643) - 0.5) * 0.4
        if c.i == 0 and c.j == 0 and c.W > 1:
            tone = 5.0
        return glow_pick(HEAT_GLOW, tone)

    def paint_sc_rune(self, c):
        """ページの上の青い回路の文字（光る。文字のない所は透明）。"""
        i, j = c.i, c.j
        if c.face.d not in ("front", "back"):
            return None
        # 行ごとに、ところどころ切れる短い線と、直角の曲がり
        row = j % 3
        if row == 1 and 0 < i < c.W - 1 and (i * 7 + j * 3 + self.eid(c)) % 5 != 0:
            return BLUE_GLOW[2 + (i + j) % 2]
        if row == 2 and i % 4 == 1:
            return BLUE_GLOW[1]
        return None

    def paint_sc_glyph(self, c):
        """光る文字の輪の文字（小さな板。外の点は透明）。"""
        if c.face.d not in ("front", "back"):
            return None
        k = self.eid(c)
        pat = ((1, 0, 1, 1), (0, 1, 1, 0), (1, 1, 0, 1), (1, 0, 0, 1))[k % 4]
        idx = (c.j % 2) * 2 + (c.i % 2)
        if pat[idx]:
            return BLUE_GLOW[3] if (k % 3) else HEAT_GLOW[3]
        return None

    def paint_sc_parch(self, c):
        """ページ：古い紙。ふちが少し焼けて暗い。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = 4.4 + (self.tex(c, 651) - 0.5) * 0.4 - (0.9 if edge == 0 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and c.el.tags.get("stack"):
            tone = 3.6 + (0.6 if c.j % 2 else -0.4)   # 紙の重なりの線
        return pick(RAMPS["sc_parch"], tone)

    def paint_sc_soot(self, c):
        return self.cloth(c, "sc_soot", c.el.tags.get("base", 3.0))

    def paint_sc_ember(self, c):
        return self.cloth(c, "sc_ember", c.el.tags.get("base", 3.4))

    def paint_sc_white(self, c):
        return self.cloth(c, "sc_white", c.el.tags.get("base", 4.6))

    def paint_sc_wing(self, c):
        """火喰いコウモリの翼膜：赤茶に、透ける火の粉の点。ribs で翼の骨の線。"""
        tone = c.el.tags.get("base", 3.3) + self.bevel(c, up=0.9, down=0.9) + (self.tex(c, 661) - 0.5) * 0.3
        col = pick(RAMPS["sc_wing"], tone)
        if self.tex(c, 662) > 0.9:
            col = mix(col, RAMPS["sc_heat"][5], 0.6)
        if c.el.tags.get("ribs") and c.face.d not in ("up", "down") and c.i % 3 == 0:
            col = pick(RAMPS["sc_wing"], tone - 1.2)
        return col

    def paint_sc_scale(self, c):
        """溶岩トカゲの鱗：黒曜石色の2×2の鱗を、段ごとに半分ずらして重ねる。鱗の下のふちは影で、まん中がほんのり赤い（光らない）。"""
        side = c.face.d not in ("up", "down")
        tone = 3.0 + self.bevel(c, up=1.0, down=0.8) + (self.tex(c, 671) - 0.5) * 0.25
        if not side:
            return pick(RAMPS["sc_obsidian"], tone)
        row = int(math.floor(c.p[1] / 2.0))
        across = c.p[0] if abs(c.n[2]) > 0.6 else c.p[2]
        col_i = int(math.floor((across + (row % 2)) / 2.0))
        lx = int(math.floor(across + (row % 2))) % 2
        ly = int(math.floor(c.p[1])) % 2
        if ly == 0:
            col = pick(RAMPS["sc_obsidian"], tone - 0.7)                 # 鱗の下のふち（影）
            if lx == (col_i % 2):
                col = mix(col, RAMPS["sc_heat"][2], 0.55)                # 縁の赤み
        else:
            col = pick(RAMPS["sc_obsidian"], tone + (1.4 if lx == 0 else 0.7))  # 鱗のふくらみ
        return col

    def paint_sc_glass(self, c):
        """遮光眼鏡の琥珀色のガラス（ふちが暗く、まん中が明るい）。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = 3.0 + edge * 1.1 + (1.0 if (c.i, c.j) == (1, 0) else 0.0)
        return pick(RAMPS["sc_glass"], tone)

    def paint_sc_lamp(self, c):
        """坑夫の灯の火（防具なので光らない。明るい黄白を塗る）。"""
        tone = 4.6 + self.bevel(c, up=0.8, down=0.6)
        return pick(RAMPS["sc_heat"], tone)


class ScorchArmorPainter(ScorchPaint, RyumonPaint, ArmorPainter):
    pass


class ScorchWeaponPainter(ScorchPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def J(x, y, z):
    """Java 版のモデルの点（ピクセル）→ Bedrock の点。"""
    return (8.0 - x, y - 8.0, z - 8.0)


class Weapon:
    """Java 版の座標で箱を足す GeoModel。frm は箱の小さい角（Java の座標）、size は整数の大きさ。"""

    def __init__(self, name, tex_w=64, tex_h=64):
        self.g = GeoModel(name, tex_w, tex_h)
        self.name = name

    def bone(self, name, pivot, parent=None):
        self.g.bone(name, J(*pivot), parent=parent)

    def box(self, bone, name, frm, size, mat, inflate=0.0, rot=None, glow=False, tags=None):
        """rot：((rx, ry, rz)（Java の向きの角度）, 回す中心（Java の座標））。"""
        x0, y0, z0 = frm
        w, h, d = size
        origin = (8.0 - (x0 + w), y0 - 8.0, z0 - 8.0)
        if rot:
            (rx, ry, rz), piv = rot
            self.g.cube(bone, name, origin, size, mat, inflate=inflate, rot=(-rx, -ry, rz), pivot=J(*piv), glow=glow,
                        tags=tags)
        else:
            self.g.cube(bone, name, origin, size, mat, inflate=inflate, glow=glow, tags=tags)

    def centered(self, bone, name, center, size, mat, inflate=0.0, rot_deg=None, axis="z", glow=False, tags=None):
        """まん中（Java の座標）と大きさで置く。rot_deg があれば、そのまん中を中心に axis のまわりに回す。"""
        cx, cy, cz = center
        w, h, d = size
        frm = (cx - w / 2.0, cy - h / 2.0, cz - d / 2.0)
        rot = None
        if rot_deg:
            ang = {"x": (rot_deg, 0, 0), "y": (0, rot_deg, 0), "z": (0, 0, rot_deg)}[axis]
            rot = (ang, center)
        self.box(bone, name, frm, size, mat, inflate=inflate, rot=rot, glow=glow, tags=tags)


# 剣先の段（左のはし・幅・高さ）。幅の広い刃（5〜11）から、先の1ピクセルまで、2ピクセルずつすぼまる（12月10日）
SPIRE_STEPS = ((5.0, 6, 2), (5.5, 5, 2), (6.0, 4, 2), (6.5, 3, 2), (7.0, 2, 1), (7.5, 1, 1))


def spire(w, y0, fill, edge, gem, base=5.0, glow_gem=True):
    """幅の広い刃の上に、尖った剣先をのばす（12月10日のご指示「２つの剣の先が短くて不格好（先の三角部分が）」）。白金（fill）の
    段が先へすぼまり、両の縁（edge）が刃の両はしの柱から、先へ寄るようにかたむく。先に石（gem）。高さは 10 ピクセル。"""
    y = y0
    for k, (x0, wd, h) in enumerate(SPIRE_STEPS):
        w.box("root", f"spire_{k}", (x0, y, 7.5), (wd, h, 1), fill, inflate=-0.02 * k, tags={"base": base + 0.1 * k})
        y += h
    top = y
    # 縁：刃の両はしの柱の上（x 4.5・11.5）から、先（x 8）へ
    dx, dy = 3.5, top + 1.0 - y0
    angle = math.degrees(math.atan2(dx, dy))
    length = int(round(math.hypot(dx, dy)))
    for side in (-1, 1):
        w.centered("root", "spire_edge_" + ("l" if side < 0 else "r"), (8 + side * dx / 2.0, y0 + dy / 2.0, 7.75), (1, length, 1),
                   edge, inflate=0.18, rot_deg=side * angle, axis="z", tags={"base": 4.2})
    w.centered("root", "spire_gem", (8, top + 0.4, 8), (1, 1, 1), gem, inflate=0.05, glow=glow_gem, tags={"base": 3.2})
    return top


def anim(name, idle_len, idle_bones, use_len, use_bones):
    return {
        "animation.%s.idle" % name: {"loop": True, "animation_length": idle_len, "bones": idle_bones},
        "animation.%s.use" % name: {"animation_length": use_len, "bones": use_bones},
    }


def spin(axis, length, turns=1, sign=1):
    """length 秒で turns 回まわる（Bedrock の角度。始めと終わりが同じ向きなのでつながる）。"""
    k = {"x": 0, "y": 1, "z": 2}[axis]
    v0 = [0, 0, 0]
    v1 = [0, 0, 0]
    v1[k] = 360 * turns * sign
    mid = [0, 0, 0]
    mid[k] = 180 * turns * sign
    return {"rotation": {"0.0": v0, "%.2f" % (length / 2): mid, "%.2f" % length: v1}}


def wing(w, bone, name, root, side, lengths, base_angle, step, rise=1.1, z=7.5):
    """真鍮の翼：root（Java の座標）から、羽根の板を段に重ねる（下ほど長く、上へ行くほど立つ）。side は -1（左）か 1（右）。"""
    rx, ry, _ = root
    for k, L in enumerate(lengths):
        ang = base_angle + step * k
        a = math.radians(ang)
        by = ry + rise * k
        cx = rx + side * math.cos(a) * L / 2.0
        cy = by + math.sin(a) * L / 2.0
        w.centered(bone, f"{name}_{k}", (cx, cy, z + 0.5), (L, 2, 1), "sc_brass", inflate=-0.2,
                   rot_deg=side * ang, axis="z", tags={"lines": True, "base": 3.7 + 0.3 * k})


def build_sword():
    """真鍮の翼の鍔と溶岩の核の宝玉の剣。刃の芯を、光る赤橙の熱の筋が走る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("wings", (8, 4.5, 8), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "sc_brass", inflate=-0.2)
    w.box("root", "pommel_core", (7.5, -2.5, 6.6), (1, 1, 1), "sc_core", inflate=-0.1, glow=True)
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "sc_soot", inflate=0.12, tags={"wrap": True})
    w.box("root", "guard", (6.5, 4, 7), (3, 1, 2), "sc_brass", inflate=-0.1, tags={"studs": True})
    wing(w, "wings", "wing_l", (6.8, 4.2, 0), -1, (5, 4, 3), 8.0, 13.0)
    wing(w, "wings", "wing_r", (9.2, 4.2, 0), 1, (5, 4, 3), 8.0, 13.0)
    w.box("root", "jewel", (7, 3.5, 6.5), (2, 2, 3), "sc_core", inflate=-0.25, glow=True)
    w.box("root", "blade", (6, 5, 7.5), (4, 15, 1), "sc_steel", inflate=-0.2, tags={"base": 3.6})
    w.box("root", "vein", (7.5, 6, 7.5), (1, 13, 1), "sc_glow", inflate=-0.1, glow=True)
    w.box("root", "tip_0", (6.5, 20, 7.5), (3, 1, 1), "sc_steel", inflate=-0.2, tags={"base": 4.0})
    w.box("root", "tip_1", (7, 21, 7.5), (2, 1, 1), "sc_steel", inflate=-0.22, tags={"base": 4.3})
    w.box("root", "tip_2", (7.5, 22, 7.5), (1, 1, 1), "sc_steel", inflate=-0.26, tags={"base": 4.6})
    flap = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, 0], "2.0": [0, 0, 3], "2.5": [0, 0, 0]}}
    return w, anim(w.name, 3.0, {"wings": {"scale": {"0.0": [1, 1, 1], "1.5": [1, 1.06, 1], "3.0": [1, 1, 1]}}},
                   0.5, {"wings": {"scale": {"0.0": [1, 1, 1], "0.12": [1.15, 1.25, 1.15], "0.5": [1, 1, 1]}}})


def build_greatsword():
    """大きな真鍮の翼の鍔と溶岩の核の宝玉の両手剣。刃のわきに、青い回路の光の紋章（歯車の形）が浮かんで回る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("wings", (8, 8, 8), parent="root")
    w.bone("crest", (14.5, 19, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "sc_brass", inflate=-0.15)
    w.box("root", "pommel_core", (7.5, -4.5, 6.6), (1, 1, 1), "sc_core", inflate=-0.1, glow=True)
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "sc_soot", inflate=0.12, tags={"wrap": True})
    w.box("root", "ring", (7, 2, 7), (2, 1, 2), "sc_brass", inflate=-0.2)
    w.box("root", "guard", (5.5, 7, 6.5), (5, 2, 3), "sc_brass", inflate=-0.2, tags={"studs": True})
    wing(w, "wings", "wing_l", (5.8, 7.4, 0), -1, (8, 7, 5, 4), 6.0, 12.0, rise=1.2)
    wing(w, "wings", "wing_r", (10.2, 7.4, 0), 1, (8, 7, 5, 4), 6.0, 12.0, rise=1.2)
    w.box("root", "jewel", (7, 7, 6), (2, 2, 4), "sc_core", inflate=-0.15, glow=True)
    w.box("root", "blade", (5.5, 9, 7.5), (5, 18, 1), "sc_steel", inflate=-0.1, tags={"base": 3.5})
    w.box("root", "edge_l", (5.5, 9, 7.5), (1, 18, 1), "sc_steel", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "edge_r", (9.5, 9, 7.5), (1, 18, 1), "sc_steel", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "vein", (7.5, 10, 7.5), (1, 16, 1), "sc_glow", inflate=0.08, glow=True)
    w.box("root", "tip_0", (6.5, 27, 7.5), (3, 1, 1), "sc_steel", inflate=-0.1, tags={"base": 4.0})
    w.box("root", "tip_1", (7, 28, 7.5), (2, 1, 1), "sc_steel", inflate=-0.15, tags={"base": 4.3})
    w.box("root", "tip_2", (7.5, 29, 7.5), (1, 1, 1), "sc_steel", inflate=-0.22, tags={"base": 4.6})
    # 光の紋章：歯車の形（8つの歯と輪とまん中の点）。刃と同じ向きの板
    cx, cy = 14.5, 19.0
    for k in range(8):
        a = math.radians(45 * k)
        w.centered("crest", f"tooth_{k}", (cx + math.cos(a) * 3.0, cy + math.sin(a) * 3.0, 8.0), (1, 1, 0), "sc_circuit",
                   rot_deg=45 * k, axis="z", glow=True)
    for k in range(8):
        a = math.radians(45 * k + 22.5)
        w.centered("crest", f"rim_{k}", (cx + math.cos(a) * 2.1, cy + math.sin(a) * 2.1, 8.0), (2, 1, 0), "sc_circuit",
                   rot_deg=45 * k + 22.5 + 90, axis="z", glow=True)
    w.centered("crest", "hub", (cx, cy, 8.0), (1, 1, 0), "sc_core", glow=True)
    return w, anim(w.name, 4.0, {"crest": spin("z", 4.0)},
                   0.6, {"crest": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 0, 360]},
                                   "scale": {"0.0": [1, 1, 1], "0.15": [1.35, 1.35, 1.35], "0.6": [1, 1, 1]}},
                         "wings": {"scale": {"0.0": [1, 1, 1], "0.15": [1.12, 1.2, 1.12], "0.6": [1, 1, 1]}}})


GRIMOIRE_C = (8.0, 8.5, 7.5)


def build_grimoire():
    """杖から魔導書：開いて浮かぶ本（黒曜石の表紙・真鍮の背と角・裏の溶岩の核）。ページの青い回路の文字（光る）・
    めくれるページ・まわりを回る光る文字の輪。本のまん中は (8, 8.5, 7.5)、ページは −z を向く。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    w.bone("ring", GRIMOIRE_C, parent="book")
    # 表紙（裏が +z）と背
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "sc_obsidian", tags={"frame": True, "circuit": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "sc_obsidian", tags={"frame": True, "circuit": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "sc_brass", inflate=0.05, tags={"lines": True})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "sc_brass", inflate=0.08)
    # 裏の溶岩の核と、真鍮の留め輪
    w.box("book", "core", (7, 7.5, 9), (2, 2, 1), "sc_core", inflate=0.05, glow=True)
    w.box("book", "core_ring", (6.5, 7, 9), (3, 3, 1), "sc_brass", inflate=-0.1)
    # ページの束（紙の重なりの線）と、その上の光る文字の板
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "sc_parch", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "sc_parch", tags={"stack": True})
    w.box("book", "runes_l", (3, 4.5, 6.85), (5, 8, 0), "sc_rune", glow=True)
    w.box("book", "runes_r", (8, 4.5, 6.85), (5, 8, 0), "sc_rune", glow=True)
    # めくれるページ（背のところを軸に回る）
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "sc_parch")
    # 光る文字の輪（本のまわりを回る。文字は外を向く小さな板）
    for k in range(10):
        a = 360.0 / 10 * k
        r = math.radians(a)
        x = GRIMOIRE_C[0] + math.sin(r) * 9.5
        z = GRIMOIRE_C[2] + math.cos(r) * 9.5
        y = GRIMOIRE_C[1] + (0.8 if k % 2 else -0.8)
        w.centered("ring", f"glyph_{k}", (x, y, z), (2, 2, 0), "sc_glyph", rot_deg=a, axis="y", glow=True)
    idle = {
        "book": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}},
        "ring": spin("y", 6.0),
        "page": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                              "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0],
                              "6.0": [0, 180, 0]}},
    }
    use = {
        "ring": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                 "scale": {"0.0": [1, 1, 1], "0.2": [1.25, 1.25, 1.25], "0.7": [1, 1, 1]}},
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """聖鈴の杖：灼鋼の柄の先に、赤橙に光る輪。輪から下がる三つの真鍮の鈴が、輪にそって回る。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("halo", (8, 21, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "sc_brass", inflate=-0.3)
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 24, 1), "sc_steel", inflate=-0.05, tags={"veins": True})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "sc_ember", inflate=-0.3, tags={"wrap": True})
    w.box("root", "collar", (7, 17, 7), (2, 2, 2), "sc_brass", inflate=-0.15, tags={"studs": True})
    w.box("root", "crown", (7, 19, 7), (2, 1, 2), "sc_brass", inflate=0.1)
    w.box("root", "jewel", (7.5, 20, 7.5), (1, 2, 1), "sc_core", inflate=0.1, glow=True)
    # 光の輪（水平）
    n = 10
    for k in range(n):
        a = 360.0 / n * k
        r = math.radians(a)
        w.centered("halo", f"seg_{k}", (8 + math.sin(r) * 4.2, 21.0, 8 + math.cos(r) * 4.2), (3, 1, 1), "sc_glow",
                   inflate=-0.25, rot_deg=a + 90, axis="y", glow=True, tags={"base": 3.0})
    # 三つの鈴（輪から下がる）
    for k in range(3):
        a = 120.0 * k + 30.0
        r = math.radians(a)
        bx, bz = 8 + math.sin(r) * 4.2, 8 + math.cos(r) * 4.2
        w.centered("halo", f"cord_{k}", (bx, 19.9, bz), (1, 2, 1), "sc_brass", inflate=-0.38)
        w.centered("halo", f"bell_{k}", (bx, 17.9, bz), (2, 2, 2), "sc_brass", inflate=-0.1, tags={"base": 4.1})
        w.centered("halo", f"lip_{k}", (bx, 16.75, bz), (2, 1, 2), "sc_brass", inflate=0.12, tags={"base": 3.5})
        w.centered("halo", f"clapper_{k}", (bx, 16.0, bz), (1, 1, 1), "sc_core", inflate=-0.3, glow=True)
    use = {"halo": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 360, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.2": [1.2, 1.1, 1.2], "0.8": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, {"halo": spin("y", 4.0)}, 0.8, use)


def build_bow():
    """翼の長弓：灼鋼の腕に、火の粉の翼膜の羽根の板を重ね、弦は赤橙に光る。弦の位置と持ち方は霜銀の弓と同じ（弦は +x の側）。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "sc_soot", inflate=-0.1, tags={"wrap": True})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "sc_brass", inflate=-0.05)
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "sc_brass", inflate=-0.05)
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "sc_core", inflate=-0.1, glow=True)
    # 腕（上と下に3つずつ。先ほど +x へ反る）
    segs = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))
    for k, (y0, h, x) in enumerate(segs):
        w.box("upper", f"limb_{k}", (x - 0.5, y0, 7.5), (1, h, 1), "sc_steel", inflate=0.12, tags={"veins": True})
        w.box("lower", f"limb_{k}", (x - 0.5, 5 - y0 - h, 7.5), (1, h, 1), "sc_steel", inflate=0.12, tags={"veins": True})
    w.box("upper", "nock", (9.6, 20, 7.5), (1, 1, 1), "sc_brass", inflate=0.05)
    w.box("lower", "nock", (9.6, -16, 7.5), (1, 1, 1), "sc_brass", inflate=0.05)
    # 羽根の板（腕の背＝ −x の側に、たたんだ翼の風切り羽のように重ねる。根もとほど長く、先へ行くほど短い）
    for k, (y0, L, ang, x0) in enumerate(((5.5, 9, 24, 7.6), (9.0, 8, 18, 8.2), (12.5, 6, 13, 8.9), (15.5, 4, 9, 9.6))):
        a = math.radians(ang)
        w.centered("upper", f"feather_{k}", (x0 - math.sin(a) * L / 2.0, y0 + math.cos(a) * L / 2.0, 8.0), (2, L, 1), "sc_wing",
                   inflate=-0.2, rot_deg=ang, axis="z", tags={"ribs": True, "base": 3.0 + 0.3 * k})
        w.centered("lower", f"feather_{k}", (x0 - math.sin(a) * L / 2.0, 5 - y0 - math.cos(a) * L / 2.0, 8.0), (2, L, 1),
                   "sc_wing", inflate=-0.2, rot_deg=-ang, axis="z", tags={"ribs": True, "base": 3.0 + 0.3 * k})
    # 光る弦（x 10.75〜11.0。霜銀の弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "sc_glow", inflate=-0.38, glow=True, tags={"base": 3.0})
    sway = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, 2.5], "3.0": [0, 0, 0]}}
    sway_l = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, -2.5], "3.0": [0, 0, 0]}}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 3.0, {"upper": sway, "lower": sway_l}, 0.5, use)


def crescent(w, bone, name, base, length, radius, width, mat="sc_steel", glow=False, tags=None, z=7.5):
    """三日月の刃：base（Java の座標）から +y へのび、+x へ反る弧（radius）を、length 本の短い板でつなぐ。"""
    bx, by = base
    cx = bx + radius
    total = length / radius
    for k in range(int(math.ceil(length / 2.0))):
        t0 = total * k / math.ceil(length / 2.0)
        t1 = total * (k + 1) / math.ceil(length / 2.0)
        tm = (t0 + t1) / 2.0
        px = cx - math.cos(tm) * radius
        py = by + math.sin(tm) * radius
        wid = max(1, int(round(width * (1.0 - 0.55 * k / max(1, math.ceil(length / 2.0) - 1)))))
        w.centered(bone, f"{name}_{k}", (px, py, z + 0.5), (wid, 3, 1), mat, inflate=-0.2,
                   rot_deg=-math.degrees(tm), axis="z", glow=glow, tags=tags)


def build_daggers():
    """三日月の双刃：三日月の形に反った灼鋼の刃と、手のまわりを回る二つの飛び刃（光るふち）。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("orbit", (8, 3.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "sc_brass", inflate=-0.15)
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "sc_soot", inflate=0.15, tags={"wrap": True})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "sc_brass", inflate=-0.1, tags={"studs": True})
    w.box("root", "guard_core", (7.5, 3.8, 6.6), (1, 1, 1), "sc_core", inflate=-0.05, glow=True)
    crescent(w, "root", "blade", (8.0, 4.6), 14.0, 13.0, 3, tags={"base": 3.8})
    crescent(w, "root", "edge", (9.3, 4.6), 13.0, 11.7, 1, mat="sc_glow", glow=True, tags={"base": 2.6})
    # 飛び刃（手のまわりを回る。小さな三日月）
    for k in range(2):
        a = math.radians(180 * k)
        cx, cz = 8 + math.sin(a) * 4.5, 8 + math.cos(a) * 4.5
        for s, (dy, wid) in enumerate(((-1.2, 1), (0.0, 2), (1.2, 1))):
            w.centered("orbit", f"fly_{k}_{s}", (cx, 3.0 + dy, cz), (wid, 1, 1), "sc_steel", inflate=-0.2,
                       rot_deg=180 * k + 90, axis="y", tags={"base": 4.2})
        w.centered("orbit", f"fly_{k}_edge", (cx, 3.0, cz), (1, 3, 1), "sc_glow", inflate=-0.35,
                   rot_deg=180 * k + 90, axis="y", glow=True)
    use = {"orbit": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.3, 1, 1.3], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 2.0, {"orbit": spin("y", 2.0)}, 0.5, use)


def build_gauntlets():
    """腕の座標（Java 版の籠手と同じ。両手にはめる）。黒曜石の拳の板の灼鋼の籠手と、手首のまわりをめぐる光の数珠。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("beads", (8, 5, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "sc_ember", inflate=0.2, tags={"base": 3.2})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "sc_brass", inflate=0.3)
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "sc_steel", inflate=0.05, tags={"veins": True})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "sc_steel", inflate=-0.05)
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "sc_obsidian", inflate=0.2, tags={"base": 3.0})
    w.box("root", "knuckle_core", (7.5, 9.8, 4.75), (1, 1, 1), "sc_core", inflate=0.05, glow=True)
    w.box("root", "vein_back", (7.5, 6.5, 5.0), (1, 3, 1), "sc_glow", inflate=-0.2, glow=True)
    for k in range(8):
        a = math.radians(45 * k)
        w.centered("beads", f"bead_{k}", (8 + math.sin(a) * 4.4, 5.0, 8 + math.cos(a) * 4.4), (1, 1, 1),
                   "sc_obsidian" if k % 2 else "sc_glow", inflate=0.12, glow=(k % 2 == 0), tags={"base": 3.0})
    use = {"beads": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 540, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.12": [1.3, 1.2, 1.3], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 3.0, {"beads": spin("y", 3.0)}, 0.5, use)


def build_drill_fist():
    """掘削の拳（11階のボスのレア。エピック）：灼鋼と黒曜石の籠手の拳の先に、回る掘削の刃。青い回路が光る。腕の座標。"""
    w = Weapon("drill_fist", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("drill", (8, 11, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "sc_obsidian", inflate=0.25, tags={"base": 2.8})
    w.box("root", "cuff_band", (5.5, 4.4, 5.5), (5, 1, 5), "sc_brass", inflate=0.35)
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "sc_steel", inflate=0.1, tags={"base": 3.0})
    w.box("root", "circuit_a", (7.5, 5.6, 4.85), (1, 4, 1), "sc_circuit", inflate=-0.3, glow=True)
    w.box("root", "circuit_b", (6.0, 7.5, 4.85), (4, 1, 1), "sc_circuit", inflate=-0.3, glow=True)
    w.box("root", "circuit_c", (10.15, 6.0, 7.5), (1, 4, 1), "sc_circuit", inflate=-0.3, glow=True)
    w.box("root", "circuit_d", (4.85, 6.0, 7.5), (1, 4, 1), "sc_circuit", inflate=-0.3, glow=True)
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "sc_steel", inflate=0.0)
    w.box("root", "mount", (5.5, 10, 5.5), (5, 1, 5), "sc_brass", inflate=0.35, tags={"studs": True})
    # 掘削の刃（段になって細くなる。らせんの溝は塗る）
    for k, (s, h) in enumerate(((5, 2), (4, 2), (3, 2), (2, 2), (1, 2))):
        y = 11.0 + 2.0 * k
        w.box("drill", f"bit_{k}", (8 - s / 2.0, y, 8 - s / 2.0), (s, h, s), "sc_steel", inflate=0.15 - 0.03 * k,
              tags={"veins": True, "base": 3.4 + 0.3 * k})
    for k in range(4):
        a = 90 * k + 45
        r = math.radians(a)
        w.centered("drill", f"flute_{k}", (8 + math.sin(r) * 1.9, 13.0, 8 + math.cos(r) * 1.9), (1, 4, 1), "sc_brass",
                   inflate=-0.2, rot_deg=a, axis="y")
    w.box("drill", "core", (7.5, 21, 7.5), (1, 1, 1), "sc_circuit", inflate=-0.05, glow=True)
    use = {"drill": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 1440, 0]}}}
    return w, anim(w.name, 1.0, {"drill": spin("y", 1.0)}, 0.6, use)


# ---------------------------------------------------------------- 持ち方（Java 版の武器の値を、そのまま使う）

def java_display(kind):
    """そのシリーズまでの武器と同じ持ち方（オーロラ氷シリーズの書き出した値。剣と大剣は大きさの直しを済ませた値）。"""
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", REPO_ITEM, "aurora_ice_%s_3d.json" % kind)
    with open(path, encoding="utf-8") as fp:
        return json.load(fp)["display"]


def mirror(d):
    rx, ry, rz = d["rotation"]
    return {"rotation": [rx, -ry, -rz], "translation": list(d["translation"]), "scale": list(d["scale"])}


# 魔導書の持ち方（12月1日【補完】）：本が手の前（三人称は前へ約0.35・上へ約0.25ブロック）に浮かび、ページが目の方を向く。
# 一人称は画面の右下に、ページをこちらへ向けて浮かぶ。値は tools/artgen/make_scorch_steel_gear.py の solve_grimoire で求めた
GRIMOIRE_TP = {"rotation": [40, 160, 0], "translation": [-1.055, 9.037, 2.179], "scale": [0.85, 0.85, 0.85]}
GRIMOIRE_FP = {"rotation": [-20, 165, 0], "translation": [-1.654, 3.948, -3.85], "scale": [0.6, 0.6, 0.6]}


def grimoire_display():
    return {
        "thirdperson_righthand": GRIMOIRE_TP, "thirdperson_lefthand": mirror(GRIMOIRE_TP),
        "firstperson_righthand": GRIMOIRE_FP, "firstperson_lefthand": mirror(GRIMOIRE_FP),
        "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1, 1, 1]},
    }


def solve_grimoire():
    """魔導書の持ち方を、確かめの絵と同じ計算（make_hold_sheet）で求める（作り直すときだけ使う）。"""
    import itertools
    import make_hold_sheet as hs
    from render import display_transform

    def unit(v):
        v = np.asarray(v, float)
        return v / np.linalg.norm(v)

    center, normal, spine = np.array(GRIMOIRE_C), np.array([0.0, 0.0, -1.0]), np.array([0.0, 1.0, 0.0])

    def fns(kind, disp):
        if kind == "tp":
            return hs.third_person_fn(disp)
        pf0, df0 = display_transform(disp)
        return (lambda p: pf0(p) + hs.FP_ARM), df0

    def solve(kind, pos, n_target, scale):
        up = unit(np.cross(n_target, [1, 0, 0]))
        up = up if up[1] > 0 else -up
        best = None
        for r in itertools.product(range(-180, 180, 5), range(-180, 180, 5), range(-90, 91, 5)):
            pf, df = fns(kind, {"rotation": list(r), "translation": [0, 0, 0], "scale": [scale] * 3})
            err = np.linalg.norm(df(normal) - n_target) + 0.7 * np.linalg.norm(df(spine) - up)
            if best is None or err < best[0]:
                best = (err, list(r))
        disp = {"rotation": best[1], "translation": [0, 0, 0], "scale": [scale] * 3}
        base = fns(kind, disp)[0](center)
        J_ = np.array([fns(kind, dict(disp, translation=list(np.eye(3)[k])))[0](center) - base for k in range(3)]).T
        t = np.linalg.solve(J_, pos - base)
        return dict(disp, translation=[round(float(v), 3) for v in t])

    tp = solve("tp", np.array([-0.30, 1.16, 0.80]) * 16, unit([0.32, 0.50, -0.80]), 0.85)
    z = -0.95 * 16
    k = hs.FP_P / (hs.FP_P - (z + hs.FP_P))
    s = hs.FP_F / hs.FP_P
    fp = solve("fp", np.array([(590 - hs.FP_W / 2) / (k * s), (hs.FP_H / 2 - 330) / (k * s), z]), unit([-0.25, 0.30, 0.92]), 0.6)
    return tp, fp


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "灼鋼の翼剣（ナイト）",
     "真鍮の翼の鍔と溶岩の核の宝玉\n刃の芯を走る赤橙の熱の筋（光る）"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "灼鋼の翼大剣（ナイト）",
     "大きな真鍮の翼と溶岩の核の宝玉\n刃のわきに浮かんで回る、青い回路の光の紋章"),
    (build_grimoire, "staff", grimoire_display, "灼鋼の魔導書（ウィザード）",
     "手の前に開いて浮かぶ本・めくれるページ\n青い回路の文字と、まわりを回る光る文字の輪"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "灼鋼の聖鈴杖（ヒーラー）",
     "柄の先の、赤橙に光る輪\n輪から下がって回る、三つの真鍮の鈴"),
    (build_bow, "bow", lambda: java_display("bow"), "灼鋼の翼弓（アーチャー）",
     "火の粉の翼膜の羽根の板を重ねた長い弓\n赤橙に光る弦"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "灼鋼の三日月刃（ローグ）",
     "三日月の形に反った刃（光るふち）\n手のまわりを回る二つの飛び刃"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "灼鋼の数珠籠手（モンク）",
     "黒曜石の拳の板の灼鋼の籠手\n手首のまわりをめぐる光の数珠（両手にはめる）"),
)
RARE = (build_drill_fist, "gauntlets", lambda: java_display("gauntlets"), "掘削の拳（モンク・11階のボスのレア）",
        "拳の先で回る掘削の刃\n光る青い回路（エピック）")


def write_json(path, data):
    with open(path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")


def export_geo_weapon(repo, w, animations, icon_img, display, painter_cls, credit=CREDIT):
    """GeckoLib の武器を書き出す：geo/item・animations/item・textures/item/<名前>.png（光る所は _glowmask）、
    持ち物の枠・額縁・地面は2Dの絵（textures/item/<名前>_icon.png）、手に持つと3D（models/item/<名前>_3d.json）。"""
    g = w.g
    g.cull_hidden_faces()
    g.pack()
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    if used > g.tex_h:
        raise SystemExit(g.name + "：絵の高さが足りない（" + str(used) + "）")
    frames = g.paint(painter_cls(g), frames=1)
    g.save(repo, "item", frames, animations=animations)
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    icon_img.save(os.path.join(base, "textures/item", g.name + "_icon.png"))
    flat = {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/%s_icon" % g.name}}
    write_json(os.path.join(base, "models/item", g.name + ".json"), {
        "loader": "forge:separate_transforms", "gui_light": "front",
        "base": {"parent": "amemaru:item/%s_3d" % g.name},
        "perspectives": {"gui": flat, "fixed": flat, "ground": flat},
    })
    write_json(os.path.join(base, "models/item", g.name + "_3d.json"), {
        "credit": credit, "parent": "builtin/entity", "gui_light": "front",
        "textures": {"particle": "amemaru:item/%s_icon" % g.name}, "display": display,
    })
    print("wrote", g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の高さ", used)
    return frames[0]


# ---------------------------------------------------------------- 持ったときの確認画像（三人称の横・一人称）

def hold_views(g, tex, display):
    """GeckoLib の武器を、make_hold_sheet と同じ計算で、三人称（体の右から）と一人称で描く（モデルの点に 8 を足して Java の座標へ）。"""
    import make_hold_sheet as hs
    from render import render, display_transform
    from PIL import Image
    shift = np.array([8.0, 8.0, 8.0])
    pf, df = hs.third_person_fn(display["thirdperson_righthand"])
    size, s = (300, 300), 6.0
    center = np.array([0.0, 18.0, 6.0])
    tp = Image.new("RGBA", size, (236, 239, 244, 255))
    from PIL import ImageDraw
    d = ImageDraw.Draw(tp)
    ox, oy = hs.side_project((0, 0, 0), center, s, size)
    d.line((0, oy, size[0], oy), fill=(150, 150, 150), width=2)
    hs.draw_body(d, ox, oy, s)
    tp.alpha_composite(render(g, tex, yaw=hs.SIDE_YAW, pitch=0, scale=s, size=size, center=center,
                              transform=(lambda p: pf(np.asarray(p) + shift), df), light="world", ss=2))
    pf0, df0 = display_transform(display["firstperson_righthand"])
    fp_img = render(g, tex, scale=hs.FP_F / hs.FP_P, size=(hs.FP_W, hs.FP_H), center=(0, 0, -hs.FP_P), perspective=hs.FP_P,
                    transform=(lambda p: pf0(np.asarray(p) + shift) + hs.FP_ARM, df0), light="world", ss=2)
    bg = Image.new("RGBA", (hs.FP_W, hs.FP_H), (150, 185, 235, 255))
    d2 = ImageDraw.Draw(bg)
    d2.rectangle((0, hs.FP_H * 0.48, hs.FP_W, hs.FP_H), fill=(140, 140, 140, 255))
    bg.alpha_composite(fp_img)
    return tp, bg.resize((427, 240))


def weapons_hold_sheet(path, rows):
    from PIL import Image, ImageDraw, ImageFont
    font = ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc", 18, index=0)
    W = 20 + 300 + 20 + 427 + 20
    Hh = 300 + 40
    sheet = Image.new("RGBA", (W, Hh * len(rows) + 20), (40, 44, 52, 255))
    d = ImageDraw.Draw(sheet)
    for k, (label, tp, fp) in enumerate(rows):
        y = 20 + Hh * k
        d.text((20, y), label, font=font, fill=(240, 240, 240))
        sheet.alpha_composite(tp, (20, y + 28))
        sheet.alpha_composite(fp, (340, y + 28 + 30))
    sheet.save(path)


def run_geo_weapons(repo, out, icon_fn, items, hold_path=None):
    """武器を書き出し、確認画像の行と、持ったときの確認画像（三人称の横・一人称）を作る。"""
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), ScorchWeaponPainter)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path or os.path.join(out, PREFIX + "_hold.png"), hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def hood(g, mat, tags=None):
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：灼鋼の兜・黒曜石の面頬・頭の上の真鍮の稜線と、前へ反った飾り
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "sc_steel", inflate=1.0, tags={"veins": True})
    g.cube(H, "visor", (-3.5, 25.5, -5.35), (7, 3, 1), "sc_obsidian", tags={"base": 2.4})
    g.cube(H, "slit", (-3, 27.2, -5.6), (6, 1, 1), "sc_soot", inflate=-0.3, tags={"base": 0.6})
    g.cube(H, "ridge", (-0.5, 32.4, -4.5), (1, 2, 9), "sc_brass", inflate=0.1, tags={"lines": True})
    g.cube(H, "prong", (-0.5, 33.0, -8.2), (1, 1, 4), "sc_brass", inflate=0.05, rot=(-24, 0, 0), pivot=(0, 33.5, -4.5))
    pair(g, H, H, "cheek", (-5.2, 24.4, -4.6), (1, 4, 5), "sc_obsidian", tags={"base": 2.6})
    # 胴：灼鋼の胴・胸の青い回路の円の紋（黒曜石の円盤）・真鍮の鋲の帯・黒曜石の板を重ねた肩当て
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "sc_steel", inflate=1.0, tags={"veins": True})
    g.cube(B, "emblem", (-2, 16, -3.35), (4, 4, 1), "sc_obsidian", tags={"circuit": True, "base": 2.4})
    g.cube(B, "emblem_rim", (-2.5, 15.5, -3.2), (5, 5, 1), "sc_brass", inflate=-0.1)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "sc_brass", inflate=-0.2, tags={"studs": True})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "sc_obsidian", tags={"base": 2.8})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "sc_obsidian", tags={"base": 2.8})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "sc_steel", inflate=0.6)
    for k, (y, rz) in enumerate(((21.6, -14), (20.2, -22), (18.8, -30))):
        pair(g, RA, LA, f"pauldron_{k}", (-9.8, y, -3.0), (6, 2, 6), "sc_obsidian", rot=(0, 0, rz), pivot=(-5, 23, 0),
             tags={"base": 2.6 + 0.3 * k, "frame": True})
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "sc_brass", tags={"studs": True})
    # 脚：灼鋼と、膝の黒曜石の板
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "sc_steel", inflate=0.6)
    pair(g, RL, LL, "knee", (-3.4, 5.0, -3.1), (3, 3, 1), "sc_obsidian", tags={"frame": True})
    # 足：灼鋼の鉄靴と、真鍮のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "sc_steel", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 2, 1), "sc_brass", inflate=0.05)
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 炉帽：つばの広い煤色の帽子・真鍮の帯・帯にかけた坑夫の遮光眼鏡
    g.cube(H, "brim", (-7, 31, -7), (14, 1, 14), "sc_soot", tags={"base": 2.6})
    g.cube(H, "crown", (-4, 32, -4), (8, 4, 8), "sc_soot", tags={"base": 2.9})
    g.cube(H, "crown_top", (-3, 36, -3), (6, 1, 6), "sc_soot", tags={"base": 3.1})
    g.cube(H, "hatband", (-4, 32, -4), (8, 1, 8), "sc_brass", inflate=0.25, tags={"lines": True})
    pair(g, H, H, "lens", (-3.6, 32.6, -4.9), (3, 2, 1), "sc_glass")
    pair(g, H, H, "lens_rim", (-3.9, 32.3, -4.7), (3, 2, 1), "sc_brass", inflate=0.18)
    g.cube(H, "bridge", (-0.6, 33.2, -4.95), (1, 1, 1), "sc_brass", inflate=-0.1)
    # 炉衣：煤色の長衣・胸の真鍮の歯車の留め具・青い回路の刺繍・赤橙の袖口と、すそ
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "sc_soot", inflate=0.75, tags={"base": 2.9})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "sc_ember", inflate=0.4)
    g.cube(B, "clasp", (-1, 19.0, -3.35), (2, 2, 1), "sc_brass", inflate=0.1, tags={"studs": True})
    for k, (x, y0, h) in enumerate(((-3.2, 13, 5), (2.2, 13, 5), (-3.2, 18, 1), (-1.6, 14, 1))):
        g.cube(B, f"stitch_{k}", (x, y0, -2.85), (1, h, 0), "sc_circuit", inflate=-0.1)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "sc_brass", inflate=0.12, tags={"lines": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sc_soot", inflate=0.5, tags={"base": 2.9})
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "sc_ember", tags={"base": 3.4})
    # 下衣：すその赤橙が、煤色へ溶ける
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "sc_soot", inflate=0.75, tags={"base": 2.9})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "sc_ember", inflate=0.5, tags={"base": 3.6})
    # 布靴：煤色と、真鍮の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "sc_soot", inflate=0.6, tags={"base": 2.6})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "sc_brass")
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 灯頭巾：白い頭巾と、額の坑夫の灯（真鍮の枠と、明るい火）
    hood(g, "sc_white", tags={"base": 4.7})
    g.cube(H, "brow", (-4.5, 29.5, -5.3), (9, 1, 1), "sc_brass", tags={"lines": True})
    g.cube(H, "lamp_case", (-1.5, 29.0, -6.4), (3, 3, 2), "sc_brass", inflate=0.05, tags={"studs": True})
    g.cube(H, "lamp", (-1, 29.5, -6.7), (2, 2, 1), "sc_lamp")
    g.cube(H, "lamp_top", (-1, 32.0, -6.0), (2, 1, 1), "sc_brass", inflate=-0.1)
    # 白衣：真鍮のふちどりの白い法衣・前の合わせの真鍮の線・腰に下げた小さな坑夫の灯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "sc_white", inflate=0.75)
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "sc_brass", inflate=0.3, tags={"lines": True})
    g.cube(B, "placket", (-0.5, 12.5, -2.95), (1, 10, 0), "sc_brass")
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "sc_brass", inflate=0.12, tags={"studs": True})
    g.cube(B, "lamp_cord", (-5.6, 9.5, -0.5), (1, 2, 1), "sc_brass", inflate=-0.35)
    g.cube(B, "lamp_cap", (-6.4, 9.0, -1.4), (2, 1, 2), "sc_brass", inflate=0.05)
    g.cube(B, "lamp", (-6.4, 6.6, -1.4), (2, 3, 2), "sc_lamp")
    g.cube(B, "lamp_base", (-6.4, 6.2, -1.4), (2, 1, 2), "sc_brass", inflate=0.05)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sc_white", inflate=0.5)
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "sc_brass", tags={"lines": True})
    # 白裾：白い長い下衣と、すその真鍮の帯
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "sc_white", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "sc_brass", inflate=0.5)
    # 白靴：白い靴と、真鍮の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "sc_white", inflate=0.6)
    pair(g, RB, LB, "clasp", (-2.9, 1.2, -3.1), (2, 2, 1), "sc_brass", inflate=-0.1)
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 翼頭巾：煤色の頭巾と、火喰いコウモリの翼の形の耳当て（骨の線）
    hood(g, "sc_soot", tags={"base": 2.8})
    g.cube(H, "brow", (-4.5, 29.5, -5.3), (9, 1, 1), "sc_scale")
    for side, sx in (("r", -1), ("l", 1)):
        # 翼膜の耳当て：頭巾の横から、外へ開いて下がる（前から見ても翼の形が見えるよう、外へ35度ひらく）
        g.cube(H, f"flap_{side}", (-0.5 + sx * 5.6, 22.0, -4.0), (1, 7, 7), "sc_wing", rot=(0, sx * 35, -sx * 14),
               pivot=(sx * 5.2, 29.5, 0.5), tags={"ribs": True})
        g.cube(H, f"flap_tip_{side}", (-0.5 + sx * 5.9, 19.6, -3.0), (1, 3, 2), "sc_wing", rot=(0, sx * 35, -sx * 14),
               pivot=(sx * 5.2, 29.5, 0.5), tags={"base": 2.8})
        g.cube(H, f"flap_tip2_{side}", (-0.5 + sx * 5.9, 20.4, 0.2), (1, 2, 2), "sc_wing", rot=(0, sx * 35, -sx * 14),
               pivot=(sx * 5.2, 29.5, 0.5), tags={"base": 2.8})
        g.cube(H, f"flap_bone_{side}", (-0.5 + sx * 5.75, 22.0, -1.0), (1, 8, 1), "sc_soot", inflate=-0.1,
               rot=(0, sx * 35, -sx * 14), pivot=(sx * 5.2, 29.5, 0.5), tags={"base": 2.0})
    # 鱗胴着：溶岩トカゲの鱗の胴着・胸を交差する真鍮の帯・背の矢筒（赤橙の羽根の矢）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "sc_scale", inflate=0.6)
    g.cube(B, "strap", (-6, 17.5, -3.1), (12, 1, 1), "sc_brass", rot=(0, 0, 40), pivot=(0, 18, -2.6), tags={"studs": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "sc_soot", tags={"base": 2.6})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "sc_soot", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 2.4})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "sc_brass", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "sc_ember", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.0})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sc_soot", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "sc_scale", inflate=0.1)
    # 鱗脚絆：煤色と、膝の溶岩の鱗の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "sc_soot", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "sc_scale")
    # 長靴：煤色の長靴と、真鍮の留め具
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "sc_soot", inflate=0.7, tags={"base": 2.4})
    pair(g, RB, LB, "buckle", (-4.0, 3.0, -2.1), (4, 1, 4), "sc_brass", inflate=0.8, tags={"studs": True})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 煤除け面：煤色の頭巾と、口もとを覆う坑夫の煤除けの面（黒曜石の板・左右の真鍮の濾し筒）
    hood(g, "sc_soot", tags={"base": 2.5})
    g.cube(H, "mask", (-3, 23.6, -5.4), (6, 3, 1), "sc_obsidian", tags={"base": 2.8})
    g.cube(H, "mask_rim", (-3.5, 23.3, -5.2), (7, 4, 1), "sc_brass", inflate=-0.15)
    pair(g, H, H, "filter", (-4.6, 23.8, -6.2), (2, 2, 2), "sc_brass", inflate=0.05, tags={"lines": True})
    pair(g, H, H, "filter_cap", (-4.6, 23.8, -6.6), (2, 2, 1), "sc_steel", inflate=-0.2)
    g.cube(H, "eye_band", (-4.5, 27.6, -5.2), (9, 1, 1), "sc_ember", tags={"base": 3.4})
    # 煤装束：煤色の装束・胸を交差する真鍮の帯（X）・赤橙の帯と垂れ
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "sc_soot", inflate=0.6, tags={"base": 2.8})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "sc_brass", rot=(0, 0, 40), pivot=(0, 18, -2.7))
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "sc_brass", rot=(0, 0, -40), pivot=(0, 18, -2.7))
    g.cube(B, "buckle", (-1, 17, -3.6), (2, 2, 1), "sc_steel", inflate=0.05)
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "sc_ember", inflate=0.05, tags={"base": 3.4})
    g.cube(B, "sash_tail", (2.5, 6.5, -3.6), (1, 4, 1), "sc_ember", tags={"base": 3.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sc_soot", inflate=0.45, tags={"base": 2.8})
    pair(g, RA, LA, "wrist", (-8.5, 12, -2.5), (5, 2, 5), "sc_brass", inflate=0.05)
    # 煤脚絆：すねの灼鋼の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "sc_soot", inflate=0.45, tags={"base": 2.8})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "sc_steel", tags={"veins": True})
    # 足袋：煤色と、灼鋼の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "sc_soot", inflate=0.6, tags={"toe_split": True, "base": 2.5})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "sc_steel", inflate=0.05)
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：赤橙の鉢巻・額の真鍮の板・うしろに垂れる二本の端
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "sc_ember", inflate=1.05, tags={"base": 3.4})
    g.cube(H, "plate", (-2, 27.6, -5.6), (4, 2, 1), "sc_brass", inflate=0.05, tags={"studs": True})
    g.cube(H, "plate_mark", (-0.5, 28.1, -5.9), (1, 1, 1), "sc_obsidian", inflate=-0.1)
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 21.5, 4.7), (1, 6, 1), "sc_ember", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 27.5, 5.0),
               tags={"base": 3.6})
    # 道着：赤橙の道着（煤色の打ち合わせ）・煤色の帯・黒曜石の数珠（V の字）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "sc_ember", inflate=0.6, tags={"lapel": "sc_soot", "base": 3.4})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "sc_soot", inflate=-0.2, tags={"base": 2.6})
    for k, (x, y) in enumerate(((-3.0, 22.4), (-2.3, 21.1), (-1.3, 20.0), (0.0, 19.4), (1.3, 20.0), (2.3, 21.1), (3.0, 22.4))):
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.3), (1, 1, 1), "sc_obsidian" if k != 3 else "sc_brass",
               inflate=0.14 if k == 3 else 0.04, tags={"base": 3.2})
    g.cube(B, "knot", (-1.5, 10.6, -4.2), (3, 2, 1), "sc_soot", inflate=0.05, tags={"base": 2.8})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, -4.1), (1, 4, 1), "sc_soot", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, -3.6),
               tags={"base": 2.6})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "sc_ember", inflate=0.45, tags={"base": 3.4})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "sc_soot", inflate=0.4, tags={"wrap": True})
    # 前腕の真鍮の当て（黒曜石の鋲）
    pair(g, RA, LA, "bracer", (-8.5, 12.6, -2.5), (5, 3, 5), "sc_brass", inflate=0.05, tags={"studs": True})
    pair(g, RA, LA, "bracer_stud", (-7.0, 13.6, -3.25), (2, 1, 1), "sc_obsidian", inflate=0.05)
    # 袴：煤色の袴（ひだ）と、すその赤橙の帯
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "sc_soot", inflate=0.8, tags={"pleats": True, "base": 2.9})
    pair(g, RL, LL, "hem", (-4.6, 2, -2.7), (5, 1, 5), "sc_ember", inflate=0.2, tags={"base": 3.6})
    # 草鞋：灼鋼の底と、真鍮の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "sc_steel", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "sc_brass")
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "sc_ember", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "灼鋼の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "黒曜石の面頬と、頭の上の真鍮の稜線\nと、前へ反った飾り。\n黒曜石の板を重ねた肩当てと、\n胸の青い回路の円の紋。"},
    "wizard": {"build": build_wizard, "title": "灼鋼の炉衣（ウィザード）",
               "pieces": (("炉帽", "head", PREFIX + "_wizard_hat"), ("炉衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "つばの広い煤色の帽子と、\n帯にかけた坑夫の遮光眼鏡。\n真鍮の歯車の留め具と青い回路の刺繍、\n赤橙の襟と袖口とすそ。"},
    "healer": {"build": build_healer, "title": "灼鋼の白衣（ヒーラー）",
               "pieces": (("灯頭巾", "head", PREFIX + "_healer_hood"), ("白衣", "chest", PREFIX + "_healer_robe"),
                          ("白裾", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾の額の、坑夫の灯\n（真鍮の枠）。\n真鍮のふちどりの白い法衣と、\n腰に下げた小さな坑夫の灯。"},
    "archer": {"build": build_archer, "title": "灼鋼の鱗装束（アーチャー）",
               "pieces": (("翼頭巾", "head", PREFIX + "_archer_cap"), ("鱗胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("鱗脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "火喰いコウモリの翼の形の耳当てを\n下げた煤色の頭巾。\n溶岩トカゲの鱗の胴着と真鍮の帯、\n赤橙の羽根の矢。"},
    "rogue": {"build": build_rogue, "title": "灼鋼の煤装束（ローグ）",
              "pieces": (("煤除け面", "head", PREFIX + "_rogue_mask"), ("煤装束", "chest", PREFIX + "_rogue_garb"),
                         ("煤脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "口もとを覆う坑夫の煤除けの面\n（黒曜石の板と真鍮の濾し筒）。\n胸を交差する真鍮の帯と、\n赤橙の帯。"},
    "monk": {"build": build_monk, "title": "灼鋼の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額の真鍮の板の赤橙の鉢巻と、\nうしろに垂れる二本の端。\n赤橙の道着と黒曜石の数珠・帯の結び目、\n前腕の真鍮の当てと煤色の袴。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

def build_shield():
    """灼鋼の盾：上が広く下がとがる。灼鋼の板に、左右の黒曜石の板・真鍮のふちと十字の帯・まん中の溶岩の核。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((5.5, 7.5, 5.2), (3.0, 5.5, 5.8), (0.0, 3.0, 6.0), (-3.0, 0.0, 5.4), (-5.5, -3.0, 4.2), (-7.0, -5.5, 2.8),
            (-8.2, -7.0, 1.4))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "sc_steel", tags={"veins": True, "base": 3.4})
        m.box(f"rim_l_{k}", (-half - 0.45, y0, 0.9), (-half, y1, 2.9), "sc_brass")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.45, y1, 2.9), "sc_brass")
    m.box("rim_top", (-5.65, 7.5, 0.9), (5.65, 8.0, 2.9), "sc_brass")
    m.box("rim_bottom", (-1.85, -8.6, 0.9), (1.85, -8.2, 2.9), "sc_brass")
    # 左右の黒曜石の板（上の半分）
    m.box("plate_l", (-5.0, 1.5, 2.75), (-1.2, 7.0, 3.15), "sc_obsidian", tags={"base": 2.6})
    m.box("plate_r", (1.2, 1.5, 2.75), (5.0, 7.0, 3.15), "sc_obsidian", tags={"base": 2.6})
    m.box("plate_ll", (-4.2, -4.5, 2.75), (-1.2, 0.0, 3.15), "sc_obsidian", tags={"base": 2.4})
    m.box("plate_lr", (1.2, -4.5, 2.75), (4.2, 0.0, 3.15), "sc_obsidian", tags={"base": 2.4})
    # 真鍮の十字の帯と、まん中の溶岩の核
    m.box("band_v", (-0.6, -8.0, 2.75), (0.6, 7.5, 3.25), "sc_brass", tags={"studs": True})
    m.box("band_h", (-5.6, 0.5, 2.75), (5.6, 1.5, 3.25), "sc_brass")
    m.box("core_rim", (-1.6, -0.6, 3.1), (1.6, 2.6, 3.5), "sc_brass")
    m.box("core", (-1.1, -0.1, 3.3), (1.1, 2.1, 3.8), "sc_core")
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "sc_soot")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "sc_soot")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "sc_ember", tags={"wrap": True})
    return m


def export_shield(repo, painter_cls):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(painter_cls(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "灼鋼の盾（ナイト）", "rarity": "コモン（工房で作る）・Lv44",
            "note": "上が広く下がとがる灼鋼の盾\n左右の黒曜石の板・真鍮の十字の帯・溶岩の核", "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("灼鋼・熱の筋・真鍮", [RAMPS["sc_steel"][i] for i in (2, 4, 6)] + [RAMPS["sc_heat"][4], RAMPS["sc_brass"][3],
                                                                         RAMPS["sc_brass"][5]]),
        ("黒曜石・青い回路・溶岩の核", [RAMPS["sc_obsidian"][2], RAMPS["sc_obsidian"][5], RAMPS["sc_circuit"][3],
                                RAMPS["sc_circuit"][5], HEAT_GLOW[2], HEAT_GLOW[4]]),
        ("煤・赤橙・白・鱗・翼膜", [RAMPS["sc_soot"][3], RAMPS["sc_ember"][4], RAMPS["sc_white"][4], RAMPS["sc_obsidian"][4],
                             RAMPS["sc_wing"][4], RAMPS["sc_parch"][4]]),
    ]


def main():
    import scorch_steel_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_scorch_steel"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "灼鋼シリーズ（11階の工房の装備）／ 12月1日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, ScorchArmorPainter, PREFIX, title, "コモン", 44, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS) + [RARE],
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    rare = [rows.pop()]
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv44"
    rows.append(export_shield(repo, ScorchWeaponPainter))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "灼鋼シリーズの武器と盾（11階）",
                   "コモン（工房で作る）・Lv44｜12月1日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）",
                   rows, palette=palette())
    rare[0]["rarity"] = "エピック（11階のボスのレア・4%）・Lv48"
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f11_sheet.png"), "11階のボスのレア（掘削の拳）",
                   "エピック・Lv48・モンク｜12月1日【補完】：拳の先で回る掘削の刃・光る青い回路・防御の30%を無視",
                   rare, palette=palette())
    print("ok")


if __name__ == "__main__":
    if "--solve" in sys.argv:
        print(solve_grimoire())
    else:
        main()
