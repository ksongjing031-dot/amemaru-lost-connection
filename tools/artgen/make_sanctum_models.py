"""18階「神域の神殿」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月7日【補完】）。

  python3 tools/artgen/make_sanctum_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の18階：白と金の大神殿。雑魚は白の神殿騎士・誓約の石像・沈黙の司祭・光喰い。ボスは問いかけの像（NULLの投影体）。
NULLのデザイン（0-A 4章）：白い長衣・目鼻のない白い面に細い一本の線（∅の斜線）・背に壊れた環の欠片の光輪・白と淡い灰とかすかな金。
作るもの（ファイルの名前は敵のIDと同じ）:
  temple_knight  白の神殿騎士：白い鎧に金のふち。兜の覗き窓だけが暗い。右手に長い剣（sword）、左手に大盾（shield_down：おろした盾・
                 shield_up：前に構えた盾。Java が切りかえる）。神殿騎士団長も同じ形（1.6倍。兜の金の羽根 plume を出す）
  doubt_shadow   白い影：白の神殿騎士と同じ形を、半ば透ける白で塗ったもの（ボスの疑いの型）
  oath_statue    誓約の石像：灰白の石の大きな像。両手を組んで眠る（moss：眠っている間の苔）。目覚めると目が光る（eyes）
  silent_priest  沈黙の司祭：灰白の長衣・頭巾・口をふさぐ白い面。右手に鎖の香炉（censer）。沈黙の大司祭は、白と金の高い冠（mitre）
  light_eater    光喰い：白い膜の傘（bell）と、中で弱くまたたく芯（core）・垂れる4本の膜の帯（tendril_*）。金箔をかかえた光喰いは
                 金箔（gilt）、大いなる光喰いは膜の冠（crown）
  inquirer       問いかけの像：白い大理石の長衣（足はなく、すそが浮く）・目鼻のない白い面に細い一本の線・背に壊れた環の光輪（halo）・
                 金の天秤（scales_down：胸の前・scales_up：頭の上に掲げる。Java が切りかえる）・第3段階のひび（cracks）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_garden_models import GARDEN, GardenGeo, GardenPainter  # noqa: E402
from make_sky_models import SKY  # noqa: E402
from make_temple_models import TEMPLE  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

SANCTUM = {
    # 灰白の長衣（司祭。音を吸う、くすんだ白）
    "robe_ash": ramp("#4A4C52", "#5E6168", "#757880", "#8D9098", "#A6A9B0", "#C0C3C8", "#DADCE0"),
    # 白い布（騎士の陣羽織）
    "tabard_white": ramp("#7C7E84", "#979A9F", "#B1B4B8", "#C9CBCE", "#DDDFE1", "#EDEEEF", "#FBFBFB"),
    # 誓約の石（灰白。ざらついた石）
    "oath_stone": ramp("#3C3B38", "#53524E", "#6B6965", "#83817C", "#9C9A94", "#B6B3AD", "#CFCCC6"),
    # 苔（眠る石像のくぼみ）
    "moss": ramp("#1E2C16", "#28391C", "#334724", "#40572E", "#4F693A", "#627E4A", "#7A965E"),
    # 光喰いの膜（白に、うすい紫の影。半ば透ける）
    "eater_skin": ramp("#5A5266", "#706880", "#88809A", "#A29AB2", "#BCB6CA", "#D6D2E0", "#F0EEF5"),
    # 白い面（問いかけの像。つるりとした白）
    "face_white": ramp("#8A8E96", "#A2A6AE", "#BABEC4", "#D0D3D8", "#E2E4E8", "#F0F1F3", "#FDFDFD"),
    # 光る：かすかな金・淡い白・弱くまたたく芯（くすんだ紫白）
    "glow_halo_gold": ramp("#8A6A2A", "#A8843A", "#C49E4E", "#DAB86A", "#ECD08E", "#F8E6B8", "#FFF8E8"),
    "glow_pale": ramp("#9AA6B8", "#AEB8C8", "#C2CAD6", "#D4DAE3", "#E4E8EE", "#F1F4F7", "#FFFFFF"),
    "glow_dim": ramp("#5C5470", "#6E6684", "#827A98", "#9890AC", "#AEA8C0", "#C6C2D4", "#E0DEE8"),
}
for _k, _v in SANCTUM.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class SanctumGeo(GardenGeo):
    pass


class SanctumPainter(GardenPainter):
    def ramp(self, name):
        return SANCTUM.get(name) or super().ramp(name)

    def paint_robe_ash(self, c):
        """灰白の長衣：縦のひだ（folds：3ピクセルごとの溝）。すそ（hem：下のふち）は少し暗い"""
        tone = self.std(c, "robe_ash", base=4.2, noise=0.15, blob=0.3, up=0.9, down=1.0)
        if c.el.tags.get("folds") and abs(float(c.n[1])) < 0.6 and c.i % 3 == 1:
            tone -= 0.7
        if c.el.tags.get("hem") and c.edge_dist().get("bottom", 9) <= 1 and abs(float(c.n[1])) < 0.6:
            tone -= 0.8
        return pick(SANCTUM["robe_ash"], tone)

    def paint_tabard_white(self, c):
        """白い陣羽織：ふち1ピクセルは金（trim）"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0:
            return pick(SKY["sky_gold"], 4.6)
        tone = self.std(c, "tabard_white", base=4.6, noise=0.12, blob=0.25, up=0.8, down=1.0)
        if c.j % 4 == 3 and abs(float(c.n[1])) < 0.6:
            tone -= 0.4
        return pick(SANCTUM["tabard_white"], tone)

    def paint_oath_stone(self, c):
        """誓約の石：ざらついた灰白。ところどころ欠け（暗い粒）"""
        tone = self.std(c, "oath_stone", base=4.2, noise=0.35, blob=0.4, up=1.0, down=1.1, specks=0.04)
        if c.el.tags.get("carved") and abs(float(c.n[1])) < 0.6 and c.j % 5 == 2:
            tone -= 0.9
        return pick(SANCTUM["oath_stone"], tone)

    def paint_moss(self, c):
        tone = self.std(c, "moss", base=3.8, noise=0.4, blob=0.4, up=1.0, down=1.0)
        if hsh(c.i, c.j, 1801 + self.eid(c)) < 0.18:
            return None
        return pick(SANCTUM["moss"], tone)

    def paint_eater_skin(self, c):
        """光喰いの膜：うす紫の白。まだらに透ける。ふちは明るい"""
        d = c.edge_dist()
        tone = 4.6 + (self.blob(c, 2.0, 1802 + self.eid(c)) - 0.5) * 1.0 + (1.0 if min(d.values()) == 0 else 0.0)
        rgb = pick(SANCTUM["eater_skin"], tone)
        alpha = 215 if min(d.values()) == 0 else 165 + int(self.tex(c, 1803) * 40)
        return (*rgb[:3], alpha)

    def paint_face_white(self, c):
        """白い面：つるりとした白。表（前）の面に、右上から左下への細い一本の線（slash。∅の斜線）"""
        tone = 5.2 + (self.tex(c, 1804) - 0.5) * 0.12 + self.bevel(c, up=0.4, down=0.9)
        if c.el.tags.get("slash") and float(c.n[2]) < -0.5 and c.W >= 6 and c.H >= 6:
            cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
            if abs((c.i - cx) + (c.j - cy)) < 0.6 and abs(c.i - cx) < c.W * 0.36:
                return pick(GARDEN["petal_white"], 0.6)
        return pick(SANCTUM["face_white"], tone)

    def paint_white_marble(self, c):
        """白い大理石（問いかけの像の長衣）：神殿の大理石より明るい白。灰のすじと、衣のひだ（folds）"""
        return pick(TEMPLE["marble"], self._marble(c, "marble", 5.0))

    def paint_glow_halo_gold(self, c):
        return self._glow(c, "glow_halo_gold", 1811)

    def paint_glow_pale(self, c):
        return self._glow(c, "glow_pale", 1812)

    def paint_glow_dim(self, c):
        return self._glow(c, "glow_dim", 1813)


class ShadowPainter(SanctumPainter):
    """白い影：どの材も、半ば透ける白に（ふちは明るく、面のまん中は薄い）。覗き窓だけは淡く光る"""

    def __call__(self, c):
        d = c.edge_dist()
        tone = 5.0 + (1.0 if min(d.values()) == 0 else 0.0) + (self.tex(c, 1820) - 0.5) * 0.4
        rgb = pick(SANCTUM["glow_pale"], tone)
        return (*rgb[:3], 220 if min(d.values()) == 0 else 140)


# ================================================================ 白の神殿騎士（と、白い影）

def build_temple_knight(name="temple_knight"):
    g = SanctumGeo(name, 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2, 12, 0), parent="root")
    g.bone("leg_left", (2, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 26, 0), parent="body")
    g.bone("plume", (0, 34, 0), parent="head")
    g.bone("arm_right", (-6, 24, 0), parent="body")
    g.bone("sword", (-7, 13, -3), parent="arm_right")
    g.bone("arm_left", (6, 24, 0), parent="body")
    g.bone("shield_down", (9, 16, 0), parent="arm_left")
    g.bone("shield_up", (3, 20, -6), parent="body")
    # 脚（すね当てと、金のふちの靴）
    g.cube("leg_right", "greave_r", (-4, 1, -2), (4, 11, 4), "sky_plate")
    g.cube("leg_left", "greave_l", (0, 1, -2), (4, 11, 4), "sky_plate", inflate=0.02)
    g.cube("leg_right", "boot_r", (-4.3, 0, -2.6), (4, 2, 5), "sky_gold", inflate=0.05)
    g.cube("leg_left", "boot_l", (0.3, 0, -2.6), (4, 2, 5), "sky_gold", inflate=0.05)
    # 胴（白い胸当て・白い陣羽織・金の帯）
    g.cube("body", "breast", (-4.5, 13, -3), (9, 13, 6), "sky_plate", tags={"trim": True})
    g.cube("body", "tabard", (-3.5, 6, -3.4), (7, 16, 1), "tabard_white", tags={"trim": True})
    g.cube("body", "tabard_back", (-3.5, 6, 2.4), (7, 16, 1), "tabard_white", tags={"trim": True})
    g.cube("body", "belt", (-5, 13, -3.3), (10, 2, 6.6), "sky_gold")
    g.cube("body", "pauldron_r", (-7.5, 22, -3), (4, 4, 6), "sky_plate")
    g.cube("body", "pauldron_l", (3.5, 22, -3), (4, 4, 6), "sky_plate")
    # 兜（覗き窓だけが暗い。顔はない）
    g.cube("head", "helm", (-4, 26, -4), (8, 9, 8), "sky_plate", tags={"trim": True})
    g.cube("head", "visor", (-3, 30, -4.2), (6, 1, 1), "null_void")
    g.cube("head", "crest", (-0.5, 35, -3), (1, 2, 7), "sky_gold")
    g.cube("plume", "plume", (-1, 36, -1), (2, 5, 8), "feather_white", rot=(-20, 0, 0), pivot=(0, 36, 0))
    g.cube("plume", "plume_tip", (-0.5, 39, 5), (1, 3, 2), "sky_gold", rot=(-20, 0, 0), pivot=(0, 36, 0))
    # 腕
    g.cube("arm_right", "arm_r", (-8, 14, -2), (3, 10, 4), "sky_plate")
    g.cube("arm_left", "arm_l", (5, 14, -2), (3, 10, 4), "sky_plate")
    g.cube("arm_right", "gauntlet_r", (-8.3, 13, -2.3), (3, 3, 4), "sky_gold", inflate=0.1)
    g.cube("arm_left", "gauntlet_l", (5.3, 13, -2.3), (3, 3, 4), "sky_gold", inflate=0.1)
    # 長い剣（白い刃・金の鍔）
    g.cube("sword", "hilt", (-7, 10, -4), (1, 4, 1), "sky_gold")
    g.cube("sword", "pommel", (-7.25, 9.2, -4.25), (1.5, 1, 1.5), "sky_gold")
    g.cube("sword", "guard", (-8.5, 14, -4.5), (4, 1, 2), "sky_gold")
    g.cube("sword", "blade", (-7.25, 15, -4.25), (1.5, 18, 1.5), "shear_steel", tags={"edge": "left"})
    g.cube("sword", "tip", (-7, 33, -4), (1, 1.5, 1), "shear_steel")
    # 大盾：おろした盾（左わき）と、前に構えた盾（同じ形。Java が切りかえる）
    g.cube("shield_down", "shield_d", (8.5, 8, -5), (1.5, 15, 10), "sky_plate", tags={"trim": True})
    g.cube("shield_down", "boss_d", (9.6, 14, -1), (0.6, 3, 2), "sky_gold")
    g.cube("shield_up", "shield_u", (-5, 12, -7.5), (10, 15, 1.5), "sky_plate", tags={"trim": True})
    g.cube("shield_up", "boss_u", (-1, 18, -8.1), (2, 3, 0.6), "sky_gold")
    return g


def temple_knight_anims(name="temple_knight"):
    slash = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-120, 0, -20], 0.75: [-20, 0, 30], 1.0: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 20, 0], 0.75: [0, -25, 0], 1.0: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, -1.5], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.5: [0, 8, 0], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
            "arm_right": {"rotation": {0: [-12, 0, 0], 0.5: [12, 0, 0], 1.0: [-12, 0, 0]}},
        }),
        "attack": once(1.0, slash),
        "skill_slash": once(1.0, slash),
        # 突き：剣を引いて、まっすぐ前へ
        "skill_thrust": once(1.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-60, 0, 0], 1.0: [-95, 0, 0], 1.4: [0, 0, 0]},
                          "position": {0: [0, 0, 0], 0.8: [0, 0, 3], 1.0: [0, 0, -4], 1.4: [0, 0, 0]}},
            "sword": {"rotation": {0: [0, 0, 0], 0.8: [-80, 0, 0], 1.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [15, 0, 0], 1.4: [0, 0, 0]}},
        }),
        "skill_guard": once(0.6, {"arm_left": {"rotation": {0: [0, 0, 0], 0.3: [-40, 0, 0], 0.6: [0, 0, 0]}}}),
        # 白い突撃：身を低く、盾を前に
        "skill_charge": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [25, 0, 0], 1.6: [30, 0, 0], 1.8: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [-90, 0, 0], 1.8: [0, 0, 0]}},
        }),
        "skill_call": once(1.4, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.4: [-170, 0, 10], 1.0: [-170, 0, 10], 1.4: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.4: [-25, 0, 0], 1.4: [0, 0, 0]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [-80, 0, 0]}, "position": {0: [0, 0, 0], 1.2: [0, -9, 0]}},
            "sword": {"rotation": {0: [0, 0, 0], 0.8: [60, 0, 40]}},
        }, hold=True),
    }
    return {"animation.%s.%s" % (name, k): v for k, v in t.items()}


# ================================================================ 誓約の石像

def build_oath_statue():
    g = SanctumGeo("oath_statue", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 0, 0), parent="root")
    g.bone("head", (0, 32, 0), parent="body")
    g.bone("eyes", (0, 36, -4), parent="head")
    g.bone("arm_right", (-8, 29, 0), parent="body")
    g.bone("arm_left", (8, 29, 0), parent="body")
    g.bone("moss", (0, 0, 0), parent="body")
    # 長い衣（下ほど広い2段）と、胴
    g.cube("body", "robe_low", (-7, 0, -5), (14, 12, 10), "oath_stone", tags={"carved": True})
    g.cube("body", "robe_mid", (-6, 12, -4.5), (12, 10, 9), "oath_stone", tags={"carved": True})
    g.cube("body", "chest", (-6.5, 22, -4), (13, 10, 8), "oath_stone")
    g.cube("body", "sash", (-6.8, 20, -4.3), (13.6, 2, 8.6), "sky_gold", inflate=0.05)
    # 頭（削れた顔。頭巾のような石の帽子）
    g.cube("head", "face", (-4, 32, -4), (8, 9, 8), "marble", tags={"faceless": True})
    g.cube("head", "cowl", (-4.5, 38, -4.5), (9, 4, 9), "oath_stone")
    g.cube("eyes", "eye_r", (-2.5, 36, -4.25), (1.5, 1, 0.5), "glow_halo_gold", glow=True)
    g.cube("eyes", "eye_l", (1, 36, -4.25), (1.5, 1, 0.5), "glow_halo_gold", glow=True)
    # 太い腕と、大きな拳（眠っている間は、胸の前で組む）
    g.cube("arm_right", "arm_r", (-11, 17, -2.5), (5, 13, 5), "oath_stone")
    g.cube("arm_left", "arm_l", (6, 17, -2.5), (5, 13, 5), "oath_stone")
    g.cube("arm_right", "fist_r", (-11.5, 12, -3), (6, 6, 6), "oath_stone", tags={"carved": True})
    g.cube("arm_left", "fist_l", (5.5, 12, -3), (6, 6, 6), "oath_stone", tags={"carved": True})
    # 苔（眠っている間だけ。肩と衣のすそ）
    g.cube("moss", "moss_sh_r", (-8, 31.5, -3), (4, 1, 6), "moss")
    g.cube("moss", "moss_sh_l", (4, 31.5, -2), (4, 1, 5), "moss")
    g.cube("moss", "moss_hem", (-7.3, 0, -5.3), (14.6, 3, 10.6), "moss")
    return g


def oath_statue_anims():
    t = {
        "idle": loop(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 1], 4.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-35, 25, 0], 4.0: [-35, 25, 0]}},
            "arm_left": {"rotation": {0: [-35, -25, 0], 4.0: [-35, -25, 0]}},
        }),
        "walk": loop(2.0, {
            "body": {"rotation": {0: [0, 0, -4], 1.0: [0, 0, 4], 2.0: [0, 0, -4]},
                     "position": {0: [0, 0, 0], 0.5: [0, 0.6, 0], 1.0: [0, 0, 0], 1.5: [0, 0.6, 0], 2.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-10, 0, 0], 1.0: [10, 0, 0], 2.0: [-10, 0, 0]}},
            "arm_left": {"rotation": {0: [10, 0, 0], 1.0: [-10, 0, 0], 2.0: [10, 0, 0]}},
        }),
        "attack": once(1.1, {"arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-120, 0, 0], 0.85: [-10, 0, 0], 1.1: [0, 0, 0]}}}),
        "skill_punch": once(1.1, {"arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-120, 0, 0], 0.85: [-10, 0, 0], 1.1: [0, 0, 0]}}}),
        # 石の拳：両腕を高く上げ、地面へ打ちおろす
        "skill_fist": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, 10], 1.3: [-20, 0, 0], 1.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, -10], 1.3: [-20, 0, 0], 1.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [-10, 0, 0], 1.3: [20, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 誓約の鎖：片腕をまっすぐ前へ伸ばす
        "skill_chain": once(1.4, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-90, 0, 0], 1.2: [-90, 0, 0], 1.4: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [10, 0, 0], 1.4: [0, 0, 0]}},
        }),
        # 目覚め：組んだ手をほどき、頭を上げる
        "wake": once(1.2, {
            "arm_right": {"rotation": {0: [-35, 25, 0], 1.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [-35, -25, 0], 1.2: [0, 0, 0]}},
            "head": {"rotation": {0: [25, 0, 0], 1.2: [0, 0, 0]}},
        }),
        "death": once(1.8, {
            "body": {"scale": {0: [1, 1, 1], 1.6: [1.1, 0.15, 1.1]}, "position": {0: [0, 0, 0], 1.6: [0, -4, 0]}},
            "head": {"position": {0: [0, 0, 0], 1.0: [0, -8, -6]}},
        }, hold=True),
    }
    return {"animation.oath_statue." + k: v for k, v in t.items()}


# ================================================================ 沈黙の司祭

def build_silent_priest():
    g = SanctumGeo("silent_priest", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("robe", (0, 0, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 25, 0), parent="body")
    g.bone("mitre", (0, 33, 0), parent="head")
    g.bone("arm_right", (-5, 23, 0), parent="body")
    g.bone("censer", (-6, 12, -2), parent="arm_right")
    g.bone("arm_left", (5, 23, 0), parent="body")
    # 長衣（すそが広い）
    g.cube("robe", "robe_low", (-5.5, 0, -4), (11, 7, 8), "robe_ash", tags={"folds": True, "hem": True})
    g.cube("robe", "robe_mid", (-4.5, 7, -3.5), (9, 6, 7), "robe_ash", tags={"folds": True})
    g.cube("body", "torso", (-4, 12, -2.5), (8, 12, 5), "robe_ash", tags={"folds": True})
    g.cube("body", "stole", (-1.5, 6, -3.0), (3, 17, 1), "tabard_white", tags={"trim": True})
    # 頭巾と、口をふさぐ白い面（目の所だけ、細い暗がり）
    g.cube("head", "hood", (-4, 25, -3.5), (8, 9, 8), "robe_ash")
    g.cube("head", "face", (-3, 25.5, -3.7), (6, 6, 1), "mask_white")
    g.cube("head", "eye_slit", (-2.5, 29.5, -3.9), (5, 0.6, 0.4), "null_void")
    g.cube("head", "seal", (-1.5, 26.5, -3.95), (3, 1, 0.3), "glow_pale", glow=True)
    # 沈黙の大司祭の冠（白と金の高い冠）
    g.cube("mitre", "mitre", (-2.5, 33, -2.5), (5, 6, 5), "tabard_white", tags={"trim": True})
    g.cube("mitre", "mitre_band", (-2.6, 33, -2.6), (5.2, 1, 5.2), "sky_gold", inflate=0.05)
    g.cube("mitre", "mitre_gem", (-0.5, 36, -2.8), (1, 1, 0.4), "glow_halo_gold", glow=True)
    # 腕（長い袖）
    g.cube("arm_right", "sleeve_r", (-7, 14, -2), (3, 10, 4), "robe_ash", tags={"hem": True})
    g.cube("arm_left", "sleeve_l", (4, 14, -2), (3, 10, 4), "robe_ash", tags={"hem": True})
    # 鎖の香炉
    for k in range(4):
        g.cube("censer", "chain_%d" % k, (-6.3, 9 + k * 1.2, -2.3), (0.6, 1, 0.6), "silver_plate")
    g.cube("censer", "bowl", (-7.5, 5.5, -3.5), (3, 3, 3), "sky_gold")
    g.cube("censer", "ember", (-7, 8.3, -3), (2, 0.5, 2), "glow_pale", glow=True)
    return g


def silent_priest_anims():
    swing = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-70, 0, 20], 0.75: [-10, 0, -10], 1.0: [0, 0, 0]}},
        "censer": {"rotation": {0: [0, 0, 0], 0.5: [-60, 0, 0], 0.75: [40, 0, 0], 1.0: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "censer": {"rotation": {0: [0, 0, -12], 1.5: [0, 0, 12], 3.0: [0, 0, -12]}},
            "head": {"rotation": {0: [8, 0, 0], 1.5: [12, 0, 0], 3.0: [8, 0, 0]}},
            "robe": {"rotation": {0: [0, -2, 0], 1.5: [0, 2, 0], 3.0: [0, -2, 0]}},
        }),
        "walk": loop(1.6, {
            "robe": {"rotation": {0: [0, -6, 0], 0.8: [0, 6, 0], 1.6: [0, -6, 0]}},
            "censer": {"rotation": {0: [-15, 0, 0], 0.8: [15, 0, 0], 1.6: [-15, 0, 0]}},
        }),
        "attack": once(1.0, swing),
        "skill_censer": once(1.0, swing),
        # 沈黙の祈り：両手を胸の前で合わせ、頭を垂れる
        "skill_hush": once(1.8, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-70, 30, 0], 1.6: [-70, 30, 0], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-70, -30, 0], 1.6: [-70, -30, 0], 1.8: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [30, 0, 0], 1.8: [0, 0, 0]}},
        }),
        # 白い祈祷：両手を高く上げる
        "skill_mend": once(2.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-160, 0, -20], 2.4: [-160, 0, -20], 2.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-160, 0, 20], 2.4: [-160, 0, 20], 2.6: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [-25, 0, 0], 2.6: [0, 0, 0]}},
        }),
        # 静寂の鐘：香炉を大きく回す
        "skill_bell": once(2.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-100, 0, 0], 2.0: [-100, 0, 0], 2.2: [0, 0, 0]}},
            "censer": {"rotation": {0: [0, 0, 0], 2.0: [0, 720, 0]}},
        }),
        "death": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.4: [70, 0, 0]}, "position": {0: [0, 0, 0], 1.4: [0, -8, 0]}},
            "robe": {"scale": {0: [1, 1, 1], 1.4: [1.2, 0.3, 1.2]}},
        }, hold=True),
    }
    return {"animation.silent_priest." + k: v for k, v in t.items()}


# ================================================================ 光喰い

def build_light_eater():
    g = SanctumGeo("light_eater", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("bell", (0, 10, 0), parent="root")
    g.bone("core", (0, 10, 0), parent="bell")
    g.bone("crown", (0, 16, 0), parent="bell")
    g.bone("gilt", (0, 4, 0), parent="bell")
    for k in range(4):
        g.bone("tendril_%d" % k, (math.cos(k * math.pi / 2) * 3.0, 6, math.sin(k * math.pi / 2) * 3.0), parent="bell")
    # 膜の傘（3段）
    g.cube("bell", "dome_top", (-3, 14, -3), (6, 3, 6), "eater_skin")
    g.cube("bell", "dome_mid", (-5, 10, -5), (10, 4, 10), "eater_skin")
    g.cube("bell", "dome_rim", (-6, 7, -6), (12, 3, 12), "eater_skin")
    # 弱くまたたく芯
    g.cube("core", "core", (-2, 3.5, -2), (4, 4, 4), "glow_dim", glow=True)
    g.cube("core", "core_glint", (-1, 4.5, -2.2), (2, 2, 0.3), "glow_pale", glow=True)
    # 垂れる膜の帯
    for k in range(4):
        x, z = math.cos(k * math.pi / 2) * 3.0, math.sin(k * math.pi / 2) * 3.0
        g.cube("tendril_%d" % k, "tendril_%d_a" % k, (x - 1, 1, z - 0.5), (2, 6, 1), "eater_skin", rot=(0, -k * 90.0, 0),
               pivot=(x, 6, z))
        g.cube("tendril_%d" % k, "tendril_%d_b" % k, (x - 0.5, -4, z - 0.5), (1, 5, 1), "eater_skin", rot=(0, -k * 90.0, 0),
               pivot=(x, 6, z))
    # 大いなる光喰いの膜の冠
    for k in range(6):
        a = k * 60.0
        g.cube("crown", "spike_%d" % k, (-0.5, 16, -5.5), (1, 4, 2), "eater_skin", rot=(-25, a, 0), pivot=(0, 16, 0))
    # 金箔をかかえた光喰いの金箔
    g.cube("gilt", "leaf", (-2.5, 3, -2.5), (5, 0.5, 5), "glow_halo_gold", glow=True)
    return g


def light_eater_anims():
    sway = lambda period, amp: {  # noqa: E731
        "tendril_%d" % k: {"rotation": {0: [amp, 0, 0], period / 2: [-amp, 0, 0], period: [amp, 0, 0]}} for k in range(4)
    }
    t = {
        "idle": loop(2.0, {**sway(2.0, 12), "bell": {"position": {0: [0, 0, 0], 1.0: [0, 1, 0], 2.0: [0, 0, 0]},
                                                    "scale": {0: [1, 1, 1], 1.0: [1.05, 0.95, 1.05], 2.0: [1, 1, 1]}},
                           "core": {"scale": {0: [1, 1, 1], 0.5: [0.8, 0.8, 0.8], 1.0: [1, 1, 1], 1.5: [0.7, 0.7, 0.7], 2.0: [1, 1, 1]}}}),
        "walk": loop(1.0, {**sway(1.0, 20), "bell": {"scale": {0: [1, 1, 1], 0.5: [1.1, 0.9, 1.1], 1.0: [1, 1, 1]}}}),
        "attack": once(0.8, {"bell": {"scale": {0: [1, 1, 1], 0.4: [0.8, 1.2, 0.8], 0.8: [1, 1, 1]}}}),
        "skill_needle": once(1.0, {"bell": {"rotation": {0: [0, 0, 0], 0.6: [-20, 0, 0], 1.0: [0, 0, 0]}}}),
        # 光喰らい：傘をひろげて、膜を前へ伸ばす
        "skill_devour": once(2.0, {
            "bell": {"scale": {0: [1, 1, 1], 0.4: [1.35, 0.8, 1.35], 1.8: [1.3, 0.85, 1.3], 2.0: [1, 1, 1]},
                     "rotation": {0: [0, 0, 0], 0.4: [-25, 0, 0], 2.0: [0, 0, 0]}},
            "core": {"scale": {0: [1, 1, 1], 1.0: [1.6, 1.6, 1.6], 2.0: [1, 1, 1]}},
            **{"tendril_%d" % k: {"rotation": {0: [0, 0, 0], 0.4: [-70, 0, 0], 1.8: [-60, 0, 0], 2.0: [0, 0, 0]}} for k in range(4)},
        }),
        "skill_veil": once(2.0, {
            "bell": {"scale": {0: [1, 1, 1], 0.8: [1.6, 0.6, 1.6], 1.4: [1.6, 0.6, 1.6], 2.0: [1, 1, 1]}},
            "core": {"scale": {0: [1, 1, 1], 1.0: [0.3, 0.3, 0.3], 2.0: [1, 1, 1]}},
        }),
        "death": once(1.4, {
            "bell": {"scale": {0: [1, 1, 1], 1.2: [1.6, 0.1, 1.6]}, "position": {0: [0, 0, 0], 1.2: [0, -6, 0]}},
            "core": {"scale": {0: [1, 1, 1], 0.6: [1.8, 1.8, 1.8], 1.2: [0.1, 0.1, 0.1]}},
        }, hold=True),
    }
    return {"animation.light_eater." + k: v for k, v in t.items()}


# ================================================================ 問いかけの像

def scales(g, bone, cx, cy, cz, prefix):
    """金の天秤（まん中の柱・横の梁・吊りひも・二つの皿）"""
    g.cube(bone, prefix + "_post", (cx - 0.5, cy - 6, cz - 0.5), (1, 8, 1), "sky_gold")
    g.cube(bone, prefix + "_beam", (cx - 9, cy + 1, cz - 0.5), (18, 1, 1), "sky_gold")
    g.cube(bone, prefix + "_knob", (cx - 1, cy + 2, cz - 1), (2, 2, 2), "glow_halo_gold", glow=True)
    for side, sx in (("l", cx + 8), ("r", cx - 8)):
        for k in range(3):
            g.cube(bone, "%s_cord_%s_%d" % (prefix, side, k), (sx - 0.25, cy - 2 - k * 1.2, cz - 0.25), (0.5, 1.2, 0.5), "sky_gold")
        g.cube(bone, "%s_pan_%s" % (prefix, side), (sx - 2.5, cy - 5.6, cz - 2.5), (5, 1, 5), "sky_gold")
        g.cube(bone, "%s_pan_rim_%s" % (prefix, side), (sx - 2.5, cy - 4.8, cz - 2.5), (5, 0.6, 5), "glow_halo_gold", glow=True,
               inflate=-0.05)


def build_inquirer():
    g = SanctumGeo("inquirer", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("robe", (0, 4, 0), parent="root")
    g.bone("body", (0, 22, 0), parent="root")
    g.bone("head", (0, 44, 0), parent="body")
    g.bone("halo", (0, 50, 7), parent="body")
    g.bone("arm_right", (-8, 41, 0), parent="body")
    g.bone("arm_left", (8, 41, 0), parent="body")
    g.bone("scales_down", (0, 30, -8), parent="body")
    g.bone("scales_up", (0, 64, -3), parent="body")
    g.bone("cracks", (0, 22, 0), parent="body")
    # 長衣のすそ（足はなく、下ほど細く浮く。3段）
    for k, (w, h, y) in enumerate(((10, 6, 4), (13, 6, 10), (15, 7, 16))):
        g.cube("robe", "robe_%d" % k, (-w / 2.0, y, -w / 2.0 + 1), (w, h, w - 2), "white_marble", tags={"folds": True})
    g.cube("robe", "hem_glow", (-4.5, 3.4, -3.5), (9, 0.6, 7), "glow_pale", glow=True)
    # 胴（大理石の長衣・金の帯・胸の ∅ の紋）
    g.cube("body", "torso", (-6, 22, -4), (12, 20, 8), "white_marble", tags={"folds": True})
    g.cube("body", "belt", (-6.3, 27, -4.3), (12.6, 2, 8.6), "sky_gold")
    g.cube("body", "emblem_bg", (-3, 32, -4.4), (6, 6, 0.4), "null_void")
    g.cube("body", "emblem", (-3, 32, -4.6), (6, 6, 0.3), "null_emblem", glow=True)
    g.cube("body", "shawl", (-7, 39, -4.5), (14, 3, 9), "white_marble", tags={"folds": True})
    # 頭（頭巾と、目鼻のない白い面に細い一本の線）
    g.cube("head", "hood", (-5.5, 43, -4), (11, 12, 10), "white_marble", tags={"folds": True})
    g.cube("head", "mask", (-4, 44, -4.6), (8, 9, 1), "face_white", tags={"slash": True})
    # 背の光輪（壊れた環の欠片。ところどころ欠ける）
    n = 20
    for k in range(n):
        if k in (4, 5, 13):
            continue
        a = k * 2 * math.pi / n
        x, y = math.cos(a) * 13.0, 50 + math.sin(a) * 13.0
        g.cube("halo", "ring_%d" % k, (x - 2, y - 0.75, 6.5), (4, 1.5, 1), "glow_halo_gold", glow=True,
               rot=(0, 0, math.degrees(a) + 90), pivot=(x, y, 7))
    # 腕（長い袖）
    g.cube("arm_right", "sleeve_r", (-11, 28, -3), (4, 14, 5), "white_marble", tags={"folds": True})
    g.cube("arm_left", "sleeve_l", (7, 28, -3), (4, 14, 5), "white_marble", tags={"folds": True})
    g.cube("arm_right", "hand_r", (-10.5, 26, -3.5), (3, 3, 3), "face_white")
    g.cube("arm_left", "hand_l", (7.5, 26, -3.5), (3, 3, 3), "face_white")
    # 天秤：胸の前（ふだん）と、頭の上（天秤の問い・問いのとき）
    scales(g, "scales_down", 0, 30, -8, "sd")
    scales(g, "scales_up", 0, 64, -3, "su")
    # 第3段階のひび（衣と面に走る、細い暗い線）
    for k, (x, y, z, w, h, rz) in enumerate(((-4, 30, -4.4, 1, 7, 25), (2, 24, -4.4, 1, 6, -30), (-1, 47, -4.8, 1, 5, 40),
                                            (5, 36, -4.4, 1, 5, -15), (-5.8, 16, -6.6, 1, 5, 20))):
        g.cube("cracks", "crack_%d" % k, (x, y, z), (w, h, 0.2), "null_void", rot=(0, 0, rz), pivot=(x + 0.5, y + h / 2.0, z))
    return g


def inquirer_anims():
    palm = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-100, 0, -30], 0.75: [-30, 0, 20], 1.0: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 15, 0], 0.75: [0, -20, 0], 1.0: [0, 0, 0]}},
    }
    float_y = {"root": {"position": {0: [0, 0, 0], 2.0: [0, 1.2, 0], 4.0: [0, 0, 0]}}}
    t = {
        "idle": loop(4.0, {
            **float_y,
            "halo": {"rotation": {0: [0, 0, 0], 4.0: [0, 0, 90]}},
            "robe": {"rotation": {0: [0, -3, 0], 2.0: [0, 3, 0], 4.0: [0, -3, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 4], 4.0: [0, 0, 0]}},
        }),
        "walk": loop(3.0, {
            "root": {"position": {0: [0, 0, 0], 1.5: [0, 1.5, 0], 3.0: [0, 0, 0]}},
            "robe": {"rotation": {0: [8, 0, 0], 1.5: [12, 0, 0], 3.0: [8, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 3.0: [0, 0, 90]}},
        }),
        "attack": once(1.0, palm),
        "skill_palm": once(1.0, palm),
        # 白い裁き：片手を前へまっすぐ伸ばす
        "skill_verdict": once(1.8, {
            "arm_left": {"rotation": {0: [0, 0, 0], 1.2: [-90, 0, 0], 1.6: [-95, 0, 0], 1.8: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.2: [10, 0, 0], 1.8: [0, 0, 0]}},
        }),
        # 誓いの輪：両腕をひろげる
        "skill_ring": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, -100], 1.8: [0, 0, -100], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 100], 1.8: [0, 0, 100], 2.0: [0, 0, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 1.2: [1.4, 1.4, 1.4], 2.0: [1, 1, 1]}},
        }),
        "skill_hush": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-60, 30, 0], 1.4: [-60, 30, 0], 1.6: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [25, 0, 0], 1.6: [0, 0, 0]}},
        }),
        "skill_chase": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 天秤の問い：天秤を頭の上に掲げたまま（scales_up を出すのは Java）
        "skill_scales": once(5.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-175, 0, 10], 5.2: [-175, 0, 10], 5.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-175, 0, -10], 5.2: [-175, 0, -10], 5.6: [0, 0, 0]}},
            "scales_up": {"rotation": {0: [0, 0, 0], 1.6: [0, 0, 6], 2.6: [0, 0, -6], 3.6: [0, 0, 6], 4.6: [0, 0, -4], 5.6: [0, 0, 0]}},
            "root": {"position": {0: [0, 0, 0], 0.6: [0, 3, 0], 5.2: [0, 3, 0], 5.6: [0, 0, 0]}},
        }),
        # 問い：浮かび上がり、両手をひらく
        "skill_question": once(15.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, -50], 14.4: [-40, 0, -50], 15.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, 50], 14.4: [-40, 0, 50], 15.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [12, 0, 0], 15.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 15.0: [0, 0, 360]}},
        }),
        "skill_apart": once(1.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, -90], 1.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, 90], 1.4: [0, 0, 0]}},
        }),
        "skill_thread": once(1.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-90, 20, 0], 1.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-90, -20, 0], 1.4: [0, 0, 0]}},
        }),
        "skill_trust": once(4.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-120, 0, -20], 3.8: [-120, 0, -20], 4.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-15, 0, 0], 4.2: [0, 0, 0]}},
        }),
        "skill_doubt": once(1.6, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-60, 0, 40], 1.0: [-100, 0, -30], 1.6: [0, 0, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 0.8: [0.6, 0.6, 0.6], 1.6: [1, 1, 1]}},
        }),
        "stagger": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [24, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -6, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 10]}},
        }, hold=True),
        "rise": once(1.0, {"body": {"rotation": {0: [24, 0, 0], 1.0: [0, 0, 0]}, "position": {0: [0, -6, 0], 1.0: [0, 0, 0]}}}),
        "death": once(2.6, {
            "body": {"rotation": {0: [0, 0, 0], 2.2: [20, 0, 0]}, "position": {0: [0, 0, 0], 2.2: [0, -10, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 1.2: [1.5, 1.5, 1.5], 2.0: [0.1, 0.1, 0.1]}},
            "scales_down": {"rotation": {0: [0, 0, 0], 1.4: [0, 0, 25]}},
        }, hold=True),
    }
    return {"animation.inquirer." + k: v for k, v in t.items()}


MODELS = [
    (build_temple_knight, temple_knight_anims, SanctumPainter),
    (lambda: build_temple_knight("doubt_shadow"), lambda: temple_knight_anims("doubt_shadow"), ShadowPainter),
    (build_oath_statue, oath_statue_anims, SanctumPainter),
    (build_silent_priest, silent_priest_anims, SanctumPainter),
    (build_light_eater, light_eater_anims, SanctumPainter),
    (build_inquirer, inquirer_anims, SanctumPainter),
]


def build_all(repo):
    out = {}
    for build, anim, painter in MODELS:
        g = build()
        g.pack()
        frames = g.paint(painter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "temple_knight": dict(scale=6.5, center=(0, 18, 0), size=(240, 300)),
        "doubt_shadow": dict(scale=6.5, center=(0, 18, 0), size=(240, 300)),
        "oath_statue": dict(scale=5.0, center=(0, 21, 0), size=(240, 300)),
        "silent_priest": dict(scale=7.0, center=(0, 17, 0), size=(240, 300)),
        "light_eater": dict(scale=9.0, center=(0, 8, 0), size=(240, 260)),
        "inquirer": dict(scale=3.6, center=(0, 36, 0), size=(300, 380)),
    }
    poses = {
        "temple_knight": {"arm_right": ((-120, 0, -20),)},
        "doubt_shadow": {"arm_right": ((-120, 0, -20),)},
        "oath_statue": {"arm_right": ((-170, 0, 10),), "arm_left": ((-170, 0, -10),)},
        "silent_priest": {"arm_right": ((-70, 30, 0),), "arm_left": ((-70, -30, 0),), "head": ((30, 0, 0),)},
        "light_eater": {"bell": ((-25, 0, 0), 1.0)},
        "inquirer": {"arm_right": ((-175, 0, 10),), "arm_left": ((-175, 0, -10),)},
    }
    variants = {
        "temple_knight": [("shield_up", "plume"), ("shield_down",)],
        "doubt_shadow": [("shield_up", "plume")],
        "oath_statue": [("eyes",), ("moss",)],
        "silent_priest": [("mitre",), ()],
        "light_eater": [("crown", "gilt"), ("gilt",)],
        "inquirer": [("scales_up", "cracks"), ("scales_down",)],
    }
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        for hide in variants.get(name, [()]):
            base_pose = {b: ((0, 0, 0), 0.001) for b in hide}
            shown = posed(g, base_pose) if base_pose else g
            for yaw, pitch in ((150, 14), (-30, 14)):
                tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
            pose = dict(base_pose)
            for b, v in poses[name].items():
                if b not in hide:
                    pose[b] = v
            tiles.append(render_many([(posed(g, pose), tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (36, 40, 48, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・技の形。組ごとに見せるボーンが違う）", fill=(235, 235, 220),
                               font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (26, 28, 34, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "sanctum_models_check.png")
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
