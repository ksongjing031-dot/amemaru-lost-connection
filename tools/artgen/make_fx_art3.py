"""演出の素材（テクスチャ）の3つ目（12月9日のご要望「NULLの攻撃が少し見ずらい」「NULLの攻撃が地味。もっと攻撃のモーションや
エフェクトを追加する」【補完】）。20階の白い虚空では、足し合わせる光（白・金）は白い床と白い空に溶けて見えない。NULL の演出は、
ふつうの半透明（墨の黒・切れた糸の紅・光輪の濃い金）で描くので、形のはっきりした素材を足す。make_fx_art.py と同じく、白と透明度で
描く（色はゲームの中で頂点の色をかけて付ける）。

使い方: python3 tools/artgen/make_fx_art3.py [<assets/amemaru のフォルダ>]

作るもの:
  textures/fx/zero_sign.png  ∅の紋（64x64。輪と、右上から左下へ輪をはみ出す斜めの線。NULL の印）
  textures/fx/ink.png        墨のしぶき（64x64。ゆがんだ丸と、まわりに飛んだしずく。打った所の床）
  textures/fx/thread.png     ほどけた糸の帯（64x16。横にくり返す。まん中の太い糸と、よじれた細い糸）
"""
import math
import os
import random
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_fx_art as base  # noqa: E402

if len(sys.argv) > 1:
    base.ROOT = sys.argv[1]


def make_zero_sign():
    u, v = base.grid(64, 64)
    x, y = u - 0.5, v - 0.5
    r = np.sqrt(x ** 2 + y ** 2) / 0.5
    ring = np.exp(-((r - 0.62) / 0.075) ** 2)
    # 右上から左下への斜めの線（輪を少しはみ出す）
    d = np.abs(x + y) / math.sqrt(2.0)
    along = np.abs(x - y) / math.sqrt(2.0)
    slash = np.exp(-(d / 0.045) ** 2) * np.clip((0.47 - along) / 0.04, 0, 1)
    a = np.clip(np.maximum(ring, slash), 0, 1)
    # ふちを少しやわらかく
    a = np.clip(a * 1.15, 0, 1)
    return base.save(base.from_alpha(a), "textures/fx/zero_sign.png")


def make_ink():
    u, v = base.grid(64, 64)
    x, y = u - 0.5, v - 0.5
    r = np.sqrt(x ** 2 + y ** 2)
    ang = np.arctan2(y, x)
    rnd = random.Random(20)
    # ゆがんだ丸（角度で半径が波打つ）
    wobble = 0.24 + 0.035 * np.sin(ang * 5 + 0.7) + 0.025 * np.sin(ang * 9 + 2.1) + 0.02 * np.sin(ang * 13 + 4.0)
    blob = np.clip((wobble - r) / 0.02, 0, 1)
    a = blob.copy()
    # 飛んだしずく
    for _ in range(14):
        th = rnd.uniform(0, math.pi * 2)
        dist = rnd.uniform(0.28, 0.46)
        size = rnd.uniform(0.012, 0.035)
        cx, cy = math.cos(th) * dist, math.sin(th) * dist
        drop = np.clip((size - np.sqrt((x - cx) ** 2 + (y - cy) ** 2)) / 0.008, 0, 1)
        a = np.maximum(a, drop)
        # 中心からしずくへの細い筋
        if rnd.random() < 0.5:
            t = np.clip((x * cx + y * cy) / (cx * cx + cy * cy), 0, 1)
            px, py = cx * t, cy * t
            streak = np.exp(-(np.sqrt((x - px) ** 2 + (y - py) ** 2) / 0.006) ** 2) * (t > 0.4)
            a = np.maximum(a, streak * 0.8)
    # 真ん中ほど少し濃く（ふちが少し透ける）
    a = a * (0.8 + 0.2 * np.clip(1.0 - r / 0.3, 0, 1))
    return base.save(base.from_alpha(np.clip(a, 0, 1)), "textures/fx/ink.png")


def make_thread():
    w, h = 64, 16
    u, v = base.grid(w, h)
    a = np.zeros_like(u)
    # まん中の太い糸（横にくり返す：u の周期1の波）
    center = 0.5 + 0.05 * np.sin(u * 2 * math.pi * 2)
    a = np.maximum(a, np.exp(-((v - center) / 0.09) ** 2))
    # よじれた細い糸（2本。周期1）
    for k, (amp, freq, phase) in enumerate(((0.22, 1, 0.0), (0.18, 2, 1.7))):
        line = 0.5 + amp * np.sin(u * 2 * math.pi * freq + phase)
        a = np.maximum(a, 0.75 * np.exp(-((v - line) / 0.05) ** 2))
    # ところどころ、ほつれ（短い毛羽。周期1になるよう、u の整数位置に合わせる）
    rnd = random.Random(7)
    for _ in range(6):
        cu = rnd.random()
        cv = rnd.choice((0.25, 0.75))
        du = np.minimum(np.abs(u - cu), 1.0 - np.abs(u - cu))
        a = np.maximum(a, 0.5 * np.exp(-(du / 0.02) ** 2) * np.exp(-((v - cv) / 0.12) ** 2))
    return base.save(base.from_alpha(np.clip(a, 0, 1)), "textures/fx/thread.png")


if __name__ == "__main__":
    for f in (make_zero_sign(), make_ink(), make_thread()):
        print("wrote", f)
