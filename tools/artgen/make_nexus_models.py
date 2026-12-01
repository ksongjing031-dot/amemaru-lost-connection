"""15階「召喚装置の中枢」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_nexus_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の15階：光る回路の大空洞に浮かぶ巨大な環状装置（異界観測環）。ロストの侵食は、NULLの力が直接及ぶ（白く、無音）。
雑魚は断絶の刃（白い刃の人形。仲間をつなぐ線を切る）・無垢の歩哨（白い幾何学の兵）・観測装置の暴走体。ボスは断絶の執行者（白い仮面の
長身の処刑人。千年分の切れた糸でできた外套、両手に白い大鋏、胸に「∅」の紋）。第3章の色の上に、この階は白（NULLの白）と青緑の回路。
作るもの（ファイルの名前は敵のIDと同じ）:
  severing_blade    断絶の刃：切れた糸で上から吊られた、白い磁器の人形。顔はなく、両腕の先が細い刃（blade_right・blade_left）。
                    頭と肩の上に、ぷつりと切れた吊り糸（strings）
  innocent_sentry   無垢の歩哨：白い立方体の胴に、八面体の頭（head）。頭の上に細い白い輪（halo）。右手に白い長槍（spear）
  runaway_observer  観測装置の暴走体：黒い鋼の箱に、青緑に光る大きなレンズ（lens）。まわりを観測の輪（gimbal）が回る。下に針の口
  executor          断絶の執行者：白い仮面（mask）と、糸の頭巾。千年分の切れた糸の外套（cloak）。両手に白い大鋏（shear_right・
                    shear_left。刃の片方 *_jaw が開く）。胸に「∅」の紋。白い鎧（armor）は、全断絶の絆がそろうと崩れ、ひびの入った
                    かけら（armor_broken）になる
  executor_cage     孤立の檻：白い糸を編んだ鳥かご。上に結び目（knot）。開くと、糸がほどけて広がる（open）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_lab_models import LabGeo, LabPainter  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

NEXUS = {
    # 白い磁器の人形の肌（少し青い影）
    "porcelain": ramp("#5E6670", "#7A838E", "#98A1AB", "#B5BDC6", "#CED5DC", "#E3E8ED", "#F6F8FA"),
    # 吊り糸・檻の糸（白。半ば透ける）
    "thread": ramp("#8C96A2", "#A3ACB7", "#B8C0CA", "#CCD3DB", "#DEE3E9", "#EDF0F4", "#FAFBFC"),
    # 白い鋼の刃（片側のふちが光る）
    "shear_steel": ramp("#56606C", "#717C88", "#8E99A5", "#ABB5BF", "#C6CED6", "#DEE4EA", "#F4F7FA"),
    # 無垢の歩哨の白（角のくっきりした、継ぎ目のない白）
    "sentry_white": ramp("#6C747E", "#868E98", "#A0A8B1", "#BAC1C9", "#D2D8DE", "#E6EAEE", "#F8FAFB"),
    # 観測装置の黒い鋼（青緑の回路の筋）
    "observer_shell": ramp("#0C1014", "#13191E", "#1B232A", "#242E36", "#2E3A44", "#3A4854", "#485866"),
    # 執行者の衣（灰がかった白）
    "executor_garb": ramp("#3E444C", "#535A63", "#69717B", "#808892", "#98A0A9", "#B1B8C0", "#CBD1D7"),
    # 千年分の切れた糸の外套（白から灰。縦の糸の筋。すそはちぎれて透ける）
    "cloak_thread": ramp("#5C636C", "#747C86", "#8E96A0", "#A8B0B9", "#C1C8D0", "#D8DDE3", "#EEF1F4"),
    # 白い仮面（つるりとした白）
    "mask_white": ramp("#7C858F", "#979FA9", "#B2B9C2", "#CBD1D8", "#E0E5EA", "#F0F3F6", "#FFFFFF"),
    # 白い鎧の板（ひびの入ったかけらも）
    "executor_plate": ramp("#5A626C", "#747D88", "#909AA4", "#ADB6BF", "#C8CFD6", "#DFE4E9", "#F3F6F8"),
    # 「∅」の紋（黒い空白の円）
    "null_void": ramp("#000000", "#040508", "#080A10", "#0D1018", "#131722", "#1A1F2C", "#232938"),
    # 光る：回路の青緑・観測のレンズ・白い輪・「∅」の白い線
    "glow_circuit": ramp("#0B5149", "#137266", "#1F9585", "#38B9A6", "#6FE3D0", "#B0F5EA", "#EFFFFC"),
    "glow_observe": ramp("#0E4A54", "#126672", "#1A8492", "#2AA6B2", "#52C8D0", "#98E6EA", "#E2FCFC"),
    "glow_halo": ramp("#9AA4B0", "#B0B9C4", "#C6CDD6", "#DAE0E6", "#EBEFF3", "#F6F8FA", "#FFFFFF"),
    "glow_null": ramp("#B4BECA", "#C4CCD6", "#D2D9E1", "#E0E5EB", "#ECF0F4", "#F7F9FB", "#FFFFFF"),
}
for _k, _v in NEXUS.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class NexusGeo(LabGeo):
    pass


class NexusPainter(LabPainter):
    def ramp(self, name):
        return NEXUS.get(name) or super().ramp(name)

    def paint_porcelain(self, c):
        """磁器の人形：なめらかな白。関節のまわり（joint：上下のふち1ピクセル）は細い黒い継ぎ目"""
        tone = self.std(c, "porcelain", base=4.6, noise=0.15, blob=0.25, up=0.9, down=1.0)
        if c.el.tags.get("joint") and abs(float(c.n[1])) < 0.6:
            d = c.edge_dist()
            if d.get("top", 9) == 0 or d.get("bottom", 9) == 0:
                tone -= 2.2
        if c.el.tags.get("crack") and hsh(c.i, c.j, 901 + self.eid(c)) > 0.93:
            tone -= 1.8
        return pick(NEXUS["porcelain"], tone)

    def paint_thread(self, c):
        """糸：白い糸の束（縦の筋）。ところどころ透ける"""
        tone = 4.8 + (self.tex(c, 902) - 0.5) * 0.6 + self.bevel(c, up=0.3, down=0.5)
        if (c.i + int(hsh(c.j // 3, 903) * 3)) % 3 == 0:
            tone -= 0.8
        if c.el.tags.get("frayed"):
            d = c.edge_dist()
            if d.get("top", 9) <= 1 and hsh(c.i, c.j, 904 + self.eid(c)) < 0.5:
                return None
        rgb = pick(NEXUS["thread"], tone)
        return (*rgb[:3], 225)

    def paint_shear_steel(self, c):
        """白い鋼の刃：縦の研ぎ目と、刃先側のふち（edge：左か右の1ピクセル）が光る"""
        tone = self.std(c, "shear_steel", base=4.4, noise=0.15, blob=0.2, up=1.2, down=1.0)
        if abs(float(c.n[0])) > 0.5 and c.j % 4 == 1:
            tone -= 0.4
        d = c.edge_dist()
        if c.el.tags.get("edge") and (d.get("left", 9) == 0 if c.el.tags["edge"] == "left" else d.get("right", 9) == 0):
            tone += 1.6
        return pick(NEXUS["shear_steel"], tone)

    def paint_sentry_white(self, c):
        """無垢の歩哨：角のくっきりした白（ふちは明るく、面のまん中はほんの少し暗い）。継ぎ目（panel）は細い灰の線"""
        d = c.edge_dist()
        tone = 4.7 + (self.tex(c, 905) - 0.5) * 0.12 + self.bevel(c, up=1.1, down=1.2)
        if min(d.values()) >= 2:
            tone -= 0.25
        if c.el.tags.get("panel") and abs(float(c.n[1])) < 0.6 and c.H > 6 and c.j % 5 == 4:
            tone -= 1.0
        return pick(NEXUS["sentry_white"], tone)

    def paint_observer_shell(self, c):
        """観測装置の黒い鋼：青緑の回路の筋（circuit：4ピクセルごとの線と、光る節）"""
        tone = self.std(c, "observer_shell", base=3.4, noise=0.2, blob=0.3, up=1.3, down=1.0, specks=0.02)
        if c.el.tags.get("circuit") and c.W > 3 and c.H > 3:
            if c.i % 4 == 2 and hsh(c.i, c.j // 3, 906 + self.eid(c)) > 0.35:
                return pick(NEXUS["glow_circuit"], 2.6 + (c.j % 3) * 0.4)
            if c.j % 4 == 2 and hsh(c.i // 3, c.j, 907 + self.eid(c)) > 0.6:
                return pick(NEXUS["glow_circuit"], 2.2)
        return pick(NEXUS["observer_shell"], tone)

    def paint_executor_garb(self, c):
        tone = self.std(c, "executor_garb", base=3.8, noise=0.2, blob=0.35, up=1.0, down=1.1)
        if abs(float(c.n[1])) < 0.6 and c.el.tags.get("stitch") and c.i % 3 == 0 and c.j % 2 == 0:
            tone -= 0.7
        return pick(NEXUS["executor_garb"], tone)

    def paint_cloak_thread(self, c):
        """千年分の切れた糸の外套：縦の糸の筋（1〜2ピクセル）。ところどころ灰の糸がまじる。すそ（fade：下のふち）はちぎれて透ける"""
        tone = 4.3 + (self.tex(c, 908) - 0.5) * 0.4 + self.bevel(c, up=0.6, down=0.8)
        col = c.i if abs(float(c.n[2])) > 0.5 or abs(float(c.n[0])) > 0.5 else c.i
        strand = hsh(col, 909 + self.eid(c))
        tone += (strand - 0.5) * 1.4
        if strand < 0.12:
            tone -= 1.2       # 灰の糸
        if c.el.tags.get("fade") and abs(float(c.n[1])) < 0.6:
            bottom = c.edge_dist().get("bottom", 99)
            reach = int(hsh(col, 910 + self.eid(c)) * 5)
            if bottom < reach:
                return None
            if bottom < reach + 2:
                rgb = pick(NEXUS["cloak_thread"], tone + 0.6)
                return (*rgb[:3], 170)
        rgb = pick(NEXUS["cloak_thread"], tone)
        return (*rgb[:3], 245)

    def paint_mask_white(self, c):
        """白い仮面：つるりとした白。表（前）の面に、細い目の切れ目（eyes）と、鼻すじの影"""
        tone = 5.2 + (self.tex(c, 911) - 0.5) * 0.15 + self.bevel(c, up=0.4, down=0.9)
        if c.el.tags.get("eyes") and float(c.n[2]) < -0.5 and c.W >= 6 and c.H >= 6:
            cx = (c.W - 1) / 2.0
            if c.j == 3 and 1 <= abs(c.i - cx) <= 2.6:
                return pick(NEXUS["null_void"], 1.5)
            if c.j in (4, 5, 6) and abs(c.i - cx) < 0.6:
                tone -= 0.6
        return pick(NEXUS["mask_white"], tone)

    def paint_executor_plate(self, c):
        """白い鎧の板：ふちに細い溝。ひびの入ったかけら（cracked）は、黒いひびの線が走る"""
        tone = self.std(c, "executor_plate", base=4.4, noise=0.15, blob=0.25, up=1.2, down=1.1)
        d = c.edge_dist()
        if min(d.values()) == 1 and c.W > 3 and c.H > 3:
            tone -= 0.8
        if c.el.tags.get("cracked"):
            # 斜めのひび（ジグザグ）
            k = (c.i + c.j + int(hsh(c.j // 2, 912 + self.eid(c)) * 3)) % 7
            if k == 0 and hsh(c.i, c.j, 913) > 0.3:
                return pick(NEXUS["null_void"], 2.0)
        return pick(NEXUS["executor_plate"], tone)

    def paint_null_void(self, c):
        """「∅」の紋：黒い空白の円に、白い輪と斜めの線（光るのは glow_null の部品）"""
        tone = 1.0 + (self.tex(c, 914) - 0.5) * 0.4
        return pick(NEXUS["null_void"], tone)

    def paint_null_emblem(self, c):
        """「∅」：白い輪と、右上から左下への斜めの線。ほかは透ける（下の黒い円が見える）"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy)
        R = min(c.W, c.H) / 2.0 - 0.6
        ring = abs(r - R) < 0.75
        slash = abs((c.i - cx) + (c.j - cy)) < 0.8 and r < R + 0.8
        if ring or slash:
            return pick(NEXUS["glow_null"], 5.4 + (self.tex(c, 915) - 0.5) * 0.4)
        return None

    def _glow(self, c, name, salt):
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 5.5 - r * 1.8 + (self.tex(c, salt) - 0.5) * 0.3
        return pick(NEXUS[name] if name in NEXUS else self.ramp(name), tone)

    def paint_glow_circuit(self, c):
        return self._glow(c, "glow_circuit", 921)

    def paint_glow_observe(self, c):
        """観測のレンズ：まん中が明るく、外へ行くほど暗い。まん中に黒い瞳（pupil）"""
        if c.el.tags.get("pupil"):
            cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
            if math.hypot(c.i - cx, c.j - cy) < 0.8:
                return pick(NEXUS["null_void"], 2.0)
        return self._glow(c, "glow_observe", 922)

    def paint_glow_halo(self, c):
        rgb = self._glow(c, "glow_halo", 923)
        return (*rgb[:3], 235)

    def paint_glow_null(self, c):
        return self._glow(c, "glow_null", 924)


# ================================================================ 断絶の刃

def build_severing_blade():
    g = NexusGeo("severing_blade", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-1.5, 13, 0), parent="root")
    g.bone("leg_left", (1.5, 13, 0), parent="root")
    g.bone("body", (0, 13, 0), parent="root")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("strings", (0, 31, 0), parent="head")
    g.bone("arm_right", (-4, 22, 0), parent="body")
    g.bone("blade_right", (-5, 10, 0), parent="arm_right")
    g.bone("arm_left", (4, 22, 0), parent="body")
    g.bone("blade_left", (5, 10, 0), parent="arm_left")
    # 脚（細い腿・黒い膝の球・脛・とがった足先）
    for side, x in (("right", -2.5), ("left", 0.5)):
        bone = "leg_" + side
        g.cube(bone, "thigh_" + side, (x, 7, -1), (2, 6, 2), "porcelain", tags={"joint": True})
        g.cube(bone, "knee_" + side, (x, 6, -1), (2, 1, 2), "joint_dark")
        g.cube(bone, "shin_" + side, (x, 1, -1), (2, 5, 2), "porcelain", tags={"joint": True})
        g.cube(bone, "foot_" + side, (x, 0, -2), (2, 1, 3), "porcelain")
    # 胴（細い腰と、胸の白い板。背の吊り金具）
    g.cube("body", "waist", (-2, 13, -1), (4, 2, 2), "joint_dark")
    g.cube("body", "torso", (-3, 15, -1.5), (6, 8, 3), "porcelain", tags={"joint": True, "crack": True})
    g.cube("body", "hook", (-1, 21, 1.5), (2, 2, 1), "joint_dark")
    # 頭（顔のない卵形。首の黒い球）
    g.cube("head", "neck", (-1, 23, -1), (2, 1, 2), "joint_dark")
    g.cube("head", "skull", (-2.5, 24, -2.5), (5, 6, 5), "porcelain", tags={"crack": True})
    g.cube("head", "crown", (-2, 30, -2), (4, 1, 4), "porcelain")
    # 切れた吊り糸（頭の上と、両肩の上。先はちぎれる）
    g.cube("strings", "string_head", (-0.5, 31, -0.5), (1, 9, 1), "thread", inflate=-0.35, tags={"frayed": True})
    g.cube("body", "string_r", (-3.5, 23, -0.5), (1, 12, 1), "thread", inflate=-0.35, tags={"frayed": True})
    g.cube("body", "string_l", (2.5, 23, -0.5), (1, 10, 1), "thread", inflate=-0.35, tags={"frayed": True})
    # 腕（肩・ひじの黒い球・前腕。手はなく、先が細い刃）
    for side, x, sx in (("right", -5, -1), ("left", 3, 1)):
        bone = "arm_" + side
        g.cube(bone, "shoulder_" + side, (x, 21, -1), (2, 2, 2), "joint_dark")
        g.cube(bone, "upper_" + side, (x, 16, -1), (2, 5, 2), "porcelain", tags={"joint": True})
        g.cube(bone, "elbow_" + side, (x, 15, -1), (2, 1, 2), "joint_dark")
        g.cube(bone, "fore_" + side, (x, 10, -1), (2, 5, 2), "porcelain", tags={"joint": True})
        blade = "blade_" + side
        bx = x + 0.5
        # 刃は前へ下がる（手首を軸に、前へ 50 度。先は地面にふれない）
        g.cube(blade, "blade_" + side + "_0", (bx, 0, -1), (1, 10, 2), "shear_steel", rot=(-50, 0, 0), pivot=(x + 1, 10, 0),
               tags={"edge": "left" if sx < 0 else "right"})
        g.cube(blade, "blade_" + side + "_tip", (bx, -2, -0.5), (1, 2, 1), "shear_steel", rot=(-50, 0, 0), pivot=(x + 1, 10, 0))
    return g


def severing_blade_anims():
    slash = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.55: [-40, -30, -60], 0.75: [-60, 40, 20], 1.1: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.55: [-40, 30, 60], 0.75: [-60, -40, -20], 1.1: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.55: [-8, 0, 0], 0.75: [12, 0, 0], 1.1: [0, 0, 0]}},
    }
    t = {
        # 吊られているように、ゆらゆらと揺れる（頭がかくりと傾く）
        "idle": loop(3.0, {
            "body": {"rotation": {0: [0, 0, -3], 1.5: [0, 0, 3], 3.0: [0, 0, -3]},
                     "position": {0: [0, 0.2, 0], 1.5: [0, -0.3, 0], 3.0: [0, 0.2, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 0], 1.3: [10, 0, 14], 2.6: [10, 0, 14], 2.7: [0, 0, 0], 3.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-6, 0, -4], 1.5: [-10, 0, -8], 3.0: [-6, 0, -4]}},
            "arm_left": {"rotation": {0: [-6, 0, 4], 1.5: [-10, 0, 8], 3.0: [-6, 0, 4]}},
            "strings": {"rotation": {0: [0, 0, 4], 1.5: [0, 0, -4], 3.0: [0, 0, 4]}},
        }),
        # 糸に引かれるように、かくかくと歩く
        "walk": loop(0.8, {
            "leg_right": {"rotation": {0: [30, 0, 0], 0.4: [-25, 0, 0], 0.8: [30, 0, 0]}},
            "leg_left": {"rotation": {0: [-25, 0, 0], 0.4: [30, 0, 0], 0.8: [-25, 0, 0]}},
            "body": {"position": {0: [0, 0.6, 0], 0.2: [0, 0, 0], 0.4: [0, 0.6, 0], 0.6: [0, 0, 0], 0.8: [0, 0.6, 0]},
                     "rotation": {0: [8, 0, 0], 0.8: [8, 0, 0]}},
            "arm_right": {"rotation": {0: [-30, 0, -10], 0.8: [-30, 0, -10]}},
            "arm_left": {"rotation": {0: [-30, 0, 10], 0.8: [-30, 0, 10]}},
        }),
        "attack": once(1.1, slash),
        "skill_slash": once(1.1, slash),
        # 糸断ち（両腕を上げ、刃を合わせて、はさみのように断つ）
        "skill_sever": once(1.8, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.9: [-150, 0, -25], 1.2: [-150, 0, 10], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.9: [-150, 0, 25], 1.2: [-150, 0, -10], 1.8: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.9: [-25, 0, 0], 1.2: [-10, 0, 0], 1.8: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.9: [0, 1.0, 0], 1.2: [0, 0, 0]}},
        }),
        # 吊り糸がすべて断たれたように、ばらりと崩れる
        "death": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [20, 0, 10], 1.2: [80, 0, 20]}, "position": {0: [0, 0, 0], 1.2: [0, -9, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.5: [30, 0, -30]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, -50]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, 50]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 0.8: [-70, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 0.8: [-50, 0, 0]}},
            "strings": {"scale": {0: [1, 1, 1], 0.3: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.severing_blade." + k: v for k, v in t.items()}


# ================================================================ 無垢の歩哨

HALO = 10


def build_innocent_sentry():
    g = NexusGeo("innocent_sentry", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.5, 12, 0), parent="root")
    g.bone("leg_left", (2.5, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 27, 0), parent="body")
    g.bone("halo", (0, 33, 0), parent="head")
    g.bone("arm_right", (-6, 23, 0), parent="body")
    g.bone("spear", (-7, 13, 0), parent="arm_right")
    g.bone("arm_left", (6, 23, 0), parent="body")
    # 脚（白い角柱。ひざの継ぎ目）
    g.cube("leg_right", "leg_r", (-4.5, 0, -2), (4, 12, 4), "sentry_white", tags={"panel": True})
    g.cube("leg_left", "leg_l", (0.5, 0, -2), (4, 12, 4), "sentry_white", tags={"panel": True})
    # 胴（白い立方体。胸にも、どこにも、名前はない）
    g.cube("body", "cube", (-5, 12, -4), (10, 11, 8), "sentry_white")
    g.cube("body", "neck", (-1.5, 23, -1.5), (3, 1, 3), "sentry_white")
    # 頭（八面体：立方体を、ひとつの角が上になるように傾ける）
    g.cube("head", "octa", (-3, 24, -3), (6, 6, 6), "sentry_white", rot=(45, 0, 35), pivot=(0, 27, 0))
    # 頭の上の細い白い輪
    for k in range(HALO):
        g.cube("halo", "halo_%d" % k, (-1, 33, -4.6), (2, 1, 1), "glow_halo", glow=True, inflate=-0.3,
               rot=(0, k * 360.0 / HALO, 0), pivot=(0, 33, 0))
    # 腕（細い角柱）と、白い長槍（穂先は小さな八面体）
    g.cube("arm_right", "arm_r", (-8, 13, -1.5), (3, 10, 3), "sentry_white", tags={"panel": True})
    g.cube("arm_left", "arm_l", (5, 13, -1.5), (3, 10, 3), "sentry_white", tags={"panel": True})
    g.cube("spear", "shaft", (-7, 2, -0.5), (1, 28, 1), "sentry_white", inflate=-0.1)
    g.cube("spear", "guard", (-8, 27, -1), (3, 1, 2), "sentry_white")
    g.cube("spear", "point", (-7.5, 29, -0.5), (2, 2, 2), "glow_halo", glow=True, rot=(45, 0, 35), pivot=(-6.5, 30, 0.5))
    return g


def innocent_sentry_anims():
    thrust = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.65: [-60, 0, 0], 0.85: [-90, 0, 0], 1.2: [0, 0, 0]}},
        "spear": {"position": {0: [0, 0, 0], 0.65: [0, 0, 2], 0.85: [0, 0, -4], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.65: [0, -10, 0], 0.85: [8, 6, 0], 1.2: [0, 0, 0]}},
    }
    t = {
        # 槍を立てて、動かない（輪だけが回る）
        "idle": loop(4.0, {
            "halo": {"rotation": {0: [0, 0, 0], 4.0: [0, 360, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 4.0: [0, 90, 0]}},
        }),
        # 隊列で歩く（ぴたりとそろった歩み）
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [14, 0, 0], 0.5: [-14, 0, 0], 1.0: [14, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 1.0: [0, 180, 0]}},
        }),
        "attack": once(1.2, thrust),
        "skill_thrust": once(1.2, thrust),
        # 白の閃き（頭が速く回り、輪が広がって光る。槍を掲げる）
        "skill_flash": once(1.4, {
            "head": {"rotation": {0: [0, 0, 0], 1.0: [0, 720, 0], 1.4: [0, 720, 0]},
                     "scale": {0: [1, 1, 1], 0.9: [1.3, 1.3, 1.3], 1.1: [1, 1, 1]}},
            "halo": {"scale": {0: [1, 1, 1], 0.9: [1.8, 1, 1.8], 1.2: [1, 1, 1]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.7: [-30, 0, -10], 1.4: [0, 0, 0]}},
        }),
        # くずれて、白いかけらになる
        "death": once(1.4, {
            "head": {"scale": {0: [1, 1, 1], 0.6: [0, 0, 0]}, "position": {0: [0, 0, 0], 0.6: [0, 4, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 0.4: [0, 0, 0]}},
            "body": {"scale": {0: [1, 1, 1], 1.2: [0.2, 0.2, 0.2]}, "position": {0: [0, 0, 0], 1.2: [0, -6, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -60]}},
            "leg_right": {"scale": {0: [1, 1, 1], 1.2: [1, 0.3, 1]}},
            "leg_left": {"scale": {0: [1, 1, 1], 1.2: [1, 0.3, 1]}},
        }, hold=True),
    }
    return {"animation.innocent_sentry." + k: v for k, v in t.items()}


# ================================================================ 観測装置の暴走体

GIMBAL = 14


def build_runaway_observer():
    g = NexusGeo("runaway_observer", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 8, 0), parent="root")
    g.bone("lens", (0, 8, -4), parent="body")
    g.bone("gimbal", (0, 8, 0), parent="body")
    g.bone("fins", (0, 8, 4), parent="body")
    # 黒い鋼の箱（青緑の回路の筋）と、上下のふた
    g.cube("body", "shell", (-4, 4, -4), (8, 8, 8), "observer_shell", tags={"circuit": True})
    g.cube("body", "cap_top", (-3, 12, -3), (6, 1, 6), "white_armor")
    g.cube("body", "cap_bottom", (-3, 3, -3), (6, 1, 6), "white_armor")
    g.cube("body", "nozzle", (-1, 1, -1), (2, 2, 2), "joint_dark")
    g.cube("body", "nozzle_glow", (-0.5, 0.5, -0.5), (1, 1, 1), "glow_circuit", glow=True)
    # 大きなレンズ（黒い枠と、光るガラス。まん中に瞳）
    g.cube("lens", "rim", (-3, 5, -5), (6, 6, 1), "joint_dark")
    g.cube("lens", "hood", (-3.5, 11, -6), (7, 1, 2), "observer_shell")
    g.cube("lens", "glass", (-2, 6, -5.1), (4, 4, 0), "glow_observe", glow=True, tags={"pupil": True})
    # 観測の輪（縦の輪。まわりを回る）
    for k in range(GIMBAL):
        g.cube("gimbal", "ring_%d" % k, (-1, 14, -0.5), (2, 1, 1), "white_armor",
               rot=(0, 0, k * 360.0 / GIMBAL), pivot=(0, 8, 0))
    for k in range(4):
        g.cube("gimbal", "node_%d" % k, (-0.5, 14.1, -0.5), (1, 1, 1), "glow_circuit", glow=True, inflate=0.15,
               rot=(0, 0, 45 + k * 90.0), pivot=(0, 8, 0))
    # 背の三枚の羽根（向きを整える）
    for k, rz in enumerate((0, 120, 240)):
        g.cube("fins", "fin_%d" % k, (-0.5, 9, 4), (1, 4, 3), "white_armor", rot=(0, 0, rz), pivot=(0, 8, 5))
    return g


def runaway_observer_anims():
    needle = {
        "body": {"rotation": {0: [0, 0, 0], 0.6: [-12, 0, 0], 0.7: [10, 0, 0], 1.0: [0, 0, 0]}},
        "lens": {"scale": {0: [1, 1, 1], 0.6: [1.3, 1.3, 1], 0.75: [0.9, 0.9, 1], 1.0: [1, 1, 1]}},
    }
    t = {
        "idle": loop(3.0, {
            "gimbal": {"rotation": {0: [0, 0, 0], 3.0: [0, 360, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.5: [0, 0.8, 0], 3.0: [0, 0, 0]}},
            "lens": {"rotation": {0: [0, 0, 0], 0.8: [0, 18, 0], 1.6: [0, -18, 0], 2.4: [6, 0, 0], 3.0: [0, 0, 0]}},
            "fins": {"rotation": {0: [0, 0, 0], 3.0: [0, 0, 360]}},
        }),
        "walk": loop(1.5, {
            "gimbal": {"rotation": {0: [0, 0, 0], 1.5: [0, 360, 0]}},
            "body": {"rotation": {0: [10, 0, 0], 1.5: [10, 0, 0]}},
            "fins": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, 720]}},
        }),
        "attack": once(1.0, needle),
        "skill_needle": once(1.0, needle),
        # 観測の光（レンズが前へ伸びて大きく光り、輪が速く回る）
        "skill_observe": once(1.8, {
            "lens": {"position": {0: [0, 0, 0], 0.8: [0, 0, -1.5], 1.5: [0, 0, -1.5], 1.8: [0, 0, 0]},
                     "scale": {0: [1, 1, 1], 0.8: [1.5, 1.5, 1], 1.5: [1.5, 1.5, 1], 1.8: [1, 1, 1]}},
            "gimbal": {"rotation": {0: [0, 0, 0], 1.8: [0, 1080, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.8: [0, 1.5, 0], 1.8: [0, 0, 0]}},
        }),
        "death": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [60, 0, 40]}, "position": {0: [0, 0, 0], 1.2: [0, -7, 0]}},
            "gimbal": {"scale": {0: [1, 1, 1], 0.8: [0.3, 0.3, 0.3]}},
            "lens": {"scale": {0: [1, 1, 1], 0.6: [0.5, 0.5, 1]}},
        }, hold=True),
    }
    return {"animation.runaway_observer." + k: v for k, v in t.items()}


# ================================================================ 断絶の執行者

def shear(g, side, sx):
    """白い大鋏（手首を軸に、前へ下がる二枚の刃。片方は *_jaw のボーンにあり、開く）"""
    hx = 10.5 * sx
    bone = "shear_" + side
    jaw = bone + "_jaw"
    piv = (hx, 19, -1)
    # 握り（黒い輪）
    g.cube(bone, bone + "_grip", (hx - 1.5, 17, -3), (3, 3, 4), "joint_dark")
    g.cube(bone, bone + "_ring", (hx - 1.5, 20, -1), (3, 3, 1), "joint_dark", inflate=-0.1)
    # 固い刃（前へ 35 度）
    x_fixed = hx - 1 if sx < 0 else hx
    x_jaw = hx if sx < 0 else hx - 1
    g.cube(bone, bone + "_blade", (x_fixed, -3, -3), (1, 22, 4), "shear_steel", rot=(-35, 0, 0), pivot=piv,
           tags={"edge": "left" if sx < 0 else "right"})
    g.cube(bone, bone + "_tip", (x_fixed, -6, -2), (1, 3, 2), "shear_steel", rot=(-35, 0, 0), pivot=piv)
    g.cube(bone, bone + "_rivet", (hx - 1.5, 18, -2), (3, 2, 2), "glow_circuit", glow=True, inflate=-0.2)
    # 開く刃
    g.cube(jaw, jaw + "_blade", (x_jaw, -3, -3), (1, 22, 4), "shear_steel", rot=(-35, 0, 0), pivot=piv,
           tags={"edge": "right" if sx < 0 else "left"})
    g.cube(jaw, jaw + "_tip", (x_jaw, -6, -2), (1, 3, 2), "shear_steel", rot=(-35, 0, 0), pivot=piv)


def build_executor():
    g = NexusGeo("executor", 256, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-3, 20, 0), parent="root")
    g.bone("leg_left", (3, 20, 0), parent="root")
    g.bone("body", (0, 20, 0), parent="root")
    g.bone("chest", (0, 27, 0), parent="body")
    g.bone("armor", (0, 27, 0), parent="chest")
    g.bone("armor_broken", (0, 27, 0), parent="chest")
    g.bone("head", (0, 43, 0), parent="chest")
    g.bone("cloak", (0, 43, 0), parent="chest")
    g.bone("arm_right", (-9, 41, 0), parent="chest")
    g.bone("shear_right", (-10.5, 19, -1), parent="arm_right")
    g.bone("shear_right_jaw", (-10.5, 19, -1), parent="shear_right")
    g.bone("arm_left", (9, 41, 0), parent="chest")
    g.bone("shear_left", (10.5, 19, -1), parent="arm_left")
    g.bone("shear_left_jaw", (10.5, 19, -1), parent="shear_left")
    # 脚（外套の下。灰白の衣と、黒い長靴）
    for side, x in (("right", -5.5), ("left", 0.5)):
        bone = "leg_" + side
        g.cube(bone, "leg_" + side, (x, 3, -2.5), (5, 17, 5), "executor_garb", tags={"stitch": True})
        g.cube(bone, "boot_" + side, (x - 0.5, 0, -3), (6, 4, 6), "joint_dark")
    # 腰と胴（衣・黒い帯）
    g.cube("body", "hips", (-6, 20, -3.5), (12, 6, 7), "executor_garb", tags={"stitch": True})
    g.cube("body", "belt", (-6.5, 25, -4), (13, 2, 8), "joint_dark")
    g.cube("chest", "torso", (-7, 27, -4), (14, 16, 8), "executor_garb", tags={"stitch": True})
    # 胸の「∅」の紋（黒い円に、光る白い輪と斜めの線）
    g.cube("chest", "null_disc", (-3, 33, -4.3), (6, 6, 0), "null_void")
    g.cube("chest", "null_mark", (-3, 33, -4.4), (6, 6, 0), "null_emblem", glow=True)
    # 白い鎧（胸の左右の板・のど当て・背の板・肩当て。紋のまわりはあけておく）
    g.cube("armor", "plate_r", (-7.5, 29, -4.8), (4, 13, 1), "executor_plate")
    g.cube("armor", "plate_l", (3.5, 29, -4.8), (4, 13, 1), "executor_plate")
    g.cube("armor", "gorget", (-4, 40, -4.8), (8, 3, 1), "executor_plate")
    g.cube("armor", "faulds", (-6.5, 26, -4.8), (13, 3, 1), "executor_plate")
    g.cube("armor", "back", (-7, 29, 3.8), (14, 13, 1), "executor_plate")
    g.cube("armor", "pauldron_r", (-12, 39, -4.5), (6, 5, 9), "executor_plate")
    g.cube("armor", "pauldron_l", (6, 39, -4.5), (6, 5, 9), "executor_plate")
    g.cube("armor", "pauldron_r2", (-12.5, 37, -4), (5, 2, 8), "executor_plate")
    g.cube("armor", "pauldron_l2", (7.5, 37, -4), (5, 2, 8), "executor_plate")
    # ひびの入ったかけら（鎧が崩れたあと。ずれて傾く）
    g.cube("armor_broken", "shard_r", (-7.5, 35, -4.8), (4, 7, 1), "executor_plate", rot=(0, 0, 12), pivot=(-5.5, 42, -4.3),
           tags={"cracked": True})
    g.cube("armor_broken", "shard_l", (3.5, 31, -4.8), (4, 5, 1), "executor_plate", rot=(0, 0, -20), pivot=(5.5, 36, -4.3),
           tags={"cracked": True})
    g.cube("armor_broken", "shard_pr", (-12, 40, -4.5), (6, 3, 9), "executor_plate", rot=(0, 0, 18), pivot=(-6, 42, 0),
           tags={"cracked": True})
    g.cube("armor_broken", "shard_pl", (6, 39, -3.5), (5, 4, 6), "executor_plate", rot=(0, 0, -24), pivot=(6, 42, 0),
           tags={"cracked": True})
    g.cube("armor_broken", "shard_back", (-6, 33, 3.8), (11, 8, 1), "executor_plate", rot=(6, 0, 4), pivot=(0, 41, 4),
           tags={"cracked": True})
    # 頭（糸の頭巾と、白い仮面）
    g.cube("head", "neck", (-2, 43, -2), (4, 2, 4), "joint_dark")
    g.cube("head", "hood", (-5, 45, -4.5), (10, 11, 10), "cloak_thread")
    g.cube("head", "hood_peak", (-3, 56, -3), (6, 2, 7), "cloak_thread")
    g.cube("head", "mask", (-3.5, 46, -5.5), (7, 9, 1), "mask_white", tags={"eyes": True})
    g.cube("head", "chin", (-2.5, 45, -5.3), (5, 1, 1), "mask_white")
    # 外套（千年分の切れた糸。背・両わき・前のすそ。すそはちぎれて透ける）
    g.cube("cloak", "cloak_back", (-9, 3, 4), (18, 40, 2), "cloak_thread", tags={"fade": True})
    g.cube("cloak", "cloak_side_r", (-10, 5, -3.5), (1, 38, 8), "cloak_thread", tags={"fade": True})
    g.cube("cloak", "cloak_side_l", (9, 5, -3.5), (1, 38, 8), "cloak_thread", tags={"fade": True})
    g.cube("cloak", "cloak_front_r", (-9, 7, -5), (4, 36, 1), "cloak_thread", tags={"fade": True})
    g.cube("cloak", "cloak_front_l", (5, 7, -5), (4, 36, 1), "cloak_thread", tags={"fade": True})
    g.cube("cloak", "cloak_collar", (-9, 42, -5), (18, 3, 11), "cloak_thread")
    # ほどけた糸（外套の背から、すそのほうへ垂れる。地面にはふれない）
    for k, (x, y, h) in enumerate(((-7, 14, 9), (-2, 18, 12), (3, 12, 8), (7, 16, 10))):
        g.cube("cloak", "loose_%d" % k, (x, y - h, 6.2), (1, h, 1), "thread", inflate=-0.3, tags={"frayed": True})
    # 腕（衣の袖と、黒い手）
    for side, x in (("right", -12.5), ("left", 8.5)):
        bone = "arm_" + side
        g.cube(bone, "upper_" + side, (x, 30, -2), (4, 11, 4), "executor_garb", tags={"stitch": True})
        g.cube(bone, "fore_" + side, (x, 21, -2), (4, 9, 4), "executor_garb", tags={"stitch": True})
        g.cube(bone, "cuff_" + side, (x - 0.5, 24, -2.5), (5, 2, 5), "cloak_thread")
        g.cube(bone, "hand_" + side, (x, 18, -2), (4, 3, 4), "joint_dark")
        g.cube(bone, "fray_" + side, (x + 1.5, 16, 2), (1, 8, 1), "thread", inflate=-0.3, tags={"frayed": True})
    shear(g, "right", -1)
    shear(g, "left", 1)
    return g


def executor_anims():
    shears = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.7: [-110, 0, -30], 0.85: [-40, 40, 10], 1.05: [0, 0, 0]}},
        "shear_right_jaw": {"rotation": {0: [0, 0, 0], 0.7: [-35, 0, 0], 0.85: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-110, 0, 30], 1.2: [-40, -40, -10], 1.5: [0, 0, 0]}},
        "shear_left_jaw": {"rotation": {0: [0, 0, 0], 1.0: [-35, 0, 0], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.7: [0, 20, 0], 0.85: [6, -15, 0], 1.2: [6, 15, 0], 1.5: [0, 0, 0]}},
    }
    t = {
        # 大鋏をゆっくり開いて閉じる。外套の糸がゆれる
        "idle": loop(4.0, {
            "shear_right_jaw": {"rotation": {0: [0, 0, 0], 1.0: [-25, 0, 0], 1.3: [0, 0, 0], 4.0: [0, 0, 0]}},
            "shear_left_jaw": {"rotation": {0: [0, 0, 0], 2.6: [0, 0, 0], 3.2: [-25, 0, 0], 3.5: [0, 0, 0], 4.0: [0, 0, 0]}},
            "cloak": {"rotation": {0: [0, 0, 0], 2.0: [2, 0, 0], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.6: [0, -12, 0], 2.8: [0, 12, 0], 4.0: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 2.0: [0, -0.4, 0], 4.0: [0, 0, 0]}},
        }),
        "walk": loop(1.6, {
            "leg_right": {"rotation": {0: [22, 0, 0], 0.8: [-22, 0, 0], 1.6: [22, 0, 0]}},
            "leg_left": {"rotation": {0: [-22, 0, 0], 0.8: [22, 0, 0], 1.6: [-22, 0, 0]}},
            "cloak": {"rotation": {0: [4, 0, 0], 0.8: [8, 0, 0], 1.6: [4, 0, 0]}},
            "arm_right": {"rotation": {0: [-8, 0, 0], 0.8: [8, 0, 0], 1.6: [-8, 0, 0]}},
            "arm_left": {"rotation": {0: [8, 0, 0], 0.8: [-8, 0, 0], 1.6: [8, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.4: [0, 0.5, 0], 0.8: [0, 0, 0], 1.2: [0, 0.5, 0], 1.6: [0, 0, 0]}},
        }),
        "attack": once(1.5, shears),
        # 白い刃の連撃（右・左と、前の扇を二度）
        "skill_shears": once(1.5, shears),
        # 外套の糸の薙ぎ（身をひねって一回り。外套が広がる）
        "skill_sweep": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.1: [0, -40, 0], 1.5: [0, 330, 0], 1.8: [0, 360, 0]}},
            "cloak": {"scale": {0: [1, 1, 1], 1.1: [1, 1, 1], 1.4: [1.5, 1, 1.5], 1.8: [1, 1, 1]},
                      "rotation": {0: [0, 0, 0], 1.4: [-20, 0, 0], 1.8: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.1: [0, 0, -70], 1.6: [0, 0, -70], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.1: [0, 0, 70], 1.6: [0, 0, 70], 1.8: [0, 0, 0]}},
        }),
        # 大鋏投げ（右の鋏を振りかぶって前へ投げ、戻ってくる）
        "skill_throw": once(2.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, -10], 1.3: [-60, 0, 0], 2.0: [-60, 0, 0], 2.2: [0, 0, 0]}},
            "shear_right": {"position": {0: [0, 0, 0], 1.2: [0, 0, 0], 1.6: [0, 0, -30], 1.9: [0, 0, 0]},
                            "rotation": {0: [0, 0, 0], 1.2: [0, 0, 0], 1.6: [0, 0, 720], 1.9: [0, 0, 1080]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [-8, 25, 0], 1.3: [10, -20, 0], 2.2: [0, 0, 0]}},
        }),
        # 断ち切り（両方の鋏を掲げ、刃を大きく開いて、ゆっくり閉じる）
        "skill_sever": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-150, 0, -20], 1.6: [-150, 0, -20], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-150, 0, 20], 1.6: [-150, 0, 20], 2.0: [0, 0, 0]}},
            "shear_right_jaw": {"rotation": {0: [0, 0, 0], 0.8: [-50, 0, 0], 1.5: [0, 0, 0]}},
            "shear_left_jaw": {"rotation": {0: [0, 0, 0], 0.8: [-50, 0, 0], 1.5: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-20, 0, 0], 2.0: [0, 0, 0]}},
        }),
        # 名を奪う（仮面を上げ、両腕を広げる）
        "skill_nameless": once(2.0, {
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-30, 0, 0], 1.6: [-30, 0, 0], 2.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -100], 1.6: [0, 0, -100], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 100], 1.6: [0, 0, 100], 2.0: [0, 0, 0]}},
            "cloak": {"scale": {0: [1, 1, 1], 0.8: [1.25, 1, 1.25], 1.6: [1.25, 1, 1.25], 2.0: [1, 1, 1]}},
        }),
        # 孤立の檻（左手を前へ突き出し、鋏の先を下へ向ける）
        "skill_cage": once(1.8, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.7: [-90, -10, 0], 1.4: [-90, -10, 0], 1.8: [0, 0, 0]}},
            "shear_left": {"rotation": {0: [0, 0, 0], 0.7: [60, 0, 0], 1.4: [60, 0, 0], 1.8: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.7: [8, -10, 0], 1.8: [0, 0, 0]}},
        }),
        # 全断絶（鋏を頭の上で交差させ、身をかがめて、いっせいに断つ）
        "skill_all_sever": once(2.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, 20], 1.8: [-170, 0, 20], 2.1: [-40, 0, -40], 2.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, -20], 1.8: [-170, 0, -20], 2.1: [-40, 0, 40], 2.6: [0, 0, 0]}},
            "shear_right_jaw": {"rotation": {0: [0, 0, 0], 1.0: [-60, 0, 0], 2.0: [-60, 0, 0], 2.1: [0, 0, 0]}},
            "shear_left_jaw": {"rotation": {0: [0, 0, 0], 1.0: [-60, 0, 0], 2.0: [-60, 0, 0], 2.1: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.0: [0, -2, 0], 2.1: [0, -4, 0], 2.6: [0, 0, 0]},
                     "rotation": {0: [0, 0, 0], 2.1: [20, 0, 0], 2.6: [0, 0, 0]}},
            "cloak": {"scale": {0: [1, 1, 1], 2.0: [1, 1, 1], 2.2: [1.6, 1, 1.6], 2.6: [1, 1, 1]}},
        }),
        # 鎧が崩れた（ひざをつき、うなだれる。8秒）
        "broken": once(8.0, {
            "body": {"position": {0: [0, 0, 0], 0.5: [0, -7, 0], 7.4: [0, -7, 0], 8.0: [0, 0, 0]},
                     "rotation": {0: [0, 0, 0], 0.5: [18, 0, 0], 7.4: [18, 0, 0], 8.0: [0, 0, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 0.5: [-80, 0, 0], 7.4: [-80, 0, 0], 8.0: [0, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 0.5: [-20, 0, 0], 7.4: [-20, 0, 0], 8.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.5: [30, 0, 0], 7.4: [30, 0, 0], 8.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [10, 0, -10], 7.4: [10, 0, -10], 8.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.5: [10, 0, 10], 7.4: [10, 0, 10], 8.0: [0, 0, 0]}},
            "shear_right": {"rotation": {0: [0, 0, 0], 0.5: [35, 0, 0], 7.4: [35, 0, 0], 8.0: [0, 0, 0]}},
            "shear_left": {"rotation": {0: [0, 0, 0], 0.5: [35, 0, 0], 7.4: [35, 0, 0], 8.0: [0, 0, 0]}},
        }),
        # 外套がほどけ、仮面が落ちる
        "death": once(3.6, {
            "body": {"position": {0: [0, 0, 0], 1.0: [0, -7, 0], 3.0: [0, -16, 0]},
                     "rotation": {0: [0, 0, 0], 1.0: [15, 0, 0], 3.0: [30, 0, 8]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 1.0: [-80, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 1.0: [-30, 0, 0]}},
            "cloak": {"scale": {0: [1, 1, 1], 1.2: [1.3, 1, 1.3], 3.0: [0.6, 0.05, 0.6]}},
            "head": {"rotation": {0: [0, 0, 0], 1.4: [40, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, -40]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 40]}},
            "shear_right": {"scale": {0: [1, 1, 1], 2.4: [1, 1, 1], 3.2: [0, 0, 0]}},
            "shear_left": {"scale": {0: [1, 1, 1], 2.4: [1, 1, 1], 3.2: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.executor." + k: v for k, v in t.items()}


# ================================================================ 孤立の檻

BARS = 14


def build_executor_cage():
    g = NexusGeo("executor_cage", 128, 64)
    g.bone("root", (0, 0, 0))
    g.bone("cage", (0, 0, 0), parent="root")
    g.bone("top", (0, 40, 0), parent="cage")
    g.bone("knot", (0, 47, 0), parent="top")
    r = 14.0
    for k in range(BARS):
        a = k * 2.0 * math.pi / BARS
        x, z = math.sin(a) * r, math.cos(a) * r
        # 縦の糸の棒（白い糸を編んだ太さ）
        g.cube("cage", "bar_%d" % k, (x - 0.5, 1, z - 0.5), (1, 39, 1), "thread", inflate=-0.15)
        # 下の輪
        g.cube("cage", "base_%d" % k, (-3, 0, r - 0.5), (6, 1, 1), "thread", rot=(0, math.degrees(a), 0), pivot=(0, 0.5, 0))
        # 上の輪（少し小さい）
        g.cube("top", "rim_%d" % k, (-3, 40, r - 0.5), (6, 1, 1), "thread", rot=(0, math.degrees(a), 0), pivot=(0, 40.5, 0))
    # 上の丸屋根（四本の弧を、二つの傾いた棒で）
    for k in range(4):
        a = k * 90.0 + 45.0
        g.cube("top", "dome_%d" % k, (-0.5, 41, 2), (1, 1, 11), "thread", rot=(25, a, 0), pivot=(0, 41, 0))
        g.cube("top", "dome_hi_%d" % k, (-0.5, 44, 0), (1, 1, 6), "thread", rot=(40, a, 0), pivot=(0, 44, 0))
    # 結び目（光る白い結び目）
    g.cube("knot", "knot_core", (-1.5, 46, -1.5), (3, 3, 3), "glow_halo", glow=True)
    g.cube("knot", "knot_loop", (-0.5, 49, -0.5), (1, 3, 1), "thread", inflate=-0.1)
    return g


def executor_cage_anims():
    t = {
        "idle": loop(6.0, {
            "cage": {"rotation": {0: [0, 0, 0], 6.0: [0, 360, 0]}},
            "knot": {"scale": {0: [1, 1, 1], 1.5: [1.25, 1.25, 1.25], 3.0: [1, 1, 1], 4.5: [1.25, 1.25, 1.25], 6.0: [1, 1, 1]}},
        }),
        "walk": loop(6.0, {"cage": {"rotation": {0: [0, 0, 0], 6.0: [0, 360, 0]}}}),
        "attack": once(0.5, {"knot": {"scale": {0: [1, 1, 1], 0.25: [1.5, 1.5, 1.5], 0.5: [1, 1, 1]}}}),
        # 開く（糸がほどけて外へ広がり、消える）
        "open": once(1.2, {
            "cage": {"scale": {0: [1, 1, 1], 0.6: [1.5, 0.8, 1.5], 1.2: [2.0, 0.05, 2.0]}},
            "knot": {"position": {0: [0, 0, 0], 0.8: [0, 8, 0]}, "scale": {0: [1, 1, 1], 1.0: [0, 0, 0]}},
        }, hold=True),
        "death": once(1.2, {
            "cage": {"scale": {0: [1, 1, 1], 1.2: [1.8, 0.05, 1.8]}},
            "knot": {"scale": {0: [1, 1, 1], 0.8: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.executor_cage." + k: v for k, v in t.items()}


MODELS = [(build_severing_blade, severing_blade_anims), (build_innocent_sentry, innocent_sentry_anims),
          (build_runaway_observer, runaway_observer_anims), (build_executor, executor_anims),
          (build_executor_cage, executor_cage_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(NexusPainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "severing_blade": dict(scale=7.0, center=(0, 18, 0), size=(220, 300)),
        "innocent_sentry": dict(scale=7.0, center=(0, 17, 0), size=(220, 300)),
        "runaway_observer": dict(scale=14.0, center=(0, 8, 0), size=(240, 240)),
        "executor": dict(scale=3.8, center=(0, 29, -2), size=(260, 320)),
        "executor_cage": dict(scale=4.5, center=(0, 24, 0), size=(240, 300)),
    }
    poses = {
        "severing_blade": {"arm_right": ((-150, 0, -25),), "arm_left": ((-150, 0, 25),)},
        "innocent_sentry": {"arm_right": ((-90, 0, 0),)},
        "runaway_observer": {"lens": ((0, 0, 0), 1.5)},
        "executor": {"arm_right": ((-150, 0, -20),), "arm_left": ((-150, 0, 20),), "shear_right_jaw": ((-50, 0, 0),),
                     "shear_left_jaw": ((-50, 0, 0),)},
        "executor_cage": {"cage": ((0, 0, 0), 1.3)},
    }
    hidden = {"executor": ("armor_broken",)}
    shown_broken = {"executor": ("armor",)}
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        base_pose = {b: ((0, 0, 0), 0.001) for b in hidden.get(name, ())}
        shown = posed(g, base_pose) if base_pose else g
        for yaw, pitch in ((150, 14), (-30, 14), (180, 0), (90, 0)):
            tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
        tiles.append(render_many([(posed(g, {**base_pose, **poses[name]}), tex)], yaw=150, pitch=14, **lay))
        if name in shown_broken:
            broken = {b: ((0, 0, 0), 0.001) for b in shown_broken[name]}
            tiles.append(render_many([(posed(g, broken), tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (36, 40, 48, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・正面・横・技の形・鎧が崩れた形）", fill=(235, 235, 220),
                               font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (26, 28, 34, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "nexus_models_check.png")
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
