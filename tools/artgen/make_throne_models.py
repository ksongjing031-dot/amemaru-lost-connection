"""10階「忘却の玉座」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（11月30日【補完】）。

  python3 tools/artgen/make_throne_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の10階：永遠のオーロラの下、氷の玉座の間。記憶の欠片が宙を漂う。雑魚は忘却の侍従・氷華のつぼみ・記憶喰い。ボスは
忘却の女王（10章：氷の玉座と一体化した、長いドレスの女王。顔は美しいが目が白く空白。冠は記憶の結晶でできていて、中に小さな人影が
閉じ込められている。背後にオーロラ。色：氷青・白銀・オーロラの緑紫）。作るもの（ファイルの名前は敵のIDと同じ）:
  forgotten_attendant  忘却の侍従：白と銀のお仕着せ（燕尾の上着・銀のボタン・紫の飾り帯）の侍従。白い手袋。顔は白い空白。
                       右手に、消えかけた銀の手燭（白い炎）。ボーン lantern・flame
  ice_bud              氷華のつぼみ：雪から伸びた氷の茎と葉。先に、5枚の花びらのつぼみ（ひらくとき花びらが外へ倒れる）。
                       まん中に光る芯。ボーン petal_0〜4・core
  memory_eater         記憶喰い：白く透きとおった、ふくらんだ丸い体。横に裂けた大きな口（あごが動く）。腹の中に、光る記憶の
                       欠片。うしろに、すそのように細る尾。小さなひれ。ボーン jaw・belly・tail
  forgotten_queen      忘却の女王：長いドレス（すそは氷の塊に溶けて広がる）。白銀の長い髪。白く抜けた目。記憶の結晶の冠
                       （中に小さな人影。crown_glow は輝き、crown_broken は砕けた冠）。右手に氷の扇。背に、オーロラの帯
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_castle_models import CASTLE, CastleGeo, CastlePainter  # noqa: E402
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

THRONE = {
    # 侍従のお仕着せ（白に、うすい青灰の影）
    "livery": ramp("#5C6272", "#767C8C", "#9298A8", "#AEB4C2", "#C8CED8", "#E0E4EA", "#F6F8FA"),
    # 紫の飾り帯（オーロラの紫）
    "sash": ramp("#24163E", "#33205A", "#462E78", "#5C3E96", "#7454B2", "#9272CA", "#B498DE"),
    # 侍従の髪（白髪まじりの銀）
    "attendant_hair": ramp("#3E4048", "#565A64", "#70747E", "#8C9098", "#A8ACB4", "#C4C8CE", "#E0E2E6"),
    # 氷の花の花びら（透きとおる淡い水色）
    "petal": ramp("#4C7EA2", "#6496BA", "#80B0D0", "#9ECAE2", "#BEE0F0", "#DCF0FA", "#FFFFFF"),
    # 茎と葉（青みの緑の氷）
    "stem_ice": ramp("#1E4A4A", "#2A6060", "#3A7A76", "#4E948E", "#6AAEA6", "#8EC8BE", "#B8E2D8"),
    # 記憶喰いの体（乳白に透ける）
    "eater_body": ramp("#7C8090", "#969AA8", "#B0B4C0", "#C8CCD6", "#DEE0E8", "#EEF0F4", "#FCFCFE"),
    # 口の中（暗い紫）
    "eater_mouth": ramp("#08060E", "#100C18", "#181224", "#221A30", "#2E2240", "#3C2C52", "#4C3866"),
    # 女王のドレス（氷青から白銀へ）
    "queen_dress": ramp("#3C5A7E", "#52729A", "#6C8EB4", "#8CAACC", "#AEC6E0", "#D0E2F0", "#F2F8FC"),
    # 女王の肌（白い陶器）
    "queen_skin": ramp("#9C9AA6", "#B2B0BC", "#C6C4D0", "#D8D6E0", "#E6E5EC", "#F2F1F6", "#FFFFFF"),
    # 女王の長い髪（白銀）
    "queen_hair": ramp("#6C7484", "#868E9E", "#A2AAB8", "#BEC4D0", "#D6DBE4", "#EAEDF2", "#FAFBFD"),
    # 玉座と一体の氷（すその塊）
    "throne_ice": ramp("#365C84", "#4A74A0", "#628EBA", "#80AAD0", "#A2C6E4", "#C6E0F2", "#EEF8FE"),
    # 光る：記憶の結晶（冠）・オーロラの緑と紫・記憶の欠片
    "glow_crown_memory": ramp("#6E5AA8", "#8A76C2", "#A894D8", "#C6B4EA", "#DED2F6", "#F2ECFC", "#FFFFFF"),
    "glow_aurora_green": ramp("#1A7A5E", "#26A07A", "#3CC496", "#64DEB2", "#96F0CE", "#C8FAE6", "#F2FFFA"),
    "glow_aurora_violet": ramp("#4A2E8E", "#6242AE", "#7E5CCA", "#9C7CE0", "#BEA2F0", "#DCCAFA", "#F6F0FF"),
    "glow_memory": ramp("#7A88A6", "#94A2BE", "#B0BCD4", "#CAD4E6", "#E0E8F4", "#F2F6FC", "#FFFFFF"),
    "glow_flame_white": ramp("#7A8EB0", "#94A8C8", "#B0C2DC", "#CCDAEC", "#E2ECF8", "#F4F8FE", "#FFFFFF"),
}
for _k, _v in THRONE.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class ThroneGeo(CastleGeo):
    pass


class ThronePainter(CastlePainter):
    def ramp(self, name):
        return THRONE.get(name) or super().ramp(name)

    def paint_livery(self, c):
        tone = self.std(c, "livery", base=4.6, noise=0.2, blob=0.25, up=1.0, down=1.0)
        if c.el.tags.get("folds") and abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(np.floor(along + 0.5)) % 3 == 0:
                tone -= 0.6
        if c.el.tags.get("buttons") and c.n[2] < -0.6 and c.i == c.W // 2 and c.j % 3 == 1:
            return pick(CASTLE["silver"], 5.6)
        if c.el.tags.get("hem") and c.edge_dist().get("bottom", 1) == 0:
            return pick(CASTLE["silver"], 4.8)
        rgb = pick(THRONE["livery"], tone)
        return (*rgb[:3], 235)

    def paint_sash(self, c):
        tone = self.std(c, "sash", base=3.8, noise=0.2, blob=0.2, up=1.1, down=1.0)
        if (c.i + c.j) % 4 == 0:
            tone += 0.6
        return pick(THRONE["sash"], tone)

    def paint_attendant_hair(self, c):
        strand = hsh(int(np.floor(c.p[0] * 2)), int(np.floor(c.p[2] * 2)), 81)
        return pick(THRONE["attendant_hair"], 4.0 + (strand - 0.5) * 1.0 + self.bevel(c, up=0.8, down=0.8))

    def paint_petal(self, c):
        """花びら：透きとおる氷。根もとから先へ明るく、まん中の筋と、ふちの白"""
        v = (c.j + 0.5) / max(1, c.H)
        tone = 3.6 + v * 1.6 + self.bevel(c, up=0.8, down=0.6) + (self.tex(c, 82) - 0.5) * 0.4
        if c.i == c.W // 2:
            tone += 0.7
        if min(c.i, c.W - 1 - c.i) == 0:
            tone += 0.8
        rgb = pick(THRONE["petal"], tone)
        return (*rgb[:3], 205)

    def paint_stem_ice(self, c):
        tone = self.std(c, "stem_ice", base=3.8, noise=0.25, blob=0.3, up=1.0, down=1.0)
        if (c.i + c.j * 2) % 7 == 0:
            tone += 0.8
        rgb = pick(THRONE["stem_ice"], tone)
        return (*rgb[:3], 230)

    def paint_eater_body(self, c):
        """記憶喰い：乳白に透ける体。ところどころに、中の欠片が透けて見える淡い紫の染み"""
        tone = 4.4 + (self.tex(c, 83) - 0.5) * 0.6 + self.bevel(c, up=1.2, down=0.8)
        if hsh(c.i // 2, c.j // 2, 84 + self.eid(c)) < 0.08:
            return (*pick(THRONE["glow_crown_memory"], 3.6)[:3], 200)
        if c.n[1] < -0.6:
            tone -= 0.8
        rgb = pick(THRONE["eater_body"], tone)
        return (*rgb[:3], 210)

    def paint_eater_mouth(self, c):
        tone = 2.6 + (self.tex(c, 85) - 0.5) * 0.5
        if c.el.tags.get("teeth") and c.j == 0 and c.i % 2 == 0:
            return pick(THRONE["eater_body"], 5.6)
        return pick(THRONE["eater_mouth"], tone)

    def paint_queen_dress(self, c):
        """ドレス：上は白銀、すそへ氷青。縦のひだと、すそのオーロラの刺繍（緑と紫の細い線）"""
        y = float(c.p[1])
        tone = 5.2 - max(0.0, 26.0 - y) * 0.06 + self.bevel(c, up=0.8, down=1.0) + (self.tex(c, 86) - 0.5) * 0.3
        if c.el.tags.get("folds") and abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(np.floor(along * 0.8 + 0.5)) % 3 == 0:
                tone -= 0.5
        if c.el.tags.get("aurora") and abs(float(c.n[1])) < 0.6 and c.edge_dist().get("bottom", 9) <= 2:
            k = (c.i + c.j) % 6
            if k in (0, 1):
                return pick(THRONE["glow_aurora_green"], 4.2)
            if k == 3:
                return pick(THRONE["glow_aurora_violet"], 4.2)
        rgb = pick(THRONE["queen_dress"], tone)
        return (*rgb[:3], 240)

    def paint_queen_skin(self, c):
        tone = 5.0 + self.bevel(c, up=0.5, down=0.6) + (self.tex(c, 87) - 0.5) * 0.25
        return pick(THRONE["queen_skin"], tone)

    def paint_queen_hair(self, c):
        strand = hsh(int(np.floor(c.p[0] * 2.5)), int(np.floor(c.p[2] * 2.5)), 88)
        tone = 4.6 + (strand - 0.5) * 1.2 + self.bevel(c, up=0.8, down=0.8)
        if c.el.tags.get("ends") and c.edge_dist().get("bottom", 9) <= 1:
            rgb = pick(THRONE["queen_hair"], tone + 0.6)
            return (*rgb[:3], 170)
        return pick(THRONE["queen_hair"], tone)

    def paint_throne_ice(self, c):
        tone = 4.0 + (self.tex(c, 89) - 0.5) * 0.7 + self.bevel(c, up=1.2, down=0.8)
        frost = (c.i * 2 + c.j + int(hsh(c.j, 1, 90) * 3)) % 9 == 0
        rgb = pick(THRONE["throne_ice"], tone + (1.2 if frost else 0.0))
        return (*rgb[:3], 225)

    def paint_glow_crown_memory(self, c):
        """記憶の結晶：淡い紫の光の中に、小さな人影（暗い点の縦の並び）"""
        if c.el.tags.get("figures") and c.W >= 3 and c.H >= 4:
            u = c.i % 3
            v = c.j
            if u == 1 and 1 <= v <= 3 and hsh(c.i // 3, 0, 91 + self.eid(c)) < 0.7:
                return pick(THRONE["glow_crown_memory"], 1.6)
        return self.paint_glow(c, "glow_crown_memory", base=4.4)

    def paint_glow_aurora_green(self, c):
        rgb = self.paint_glow(c, "glow_aurora_green", base=4.2)
        return (*rgb[:3], 190) if len(rgb) >= 3 else rgb

    def paint_glow_aurora_violet(self, c):
        rgb = self.paint_glow(c, "glow_aurora_violet", base=4.2)
        return (*rgb[:3], 190) if len(rgb) >= 3 else rgb

    def paint_glow_memory(self, c):
        return self.paint_glow(c, "glow_memory", base=4.6)

    def paint_glow_flame_white(self, c):
        return self.paint_glow(c, "glow_flame_white", base=4.8)


# ================================================================ 忘却の侍従

def build_forgotten_attendant():
    g = ThroneGeo("forgotten_attendant", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.0, 12, 0), parent="root")
    g.bone("leg_left", (2.0, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("coat_tail", (0, 13, 2.2), parent="body")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("arm_right", (-5.0, 22, 0), parent="body")
    g.bone("arm_left", (5.0, 22, 0), parent="body")
    g.bone("lantern", (-5.5, 12, -1), parent="arm_right")
    g.bone("flame", (-5.5, 7.5, -3.5), parent="lantern")
    # 脚（白い脚衣と、黒い靴）
    for name, x in (("leg_right", -2.0), ("leg_left", 2.0)):
        g.cube(name, name, (x - 1.8, 2, -1.8), (3.6, 10, 3.6), "livery")
        g.cube(name, name + "_shoe", (x - 2.0, 0, -2.4), (4, 2, 4.6), "leather_dark")
    # 胴（燕尾の上着・銀のボタン・紫の飾り帯）
    g.cube("body", "torso", (-4, 12, -2.2), (8, 12, 4.4), "livery", tags={"buttons": True, "folds": True})
    g.cube("body", "collar", (-3.5, 23, -2.6), (7, 1.5, 5.2), "silver")
    g.cube("body", "sash", (-4.2, 15, -2.5), (8.4, 2, 5.0), "sash")
    g.cube("body", "sash_knot", (2.5, 13, -2.8), (2, 3, 1), "sash")
    g.cube("coat_tail", "coat_tail", (-3.5, 3, 2.2), (7, 11, 1), "livery", tags={"folds": True, "hem": True})
    # 腕（白い手袋）
    g.cube("arm_right", "arm_right", (-7, 12, -1.5), (3, 10, 3), "livery", tags={"folds": True})
    g.cube("arm_right", "glove_right", (-7.2, 11, -1.7), (3.4, 2.5, 3.4), "apron")
    g.cube("arm_left", "arm_left", (4, 12, -1.5), (3, 10, 3), "livery", tags={"folds": True})
    g.cube("arm_left", "glove_left", (3.8, 11, -1.7), (3.4, 2.5, 3.4), "apron")
    # 頭（なでつけた銀の髪。顔は白い空白）
    g.cube("head", "head", (-3.5, 24, -3.5), (7, 8, 7), "queen_skin")
    g.cube("head", "face", (-2.8, 25, -3.6), (5.6, 5, 0), "blank_face")
    g.cube("head", "hair", (-3.8, 29.5, -3.8), (7.6, 3, 7.6), "attendant_hair")
    g.cube("head", "hair_back", (-3.8, 25, 2.6), (7.6, 5, 1.2), "attendant_hair")
    # 銀の手燭（取っ手・受け皿・白いろうそく・白い炎）
    g.cube("lantern", "handle", (-6, 10, -2), (1, 1, 3), "silver")
    g.cube("lantern", "dish", (-7, 9, -5), (3, 1, 3), "silver")
    g.cube("lantern", "candle", (-6, 10, -4), (1, 3, 1), "apron")
    g.cube("flame", "flame", (-6.2, 13, -4.2), (1.4, 2, 1.4), "glow_flame_white", glow=True)
    return g


def attendant_anims():
    glide = {
        "leg_right": {"rotation": {0: [12, 0, 0], 0.7: [-12, 0, 0], 1.4: [12, 0, 0]}},
        "leg_left": {"rotation": {0: [-12, 0, 0], 0.7: [12, 0, 0], 1.4: [-12, 0, 0]}},
        "arm_right": {"rotation": {0: [-40, 0, 0], 1.4: [-40, 0, 0]}},
        "arm_left": {"rotation": {0: [-30, -20, 30], 1.4: [-30, -20, 30]}},
        "coat_tail": {"rotation": {0: [10, 0, 0], 0.7: [4, 0, 0], 1.4: [10, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "arm_right": {"rotation": {0: [-40, 0, 0], 3.0: [-40, 0, 0]}},
            "arm_left": {"rotation": {0: [-30, -20, 30], 3.0: [-30, -20, 30]}},
            "head": {"rotation": {0: [6, 0, 0], 1.5: [8, 8, 0], 3.0: [6, 0, 0]}},
            "flame": {"scale": {0: [1, 1, 1], 0.5: [0.8, 1.3, 0.8], 1.0: [1, 1, 1], 1.5: [0.9, 1.2, 0.9], 3.0: [1, 1, 1]}},
        }),
        "walk": loop(1.4, glide),
        # 手燭の一振り（予兆 0.8 秒：手燭を引いて、前を払う）
        "attack": once(1.1, {
            "arm_right": {"rotation": {0: [-40, 0, 0], 0.7: [-100, 50, 0], 0.85: [-50, -60, 0], 1.1: [-40, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.7: [0, 25, 0], 0.85: [0, -20, 0], 1.1: [0, 0, 0]}},
        }),
        # 忘却の礼（予兆 1.0 秒：深く礼をして、ささやく）
        "skill_bow": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [40, 0, 0], 1.1: [40, 0, 0], 1.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [-30, -20, 30], 0.8: [-60, 0, 60], 1.1: [-60, 0, 60], 1.6: [-30, -20, 30]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [15, 0, 0], 1.1: [-10, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 凍てつく抱擁（予兆 1.8 秒：両腕を大きく広げ、前へ抱きしめる）
        "skill_embrace": once(2.2, {
            "arm_right": {"rotation": {0: [-40, 0, 0], 1.0: [-80, 0, 70], 1.8: [-80, 0, 70], 2.0: [-90, 0, 10], 2.2: [-40, 0, 0]}},
            "arm_left": {"rotation": {0: [-30, -20, 30], 1.0: [-80, 0, -70], 1.8: [-80, 0, -70], 2.0: [-90, 0, -10], 2.2: [-30, -20, 30]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [-8, 0, 0], 2.0: [12, 0, 0], 2.2: [0, 0, 0]}},
        }),
        "death": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [40, 0, 0], 1.6: [40, 0, 0]},
                     "scale": {0: [1, 1, 1], 1.0: [1, 1, 1], 1.6: [0.1, 1.3, 0.1]}},
            "flame": {"scale": {0: [1, 1, 1], 0.4: [0.1, 0.1, 0.1]}},
        }, hold=True),
    }
    return {"animation.forgotten_attendant." + k: v for k, v in t.items()}


# ================================================================ 氷華のつぼみ

PETALS = 5


def build_ice_bud():
    g = ThroneGeo("ice_bud", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("stem", (0, 0, 0), parent="root")
    g.bone("bud", (0, 12, 0), parent="stem")
    g.bone("core", (0, 13, 0), parent="bud")
    import math
    g.cube("root", "snow", (-4, 0, -4), (8, 1, 8), "apron")
    g.cube("stem", "stem", (-1, 0.5, -1), (2, 12, 2), "stem_ice")
    for k, (lx, rz) in enumerate(((-1, 1), (1, -1))):
        g.bone("leaf_%d" % k, (lx * 1.0, 4 + k * 3, 0), parent="stem")
        g.cube("leaf_%d" % k, "leaf_%d" % k, (lx * 1.0 if lx > 0 else lx * 1.0 - 5, 4 + k * 3, -1), (5, 1, 2.5), "stem_ice",
               rot=(0, 0, rz * 30), pivot=(lx * 1.0, 4 + k * 3, 0))
    for k in range(PETALS):
        a = 2 * math.pi * k / PETALS
        px, pz = math.sin(a) * 1.6, -math.cos(a) * 1.6
        deg = -math.degrees(a)
        g.bone("petal_%d" % k, (px, 12, pz), parent="bud")
        # 閉じた形：花びらは少し内へ傾いて、上で寄り合う（ひらくときはボーンを外へ倒す）
        g.cube("petal_%d" % k, "petal_%d" % k, (px - 1.5, 12, pz - 0.5), (3, 7, 1), "petal", rot=(-12, deg, 0), pivot=(px, 12, pz))
    g.cube("core", "core", (-1, 13, -1), (2, 3, 2), "glow_memory", glow=True)
    return g


def ice_bud_anims():
    sway = {"stem": {"rotation": {0: [0, 0, 2], 1.5: [0, 0, -2], 3.0: [0, 0, 2]}}}
    opened = {}
    closed = {}
    for k in range(PETALS):
        opened["petal_%d" % k] = {"rotation": {0: [0, 0, 0], 3.6: [-55, 0, 0], 4.0: [-70, 0, 0]}}
        closed["petal_%d" % k] = {"rotation": {0: [-55, 0, 0], 0.6: [0, 0, 0]}}
    t = {
        "idle": loop(3.0, sway),
        "walk": loop(3.0, sway),
        # ひらく（4秒：花びらが外へ倒れ、芯が大きく光る）
        "skill_bloom": once(4.0, {**opened, "core": {"scale": {0: [1, 1, 1], 3.0: [1.6, 1.6, 1.6], 3.8: [2.2, 2.2, 2.2], 4.0: [2.6, 2.6, 2.6]}},
                                  "bud": {"position": {0: [0, 0, 0], 3.9: [0, 0.6, 0], 4.0: [0, 0.4, 0]}}}, hold=True),
        "skill_close": once(0.6, closed),
        "attack": once(0.5, sway),
        "death": once(1.0, {"bud": {"scale": {0: [1, 1, 1], 0.6: [0.2, 0.2, 0.2]}},
                            "stem": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 70]}}}, hold=True),
    }
    return {"animation.ice_bud." + k: v for k, v in t.items()}


# ================================================================ 記憶喰い

def build_memory_eater():
    g = ThroneGeo("memory_eater", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 10, 0), parent="root")
    g.bone("jaw", (0, 8, -5), parent="body")
    g.bone("belly", (0, 10, 0), parent="body")
    g.bone("tail", (0, 7, 6), parent="body")
    g.bone("fin_r", (-6, 12, 0), parent="body")
    g.bone("fin_l", (6, 12, 0), parent="body")
    # 丸くふくらんだ体（上あごの大きな頭と、胴が一つ）
    g.cube("body", "body", (-6, 8, -6), (12, 10, 12), "eater_body")
    g.cube("body", "dome", (-5, 18, -5), (10, 2, 10), "eater_body")
    g.cube("body", "brow", (-6.2, 15, -6.4), (12.4, 1.5, 1), "eater_body")
    g.cube("body", "eye_r", (-4, 15.8, -6.5), (2, 1, 0), "blank_face")
    g.cube("body", "eye_l", (2, 15.8, -6.5), (2, 1, 0), "blank_face")
    # 口（上の歯の並びと、口の中）
    g.cube("body", "mouth_top", (-5.5, 11, -6.3), (11, 3, 0.6), "eater_mouth", tags={"teeth": True})
    # 下あご（大きく開く）
    g.cube("jaw", "jaw", (-5.8, 5.5, -6.5), (11.6, 3, 7), "eater_body")
    g.cube("jaw", "jaw_inside", (-5.2, 8.4, -6.0), (10.4, 0.6, 6), "eater_mouth", tags={"teeth": True})
    # 腹の中の、光る記憶の欠片（体の中に浮かぶ小さな結晶）
    for k, (x, y, z) in enumerate(((-2.5, 11, 0), (1.5, 13, 1.5), (-0.5, 14.5, -1.5), (2.5, 10.5, -0.5), (-3, 13.5, 2))):
        g.cube("belly", "shard_%d" % k, (x - 0.6, y - 0.8, z - 0.6), (1.2, 1.6, 1.2), "glow_crown_memory", glow=True,
               rot=(0, 45, 20), pivot=(x, y, z))
    # 細る尾（すそ）
    g.cube("tail", "tail", (-3, 3, 5), (6, 6, 5), "eater_body")
    g.cube("tail", "tail_tip", (-1.5, 1, 9), (3, 4, 4), "eater_body")
    for name, x, sx in (("fin_r", -6, -1), ("fin_l", 6, 1)):
        g.cube(name, name, (x if sx > 0 else x - 4, 11, -1.5), (4, 1, 4), "eater_body", rot=(0, 0, sx * 20), pivot=(x, 12, 0))
    return g


def memory_eater_anims():
    bob = {
        "body": {"position": {0: [0, 0, 0], 1.2: [0, 1.0, 0], 2.4: [0, 0, 0]}},
        "fin_r": {"rotation": {0: [0, 0, 10], 0.6: [0, 0, -15], 1.2: [0, 0, 10], 1.8: [0, 0, -15], 2.4: [0, 0, 10]}},
        "fin_l": {"rotation": {0: [0, 0, -10], 0.6: [0, 0, 15], 1.2: [0, 0, -10], 1.8: [0, 0, 15], 2.4: [0, 0, -10]}},
        "tail": {"rotation": {0: [0, 8, 0], 1.2: [0, -8, 0], 2.4: [0, 8, 0]}},
        "belly": {"rotation": {0: [0, 0, 0], 2.4: [0, 360, 0]}},
    }
    t = {
        "idle": loop(2.4, bob),
        "walk": loop(2.4, {**bob, "root": {"rotation": {0: [8, 0, 0], 2.4: [8, 0, 0]}}}),
        # 噛みつき（予兆 0.7 秒：口を大きく開け、飛びかかって閉じる）
        "attack": once(1.0, {
            "jaw": {"rotation": {0: [0, 0, 0], 0.6: [50, 0, 0], 0.75: [0, 0, 0], 1.0: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.6: [0, 1, 2], 0.75: [0, 0, -4], 1.0: [0, 0, 0]}},
        }),
        # 吸いこみ（2秒：口を大きく開けたまま、体がふくらむ）
        "skill_gulp": once(2.2, {
            "jaw": {"rotation": {0: [0, 0, 0], 0.4: [60, 0, 0], 2.0: [60, 0, 0], 2.2: [0, 0, 0]}},
            "body": {"scale": {0: [1, 1, 1], 2.0: [1.25, 1.25, 1.25], 2.2: [1, 1, 1]}},
        }),
        # 腹がふくらむ（もうすぐ弾ける）
        "skill_swell": once(1.0, {"body": {"scale": {0: [1, 1, 1], 1.0: [1.2, 1.15, 1.2]}}}, hold=True),
        "death": once(1.0, {"body": {"scale": {0: [1, 1, 1], 0.5: [1.5, 1.5, 1.5], 0.6: [0.05, 0.05, 0.05]}}}, hold=True),
    }
    return {"animation.memory_eater." + k: v for k, v in t.items()}


# ================================================================ 忘却の女王（ボス）

def build_forgotten_queen():
    g = ThroneGeo("forgotten_queen", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("dress", (0, 0, 0), parent="root")
    g.bone("body", (0, 26, 0), parent="root")
    g.bone("head", (0, 40, 0), parent="body")
    g.bone("hair", (0, 46, 2), parent="head")
    g.bone("crown", (0, 48, 0), parent="head")
    g.bone("crown_glow", (0, 48, 0), parent="head")
    g.bone("crown_broken", (0, 48, 0), parent="head")
    g.bone("arm_right", (-6.0, 38, 0), parent="body")
    g.bone("arm_left", (6.0, 38, 0), parent="body")
    g.bone("fan", (-7.5, 26, -1), parent="arm_right")
    g.bone("aurora", (0, 36, 11), parent="body")
    # ドレス：すそは氷の塊に溶けて、鐘の形に広がる（段のスカートに、外へ傾いた布の板を重ねる）
    import math
    tiers = ((2, 8, 22), (8, 14, 19), (14, 20, 16), (20, 27, 13))
    for k, (y0, y1, w) in enumerate(tiers):
        g.cube("dress", "skirt_%d" % k, (-w / 2, y0, -w / 2 + 1), (w, y1 - y0, w - 2), "queen_dress",
               tags={"folds": True, "aurora": k == 0})
    for k in range(8):
        a = 2 * math.pi * k / 8
        px, pz = math.sin(a) * 9.5, -math.cos(a) * 9.0
        deg = -math.degrees(a)
        g.cube("dress", "flare_%d" % k, (px - 3, 2, pz - 0.5), (6, 13, 1), "queen_dress", rot=(-16, deg, 0), pivot=(px, 15, pz),
               tags={"folds": True, "aurora": True})
    g.cube("dress", "ice_base", (-13, 0, -12), (26, 3, 24), "throne_ice")
    for k, (x, z, h) in enumerate(((-12, -8, 9), (11, -6, 7), (-10, 9, 11), (9, 10, 8), (0, 12, 10), (-3, -12, 5))):
        g.cube("dress", "ice_spike_%d" % k, (x - 1.5, 1, z - 1.5), (3, h, 3), "throne_ice", rot=(0, 45, 8 if x < 0 else -8),
               pivot=(x, 1, z))
    # 玉座と一体：背の高い氷の背もたれ（てっぺんと両肩に、結晶のとげ）
    g.cube("dress", "throne_back", (-8, 3, 7), (16, 46, 3), "throne_ice")
    g.cube("dress", "throne_peak", (-4, 49, 7.5), (8, 6, 2), "throne_ice")
    g.cube("dress", "throne_tip", (-1.5, 55, 8), (3, 5, 1.5), "throne_ice")
    for side, sx in (("r", -1), ("l", 1)):
        g.cube("dress", "throne_wing_" + side, (sx * 8 - (3 if sx < 0 else 0), 30, 7.5), (3, 18, 2), "throne_ice",
               rot=(0, 0, sx * 12), pivot=(sx * 8, 30, 8))
        g.cube("dress", "throne_spike_" + side, (sx * 10 - 1, 44, 8), (2, 9, 2), "throne_ice", rot=(0, 0, sx * 20),
               pivot=(sx * 10, 44, 8))
    # 胴（白銀の胸当てと、紫の帯）
    g.cube("body", "torso", (-5.5, 26, -3.5), (11, 13, 7), "queen_dress")
    g.cube("body", "waist", (-6, 26, -4), (12, 2, 8), "sash")
    g.cube("body", "bodice", (-4.5, 31, -3.8), (9, 7, 0.6), "silver")
    g.cube("body", "collar", (-5, 38, -3.8), (10, 2, 7.6), "silver")
    g.cube("body", "mantle", (-8.5, 36, -4), (17, 3, 8), "queen_dress")
    # 腕（長い袖と白い手）
    g.cube("arm_right", "arm_right", (-9.5, 26, -2), (3.5, 12, 4), "queen_dress", tags={"folds": True})
    g.cube("arm_right", "hand_right", (-9.2, 24, -1.6), (3, 2.5, 3.2), "queen_skin")
    g.cube("arm_left", "arm_left", (6, 26, -2), (3.5, 12, 4), "queen_dress", tags={"folds": True})
    g.cube("arm_left", "hand_left", (6.2, 24, -1.6), (3, 2.5, 3.2), "queen_skin")
    # 頭（美しい白い顔。目だけが白く空白）
    g.cube("head", "head", (-4, 40, -4), (8, 9, 8), "queen_skin")
    g.cube("head", "eye_r", (-2.8, 44.5, -4.1), (2, 1, 0), "glow_memory", glow=True)
    g.cube("head", "eye_l", (0.8, 44.5, -4.1), (2, 1, 0), "glow_memory", glow=True)
    g.cube("head", "lips", (-1, 41.5, -4.05), (2, 0.6, 0), "sash")
    # 白銀の長い髪（背中まで）
    g.cube("hair", "hair_top", (-4.4, 47, -4.4), (8.8, 2.5, 8.8), "queen_hair")
    g.cube("hair", "hair_back", (-4.6, 30, 3), (9.2, 18, 2.4), "queen_hair", tags={"ends": True})
    g.cube("hair", "hair_side_r", (-4.8, 38, -3), (1.4, 10, 6), "queen_hair", tags={"ends": True})
    g.cube("hair", "hair_side_l", (3.4, 38, -3), (1.4, 10, 6), "queen_hair", tags={"ends": True})
    # 記憶の結晶の冠（中に小さな人影）
    for k, (x, h) in enumerate(((-3.5, 3), (-1.5, 4.5), (0.5, 5.5), (2.5, 4.5))):
        g.cube("crown", "crown_%d" % k, (x, 49, -4.6), (1.8, h, 1.8), "glow_crown_memory", glow=True, tags={"figures": True})
    g.cube("crown", "crown_band", (-4.5, 48.5, -4.6), (9, 1.2, 9.2), "silver")
    # 冠の輝き（冠のまわりから立ちのぼる、細い光の柱）
    for k, (x, z) in enumerate(((-4.5, -4.5), (4.0, -4.5), (-4.5, 3.5), (4.0, 3.5), (-0.3, -5.2))):
        g.cube("crown_glow", "crown_ray_%d" % k, (x, 50, z), (0.6, 8 + (k % 3) * 2, 0.6), "glow_crown_memory", glow=True)
    # 砕けた冠（低いぎざぎざの根もとだけ）
    g.cube("crown_broken", "crown_stub_0", (-3.5, 49, -4.6), (1.8, 1.2, 1.8), "glow_crown_memory", glow=True)
    g.cube("crown_broken", "crown_stub_1", (1.5, 49, -4.6), (1.8, 1.8, 1.8), "glow_crown_memory", glow=True)
    g.cube("crown_broken", "crown_band_broken", (-4.5, 48.5, -4.6), (9, 1.0, 9.2), "silver")
    # 氷の扇（右手。ひろげた半円）
    for k in range(7):
        deg = -60 + k * 20
        g.cube("fan", "fan_%d" % k, (-8.3, 18, -1.5), (0.6, 8, 1.6), "petal", rot=(0, 0, deg), pivot=(-8, 25, -1))
    g.cube("fan", "fan_handle", (-8.5, 23, -1.6), (1, 3, 1), "silver")
    # 背のオーロラ（玉座のうしろに、高さのちがう光の幕。緑と紫が交互に。光る）
    for k in range(9):
        x = -18 + k * 4
        h = 14 + (k * 7) % 11
        y = 26 + (k * 5) % 9
        z = 11 + (k % 2) * 1.2
        mat = "glow_aurora_green" if k % 2 == 0 else "glow_aurora_violet"
        g.cube("aurora", "aurora_%d" % k, (x, y, z), (4, h, 0.4), mat, glow=True, rot=(0, (k - 4) * 6, 0), pivot=(x + 2, y, z))
    return g


def queen_anims():
    float_ = {
        "body": {"position": {0: [0, 0, 0], 2.0: [0, 0.6, 0], 4.0: [0, 0, 0]}},
        "aurora": {"rotation": {0: [0, 0, 0], 2.0: [0, 6, 0], 4.0: [0, 0, 0]},
                   "scale": {0: [1, 1, 1], 2.0: [1.05, 1.1, 1], 4.0: [1, 1, 1]}},
        "hair": {"rotation": {0: [4, 0, 0], 2.0: [8, 0, 0], 4.0: [4, 0, 0]}},
        "arm_right": {"rotation": {0: [-20, 0, 0], 4.0: [-20, 0, 0]}},
        "arm_left": {"rotation": {0: [-10, 0, 10], 2.0: [-14, 0, 14], 4.0: [-10, 0, 10]}},
    }
    t = {
        "idle": loop(4.0, float_),
        "walk": loop(4.0, {**float_, "dress": {"rotation": {0: [3, 0, 0], 4.0: [3, 0, 0]}}}),
        # 氷の扇（予兆 1.0 秒：扇をかざし、前を払う）
        "skill_fan": once(1.4, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 0.9: [-110, 50, 0], 1.05: [-60, -60, 0], 1.4: [-20, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.9: [0, 25, 0], 1.05: [0, -20, 0], 1.4: [0, 0, 0]}},
        }),
        "attack": once(1.4, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 0.9: [-110, 50, 0], 1.05: [-60, -60, 0], 1.4: [-20, 0, 0]}},
        }),
        # 氷槍（左手を高く掲げ、振り下ろす）
        "skill_lance": once(2.0, {
            "arm_left": {"rotation": {0: [-10, 0, 10], 1.2: [-170, 0, 10], 1.5: [-40, 0, 0], 2.0: [-10, 0, 10]}},
            "head": {"rotation": {0: [0, 0, 0], 1.2: [-15, 0, 0], 1.5: [10, 0, 0], 2.0: [0, 0, 0]}},
        }),
        # 吹雪（両腕を広げ、ゆっくり回る）
        "skill_blizzard": once(5.2, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 1.0: [-90, 0, 80], 4.8: [-90, 0, 80], 5.2: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [-10, 0, 10], 1.0: [-90, 0, -80], 4.8: [-90, 0, -80], 5.2: [-10, 0, 10]}},
            "body": {"rotation": {0: [0, 0, 0], 2.0: [0, 180, 0], 4.0: [0, 360, 0], 5.2: [0, 360, 0]}},
        }),
        # 忘却の刻印（指さす）
        "skill_mark": once(1.6, {
            "arm_left": {"rotation": {0: [-10, 0, 10], 0.8: [-90, -20, 0], 1.3: [-90, -20, 0], 1.6: [-10, 0, 10]}},
        }),
        # 雪の名簿（左手に名簿を広げて読むしぐさ）
        "skill_roll": once(2.0, {
            "arm_left": {"rotation": {0: [-10, 0, 10], 0.6: [-70, 20, 0], 1.6: [-70, 20, 0], 2.0: [-10, 0, 10]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [20, 10, 0], 1.6: [20, 10, 0], 2.0: [0, 0, 0]}},
        }),
        # 冠の祈り（両手を胸の前で組み、うつむく。4秒）
        "skill_prayer": once(4.2, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 0.6: [-60, 0, -30], 4.0: [-60, 0, -30], 4.2: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [-10, 0, 10], 0.6: [-60, 0, 30], 4.0: [-60, 0, 30], 4.2: [-10, 0, 10]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [25, 0, 0], 4.0: [25, 0, 0], 4.2: [0, 0, 0]}},
        }),
        # 凍らせてあげる（両腕を前へ差しのべる）
        "skill_freeze": once(2.6, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 1.0: [-80, 0, 30], 2.4: [-80, 0, 30], 2.6: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [-10, 0, 10], 1.0: [-80, 0, -30], 2.4: [-80, 0, -30], 2.6: [-10, 0, 10]}},
        }),
        # 全忘却（10秒：両腕を広げ、天を仰ぐ。オーロラが大きくゆれる）
        "skill_oblivion": once(10.0, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 1.0: [-150, 0, 40], 9.6: [-150, 0, 40], 10.0: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [-10, 0, 10], 1.0: [-150, 0, -40], 9.6: [-150, 0, -40], 10.0: [-10, 0, 10]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [-30, 0, 0], 9.6: [-30, 0, 0], 10.0: [0, 0, 0]}},
            "aurora": {"scale": {0: [1, 1, 1], 2.0: [1.4, 1.5, 1], 8.0: [1.5, 1.6, 1], 10.0: [1, 1, 1]}},
        }),
        # 侍従を呼ぶ（右手を上げる）
        "skill_summon": once(1.5, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 0.6: [-160, 0, 0], 1.2: [-160, 0, 0], 1.5: [-20, 0, 0]}},
        }),
        # 手が止まる・膝をつく（攻めどき）
        "skill_falter": once(6.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [25, 0, 0], 5.4: [25, 0, 0], 6.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.6: [0, -6, 0], 5.4: [0, -6, 0], 6.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [-10, 0, 10], 0.6: [-120, 0, -20], 5.4: [-120, 0, -20], 6.0: [-10, 0, 10]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [30, 0, 0], 5.4: [30, 0, 0], 6.0: [0, 0, 0]}},
        }),
        "death": once(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.5: [20, 0, 0]}, "position": {0: [0, 0, 0], 1.5: [0, -8, 0]},
                     "scale": {0: [1, 1, 1], 2.5: [1, 1, 1], 4.0: [0.2, 1.4, 0.2]}},
            "aurora": {"scale": {0: [1, 1, 1], 2.0: [1.6, 1.8, 1], 4.0: [0.1, 0.1, 0.1]}},
            "head": {"rotation": {0: [0, 0, 0], 1.5: [-25, 0, 0]}},
        }, hold=True),
    }
    return {"animation.forgotten_queen." + k: v for k, v in t.items()}


MODELS = [(build_forgotten_attendant, attendant_anims), (build_ice_bud, ice_bud_anims), (build_memory_eater, memory_eater_anims),
          (build_forgotten_queen, queen_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(ThronePainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "forgotten_attendant": dict(scale=7.0, center=(0, 15, 0), size=(240, 280)),
        "ice_bud": dict(scale=11.0, center=(0, 9, 0), size=(220, 240)),
        "memory_eater": dict(scale=8.0, center=(0, 10, 0), size=(260, 240)),
        "forgotten_queen": dict(scale=3.4, center=(0, 27, 0), size=(320, 360)),
    }
    poses = {
        "forgotten_attendant": {"arm_right": ((-80, 0, 70),), "arm_left": ((-80, 0, -70),)},
        "ice_bud": {"petal_%d" % k: ((-60, 0, 0),) for k in range(PETALS)},
        "memory_eater": {"jaw": ((55, 0, 0),)},
        "forgotten_queen": {"arm_right": ((-150, 0, 40),), "arm_left": ((-150, 0, -40),)},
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
    path = os.path.join(out_dir, "throne_models_check.png")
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
