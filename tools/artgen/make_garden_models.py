"""17階「記憶の庭園」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月6日【補完】）。

  python3 tools/artgen/make_garden_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の17階：記憶が花として咲く庭園。雑魚は庭師人形・記憶喰いの蝶・棘の残響・白い花。ボスは庭守りの人形ハナモリ。
第4章の色（16階の空の青・雲の白・白金）に、庭の色（花の桃色・葉の緑・陶器の白）を足す。作るもの（ファイルの名前は敵のIDと同じ）:
  garden_doll    庭師人形：白い陶器の人形。麦わらの帽子（花を一輪）・緑の前掛け・大きな剪定鋏（blade_a・blade_b）。庭師頭も同じ形（1.6倍）
  memory_moth    記憶喰いの蝶：白紫の大きな蝶。翅（wing_*）に顔のような模様。触角。大翅の記憶喰い・花びらを運ぶ蝶も同じ形
  thorn_echo     棘の残響：黒ずんだ薔薇の蔓が人の形に絡まったもの。頭は閉じかけの薔薇。腕は棘の鞭。古い棘の残響も同じ形（1.8倍）
  white_bloom    白い花：真っ白な背の高い花。動かない
  hanamori       庭守りの人形ハナモリ：背の高い陶器の人形。つばの広い帽子（hat_buds：つぼみ・crown：満開の花冠・crown_white：白く
                 枯れた花冠。段階で Java が切りかえる）・長いすそ・緑の前掛け・大きな剪定鋏（金の柄）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_sky_models import SKY, SkyGeo, SkyPainter  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

GARDEN = {
    # 麦わら（黄みの淡い茶。編み目）
    "hat_straw": ramp("#6E5426", "#8C6C34", "#A88644", "#C2A05A", "#D6B874", "#E6CE92", "#F4E4B8"),
    # 庭師の前掛け（深い緑の布）
    "apron_green": ramp("#1C3A24", "#26492E", "#31593A", "#3E6B48", "#4F7F58", "#66956C", "#84AE88"),
    # 生成りの服（クリーム色の布）
    "cloth_cream": ramp("#6E6658", "#8A816F", "#A59C88", "#BEB6A0", "#D4CCB8", "#E6E0CE", "#F4F0E4"),
    # 花びら（桃色）・白い花びら・葉の緑・茎の薄緑
    "petal_pink": ramp("#7A2A48", "#9A3C5E", "#B85476", "#D06E8E", "#E28CA8", "#F0AEC4", "#FAD2E0"),
    "petal_white": ramp("#8C9098", "#A6AAB2", "#BEC2C8", "#D4D8DC", "#E6E9EC", "#F3F5F6", "#FFFFFF"),
    "leaf": ramp("#1E3A18", "#284C20", "#335E2A", "#417236", "#548846", "#6C9E5C", "#8CB878"),
    "stem_pale": ramp("#5A6A52", "#6E8064", "#839678", "#99AC8E", "#B0C2A6", "#C8D6BE", "#E0EAD8"),
    # 蝶の翅（白紫。翅脈と、顔のような模様）・蝶の体（濃い紫の毛）
    "moth_wing": ramp("#4A3A5E", "#5E4C76", "#76638E", "#907EA8", "#AC9CC2", "#C8BCDA", "#E6DEF0"),
    "moth_body": ramp("#16101E", "#211828", "#2C2034", "#382A42", "#463652", "#564464", "#6A5678"),
    # 棘の蔓（黒ずんだ赤茶）・薔薇（深い赤）
    "thorn_dark": ramp("#140C0C", "#201414", "#2E1C1A", "#3C2522", "#4C302C", "#5E3C36", "#724A42"),
    "rose_red": ramp("#3E0A16", "#56101E", "#701828", "#8C2234", "#A63044", "#C04658", "#D8687A"),
    # 木の柄・木の靴（あたたかい茶）
    "garden_wood": ramp("#2E1C10", "#40281A", "#543624", "#684630", "#7E583E", "#966E50", "#B08A68"),
    # 光る：花の芯の金・花の桃色・白
    "glow_pollen": ramp("#8A6A1E", "#A8842A", "#C69E3A", "#DEB854", "#F0D07C", "#FAE6AC", "#FFF8E2"),
    "glow_petal": ramp("#A04070", "#B85486", "#CE6C9C", "#E088B2", "#EEA8C8", "#F8CCE0", "#FFEEF6"),
    "glow_white": ramp("#B8BEC8", "#C8CED6", "#D6DBE2", "#E4E8EC", "#EFF2F5", "#F8FAFB", "#FFFFFF"),
}
for _k, _v in GARDEN.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class GardenGeo(SkyGeo):
    pass


class GardenPainter(SkyPainter):
    def ramp(self, name):
        return GARDEN.get(name) or super().ramp(name)

    def paint_hat_straw(self, c):
        """麦わら：斜めの編み目"""
        tone = self.std(c, "hat_straw", base=4.4, noise=0.2, blob=0.2, up=1.0, down=1.0)
        if (c.i + c.j) % 3 == 0:
            tone -= 0.7
        elif (c.i - c.j) % 4 == 0:
            tone += 0.4
        return pick(GARDEN["hat_straw"], tone)

    def paint_apron_green(self, c):
        tone = self.std(c, "apron_green", base=3.9, noise=0.2, blob=0.3, up=0.9, down=1.0)
        if c.el.tags.get("pocket") and c.j % 5 == 0:
            tone -= 0.8
        return pick(GARDEN["apron_green"], tone)

    def paint_cloth_cream(self, c):
        tone = self.std(c, "cloth_cream", base=4.4, noise=0.15, blob=0.3, up=0.9, down=1.0)
        if c.el.tags.get("folds") and c.i % 4 == 2:
            tone -= 0.6
        return pick(GARDEN["cloth_cream"], tone)

    def _petal(self, c, name, base):
        """花びら：まん中が濃く、先が淡い。縦の筋"""
        cy = (c.H - 1) / 2.0
        tone = base + (abs(c.j - cy) / max(1.0, c.H / 2.0)) * 0.9 + (self.tex(c, 960 + self.eid(c)) - 0.5) * 0.3
        if c.W >= 3 and c.i % 3 == 1:
            tone -= 0.3
        return pick(GARDEN[name], tone)

    def paint_petal_pink(self, c):
        return self._petal(c, "petal_pink", 3.8)

    def paint_petal_white(self, c):
        return self._petal(c, "petal_white", 4.6)

    def paint_leaf(self, c):
        tone = self.std(c, "leaf", base=4.0, noise=0.25, blob=0.3, up=1.0, down=1.0)
        if c.W >= 3 and abs(c.i - (c.W - 1) / 2.0) < 0.6:
            tone += 0.8
        return pick(GARDEN["leaf"], tone)

    def paint_stem_pale(self, c):
        tone = self.std(c, "stem_pale", base=4.2, noise=0.15, blob=0.2, up=0.9, down=1.0)
        return pick(GARDEN["stem_pale"], tone)

    def paint_moth_wing(self, c):
        """翅：翅脈（放射の暗い線）と、まん中の目玉のような丸い模様（顔のように見える）"""
        cx, cy = (c.W - 1) * 0.55, (c.H - 1) * 0.45
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 4.6 - r * 0.8 + (self.tex(c, 970 + self.eid(c)) - 0.5) * 0.3
        if 0.28 < r < 0.42:
            tone -= 2.4
        elif r <= 0.28:
            tone += 0.9
        if c.W >= 6 and (c.i * 3 + c.j) % 7 == 0:
            tone -= 0.9
        rgb = pick(GARDEN["moth_wing"], tone)
        return (*rgb[:3], 235)

    def paint_moth_body(self, c):
        tone = self.std(c, "moth_body", base=3.8, noise=0.35, blob=0.2, up=0.8, down=0.9)
        if c.j % 2 == 0:
            tone += 0.4
        return pick(GARDEN["moth_body"], tone)

    def paint_thorn_dark(self, c):
        """蔓：ねじれた筋と、ところどころの明るい棘の先"""
        tone = self.std(c, "thorn_dark", base=3.6, noise=0.3, blob=0.3, up=0.9, down=1.0)
        if (c.i + c.j * 2) % 5 == 0:
            tone -= 0.7
        if hsh(c.i, c.j, 980 + self.eid(c)) > 0.93:
            tone += 1.8
        return pick(GARDEN["thorn_dark"], tone)

    def paint_rose_red(self, c):
        return self._petal(c, "rose_red", 3.6)

    def paint_garden_wood(self, c):
        """木：縦の木目"""
        tone = self.std(c, "garden_wood", base=4.0, noise=0.2, blob=0.3, up=1.0, down=1.0)
        if (c.i + int(hsh(c.j // 4, 955) * 3)) % 4 == 0:
            tone -= 0.6
        return pick(GARDEN["garden_wood"], tone)

    def paint_glow_pollen(self, c):
        return self._glow(c, "glow_pollen", 991)

    def paint_glow_petal(self, c):
        return self._glow(c, "glow_petal", 992)

    def paint_glow_white(self, c):
        return self._glow(c, "glow_white", 993)


def blossom(g, bone, cx, cy, cz, petals=5, size=2, mat="petal_pink", center="glow_pollen", tilt=0.0, prefix="p"):
    """小さな花（花びらを放射に並べ、まん中に芯）"""
    for k in range(petals):
        a = k * 360.0 / petals
        g.cube(bone, "%s_petal_%d" % (prefix, k), (cx - size / 2.0, cy, cz - size * 1.5), (size, 1, size), mat,
               rot=(tilt, a, 0), pivot=(cx, cy, cz))
    g.cube(bone, "%s_core" % prefix, (cx - 0.5, cy + 0.3, cz - 0.5), (1, 1, 1), center, glow=True, inflate=0.1)


# ================================================================ 庭師人形

def build_garden_doll():
    g = GardenGeo("garden_doll", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2, 11, 0), parent="root")
    g.bone("leg_left", (2, 11, 0), parent="root")
    g.bone("body", (0, 11, 0), parent="root")
    g.bone("head", (0, 23, 0), parent="body")
    g.bone("hat", (0, 31, 0), parent="head")
    g.bone("arm_right", (-5, 21, 0), parent="body")
    g.bone("shears", (-6, 12, -1), parent="arm_right")
    g.bone("blade_a", (-6, 14, -2), parent="shears")
    g.bone("blade_b", (-6, 14, -2), parent="shears")
    g.bone("arm_left", (5, 21, 0), parent="body")
    # 脚（陶器。関節の継ぎ目）・小さな木の靴
    g.cube("leg_right", "leg_r", (-3.5, 1, -1.5), (3, 10, 3), "porcelain", tags={"joint": True})
    g.cube("leg_left", "leg_l", (0.5, 1, -1.5), (3, 10, 3), "porcelain", tags={"joint": True})
    g.cube("leg_right", "shoe_r", (-3.8, 0, -2.2), (3, 2, 4), "garden_wood", inflate=0.1)
    g.cube("leg_left", "shoe_l", (0.8, 0, -2.2), (3, 2, 4), "garden_wood", inflate=0.1)
    # 胴（生成りの服・緑の前掛け）
    g.cube("body", "dress", (-4, 11, -2.5), (8, 12, 5), "cloth_cream", tags={"folds": True})
    g.cube("body", "skirt", (-4.5, 9, -3), (9, 5, 6), "cloth_cream", tags={"folds": True})
    g.cube("body", "apron", (-3.5, 9, -3.2), (7, 11, 1), "apron_green", tags={"pocket": True})
    g.cube("body", "strap", (-3.5, 20, -3.2), (7, 1, 6), "apron_green")
    g.cube("body", "collar", (-3, 22, -2.8), (6, 1, 5), "petal_white")
    # 頭（陶器の顔。黒い目と、頬の桃色）
    g.cube("head", "face", (-3.5, 23, -3.5), (7, 8, 7), "porcelain", tags={"crack": True})
    g.cube("head", "eye_r", (-2.5, 27, -3.7), (1, 1, 1), "null_void")
    g.cube("head", "eye_l", (1.5, 27, -3.7), (1, 1, 1), "null_void")
    g.cube("head", "cheek_r", (-3, 25.5, -3.6), (1, 1, 1), "petal_pink")
    g.cube("head", "cheek_l", (2, 25.5, -3.6), (1, 1, 1), "petal_pink")
    # 麦わらの帽子と、花
    g.cube("hat", "brim", (-6, 30, -6), (12, 1, 12), "hat_straw")
    g.cube("hat", "crown", (-3.5, 31, -3.5), (7, 3, 7), "hat_straw")
    g.cube("hat", "band", (-3.6, 31, -3.6), (7, 1, 7), "petal_pink", inflate=0.05)
    blossom(g, "hat", 3.0, 32.5, -3.0, petals=5, size=2, prefix="hat")
    # 腕
    g.cube("arm_right", "arm_r", (-7, 13, -1.5), (3, 9, 3), "porcelain", tags={"joint": True})
    g.cube("arm_left", "arm_l", (4, 13, -1.5), (3, 9, 3), "porcelain", tags={"joint": True})
    # 大きな剪定鋏（刃2枚と、木の柄）
    g.cube("shears", "grip", (-7, 9, -3), (2, 5, 2), "garden_wood")
    g.cube("blade_a", "blade_a", (-6.5, 14, -3), (1, 14, 2), "shear_steel", rot=(0, 0, 6), pivot=(-6, 14, -2), tags={"edge": "left"})
    g.cube("blade_b", "blade_b", (-6.5, 14, -3), (1, 14, 2), "shear_steel", rot=(0, 0, -6), pivot=(-6, 14, -2), tags={"edge": "right"})
    g.cube("shears", "pivot_pin", (-7, 13.5, -3.5), (2, 1, 3), "sky_gold")
    return g


def garden_doll_anims():
    snip = {
        "blade_a": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, 20], 0.75: [0, 0, -4], 1.0: [0, 0, 0]}},
        "blade_b": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, -20], 0.75: [0, 0, 4], 1.0: [0, 0, 0]}},
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-80, 0, -10], 0.75: [-50, 0, 10], 1.0: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "head": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, 6], 3.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, -2], 3.0: [0, 0, 0]}},
            "blade_a": {"rotation": {0: [0, 0, 0], 2.6: [0, 0, 0], 2.8: [0, 0, 10], 3.0: [0, 0, 0]}},
            "blade_b": {"rotation": {0: [0, 0, 0], 2.6: [0, 0, 0], 2.8: [0, 0, -10], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [22, 0, 0], 0.5: [-22, 0, 0], 1.0: [22, 0, 0]}},
            "leg_left": {"rotation": {0: [-22, 0, 0], 0.5: [22, 0, 0], 1.0: [-22, 0, 0]}},
            "arm_left": {"rotation": {0: [-16, 0, 0], 0.5: [16, 0, 0], 1.0: [-16, 0, 0]}},
            "head": {"rotation": {0: [0, 0, -4], 0.5: [0, 0, 4], 1.0: [0, 0, -4]}},
        }),
        "attack": once(1.0, snip),
        "skill_shears": once(1.0, snip),
        # 踏みこみ刈り：身を低くして、鋏を前へ突き出す
        "skill_lunge": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [25, 0, 0], 1.3: [35, 0, 0], 1.6: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-60, 0, 0], 1.2: [-95, 0, 0], 1.6: [0, 0, 0]}},
            "blade_a": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 24], 1.2: [0, 0, -4], 1.6: [0, 0, 0]}},
            "blade_b": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, -24], 1.2: [0, 0, 4], 1.6: [0, 0, 0]}},
        }),
        # 剪定の嵐：鋏を開いて、ぐるりと回る
        "skill_spin": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.4: [0, 0, 0], 1.8: [0, 720, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, -80], 1.8: [0, 0, -80]}},
            "blade_a": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 30], 1.8: [0, 0, 30]}},
            "blade_b": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, -30], 1.8: [0, 0, -30]}},
        }),
        "skill_call": once(1.4, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.4: [-160, 0, 10], 0.6: [-150, 0, -10], 0.8: [-160, 0, 10], 1.4: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.4: [-20, 0, 0], 1.4: [0, 0, 0]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [80, 0, 0]}, "position": {0: [0, 0, 0], 1.2: [0, -8, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.2: [0, 40, 30]}},
            "hat": {"position": {0: [0, 0, 0], 0.8: [0, 3, -4], 1.4: [0, -6, -8]}},
        }, hold=True),
    }
    return {"animation.garden_doll." + k: v for k, v in t.items()}


# ================================================================ 記憶喰いの蝶

def build_memory_moth():
    g = GardenGeo("memory_moth", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 8, 0), parent="root")
    g.bone("wing_ru", (-1, 9, -1), parent="body")
    g.bone("wing_lu", (1, 9, -1), parent="body")
    g.bone("wing_rd", (-1, 8, 1), parent="body")
    g.bone("wing_ld", (1, 8, 1), parent="body")
    g.bone("antenna", (0, 10, -3), parent="body")
    g.cube("body", "thorax", (-1.5, 7, -3), (3, 3, 4), "moth_body")
    g.cube("body", "abdomen", (-1, 6.5, 1), (2, 2, 6), "moth_body")
    g.cube("body", "head", (-1.5, 7.5, -5), (3, 2, 2), "moth_body")
    g.cube("body", "eye_r", (-1.7, 8, -5.1), (1, 1, 1), "glow_petal", glow=True)
    g.cube("body", "eye_l", (0.7, 8, -5.1), (1, 1, 1), "glow_petal", glow=True)
    # 翅（上の翅は大きく、下の翅は丸い。厚み1の板）
    g.cube("wing_ru", "wing_ru", (-14, 9, -8), (13, 1, 10), "moth_wing")
    g.cube("wing_lu", "wing_lu", (1, 9, -8), (13, 1, 10), "moth_wing")
    g.cube("wing_rd", "wing_rd", (-10, 8, 1), (9, 1, 8), "moth_wing")
    g.cube("wing_ld", "wing_ld", (1, 8, 1), (9, 1, 8), "moth_wing")
    for side, x in (("r", -1), ("l", 0)):
        g.cube("antenna", "ant_%s" % side, (x, 9.5, -9), (1, 1, 5), "moth_body", rot=(25, -15 if side == "r" else 15, 0),
               pivot=(x + 0.5, 10, -4))
        g.cube("antenna", "ant_tip_%s" % side, (x - 0.5 if side == "r" else x + 0.5, 11.4, -9.6), (1, 1, 1), "glow_petal", glow=True)
    return g


def memory_moth_anims():
    flap = lambda period, amp: {  # noqa: E731
        "wing_ru": {"rotation": {0: [0, 0, amp], period / 2: [0, 0, -amp * 0.6], period: [0, 0, amp]}},
        "wing_lu": {"rotation": {0: [0, 0, -amp], period / 2: [0, 0, amp * 0.6], period: [0, 0, -amp]}},
        "wing_rd": {"rotation": {0: [0, 0, amp * 0.8], period / 2: [0, 0, -amp * 0.5], period: [0, 0, amp * 0.8]}},
        "wing_ld": {"rotation": {0: [0, 0, -amp * 0.8], period / 2: [0, 0, amp * 0.5], period: [0, 0, -amp * 0.8]}},
    }
    t = {
        "idle": loop(1.0, {**flap(1.0, 30), "body": {"position": {0: [0, 0, 0], 0.5: [0, 0.8, 0], 1.0: [0, 0, 0]}}}),
        "walk": loop(0.5, flap(0.5, 40)),
        "attack": once(0.8, flap(0.8, 50)),
        "skill_needle": once(1.0, {**flap(1.0, 50), "body": {"rotation": {0: [0, 0, 0], 0.7: [-20, 0, 0], 1.0: [0, 0, 0]}}}),
        # 記憶喰い：翅を大きく開いたまま、ふるえる
        "skill_devour": once(2.2, {
            "wing_ru": {"rotation": {0: [0, 0, 0], 0.3: [0, 0, 45], 2.0: [0, 0, 40], 2.2: [0, 0, 0]}},
            "wing_lu": {"rotation": {0: [0, 0, 0], 0.3: [0, 0, -45], 2.0: [0, 0, -40], 2.2: [0, 0, 0]}},
            "wing_rd": {"rotation": {0: [0, 0, 0], 0.3: [0, 0, 35], 2.0: [0, 0, 30], 2.2: [0, 0, 0]}},
            "wing_ld": {"rotation": {0: [0, 0, 0], 0.3: [0, 0, -35], 2.0: [0, 0, -30], 2.2: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.5: [0, 0.3, 0], 0.6: [0, -0.3, 0], 0.7: [0, 0.3, 0], 2.2: [0, 0, 0]}},
            "antenna": {"rotation": {0: [0, 0, 0], 0.3: [-30, 0, 0], 2.2: [0, 0, 0]}},
        }),
        "skill_storm": once(1.6, {**flap(0.4, 60), "body": {"rotation": {0: [0, 0, 0], 1.6: [0, 360, 0]}}}),
        "death": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 160]}, "position": {0: [0, 0, 0], 1.2: [0, -6, 0]}},
            "wing_ru": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 60]}},
            "wing_lu": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, -60]}},
        }, hold=True),
    }
    return {"animation.memory_moth." + k: v for k, v in t.items()}


# ================================================================ 棘の残響

def build_thorn_echo():
    g = GardenGeo("thorn_echo", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("roots", (0, 2, 0), parent="root")
    g.bone("body", (0, 8, 0), parent="root")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("arm_right", (-5, 21, 0), parent="body")
    g.bone("whip_right", (-9, 12, 0), parent="arm_right")
    g.bone("arm_left", (5, 21, 0), parent="body")
    g.bone("whip_left", (9, 12, 0), parent="arm_left")
    # 根（地面に広がる蔓）
    for k in range(6):
        a = k * 60.0
        g.cube("roots", "root_%d" % k, (-0.5, 0, -8), (1, 1, 7), "thorn_dark", rot=(0, a, 0), pivot=(0, 0.5, 0))
    # 胴（ねじれた蔓の束）
    for k in range(5):
        a = k * 72.0
        g.cube("body", "vine_%d" % k, (-1.5, 2, -3.5), (2, 20, 2), "thorn_dark", rot=(0, a, 8), pivot=(0, 12, 0))
    g.cube("body", "core", (-2.5, 10, -2.5), (5, 12, 5), "thorn_dark")
    # 胸の、枯れかけの花
    blossom(g, "body", 0, 17, -3.2, petals=5, size=2, mat="rose_red", center="glow_petal", tilt=-90, prefix="chest")
    # 頭（閉じかけの薔薇）
    g.cube("head", "bud", (-3, 23, -3), (6, 7, 6), "rose_red")
    for k in range(4):
        g.cube("head", "sepal_%d" % k, (-0.5, 22, -4.5), (1, 4, 2), "leaf", rot=(-20, k * 90.0, 0), pivot=(0, 23, 0))
    g.cube("head", "glint", (-1, 26, -3.2), (2, 2, 1), "glow_petal", glow=True)
    # 腕（棘の鞭）
    g.cube("arm_right", "arm_r", (-8, 12, -1.5), (3, 10, 3), "thorn_dark")
    g.cube("arm_left", "arm_l", (5, 12, -1.5), (3, 10, 3), "thorn_dark")
    for side, bone, x in (("r", "whip_right", -9.5), ("l", "whip_left", 7.5)):
        for k in range(4):
            g.cube(bone, "whip_%s_%d" % (side, k), (x, 10 - k * 3, -1), (2, 3, 2), "thorn_dark", inflate=-0.1 * k)
            g.cube(bone, "spike_%s_%d" % (side, k), (x + (2 if side == "l" else -1), 10.5 - k * 3, -0.5), (1, 1, 1), "rose_red")
    return g


def thorn_echo_anims():
    lash = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-140, 0, -30], 0.9: [-20, 0, 20], 1.2: [0, 0, 0]}},
        "whip_right": {"rotation": {0: [0, 0, 0], 0.6: [-30, 0, 0], 0.9: [40, 0, 0], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.6: [0, 20, 0], 0.9: [0, -25, 0], 1.2: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "body": {"rotation": {0: [0, 0, -3], 1.5: [0, 0, 3], 3.0: [0, 0, -3]}},
            "whip_right": {"rotation": {0: [0, 0, 0], 1.5: [10, 0, 0], 3.0: [0, 0, 0]}},
            "whip_left": {"rotation": {0: [0, 0, 0], 1.5: [-10, 0, 0], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.5: [0, 15, 0], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.4, {
            "body": {"rotation": {0: [0, 0, -6], 0.7: [0, 0, 6], 1.4: [0, 0, -6]}},
            "roots": {"rotation": {0: [0, 0, 0], 0.7: [0, 20, 0], 1.4: [0, 0, 0]}},
        }),
        "attack": once(1.2, lash),
        "skill_lash": once(1.2, lash),
        # 棘の檻：両腕を地面へ突き立てる
        "skill_cage": once(1.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-60, 0, 0], 1.0: [30, 0, 0], 1.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-60, 0, 0], 1.0: [30, 0, 0], 1.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [25, 0, 0], 1.4: [0, 0, 0]}},
        }),
        "skill_thicket": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -150], 1.2: [0, 0, -40], 1.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 150], 1.2: [0, 0, 40], 1.6: [0, 0, 0]}},
            "head": {"scale": {0: [1, 1, 1], 0.8: [1.3, 1.3, 1.3], 1.2: [1, 1, 1]}},
        }),
        "death": once(1.6, {
            "body": {"scale": {0: [1, 1, 1], 1.4: [1.2, 0.1, 1.2]}, "position": {0: [0, 0, 0], 1.4: [0, -6, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [60, 0, 0]}},
        }, hold=True),
    }
    return {"animation.thorn_echo." + k: v for k, v in t.items()}


# ================================================================ 白い花

def build_white_bloom():
    g = GardenGeo("white_bloom", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("stem", (0, 0, 0), parent="root")
    g.bone("flower", (0, 16, 0), parent="stem")
    g.cube("stem", "stalk", (-1, 0, -1), (2, 16, 2), "stem_pale")
    for k, (y, a) in enumerate(((3, 30), (7, 210), (11, 120))):
        g.cube("stem", "leaf_%d" % k, (-0.5, y, -5), (1, 1, 5), "stem_pale", rot=(20, a, 0), pivot=(0, y, 0))
    for k in range(7):
        g.cube("flower", "petal_%d" % k, (-1.5, 16, -6.5), (3, 1, 6), "petal_white", rot=(-30, k * 360.0 / 7, 0), pivot=(0, 16.5, 0))
    for k in range(5):
        g.cube("flower", "inner_%d" % k, (-1, 16.8, -4), (2, 1, 4), "petal_white", rot=(-55, k * 72.0 + 36, 0), pivot=(0, 17, 0))
    g.cube("flower", "heart", (-1.5, 16.5, -1.5), (3, 2, 3), "glow_white", glow=True)
    return g


def white_bloom_anims():
    t = {
        "idle": loop(4.0, {
            "stem": {"rotation": {0: [0, 0, -3], 2.0: [0, 0, 3], 4.0: [0, 0, -3]}},
            "flower": {"rotation": {0: [0, 0, 0], 4.0: [0, 60, 0]}},
        }),
        "walk": loop(4.0, {"stem": {"rotation": {0: [0, 0, -3], 2.0: [0, 0, 3], 4.0: [0, 0, -3]}}}),
        "attack": once(1.0, {"flower": {"scale": {0: [1, 1, 1], 0.6: [1.3, 1, 1.3], 1.0: [1, 1, 1]}}}),
        # 白い吐息：花が後ろへ反り、前へ吐く
        "skill_breath": once(1.4, {
            "stem": {"rotation": {0: [0, 0, 0], 0.9: [20, 0, 0], 1.1: [-15, 0, 0], 1.4: [0, 0, 0]}},
            "flower": {"scale": {0: [1, 1, 1], 0.9: [0.8, 1, 0.8], 1.1: [1.5, 1, 1.5], 1.4: [1, 1, 1]}},
        }),
        "death": once(1.6, {
            "stem": {"rotation": {0: [0, 0, 0], 1.4: [70, 0, 0]}},
            "flower": {"scale": {0: [1, 1, 1], 1.4: [0.3, 0.3, 0.3]}},
        }, hold=True),
    }
    return {"animation.white_bloom." + k: v for k, v in t.items()}


# ================================================================ 庭守りの人形ハナモリ

def build_hanamori():
    g = GardenGeo("hanamori", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("skirt", (0, 18, 0), parent="root")
    g.bone("body", (0, 18, 0), parent="root")
    g.bone("head", (0, 36, 0), parent="body")
    g.bone("hat", (0, 45, 0), parent="head")
    g.bone("hat_buds", (0, 47, 0), parent="hat")
    g.bone("crown", (0, 47, 0), parent="hat")
    g.bone("crown_white", (0, 47, 0), parent="hat")
    g.bone("arm_right", (-7, 34, 0), parent="body")
    g.bone("shears", (-8, 20, -1), parent="arm_right")
    g.bone("blade_a", (-8, 22, -2), parent="shears")
    g.bone("blade_b", (-8, 22, -2), parent="shears")
    g.bone("arm_left", (7, 34, 0), parent="body")
    # 長いすそ（脚は見えない。下へ広がる3段）
    for k, (w, h, y) in enumerate(((16, 6, 0), (14, 6, 6), (12, 7, 12))):
        g.cube("skirt", "skirt_%d" % k, (-w / 2.0, y, -w / 2.0 + 1), (w, h, w - 2), "cloth_cream", tags={"folds": True})
    g.cube("skirt", "hem", (-8.5, 0, -7.5), (17, 1, 15), "apron_green")
    # 胴（生成りの服・緑の前掛け・白い襟・金の留め具）
    g.cube("body", "torso", (-5, 18, -3.5), (10, 17, 7), "cloth_cream", tags={"folds": True})
    g.cube("body", "apron", (-4.5, 4, -6.5), (9, 28, 1), "apron_green", tags={"pocket": True})
    g.cube("body", "pocket", (-3.5, 12, -6.8), (7, 4, 1), "apron_green", tags={"pocket": True})
    g.cube("body", "collar", (-4.5, 34, -3.6), (9, 2, 7), "petal_white")
    g.cube("body", "brooch", (-1, 32, -4), (2, 2, 1), "sky_gold")
    # 頭（陶器の顔。閉じた目の線と、頬の桃色）
    g.cube("head", "face", (-4.5, 36, -4.5), (9, 10, 9), "porcelain", tags={"crack": True})
    g.cube("head", "eyelid_r", (-3.5, 41, -4.7), (2, 1, 1), "null_void")
    g.cube("head", "eyelid_l", (1.5, 41, -4.7), (2, 1, 1), "null_void")
    g.cube("head", "cheek_r", (-3.5, 39, -4.6), (1, 1, 1), "petal_pink")
    g.cube("head", "cheek_l", (2.5, 39, -4.6), (1, 1, 1), "petal_pink")
    g.cube("head", "hair", (-5, 40, -2), (10, 7, 7), "hat_straw")
    # つばの広い帽子
    g.cube("hat", "brim", (-11, 45, -11), (22, 1, 22), "hat_straw")
    g.cube("hat", "crown_base", (-5, 46, -5), (10, 4, 10), "hat_straw")
    g.cube("hat", "ribbon", (-5.1, 46, -5.1), (10, 1, 10), "apron_green", inflate=0.05)
    # 帽子の花：つぼみ（第1段階）・満開（第2段階）・白く枯れた花（第3段階）
    for k in range(6):
        a = math.radians(k * 60.0)
        x, z = math.cos(a) * 6.5, math.sin(a) * 6.5
        g.cube("hat_buds", "bud_%d" % k, (x - 1, 46, z - 1), (2, 3, 2), "leaf")
        g.cube("hat_buds", "bud_tip_%d" % k, (x - 0.5, 49, z - 0.5), (1, 1, 1), "petal_pink")
        blossom(g, "crown", x, 47, z, petals=5, size=3, mat="petal_pink", center="glow_pollen", prefix="cr%d" % k)
        blossom(g, "crown_white", x, 46.5, z, petals=5, size=3, mat="petal_white", center="glow_white", tilt=25, prefix="cw%d" % k)
    # 腕
    g.cube("arm_right", "arm_r", (-9.5, 21, -2), (4, 13, 4), "porcelain", tags={"joint": True})
    g.cube("arm_left", "arm_l", (5.5, 21, -2), (4, 13, 4), "porcelain", tags={"joint": True})
    g.cube("arm_right", "cuff_r", (-9.8, 21, -2.3), (4, 2, 4), "petal_white", inflate=0.2)
    g.cube("arm_left", "cuff_l", (5.8, 21, -2.3), (4, 2, 4), "petal_white", inflate=0.2)
    # 大きな剪定鋏（刃2枚・金の柄）
    g.cube("shears", "grip_a", (-9, 12, -3), (2, 9, 2), "sky_gold")
    g.cube("shears", "grip_b", (-7, 12, -3), (2, 9, 2), "sky_gold")
    g.cube("blade_a", "blade_a", (-8.5, 22, -3.5), (1, 26, 3), "shear_steel", rot=(0, 0, 5), pivot=(-8, 22, -2), tags={"edge": "left"})
    g.cube("blade_b", "blade_b", (-8.5, 22, -3.5), (1, 26, 3), "shear_steel", rot=(0, 0, -5), pivot=(-8, 22, -2),
           tags={"edge": "right"})
    g.cube("shears", "pin", (-9.5, 21, -4), (3, 2, 4), "sky_gold")
    return g


def hanamori_anims():
    snip = {
        "blade_a": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, 22], 0.8: [0, 0, -4], 1.0: [0, 0, 0]}},
        "blade_b": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, -22], 0.8: [0, 0, 4], 1.0: [0, 0, 0]}},
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-75, 0, -10], 0.8: [-40, 0, 10], 1.0: [0, 0, 0]}},
    }
    open_shears = {
        "blade_a": {"rotation": {0: [0, 0, 0], 0.4: [0, 0, 28]}},
        "blade_b": {"rotation": {0: [0, 0, 0], 0.4: [0, 0, -28]}},
    }
    t = {
        "idle": loop(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, -2], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 5], 4.0: [0, 0, 0]}},
            "skirt": {"rotation": {0: [0, 0, 0], 2.0: [0, 4, 0], 4.0: [0, 0, 0]}},
            "crown": {"rotation": {0: [0, 0, 0], 4.0: [0, 90, 0]}},
        }),
        "walk": loop(1.6, {
            "skirt": {"rotation": {0: [0, -6, 0], 0.8: [0, 6, 0], 1.6: [0, -6, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.4: [0, 0.6, 0], 0.8: [0, 0, 0], 1.2: [0, 0.6, 0], 1.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [-12, 0, 0], 0.8: [12, 0, 0], 1.6: [-12, 0, 0]}},
        }),
        "attack": once(1.0, snip),
        "skill_snip": once(1.0, snip),
        # 大刈り：鋏を開いて、横へ大きく薙ぐ
        "skill_mow": once(1.8, {
            **open_shears,
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [-90, 60, 0], 1.5: [-60, -90, 0], 1.8: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.2: [0, 40, 0], 1.5: [0, -55, 0], 1.8: [0, 0, 0]}},
        }),
        # 生け垣：鋏を地面へ突き立てる
        "skill_hedge": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, 0], 1.6: [-30, 0, 0], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.6: [30, 0, 0], 2.0: [0, 0, 0]}},
        }),
        "skill_vine": once(1.4, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-100, -20, 0], 1.0: [-90, 10, 0], 1.4: [0, 0, 0]}},
        }),
        "skill_throw": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-160, 0, 0], 1.2: [-40, 0, 0], 1.6: [0, 0, 0]}},
            "shears": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 0], 1.3: [0, 360, 0], 1.6: [0, 360, 0]}},
        }),
        # 剪定：鋏を高く構え、開いたまま待つ
        "skill_prune": once(4.0, {
            **open_shears,
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-150, 0, -20], 3.6: [-150, 0, -20], 3.8: [-40, 0, 10], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [15, 0, 0], 4.0: [0, 0, 0]}},
        }),
        "skill_twin": once(5.0, {
            **open_shears,
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-90, 0, -60], 4.6: [-90, 0, -60], 5.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-90, 0, 60], 4.6: [-90, 0, 60], 5.0: [0, 0, 0]}},
        }),
        "skill_seeds": once(1.6, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-60, 0, 30], 1.0: [-120, 0, -20], 1.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, -30, 0], 1.6: [0, 0, 0]}},
        }),
        "skill_storm": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.8: [0, 720, 0]}},
            "skirt": {"rotation": {0: [0, 0, 0], 1.8: [0, 720, 0]}, "scale": {0: [1, 1, 1], 1.2: [1.3, 1, 1.3], 1.8: [1, 1, 1]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.4: [0, 0, -80], 1.6: [0, 0, -80], 1.8: [0, 0, 0]}},
        }),
        "skill_final": once(6.4, {
            **open_shears,
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-175, 0, 0], 6.0: [-175, 0, 0], 6.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-150, 0, 20], 6.0: [-150, 0, 20], 6.4: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.0: [0, 3, 0], 6.0: [0, 3, 0], 6.4: [0, 0, 0]}},
        }),
        "stagger": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [28, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -6, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-10, 0, 20]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 15]}},
        }, hold=True),
        "rise": once(1.0, {"body": {"rotation": {0: [28, 0, 0], 1.0: [0, 0, 0]}, "position": {0: [0, -6, 0], 1.0: [0, 0, 0]}}}),
        "death": once(2.4, {
            "body": {"rotation": {0: [0, 0, 0], 2.0: [75, 0, 0]}, "position": {0: [0, 0, 0], 2.0: [0, -14, 0]}},
            "shears": {"position": {0: [0, 0, 0], 1.0: [0, -10, -4]}, "rotation": {0: [0, 0, 0], 1.0: [80, 0, 0]}},
            "hat": {"position": {0: [0, 0, 0], 1.6: [0, 4, -6], 2.4: [0, -10, -10]}},
        }, hold=True),
    }
    return {"animation.hanamori." + k: v for k, v in t.items()}


MODELS = [
    (build_garden_doll, garden_doll_anims),
    (build_memory_moth, memory_moth_anims),
    (build_thorn_echo, thorn_echo_anims),
    (build_white_bloom, white_bloom_anims),
    (build_hanamori, hanamori_anims),
]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(GardenPainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "garden_doll": dict(scale=7.0, center=(0, 16, 0), size=(240, 280)),
        "memory_moth": dict(scale=8.0, center=(0, 8, 0), size=(260, 220)),
        "thorn_echo": dict(scale=6.5, center=(0, 15, 0), size=(240, 280)),
        "white_bloom": dict(scale=10.0, center=(0, 10, 0), size=(220, 260)),
        "hanamori": dict(scale=4.2, center=(0, 26, 0), size=(280, 340)),
    }
    poses = {
        "garden_doll": {"arm_right": ((-80, 0, -10),), "blade_a": ((0, 0, 22),), "blade_b": ((0, 0, -22),)},
        "memory_moth": {"wing_ru": ((0, 0, 45),), "wing_lu": ((0, 0, -45),), "wing_rd": ((0, 0, 35),), "wing_ld": ((0, 0, -35),)},
        "thorn_echo": {"arm_right": ((-140, 0, -30),), "whip_right": ((-30, 0, 0),)},
        "white_bloom": {"stem": ((20, 0, 0),)},
        "hanamori": {"arm_right": ((-150, 0, -20),), "blade_a": ((0, 0, 28),), "blade_b": ((0, 0, -28),)},
    }
    variants = {"hanamori": [("crown", "crown_white"), ("hat_buds", "crown_white"), ("hat_buds", "crown")]}
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        hide_sets = [()]
        if name in variants:
            hide_sets = [tuple(v) for v in variants[name]]
        for hide in hide_sets:
            base_pose = {b: ((0, 0, 0), 0.001) for b in hide}
            shown = posed(g, base_pose) if base_pose else g
            for yaw, pitch in ((150, 14), (-30, 14)):
                tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
            tiles.append(render_many([(posed(g, {**base_pose, **poses[name]}), tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (36, 40, 48, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・技の形。ハナモリは つぼみ／満開／白く枯れた花冠）", fill=(235, 235, 220),
                               font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (26, 28, 34, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "garden_models_check.png")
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
