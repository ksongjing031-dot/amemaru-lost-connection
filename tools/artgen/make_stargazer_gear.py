"""星見シリーズ（15階「召喚装置の中枢」の職業ごとの装備。コモン）と、15階のボスのレア「断ち鋏の双剣」「結び直しの外套」の
見た目（12月1日【補完】）。

  python3 tools/artgen/make_stargazer_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（15階の召喚装置の中枢から）：大空洞の**黒い岩**（回路石）と、そこを走る**青緑の回路の線**・**観測レンズ**（青緑の
ガラス）・**無垢の多面体の白**（面取りした白い板）・断たれた糸を結び直した**白い糸の布**と、ところどころの**結び目**・観測所の窓の
**夜空の色**の布と、**七つの星**の刺繍。15階のテーマ「観測」「回路」「断ち切りと結び直し」「七つの灯」を形に入れる。14階の蒼環
シリーズ（黒灰の鋼・黄と黒の縞・赤い警報）・13階の白磁シリーズ（陶器の白・紺・青い回路）と見分けがつくよう、地の色を黒い岩と
夜空の色、光る色を青緑と星の白（すこし金）にした。防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・浮かぶ部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝環剣：鍔は小さな観測の環（二つの白い輪が交わって回る。まん中に青緑のレンズ）。黒い回路石の刃にそって、
              七つの星がひとつずつ灯る
              観測大剣：無垢の多面体を磨いた白い板を、回路石の芯に重ねた刃。鍔に大きな観測レンズと、そのまわりをめぐる白い輪
  ウィザード＝星図書（魔導書）：黒い回路石の表紙の書。上に、七つの点を光の線で結んだ星図が浮かび、ゆっくり回る
  ヒーラー  ＝天球鈴杖：杖の先に三つの輪を組んだ天球の籠。籠の中で白い鈴が浮かび、輪がそれぞれの向きに回る
  アーチャー＝照準弓：黒い回路石の腕・腕の先の二つの観測レンズ・握りの前の照準の輪。弦は白い結び糸
  ローグ    ＝結び糸：細い白い刃と、青緑に光るふち。柄頭から下がる白い糸の、光る結び目。まわりを小さな星がめぐる
  モンク    ＝回路籠手：黒い回路石の籠手。手の甲の観測レンズから、指へ青緑の回路の線（光る）。手首を白い輪がめぐる
断ち鋏の双剣（エピック・ローグ）は、断絶の執行者の白い大鋏の片刃を鍛え直した、反りのある白い刃と、指を通す輪の柄。刃のつけ根の
鋲に、断ちきれなかった細い糸が一本からみつき、青緑に光る。結び直しの外套（エピック・胴）は、千年分の切れた糸を結び直した白い外套
（肩から背と、前の二枚のすそ。結び目のひとつひとつが青緑に光る。胸の大きな結び目の留め具）。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/stargazer.md・docs/gear/rare_f15.md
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

CREDIT = "AMEMARU: 星見シリーズ（12月1日。tools/artgen/make_stargazer_gear.py で生成）"
PREFIX = "stargazer"
LEVEL = 60


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 大空洞の黒い岩（回路石。わずかに青い黒）
    "sg_rock": ramp("#0C0F13", "#13181D", "#1B2128", "#242C34", "#2F3842", "#3D4752", "#4E5965"),
    # 無垢の多面体の白（面取りした白い板）
    "sg_prism": ramp("#6C747E", "#868E98", "#A0A8B1", "#BAC1C9", "#D2D8DE", "#E6EAEE", "#F8FAFB"),
    # 回路の青緑（防具の線。光らない）
    "sg_circuit": ramp("#0B3A35", "#11504A", "#186760", "#21807A", "#2E9A92", "#47B4AA", "#73CEC4"),
    # 観測レンズの青緑のガラス（防具。光らない）
    "sg_lens": ramp("#082A2C", "#0D3C40", "#145256", "#1D6A6E", "#2A8588", "#43A3A4", "#78C6C4"),
    # 観測所の窓の夜空の色の布
    "sg_night": ramp("#0A0E1E", "#10162A", "#171F38", "#202A48", "#2B375A", "#38466E", "#485884"),
    # 断たれた糸を結び直した白い布
    "sg_thread": ramp("#7E868F", "#98A0A9", "#B2B9C1", "#C9CFD6", "#DCE1E6", "#ECEFF2", "#F9FAFB"),
    # 灰色の布
    "sg_gray": ramp("#23272C", "#2D3237", "#383E44", "#444B52", "#525A61", "#626B73", "#757E86"),
    # 黒い帯・継ぎ目
    "sg_ink": ramp("#08090B", "#0E1013", "#14171B", "#1B1F24", "#23282E", "#2D333A", "#394048"),
    # 星の刺繍（白に、すこし金）
    "sg_star": ramp("#8A7A52", "#A8966A", "#C4B184", "#DACAA0", "#EADDBC", "#F5EDD6", "#FFFAEE"),
    # 執行者の白い大鋏の鋼（断ち鋏の双剣）
    "sg_shear": ramp("#5A646E", "#76808A", "#939CA6", "#AFB8C1", "#C9D0D7", "#E0E5EA", "#F5F7F9"),
})
# 光る所の色（光の絵にそのまま写す）
CIRCUIT_GLOW = ramp("#1A8C80", "#28AC9E", "#43C8B8", "#72E0D2", "#ACF2EA", "#E4FFFB")
STAR_GLOW = ramp("#B8A060", "#D2BC7E", "#E8D6A2", "#F6EAC6", "#FDF6E2", "#FFFFFF")
WHITE_GLOW = ramp("#9EA6B6", "#B8BFCD", "#D0D5E0", "#E4E7EE", "#F3F5F8", "#FFFFFF")


class StargazerPaint:
    """星見シリーズの塗り方（防具と武器で共通）。"""

    def paint_sg_rock(self, c):
        """黒い岩（回路石）：circuit で青緑の回路の線（横と縦の筋が、ところどころ曲がる。光らない）、rivets で四すみの白い鋲、
        panel で横の継ぎ目。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 3.4) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 1501) - 0.5) * 0.25 \
            + (self.blob(c, 2.0, 1502 + self.eid(c)) - 0.5) * 0.2
        if tags.get("panel") and side and c.H >= 6 and c.j % 4 == 3:
            tone -= 1.0
        col = pick(RAMPS["sg_rock"], tone)
        if tags.get("circuit") and side and c.W >= 3 and c.H >= 3:
            u, v = plane_uv(c)
            ui, vi = int(math.floor(u)), int(math.floor(v))
            if (ui % 4 == 1 and (vi // 3 + ui // 4) % 3 != 0) or (vi % 5 == 2 and (ui // 2 + vi) % 4 != 1):
                col = pick(RAMPS["sg_circuit"], 4.2 + (0.8 if (ui + vi) % 7 == 0 else 0.0))
        d = c.edge_dist()
        if tags.get("rivets") and side and c.W >= 4 and c.H >= 4 and (d["left"] == 1 or d["right"] == 1) and \
                (d["top"] == 1 or d["bottom"] == 1):
            col = pick(RAMPS["sg_prism"], 5.4)
        return col

    def paint_sg_prism(self, c):
        """無垢の多面体の白い板：面ごとの明るさの差がはっきりした、継ぎ目のない白。facet で面のまん中に斜めの面取りの影、
        panel で細い灰の継ぎ目、trim でふち（下）を回路の青緑に。"""
        tags = c.el.tags
        d = c.edge_dist()
        tone = tags.get("base", 4.6) + self.bevel(c, up=1.1, down=1.3) + (self.tex(c, 1511) - 0.5) * 0.12
        if min(d.values()) >= 2:
            tone -= 0.25
        if tags.get("facet") and c.face.d not in ("up", "down") and c.W >= 4 and c.H >= 4:
            if (c.i + c.j) >= (c.W + c.H) // 2:
                tone -= 0.45
        if tags.get("panel") and c.face.d not in ("up", "down") and c.H > 5 and c.j % 5 == 4:
            tone -= 0.9
        col = pick(RAMPS["sg_prism"], tone)
        if tags.get("trim") and c.face.d not in ("up", "down") and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.0)
        return col

    def paint_sg_ink(self, c):
        tags = c.el.tags
        tone = tags.get("base", 3.0) + self.bevel(c, up=1.2, down=0.8) + (self.tex(c, 1521) - 0.5) * 0.3 + self.wrap(c)
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.8
        return pick(RAMPS["sg_ink"], tone)

    def paint_sg_circuit(self, c):
        """回路の青緑（防具の線・輪・帯。光らない）。"""
        tone = c.el.tags.get("base", 4.0) + self.bevel(c, up=1.0, down=0.8) + (self.tex(c, 1531) - 0.5) * 0.3
        return pick(RAMPS["sg_circuit"], tone)

    def paint_sg_lens(self, c):
        """観測レンズ（防具の目・レンズ。光らない）：ふちが暗く、まん中が明るい。左上に光の点。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.8) + edge * 1.2 + (1.6 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 1541) - 0.5) * 0.3
        return pick(RAMPS["sg_lens"], tone)

    def paint_sg_star(self, c):
        """星の刺繍・星の金具（光らない）。"""
        tone = c.el.tags.get("base", 4.6) + self.bevel(c, up=0.9, down=0.8) + (self.tex(c, 1551) - 0.5) * 0.3
        return pick(RAMPS["sg_star"], tone)

    def paint_sg_shear(self, c):
        """執行者の白い大鋏の鋼：縦の研ぎ目と、edge で刃のふち（左か右の1ピクセル）が明るい。"""
        tags = c.el.tags
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.2, down=1.0) + (self.tex(c, 1561) - 0.5) * 0.15
        if abs(float(c.n[2])) > 0.6 and c.j % 4 == 1:
            tone -= 0.35
        d = c.edge_dist()
        edge = tags.get("edge")
        if edge and ((edge == "left" and d["left"] == 0) or (edge == "right" and d["right"] == 0)):
            tone += 1.6
        return pick(RAMPS["sg_shear"], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・lapel・pleats・toe_split・wrap（蒼環シリーズと同じ印）。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 1591) - 0.5) * 0.16 + (self.blob(c, 2.0, 1592) - 0.5) * 0.12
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
            col = pick(RAMPS[tags["trim"]], 4.2 + (self.tex(c, 1593) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.2 + (self.tex(c, 1594) - 0.5) * 0.3)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 3.6))
        return col

    def star_dot(self, c):
        """夜空の布の星の刺繍：大きな面に、まばらな星（1点ずつ。3×3の升ごとに、決まった升だけ）。"""
        if c.face.d in ("up", "down") or c.W < 3 or c.H < 3:
            return False
        u, v = plane_uv(c)
        ui, vi = int(math.floor(u)), int(math.floor(v))
        cell_u, cell_v = ui // 3, vi // 3
        seed = (cell_u * 7 + cell_v * 13 + self.eid(c) * 3) % 11
        if seed in (1, 4, 7, 9):
            return ui == cell_u * 3 + (1 if seed in (1, 7) else 2) and vi == cell_v * 3 + (1 if seed < 5 else 2)
        return False

    def paint_sg_night(self, c):
        """夜空の色の布：stars でまばらな星の刺繍（白に少し金。1点ずつ）。"""
        tags = c.el.tags
        col = self.cloth(c, "sg_night", tags.get("base", 3.0))
        if tags.get("stars") and self.star_dot(c):
            col = pick(RAMPS["sg_star"], 4.6)
        return col

    def paint_sg_thread(self, c):
        """結び直した白い糸の布：knots で、体の前を通る青緑の結び目の線（縦の線の上に、ところどころ結び目）。"""
        tags = c.el.tags
        col = self.cloth(c, "sg_thread", tags.get("base", 4.4))
        if tags.get("knots") and c.face.d not in ("up", "down") and c.W >= 3 and c.H >= 4:
            front = float(c.n[2]) < -0.6
            mid = c.i == c.W // 2 if front else (abs(float(c.n[0])) > 0.6 and c.i == c.W // 2)
            if mid:
                col = pick(RAMPS["sg_circuit"], 5.4 if c.j % 4 == 1 else 3.8)
        return col

    def paint_sg_gray(self, c):
        return self.cloth(c, "sg_gray", c.el.tags.get("base", 3.0))

    # ---------------------------------------------------------------- 光る所（武器とエピック）

    def paint_sg_glow(self, c):
        """光る回路の青緑（武器の線・輪・レンズの光）。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1571) - 0.5) * 0.5
        return glow_pick(CIRCUIT_GLOW, tone)

    def paint_sg_starlight(self, c):
        """光る星（白に少し金）：まん中ほど明るい。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.0) + inner * 1.2 + (self.tex(c, 1572) - 0.5) * 0.3
        return glow_pick(STAR_GLOW, tone)

    def paint_sg_white(self, c):
        """光る白（結び糸の弦・白い輪の光る所）。"""
        tone = c.el.tags.get("base", 3.4) + (self.tex(c, 1573) - 0.5) * 0.4
        return glow_pick(WHITE_GLOW, tone)

    def paint_sg_lensglow(self, c):
        """光る観測レンズ：ふちが暗く、まん中が明るい。まん中に黒い瞳（pupil）。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        if c.el.tags.get("pupil") and c.W >= 3 and c.H >= 3 and abs(c.i - (c.W - 1) / 2.0) < 0.6 and abs(c.j - (c.H - 1) / 2.0) < 0.6:
            return pick(RAMPS["sg_ink"], 1.0)
        tone = c.el.tags.get("base", 2.0) + edge * 1.1 + (1.2 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 1574) - 0.5) * 0.3
        return glow_pick(CIRCUIT_GLOW, tone)

    def paint_sg_page(self, c):
        """書の頁（白い糸の紙）：stack で横の面に紙の重なりの線。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 4.6) + (self.tex(c, 1581) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.4 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["sg_thread"], tone)

    def paint_sg_chart(self, c):
        """頁の上の、光る星図（星図のない所は透明）：点と、点を結ぶ短い線。"""
        if c.face.d not in ("front", "back"):
            return None
        i, j = c.i, c.j
        e = self.eid(c)
        if (i * 5 + j * 3 + e) % 9 == 0:
            return STAR_GLOW[4]
        if j % 3 == 1 and (i + j + e) % 4 == 0:
            return CIRCUIT_GLOW[2]
        return None


class StargazerArmorPainter(StargazerPaint, RyumonPaint, ArmorPainter):
    pass


class StargazerWeaponPainter(StargazerPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

STARS = 7


def build_sword():
    """環剣：鍔は小さな観測の環（前を向く白い輪と、横を向く白い輪が交わって回る。まん中に青緑のレンズ）。黒い回路石の刃に
    青緑の回路の線と、白い多面体のふち。刃のまん中にそって、七つの星がひとつずつ灯る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("ring_a", (8, 5.5, 8), parent="root")
    w.bone("ring_b", (8, 5.5, 8), parent="root")
    w.bone("lens", (8, 5.5, 8), parent="root")
    for k in range(STARS):
        w.bone(f"star_{k}", (8, 9.6 + 1.6 * k, 7.0), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "sg_prism", inflate=-0.15, tags={"base": 4.6})
    w.box("root", "pommel_star", (7.5, -3.6, 7.5), (1, 1, 1), "sg_starlight", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 4, 1), "sg_night", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2.6, 7), (2, 1, 2), "sg_rock", inflate=-0.2, tags={"base": 3.6})
    # 観測の環（二つの白い輪。前を向く輪と、横を向く輪）と、まん中のレンズ
    seg_ring(w, "ring_a", "ring_a", (8, 5.5, 8), 2.6, 12, plane="xy", mat="sg_prism", glow=False, thick=0.6, base=5.0,
             lit_every=3, lit_mat="sg_glow")
    seg_ring(w, "ring_b", "ring_b", (8, 5.5, 8), 2.6, 12, plane="yz", mat="sg_prism", glow=False, thick=0.6, base=4.6)
    w.box("root", "hub", (7, 4.5, 7), (2, 2, 2), "sg_rock", inflate=-0.1, tags={"base": 3.2})
    w.centered("lens", "lens", (8, 5.5, 6.7), (1, 1, 1), "sg_lensglow", inflate=0.15, glow=True, tags={"base": 3.0})
    w.centered("lens", "lens_b", (8, 5.5, 9.3), (1, 1, 1), "sg_lensglow", inflate=0.15, glow=True, tags={"base": 3.0})
    # 刃：黒い回路石・白い多面体のふち・切っ先
    w.box("root", "blade", (6, 8.4, 7.5), (4, 13, 1), "sg_rock", inflate=-0.2, tags={"base": 3.4, "circuit": True})
    w.box("root", "edge_l", (6, 8.4, 7.5), (1, 13, 1), "sg_prism", inflate=-0.12, tags={"base": 5.0})
    w.box("root", "edge_r", (9, 8.4, 7.5), (1, 13, 1), "sg_prism", inflate=-0.12, tags={"base": 4.6})
    w.box("root", "tip_0", (6.5, 21.4, 7.5), (3, 1, 1), "sg_prism", inflate=-0.2, tags={"base": 4.6})
    w.box("root", "tip_1", (7, 22.4, 7.5), (2, 1, 1), "sg_prism", inflate=-0.22, tags={"base": 5.0})
    w.box("root", "tip_2", (7.5, 23.4, 7.5), (1, 1, 1), "sg_prism", inflate=-0.26, tags={"base": 5.4})
    # 七つの星（刃の前と裏）
    for k in range(STARS):
        y = 9.6 + 1.6 * k
        w.centered(f"star_{k}", f"star_{k}", (8, y, 6.95), (1, 1, 1), "sg_starlight", inflate=-0.26, glow=True, tags={"base": 2.6})
        w.centered(f"star_{k}", f"star_back_{k}", (8, y, 9.05), (1, 1, 1), "sg_starlight", inflate=-0.26, glow=True,
                   tags={"base": 2.6})
    # 星は 0.4 秒ずつ順に灯り（大きくなって光る）、七つそろうと環が速く回る
    idle = {"ring_a": spin("z", 4.0), "ring_b": spin("y", 4.0, sign=-1),
            "lens": {"scale": {"0.0": [1, 1, 1], "3.2": [1, 1, 1], "3.4": [1.7, 1.7, 1.7], "3.8": [1, 1, 1], "4.0": [1, 1, 1]}}}
    for k in range(STARS):
        t0 = 0.2 + 0.4 * k
        idle[f"star_{k}"] = {"scale": {"0.0": [1, 1, 1], "%.2f" % t0: [1, 1, 1], "%.2f" % (t0 + 0.15): [1.8, 1.8, 1.8],
                                       "3.30": [1.8, 1.8, 1.8], "3.60": [1, 1, 1], "4.0": [1, 1, 1]}}
    use = {"ring_a": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 0, 720]}},
           "ring_b": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, -720, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.15": [1.4, 1.4, 1.4], "0.6": [1, 1, 1]}},
           "lens": {"scale": {"0.0": [1, 1, 1], "0.12": [2.0, 2.0, 2.0], "0.6": [1, 1, 1]}}}
    for k in range(STARS):
        use[f"star_{k}"] = {"scale": {"0.0": [1.8, 1.8, 1.8], "0.4": [1.8, 1.8, 1.8], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


def build_greatsword():
    """観測大剣：無垢の多面体を磨いた白い板を、黒い回路石の芯の左右に重ねた幅の広い刃（芯に青緑の回路の光）。鍔の前に大きな
    観測レンズ（黒い岩の枠）と、そのまわりをめぐる白い輪。攻撃のたびに、レンズが強く光り、輪が速く回る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("orbit", (8, 9.5, 8), parent="root")
    w.bone("lens", (8, 9.5, 6.4), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "sg_prism", inflate=-0.15, tags={"base": 4.6})
    w.box("root", "pommel_star", (7.5, -5.6, 7.5), (1, 1, 1), "sg_starlight", inflate=-0.15, glow=True, tags={"base": 2.8})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "sg_night", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "sg_rock", inflate=-0.2)
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "sg_rock", inflate=-0.2)
    # 鍔：幅の広い黒い岩の台と、左右の白い多面体の角
    w.box("root", "guard", (3.5, 7, 6.5), (9, 2, 3), "sg_rock", inflate=-0.05, tags={"base": 3.4, "circuit": True})
    w.box("root", "guard_cap_l", (2.5, 6.6, 6.3), (1, 3, 3), "sg_prism", inflate=0.05, tags={"base": 4.8})
    w.box("root", "guard_cap_r", (12.5, 6.6, 6.3), (1, 3, 3), "sg_prism", inflate=0.05, tags={"base": 4.4})
    # 大きな観測レンズ（鍔の上、前を向く）と、黒い岩の枠
    w.box("root", "lens_frame", (5.5, 7.5, 6.6), (5, 4, 2), "sg_rock", inflate=0.05, tags={"base": 3.2})
    w.centered("lens", "lens", (8, 9.5, 6.4), (3, 3, 1), "sg_lensglow", inflate=-0.05, glow=True, tags={"base": 2.0, "pupil": True})
    seg_ring(w, "orbit", "orbit", (8, 9.5, 8), 3.6, 16, plane="xy", mat="sg_prism", glow=False, thick=0.5, base=5.0,
             lit_every=4, lit_mat="sg_starlight")
    # 刃：黒い回路石の芯（光る回路）と、左右に重ねた白い板（三段。上へ行くほど細い）
    w.box("root", "core", (7, 11.6, 7.5), (2, 20, 1), "sg_rock", inflate=-0.05, tags={"base": 3.0})
    w.box("root", "core_glow", (7.5, 12.6, 7.1), (1, 18, 1), "sg_glow", inflate=-0.32, glow=True, tags={"base": 2.6})
    for k, (y0, h, wd, inf) in enumerate(((11.6, 7, 3, 0.0), (18.6, 7, 3, -0.15), (25.6, 6, 2, -0.05))):
        w.box("root", f"plate_l_{k}", (7 - wd, y0, 7.5), (wd, h, 1), "sg_prism", inflate=inf,
              tags={"base": 4.8 - 0.2 * k, "facet": True})
        w.box("root", f"plate_r_{k}", (9, y0, 7.5), (wd, h, 1), "sg_prism", inflate=inf,
              tags={"base": 4.4 - 0.2 * k, "facet": True})
    w.box("root", "tip_0", (6.5, 31.6, 7.5), (3, 1, 1), "sg_prism", inflate=-0.12, tags={"base": 4.8})
    w.box("root", "tip_1", (7, 32.6, 7.5), (2, 1, 1), "sg_prism", inflate=-0.16, tags={"base": 5.1})
    w.box("root", "tip_2", (7.5, 33.6, 7.5), (1, 1, 1), "sg_prism", inflate=-0.22, tags={"base": 5.4})
    idle = {"orbit": spin("z", 3.0),
            "lens": {"scale": {"0.0": [1, 1, 1], "1.5": [1.15, 1.15, 1.15], "3.0": [1, 1, 1]}}}
    use = {"orbit": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 0, 1080]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.35, 1.35, 1.35], "0.6": [1, 1, 1]}},
           "lens": {"scale": {"0.0": [1, 1, 1], "0.12": [1.8, 1.8, 1.8], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 3.0, idle, 0.6, use)


CHART = ((-3.6, 1.2), (-2.0, 2.6), (-0.4, 1.6), (1.2, 2.8), (2.8, 1.0), (1.6, -0.8), (-1.2, -0.4))


def build_grimoire():
    """星図書（杖から魔導書）：黒い回路石の表紙（青緑の回路）と、白い糸の紙の頁に光る星図。本の上に、七つの点を光の線で結んだ
    星図が浮かび、ゆっくり回る（七つめの点だけ、色が違う）。めくれる頁。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    sx, sy, sz = cx, cy + 9.0, cz
    w.bone("chart", (sx, sy, sz))
    # 表紙（裏が +z）と背・角の白い多面体
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "sg_rock", tags={"base": 3.0, "circuit": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "sg_rock", tags={"base": 3.0, "circuit": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "sg_ink", inflate=0.05, tags={"lines": True, "base": 3.0})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "sg_prism", inflate=0.06, tags={"base": 5.0})
    # 裏の観測レンズの留め金
    w.centered("book", "clasp", (8, 8.5, 9.2), (2, 2, 1), "sg_prism", inflate=0.05, tags={"base": 4.6})
    w.centered("book", "clasp_lens", (8, 8.5, 9.6), (1, 1, 1), "sg_lensglow", inflate=0.1, glow=True, tags={"base": 3.0})
    # 頁と、光る星図
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "sg_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "sg_page", tags={"stack": True})
    w.box("book", "chart_l", (3, 4.5, 6.85), (5, 8, 0), "sg_chart", glow=True)
    w.box("book", "chart_r", (8, 4.5, 6.85), (5, 8, 0), "sg_chart", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "sg_page", tags={"base": 4.8})
    w.box("page", "turning_chart", (8, 4.5, 6.88), (5, 8, 0), "sg_chart", glow=True)
    # 浮かぶ星図：七つの点（七つめだけ金）と、点を結ぶ光の線
    for k, (dx, dy) in enumerate(CHART):
        w.centered("chart", f"star_{k}", (sx + dx, sy + dy, sz), (1, 1, 1), "sg_starlight", inflate=0.05 if k == 6 else -0.05,
                   glow=True, tags={"base": 4.2 if k == 6 else 2.8})
    for k in range(len(CHART) - 1):
        (ax, ay), (bx, by) = CHART[k], CHART[k + 1]
        length = max(1, int(round(math.hypot(bx - ax, by - ay))))
        ang = math.degrees(math.atan2(by - ay, bx - ax))
        w.centered("chart", f"link_{k}", (sx + (ax + bx) / 2.0, sy + (ay + by) / 2.0, sz), (length, 1, 1), "sg_glow", inflate=-0.38,
                   rot_deg=ang, axis="z", glow=True, tags={"base": 2.4})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    idle = {"book": bob, "page": turn,
            "chart": {"rotation": {"0.0": [0, 0, 0], "6.0": [0, 360, 0]},
                      "position": {"0.0": [0, 0, 0], "1.5": [0, 0.8, 0], "3.0": [0, 0, 0], "4.5": [0, 0.8, 0], "6.0": [0, 0, 0]}}}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "chart": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                  "scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.5, 1.5], "0.7": [1, 1, 1]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """天球鈴杖：黒い回路石の柄（白い多面体の節・夜空の色の握り）の先に、三つの輪（前・横・水平）を組んだ天球の籠。籠の中で、
    白い鈴が浮かび、鈴の下に光る星。輪はそれぞれの向きに回る。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("ring_xy", (8, 21, 8), parent="root")
    w.bone("ring_yz", (8, 21, 8), parent="root")
    w.bone("ring_xz", (8, 21, 8), parent="root")
    w.bone("bell", (8, 21.5, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "sg_prism", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 22, 1), "sg_rock", inflate=-0.05, tags={"base": 3.4, "circuit": True})
    for k, y in enumerate((-4, 7)):
        w.box("root", f"node_{k}", (7, y, 7), (2, 2, 2), "sg_prism", inflate=-0.3, tags={"base": 4.8})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "sg_night", inflate=-0.3, tags={"wrap": True, "base": 3.2})
    w.box("root", "collar", (7, 14.6, 7), (2, 2, 2), "sg_rock", inflate=-0.2, tags={"base": 3.6})
    w.box("root", "neck", (7.5, 16.4, 7.5), (1, 1, 1), "sg_prism", inflate=-0.1, tags={"base": 4.6})
    # 天球の籠（三つの輪）
    seg_ring(w, "ring_xy", "ring_xy", (8, 21, 8), 4.4, 18, plane="xy", mat="sg_prism", glow=False, thick=0.7, base=4.8,
             lit_every=6, lit_mat="sg_glow")
    seg_ring(w, "ring_yz", "ring_yz", (8, 21, 8), 4.0, 16, plane="yz", mat="sg_rock", glow=False, thick=0.6, base=3.6,
             lit_every=4, lit_mat="sg_starlight")
    seg_ring(w, "ring_xz", "ring_xz", (8, 21, 8), 3.6, 14, plane="xz", mat="sg_glow", glow=True, thick=0.4, base=2.6)
    # 白い鈴（上が細い。下のふちが広い）と、舌の星
    w.centered("bell", "bell_top", (8, 22.8, 8), (1, 1, 1), "sg_prism", inflate=0.05, tags={"base": 5.0})
    w.centered("bell", "bell_body", (8, 21.6, 8), (2, 2, 2), "sg_prism", inflate=0.0, tags={"base": 4.8})
    w.centered("bell", "bell_lip", (8, 20.6, 8), (3, 1, 3), "sg_prism", inflate=-0.15, tags={"base": 4.4})
    w.centered("bell", "clapper", (8, 19.7, 8), (1, 1, 1), "sg_starlight", inflate=-0.1, glow=True, tags={"base": 3.4})
    swing = {"bell": {"rotation": {"0.0": [0, 0, 0], "0.75": [0, 0, 8], "1.5": [0, 0, 0], "2.25": [0, 0, -8], "3.0": [0, 0, 0]}}}
    idle = {"ring_xy": spin("z", 12.0, turns=2), "ring_yz": spin("x", 12.0, turns=3, sign=-1), "ring_xz": spin("y", 12.0, turns=4),
            "bell": repeat(swing, 3.0, 4)["bell"]}
    use = {"bell": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 24], "0.3": [0, 0, -18], "0.5": [0, 0, 8], "0.8": [0, 0, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.15": [1.3, 1.3, 1.3], "0.8": [1, 1, 1]}},
           "ring_xz": {"scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.5, 1.5], "0.8": [1, 1, 1]},
                       "rotation": {"0.0": [0, 0, 0], "0.8": [0, 720, 0]}}}
    return w, anim(w.name, 12.0, idle, 0.8, use)


BOW_SEGS = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))


def build_bow():
    """照準弓：黒い回路石の腕（背に光る回路の筋・白い多面体の節）。腕の先の二つの観測レンズ。握りの前に、照準の輪（x を向く
    白い輪と、まん中の光る点）。弦は白い結び糸（ところどころの結び目）。弦の位置と持ち方は、ほかの弓と同じ。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("lens_u", (10.4, 20.6, 8), parent="upper")
    w.bone("lens_l", (10.4, -15.6, 8), parent="lower")
    w.bone("sight", (5.0, 2.5, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "sg_night", inflate=-0.1, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "sg_prism", inflate=-0.05, tags={"base": 4.8})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "sg_prism", inflate=-0.05, tags={"base": 4.8})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "sg_glow", inflate=-0.1, glow=True)
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "sg_rock", inflate=0.15, tags={"base": 3.4})
            w.box(bone, f"inlay_{k}", (x - 1.05, yy + 0.5, 7.5), (1, h - 1, 1), "sg_glow", inflate=-0.32, glow=True, tags={"base": 2.4})
        w.box("upper", f"joint_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "sg_prism", inflate=0.08, tags={"base": 5.0})
        w.box("lower", f"joint_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "sg_prism", inflate=0.08, tags={"base": 5.0})
    # 腕の先の観測レンズ（黒い岩の筒と、光るレンズ）
    for bone, lens, y in (("upper", "lens_u", 20.6), ("lower", "lens_l", -15.6)):
        w.centered(bone, "tip_cup", (10.4, y, 8.0), (2, 1, 2), "sg_rock", inflate=-0.05, tags={"base": 3.6})
        w.centered(lens, "lens", (10.4, y + (0.9 if y > 0 else -0.9), 8.0), (1, 1, 1), "sg_lensglow", inflate=0.18, glow=True,
                   tags={"base": 2.6})
    # 照準の輪（握りの前。x を向く白い輪と、まん中の光る点）
    seg_ring(w, "sight", "sight", (5.0, 2.5, 8.0), 1.6, 10, plane="yz", mat="sg_prism", glow=False, thick=0.4, base=5.0)
    w.centered("sight", "dot", (5.0, 2.5, 8.0), (1, 1, 1), "sg_starlight", inflate=-0.3, glow=True, tags={"base": 3.6})
    w.box("root", "sight_arm", (5.0, 2.2, 7.6), (2, 1, 1), "sg_rock", inflate=-0.3, tags={"base": 3.4})
    # 白い結び糸の弦（x 10.75〜11.0。ほかの弓と同じ所）と、結び目
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "sg_white", inflate=-0.38, glow=True, tags={"base": 3.4})
    for k, y in enumerate((-9.0, 0.0, 9.0, 16.0)):
        w.box("root", f"knot_{k}", (10.375, y, 7.5), (1, 1, 1), "sg_glow", inflate=-0.3, glow=True, tags={"base": 3.0})
    idle = {"sight": spin("x", 4.0),
            "lens_u": {"scale": {"0.0": [1, 1, 1], "1.0": [1.3, 1.3, 1.3], "2.0": [1, 1, 1]}},
            "lens_l": {"scale": {"0.0": [1.3, 1.3, 1.3], "1.0": [1, 1, 1], "2.0": [1.3, 1.3, 1.3]}},
            "upper": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0.8], "2.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, -0.8], "2.0": [0, 0, 0]}}}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "sight": {"rotation": {"0.0": [0, 0, 0], "0.5": [720, 0, 0]},
                     "scale": {"0.0": [1.5, 1.5, 1.5], "0.5": [1, 1, 1]}},
           "lens_u": {"scale": {"0.0": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}},
           "lens_l": {"scale": {"0.0": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 2.0, idle, 0.5, use)


def build_daggers():
    """結び糸：細い白い多面体の刃と、青緑に光る両のふちと切っ先。黒い岩の鍔。柄頭の輪から下がる白い糸と、光る結び目。
    手のまわりを、小さな七つの星がめぐる。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("stars", (8, 3.0, 8), parent="root")
    w.bone("thread", (8, -2.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "sg_rock", inflate=-0.15, tags={"base": 3.8})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "sg_night", inflate=0.15, tags={"wrap": True, "base": 3.0})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "sg_rock", inflate=-0.15, tags={"base": 3.4})
    w.box("root", "guard_lens_f", (7.5, 3.8, 6.6), (1, 1, 1), "sg_lensglow", inflate=-0.1, glow=True)
    w.box("root", "guard_lens_b", (7.5, 3.8, 8.4), (1, 1, 1), "sg_lensglow", inflate=-0.1, glow=True)
    w.box("root", "blade", (7, 4.8, 7.5), (2, 10, 1), "sg_prism", inflate=-0.25, tags={"base": 4.6, "facet": True})
    w.box("root", "edge_l", (6.6, 5.0, 7.5), (1, 9, 1), "sg_glow", inflate=-0.33, glow=True, tags={"base": 2.8})
    w.box("root", "edge_r", (8.4, 5.0, 7.5), (1, 9, 1), "sg_glow", inflate=-0.33, glow=True, tags={"base": 2.8})
    w.box("root", "tip_0", (7, 14.8, 7.5), (2, 1, 1), "sg_prism", inflate=-0.27, tags={"base": 5.0})
    w.box("root", "tip_1", (7.5, 15.6, 7.5), (1, 1, 1), "sg_prism", inflate=-0.3, tags={"base": 5.4})
    w.box("root", "tip_glow", (7.5, 16.3, 7.5), (1, 1, 1), "sg_glow", inflate=-0.34, glow=True, tags={"base": 4.0})
    # 柄頭から下がる白い糸と、光る結び目
    w.box("thread", "loop", (7.5, -2.4, 7.5), (1, 1, 1), "sg_prism", inflate=-0.3, tags={"base": 4.8})
    w.box("thread", "string", (7.5, -5.6, 8.0), (1, 3, 0), "sg_white", glow=True, tags={"base": 3.4})
    w.centered("thread", "knot", (8.0, -6.0, 8.0), (1, 1, 1), "sg_glow", inflate=-0.15, glow=True, tags={"base": 3.6})
    w.box("thread", "end", (7.5, -7.4, 8.0), (1, 1, 0), "sg_white", glow=True, tags={"base": 4.2})
    # 手のまわりをめぐる七つの小さな星（高さを変えて）
    for k in range(STARS):
        a = math.radians(360.0 / STARS * k)
        y = 0.8 + (k % 3) * 1.6
        w.centered("stars", f"star_{k}", (8 + math.sin(a) * 4.0, y, 8 + math.cos(a) * 4.0), (1, 1, 1), "sg_starlight",
                   inflate=-0.25, glow=True, tags={"base": 2.6 + 0.5 * (k % 3)})
    sway = {"thread": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 8], "1.5": [0, 0, -8], "2.0": [0, 0, 0]}}}
    idle = {"stars": spin("y", 4.0), "thread": repeat(sway, 2.0, 2)["thread"]}
    use = {"stars": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.45, 1.2, 1.45], "0.5": [1, 1, 1]}},
           "thread": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 26], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


def build_gauntlets():
    """回路籠手（腕の座標。Java 版の籠手と同じ。両手にはめる）：黒い回路石の袖口と甲と拳。手の甲に観測レンズ（白い多面体の枠）、
    そこから拳へ光る回路の線。手首を白い輪がめぐる。攻撃のたびに、レンズが強く光り、回路の線が拳へ走る。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("lens", (8, 7.8, 4.4), parent="root")
    w.bone("lines", (8, 8.4, 4.5), parent="root")
    w.bone("cuff_ring", (8, 4.6, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "sg_rock", inflate=0.2, tags={"base": 3.0})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "sg_prism", inflate=0.3, tags={"base": 4.6})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "sg_rock", inflate=0.05, tags={"base": 3.4, "circuit": True})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "sg_rock", inflate=-0.05, tags={"base": 3.4})
    w.box("root", "knuckle_joint", (5.5, 9.0, 5.5), (5, 1, 5), "sg_ink", inflate=0.12)
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "sg_prism", inflate=0.2, tags={"base": 4.6, "facet": True})
    # 手の甲の観測レンズと、拳へ走る回路の線
    w.box("root", "lens_frame", (6.5, 6.8, 4.6), (3, 2, 1), "sg_prism", inflate=0.0, tags={"base": 4.8})
    w.centered("lens", "lens", (8, 7.8, 4.4), (1, 1, 1), "sg_lensglow", inflate=0.12, glow=True, tags={"base": 2.6})
    for k, x in enumerate((6.5, 8.0, 9.5)):
        w.centered("lines", f"line_{k}", (x, 9.6, 4.4), (1, 2, 1), "sg_glow", inflate=-0.36, glow=True, tags={"base": 2.6})
    # 手首をめぐる白い輪
    seg_ring(w, "cuff_ring", "ring", (8, 4.6, 8), 4.4, 16, plane="xz", mat="sg_prism", glow=False, thick=0.5, lit_every=4,
             lit_mat="sg_starlight", base=4.8)
    idle = repeat({"lens": {"scale": {"0.0": [1, 1, 1], "0.3": [1.4, 1.4, 1.4], "1.0": [1, 1, 1]}}}, 1.0, 4)
    idle["cuff_ring"] = spin("y", 4.0)
    use = {"lens": {"scale": {"0.0": [1, 1, 1], "0.08": [1.9, 1.9, 1.9], "0.5": [1, 1, 1]}},
           "lines": {"scale": {"0.0": [1, 1, 1], "0.1": [1.6, 1.6, 1.6], "0.5": [1, 1, 1]}},
           "cuff_ring": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 540, 0]},
                         "scale": {"0.0": [1, 1, 1], "0.12": [1.35, 1.2, 1.35], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "星見の環剣（ナイト）",
     "鍔の観測の環（二つの白い輪が交わって回る）\n黒い回路石の刃にそって、七つの星がひとつずつ灯る"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "星見の観測大剣（ナイト）",
     "白い多面体の板を回路石の芯に重ねた刃\n鍔の大きな観測レンズと、めぐる白い輪"),
    (build_grimoire, "staff", grimoire_display, "星見の星図書（ウィザード）",
     "黒い回路石の表紙と、頁に光る星図\n上に浮かんで回る七つの点の星図（七つめだけ金）"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "星見の天球鈴杖（ヒーラー）",
     "三つの輪を組んだ天球の籠が、それぞれの向きに回る\n籠の中に浮かぶ白い鈴と、舌の星"),
    (build_bow, "bow", lambda: java_display("bow"), "星見の照準弓（アーチャー）",
     "黒い回路石の腕と、腕の先の二つの観測レンズ\n握りの前の照準の輪・白い結び糸の弦"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "星見の結び糸（ローグ）",
     "細い白い刃の、青緑に光るふち\n柄頭から下がる白い糸の結び目・めぐる七つの星"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "星見の回路籠手（モンク）",
     "手の甲の観測レンズから拳へ走る光る回路\n白い多面体の拳と、手首をめぐる白い輪（両手にはめる）"),
)


# ================================================================ 15階のボスのレア「断ち鋏の双剣」（エピック・ローグ）

def build_shears():
    """断ち鋏の双剣：執行者の白い大鋏の片刃を鍛え直した、少し反った白い刃（背が厚く、刃のふちが明るい）。柄は、指を通す
    白い輪（黒い岩の握り）。刃のつけ根の鋲に、断ちきれなかった細い糸が一本からみつき、青緑に光る。双剣なので、両手に一本ずつ
    （同じ形）。"""
    w = Weapon("severing_shears", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("thread", (8, 4.6, 8), parent="root")
    w.bone("rivet", (8, 4.6, 7.0), parent="root")
    # 指を通す輪の柄（白い輪と、黒い岩の握り）
    w.box("root", "grip", (7.5, -1.4, 7.5), (1, 5, 1), "sg_ink", inflate=0.15, tags={"wrap": True, "base": 3.0})
    seg_ring(w, "root", "bow_ring", (8, -2.6, 8), 1.6, 10, plane="xy", mat="sg_shear", glow=False, thick=0.7, base=5.0)
    # つけ根（鋲の台）
    w.box("root", "heel", (6.5, 3.6, 7.2), (3, 2, 2), "sg_shear", inflate=-0.1, tags={"base": 4.4})
    w.centered("rivet", "rivet", (8, 4.6, 7.0), (1, 1, 1), "sg_glow", inflate=0.1, glow=True, tags={"base": 3.2})
    # 反りのある刃（下から上へ、少しずつ右へ反る。背は左）
    segs = ((5.4, 3, 0.0), (8.4, 3, 0.25), (11.4, 3, 0.6), (14.4, 3, 1.05), (17.4, 2, 1.55))
    for k, (y0, h, dx) in enumerate(segs):
        y_start = y0 - (0.6 if k else 0.0)
        tall = h + (1 if k else 0)
        w.box("root", f"blade_{k}", (6.9 + dx, y_start, 7.5), (2, tall, 1), "sg_shear", inflate=-0.2 - 0.03 * k,
              tags={"base": 4.6, "edge": "right"})
        w.box("root", f"spine_{k}", (6.6 + dx, y_start, 7.5), (1, tall, 1), "sg_shear", inflate=-0.1, tags={"base": 3.8})
    w.box("root", "tip", (8.9, 19.4, 7.5), (1, 1, 1), "sg_shear", inflate=-0.25, tags={"base": 5.4})
    w.box("root", "edge_glow", (8.6, 6.0, 7.2), (1, 13, 1), "sg_white", inflate=-0.42, glow=True, tags={"base": 3.0})
    # 鋲にからみつく細い糸（光る）と、ほどけかけた端
    for k in range(5):
        a = math.radians(72 * k)
        w.centered("thread", f"wrap_{k}", (8 + math.sin(a) * 1.3, 4.6 + (k - 2) * 0.35, 7.5 + math.cos(a) * 1.0), (1, 1, 1),
                   "sg_glow", inflate=-0.36, glow=True, tags={"base": 2.6})
    w.box("thread", "loose", (9.2, 0.8, 7.5), (1, 4, 0), "sg_glow", glow=True, tags={"base": 2.8},
          rot=((0, 0, -12), (9.4, 4.6, 7.5)))
    idle = {"thread": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 6], "2.0": [0, 0, 0]},
                       "scale": {"0.0": [1, 1, 1], "1.0": [1.15, 1.15, 1.15], "2.0": [1, 1, 1]}},
            "rivet": {"scale": {"0.0": [1, 1, 1], "1.0": [1.4, 1.4, 1.4], "2.0": [1, 1, 1]}}}
    use = {"thread": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 24], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}},
           "rivet": {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 2.0, idle, 0.5, use)


RARE = (build_shears, "daggers", lambda: java_display("daggers"), "断ち鋏の双剣（ローグ）",
        "執行者の白い大鋏の片刃を鍛え直した、反りのある白い刃\n指を通す白い輪の柄・鋲にからみついた光る糸（エピック）")


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), StargazerWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：白い多面体の板の兜・目のすき間の奥の青緑のレンズ・頭の上の黒い回路石のとさか・頬当て
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "sg_prism", inflate=1.0, tags={"base": 4.6, "facet": True})
    g.cube(H, "visor", (-3.5, 26.4, -5.35), (7, 2, 1), "sg_rock", tags={"base": 2.6})
    g.cube(H, "eye_slit", (-3.0, 26.9, -5.7), (6, 1, 1), "sg_lens", inflate=-0.2, tags={"base": 3.6})
    g.cube(H, "crest", (-0.5, 32.4, -4), (1, 2, 8), "sg_rock", inflate=0.05, tags={"base": 3.2, "circuit": True})
    pair(g, H, H, "cheek", (-5.2, 24.2, -4.6), (1, 4, 5), "sg_rock", tags={"base": 3.2, "circuit": True})
    # 胴：白い板と黒い回路石を重ねた胴鎧・胸の七つの星の印・黒い帯・草摺
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "sg_prism", inflate=1.0, tags={"base": 4.4, "facet": True})
    g.cube(B, "chest_core", (-2.5, 15.5, -3.4), (5, 6, 1), "sg_rock", inflate=-0.05, tags={"base": 3.0, "circuit": True})
    stars = ((-1.8, 20.0), (-0.6, 20.6), (0.6, 19.8), (1.6, 19.0), (1.2, 17.6), (-0.2, 16.8), (-1.6, 17.2))
    for k, (x, y) in enumerate(stars):
        g.cube(B, f"star_{k}", (x - 0.5, y - 0.5, -3.75), (1, 1, 1), "sg_star", inflate=-0.25, tags={"base": 5.2})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "sg_rock", inflate=-0.2, tags={"base": 3.2})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "sg_prism", tags={"base": 4.2, "trim": "sg_circuit"})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "sg_prism", tags={"base": 4.0, "trim": "sg_circuit"})
    # 腕：黒い岩の下着に、白い二の腕と小手・肩当て（白い板と黒い岩の板）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "sg_rock", inflate=0.55, tags={"base": 2.8})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "sg_prism", inflate=-0.3, tags={"base": 4.4})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "sg_prism", inflate=-0.3, tags={"base": 4.6, "trim": "sg_circuit"})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "sg_prism", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 4.8, "facet": True})
    pair(g, RA, LA, "pauldron_1", (-9.8, 20.0, -3.0), (6, 2, 6), "sg_rock", rot=(0, 0, -20), pivot=(-5, 23, 0),
         tags={"base": 3.2, "circuit": True})
    # 脚：白い板の脚甲・黒い岩の膝
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "sg_prism", inflate=0.6, tags={"base": 4.4})
    pair(g, RL, LL, "knee", (-3.4, 5.0, -3.1), (3, 3, 1), "sg_rock", tags={"base": 3.2, "circuit": True})
    # 足：白い板の鉄靴・黒い回路石の底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "sg_prism", inflate=0.8, tags={"base": 4.3})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "sg_rock", inflate=-0.05)
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "sg_prism", inflate=0.05, tags={"base": 4.8})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 観測帽：つばの広い黒い帽子（夜空の色・星の刺繍）・片目の前に下ろした観測レンズ（白い枠）
    g.cube(H, "brim", (-6.5, 31, -6.5), (13, 1, 13), "sg_night", inflate=0.1, tags={"base": 2.8, "stars": True})
    g.cube(H, "crown", (-4, 32, -4), (8, 4, 8), "sg_night", inflate=0.3, tags={"base": 3.0, "stars": True})
    g.cube(H, "band", (-4.3, 32, -4.3), (8, 1, 8), "sg_circuit", inflate=0.32, tags={"base": 4.0})
    g.cube(H, "tip", (-1.5, 36.2, -1.5), (3, 2, 3), "sg_night", inflate=0.1, tags={"base": 3.0})
    g.cube(H, "monocle_arm", (-3.5, 28.4, -5.3), (1, 3, 1), "sg_rock", inflate=-0.3, tags={"base": 3.4})
    g.cube(H, "monocle_rim", (-4.0, 26.0, -5.6), (3, 3, 1), "sg_prism", inflate=-0.05, tags={"base": 4.8})
    g.cube(H, "monocle", (-3.5, 26.5, -5.85), (2, 2, 1), "sg_lens", inflate=-0.08, tags={"base": 3.4})
    # 観測衣：夜空の色の長い上着（星の刺繍）・胸の回路の線・白い襟・帯
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "sg_night", inflate=0.75, tags={"base": 3.0, "stars": True})
    pair(g, B, B, "lapel", (-3.2, 15, -3.05), (1, 7, 1), "sg_thread", tags={"base": 4.6})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "sg_night", inflate=0.3, tags={"base": 3.4, "trim_top": "sg_thread"})
    g.cube(B, "circuit_line", (0.5, 13.0, -3.25), (1, 8, 1), "sg_circuit", inflate=-0.3, tags={"base": 4.4})
    g.cube(B, "circuit_node", (0.5, 17.5, -3.4), (1, 1, 1), "sg_lens", inflate=-0.1, tags={"base": 3.6})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "sg_rock", inflate=0.12, tags={"base": 3.0})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "sg_night", tags={"base": 2.9, "trim": "sg_star", "stars": True})
    g.cube(B, "tail_back", (-4, 6.5, 2.3), (8, 6, 1), "sg_night", tags={"base": 2.8, "trim": "sg_star", "stars": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sg_night", inflate=0.5, tags={"base": 3.0, "stars": True})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "sg_thread", inflate=-0.4, tags={"base": 4.4, "trim": "sg_circuit"})
    # 下衣：夜空の色と、すその白い星
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "sg_night", inflate=0.75, tags={"base": 2.9, "stars": True})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "sg_night", inflate=0.5, tags={"base": 2.6, "trim": "sg_star"})
    # 短靴：夜空の色と、黒い回路石の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "sg_night", inflate=0.6, tags={"base": 3.0})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "sg_rock", tags={"base": 4.0})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 頭巾：結び直した白い糸の布・額の青緑の小さな結び目
    hood(g, "sg_thread", tags={"base": 4.5})
    g.cube(H, "band", (-4.5, 29.4, -5.3), (9, 1, 1), "sg_thread", tags={"base": 3.8})
    g.cube(H, "knot", (-1.0, 28.8, -5.8), (2, 2, 1), "sg_circuit", inflate=-0.1, tags={"base": 4.4})
    # 法衣：白い糸の布の長い法衣・胸から肩への結び目の線・青緑の帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "sg_thread", inflate=0.75, tags={"base": 4.4, "knots": True})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "sg_thread", inflate=0.3, tags={"base": 4.2, "trim_top": "sg_circuit"})
    for k, (x, y) in enumerate(((-2.6, 20.6), (-1.4, 21.6), (1.4, 21.6), (2.6, 20.6))):
        g.cube(B, f"shoulder_knot_{k}", (x - 0.5, y - 0.5, -3.3), (1, 1, 1), "sg_circuit", inflate=-0.1, tags={"base": 5.0})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "sg_circuit", inflate=0.12, tags={"base": 3.2})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "sg_thread", tags={"base": 4.2, "trim": "sg_circuit"})
    # 背の大きな結び目（青緑）と、そこから垂れる二本の白い糸の布（すそが青緑）
    g.cube(B, "back_knot", (-1.5, 18.5, 2.9), (3, 2, 1), "sg_circuit", inflate=0.05, tags={"base": 4.2})
    g.cube(B, "back_knot_core", (-0.5, 18.9, 3.6), (1, 1, 1), "sg_circuit", inflate=0.05, tags={"base": 5.2})
    for k, (x, rz) in enumerate(((-1.6, 8), (0.6, -8))):
        g.cube(B, f"back_tail_{k}", (x, 12.6, 3.0), (1, 6, 1), "sg_thread", inflate=-0.05, rot=(-6, 0, rz), pivot=(x + 0.5, 18.6, 3.2),
               tags={"base": 4.4, "trim": "sg_circuit"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sg_thread", inflate=0.5, tags={"base": 4.4, "knots": True})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "sg_thread", inflate=-0.4, tags={"base": 4.2, "trim": "sg_circuit"})
    # 裾：白い糸の布と、すその青緑の結び目
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "sg_thread", inflate=0.75, tags={"base": 4.3})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "sg_circuit", inflate=0.5, tags={"base": 4.0})
    # 靴：白い布と、灰色のやわらかい底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "sg_thread", inflate=0.6, tags={"base": 4.2})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "sg_gray", inflate=0.05, tags={"base": 3.4})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 遠眼帽：灰色の布の帽子・額に上げた二つのレンズの遠眼鏡（黒い岩の筒）
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "sg_gray", inflate=0.75, tags={"base": 4.2})
    g.cube(H, "visor", (-4, 28.6, -6.6), (8, 1, 2), "sg_gray", tags={"base": 3.6})
    g.cube(H, "scope_band", (-4.5, 30.4, -5.25), (9, 1, 1), "sg_rock", tags={"base": 2.8})
    pair(g, H, H, "scope", (-3.6, 30.0, -6.8), (2, 2, 3), "sg_rock", inflate=-0.05, tags={"base": 3.4, "circuit": True})
    pair(g, H, H, "scope_lens", (-3.1, 30.5, -7.1), (1, 1, 1), "sg_lens", inflate=0.05, tags={"base": 3.6})
    # 胴着：灰色の布の胴着・肩から胸への回路の線・黒い岩の留め具・背の矢筒（白い板）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "sg_gray", inflate=0.6, tags={"base": 4.4})
    g.cube(B, "line_a", (-6, 17.5, -3.2), (12, 1, 1), "sg_circuit", inflate=-0.2, rot=(0, 0, -40), pivot=(0, 18, -2.7),
           tags={"base": 4.2})
    g.cube(B, "clasp", (-0.5, 17.6, -3.5), (1, 1, 1), "sg_rock", inflate=0.1, tags={"base": 3.4})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "sg_rock", tags={"base": 2.8})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "sg_prism", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 4.4})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "sg_rock", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "sg_star", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.8})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sg_gray", inflate=0.45, tags={"base": 4.2})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "sg_rock", inflate=-0.35, tags={"base": 3.4, "circuit": True})
    # 脚絆：灰色と、膝の白い板の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "sg_gray", inflate=0.45, tags={"base": 4.0})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "sg_prism", tags={"base": 4.6})
    # 長靴：灰色の長靴・黒い回路石のつま先と底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "sg_gray", inflate=0.7, tags={"base": 3.6})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.6), (3, 2, 1), "sg_rock", inflate=0.05, tags={"base": 3.6})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "sg_ink", inflate=-0.1)
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 面：黒い頭巾・顔の下半分をおおう白い面・目のすき間の奥の青緑
    hood(g, "sg_ink", tags={"base": 2.4})
    g.cube(H, "mask", (-4, 23.2, -5.15), (8, 4, 1), "sg_prism", tags={"base": 4.6, "facet": True})
    g.cube(H, "eyes_frame", (-3.6, 26.4, -5.3), (7, 2, 1), "sg_ink", tags={"base": 2.2})
    pair(g, H, H, "eye", (-3.1, 26.7, -5.55), (2, 1, 1), "sg_lens", inflate=0.05, tags={"base": 3.8})
    g.cube(H, "mask_line", (-0.5, 23.6, -5.4), (1, 3, 1), "sg_circuit", inflate=-0.3, tags={"base": 4.2})
    # 装束：黒い装束・胸を交差する帯と、白い糸の糸巻き・青緑の帯と袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "sg_ink", inflate=0.6, tags={"base": 2.9})
    g.cube(B, "mantle", (-5, 21, -3), (10, 3, 6), "sg_ink", inflate=0.35, tags={"base": 2.4, "trim": "sg_circuit"})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "sg_gray", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.0})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "sg_gray", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.0})
    g.cube(B, "spool", (-1.5, 16.8, -3.9), (3, 2, 1), "sg_rock", tags={"base": 3.6})
    g.cube(B, "spool_thread", (-1, 17.3, -4.15), (2, 1, 1), "sg_thread", inflate=0.05, tags={"base": 5.0})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "sg_circuit", inflate=0.05, tags={"base": 3.0})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "sg_gray", tags={"base": 3.2})
    # 腰のうしろの右に、巻いた白い結び糸の束（青緑の帯と、回路石の芯）
    g.cube(B, "coil", (0.8, 7.4, 2.5), (3, 3, 2), "sg_thread", inflate=0.05, tags={"base": 4.6})
    g.cube(B, "coil_band", (0.8, 8.4, 2.5), (3, 1, 2), "sg_circuit", inflate=0.15, tags={"base": 4.0})
    g.cube(B, "coil_core", (1.8, 8.4, 4.3), (1, 1, 1), "sg_rock", inflate=0.0, tags={"base": 3.6})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "sg_ink", inflate=0.45, tags={"base": 2.8})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "sg_prism", inflate=-0.35, tags={"base": 4.4})
    # 細袴：黒と、すねの白い板の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "sg_ink", inflate=0.45, tags={"base": 2.6})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "sg_prism", tags={"base": 4.4})
    # 足袋：黒と、回路石の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "sg_ink", inflate=0.6, tags={"toe_split": True, "base": 2.5})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "sg_rock", inflate=-0.2, tags={"base": 3.4})
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：白い鉢巻・額の小さな観測レンズ（黒い岩の枠）・うしろに垂れる二本の端
    g.cube(H, "band", (-4, 29.05, -4), (8, 1, 8), "sg_thread", inflate=1.05, tags={"base": 4.6})
    g.cube(H, "lens_frame", (-1.5, 28.6, -5.5), (3, 2, 1), "sg_rock", inflate=-0.05, tags={"base": 3.2})
    g.cube(H, "lens", (-0.5, 29.1, -5.8), (1, 1, 1), "sg_lens", inflate=0.05, tags={"base": 3.8})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "sg_thread", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 4.4, "trim": "sg_circuit"})
    # 道着：白い糸の布（夜空の色の打ち合わせ）・黒い帯に回路の線・胸の七つの星
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "sg_thread", inflate=0.6, tags={"lapel": "sg_night", "lapel_tone": 3.0, "base": 4.5})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "sg_rock", inflate=-0.2, tags={"base": 3.0, "circuit": True})
    g.cube(B, "knot", (-1.5, 10.6, -4.2), (3, 2, 1), "sg_rock", inflate=0.05, tags={"base": 3.4})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, -4.1), (1, 4, 1), "sg_rock", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, -3.6),
               tags={"base": 3.2})
    for k, (x, y) in enumerate(((1.2, 20.4), (2.0, 19.6), (2.6, 18.6), (2.2, 17.6))):
        g.cube(B, f"star_{k}", (x - 0.5, y - 0.5, -2.95), (1, 1, 1), "sg_star", inflate=-0.25, tags={"base": 5.0})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "sg_thread", inflate=0.45, tags={"base": 4.4, "trim": "sg_circuit"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "sg_night", inflate=0.4, tags={"wrap": True, "base": 3.0})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "sg_prism", inflate=-0.05, tags={"base": 4.6})
    # 袴：夜空の色の袴（ひだ）と、すその白い星
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "sg_night", inflate=0.8, tags={"pleats": True, "base": 3.0, "stars": True})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "sg_star", inflate=-0.05, tags={"base": 4.4})
    # 草鞋：黒い回路石の底・白い鼻緒・足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "sg_rock", inflate=-0.2, tags={"base": 3.4})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "sg_thread", tags={"base": 4.6})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "sg_thread", inflate=-0.05, tags={"base": 4.2})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "星見の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "白い多面体の板の兜と、目のすき間の\n奥の青緑のレンズ・回路石のとさか。\n胸の黒い回路石と七つの星の印、\n白い肩当てと黒い岩の肩当て。"},
    "wizard": {"build": build_wizard, "title": "星見の観測衣（ウィザード）",
               "pieces": (("観測帽", "head", PREFIX + "_wizard_hat"), ("観測衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("短靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "つばの広い夜空の色の帽子と、\n片目の前に下ろした観測レンズ。\n星の刺繍の観測衣・胸の回路の線、\nすその白い星。"},
    "healer": {"build": build_healer, "title": "星見の法衣（ヒーラー）",
               "pieces": (("頭巾", "head", PREFIX + "_healer_hood"), ("法衣", "chest", PREFIX + "_healer_robe"),
                          ("裾", "legs", PREFIX + "_healer_legwear"), ("靴", "feet", PREFIX + "_healer_shoes")),
               "note": "結び直した白い糸の布の頭巾と、\n額の青緑の結び目。\n胸から肩へつながる結び目の線の\n白い法衣・青緑の帯。"},
    "archer": {"build": build_archer, "title": "星見の胴着（アーチャー）",
               "pieces": (("遠眼帽", "head", PREFIX + "_archer_cap"), ("胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "額に上げた、二つのレンズの\n遠眼鏡の帽子。\n肩から胸への回路の線と、\n白い板の矢筒・星の矢羽根。"},
    "rogue": {"build": build_rogue, "title": "星見の装束（ローグ）",
              "pieces": (("面", "head", PREFIX + "_rogue_mask"), ("装束", "chest", PREFIX + "_rogue_garb"),
                         ("細袴", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "黒い頭巾と、顔の下半分の白い面・\n目のすき間の奥の青緑。\n胸を交差する帯と、白い糸の\n糸巻き・青緑の帯。"},
    "monk": {"build": build_monk, "title": "星見の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額の小さな観測レンズの白い鉢巻。\n夜空の色の打ち合わせの白い道着と、\n回路の線の黒い帯・胸の星。\n星の刺繍の夜空の色の袴。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

def build_shield():
    """星見の盾：丸い観測環を切り出した盾（八角に近い丸）。黒い回路石のふちと、白い多面体の面（四つに分けた板）・回路の線。
    まん中に大きな観測レンズ（白い枠）。裏は黒い岩。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((6.0, 8.0, 3.2), (4.0, 6.0, 5.2), (-4.0, 4.0, 6.0), (-6.0, -4.0, 5.2), (-8.0, -6.0, 3.2))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "sg_prism", tags={"base": 4.4 - 0.1 * k, "facet": True})
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "sg_rock", tags={"base": 3.2})
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "sg_rock", tags={"base": 3.2})
    m.box("rim_top", (-3.7, 8.0, 0.9), (3.7, 8.5, 2.9), "sg_rock", tags={"base": 3.2})
    m.box("rim_bottom", (-3.7, -8.5, 0.9), (3.7, -8.0, 2.9), "sg_rock", tags={"base": 3.2})
    # 四つに分ける黒い回路石の十字（回路の線）
    m.box("cross_v", (-0.45, -8.0, 2.75), (0.45, 8.0, 3.0), "sg_rock", tags={"base": 3.0, "circuit": True})
    m.box("cross_h", (-6.0, -0.45, 2.75), (6.0, 0.45, 3.0), "sg_rock", tags={"base": 3.0, "circuit": True})
    for k, (x, y) in enumerate(((-3.2, 3.2), (3.2, 3.2), (3.2, -3.2), (-3.2, -3.2))):
        m.box(f"star_{k}", (x - 0.4, y - 0.4, 2.75), (x + 0.4, y + 0.4, 3.05), "sg_star", tags={"base": 5.0})
    # まん中の観測レンズ（白い枠）
    m.box("lens_frame", (-2.0, -2.0, 2.75), (2.0, 2.0, 3.3), "sg_prism", tags={"base": 5.0})
    m.box("lens", (-1.3, -1.3, 3.25), (1.3, 1.3, 3.55), "sg_lens", tags={"base": 3.6})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "sg_rock")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "sg_rock")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "sg_night", tags={"wrap": True})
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
    return {"label": "星見の盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "丸い観測環を切り出した盾。白い多面体の四つの板と\n回路石の十字・まん中の大きな観測レンズ",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


# ================================================================ 15階のボスのレア「結び直しの外套」（エピック・胴・どの職業も）

def build_mantle():
    """結び直しの外套：千年分の切れた糸を結び直した白い外套。肩をおおう短い肩掛けと、背の長い一枚・前の二枚のすそ。結び目の
    ひとつひとつが青緑に光る（エピック）。胸に大きな結び目の留め具。胴と両腕のボーンだけに置く。"""
    g = GeoModel("retie_mantle", 64, 64)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    g.cube(B, "cape_back", (-5, 6, 2.6), (10, 18, 1), "sg_thread", inflate=0.2, tags={"base": 4.2, "knots": True})
    g.cube(B, "shoulder", (-5, 21, -3), (10, 3, 6), "sg_thread", inflate=0.4, tags={"base": 4.4, "trim": "sg_circuit"})
    pair(g, B, B, "front", (-4.6, 8, -3.2), (2, 13, 1), "sg_thread", inflate=0.1, tags={"base": 4.3, "trim": "sg_circuit"})
    g.cube(B, "clasp", (-1.5, 19.6, -3.9), (3, 2, 1), "sg_circuit", inflate=-0.05, tags={"base": 4.0})
    g.cube(B, "clasp_knot", (-0.5, 19.9, -4.4), (1, 1, 1), "sg_glow", inflate=0.15, glow=True, tags={"base": 3.4})
    # 背と前の結び目（光る）
    for k, (x, y) in enumerate(((-3.0, 20.0), (0.0, 17.0), (3.0, 14.0), (-2.0, 11.0), (2.0, 8.5), (0.0, 22.6))):
        g.cube(B, f"back_knot_{k}", (x - 0.5, y - 0.5, 3.35), (1, 1, 1), "sg_glow", inflate=-0.1, glow=True, tags={"base": 2.8})
    for k, y in enumerate((17.0, 13.0, 9.5)):
        pair(g, B, B, f"front_knot_{k}", (-4.1, y - 0.5, -3.8), (1, 1, 1), "sg_glow", inflate=-0.15, glow=True, tags={"base": 2.8})
    # 腕：肩から垂れる短い糸の房
    pair(g, RA, LA, "drape", (-8.6, 18.5, -2.6), (5, 5, 5), "sg_thread", inflate=0.1, tags={"base": 4.2, "trim": "sg_circuit"})
    pair(g, RA, LA, "drape_knot", (-8.9, 20.0, -0.5), (1, 1, 1), "sg_glow", inflate=-0.1, glow=True, tags={"base": 2.8})
    return g


def export_mantle(repo, out, icon_fn, palette_rows):
    from setsheet import make_set_sheet
    g = build_mantle()
    frames = fga.paint_model(g, StargazerArmorPainter)
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
    if used > g.tex_h:
        raise SystemExit(g.name + "：絵の高さが足りない")
    g.save(repo, "armor", frames)
    fga.save_item_icons(repo, ["retie_mantle"], icon_fn)
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    icon = [("結び直しの外套", icon_fn("retie_mantle"))]
    views = [("正面", 180, 0), ("背中", 0, 0), ("斜め", -145, 14), ("横", -90, 0)]
    return {"label": "結び直しの外套", "rarity": "エピック（15階のボスのレア・3%）・Lv64",
            "note": "千年分の切れた糸を結び直した白い外套\n結び目のひとつひとつが青緑に光る\n胸の大きな結び目の留め具\n（胴の防具。どの職業でも着られる）",
            "pairs": [(man, mtex), (g, frames[0])], "views": views, "icons": icon}


def palette():
    return [
        ("黒い回路石・白い多面体・回路の青緑", [RAMPS["sg_rock"][i] for i in (2, 4)] + [RAMPS["sg_prism"][i] for i in (3, 5)]
         + [RAMPS["sg_circuit"][4], RAMPS["sg_lens"][4]]),
        ("光る回路・星・白", [CIRCUIT_GLOW[2], CIRCUIT_GLOW[4], STAR_GLOW[2], STAR_GLOW[4], WHITE_GLOW[2], WHITE_GLOW[4]]),
        ("夜空の色の布・白い糸の布・灰・星の刺繍", [RAMPS["sg_night"][3], RAMPS["sg_night"][5], RAMPS["sg_thread"][4],
                                         RAMPS["sg_gray"][4], RAMPS["sg_star"][4], RAMPS["sg_shear"][4]]),
    ]


def main():
    import stargazer_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_stargazer"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "星見シリーズ（15階の工房の装備）／ 12月1日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, StargazerArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS) + [RARE],
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    rare = [rows.pop()]
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo, StargazerWeaponPainter))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "星見シリーズの武器と盾（15階）",
                   "コモン（工房で作る）・Lv%d｜12月1日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）" % LEVEL,
                   rows, palette=palette())
    rare[0]["rarity"] = "エピック（15階のボスのレア・3%）・Lv64"
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f15_sheet.png"), "15階のボスのレア（断ち鋏の双剣・結び直しの外套）",
                   "エピック・Lv64｜12月1日【補完】：断ち鋏の双剣（ローグ。ロストの魔物に +50%）・結び直しの外套（胴・どの職業も。"
                   "結び直しの時間 −50%）",
                   rare + [export_mantle(repo, out, icons.icon, palette())], palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", "rare_f15_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
