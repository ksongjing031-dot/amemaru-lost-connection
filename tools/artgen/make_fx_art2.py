"""演出の素材（テクスチャ）の2つ目（12月9日のご要望「エフェクトの使いまわしで色しか変わらない。プレイヤーとボスの両方に、
もっと違うエフェクトを」）。make_fx_art.py と同じく、白と透明度で描く（色はゲームの中で頂点の色をかけて付ける）。

使い方: python3 tools/artgen/make_fx_art2.py [<assets/amemaru のフォルダ>]

作るもの:
  textures/fx/claw.png       3本の爪あと（64x64。左下から右上へ。まん中が太く、両はしが細い）
  textures/fx/crescent.png   三日月の刃（128x64。上のふちがいちばん明るい。u の両はしで細くなる）。飛ぶ斬撃
  textures/fx/burst.png      放射の光の筋（64x64。長さのちがう12本と、まん中の光）。打撃の衝撃
  textures/fx/swirl.png      3本の腕の渦（128x128）。渦・竜巻の足もと
  textures/fx/rune_ring.png  紋字の帯（128x32。横にくり返す。上と下に細い線）。立ちのぼる紋字の輪
"""
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_fx_art as base  # noqa: E402

if len(sys.argv) > 1:
    base.ROOT = sys.argv[1]
SS = base.SS


def make_claw():
    big = base.Big(64)
    for k in (-1, 0, 1):
        pts = []
        for i in range(25):
            t = i / 24.0
            x = 0.2 + 0.6 * t + k * 0.13 + math.sin(math.pi * t) * 0.04
            y = 0.8 - 0.6 * t + k * 0.13 - math.sin(math.pi * t) * 0.04
            pts.append((x, y, 0.012 + 0.05 * math.sin(math.pi * t) ** 1.2))
        for (x0, y0, w0), (x1, y1, w1) in zip(pts, pts[1:]):
            big.line([(x0, y0), (x1, y1)], (w0 + w1) / 2)
    a = base.soft_glow(big.result(), 1.2)
    return base.save(base.from_alpha(a), "textures/fx/claw.png")


def make_crescent():
    u, v = base.grid(128, 64)
    x = u * 2.0 - 1.0
    y = 1.0 - v
    d_outer = np.sqrt(x ** 2 + (y + 0.25) ** 2)
    d_inner = np.sqrt(x ** 2 + (y + 0.62) ** 2)
    band = np.clip((1.18 - d_outer) / 0.04, 0, 1) * np.clip((d_inner - 1.22) / 0.05, 0, 1)
    edge = np.exp(-((d_outer - 1.14) / 0.045) ** 2)
    taper = np.clip(1.0 - np.abs(x) ** 3, 0, 1)
    a = band * (0.35 + 0.65 * edge) * taper + 0.5 * edge * taper * (d_outer < 1.2)
    return base.save(base.from_alpha(a), "textures/fx/crescent.png")


def make_burst():
    u, v = base.grid(64, 64)
    x, y = u - 0.5, v - 0.5
    r = np.sqrt(x ** 2 + y ** 2) / 0.5
    ang = np.arctan2(y, x)
    rnd = random.Random(9)
    a = np.zeros_like(r)
    for k in range(12):
        th = k * math.pi * 2 / 12 + rnd.uniform(-0.12, 0.12)
        length = rnd.uniform(0.55, 1.0) if k % 2 else rnd.uniform(0.8, 1.0)
        diff = np.angle(np.exp(1j * (ang - th)))
        width = 0.05 + 0.08 * (1.0 - np.clip(r / length, 0, 1))
        spike = np.exp(-(diff * np.maximum(r, 0.15) / (width * 0.5)) ** 2) * np.clip(1.0 - r / length, 0, 1) ** 1.2
        a = np.maximum(a, spike)
    core = np.exp(-(r / 0.22) ** 2)
    a = np.clip(np.maximum(a, core) + 0.25 * np.exp(-(r / 0.5) ** 2), 0, 1)
    return base.save(base.from_alpha(a), "textures/fx/burst.png")


def make_swirl():
    u, v = base.grid(128, 128)
    x, y = u - 0.5, v - 0.5
    r = np.sqrt(x ** 2 + y ** 2) / 0.5
    ang = np.arctan2(y, x)
    a = np.zeros_like(r)
    for k in range(3):
        phase = ang - r * 2.6 * math.pi + k * 2 * math.pi / 3
        diff = np.angle(np.exp(1j * phase))
        arm = np.exp(-(diff / (0.22 + 0.25 * r)) ** 2)
        a = np.maximum(a, arm)
    fade = np.clip(1.0 - r, 0, 1) ** 0.8 * np.clip(r / 0.12, 0, 1)
    a = a * fade + 0.25 * np.exp(-(r / 0.25) ** 2)
    return base.save(base.from_alpha(np.clip(a, 0, 1)), "textures/fx/swirl.png")


def make_rune_ring():
    w, h = 128, 32
    big = Image.new("L", (w * SS, h * SS), 0)
    d = ImageDraw.Draw(big)
    d.line([0, 3 * SS, w * SS, 3 * SS], fill=170, width=SS)
    d.line([0, (h - 4) * SS, w * SS, (h - 4) * SS], fill=170, width=SS)
    rnd = random.Random(31)
    for i in range(8):
        cx = (i + 0.5) * w / 8
        cy = h / 2
        s = 4.2
        pts = [(cx + (k % 3 - 1) * s, cy + (k // 3 - 1) * s) for k in range(9)]
        used = rnd.sample(range(9), 4)
        for _ in range(rnd.randint(2, 4)):
            p, q = rnd.sample(used + [4], 2)
            d.line([pts[p][0] * SS, pts[p][1] * SS, pts[q][0] * SS, pts[q][1] * SS], fill=255, width=int(1.6 * SS))
        if rnd.random() < 0.6:
            px, py = pts[used[0]]
            r = 1.4
            d.ellipse([(px - r) * SS, (py - r) * SS, (px + r) * SS, (py + r) * SS], fill=255)
    small = big.resize((w, h), Image.LANCZOS)
    a = np.asarray(small, dtype=np.float32) / 255.0
    return base.save(base.from_alpha(base.soft_glow(a, 0.8)), "textures/fx/rune_ring.png")


if __name__ == "__main__":
    for f in (make_claw(), make_crescent(), make_burst(), make_swirl(), make_rune_ring()):
        print("wrote", f)
