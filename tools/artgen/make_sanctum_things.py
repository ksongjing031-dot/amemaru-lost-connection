"""18階「神域の神殿」の仕掛けのブロック・持ち物の絵を作る（12月7日【補完】）。

  python3 tools/artgen/make_sanctum_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only oath_steel_shard,oath_stone_chip,hush_incense,eater_membrane,temple_gold_leaf,broken_halo,oath_fragment

この階の色（Phase 0-A 9章の18階：白と金の大神殿）：神殿の白い石・金のふち・淡い光（重さの紋）・金の光（誓いの文）。

ブロック（JavaModel の立体のモデル。表は南向き。tower/sanctum/SanctumBlocks）：
  oath_slot       欠片をはめる所：碑の面に貼りつく、金の枠の浅いくぼみ（facing=south のとき、北の面に貼りつく）。filled=true で、
                  くぼみに金に光る文字の欠片がはまる。facing で回す
  oath_shrine     欠片の祠：白い石の台。lit=true で、台の上に金に光る欠片が立つ。lit=false は、空の金の受け台だけ
  gravity_glyph   天秤の紋：床に貼りつく、淡く光る天秤の紋（輪・梁・二つの皿）。ceiling=true は、天井に貼りつく（x を180度回す）
  balance_plate   天秤の皿：床に置いた、浅い金の皿。まん中に天秤の印。lit=true で、皿のふちと印が光る。ceiling=true は天井（x 180）
  sanctum_door    至聖所の扉・天秤の扉：白い石に、金の格子とまん中の小さな光（くり返して貼る）
  sanctum_record  古い記録の台：白い石の書見台に、開いた古い記録（金に光る文字）。facing で回す
持ち物（16×16。続けて enhance_icons.py で32×32）：oath_steel_shard（誓いの鋼片）・oath_stone_chip（誓約の石片）・
  hush_incense（沈黙の香）・eater_membrane（光喰いの膜）・temple_gold_leaf（神殿の金箔）・broken_halo（欠けた光輪）・
  oath_fragment（誓いの欠片）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_garden_things import GardenThingPainter, art  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from make_sky_things import along  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 18階の仕掛け（tools/artgen/make_sanctum_things.py で生成）"
ST = {
    "temple_white": ramp("#74716A", "#928F86", "#B0ADA3", "#CBC8BF", "#E1DFD8", "#F0EFEA", "#FCFBF8"),
    "gold": ramp("#5A3E12", "#7C561A", "#A07224", "#C49234", "#DDB052", "#EFCB7C", "#FBE6B0"),
    "glow_gold": ramp("#8A6420", "#A87C2C", "#C6963C", "#DEB25A", "#F0CE82", "#FAE6B4", "#FFF8E6"),
    "glow_pale": ramp("#5E7894", "#7290AC", "#88A8C2", "#A0BED6", "#BCD4E6", "#D8E8F4", "#F2F8FD"),
    "recess": ramp("#1E1C1A", "#2A2724", "#36332F", "#43403B", "#524E48", "#625E57", "#746F68"),
}


class SanctumThingPainter(GardenThingPainter):
    def ramp(self, name):
        return ST.get(name) or super().ramp(name)

    def paint_temple_white(self, c):
        """神殿の白い石：あたたかい白。ふち（trim）は金。うすい灰のすじ"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0 and abs(float(c.n[1])) < 0.6:
            return pick(ST["gold"], 4.4 + self.bevel(c, up=0.6, down=0.6))
        tone = self.std(c, "temple_white", base=4.6, noise=0.15, blob=0.3, up=1.0, down=1.1, specks=0.01)
        if hsh(c.i // 2, c.j, 1801 + self.eid(c)) > 0.94:
            tone -= 0.8
        return pick(ST["temple_white"], tone)

    def paint_gold(self, c):
        tone = self.std(c, "gold", base=4.2, noise=0.25, blob=0.3, up=1.2, down=1.1, specks=0.04)
        return pick(ST["gold"], tone)

    def paint_glow_gold(self, c):
        return self._glow(c, "glow_gold", 1802)

    def paint_recess(self, c):
        """欠片をはめる所の、空のくぼみ：暗い石。うっすら、文字の形の溝"""
        tone = 3.0 + (self.tex(c, 1803) - 0.5) * 0.5
        if c.W > 6 and c.j % 3 == 1 and 1 <= c.i < c.W - 1 and hsh(c.i // 2, c.j, 1804) > 0.45:
            tone += 1.0
        return pick(ST["recess"], tone)

    def paint_fragment(self, c):
        """誓いの欠片：白い石のかけらに、金に光る文字の行。ふちは欠けた石"""
        d = c.edge_dist()
        if min(d.values()) == 0:
            return pick(ST["temple_white"], 4.2 + (self.tex(c, 1805) - 0.5) * 0.6)
        if c.j % 2 == 1 and hsh(c.i // 2, c.j, 1806 + self.eid(c)) > 0.25:
            return pick(ST["glow_gold"], 4.8 + hsh(c.i, c.j, 1807) * 1.0)
        return pick(ST["temple_white"], 5.2 + (self.tex(c, 1808) - 0.5) * 0.3)

    def glyph(self, c, ramp_name, base):
        """天秤の紋：外の輪・まん中の柱・横の梁・左右の皿（半月）・まん中の点。ほかは透ける"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        x, y = c.i - cx, c.j - cy
        r = math.hypot(x, y)
        R = min(c.W, c.H) / 2.0 - 0.6
        tone = None
        if abs(r - R) < 0.6:
            tone = base
        elif abs(x) < 0.55 and -R * 0.6 <= y <= R * 0.45:
            tone = base + 0.4
        elif abs(y + R * 0.35) < 0.55 and abs(x) <= R * 0.65:
            tone = base + 0.2
        else:
            for sx in (-1, 1):
                px = sx * R * 0.5
                dy = y - (-R * 0.35 + R * 0.38)
                if math.hypot(x - px, dy) <= R * 0.22 and dy >= -0.2:
                    tone = base + 0.6
                # 吊りひも
                if abs((x - px) * 0.9 - (y + R * 0.35) * 0.0) < 0.5 and -R * 0.35 <= y <= -R * 0.35 + R * 0.38 and abs(x - px) < 0.5:
                    tone = base - 0.2
        if r < 1.0:
            tone = base + 1.0
        if tone is None:
            return None
        rgb = pick(ST[ramp_name], tone + (self.tex(c, 1809) - 0.5) * 0.3)
        return (*rgb[:3], 235)

    def paint_glyph_pale(self, c):
        return self.glyph(c, "glow_pale", 4.6)

    def paint_glyph_gold(self, c):
        return self.glyph(c, "glow_gold", 4.4)

    def paint_glyph_dim(self, c):
        return self.glyph(c, "gold", 3.6)

    def paint_record_gold(self, c):
        """記録の光る文字：左右の頁に、短い行。ほかは透ける（金）"""
        mid = (c.W - 1) / 2.0
        if abs(c.i - mid) < 1.2 or c.i in (0, c.W - 1) or c.j in (0, c.H - 1):
            return None
        if c.j % 2 == 1 and hsh(c.i // 2, c.j, 1810) > 0.3:
            return pick(ST["glow_gold"], 4.6 + hsh(c.i, c.j, 1811) * 1.0)
        return None


# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_slot(filled):
    """欠片をはめる所（facing=south：北の面〈z 0〜3〉に貼りつく板）"""
    m = JavaModel("oath_slot_%s" % ("filled" if filled else "empty"), tex_w=64, tex_h=64)
    m.box("frame_top", (1, 13, 0), (15, 15, 3), "gold")
    m.box("frame_bottom", (1, 1, 0), (15, 3, 3), "gold")
    m.box("frame_w", (1, 3, 0), (3, 13, 3), "gold")
    m.box("frame_e", (13, 3, 0), (15, 13, 3), "gold")
    m.box("back", (3, 3, 0), (13, 13, 1), "recess")
    if filled:
        m.box("fragment", (3.5, 3.5, 1), (12.5, 12.5, 2.5), "fragment", glow=True)
    else:
        m.box("hint_top", (4, 11.5, 1), (12, 12, 1.2), "glyph_dim")
    return m


def build_shrine(lit):
    m = JavaModel("oath_shrine_%d" % (1 if lit else 0), tex_w=64, tex_h=64)
    m.box("foot", (2, 0, 2), (14, 2, 14), "temple_white", tags={"trim": True})
    m.box("post", (4.5, 2, 4.5), (11.5, 10, 11.5), "temple_white")
    m.box("top", (3, 10, 3), (13, 12, 13), "temple_white", tags={"trim": True})
    m.box("cradle_w", (5.5, 12, 7), (6.5, 13.5, 9), "gold")
    m.box("cradle_e", (9.5, 12, 7), (10.5, 13.5, 9), "gold")
    if lit:
        m.box("fragment", (6.5, 12.5, 7.25), (9.5, 16, 8.75), "fragment", glow=True)
    return m


def build_glyph():
    m = JavaModel("gravity_glyph", tex_w=32, tex_h=32)
    m.plane("glyph", (0.5, 0.1, 0.5), (15.5, 0.1, 15.5), "glyph_pale", facing="up", glow=True)
    return m


def build_plate(lit):
    m = JavaModel("balance_plate_%d" % (1 if lit else 0), tex_w=64, tex_h=64)
    rim = "glow_gold" if lit else "gold"
    m.box("bottom", (3, 0, 3), (13, 1, 13), "gold")
    m.box("rim_n", (2, 0.5, 2), (14, 2, 3), rim, glow=lit)
    m.box("rim_s", (2, 0.5, 13), (14, 2, 14), rim, glow=lit)
    m.box("rim_w", (2, 0.5, 3), (3, 2, 13), rim, glow=lit)
    m.box("rim_e", (13, 0.5, 3), (14, 2, 13), rim, glow=lit)
    m.plane("mark", (3.5, 1.02, 3.5), (12.5, 1.02, 12.5), "glyph_gold" if lit else "glyph_dim", facing="up", glow=lit)
    return m


def build_record():
    m = JavaModel("sanctum_record", tex_w=64, tex_h=64)
    m.box("foot", (3, 0, 4), (13, 2, 12), "temple_white", tags={"trim": True})
    m.box("post", (6, 2, 6.5), (10, 9, 9.5), "temple_white")
    m.box("band", (5.8, 5, 6.3), (10.2, 6, 9.7), "gold")
    tilt = ((8, 10, 8), "x", 22.5)   # 表（南）へ傾ける
    m.box("desk", (3, 9, 4), (13, 10.5, 12), "temple_white", rot=tilt, tags={"trim": True})
    m.box("cover", (3.5, 10.5, 4.5), (12.5, 11, 11.5), "book", rot=tilt)
    m.box("pages", (4, 11, 5), (12, 11.6, 11), "page", rot=tilt)
    m.plane("letters", (4, 11.62, 5), (12, 11.62, 11), "record_gold", facing="up", rot=tilt, glow=True)
    return m


BLOCKS = [lambda: build_slot(False), lambda: build_slot(True), lambda: build_shrine(False), lambda: build_shrine(True), build_glyph,
          lambda: build_plate(False), lambda: build_plate(True), build_record]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


def door_texture():
    """至聖所の扉（16×16。くり返して貼る）：白い石に、金の格子（ふちと、斜めのひし形）。まん中に小さな淡い光"""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            tone = 4.7 + (hsh(x, y, 1821) - 0.5) * 0.3
            col = pick(ST["temple_white"], tone)
            if x in (0, 15) or y in (0, 15):
                col = pick(ST["gold"], 3.4 if (x + y) % 2 else 3.8)
            elif abs(x - 7.5) + abs(y - 7.5) in (6.0, 7.0):
                col = pick(ST["gold"], 4.4)
            elif abs(x - 7.5) + abs(y - 7.5) <= 1.0:
                col = pick(ST["glow_pale"], 5.6)
            elif abs(x - 7.5) + abs(y - 7.5) <= 2.0:
                col = pick(ST["gold"], 4.8)
            px[x, y] = (*col[:3], 255)
    return img


# ---------------------------------------------------------------- 持ち物の絵（16×16。形を式で決めて、文字の並びにする）

PAL = {
    # 誓いの鋼片（白い鋼。刃に金の小さな文字）
    "S": "#F4F7FA", "s": "#C6CED6", "z": "#8E99A5", "Z": "#56606C", "y": "#EFCB7C",
    # 誓約の石片（灰白の石。刻まれた溝）
    "O": "#CFCCC6", "o": "#9C9A94", "q": "#6B6965", "Q": "#3C3B38",
    # 沈黙の香（灰の香のかたまりと、淡い煙）
    "H": "#A6A9B0", "h": "#757880", "x": "#4A4C52", "w": "#E8ECF2", "W": "#C2CAD6",
    # 光喰いの膜（うす紫の白。まん中の弱い光）
    "M": "#F0EEF5", "m": "#BCB6CA", "u": "#88809A", "c": "#E0DEE8",
    # 神殿の金箔
    "G": "#FBE6B0", "g": "#DDB052", "k": "#A07224", "K": "#7C561A",
    # 欠けた光輪（光る金の弧）
    "L": "#FFF8E6", "l": "#F0CE82", "n": "#C6963C",
    # 誓いの欠片（白い石の板に、金に光る文字）
    "T": "#FCFBF8", "t": "#E1DFD8", "e": "#B0ADA3", "f": "#FAE6B4", "F": "#DEB25A",
}


def oath_steel_shard(px, py):
    """白い鋼のかけら：右上から左下への細い刃の三角。上のふちが光る。まん中に金の小さな文字の点"""
    t, v, L = along(px, py, (2.5, 13.5), (13.8, 2.2))
    if t < 0.0 or t > 1.0:
        return None
    w = 3.4 * (1.0 - t) ** 0.7 + 0.4
    if not (-w <= v <= 1.0):
        return None
    if 0.3 < t < 0.6 and abs(v + w * 0.35) < 0.5 and int(t * 20) % 2 == 0:
        return "y"
    if v > 0.1:
        return "S"
    if v > -1.0:
        return "s"
    if v > -w + 0.9:
        return "z"
    return "Z"


def oath_stone_chip(px, py):
    """誓約の石片：ごつごつした五角形のかけら。上の面は明るく、刻まれた溝の線が一本"""
    pts = [(4.0, 3.0), (12.5, 2.5), (14.5, 9.0), (10.0, 14.0), (2.5, 11.5)]
    inside = True
    for k in range(5):
        (x0, y0), (x1, y1) = pts[k], pts[(k + 1) % 5]
        if (x1 - x0) * (py - y0) - (y1 - y0) * (px - x0) < 0:
            inside = False
            break
    if not inside:
        return None
    if abs((px - 4.0) * 0.55 - (py - 5.5)) < 0.55 and 4.0 < px < 12.0:
        return "Q"
    if py < 5.0:
        return "O"
    if px + py > 19.0:
        return "q"
    return "o" if (int(px) + int(py)) % 5 else "O"


def hush_incense(px, py):
    """沈黙の香：灰色の円すいの香のかたまり（下）と、立ちのぼる淡い煙（上。波打つ）"""
    if py >= 8.5:
        half = (py - 8.5) * 0.9 + 0.8
        if py > 14.5 or abs(px - 8.0) > half:
            return None
        if py > 13.5:
            return "x"
        return "H" if px < 8.0 else "h"
    wave = 8.0 + math.sin(py * 0.9) * 2.0
    if abs(px - wave) < 1.0 and py > 1.5:
        return "w" if py < 5.0 else "W"
    return None


def eater_membrane(px, py):
    """光喰いの膜：ふちの波打つ、うすい膜の切れはし。まん中に、弱い光の点"""
    cx, cy = 8.0, 8.5
    a = math.atan2(py - cy, px - cx)
    R = 5.6 + math.sin(a * 5.0) * 0.9
    r = math.hypot(px - cx, py - cy)
    if r > R:
        return None
    if r < 1.2:
        return "c"
    if r > R - 1.0:
        return "u"
    return "M" if px < cx + 1.0 and py < cy + 1.0 else "m"


def temple_gold_leaf(px, py):
    """神殿の金箔：少し反った、薄い金の四角。右下の角がめくれる"""
    if not (2.5 <= px <= 13.5 and 3.0 <= py <= 13.0):
        return None
    if px + py > 23.5:
        if px + py < 25.0:
            return "K"
        return None
    if px + py > 22.0:
        return "k"
    if (px - 2.5) < 1.0 or (py - 3.0) < 1.0:
        return "G"
    if int(px + py) % 6 == 0:
        return "G"
    return "g"


def broken_halo(px, py):
    """欠けた光輪：光る金の輪の、四分の三の弧（右上が欠ける）。弧の切れ目は、ぎざぎざ"""
    cx, cy, R = 8.0, 8.5, 5.4
    r = math.hypot(px - cx, py - cy)
    if abs(r - R) > 1.4:
        return None
    a = math.degrees(math.atan2(-(py - cy), px - cx))   # 右が0度、上が90度
    if -10.0 + (hsh(int(r * 3), 1831) * 8.0) < a < 70.0 + (hsh(int(r * 3), 1832) * 8.0):
        return None
    if r < R - 0.6:
        return "L"
    if r < R + 0.6:
        return "l"
    return "n"


def oath_fragment(px, py):
    """誓いの欠片：白い石の板のかけら（右上が斜めに欠ける）。金に光る文字の行が3つ"""
    if not (3.0 <= px <= 13.0 and 2.0 <= py <= 14.0):
        return None
    if (px - 13.0) + (2.0 - py) > -3.5:
        return None
    if px < 4.0 or py > 13.0 or (px - 13.0) + (2.0 - py) > -4.5 or px > 12.0 or py < 3.0:
        return "e"
    for row in (5.5, 8.5, 11.5):
        if abs(py - row) < 0.6 and 5.0 <= px <= 11.0 - (1.5 if row == 5.5 else 0.0):
            return "F" if int(px) % 3 == 0 else "f"
    return "T" if px + py < 16.0 else "t"


ICON_FNS = [("oath_steel_shard", oath_steel_shard), ("oath_stone_chip", oath_stone_chip), ("hush_incense", hush_incense),
            ("eater_membrane", eater_membrane), ("temple_gold_leaf", temple_gold_leaf), ("broken_halo", broken_halo),
            ("oath_fragment", oath_fragment)]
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
        tex = m.paint(SanctumThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    # 欠片をはめる所（facing × filled）
    variants = {}
    for f, y in SOUTH_Y.items():
        for filled in (False, True):
            v = {"model": "amemaru:block/oath_slot_%s" % ("filled" if filled else "empty")}
            if y:
                v["y"] = y
            variants["facing=%s,filled=%s" % (f, "true" if filled else "false")] = v
    write_json(os.path.join(base, "blockstates/oath_slot.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/oath_slot.json"), {"parent": "amemaru:block/oath_slot_filled"})
    write_json(os.path.join(base, "blockstates/oath_shrine.json"),
               {"variants": {"lit=false": {"model": "amemaru:block/oath_shrine_0"}, "lit=true": {"model": "amemaru:block/oath_shrine_1"}}})
    write_json(os.path.join(base, "models/item/oath_shrine.json"), {"parent": "amemaru:block/oath_shrine_1"})
    write_json(os.path.join(base, "blockstates/gravity_glyph.json"),
               {"variants": {"ceiling=false": {"model": "amemaru:block/gravity_glyph"},
                             "ceiling=true": {"model": "amemaru:block/gravity_glyph", "x": 180}}})
    write_json(os.path.join(base, "models/item/gravity_glyph.json"), {"parent": "amemaru:block/gravity_glyph"})
    variants = {}
    for ceiling in (False, True):
        for lit in (False, True):
            v = {"model": "amemaru:block/balance_plate_%d" % (1 if lit else 0)}
            if ceiling:
                v["x"] = 180
            variants["ceiling=%s,lit=%s" % ("true" if ceiling else "false", "true" if lit else "false")] = v
    write_json(os.path.join(base, "blockstates/balance_plate.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/balance_plate.json"), {"parent": "amemaru:block/balance_plate_1"})
    variants = {}
    for f, y in SOUTH_Y.items():
        v = {"model": "amemaru:block/sanctum_record"}
        if y:
            v["y"] = y
        variants["facing=%s" % f] = v
    write_json(os.path.join(base, "blockstates/sanctum_record.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/sanctum_record.json"), {"parent": "amemaru:block/sanctum_record"})
    door_texture().save(os.path.join(base, "textures/block/sanctum_door.png"))
    write_json(os.path.join(base, "models/block/sanctum_door.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "amemaru:block/sanctum_door"}})
    write_json(os.path.join(base, "blockstates/sanctum_door.json"), {"variants": {"": {"model": "amemaru:block/sanctum_door"}}})
    write_json(os.path.join(base, "models/item/sanctum_door.json"), {"parent": "amemaru:block/sanctum_door"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=-30, pitch=30, scale=9.0, center=(8, 6, 8), size=(170, 180)) for m, tex in built]
        cols = 8
        rows = (len(tiles) + cols - 1) // cols
        sheet = Image.new("RGBA", (170 * cols, 180 * rows + 100), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (170 * (k % cols), 180 * (k // cols)))
        y0 = 180 * rows + 10
        sheet.alpha_composite(door_texture().resize((80, 80), Image.NEAREST), (10, y0))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((80, 80), Image.NEAREST)
            sheet.alpha_composite(icon, (110 + 90 * k, y0))
        sheet.save(os.path.join(out, "sanctum_things_check.png"))
        print(os.path.join(out, "sanctum_things_check.png"))
    print("ok：ブロック", len(built) + 1, "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
