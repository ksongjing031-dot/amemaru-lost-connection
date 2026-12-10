"""誓金シリーズ（18階「神域の神殿」の職業ごとの装備。コモン）と、18階のボスのレア「問いの法衣」の見た目（12月7日【補完】）。

  python3 tools/artgen/make_oathgold_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（18階の神域の神殿から）：神殿の**白い大理石**（淡い灰の筋）・神殿の金箔の**金**・誓いの鋼の**青みの白**・夜の**紺**の布・
沈黙の**灰**・光喰いの膜の**淡い藤色**。17階の露花シリーズ（緑の七宝・青銅・薔薇の紅）・16階の天輝シリーズ（白金・金・空色）と
見分けがつくよう、地の色を白い大理石と紺に、光る色を光輪の暖かい白金・誓いの文の金・香の煙の淡い青白にした。防具はコモンの決まりのまま
（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。揺れる・めぐる・灯る部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝天秤剣：誓いの鋼の白い刃（まん中の溝に、誓いの文が金で灯る。四つの節が順に）。鍔は天秤の竿の形で、両はしから金の皿が
              鎖で下がる。竿がゆっくり傾き、皿はいつも下を向いて揺れる
              碑大剣：誓いの碑を写した、白い大理石の板の刃（金の縁と、尖ったアーチの上）。前と裏に四つの欠片がはまり、順に灯る。
              切っ先の上に、欠けた光輪（一か所が欠けた金の輪）が浮かんでめぐる
  ウィザード＝問答書（魔導書）：白い革の表紙（金の角と背・裏に天秤の留め金）と、頁に灯る金の文字。本の上に小さな金の天秤が浮かび、
              竿がゆっくり傾いては戻る（皿に、金の答えの光と、青白い問いの光）。まわりを、誓いの欠片が四つめぐる
  ヒーラー  ＝香炉杖：白い大理石の柄の先で、金の鉤が右へ曲がり、香炉が鎖で下がる（中の火が、透かしの帯から灯る）。香炉が振り子の
              ように揺れ、香の煙が三つ、順に昇って消える。鉤の根もとに小さな鈴
  アーチャー＝光輪弓：白い大理石の腕に、金の縁を重ねた弓（腕の先に金の飾りと光の結び目）。握りのまわりに、金の光輪が立って、ゆっくり
              めぐる（光る節）。弦は光輪からほどいた光の糸（ほかの弓と同じ所）
  ローグ    ＝沈黙刃：灰白の細い刃（まん中の溝が淡い藤色に光る）。鍔は、口を閉じた封じの印（金の輪と、まん中の閉じた口の線）。
              柄頭から光喰いの膜の帯が三節下がり、波のように揺れる
  モンク    ＝祈拳：白い甲と金の掌の板・金の拳の板。手首に白い石の数珠がめぐり、金の玉の房が下がる。手の甲の前に、小さな光輪が
              浮かんでめぐる
問いの法衣（エピック・胴・どの職業も）は、問いかけの像のまとう白い法衣。胸に金の天秤と、光る問いの石。背に欠けた光輪の刺繍（光る節）と、
金の文字を縫った長い背の垂れ。紺の高い襟と、前の二枚の紺のすそ。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/oathgold.md・docs/gear/rare_f18.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES, ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick, plane_uv, repeat  # noqa: E402
from make_halo_gear import halo_ring, seg_ring  # noqa: E402
from make_dewbloom_gear import sway, twinkle  # noqa: E402

CREDIT = "AMEMARU: 誓金シリーズ（12月7日。tools/artgen/make_oathgold_gear.py で生成）"
PREFIX = "oathgold"
LEVEL = 72
RARE_LEVEL = 76


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 神殿の白い大理石（淡い灰の筋）
    "og_marble": ramp("#6E6A64", "#8A867E", "#A8A49B", "#C4C0B6", "#DAD7CE", "#ECEAE3", "#FAF9F5"),
    # 白の七宝の板（騎士の鎧。つやのある白）
    "og_plate": ramp("#6A707C", "#888E9A", "#A6ACB6", "#C2C7CE", "#DADDE2", "#ECEEF1", "#FAFBFC"),
    # 神殿の金箔の金（光らない）
    "og_gold": ramp("#5C4314", "#7A5A1C", "#9A7426", "#BC9234", "#D8B04C", "#EDCB74", "#FAE6A8"),
    # 誓いの鋼（青みの白い鋼）
    "og_steel": ramp("#3E4654", "#56606E", "#707C8C", "#8E9AAA", "#AEB8C6", "#CDD5DF", "#EAF0F6"),
    # 夜の紺の布
    "og_navy": ramp("#0E1226", "#151B36", "#1D2548", "#27305C", "#333E72", "#44508A", "#5A66A2"),
    # 沈黙の灰（ローグの布）
    "og_ash": ramp("#2A2A2E", "#3A3A40", "#4C4C54", "#605F68", "#76757E", "#8E8D96", "#A8A7B0"),
    # 光喰いの膜（淡い藤色。透けるような明るいふち）
    "og_veil": ramp("#5E5672", "#766E8C", "#8E86A6", "#A8A0BE", "#C2BCD4", "#DAD6E8", "#F0EEF8"),
    # 清めた白い布（祭服・胴着）
    "og_white": ramp("#9A9893", "#B4B2AD", "#CAC8C2", "#DCDAD4", "#ECEAE5", "#F6F5F2", "#FFFFFD"),
    # 継ぎ目・目のすき間
    "og_ink": ramp("#0A0A0E", "#101016", "#17171F", "#1F1F29", "#282833", "#32323E", "#3C3C4A"),
})
# 光る所の色（光の絵にそのまま写す）
HALO_GLOW = ramp("#C8A050", "#DEB866", "#F0D088", "#FAE4AE", "#FFF2D4", "#FFFBEF")
OATH_GLOW = ramp("#B88A2A", "#D0A43C", "#E6BE58", "#F4D47E", "#FCE8AE", "#FFF8E0")
SMOKE_GLOW = ramp("#8AA0C0", "#A2B6D2", "#BCCCE2", "#D4E0F0", "#E8F0FA", "#F8FBFF")
VEIL_GLOW = ramp("#8E7CC0", "#A494D2", "#BAAEE2", "#D0C8EE", "#E6E0F8", "#F8F6FE")


class OathgoldPaint:
    """誓金シリーズの塗り方（防具と武器で共通）。"""

    def paint_og_marble(self, c):
        """白い大理石：明るい面に、斜めの淡い灰の筋（blob の境目）。text で、横の面に金の文字の刻み（細い線の並び）。
        trim／trim_top でふちを別の色に。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.8) + self.bevel(c, up=0.9, down=1.1) + (self.tex(c, 1901) - 0.5) * 0.18
        v = self.blob(c, 2.2, 1902)
        col = pick(RAMPS["og_marble"], tone)
        if 0.47 < v < 0.53 or (0.71 < v < 0.735):
            col = pick(RAMPS["og_marble"], tone - 1.3)
        if tags.get("text") and side and c.W >= 3 and c.H >= 3 and min(d.values()) > 0:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            if c.j % 2 == 1 and (ui * 7 + c.j * 3) % 5 != 0:
                col = pick(RAMPS["og_gold"], 4.4 + (self.tex(c, 1903) - 0.5) * 0.5)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.6)
        return col

    def paint_og_plate(self, c):
        """白の七宝の板：つやのある白（面の斜めにつやの筋）。trim／trim_top で金のふち、rim で四方のふちを金に。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.0, down=1.2) + (self.tex(c, 1911) - 0.5) * 0.14 \
            + (self.blob(c, 2.4, 1912) - 0.5) * 0.24
        if side and c.W >= 3 and c.H >= 3 and (c.i + c.j) % max(4, (c.W + c.H) // 2) == 1:
            tone += 0.5
        col = pick(RAMPS["og_plate"], tone)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.6)
        if tags.get("rim") and side and min(d.values()) == 0 and c.W >= 3 and c.H >= 3:
            col = pick(RAMPS[tags["rim"]], 4.4 + (self.tex(c, 1913) - 0.5) * 0.3)
        return col

    def paint_og_gold(self, c):
        """金（光らない）：面取りの明るさが強い。scale で前の面に天秤の印（まん中の柱と竿・両はしの皿）、text で文字の刻み、
        seal で封じの印（まん中に閉じた口の横線）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.2) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 1921) - 0.5) * 0.3
        side = c.face.d not in ("up", "down")
        if tags.get("scale") and side and c.W >= 3 and c.H >= 3:
            mid = (c.W - 1) / 2.0
            top = c.H - 1
            on = (abs(c.i - mid) < 0.6 and c.j >= 1) or (c.j == top - 1 and abs(c.i - mid) <= mid) \
                or (c.j <= 1 and abs(abs(c.i - mid) - mid) < 0.6)
            tone = 5.6 if on else 2.6
        if tags.get("text") and side and c.W >= 3 and c.H >= 2:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            if (ui * 5 + c.j * 3) % 4 == 0:
                tone -= 1.6
        if tags.get("seal") and side and c.W >= 3 and c.H >= 3:
            if c.j == (c.H - 1) // 2 and 0 < c.i < c.W - 1:
                return pick(RAMPS["og_ink"], 2.0)
        return pick(RAMPS["og_gold"], tone)

    def paint_og_steel(self, c):
        """誓いの鋼：明るい青みの白。edge で、その向きのふち（刃）がとくに明るい。"""
        tags = c.el.tags
        d = c.edge_dist()
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.3, down=1.2) + (self.tex(c, 1931) - 0.5) * 0.22
        if tags.get("edge") and c.face.d not in ("up", "down") and d[tags["edge"]] == 0:
            tone += 1.1
        return pick(RAMPS["og_steel"], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・lapel・pleats・toe_split・wrap（天輝・露花シリーズと同じ印）と、script（すそに金の文字の縫い取り：
        細い金の線と、ところどころの切れ目）。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 1941) - 0.5) * 0.16 + (self.blob(c, 2.0, 1942) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("script") and side and c.W >= 3 and c.H >= 4:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            if d["bottom"] == 1 and (ui * 7) % 5 != 0:
                col = pick(RAMPS["og_gold"], 4.6 + (self.tex(c, 1943) - 0.5) * 0.4)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4 + (self.tex(c, 1944) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4 + (self.tex(c, 1945) - 0.5) * 0.3)
        if tags.get("trim_side") and side and (d["left"] == 0 or d["right"] == 0) and c.W >= 3:
            col = pick(RAMPS[tags["trim_side"]], 4.4)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 4.0))
        return col

    def paint_og_navy(self, c):
        return self.cloth(c, "og_navy", c.el.tags.get("base", 3.4))

    def paint_og_white(self, c):
        return self.cloth(c, "og_white", c.el.tags.get("base", 4.6))

    def paint_og_ash(self, c):
        return self.cloth(c, "og_ash", c.el.tags.get("base", 3.4))

    def paint_og_veil(self, c):
        """光喰いの膜：ふちが明るく（光を透かす）、横に淡い筋。cloth で布として塗る。"""
        tags = c.el.tags
        if tags.get("cloth"):
            return self.cloth(c, "og_veil", tags.get("base", 4.0))
        d = c.edge_dist()
        edge = min(d.values())
        tone = tags.get("base", 4.2) + self.bevel(c, up=0.8, down=0.9) + (self.tex(c, 1951) - 0.5) * 0.24
        if edge == 0 and c.W > 1 and c.H > 1:
            tone += 0.6
        if c.face.d not in ("up", "down") and c.j % 3 == 1:
            tone -= 0.35
        return pick(RAMPS["og_veil"], tone)

    def paint_og_ink(self, c):
        tone = c.el.tags.get("base", 2.0) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1961) - 0.5) * 0.3
        return pick(RAMPS["og_ink"], tone)

    # ---------------------------------------------------------------- 光る所（武器とエピック）

    def glow_tone(self, c, base, salt):
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        return c.el.tags.get("base", base) + inner * 0.9 + (self.tex(c, salt) - 0.5) * 0.4

    def paint_og_halo(self, c):
        """光輪の光（暖かい白金）。"""
        return glow_pick(HALO_GLOW, self.glow_tone(c, 3.0, 1971))

    def paint_og_oath(self, c):
        """誓いの文の光（金）。"""
        return glow_pick(OATH_GLOW, self.glow_tone(c, 3.0, 1972))

    def paint_og_smoke(self, c):
        """香の煙と、問いの光（淡い青白）。"""
        return glow_pick(SMOKE_GLOW, self.glow_tone(c, 2.8, 1973))

    def paint_og_vglow(self, c):
        """光喰いの膜の光（淡い藤色）。"""
        return glow_pick(VEIL_GLOW, self.glow_tone(c, 2.8, 1974))

    def paint_og_page(self, c):
        """書の頁（白い羊皮紙）：stack で横の面に紙の重なりの線。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 5.0) + (self.tex(c, 1981) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.8 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["og_white"], tone)

    def paint_og_text(self, c):
        """頁の上の、灯る金の文字（文字のない所は透明）：一行おきに、短い線と切れ目の並び。"""
        if c.face.d not in ("front", "back"):
            return None
        if c.j % 2 == 0 or c.j == c.H - 1 or c.i == 0 or c.i == c.W - 1:
            return None
        e = self.eid(c)
        if (c.i * 5 + c.j * 3 + e) % 4 == 0:
            return None
        return OATH_GLOW[2 + (c.i + c.j + e) % 3]


class OathgoldArmorPainter(OathgoldPaint, RyumonPaint, ArmorPainter):
    pass


class OathgoldWeaponPainter(OathgoldPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def rise(k, count, period, height=5.0, steps=6, swing=0.5):
    """k 番めの煙の昇り（period 秒で一回り。煙ごとに period/count 秒ずつずらす。ずらした煙は、自分の一回りの終わりで、
    pre／post の飛びで、はじめの所へ戻る）。露花シリーズの花びらの舞い落ち（make_dewbloom_gear.fall）の上向き。"""
    t0 = period * k / count

    def vals(tau):
        f = tau / period
        pos = [round(swing * math.sin(f * 2.0 * math.pi + k), 3), round(height * f, 3), 0]
        sc = 0.4 + 0.9 * f if f <= 0.7 else max(0.05, 1.03 - (f - 0.7) / 0.3 * 0.98)
        return {"position": pos, "scale": [round(sc, 3)] * 3}

    out = {"position": {}, "scale": {}}
    for i in range(steps + 1):
        tau = period * i / steps
        v = vals(tau)
        if t0 == 0.0:
            for ch in out:
                out[ch]["%.2f" % tau] = v[ch]
            continue
        if i == steps:
            continue
        t = t0 + tau
        if t >= period - 1e-6:
            t -= period
        for ch in out:
            out[ch]["%.2f" % t] = v[ch]
            if abs(t) < 1e-6:
                out[ch]["%.2f" % period] = v[ch]
    if t0 > 0.0:
        start, end = vals(0.0), vals(period)
        for ch in out:
            out[ch]["%.2f" % t0] = {"pre": end[ch], "post": start[ch]}
    return {ch: dict(sorted(frames.items(), key=lambda kv: float(kv[0]))) for ch, frames in out.items()}


def tilt(amp, period, length, phase=0.0, steps=8):
    """天秤の竿の傾き（z のまわり）と、皿の打ち消し（いつも下を向く）を、同じ形で返す（竿, 皿）。"""
    beam = sway(amp, period, length, phase=phase, steps=steps)
    pan = {"rotation": {t: [0, 0, -v[2]] for t, v in beam["rotation"].items()}}
    return beam, pan


def pan(w, bone, name, x, y, z, chain=2.4, glow_mat=None, size=3):
    """天秤の皿：竿のはし (x, y) から鎖で下がる金の皿（size×1×size を薄く）。glow_mat があれば、皿の上に光の玉。"""
    w.centered(bone, f"{name}_hook", (x, y - 0.3, z), (1, 1, 1), "og_gold", inflate=-0.25, tags={"base": 4.8})
    for side in (-1, 1):
        w.centered(bone, f"{name}_chain_{side}", (x + side * 0.45 * size / 3.0, y - chain / 2.0 - 0.4, z), (1, int(round(chain)), 1),
                   "og_gold", inflate=-0.4, rot_deg=-side * 12, axis="z", tags={"base": 4.6})
    w.centered(bone, f"{name}_dish", (x, y - chain - 0.6, z), (size, 1, size), "og_gold", inflate=-0.12 - 0.1 * (size < 3),
               tags={"base": 4.4})
    w.centered(bone, f"{name}_lip", (x, y - chain - 0.25, z), (size, 1, size), "og_gold", inflate=-0.36, tags={"base": 5.2})
    if glow_mat:
        w.centered(bone, f"{name}_light", (x, y - chain + 0.1, z), (1, 1, 1), glow_mat, inflate=-0.12, glow=True, tags={"base": 3.4})


SWORD_TEXT = (9.0, 12.0, 15.0, 18.0)


def build_sword():
    """天秤剣：誓いの鋼の白い刃（まん中の溝に誓いの文が金で灯る。四つの節が、下から順に）と、鋼の切っ先。鍔は天秤の竿の形
    （金。まん中の台と、両はしの小さな反り）で、両はしから金の皿が鎖で下がる（左の皿に誓いの欠片の光）。竿はゆっくり傾き、皿は
    いつも下を向いて揺れる。振るうと、竿が大きく傾いて戻り、文が強く灯る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("beam", (8, 5.5, 8), parent="root")
    w.bone("pan_l", (2.6, 5.5, 8), parent="beam")
    w.bone("pan_r", (13.4, 5.5, 8), parent="beam")
    for k, y in enumerate(SWORD_TEXT):
        w.bone(f"text_{k}", (8, y + 1.0, 8), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "og_gold", inflate=-0.15, tags={"base": 4.4})
    w.box("root", "pommel_gem", (7.5, -3.6, 7.5), (1, 1, 1), "og_halo", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "og_navy", inflate=0.12, tags={"wrap": True, "base": 3.2})
    # 鍔：まん中の金の台と、天秤の竿（両はしが少し上へ反る）
    w.box("root", "guard", (7, 4, 7), (2, 2, 2), "og_gold", inflate=-0.05, tags={"base": 4.4})
    w.box("beam", "beam", (3, 5, 7.5), (10, 1, 1), "og_gold", inflate=-0.1, tags={"base": 4.6, "text": True})
    for side, x in (("l", 2.6), ("r", 13.4)):
        w.centered("beam", f"beam_tip_{side}", (x, 5.8, 8), (1, 2, 1), "og_gold", inflate=-0.2, tags={"base": 5.0})
    w.centered("beam", "beam_post", (8, 6.6, 8), (1, 2, 1), "og_gold", inflate=-0.2, tags={"base": 4.8})
    pan(w, "pan_l", "pan_l", 2.6, 5.5, 8, glow_mat="og_oath")
    pan(w, "pan_r", "pan_r", 13.4, 5.5, 8)
    # 刃：誓いの鋼と、まん中の溝（誓いの文）・刃の根もとの金の板（文字の刻み）・切っ先
    w.box("root", "ricasso", (6.5, 6.0, 7.2), (3, 2, 2), "og_gold", inflate=-0.12, tags={"base": 4.2, "text": True})
    w.box("root", "blade", (6.5, 7, 7.5), (3, 12, 1), "og_steel", tags={"base": 4.4})
    w.box("root", "blade_up", (7, 19, 7.5), (2, 3, 1), "og_steel", inflate=-0.04, tags={"base": 4.7})
    w.box("root", "tip", (7.5, 22, 7.5), (1, 2, 1), "og_steel", inflate=-0.12, tags={"base": 5.4})
    for side, x in (("l", 6.2), ("r", 9.8)):
        w.centered("root", f"edge_{side}", (x, 13.0, 8), (1, 12, 1), "og_steel", inflate=-0.36, tags={"base": 5.6})
    w.box("root", "fuller", (7.5, 7.6, 7.0), (1, 12, 2), "og_steel", inflate=-0.3, tags={"base": 3.2})
    for k, y in enumerate(SWORD_TEXT):
        w.box(f"text_{k}", f"text_{k}", (7.5, y, 6.9), (1, 2, 2), "og_oath", inflate=-0.28, glow=True, tags={"base": 3.0})
    beam_idle, pan_idle = tilt(4.0, 4.0, 8.0)
    idle = {"beam": beam_idle, "pan_l": pan_idle, "pan_r": pan_idle}
    for k in range(len(SWORD_TEXT)):
        idle[f"text_{k}"] = twinkle(0.8 + 1.6 * k, 8.0, big=1.5, width=0.5)
    swing = {"0.0": [0, 0, 0], "0.12": [0, 0, 14], "0.3": [0, 0, -9], "0.48": [0, 0, 4], "0.7": [0, 0, 0]}
    use = {"beam": {"rotation": swing}, "pan_l": {"rotation": {t: [0, 0, -v[2]] for t, v in swing.items()}},
           "pan_r": {"rotation": {t: [0, 0, -v[2]] for t, v in swing.items()}}}
    for k in range(len(SWORD_TEXT)):
        use[f"text_{k}"] = {"scale": {"0.0": [1, 1, 1], "%.2f" % (0.06 + 0.05 * k): [1.9, 1.9, 1.9], "0.7": [1, 1, 1]}}
    return w, anim(w.name, 8.0, idle, 0.7, use)


GS_FRAGS = (13.0, 17.0, 21.0, 25.0)


def broken_ring(w, bone, name, center, radius, count, gap=2, plane="xz", mat="og_gold", thick=0.55, lit_every=0,
                lit_mat="og_halo", base=4.6):
    """欠けた光輪：seg_ring と同じ輪から、gap 本だけ抜いた輪（抜いた所が「欠け」）。"""
    cx, cy, cz = center
    inflate = (thick - 1.0) / 2.0
    need = 2.0 * math.pi * radius / count * 1.05
    seg = max(1, int(math.ceil(need - 2.0 * inflate)))
    for k in range(count - gap):
        a_deg = 360.0 / count * (k + gap / 2.0 + 0.5)
        a = math.radians(a_deg)
        lit = lit_every and k % lit_every == 0
        if plane == "xz":
            pos = (cx + math.sin(a) * radius, cy, cz + math.cos(a) * radius)
            w.centered(bone, f"{name}_{k}", pos, (seg, 1, 1), lit_mat if lit else mat, inflate=inflate, rot_deg=a_deg, axis="y",
                       glow=bool(lit), tags={"base": 3.2 if lit else base})
        else:
            pos = (cx + math.cos(a) * radius, cy + math.sin(a) * radius, cz)
            w.centered(bone, f"{name}_{k}", pos, (seg, 1, 1), lit_mat if lit else mat, inflate=inflate, rot_deg=a_deg + 90,
                       axis="z", glow=bool(lit), tags={"base": 3.2 if lit else base})


def build_greatsword():
    """碑大剣：誓いの碑を写した、白い大理石の板の刃（金の両の縁・尖ったアーチの上）。前と裏に、誓いの欠片が四つはまり（金の枠と、
    灯る欠片）、下から順に灯る。欠片のあいだに金の文字の刻み。鍔は碑の台座（大理石の二段と金のふち）。切っ先の上に、欠けた光輪
    （一か所が欠けた金の輪。光る節）が浮かんで、ゆっくりめぐる。振るうと、光輪が大きくなって速くめぐり、四つの欠片がいっせいに灯る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("halo", (8, 33.6, 8), parent="root")
    for k, y in enumerate(GS_FRAGS):
        w.bone(f"frag_{k}", (8, y, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "og_gold", inflate=-0.15, tags={"base": 4.4})
    w.box("root", "pommel_gem", (7.5, -5.6, 7.5), (1, 1, 1), "og_halo", inflate=-0.15, glow=True, tags={"base": 2.8})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "og_navy", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "og_gold", inflate=-0.2, tags={"base": 4.6})
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "og_gold", inflate=-0.2, tags={"base": 4.6})
    # 鍔：碑の台座（大理石の二段と、金のふち）
    w.box("root", "plinth", (3.5, 7, 6.5), (9, 2, 3), "og_marble", inflate=-0.05, tags={"base": 4.6, "trim_top": "og_gold"})
    w.box("root", "plinth_step", (4.5, 9, 7), (7, 1, 2), "og_marble", inflate=-0.08, tags={"base": 5.0})
    # 刃：大理石の碑の板（前と裏に文字の刻み）と、金の両の縁・尖ったアーチ
    w.box("root", "slab", (5, 10, 7.5), (6, 18, 1), "og_marble", tags={"base": 5.0, "text": True})
    for side, x in (("l", 4), ("r", 11)):
        w.box("root", f"rail_{side}", (x, 10, 7.25), (1, 18, 1), "og_gold", inflate=0.3, tags={"base": 4.4})
        w.box("root", f"rail_cap_{side}", (x, 28.3, 7.25), (1, 1, 1), "og_gold", inflate=0.35, tags={"base": 5.0})
    for k, (x0, wd, inf) in enumerate(((5.5, 5, 0.0), (6, 4, -0.03), (7, 2, -0.06))):
        w.box("root", f"arch_{k}", (x0, 28 + k, 7.5), (wd, 1, 1), "og_marble", inflate=inf,
              tags={"base": 5.0 + 0.2 * k, "trim_top": "og_gold"})
    w.box("root", "apex", (7.5, 31, 7.5), (1, 1, 1), "og_gold", inflate=-0.1, tags={"base": 5.2})
    # 四つの欠片（前と裏。金の枠と、灯る欠片）
    for k, y in enumerate(GS_FRAGS):
        for face, z in (("f", 6.85), ("b", 8.15)):
            w.centered("root", f"frame_{face}_{k}", (8, y, z), (3, 3, 1), "og_gold", inflate=-0.32, tags={"base": 4.2})
            w.centered(f"frag_{k}", f"frag_{face}_{k}", (8, y, z + (-0.12 if face == "f" else 0.12)), (2, 2, 1), "og_oath",
                       inflate=-0.36, rot_deg=45, axis="z", glow=True, tags={"base": 3.0})
    # 欠けた光輪（水平。光る節）と、輪を支える細い光
    broken_ring(w, "halo", "halo", (8, 33.6, 8), 3.0, 14, gap=2, plane="xz", lit_every=3)
    w.centered("root", "halo_mote", (8, 32.3, 8), (1, 1, 1), "og_halo", inflate=-0.3, glow=True, tags={"base": 3.2})
    idle = {"halo": spin("y", 8.0)}
    for k in range(len(GS_FRAGS)):
        idle[f"frag_{k}"] = twinkle(1.0 + 1.8 * k, 8.0, big=1.45, width=0.5)
    use = {"halo": {"scale": {"0.0": [1, 1, 1], "0.12": [1.5, 1.5, 1.5], "0.7": [1, 1, 1]},
                    "rotation": {"0.0": [0, 0, 0], "0.7": [0, 360, 0]}}}
    for k in range(len(GS_FRAGS)):
        use[f"frag_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.12": [1.7, 1.7, 1.7], "0.7": [1, 1, 1]}}
    return w, anim(w.name, 8.0, idle, 0.7, use)


def build_grimoire():
    """問答書（杖から魔導書）：白い革の表紙（金の角と背・裏に天秤の留め金と光る石）と、白い頁に灯る金の文字。本の上に、小さな金の
    天秤が浮かぶ（柱と竿・鎖で下がる二つの皿。左の皿に金の答えの光、右の皿に青白い問いの光）。竿がゆっくり傾いては戻り、皿はいつも
    下を向く。まわりを、誓いの欠片が四つめぐる。めくれる頁。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    sx, sy, sz = cx, cy + 8.6, cz
    w.bone("float", (sx, sy, sz))
    w.bone("beam", (sx, sy + 2.0, sz), parent="float")
    w.bone("pan_l", (sx - 3.0, sy + 2.0, sz), parent="beam")
    w.bone("pan_r", (sx + 3.0, sy + 2.0, sz), parent="beam")
    w.bone("orbit", (sx, sy, sz), parent="float")
    # 表紙（裏が +z）と背・金の角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "og_white", tags={"base": 4.4, "trim": "og_gold"})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "og_white", inflate=-0.02, tags={"base": 4.4, "trim": "og_gold"})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "og_gold", inflate=0.05, tags={"base": 4.2, "text": True})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "og_gold", inflate=0.06, tags={"base": 4.8})
    # 裏の天秤の留め金と、光る石
    w.centered("book", "clasp", (8, 8.5, 9.2), (3, 3, 1), "og_gold", inflate=-0.1, tags={"base": 4.4, "scale": True})
    w.centered("book", "clasp_gem", (8, 10.4, 9.6), (1, 1, 1), "og_halo", inflate=0.02, glow=True, tags={"base": 3.0})
    # 頁と、灯る金の文字
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "og_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "og_page", inflate=-0.02, tags={"stack": True})
    w.box("book", "text_l", (3, 4.5, 6.85), (5, 8, 0), "og_text", glow=True)
    w.box("book", "text_r", (8, 4.5, 6.85), (5, 8, 0), "og_text", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "og_page", tags={"base": 5.2})
    w.box("page", "turning_text", (8, 4.5, 6.88), (5, 8, 0), "og_text", glow=True)
    # 浮かぶ天秤：柱（下に小さな台）・竿・二つの皿
    w.centered("float", "foot", (sx, sy - 1.4, sz), (2, 1, 2), "og_gold", inflate=-0.15, tags={"base": 4.4})
    w.centered("float", "post", (sx, sy + 0.4, sz), (1, 4, 1), "og_gold", inflate=-0.22, tags={"base": 4.8})
    w.centered("float", "finial", (sx, sy + 2.9, sz), (1, 1, 1), "og_halo", inflate=-0.05, glow=True, tags={"base": 3.4})
    w.centered("beam", "beam", (sx, sy + 2.0, sz), (7, 1, 1), "og_gold", inflate=-0.25, tags={"base": 4.8})
    pan(w, "pan_l", "pan_l", sx - 3.0, sy + 2.0, sz, chain=2.0, glow_mat="og_oath", size=2)
    pan(w, "pan_r", "pan_r", sx + 3.0, sy + 2.0, sz, chain=2.0, glow_mat="og_smoke", size=2)
    # まわりをめぐる誓いの欠片（水平の輪。ななめに立てた小さな板）
    for k in range(4):
        a = math.radians(90 * k + 45)
        w.centered("orbit", f"orbit_frag_{k}", (sx + math.sin(a) * 4.4, sy + 0.4 + 0.6 * (k % 2), sz + math.cos(a) * 4.4), (1, 2, 1),
                   "og_oath", inflate=-0.12, rot_deg=30, axis="z", glow=True, tags={"base": 3.2})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    beam_idle, pan_idle = tilt(12.0, 6.0, 6.0)
    idle = {"book": bob, "page": turn,
            "float": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.9, 0], "3.0": [0, 0, 0], "4.5": [0, 0.9, 0], "6.0": [0, 0, 0]}},
            "beam": beam_idle, "pan_l": pan_idle, "pan_r": pan_idle, "orbit": spin("y", 6.0, sign=-1)}
    swing = {"0.0": [0, 0, 0], "0.15": [0, 0, 24], "0.35": [0, 0, -16], "0.55": [0, 0, 6], "0.7": [0, 0, 0]}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "float": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.6, 0], "0.7": [0, 0, 0]},
                  "scale": {"0.0": [1, 1, 1], "0.15": [1.25, 1.25, 1.25], "0.7": [1, 1, 1]}},
        "beam": {"rotation": swing},
        "pan_l": {"rotation": {t: [0, 0, -v[2]] for t, v in swing.items()}},
        "pan_r": {"rotation": {t: [0, 0, -v[2]] for t, v in swing.items()}},
        "orbit": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, -720, 0]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


CROOK_C = (10.4, 20.0)
CROOK_R = 2.6
SMOKE = 3


def crook_point(a_deg, r=CROOK_R):
    a = math.radians(a_deg)
    return CROOK_C[0] + math.cos(a) * r, CROOK_C[1] + math.sin(a) * r


def build_bell_staff():
    """香炉杖：白い大理石の柄（金の石突きと節と襟・紺を巻いた握り）。柄の先で金の鉤が右へ曲がって下へ向き、鉤の先から鎖で香炉が
    下がる（金の丸い胴と蓋と頂の飾り・まん中の透かしの帯から中の火が灯る）。香炉は振り子のように揺れ、蓋から香の煙が三つ、順に
    昇って消える。鉤の根もとに小さな金の鈴。振るうと、香炉が大きく揺れ、煙がふくらみ、鈴が鳴る。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    hx, hy = crook_point(-20.0)
    w.bone("censer", (hx, hy - 0.4, 8), parent="root")
    w.bone("bell", (10.4, 22.3, 8), parent="root")
    for k in range(SMOKE):
        w.bone(f"smoke_{k}", (hx, hy - 4.2, 8), parent="censer")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "og_gold", inflate=-0.3, tags={"base": 4.4})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 26, 1), "og_marble", inflate=-0.02, tags={"base": 5.0})
    w.box("root", "node", (7, 7, 7), (2, 2, 2), "og_gold", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "og_navy", inflate=-0.3, tags={"wrap": True, "base": 3.2})
    w.box("root", "collar", (7, 17.6, 7), (2, 2, 2), "og_gold", inflate=-0.25, tags={"base": 4.6})
    w.box("root", "collar_low", (7, 15.8, 7), (2, 1, 2), "og_gold", inflate=-0.3, tags={"base": 4.2})
    # 金の鉤（柄の先から右へ曲がり、下を向く。短い棒を弧にならべる）
    steps = 8
    a0, a1 = 180.0, -20.0
    seg = max(1, int(math.ceil(math.radians(a0 - a1) * CROOK_R / steps * 1.25 + 0.5)))
    for k in range(steps):
        a = a0 + (a1 - a0) * (k + 0.5) / steps
        px, py = crook_point(a)
        w.centered("root", f"crook_{k}", (px, py, 8), (seg, 1, 1), "og_gold", inflate=-0.2 - 0.01 * (k % 2), rot_deg=a + 90, axis="z",
                   tags={"base": 4.6})
    w.centered("root", "crook_end", (hx, hy - 0.2, 8), (1, 1, 1), "og_gold", inflate=-0.1, tags={"base": 5.0})
    # 鉤の根もとの小さな鈴
    w.centered("bell", "bell_hang", (10.4, 21.9, 8), (1, 1, 1), "og_gold", inflate=-0.35, tags={"base": 4.6})
    w.centered("bell", "bell_body", (10.4, 21.0, 8), (1, 1, 1), "og_gold", inflate=0.1, tags={"base": 4.8})
    w.centered("bell", "bell_lip", (10.4, 20.3, 8), (2, 1, 2), "og_gold", inflate=-0.3, tags={"base": 4.4})
    # 鎖と香炉
    w.centered("censer", "chain_0", (hx, hy - 1.0, 8), (1, 1, 1), "og_gold", inflate=-0.35, tags={"base": 4.6})
    w.centered("censer", "chain_1", (hx, hy - 1.9, 8), (1, 1, 1), "og_gold", inflate=-0.35, rot_deg=45, axis="y", tags={"base": 4.2})
    w.centered("censer", "finial", (hx, hy - 2.7, 8), (1, 1, 1), "og_gold", inflate=-0.15, tags={"base": 5.0})
    w.centered("censer", "lid", (hx, hy - 3.5, 8), (2, 1, 2), "og_gold", inflate=0.0, tags={"base": 4.8})
    w.centered("censer", "body", (hx, hy - 5.1, 8), (3, 2, 3), "og_gold", inflate=-0.05, tags={"base": 4.2, "text": True})
    w.centered("censer", "band", (hx, hy - 4.4, 8), (3, 1, 3), "og_halo", inflate=0.02, glow=True, tags={"base": 3.2})
    w.centered("censer", "bottom", (hx, hy - 6.3, 8), (2, 1, 2), "og_gold", inflate=-0.1, tags={"base": 3.8})
    for k in range(SMOKE):
        w.centered(f"smoke_{k}", f"smoke_{k}", (hx, hy - 3.0, 8), (1, 1, 1), "og_smoke", inflate=0.05, glow=True, tags={"base": 3.2})
    idle = {"censer": sway(12.0, 3.0, 6.0), "bell": sway(6.0, 3.0, 6.0, phase=0.7)}
    for k in range(SMOKE):
        idle[f"smoke_{k}"] = rise(k, SMOKE, 3.0, height=5.0)
    use = {"censer": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 28], "0.35": [0, 0, -20], "0.6": [0, 0, 8], "0.8": [0, 0, 0]}},
           "bell": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, -22], "0.3": [0, 0, 16], "0.5": [0, 0, -6], "0.8": [0, 0, 0]}}}
    for k in range(SMOKE):
        use[f"smoke_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.15": [2.0, 2.0, 2.0], "0.8": [1, 1, 1]},
                             "position": {"0.0": [0, 0, 0], "0.15": [0, 1.0, 0], "0.8": [0, 0, 0]}}
    return w, anim(w.name, 6.0, idle, 0.8, use)


BOW_SEGS = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))


def build_bow():
    """光輪弓：白い大理石の腕（外がわに金の縁を重ねる）。腕の先に金の飾りと、弦を結ぶ光の結び目。紺を巻いた握りと金の輪。
    握りのまわりに、金の光輪（腕と直角に立つ輪。光る節）がめぐる。弦は光輪からほどいた光の糸（x 10.75〜11.0。ほかの弓と同じ所）。
    振るうと、腕がしなり、光輪が大きくなって速くめぐる。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("halo", (8, 2.5, 8), parent="root")
    w.bone("knot_u", (10.9, 20.4, 8), parent="upper")
    w.bone("knot_l", (10.9, -15.4, 8), parent="lower")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "og_navy", inflate=-0.1, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "og_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "og_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "og_halo", inflate=-0.1, glow=True)
    # 腕：大理石と、外がわの金の縁
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "og_marble", inflate=0.22 - 0.02 * k, tags={"base": 5.0})
            w.box(bone, f"rim_{k}", (x - 1.25, yy + 0.2, 7.5), (1, h - 1 if h > 3 else h, 1), "og_gold", inflate=-0.22,
                  tags={"base": 4.6})
    # 腕の先の金の飾り（小さな三つ葉の形）と、光の結び目
    for bone, y, sign in (("upper", 20.6, 1), ("lower", -15.6, -1)):
        w.centered(bone, f"{bone}_finial", (10.4, y, 8), (1, 2, 1), "og_gold", inflate=0.05, tags={"base": 4.8})
        for side in (-1, 1):
            w.centered(bone, f"{bone}_leaf_{side}", (10.4 + side * 0.7, y + sign * 0.8, 8), (1, 1, 1), "og_gold", inflate=-0.12,
                       rot_deg=45, axis="z", tags={"base": 5.0})
    for bone, y in (("knot_u", 20.4), ("knot_l", -15.4)):
        w.centered(bone, f"{bone}", (10.9, y, 8), (1, 1, 1), "og_halo", inflate=-0.15, glow=True, tags={"base": 3.4})
    # 光の弦（ほかの弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "og_halo", inflate=-0.38, glow=True, tags={"base": 3.0})
    # 握りのまわりの光輪（腕と直角に立つ輪＝yz の面。光る節）
    seg_ring(w, "halo", "halo", (6.2, 2.5, 8), 4.2, 16, plane="yz", mat="og_gold", glow=False, thick=0.55, lit_every=4,
             lit_mat="og_halo", base=4.6)
    idle = {"halo": spin("x", 6.0),
            "upper": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 1.0], "4.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -1.0], "4.0": [0, 0, 0]}},
            "knot_u": twinkle(1.0, 6.0, big=1.8), "knot_l": twinkle(4.0, 6.0, big=1.8)}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -7], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 7], "0.5": [0, 0, 0]}},
           "halo": {"rotation": {"0.0": [0, 0, 0], "0.5": [540, 0, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.12": [1.3, 1.3, 1.3], "0.5": [1, 1, 1]}},
           "knot_u": {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}},
           "knot_l": {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 6.0, idle, 0.5, use)


VEIL = ((8.0, -2.8), (8.0, -4.8), (8.0, -6.7))


def build_daggers():
    """沈黙刃：灰白の細い刃（根もとが少し広く、まっすぐ先へ細る。まん中の溝が淡い藤色に光る）と、鋼の切っ先。鍔は口を閉じた封じの
    印（金の丸い板と、まん中の閉じた口の横線。前と裏）と、左右の短い金の腕。灰の布を巻いた握り・金の柄頭。柄頭から、光喰いの膜の
    帯が三節下がり、波のように揺れる。振るうと、帯がはねて、溝が強く光る。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("glow", (8, 10, 8), parent="root")
    for k, (x, y) in enumerate(VEIL):
        w.bone(f"veil_{k}", (x, y + 1.0, 8), parent="root" if k == 0 else f"veil_{k - 1}")
    w.box("root", "pommel", (7, -2.4, 7), (2, 1, 2), "og_gold", inflate=-0.1, tags={"base": 4.6})
    w.box("root", "grip", (7.5, -1.4, 7.5), (1, 5, 1), "og_ash", inflate=0.15, tags={"wrap": True, "base": 3.0})
    # 封じの印の鍔（前と裏）と、左右の腕
    w.box("root", "seal", (6.5, 3.6, 7.5), (3, 3, 1), "og_gold", inflate=0.0, tags={"base": 4.4, "seal": True})
    for side, x in (("l", 5.6), ("r", 10.4)):
        w.centered("root", f"arm_{side}", (x, 5.1, 8), (2, 1, 1), "og_gold", inflate=-0.22, tags={"base": 4.8})
    # 刃：灰白の鋼・光る溝・切っ先
    w.box("root", "blade_low", (7, 6.6, 7.5), (2, 6, 1), "og_steel", inflate=-0.04, tags={"base": 3.8, "edge": "right"})
    w.box("root", "blade_mid", (7.25, 12.6, 7.5), (1, 4, 1), "og_steel", inflate=0.18, tags={"base": 4.0})
    w.box("root", "tip", (7.5, 16.6, 7.5), (1, 2, 1), "og_steel", inflate=-0.18, tags={"base": 5.0})
    w.box("glow", "fuller", (7.5, 7.0, 7.0), (1, 9, 2), "og_vglow", inflate=-0.38, glow=True, tags={"base": 3.0})
    # 柄頭から下がる光喰いの膜の帯（三節）
    for k, (x, y) in enumerate(VEIL):
        w.centered(f"veil_{k}", f"veil_{k}", (x, y, 8), (2, 3, 1), "og_veil", inflate=-0.28 - 0.05 * k,
                   tags={"base": 4.6 - 0.2 * k})
    w.centered("veil_2", "veil_tip", (8.0, -8.3, 8), (1, 1, 1), "og_vglow", inflate=-0.25, glow=True, tags={"base": 2.8})
    idle = {"glow": {"scale": {"0.0": [1, 1, 1], "1.5": [1.15, 1.0, 1.15], "3.0": [1, 1, 1]}}}
    for k in range(len(VEIL)):
        idle[f"veil_{k}"] = sway(10.0 + 4.0 * k, 3.0, 3.0, phase=0.35 * k)
    use = {"glow": {"scale": {"0.0": [1, 1, 1], "0.1": [1.8, 1.0, 1.8], "0.5": [1, 1, 1]}}}
    for k in range(len(VEIL)):
        s = 1 if k % 2 == 0 else -1
        use[f"veil_{k}"] = {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, 26 * s], "0.3": [0, 0, -14 * s], "0.5": [0, 0, 0]}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


def build_gauntlets():
    """祈拳（腕の座標。Java 版の籠手と同じ。両手にはめる）：白い甲（大理石）と金の掌の板・金の拳の板と節の帯・紺の手首。手首に
    白い石の数珠がめぐり、金の玉の房が下がる。手の甲の前に、小さな光輪（光る節）が浮かんでめぐり、まん中に天秤の印の金の円板。
    振るうたびに、光輪が大きくなって速くめぐり、房がはねる。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("halo", (8, 7.9, 3.6), parent="root")
    w.bone("beads", (8, 4.6, 8), parent="root")
    w.bone("tassel", (8, 3.6, 4.6), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "og_navy", inflate=0.25, tags={"base": 3.2})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "og_marble", inflate=0.05, tags={"base": 5.0})
    w.box("root", "palm", (5.5, 6.2, 10.0), (5, 3, 1), "og_gold", inflate=0.08, tags={"base": 4.2})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "og_marble", inflate=-0.05, tags={"base": 4.8})
    w.box("root", "knuckle_band", (5.5, 9.0, 5.5), (5, 1, 5), "og_gold", inflate=0.12, tags={"base": 4.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "og_gold", inflate=0.2, tags={"base": 4.6, "text": True})
    # 手の甲の金の円板（天秤の印）と、前に浮かぶ小さな光輪
    w.centered("root", "disc", (8, 7.9, 5.1), (3, 3, 1), "og_gold", inflate=-0.05, tags={"base": 4.4, "scale": True})
    seg_ring(w, "halo", "halo", (8, 7.9, 3.6), 2.1, 12, plane="xy", mat="og_gold", glow=False, thick=0.5, lit_every=3,
             lit_mat="og_halo", base=4.8)
    # 手首の数珠と、金の玉の房
    for k in range(10):
        a = math.radians(36 * k)
        w.centered("beads", f"bead_{k}", (8 + math.sin(a) * 3.7, 4.6, 8 + math.cos(a) * 3.7), (1, 1, 1), "og_marble", inflate=-0.08,
                   tags={"base": 5.2 if k % 5 else 4.4})
    w.centered("tassel", "tassel_bead", (8, 3.2, 4.6), (1, 1, 1), "og_gold", inflate=0.0, tags={"base": 5.0})
    w.centered("tassel", "tassel_cord", (8, 2.2, 4.6), (1, 2, 1), "og_navy", inflate=-0.3, tags={"base": 3.6})
    w.centered("tassel", "tassel_end", (8, 1.0, 4.6), (1, 1, 1), "og_halo", inflate=-0.2, glow=True, tags={"base": 3.0})
    idle = {"halo": spin("z", 4.0), "beads": spin("y", 12.0), "tassel": sway(8.0, 3.0, 6.0, axis=0)}
    use = {"halo": {"scale": {"0.0": [1, 1, 1], "0.1": [1.6, 1.6, 1.6], "0.5": [1, 1, 1]},
                    "rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 360]}},
           "tassel": {"rotation": {"0.0": [0, 0, 0], "0.1": [-34, 0, 0], "0.3": [18, 0, 0], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 12.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "誓金の天秤剣（ナイト）",
     "誓いの鋼の白い刃と、順に灯る誓いの文\n天秤の竿の鍔と、鎖で下がって揺れる金の皿"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "誓金の碑大剣（ナイト）",
     "誓いの碑を写した白い大理石の刃と金の縁\n順に灯る四つの欠片・切っ先の上でめぐる欠けた光輪"),
    (build_grimoire, "staff", grimoire_display, "誓金の問答書（ウィザード）",
     "白い革の表紙と、頁に灯る金の文字\n上に浮かんで傾く金の天秤・まわりをめぐる四つの欠片"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "誓金の香炉杖（ヒーラー）",
     "白い大理石の柄と、右へ曲がる金の鉤\n鎖で下がって揺れる香炉・昇る香の煙・小さな鈴"),
    (build_bow, "bow", lambda: java_display("bow"), "誓金の光輪弓（アーチャー）",
     "白い大理石の腕と金の縁・腕の先の光の結び目\n握りのまわりでめぐる金の光輪と、光の弦"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "誓金の沈黙刃（ローグ）",
     "灰白の細い刃（溝が淡い藤色に光る）\n封じの印の鍔・柄頭から下がって揺れる膜の帯"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "誓金の祈拳（モンク）",
     "白い甲と金の拳・手首をめぐる白い石の数珠と房\n手の甲の前でめぐる小さな光輪（両手にはめる）"),
)


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), OathgoldWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 光輪兜：白の七宝の兜・金の面頬のふちと目のすき間・頭の上に、金の光輪の飾り（うしろの細い支え）
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "og_plate", inflate=1.0, tags={"base": 4.4})
    g.cube(H, "visor", (-3.5, 26.4, -5.35), (7, 2, 1), "og_gold", tags={"base": 4.2})
    g.cube(H, "eye_slit", (-3.0, 26.9, -5.7), (6, 1, 1), "og_ink", inflate=-0.2, tags={"base": 1.4})
    g.cube(H, "brow", (-4.5, 29.6, -5.3), (9, 1, 1), "og_gold", inflate=-0.05, tags={"base": 4.6})
    g.cube(H, "crest_post", (-0.5, 32.4, 3.0), (1, 3, 1), "og_gold", inflate=-0.1, tags={"base": 4.4})
    halo_ring(g, H, "halo", (0.0, 35.4, 0.4), 3.4, 14, mat="og_gold", tags={"base": 4.8})
    # 胸甲：白の七宝（金のふち）・胸の金の天秤の印・金の襟と帯・紺の上衣のすそ（金のふち）
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "og_plate", inflate=1.0, tags={"base": 4.4, "trim": "og_gold"})
    g.cube(B, "emblem", (-2, 16.5, -3.4), (4, 4, 1), "og_gold", tags={"base": 4.4, "scale": True})
    g.cube(B, "neck_rim", (-4.5, 23.4, -3.5), (9, 1, 7), "og_gold", inflate=-0.1, tags={"base": 4.4})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "og_gold", inflate=-0.2, tags={"base": 4.0, "text": True})
    g.cube(B, "tabard", (-3.5, 5.5, -3.4), (7, 6, 1), "og_navy", tags={"base": 3.4, "trim": "og_gold", "trim_side": "og_gold"})
    g.cube(B, "tabard_back", (-3.5, 5.5, 2.4), (7, 6, 1), "og_navy", tags={"base": 3.2, "trim": "og_gold"})
    # 腕：紺の下着に、白の七宝の二の腕と小手（金のふち）・肩当て（白と、重なる金の板）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "og_navy", inflate=0.55, tags={"base": 3.0})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "og_plate", inflate=-0.3, tags={"base": 4.4})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "og_plate", inflate=-0.3, tags={"base": 4.6, "trim": "og_gold"})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "og_plate", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 4.6, "trim": "og_gold"})
    pair(g, RA, LA, "pauldron_1", (-10.0, 19.8, -2.6), (4, 2, 5), "og_gold", rot=(0, 0, -24), pivot=(-5, 23, 0), tags={"base": 4.4})
    # 脚甲：白の七宝と、膝の金の円板
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "og_plate", inflate=0.6, tags={"base": 4.4})
    pair(g, RL, LL, "knee", (-3.4, 6.0, -3.1), (3, 3, 1), "og_gold", tags={"base": 4.6})
    # 鉄靴：白の七宝と、金のつま先と底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "og_plate", inflate=0.8, tags={"base": 4.3, "trim_top": "og_gold"})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "og_gold", inflate=-0.05, tags={"base": 3.8})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "og_gold", inflate=0.05, tags={"base": 4.6})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 書記帽：紺の高い帽子（二段）・金の帯と上のふち・帯にさした白い羽根の筆
    g.cube(H, "cap", (-4, 31, -4), (8, 4, 8), "og_navy", inflate=0.9, tags={"base": 3.4})
    g.cube(H, "cap_top", (-3.5, 35, -3.5), (7, 3, 7), "og_navy", inflate=0.6, tags={"base": 3.6, "trim_top": "og_gold"})
    g.cube(H, "band", (-4.5, 31, -4.5), (9, 1, 9), "og_gold", inflate=0.45, tags={"base": 4.4, "text": True})
    g.cube(H, "quill", (-6.0, 31.6, 0.0), (1, 7, 1), "og_white", inflate=0.05, rot=(-16, 0, 14), pivot=(-5.5, 31.6, 0.5),
           tags={"base": 5.0})
    g.cube(H, "quill_vane", (-6.6, 34.0, -0.4), (1, 4, 2), "og_white", inflate=-0.1, rot=(-16, 0, 14), pivot=(-5.5, 31.6, 0.5),
           tags={"base": 5.4})
    # 書記衣：紺の長い衣（すそと前に金の文字の縫い取り）・白い襟・金の留め具と帯・腰の巻物の筒
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "og_navy", inflate=0.75, tags={"base": 3.3})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "og_white", inflate=0.3, tags={"base": 4.8, "trim_top": "og_gold"})
    pair(g, B, B, "front_band", (-1.6, 12.4, -3.1), (1, 10, 1), "og_gold", tags={"base": 4.2, "text": True})
    g.cube(B, "clasp", (-1, 19.4, -3.15), (2, 2, 1), "og_gold", tags={"base": 4.8})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "og_gold", inflate=0.12, tags={"base": 4.2})
    g.cube(B, "scroll_case", (3.6, 6.6, -1.5), (2, 5, 2), "og_navy", rot=(0, 0, 12), pivot=(4.6, 11.0, -0.5),
           tags={"base": 3.8, "trim": "og_gold", "trim_top": "og_gold"})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "og_navy", tags={"base": 3.2, "script": True})
    g.cube(B, "tail_back", (-4, 6.5, 2.3), (8, 6, 1), "og_navy", tags={"base": 3.1, "script": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "og_navy", inflate=0.5, tags={"base": 3.3})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "og_white", inflate=-0.4, tags={"base": 4.8, "trim": "og_gold"})
    # 下衣：紺と、すその金の文字
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "og_navy", inflate=0.75, tags={"base": 3.2, "script": True})
    # 短靴：紺と、金の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "og_navy", inflate=0.6, tags={"base": 3.3})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "og_gold", tags={"base": 4.8})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 頭巾：白い頭巾と、額の金の輪（まん中に小さな金の飾り）
    hood(g, "og_white", tags={"base": 4.8})
    g.cube(H, "circlet", (-4.5, 29.4, -5.3), (9, 1, 1), "og_gold", tags={"base": 4.6})
    pair(g, H, H, "circlet_side", (-5.4, 29.4, -4.6), (1, 1, 9), "og_gold", tags={"base": 4.2})
    g.cube(H, "circlet_gem", (-0.5, 29.2, -5.7), (1, 2, 1), "og_gold", inflate=0.05, tags={"base": 5.2})
    # 祭服：白い祭服・肩から前へ垂れる紺の帯（金の文字の縫い取り）・金の襟と帯・腰の小さな香炉・背の金の天秤
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "og_white", inflate=0.75, tags={"base": 4.8})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "og_white", inflate=0.3, tags={"base": 4.5, "trim_top": "og_gold"})
    pair(g, B, B, "stole", (-3.7, 7.6, -3.35), (1, 15, 1), "og_navy", inflate=0.05, tags={"base": 3.4, "trim": "og_gold"})
    pair(g, B, B, "stole_mark", (-3.7, 15.0, -3.55), (1, 2, 1), "og_gold", inflate=-0.1, tags={"base": 4.6})
    g.cube(B, "sash", (-5, 11, -3.25), (10, 1, 6), "og_gold", inflate=0.12, tags={"base": 4.2})
    g.cube(B, "censer_chain", (2.4, 9.4, -3.5), (1, 2, 1), "og_gold", inflate=-0.3, tags={"base": 4.4})
    g.cube(B, "censer", (1.9, 7.4, -4.0), (2, 2, 2), "og_gold", inflate=-0.15, tags={"base": 4.4})
    g.cube(B, "back_scale", (-1.5, 17.0, 2.9), (3, 3, 1), "og_gold", tags={"base": 4.4, "scale": True})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "og_white", tags={"base": 4.6, "trim": "og_gold"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "og_white", inflate=0.5, tags={"base": 4.7})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "og_white", inflate=-0.4, tags={"base": 4.5, "trim": "og_gold"})
    pair(g, RA, LA, "shoulder", (-8.8, 22.2, -2.8), (5, 1, 5), "og_gold", rot=(0, 0, -12), pivot=(-5, 23, 0), tags={"base": 4.4})
    # 裾：白と、すその金の筋
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "og_white", inflate=0.75, tags={"base": 4.7})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "og_gold", inflate=0.5, tags={"base": 4.2})
    # 靴：白と、紺の底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "og_white", inflate=0.6, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "og_navy", inflate=0.05, tags={"base": 3.0})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 頭布：白い布を巻いた頭布（巻いた筋）・額の金の天秤の当て・うしろに垂れる紺の端
    g.cube(H, "wrap", (-4, 28, -4), (8, 5, 8), "og_white", inflate=0.8, tags={"base": 4.6, "wrap": True})
    g.cube(H, "wrap_top", (-3, 33.4, -3), (6, 1, 6), "og_white", inflate=0.3, tags={"base": 4.8})
    g.cube(H, "plate", (-1.5, 29.2, -5.2), (3, 2, 1), "og_gold", tags={"base": 4.6, "scale": True})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 23.0, 4.8), (1, 6, 1), "og_navy", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 29.0, 5.0),
               tags={"base": 3.4, "trim": "og_gold"})
    # 胴着：白い胴着・紺の肩掛け（金のふち）・胸を渡る金の縁の帯・帯と金の留め具・背の白い石の矢筒（金の帯）と白い矢羽根
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "og_white", inflate=0.6, tags={"base": 4.5})
    g.cube(B, "mantle", (-5, 21, -3), (10, 3, 6), "og_navy", inflate=0.3, tags={"base": 3.2, "trim": "og_gold"})
    g.cube(B, "baldric", (-6, 17.5, -3.2), (12, 1, 1), "og_navy", rot=(0, 0, 40), pivot=(0, 18, -2.7),
           tags={"base": 3.4, "trim_top": "og_gold"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "og_navy", tags={"base": 3.2})
    g.cube(B, "buckle", (-1, 10.8, -3.9), (2, 1, 1), "og_gold", inflate=0.1, tags={"base": 4.8})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "og_marble", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 4.8})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "og_gold", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
           tags={"base": 4.4})
    g.cube(B, "quiver_band_low", (1, 14, 2.6), (3, 1, 2), "og_gold", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
           tags={"base": 4.0})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "og_white", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 5.2})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "og_white", inflate=0.45, tags={"base": 4.4})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "og_navy", inflate=-0.35, tags={"base": 3.4, "trim": "og_gold"})
    # 脚絆：白と、膝の金の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "og_white", inflate=0.45, tags={"base": 4.4})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "og_gold", tags={"base": 4.6})
    # 長靴：白い長靴・足首の紺の巻き布・金のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "og_white", inflate=0.7, tags={"base": 4.2})
    pair(g, RB, LB, "ankle", (-4.4, 3.0, -2.5), (5, 2, 5), "og_navy", inflate=0.1, tags={"base": 3.2, "wrap": True})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.6), (3, 2, 1), "og_gold", inflate=0.05, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "og_navy", inflate=-0.1, tags={"base": 2.8})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 沈黙面：灰の頭巾・口をおおう灰の面布と、金の封じの印（閉じた口の線）・目のすき間
    hood(g, "og_ash", tags={"base": 3.2})
    g.cube(H, "face_cloth", (-4, 23.2, -5.15), (8, 3, 1), "og_ash", tags={"base": 2.8})
    g.cube(H, "seal", (-1.5, 23.6, -5.6), (3, 3, 1), "og_gold", inflate=-0.1, tags={"base": 4.4, "seal": True})
    g.cube(H, "eyes", (-3.4, 26.6, -5.3), (7, 1, 1), "og_ink", tags={"base": 1.2})
    g.cube(H, "brow_veil", (-4.5, 27.8, -5.4), (9, 2, 1), "og_veil", inflate=-0.05, tags={"base": 4.2})
    # 装束：灰の装束・光喰いの膜の淡い肩掛け（前と背）・胸を交差する暗い帯・金の封じの留め具の帯・腰の袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "og_ash", inflate=0.6, tags={"base": 3.3})
    g.cube(B, "mantle", (-5, 20.6, -3), (10, 3, 6), "og_veil", inflate=0.35, tags={"base": 4.2})
    g.cube(B, "veil_back", (-4.2, 12.0, 2.9), (8, 9, 1), "og_veil", inflate=0.02, rot=(-6, 0, 0), pivot=(0, 21.0, 3.4),
           tags={"base": 4.0})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "og_ink", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.4})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "og_ink", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.4})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "og_ink", inflate=0.05, tags={"base": 3.2})
    g.cube(B, "sash_seal", (-1.5, 9.6, -4.0), (3, 3, 1), "og_gold", tags={"base": 4.4, "seal": True})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "og_ash", tags={"base": 2.8})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "og_ash", inflate=0.45, tags={"base": 3.2})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "og_gold", inflate=-0.35, tags={"base": 4.2})
    pair(g, RA, LA, "shoulder", (-9.4, 22.4, -2.5), (5, 1, 5), "og_veil", rot=(0, 0, -14), pivot=(-6.9, 22.9, 0),
         tags={"base": 4.4})
    # 細袴：灰と、すねの金の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "og_ash", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "og_gold", tags={"base": 4.2})
    # 足袋：灰と、膜を重ねた底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "og_ash", inflate=0.6, tags={"toe_split": True, "base": 3.0})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "og_veil", inflate=-0.2, tags={"base": 3.6})
    return g


BEADS = 9


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 額環：額をめぐる金の輪（前に天秤の小さな当て）と、うしろに垂れる紺の結び紐
    g.cube(H, "circlet", (-4, 29.3, -4), (8, 1, 8), "og_gold", inflate=0.75, tags={"base": 4.6})
    g.cube(H, "plate", (-1.5, 29.0, -5.5), (3, 2, 1), "og_gold", inflate=0.05, tags={"base": 4.6, "scale": True})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "og_navy", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 3.4, "trim": "og_gold"})
    # 道着：白い道着（紺の打ち合わせ）・紺の帯と背の結び目・胸にななめにかけた白い石の数珠（金の親玉）・金の肩当て
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "og_white", inflate=0.6, tags={"lapel": "og_navy", "lapel_tone": 3.4, "base": 4.6})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "og_navy", inflate=-0.2, tags={"base": 3.0})
    g.cube(B, "back_knot", (-1.5, 10.6, 2.9), (3, 2, 1), "og_navy", inflate=0.15, tags={"base": 3.6})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, 3.0), (1, 4, 1), "og_navy", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, 3.5),
               tags={"base": 3.4, "trim": "og_gold"})
    for k in range(BEADS):
        t = k / (BEADS - 1)
        x, y = -4.4 + 8.4 * t, 22.4 - 10.0 * t
        mat, base = ("og_gold", 4.8) if k == BEADS // 2 else ("og_marble", 5.2)
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.55), (1, 1, 1), mat, inflate=0.05 if k == BEADS // 2 else -0.05,
               tags={"base": base})
        g.cube(B, f"bead_back_{k}", (-x - 0.5, y - 0.5, 2.55), (1, 1, 1), "og_marble", inflate=-0.05, tags={"base": 5.0})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "og_white", inflate=0.45, tags={"base": 4.5, "trim": "og_navy"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "og_navy", inflate=0.4, tags={"wrap": True, "base": 3.2})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "og_gold", inflate=-0.05, tags={"base": 4.4})
    # 袴：紺の袴（ひだ）と、すその金の筋
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "og_navy", inflate=0.8, tags={"pleats": True, "base": 3.2})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "og_gold", inflate=-0.05, tags={"base": 4.4})
    # 草鞋：白い石の底・紺の鼻緒と足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "og_marble", inflate=-0.2, tags={"base": 4.6})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "og_navy", tags={"base": 3.6})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "og_navy", inflate=-0.05, tags={"base": 3.4})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "誓金の重鎧（ナイト）",
               "pieces": (("光輪兜", "head", PREFIX + "_knight_helm"), ("胸甲", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "白の七宝の兜と、頭の上の\n金の光輪の飾り。\n胸の金の天秤の印の胸甲と、\n紺の上衣のすそ（金のふち）。"},
    "wizard": {"build": build_wizard, "title": "誓金の書記衣（ウィザード）",
               "pieces": (("書記帽", "head", PREFIX + "_wizard_hat"), ("書記衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("短靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "紺の高い帽子と、金の帯に\nさした白い羽根の筆。\nすそに金の文字を縫った紺の衣・\n白い襟と、腰の巻物の筒。"},
    "healer": {"build": build_healer, "title": "誓金の祭服（ヒーラー）",
               "pieces": (("頭巾", "head", PREFIX + "_healer_hood"), ("祭服", "chest", PREFIX + "_healer_robe"),
                          ("裾", "legs", PREFIX + "_healer_legwear"), ("靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾と、額の金の輪。\n肩から前へ垂れる紺の帯と、\n腰の小さな香炉・背の金の天秤。\n白い祭服。"},
    "archer": {"build": build_archer, "title": "誓金の胴着（アーチャー）",
               "pieces": (("頭布", "head", PREFIX + "_archer_cap"), ("胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "白い布を巻いた頭布と、額の\n金の天秤の当て・紺の端。\n紺の肩掛けと、胸を渡る帯・\n背の白い石の矢筒。"},
    "rogue": {"build": build_rogue, "title": "誓金の装束（ローグ）",
              "pieces": (("沈黙面", "head", PREFIX + "_rogue_mask"), ("装束", "chest", PREFIX + "_rogue_garb"),
                         ("細袴", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "灰の頭巾と、口をおおう面布の\n金の封じの印。\n光喰いの膜の淡い肩掛けと、\n胸を交差する暗い帯。"},
    "monk": {"build": build_monk, "title": "誓金の道着（モンク）",
             "pieces": (("額環", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額をめぐる金の輪と、紺の結び紐。\n白い道着に、ななめにかけた\n白い石の数珠（金の親玉）。\n紺の袴と、すその金の筋。"},
}


# ================================================================ 18階のボスのレア「問いの法衣」（エピック・胴・どの職業も）

def build_robe():
    """問いの法衣：問いかけの像のまとう白い法衣。白い胴（すそが金）・紺の高い襟（金のふち）・肩をおおう白い肩掛け（金のふち）・
    胸の金の天秤と、光る問いの石・前の二枚の紺のすそ（金の文字）・背の長い白い垂れ（金の文字の縫い取り）と、欠けた光輪の刺繍
    （光る節）。胴と両腕のボーンだけに置く。"""
    g = GeoModel("question_robe", 64, 128)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "og_white", inflate=0.85, tags={"base": 4.8, "trim": "og_gold"})
    g.cube(B, "collar", (-4.6, 22.4, -2.6), (9, 3, 5), "og_navy", inflate=0.35, tags={"base": 3.4, "trim_top": "og_gold"})
    g.cube(B, "cape", (-5, 20.2, -3), (10, 3, 6), "og_white", inflate=0.4, tags={"base": 5.0, "trim": "og_gold"})
    g.cube(B, "scale", (-2, 16.0, -3.6), (4, 4, 1), "og_gold", tags={"base": 4.6, "scale": True})
    g.cube(B, "stone", (-0.5, 14.6, -4.1), (1, 1, 1), "og_smoke", inflate=0.1, glow=True, tags={"base": 3.2})
    pair(g, B, B, "front", (-4.6, 5.0, -3.3), (2, 8, 1), "og_navy", inflate=0.1, tags={"base": 3.4, "trim": "og_gold",
                                                                                      "script": True})
    g.cube(B, "belt", (-5, 11, -3.4), (10, 1, 7), "og_gold", inflate=0.1, tags={"base": 4.2, "text": True})
    g.cube(B, "skirt_front", (-2.6, 5.0, -3.25), (5, 6, 1), "og_white", tags={"base": 5.0, "trim": "og_gold", "script": True})
    g.cube(B, "opening", (-0.5, 5.0, -3.6), (1, 15, 1), "og_gold", inflate=-0.3, tags={"base": 4.6})
    g.cube(B, "back_drape", (-4, 3.0, 2.7), (8, 20, 1), "og_white", inflate=0.2, tags={"base": 4.8, "trim": "og_gold",
                                                                                      "script": True})
    # 背の欠けた光輪の刺繍（xy の面の輪。光る節）
    count, radius, cx, cy, z = 14, 3.0, 0.0, 17.0, 4.2
    for k in range(count - 2):
        a_deg = 360.0 / count * (k + 1.5)
        a = math.radians(a_deg)
        x, y = cx + math.cos(a) * radius, cy + math.sin(a) * radius
        lit = k % 3 == 1
        g.cube(B, f"halo_{k}", (x - 1.0, y - 0.5, z - 0.5), (2, 1, 1), "og_halo" if lit else "og_gold", inflate=-0.25,
               rot=(0, 0, a_deg + 90), pivot=(x, y, z), glow=lit, tags={"base": 3.0 if lit else 4.8})
    # 腕：白い広い袖と、金の袖口
    pair(g, RA, LA, "sleeve", (-8.2, 11.0, -2.2), (4, 13, 4), "og_white", inflate=0.6, tags={"base": 4.8})
    pair(g, RA, LA, "cuff", (-9.2, 10.4, -3.2), (6, 2, 6), "og_gold", inflate=-0.3, tags={"base": 4.4, "text": True})
    pair(g, RA, LA, "drape", (-8.8, 20.0, -2.8), (5, 3, 5), "og_white", inflate=0.15, rot=(0, 0, -10), pivot=(-5, 23, 0),
         tags={"base": 5.0, "trim": "og_gold"})
    return g


def export_robe(repo, out, icon_fn):
    g = build_robe()
    frames = fga.paint_model(g, OathgoldArmorPainter)
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
    if used > g.tex_h:
        raise SystemExit(g.name + "：絵の高さが足りない")
    g.save(repo, "armor", frames)
    fga.save_item_icons(repo, ["question_robe"], icon_fn)
    fga.preview(g, frames[0], os.path.join(out, "question_robe_preview.png"))
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    icon = [("問いの法衣", icon_fn("question_robe"))]
    views = [("正面", 180, 0), ("背中", 0, 0), ("斜め", -145, 14), ("横", -90, 0)]
    return {"label": "問いの法衣", "rarity": "エピック（18階のボスのレア・3%%）・Lv%d" % RARE_LEVEL,
            "note": "問いかけの像のまとう白い法衣。胸の金の天秤と\n光る問いの石・背の長い垂れと、欠けた光輪の刺繍\n（胴の防具。どの職業でも着られる）",
            "pairs": [(man, mtex), (g, frames[0])], "views": views, "icons": icon}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

class TabletPaint:
    """誓文盾の前の面：白い大理石に、金の内の縁と、誓いの文の四つの段（金の文字の刻みの短い線の並び。段ごとに、左に灯ったような
    明るい金の欠片の印）。上のアーチの中に、小さな金の光輪。前のほかの面（横・裏）は金。"""

    def paint_og_tablet(self, c):
        if float(c.n[2]) < 0.6:
            return self.paint_og_gold(c)
        x, y = float(c.p[0]), float(c.p[1])
        noise = (self.tex(c, 1991) - 0.5) * 0.3
        if abs(x) > 4.9 or y < -6.1:
            return pick(RAMPS["og_gold"], 4.6 + noise)
        r = math.hypot(x, y - 4.7)
        if y > 3.4 and 1.0 <= r <= 1.6:
            return pick(RAMPS["og_gold"], 5.0 + noise)
        for k, row in enumerate((2.4, 0.0, -2.4, -4.8)):
            if abs(y - row) < 0.45:
                if -4.3 <= x <= -3.3:
                    return pick(RAMPS["og_gold"], 5.6 + noise)
                xi = int(math.floor(x + 6.0))
                if -2.8 <= x <= 4.3 and (xi * 3 + k * 2) % 5 != 0:
                    return pick(RAMPS["og_gold"], 4.2 + noise)
        v = self.blob(c, 2.2, 1992)
        tone = 5.0 + noise
        if 0.47 < v < 0.53:
            tone -= 1.2
        return pick(RAMPS["og_marble"], tone)


class OathgoldShieldPainter(TabletPaint, OathgoldWeaponPainter):
    pass


def build_shield():
    """誓金の誓文盾：誓いの碑を写した、上がアーチの白い大理石の盾。前の面に、金の内の縁と、誓いの文の四つの段（TabletPaint）。
    金のふちと、上のアーチの段のふち・下のふち。まん中の上に小さな金の光輪。裏は金と、紺を巻いた握り。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((6.4, 7.4, 2.4), (5.2, 6.4, 4.2), (-7.0, 5.2, 5.6))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "og_tablet")
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "og_gold", tags={"base": 4.4})
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "og_gold", tags={"base": 4.4})
    m.box("rim_top", (-2.5, 7.4, 0.9), (2.5, 7.9, 2.9), "og_gold", tags={"base": 4.8})
    m.box("rim_bottom", (-6.1, -7.5, 0.9), (6.1, -7.0, 2.9), "og_gold", tags={"base": 3.8})
    for k, (y, narrow, wide) in enumerate(((6.4, 2.4, 4.2), (5.2, 4.2, 5.6))):
        for side, sign in (("l", -1), ("r", 1)):
            a, b = sign * (narrow - 0.1), sign * (wide + 0.1)
            m.box(f"rim_step_{side}_{k}", (min(a, b), y, 0.9), (max(a, b), y + 0.5, 2.9), "og_gold", tags={"base": 4.8})
    m.box("apex", (-0.6, 7.6, 1.6), (0.6, 8.6, 2.6), "og_gold", tags={"base": 5.0})
    for k, x in enumerate((-5.9, 5.9)):
        m.box(f"foot_{k}", (x - 0.7, -7.9, 1.2), (x + 0.7, -7.3, 2.6), "og_gold", tags={"base": 4.2})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "og_gold")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "og_gold")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "og_navy", tags={"wrap": True})
    return m


def export_shield(repo):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(OathgoldShieldPainter(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "誓金の誓文盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "誓いの碑を写した、上がアーチの白い大理石の盾\n金の縁・誓いの文の四つの段・上の小さな光輪",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("白い大理石・白の七宝・金", [RAMPS["og_marble"][i] for i in (3, 5)] + [RAMPS["og_plate"][4]]
         + [RAMPS["og_gold"][i] for i in (3, 4, 5)]),
        ("光輪・誓いの文・香の煙・膜（光る）", [HALO_GLOW[2], HALO_GLOW[4], OATH_GLOW[2], OATH_GLOW[4], SMOKE_GLOW[2], VEIL_GLOW[2]]),
        ("誓いの鋼・紺・白い布・灰・膜・継ぎ目", [RAMPS["og_steel"][4], RAMPS["og_navy"][4], RAMPS["og_white"][5], RAMPS["og_ash"][4],
                                          RAMPS["og_veil"][4], RAMPS["og_ink"][3]]),
    ]


def main():
    import oathgold_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_oathgold"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "誓金シリーズ（18階の工房の装備）／ 12月7日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, OathgoldArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            g = build_robe()
            frames = fga.paint_model(g, OathgoldArmorPainter)
            fga.preview(g, frames[0], os.path.join(out, "question_robe_preview.png"))
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS),
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "誓金シリーズの武器と盾（18階）",
                   "コモン（工房で作る）・Lv%d｜12月7日【補完】：11階からの武器は職業ごとに一段豪華な形（揺れる・めぐる・灯る部品）" % LEVEL,
                   rows, palette=palette())
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f18_sheet.png"), "18階のボスのレア（問いの法衣）",
                   "エピック・Lv%d｜12月7日【補完】：問いの法衣（胴・どの職業も。魔力とロスト耐性 +25%%）" % RARE_LEVEL,
                   [export_robe(repo, out, icons.icon)], palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", "rare_f18_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
