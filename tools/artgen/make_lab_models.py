"""14階「封印された実験区画」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_lab_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の14階：封鎖された実験棟。無数の椅子が円形に並ぶ「同期実験場」。警報灯と非常隔壁。第3章の色は赤橙・真鍮・黒曜石・
青い回路（この階は実験棟の白と、赤い警報灯と、青い同期の光）。作るもの（ファイルの名前は敵のIDと同じ）:
  isolator     隔離兵器：四つ脚の白い台の上に、壁を出す発生器の塔。塔の左右に白く光る発生板（emit_right・emit_left。壁を立てるとき
               開く）、てっぺんに赤い警報灯（lamp）、前に黄と黒の縞の帯。前へ伸びる一本の腕の先に、薙ぎの刃（arm）
  unison       同期体ユニゾン：白い同期服の人影。顔は白く抜け、目の所に青い一本の線。頭の上に青い同期の輪（halo）が回る。胸に青い印
  alarm_drone  警報ドローン：黒い胴に黄と黒の縞の帯。四つの羽根（rotor_0〜3）が回り、上の赤い警報灯（lamp）が回る。下に探照灯（light）
  lacuna_mass  欠落の塊：白い空白のかたまり（ふちは欠けて透ける）。前と後ろに、何もない黒い穴（void）。まわりを白いかけら（bits）が回る
  chorus       同期体の集合コーラス：白い残響の人影がいくつも溶けあった巨体。頭の代わりに、顔のない頭が6つ輪になって並ぶ（head_ring。
               口だけが黒く開く）。胸に同期の装置の青い輪（chest_ring）。大きな腕2本（arm_right・arm_left）と小さな腕2本
               （arm_right2・arm_left2）。背に、椅子の背もたれが輪になって並ぶ（halo）。下は、いくつもの脚が溶けて消える（base）。
               全員同期の儀の間は、背の大きな青い輪（halo_rite）が、分かれた体には腰の金の輪（halo_split）が見える
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_archive_models import ARCHIVE, ArchiveGeo, ArchivePainter  # noqa: E402
from make_castle_models import CASTLE  # noqa: E402
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

LAB = {
    # 同期服（白に、うすい青み）
    "sync_suit": ramp("#5A6672", "#74808C", "#8E9AA6", "#AAB5BF", "#C4CDD5", "#DCE3E8", "#F1F5F8"),
    # 黄と黒の縞（警告の帯）
    "hazard_yellow": ramp("#5A4206", "#7C5C0A", "#A07A10", "#C49A18", "#E0B826", "#F2D046", "#FFE88A"),
    "hazard_black": ramp("#0A0A0C", "#121216", "#1A1A20", "#24242C", "#2E2E38", "#3A3A46", "#484856"),
    # 欠落（まっ白な空白。ふちが欠けて透ける）と、何もない穴
    "lacuna": ramp("#C8CED6", "#D4D9E0", "#DEE3E8", "#E8EBEF", "#F0F3F6", "#F7F9FB", "#FFFFFF"),
    "void": ramp("#02030A", "#05070F", "#090C16", "#0E121E", "#141928", "#1B2132", "#232A3E"),
    # 残響の体（白く、少し透ける）
    "echo_flesh": ramp("#7C8896", "#95A1AE", "#AEB9C4", "#C5CED7", "#D9E0E6", "#E9EEF2", "#F7F9FB"),
    # 椅子の背もたれ（白樺の木）
    "chair_wood": ramp("#5E5240", "#78694F", "#91815F", "#A99A74", "#C0B28B", "#D5C9A4", "#E8DFC0"),
    # 光る：警報の赤・探照灯・同期の青・歌の金
    "glow_alarm": ramp("#5A0A08", "#80140E", "#A82018", "#D03222", "#EC5034", "#FF8060", "#FFC4AC"),
    "glow_search": ramp("#6A5A2A", "#8A7638", "#AC9448", "#CCB25C", "#E6CE78", "#F6E4A0", "#FFF6D6"),
    "glow_sync": ramp("#1E4C80", "#2A64A2", "#3A80C2", "#559EDC", "#7CBCEE", "#A8D6F8", "#DDF0FF"),
    "glow_song": ramp("#6A4A10", "#8C6418", "#B08222", "#D2A030", "#ECBE48", "#FAD674", "#FFF0B8"),
}
for _k, _v in LAB.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v


class LabGeo(ArchiveGeo):
    pass


class LabPainter(ArchivePainter):
    def ramp(self, name):
        return LAB.get(name) or super().ramp(name)

    def paint_sync_suit(self, c):
        """同期服：縦の縫い目（seams：4ピクセルごと）と、うすい影"""
        tone = self.std(c, "sync_suit", base=4.4, noise=0.2, blob=0.3, up=1.0, down=1.0)
        if c.el.tags.get("seams") and abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(math.floor(along + 0.5)) % 4 == 0:
                tone -= 0.9
        return pick(LAB["sync_suit"], tone)

    def paint_hazard(self, c):
        """黄と黒の斜めの縞"""
        u = int(math.floor((c.p[0] + c.p[1] + c.p[2]) / 1.5))
        tone = 4.0 + (self.tex(c, 801) - 0.5) * 0.4 + self.bevel(c, up=0.8, down=0.8)
        if u % 2 == 0:
            return pick(LAB["hazard_yellow"], tone)
        return pick(LAB["hazard_black"], tone - 0.6)

    def paint_lacuna(self, c):
        """欠落：まっ白。ふち（1ピクセル）は、ところどころ欠けて透ける。うすい灰の走査線（ノイズ）"""
        d = c.edge_dist()
        if min(d.values()) == 0 and hsh(c.i, c.j, 802 + self.eid(c)) < 0.32:
            return None
        tone = 5.2 + (self.tex(c, 803) - 0.5) * 0.5 + self.bevel(c, up=0.3, down=0.5)
        if (c.j + int(hsh(c.i // 3, 804) * 5)) % 7 == 0:
            tone -= 1.1
        rgb = pick(LAB["lacuna"], tone)
        return (*rgb[:3], 235)

    def paint_void(self, c):
        tone = 1.2 + (self.tex(c, 805) - 0.5) * 0.6
        if hsh(c.i, c.j, 806 + self.eid(c)) > 0.94:
            tone += 2.0       # 空白の奥の、ときどき光る点
        return pick(LAB["void"], tone)

    def paint_echo_flesh(self, c):
        """残響の体：白い人影が溶けあった肌。浮かび上がる顔の輪郭（faces）と、すそ（fade：下のふち）は欠けて透ける"""
        tone = self.std(c, "echo_flesh", base=4.3, noise=0.25, blob=0.5, blob_size=3.0, up=0.9, down=1.0)
        if c.el.tags.get("faces") and abs(float(c.n[1])) < 0.6 and c.W > 8 and c.H > 8:
            # 浮かび上がる顔（楕円の輪郭と、目と口のくぼみ）
            cell_w, cell_h = 6, 8
            ci, cj = c.i % cell_w, c.j % cell_h
            seed = hsh(c.i // cell_w, c.j // cell_h, 807 + self.eid(c))
            if seed < 0.55:
                ex, ey = (cell_w - 1) / 2.0, (cell_h - 1) / 2.0
                r = ((ci - ex) / 2.6) ** 2 + ((cj - ey) / 3.4) ** 2
                if 0.75 < r < 1.15:
                    tone -= 1.0
                elif cj == 3 and ci in (1, 4):
                    tone -= 1.6
                elif cj == 6 and ci in (2, 3):
                    tone -= 1.8
        alpha = 230
        if c.el.tags.get("fade") and abs(float(c.n[1])) < 0.6:
            bottom = c.edge_dist().get("bottom", 9)
            if bottom <= 2:
                if bottom == 0 and (c.i + int(hsh(c.i, 808) * 3)) % 3 != 1:
                    return None
                alpha = 120 + bottom * 40
        rgb = pick(LAB["echo_flesh"], tone)
        return (*rgb[:3], alpha)

    def paint_chair_wood(self, c):
        """椅子の背もたれ：縦の木目と、まん中の横木"""
        tone = self.std(c, "chair_wood", base=3.8, noise=0.25, blob=0.3, up=1.2, down=1.0)
        if c.W >= 3 and abs(float(c.n[2])) > 0.5:
            if c.j % 5 == 2:
                tone -= 0.7
            elif c.i % 2 == 0:
                tone += 0.2
        return pick(LAB["chair_wood"], tone)

    def _glow(self, c, name, salt):
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 5.5 - r * 1.8 + (self.tex(c, salt) - 0.5) * 0.3
        return pick(LAB[name], tone)

    def paint_glow_alarm(self, c):
        return self._glow(c, "glow_alarm", 811)

    def paint_glow_search(self, c):
        return self._glow(c, "glow_search", 812)

    def paint_glow_sync(self, c):
        return self._glow(c, "glow_sync", 813)

    def paint_glow_song(self, c):
        return self._glow(c, "glow_song", 814)


# ================================================================ 隔離兵器

def build_isolator():
    g = LabGeo("isolator", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 10, 0), parent="root")
    legs = {"leg_fr": (-6.5, -6.5), "leg_fl": (6.5, -6.5), "leg_br": (-6.5, 6.5), "leg_bl": (6.5, 6.5)}
    for name, (x, z) in legs.items():
        g.bone(name, (x, 10, z), parent="root")
    g.bone("tower", (0, 16, 2), parent="body")
    g.bone("emit_right", (-3, 24, 2), parent="tower")
    g.bone("emit_left", (3, 24, 2), parent="tower")
    g.bone("lamp", (0, 34, 2), parent="tower")
    g.bone("arm", (-7, 14, -5), parent="body")
    # 脚（黒い鋼の腿・白い膝あて・細い脛・足）
    for name, (x, z) in legs.items():
        g.cube(name, name + "_thigh", (x - 1.5, 6, z - 1.5), (3, 4, 3), "joint_dark", tags={"ribs": True})
        g.cube(name, name + "_knee", (x - 2, 5, z - 2), (4, 2, 4), "white_armor")
        g.cube(name, name + "_shin", (x - 1, 1, z - 1), (2, 4, 2), "joint_dark")
        g.cube(name, name + "_foot", (x - 2, 0, z - 2), (4, 1, 4), "joint_dark")
    # 台（白い装甲の台。前に黄と黒の縞の帯と、青い目の線）
    g.cube("body", "platform", (-8, 10, -8), (16, 6, 16), "white_armor", tags={"panel": True, "scorched": True})
    g.cube("body", "under", (-6, 9, -6), (12, 1, 12), "joint_dark")
    g.cube("body", "stripe", (-8, 12, -8.2), (16, 2, 0), "hazard")
    g.cube("body", "eye", (-3, 14, -8.25), (6, 1, 0), "glow_lens", glow=True)
    # 発生器の塔（白い柱と黒い帯）と、左右の発生板（外の面が白く光る）
    g.cube("tower", "column", (-2.5, 16, -0.5), (5, 17, 5), "white_armor", tags={"panel": True})
    g.cube("tower", "band_low", (-3, 20, -1), (6, 1, 6), "joint_dark")
    g.cube("tower", "band_high", (-3, 29, -1), (6, 1, 6), "joint_dark")
    g.cube("tower", "cap", (-3, 33, -1), (6, 1, 6), "joint_dark")
    g.cube("emit_right", "plate_r", (-9, 18, 0.5), (5, 12, 3), "white_armor", tags={"panel": True})
    g.cube("emit_right", "plate_r_glow", (-9.1, 19, 1), (0, 10, 2), "glow_white", glow=True)
    g.cube("emit_right", "plate_r_stripe", (-9, 17, 0.5), (5, 1, 3), "hazard")
    g.cube("emit_left", "plate_l", (4, 18, 0.5), (5, 12, 3), "white_armor", tags={"panel": True})
    g.cube("emit_left", "plate_l_glow", (9.1, 19, 1), (0, 10, 2), "glow_white", glow=True)
    g.cube("emit_left", "plate_l_stripe", (4, 17, 0.5), (5, 1, 3), "hazard")
    # 警報灯（赤い灯と、黒い台）
    g.cube("lamp", "lamp_base", (-2, 34, 0), (4, 1, 4), "joint_dark")
    g.cube("lamp", "lamp_glow", (-1.5, 35, 0.5), (3, 2, 3), "glow_alarm", glow=True)
    # 薙ぎの腕（前へ伸びる竿と、先の刃）
    g.cube("arm", "shoulder", (-9, 13, -6), (4, 3, 3), "joint_dark")
    g.cube("arm", "boom", (-8.5, 14, -14), (2, 2, 8), "joint_dark", tags={"ribs": True})
    g.cube("arm", "blade", (-8, 9, -18), (1, 8, 5), "white_armor", tags={"edge": "both"})
    g.cube("arm", "blade_glow", (-8.1, 10, -17), (0, 6, 3), "glow_lens", glow=True)
    return g


def isolator_anims():
    swipe = {
        "arm": {"rotation": {0: [0, 0, 0], 0.6: [0, -45, 0], 0.8: [0, 80, 0], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.6: [0, 8, 0], 0.8: [0, -10, 0], 1.2: [0, 0, 0]}},
    }
    walk_legs = {
        "leg_fr": {"rotation": {0: [18, 0, 0], 0.5: [-18, 0, 0], 1.0: [18, 0, 0]}},
        "leg_bl": {"rotation": {0: [18, 0, 0], 0.5: [-18, 0, 0], 1.0: [18, 0, 0]}},
        "leg_fl": {"rotation": {0: [-18, 0, 0], 0.5: [18, 0, 0], 1.0: [-18, 0, 0]}},
        "leg_br": {"rotation": {0: [-18, 0, 0], 0.5: [18, 0, 0], 1.0: [-18, 0, 0]}},
    }
    t = {
        "idle": loop(2.0, {
            "lamp": {"rotation": {0: [0, 0, 0], 2.0: [0, 360, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.0: [0, -0.3, 0], 2.0: [0, 0, 0]}},
            "emit_right": {"scale": {0: [1, 1, 1], 1.0: [1, 1.03, 1], 2.0: [1, 1, 1]}},
            "emit_left": {"scale": {0: [1, 1, 1], 1.0: [1, 1.03, 1], 2.0: [1, 1, 1]}},
        }),
        "walk": loop(1.0, {
            **walk_legs,
            "body": {"position": {0: [0, 0, 0], 0.25: [0, 0.4, 0], 0.5: [0, 0, 0], 0.75: [0, 0.4, 0], 1.0: [0, 0, 0]}},
            "lamp": {"rotation": {0: [0, 0, 0], 1.0: [0, 360, 0]}},
        }),
        "attack": once(1.2, swipe),
        "skill_swipe": once(1.2, swipe),
        # 隔離の壁（発生板が外へ開き、光る。塔が伸びる）
        "skill_wall": once(1.8, {
            "emit_right": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, 35], 1.4: [0, 0, 35], 1.8: [0, 0, 0]},
                           "scale": {0: [1, 1, 1], 0.6: [1, 1.25, 1], 1.4: [1, 1.25, 1], 1.8: [1, 1, 1]}},
            "emit_left": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, -35], 1.4: [0, 0, -35], 1.8: [0, 0, 0]},
                          "scale": {0: [1, 1, 1], 0.6: [1, 1.25, 1], 1.4: [1, 1.25, 1], 1.8: [1, 1, 1]}},
            "tower": {"position": {0: [0, 0, 0], 0.6: [0, 2, 0], 1.4: [0, 2, 0], 1.8: [0, 0, 0]}},
            "lamp": {"rotation": {0: [0, 0, 0], 1.8: [0, 1080, 0]},
                     "scale": {0: [1, 1, 1], 0.3: [1.5, 1.5, 1.5], 0.6: [1, 1, 1], 0.9: [1.5, 1.5, 1.5], 1.2: [1, 1, 1]}},
        }),
        "death": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 20]}, "position": {0: [0, 0, 0], 1.2: [0, -5, 0]}},
            "tower": {"rotation": {0: [0, 0, 0], 1.4: [0, 0, 35]}},
            "leg_fr": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, -40]}},
            "leg_br": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, -40]}},
            "lamp": {"scale": {0: [1, 1, 1], 1.0: [0.2, 0.2, 0.2]}},
        }, hold=True),
    }
    return {"animation.isolator." + k: v for k, v in t.items()}


# ================================================================ 同期体ユニゾン

HALO = 8


def build_unison():
    g = LabGeo("unison", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2, 12, 0), parent="root")
    g.bone("leg_left", (2, 12, 0), parent="root")
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("halo", (0, 34, 0), parent="head")
    g.bone("arm_right", (-5, 23, 0), parent="body")
    g.bone("arm_left", (5, 23, 0), parent="body")
    g.cube("leg_right", "leg_r", (-4, 0, -2), (4, 12, 4), "sync_suit", tags={"seams": True})
    g.cube("leg_left", "leg_l", (0, 0, -2), (4, 12, 4), "sync_suit", tags={"seams": True})
    g.cube("body", "torso", (-4, 12, -2), (8, 12, 4), "sync_suit", tags={"seams": True})
    g.cube("body", "emblem", (-1, 19, -2.1), (2, 2, 0), "glow_sync", glow=True)
    g.cube("body", "belt", (-4.2, 12, -2.2), (8.4, 1, 4.4), "joint_dark")
    g.cube("head", "face", (-4, 24, -4), (8, 8, 8), "blank_face")
    g.cube("head", "eye_line", (-3, 28, -4.1), (6, 0.5, 0), "glow_sync", glow=True)
    for k in range(HALO):
        g.cube("halo", "halo_%d" % k, (-1, 34, -5.5), (2, 0.5, 1), "glow_sync", glow=True, rot=(0, k * 360.0 / HALO, 0), pivot=(0, 34, 0))
    g.cube("arm_right", "arm_r", (-8, 12, -1.5), (3, 12, 3), "sync_suit")
    g.cube("arm_right", "hand_r", (-8, 11, -1.5), (3, 1, 3), "blank_face")
    g.cube("arm_left", "arm_l", (5, 12, -1.5), (3, 12, 3), "sync_suit")
    g.cube("arm_left", "hand_l", (5, 11, -1.5), (3, 1, 3), "blank_face")
    return g


def unison_anims():
    palm = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-100, 0, 10], 0.75: [-80, 0, 0], 1.1: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-100, 0, -10], 0.75: [-80, 0, 0], 1.1: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.6: [-6, 0, 0], 0.75: [8, 0, 0], 1.1: [0, 0, 0]}},
    }
    t = {
        "idle": loop(4.0, {
            "halo": {"rotation": {0: [0, 0, 0], 4.0: [0, 360, 0]}},
            "body": {"position": {0: [0, 0, 0], 2.0: [0, -0.2, 0], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.0: [4, 0, 0], 4.0: [0, 0, 0]}},
        }),
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [22, 0, 0], 0.5: [-22, 0, 0], 1.0: [22, 0, 0]}},
            "leg_left": {"rotation": {0: [-22, 0, 0], 0.5: [22, 0, 0], 1.0: [-22, 0, 0]}},
            "arm_right": {"rotation": {0: [-14, 0, 0], 0.5: [14, 0, 0], 1.0: [-14, 0, 0]}},
            "arm_left": {"rotation": {0: [14, 0, 0], 0.5: [-14, 0, 0], 1.0: [14, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 1.0: [0, 180, 0]}},
        }),
        "attack": once(1.1, palm),
        "skill_palm": once(1.1, palm),
        # 歌う（両腕を広げ、顔を上げる。輪が広がって回る）
        "skill_sing": once(3.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, 70], 2.6: [0, 0, 70], 3.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.5: [0, 0, -70], 2.6: [0, 0, -70], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.5: [-25, 0, 0], 2.6: [-25, 0, 0], 3.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 3.0: [0, 1080, 0]},
                     "scale": {0: [1, 1, 1], 0.5: [1.5, 1, 1.5], 2.6: [1.5, 1, 1.5], 3.0: [1, 1, 1]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [-80, 0, 0]}, "position": {0: [0, 0, 0], 1.2: [0, -2, 2]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 0.8: [-30, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 0.8: [-30, 0, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 1.0: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.unison." + k: v for k, v in t.items()}


# ================================================================ 警報ドローン

def build_alarm_drone():
    g = LabGeo("alarm_drone", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 4, 0), parent="root")
    rotors = [(-5, -5), (5, -5), (-5, 5), (5, 5)]
    for k, (x, z) in enumerate(rotors):
        g.bone("rotor_%d" % k, (x, 7, z), parent="body")
    g.bone("lamp", (0, 8, 0), parent="body")
    g.bone("light", (0, 2, -3), parent="body")
    g.cube("body", "core", (-3, 3, -3), (6, 4, 6), "joint_dark", tags={"ribs": True})
    g.cube("body", "shell", (-2.5, 7, -2.5), (5, 1, 5), "white_armor")
    g.cube("body", "stripe", (-3.2, 4.5, -3.2), (6.4, 1, 6.4), "hazard")
    g.cube("body", "arm_a", (-7.5, 6, -0.5), (15, 1, 1), "joint_dark", rot=(0, 45, 0), pivot=(0, 6.5, 0))
    g.cube("body", "arm_b", (-7.5, 6, -0.5), (15, 1, 1), "joint_dark", rot=(0, -45, 0), pivot=(0, 6.5, 0))
    for k, (x, z) in enumerate(rotors):
        b = "rotor_%d" % k
        g.cube(b, b + "_hub", (x - 0.5, 6.5, z - 0.5), (1, 1, 1), "joint_dark")
        g.cube(b, b + "_blade_a", (x - 3, 7.5, z - 0.5), (6, 0, 1), "silver")
        g.cube(b, b + "_blade_b", (x - 0.5, 7.5, z - 3), (1, 0, 6), "silver")
    g.cube("lamp", "lamp_dome", (-1.5, 8, -1.5), (3, 2, 3), "glow_alarm", glow=True)
    g.cube("lamp", "lamp_fin", (-0.5, 8.5, -2.6), (1, 1, 1), "joint_dark")
    g.cube("light", "light_box", (-1.5, 1.5, -4), (3, 2, 2), "joint_dark")
    g.cube("light", "light_lens", (-1, 1.7, -4.1), (2, 1.6, 0), "glow_search", glow=True)
    return g


def alarm_drone_anims():
    spin = {"rotor_%d" % k: {"rotation": {0: [0, 0, 0], 0.25: [0, 360 if k % 2 == 0 else -360, 0]}} for k in range(4)}
    t = {
        "idle": loop(0.25, {**spin}),
        "walk": loop(0.25, {**spin, "body": {"rotation": {0: [12, 0, 0], 0.25: [12, 0, 0]}}}),
        # 光の針（探照灯がふくらんで、はじける）
        "skill_needle": once(1.0, {
            "light": {"scale": {0: [1, 1, 1], 0.7: [1.5, 1.5, 1.5], 0.8: [0.9, 0.9, 0.9], 1.0: [1, 1, 1]}},
            "body": {"rotation": {0: [0, 0, 0], 0.7: [-10, 0, 0], 0.8: [8, 0, 0], 1.0: [0, 0, 0]}},
        }),
        # 警報（赤い灯がふくらんでは縮み、速く回る）
        "skill_alarm": once(2.0, {
            "lamp": {"rotation": {0: [0, 0, 0], 2.0: [0, 1440, 0]},
                     "scale": {0: [1, 1, 1], 0.25: [1.8, 1.8, 1.8], 0.5: [1, 1, 1], 0.75: [1.8, 1.8, 1.8], 1.0: [1, 1, 1],
                               1.25: [1.8, 1.8, 1.8], 1.5: [1, 1, 1]}},
            "body": {"position": {0: [0, 0, 0], 0.5: [0, 1.5, 0], 2.0: [0, 0, 0]}},
        }),
        "death": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [40, 0, 70]}, "position": {0: [0, 0, 0], 0.8: [0, -4, 0]}},
            "lamp": {"scale": {0: [1, 1, 1], 0.5: [0.3, 0.3, 0.3]}},
        }, hold=True),
    }
    return {"animation.alarm_drone." + k: v for k, v in t.items()}


# ================================================================ 欠落の塊

BITS = 6


def build_lacuna_mass():
    g = LabGeo("lacuna_mass", 128, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 0, 0), parent="root")
    g.bone("bits", (0, 8, 0), parent="body")
    g.cube("body", "blob", (-7, 1, -7), (14, 12, 14), "lacuna")
    g.cube("body", "blob_x", (-8, 3, -5), (16, 8, 10), "lacuna")
    g.cube("body", "blob_z", (-5, 3, -8), (10, 8, 16), "lacuna")
    g.cube("body", "blob_bottom", (-6, 0, -6), (12, 1, 12), "lacuna")
    g.cube("body", "blob_top", (-4, 13, -4), (8, 3, 8), "lacuna")
    # ふくらみ（四角く見えないように、ところどころ盛り上がる）
    for k, (o, sz) in enumerate((((-10, 5, -2), (3, 5, 5)), ((6, 9, -7), (4, 4, 4)), ((-4, 10, 6), (5, 4, 3)), ((2, 1, 7), (6, 4, 2)),
                                 ((-8, 1, -9), (5, 3, 2)), ((7, 2, 3), (2, 5, 4)), ((-2, 15, -2), (4, 2, 4)))):
        g.cube("body", "bulge_%d" % k, o, sz, "lacuna")
    g.cube("body", "void_front", (-3, 5, -8.1), (6, 5, 0), "void")
    g.cube("body", "void_back", (-2, 6, 8.1), (4, 4, 0), "void")
    g.cube("body", "void_side", (8.1, 6, -1), (0, 3, 3), "void")
    for k in range(BITS):
        g.cube("bits", "bit_%d" % k, (8, 9 + (k % 3) * 1.5, -0.75), (1.5, 1.5, 1.5), "glow_white", glow=True, rot=(0, k * 360.0 / BITS, 0),
               pivot=(0, 8, 0))
    return g


def lacuna_mass_anims():
    t = {
        "idle": loop(3.0, {
            "body": {"scale": {0: [1, 1, 1], 1.5: [1.05, 0.95, 1.05], 3.0: [1, 1, 1]}},
            "bits": {"rotation": {0: [0, 0, 0], 3.0: [0, 360, 0]}},
        }),
        "walk": loop(1.2, {
            "body": {"scale": {0: [1, 1, 1], 0.3: [1.1, 0.88, 1.1], 0.6: [0.94, 1.08, 0.94], 1.2: [1, 1, 1]}},
            "bits": {"rotation": {0: [0, 0, 0], 1.2: [0, 360, 0]}},
        }),
        # 触れる（ふるえて、ふくらむ）
        "skill_touch": once(0.6, {
            "body": {"scale": {0: [1, 1, 1], 0.2: [1.15, 1.15, 1.15], 0.6: [1, 1, 1]}},
        }),
        # 産み落とす（ふくらんで、ちぎれる）
        "skill_birth": once(1.0, {
            "body": {"scale": {0: [1, 1, 1], 0.6: [1.3, 0.8, 1.3], 0.8: [0.9, 1.1, 0.9], 1.0: [1, 1, 1]}},
            "bits": {"scale": {0: [1, 1, 1], 0.6: [1.6, 1.6, 1.6], 1.0: [1, 1, 1]}},
        }),
        # 白い脈動（縮んでから、大きく広がる）
        "skill_pulse": once(1.8, {
            "body": {"scale": {0: [1, 1, 1], 1.2: [0.8, 0.8, 0.8], 1.5: [1.35, 1.35, 1.35], 1.8: [1, 1, 1]}},
            "bits": {"scale": {0: [1, 1, 1], 1.2: [0.5, 0.5, 0.5], 1.5: [2.0, 2.0, 2.0], 1.8: [1, 1, 1]},
                     "rotation": {0: [0, 0, 0], 1.8: [0, 720, 0]}},
        }),
        "death": once(1.2, {
            "body": {"scale": {0: [1, 1, 1], 0.4: [1.2, 1.2, 1.2], 1.2: [0, 0, 0]}},
            "bits": {"scale": {0: [1, 1, 1], 0.6: [2.2, 2.2, 2.2], 1.2: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.lacuna_mass." + k: v for k, v in t.items()}


# ================================================================ 同期体の集合コーラス

HEADS = 6
CHAIRS = 9


def build_chorus():
    g = LabGeo("chorus", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("base", (0, 0, 0), parent="root")
    g.bone("body", (0, 22, 0), parent="root")
    g.bone("chest_ring", (0, 38, -9.5), parent="body")
    g.bone("head_ring", (0, 60, 0), parent="body")
    g.bone("halo", (0, 52, 11), parent="body")
    g.bone("halo_rite", (0, 52, 12), parent="body")
    g.bone("halo_split", (0, 24, 0), parent="root")
    g.bone("arm_right", (-15, 50, 0), parent="body")
    g.bone("hand_right", (-19, 28, -3), parent="arm_right")
    g.bone("arm_left", (15, 50, 0), parent="body")
    g.bone("hand_left", (19, 28, -3), parent="arm_left")
    g.bone("arm_right2", (-11, 40, -6), parent="body")
    g.bone("arm_left2", (11, 40, -6), parent="body")
    # 下：いくつもの脚が溶けて、すそは消える
    g.cube("base", "skirt", (-10, 4, -8), (20, 18, 16), "echo_flesh", tags={"fade": True})
    for k in range(6):
        a = k * 60.0 + 30.0
        x = math.cos(math.radians(a)) * 8.0
        z = math.sin(math.radians(a)) * 6.0
        g.cube("base", "leg_%d" % k, (x - 2, 0, z - 2), (4, 12, 4), "echo_flesh", tags={"fade": True})
    # 胴（浮かび上がる顔の輪郭がいくつも）・肩・首
    g.cube("body", "torso", (-12, 22, -9), (24, 24, 18), "echo_flesh", tags={"faces": True})
    g.cube("body", "shoulders", (-16, 44, -8), (32, 6, 16), "echo_flesh")
    g.cube("body", "neck", (-6, 50, -6), (12, 6, 12), "echo_flesh", tags={"faces": True})
    g.cube("body", "spine", (-2, 24, 9), (4, 26, 2), "joint_dark", tags={"ribs": True})
    g.cube("body", "spine_glow", (-1, 26, 11.1), (2, 22, 0), "glow_sync", glow=True)
    # 胸の同期の装置（青い輪の8つの光と、まん中）
    g.cube("chest_ring", "ring_core", (-2, 36, -9.6), (4, 4, 0), "glow_sync", glow=True)
    g.cube("chest_ring", "ring_frame", (-7, 31, -9.3), (14, 14, 0), "joint_dark")
    for k in range(8):
        g.cube("chest_ring", "ring_%d" % k, (-1, 43, -9.7), (2, 2, 0), "glow_sync", glow=True, rot=(0, 0, k * 45.0), pivot=(0, 38, -9.7))
    # 顔のない頭の輪（6つ。口だけが黒く開く）
    for k in range(HEADS):
        a = k * 360.0 / HEADS
        g.cube("head_ring", "head_%d" % k, (-4, 56, -13), (8, 9, 7), "blank_face", rot=(0, a, 0), pivot=(0, 60, 0))
        g.cube("head_ring", "mouth_%d" % k, (-1.5, 57.5, -13.1), (3, 2.5, 0), "void", rot=(0, a, 0), pivot=(0, 60, 0))
        g.cube("head_ring", "eyes_%d" % k, (-3, 61.5, -13.1), (6, 0.5, 0), "glow_sync", glow=True, rot=(0, a, 0), pivot=(0, 60, 0))
    g.cube("head_ring", "crown", (-7, 55, -7), (14, 5, 14), "echo_flesh", tags={"faces": True})
    # 胴から浮かび上がる人影（半ば埋まった顔と、のびる腕。たくさんの人が融けあっている）
    for k, (o, sz) in enumerate((((-11, 24, -10.5), (5, 5, 2)), ((6, 25, -10.5), (5, 5, 2)), ((-13.5, 33, -3), (2, 5, 5)),
                                 ((11.5, 29, 1), (2, 5, 5)), ((-5, 46, -9.5), (4, 4, 2)), ((3, 18, 7.5), (5, 5, 2)))):
        g.cube("body", "emerge_%d" % k, o, sz, "blank_face")
    for k, (o, rz) in enumerate((((-14, 26, -6), 35.0), ((12.5, 24, -6), -35.0), ((-13, 36, 3), 55.0), ((11.5, 34, 4), -55.0))):
        g.cube("body", "reach_%d" % k, o, (1.5, 9, 1.5), "echo_flesh", rot=(0, 0, rz), pivot=(o[0] + 0.75, o[1], o[2] + 0.75))
    # 背の椅子の背もたれの輪（9つ。放射状）
    for k in range(CHAIRS):
        a = -80.0 + k * 160.0 / (CHAIRS - 1)
        g.cube("halo", "chair_%d" % k, (-1.5, 60, 11), (3, 12, 1), "chair_wood", rot=(0, 0, a), pivot=(0, 52, 11.5))
        g.cube("halo", "chair_rail_%d" % k, (-2, 66, 10.5), (4, 1, 2), "chair_wood", rot=(0, 0, a), pivot=(0, 52, 11.5))
    # 全員同期の儀の、背の大きな青い輪（ふだんは隠れている。Chorus#boneToggles）
    for k in range(16):
        g.cube("halo_rite", "rite_%d" % k, (-1, 74, 12), (2, 3, 0), "glow_sync", glow=True, rot=(0, 0, k * 22.5), pivot=(0, 52, 12))
    # 分かれた体の、腰の金の輪（ふだんは隠れている。分かれた体だけ見せる）
    for k in range(10):
        g.cube("halo_split", "split_%d" % k, (-1, 24, -14), (2, 2, 1), "glow_song", glow=True, rot=(0, k * 36.0, 0), pivot=(0, 24, 0))
    # 大きな腕（白い人影の腕が何本も束になったような、太い腕）と、手（指が4本）
    for side, sx, b, hb in (("r", -1, "arm_right", "hand_right"), ("l", 1, "arm_left", "hand_left")):
        x0 = 13 if sx > 0 else -19
        g.cube(b, "upper_" + side, (x0, 34, -4), (6, 16, 8), "echo_flesh", tags={"faces": True})
        g.cube(b, "fore_" + side, (x0 + (0 if sx > 0 else -1), 26, -5), (7, 9, 9), "echo_flesh")
        hx = 15 if sx > 0 else -24
        g.cube(hb, "palm_" + side, (hx, 19, -9), (9, 8, 10), "echo_flesh", tags={"faces": True})
        for f in range(4):
            g.cube(hb, "finger_%s_%d" % (side, f), (hx + 1 + f * 2.1, 12, -9), (1.5, 7, 2.5), "echo_flesh")
    # 小さな腕（前の胸から、細い腕が二本）
    g.cube("arm_right2", "small_r", (-13, 28, -9), (3, 12, 3), "echo_flesh")
    g.cube("arm_right2", "small_hand_r", (-13.5, 25, -9.5), (4, 3, 4), "echo_flesh")
    g.cube("arm_left2", "small_l", (10, 28, -9), (3, 12, 3), "echo_flesh")
    g.cube("arm_left2", "small_hand_l", (9.5, 25, -9.5), (4, 3, 4), "echo_flesh")
    return g


def chorus_anims():
    hands = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.7: [-150, 0, -10], 0.9: [-40, 0, 0], 1.3: [-40, 0, 0], 1.6: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.7: [-150, 0, 10], 0.9: [-40, 0, 0], 1.3: [-40, 0, 0], 1.6: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.7: [-8, 0, 0], 0.9: [12, 0, 0], 1.6: [0, 0, 0]}},
    }
    turn = {"head_ring": {"rotation": {0: [0, 0, 0], 12.0: [0, 360, 0]}}}
    t = {
        "idle": loop(12.0, {
            **turn,
            "body": {"position": {0: [0, 0, 0], 3.0: [0, -0.8, 0], 6.0: [0, 0, 0], 9.0: [0, -0.8, 0], 12.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, -4], 6.0: [0, 0, 4], 12.0: [0, 0, -4]}},
            "arm_right2": {"rotation": {0: [-10, 0, 0], 6.0: [-25, 0, 0], 12.0: [-10, 0, 0]}},
            "arm_left2": {"rotation": {0: [-25, 0, 0], 6.0: [-10, 0, 0], 12.0: [-25, 0, 0]}},
            "chest_ring": {"rotation": {0: [0, 0, 0], 12.0: [0, 0, 360]}},
        }),
        "walk": loop(2.4, {
            "head_ring": {"rotation": {0: [0, 0, 0], 2.4: [0, 120, 0]}},
            "body": {"rotation": {0: [0, 0, 3], 1.2: [0, 0, -3], 2.4: [0, 0, 3]}},
            "base": {"rotation": {0: [0, 0, -3], 1.2: [0, 0, 3], 2.4: [0, 0, -3]}},
            "arm_right": {"rotation": {0: [-10, 0, 0], 1.2: [10, 0, 0], 2.4: [-10, 0, 0]}},
            "arm_left": {"rotation": {0: [10, 0, 0], 1.2: [-10, 0, 0], 2.4: [10, 0, 0]}},
        }),
        "attack": once(1.6, hands),
        # 手の群れ（両の手を振り上げ、前へ打ちつける）
        "skill_hands": once(1.6, hands),
        # 斉唱の線（腕を前へ広げ、胸の輪が強く光る）
        "skill_lines": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-80, -30, 0], 1.6: [-80, -30, 0], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-80, 30, 0], 1.6: [-80, 30, 0], 2.0: [0, 0, 0]}},
            "chest_ring": {"scale": {0: [1, 1, 1], 1.2: [1.5, 1.5, 1], 1.6: [1, 1, 1]}, "rotation": {0: [0, 0, 0], 2.0: [0, 0, 540]}},
            "head_ring": {"rotation": {0: [0, 0, 0], 2.0: [0, 240, 0]}},
        }),
        # 嘆きの輪（頭の輪が上を向き、体がかがんでから広がる）
        "skill_wail": once(1.8, {
            "head_ring": {"rotation": {0: [0, 0, 0], 0.9: [-18, 90, 0], 1.4: [-18, 180, 0], 1.8: [0, 180, 0]},
                          "scale": {0: [1, 1, 1], 1.2: [1.3, 1.1, 1.3], 1.8: [1, 1, 1]}},
            "body": {"position": {0: [0, 0, 0], 0.9: [0, -2, 0], 1.3: [0, 1.5, 0], 1.8: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.9: [0, 0, -20], 1.3: [0, 0, 60], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.9: [0, 0, 20], 1.3: [0, 0, -60], 1.8: [0, 0, 0]}},
        }),
        # 同期の糸（小さな腕で、二人を指す）
        "skill_thread": once(1.4, {
            "arm_right2": {"rotation": {0: [0, 0, 0], 0.5: [-100, -20, 0], 1.0: [-100, -20, 0], 1.4: [0, 0, 0]}},
            "arm_left2": {"rotation": {0: [0, 0, 0], 0.5: [-100, 20, 0], 1.0: [-100, 20, 0], 1.4: [0, 0, 0]}},
            "head_ring": {"scale": {0: [1, 1, 1], 0.5: [1.1, 1, 1.1], 1.4: [1, 1, 1]}},
        }),
        # 分裂（体が横へ引き伸ばされ、ほどける）
        "skill_split": once(1.5, {
            "body": {"scale": {0: [1, 1, 1], 0.6: [1.35, 0.9, 1.1], 1.0: [0.85, 1.05, 0.9], 1.5: [1, 1, 1]}},
            "base": {"scale": {0: [1, 1, 1], 0.6: [1.4, 0.9, 1.2], 1.5: [1, 1, 1]}},
            "halo": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, 180]}},
        }),
        # 全員同期の儀（浮かび上がり、腕を大きく広げる。背の輪が速く回る）
        "skill_rite": once(2.4, {
            "body": {"position": {0: [0, 0, 0], 0.8: [0, 4, 0], 2.0: [0, 4, 0], 2.4: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -90], 2.0: [0, 0, -90], 2.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 90], 2.0: [0, 0, 90], 2.4: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 2.4: [0, 0, 720]}},
            "halo_rite": {"rotation": {0: [0, 0, 0], 2.4: [0, 0, -360]}},
            "head_ring": {"rotation": {0: [0, 0, 0], 2.4: [-15, 360, 0]}},
        }),
        # 歌う（顔を上げ、頭の輪が速く回る）
        "skill_sing": once(2.5, {
            "head_ring": {"rotation": {0: [0, 0, 0], 2.5: [-20, 540, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [-12, 0, 0], 2.1: [-12, 0, 0], 2.5: [0, 0, 0]}},
            "chest_ring": {"scale": {0: [1, 1, 1], 0.5: [1.3, 1.3, 1], 2.1: [1.3, 1.3, 1], 2.5: [1, 1, 1]}},
        }),
        # 止まる（儀が破れた。前へうなだれ、頭の輪が下がる。10秒）
        "stopped": once(10.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [22, 0, 0], 9.4: [22, 0, 0], 10.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.6: [0, -4, 0], 9.4: [0, -4, 0], 10.0: [0, 0, 0]}},
            "head_ring": {"position": {0: [0, 0, 0], 0.6: [0, -3, 0], 9.4: [0, -3, 0], 10.0: [0, 0, 0]},
                          "rotation": {0: [0, 0, 0], 0.6: [25, 0, 0], 9.4: [25, 0, 0], 10.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [20, 0, 15], 9.4: [20, 0, 15], 10.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [20, 0, -15], 9.4: [20, 0, -15], 10.0: [0, 0, 0]}},
            "chest_ring": {"scale": {0: [1, 1, 1], 0.6: [0.5, 0.5, 1], 9.4: [0.5, 0.5, 1], 10.0: [1, 1, 1]}},
        }),
        "death": once(3.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [12, 0, 6], 2.8: [30, 0, 10]}, "position": {0: [0, 0, 0], 2.8: [0, -14, 0]}},
            "head_ring": {"scale": {0: [1, 1, 1], 1.0: [1.5, 1, 1.5], 2.4: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.8: [40, 0, 30]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.8: [40, 0, -30]}},
            "halo": {"scale": {0: [1, 1, 1], 2.0: [0, 0, 0]}},
            "base": {"scale": {0: [1, 1, 1], 2.6: [1.4, 0.2, 1.4]}},
        }, hold=True),
    }
    return {"animation.chorus." + k: v for k, v in t.items()}


MODELS = [(build_isolator, isolator_anims), (build_unison, unison_anims), (build_alarm_drone, alarm_drone_anims),
          (build_lacuna_mass, lacuna_mass_anims), (build_chorus, chorus_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(LabPainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "isolator": dict(scale=6.0, center=(0, 17, -3), size=(260, 280)),
        "unison": dict(scale=7.0, center=(0, 17, 0), size=(220, 280)),
        "alarm_drone": dict(scale=14.0, center=(0, 5, 0), size=(240, 200)),
        "lacuna_mass": dict(scale=10.0, center=(0, 8, 0), size=(240, 220)),
        "chorus": dict(scale=3.0, center=(0, 38, 0), size=(300, 320)),
    }
    poses = {
        "isolator": {"arm": ((0, 80, 0),), "emit_right": ((0, 0, 35),), "emit_left": ((0, 0, -35),)},
        "unison": {"arm_right": ((0, 0, 70),), "arm_left": ((0, 0, -70),), "head": ((-25, 0, 0),)},
        "alarm_drone": {"body": ((12, 0, 0),)},
        "lacuna_mass": {"body": ((0, 0, 0), 1.2)},
        "chorus": {"arm_right": ((0, 0, -90),), "arm_left": ((0, 0, 90),), "arm_right2": ((-100, -20, 0),)},
    }
    hidden = {"chorus": ("halo_rite", "halo_split")}
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        base_pose = {b: ((0, 0, 0), 0.001) for b in hidden.get(name, ())}
        shown = posed(g, base_pose) if base_pose else g
        for yaw, pitch in ((150, 14), (-30, 14), (180, 0), (90, 0)):
            tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
        tiles.append(render_many([(posed(g, {**base_pose, **poses[name]}), tex)], yaw=150, pitch=14, **lay))
        if name in hidden:
            tiles.append(render_many([(g, tex)], yaw=-30, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (36, 40, 48, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・正面・横・技の形・隠れている形）", fill=(235, 235, 220),
                               font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (26, 28, 34, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "lab_models_check.png")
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
