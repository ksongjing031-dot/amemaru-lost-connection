"""23章のユニーク「誓いの残り火（片手剣と盾）」と、結晶騎士団の遺品11個の絵（ナイト。19日目、ガルドの依頼を最初に終えた人にガルドが
託す。12月7日【補完】）。

  python3 tools/artgen/make_ember_oath.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only ember_oath_sword_icon knight_relic_* で、持ち物の絵を32×32に）

Phase 0-A 23章（確定）：見た目「深紅のマントの切れ端を巻いた古い騎士剣と、焦げたワタリガラスの紋章の盾」。背景「ガルドが団長だった頃の剣。
15年間、鞘から抜かれなかった（今のガルドはドランの剣を使う）」。固有スキル「残り火の誓い：自分のHPが30%を切ると、周りの味方のHPが
少しずつ回復する」。
形の決め方【補完】：
  - 剣：くすんだ古い鋼の刃（ところどころ刃こぼれ。研いだ縁だけ明るい）と、まん中の樋（みぞ）。樋の奥に、四つの小さな残り火（燃えさしの
        橙。かわるがわる息をするように灯る）。黒い鉄のまっすぐな鍔（はしが少し下がる）と、鍔のまん中の前と裏の残り火。こげ茶の革を
        巻いた握りの上に、深紅のマントの切れ端を巻き、鍔の右から二段に垂れる（ほつれた先。ゆれる）。黒い鉄の丸い柄頭
  - 盾：上が平らで下がとがる騎士の盾（ヒーター）。焦げた黒茶の面に、翼をひろげたワタリガラスの紋章（黒。目だけ残り火の橙）。
        ところどころの焦げあとと、ふちに残る深紅の塗りの名残。古い鉄のふちと鋲。裏は焦げた板と革の握り
  - ふだん（4秒）：深紅の切れ端がゆっくりゆれ、樋の残り火が下から上へ順に灯る。振るうたびに：残り火がいっせいに強く灯り、切れ端が大きく
        ゆれる
  - 遺品：11人それぞれの品の、16×16の持ち物の絵（冑の羽根飾り・銀の髪留め・外套の留め具・革の手帳・角笛・肩当て・剣帯・籠手・盾の
        欠片・祈りの数珠・剣の鍔）
ほかの剣（光脈の導管剣・誓金の天秤剣・ふたつ名の剣 など）と重ならないよう、飾りのない古い鋼の刃と、深紅の布と、残り火にした（光る所は
残り火の橙だけ）。座標と持ち方は、ほかの剣と同じ（柄のまん中が x 8・z 8。持ち方はオーロラ氷の剣の書き出した値）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_skyglow_gear as sk  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, weapons_hold_sheet  # noqa: E402
from make_forged_iron_gear import glow_pick  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, hexc, hsh, pick  # noqa: E402
from icon_kit import IconKit  # noqa: E402

SWORD = "ember_oath_sword"
SHIELD = "ember_oath_shield"
CREDIT = "AMEMARU: 23章のユニーク「誓いの残り火」（12月7日。tools/artgen/make_ember_oath.py で生成）"
LEVEL = 80
#: 樋の残り火の高さ（下から）
EMBERS = (8.0, 11.5, 15.0)


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 古い鋼（くすんだ灰。少しあたたかい）
    "eo_steel": ramp("#34373C", "#4A4E55", "#62676F", "#7D828A", "#9A9FA6", "#B9BDC2", "#D9DCDF"),
    # 黒い鉄（鍔・柄頭・盾のふち）
    "eo_iron": ramp("#18191C", "#23252A", "#30333A", "#41454D", "#565B63", "#6E737B", "#888D94"),
    # こげ茶の革（握り・盾の握り）
    "eo_leather": ramp("#22150F", "#311E16", "#42291D", "#553627", "#694533", "#7E5641", "#946953"),
    # 深紅のマント（色あせた深紅）
    "eo_crimson": ramp("#360A0D", "#4D0F13", "#66151A", "#801D22", "#9A282B", "#B23A37", "#C75148"),
    # 焦げた盾の面（黒茶）
    "eo_char": ramp("#121010", "#1B1716", "#251F1D", "#302824", "#3D332D", "#4B3F37", "#5B4D43"),
    # ワタリガラス（青みの黒）
    "eo_raven": ramp("#060709", "#0B0D11", "#121519", "#191D24", "#22272F", "#2C323C", "#373E4A"),
    # 盾の裏の焦げた板
    "eo_board": ramp("#1A1210", "#261A15", "#33231C", "#412D24", "#50382C", "#604435", "#71513F"),
})
#: 残り火（光る橙）
EMBER_GLOW = ramp("#7A2A10", "#A8401A", "#D25E22", "#F0822E", "#FFAE52", "#FFD890")


class EmberPainter(sk.SkyglowWeaponPainter):
    def paint_eo_steel(self, c):
        """古い鋼：くすんだ斑と、刃こぼれ（nicks：その高さの縁を暗く欠く）。edge で研いだ縁が明るい。fuller で樋の暗いみぞ。"""
        tags = c.el.tags
        tone = tags.get("base", 3.8) + self.bevel(c, up=1.0, down=0.9) + (self.tex(c, 2301) - 0.5) * 0.3
        if self.blob(c, 1.8, 2303) > 0.7:
            tone -= 0.7
        tone += self.edge(c, amount=1.5)
        if tags.get("nicks") and self.facing(c):
            x, y = float(c.p[0]), float(c.p[1])
            lo, hi = c.el.frm[0], c.el.to[0]
            for ny, side in tags["nicks"]:
                if math.floor(y) == math.floor(ny) and ((side < 0 and x - lo < 0.6) or (side > 0 and hi - x < 0.6)):
                    return None
        return pick(RAMPS["eo_steel"], tone)

    def paint_eo_iron(self, c):
        tags = c.el.tags
        tone = tags.get("base", 3.4) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 2311) - 0.5) * 0.3
        tone += self.rivet(c)
        return pick(RAMPS["eo_iron"], tone)

    def paint_eo_leather(self, c):
        tags = c.el.tags
        tone = tags.get("base", 3.2) + self.bevel(c, up=0.8, down=0.8) + (self.tex(c, 2321) - 0.5) * 0.3 + self.wrap(c)
        return pick(RAMPS["eo_leather"], tone)

    def paint_eo_crimson(self, c):
        """深紅の布：織り目と、ほつれた下のふち（frayed：いちばん下の段は1つおきに透明）。"""
        tags = c.el.tags
        if tags.get("frayed") and c.face.d not in ("up", "down"):
            d = c.edge_dist()
            if d["bottom"] == 0 and hsh(self.eid(c), c.i, 2331) < 0.45:
                return None
        return self.cloth(c, "eo_crimson", tags.get("base", 3.6))

    def paint_eo_ember(self, c):
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.0) + inner * 0.9 + (self.tex(c, 2341) - 0.5) * 0.5
        return glow_pick(EMBER_GLOW, tone)

    def paint_eo_board(self, c):
        tone = c.el.tags.get("base", 3.2) + self.bevel(c, up=0.8, down=0.8) + (self.tex(c, 2351) - 0.5) * 0.4
        if c.face.d not in ("up", "down") and c.i % 3 == 0:
            tone -= 0.5   # 板の継ぎ目
        if self.blob(c, 1.5, 2353) > 0.72:
            tone -= 0.9   # 焦げ
        return pick(RAMPS["eo_board"], tone)

    # ---- 盾の前の面：色あせた深紅の地に、翼をひろげたワタリガラスの紋章（黒）。ふちと下ほど焦げている
    def paint_eo_face(self, c):
        if float(c.n[2]) < 0.6:
            return self.paint_eo_iron(c)
        x, y = float(c.p[0]), float(c.p[1])
        noise = (self.tex(c, 2361) - 0.5) * 0.3
        part = raven(x, y)
        if part == "eye":
            return glow_pick(EMBER_GLOW, 3.8)
        if part == "edge":
            return pick(RAMPS["eo_raven"], 4.4 + noise)
        if part:
            return pick(RAMPS["eo_raven"], 2.0 + noise)
        half = next((h for (y0, y1, h) in SHIELD_ROWS if y0 <= y <= y1), 1.0)
        burn = self.blob(c, 1.3, 2363) + (0.32 if half - abs(x) < 1.3 else 0.0) + (0.22 if y < -3.6 else 0.0)
        if burn > 0.86:
            return pick(RAMPS["eo_char"], 1.8 + noise)
        if burn > 0.68:
            return pick(RAMPS["eo_char"], 3.4 + noise)
        return pick(RAMPS["eo_crimson"], 2.9 + noise + (self.tex(c, 2365) - 0.5) * 0.4)


def raven(x, y):
    """盾の面の紋章（盾の座標。まん中が 0、上が +）。翼をひろげたワタリガラス："eye"（目）・"edge"（羽の縁）・"body"・None。"""
    # 頭（左を向く）とくちばし
    if math.hypot(x + 0.2, y - 3.3) < 0.95:
        if abs(x + 0.55) < 0.35 and abs(y - 3.45) < 0.3:
            return "eye"
        return "body"
    if -2.0 < x < -0.9 and 2.95 < y < 3.45:
        return "body"
    # 胴（たまご形）
    if ((x - 0.1) / 1.15) ** 2 + ((y - 0.9) / 2.0) ** 2 < 1.0:
        return "body"
    # 翼：胴の左右から、上へ広がり、先が三つの羽に分かれる
    for side in (-1, 1):
        sx = x * side
        if 0.8 < sx < 4.8:
            top = 1.2 + (sx - 0.8) * 0.55
            bottom = 0.0 + (sx - 0.8) * 0.12
            if bottom < y < top:
                # 羽の切れ目（先のほう）
                if sx > 3.0 and abs((y - bottom) - (top - bottom) * 0.5) < 0.18:
                    return None
                return "edge" if top - y < 0.45 else "body"
    # 尾（下へ広がる）
    if -3.6 < y < -0.9:
        half = 0.4 + (-0.9 - y) * 0.45
        if abs(x - 0.1) < half:
            return "body"
    # 足
    if -1.6 < y < -0.9 and (abs(x + 0.6) < 0.25 or abs(x - 0.8) < 0.25):
        return "body"
    return None


# ================================================================ 剣（GeckoLib）

def build_sword():
    w = Weapon(SWORD, 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("cloth", (9.6, 4.2, 8), parent="root")
    w.bone("cloth_low", (10.0, 0.8, 8), parent="cloth")
    w.bone("guard_ember", (8, 4.5, 8), parent="root")
    for k, y in enumerate(EMBERS):
        w.bone(f"ember_{k}", (8, y + 0.5, 8), parent="root")
    # 柄頭（黒い鉄の丸い板と、まん中の鋲）と、革を巻いた握り
    w.box("root", "pommel", (6.5, -4.6, 7.5), (3, 2, 1), "eo_iron", inflate=0.1, tags={"base": 3.6})
    w.box("root", "pommel_cap", (7, -5.2, 7.5), (2, 1, 1), "eo_iron", inflate=-0.1, tags={"base": 4.2})
    w.box("root", "grip", (7.5, -2.6, 7.5), (1, 5, 1), "eo_leather", inflate=0.12, tags={"wrap": True, "base": 3.2})
    # 握りの上に巻いた深紅の切れ端（ひと巻き）と、鍔の右から垂れる二段の布（ほつれた先）
    w.box("root", "wrap_cloth", (7.5, 1.4, 7.5), (1, 2, 1), "eo_crimson", inflate=0.25, tags={"base": 3.4})
    w.box("cloth", "tail_up", (9.1, 1.0, 7.5), (1, 3, 1), "eo_crimson", inflate=-0.12, tags={"base": 3.8})
    w.box("cloth_low", "tail_low", (9.4, -2.2, 7.5), (1, 3, 1), "eo_crimson", inflate=-0.16, tags={"base": 3.4, "frayed": True})
    # 鍔：黒い鉄のまっすぐな鍔（はしが少し下がる）と、まん中の台（前と裏に残り火）
    w.box("root", "guard", (4.5, 3.6, 7.5), (7, 1, 1), "eo_iron", inflate=0.12, tags={"base": 3.6})
    for side, x in (("l", 4.4), ("r", 11.6)):
        w.centered("root", f"quillon_{side}", (x, 3.5, 8), (1, 2, 1), "eo_iron", inflate=-0.12,
                   rot_deg=(18 if side == "l" else -18), axis="z", tags={"base": 3.9})
    w.box("root", "guard_plate", (7, 3.4, 7), (2, 2, 2), "eo_iron", inflate=-0.06, tags={"base": 3.2})
    for face, z in (("f", 6.95), ("b", 9.05)):
        w.centered("guard_ember", f"guard_ember_{face}", (8, 4.4, z), (1, 1, 1), "eo_ember", inflate=-0.22, glow=True, tags={"base": 3.4})
    # 刃：古い鋼（研いだ縁・刃こぼれ）と、まん中の樋。切っ先
    w.box("root", "blade", (6.5, 5, 7.5), (3, 15, 1), "eo_steel", inflate=-0.12, tags={"base": 3.6, "edge": "both",
                                                                             "nicks": ((9.0, -1), (12.0, 1), (15.0, -1), (17.0, 1))})
    w.box("root", "fuller", (7.5, 5.6, 7.5), (1, 12, 1), "eo_steel", inflate=0.06, tags={"base": 2.3})
    w.box("root", "tip_up", (7, 20, 7.5), (2, 2, 1), "eo_steel", inflate=-0.12, tags={"base": 4.0, "edge": "both"})
    w.box("root", "tip", (7.5, 22, 7.5), (1, 1, 1), "eo_steel", inflate=-0.14, tags={"base": 4.6})
    for k, y in enumerate(EMBERS):
        for face, z in (("f", 7.42), ("b", 8.58)):
            w.centered(f"ember_{k}", f"ember_{k}_{face}", (8, y + 0.5, z), (1, 1, 1), "eo_ember", inflate=-0.3, glow=True,
                       tags={"base": 2.6})
    # ふだん（4秒）：布がゆっくりゆれ、樋の残り火が下から上へ順に息をするように灯る
    idle = {
        "cloth": {"rotation": {"0.0": [0, 0, 0], "1.0": [4, 0, 7], "2.0": [0, 0, 0], "3.0": [-3, 0, -4], "4.0": [0, 0, 0]}},
        "cloth_low": {"rotation": {"0.0": [0, 0, 0], "1.2": [3, 0, 6], "2.2": [0, 0, 0], "3.2": [-2, 0, -5], "4.0": [0, 0, 0]}},
        "guard_ember": {"scale": {"0.0": [1, 1, 1], "1.0": [1.25, 1.25, 1.25], "2.0": [1, 1, 1], "3.0": [1.25, 1.25, 1.25],
                                  "4.0": [1, 1, 1]}},
    }
    for k in range(len(EMBERS)):
        t = 0.4 + 0.5 * k
        idle[f"ember_{k}"] = {"scale": {"0.0": [1, 1, 1], "%.2f" % t: [1, 1, 1], "%.2f" % (t + 0.45): [1.45, 1.45, 1.45],
                                        "%.2f" % (t + 1.0): [1, 1, 1], "4.0": [1, 1, 1]}}
    # 振るうと：残り火がいっせいに強く灯り、布が大きくゆれる
    use = {
        "cloth": {"rotation": {"0.0": [0, 0, 0], "0.15": [10, 0, 24], "0.4": [-4, 0, -8], "0.6": [0, 0, 0]}},
        "cloth_low": {"rotation": {"0.0": [0, 0, 0], "0.2": [6, 0, 18], "0.45": [-3, 0, -6], "0.6": [0, 0, 0]}},
        "guard_ember": {"scale": {"0.0": [1, 1, 1], "0.1": [1.9, 1.9, 1.9], "0.4": [1, 1, 1], "0.6": [1, 1, 1]}},
    }
    for k in range(len(EMBERS)):
        t = 0.06 + 0.04 * k
        use[f"ember_{k}"] = {"scale": {"0.0": [1, 1, 1], "%.2f" % t: [2.1, 2.1, 2.1], "%.2f" % (t + 0.25): [1, 1, 1], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


# ================================================================ 盾（Java のモデル）

#: 上が平らで、下がとがる盾の段（下端・上端・半分の幅）
SHIELD_ROWS = ((4.6, 7.6, 5.4), (1.6, 4.6, 5.3), (-1.2, 1.6, 5.0), (-3.6, -1.2, 4.4), (-5.4, -3.6, 3.4), (-6.8, -5.4, 2.2),
               (-7.8, -6.8, 1.0))


def build_shield():
    m = JavaModel(SHIELD + "_model", 64, 64)
    for k, (y0, y1, half) in enumerate(SHIELD_ROWS):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "eo_face")
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "eo_iron", tags={"base": 3.8})
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "eo_iron", tags={"base": 3.4})
        m.box(f"back_{k}", (-half, y0, 0.6), (half, y1, 1.0), "eo_board")
    m.box("rim_top", (-5.9, 7.6, 0.9), (5.9, 8.1, 2.9), "eo_iron", tags={"base": 4.2})
    m.box("rim_tip", (-0.7, -8.3, 0.9), (0.7, -7.8, 2.9), "eo_iron", tags={"base": 3.2})
    # 鋲（上の四つ）
    for k, x in enumerate((-4.2, -1.4, 1.4, 4.2)):
        m.box(f"rivet_{k}", (x - 0.4, 6.6, 2.75), (x + 0.4, 7.4, 3.0), "eo_iron", tags={"base": 4.6})
    # 裏の握り（焦げた板に、革の帯と握り）
    m.box("strap_top", (-1, 1.5, -2.6), (1, 2.5, 0.6), "eo_iron", tags={"base": 3.0})
    m.box("strap_low", (-1, -2.5, -2.6), (1, -1.5, 0.6), "eo_iron", tags={"base": 3.0})
    m.box("grip", (-1, -2.5, -4.1), (1, 2.5, -2.6), "eo_leather", tags={"wrap": True})
    return m


def export_shield(repo):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(EmberPainter(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, SHIELD, m, tex, CREDIT, normal, blocking)
    print("wrote", SHIELD, "部品", len(m.elements))
    return {"label": "誓いの残り火", "rarity": "盾・ユニーク・Lv%d" % LEVEL,
            "note": "焦げた騎士の盾\n色あせた深紅の地に\n翼をひろげた\nワタリガラスの紋章\n（目だけ残り火）\n古い鉄のふちと鋲",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


# ================================================================ 持ち物の絵（16×16。enhance_icons.py で32×32に）

PAL = {
    # 剣
    "S": "#B9BDC2", "s": "#7D828A", "d": "#4A4E55", "I": "#565B63", "i": "#30333A", "R": "#9A282B", "r": "#66151A",
    "E": "#FFAE52", "L": "#694533", "l": "#42291D",
    # 遺品
    "W": "#F2F1EC", "w": "#C9CBCB", "g": "#E0B85A", "G": "#9C7A2E", "k": "#7D828A", "K": "#4A4E55", "b": "#7FB4E6",
    "B": "#3E6EA8", "p": "#E9DFC6", "P": "#B9AC8E", "o": "#A2774E", "O": "#6E4D30", "t": "#C2C6CB", "T": "#8E949C",
    "n": "#5A6068", "c": "#9A282B", "C": "#5E1418", "D": "#311E16", "m": "#8C8F94", "y": "#EADFC4", "Y": "#BBA987",
}


def seg_dist(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy)))
    return math.hypot(px - (ax + vx * t), py - (ay + vy * t)), t


def sword_icon_fn(px, py):
    """ななめの剣（切っ先が右上）。深紅の切れ端が鍔の右から垂れ、樋に残り火。"""
    # 柄頭
    if math.hypot(px - 2.6, py - 13.4) < 1.0:
        return "I"
    # 握り（革）と、握りの上の深紅
    d, t = seg_dist(px, py, 3.2, 12.8, 5.2, 10.8)
    if d < 0.75:
        return "R" if t > 0.6 else "L"
    # 鍔（刃と直角）
    d, t = seg_dist(px, py, 3.8, 8.6, 7.6, 12.4)
    if d < 0.7:
        return "i" if t > 0.5 else "I"
    # 垂れる深紅の布（鍔の右下から）
    d, t = seg_dist(px, py, 7.4, 12.6, 8.4, 15.4)
    if d < 0.7:
        return "r" if t > 0.6 else "R"
    # 刃（研いだ縁が明るい）と、樋の残り火
    d, t = seg_dist(px, py, 6.0, 10.0, 14.2, 1.8)
    width = 1.2 if t < 0.85 else 1.2 * (1.0 - (t - 0.85) / 0.15) + 0.35
    if d < width:
        cross = (px - 6.0) * (1.8 - 10.0) - (py - 10.0) * (14.2 - 6.0)
        if d < 0.45 and 0.25 < t < 0.8 and int((t - 0.25) * 12) % 2 == 0:
            return "E"
        if d > 0.75:
            return "S" if cross > 0 else "d"
        return "s"
    return None


RELIC_ART = {
    "oswald": """
................
............ww..
...........wWWw.
..........wWwWw.
.........wWwWw..
........wWwWw...
.......wWwWw....
......wWwWw.....
.....wWwWw......
....wWwWw.......
...wWwWw........
...wWw..........
..gG............
.gGg............
.Gg.............
................
""",
    "ilse": """
................
................
................
................
................
..kkkkkkkkkkk...
.ktttttbbtttttK.
.KttttbBBtttttK.
..KKKKKKKKKKKK..
....KtttttttK...
.....KKKKKKK....
................
................
................
................
................
""",
    "klaus": """
................
................
.....ggggg......
....gGGGGGg.....
...gGtttttGg....
...gGtTTTtGg....
...gGtTbTtGg....
...gGtTTTtGg....
...gGtttttGg....
....gGGGGGg.....
.....ggggg......
..kkkkkkkkkkk...
................
................
................
................
""",
    "dirk": """
................
................
...OOOOOOOOO....
..OoooooooooO...
..OoDDDDDDDoO...
..OoDyyyyyDoO...
..OoDyYYYyDoO...
..OoDyyyyyDoO...
..OoDDDDDDDoO...
..OoooooooooO...
..OOOOOOOOOOO...
...yyyyyyyyyy...
...YYYYYYYYYY...
................
................
................
""",
    "jonas": """
................
...........yyy..
..........yyyYY.
.........yyyYY..
........myyYY...
.......yymY.....
......yyyY......
.....yyY........
....ymY.........
...yyY..........
..yY............
..m.............
................
................
................
................
""",
    "bernd": """
................
................
.....tttttt.....
...ttTTTTTTtt...
..tTTTTTTTTTTt..
..tTnnnnnnnnTt..
..tttttttttttt..
..tTTTTTTTTTTt..
...tTnnnnnnTt...
...tttttttttt...
....tTTTTTTt....
.....tnnnnt.....
......tttt......
................
................
................
""",
    "harold": """
................
................
................
................
................
.ooooogggggoooo.
.OOOOOgDDDgOOOO.
.oooooggDggoooo.
.OOOOOgDDDgOOOO.
.ooooogggggoooo.
...........oo...
............oo..
.............O..
................
................
................
""",
    "erik": """
................
................
.....t.t.t......
....tTtTtTt.....
....tTtTtTt.....
....tTtTtTtt....
....tTTTTTTTt...
....tTTTTTTtT...
....tnnnnnnt....
....tTTTTTTt....
....tnnnnnnt....
....tTTTTTTt....
.....tttttt.....
................
................
................
""",
    "matthias": """
................
................
...tttttt.......
...tBBBBBt......
...tBBBWBBt.....
...tBBWWBBt.....
...tBWWBBBt.....
...tBBBBBt......
...tBBBBt.......
...tBBBt........
...tBBt.........
...tBt..........
...tt...........
................
................
................
""",
    "cedric": """
................
................
.....OoOoO......
....o.....o.....
...O.......O....
...o.......o....
...O.......O....
...o.......o....
....O.....O.....
.....oO.Oo......
.......o........
......ooo.......
......oOo.......
.......o........
................
................
""",
    "anselm": """
................
................
................
................
.......tt.......
.......tT.......
.......Tn.......
..tttttTnttttt..
.tTTTTTTTTTTTTt.
..nnnnnnnnnnnn..
.......oo.......
.......oO.......
.......oO.......
................
................
................
""",
}

KIT = IconKit(PAL)
KIT.add(SWORD + "_icon", "\n".join("".join((sword_icon_fn(x + 0.5, y + 0.5) or ".") for x in range(16)) for y in range(16)))
for _key, _art in RELIC_ART.items():
    KIT.add("knight_relic_" + _key, _art.strip("\n") + "\n")


def relic_models(repo):
    import json
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    for key in RELIC_ART:
        name = "knight_relic_" + key
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        with open(os.path.join(base, "models/item", name + ".json"), "w", encoding="utf-8") as fp:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}}, fp, indent=2)
            fp.write("\n")


def palette():
    return [("古い鋼・黒い鉄", [RAMPS["eo_steel"][i] for i in (2, 4, 6)] + [RAMPS["eo_iron"][i] for i in (2, 4)]),
            ("深紅のマント・こげ茶の革", [RAMPS["eo_crimson"][i] for i in (2, 4, 6)] + [RAMPS["eo_leather"][i] for i in (2, 4)]),
            ("焦げた面・ワタリガラス・残り火（光る）", [RAMPS["eo_char"][3], RAMPS["eo_char"][5], RAMPS["eo_raven"][2], RAMPS["eo_raven"][5],
                                           EMBER_GLOW[2], EMBER_GLOW[4]])]


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_ember_oath"
    os.makedirs(out, exist_ok=True)
    w, animations = build_sword()
    disp = java_display("sword")
    tex = export_geo_weapon(repo, w, animations, KIT.icon(SWORD + "_icon"), disp, EmberPainter, credit=CREDIT)
    tp, fp = hold_views(w.g, tex, disp)
    label = "誓いの残り火（片手剣）"
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "ember_oath_hold_sheet.png"), [(label, tp, fp)])
    relic_models(repo)
    from setsheet import make_set_sheet
    rows = [{"label": "誓いの残り火", "rarity": "片手剣・ユニーク・Lv%d" % LEVEL,
             "note": "くすんだ古い鋼の刃\n（刃こぼれ）\n樋に三つの残り火\n黒い鉄の鍔\n垂れる深紅の切れ端\n革を巻いた握り",
             "model": w.g, "tex": tex, "icon": KIT.icon(SWORD + "_icon")},
            export_shield(repo)]
    make_set_sheet(os.path.join(repo, "docs", "gear", "ember_oath_sheet.png"), "誓いの残り火（23章のユニーク）",
                   "ユニーク・ナイト・Lv%d｜12月7日【補完】：19日目、ガルドの依頼「団員の名前」を最初に終えた人にガルドが託す" % LEVEL,
                   rows, palette=palette())
    KIT.contact_sheet(os.path.join(repo, "docs", "gear", "knight_relics_sheet.png"),
                      [SWORD + "_icon"] + ["knight_relic_" + k for k in RELIC_ART])
    import shutil
    for name in ("ember_oath_sheet.png", "ember_oath_hold_sheet.png", "knight_relics_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
