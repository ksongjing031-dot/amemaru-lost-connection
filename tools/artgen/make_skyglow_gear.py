"""天輝シリーズ（16階「天空の回廊」の職業ごとの装備。コモン）と、16階のボスのレア「双翼の外套」の見た目（12月6日【補完】）。

  python3 tools/artgen/make_skyglow_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（16階の天空の回廊から）：天門の**白金**（あたたかい白の金属の板）と**金の縁**・天門の**古代文字**（金の点の列）・
雲海の**雲の白**（ふくらみのある布）・空の**空色の布**・天翼兵の**白い羽根**と、双翼の**灰の羽根**・光の橋の**光の糸**と**金の日の円**。
16階のテーマ「空」「翼」「門」「光の橋」を形に入れる。15階の星見シリーズ（黒い回路石・青緑・夜空の色）・14階の蒼環シリーズ
（黒灰の鋼・黄と黒の縞）と見分けがつくよう、地の色を白金・空色・雲の白に、光る色をあたたかい光の白と金にした。
防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・浮かぶ部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝橋剣：光の糸でつないだ五枚の白金の板を、光の橋のように重ねた刃（板が浮いて、波のようにゆれる。振るうと締まる）。
              鍔は、光の橋の両はしの台を写した二つの小さな台（上に灯）と、金の横木
              門大剣：天門の扉の形の幅の広い刃（二枚の白金の扉・合わせ目の金の線・金の古代文字が一段ずつ灯る）。鍔は門の楣で、
              まん中の鍵穴が光る。刃にそって、光の輪が上り下りしながらめぐる
  ウィザード＝雲海書（魔導書）：空色の表紙（雲の模様と金の角）の書。上に小さな雲の島（白金の天門と雲のふくらみ）が浮かび、
              島から光の橋の板が一枚ずつかかっては消える。島のまわりを金の日の円がめぐる
  ヒーラー  ＝鍵鈴杖：16日目にガルドが渡すギルドの鍵を写した、長い鍵の形の鈴杖（三つ葉の鍵の頭・柄の下のはしの鍵の歯）。
              上の輪の中で白い鈴が揺れ、左右の小さな輪が回る
  アーチャー＝鯨弓：雲鯨のひれを写した、弦の側が白金・背の側が空色の腕。腕の先の尾びれが、泳ぐようにゆっくり打つ。
              握りの前に雲鯨の涙石と小さな雲。弦は光の糸
  ローグ    ＝羽刃：天翼兵の風切り羽を写した、白い羽根の形の刃（金の羽軸・斜め上へ流れる羽枝）。刃のまわりから、小さな白い
              羽根がこぼれて、ゆれながら舞い落ちる
  モンク    ＝雲拳：白金の拳と、手首の雲のふくらみ。手の甲の前で金の日の円が回る。手首の両がわに小さな白い翼
双翼の外套（エピック・胴・どの職業も）は、天門の双翼の白の翼と灰の翼の羽根を、金の糸でひとつに綴じた外套。背にたたんだ二枚の翼
（右は白・左は灰。風切り羽の先が金に光る）と、あいだの空色の布・まん中を綴じる光の糸・白い羽根の襟・胸の金の留め具。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/skyglow.md・docs/gear/rare_f16.md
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
from make_halo_gear import seg_ring  # noqa: E402

CREDIT = "AMEMARU: 天輝シリーズ（12月6日。tools/artgen/make_skyglow_gear.py で生成）"
PREFIX = "skyglow"
LEVEL = 64
RARE_LEVEL = 68


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 天門の白金（あたたかい白の金属の板）
    "sk_plat": ramp("#6A665C", "#878377", "#A4A094", "#C0BCAF", "#D8D4C8", "#ECE9DF", "#FFFDF6"),
    # 金の縁・楣・留め具（光らない）
    "sk_gold": ramp("#5C3E10", "#7A5418", "#966A22", "#B4842E", "#CEA046", "#E4BE68", "#F6DC98"),
    # 空色の布
    "sk_sky": ramp("#122438", "#1A3250", "#244668", "#325C86", "#4474A2", "#5A8CC0", "#76A8D8"),
    # 雲海の雲の白（ふくらみのある布）
    "sk_cloud": ramp("#8692A2", "#A0ACBC", "#B9C4D2", "#D0D9E4", "#E3EAF1", "#F1F5F9", "#FDFEFF"),
    # 天翼兵の白い羽根
    "sk_feather": ramp("#8E96A2", "#A8B0BC", "#C0C7D0", "#D5DAE1", "#E6EAEE", "#F3F5F7", "#FFFFFF"),
    # 双翼の灰の羽根
    "sk_ash": ramp("#3A4049", "#474E58", "#565E69", "#666F7B", "#78818E", "#8C95A2", "#A2AAB6"),
    # 夕暮れの空の色の布（ローグ）
    "sk_dusk": ramp("#100C18", "#181424", "#211B32", "#2B2340", "#362D4E", "#44395F", "#544872"),
    # 継ぎ目・目のすき間・鍵穴
    "sk_ink": ramp("#0B0D12", "#11141A", "#181C24", "#1F242E", "#282E3A", "#323946", "#3E4654"),
    # 風切りの芯（淡い青緑のガラス。光らない）
    "sk_glass": ramp("#24505A", "#326672", "#447E8C", "#5A98A6", "#76B2BE", "#9ACAD4", "#C4E4EA"),
})
# 光る所の色（光の絵にそのまま写す）
LIGHT_GLOW = ramp("#C4A456", "#DCBE78", "#EED690", "#F8E6B2", "#FFF4D6", "#FFFFFF")
SUN_GLOW = ramp("#C0841E", "#DAA236", "#EEBE56", "#F8D482", "#FFE9B6", "#FFF9E6")
WIND_GLOW = ramp("#3A98AC", "#56B4C6", "#7ACCDA", "#A2E0EA", "#CCF0F5", "#F0FFFF")


class SkyglowPaint:
    """天輝シリーズの塗り方（防具と武器で共通）。"""

    def paint_sk_plat(self, c):
        """白金の板：面ごとの明るさの差がはっきりした、あたたかい白。facet で面のまん中に斜めの面取りの影、panel で細い継ぎ目、
        letters で金の古代文字の点の列、groove で刃のまん中の溝（前と裏の2列が暗い）、trim／trim_top でふちを別の色に。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.6) + self.bevel(c, up=1.1, down=1.3) + (self.tex(c, 1611) - 0.5) * 0.14
        if min(d.values()) >= 2:
            tone -= 0.2
        if tags.get("facet") and side and c.W >= 4 and c.H >= 4 and (c.i + c.j) >= (c.W + c.H) // 2:
            tone -= 0.45
        if tags.get("panel") and side and c.H > 5 and c.j % 5 == 4:
            tone -= 0.9
        if tags.get("groove") and abs(float(c.n[2])) > 0.6 and c.W >= 4 and c.i in (c.W // 2 - 1, c.W // 2):
            tone -= 1.3
        col = pick(RAMPS["sk_plat"], tone)
        if tags.get("letters") and side and c.W >= 3 and c.H >= 3 and d["left"] > 0 and d["right"] > 0:
            u, v = plane_uv(c)
            ui, vi = int(math.floor(u)), int(math.floor(v))
            if vi % 3 == 1 and (ui * 5 + vi * 3 + self.eid(c)) % 4 != 0:
                col = pick(RAMPS["sk_gold"], 4.4)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.2)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4)
        return col

    def paint_sk_gold(self, c):
        """金（光らない）：面取りの明るさが強い。sun で前の面に日の円（まん中が明るく、まわりが輪）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.2) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 1621) - 0.5) * 0.3
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.7
        side = c.face.d not in ("up", "down")
        if tags.get("sun") and side and c.W >= 2 and c.H >= 2:
            r = math.hypot(c.i - (c.W - 1) / 2.0, c.j - (c.H - 1) / 2.0)
            tone = 5.8 if r < 0.8 else (4.6 if r < 1.7 else 3.2)
        if tags.get("gate") and abs(float(c.n[2])) > 0.6 and c.W >= 3 and c.H >= 3:
            # 天門の印：左右の柱と上のアーチが明るい金、まん中（門の中）が暗い
            tone = 5.2 if (c.i in (0, c.W - 1) or c.j == 0) else 2.2
        if tags.get("ring") and abs(float(c.n[2])) > 0.6 and c.W >= 3 and c.H >= 3:
            # 光輪の飾り：金の輪と、まん中の白
            if 0 < c.i < c.W - 1 and 0 < c.j < c.H - 1:
                return pick(RAMPS["sk_cloud"], 5.6)
            tone = 5.0 if (c.i + c.j) % 2 == 0 else 4.4
        return pick(RAMPS["sk_gold"], tone)

    def paint_sk_ink(self, c):
        tone = c.el.tags.get("base", 2.0) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1631) - 0.5) * 0.3
        return pick(RAMPS["sk_ink"], tone)

    def paint_sk_glass(self, c):
        """風切りの芯のガラス（光らない）：ふちが暗く、まん中が明るい。左上に光の点。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.4) + edge * 1.0 + (1.4 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + self.bevel(c, up=0.8, down=0.6) + (self.tex(c, 1641) - 0.5) * 0.3
        if c.el.tags.get("crescent") and c.W >= 3 and c.H >= 3:
            # 三日月の留め具：暗い板に、明るいガラスの三日月（左にふくらむ）
            moon = (c.i == 0 and 0 < c.j < c.H - 1) or (c.i == 1 and c.j in (0, c.H - 1)) or (c.i == 2 and c.j in (0, c.H - 1))
            if abs(float(c.n[2])) > 0.6:
                return pick(RAMPS["sk_glass"], 6.0) if moon else pick(RAMPS["sk_dusk"], 2.6)
        return pick(RAMPS["sk_glass"], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・lapel・pleats・toe_split・wrap（星見シリーズと同じ印）。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 1651) - 0.5) * 0.16 + (self.blob(c, 2.0, 1652) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4 + (self.tex(c, 1653) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4 + (self.tex(c, 1654) - 0.5) * 0.3)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 4.0))
        return col

    def paint_sk_sky(self, c):
        """空色の布：clouds で、すその雲の模様（いちばん下の列と、そのひとつ上のふくらみ）。"""
        tags = c.el.tags
        col = self.cloth(c, "sk_sky", tags.get("base", 3.4))
        if tags.get("clouds") and c.face.d not in ("up", "down") and c.W >= 3 and c.H >= 4:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            d = c.edge_dist()
            if d["bottom"] == 0 or (d["bottom"] == 1 and ui % 3 != 0) or (d["bottom"] == 2 and ui % 3 == 1):
                col = pick(RAMPS["sk_cloud"], 4.4 + 0.5 * d["bottom"])
        return col

    def paint_sk_cloud(self, c):
        """雲の白の布：ふくらみ（まとまった明るい斑）。threads で、前のまん中を金の糸の縫い目が下りる。"""
        tags = c.el.tags
        col = self.cloth(c, "sk_cloud", tags.get("base", 4.6))
        if tags.get("puff"):
            tone = tags.get("base", 4.6) + (self.blob(c, 1.5, 1655) - 0.5) * 0.9 + self.bevel(c, up=0.9, down=1.1)
            col = pick(RAMPS["sk_cloud"], tone)
        if tags.get("threads") and c.face.d not in ("up", "down") and c.W >= 3 and c.H >= 4 and float(c.n[2]) < -0.6:
            if c.i == c.W // 2 and c.j % 3 != 2:
                col = pick(RAMPS["sk_gold"], 4.8)
        return col

    def feather(self, c, ramp_name, base):
        """羽根：vane で、長い向きにそってななめの羽枝の筋（3ピクセルごとに少し暗い）。羽根の先（長い向きの終わり）が明るい。"""
        tags = c.el.tags
        tone = tags.get("base", base) + self.bevel(c, up=0.9, down=0.9) + (self.tex(c, 1661) - 0.5) * 0.2
        if tags.get("vane") and c.face.d not in ("up", "down"):
            along = c.i if c.W >= c.H else c.j
            across = c.j if c.W >= c.H else c.i
            if (along + across) % 3 == 0:
                tone -= 0.45
        return pick(RAMPS[ramp_name], tone)

    def paint_sk_feather(self, c):
        return self.feather(c, "sk_feather", 4.8)

    def paint_sk_ash(self, c):
        return self.feather(c, "sk_ash", 3.8)

    def paint_sk_dusk(self, c):
        return self.cloth(c, "sk_dusk", c.el.tags.get("base", 3.4))

    # ---------------------------------------------------------------- 光る所（武器とエピック）

    def paint_sk_light(self, c):
        """光の糸・光の橋の板・光の輪（あたたかい白）：まん中ほど明るい。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.0) + inner * 0.8 + (self.tex(c, 1671) - 0.5) * 0.4
        return glow_pick(LIGHT_GLOW, tone)

    def paint_sk_sun(self, c):
        """光る金（日の円・古代文字・羽根の先）：まん中ほど明るい。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.8) + inner * 1.2 + (self.tex(c, 1672) - 0.5) * 0.3
        return glow_pick(SUN_GLOW, tone)

    def paint_sk_wind(self, c):
        """光る風（淡い青緑）：風切りの刃のふち・めぐる三日月・風の帯。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1673) - 0.5) * 0.5
        return glow_pick(WIND_GLOW, tone)

    def paint_sk_page(self, c):
        """書の頁（雲の白の紙）：stack で横の面に紙の重なりの線。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 4.8) + (self.tex(c, 1681) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.6 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["sk_cloud"], tone)

    def paint_sk_script(self, c):
        """頁の上の、光る古代文字（文字のない所は透明）：横に並ぶ短い線。"""
        if c.face.d not in ("front", "back"):
            return None
        i, j = c.i, c.j
        e = self.eid(c)
        if j % 2 == 1 and 0 < i < c.W - 1 and (i * 3 + j + e) % 5 not in (0, 3):
            return LIGHT_GLOW[3] if (i + j) % 4 else SUN_GLOW[3]
        return None


class SkyglowArmorPainter(SkyglowPaint, RyumonPaint, ArmorPainter):
    pass


class SkyglowWeaponPainter(SkyglowPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def feather_wing(w, bone, name, root, side, lengths, base_angle, step, rise=1.1, z=7.5, mat="sk_feather", base=4.6):
    """羽根の翼：root（Java の座標）から、羽根の板を段に重ねる（下ほど長く、上へ行くほど立つ）。side は -1（左）か 1（右）。
    灼鋼の剣の真鍮の翼（make_scorch_steel_gear.wing）と同じ組み方で、白い羽根の筋を塗る。"""
    rx, ry, _ = root
    for k, L in enumerate(lengths):
        ang = base_angle + step * k
        a = math.radians(ang)
        by = ry + rise * k
        cx = rx + side * math.cos(a) * L / 2.0
        cy = by + math.sin(a) * L / 2.0
        w.centered(bone, f"{name}_{k}", (cx, cy, z + 0.5), (L, 2, 1), mat, inflate=-0.2 - 0.02 * k, rot_deg=side * ang, axis="z",
                   tags={"vane": True, "base": base + 0.25 * k})


PLANKS = ((6.0, 4), (9.4, 4), (12.8, 4), (16.2, 4), (19.6, 3))


def wave(k, amp, period, phase, steps=8, axis=1):
    """浮き板のゆれ：period 秒で一回りする波（k 番めの板は phase ずつ遅れる）。position の値（Bedrock）。"""
    frames = {}
    for i in range(steps + 1):
        t = period * i / steps
        v = [0, 0, 0]
        v[axis] = round(amp * math.sin(2.0 * math.pi * i / steps + phase * k), 3)
        frames["%.2f" % t] = v
    return frames


def build_sword():
    """橋剣：光の糸でつないだ白金の板を、橋のように重ねた刃（五枚の板が少しずつ離れて浮き、両のふちを光の糸がつなぐ）。鍔は、
    光の橋の両はしの台を写した二つの小さな白金の台（上に灯）と、それをつなぐ金の横木。いつもは、板が下から上へ波のようにゆれ、
    台の灯が息をする。攻撃のたびに、浮いた板がひとつに締まり（すき間が閉じる）、灯が強く光る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    for side in ("l", "r"):
        w.bone(f"lamp_{side}", (5.0 if side == "l" else 11.0, 5.9, 8), parent="root")
    for k, (y0, wd) in enumerate(PLANKS):
        w.bone(f"plank_{k}", (8, y0 + 1.5, 8), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "sk_gold", inflate=-0.2, tags={"base": 4.4})
    w.box("root", "pommel_lamp", (7.5, -3.6, 7.5), (1, 1, 1), "sk_light", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "sk_sky", inflate=0.12, tags={"wrap": True, "base": 3.4})
    # 鍔：金の横木と、両はしの二つの台（光の橋の台を写す。上に灯）
    w.box("root", "crossbar", (5.5, 4, 7.5), (5, 1, 1), "sk_gold", inflate=0.05, tags={"base": 4.4, "lines": True})
    for side, x in (("l", 5.0), ("r", 11.0)):
        w.centered("root", f"pedestal_{side}", (x, 4.5, 8), (2, 2, 2), "sk_plat", inflate=-0.05, tags={"base": 5.0, "trim_top": "sk_gold"})
        w.centered(f"lamp_{side}", f"lamp_{side}", (x, 5.9, 8), (1, 1, 1), "sk_light", inflate=-0.1, glow=True, tags={"base": 3.4})
    # 刃：五枚の白金の板（少しずつ離れて浮く。前と裏のまん中に金の鋲）と、切っ先
    for k, (y0, wd) in enumerate(PLANKS):
        x0 = 8 - wd / 2.0
        w.box(f"plank_{k}", f"plank_{k}", (x0, y0, 7.5), (wd, 3, 1), "sk_plat", inflate=-0.12 - 0.01 * (k % 2),
              tags={"base": 5.0 - 0.1 * k, "facet": True})
        w.centered(f"plank_{k}", f"rivet_{k}", (8, y0 + 1.5, 7.45), (1, 1, 1), "sk_gold", inflate=-0.3, tags={"base": 4.8})
        w.centered(f"plank_{k}", f"rivet_back_{k}", (8, y0 + 1.5, 8.55), (1, 1, 1), "sk_gold", inflate=-0.3, tags={"base": 4.8})
    w.box("plank_4", "tip_0", (7, 22.6, 7.5), (2, 1, 1), "sk_plat", inflate=-0.16, tags={"base": 5.3})
    w.box("plank_4", "tip_1", (7.5, 23.5, 7.5), (1, 1, 1), "sk_plat", inflate=-0.22, tags={"base": 5.6})
    # 板をつなぐ光の糸（両のふち。板のすき間で見える）
    for side, x in (("l", 6.3), ("r", 9.7)):
        w.centered("root", f"thread_{side}", (x, 14.3, 8), (1, 17, 1), "sk_light", inflate=-0.4, glow=True, tags={"base": 3.0})
    idle = {}
    for k in range(len(PLANKS)):
        idle[f"plank_{k}"] = {"position": wave(k, 0.35, 4.0, 0.9)}
    # 二つの台の灯が、かわるがわる息をする
    idle["lamp_l"] = repeat({"x": {"scale": {"0.0": [1, 1, 1], "1.0": [1.4, 1.4, 1.4], "2.0": [1, 1, 1]}}}, 2.0, 2)["x"]
    idle["lamp_r"] = repeat({"x": {"scale": {"0.0": [1.4, 1.4, 1.4], "1.0": [1, 1, 1], "2.0": [1.4, 1.4, 1.4]}}}, 2.0, 2)["x"]
    use = {}
    for k in range(len(PLANKS)):
        use[f"plank_{k}"] = {"position": {"0.0": [0, 0, 0], "0.1": [0, -0.4 * k, 0], "0.4": [0, -0.4 * k, 0], "0.6": [0, 0, 0]}}
    for side in ("l", "r"):
        use[f"lamp_{side}"] = {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 2.0, 2.0], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


LETTER_ROWS = (13.0, 15.4, 17.8, 20.2, 22.6, 25.0)


def build_greatsword():
    """門大剣：天門の扉の形の幅の広い刃（二枚の白金の扉・金の枠の柱・合わせ目の金の線・上のアーチ）。扉に光る金の古代文字が、
    下の段から一段ずつ灯る。鍔は門の楣（金）と白金の柱頭で、まん中に金の錠の板と、光る鍵穴。刃にそって、光の輪が上り下り
    しながらめぐる。攻撃のたびに、鍵穴が強く光り、輪が大きくなって速く回る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("keyhole", (8, 8.0, 8), parent="root")
    w.bone("halo", (8, 20, 8), parent="root")
    for k, y in enumerate(LETTER_ROWS):
        w.bone(f"row_{k}", (8, y, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "sk_gold", inflate=-0.15, tags={"base": 4.4})
    w.box("root", "pommel_gem", (7.5, -5.6, 7.5), (1, 1, 1), "sk_light", inflate=-0.15, glow=True, tags={"base": 2.8})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "sk_sky", inflate=0.12, tags={"wrap": True, "base": 3.4})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "sk_gold", inflate=-0.2)
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "sk_gold", inflate=-0.2)
    # 鍔：門の楣（金）と、左右の白金の柱頭
    w.box("root", "lintel", (3.5, 7, 6.5), (9, 2, 3), "sk_gold", inflate=-0.05, tags={"base": 4.2, "lines": True})
    w.box("root", "cap_l", (2.5, 6.6, 6.3), (1, 3, 3), "sk_plat", inflate=0.05, tags={"base": 4.8})
    w.box("root", "cap_r", (12.5, 6.6, 6.3), (1, 3, 3), "sk_plat", inflate=0.05, tags={"base": 4.4})
    # 刃：二枚の扉・金の枠の柱・合わせ目の線（前と裏）・上のアーチ
    w.box("root", "door_l", (5, 9, 7.5), (3, 20, 1), "sk_plat", tags={"base": 4.9, "panel": True})
    w.box("root", "door_r", (8, 9, 7.5), (3, 20, 1), "sk_plat", inflate=-0.02, tags={"base": 4.5, "panel": True})
    for side, x in (("l", 4), ("r", 11)):
        w.box("root", f"pillar_{side}", (x, 9, 7.25), (1, 20, 1), "sk_gold", inflate=0.3, tags={"base": 4.0, "lines": True})
        w.box("root", f"pillar_cap_{side}", (x, 29.3, 7.25), (1, 1, 1), "sk_gold", inflate=0.35, tags={"base": 4.8})
    w.box("root", "seam", (7.5, 9, 6.9), (1, 20, 1), "sk_gold", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "seam_back", (7.5, 9, 8.1), (1, 20, 1), "sk_gold", inflate=-0.3, tags={"base": 4.6})
    for k, (x0, wd, inf) in enumerate(((5.5, 5, 0.0), (6, 4, -0.03), (7, 2, -0.06))):
        w.box("root", f"arch_{k}", (x0, 29 + k, 7.5), (wd, 1, 1), "sk_plat", inflate=inf, tags={"base": 5.0 + 0.2 * k,
                                                                                               "trim_top": "sk_gold"})
    w.box("root", "arch_gem", (7.5, 31.8, 7.5), (1, 1, 1), "sk_sun", inflate=-0.1, glow=True, tags={"base": 3.2})
    # 光る金の古代文字（扉の前と裏に、短い線と点）
    for k, y in enumerate(LETTER_ROWS):
        for side, x in (("l", 6.0), ("r", 10.0)):
            wide = (k + (side == "r")) % 2 == 0
            size = (2, 1, 1) if wide else (1, 1, 1)
            w.centered(f"row_{k}", f"letter_{side}_{k}", (x, y, 7.35), size, "sk_sun", inflate=-0.36, glow=True, tags={"base": 2.6})
            w.centered(f"row_{k}", f"letter_back_{side}_{k}", (x, y, 8.65), size, "sk_sun", inflate=-0.36, glow=True,
                       tags={"base": 2.6})
    # 鍔（楣）のまん中の錠の板と鍵穴（前と裏）
    w.box("root", "lock", (7, 7.0, 6.0), (2, 2, 1), "sk_gold", inflate=-0.05, tags={"base": 4.8})
    w.box("root", "lock_back", (7, 7.0, 9.0), (2, 2, 1), "sk_gold", inflate=-0.05, tags={"base": 4.8})
    w.centered("keyhole", "keyhole", (8, 8.3, 6.0), (1, 1, 1), "sk_light", inflate=-0.28, glow=True, tags={"base": 3.6})
    w.centered("keyhole", "keyhole_slot", (8, 7.6, 6.0), (1, 1, 1), "sk_light", inflate=-0.36, glow=True, tags={"base": 3.0})
    w.centered("keyhole", "keyhole_back", (8, 8.3, 10.0), (1, 1, 1), "sk_light", inflate=-0.28, glow=True, tags={"base": 3.6})
    # 刃にそってめぐる光の輪
    seg_ring(w, "halo", "halo", (8, 20, 8), 4.8, 18, plane="xz", mat="sk_light", glow=True, thick=0.4, base=3.0,
             lit_every=3, lit_mat="sk_sun")
    idle = {"halo": {"rotation": {"0.0": [0, 0, 0], "3.0": [0, 180, 0], "6.0": [0, 360, 0]},
                     "position": {"0.0": [0, -7, 0], "3.0": [0, 7, 0], "6.0": [0, -7, 0]}},
            "keyhole": repeat({"keyhole": {"scale": {"0.0": [1, 1, 1], "1.0": [1.5, 1.5, 1.5], "2.0": [1, 1, 1]}}}, 2.0, 3)["keyhole"]}
    # 古代文字が、下の段から一段ずつ灯り（扉の中から浮かび出る）、そろうと、ひと息おいて消える
    for k in range(len(LETTER_ROWS)):
        t0 = 0.3 + 0.55 * k
        idle[f"row_{k}"] = {"scale": {"0.0": [0.2, 0.2, 0.2], "%.2f" % t0: [0.2, 0.2, 0.2], "%.2f" % (t0 + 0.2): [1, 1, 1],
                                      "4.80": [1, 1, 1], "5.20": [0.2, 0.2, 0.2], "6.0": [0.2, 0.2, 0.2]}}
    use = {"halo": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 1080, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.5, 1.5], "0.6": [1, 1, 1]}},
           "keyhole": {"scale": {"0.0": [1, 1, 1], "0.12": [2.2, 2.2, 2.2], "0.6": [1, 1, 1]}}}
    for k in range(len(LETTER_ROWS)):
        use[f"row_{k}"] = {"scale": {"0.0": [1.3, 1.3, 1.3], "0.4": [1.3, 1.3, 1.3], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 6.0, idle, 0.6, use)


BRIDGE = 7


def build_grimoire():
    """雲海書（杖から魔導書）：空色の表紙（すその雲の模様と金の角・金の背）と、雲の白の紙の頁に光る古代文字。本の上に、小さな
    雲の島（白金の地面と小さな天門・下の雲のふくらみ）が浮かび、島から小さな雲へ、光の橋の板が一枚ずつかかっては消える。島の
    まわりを金の日の円がめぐる（自分も回る）。めくれる頁。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    sx, sy, sz = cx, cy + 8.5, cz
    w.bone("isle", (sx, sy, sz))
    w.bone("orbit", (sx, sy + 1.0, sz), parent="isle")
    sun_c = (sx + 3.4, sy + 4.4, sz)
    w.bone("sun", sun_c, parent="orbit")
    bridge_c = (sx + 4.2, sy - 0.2, sz)
    bridge = []
    for k in range(BRIDGE):
        a_deg = 172.0 + (8.0 - 172.0) * (k + 0.5) / BRIDGE
        a = math.radians(a_deg)
        pos = (bridge_c[0] + math.cos(a) * 2.6, bridge_c[1] + math.sin(a) * 2.6, sz)
        bridge.append((a_deg, pos))
        w.bone(f"bridge_{k}", pos, parent="isle")
    # 表紙（裏が +z）と背・金の角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "sk_sky", tags={"base": 3.6, "clouds": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "sk_sky", inflate=-0.02, tags={"base": 3.6, "clouds": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "sk_gold", inflate=0.05, tags={"lines": True, "base": 4.0})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "sk_gold", inflate=0.06, tags={"base": 4.8})
    # 裏の金の日の円の留め金
    w.centered("book", "clasp", (8, 8.5, 9.2), (2, 2, 1), "sk_gold", inflate=0.05, tags={"base": 4.6, "sun": True})
    w.centered("book", "clasp_sun", (8, 8.5, 9.6), (1, 1, 1), "sk_sun", inflate=0.1, glow=True, tags={"base": 3.0})
    # 頁と、光る古代文字
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "sk_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "sk_page", inflate=-0.02, tags={"stack": True})
    w.box("book", "script_l", (3, 4.5, 6.85), (5, 8, 0), "sk_script", glow=True)
    w.box("book", "script_r", (8, 4.5, 6.85), (5, 8, 0), "sk_script", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "sk_page", tags={"base": 5.0})
    w.box("page", "turning_script", (8, 4.5, 6.88), (5, 8, 0), "sk_script", glow=True)
    # 浮かぶ雲の島：下の雲のふくらみ・白金の地面・小さな天門（中が光る）
    for k, (dx, dy, dz, size) in enumerate(((-1.4, -1.2, 0.0, (3, 2, 3)), (1.4, -1.4, 0.4, (3, 2, 2)), (0.0, -2.2, -0.4, (2, 1, 2)),
                                           (-0.2, -1.0, 1.2, (2, 1, 1)))):
        w.centered("isle", f"puff_{k}", (sx + dx, sy + dy, sz + dz), size, "sk_cloud", inflate=0.1 - 0.02 * k,
                   tags={"base": 5.0, "puff": True})
    w.centered("isle", "ground", (sx, sy + 0.2, sz), (5, 1, 3), "sk_plat", inflate=-0.05, tags={"base": 4.4})
    for k, x in enumerate((-1.2, 1.2)):
        w.centered("isle", f"gate_pillar_{k}", (sx + x, sy + 1.6, sz), (1, 2, 1), "sk_plat", inflate=-0.22, tags={"base": 5.0})
    w.centered("isle", "gate_lintel", (sx, sy + 2.7, sz), (3, 1, 1), "sk_gold", inflate=-0.22, tags={"base": 4.6})
    w.centered("isle", "gate_light", (sx, sy + 1.5, sz), (1, 2, 1), "sk_light", inflate=-0.32, glow=True, tags={"base": 3.4})
    # 島から伸びる光の橋の弧（板が一枚ずつかかり、ひと息おいて消える）と、その先の小さな雲
    seg_len = max(1, int(math.ceil(math.radians(164.0) * 2.6 / BRIDGE * 1.1 + 0.6)))
    for k, (a_deg, pos) in enumerate(bridge):
        w.centered(f"bridge_{k}", f"bridge_{k}", pos, (seg_len, 1, 1), "sk_light", inflate=-0.3 - 0.01 * (k % 2),
                   rot_deg=a_deg + 90, axis="z", glow=True, tags={"base": 3.0})
    w.centered("isle", "far_cloud", (sx + 6.9, sy - 0.9, sz), (2, 1, 2), "sk_cloud", inflate=0.1, tags={"base": 5.0, "puff": True})
    # 島のまわりをめぐる金の日の円（自分も回る。光る節で回るのが見える）
    seg_ring(w, "sun", "sun_ring", sun_c, 1.5, 10, plane="xy", mat="sk_sun", glow=True, thick=0.45, base=2.8,
             lit_every=2, lit_mat="sk_light")
    w.centered("sun", "sun_core", sun_c, (1, 1, 1), "sk_sun", inflate=0.15, glow=True, tags={"base": 3.8})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    idle = {"book": bob, "page": turn,
            "isle": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.9, 0], "3.0": [0, 0, 0], "4.5": [0, 0.9, 0], "6.0": [0, 0, 0]}},
            "orbit": spin("y", 6.0), "sun": spin("z", 3.0)}
    for k in range(BRIDGE):
        t0 = 0.4 + 0.35 * k
        idle[f"bridge_{k}"] = {"scale": {"0.0": [0.05, 0.05, 0.05], "%.2f" % t0: [0.05, 0.05, 0.05],
                                         "%.2f" % (t0 + 0.2): [1, 1, 1], "4.60": [1, 1, 1], "5.00": [0.05, 0.05, 0.05],
                                         "6.0": [0.05, 0.05, 0.05]}}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "isle": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.6, 0], "0.7": [0, 0, 0]},
                 "scale": {"0.0": [1, 1, 1], "0.15": [1.3, 1.3, 1.3], "0.7": [1, 1, 1]}},
        "orbit": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]}},
        "sun": {"scale": {"0.0": [1, 1, 1], "0.15": [1.6, 1.6, 1.6], "0.7": [1, 1, 1]}},
    }
    for k in range(BRIDGE):
        use[f"bridge_{k}"] = {"scale": {"0.0": [1.3, 1.3, 1.3], "0.5": [1.3, 1.3, 1.3], "0.7": [1, 1, 1]}}
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """鍵鈴杖：ギルドの鍵を写した、長い鍵の形の鈴杖。白金の柄（金の節・空色の握り）の上に、三つ葉の形の鍵の頭（金の三つの輪。
    まん中に白金の要と、光る金の古代文字）。上の大きな輪の中に、白い鈴が下がって揺れ、舌が光る。柄の下のはしに、鍵の歯（金の板
    三枚。光る古代文字の点）。左右の小さな輪が、光る節を見せてゆっくり回る。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("bell", (8, 25.4, 8), parent="root")
    w.bone("hub", (8, 20.4, 8), parent="root")
    w.bone("lobe_l", (4.9, 20.2, 8), parent="root")
    w.bone("lobe_r", (11.1, 20.2, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "sk_gold", inflate=-0.3, tags={"base": 4.4})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 25, 1), "sk_plat", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "node", (7, 7, 7), (2, 2, 2), "sk_gold", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "sk_sky", inflate=-0.3, tags={"wrap": True, "base": 3.4})
    w.box("root", "collar", (7, 14.6, 7), (2, 2, 2), "sk_gold", inflate=-0.2, tags={"base": 4.2})
    # 柄の下のはしの、鍵の歯（金の板三枚と、光る古代文字の点）
    for k, (y, wd) in enumerate(((-5.6, 3), (-4.0, 2), (-2.4, 3))):
        w.box("root", f"bit_{k}", (8.4, y, 7.5), (wd, 1, 1), "sk_gold", inflate=0.05, tags={"base": 4.6 - 0.2 * k})
        w.centered("root", f"bit_letter_{k}", (8.4 + wd / 2.0, y + 0.5, 7.35), (1, 1, 1), "sk_sun", inflate=-0.34, glow=True,
                   tags={"base": 2.8})
    # 三つ葉の鍵の頭：上の大きな輪（中に鈴）と、左右の小さな輪・まん中の白金の要
    seg_ring(w, "root", "lobe_top", (8, 23.6, 8), 2.4, 16, plane="xy", mat="sk_gold", glow=False, thick=0.6, base=4.6)
    seg_ring(w, "lobe_l", "lobe_l", (4.9, 20.2, 8), 1.5, 10, plane="xy", mat="sk_gold", glow=False, thick=0.55, base=4.4,
             lit_every=5, lit_mat="sk_light")
    seg_ring(w, "lobe_r", "lobe_r", (11.1, 20.2, 8), 1.5, 10, plane="xy", mat="sk_gold", glow=False, thick=0.55, base=4.4,
             lit_every=5, lit_mat="sk_light")
    w.centered("root", "hub", (8, 20.0, 8), (2, 2, 2), "sk_plat", inflate=0.05, tags={"base": 5.0})
    w.centered("hub", "hub_letter", (8, 20.0, 6.9), (1, 1, 1), "sk_sun", inflate=-0.15, glow=True, tags={"base": 3.4})
    w.centered("hub", "hub_letter_back", (8, 20.0, 9.1), (1, 1, 1), "sk_sun", inflate=-0.15, glow=True, tags={"base": 3.4})
    # 上の輪の中に下がる白い鈴（上が細い。下のふちが広い）と、光る舌
    w.centered("bell", "hanger", (8, 25.5, 8), (1, 1, 1), "sk_gold", inflate=-0.3, tags={"base": 4.6})
    w.centered("bell", "bell_top", (8, 24.8, 8), (1, 1, 1), "sk_plat", inflate=0.05, tags={"base": 5.4})
    w.centered("bell", "bell_body", (8, 23.6, 8), (2, 2, 2), "sk_plat", tags={"base": 5.2})
    w.centered("bell", "bell_lip", (8, 22.5, 8), (3, 1, 3), "sk_plat", inflate=-0.15, tags={"base": 4.8, "trim": "sk_gold"})
    w.centered("bell", "clapper", (8, 21.95, 8), (1, 1, 1), "sk_light", inflate=-0.1, glow=True, tags={"base": 3.4})
    swing = {"bell": {"rotation": {"0.0": [0, 0, 0], "0.75": [0, 0, 10], "1.5": [0, 0, 0], "2.25": [0, 0, -10], "3.0": [0, 0, 0]}}}
    idle = {"bell": repeat(swing, 3.0, 2)["bell"], "lobe_l": spin("z", 6.0), "lobe_r": spin("z", 6.0, sign=-1),
            "hub": repeat({"hub": {"scale": {"0.0": [1, 1, 1], "1.0": [1.3, 1.3, 1.3], "2.0": [1, 1, 1]}}}, 2.0, 3)["hub"]}
    use = {"bell": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 26], "0.3": [0, 0, -18], "0.5": [0, 0, 8], "0.8": [0, 0, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.15": [1.2, 1.2, 1.2], "0.8": [1, 1, 1]}},
           "hub": {"scale": {"0.0": [1, 1, 1], "0.12": [1.8, 1.8, 1.8], "0.8": [1, 1, 1]}},
           "lobe_l": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 0, 360]}},
           "lobe_r": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 0, -360]}}}
    return w, anim(w.name, 6.0, idle, 0.8, use)


BOW_SEGS = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))


def build_bow():
    """鯨弓：雲鯨のひれを写した腕の弓（弦の側は白金、背の側は空色の二色。なめらかな板を重ねる）。腕の先に、雲鯨の尾びれ（二つに
    分かれた白金のひれ）が、泳ぐようにゆっくり打つ。握りの前に、雲鯨の涙石（光る）と、握りをかこむ小さな雲。弦は光の糸
    （ほかの弓と同じ所）。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("fluke_u", (10.4, 20.4, 8), parent="upper")
    w.bone("fluke_l", (10.4, -15.4, 8), parent="lower")
    w.bone("cloud", (7.0, 2.5, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "sk_sky", inflate=-0.1, tags={"wrap": True, "base": 3.4})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "sk_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "sk_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "sk_light", inflate=-0.1, glow=True)
    # 腕：弦の側の白金と、背の側の空色（雲鯨のひれの二色）
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"fin_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "sk_plat", inflate=0.2 - 0.01 * k, tags={"base": 5.0})
            w.box(bone, f"back_{k}", (x - 1.6, yy + 0.3, 7.5), (1, h, 1), "sk_sky", inflate=0.1 - 0.01 * k,
                  tags={"base": 3.8 + 0.2 * k})
    # 腕の先の尾びれ（二つに分かれた白金のひれ）
    for bone, y, sign in (("fluke_u", 20.4, 1), ("fluke_l", -15.4, -1)):
        w.centered(bone, "fluke_stem", (10.4, y + sign * 0.4, 8.0), (1, 2, 1), "sk_plat", inflate=0.05, tags={"base": 5.0})
        for side in (-1, 1):
            ang = sign * side * 32.0
            cx = 10.4 + side * 1.5 * math.cos(math.radians(32.0))
            cy = y + sign * (1.3 + 1.5 * math.sin(math.radians(32.0)))
            w.centered(bone, f"fluke_{'a' if side < 0 else 'b'}", (cx, cy, 8.0), (3, 1, 1), "sk_plat", inflate=0.08 - 0.02 * (side > 0),
                       rot_deg=ang, axis="z", tags={"base": 5.2, "trim": "sk_sky"})
    # 握りの前の雲鯨の涙石と、握りをかこむ小さな雲
    w.centered("root", "pearl", (6.6, 2.5, 8.0), (1, 1, 1), "sk_wind", inflate=0.15, glow=True, tags={"base": 4.0})
    for k, (dx, dy, dz, size) in enumerate(((-0.6, 1.6, 0.0, (2, 1, 2)), (-0.8, -1.2, 0.3, (2, 1, 2)), (-1.6, 0.4, -0.2, (1, 2, 2)))):
        w.centered("cloud", f"puff_{k}", (7.0 + dx, 2.5 + dy, 8.0 + dz), size, "sk_cloud", inflate=0.05 - 0.02 * k,
                   tags={"base": 5.0, "puff": True})
    # 光の糸の弦（x 10.75〜11.0。ほかの弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "sk_light", inflate=-0.38, glow=True, tags={"base": 3.4})
    beat_u = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 12], "2.0": [0, 0, 0], "3.0": [0, 0, -8], "4.0": [0, 0, 0]}}
    beat_l = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, -12], "2.0": [0, 0, 0], "3.0": [0, 0, 8], "4.0": [0, 0, 0]}}
    idle = {"fluke_u": beat_u, "fluke_l": beat_l,
            "upper": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 1.0], "4.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -1.0], "4.0": [0, 0, 0]}},
            "cloud": {"position": {"0.0": [0, 0, 0], "2.0": [0, 0.4, 0], "4.0": [0, 0, 0]}}}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -7], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 7], "0.5": [0, 0, 0]}},
           "fluke_u": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 26], "0.5": [0, 0, 0]}},
           "fluke_l": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -26], "0.5": [0, 0, 0]}},
           "cloud": {"scale": {"0.0": [1, 1, 1], "0.1": [1.4, 1.4, 1.4], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


FEATHERS = ((5.0, 9.0, 7.2, -18), (11.2, 12.0, 8.8, 22), (5.8, 14.6, 8.9, -30))
BARBS = (2, 2, 3, 3, 3, 3, 3, 2, 2, 1)
DRIFT = 3.0


def drift(k, fall=6.0, steps=6):
    """k 番めの羽根の舞い落ち（DRIFT 秒で一回り。羽根ごとに DRIFT/3 秒ずつずらす。ずらした羽根は、自分の一回りの終わりで、
    pre／post の飛びで、はじめの所へ戻る）。"""
    t0 = DRIFT * k / len(FEATHERS)

    def vals(tau):
        f = tau / DRIFT
        pos = [round(0.6 * math.sin(f * 3.0 * math.pi), 3), round(-fall * f, 3), 0]
        rot = [0, 0, round(16.0 * math.sin(f * 3.0 * math.pi + 0.8), 3)]
        sc = 1.0 if f <= 0.75 else max(0.05, 1.0 - (f - 0.75) / 0.25 * 0.95)
        return {"position": pos, "rotation": rot, "scale": [round(sc, 3)] * 3}

    out = {"position": {}, "rotation": {}, "scale": {}}
    for i in range(steps + 1):
        tau = DRIFT * i / steps
        v = vals(tau)
        if t0 == 0.0:
            for ch in out:
                out[ch]["%.2f" % tau] = v[ch]
            continue
        if i == steps:
            continue
        t = t0 + tau
        if t >= DRIFT - 1e-6:
            t -= DRIFT
        for ch in out:
            out[ch]["%.2f" % t] = v[ch]
            if abs(t) < 1e-6:
                out[ch]["%.2f" % DRIFT] = v[ch]
    if t0 > 0.0:
        start, end = vals(0.0), vals(DRIFT)
        for ch in out:
            out[ch]["%.2f" % t0] = {"pre": end[ch], "post": start[ch]}
    return {ch: dict(sorted(frames.items(), key=lambda kv: float(kv[0]))) for ch, frames in out.items()}


def build_daggers():
    """羽刃：天翼兵の風切り羽を写した、白い羽根の形の刃（芯に金の羽軸。羽枝が左右へ、斜め上へ流れる。先が細くなる）。金の鍔と、
    光る風の玉。手を振るたびに、刃のまわりから小さな白い羽根がこぼれて、ゆれながら舞い落ちる（いつも、三枚が順に）。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    for k, (x, y, z, rz) in enumerate(FEATHERS):
        w.bone(f"down_{k}", (x, y, z), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "sk_gold", inflate=-0.15, tags={"base": 4.4})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "sk_sky", inflate=0.15, tags={"wrap": True, "base": 3.2})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "sk_gold", inflate=-0.15, tags={"base": 4.4})
    w.box("root", "guard_wind_f", (7.5, 3.8, 6.6), (1, 1, 1), "sk_wind", inflate=-0.1, glow=True, tags={"base": 3.4})
    w.box("root", "guard_wind_b", (7.5, 3.8, 8.4), (1, 1, 1), "sk_wind", inflate=-0.1, glow=True, tags={"base": 3.4})
    # 羽根の刃：金の羽軸と、斜め上へ流れる羽枝を重ねた左右の羽弁（下は短く、三分の一あたりがいちばん長く、先へ細くなる。
    # 前の羽弁〈左〉は、うしろ〈右〉より細い。風切り羽の形。羽枝は1本ずつ重ねて、ふちを細かいぎざぎざに）
    w.box("root", "rachis", (7.5, 4.6, 7.5), (1, 12, 1), "sk_gold", inflate=-0.15, tags={"base": 4.8})
    for k, length in enumerate(BARBS):
        y = 5.2 + 1.05 * k
        for side, narrow in ((-1, 0.8), (1, 1.0)):
            reach = max(1, int(round(length * narrow)))
            a = math.radians(35.0)
            cx = 8 + side * (0.35 + math.cos(a) * reach / 2.0)
            cy = y + math.sin(a) * reach / 2.0
            w.centered("root", f"barb_{'l' if side < 0 else 'r'}_{k}", (cx, cy, 8.0), (reach, 2, 1), "sk_feather",
                       inflate=-0.15 - 0.012 * k, rot_deg=side * 35.0, axis="z",
                       tags={"base": 5.2 - 0.05 * k + (0.2 if side > 0 else -0.2), "vane": True})
    w.box("root", "tip_0", (7.5, 15.8, 7.5), (1, 1, 1), "sk_feather", inflate=-0.24, tags={"base": 5.4})
    w.box("root", "tip_1", (7.5, 16.6, 7.5), (1, 1, 1), "sk_feather", inflate=-0.32, tags={"base": 5.6})
    # こぼれて舞い落ちる小さな羽根（白い羽弁と、金の羽軸）
    for k, (x, y, z, rz) in enumerate(FEATHERS):
        w.centered(f"down_{k}", f"down_{k}", (x, y, z), (1, 2, 1), "sk_feather", inflate=-0.18, rot_deg=rz, axis="z",
                   tags={"base": 5.4, "vane": True})
        w.centered(f"down_{k}", f"down_shaft_{k}", (x, y - 0.95, z), (1, 1, 1), "sk_gold", inflate=-0.38, rot_deg=rz, axis="z",
                   tags={"base": 4.8})
    idle = {f"down_{k}": drift(k) for k in range(len(FEATHERS))}
    use = {}
    for k, (x, y, z, rz) in enumerate(FEATHERS):
        out = 1 if x > 8 else -1
        use[f"down_{k}"] = {"position": {"0.0": [0, 0, 0], "0.15": [out * 2.0, 1.0, 0], "0.5": [0, 0, 0]},
                            "scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.5, 1.5], "0.5": [1, 1, 1]}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


def build_gauntlets():
    """雲拳（腕の座標。Java 版の籠手と同じ。両手にはめる）：白金の甲と拳（金の節の帯）、手首の雲のふくらみ（金の帯）。手の甲の
    前で、金の日の円が回る（光る節）。手首の両がわに小さな白い翼。攻撃のたびに、日の円が強く光り、翼がひらく。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("sun", (8, 7.8, 4.0), parent="root")
    w.bone("cloud", (8, 4.4, 8), parent="root")
    w.bone("wing_l", (5.2, 4.8, 8), parent="root")
    w.bone("wing_r", (10.8, 4.8, 8), parent="root")
    # 手首の雲のふくらみ
    w.box("cloud", "cuff", (5.5, 3.6, 5.5), (5, 2, 5), "sk_cloud", inflate=0.35, tags={"base": 4.8, "puff": True})
    for k, (frm, size) in enumerate((((6, 3.2, 4.6), (4, 2, 1)), ((6, 3.2, 10.4), (4, 2, 1)), ((4.6, 3.2, 6), (1, 2, 4)),
                                     ((10.4, 3.2, 6), (1, 2, 4)))):
        w.box("cloud", f"puff_{k}", frm, size, "sk_cloud", inflate=0.25 - 0.02 * k, tags={"base": 5.0, "puff": True})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "sk_gold", inflate=0.3, tags={"base": 4.4})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "sk_plat", inflate=0.05, tags={"base": 4.6, "facet": True})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "sk_plat", inflate=-0.05, tags={"base": 4.4})
    w.box("root", "knuckle_band", (5.5, 9.0, 5.5), (5, 1, 5), "sk_gold", inflate=0.12, tags={"base": 4.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "sk_plat", inflate=0.2, tags={"base": 5.0, "facet": True})
    # 手の甲の金の台と、前で回る日の円
    w.box("root", "sun_plate", (6.5, 6.8, 4.6), (3, 2, 1), "sk_gold", tags={"base": 4.6, "sun": True})
    seg_ring(w, "sun", "sun_ring", (8, 7.8, 4.0), 1.5, 10, plane="xy", mat="sk_sun", glow=True, thick=0.45, base=2.6,
             lit_every=2, lit_mat="sk_light")
    w.centered("sun", "sun_core", (8, 7.8, 4.0), (1, 1, 1), "sk_sun", inflate=0.1, glow=True, tags={"base": 3.6})
    # 手首の両がわの小さな白い翼
    feather_wing(w, "wing_l", "wing_l", (5.2, 4.4, 0), -1, (3, 2), 24.0, 24.0, rise=0.9)
    feather_wing(w, "wing_r", "wing_r", (10.8, 4.4, 0), 1, (3, 2), 24.0, 24.0, rise=0.9)
    idle = {"sun": spin("z", 4.0),
            "cloud": repeat({"cloud": {"scale": {"0.0": [1, 1, 1], "1.0": [1.06, 1.1, 1.06], "2.0": [1, 1, 1]}}}, 2.0, 2)["cloud"],
            "wing_l": repeat({"wing_l": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, -10], "2.0": [0, 0, 0]}}}, 2.0, 2)["wing_l"],
            "wing_r": repeat({"wing_r": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 10], "2.0": [0, 0, 0]}}}, 2.0, 2)["wing_r"]}
    use = {"sun": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 540]},
                   "scale": {"0.0": [1, 1, 1], "0.08": [1.9, 1.9, 1.9], "0.5": [1, 1, 1]}},
           "cloud": {"scale": {"0.0": [1, 1, 1], "0.1": [1.25, 1.2, 1.25], "0.5": [1, 1, 1]}},
           "wing_l": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, -28], "0.5": [0, 0, 0]}},
           "wing_r": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, 28], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "天輝の橋剣（ナイト）",
     "光の糸でつないだ五枚の白金の板の刃（波のようにゆれる）\n鍔は光の橋の両はしの台を写した二つの台と灯"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "天輝の門大剣（ナイト）",
     "天門の扉の形の刃（金の古代文字が一段ずつ灯る）\n鍔の光る鍵穴・刃にそってめぐる光の輪"),
    (build_grimoire, "staff", grimoire_display, "天輝の雲海書（ウィザード）",
     "空色の表紙と、頁に光る古代文字・上に浮かぶ雲の島\nかかっては消える光の橋・島をめぐる金の日の円"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "天輝の鍵鈴杖（ヒーラー）",
     "ギルドの鍵を写した長い鍵の形（下のはしに鍵の歯）\n三つ葉の鍵の頭と、上の輪の中で揺れる白い鈴"),
    (build_bow, "bow", lambda: java_display("bow"), "天輝の鯨弓（アーチャー）",
     "雲鯨のひれを写した白金と空色の腕\n腕の先で打つ尾びれ・握りの涙石と小さな雲"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "天輝の羽刃（ローグ）",
     "天翼兵の風切り羽を写した、白い羽根の形の刃と金の羽軸\n刃のまわりからこぼれて舞い落ちる小さな羽根"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "天輝の雲拳（モンク）",
     "白金の拳と、手首の雲のふくらみ・小さな白い翼\n手の甲の前で回る金の日の円（両手にはめる）"),
)


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), SkyglowWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 翼兜：白金の兜・金の面頬と目のすき間・頭の上の金の稜線・左右に三枚ずつの白い羽根（後ろ上へ反る）
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "sk_plat", inflate=1.0, tags={"base": 4.8, "facet": True})
    g.cube(H, "visor", (-3.5, 26.4, -5.35), (7, 2, 1), "sk_gold", tags={"base": 3.8})
    g.cube(H, "eye_slit", (-3.0, 26.9, -5.7), (6, 1, 1), "sk_ink", inflate=-0.2, tags={"base": 1.4})
    g.cube(H, "crest", (-0.5, 32.4, -4), (1, 2, 8), "sk_gold", inflate=0.05, tags={"base": 4.4})
    g.cube(H, "brow_feather", (-0.5, 28.8, -5.6), (1, 4, 1), "sk_gold", rot=(-12, 0, 0), pivot=(0, 28.8, -5.1),
           tags={"base": 4.8, "lines": True})
    for k, (L, ang, z0) in enumerate(((6, 14, -1.8), (5, 26, -0.2), (4, 38, 1.4))):
        pair(g, H, H, f"wing_{k}", (-6.6, 26.5, z0), (1, L, 2), "sk_feather", inflate=0.02 * k, rot=(0, 0, -ang),
             pivot=(-6.1, 26.5, z0 + 1.0), tags={"base": 5.0 - 0.3 * k, "vane": True})
    # 胸甲：白金の胸甲・胸の金の日の円・金の帯・草摺（ふちが金）
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "sk_plat", inflate=1.0, tags={"base": 4.8, "facet": True, "trim": "sk_gold"})
    g.cube(B, "emblem", (-2, 16.5, -3.4), (4, 4, 1), "sk_gold", tags={"base": 4.4, "gate": True})
    pair(g, B, B, "back_wing", (-3.8, 14.0, 2.9), (3, 8, 1), "sk_feather", rot=(0, 0, -8), pivot=(-2.3, 22.0, 3.4),
         tags={"base": 4.8, "vane": True, "trim": "sk_gold"})
    g.cube(B, "neck_rim", (-4.5, 23.4, -3.5), (9, 1, 7), "sk_gold", inflate=-0.1, tags={"base": 4.2})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "sk_gold", inflate=-0.2, tags={"base": 3.8})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "sk_plat", tags={"base": 4.4, "trim": "sk_gold"})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "sk_plat", tags={"base": 4.2, "trim": "sk_gold"})
    # 腕：空色の下着に、白金の二の腕と小手・肩当て（白金の板と、たたんだ翼のような白い羽根の板）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "sk_sky", inflate=0.55, tags={"base": 3.2})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "sk_plat", inflate=-0.3, tags={"base": 4.6})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "sk_plat", inflate=-0.3, tags={"base": 4.8, "trim": "sk_gold"})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "sk_plat", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 5.0, "facet": True, "trim": "sk_gold"})
    pair(g, RA, LA, "pauldron_1", (-9.8, 20.0, -3.0), (6, 2, 6), "sk_feather", rot=(0, 0, -20), pivot=(-5, 23, 0),
         tags={"base": 4.8, "vane": True})
    pair(g, RA, LA, "pauldron_2", (-9.6, 18.6, -2.6), (5, 2, 5), "sk_feather", rot=(0, 0, -28), pivot=(-5, 23, 0),
         tags={"base": 4.4, "vane": True})
    # 脚甲：白金と、金の膝
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "sk_plat", inflate=0.6, tags={"base": 4.6})
    pair(g, RL, LL, "knee", (-3.0, 4.6, -3.1), (1, 4, 1), "sk_gold", rot=(0, 0, -18), pivot=(-2.5, 4.6, -2.6),
         tags={"base": 4.6, "lines": True})
    pair(g, RL, LL, "knee_2", (-2.0, 4.8, -3.0), (1, 3, 1), "sk_gold", rot=(0, 0, -34), pivot=(-1.5, 4.8, -2.5),
         tags={"base": 4.2, "lines": True})
    # 鉄靴：白金と、金のつま先と底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "sk_plat", inflate=0.8, tags={"base": 4.5, "trim_top": "sk_gold"})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "sk_gold", inflate=-0.05, tags={"base": 3.4})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "sk_gold", inflate=0.05, tags={"base": 4.6})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 雲帽：つばの広い空色のとんがり帽子・帽子のまわりの雲の帯（ふくらみ）・前の金の日の飾り
    g.cube(H, "brim", (-6.5, 31, -6.5), (13, 1, 13), "sk_sky", inflate=0.1, tags={"base": 3.2})
    g.cube(H, "crown", (-4, 32, -4), (8, 3, 8), "sk_sky", inflate=0.3, tags={"base": 3.6})
    g.cube(H, "crown_1", (-3, 35, -3), (6, 2, 6), "sk_sky", inflate=0.2, tags={"base": 3.8})
    g.cube(H, "crown_2", (-2, 37, -2), (4, 2, 4), "sk_sky", inflate=0.1, tags={"base": 4.0})
    g.cube(H, "tip", (-1, 38.6, 0), (2, 2, 2), "sk_sky", rot=(-24, 0, 0), pivot=(0, 38.6, 1), tags={"base": 4.2})
    g.cube(H, "cloud_band", (-4.5, 32, -4.5), (9, 1, 9), "sk_cloud", inflate=0.35, tags={"base": 4.8, "puff": True})
    for k, (frm, size) in enumerate((((-5.6, 32.0, -2.0), (2, 2, 4)), ((3.6, 32.0, -1.0), (2, 2, 3)), ((-2.0, 32.0, 3.6), (4, 2, 2)),
                                     ((-4.0, 32.2, -5.4), (3, 2, 2)))):
        g.cube(H, f"cloud_{k}", frm, size, "sk_cloud", inflate=0.1 - 0.02 * k, tags={"base": 5.0, "puff": True})
    g.cube(H, "sun", (0.2, 32.6, -5.2), (2, 2, 1), "sk_gold", tags={"base": 4.6, "sun": True})
    # 雲衣：空色の長い上着（すその雲の模様）・雲の白の襟・胸の金の日の円・金の帯
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "sk_sky", inflate=0.75, tags={"base": 3.4})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "sk_cloud", inflate=0.3, tags={"base": 4.8, "puff": True})
    g.cube(B, "sun", (-1, 17.4, -3.05), (2, 2, 1), "sk_gold", tags={"base": 4.6, "sun": True})
    pair(g, B, B, "lapel", (-3.2, 15, -3.05), (1, 7, 1), "sk_cloud", tags={"base": 5.0})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "sk_gold", inflate=0.12, tags={"base": 4.0})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "sk_sky", tags={"base": 3.3, "clouds": True})
    g.cube(B, "tail_back", (-4, 6.5, 2.3), (8, 6, 1), "sk_sky", tags={"base": 3.2, "clouds": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sk_sky", inflate=0.5, tags={"base": 3.4})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "sk_cloud", inflate=-0.4, tags={"base": 4.8, "puff": True})
    # 下衣：空色と、すその雲の白
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "sk_sky", inflate=0.75, tags={"base": 3.3, "clouds": True})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "sk_cloud", inflate=0.5, tags={"base": 4.6, "puff": True})
    # 短靴：空色と、金の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "sk_sky", inflate=0.6, tags={"base": 3.4})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "sk_gold", tags={"base": 4.6})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 頭巾：雲の白の頭巾・額の金の糸の帯・頭の上に浮かぶ金の光輪（光らない）
    hood(g, "sk_cloud", tags={"base": 4.8})
    g.cube(H, "band", (-4.5, 29.4, -5.3), (9, 1, 1), "sk_gold", tags={"base": 4.4})
    g.cube(H, "brow_halo", (-1.5, 29.0, -5.6), (3, 3, 1), "sk_gold", inflate=-0.05, tags={"base": 4.8, "ring": True})
    # 法衣：雲の白の長い法衣（前を金の糸の縫い目が下りる）・金の襟・空色の帯・背の金の日と、垂れる二本の空色の布
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "sk_cloud", inflate=0.75, tags={"base": 5.0, "threads": True})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "sk_cloud", inflate=0.3, tags={"base": 4.6, "trim_top": "sk_gold"})
    g.cube(B, "sash", (-5, 11, -3.25), (10, 1, 6), "sk_sky", inflate=0.12, tags={"base": 3.6})
    g.cube(B, "clasp", (-1.5, 19.0, -3.3), (3, 3, 1), "sk_gold", tags={"base": 4.8, "ring": True})
    pair(g, B, B, "stole", (-3.7, 7.6, -3.35), (1, 15, 1), "sk_sky", inflate=0.05, tags={"base": 3.8, "trim": "sk_gold"})
    pair(g, RA, LA, "shoulder_feather", (-8.8, 21.8, -2.8), (5, 2, 5), "sk_feather", rot=(0, 0, -14), pivot=(-5, 23, 0),
         tags={"base": 5.0, "vane": True})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "sk_cloud", tags={"base": 4.6, "trim": "sk_gold"})
    g.cube(B, "back_sun", (-1.5, 18.0, 2.9), (3, 3, 1), "sk_gold", tags={"base": 4.4, "sun": True})
    for k, (x, rz) in enumerate(((-1.6, 8), (0.6, -8))):
        g.cube(B, f"back_tail_{k}", (x, 11.6, 3.0), (1, 6, 1), "sk_sky", inflate=-0.05, rot=(-6, 0, rz), pivot=(x + 0.5, 17.6, 3.2),
               tags={"base": 3.6, "trim": "sk_gold"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sk_cloud", inflate=0.5, tags={"base": 4.8})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "sk_cloud", inflate=-0.4, tags={"base": 4.6, "trim": "sk_gold"})
    # 裾：雲の白と、すその金
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "sk_cloud", inflate=0.75, tags={"base": 4.7})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "sk_gold", inflate=0.5, tags={"base": 4.2})
    # 靴：雲の白と、白金の底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "sk_cloud", inflate=0.6, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "sk_plat", inflate=0.05, tags={"base": 3.6})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 羽根帽：空色の帽子・金の帯・右の横に挿した、長い白い羽根と灰の羽根
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "sk_sky", inflate=0.75, tags={"base": 3.6})
    g.cube(H, "visor", (-4, 28.6, -6.6), (8, 1, 2), "sk_sky", tags={"base": 3.2})
    g.cube(H, "band", (-4.5, 30.4, -4.5), (9, 1, 9), "sk_gold", inflate=0.3, tags={"base": 4.2})
    for k, (L, rx, rz, z0, base) in enumerate(((7, -28, 10, -1.0, 5.2), (6, -42, 16, 0.2, 4.7), (5, -14, 4, -2.0, 4.9))):
        g.cube(H, f"plume_{k}", (-5.6 - 0.25 * k, 30.6, z0), (1, L, 2), "sk_feather", inflate=0.02 * k, rot=(rx, 0, rz),
               pivot=(-5.1 - 0.25 * k, 30.6, z0 + 1.0), tags={"base": base, "vane": True})
    # 胴着：空色の胴着・肩をおおう白い羽根の肩掛け（二段）・金の帯と留め具・背の白金の矢筒と、白い矢羽根
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "sk_sky", inflate=0.6, tags={"base": 3.6})
    g.cube(B, "feather_collar", (-5, 21, -3), (10, 3, 6), "sk_feather", inflate=0.3, tags={"base": 4.8, "vane": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "sk_gold", tags={"base": 3.8})
    g.cube(B, "buckle", (-1, 10.8, -3.9), (2, 1, 1), "sk_gold", inflate=0.1, tags={"base": 4.8})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "sk_plat", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 4.6, "panel": True})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "sk_gold", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "sk_feather", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 5.0})
    pair(g, RA, LA, "mantle_0", (-9, 21.4, -3), (6, 2, 6), "sk_feather", rot=(0, 0, -14), pivot=(-5, 23, 0),
         tags={"base": 4.9, "vane": True})
    pair(g, RA, LA, "mantle_1", (-9, 19.8, -3), (6, 2, 6), "sk_feather", rot=(0, 0, -22), pivot=(-5, 23, 0),
         tags={"base": 4.3, "vane": True})
    g.cube(B, "feather_clasp", (-0.5, 16.2, -3.3), (1, 3, 1), "sk_gold", rot=(0, 0, -20), pivot=(0, 16.2, -2.8),
           tags={"base": 4.8, "lines": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sk_sky", inflate=0.45, tags={"base": 3.5})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "sk_plat", inflate=-0.35, tags={"base": 4.6, "trim": "sk_gold"})
    # 脚絆：空色と、膝の白金の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "sk_sky", inflate=0.45, tags={"base": 3.4})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "sk_plat", tags={"base": 4.8})
    # 長靴：空色の長靴・白金のつま先・足首の白い羽根の房
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "sk_sky", inflate=0.7, tags={"base": 3.0})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.6), (3, 2, 1), "sk_plat", inflate=0.05, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "sk_ink", inflate=-0.1, tags={"base": 3.0})
    pair(g, RB, LB, "tuft", (-5.0, 3.8, -0.5), (1, 3, 2), "sk_feather", rot=(0, 0, 18), pivot=(-4.5, 3.8, 0.5),
         tags={"base": 5.0, "vane": True})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 面：夕暮れの空の色の頭巾・顔の下半分をおおう白金の面・目のすき間の奥の淡い青緑
    hood(g, "sk_dusk", tags={"base": 3.0})
    g.cube(H, "mask", (-4, 23.2, -5.15), (8, 4, 1), "sk_plat", tags={"base": 4.8, "facet": True})
    g.cube(H, "eyes_frame", (-3.6, 26.4, -5.3), (7, 2, 1), "sk_dusk", tags={"base": 2.4})
    pair(g, H, H, "eye", (-3.1, 26.7, -5.55), (2, 1, 1), "sk_glass", inflate=0.05, tags={"base": 4.4})
    pair(g, H, H, "cheek_wind", (-3.6, 24.6, -5.4), (2, 1, 1), "sk_glass", inflate=-0.2, rot=(0, 0, 16), pivot=(-2.6, 25.1, -4.9),
         tags={"base": 4.6})
    # 装束：夕暮れの空の色の装束・短い肩掛け（ふちが白金）・胸を交差する灰の帯・白金の帯と、風切りの芯の留め具・腰の袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "sk_dusk", inflate=0.6, tags={"base": 3.3})
    g.cube(B, "mantle", (-5, 21, -3), (10, 3, 6), "sk_dusk", inflate=0.35, tags={"base": 2.8, "trim": "sk_plat"})
    for k, (x, rz) in enumerate(((-2.4, 12), (0.4, -16))):
        g.cube(B, f"wind_tail_{k}", (x, 14.0, 3.0), (2, 7, 1), "sk_cloud", inflate=-0.05 + 0.03 * k, rot=(-24, 0, rz),
               pivot=(x + 1.0, 21.0, 3.2), tags={"base": 4.8, "trim": "sk_glass"})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "sk_ash", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.6})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "sk_ash", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.6})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "sk_plat", inflate=0.05, tags={"base": 4.4})
    g.cube(B, "sash_clasp", (-1.5, 9.6, -4.0), (3, 3, 1), "sk_glass", tags={"base": 4.2, "crescent": True})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "sk_ash", tags={"base": 3.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sk_dusk", inflate=0.45, tags={"base": 3.2})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "sk_plat", inflate=-0.35, tags={"base": 4.6})
    # 右の肩の、三日月の形の白金の当て
    g.cube(RA, "crescent_0", (-9.4, 22.6, -2.5), (5, 1, 5), "sk_plat", rot=(0, 0, -14), pivot=(-6.9, 23.1, 0),
           tags={"base": 5.0})
    g.cube(RA, "crescent_1", (-9.9, 21.2, -2.0), (2, 2, 4), "sk_plat", rot=(0, 0, -30), pivot=(-8.9, 22.2, 0),
           tags={"base": 4.6})
    # 細袴：夕暮れの色と、すねの白金の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "sk_dusk", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "sk_plat", tags={"base": 4.6})
    # 足袋：夕暮れの色と、雲の白の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "sk_dusk", inflate=0.6, tags={"toe_split": True, "base": 3.0})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "sk_cloud", inflate=-0.2, tags={"base": 4.0})
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：雲の白の鉢巻・額の金の日の円・うしろに垂れる二本の端（すそが金）
    g.cube(H, "band", (-4, 29.05, -4), (8, 1, 8), "sk_cloud", inflate=1.05, tags={"base": 4.8})
    g.cube(H, "sun", (-1.5, 28.6, -5.5), (3, 2, 1), "sk_gold", inflate=-0.05, tags={"base": 4.6, "sun": True})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "sk_cloud", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 4.6, "trim": "sk_gold"})
    # 道着：雲の白の道着（空色の打ち合わせ）・空色の帯と金の結び目・空色の腕の巻き布・白金の肩の当て
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "sk_cloud", inflate=0.6, tags={"lapel": "sk_sky", "lapel_tone": 3.6, "base": 4.8})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "sk_sky", inflate=-0.2, tags={"base": 3.4})
    g.cube(B, "knot", (-1.5, 10.6, -4.2), (3, 2, 1), "sk_cloud", inflate=0.15, tags={"base": 5.0, "puff": True})
    g.cube(B, "back_cloud", (-2.5, 10.0, 2.9), (5, 3, 2), "sk_cloud", inflate=0.1, tags={"base": 5.0, "puff": True})
    pair(g, B, B, "back_puff", (-3.8, 10.6, 3.2), (2, 2, 2), "sk_cloud", inflate=0.05, tags={"base": 5.2, "puff": True})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, -4.1), (1, 4, 1), "sk_sky", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, -3.6),
               tags={"base": 3.6, "trim": "sk_gold"})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "sk_cloud", inflate=0.45, tags={"base": 4.7, "trim": "sk_gold"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "sk_sky", inflate=0.4, tags={"wrap": True, "base": 3.4})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "sk_plat", inflate=-0.05, tags={"base": 4.8})
    # 袴：空色の袴（ひだ）と、すその雲の白
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "sk_sky", inflate=0.8, tags={"pleats": True, "base": 3.4, "clouds": True})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "sk_cloud", inflate=-0.05, tags={"base": 4.8})
    # 草鞋：白金の底・空色の鼻緒と足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "sk_plat", inflate=-0.2, tags={"base": 3.8})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "sk_sky", tags={"base": 3.8})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "sk_sky", inflate=-0.05, tags={"base": 3.6})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "天輝の重鎧（ナイト）",
               "pieces": (("翼兜", "head", PREFIX + "_knight_helm"), ("胸甲", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "白金の兜と、こめかみの白い羽根・\n額の金の羽根・金の面頬と稜線。\n胸の天門の印の白金の胸甲（金の縁）\nと、背のたたんだ小さな翼の板。"},
    "wizard": {"build": build_wizard, "title": "天輝の雲衣（ウィザード）",
               "pieces": (("雲帽", "head", PREFIX + "_wizard_hat"), ("雲衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("短靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "空色のとんがり帽子と、帽子を\nめぐる雲の帯・前の金の日の飾り。\n雲の白の襟と、すその雲の模様の\n空色の雲衣・金の帯。"},
    "healer": {"build": build_healer, "title": "天輝の法衣（ヒーラー）",
               "pieces": (("頭巾", "head", PREFIX + "_healer_hood"), ("法衣", "chest", PREFIX + "_healer_robe"),
                          ("裾", "legs", PREFIX + "_healer_legwear"), ("靴", "feet", PREFIX + "_healer_shoes")),
               "note": "雲の白の頭巾と、額の金の光輪の\n飾り。肩の白い羽根と胸の光輪の\n留め具・肩から前へ垂れる空色の\nストール・背の金の日。"},
    "archer": {"build": build_archer, "title": "天輝の胴着（アーチャー）",
               "pieces": (("羽根帽", "head", PREFIX + "_archer_cap"), ("胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "白銀羽を三枚挿した空色の帽子。\n肩をおおう白銀羽の肩掛け（二段）と\n胸の金の羽根の留め具・\n白金の矢筒・足首の羽根の房。"},
    "rogue": {"build": build_rogue, "title": "天輝の装束（ローグ）",
              "pieces": (("面", "head", PREFIX + "_rogue_mask"), ("装束", "chest", PREFIX + "_rogue_garb"),
                         ("細袴", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "夕暮れの空の色の頭巾と、顔の\n下半分の白金の面・頬の風の筋。\n三日月の留め具・右の肩の三日月・\nうしろにたなびく二本の白い帯。"},
    "monk": {"build": build_monk, "title": "天輝の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額の金の日の円の、雲の白の鉢巻。\n空色の打ち合わせの道着と、帯の\n前とうしろの雲の結び目。\nすそに雲の刺繍の空色の袴。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

def build_shield():
    """天輝の門盾：天門の形の盾（まっすぐな胴と、上の段のアーチ）。金のふちと、ふちの四つの灯・二枚の白金の扉（合わせ目の金の線・
    金の楣の帯・金の古代文字の点）。まん中に金の錠の板と鍵穴。アーチに小さな金の日の円。裏は白金と、空色の握り。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((6.0, 8.0, 2.6), (4.5, 6.0, 4.4), (-8.0, 4.5, 5.6))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "sk_plat", tags={"base": 4.8 - 0.1 * k, "panel": k == 2})
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "sk_gold", tags={"base": 4.2})
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "sk_gold", tags={"base": 4.2})
    m.box("rim_top", (-3.1, 8.0, 0.9), (3.1, 8.5, 2.9), "sk_gold", tags={"base": 4.6})
    m.box("rim_step_hi_l", (-4.9, 6.0, 0.9), (-2.6, 6.5, 2.9), "sk_gold", tags={"base": 4.6})
    m.box("rim_step_hi_r", (2.6, 6.0, 0.9), (4.9, 6.5, 2.9), "sk_gold", tags={"base": 4.6})
    m.box("rim_step_lo_l", (-6.1, 4.5, 0.9), (-4.4, 5.0, 2.9), "sk_gold", tags={"base": 4.6})
    m.box("rim_step_lo_r", (4.4, 4.5, 0.9), (6.1, 5.0, 2.9), "sk_gold", tags={"base": 4.6})
    m.box("rim_bottom", (-6.1, -8.5, 0.9), (6.1, -8.0, 2.9), "sk_gold", tags={"base": 3.8})
    # 扉の合わせ目・楣の帯・錠の板と鍵穴
    m.box("seam", (-0.3, -8.0, 2.75), (0.3, 3.6, 3.0), "sk_gold", tags={"base": 4.4})
    m.box("lintel", (-5.6, 3.6, 2.75), (5.6, 4.4, 3.05), "sk_gold", tags={"base": 4.4, "lines": True})
    m.box("lock", (-1.2, -2.4, 2.75), (1.2, 0.8, 3.2), "sk_gold", tags={"base": 4.8})
    m.box("keyhole", (-0.4, -1.4, 3.15), (0.4, 0.2, 3.35), "sk_ink", tags={"base": 1.2})
    # アーチの小さな金の日の円
    m.box("sun", (-0.9, 5.9, 2.75), (0.9, 7.5, 3.1), "sk_gold", tags={"base": 4.8, "sun": True})
    # 金の古代文字の点
    for k, (x, y) in enumerate(((-3.6, 1.6), (-2.0, 1.6), (2.0, 1.6), (3.6, 1.6), (-3.6, -1.0), (3.6, -1.0), (-3.6, -3.6),
                                (-2.0, -3.6), (2.0, -3.6), (3.6, -3.6), (-3.6, -6.2), (-2.0, -6.2), (2.0, -6.2), (3.6, -6.2))):
        m.box(f"letter_{k}", (x - 0.4, y - 0.25, 2.75), (x + 0.4, y + 0.25, 3.0), "sk_gold", tags={"base": 4.6})
    # 金の縁の四つの灯
    for k, (x, y) in enumerate(((-5.85, 2.0), (5.85, 2.0), (-5.85, -5.0), (5.85, -5.0))):
        m.box(f"lamp_{k}", (x - 0.45, y - 0.45, 2.8), (x + 0.45, y + 0.45, 3.25), "sk_light", tags={"base": 3.6})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "sk_gold")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "sk_gold")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "sk_sky", tags={"wrap": True})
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
    return {"label": "天輝の門盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "天門の形の盾。二枚の白金の扉と金の合わせ目・楣の帯\n金の縁の四つの灯・まん中の金の錠の板と鍵穴",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


# ================================================================ 16階のボスのレア「双翼の外套」（エピック・胴・どの職業も）

def build_mantle():
    """双翼の外套：天門の双翼の白の翼と灰の翼の羽根を、金の糸でひとつに綴じた外套。背にたたんだ二枚の翼（右〈-x〉は白い羽根・
    左〈+x〉は灰の羽根。上に雨覆の羽根・下へ三枚の風切り羽。風切り羽の先が金に光る）・翼のあいだの空色の布と、まん中を綴じる
    光の糸の縫い目（光る）・白い羽根の襟・胸の金の日の留め具と光の糸の結び目・前の二枚の空色のすそ。胴と両腕のボーンだけに置く。"""
    g = GeoModel("twin_wing_mantle", 64, 128)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    g.cube(B, "cape_back", (-4, 6, 2.6), (8, 17, 1), "sk_sky", inflate=0.2, tags={"base": 3.6, "trim": "sk_gold"})
    g.cube(B, "collar", (-5, 21, -3), (10, 3, 6), "sk_feather", inflate=0.4, tags={"base": 4.8, "vane": True})
    pair(g, B, B, "front", (-4.6, 8, -3.2), (2, 13, 1), "sk_sky", inflate=0.1, tags={"base": 3.6, "trim": "sk_gold"})
    g.cube(B, "clasp", (-1.5, 19.4, -3.9), (3, 3, 1), "sk_gold", inflate=-0.05, tags={"base": 4.6, "sun": True})
    g.cube(B, "clasp_knot", (-0.5, 20.4, -4.4), (1, 1, 1), "sk_light", inflate=0.15, glow=True, tags={"base": 3.4})
    # 背のまん中を綴じる光の糸の縫い目
    for k, y in enumerate((21.0, 18.0, 15.0, 12.0, 9.0)):
        g.cube(B, f"stitch_{k}", (-0.5, y - 0.5, 3.45), (1, 1, 1), "sk_light", inflate=-0.2, glow=True, tags={"base": 3.0})
    # たたんだ二枚の翼（右は白・左は灰。左は右を写して、羽根の色だけ変える）
    parts = []
    parts.append(g.cube(B, "coverts", (-7.0, 15.5, 3.2), (6, 7, 2), "sk_feather", rot=(0, 0, -4), pivot=(-1.0, 22.5, 4.2),
                        tags={"base": 5.0, "vane": True}))
    for k, (x, L, rz, z) in enumerate(((-7.6, 15, 6, 3.5), (-5.8, 13, 4, 4.0), (-4.0, 11, 2, 4.5))):
        parts.append(g.cube(B, f"primary_{k}", (x, 22.0 - L, z), (3, L, 1), "sk_feather", inflate=-0.05 + 0.02 * k,
                            rot=(0, 0, rz), pivot=(x + 1.5, 22.0, z + 0.5), tags={"base": 4.6 + 0.2 * k, "vane": True}))
        parts.append(g.cube(B, f"tip_{k}", (x, 22.0 - L - 0.9, z), (3, 1, 1), "sk_sun", inflate=-0.08 + 0.02 * k, rot=(0, 0, rz),
                            pivot=(x + 1.5, 22.0, z + 0.5), glow=True, tags={"base": 3.0}))
    for c in parts:
        twin = g.mirror_cube(c, B, c.name.replace("coverts", "coverts_l").replace("primary_", "primary_l_").replace("tip_", "tip_l_"))
        if twin.mat == "sk_feather":
            twin.mat = "sk_ash"
            twin.tags["base"] = twin.tags.get("base", 4.6) - 0.8
    # 腕：肩をおおう短い白い羽根の房（ふちが金）
    pair(g, RA, LA, "drape", (-8.6, 18.5, -2.6), (5, 5, 5), "sk_feather", inflate=0.1, tags={"base": 4.8, "vane": True,
                                                                                            "trim": "sk_gold"})
    pair(g, RA, LA, "drape_tip", (-8.9, 18.0, -0.5), (1, 1, 1), "sk_sun", inflate=-0.1, glow=True, tags={"base": 2.8})
    return g


def export_mantle(repo, out, icon_fn, palette_rows):
    g = build_mantle()
    frames = fga.paint_model(g, SkyglowArmorPainter)
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
    if used > g.tex_h:
        raise SystemExit(g.name + "：絵の高さが足りない")
    g.save(repo, "armor", frames)
    fga.save_item_icons(repo, ["twin_wing_mantle"], icon_fn)
    fga.preview(g, frames[0], os.path.join(out, "twin_wing_mantle_preview.png"))
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    icon = [("双翼の外套", icon_fn("twin_wing_mantle"))]
    views = [("正面", 180, 0), ("背中", 0, 0), ("斜め", -145, 14), ("横", -90, 0)]
    return {"label": "双翼の外套", "rarity": "エピック（16階のボスのレア・3%%）・Lv%d" % RARE_LEVEL,
            "note": "天門の双翼の白の翼と灰の翼の羽根を\n金の糸で綴じた外套。背にたたんだ二枚の翼\n（風切り羽の先が金に光る）・光の糸の縫い目\n（胴の防具。どの職業でも着られる）",
            "pairs": [(man, mtex), (g, frames[0])], "views": views, "icons": icon}


def palette():
    return [
        ("白金・金・空色の布", [RAMPS["sk_plat"][i] for i in (3, 5)] + [RAMPS["sk_gold"][i] for i in (3, 5)]
         + [RAMPS["sk_sky"][3], RAMPS["sk_sky"][5]]),
        ("光の糸・金の日・風（光る）", [LIGHT_GLOW[2], LIGHT_GLOW[4], SUN_GLOW[2], SUN_GLOW[4], WIND_GLOW[2], WIND_GLOW[4]]),
        ("雲の白・白い羽根・灰の羽根・夕暮れ・風切りの芯", [RAMPS["sk_cloud"][4], RAMPS["sk_feather"][5], RAMPS["sk_ash"][4],
                                              RAMPS["sk_dusk"][4], RAMPS["sk_glass"][4], RAMPS["sk_ink"][3]]),
    ]


def main():
    import skyglow_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_skyglow"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "天輝シリーズ（16階の工房の装備）／ 12月6日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, SkyglowArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            g = build_mantle()
            frames = fga.paint_model(g, SkyglowArmorPainter)
            fga.preview(g, frames[0], os.path.join(out, "twin_wing_mantle_preview.png"))
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS),
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo, SkyglowWeaponPainter))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "天輝シリーズの武器と盾（16階）",
                   "コモン（工房で作る）・Lv%d｜12月6日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）" % LEVEL,
                   rows, palette=palette())
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f16_sheet.png"), "16階のボスのレア（双翼の外套）",
                   "エピック・Lv%d｜12月6日【補完】：双翼の外套（胴・どの職業も。落下がゆっくりになる。しゃがむと、ふつうに落ちる）"
                   % RARE_LEVEL, [export_mantle(repo, out, icons.icon, palette())], palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", "rare_f16_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
