"""ギルドの「街の地図」（12月22日のご指示「ギルドにある塔の地図を街の地図に変更して街の地図を載せる」。ご回答：壁に大きな絵で飾る）。

街並みと施設の構造物ファイルを、地図を組むときの位置に並べた街（check_city.py の City("start")）を真上から描き、古い羊皮紙の
地図のような色にする。施設には番号の印をつけ、壁の絵では左右に番号と名前の一覧を書く。

書き出すもの（Modの assets/amemaru/ の下）：
  textures/painting/town_map.png  壁の絵（ギルドの1階の板の壁、7×3ブロック。1ブロック128px で 896×384）
  textures/gui/town_map.png       地図の画面の絵（地図だけ。名前と「いまいる所」は画面が描く。1ブロック2px）
  town_map.json                   画面のための、地図の範囲（世界の座標。大結晶が 0, 0）と、施設の番号・名前の翻訳キー・位置

使い方:
  python3 -I tools/mapgen/build_town_map.py                # 書き出す
  python3 -I tools/mapgen/build_town_map.py --preview DIR  # 確かめの絵（大きくしたもの）も DIR に書く

街の形が変わったら（build_*.py で構造物を作り直したら）、これも作り直す。
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import check_city as cc  # noqa: E402
import city_figures as cf  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru")
PAINTING = os.path.join(ASSETS, "textures", "painting", "town_map.png")
GUI = os.path.join(ASSETS, "textures", "gui", "town_map.png")
JSON = os.path.join(ASSETS, "town_map.json")
LANG = os.path.join(ASSETS, "lang", "ja_jp.json")

# 地図の範囲（世界の x・z。両端を含む）。城壁の外まで少し、北は塔前広場と塔の入口まで
X0, X1, Z0, Z1 = cf.X0, cf.X1, cf.Z0, cf.Z1
W, D = X1 - X0 + 1, Z1 - Z0 + 1
FINE = 4                       # 色を作るときの1ブロックの px（あとで縮める）
GUI_SCALE = 2                  # 画面の絵の1ブロックの px

FONT_SERIF_B = "/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc"
FONT_SERIF_R = "/usr/share/fonts/opentype/noto/NotoSerifCJK-Medium.ttc"

PAPER = (233, 219, 186)        # 羊皮紙
PAPER_DARK = (204, 184, 142)
INK = (62, 42, 26)             # 墨（こげ茶）
INK_SOFT = (112, 86, 58)
RED = (150, 44, 32)            # 「ここ」の印
NUMBER_FILL = (250, 242, 222)

# 施設（番号の順。地図の印の位置は世界の x・z。名前は翻訳キー）。check_city.py・city_figures.py の名前の位置と同じ所
PLACES = [
    ("guild", 24, -80),
    ("storage", 50, -71),
    ("tower", 0, -166),
    ("weapon", 92, -14),
    ("armor", 70, 15),
    ("accessory", 31, -16),
    ("plaza", 0, 0),
    ("market", 10, 38),
    ("casino", 30, 86),
    ("free_market", -33, 76),
    ("fishing", -79, 49),
    ("church", -88, -4),
]
GATES = [("gate_north", 0, -114), ("gate_east", 114, 0), ("gate_south", 0, 114)]
HERE_PLACE = "guild"           # 絵を掛ける所（「いまいる所」の印）


def key(place):
    return "screen.amemaru.town_map.place." + place


def font(path, size):
    return ImageFont.truetype(path, size, index=0)


# ---------------------------------------------------------------- 色
def map_colors(city):
    """真上から見た色（0〜1 の RGB。行が z、列が x）と、城壁の外の何もない所の印"""
    H, ST, OWN = cf.top_layer(city)
    rgb, has = cf.shaded_rgb(H, ST)
    base, kind = cf.base_layer(cc)
    img = np.where(has[..., None], rgb, base)
    names = np.vectorize(lambda st: st[0] if st is not None else "")(ST)
    water = names == "water"
    leaves = np.vectorize(lambda n: n.endswith("_leaves") or n == "azalea" or n == "flowering_azalea")(names)
    empty_out = (kind == 1) & ~has
    return img, water, leaves, empty_out, H, has


def parchment(img, water, leaves, empty_out, H, has):
    """羊皮紙の地図の色にする（明るさは残し、色は少しだけ残す）"""
    paper = np.array(PAPER, dtype=np.float64) / 255.0
    dark = np.array(INK, dtype=np.float64) / 255.0
    lum = img @ np.array([0.30, 0.59, 0.11])
    lum = np.clip((lum - 0.18) / 0.72, 0.0, 1.0)
    sepia = dark[None, None, :] * (1.0 - lum[..., None]) + paper[None, None, :] * lum[..., None]
    tint = 0.62 * sepia + 0.38 * (img * np.array([1.0, 0.96, 0.86]))
    # 水は青みのある藍、木は落ち着いた緑、城壁の外の何もない所は紙のまま（薄く）
    tint[water] = 0.55 * np.array([96, 132, 150]) / 255.0 + 0.45 * tint[water]
    tint[leaves] = 0.55 * np.array([96, 118, 70]) / 255.0 + 0.45 * tint[leaves]
    tint[empty_out] = paper * 0.97
    # 建物（足もとより3ブロック以上高い所）の縁を墨で描く
    Hf = np.where(has, H, 0)
    tall = has & (Hf >= 4)
    pad = np.pad(tall, 1, mode="edge")
    edge = np.zeros_like(tall)
    for di, dj in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        edge |= tall & ~pad[1 + di:1 + di + tall.shape[0], 1 + dj:1 + dj + tall.shape[1]]
    tint[edge] = 0.35 * tint[edge] + 0.65 * dark
    return np.clip(tint, 0.0, 1.0)


def to_fine(arr):
    a = (np.clip(arr, 0, 1) * 255).astype(np.uint8)
    im = Image.fromarray(a, "RGB")
    return im.resize((im.width * FINE, im.height * FINE), Image.NEAREST)


def paper_texture(w, h, seed, strength=10.0):
    rng = np.random.default_rng(seed)
    noise = rng.normal(0.0, 1.0, (h // 4 + 1, w // 4 + 1))
    big = Image.fromarray(((noise - noise.min()) / (np.ptp(noise) + 1e-9) * 255).astype(np.uint8), "L")
    big = big.resize((w, h), Image.BICUBIC).filter(ImageFilter.GaussianBlur(2))
    fine = rng.normal(0.0, 1.0, (h, w))
    n = (np.asarray(big, dtype=np.float64) / 255.0 - 0.5) * 2.0 + fine * 0.25
    yy, xx = np.mgrid[0:h, 0:w]
    vign = ((xx - w / 2) / (w / 2)) ** 2 + ((yy - h / 2) / (h / 2)) ** 2
    return n * strength - np.clip(vign - 0.55, 0, None) * 26.0


def apply_paper(im, seed, strength=10.0):
    a = np.asarray(im, dtype=np.float64)
    n = paper_texture(im.width, im.height, seed, strength)
    a = a + n[..., None] * np.array([1.0, 0.95, 0.8])
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB")


# ---------------------------------------------------------------- 印
def marker(d, xy, number, f, r, here=False):
    x, y = xy
    if here:
        d.ellipse((x - r - 4, y - r - 4, x + r + 4, y + r + 4), outline=RED, width=max(2, r // 4))
    d.ellipse((x - r, y - r, x + r, y + r), fill=NUMBER_FILL, outline=INK, width=max(1, r // 5))
    d.text((x, y + 1), str(number), font=f, fill=RED if here else INK, anchor="mm")


def compass(d, x, y, size, f):
    d.polygon([(x, y - size), (x - size * 0.32, y), (x, y - size * 0.18), (x + size * 0.32, y)], fill=INK)
    d.polygon([(x, y + size), (x - size * 0.32, y), (x, y + size * 0.18), (x + size * 0.32, y)], outline=INK, fill=PAPER)
    d.text((x, y - size - f.size * 0.7), "北", font=f, fill=INK, anchor="mm")


def frame(d, w, h, width):
    d.rectangle((0, 0, w - 1, h - 1), outline=INK, width=width)
    d.rectangle((width + 4, width + 4, w - width - 5, h - width - 5), outline=INK_SOFT, width=max(1, width // 3))


# ---------------------------------------------------------------- 壁の絵（7×3ブロック）
def painting(fine, names, path):
    PX = 128
    w, h = 7 * PX, 3 * PX
    im = Image.new("RGB", (w, h), PAPER)
    # 真ん中の3ブロックに地図（縦に合わせる）
    margin = 14
    mh = h - margin * 2
    mw = int(round(mh * W / D))
    mx = (w - mw) // 2
    my = margin
    m = fine.resize((mw, mh), Image.LANCZOS)
    im.paste(m, (mx, my))
    d = ImageDraw.Draw(im)
    d.rectangle((mx - 2, my - 2, mx + mw + 1, my + mh + 1), outline=INK, width=2)

    def P(x, z):
        return (mx + (x - X0 + 0.5) * mw / W, my + (z - Z0 + 0.5) * mh / D)

    # 門の名前
    fg = font(FONT_SERIF_B, 15)
    for place, x, z in GATES:
        px, py = P(x, z)
        d.text((px, py), names[place], font=fg, fill=INK, anchor="mm", stroke_width=3, stroke_fill=PAPER)
    # 施設の番号
    fn = font(FONT_SERIF_B, 15)
    for i, (place, x, z) in enumerate(PLACES):
        marker(d, P(x, z), i + 1, fn, 11, here=(place == HERE_PLACE))
    # 左：題と一覧（前半）、右：一覧（後半）と方角
    ft = font(FONT_SERIF_B, 46)
    fs = font(FONT_SERIF_R, 19)
    fl = font(FONT_SERIF_B, 23)
    fnum = font(FONT_SERIF_B, 17)
    left = 30
    d.text((left, 34), names["title"], font=ft, fill=INK, anchor="lt")
    d.line((left, 98, mx - 26, 98), fill=INK_SOFT, width=2)
    d.text((left, 108), names["subtitle"], font=fs, fill=INK_SOFT, anchor="lt")
    half = (len(PLACES) + 1) // 2
    rows = [(i, p) for i, p in enumerate(PLACES)]

    def entry(x, y, i, place):
        marker(d, (x + 14, y), i + 1, fnum, 13, here=(place == HERE_PLACE))
        label = names[place]
        if place == HERE_PLACE:
            label += names["here_suffix"]
        d.text((x + 38, y + 1), label, font=fl, fill=RED if place == HERE_PLACE else INK, anchor="lm")

    y = 162
    for i, (place, _, _) in rows[:half - 2]:
        entry(left, y, i, place)
        y += 47
    rx = mx + mw + 30
    y = 50
    for i, (place, _, _) in rows[half - 2:]:
        entry(rx, y, i, place)
        y += 39
    compass(d, w - 58, h - 66, 30, font(FONT_SERIF_B, 20))
    d.text((rx, h - 34), names["hint"], font=font(FONT_SERIF_R, 16), fill=INK_SOFT, anchor="lm")
    frame(d, w, h, 6)
    im = apply_paper(im, 2212, 7.0)
    # 枠の線は紙の揺らぎの後にもう一度（くっきりさせる）
    frame(ImageDraw.Draw(im), w, h, 6)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path, optimize=False)
    return im


# ---------------------------------------------------------------- 画面の絵（地図だけ）
def gui_map(fine, path):
    w, h = W * GUI_SCALE, D * GUI_SCALE
    im = fine.resize((w, h), Image.LANCZOS)
    im = apply_paper(im, 2213, 6.0)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w - 1, h - 1), outline=INK, width=3)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    im.save(path, optimize=False)
    return im


def write_json(path):
    data = {
        "_comment": "tools/mapgen/build_town_map.py が書く。地図の範囲（世界の x・z。大結晶が 0, 0。両端を含む）と、施設の番号と位置",
        "x0": X0, "z0": Z0, "x1": X1, "z1": Z1,
        "here": HERE_PLACE,
        "places": [{"id": p, "key": key(p), "x": x, "z": z} for p, x, z in PLACES],
        "gates": [{"id": p, "key": key(p), "x": x, "z": z} for p, x, z in GATES],
    }
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def load_names():
    with open(LANG, encoding="utf-8") as f:
        lang = json.load(f)
    names = {}
    for p, _, _ in PLACES + GATES:
        names[p] = lang[key(p)]
    for k in ("title", "subtitle", "here_suffix", "hint"):
        names[k] = lang["screen.amemaru.town_map.painting." + k]
    return names


def main(argv):
    preview = argv[argv.index("--preview") + 1] if "--preview" in argv else None
    names = load_names()
    city = cc.City("start")
    img, water, leaves, empty_out, H, has = map_colors(city)
    art = parchment(img, water, leaves, empty_out, H, has)
    fine = to_fine(art)
    p = painting(fine, names, PAINTING)
    g = gui_map(fine, GUI)
    write_json(JSON)
    print("壁の絵", p.size, "画面の絵", g.size, "施設", len(PLACES))
    if preview:
        os.makedirs(preview, exist_ok=True)
        p.save(os.path.join(preview, "town_map_painting.png"))
        g.save(os.path.join(preview, "town_map_gui.png"))


if __name__ == "__main__":
    main(sys.argv[1:])
