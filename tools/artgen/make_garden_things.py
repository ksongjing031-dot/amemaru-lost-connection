"""17階「記憶の庭園」の仕掛けのブロック・持ち物の絵を作る（12月6日【補完】）。

  python3 tools/artgen/make_garden_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only shear_shard,moth_scale,echo_thorn,white_petal,memory_dew,keeper_blossom

この階の色（Phase 0-A 9章の17階：記憶が花として咲く庭園）：花の桃色・葉の緑・白い石・金。白い花は色も光もない白。

ブロック（JavaModel の立体のモデル。表は南向き。tower/garden/GardenBlocks）：
  memory_flower   記憶の花：look=0 古代の人々の記憶（color 0〜3：桃・空色・黄・藤の花びら。芯がほのかに光る）・look=1 つぼみ（まだ
                  倒されていない階の花）・look=2 プレイヤーの記憶（金の花。明るく光る）・look=3 白い花（色も光もない）・look=4 何も
                  咲いていない、やわらかい土（ノアの場所）
  bud_door        つぼみの門の扉：固く閉じた大きなつぼみの花びらが重なった壁（緑から、先が桃色）
  garden_basin    門の水盤：白い石の鉢に澄んだ水。open=true で水が桃色に光り、花が一輪浮かぶ
  bloom_flower    助け合いの花：足もとに咲く小さな花のしげみ（color 0〜3。花が光る）
  garden_record   古い記録の台：白い石の書見台に、開いた古い記録（光る文字）。facing で回す
  guard_flower    守りの花：ボスの円庭の、背の高い金の花（cut=true で、白く切られた切り株と、散った白い花びら）
持ち物（16×16。続けて enhance_icons.py で32×32）：shear_shard（庭師の鋏のかけら）・moth_scale（記憶喰いの鱗粉）・echo_thorn（残響の
  棘）・white_petal（白い花びら）・memory_dew（記憶の露）・keeper_blossom（庭守りの花冠）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from make_sky_things import SkyThingPainter, along  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 17階の仕掛け（tools/artgen/make_garden_things.py で生成）"
GT = {
    "garden_stone": ramp("#6E6A60", "#8C887C", "#AAA69A", "#C6C3B8", "#DDDBD2", "#EEECE6", "#FAF9F6"),
    "soil": ramp("#1C130C", "#281B11", "#352417", "#432E1E", "#523926", "#634530", "#76533A"),
    "stem": ramp("#1C3416", "#25441D", "#305626", "#3C6930", "#4B7E3C", "#5E944C", "#78AC62"),
    "leaf": ramp("#1E3A18", "#284C20", "#335E2A", "#417236", "#548846", "#6C9E5C", "#8CB878"),
    "bud_green": ramp("#22401E", "#2E5226", "#3B6530", "#4A783C", "#5C8C4C", "#74A262", "#92BA7E"),
    # 古代の記憶の花びら（color 0〜3）
    "petal_0": ramp("#7A2A48", "#9A3C5E", "#B85476", "#D06E8E", "#E28CA8", "#F0AEC4", "#FAD2E0"),
    "petal_1": ramp("#244A72", "#2F5E8C", "#3E74A6", "#548CBE", "#72A6D2", "#98C2E4", "#C6DEF4"),
    "petal_2": ramp("#6E5216", "#8C6A1E", "#AA842A", "#C69E3C", "#DCB858", "#ECD082", "#F8E8B4"),
    "petal_3": ramp("#4A3470", "#5E448A", "#7458A2", "#8C70BA", "#A68ED0", "#C2AEE2", "#E0D4F2"),
    "petal_gold": ramp("#8A6420", "#A87C2C", "#C6963C", "#DEB25A", "#F0CE82", "#FAE6B4", "#FFF8E6"),
    "petal_white": ramp("#8C9098", "#A6AAB2", "#BEC2C8", "#D4D8DC", "#E6E9EC", "#F3F5F6", "#FFFFFF"),
    "stem_cut": ramp("#7A8072", "#949A8A", "#ADB2A4", "#C4C8BC", "#D8DBD2", "#E8EAE4", "#F6F7F4"),
    "glow_core": ramp("#8A6A1E", "#A8842A", "#C69E3A", "#DEB854", "#F0D07C", "#FAE6AC", "#FFF8E2"),
    "glow_pink": ramp("#A04070", "#B85486", "#CE6C9C", "#E088B2", "#EEA8C8", "#F8CCE0", "#FFEEF6"),
    "water": ramp("#1C3A56", "#24496A", "#2E5A80", "#3A6C94", "#4C82AA", "#6698BE", "#86B0D2"),
    "book": ramp("#2E1C10", "#40281A", "#543624", "#684630", "#7E583E", "#966E50", "#B08A68"),
    "page": ramp("#8A7E62", "#A59A7C", "#BDB396", "#D2C9AE", "#E2DBC4", "#EEE9D8", "#F8F5EA"),
}
GLOW_PETAL = {0: "glow_pink", 1: "petal_1", 2: "glow_core", 3: "petal_3"}


class GardenThingPainter(SkyThingPainter):
    def ramp(self, name):
        return GT.get(name) or super().ramp(name)

    def paint_garden_stone(self, c):
        """白い石：あたたかい白。ふち（trim）は金。ところどころ苔（moss）"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0 and abs(float(c.n[1])) < 0.6:
            return pick(GT["petal_gold"], 3.8 + self.bevel(c, up=0.6, down=0.6))
        tone = self.std(c, "garden_stone", base=4.4, noise=0.2, blob=0.3, up=1.0, down=1.1, specks=0.02)
        if c.el.tags.get("moss") and float(c.n[1]) > 0.5 and hsh(c.i, c.j, 1701 + self.eid(c)) > 0.82:
            return pick(GT["leaf"], 3.6)
        return pick(GT["garden_stone"], tone)

    def paint_soil(self, c):
        tone = self.std(c, "soil", base=3.6, noise=0.45, blob=0.3, up=1.0, down=1.0, specks=0.05)
        return pick(GT["soil"], tone)

    def paint_stem(self, c):
        tone = self.std(c, "stem", base=4.0, noise=0.2, blob=0.2, up=0.9, down=0.9)
        return pick(GT["stem"], tone)

    def paint_leaf(self, c):
        """葉：まん中に明るい葉脈。先（長い向きの両はし）は丸く欠ける"""
        W, H = c.W, c.H
        if W >= 3 and H >= 3 and (c.i in (0, W - 1)) and (c.j in (0, H - 1)):
            return None
        tone = self.std(c, "leaf", base=4.0, noise=0.25, blob=0.3, up=1.0, down=1.0)
        if W >= H and abs(c.j - (H - 1) / 2.0) < 0.6 or H > W and abs(c.i - (W - 1) / 2.0) < 0.6:
            tone += 0.8
        return pick(GT["leaf"], tone)

    def paint_bud_green(self, c):
        """つぼみ：縦の花びらの重なり（3ピクセルごとの暗い筋）。上の先は桃色"""
        tone = self.std(c, "bud_green", base=4.0, noise=0.2, blob=0.2, up=1.0, down=1.0)
        if c.i % 3 == 0:
            tone -= 0.7
        if abs(float(c.n[1])) < 0.5 and c.j <= 0:
            return pick(GT["petal_0"], 4.4)
        return pick(GT["bud_green"], tone)

    def _petal(self, c, name, base=4.0, cut=True):
        """花びら：先が淡く、根もとが濃い。角は丸く欠ける"""
        W, H = c.W, c.H
        if cut and W >= 2 and H >= 2 and (c.i in (0, W - 1)) and (c.j in (0, H - 1)) and min(W, H) >= 2 and max(W, H) >= 3:
            return None
        cx, cy = (W - 1) / 2.0, (H - 1) / 2.0
        r = math.hypot((c.i - cx) / max(1.0, W / 2.0), (c.j - cy) / max(1.0, H / 2.0))
        tone = base + r * 0.9 + (self.tex(c, 1710 + self.eid(c)) - 0.5) * 0.3
        if W >= 3 and c.i % 3 == 1 and abs(float(c.n[1])) > 0.5:
            tone -= 0.35
        return pick(GT[name], tone)

    def paint_petal_0(self, c):
        return self._petal(c, "petal_0", 3.8)

    def paint_petal_1(self, c):
        return self._petal(c, "petal_1", 3.8)

    def paint_petal_2(self, c):
        return self._petal(c, "petal_2", 3.9)

    def paint_petal_3(self, c):
        return self._petal(c, "petal_3", 3.8)

    def paint_petal_gold(self, c):
        return self._petal(c, "petal_gold", 4.0)

    def paint_petal_white(self, c):
        return self._petal(c, "petal_white", 4.6)

    def paint_stem_cut(self, c):
        """切り株：横は茎の緑。切り口（上）は白い年輪"""
        if float(c.n[1]) > 0.5:
            cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
            r = math.hypot(c.i - cx, c.j - cy)
            return pick(GT["stem_cut"], 4.8 - (0.9 if int(r) % 2 == 1 else 0.0))
        tone = self.std(c, "stem", base=3.6, noise=0.2, blob=0.2, up=0.9, down=0.9)
        return pick(GT["stem"], tone)

    def _glow(self, c, name, salt):
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 5.5 - r * 1.6 + (self.tex(c, salt) - 0.5) * 0.3
        return pick(GT[name] if name in GT else self.ramp(name), tone)

    def paint_glow_core(self, c):
        return self._glow(c, "glow_core", 1721)

    def paint_glow_pink(self, c):
        return self._petal(c, "glow_pink", 4.2)

    def paint_glow_white(self, c):
        return self._glow(c, "petal_white", 1722)

    def paint_basin_water(self, c):
        """水盤の水：澄んだ青。ゆるい波の明るい筋"""
        tone = 3.6 + (self.tex(c, 1723) - 0.5) * 0.5
        if (c.i + c.j * 2) % 7 == 0:
            tone += 1.0
        rgb = pick(GT["water"], tone)
        return (*rgb[:3], 220)

    def paint_basin_water_lit(self, c):
        """開いた水盤の水：桃色に光る。まん中ほど明るい"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 5.4 - r * 1.5 + (self.tex(c, 1724) - 0.5) * 0.3
        rgb = pick(GT["glow_pink"], tone)
        return (*rgb[:3], 235)

    def paint_book(self, c):
        tone = self.std(c, "book", base=3.8, noise=0.25, blob=0.3, up=1.0, down=1.0)
        d = c.edge_dist()
        if min(d.values()) == 0:
            return pick(GT["petal_gold"], 3.6)
        return pick(GT["book"], tone)

    def paint_page(self, c):
        tone = self.std(c, "page", base=4.6, noise=0.2, blob=0.3, up=0.6, down=0.6)
        if c.W > 4 and abs(c.i - (c.W - 1) / 2.0) < 0.6:
            tone -= 1.0
        return pick(GT["page"], tone)

    def paint_record_letters(self, c):
        """記録の光る文字：左右の頁に、短い行。ほかは透ける"""
        mid = (c.W - 1) / 2.0
        if abs(c.i - mid) < 1.2 or c.i in (0, c.W - 1) or c.j in (0, c.H - 1):
            return None
        if c.j % 2 == 1 and hsh(c.i // 2, c.j, 1725) > 0.3:
            return pick(GT["glow_pink"], 4.6 + hsh(c.i, c.j, 1726) * 1.0)
        return None


def flower_head(m, cy, mat, core, size=3.0, inner=None, glow=False, core_glow=True, cx=8.0, cz=8.0, prefix=""):
    """花の頭：東西南北の4枚の花びら（cy の高さの板）と、45度回した内がわの4枚。まん中に芯"""
    s = size
    h = 1.0
    m.box(prefix + "petal_n", (cx - 1, cy, cz - 1 - s), (cx + 1, cy + h, cz - 0.5), mat, glow=glow)
    m.box(prefix + "petal_s", (cx - 1, cy, cz + 0.5), (cx + 1, cy + h, cz + 1 + s), mat, glow=glow)
    m.box(prefix + "petal_w", (cx - 1 - s, cy, cz - 1), (cx - 0.5, cy + h, cz + 1), mat, glow=glow)
    m.box(prefix + "petal_e", (cx + 0.5, cy, cz - 1), (cx + 1 + s, cy + h, cz + 1), mat, glow=glow)
    if inner:
        r = s * 0.75
        rot = ((cx, cy + h, cz), "y", 45)
        m.box(prefix + "inner_n", (cx - 0.75, cy + h * 0.5, cz - 0.5 - r), (cx + 0.75, cy + h * 1.5, cz - 0.25), inner, rot=rot, glow=glow)
        m.box(prefix + "inner_s", (cx - 0.75, cy + h * 0.5, cz + 0.25), (cx + 0.75, cy + h * 1.5, cz + 0.5 + r), inner, rot=rot, glow=glow)
        m.box(prefix + "inner_w", (cx - 0.5 - r, cy + h * 0.5, cz - 0.75), (cx - 0.25, cy + h * 1.5, cz + 0.75), inner, rot=rot, glow=glow)
        m.box(prefix + "inner_e", (cx + 0.25, cy + h * 0.5, cz - 0.75), (cx + 0.5 + r, cy + h * 1.5, cz + 0.75), inner, rot=rot, glow=glow)
    m.box(prefix + "core", (cx - 0.75, cy + 0.25, cz - 0.75), (cx + 0.75, cy + h + 0.75, cz + 0.75), core, glow=core_glow)


def stem_and_leaves(m, top, leaf=True):
    m.box("stem", (7.5, 0, 7.5), (8.5, top, 8.5), "stem")
    if leaf:
        m.box("leaf_w", (4.5, 2, 7.5), (7.5, 3, 8.5), "leaf")
        m.box("leaf_e", (8.5, 4, 7.5), (11.5, 5, 8.5), "leaf")


def build_memory_flower(look, color=0):
    names = {0: "memory_flower_ancient_%d" % color, 1: "memory_flower_bud", 2: "memory_flower_player", 3: "memory_flower_white",
             4: "memory_flower_empty"}
    m = JavaModel(names[look], tex_w=64, tex_h=64)
    if look == 4:
        # 何も咲いていない、やわらかい土
        m.box("mound", (4.5, 0, 4.5), (11.5, 1, 11.5), "soil")
        m.box("top", (5.5, 1, 5.5), (10.5, 1.5, 10.5), "soil")
        return m
    if look == 1:
        stem_and_leaves(m, 7)
        m.box("bud", (7, 7, 7), (9, 10, 9), "bud_green")
        m.box("tip", (7.5, 10, 7.5), (8.5, 11, 8.5), "petal_0", glow=True)
        return m
    stem_and_leaves(m, 8)
    if look == 0:
        flower_head(m, 8, "petal_%d" % color, "glow_core", size=2.5, inner="petal_%d" % color, core_glow=True)
    elif look == 2:
        flower_head(m, 8, "petal_gold", "glow_white", size=3.0, inner="petal_gold", glow=True)
    else:
        flower_head(m, 8, "petal_white", "petal_white", size=2.5, inner="petal_white", core_glow=False)
    return m


def build_bloom_flower(color):
    m = JavaModel("bloom_flower_%d" % color, tex_w=64, tex_h=64)
    m.box("bush", (4.5, 0, 4.5), (11.5, 3, 11.5), "leaf")
    m.box("bush_top", (5.5, 3, 5.5), (10.5, 4, 10.5), "leaf")
    glow = GLOW_PETAL[color]
    for k, (x, y, z) in enumerate(((6.0, 4.0, 6.5), (10.0, 5.0, 9.0), (7.0, 6.0, 10.5))):
        m.box("stem_%d" % k, (x - 0.5, 3, z - 0.5), (x + 0.5, y, z + 0.5), "stem")
        flower_head(m, y, glow, "glow_core", size=1.5, glow=True, cx=x, cz=z, prefix="f%d_" % k)
    return m


def build_guard_flower(cut):
    m = JavaModel("guard_flower_cut" if cut else "guard_flower", tex_w=64, tex_h=64)
    if cut:
        m.box("stump", (6.5, 0, 6.5), (9.5, 3, 9.5), "stem_cut")
        m.box("leaf_w", (3, 0, 7), (6.5, 1, 9), "leaf")
        for k, (x, z) in enumerate(((3.5, 3.5), (10.5, 4.5), (4.5, 11), (11, 11.5))):
            m.box("fallen_%d" % k, (x, 0, z), (x + 2, 0.5, z + 1.5), "petal_white")
        return m
    m.box("stem", (7, 0, 7), (9, 10, 9), "stem")
    m.box("leaf_w", (2.5, 3, 7), (7, 4, 9), "leaf")
    m.box("leaf_e", (9, 6, 7), (13.5, 7, 9), "leaf")
    m.box("leaf_n", (7, 4.5, 3), (9, 5.5, 7), "leaf")
    flower_head(m, 10, "petal_gold", "glow_core", size=5.5, inner="petal_gold", glow=True)
    m.box("crown", (7.25, 12, 7.25), (8.75, 13.5, 8.75), "glow_core", glow=True)
    return m


def build_basin(lit):
    m = JavaModel("garden_basin_%d" % (1 if lit else 0), tex_w=64, tex_h=64)
    m.box("foot", (4, 0, 4), (12, 1, 12), "garden_stone", tags={"trim": True})
    m.box("post", (6, 1, 6), (10, 4, 10), "garden_stone", tags={"moss": True})
    m.box("floor", (2, 4, 2), (14, 6, 14), "garden_stone", tags={"moss": True})
    m.box("wall_n", (2, 6, 2), (14, 9, 3.5), "garden_stone", tags={"trim": True})
    m.box("wall_s", (2, 6, 12.5), (14, 9, 14), "garden_stone", tags={"trim": True})
    m.box("wall_w", (2, 6, 3.5), (3.5, 9, 12.5), "garden_stone", tags={"trim": True})
    m.box("wall_e", (12.5, 6, 3.5), (14, 9, 12.5), "garden_stone", tags={"trim": True})
    m.plane("water", (3.5, 8.2, 3.5), (12.5, 8.2, 12.5), "basin_water_lit" if lit else "basin_water", facing="up", glow=lit)
    if lit:
        flower_head(m, 8.25, "glow_pink", "glow_core", size=1.5, glow=True)
    return m


def build_record():
    m = JavaModel("garden_record", tex_w=64, tex_h=64)
    m.box("foot", (3, 0, 4), (13, 2, 12), "garden_stone", tags={"trim": True, "moss": True})
    m.box("post", (6, 2, 6.5), (10, 9, 9.5), "garden_stone", tags={"moss": True})
    tilt = ((8, 10, 8), "x", 22.5)   # 表（南）へ傾ける
    m.box("desk", (3, 9, 4), (13, 10.5, 12), "garden_stone", rot=tilt, tags={"trim": True})
    m.box("cover", (3.5, 10.5, 4.5), (12.5, 11, 11.5), "book", rot=tilt)
    m.box("pages", (4, 11, 5), (12, 11.6, 11), "page", rot=tilt)
    m.plane("letters", (4, 11.62, 5), (12, 11.62, 11), "record_letters", facing="up", rot=tilt, glow=True)
    # 足もとの小さな花
    m.box("leaf_a", (2.5, 0, 11), (5, 1, 13), "leaf")
    flower_head(m, 1, "petal_0", "glow_core", size=1.0, cx=3.5, cz=12.5, prefix="fa_")
    return m


BLOCKS = ([lambda c=c: build_memory_flower(0, c) for c in range(4)]
          + [lambda: build_memory_flower(1), lambda: build_memory_flower(2), lambda: build_memory_flower(3), lambda: build_memory_flower(4)]
          + [lambda c=c: build_bloom_flower(c) for c in range(4)]
          + [lambda: build_guard_flower(False), lambda: build_guard_flower(True), lambda: build_basin(False), lambda: build_basin(True),
             build_record])
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


BUD_SCALE = ["..kPPk..",
             ".kpPPpk.",
             "kgGppGgk",
             "kgGGGGgk"]
# 上の段の花びらの、下の方（下の段の花びらの先のあいだから見える）
BUD_UNDER = ["kgGLLGgk",
             "kggGGggk"]
BUD_COLORS = {"k": ("bud_green", 1.2), "g": ("bud_green", 3.2), "G": ("bud_green", 4.4), "L": ("bud_green", 5.4),
              "p": ("petal_0", 3.4), "P": ("petal_0", 4.8)}


def bud_door_texture():
    """つぼみの門の扉（16×16。くり返して貼る）：固く閉じた花びらが、うろこのように上向きに重なる（4ピクセルごとの段。段ごとに
    半分ずらす）。先は桃色、根もとは緑。下の段の花びらの先のあいだから、上の段の花びらの明るいまん中がのぞく"""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        b, r = y // 4, y % 4
        for x in range(16):
            ch = BUD_SCALE[r][(x - (b % 2) * 4) % 8]
            if ch == ".":
                ch = BUD_UNDER[r][(x - ((b + 1) % 2) * 4) % 8]
            name, tone = BUD_COLORS[ch]
            tone += (hsh(x, y, 1731) - 0.5) * 0.35
            px[x, y] = (*pick(GT[name], tone)[:3], 255)
    return img


# ---------------------------------------------------------------- 持ち物の絵（16×16。形を式で決めて、文字の並びにする）

PAL = {
    # 庭師の鋏のかけら
    "S": "#F4F7FA", "s": "#C6CED6", "z": "#8E99A5", "Z": "#56606C", "w": "#7E583E",
    # 記憶喰いの鱗粉
    "M": "#E6DEF0", "m": "#AC9CC2", "u": "#76638E", "U": "#4A3A5E", "p": "#F0AEC4",
    # 残響の棘
    "T": "#724A42", "t": "#4C302C", "k": "#2E1C1A", "r": "#C04658",
    # 白い花びら
    "W": "#FFFFFF", "v": "#E6E9EC", "V": "#BEC2C8",
    # 記憶の露
    "D": "#C6DEF4", "d": "#86B0D2", "e": "#4C82AA", "h": "#FFFFFF", "f": "#F0AEC4",
    # 庭守りの花冠
    "G": "#FAE6B4", "g": "#DEB25A", "q": "#A87C2C", "l": "#6C9E5C", "L": "#335E2A",
}


def art(fn):
    rows = []
    for y in range(16):
        row = ""
        for x in range(16):
            ch = fn(x + 0.5, y + 0.5)
            row += ch if ch else "."
        rows.append(row)
    return "\n" + "\n".join(rows) + "\n"


def shear_shard(px, py):
    """鋏の刃のかけら：左下から右上への細い三角。上のふちが光る。根もとに木の柄の切れはし"""
    t, v, L = along(px, py, (3.0, 13.2), (13.6, 2.4))
    if t < -0.02 or t > 1.0:
        return None
    if t < 0.2:
        if abs(v) <= 1.6:
            return "w"
        return None
    w = 2.6 * (1.0 - (t - 0.2) / 0.8) ** 0.8 + 0.3
    if -w <= v <= 0.8:
        if v > 0.05:
            return "S"
        if v > -0.9:
            return "s"
        if v > -w + 0.8:
            return "z"
        return "Z"
    return None


def moth_scale(px, py):
    """鱗粉のひとかけ：丸いうろこの形。まん中に目のような輪。右下に、こぼれた粉の点"""
    for qx, qy in ((13.0, 13.5), (11.5, 14.5), (14.5, 11.8)):
        if math.hypot(px - qx, py - qy) < 0.6:
            return "m"
    cx, cy = 7.4, 7.0
    dx, dy = (px - cx) / 5.4, (py - cy) / 6.0
    r = math.hypot(dx, dy)
    if r > 1.0 or (py < 2.4 and abs(px - cx) > 2.0):
        return None
    e = math.hypot(px - 7.6, py - 7.8)
    if e < 1.2:
        return "p"
    if e < 2.4:
        return "U"
    if r > 0.82:
        return "u"
    return "M" if px + py < 14.0 else "m"


def echo_thorn(px, py):
    """残響の棘：根もとの太い、曲がった棘。先は細く、赤い"""
    cx, cy, R = 15.0, 15.5, 11.5
    r = math.hypot(px - cx, py - cy)
    a = math.atan2(py - cy, px - cx)
    t = (a + math.pi) / (math.pi * 0.5)   # 0（左）〜1（上）
    if t < 0.0 or t > 1.0:
        return None
    w = 3.2 * (1.0 - t) + 0.4
    if abs(r - R) > w / 2.0:
        return None
    if t > 0.82:
        return "r"
    if r - R < -w / 4.0:
        return "T"
    if r - R > w / 4.0:
        return "k"
    return "t"


def white_petal(px, py):
    """白い花びら：しずくの形。うすい灰の筋"""
    t, v, L = along(px, py, (4.0, 13.5), (11.8, 2.2))
    if t < 0 or t > 1.0:
        return None
    w = 4.2 * math.sin(math.pi * min(1.0, t * 1.1)) ** 0.7
    if abs(v) > w:
        return None
    if abs(v) < 0.45 and 0.1 < t < 0.85:
        return "V"
    if abs(v) > w - 0.9:
        return "v"
    return "W"


def memory_dew(px, py):
    """記憶の露：しずく。中に小さな桃色の花の景色。左上に光の点"""
    cx, cy, R = 8.0, 10.2, 4.6
    r = math.hypot(px - cx, py - cy)
    inside = r <= R
    if not inside and py < cy:
        # 上の とがり
        t = (cy - py) / 8.6
        if 0 <= t <= 1 and abs(px - cx) <= R * (1.0 - t) ** 1.4:
            inside = True
    if not inside:
        return None
    if math.hypot(px - 6.2, py - 8.2) < 1.0:
        return "h"
    if math.hypot(px - 8.6, py - 11.0) < 1.0:
        return "f"
    if r > R - 1.0 and py > cy:
        return "e"
    return "D" if px + py < 17.5 else "d"


def keeper_blossom(px, py):
    """庭守りの花冠：金の花を編んだ輪。6つの花と、あいだの葉"""
    cx, cy, R = 8.0, 8.0, 5.2
    r = math.hypot(px - cx, py - cy)
    for k in range(6):
        a = k * math.pi / 3.0 - math.pi / 2.0
        fx, fy = cx + math.cos(a) * R, cy + math.sin(a) * R
        d = math.hypot(px - fx, py - fy)
        if d < 0.8:
            return "q"
        if d < 2.0:
            return "G" if py < fy else "g"
    if abs(r - R) < 1.0:
        a = math.atan2(py - cy, px - cx)
        return "l" if math.sin(a * 6.0) > 0 else "L"
    return None


ICON_FNS = [("shear_shard", shear_shard), ("moth_scale", moth_scale), ("echo_thorn", echo_thorn), ("white_petal", white_petal),
            ("memory_dew", memory_dew), ("keeper_blossom", keeper_blossom)]
KIT = IconKit(PAL)
for _name, _fn in ICON_FNS:
    KIT.add(_name, art(_fn))
ICONS = KIT.names()


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(GardenThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    names = {0: "ancient", 1: "bud", 2: "player", 3: "white", 4: "empty"}
    variants = {}
    for look in range(5):
        for color in range(4):
            model = "memory_flower_ancient_%d" % color if look == 0 else "memory_flower_" + names[look]
            variants["color=%d,look=%d" % (color, look)] = {"model": "amemaru:block/" + model}
    write_json(os.path.join(base, "blockstates/memory_flower.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/memory_flower.json"), {"parent": "amemaru:block/memory_flower_ancient_0"})
    write_json(os.path.join(base, "blockstates/bloom_flower.json"),
               {"variants": {"color=%d" % c: {"model": "amemaru:block/bloom_flower_%d" % c} for c in range(4)}})
    write_json(os.path.join(base, "models/item/bloom_flower.json"), {"parent": "amemaru:block/bloom_flower_0"})
    write_json(os.path.join(base, "blockstates/guard_flower.json"),
               {"variants": {"cut=false": {"model": "amemaru:block/guard_flower"}, "cut=true": {"model": "amemaru:block/guard_flower_cut"}}})
    write_json(os.path.join(base, "models/item/guard_flower.json"), {"parent": "amemaru:block/guard_flower"})
    write_json(os.path.join(base, "blockstates/garden_basin.json"),
               {"variants": {"open=false": {"model": "amemaru:block/garden_basin_0"}, "open=true": {"model": "amemaru:block/garden_basin_1"}}})
    write_json(os.path.join(base, "models/item/garden_basin.json"), {"parent": "amemaru:block/garden_basin_0"})
    variants = {}
    for f, y in SOUTH_Y.items():
        v = {"model": "amemaru:block/garden_record"}
        if y:
            v["y"] = y
        variants["facing=%s" % f] = v
    write_json(os.path.join(base, "blockstates/garden_record.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/garden_record.json"), {"parent": "amemaru:block/garden_record"})
    bud_door_texture().save(os.path.join(base, "textures/block/bud_door.png"))
    write_json(os.path.join(base, "models/block/bud_door.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "amemaru:block/bud_door"}})
    write_json(os.path.join(base, "blockstates/bud_door.json"), {"variants": {"": {"model": "amemaru:block/bud_door"}}})
    write_json(os.path.join(base, "models/item/bud_door.json"), {"parent": "amemaru:block/bud_door"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=24, scale=9.0, center=(8, 6, 8), size=(170, 180)) for m, tex in built]
        cols = 9
        rows = (len(tiles) + cols - 1) // cols
        sheet = Image.new("RGBA", (170 * cols, 180 * rows + 100), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (170 * (k % cols), 180 * (k // cols)))
        y0 = 180 * rows + 10
        sheet.alpha_composite(bud_door_texture().resize((80, 80), Image.NEAREST), (10, y0))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((80, 80), Image.NEAREST)
            sheet.alpha_composite(icon, (110 + 90 * k, y0))
        sheet.save(os.path.join(out, "garden_things_check.png"))
        print(os.path.join(out, "garden_things_check.png"))
    print("ok：ブロック", len(built) + 1, "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
