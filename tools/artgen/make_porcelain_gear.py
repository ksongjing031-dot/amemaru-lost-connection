"""白磁シリーズ（13階「崩壊した研究都市」の職業ごとの装備。コモン）と、13階のボスのレア「記録者の眼鏡」の見た目（12月1日【補完】）。

  python3 tools/artgen/make_porcelain_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（13階の研究都市から）：**白磁**（警備機兵の白い装甲のような、陶器の白。なめらかで、ふちに釉の光）・**黒い鋼**の継ぎ目・
**青い回路**の線・**観測レンズ**・研究院の**紺**の布と**白い上着**・**つぎはぎの皮**（白く抜けた縫い目）・研究院の**紙**。
13階のテーマ「記録」「観測」「信号」を形に入れる。12階の鍛鉄シリーズ（灰黒の鉄・銅・白く焼けた金）と見分けがつくよう、色と形を
変えた。防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・浮かぶ部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝索引剣：本の背の形の鍔のまん中に観測レンズ。刃を青い回路の線が走り、まわりを4枚の光の札（索引の札）がめぐって、
              1枚ずつひらりと返る
              観測大剣：八角の白磁の枠の中の大きな観測レンズ（ときどきまばたきする）。刃のふちに目盛り。刃のまわりを、
              かたむいた観測の輪が回る
  ウィザード＝記録の書（魔導書）：白磁の表紙に青い回路。紙のページに残響のインクの文字が光り、文字がひとつずつ浮かんでは消える。
              光のページがめくれ、まわりを光の札がめぐる
  ヒーラー  ＝信号鈴杖：研究都市の灯のような白磁の灯の中で、信号の結晶が「短・短・長」と光る。まわりを回る輪と、二つの白磁の鈴
  アーチャー＝照準弓：白い腕の背を青い回路の線が走る。握りの前に浮かぶ照準のレンズが回り、弦は青く光る
  ローグ    ＝頁切り：紙切りナイフのような細い白い刃。両のふちが残響のインクで青く光り、柄頭からしおりのひもが下がる。
              手のまわりを、光る文字がめぐる
  モンク    ＝機兵籠手：警備機兵の白い装甲の拳。手の甲の青い核が脈を打ち、まわりを白磁の板がめぐる
記録者の眼鏡（エピック・頭）は、真鍮の丸い枠に光る青いレンズの眼鏡。右のレンズの上に小さな拡大鏡をはね上げ、左のつるから細い鎖が
下がる（防具の決まりで動かないが、エピックなのでレンズは光る）。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/porcelain.md・docs/gear/rare_f13.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, hsh, pick  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES, ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair, subset  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick, plane_uv, repeat  # noqa: E402

CREDIT = "AMEMARU: 白磁シリーズ（12月1日。tools/artgen/make_porcelain_gear.py で生成）"
PREFIX = "porcelain"
LEVEL = 52
#: y のまわりに回すときの向き（まわりをめぐる札・板を、輪の外へ向ける。確認画像で上から見て合わせた）
SIGN_Y = 1


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "pc_porcelain": ramp("#5A626B", "#78818A", "#97A0A8", "#B6BEC5", "#D2D9DE", "#E8EDF0", "#FAFCFD"),
    "pc_joint": ramp("#0E1115", "#161A1F", "#1F242A", "#292F37", "#353C45", "#434B55", "#545E69"),
    "pc_circuit": ramp("#0E2442", "#15365F", "#1E4B80", "#2A64A4", "#3C82C4", "#5CA2DE", "#8EC4F0"),
    "pc_navy": ramp("#0B1022", "#111830", "#18213F", "#202C50", "#2A3862", "#364676", "#46588E"),
    "pc_coat": ramp("#8B96A0", "#A7B1B9", "#BEC7CE", "#CFD7DD", "#DCE3E8", "#E7ECF0", "#F3F6F8"),
    "pc_hide": ramp("#1E161A", "#2A1F24", "#372A31", "#45363E", "#55434C", "#67525C", "#7B636E"),
    "pc_paper": ramp("#7A7260", "#958D78", "#AEA690", "#C5BEA8", "#D9D3BF", "#E9E5D5", "#F7F5EC"),
    "pc_brass": ramp("#3A2608", "#57390E", "#785016", "#996A22", "#B98834", "#D5A852", "#EDCB80"),
    "pc_lens": ramp("#0B2236", "#113452", "#184A70", "#226692", "#3184B2", "#56A6D0", "#9AD2EE"),
})
# 光る所の色（光の絵にそのまま写す）
SIGNAL_GLOW = ramp("#1E5C9C", "#2E7CC4", "#4C9EE6", "#7CC0F6", "#B4DEFC", "#E8F6FF")
INK_GLOW = ramp("#2A3C9A", "#3A54C0", "#5272E0", "#7894F2", "#A8BCFA", "#DCE4FF")
PANEL_GLOW = ramp("#3C6E9A", "#4E86B2", "#649EC8", "#7EB6DA", "#9CCCE8", "#BFE0F4", "#E6F4FF")


class PorcelainPaint:
    """白磁シリーズの塗り方（防具と武器で共通）。"""

    def glaze(self, c):
        """釉の光：大きな面の左上に、ななめの明るい筋（1本）。"""
        if c.W >= 4 and c.H >= 4 and c.face.d not in ("up", "down") and c.i >= 1 and c.j >= 1 and c.i + c.j in (2, 3):
            return 0.6
        return 0.0

    def circuit_at(self, c):
        """青い回路の線（tags の circuit）：縦の面に、横の幹の線と、上下へ交互に折れる枝と、枝の先の節。
        0＝線なし・1＝線・2＝節。"""
        if c.face.d in ("up", "down") or c.W < 4 or c.H < 3:
            return 0
        i, j, W, H_ = c.i, c.j, c.W, c.H
        mid = H_ // 2
        if 0 < i < W - 1 and j == mid:
            return 1
        k = i - 2
        if k >= 0 and k % 3 == 0 and i < W - 1:
            up = (k // 3 + self.eid(c)) % 2 == 0
            step = -1 if up else 1
            if j == mid + step:
                return 1
            if j == mid + 2 * step and 0 < j < H_ - 1:
                return 2
        return 0

    def plus_at(self, c):
        """tags の plus：表か裏の面のまん中に、3×3の青い十字。"""
        if abs(float(c.n[2])) < 0.6 or c.W < 3 or c.H < 3:
            return False
        cx, cy = c.W // 2, c.H // 2
        return (c.j == cy and abs(c.i - cx) <= 1) or (c.i == cx and abs(c.j - cy) <= 1)

    def paint_pc_porcelain(self, c):
        """白磁：なめらかな白に、ふちの釉の光。circuit で青い回路、ticks で刃のふちの目盛り、trim_dark で下のふちを黒い鋼に、
        plus で青い十字、burnt_back で裏を黒く焼け焦げた色に（警備機兵の装甲片と同じ）。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.0, down=1.2) + (self.tex(c, 901) - 0.5) * 0.16 \
            + (self.blob(c, 3.0, 902 + self.eid(c)) - 0.5) * 0.28 + self.glaze(c)
        col = pick(RAMPS["pc_porcelain"], tone)
        d = c.edge_dist()
        if tags.get("circuit"):
            k = self.circuit_at(c)
            if k:
                col = pick(RAMPS["pc_circuit"], 4.0 if k == 1 else 5.6)
        if tags.get("plus") and self.plus_at(c):
            col = pick(RAMPS["pc_circuit"], 4.4)
        if tags.get("ticks") and abs(float(c.n[2])) > 0.6 and c.j % 2 == 1:
            col = pick(RAMPS["pc_joint"], 2.2)
        if tags.get("trim_dark") and side and d["bottom"] == 0 and c.H > 1:
            col = pick(RAMPS["pc_joint"], 3.0 + self.bevel(c, up=0.6, down=0.4))
        if tags.get("burnt_back") and float(c.n[2]) < -0.6:
            burn = self.blob(c, 1.5, 905)
            col = pick(RAMPS["pc_joint"], 1.6 + burn * 1.6 + self.bevel(c, up=0.6, down=0.4))
        return col

    def paint_pc_joint(self, c):
        """黒い鋼の継ぎ目：明るいふちと、lines（細い横の筋）。"""
        tags = c.el.tags
        tone = tags.get("base", 3.0) + self.bevel(c, up=1.2, down=0.8) + (self.tex(c, 911) - 0.5) * 0.3 + self.wrap(c)
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.7
        return pick(RAMPS["pc_joint"], tone)

    def paint_pc_circuit(self, c):
        """青い回路の色（防具の線・帯・房。光らない）。"""
        tone = c.el.tags.get("base", 4.0) + self.bevel(c, up=1.0, down=0.8) + (self.tex(c, 921) - 0.5) * 0.3
        return pick(RAMPS["pc_circuit"], tone)

    def paint_pc_navy(self, c):
        return self.cloth(c, "pc_navy", c.el.tags.get("base", 3.0))

    def paint_pc_coat(self, c):
        return self.cloth(c, "pc_coat", c.el.tags.get("base", 4.4))

    def paint_pc_hide(self, c):
        """つぎはぎの皮：patches で、色の少しずつちがう切れはしと、白く抜けた縫い目（ところどころ）。"""
        tags = c.el.tags
        tone = tags.get("base", 3.4) + (self.tex(c, 931) - 0.5) * 0.3 + self.bevel(c, up=0.8, down=0.9) + self.wrap(c)
        if tags.get("patches") and c.face.d not in ("up", "down") and c.W >= 4 and c.H >= 4:
            u, v = plane_uv(c)
            cell = 5.0
            iu, iv = math.floor(u / cell), math.floor(v / cell)
            tone += (hsh(iu, iv, 933) - 0.5) * 0.9
            on_u = (u - iu * cell) < 1.0 and hsh(iu, iv, 934) > 0.3
            on_v = (v - iv * cell) < 1.0 and hsh(iu, iv, 935) > 0.3
            if on_u or on_v:
                k = int(math.floor(v if on_u else u))
                return pick(RAMPS["pc_paper"], 5.0) if k % 2 == 0 else pick(RAMPS["pc_hide"], 1.3)
        else:
            tone += (self.blob(c, 2.0, 932) - 0.5) * 0.25
        return pick(RAMPS["pc_hide"], tone)

    def paint_pc_paper(self, c):
        """研究院の紙：ふちが少し暗い。stack で紙の重なりの線、text で灰色の式の行。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 4.5) + (self.tex(c, 941) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.6 + (0.6 if c.j % 2 else -0.4)
        if tags.get("text") and abs(float(c.n[2])) > 0.6 and c.j % 2 == 1 and 0 < c.i < c.W - 1 and self.tex(c, 942) > 0.25:
            tone -= 2.4
        return pick(RAMPS["pc_paper"], tone)

    def paint_pc_brass(self, c):
        tone = c.el.tags.get("base", 4.0) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 951) - 0.5) * 0.25
        return pick(RAMPS["pc_brass"], tone)

    def paint_pc_lens(self, c):
        """観測レンズのガラス（防具なので光らない）：ふちが暗く、まん中が明るい。左上に光の点。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.8) + edge * 1.2 + (1.6 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 961) - 0.5) * 0.3
        return pick(RAMPS["pc_lens"], tone)

    def paint_pc_rim(self, c):
        """眼鏡の枠：表と裏の面は、外まわりの1ピクセルだけ真鍮（四つの角は落として丸く）で、中は透明（レンズが見える窓）。"""
        if abs(float(c.n[2])) > 0.6:
            d = c.edge_dist()
            edge = min(d["left"], d["right"], d["top"], d["bottom"])
            corner = (d["left"] == 0 or d["right"] == 0) and (d["top"] == 0 or d["bottom"] == 0)
            if edge > 0 or corner:
                return None
        tone = c.el.tags.get("base", 4.2) + self.bevel(c, up=1.2, down=1.0) + (self.tex(c, 981) - 0.5) * 0.25
        return pick(RAMPS["pc_brass"], tone)

    def paint_pc_signal(self, c):
        """光る信号の青（武器の光る部品：回路の線・弦・結晶・節）。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 971) - 0.5) * 0.5
        return glow_pick(SIGNAL_GLOW, tone)

    def paint_pc_eye(self, c):
        """光る観測レンズ：まん中ほど明るく、左上に光の点。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.0) + inner * 1.5 + (1.6 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 972) - 0.5) * 0.3
        return glow_pick(SIGNAL_GLOW, tone)

    def paint_pc_card(self, c):
        """光の札・光のページ（ログゴーストの光の板と同じ色）：上の行が明るく、下へ横の文字の行。"""
        if abs(float(c.n[2])) < 0.6 and c.face.d not in ("front", "back"):
            return glow_pick(PANEL_GLOW, 3.6)
        if c.j == 0:
            return glow_pick(PANEL_GLOW, 6.0)
        if c.j % 2 == 1 and c.i >= 1 and (c.i < c.W - 1 or c.W <= 3):
            return glow_pick(PANEL_GLOW, 2.6)
        return glow_pick(PANEL_GLOW, 4.8)

    def paint_pc_glyph(self, c):
        """紙の上の、光る残響のインクの文字（文字のない所は透明）：短い線と点の行。"""
        if c.face.d not in ("front", "back"):
            return None
        i, j = c.i, c.j
        row = j % 3
        e = self.eid(c)
        if row == 1 and 0 < i < c.W - 1 and (i * 5 + j * 7 + e) % 4 != 0:
            return INK_GLOW[2 + (i + j) % 2]
        if row == 2 and (i + e) % 3 == 1:
            return INK_GLOW[1]
        return None

    def paint_pc_ink(self, c):
        """光る残響のインク（頁切りの刃のふち・めぐる文字・浮かぶ文字）。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 973) - 0.5) * 0.5
        return glow_pick(INK_GLOW, tone)


class PorcelainArmorPainter(PorcelainPaint, RyumonPaint, ArmorPainter):
    pass


class PorcelainWeaponPainter(PorcelainPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def ring_of(w, bone, name, center, radius, count, plane="xz", lit_every=4, size=1, lit_mat="pc_signal", base_mat="pc_porcelain",
            phase=0.0):
    """小さな玉を輪に並べる（plane：xz＝水平の輪・yz＝x を向く輪・xy＝z を向く輪）。lit_every ごとに光る玉。"""
    cx, cy, cz = center
    for k in range(count):
        a = math.radians(360.0 / count * k + phase)
        if plane == "xz":
            pos = (cx + math.sin(a) * radius, cy, cz + math.cos(a) * radius)
        elif plane == "xy":
            pos = (cx + math.cos(a) * radius, cy + math.sin(a) * radius, cz)
        else:
            pos = (cx, cy + math.sin(a) * radius, cz + math.cos(a) * radius)
        lit = lit_every and k % lit_every == 0
        w.centered(bone, f"{name}_{k}", pos, (size, size, size), lit_mat if lit else base_mat,
                   inflate=0.08 if lit else -0.12, glow=bool(lit), tags={"base": 3.4 if lit else 4.8})


def build_sword():
    """索引剣：本の背の形の鍔（左右の翼の先に青い索引の札）のまん中に観測レンズ。白い刃を青い回路の線が走る。
    刃のまわりを4枚の光の札がめぐり、1枚ずつひらりと返る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("lens", (8, 5.5, 8), parent="root")
    w.bone("cards", (8, 14, 8), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "pc_porcelain", inflate=-0.15, tags={"base": 4.6})
    w.box("root", "pommel_light", (7.5, -3.6, 7.5), (1, 1, 1), "pc_signal", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "pc_navy", inflate=0.12, tags={"wrap": True})
    w.box("root", "grip_ring", (7, 3.4, 7), (2, 1, 2), "pc_joint", inflate=-0.2, tags={"base": 3.6})
    # 鍔：本の背の形の台・黒い鋼の継ぎ目・左右の翼（下に黒い鋼）・翼の先の青い索引の札
    w.box("root", "guard", (6, 4, 6.5), (4, 3, 3), "pc_porcelain", inflate=-0.05, tags={"base": 4.4})
    w.box("root", "guard_seam", (5.5, 4.6, 6), (5, 1, 4), "pc_joint", inflate=-0.35)
    w.box("root", "wing_l", (3, 4.8, 7), (3, 1, 2), "pc_porcelain", inflate=-0.08, tags={"base": 4.7})
    w.box("root", "wing_r", (10, 4.8, 7), (3, 1, 2), "pc_porcelain", inflate=-0.08, tags={"base": 4.7})
    w.box("root", "wing_l_under", (4, 4.1, 7.5), (2, 1, 1), "pc_joint", inflate=-0.15)
    w.box("root", "wing_r_under", (10, 4.1, 7.5), (2, 1, 1), "pc_joint", inflate=-0.15)
    w.box("root", "tab_l", (2.2, 5.2, 7.5), (1, 2, 1), "pc_circuit", inflate=-0.1, tags={"base": 4.6})
    w.box("root", "tab_r", (12.8, 5.2, 7.5), (1, 2, 1), "pc_circuit", inflate=-0.1, tags={"base": 4.6})
    # 観測レンズ（前と裏。黒い鋼の枠）
    w.box("root", "lens_rim_f", (6.5, 4, 6.1), (3, 3, 1), "pc_joint", inflate=-0.1)
    w.box("root", "lens_rim_b", (6.5, 4, 8.9), (3, 3, 1), "pc_joint", inflate=-0.1)
    w.centered("lens", "lens_f", (8, 5.5, 6.05), (2, 2, 1), "pc_eye", inflate=-0.05, glow=True)
    w.centered("lens", "lens_b", (8, 5.5, 9.95), (2, 2, 1), "pc_eye", inflate=-0.05, glow=True)
    # 刃（白磁。ふちは少し灰色）と、青く光る回路の線（幹と、左右へ交互に折れる枝と、枝の先の節）
    w.box("root", "blade", (6, 7, 7.5), (4, 14, 1), "pc_porcelain", inflate=-0.2, tags={"base": 4.8})
    w.box("root", "edge_l", (6, 7, 7.5), (1, 14, 1), "pc_porcelain", inflate=-0.12, tags={"base": 3.8})
    w.box("root", "edge_r", (9, 7, 7.5), (1, 14, 1), "pc_porcelain", inflate=-0.12, tags={"base": 3.8})
    w.box("root", "trace", (7.5, 8, 7.5), (1, 12, 1), "pc_signal", inflate=-0.1, glow=True, tags={"base": 2.6})
    for k in range(3):
        y = 10.0 + k * 3.5
        sx = -1 if k % 2 == 0 else 1
        w.centered("root", f"branch_{k}", (8 + sx * 0.85, y + 0.6, 8.0), (1, 2, 1), "pc_signal", inflate=-0.08,
                   rot_deg=-sx * 45, axis="z", glow=True, tags={"base": 2.4})
        w.centered("root", f"node_{k}", (8 + sx * 1.45, y + 1.3, 8.0), (1, 1, 1), "pc_signal", inflate=-0.05, glow=True,
                   tags={"base": 4.0})
    w.box("root", "tip_0", (6.5, 21, 7.5), (3, 1, 1), "pc_porcelain", inflate=-0.2, tags={"base": 4.6})
    w.box("root", "tip_1", (7, 22, 7.5), (2, 1, 1), "pc_porcelain", inflate=-0.22, tags={"base": 4.8})
    w.box("root", "tip_2", (7.5, 23, 7.5), (1, 1, 1), "pc_porcelain", inflate=-0.26, tags={"base": 5.0})
    # 4枚の光の札（輪の外を向く。1枚ずつ返る）
    for k in range(4):
        a = math.radians(90 * k + 45)
        cx, cz = 8 + math.sin(a) * 5.0, 8 + math.cos(a) * 5.0
        cy = 9.5 + 3.0 * k
        w.bone(f"card_{k}", (cx, cy, cz), parent="cards")
        w.centered(f"card_{k}", f"card_{k}", (cx, cy, cz), (3, 4, 0), "pc_card", rot_deg=SIGN_Y * math.degrees(a), axis="y",
                   glow=True)
    idle = {"cards": spin("y", 4.0),
            "lens": {"scale": {"0.0": [1, 1, 1], "1.0": [1.25, 1.25, 1.25], "2.0": [1, 1, 1], "3.0": [1.25, 1.25, 1.25],
                               "4.0": [1, 1, 1]}}}
    for k in range(4):
        t0 = 0.4 + k * 1.0
        idle[f"card_{k}"] = {"rotation": {"0.0": [0, 0, 0], "%.2f" % t0: [0, 0, 0], "%.2f" % (t0 + 0.5): [360, 0, 0],
                                          "4.0": [360, 0, 0]}}
    use = {"cards": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 720, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.2": [1.4, 1.15, 1.4], "0.6": [1, 1, 1]}},
           "lens": {"scale": {"0.0": [1, 1, 1], "0.12": [1.7, 1.7, 1.7], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


def build_greatsword():
    """観測大剣：八角の白磁の枠の中の大きな観測レンズ（前と裏。ときどきまばたきする）・左右のひれ。刃のふちに目盛り、
    まん中に青く光る回路の線。刃のまわりを、かたむいた観測の輪が回る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("eye", (8, 10.5, 8), parent="root")
    w.bone("ring_tilt", (8, 21, 8), parent="root")
    w.bone("ring", (8, 21, 8), parent="ring_tilt")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "pc_porcelain", inflate=-0.15, tags={"base": 4.6})
    w.box("root", "pommel_light", (7.5, -5.6, 7.5), (1, 1, 1), "pc_signal", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "pc_navy", inflate=0.12, tags={"wrap": True})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "pc_joint", inflate=-0.2)
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "pc_joint", inflate=-0.2)
    # 観測の台：まん中の箱・前と裏の黒い鋼の枠と観測レンズ・八角の枠と4つの鋲・左右のひれ
    w.box("root", "housing", (5.5, 8, 6.5), (5, 5, 3), "pc_porcelain", inflate=-0.1, tags={"base": 4.3})
    w.box("root", "rim_f", (6, 8.5, 6.0), (4, 4, 1), "pc_joint", inflate=-0.1)
    w.box("root", "rim_b", (6, 8.5, 9.0), (4, 4, 1), "pc_joint", inflate=-0.1)
    w.centered("eye", "eye_f", (8, 10.5, 6.2), (3, 3, 1), "pc_eye", glow=True)
    w.centered("eye", "eye_b", (8, 10.5, 9.8), (3, 3, 1), "pc_eye", glow=True)
    for k in range(8):
        a = 45.0 * k + 22.5
        r = math.radians(a)
        w.centered("root", f"frame_{k}", (8 + math.cos(r) * 3.6, 10.5 + math.sin(r) * 3.6, 8.0), (3, 1, 2), "pc_porcelain",
                   inflate=-0.05, rot_deg=a + 90, axis="z", tags={"base": 4.7})
    for k in range(4):
        r = math.radians(90 * k + 45)
        w.centered("root", f"stud_{k}", (8 + math.cos(r) * 3.9, 10.5 + math.sin(r) * 3.9, 8.0), (1, 1, 3), "pc_joint",
                   inflate=-0.1, tags={"base": 3.6})
    w.centered("root", "fin_l", (3.3, 13.6, 8.0), (1, 4, 1), "pc_porcelain", inflate=-0.05, rot_deg=30, axis="z", tags={"base": 4.5})
    w.centered("root", "fin_r", (12.7, 13.6, 8.0), (1, 4, 1), "pc_porcelain", inflate=-0.05, rot_deg=-30, axis="z", tags={"base": 4.5})
    # 刃・目盛りのあるふち・青く光る回路の線
    w.box("root", "blade", (5.5, 14, 7.5), (5, 16, 1), "pc_porcelain", inflate=-0.1, tags={"base": 4.7})
    w.box("root", "edge_l", (5.5, 14, 7.5), (1, 16, 1), "pc_porcelain", inflate=-0.05, tags={"base": 3.8, "ticks": True})
    w.box("root", "edge_r", (9.5, 14, 7.5), (1, 16, 1), "pc_porcelain", inflate=-0.05, tags={"base": 3.8})
    w.box("root", "trace", (7.5, 14.5, 7.5), (1, 15, 1), "pc_signal", inflate=0.05, glow=True, tags={"base": 2.6})
    for k in range(3):
        w.centered("root", f"node_{k}", (8.0, 17.5 + 4.5 * k, 8.0), (1, 1, 1), "pc_eye", inflate=0.18, glow=True, tags={"base": 3.0})
    w.box("root", "tip_0", (6, 30, 7.5), (4, 1, 1), "pc_porcelain", inflate=-0.1, tags={"base": 4.5})
    w.box("root", "tip_1", (6.5, 31, 7.5), (3, 1, 1), "pc_porcelain", inflate=-0.12, tags={"base": 4.7})
    w.box("root", "tip_2", (7, 32, 7.5), (2, 1, 1), "pc_porcelain", inflate=-0.16, tags={"base": 4.9})
    w.box("root", "tip_3", (7.5, 33, 7.5), (1, 1, 1), "pc_porcelain", inflate=-0.22, tags={"base": 5.1})
    # かたむいた観測の輪（白磁の玉と、4つの光る玉）
    ring_of(w, "ring", "bead", (8, 21, 8), 5.4, 16, lit_every=4)
    tilt = {"rotation": {"0.0": [24, 0, 0], "4.0": [24, 0, 0]}}
    blink = {"scale": {"0.0": [1, 1, 1], "2.6": [1, 1, 1], "2.7": [1, 0.1, 1], "2.8": [1, 1, 1], "4.0": [1, 1, 1]}}
    idle = {"ring_tilt": tilt, "ring": spin("y", 4.0), "eye": blink}
    use = {"ring": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 540, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.2": [1.45, 1.2, 1.45], "0.6": [1, 1, 1]}},
           "eye": {"scale": {"0.0": [1, 1, 1], "0.15": [1.6, 1.6, 1.6], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


def build_grimoire():
    """記録の書（杖から魔導書）：白磁の表紙に青い回路・黒い鋼の角と背・裏の観測レンズ。紙のページに残響のインクの文字が光り、
    文字がひとつずつ浮かんでは消える。光のページがめくれ、まわりを光の札がめぐる。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    w.bone("panels", GRIMOIRE_C, parent="book")
    glyph_at = ((4.6, 12.0), (8.6, 12.4), (11.4, 11.8))
    for k, (gx, gy) in enumerate(glyph_at):
        w.bone(f"glyph_{k}", (gx, gy, 6.6), parent="book")
    # 表紙（裏が +z）と背・角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "pc_porcelain", tags={"circuit": True, "base": 4.3})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "pc_porcelain", tags={"circuit": True, "base": 4.3})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "pc_joint", inflate=0.05, tags={"lines": True, "base": 3.2})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "pc_joint", inflate=0.08, tags={"base": 3.6})
    # 裏の観測レンズ（黒い鋼の枠）
    w.box("book", "lens", (7, 7.5, 9), (2, 2, 1), "pc_eye", inflate=0.05, glow=True)
    w.box("book", "lens_rim", (6.5, 7, 9), (3, 3, 1), "pc_joint", inflate=-0.1)
    # 紙のページと、光る残響のインクの文字
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "pc_paper", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "pc_paper", tags={"stack": True})
    w.box("book", "ink_l", (3, 4.5, 6.85), (5, 8, 0), "pc_glyph", glow=True)
    w.box("book", "ink_r", (8, 4.5, 6.85), (5, 8, 0), "pc_glyph", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "pc_card", glow=True)
    # 浮かんでは消える文字
    for k, (gx, gy) in enumerate(glyph_at):
        w.centered(f"glyph_{k}", f"glyph_{k}", (gx, gy, 6.6), (1, 1, 1), "pc_ink", inflate=-0.18, glow=True, tags={"base": 3.4})
    # まわりをめぐる光の札（輪の外を向く）
    for k in range(6):
        a = math.radians(60 * k)
        x = GRIMOIRE_C[0] + math.sin(a) * 9.5
        z = GRIMOIRE_C[2] + math.cos(a) * 9.5
        y = GRIMOIRE_C[1] + (0.9 if k % 2 else -0.9)
        w.centered("panels", f"panel_{k}", (x, y, z), (2, 3, 0), "pc_card", rot_deg=SIGN_Y * math.degrees(a), axis="y", glow=True)
    tiny = [0.01, 0.01, 0.01]
    idle = {
        "book": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}},
        "panels": spin("y", 6.0),
        "page": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                              "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}},
    }
    for k in range(len(glyph_at)):
        t0 = 0.5 + 2.0 * k
        idle[f"glyph_{k}"] = {
            "position": {"0.0": [0, 0, 0], "%.2f" % t0: [0, 0, 0], "%.2f" % (t0 + 1.4): [0, 4.0, 0],
                         "%.2f" % (t0 + 1.41): [0, 0, 0], "6.0": [0, 0, 0]},
            "scale": {"0.0": tiny, "%.2f" % (t0 - 0.01): tiny, "%.2f" % t0: [1, 1, 1], "%.2f" % (t0 + 0.9): [1, 1, 1],
                      "%.2f" % (t0 + 1.4): tiny, "6.0": tiny},
        }
    use = {
        "panels": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.2": [1.25, 1.25, 1.25], "0.7": [1, 1, 1]}},
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
    }
    for k in range(len(glyph_at)):
        use[f"glyph_{k}"] = {"position": {"0.0": [0, 0, 0], "0.6": [0, 3.5, 0], "0.7": [0, 0, 0]},
                             "scale": {"0.0": [1.4, 1.4, 1.4], "0.6": tiny, "0.7": tiny}}
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """信号鈴杖：黒い鋼の柄（白磁の節）の先に、研究都市の灯のような白磁の灯。中の信号の結晶が「短・短・長」と光り、
    てっぺんに青い灯。灯のまわりを白磁の輪が回り、左右から二つの白磁の鈴が下がる（舌は青く光る）。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("crystal", (8, 20.5, 8), parent="root")
    w.bone("ring", (8, 20.5, 8), parent="root")
    w.bone("bells", (8, 17.5, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "pc_porcelain", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 23, 1), "pc_joint", inflate=-0.05, tags={"base": 3.4, "lines": True})
    for k, y in enumerate((-4, 7, 12)):
        w.box("root", f"node_{k}", (7, y, 7), (2, 2, 2), "pc_porcelain", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "pc_navy", inflate=-0.3, tags={"wrap": True})
    w.box("root", "collar", (7, 15.5, 7), (2, 2, 2), "pc_porcelain", inflate=-0.15, tags={"base": 4.4})
    # 灯：白磁の台・4本の柱・2段の屋根・てっぺんの青い灯
    w.box("root", "lamp_floor", (6, 17.5, 6), (4, 1, 4), "pc_porcelain", inflate=-0.1, tags={"base": 4.4})
    for k, (x, z) in enumerate(((6, 6), (9, 6), (6, 9), (9, 9))):
        w.box("root", f"pillar_{k}", (x, 18.5, z), (1, 4, 1), "pc_porcelain", inflate=-0.2, tags={"base": 4.7})
    w.box("root", "roof", (5.5, 22.5, 5.5), (5, 1, 5), "pc_porcelain", inflate=-0.1, tags={"base": 4.6})
    w.box("root", "roof_seam", (5.5, 22.2, 5.5), (5, 1, 5), "pc_joint", inflate=-0.35)
    w.box("root", "roof_top", (6.5, 23.5, 6.5), (3, 1, 3), "pc_porcelain", inflate=-0.1, tags={"base": 4.9})
    w.box("root", "beacon", (7.5, 24.5, 7.5), (1, 1, 1), "pc_signal", inflate=-0.05, glow=True, tags={"base": 3.6})
    w.centered("crystal", "crystal", (8, 20.5, 8), (2, 3, 2), "pc_signal", inflate=0.05, rot_deg=45, axis="y", glow=True,
               tags={"base": 3.0})
    # 回る輪
    ring_of(w, "ring", "bead", (8, 20.5, 8), 4.4, 12, lit_every=6)
    # 二つの白磁の鈴（腕の先から下がる）
    for side, x0 in (("l", 4.0), ("r", 12.0)):
        w.centered("bells", f"arm_{side}", ((x0 + 8) / 2.0, 17.2, 8), (4, 1, 1), "pc_joint", inflate=-0.2, tags={"base": 3.4})
        w.centered("bells", f"cord_{side}", (x0, 16.5, 8), (1, 1, 1), "pc_joint", inflate=-0.35)
        w.centered("bells", f"bell_{side}", (x0, 15.3, 8), (2, 2, 2), "pc_porcelain", inflate=-0.05, tags={"base": 4.8})
        w.centered("bells", f"lip_{side}", (x0, 14.15, 8), (2, 1, 2), "pc_porcelain", inflate=0.12, tags={"base": 4.0})
        w.centered("bells", f"clapper_{side}", (x0, 13.5, 8), (1, 1, 1), "pc_signal", inflate=-0.3, glow=True)
    # 結晶は 4 秒ごとに「短・短・長」と光り（大きさで見せる）、ゆっくり回る
    signal = {"scale": {"0.0": [1, 1, 1], "0.1": [1.35, 1.35, 1.35], "0.25": [1, 1, 1], "0.45": [1.35, 1.35, 1.35],
                        "0.6": [1, 1, 1], "1.0": [1, 1, 1], "1.3": [1.55, 1.55, 1.55], "1.9": [1.55, 1.55, 1.55],
                        "2.2": [1, 1, 1], "4.0": [1, 1, 1]},
              "rotation": {"0.0": [0, 0, 0], "2.0": [0, 180, 0], "4.0": [0, 360, 0]}}
    idle = {"crystal": signal, "ring": spin("y", 4.0, sign=-1),
            "bells": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 3], "2.0": [0, 0, 0], "3.0": [0, 0, -3], "4.0": [0, 0, 0]}}}
    use = {"ring": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, -360, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.1, 1.3], "0.8": [1, 1, 1]}},
           "crystal": {"scale": {"0.0": [1, 1, 1], "0.15": [1.7, 1.7, 1.7], "0.8": [1, 1, 1]}},
           "bells": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, 10], "0.35": [0, 0, -8], "0.55": [0, 0, 4], "0.8": [0, 0, 0]}}}
    return w, anim(w.name, 4.0, idle, 0.8, use)


def build_bow():
    """照準弓：白磁の腕（黒い鋼の継ぎ目）の背を、青く光る回路の線が走る。握りの前に浮かぶ照準のレンズの輪が回り、
    腕の先の光る節を通る弦が青く光る。弦の位置と持ち方は灼鋼・鍛鉄の弓と同じ。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("sight", (4.4, 4.8, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "pc_navy", inflate=-0.1, tags={"wrap": True})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "pc_porcelain", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "pc_porcelain", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "pc_signal", inflate=-0.1, glow=True)
    segs = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))
    for k, (y0, h, x) in enumerate(segs):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "pc_porcelain", inflate=0.15, tags={"base": 4.5})
            w.box(bone, f"line_{k}", (x - 1.05, yy + 0.5, 7.5), (1, h - 1, 1), "pc_signal", inflate=-0.32, glow=True,
                  tags={"base": 2.4})
        w.box("upper", f"joint_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "pc_joint", inflate=0.08)
        w.box("lower", f"joint_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "pc_joint", inflate=0.08)
    # 腕の先：白磁の帽子と、弦が通る光る節
    for bone, y in (("upper", 20.6), ("lower", -15.6)):
        w.centered(bone, "tip_cap", (10.4, y, 8.0), (2, 2, 1), "pc_porcelain", inflate=-0.15, tags={"base": 4.8})
        w.centered(bone, "tip_node", (10.4, y, 8.0), (1, 1, 1), "pc_signal", inflate=0.08, glow=True, tags={"base": 3.6})
    # 青く光る弦（x 10.75〜11.0。灼鋼・鍛鉄の弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "pc_signal", inflate=-0.38, glow=True, tags={"base": 3.0})
    # 握りの前に浮かぶ照準のレンズ（x を向く輪と、まん中のレンズ）
    ring_of(w, "sight", "sight", (4.4, 4.8, 8.0), 1.9, 8, plane="yz", lit_every=0, base_mat="pc_porcelain")
    w.centered("sight", "sight_lens", (4.4, 4.8, 8.0), (1, 2, 2), "pc_eye", inflate=-0.05, glow=True, tags={"base": 2.6})
    sway = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, 1.5], "3.0": [0, 0, 0]}}
    sway_l = {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, -1.5], "3.0": [0, 0, 0]}}
    idle = {"upper": sway, "lower": sway_l,
            "sight": {"rotation": spin("x", 3.0)["rotation"], "position": {"0.0": [0, 0, 0], "1.5": [0, 0.5, 0], "3.0": [0, 0, 0]}}}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "sight": {"rotation": {"0.0": [0, 0, 0], "0.5": [720, 0, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.4, 1.4, 1.4], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


def build_daggers():
    """頁切り：紙切りナイフのような細い白い刃。両のふちと切っ先が残響のインクで青く光る。鍔の小さな観測レンズと、
    柄頭から下がる紺のしおりのひも（先が光る）。手のまわりを光る文字がめぐる。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("orbit", (8, 3.0, 8), parent="root")
    w.bone("ribbon", (8, -2.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "pc_porcelain", inflate=-0.15, tags={"base": 4.6})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "pc_navy", inflate=0.15, tags={"wrap": True})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "pc_joint", inflate=-0.15, tags={"base": 3.4})
    w.box("root", "guard_lens_f", (7.5, 3.8, 6.6), (1, 1, 1), "pc_eye", inflate=-0.12, glow=True)
    w.box("root", "guard_lens_b", (7.5, 3.8, 8.4), (1, 1, 1), "pc_eye", inflate=-0.12, glow=True)
    w.box("root", "blade", (7, 4.8, 7.5), (2, 10, 1), "pc_porcelain", inflate=-0.25, tags={"base": 4.8})
    w.box("root", "edge_l", (6.6, 5.0, 7.5), (1, 9, 1), "pc_ink", inflate=-0.33, glow=True, tags={"base": 2.8})
    w.box("root", "edge_r", (8.4, 5.0, 7.5), (1, 9, 1), "pc_ink", inflate=-0.33, glow=True, tags={"base": 2.8})
    w.box("root", "tip_0", (7, 14.8, 7.5), (2, 1, 1), "pc_porcelain", inflate=-0.27, tags={"base": 5.0})
    w.box("root", "tip_1", (7.5, 15.6, 7.5), (1, 1, 1), "pc_porcelain", inflate=-0.3, tags={"base": 5.2})
    w.box("root", "tip_ink", (7.5, 16.3, 7.5), (1, 1, 1), "pc_ink", inflate=-0.34, glow=True, tags={"base": 4.0})
    # しおりのひも（柄頭の輪から下がる。先が光る）
    w.box("ribbon", "loop", (7.5, -2.4, 7.5), (1, 1, 1), "pc_joint", inflate=-0.3)
    w.box("ribbon", "ribbon", (7.5, -6, 8.2), (1, 4, 0), "pc_navy", tags={"base": 3.4})
    w.box("ribbon", "ribbon_tip", (7.5, -7, 8.2), (1, 1, 0), "pc_ink", glow=True, tags={"base": 3.6})
    # 手のまわりをめぐる光る文字（高さを変えて）
    for k in range(6):
        a = math.radians(60 * k)
        w.centered("orbit", f"glyph_{k}", (8 + math.sin(a) * 4.3, 3.0 + (k % 3 - 1) * 1.4, 8 + math.cos(a) * 4.3), (1, 1, 1),
                   "pc_ink", inflate=-0.2, glow=True, tags={"base": 2.6 + (k % 3) * 0.7})
    idle = {"orbit": spin("y", 1.6),
            "ribbon": {"rotation": {"0.0": [0, 0, 0], "0.4": [0, 0, 8], "1.2": [0, 0, -8], "1.6": [0, 0, 0]}}}
    use = {"orbit": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.35, 1.1, 1.35], "0.5": [1, 1, 1]}},
           "ribbon": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 24], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 1.6, idle, 0.5, use)


def build_gauntlets():
    """機兵籠手（腕の座標。Java 版の籠手と同じ。両手にはめる）：警備機兵の白い装甲の拳と、黒い鋼の継ぎ目。手の甲の青い核が
    脈を打ち、拳の甲に三つの光。まわりを白磁の板と光の粒がめぐる。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("core", (8, 7.7, 4.6), parent="root")
    w.bone("plates", (8, 5, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "pc_joint", inflate=0.2, tags={"base": 3.0, "lines": True})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "pc_porcelain", inflate=0.3, tags={"base": 4.4})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "pc_porcelain", inflate=0.05, tags={"base": 4.5})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "pc_porcelain", inflate=-0.05, tags={"base": 4.3})
    w.box("root", "knuckle_joint", (5.5, 9.0, 5.5), (5, 1, 5), "pc_joint", inflate=0.12)
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "pc_porcelain", inflate=0.2, tags={"base": 4.8})
    # 手の甲の青い核（黒い鋼の受け）と、拳の甲の三つの光
    w.box("root", "core_housing", (6.5, 6.2, 4.7), (3, 3, 1), "pc_joint", inflate=-0.05, tags={"base": 3.4})
    w.centered("core", "core", (8, 7.7, 4.6), (2, 2, 1), "pc_signal", inflate=0.05, glow=True, tags={"base": 3.0})
    for k, x in enumerate((6.3, 8.0, 9.7)):
        w.centered("root", f"knuckle_light_{k}", (x, 10.4, 5.0), (1, 1, 1), "pc_signal", inflate=-0.3, glow=True, tags={"base": 3.6})
    # まわりをめぐる白磁の板（輪にそって向く）と光の粒
    for k in range(6):
        a = math.radians(60 * k)
        w.centered("plates", f"plate_{k}", (8 + math.sin(a) * 4.6, 5.0 + (0.4 if k % 2 else -0.2), 8 + math.cos(a) * 4.6),
                   (2, 1, 1), "pc_porcelain", inflate=-0.05, rot_deg=SIGN_Y * math.degrees(a), axis="y", tags={"base": 4.7})
        b = math.radians(60 * k + 30)
        w.centered("plates", f"spark_{k}", (8 + math.sin(b) * 4.6, 5.0, 8 + math.cos(b) * 4.6), (1, 1, 1), "pc_signal",
                   inflate=-0.25, glow=True, tags={"base": 3.4})
    pulse = {"scale": {"0.0": [1, 1, 1], "0.3": [1.3, 1.3, 1.3], "1.0": [1, 1, 1]}}
    idle = repeat({"core": pulse}, 1.0, 4)
    idle["plates"] = spin("y", 4.0)
    use = {"plates": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 540, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.12": [1.35, 1.2, 1.35], "0.5": [1, 1, 1]}},
           "core": {"scale": {"0.0": [1, 1, 1], "0.1": [1.8, 1.8, 1.8], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "白磁の索引剣（ナイト）",
     "本の背の形の鍔のまん中の観測レンズ・刃を走る青い回路\nまわりをめぐって1枚ずつ返る、4枚の光の札"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "白磁の観測大剣（ナイト）",
     "八角の枠の中の大きな観測レンズ（まばたきする）\n目盛りのある刃と、かたむいて回る観測の輪"),
    (build_grimoire, "staff", grimoire_display, "白磁の記録の書（ウィザード）",
     "白磁の表紙の青い回路・紙のページの光る残響のインク\n浮かんでは消える文字・めくれる光のページ・めぐる光の札"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "白磁の信号鈴杖（ヒーラー）",
     "研究都市の灯のような白磁の灯の中で「短・短・長」と光る結晶\n回る輪と、青い舌の二つの白磁の鈴"),
    (build_bow, "bow", lambda: java_display("bow"), "白磁の照準弓（アーチャー）",
     "白い腕の背を走る青い回路の線・青く光る弦\n握りの前に浮かんで回る、照準のレンズ"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "白磁の頁切り（ローグ）",
     "紙切りナイフのような細い刃の、青く光るインクのふち\nしおりのひもと、手のまわりをめぐる光る文字"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "白磁の機兵籠手（モンク）",
     "警備機兵の白い装甲の拳・手の甲で脈を打つ青い核\nまわりをめぐる白磁の板と光の粒（両手にはめる）"),
)


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), PorcelainWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：白磁の兜・黒い鋼の面の帯と、青いレンズの目の筋（警備機兵の目）・頭の上の白磁のひれ（青い回路）・耳の観測器
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "pc_porcelain", inflate=1.0, tags={"base": 4.3})
    g.cube(H, "visor", (-3.5, 26.4, -5.35), (7, 2, 1), "pc_joint", tags={"base": 2.4})
    g.cube(H, "eye_band", (-3.0, 26.9, -5.7), (6, 1, 1), "pc_lens", inflate=-0.2, tags={"base": 3.4})
    g.cube(H, "fin", (-0.5, 32.4, -4), (1, 3, 8), "pc_porcelain", inflate=0.05, tags={"base": 4.7, "circuit": True})
    pair(g, H, H, "cheek", (-5.2, 24.2, -4.6), (1, 4, 5), "pc_porcelain", tags={"base": 3.9, "trim_dark": True})
    pair(g, H, H, "ear", (-5.5, 27.6, -0.5), (1, 2, 2), "pc_joint", tags={"base": 3.0})
    pair(g, H, H, "ear_lens", (-5.75, 28.1, 0.0), (1, 1, 1), "pc_lens", inflate=-0.1)
    # 胴：白磁の胴・腰の黒い鋼の継ぎ目・胸のまん中の観測レンズと、そこから下がる二本の青い線・草摺
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "pc_porcelain", inflate=1.0, tags={"base": 4.3})
    g.cube(B, "seam", (-5, 16.2, -3.3), (10, 1, 7), "pc_joint", inflate=-0.25)
    g.cube(B, "lens_rim", (-1.5, 18.5, -3.4), (3, 3, 1), "pc_joint", inflate=-0.05)
    g.cube(B, "lens", (-1, 19, -3.6), (2, 2, 1), "pc_lens", inflate=-0.1)
    pair(g, B, B, "trace", (-2.6, 12.6, -3.5), (1, 3, 1), "pc_circuit", inflate=-0.3, tags={"base": 4.4})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "pc_joint", inflate=-0.2, tags={"lines": True})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "pc_porcelain", tags={"base": 4.2, "trim_dark": True})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "pc_porcelain", tags={"base": 4.0, "trim_dark": True})
    # 腕：黒い鋼の下着に、白磁の二の腕と小手・段に重ねた肩当て（下のふちが黒い鋼）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "pc_joint", inflate=0.55, tags={"base": 2.8, "lines": True})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "pc_porcelain", inflate=-0.3, tags={"base": 4.3, "trim_dark": True})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "pc_porcelain", inflate=-0.3, tags={"base": 4.5})
    for k, (y, rz) in enumerate(((21.6, -12), (20.0, -20), (18.4, -28))):
        pair(g, RA, LA, f"pauldron_{k}", (-9.8, y, -3.0), (6, 2, 6), "pc_porcelain", rot=(0, 0, rz), pivot=(-5, 23, 0),
             tags={"base": 4.5 - 0.3 * k, "trim_dark": k == 2})
    # 脚：白磁の脚甲・黒い鋼の膝・腿の継ぎ目
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "pc_porcelain", inflate=0.6, tags={"base": 4.3})
    pair(g, RL, LL, "knee", (-3.4, 5.0, -3.1), (3, 3, 1), "pc_joint", tags={"base": 3.0})
    pair(g, RL, LL, "thigh_seam", (-4.6, 9.0, -2.7), (5, 1, 5), "pc_joint", inflate=-0.05)
    # 足：白磁の鉄靴・黒い鋼の底・白磁のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "pc_porcelain", inflate=0.8, tags={"base": 4.2})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "pc_joint", inflate=-0.05)
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "pc_porcelain", inflate=0.05, tags={"base": 4.8})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 講師帽：紺の角帽（帽体と、ななめに置いた四角い板。板のふちに青い線）・真鍮のボタン・板の角から下がる青い房・
    # 前の観測レンズの記章（真鍮の枠）
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "pc_navy", inflate=0.9, tags={"base": 2.9})
    g.cube(H, "board", (-5, 33.6, -5), (10, 1, 10), "pc_navy", rot=(0, 45, 0), pivot=(0, 34, 0),
           tags={"base": 2.5, "trim": "pc_circuit"})
    g.cube(H, "button", (-0.5, 34.5, -0.5), (1, 1, 1), "pc_brass", inflate=-0.05)
    g.cube(H, "tassel_cord", (-7.3, 31.2, -0.5), (1, 3, 1), "pc_circuit", inflate=-0.3, tags={"base": 4.4})
    g.cube(H, "tassel", (-7.3, 29.8, -0.5), (1, 2, 1), "pc_circuit", inflate=0.05, tags={"base": 4.8})
    g.cube(H, "badge_rim", (-1.5, 30.2, -5.2), (3, 3, 1), "pc_brass", inflate=-0.1)
    g.cube(H, "badge", (-1, 30.7, -5.45), (2, 2, 1), "pc_lens", inflate=-0.1)
    # 講師衣：研究院の白い上着（前が開いて紺の内着が見える。すそに青い線）・白い襟の折り返し・紺の高い襟と真鍮の留め金・
    # 皮の帯・右の腰の紺の本・うしろのすそ
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "pc_coat", inflate=0.75, tags={"base": 4.3})
    g.cube(B, "inner", (-2, 7, -3.0), (4, 15, 1), "pc_navy", tags={"base": 2.8, "trim": "pc_circuit"})
    pair(g, B, B, "lapel", (-3.2, 15, -3.05), (1, 7, 1), "pc_coat", tags={"base": 4.8})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "pc_navy", inflate=0.3, tags={"base": 3.0})
    g.cube(B, "clasp", (-1, 21.3, -3.6), (2, 1, 1), "pc_brass", inflate=-0.05)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "pc_hide", inflate=0.12, tags={"base": 3.0})
    g.cube(B, "book", (-6.4, 7.8, -1.5), (2, 4, 3), "pc_navy", tags={"base": 2.4, "trim": "pc_paper"})
    g.cube(B, "tail_back", (-4, 6.5, 2.3), (8, 6, 1), "pc_coat", tags={"base": 4.0, "trim": "pc_circuit"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pc_coat", inflate=0.5, tags={"base": 4.3})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "pc_navy", inflate=-0.4, tags={"base": 2.8, "trim_top": "pc_circuit"})
    # 下衣：紺の長い下衣と、すその青い線
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "pc_navy", inflate=0.75, tags={"base": 2.9})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "pc_navy", inflate=0.5, tags={"base": 2.6, "trim": "pc_circuit"})
    # 革靴：つぎはぎの皮の靴と、真鍮の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "pc_hide", inflate=0.6, tags={"base": 3.2})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "pc_brass")
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 医務頭巾：白い頭巾・額を渡る青い線・まん中の白磁の記章（青い十字）
    hood(g, "pc_coat", tags={"base": 4.5})
    g.cube(H, "circlet", (-4.5, 29.4, -5.3), (9, 1, 1), "pc_circuit", tags={"base": 4.0})
    pair(g, H, H, "circlet_side", (-5.4, 29.4, -4.6), (1, 1, 9), "pc_circuit", tags={"base": 3.8})
    g.cube(H, "badge", (-1.5, 28.4, -5.65), (3, 3, 1), "pc_porcelain", tags={"base": 4.8, "plus": True})
    # 医務衣：白い長衣・青い線の高い襟・前の青い合わせ・紺の帯と皮の袋・右の腰の薬の小瓶・背の白い医務の箱（青い十字）
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "pc_coat", inflate=0.75, tags={"base": 4.5})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "pc_coat", inflate=0.3, tags={"base": 4.2, "trim_top": "pc_circuit"})
    g.cube(B, "placket", (-0.5, 12.5, -2.95), (1, 10, 0), "pc_circuit", tags={"base": 4.2})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "pc_navy", inflate=0.12, tags={"base": 2.8})
    g.cube(B, "pouch", (1.2, 8.4, -3.7), (3, 3, 1), "pc_hide", tags={"base": 3.4})
    for k in range(3):
        g.cube(B, f"vial_{k}", (-5.9, 8.4, -1.7 + 1.3 * k), (1, 2, 1), "pc_lens", inflate=-0.08)
        g.cube(B, f"vial_cap_{k}", (-5.9, 10.3, -1.7 + 1.3 * k), (1, 1, 1), "pc_joint", inflate=-0.18)
    g.cube(B, "pack", (-2.5, 13, 2.8), (5, 7, 2), "pc_porcelain", inflate=0.1, tags={"base": 4.3, "plus": True})
    pair(g, B, B, "sling", (-3.5, 13, -3.05), (1, 10, 1), "pc_navy", inflate=-0.25, tags={"base": 3.0})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pc_coat", inflate=0.5, tags={"base": 4.5})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "pc_coat", inflate=-0.4, tags={"base": 4.2, "trim": "pc_circuit"})
    # 医務裾：白い長い下衣と、すその青い帯
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "pc_coat", inflate=0.75, tags={"base": 4.4})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "pc_circuit", inflate=0.5, tags={"base": 4.0})
    # 医務靴：白い靴と、紺の留めひも
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "pc_coat", inflate=0.6, tags={"base": 4.2})
    pair(g, RB, LB, "strap", (-3.4, 1.0, -2.9), (3, 1, 1), "pc_navy", tags={"base": 3.0})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 観測帽：つぎはぎの皮の帽子・白磁のひさし・右目の前に下ろした観測レンズ（真鍮の枠と蝶番）
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "pc_hide", inflate=0.75, tags={"base": 3.3})
    g.cube(H, "visor", (-4, 28.6, -7.2), (8, 1, 3), "pc_porcelain", tags={"base": 4.5, "trim_dark": True})
    g.cube(H, "hinge", (-5.2, 28.6, -4.9), (1, 2, 1), "pc_brass")
    g.cube(H, "loupe_arm", (-5.2, 26.6, -5.6), (1, 2, 1), "pc_brass", inflate=-0.2)
    g.cube(H, "loupe_rim", (-4.4, 25.6, -6.0), (3, 3, 1), "pc_brass", inflate=-0.05)
    g.cube(H, "loupe", (-3.9, 26.1, -6.25), (2, 2, 1), "pc_lens", inflate=-0.08)
    # 観測胴着：つぎはぎの皮の胴着（白く抜けた縫い目）・左の胸の白磁の板・胸を斜めに渡る紺の帯・黒い鋼の帯・
    # 左の腰の真鍮の遠眼鏡・背の矢筒（青い羽根の矢）・弓を持つ左の肩だけの白磁の肩当て
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "pc_hide", inflate=0.6, tags={"base": 3.4, "patches": True})
    g.cube(B, "chest_plate", (0.6, 15.6, -2.95), (3, 5, 1), "pc_porcelain", inflate=-0.05, tags={"base": 4.4, "trim_dark": True})
    g.cube(B, "strap", (-6, 17.5, -3.2), (12, 1, 1), "pc_navy", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.0})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "pc_joint", tags={"base": 2.8})
    g.cube(B, "spyglass", (2.4, 7.4, -3.3), (1, 4, 1), "pc_brass", inflate=0.05, tags={"base": 4.0})
    g.cube(B, "spyglass_lens", (2.4, 6.9, -3.3), (1, 1, 1), "pc_lens", inflate=-0.05)
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "pc_hide", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 2.9})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "pc_porcelain", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
           tags={"base": 4.5})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "pc_circuit", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.6})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pc_hide", inflate=0.45, tags={"base": 3.1})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "pc_porcelain", inflate=-0.35, tags={"base": 4.4, "trim_dark": True})
    g.cube(LA, "pauldron", (4.2, 21.0, -3.0), (5, 2, 6), "pc_porcelain", rot=(0, 0, 18), pivot=(5, 23, 0),
           tags={"base": 4.4, "trim_dark": True})
    # 観測脚絆：つぎはぎの皮と、膝の白磁の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "pc_hide", inflate=0.45, tags={"base": 3.2})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "pc_porcelain", tags={"base": 4.5, "trim_dark": True})
    # 長靴：つぎはぎの皮の長靴・白磁のつま先・紺の折り返し
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "pc_hide", inflate=0.7, tags={"base": 2.9})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.6), (3, 2, 1), "pc_porcelain", inflate=0.05, tags={"base": 4.6})
    pair(g, RB, LB, "cuff", (-4.0, 3.6, -2.0), (4, 1, 4), "pc_navy", inflate=0.82, tags={"base": 3.0})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 単眼面：紺の頭巾・顔をおおう白磁の面（右目に観測レンズ・左目に細いすき間）・口もとの紺の布
    hood(g, "pc_navy", tags={"base": 2.7})
    g.cube(H, "mask", (-4, 25.0, -5.35), (8, 6, 1), "pc_porcelain", tags={"base": 4.5})
    g.cube(H, "lens_rim", (-3.3, 26.4, -5.6), (3, 3, 1), "pc_joint", inflate=-0.05)
    g.cube(H, "lens", (-2.8, 26.9, -5.85), (2, 2, 1), "pc_lens", inflate=-0.05)
    g.cube(H, "slit", (0.7, 27.4, -5.55), (2, 1, 1), "pc_joint", inflate=-0.1, tags={"base": 1.4})
    g.cube(H, "scarf", (-3.5, 23.4, -5.2), (7, 2, 1), "pc_navy", tags={"base": 3.3})
    # 書庫装束：紺の装束・胸を交差する青い帯と白磁の留め金・皮の帯・腰の巻物と紙の袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "pc_navy", inflate=0.6, tags={"base": 2.9})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "pc_circuit", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.8})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "pc_circuit", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.8})
    g.cube(B, "buckle", (-1, 17, -3.6), (2, 2, 1), "pc_porcelain", inflate=0.05, tags={"base": 4.8})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "pc_hide", inflate=0.05, tags={"base": 3.0})
    pair(g, B, B, "scroll", (-4.9, 7.6, -3.0), (1, 3, 1), "pc_paper", tags={"base": 4.4})
    g.cube(B, "page_pouch", (1.0, 8.2, -3.7), (3, 3, 1), "pc_paper", tags={"base": 4.0, "text": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pc_navy", inflate=0.45, tags={"base": 2.9})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "pc_hide", inflate=-0.35, tags={"base": 3.1})
    # 脚絆：紺と、すねの白磁の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "pc_navy", inflate=0.45, tags={"base": 2.9})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "pc_porcelain", tags={"base": 4.4})
    # 足袋：紺と、白磁の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "pc_navy", inflate=0.6, tags={"toe_split": True, "base": 2.7})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "pc_porcelain", inflate=-0.2, tags={"base": 4.3})
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：白い鉢巻・額の観測レンズ（黒い鋼の枠）・うしろに垂れる二本の端（すそに青い線）
    g.cube(H, "band", (-4, 29.05, -4), (8, 1, 8), "pc_coat", inflate=1.05, tags={"base": 4.6})
    g.cube(H, "lens_rim", (-1.5, 28.6, -5.55), (3, 2, 1), "pc_joint", tags={"base": 3.0})
    g.cube(H, "lens", (-1, 28.9, -5.8), (2, 1, 1), "pc_lens", inflate=0.05, tags={"base": 3.6})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "pc_coat", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 4.4, "trim": "pc_circuit"})
    # 道着：白い道着（紺の打ち合わせ）・紺の帯と結び目・胸の皮のひもの首飾り（白磁の円盤と、まん中の小さなレンズ）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "pc_coat", inflate=0.6, tags={"lapel": "pc_navy", "base": 4.5})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "pc_navy", inflate=-0.2, tags={"base": 2.8})
    g.cube(B, "knot", (-1.5, 10.6, -4.2), (3, 2, 1), "pc_navy", inflate=0.05, tags={"base": 3.2})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, -4.1), (1, 4, 1), "pc_navy", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, -3.6),
               tags={"base": 3.0})
    for k, (x, y) in enumerate(((-2.6, 22.2), (-1.8, 21.2), (-1.0, 20.2), (1.0, 20.2), (1.8, 21.2), (2.6, 22.2))):
        g.cube(B, f"cord_{k}", (x - 0.5, y - 0.5, -3.25), (1, 1, 1), "pc_hide", inflate=-0.12, tags={"base": 2.8})
    g.cube(B, "pendant", (-1.5, 17.4, -3.5), (3, 3, 1), "pc_porcelain", inflate=-0.05, tags={"base": 4.6})
    g.cube(B, "pendant_lens", (-0.5, 18.4, -3.75), (1, 1, 1), "pc_lens")
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "pc_coat", inflate=0.45, tags={"base": 4.4})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "pc_navy", inflate=0.4, tags={"wrap": True, "base": 3.0})
    pair(g, RA, LA, "bracer", (-9, 12.2, -3), (6, 3, 6), "pc_porcelain", inflate=-0.4, tags={"base": 4.5, "trim_dark": True})
    # 袴：紺の袴（ひだ）と、すその白い帯
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "pc_navy", inflate=0.8, tags={"pleats": True, "base": 2.9})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "pc_coat", inflate=-0.05, tags={"base": 4.3})
    # 草鞋：白磁の底・紺の鼻緒・皮の足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "pc_porcelain", inflate=-0.2, tags={"base": 4.4})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "pc_navy", tags={"base": 3.0})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "pc_hide", inflate=-0.05, tags={"base": 3.0})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "白磁の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "警備機兵のような白磁の兜と、\n青いレンズの目の筋・頭の上のひれ。\n胸のまん中の観測レンズと、\n黒い鋼の継ぎ目・段の肩当て。"},
    "wizard": {"build": build_wizard, "title": "白磁の講師衣（ウィザード）",
               "pieces": (("講師帽", "head", PREFIX + "_wizard_hat"), ("講師衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("革靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "研究院の講師の紺の角帽と、\n板の角から下がる青い房。\n白い上着の前から見える紺の内着と、\n真鍮の留め金・腰の紺の本。"},
    "healer": {"build": build_healer, "title": "白磁の医務衣（ヒーラー）",
               "pieces": (("医務頭巾", "head", PREFIX + "_healer_hood"), ("医務衣", "chest", PREFIX + "_healer_robe"),
                          ("医務裾", "legs", PREFIX + "_healer_legwear"), ("医務靴", "feet", PREFIX + "_healer_shoes")),
               "note": "研究院の医務室の白い頭巾と、\n額の青い十字の記章。\n青い線の襟と合わせ・腰の薬の小瓶、\n背の白い医務の箱（青い十字）。"},
    "archer": {"build": build_archer, "title": "白磁の観測胴着（アーチャー）",
               "pieces": (("観測帽", "head", PREFIX + "_archer_cap"), ("観測胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("観測脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "白磁のひさしの皮の帽子と、\n右目の前に下ろした観測レンズ。\nつぎはぎの皮の胴着（白い縫い目）と、\n左の肩の白磁の当て・腰の遠眼鏡。"},
    "rogue": {"build": build_rogue, "title": "白磁の書庫装束（ローグ）",
              "pieces": (("単眼面", "head", PREFIX + "_rogue_mask"), ("書庫装束", "chest", PREFIX + "_rogue_garb"),
                         ("脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "顔をおおう白磁の面と、\n右目の観測レンズ・左目の細いすき間。\n胸を交差する青い帯と、\n腰の巻物と紙の袋。"},
    "monk": {"build": build_monk, "title": "白磁の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額に観測レンズの白い鉢巻と、\nうしろに垂れる二本の端。\n紺の打ち合わせの白い道着と、\n胸の白磁の円盤・前腕の白磁の当て。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

def build_shield():
    """白磁の盾：上が丸く下がとがる、警備機兵の装甲のような白磁の盾。黒い鋼のふちと板の継ぎ目、まん中の観測レンズと、
    そこから下へ走る青い回路の木。裏は、警備機兵の装甲片のように黒く焼け焦げている。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((6.5, 7.8, 4.2), (4.8, 6.5, 5.4), (0.0, 4.8, 6.0), (-3.0, 0.0, 5.6), (-5.5, -3.0, 4.6), (-7.0, -5.5, 3.2),
            (-8.2, -7.0, 1.8))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "pc_porcelain", tags={"base": 4.4, "burnt_back": True})
        m.box(f"rim_l_{k}", (-half - 0.45, y0, 0.9), (-half, y1, 2.9), "pc_joint")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.45, y1, 2.9), "pc_joint")
    m.box("rim_top", (-4.65, 7.8, 0.9), (4.65, 8.3, 2.9), "pc_joint")
    m.box("rim_bottom", (-2.25, -8.6, 0.9), (2.25, -8.2, 2.9), "pc_joint")
    # 板の継ぎ目（黒い鋼の細い線）
    m.box("seam_a", (-6.0, 0.9, 2.75), (6.0, 1.3, 3.0), "pc_joint")
    m.box("seam_b", (-4.6, -4.6, 2.75), (4.6, -4.2, 3.0), "pc_joint")
    # 観測レンズ（黒い鋼の枠）
    m.box("lens_rim", (-1.8, 2.2, 2.75), (1.8, 5.8, 3.3), "pc_joint")
    m.box("lens", (-1.2, 2.8, 3.1), (1.2, 5.2, 3.5), "pc_lens")
    # 青い回路の木（幹・左右の枝・枝の先の節）
    m.box("trace_v", (-0.35, -6.6, 2.75), (0.35, 2.2, 2.95), "pc_circuit", tags={"base": 4.2})
    m.box("trace_l", (-3.6, -2.35, 2.75), (-0.35, -1.65, 2.95), "pc_circuit", tags={"base": 4.2})
    m.box("trace_r", (0.35, -2.35, 2.75), (3.6, -1.65, 2.95), "pc_circuit", tags={"base": 4.2})
    m.box("node_l", (-4.3, -2.7, 2.75), (-3.3, -1.3, 3.05), "pc_circuit", tags={"base": 5.4})
    m.box("node_r", (3.3, -2.7, 2.75), (4.3, -1.3, 3.05), "pc_circuit", tags={"base": 5.4})
    m.box("node_low", (-0.6, -7.2, 2.75), (0.6, -6.4, 3.05), "pc_circuit", tags={"base": 5.4})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "pc_joint")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "pc_joint")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "pc_navy", tags={"wrap": True})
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
    return {"label": "白磁の盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "上が丸く下がとがる、警備機兵の装甲のような白磁\n観測レンズと青い回路の木・裏は黒く焼け焦げている",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


# ================================================================ 記録者の眼鏡（13階のボスのレア。頭・エピック）

def build_glasses():
    """記録者の眼鏡：真鍮の丸い枠（角を落とした輪。まん中は窓）に、光る青いレンズ。鼻の上の橋・つるの付け根・耳へのつる・
    耳かけ。右のレンズの上に、小さな拡大鏡をはね上げ、左のつるから細い鎖が下がる。頭のボーン（armorHead）だけに置く。"""
    g = GeoModel("recorder_glasses", 64, 32)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    # 右（体の右＝−x）を置いて、左に写す。目（x −3〜−1・y 27〜28）の前
    pair(g, H, H, "rim", (-4.2, 25.5, -4.9), (4, 4, 1), "pc_rim", inflate=-0.3, tags={"base": 4.3})
    pair(g, H, H, "lens", (-3.2, 26.5, -4.7), (2, 2, 1), "pc_eye", inflate=-0.15, glow=True, tags={"base": 2.2})
    pair(g, H, H, "hinge", (-5.0, 28.0, -4.9), (2, 1, 1), "pc_brass", inflate=-0.3, tags={"base": 4.0})
    pair(g, H, H, "temple", (-5.0, 28.0, -4.6), (1, 1, 6), "pc_brass", inflate=-0.35, tags={"base": 3.8})
    pair(g, H, H, "ear_hook", (-5.0, 26.6, 0.4), (1, 2, 1), "pc_brass", inflate=-0.35, tags={"base": 3.4})
    g.cube(H, "bridge", (-1, 27.7, -4.9), (2, 1, 1), "pc_brass", inflate=-0.35, tags={"base": 4.6})
    # はね上げた拡大鏡（右の枠の上の蝶番から、少し前へ倒して額の前に立てる）
    g.cube(H, "loupe_hinge", (-2.7, 29.2, -5.0), (1, 1, 1), "pc_brass", inflate=-0.3, tags={"base": 4.6})
    flip = {"rot": (-25, 0, 0), "pivot": (-2.2, 29.7, -4.6)}
    g.cube(H, "loupe_rim", (-3.7, 29.6, -5.2), (3, 3, 1), "pc_rim", inflate=-0.3, tags={"base": 4.4}, **flip)
    g.cube(H, "loupe_lens", (-2.7, 30.6, -5.15), (1, 1, 1), "pc_eye", inflate=-0.15, glow=True, tags={"base": 2.8}, **flip)
    # 左のつるから下がる細い鎖（たるんで、耳の下を通る）
    for k in range(8):
        t = (k + 0.5) / 8.0
        z = -3.8 + 4.6 * t
        y = 28.0 - 2.4 * math.sin(math.pi * t)
        g.cube(H, f"chain_{k}", (4.0, y - 0.5, z - 0.5), (1, 1, 1), "pc_brass", inflate=-0.36, tags={"base": 4.2})
    return g


def export_glasses(repo, out, icon_fn, palette_rows):
    from setsheet import make_set_sheet
    g = build_glasses()
    frames = fga.paint_model(g, PorcelainArmorPainter)
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
    if used > g.tex_h:
        raise SystemExit(g.name + "：絵の高さが足りない")
    g.save(repo, "armor", frames)
    fga.save_item_icons(repo, ["recorder_glasses"], icon_fn)
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    head = subset(man, ("head",))
    icon = [("記録者の眼鏡", icon_fn("recorder_glasses"))]
    views = [("正面", 180, 0), ("右の横", -90, 0), ("斜め", -145, 14), ("上から", 180, 60)]
    items = [
        {"label": "記録者の眼鏡", "rarity": "エピック（13階のボスのレア・4%）・Lv56",
         "note": "真鍮の丸い枠の、光る青いレンズ\n右の上にはね上げた小さな拡大鏡\n左のつるから下がる細い鎖\n（頭の防具。どの職業でも着られる）",
         "pairs": [(g, frames[0])], "views": views, "icons": icon},
        {"label": "かけたところ", "rarity": "頭の防具の枠",
         "note": "まだ読んでいない古代記録のある所が、\n光って見える（48ブロックのうち）",
         "pairs": [(head, mtex), (g, frames[0])], "views": views, "icons": icon, "icon_cell": 40},
    ]
    path = os.path.join(repo, "docs", "gear", "rare_f13_sheet.png")
    make_set_sheet(path, "13階のボスのレア（記録者の眼鏡）",
                   "エピック・Lv56・頭（職業を問わない）｜12月1日【補完】：記録の在りか（record_sight）・防御3・HP35・会心3",
                   items, palette=palette_rows)
    import shutil
    shutil.copy(path, os.path.join(out, os.path.basename(path)))
    print("wrote recorder_glasses")


def palette():
    return [
        ("白磁・黒い鋼・青い回路", [RAMPS["pc_porcelain"][i] for i in (2, 4, 6)] + [RAMPS["pc_joint"][2], RAMPS["pc_joint"][4],
                                                                         RAMPS["pc_circuit"][4]]),
        ("光る信号の青・光の札・残響のインク", [SIGNAL_GLOW[2], SIGNAL_GLOW[4], PANEL_GLOW[3], PANEL_GLOW[6], INK_GLOW[2],
                                       INK_GLOW[4]]),
        ("紺・白い上着・つぎはぎの皮・紙・真鍮・レンズ", [RAMPS["pc_navy"][4], RAMPS["pc_coat"][4], RAMPS["pc_hide"][4],
                                          RAMPS["pc_paper"][4], RAMPS["pc_brass"][4], RAMPS["pc_lens"][4]]),
    ]


def main():
    import porcelain_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_porcelain"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "白磁シリーズ（13階の工房の装備）／ 12月1日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, PorcelainArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
        export_glasses(repo, out, icons.icon, palette())
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS),
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo, PorcelainWeaponPainter))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "白磁シリーズの武器と盾（13階）",
                   "コモン（工房で作る）・Lv%d｜12月1日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）" % LEVEL,
                   rows, palette=palette())
    print("ok")


if __name__ == "__main__":
    main()
