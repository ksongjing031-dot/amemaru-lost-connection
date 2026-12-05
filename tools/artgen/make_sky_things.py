"""16階「天空の回廊」の仕掛けのブロック・持ち物・空の絵を作る（12月6日【補完】）。

  python3 tools/artgen/make_sky_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only silver_feather,cloud_pearl,gale_core,light_thread,skyglow_stone,twin_wing_plume,guild_key

この階の色（Phase 0-A 9章の16階：雲海の上に浮かぶ回廊。空の青・雲の白・白金と金）にそろえる。

ブロック（JavaModel の立体のモデル。表は南向き。blockstates は facing で回す）：
  bridge_pedestal    光の橋の台：白い石の低い台に、金の縁。上の面に、空色に光る輪と矢じり（橋の向きの印）
  heaven_keyhole     天門の鍵穴：白金の石の表（南）に、金の枠の空色の七宝の板と鍵穴。mode=0 冷たい石（暗い鍵穴）・mode=1 灯がそろった
                     （鍵穴が金に光る）・mode=2 開いた（鍵穴から白い光）。heaven_keyhole_0・_1・_2 の3つのモデル
  light_bridge       光の橋の床：半ば透ける、淡い金白の光の板（ふちが明るい。ゆっくりきらめく。4コマ）
  heaven_gate_panel  天門の扉の板：白金の板に、金の古代文字の筋
持ち物（16×16。続けて enhance_icons.py で32×32）：silver_feather（白銀羽）・cloud_pearl（雲鯨の涙石）・gale_core（風切りの芯）・
  light_thread（光の糸）・skyglow_stone（天輝石）・twin_wing_plume（双翼の羽根飾り）・guild_key（ギルドの鍵）
空の絵（textures/environment。client/HeavenSky.java）：
  world_edge.png  世界の縁：白い壁一面の古代文字。ひとつだけ読める言葉「観測範囲外」（伏線4。説明はしない）
  cloud_sea.png   雲海：つなぎ目のない雲のむら（くり返して貼る）
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from make_nexus_things import NexusThingPainter  # noqa: E402
from materials import hexc, hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 16階の仕掛け（tools/artgen/make_sky_things.py で生成）"
SKYT = {
    "sky_stone": ramp("#6C7480", "#8A929E", "#A8B0BB", "#C4CBD4", "#DCE1E7", "#EDF0F4", "#FAFBFD"),
    "gate_stone": ramp("#6F6C62", "#8E8A7E", "#ADA99C", "#CAC7BA", "#E2DFD4", "#F1EFE8", "#FCFBF7"),
    "gold_plate": ramp("#5A3E12", "#7C561A", "#A07224", "#C49234", "#DDB052", "#EFCB7C", "#FBE6B0"),
    "glow_gold": ramp("#8A6420", "#A87C2C", "#C6963C", "#DEB25A", "#F0CE82", "#FAE6B4", "#FFF8E6"),
    "glow_sky": ramp("#2A5A86", "#3A74A6", "#4E90C2", "#6AAAD8", "#90C6EA", "#BEDEF6", "#EEF8FF"),
    "enamel": ramp("#1A2F4E", "#22406A", "#2C5286", "#3866A0", "#4A7CB8", "#6496CC", "#86B2DE"),
    "void": ramp("#07080C", "#0D1018", "#131722", "#1A1F2C", "#232938", "#2E3546", "#3A4256"),
}


class SkyThingPainter(NexusThingPainter):
    def ramp(self, name):
        return SKYT.get(name) or super().ramp(name)

    def paint_sky_stone(self, c):
        """白い石：なめらかな白に、うすい青の影。ふち（trim）は金"""
        d = c.edge_dist()
        if c.el.tags.get("trim") and min(d.values()) == 0 and abs(float(c.n[1])) < 0.6:
            return pick(SKYT["gold_plate"], 4.4 + self.bevel(c, up=0.6, down=0.6))
        tone = self.std(c, "sky_stone", base=4.5, noise=0.2, blob=0.3, up=1.0, down=1.1, specks=0.02)
        return pick(SKYT["sky_stone"], tone)

    def paint_gate_stone(self, c):
        """白金の石：あたたかい白。細い横の溝（文字の列のあと）"""
        tone = self.std(c, "gate_stone", base=4.4, noise=0.18, blob=0.3, up=1.0, down=1.1)
        if c.W > 8 and c.H > 8 and c.j % 4 == 2 and 2 <= c.i < c.W - 2 and hsh(c.i // 2, c.j, 961 + self.eid(c)) > 0.4:
            tone -= 1.0
        return pick(SKYT["gate_stone"], tone)

    def paint_gold_plate(self, c):
        tone = self.std(c, "gold_plate", base=4.2, noise=0.25, blob=0.3, up=1.2, down=1.1, specks=0.04)
        return pick(SKYT["gold_plate"], tone)

    def paint_bridge_rune(self, c):
        """台の上の印：空色に光る輪と、橋の向き（南北）を指す二つの矢じり。ほかは透ける"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy)
        R = min(c.W, c.H) / 2.0
        if R - 1.6 <= r <= R - 0.6:
            return pick(SKYT["glow_sky"], 4.6)
        # 矢じり（上下）
        for sign in (-1, 1):
            tip = cy + sign * (R - 2.4)
            dy = (c.j - tip) * sign
            if -2.2 <= dy <= 0 and abs(c.i - cx) <= -dy * 0.9 + 0.4:
                return pick(SKYT["glow_sky"], 5.4)
        if r < 1.2:
            return pick(SKYT["glow_sky"], 6.0)
        return None

    def keyhole(self, c):
        """鍵穴の形（上の丸と、下へ少し広がる細い溝）の中か"""
        cx = (c.W - 1) / 2.0
        top = c.H * 0.32
        if math.hypot(c.i - cx, c.j - top) <= 2.3:
            return True
        y0, y1 = top + 1.0, c.H * 0.8
        if y0 <= c.j <= y1:
            t = (c.j - y0) / max(1.0, y1 - y0)
            return abs(c.i - cx) <= 0.6 + t * 1.2
        return False

    def plate(self, c, mode):
        """鍵穴の板：金の縁（2ピクセル）と、空色の七宝の面。鍵穴の所は透ける（鍵穴の板が別に描く）"""
        d = c.edge_dist()
        m = min(d.values())
        if m == 0:
            return pick(SKYT["gold_plate"], 3.2)
        if m == 1:
            return pick(SKYT["glow_gold"] if mode else SKYT["gold_plate"], 4.6 if mode else 4.4)
        if self.keyhole(c):
            return None
        tone = 2.4 + (self.tex(c, 962) - 0.5) * 0.5 + (0.9 if m == 2 else 0.0)
        if mode == 2 and m == 2:
            return pick(SKYT["glow_sky"], 5.6)
        return pick(SKYT["enamel"], tone)

    def paint_keyhole_plate_0(self, c):
        return self.plate(c, 0)

    def paint_keyhole_plate_1(self, c):
        return self.plate(c, 1)

    def paint_keyhole_plate_2(self, c):
        return self.plate(c, 2)

    def paint_keyhole_dark(self, c):
        if not self.keyhole(c):
            return None
        return pick(SKYT["void"], 1.2 + (self.tex(c, 963) - 0.5) * 0.4)

    def paint_keyhole_gold(self, c):
        if not self.keyhole(c):
            return None
        return pick(SKYT["glow_gold"], 4.6 + (self.tex(c, 964) - 0.5) * 0.6)

    def paint_keyhole_white(self, c):
        if not self.keyhole(c):
            return None
        return pick(SKYT["glow_sky"], 6.0)


# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_bridge_pedestal():
    m = JavaModel("bridge_pedestal", tex_w=64, tex_h=64)
    m.box("base", (1, 0, 1), (15, 1, 15), "sky_stone", tags={"trim": True})
    m.box("step", (2, 1, 2), (14, 3, 14), "sky_stone", tags={"trim": True})
    m.box("top", (3, 3, 3), (13, 4, 13), "gold_plate")
    for k, (x, z) in enumerate(((1, 1), (13, 1), (1, 13), (13, 13))):
        m.box("stud_%d" % k, (x, 1, z), (x + 2, 2, z + 2), "gold_plate")
    m.plane("rune", (3.5, 4.01, 3.5), (12.5, 4.01, 12.5), "bridge_rune", facing="up", glow=True)
    return m


def build_keyhole(mode):
    m = JavaModel("heaven_keyhole_%d" % mode, tex_w=64, tex_h=64)
    m.box("body", (0, 0, 0), (16, 16, 16), "gate_stone")
    m.plane("plate", (2, 1, 16.01), (14, 15, 16.01), "keyhole_plate_%d" % mode, facing="south", glow=mode > 0)
    hole = ("keyhole_dark", "keyhole_gold", "keyhole_white")[mode]
    m.plane("hole", (2, 1, 16.02), (14, 15, 16.02), hole, facing="south", glow=mode > 0)
    return m


BLOCKS = [build_bridge_pedestal, lambda: build_keyhole(0), lambda: build_keyhole(1), lambda: build_keyhole(2)]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


def light_bridge_frames():
    """光の橋の床（16×16 を4コマ）：淡い金白の光。ふちが明るく、まん中に細い光の格子。ななめの光の帯がゆっくり流れる"""
    frames = []
    for f in range(4):
        img = Image.new("RGBA", (16, 16))
        px = img.load()
        for y in range(16):
            for x in range(16):
                edge = min(x, y, 15 - x, 15 - y)
                band = ((x + y + f * 8) % 32) / 32.0
                shimmer = max(0.0, 1.0 - abs(band - 0.5) * 6.0)
                if edge == 0:
                    rgb, a = hexc("FFF4D2"), 220
                elif edge == 1:
                    rgb, a = hexc("F6E4B0"), 170
                elif x % 8 == 3 or y % 8 == 3:
                    rgb, a = hexc("F2DDA6"), 150
                else:
                    rgb, a = hexc("EAD9AE"), 112
                rgb = tuple(int(min(255, v + shimmer * 30)) for v in rgb)
                a = int(min(235, a + shimmer * 50))
                px[x, y] = (*rgb, a)
        frames.append(img)
    return frames


def gate_panel_texture():
    """天門の扉の板（16×16）：白金の板に、金の古代文字の筋（縦書きの短い線）"""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    pal = SKYT["gate_stone"]
    gold = SKYT["glow_gold"]
    for y in range(16):
        for x in range(16):
            tone = 4.6 + (hsh(x, y, 971) - 0.5) * 0.4
            if x in (0, 15) or y in (0, 15):
                tone -= 1.4
            px[x, y] = (*pick(pal, tone), 255)
    # 古代文字の筋（3列。文字ごとに、横・縦・ななめの短い画）
    for col, x0 in enumerate((3, 7, 11)):
        for row, y0 in enumerate((2, 6, 10)):
            seed = col * 7 + row
            kind = int(hsh(seed, 972) * 4)
            pts = {0: [(0, 0), (1, 0), (2, 0), (1, 1), (1, 2)],
                   1: [(0, 0), (0, 1), (0, 2), (1, 2), (2, 2)],
                   2: [(0, 0), (1, 1), (2, 2), (2, 0)],
                   3: [(0, 1), (1, 0), (2, 1), (1, 2)]}[kind]
            for dx, dy in pts:
                px[x0 + dx - 1, y0 + dy] = (*pick(gold, 4.4 + hsh(dx, dy, seed) * 1.2), 255)
    return img


# ---------------------------------------------------------------- 持ち物の絵（16×16。形を式で決めて、文字の並びにする）

PAL = {
    # 白銀羽
    "W": "#F4F6F8", "w": "#D6DCE4", "s": "#A7B1BD", "q": "#E6D8A6",
    # 雲鯨の涙石
    "C": "#E9EEF4", "c": "#C3CCD8", "d": "#8F9BAB", "h": "#FFFFFF", "b": "#AFC7E3",
    # 風切りの芯
    "g": "#8EC6D0", "G": "#C8E9EE", "e": "#F2FCFD", "k": "#4C7E8E",
    # 光の糸
    "L": "#FFF6D8", "l": "#F0D890", "m": "#C9A860", "o": "#8C6741", "O": "#C9A473",
    # 天輝石
    "B": "#5A8CC4", "n": "#2A5A86", "N": "#90C6EA", "y": "#F0CE82", "Y": "#FFF8E6",
    # 双翼の羽根飾り（灰の羽根）
    "R": "#8A929E", "r": "#B9C0C9", "x": "#5E6570", "t": "#DDB052",
    # ギルドの鍵
    "K": "#C49234", "j": "#7C561A", "H": "#EFCB7C", "a": "#6AAAD8", "A": "#BEDEF6",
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


def along(px, py, a, b):
    """点 (px, py) を、a から b への線の上の位置 t（0〜1）と、線からのずれ v（左がマイナス）に直す"""
    dx, dy = b[0] - a[0], b[1] - a[1]
    L = math.hypot(dx, dy)
    ux, uy = dx / L, dy / L
    rx, ry = px - a[0], py - a[1]
    return (rx * ux + ry * uy) / L, rx * -uy + ry * ux, L


def feather(px, py, a, b, lit, mid, shade, shaft, width=2.6):
    t, v, L = along(px, py, a, b)
    if t < -0.04 or t > 1.03:
        return None
    if abs(v) < 0.55:
        return shaft
    if t < 0.2:
        return None
    w = width * math.sin(math.pi * min(1.0, (t - 0.2) / 0.85)) ** 0.55
    if abs(v) <= w:
        if abs(v) > w - 0.9:
            return mid
        return lit if v < 0 else shade
    return None


def silver_feather(px, py):
    return feather(px, py, (2.2, 14.0), (13.6, 1.8), "W", "w", "s", "q")


def cloud_pearl(px, py):
    cx, cy, R = 8.0, 8.6, 5.9
    r = math.hypot(px - cx, py - cy)
    if r > R:
        return None
    if math.hypot(px - 5.9, py - 6.2) < 1.1:
        return "h"
    a = math.atan2(py - cy, px - cx)
    if abs(math.sin(a * 2 + r * 0.9)) < 0.22 and r > 1.5:
        return "b"
    light = math.hypot(px - 5.5, py - 6.0)
    if light < 3.4:
        return "C"
    if light < 6.4:
        return "c"
    return "d"


def gale_core(px, py):
    inA = math.hypot(px - 7.6, py - 8.6) <= 6.4
    inB = math.hypot(px - 10.2, py - 6.0) <= 5.6
    if not inA or inB:
        return None
    dB = math.hypot(px - 10.2, py - 6.0) - 5.6
    if dB < 0.9:
        return "e"
    if math.hypot(px - 7.6, py - 8.6) > 5.5:
        return "k"
    return "G" if py < 10.5 else "g"


def light_thread(px, py):
    """糸巻き：上下の木の鍔と、淡く光る糸の巻き。右下へ、ほどけた糸の端"""
    if 2.6 <= px <= 11.4 and (1.8 <= py <= 3.6 or 12.4 <= py <= 14.2):
        return "O" if py < 3.0 or (12.4 <= py < 13.2) else "o"
    if 3.6 < py < 12.4:
        if 3.6 <= px <= 10.4:
            row = int(py)
            if px < 4.6:
                return "m"
            return "L" if row % 2 == 0 else "l"
        if 5.4 <= px <= 8.6:
            return "o"
    t, v, L = along(px, py, (10.6, 9.0), (14.4, 14.6))
    if 0 <= t <= 1 and abs(v + math.sin(t * 6.0) * 0.6) < 0.55:
        return "l"
    return None


def skyglow_stone(px, py):
    pts = [(8.0, 1.2), (13.8, 4.8), (13.8, 11.2), (8.0, 14.8), (2.2, 11.2), (2.2, 4.8)]
    inside = True
    for k in range(6):
        ax, ay = pts[k]
        bx, by = pts[(k + 1) % 6]
        if (bx - ax) * (py - ay) - (by - ay) * (px - ax) < 0:
            inside = False
            break
    if not inside:
        return None
    r = math.hypot(px - 8.0, py - 8.0)
    if r < 1.3:
        return "Y"
    if r < 2.6:
        return "y"
    if px + py < 13.5:
        return "N"
    if px + py > 18.5:
        return "n"
    return "B"


def twin_wing_plume(px, py):
    if 6.0 <= px <= 10.0 and 11.2 <= py <= 12.8:
        return "t"
    white = feather(px, py, (7.2, 14.2), (2.4, 1.6), "W", "w", "s", "q", width=2.2)
    grey = feather(px, py, (8.8, 14.2), (13.6, 1.6), "r", "R", "x", "q", width=2.2)
    return white or grey


def guild_key(px, py):
    r = math.hypot(px - 4.8, py - 4.8)
    if r <= 1.5:
        return "A" if px + py < 9.6 else "a"
    if r <= 3.7:
        return "H" if px + py < 8.6 else ("K" if r < 3.0 else "j")
    t, v, L = along(px, py, (6.8, 6.8), (13.4, 13.4))
    if -0.05 <= t <= 1.0 and abs(v) <= 0.75:
        return "K" if v < 0 else "j"
    # 鍵の歯（先の4ピクセルに、ななめ下へ）
    if 0.55 <= t <= 1.0 and 0.75 < v <= 3.0:
        if 0.72 <= t <= 0.8 and v > 1.8:
            return None
        return "K" if v < 1.8 else "j"
    return None


ICON_FNS = [("silver_feather", silver_feather), ("cloud_pearl", cloud_pearl), ("gale_core", gale_core),
            ("light_thread", light_thread), ("skyglow_stone", skyglow_stone), ("twin_wing_plume", twin_wing_plume),
            ("guild_key", guild_key)]
KIT = IconKit(PAL)
for _name, _fn in ICON_FNS:
    KIT.add(_name, art(_fn))
ICONS = KIT.names()


# ---------------------------------------------------------------- 空の絵

def periodic_noise(size, seed, lo=2, hi=48, power=1.7):
    rng = np.random.default_rng(seed)
    f = np.fft.fftfreq(size) * size
    fx, fy = np.meshgrid(f, f)
    rad = np.hypot(fx, fy)
    amp = np.where((rad >= lo) & (rad <= hi), 1.0 / np.maximum(rad, 1.0) ** power, 0.0)
    phase = rng.uniform(0, 2 * np.pi, (size, size))
    spec = amp * np.exp(1j * phase)
    n = np.real(np.fft.ifft2(spec))
    n -= n.min()
    n /= max(1e-9, n.max())
    return n


def cloud_sea():
    """雲海（256×256。くり返しても、つなぎ目が見えない）。白い雲のかたまりと、うすい青の影。すきまは透ける"""
    size = 256
    n = periodic_noise(size, 1606, lo=2, hi=40, power=1.6)
    detail = periodic_noise(size, 1607, lo=16, hi=96, power=1.2)
    v = n * 0.8 + detail * 0.2
    alpha = np.clip((v - 0.40) / 0.22, 0, 1)
    alpha = alpha * alpha * (3 - 2 * alpha)
    # 影：上（北）からの光。少し北の値との差で、かたまりの南がわを青く
    shade = np.clip((np.roll(v, 3, axis=0) - v) * 6.0 + 0.5, 0, 1)
    top = np.array(hexc("FFFFFF"), dtype=float)
    low = np.array(hexc("B9C8DC"), dtype=float)
    t = np.clip(0.25 + (v - 0.4) * 1.6 - shade * 0.35, 0, 1)[..., None]
    rgb = low + (top - low) * t
    out = np.dstack([rgb, alpha * 235]).astype(np.uint8)
    return Image.fromarray(out, "RGBA")


def glyph(draw, x, y, w, h, seed, color):
    """古代文字をひとつ（2〜4画。横・縦・ななめの線と、小さな輪）"""
    strokes = 2 + int(hsh(seed, 981) * 3)
    for k in range(strokes):
        kind = int(hsh(seed, k, 982) * 5)
        a = hsh(seed, k, 983)
        b = hsh(seed, k, 984)
        if kind == 0:
            yy = y + int(a * h)
            draw.line([(x, yy), (x + w, yy)], fill=color, width=2)
        elif kind == 1:
            xx = x + int(a * w)
            draw.line([(xx, y), (xx, y + h)], fill=color, width=2)
        elif kind == 2:
            draw.line([(x, y + int(a * h)), (x + w, y + int(b * h))], fill=color, width=2)
        elif kind == 3:
            r = 2 + int(a * 3)
            cx, cy = x + int(b * w), y + h // 2
            draw.ellipse([cx - r, cy - r, cx + r, cy + r], outline=color, width=2)
        else:
            xx = x + int(a * w)
            draw.line([(xx, y + h // 2), (xx, y + h)], fill=color, width=2)
            draw.line([(xx, y + h // 2), (x + w, y + h // 2)], fill=color, width=2)


def world_edge():
    """世界の縁（512×320）：白い壁一面の古代文字。下のほうに一行、読める言葉「観測範囲外」（少しかすれる）。上のふちは空に溶ける"""
    W, H = 512, 320
    base = np.zeros((H, W, 4), dtype=float)
    n = periodic_noise(512, 1608, lo=3, hi=60, power=1.4)[:H, :W]
    wall = np.array(hexc("E9EDF2"), dtype=float)
    shade = np.array(hexc("C2CAD6"), dtype=float)
    base[..., :3] = shade + (wall - shade) * np.clip(0.5 + (n - 0.5) * 1.6, 0, 1)[..., None]
    fade = np.clip(np.arange(H) / (H * 0.22), 0, 1)[:, None]
    base[..., 3] = 245 * fade
    img = Image.fromarray(base.astype(np.uint8), "RGBA")
    d = ImageDraw.Draw(img)
    carve = (150, 160, 176, 255)
    # 古代文字の列（石を積んだ継ぎ目と、刻まれた文字）
    for row, y in enumerate(range(40, H - 20, 30)):
        d.line([(0, y - 6), (W, y - 6)], fill=(200, 207, 217, 255), width=1)
        for col, x in enumerate(range(8 + (row % 2) * 9, W - 16, 19)):
            if 196 <= y <= 254 and 150 <= x <= 360:
                continue
            if hsh(row, col, 985) < 0.12:
                continue
            glyph(d, x, y, 12, 16, row * 97 + col, carve)
    # ひとつだけ読める言葉（ほかの文字より少し大きく、深く刻まれている）
    font = ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc", 36)
    text = "観測範囲外"
    tw = d.textlength(text, font=font)
    tx, ty = (W - tw) / 2, 204
    layer = Image.new("RGBA", (W, H))
    ImageDraw.Draw(layer).text((tx, ty), text, font=font, fill=(96, 108, 128, 255))
    # 少しかすれる（ところどころ、刻みが浅い）
    la = np.array(layer)
    mask = periodic_noise(512, 1609, lo=12, hi=90, power=1.0)[:H, :W]
    la[..., 3] = (la[..., 3] * np.clip(0.55 + (mask - 0.3) * 1.4, 0.35, 1.0)).astype(np.uint8)
    img.alpha_composite(Image.fromarray(la, "RGBA"))
    return img


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(SkyThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    write_json(os.path.join(base, "blockstates/bridge_pedestal.json"), {"variants": {"": {"model": "amemaru:block/bridge_pedestal"}}})
    write_json(os.path.join(base, "models/item/bridge_pedestal.json"), {"parent": "amemaru:block/bridge_pedestal"})
    variants = {}
    for f, y in SOUTH_Y.items():
        for mode in (0, 1, 2):
            v = {"model": "amemaru:block/heaven_keyhole_%d" % mode}
            if y:
                v["y"] = y
            variants["facing=%s,mode=%d" % (f, mode)] = v
    write_json(os.path.join(base, "blockstates/heaven_keyhole.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/heaven_keyhole.json"), {"parent": "amemaru:block/heaven_keyhole_1"})
    # 光の橋の床（半ば透ける。4コマ）と、天門の扉の板
    frames = light_bridge_frames()
    strip = Image.new("RGBA", (16, 16 * len(frames)))
    for k, fr in enumerate(frames):
        strip.paste(fr, (0, 16 * k))
    strip.save(os.path.join(base, "textures/block/light_bridge.png"))
    write_json(os.path.join(base, "textures/block/light_bridge.png.mcmeta"), {"animation": {"frametime": 6, "interpolate": True}})
    write_json(os.path.join(base, "models/block/light_bridge.json"),
               {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent",
                "textures": {"all": "amemaru:block/light_bridge"}})
    write_json(os.path.join(base, "blockstates/light_bridge.json"), {"variants": {"": {"model": "amemaru:block/light_bridge"}}})
    write_json(os.path.join(base, "models/item/light_bridge.json"), {"parent": "amemaru:block/light_bridge"})
    gate_panel_texture().save(os.path.join(base, "textures/block/heaven_gate_panel.png"))
    write_json(os.path.join(base, "models/block/heaven_gate_panel.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "amemaru:block/heaven_gate_panel"}})
    write_json(os.path.join(base, "blockstates/heaven_gate_panel.json"), {"variants": {"": {"model": "amemaru:block/heaven_gate_panel"}}})
    write_json(os.path.join(base, "models/item/heaven_gate_panel.json"), {"parent": "amemaru:block/heaven_gate_panel"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    env = os.path.join(base, "textures/environment")
    os.makedirs(env, exist_ok=True)
    world_edge().save(os.path.join(env, "world_edge.png"))
    cloud_sea().save(os.path.join(env, "cloud_sea.png"))
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150 if k == 0 else -30, pitch=20, scale=9.0, center=(8, 8, 8), size=(200, 220))
                 for k, (m, tex) in enumerate(built)]
        sheet = Image.new("RGBA", (1100, 640), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        sheet.alpha_composite(strip.resize((48, 192), Image.NEAREST), (820, 10))
        sheet.alpha_composite(gate_panel_texture().resize((96, 96), Image.NEAREST), (900, 10))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA")
            icon = icon.resize((64, 64), Image.NEAREST)
            sheet.alpha_composite(icon, (20 + 72 * k, 226))
        edge = Image.open(os.path.join(env, "world_edge.png")).convert("RGBA").resize((512, 320))
        bg = Image.new("RGBA", edge.size, (120, 170, 220, 255))
        bg.alpha_composite(edge)
        sheet.alpha_composite(bg, (10, 310))
        clouds = Image.open(os.path.join(env, "cloud_sea.png")).convert("RGBA")
        cbg = Image.new("RGBA", (512, 256), (90, 140, 200, 255))
        cbg.alpha_composite(clouds, (0, 0))
        cbg.alpha_composite(clouds, (256, 0))
        sheet.alpha_composite(cbg.resize((512, 256)), (560, 340))
        sheet.save(os.path.join(out, "sky_things_check.png"))
        print(os.path.join(out, "sky_things_check.png"))
    print("ok：ブロック", len(built) + 2, "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
