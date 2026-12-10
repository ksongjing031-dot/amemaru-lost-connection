"""20階「世界の中枢」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月7日【補完】）。

  python3 tools/artgen/make_finale_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の20階：虚空に浮かぶリンク・コアの間。敵は白の眷属（波のように押し寄せる）。ボスは NULL（最終決戦の段階1では、四つの環に
NULL の投影体）。NULL のデザイン（0-A 5章）：白い長衣の人型。身長は人の1.5倍ほどで、歩かずに滑るように動く。顔は目鼻のない白い面。面の
中央に、細い一本の線（∅の斜線）。背中に、壊れたリンク・コアの環の欠片が光輪のように浮かぶ。袖と裾の先は、切れた糸になってほどけている。
色：白・淡い灰・ごく薄い金。暗い場所でも影を持たない。
作るもの（ファイルの名前は敵のIDと同じ）:
  sever_projection     NULL の投影体（断絶の環）：NULL の姿に、袖から赤く切れた糸（power：第2段階で手もとに赤い糸の渦）
  oblivion_projection  NULL の投影体（忘却の環）：NULL の姿に、淡い白の霧（power：白い霧の輪）
  silence_projection   NULL の投影体（静寂の環）：NULL の姿に、背の淡い青の光の輪（power：青い鐘の形の光）
  zero_projection      NULL の投影体（零化の環）：NULL の姿に、胸の黒い∅の紋（power：黒い零の球）
  white_kin            白の眷属：小さな NULL のような白い人型。目鼻のない白い面に一本の線。手の先はほどけた白い糸。足はなく、すそが浮く
  zero_kin             零の眷属：体のない白い面。面のまわりを、白い糸の輪が回る（ring）。面の下に、垂れる糸
  white_colossus       白の巨眷属：白い殻（shell）をまとった大きな眷属。殻の下は白い糸を束ねた体（cracked：殻が割れて、糸の体が見える）
  null_body            NULL（その19の2：段階2から）：投影体より大きく白い人型。二重の光輪・長い切れた糸・胸の奥の核（core）・
                       power（白と金の糸の輪）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_sanctum_models import SANCTUM, SanctumGeo, SanctumPainter  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

FINALE = {
    # NULL の長衣（白・淡い灰。神殿の大理石より白く、ひだは淡い灰）
    "null_robe": ramp("#9DA2AB", "#B4B8C0", "#C9CCD2", "#DCDFE3", "#EBEDEF", "#F6F7F8", "#FFFFFF"),
    # 切れた糸（白。ところどころ透ける）
    "null_thread": ramp("#A4A8B0", "#BABEC4", "#CED1D6", "#E0E2E5", "#EEEFF1", "#F8F8F9", "#FFFFFF"),
    # 白の巨眷属の殻（白い陶器のような板。継ぎ目は灰）
    "shell_white": ramp("#868A94", "#A0A4AC", "#B8BBC2", "#CDD0D5", "#DFE1E4", "#EEEFF1", "#FBFBFC"),
    # 殻の下の、白い糸を束ねた体（縦の筋）
    "thread_body": ramp("#6C707A", "#828690", "#9A9EA6", "#B2B5BC", "#C8CBD0", "#DCDEE1", "#EEEFF1"),
    # 光る：ごく薄い金の光輪・投影体ごとの力の色
    "glow_faint_gold": ramp("#A08850", "#B49C62", "#C8B278", "#DAC690", "#E8D8AC", "#F4EAC8", "#FDF8E8"),
    "glow_sever": ramp("#6A1010", "#8A1C1A", "#AA2C26", "#C84236", "#E0604E", "#F08A76", "#FCC0B0"),
    "glow_mist": ramp("#9AA6B8", "#AEB8C8", "#C2CAD6", "#D4DAE3", "#E4E8EE", "#F1F4F7", "#FFFFFF"),
    "glow_hush": ramp("#22346A", "#2C4486", "#3A58A2", "#4E70BC", "#6A8CD2", "#90AEE4", "#C2D4F4"),
    "glow_zero": ramp("#3A3A42", "#4E4E58", "#64646E", "#7C7C86", "#9898A2", "#B4B4BC", "#D4D4DA"),
}
for _k, _v in FINALE.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v
KINDS = [("sever", "sever_projection", "glow_sever"), ("oblivion", "oblivion_projection", "glow_mist"),
         ("silence", "silence_projection", "glow_hush"), ("null", "zero_projection", "glow_zero")]


class FinaleGeo(SanctumGeo):
    pass


class FinalePainter(SanctumPainter):
    def ramp(self, name):
        return FINALE.get(name) or super().ramp(name)

    def paint_null_robe(self, c):
        """NULL の長衣：白に、淡い灰の縦のひだ（folds）。ふち（trim）はごく薄い金。影を持たないように、下の面もあまり暗くしない"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and d.get("bottom", 9) == 0 and abs(float(c.n[1])) < 0.6:
            return pick(FINALE["glow_faint_gold"], 3.6)
        tone = self.std(c, "null_robe", base=4.9, noise=0.12, blob=0.25, up=0.6, down=0.4)
        if c.el.tags.get("folds") and abs(float(c.n[1])) < 0.6 and c.i % 3 == 1:
            tone -= 0.6
        return pick(FINALE["null_robe"], tone)

    def paint_null_thread(self, c):
        """切れた糸：白い糸。ところどころ切れて透ける（ほどけた先）"""
        if hsh(c.i, c.j, 2001 + self.eid(c)) < 0.22:
            return None
        tone = 4.8 + (self.tex(c, 2002) - 0.5) * 0.6
        return pick(FINALE["null_thread"], tone)

    def paint_shell_white(self, c):
        """白い殻：陶器のような白い板。横の継ぎ目（seams）"""
        tone = self.std(c, "shell_white", base=4.7, noise=0.15, blob=0.3, up=1.0, down=0.9)
        if c.el.tags.get("seams") and abs(float(c.n[1])) < 0.6 and c.j % 4 == 3:
            tone -= 1.0
        return pick(FINALE["shell_white"], tone)

    def paint_thread_body(self, c):
        """白い糸を束ねた体：縦の筋（1ピクセルごとに明るさが違う）"""
        tone = 3.8 + (hsh(c.i, 2003 + self.eid(c)) - 0.5) * 1.4 + self.bevel(c, up=0.6, down=0.6)
        return pick(FINALE["thread_body"], tone)

    def paint_glow_faint_gold(self, c):
        return self._glow(c, "glow_faint_gold", 2011)

    def paint_glow_sever(self, c):
        return self._glow(c, "glow_sever", 2012)

    def paint_glow_mist(self, c):
        return self._glow(c, "glow_mist", 2013)

    def paint_glow_hush(self, c):
        return self._glow(c, "glow_hush", 2014)

    def paint_glow_zero(self, c):
        return self._glow(c, "glow_zero", 2015)


# ================================================================ NULL の投影体

def halo(g, bone, cy, cz, radius, n=20, gaps=(4, 5, 13), mat="glow_faint_gold", piece=4):
    """背の光輪（壊れたリンク・コアの環の欠片。ところどころ欠ける）"""
    for k in range(n):
        if k in gaps:
            continue
        a = k * 2 * math.pi / n
        x, y = math.cos(a) * radius, cy + math.sin(a) * radius
        g.cube(bone, "halo_%d" % k, (x - piece / 2.0, y - 0.5, cz - 0.5), (piece, 1, 1), mat, glow=True,
               rot=(0, 0, math.degrees(a) + 90), pivot=(x, y, cz))


def hem_threads(g, bone, prefix, rx, rz, y, count, salt):
    """すそのまわりから垂れる、短いほどけた糸（すそのふちに、ぐるりと）"""
    for k in range(count):
        a = k * 2 * math.pi / count + salt * 0.3
        x, z = math.cos(a) * rx, math.sin(a) * rz
        ln = 1.5 + 2.0 * ((k * 5 + salt) % 4) / 3.0
        g.cube(bone, "%s_%d" % (prefix, k), (x - 0.3, y - ln, z - 0.3), (0.6, ln, 0.6), "null_thread")


def threads(g, bone, prefix, x0, x1, y, z0, z1, length, count, salt):
    """ほどけた糸（すそ・袖の先から垂れる、細い白い糸）"""
    for k in range(count):
        t = (k + 0.5) / count
        x = x0 + (x1 - x0) * t
        z = z0 + (z1 - z0) * ((k * 7 + salt) % count) / max(1, count - 1)
        ln = length * (0.55 + 0.45 * ((k * 5 + salt) % 4) / 3.0)
        g.cube(bone, "%s_%d" % (prefix, k), (x - 0.3, y - ln, z - 0.3), (0.6, ln, 0.6), "null_thread")


def build_projection(kind, name, accent):
    g = FinaleGeo(name, 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("robe", (0, 4, 0), parent="root")
    g.bone("body", (0, 22, 0), parent="root")
    g.bone("head", (0, 44, 0), parent="body")
    g.bone("halo", (0, 50, 7), parent="body")
    g.bone("arm_right", (-8, 41, 0), parent="body")
    g.bone("arm_left", (8, 41, 0), parent="body")
    g.bone("power", (0, 30, 0), parent="body")
    # 長衣のすそ（足はなく、下ほど細く浮く。3段）と、すその先のほどけた糸
    for k, (w, h, y) in enumerate(((10, 6, 4), (13, 6, 10), (15, 7, 16))):
        g.cube("robe", "robe_%d" % k, (-w / 2.0, y, -w / 2.0 + 1), (w, h, w - 2), "null_robe", tags={"folds": True, "trim": k == 0})
    hem_threads(g, "robe", "hem", 4.4, 3.4, 4.2, 14, 3)
    # 胴（長衣）・肩かけ
    g.cube("body", "torso", (-6, 22, -4), (12, 20, 8), "null_robe", tags={"folds": True})
    g.cube("body", "shawl", (-7, 39, -4.5), (14, 3, 9), "null_robe", tags={"folds": True})
    if kind == "null":
        # 零化：胸の黒い∅の紋
        g.cube("body", "emblem_bg", (-3, 32, -4.4), (6, 6, 0.4), "null_void")
        g.cube("body", "emblem", (-3, 32, -4.6), (6, 6, 0.3), "null_emblem", glow=True)
    # 頭（頭巾と、目鼻のない白い面に細い一本の線）
    g.cube("head", "hood", (-5.5, 43, -4), (11, 12, 10), "null_robe", tags={"folds": True})
    g.cube("head", "mask", (-4, 44, -4.6), (8, 9, 1), "face_white", tags={"slash": True})
    # 背の光輪（壊れた環の欠片）。静寂の環は、もうひとつ淡い青の輪
    halo(g, "halo", 50, 7, 13.0)
    if kind == "silence":
        halo(g, "halo", 50, 8.2, 9.0, n=14, gaps=(2, 9), mat="glow_hush")
    # 腕（長い袖）と、袖の先のほどけた糸
    g.cube("arm_right", "sleeve_r", (-11, 28, -3), (4, 14, 5), "null_robe", tags={"folds": True})
    g.cube("arm_left", "sleeve_l", (7, 28, -3), (4, 14, 5), "null_robe", tags={"folds": True})
    g.cube("arm_right", "hand_r", (-10.5, 26, -3.5), (3, 3, 3), "face_white")
    g.cube("arm_left", "hand_l", (7.5, 26, -3.5), (3, 3, 3), "face_white")
    threads(g, "arm_right", "cuff_r", -10.6, -7.4, 28.2, -2.5, 1.5, 6.0, 5, 1)
    threads(g, "arm_left", "cuff_l", 7.4, 10.6, 28.2, -2.5, 1.5, 6.0, 5, 2)
    if kind == "sever":
        # 断絶：袖から垂れる、赤く切れた糸
        for k, x in enumerate((-10.2, -8.6, 8.0, 9.8)):
            g.cube("arm_right" if x < 0 else "arm_left", "red_%d" % k, (x - 0.3, 18 + (k % 2) * 2, -1.3), (0.6, 8, 0.6), accent, glow=True)
    # 力の色（第2段階：その環の力が強く出る。Java が出す）
    if kind == "sever":
        # 体のまわりを回る、赤く切れた糸（縦の短い糸が、腰の高さで輪になる）
        for k in range(10):
            a = k * 2 * math.pi / 10
            x, z = math.cos(a) * 11.0, math.sin(a) * 11.0
            g.cube("power", "power_%d" % k, (x - 0.3, 22 + (k % 3) * 2, z - 0.3), (0.6, 9, 0.6), accent, glow=True,
                   rot=(0, 0, 18 if k % 2 else -18), pivot=(x, 26, z))
    elif kind == "oblivion":
        # すそのまわりにこもる、白い霧の輪
        for k in range(12):
            a = k * 2 * math.pi / 12
            x, z = math.cos(a) * 10.0, math.sin(a) * 10.0
            g.cube("power", "power_%d" % k, (x - 1.5, 7 + (k % 3), z - 1.5), (3, 2, 3), accent, glow=True, inflate=0.3)
    elif kind == "silence":
        # 頭の上に、淡い青の鐘の形の光
        g.cube("power", "bell_top", (-2, 66, -1), (4, 2, 4), accent, glow=True)
        g.cube("power", "bell_mid", (-3, 61, -2), (6, 5, 6), accent, glow=True, inflate=-0.2)
        g.cube("power", "bell_rim", (-4, 59, -3), (8, 2, 8), accent, glow=True, inflate=-0.3)
    else:
        # 頭の上に浮かぶ黒い零の球と、そのまわりの灰の粒の輪
        g.cube("power", "void", (-3, 60, -2), (6, 6, 6), "null_void", inflate=0.4)
        for k in range(12):
            a = k * 2 * math.pi / 12
            x, z = math.cos(a) * 5.5, 1 + math.sin(a) * 5.5
            g.cube("power", "power_%d" % k, (x - 0.8, 62.5, z - 0.8), (1.6, 1, 1.6), accent, glow=True)
    return g


def projection_anims(name):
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
            "power": {"rotation": {0: [0, 0, 0], 4.0: [0, 360, 0]}},
        }),
        # 歩かず、滑るように動く
        "walk": loop(3.0, {
            "root": {"position": {0: [0, 0, 0], 1.5: [0, 1.5, 0], 3.0: [0, 0, 0]}},
            "robe": {"rotation": {0: [8, 0, 0], 1.5: [12, 0, 0], 3.0: [8, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 3.0: [0, 0, 90]}},
            "power": {"rotation": {0: [0, 0, 0], 3.0: [0, 360, 0]}},
        }),
        "attack": once(1.0, palm),
        "skill_strike": once(1.0, palm),
        # 白の一閃：片手を高く振りかぶって、横へ払う
        "skill_slash": once(2.0, {
            "arm_left": {"rotation": {0: [0, 0, 0], 1.4: [-150, 30, 40], 1.65: [-70, -60, -30], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.4: [-5, 35, 0], 1.65: [10, -40, 0], 2.0: [0, 0, 0]}},
        }),
        # 環の波：両手を高く掲げ、床へおろす
        "skill_wave": once(1.9, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.3: [-175, 0, 10], 1.55: [-30, 0, 0], 1.9: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.3: [-175, 0, -10], 1.55: [-30, 0, 0], 1.9: [0, 0, 0]}},
            "root": {"position": {0: [0, 0, 0], 1.3: [0, 4, 0], 1.55: [0, -1, 0], 1.9: [0, 0, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 1.3: [1.3, 1.3, 1.3], 1.9: [1, 1, 1]}},
        }),
        # 環の波動：両腕をひらく
        "skill_volley": once(2.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -100], 1.9: [0, 0, -100], 2.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 100], 1.9: [0, 0, 100], 2.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-20, 0, 0], 2.2: [0, 0, 0]}},
        }),
        "skill_special": once(1.5, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-90, 0, 0], 1.1: [-95, 0, 0], 1.5: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [10, 0, 0], 1.5: [0, 0, 0]}},
        }),
        # 縛る技（音のない刃では、片手を高く掲げる。この動きだけが合図）
        "skill_bind": once(1.8, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-170, 0, 15], 1.2: [-170, 0, 15], 1.4: [-60, 0, 0], 1.8: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [-8, 0, 0], 1.3: [12, 0, 0], 1.8: [0, 0, 0]}},
        }),
        # 環のギミック：浮かび上がり、両手をひらいて祈る
        "skill_gate": once(6.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-40, 0, -50], 5.6: [-40, 0, -50], 6.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-40, 0, 50], 5.6: [-40, 0, 50], 6.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [12, 0, 0], 6.0: [0, 0, 0]}},
            "root": {"position": {0: [0, 0, 0], 0.8: [0, 3, 0], 5.6: [0, 3, 0], 6.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 6.0: [0, 0, 360]}},
        }),
        # 構えを崩された（ゆらぐ）・立ちなおる
        "fallen": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [24, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -6, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 10]}},
        }, hold=True),
        "stunned": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [24, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, -6, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 10]}},
        }, hold=True),
        "rise": once(1.0, {"body": {"rotation": {0: [24, 0, 0], 1.0: [0, 0, 0]}, "position": {0: [0, -6, 0], 1.0: [0, 0, 0]}}}),
        # ほどける：浮かび上がりながら、光の中へ細くなって消える
        "death": once(2.6, {
            "root": {"position": {0: [0, 0, 0], 2.4: [0, 10, 0]}},
            "body": {"scale": {0: [1, 1, 1], 2.2: [0.2, 1.3, 0.2]}},
            "robe": {"scale": {0: [1, 1, 1], 2.0: [0.1, 1.4, 0.1]}},
            "halo": {"scale": {0: [1, 1, 1], 1.2: [1.6, 1.6, 1.6], 2.2: [0.05, 0.05, 0.05]}},
        }, hold=True),
    }
    return {"animation.%s.%s" % (name, k): v for k, v in t.items()}


# ================================================================ 白の眷属

def build_white_kin():
    g = FinaleGeo("white_kin", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("robe", (0, 2, 0), parent="root")
    g.bone("body", (0, 10, 0), parent="root")
    g.bone("head", (0, 20, 0), parent="body")
    g.bone("arm_right", (-4.5, 18, 0), parent="body")
    g.bone("arm_left", (4.5, 18, 0), parent="body")
    # すそ（足はなく、浮く）
    g.cube("robe", "hem_0", (-3, 2, -2.5), (6, 4, 5), "null_robe", tags={"folds": True, "trim": True})
    g.cube("robe", "hem_1", (-4, 6, -3), (8, 4, 6), "null_robe", tags={"folds": True})
    hem_threads(g, "robe", "hem", 2.6, 2.1, 2.2, 10, 1)
    g.cube("body", "torso", (-3.5, 10, -2.5), (7, 9, 5), "null_robe", tags={"folds": True})
    g.cube("head", "hood", (-3.5, 19, -3), (7, 7, 6), "null_robe", tags={"folds": True})
    g.cube("head", "mask", (-3, 19.5, -3.6), (6, 6, 1), "face_white", tags={"slash": True})
    # 頭のうしろに、小さな環の欠片（NULL の光輪の、ほんの一部）
    g.bone("halo", (0, 23, 4), parent="head")
    halo(g, "halo", 23, 4, 4.2, n=12, gaps=(1, 2, 7, 8), mat="glow_faint_gold", piece=2)
    # 腕と、ほどけた白い糸の指
    g.cube("arm_right", "arm_r", (-6, 12, -1.5), (2, 7, 3), "null_robe", tags={"folds": True})
    g.cube("arm_left", "arm_l", (4, 12, -1.5), (2, 7, 3), "null_robe", tags={"folds": True})
    threads(g, "arm_right", "finger_r", -6.0, -4.0, 12.2, -1.0, 1.0, 4.0, 4, 2)
    threads(g, "arm_left", "finger_l", 4.0, 6.0, 12.2, -1.0, 1.0, 4.0, 4, 3)
    return g


def white_kin_anims():
    grasp = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.4: [-120, 0, -20], 0.6: [-60, 0, 10], 0.9: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.4: [-120, 0, 20], 0.6: [-60, 0, -10], 0.9: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.4: [-10, 0, 0], 0.6: [18, 0, 0], 0.9: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "root": {"position": {0: [0, 0, 0], 1.5: [0, 0.8, 0], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.5: [0, 0, 8], 3.0: [0, 0, 0]}},
            "robe": {"rotation": {0: [0, -4, 0], 1.5: [0, 4, 0], 3.0: [0, -4, 0]}},
        }),
        "walk": loop(1.2, {
            "root": {"position": {0: [0, 0, 0], 0.6: [0, 1.2, 0], 1.2: [0, 0, 0]}},
            "robe": {"rotation": {0: [14, 0, 0], 0.6: [20, 0, 0], 1.2: [14, 0, 0]}},
            "arm_right": {"rotation": {0: [20, 0, 0], 0.6: [30, 0, 0], 1.2: [20, 0, 0]}},
            "arm_left": {"rotation": {0: [20, 0, 0], 0.6: [30, 0, 0], 1.2: [20, 0, 0]}},
        }),
        "attack": once(0.9, grasp),
        "skill_grasp": once(0.9, grasp),
        "death": once(1.2, {
            "root": {"position": {0: [0, 0, 0], 1.1: [0, 4, 0]}},
            "body": {"scale": {0: [1, 1, 1], 1.1: [0.1, 1.2, 0.1]}},
            "robe": {"scale": {0: [1, 1, 1], 1.0: [0.1, 1.2, 0.1]}},
        }, hold=True),
    }
    return {"animation.white_kin." + k: v for k, v in t.items()}


# ================================================================ 零の眷属

def build_zero_kin():
    g = FinaleGeo("zero_kin", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("mask", (0, 8, 0), parent="root")
    g.bone("ring", (0, 8, 0), parent="root")
    g.bone("tail", (0, 4, 0), parent="root")
    # 白い面（目鼻のない面に、一本の線）と、面のふちの灰の縁
    g.cube("mask", "face", (-4, 3, -1.5), (8, 10, 2), "face_white", tags={"slash": True})
    g.cube("mask", "rim", (-4.5, 2.5, -0.5), (9, 11, 1), "null_robe", inflate=-0.1)
    # 面のまわりを回る、白い糸の輪（16の短い糸）
    for k in range(16):
        a = k * 2 * math.pi / 16
        x, y = math.cos(a) * 8.0, 8 + math.sin(a) * 8.0
        g.cube("ring", "ring_%d" % k, (x - 1.2, y - 0.3, -0.3), (2.4, 0.6, 0.6), "null_thread",
               rot=(0, 0, math.degrees(a) + 90), pivot=(x, y, 0))
    g.cube("ring", "core", (-1, 7, 1), (2, 2, 1), "glow_zero", glow=True)
    # 面の下に垂れる糸
    threads(g, "tail", "tail", -3.0, 3.0, 3.2, -0.5, 0.5, 6.0, 7, 4)
    return g


def zero_kin_anims():
    cast = {
        "mask": {"rotation": {0: [0, 0, 0], 0.6: [-25, 0, 0], 1.8: [-25, 0, 0], 2.0: [0, 0, 0]}},
        "ring": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 720]}, "scale": {0: [1, 1, 1], 1.0: [1.3, 1.3, 1.3], 2.0: [1, 1, 1]}},
    }
    t = {
        "idle": loop(4.0, {
            "root": {"position": {0: [0, 0, 0], 2.0: [0, 1.5, 0], 4.0: [0, 0, 0]}},
            "ring": {"rotation": {0: [0, 0, 0], 4.0: [0, 0, 360]}},
            "tail": {"rotation": {0: [0, 0, -6], 2.0: [0, 0, 6], 4.0: [0, 0, -6]}},
        }),
        "walk": loop(2.0, {
            "root": {"position": {0: [0, 0, 0], 1.0: [0, 1.0, 0], 2.0: [0, 0, 0]}},
            "ring": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 360]}},
            "tail": {"rotation": {0: [12, 0, 0], 1.0: [20, 0, 0], 2.0: [12, 0, 0]}},
        }),
        "attack": once(2.0, cast),
        "skill_zero": once(2.0, cast),
        "death": once(1.2, {
            "mask": {"rotation": {0: [0, 0, 0], 1.1: [80, 0, 30]}, "scale": {0: [1, 1, 1], 1.1: [0.3, 0.3, 0.3]}},
            "ring": {"scale": {0: [1, 1, 1], 0.8: [1.8, 1.8, 1.8], 1.1: [0.05, 0.05, 0.05]}},
        }, hold=True),
    }
    return {"animation.zero_kin." + k: v for k, v in t.items()}


# ================================================================ 白の巨眷属

def build_white_colossus():
    g = FinaleGeo("white_colossus", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-5, 18, 0), parent="root")
    g.bone("leg_left", (5, 18, 0), parent="root")
    g.bone("body", (0, 18, 0), parent="root")
    g.bone("head", (0, 44, -2), parent="body")
    g.bone("arm_right", (-12, 40, 0), parent="body")
    g.bone("arm_left", (12, 40, 0), parent="body")
    g.bone("shell", (0, 30, 0), parent="body")
    g.bone("cracked", (0, 30, 0), parent="body")
    # 糸を束ねた体（殻の下）
    g.cube("leg_right", "leg_r", (-8, 0, -3.5), (6, 18, 7), "thread_body")
    g.cube("leg_left", "leg_l", (2, 0, -3.5), (6, 18, 7), "thread_body", inflate=0.02)
    g.cube("body", "torso", (-9, 18, -5), (18, 24, 10), "thread_body")
    g.cube("head", "head", (-4, 42, -7), (8, 7, 8), "thread_body")
    g.cube("head", "mask", (-3.5, 42.5, -7.6), (7, 6, 1), "face_white", tags={"slash": True})
    g.cube("arm_right", "arm_r", (-16, 18, -3.5), (6, 24, 7), "thread_body")
    g.cube("arm_left", "arm_l", (10, 18, -3.5), (6, 24, 7), "thread_body")
    g.cube("arm_right", "fist_r", (-16.5, 14, -4), (7, 5, 8), "thread_body")
    g.cube("arm_left", "fist_l", (9.5, 14, -4), (7, 5, 8), "thread_body")
    # 白い殻（胴・肩・腕・脛を覆う陶器のような板）
    g.cube("shell", "chest", (-10, 26, -6), (20, 16, 12), "shell_white", tags={"seams": True})
    g.cube("shell", "belly", (-9, 19, -5.6), (18, 7, 11), "shell_white", tags={"seams": True}, inflate=0.1)
    g.cube("shell", "pauldron_r", (-17, 38, -5), (8, 6, 10), "shell_white", tags={"seams": True})
    g.cube("shell", "pauldron_l", (9, 38, -5), (8, 6, 10), "shell_white", tags={"seams": True})
    g.cube("shell", "helm", (-5, 44, -7.4), (10, 8, 9), "shell_white", tags={"seams": True}, inflate=0.2)
    g.cube("shell", "greave_r", (-8.5, 2, -4), (7, 10, 8), "shell_white", tags={"seams": True})
    g.cube("shell", "greave_l", (1.5, 2, -4), (7, 10, 8), "shell_white", tags={"seams": True})
    # 割れた殻（ひびと、砕けて残った板。殻が割れている間だけ）
    for k, (x, y, w, h) in enumerate(((-9, 30, 6, 5), (2, 34, 7, 4), (-6, 22, 5, 3), (4, 21, 4, 4))):
        g.cube("cracked", "piece_%d" % k, (x, y, -6.4), (w, h, 1), "shell_white", tags={"seams": True})
    for k, (x, y, h, rz) in enumerate(((-3, 28, 9, 25), (5, 30, 7, -30), (-8, 36, 6, 40))):
        g.cube("cracked", "glint_%d" % k, (x, y, -6.6), (1, h, 1), "glow_mist", glow=True, rot=(0, 0, rz),
               pivot=(x + 0.5, y + h / 2.0, -6.0))
    return g


def white_colossus_anims():
    slam = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-170, 0, 10], 1.1: [-20, 0, 0], 1.5: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-170, 0, -10], 1.1: [-20, 0, 0], 1.5: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.8: [-12, 0, 0], 1.1: [20, 0, 0], 1.5: [0, 0, 0]}},
    }
    t = {
        "idle": loop(3.6, {
            "body": {"position": {0: [0, 0, 0], 1.8: [0, -0.6, 0], 3.6: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.8: [0, 10, 0], 3.6: [0, 0, 0]}},
        }),
        "walk": loop(1.6, {
            "leg_right": {"rotation": {0: [18, 0, 0], 0.8: [-18, 0, 0], 1.6: [18, 0, 0]}},
            "leg_left": {"rotation": {0: [-18, 0, 0], 0.8: [18, 0, 0], 1.6: [-18, 0, 0]}},
            "arm_right": {"rotation": {0: [-10, 0, 0], 0.8: [10, 0, 0], 1.6: [-10, 0, 0]}},
            "arm_left": {"rotation": {0: [10, 0, 0], 0.8: [-10, 0, 0], 1.6: [10, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.4: [0, -1, 0], 0.8: [0, 0, 0], 1.2: [0, -1, 0], 1.6: [0, 0, 0]}},
        }),
        "attack": once(1.5, slam),
        "skill_slam": once(1.5, slam),
        # 白の突進：身をかがめて、肩から突っこむ
        "skill_charge": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [30, 0, 0], 1.4: [30, 0, 0], 1.6: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [40, 0, 0], 1.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [40, 0, 0], 1.6: [0, 0, 0]}},
        }),
        "shell_break": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.3: [-15, 0, 0], 1.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.3: [-25, 0, 0], 1.0: [0, 0, 0]}},
        }),
        "death": once(2.0, {
            "body": {"rotation": {0: [0, 0, 0], 1.6: [70, 0, 0]}, "position": {0: [0, 0, 0], 1.6: [0, -14, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 1.2: [-70, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 1.2: [-60, 0, 0]}},
        }, hold=True),
    }
    return {"animation.white_colossus." + k: v for k, v in t.items()}


# ================================================================ NULL（その19の2：段階2「白の侵攻」から）

def build_null_body():
    """NULL：投影体と同じ人型を、ひとまわり大きく、ずっと白く。背の光輪は二重（外の大きな環は、欠けた金の環の欠片）。袖とすそから、
    長い切れた糸が何本も垂れる。胸の奥に、核（core：段階4の終わりから見える。白と金の結晶。Java が出す）。power（HP 30%から）：
    体のまわりを回る、白と金の糸の輪"""
    g = FinaleGeo("null_body", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("robe", (0, 4, 0), parent="root")
    g.bone("body", (0, 22, 0), parent="root")
    g.bone("head", (0, 44, 0), parent="body")
    g.bone("halo", (0, 50, 7), parent="body")
    g.bone("halo_outer", (0, 50, 9), parent="body")
    g.bone("arm_right", (-8, 41, 0), parent="body")
    g.bone("arm_left", (8, 41, 0), parent="body")
    g.bone("power", (0, 30, 0), parent="body")
    g.bone("core", (0, 33, 0), parent="body")
    # 長衣のすそ（足はなく、下ほど細く浮く。4段）と、長く垂れるほどけた糸
    for k, (w, h, y) in enumerate(((9, 5, 2), (12, 6, 7), (15, 6, 13), (16, 5, 18))):
        g.cube("robe", "robe_%d" % k, (-w / 2.0, y, -w / 2.0 + 1), (w, h, w - 2), "null_robe", tags={"folds": True, "trim": k == 0})
    hem_threads(g, "robe", "hem", 4.0, 3.0, 2.2, 18, 5)
    hem_threads(g, "robe", "hem_long", 3.0, 2.4, 1.8, 8, 2)
    # 胴（長衣）・肩かけ（二重）
    g.cube("body", "torso", (-6, 22, -4), (12, 20, 8), "null_robe", tags={"folds": True})
    g.cube("body", "shawl", (-7.5, 39, -4.8), (15, 3, 9.6), "null_robe", tags={"folds": True})
    g.cube("body", "shawl_low", (-6.8, 35, -4.6), (13.6, 4, 9.2), "null_robe", tags={"folds": True, "trim": True})
    # 胸の奥の核（白と金の結晶。ふだんは見えない）
    g.cube("core", "core_glow", (-2.5, 31, -4.9), (5, 5, 1), "glow_faint_gold", glow=True)
    g.cube("core", "core_heart", (-1.5, 32, -5.4), (3, 3, 0.8), "face_white", glow=True)
    for k, (dx, dy) in enumerate(((-3.5, 2), (2.5, 2), (-0.5, 5.5), (-0.5, -1.5))):
        g.cube("core", "core_shard_%d" % k, (dx, 31 + dy, -5.1), (1, 1, 0.6), "glow_faint_gold", glow=True)
    # 頭（頭巾と、目鼻のない白い面に細い一本の線）
    g.cube("head", "hood", (-5.5, 43, -4), (11, 12, 10), "null_robe", tags={"folds": True})
    g.cube("head", "hood_tip", (-3.5, 54, -2), (7, 3, 6), "null_robe", tags={"folds": True})
    g.cube("head", "mask", (-4, 44, -4.6), (8, 9, 1), "face_white", tags={"slash": True})
    # 背の光輪：内の環（細かい欠片）と、外の大きな壊れた環
    halo(g, "halo", 50, 7, 12.0, n=22, gaps=(3, 4, 12))
    halo(g, "halo_outer", 50, 9, 18.0, n=30, gaps=(2, 3, 9, 16, 17, 23), piece=5)
    # 腕（長い袖）と、袖の先のほどけた糸（長い）
    g.cube("arm_right", "sleeve_r", (-11.5, 27, -3), (4.5, 15, 5), "null_robe", tags={"folds": True})
    g.cube("arm_left", "sleeve_l", (7, 27, -3), (4.5, 15, 5), "null_robe", tags={"folds": True})
    g.cube("arm_right", "hand_r", (-10.8, 25, -3.5), (3, 3, 3), "face_white")
    g.cube("arm_left", "hand_l", (7.8, 25, -3.5), (3, 3, 3), "face_white")
    threads(g, "arm_right", "cuff_r", -11.0, -7.4, 27.2, -2.5, 1.5, 10.0, 7, 1)
    threads(g, "arm_left", "cuff_l", 7.4, 11.0, 27.2, -2.5, 1.5, 10.0, 7, 2)
    # 力（HP 30%から）：体のまわりを回る、白と金の糸の輪（二段）
    for k in range(14):
        a = k * 2 * math.pi / 14
        x, z = math.cos(a) * 12.0, math.sin(a) * 12.0
        g.cube("power", "power_%d" % k, (x - 0.3, 20 + (k % 3) * 2, z - 0.3), (0.6, 10, 0.6),
               "glow_faint_gold" if k % 2 else "null_thread", glow=k % 2 == 1, rot=(0, 0, 18 if k % 2 else -18), pivot=(x, 25, z))
    for k in range(10):
        a = k * 2 * math.pi / 10 + 0.3
        x, z = math.cos(a) * 9.0, math.sin(a) * 9.0
        g.cube("power", "power_hi_%d" % k, (x - 0.8, 48, z - 0.8), (1.6, 1, 1.6), "glow_faint_gold", glow=True)
    return g


def null_body_anims():
    float_y = {"root": {"position": {0: [0, 0, 0], 2.5: [0, 1.6, 0], 5.0: [0, 0, 0]}}}
    t = {
        "idle": loop(5.0, {
            **float_y,
            "halo": {"rotation": {0: [0, 0, 0], 5.0: [0, 0, 90]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 5.0: [0, 0, -36]}},
            "robe": {"rotation": {0: [0, -3, 0], 2.5: [0, 3, 0], 5.0: [0, -3, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.5: [0, 0, 3], 5.0: [0, 0, 0]}},
            "power": {"rotation": {0: [0, 0, 0], 5.0: [0, 360, 0]}},
            "core": {"scale": {0: [1, 1, 1], 1.25: [1.15, 1.15, 1.15], 2.5: [1, 1, 1], 3.75: [1.15, 1.15, 1.15], 5.0: [1, 1, 1]}},
        }),
        "walk": loop(3.0, {
            "root": {"position": {0: [0, 0, 0], 1.5: [0, 1.5, 0], 3.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 3.0: [0, 0, 90]}},
            "power": {"rotation": {0: [0, 0, 0], 3.0: [0, 360, 0]}},
        }),
        "attack": once(1.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-100, 0, -30], 0.75: [-30, 0, 20], 1.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 15, 0], 0.75: [0, -20, 0], 1.0: [0, 0, 0]}},
        }),
        # 白い指：片手の指先を、前へ静かに向ける（12月9日：溜めで体を引き、外の光輪が指の方へ傾く）
        "skill_finger": once(1.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-60, 25, 20], 0.7: [-85, 0, 0], 0.9: [-92, 0, 0], 1.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.7: [6, 0, 0], 1.2: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.5: [0, 18, 0], 0.8: [6, -12, 0], 1.2: [0, 0, 0]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 30], 1.2: [0, 0, 30]}},
        }),
        # 白い指・返し（12月9日。後半）：もう一方の手の甲で、横へ広く払う
        "skill_finger_back": once(0.9, {
            "arm_left": {"rotation": {0: [0, 0, 0], 0.35: [-80, 45, 0], 0.6: [-75, -55, 0], 0.9: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.35: [0, -22, 0], 0.6: [0, 26, 0], 0.9: [0, 0, 0]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 0.6: [0, 0, -45], 0.9: [0, 0, -45]}},
            "robe": {"rotation": {0: [0, 0, 0], 0.6: [0, 14, 0], 0.9: [0, 0, 0]}},
        }),
        # 断ちの白線：片手を高く振りかぶって、まっすぐ下へ払う（12月9日：払う瞬間に浮き上がり、光輪が回る）
        "skill_line": once(2.0, {
            "arm_left": {"rotation": {0: [0, 0, 0], 1.4: [-160, 20, 20], 1.65: [-40, -20, -10], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.4: [-6, 20, 0], 1.65: [10, -25, 0], 2.0: [0, 0, 0]}},
            "root": {"position": {0: [0, 0, 0], 1.4: [0, 2.5, 0], 1.65: [0, -0.5, 0], 2.0: [0, 0, 0]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 1.4: [0, 0, -20], 1.65: [0, 0, 70], 2.0: [0, 0, 70]}},
            "head": {"rotation": {0: [0, 0, 0], 1.4: [-10, 15, 0], 1.65: [8, -10, 0], 2.0: [0, 0, 0]}},
        }),
        # 零の輪：両腕を横へひらき、手のひらを下へ（12月9日：光輪がゆっくり一回り、体が沈む）
        "skill_rings": once(2.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -95], 1.9: [-20, 0, -95], 2.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 95], 1.9: [-20, 0, 95], 2.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [15, 0, 0], 2.2: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 180], 2.2: [0, 0, 180]}},
            "root": {"position": {0: [0, 0, 0], 0.8: [0, 1.5, 0], 1.9: [0, -1, 0], 2.2: [0, 0, 0]}},
        }),
        # 糸の雨（12月9日。前半）：両手を高く上げて糸を放り、三度、指先で弾くたびに糸が降る（1.1・1.8・2.5秒）
        "skill_thread_rain": once(3.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-170, 0, 20], 0.9: [-150, 0, 38], 1.1: [-176, 0, 8], 1.6: [-150, 0, 38],
                                       1.8: [-176, 0, 8], 2.3: [-150, 0, 38], 2.5: [-176, 0, 8], 3.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.5: [-170, 0, -20], 0.9: [-150, 0, -38], 1.1: [-176, 0, -8], 1.6: [-150, 0, -38],
                                      1.8: [-176, 0, -8], 2.3: [-150, 0, -38], 2.5: [-176, 0, -8], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.5: [-18, 0, 0], 2.5: [-18, 0, 0], 3.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 3.0: [0, 0, 540]}},
            "power": {"rotation": {0: [0, 0, 0], 3.0: [0, 720, 0]}},
            "root": {"position": {0: [0, 0, 0], 0.5: [0, 2, 0], 2.5: [0, 2.5, 0], 3.0: [0, 0, 0]}},
        }),
        # ほどけの環（12月9日。前半）：両腕を胸に巻いて体をねじり（糸を巻く）、2.0秒で外へ振りほどき、3.5秒にもう一度
        "skill_unravel": once(3.6, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.6: [-60, -50, 50], 2.0: [0, 0, -115], 3.1: [-45, 0, -55], 3.5: [10, 0, -130],
                                       3.6: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.6: [-60, 50, -50], 2.0: [0, 0, 115], 3.1: [-45, 0, 55], 3.5: [10, 0, 130],
                                      3.6: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.6: [0, -30, 0], 2.0: [0, 25, 0], 3.5: [0, -10, 0], 3.6: [0, 0, 0]}},
            "robe": {"rotation": {0: [0, 0, 0], 1.6: [0, -40, 0], 2.0: [0, 60, 0], 3.6: [0, 0, 0]}},
            "power": {"rotation": {0: [0, 0, 0], 1.6: [0, -270, 0], 2.0: [0, 90, 0], 3.6: [0, 360, 0]}},
            "halo_outer": {"scale": {0: [1, 1, 1], 1.6: [0.8, 0.8, 0.8], 2.0: [1.4, 1.4, 1.4], 3.5: [1.3, 1.3, 1.3], 3.6: [1, 1, 1]}},
        }),
        # 断ちの十字（12月9日。後半）：右手を縦に、左手を横に払って十字（1.6秒）。腕を斜めに構え直し、斜めの十字（2.7秒）
        "skill_sever_cross": once(2.9, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.3: [-172, 0, 10], 1.6: [-10, 0, 0], 2.4: [-150, 30, 40], 2.7: [-20, -40, -40],
                                       2.9: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.3: [-85, 60, 0], 1.6: [-90, -65, 0], 2.4: [-150, -30, -40], 2.7: [-20, 40, 40],
                                      2.9: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.3: [-6, 0, 0], 1.6: [8, 0, 0], 2.4: [-4, 0, 0], 2.7: [10, 0, 0], 2.9: [0, 0, 0]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 1.6: [0, 0, 0], 2.7: [0, 0, 45], 2.9: [0, 0, 45]}},
            "root": {"position": {0: [0, 0, 0], 1.3: [0, 2, 0], 1.6: [0, -0.5, 0], 2.4: [0, 2, 0], 2.7: [0, -0.5, 0], 2.9: [0, 0, 0]}},
        }),
        # 追う白線（12月9日。後半）：左・右・左と、腕を振りかぶっては払う（1.2・2.0・2.8秒）
        "skill_line_chain": once(3.0, {
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-150, 20, 20], 1.2: [-40, -20, -10], 1.6: [0, 0, 0], 2.6: [-150, 20, 20],
                                      2.8: [-40, -20, -10], 3.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 0], 1.8: [-150, -20, -20], 2.0: [-40, 20, 10], 2.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 20, 0], 1.2: [0, -20, 0], 1.8: [0, -20, 0], 2.0: [0, 20, 0], 2.6: [0, 20, 0],
                                  2.8: [0, -20, 0], 3.0: [0, 0, 0]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 1.2: [0, 0, 60], 2.0: [0, 0, 120], 2.8: [0, 0, 180], 3.0: [0, 0, 180]}},
        }),
        # ひとりの印（12月9日。終盤）：指で印をつけ、胸の前で合わせた両手を、糸を裂くようにゆっくり離し、4秒で振りほどく
        "skill_lone_mark": once(4.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-90, 0, 0], 1.0: [-70, 25, 20], 3.8: [-70, -40, -60], 4.0: [0, 0, -120],
                                       4.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-70, -25, -20], 3.8: [-70, 40, 60], 4.0: [0, 0, 120], 4.2: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [8, 0, 0], 3.8: [12, 0, 0], 4.0: [-10, 0, 0], 4.2: [0, 0, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 3.8: [0.85, 0.85, 0.85], 4.0: [1.35, 1.35, 1.35], 4.2: [1, 1, 1]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 4.0: [0, 0, -90], 4.2: [0, 0, -90]}},
        }),
        # 零の格子（12月9日。終盤）：両腕を大きくひらいて浮かび、手のひらで床を打つ（2.4秒）。もう一度浮かび、打つ（3.8秒）
        "skill_zero_grid": once(4.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 2.0: [-25, 0, -120], 2.4: [25, 0, -40], 3.4: [-30, 0, -110], 3.8: [25, 0, -40],
                                       4.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 2.0: [-25, 0, 120], 2.4: [25, 0, 40], 3.4: [-30, 0, 110], 3.8: [25, 0, 40],
                                      4.0: [0, 0, 0]}},
            "root": {"position": {0: [0, 0, 0], 2.0: [0, 4, 0], 2.4: [0, -0.5, 0], 3.4: [0, 2.5, 0], 3.8: [0, -0.5, 0], 4.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.0: [-12, 0, 0], 2.4: [14, 0, 0], 3.4: [-10, 0, 0], 3.8: [14, 0, 0], 4.0: [0, 0, 0]}},
            "halo": {"scale": {0: [1, 1, 1], 2.0: [1.2, 1.2, 1.2], 2.4: [1.45, 1.45, 1.45], 3.4: [1.2, 1.2, 1.2], 3.8: [1.45, 1.45, 1.45],
                               4.0: [1, 1, 1]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 2.4: [0, 0, 90], 3.8: [0, 0, 180], 4.0: [0, 0, 180]}},
        }),
        # 零の刻（12月10日。後半から）：右手を高く掲げて時の針のように指し、光輪が逆に回りはじめる。左手は胸の前で糸を結ぶ
        "skill_zero_hour": once(2.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-178, 0, 6], 2.0: [-178, 0, 6], 2.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-70, -30, -25], 1.4: [-75, 20, -10], 2.0: [-70, -30, -25], 2.4: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-20, 0, 0], 2.0: [-20, 0, 0], 2.4: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 2.4: [0, 0, -360]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 2.4: [0, 0, 180]},
                           "scale": {0: [1, 1, 1], 0.8: [1.35, 1.35, 1.35], 2.0: [1.35, 1.35, 1.35], 2.4: [1, 1, 1]}},
            "root": {"position": {0: [0, 0, 0], 0.8: [0, 3, 0], 2.0: [0, 3.5, 0], 2.4: [0, 0, 0]}},
        }),
        # 全断絶：両腕を胸の前で交差させ、外へ断ち切るように払う
        "skill_all_sever": once(3.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.0: [-80, -40, 40], 2.6: [-85, -45, 45], 2.9: [-40, 60, -70], 3.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.0: [-80, 40, -40], 2.6: [-85, 45, -45], 2.9: [-40, -60, 70], 3.2: [0, 0, 0]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 2.9: [0, 0, 120], 3.2: [0, 0, 120]}},
            "root": {"position": {0: [0, 0, 0], 2.6: [0, 2, 0], 2.9: [0, -1, 0], 3.2: [0, 0, 0]}},
        }),
        # 零化の波：両手を高く掲げ、ゆっくりおろす。光輪が大きくひらく
        "skill_zero_wave": once(4.2, {
            "arm_right": {"rotation": {0: [0, 0, 0], 2.0: [-175, 0, 15], 3.8: [-175, 0, 15], 4.0: [-40, 0, 0], 4.2: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 2.0: [-175, 0, -15], 3.8: [-175, 0, -15], 4.0: [-40, 0, 0], 4.2: [0, 0, 0]}},
            "root": {"position": {0: [0, 0, 0], 2.0: [0, 4, 0], 3.8: [0, 5, 0], 4.2: [0, 0, 0]}},
            "halo_outer": {"scale": {0: [1, 1, 1], 3.8: [1.5, 1.5, 1.5], 4.2: [1, 1, 1]}},
            "halo": {"scale": {0: [1, 1, 1], 3.8: [1.3, 1.3, 1.3], 4.2: [1, 1, 1]}},
        }),
        # 零化の障壁：両手を胸の前で合わせ、光輪がゆっくり回る
        "skill_barrier": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [-70, 25, 20], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [-70, -25, -20], 2.0: [0, 0, 0]}},
            "halo": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, 180]}},
            "halo_outer": {"rotation": {0: [0, 0, 0], 2.0: [0, 0, -120]}},
        }),
        # 核を差し出す（段階5「結び」。両腕をおろして少しひらき、胸の核が前へ。そのまま止まる。差し出したのか、力尽きたのか、
        # どちらにも見えるように）
        "skill_offer": once(2.4, {
            "arm_right": {"rotation": {0: [0, 0, 0], 1.6: [-25, 0, -30], 2.4: [-22, 0, -32]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.6: [-25, 0, 30], 2.4: [-22, 0, 32]}},
            "head": {"rotation": {0: [0, 0, 0], 1.6: [18, 0, 0], 2.4: [20, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.6: [8, 0, 0], 2.4: [8, 0, 0]}},
            "core": {"position": {0: [0, 0, 0], 1.6: [0, 0, -3], 2.4: [0, 0, -3]},
                     "scale": {0: [1, 1, 1], 1.6: [1.5, 1.5, 1.5], 2.4: [1.4, 1.4, 1.4]}},
            "halo_outer": {"scale": {0: [1, 1, 1], 2.4: [0.7, 0.7, 0.7]}},
        }, hold=True),
        # ほどける（段階5の結び。その19の2の2）
        "death": once(3.0, {
            "root": {"position": {0: [0, 0, 0], 2.8: [0, 12, 0]}},
            "body": {"scale": {0: [1, 1, 1], 2.6: [0.2, 1.3, 0.2]}},
            "robe": {"scale": {0: [1, 1, 1], 2.4: [0.1, 1.4, 0.1]}},
            "halo": {"scale": {0: [1, 1, 1], 1.2: [1.6, 1.6, 1.6], 2.6: [0.05, 0.05, 0.05]}},
            "halo_outer": {"scale": {0: [1, 1, 1], 1.4: [1.8, 1.8, 1.8], 2.8: [0.05, 0.05, 0.05]}},
        }, hold=True),
    }
    return {"animation.null_body.%s" % k: v for k, v in t.items()}


MODELS = [((lambda k, n, a: (lambda: build_projection(k, n, a)))(k, n, a), (lambda n: (lambda: projection_anims(n)))(n))
          for (k, n, a) in KINDS] + [
    (build_white_kin, white_kin_anims),
    (build_zero_kin, zero_kin_anims),
    (build_white_colossus, white_colossus_anims),
    (build_null_body, null_body_anims),
]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(FinalePainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "white_kin": dict(scale=9.0, center=(0, 13, 0), size=(240, 280)),
        "zero_kin": dict(scale=10.0, center=(0, 8, 0), size=(240, 260)),
        "white_colossus": dict(scale=4.6, center=(0, 26, 0), size=(280, 340)),
    }
    poses = {
        "white_kin": {"arm_right": ((-120, 0, -20),), "arm_left": ((-120, 0, 20),)},
        "zero_kin": {"mask": ((-25, 0, 0),), "ring": ((0, 0, 30), 1.3)},
        "white_colossus": {"arm_right": ((-170, 0, 10),), "arm_left": ((-170, 0, -10),)},
    }
    variants = {
        "white_colossus": [("cracked",), ("shell",)],
    }
    layout["null_body"] = dict(scale=3.0, center=(0, 36, 0), size=(320, 420))
    poses["null_body"] = {"arm_right": ((-175, 0, 15),), "arm_left": ((-175, 0, -15),)}
    variants["null_body"] = [("core", "power"), ()]
    for (_k, n, _a) in KINDS:
        layout[n] = dict(scale=3.6, center=(0, 36, 0), size=(300, 380))
        poses[n] = {"arm_right": ((-40, 0, -50),), "arm_left": ((-40, 0, 50),)}
        variants[n] = [(), ("power",)]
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
    path = os.path.join(out_dir, "finale_models_check.png")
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
