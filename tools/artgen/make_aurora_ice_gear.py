"""オーロラ氷シリーズ（10階「忘却の玉座」の職業ごとの装備。コモン）の見た目：6職業の防具（GeckoLib）と武器7・盾（11月30日【補完】）。

  python3 tools/artgen/make_aurora_ice_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で足した10階のシリーズ。
シリーズの印（忘却の玉座から）：**オーロラの霜氷**（淡い氷に、ななめに流れる緑・青緑・紫の帯。コモンなので光らない）・
**氷華**の花びら（藤色のつけ根から白い先へ）とつぼみと緑のがく・侍従の**銀紐**（よじれた紐と飾り結び）・白い**記憶の欠片**・
夜の色と、緑から紫へ移るオーロラの布。
10階のレアの女王シリーズ（冠・段のドレス・三日月・氷華の拳・光る）とは、冠と三日月と段を使わず、つぼみと花びらと銀紐と簾で分ける：
  ナイト    ＝頭の上の閉じた氷華のつぼみ（緑のがく）・三枚の花びらを外へ反らせた肩当て・胸の銀紐の結び目と花びらの垂れ
  ウィザード＝つばの広い夜の色の帽子と、つばのまわりから簾のように下がる、記憶の欠片を通した銀紐・肩の緑からすその紫へ移る長衣と腰の白い灯
  ヒーラー  ＝白い頭巾の上の、とがった氷華のつぼみと、まわりの四枚の花びら・首まわりの花びらの襟・すその花びら
  アーチャー＝夜の色の頭巾と、うしろへ長く流れる二本のオーロラの帯・オーロラの霜氷の胸当てと交差する銀紐
  ローグ    ＝顔のまわりに氷の牙が並ぶ夜の色の頭巾（記憶喰い）・紫の帯と胸の銀紐の X・欠片の首飾り
  モンク    ＝額の銀紐の大きな飾り結びと、うしろの紐の房・緑の道着と欠片の数珠・紫の袴
武器：剣と大剣（花のがくから伸びる刃・つぼみの柄頭）・杖（三つに開いた記憶の欠片の花束と、オーロラの玉）・
鈴杖（花の茎のように曲がった先と、つぼみの形の二つの鈴）・弓（花びらの弭と流れるリボン）・双短剣（花びらの形の刃）・
籠手（結び目ごと巻いた銀紐と欠片）・盾（閉じたつぼみの形。上がとがる）。
仕様書：docs/gear/aurora_ice.md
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

CREDIT = "AMEMARU: オーロラ氷シリーズ（11月30日。tools/artgen/make_aurora_ice_gear.py で生成）"
PREFIX = "aurora_ice"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "au_ice": ramp("#4C6688", "#62809E", "#7C9AB6", "#98B4CC", "#B6CEE0", "#D2E4F0", "#ECF6FC"),
    "au_silver": ramp("#5E6670", "#78808C", "#949CA8", "#B0B8C2", "#CAD0D8", "#E0E4EA", "#F4F6F8"),
    "au_petal": ramp("#6A5A8E", "#8270A8", "#9C8CC2", "#B8AAD8", "#D2C8EA", "#E8E2F6", "#FAF8FF"),
    "au_shard": ramp("#9A98A6", "#B4B2BE", "#CDCBD4", "#E2E0E8", "#F0EEF2", "#FAF8F2", "#FFFDF4"),
    "au_night": ramp("#0C0E24", "#141838", "#1C224C", "#262E62", "#323C7A", "#424E94", "#5462AE"),
    "au_green": ramp("#123A36", "#1A4E48", "#22645A", "#2C7C6E", "#3A9684", "#4CB29C", "#64CCB4"),
    "au_violet": ramp("#2A1A4A", "#3A2462", "#4C307C", "#5E3E96", "#7250B0", "#8866C8", "#A080DE"),
    "au_white": ramp("#9EA2AE", "#B8BCC6", "#D0D4DC", "#E4E6EC", "#F0F2F6", "#F8F9FB", "#FFFFFF"),
})
AURORA_TINTS = {0: hexc("#7FE3B5"), 1: hexc("#6FD0D8"), 3: hexc("#B08AE8")}


def mix(a, b, t):
    return tuple(int(round(a[k] * (1.0 - t) + b[k] * t)) for k in range(3))


class AuroraPaint:
    def paint_au_ice(self, c):
        """オーロラの霜氷：つやのある淡い氷に、ななめに流れる緑・青緑・紫の帯（光らない）。"""
        tone = c.el.tags.get("base", 3.9) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 521) - 0.5) * 0.2
        col = pick(RAMPS["au_ice"], tone)
        if c.face.d not in ("up", "down"):
            band = (c.j + c.i // 3 + self.eid(c)) % 6
            if band in AURORA_TINTS:
                col = mix(col, AURORA_TINTS[band], 0.38)
        return col

    def paint_au_petal(self, c):
        """氷華の花びら：つけ根の藤色から、先の白へ（tip="top" で上が先）。まん中に明るい筋、先の角はまるく欠ける。seams で花びらの重なりの線。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        d = c.edge_dist()
        tip_top = tags.get("tip") == "top"
        if tags.get("round") and side and (d["top"] if tip_top else d["bottom"]) == 0 and (d["left"] == 0 or d["right"] == 0):
            return None
        if side and c.H > 1 and not tags.get("flat"):
            f = c.j / (c.H - 1)
            f = 1.0 - f if tip_top else f
        else:
            f = tags.get("f", 0.5)
        tone = tags.get("base", 3.6) + f * 1.8 + self.bevel(c, up=0.8, down=0.8) + (self.tex(c, 522) - 0.5) * 0.2
        if side and c.W >= 3 and c.i == c.W // 2:
            tone += 0.35
        if tags.get("seams") and side and (c.i + c.j) % 4 == 0:
            tone -= 0.9
        return pick(RAMPS["au_petal"], tone)

    def paint_au_silver(self, c):
        """侍従の銀紐と銀の飾り：twist で、よじれた紐（ななめの明暗）。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.0) + self.bevel(c, up=1.2, down=1.0) + (self.tex(c, 523) - 0.5) * 0.2
        if tags.get("twist") and side:
            tone += 0.5 if (c.i + c.j) % 2 == 0 else -0.5
        return pick(RAMPS["au_silver"], tone)

    def paint_au_shard(self, c):
        """記憶の欠片：あたたかい白。大きな面の角に白いきらめき。"""
        tone = c.el.tags.get("base", 4.6) + self.bevel(c, up=1.0, down=1.0)
        if c.W > 1 and c.H > 1 and c.i + c.j == 0:
            return (255, 253, 244)
        return pick(RAMPS["au_shard"], tone)

    def paint_au_night(self, c):
        return self.cloth(c, "au_night", 3.0)

    def paint_au_green(self, c):
        return self.cloth(c, "au_green", 3.4)

    def paint_au_violet(self, c):
        return self.cloth(c, "au_violet", 3.4)

    def paint_au_white(self, c):
        return self.cloth(c, "au_white", 4.8)

    def paint_au_aurora(self, c):
        """オーロラの布：上の緑から、下の紫へ（start と span で、重ねた部品どうしをつなぐ）。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        f = (c.j / max(1, c.H - 1)) if side else (0.0 if c.face.d == "up" else 1.0)
        f = tags.get("start", 0.0) + f * tags.get("span", 1.0)
        g = self.cloth(c, "au_green", 3.4)
        v = self.cloth(c, "au_violet", 3.4)
        return mix(g, v, max(0.0, min(1.0, f)))


class AuroraArmorPainter(AuroraPaint, RyumonPaint, ArmorPainter):
    pass


class AuroraWeaponPainter(AuroraPaint, RyumonPaint, Painter):
    pass


def hood(g, mat, tags=None):
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


def bud(g, bone, name, x, y, z, big=False):
    """閉じた氷華のつぼみ（下から細くなる段と先）と、つけ根の緑のがく（4つ）。x, y, z はつけ根のまん中。big で一回り大きく。"""
    steps = ((4, 3), (3, 2), (2, 2), (1, 1)) if big else ((3, 2), (2, 2), (1, 1))
    yy = y
    for k, (w, h) in enumerate(steps):
        base = 3.2 + 0.7 * k
        g.cube(bone, f"{name}_{k}", (x - w / 2.0, yy, z - w / 2.0), (w, h, w), "au_petal",
               tags={"tip": "top", "base": base, "seams": w >= 3})
        yy += h
    r = 2.0 if big else 1.5
    for k, (dx, dz) in enumerate(((-r, 0), (r, 0), (0, -r), (0, r))):
        g.cube(bone, f"{name}_sepal{k}", (x + dx - 0.5, y - 0.4, z + dz - 0.5), (1, 2, 1), "au_green", inflate=-0.1)


# ================================================================ ナイト

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：オーロラの霜氷の兜・細い覗き穴・銀紐の額の帯・頭の上の閉じた氷華のつぼみ
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "au_ice", inflate=1.0)
    g.cube(H, "slit", (-3, 27.5, -5.15), (6, 1, 1), "au_night", tags={"base": 0.6})
    g.cube(H, "band", (-4.5, 29.5, -4.5), (9, 1, 9), "au_silver", inflate=0.7, tags={"twist": True})
    bud(g, H, "bud", 0, 33.2, 0, big=True)
    # 胴：オーロラの霜氷の胴・胸の銀紐の結び目と、左右へ伸びる紐・よじれた銀紐の帯・前と後ろの花びらの垂れ・
    #     三枚の花びらを外へ反らせて重ねた肩当て
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "au_ice", inflate=1.0)
    g.cube(B, "knot", (-1, 19, -3.4), (2, 2, 1), "au_silver", tags={"twist": True})
    pair(g, B, B, "cord", (-4.2, 19.5, -3.25), (3, 1, 1), "au_silver", inflate=-0.2, tags={"twist": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "au_silver", inflate=-0.2, tags={"twist": True})
    g.cube(B, "tasset", (-3.5, 6, -3.4), (7, 5, 1), "au_petal", tags={"round": True})
    g.cube(B, "tasset_back", (-3.5, 6, 2.4), (7, 5, 1), "au_petal", tags={"round": True})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "au_ice", inflate=0.6)
    for k, (z, h, y) in enumerate(((-3.0, 4, 20.0), (-1.0, 5, 19.0), (1.0, 4, 20.0))):
        pair(g, RA, LA, f"petal_{k}", (-9.6, y, z), (5, h, 2), "au_petal", rot=(0, 0, -20), pivot=(-5, 24, 0),
             tags={"round": True, "base": 3.4})
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "au_silver", tags={"twist": True})
    # 脚：オーロラの霜氷と、膝の花びら
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "au_ice", inflate=0.6)
    pair(g, RL, LL, "knee", (-3.4, 4.5, -3.1), (3, 4, 1), "au_petal", tags={"round": True})
    # 足：オーロラの霜氷の鉄靴と、花びらのつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "au_ice", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 3, 1), "au_petal", tags={"round": True})
    return g


# ================================================================ ウィザード

def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 簾帽：つばの広い夜の色の帽子と低い山・銀紐の帯・つばのまわりから下がる、記憶の欠片を通した銀紐の簾
    g.cube(H, "brim", (-7, 31, -7), (14, 1, 14), "au_night", tags={"base": 2.8})
    g.cube(H, "crown", (-4, 32, -4), (8, 3, 8), "au_night", tags={"base": 3.0})
    g.cube(H, "crown_top", (-3, 35, -3), (6, 1, 6), "au_night", tags={"base": 3.2})
    g.cube(H, "hatband", (-4, 32, -4), (8, 1, 8), "au_silver", inflate=0.25, tags={"twist": True})
    strands = []
    for x in (-6, -4, -2, 0, 2, 4, 6):
        strands.append((x, -6.6))
        strands.append((x, 6.6))
    for z in (-4, -2, 0, 2, 4):
        strands.append((-6.6, z))
        strands.append((6.6, z))
    for k, (x, z) in enumerate(strands):
        length = 4 if abs(x) < 6 and abs(z) > 6 else 5
        g.cube(H, f"strand_{k}", (x - 0.5, 31 - length, z - 0.5), (1, length, 1), "au_silver", inflate=-0.38)
        g.cube(H, f"bead_{k}", (x - 0.5, 30 - length, z - 0.5), (1, 1, 1), "au_shard", inflate=-0.15)
    # 長衣：肩の緑から、すその紫へ移るオーロラの布・よじれた銀紐の帯・右の腰の白い灯（銀の枠と欠片の芯）
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "au_aurora", inflate=0.75, tags={"start": 0.0, "span": 0.6})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "au_night", inflate=0.4)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "au_silver", inflate=0.12, tags={"twist": True})
    g.cube(B, "lantern_cord", (-5.6, 9.5, -0.5), (1, 2, 1), "au_silver", inflate=-0.35)
    g.cube(B, "lantern_cap", (-6.4, 9.0, -1.4), (2, 1, 2), "au_silver", inflate=0.05)
    g.cube(B, "lantern", (-6.4, 6.6, -1.4), (2, 3, 2), "au_shard", tags={"base": 5.0})
    g.cube(B, "lantern_base", (-6.4, 6.2, -1.4), (2, 1, 2), "au_silver", inflate=0.05)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "au_aurora", inflate=0.5, tags={"start": 0.0, "span": 0.6})
    pair(g, RA, LA, "cuff", (-8.6, 11.5, -2.6), (5, 2, 5), "au_silver", tags={"twist": True})
    # 下衣：すその紫が、夜の色へ溶ける
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "au_aurora", inflate=0.75, tags={"start": 0.6, "span": 0.4})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "au_night", inflate=0.5, tags={"trim": "au_silver"})
    # 布靴：夜の色と銀紐の飾り
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "au_night", inflate=0.6)
    pair(g, RB, LB, "tie", (-2.9, 1.6, -3.0), (2, 1, 1), "au_silver", tags={"twist": True})
    return g


# ================================================================ ヒーラー

def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # つぼみ頭巾：白い頭巾・頭の上の、先のとがった氷華のつぼみ（4段）と緑のがく・まわりを包む四枚の花びら
    hood(g, "au_white", tags={"base": 4.8})
    g.cube(H, "bud_0", (-3.5, 33, -3.5), (7, 2, 7), "au_petal", tags={"tip": "top", "base": 3.0, "seams": True})
    g.cube(H, "bud_1", (-2.5, 35, -2.5), (5, 2, 5), "au_petal", tags={"tip": "top", "base": 3.6, "seams": True})
    g.cube(H, "bud_2", (-1.5, 37, -1.5), (3, 2, 3), "au_petal", tags={"tip": "top", "base": 4.2})
    g.cube(H, "bud_tip", (-0.5, 39, -0.5), (1, 1, 1), "au_petal", tags={"base": 5.4})
    for k, yaw in enumerate((45, 135, 225, 315)):
        g.cube(H, f"outer_petal_{k}", (-2.5, 29, -6.2), (5, 6, 1), "au_petal", rot=(0, yaw, 0), pivot=(0, 31, 0),
               tags={"tip": "top", "round": True, "base": 3.2})
    for k, (dx, dz) in enumerate(((-3.8, 0), (3.8, 0), (0, -3.8), (0, 3.8))):
        g.cube(H, f"sepal_{k}", (dx - 0.5, 32.2, dz - 0.5), (1, 2, 1), "au_green", inflate=-0.05)
    # 花衣：白い法衣・首まわりの花びらの襟（前・左右・後ろ）・胸の銀紐の結び目・よじれた銀紐の帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "au_white", inflate=0.75)
    for k, (x, z, w, d) in enumerate(((-3.6, -3.4, 3, 1), (0.6, -3.4, 3, 1), (-3.6, 2.4, 3, 1), (0.6, 2.4, 3, 1))):
        g.cube(B, f"collar_{k}", (x, 18.5, z), (w, 5, d), "au_petal", tags={"round": True, "base": 3.4})
    pair(g, B, B, "collar_side", (-5.4, 18.5, -1.5), (1, 5, 3), "au_petal", tags={"round": True, "base": 3.4})
    g.cube(B, "knot", (-1, 17.0, -3.4), (2, 2, 1), "au_silver", tags={"twist": True})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "au_silver", inflate=0.12, tags={"twist": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "au_white", inflate=0.5)
    pair(g, RA, LA, "shoulder", (-9.2, 18.5, -2.5), (5, 5, 5), "au_petal", inflate=0.1, rot=(0, 0, -12), pivot=(-5, 24, 0),
         tags={"round": True, "base": 3.2})
    # 花裾：白い長い下衣と、すそに重なって開いた花びら（前・後ろ・外）
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "au_white", inflate=0.75)
    pair(g, RL, LL, "petal_front", (-3.6, 0.5, -3.1), (3, 4, 1), "au_petal", tags={"round": True})
    pair(g, RL, LL, "petal_back", (-3.6, 0.5, 2.1), (3, 4, 1), "au_petal", tags={"round": True})
    pair(g, RL, LL, "petal_side", (-4.9, 0.5, -1.5), (1, 4, 3), "au_petal", tags={"round": True})
    # 白靴：白い靴と花びらの留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "au_white", inflate=0.6)
    pair(g, RB, LB, "clasp", (-2.9, 1.2, -3.1), (2, 2, 1), "au_petal", inflate=-0.1, tags={"round": True})
    return g


# ================================================================ アーチャー

def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 流れ頭巾：夜の色の頭巾・額のオーロラの霜氷の帯と欠片・うしろへ長く流れる二本のオーロラの帯
    hood(g, "au_night", tags={"base": 2.8})
    g.cube(H, "brow", (-4.5, 29.5, -5.3), (9, 1, 1), "au_ice")
    g.cube(H, "shard", (-0.5, 29.2, -5.6), (1, 2, 1), "au_shard", inflate=0.05)
    pair(g, H, H, "streamer", (-2.6, 14, 4.6), (2, 17, 1), "au_aurora", rot=(14, 0, 0), pivot=(-1.6, 31, 5.1),
         tags={"start": 0.0, "span": 1.0})
    # 狩り胴着：夜の色の胴着・オーロラの霜氷の胸当て・胸を交差する銀紐・背の矢筒と欠片のやじり
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "au_night", inflate=0.6, tags={"base": 3.2})
    g.cube(B, "breast", (-3, 15, -3.1), (6, 6, 1), "au_ice")
    g.cube(B, "cord_a", (-6, 17.5, -3.4), (12, 1, 1), "au_silver", rot=(0, 0, 40), pivot=(0, 18, -2.9), tags={"twist": True})
    g.cube(B, "cord_b", (-6, 17.5, -3.4), (12, 1, 1), "au_silver", rot=(0, 0, -40), pivot=(0, 18, -2.9), tags={"twist": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "au_violet", tags={"base": 3.0})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "au_night", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 2.4})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"arrow_{k}", (x, 22, 3.1), (1, 1, 1), "au_shard", inflate=-0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "au_night", inflate=0.45, tags={"base": 3.2})
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "au_ice", inflate=0.1)
    # 狩り脚絆：夜の色と、膝のオーロラの霜氷
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "au_night", inflate=0.45, tags={"base": 3.2})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "au_ice")
    # 長靴：夜の色の長靴と、巻いた銀紐
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "au_night", inflate=0.7, tags={"base": 2.6})
    pair(g, RB, LB, "wrap", (-4.0, 3.0, -2.1), (4, 1, 4), "au_silver", inflate=0.8, tags={"twist": True})
    return g


# ================================================================ ローグ

def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 牙頭巾：夜の色の頭巾と、顔のまわりに並ぶ氷の牙（上は下向きに4本、両わきに内向きの小さな牙）
    hood(g, "au_night", tags={"base": 2.6})
    for k, x in enumerate((-3.0, -1.0, 1.0, 3.0)):
        g.cube(H, f"fang_{k}", (x - 0.5, 29.0, -5.3), (1, 2, 1), "au_ice", inflate=-0.1, tags={"base": 4.6})
    for k, y in enumerate((26.0, 28.0)):
        pair(g, H, H, f"side_fang_{k}", (-4.6, y, -5.25), (1, 1, 1), "au_ice", inflate=-0.12, tags={"base": 4.6})
    g.cube(H, "jaw", (-4, 23.2, -5.3), (8, 1, 1), "au_night", tags={"base": 3.4})
    for k, x in enumerate((-2.0, 0.0, 2.0)):
        g.cube(H, f"jaw_fang_{k}", (x - 0.5, 24.0, -5.3), (1, 1, 1), "au_ice", inflate=-0.15, tags={"base": 4.6})
    # 夜装束：夜の色・紫の帯・胸を交差する銀紐の X・欠片の首飾り
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "au_night", inflate=0.6, tags={"base": 3.0})
    g.cube(B, "cord_a", (-6, 17.5, -3.2), (12, 1, 1), "au_silver", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"twist": True})
    g.cube(B, "cord_b", (-6, 17.5, -3.2), (12, 1, 1), "au_silver", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"twist": True})
    g.cube(B, "pendant", (-0.5, 20.2, -3.5), (1, 2, 1), "au_shard", inflate=0.05)
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "au_violet", inflate=0.05, tags={"base": 3.2})
    g.cube(B, "sash_tail", (2.5, 6.5, -3.6), (1, 4, 1), "au_violet", tags={"base": 3.2})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "au_night", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "wrist", (-8.5, 12, -2.5), (5, 2, 5), "au_silver", inflate=0.05, tags={"twist": True})
    # 夜脚絆：すねのオーロラの霜氷の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "au_night", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "au_ice")
    # 足袋：夜の色とオーロラの霜氷の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "au_night", inflate=0.6, tags={"toe_split": True, "base": 2.6})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "au_ice", inflate=0.05)
    return g


# ================================================================ モンク

def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 結び鉢巻：夜の色の鉢巻・額の銀紐の大きな飾り結び（まん中の結び目と、左右の輪）・うしろに垂れる紐の房
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "au_night", inflate=1.05)
    g.cube(H, "knot", (-1, 28.0, -5.7), (2, 2, 1), "au_silver", tags={"twist": True})
    pair(g, H, H, "loop", (-3.4, 28.6, -5.5), (2, 1, 1), "au_silver", rot=(0, 0, -30), pivot=(-1.0, 29.0, -5.0),
         tags={"twist": True})
    pair(g, H, H, "loop_low", (-3.0, 27.2, -5.5), (2, 1, 1), "au_silver", rot=(0, 0, 30), pivot=(-1.0, 28.0, -5.0),
         tags={"twist": True})
    for k, x in enumerate((-1.5, 0.5)):
        g.cube(H, f"tail_{k}", (x, 22, 4.7), (1, 6, 1), "au_silver", inflate=-0.1, tags={"twist": True})
    # 道着：緑の道着（夜の色の打ち合わせ）・紫の帯・記憶の欠片の数珠（V の字）
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "au_green", inflate=0.6, tags={"lapel": "au_night", "base": 3.6})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "au_violet", inflate=-0.2)
    for k, (x, y) in enumerate(((-3.0, 22.4), (-2.3, 21.1), (-1.3, 20.0), (0.0, 19.4), (1.3, 20.0), (2.3, 21.1), (3.0, 22.4))):
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.3), (1, 1, 1), "au_shard", inflate=0.12 if k == 3 else 0.02)
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "au_green", inflate=0.45, tags={"base": 3.6})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "au_night", inflate=0.4)
    # 袴：紫の袴（ひだ）とオーロラの霜氷のすそ
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "au_violet", inflate=0.8, tags={"pleats": True, "base": 3.2})
    pair(g, RL, LL, "hem", (-4.6, 2, -2.7), (5, 1, 5), "au_ice", inflate=0.2)
    # 草鞋：オーロラの霜氷の底と銀紐の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "au_ice", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "au_silver", tags={"twist": True})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "au_night", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "オーロラ氷の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "頭の上の閉じた氷華のつぼみと\n緑のがく。\n三枚の花びらを外へ反らせた肩当て、\n胸の銀紐の結び目。"},
    "wizard": {"build": build_wizard, "title": "オーロラ氷の長衣（ウィザード）",
               "pieces": (("簾帽", "head", PREFIX + "_wizard_hat"), ("長衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "つばの広い夜の色の帽子と、\n簾のように下がる欠片の銀紐。\n肩の緑からすその紫へ移る長衣、\n腰の白い灯。"},
    "healer": {"build": build_healer, "title": "オーロラ氷の花衣（ヒーラー）",
               "pieces": (("つぼみ頭巾", "head", PREFIX + "_healer_hood"), ("花衣", "chest", PREFIX + "_healer_robe"),
                          ("花裾", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾の上の、とがった氷華のつぼみと\nまわりの四枚の花びら。\n首まわりの花びらの襟と肩、\nすその花びら。"},
    "archer": {"build": build_archer, "title": "オーロラ氷の狩り装束（アーチャー）",
               "pieces": (("流れ頭巾", "head", PREFIX + "_archer_cap"), ("狩り胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("狩り脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "夜の色の頭巾と、うしろへ長く流れる\n二本のオーロラの帯。\nオーロラの霜氷の胸当てと\n交差する銀紐・欠片の矢。"},
    "rogue": {"build": build_rogue, "title": "オーロラ氷の夜装束（ローグ）",
              "pieces": (("牙頭巾", "head", PREFIX + "_rogue_mask"), ("夜装束", "chest", PREFIX + "_rogue_garb"),
                         ("夜脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "顔のまわりに氷の牙が並ぶ\n夜の色の頭巾（記憶喰い）。\n胸の銀紐の X と欠片の首飾り、\n紫の帯。"},
    "monk": {"build": build_monk, "title": "オーロラ氷の道着（モンク）",
             "pieces": (("結び鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額の銀紐の大きな飾り結びと、\nうしろの紐の房。\n緑の道着と記憶の欠片の数珠、\n紫の袴。"},
}


# ================================================================ 武器（持ち方と大きさは流紋・霜銀と同じ）

def calyx(m, name, y, w, h, n=3):
    """刃の根もとを包む、緑の花のがく（まん中と、外へ反る左右。n=5 で外にもう一組）。"""
    m.box(name + "_c", (8 - w * 0.25, y, 7.5), (8 + w * 0.25, y + h, 8.5), "au_green")
    m.box(name + "_l", (8 - w * 0.5 - 0.4, y, 7.55), (8 - w * 0.5 + 0.6, y + h, 8.45), "au_green",
          rot=((8 - w * 0.5 + 0.6, y, 8.0), "z", 22.5))
    m.box(name + "_r", (8 + w * 0.5 - 0.6, y, 7.55), (8 + w * 0.5 + 0.4, y + h, 8.45), "au_green",
          rot=((8 + w * 0.5 - 0.6, y, 8.0), "z", -22.5))
    if n >= 5:
        m.box(name + "_ll", (8 - w * 0.5 - 1.6, y - 0.4, 7.6), (8 - w * 0.5 - 0.6, y + h * 0.7, 8.4), "au_green",
              rot=((8 - w * 0.5 - 0.6, y - 0.4, 8.0), "z", 45.0))
        m.box(name + "_rr", (8 + w * 0.5 + 0.6, y - 0.4, 7.6), (8 + w * 0.5 + 1.6, y + h * 0.7, 8.4), "au_green",
              rot=((8 + w * 0.5 + 0.6, y - 0.4, 8.0), "z", -45.0))


def bud_pommel(m, name, y_top, r=0.8):
    """閉じたつぼみの柄頭（下がとがる）。"""
    m.box(name + "_0", (8 - r, y_top - 1.2, 8 - r), (8 + r, y_top, 8 + r), "au_petal")
    m.box(name + "_1", (8 - r * 0.5, y_top - 2.0, 8 - r * 0.5), (8 + r * 0.5, y_top - 1.2, 8 + r * 0.5), "au_petal", tags={"base": 4.6})


def build_sword():
    m = JavaModel(PREFIX + "_sword", 64, 64)
    bud_pommel(m, "pommel", -1.6)
    m.box("grip", (7.4, -1.6, 7.4), (8.6, 3.6, 8.6), "au_night", tags={"wrap": True})
    m.box("guard", (6.6, 3.6, 7.3), (9.4, 4.4, 8.7), "au_silver", tags={"twist": True})
    calyx(m, "calyx", 4.2, 3.4, 2.2)
    m.box("blade", (6.6, 4.8, 7.6), (9.4, 19.5, 8.4), "au_ice", tags={"base": 4.2})
    m.box("tip_0", (7.0, 19.5, 7.7), (9.0, 20.75, 8.3), "au_ice", tags={"base": 4.4})
    m.box("tip_1", (7.45, 20.75, 7.75), (8.55, 21.75, 8.25), "au_ice", tags={"base": 4.7})
    m.box("tip_2", (7.8, 21.75, 7.8), (8.2, 22.5, 8.2), "au_shard")
    return m


def build_greatsword():
    m = JavaModel(PREFIX + "_greatsword", 64, 64)
    bud_pommel(m, "pommel", -3.0, r=1.1)
    m.box("grip", (7.4, -3.0, 7.4), (8.6, 7.4, 8.6), "au_night", tags={"wrap": True})
    m.box("guard", (5.0, 7.4, 7.2), (11.0, 8.4, 8.8), "au_silver", tags={"twist": True})
    m.box("knot", (10.6, 6.6, 7.4), (11.8, 7.8, 8.6), "au_silver", tags={"twist": True})
    m.box("tassel", (10.9, 3.6, 7.6), (11.5, 6.6, 8.4), "au_silver", tags={"twist": True})
    calyx(m, "calyx", 8.2, 5.0, 3.0, n=5)
    m.box("blade", (5.6, 9.0, 7.3), (10.4, 27.0, 8.7), "au_ice", tags={"base": 4.2})
    m.box("tip_0", (6.3, 27.0, 7.4), (9.7, 28.5, 8.6), "au_ice", tags={"base": 4.4})
    m.box("tip_1", (7.1, 28.5, 7.5), (8.9, 29.75, 8.5), "au_ice", tags={"base": 4.7})
    m.box("tip_2", (7.7, 29.75, 7.7), (8.3, 30.5, 8.3), "au_shard")
    return m


def build_staff():
    """夜の色の柄（銀の輪）の先に、三つに開いた記憶の欠片の花束（銀紐で束ねる）と、まん中のオーロラの霜氷の玉。"""
    m = JavaModel(PREFIX + "_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.5, 8.6), "au_silver")
    m.box("shaft", (7.6, -6.5, 7.6), (8.4, 20.0, 8.4), "au_night", tags={"base": 3.6})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "au_silver", tags={"twist": True})
    for k, y in enumerate((-5.0, 8.0, 14.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "au_silver")
    m.box("binding", (7.1, 19.4, 7.1), (8.9, 21.0, 8.9), "au_silver", tags={"twist": True})
    m.box("shard_c", (7.3, 21.0, 7.5), (8.7, 27.0, 8.5), "au_shard")
    m.box("shard_c_tip", (7.65, 27.0, 7.7), (8.35, 28.2, 8.3), "au_shard", tags={"base": 5.2})
    m.box("shard_l", (5.4, 20.6, 7.55), (6.8, 25.4, 8.45), "au_shard", rot=((6.8, 20.6, 8.0), "z", 22.5))
    m.box("shard_r", (9.2, 20.6, 7.55), (10.6, 25.4, 8.45), "au_shard", rot=((9.2, 20.6, 8.0), "z", -22.5))
    m.box("orb", (7.0, 21.6, 6.6), (9.0, 23.6, 7.6), "au_ice", tags={"base": 4.4})
    m.box("cord_l", (6.2, 17.4, 7.85), (6.6, 19.8, 8.15), "au_silver")
    m.box("cord_r", (9.4, 17.0, 7.85), (9.8, 19.8, 8.15), "au_silver")
    return m


def build_bell_staff():
    """緑の茎のような柄の先が、左へゆるく曲がる（22.5度・45度）。曲がりから、氷華のつぼみの形の鈴が二つ下がる（花びらのふち・欠片の舌）。"""
    m = JavaModel(PREFIX + "_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "au_silver")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 18.0, 8.4), "au_green", tags={"base": 3.6})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "au_white", tags={"wrap": True})
    m.box("leaf_l", (5.6, 10.0, 7.7), (7.6, 10.8, 8.3), "au_green", rot=((7.6, 10.0, 8.0), "z", -22.5))
    m.box("leaf_r", (8.4, 13.0, 7.7), (10.4, 13.8, 8.3), "au_green", rot=((8.4, 13.0, 8.0), "z", 22.5))
    m.box("stem_0", (7.6, 17.6, 7.6), (8.4, 22.0, 8.4), "au_green", rot=((8.0, 17.6, 8.0), "z", 22.5))
    m.box("stem_1", (5.95, 21.2, 7.6), (6.75, 24.2, 8.4), "au_green", rot=((6.35, 21.4, 8.0), "z", 45.0))
    m.box("stem_2", (2.6, 23.0, 7.6), (4.6, 23.8, 8.4), "au_green")
    m.box("bud_top", (3.4, 23.8, 7.5), (4.6, 25.0, 8.5), "au_petal", tags={"base": 4.6})
    for k, (x, top) in enumerate(((3.2, 23.0), (6.4, 21.0))):
        m.box(f"hanger_{k}", (x - 0.2, top - 1.4, 7.8), (x + 0.2, top, 8.2), "au_green")
        m.box(f"bell_{k}", (x - 0.9, top - 3.4, 7.1), (x + 0.9, top - 1.4, 8.9), "au_petal", tags={"base": 3.4})
        m.box(f"lip_{k}", (x - 1.2, top - 3.8, 6.8), (x + 1.2, top - 3.4, 9.2), "au_petal", tags={"base": 5.0})
        m.box(f"tongue_{k}", (x - 0.25, top - 4.4, 7.75), (x + 0.25, top - 3.8, 8.25), "au_shard")
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。オーロラの霜氷の腕・花びらの弭・弭から流れる緑と紫のリボン・銀紐の握り。"""
    m = JavaModel(PREFIX + "_bow", 64, 64)
    m.box("grip", (7.0, 0, 7.2), (8.8, 5, 8.8), "au_silver", tags={"twist": True})
    m.box("rest", (8.8, 2.0, 7.5), (9.4, 3.0, 8.5), "au_shard")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.65, y0, 7.35), (x + 0.65, y1, 8.65), "au_ice", tags={"base": 4.0})
        m.box(f"lower_{k}", (x - 0.65, -y1 + 5, 7.35), (x + 0.65, -y0 + 5, 8.65), "au_ice", tags={"base": 4.0})
    m.box("petal_top", (9.2, 19.0, 7.4), (11.4, 21.4, 8.6), "au_petal", tags={"tip": "top"})
    m.box("petal_top_tip", (9.8, 21.4, 7.6), (10.8, 22.2, 8.4), "au_petal", tags={"base": 5.2})
    m.box("petal_bottom", (9.2, -16.0, 7.4), (11.4, -14.0, 8.6), "au_petal")
    m.box("ribbon_top_g", (8.6, 15.0, 7.8), (9.2, 19.4, 8.2), "au_green", rot=((9.2, 19.4, 8.0), "z", -22.5))
    m.box("ribbon_top_v", (8.0, 14.6, 7.8), (8.6, 18.8, 8.2), "au_violet", rot=((9.0, 19.2, 8.0), "z", -22.5))
    m.box("ribbon_bottom_g", (8.6, -14.4, 7.8), (9.2, -10.0, 8.2), "au_green", rot=((9.2, -14.4, 8.0), "z", 22.5))
    m.box("ribbon_bottom_v", (8.0, -13.8, 7.8), (8.6, -9.6, 8.2), "au_violet", rot=((9.0, -14.2, 8.0), "z", 22.5))
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "au_silver", tags={"base": 5.0})
    return m


def build_daggers():
    """花びらの形にふくらんだ刃（根もとから広がり、先でとがる）・緑のがくの鍔・つぼみの柄頭・銀紐の握り。大きさは流紋の双短剣と同じ。"""
    m = JavaModel(PREFIX + "_daggers", 64, 64)
    bud_pommel(m, "pommel", -1.2, r=0.7)
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "au_silver", tags={"twist": True})
    calyx(m, "calyx", 3.8, 2.6, 1.6)
    for k, (x0, y0, x1, y1, z) in enumerate(((7.2, 4.8, 8.8, 6.5, 0.28), (6.6, 6.5, 9.4, 10.5, 0.32), (6.9, 10.5, 9.1, 14.0, 0.3),
                                             (7.3, 14.0, 8.7, 16.4, 0.26), (7.7, 16.4, 8.3, 18.0, 0.2))):
        m.box(f"blade_{k}", (x0, y0, 8 - z), (x1, y1, 8 + z), "au_ice", tags={"base": 4.4})
    m.box("vein", (7.85, 6.0, 7.62), (8.15, 16.0, 8.38), "au_shard")
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。夜の色の袖口・オーロラの霜氷の籠手・結び目ごと巻いた銀紐（甲で X）と欠片。"""
    m = JavaModel(PREFIX + "_gauntlets", 64, 64)
    m.box("cuff", (5.3, 4.0, 5.3), (10.7, 6.0, 10.7), "au_night", tags={"base": 3.4})
    m.box("mitt", (5.6, 6.0, 5.6), (10.4, 10.4, 10.4), "au_ice")
    m.box("thumb", (10.4, 7.0, 6.4), (11.3, 9.4, 8.4), "au_ice")
    m.box("knuckles", (5.35, 9.4, 5.35), (10.65, 11.0, 10.65), "au_ice", tags={"base": 4.4})
    m.box("cord_a", (5.4, 7.6, 5.05), (10.6, 8.2, 5.45), "au_silver", rot=((8.0, 7.9, 5.25), "z", 45.0), tags={"twist": True})
    m.box("cord_b", (5.4, 7.6, 5.05), (10.6, 8.2, 5.45), "au_silver", rot=((8.0, 7.9, 5.25), "z", -45.0), tags={"twist": True})
    m.box("cord_ring", (5.25, 5.8, 5.25), (10.75, 6.4, 10.75), "au_silver", tags={"twist": True})
    m.box("shard", (7.4, 9.6, 4.9), (8.6, 10.8, 5.35), "au_shard")
    return m


def build_shield():
    """閉じた氷華のつぼみの形の盾（上がとがり、下がまるい）。花びらの重なり（まん中の花びらと、左右の花びら）・下を包む緑のがく・
    まん中の記憶の欠片・銀のふち。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((6.0, 7.5, 1.0), (4.5, 6.0, 2.5), (2.5, 4.5, 4.0), (0.0, 2.5, 5.2), (-3.0, 0.0, 5.8), (-5.5, -3.0, 5.2),
            (-7.0, -5.5, 4.0), (-8.0, -7.0, 2.4))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "au_petal", tags={"flat": True, "f": 0.3 + 0.08 * k, "base": 3.4})
        m.box(f"rim_l_{k}", (-half - 0.4, y0, 0.9), (-half, y1, 2.9), "au_silver")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.4, y1, 2.9), "au_silver")
    m.box("rim_top", (-0.6, 7.5, 0.9), (0.6, 8.0, 2.9), "au_silver")
    m.box("rim_bottom", (-2.4, -8.4, 0.9), (2.4, -8.0, 2.9), "au_silver")
    # 花びらの重なり：まん中の花びら（上へとがる）の両わきの線
    for k, (y0, y1, x) in enumerate(((-4.0, 0.0, 2.6), (0.0, 3.0, 2.2), (3.0, 5.0, 1.4), (5.0, 6.5, 0.6))):
        m.box(f"seam_l_{k}", (-x - 0.3, y0, 2.7), (-x + 0.3, y1, 3.0), "au_petal", tags={"base": 2.6})
        m.box(f"seam_r_{k}", (x - 0.3, y0, 2.7), (x + 0.3, y1, 3.0), "au_petal", tags={"base": 2.6})
    # がく：下を包む緑の葉（まん中と左右）
    m.box("sepal_c", (-1.2, -8.0, 2.7), (1.2, -4.0, 3.1), "au_green")
    m.box("sepal_l", (-4.4, -7.0, 2.7), (-2.0, -3.4, 3.1), "au_green", rot=((-2.0, -7.0, 2.9), "z", -22.5))
    m.box("sepal_r", (2.0, -7.0, 2.7), (4.4, -3.4, 3.1), "au_green", rot=((2.0, -7.0, 2.9), "z", 22.5))
    m.box("shard", (-0.9, -1.8, 2.75), (0.9, 1.4, 3.4), "au_shard")
    m.box("shard_tip", (-0.4, 1.4, 2.8), (0.4, 2.2, 3.3), "au_shard", tags={"base": 5.2})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "au_night")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "au_night")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "au_silver", tags={"twist": True})
    return m


WEAPONS = (
    (build_sword, "sword", lambda: weapon_display("sword"), "オーロラ氷の剣（ナイト）",
     "オーロラの帯の流れる刃\n緑の花のがくから伸びる・つぼみの柄頭"),
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "オーロラ氷の大剣（ナイト）",
     "幅の広いオーロラの霜氷の刃\n五枚のがく・銀紐の結び目と房・つぼみの柄頭"),
    (build_staff, "staff", lambda: weapon_display("staff"), "オーロラ氷の杖（ウィザード）",
     "三つに開いた記憶の欠片の花束\n銀紐の束ね・まん中のオーロラの霜氷の玉"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "オーロラ氷の鈴杖（ヒーラー）",
     "花の茎のように曲がった緑の柄\nつぼみの形の二つの鈴（花びらのふち）"),
    (build_bow, "bow", lambda: phase6_display("bow"), "オーロラ氷の弓（アーチャー）",
     "オーロラの霜氷の腕と花びらの弭\n弭から流れる緑と紫のリボン"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "オーロラ氷の双短剣（ローグ）",
     "花びらの形にふくらんだ刃と欠片の筋\n緑のがくの鍔・つぼみの柄頭"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "オーロラ氷の籠手（モンク）",
     "オーロラの霜氷の籠手\n甲で X に巻いた銀紐と、拳の欠片（両手にはめる）"),
)
SHIELD = (build_shield, PREFIX + "_shield", "オーロラ氷の盾（ナイト）", "閉じた氷華のつぼみの形（上がとがる）\n花びらの重なり・緑のがく・記憶の欠片")


def palette():
    return [
        ("オーロラの霜氷・銀紐", [RAMPS["au_ice"][i] for i in (2, 4, 6)] + [RAMPS["au_silver"][i] for i in (2, 4, 6)]),
        ("氷華の花びら・記憶の欠片", [RAMPS["au_petal"][2], RAMPS["au_petal"][4], RAMPS["au_petal"][6], RAMPS["au_shard"][4],
                             RAMPS["au_shard"][6], RAMPS["au_white"][4]]),
        ("夜の色・オーロラの緑と紫", [RAMPS["au_night"][2], RAMPS["au_night"][4], RAMPS["au_green"][3], RAMPS["au_green"][5],
                             RAMPS["au_violet"][3], RAMPS["au_violet"][5]]),
    ]


def main():
    import aurora_ice_icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_aurora_ice"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    title = "オーロラ氷シリーズ（10階の工房の装備）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵"
    fga.run_armor(repo, out, SETS, AuroraArmorPainter, PREFIX, title, "コモン", 40, aurora_ice_icons.icon, palette=palette(),
                  preview_only=preview_only)
    if preview_only:
        return
    fga.save_item_icons(repo, aurora_ice_icons.ARMOR_NAMES, aurora_ice_icons.icon)
    fga.run_weapons(repo, out, WEAPONS, SHIELD, AuroraWeaponPainter, aurora_ice_icons.icon, CREDIT,
                    os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png"), "オーロラ氷シリーズの武器と盾（10階）",
                    "コモン（工房で作る）・Lv40｜11月30日【補完】：オーロラの霜氷・氷華の花びらとつぼみ・侍従の銀紐・記憶の欠片",
                    "コモン（工房で作る）・Lv40", palette=palette())


if __name__ == "__main__":
    main()
