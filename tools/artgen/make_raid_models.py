"""街の襲撃の敵「ロストの軍勢」のモデル（GeckoLib）・アニメーション・絵を作る（11月30日【提案】）。

  python3 tools/artgen/make_raid_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 15章「街の襲撃イベント：ロストの軍勢がコネリアを襲う」。白い霧が、昔のものの形を取った軍勢。どの姿も顔は白く抜け、
体のふちは霧にほどけている。胸や背の「ほつれ」（切れた糸の端）が、淡い水色に光る。作るもの（ファイルの名前は敵のIDと同じ）:
  lost_soldier   白抜けの兵：霧の体に、ひびの入った灰色の胸当てと右の肩当て、ぼろの外套とすそ。鈍い白の剣。半分欠けた兜の中の顔は白い空白
  lamp_snuffer   灯消し：灰色のフードの小さな影。灰色の蛾の羽。長い柄の先に、釣り鐘の形の火消しの笠（黒ずんだ青銅）
  pillar_gnawer  柱かじり：白い石のような霧の体の、背の低い大きな獣。幅の広いあごと白い歯。背に灰色の板のかけらと白い房
  mist_archer    霧の射手：やせた霧の体に、ぼろのフードとローブ。白い霧の弓（弦は淡く光る）と、背の矢筒
  lost_herald    白い角笛の旗手：背の高い白い騎士の形の霧。灰色の板金に銀の縁、白い外套。左手に白い旗（名のない丸い紋）、
                 右手に骨のような白い角笛。兜の頂に白い房
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_castle_models import CASTLE, CastleGeo, CastlePainter  # noqa: E402
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

RAID = {
    # 霧の体（淡い灰白。半透明）
    "mist_body": ramp("#7A8494", "#929CAC", "#AAB3C2", "#C0C8D4", "#D4DAE3", "#E6EAF0", "#F6F8FB"),
    # ひびの入った灰色の板金
    "ash_plate": ramp("#3E424C", "#525762", "#686E79", "#7F8590", "#979CA6", "#B0B4BC", "#CACDD3"),
    # ぼろの布（濃い灰）
    "rag": ramp("#1E2026", "#2A2D35", "#373B45", "#464B56", "#575D69", "#6B717E", "#828895"),
    # 白い布（旗手の外套と旗）
    "banner_cloth": ramp("#9EA4AE", "#B1B6BF", "#C3C7CE", "#D3D6DC", "#E1E3E8", "#EDEFF2", "#F9FAFB"),
    # 骨の白（角笛・弓・歯）
    "bone_white": ramp("#8E8676", "#A69E8C", "#BDB5A2", "#D0C9B7", "#E0DACA", "#EDE8DC", "#F8F6F0"),
    # 鈍い白の刃
    "dull_blade": ramp("#6E747E", "#868C96", "#9EA4AD", "#B5BAC2", "#C9CDD3", "#DCDFE3", "#EEF0F2"),
    # 黒ずんだ青銅（火消しの笠）
    "snuffer_brass": ramp("#1E1A14", "#2C261C", "#3C3426", "#4F4532", "#645840", "#7C6E52", "#968766"),
    # 蛾の羽（灰色。脈が濃い）
    "moth_wing": ramp("#3A3E46", "#4C515B", "#606670", "#767C86", "#8C929B", "#A4A9B1", "#BEC2C8"),
    # 白い石のような霧（柱かじりの体）
    "mist_stone": ramp("#5C626C", "#727883", "#8A909A", "#A2A7B0", "#B9BDC4", "#CED1D7", "#E3E5E9"),
    # 光る：ほつれ（淡い水色）
    "glow_fray": ramp("#4E8EA8", "#68A8C0", "#86C2D6", "#A6D8E6", "#C6EAF2", "#E4F6FA", "#FFFFFF"),
}
for _k, _v in RAID.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class RaidGeo(CastleGeo):
    pass


class RaidPainter(CastlePainter):
    def ramp(self, name):
        return RAID.get(name) or super().ramp(name)

    def paint_mist_body(self, c):
        """霧の体：上から下へ流れる淡い筋。ふち（tags hem）は、ほどけて抜ける"""
        strand = hsh(int(np.floor(c.p[0] * 1.5 + c.p[2] * 0.7)), int(np.floor(c.p[1] / 2.5)), 901)
        tone = 4.2 + (strand - 0.5) * 1.0 + self.bevel(c, up=0.8, down=1.0)
        if self.blob(c, 2.2, 902) < 0.16:
            tone += 1.0   # 濃い霧の明るいところ
        if c.el.tags.get("hem") and c.edge_dist().get("bottom", 9) <= 1 and (c.i + int(hsh(c.i, 903) * 3)) % 3 != 1:
            return None
        rgb = pick(RAID["mist_body"], tone)
        return (*rgb[:3], 205)

    def paint_ash_plate(self, c):
        """ひびの入った灰色の板金：板の重なり、ひび、白く抜けた所（ロスト）"""
        tone = self.std(c, "ash_plate", base=3.8, noise=0.25, blob=0.3, up=1.3, down=1.0)
        if c.el.tags.get("bands") and abs(float(c.n[1])) < 0.6 and c.j % 4 == 0:
            tone -= 0.8
        crack = hsh(int(np.floor((c.p[0] + c.p[1]) * 0.8)), int(np.floor(c.p[2] - c.p[1] * 0.5)), 904)
        if crack < 0.07:
            tone -= 1.6   # ひび
        if self.blob(c, 1.6, 905 + self.eid(c)) < 0.1:
            return pick(RAMPS["glow_lost"], 5.0 + (self.tex(c, 906) - 0.5))   # 白く抜けた所
        return pick(RAID["ash_plate"], tone)

    def paint_rag(self, c):
        """ぼろの布：縦のひだ、ところどころの穴、すそはちぎれる"""
        tone = self.std(c, "rag", base=3.6, noise=0.3, blob=0.3, up=1.0, down=1.0)
        if abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(np.floor(along + 0.5)) % 3 == 0:
                tone -= 0.6
        if c.el.tags.get("hem") and c.edge_dist().get("bottom", 9) <= 1 and (c.i * 7 + int(hsh(c.i, 907) * 5)) % 4 == 0:
            return None
        if c.el.tags.get("holes") and hsh(c.i // 2, c.j // 2, 908 + self.eid(c)) < 0.06:
            return None
        rgb = pick(RAID["rag"], tone)
        return (*rgb[:3], 235)

    def paint_banner_cloth(self, c):
        """白い布：ひだ・すそのちぎれ・名のない丸い紋（tags emblem）"""
        tone = self.std(c, "banner_cloth", base=4.4, noise=0.25, blob=0.25, up=0.9, down=1.0)
        if abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(np.floor(along * 0.7 + 0.5)) % 3 == 0:
                tone -= 0.5
        if c.el.tags.get("emblem") and abs(float(c.n[2])) > 0.6:
            u = (c.i + 0.5) / c.W - 0.5
            v = (c.j + 0.5) / c.H - 0.42
            r = (u * u + v * v) ** 0.5
            if 0.2 < r < 0.27:
                return pick(RAID["ash_plate"], 3.2)   # 名のない紋（ただの輪）
        if c.el.tags.get("hem") and c.edge_dist().get("bottom", 9) <= 2 and (c.i * 5 + int(hsh(c.i, 909) * 7)) % 4 == 0:
            return None
        rgb = pick(RAID["banner_cloth"], tone)
        return (*rgb[:3], 235)

    def paint_bone_white(self, c):
        tone = self.std(c, "bone_white", base=4.2, noise=0.2, blob=0.2, up=1.0, down=1.0)
        if c.el.tags.get("rings") and c.j % 3 == 0:
            tone -= 0.6
        return pick(RAID["bone_white"], tone)

    def paint_dull_blade(self, c):
        tone = self.std(c, "dull_blade", base=4.0, noise=0.15, blob=0.2, up=1.4, down=1.0)
        if c.edge_dist().get("left", 9) == 0 and hsh(c.j, 910) < 0.3:
            return None   # 刃こぼれ
        return pick(RAID["dull_blade"], tone)

    def paint_snuffer_brass(self, c):
        tone = self.std(c, "snuffer_brass", base=3.4, noise=0.25, blob=0.35, up=1.4, down=1.0)
        if self.blob(c, 1.2, 911) < 0.15:
            tone -= 0.9   # すす
        return pick(RAID["snuffer_brass"], tone)

    def paint_moth_wing(self, c):
        """蛾の羽：脈（濃い線）と、ふちの半透明。先（体から遠い側）の角を落として、先へ細くする"""
        side = c.el.tags.get("wing")
        if side and c.face.d in ("north", "south"):
            u = (c.i + 0.5) / c.W
            if (side == "r") == (c.face.d == "north"):
                u = 1.0 - u    # 体から遠いほど u が小さい → 1 に近いほど体のそば
            far = 1.0 - u
            v = (c.j + 0.5) / c.H
            if c.el.tags.get("hind"):
                if far > 0.55 and v < (far - 0.55) * 1.8:
                    return None
            elif far > 0.5 and (1.0 - v) < (far - 0.5) * 1.6:
                return None
        tone = 4.0 + (self.tex(c, 912) - 0.5) * 0.6
        if c.i % 4 == 0 or (c.j + c.i // 3) % 5 == 0:
            tone -= 1.4
        if self.blob(c, 1.5, 913) < 0.12:
            tone += 1.0   # まだらの白
        d = c.edge_dist()
        edge = min(d.values()) if d else 9
        rgb = pick(RAID["moth_wing"], tone)
        return (*rgb[:3], 160 if edge == 0 else 220)

    def paint_mist_stone(self, c):
        """白い石のような霧：大きなひびと、苔のような霧のまだら"""
        tone = self.std(c, "mist_stone", base=4.0, noise=0.3, blob=0.45, up=1.2, down=1.2)
        crack = hsh(int(np.floor((c.p[0] - c.p[2]) * 0.6)), int(np.floor(c.p[1] * 0.7 + c.p[2] * 0.3)), 914)
        if crack < 0.08:
            tone -= 1.7
        if c.n[1] > 0.6 and self.blob(c, 2.0, 915) < 0.25:
            tone += 1.0
        return pick(RAID["mist_stone"], tone)

    def paint_glow_fray(self, c):
        return self.paint_glow(c, "glow_fray", base=4.4)


# ================================================================ 人の形（霧の体）

def mist_humanoid(g, s=1.0, slim=False):
    """霧の体の人の形：脚 → 胴 → 腕 → 頭（骨だけと霧の芯）。肩の高さは 24 × s"""
    w = 0.85 if slim else 1.0
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.0 * s, 12 * s, 0), parent="root")
    g.bone("leg_left", (2.0 * s, 12 * s, 0), parent="root")
    g.bone("body", (0, 12 * s, 0), parent="root")
    g.bone("cloak", (0, 24 * s, 2.0 * s), parent="body")
    g.bone("head", (0, 24 * s, 0), parent="body")
    g.bone("arm_right", (-5.5 * s * w, 22 * s, 0), parent="body")
    g.bone("arm_left", (5.5 * s * w, 22 * s, 0), parent="body")
    g.bone("fray", (0, 18 * s, -3 * s), parent="body")
    lw = 4 * w
    for name, x in (("leg_right", -2.0), ("leg_left", 2.0)):
        g.cube(name, name, ((x * w - lw / 2) * s, 1 * s, -lw / 2 * s), (lw * s, 11 * s, lw * s), "mist_body")
    g.cube("body", "torso", (-4 * w * s, 12 * s, -2.5 * w * s), (8 * w * s, 12 * s, 5 * w * s), "mist_body")
    for side, x0 in (("right", -5.5 * w - 2), ("left", 5.5 * w - 2)):
        g.cube("arm_" + side, "arm_" + side, (x0 * s, 12 * s, -2 * w * s), (4 * w * s, 10 * s, 4 * w * s), "mist_body")


# ================================================================ 白抜けの兵

def build_lost_soldier():
    g = RaidGeo("lost_soldier", 128, 128)
    mist_humanoid(g)
    g.bone("sword", (-5.5, 13, -1), parent="arm_right")
    for name, x in (("leg_right", -2.0), ("leg_left", 2.0)):
        g.cube(name, name + "_boot", (x - 2.3, 0, -2.6), (4.6, 3, 5), "ash_plate")
    # ひびの入った胸当てと、右だけの肩当て
    g.cube("body", "breastplate", (-4.3, 16, -2.8), (8.6, 8, 5.6), "ash_plate", tags={"bands": True})
    g.cube("body", "belt", (-4.3, 15, -2.8), (8.6, 1, 5.6), "leather_dark")
    g.cube("body", "skirt", (-4.5, 9, -3), (9, 6, 6), "rag", tags={"hem": True, "holes": True})
    g.cube("body", "pauldron_r", (-7.2, 21, -3), (4.4, 3, 6), "ash_plate")
    g.cube("cloak", "cloak", (-4.5, 5, 2.6), (9, 19, 1), "rag", tags={"hem": True, "holes": True})
    g.cube("arm_right", "gauntlet_r", (-7.8, 12, -2.2), (4.4, 4, 4.4), "ash_plate")
    # 半分欠けた兜と、白い空白の顔
    g.cube("head", "head_core", (-3.5, 24, -3.5), (7, 7, 7), "mist_body")
    g.cube("head", "helm", (-4, 28, -4), (8, 4, 8), "ash_plate")
    g.cube("head", "cheek_r", (-4.2, 24.5, -4.2), (1.5, 4, 6), "ash_plate")
    g.cube("head", "face", (-2.6, 25, -3.65), (5.2, 4, 0), "blank_face")
    # 鈍い白の剣（手から前へ）
    g.cube("sword", "grip", (-6.0, 10.5, -3.0), (1, 1.4, 3), "leather_dark")
    g.cube("sword", "guard", (-6.6, 9.8, -4.0), (2.2, 2.8, 1), "silver")
    g.cube("sword", "blade", (-6.0, 10.2, -16.0), (1, 2, 12), "dull_blade")
    g.cube("sword", "tip", (-6.0, 10.7, -17.0), (1, 1, 1), "dull_blade")
    # 胸のほつれ（切れた糸の端が、淡く光る）
    g.cube("fray", "fray_a", (-1.5, 19, -2.95), (3, 0.6, 0), "glow_fray", glow=True)
    g.cube("fray", "fray_b", (0.2, 17, -2.95), (0.6, 3, 0), "glow_fray", glow=True)
    return g


def soldier_walk():
    return {
        "leg_right": {"rotation": {0: [22, 0, 0], 0.55: [-22, 0, 0], 1.1: [22, 0, 0]}},
        "leg_left": {"rotation": {0: [-22, 0, 0], 0.55: [22, 0, 0], 1.1: [-22, 0, 0]}},
        "arm_right": {"rotation": {0: [-20, 0, 0], 0.55: [-8, 0, 0], 1.1: [-20, 0, 0]}},
        "arm_left": {"rotation": {0: [18, 0, -6], 0.55: [-18, 0, -6], 1.1: [18, 0, -6]}},
        "cloak": {"rotation": {0: [12, 0, 0], 0.55: [6, 0, 0], 1.1: [12, 0, 0]}},
        "body": {"rotation": {0: [6, 0, 0], 1.1: [6, 0, 0]}},
    }


def lost_soldier_anims():
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.4, 0], 3.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-18, 0, 0], 1.5: [-14, 0, 0], 3.0: [-18, 0, 0]}},
            "head": {"rotation": {0: [6, 0, 0], 1.5: [8, 6, 0], 3.0: [6, 0, 0]}},
            "cloak": {"rotation": {0: [6, 0, 0], 1.5: [10, 0, 0], 3.0: [6, 0, 0]}},
        }),
        "walk": loop(1.1, soldier_walk()),
        # 斬る（予兆 0.8 秒：剣を振りかぶって、前を薙ぐ）。柱と大結晶を叩くのも同じ動き
        "attack": once(1.2, {
            "arm_right": {"rotation": {0: [-18, 0, 0], 0.7: [-150, 30, 0], 0.85: [-40, -40, 0], 1.2: [-18, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.7: [0, 25, 0], 0.85: [6, -25, 0], 1.2: [0, 0, 0]}},
        }),
        # 霧にほどけて消える
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 0.5: [-10, 0, 0], 1.2: [30, 0, 0]},
                     "scale": {0: [1, 1, 1], 0.6: [1, 1, 1], 1.5: [0.1, 1.3, 0.1]}, "position": {0: [0, 0, 0], 1.5: [0, 3, 0]}},
            "leg_right": {"scale": {0: [1, 1, 1], 1.2: [0.1, 0.4, 0.1]}},
            "leg_left": {"scale": {0: [1, 1, 1], 1.2: [0.1, 0.4, 0.1]}},
        }, hold=True),
    }
    return {"animation.lost_soldier." + k: v for k, v in t.items()}


# ================================================================ 灯消し

def build_lamp_snuffer():
    g = RaidGeo("lamp_snuffer", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 6, 0), parent="root")
    g.bone("head", (0, 11, 0), parent="body")
    g.bone("wing_right", (-2.5, 10, 1.5), parent="body")
    g.bone("wing_left", (2.5, 10, 1.5), parent="body")
    g.bone("pole", (-2, 8, -2), parent="body")
    g.bone("cup", (-2, 8, -14), parent="pole")
    g.bone("legs", (0, 5, 0), parent="body")
    # 体（フードの外套）と、ぶらさがる小さな脚
    g.cube("body", "cloak", (-3, 4, -2.5), (6, 7, 5), "rag", tags={"hem": True})
    g.cube("legs", "leg_r", (-1.8, 2, -0.6), (1.2, 3, 1.2), "mist_body")
    g.cube("legs", "leg_l", (0.6, 2, -0.6), (1.2, 3, 1.2), "mist_body")
    # フードと、白い空白の顔
    g.cube("head", "hood_top", (-3, 13.5, -3), (6, 1.5, 6), "rag")
    g.cube("head", "hood_back", (-3, 10, 2), (6, 4, 1), "rag")
    g.cube("head", "hood_r", (-3, 10, -3), (1, 4, 5), "rag")
    g.cube("head", "hood_l", (2, 10, -3), (1, 4, 5), "rag")
    g.cube("head", "hood_brim", (-3.2, 13, -3.6), (6.4, 1, 1.2), "rag")
    g.cube("head", "hood_tip", (-1, 15, -0.5), (2, 2, 2), "rag", rot=(-22.5, 0, 0), pivot=(0, 15, 0.5))
    g.cube("head", "head_core", (-2, 10.2, -1.5), (4, 3.5, 3.5), "mist_body")
    g.cube("head", "face", (-1.5, 10.8, -1.55), (3, 2, 0), "blank_face")
    # 蛾の羽（前の大きな羽と、後ろの小さな羽。先へ細くなる）
    g.cube("wing_right", "wing_r", (-9.5, 8, 1.5), (7, 6, 0), "moth_wing", rot=(0, 22.5, 0), pivot=(-2.5, 10, 1.5),
           tags={"wing": "r"})
    g.cube("wing_right", "hind_r", (-7.5, 4.5, 2.0), (5, 4, 0), "moth_wing", rot=(0, 22.5, 0), pivot=(-2.5, 10, 1.5),
           tags={"wing": "r", "hind": True})
    g.cube("wing_left", "wing_l", (2.5, 8, 1.5), (7, 6, 0), "moth_wing", rot=(0, -22.5, 0), pivot=(2.5, 10, 1.5),
           tags={"wing": "l"})
    g.cube("wing_left", "hind_l", (2.5, 4.5, 2.0), (5, 4, 0), "moth_wing", rot=(0, -22.5, 0), pivot=(2.5, 10, 1.5),
           tags={"wing": "l", "hind": True})
    # 長い柄と、釣り鐘の形の火消しの笠
    g.cube("pole", "pole", (-2.4, 7.6, -14), (0.8, 0.8, 13), "walnut")
    g.cube("cup", "cup_top", (-2.75, 5.5, -14.75), (1.5, 2, 1.5), "snuffer_brass")
    g.cube("cup", "cup_bell", (-3.5, 3, -15.5), (3, 2.5, 3), "snuffer_brass")
    g.cube("cup", "cup_rim", (-3.75, 2.6, -15.75), (3.5, 0.5, 3.5), "snuffer_brass")
    return g


def lamp_snuffer_anims():
    flap = {
        "wing_right": {"rotation": {0: [0, 30, 0], 0.15: [0, -20, 0], 0.3: [0, 30, 0]}},
        "wing_left": {"rotation": {0: [0, -30, 0], 0.15: [0, 20, 0], 0.3: [0, -30, 0]}},
    }
    t = {
        "idle": loop(0.6, {
            "wing_right": {"rotation": {0: [0, 30, 0], 0.15: [0, -20, 0], 0.3: [0, 30, 0], 0.45: [0, -20, 0], 0.6: [0, 30, 0]}},
            "wing_left": {"rotation": {0: [0, -30, 0], 0.15: [0, 20, 0], 0.3: [0, -30, 0], 0.45: [0, 20, 0], 0.6: [0, -30, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.3: [0, 0.6, 0], 0.6: [0, 0, 0]}},
            "legs": {"rotation": {0: [10, 0, 0], 0.3: [20, 0, 0], 0.6: [10, 0, 0]}},
        }),
        "walk": loop(0.3, {**flap, "body": {"rotation": {0: [15, 0, 0], 0.3: [15, 0, 0]}}}),
        # 笠をかぶせる（柄を下へ倒して、灯の頭へ）
        "skill_snuff": once(3.0, {
            **{k: {"rotation": {0: v["rotation"][0], 1.5: v["rotation"][0.15], 3.0: v["rotation"][0]}} for k, v in flap.items()},
            "pole": {"rotation": {0: [0, 0, 0], 0.5: [-60, 0, 0], 2.6: [-60, 0, 0], 3.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [20, 0, 0], 2.6: [20, 0, 0], 3.0: [0, 0, 0]}},
        }),
        "attack": once(0.6, {"pole": {"rotation": {0: [0, 0, 0], 0.3: [-40, 0, 0], 0.6: [0, 0, 0]}}}),
        "death": once(1.2, {
            "body": {"scale": {0: [1, 1, 1], 1.0: [0.1, 0.1, 0.1]}, "rotation": {0: [0, 0, 0], 1.0: [0, 360, 0]}},
        }, hold=True),
    }
    return {"animation.lamp_snuffer." + k: v for k, v in t.items()}


# ================================================================ 柱かじり

def build_pillar_gnawer():
    g = RaidGeo("pillar_gnawer", 256, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 10, 0), parent="root")
    g.bone("head", (0, 12, -11), parent="body")
    g.bone("jaw", (0, 9, -12), parent="head")
    for name, x, z in (("leg_fr", -6, -7), ("leg_fl", 6, -7), ("leg_br", -6, 7), ("leg_bl", 6, 7)):
        g.bone(name, (x, 8, z), parent="root")
    g.bone("tail", (0, 12, 11), parent="body")
    # 胴（幅の広い低い体）と、肩のこぶ・背の板のかけらと白い房
    g.cube("body", "barrel", (-7, 6, -10), (14, 10, 21), "mist_stone")
    g.cube("body", "hump", (-8, 13, -11), (16, 5, 9), "mist_stone")
    for k, (z, h) in enumerate(((-8, 4), (-2, 5), (4, 3))):
        g.cube("body", "shard_%d" % k, (-1.5, 16 + (1 if k == 1 else 0), z), (3, h, 2.5), "ash_plate",
               rot=(0, 0, 22.5 if k % 2 == 0 else -22.5), pivot=(0, 16, z + 1))
        g.cube("body", "tuft_%d" % k, (-2.5, 16, z + 2.5), (5, 2, 2), "mist_body", tags={"hem": True})
    # 頭（大きな四角い頭）・白い空白の目・幅の広いあごと白い歯
    g.cube("head", "skull", (-6, 9, -21), (12, 7, 10), "mist_stone")
    g.cube("head", "brow", (-6.5, 15, -20), (13, 2, 6), "ash_plate")
    g.cube("head", "eye_r", (-6.05, 12.5, -20), (0, 2, 4), "blank_face")
    g.cube("head", "eye_l", (6.05, 12.5, -20), (0, 2, 4), "blank_face")
    g.cube("body", "fray_r", (-7.05, 9, -6), (0, 1, 12), "glow_fray", glow=True)
    g.cube("body", "fray_l", (7.05, 11, -4), (0, 1, 9), "glow_fray", glow=True)
    g.cube("body", "fray_top", (-0.5, 18.05, -10), (1, 0, 6), "glow_fray", glow=True)
    for k in range(6):
        x = -5 + k * 2
        g.cube("head", "tooth_top_%d" % k, (x, 7.5, -20.6), (1, 1.5, 1), "bone_white")
    g.cube("jaw", "jaw", (-5.5, 5, -21), (11, 4, 9), "mist_stone")
    for k in range(5):
        x = -4 + k * 2
        g.cube("jaw", "tooth_bottom_%d" % k, (x, 9, -20.6), (1, 1.5, 1), "bone_white")
    # 太い脚と白い爪
    for name, x, z in (("leg_fr", -6, -7), ("leg_fl", 6, -7), ("leg_br", -6, 7), ("leg_bl", 6, 7)):
        g.cube(name, name, (x - 2.5, 1, z - 2.5), (5, 8, 5), "mist_stone")
        g.cube(name, name + "_claw", (x - 2.5, 0, z - 3.5), (5, 1.5, 2), "bone_white")
    g.cube("tail", "tail", (-2, 9, 10), (4, 4, 7), "mist_stone", rot=(-22.5, 0, 0), pivot=(0, 12, 11))
    return g


def gnawer_walk():
    return {
        "leg_fr": {"rotation": {0: [18, 0, 0], 0.7: [-18, 0, 0], 1.4: [18, 0, 0]}},
        "leg_bl": {"rotation": {0: [18, 0, 0], 0.7: [-18, 0, 0], 1.4: [18, 0, 0]}},
        "leg_fl": {"rotation": {0: [-18, 0, 0], 0.7: [18, 0, 0], 1.4: [-18, 0, 0]}},
        "leg_br": {"rotation": {0: [-18, 0, 0], 0.7: [18, 0, 0], 1.4: [-18, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 2], 0.7: [0, 0, -2], 1.4: [0, 0, 2]}},
        "head": {"rotation": {0: [4, 0, 0], 0.7: [8, 0, 0], 1.4: [4, 0, 0]}},
    }


def pillar_gnawer_anims():
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.4, 0], 3.0: [0, 0, 0]}},
            "jaw": {"rotation": {0: [4, 0, 0], 1.5: [10, 0, 0], 3.0: [4, 0, 0]}},
            "tail": {"rotation": {0: [0, -10, 0], 1.5: [0, 10, 0], 3.0: [0, -10, 0]}},
        }),
        "walk": loop(1.4, gnawer_walk()),
        # かじる（柱にかじりつく）
        "attack": once(1.2, {
            "head": {"rotation": {0: [0, 0, 0], 0.4: [-15, 0, 0], 0.6: [20, 0, 0], 1.2: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.4: [35, 0, 0], 0.6: [0, 0, 0], 1.2: [0, 0, 0]}},
        }),
        # 大かじりの溜め（あごを大きく開き、頭を引く。2.5 秒）
        "skill_charge": once(2.5, {
            "head": {"rotation": {0: [0, 0, 0], 0.5: [-30, 0, 0], 2.5: [-30, 0, 0]},
                     "position": {0: [0, 0, 0], 0.5: [0, 1, 2], 2.5: [0, 1, 2]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.5: [55, 0, 0], 2.5: [55, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [-6, 0, 0], 1.5: [-6, 0, 3], 2.0: [-6, 0, -3], 2.5: [-6, 0, 0]}},
        }),
        # 大かじり（閉じる）
        "skill_bite": once(0.8, {
            "head": {"rotation": {0: [-30, 0, 0], 0.15: [25, 0, 0], 0.8: [0, 0, 0]},
                     "position": {0: [0, 1, 2], 0.15: [0, -1, -3], 0.8: [0, 0, 0]}},
            "jaw": {"rotation": {0: [55, 0, 0], 0.15: [0, 0, 0]}},
        }),
        # 体を振って払う（予兆 1.0 秒）
        "skill_swipe": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [0, 25, 0], 1.0: [0, -35, 0], 1.4: [0, 0, 0]}},
            "tail": {"rotation": {0: [0, 0, 0], 0.8: [0, -30, 0], 1.0: [0, 40, 0], 1.4: [0, 0, 0]}},
        }),
        # よろける（4 秒）
        "skill_stagger": once(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.3: [0, 0, 12], 0.8: [0, 0, -10], 1.4: [0, 0, 8], 2.2: [0, 0, -6], 4.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.3: [0, -2, 0], 3.6: [0, -2, 0], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.3: [25, 0, 0], 3.6: [25, 0, 0], 4.0: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.3: [20, 0, 0], 3.6: [20, 0, 0], 4.0: [0, 0, 0]}},
        }),
        "death": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 70]}, "position": {0: [0, 0, 0], 1.0: [0, -4, 0]},
                     "scale": {0: [1, 1, 1], 1.0: [1, 1, 1], 1.9: [0.2, 0.2, 0.2]}},
        }, hold=True),
    }
    return {"animation.pillar_gnawer." + k: v for k, v in t.items()}


# ================================================================ 霧の射手

def build_mist_archer():
    g = RaidGeo("mist_archer", 128, 128)
    mist_humanoid(g, slim=True)
    g.bone("bow", (5.0, 13, -1), parent="arm_left")
    g.bone("quiver", (0, 20, 2.5), parent="body")
    # ぼろのローブ（長いすそ）とフード
    g.cube("body", "robe", (-3.8, 6, -2.6), (7.6, 18, 5.2), "rag", tags={"hem": True, "holes": True}, inflate=0.2)
    g.cube("head", "head_core", (-2.8, 24, -2.4), (5.6, 6.5, 5.6), "mist_body")
    g.cube("head", "hood_top", (-3.6, 30.5, -3.6), (7.2, 2, 7.2), "rag")
    g.cube("head", "hood_back", (-3.6, 24.5, 2.6), (7.2, 6, 1), "rag")
    g.cube("head", "hood_r", (-3.6, 24.5, -3.6), (1, 6, 6.2), "rag")
    g.cube("head", "hood_l", (2.6, 24.5, -3.6), (1, 6, 6.2), "rag")
    g.cube("head", "hood_peak", (-1.5, 31.5, -1), (3, 2, 4), "rag", rot=(22.5, 0, 0), pivot=(0, 31.5, 1))
    g.cube("head", "face", (-1.8, 25.5, -2.45), (3.6, 3, 0), "blank_face")
    # 白い霧の弓（にぎり・上下の腕・はず）と、淡く光る弦
    g.cube("bow", "grip", (5.0, 9, -2.0), (1, 4, 1), "leather_dark")
    g.cube("bow", "limb_up", (5.0, 12.8, -2.0), (1, 7, 1), "bone_white", rot=(22.5, 0, 0), pivot=(5.5, 13, -1.5), tags={"rings": True})
    g.cube("bow", "limb_down", (5.0, 2.2, -2.0), (1, 7, 1), "bone_white", rot=(-22.5, 0, 0), pivot=(5.5, 9, -1.5), tags={"rings": True})
    g.cube("bow", "string", (5.4, 2.8, 0.3), (0.2, 16.4, 0.2), "glow_fray", glow=True)
    # 背の矢筒と、霧の矢羽
    g.cube("quiver", "quiver", (-1.5, 14, 2.6), (3, 9, 3), "leather_dark", rot=(0, 0, -22.5), pivot=(0, 20, 4))
    g.cube("quiver", "fletch", (-1, 23, 3.1), (2, 3, 2), "mist_body", rot=(0, 0, -22.5), pivot=(0, 20, 4))
    g.cube("fray", "fray", (-0.3, 16, -2.85), (0.6, 4, 0), "glow_fray", glow=True)
    return g


def mist_archer_anims():
    hold_bow = {"arm_left": {"rotation": {0: [-25, 0, -8]}}}
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.5, 0], 3.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [-25, 0, -8], 3.0: [-25, 0, -8]}},
            "head": {"rotation": {0: [4, 0, 0], 1.5: [4, -10, 0], 3.0: [4, 0, 0]}},
        }),
        "walk": loop(1.2, {
            "leg_right": {"rotation": {0: [18, 0, 0], 0.6: [-18, 0, 0], 1.2: [18, 0, 0]}},
            "leg_left": {"rotation": {0: [-18, 0, 0], 0.6: [18, 0, 0], 1.2: [-18, 0, 0]}},
            "arm_right": {"rotation": {0: [-15, 0, 0], 0.6: [15, 0, 0], 1.2: [-15, 0, 0]}},
            **hold_bow,
        }),
        # 射る（予兆 1.0 秒：弓を前に構え、弦を引いて、放つ）
        "skill_shot": once(1.4, {
            "arm_left": {"rotation": {0: [-25, 0, -8], 0.3: [-90, 0, 0], 1.1: [-90, 0, 0], 1.4: [-25, 0, -8]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.3: [-90, -20, 0], 0.95: [-90, -40, 0], 1.05: [-80, 10, 0], 1.4: [0, 0, 0]},
                          "position": {0: [0, 0, 0], 0.95: [0, 0, 3], 1.05: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.3: [0, 30, 0], 1.1: [0, 30, 0], 1.4: [0, 0, 0]}},
        }),
        "attack": once(1.0, {"arm_left": {"rotation": {0: [-25, 0, -8], 0.5: [-90, 0, 0], 1.0: [-25, 0, -8]}}}),
        "death": once(1.6, {
            "body": {"scale": {0: [1, 1, 1], 0.6: [1, 1, 1], 1.5: [0.1, 1.3, 0.1]}, "position": {0: [0, 0, 0], 1.5: [0, 3, 0]},
                     "rotation": {0: [0, 0, 0], 1.2: [-20, 0, 0]}},
        }, hold=True),
    }
    return {"animation.mist_archer." + k: v for k, v in t.items()}


# ================================================================ 白い角笛の旗手

def build_lost_herald():
    g = RaidGeo("lost_herald", 256, 128)
    mist_humanoid(g)
    g.bone("pole", (5.5, 13, -1), parent="arm_left")
    g.bone("banner", (5.5, 38, -1), parent="pole")
    g.bone("horn", (-5.5, 13, -1), parent="arm_right")
    g.bone("crest", (0, 33, 0), parent="head")
    # 灰色の板金と銀の縁（騎士）
    for name, x in (("leg_right", -2.0), ("leg_left", 2.0)):
        g.cube(name, name + "_greave", (x - 2.3, 1, -2.4), (4.6, 9, 4.8), "ash_plate", tags={"bands": True})
        g.cube(name, name + "_boot", (x - 2.4, 0, -2.8), (4.8, 2, 5.4), "silver")
    g.cube("body", "cuirass", (-4.4, 13, -2.8), (8.8, 11, 5.6), "ash_plate", tags={"bands": True})
    g.cube("body", "trim", (-4.6, 22, -3.0), (9.2, 1, 6), "silver")
    g.cube("body", "tabard", (-2.6, 5, -3.05), (5.2, 15, 0.4), "banner_cloth", tags={"hem": True})
    g.cube("body", "skirt", (-4.6, 7, -3.0), (9.2, 6, 6), "ash_plate", tags={"bands": True})
    g.cube("body", "pauldron_r", (-8, 20.5, -3.4), (5, 4, 6.8), "ash_plate")
    g.cube("body", "pauldron_l", (3, 20.5, -3.4), (5, 4, 6.8), "ash_plate")
    g.cube("body", "pauldron_rim_r", (-8.2, 20.2, -3.6), (5.4, 1, 7.2), "silver")
    g.cube("body", "pauldron_rim_l", (2.8, 20.2, -3.6), (5.4, 1, 7.2), "silver")
    g.cube("cloak", "cloak", (-5, 2, 2.6), (10, 22, 1), "banner_cloth", tags={"hem": True})
    for side, x0 in (("right", -7.5), ("left", 3.5)):
        g.cube("arm_" + side, "vambrace_" + side, (x0 - 0.2, 12, -2.2), (4.4, 6, 4.4), "ash_plate", tags={"bands": True})
    # 大兜（白い空白の細い目のすき間）と、白い房
    g.cube("head", "great_helm", (-4, 24, -4), (8, 9, 8), "ash_plate")
    g.cube("head", "visor_slit", (-3, 28, -4.05), (6, 1.2, 0), "blank_face")
    g.cube("head", "helm_trim", (-4.2, 32, -4.2), (8.4, 1, 8.4), "silver")
    g.cube("crest", "crest", (-0.6, 33, -3.5), (1.2, 4, 8), "banner_cloth")
    g.cube("crest", "crest_tail", (-0.5, 30, 4), (1, 4, 2), "banner_cloth", rot=(22.5, 0, 0), pivot=(0, 33, 4))
    # 白い旗（旗竿・横木・名のない紋の旗）
    g.cube("pole", "pole_shaft", (5.0, 0, -1.5), (1, 40, 1), "silver")
    g.cube("pole", "pole_tip", (4.8, 40, -1.7), (1.4, 2, 1.4), "bone_white")
    g.cube("banner", "crossbar", (0.0, 37.5, -1.5), (11, 1, 1), "silver")
    g.cube("banner", "flag", (0.5, 24, -1.2), (10, 13.5, 0.4), "banner_cloth", tags={"hem": True, "emblem": True})
    # 骨のような白い角笛（右手）
    g.cube("horn", "mouth", (-6.2, 10, -2.0), (1, 2, 1), "bone_white")
    g.cube("horn", "horn_1", (-6.5, 7, -3.0), (1.6, 3.5, 1.6), "bone_white", rot=(-22.5, 0, 0), pivot=(-5.7, 10, -2), tags={"rings": True})
    g.cube("horn", "horn_2", (-6.9, 3.5, -5.0), (2.4, 4, 2.4), "bone_white", rot=(-45, 0, 0), pivot=(-5.7, 7.5, -3.5), tags={"rings": True})
    g.cube("horn", "horn_bell", (-7.4, 1, -7.5), (3.4, 3, 3.4), "bone_white", rot=(-45, 0, 0), pivot=(-5.7, 4.5, -5.5))
    g.cube("fray", "fray_a", (-1.8, 19.5, -2.9), (3.6, 0.6, 0), "glow_fray", glow=True)
    g.cube("fray", "fray_b", (-0.3, 17, -2.9), (0.6, 4, 0), "glow_fray", glow=True)
    return g


def lost_herald_anims():
    banner = {"arm_left": {"rotation": {0: [-20, 0, -6]}}}
    t = {
        "idle": loop(4.0, {
            "arm_left": {"rotation": {0: [-20, 0, -6], 4.0: [-20, 0, -6]}},
            "banner": {"rotation": {0: [0, -6, 0], 2.0: [0, 8, 0], 4.0: [0, -6, 0]}},
            "cloak": {"rotation": {0: [6, 0, 0], 2.0: [10, 0, 0], 4.0: [6, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 2.0: [0, -0.4, 0], 4.0: [0, 0, 0]}},
        }),
        "walk": loop(1.4, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.7: [-20, 0, 0], 1.4: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.7: [20, 0, 0], 1.4: [-20, 0, 0]}},
            "arm_right": {"rotation": {0: [-12, 0, 0], 0.7: [6, 0, 0], 1.4: [-12, 0, 0]}},
            "banner": {"rotation": {0: [0, 10, 0], 0.7: [0, -10, 0], 1.4: [0, 10, 0]}},
            "cloak": {"rotation": {0: [14, 0, 0], 0.7: [8, 0, 0], 1.4: [14, 0, 0]}},
            **banner,
        }),
        # 旗で薙ぎ払う（予兆 1.1 秒：旗竿を引いて、横に払う）
        "attack": once(1.6, {
            "arm_left": {"rotation": {0: [-20, 0, -6], 0.9: [-80, -50, 0], 1.1: [-70, 60, 0], 1.6: [-20, 0, -6]}},
            "body": {"rotation": {0: [0, 0, 0], 0.9: [0, -30, 0], 1.1: [0, 35, 0], 1.6: [0, 0, 0]}},
            "banner": {"rotation": {0: [0, 0, 0], 1.1: [0, -40, 0], 1.6: [0, 0, 0]}},
        }),
        # 白い角笛（構えて、吹く。2.5 秒）
        "skill_horn": once(3.0, {
            "arm_right": {"rotation": {0: [-12, 0, 0], 0.5: [-150, 0, 30], 2.5: [-150, 0, 30], 3.0: [-12, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.5: [-25, 0, 0], 2.5: [-25, 0, 0], 3.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [-8, 0, 0], 2.5: [-8, 0, 0], 2.6: [4, 0, 0], 3.0: [0, 0, 0]}},
            **banner,
        }),
        "skill_stagger": once(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.3: [20, 0, 6], 3.6: [20, 0, 6], 4.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.3: [0, -3, 0], 3.6: [0, -3, 0], 4.0: [0, 0, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 0.3: [-60, 0, 0], 3.6: [-60, 0, 0], 4.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-12, 0, 0], 0.3: [20, 0, 20], 3.6: [20, 0, 20], 4.0: [-12, 0, 0]}},
            **banner,
        }),
        "death": once(3.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [20, 0, 0], 2.0: [70, 0, 0]}, "position": {0: [0, 0, 0], 2.0: [0, -6, 0]},
                     "scale": {0: [1, 1, 1], 2.0: [1, 1, 1], 2.9: [0.1, 1.2, 0.1]}},
            "pole": {"rotation": {0: [0, 0, 0], 1.4: [0, 0, -70]}},
        }, hold=True),
    }
    return {"animation.lost_herald." + k: v for k, v in t.items()}


MODELS = [(build_lost_soldier, lost_soldier_anims), (build_lamp_snuffer, lamp_snuffer_anims),
          (build_pillar_gnawer, pillar_gnawer_anims), (build_mist_archer, mist_archer_anims), (build_lost_herald, lost_herald_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(RaidPainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "lost_soldier": dict(scale=6.5, center=(0, 15, 0), size=(240, 280)),
        "lamp_snuffer": dict(scale=12.0, center=(0, 8, -4), size=(260, 240)),
        "pillar_gnawer": dict(scale=6.0, center=(0, 9, -3), size=(300, 240)),
        "mist_archer": dict(scale=6.5, center=(0, 15, 0), size=(240, 280)),
        "lost_herald": dict(scale=5.0, center=(0, 19, 0), size=(260, 320)),
    }
    poses = {
        "lost_soldier": {"arm_right": ((-150, 30, 0),)},
        "lamp_snuffer": {"pole": ((-60, 0, 0),)},
        "pillar_gnawer": {"jaw": ((55, 0, 0),), "head": ((-30, 0, 0),)},
        "mist_archer": {"arm_left": ((-90, 0, 0),), "arm_right": ((-90, -40, 0),)},
        "lost_herald": {"arm_right": ((-150, 0, 30),), "head": ((-25, 0, 0),)},
    }
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        for yaw, pitch in ((150, 14), (-30, 14), (180, 0), (90, 0)):
            tiles.append(render_many([(g, tex)], yaw=yaw, pitch=pitch, **lay))
        tiles.append(render_many([(posed(g, poses[name]), tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (44, 56, 60, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・正面・横・技の形）", fill=(235, 235, 220), font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (36, 44, 48, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "raid_models_check.png")
    sheet.save(path)
    return path


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else os.path.normpath(os.path.join(os.path.dirname(__file__), "..", ".."))
    models = build_all(repo)
    if len(sys.argv) > 2:
        print(check_sheet(models, sys.argv[2]))
    print("models written:", ", ".join(models))


if __name__ == "__main__":
    main()
