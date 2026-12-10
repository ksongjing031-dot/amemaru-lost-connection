"""19階「リンク・コアの守護領域」の仕掛けのブロック・持ち物の絵を作る（12月7日【補完】）。

  python3 tools/artgen/make_core_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only ring_shard,sever_edge,null_facet,shell_plate,pulse_crystal,gate_fragment,circuit_thread

この階の色（Phase 0-A 9章の19階：リンク・コアの外殻。巨大な同心円の環・光の糸を運ぶ循環路〈多くは暗い〉）：外殻の暗い金属・
くもった結晶・光の糸の青白い光（リンク・コアの色）・四つの門の色（断絶＝赤・忘却＝白・静寂＝青・零化＝灰）。

ブロック（JavaModel の立体のモデル。表は南向き。tower/core/CoreBlocks）：
  thread_well   糸の泉：暗い金属の鉢。lit=true で、鉢の中に光の糸の渦が立ちのぼる（まだつながっていない循環路の泉）。lit=false は、
                光の消えた鉢（もうつながった）
  thread_node   結節：暗い金属の台に、輪の形の受け口。lit=true で、輪のまん中に光の糸の結び目が光る（つながった）
  core_conduit  循環路の導管：橋の床の板（ふつうの立方体）。まん中の円い導管の窓が、lit=true で青白く光る
  core_door     中枢の扉：暗い金属に、青白い回路の線と、まん中の四色の紋（くり返して貼る）
  gate_seal     門の結界：門の色の光の幕（gate=0 断絶の赤・1 忘却の白・2 静寂の青・3 零化の灰）。open=true は、うすい金の光
                （開いた門。それでも通れない）。半ば透ける
  silent_bell   鳴らない鐘：柱の上の、青みがかった金属の鐘（舌がない）
  core_record   脈打つ記録の台：くもった結晶の書見台に、青白く脈打つ石の板。facing で回す
持ち物（16×16。続けて enhance_icons.py で32×32）：ring_shard（環の欠片）・sever_edge（断ちの刃片）・null_facet（白の多面片）・
  shell_plate（外殻の板金）・pulse_crystal（脈打つ結晶）・gate_fragment（門の破片）・circuit_thread（循環路の光の糸）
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

CREDIT = "AMEMARU: 19階の仕掛け（tools/artgen/make_core_things.py で生成）"
CT = {
    # 外殻の暗い金属（青みの黒）
    "shell": ramp("#14171E", "#1C2029", "#252A35", "#303644", "#3D4454", "#4D5568", "#616A80"),
    # くもった結晶（青白い）
    "clouded": ramp("#3A4A5C", "#4C6074", "#62788E", "#7A92A8", "#95ACC0", "#B2C6D6", "#D2E2EC"),
    # 金の環
    "ring_gold": ramp("#5A3E12", "#7C561A", "#A07224", "#C49234", "#DDB052", "#EFCB7C", "#FBE6B0"),
    # 光の糸（リンク・コアの青白い光）
    "glow_thread": ramp("#2C6E8A", "#3A8AAA", "#4EA6C6", "#6CC2DE", "#94DAF0", "#C2EEFA", "#F0FCFF"),
    # 消えた糸（暗い青）
    "thread_dark": ramp("#0E1620", "#142030", "#1A2A3C", "#223648", "#2C4256", "#384F66", "#465E78"),
    # 鐘の金属（青みのある鉄）
    "bell_metal": ramp("#232C3A", "#2E394A", "#3B4860", "#4A5974", "#5C6C88", "#72829C", "#8C9CB2"),
    # 四つの門の色（光）
    "glow_sever": ramp("#6A1010", "#8A1C1A", "#AA2C26", "#C84236", "#E0604E", "#F08A76", "#FCC0B0"),
    "glow_oblivion": ramp("#8A8E96", "#A2A6AE", "#BABEC4", "#D0D3D8", "#E2E4E8", "#F0F1F3", "#FDFDFD"),
    "glow_silence": ramp("#22346A", "#2C4486", "#3A58A2", "#4E70BC", "#6A8CD2", "#90AEE4", "#C2D4F4"),
    "glow_null": ramp("#2A2A30", "#3A3A42", "#4E4E58", "#64646E", "#7C7C86", "#9898A2", "#BABAC2"),
    "glow_open": ramp("#8A6420", "#A87C2C", "#C6963C", "#DEB25A", "#F0CE82", "#FAE6B4", "#FFF8E6"),
}
GATES = ["sever", "oblivion", "silence", "null"]


class CoreThingPainter(GardenThingPainter):
    def ramp(self, name):
        return CT.get(name) or super().ramp(name)

    def paint_shell(self, c):
        """外殻の暗い金属：青みの黒。ふち（trim）は少し明るい。ところどころ細い継ぎ目"""
        d = c.edge_dist()
        tone = self.std(c, "shell", base=3.4, noise=0.25, blob=0.3, up=1.1, down=1.0, specks=0.02)
        if c.el.tags.get("trim") and min(d.values()) == 0:
            tone += 0.9
        if c.W >= 6 and c.i % 5 == 2 and abs(float(c.n[1])) < 0.6 and hsh(c.i, c.j // 3, 1901 + self.eid(c)) > 0.5:
            tone -= 0.8
        return pick(CT["shell"], tone)

    def paint_clouded(self, c):
        """くもった結晶：まだらに明るい。ふちは光る"""
        d = c.edge_dist()
        tone = 4.0 + (self.blob(c, 2.0, 1902 + self.eid(c)) - 0.5) * 1.2 + (0.9 if min(d.values()) == 0 else 0.0)
        tone += (self.tex(c, 1903) - 0.5) * 0.3
        rgb = pick(CT["clouded"], tone)
        return (*rgb[:3], 235)

    def paint_ring_gold(self, c):
        tone = self.std(c, "ring_gold", base=4.2, noise=0.25, blob=0.3, up=1.2, down=1.1, specks=0.04)
        return pick(CT["ring_gold"], tone)

    def paint_bell_metal(self, c):
        tone = self.std(c, "bell_metal", base=4.0, noise=0.2, blob=0.3, up=1.3, down=1.1, specks=0.03)
        if c.el.tags.get("bands") and abs(float(c.n[1])) < 0.6 and c.j % 4 == 1:
            tone += 0.9
        return pick(CT["bell_metal"], tone)

    def paint_thread_dark(self, c):
        tone = 3.0 + (self.tex(c, 1904) - 0.5) * 0.6 + self.bevel(c, up=0.4, down=0.4)
        return pick(CT["thread_dark"], tone)

    def paint_glow_thread(self, c):
        return self._glow(c, "glow_thread", 1905)

    def swirl(self, c, ramp_name, base):
        """光の糸の渦（上の面）：まん中から外へ回る、細い腕が3本。ほかは透ける"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        x, y = c.i - cx, c.j - cy
        r = math.hypot(x, y)
        R = min(c.W, c.H) / 2.0
        if r > R - 0.2:
            return None
        a = math.atan2(y, x)
        arm = (a * 3.0 / (2 * math.pi) + r / R * 1.4) % 1.0
        if r < 1.2 or arm < 0.24:
            rgb = pick(CT[ramp_name], base + (1.0 - r / R) * 1.2)
            return (*rgb[:3], 240)
        return None

    def paint_swirl_lit(self, c):
        return self.swirl(c, "glow_thread", 4.6)

    def paint_swirl_dark(self, c):
        return self.swirl(c, "thread_dark", 3.4)

    def paint_knot_lit(self, c):
        """結び目（光）：十字に交わる糸と、まん中の明るい点"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        x, y = c.i - cx, c.j - cy
        if abs(x) < 0.7 or abs(y) < 0.7 or abs(abs(x) - abs(y)) < 0.6:
            rgb = pick(CT["glow_thread"], 5.0 + (1.0 - math.hypot(x, y) / max(1.0, c.W / 2.0)) * 1.2)
            return (*rgb[:3], 245)
        return None



# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_well(lit):
    m = JavaModel("thread_well_%d" % (1 if lit else 0), tex_w=64, tex_h=64)
    m.box("foot", (2, 0, 2), (14, 2, 14), "shell", tags={"trim": True})
    m.box("stem", (5, 2, 5), (11, 7, 11), "shell")
    m.box("bowl_n", (2, 7, 2), (14, 11, 3.5), "shell", tags={"trim": True})
    m.box("bowl_s", (2, 7, 12.5), (14, 11, 14), "shell", tags={"trim": True})
    m.box("bowl_w", (2, 7, 3.5), (3.5, 11, 12.5), "shell", tags={"trim": True})
    m.box("bowl_e", (12.5, 7, 3.5), (14, 11, 12.5), "shell", tags={"trim": True})
    m.box("bowl_floor", (3.5, 7, 3.5), (12.5, 8, 12.5), "clouded")
    m.plane("pool", (3.5, 9.5, 3.5), (12.5, 9.5, 12.5), "swirl_lit" if lit else "swirl_dark", facing="up", glow=lit)
    if lit:
        # 立ちのぼる光の糸（細い柱が3本）
        for k, (x, z) in enumerate(((6.0, 6.5), (9.5, 7.5), (7.5, 10.0))):
            m.box("strand%d" % k, (x, 9.5, z), (x + 0.5, 14.5 - k, z + 0.5), "glow_thread", glow=True)
    return m


def build_node(lit):
    m = JavaModel("thread_node_%d" % (1 if lit else 0), tex_w=64, tex_h=64)
    m.box("foot", (3, 0, 3), (13, 3, 13), "shell", tags={"trim": True})
    m.box("post", (6, 3, 6), (10, 8, 10), "shell")
    # 輪の受け口（南を向いた、四角い輪）
    m.box("ring_top", (3, 14, 7), (13, 16, 9), "ring_gold")
    m.box("ring_bottom", (3, 8, 7), (13, 10, 9), "ring_gold")
    m.box("ring_w", (3, 10, 7), (5, 14, 9), "ring_gold")
    m.box("ring_e", (11, 10, 7), (13, 14, 9), "ring_gold")
    if lit:
        m.plane("knot_s", (5, 10, 8.6), (11, 14, 8.6), "knot_lit", facing="south", glow=True)
        m.plane("knot_n", (5, 10, 7.4), (11, 14, 7.4), "knot_lit", facing="north", glow=True)
    else:
        m.box("empty", (7.5, 11.5, 7.6), (8.5, 12.5, 8.4), "thread_dark")
    return m


def build_bell():
    m = JavaModel("silent_bell", tex_w=64, tex_h=64)
    m.box("foot", (4, 0, 4), (12, 2, 12), "shell", tags={"trim": True})
    m.box("pillar", (6.5, 2, 6.5), (9.5, 6, 9.5), "shell")
    m.box("yoke", (4, 14, 7), (12, 15, 9), "shell", tags={"trim": True})
    m.box("crown", (7, 13, 7), (9, 14, 9), "bell_metal")
    m.box("shoulder", (5.5, 11, 5.5), (10.5, 13, 10.5), "bell_metal", tags={"bands": True})
    m.box("waist", (5, 8, 5), (11, 11, 11), "bell_metal", tags={"bands": True})
    m.box("lip", (4, 6, 4), (12, 8, 12), "bell_metal", tags={"bands": True})
    return m


def build_record():
    m = JavaModel("core_record", tex_w=64, tex_h=64)
    m.box("foot", (3, 0, 4), (13, 2, 12), "shell", tags={"trim": True})
    m.box("post", (6, 2, 6.5), (10, 9, 9.5), "clouded")
    tilt = ((8, 10, 8), "x", 22.5)
    m.box("desk", (3, 9, 4), (13, 10.5, 12), "shell", rot=tilt, tags={"trim": True})
    m.box("stone", (4.5, 10.5, 5.5), (11.5, 11.5, 10.5), "clouded", rot=tilt)
    m.plane("pulse", (5, 11.52, 6), (11, 11.52, 10), "swirl_lit", facing="up", rot=tilt, glow=True)
    return m


BLOCKS = [lambda: build_well(False), lambda: build_well(True), lambda: build_node(False), lambda: build_node(True), build_bell,
          build_record]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


def cube_texture(seed, draw):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = draw(x, y, seed)
    return img


def shell_tile(x, y, seed):
    tone = 3.4 + (hsh(x, y, seed) - 0.5) * 0.4
    if x in (0, 15) or y in (0, 15):
        tone -= 0.7
    elif x in (1,) or y in (1,):
        tone += 0.5
    return (*pick(CT["shell"], tone)[:3], 255)


def conduit_texture(lit):
    """循環路の導管：暗い床板。まん中に円い導管の窓（つながると青白く光る）と、窓へのびる十字の溝"""
    def draw(x, y, seed):
        cx, cy = 7.5, 7.5
        r = math.hypot(x - cx, y - cy)
        if r < 3.2:
            if lit:
                return (*pick(CT["glow_thread"], 5.6 - r * 0.5)[:3], 255)
            return (*pick(CT["thread_dark"], 3.2 - r * 0.2)[:3], 255)
        if r < 4.2:
            return (*pick(CT["ring_gold"], 3.2 if lit else 2.6)[:3], 255)
        if abs(x - cx) < 1.0 or abs(y - cy) < 1.0:
            if lit:
                return (*pick(CT["glow_thread"], 4.2)[:3], 255)
            return (*pick(CT["thread_dark"], 2.6)[:3], 255)
        return shell_tile(x, y, seed)
    return cube_texture(1911 + (1 if lit else 0), draw)


def door_texture():
    """中枢の扉（くり返して貼る）：暗い金属に、青白い回路の線。まん中に四色の紋（四つの門の色の点）"""
    def draw(x, y, seed):
        if x in (0, 15) or y in (0, 15):
            return (*pick(CT["ring_gold"], 3.0 if (x + y) % 2 else 3.4)[:3], 255)
        if (x == 4 and 2 <= y <= 13) or (x == 11 and 2 <= y <= 13) or (y == 4 and 4 <= x <= 11) or (y == 11 and 4 <= x <= 11):
            return (*pick(CT["glow_thread"], 4.6 + hsh(x, y, seed) * 0.6)[:3], 255)
        quads = {(6, 6): "glow_sever", (9, 6): "glow_oblivion", (9, 9): "glow_silence", (6, 9): "glow_null"}
        for (qx, qy), name in quads.items():
            if qx <= x <= qx + 1 and qy <= y <= qy + 1:
                return (*pick(CT[name], 5.0)[:3], 255)
        return shell_tile(x, y, seed)
    return cube_texture(1913, draw)


def seal_texture(gate, open_):
    """門の結界（半ば透ける光の幕）：縦にゆらぐ光の筋。開くと、うすい金の光"""
    name = "glow_open" if open_ else "glow_" + gate

    def draw(x, y, seed):
        tone = 4.2 + (0.8 if x % 4 == 1 else 0.0) + math.sin(y * 0.7 + x * 1.3) * 0.4 + (hsh(x, y, seed) - 0.5) * 0.5
        alpha = (140 if x % 4 == 1 else 70) if open_ else (220 if x % 4 == 1 else 130)
        return (*pick(CT[name], tone)[:3], alpha)
    return cube_texture(1914 + GATES.index(gate) * 2 + (1 if open_ else 0), draw)


# ---------------------------------------------------------------- 持ち物の絵（16×16）

PAL = {
    # 環の欠片（金の弧）
    "R": "#FBE6B0", "r": "#DDB052", "k": "#A07224", "K": "#7C561A",
    # 断ちの刃片（白い刃。赤い一本の筋）
    "S": "#F4F7FA", "s": "#C6CED6", "z": "#8E99A5", "Z": "#56606C", "x": "#E0604E",
    # 白の多面片（白い多面体）
    "W": "#FFFFFF", "w": "#E2E4E8", "v": "#BABEC4", "V": "#8A8E96",
    # 外殻の板金（暗い金属の板）
    "P": "#616A80", "p": "#4D5568", "q": "#303644", "Q": "#1C2029", "y": "#94DAF0",
    # 脈打つ結晶（青い結晶）
    "C": "#F0FCFF", "c": "#94DAF0", "b": "#4EA6C6", "B": "#2C6E8A",
    # 門の破片（重い金属に、四色の光）
    "M": "#5C6C88", "m": "#3B4860", "n": "#232C3A", "1": "#E0604E", "2": "#F0F1F3", "3": "#6A8CD2", "4": "#9898A2",
    # 循環路の光の糸（光る糸の輪）
    "T": "#F0FCFF", "t": "#C2EEFA", "u": "#6CC2DE", "U": "#3A8AAA",
}


def ring_shard(px, py):
    """環の欠片：金の太い弧（左下から右上へ、四分の一の円）。外のふちが光る"""
    cx, cy, R = 13.0, 13.5, 9.5
    r = math.hypot(px - cx, py - cy)
    if abs(r - R) > 2.0 or px > 13.5 or py > 14.0:
        return None
    a = math.degrees(math.atan2(-(py - cy), px - cx))
    if not (95.0 < a < 175.0):
        return None
    if r > R + 1.2:
        return "R"
    if r > R:
        return "r"
    if r > R - 1.2:
        return "k"
    return "K"


def sever_edge(px, py):
    """断ちの刃片：左下から右上への細い刃。刃の背に赤い一本の筋"""
    t, v, L = along(px, py, (2.5, 13.5), (13.8, 2.2))
    if t < 0.0 or t > 1.0:
        return None
    w = 3.0 * (1.0 - t) ** 0.6 + 0.4
    if not (-w <= v <= 1.0):
        return None
    if v > 0.1:
        return "x" if 0.2 < t < 0.8 else "S"
    if v > -1.0:
        return "S"
    if v > -w + 0.9:
        return "s"
    return "z" if t > 0.3 else "Z"


def null_facet(px, py):
    """白の多面片：六角形の面のかけら。左上の面は明るく、右下の面は暗い"""
    cx, cy = 8.0, 8.0
    x, y = px - cx, py - cy
    if abs(x) > 6.0 or abs(y) > 6.5 or abs(x) * 0.58 + abs(y) > 6.8:
        return None
    if y < -0.5 and x < 1.0:
        return "W"
    if y < -0.5:
        return "w"
    if x < 0.0:
        return "v"
    return "V"


def shell_plate(px, py):
    """外殻の板金：少し傾いた暗い金属の板。上のふちが明るく、まん中に青い継ぎ目の点が2つ"""
    t, v, L = along(px, py, (2.0, 9.0), (14.0, 7.0))
    if not (0.0 <= t <= 1.0 and -4.5 <= v <= 4.5):
        return None
    if v < -3.5:
        return "P"
    if abs(v) < 0.5 and (abs(t - 0.3) < 0.04 or abs(t - 0.7) < 0.04):
        return "y"
    if v > 3.5:
        return "Q"
    return "p" if (int(t * 12) + int(v + 5)) % 4 else "q"


def pulse_crystal(px, py):
    """脈打つ結晶：縦長の六角の結晶。まん中に明るい芯（脈）"""
    cx = 8.0
    x = abs(px - cx)
    if py < 2.0 or py > 14.5:
        return None
    half = 3.6 if 5.0 <= py <= 11.5 else (3.6 - (5.0 - py) * 1.1 if py < 5.0 else 3.6 - (py - 11.5) * 1.1)
    if x > half:
        return None
    if math.hypot(px - cx, py - 8.5) < 1.4:
        return "C"
    if px < cx - 1.2:
        return "c"
    if px > cx + 1.2:
        return "B"
    return "b"


def gate_fragment(px, py):
    """門の破片：重い金属の、いびつな四角。表に、四つの門の色の点が四つ"""
    pts = [(3.0, 3.5), (13.0, 2.5), (13.5, 12.5), (2.5, 13.5)]
    for k in range(4):
        (x0, y0), (x1, y1) = pts[k], pts[(k + 1) % 4]
        if (x1 - x0) * (py - y0) - (y1 - y0) * (px - x0) < 0:
            return None
    for (qx, qy), ch in (((6, 6), "1"), ((10, 6), "2"), ((10, 10), "3"), ((6, 10), "4")):
        if abs(px - qx) < 1.1 and abs(py - qy) < 1.1:
            return ch
    if py < 5.0 or px < 4.5:
        return "M"
    if px + py > 21.0:
        return "n"
    return "m"


def circuit_thread(px, py):
    """循環路の光の糸：ゆるく巻いた光る糸の輪（2周）と、端がひとすじ下へ"""
    cx, cy = 8.0, 7.0
    r = math.hypot(px - cx, py - cy)
    if abs(r - 4.6) < 0.8:
        return "t" if px < cx else "u"
    if abs(r - 2.8) < 0.7:
        return "T"
    if abs(px - (11.0 + (py - 10.0) * 0.4)) < 0.7 and 10.0 <= py <= 14.5:
        return "U"
    return None


ICON_FNS = [("ring_shard", ring_shard), ("sever_edge", sever_edge), ("null_facet", null_facet), ("shell_plate", shell_plate),
            ("pulse_crystal", pulse_crystal), ("gate_fragment", gate_fragment), ("circuit_thread", circuit_thread)]
KIT = IconKit(PAL)
for _name, _fn in ICON_FNS:
    KIT.add(_name, art(_fn))
ICONS = KIT.names()


def cube_block(base, name, tex_name, render_type=None):
    model = {"parent": "minecraft:block/cube_all", "textures": {"all": "amemaru:block/" + tex_name}}
    if render_type:
        model["render_type"] = render_type
    write_json(os.path.join(base, "models/block", name + ".json"), model)


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(CoreThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    write_json(os.path.join(base, "blockstates/thread_well.json"),
               {"variants": {"lit=false": {"model": "amemaru:block/thread_well_0"}, "lit=true": {"model": "amemaru:block/thread_well_1"}}})
    write_json(os.path.join(base, "models/item/thread_well.json"), {"parent": "amemaru:block/thread_well_1"})
    write_json(os.path.join(base, "blockstates/thread_node.json"),
               {"variants": {"lit=false": {"model": "amemaru:block/thread_node_0"}, "lit=true": {"model": "amemaru:block/thread_node_1"}}})
    write_json(os.path.join(base, "models/item/thread_node.json"), {"parent": "amemaru:block/thread_node_1"})
    write_json(os.path.join(base, "blockstates/silent_bell.json"), {"variants": {"": {"model": "amemaru:block/silent_bell"}}})
    write_json(os.path.join(base, "models/item/silent_bell.json"), {"parent": "amemaru:block/silent_bell"})
    variants = {}
    for f, y in SOUTH_Y.items():
        v = {"model": "amemaru:block/core_record"}
        if y:
            v["y"] = y
        variants["facing=%s" % f] = v
    write_json(os.path.join(base, "blockstates/core_record.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/core_record.json"), {"parent": "amemaru:block/core_record"})
    # 導管（光る・暗い）
    for lit in (False, True):
        name = "core_conduit_%d" % (1 if lit else 0)
        conduit_texture(lit).save(os.path.join(base, "textures/block", name + ".png"))
        cube_block(base, name, name)
    write_json(os.path.join(base, "blockstates/core_conduit.json"),
               {"variants": {"lit=false": {"model": "amemaru:block/core_conduit_0"}, "lit=true": {"model": "amemaru:block/core_conduit_1"}}})
    write_json(os.path.join(base, "models/item/core_conduit.json"), {"parent": "amemaru:block/core_conduit_1"})
    # 中枢の扉
    door_texture().save(os.path.join(base, "textures/block/core_door.png"))
    cube_block(base, "core_door", "core_door")
    write_json(os.path.join(base, "blockstates/core_door.json"), {"variants": {"": {"model": "amemaru:block/core_door"}}})
    write_json(os.path.join(base, "models/item/core_door.json"), {"parent": "amemaru:block/core_door"})
    # 門の結界（門 × 開いたか）
    variants = {}
    for k, gate in enumerate(GATES):
        for open_ in (False, True):
            name = "gate_seal_%s_%s" % (gate, "open" if open_ else "closed")
            seal_texture(gate, open_).save(os.path.join(base, "textures/block", name + ".png"))
            cube_block(base, name, name, render_type="minecraft:translucent")
            variants["gate=%d,open=%s" % (k, "true" if open_ else "false")] = {"model": "amemaru:block/" + name}
    write_json(os.path.join(base, "blockstates/gate_seal.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/gate_seal.json"), {"parent": "amemaru:block/gate_seal_sever_closed"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=-30, pitch=30, scale=9.0, center=(8, 6, 8), size=(170, 180)) for m, tex in built]
        cols = 6
        rows = (len(tiles) + cols - 1) // cols
        sheet = Image.new("RGBA", (170 * cols, 180 * rows + 200), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (170 * (k % cols), 180 * (k // cols)))
        y0 = 180 * rows + 10
        flats = [conduit_texture(False), conduit_texture(True), door_texture()] + [seal_texture(g, o) for g in GATES for o in (False, True)]
        for k, t in enumerate(flats):
            sheet.alpha_composite(t.resize((64, 64), Image.NEAREST), (10 + 74 * k, y0))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((80, 80), Image.NEAREST)
            sheet.alpha_composite(icon, (10 + 90 * k, y0 + 90))
        sheet.save(os.path.join(out, "core_things_check.png"))
        print(os.path.join(out, "core_things_check.png"))
    print("ok：ブロック", len(built) + 2 + 1 + 8, "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
