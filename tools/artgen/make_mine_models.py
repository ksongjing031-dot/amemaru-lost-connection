"""11階「灼熱の坑道」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（11月30日【補完】）。

  python3 tools/artgen/make_mine_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の11階：溶岩の川が流れる深い坑道。トロッコの線路と古代の巨大な掘削機。壁に結晶の鉱脈。第3章の色は赤橙・真鍮・黒曜石・
青い回路。作るもの（ファイルの名前は敵のIDと同じ）:
  drill_golem   掘削ゴーレム：煤けた鉄の太い体を真鍮の帯で留めた、機械の人形。右腕の先は黒い鋼の掘削の刃（ドリル。ボーン drill）。
                左腕は短い鉄のはさみ。胸に青い回路の灯（光る）。背に小さな排気筒。頭は低い鉄の兜に、細い青い目のすき間
  lava_lizard   溶岩トカゲ：黒曜石の鱗の、低く長いトカゲ。鱗の縁と、背の割れ目が赤く光る。大きなあご（ボーン jaw）と長い尾
  fire_bat      火喰いコウモリ：赤茶の翼膜（火の粉の点が透ける）の大きなコウモリ。胸の奥が橙に光る。ボーン wing_right・wing_left
  miner_echo    坑夫の残響：煤けた作業着と、ヘルメットの坑夫の残響（体は半ば透ける）。顔は白い空白。腰に青白い灯。両手につるはし
  burst_rock    爆ぜ岩：ひびの入った丸い岩（いくつかの岩のかたまり）。ひびの奥が黄色く光る（光る）
  grand_borer   掘削機兵グランドボーラー：煤けた鉄の大きな胴に、4枚の黒曜石の装甲板（前・右・後ろ・左。ボーン plate_front・plate_right・
                plate_back・plate_left。はがれると消える）。右腕は大きな掘削の刃（drill）、左腕は鉄の爪（claw）。背に炉と煙突
                （furnace_open で炉の口が赤く光る）。胸の奥に青い回路の炉心（core_glow でむき出しの光）。太い4本の脚
"""
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_castle_models import CastleGeo, CastlePainter  # noqa: E402
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

MINE = {
    # 煤けた鉄（機械の体）
    "sooty_iron": ramp("#141214", "#1E1B1C", "#2A2626", "#373130", "#463E3C", "#58504C", "#6E6560"),
    # 真鍮（帯・鋲・刃の台）
    "brass": ramp("#4A3010", "#6A4818", "#8C6424", "#B08236", "#CCA04C", "#E2BE6E", "#F4DCA0"),
    # 黒い鋼（掘削の刃）
    "drill_steel": ramp("#0E1014", "#181B20", "#24282E", "#32373E", "#434950", "#575E66", "#6E767E"),
    # 黒曜石（装甲板・トカゲの鱗）
    "obsidian": ramp("#08060C", "#120E18", "#1C1624", "#281F32", "#342A42", "#443654", "#584668"),
    # 坑夫の作業着（煤けた茶）
    "work_cloth": ramp("#2A2018", "#3A2C20", "#4C3A2A", "#5E4A36", "#725C44", "#8A7056", "#A2876A"),
    # 坑夫のヘルメット（くすんだ真鍮）
    "helmet": ramp("#3A2C14", "#4E3C1C", "#665026", "#7E6632", "#967C40", "#AE9454", "#C6AC6C"),
    # 残響の体（青白く透ける）
    "echo_body": ramp("#4A5868", "#5E6E80", "#748698", "#8C9EB0", "#A6B6C6", "#C2D0DC", "#E0E8F0"),
    # コウモリの毛（赤茶）と翼膜
    "bat_fur": ramp("#1E0C08", "#2E140C", "#401C10", "#542616", "#6A321C", "#824026", "#9C5032"),
    "bat_membrane": ramp("#2A0E08", "#3E160C", "#541E10", "#6C2816", "#86341C", "#A24426", "#BE5832"),
    # 爆ぜ岩（灰の岩）
    "blast_rock": ramp("#24221F", "#32302C", "#423F3A", "#545049", "#68635B", "#7E786E", "#968F83"),
    # 木の柄（つるはし）
    "handle_wood": ramp("#2A1A0E", "#3A2614", "#4C321C", "#604026", "#764E30", "#8E603C", "#A6744A"),
    # 光る：青い回路・炉の赤橙・溶岩・爆ぜ岩のひび・坑夫の灯
    "glow_circuit": ramp("#1A4A78", "#22609A", "#2E7ABA", "#4496D4", "#68B4E8", "#9CD2F6", "#D6F0FF"),
    "glow_ember": ramp("#7A1E06", "#A8300A", "#D24A10", "#F06A1C", "#FF9238", "#FFBE6A", "#FFE6B0"),
    "glow_crack": ramp("#8A5A08", "#B07810", "#D69A1C", "#F2BC30", "#FFD658", "#FFE890", "#FFF8D0"),
    "glow_lamp_pale": ramp("#5A7A9A", "#7494B2", "#90AECA", "#AEC8DE", "#CCE0F0", "#E6F2FA", "#FFFFFF"),
}
for _k, _v in MINE.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class MineGeo(CastleGeo):
    pass


class MinePainter(CastlePainter):
    def ramp(self, name):
        return MINE.get(name) or super().ramp(name)

    def paint_sooty_iron(self, c):
        """煤けた鉄：板の継ぎ目（seams）・角の鋲（rivets）・すすのまだら"""
        tone = self.std(c, "sooty_iron", base=3.4, noise=0.3, blob=0.4, up=1.3, down=1.0, specks=0.02)
        if c.el.tags.get("rivets") and (c.i in (1, c.W - 2)) and (c.j in (1, c.H - 2)) and c.W > 3 and c.H > 3:
            return pick(MINE["brass"], 4.8)
        if c.el.tags.get("seams") and abs(float(c.n[1])) < 0.6 and c.j % 5 == 4:
            tone -= 0.8
        if self.blob(c, 1.4, 501) < 0.12:
            tone -= 0.7   # すす
        return pick(MINE["sooty_iron"], tone)

    def paint_brass(self, c):
        tone = 4.0 + self.bevel(c, up=1.4, down=1.0) + (self.tex(c, 502) - 0.5) * 0.5
        if (c.i + c.j) % 5 == 0:
            tone += 0.5
        return pick(MINE["brass"], tone)

    def paint_drill_steel(self, c):
        """黒い鋼の刃：らせんの溝（rings）"""
        tone = self.std(c, "drill_steel", base=3.6, noise=0.15, blob=0.2, up=1.6, down=1.0)
        if c.el.tags.get("spiral") and abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(math.floor(c.p[1] * 0.8 + along * 0.6)) % 3 == 0:
                tone -= 1.0
        return pick(MINE["drill_steel"], tone)

    def paint_obsidian(self, c):
        """黒曜石：紫がかった黒。縁（glow_edge）は赤く光る（溶岩の熱）"""
        tone = self.std(c, "obsidian", base=3.0, noise=0.3, blob=0.45, up=1.2, down=0.8, specks=0.03)
        if c.el.tags.get("glow_edge"):
            d = c.edge_dist()
            if d and min(d.values()) == 0 and hsh(c.i, c.j, 503 + self.eid(c)) < 0.35:
                return pick(MINE["glow_ember"], 3.6 + self.tex(c, 504))
        if c.el.tags.get("rivets") and (c.i in (1, c.W - 2)) and (c.j in (1, c.H - 2)) and c.W > 3 and c.H > 3:
            return pick(MINE["brass"], 4.6)
        return pick(MINE["obsidian"], tone)

    def paint_work_cloth(self, c):
        tone = self.std(c, "work_cloth", base=3.4, noise=0.3, blob=0.35, up=0.9, down=1.0)
        if self.blob(c, 1.2, 505) < 0.14:
            tone -= 0.9   # 煤
        rgb = pick(MINE["work_cloth"], tone)
        return (*rgb[:3], 225) if c.el.tags.get("echo") else rgb

    def paint_helmet(self, c):
        tone = self.std(c, "helmet", base=3.8, noise=0.25, blob=0.3, up=1.4, down=1.0)
        rgb = pick(MINE["helmet"], tone)
        return (*rgb[:3], 235) if c.el.tags.get("echo") else rgb

    def paint_echo_body(self, c):
        strand = hsh(int(np.floor(c.p[0] * 1.5 + c.p[2] * 0.7)), int(np.floor(c.p[1] / 2.5)), 506)
        tone = 4.0 + (strand - 0.5) * 0.9 + self.bevel(c, up=0.8, down=1.0)
        if c.el.tags.get("hem") and c.edge_dist().get("bottom", 9) <= 1 and (c.i + int(hsh(c.i, 507) * 3)) % 3 != 1:
            return None
        rgb = pick(MINE["echo_body"], tone)
        return (*rgb[:3], 190)

    def paint_bat_fur(self, c):
        tone = self.std(c, "bat_fur", base=3.6, noise=0.35, blob=0.3, up=0.9, down=1.0)
        return pick(MINE["bat_fur"], tone)

    def paint_bat_membrane(self, c):
        """翼膜：骨の筋（濃い線）と、透ける火の粉の点。先の角を落とす"""
        side = c.el.tags.get("wing")
        if side and c.face.d in ("up", "down"):
            u = (c.i + 0.5) / c.W
            if side == "r":
                u = 1.0 - u
            far = u
            v = (c.j + 0.5) / c.H
            if far > 0.55 and v < (far - 0.55) * 1.4:
                return None
            if far > 0.7 and (1.0 - v) < (far - 0.7) * 1.2:
                return None
        tone = 3.6 + (self.tex(c, 508) - 0.5) * 0.5
        if c.i % 4 == 0:
            tone -= 1.2
        if hsh(c.i, c.j, 509 + self.eid(c)) < 0.05:
            return pick(MINE["glow_ember"], 4.8)
        d = c.edge_dist()
        edge = min(d.values()) if d else 9
        rgb = pick(MINE["bat_membrane"], tone)
        return (*rgb[:3], 200 if edge == 0 else 235)

    def paint_blast_rock(self, c):
        """爆ぜ岩：ごつごつした灰の岩。ひび（cracks）は黄色く光る"""
        tone = self.std(c, "blast_rock", base=3.6, noise=0.4, blob=0.5, blob_size=1.6, up=1.2, down=1.2, specks=0.04)
        crack = hsh(int(np.floor((c.p[0] - c.p[2]) * 0.7)), int(np.floor(c.p[1] * 0.8 + c.p[0] * 0.3)), 510)
        if c.el.tags.get("cracks") and crack < 0.09:
            return pick(MINE["glow_crack"], 3.8 + self.tex(c, 511))
        return pick(MINE["blast_rock"], tone)

    def paint_handle_wood(self, c):
        tone = self.std(c, "handle_wood", base=3.6, noise=0.3, blob=0.2, up=1.0, down=0.8)
        if c.j % 3 == 0:
            tone -= 0.5
        return pick(MINE["handle_wood"], tone)

    def paint_glow_circuit(self, c):
        """青い回路：細い線の模様（角で折れる）"""
        tone = 3.8 + (self.tex(c, 512) - 0.5) * 0.4
        if (c.i % 3 == 0) or (c.j % 4 == 1):
            tone += 1.4
        return pick(MINE["glow_circuit"], tone)

    def paint_glow_ember(self, c):
        return self.paint_glow(c, "glow_ember", base=4.2)

    def paint_glow_crack(self, c):
        return self.paint_glow(c, "glow_crack", base=4.2)

    def paint_glow_lamp_pale(self, c):
        return self.paint_glow(c, "glow_lamp_pale", base=4.6)


# ================================================================ 掘削ゴーレム

def build_drill_golem():
    g = MineGeo("drill_golem", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-4.0, 14, 0), parent="root")
    g.bone("leg_left", (4.0, 14, 0), parent="root")
    g.bone("body", (0, 14, 0), parent="root")
    g.bone("head", (0, 32, -1), parent="body")
    g.bone("arm_right", (-9.0, 29, 0), parent="body")
    g.bone("arm_left", (9.0, 29, 0), parent="body")
    g.bone("drill", (-10.0, 16, -2), parent="arm_right")
    # 脚（太い鉄の筒と、真鍮の膝あて・平たい足）
    for name, x in (("leg_right", -4.0), ("leg_left", 4.0)):
        g.cube(name, name, (x - 2.5, 3, -2.5), (5, 11, 5), "sooty_iron", tags={"seams": True})
        g.cube(name, name + "_knee", (x - 2.8, 8, -3), (5.6, 2, 1), "brass")
        g.cube(name, name + "_foot", (x - 3, 0, -4), (6, 3, 7), "sooty_iron", tags={"rivets": True})
    # 胴（樽のような鉄の胴に真鍮の帯。胸に青い回路の灯）
    g.cube("body", "torso", (-7, 14, -5), (14, 18, 10), "sooty_iron", tags={"seams": True, "rivets": True})
    g.cube("body", "band_low", (-7.3, 17, -5.3), (14.6, 2, 10.6), "brass")
    g.cube("body", "band_high", (-7.3, 27, -5.3), (14.6, 2, 10.6), "brass")
    g.cube("body", "chest_plate", (-5, 20, -5.6), (10, 6, 1), "sooty_iron", tags={"rivets": True})
    g.cube("body", "chest_core", (-2, 21.5, -5.9), (4, 3, 0), "glow_circuit", glow=True)
    g.cube("body", "shoulder_r", (-10, 28, -4), (4, 4, 8), "sooty_iron", tags={"rivets": True})
    g.cube("body", "shoulder_l", (6, 28, -4), (4, 4, 8), "sooty_iron", tags={"rivets": True})
    # 背の排気筒
    g.cube("body", "stack", (-1.5, 26, 5), (3, 10, 3), "sooty_iron")
    g.cube("body", "stack_cap", (-2, 35, 4.5), (4, 1, 4), "brass")
    # 頭（低い鉄の兜。細い青い目のすき間）
    g.cube("head", "helm", (-4, 32, -5), (8, 6, 8), "sooty_iron", tags={"rivets": True})
    g.cube("head", "helm_ridge", (-0.5, 38, -5), (1, 1, 8), "brass")
    g.cube("head", "visor", (-3, 34.5, -5.2), (6, 1, 0), "glow_circuit", glow=True)
    # 右腕と掘削の刃（先へ細くなる段の重なり）
    g.cube("arm_right", "arm_r", (-11.5, 18, -2.5), (5, 11, 5), "sooty_iron", tags={"seams": True})
    g.cube("drill", "drill_base", (-12.5, 13, -4), (7, 5, 7), "brass")
    for k, (w, h) in enumerate(((6, 4), (4, 4), (2, 4))):
        g.cube("drill", "drill_%d" % k, (-9 - w / 2, 13 - h * (k + 1), -0.5 - w / 2), (w, h, w), "drill_steel", tags={"spiral": True})
    # 左腕（短い鉄のはさみ）
    g.cube("arm_left", "arm_l", (6.5, 18, -2.5), (5, 11, 5), "sooty_iron", tags={"seams": True})
    g.cube("arm_left", "claw_a", (7, 13, -3.5), (2, 5, 2), "drill_steel")
    g.cube("arm_left", "claw_b", (9, 13, -3.5), (2, 5, 2), "drill_steel")
    return g


def golem_walk():
    return {
        "leg_right": {"rotation": {0: [18, 0, 0], 0.7: [-18, 0, 0], 1.4: [18, 0, 0]}},
        "leg_left": {"rotation": {0: [-18, 0, 0], 0.7: [18, 0, 0], 1.4: [-18, 0, 0]}},
        "arm_right": {"rotation": {0: [-10, 0, 0], 0.7: [6, 0, 0], 1.4: [-10, 0, 0]}},
        "arm_left": {"rotation": {0: [8, 0, 0], 0.7: [-8, 0, 0], 1.4: [8, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 2], 0.7: [0, 0, -2], 1.4: [0, 0, 2]}},
    }


def drill_golem_anims():
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.4, 0], 3.0: [0, 0, 0]}},
            "drill": {"rotation": {0: [0, 0, 0], 3.0: [0, 720, 0]}},
            "head": {"rotation": {0: [0, -10, 0], 1.5: [0, 10, 0], 3.0: [0, -10, 0]}},
        }),
        "walk": loop(1.4, {**golem_walk(), "drill": {"rotation": {0: [0, 0, 0], 1.4: [0, 360, 0]}}}),
        # 掘削の刃（予兆 0.9 秒：刃を回しながら引き、前へ突く）
        "attack": once(1.2, {
            "arm_right": {"rotation": {0: [-10, 0, 0], 0.7: [40, 0, 10], 0.85: [-95, 0, 0], 1.2: [-10, 0, 0]}},
            "drill": {"rotation": {0: [0, 0, 0], 1.2: [0, 1080, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.7: [0, 15, 0], 0.85: [8, -15, 0], 1.2: [0, 0, 0]}},
        }),
        # 掘進（身をかがめて、刃を前へ）
        "skill_charge": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [25, 0, 0], 1.4: [25, 0, 0], 1.6: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-10, 0, 0], 0.6: [-90, 0, 0], 1.4: [-90, 0, 0], 1.6: [-10, 0, 0]}},
            "drill": {"rotation": {0: [0, 0, 0], 1.6: [0, 1440, 0]}},
        }),
        # 地鳴り（両腕を振り上げ、足を踏み鳴らす）
        "skill_quake": once(1.8, {
            "arm_right": {"rotation": {0: [-10, 0, 0], 1.1: [-160, 0, 0], 1.35: [-20, 0, 0], 1.8: [-10, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.1: [-160, 0, 0], 1.35: [-20, 0, 0], 1.8: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.1: [0, 2, 0], 1.35: [0, -2, 0], 1.8: [0, 0, 0]}},
        }),
        "death": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [-10, 0, 0], 1.6: [80, 0, 0]}, "position": {0: [0, 0, 0], 1.6: [0, -8, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.2: [30, 0, 20]}},
        }, hold=True),
    }
    return {"animation.drill_golem." + k: v for k, v in t.items()}


# ================================================================ 溶岩トカゲ

def build_lava_lizard():
    g = MineGeo("lava_lizard", 128, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 6, 0), parent="root")
    g.bone("head", (0, 7, -9), parent="body")
    g.bone("jaw", (0, 5, -10), parent="head")
    g.bone("tail", (0, 7, 9), parent="body")
    g.bone("tail_tip", (0, 6, 19), parent="tail")
    for name, x, z in (("leg_fr", -5, -6), ("leg_fl", 5, -6), ("leg_br", -5, 6), ("leg_bl", 5, 6)):
        g.bone(name, (x, 5, z), parent="root")
    # 胴（低く平たい体。背の割れ目が赤く光る）
    g.cube("body", "torso", (-5, 3, -9), (10, 6, 18), "obsidian", tags={"glow_edge": True})
    g.cube("body", "belly", (-4, 2, -8), (8, 1, 16), "obsidian")
    for k, z in enumerate((-6, -1, 4)):
        g.cube("body", "crack_%d" % k, (-1, 9, z), (2, 0, 4), "glow_ember", glow=True)
        g.cube("body", "spine_%d" % k, (-0.5, 9, z + 4), (1, 2, 1), "obsidian")
    # 頭とあご
    g.cube("head", "skull", (-3.5, 5, -16), (7, 4, 7), "obsidian", tags={"glow_edge": True})
    g.cube("head", "eye_r", (-3.6, 7.5, -14), (0, 1, 2), "glow_ember", glow=True)
    g.cube("head", "eye_l", (3.6, 7.5, -14), (0, 1, 2), "glow_ember", glow=True)
    g.cube("jaw", "jaw", (-3, 3, -16), (6, 2, 6), "obsidian")
    g.cube("jaw", "mouth", (-2.5, 5, -15.5), (5, 0, 5), "glow_ember", glow=True)
    # 尾（2つに分けて、ゆらす）
    g.cube("tail", "tail", (-2.5, 4, 9), (5, 4, 10), "obsidian", tags={"glow_edge": True})
    g.cube("tail_tip", "tail_tip", (-1.5, 4.5, 19), (3, 2, 8), "obsidian", tags={"glow_edge": True})
    # 脚
    for name, x, z in (("leg_fr", -5, -6), ("leg_fl", 5, -6), ("leg_br", -5, 6), ("leg_bl", 5, 6)):
        sx = -1 if x < 0 else 1
        g.cube(name, name, (x + (-3 if sx < 0 else 0), 0, z - 1.5), (3, 5, 3), "obsidian")
        g.cube(name, name + "_claw", (x + (-3.5 if sx < 0 else 0), 0, z - 2.5), (3.5, 1, 1.5), "drill_steel")
    return g


def lizard_walk():
    return {
        "leg_fr": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
        "leg_bl": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
        "leg_fl": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
        "leg_br": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
        "body": {"rotation": {0: [0, 8, 0], 0.5: [0, -8, 0], 1.0: [0, 8, 0]}},
        "tail": {"rotation": {0: [0, -14, 0], 0.5: [0, 14, 0], 1.0: [0, -14, 0]}},
        "tail_tip": {"rotation": {0: [0, -10, 0], 0.5: [0, 10, 0], 1.0: [0, -10, 0]}},
    }


def lava_lizard_anims():
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, 0.3, 0], 3.0: [0, 0, 0]}},
            "tail": {"rotation": {0: [0, -8, 0], 1.5: [0, 8, 0], 3.0: [0, -8, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 2.6: [0, 0, 0], 2.8: [15, 0, 0], 3.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, lizard_walk()),
        # かみつき
        "attack": once(1.0, {
            "head": {"rotation": {0: [0, 0, 0], 0.6: [-25, 0, 0], 0.75: [15, 0, 0], 1.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.75: [0, 0, -2], 1.0: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 0.6: [40, 0, 0], 0.75: [0, 0, 0]}},
        }),
        # 溶岩の唾（喉をふくらませ、頭を上げてから吐く）
        "skill_spit": once(1.6, {
            "head": {"rotation": {0: [0, 0, 0], 1.0: [-35, 0, 0], 1.2: [10, 0, 0], 1.6: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 1.0: [10, 0, 0], 1.2: [45, 0, 0], 1.6: [0, 0, 0]}},
            "body": {"scale": {0: [1, 1, 1], 1.0: [1.08, 1.12, 1.0], 1.2: [1, 1, 1]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 170]}, "position": {0: [0, 0, 0], 1.0: [0, 2, 0], 1.4: [0, -2, 0]}},
        }, hold=True),
    }
    return {"animation.lava_lizard." + k: v for k, v in t.items()}


# ================================================================ 火喰いコウモリ

def build_fire_bat():
    g = MineGeo("fire_bat", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 6, 0), parent="root")
    g.bone("head", (0, 10, -1), parent="body")
    g.bone("wing_right", (-2.5, 9, 0), parent="body")
    g.bone("wing_left", (2.5, 9, 0), parent="body")
    g.bone("feet", (0, 4, 1), parent="body")
    g.cube("body", "torso", (-2.5, 4, -2), (5, 6, 4), "bat_fur")
    g.cube("body", "chest", (-1.5, 5, -2.2), (3, 3, 0), "glow_ember", glow=True)
    g.cube("head", "skull", (-2, 10, -3), (4, 3, 4), "bat_fur")
    g.cube("head", "ear_r", (-2, 13, -1.5), (1, 3, 1), "bat_fur")
    g.cube("head", "ear_l", (1, 13, -1.5), (1, 3, 1), "bat_fur")
    g.cube("head", "eye_r", (-1.5, 11.5, -3.1), (1, 1, 0), "glow_ember", glow=True)
    g.cube("head", "eye_l", (0.5, 11.5, -3.1), (1, 1, 0), "glow_ember", glow=True)
    g.cube("head", "snout", (-1, 10, -4), (2, 1.5, 1), "bat_fur")
    # 翼（骨の板に膜。先へ細くなる）
    g.cube("wing_right", "wing_r", (-14.5, 9, -1), (12, 0, 8), "bat_membrane", tags={"wing": "r"})
    g.cube("wing_right", "wing_bone_r", (-14.5, 9, -1.5), (12, 1, 1), "bat_fur")
    g.cube("wing_left", "wing_l", (2.5, 9, -1), (12, 0, 8), "bat_membrane", tags={"wing": "l"})
    g.cube("wing_left", "wing_bone_l", (2.5, 9, -1.5), (12, 1, 1), "bat_fur")
    g.cube("feet", "foot_r", (-1.5, 2, 0), (1, 2, 1), "drill_steel")
    g.cube("feet", "foot_l", (0.5, 2, 0), (1, 2, 1), "drill_steel")
    return g


def fire_bat_anims():
    flap = {
        "wing_right": {"rotation": {0: [0, 0, 35], 0.15: [0, 0, -30], 0.3: [0, 0, 35]}},
        "wing_left": {"rotation": {0: [0, 0, -35], 0.15: [0, 0, 30], 0.3: [0, 0, -35]}},
    }
    t = {
        "idle": loop(0.6, {
            "wing_right": {"rotation": {0: [0, 0, 35], 0.15: [0, 0, -30], 0.3: [0, 0, 35], 0.45: [0, 0, -30], 0.6: [0, 0, 35]}},
            "wing_left": {"rotation": {0: [0, 0, -35], 0.15: [0, 0, 30], 0.3: [0, 0, -35], 0.45: [0, 0, 30], 0.6: [0, 0, -35]}},
            "body": {"position": {0: [0, 0, 0], 0.3: [0, 0.6, 0], 0.6: [0, 0, 0]}},
        }),
        "walk": loop(0.3, {**flap, "body": {"rotation": {0: [12, 0, 0], 0.3: [12, 0, 0]}}}),
        # 火の粉の弾（胸を張って、口から吐く）
        "skill_needle": once(1.0, {
            **flap,
            "head": {"rotation": {0: [0, 0, 0], 0.7: [-25, 0, 0], 0.85: [15, 0, 0], 1.0: [0, 0, 0]}},
        }),
        # 炎の息（翼を大きく広げ、首をのばして吐きつづける）
        "skill_breath": once(2.4, {
            "wing_right": {"rotation": {0: [0, 0, 35], 0.6: [0, 0, 50], 2.0: [0, 0, 50], 2.4: [0, 0, 35]}},
            "wing_left": {"rotation": {0: [0, 0, -35], 0.6: [0, 0, -50], 2.0: [0, 0, -50], 2.4: [0, 0, -35]}},
            "head": {"rotation": {0: [0, 0, 0], 1.4: [-30, 0, 0], 1.6: [20, 0, 0], 2.2: [20, 0, 0], 2.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.4: [-15, 0, 0], 1.6: [20, 0, 0], 2.4: [0, 0, 0]}},
        }),
        "death": once(1.2, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 180]}, "position": {0: [0, 0, 0], 1.0: [0, -4, 0]}},
            "wing_right": {"rotation": {0: [0, 0, 35], 1.0: [0, 0, 80]}},
            "wing_left": {"rotation": {0: [0, 0, -35], 1.0: [0, 0, -80]}},
        }, hold=True),
    }
    return {"animation.fire_bat." + k: v for k, v in t.items()}


# ================================================================ 坑夫の残響

def build_miner_echo():
    g = MineGeo("miner_echo", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.0, 12, 0), parent="root")
    g.bone("leg_left", (2.0, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("arm_right", (-5.5, 22, 0), parent="body")
    g.bone("arm_left", (5.5, 22, 0), parent="body")
    g.bone("pick", (-5.5, 13, -1), parent="arm_right")
    g.bone("lamp", (3.5, 13, -3), parent="body")
    for name, x in (("leg_right", -2.0), ("leg_left", 2.0)):
        g.cube(name, name, (x - 2, 2, -2), (4, 10, 4), "work_cloth", tags={"echo": True})
        g.cube(name, name + "_boot", (x - 2.2, 0, -2.6), (4.4, 2, 5), "helmet", tags={"echo": True})
    g.cube("body", "torso", (-4, 12, -2.5), (8, 12, 5), "work_cloth", tags={"echo": True})
    g.cube("body", "belt", (-4.3, 13, -2.8), (8.6, 1, 5.6), "handle_wood")
    g.cube("body", "name_tag", (-3, 20, -2.7), (2, 1, 0), "blank_face")
    g.cube("lamp", "lamp_cage", (3, 11, -3.5), (2, 3, 2), "sooty_iron")
    g.cube("lamp", "lamp_flame", (3.5, 11.5, -3.6), (1, 2, 1), "glow_lamp_pale", glow=True)
    for side, x0 in (("right", -7.5), ("left", 3.5)):
        g.cube("arm_" + side, "arm_" + side, (x0, 13, -2), (4, 10, 4), "work_cloth", tags={"echo": True})
        g.cube("arm_" + side, "hand_" + side, (x0 + 0.5, 12, -1.5), (3, 1.5, 3), "echo_body")
    # 頭（白い空白の顔と、ヘルメット。ヘルメットの灯は消えている）
    g.cube("head", "head_core", (-3.5, 24, -3.5), (7, 7, 7), "echo_body")
    g.cube("head", "face", (-2.6, 25, -3.6), (5.2, 4, 0), "blank_face")
    g.cube("head", "helmet", (-4, 29, -4), (8, 3, 8), "helmet", tags={"echo": True})
    g.cube("head", "helmet_brim", (-4.5, 29, -5), (9, 1, 1), "helmet", tags={"echo": True})
    g.cube("head", "helmet_lamp", (-1, 30, -5.2), (2, 1.5, 1), "sooty_iron")
    # つるはし（右手から下へ。先は前へ曲がる）
    g.cube("pick", "pick_handle", (-6, 2, -1.5), (1, 12, 1), "handle_wood")
    g.cube("pick", "pick_head", (-6.5, 1, -5), (2, 1.5, 9), "drill_steel")
    return g


def miner_dig():
    """掘りつづける（つるはしを振り上げ、壁へ振り下ろす）"""
    return {
        "arm_right": {"rotation": {0: [-30, 0, 0], 0.5: [-150, 0, 0], 0.7: [-60, 0, 0], 1.2: [-30, 0, 0]}},
        "arm_left": {"rotation": {0: [-30, 0, 0], 0.5: [-140, 0, 0], 0.7: [-55, 0, 0], 1.2: [-30, 0, 0]}},
        "body": {"rotation": {0: [8, 0, 0], 0.5: [-6, 0, 0], 0.7: [14, 0, 0], 1.2: [8, 0, 0]}},
        "head": {"rotation": {0: [10, 0, 0], 0.7: [18, 0, 0], 1.2: [10, 0, 0]}},
    }


def miner_echo_anims():
    t = {
        "idle": loop(1.2, miner_dig()),
        "walk": loop(1.2, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.6: [-20, 0, 0], 1.2: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.6: [20, 0, 0], 1.2: [-20, 0, 0]}},
            "arm_right": {"rotation": {0: [-20, 0, 0], 1.2: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [14, 0, 0], 0.6: [-14, 0, 0], 1.2: [14, 0, 0]}},
        }),
        # つるはしを振る（予兆 1.0 秒）
        "attack": once(1.4, {
            "arm_right": {"rotation": {0: [-20, 0, 0], 0.9: [-170, 0, 0], 1.05: [-40, 0, 0], 1.4: [-20, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.9: [-160, 0, 0], 1.05: [-35, 0, 0], 1.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.9: [-8, 0, 0], 1.05: [12, 0, 0], 1.4: [0, 0, 0]}},
        }),
        # 手を止め、振り返って首をかしげる（ここで、なにを掘ってたんだっけ）
        "skill_ask": once(2.4, {
            "arm_right": {"rotation": {0: [-30, 0, 0], 0.4: [-10, 0, 0], 2.0: [-10, 0, 0], 2.4: [-30, 0, 0]}},
            "arm_left": {"rotation": {0: [-30, 0, 0], 0.4: [-60, 0, -20], 2.0: [-60, 0, -20], 2.4: [-30, 0, 0]}},
            "head": {"rotation": {0: [10, 0, 0], 0.6: [0, 0, 25], 2.0: [0, 0, 25], 2.4: [10, 0, 0]}},
            "body": {"rotation": {0: [8, 0, 0], 0.6: [0, 20, 0], 2.0: [0, 20, 0], 2.4: [8, 0, 0]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 0.5: [-10, 0, 0], 1.2: [30, 0, 0]},
                     "scale": {0: [1, 1, 1], 0.6: [1, 1, 1], 1.5: [0.1, 1.3, 0.1]}, "position": {0: [0, 0, 0], 1.5: [0, 3, 0]}},
        }, hold=True),
    }
    return {"animation.miner_echo." + k: v for k, v in t.items()}


# ================================================================ 爆ぜ岩

def build_burst_rock():
    g = MineGeo("burst_rock", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("rock", (0, 0, 0), parent="root")
    g.cube("rock", "core", (-7, 0, -7), (14, 12, 14), "blast_rock", tags={"cracks": True})
    g.cube("rock", "top", (-5, 12, -5), (10, 4, 10), "blast_rock", tags={"cracks": True})
    g.cube("rock", "lump_r", (-9, 1, -4), (3, 8, 8), "blast_rock", tags={"cracks": True})
    g.cube("rock", "lump_l", (6, 2, -3), (3, 7, 7), "blast_rock", tags={"cracks": True})
    g.cube("rock", "lump_f", (-4, 2, -9), (8, 7, 3), "blast_rock", tags={"cracks": True})
    g.cube("rock", "glow_seam", (-6, 6, -7.2), (12, 1, 0), "glow_crack", glow=True)
    g.cube("rock", "glow_seam_side", (7.1, 3, -5), (0, 1, 10), "glow_crack", glow=True)
    return g


def burst_rock_anims():
    t = {
        "idle": loop(4.0, {"rock": {"position": {0: [0, 0, 0], 4.0: [0, 0, 0]}}}),
        "walk": loop(4.0, {"rock": {"position": {0: [0, 0, 0], 4.0: [0, 0, 0]}}}),
        # 震える（だんだん速く、大きく）
        "skill_fuse": once(1.6, {
            "rock": {"rotation": {0: [0, 0, 0], 0.2: [0, 0, 3], 0.4: [0, 0, -3], 0.6: [0, 0, 4], 0.8: [0, 0, -5], 1.0: [0, 0, 6],
                                  1.15: [0, 0, -7], 1.3: [0, 0, 8], 1.45: [0, 0, -9], 1.6: [0, 0, 0]},
                     "scale": {0: [1, 1, 1], 1.2: [1.05, 1.05, 1.05], 1.6: [1.15, 1.15, 1.15]}},
        }),
        "death": once(1.0, {
            "rock": {"scale": {0: [1, 1, 1], 0.8: [1.1, 0.4, 1.1]}, "position": {0: [0, 0, 0], 0.8: [0, -4, 0]}},
        }, hold=True),
    }
    return {"animation.burst_rock." + k: v for k, v in t.items()}


# ================================================================ 掘削機兵グランドボーラー

PLATE_BONES = ("plate_front", "plate_right", "plate_back", "plate_left")


def build_grand_borer():
    g = MineGeo("grand_borer", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 20, 0), parent="root")
    for name, x, z in (("leg_fr", -14, -10), ("leg_fl", 14, -10), ("leg_br", -14, 10), ("leg_bl", 14, 10)):
        g.bone(name, (x, 20, z), parent="root")
    g.bone("head", (0, 48, -10), parent="body")
    g.bone("arm_right", (-22, 42, -2), parent="body")
    g.bone("drill", (-24, 24, -10), parent="arm_right")
    g.bone("arm_left", (22, 42, -2), parent="body")
    g.bone("claw", (24, 26, -10), parent="arm_left")
    g.bone("furnace", (0, 34, 14), parent="body")
    g.bone("furnace_open", (0, 34, 14), parent="body")
    g.bone("core", (0, 34, -15), parent="body")
    g.bone("core_glow", (0, 34, -15), parent="body")
    for name in PLATE_BONES:
        g.bone(name, (0, 34, 0), parent="body")
    # 脚（太い4本の鉄の柱に、真鍮の継ぎ手と平たい足）
    for name, x, z in (("leg_fr", -14, -10), ("leg_fl", 14, -10), ("leg_br", -14, 10), ("leg_bl", 14, 10)):
        g.cube(name, name, (x - 4, 4, z - 4), (8, 16, 8), "sooty_iron", tags={"seams": True, "rivets": True})
        g.cube(name, name + "_joint", (x - 4.5, 15, z - 4.5), (9, 3, 9), "brass")
        g.cube(name, name + "_foot", (x - 5.5, 0, z - 6), (11, 4, 12), "sooty_iron", tags={"rivets": True})
    # 胴（大きな鉄の箱。真鍮の帯）
    g.cube("body", "hull", (-18, 20, -15), (36, 28, 30), "sooty_iron", tags={"seams": True, "rivets": True})
    g.cube("body", "band_low", (-18.5, 24, -15.5), (37, 3, 31), "brass")
    g.cube("body", "band_high", (-18.5, 42, -15.5), (37, 3, 31), "brass")
    g.cube("body", "shoulder_r", (-24, 40, -8), (6, 8, 14), "sooty_iron", tags={"rivets": True})
    g.cube("body", "shoulder_l", (18, 40, -8), (6, 8, 14), "sooty_iron", tags={"rivets": True})
    # 胸の炉心（ふだんは暗い窓。むき出しのときは core_glow が光る）
    g.cube("core", "core_frame", (-6, 29, -16), (12, 10, 1), "brass")
    g.cube("core", "core_window", (-4, 31, -16.3), (8, 6, 0), "drill_steel")
    g.cube("core_glow", "core_light", (-4, 31, -16.5), (8, 6, 0), "glow_circuit", glow=True)
    g.cube("core_glow", "core_rays", (-6, 29, -17.2), (12, 10, 0), "glow_circuit", glow=True)
    # 4枚の装甲板（黒曜石に真鍮の鋲。縁が赤く光る）
    g.cube("plate_front", "plate_front", (-15, 22, -18), (30, 24, 2), "obsidian", tags={"rivets": True, "glow_edge": True})
    g.cube("plate_back", "plate_back", (-15, 22, 16), (30, 24, 2), "obsidian", tags={"rivets": True, "glow_edge": True})
    g.cube("plate_right", "plate_right", (-21, 22, -12), (2, 24, 24), "obsidian", tags={"rivets": True, "glow_edge": True})
    g.cube("plate_left", "plate_left", (19, 22, -12), (2, 24, 24), "obsidian", tags={"rivets": True, "glow_edge": True})
    # 頭（低い操縦室の兜。青い目のすき間）
    g.cube("head", "cab", (-8, 48, -16), (16, 9, 12), "sooty_iron", tags={"rivets": True})
    g.cube("head", "cab_roof", (-9, 57, -17), (18, 2, 14), "brass")
    g.cube("head", "visor", (-6, 52, -16.3), (12, 2, 0), "glow_circuit", glow=True)
    g.cube("head", "antenna_r", (-6, 59, -12), (1, 6, 1), "brass")
    g.cube("head", "antenna_l", (5, 59, -12), (1, 6, 1), "brass")
    # 背の炉と煙突（furnace_open で炉の口が赤く光る）
    g.cube("furnace", "furnace_box", (-10, 26, 15), (20, 18, 8), "sooty_iron", tags={"rivets": True})
    g.cube("furnace", "furnace_door", (-6, 29, 23), (12, 9, 1), "brass")
    g.cube("furnace", "stack_r", (-8, 44, 16), (5, 18, 5), "sooty_iron", tags={"seams": True})
    g.cube("furnace", "stack_l", (3, 44, 16), (5, 14, 5), "sooty_iron", tags={"seams": True})
    g.cube("furnace", "stack_cap_r", (-9, 62, 15), (7, 2, 7), "brass")
    g.cube("furnace", "stack_cap_l", (2, 58, 15), (7, 2, 7), "brass")
    g.cube("furnace_open", "furnace_fire", (-5, 30, 24.2), (10, 7, 0), "glow_ember", glow=True)
    g.cube("furnace_open", "furnace_glow", (-9, 27, 23.4), (18, 14, 0), "glow_ember", glow=True)
    # 右腕と大きな掘削の刃
    g.cube("arm_right", "arm_r_upper", (-28, 30, -6), (8, 14, 8), "sooty_iron", tags={"seams": True})
    g.cube("drill", "drill_mount", (-30, 22, -14), (12, 9, 12), "brass")
    for k, (w, h) in enumerate(((10, 6), (8, 6), (6, 6), (4, 5), (2, 4))):
        g.cube("drill", "drill_%d" % k, (-24 - w / 2, 22 - sum(hh for _, hh in ((10, 6), (8, 6), (6, 6), (4, 5), (2, 4))[:k + 1]),
                                           -8 - w / 2), (w, h, w), "drill_steel", tags={"spiral": True})
    # 左腕と鉄の爪（3本の爪）
    g.cube("arm_left", "arm_l_upper", (20, 30, -6), (8, 14, 8), "sooty_iron", tags={"seams": True})
    g.cube("claw", "claw_palm", (19, 22, -14), (10, 6, 10), "sooty_iron", tags={"rivets": True})
    for k, x in enumerate((19.5, 23, 26.5)):
        g.cube("claw", "claw_%d" % k, (x, 12, -12), (3, 10, 3), "drill_steel", rot=(0, 0, (k - 1) * 12), pivot=(x + 1.5, 22, -10.5))
    return g


def borer_walk():
    return {
        "leg_fr": {"rotation": {0: [14, 0, 0], 0.9: [-14, 0, 0], 1.8: [14, 0, 0]}},
        "leg_bl": {"rotation": {0: [14, 0, 0], 0.9: [-14, 0, 0], 1.8: [14, 0, 0]}},
        "leg_fl": {"rotation": {0: [-14, 0, 0], 0.9: [14, 0, 0], 1.8: [-14, 0, 0]}},
        "leg_br": {"rotation": {0: [-14, 0, 0], 0.9: [14, 0, 0], 1.8: [-14, 0, 0]}},
        "body": {"position": {0: [0, 0, 0], 0.45: [0, 0.6, 0], 0.9: [0, 0, 0], 1.35: [0, 0.6, 0], 1.8: [0, 0, 0]},
                 "rotation": {0: [0, 0, 1.5], 0.9: [0, 0, -1.5], 1.8: [0, 0, 1.5]}},
        "drill": {"rotation": {0: [0, 0, 0], 1.8: [0, 720, 0]}},
    }


def grand_borer_anims():
    spin = {"drill": {"rotation": {0: [0, 0, 0], 2.0: [0, 1440, 0]}}}
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.5, 0], 3.0: [0, 0, 0]}},
            "drill": {"rotation": {0: [0, 0, 0], 3.0: [0, 1080, 0]}},
            "claw": {"rotation": {0: [0, 0, 0], 1.5: [8, 0, 0], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, -6, 0], 1.5: [0, 6, 0], 3.0: [0, -6, 0]}},
        }),
        "walk": loop(1.8, borer_walk()),
        # 掘削の刃（前の扇。予兆 0.9 秒：刃を引いて、前へ払う）
        "skill_drill": once(1.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [30, -30, 0], 0.95: [-70, 30, 0], 1.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.8: [0, 15, 0], 0.95: [0, -15, 0], 1.4: [0, 0, 0]}},
            **spin,
        }),
        "attack": once(1.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [30, -30, 0], 0.95: [-70, 30, 0], 1.4: [0, 0, 0]}},
            **spin,
        }),
        # 大掘進（刃を前へ突き出し、身をかがめる）
        "skill_bore": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.3: [-80, 0, 0], 1.6: [-95, 0, 0], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.3: [-6, 0, 0], 1.6: [12, 0, 0], 2.0: [0, 0, 0]}},
            **spin,
        }),
        # 地鳴り（前脚を上げて、踏み下ろす）
        "skill_stomp": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.1: [-14, 0, 0], 1.3: [6, 0, 0], 1.8: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 1.1: [0, 3, 0], 1.3: [0, -1, 0], 1.8: [0, 0, 0]}},
            "leg_fr": {"rotation": {0: [0, 0, 0], 1.1: [-35, 0, 0], 1.3: [0, 0, 0]}},
            "leg_fl": {"rotation": {0: [0, 0, 0], 1.1: [-35, 0, 0], 1.3: [0, 0, 0]}},
        }),
        # 落盤（両腕を振り上げ、天井を打つ）
        "skill_rockfall": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-160, 0, 0], 1.2: [-120, 0, 0], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-160, 0, 0], 1.2: [-120, 0, 0], 2.0: [0, 0, 0]}},
            **spin,
        }),
        # 掘進突撃（低く構え、刃を前へ）
        "skill_charge": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [12, 0, 0], 2.0: [12, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-90, 0, 0], 2.0: [-90, 0, 0]}},
            **spin,
        }),
        # 鉄の爪（左腕をのばし、つかむ）
        "skill_grab": once(1.6, {
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-70, 20, 0], 1.2: [-85, 0, 0], 1.6: [0, 0, 0]}},
            "claw": {"rotation": {0: [0, 0, 0], 1.0: [-30, 0, 0], 1.2: [20, 0, 0], 1.6: [0, 0, 0]}},
        }),
        # 炉を開く（背をそらす）
        "skill_furnace": once(1.2, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [8, 0, 0], 1.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [-15, 0, 0], 1.2: [0, 0, 0]}},
        }),
        # 排熱（体を前へかがめ、背の炉から吹く）
        "skill_exhaust": once(1.4, {
            "body": {"rotation": {0: [0, 0, 0], 0.9: [12, 0, 0], 1.1: [-6, 0, 0], 1.4: [0, 0, 0]}},
        }),
        # 炉の暴走（震えながら、両腕を広げる。5秒）
        "skill_meltdown": once(5.2, {
            "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, 2], 1.0: [0, 0, -2], 1.5: [0, 0, 3], 2.0: [0, 0, -3], 2.5: [0, 0, 4],
                                  3.0: [0, 0, -4], 3.5: [0, 0, 5], 4.0: [0, 0, -5], 4.5: [0, 0, 6], 5.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, 40], 5.0: [-40, 0, 40], 5.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-40, 0, -40], 5.0: [-40, 0, -40], 5.2: [0, 0, 0]}},
        }),
        # 岩投げ（爪で岩をつかんで、投げる）
        "skill_jam": once(1.8, {
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-170, 0, 0], 1.25: [-40, 0, 0], 1.8: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, -20, 0], 1.25: [0, 20, 0], 1.8: [0, 0, 0]}},
        }),
        # 溶岩が満ちる（両腕を地面へ打ちつける）
        "skill_flood": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-120, 0, 0], 1.1: [20, 0, 0], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-120, 0, 0], 1.1: [20, 0, 0], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.8: [-8, 0, 0], 1.1: [10, 0, 0], 2.0: [0, 0, 0]}},
        }),
        # よろめく（装甲がはがれた・刃が岩にかんだ・暴走が止まった。前に傾いて止まる）
        "skill_stagger": once(3.5, {
            "body": {"rotation": {0: [0, 0, 0], 0.3: [14, 0, 6], 3.1: [14, 0, 6], 3.5: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.3: [0, -3, 0], 3.1: [0, -3, 0], 3.5: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.3: [30, 0, 10], 3.1: [30, 0, 10], 3.5: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.3: [30, 0, -10], 3.1: [30, 0, -10], 3.5: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.3: [25, 0, 0], 3.1: [25, 0, 0], 3.5: [0, 0, 0]}},
        }),
        "death": once(3.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [10, 0, 6], 2.2: [30, 0, 12]}, "position": {0: [0, 0, 0], 2.2: [0, -10, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.6: [40, 0, 30]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.6: [40, 0, -30]}},
            "head": {"rotation": {0: [0, 0, 0], 2.0: [35, 0, 0]}},
        }, hold=True),
    }
    return {"animation.grand_borer." + k: v for k, v in t.items()}


MODELS = [(build_drill_golem, drill_golem_anims), (build_lava_lizard, lava_lizard_anims), (build_fire_bat, fire_bat_anims),
          (build_miner_echo, miner_echo_anims), (build_burst_rock, burst_rock_anims), (build_grand_borer, grand_borer_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(MinePainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "drill_golem": dict(scale=5.5, center=(0, 19, 0), size=(240, 280)),
        "lava_lizard": dict(scale=7.0, center=(0, 5, 0), size=(280, 200)),
        "fire_bat": dict(scale=8.0, center=(0, 8, 0), size=(260, 200)),
        "miner_echo": dict(scale=6.5, center=(0, 16, 0), size=(240, 280)),
        "burst_rock": dict(scale=8.0, center=(0, 7, 0), size=(220, 200)),
        "grand_borer": dict(scale=3.0, center=(0, 32, 0), size=(300, 320)),
    }
    poses = {
        "drill_golem": {"arm_right": ((-95, 0, 0),)},
        "lava_lizard": {"jaw": ((45, 0, 0),), "head": ((-35, 0, 0),)},
        "fire_bat": {"wing_right": ((0, 0, 50),), "wing_left": ((0, 0, -50),)},
        "miner_echo": {"arm_right": ((-150, 0, 0),), "arm_left": ((-140, 0, 0),)},
        "burst_rock": {"rock": ((0, 0, 8),)},
        "grand_borer": {"arm_right": ((-90, 0, 0),), "arm_left": ((-70, 20, 0),)},
    }
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        for yaw, pitch in ((150, 14), (-30, 14), (180, 0), (90, 0)):
            tiles.append(render_many([(g, tex)], yaw=yaw, pitch=pitch, **lay))
        tiles.append(render_many([(posed(g, poses[name]), tex)], yaw=150, pitch=14, **lay))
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
    path = os.path.join(out_dir, "mine_models_check.png")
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
