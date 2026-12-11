"""12階「溶岩の工房」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_forge_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の12階：溶岩の上の古代の大工房。巨大な金床、自動で動く槌の腕、鋳型、運搬帯。第3章の色は赤橙・真鍮・黒曜石・青い回路。
作るもの（ファイルの名前は敵のIDと同じ）:
  auto_hammer   自動槌：床に据えつけた黒鉄の柱。上の真鍮の軸から前へのびる腕（arm）の先に、大きな槌の頭（hammer）。歯車と青い回路の目
  molten_slime  溶鉄スライム：赤橙に光る溶けた鉄のかたまり（光る）。表面に黒い滓（slag）のまだら。固まると黒い殻（shell。ふだんは
                大きさ 0。hardened のアニメーションで大きくなる）
  mold_knight   鋳型の騎士：鋳鉄の騎士。細い目のすき間が赤く光る兜。左手に分厚い盾（shield）、右手に鋳物の剣（sword）
  spark_sprite  火花の精：まん中に白く光る火の芯（core）。まわりを4つの火花（orbit）が回り、上に炎の揺らぎ（wisps）
  forge_hound   炉の番犬：黒鉄の骨組みの犬。肋骨のすき間と背の継ぎ目、口の奥が炉の火で光る。あご（jaw）と尾（tail）
  forgeheart    炉心の巨人フォージハート：黒鉄の巨人。両腕と両肩の燃える鎧（plate_*。熱い間は赤い光 hot_* が重なる。冷えると消える）。
                胸の扉（core_door。開くと消え、炉心 core_glow が光る。ひびは core_crack）。右手に大きな槌（hammer）。背に二本の煙突
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_mine_models import MINE, MineGeo, MinePainter  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

FORGE = {
    # 黒鉄（巨人・番犬・自動槌の体）
    "black_iron": ramp("#0C0C10", "#15151A", "#1F1F25", "#2A2A31", "#37373F", "#47474F", "#5C5C66"),
    # 鋳鉄（鋳型の騎士。青みの灰）
    "cast_iron": ramp("#121519", "#1B1F24", "#252A31", "#30363E", "#3D444D", "#4D555F", "#626B76"),
    # 滓（溶鉄スライムの黒い皮）
    "slag": ramp("#120A08", "#1C100C", "#281610", "#341E16", "#42281C", "#523224", "#643E2E"),
    # 光る：溶けた鉄・火花・炉心の金・冷却材の青
    "glow_molten": ramp("#8A2A06", "#B8420C", "#E06414", "#F68A26", "#FFB04A", "#FFD27A", "#FFF0C0"),
    "glow_spark": ramp("#A86A10", "#D08E1C", "#F0B430", "#FFD050", "#FFE480", "#FFF2B8", "#FFFFF0"),
    "glow_core": ramp("#8A5208", "#B8740E", "#E09A18", "#F8BE30", "#FFD860", "#FFEC9C", "#FFFAE0"),
    "glow_hot": ramp("#6A1404", "#94220A", "#C23A10", "#E2561A", "#F8782A", "#FFA050", "#FFD090"),
}
for _k, _v in FORGE.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class ForgeGeo(MineGeo):
    pass


class ForgePainter(MinePainter):
    def ramp(self, name):
        return FORGE.get(name) or super().ramp(name)

    def paint_black_iron(self, c):
        """黒鉄：板の継ぎ目（seams）・角の真鍮の鋲（rivets）・炉の照り返し（heat：下ほど赤い）"""
        tone = self.std(c, "black_iron", base=3.4, noise=0.3, blob=0.4, up=1.3, down=1.0, specks=0.02)
        if c.el.tags.get("rivets") and (c.i in (1, c.W - 2)) and (c.j in (1, c.H - 2)) and c.W > 3 and c.H > 3:
            return pick(MINE["brass"], 4.8)
        if c.el.tags.get("seams") and abs(float(c.n[1])) < 0.6 and c.j % 5 == 4:
            tone -= 0.8
        if c.el.tags.get("heat") and c.face.d not in ("up",) and c.j >= c.H - 2 and hsh(c.i, c.j, 601 + self.eid(c)) < 0.4:
            return pick(MINE["glow_ember"], 2.4)
        return pick(FORGE["black_iron"], tone)

    def paint_cast_iron(self, c):
        """鋳鉄：鋳肌のざらつき・鋳型の合わせ目（parting：縦のまん中の線）"""
        tone = self.std(c, "cast_iron", base=3.6, noise=0.45, blob=0.4, up=1.4, down=1.0, specks=0.05)
        if c.el.tags.get("parting") and c.face.d in ("front", "back") and c.i == c.W // 2:
            tone -= 1.0
        if c.el.tags.get("bands") and abs(float(c.n[1])) < 0.6 and c.j % 4 == 0:
            tone -= 0.7
        return pick(FORGE["cast_iron"], tone)

    def paint_slag(self, c):
        tone = self.std(c, "slag", base=3.2, noise=0.5, blob=0.5, up=1.0, down=0.8, specks=0.05)
        rgb = pick(FORGE["slag"], tone)
        return (*rgb[:3], 255)

    def paint_glow_molten(self, c):
        """溶けた鉄：ゆっくり流れる明るい筋と、黒い滓の点"""
        flow = math.sin(c.p[0] * 0.9 + c.p[1] * 0.5 + c.p[2] * 0.7) + math.sin(c.p[2] * 1.3 - c.p[1] * 0.4)
        tone = 3.8 + flow * 0.45 + (self.tex(c, 611) - 0.5) * 0.4
        if c.el.tags.get("crust") and hsh(c.i // 2, c.j // 2, 612 + self.eid(c)) < 0.07 and hsh(c.i, c.j, 614) < 0.7:
            return pick(FORGE["slag"], 2.6 + self.tex(c, 613))
        return pick(FORGE["glow_molten"], tone)

    def paint_glow_spark(self, c):
        tone = 4.4 + (self.tex(c, 621) - 0.5) * 0.6
        if min(c.edge_dist().values()) >= 1:
            tone += 1.2
        return pick(FORGE["glow_spark"], tone)

    def paint_glow_core(self, c):
        """炉心の金：まん中ほど白く明るい"""
        d = c.edge_dist()
        inner = min(d.values()) if d else 0
        tone = 3.6 + min(2.4, inner * 0.5) + (self.tex(c, 631) - 0.5) * 0.4
        return pick(FORGE["glow_core"], tone)

    def paint_glow_hot(self, c):
        """燃える鎧の赤い光：縁ほど明るく、まん中に熱のゆらぎ"""
        d = c.edge_dist()
        edge = min(d.values()) if d else 0
        tone = 3.4 + (1.4 if edge == 0 else 0.0) + (self.tex(c, 641) - 0.5) * 0.7
        rgb = pick(FORGE["glow_hot"], tone)
        return (*rgb[:3], 255 if edge == 0 else 200)

    def paint_glow_crack(self, c):
        """炉心のひび：ジグザグの線だけ（ほかは透明）"""
        x = c.i
        y = c.j
        line = abs(((x * 3 + (y // 2) * 5) % 9) - 4) <= 0
        if not (line or (x + y * 2) % 7 == 0):
            return None
        return pick(FORGE["glow_spark"], 4.8)


# ================================================================ 自動槌

def build_auto_hammer():
    g = ForgeGeo("auto_hammer", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("base", (0, 0, 0), parent="root")
    g.bone("arm", (0, 33, 0), parent="base")
    g.bone("hammer", (0, 30, -21), parent="arm")
    g.bone("gear", (5.2, 22, 0), parent="base")
    # 柱（床の台座・黒鉄の柱・真鍮の帯）
    g.cube("base", "plinth", (-7, 0, -7), (14, 4, 14), "black_iron", tags={"rivets": True})
    g.cube("base", "column", (-4.5, 4, -4.5), (9, 26, 9), "black_iron", tags={"seams": True, "heat": True})
    g.cube("base", "band_low", (-5, 9, -5), (10, 2, 10), "brass")
    g.cube("base", "band_high", (-5, 24, -5), (10, 2, 10), "brass")
    g.cube("base", "eye", (-2, 18, -4.8), (4, 2, 0), "glow_circuit", glow=True)
    # 上の軸の箱
    g.cube("base", "hub", (-6, 30, -6), (12, 7, 12), "brass")
    g.cube("base", "hub_cap", (-4, 37, -4), (8, 2, 8), "black_iron", tags={"rivets": True})
    # 横の歯車（回る）
    g.cube("gear", "gear_disc", (4.6, 18, -4), (1, 8, 8), "brass")
    for k in range(4):
        a = k * 45
        g.cube("gear", "gear_tooth_%d" % k, (4.4, 21.5, -5.5), (1.4, 1, 11), "brass", rot=(a, 0, 0), pivot=(5.2, 22, 0))
    # 腕（前へのびる黒鉄の梁と、ピストン）
    g.cube("arm", "beam", (-2.5, 31, -22), (5, 4, 22), "black_iron", tags={"rivets": True})
    g.cube("arm", "piston", (-1.5, 27, -10), (3, 4, 3), "drill_steel")
    g.cube("arm", "piston_rod", (-1, 22, -9.5), (2, 5, 2), "brass")
    # 槌の頭（大きな黒い鉄の塊。打つ面は黒い鋼。真鍮の縁）
    g.cube("hammer", "head", (-6, 21, -27), (12, 9, 10), "black_iron", tags={"rivets": True, "heat": True})
    g.cube("hammer", "face", (-5, 19, -26), (10, 2, 8), "drill_steel")
    g.cube("hammer", "rim", (-6.4, 27, -27.4), (12.8, 2, 10.8), "brass")
    return g


def auto_hammer_anims():
    slam = {
        "arm": {"rotation": {0: [0, 0, 0], 0.85: [-55, 0, 0], 0.95: [26, 0, 0], 1.2: [26, 0, 0], 1.6: [0, 0, 0]}},
        "gear": {"rotation": {0: [0, 0, 0], 1.6: [360, 0, 0]}},
        "base": {"position": {0: [0, 0, 0], 0.95: [0, 0, 0], 1.0: [0, -0.6, 0], 1.2: [0, 0, 0]}},
    }
    t = {
        "idle": loop(2.0, {
            "arm": {"rotation": {0: [-4, 0, 0], 1.0: [-8, 0, 0], 2.0: [-4, 0, 0]}},
            "gear": {"rotation": {0: [0, 0, 0], 2.0: [90, 0, 0]}},
        }),
        "walk": loop(2.0, {
            "arm": {"rotation": {0: [-4, 0, 0], 1.0: [-8, 0, 0], 2.0: [-4, 0, 0]}},
            "gear": {"rotation": {0: [0, 0, 0], 2.0: [180, 0, 0]}},
        }),
        "attack": once(1.6, slam),
        "skill_slam": once(1.6, slam),
        "death": once(1.8, {
            "arm": {"rotation": {0: [0, 0, 0], 0.6: [-20, 0, 0], 1.4: [40, 0, 12]}},
            "base": {"rotation": {0: [0, 0, 0], 1.6: [0, 0, 8]}},
        }, hold=True),
    }
    return {"animation.auto_hammer." + k: v for k, v in t.items()}


# ================================================================ 溶鉄スライム

def build_molten_slime():
    g = ForgeGeo("molten_slime", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 0, 0), parent="root")
    g.bone("top", (0, 12, 0), parent="body")
    g.bone("shell", (0, 0, 0), parent="body")
    # 溶けた鉄の山（下ほど広い。光る）
    g.cube("body", "base", (-9, 0, -9), (18, 6, 18), "glow_molten", glow=True, tags={"crust": True})
    g.cube("body", "middle", (-7.5, 6, -7.5), (15, 6, 15), "glow_molten", glow=True, tags={"crust": True})
    g.cube("top", "dome", (-5, 12, -5), (10, 4, 10), "glow_molten", glow=True, tags={"crust": True})
    g.cube("top", "drip", (-2, 16, -2), (4, 2, 4), "glow_molten", glow=True)
    # 黒い滓のかたまり（目のように見える二つと、背のこぶ）
    g.cube("body", "slag_eye_r", (-5, 7, -7.8), (3, 2, 1), "slag")
    g.cube("body", "slag_eye_l", (2, 7, -7.8), (3, 2, 1), "slag")
    g.cube("top", "slag_lump", (1, 14, 1), (4, 3, 4), "slag")
    g.cube("body", "slag_side", (-9.4, 2, 1), (1, 3, 5), "slag")
    # 固まったときの黒い殻（ふだんは大きさ 0）
    g.cube("shell", "shell_base", (-9.6, 0, -9.6), (19.2, 12.6, 19.2), "slag")
    g.cube("shell", "shell_top", (-5.6, 12.6, -5.6), (11.2, 4.4, 11.2), "slag")
    return g


def molten_slime_anims():
    hide = {"shell": {"scale": {0: [0, 0, 0]}}}
    t = {
        "idle": loop(2.0, {
            **hide,
            "body": {"scale": {0: [1, 1, 1], 1.0: [1.05, 0.92, 1.05], 2.0: [1, 1, 1]}},
            "top": {"position": {0: [0, 0, 0], 1.0: [0, -0.6, 0], 2.0: [0, 0, 0]}},
        }),
        "walk": loop(0.8, {
            **hide,
            "body": {"scale": {0: [1.08, 0.86, 1.08], 0.3: [0.94, 1.12, 0.94], 0.6: [1.0, 1.0, 1.0], 0.8: [1.08, 0.86, 1.08]},
                     "position": {0: [0, 0, 0], 0.3: [0, 1.5, 0], 0.6: [0, 0, 0]}},
        }),
        # 体当たり（縮んでから、前へ伸びる）
        "attack": once(0.9, {
            **hide,
            "body": {"scale": {0: [1, 1, 1], 0.4: [1.15, 0.8, 1.15], 0.55: [0.9, 1.1, 1.3], 0.9: [1, 1, 1]},
                     "position": {0: [0, 0, 0], 0.55: [0, 0, -3], 0.9: [0, 0, 0]}},
        }),
        # 押しつぶし（高く伸びてから、平たくつぶれる）
        "skill_slam": once(1.5, {
            **hide,
            "body": {"scale": {0: [1, 1, 1], 0.9: [0.8, 1.5, 0.8], 1.1: [1.45, 0.55, 1.45], 1.5: [1, 1, 1]},
                     "position": {0: [0, 0, 0], 0.9: [0, 2, 0], 1.1: [0, 0, 0]}},
        }),
        # 冷えて固まる（黒い殻がかぶさり、3秒動かない）
        "hardened": once(3.0, {
            "shell": {"scale": {0: [0, 0, 0], 0.15: [1.04, 1.04, 1.04], 2.8: [1.04, 1.04, 1.04], 3.0: [0, 0, 0]}},
            "body": {"scale": {0: [1, 1, 1], 0.15: [1.02, 0.96, 1.02], 2.8: [1.02, 0.96, 1.02], 3.0: [1, 1, 1]}},
        }),
        "death": once(1.2, {
            **hide,
            "body": {"scale": {0: [1, 1, 1], 0.5: [1.3, 0.5, 1.3], 1.0: [1.5, 0.1, 1.5]}},
        }, hold=True),
    }
    return {"animation.molten_slime." + k: v for k, v in t.items()}


# ================================================================ 鋳型の騎士

def build_mold_knight():
    g = ForgeGeo("mold_knight", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.2, 13, 0), parent="root")
    g.bone("leg_left", (2.2, 13, 0), parent="root")
    g.bone("body", (0, 13, 0), parent="root")
    g.bone("head", (0, 27, 0), parent="body")
    g.bone("arm_right", (-6.0, 25, 0), parent="body")
    g.bone("sword", (-6.5, 15, -1), parent="arm_right")
    g.bone("arm_left", (6.0, 25, 0), parent="body")
    g.bone("shield", (8.0, 18, -3), parent="arm_left")
    # 脚（鋳鉄の脛当て）
    for name, x in (("leg_right", -2.2), ("leg_left", 2.2)):
        g.cube(name, name, (x - 2, 2, -2), (4, 11, 4), "cast_iron", tags={"bands": True})
        g.cube(name, name + "_foot", (x - 2.3, 0, -3), (4.6, 2, 5.5), "cast_iron")
    # 胴（鋳鉄の胸当て。合わせ目と真鍮の留め具）
    g.cube("body", "torso", (-4.5, 13, -3), (9, 14, 6), "cast_iron", tags={"parting": True})
    g.cube("body", "belt", (-4.8, 13.5, -3.3), (9.6, 2, 6.6), "brass")
    g.cube("body", "skirt", (-5, 10, -3.2), (10, 4, 6.4), "cast_iron", tags={"bands": True})
    g.cube("body", "pauldron_r", (-8, 24, -3.5), (4.5, 3, 7), "cast_iron")
    g.cube("body", "pauldron_l", (3.5, 24, -3.5), (4.5, 3, 7), "cast_iron")
    g.cube("body", "core", (-1, 21, -3.3), (2, 2, 0), "glow_ember", glow=True)
    # 頭（鋳鉄の兜。細い目のすき間が赤く光る。上に低いとさか）
    g.cube("head", "helm", (-3.5, 27, -3.5), (7, 8, 7), "cast_iron", tags={"parting": True})
    g.cube("head", "visor", (-2.5, 31, -3.7), (5, 1, 0), "glow_ember", glow=True)
    g.cube("head", "crest", (-0.5, 35, -3), (1, 2, 6), "brass")
    # 右腕と鋳物の剣（下向きに持つ）
    g.cube("arm_right", "arm_r", (-8, 15, -2), (4, 11, 4), "cast_iron", tags={"bands": True})
    g.cube("sword", "hilt", (-7, 12, -1.5), (1, 4, 1), "brass")
    g.cube("sword", "guard", (-8, 11.5, -2.5), (3, 1, 3), "brass")
    g.cube("sword", "blade", (-7.5, -2, -1.5), (2, 13.5, 1), "drill_steel")
    # 左腕と分厚い盾（前を向く）
    g.cube("arm_left", "arm_l", (4, 15, -2), (4, 11, 4), "cast_iron", tags={"bands": True})
    g.cube("shield", "shield_board", (5.5, 9, -5), (7, 13, 1.5), "cast_iron", tags={"bands": True})
    g.cube("shield", "shield_rim", (5.2, 8.7, -5.3), (7.6, 13.6, 0.6), "brass")
    g.cube("shield", "shield_boss", (7.5, 14, -5.8), (3, 3, 1), "brass")
    return g


def knight_walk():
    return {
        "leg_right": {"rotation": {0: [22, 0, 0], 0.5: [-22, 0, 0], 1.0: [22, 0, 0]}},
        "leg_left": {"rotation": {0: [-22, 0, 0], 0.5: [22, 0, 0], 1.0: [-22, 0, 0]}},
        "arm_right": {"rotation": {0: [-14, 0, 0], 0.5: [10, 0, 0], 1.0: [-14, 0, 0]}},
        "arm_left": {"rotation": {0: [-20, 0, 0], 1.0: [-20, 0, 0]}},
        "body": {"position": {0: [0, 0, 0], 0.25: [0, 0.5, 0], 0.5: [0, 0, 0], 0.75: [0, 0.5, 0], 1.0: [0, 0, 0]}},
    }


def mold_knight_anims():
    slash = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.7: [-150, -20, 0], 0.85: [-30, 30, 0], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.7: [0, 20, 0], 0.85: [0, -20, 0], 1.2: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [-20, 0, 0], 1.2: [-20, 0, 0]}},
    }
    # 鋳型に戻った形（膝をつき、身を丸めて動かない）
    curled = {
        "body": {"rotation": [40, 0, 0], "position": [0, -8, 0]},
        "head": {"rotation": [30, 0, 0]},
        "arm_right": {"rotation": [-40, 0, 20]},
        "arm_left": {"rotation": [-50, 0, -20]},
        "leg_right": {"rotation": [-80, 0, 0], "position": [0, -6, 0]},
        "leg_left": {"rotation": [-80, 0, 0], "position": [0, -6, 0]},
    }

    def hold(length, pose, fade=0.3):
        bones = {}
        for bone, keys in pose.items():
            bones[bone] = {}
            for channel, value in keys.items():
                zero = [0, 0, 0]
                bones[bone][channel] = {0: zero, fade: value, length - 0.05: value}
        return bones

    def rise(length, pose):
        bones = {}
        for bone, keys in pose.items():
            bones[bone] = {}
            for channel, value in keys.items():
                bones[bone][channel] = {0: value, length: [0, 0, 0]}
        return bones

    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.2, 0], 3.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [-20, 0, 0], 3.0: [-20, 0, 0]}},
            "head": {"rotation": {0: [0, -8, 0], 1.5: [0, 8, 0], 3.0: [0, -8, 0]}},
        }),
        "walk": loop(1.0, knight_walk()),
        "attack": once(1.2, slash),
        "skill_slash": once(1.2, slash),
        # 鋳型に戻る（6秒。そのまま動かない）・鋳直される（立ち上がる）
        "mold": once(6.0, hold(6.0, curled)),
        "recast": once(1.0, rise(1.0, curled)),
        # 騎士を鋳出す（剣を高く掲げる）
        "skill_summon": once(1.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-170, 0, 0], 1.4: [-170, 0, 0], 1.6: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [-20, 0, 0], 1.6: [0, 0, 0]}},
        }),
        "death": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [10, 0, 0], 1.4: [80, 0, 0]}, "position": {0: [0, 0, 0], 1.4: [0, -6, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, 30]}},
        }, hold=True),
    }
    return {"animation.mold_knight." + k: v for k, v in t.items()}


# ================================================================ 火花の精

def build_spark_sprite():
    g = ForgeGeo("spark_sprite", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 6, 0), parent="root")
    g.bone("core", (0, 6, 0), parent="body")
    g.bone("orbit", (0, 6, 0), parent="body")
    g.bone("wisps", (0, 9, 0), parent="body")
    g.cube("core", "core", (-2.5, 3.5, -2.5), (5, 5, 5), "glow_spark", glow=True)
    g.cube("core", "core_inner", (-1.5, 4.5, -2.8), (3, 3, 0), "glow_core", glow=True)
    for k in range(4):
        a = k * math.pi / 2
        x, z = math.cos(a) * 5.5, math.sin(a) * 5.5
        g.cube("orbit", "spark_%d" % k, (x - 0.8, 5.2, z - 0.8), (1.6, 1.6, 1.6), "glow_spark", glow=True)
    g.cube("wisps", "flame_a", (-1.5, 8.5, -1.5), (3, 3, 3), "glow_molten", glow=True)
    g.cube("wisps", "flame_b", (-1, 11.5, -1), (2, 2, 2), "glow_molten", glow=True)
    g.cube("wisps", "flame_c", (-0.5, 13.5, -0.5), (1, 1.5, 1), "glow_spark", glow=True)
    return g


def spark_sprite_anims():
    t = {
        "idle": loop(1.2, {
            "orbit": {"rotation": {0: [0, 0, 0], 1.2: [0, 360, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.6: [0, 0.8, 0], 1.2: [0, 0, 0]}},
            "wisps": {"scale": {0: [1, 1, 1], 0.3: [0.8, 1.3, 0.8], 0.6: [1.1, 0.9, 1.1], 0.9: [0.9, 1.2, 0.9], 1.2: [1, 1, 1]}},
        }),
        "walk": loop(0.6, {
            "orbit": {"rotation": {0: [0, 0, 0], 0.6: [0, 360, 0]}},
            "wisps": {"rotation": {0: [20, 0, 0], 0.6: [20, 0, 0]}},
        }),
        # 火花の針（芯がふくらんで、はじける）
        "skill_needle": once(0.9, {
            "core": {"scale": {0: [1, 1, 1], 0.7: [1.5, 1.5, 1.5], 0.8: [0.8, 0.8, 0.8], 0.9: [1, 1, 1]}},
            "orbit": {"rotation": {0: [0, 0, 0], 0.9: [0, 720, 0]}},
        }),
        "death": once(0.6, {
            "core": {"scale": {0: [1, 1, 1], 0.3: [2.2, 2.2, 2.2], 0.6: [0, 0, 0]}},
            "orbit": {"scale": {0: [1, 1, 1], 0.4: [2.5, 0.2, 2.5], 0.6: [0, 0, 0]}},
            "wisps": {"scale": {0: [1, 1, 1], 0.3: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.spark_sprite." + k: v for k, v in t.items()}


# ================================================================ 炉の番犬

def build_forge_hound():
    g = ForgeGeo("forge_hound", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 10, 0), parent="root")
    g.bone("head", (0, 14, -8), parent="body")
    g.bone("jaw", (0, 11.5, -9), parent="head")
    g.bone("tail", (0, 13, 8), parent="body")
    for name, x, z in (("leg_fr", -3, -5), ("leg_fl", 3, -5), ("leg_br", -3, 5), ("leg_bl", 3, 5)):
        g.bone(name, (x, 9, z), parent="root")
    # 胴（黒鉄の背骨と肋骨。すき間から炉の火）
    g.cube("body", "fire_box", (-2.5, 9.5, -6), (5, 4, 12), "glow_ember", glow=True)
    g.cube("body", "spine", (-1.5, 13, -8), (3, 2, 16), "black_iron", tags={"rivets": True})
    for k, z in enumerate((-6, -3, 0, 3)):
        g.cube("body", "rib_%d" % k, (-3.5, 8.5, z), (7, 5, 1.5), "black_iron")
    g.cube("body", "back_plate", (-3, 14.5, -7), (6, 1, 6), "black_iron", tags={"rivets": True})
    g.cube("body", "back_seam", (-0.5, 15, -1), (1, 0.5, 8), "glow_ember", glow=True)
    g.cube("body", "hip", (-3.5, 9, 4), (7, 5, 4), "black_iron")
    g.cube("body", "chest", (-3.5, 8.5, -8), (7, 6, 3), "black_iron", tags={"rivets": True})
    # 頭（とがった鼻づら・赤い目・耳）とあご（口の奥が光る）
    g.cube("head", "skull", (-3, 12, -13), (6, 5, 6), "black_iron", tags={"rivets": True})
    g.cube("head", "snout", (-2, 12, -17), (4, 3, 4), "black_iron")
    g.cube("head", "ear_r", (-3, 17, -10), (1.5, 3, 2), "black_iron")
    g.cube("head", "ear_l", (1.5, 17, -10), (1.5, 3, 2), "black_iron")
    g.cube("head", "eye_r", (-3.1, 15, -12.5), (0, 1, 2), "glow_ember", glow=True)
    g.cube("head", "eye_l", (3.1, 15, -12.5), (0, 1, 2), "glow_ember", glow=True)
    g.cube("head", "mouth_glow", (-1.5, 11.6, -16.5), (3, 0, 4), "glow_molten", glow=True)
    g.cube("jaw", "jaw", (-2, 10, -17), (4, 1.5, 5), "black_iron")
    g.cube("jaw", "fang_r", (-1.8, 11.5, -16.8), (0.8, 1, 0.8), "glow_hot", glow=True)
    g.cube("jaw", "fang_l", (1, 11.5, -16.8), (0.8, 1, 0.8), "glow_hot", glow=True)
    # 尾（短い鎖のような尾）
    g.cube("tail", "tail_a", (-0.75, 12.5, 8), (1.5, 1.5, 4), "black_iron")
    g.cube("tail", "tail_b", (-0.5, 13, 12), (1, 1, 3), "brass")
    # 脚（細い鉄の骨と、真鍮の関節）
    for name, x, z in (("leg_fr", -3, -5), ("leg_fl", 3, -5), ("leg_br", -3, 5), ("leg_bl", 3, 5)):
        g.cube(name, name, (x - 1, 1, z - 1), (2, 8, 2), "black_iron")
        g.cube(name, name + "_joint", (x - 1.2, 4.5, z - 1.2), (2.4, 1.5, 2.4), "brass")
        g.cube(name, name + "_paw", (x - 1.3, 0, z - 2), (2.6, 1, 3), "black_iron")
    return g


def hound_run(length=0.6, amp=30):
    h = length / 2
    return {
        "leg_fr": {"rotation": {0: [amp, 0, 0], h: [-amp, 0, 0], length: [amp, 0, 0]}},
        "leg_fl": {"rotation": {0: [amp * 0.7, 0, 0], h: [-amp, 0, 0], length: [amp * 0.7, 0, 0]}},
        "leg_br": {"rotation": {0: [-amp, 0, 0], h: [amp, 0, 0], length: [-amp, 0, 0]}},
        "leg_bl": {"rotation": {0: [-amp * 0.7, 0, 0], h: [amp, 0, 0], length: [-amp * 0.7, 0, 0]}},
        "body": {"rotation": {0: [-3, 0, 0], h: [3, 0, 0], length: [-3, 0, 0]}},
        "tail": {"rotation": {0: [-10, -12, 0], h: [-10, 12, 0], length: [-10, -12, 0]}},
    }


def forge_hound_anims():
    t = {
        "idle": loop(2.4, {
            "body": {"position": {0: [0, 0, 0], 1.2: [0, -0.3, 0], 2.4: [0, 0, 0]}},
            "tail": {"rotation": {0: [-10, -8, 0], 1.2: [-10, 8, 0], 2.4: [-10, -8, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 1.8: [0, 0, 0], 2.0: [14, 0, 0], 2.4: [0, 0, 0]}},
        }),
        "walk": loop(0.6, hound_run()),
        # 噛みつき
        "attack": once(0.9, {
            "head": {"rotation": {0: [0, 0, 0], 0.5: [-20, 0, 0], 0.65: [15, 0, 0], 0.9: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.65: [0, 0, -2], 0.9: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.5: [40, 0, 0], 0.65: [0, 0, 0]}},
        }),
        # 飛びかかり（身をかがめて、跳ぶ）
        "skill_charge": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [12, 0, 0], 1.0: [-18, 0, 0], 1.4: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.8: [0, -2, 0], 1.0: [0, 2, 0], 1.4: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.9: [35, 0, 0], 1.2: [0, 0, 0]}},
        }),
        # 遠吠え（首を上げる）
        "skill_howl": once(1.6, {
            "head": {"rotation": {0: [0, 0, 0], 0.4: [-50, 0, 0], 1.3: [-50, 0, 0], 1.6: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.4: [30, 0, 0], 1.3: [30, 0, 0], 1.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.4: [-10, 0, 0], 1.3: [-10, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 炎の息（首を引いてから、口を大きく開けて吐きつづける）
        "skill_breath": once(2.6, {
            "head": {"rotation": {0: [0, 0, 0], 1.4: [-25, 0, 0], 1.6: [10, 0, 0], 2.4: [10, 0, 0], 2.6: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 1.4: [10, 0, 0], 1.6: [45, 0, 0], 2.4: [45, 0, 0], 2.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.4: [-8, 0, 0], 1.6: [6, 0, 0], 2.6: [0, 0, 0]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 90]}, "position": {0: [0, 0, 0], 1.0: [0, -5, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 0]}},
        }, hold=True),
    }
    return {"animation.forge_hound." + k: v for k, v in t.items()}


# ================================================================ 炉心の巨人フォージハート

PLATES = ("arm_l", "arm_r", "shoulder_l", "shoulder_r")


def build_forgeheart():
    g = ForgeGeo("forgeheart", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 26, 0), parent="root")
    g.bone("leg_right", (-8, 26, 0), parent="root")
    g.bone("leg_left", (8, 26, 0), parent="root")
    g.bone("head", (0, 58, -2), parent="body")
    g.bone("arm_right", (-19, 54, 0), parent="body")
    g.bone("hammer", (-21, 26, -2), parent="arm_right")
    g.bone("arm_left", (19, 54, 0), parent="body")
    g.bone("core_door", (0, 40, -11), parent="body")
    g.bone("core_glow", (0, 40, -11), parent="body")
    g.bone("core_crack", (0, 40, -11), parent="body")
    # 燃える鎧：鎧の板（plate_*）と、熱い間だけ重なる赤い光（hot_*）
    for name in PLATES:
        side = "arm_left" if name.endswith("_l") else "arm_right"
        g.bone("plate_" + name, (0, 0, 0), parent=side if name.startswith("arm") else "body")
        g.bone("hot_" + name, (0, 0, 0), parent=side if name.startswith("arm") else "body")
    # 脚（太い黒鉄の柱。真鍮の膝と、大きな足）
    for name, x in (("leg_right", -8), ("leg_left", 8)):
        g.cube(name, name + "_thigh", (x - 5, 12, -5), (10, 14, 10), "black_iron", tags={"seams": True})
        g.cube(name, name + "_knee", (x - 5.5, 11, -5.8), (11, 4, 4), "brass")
        g.cube(name, name + "_shin", (x - 4.5, 3, -4.5), (9, 9, 9), "black_iron", tags={"rivets": True, "heat": True})
        g.cube(name, name + "_foot", (x - 6, 0, -8), (12, 3, 14), "black_iron", tags={"rivets": True})
    # 胴（大きな黒鉄の胸。真鍮の帯。胸の炉心の窓）
    g.cube("body", "waist", (-11, 26, -8), (22, 8, 16), "black_iron", tags={"seams": True})
    g.cube("body", "belt", (-11.5, 30, -8.5), (23, 3, 17), "brass")
    g.cube("body", "chest", (-15, 34, -10), (30, 22, 20), "black_iron", tags={"seams": True, "rivets": True})
    g.cube("body", "core_frame", (-7, 35, -10.8), (14, 12, 1), "brass")
    g.cube("body", "core_hole", (-5, 37, -10.9), (10, 8, 0), "slag")
    g.cube("body", "collar", (-9, 56, -7), (18, 3, 14), "brass")
    # 胸の扉（閉じている間に見える。二枚の黒鉄の扉と、真鍮の閂）
    g.cube("core_door", "door_r", (-5, 37, -12), (5, 8, 1.2), "black_iron", tags={"rivets": True})
    g.cube("core_door", "door_l", (0, 37, -12), (5, 8, 1.2), "black_iron", tags={"rivets": True})
    g.cube("core_door", "door_bar", (-6, 40.5, -12.6), (12, 1, 0.8), "brass")
    # 炉心（開いたとき・暴走のときに光る）とひび
    g.cube("core_glow", "core_light", (-4.5, 37.5, -11.2), (9, 7, 0), "glow_core", glow=True)
    g.cube("core_glow", "core_halo", (-7, 35, -11.9), (14, 12, 0), "glow_core", glow=True)
    g.cube("core_crack", "crack", (-4.5, 37.5, -11.6), (9, 7, 0), "glow_crack", glow=True)
    # 背の二本の煙突と、炉の口
    g.cube("body", "vent_r", (-10, 48, 9), (6, 16, 6), "black_iron", tags={"seams": True})
    g.cube("body", "vent_l", (4, 48, 9), (6, 13, 6), "black_iron", tags={"seams": True})
    g.cube("body", "vent_cap_r", (-11, 64, 8), (8, 2, 8), "brass")
    g.cube("body", "vent_cap_l", (3, 61, 8), (8, 2, 8), "brass")
    g.cube("body", "back_fire", (-6, 38, 10.2), (12, 8, 0), "glow_ember", glow=True)
    # 頭（低い兜。赤い目のすき間と、二本の角のような煙出し）
    g.cube("head", "helm", (-7, 58, -9), (14, 10, 13), "black_iron", tags={"rivets": True})
    g.cube("head", "visor", (-5, 62, -9.3), (10, 2, 0), "glow_ember", glow=True)
    g.cube("head", "jaw_plate", (-6, 58, -9.6), (12, 3, 1), "brass")
    g.cube("head", "horn_r", (-8, 66, -4), (2, 5, 2), "brass", rot=(0, 0, 20), pivot=(-7, 66, -3))
    g.cube("head", "horn_l", (6, 66, -4), (2, 5, 2), "brass", rot=(0, 0, -20), pivot=(7, 66, -3))
    # 腕（右手は大槌。左手は大きな拳）
    g.cube("arm_right", "upper_r", (-24, 40, -5), (9, 15, 10), "black_iron", tags={"seams": True})
    g.cube("arm_right", "fore_r", (-24.5, 27, -5.5), (10, 13, 11), "black_iron", tags={"rivets": True})
    g.cube("arm_right", "fist_r", (-24, 21, -6), (9, 6, 9), "black_iron")
    g.cube("arm_left", "upper_l", (15, 40, -5), (9, 15, 10), "black_iron", tags={"seams": True})
    g.cube("arm_left", "fore_l", (14.5, 27, -5.5), (10, 13, 11), "black_iron", tags={"rivets": True})
    g.cube("arm_left", "fist_l", (15, 20, -6), (9, 7, 10), "black_iron", tags={"rivets": True})
    # 大槌（柄は下へ。頭は前後に長い黒鉄と真鍮の帯。床に頭をつけて持つ。打つ面は赤く焼けている）
    g.cube("hammer", "haft", (-21, 9, -3), (3, 15, 3), "brass")
    g.cube("hammer", "maul", (-25, 0, -13), (11, 10, 18), "black_iron", tags={"rivets": True, "heat": True})
    g.cube("hammer", "maul_band", (-25.4, 0, -4.4), (11.8, 10.4, 2.8), "brass")
    g.cube("hammer", "maul_face_front", (-24, 1, -13.2), (9, 8, 0), "glow_hot", glow=True)
    g.cube("hammer", "maul_face_back", (-24, 1, 5.2), (9, 8, 0), "glow_hot", glow=True)
    # 燃える鎧の板（肩と前腕）と、熱い間の赤い光
    g.cube("plate_shoulder_r", "plate_shoulder_r", (-27, 50, -7), (12, 8, 14), "obsidian", tags={"rivets": True})
    g.cube("plate_shoulder_l", "plate_shoulder_l", (15, 50, -7), (12, 8, 14), "obsidian", tags={"rivets": True})
    g.cube("plate_arm_r", "plate_arm_r", (-26, 28, -7), (2, 11, 14), "obsidian", tags={"rivets": True})
    g.cube("plate_arm_l", "plate_arm_l", (24, 28, -7), (2, 11, 14), "obsidian", tags={"rivets": True})
    g.cube("hot_shoulder_r", "hot_shoulder_r", (-27.4, 49.6, -7.4), (12.8, 8.8, 14.8), "glow_hot", glow=True)
    g.cube("hot_shoulder_l", "hot_shoulder_l", (14.6, 49.6, -7.4), (12.8, 8.8, 14.8), "glow_hot", glow=True)
    g.cube("hot_arm_r", "hot_arm_r", (-26.4, 27.6, -7.4), (2.8, 11.8, 14.8), "glow_hot", glow=True)
    g.cube("hot_arm_l", "hot_arm_l", (23.6, 27.6, -7.4), (2.8, 11.8, 14.8), "glow_hot", glow=True)
    return g


def giant_walk():
    return {
        "leg_right": {"rotation": {0: [16, 0, 0], 1.0: [-16, 0, 0], 2.0: [16, 0, 0]}},
        "leg_left": {"rotation": {0: [-16, 0, 0], 1.0: [16, 0, 0], 2.0: [-16, 0, 0]}},
        "arm_right": {"rotation": {0: [-8, 0, 0], 1.0: [8, 0, 0], 2.0: [-8, 0, 0]}},
        "arm_left": {"rotation": {0: [10, 0, 0], 1.0: [-10, 0, 0], 2.0: [10, 0, 0]}},
        "body": {"position": {0: [0, 0, 0], 0.5: [0, 1, 0], 1.0: [0, 0, 0], 1.5: [0, 1, 0], 2.0: [0, 0, 0]},
                 "rotation": {0: [0, 0, 2], 1.0: [0, 0, -2], 2.0: [0, 0, 2]}},
    }


def forgeheart_anims():
    hammer = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.85: [-150, 0, -10], 1.0: [-40, 0, 0], 1.4: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.85: [-6, 10, 0], 1.0: [10, -6, 0], 1.4: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.6, 0], 3.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.5: [-4, 0, 0], 3.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.5: [4, 0, 0], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, -5, 0], 1.5: [0, 5, 0], 3.0: [0, -5, 0]}},
        }),
        "walk": loop(2.0, giant_walk()),
        "attack": once(1.4, hammer),
        # 大槌（振り上げて、前へ振り下ろす）
        "skill_hammer": once(1.4, hammer),
        # なぎ払い（槌を横に構え、大きく振り抜く）
        "skill_sweep": once(1.9, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [-80, 60, 0], 1.45: [-80, -80, 0], 1.9: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.2: [0, 35, 0], 1.45: [0, -35, 0], 1.9: [0, 0, 0]}},
        }),
        # 踏みつけ（片足を上げて、踏み下ろす）
        "skill_stomp": once(1.8, {
            "leg_right": {"rotation": {0: [0, 0, 0], 1.1: [-45, 0, 0], 1.3: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.1: [-8, 0, 4], 1.3: [6, 0, 0], 1.8: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 1.1: [0, 2, 0], 1.3: [0, -1.5, 0], 1.8: [0, 0, 0]}},
        }),
        # 溶滓の雨（胸を張り、背の煙突から噴き上げる）
        "skill_slag": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [-14, 0, 0], 1.3: [6, 0, 0], 2.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-30, 0, 30], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-30, 0, -30], 2.0: [0, 0, 0]}},
        }),
        # 大金床の律動（槌を3度、地面へ打ちつける）
        "skill_rhythm": once(4.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.3: [-140, 0, 0], 1.6: [-20, 0, 0], 2.2: [-140, 0, 0], 2.5: [-20, 0, 0],
                                       3.1: [-140, 0, 0], 3.4: [-20, 0, 0], 4.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.6: [12, 0, 0], 2.5: [12, 0, 0], 3.4: [12, 0, 0], 4.4: [0, 0, 0]}},
        }),
        # 炉の火柱（両腕を高く上げる）
        "skill_flare": once(1.8, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, 10], 1.4: [-170, 0, 10], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, -10], 1.4: [-170, 0, -10], 1.8: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [-25, 0, 0], 1.8: [0, 0, 0]}},
        }),
        # 炉心の暴走（震えながら、両腕を広げる。5秒）
        "skill_meltdown": once(5.2, {
            "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, 2], 1.0: [0, 0, -2], 1.5: [0, 0, 3], 2.0: [0, 0, -3], 2.5: [0, 0, 4],
                                  3.0: [0, 0, -4], 3.5: [0, 0, 5], 4.0: [0, 0, -5], 4.5: [0, 0, 6], 5.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, 45], 5.0: [-40, 0, 45], 5.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, -45], 5.0: [-40, 0, -45], 5.2: [0, 0, 0]}},
        }),
        # 胸の扉が開く（のけぞって、胸を見せる）
        "core_open": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.4: [-12, 0, 0], 1.6: [-12, 0, 0], 2.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.4: [-20, 0, 30], 1.6: [-20, 0, 30], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.4: [-20, 0, -30], 1.6: [-20, 0, -30], 2.0: [0, 0, 0]}},
        }),
        # よろめく（双打・暴走が止まった。片膝をつく）
        "skill_stagger": once(4.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.3: [16, 0, 5], 3.6: [16, 0, 5], 4.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.3: [0, -5, 0], 3.6: [0, -5, 0], 4.0: [0, 0, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 0.3: [-70, 0, 0], 3.6: [-70, 0, 0], 4.0: [0, 0, 0]},
                          "position": {0: [0, 0, 0], 0.3: [0, -4, 0], 3.6: [0, -4, 0], 4.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.3: [30, 0, 10], 3.6: [30, 0, 10], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.3: [25, 0, 0], 3.6: [25, 0, 0], 4.0: [0, 0, 0]}},
        }),
        "death": once(3.2, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [12, 0, 6], 2.4: [34, 0, 10]}, "position": {0: [0, 0, 0], 2.4: [0, -12, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 1.6: [-60, 0, 0]}, "position": {0: [0, 0, 0], 1.6: [0, -5, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 2.0: [-50, 0, 0]}, "position": {0: [0, 0, 0], 2.0: [0, -5, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.8: [40, 0, 30]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.8: [40, 0, -30]}},
            "head": {"rotation": {0: [0, 0, 0], 2.2: [40, 0, 0]}},
        }, hold=True),
    }
    return {"animation.forgeheart." + k: v for k, v in t.items()}


MODELS = [(build_auto_hammer, auto_hammer_anims), (build_molten_slime, molten_slime_anims), (build_mold_knight, mold_knight_anims),
          (build_spark_sprite, spark_sprite_anims), (build_forge_hound, forge_hound_anims), (build_forgeheart, forgeheart_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(ForgePainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "auto_hammer": dict(scale=5.0, center=(0, 20, -8), size=(260, 280)),
        "molten_slime": dict(scale=8.0, center=(0, 8, 0), size=(260, 220)),
        "mold_knight": dict(scale=6.0, center=(0, 18, 0), size=(240, 280)),
        "spark_sprite": dict(scale=12.0, center=(0, 7, 0), size=(220, 220)),
        "forge_hound": dict(scale=8.0, center=(0, 10, -2), size=(260, 220)),
        "forgeheart": dict(scale=3.0, center=(0, 34, 0), size=(300, 320)),
    }
    poses = {
        "auto_hammer": {"arm": ((-55, 0, 0),)},
        "molten_slime": {"top": ((0, 0, 0), 1.0, (0, 2, 0))},
        "mold_knight": {"arm_right": ((-150, -20, 0),)},
        "spark_sprite": {"orbit": ((0, 45, 0),)},
        "forge_hound": {"jaw": ((40, 0, 0),), "head": ((-20, 0, 0),)},
        "forgeheart": {"arm_right": ((-150, 0, -10),), "arm_left": ((-20, 0, -30),)},
    }
    hidden = {"molten_slime": ("shell",), "forgeheart": ("core_glow", "core_crack")}
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        # ふだん見えないボーン（固まった殻・炉心の光とひび）は、確認画像でも小さくして隠す
        base_pose = {b: ((0, 0, 0), 0.001) for b in hidden.get(name, ())}
        shown = posed(g, base_pose) if base_pose else g
        for yaw, pitch in ((150, 14), (-30, 14), (180, 0), (90, 0)):
            tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
        tiles.append(render_many([(posed(g, {**base_pose, **poses[name]}), tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (44, 40, 38, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・正面・横・技の形）", fill=(235, 235, 220), font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (30, 26, 24, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "forge_models_check.png")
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
