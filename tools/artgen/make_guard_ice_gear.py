"""近衛氷シリーズ（9階「氷結した王城」の職業ごとの装備。コモン）の見た目：6職業の防具（GeckoLib）と武器7・盾（11月30日【補完】）。

  python3 tools/artgen/make_guard_ice_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で足した9階のシリーズ。
シリーズの印（凍った王城の人たちから）：青みがかった、つやのある**近衛の氷**・王家の**青**と**白**と**銀**・王家の封蝋の
**雪の花の印**（5×5の紋）・**封蝋**の青・**頁**（名前の消えた古い紙）・侍女の**レース**・猟犬の青い**首輪**と銀の名札・氷の**蹄鉄**。
職業ごとに、城の人の装い（制服）にした：
  ナイト    ＝近衛兵：銀の飾り立てと、うしろに長く垂れる青い馬の毛の房の兜・雪の花の印の青い陣羽織・銀の房の肩章・拍車
  ウィザード＝書庫の司書：平たい青い帽子と羽ペン・高い襟の青い上着とレースのタイ・腰から下がる頁
  ヒーラー  ＝城の侍女：レースの縁飾りの帽子と長い青いリボン・青い服と白い前掛け・ふくらんだ袖・白いレースのすそ
  アーチャー＝王家の狩人：青い三角帽と封蝋の花形の飾り・黒い上着と首輪のたすき・腰の氷の角笛・白い乗馬の脚衣と黒い長靴
  ローグ    ＝仮面の騎兵：黒い頭巾と、はしがはね上がった銀の仮面・胸に銀の飾り紐の青い上着・左の肩にかけた毛皮のふちの上着
  モンク    ＝門の守り手：額に上を向いた氷の蹄鉄の鉢巻・白い道着と背の雪の花の印・封蝋の珠の数珠
武器：剣（手を包む籠の鍔）・大剣（受けの角と巻いた鍔）・杖（大きな羽ペン）・鈴杖（銀の輪の中の雪の花の印と鈴）・弓（猟犬の頭の弭）・
双短剣（反りのある刃と弓形の鍔）・籠手（甲の氷の蹄鉄）・盾（槍をかける切りこみと、青と白の四つ割り）。
7階の氷角（角と翼）・8階の静氷（口の覆いと鶴）・10階の女王（冠とオーロラ）とは、形（制服・帽子・房・リボン）と色（王家の青と白）で分ける。
9階のレアの近衛の誓盾（誓いの言葉を刻んだ大盾）・祈願の銀冠の王弓（銀の冠）とは、盾は切りこみと四つ割り、弓は猟犬の頭で分ける。
仕様書：docs/gear/guard_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
from make_gear_ancient_stone import weapon_display  # noqa: E402
from make_gear_phase6 import display as phase6_display, BOW_STRING_X  # noqa: E402
import floor_gear_art as fga  # noqa: E402

CREDIT = "AMEMARU: 近衛氷シリーズ（11月30日。tools/artgen/make_guard_ice_gear.py で生成）"
PREFIX = "guard_ice"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "gi_ice": ramp("#4A6C8C", "#5E84A6", "#769CBE", "#90B4D2", "#AACAE2", "#C6DEF0", "#E4F2FC"),
    "gi_royal": ramp("#101C4A", "#16265E", "#1E3274", "#28418C", "#3452A4", "#4466BC", "#5A7ED2"),
    "gi_silver": ramp("#5E6670", "#78808C", "#949CA8", "#B0B8C2", "#CAD0D8", "#E0E4EA", "#F4F6F8"),
    "gi_white": ramp("#9A9EA6", "#B4B8C0", "#CCD0D6", "#E0E3E8", "#EEF0F3", "#F7F8FA", "#FFFFFF"),
    "gi_seal": ramp("#1C1E5C", "#262A78", "#323894", "#4048AE", "#525CC4", "#6874D6", "#8490E6"),
    "gi_page": ramp("#8C8270", "#A49A86", "#BCB29C", "#D0C8B2", "#E0DAC6", "#ECE8D8", "#F8F6EE"),
    "gi_dark": ramp("#14161E", "#1C1F2A", "#262A38", "#323748", "#40465A", "#50576E", "#636B84"),
    "gi_fur": ramp("#9CA0A8", "#B6BAC2", "#CED2D8", "#E2E5EA", "#EFF1F4", "#F8F9FB", "#FFFFFF"),
})
# 王家の封蝋の「雪の花の印」（5×5。# は明るく、@ は少し暗く）
SNOWFLOWER = ("..@..", "@.#.@", ".###.", "@.#.@", "..@..")


class GuardPaint:
    def crest_px(self, c):
        """tags crest（インクの色の名前）：表と裏の大きな面のまん中に、雪の花の印。crest_side="back" で背だけ。crest_row で高さ。"""
        tags = c.el.tags
        ink = tags.get("crest")
        if not ink or abs(float(c.n[2])) < 0.6 or c.W < 5 or c.H < 5:
            return None
        if tags.get("crest_side") == "back" and c.n[2] < 0:
            return None
        r = c.j - tags.get("crest_row", (c.H - 5) // 2)
        off = (c.W - 5) // 2
        if 0 <= r < 5 and 0 <= c.i - off < 5:
            ch = SNOWFLOWER[r][c.i - off]
            if ch == "#":
                return pick(RAMPS[ink], 5.4)
            if ch == "@":
                return pick(RAMPS[ink], 4.2)
        return None

    def paint_gi_ice(self, c):
        """近衛の氷：青みがかった、つやのある氷。縦の明るい筋と、ときどき白いきらめき。"""
        tone = c.el.tags.get("base", 3.8) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 501) - 0.5) * 0.2
        if c.face.d not in ("up", "down") and (c.i + self.eid(c)) % 4 == 0:
            tone += 0.5
        if self.tex(c, 502) < 0.04:
            tone += 1.4
        return pick(RAMPS["gi_ice"], tone)

    def paint_gi_royal(self, c):
        """王家の青の布。crest で雪の花の印、frog で胸の横の銀の飾り紐、hair で縦の毛の筋。"""
        tags = c.el.tags
        px = self.crest_px(c)
        if px is not None:
            return px
        side = c.face.d not in ("up", "down")
        if tags.get("frog") and c.n[2] < -0.6 and 1 <= c.j <= c.H - 3 and c.j % 2 == 1 and 1 <= c.i <= c.W - 2:
            return pick(RAMPS["gi_silver"], 5.4 if c.i in (1, c.W - 2) else 4.4)
        if tags.get("hair") and side:
            tone = tags.get("base", 3.2) + (0.6 if c.i % 2 == 0 else -0.4) + (self.tex(c, 505) - 0.5) * 0.4
            if c.edge_dist()["bottom"] == 0 and c.i % 2 == 1:
                return None
            return pick(RAMPS["gi_royal"], tone)
        return self.cloth(c, "gi_royal", 3.0)

    def paint_gi_silver(self, c):
        """銀：面のふちが明るく、横に細いつや。fringe で房（縦の筋と、すその1点おきの切れ目）、bands で青との縞。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        d = c.edge_dist()
        if tags.get("fringe") and side:
            if d["bottom"] == 0 and c.i % 2 == 1:
                return None
            tone = 4.2 + (0.5 if c.i % 2 == 0 else -0.9)
            return pick(RAMPS["gi_silver"], tone)
        if tags.get("bands") and side and c.i % 3 == 1:
            return pick(RAMPS["gi_royal"], 3.6)
        tone = tags.get("base", 4.0) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 506) - 0.5) * 0.2
        if side and c.j % 3 == 0:
            tone += 0.4
        return pick(RAMPS["gi_silver"], tone)

    def paint_gi_white(self, c):
        """白い布。lace で、すそのレース（1点おきの切れ目と、穴の列）、lace_top で上のふちのぎざぎざ、vane で羽の筋。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        d = c.edge_dist()
        if tags.get("lace") and side:
            if d["bottom"] == 0 and c.i % 2 == 1:
                return None
            if d["bottom"] == 1 and c.i % 4 == 2:
                return None
        if tags.get("lace_top") and side and d["top"] == 0 and c.i % 2 == 1:
            return None
        if tags.get("vane") and side:
            tone = 4.8 + (-0.7 if (c.i + c.j) % 3 == 0 else 0.0) + self.bevel(c, up=0.6, down=0.8)
            return pick(RAMPS["gi_white"], tone)
        return self.cloth(c, "gi_white", 4.8)

    def paint_gi_seal(self, c):
        """王家の封蝋：青い蝋。大きな面は、まん中が盛り上がって明るい。"""
        tone = c.el.tags.get("base", 3.6) + self.bevel(c, up=1.2, down=1.0)
        if c.W > 2 and c.H > 2 and c.i == c.W // 2 and c.j == c.H // 2:
            tone += 1.6
        return pick(RAMPS["gi_seal"], tone)

    def paint_gi_page(self, c):
        """古い頁：生成りの紙に、うすい文字の列（名前のところは白く抜ける）。torn で、すそがちぎれる。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        if tags.get("torn") and side and c.edge_dist()["bottom"] == 0 and self.tex(c, 507) < 0.45:
            return None
        tone = tags.get("base", 4.6) + (self.tex(c, 508) - 0.5) * 0.3 + self.bevel(c, up=0.6, down=0.8)
        if side and c.j % 2 == 1 and self.tex(c, 509) > 0.35:
            tone -= 1.4
        return pick(RAMPS["gi_page"], tone)

    def paint_gi_dark(self, c):
        return self.cloth(c, "gi_dark", 3.0)

    def paint_gi_fur(self, c):
        """白い毛皮のふち：むらの強い白と、上と下のふちの毛先。"""
        side = c.face.d not in ("up", "down")
        d = c.edge_dist()
        if side and (d["top"] == 0 or d["bottom"] == 0) and self.tex(c, 510) < 0.35:
            return None
        tone = 4.6 + (self.tex(c, 511) - 0.5) * 1.0 + self.bevel(c, up=0.6, down=0.9)
        return pick(RAMPS["gi_fur"], tone)


class GuardArmorPainter(GuardPaint, RyumonPaint, ArmorPainter):
    pass


class GuardWeaponPainter(GuardPaint, RyumonPaint, Painter):
    pass


def hood(g, mat, tags=None):
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


# ================================================================ ナイト（近衛兵）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：近衛の氷の兜・T の字の覗き穴・銀の額の帯・頭の上の銀の飾り立て・うしろに長く垂れる青い馬の毛の房
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "gi_ice", inflate=1.0)
    g.cube(H, "slit", (-3, 28, -5.15), (6, 1, 1), "gi_dark", tags={"base": 0.6})
    g.cube(H, "slit_v", (-0.5, 25, -5.15), (1, 3, 1), "gi_dark", tags={"base": 0.6})
    g.cube(H, "brow", (-4.5, 29.5, -5.3), (9, 1, 1), "gi_silver")
    g.cube(H, "comb", (-0.5, 33, -4.5), (1, 2, 9), "gi_silver")
    g.cube(H, "comb_top", (-0.5, 35, -3.5), (1, 1, 7), "gi_silver", tags={"base": 4.6})
    g.cube(H, "plume_root", (-1, 33.5, 3.5), (2, 2, 2), "gi_silver")
    g.cube(H, "tail", (-1.5, 22.5, 4.8), (3, 12, 1), "gi_royal", rot=(14, 0, 0), pivot=(0, 34.5, 5.3), tags={"hair": True})
    # 胴：近衛の氷の胴・前と後ろの青い陣羽織（雪の花の印・銀のふち）・まるい肩当てと銀の房の肩章・銀の帯
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "gi_ice", inflate=1.0)
    g.cube(B, "tabard", (-3.5, 8, -3.3), (7, 14, 1), "gi_royal", tags={"crest": "gi_white", "crest_row": 3, "trim_sides": "gi_silver"})
    g.cube(B, "tabard_back", (-3.5, 8, 2.3), (7, 14, 1), "gi_royal",
           tags={"crest": "gi_white", "crest_row": 3, "trim_sides": "gi_silver"})
    g.cube(B, "belt", (-5, 11.5, -3.5), (10, 1, 7), "gi_silver", inflate=0.05)
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "gi_ice", inflate=0.6)
    pair(g, RA, LA, "pauldron", (-9, 20, -3), (5, 4, 6), "gi_ice", rot=(0, 0, -15), pivot=(-5, 24, 0))
    pair(g, RA, LA, "epaulette", (-9.4, 23.2, -2.6), (5, 1, 5), "gi_silver", inflate=0.1)
    pair(g, RA, LA, "fringe", (-9.8, 21.0, -2.6), (1, 2, 5), "gi_silver", tags={"fringe": True})
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "gi_silver")
    # 脚：近衛の氷・外の青い線・膝の銀
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "gi_ice", inflate=0.6)
    pair(g, RL, LL, "stripe", (-4.65, 4.5, -0.5), (1, 7, 1), "gi_royal", inflate=-0.1)
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.9), (3, 2, 1), "gi_silver")
    # 足：近衛の氷の鉄靴・かかとの銀の拍車
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "gi_ice", inflate=0.8)
    pair(g, RB, LB, "spur", (-2.4, 0.6, 2.7), (1, 1, 2), "gi_silver")
    pair(g, RB, LB, "rowel", (-2.9, 0.1, 4.4), (2, 2, 1), "gi_silver", inflate=-0.2)
    return g


# ================================================================ ウィザード（書庫の司書）

def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 司書帽：銀の帯と、少し傾いた平たい青い帽子・帯の封蝋の飾り・左からうしろへ立つ一本の羽ペン
    g.cube(H, "band", (-4.5, 29.5, -4.5), (9, 2, 9), "gi_silver", inflate=0.05)
    g.cube(H, "cap", (-5.5, 31.5, -5.5), (11, 2, 11), "gi_royal", rot=(0, 0, 8), pivot=(0, 31.5, 0), tags={"base": 3.0})
    g.cube(H, "cap_top", (-4, 33.2, -4), (8, 1, 8), "gi_royal", rot=(0, 0, 8), pivot=(0, 31.5, 0), tags={"base": 3.4})
    g.cube(H, "seal", (-3.5, 29.8, -5.0), (2, 2, 1), "gi_seal", inflate=0.05)
    g.cube(H, "quill", (3.5, 31.5, -1.0), (1, 1, 8), "gi_white", rot=(40, 0, 0), pivot=(4.0, 32.0, -1.0), tags={"vane": True})
    g.cube(H, "quill_vane", (3.5, 31.0, 1.0), (1, 2, 5), "gi_white", rot=(40, 0, 0), pivot=(4.0, 32.0, -1.0), inflate=-0.05,
           tags={"vane": True})
    # 司書服：青い上着（ふちは銀）・うしろと両わきの高い襟・白いレースのタイ・銀のボタン・黒い帯と、腰から下がる頁
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "gi_royal", inflate=0.75, tags={"base": 2.8, "trim_sides": "gi_silver"})
    g.cube(B, "collar_back", (-4.5, 23, 4.3), (9, 5, 1), "gi_royal", rot=(-12, 0, 0), pivot=(0, 23, 4.3),
           tags={"base": 3.4, "trim_top": "gi_silver"})
    pair(g, B, B, "collar_side", (-5.4, 23, -1.0), (1, 4, 6), "gi_royal", tags={"base": 3.4, "trim_top": "gi_silver"})
    g.cube(B, "cravat", (-1.5, 20.5, -3.3), (3, 3, 1), "gi_white", tags={"lace": True})
    for k, y in enumerate((18.5, 16.5, 14.5)):
        g.cube(B, f"button_{k}", (-0.5, y, -3.15), (1, 1, 1), "gi_silver", inflate=-0.2)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "gi_dark", inflate=0.12)
    for k, (x, z, h, r) in enumerate(((-3.8, -3.6, 3, 8), (1.8, -3.6, 4, -8), (-5.1, -0.5, 3, 0))):
        g.cube(B, f"page_{k}", (x, 11 - h, z), (2, h, 1) if k < 2 else (1, h, 2), "gi_page", rot=(0, 0, r),
               pivot=(x + 1, 11, z + 0.5), tags={"torn": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "gi_royal", inflate=0.5, tags={"base": 2.8})
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "gi_white", tags={"lace": True})
    # 下衣：青い長い下衣（すそは銀）と、すその頁の切れはし
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "gi_royal", inflate=0.75, tags={"base": 2.8, "trim": "gi_silver"})
    pair(g, RL, LL, "page", (-3.4, 1.0, -3.0), (2, 3, 1), "gi_page", rot=(0, 0, -8), pivot=(-2.4, 4, -2.5), tags={"torn": True})
    # 布靴：黒い布と銀の留め金
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "gi_dark", inflate=0.6)
    pair(g, RB, LB, "buckle", (-2.9, 1.2, -3.0), (2, 1, 1), "gi_silver")
    return g


# ================================================================ ヒーラー（城の侍女）

def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 侍女帽：前の白いレースの縁飾り（上がぎざぎざ）と、耳まで下がる帯・頭の上のふくらんだ白い帽子・
    #         うしろの青い結び目と、長く垂れる二本の青いリボン
    g.cube(H, "frill", (-4.5, 31.5, -4.8), (9, 2, 1), "gi_white", tags={"lace_top": True})
    pair(g, H, H, "band_side", (-4.8, 28, -3.0), (1, 4, 2), "gi_white")
    g.cube(H, "cap", (-3.5, 32, -2.5), (7, 1, 6), "gi_white", inflate=0.3)
    g.cube(H, "cap_puff", (-3, 33, -2), (6, 1, 5), "gi_white", tags={"base": 5.0})
    g.cube(H, "knot", (-1.5, 30, 4.4), (3, 2, 1), "gi_royal", tags={"base": 3.6})
    pair(g, H, H, "ribbon", (-2.2, 19.5, 4.5), (1, 11, 1), "gi_royal", rot=(12, 0, 0), pivot=(-1.7, 30.5, 5.0),
         tags={"base": 3.6})
    # 侍女服：青い服・白い前掛け（すそのレース）と胸あて（上のぎざぎざ）・肩ひも・胸の封蝋の留め具・
    #         背の大きな白いリボン・ふくらんだ袖・白いレースの袖口
    g.cube(B, "dress", (-4, 12, -2), (8, 12, 4), "gi_royal", inflate=0.75, tags={"base": 3.2})
    g.cube(B, "apron", (-3.5, 7, -3.2), (7, 7, 1), "gi_white", tags={"lace": True})
    g.cube(B, "bib", (-2.5, 14, -3.2), (5, 7, 1), "gi_white", tags={"lace_top": True})
    pair(g, B, B, "strap", (-3.0, 20, -3.1), (1, 4, 6), "gi_white", inflate=-0.15)
    g.cube(B, "brooch", (-0.5, 22, -3.3), (1, 1, 1), "gi_seal", inflate=0.15)
    g.cube(B, "bow", (-2.5, 12, 2.9), (5, 2, 1), "gi_white")
    pair(g, B, B, "bow_tail", (-2.0, 8, 3.0), (1, 4, 1), "gi_white", rot=(0, 0, -10), pivot=(-1.5, 12, 3.5))
    pair(g, RA, LA, "puff", (-8.5, 18.5, -2.5), (5, 5, 5), "gi_royal", inflate=0.3, tags={"base": 3.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 7, 4), "gi_royal", inflate=0.4, tags={"base": 3.2})
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "gi_white", tags={"lace": True})
    # 長裾：青い長いすそと、下からのぞく白いレースのすそ
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "gi_royal", inflate=0.75, tags={"base": 3.2})
    pair(g, RL, LL, "petticoat", (-4.4, 1.5, -3), (5, 2, 6), "gi_white", inflate=0.5, tags={"lace": True})
    # 留め靴：黒い靴と銀の留め金・白い靴下
    pair(g, RB, LB, "sock", (-3.9, 2, -2), (4, 2, 4), "gi_white", inflate=0.45)
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 2, 4), "gi_dark", inflate=0.6)
    pair(g, RB, LB, "buckle", (-2.9, 0.8, -2.9), (2, 1, 1), "gi_silver")
    return g


# ================================================================ アーチャー（王家の狩人）

def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 三角帽：青い帽子の山と、三方へ折り返したつば（上のふちは銀。前がとがる）・前の左の封蝋の花形の飾り
    g.cube(H, "crown", (-3.5, 31, -3.5), (7, 3, 7), "gi_royal", tags={"base": 3.0})
    for k, yaw in enumerate((0, 120, 240)):
        g.cube(H, f"wall_{k}", (-6, 30, 3.0), (12, 3, 1), "gi_royal", rot=(0, yaw, 0), pivot=(0, 31, 0),
               tags={"base": 3.2, "trim_top": "gi_silver"})
    g.cube(H, "cockade", (-1, 31, 3.9), (2, 2, 1), "gi_seal", rot=(0, 120, 0), pivot=(0, 31, 0))
    g.cube(H, "cockade_pin", (-0.5, 31.5, 4.4), (1, 1, 1), "gi_silver", rot=(0, 120, 0), pivot=(0, 31, 0), inflate=-0.1)
    # 狩り上着：黒い上着（すそは青）・ななめの青い首輪のたすきと銀の名札・右の腰の氷の角笛・背の矢筒と白い矢羽根
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "gi_dark", inflate=0.6, tags={"base": 3.0, "trim": "gi_royal"})
    g.cube(B, "sash", (-6, 17.5, -3.2), (12, 2, 1), "gi_royal", rot=(0, 0, 40), pivot=(0, 18.5, -2.7), tags={"base": 3.6})
    g.cube(B, "sash_back", (-6, 17.5, 2.2), (12, 2, 1), "gi_royal", rot=(0, 0, -40), pivot=(0, 18.5, 2.7), tags={"base": 3.6})
    for k, x in enumerate((-3.4, -0.5, 2.4)):
        g.cube(B, f"tag_{k}", (x, 17.9, -3.5), (1, 1, 1), "gi_silver", rot=(0, 0, 40), pivot=(0, 18.5, -2.7), inflate=-0.1)
    g.cube(B, "horn_0", (-5.8, 9.0, -1.0), (1, 1, 3), "gi_ice", tags={"base": 4.2})
    g.cube(B, "horn_1", (-5.8, 10.0, 1.0), (1, 2, 1), "gi_ice", tags={"base": 4.2})
    g.cube(B, "horn_2", (-5.8, 11.5, -0.5), (1, 1, 2), "gi_ice", tags={"base": 4.2})
    g.cube(B, "horn_bell", (-6.3, 8.5, -2.6), (2, 2, 2), "gi_silver", inflate=-0.15)
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "gi_dark", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 2.6})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "gi_white", inflate=-0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "gi_dark", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "cuff", (-8.5, 12, -2.5), (5, 2, 5), "gi_royal", inflate=0.1, tags={"base": 3.6})
    # 狩り脚衣：白い乗馬の脚衣と、ひざの外の銀の留め具
    pair(g, RL, LL, "breeches", (-3.9, 4, -2), (4, 8, 4), "gi_white", inflate=0.45, tags={"base": 4.4})
    pair(g, RL, LL, "knee", (-4.6, 6.0, -1.0), (1, 1, 2), "gi_silver")
    # 長靴：黒い長い乗馬靴と、折り返し
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "gi_dark", inflate=0.7, tags={"base": 2.6})
    pair(g, RB, LB, "cuff", (-4.4, 4.5, -2.5), (5, 2, 5), "gi_dark", inflate=0.3, tags={"base": 3.8})
    return g


# ================================================================ ローグ（仮面の騎兵）

def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 仮面頭巾：黒い頭巾・両はしが上へはね上がった銀の仮面（目の穴は暗い）・額の封蝋の青い石・左の小さな青い羽
    hood(g, "gi_dark", tags={"base": 2.6})
    g.cube(H, "mask", (-4, 26.5, -5.3), (8, 2, 1), "gi_silver")
    pair(g, H, H, "mask_wing", (-6.0, 27.5, -5.25), (2, 1, 1), "gi_silver", rot=(0, 0, -30), pivot=(-4.0, 27.5, -4.75))
    pair(g, H, H, "eye", (-3, 27, -5.5), (2, 1, 1), "gi_dark", tags={"base": 0.4})
    g.cube(H, "jewel", (-0.5, 28.3, -5.6), (1, 1, 1), "gi_seal", inflate=0.1)
    g.cube(H, "feather", (3.6, 28.5, -5.2), (1, 4, 1), "gi_seal", rot=(0, 0, -22.5), pivot=(4.1, 28.5, -4.7), tags={"base": 4.4})
    # 騎兵服：胸に銀の飾り紐を横に並べた青い上着・銀と青の縞の腰帯・左の肩にかけた、白い毛皮のふちの上着
    g.cube(B, "dolman", (-4, 12, -2), (8, 12, 4), "gi_royal", inflate=0.6, tags={"base": 3.0, "frog": True})
    g.cube(B, "sash", (-5, 11, -3.5), (10, 2, 7), "gi_silver", inflate=-0.2, tags={"bands": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "gi_royal", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "cuff", (-8.5, 12, -2.5), (5, 2, 5), "gi_silver", inflate=0.05)
    g.cube(LA, "pelisse", (3.6, 11, -2.6), (5, 13, 5), "gi_dark", inflate=0.4, tags={"base": 3.0, "frog": True})
    g.cube(LA, "pelisse_fur", (3.6, 10.0, -2.6), (5, 1, 5), "gi_fur", inflate=0.6)
    g.cube(LA, "pelisse_collar", (3.6, 23.5, -2.6), (5, 1, 5), "gi_fur", inflate=0.6)
    # 騎兵脚衣：青い脚衣と、腿の銀の飾り結び
    pair(g, RL, LL, "breeches", (-3.9, 4, -2), (4, 8, 4), "gi_royal", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "knot", (-3.4, 8.5, -2.75), (3, 2, 1), "gi_silver")
    # 騎兵靴：上のふちがとがった黒い靴と、前の小さな銀の房
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "gi_dark", inflate=0.6, tags={"base": 2.6})
    pair(g, RB, LB, "peak", (-2.9, 4.4, -2.75), (2, 2, 1), "gi_dark", rot=(0, 0, 45), pivot=(-1.9, 5.4, -2.25), tags={"base": 3.0})
    pair(g, RB, LB, "tassel", (-2.4, 3.6, -3.2), (1, 1, 1), "gi_silver")
    return g


# ================================================================ モンク（門の守り手）

def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 蹄鉄鉢巻：青い鉢巻と、額に上を向いた氷の蹄鉄（銀の釘）・うしろに垂れる二本の端
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "gi_royal", inflate=1.05)
    g.cube(H, "shoe_bottom", (-2.5, 28.0, -5.6), (5, 1, 1), "gi_ice", tags={"base": 4.2})
    pair(g, H, H, "shoe_arm", (-3.0, 28.5, -5.6), (1, 3, 1), "gi_ice", tags={"base": 4.2})
    pair(g, H, H, "shoe_tip", (-3.4, 31.2, -5.6), (1, 1, 1), "gi_ice", tags={"base": 4.6})
    pair(g, H, H, "nail", (-3.0, 29.6, -5.9), (1, 1, 1), "gi_silver", inflate=-0.3)
    g.cube(H, "nail_c", (-0.5, 28.1, -5.9), (1, 1, 1), "gi_silver", inflate=-0.3)
    for k, x in enumerate((-2.0, 1.0)):
        g.cube(H, f"tail_{k}", (x, 23, 4.7), (1, 5, 1), "gi_royal", inflate=0.05)
    # 道着：白い道着（青い打ち合わせ）・背の雪の花の印・青い帯・封蝋の珠の数珠（V の字）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "gi_white", inflate=0.6, tags={"base": 4.6, "lapel": "gi_royal"})
    g.cube(B, "crest", (-3.5, 14, 2.65), (7, 7, 1), "gi_royal", inflate=-0.05,
           tags={"crest": "gi_white", "crest_side": "back", "crest_row": 1})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "gi_royal", inflate=-0.2)
    for k, (x, y) in enumerate(((-3.0, 22.4), (-2.3, 21.1), (-1.3, 20.0), (0.0, 19.4), (1.3, 20.0), (2.3, 21.1), (3.0, 22.4))):
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.3), (1, 1, 1), "gi_seal", inflate=0.12 if k == 3 else 0.02)
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "gi_white", inflate=0.45, tags={"base": 4.6})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "gi_royal", inflate=0.4)
    # 袴：青い袴（ひだ）と銀のすそ
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "gi_royal", inflate=0.8, tags={"pleats": True, "base": 3.0})
    pair(g, RL, LL, "hem", (-4.6, 2, -2.7), (5, 1, 5), "gi_silver", inflate=0.2)
    # 草鞋：近衛の氷の底と青い鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "gi_ice", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "gi_royal")
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "gi_royal", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "近衛氷の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "銀の飾り立てと、うしろに長く垂れる\n青い馬の毛の房の兜。\n雪の花の印の青い陣羽織と\n銀の房の肩章・かかとの拍車。"},
    "wizard": {"build": build_wizard, "title": "近衛氷の司書服（ウィザード）",
               "pieces": (("司書帽", "head", PREFIX + "_wizard_hat"), ("司書服", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "平たい青い帽子と、銀の帯の封蝋・\n一本の羽ペン。\n高い襟の青い上着とレースのタイ、\n腰から下がる名前の消えた頁。"},
    "healer": {"build": build_healer, "title": "近衛氷の侍女服（ヒーラー）",
               "pieces": (("侍女帽", "head", PREFIX + "_healer_hood"), ("侍女服", "chest", PREFIX + "_healer_robe"),
                          ("長裾", "legs", PREFIX + "_healer_legwear"), ("留め靴", "feet", PREFIX + "_healer_shoes")),
               "note": "レースの縁飾りの帽子と、\nうしろに長く垂れる二本の青いリボン。\n青い服と白い前掛け・ふくらんだ袖、\n白いレースのすそ。"},
    "archer": {"build": build_archer, "title": "近衛氷の狩り装束（アーチャー）",
               "pieces": (("三角帽", "head", PREFIX + "_archer_cap"), ("狩り上着", "chest", PREFIX + "_archer_jerkin"),
                          ("狩り脚衣", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "前がとがった青い三角帽と、\n封蝋の花形の飾り。\n黒い上着と首輪のたすき・\n腰の氷の角笛・白い乗馬の脚衣。"},
    "rogue": {"build": build_rogue, "title": "近衛氷の騎兵服（ローグ）",
              "pieces": (("仮面頭巾", "head", PREFIX + "_rogue_mask"), ("騎兵服", "chest", PREFIX + "_rogue_garb"),
                         ("騎兵脚衣", "legs", PREFIX + "_rogue_leggings"), ("騎兵靴", "feet", PREFIX + "_rogue_tabi")),
              "note": "黒い頭巾と、はしがはね上がった\n銀の仮面・額の封蝋。\n胸に銀の飾り紐の青い上着と、\n左の肩にかけた毛皮のふちの上着。"},
    "monk": {"build": build_monk, "title": "近衛氷の道着（モンク）",
             "pieces": (("蹄鉄鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額に上を向いた氷の蹄鉄の鉢巻。\n白い道着と背の雪の花の印、\n封蝋の珠の数珠。\n銀のすその青い袴。"},
}


# ================================================================ 武器（持ち方と大きさは流紋・霜銀と同じ）

def build_sword():
    """近衛の氷の細い剣。手を包む銀の籠の鍔（杯と、柄頭までの弓形の守り）・刃のまん中の青い溝・封蝋の柄頭。"""
    m = JavaModel(PREFIX + "_sword", 64, 64)
    m.box("pommel", (7.3, -3.0, 7.3), (8.7, -1.6, 8.7), "gi_seal")
    m.box("grip", (7.45, -1.6, 7.45), (8.55, 3.4, 8.55), "gi_royal", tags={"wrap": True})
    m.box("cup", (6.2, 3.4, 6.2), (9.8, 4.6, 9.8), "gi_silver")
    m.box("cup_low", (6.6, 2.6, 6.6), (9.4, 3.4, 9.4), "gi_silver", tags={"base": 3.6})
    m.box("quillon", (5.0, 4.0, 7.6), (11.0, 4.6, 8.4), "gi_silver")
    m.box("knuckle", (9.9, -2.4, 7.6), (10.5, 3.4, 8.4), "gi_silver")
    m.box("knuckle_low", (8.7, -2.8, 7.6), (10.5, -2.2, 8.4), "gi_silver")
    m.box("blade", (7.0, 4.6, 7.65), (9.0, 20.0, 8.35), "gi_ice", tags={"base": 4.2})
    m.box("fuller", (7.75, 5.5, 7.55), (8.25, 17.5, 8.45), "gi_royal", tags={"base": 4.0})
    m.box("tip_0", (7.3, 20.0, 7.7), (8.7, 21.5, 8.3), "gi_ice", tags={"base": 4.4})
    m.box("tip_1", (7.7, 21.5, 7.8), (8.3, 22.75, 8.2), "gi_ice", tags={"base": 4.8})
    return m


def build_greatsword():
    """長い両手剣。巻いた鍔（左は上へ、右は下へ）と青い房・刃の根もとの青い巻き（受けの小さな角）・青い溝・封蝋の柄頭。"""
    m = JavaModel(PREFIX + "_greatsword", 64, 64)
    m.box("pommel", (6.9, -5.5, 6.9), (9.1, -3.0, 9.1), "gi_seal")
    m.box("grip", (7.4, -3.0, 7.4), (8.6, 7.0, 8.6), "gi_dark", tags={"wrap": True})
    m.box("guard", (3.6, 7.0, 7.3), (12.4, 8.4, 8.7), "gi_silver")
    m.box("curl_l", (3.0, 7.6, 7.4), (4.0, 9.8, 8.6), "gi_silver")
    m.box("curl_r", (12.0, 5.6, 7.4), (13.0, 7.8, 8.6), "gi_silver")
    m.box("tassel", (12.1, 3.0, 7.6), (12.9, 5.6, 8.4), "gi_royal", tags={"hair": True})
    m.box("ricasso", (7.1, 8.4, 7.4), (8.9, 11.5, 8.6), "gi_royal", tags={"wrap": True})
    m.box("lug_l", (5.6, 11.5, 7.5), (7.0, 12.3, 8.5), "gi_silver")
    m.box("lug_r", (9.0, 11.5, 7.5), (10.4, 12.3, 8.5), "gi_silver")
    m.box("blade", (5.9, 11.5, 7.35), (10.1, 27.5, 8.65), "gi_ice", tags={"base": 4.2})
    m.box("fuller", (7.6, 12.5, 7.2), (8.4, 25.0, 8.8), "gi_royal", tags={"base": 4.0})
    m.box("tip_0", (6.5, 27.5, 7.45), (9.5, 29.0, 8.55), "gi_ice", tags={"base": 4.4})
    m.box("tip_1", (7.3, 29.0, 7.55), (8.7, 30.25, 8.45), "gi_ice", tags={"base": 4.7})
    m.box("tip_2", (7.75, 30.25, 7.75), (8.25, 31.0, 8.25), "gi_ice", tags={"base": 5.0})
    return m


def build_staff():
    """大きな羽ペンの形の杖：上は白い羽（左に広く、右に細い。先は少し曲がる）、青いリボンと握り、下は銀のペン先と青いインク。"""
    m = JavaModel(PREFIX + "_staff", 64, 64)
    m.box("nib_tip", (7.8, -8.5, 7.8), (8.2, -7.5, 8.2), "gi_seal")
    m.box("nib", (7.5, -7.5, 7.6), (8.5, -4.5, 8.4), "gi_silver")
    m.box("nib_collar", (7.3, -4.5, 7.3), (8.7, -3.8, 8.7), "gi_silver", tags={"base": 3.6})
    m.box("shaft", (7.6, -3.8, 7.6), (8.4, 26.0, 8.4), "gi_page", tags={"base": 4.8})
    m.box("grip", (7.3, 0, 7.3), (8.7, 6, 8.7), "gi_royal", tags={"wrap": True})
    m.box("ribbon", (7.25, 7.0, 7.25), (8.75, 8.0, 8.75), "gi_royal")
    for k, (y0, y1, w) in enumerate(((8, 11, 1.4), (11, 15, 2.6), (15, 20, 3.4), (20, 24, 3.2), (24, 27, 2.4))):
        m.box(f"vane_l{k}", (7.6 - w, y0, 7.75), (7.6, y1, 8.25), "gi_white", tags={"vane": True})
        m.box(f"vane_r{k}", (8.4, y0 + 0.5, 7.75), (8.4 + w * 0.55, y1, 8.25), "gi_white", tags={"vane": True})
    m.box("tip", (6.2, 26.5, 7.8), (7.8, 29.5, 8.2), "gi_white", rot=((7.6, 26.5, 8.0), "z", 22.5), tags={"vane": True})
    return m


def build_bell_staff():
    """銀の柄の上に、銀の輪（八角）。輪の中に雪の花の印（氷と封蝋）、輪の下の両わきから小さな銀の鈴と青いリボン。"""
    m = JavaModel(PREFIX + "_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "gi_silver")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 20.2, 8.4), "gi_silver", tags={"base": 3.8})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "gi_white", tags={"wrap": True})
    m.box("collar", (7.3, 19.4, 7.3), (8.7, 20.2, 8.7), "gi_seal")
    # 輪（八角）：上と下と左右の棒と、ななめの4本
    m.box("ring_bottom", (6.6, 20.0, 7.6), (9.4, 20.7, 8.4), "gi_silver")
    m.box("ring_top", (6.6, 26.3, 7.6), (9.4, 27.0, 8.4), "gi_silver")
    m.box("ring_left", (4.4, 22.1, 7.6), (5.1, 24.9, 8.4), "gi_silver")
    m.box("ring_right", (10.9, 22.1, 7.6), (11.6, 24.9, 8.4), "gi_silver")
    for k, (cx, cy, ang) in enumerate(((5.6, 25.8, -45.0), (10.4, 25.8, 45.0), (5.6, 21.2, 45.0), (10.4, 21.2, -45.0))):
        m.box(f"ring_d{k}", (cx - 0.35, cy - 1.0, 7.6), (cx + 0.35, cy + 1.0, 8.4), "gi_silver", rot=((cx, cy, 8.0), "z", ang))
    # 雪の花の印
    m.box("crest_v", (7.65, 21.0, 7.65), (8.35, 26.0, 8.35), "gi_ice", tags={"base": 4.6})
    m.box("crest_h", (5.4, 23.15, 7.65), (10.6, 23.85, 8.35), "gi_ice", tags={"base": 4.6})
    for k, (x, y) in enumerate(((6.3, 22.0), (9.1, 22.0), (6.3, 24.4), (9.1, 24.4))):
        m.box(f"crest_d{k}", (x, y, 7.7), (x + 0.6, y + 0.6, 8.3), "gi_ice", tags={"base": 5.0})
    m.box("crest_core", (7.4, 22.9, 7.4), (8.6, 24.1, 8.6), "gi_seal")
    # 鈴：輪の下の両わき
    for k, x in enumerate((4.8, 11.2)):
        m.box(f"hanger_{k}", (x - 0.2, 19.0, 7.8), (x + 0.2, 21.4, 8.2), "gi_silver")
        m.box(f"bell_{k}", (x - 0.8, 17.4, 7.2), (x + 0.8, 19.0, 8.8), "gi_silver", tags={"base": 4.4})
        m.box(f"lip_{k}", (x - 1.1, 17.0, 6.9), (x + 1.1, 17.4, 9.1), "gi_silver", tags={"base": 3.6})
        m.box(f"tongue_{k}", (x - 0.25, 16.4, 7.75), (x + 0.25, 17.0, 8.25), "gi_seal")
        m.box(f"ribbon_{k}", (x - 0.5, 20.6, 7.5), (x + 0.5, 21.4, 8.5), "gi_royal")
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。青い漆の腕と銀の帯・両の弭は、青い首輪の猟犬の頭（氷）。
    握りに名前の消えた銀の名札、封蝋の矢置き。"""
    m = JavaModel(PREFIX + "_bow", 64, 64)
    m.box("grip", (7.0, 0, 7.2), (8.8, 5, 8.8), "gi_white", tags={"wrap": True})
    m.box("plate", (6.7, 1.2, 7.6), (7.0, 3.8, 8.4), "gi_silver")
    m.box("rest", (8.8, 2.0, 7.5), (9.4, 3.0, 8.5), "gi_seal")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.65, y0, 7.35), (x + 0.65, y1, 8.65), "gi_royal", tags={"base": 3.4})
        m.box(f"lower_{k}", (x - 0.65, -y1 + 5, 7.35), (x + 0.65, -y0 + 5, 8.65), "gi_royal", tags={"base": 3.4})
    for k, (y, x) in enumerate(((8.6, 8.0), (12.6, 8.6))):
        m.box(f"band_u{k}", (x - 0.8, y, 7.25), (x + 0.8, y + 0.6, 8.75), "gi_silver")
        m.box(f"band_l{k}", (x - 0.8, 5 - y - 0.6, 7.25), (x + 0.8, 5 - y, 8.75), "gi_silver")
    # 上の弭：青い首輪・氷の猟犬の頭（鼻は外の −x へ）・立った耳
    m.box("collar_top", (9.3, 18.4, 7.2), (11.5, 19.0, 8.8), "gi_royal", tags={"base": 3.8})
    m.box("head_top", (9.4, 19.0, 7.3), (11.4, 21.0, 8.7), "gi_ice", tags={"base": 4.3})
    m.box("snout_top", (7.8, 19.3, 7.55), (9.4, 20.5, 8.45), "gi_ice", tags={"base": 4.5})
    m.box("nose_top", (7.5, 19.9, 7.75), (7.8, 20.5, 8.25), "gi_dark")
    m.box("eye_top", (9.6, 20.2, 7.2), (10.0, 20.6, 8.8), "gi_dark")
    m.box("ear_top", (10.6, 21.0, 7.5), (11.4, 22.6, 8.5), "gi_ice", tags={"base": 3.6})
    # 下の弭：同じ形で下を向く
    m.box("collar_bottom", (9.3, -14.0, 7.2), (11.5, -13.4, 8.8), "gi_royal", tags={"base": 3.8})
    m.box("head_bottom", (9.4, -16.0, 7.3), (11.4, -14.0, 8.7), "gi_ice", tags={"base": 4.3})
    m.box("snout_bottom", (7.8, -15.5, 7.55), (9.4, -14.3, 8.45), "gi_ice", tags={"base": 4.5})
    m.box("nose_bottom", (7.5, -15.5, 7.75), (7.8, -14.9, 8.25), "gi_dark")
    m.box("eye_bottom", (9.6, -15.6, 7.2), (10.0, -15.2, 8.8), "gi_dark")
    m.box("ear_bottom", (11.4, -15.6, 7.5), (12.6, -14.8, 8.5), "gi_ice", tags={"base": 3.6})
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "gi_white", tags={"base": 5.0})
    return m


def build_daggers():
    """反りのある細い刃（根もとから22.5度・45度と前へ反る）と、手を守る銀の弓形の鍔・封蝋の柄頭。大きさは流紋の双短剣とほぼ同じ。"""
    m = JavaModel(PREFIX + "_daggers", 64, 64)
    m.box("pommel", (7.3, -2.6, 7.3), (8.7, -1.2, 8.7), "gi_seal")
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "gi_dark", tags={"wrap": True})
    m.box("guard", (6.4, 4.0, 7.4), (9.8, 4.8, 8.6), "gi_silver")
    m.box("knuckle", (9.2, -1.6, 7.6), (9.8, 4.0, 8.4), "gi_silver")
    m.box("knuckle_low", (8.3, -2.0, 7.6), (9.8, -1.4, 8.4), "gi_silver")
    m.box("blade_0", (7.0, 4.8, 7.7), (9.0, 10.5, 8.3), "gi_ice", tags={"base": 4.3})
    m.box("blade_1", (7.1, 10.0, 7.72), (8.9, 14.0, 8.28), "gi_ice", rot=((8.0, 10.0, 8.0), "z", -22.5), tags={"base": 4.4})
    m.box("blade_2", (8.83, 13.6, 7.75), (10.23, 16.7, 8.25), "gi_ice", rot=((9.53, 13.7, 8.0), "z", -45.0), tags={"base": 4.6})
    m.box("blade_3", (11.3, 15.7, 7.8), (12.0, 17.0, 8.2), "gi_ice", rot=((11.65, 15.8, 8.0), "z", -45.0), tags={"base": 5.0})
    m.box("back", (7.0, 5.5, 7.6), (7.5, 10.0, 8.4), "gi_royal")
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。青い袖口と銀のふち・白い手袋・銀の拳・甲の氷の蹄鉄（手首へ開く）と銀の釘。"""
    m = JavaModel(PREFIX + "_gauntlets", 64, 64)
    m.box("cuff", (5.3, 4.0, 5.3), (10.7, 6.0, 10.7), "gi_royal", tags={"base": 3.4})
    m.box("cuff_trim", (5.2, 5.8, 5.2), (10.8, 6.3, 10.8), "gi_silver")
    m.box("mitt", (5.6, 6.0, 5.6), (10.4, 10.4, 10.4), "gi_white", tags={"base": 4.6})
    m.box("thumb", (10.4, 7.0, 6.4), (11.3, 9.4, 8.4), "gi_white")
    m.box("knuckles", (5.35, 9.6, 5.35), (10.65, 11.0, 10.65), "gi_silver", tags={"base": 4.0})
    m.box("shoe_top", (6.2, 8.8, 5.0), (9.8, 9.6, 5.6), "gi_ice", tags={"base": 4.4})
    m.box("shoe_l", (6.2, 6.4, 5.0), (7.0, 8.8, 5.6), "gi_ice", tags={"base": 4.4})
    m.box("shoe_r", (9.0, 6.4, 5.0), (9.8, 8.8, 5.6), "gi_ice", tags={"base": 4.4})
    for k, (x, y) in enumerate(((6.4, 7.4), (9.2, 7.4), (7.4, 9.0), (8.4, 9.0))):
        m.box(f"nail_{k}", (x, y, 4.85), (x + 0.4, y + 0.4, 5.0), "gi_silver")
    return m


def build_shield():
    """騎兵の盾：上は平らで、右上に槍をかける切りこみ・下へいくほど細くとがる。表は王家の青と白の四つ割り（左上と右下が青）と、
    まん中の銀の雪の花の印。ふちは銀。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    m.box("top_l", (-6.0, 5.5, 1.0), (2.0, 7.5, 2.75), "gi_white")
    m.box("top_r", (4.5, 5.5, 1.0), (6.0, 7.5, 2.75), "gi_white")
    m.box("top_mid", (-6.0, 4.5, 1.0), (6.0, 5.5, 2.75), "gi_white")
    rows = ((0.5, 4.5, 6.0), (-2.5, 0.5, 5.5), (-4.5, -2.5, 4.5), (-6.0, -4.5, 3.0), (-7.5, -6.0, 1.5))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "gi_white")
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "gi_silver")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "gi_silver")
    m.box("rim_l_top", (-6.5, 4.5, 0.9), (-6.0, 7.5, 2.9), "gi_silver")
    m.box("rim_r_top", (6.0, 4.5, 0.9), (6.5, 7.5, 2.9), "gi_silver")
    m.box("rim_top_l", (-6.5, 7.5, 0.9), (2.0, 8.0, 2.9), "gi_silver")
    m.box("rim_top_r", (4.5, 7.5, 0.9), (6.5, 8.0, 2.9), "gi_silver")
    m.box("rim_notch", (2.0, 5.0, 0.9), (4.5, 5.5, 2.9), "gi_silver")
    m.box("rim_notch_l", (1.5, 5.0, 0.9), (2.0, 8.0, 2.9), "gi_silver")
    m.box("rim_notch_r", (4.5, 5.0, 0.9), (5.0, 8.0, 2.9), "gi_silver")
    m.box("rim_bottom", (-1.5, -8.0, 0.9), (1.5, -7.5, 2.9), "gi_silver")
    # 四つ割り：左上と右下を王家の青に
    m.box("q_tl", (-5.6, 0.9, 2.7), (-0.5, 7.1, 3.0), "gi_royal", tags={"base": 3.4})
    for k, (y0, y1, half) in enumerate(rows[:4]):
        lo = 0.5
        hi = half - 0.4
        top = min(y1, 0.1)
        if top > y0 and hi > lo:
            m.box(f"q_br_{k}", (lo, y0 + 0.3, 2.7), (hi, top, 3.0), "gi_royal", tags={"base": 3.4})
    # 雪の花の印（銀）：十字と、ななめの小さな枝と、まん中の封蝋
    m.box("crest_v", (-0.5, -1.7, 2.9), (0.5, 3.0, 3.3), "gi_silver", tags={"base": 4.6})
    m.box("crest_h", (-2.2, 0.15, 2.9), (2.2, 1.15, 3.3), "gi_silver", tags={"base": 4.6})
    for k, (x, y) in enumerate(((-1.6, -1.2), (1.0, -1.2), (-1.6, 1.9), (1.0, 1.9))):
        m.box(f"crest_d{k}", (x, y, 2.9), (x + 0.6, y + 0.6, 3.25), "gi_silver", tags={"base": 5.0})
    m.box("crest_core", (-0.6, 0.05, 3.1), (0.6, 1.25, 3.45), "gi_seal")
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "gi_dark")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "gi_dark")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "gi_royal", tags={"wrap": True})
    return m


WEAPONS = (
    (build_sword, "sword", lambda: weapon_display("sword"), "近衛氷の剣（ナイト）",
     "近衛の氷の細い刃と青い溝\n手を包む銀の籠の鍔・封蝋の柄頭"),
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "近衛氷の大剣（ナイト）",
     "長い刃と、根もとの青い巻きと受けの角\n巻いた鍔と青い房・封蝋の柄頭"),
    (build_staff, "staff", lambda: weapon_display("staff"), "近衛氷の杖（ウィザード）",
     "大きな羽ペンの形\n白い羽・青いリボン・銀のペン先と青いインク"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "近衛氷の鈴杖（ヒーラー）",
     "銀の八角の輪と、中の雪の花の印\n輪の下の両わきの鈴と青いリボン"),
    (build_bow, "bow", lambda: phase6_display("bow"), "近衛氷の弓（アーチャー）",
     "青い漆の腕と銀の帯\n両の弭の、青い首輪の猟犬の頭・握りの名札"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "近衛氷の双短剣（ローグ）",
     "前へ反る細い刃\n手を守る銀の弓形の鍔・封蝋の柄頭"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "近衛氷の籠手（モンク）",
     "白い手袋と銀の拳・青い袖口\n甲の氷の蹄鉄と銀の釘（両手にはめる）"),
)
SHIELD = (build_shield, PREFIX + "_shield", "近衛氷の盾（ナイト）", "槍をかける切りこみのある騎兵の盾\n青と白の四つ割り・銀の雪の花の印")


def palette():
    return [
        ("近衛の氷・銀", [RAMPS["gi_ice"][i] for i in (2, 4, 6)] + [RAMPS["gi_silver"][i] for i in (2, 4, 6)]),
        ("王家の青・封蝋・夜の黒", [RAMPS["gi_royal"][2], RAMPS["gi_royal"][4], RAMPS["gi_seal"][3], RAMPS["gi_seal"][5],
                            RAMPS["gi_dark"][2], RAMPS["gi_dark"][4]]),
        ("白い布・レース・頁", [RAMPS["gi_white"][3], RAMPS["gi_white"][5], RAMPS["gi_fur"][4], RAMPS["gi_page"][3],
                         RAMPS["gi_page"][5], RAMPS["gi_white"][6]]),
    ]


def main():
    import guard_ice_icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_guard_ice"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    title = "近衛氷シリーズ（9階の工房の装備）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵"
    fga.run_armor(repo, out, SETS, GuardArmorPainter, PREFIX, title, "コモン", 36, guard_ice_icons.icon, palette=palette(),
                  preview_only=preview_only)
    if preview_only:
        return
    fga.save_item_icons(repo, guard_ice_icons.ARMOR_NAMES, guard_ice_icons.icon)
    fga.run_weapons(repo, out, WEAPONS, SHIELD, GuardWeaponPainter, guard_ice_icons.icon, CREDIT,
                    os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png"), "近衛氷シリーズの武器と盾（9階）",
                    "コモン（工房で作る）・Lv36｜11月30日【補完】：近衛の氷・王家の青と白と銀・雪の花の印・封蝋・頁・レース・蹄鉄",
                    "コモン（工房で作る）・Lv36", palette=palette())


if __name__ == "__main__":
    main()
