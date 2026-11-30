"""鍛鉄シリーズ（12階「溶岩の工房」の職業ごとの装備。コモン）と、12階のボスのレア「炉心の槌剣」の見た目（12月1日【補完】）。

  python3 tools/artgen/make_forged_iron_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（12階の工房から）：**鍛鉄**（灰黒の鉄に、丸い槌目。刃は磨いて明るい）・**銅**の帯と鋲（ところどころ緑青）・
**冷却材の青**のガラス・**白く焼けた金**（溶けた鉄。武器の光る所）・工房の**革**の前掛け・**番犬の牙**・**鋳型の砂**。
12階のテーマ「二人打ち」「結びの鍛造」「双つの炉」を形に入れる。11階の灼鋼シリーズ（青黒い鋼と赤橙の熱の筋・黒曜石・青い回路）と
見分けがつくよう、色と形を変えた。防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・浮かぶ部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝双打剣：金床の形の鍔の剣。刃の左右に浮かぶ二つの小槌が、0.8秒（双つの炉の拍）ごとに、かわるがわる刃を打つ
              金床大剣：大きな金床の鍔。刃のまわりを上り下りして回る火花の輪と、二つの槌
  ウィザード＝鋳型の書（魔導書）：鋳型の鉄板の表紙。ページを溶けた金の文字が走り、上に浮かぶるつぼが、ときどき傾いて光る湯を注ぐ
  ヒーラー  ＝冷鈴杖：銅の籠の中で揺れる冷却材の青い光の玉・下がる二つの鍛鉄の鈴・まわりをめぐる青いしずく
  アーチャー＝歯車弓：握りの上と下で回る銅の歯車・腕の先の滑車・金色に光る弦
  ローグ    ＝火花刃：番犬の牙のような刻みと、白く焼けて光る刃のふち。手のまわりをめぐる火花
  モンク    ＝ふいご籠手：金床の面の拳。手首の小さなふいごが拍ごとに息をし、継ぎ目が白く光る。まわりをめぐる火の粉
炉心の槌剣（エピック）は、巨人の大槌の頭を鍔にした両手剣。鍔の窓の炉心が脈を打ち、両はしの炉の口に火がゆらめき、刃のうしろを
溶けた鉄の輪が回る。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/forged_iron.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, hsh, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)

CREDIT = "AMEMARU: 鍛鉄シリーズ（12月1日。tools/artgen/make_forged_iron_gear.py で生成）"
PREFIX = "forged_iron"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "fi_iron": ramp("#18181B", "#232327", "#303035", "#3F3F45", "#525259", "#6A6A72", "#8C8C94"),
    "fi_copper": ramp("#3A1C0E", "#552A14", "#743A1C", "#965026", "#B66834", "#D2884E", "#EAB080"),
    "fi_coolant": ramp("#0C2634", "#123E56", "#1A5C7E", "#247EA6", "#3EA2CC", "#72C6E8", "#BEEAFA"),
    "fi_leather": ramp("#24160C", "#341F12", "#472C1A", "#5C3B23", "#734D2F", "#8C623E", "#A87C52"),
    "fi_soot": ramp("#121110", "#1C1A18", "#272421", "#34302C", "#433E39", "#544E48", "#69625A"),
    "fi_white": ramp("#A6A298", "#BEBAB0", "#D4D0C6", "#E4E0D8", "#EEEBE4", "#F7F5F0", "#FFFEFB"),
    "fi_fang": ramp("#6E5E46", "#8A785C", "#A69476", "#C0B090", "#D8CAAC", "#EAE0C8", "#F8F4E8"),
    "fi_mold": ramp("#3E382E", "#524A3E", "#686050", "#7E7462", "#948A76", "#ACA28C", "#C6BCA6"),
    "fi_foil": ramp("#6A3A18", "#8A5226", "#A86C34", "#C48846", "#DCA45C", "#ECC07C", "#F8DCA8"),
    "fi_ember": ramp("#4A1806", "#6A240A", "#8E340E", "#B44A14", "#D2621E", "#EA8030", "#FAA650"),
})
PATINA = hexc("#4E9C8A")
# 光る所の色（光の絵にそのまま写す）
HOT_GLOW = ramp("#C86A16", "#E8922A", "#FFBA44", "#FFD676", "#FFEBB0", "#FFFAE6")
COOL_GLOW = ramp("#1A6CA0", "#2A90C8", "#46B2E6", "#7ACCF4", "#B2E6FC", "#E6F8FF")
CORE_GLOW = ramp("#B0360A", "#DC5614", "#FF7E26", "#FFA848", "#FFD08A", "#FFF0D2")


def mix(a, b, t):
    return tuple(int(round(a[k] * (1.0 - t) + b[k] * t)) for k in range(3))


def glow_pick(r, tone):
    return r[max(0, min(len(r) - 1, int(round(tone))))]


def plane_uv(c):
    """面の上の2つの軸（面の向きで選ぶ。隣の面とつながる位置）。"""
    q, n = c.p, c.n
    if abs(n[2]) > 0.6:
        return q[0], q[1]
    if abs(n[0]) > 0.6:
        return q[2], q[1]
    return q[0], q[2]


class ForgedPaint:
    """鍛鉄シリーズの塗り方（防具と武器で共通）。"""

    def dimples(self, c, cell=2.6):
        """槌目：丸いくぼみ（まん中が暗く、ふちが明るい）。くぼみの場所はモデルの中の位置で決める（隣の面とつながる）。"""
        u, v = plane_uv(c)
        iu, iv = math.floor(u / cell), math.floor(v / cell)
        best = 9.0
        for du in (-1, 0, 1):
            for dv in (-1, 0, 1):
                cu, cv = iu + du, iv + dv
                px = (cu + 0.2 + 0.6 * hsh(cu, cv, 801)) * cell
                py = (cv + 0.2 + 0.6 * hsh(cu, cv, 802)) * cell
                best = min(best, math.hypot(u - px, v - py))
        if best < 0.5:
            return -0.75
        if best < 1.0:
            return 0.35
        return 0.0

    def copper_edge(self, c, col):
        """tags の trim_cu：面の下のふちを銅に（肩当てなど）。"""
        if c.el.tags.get("trim_cu") and c.face.d not in ("up", "down") and c.edge_dist()["bottom"] == 0:
            return pick(RAMPS["fi_copper"], 4.0 + self.bevel(c, up=0.8, down=0.6))
        return col

    def paint_fi_iron(self, c):
        """鍛鉄：灰黒の鉄に丸い槌目。polish（磨いた刃・面）は明るく、槌目なし。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 3.2) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 811) - 0.5) * 0.3 \
            + (self.blob(c, 2.0, 812 + self.eid(c)) - 0.5) * 0.25
        if tags.get("polish"):
            tone += 0.4 + (0.3 if self.tex(c, 813) > 0.85 else 0.0)
        elif side or tags.get("dimple_top"):
            tone += self.dimples(c)
        tone += self.wrap(c)
        col = pick(RAMPS["fi_iron"], tone)
        d = c.edge_dist()
        if tags.get("frame") and side and c.W >= 4 and c.H >= 4 and min(d["left"], d["right"], d["top"], d["bottom"]) == 0:
            col = pick(RAMPS["fi_copper"], 3.8 + self.bevel(c, up=1.0, down=0.8))
        if tags.get("mold") and c.face.d in ("front", "back") and c.W >= 5 and c.H >= 7:
            col = self.mold_relief(c, col)
        if tags.get("rivets_cu") and side and c.W >= 3 and c.H >= 3 and (c.i, c.j) in ((0, 0), (c.W - 1, 0), (0, c.H - 1),
                                                                                       (c.W - 1, c.H - 1)):
            col = pick(RAMPS["fi_copper"], 4.6)
        return self.copper_edge(c, col)

    def mold_relief(self, c, col):
        """鋳型の表紙の浮き彫り：内側の溝の枠と、まん中の金床の形（溝は暗く、上のふちが明るい）。"""
        i, j, W, H_ = c.i, c.j, c.W, c.H
        inner = (i in (1, W - 2) and 1 <= j <= H_ - 2) or (j in (1, H_ - 2) and 1 <= i <= W - 2)
        cx = (W - 1) / 2.0
        top = H_ // 2 - 1
        anvil = (j == top and abs(i - cx) <= 2.0) or (j == top + 1 and abs(i - cx) <= 0.6) or (j == top + 2 and abs(i - cx) <= 1.5)
        if inner or anvil:
            return pick(RAMPS["fi_iron"], 1.4)
        return col

    def paint_fi_copper(self, c):
        """銅：明るい面取り。studs で鋲、lines で彫りの線。ところどころに緑青（patina: False で無し）。"""
        tags = c.el.tags
        tone = tags.get("base", 3.9) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 821) - 0.5) * 0.25
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.8
        if tags.get("studs") and c.face.d not in ("up", "down") and (c.i + 1) % 3 == 0 and c.j == c.H // 2:
            tone += 1.6
        col = pick(RAMPS["fi_copper"], tone)
        # 緑青は、大きな面にだけ、ところどころ（小さな部品に出ると、まだらに大きく見える）
        if tags.get("patina", True) and c.W * c.H >= 8 and self.tex(c, 822) > 0.95:
            col = mix(col, PATINA, 0.45)
        return col

    def paint_fi_leather(self, c):
        """工房の革：まだらと、folds（ふいごのひだ）・stitch（ふちの明るい縫い目）。"""
        tags = c.el.tags
        tone = tags.get("base", 3.4) + (self.tex(c, 831) - 0.5) * 0.35 + (self.blob(c, 2.0, 832) - 0.5) * 0.18 \
            + self.bevel(c, up=0.8, down=0.9) + self.wrap(c)
        if tags.get("folds") and c.face.d not in ("up", "down") and c.j % 2 == 0:
            tone -= 1.1
        col = pick(RAMPS["fi_leather"], tone)
        d = c.edge_dist()
        if tags.get("stitch") and c.face.d in ("front", "back") and (c.i + c.j) % 2 == 0 \
                and (d["left"] == 1 or d["right"] == 1 or d["bottom"] == 1) and min(d["left"], d["right"], d["bottom"]) >= 1:
            col = pick(RAMPS["fi_fang"], 3.6)
        return col

    def paint_fi_soot(self, c):
        return self.cloth(c, "fi_soot", c.el.tags.get("base", 3.0))

    def paint_fi_white(self, c):
        return self.cloth(c, "fi_white", c.el.tags.get("base", 4.6))

    def paint_fi_ember(self, c):
        return self.cloth(c, "fi_ember", c.el.tags.get("base", 3.8))

    def paint_fi_glass(self, c):
        """冷却材のガラス（防具なので光らない）：ふちが暗く、まん中が明るい。左上に光の点。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = 2.6 + edge * 1.3 + (1.4 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0)
        return pick(RAMPS["fi_coolant"], tone)

    def paint_fi_cool(self, c):
        """光る冷却材の青（武器の光る部品）。"""
        tone = c.el.tags.get("base", 2.2) + self.bevel(c, up=1.2, down=0.6) + (self.tex(c, 841) - 0.5) * 0.6
        return glow_pick(COOL_GLOW, tone)

    def paint_fi_hot(self, c):
        """光る白く焼けた金（刃の芯・弦・火花・溶けた湯）。"""
        tone = c.el.tags.get("base", 2.4) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 842) - 0.5) * 0.5
        return glow_pick(HOT_GLOW, tone)

    def paint_fi_core(self, c):
        """炉心：まん中が明るい赤橙（光る）。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 1.6) + inner * 1.3 + (self.tex(c, 843) - 0.5) * 0.5
        return glow_pick(CORE_GLOW, tone)

    def paint_fi_fang(self, c):
        """番犬の牙：象牙色。根もとが少し暗い。"""
        tone = c.el.tags.get("base", 4.4) + self.bevel(c, up=1.0, down=0.9) + (self.tex(c, 851) - 0.5) * 0.3
        if c.face.d not in ("up", "down") and c.edge_dist()["top"] == 0:
            tone -= 0.7
        return pick(RAMPS["fi_fang"], tone)

    def paint_fi_mold(self, c):
        """鋳型の砂：細かい粒。sigil（帽子の印）で、まん中に金床の形の型。"""
        tags = c.el.tags
        tone = tags.get("base", 3.4) + self.bevel(c, up=1.0, down=0.9) + (self.tex(c, 861) - 0.5) * 0.5
        r = self.tex(c, 862)
        if r < 0.08:
            tone -= 0.9
        elif r > 0.94:
            tone += 0.7
        if tags.get("sigil") and c.face.d in ("front", "back") and c.W >= 3 and c.H >= 3:
            # 金床の形の型（顔の行・腰の点・台の行）
            i, j, mid = c.i, c.j, c.W // 2
            if j == 0 or (j == 1 and i == mid) or (j == 2 and abs(i - mid) <= 1 and c.W > 3):
                tone -= 1.6
        return pick(RAMPS["fi_mold"], tone)

    def paint_fi_foil(self, c):
        """ページ：薄い銅の箔。ふちが少し暗い。stack で紙の重なりの線。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = 4.2 + (self.tex(c, 871) - 0.5) * 0.4 - (0.9 if edge == 0 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and c.el.tags.get("stack"):
            tone = 3.4 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["fi_foil"], tone)

    def paint_fi_rune(self, c):
        """ページの上の溶けた金の文字（光る。文字のない所は透明）：小さな円と、短い横線の行。"""
        if c.face.d not in ("front", "back"):
            return None
        i, j = c.i, c.j
        row = j % 3
        if row == 1 and 0 < i < c.W - 1 and (i * 5 + j * 7 + self.eid(c)) % 4 != 0:
            return HOT_GLOW[2 + (i + j) % 2]
        if row == 2 and (i + self.eid(c)) % 3 == 1:
            return HOT_GLOW[1]
        return None


class ForgedArmorPainter(ForgedPaint, RyumonPaint, ArmorPainter):
    pass


class ForgedWeaponPainter(ForgedPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def hammer(w, bone, name, head, pivot, head_len=3, head_size=2, handle_mat="fi_leather"):
    """浮かぶ小槌：pivot（柄のはし。Java の座標）から head（頭のまん中）へ柄がのび、頭は柄に直角。頭の打つ面が刃の方を向く。"""
    hx, hy = head
    px, py = pivot
    dx, dy = px - hx, py - hy
    ang = math.degrees(math.atan2(dy, dx))
    length = math.hypot(dx, dy)
    mid = ((hx + px) / 2.0, (hy + py) / 2.0, 8.0)
    w.centered(bone, f"{name}_handle", mid, (1, int(round(length - 1.0)), 1), handle_mat, inflate=-0.15, rot_deg=ang - 90.0,
               axis="z", tags={"wrap": True, "base": 3.0})
    w.centered(bone, f"{name}_head", (hx, hy, 8.0), (head_len, head_size, head_size), "fi_iron", inflate=-0.1, rot_deg=ang - 90.0,
               axis="z", tags={"base": 3.4})
    w.centered(bone, f"{name}_band", (px + (hx - px) * 0.85, py + (hy - py) * 0.85, 8.0), (1, 1, 1), "fi_copper", inflate=0.05,
               rot_deg=ang - 90.0, axis="z")


def strikes(left, right, length=0.8, wind=24, hit=6):
    """二つの小槌がかわるがわる打つ（左は拍の頭、右は裏の拍。length 秒で1回ずつ）。左の小槌は +z の回転で刃の方へ動く。"""
    h = length / 2.0
    return {
        left: {"rotation": {"0.0": [0, 0, 0], "%.2f" % (h * 0.5): [0, 0, -wind], "%.2f" % (h * 0.8): [0, 0, hit],
                            "%.2f" % h: [0, 0, 0], "%.2f" % length: [0, 0, 0]}},
        right: {"rotation": {"0.0": [0, 0, 0], "%.2f" % h: [0, 0, 0], "%.2f" % (h * 1.5): [0, 0, wind],
                             "%.2f" % (h * 1.8): [0, 0, -hit], "%.2f" % length: [0, 0, 0]}},
    }


def repeat(bones, period, n):
    """period 秒の動き（骨 → 種類 → 時刻 → 値）を n 回くり返す（長い idle の中で、拍の動きを続ける）。"""
    out = {}
    for bone, channels in bones.items():
        out[bone] = {}
        for channel, frames in channels.items():
            rep = {}
            for k in range(n):
                for t, v in frames.items():
                    if k > 0 and float(t) == 0.0:
                        continue
                    rep["%.2f" % (float(t) + period * k)] = v
            out[bone][channel] = rep
    return out


def flash(t_hit, length, big=1.6):
    """打った瞬間だけ火花が見える（ふだんはとても小さく）。"""
    tiny = [0.01, 0.01, 0.01]
    keys = {"0.0": tiny, "%.2f" % max(0.0, t_hit - 0.02): tiny, "%.2f" % t_hit: [big, big, big],
            "%.2f" % min(length, t_hit + 0.14): tiny, "%.2f" % length: tiny}
    return {"scale": keys}


def build_sword():
    """双打剣：金床の形の鍔（左へ角）。刃の芯が白く焼けて光る。刃の左右の二つの小槌が、0.8秒ごとにかわるがわる刃を打つ。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("ham_l", (2.0, 18.0, 8), parent="root")
    w.bone("ham_r", (14.0, 21.0, 8), parent="root")
    w.bone("spark_l", (6.0, 12.6, 8), parent="root")
    w.bone("spark_r", (10.0, 15.6, 8), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "fi_copper", inflate=-0.2)
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "fi_leather", inflate=0.12, tags={"wrap": True})
    # 金床の鍔：腰・顔・左の角・右のかかと
    w.box("root", "anvil_waist", (6.5, 4, 7), (3, 1, 2), "fi_iron", inflate=-0.05, tags={"base": 3.0})
    w.box("root", "anvil_face", (5, 5, 7), (7, 1, 2), "fi_iron", inflate=-0.05, tags={"base": 3.8, "polish": True})
    w.box("root", "anvil_horn", (3.5, 5, 7.5), (2, 1, 1), "fi_iron", inflate=-0.15, tags={"base": 3.8, "polish": True})
    w.box("root", "anvil_horn_tip", (2.6, 5.15, 7.5), (1, 1, 1), "fi_iron", inflate=-0.3, tags={"base": 4.2, "polish": True})
    w.box("root", "anvil_heel", (12, 5, 7), (1, 1, 2), "fi_iron", inflate=-0.1, tags={"base": 3.4})
    w.box("root", "anvil_band", (6.4, 4.2, 6.9), (3, 1, 2), "fi_copper", inflate=-0.25, tags={"studs": True})
    # 刃と、白く焼けた芯（芯は刃より少し厚い）
    w.box("root", "blade", (6, 6, 7.5), (4, 15, 1), "fi_iron", inflate=-0.2, tags={"base": 3.9, "polish": True})
    w.box("root", "core", (7.5, 7, 7.5), (1, 13, 1), "fi_hot", inflate=-0.1, glow=True)
    w.box("root", "tip_0", (6.5, 21, 7.5), (3, 1, 1), "fi_iron", inflate=-0.2, tags={"base": 4.1, "polish": True})
    w.box("root", "tip_1", (7, 22, 7.5), (2, 1, 1), "fi_iron", inflate=-0.22, tags={"base": 4.4, "polish": True})
    w.box("root", "tip_2", (7.5, 23, 7.5), (1, 1, 1), "fi_iron", inflate=-0.26, tags={"base": 4.7, "polish": True})
    # 二つの小槌（柄のはしを中心に振る。打つ面は刃のふちのすぐそば）
    hammer(w, "ham_l", "ham_l", (4.1, 12.6), (2.0, 18.0))
    hammer(w, "ham_r", "ham_r", (11.9, 15.6), (14.0, 21.0))
    w.box("spark_l", "spark", (5.5, 12.1, 7.5), (1, 1, 1), "fi_hot", inflate=-0.1, glow=True, tags={"base": 4.0})
    w.box("spark_r", "spark", (9.5, 15.1, 7.5), (1, 1, 1), "fi_hot", inflate=-0.1, glow=True, tags={"base": 4.0})
    idle = strikes("ham_l", "ham_r")
    idle["spark_l"] = flash(0.32, 0.8)
    idle["spark_r"] = flash(0.72, 0.8)
    use = {"ham_l": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, -32], "0.25": [0, 0, 6], "0.6": [0, 0, 0]}},
           "ham_r": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, 32], "0.25": [0, 0, -6], "0.6": [0, 0, 0]}},
           "spark_l": flash(0.25, 0.6, big=2.4), "spark_r": flash(0.25, 0.6, big=2.4)}
    return w, anim(w.name, 0.8, idle, 0.6, use)


def build_greatsword():
    """金床大剣：大きな金床の鍔。刃の芯が白く焼けて光る。刃のまわりを、上り下りしながら回る火花の輪と、交互に打つ二つの槌。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("ring", (8, 19, 8), parent="root")
    w.bone("ham_l", (0.9, 25.0, 8), parent="root")
    w.bone("ham_r", (15.1, 29.0, 8), parent="root")
    w.bone("spark_l", (5.5, 18.0, 8), parent="root")
    w.bone("spark_r", (10.5, 22.0, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "fi_copper", inflate=-0.15)
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "fi_leather", inflate=0.12, tags={"wrap": True})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "fi_copper", inflate=-0.2)
    # 金床の鍔：台・腰・顔・左の角・右のかかと
    w.box("root", "anvil_foot", (5, 7, 6.5), (6, 1, 3), "fi_iron", inflate=-0.05, tags={"base": 2.8})
    w.box("root", "anvil_waist", (6.5, 8, 7), (3, 1, 2), "fi_iron", tags={"base": 3.0})
    w.box("root", "anvil_face", (3.5, 9, 6.5), (9, 2, 3), "fi_iron", inflate=-0.05, tags={"base": 3.6, "polish": True})
    w.box("root", "anvil_horn", (1.5, 9.5, 7), (2, 1, 2), "fi_iron", inflate=-0.12, tags={"base": 3.9, "polish": True})
    w.box("root", "anvil_horn_tip", (0.5, 9.7, 7.5), (1, 1, 1), "fi_iron", inflate=-0.25, tags={"base": 4.2, "polish": True})
    w.box("root", "anvil_heel", (12.5, 9, 7), (1, 2, 2), "fi_iron", inflate=-0.05, tags={"base": 3.3})
    w.box("root", "anvil_band", (5.4, 7.2, 6.4), (5, 1, 3), "fi_copper", inflate=-0.25, tags={"studs": True})
    # 刃・明るいふち・白く焼けた芯
    w.box("root", "blade", (5.5, 11, 7.5), (5, 18, 1), "fi_iron", inflate=-0.1, tags={"base": 3.7, "polish": True})
    w.box("root", "edge_l", (5.5, 11, 7.5), (1, 18, 1), "fi_iron", inflate=-0.05, tags={"base": 4.6, "polish": True})
    w.box("root", "edge_r", (9.5, 11, 7.5), (1, 18, 1), "fi_iron", inflate=-0.05, tags={"base": 4.6, "polish": True})
    w.box("root", "core", (7.5, 12, 7.5), (1, 16, 1), "fi_hot", inflate=0.08, glow=True)
    w.box("root", "tip_0", (6.5, 29, 7.5), (3, 1, 1), "fi_iron", inflate=-0.1, tags={"base": 4.1, "polish": True})
    w.box("root", "tip_1", (7, 30, 7.5), (2, 1, 1), "fi_iron", inflate=-0.15, tags={"base": 4.4, "polish": True})
    w.box("root", "tip_2", (7.5, 31, 7.5), (1, 1, 1), "fi_iron", inflate=-0.22, tags={"base": 4.7, "polish": True})
    # 火花の輪（刃のまわりを水平に回る）
    for k in range(8):
        a = math.radians(45 * k)
        w.centered("ring", f"spark_{k}", (8 + math.sin(a) * 4.6, 19 + (0.6 if k % 2 else -0.6), 8 + math.cos(a) * 4.6), (1, 1, 1),
                   "fi_hot", inflate=-0.2, glow=True, tags={"base": 3.2 + (k % 3) * 0.6})
    # 二つの槌
    hammer(w, "ham_l", "ham_l", (3.4, 18.0), (0.9, 25.0), head_len=4, head_size=3)
    hammer(w, "ham_r", "ham_r", (12.6, 22.0), (15.1, 29.0), head_len=4, head_size=3)
    w.box("spark_l", "spark", (5.0, 17.5, 7.5), (1, 1, 1), "fi_hot", inflate=0.0, glow=True, tags={"base": 4.0})
    w.box("spark_r", "spark", (10.0, 21.5, 7.5), (1, 1, 1), "fi_hot", inflate=0.0, glow=True, tags={"base": 4.0})
    idle = strikes("ham_l", "ham_r", wind=20, hit=5)
    idle["spark_l"] = flash(0.32, 0.8)
    idle["spark_r"] = flash(0.72, 0.8)
    # 輪は 3.2 秒（拍の4つぶん）で1回まわり、刃にそって上り下りする。槌の 0.8 秒の動きは4回くり返す
    idle_long = repeat(idle, 0.8, 4)
    idle_long["ring"] = {"rotation": {"0.0": [0, 0, 0], "1.60": [0, 180, 0], "3.20": [0, 360, 0]},
                         "position": {"0.0": [0, -4, 0], "1.60": [0, 5, 0], "3.20": [0, -4, 0]}}
    use = {"ham_l": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, -28], "0.25": [0, 0, 5], "0.6": [0, 0, 0]}},
           "ham_r": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, 28], "0.25": [0, 0, -5], "0.6": [0, 0, 0]}},
           "spark_l": flash(0.25, 0.6, big=2.6), "spark_r": flash(0.25, 0.6, big=2.6),
           "ring": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 540, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.2": [1.45, 1.2, 1.45], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 3.2, idle_long, 0.6, use)


def build_grimoire():
    """鋳型の書（杖から魔導書）：鋳型の鉄板の表紙（銅のふちと、浮き彫りの金床）。ページは薄い銅の箔で、溶けた金の文字が光る。
    上に浮かぶるつぼが、ときどき傾いて光る湯を本へ注ぐ。まわりを溶けた金のしずくがめぐる。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    w.bone("drops", GRIMOIRE_C, parent="book")
    w.bone("crucible", (8.0, 16.5, 6.0), parent="book")
    w.bone("stream", (9.9, 16.0, 6.0), parent="book")
    # 表紙（裏が +z）と背
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "fi_iron", tags={"frame": True, "mold": True, "base": 3.0})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "fi_iron", tags={"frame": True, "mold": True, "base": 3.0})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "fi_copper", inflate=0.05, tags={"lines": True})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "fi_copper", inflate=0.08)
    # 裏の冷却材のガラスと、銅の留め輪
    w.box("book", "glass", (7, 7.5, 9), (2, 2, 1), "fi_cool", inflate=0.05, glow=True)
    w.box("book", "glass_ring", (6.5, 7, 9), (3, 3, 1), "fi_copper", inflate=-0.1)
    # ページ（銅の箔）と、溶けた金の文字
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "fi_foil", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "fi_foil", tags={"stack": True})
    w.box("book", "runes_l", (3, 4.5, 6.85), (5, 8, 0), "fi_rune", glow=True)
    w.box("book", "runes_r", (8, 4.5, 6.85), (5, 8, 0), "fi_rune", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "fi_foil")
    # るつぼ：鋳型の砂の器・銅の帯・口・上の溶けた湯
    w.box("crucible", "cup", (6.5, 15, 4.5), (3, 3, 3), "fi_mold", inflate=-0.1, tags={"base": 3.2})
    w.box("crucible", "cup_band", (6.5, 16.2, 4.5), (3, 1, 3), "fi_copper", inflate=0.05)
    w.box("crucible", "lip", (9.4, 17.0, 5.5), (1, 1, 1), "fi_mold", inflate=-0.1, tags={"base": 3.6})
    w.box("crucible", "melt", (6.5, 17.95, 4.5), (3, 0, 3), "fi_hot", glow=True, tags={"base": 3.4})
    # 注ぐ湯（ふだんはとても小さい。注ぐときだけ、口から本へのびる）
    w.box("stream", "pour", (9.4, 10.5, 5.5), (1, 6, 1), "fi_hot", inflate=-0.25, glow=True, tags={"base": 3.6})
    # まわりをめぐる、溶けた金のしずく
    for k in range(8):
        a = math.radians(45 * k)
        x = GRIMOIRE_C[0] + math.sin(a) * 9.5
        z = GRIMOIRE_C[2] + math.cos(a) * 9.5
        y = GRIMOIRE_C[1] + (0.9 if k % 2 else -0.9)
        w.centered("drops", f"drop_{k}", (x, y, z), (1, 1, 1), "fi_hot", inflate=-0.15, glow=True, tags={"base": 2.8 + (k % 3) * 0.5})
    tiny = [1, 0.01, 1]
    idle = {
        "book": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}},
        "drops": spin("y", 6.0),
        "page": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                              "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}},
        # るつぼは 2.0〜3.0 秒に傾いて注ぐ（口が下がる向き）
        "crucible": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 0], "2.4": [0, 0, -38], "2.9": [0, 0, -38], "3.3": [0, 0, 0],
                                  "6.0": [0, 0, 0]}},
        "stream": {"scale": {"0.0": tiny, "2.35": tiny, "2.45": [1, 1, 1], "2.85": [1, 1, 1], "2.95": tiny, "6.0": tiny}},
    }
    use = {
        "drops": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                  "scale": {"0.0": [1, 1, 1], "0.2": [1.25, 1.25, 1.25], "0.7": [1, 1, 1]}},
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "crucible": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, -45], "0.5": [0, 0, -45], "0.7": [0, 0, 0]}},
        "stream": {"scale": {"0.0": tiny, "0.12": tiny, "0.18": [1, 1, 1], "0.5": [1, 1, 1], "0.56": tiny, "0.7": tiny}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """冷鈴杖：鍛鉄の柄の先の銅の籠で、冷却材の青い光の玉が揺れる。籠のわきから二つの鍛鉄の鈴が下がり、まわりを青いしずくがめぐる。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("orb", (8, 21, 8), parent="root")
    w.bone("drops", (8, 21, 8), parent="root")
    w.bone("bells", (8, 18, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "fi_copper", inflate=-0.3)
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 24, 1), "fi_iron", inflate=-0.05, tags={"base": 3.4})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "fi_leather", inflate=-0.3, tags={"wrap": True})
    w.box("root", "collar", (7, 16, 7), (2, 2, 2), "fi_copper", inflate=-0.15, tags={"studs": True})
    # 銅の籠：下の輪・四本の柱・上のふた・てっぺん
    w.box("root", "cage_floor", (6, 18, 6), (4, 1, 4), "fi_copper", inflate=-0.1, tags={"lines": True})
    for k, (x, z) in enumerate(((6, 6), (9, 6), (6, 9), (9, 9))):
        w.box("root", f"cage_bar_{k}", (x, 19, z), (1, 4, 1), "fi_copper", inflate=-0.2)
    w.box("root", "cage_roof", (6, 23, 6), (4, 1, 4), "fi_copper", inflate=-0.1)
    w.box("root", "finial", (7.5, 24, 7.5), (1, 1, 1), "fi_copper", inflate=-0.1)
    w.box("orb", "orb", (7, 20, 7), (2, 2, 2), "fi_cool", inflate=0.1, glow=True, tags={"base": 3.0})
    # 二つの鈴（腕の先から下がる）
    for side, x0 in (("l", 4.5), ("r", 11.5)):
        w.centered("bells", f"arm_{side}", ((x0 + 8) / 2.0, 17.5, 8), (4, 1, 1), "fi_iron", inflate=-0.2, tags={"base": 3.6})
        w.centered("bells", f"cord_{side}", (x0, 16.8, 8), (1, 1, 1), "fi_copper", inflate=-0.35)
        w.centered("bells", f"bell_{side}", (x0, 15.6, 8), (2, 2, 2), "fi_iron", inflate=-0.05, tags={"base": 3.9, "polish": True})
        w.centered("bells", f"lip_{side}", (x0, 14.45, 8), (2, 1, 2), "fi_iron", inflate=0.12, tags={"base": 3.3})
        w.centered("bells", f"clapper_{side}", (x0, 13.8, 8), (1, 1, 1), "fi_cool", inflate=-0.3, glow=True)
    # 青いしずく（籠のまわりをめぐる）
    for k in range(6):
        a = math.radians(60 * k)
        w.centered("drops", f"drop_{k}", (8 + math.sin(a) * 4.6, 21 + (0.8 if k % 2 else -0.8), 8 + math.cos(a) * 4.6), (1, 1, 1),
                   "fi_cool", inflate=-0.15, glow=True, tags={"base": 2.6 + (k % 2) * 0.8})
    idle = {"orb": {"position": {"0.0": [0, -0.3, 0], "1.0": [0, 0.4, 0], "2.0": [0, -0.3, 0], "3.0": [0, 0.4, 0], "4.0": [0, -0.3, 0]},
                    "rotation": {"0.0": [0, 0, 0], "2.0": [0, 180, 0], "4.0": [0, 360, 0]}},
            "drops": spin("y", 4.0),
            "bells": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 3], "2.0": [0, 0, 0], "3.0": [0, 0, -3], "4.0": [0, 0, 0]}}}
    use = {"drops": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 360, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.1, 1.3], "0.8": [1, 1, 1]}},
           "orb": {"scale": {"0.0": [1, 1, 1], "0.15": [1.45, 1.45, 1.45], "0.8": [1, 1, 1]}},
           "bells": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, 10], "0.35": [0, 0, -8], "0.55": [0, 0, 4], "0.8": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.8, use)


def gear(w, bone, name, center, radius=1.9, teeth=8, z=8.0):
    """銅の歯車（弓の面と同じ向きの板）：まわりの歯と、まん中の軸。"""
    cx, cy = center
    for k in range(teeth):
        a = math.radians(360.0 / teeth * k)
        w.centered(bone, f"{name}_tooth_{k}", (cx + math.cos(a) * radius, cy + math.sin(a) * radius, z), (1, 1, 1), "fi_copper",
                   inflate=-0.12, rot_deg=360.0 / teeth * k, axis="z", tags={"base": 4.0})
    for k in range(4):
        a = math.radians(90 * k + 45)
        w.centered(bone, f"{name}_rim_{k}", (cx + math.cos(a) * radius * 0.62, cy + math.sin(a) * radius * 0.62, z), (2, 1, 1),
                   "fi_copper", inflate=-0.2, rot_deg=90 * k + 45 + 90, axis="z", tags={"base": 3.4})
    w.centered(bone, f"{name}_hub", (cx, cy, z), (1, 1, 1), "fi_iron", inflate=0.05, tags={"base": 4.0, "polish": True})


def build_bow():
    """歯車弓：鍛鉄の腕。握りの上と下で銅の歯車が回り、腕の先の銅の滑車を通る弦が金色に光る。弦の位置と持ち方は灼鋼の弓と同じ。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("gear_t", (6.3, 6.6, 8), parent="root")
    w.bone("gear_b", (6.3, -1.6, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "fi_leather", inflate=-0.1, tags={"wrap": True})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "fi_copper", inflate=-0.05)
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "fi_copper", inflate=-0.05)
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "fi_hot", inflate=-0.1, glow=True)
    segs = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))
    for k, (y0, h, x) in enumerate(segs):
        w.box("upper", f"limb_{k}", (x - 0.5, y0, 7.5), (1, h, 1), "fi_iron", inflate=0.15, tags={"base": 3.4})
        w.box("lower", f"limb_{k}", (x - 0.5, 5 - y0 - h, 7.5), (1, h, 1), "fi_iron", inflate=0.15, tags={"base": 3.4})
        # 腕の背の、段ごとの銅の帯
        w.box("upper", f"band_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "fi_copper", inflate=0.08)
        w.box("lower", f"band_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "fi_copper", inflate=0.08)
    # 腕の先の滑車（弦が通る）
    w.centered("upper", "pulley", (10.4, 20.6, 8.0), (2, 2, 1), "fi_copper", inflate=-0.15, tags={"base": 4.1})
    w.centered("upper", "pulley_hub", (10.4, 20.6, 8.0), (1, 1, 1), "fi_iron", inflate=0.08, tags={"polish": True})
    w.centered("lower", "pulley", (10.4, -15.6, 8.0), (2, 2, 1), "fi_copper", inflate=-0.15, tags={"base": 4.1})
    w.centered("lower", "pulley_hub", (10.4, -15.6, 8.0), (1, 1, 1), "fi_iron", inflate=0.08, tags={"polish": True})
    # 握りの上と下の歯車（弓の背の側）
    gear(w, "gear_t", "gear_t", (6.3, 6.6))
    gear(w, "gear_b", "gear_b", (6.3, -1.6))
    # 金色に光る弦（x 10.75〜11.0。灼鋼の弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "fi_hot", inflate=-0.38, glow=True, tags={"base": 3.0})
    sway = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, 1.5], "3.0": [0, 0, 0]}}
    sway_l = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, -1.5], "3.0": [0, 0, 0]}}
    idle = {"upper": sway, "lower": sway_l, "gear_t": spin("z", 3.0), "gear_b": spin("z", 3.0, sign=-1)}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "gear_t": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 540]}},
           "gear_b": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, -540]}}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


def build_daggers():
    """火花刃：番犬の牙のような刻み（左のふち）と、白く焼けて光る刃のふち（右）。鍔の両はしに牙。手のまわりを火花がめぐる。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("orbit", (8, 3.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "fi_copper", inflate=-0.15)
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "fi_leather", inflate=0.15, tags={"wrap": True})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "fi_iron", inflate=-0.1, tags={"base": 3.4})
    w.centered("root", "guard_fang_l", (5.4, 3.6, 8.0), (1, 2, 1), "fi_fang", inflate=-0.18, rot_deg=-25, axis="z")
    w.centered("root", "guard_fang_r", (10.6, 3.6, 8.0), (1, 2, 1), "fi_fang", inflate=-0.18, rot_deg=25, axis="z")
    w.box("root", "blade", (6.5, 4.8, 7.5), (3, 10, 1), "fi_iron", inflate=-0.2, tags={"base": 3.9, "polish": True})
    w.box("root", "tip_0", (7, 14.8, 7.5), (2, 1, 1), "fi_iron", inflate=-0.22, tags={"base": 4.2, "polish": True})
    w.box("root", "tip_1", (7.5, 15.8, 7.5), (1, 1, 1), "fi_iron", inflate=-0.26, tags={"base": 4.5, "polish": True})
    # 左のふちの牙の刻み
    for k in range(4):
        w.centered("root", f"fang_{k}", (6.45, 6.0 + 2.2 * k, 8.0), (1, 1, 1), "fi_fang", inflate=-0.12, rot_deg=45, axis="z",
                   tags={"base": 4.3})
    # 右のふちの、白く焼けた光る刃
    w.box("root", "edge", (9.05, 5.0, 7.5), (1, 9, 1), "fi_hot", inflate=-0.32, glow=True, tags={"base": 3.0})
    # 手のまわりをめぐる火花（高さを変えて）
    for k in range(6):
        a = math.radians(60 * k)
        w.centered("orbit", f"spark_{k}", (8 + math.sin(a) * 4.3, 3.0 + (k % 3 - 1) * 1.4, 8 + math.cos(a) * 4.3), (1, 1, 1),
                   "fi_hot", inflate=-0.22, glow=True, tags={"base": 2.6 + (k % 3) * 0.7})
    use = {"orbit": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.35, 1.1, 1.35], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 1.6, {"orbit": spin("y", 1.6)}, 0.5, use)


def build_gauntlets():
    """ふいご籠手（腕の座標。Java 版の籠手と同じ。両手にはめる）：金床の面の拳・手首の背の小さなふいご（拍ごとに息をする）・
    白く光る継ぎ目・まわりをめぐる火の粉。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("bellows", (8, 4.7, 4.4), parent="root")
    w.bone("embers", (8, 5, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "fi_leather", inflate=0.2, tags={"base": 3.4})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "fi_copper", inflate=0.3, tags={"studs": True})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "fi_iron", inflate=0.05, tags={"base": 3.2})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "fi_iron", inflate=-0.05, tags={"base": 3.0})
    # 金床の面の拳（磨いた顔と、角）
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "fi_iron", inflate=0.2, tags={"base": 3.8, "polish": True})
    w.box("root", "knuckle_horn", (4.3, 9.9, 7.5), (1, 1, 1), "fi_iron", inflate=0.0, tags={"base": 4.1, "polish": True})
    # 白く光る継ぎ目（甲と、拳の板のふち）
    w.box("root", "seam_back", (7.5, 6.4, 5.0), (1, 3, 1), "fi_hot", inflate=-0.2, glow=True)
    w.box("root", "seam_knuckle", (5.7, 9.25, 5.0), (5, 1, 1), "fi_hot", inflate=-0.35, glow=True, tags={"base": 3.0})
    # 手首の背のふいご（銅の板2枚と、間の革のひだ）
    w.box("bellows", "board_top", (6, 5.2, 3.9), (4, 1, 1), "fi_copper", inflate=-0.15)
    w.box("bellows", "board_bottom", (6, 3.6, 3.9), (4, 1, 1), "fi_copper", inflate=-0.15)
    w.box("bellows", "folds", (6.3, 4.2, 4.0), (3, 1, 1), "fi_leather", inflate=0.05, tags={"folds": True, "base": 3.0})
    w.box("bellows", "nozzle", (7.5, 3.0, 4.0), (1, 1, 1), "fi_copper", inflate=-0.2)
    for k in range(8):
        a = math.radians(45 * k)
        hot = k % 2 == 0
        w.centered("embers", f"ember_{k}", (8 + math.sin(a) * 4.4, 5.0 + (0.4 if k % 4 == 1 else -0.2), 8 + math.cos(a) * 4.4),
                   (1, 1, 1), "fi_hot" if hot else "fi_iron", inflate=0.05 if hot else 0.12, glow=hot,
                   tags={"base": 3.4 if hot else 3.8, "polish": True})
    # ふいごは 0.8 秒（双つの炉の拍）ごとに息をする。火の粉は 3.2 秒で1回めぐる
    idle = repeat({"bellows": {"scale": {"0.0": [1, 1, 1], "0.3": [1, 0.62, 1], "0.5": [1, 1.12, 1], "0.8": [1, 1, 1]}}}, 0.8, 4)
    idle["embers"] = spin("y", 3.2)
    use = {"embers": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 540, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.12": [1.3, 1.2, 1.3], "0.5": [1, 1, 1]}},
           "bellows": {"scale": {"0.0": [1, 1, 1], "0.1": [1, 0.5, 1], "0.25": [1, 1.2, 1], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 3.2, idle, 0.5, use)


def build_core_hammer_sword():
    """炉心の槌剣（12階のボスのレア。エピック。大剣の持ち方）：炉心の巨人の大槌の頭を鍔にした両手剣。鍔の窓で炉心が脈を打ち、
    槌の両はしの炉の口に火がゆらめく。刃に赤く焼けた割れ目が走り、刃のうしろを溶けた鉄の輪が回る。"""
    w = Weapon("core_hammer_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("core", (8, 9.5, 8), parent="root")
    w.bone("flame_l", (3.0, 12.0, 8), parent="root")
    w.bone("flame_r", (13.0, 12.0, 8), parent="root")
    w.bone("halo", (8, 22, 9.6), parent="root")
    # 柄頭（小さな槌の頭）・柄・銅の輪
    w.box("root", "pommel", (6.5, -6.5, 6.5), (3, 2, 3), "fi_iron", inflate=-0.1, tags={"base": 3.2})
    w.box("root", "grip", (7.5, -4.5, 7.5), (1, 11, 1), "fi_leather", inflate=0.12, tags={"wrap": True})
    w.box("root", "ring_a", (7, -1, 7), (2, 1, 2), "fi_copper", inflate=-0.15)
    w.box("root", "ring_b", (7, 3.5, 7), (2, 1, 2), "fi_copper", inflate=-0.15)
    # 鍔：巨人の大槌の頭（横向き）・銅の帯・両はしの打つ面と炉の口
    w.box("root", "maul", (3, 7, 5.5), (10, 5, 5), "fi_iron", inflate=-0.05, tags={"base": 2.9})
    w.box("root", "maul_band_l", (4.5, 7, 5.5), (1, 5, 5), "fi_copper", inflate=0.12, tags={"studs": True})
    w.box("root", "maul_band_r", (10.5, 7, 5.5), (1, 5, 5), "fi_copper", inflate=0.12, tags={"studs": True})
    w.box("root", "face_l", (2, 7.5, 6), (1, 4, 4), "fi_iron", inflate=0.0, tags={"base": 3.9, "polish": True})
    w.box("root", "face_r", (13, 7.5, 6), (1, 4, 4), "fi_iron", inflate=0.0, tags={"base": 3.9, "polish": True})
    w.box("root", "vent_l", (3.2, 11.8, 7), (2, 1, 2), "fi_copper", inflate=-0.05)
    w.box("root", "vent_r", (10.8, 11.8, 7), (2, 1, 2), "fi_copper", inflate=-0.05)
    # 炉心の窓（前と裏）
    w.box("root", "window_f", (6, 8, 5.0), (4, 3, 1), "fi_copper", inflate=0.0, tags={"lines": False})
    w.box("root", "window_b", (6, 8, 10.0), (4, 3, 1), "fi_copper", inflate=0.0)
    w.box("core", "core_f", (6.5, 8.5, 4.6), (3, 2, 1), "fi_core", inflate=0.0, glow=True, tags={"base": 2.2})
    w.box("core", "core_b", (6.5, 8.5, 10.4), (3, 2, 1), "fi_core", inflate=0.0, glow=True, tags={"base": 2.2})
    # 炉の口の火（ゆらめく）
    w.box("flame_l", "flame", (3.2, 12.4, 7), (2, 2, 2), "fi_core", inflate=-0.1, glow=True, tags={"base": 2.6})
    w.box("flame_l", "flame_tip", (3.7, 14.2, 7.5), (1, 1, 1), "fi_hot", inflate=-0.1, glow=True, tags={"base": 3.6})
    w.box("flame_r", "flame", (10.8, 12.4, 7), (2, 2, 2), "fi_core", inflate=-0.1, glow=True, tags={"base": 2.6})
    w.box("flame_r", "flame_tip", (11.3, 14.2, 7.5), (1, 1, 1), "fi_hot", inflate=-0.1, glow=True, tags={"base": 3.6})
    # 刃・明るいふち・赤く焼けた割れ目（まん中の芯と、ななめの枝）
    w.box("root", "blade", (5, 12, 7.5), (6, 18, 1), "fi_iron", inflate=-0.1, tags={"base": 3.5, "polish": True})
    w.box("root", "edge_l", (5, 12, 7.5), (1, 18, 1), "fi_iron", inflate=-0.05, tags={"base": 4.6, "polish": True})
    w.box("root", "edge_r", (10, 12, 7.5), (1, 18, 1), "fi_iron", inflate=-0.05, tags={"base": 4.6, "polish": True})
    w.box("root", "crack", (7.5, 13, 7.5), (1, 15, 1), "fi_core", inflate=0.08, glow=True, tags={"base": 2.4})
    for k, (x, y, a) in enumerate(((6.6, 17.0, 28), (9.4, 20.0, -28), (6.7, 23.5, 30), (9.3, 26.0, -30))):
        w.centered("root", f"branch_{k}", (x, y, 8.0), (1, 3, 1), "fi_core", inflate=0.04, rot_deg=a, axis="z", glow=True,
                   tags={"base": 1.8})
    w.box("root", "tip_0", (6, 30, 7.5), (4, 1, 1), "fi_iron", inflate=-0.1, tags={"base": 4.0, "polish": True})
    w.box("root", "tip_1", (6.5, 31, 7.5), (3, 1, 1), "fi_iron", inflate=-0.12, tags={"base": 4.3, "polish": True})
    w.box("root", "tip_2", (7, 32, 7.5), (2, 1, 1), "fi_iron", inflate=-0.16, tags={"base": 4.5, "polish": True})
    w.box("root", "tip_3", (7.5, 33, 7.5), (1, 1, 1), "fi_iron", inflate=-0.22, tags={"base": 4.8, "polish": True})
    # 刃のうしろを回る溶けた鉄の輪（刃と同じ向きの面）
    for k in range(10):
        a = 36.0 * k
        r = math.radians(a)
        w.centered("halo", f"seg_{k}", (8 + math.cos(r) * 7.0, 22 + math.sin(r) * 7.0, 9.6), (3, 1, 1), "fi_core", inflate=-0.2,
                   rot_deg=a + 90, axis="z", glow=True, tags={"base": 2.0 + (k % 2) * 1.0})
    flicker = {"scale": {"0.0": [1, 1, 1], "0.2": [0.9, 1.35, 0.9], "0.4": [1.05, 0.85, 1.05], "0.6": [0.95, 1.25, 0.95],
                         "0.8": [1, 1, 1]}}
    flicker2 = {"scale": {"0.0": [1, 1.2, 1], "0.2": [1.05, 0.85, 1.05], "0.4": [0.9, 1.35, 0.9], "0.6": [1, 0.95, 1],
                          "0.8": [1, 1.2, 1]}}
    pulse = {"scale": {"0.0": [1, 1, 1], "0.4": [1.18, 1.18, 1.18], "0.8": [1, 1, 1]}}
    # 炉心は 0.8 秒（拍）ごとに脈を打ち、火はゆらめく。輪は 4 秒で1回まわる
    idle = repeat({"core": pulse, "flame_l": flicker, "flame_r": flicker2}, 0.8, 5)
    idle["halo"] = spin("z", 4.0)
    use = {"halo": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 0, 360]},
                    "scale": {"0.0": [1, 1, 1], "0.2": [1.35, 1.35, 1.35], "0.7": [1, 1, 1]}},
           "core": {"scale": {"0.0": [1, 1, 1], "0.15": [1.7, 1.7, 1.7], "0.7": [1, 1, 1]}},
           "flame_l": {"scale": {"0.0": [1, 1, 1], "0.15": [1.3, 2.2, 1.3], "0.7": [1, 1, 1]}},
           "flame_r": {"scale": {"0.0": [1, 1, 1], "0.15": [1.3, 2.2, 1.3], "0.7": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.7, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "鍛鉄の双打剣（ナイト）",
     "金床の形の鍔・白く焼けた刃の芯（光る）\n刃の左右の二つの小槌が、拍ごとにかわるがわる打つ"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "鍛鉄の金床大剣（ナイト）",
     "大きな金床の鍔・白く焼けた刃の芯\n刃のまわりを上り下りして回る火花の輪と、二つの槌"),
    (build_grimoire, "staff", grimoire_display, "鍛鉄の鋳型の書（ウィザード）",
     "鋳型の鉄板の表紙・銅の箔のページの溶けた金の文字\n上に浮かぶるつぼが、ときどき傾いて光る湯を注ぐ"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "鍛鉄の冷鈴杖（ヒーラー）",
     "銅の籠の中で揺れる、冷却材の青い光の玉\n下がる二つの鍛鉄の鈴と、めぐる青いしずく"),
    (build_bow, "bow", lambda: java_display("bow"), "鍛鉄の歯車弓（アーチャー）",
     "握りの上と下で回る銅の歯車\n腕の先の滑車と、金色に光る弦"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "鍛鉄の火花刃（ローグ）",
     "番犬の牙のような刻みと、白く焼けて光る刃のふち\n手のまわりをめぐる火花"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "鍛鉄のふいご籠手（モンク）",
     "金床の面の拳と、白く光る継ぎ目\n手首のふいごが拍ごとに息をする（両手にはめる）"),
)
RARE = (build_core_hammer_sword, "greatsword", lambda: java_display("greatsword"), "炉心の槌剣（ナイト・12階のボスのレア）",
        "巨人の大槌の頭の鍔・窓の中で脈を打つ炉心\n炉の口の火と、刃のうしろを回る溶けた鉄の輪（エピック）")


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), ForgedWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：槌目の鍛鉄・炉の口のような銅の格子の面頬・頭の上の金床の飾り（角が前）
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "fi_iron", inflate=1.0, tags={"base": 3.2})
    g.cube(H, "visor", (-3.5, 25.0, -5.35), (7, 4, 1), "fi_iron", tags={"base": 2.2, "polish": True})
    for k in range(4):
        g.cube(H, f"grill_{k}", (-3.0 + 1.8 * k, 25.3, -5.7), (1, 3, 1), "fi_copper", inflate=-0.2)
    g.cube(H, "grill_top", (-3.5, 28.0, -5.6), (7, 1, 1), "fi_copper", inflate=-0.15, tags={"studs": True})
    g.cube(H, "crest_base", (-1.5, 33.0, -1.5), (3, 1, 3), "fi_copper", inflate=0.05)
    g.cube(H, "crest_waist", (-1, 34.0, -1), (2, 1, 2), "fi_iron", tags={"base": 3.0})
    g.cube(H, "crest_face", (-1, 35.0, -3), (2, 1, 6), "fi_iron", tags={"base": 3.6, "polish": True})
    g.cube(H, "crest_horn", (-0.5, 35.1, -5.2), (1, 1, 2), "fi_iron", inflate=-0.15, tags={"base": 3.9, "polish": True})
    pair(g, H, H, "cheek", (-5.2, 24.4, -4.6), (1, 4, 5), "fi_iron", tags={"base": 2.8})
    pair(g, H, H, "rivet", (-5.45, 30.2, -3.2), (1, 1, 1), "fi_copper", inflate=-0.1)
    # 胴：槌目の鍛鉄・銅の帯（鋲）・胸のまん中の冷却材のガラスの小窓・段に重ねた肩当て（銅のふち）
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "fi_iron", inflate=1.0, tags={"base": 3.2})
    g.cube(B, "band_chest", (-5, 19.5, -3.4), (10, 1, 7), "fi_copper", inflate=-0.15, tags={"studs": True})
    g.cube(B, "window_rim", (-1.5, 15.5, -3.4), (3, 3, 1), "fi_copper", inflate=-0.05)
    g.cube(B, "window", (-1, 16, -3.55), (2, 2, 1), "fi_glass", inflate=-0.1)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "fi_copper", inflate=-0.2, tags={"studs": True})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "fi_iron", tags={"base": 3.0, "trim_cu": True})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "fi_iron", tags={"base": 3.0, "trim_cu": True})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "fi_iron", inflate=0.6)
    for k, (y, rz) in enumerate(((21.6, -12), (20.0, -20), (18.4, -28))):
        pair(g, RA, LA, f"pauldron_{k}", (-9.8, y, -3.0), (6, 2, 6), "fi_iron", rot=(0, 0, rz), pivot=(-5, 23, 0),
             tags={"base": 3.0 + 0.3 * k, "trim_cu": True})
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "fi_copper", tags={"studs": True})
    # 脚：鍛鉄と、膝の銅の当て
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "fi_iron", inflate=0.6)
    pair(g, RL, LL, "knee", (-3.4, 5.0, -3.1), (3, 3, 1), "fi_copper")
    # 足：鍛鉄の鉄靴と、銅のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "fi_iron", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 2, 1), "fi_copper", inflate=0.05)
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 鋳師帽：鋳物師の高い筒の帽子（煤色）・銅の帯・前の鋳型の印・短いつば
    g.cube(H, "brim", (-5.5, 31, -5.5), (11, 1, 11), "fi_soot", tags={"base": 2.6})
    g.cube(H, "crown", (-4, 32, -4), (8, 7, 8), "fi_soot", tags={"base": 2.9})
    g.cube(H, "crown_top", (-4, 39, -4), (8, 1, 8), "fi_soot", tags={"base": 3.2})
    g.cube(H, "hatband", (-4, 32.4, -4), (8, 2, 8), "fi_copper", inflate=0.2, tags={"lines": True})
    g.cube(H, "sigil", (-1.5, 34.8, -4.6), (3, 3, 1), "fi_mold", tags={"sigil": True})
    # 鋳師衣：黒い長衣・工房の革の前掛け（縫い目・肩ひも・銅のボタン）・銅の帯・右の腰の冷却材の小瓶3つ
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "fi_soot", inflate=0.75, tags={"base": 2.8})
    g.cube(B, "apron", (-3, 7, -3.25), (6, 14, 1), "fi_leather", tags={"base": 3.5, "stitch": True})
    g.cube(B, "apron_strap", (-4.5, 21.5, -3.2), (9, 1, 1), "fi_leather", inflate=-0.1, tags={"base": 3.0})
    g.cube(B, "button_l", (-2.6, 20.2, -3.55), (1, 1, 1), "fi_copper", inflate=-0.12)
    g.cube(B, "button_r", (1.6, 20.2, -3.55), (1, 1, 1), "fi_copper", inflate=-0.12)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "fi_copper", inflate=0.12, tags={"lines": True})
    for k in range(3):
        g.cube(B, f"vial_{k}", (-5.9, 8.4, -1.7 + 1.3 * k), (1, 2, 1), "fi_glass", inflate=-0.08)
        g.cube(B, f"vial_cap_{k}", (-5.9, 10.3, -1.7 + 1.3 * k), (1, 1, 1), "fi_copper", inflate=-0.18)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "fi_soot", inflate=0.5, tags={"base": 2.8})
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "fi_leather", tags={"base": 3.3})
    # 下衣：煤色の長い下衣と、煤で黒いすそ
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "fi_soot", inflate=0.75, tags={"base": 2.9})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "fi_soot", inflate=0.5, tags={"base": 1.6})
    # 革靴：革と、銅の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "fi_leather", inflate=0.6, tags={"base": 3.0})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "fi_copper")
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 冷頭巾：白い頭巾と、額の銅の輪（まん中に冷却材の青いガラス）
    hood(g, "fi_white", tags={"base": 4.7})
    g.cube(H, "circlet", (-4.5, 29.4, -5.3), (9, 1, 1), "fi_copper", tags={"lines": False})
    pair(g, H, H, "circlet_side", (-5.4, 29.4, -4.6), (1, 1, 9), "fi_copper")
    g.cube(H, "gem_rim", (-1.5, 28.9, -5.6), (3, 2, 1), "fi_copper", inflate=0.05)
    g.cube(H, "gem", (-1, 29.1, -5.9), (2, 2, 1), "fi_glass", inflate=-0.1)
    # 白衣：銅のふちどりの白い法衣・前の合わせ・胸に斜めの革の帯と冷却材の小瓶
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "fi_white", inflate=0.75)
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "fi_copper", inflate=0.3, tags={"lines": True})
    g.cube(B, "placket", (-0.5, 12.5, -2.95), (1, 10, 0), "fi_copper")
    g.cube(B, "strap", (-6, 17.5, -3.1), (12, 1, 1), "fi_leather", rot=(0, 0, 40), pivot=(0, 18, -2.6), tags={"base": 3.2})
    for k in range(4):
        t = -3.3 + 2.2 * k
        cx = t * math.cos(math.radians(40))
        cy = 18.0 + t * math.sin(math.radians(40))
        g.cube(B, f"vial_{k}", (cx - 0.5, cy - 0.4, -3.75), (1, 2, 1), "fi_glass", inflate=-0.1)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "fi_copper", inflate=0.12, tags={"studs": True})
    # 背の冷却材の缶（銅の胴に青い窓・上と下の銅の帯・上の口）と、肩から下がる銅の吊りひも
    g.cube(B, "canister", (-2, 13, 2.8), (4, 8, 2), "fi_copper", inflate=0.1, tags={"lines": True, "base": 3.6})
    g.cube(B, "canister_window", (-1, 14.5, 4.85), (2, 5, 1), "fi_glass", inflate=-0.2)
    g.cube(B, "canister_cap", (-1, 21, 3.3), (2, 1, 1), "fi_iron", inflate=0.05, tags={"base": 3.8, "polish": True})
    pair(g, B, B, "sling", (-3.5, 13, -3.05), (1, 10, 1), "fi_copper", inflate=-0.25)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "fi_white", inflate=0.5)
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "fi_copper", tags={"lines": True})
    # 白裾：白い長い下衣と、すその銅の帯
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "fi_white", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "fi_copper", inflate=0.5)
    # 白靴：白い靴と、銅の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "fi_white", inflate=0.6)
    pair(g, RB, LB, "clasp", (-2.9, 1.2, -3.1), (2, 2, 1), "fi_copper", inflate=-0.1)
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 牙頭巾：革の頭巾と、額に並べた番犬の牙
    hood(g, "fi_leather", tags={"base": 3.1})
    g.cube(H, "brow", (-4.5, 29.5, -5.3), (9, 1, 1), "fi_leather", tags={"base": 2.4})
    for k in range(5):
        g.cube(H, f"fang_{k}", (-3.6 + 1.8 * k, 28.4, -5.55), (1, 2, 1), "fi_fang", inflate=-0.2)
    # 鋲胴着：鍛鉄の鋲の板を打った革の胴着・胸を斜めに渡る銅の帯・背の矢筒（火花の色の羽根の矢）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "fi_leather", inflate=0.6, tags={"base": 3.4})
    for k, (x, y) in enumerate(((-3.6, 17.6), (0.6, 17.6), (-3.6, 13.4), (0.6, 13.4))):
        g.cube(B, f"plate_{k}", (x, y, -2.95), (3, 3, 1), "fi_iron", inflate=-0.05, tags={"base": 3.4, "rivets_cu": True})
    g.cube(B, "strap", (-6, 17.5, -3.2), (12, 1, 1), "fi_copper", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"studs": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "fi_soot", tags={"base": 2.6})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "fi_leather", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 2.8})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "fi_copper", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "fi_ember", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "fi_soot", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "fi_iron", inflate=0.1, tags={"base": 3.3, "rivets_cu": True})
    # 弓を持つ左の肩だけの肩当て（鍛鉄の板と、ふちに並べた番犬の牙）
    g.cube(LA, "pauldron", (4.2, 21.0, -3.0), (5, 2, 6), "fi_iron", rot=(0, 0, 18), pivot=(5, 23, 0), tags={"base": 3.3, "trim_cu": True})
    for k in range(4):
        g.cube(LA, f"pauldron_fang_{k}", (7.6, 19.4, -2.4 + 1.5 * k), (1, 2, 1), "fi_fang", inflate=-0.22, rot=(0, 0, 18), pivot=(5, 23, 0))
    # 鋲脚絆：革と、膝の鍛鉄の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "fi_leather", inflate=0.45, tags={"base": 3.2})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "fi_iron", tags={"base": 3.4})
    # 長靴：革の長靴と、銅の留め具
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "fi_leather", inflate=0.7, tags={"base": 2.8})
    pair(g, RB, LB, "buckle", (-4.0, 3.0, -2.1), (4, 1, 4), "fi_copper", inflate=0.8, tags={"studs": True})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 遮光面：煤色の頭巾・工房の遮光眼鏡（青いレンズ・銅のふち・革のバンド）・口もとを覆う煤色の布
    hood(g, "fi_soot", tags={"base": 2.5})
    pair(g, H, H, "lens_rim", (-3.9, 26.9, -5.5), (3, 2, 1), "fi_copper", inflate=0.15)
    pair(g, H, H, "lens", (-3.6, 27.1, -5.85), (3, 2, 1), "fi_glass")
    g.cube(H, "bridge", (-0.6, 27.5, -5.75), (1, 1, 1), "fi_copper", inflate=-0.1)
    pair(g, H, H, "goggle_band", (-5.45, 27.4, -4.6), (1, 1, 9), "fi_leather", tags={"base": 2.6})
    g.cube(H, "goggle_band_back", (-4.5, 27.4, 4.45), (9, 1, 1), "fi_leather", tags={"base": 2.6})
    g.cube(H, "scarf", (-3.5, 23.6, -5.4), (7, 3, 1), "fi_soot", tags={"base": 3.3})
    # 工房装束：煤色の装束・短い革の前掛け・胸を交差する銅の帯
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "fi_soot", inflate=0.6, tags={"base": 2.8})
    g.cube(B, "apron", (-3, 7.5, -3.0), (6, 6, 1), "fi_leather", tags={"base": 3.3, "stitch": True})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "fi_copper", rot=(0, 0, 40), pivot=(0, 18, -2.7))
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "fi_copper", rot=(0, 0, -40), pivot=(0, 18, -2.7))
    g.cube(B, "buckle", (-1, 17, -3.6), (2, 2, 1), "fi_iron", inflate=0.05, tags={"base": 3.8, "polish": True})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "fi_leather", inflate=0.05, tags={"base": 2.8})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "fi_soot", inflate=0.45, tags={"base": 2.8})
    pair(g, RA, LA, "wrist", (-8.5, 12, -2.5), (5, 2, 5), "fi_leather", inflate=0.05, tags={"base": 3.0})
    # 脚絆：すねの鍛鉄の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "fi_soot", inflate=0.45, tags={"base": 2.8})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "fi_iron", tags={"base": 3.3})
    # 足袋：煤色と、鍛鉄の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "fi_soot", inflate=0.6, tags={"toe_split": True, "base": 2.5})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "fi_iron", inflate=0.05)
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：白い鉢巻・額の小さな金床の紋（鍛鉄）・うしろに垂れる二本の端
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "fi_white", inflate=1.05, tags={"base": 4.6})
    g.cube(H, "anvil_face", (-1.5, 28.9, -5.6), (3, 1, 1), "fi_iron", tags={"base": 3.8, "polish": True})
    g.cube(H, "anvil_waist", (-0.5, 27.95, -5.5), (1, 1, 1), "fi_iron", tags={"base": 3.0})
    g.cube(H, "anvil_foot", (-1, 27.0, -5.45), (2, 1, 1), "fi_iron", inflate=-0.1, tags={"base": 3.2})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 21.5, 4.7), (1, 6, 1), "fi_white", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 27.5, 5.0),
               tags={"base": 4.4})
    # 道着：煤色の道着（白い打ち合わせ）・革の前掛けの帯と銅の結び目・前腕の鍛鉄の当て（銅の鋲）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "fi_soot", inflate=0.6, tags={"lapel": "fi_white", "base": 3.0})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "fi_leather", inflate=-0.2, tags={"base": 3.2})
    g.cube(B, "knot", (-1.5, 10.6, -4.2), (3, 2, 1), "fi_copper", inflate=0.05)
    # 胸の首飾り：革のひもの V と、鍛鉄の小さな金床（顔・腰・台）
    for k, (x, y) in enumerate(((-2.6, 22.2), (-1.8, 21.2), (-1.0, 20.2), (1.0, 20.2), (1.8, 21.2), (2.6, 22.2))):
        g.cube(B, f"cord_{k}", (x - 0.5, y - 0.5, -3.25), (1, 1, 1), "fi_leather", inflate=-0.12, tags={"base": 2.6})
    g.cube(B, "pendant_face", (-1.5, 19.0, -3.5), (3, 1, 1), "fi_iron", inflate=0.02, tags={"base": 4.0, "polish": True})
    g.cube(B, "pendant_waist", (-0.5, 18.0, -3.45), (1, 1, 1), "fi_iron", tags={"base": 3.2})
    g.cube(B, "pendant_foot", (-1, 17.2, -3.45), (2, 1, 1), "fi_iron", inflate=-0.1, tags={"base": 3.5})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, -4.1), (1, 4, 1), "fi_leather", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, -3.6),
               tags={"base": 3.0})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "fi_soot", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "fi_white", inflate=0.4, tags={"wrap": True, "base": 4.2})
    pair(g, RA, LA, "bracer", (-8.5, 12.6, -2.5), (5, 3, 5), "fi_iron", inflate=0.05, tags={"base": 3.3, "rivets_cu": True})
    # 袴：煤色の袴（ひだ）と、すその銅の帯
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "fi_soot", inflate=0.8, tags={"pleats": True, "base": 2.9})
    pair(g, RL, LL, "hem", (-4.6, 2, -2.7), (5, 1, 5), "fi_copper", inflate=0.2)
    # 草鞋：鍛鉄の底と、銅の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "fi_iron", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "fi_copper")
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "fi_leather", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "鍛鉄の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "槌目の残る鍛鉄の兜と、頭の上の\n金床の飾り・炉の口のような銅の格子。\n胸のまん中の冷却材のガラスの小窓と、\n銅のふちの段の肩当て。"},
    "wizard": {"build": build_wizard, "title": "鍛鉄の鋳師衣（ウィザード）",
               "pieces": (("鋳師帽", "head", PREFIX + "_wizard_hat"), ("鋳師衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("革靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "鋳物師の高い帽子と、\n銅の帯の鋳型の印。\n黒い長衣に工房の革の前掛けと、\n腰の冷却材の小瓶3つ。"},
    "healer": {"build": build_healer, "title": "鍛鉄の白衣（ヒーラー）",
               "pieces": (("冷頭巾", "head", PREFIX + "_healer_hood"), ("白衣", "chest", PREFIX + "_healer_robe"),
                          ("白裾", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾の額の銅の輪と、\n冷却材の青いガラス。\n胸に斜めの冷却材の小瓶の帯と、\n背の冷却材の缶（青い窓）。"},
    "archer": {"build": build_archer, "title": "鍛鉄の鋲胴着（アーチャー）",
               "pieces": (("牙頭巾", "head", PREFIX + "_archer_cap"), ("鋲胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("鋲脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "番犬の牙を額に並べた\n革の頭巾。\n鍛鉄の鋲の板を打った革の胴着と、\n左の肩だけの牙の肩当て。"},
    "rogue": {"build": build_rogue, "title": "鍛鉄の工房装束（ローグ）",
              "pieces": (("遮光面", "head", PREFIX + "_rogue_mask"), ("工房装束", "chest", PREFIX + "_rogue_garb"),
                         ("脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "工房の遮光眼鏡（青いレンズ）と、\n口もとを覆う煤色の布。\n短い革の前掛けと、\n胸を交差する銅の帯。"},
    "monk": {"build": build_monk, "title": "鍛鉄の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額の小さな金床の紋の白い鉢巻と、\nうしろに垂れる二本の端。\n胸の金床の首飾りと革の帯、\n前腕の鍛鉄の当て（銅の鋲）。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

def build_shield():
    """鍛鉄の盾：上が広く下がとがる。槌目の鍛鉄の板に、銅のふちと鋲の帯。まん中に金床の紋（浮き出し）と、その上の冷却材のガラス。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((5.5, 7.5, 5.2), (3.0, 5.5, 5.8), (0.0, 3.0, 6.0), (-3.0, 0.0, 5.4), (-5.5, -3.0, 4.2), (-7.0, -5.5, 2.8),
            (-8.2, -7.0, 1.4))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "fi_iron", tags={"base": 3.3})
        m.box(f"rim_l_{k}", (-half - 0.45, y0, 0.9), (-half, y1, 2.9), "fi_copper")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.45, y1, 2.9), "fi_copper")
    m.box("rim_top", (-5.65, 7.5, 0.9), (5.65, 8.0, 2.9), "fi_copper")
    m.box("rim_bottom", (-1.85, -8.6, 0.9), (1.85, -8.2, 2.9), "fi_copper")
    # 銅の鋲の帯（横）
    m.box("band_h", (-5.6, -2.0, 2.75), (5.6, -1.0, 3.15), "fi_copper", tags={"studs": True})
    # 金床の紋（顔・腰・台・左の角）
    m.box("anvil_face", (-3.0, 2.0, 2.75), (3.0, 3.2, 3.35), "fi_iron", tags={"base": 4.0, "polish": True})
    m.box("anvil_horn", (-4.6, 2.3, 2.75), (-3.0, 3.0, 3.25), "fi_iron", tags={"base": 4.2, "polish": True})
    m.box("anvil_waist", (-1.2, 0.6, 2.75), (1.2, 2.0, 3.3), "fi_iron", tags={"base": 3.4})
    m.box("anvil_foot", (-2.4, -0.2, 2.75), (2.4, 0.6, 3.3), "fi_iron", tags={"base": 3.6})
    # 冷却材のガラス（銅の枠）
    m.box("glass_rim", (-1.5, 3.8, 2.75), (1.5, 6.6, 3.3), "fi_copper")
    m.box("glass", (-1.0, 4.3, 3.1), (1.0, 6.1, 3.5), "fi_glass")
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "fi_iron")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "fi_iron")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "fi_leather", tags={"wrap": True})
    return m


def export_shield(repo, painter_cls):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(painter_cls(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "鍛鉄の盾（ナイト）", "rarity": "コモン（工房で作る）・Lv48",
            "note": "上が広く下がとがる鍛鉄の盾（槌目）\n銅のふちと鋲の帯・金床の紋と冷却材のガラス", "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("鍛鉄・銅・緑青", [RAMPS["fi_iron"][i] for i in (2, 4, 6)] + [RAMPS["fi_copper"][3], RAMPS["fi_copper"][5], PATINA]),
        ("冷却材の青・白く焼けた金・炉心", [RAMPS["fi_coolant"][3], COOL_GLOW[3], HOT_GLOW[2], HOT_GLOW[4], CORE_GLOW[2],
                                     CORE_GLOW[4]]),
        ("革・煤・白・牙・鋳型の砂・銅の箔", [RAMPS["fi_leather"][4], RAMPS["fi_soot"][3], RAMPS["fi_white"][4],
                                     RAMPS["fi_fang"][4], RAMPS["fi_mold"][4], RAMPS["fi_foil"][4]]),
    ]


def main():
    import forged_iron_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_forged_iron"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "鍛鉄シリーズ（12階の工房の装備）／ 12月1日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, ForgedArmorPainter, PREFIX, title, "コモン", 48, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS) + [RARE],
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    rare = [rows.pop()]
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv48"
    rows.append(export_shield(repo, ForgedWeaponPainter))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "鍛鉄シリーズの武器と盾（12階）",
                   "コモン（工房で作る）・Lv48｜12月1日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）",
                   rows, palette=palette())
    rare[0]["rarity"] = "エピック（12階のボスのレア・4%）・Lv52"
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f12_sheet.png"), "12階のボスのレア（炉心の槌剣）",
                   "エピック・Lv52・ナイト｜12月1日【補完】：巨人の大槌の頭の鍔・脈を打つ炉心・回る溶けた鉄の輪・連携の追撃 +10%",
                   rare, palette=palette())
    print("ok")


if __name__ == "__main__":
    main()
