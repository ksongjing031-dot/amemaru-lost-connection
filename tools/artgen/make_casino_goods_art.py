"""12月14日：カジノの景品（ガベル・起き上がりのメダル・強運のお香・大当たりの霊薬・七色のキャンディー）、ポッカの釣り具屋の竿
（釣り竿・いい釣り竿・すごい釣り竿と、投げている間の絵）、強運の状態の印の絵を描く（32×32。印は18×18）。

竿は、ポッカの五十年竿の絵（textures/item/pokka_rod.png・pokka_rod_cast.png）の形のまま、色だけを変える。
使い方: python3 -I tools/artgen/make_casino_goods_art.py
"""
import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "textures")
ITEM = os.path.join(TEX, "item")
EFFECT = os.path.join(TEX, "mob_effect")

OUTLINE = (38, 22, 30, 255)


def new(size=32):
    return Image.new("RGBA", (size, size), (0, 0, 0, 0))


def outline(img, color=OUTLINE):
    """色のある所のまわり（上下左右）に、縁の色を置く。"""
    w, h = img.size
    src = img.load()
    out = img.copy()
    dst = out.load()
    for y in range(h):
        for x in range(w):
            if src[x, y][3] != 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and src[nx, ny][3] != 0:
                    dst[x, y] = color
                    break
    return out


def shade(c, f):
    return tuple(max(0, min(255, int(round(v * f)))) for v in c[:3]) + (255,)


def save(img, *path):
    full = os.path.join(*path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)
    print("wrote", os.path.relpath(full, ROOT))


# ---------------------------------------------------------------- ガベル（木づち。金の帯と紫の飾り）

def gavel():
    img = new()
    d = ImageDraw.Draw(img)
    # 柄（左下から右上へ）
    handle_dark, handle, handle_lit = (92, 52, 24, 255), (139, 84, 40, 255), (186, 122, 64, 255)
    for i in range(14):
        x, y = 6 + i, 27 - i
        d.point((x, y), handle)
        d.point((x + 1, y), handle_lit)
        d.point((x, y - 1), handle_dark)
    # 柄の先の玉（紫の飾り）
    d.rectangle((4, 26, 6, 28), fill=(120, 60, 170, 255))
    d.point((5, 27), (190, 140, 235, 255))
    # 頭（柄に直角な、斜めの円柱）
    cx, cy = 20.5, 10.5
    ang = math.radians(45)
    length, thick = 17.0, 8.0
    ux, uy = math.cos(ang), -math.sin(ang)       # 柄の向き
    vx, vy = -uy, ux                            # 頭の向き（柄に直角）
    wood_dark, wood, wood_lit = (74, 40, 20, 255), (112, 62, 30, 255), (158, 96, 48, 255)
    gold_dark, gold, gold_lit = (160, 110, 30, 255), (232, 180, 60, 255), (255, 232, 140, 255)
    px = img.load()
    for y in range(32):
        for x in range(32):
            rx, ry = x + 0.5 - cx, y + 0.5 - cy
            a = rx * vx + ry * vy       # 頭の長さの向き
            b = rx * ux + ry * uy       # 頭の太さの向き
            if abs(a) <= length / 2 and abs(b) <= thick / 2:
                band = abs(abs(a) - (length / 2 - 2.6)) < 1.2
                edge = abs(a) > length / 2 - 0.9
                base = (gold_dark, gold, gold_lit) if band or edge else (wood_dark, wood, wood_lit)
                t = b / (thick / 2)
                px[x, y] = base[2] if t > 0.45 else base[0] if t < -0.45 else base[1]
    # 頭のきらめき
    d.point((23, 6), (255, 250, 220, 255))
    d.point((24, 7), (255, 250, 220, 255))
    return outline(img)


# ---------------------------------------------------------------- 起き上がりのメダル（金のメダルと、紫の綬。上向きの羽）

def revive_medal():
    img = new()
    d = ImageDraw.Draw(img)
    # 綬（リボン）
    d.polygon([(9, 1), (14, 1), (17, 11), (13, 13)], fill=(122, 63, 178, 255))
    d.polygon([(23, 1), (18, 1), (15, 11), (19, 13)], fill=(164, 108, 214, 255))
    d.line([(11, 1), (15, 11)], fill=(236, 226, 248, 255))
    d.line([(21, 1), (17, 11)], fill=(236, 226, 248, 255))
    # メダル
    cx, cy, r = 16, 19, 10
    px = img.load()
    for y in range(32):
        for x in range(32):
            dist = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if dist <= r:
                if dist > r - 1.6:
                    col = (196, 132, 30, 255)
                elif (x - cx) + (y - cy) < -4:
                    col = (255, 226, 120, 255)
                elif (x - cx) + (y - cy) > 5:
                    col = (214, 152, 40, 255)
                else:
                    col = (244, 190, 70, 255)
                px[x, y] = col
    # 上向きの羽（起き上がる）
    white, sky = (255, 252, 236, 255), (150, 220, 255, 255)
    d.polygon([(16, 12), (20, 17), (17, 17), (17, 24), (15, 24), (15, 17), (12, 17)], fill=white)
    d.line([(16, 14), (16, 23)], fill=sky)
    d.point((11, 20), white)
    d.point((21, 20), white)
    d.point((10, 21), sky)
    d.point((22, 21), sky)
    return outline(img)


# ---------------------------------------------------------------- 強運のお香（金の香炉と、立ちのぼる金の煙）

def fortune_incense():
    img = new()
    d = ImageDraw.Draw(img)
    # 香炉
    d.ellipse((7, 18, 25, 29), fill=(214, 152, 40, 255))
    d.rectangle((7, 18, 25, 23), fill=(214, 152, 40, 255))
    d.ellipse((7, 15, 25, 21), fill=(160, 104, 26, 255))
    d.ellipse((9, 16, 23, 20), fill=(60, 36, 30, 255))
    d.line([(9, 24), (23, 24)], fill=(255, 220, 120, 255))
    d.rectangle((10, 28, 12, 30), fill=(160, 104, 26, 255))
    d.rectangle((20, 28, 22, 30), fill=(160, 104, 26, 255))
    # 香の棒と火
    d.line([(16, 9), (16, 17)], fill=(120, 72, 44, 255))
    d.point((16, 8), (255, 120, 60, 255))
    # 煙（金色のうず）
    smoke = [(15, 6), (14, 5), (14, 4), (15, 3), (17, 3), (18, 2), (18, 1), (12, 7), (11, 6), (20, 5), (21, 4)]
    for i, (x, y) in enumerate(smoke):
        d.point((x, y), (255, 236, 150, 255) if i % 2 == 0 else (250, 210, 110, 255))
    img = outline(img)
    # 煙の一部は縁なしで、淡く
    px = img.load()
    for (x, y) in ((13, 2), (19, 6), (10, 4), (22, 2)):
        px[x, y] = (255, 246, 200, 170)
    return img


# ---------------------------------------------------------------- 大当たりの霊薬（虹色にきらめく丸い瓶）

def jackpot_elixir():
    img = new()
    d = ImageDraw.Draw(img)
    # 瓶の首と栓
    d.rectangle((13, 3, 18, 6), fill=(150, 96, 52, 255))
    d.rectangle((14, 6, 17, 10), fill=(214, 236, 246, 255))
    # 丸い胴（中身は七色の帯）
    cx, cy, r = 15.5, 19.5, 10
    rainbow = [(233, 64, 64), (244, 146, 52), (247, 214, 70), (96, 200, 90), (70, 170, 230), (92, 100, 220), (170, 90, 210)]
    px = img.load()
    for y in range(32):
        for x in range(32):
            dist = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if dist <= r:
                if y < cy - 4:
                    col = (226, 242, 250, 255)       # 上の空いている所（ガラス）
                else:
                    band = int((x + y * 0.6) / 3.2) % len(rainbow)
                    col = rainbow[band] + (255,)
                if dist > r - 1.2:
                    col = shade(col, 0.82)
                px[x, y] = col
    # ガラスの光と、金の星
    d.line([(9, 15), (9, 19)], fill=(255, 255, 255, 255))
    d.point((10, 14), (255, 255, 255, 255))
    for (x, y) in ((20, 21), (13, 24)):
        d.point((x, y), (255, 248, 200, 255))
        d.point((x - 1, y), (255, 226, 120, 255))
        d.point((x + 1, y), (255, 226, 120, 255))
        d.point((x, y - 1), (255, 226, 120, 255))
        d.point((x, y + 1), (255, 226, 120, 255))
    return outline(img)


# ---------------------------------------------------------------- 七色のキャンディー（剛力キャンディーの形で、虹の縞）

def lucky_candy():
    base = Image.open(os.path.join(ITEM, "candy_strength.png")).convert("RGBA")
    img = base.copy()
    px = img.load()
    rainbow = [(236, 72, 72), (246, 152, 56), (248, 216, 72), (102, 204, 96), (72, 176, 232), (100, 104, 224), (178, 96, 214)]
    for y in range(32):
        for x in range(32):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (r * 3 + g * 6 + b) / 10.0
            if lum < 110:
                continue      # 縁と、包み紙の影はそのまま
            sat = max(r, g, b) - min(r, g, b)
            if sat < 40:
                continue      # 白っぽい所（光）はそのまま
            band = int((x - y + 64) / 3) % len(rainbow)
            col = rainbow[band]
            f = 0.78 + 0.35 * (lum - 110) / 145.0
            px[x, y] = shade(col + (255,), f)
    return img


# ---------------------------------------------------------------- 竿（ポッカの五十年竿の形で、色を変える）

LINE_COLORS = {(229, 209, 124), (232, 211, 156), (228, 213, 90)}


def recolor_rod(src, ramp, line_color, sparkle=None):
    img = src.copy()
    px = img.load()
    for y in range(img.size[1]):
        for x in range(img.size[0]):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            if (r, g, b) in LINE_COLORS:
                px[x, y] = line_color
                continue
            lum = (r * 3 + g * 6 + b) / 10.0
            if lum < 60:
                px[x, y] = ramp[0]
            elif lum < 100:
                px[x, y] = ramp[1]
            elif lum < 150:
                px[x, y] = ramp[2]
            elif lum < 185:
                px[x, y] = ramp[3]
            else:
                px[x, y] = ramp[4]
    if sparkle:
        for (x, y) in sparkle:
            if img.getpixel((x, y))[3] != 0:
                px[x, y] = (255, 255, 255, 255)
    return img


RODS = {
    # 釣り竿：白木（明るい木の色）と、灰色の糸
    "plain_rod": ([(52, 36, 22, 255), (104, 76, 46, 255), (158, 120, 78, 255), (196, 160, 112, 255), (222, 196, 150, 255)],
                  (196, 196, 204, 255), None),
    # いい釣り竿：青竹と、水色の糸
    "good_rod": ([(22, 52, 30, 255), (40, 102, 52, 255), (78, 156, 76, 255), (130, 196, 102, 255), (186, 226, 150, 255)],
                 (150, 214, 255, 255), None),
    # すごい釣り竿：群青の竿と金の飾り、光る糸
    "great_rod": ([(26, 22, 58, 255), (52, 58, 128, 255), (230, 176, 52, 255), (94, 112, 196, 255), (255, 226, 130, 255)],
                  (170, 250, 255, 255), [(26, 12), (26, 20)]),
}


def rods():
    rod = Image.open(os.path.join(ITEM, "pokka_rod.png")).convert("RGBA")
    cast = Image.open(os.path.join(ITEM, "pokka_rod_cast.png")).convert("RGBA")
    out = {}
    for name, (ramp, line, sparkle) in RODS.items():
        out[name] = recolor_rod(rod, ramp, line, sparkle)
        out[name + "_cast"] = recolor_rod(cast, ramp, line)
    return out


# ---------------------------------------------------------------- 強運の状態の印（18×18。金の四つ葉）

def fortune_effect():
    img = new(18)
    px = img.load()
    gold, lit, dark = (236, 182, 52, 255), (255, 232, 140, 255), (176, 120, 30, 255)
    # 4枚の葉（ハートの形を丸2つで）。真ん中に十字のすき間を空けて、四つ葉に見えるように
    leaves = [((4.6, 5.6), (5.6, 4.6)), ((12.4, 5.6), (11.4, 4.6)), ((4.6, 11.4), (5.6, 12.4)), ((12.4, 11.4), (11.4, 12.4))]
    for (a, b) in leaves:
        for y in range(18):
            for x in range(18):
                if math.hypot(x + 0.5 - a[0], y + 0.5 - a[1]) <= 2.6 or math.hypot(x + 0.5 - b[0], y + 0.5 - b[1]) <= 2.6:
                    px[x, y] = gold
    for i in range(18):
        px[8, i] = (0, 0, 0, 0)
        px[i, 8] = (0, 0, 0, 0)
    # 葉の光
    for (x, y) in ((4, 4), (5, 4), (12, 4), (4, 12)):
        px[x, y] = lit
    # 真ん中の小さな芯
    px[8, 8] = dark
    return outline(img, (60, 36, 20, 255))


def main():
    save(gavel(), ITEM, "gavel.png")
    save(revive_medal(), ITEM, "revive_medal.png")
    save(fortune_incense(), ITEM, "fortune_incense.png")
    save(jackpot_elixir(), ITEM, "jackpot_elixir.png")
    save(lucky_candy(), ITEM, "lucky_candy.png")
    for name, img in rods().items():
        save(img, ITEM, name + ".png")
    save(fortune_effect(), EFFECT, "fortune.png")


if __name__ == "__main__":
    main()
