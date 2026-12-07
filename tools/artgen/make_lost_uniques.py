"""23章のユニーク装備のうち、まだなかった8つのモデル・動き・持ち物の絵（12月7日。Phase 8 その19の3の5）。

  python3 tools/artgen/make_lost_uniques.py <リポジトリ> [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only unbroken_spool,okaeri_bookmark,lucky_knot,rainbow_banner,observer_gaze_icon,first_page,pokka_rod,pokka_rod_cast,true_eye_loupe

Phase 0-A 23章（確定）の見た目：
  断ち切れぬ糸巻き（腕輪）：金色の糸が巻かれた古い糸巻きの形の腕輪。切っても糸が伸びる
  観測者のまなざし（杖）：星図を刻んだ水晶の杖、先端に七つの小さな光
  おかえりのしおり（お守り）：若草色のリボンのしおり、名簿の一頁がはさまっている
  ポッカの五十年竿（釣り竿）：飴色に油焼けした古い竿、糸が淡く光る
  幸運の結び目（お守り）：七色の糸で結ばれた結び目、面がサイコロのように光る
  真眼の拡大鏡（装飾師の道具）：三枚のレンズを重ねた真鍮の拡大鏡
  古代語の眼鏡「第一頁」（頭）：エルネストが三枚重ねている眼鏡の一番古い一枚
  虹橋の旗（背中の飾り）：風がなくてもなびく七色の旗

形の決め方【補完】（ユニークの決まり：専用のモデルと動き）：
  - 糸巻き：右の手首。古い木の糸巻きの鍔（つば）が上下に2枚、そのあいだに金色の糸の帯（かすかに光る）。外がわから、ほどけた糸の端が
    くるりと垂れ、ゆっくり伸びて縮む（切っても糸が伸びる）
  - しおり：左の腰。真鍮の小さな輪から、若草色のリボンで下げた紙のしおり（表に名前の行の細い線）。後ろに、もう一枚の古い紙
    （名簿の一頁）が少しずれてはさまる。リボンの端が2本、前に垂れる。ゆっくり揺れる
  - 結び目：左の腰。象牙色のサイコロの形の芯（面の目がかすかに光る）を、七色の糸の帯が三方向から結ぶ。下に七色の房。ゆっくり回る
  - 旗：背中の左。白金の漆の竿が腰から頭の上までのび、先に金の飾り。竿から体の右へ、七色の旗（赤・橙・黄・緑・青・藍・紫の横の帯）が
    3つに分かれてはためく（風がなくても、ずっと波打つ）。竿は背中の金具で留め、胸の前に小さな金の留め具
  - 杖：銀の石突き・紺の布を巻いた握り・星図を刻んだ水晶の柄（金の点と線）・真鍮の襟・水晶の頭。頭のまわりを、七つの小さな光が
    輪になってゆっくり回る（使うと、輪が広がって明るくなる）
  - 眼鏡：古い真鍮と鼈甲の丸い枠に、少し琥珀色の古いガラス（かすかに古代文字の光の点）。鼻の上の橋・つる・耳かけ。両方のつるの先から、
    首の後ろへ細い組紐がたるんで下がる（記録者の眼鏡〈13階〉の拡大鏡と鎖とは別の形）
  - 持ち物の絵（16×16。enhance_icons.py で32×32に）：それぞれの形。竿は、投げている間の絵（糸が下へ）も
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from make_gear_accessories import AccessoryPainter, armored, gcube, new_accessory  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES, H, pair, subset  # noqa: E402
from materials import hexc, hsh, pick, ramp  # noqa: E402

ASSETS = "src/main/resources/assets/amemaru"

LOCAL = {
    "lu_gold": ramp("#5A3E12", "#7A5618", "#9C7220", "#C0922E", "#DDB24A", "#F0CF74", "#FFF0B0"),
    "lu_wood": ramp("#2E1C10", "#422816", "#58361D", "#6E4626", "#865832", "#A06E42", "#BC8A58"),
    "lu_brass": ramp("#4A3410", "#6A4C18", "#8C6A24", "#AE8A36", "#CCA84E", "#E4C670", "#F6E2A0"),
    "lu_tortoise": ramp("#24120A", "#38200E", "#502C12", "#6A3A18", "#86501F", "#A26A2C", "#C08A44"),
    "lu_lens": ramp("#5C4A26", "#7A6436", "#9A8048", "#B89C5E", "#D2B87A", "#E8D39C", "#F8EAC4"),
    "lu_glyph": ramp("#8A6A20", "#B08A30", "#D2AE48", "#ECCC6A", "#FAE494", "#FFF3C2", "#FFFBEA"),
    "lu_ribbon": ramp("#3E5A1E", "#567828", "#6E9432", "#88AE40", "#A2C454", "#BCD86E", "#D6EA94"),
    "lu_paper": ramp("#8C7A5A", "#A6926C", "#BEAA80", "#D2C096", "#E2D2AA", "#EEE2C2", "#F8F2DE"),
    "lu_page": ramp("#6E5A3C", "#866E4A", "#9E865C", "#B49C70", "#C8B286", "#DAC69E", "#EADAB8"),
    "lu_ink": ramp("#1E1610", "#2C2018", "#3A2C22", "#4A3A2E", "#5C4A3C", "#705C4C", "#86705E"),
    "lu_pole": ramp("#6A5A3E", "#857356", "#A08E6E", "#BBA98A", "#D4C4A6", "#E8DCC2", "#F8F2E4"),
    "lu_crystal": ramp("#2E4A62", "#46667E", "#62869C", "#82A6BA", "#A4C4D4", "#C6DEEA", "#E8F4FA"),
    "lu_navy": ramp("#141A30", "#1E2644", "#283258", "#34406C", "#425084", "#56649A", "#6E7CB0"),
    "lu_silver": ramp("#3E4450", "#586070", "#76808E", "#97A0AC", "#B8C0CA", "#D6DCE3", "#F1F4F7"),
    "lu_ivory": ramp("#8A8070", "#A29884", "#BAB09A", "#D0C6B0", "#E2DAC6", "#F0EADA", "#FBF8EE"),
    "lu_cord": ramp("#2A1C14", "#3C281C", "#523626", "#684632", "#7E5840", "#966C50", "#B08664"),
}
#: 虹の七色（赤・橙・黄・緑・青・藍・紫）。それぞれ7段
RAINBOW = [
    ramp("#5A1414", "#7A1E1E", "#9C2828", "#C03636", "#DC4C4C", "#EE7070", "#FA9C9C"),
    ramp("#5E2E0C", "#804010", "#A25616", "#C46E20", "#E08A30", "#F0A858", "#FAC88A"),
    ramp("#5E500E", "#807014", "#A2901C", "#C4B026", "#E0CC3A", "#F0E064", "#FAF09C"),
    ramp("#174A1C", "#1F6626", "#2A8232", "#3A9E42", "#52BA58", "#7AD27C", "#A8E6A8"),
    ramp("#123A62", "#1A5084", "#2468A6", "#3282C4", "#48A0DC", "#70BCEC", "#A2D6F6"),
    ramp("#1C1A5A", "#28267C", "#36349C", "#4644BA", "#5C5AD2", "#7E7CE4", "#A8A6F2"),
    ramp("#40164E", "#58206C", "#722C8A", "#8E3AA8", "#AA52C2", "#C47AD8", "#DCA6EC"),
]


class LostPainter(AccessoryPainter):
    def _r(self, c, name, base=3.4, noise=0.3, up=1.2, down=1.0):
        tone = base + (self.tex(c, 7) - 0.5) * noise + self.bevel(c, up=up, down=down)
        return pick(LOCAL[name], tone)

    def paint_lu_gold(self, c):
        """金色の糸：斜めに巻いた糸の筋（2ピクセルごとに明るい筋）。"""
        tone = 4.3 + self.bevel(c, up=0.8, down=0.8) + (self.tex(c, 101) - 0.5) * 0.3
        if c.el.tags.get("thread") and (c.i + c.j) % 2 == 0:
            tone += 0.8
        return pick(LOCAL["lu_gold"], tone)

    def paint_lu_wood(self, c):
        tone = 3.0 + self.bevel(c, up=1.2, down=1.0) + (self.tex(c, 102) - 0.5) * 0.5
        if (c.i * 3 + c.j) % 5 == 0:
            tone -= 0.6
        return pick(LOCAL["lu_wood"], tone)

    def paint_lu_brass(self, c):
        tone = 4.0 + self.bevel(c, up=1.4, down=1.2) + (self.tex(c, 103) - 0.5) * 0.4
        if self.tex(c, 104) < 0.12:
            tone -= 1.0
        return pick(LOCAL["lu_brass"], tone)

    def paint_lu_tortoise(self, c):
        """鼈甲：濃い茶に、琥珀の斑。"""
        tone = 2.8 + self.bevel(c, up=1.2, down=1.0)
        if self.blob(c, 0.8, 105 + self.eid(c)) > 0.6:
            tone += 1.8
        return pick(LOCAL["lu_tortoise"], tone)

    def paint_lu_lens(self, c):
        tone = 4.2 + self.bevel(c, up=0.6, down=0.4) + (self.tex(c, 106) - 0.5) * 0.4
        if c.i == 0 and c.j == 0:
            tone += 1.5   # 光の点
        return pick(LOCAL["lu_lens"], tone) + (225,)

    def paint_lu_glyph(self, c):
        """レンズに重ねた、古代文字の光の点（表の面だけ。ほかは透明）。"""
        if not self.facing(c):
            return None
        if hsh(c.i, c.j, self.eid(c), 107) < 0.13:
            return pick(LOCAL["lu_glyph"], 3.6 + hsh(c.i, c.j, 108) * 1.4) + (200,)
        return None

    def paint_lu_ribbon(self, c):
        return self._r(c, "lu_ribbon", base=3.6)

    def paint_lu_paper(self, c):
        """紙：表と裏に、名前の行の細い線（1ピクセルおき。ところどころ途切れる）。"""
        tone = 4.6 + self.bevel(c, up=0.7, down=0.8) + (self.tex(c, 109) - 0.5) * 0.4
        if c.el.tags.get("lines") and abs(float(c.n[0])) > 0.6 and c.j % 2 == 1 and hsh(c.i, c.j, 110) > 0.25:
            return pick(LOCAL["lu_ink"], 4.0 + hsh(c.i, c.j, 111))
        return pick(LOCAL["lu_paper"], tone)

    def paint_lu_page(self, c):
        tone = 3.8 + self.bevel(c, up=0.7, down=0.8) + (self.tex(c, 112) - 0.5) * 0.5
        if abs(float(c.n[0])) > 0.6 and c.j % 2 == 0 and hsh(c.i, c.j, 113) > 0.4:
            return pick(LOCAL["lu_ink"], 3.0)
        return pick(LOCAL["lu_page"], tone)

    def paint_lu_pole(self, c):
        return self._r(c, "lu_pole", base=4.4, noise=0.2, up=1.0, down=1.2)

    def paint_lu_rainbow(self, c):
        """七色の帯（上から赤・橙・黄・緑・青・藍・紫）。旗の上のはしを y0 とする。"""
        y0 = c.el.tags.get("top", 34.0)
        band = int(max(0, min(6, math.floor((y0 - float(c.p[1])) / c.el.tags.get("band", 1.0)))))
        tone = 3.8 + self.bevel(c, up=0.8, down=0.8) + (self.tex(c, 114) - 0.5) * 0.4
        # 布の織り目：1ピクセルおきに少し暗い
        if (c.i + c.j) % 2 == 0:
            tone -= 0.3
        return pick(RAINBOW[band], tone)

    def paint_lu_thread7(self, c):
        """結び目の糸：部品ごとに七色のどれか（tags の color）。"""
        k = int(c.el.tags.get("color", 0)) % 7
        tone = 3.9 + self.bevel(c, up=0.9, down=0.9) + (0.5 if (c.i + c.j) % 2 == 0 else 0.0)
        return pick(RAINBOW[k], tone)

    def paint_lu_ivory(self, c):
        return self._r(c, "lu_ivory", base=4.4, noise=0.25)

    def paint_lu_pips(self, c):
        """サイコロの目（面ごとに1〜6。3×3のマス。ほかは透明。光る）。"""
        faces = {"north": 1, "south": 6, "east": 3, "west": 4, "up": 5, "down": 2}
        n = faces.get(c.face.d, 1)
        if c.W < 3 or c.H < 3:
            return None
        i = int(c.i * 3 / c.W)
        j = int(c.j * 3 / c.H)
        spots = {1: {(1, 1)}, 2: {(0, 0), (2, 2)}, 3: {(0, 0), (1, 1), (2, 2)}, 4: {(0, 0), (2, 0), (0, 2), (2, 2)},
                 5: {(0, 0), (2, 0), (1, 1), (0, 2), (2, 2)}, 6: {(0, 0), (0, 1), (0, 2), (2, 0), (2, 1), (2, 2)}}[n]
        if (i, j) in spots:
            return pick(LOCAL["lu_glyph"], 5.0)
        return None

    def paint_lu_crystal(self, c):
        """星図を刻んだ水晶：淡い青の結晶。面の斜めの線と、金の点（星）と、点をつなぐ線。"""
        tone = 3.8 + self.bevel(c, up=1.3, down=0.9) + (self.tex(c, 115) - 0.5) * 0.4
        if (c.i - c.j) % 4 == 0:
            tone += 0.8   # 面の線
        if c.el.tags.get("stars"):
            r = hsh(c.i, c.j, self.eid(c), 116)
            if r < 0.09:
                return pick(LOCAL["lu_glyph"], 5.0)
            if r < 0.16:
                return pick(LOCAL["lu_gold"], 4.0)
        return pick(LOCAL["lu_crystal"], tone)

    def paint_lu_star(self, c):
        return pick(LOCAL["lu_glyph"], 5.2 + self.bevel(c, up=0.6, down=0.6) * 0.5)

    def paint_lu_navy(self, c):
        tone = 3.0 + self.bevel(c, up=1.0, down=1.0)
        if c.el.tags.get("wrap") and c.j % 2 == 0:
            tone -= 0.8
        return pick(LOCAL["lu_navy"], tone)

    def paint_lu_silver(self, c):
        return self._r(c, "lu_silver", base=4.2, noise=0.3, up=1.4, down=1.2)

    def paint_lu_cord(self, c):
        tone = 3.4 + (0.6 if (c.i + c.j) % 2 == 0 else -0.2) + self.bevel(c, up=0.6, down=0.6)
        return pick(LOCAL["lu_cord"], tone)


# ================================================================ 断ち切れぬ糸巻き（右の手首）

SPOOL = "unbroken_spool"


def ring4(g, bone, name, y, h, mat, inflate, out=0.0, glow=False, tags=None):
    """右の手首（x 4..8・z −2..2）を囲む4つの板と、角の4つ。"""
    kw = {"inflate": inflate, "glow": glow}
    if tags:
        kw["tags"] = tags
    gcube(g, bone, name + "_front", (4.5, y, -2.75 - out), (3, h, 1), mat, **kw)
    gcube(g, bone, name + "_back", (4.5, y, 1.75 + out), (3, h, 1), mat, **kw)
    gcube(g, bone, name + "_out", (7.75 + out, y, -1.5), (1, h, 3), mat, **kw)
    gcube(g, bone, name + "_in", (3.25 - out, y, -1.5), (1, h, 3), mat, **kw)
    for k, (x, z) in enumerate(((7.6 + out * 0.7, -2.6 - out * 0.7), (7.6 + out * 0.7, 1.6 + out * 0.7),
                                (3.4 - out * 0.7, -2.6 - out * 0.7), (3.4 - out * 0.7, 1.6 + out * 0.7))):
        gcube(g, bone, "%s_corner_%d" % (name, k), (x, y, z), (1, h, 1), mat, **kw)


def build_spool():
    g = new_accessory(SPOOL)
    A = "armorRightArm"
    y0 = 14.0
    # 古い木の鍔（上下に2枚。糸の帯より外へ出る）
    ring4(g, A, "flange_low", y0, 1, "lu_wood", 0.1, out=0.35)
    ring4(g, A, "flange_high", y0 + 3, 1, "lu_wood", 0.1, out=0.35)
    # 金色の糸の帯（かすかに光る）
    ring4(g, A, "thread", y0 + 1, 2, "lu_gold", -0.02, glow=True, tags={"thread": True})
    # ほどけた糸の端（外がわから、くるりと垂れる。ゆっくり伸びて縮む）
    g.bone("spool_end", (-8.4, y0 + 2.0, 0.0), parent=A)
    for k, (x, y, z) in enumerate(((8.4, y0 + 1.6, -0.4), (8.9, y0 + 1.0, -0.1), (9.3, y0 + 0.3, 0.3), (9.4, y0 - 0.5, 0.7),
                                   (9.2, y0 - 1.2, 1.0), (8.8, y0 - 1.7, 1.1))):
        gcube(g, "spool_end", "end_%d" % k, (x - 0.5, y - 0.5, z - 0.5), (1, 1, 1), "lu_gold", inflate=-0.36, glow=True)
    return g


def spool_animations():
    return {"animation.%s.idle" % SPOOL: {
        "loop": True, "animation_length": 4.0,
        "bones": {"spool_end": {
            "rotation": {"0.0": [0, 0, -6], "2.0": [0, 0, 8], "4.0": [0, 0, -6]},
            "scale": {"0.0": [1, 1, 1], "2.0": [1, 1.3, 1], "4.0": [1, 1, 1]}}}}}


# ================================================================ おかえりのしおり（左の腰）

BOOKMARK = "okaeri_bookmark"


def build_bookmark():
    g = new_accessory(BOOKMARK)
    B = "armorBody"
    x = -5.6
    # 腰の紐と真鍮の小さな輪（体の横の少し外）
    gcube(g, B, "cord", (-4.9, 10.6, -0.5), (1, 2, 1), "lu_ribbon", inflate=-0.25)
    gcube(g, B, "ring", (x - 0.5, 10.0, -0.5), (1, 1, 1), "lu_brass", inflate=-0.05)
    g.bone("bookmark", (-x, 10.0, 0.0), parent=B)
    # しおり（紙。外がわの面に名前の行の細い線。面を少し前へ向ける）と、後ろにずれてはさまる名簿の一頁
    turn = {"rot": (0, -35, 0), "pivot": (x, 7.0, 0.0)}
    gcube(g, "bookmark", "slip", (x - 0.5, 3.6, -1.5), (1, 6, 3), "lu_paper", inflate=-0.3, tags={"lines": True}, **turn)
    gcube(g, "bookmark", "page", (x - 0.2, 2.9, -1.0), (1, 5, 3), "lu_page", inflate=-0.36, **turn)
    # 若草色のリボン：輪に通した結び目と、垂れる2本の端
    gcube(g, "bookmark", "knot", (x - 0.5, 9.3, -0.5), (1, 1, 1), "lu_ribbon", inflate=0.02)
    gcube(g, "bookmark", "tail_a", (x - 0.9, 6.6, -1.9), (1, 3, 1), "lu_ribbon", inflate=-0.34, rot=(10, -35, 0),
          pivot=(x, 9.3, -1.0))
    gcube(g, "bookmark", "tail_b", (x - 0.9, 6.9, -2.5), (1, 3, 1), "lu_ribbon", inflate=-0.34, rot=(22, -35, 0),
          pivot=(x, 9.3, -1.3))
    return g


def bookmark_animations():
    return {"animation.%s.idle" % BOOKMARK: {
        "loop": True, "animation_length": 3.0,
        "bones": {"bookmark": {"rotation": {"0.0": [4, 0, -3], "1.5": [-4, 0, 3], "3.0": [4, 0, -3]}}}}}


# ================================================================ 幸運の結び目（左の腰）

KNOT = "lucky_knot"
KX, KY, KZ = -5.6, 7.2, 0.0


def build_knot():
    g = new_accessory(KNOT)
    B = "armorBody"
    gcube(g, B, "cord", (-5.1, 9.0, -0.5), (1, 2, 1), "lu_cord", inflate=-0.25)
    gcube(g, B, "ring", (-5.1, 8.6, -0.5), (1, 1, 1), "lu_brass", inflate=-0.08)
    g.bone("knot", (-KX, KY, KZ), parent=B)
    # サイコロの形の芯（象牙色）と、面の目（かすかに光る）
    gcube(g, "knot", "die", (KX - 1.5, KY - 1.5, KZ - 1.5), (3, 3, 3), "lu_ivory", inflate=-0.45)
    gcube(g, "knot", "pips", (KX - 1.5, KY - 1.5, KZ - 1.5), (3, 3, 3), "lu_pips", inflate=-0.42, glow=True)
    # 七色の糸の帯：三方向から芯を結ぶ（帯ごとに色を変える）
    color = 0
    for axis in range(3):
        for side in range(4):
            if axis == 0:     # たての帯（前後と上下を回る）
                pos = [(KX - 0.5, KY - 1.25, KZ - 1.4), (KX - 0.5, KY - 1.25, KZ + 0.4), (KX - 0.5, KY + 0.6, KZ - 1.25),
                       (KX - 0.5, KY - 1.6, KZ - 1.25)][side]
                size = [(1, 3, 1), (1, 3, 1), (1, 1, 3), (1, 1, 3)][side]
            elif axis == 1:   # よこの帯（前後と左右を回る）
                pos = [(KX - 1.25, KY - 0.5, KZ - 1.4), (KX - 1.25, KY - 0.5, KZ + 0.4), (KX + 0.4, KY - 0.5, KZ - 1.25),
                       (KX - 1.4, KY - 0.5, KZ - 1.25)][side]
                size = [(3, 1, 1), (3, 1, 1), (1, 1, 3), (1, 1, 3)][side]
            else:             # 斜めの帯（上下と左右）
                pos = [(KX - 1.25, KY + 0.6, KZ - 0.5), (KX - 1.25, KY - 1.6, KZ - 0.5), (KX + 0.6, KY - 1.25, KZ - 0.5),
                       (KX - 1.6, KY - 1.25, KZ - 0.5)][side]
                size = [(3, 1, 1), (3, 1, 1), (1, 3, 1), (1, 3, 1)][side]
            gcube(g, "knot", "band_%d_%d" % (axis, side), pos, size, "lu_thread7", inflate=-0.3, tags={"color": color % 7})
            color += 1
    # 七色の房（芯の下に、七つの短い糸）
    for k in range(7):
        a = 2 * math.pi * k / 7
        gcube(g, "knot", "tassel_%d" % k, (KX - 0.5 + math.cos(a) * 0.45, KY - 3.6, KZ - 0.5 + math.sin(a) * 0.45), (1, 2, 1),
              "lu_thread7", inflate=-0.38, tags={"color": k})
    return g


def knot_animations():
    return {"animation.%s.idle" % KNOT: {
        "loop": True, "animation_length": 10.0,
        "bones": {"knot": {"rotation": {"0.0": [0, 0, 0], "2.5": [0, 90, 0], "5.0": [0, 180, 0], "7.5": [0, 270, 0],
                                        "10.0": [0, 360, 0]}}}}}


# ================================================================ 虹橋の旗（背中。留め具の枠）

BANNER = "rainbow_banner"
PX, PZ = -2.8, 4.7          # 竿（背中の左。頭の後ろより外）
FLAG_TOP, FLAG_H = 40.0, 7  # 旗は頭の上（頭のてっぺんは y 32）


def build_banner():
    g = new_accessory(BANNER)
    B = "armorBody"
    # 胸の前の小さな金の留め具と、背中の金具（竿を留める）
    gcube(g, B, "clasp", (1.5, 20.5, -2.75), (2, 2, 1), "lu_brass", inflate=-0.2)
    gcube(g, B, "clasp_gem", (2.0, 21.0, -3.1), (1, 1, 1), "lu_star", inflate=-0.25, glow=True)
    # 背中の金具（背中から竿まで、2か所）
    for k, y in enumerate((13.0, 20.0)):
        gcube(g, B, "holder_%d" % k, (PX - 1.0, y, 2.0), (2, 1, 1), "lu_brass", inflate=-0.1)
        gcube(g, B, "arm_%d" % k, (PX - 0.5, y, 2.6), (1, 1, 2), "lu_brass", inflate=-0.25)
    # 白金の漆の竿（腰から頭の上まで）と、先の金の飾り
    gcube(g, B, "pole_low", (PX - 0.5, 11.0, PZ - 0.5), (1, 15, 1), "lu_pole", inflate=-0.28)
    gcube(g, B, "pole_high", (PX - 0.5, 26.0, PZ - 0.5), (1, 15, 1), "lu_pole", inflate=-0.28)
    gcube(g, B, "finial", (PX - 0.5, 41.0, PZ - 0.5), (1, 1, 1), "lu_brass", inflate=0.05)
    gcube(g, B, "finial_tip", (PX - 0.5, 42.0, PZ - 0.5), (1, 1, 1), "lu_star", inflate=-0.25, glow=True)
    # 七色の旗：竿から体の右へ、3つに分かれる（重ねてつなぎ目を隠す）。それぞれが前の部品について波打つ
    g.bone("flag_1", (-PX, FLAG_TOP - FLAG_H / 2.0, PZ), parent=B)
    g.bone("flag_2", (-(PX + 2.6), FLAG_TOP - FLAG_H / 2.0, PZ), parent="flag_1")
    g.bone("flag_3", (-(PX + 5.2), FLAG_TOP - FLAG_H / 2.0, PZ), parent="flag_2")
    tags = {"top": FLAG_TOP, "band": 1.0}
    for k, bone in enumerate(("flag_1", "flag_2", "flag_3")):
        x0 = PX + 0.2 + 2.6 * k
        gcube(g, bone, "cloth_%d" % k, (x0, FLAG_TOP - FLAG_H, PZ - 0.5), (3, FLAG_H, 1), "lu_rainbow", inflate=-0.32, tags=tags)
    return g


def banner_animations():
    def wave(amp, phase):
        keys = {}
        for k in range(9):
            t = 1.6 * k / 8
            keys["%.2f" % t] = [0, round(amp * math.sin(2 * math.pi * (k / 8.0) + phase), 2), 0]
        return {"rotation": keys}
    return {"animation.%s.idle" % BANNER: {
        "loop": True, "animation_length": 1.6,
        "bones": {"flag_1": wave(6.0, 0.0), "flag_2": wave(10.0, -0.9), "flag_3": wave(14.0, -1.8)}}}


# ================================================================ 観測者のまなざし（杖。ウィザード）

GAZE = "observer_gaze"


def build_gaze():
    from make_scorch_steel_gear import Weapon, anim, spin
    w = Weapon(GAZE, 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("lights", (8, 24.5, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "lu_silver", inflate=-0.3)
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 24, 1), "lu_crystal", inflate=0.02, tags={"stars": True})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "lu_navy", inflate=-0.3, tags={"wrap": True})
    w.box("root", "grip_cap", (7, 6, 7), (2, 1, 2), "lu_brass", inflate=-0.2)
    w.box("root", "collar", (7, 17, 7), (2, 2, 2), "lu_brass", inflate=-0.12)
    # 水晶の頭（星図を刻んだ芯と、まわりの小さな結晶）
    w.box("root", "head", (6.5, 19, 6.5), (3, 4, 3), "lu_crystal", inflate=-0.2, tags={"stars": True})
    w.box("root", "head_tip", (7.5, 23, 7.5), (1, 2, 1), "lu_crystal", inflate=-0.1, tags={"stars": True})
    for k, (dx, dz, h) in enumerate(((-1.6, 0.4, 2), (1.6, -0.4, 2), (0.3, 1.7, 3), (-0.3, -1.7, 2))):
        w.centered("root", "shard_%d" % k, (8 + dx, 20.5 + h * 0.3, 8 + dz), (1, h, 1), "lu_crystal", inflate=-0.15,
                   rot_deg=18 if dx > 0 else -18, axis="z" if abs(dx) > 1 else "x", tags={"stars": True})
    # 真鍮の星図の輪（頭を囲む、少し傾いた細い輪）
    n = 10
    for k in range(n):
        a = 360.0 / n * k
        r = math.radians(a)
        w.centered("root", "orbit_%d" % k, (8 + math.sin(r) * 2.6, 21.0 + math.cos(r) * 0.4, 8 + math.cos(r) * 2.6), (2, 1, 1),
                   "lu_brass", inflate=-0.36, rot_deg=a + 90, axis="y")
    # 七つの小さな光（輪になって、ゆっくり回る）
    for k in range(7):
        a = 2 * math.pi * k / 7
        w.centered("lights", "light_%d" % k, (8 + math.sin(a) * 3.4, 24.5 + 0.6 * math.sin(a * 2), 8 + math.cos(a) * 3.4), (1, 1, 1),
                   "lu_star", inflate=-0.22, glow=True)
    use = {"lights": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 360, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.25": [1.5, 1.2, 1.5], "0.8": [1, 1, 1]}}}
    return w, anim(w.name, 12.0, {"lights": spin("y", 12.0)}, 0.8, use)


# ================================================================ 古代語の眼鏡「第一頁」（頭）

GLASSES = "first_page"


def build_glasses():
    g = GeoModel(GLASSES, 64, 32)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    # 右（体の右＝−x）を置いて、左に写す。目（x −3〜−1・y 27〜28）の前。丸い枠は、角を落とした4本
    pair(g, H, H, "rim_top", (-3.0, 28.5, -4.95), (2, 1, 1), "lu_tortoise", inflate=-0.3)
    pair(g, H, H, "rim_bottom", (-3.0, 25.5, -4.95), (2, 1, 1), "lu_tortoise", inflate=-0.3)
    pair(g, H, H, "rim_out", (-4.0, 26.5, -4.95), (1, 2, 1), "lu_tortoise", inflate=-0.3)
    pair(g, H, H, "rim_in", (-1.0, 26.5, -4.95), (1, 2, 1), "lu_brass", inflate=-0.32)
    pair(g, H, H, "lens", (-3.0, 26.5, -4.85), (2, 2, 1), "lu_lens", inflate=-0.15)
    pair(g, H, H, "glyphs", (-3.0, 26.5, -4.85), (2, 2, 1), "lu_glyph", inflate=-0.1, glow=True)
    pair(g, H, H, "hinge", (-5.0, 28.0, -4.9), (1, 1, 1), "lu_brass", inflate=-0.3)
    pair(g, H, H, "temple", (-5.0, 28.0, -4.6), (1, 1, 6), "lu_brass", inflate=-0.35)
    pair(g, H, H, "ear_hook", (-5.0, 26.6, 0.4), (1, 2, 1), "lu_brass", inflate=-0.35)
    g.cube(H, "bridge", (-1, 28.0, -4.95), (2, 1, 1), "lu_brass", inflate=-0.36)
    # 両方のつるの先から、首の後ろへたるんで下がる組紐
    for k in range(12):
        t = (k + 0.5) / 12.0
        x = -4.6 + 9.2 * t
        y = 26.8 - 3.4 * math.sin(math.pi * t)
        z = 1.2 + 3.2 * math.sin(math.pi * t)
        g.cube(H, "cord_%d" % k, (x - 0.5, y - 0.5, z - 0.5), (1, 1, 1), "lu_cord", inflate=-0.36)
    return g


# ================================================================ 持ち物の絵（16×16）

ICON_PAL = {
    "W": "#BC8A58", "w": "#6E4626", "d": "#422816", "G": "#FFF0B0", "g": "#DDB24A", "y": "#9C7220",
    "R": "#C03636", "O": "#E08A30", "Y": "#E0CC3A", "N": "#3A9E42", "B": "#3282C4", "I": "#4644BA", "V": "#8E3AA8",
    "P": "#F8F2DE", "p": "#D2C096", "k": "#5C4A3C", "L": "#A2C454", "l": "#6E9432",
    "C": "#E8F4FA", "c": "#A4C4D4", "q": "#62869C", "S": "#FFF3C2", "n": "#34406C", "s": "#B8C0CA", "m": "#76808E",
    "a": "#CCA84E", "A": "#F6E2A0", "h": "#8C6A24", "e": "#E8D39C", "E": "#B89C5E", "t": "#6A3A18", "T": "#A26A2C",
    "o": "#F0EADA", "x": "#BAB09A", "z": "#C8985E", "Z": "#8E5626", "r": "#5A3A1A",
}

ICONS = {
    SPOOL: [
        "................",
        "................",
        "...wwwwwwwww....",
        "..wWWWWWWWWWw...",
        "...wwwwwwwww....",
        "....gGgGgGgg....",
        "....GgGgGgGg....",
        "....gGgGgGggy...",
        "....GgGgGgGg.y..",
        "....gGgGgGgg..y.",
        "...wwwwwwwww..y.",
        "..wWWWWWWWWWw.y.",
        "...wwwwwwwww.y..",
        "............y...",
        "................",
        "................",
    ],
    BOOKMARK: [
        ".......aa.......",
        "......a..a......",
        ".......aa.......",
        "......lLLl......",
        ".....pPPPPpE....",
        ".....pPkkPpE....",
        ".....pPPPPpE....",
        ".....pPkkPpE....",
        "....lpPPPPpE....",
        "....LpPkkPpE....",
        "....lpPPPPpE....",
        "....LpPkkPpE....",
        "....lpPPPPp.....",
        ".....pPp.pP.....",
        ".....pp...p.....",
        "................",
    ],
    KNOT: [
        ".......aa.......",
        "......a..a......",
        ".......ra.......",
        ".......rr.......",
        ".....RRxoOO.....",
        "....NYoSoSoB....",
        "....NYoooooB....",
        "....NYoSoSoB....",
        "....NYoooooB....",
        "....NYoSoSoB....",
        ".....IIxoVV.....",
        "......RON.......",
        "......YBI.......",
        "......NVR.......",
        ".......O........",
        "................",
    ],
    BANNER: [
        "..A.............",
        "..aRRRRRRR......",
        "..sRRRRRRRR.....",
        "..sOOOOOOOO.....",
        "..sYYYYYYYYY....",
        "..sNNNNNNNNN....",
        "..sBBBBBBBB.....",
        "..sIIIIIIII.....",
        "..sVVVVVVV......",
        "..s.............",
        "..s.............",
        "..s.............",
        "..s.............",
        "..s.............",
        "..a.............",
        "................",
    ],
    GAZE + "_icon": [
        ".........S..S...",
        "......S..cc.....",
        ".....S..cCCc..S.",
        "........cCqc....",
        ".....S..acc.....",
        "........aa...S..",
        ".......cc..S....",
        "......cq........",
        ".....cc.........",
        "....nn..........",
        "...nn...........",
        "..cq............",
        ".cc.............",
        ".m..............",
        "................",
        "................",
    ],
    GLASSES: [
        "................",
        "................",
        "................",
        "................",
        "...tTt....tTt...",
        "..t...T..T...t..",
        ".T.eEe.aa.eEe.T.",
        "aT.eee.T..eee.Ta",
        "a.T.e.T....e.T.a",
        "a..tTt.....tTt..a",
        "a...............",
        ".r.............r",
        "..rr.........rr.",
        "....rrrrrrrrr...",
        "................",
        "................",
    ],
    "pokka_rod": [
        "................",
        "............zZ..",
        "...........zZ...",
        "..........zZ.e..",
        ".........zZ..e..",
        "........zZ...e..",
        ".......zZ....e..",
        "......zZ.....e..",
        ".....zZ......e..",
        "....aa.......e..",
        "...aZ........e..",
        "..zZ.........e..",
        ".rZ..........E..",
        ".r...........E..",
        "................",
        "................",
    ],
    # 投げている間：糸は浮きまで伸びる（糸の線は、バニラと同じく釣りの浮きの方で描く）ので、竿だけ。先がしなる
    "pokka_rod_cast": [
        "................",
        "................",
        "...........zZ...",
        "..........zZ.ee.",
        ".........zZ.....",
        "........zZ......",
        ".......zZ.......",
        "......zZ........",
        ".....zZ.........",
        "....aa..........",
        "...aZ...........",
        "..zZ............",
        ".rZ.............",
        ".r..............",
        "................",
        "................",
    ],
    "true_eye_loupe": [
        "................",
        "....aaaa........",
        "...aCeeca.......",
        "..aCeAAeca......",
        "..aeAaaAeaa.....",
        "..aeAa.aAeca....",
        "..aceAAeeCea....",
        "...acceeCCea....",
        "....aaacCcea....",
        ".......aaaa.....",
        "........hh......",
        ".........hh.....",
        "..........hh....",
        "...........hr...",
        "............rr..",
        "................",
    ],
}


def paint_icon(rows):
    assert len(rows) == 16, len(rows)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        row = (row + "." * 16)[:16]
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), (*hexc(ICON_PAL[ch]), 255))
    return img


def item_model(base, name, layer=None, extra=None):
    data = {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/%s" % (layer or name)}}
    if extra:
        data.update(extra)
    path = os.path.join(base, "models/item", name + ".json")
    import json
    with open(path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")


# ================================================================ 書き出し

def export_accessory(repo, g, animations):
    g.pack()
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    if used > g.tex_h:
        raise SystemExit("%s：絵の高さが足りない（%d）" % (g.name, used))
    frames = g.paint(LostPainter(g), frames=1)
    g.save(repo, "accessory", frames, animations=animations)
    print("wrote", g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の高さ", used)
    return frames


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/lost_uniques"
    os.makedirs(out, exist_ok=True)
    base = os.path.join(repo, ASSETS)
    made = {}
    for build, anims in ((build_spool, spool_animations), (build_bookmark, bookmark_animations), (build_knot, knot_animations),
                         (build_banner, banner_animations)):
        g = build()
        made[g.name] = (g, export_accessory(repo, g, anims()))
    # 杖（GeckoLib の武器。持ち方はウィザードの杖と同じ）
    import make_scorch_steel_gear as sc
    w, anims = build_gaze()
    display = sc.java_display("staff")
    gaze_icon = paint_icon(ICONS[GAZE + "_icon"])
    gtex = sc.export_geo_weapon(repo, w, anims, gaze_icon, display, LostPainter,
                                credit="AMEMARU: 23章のユニーク「観測者のまなざし」（12月7日。tools/artgen/make_lost_uniques.py で生成）")
    made[GAZE] = (w.g, [gtex])
    # 眼鏡（頭の防具。GeckoLib の防具）
    g = build_glasses()
    g.pack()
    frames = g.paint(LostPainter(g), frames=1)
    g.save(repo, "armor", frames)
    made[GLASSES] = (g, frames)
    print("wrote", g.name, "部品", len(g.elements))
    # 持ち物の絵（16×16）とモデル
    for name in (SPOOL, BOOKMARK, KNOT, BANNER, GLASSES, "true_eye_loupe"):
        paint_icon(ICONS[name]).save(os.path.join(base, "textures/item", name + ".png"))
        item_model(base, name)
    paint_icon(ICONS["pokka_rod"]).save(os.path.join(base, "textures/item", "pokka_rod.png"))
    paint_icon(ICONS["pokka_rod_cast"]).save(os.path.join(base, "textures/item", "pokka_rod_cast.png"))
    # 竿：バニラの釣り竿と同じ持ち方（handheld_rod）。投げている間は、糸が下へのびる絵
    import json
    with open(os.path.join(base, "models/item", "pokka_rod.json"), "w", encoding="utf-8") as fp:
        json.dump({"parent": "minecraft:item/handheld_rod", "textures": {"layer0": "amemaru:item/pokka_rod"},
                   "overrides": [{"predicate": {"cast": 1}, "model": "amemaru:item/pokka_rod_cast"}]}, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    with open(os.path.join(base, "models/item", "pokka_rod_cast.json"), "w", encoding="utf-8") as fp:
        json.dump({"parent": "amemaru:item/pokka_rod", "textures": {"layer0": "amemaru:item/pokka_rod_cast"}}, fp, ensure_ascii=False,
                  indent=2)
        fp.write("\n")
    sheet(out, made)
    print("ok")


def sheet(out, made):
    """確かめの絵（マネキンに着けたところ・杖・眼鏡）。"""
    from setsheet import make_set_sheet
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    head = subset(man, ("head",))
    rows = []
    notes = {
        SPOOL: ("断ち切れぬ糸巻き（腕輪）", "右の手首。古い木の鍔と、金色の糸の帯\nほどけた糸の端が、ゆっくり伸びて縮む"),
        BOOKMARK: ("おかえりのしおり（お守り）", "左の腰。若草色のリボンで下げた紙のしおり\n後ろに名簿の一頁がはさまる"),
        KNOT: ("幸運の結び目（お守り）", "左の腰。サイコロの形の芯（目が光る）を\n七色の糸が三方向から結ぶ。ゆっくり回る"),
        BANNER: ("虹橋の旗（背中の飾り）", "留め具の枠。背中の左に竿が立ち\n七色の旗が3つに分かれて、ずっと波打つ"),
    }
    for name in (SPOOL, BOOKMARK, KNOT, BANNER):
        g, frames = made[name]
        label, note = notes[name]
        rows.append({"label": label, "rarity": "ユニーク（専用のモデルと動き）", "rarity_color": (255, 120, 220), "note": note,
                     "pairs": [(man, mtex), (g, frames[0])], "icon": None,
                     "views": [("正面", 180, 0), ("右の横", -90, 0), ("後ろ", 0, 0), ("斜め", -145, 14)]})
    g, frames = made[GLASSES]
    rows.append({"label": "古代語の眼鏡「第一頁」（頭）", "rarity": "ユニーク", "rarity_color": (255, 120, 220),
                 "note": "古い真鍮と鼈甲の丸い枠に、琥珀色のガラス\n首の後ろへ、細い組紐がたるむ",
                 "pairs": [(head, mtex), (g, frames[0])], "icon": None,
                 "views": [("正面", 180, 0), ("右の横", -90, 0), ("斜め", -145, 14), ("後ろ", 0, 0)]})
    g, frames = made[GAZE]
    rows.append({"label": "観測者のまなざし（杖）", "rarity": "ユニーク", "rarity_color": (255, 120, 220),
                 "note": "星図を刻んだ水晶の杖\n先のまわりを、七つの小さな光が回る",
                 "pairs": [(g, frames[0])], "icon": None,
                 "views": [("正面", 180, 0), ("横", -90, 0), ("斜め", -145, 14), ("上から", 180, 60)]})
    make_set_sheet(os.path.join(out, "lost_uniques_sheet.png"), "23章のユニーク装備（その19の3の5）",
                   "Phase 0-A 23章の見た目【確定】から。形の決め方は【補完】", rows)


if __name__ == "__main__":
    main()
