"""16階「天空の回廊」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月6日【補完】）。

  python3 tools/artgen/make_sky_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の16階：雲海の上に浮かぶ回廊。雑魚は天翼兵・雲鯨の幼体・風切りの残響・白の伝令。ボスは天門の双翼アルエとルエ。
第4章の色：空の青・雲の白・白金。作るもの（ファイルの名前は敵のIDと同じ）:
  wing_soldier   天翼兵：白金の鎧と、背中の一対の白い翼（wing_left・wing_right）。長柄の矛（halberd）。兜の上に金の輪（halo）。
                 双翼の天翼長も同じ形（1.5倍）
  cloud_whale    雲鯨の幼体：雲でできた、ふくらんだ小さな鯨。胸びれ（fin_left・fin_right）と尾（tail）。体に古い錨の鎖（chain）。
                 雲鯨の母も同じ形（2.4倍）
  gale_echo      風切りの残響：半ば透ける刃の形の風の精。まん中の芯（core）のまわりを、三日月の刃（blades）が回る。尾のように風の帯
                 （ribbon）
  white_herald   白の伝令：白い八面体の胴（body）に、白い羽根の輪（feathers）。顔はない。小さな白い翼（wing_left・wing_right）
  heaven_wing    天門の双翼：翼の騎士。アルエ（arue：白金の鎧・金の飾り）とルエ（rue：灰銀の鎧・空色の飾り）は同じ形で、鎧の組を
                 Java が切りかえる（boneToggles）。右手に光の槍（spear）か風の弓（bow）。頭の上の光輪（halo）は、墜ちると消える
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_nexus_models import NEXUS, NexusGeo, NexusPainter  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

SKY = {
    # 白金の鎧（あたたかい白。ふちは金）
    "sky_plate": ramp("#6F6C62", "#8E8A7E", "#ADA99C", "#CAC7BA", "#E2DFD4", "#F1EFE8", "#FCFBF7"),
    # 金の飾り
    "sky_gold": ramp("#5A3E12", "#7C561A", "#A07224", "#C49234", "#DDB052", "#EFCB7C", "#FBE6B0"),
    # 灰銀の鎧（ルエ）
    "silver_plate": ramp("#4E5560", "#666E7A", "#808894", "#9AA2AE", "#B4BBC6", "#CDD3DC", "#E6EAF0"),
    # 白い羽根（羽軸の筋）
    "feather_white": ramp("#7A8290", "#9AA2AE", "#B6BDC8", "#CED4DD", "#E2E7ED", "#F1F4F7", "#FFFFFF"),
    # 灰の羽根（ルエの風切り羽）
    "feather_grey": ramp("#4A505A", "#5E6570", "#747B87", "#8A929E", "#A2A9B4", "#B9C0C9", "#D0D6DE"),
    # 空色の布（天翼兵の腰布・双翼の外套）
    "cloth_sky": ramp("#1E3A5E", "#294C78", "#355F92", "#4474AC", "#5A8CC4", "#78A6D8", "#A0C2E8"),
    # 雲の体（白に、うすい青の影）
    "cloud_body": ramp("#8C9AAE", "#A4B2C4", "#BCC8D6", "#D0DAE4", "#E2E9F0", "#EFF3F8", "#FAFCFE"),
    # 風のガラス（半ば透ける淡い青緑）
    "wind_glass": ramp("#4C7E8E", "#5E96A6", "#74AEBC", "#8EC6D0", "#AAD9E0", "#C8E9EE", "#E8F8FA"),
    # 白の伝令の白（継ぎ目のない白）
    "herald_white": ramp("#727A84", "#8C949E", "#A6AEB7", "#C0C7CF", "#D6DBE1", "#E8ECF0", "#FAFBFC"),
    # 光る：金・空色
    "glow_gold": ramp("#8A6420", "#A87C2C", "#C6963C", "#DEB25A", "#F0CE82", "#FAE6B4", "#FFF8E6"),
    "glow_sky": ramp("#2A5A86", "#3A74A6", "#4E90C2", "#6AAAD8", "#90C6EA", "#BEDEF6", "#EEF8FF"),
}
for _k, _v in SKY.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class SkyGeo(NexusGeo):
    pass


class SkyPainter(NexusPainter):
    def ramp(self, name):
        return SKY.get(name) or super().ramp(name)

    def paint_sky_plate(self, c):
        """白金の鎧：あたたかい白。ふち1ピクセルは金（trim）"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0:
            return pick(SKY["sky_gold"], 4.6 + self.bevel(c, up=0.8, down=0.8))
        tone = self.std(c, "sky_plate", base=4.4, noise=0.18, blob=0.3, up=1.0, down=1.0)
        return pick(SKY["sky_plate"], tone)

    def paint_sky_gold(self, c):
        tone = self.std(c, "sky_gold", base=4.2, noise=0.25, blob=0.3, up=1.2, down=1.1, specks=0.05)
        return pick(SKY["sky_gold"], tone)

    def paint_silver_plate(self, c):
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0:
            return pick(SKY["glow_sky"], 4.4)
        tone = self.std(c, "silver_plate", base=4.2, noise=0.2, blob=0.3, up=1.0, down=1.0)
        return pick(SKY["silver_plate"], tone)

    def _feather(self, c, name):
        """羽根：縦の羽軸（まん中の明るい線）と、斜めの羽枝の筋"""
        tone = self.std(c, name, base=4.5, noise=0.12, blob=0.2, up=0.8, down=0.9)
        if c.W >= 3 and abs(c.i - (c.W - 1) / 2.0) < 0.6:
            tone += 0.8
        elif (c.i + c.j) % 3 == 0:
            tone -= 0.5
        return pick(SKY[name], tone)

    def paint_feather_white(self, c):
        return self._feather(c, "feather_white")

    def paint_feather_grey(self, c):
        return self._feather(c, "feather_grey")

    def paint_cloth_sky(self, c):
        tone = self.std(c, "cloth_sky", base=3.8, noise=0.2, blob=0.3, up=0.9, down=1.0)
        if c.j % 4 == 3:
            tone -= 0.6
        return pick(SKY["cloth_sky"], tone)

    def paint_cloud_body(self, c):
        """雲：ふわりとした白（大きなかたまりのむら）。下の面は青い影"""
        tone = 4.7 + (self.blob(c, 3.0, 940 + self.eid(c)) - 0.5) * 1.2 + (self.tex(c, 941) - 0.5) * 0.2
        if float(c.n[1]) < -0.5:
            tone -= 1.6
        return pick(SKY["cloud_body"], tone)

    def paint_wind_glass(self, c):
        """風：淡い青緑の、半ば透ける刃（ふちが明るい）"""
        d = c.edge_dist()
        tone = 4.0 + (1.2 if min(d.values()) == 0 else 0.0) + (self.tex(c, 943) - 0.5) * 0.3
        rgb = pick(SKY["wind_glass"], tone)
        return (*rgb[:3], 200 if min(d.values()) == 0 else 150)

    def paint_herald_white(self, c):
        tone = 4.7 + (self.tex(c, 945) - 0.5) * 0.1 + self.bevel(c, up=1.1, down=1.2)
        return pick(SKY["herald_white"], tone)

    def paint_glow_gold(self, c):
        return self._glow(c, "glow_gold", 951)

    def paint_glow_sky(self, c):
        return self._glow(c, "glow_sky", 952)


def wing(g, bone, side, x, y, z, feather="feather_white", span=10, rows=3):
    """翼（たたんだ形：上から下へ、長くなる羽根の段）。side：-1 右・1 左"""
    for r in range(rows):
        length = span - r * 2
        for k in range(3):
            fx = x + side * (1 + k * 2)
            g.cube(bone, "feather_%d_%d" % (r, k), (fx - 0.5 if side > 0 else fx - 1.5, y - r * 2 - length + 6, z + r * 0.4),
                   (2, length, 1), feather, rot=(0, 0, side * (8 + k * 9)), pivot=(fx, y, z))
    g.cube(bone, "arm_bone", (x - 1 if side > 0 else x - 2, y - 1, z - 0.5), (3, 2, 2), feather)


# ================================================================ 天翼兵

HALO = 12


def build_wing_soldier():
    g = SkyGeo("wing_soldier", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.5, 12, 0), parent="root")
    g.bone("leg_left", (2.5, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("halo", (0, 33, 0), parent="head")
    g.bone("wing_right", (-3, 22, 3), parent="body")
    g.bone("wing_left", (3, 22, 3), parent="body")
    g.bone("arm_right", (-5.5, 22, 0), parent="body")
    g.bone("halberd", (-6, 13, -1), parent="arm_right")
    g.bone("arm_left", (5.5, 22, 0), parent="body")
    # 脚（白金の脛当て・金の膝）
    g.cube("leg_right", "leg_r", (-4.5, 0, -2), (4, 12, 4), "sky_plate", tags={"trim": True})
    g.cube("leg_left", "leg_l", (0.5, 0, -2), (4, 12, 4), "sky_plate", tags={"trim": True})
    g.cube("leg_right", "knee_r", (-4.5, 6, -2.5), (4, 2, 1), "sky_gold")
    g.cube("leg_left", "knee_l", (0.5, 6, -2.5), (4, 2, 1), "sky_gold")
    # 胴（胸当て・空色の腰布）
    g.cube("body", "chest", (-4.5, 13, -2.5), (9, 11, 5), "sky_plate", tags={"trim": True})
    g.cube("body", "skirt_f", (-4.5, 9, -3), (9, 5, 1), "cloth_sky")
    g.cube("body", "skirt_b", (-4.5, 9, 2), (9, 5, 1), "cloth_sky")
    g.cube("body", "belt", (-5, 13, -3), (10, 1, 6), "sky_gold")
    g.cube("body", "emblem", (-1, 18, -3.2), (2, 3, 1), "glow_gold", glow=True)
    g.cube("body", "pauldron_r", (-7, 21, -3), (3, 3, 6), "sky_plate", tags={"trim": True})
    g.cube("body", "pauldron_l", (4, 21, -3), (3, 3, 6), "sky_plate", tags={"trim": True})
    # 兜（顔のない面頬・金の飾り）
    g.cube("head", "helm", (-4, 24, -4), (8, 8, 8), "sky_plate", tags={"trim": True})
    g.cube("head", "visor", (-3, 27, -4.3), (6, 1, 1), "null_void")
    g.cube("head", "crest", (-0.5, 32, -3), (1, 3, 7), "sky_gold")
    for k in range(HALO):
        g.cube("halo", "halo_%d" % k, (-1, 34, -5), (2, 1, 1), "glow_gold", glow=True, inflate=-0.3,
               rot=(0, k * 360.0 / HALO, 0), pivot=(0, 34, 0))
    # 腕と、長柄の矛
    g.cube("arm_right", "arm_r", (-8, 12, -2), (3, 10, 4), "sky_plate", tags={"trim": True})
    g.cube("arm_left", "arm_l", (5, 12, -2), (3, 10, 4), "sky_plate", tags={"trim": True})
    g.cube("halberd", "shaft", (-7, -4, -1.5), (1, 34, 1), "sky_gold", inflate=-0.1)
    g.cube("halberd", "blade", (-8.5, 26, -2), (4, 6, 1), "glow_gold", glow=True)
    g.cube("halberd", "spike", (-7.5, 30, -1.5), (2, 4, 1), "sky_plate")
    # 翼
    wing(g, "wing_right", -1, -3, 30, 3)
    wing(g, "wing_left", 1, 3, 30, 3)
    return g


def wing_soldier_anims():
    halberd = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.55: [-120, 0, -20], 0.85: [-40, 0, 30], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.55: [0, -20, 0], 0.85: [0, 25, 0], 1.2: [0, 0, 0]}},
    }
    flap = {
        "wing_right": {"rotation": {0: [0, 0, 0], 0.25: [0, 40, -30], 0.5: [0, 0, 0]}},
        "wing_left": {"rotation": {0: [0, 0, 0], 0.25: [0, -40, 30], 0.5: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "halo": {"rotation": {0: [0, 0, 0], 3.0: [0, 360, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 1.5: [0, 6, -4], 3.0: [0, 0, 0]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 1.5: [0, -6, 4], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [-14, 0, 0], 0.5: [14, 0, 0], 1.0: [-14, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 1.0: [0, 120, 0]}},
        }),
        "attack": once(1.2, halberd),
        "skill_halberd": once(1.2, halberd),
        # 急降下：翼を大きく打って舞い上がり、矛を下へ構えて突き下ろす
        "skill_dive": once(1.6, {
            **{k: {"rotation": {0: [0, 0, 0], 0.2: v, 0.4: [0, 0, 0], 0.6: v, 0.8: [0, 0, 0]}}
               for k, v in (("wing_right", [0, 40, -30]), ("wing_left", [0, -40, 30]))},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-170, 0, 0], 1.2: [-20, 0, 0], 1.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [30, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 対の契り：膝をつく（光輪が下がる）・立ち上がる
        "fallen": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [25, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -5, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 1.0: [-80, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 1.0: [-10, 0, 0]}},
            "halo": {"position": {0: [0, 0, 0], 1.0: [0, -3, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 20]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, -20]}},
        }, hold=True),
        "rise": once(1.0, {**flap, "body": {"rotation": {0: [25, 0, 0], 1.0: [0, 0, 0]}, "position": {0: [0, -5, 0], 1.0: [0, 0, 0]}}}),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [80, 0, 0]}, "position": {0: [0, 0, 0], 1.2: [0, -10, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 0.6: [0, 0, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 1.0: [40, 0, 40]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 1.0: [40, 0, -40]}},
        }, hold=True),
    }
    return {"animation.wing_soldier." + k: v for k, v in t.items()}


# ================================================================ 雲鯨の幼体

def build_cloud_whale():
    g = SkyGeo("cloud_whale", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 8, 0), parent="root")
    g.bone("tail", (0, 8, 10), parent="body")
    g.bone("fin_right", (-6, 6, -2), parent="body")
    g.bone("fin_left", (6, 6, -2), parent="body")
    g.bone("mouth", (0, 5, -9), parent="body")
    # ふくらんだ雲の体（大小のかたまりを重ねる）
    g.cube("body", "core", (-6, 3, -9), (12, 10, 18), "cloud_body")
    g.cube("body", "puff_top", (-5, 12, -7), (10, 3, 13), "cloud_body")
    g.cube("body", "puff_l", (5, 5, -6), (3, 7, 11), "cloud_body")
    g.cube("body", "puff_r", (-8, 5, -6), (3, 7, 11), "cloud_body")
    g.cube("body", "puff_front", (-5, 4, -11), (10, 8, 2), "cloud_body")
    g.cube("body", "puff_head", (-4, 10, -10), (8, 4, 5), "cloud_body")
    g.cube("body", "belly", (-5, 2, -7), (10, 1, 14), "cloud_body")
    g.cube("body", "eye_r", (-6.2, 9, -7), (1, 2, 2), "null_void")
    g.cube("body", "eye_l", (5.2, 9, -7), (1, 2, 2), "null_void")
    g.cube("body", "spout", (-1, 15, -6), (2, 2, 2), "glow_sky", glow=True)
    # 古い錨の鎖（体に巻きついた、黒い鉄の環）
    for k in range(6):
        g.cube("body", "chain_%d" % k, (-6.5 + k * 2.2, 2.5 + (k % 2), 3), (2, 1, 1), "iron", rot=(0, 0, 20 if k % 2 else -20),
               pivot=(-5.5 + k * 2.2, 3, 3.5))
    g.cube("mouth", "jaw", (-4, 3, -11), (8, 2, 4), "cloud_body")
    g.cube("tail", "stem", (-2, 6, 9), (4, 5, 7), "cloud_body")
    g.cube("tail", "fluke", (-6, 7, 15), (12, 2, 4), "cloud_body")
    g.cube("fin_right", "fin_r", (-12, 4, -4), (6, 1, 5), "cloud_body", rot=(0, 0, -15), pivot=(-6, 5, -2))
    g.cube("fin_left", "fin_l", (6, 4, -4), (6, 1, 5), "cloud_body", rot=(0, 0, 15), pivot=(6, 5, -2))
    return g


def cloud_whale_anims():
    t = {
        "idle": loop(4.0, {
            "body": {"position": {0: [0, 0, 0], 2.0: [0, 1, 0], 4.0: [0, 0, 0]}},
            "tail": {"rotation": {0: [0, 0, 0], 2.0: [12, 0, 0], 4.0: [0, 0, 0]}},
            "fin_right": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, -15], 4.0: [0, 0, 0]}},
            "fin_left": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 15], 4.0: [0, 0, 0]}},
        }),
        "walk": loop(2.0, {
            "body": {"rotation": {0: [0, -4, 0], 1.0: [0, 4, 0], 2.0: [0, -4, 0]}},
            "tail": {"rotation": {0: [-15, 0, 0], 1.0: [15, 0, 0], 2.0: [-15, 0, 0]}},
            "fin_right": {"rotation": {0: [0, 0, -20], 1.0: [0, 0, 10], 2.0: [0, 0, -20]}},
            "fin_left": {"rotation": {0: [0, 0, 20], 1.0: [0, 0, -10], 2.0: [0, 0, 20]}},
        }),
        "skill_charge": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 0.9: [-15, 0, 0], 1.1: [10, 0, 0], 1.4: [0, 0, 0]}},
            "tail": {"rotation": {0: [0, 0, 0], 0.9: [30, 0, 0], 1.1: [-30, 0, 0], 1.4: [0, 0, 0]}},
        }),
        "attack": once(1.0, {"mouth": {"rotation": {0: [0, 0, 0], 0.5: [30, 0, 0], 1.0: [0, 0, 0]}}}),
        # 霧吹き：大きく口を開けて、背の穴から霧を吹く
        "skill_mist": once(1.4, {
            "mouth": {"rotation": {0: [0, 0, 0], 0.8: [35, 0, 0], 1.4: [0, 0, 0]}},
            "body": {"scale": {0: [1, 1, 1], 0.8: [1.08, 1.12, 1.08], 1.0: [0.96, 0.94, 0.96], 1.4: [1, 1, 1]}},
        }),
        # 潜雲：くるりと身をひるがえして、雲の下へ
        "skill_dive": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [60, 0, 0], 1.8: [0, 0, 0]}, "position": {0: [0, 0, 0], 0.6: [0, -10, 0], 1.6: [0, 0, 0]}},
            "tail": {"rotation": {0: [0, 0, 0], 0.6: [-40, 0, 0], 1.2: [0, 0, 0]}},
        }),
        "skill_call": once(1.6, {
            "mouth": {"rotation": {0: [0, 0, 0], 0.6: [40, 0, 0], 1.4: [40, 0, 0], 1.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.6: [-20, 0, 0], 1.6: [0, 0, 0]}},
        }),
        "death": once(2.0, {
            "body": {"scale": {0: [1, 1, 1], 1.8: [0.3, 0.3, 0.3]}, "position": {0: [0, 0, 0], 1.8: [0, -4, 0]}},
        }, hold=True),
    }
    return {"animation.cloud_whale." + k: v for k, v in t.items()}


# ================================================================ 風切りの残響

def build_gale_echo():
    g = SkyGeo("gale_echo", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("core", (0, 12, 0), parent="root")
    g.bone("blades", (0, 12, 0), parent="core")
    g.bone("ribbon", (0, 10, 3), parent="core")
    g.cube("core", "heart", (-1.5, 10.5, -1.5), (3, 3, 3), "glow_sky", glow=True, rot=(45, 0, 35), pivot=(0, 12, 0))
    # 三日月の刃（3本。弧に並べた小さな羽根で、先が細く、少しずつ高さがずれる＝つむじ）
    for b in range(3):
        for k in range(6):
            t = k / 5.0
            r = 4.0 + math.sin(math.pi * t) * 1.6
            w = 2.4 - abs(t - 0.5) * 2.0
            g.cube("blades", "blade_%d_%d" % (b, k), (-w / 2.0, 11.2 + t * 1.6, -r - 0.5), (w, 0.8, 1), "wind_glass",
                   rot=(0, b * 120 + k * 22, 0), pivot=(0, 12, 0))
    # 尾のような風の帯
    for k in range(4):
        g.cube("ribbon", "tail_%d" % k, (-0.75 + (k % 2) * 0.5, 10.5 - k * 0.9, 2.5 + k * 1.6), (1.5, 0.6, 2), "wind_glass",
               rot=(k * 10, (k % 2) * 16 - 8, 0), pivot=(0, 10.5 - k * 0.9, 3 + k * 1.6))
    return g


def gale_echo_anims():
    spin = {"blades": {"rotation": {0: [0, 0, 0], 1.0: [0, 360, 0]}}}
    t = {
        "idle": loop(1.0, {**spin, "ribbon": {"rotation": {0: [0, -10, 0], 0.5: [0, 10, 0], 1.0: [0, -10, 0]}},
                           "core": {"position": {0: [0, 0, 0], 0.5: [0, 1, 0], 1.0: [0, 0, 0]}}}),
        "walk": loop(0.6, {"blades": {"rotation": {0: [0, 0, 0], 0.6: [0, 360, 0]}},
                           "ribbon": {"rotation": {0: [10, -20, 0], 0.3: [-10, 20, 0], 0.6: [10, -20, 0]}}}),
        "skill_needle": once(1.0, {"blades": {"rotation": {0: [0, 0, 0], 0.7: [0, 720, 0], 1.0: [0, 720, 0]},
                                              "scale": {0: [1, 1, 1], 0.7: [1.3, 1, 1.3], 0.9: [1, 1, 1]}}}),
        # つむじ：刃が広がって、速く回る
        "skill_whirl": once(1.2, {"blades": {"rotation": {0: [0, 0, 0], 1.2: [0, 1080, 0]},
                                             "scale": {0: [1, 1, 1], 0.9: [1.8, 1, 1.8], 1.2: [1, 1, 1]}}}),
        "death": once(1.0, {"core": {"scale": {0: [1, 1, 1], 0.9: [0, 0, 0]}},
                            "blades": {"rotation": {0: [0, 0, 0], 0.9: [0, 720, 0]}, "scale": {0: [1, 1, 1], 0.9: [2, 0.2, 2]}}},
                     hold=True),
    }
    return {"animation.gale_echo." + k: v for k, v in t.items()}


# ================================================================ 白の伝令

FEATHERS = 10


def build_white_herald():
    g = SkyGeo("white_herald", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("feathers", (0, 12, 0), parent="body")
    g.bone("wing_right", (-3, 13, 0), parent="body")
    g.bone("wing_left", (3, 13, 0), parent="body")
    g.cube("body", "octa", (-3, 9, -3), (6, 6, 6), "herald_white", rot=(45, 0, 35), pivot=(0, 12, 0))
    g.cube("body", "seam", (-0.5, 7, -0.5), (1, 10, 1), "glow_halo", glow=True, inflate=-0.1)
    # 白い羽根の輪（外へ向いた細い羽根）
    for k in range(FEATHERS):
        g.cube("feathers", "f_%d" % k, (-0.6, 11.75, -9.5), (1.2, 0.5, 4.5), "feather_white", rot=(0, k * 360.0 / FEATHERS, 0),
               pivot=(0, 12, 0))
    # 小さな白い翼（3枚の羽根を扇に広げる）
    for side, bone, x0 in ((-1, "wing_right", -3), (1, "wing_left", 3)):
        for k in range(3):
            length = 6.5 - k * 1.5
            x = x0 - length if side < 0 else x0
            g.cube(bone, "w_%d" % k, (x, 12.5 - k * 1.0, -0.3), (length, 1, 0.6), "feather_white",
                   rot=(0, 0, side * (14 - k * 16)), pivot=(x0, 13, 0))
    return g


def white_herald_anims():
    t = {
        "idle": loop(3.0, {
            "feathers": {"rotation": {0: [0, 0, 0], 3.0: [0, 360, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.5: [0, 1, 0], 3.0: [0, 0, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, 20], 3.0: [0, 0, 0]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, -20], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, {
            "feathers": {"rotation": {0: [0, 0, 0], 1.0: [0, 240, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, 30], 1.0: [0, 0, 0]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, -30], 1.0: [0, 0, 0]}},
        }),
        "skill_needle": once(1.0, {"feathers": {"scale": {0: [1, 1, 1], 0.7: [1.3, 1, 1.3], 1.0: [1, 1, 1]}}}),
        # 白の告知：羽根の輪が大きく広がり、胴が光る
        "skill_announce": once(1.4, {
            "feathers": {"rotation": {0: [0, 0, 0], 1.4: [0, 540, 0]}, "scale": {0: [1, 1, 1], 1.0: [2.2, 1, 2.2], 1.4: [1, 1, 1]}},
            "body": {"scale": {0: [1, 1, 1], 1.0: [1.2, 1.2, 1.2], 1.2: [1, 1, 1]}},
        }),
        "death": once(1.2, {"body": {"scale": {0: [1, 1, 1], 1.0: [0, 0, 0]}, "rotation": {0: [0, 0, 0], 1.0: [0, 360, 0]}}}, hold=True),
    }
    return {"animation.white_herald." + k: v for k, v in t.items()}


# ================================================================ 天門の双翼

def armor_set(g, bone, plate, feather):
    """鎧の組（アルエ：白金・ルエ：灰銀）。胴・肩・脚の板と、翼の外がわの風切り羽"""
    g.cube(bone, "chest", (-5, 16, -3), (10, 12, 6), plate, tags={"trim": True})
    g.cube(bone, "pauldron_r", (-8, 25, -3.5), (4, 4, 7), plate, tags={"trim": True})
    g.cube(bone, "pauldron_l", (4, 25, -3.5), (4, 4, 7), plate, tags={"trim": True})
    g.cube(bone, "fauld", (-5.5, 12, -3.5), (11, 4, 7), plate, tags={"trim": True})
    g.cube(bone, "greave_r", (-5, 1, -2.5), (4.5, 8, 5), plate, tags={"trim": True})
    g.cube(bone, "greave_l", (0.5, 1, -2.5), (4.5, 8, 5), plate, tags={"trim": True})
    g.cube(bone, "helm", (-4, 29, -4), (8, 8, 8), plate, tags={"trim": True})
    g.cube(bone, "plume", (-0.5, 37, -4), (1, 4, 9), feather)
    for side, x in ((-1, -4), (1, 4)):
        for k in range(4):
            fx = x + side * (6 + k * 2)
            g.cube(bone, "primary_%s_%d" % ("r" if side < 0 else "l", k), (fx - 1, 4 + k * 2, 4), (2, 20 - k * 3, 1), feather,
                   rot=(0, 0, side * (6 + k * 6)), pivot=(fx, 26, 4.5))


def build_heaven_wing():
    g = SkyGeo("heaven_wing", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.5, 12, 0), parent="root")
    g.bone("leg_left", (2.5, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("arue", (0, 12, 0), parent="body")
    g.bone("rue", (0, 12, 0), parent="body")
    g.bone("head", (0, 29, 0), parent="body")
    g.bone("halo", (0, 41, 0), parent="head")
    g.bone("wing_right", (-4, 26, 4), parent="body")
    g.bone("wing_left", (4, 26, 4), parent="body")
    g.bone("arm_right", (-6.5, 27, 0), parent="body")
    g.bone("spear", (-7, 16, -1), parent="arm_right")
    g.bone("bow", (-7, 16, -1), parent="arm_right")
    g.bone("arm_left", (6.5, 27, 0), parent="body")
    # 脚と胴（下地の空色の布。鎧の板は arue・rue のどちらか）
    g.cube("leg_right", "leg_r", (-4.5, 0, -2), (4, 12, 4), "cloth_sky")
    g.cube("leg_left", "leg_l", (0.5, 0, -2), (4, 12, 4), "cloth_sky")
    g.cube("body", "torso", (-4.5, 12, -2.5), (9, 16, 5), "cloth_sky")
    g.cube("body", "cape", (-5, 6, 3), (10, 20, 1), "cloth_sky")
    g.cube("head", "face", (-3.5, 29.5, -3.6), (7, 7, 7), "null_void")
    g.cube("head", "eyes", (-2.5, 33, -4.2), (5, 1, 1), "glow_halo", glow=True)
    armor_set(g, "arue", "sky_plate", "feather_white")
    g.cube("arue", "emblem_a", (-1, 21, -3.3), (2, 3, 1), "glow_gold", glow=True)
    armor_set(g, "rue", "silver_plate", "feather_grey")
    g.cube("rue", "emblem_r", (-1, 21, -3.3), (2, 3, 1), "glow_sky", glow=True)
    for k in range(16):
        g.cube("halo", "halo_%d" % k, (-1, 41, -7), (2, 1, 1), "glow_gold", glow=True, inflate=-0.3,
               rot=(0, k * 360.0 / 16, 0), pivot=(0, 41, 0))
    # 腕と、光の槍・風の弓
    g.cube("arm_right", "arm_r", (-9, 16, -2), (4, 11, 4), "cloth_sky")
    g.cube("arm_left", "arm_l", (5, 16, -2), (4, 11, 4), "cloth_sky")
    g.cube("arm_right", "gauntlet_r", (-9.5, 15, -2.5), (5, 4, 5), "sky_gold")
    g.cube("arm_left", "gauntlet_l", (4.5, 15, -2.5), (5, 4, 5), "sky_gold")
    g.cube("spear", "shaft", (-7.5, -6, -1.5), (1, 44, 1), "sky_gold", inflate=-0.1)
    g.cube("spear", "head", (-8.5, 36, -2), (3, 8, 1), "glow_gold", glow=True)
    g.cube("spear", "guard", (-9.5, 34, -2), (5, 1, 1), "sky_gold")
    for k in range(7):
        y = 6 + k * 4
        bend = abs(3 - k) * 0.8
        g.cube("bow", "limb_%d" % k, (-7.5 + bend * 0.3, y, -3 - bend), (1, 4, 1), "silver_plate")
    g.cube("bow", "string", (-7.5, 6, -1), (0.4, 28, 0.4), "glow_sky", glow=True, inflate=-0.05)
    g.cube("bow", "grip", (-8, 18, -3.5), (2, 4, 2), "sky_gold")
    # 翼（大きく白い。外がわの風切り羽は arue・rue の組）
    wing(g, "wing_right", -1, -4, 36, 4, span=14, rows=4)
    wing(g, "wing_left", 1, 4, 36, 4, span=14, rows=4)
    return g


def heaven_wing_anims():
    thrust = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-60, 0, 0], 0.7: [-95, 0, 0], 1.0: [0, 0, 0]}},
        "spear": {"position": {0: [0, 0, 0], 0.5: [0, 0, 3], 0.7: [0, 0, -6], 1.0: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.5: [0, -12, 0], 0.7: [8, 8, 0], 1.0: [0, 0, 0]}},
    }
    flap = {
        "wing_right": {"rotation": {0: [0, 0, 0], 0.3: [0, 50, -35], 0.6: [0, 0, 0]}},
        "wing_left": {"rotation": {0: [0, 0, 0], 0.3: [0, -50, 35], 0.6: [0, 0, 0]}},
    }
    draw = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-80, -30, 0], 0.9: [-80, -30, 0], 1.1: [-70, -20, 0], 1.3: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-85, 25, 0], 0.9: [-85, 40, 0], 1.0: [-85, 10, 0], 1.3: [0, 0, 0]}},
    }
    t = {
        "idle": loop(4.0, {
            "halo": {"rotation": {0: [0, 0, 0], 4.0: [0, 360, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 2.0: [0, 8, -6], 4.0: [0, 0, 0]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 2.0: [0, -8, 6], 4.0: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 2.0: [0, 0.6, 0], 4.0: [0, 0, 0]}},
        }),
        "walk": loop(1.2, {
            "leg_right": {"rotation": {0: [18, 0, 0], 0.6: [-18, 0, 0], 1.2: [18, 0, 0]}},
            "leg_left": {"rotation": {0: [-18, 0, 0], 0.6: [18, 0, 0], 1.2: [-18, 0, 0]}},
            "arm_left": {"rotation": {0: [-10, 0, 0], 0.6: [10, 0, 0], 1.2: [-10, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 1.2: [0, 120, 0]}},
        }),
        "attack": once(1.0, thrust),
        "skill_thrust": once(1.0, thrust),
        "skill_sweep": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-100, 60, 0], 1.3: [-60, -80, 0], 1.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 40, 0], 1.3: [0, -50, 0], 1.6: [0, 0, 0]}},
        }),
        "skill_lance": once(1.8, {**{k: {"rotation": {0: [0, 0, 0], 0.2: v, 0.4: [0, 0, 0], 0.6: v, 0.8: [0, 0, 0]}}
                                     for k, v in (("wing_right", [0, 50, -35]), ("wing_left", [0, -50, 35]))},
                                  "arm_right": {"rotation": {0: [0, 0, 0], 0.9: [-175, 0, 0], 1.4: [-20, 0, 0], 1.8: [0, 0, 0]}},
                                  "body": {"rotation": {0: [0, 0, 0], 1.2: [35, 0, 0], 1.8: [0, 0, 0]}}}),
        "skill_arrow": once(1.3, draw),
        "skill_rain": once(1.8, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-160, -20, 0], 1.4: [-160, -20, 0], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-170, 20, 0], 1.2: [-170, 40, 0], 1.4: [-170, 10, 0], 1.8: [0, 0, 0]}},
        }),
        "skill_gale": once(1.6, {**draw, **flap}),
        "skill_feather": once(1.2, {**flap, "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-120, 0, -30], 0.9: [-40, 0, 20], 1.2: [0, 0, 0]}}}),
        "skill_pincer": once(2.6, {
            "wing_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 70, -45], 2.6: [0, 70, -45]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 0.6: [0, -70, 45], 2.6: [0, -70, 45]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [25, 0, 0], 2.6: [25, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-90, 0, 0], 2.6: [-90, 0, 0]}},
        }),
        "skill_dance": once(5.4, {
            "body": {"rotation": {0: [0, 0, 0], 5.4: [0, 720, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 60, -60], 5.0: [0, 60, -60], 5.4: [0, 0, 0]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 0.6: [0, -60, 60], 5.0: [0, -60, 60], 5.4: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, -80], 5.0: [0, 0, -80], 5.4: [0, 0, 0]}},
        }),
        "skill_swap": once(1.0, {"arm_right": {"rotation": {0: [0, 0, 0], 0.4: [-150, 0, 0], 1.0: [0, 0, 0]}},
                                 "halo": {"scale": {0: [1, 1, 1], 0.4: [1.4, 1, 1.4], 1.0: [1, 1, 1]}}}),
        # 墜ちる（膝をつき、翼をたたむ）・蘇る・歌う・ぶつかって止まる
        "fallen": once(1.2, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [30, 0, 0]}, "position": {0: [0, 0, 0], 1.2: [0, -6, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 1.2: [-85, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 1.2: [-10, 0, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 1.2: [25, 0, 25]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 1.2: [25, 0, -25]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [-20, 0, 10]}},
        }, hold=True),
        "rise": once(1.2, {**flap, "body": {"rotation": {0: [30, 0, 0], 1.2: [0, 0, 0]}, "position": {0: [0, -6, 0], 1.2: [0, 0, 0]}},
                           "halo": {"scale": {0: [0, 0, 0], 0.8: [1.6, 1, 1.6], 1.2: [1, 1, 1]}}}),
        "sing": loop(2.0, {
            "arm_left": {"rotation": {0: [-150, 0, 20], 1.0: [-160, 0, 30], 2.0: [-150, 0, 20]}},
            "arm_right": {"rotation": {0: [-30, 0, -10], 1.0: [-40, 0, -20], 2.0: [-30, 0, -10]}},
            "head": {"rotation": {0: [-20, 0, 0], 1.0: [-25, 0, 0], 2.0: [-20, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 2.0: [0, 360, 0]}, "scale": {0: [1.2, 1, 1.2], 1.0: [1.4, 1, 1.4], 2.0: [1.2, 1, 1.2]}},
        }),
        "stunned": loop(1.0, {
            "body": {"rotation": {0: [8, 0, -6], 0.5: [8, 0, 6], 1.0: [8, 0, -6]}},
            "head": {"rotation": {0: [0, -15, 0], 0.5: [0, 15, 0], 1.0: [0, -15, 0]}},
        }),
        "death": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.6: [70, 0, 0]}, "position": {0: [0, 0, 0], 1.6: [0, -12, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 0.8: [0, 0, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 0], 1.4: [40, 0, 40]}},
            "wing_left": {"rotation": {0: [0, 0, 0], 1.4: [40, 0, -40]}},
        }, hold=True),
    }
    return {"animation.heaven_wing." + k: v for k, v in t.items()}


MODELS = [
    (build_wing_soldier, wing_soldier_anims),
    (build_cloud_whale, cloud_whale_anims),
    (build_gale_echo, gale_echo_anims),
    (build_white_herald, white_herald_anims),
    (build_heaven_wing, heaven_wing_anims),
]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(SkyPainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "wing_soldier": dict(scale=6.0, center=(0, 18, 0), size=(240, 300)),
        "cloud_whale": dict(scale=7.0, center=(0, 8, 2), size=(260, 220)),
        "gale_echo": dict(scale=12.0, center=(0, 12, 0), size=(220, 220)),
        "white_herald": dict(scale=12.0, center=(0, 12, 0), size=(220, 220)),
        "heaven_wing": dict(scale=4.6, center=(0, 22, 0), size=(260, 320)),
    }
    poses = {
        "wing_soldier": {"arm_right": ((-120, 0, -20),), "wing_right": ((0, 40, -30),), "wing_left": ((0, -40, 30),)},
        "cloud_whale": {"mouth": ((30, 0, 0),), "tail": ((25, 0, 0),)},
        "gale_echo": {"blades": ((0, 45, 0), 1.6)},
        "white_herald": {"feathers": ((0, 20, 0), 2.0)},
        "heaven_wing": {"arm_right": ((-95, 0, 0),), "wing_right": ((0, 60, -40),), "wing_left": ((0, -60, 40),)},
    }
    variants = {"heaven_wing": [("rue", "bow"), ("arue", "spear")]}
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        hide_sets = [()]
        if name in variants:
            hide_sets = [tuple(v) for v in variants[name]]
        for hide in hide_sets:
            base_pose = {b: ((0, 0, 0), 0.001) for b in hide}
            shown = posed(g, base_pose) if base_pose else g
            for yaw, pitch in ((150, 14), (-30, 14), (180, 0)):
                tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
            tiles.append(render_many([(posed(g, {**base_pose, **poses[name]}), tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (36, 40, 48, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・正面・技の形。双翼はアルエ〈槍〉とルエ〈弓〉）", fill=(235, 235, 220),
                               font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (26, 28, 34, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "sky_models_check.png")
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
