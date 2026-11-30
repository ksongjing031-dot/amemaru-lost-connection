"""祈り石シリーズ（4階「崩壊した神殿」の職業ごとの装備。コモン）の見た目：6職業の防具（GeckoLib）と武器7・盾（11月30日【補完】）。

  python3 tools/artgen/make_prayer_gear.py <リポジトリ> [確認画像の出力先] [--preview]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前> で、持ち物の絵を32×32に）

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で足した4階のシリーズ。
シリーズの印（崩れた神殿から）：乳白色の**祈り石**（ほんのり温かい白に、金の筋）・聖獣の**金のたてがみ**の房・
**藤色の歌声の結晶**（鈴の形）・神殿の入口の**アーチ**・すそや帯の**手をつなぐ人の壁画**・神殿の布の**葡萄色**。
5階の守護者シリーズ（白い石の格子と翠の核・角ばった板）とは、形（アーチと鐘と房）と色（金・藤・葡萄）で分ける：
  ナイト    ＝頭の上に耳から耳へ渡る金のアーチ（てっぺんに藤色の結晶）とうしろのたてがみの房・胸のアーチの窓・鐘の形の肩当て・
              壁画の帯の垂れ
  ウィザード＝葡萄色の頭巾と、頭のうしろに立つ金のアーチの後光・白いストール（すそに壁画の帯）
  ヒーラー  ＝白いヴェールと金の輪・額の藤色の鈴・たてがみで縁どった肩掛けと、すその藤色の鈴三つ
  アーチャー＝てっぺんに金のたてがみを立てた革の帽子・甲虫の結晶殻の胸当て・左の肩だけの祈り石の肩当て・藤色の矢じりの矢筒
  ローグ    ＝葡萄色の頭巾と、口もとの白い祈り石の面頬（金の線）・ななめの白いたすきと藤色の結び目
  モンク    ＝アーチを彫った祈り石の額の板とたてがみの房・歌声の結晶の大きな数珠・肩のたてがみのふさ・壁画のすその袴
武器：剣（アーチの鍔）・大剣（根もとのアーチの窓）・杖（金のアーチの中の結晶）・鈴杖（小さな鐘楼）・弓（たてがみの房の弭）・
双短剣（鈴の鍔）・籠手（たてがみの口）・盾（上が丸い神殿の扉の形）。仕様書：docs/gear/prayer.md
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

CREDIT = "AMEMARU: 祈り石シリーズ（11月30日。tools/artgen/make_prayer_gear.py で生成）"
PREFIX = "prayer_stone"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "pr_stone": ramp("#5E504A", "#80706A", "#A2928A", "#C2B4AA", "#DCD0C6", "#EEE6DE", "#FBF7F2"),
    "pr_gold": ramp("#4E3A10", "#6E521A", "#927028", "#B68E3A", "#D6AE52", "#EECB78", "#FAE6AE"),
    "pr_song": ramp("#4A4478", "#665E9E", "#8478C0", "#A49ADB", "#C5BCEF", "#E2DCFA", "#F6F3FF"),
    "pr_plum": ramp("#1E0E1A", "#301628", "#46203A", "#5E2C4E", "#783C64", "#94507C", "#B06A96"),
    "pr_white": ramp("#8C8680", "#A8A29A", "#C2BCB2", "#D8D3CA", "#E8E4DC", "#F4F1EC", "#FFFFFF"),
    "pr_mane": ramp("#6A4A14", "#8A6420", "#AC8230", "#C9A046", "#E0BC62", "#F0D68A", "#FBEDC0"),
    "pr_beetle": ramp("#0E2A2C", "#16403F", "#1F5A56", "#2B766E", "#3C9488", "#5DB4A6", "#8AD4C6"),
    "pr_leather": ramp("#2A160E", "#422418", "#5C3422", "#78462E", "#94583A", "#AE6E4A", "#C6885E"),
})


class PrayerPaint:
    def mural(self, c, col):
        """手をつなぐ人の壁画の帯（tags: mural = 糸の色）：すその上の2段に、頭の点と、つないだ腕の線。"""
        ink = c.el.tags.get("mural")
        if not ink or c.face.d in ("up", "down"):
            return col
        d = c.edge_dist()["bottom"]
        if d == 2 and c.i % 3 == 1:
            return pick(RAMPS[ink], 5.0)
        if d == 1 and c.i % 3 != 0:
            return pick(RAMPS[ink], 4.2)
        return col

    def paint_pr_stone(self, c):
        """祈り石：ほんのり温かい乳白色。tags veins で、ななめの細い金の筋。edge_bright でふちが明るい。"""
        tags = c.el.tags
        tone = self.std(c, "pr_stone", base=tags.get("base", 4.3), noise=0.14, blob=0.25, up=1.2, down=1.1, specks=0.015)
        if tags.get("edge_bright") and c.face.d not in ("up", "down") and min(c.edge_dist().values()) == 0:
            tone += 0.7
        if tags.get("veins") and c.face.d not in ("up", "down") and c.W >= 4 and c.H >= 4 \
                and (c.i * 2 + c.j + 3 * self.eid(c)) % 17 == 0:
            return pick(RAMPS["pr_gold"], 4.2)
        if tags.get("gold_line") and c.n[2] < -0.6 and c.j == c.H // 2:
            return pick(RAMPS["pr_gold"], 4.6)
        return pick(RAMPS["pr_stone"], tone)

    def paint_pr_gold(self, c):
        tags = c.el.tags
        tone = self.std(c, "pr_gold", base=tags.get("base", 4.0), noise=0.12, blob=0.15, up=1.6, down=1.0)
        if c.i + c.j == 0:
            tone += 0.6
        return pick(RAMPS["pr_gold"], tone)

    def paint_pr_song(self, c):
        """歌声の結晶：藤色。左上が明るく、ななめの面の線。"""
        tone = 4.0 + self.bevel(c, up=1.2, down=0.9) + (self.tex(c, 431) - 0.5) * 0.3
        if c.i + c.j == 0:
            tone += 1.3
        if (c.i + 2 * c.j) % 5 == 0:
            tone += 0.5
        return pick(RAMPS["pr_song"], tone)

    def paint_pr_plum(self, c):
        return self.mural(c, self.cloth(c, "pr_plum", 3.4))

    def paint_pr_white(self, c):
        return self.mural(c, self.cloth(c, "pr_white", 4.8))

    def paint_pr_mane(self, c):
        """聖獣のたてがみ：縦の毛の筋。下の毛先ほど明るい（ところどころ白く抜けた毛）。"""
        tone = 4.0 + (0.45 if c.i % 2 == 0 else -0.25) + (self.tex(c, 441) - 0.5) * 0.5 + self.bevel(c, up=0.5, down=0.6)
        if c.face.d not in ("up", "down") and c.edge_dist()["bottom"] == 0:
            tone += 0.8
        if self.tex(c, 442) < 0.05:
            return pick(RAMPS["pr_white"], 5.5)
        return pick(RAMPS["pr_mane"], tone)

    def paint_pr_beetle(self, c):
        """甲虫の結晶殻：深い青緑に、ななめに藤色の照り返し（光の当たり方で色が変わる）。"""
        tone = 3.8 + self.bevel(c, up=1.4, down=0.8) + (self.tex(c, 451) - 0.5) * 0.3
        if (c.i + c.j) % 7 == 0:
            return pick(RAMPS["pr_song"], 3.2 + tone * 0.15)
        return pick(RAMPS["pr_beetle"], tone)

    def paint_pr_leather(self, c):
        tags = c.el.tags
        tone = self.std(c, "pr_leather", base=tags.get("base", 3.5), noise=0.22, blob=0.2, up=0.9, down=0.7)
        if tags.get("stitch") and c.face.d not in ("up", "down"):
            if min(c.edge_dist().values()) == 1 and (c.i + c.j) % 2 == 0:
                tone += 1.0
        return pick(RAMPS["pr_leather"], tone)


class PrayerArmorPainter(PrayerPaint, RyumonPaint, ArmorPainter):
    pass


class PrayerWeaponPainter(PrayerPaint, RyumonPaint, Painter):
    pass


def hood(g, mat, tags=None):
    """顔の前を開けた頭巾（上・横・うしろ）。"""
    g.cube(H, "hood_top", (-5, 32, -5), (10, 1, 10), mat, tags=tags)
    pair(g, H, H, "hood_side", (-5, 23, -5), (1, 9, 10), mat, tags=tags)
    g.cube(H, "hood_back", (-4, 23, 4), (8, 9, 1), mat, tags=tags)
    g.cube(H, "hood_brim", (-4, 31, -5), (8, 1, 1), mat, tags=tags)


# ================================================================ ナイト

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：祈り石（金の筋）・横一本の暗い覗き穴・額の藤色の結晶・頬当て・頭の上の金のアーチ（てっぺんに結晶）・うしろのたてがみの房
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "pr_stone", inflate=1.0, tags={"veins": True})
    g.cube(H, "visor", (-4, 27, -5.2), (8, 1, 1), "pr_plum", tags={"base": 1.0})
    g.cube(H, "brow_gem", (-0.5, 29, -5.3), (1, 1, 1), "pr_song", inflate=0.05)
    pair(g, H, H, "cheek", (-5.3, 24, -4.6), (1, 4, 4), "pr_stone", tags={"edge_bright": True})
    pair(g, H, H, "arch_post", (-6, 30, -0.5), (1, 4, 1), "pr_gold")
    g.cube(H, "arch_top", (-6, 34, -0.5), (12, 1, 1), "pr_gold", tags={"base": 4.5})
    g.cube(H, "arch_gem", (-0.5, 35, -0.5), (1, 1, 1), "pr_song", inflate=0.15)
    g.cube(H, "plume_top", (-1, 33, 0), (2, 1, 4), "pr_mane", inflate=0.1)
    g.cube(H, "plume", (-1, 25, 4.9), (2, 8, 1), "pr_mane", inflate=0.1)
    # 胴：祈り石の鎧（金の筋）・胸のアーチの窓（金の柱と横木・藤色の結晶）・金の帯・壁画の帯の垂れ（前と後ろ）
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "pr_stone", inflate=1.0, tags={"veins": True})
    pair(g, B, B, "win_post", (-2.5, 15.5, -3.35), (1, 5, 1), "pr_gold")
    g.cube(B, "win_top", (-2.5, 20.5, -3.35), (5, 1, 1), "pr_gold", tags={"base": 4.5})
    g.cube(B, "win_gem", (-1.5, 16, -3.2), (3, 4, 1), "pr_song")
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "pr_gold", inflate=-0.2)
    g.cube(B, "fauld", (-4.5, 6, -3.4), (9, 5, 1), "pr_plum", tags={"mural": "pr_gold", "trim": "pr_gold"})
    g.cube(B, "fauld_back", (-4.5, 6, 2.4), (9, 5, 1), "pr_plum", tags={"mural": "pr_gold", "trim": "pr_gold"})
    # 腕：祈り石の腕・鐘の形の肩当て（丸い頭・金のふち）・手首の金の輪
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "pr_stone", inflate=0.6)
    pair(g, RA, LA, "pauldron", (-9.5, 20, -3.5), (6, 3, 7), "pr_stone", tags={"veins": True})
    pair(g, RA, LA, "pauldron_top", (-9, 23, -3), (5, 2, 6), "pr_stone", tags={"edge_bright": True})
    pair(g, RA, LA, "pauldron_rim", (-10, 19.5, -4), (7, 1, 8), "pr_gold", inflate=-0.1)
    pair(g, RA, LA, "cuff", (-8.75, 12, -2.75), (5, 2, 5), "pr_gold", inflate=0.1)
    # 脚：祈り石の腿・金の膝当てと藤色の結晶
    pair(g, RL, LL, "thigh", (-3.9, 4, -2), (4, 8, 4), "pr_stone", inflate=0.6, tags={"veins": True})
    pair(g, RL, LL, "knee", (-3.4, 5, -3.1), (3, 3, 1), "pr_gold")
    pair(g, RL, LL, "knee_gem", (-2.4, 5.9, -3.4), (1, 1, 1), "pr_song")
    # 足：祈り石の鉄靴と金のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "pr_stone", inflate=0.8)
    pair(g, RB, LB, "toe", (-3.4, -0.8, -3.7), (3, 2, 1), "pr_gold")
    return g


# ================================================================ ウィザード

def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 頭巾：葡萄色（顔のまわりは白い裏地）と、頭のうしろに立つ金のアーチの後光（てっぺんに藤色の結晶）
    hood(g, "pr_plum", tags={"lining": "pr_white"})
    pair(g, H, H, "halo_post", (-4.5, 27, 5.3), (1, 6, 1), "pr_gold")
    g.cube(H, "halo_top", (-4.5, 33, 5.3), (9, 1, 1), "pr_gold", tags={"base": 4.5})
    g.cube(H, "halo_gem", (-0.5, 34, 5.3), (1, 1, 1), "pr_song", inflate=0.15)
    # 長衣：葡萄色・白いストール（首まわりと前の2本。すそに壁画の帯）・藤色の留め具・白い袖口
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "pr_plum", inflate=0.75)
    g.cube(B, "stole_neck", (-4.5, 22, -3), (9, 2, 6), "pr_white")
    pair(g, B, B, "stole", (-3, 7, -3.0), (2, 15, 1), "pr_white", tags={"mural": "pr_gold", "trim": "pr_gold"})
    g.cube(B, "clasp", (-0.5, 20, -3.4), (1, 1, 1), "pr_song", inflate=0.1)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "pr_gold", inflate=0.12)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pr_plum", inflate=0.5)
    pair(g, RA, LA, "cuff", (-9, 11, -3), (6, 2, 6), "pr_white", tags={"trim": "pr_gold"})
    # 下衣：葡萄色の長い裾と、すその金の壁画の帯
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "pr_plum", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "pr_plum", inflate=0.5, tags={"mural": "pr_gold"})
    # 布靴：白い布と、金の留め金
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "pr_white", inflate=0.6)
    pair(g, RB, LB, "buckle", (-2.4, 1.5, -3.2), (1, 1, 1), "pr_gold")
    return g


# ================================================================ ヒーラー

def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # ヴェール：白（肩まで）・金の輪・額の藤色の鈴
    g.cube(H, "veil_top", (-5, 32, -5), (10, 1, 10), "pr_white")
    pair(g, H, H, "veil_side", (-5, 22, -5), (1, 10, 10), "pr_white", tags={"lining": "pr_white"})
    g.cube(H, "veil_back", (-4, 21, 4), (8, 11, 1), "pr_white")
    g.cube(H, "circlet", (-4, 29, -4), (8, 1, 8), "pr_gold", inflate=1.05)
    g.cube(H, "bell_top", (-0.5, 28.2, -5.6), (1, 1, 1), "pr_gold", inflate=-0.2)
    g.cube(H, "bell", (-0.5, 27.3, -5.6), (1, 1, 1), "pr_song", inflate=0.05)
    # 聖歌衣：白・たてがみで縁どった肩掛け（下に金の房）・すその藤色の鈴三つ・金の縄の帯
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "pr_white", inflate=0.75)
    g.cube(B, "capelet", (-5, 19, -3.5), (10, 4, 7), "pr_white", tags={"trim": "pr_mane"})
    g.cube(B, "fringe", (-5, 18, -3.6), (10, 1, 7), "pr_mane", inflate=0.08)
    for k, x in enumerate((-3.0, -0.5, 2.0)):
        g.cube(B, f"bell_hook_{k}", (x, 17.0, -3.9), (1, 1, 1), "pr_gold", inflate=-0.3)
        g.cube(B, f"bell_{k}", (x, 16.0, -3.95), (1, 1, 1), "pr_song", inflate=0.05)
    g.cube(B, "belt", (-5, 11.5, -3), (10, 1, 6), "pr_gold", inflate=0.12)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pr_white", inflate=0.5)
    pair(g, RA, LA, "cuff", (-9, 11, -3), (6, 2, 6), "pr_white", tags={"trim": "pr_song"})
    # 白下衣：すそを藤色で縁どった長い下衣
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "pr_white", inflate=0.75)
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "pr_white", inflate=0.5, tags={"trim": "pr_song"})
    # 白靴：金の紐
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "pr_white", inflate=0.6)
    pair(g, RB, LB, "lace", (-4.4, 2, -2.5), (5, 1, 5), "pr_gold", inflate=0.2)
    return g


# ================================================================ アーチャー

def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # たてがみ帽：革の帽子・額の祈り石の板・てっぺんの金のたてがみの立て髪（前からうしろへ）と、うしろへ流れる房
    g.cube(H, "cap", (-4, 28, -4), (8, 4, 8), "pr_leather", inflate=0.9, tags={"stitch": True})
    g.cube(H, "brow", (-4, 28, -5.3), (8, 2, 1), "pr_stone", tags={"edge_bright": True})
    g.cube(H, "crest", (-1, 33, -3), (2, 2, 7), "pr_mane", inflate=0.1)
    g.cube(H, "crest_tail", (-1, 28, 4.6), (2, 5, 1), "pr_mane", inflate=0.1)
    # 狩り胴着：革・甲虫の結晶殻の胸当て・左の肩だけの祈り石の肩当て・背の矢筒（藤色の矢じり）・革の帯
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "pr_leather", inflate=0.6, tags={"stitch": True})
    g.cube(B, "breast", (-3, 15, -3.1), (6, 6, 1), "pr_beetle")
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "pr_leather", tags={"base": 2.6})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "pr_leather", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"arrow_{k}", (x, 22, 3.1), (1, 1, 1), "pr_song", inflate=-0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    g.cube(LA, "pauldron", (4, 20, -3), (5, 4, 6), "pr_stone", rot=(0, 0, 22.5), pivot=(5, 24, 0), tags={"veins": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pr_leather", inflate=0.45)
    pair(g, RA, LA, "bracer", (-8.5, 12, -2.5), (5, 4, 5), "pr_beetle", inflate=0.1)
    # 革脚絆：祈り石の膝当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "pr_leather", inflate=0.45)
    pair(g, RL, LL, "knee", (-3.4, 6, -2.8), (3, 2, 1), "pr_stone", tags={"edge_bright": True})
    # 長靴：ひざ下までの革と、口の金のたてがみの房
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "pr_leather", inflate=0.7)
    pair(g, RB, LB, "fringe", (-4.4, 5, -2.5), (5, 1, 5), "pr_mane", inflate=0.3)
    return g


# ================================================================ ローグ

def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 頭巾：葡萄色と、口もとの白い祈り石の面頬（金の線）
    hood(g, "pr_plum")
    g.cube(H, "mask", (-4, 24, -5), (8, 3, 1), "pr_stone", tags={"gold_line": True, "edge_bright": True})
    pair(g, H, H, "mask_side", (-5.2, 24, -4.6), (1, 3, 2), "pr_stone")
    # 黒装束：葡萄色・ななめの白いたすき（前と後ろ）と藤色の結び目・金の帯
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "pr_plum", inflate=0.6, tags={"base": 2.8})
    g.cube(B, "sash", (-0.5, 8, -3.0), (1, 18, 1), "pr_white", rot=(0, 0, 35), pivot=(0, 17, -2.5))
    g.cube(B, "sash_back", (-0.5, 8, 2.0), (1, 18, 1), "pr_white", rot=(0, 0, -35), pivot=(0, 17, 2.5))
    g.cube(B, "knot", (1.5, 13.5, -3.4), (1, 1, 1), "pr_song", inflate=0.12)
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "pr_gold", inflate=-0.1)
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "pr_plum", inflate=0.45, tags={"base": 2.8})
    pair(g, RA, LA, "wrap", (-8.5, 12, -2.5), (5, 3, 5), "pr_white", inflate=0.05)
    # 黒脚絆：すねに巻いた白い布
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "pr_plum", inflate=0.45, tags={"base": 2.8})
    pair(g, RL, LL, "wrap", (-4.4, 4, -2.5), (5, 3, 5), "pr_white", inflate=0.05)
    # 足袋：葡萄色と、祈り石の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "pr_plum", inflate=0.6, tags={"toe_split": True, "base": 2.6})
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "pr_stone", inflate=0.05)
    return g


# ================================================================ モンク

def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：白・額のアーチを彫った祈り石の板・うしろの金のたてがみの房2本
    g.cube(H, "band", (-4, 28, -4), (8, 1, 8), "pr_white", inflate=1.05)
    g.cube(H, "plate", (-1.5, 27.6, -5.4), (3, 2, 1), "pr_stone", tags={"edge_bright": True})
    g.cube(H, "plate_arch", (-0.5, 28.1, -5.6), (1, 1, 1), "pr_gold", inflate=-0.1)
    for k, x in enumerate((-2.0, 1.0)):
        g.cube(H, f"tassel_{k}", (x, 23, 4.7), (1, 5, 1), "pr_mane", inflate=0.08)
    # 道着：白（打ち合わせは葡萄色）・葡萄色の帯・歌声の結晶の大きな数珠（V の字）・肩のたてがみのふさ
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "pr_white", inflate=0.6, tags={"lapel": "pr_plum"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "pr_plum", inflate=-0.2)
    for k, (x, y) in enumerate(((-3.0, 22.4), (-2.3, 21.1), (-1.3, 20.0), (0.0, 19.4), (1.3, 20.0), (2.3, 21.1), (3.0, 22.4))):
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.3), (1, 1, 1), "pr_song", inflate=0.12 if k == 3 else 0.02)
    pair(g, RA, LA, "fringe", (-9, 22, -3), (5, 2, 6), "pr_mane", inflate=0.1)
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "pr_white", inflate=0.45)
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "pr_plum", inflate=0.4)
    # 袴：葡萄色のひだと、すその金の壁画の帯
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "pr_plum", inflate=0.8, tags={"pleats": True, "mural": "pr_gold"})
    # 草鞋：祈り石の底と葡萄色の鼻緒
    pair(g, RB, LB, "sole", (-4.4, -0.7, -2.6), (5, 1, 5), "pr_stone", inflate=0.05)
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "pr_plum")
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "pr_plum", inflate=-0.05)
    return g


SETS = {
    "knight": {"build": build_knight, "title": "祈り石の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "頭の上に耳から耳へ渡る金のアーチ\n（てっぺんに藤色の結晶）と、たてがみの房。\n胸のアーチの窓・鐘の形の肩当て、\n壁画の帯の垂れ。"},
    "wizard": {"build": build_wizard, "title": "祈り石の法衣（ウィザード）",
               "pieces": (("頭巾", "head", PREFIX + "_wizard_hat"), ("長衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("布靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "葡萄色の頭巾と、頭のうしろに立つ\n金のアーチの後光（藤色の結晶）。\n白いストール（すそに壁画の帯）と\n藤色の留め具。"},
    "healer": {"build": build_healer, "title": "祈り石の聖歌衣（ヒーラー）",
               "pieces": (("ヴェール", "head", PREFIX + "_healer_hood"), ("聖歌衣", "chest", PREFIX + "_healer_robe"),
                          ("白下衣", "legs", PREFIX + "_healer_legwear"), ("白靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白いヴェールと金の輪・額の藤色の鈴。\n金のたてがみで縁どった肩掛けと、\nその下に下がる藤色の鈴三つ。\nすそを藤色で縁どった下衣。"},
    "archer": {"build": build_archer, "title": "祈り石の狩り装束（アーチャー）",
               "pieces": (("たてがみ帽", "head", PREFIX + "_archer_cap"), ("狩り胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("革脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "てっぺんに金のたてがみを立てた\n革の帽子と祈り石の額。\n甲虫の結晶殻の胸当て・左の肩当て、\n背に藤色の矢じりの矢筒。"},
    "rogue": {"build": build_rogue, "title": "祈り石の黒装束（ローグ）",
              "pieces": (("面頬", "head", PREFIX + "_rogue_mask"), ("黒装束", "chest", PREFIX + "_rogue_garb"),
                         ("黒脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "葡萄色の頭巾と、口もとを隠す\n白い祈り石の面頬（金の線）。\nななめの白いたすきと\n藤色の結び目。"},
    "monk": {"build": build_monk, "title": "祈り石の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "アーチを彫った祈り石の額の板と\nうしろのたてがみの房。\n歌声の結晶の大きな数珠と\n肩のたてがみのふさ・壁画の袴。"},
}


# ================================================================ 武器（持ち方と大きさは流紋・霜銀と同じ）

def build_sword():
    m = JavaModel(PREFIX + "_sword", 64, 64)
    m.box("pommel", (7.3, -3.0, 7.3), (8.7, -1.6, 8.7), "pr_song")
    m.box("grip", (7.4, -1.6, 7.4), (8.6, 3.6, 8.6), "pr_plum", tags={"wrap": True})
    # アーチの鍔：横木と、下へおりる2本の柱・まん中の要石の結晶
    m.box("guard", (4.8, 4.6, 7.4), (11.2, 5.6, 8.6), "pr_gold")
    m.box("guard_l", (4.8, 3.2, 7.5), (5.8, 4.6, 8.5), "pr_gold")
    m.box("guard_r", (10.2, 3.2, 7.5), (11.2, 4.6, 8.5), "pr_gold")
    m.box("keystone", (7.4, 4.7, 7.1), (8.6, 5.9, 8.9), "pr_song")
    m.box("blade", (6.5, 5.6, 7.6), (9.5, 19.5, 8.4), "pr_stone", tags={"veins": True, "edge_bright": True})
    m.box("vein", (7.85, 6.5, 7.5), (8.15, 18.5, 8.5), "pr_gold")
    m.box("tip_0", (7.0, 19.5, 7.7), (9.0, 20.75, 8.3), "pr_stone", tags={"edge_bright": True})
    m.box("tip_1", (7.45, 20.75, 7.75), (8.55, 21.75, 8.25), "pr_stone")
    m.box("tip_2", (7.8, 21.75, 7.8), (8.2, 22.5, 8.2), "pr_gold")
    return m


def build_greatsword():
    m = JavaModel(PREFIX + "_greatsword", 64, 64)
    m.box("tassel", (7.5, -7.5, 7.5), (8.5, -5.5, 8.5), "pr_mane")
    m.box("pommel", (6.9, -5.5, 6.9), (9.1, -3.0, 9.1), "pr_gold")
    m.box("grip", (7.4, -3.0, 7.4), (8.6, 7.4, 8.6), "pr_plum", tags={"wrap": True})
    m.box("guard", (4.0, 7.4, 6.9), (12.0, 9.4, 9.1), "pr_stone", tags={"edge_bright": True})
    m.box("guard_cap", (3.6, 9.4, 7.2), (12.4, 10.0, 8.8), "pr_gold")
    m.box("blade", (5.6, 10.0, 7.3), (10.4, 27.0, 8.7), "pr_stone", tags={"veins": True, "edge_bright": True})
    # 根もとのアーチの窓（金の柱と横木）と、中の歌声の結晶
    m.box("win_l", (6.4, 11.0, 7.15), (7.0, 15.0, 8.85), "pr_gold")
    m.box("win_r", (9.0, 11.0, 7.15), (9.6, 15.0, 8.85), "pr_gold")
    m.box("win_top", (6.4, 15.0, 7.15), (9.6, 15.6, 8.85), "pr_gold")
    m.box("win_gem", (7.0, 11.2, 7.2), (9.0, 15.0, 8.8), "pr_song")
    m.box("vein", (7.85, 16.5, 7.2), (8.15, 25.5, 8.8), "pr_gold")
    m.box("tip_0", (6.3, 27.0, 7.4), (9.7, 28.5, 8.6), "pr_stone", tags={"edge_bright": True})
    m.box("tip_1", (7.1, 28.5, 7.5), (8.9, 29.75, 8.5), "pr_stone")
    m.box("tip_2", (7.7, 29.75, 7.7), (8.3, 30.5, 8.3), "pr_gold")
    return m


def build_staff():
    m = JavaModel(PREFIX + "_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.5, 8.6), "pr_gold")
    m.box("shaft", (7.6, -6.5, 7.6), (8.4, 15.5, 8.4), "pr_stone", tags={"veins": True})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "pr_plum", tags={"wrap": True})
    for k, y in enumerate((-5.0, 7.0, 12.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "pr_gold")
    # 先：金のアーチ（台・2本の柱・横木・要石）と、その中の歌声の結晶
    m.box("base", (5.2, 15.5, 7.4), (10.8, 16.5, 8.6), "pr_gold")
    m.box("post_l", (5.2, 16.5, 7.5), (6.2, 22.0, 8.5), "pr_gold")
    m.box("post_r", (9.8, 16.5, 7.5), (10.8, 22.0, 8.5), "pr_gold")
    m.box("lintel", (5.2, 22.0, 7.5), (10.8, 23.0, 8.5), "pr_gold", tags={"base": 4.5})
    m.box("keystone", (7.4, 23.0, 7.4), (8.6, 24.0, 8.6), "pr_stone")
    m.box("gem", (7.0, 17.5, 7.0), (9.0, 21.0, 9.0), "pr_song")
    return m


def build_bell_staff():
    m = JavaModel(PREFIX + "_bell_staff", 64, 64)
    m.box("foot", (7.4, -8.0, 7.4), (8.6, -6.0, 8.6), "pr_gold")
    m.box("shaft", (7.6, -6.0, 7.6), (8.4, 16.0, 8.4), "pr_stone", tags={"veins": True})
    m.box("grip", (7.25, 0, 7.25), (8.75, 6, 8.75), "pr_white", tags={"wrap": True})
    for k, y in enumerate((-4.0, 7.0, 12.0)):
        m.box(f"ring_{k}", (7.3, y, 7.3), (8.7, y + 0.7, 8.7), "pr_gold")
    # 先：小さな鐘楼（台・四隅の柱・金の丸屋根と結晶のてっぺん）と、中で揺れる藤色の鈴・台から下がるたてがみの房
    m.box("floor", (5.5, 16.0, 5.5), (10.5, 17.0, 10.5), "pr_stone", tags={"edge_bright": True})
    for k, (x, z) in enumerate(((5.5, 5.5), (9.5, 5.5), (5.5, 9.5), (9.5, 9.5))):
        m.box(f"pillar_{k}", (x, 17.0, z), (x + 1.0, 21.0, z + 1.0), "pr_stone")
    m.box("roof_0", (5.0, 21.0, 5.0), (11.0, 22.0, 11.0), "pr_gold")
    m.box("roof_1", (6.0, 22.0, 6.0), (10.0, 23.0, 10.0), "pr_gold", tags={"base": 4.5})
    m.box("roof_2", (7.2, 23.0, 7.2), (8.8, 24.2, 8.8), "pr_gold")
    m.box("finial", (7.6, 24.2, 7.6), (8.4, 25.0, 8.4), "pr_song")
    m.box("hanger", (7.7, 20.0, 7.7), (8.3, 21.0, 8.3), "pr_gold")
    m.box("bell", (7.0, 18.4, 7.0), (9.0, 20.0, 9.0), "pr_song")
    m.box("bell_lip", (6.8, 17.9, 6.8), (9.2, 18.4, 9.2), "pr_song")
    m.box("tassel_l", (5.6, 13.5, 7.6), (6.4, 16.0, 8.4), "pr_mane")
    m.box("tassel_r", (9.6, 13.5, 7.6), (10.4, 16.0, 8.4), "pr_mane")
    return m


def build_bow():
    """腕と弦の形は流紋の弓と同じ（持ち方の決まり。弦は +x の側）。祈り石の腕（金の筋）と、弭の金のたてがみの房。"""
    m = JavaModel(PREFIX + "_bow", 64, 64)
    m.box("grip", (7.0, 0, 7.2), (8.8, 5, 8.8), "pr_plum", tags={"wrap": True})
    m.box("rest_gem", (8.8, 2.0, 7.5), (9.4, 3.0, 8.5), "pr_song")
    segs = ((5, 9, 8.0), (9, 13, 8.6), (13, 16.5, 9.4), (16.5, 19, 10.3))
    for k, (y0, y1, x) in enumerate(segs):
        m.box(f"upper_{k}", (x - 0.6, y0, 7.4), (x + 0.6, y1, 8.6), "pr_stone", tags={"veins": True})
        m.box(f"lower_{k}", (x - 0.6, -y1 + 5, 7.4), (x + 0.6, -y0 + 5, 8.6), "pr_stone", tags={"veins": True})
    for k, y in enumerate((9.0, -4.0)):
        m.box(f"band_{k}", (8.0, y, 7.2), (10.0, y + 1.0, 8.8), "pr_gold")
    m.box("tip_top", (9.9, 19.0, 7.5), (11.1, 20.2, 8.5), "pr_gold")
    m.box("tip_bottom", (9.9, -15.2, 7.5), (11.1, -14.0, 8.5), "pr_gold")
    m.box("tassel_top", (11.1, 16.4, 7.7), (11.9, 19.6, 8.3), "pr_mane")
    m.box("tassel_bottom", (11.1, -14.6, 7.7), (11.9, -11.4, 8.3), "pr_mane")
    m.box("string", (BOW_STRING_X[0], -14.9, 7.88), (BOW_STRING_X[1], 19.9, 8.12), "pr_white")
    return m


def build_daggers():
    """大きさは流紋の双短剣と同じ。白い石の刃と、ふちの藤色の結晶・小さな鈴の形の鍔。"""
    m = JavaModel(PREFIX + "_daggers", 64, 64)
    m.box("pommel", (7.3, -2.6, 7.3), (8.7, -1.2, 8.7), "pr_song")
    m.box("grip", (7.35, -1.2, 7.35), (8.65, 4, 8.65), "pr_plum", tags={"wrap": True})
    m.box("guard", (5.8, 4.0, 7.3), (10.2, 4.9, 8.7), "pr_gold")
    m.box("bell_l", (5.2, 3.0, 7.6), (6.2, 4.0, 8.4), "pr_song")
    m.box("bell_r", (9.8, 3.0, 7.6), (10.8, 4.0, 8.4), "pr_song")
    for k, (x0, y0, x1, y1, z) in enumerate(((6.8, 4.9, 9.2, 9.5, 0.35), (7.1, 9.5, 8.9, 13.0, 0.32),
                                             (7.4, 13.0, 8.6, 15.75, 0.28), (7.7, 15.75, 8.3, 17.5, 0.22))):
        m.box(f"blade_{k}", (x0, y0, 8 - z), (x1, y1, 8 + z), "pr_stone", tags={"edge_bright": True})
    m.box("edge_gem", (6.5, 5.6, 7.75), (6.8, 10.0, 8.25), "pr_song")
    m.box("tip", (7.85, 17.5, 7.85), (8.15, 18.25, 8.15), "pr_gold")
    return m


def build_gauntlets():
    """腕の座標で作る（流紋の籠手と同じ。両手にはめる）。たてがみの口・葡萄色の布を巻いた拳・祈り石の板と藤色の結晶。"""
    m = JavaModel(PREFIX + "_gauntlets", 64, 64)
    m.box("cuff", (5.3, 4.0, 5.3), (10.7, 6.0, 10.7), "pr_mane")
    m.box("wrap", (5.6, 6.0, 5.6), (10.4, 10.4, 10.4), "pr_plum", tags={"wrap": True})
    m.box("thumb", (10.4, 7.0, 6.4), (11.3, 9.4, 8.4), "pr_plum")
    m.box("knuckles", (5.35, 9.4, 5.35), (10.65, 11.0, 10.65), "pr_stone", tags={"edge_bright": True})
    m.box("back_plate", (6.4, 6.8, 5.1), (9.6, 9.0, 5.6), "pr_stone", tags={"veins": True})
    m.box("gem", (7.5, 7.4, 4.8), (8.5, 8.4, 5.1), "pr_song")
    m.box("band", (5.45, 8.9, 5.45), (10.55, 9.4, 10.55), "pr_gold")
    return m


def build_shield():
    """上が丸い、神殿の扉の形の盾。表（+z）に金のふちと、アーチの窓の藤色の結晶・すその手をつなぐ人の列。裏に握り。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((-7.5, 4.0, 5.5), (4.0, 5.5, 5.0), (5.5, 6.5, 4.0), (6.5, 7.3, 2.75), (7.3, 7.8, 1.25))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "pr_stone", tags={"veins": True})
    m.box("rim_l", (-6.0, -7.5, 0.85), (-5.5, 4.0, 2.95), "pr_gold")
    m.box("rim_r", (5.5, -7.5, 0.85), (6.0, 4.0, 2.95), "pr_gold")
    m.box("rim_bottom", (-6.0, -8.0, 0.85), (6.0, -7.5, 2.95), "pr_gold")
    for k, (y0, y1, half) in enumerate(rows[1:]):
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "pr_gold")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "pr_gold")
    m.box("rim_top", (-1.25, 7.8, 0.9), (1.25, 8.3, 2.9), "pr_gold")
    # 表：アーチの窓（金の柱と横木）と藤色の結晶・すその人の列（金の帯に点）
    m.box("win_l", (-2.75, -1.5, 2.75), (-1.75, 4.0, 3.2), "pr_gold")
    m.box("win_r", (1.75, -1.5, 2.75), (2.75, 4.0, 3.2), "pr_gold")
    m.box("win_top", (-2.75, 4.0, 2.75), (2.75, 5.0, 3.2), "pr_gold")
    m.box("win_gem", (-1.75, -1.0, 2.75), (1.75, 3.75, 3.1), "pr_song")
    m.box("mural", (-5.0, -6.5, 2.75), (5.0, -5.5, 3.05), "pr_gold")
    for k, x in enumerate((-4.0, -2.0, 0.0, 2.0, 4.0)):
        m.box(f"figure_{k}", (x - 0.4, -5.5, 2.75), (x + 0.4, -4.7, 3.05), "pr_gold")
    # 裏：握り
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "pr_gold", tags={"base": 3.2})
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "pr_gold", tags={"base": 3.2})
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "pr_plum", tags={"wrap": True})
    return m


WEAPONS = (
    (build_sword, "sword", lambda: weapon_display("sword"), "祈り石の剣（ナイト）",
     "乳白色の刃と金の筋\nアーチの鍔と要石の藤色の結晶"),
    (build_greatsword, "greatsword", lambda: weapon_display("greatsword"), "祈り石の大剣（ナイト）",
     "柱のような幅の広い刃\n根もとのアーチの窓と藤色の結晶・たてがみの房"),
    (build_staff, "staff", lambda: weapon_display("staff"), "祈り石の杖（ウィザード）",
     "祈り石の柄の先に、金のアーチ\nその中の歌声の結晶"),
    (build_bell_staff, "bell_staff", lambda: phase6_display("bell_staff"), "祈り石の鈴杖（ヒーラー）",
     "杖の先の小さな鐘楼（柱と金の丸屋根）\n中の藤色の鈴・たてがみの房"),
    (build_bow, "bow", lambda: phase6_display("bow"), "祈り石の弓（アーチャー）",
     "祈り石の腕と金の筋・金の帯\n弭から下がるたてがみの房"),
    (build_daggers, "daggers", lambda: phase6_display("daggers"), "祈り石の双短剣（ローグ）",
     "白い石の刃とふちの藤色の結晶\n両はしに小さな鈴の鍔"),
    (build_gauntlets, "gauntlets", lambda: phase6_display("gauntlets"), "祈り石の籠手（モンク）",
     "たてがみの口と葡萄色の布の拳\n祈り石の板と藤色の結晶（両手にはめる）"),
)
SHIELD = (build_shield, PREFIX + "_shield", "祈り石の盾（ナイト）", "上が丸い神殿の扉の形・金のふち\nアーチの窓の藤色の結晶と人の列")


def palette():
    return [
        ("祈り石・金", [RAMPS["pr_stone"][i] for i in (2, 4, 6)] + [RAMPS["pr_gold"][i] for i in (2, 4, 5)]),
        ("歌声の結晶・葡萄色・白", [RAMPS["pr_song"][i] for i in (2, 4)] + [RAMPS["pr_plum"][i] for i in (2, 4)]
         + [RAMPS["pr_white"][4]]),
        ("たてがみ・甲虫の殻・革", [RAMPS["pr_mane"][3], RAMPS["pr_mane"][5], RAMPS["pr_beetle"][3], RAMPS["pr_beetle"][5],
                           RAMPS["pr_leather"][3], RAMPS["pr_leather"][5]]),
    ]


def main():
    import prayer_icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_prayer"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    title = "祈り石シリーズ（4階の工房の装備）／ 11月30日【補完】／ コモン・光らない ／ 128×128の絵"
    fga.run_armor(repo, out, SETS, PrayerArmorPainter, PREFIX, title, "コモン", 18, prayer_icons.icon, palette=palette(),
                  preview_only=preview_only)
    if preview_only:
        return
    fga.save_item_icons(repo, prayer_icons.ARMOR_NAMES, prayer_icons.icon)
    fga.run_weapons(repo, out, WEAPONS, SHIELD, PrayerWeaponPainter, prayer_icons.icon, CREDIT,
                    os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png"), "祈り石シリーズの武器と盾（4階）",
                    "コモン（工房で作る）・Lv18｜11月30日【補完】：乳白色の祈り石・金のアーチ・藤色の歌声の結晶・たてがみの房",
                    "コモン（工房で作る）・Lv18", palette=palette())


if __name__ == "__main__":
    main()
