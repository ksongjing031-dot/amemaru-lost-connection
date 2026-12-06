"""静氷シリーズ（8階「沈黙の湖」の職業ごとの装備。コモン）の見た目：6職業の防具（GeckoLib）と武器7・盾（11月30日【補完】）。

  python3 tools/artgen/make_silent_ice_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で足した8階のシリーズ。
シリーズの印（沈黙の湖から）：音を吸う、つやのない**静氷**（灰青のやわらかなむらと霜の粒）・無音の大魚の白い**鱗**（半分ずつ
ずれて重なる）・青い**声石**・**凍て鶴の羽**（白に黒い先）と淡い水色の冠・**霧の糸**の布（すそへいくほど淡い）・湖の底の色の布・
**湖の真珠**。そして「沈黙」：口もとをおおう覆い（口当て・霧のヴェール・鱗の覆面・顔ごとおおう編笠）。
7階の氷角シリーズ（角と翼・鏡の映り込み）・6階の霜銀シリーズ（雪の結晶と毛皮）とは、形（口の覆い・鶴の冠羽・鱗の段・編笠）と
材質（つやのない氷と鱗）で分ける。8階の祈願の静湖の真珠杖（波紋の環）とは、波紋の形を使わないことで分ける：
  ナイト    ＝口もとを静氷の板でおおった兜と、頭の上からうしろへ流れる鶴の冠羽・三段の鱗の肩当て・胸の鱗と声石
  ウィザード＝高く尖った霧の糸の頭巾と、口もとの霧のヴェール・額の声石の輪・すそへ淡くなる長衣と鱗の肩掛け
  ヒーラー  ＝白い頭巾の上の淡い水色の鶴の冠と両わきの羽・黒い先の鶴の羽の肩掛け・真珠の首飾り
  アーチャー＝鱗を重ねた平たい笠と、わきの長い鶴の羽・霧の糸の胴着と鱗の胸当て・鶴の矢羽根の矢筒
  ローグ    ＝湖の底の色の頭巾と、頭の上の透けた背びれ・口もとの鱗の覆面・鱗のたすき・腰のひれ
  モンク    ＝頭をすっぽりおおう凍った葦の深編笠（前に細い窓）・霧の色の道着と湖の底の色の袈裟・真珠の数珠
武器：剣（八角の鍔と声石）・大剣（鱗のふちと鶴の房）・杖（静氷の灯籠と声石）・鈴杖（鶴の首の形と真珠の鈴）・弓（鶴の翼）・
双短剣（透けた背びれ）・籠手（鱗と声石）・盾（大魚の鱗の形）。
仕様書：docs/gear/silent_ice.md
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

CREDIT = "AMEMARU: 静氷シリーズ（11月30日。tools/artgen/make_silent_ice_gear.py で生成）"
PREFIX = "silent_ice"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "si_ice": ramp("#566676", "#6C7C8E", "#8494A6", "#9EAEBE", "#B8C6D2", "#D0DBE4", "#E6EDF2"),
    "si_scale": ramp("#7E8290", "#9A9EAC", "#B6BAC6", "#CFD3DC", "#E3E6EC", "#F1F3F6", "#FFFFFF"),
    "si_voice": ramp("#14205A", "#1C2C78", "#263C96", "#3450B0", "#4866C6", "#6484D8", "#8CA8E8"),
    "si_crane": ramp("#8A929C", "#A4ACB6", "#BEC6CE", "#D4DAE0", "#E6EAEE", "#F2F5F7", "#FFFFFF"),
    "si_ink": ramp("#08090C", "#101218", "#181B22", "#22262E", "#2E333C", "#3C424C", "#4C535E"),
    "si_mist": ramp("#4E4C5E", "#646276", "#7C7A90", "#9593A8", "#AEADBF", "#C8C7D5", "#E0E0EA"),
    "si_deep": ramp("#0E1A2A", "#142438", "#1C3048", "#263E5A", "#324E6E", "#406084", "#52749A"),
    "si_reed": ramp("#5E5848", "#77705E", "#918A76", "#ABA48E", "#C3BDA8", "#D9D4C2", "#ECE9DC"),
    "si_pearl": ramp("#9C98A0", "#B8B4BC", "#D2CED6", "#E6E2EA", "#F4F0F6", "#FBF8FC", "#FFFFFF"),
    "si_crown": ramp("#5A8CA8", "#70A4C0", "#8ABCD4", "#A6D2E4", "#C4E4F0", "#E0F2FA", "#FFFFFF"),
    "si_fin": ramp("#3E5C78", "#527494", "#6A8EAE", "#86A8C6", "#A4C2DA", "#C2DAEA", "#E0F0FA"),
    "si_beak": ramp("#3A4022", "#50582E", "#68723C", "#828E4C", "#9EAA62", "#BAC47E", "#D6DEA0"),
})
PEARL_SHEEN = [hexc(h) for h in ("#F8E8F0", "#E8F4EE", "#FFFFFF")]
# 大魚の鱗：4×3の升に1つ。段ごとに2つずらす（行＝縦の位置、列＝横の位置。上のふちが明るく、下のふちが暗い弧）
SCALE_CELL = ((-0.2, 0.8, 0.6, -0.2), (-0.7, 0.3, 0.2, -0.7), (-0.3, -0.9, -0.9, -0.3))


class SilentPaint:
    def paint_si_ice(self, c):
        """静氷：音を吸う、つやのない氷。灰青のやわらかなむらと、ときどき白い霜の粒。"""
        tags = c.el.tags
        tone = tags.get("base", 3.9) + (self.tex(c, 481) - 0.5) * 0.25 + (self.blob(c, 2.0, 482) - 0.5) * 0.45
        tone += self.bevel(c, up=1.0, down=0.9)
        if self.tex(c, 483) < 0.06:
            tone += 1.0
        return pick(RAMPS["si_ice"], tone)

    def scale_tone(self, c):
        if c.face.d in ("up", "down"):
            return 0.0
        row = c.j // 3
        lx = (c.i + (row % 2) * 2) % 4
        return SCALE_CELL[c.j % 3][lx]

    def paint_si_scale(self, c):
        """大魚の鱗：半分ずつずれて重なる白い鱗。"""
        tone = c.el.tags.get("base", 4.3) + self.scale_tone(c) + self.bevel(c, up=0.9, down=0.8)
        return pick(RAMPS["si_scale"], tone)

    def paint_si_voice(self, c):
        """声石：深い青の石（コモンなので光らない）。大きな面は左上に白いつや。"""
        tone = c.el.tags.get("base", 3.6) + self.bevel(c, up=1.2, down=1.0)
        if c.W > 1 and c.H > 1 and c.i == 0 and c.j == 0:
            tone += 2.2
        return pick(RAMPS["si_voice"], tone)

    def paint_si_crane(self, c):
        """凍て鶴の羽：白い羽の重なり。tags tips で下の段を黒い風切りに、notch で先を1点おきに欠く。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        d = c.edge_dist()
        if tags.get("notch") and side and d["bottom"] == 0 and c.i % 2 == 1:
            return None
        tips = tags.get("tips", 0)
        if tips and side and d["bottom"] < tips:
            tone = 3.0 + (self.tex(c, 484) - 0.5) * 0.4 + self.bevel(c, up=0.8, down=0.6)
            return pick(RAMPS["si_ink"], tone)
        tone = tags.get("base", 4.6) + (self.tex(c, 485) - 0.5) * 0.3 + self.bevel(c, up=0.8, down=0.9)
        if side and c.i % 2 == 1:
            tone -= 0.35
        return pick(RAMPS["si_crane"], tone)

    def paint_si_ink(self, c):
        tone = c.el.tags.get("base", 3.0) + (self.tex(c, 486) - 0.5) * 0.3 + self.bevel(c, up=0.9, down=0.6)
        return pick(RAMPS["si_ink"], tone)

    def paint_si_mist(self, c):
        """霧の糸の布：灰色がかった藤色。tags fade で、すそへいくほど淡く（霧のように）。notch で、すそを1点おきに欠く。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        d = c.edge_dist()
        if tags.get("notch") and side and d["bottom"] == 0 and c.i % 2 == 1:
            return None
        tone = tags.get("base", 3.6) + (self.tex(c, 487) - 0.5) * 0.3 + (self.blob(c, 2.0, 488) - 0.5) * 0.3
        tone += 0.2 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8)
        if tags.get("fade") and side and c.H > 2:
            tone += tags["fade"] * c.j / (c.H - 1)
        trim = tags.get("trim")
        if trim and side and d["bottom"] == 0 and not tags.get("notch"):
            return pick(RAMPS[trim], 4.2 + (self.tex(c, 489) - 0.5) * 0.4)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                return pick(RAMPS[lapel], 2.6)
        return pick(RAMPS["si_mist"], tone)

    def paint_si_deep(self, c):
        return self.cloth(c, "si_deep", 3.2)

    def paint_si_reed(self, c):
        """凍った葦の編み目：2×2ごとに、横の葦と縦の葦がかわるがわる。ところどころ霜。"""
        tone = c.el.tags.get("base", 3.9) + (self.tex(c, 490) - 0.5) * 0.25 + self.bevel(c, up=0.8, down=0.9)
        if (c.i // 2 + c.j // 2) % 2 == 0:
            tone += 0.5 if c.j % 2 == 0 else -0.5
        else:
            tone += 0.5 if c.i % 2 == 0 else -0.5
        if self.tex(c, 491) < 0.05:
            tone += 1.0
        return pick(RAMPS["si_reed"], tone)

    def paint_si_pearl(self, c):
        """湖の真珠：上はまっ白、下は灰、横は淡い桃色と緑のつや。"""
        if c.face.d == "up":
            return (255, 255, 255)
        if c.face.d == "down":
            return pick(RAMPS["si_pearl"], 2.4)
        if c.W > 1 and c.H > 1:
            if (c.i + c.j) % 3 == 0:
                return PEARL_SHEEN[(c.i + self.eid(c)) % 2]
            return pick(RAMPS["si_pearl"], 4.4 + self.bevel(c, up=1.0, down=1.0))
        return PEARL_SHEEN[int(self.tex(c, 493) * 3) % 3]

    def paint_si_crown(self, c):
        """凍て鶴の冠：淡い水色。上のふちほど白い。"""
        tone = 4.0 + self.bevel(c, up=1.2, down=0.9) + (self.tex(c, 492) - 0.5) * 0.3
        if c.face.d not in ("up", "down") and c.edge_dist()["top"] == 0:
            tone += 0.8
        return pick(RAMPS["si_crown"], tone)

    def paint_si_fin(self, c):
        """無音の大魚のひれ：淡い青の透けた膜に、明るい筋。"""
        tone = 3.8 + self.bevel(c, up=0.9, down=0.7)
        side = c.face.d not in ("up", "down")
        if side and c.i % 2 == 0:
            tone += 0.9
        if side and c.edge_dist()["top"] == 0:
            tone += 0.6
        return pick(RAMPS["si_fin"], tone)

    def paint_si_beak(self, c):
        tone = 3.8 + self.bevel(c, up=1.0, down=1.0)
        return pick(RAMPS["si_beak"], tone)


class SilentArmorPainter(SilentPaint, RyumonPaint, ArmorPainter):
    pass


class SilentWeaponPainter(SilentPaint, RyumonPaint, Painter):
    pass


def hood(g, mat, tags=None):
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


def plume(g, bone, name, origin, length, angle, pivot, tip=2):
    """凍て鶴の冠羽：白い羽（長さ length）と、その先の黒い風切り（tip）。x のまわりに傾ける（正の角度で、うしろの先が上がる）。"""
    x, y, z = origin
    g.cube(bone, name, (x, y, z), (1, 1, length), "si_crane", rot=(angle, 0, 0), pivot=pivot)
    g.cube(bone, name + "_tip", (x, y, z + length - 0.2), (1, 1, tip), "si_ink", rot=(angle, 0, 0), pivot=pivot, inflate=-0.05)


# ================================================================ ナイト

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：つやのない静氷のまるい兜・細い目の隙間・口もとをおおう、穴のない静氷の板（沈黙）・鱗の頬当て・
    #     頭の上の淡い水色の冠と、そこからうしろへ流れる二本の鶴の冠羽（黒い先）
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "si_ice", inflate=1.0)
    g.cube(H, "slit", (-3, 28, -5.15), (6, 1, 1), "si_deep", tags={"base": 0.6})
    g.cube(H, "muzzle", (-3.5, 24.0, -5.6), (7, 3, 1), "si_ice", tags={"base": 4.6})
    g.cube(H, "muzzle_ridge", (-0.5, 24.0, -5.9), (1, 3, 1), "si_scale", inflate=-0.1)
    pair(g, H, H, "cheek", (-5.4, 24.2, -4.4), (1, 4, 5), "si_scale")
    g.cube(H, "crown", (-1.5, 33, -2.5), (3, 1, 3), "si_crown")
    plume(g, H, "plume_a", (-0.5, 33.5, -1.5), 7, 60, (0, 34.0, -1.5), tip=3)
    plume(g, H, "plume_b", (-0.5, 33.3, -0.5), 7, 38, (0, 33.8, -0.5), tip=3)
    # 胴：静氷の胴・胸の白い鱗と声石・三段の鱗の肩当て・湖の底の色の帯・鱗の草摺
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "si_ice", inflate=1.0)
    g.cube(B, "scales", (-3.5, 13.5, -3.3), (7, 8, 1), "si_scale")
    g.cube(B, "voice", (-1, 18.5, -3.7), (2, 2, 1), "si_voice", inflate=0.05)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "si_deep", inflate=-0.2)
    g.cube(B, "tasset", (-4.5, 7, -3.4), (9, 4, 1), "si_scale")
    g.cube(B, "tasset_back", (-4.5, 7, 2.4), (9, 4, 1), "si_scale")
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "si_ice", inflate=0.6)
    for k in range(3):
        pair(g, RA, LA, f"pauldron_{k}", (-9.0 - 0.6 * k, 21.4 - 1.7 * k, -3.0), (5, 2, 6), "si_scale",
             rot=(0, 0, -22.5), pivot=(-5, 24, 0), inflate=0.12 * k)
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "si_scale")
    # 脚：静氷の腿と、膝の鱗
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "si_ice", inflate=0.6)
    pair(g, RL, LL, "knee", (-3.4, 4.5, -3.1), (3, 4, 1), "si_scale")
    # 足：静氷の鉄靴と、鱗の甲
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "si_ice", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 3, 1), "si_scale")
    return g


# ================================================================ ウィザード

def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 霧頭巾：霧の糸の高い頭巾（段を重ねて、うしろへ傾いた尖り）・口もとの霧のヴェール・額の声石の輪
    hood(g, "si_mist", tags={"base": 3.2})
    g.cube(H, "cone_0", (-4, 33, -4), (8, 2, 8), "si_mist", tags={"base": 3.2})
    g.cube(H, "cone_1", (-3, 35, -2.5), (6, 2, 6), "si_mist", rot=(-12, 0, 0), pivot=(0, 35, 0), tags={"base": 3.4})
    g.cube(H, "cone_2", (-2, 37, -0.5), (4, 2, 4), "si_mist", rot=(-24, 0, 0), pivot=(0, 36, 0), tags={"base": 3.6})
    g.cube(H, "cone_tip", (-1, 38.5, 1.8), (2, 2, 2), "si_mist", rot=(-36, 0, 0), pivot=(0, 37, 0), tags={"base": 3.8})
    g.cube(H, "veil", (-4, 23.4, -5.4), (8, 4, 1), "si_mist", tags={"base": 4.2, "fade": 1.0, "notch": True})
    g.cube(H, "circlet", (-4.5, 29.5, -5.35), (9, 1, 1), "si_scale", tags={"base": 4.8})
    g.cube(H, "voice", (-0.5, 29.3, -5.7), (1, 1, 1), "si_voice", inflate=0.12)
    # 長衣：すそへいくほど淡い霧の糸・肩の大魚の鱗の肩掛け・胸の声石の留め具・湖の底の色の帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "si_mist", inflate=0.75, tags={"base": 2.8, "fade": 1.8})
    g.cube(B, "mantle", (-5, 20, -3), (10, 4, 6), "si_scale", inflate=0.2)
    g.cube(B, "clasp", (-1, 19.2, -3.6), (2, 2, 1), "si_voice", inflate=0.1)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "si_deep", inflate=0.12)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "si_mist", inflate=0.5, tags={"base": 3.0, "fade": 1.2})
    pair(g, RA, LA, "mantle_arm", (-9.2, 19.5, -3.2), (5, 4, 6), "si_scale", inflate=0.1, rot=(0, 0, -15), pivot=(-5, 23, 0))
    # 下衣：すそが霧のように淡くほどける（1点おきに欠ける）
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "si_mist", inflate=0.75, tags={"base": 3.2, "fade": 2.0})
    pair(g, RL, LL, "hem", (-4.4, 1, -3), (5, 2, 6), "si_mist", inflate=0.5, tags={"base": 4.4, "notch": True})
    # 布靴：霧の糸と静氷の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "si_mist", inflate=0.6, tags={"base": 2.8})
    pair(g, RB, LB, "clip", (-2.4, 1.5, -3.2), (1, 1, 1), "si_ice")
    return g


# ================================================================ ヒーラー

def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 鶴頭巾：白い頭巾・頭の上の淡い水色の鶴の冠・両わきに重なる羽（黒い先）
    hood(g, "si_crane", tags={"base": 4.8})
    g.cube(H, "crown", (-2.5, 32.6, -3.0), (5, 1, 5), "si_crown")
    g.cube(H, "crown_tuft", (-1.5, 33.4, -2.0), (3, 2, 3), "si_crown", rot=(-15, 0, 0), pivot=(0, 33.5, -0.5))
    g.cube(H, "crown_top", (-0.5, 35.0, -0.8), (1, 1, 2), "si_crown", rot=(30, 0, 0), pivot=(0, 35.0, -0.5))
    pair(g, H, H, "ear_wing", (-5.7, 23.5, -2.5), (1, 8, 5), "si_crane", rot=(0, 0, -11.25), pivot=(-5.2, 31.5, 0),
         tags={"tips": 3, "base": 4.2})
    # 白法衣：白い羽の法衣・肩から胸と背をおおう、黒い先の鶴の羽の肩掛け（腕は二段）・湖の真珠の首飾り・湖の底の色の帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "si_crane", inflate=0.75, tags={"base": 4.8})
    g.cube(B, "mantle", (-5, 17, -3), (10, 7, 6), "si_crane", inflate=0.3, tags={"tips": 2, "notch": True, "base": 4.4})
    pair(g, RA, LA, "shoulder", (-9.2, 17.5, -3.2), (5, 7, 6), "si_crane", inflate=0.1,
         tags={"tips": 2, "notch": True, "base": 4.4})
    for k, (x, y) in enumerate(((-2.5, 22.3), (-1.8, 21.2), (-0.9, 20.4), (0.0, 20.0), (0.9, 20.4), (1.8, 21.2), (2.5, 22.3))):
        g.cube(B, f"pearl_{k}", (x - 0.5, y - 0.5, -3.95), (1, 1, 1), "si_pearl", inflate=0.1 if k == 3 else -0.05)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "si_deep", inflate=0.12)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "si_crane", inflate=0.5, tags={"base": 4.6})
    # 白下衣：すそに黒い先の羽を重ねた長い下衣
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "si_crane", inflate=0.75, tags={"base": 4.8})
    pair(g, RL, LL, "hem", (-4.4, 1.5, -3), (5, 2, 6), "si_crane", inflate=0.5, tags={"tips": 1})
    # 白靴：白い布と湖の真珠の留め金
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "si_crane", inflate=0.6, tags={"base": 4.2})
    pair(g, RB, LB, "clasp", (-2.4, 1.5, -3.2), (1, 1, 1), "si_pearl")
    return g


# ================================================================ アーチャー

def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 鱗笠：大魚の鱗を重ねた平たい笠（3段）とてっぺんの声石・霧の糸の耳おおい・わきに一本の長い鶴の羽
    g.cube(H, "brim", (-6.5, 30.5, -6.5), (13, 1, 13), "si_scale", tags={"base": 4.0})
    g.cube(H, "mid", (-4.5, 31.5, -4.5), (9, 1, 9), "si_scale", tags={"base": 4.4})
    g.cube(H, "top", (-2.5, 32.5, -2.5), (5, 1, 5), "si_scale", tags={"base": 4.7})
    g.cube(H, "apex", (-0.5, 33.5, -0.5), (1, 1, 1), "si_voice", inflate=0.15)
    pair(g, H, H, "flap", (-5.1, 24, -2.5), (1, 6, 5), "si_mist", tags={"base": 3.4})
    g.cube(H, "band", (-4.6, 29.5, -4.6), (9, 1, 9), "si_deep", inflate=0.05)
    plume(g, H, "feather", (-6.6, 31.2, -2.0), 8, 15, (-6.1, 31.7, -2.0), tip=2)
    # 狩り胴着：霧の糸の胴着・胸の鱗の当て・湖の底の色の帯・背の矢筒と、鶴の矢羽根（白に黒い先）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "si_mist", inflate=0.6, tags={"base": 3.4})
    g.cube(B, "breast", (-3, 14, -3.1), (6, 7, 1), "si_scale")
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "si_deep")
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "si_deep", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "si_crane", inflate=-0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"tips": 1})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "si_mist", inflate=0.45, tags={"base": 3.4})
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "si_scale", inflate=0.1)
    # 狩り脚絆：霧の糸と、すねの鱗の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "si_mist", inflate=0.45, tags={"base": 3.2})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "si_scale")
    # 長靴：霧の糸の長靴と、鱗のふち
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "si_mist", inflate=0.7, tags={"base": 2.8})
    pair(g, RB, LB, "cuff", (-4.4, 4.5, -2.5), (5, 2, 5), "si_scale", inflate=0.25)
    return g


# ================================================================ ローグ

def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # ひれ頭巾：湖の底の色の頭巾・頭の上に前から後ろへ高くなる透けた背びれ・口もとの鱗の覆面
    hood(g, "si_deep", tags={"base": 2.8})
    g.cube(H, "fin_0", (-0.5, 33, -4.0), (1, 2, 3), "si_fin")
    g.cube(H, "fin_1", (-0.5, 33, -1.0), (1, 3, 3), "si_fin")
    g.cube(H, "fin_2", (-0.5, 33, 2.0), (1, 4, 3), "si_fin", rot=(-15, 0, 0), pivot=(0, 33, 2.0))
    g.cube(H, "mask", (-4, 24, -5.2), (8, 3, 1), "si_scale", tags={"base": 4.0})
    # 忍び装束：湖の底の色・ななめの鱗のたすき（前と後ろ）・腰の透けたひれ・鱗の手首
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "si_deep", inflate=0.6, tags={"base": 3.0})
    g.cube(B, "sash", (-6, 17.5, -3.2), (12, 2, 1), "si_scale", rot=(0, 0, 35), pivot=(0, 18.5, -2.7))
    g.cube(B, "sash_back", (-6, 17.5, 2.2), (12, 2, 1), "si_scale", rot=(0, 0, -35), pivot=(0, 18.5, 2.7))
    g.cube(B, "belt", (-5, 10.5, -3.4), (10, 1, 7), "si_ice", inflate=0.05, tags={"base": 3.2})
    pair(g, B, B, "hip_fin", (-5.0, 7.5, -1.5), (1, 3, 4), "si_fin", rot=(0, 0, -15), pivot=(-4.5, 10.5, 0.5))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "si_deep", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "wrist", (-8.5, 12, -2.5), (5, 2, 5), "si_scale", inflate=0.05)
    # 忍び脚絆：すねの鱗の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "si_deep", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "si_scale")
    # 足袋：湖の底の色と静氷の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "si_deep", inflate=0.6, tags={"toe_split": True, "base": 2.6})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "si_ice", inflate=0.05)
    return g


# ================================================================ モンク

def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 深編笠：凍った葦で編んだ、頭をすっぽりおおう深い笠（下のふちが少し広がり、上はすぼまる）・前の細い窓
    g.cube(H, "basket", (-5, 24, -5), (10, 9, 10), "si_reed")
    g.cube(H, "rim", (-5.5, 23, -5.5), (11, 1, 11), "si_reed", tags={"base": 3.4})
    g.cube(H, "top", (-4.5, 33, -4.5), (9, 1, 9), "si_reed", tags={"base": 4.2})
    g.cube(H, "crown", (-3, 34, -3), (6, 1, 6), "si_reed", tags={"base": 4.4})
    g.cube(H, "window", (-2.5, 28, -5.25), (5, 1, 1), "si_deep", tags={"base": 0.6})
    g.cube(H, "cord", (-5.2, 26, -5.2), (10, 1, 10), "si_deep", inflate=0.25)
    # 道着：霧の色（打ち合わせは湖の底の色）・ななめの袈裟（前と後ろ）・湖の底の色の帯・湖の真珠の数珠
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "si_mist", inflate=0.6, tags={"base": 4.2, "lapel": "si_deep"})
    g.cube(B, "kesa", (-6, 16.5, -3.25), (12, 3, 1), "si_deep", rot=(0, 0, -40), pivot=(0, 18, -2.75),
           tags={"trim": "si_ice"})
    g.cube(B, "kesa_back", (-6, 16.5, 2.25), (12, 3, 1), "si_deep", rot=(0, 0, 40), pivot=(0, 18, 2.75),
           tags={"trim": "si_ice"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "si_deep", inflate=-0.2)
    for k, (x, y) in enumerate(((-3.0, 22.4), (-2.3, 21.1), (-1.3, 20.0), (0.0, 19.4), (1.3, 20.0), (2.3, 21.1), (3.0, 22.4))):
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.45), (1, 1, 1), "si_pearl", inflate=0.12 if k == 3 else 0.02)
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "si_mist", inflate=0.45, tags={"base": 4.2})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "si_deep", inflate=0.4)
    # 袴：湖の底の色のひだと、静氷のすそ
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "si_deep", inflate=0.8, tags={"pleats": True, "base": 3.0})
    pair(g, RL, LL, "hem", (-4.6, 2, -2.7), (5, 1, 5), "si_ice", inflate=0.2)
    # 草鞋：静氷の底と霧の糸の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "si_ice", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "si_mist", tags={"base": 4.4})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "si_mist", inflate=-0.05, tags={"base": 4.0})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "静氷の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "口もとを静氷の板でおおった兜と、\n頭の上からうしろへ流れる鶴の冠羽。\n三段の鱗の肩当て、\n胸の白い鱗と声石。"},
    "wizard": {"build": build_wizard, "title": "静氷の法衣（ウィザード）",
               "pieces": (("霧頭巾", "head", PREFIX + "_wizard_hat"), ("長衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "うしろへ傾いて高く尖る霧の糸の頭巾と、\n口もとの霧のヴェール・額の声石の輪。\nすそへ淡くなる長衣と、\n肩の鱗の肩掛け。"},
    "healer": {"build": build_healer, "title": "静氷の白法衣（ヒーラー）",
               "pieces": (("鶴頭巾", "head", PREFIX + "_healer_hood"), ("白法衣", "chest", PREFIX + "_healer_robe"),
                          ("白下衣", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾の上の淡い水色の鶴の冠と、\n両わきに重なる黒い先の羽。\n肩から胸と背をおおう黒い先の羽の肩掛け、\n湖の真珠の首飾り。"},
    "archer": {"build": build_archer, "title": "静氷の狩り装束（アーチャー）",
               "pieces": (("鱗笠", "head", PREFIX + "_archer_cap"), ("狩り胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("狩り脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "鱗を重ねた平たい笠と、\nわきに一本の長い鶴の羽。\n霧の糸の胴着と鱗の胸当て、\n鶴の矢羽根の矢筒。"},
    "rogue": {"build": build_rogue, "title": "静氷の忍び装束（ローグ）",
              "pieces": (("ひれ頭巾", "head", PREFIX + "_rogue_mask"), ("忍び装束", "chest", PREFIX + "_rogue_garb"),
                         ("忍び脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "湖の底の色の頭巾と、\n頭の上の透けた背びれ・鱗の覆面。\nななめの鱗のたすき、\n腰の透けたひれ。"},
    "monk": {"build": build_monk, "title": "静氷の道着（モンク）",
             "pieces": (("深編笠", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "頭をすっぽりおおう\n凍った葦の深編笠（前に細い窓）。\n霧の色の道着と湖の底の色の袈裟、\n湖の真珠の数珠。"},
}


# ================================================================ 武器（持ち方と大きさは流紋・霜銀と同じ）

def octagon_guard(m, name, y0, y1, r, mat):
    """刃に直角な、八角の鍔（2つの箱を十字に重ねる）。"""
    m.box(name + "_a", (8 - r, y0, 8 - r * 0.6), (8 + r, y1, 8 + r * 0.6), mat)
    m.box(name + "_b", (8 - r * 0.6, y0, 8 - r), (8 + r * 0.6, y1, 8 + r), mat)


def build_sword():
    m = JavaModel(PREFIX + "_sword", 64, 64)
    m.box("pommel", (7.3, -3.0, 7.3), (8.7, -1.6, 8.7), "si_pearl")
    m.box("grip", (7.4, -1.6, 7.4), (8.6, 3.6, 8.6), "si_mist", tags={"wrap": True})
    octagon_guard(m, "guard", 3.6, 4.8, 2.2, "si_ice")
    m.box("voice", (7.45, 4.8, 7.35), (8.55, 6.0, 8.65), "si_voice")
    m.box("blade", (6.6, 4.8, 7.6), (9.4, 19.5, 8.4), "si_ice", tags={"base": 4.2})
    m.box("fuller", (7.6, 6.2, 7.5), (8.4, 17.5, 8.5), "si_scale", tags={"base": 4.0})
    m.box("tip_0", (7.0, 19.5, 7.7), (9.0, 20.75, 8.3), "si_ice", tags={"base": 4.2})
    m.box("tip_1", (7.45, 20.75, 7.75), (8.55, 21.75, 8.25), "si_ice", tags={"base": 4.6})
    m.box("tip_2", (7.8, 21.75, 7.8), (8.2, 22.5, 8.2), "si_scale")
    return m


def build_greatsword():
    m = JavaModel(PREFIX + "_greatsword", 64, 64)
    m.box("pommel", (6.9, -5.5, 6.9), (9.1, -3.0, 9.1), "si_pearl")
    m.box("tassel_cord", (8.9, -6.0, 7.8), (9.3, -4.0, 8.2), "si_deep")
    m.box("tassel", (8.6, -9.5, 7.5), (9.6, -6.0, 8.5), "si_crane", tags={"tips": 1})
    m.box("grip", (7.4, -3.0, 7.4), (8.6, 7.4, 8.6), "si_mist", tags={"wrap": True})
    octagon_guard(m, "guard", 7.4, 9.0, 3.2, "si_ice")
    m.box("voice", (7.3, 9.0, 7.1), (8.7, 10.6, 8.9), "si_voice")
    m.box("blade", (5.6, 9.0, 7.3), (10.4, 27.0, 8.7), "si_ice", tags={"base": 4.2})
    m.box("edge_l", (5.2, 10.5, 7.4), (6.0, 26.0, 8.6), "si_scale")
    m.box("edge_r", (10.0, 10.5, 7.4), (10.8, 26.0, 8.6), "si_scale")
    m.box("tip_0", (6.3, 27.0, 7.4), (9.7, 28.5, 8.6), "si_ice", tags={"base": 4.2})
    m.box("tip_1", (7.1, 28.5, 7.5), (8.9, 29.75, 8.5), "si_ice", tags={"base": 4.6})
    m.box("tip_2", (7.7, 29.75, 7.7), (8.3, 30.5, 8.3), "si_scale")
    return m


def build_staff():
    """先に静氷の小さな灯籠（台・四本の柱・屋根・真珠の宝珠）。中に声石、下に霧の糸が垂れる。"""
    m = JavaModel(PREFIX + "_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.5, 8.6), "si_ice")
    m.box("shaft", (7.6, -6.5, 7.6), (8.4, 20.0, 8.4), "si_deep", tags={"base": 3.6})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "si_mist", tags={"wrap": True})
    for k, y in enumerate((-5.0, 7.0, 16.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "si_ice")
    m.box("base", (6.2, 20.0, 6.2), (9.8, 20.8, 9.8), "si_ice")
    for k, (x, z) in enumerate(((6.2, 6.2), (9.2, 6.2), (6.2, 9.2), (9.2, 9.2))):
        m.box(f"post_{k}", (x, 20.8, z), (x + 0.6, 24.2, z + 0.6), "si_ice", tags={"base": 4.4})
    m.box("voice", (7.1, 21.2, 7.1), (8.9, 23.8, 8.9), "si_voice")
    m.box("roof_0", (5.8, 24.2, 5.8), (10.2, 25.0, 10.2), "si_ice")
    m.box("roof_1", (6.7, 25.0, 6.7), (9.3, 25.6, 9.3), "si_ice", tags={"base": 4.4})
    m.box("finial", (7.6, 25.6, 7.6), (8.4, 26.4, 8.4), "si_pearl")
    for k, (x, y0) in enumerate(((6.4, 17.6), (9.3, 18.2), (7.0, 18.8))):
        m.box(f"mist_{k}", (x, y0, 7.85), (x + 0.3, 20.0, 8.15), "si_mist", tags={"base": 4.8})
    return m


def build_bell_staff():
    """凍て鶴の首のように曲がった杖（白い首が「？」の形に曲がり、黒い帯・淡い水色の冠・黄緑のくちばし）。くちばしの先から真珠の鈴。"""
    m = JavaModel(PREFIX + "_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "si_ice")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 16.5, 8.4), "si_crane", tags={"base": 4.2})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "si_mist", tags={"wrap": True})
    m.box("ring", (7.3, 15.0, 7.3), (8.7, 15.7, 8.7), "si_ice")
    # 首：まっすぐの柄から、左へ22.5度・45度と曲がる
    m.box("neck_0", (7.55, 16.0, 7.55), (8.45, 20.6, 8.45), "si_crane", rot=((8.0, 16.0, 8.0), "z", 22.5))
    m.box("neck_1", (5.85, 20.0, 7.55), (6.75, 22.9, 8.45), "si_crane", rot=((6.3, 20.1, 8.0), "z", 45.0))
    m.box("band", (5.6, 19.4, 7.5), (7.0, 20.6, 8.5), "si_ink")
    # 頭：白い頭・淡い水色の冠・黒い目・左へ伸びる黄緑のくちばし
    m.box("head", (2.6, 21.0, 7.3), (5.4, 23.4, 8.7), "si_crane", tags={"base": 4.8})
    m.box("crown", (3.2, 23.4, 7.5), (5.0, 24.2, 8.5), "si_crown")
    m.box("eye", (3.2, 22.3, 7.2), (3.8, 22.9, 8.8), "si_ink")
    m.box("beak", (0.4, 21.4, 7.75), (2.6, 22.2, 8.25), "si_beak")
    # 鈴：くちばしの先から下がる、真珠の鈴
    m.box("hanger", (0.8, 19.4, 7.85), (1.2, 21.4, 8.15), "si_ice")
    m.box("bell_top", (0.4, 18.8, 7.6), (1.6, 19.4, 8.4), "si_pearl")
    m.box("bell", (-0.2, 16.8, 7.0), (2.2, 18.8, 9.0), "si_pearl")
    m.box("lip", (-0.5, 16.4, 6.7), (2.5, 16.8, 9.3), "si_ice")
    m.box("tongue", (0.75, 15.8, 7.75), (1.25, 16.4, 8.25), "si_voice")
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。白い腕の背に、外へ流れる鶴の羽。弭のあたりは黒い風切り。"""
    m = JavaModel(PREFIX + "_bow", 64, 64)
    m.box("grip", (7.0, 0, 7.2), (8.8, 5, 8.8), "si_mist", tags={"wrap": True})
    m.box("rest", (8.8, 2.0, 7.5), (9.4, 3.0, 8.5), "si_voice")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.65, y0, 7.35), (x + 0.65, y1, 8.65), "si_crane", tags={"base": 4.4})
        m.box(f"lower_{k}", (x - 0.65, -y1 + 5, 7.35), (x + 0.65, -y0 + 5, 8.65), "si_crane", tags={"base": 4.4})
        mat = "si_ink" if k == 3 else "si_crane"
        xb = x - 0.55
        for n, dy in enumerate((0.1, 1.6) if y1 - y0 > 3 else (0.1,)):
            m.box(f"feather_u{k}_{n}", (xb - 2.6, y0 + dy, 7.6), (xb, y0 + dy + 1.7, 8.4), mat,
                  rot=((xb, y0 + dy + 0.85, 8.0), "z", -22.5))
            m.box(f"feather_l{k}_{n}", (xb - 2.6, -y0 + 5 - dy - 1.7, 7.6), (xb, -y0 + 5 - dy, 8.4), mat,
                  rot=((xb, -y0 + 5 - dy - 0.85, 8.0), "z", 22.5))
    m.box("tip_top", (9.9, 19.0, 7.5), (11.1, 20.4, 8.5), "si_ink")
    m.box("tip_bottom", (9.9, -15.4, 7.5), (11.1, -14.0, 8.5), "si_ink")
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "si_mist", tags={"base": 5.0})
    return m


def build_daggers():
    """大きさは流紋の双短剣と同じ。静氷の細い刃の背（+x）に、無音の大魚の透けた背びれ。"""
    m = JavaModel(PREFIX + "_daggers", 64, 64)
    m.box("pommel", (7.3, -2.6, 7.3), (8.7, -1.2, 8.7), "si_pearl")
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "si_deep", tags={"wrap": True})
    m.box("guard", (6.6, 4.0, 7.3), (9.4, 4.8, 8.7), "si_scale")
    for k, (x0, y0, x1, y1, z) in enumerate(((6.9, 4.8, 9.1, 9.5, 0.32), (7.15, 9.5, 8.85, 13.0, 0.3),
                                             (7.4, 13.0, 8.6, 15.75, 0.26), (7.7, 15.75, 8.3, 17.75, 0.2))):
        m.box(f"blade_{k}", (x0, y0, 8 - z), (x1, y1, 8 + z), "si_ice", tags={"base": 4.3})
    m.box("tip", (7.85, 17.75, 7.85), (8.15, 18.5, 8.15), "si_scale")
    m.box("fin_0", (9.1, 5.2, 7.85), (10.3, 8.4, 8.15), "si_fin")
    m.box("fin_1", (8.85, 8.4, 7.85), (9.9, 11.6, 8.15), "si_fin")
    m.box("fin_2", (8.6, 11.6, 7.85), (9.4, 13.6, 8.15), "si_fin")
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。白い鱗の籠手・静氷の口と拳・甲の声石。"""
    m = JavaModel(PREFIX + "_gauntlets", 64, 64)
    m.box("cuff", (5.3, 4.0, 5.3), (10.7, 6.0, 10.7), "si_ice")
    m.box("mitt", (5.6, 6.0, 5.6), (10.4, 10.4, 10.4), "si_scale")
    m.box("thumb", (10.4, 7.0, 6.4), (11.3, 9.4, 8.4), "si_scale")
    m.box("knuckles", (5.35, 9.4, 5.35), (10.65, 11.0, 10.65), "si_ice", tags={"base": 4.3})
    m.box("back_plate", (6.4, 6.8, 5.1), (9.6, 9.0, 5.6), "si_ice")
    m.box("voice", (7.3, 7.2, 4.8), (8.7, 8.6, 5.1), "si_voice")
    return m


def build_shield():
    """大魚の鱗の形の盾（上がまっすぐで、下がまるい）。表は白い鱗、ふちは静氷、まん中に声石と、上の角に真珠。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((4.5, 7.5, 6.0), (0.0, 4.5, 6.0), (-3.0, 0.0, 5.5), (-5.0, -3.0, 4.5), (-6.5, -5.0, 3.0), (-7.5, -6.5, 1.5))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "si_scale")
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "si_ice")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "si_ice")
    m.box("rim_top", (-6.5, 7.5, 0.9), (6.5, 8.0, 2.9), "si_ice")
    m.box("rim_bottom", (-1.5, -8.0, 0.9), (1.5, -7.5, 2.9), "si_ice")
    m.box("boss", (-2.0, -1.0, 2.75), (2.0, 2.0, 3.1), "si_ice", tags={"base": 4.4})
    m.box("voice", (-1.0, -0.5, 3.0), (1.0, 1.5, 3.5), "si_voice")
    for k, x in enumerate((-4.5, 3.5)):
        m.box(f"pearl_{k}", (x, 5.5, 2.75), (x + 1.0, 6.5, 3.35), "si_pearl")
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "si_deep")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "si_deep")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "si_mist", tags={"wrap": True})
    return m


WEAPONS = (
    (build_sword, "sword", lambda: weapon_display("sword"), "静氷の剣（ナイト）",
     "つやのない静氷の刃と鱗の溝\n八角の鍔と声石・真珠の柄頭"),
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "静氷の大剣（ナイト）",
     "幅の広い静氷の刃と、両のふちの白い鱗\n八角の鍔と声石・柄頭から下がる鶴の房"),
    (build_staff, "staff", lambda: weapon_display("staff"), "静氷の杖（ウィザード）",
     "先の静氷の灯籠（四本の柱と屋根）\n中の声石・下に垂れる霧の糸"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "静氷の鈴杖（ヒーラー）",
     "凍て鶴の首のように「？」の形に曲がった杖\n冠と黒い帯・くちばしの先から下がる真珠の鈴"),
    (build_bow, "bow", lambda: phase6_display("bow"), "静氷の弓（アーチャー）",
     "白い腕の背に、外へ流れる鶴の羽\n弭のあたりは黒い風切り・声石の矢置き"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "静氷の双短剣（ローグ）",
     "静氷の細い刃\n刃の背の透けた背びれ・真珠の柄頭"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "静氷の籠手（モンク）",
     "白い鱗の籠手と静氷の拳\n甲の声石（両手にはめる）"),
)
SHIELD = (build_shield, PREFIX + "_shield", "静氷の盾（ナイト）", "大魚の鱗の形（下がまるい）の盾\n白い鱗・静氷のふち・声石と真珠")


def palette():
    return [
        ("静氷・大魚の鱗", [RAMPS["si_ice"][i] for i in (2, 4, 6)] + [RAMPS["si_scale"][i] for i in (2, 4, 6)]),
        ("声石・鶴の羽・真珠", [RAMPS["si_voice"][3], RAMPS["si_voice"][5], RAMPS["si_crane"][5], RAMPS["si_ink"][2],
                          RAMPS["si_crown"][3], PEARL_SHEEN[0]]),
        ("霧の糸・湖の底・葦", [RAMPS["si_mist"][3], RAMPS["si_mist"][5], RAMPS["si_deep"][2], RAMPS["si_deep"][4],
                         RAMPS["si_reed"][3], RAMPS["si_reed"][5]]),
    ]


def main():
    import silent_ice_icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_silent_ice"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    title = "静氷シリーズ（8階の工房の装備）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵"
    fga.run_armor(repo, out, SETS, SilentArmorPainter, PREFIX, title, "コモン", 32, silent_ice_icons.icon, palette=palette(),
                  preview_only=preview_only)
    if preview_only:
        return
    fga.save_item_icons(repo, silent_ice_icons.ARMOR_NAMES, silent_ice_icons.icon)
    fga.run_weapons(repo, out, WEAPONS, SHIELD, SilentWeaponPainter, silent_ice_icons.icon, CREDIT,
                    os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png"), "静氷シリーズの武器と盾（8階）",
                    "コモン（工房で作る）・Lv32｜11月30日【補完】：静氷・大魚の鱗・声石・凍て鶴の羽・霧の糸・湖の真珠",
                    "コモン（工房で作る）・Lv32", palette=palette())


if __name__ == "__main__":
    main()
