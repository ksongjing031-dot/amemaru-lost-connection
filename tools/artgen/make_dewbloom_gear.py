"""露花シリーズ（17階「記憶の庭園」の職業ごとの装備。コモン）と、17階のボスのレア「庭守りの剪定鋏」の見た目（12月7日【補完】）。

  python3 tools/artgen/make_dewbloom_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（17階の記憶の庭園から）：庭の門と格子の**青さびの青銅**（くぼみに青緑のさび）・深い葉の緑の**七宝**（青銅の細い
仕切りが葉脈の形に走る）・記憶の花の**薔薇の紅**と**藤の紫**と**花びらのクリーム色**・葉と蔓の**緑**・葉先に宿る**記憶の露**。
16階の天輝シリーズ（白金・金・空色）・15階の星見シリーズ（黒い回路石・青緑）と見分けがつくよう、地の色を深い緑と青銅に、
光る色を露の淡い水色・記憶の花の桃色・花粉の金にした。防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・揺れる・咲く部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝薔薇剣：緑の七宝の刃に、青銅の蔓がらせんに巻きつく（葉先に露が灯る）。鍔は青銅の葉の形で、前に紅い薔薇がひとつ。
              振るうと薔薇がひらき、まん中が光る
              藤棚大剣：庭の藤棚の格子を写した、幅の広い刃（七宝の窓を青銅の格子で区切る）。両の横木から藤の房が下がって揺れ、
              房の先が光る。花びらが舞い落ちる
  ウィザード＝押花書（魔導書）：押し花をはさんだ緑の革の書（頁の押し花が光る）。上に大きな記憶の露（光の輪の泡）が浮かび、その中で
              小さな花が咲いては閉じる。まわりを花びらがめぐる
  ヒーラー  ＝鈴蘭杖：鈴蘭の茎を写した鈴杖。根もとを二枚の大きな葉がつつみ、上で茎がゆるく曲がって、白い鈴蘭の花が四つと
              つぼみが下がる（花の中に露が灯る）。花がかわるがわる揺れる
  アーチャー＝蔓弓：木の蔓と緑の蔓をより合わせた腕。腕の先で小さな花が咲き、葉がつく。弦は記憶の露をつないだ光る糸（露の玉が三つ）
  ローグ    ＝棘刃：薔薇の棘を写した、反りのある黒緑の刃（ふちが記憶の花の桃色に光る。背に小さな棘）。鍔は青銅の萼。
              刃のまわりから、紅い花びらがこぼれて舞い落ちる
  モンク    ＝牡丹拳：青銅と緑の七宝の籠手。手の甲に大きな牡丹のつぼみ（拳を振るうたびに、ひらいて、また閉じる）
庭守りの剪定鋏（エピック・モンク）は、ハナモリの大きな剪定鋏を拳に合わせて打ち直した籠手。拳の先に二枚の鋼の刃（ふちが露の色に
光る）が、いつもは小さく、振るうと大きく、花がひらくように開いて閉じる。手の甲に金の花冠（光る花粉の粒）がめぐる。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/dewbloom.md・docs/gear/rare_f17.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick, plane_uv, repeat  # noqa: E402
from make_halo_gear import seg_ring  # noqa: E402

CREDIT = "AMEMARU: 露花シリーズ（12月7日。tools/artgen/make_dewbloom_gear.py で生成）"
PREFIX = "dewbloom"
LEVEL = 68
RARE_LEVEL = 72


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 深い葉の緑の七宝（つやのある板）
    "db_enamel": ramp("#0C2418", "#123222", "#1A422E", "#24543C", "#30684C", "#427E60", "#5A9878"),
    # 庭の門と格子の青銅（光らない）と、くぼみの青緑のさび
    "db_bronze": ramp("#3A2610", "#523618", "#6C4822", "#88602E", "#A47A3E", "#BE9654", "#D6B474"),
    "db_patina": ramp("#1E4A44", "#286058", "#33766C", "#428C80", "#58A494", "#74BCA8", "#98D2C0"),
    # 記憶の花の色：薔薇の紅・藤の紫・花びらのクリーム色
    "db_rose": ramp("#4A0C1C", "#661428", "#842034", "#A22E44", "#BE4458", "#D6647A", "#EA8C9E"),
    "db_wisteria": ramp("#2E2448", "#3C3060", "#4C3E78", "#5E4E90", "#7462A8", "#8E7CC0", "#AE9CD8"),
    "db_cream": ramp("#7E7254", "#9C8F6E", "#B8AC8A", "#D2C7A6", "#E6DDC0", "#F3ECD6", "#FDF9EC"),
    # 葉と茎（17階の庭の葉と同じ色）・蔓の木
    "db_leaf": ramp("#1E3A18", "#284C20", "#335E2A", "#417236", "#548846", "#6C9E5C", "#8CB878"),
    "db_bark": ramp("#24160C", "#341F12", "#462A18", "#5A3820", "#70482A", "#885A36", "#A26E46"),
    # 記憶喰いの蝶の翅（17階の蝶と同じ色）・暮れの庭の色の布（ローグ）
    "db_moth": ramp("#4A3A5E", "#5E4C76", "#76638E", "#907EA8", "#AC9CC2", "#C8BCDA", "#E6DEF0"),
    "db_dusk": ramp("#140E18", "#1E1624", "#281E30", "#32283C", "#3E324A", "#4C3E5A", "#5C4C6C"),
    # 継ぎ目・目のすき間
    "db_ink": ramp("#0A0D0A", "#101410", "#161C17", "#1D241E", "#252E27", "#2E3830", "#38443A"),
    # 庭守りの花冠の金（光らない）
    "db_gold": ramp("#5A3E12", "#76541A", "#926A24", "#B08430", "#CAA046", "#E0BC6A", "#F2D898"),
    # 剪定鋏の鋼（明るい冷たい鋼）
    "db_steel": ramp("#343A42", "#4A525C", "#646E7A", "#808A98", "#A0AAB6", "#C2CAD4", "#E6ECF2"),
    # 棘の黒緑
    "db_thorn": ramp("#0C100C", "#141A14", "#1C241C", "#262F25", "#323C30", "#3E4A3C", "#4C5A4A"),
})
# 光る所の色（光の絵にそのまま写す）
DEW_GLOW = ramp("#4AA6B0", "#66BEC6", "#8AD4DA", "#B0E6EA", "#D6F4F6", "#F4FFFF")
BLOOM_GLOW = ramp("#B85486", "#CE6C9C", "#E088B2", "#EEA8C8", "#F8CCE0", "#FFEEF6")
POLLEN_GLOW = ramp("#A8842A", "#C69E3A", "#DEB854", "#F0D07C", "#FAE6AC", "#FFF8E2")
WIST_GLOW = ramp("#6A58A8", "#8270BE", "#9C8CD2", "#B8AAE2", "#D6CCF0", "#F2EEFC")


class DewbloomPaint:
    """露花シリーズの塗り方（防具と武器で共通）。"""

    def paint_db_enamel(self, c):
        """緑の七宝：つやのある深い緑（面の斜めにつやの筋）。cells で青銅の細い仕切り（まん中の葉脈と、斜め上へ分かれる脈）、
        trim／trim_top でふちを別の色に。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 3.6) + self.bevel(c, up=1.0, down=1.2) + (self.tex(c, 1711) - 0.5) * 0.16 \
            + (self.blob(c, 2.4, 1712) - 0.5) * 0.3
        if side and c.W >= 3 and c.H >= 3 and (c.i + c.j) % max(4, (c.W + c.H) // 2) == 1:
            tone += 0.6
        col = pick(RAMPS["db_enamel"], tone)
        inner = min(d.values())
        if tags.get("cells") and side and c.W >= 3 and c.H >= 3 and inner > 0:
            # 七宝の仕切り：まん中の葉脈と、4段ごとに斜め上へ分かれる脈（細く、少し暗い青銅）
            mid = (c.W - 1) / 2.0
            off = abs(c.i - mid)
            if (c.i == c.W // 2 and c.H >= 4) or (1.0 <= off <= mid - 0.4 and (c.j + off) % 4 < 0.6):
                col = pick(RAMPS["db_bronze"], 3.8 + (self.tex(c, 1713) - 0.5) * 0.4)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.2)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4)
        return col

    def paint_db_bronze(self, c):
        """青さびの青銅：面取りが明るい。くぼみ（面の内側の斑）に青緑のさび（rust でさびの量）。lines で彫りの線。"""
        tags = c.el.tags
        tone = tags.get("base", 4.0) + self.bevel(c, up=1.3, down=1.1) + (self.tex(c, 1721) - 0.5) * 0.3
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.7
        col = pick(RAMPS["db_bronze"], tone)
        d = c.edge_dist()
        inner = min(d.values())
        rust = self.blob(c, 1.6, 1722)
        if rust > tags.get("rust", 0.68) and (inner >= 1 or c.W <= 2 or c.H <= 2):
            col = pick(RAMPS["db_patina"], 3.4 + (rust - 0.68) * 5.0 + self.bevel(c, up=0.6, down=0.4))
        return col

    def paint_db_patina(self, c):
        tone = c.el.tags.get("base", 3.6) + self.bevel(c, up=1.0, down=0.8) + (self.tex(c, 1723) - 0.5) * 0.3
        return pick(RAMPS["db_patina"], tone)

    def petal(self, c, ramp_name, base):
        """花びら：ふちが明るい（光を透かす）。vein で、まん中の筋が暗い。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d.values())
        tone = tags.get("base", base) + self.bevel(c, up=0.9, down=1.0) + (self.tex(c, 1731) - 0.5) * 0.22
        if edge == 0 and c.W > 1 and c.H > 1:
            tone += 0.45
        if tags.get("vein") and c.face.d not in ("up", "down") and c.W >= 3 and c.i == c.W // 2 and edge > 0:
            tone -= 0.7
        return pick(RAMPS[ramp_name], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・lapel・pleats・toe_split・wrap（天輝シリーズと同じ印）と、leaves（すその葉の刺繍）・
        petals（すその花びらの刺繍）。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 1751) - 0.5) * 0.16 + (self.blob(c, 2.0, 1752) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("leaves") and side and c.W >= 3 and c.H >= 4:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            if d["bottom"] == 0 or (d["bottom"] == 1 and ui % 3 != 1) or (d["bottom"] == 2 and ui % 3 == 0):
                col = pick(RAMPS["db_leaf"], 3.4 + 0.6 * d["bottom"] + (self.tex(c, 1753) - 0.5) * 0.3)
        if tags.get("petals") and side and c.W >= 3 and c.H >= 4:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            if d["bottom"] == 1 and ui % 3 == 1:
                col = pick(RAMPS[tags["petals"]], 4.6)
            elif d["bottom"] == 0:
                col = pick(RAMPS["db_leaf"], 3.2)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4 + (self.tex(c, 1754) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4 + (self.tex(c, 1755) - 0.5) * 0.3)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 4.0))
        return col

    def paint_db_rose(self, c):
        if c.el.tags.get("cloth"):
            return self.cloth(c, "db_rose", c.el.tags.get("base", 3.2))
        return self.petal(c, "db_rose", 3.8)

    def paint_db_wisteria(self, c):
        if c.el.tags.get("petal"):
            return self.petal(c, "db_wisteria", 4.2)
        return self.cloth(c, "db_wisteria", c.el.tags.get("base", 3.4))

    def paint_db_cream(self, c):
        if c.el.tags.get("petal"):
            return self.petal(c, "db_cream", 4.8)
        return self.cloth(c, "db_cream", c.el.tags.get("base", 4.6))

    def paint_db_leaf(self, c):
        """葉：まん中の葉脈が明るく、斜めの脈が少し暗い（長い向きにそって）。vein を False にすると茎（筋なし）。cloth で布。"""
        tags = c.el.tags
        if tags.get("cloth"):
            return self.cloth(c, "db_leaf", tags.get("base", 3.2))
        tone = tags.get("base", 3.6) + self.bevel(c, up=0.9, down=1.0) + (self.tex(c, 1741) - 0.5) * 0.2
        side = c.face.d not in ("up", "down")
        if tags.get("vein", True) and side and max(c.W, c.H) >= 3:
            tall = c.H >= c.W
            along = c.j if tall else c.i
            across = c.i if tall else c.j
            mid = ((c.W if tall else c.H) - 1) / 2.0
            if abs(across - mid) < 0.6:
                tone += 0.8
            elif (along + abs(across - mid)) % 3 < 1:
                tone -= 0.35
        return pick(RAMPS["db_leaf"], tone)

    def paint_db_bark(self, c):
        """蔓の木：twist で、より合わせた斜めの筋。wrap で巻いた握り。ほかは縦の木目。"""
        tags = c.el.tags
        tone = tags.get("base", 3.2) + self.bevel(c, up=0.8, down=0.9) + (self.tex(c, 1761) - 0.5) * 0.3 + self.wrap(c)
        side = c.face.d not in ("up", "down")
        if tags.get("twist") and side:
            k = (c.i + c.j) % 3
            tone += -0.8 if k == 0 else (0.3 if k == 1 else 0.0)
        elif side and not tags.get("wrap") and c.i % 2 == 0 and self.tex(c, 1762) > 0.45:
            tone -= 0.35
        return pick(RAMPS["db_bark"], tone)

    def paint_db_moth(self, c):
        """蝶の翅：ふち（上と横）が暗い帯、こまかい鱗粉のざらつき。eyespot で、まん中に目玉の紋（明るい点と暗い輪）。cloth で布。"""
        tags = c.el.tags
        if tags.get("cloth"):
            return self.cloth(c, "db_moth", tags.get("base", 4.0))
        tone = tags.get("base", 4.2) + self.bevel(c, up=0.8, down=0.9) + (self.tex(c, 1771) - 0.5) * 0.35
        d = c.edge_dist()
        if c.face.d not in ("up", "down") and c.W >= 3 and c.H >= 3:
            if d["top"] == 0 or d["left"] == 0 or d["right"] == 0:
                tone -= 0.8
            if tags.get("eyespot") and c.W >= 4 and c.H >= 4:
                r = math.hypot(c.i - (c.W - 1) / 2.0, c.j - (c.H - 1) / 2.0)
                if r < 0.8:
                    tone = 5.8
                elif r < 1.6:
                    tone = 1.6
        return pick(RAMPS["db_moth"], tone)

    def paint_db_dusk(self, c):
        return self.cloth(c, "db_dusk", c.el.tags.get("base", 3.4))

    def paint_db_ink(self, c):
        tone = c.el.tags.get("base", 2.0) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1781) - 0.5) * 0.3
        return pick(RAMPS["db_ink"], tone)

    def paint_db_gold(self, c):
        """金（光らない）：面取りの明るさが強い。flower で前の面に花の形（まん中が明るく、十字の花びら、角が暗い）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.2) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 1791) - 0.5) * 0.3
        if tags.get("flower") and c.face.d not in ("up", "down") and c.W >= 3 and c.H >= 3:
            di, dj = abs(c.i - (c.W - 1) / 2.0), abs(c.j - (c.H - 1) / 2.0)
            if di < 0.6 and dj < 0.6:
                tone = 5.8
            elif di + dj < 1.6:
                tone = 4.8
            elif di > 0.6 and dj > 0.6:
                tone = 2.6
        return pick(RAMPS["db_gold"], tone)

    def paint_db_steel(self, c):
        """剪定鋏の鋼：明るい冷たい鋼。面の右のふち（刃）がとくに明るい。"""
        tags = c.el.tags
        d = c.edge_dist()
        tone = tags.get("base", 4.2) + self.bevel(c, up=1.4, down=1.2) + (self.tex(c, 1801) - 0.5) * 0.24
        if tags.get("edge") and c.face.d not in ("up", "down") and d[tags["edge"]] == 0:
            tone += 1.2
        return pick(RAMPS["db_steel"], tone)

    def paint_db_thorn(self, c):
        """棘の黒緑：暗く、つやのある面取り。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.4, down=1.0) + (self.tex(c, 1811) - 0.5) * 0.3
        return pick(RAMPS["db_thorn"], tone)

    # ---------------------------------------------------------------- 光る所（武器とエピック）

    def glow_tone(self, c, base, salt):
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        return c.el.tags.get("base", base) + inner * 0.9 + (self.tex(c, salt) - 0.5) * 0.4

    def paint_db_dew(self, c):
        """記憶の露（淡い水色の光）：まん中ほど明るい。"""
        return glow_pick(DEW_GLOW, self.glow_tone(c, 3.0, 1821))

    def paint_db_bloom(self, c):
        """記憶の花の光（桃色）。"""
        return glow_pick(BLOOM_GLOW, self.glow_tone(c, 2.8, 1822))

    def paint_db_pollen(self, c):
        """花粉の金の光。"""
        return glow_pick(POLLEN_GLOW, self.glow_tone(c, 3.0, 1823))

    def paint_db_wglow(self, c):
        """藤の房の先の光（淡い紫）。"""
        return glow_pick(WIST_GLOW, self.glow_tone(c, 2.8, 1824))

    def paint_db_page(self, c):
        """書の頁（クリーム色の紙）：stack で横の面に紙の重なりの線。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 4.8) + (self.tex(c, 1831) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.6 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["db_cream"], tone)

    def paint_db_pressed(self, c):
        """頁の上の、光る押し花（花のない所は透明。一頁に二つ）：金の芯と、まわりの四枚の花びら（桃色か藤色）と、下へのびる茎
        （露の色）。"""
        if c.face.d not in ("front", "back"):
            return None
        e = self.eid(c)
        for n in range(2):
            ci = 1 if (n + e) % 2 == 0 else c.W - 2
            cj = 1 + n * max(1, (c.H - 1) // 2)
            di, dj = c.i - ci, c.j - cj
            if di == 0 and dj == 0:
                return POLLEN_GLOW[4]
            if abs(di) + abs(dj) == 1:
                return BLOOM_GLOW[2] if (n + e) % 2 == 0 else WIST_GLOW[2]
            if di == 0 and dj == 2:
                return DEW_GLOW[1]
        return None


class DewbloomArmorPainter(DewbloomPaint, RyumonPaint, ArmorPainter):
    pass


class DewbloomWeaponPainter(DewbloomPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def sway(amp, period, length, phase=0.0, steps=8, axis=2):
    """length 秒のあいだ、period 秒で一往復する揺れ（phase は秒。回転の値）。"""
    frames = {}
    n = int(round(length / period * steps))
    for i in range(n + 1):
        t = length * i / n
        v = [0, 0, 0]
        v[axis] = round(amp * math.sin(2.0 * math.pi * (t + phase) / period), 3)
        frames["%.2f" % t] = v
    return {"rotation": frames}


def fall(k, count, period, drop=6.0, steps=6, swing=0.6, tilt=16.0):
    """k 番めの花びらの舞い落ち（period 秒で一回り。花びらごとに period/count 秒ずつずらす。ずらした花びらは、自分の一回りの
    終わりで、pre／post の飛びで、はじめの所へ戻る）。天輝の羽刃の羽根（make_skyglow_gear.drift）と同じ動き。"""
    t0 = period * k / count

    def vals(tau):
        f = tau / period
        pos = [round(swing * math.sin(f * 3.0 * math.pi), 3), round(-drop * f, 3), 0]
        rot = [0, 0, round(tilt * math.sin(f * 3.0 * math.pi + 0.8), 3)]
        sc = 1.0 if f <= 0.75 else max(0.05, 1.0 - (f - 0.75) / 0.25 * 0.95)
        return {"position": pos, "rotation": rot, "scale": [round(sc, 3)] * 3}

    out = {"position": {}, "rotation": {}, "scale": {}}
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


def twinkle(t, length, big=1.6, small=1.0, width=0.3):
    """t 秒に、ひととき大きく灯る（それ以外は small）。"""
    a, b = max(0.0, t - width), min(length, t + width)
    frames = {"0.0": [small] * 3}
    if a > 0.0:
        frames["%.2f" % a] = [small] * 3
    frames["%.2f" % t] = [big] * 3
    if b < length:
        frames["%.2f" % b] = [small] * 3
    frames["%.2f" % length] = [small] * 3
    return {"scale": frames}


def rose(w, bone, name, center, z_face, size=3, base=3.8, core=True, facing=-1):
    """外を向く小さな薔薇（size×size の面：まわりの花びら四枚と、少し奥の暗いまん中。core があれば、まん中に光る芯）。
    z_face は花の外の面の z、facing は向き（-1 は前〈-z〉、1 は裏〈+z〉）。"""
    cx, cy, _ = center
    h = size / 2.0
    z0 = z_face if facing < 0 else z_face - 1.0          # 花びらの箱の小さい側の z
    back = 0.2 if facing < 0 else -0.2                   # まん中と横の花びらは、少し奥へ
    w.box(bone, f"{name}_heart", (cx - 0.5, cy - 0.5, z0 + back), (1, 1, 1), "db_rose", inflate=-0.05, tags={"base": 2.2})
    w.box(bone, f"{name}_top", (cx - h, cy + 0.5, z0), (size, 1, 1), "db_rose", inflate=-0.04, tags={"base": base + 0.4})
    w.box(bone, f"{name}_bottom", (cx - h, cy - 1.5, z0), (size, 1, 1), "db_rose", inflate=-0.06, tags={"base": base - 0.3})
    w.box(bone, f"{name}_left", (cx - h, cy - 0.5, z0 + back / 2), (1, 1, 1), "db_rose", inflate=-0.03, tags={"base": base})
    w.box(bone, f"{name}_right", (cx + h - 1, cy - 0.5, z0 + back / 2), (1, 1, 1), "db_rose", inflate=-0.03,
          tags={"base": base + 0.2})
    if core:
        w.centered(bone, f"{name}_core", (cx, cy, z_face + 0.05 * facing), (1, 1, 1), "db_bloom", inflate=-0.3, glow=True,
                   tags={"base": 3.0})


SWORD_DEW = ((10.3, 10.4, 7.2), (5.7, 16.3, 7.2), (10.2, 19.4, 8.8))


def build_sword():
    """薔薇剣：緑の七宝の刃（青銅の仕切りが葉脈の形・両のふちは鋏のかけらの鋼）に、青銅の蔓がらせんに巻きつく（前は右上へ、
    裏は左上へ。ふちで裏へまわる）。蔓の葉の先に露が灯り、いつもは、ひとつずつ順に光る。鍔は青銅の葉の形の左右の腕と、前と裏に
    紅い薔薇（まん中に光る芯）。振るうと、薔薇がひらき（花びらが外へ）、芯と露が強く光る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("rose", (8, 5.0, 6.5), parent="root")
    w.bone("rose_back", (8, 5.0, 9.5), parent="root")
    for k, pos in enumerate(SWORD_DEW):
        w.bone(f"dew_{k}", pos, parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "db_bronze", inflate=-0.2, tags={"base": 4.2})
    w.box("root", "pommel_dew", (7.5, -3.6, 7.5), (1, 1, 1), "db_dew", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 5, 1), "db_bark", inflate=0.12, tags={"wrap": True, "base": 3.2})
    # 鍔：青銅のまん中と、葉の形の左右の腕（先が少し上がる）
    w.box("root", "guard", (7, 4, 7), (2, 2, 2), "db_bronze", inflate=-0.05, tags={"base": 4.4})
    for side, x, ang in (("l", 5.4, 16), ("r", 10.6, -16)):
        w.centered("root", f"quillon_{side}", (x, 4.9, 8), (3, 1, 1), "db_bronze", inflate=0.05, rot_deg=ang, axis="z",
                   tags={"base": 4.2, "rust": 0.6})
        w.centered("root", f"quillon_tip_{side}", (x + (-1.9 if side == "l" else 1.9), 5.6, 8), (1, 1, 1), "db_leaf", inflate=-0.1,
                   rot_deg=ang * 2, axis="z", tags={"base": 3.8})
    # 刃：緑の七宝（葉脈の仕切り）と、両のふちの鋼・切っ先
    w.box("root", "blade", (6.5, 6, 7.5), (3, 12, 1), "db_enamel", tags={"base": 3.6, "cells": True})
    w.box("root", "blade_up", (7, 18, 7.5), (2, 3, 1), "db_enamel", inflate=-0.04, tags={"base": 3.9})
    w.box("root", "tip", (7.5, 21, 7.5), (1, 2, 1), "db_steel", inflate=-0.1, tags={"base": 5.0})
    for side, x in (("l", 6.2), ("r", 9.8)):
        w.centered("root", f"edge_{side}", (x, 12.0, 8), (1, 12, 1), "db_steel", inflate=-0.36, tags={"base": 5.0})
    for side, x in (("l", 6.7), ("r", 9.3)):
        w.centered("root", f"edge_up_{side}", (x, 19.5, 8), (1, 3, 1), "db_steel", inflate=-0.38, tags={"base": 5.2})
    # 青銅の蔓（前は右上へ、裏は左上へ。ふちで裏へまわる）と葉
    for k, (y, z, ang) in enumerate(((8.6, 7.25, -45), (11.6, 8.75, 45), (14.6, 7.25, -45), (17.6, 8.75, 45))):
        w.centered("root", f"vine_{k}", (8, y, z), (1, 4, 1), "db_bronze", inflate=-0.27, rot_deg=ang, axis="z",
                   tags={"base": 4.4, "rust": 0.56})
        x_end = 9.8 if k % 2 == 0 else 6.2
        w.centered("root", f"vine_turn_{k}", (x_end, y + 1.4, 8), (1, 1, 1), "db_bronze", inflate=-0.2, tags={"base": 4.0})
    for k, (x, y, z, ang) in enumerate(((10.6, 10.0, 7.3, 30), (5.4, 15.9, 7.3, -30), (10.6, 19.0, 8.7, 30))):
        w.centered("root", f"leaf_{k}", (x - (0.4 if x > 8 else -0.4), y - 0.2, z), (2, 1, 1), "db_leaf", inflate=-0.08,
                   rot_deg=ang, axis="z", tags={"base": 3.8})
        dx, dy, dz = SWORD_DEW[k]
        w.centered(f"dew_{k}", f"dew_{k}", (dx, dy, dz), (1, 1, 1), "db_dew", inflate=-0.22, glow=True, tags={"base": 3.4})
    # 鍔の前と裏の紅い薔薇
    rose(w, "rose", "rose", (8, 5.0, 0), 6.0)
    rose(w, "rose_back", "rose_back", (8, 5.0, 0), 10.0, facing=1)
    breath = repeat({"x": {"scale": {"0.0": [1, 1, 1], "1.0": [1.08, 1.08, 1.08], "2.0": [1, 1, 1]}}}, 2.0, 2)["x"]
    idle = {"rose": breath, "rose_back": breath}
    for k in range(len(SWORD_DEW)):
        idle[f"dew_{k}"] = twinkle(0.6 + 1.2 * k, 4.0, big=1.7)
    bloom = {"scale": {"0.0": [1, 1, 1], "0.12": [1.45, 1.45, 1.45], "0.4": [1.35, 1.35, 1.35], "0.6": [1, 1, 1]}}
    use = {"rose": bloom, "rose_back": bloom}
    for k in range(len(SWORD_DEW)):
        use[f"dew_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.1": [1.9, 1.9, 1.9], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


RUNGS = (12.0, 16.0, 20.0, 24.0, 28.0)
CLUSTERS = ((2.9, 27.0), (13.1, 23.0), (2.9, 19.0), (13.1, 15.0))
GS_PETALS = ((2.9, 20.4, 8.7), (13.1, 16.4, 7.3), (2.9, 12.4, 7.3))


def build_greatsword():
    """藤棚大剣：庭の藤棚の格子を写した、幅の広い刃（緑の七宝の板を、青銅の格子〈両の横木・まん中の縦木・五段の横木〉で区切る。
    前と裏）。上は尖ったアーチと、光る藤の玉。両の横木から藤の房が下がり、かわるがわる揺れる（房の先が淡い紫に光る）。房から
    花びらが、ゆれながら舞い落ちる。鍔は藤棚の太い梁（青銅）と、両はしの葉。振るうと、房が大きく揺れて、花びらがはじける。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("gem", (8, 31.8, 8), parent="root")
    for k, (x, y) in enumerate(CLUSTERS):
        w.bone(f"cluster_{k}", (x, y, 8), parent="root")
    for k, pos in enumerate(GS_PETALS):
        w.bone(f"petal_{k}", pos, parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "db_bronze", inflate=-0.15, tags={"base": 4.2})
    w.box("root", "pommel_dew", (7.5, -5.6, 7.5), (1, 1, 1), "db_dew", inflate=-0.15, glow=True, tags={"base": 2.8})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "db_bark", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "db_bronze", inflate=-0.2)
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "db_bronze", inflate=-0.2)
    # 鍔：藤棚の梁と、両はしの葉
    w.box("root", "beam", (3.5, 7, 6.5), (9, 2, 3), "db_bronze", inflate=-0.05, tags={"base": 4.2, "lines": True})
    for side, x, ang in (("l", 2.6, 24), ("r", 13.4, -24)):
        w.centered("root", f"beam_leaf_{side}", (x, 8.3, 8), (2, 1, 1), "db_leaf", inflate=0.02, rot_deg=ang, axis="z",
                   tags={"base": 3.8})
    # 刃：七宝の板・両の横木・まん中の縦木（前と裏）・五段の横木・上のアーチ
    w.box("root", "panel", (5, 9, 7.5), (6, 20, 1), "db_enamel", tags={"base": 3.5})
    for side, x in (("l", 4), ("r", 11)):
        w.box("root", f"rail_{side}", (x, 9, 7.25), (1, 20, 1), "db_bronze", inflate=0.3, tags={"base": 4.0, "lines": True})
        w.box("root", f"rail_cap_{side}", (x, 29.3, 7.25), (1, 1, 1), "db_bronze", inflate=0.35, tags={"base": 4.8})
    for face, z in (("f", 6.95), ("b", 8.05)):
        w.box("root", f"mullion_{face}", (7.5, 9, z), (1, 20, 1), "db_bronze", inflate=-0.3, tags={"base": 4.4, "rust": 0.6})
        for k, y in enumerate(RUNGS):
            w.box("root", f"rung_{face}_{k}", (5, y - 0.5, z), (6, 1, 1), "db_bronze", inflate=-0.3, tags={"base": 4.4, "rust": 0.6})
    for k, (x0, wd, inf) in enumerate(((5.5, 5, 0.0), (6, 4, -0.03), (7, 2, -0.06))):
        w.box("root", f"arch_{k}", (x0, 29 + k, 7.5), (wd, 1, 1), "db_enamel", inflate=inf, tags={"base": 4.0 + 0.2 * k,
                                                                                                  "trim_top": "db_bronze"})
    w.centered("gem", "gem", (8, 31.8, 8), (1, 1, 1), "db_wglow", inflate=-0.05, glow=True, tags={"base": 3.4})
    # 藤の房（横木の外へ、上の留め具から下がる。上ほど明るく、先が光る）
    for k, (x, y) in enumerate(CLUSTERS):
        b = f"cluster_{k}"
        inward = 1 if x < 8 else -1
        w.centered(b, f"hook_{k}", (x + inward * 0.8, y + 0.4, 8), (2, 1, 1), "db_bronze", inflate=-0.2, tags={"base": 4.4})
        w.centered(b, f"raceme_{k}_0", (x, y - 1.0, 8), (2, 2, 2), "db_wisteria", inflate=0.05, tags={"petal": True, "base": 4.8})
        w.centered(b, f"raceme_{k}_1", (x, y - 2.8, 8), (2, 2, 2), "db_wisteria", inflate=-0.15, tags={"petal": True, "base": 4.2})
        w.centered(b, f"raceme_{k}_2", (x, y - 4.4, 8), (1, 2, 1), "db_wisteria", inflate=0.05, tags={"petal": True, "base": 3.6})
        w.centered(b, f"raceme_tip_{k}", (x, y - 5.6, 8), (1, 1, 1), "db_wglow", inflate=-0.12, glow=True, tags={"base": 3.0})
        w.centered(b, f"raceme_leaf_{k}", (x - inward * 0.6, y + 0.2, 8.6), (2, 1, 1), "db_leaf", inflate=-0.1,
                   rot_deg=inward * -28, axis="z", tags={"base": 3.6})
    for k, (x, y, z) in enumerate(GS_PETALS):
        w.centered(f"petal_{k}", f"petal_{k}", (x, y, z), (1, 1, 1), "db_wisteria", inflate=-0.1, rot_deg=30, axis="z",
                   tags={"petal": True, "base": 4.8})
    idle = {"gem": repeat({"x": {"scale": {"0.0": [1, 1, 1], "1.5": [1.5, 1.5, 1.5], "3.0": [1, 1, 1]}}}, 3.0, 2)["x"]}
    for k in range(len(CLUSTERS)):
        idle[f"cluster_{k}"] = sway(5.0, 3.0, 6.0, phase=0.75 * k)
    for k in range(len(GS_PETALS)):
        idle[f"petal_{k}"] = fall(k, len(GS_PETALS), 6.0, drop=7.0)
    use = {"gem": {"scale": {"0.0": [1, 1, 1], "0.12": [2.0, 2.0, 2.0], "0.7": [1, 1, 1]}}}
    for k, (x, _y) in enumerate(CLUSTERS):
        s = 1 if k % 2 == 0 else -1
        use[f"cluster_{k}"] = {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 18 * s], "0.3": [0, 0, -12 * s], "0.5": [0, 0, 6 * s],
                                            "0.7": [0, 0, 0]}}
    for k in range(len(GS_PETALS)):
        use[f"petal_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.15": [1.8, 1.8, 1.8], "0.7": [1, 1, 1]},
                             "position": {"0.0": [0, 0, 0], "0.15": [0, 1.4, 0], "0.7": [0, 0, 0]}}
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_grimoire():
    """押花書（杖から魔導書）：緑の革の表紙（青銅の角と背・裏に金の花の留め金）と、クリーム色の頁に光る押し花。本の上に、大きな
    記憶の露（淡い水色の光の、しずくの形の輪郭）が浮かんでゆっくり揺れ、その中で小さな花（金の芯・紅と藤の花びら・緑の茎）が
    咲いては閉じる。まわりを、花びらがめぐる。めくれる頁。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    sx, sy, sz = cx, cy + 9.0, cz
    w.bone("float", (sx, sy, sz))
    w.bone("dew", (sx, sy, sz), parent="float")
    w.bone("bud", (sx, sy - 0.2, sz), parent="float")
    w.bone("orbit", (sx, sy, sz), parent="float")
    # 表紙（裏が +z）と背・青銅の角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "db_leaf", tags={"cloth": True, "base": 2.8, "leaves": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "db_leaf", inflate=-0.02, tags={"cloth": True, "base": 2.8, "leaves": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "db_bronze", inflate=0.05, tags={"lines": True, "base": 4.0})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "db_bronze", inflate=0.06, tags={"base": 4.6})
    # 裏の金の花の留め金と、光る花粉
    w.centered("book", "clasp", (8, 8.5, 9.2), (3, 3, 1), "db_gold", inflate=-0.1, tags={"base": 4.4, "flower": True})
    w.centered("book", "clasp_pollen", (8, 8.5, 9.6), (1, 1, 1), "db_pollen", inflate=0.05, glow=True, tags={"base": 3.0})
    # 頁と、光る押し花
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "db_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "db_page", inflate=-0.02, tags={"stack": True})
    w.box("book", "pressed_l", (3, 4.5, 6.85), (5, 8, 0), "db_pressed", glow=True)
    w.box("book", "pressed_r", (8, 4.5, 6.85), (5, 8, 0), "db_pressed", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "db_page", tags={"base": 5.0})
    w.box("page", "turning_pressed", (8, 4.5, 6.88), (5, 8, 0), "db_pressed", glow=True)
    # 記憶の露：しずくの形の光の輪郭（下の丸い所と、上へすぼまる二本の線・先の光）。前と裏から見える
    for k, (px, py, ang) in enumerate(drop_outline(sx, sy, 2.6, 4.4)):
        w.centered("dew", f"dew_{k}", (px, py, sz), (1, 1, 1), "db_dew", inflate=-0.3, rot_deg=ang, axis="z", glow=True,
                   tags={"base": 2.8 + 0.4 * (k % 3 == 0)})
    w.centered("dew", "dew_tip", (sx, sy + 4.6, sz), (1, 1, 1), "db_dew", inflate=-0.2, glow=True, tags={"base": 3.6})
    # 露の中の小さな花（金の芯・紅の花びら四枚・うしろに藤の花びら四枚・緑の茎）
    w.centered("bud", "bud_core", (sx, sy - 0.2, sz), (1, 1, 1), "db_pollen", inflate=0.05, glow=True, tags={"base": 3.6})
    for k, (dx, dy) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
        w.centered("bud", f"bud_petal_{k}", (sx + dx, sy - 0.2 + dy, sz), (1, 1, 1), "db_rose", inflate=0.02,
                   tags={"base": 4.4})
    for k, (dx, dy) in enumerate(((0.8, 0.8), (-0.8, 0.8), (0.8, -0.8), (-0.8, -0.8))):
        w.centered("bud", f"bud_back_{k}", (sx + dx, sy - 0.2 + dy, sz + 0.4), (1, 1, 1), "db_wisteria", inflate=-0.1,
                   tags={"petal": True, "base": 4.6})
    w.centered("float", "stem", (sx, sy - 1.9, sz), (1, 2, 1), "db_leaf", inflate=-0.3, tags={"vein": False, "base": 3.8})
    w.centered("float", "stem_leaf", (sx + 0.8, sy - 2.2, sz), (2, 1, 1), "db_leaf", inflate=-0.2, rot_deg=-30, axis="z",
               tags={"base": 3.6})
    # まわりをめぐる花びら（水平の輪）
    for k in range(5):
        a = math.radians(72 * k)
        mat, tags = (("db_rose", {"base": 4.4}), ("db_cream", {"petal": True, "base": 5.0}),
                     ("db_wisteria", {"petal": True, "base": 4.6}))[k % 3]
        w.centered("orbit", f"orbit_petal_{k}", (sx + math.sin(a) * 3.9, sy - 0.6 + 0.5 * (k % 2), sz + math.cos(a) * 3.9), (1, 1, 1),
                   mat, inflate=-0.05, rot_deg=45, axis="y", tags=tags)
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    bloom = {"scale": {"0.0": [0.35, 0.35, 0.35], "1.0": [0.35, 0.35, 0.35], "2.0": [1, 1, 1], "4.0": [1, 1, 1],
                       "5.0": [0.35, 0.35, 0.35], "6.0": [0.35, 0.35, 0.35]}}
    idle = {"book": bob, "page": turn,
            "float": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.9, 0], "3.0": [0, 0, 0], "4.5": [0, 0.9, 0], "6.0": [0, 0, 0]}},
            "dew": sway(18.0, 6.0, 6.0, axis=1), "bud": bloom, "orbit": spin("y", 6.0, sign=-1)}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "float": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.6, 0], "0.7": [0, 0, 0]}},
        "dew": {"scale": {"0.0": [1, 1, 1], "0.15": [1.3, 1.3, 1.3], "0.7": [1, 1, 1]}},
        "bud": {"scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.5, 1.5], "0.7": [1, 1, 1]}},
        "orbit": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, -720, 0]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


def drop_outline(cx, cy, r, tip, step=0.95):
    """しずくの形の輪郭の点（前を向く面の上）：下の丸い所（cx, cy のまわり、半径 r。左右の上 30° まで）と、そこから
    (cx, cy + tip) へすぼまる二本の線。点ごとに (x, y, 線の向きの角度)。"""
    pts = []
    a0, a1 = 150.0, 390.0
    n = max(6, int(math.radians(a1 - a0) * r / step))
    for i in range(n + 1):
        a = math.radians(a0 + (a1 - a0) * i / n)
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r, math.degrees(a) + 90.0))
    for side in (-1, 1):
        sx, sy = cx + side * math.cos(math.radians(30.0)) * r, cy + math.sin(math.radians(30.0)) * r
        ex, ey = cx, cy + tip
        L = math.hypot(ex - sx, ey - sy)
        ang = math.degrees(math.atan2(ey - sy, ex - sx))
        m = max(2, int(L / step))
        for i in range(1, m):
            t = i / m
            pts.append((sx + (ex - sx) * t, sy + (ey - sy) * t, ang))
    return pts


ARC_C = (12.0, 20.0)
ARC_R = 4.0
BELLS = ((124.0, 0), (88.0, 0), (54.0, 1), (18.0, 2))
BUD_ANGLE = -30.0
# 花の大きさ（大・中・小）：(上, 胴, 下のふちの大きさ, 下のふちの inflate, 露の inflate)
BELL_SIZES = ((0.1, -0.05, (3, 1, 3), -0.2, -0.18), (0.0, -0.2, (3, 1, 3), -0.35, -0.24), (-0.1, -0.35, (2, 1, 2), -0.2, -0.3))


def arc_point(a_deg, r=ARC_R):
    a = math.radians(a_deg)
    return ARC_C[0] + math.cos(a) * r, ARC_C[1] + math.sin(a) * r


def build_bell_staff():
    """鈴蘭杖：鈴蘭の茎を写した鈴杖。緑の茎の柄（青銅の石突きと節・蔓の木を巻いた握り）の根もとを、二枚の大きな葉がつつむ。上で
    茎が右へゆるく曲がり、白い鈴蘭の花が四つと、先に小さなつぼみが下がる（下のふちが外へ反り、中に露が灯る）。花は、かわるがわる
    揺れる。振るうと、どの花も大きく揺れ、露が強く光る。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    points = []
    for k, (a, size) in enumerate(BELLS):
        px, py = arc_point(a)
        points.append((px, py, size))
        w.bone(f"bell_{k}", (px, py, 8), parent="root")
    bx, by = arc_point(BUD_ANGLE)
    w.bone("bud", (bx, by, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "db_bronze", inflate=-0.3, tags={"base": 4.2})
    w.box("root", "stem", (7.5, -6, 7.5), (1, 26, 1), "db_leaf", inflate=-0.02, tags={"vein": False, "base": 3.6})
    w.box("root", "node", (7, 7, 7), (2, 2, 2), "db_bronze", inflate=-0.3, tags={"base": 4.4})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "db_bark", inflate=-0.3, tags={"wrap": True, "base": 3.2})
    w.box("root", "collar", (7, 14.6, 7), (2, 2, 2), "db_bronze", inflate=-0.25, tags={"base": 4.2})
    # 根もとをつつむ二枚の大きな葉
    w.centered("root", "leaf_l", (6.7, 13.5, 8.2), (2, 9, 1), "db_leaf", inflate=0.02, rot_deg=8, axis="z", tags={"base": 3.6})
    w.centered("root", "leaf_r", (9.3, 14.6, 7.8), (2, 10, 1), "db_leaf", inflate=0.04, rot_deg=-10, axis="z", tags={"base": 4.0})
    # 右へ曲がる茎（短い棒を弧にならべる）
    steps = 9
    a0, a1 = 180.0, BUD_ANGLE
    seg = max(1, int(math.ceil(math.radians(a0 - a1) * ARC_R / steps * 1.2 + 0.5)))
    for k in range(steps):
        a = a0 + (a1 - a0) * (k + 0.5) / steps
        px, py = arc_point(a)
        w.centered("root", f"arch_{k}", (px, py, 8), (seg, 1, 1), "db_leaf", inflate=-0.22 - 0.01 * (k % 2), rot_deg=a + 90, axis="z",
                   tags={"vein": False, "base": 3.8})
    # 白い鈴蘭の花（花柄・ふくらんだ胴・外へ反る下のふち・中の露）
    for k, (px, py, size) in enumerate(points):
        b = f"bell_{k}"
        top_inf, body_inf, lip_size, lip_inf, dew_inf = BELL_SIZES[size]
        w.centered(b, f"pedicel_{k}", (px, py - 0.7, 8), (1, 1, 1), "db_leaf", inflate=-0.3, tags={"vein": False, "base": 3.8})
        w.centered(b, f"bell_top_{k}", (px, py - 1.3, 8), (1, 1, 1), "db_cream", inflate=top_inf, tags={"petal": True, "base": 5.2})
        w.centered(b, f"bell_body_{k}", (px, py - 2.3, 8), (2, 2, 2), "db_cream", inflate=body_inf,
                   tags={"petal": True, "base": 5.0})
        w.centered(b, f"bell_lip_{k}", (px, py - 3.35, 8), lip_size, "db_cream", inflate=lip_inf, tags={"petal": True, "base": 4.6})
        w.centered(b, f"bell_dew_{k}", (px, py - 3.8, 8), (1, 1, 1), "db_dew", inflate=dew_inf, glow=True, tags={"base": 3.4})
    w.centered("bud", "bud_stalk", (bx, by - 0.6, 8), (1, 1, 1), "db_leaf", inflate=-0.32, tags={"vein": False, "base": 3.8})
    w.centered("bud", "bud", (bx, by - 1.5, 8), (1, 2, 1), "db_cream", inflate=-0.05, tags={"petal": True, "base": 4.8})
    idle = {"bud": sway(6.0, 3.0, 6.0, phase=2.2)}
    for k in range(len(points)):
        idle[f"bell_{k}"] = sway(8.0, 3.0, 6.0, phase=0.55 * k)
    use = {"bud": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -20], "0.35": [0, 0, 14], "0.6": [0, 0, -5], "0.8": [0, 0, 0]}}}
    for k in range(len(points)):
        s = 1 if k % 2 == 0 else -1
        use[f"bell_{k}"] = {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 24 * s], "0.35": [0, 0, -16 * s], "0.6": [0, 0, 6 * s],
                                         "0.8": [0, 0, 0]},
                            "scale": {"0.0": [1, 1, 1], "0.15": [1.15, 1.15, 1.15], "0.8": [1, 1, 1]}}
    return w, anim(w.name, 6.0, idle, 0.8, use)


BOW_SEGS = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))
BEADS = (12.0, 2.5, -7.0)


def build_bow():
    """蔓弓：木の蔓（より合わせの筋）に、細い緑の蔓がからむ腕。ところどころに葉。腕の先で、小さな紅い花が咲く（金の芯が光る）。
    握りは蔓の木を巻き、青銅の輪。弦は記憶の露をつないだ光る糸で、露の玉が三つ（ほかの弓と同じ所）。花は息をするように
    ふくらみ、露の玉が順に光る。振るうと、腕がしなり、花が大きくひらく。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("bloom_u", (10.6, 21.2, 8), parent="upper")
    w.bone("bloom_l", (10.6, -16.2, 8), parent="lower")
    for k, y in enumerate(BEADS):
        w.bone(f"bead_{k}", (10.875, y, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "db_bark", inflate=-0.1, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "db_bronze", inflate=-0.05, tags={"base": 4.4})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "db_bronze", inflate=-0.05, tags={"base": 4.4})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "db_dew", inflate=-0.1, glow=True)
    # 腕：木の蔓（より合わせ）と、からむ緑の蔓・葉
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"vine_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "db_bark", inflate=0.2 - 0.01 * k, tags={"twist": True, "base": 3.4})
            w.centered(bone, f"tendril_{k}", (x - 1.25, yy + h / 2.0, 8.0), (1, h - 1, 1), "db_leaf", inflate=-0.24,
                       rot_deg=12 if bone == "upper" else -12, axis="z", tags={"vein": False, "base": 3.8})
    for bone, y, sign in (("upper", 11.0, 1), ("upper", 18.4, 1), ("lower", -6.0, -1), ("lower", -13.4, -1)):
        x = 8.7 if abs(y) < 12 else 9.6
        w.centered(bone, f"leaf_{bone}_{int(abs(y))}", (x - 1.9, y, 8.0), (2, 1, 1), "db_leaf", inflate=0.0,
                   rot_deg=sign * 32, axis="z", tags={"base": 3.8})
    # 腕の先の小さな花（紅の花びら四枚と、光る金の芯）
    for bone, y in (("bloom_u", 21.2), ("bloom_l", -16.2)):
        w.centered(bone, f"{bone}_core", (10.6, y, 8), (1, 1, 1), "db_pollen", inflate=0.05, glow=True, tags={"base": 3.6})
        for k, (dx, dy) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
            w.centered(bone, f"{bone}_petal_{k}", (10.6 + dx, y + dy, 8), (1, 1, 1), "db_rose", inflate=0.02, tags={"base": 4.2})
    # 露をつないだ光る弦（x 10.75〜11.0。ほかの弓と同じ所）と、露の玉
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "db_dew", inflate=-0.38, glow=True, tags={"base": 3.0})
    for k, y in enumerate(BEADS):
        w.centered(f"bead_{k}", f"bead_{k}", (10.875, y, 8), (1, 1, 1), "db_dew", inflate=-0.18, glow=True, tags={"base": 3.6})
    breath = {"scale": {"0.0": [1, 1, 1], "1.0": [1.15, 1.15, 1.15], "2.0": [1, 1, 1], "3.0": [1.15, 1.15, 1.15], "4.0": [1, 1, 1]}}
    idle = {"bloom_u": breath, "bloom_l": breath,
            "upper": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 1.0], "4.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -1.0], "4.0": [0, 0, 0]}}}
    for k in range(len(BEADS)):
        idle[f"bead_{k}"] = twinkle(0.6 + 1.2 * k, 4.0, big=1.8)
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -7], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 7], "0.5": [0, 0, 0]}},
           "bloom_u": {"scale": {"0.0": [1, 1, 1], "0.12": [1.6, 1.6, 1.6], "0.5": [1, 1, 1]}},
           "bloom_l": {"scale": {"0.0": [1, 1, 1], "0.12": [1.6, 1.6, 1.6], "0.5": [1, 1, 1]}}}
    for k in range(len(BEADS)):
        use[f"bead_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 2.0, 2.0], "0.5": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


THORN = ((5.0, 3, 0.0, 3), (8.0, 3, 0.3, 3), (11.0, 3, 0.75, 2), (14.0, 2, 1.3, 2), (16.0, 2, 1.9, 1))
DG_PETALS = ((5.0, 9.4, 7.2), (11.4, 12.4, 8.8), (5.6, 15.2, 8.9))


def build_daggers():
    """棘刃：薔薇の棘を写した、根もとが太く、先へ細く、右へ反った黒緑の刃（右のふちが記憶の花の桃色に光る）。刃の背（左）に、
    小さな棘が三つ。鍔は青銅の萼（左右へ反る二つの先）と、前の紅い花びら。刃のまわりから、紅い花びらがこぼれて、ゆれながら
    舞い落ちる（いつも三枚が順に）。振るうと、花びらがはじける。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    for k, pos in enumerate(DG_PETALS):
        w.bone(f"petal_{k}", pos, parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "db_bronze", inflate=-0.15, tags={"base": 4.2})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "db_bark", inflate=0.15, tags={"wrap": True, "base": 3.2})
    w.box("root", "calyx", (6, 3.8, 7), (4, 1, 2), "db_bronze", inflate=-0.15, tags={"base": 4.4})
    for side, x, ang in (("l", 5.4, 34), ("r", 10.6, -34)):
        w.centered("root", f"sepal_{side}", (x, 4.6, 8), (1, 2, 1), "db_bronze", inflate=-0.12, rot_deg=ang, axis="z",
                   tags={"base": 4.0, "rust": 0.55})
    w.box("root", "calyx_petal", (7.5, 3.5, 6.5), (1, 2, 1), "db_rose", inflate=0.02, tags={"base": 4.0})
    # 反った棘の刃（下から上へ、少しずつ右へ反る）と、右のふちの光・背の小さな棘
    for k, (y0, h, dx, wd) in enumerate(THORN):
        y_start = y0 - (0.6 if k else 0.0)
        tall = h + (1 if k else 0)
        x0 = 8 - wd / 2.0 + dx
        w.box("root", f"thorn_{k}", (x0, y_start, 7.5), (wd, tall, 1), "db_thorn", inflate=-0.1 - 0.03 * k,
              tags={"base": 2.8 + 0.15 * k})
        w.box("root", f"thorn_edge_{k}", (x0 + wd - 0.5, y_start, 7.0), (1, tall, 2), "db_bloom", inflate=-0.38, glow=True,
              tags={"base": 2.6})
    w.box("root", "tip", (9.4, 17.6, 7.5), (1, 1, 1), "db_thorn", inflate=-0.25, tags={"base": 4.0})
    for k, y in enumerate((6.6, 10.0, 13.2)):
        dx = THORN[min(len(THORN) - 1, int((y - 5.0) / 3.0))][2]
        wd = THORN[min(len(THORN) - 1, int((y - 5.0) / 3.0))][3]
        w.centered("root", f"spike_{k}", (8 - wd / 2.0 + dx - 0.3, y, 8), (1, 1, 1), "db_thorn", inflate=-0.18, rot_deg=45, axis="z",
                   tags={"base": 3.2})
    for k, (x, y, z) in enumerate(DG_PETALS):
        w.centered(f"petal_{k}", f"petal_{k}", (x, y, z), (1, 1, 1), "db_rose", inflate=-0.08, rot_deg=30, axis="z",
                   tags={"base": 4.4})
    idle = {f"petal_{k}": fall(k, len(DG_PETALS), 3.0) for k in range(len(DG_PETALS))}
    use = {}
    for k in range(len(DG_PETALS)):
        use[f"petal_{k}"] = {"position": {"0.0": [0, 0, 0], "0.15": [0, 1.2, 0], "0.5": [0, 0, 0]},
                             "scale": {"0.0": [1, 1, 1], "0.15": [1.7, 1.7, 1.7], "0.5": [1, 1, 1]}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


def peony(w, bone, center, z):
    """手の甲の牡丹：外の花びら五枚（bone_outer）・内の花びら三枚（bone_inner）・光る花粉の芯（bone）。"""
    cx, cy = center
    for k in range(5):
        a = 90 + 72 * k
        r = math.radians(a)
        w.centered(f"{bone}_outer", f"outer_{k}", (cx + math.cos(r) * 1.3, cy + math.sin(r) * 1.3, z), (2, 2, 1), "db_rose",
                   inflate=-0.08, rot_deg=a, axis="z", tags={"base": 3.8 + 0.1 * k})
    for k in range(3):
        a = 30 + 120 * k
        r = math.radians(a)
        w.centered(f"{bone}_inner", f"inner_{k}", (cx + math.cos(r) * 0.6, cy + math.sin(r) * 0.6, z - 0.45), (1, 2, 1), "db_rose",
                   inflate=-0.05, rot_deg=a + 90, axis="z", tags={"base": 4.8})
    w.centered(bone, "pollen", (cx, cy, z - 0.8), (1, 1, 1), "db_pollen", inflate=-0.1, glow=True, tags={"base": 3.6})


def build_gauntlets():
    """牡丹拳（腕の座標。Java 版の籠手と同じ。両手にはめる）：緑の七宝の甲（青銅の葉脈の仕切り）と、青銅の拳の板・手首の輪。
    手首の左右に葉。手の甲に、青銅の萼にのった大きな牡丹のつぼみ（外の花びら五枚・内の花びら三枚・光る花粉の芯）。いつもは、
    つぼみが息をするように少しだけふくらみ、外の花びらがゆっくり回る。拳を振るうたびに、つぼみが大きくひらいて、また閉じる。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("peony", (8, 7.9, 4.1), parent="root")
    w.bone("peony_outer", (8, 7.9, 4.1), parent="peony")
    w.bone("peony_inner", (8, 7.9, 4.1), parent="peony")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "db_bronze", inflate=0.25, tags={"base": 4.0, "lines": True})
    for side, x, ang in (("l", 5.0, -30), ("r", 11.0, 30)):
        w.centered("root", f"cuff_leaf_{side}", (x, 4.6, 8), (1, 2, 1), "db_leaf", inflate=-0.05, rot_deg=ang, axis="z",
                   tags={"base": 3.8})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "db_enamel", inflate=0.05, tags={"base": 3.6, "cells": True})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "db_enamel", inflate=-0.05, tags={"base": 3.8})
    w.box("root", "knuckle_band", (5.5, 9.0, 5.5), (5, 1, 5), "db_bronze", inflate=0.12, tags={"base": 4.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "db_bronze", inflate=0.2, tags={"base": 4.6, "lines": True})
    # 手の甲の青銅の萼と、牡丹
    w.box("root", "calyx", (6.5, 6.6, 4.6), (3, 3, 1), "db_bronze", tags={"base": 4.2, "rust": 0.6})
    peony(w, "peony", (8, 7.9), 4.1)
    w.centered("root", "dew", (11.6, 3.4, 8.4), (1, 1, 1), "db_dew", inflate=-0.2, glow=True, tags={"base": 3.4})
    idle = {"peony_outer": {"scale": {"0.0": [0.8, 0.8, 0.8], "2.0": [0.95, 0.95, 0.95], "4.0": [0.8, 0.8, 0.8]},
                            "rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 18], "4.0": [0, 0, 0]}},
            "peony_inner": {"scale": {"0.0": [0.9, 0.9, 0.9], "2.0": [1.05, 1.05, 1.05], "4.0": [0.9, 0.9, 0.9]}},
            "peony": repeat({"x": {"scale": {"0.0": [1, 1, 1], "1.0": [1.06, 1.06, 1.06], "2.0": [1, 1, 1]}}}, 2.0, 2)["x"]}
    use = {"peony_outer": {"scale": {"0.0": [0.85, 0.85, 0.85], "0.1": [1.45, 1.45, 1.45], "0.3": [1.3, 1.3, 1.3],
                                     "0.5": [0.85, 0.85, 0.85]},
                           "rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 72]}},
           "peony_inner": {"scale": {"0.0": [0.95, 0.95, 0.95], "0.1": [1.3, 1.3, 1.3], "0.5": [0.95, 0.95, 0.95]}},
           "peony": {"scale": {"0.0": [1, 1, 1], "0.08": [1.25, 1.25, 1.25], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "露花の薔薇剣（ナイト）",
     "緑の七宝の刃に、らせんに巻く青銅の蔓と葉\n葉先で順に灯る露・鍔の前の紅い薔薇（振るうとひらく）"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "露花の藤棚大剣（ナイト）",
     "藤棚の格子を写した刃（七宝の窓と青銅の格子）\n横木から下がって揺れる藤の房と、舞い落ちる花びら"),
    (build_grimoire, "staff", grimoire_display, "露花の押花書（ウィザード）",
     "緑の革の表紙と、頁に光る押し花・上に浮かぶ記憶の露\n露の中で咲いては閉じる小さな花・まわりをめぐる花びら"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "露花の鈴蘭杖（ヒーラー）",
     "鈴蘭の茎を写した鈴杖（根もとに二枚の大きな葉）\n曲がった茎から下がって揺れる白い鈴蘭の花と、中の露"),
    (build_bow, "bow", lambda: java_display("bow"), "露花の蔓弓（アーチャー）",
     "より合わせた蔓の腕と葉・腕の先で咲く紅い花\n露をつないだ光る弦と、順に光る露の玉"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "露花の棘刃（ローグ）",
     "薔薇の棘を写した、反りのある黒緑の刃（ふちが桃色に光る）\n背の小さな棘・青銅の萼・こぼれて舞い落ちる紅い花びら"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "露花の牡丹拳（モンク）",
     "緑の七宝の甲と青銅の拳・手首の葉\n手の甲の牡丹のつぼみ（振るうたびにひらく。両手にはめる）"),
)


# ================================================================ 17階のボスのレア「庭守りの剪定鋏」（エピック・モンク）

def build_shears():
    """庭守りの剪定鋏（腕の座標。両手にはめる）：庭師の手袋のような緑の布の手首（青銅の輪）と、青銅の甲・鋏の鋼の拳の板。拳の
    先に、ハナモリの剪定鋏を打ち直した二枚の鋼の刃（前の刃と裏の刃。合わせ目のふちが露の色に光る）と、金の要の鋲。いつもは
    刃が小さく開いて閉じ（ちょきん）、振るうと、花がひらくように大きく開いて、二度閉じる。手の甲に、金の花冠（金の輪と、光る
    花粉の粒）がゆっくりめぐり、まん中に金の花。"""
    w = Weapon("keeper_shears", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("blade_a", (8, 11.8, 8), parent="root")
    w.bone("blade_b", (8, 11.8, 8), parent="root")
    w.bone("crown", (8, 7.9, 4.3), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "db_leaf", inflate=0.3, tags={"cloth": True, "base": 3.2})
    w.box("root", "cuff_band", (5.5, 5.4, 5.5), (5, 1, 5), "db_bronze", inflate=0.32, tags={"base": 4.2})
    for side, x, ang in (("l", 4.9, -30), ("r", 11.1, 30)):
        w.centered("root", f"cuff_leaf_{side}", (x, 4.4, 8), (1, 2, 1), "db_leaf", inflate=-0.05, rot_deg=ang, axis="z",
                   tags={"base": 3.8})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "db_bronze", inflate=0.05, tags={"base": 4.0, "rust": 0.74})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "db_bronze", inflate=-0.05, tags={"base": 4.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "db_steel", inflate=0.15, tags={"base": 4.4})
    w.box("root", "hub", (7, 10.8, 7), (2, 2, 2), "db_steel", inflate=-0.1, tags={"base": 4.0})
    # 二枚の刃（前の刃 blade_a と裏の刃 blade_b。閉じているときは重なって一枚に見える）
    for bone, z, mid_x, edge_x in (("blade_a", 7.0, 7.15, 8.94), ("blade_b", 8.0, 6.85, 7.06)):
        w.box(bone, f"{bone}_base", (7.0, 11.4, z), (2, 3, 1), "db_steel", inflate=-0.06, tags={"base": 4.4})
        w.box(bone, f"{bone}_mid", (mid_x, 14.2, z), (2, 3, 1), "db_steel", inflate=-0.14, tags={"base": 4.6})
        w.box(bone, f"{bone}_tip", (7.5, 17.0, z), (1, 2, 1), "db_steel", inflate=-0.16, tags={"base": 5.0})
        w.box(bone, f"{bone}_edge", (edge_x - 0.5, 12.0, z - 0.5), (1, 5, 2), "db_dew", inflate=-0.38, glow=True,
              tags={"base": 3.0})
    # 金の要の鋲（前と裏）
    w.centered("root", "pivot_front", (8, 11.8, 6.6), (1, 1, 1), "db_gold", inflate=0.05, tags={"base": 4.8})
    w.centered("root", "pivot_glow", (8, 11.8, 6.25), (1, 1, 1), "db_pollen", inflate=-0.3, glow=True, tags={"base": 3.4})
    w.centered("root", "pivot_back", (8, 11.8, 9.4), (1, 1, 1), "db_gold", inflate=0.05, tags={"base": 4.6})
    # 手の甲の金の花冠と、まん中の金の花
    w.box("root", "crown_plate", (6.5, 6.4, 4.6), (3, 3, 1), "db_gold", inflate=-0.05, tags={"base": 4.2, "flower": True})
    seg_ring(w, "crown", "crown_ring", (8, 7.9, 4.3), 1.9, 10, plane="xy", mat="db_gold", glow=False, thick=0.55, base=4.6,
             lit_every=2, lit_mat="db_pollen")
    w.centered("crown", "crown_core", (8, 7.9, 4.0), (1, 1, 1), "db_pollen", inflate=0.05, glow=True, tags={"base": 3.6})
    snip = {"0.0": [0, 0, 0], "0.3": [0, 0, 10], "0.6": [0, 0, 0], "2.0": [0, 0, 0], "2.3": [0, 0, 10], "2.6": [0, 0, 0],
            "4.0": [0, 0, 0]}
    idle = {"blade_a": {"rotation": snip},
            "blade_b": {"rotation": {t: [0, 0, -v[2]] for t, v in snip.items()}},
            "crown": spin("z", 4.0)}
    cut = {"0.0": [0, 0, 0], "0.1": [0, 0, 34], "0.22": [0, 0, 0], "0.34": [0, 0, 28], "0.46": [0, 0, 0], "0.6": [0, 0, 0]}
    use = {"blade_a": {"rotation": cut},
           "blade_b": {"rotation": {t: [0, 0, -v[2]] for t, v in cut.items()}},
           "crown": {"scale": {"0.0": [1, 1, 1], "0.12": [1.6, 1.6, 1.6], "0.6": [1, 1, 1]},
                     "rotation": {"0.0": [0, 0, 0], "0.6": [0, 0, 180]}}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


RARE = (build_shears, "gauntlets", lambda: java_display("gauntlets"), "庭守りの剪定鋏（モンク）",
        "ハナモリの剪定鋏を打ち直した、二枚の鋼の刃の籠手\n振るうと花のようにひらいて閉じる刃・手の甲の金の花冠（エピック）")


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), DewbloomWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 薔薇兜：緑の七宝の兜（青銅の葉脈の仕切り）・青銅の面頬と目のすき間・頭の上の青銅の葉の稜線・右のこめかみに紅い薔薇と葉
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "db_enamel", inflate=1.0, tags={"base": 3.6, "cells": True})
    g.cube(H, "visor", (-3.5, 26.4, -5.35), (7, 2, 1), "db_bronze", tags={"base": 4.0})
    g.cube(H, "eye_slit", (-3.0, 26.9, -5.7), (6, 1, 1), "db_ink", inflate=-0.2, tags={"base": 1.4})
    g.cube(H, "crest", (-0.5, 32.4, -4), (1, 2, 8), "db_bronze", inflate=0.05, tags={"base": 4.4, "lines": True})
    for k, (z0, rx) in enumerate(((-5.2, 20), (-1.0, 0), (3.0, -20))):
        g.cube(H, f"crest_leaf_{k}", (-0.5, 33.0, z0), (1, 2, 3), "db_bronze", inflate=-0.05, rot=(rx, 0, 0),
               pivot=(0, 33.0, z0 + 1.5), tags={"base": 4.6, "rust": 0.6})
    g.cube(H, "rose_heart", (-6.3, 28.3, -1.5), (1, 1, 1), "db_rose", tags={"base": 2.4})
    g.cube(H, "rose", (-6.0, 27.3, -2.5), (1, 3, 3), "db_rose", inflate=0.12, tags={"base": 4.0})
    for k, (z0, rx) in enumerate(((-4.4, 24), (0.6, -24))):
        g.cube(H, f"rose_leaf_{k}", (-5.8, 27.6, z0), (1, 1, 2), "db_leaf", inflate=0.05, rot=(rx, 0, 0),
               pivot=(-5.3, 28.1, z0 + 1.0), tags={"base": 3.8})
    # 胸甲：緑の七宝（青銅の縁）・胸の金の花窓の印・青銅の襟と帯・草摺
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "db_enamel", inflate=1.0, tags={"base": 3.6, "cells": True, "trim": "db_bronze"})
    g.cube(B, "emblem", (-2, 16.5, -3.4), (4, 4, 1), "db_gold", tags={"base": 4.4, "flower": True})
    g.cube(B, "emblem_rim", (-2.5, 16.0, -3.25), (5, 5, 1), "db_bronze", inflate=-0.1, tags={"base": 4.2})
    g.cube(B, "neck_rim", (-4.5, 23.4, -3.5), (9, 1, 7), "db_bronze", inflate=-0.1, tags={"base": 4.2})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "db_bronze", inflate=-0.2, tags={"base": 3.8, "lines": True})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "db_enamel", tags={"base": 3.8, "trim": "db_bronze"})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "db_enamel", tags={"base": 3.6, "trim": "db_bronze"})
    # 腕：葉の緑の下着に、七宝の二の腕と小手・肩当て（七宝の板と、重なる青銅の葉）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "db_leaf", inflate=0.55, tags={"cloth": True, "base": 2.8})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "db_enamel", inflate=-0.3, tags={"base": 3.6})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "db_enamel", inflate=-0.3, tags={"base": 3.8, "trim": "db_bronze"})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "db_enamel", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 3.8, "cells": True, "trim": "db_bronze"})
    pair(g, RA, LA, "pauldron_leaf", (-10.0, 19.6, -2.0), (3, 2, 4), "db_bronze", rot=(0, 0, -26), pivot=(-5, 23, 0),
         tags={"base": 4.4, "rust": 0.6})
    # 脚甲：七宝と、青銅の葉の膝
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "db_enamel", inflate=0.6, tags={"base": 3.6})
    pair(g, RL, LL, "knee", (-3.0, 4.6, -3.1), (1, 4, 1), "db_bronze", rot=(0, 0, -18), pivot=(-2.5, 4.6, -2.6),
         tags={"base": 4.4, "lines": True})
    pair(g, RL, LL, "knee_2", (-2.0, 4.8, -3.0), (1, 3, 1), "db_bronze", rot=(0, 0, -34), pivot=(-1.5, 4.8, -2.5),
         tags={"base": 4.0, "lines": True})
    # 鉄靴：七宝と、青銅のつま先と底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "db_enamel", inflate=0.8, tags={"base": 3.5, "trim_top": "db_bronze"})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "db_bronze", inflate=-0.05, tags={"base": 3.4})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "db_bronze", inflate=0.05, tags={"base": 4.4})
    return g


HAT_FLOWERS = (("db_rose", (-5.4, 32.0, -2.6), 4.2), ("db_cream", (-2.6, 32.0, -5.4), 5.0), ("db_gold", (1.6, 32.0, -5.4), 4.6),
               ("db_wisteria", (4.4, 32.0, -2.0), 4.6), ("db_rose", (4.4, 32.0, 2.0), 4.0), ("db_cream", (-5.4, 32.0, 1.8), 4.8))


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 花帽：つばの広い藤色のとんがり帽子・葉の帯と、帯にさした色とりどりの花（17階の庭守りの帽子と同じく、花をさす）
    g.cube(H, "brim", (-6.5, 31, -6.5), (13, 1, 13), "db_wisteria", inflate=0.1, tags={"base": 3.0})
    g.cube(H, "crown", (-4, 32, -4), (8, 3, 8), "db_wisteria", inflate=0.3, tags={"base": 3.4})
    g.cube(H, "crown_1", (-3, 35, -3), (6, 2, 6), "db_wisteria", inflate=0.2, tags={"base": 3.6})
    g.cube(H, "crown_2", (-2, 37, -2), (4, 2, 4), "db_wisteria", inflate=0.1, tags={"base": 3.8})
    g.cube(H, "tip", (-1, 38.6, 0), (2, 2, 2), "db_wisteria", rot=(-24, 0, 0), pivot=(0, 38.6, 1), tags={"base": 4.0})
    g.cube(H, "band", (-4.5, 32, -4.5), (9, 1, 9), "db_leaf", inflate=0.35, tags={"cloth": True, "base": 3.2})
    for k, (mat, frm, base) in enumerate(HAT_FLOWERS):
        tags = {"base": base, "flower": True} if mat == "db_gold" else ({"petal": True, "base": base} if mat != "db_rose" else
                                                                       {"base": base})
        g.cube(H, f"flower_{k}", frm, (2, 2, 2), mat, inflate=0.05 - 0.02 * (k % 2), tags=tags)
    for k, (frm, ry) in enumerate((((-4.2, 32.2, -5.4), 20), ((3.4, 32.2, -4.0), -30), ((-1.0, 32.2, 4.6), 0))):
        g.cube(H, f"band_leaf_{k}", frm, (2, 1, 1), "db_leaf", inflate=0.02, rot=(0, ry, 0), pivot=(frm[0] + 1, frm[1], frm[2] + 0.5),
               tags={"base": 3.8})
    # 藤衣：藤色の長い上着（すその葉の刺繍）・クリーム色の花びらの襟・胸の紅い薔薇の留め具・青銅の帯
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "db_wisteria", inflate=0.75, tags={"base": 3.3})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "db_cream", inflate=0.3, tags={"petal": True, "base": 4.8})
    g.cube(B, "rose", (-1, 17.4, -3.05), (2, 2, 1), "db_rose", tags={"base": 4.0})
    pair(g, B, B, "lapel", (-3.2, 15, -3.05), (1, 7, 1), "db_cream", tags={"base": 4.8})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "db_bronze", inflate=0.12, tags={"base": 4.0})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "db_wisteria", tags={"base": 3.2, "leaves": True})
    g.cube(B, "tail_back", (-4, 6.5, 2.3), (8, 6, 1), "db_wisteria", tags={"base": 3.1, "leaves": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "db_wisteria", inflate=0.5, tags={"base": 3.3})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "db_cream", inflate=-0.4, tags={"petal": True, "base": 4.8})
    # 下衣：藤色と、すその葉の刺繍
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "db_wisteria", inflate=0.75, tags={"base": 3.2, "leaves": True})
    # 短靴：藤色と、青銅の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "db_wisteria", inflate=0.6, tags={"base": 3.3})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "db_bronze", tags={"base": 4.6})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 頭巾：クリーム色の頭巾・額の葉の緑の帯・額の鈴蘭の小枝（緑の茎と、白い小さな花三つ）
    hood(g, "db_cream", tags={"base": 4.6})
    g.cube(H, "band", (-4.5, 29.4, -5.3), (9, 1, 1), "db_leaf", tags={"cloth": True, "base": 3.4})
    g.cube(H, "sprig_stem", (-2.0, 30.0, -5.8), (4, 1, 1), "db_leaf", rot=(0, 0, 12), pivot=(0, 30.5, -5.3),
           tags={"vein": False, "base": 3.8})
    for k, x in enumerate((-1.8, -0.2, 1.4)):
        g.cube(H, f"lily_{k}", (x, 29.0 - 0.15 * k, -6.4), (1, 1, 1), "db_cream", inflate=0.1 - 0.03 * k,
               tags={"petal": True, "base": 5.4})
    g.cube(H, "sprig_leaf", (1.8, 29.8, -6.0), (2, 2, 1), "db_leaf", rot=(0, 0, -20), pivot=(2.3, 30.3, -5.5), tags={"base": 3.8})
    g.cube(H, "sprig_leaf_2", (-3.6, 29.6, -5.9), (2, 1, 1), "db_leaf", rot=(0, 0, 16), pivot=(-2.6, 30.1, -5.4), tags={"base": 3.6})
    # 法衣：クリーム色の長い法衣・葉の緑の帯・胸の鈴蘭の留め具・肩から前へ垂れる葉の緑のストール・背の金の花
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "db_cream", inflate=0.75, tags={"base": 4.8})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "db_cream", inflate=0.3, tags={"base": 4.5, "trim_top": "db_leaf"})
    g.cube(B, "sash", (-5, 11, -3.25), (10, 1, 6), "db_leaf", inflate=0.12, tags={"cloth": True, "base": 3.4})
    g.cube(B, "clasp", (-1.5, 19.0, -3.3), (3, 3, 1), "db_bronze", tags={"base": 4.2})
    g.cube(B, "clasp_lily", (-1.0, 18.2, -4.0), (2, 2, 1), "db_cream", inflate=0.02, tags={"petal": True, "base": 5.4})
    g.cube(B, "clasp_lily_lip", (-1.5, 17.7, -4.1), (3, 1, 1), "db_cream", inflate=-0.1, tags={"petal": True, "base": 5.0})
    g.cube(B, "clasp_leaf", (1.0, 18.2, -3.9), (1, 3, 1), "db_leaf", rot=(0, 0, -20), pivot=(1.5, 18.2, -3.4), tags={"base": 3.8})
    pair(g, B, B, "stole", (-3.7, 7.6, -3.35), (1, 15, 1), "db_leaf", inflate=0.05, tags={"cloth": True, "base": 3.6,
                                                                                         "trim": "db_cream"})
    pair(g, RA, LA, "shoulder_leaf", (-8.8, 21.8, -2.8), (5, 2, 5), "db_leaf", rot=(0, 0, -14), pivot=(-5, 23, 0),
         tags={"base": 3.8})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "db_cream", tags={"base": 4.5, "trim": "db_leaf"})
    g.cube(B, "back_flower", (-1.5, 18.0, 2.9), (3, 3, 1), "db_gold", tags={"base": 4.4, "flower": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "db_cream", inflate=0.5, tags={"base": 4.6})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "db_cream", inflate=-0.4, tags={"base": 4.4, "trim": "db_leaf"})
    # 裾：クリーム色と、すその緑
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "db_cream", inflate=0.75, tags={"base": 4.6})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "db_leaf", inflate=0.5, tags={"cloth": True, "base": 3.4})
    # 靴：クリーム色と、青銅の底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "db_cream", inflate=0.6, tags={"base": 4.4})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "db_bronze", inflate=0.05, tags={"base": 3.6})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 葉帽：緑の帽子と、葉を重ねたつば・右の横に一輪の紅い花と、長い葉
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "db_leaf", inflate=0.75, tags={"cloth": True, "base": 3.4})
    g.cube(H, "visor", (-4, 28.6, -6.6), (8, 1, 2), "db_leaf", tags={"base": 3.8})
    g.cube(H, "band", (-4.5, 30.4, -4.5), (9, 1, 9), "db_bronze", inflate=0.3, tags={"base": 4.0})
    for k, (L, rx, rz, z0, base) in enumerate(((7, -28, 10, -1.0, 4.0), (5, -14, 4, -2.4, 3.6))):
        g.cube(H, f"long_leaf_{k}", (-5.6 - 0.25 * k, 30.6, z0), (1, L, 2), "db_leaf", inflate=0.02 * k, rot=(rx, 0, rz),
               pivot=(-5.1 - 0.25 * k, 30.6, z0 + 1.0), tags={"base": base})
    g.cube(H, "flower", (-6.2, 30.4, 0.6), (2, 2, 2), "db_rose", inflate=0.05, tags={"base": 4.2})
    g.cube(H, "flower_heart", (-6.5, 31.0, 1.1), (1, 1, 1), "db_gold", tags={"base": 4.6})
    # 胴着：緑の胴着・肩をおおう花びらの肩掛け（クリーム色と紅の二段）・青銅の葉の留め具・木の矢筒と、葉の矢羽根
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "db_leaf", inflate=0.6, tags={"cloth": True, "base": 3.3})
    g.cube(B, "petal_collar", (-5, 21, -3), (10, 3, 6), "db_cream", inflate=0.3, tags={"petal": True, "base": 4.8})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "db_bark", tags={"base": 3.4})
    g.cube(B, "buckle", (-1, 10.8, -3.9), (2, 1, 1), "db_bronze", inflate=0.1, tags={"base": 4.6})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "db_bark", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 3.6})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "db_bronze", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "db_leaf", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.0})
    pair(g, RA, LA, "mantle_0", (-9, 21.4, -3), (6, 2, 6), "db_cream", rot=(0, 0, -14), pivot=(-5, 23, 0),
         tags={"petal": True, "base": 4.9})
    pair(g, RA, LA, "mantle_1", (-9, 19.8, -3), (6, 2, 6), "db_rose", rot=(0, 0, -22), pivot=(-5, 23, 0), tags={"base": 3.8})
    g.cube(B, "leaf_clasp", (-0.5, 16.2, -3.3), (1, 3, 1), "db_bronze", rot=(0, 0, -20), pivot=(0, 16.2, -2.8),
           tags={"base": 4.6, "lines": True})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "db_leaf", inflate=0.45, tags={"cloth": True, "base": 3.2})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "db_bark", inflate=-0.35, tags={"base": 3.6})
    # 脚絆：緑と、膝の青銅の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "db_leaf", inflate=0.45, tags={"cloth": True, "base": 3.1})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "db_bronze", tags={"base": 4.4})
    # 長靴：緑の長靴・木の底・足首の葉の飾り
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "db_leaf", inflate=0.7, tags={"cloth": True, "base": 2.9})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.6), (3, 2, 1), "db_bark", inflate=0.05, tags={"base": 3.6})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "db_bark", inflate=-0.1, tags={"base": 2.8})
    pair(g, RB, LB, "tuft", (-5.0, 3.8, -0.5), (1, 3, 2), "db_leaf", rot=(0, 0, 18), pivot=(-4.5, 3.8, 0.5), tags={"base": 3.9})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 蝶面：暮れの庭の色の頭巾・顔の下半分の布・目のまわりの、蝶の翅の形の面（白紫。目玉の紋）
    hood(g, "db_dusk", tags={"base": 3.0})
    g.cube(H, "face_cloth", (-4, 23.2, -5.15), (8, 3, 1), "db_dusk", tags={"base": 2.6})
    g.cube(H, "eyes", (-3.4, 26.6, -5.3), (7, 1, 1), "db_ink", tags={"base": 1.2})
    pair(g, H, H, "wing", (-5.6, 27.6, -5.6), (4, 4, 1), "db_moth", rot=(0, 0, -18), pivot=(-1.0, 27.6, -5.1),
         tags={"base": 4.4, "eyespot": True})
    pair(g, H, H, "wing_low", (-4.6, 24.6, -5.5), (3, 2, 1), "db_moth", rot=(0, 0, 14), pivot=(-1.0, 26.6, -5.0),
         tags={"base": 3.8})
    g.cube(H, "bridge", (-0.5, 25.8, -5.8), (1, 2, 1), "db_moth", tags={"base": 3.2})
    # 装束：暮れの庭の色の装束・背にたたんだ蝶の翅の肩掛け（目玉の紋）・胸を交差する木の帯・青銅の帯と、鱗粉の留め具・腰の袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "db_dusk", inflate=0.6, tags={"base": 3.3})
    g.cube(B, "mantle", (-5, 21, -3), (10, 3, 6), "db_dusk", inflate=0.35, tags={"base": 2.8, "trim": "db_moth"})
    for k, (x, rz) in enumerate(((-4.4, 10), (0.4, -10))):
        g.cube(B, f"back_wing_{k}", (x, 12.0, 2.9), (4, 9, 1), "db_moth", inflate=0.02 * k, rot=(-8, 0, rz),
               pivot=(x + 2.0, 21.0, 3.4), tags={"base": 4.2, "eyespot": True})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "db_bark", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.4})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "db_bark", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.4})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "db_bronze", inflate=0.05, tags={"base": 4.2})
    g.cube(B, "sash_clasp", (-1.5, 9.6, -4.0), (3, 3, 1), "db_moth", tags={"base": 4.6, "eyespot": False})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "db_bark", tags={"base": 3.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "db_dusk", inflate=0.45, tags={"base": 3.2})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "db_bronze", inflate=-0.35, tags={"base": 4.2})
    pair(g, RA, LA, "shoulder", (-9.4, 22.4, -2.5), (5, 1, 5), "db_moth", rot=(0, 0, -14), pivot=(-6.9, 22.9, 0),
         tags={"base": 4.0})
    # 細袴：暮れの色と、すねの青銅の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "db_dusk", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "db_bronze", tags={"base": 4.2})
    # 足袋：暮れの色と、花びらの布の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "db_dusk", inflate=0.6, tags={"toe_split": True, "base": 3.0})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "db_cream", inflate=-0.2, tags={"base": 4.0})
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：緑の鉢巻・右の横にさした一輪の紅い花と葉・うしろに垂れる二本の端（すそがクリーム色）
    g.cube(H, "band", (-4, 29.05, -4), (8, 1, 8), "db_leaf", inflate=1.05, tags={"cloth": True, "base": 3.4})
    g.cube(H, "flower", (-6.3, 29.0, -3.4), (2, 2, 2), "db_rose", inflate=0.05, tags={"base": 4.2})
    g.cube(H, "flower_heart", (-6.6, 29.5, -2.9), (1, 1, 1), "db_gold", tags={"base": 4.6})
    g.cube(H, "flower_leaf", (-5.9, 28.4, -1.4), (1, 1, 2), "db_leaf", rot=(-20, 0, 0), pivot=(-5.4, 28.9, -0.4), tags={"base": 3.8})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "db_leaf", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"cloth": True, "base": 3.4, "trim": "db_cream"})
    # 道着：クリーム色の道着（緑の打ち合わせ）・庭師の緑の前掛け（ポケットと、のぞく小さな剪定鋏）・緑の帯と、背の結び目
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "db_cream", inflate=0.6, tags={"lapel": "db_leaf", "lapel_tone": 3.4, "base": 4.6})
    g.cube(B, "apron", (-3.5, 6.0, -3.3), (7, 13, 1), "db_leaf", tags={"cloth": True, "base": 2.9, "trim": "db_bronze"})
    pair(g, B, B, "apron_strap", (-3.5, 19.0, -3.3), (1, 4, 1), "db_leaf", tags={"cloth": True, "base": 3.2})
    g.cube(B, "pocket", (-2.5, 9.0, -3.75), (5, 3, 1), "db_leaf", tags={"cloth": True, "base": 3.4, "trim_top": "db_bronze"})
    g.cube(B, "shears_handle", (0.6, 11.4, -3.95), (1, 2, 1), "db_bark", rot=(0, 0, -14), pivot=(1.1, 11.4, -3.45),
           tags={"base": 3.6})
    g.cube(B, "shears_blade", (0.9, 12.9, -3.95), (1, 2, 1), "db_steel", inflate=-0.1, rot=(0, 0, -14), pivot=(1.1, 11.4, -3.45),
           tags={"base": 4.6})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "db_leaf", inflate=-0.2, tags={"cloth": True, "base": 3.0})
    g.cube(B, "back_knot", (-1.5, 10.6, 2.9), (3, 2, 1), "db_leaf", inflate=0.15, tags={"cloth": True, "base": 3.6})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, 3.0), (1, 4, 1), "db_leaf", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, 3.5),
               tags={"cloth": True, "base": 3.4, "trim": "db_cream"})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "db_cream", inflate=0.45, tags={"base": 4.5, "trim": "db_leaf"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "db_leaf", inflate=0.4, tags={"cloth": True, "wrap": True, "base": 3.2})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "db_bronze", inflate=-0.05, tags={"base": 4.2})
    # 袴：緑の袴（ひだ）と、すその花びらの刺繍
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "db_leaf", inflate=0.8,
         tags={"cloth": True, "pleats": True, "base": 3.2, "petals": "db_rose"})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "db_cream", inflate=-0.05, tags={"base": 4.6})
    # 草鞋：青銅の底・緑の鼻緒と足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "db_bronze", inflate=-0.2, tags={"base": 3.8})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "db_leaf", tags={"cloth": True, "base": 3.6})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "db_leaf", inflate=-0.05, tags={"cloth": True, "base": 3.4})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "露花の重鎧（ナイト）",
               "pieces": (("薔薇兜", "head", PREFIX + "_knight_helm"), ("胸甲", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "緑の七宝の兜と、青銅の葉の稜線・\nこめかみの紅い薔薇と葉。\n胸の金の花窓の印の七宝の胸甲\n（青銅の縁）と、青銅の葉の肩当て。"},
    "wizard": {"build": build_wizard, "title": "露花の藤衣（ウィザード）",
               "pieces": (("花帽", "head", PREFIX + "_wizard_hat"), ("藤衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("短靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "藤色のとんがり帽子と、葉の帯に\nさした色とりどりの花。\nクリーム色の花びらの襟と、すそに\n葉の刺繍の藤色の衣・紅い薔薇。"},
    "healer": {"build": build_healer, "title": "露花の法衣（ヒーラー）",
               "pieces": (("頭巾", "head", PREFIX + "_healer_hood"), ("法衣", "chest", PREFIX + "_healer_robe"),
                          ("裾", "legs", PREFIX + "_healer_legwear"), ("靴", "feet", PREFIX + "_healer_shoes")),
               "note": "クリーム色の頭巾と、額の鈴蘭の\n小枝。葉の緑の帯と、胸の鈴蘭の\n留め具・肩から前へ垂れる緑の\nストール・背の金の花。"},
    "archer": {"build": build_archer, "title": "露花の胴着（アーチャー）",
               "pieces": (("葉帽", "head", PREFIX + "_archer_cap"), ("胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "葉のつばの緑の帽子と、横の\n一輪の紅い花・長い葉。\n肩をおおう花びらの肩掛け（二段）と\n木の矢筒・葉の矢羽根。"},
    "rogue": {"build": build_rogue, "title": "露花の装束（ローグ）",
              "pieces": (("蝶面", "head", PREFIX + "_rogue_mask"), ("装束", "chest", PREFIX + "_rogue_garb"),
                         ("細袴", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "暮れの庭の色の頭巾と、目の\nまわりの蝶の翅の形の面（目玉の紋）。\n背にたたんだ蝶の翅の肩掛けと、\n胸を交差する木の帯。"},
    "monk": {"build": build_monk, "title": "露花の道着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "一輪の紅い花をさした緑の鉢巻。\nクリーム色の道着に、庭師の緑の\n前掛け（ポケットに小さな剪定鋏）。\nすそに花びらの刺繍の緑の袴。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

class WindowPaint:
    """花窓盾の前の面：盾のまん中を中心に、金の芯・青銅の輪・紅と藤の花びらの窓（八枚）・青銅の輪・緑とクリーム色の外の窓。
    窓のあいだは青銅の細い桟。前のほかの面（横・裏）は青銅。"""

    def paint_db_window(self, c):
        if float(c.n[2]) < 0.6:
            return self.paint_db_bronze(c)
        x, y = float(c.p[0]), float(c.p[1])
        r = math.hypot(x, y)
        ang = (math.degrees(math.atan2(y, x)) + 360.0) % 360.0
        noise = (self.tex(c, 1841) - 0.5) * 0.3
        if r < 1.3:
            return pick(RAMPS["db_gold"], 5.2 + noise)
        if r < 2.0 or 4.3 <= r < 5.0:
            return pick(RAMPS["db_bronze"], 4.2 + noise)
        if r < 4.3:
            seg = ang / 45.0
            if seg - math.floor(seg) < 0.16:
                return pick(RAMPS["db_bronze"], 4.0 + noise)
            k = int(seg) % 2
            tone = 4.6 - (r - 2.0) * 0.35 + noise
            return pick(RAMPS["db_rose" if k == 0 else "db_wisteria"], tone)
        seg = (ang + 22.5) / 45.0
        if seg - math.floor(seg) < 0.12:
            return pick(RAMPS["db_bronze"], 4.0 + noise)
        k = int(seg) % 2
        return pick(RAMPS["db_enamel"], 4.0 + noise) if k == 0 else pick(RAMPS["db_cream"], 4.6 + noise)


class DewbloomShieldPainter(WindowPaint, DewbloomWeaponPainter):
    pass


def build_shield():
    """露花の花窓盾：庭の礼拝堂の花窓を写した、まるい盾（段を重ねた丸）。前の面いっぱいに花窓（WindowPaint）。青銅のふちと、
    まん中の金の芯の鋲・ふちの四つの葉。裏は青銅と、蔓の木を巻いた握り。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((5.6, 7.0, 3.0), (4.0, 5.6, 5.0), (-4.0, 4.0, 6.4), (-5.6, -4.0, 5.0), (-7.0, -5.6, 3.0))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "db_window")
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "db_bronze", tags={"base": 4.2})
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "db_bronze", tags={"base": 4.2})
    # 上と下のふち・段のふち（せまい段の外から、広い段のふちまで）
    m.box("rim_top", (-3.1, 7.0, 0.9), (3.1, 7.5, 2.9), "db_bronze", tags={"base": 4.6})
    m.box("rim_bottom", (-3.1, -7.5, 0.9), (3.1, -7.0, 2.9), "db_bronze", tags={"base": 3.8})
    for k, (y, narrow, wide) in enumerate(((5.6, 3.0, 5.0), (4.0, 5.0, 6.4), (-4.0, 5.0, 6.4), (-5.6, 3.0, 5.0))):
        y0, y1 = (y, y + 0.5) if y > 0 else (y - 0.5, y)
        for side, sign in (("l", -1), ("r", 1)):
            a, b = sign * (narrow - 0.1), sign * (wide + 0.1)
            m.box(f"rim_step_{side}_{k}", (min(a, b), y0, 0.9), (max(a, b), y1, 2.9), "db_bronze",
                  tags={"base": 4.6 if y > 0 else 3.8})
    m.box("boss", (-0.9, -0.9, 2.75), (0.9, 0.9, 3.25), "db_gold", tags={"base": 4.8, "flower": True})
    for k, (x, y) in enumerate(((0.0, 6.9), (0.0, -6.9), (-6.6, 0.0), (6.6, 0.0))):
        m.box(f"rim_leaf_{k}", (x - 0.6, y - 0.6, 2.8), (x + 0.6, y + 0.6, 3.2), "db_leaf", tags={"base": 3.8})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "db_bronze")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "db_bronze")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "db_bark", tags={"wrap": True})
    return m


def export_shield(repo):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(DewbloomShieldPainter(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "露花の花窓盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "庭の礼拝堂の花窓を写した、まるい盾\n紅と藤の花びらの窓・緑とクリーム色の外の窓・金の芯",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("七宝の緑・青銅・青さび", [RAMPS["db_enamel"][i] for i in (2, 4)] + [RAMPS["db_bronze"][i] for i in (3, 5)]
         + [RAMPS["db_patina"][3], RAMPS["db_patina"][5]]),
        ("露・記憶の花・花粉・藤（光る）", [DEW_GLOW[2], DEW_GLOW[4], BLOOM_GLOW[2], POLLEN_GLOW[3], WIST_GLOW[2], WIST_GLOW[4]]),
        ("薔薇・藤・クリーム色・葉・蔓・蝶", [RAMPS["db_rose"][4], RAMPS["db_wisteria"][4], RAMPS["db_cream"][5], RAMPS["db_leaf"][4],
                                         RAMPS["db_bark"][4], RAMPS["db_moth"][4]]),
    ]


def main():
    import dewbloom_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_dewbloom"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "露花シリーズ（17階の工房の装備）／ 12月7日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, DewbloomArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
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
    rows.append(export_shield(repo))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "露花シリーズの武器と盾（17階）",
                   "コモン（工房で作る）・Lv%d｜12月7日【補完】：11階からの武器は職業ごとに一段豪華な形（揺れる・咲く部品と光る露）" % LEVEL,
                   rows, palette=palette())
    rare[0]["rarity"] = "エピック（17階のボスのレア・3%%）・Lv%d" % RARE_LEVEL
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f17_sheet.png"), "17階のボスのレア（庭守りの剪定鋏）",
                   "エピック・Lv%d｜12月7日【補完】：庭守りの剪定鋏（モンク。攻撃が当たるたびに、与えたダメージの4%%だけ回復）"
                   % RARE_LEVEL, rare, palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", "rare_f17_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
