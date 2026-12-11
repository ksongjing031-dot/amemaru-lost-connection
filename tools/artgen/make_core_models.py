"""19階「リンク・コアの守護領域」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月7日【補完】）。

  python3 tools/artgen/make_core_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の19階：リンク・コアの外殻。巨大な同心円の環が回り、光の糸を運ぶ循環路が走る。雑魚は環の守り手（古代の防衛機構）・
断絶の尖兵・白の軍勢（3章の白の眷属：白い幾何学の敵）。ボスは守護領域の四門（断絶・忘却・静寂・零化の4つの門の番人）。
作るもの（ファイルの名前は敵のIDと同じ）:
  ring_warden      環の守り手：暗い金属の体のまわりを、二つの金の環が回る（rings。投げている間は消す）。胸に青白い光。環の守りの間は、
                   まわりに光の帯（guard_glow）。大いなる環の守り手は、頭の金の飾り（crest）
  sever_vanguard   断絶の尖兵：白い刃を寄せ集めた細い兵。腕の先が長い刃。顔は細い刃に赤い一本の目。断絶の尖兵長は、額の赤い筋（crest）
  white_host       白の軍勢：白い多面体を積み上げた兵（胴と頭は、ななめに回した立方体）。白い槍。旗手は白い旗（banner）、糸をくわえた
                   白い影は、口の青白い糸（thread）
  gate_core        守護領域の核：宙に浮かぶ黒い球と、まわりを回る四色の環（断絶の赤・忘却の白・静寂の青・零化の灰）。最初の門が開くと、
                   球に光のひび（cracked）
  sever_keeper     断絶の門番：黒い鎧に赤。赤い糸切りの大鎌。角のある兜に、赤い横一文字の目
  oblivion_keeper  忘却の門番：白い鎧。顔のない白い面。右手に白い杖、左手に記憶を吸う灯
  silence_keeper   静寂の門番：青い鎧。口のない兜。右手に鳴らない大きな鐘（音のない刃では、頭の上に高く掲げる）
  null_keeper      零化の門番：灰色の鎧。目のところに、黒いひとつの穴。左手に何も映さない円い盾、右手に短い槌
  門の番人は、膝をつく（門が開く）と、頭の上に金の光の輪（open_ring）が出る
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_nexus_models import NEXUS  # noqa: E402
from make_sanctum_models import SanctumGeo, SanctumPainter  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

CORE = {
    # 外殻の暗い金属（青みの黒）
    "shell_metal": ramp("#14171E", "#1C2029", "#252A35", "#303644", "#3D4454", "#4D5568", "#616A80"),
    # 古代の防衛機構の青銅（くすんだ茶の金属）
    "warden_bronze": ramp("#2A221A", "#3A3024", "#4C3F2F", "#60503B", "#766349", "#8E795A", "#A8926E"),
    # 金の環
    "ring_gold": ramp("#5A3E12", "#7C561A", "#A07224", "#C49234", "#DDB052", "#EFCB7C", "#FBE6B0"),
    # 白の軍勢の白い多面体（面ごとに明るさが違う）
    "host_white": ramp("#9CA0A8", "#B4B8BE", "#C8CBD0", "#DADCE0", "#E8EAEC", "#F3F4F5", "#FFFFFF"),
    # 守護領域の核の黒い球
    "core_black": ramp("#05060A", "#0A0C12", "#10131C", "#171B26", "#202532", "#2A3040", "#363E52"),
    # 門の番人の鎧（門ごと）
    "keeper_sever": ramp("#121016", "#1A161E", "#241E28", "#302630", "#3C303C", "#4A3A48", "#5A4656"),
    "keeper_oblivion": ramp("#8A8E96", "#A2A6AE", "#BABEC4", "#D0D3D8", "#E2E4E8", "#F0F1F3", "#FDFDFD"),
    "keeper_silence": ramp("#1A2238", "#22304C", "#2C3E60", "#384E76", "#46608C", "#5874A2", "#6E8AB8"),
    "keeper_null": ramp("#2A2A2E", "#36363C", "#44444C", "#54545E", "#666670", "#7A7A84", "#90909A"),
    # 鐘の金属（青みのある鉄）
    "bell_metal": ramp("#232C3A", "#2E394A", "#3B4860", "#4A5974", "#5C6C88", "#72829C", "#8C9CB2"),
    # 何も映さない盾（くすんだ灰。まん中ほど暗い）
    "null_mirror": ramp("#18181C", "#222228", "#2E2E36", "#3C3C46", "#4C4C58", "#5E5E6A", "#72727E"),
    # 光る：リンク・コアの青白・四つの門の色・開いた門の金
    "glow_core": ramp("#2C6E8A", "#3A8AAA", "#4EA6C6", "#6CC2DE", "#94DAF0", "#C2EEFA", "#F0FCFF"),
    "glow_red": ramp("#6A1010", "#8A1C1A", "#AA2C26", "#C84236", "#E0604E", "#F08A76", "#FCC0B0"),
    "glow_blue": ramp("#22346A", "#2C4486", "#3A58A2", "#4E70BC", "#6A8CD2", "#90AEE4", "#C2D4F4"),
    "glow_grey": ramp("#3A3A42", "#4E4E58", "#64646E", "#7C7C86", "#9898A2", "#B4B4BC", "#D4D4DA"),
    "glow_ring": ramp("#8A6420", "#A87C2C", "#C6963C", "#DEB25A", "#F0CE82", "#FAE6B4", "#FFF8E6"),
}
for _k, _v in CORE.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v
KINDS = ["sever", "oblivion", "silence", "null"]
TRIM = {"sever": "glow_red", "oblivion": "glow_ring", "silence": "glow_blue", "null": "glow_grey"}


class CoreGeo(SanctumGeo):
    pass


class CorePainter(SanctumPainter):
    def ramp(self, name):
        return CORE.get(name) or super().ramp(name)

    def paint_shell_metal(self, c):
        """外殻の暗い金属：青みの黒。ふち（trim）は少し明るく、ところどころ細い継ぎ目（seams）"""
        d = c.edge_dist()
        tone = self.std(c, "shell_metal", base=3.5, noise=0.22, blob=0.3, up=1.2, down=1.0, specks=0.02)
        if c.el.tags.get("trim") and min(d.values()) == 0:
            tone += 0.9
        if c.el.tags.get("seams") and abs(float(c.n[1])) < 0.6 and c.j % 5 == 2:
            tone -= 0.8
        return pick(CORE["shell_metal"], tone)

    def paint_warden_bronze(self, c):
        tone = self.std(c, "warden_bronze", base=3.8, noise=0.3, blob=0.4, up=1.2, down=1.1, specks=0.05)
        if c.el.tags.get("rivets") is True and c.i % 4 == 1 and c.j % 4 == 1:
            tone += 1.4
        return pick(CORE["warden_bronze"], tone)

    def paint_ring_gold(self, c):
        tone = self.std(c, "ring_gold", base=4.3, noise=0.2, blob=0.25, up=1.3, down=1.1, specks=0.03)
        return pick(CORE["ring_gold"], tone)

    def paint_host_white(self, c):
        """白い多面体：面の向きで明るさをはっきり変える（上が明るく、下が暗い）。ふちは細い灰の線"""
        n = c.n
        tone = 4.4 + float(n[1]) * 1.2 + float(-n[2]) * 0.4 + float(-n[0]) * 0.2
        d = c.edge_dist()
        if min(d.values()) == 0:
            tone -= 0.9
        tone += (self.tex(c, 1901) - 0.5) * 0.15
        return pick(CORE["host_white"], tone)

    def paint_core_black(self, c):
        """守護領域の核の黒い球：深い黒に、ゆっくり脈打つような青い筋（veins）"""
        tone = 2.4 + (self.blob(c, 2.5, 1902) - 0.5) * 0.8 + self.bevel(c, up=0.8, down=0.6)
        if c.el.tags.get("veins") and hsh(c.i // 2, c.j // 2, 1903 + self.eid(c)) > 0.86:
            return pick(CORE["glow_core"], 2.6)
        return pick(CORE["core_black"], tone)

    def keeper(self, c, kind):
        """門の番人の鎧：門ごとの色。ふち（trim）は門の光の色。胸と肩に横の継ぎ目"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0 and abs(float(c.n[1])) < 0.7 and (c.i + c.j) % 3 != 0:
            return pick(CORE[TRIM[kind]], {"sever": 1.6, "oblivion": 2.8, "silence": 2.2, "null": 2.4}[kind]
                        + self.bevel(c, up=0.5, down=0.4))
        base = 4.0 if kind != "oblivion" else 4.6
        tone = self.std(c, "keeper_" + kind, base=base, noise=0.2, blob=0.3, up=1.2, down=1.1, specks=0.02)
        if c.el.tags.get("plates") and abs(float(c.n[1])) < 0.6 and c.j % 4 == 3:
            tone -= 0.7
        return pick(CORE["keeper_" + kind], tone)

    def paint_keeper_sever(self, c):
        return self.keeper(c, "sever")

    def paint_keeper_oblivion(self, c):
        return self.keeper(c, "oblivion")

    def paint_keeper_silence(self, c):
        return self.keeper(c, "silence")

    def paint_keeper_null(self, c):
        return self.keeper(c, "null")

    def paint_bell_metal(self, c):
        tone = self.std(c, "bell_metal", base=4.0, noise=0.2, blob=0.3, up=1.3, down=1.1, specks=0.03)
        if c.el.tags.get("bands") and abs(float(c.n[1])) < 0.6 and c.j % 4 == 1:
            tone += 0.9
        return pick(CORE["bell_metal"], tone)

    def paint_null_mirror(self, c):
        """何も映さない盾：まん中ほど暗い。光の照り返しがない（面取りもしない）"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        return pick(CORE["null_mirror"], 1.4 + r * 2.4)

    def paint_blade_red(self, c):
        """赤い刃（断絶の門番の大鎌）：鋼に、刃先が赤く光る"""
        d = c.edge_dist()
        if min(d.values()) == 0 and abs(float(c.n[1])) < 0.6:
            return pick(CORE["glow_red"], 4.6)
        tone = self.std(c, "shear_steel", base=3.6, noise=0.15, blob=0.2, up=1.2, down=1.0)
        return pick(NEXUS["shear_steel"], tone)

    def paint_glow_core(self, c):
        return self._glow(c, "glow_core", 1911)

    def paint_glow_red(self, c):
        return self._glow(c, "glow_red", 1912)

    def paint_glow_blue(self, c):
        return self._glow(c, "glow_blue", 1913)

    def paint_glow_grey(self, c):
        return self._glow(c, "glow_grey", 1914)

    def paint_glow_ring(self, c):
        return self._glow(c, "glow_ring", 1915)


# ================================================================ 道具

def ring(g, bone, name, center, radius, mat, seg=14, thick=1.2, height=1.6, tilt=0.0, glow=False):
    """環（seg 個の板を、まん中を軸に回して並べる。tilt：z 軸のまわりの傾き）"""
    cx, cy, cz = center
    L = 2.0 * math.pi * radius / seg * 1.08
    for k in range(seg):
        a = 360.0 * k / seg
        g.cube(bone, "%s_%d" % (name, k), (cx + radius - thick / 2.0, cy - height / 2.0, cz - L / 2.0), (thick, height, round(L, 3)),
               mat, rot=(0.0, a, tilt), pivot=(cx, cy, cz), glow=glow)


# ================================================================ 環の守り手

def build_ring_warden():
    g = CoreGeo("ring_warden", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-3, 10, 0), parent="root")
    g.bone("leg_left", (3, 10, 0), parent="root")
    g.bone("body", (0, 10, 0), parent="root")
    g.bone("head", (0, 30, 0), parent="body")
    g.bone("crest", (0, 36, 0), parent="head")
    g.bone("arm_right", (-7, 27, 0), parent="body")
    g.bone("arm_left", (7, 27, 0), parent="body")
    g.bone("rings", (0, 20, 0), parent="body")
    g.bone("ring_a", (0, 22, 0), parent="rings")
    g.bone("ring_b", (0, 17, 0), parent="rings")
    g.bone("guard_glow", (0, 20, 0), parent="body")
    # 脚（太い金属の脚と、平たい足）
    g.cube("leg_right", "leg_r", (-5, 2, -2.5), (4, 9, 5), "shell_metal", tags={"seams": True})
    g.cube("leg_left", "leg_l", (1, 2, -2.5), (4, 9, 5), "shell_metal", tags={"seams": True}, inflate=0.02)
    g.cube("leg_right", "foot_r", (-5.5, 0, -3.5), (5, 2, 6.5), "warden_bronze")
    g.cube("leg_left", "foot_l", (0.5, 0, -3.5), (5, 2, 6.5), "warden_bronze")
    # 胴（太い柱のような胴。胸の青銅の板と、青白い光）
    g.cube("body", "pelvis", (-5, 10, -3), (10, 4, 6), "warden_bronze", tags={"rivets": True})
    g.cube("body", "torso", (-6, 14, -4), (12, 13, 8), "shell_metal", tags={"trim": True, "seams": True})
    g.cube("body", "chest", (-5, 18, -4.6), (10, 7, 1), "warden_bronze", tags={"rivets": True})
    g.cube("body", "light", (-1.5, 20, -4.9), (3, 3, 0.5), "glow_core", glow=True)
    g.cube("body", "back_fin", (-1, 16, 4), (2, 10, 3), "shell_metal")
    # 頭（四角い頭に、横一文字の青白い目）
    g.cube("head", "head", (-3.5, 27, -3.5), (7, 7, 7), "shell_metal", tags={"trim": True})
    g.cube("head", "visor", (-2.5, 30, -3.8), (5, 1.2, 0.5), "glow_core", glow=True)
    g.cube("crest", "crest", (-0.5, 34, -3), (1, 4, 7), "ring_gold")
    g.cube("crest", "crest_tip", (-1, 37, -1), (2, 2, 2), "glow_ring", glow=True)
    # 腕（太い腕と、青銅の拳）
    g.cube("arm_right", "arm_r", (-10, 16, -2), (3.5, 11, 4), "shell_metal")
    g.cube("arm_left", "arm_l", (6.5, 16, -2), (3.5, 11, 4), "shell_metal")
    g.cube("arm_right", "fist_r", (-10.5, 12, -2.5), (4.5, 5, 5), "warden_bronze", tags={"rivets": True})
    g.cube("arm_left", "fist_l", (6, 12, -2.5), (4.5, 5, 5), "warden_bronze", tags={"rivets": True})
    # 二つの金の環（ring_b は傾いている）
    ring(g, "ring_a", "ring_a", (0, 22, 0), 10.0, "ring_gold", seg=16)
    ring(g, "ring_b", "ring_b", (0, 17, 0), 8.5, "ring_gold", seg=14, tilt=28.0)
    # 環の守り：まわりの光の帯
    ring(g, "guard_glow", "guard", (0, 20, 0), 12.0, "glow_core", seg=16, thick=0.3, height=8.0, glow=True)
    return g


def ring_warden_anims():
    punch = {"arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-110, 0, 0], 0.75: [-20, 0, 0], 1.0: [0, 0, 0]}}}
    t = {
        "idle": loop(12.0, {
            "body": {"rotation": {0: [0, 0, 0], 6.0: [0, 0, 1.5], 12.0: [0, 0, 0]}},
            "ring_a": {"rotation": {0: [0, 0, 0], 3.0: [0, 90, 0], 6.0: [0, 180, 0], 9.0: [0, 270, 0], 12.0: [0, 360, 0]}},
            "ring_b": {"rotation": {0: [0, 0, 0], 3.0: [0, -120, 0], 6.0: [0, -240, 0], 9.0: [0, -360, 0], 12.0: [0, -480, 0]}},
            "guard_glow": {"rotation": {0: [0, 0, 0], 12.0: [0, 1440, 0]}},
        }),
        "walk": loop(1.2, dict({
            "leg_right": {"rotation": {0: [18, 0, 0], 0.6: [-18, 0, 0], 1.2: [18, 0, 0]}},
            "leg_left": {"rotation": {0: [-18, 0, 0], 0.6: [18, 0, 0], 1.2: [-18, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.3: [0, 0.5, 0], 0.6: [0, 0, 0], 0.9: [0, 0.5, 0], 1.2: [0, 0, 0]}},
        }, ring_a={"rotation": {0: [0, 0, 0], 0.6: [0, 45, 0], 1.2: [0, 90, 0]}},
            ring_b={"rotation": {0: [0, 0, 0], 0.6: [0, -60, 0], 1.2: [0, -120, 0]}})),
        "attack": once(1.0, punch),
        "skill_strike": once(1.0, punch),
        # 環の投げ：右腕を後ろへ引き、横へ振りぬく
        "skill_throw": once(1.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.7: [-40, -60, -30], 0.95: [-80, 50, 0], 1.2: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.7: [0, -25, 0], 0.95: [0, 30, 0], 1.2: [0, 0, 0]}},
        }),
        "skill_catch": once(0.6, {"arm_right": {"rotation": {0: [-60, 0, -20], 0.6: [0, 0, 0]}}}),
        # 環の守り：両腕を開き、環を速く回す
        "skill_guard": once(1.2, dict({
            "arm_right": {"rotation": {0: [0, 0, 0], 0.4: [0, 0, 40], 1.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.4: [0, 0, -40], 1.2: [0, 0, 0]}},
        }, **{k: {"rotation": {0: [0, 0, 0], 1.2: [0, 720 if k == "ring_a" else -720, 0]}} for k in ("ring_a", "ring_b")})),
        "death": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.4: [-75, 0, 0]}, "position": {0: [0, 0, 0], 1.4: [0, -6, 0]}},
            "ring_a": {"position": {0: [0, 0, 0], 1.0: [0, -12, 0]}},
            "ring_b": {"position": {0: [0, 0, 0], 1.0: [0, -10, 0]}, "rotation": {0: [0, 0, 0], 1.0: [0, 0, 40]}},
        }, hold=True),
    }
    return {"animation.ring_warden." + k: v for k, v in t.items()}


# ================================================================ 断絶の尖兵

def build_sever_vanguard():
    g = CoreGeo("sever_vanguard", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2, 11, 0), parent="root")
    g.bone("leg_left", (2, 11, 0), parent="root")
    g.bone("body", (0, 11, 0), parent="root")
    g.bone("head", (0, 25, 0), parent="body")
    g.bone("crest", (0, 29, -2.5), parent="head")
    g.bone("arm_right", (-4.5, 23, 0), parent="body")
    g.bone("arm_left", (4.5, 23, 0), parent="body")
    # 脚：細い刃が2枚ずつ（すねは前へ少し傾く）
    g.cube("leg_right", "shin_r", (-3, 0, -1), (2, 11, 2), "shear_steel", rot=(8, 0, 0), pivot=(-2, 11, 0), tags={"edge": "left"})
    g.cube("leg_left", "shin_l", (1, 0, -1), (2, 11, 2), "shear_steel", rot=(8, 0, 0), pivot=(2, 11, 0), tags={"edge": "right"})
    g.cube("leg_right", "spur_r", (-2.5, 3, 1), (1, 6, 2), "shear_steel", rot=(-25, 0, 0), pivot=(-2, 6, 1))
    g.cube("leg_left", "spur_l", (1.5, 3, 1), (1, 6, 2), "shear_steel", rot=(-25, 0, 0), pivot=(2, 6, 1))
    # 胴：細い胴に、刃のかけらが重なる
    g.cube("body", "waist", (-2.5, 11, -1.5), (5, 4, 3), "host_white")
    g.cube("body", "torso", (-3.5, 15, -2), (7, 9, 4), "host_white")
    g.cube("body", "shard_c", (-1, 16, -3.2), (2, 7, 1.5), "shear_steel", rot=(0, 0, 12), pivot=(0, 19, -2.5), tags={"edge": "left"})
    g.cube("body", "shard_r", (-4.5, 19, -1.5), (2, 6, 3), "shear_steel", rot=(0, 0, 25), pivot=(-3.5, 22, 0))
    g.cube("body", "shard_l", (2.5, 19, -1.5), (2, 6, 3), "shear_steel", rot=(0, 0, -25), pivot=(3.5, 22, 0))
    # 頭：前へとがった刃。赤い一本の目
    g.cube("head", "head", (-2, 25, -2.5), (4, 6, 5), "shear_steel")
    g.cube("head", "blade_top", (-0.5, 30, -4), (1, 4, 6), "shear_steel", rot=(-20, 0, 0), pivot=(0, 30, 0), tags={"edge": "left"})
    g.cube("head", "eye", (-1.5, 27.5, -2.7), (3, 0.8, 0.4), "glow_red", glow=True)
    g.cube("crest", "crest", (-0.4, 26, -2.85), (0.8, 4.5, 0.4), "glow_red", glow=True)
    # 腕：細い腕の先が、長い刃
    g.cube("arm_right", "arm_r", (-6, 15, -1), (2, 8, 2), "host_white")
    g.cube("arm_left", "arm_l", (4, 15, -1), (2, 8, 2), "host_white")
    g.cube("arm_right", "blade_r", (-5.75, 1, -0.5), (1.5, 14, 1), "shear_steel", tags={"edge": "left"})
    g.cube("arm_left", "blade_l", (4.25, 1, -0.5), (1.5, 14, 1), "shear_steel", tags={"edge": "right"})
    return g


def sever_vanguard_anims():
    cut = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.35: [-100, 0, -30], 0.55: [-30, 0, 40], 0.8: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.35: [0, 20, 0], 0.55: [0, -20, 0], 0.8: [0, 0, 0]}},
    }
    t = {
        "idle": loop(2.0, {
            "body": {"rotation": {0: [4, 0, 0], 1.0: [6, 0, 0], 2.0: [4, 0, 0]}},
            "arm_right": {"rotation": {0: [10, 0, 8], 1.0: [14, 0, 10], 2.0: [10, 0, 8]}},
            "arm_left": {"rotation": {0: [10, 0, -8], 1.0: [14, 0, -10], 2.0: [10, 0, -8]}},
        }),
        "walk": loop(0.7, {
            "leg_right": {"rotation": {0: [25, 0, 0], 0.35: [-25, 0, 0], 0.7: [25, 0, 0]}},
            "leg_left": {"rotation": {0: [-25, 0, 0], 0.35: [25, 0, 0], 0.7: [-25, 0, 0]}},
            "body": {"rotation": {0: [12, 0, 0], 0.7: [12, 0, 0]}},
            "arm_right": {"rotation": {0: [30, 0, 10], 0.7: [30, 0, 10]}},
            "arm_left": {"rotation": {0: [30, 0, -10], 0.7: [30, 0, -10]}},
        }),
        "attack": once(0.8, cut),
        "skill_cut": once(0.8, cut),
        # 断ちの刃：身を低く、両腕の刃を後ろへ
        "skill_dash": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [35, 0, 0], 1.2: [35, 0, 0], 1.4: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [50, 0, 20], 1.2: [50, 0, 20], 1.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [50, 0, -20], 1.2: [50, 0, -20], 1.4: [0, 0, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 0.6: [-30, 0, 0], 1.4: [0, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 0.6: [20, 0, 0], 1.4: [0, 0, 0]}},
        }),
        # 断絶の号令：右の刃を高く掲げる
        "skill_order": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-175, 0, 0], 1.3: [-175, 0, 0], 1.6: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [-20, 0, 0], 1.6: [0, 0, 0]}},
        }),
        "death": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [-70, 0, 20]}, "position": {0: [0, 0, 0], 1.0: [0, -7, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-40, 0, 50]}},
        }, hold=True),
    }
    return {"animation.sever_vanguard." + k: v for k, v in t.items()}


# ================================================================ 白の軍勢

def build_white_host():
    g = CoreGeo("white_host", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2, 8, 0), parent="root")
    g.bone("leg_left", (2, 8, 0), parent="root")
    g.bone("body", (0, 8, 0), parent="root")
    g.bone("head", (0, 21, 0), parent="body")
    g.bone("thread", (0, 23, -3), parent="head")
    g.bone("arm_right", (-5.5, 18, 0), parent="body")
    g.bone("spear", (-6.5, 11, 0), parent="arm_right")
    g.bone("arm_left", (5.5, 18, 0), parent="body")
    g.bone("banner", (7, 10, 0), parent="arm_left")
    # 脚（白い四角い柱）
    g.cube("leg_right", "leg_r", (-3.5, 0, -1.5), (3, 8, 3), "host_white")
    g.cube("leg_left", "leg_l", (0.5, 0, -1.5), (3, 8, 3), "host_white", inflate=0.02)
    # 胴：ななめに回した立方体（ひし形に見える）と、首の小さな立方体
    g.cube("body", "torso", (-4, 9, -4), (8, 9, 8), "host_white", rot=(0, 45, 0), pivot=(0, 13.5, 0))
    g.cube("body", "collar", (-2.5, 18, -2.5), (5, 2, 5), "host_white")
    # 頭：二方向にかたむけた立方体（八面体のように見える）。まん中に黒い目
    g.cube("head", "head", (-3, 21, -3), (6, 6, 6), "host_white", rot=(35, 45, 0), pivot=(0, 24, 0))
    g.cube("head", "eye", (-1, 23.5, -4.4), (2, 1, 0.6), "null_void")
    g.cube("thread", "thread", (-0.3, 22.5, -9.5), (0.6, 0.6, 6.5), "glow_core", glow=True)
    g.cube("thread", "thread_end", (-0.3, 19.5, -9.5), (0.6, 3.6, 0.6), "glow_core", glow=True)
    # 腕（白い棒）
    g.cube("arm_right", "arm_r", (-7, 10, -1.25), (2.5, 9, 2.5), "host_white")
    g.cube("arm_left", "arm_l", (4.5, 10, -1.25), (2.5, 9, 2.5), "host_white")
    # 白い槍（前へ向けて持つ）
    g.cube("spear", "shaft", (-6.25, 10.5, -14), (1, 1, 20), "shear_steel")
    g.cube("spear", "tip", (-6.75, 10, -17), (2, 2, 3), "host_white", rot=(0, 45, 0), pivot=(-5.75, 11, -15.5))
    # 旗手の白い旗（左手に、高い竿）
    g.cube("banner", "pole", (6.5, 4, -0.5), (1, 30, 1), "shell_metal")
    g.cube("banner", "flag", (7.5, 24, -0.25), (10, 9, 0.5), "host_white")
    g.cube("banner", "flag_mark", (11, 27, -0.4), (3, 3, 0.2), "null_void")
    g.cube("banner", "pole_top", (6, 34, -1), (2, 2, 2), "host_white", rot=(0, 45, 0), pivot=(7, 35, 0))
    return g


def white_host_anims():
    thrust = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.4: [20, 0, 0], 0.6: [-30, 0, 0], 0.9: [0, 0, 0]},
                      "position": {0: [0, 0, 0], 0.4: [0, 0, 2], 0.6: [0, 0, -4], 0.9: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, 0.4, 0], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.5: [0, 12, 0], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.25: [0, 0.4, 0], 0.5: [0, 0, 0], 0.75: [0, 0.4, 0], 1.0: [0, 0, 0]}},
        }),
        "attack": once(0.9, thrust),
        "skill_thrust": once(0.9, thrust),
        # 旗を振る（旗手）
        "skill_call": once(1.6, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.4: [-30, 0, -30], 0.8: [-30, 0, 20], 1.2: [-30, 0, -30], 1.6: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.4: [-20, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 倒れると、ばらばらにほどける
        "death": once(1.2, {
            "head": {"position": {0: [0, 0, 0], 0.8: [0, -6, -4]}, "scale": {0: [1, 1, 1], 1.1: [0.2, 0.2, 0.2]}},
            "body": {"scale": {0: [1, 1, 1], 1.1: [0.3, 0.1, 0.3]}, "position": {0: [0, 0, 0], 1.0: [0, -6, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, 70]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, -70]}},
        }, hold=True),
    }
    return {"animation.white_host." + k: v for k, v in t.items()}


# ================================================================ 守護領域の核

RING_MATS = [("glow_red", 13.0, 0.0), ("glow_ring", 15.5, 32.0), ("glow_blue", 18.0, -32.0), ("glow_grey", 20.5, 64.0)]


def build_gate_core():
    g = CoreGeo("gate_core", 128, 128)
    C = (0, 18, 0)
    g.bone("root", (0, 0, 0))
    g.bone("orb", C, parent="root")
    g.bone("cracked", C, parent="orb")
    for k in range(4):
        g.bone("ring_%d" % k, C, parent="root")
    # 黒い球（大きな立方体に、三つの向きの板を重ねて丸く見せる）
    g.cube("orb", "orb", (-6, 12, -6), (12, 12, 12), "core_black", tags={"veins": True})
    g.cube("orb", "orb_x", (-7.5, 14, -4), (15, 8, 8), "core_black", tags={"veins": True})
    g.cube("orb", "orb_y", (-4, 10.5, -4), (8, 15, 8), "core_black", tags={"veins": True})
    g.cube("orb", "orb_z", (-4, 14, -7.5), (8, 8, 15), "core_black", tags={"veins": True})
    g.cube("orb", "eye", (-1.5, 16.5, -7.8), (3, 3, 0.4), "glow_core", glow=True)
    # 光のひび（最初の門が開くと出る）
    for k, (x, y, rz) in enumerate(((-3.5, 15, 30), (2.5, 20, -40), (0, 13, 70), (-5, 21, -20))):
        g.cube("cracked", "crack_%d" % k, (x, y, -7.7), (4, 0.6, 0.3), "glow_core", rot=(0, 0, rz), pivot=(x + 2, y + 0.3, -7.6),
               glow=True)
    for k, (mat, radius, tilt) in enumerate(RING_MATS):
        ring(g, "ring_%d" % k, "ring_%d" % k, C, radius, mat, seg=18, thick=1.0, height=1.4, tilt=tilt, glow=True)
    return g


def gate_core_anims():
    speeds = [(8.0, 1.0), (11.0, -1.0), (14.0, 1.0), (17.0, -1.0)]
    idle = {"orb": {"position": {0: [0, 0, 0], 1.5: [0, 0.6, 0], 3.0: [0, 0, 0], 4.5: [0, -0.6, 0], 6.0: [0, 0, 0]},
                    "rotation": {0: [0, 0, 0], 6.0: [0, 60, 0]}}}
    # 環は、長さ 6 秒のくり返しに合わせて、それぞれの速さで回る（6 秒で回る角度は、360 の倍数にそろえない：ずれて見える）
    for k, (sec, sign) in enumerate(speeds):
        idle["ring_%d" % k] = {"rotation": {0: [0, 0, 0], 6.0: [0, sign * 360.0 * round(6.0 / sec * 4) / 4, 0]}}
    t = {
        "idle": loop(6.0, idle),
        "walk": loop(6.0, idle),
        "awaken": once(1.4, {
            "orb": {"scale": {0: [1, 1, 1], 0.5: [1.25, 1.25, 1.25], 1.4: [1, 1, 1]}},
            **{"ring_%d" % k: {"rotation": {0: [0, 0, 0], 1.4: [0, (k + 1) * 180, 0]}} for k in range(4)},
        }),
        "crack": once(1.0, {"orb": {"position": {0: [0, 0, 0], 0.1: [0.6, 0, 0], 0.2: [-0.6, 0, 0], 0.3: [0.4, 0, 0], 0.4: [0, 0, 0]}}}),
        "shatter": once(2.0, {
            "orb": {"scale": {0: [1, 1, 1], 0.8: [1.5, 1.5, 1.5], 1.4: [0.05, 0.05, 0.05]}},
            **{"ring_%d" % k: {"scale": {0: [1, 1, 1], 1.4: [1.8, 1.8, 1.8], 2.0: [0.01, 0.01, 0.01]}} for k in range(4)},
        }, hold=True),
        "death": once(2.0, {
            "orb": {"scale": {0: [1, 1, 1], 1.0: [0.05, 0.05, 0.05]}},
            **{"ring_%d" % k: {"scale": {0: [1, 1, 1], 1.0: [0.01, 0.01, 0.01]}} for k in range(4)},
        }, hold=True),
    }
    return {"animation.gate_core." + k: v for k, v in t.items()}


# ================================================================ 門の番人（4種）

def build_keeper(kind):
    name = kind + "_keeper"
    mat = "keeper_" + kind
    glow = TRIM[kind] if kind != "oblivion" else "glow_ring"
    g = CoreGeo(name, 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-4, 24, 0), parent="root")
    g.bone("leg_left", (4, 24, 0), parent="root")
    g.bone("body", (0, 24, 0), parent="root")
    g.bone("head", (0, 47, 0), parent="body")
    g.bone("arm_right", (-11, 43, 0), parent="body")
    g.bone("weapon", (-12, 30, 0), parent="arm_right")
    g.bone("arm_left", (11, 43, 0), parent="body")
    g.bone("offhand", (12, 30, 0), parent="arm_left")
    g.bone("open_ring", (0, 66, 0), parent="root")
    # 脚（すね当てと、重い靴）
    g.cube("leg_right", "greave_r", (-7, 3, -3.5), (6, 21, 7), mat, tags={"plates": True})
    g.cube("leg_left", "greave_l", (1, 3, -3.5), (6, 21, 7), mat, tags={"plates": True}, inflate=0.02)
    g.cube("leg_right", "boot_r", (-7.5, 0, -4.5), (7, 3, 9), mat, tags={"trim": True})
    g.cube("leg_left", "boot_l", (0.5, 0, -4.5), (7, 3, 9), mat, tags={"trim": True})
    g.cube("leg_right", "knee_r", (-6.5, 12, -4.3), (5, 4, 1), mat, tags={"trim": True})
    g.cube("leg_left", "knee_l", (1.5, 12, -4.3), (5, 4, 1), mat, tags={"trim": True})
    # 胴（腰の板・胸当て・肩当て。胸のまん中に門の色の光）
    g.cube("body", "waist", (-8, 24, -5), (16, 6, 10), mat, tags={"plates": True})
    g.cube("body", "skirt_f", (-7.5, 17, -5.6), (15, 8, 1), mat, tags={"trim": True})
    g.cube("body", "skirt_b", (-7.5, 17, 4.6), (15, 8, 1), mat, tags={"trim": True})
    g.cube("body", "torso", (-9, 30, -6), (18, 16, 12), mat, tags={"trim": True, "plates": True})
    g.cube("body", "emblem", (-2, 37, -6.5), (4, 4, 0.5), glow, glow=True)
    g.cube("body", "pauldron_r", (-16, 40, -6.5), (7, 6, 13), mat, tags={"trim": True})
    g.cube("body", "pauldron_l", (9, 40, -6.5), (7, 6, 13), mat, tags={"trim": True})
    # 頭（兜）
    g.cube("head", "helm", (-5, 46, -5), (10, 12, 10), mat, tags={"trim": True})
    if kind == "sever":
        g.cube("head", "visor", (-4, 51, -5.3), (8, 1, 0.5), "glow_red", glow=True)
        g.cube("head", "horn_r", (-7, 54, -1), (2, 7, 2), mat, rot=(0, 0, 25), pivot=(-5, 55, 0))
        g.cube("head", "horn_l", (5, 54, -1), (2, 7, 2), mat, rot=(0, 0, -25), pivot=(5, 55, 0))
    elif kind == "oblivion":
        g.cube("head", "mask", (-4, 47, -5.6), (8, 9, 0.6), "mask_white")
        g.cube("head", "hood", (-5.5, 52, -5.5), (11, 7, 11), "keeper_oblivion", tags={"trim": True})
    elif kind == "silence":
        g.cube("head", "eyes", (-3.5, 53, -5.3), (7, 1, 0.5), "glow_blue", glow=True)
        g.cube("head", "jaw", (-4.5, 46, -5.6), (9, 5, 1), "bell_metal", tags={"bands": True})
        g.cube("head", "crest", (-1, 58, -3), (2, 3, 7), "bell_metal")
    else:
        g.cube("head", "void_eye", (-2, 51, -5.3), (4, 4, 0.5), "null_void")
        g.cube("head", "ring_eye", (-2.5, 50.5, -5.45), (5, 5, 0.2), "glow_grey", glow=True)
    # 腕
    g.cube("arm_right", "arm_r", (-14, 30, -3), (5, 14, 6), mat, tags={"plates": True})
    g.cube("arm_left", "arm_l", (9, 30, -3), (5, 14, 6), mat, tags={"plates": True})
    g.cube("arm_right", "gauntlet_r", (-14.5, 26, -3.5), (6, 5, 7), mat, tags={"trim": True})
    g.cube("arm_left", "gauntlet_l", (8.5, 26, -3.5), (6, 5, 7), mat, tags={"trim": True})
    # 門ごとの得物
    if kind == "sever":
        # 赤い糸切りの大鎌（長い柄と、前へ曲がる刃）
        g.cube("weapon", "pole", (-12.5, 6, -1), (2, 58, 2), "shell_metal")
        g.cube("weapon", "collar", (-13, 60, -1.5), (3, 3, 3), "glow_red", glow=True)
        g.cube("weapon", "blade_1", (-12.25, 58, -13), (1.5, 5, 12), "blade_red")
        g.cube("weapon", "blade_2", (-12.25, 55, -21), (1.5, 5, 9), "blade_red")
        g.cube("weapon", "blade_3", (-12.25, 51, -25), (1.5, 5, 5), "blade_red")
        g.cube("weapon", "blade_4", (-12.25, 48, -27), (1.5, 4, 3), "blade_red")
    elif kind == "oblivion":
        # 白い杖（上に光る玉）と、左手の灯
        g.cube("weapon", "staff", (-12.5, 6, -1), (2, 50, 2), "mask_white")
        g.cube("weapon", "orb", (-14, 56, -2.5), (5, 5, 5), "glow_ring", glow=True)
        g.cube("offhand", "chain", (12, 22, -0.5), (1, 6, 1), "shell_metal")
        g.cube("offhand", "lantern", (10, 15, -2.5), (5, 7, 5), "mask_white", tags={"trim": True})
        g.cube("offhand", "flame", (11, 16.5, -1.5), (3, 4, 3), "glow_ring", glow=True)
    elif kind == "silence":
        # 鳴らない大きな鐘（舌がない）
        g.cube("weapon", "handle", (-13, 23, -1), (2, 6, 2), "shell_metal")
        g.cube("weapon", "bell_top", (-15, 18, -3), (6, 5, 6), "bell_metal", tags={"bands": True})
        g.cube("weapon", "bell_mid", (-16, 12, -4), (8, 6, 8), "bell_metal", tags={"bands": True})
        g.cube("weapon", "bell_lip", (-17, 9, -5), (10, 3, 10), "bell_metal", tags={"bands": True})
    else:
        # 何も映さない円い盾と、短い槌
        g.cube("offhand", "shield_a", (14.5, 18, -7), (1.5, 16, 14), "null_mirror")
        g.cube("offhand", "shield_b", (14.5, 20, -9), (1.5, 12, 18), "null_mirror")
        g.cube("offhand", "shield_c", (14.5, 16, -5), (1.5, 20, 10), "null_mirror")
        g.cube("offhand", "shield_rim", (16, 25, -1), (0.5, 2, 2), "glow_grey", glow=True)
        g.cube("weapon", "haft", (-12.5, 16, -1), (2, 14, 2), "shell_metal")
        g.cube("weapon", "head", (-14.5, 12, -3), (6, 6, 6), mat, tags={"trim": True})
    # 門が開いた（膝をついた）ときの、頭の上の金の光の輪
    ring(g, "open_ring", "open", (0, 66, 0), 7.0, "glow_ring", seg=14, thick=0.8, height=1.0, glow=True)
    return g


def keeper_anims(kind):
    name = kind + "_keeper"
    strike = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-120, 0, -25], 0.75: [-20, 0, 30], 1.0: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 20, 0], 0.75: [0, -25, 0], 1.0: [0, 0, 0]}},
    }
    bind = {
        "sever": {"arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-90, 0, 0], 1.2: [-90, 0, 0], 1.6: [0, 0, 0]}}},
        "oblivion": {"arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-80, -20, 0], 1.4: [-80, -20, 0], 1.8: [0, 0, 0]}},
                     "head": {"rotation": {0: [0, 0, 0], 0.6: [10, 0, 0], 1.8: [0, 0, 0]}}},
        # 音のない刃：鐘を頭の上に高く掲げる（音も床の印もない。この動きだけが合図）
        "silence": {"arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-170, 0, 15], 1.2: [-170, 0, 15], 1.4: [-60, 0, 0], 1.8: [0, 0, 0]}},
                    "body": {"rotation": {0: [0, 0, 0], 0.5: [-8, 0, 0], 1.3: [12, 0, 0], 1.8: [0, 0, 0]}}},
        "null": {"arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-90, 0, 0], 1.2: [-90, 0, 0], 1.6: [0, 0, 0]}}},
    }[kind]
    special = {
        "sever": {"arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-60, -40, 0], 1.1: [-80, 60, 0], 1.5: [0, 0, 0]}},
                  "body": {"rotation": {0: [0, 0, 0], 0.8: [0, -30, 0], 1.1: [0, 30, 0], 1.5: [0, 0, 0]}}},
        "oblivion": {"arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-100, 0, 0], 1.5: [0, 0, 0]}}},
        "silence": {"arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-120, 0, 0], 0.9: [-60, 0, 0], 1.2: [-120, 0, 0], 1.5: [0, 0, 0]}}},
        "null": {"arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-70, 0, -30], 1.5: [0, 0, 0]}},
                 "body": {"position": {0: [0, 0, 0], 0.8: [0, -2, 0], 1.5: [0, 0, 0]}}},
    }[kind]
    gate_len = 6.0 if kind == "silence" else 2.4
    gate = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-150, 0, 30], gate_len - 0.4: [-150, 0, 30], gate_len: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-150, 0, -30], gate_len - 0.4: [-150, 0, -30], gate_len: [0, 0, 0]}},
        "head": {"rotation": {0: [0, 0, 0], 0.6: [-25, 0, 0], gate_len - 0.4: [-25, 0, 0], gate_len: [0, 0, 0]}},
    }
    if kind == "silence":
        # 祈り：両手を胸の前で組み、頭を垂れる
        gate = {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-60, 30, 0], 5.6: [-60, 30, 0], 6.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-60, -30, 0], 5.6: [-60, -30, 0], 6.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [25, 0, 0], 5.6: [25, 0, 0], 6.0: [0, 0, 0]}},
        }
    kneel = {
        "body": {"rotation": {0: [0, 0, 0], 1.0: [18, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -9, 0]}},
        "leg_right": {"rotation": {0: [0, 0, 0], 1.0: [-80, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -4, -3]}},
        "leg_left": {"rotation": {0: [0, 0, 0], 1.0: [10, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -8, 4]}},
        "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-20, 0, 10]}},
        "head": {"rotation": {0: [0, 0, 0], 1.0: [25, 0, 0]}},
    }
    rise = {b: {k: {0: list(v[1.0]), 1.0: [0, 0, 0]} for k, v in ch.items()} for b, ch in kneel.items()}
    t = {
        "idle": loop(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, -1.2], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.0: [0, 6, 0], 4.0: [0, 0, 0]}},
            "open_ring": {"rotation": {0: [0, 0, 0], 4.0: [0, 360, 0]}},
        }),
        "walk": loop(1.4, {
            "leg_right": {"rotation": {0: [16, 0, 0], 0.7: [-16, 0, 0], 1.4: [16, 0, 0]}},
            "leg_left": {"rotation": {0: [-16, 0, 0], 0.7: [16, 0, 0], 1.4: [-16, 0, 0]}},
            "arm_left": {"rotation": {0: [-8, 0, 0], 0.7: [8, 0, 0], 1.4: [-8, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.35: [0, 0.6, 0], 0.7: [0, 0, 0], 1.05: [0, 0.6, 0], 1.4: [0, 0, 0]}},
        }),
        "attack": once(1.0, strike),
        "skill_strike": once(1.0, strike),
        # 門の一閃：大きく振りかぶって、横一文字に
        "skill_slash": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.4: [-150, -30, -40], 1.65: [-70, 60, 30], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.4: [-5, -35, 0], 1.65: [10, 40, 0], 2.0: [0, 0, 0]}},
        }),
        # 環の波：得物を高く掲げて、地面へ打ちおろす
        "skill_wave": once(1.9, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.3: [-175, 0, 10], 1.55: [-30, 0, 0], 1.9: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.3: [-175, 0, -10], 1.55: [-30, 0, 0], 1.9: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.3: [-12, 0, 0], 1.55: [22, 0, 0], 1.9: [0, 0, 0]}},
        }),
        # 門の波動：両腕を左右に開く
        "skill_volley": once(2.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 80], 1.9: [0, 0, 80], 2.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -80], 1.9: [0, 0, -80], 2.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-20, 0, 0], 2.2: [0, 0, 0]}},
        }),
        "skill_special": once(1.5, special),
        "skill_bind": once(1.8, bind),
        "skill_gate": once(gate_len, gate),
        # 膝をつく（門が開く）・立ち上がる
        "fallen": once(1.0, kneel, hold=True),
        "stunned": once(1.0, kneel, hold=True),
        "rise": once(1.0, rise),
        "death": once(2.4, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [18, 0, 0], 2.2: [70, 0, 0]}, "position": {0: [0, 0, 0], 2.2: [0, -16, 0]}},
            "weapon": {"rotation": {0: [0, 0, 0], 1.4: [40, 0, 60]}},
            "open_ring": {"scale": {0: [1, 1, 1], 1.0: [1.6, 1.6, 1.6], 2.0: [0.01, 0.01, 0.01]}},
        }, hold=True),
    }
    return {"animation.%s.%s" % (name, k): v for k, v in t.items()}


MODELS = [
    (build_ring_warden, ring_warden_anims),
    (build_sever_vanguard, sever_vanguard_anims),
    (build_white_host, white_host_anims),
    (build_gate_core, gate_core_anims),
] + [((lambda k: (lambda: build_keeper(k)))(k), (lambda k: (lambda: keeper_anims(k)))(k)) for k in KINDS]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(CorePainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "ring_warden": dict(scale=6.0, center=(0, 19, 0), size=(260, 300)),
        "sever_vanguard": dict(scale=7.5, center=(0, 16, 0), size=(240, 300)),
        "white_host": dict(scale=7.0, center=(0, 15, 0), size=(240, 300)),
        "gate_core": dict(scale=4.5, center=(0, 18, 0), size=(300, 300)),
    }
    for k in KINDS:
        layout[k + "_keeper"] = dict(scale=3.6, center=(0, 32, 0), size=(300, 380))
    poses = {
        "ring_warden": {"arm_right": ((-110, 0, 0),)},
        "sever_vanguard": {"arm_right": ((-100, 0, -30),), "body": ((20, 0, 0),)},
        "white_host": {"arm_left": ((-30, 0, -30),)},
        "gate_core": {"ring_0": ((0, 60, 0),), "ring_1": ((0, -40, 0),)},
    }
    for k in KINDS:
        poses[k + "_keeper"] = {"arm_right": ((-150, 0, 30),), "arm_left": ((-150, 0, -30),)}
    variants = {
        "ring_warden": [("guard_glow",), ("crest", "rings")],
        "sever_vanguard": [(), ("crest",)],
        "white_host": [("banner", "thread"), ("thread",)],
        "gate_core": [("cracked",), ()],
    }
    for k in KINDS:
        variants[k + "_keeper"] = [("open_ring",), ()]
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
    path = os.path.join(out_dir, "core_models_check.png")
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
