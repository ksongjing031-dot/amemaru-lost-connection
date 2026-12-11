"""ボスごとのHPの帯の枠（11月27日）。

  python3 tools/artgen/make_boss_bars.py [リポジトリ] [確認画像の出力先]

11月27日のご指示「ボスのHPバーはオリジナルでそれぞれのボスのデザインにする」【補完】。256×24 の枠を、ボスごとの材質と飾りで描く
（textures/gui/boss_bar/<ボス>.png）。まん中の帯の所（x 20〜235・y 9〜14）は、ゲームが帯の色で塗るので、暗い縁取りだけ描いて
中は空けておく。描き方は client/BossHpBar.java（帯は何本あっても1本ぶんの高さ。残りの本数は名前の右に「×3」）。

  草原の主ヴェルドホーン  苔むした石の板と、両はしの象牙の角
  森番の古樹オールドウォード  木の皮の板（縦の木目）と、両はしの葉と光る節
  大水門の番人ハイドラム  青銅の板と鋲、両はしの水門のハンドル、水のしずく
  祈りの残響カンターレ  白い大理石と金の縁、両はしの金の鈴
  古代守護者  白い石の板と格子の溝、両はしの翠の立方体
  村長の残響オルド  暗い木の板に積もる雪と毛皮の縁、両はしの金の鎖の輪
  鏡像獣リフレクタ  面のある鏡の板と紫のふち、両はしのプリズムのかけら
  声なき湖主ムーネ  水の板と波紋、両はしの巻いた光るひげと真珠
  近衛隊長ヴァルグリム  近衛の青い板と白銀の鎖、両はしの盾
  忘却の女王（12月1日に足した）  霜の白銀の板と、うすいオーロラの帯（緑と紫）、両はしの記憶の結晶の冠
  掘削機兵グランドボーラー（12月1日に足した）  黒曜石の板と真鍮の鋲・青い回路の線、両はしの掘削の刃
  炉心の巨人フォージハート（12月1日に足した）  黒鉄の板に赤く焼けた継ぎ目と真鍮の鋲、両はしの金床と燃える火
  天門の双翼アルエとルエ（12月6日に足した）  白金の板。左半分に金、右半分に空色の細い線（白の翼と灰の翼）。上の縁に羽根の列、
                                            両はしは、左に白の翼・右に灰の翼（左右で色がちがう。2体1組）

12月1日：10〜12階のボスの枠がなかった（黒と紫の「絵がない」模様になる）ので足した。枠のないボスは、ゲームが default の枠を使う
（client/BossHpBar.java の frame）。
"""
import math
import os
import sys

from PIL import Image, ImageDraw

W, H = 256, 24
SLOT = (19, 8, 236, 15)  # 帯の所の外側の縁（この内側は空ける）


def hexc(s, a=255):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def mix(c1, c2, t):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * t)) for i in range(4))


OUT = hexc("0B0D12")


def plate(img, top, bottom, light, dark, x0=12, x1=243, y0=5, y1=18):
    """丸いはしの板。上から下へ明るい色 → 暗い色。ふちに暗い線、上に明るい線。"""
    d = ImageDraw.Draw(img)
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, (y1 - y0))
        col = mix(top, bottom, t)
        d.line([(x0 + 2, y), (x1 - 2, y)], fill=col)
    d.rounded_rectangle([x0, y0, x1, y1], radius=3, outline=OUT)
    d.line([(x0 + 3, y0 + 1), (x1 - 3, y0 + 1)], fill=light)
    d.line([(x0 + 3, y1 - 1), (x1 - 3, y1 - 1)], fill=dark)


def slot(img):
    d = ImageDraw.Draw(img)
    x0, y0, x1, y1 = SLOT
    d.rectangle([x0, y0, x1, y1], outline=OUT)
    d.line([(x0 + 1, y1 + 1), (x1, y1 + 1)], fill=hexc("FFFFFF", 60))
    # 中は空ける
    for y in range(y0 + 1, y1):
        for x in range(x0 + 1, x1):
            img.putpixel((x, y), (0, 0, 0, 0))


def both_ends(img, draw_cap):
    """左のはしの飾りを描き、左右を写して右にも。"""
    cap = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    draw_cap(cap)
    img.alpha_composite(cap, (0, 0))
    img.alpha_composite(cap.transpose(Image.FLIP_LEFT_RIGHT), (W - 24, 0))


def speckle(img, color, step, seed, y0=5, y1=18, x0=14, x1=242):
    import random
    rnd = random.Random(seed)
    for _ in range(step):
        x = rnd.randint(x0, x1)
        y = rnd.randint(y0, y1)
        if SLOT[0] <= x <= SLOT[2] and SLOT[1] <= y <= SLOT[3]:
            continue
        img.putpixel((x, y), color)


# ---------------------------------------------------------------- ボスごと

def veldhorn():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("8E826B"), hexc("5E5646"), hexc("B5A98E"), hexc("3E382E"))
    speckle(img, hexc("6F9A45"), 90, 1, y0=5, y1=8)
    speckle(img, hexc("4E6E32"), 40, 2)
    speckle(img, hexc("A99C82"), 50, 3)

    def cap(c):
        d = ImageDraw.Draw(c)
        # 象牙の角（外へ反り、上へ）
        pts = [(14, 14), (10, 15), (6, 13), (3, 9), (2, 5), (3, 2), (5, 4), (6, 8), (9, 11), (14, 12)]
        d.polygon(pts, fill=hexc("E8DCC0"), outline=OUT)
        d.line([(5, 5), (7, 9), (10, 12)], fill=hexc("FFF6E0"))
        d.line([(4, 3), (3, 6)], fill=hexc("C8B894"))
        # 根元の石
        d.rectangle([12, 9, 17, 17], fill=hexc("7A6F5A"), outline=OUT)
        d.point((14, 11), fill=hexc("6F9A45"))
    both_ends(img, cap)
    slot(img)
    return img


def old_ward():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("7A5634"), hexc("4A3220"), hexc("9C7448"), hexc("2E1E12"))
    d = ImageDraw.Draw(img)
    for x in range(16, 241, 7):
        d.line([(x, 6), (x + 1, 17)], fill=hexc("5B3E26"))
    speckle(img, hexc("5FAE4A"), 60, 4, y0=5, y1=7)

    def cap(c):
        d = ImageDraw.Draw(c)
        for (x, y, r) in ((6, 6, 4), (11, 4, 3), (4, 13, 3), (12, 15, 3)):
            d.ellipse([x - r, y - r, x + r, y + r], fill=hexc("5FAE4A"), outline=OUT)
            d.line([(x - r + 1, y), (x + r - 1, y)], fill=hexc("8FE07A"))
        d.ellipse([12, 8, 17, 13], fill=hexc("A8F0B0"), outline=OUT)
        d.point((14, 10), fill=hexc("FFFFFF"))
    both_ends(img, cap)
    slot(img)
    return img


def hydram():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("C08A3E"), hexc("7A5228"), hexc("E2B66A"), hexc("4E3418"))
    d = ImageDraw.Draw(img)
    for x in range(24, 236, 12):
        d.point((x, 6), fill=hexc("F2D08A"))
        d.point((x, 17), fill=hexc("F2D08A"))
    speckle(img, hexc("5E9E8A"), 30, 5)  # 緑青

    def cap(c):
        d = ImageDraw.Draw(c)
        cx, cy, r = 9, 11, 8
        d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=hexc("C08A3E"), width=2)
        d.ellipse([cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1], outline=OUT)
        for k in range(4):
            a = math.radians(45 + 90 * k)
            d.line([(cx, cy), (cx + math.cos(a) * r, cy + math.sin(a) * r)], fill=hexc("A87434"), width=1)
        d.ellipse([cx - 2, cy - 2, cx + 2, cy + 2], fill=hexc("E2B66A"), outline=OUT)
        d.ellipse([17, 18, 20, 22], fill=hexc("5FC6F2"), outline=OUT)
    both_ends(img, cap)
    slot(img)
    return img


def cantare():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("F1EDE6"), hexc("C9C2B6"), hexc("FFFFFF"), hexc("9C958A"))
    d = ImageDraw.Draw(img)
    d.line([(16, 6), (239, 6)], fill=hexc("E2B65A"))
    d.line([(16, 17), (239, 17)], fill=hexc("E2B65A"))
    for x in range(30, 230, 16):
        d.line([(x, 7), (x + 5, 7)], fill=hexc("B8B0A4"))

    def cap(c):
        d = ImageDraw.Draw(c)
        # 金の鈴
        d.polygon([(4, 16), (6, 6), (12, 6), (14, 16)], fill=hexc("E2B65A"), outline=OUT)
        d.line([(7, 7), (6, 14)], fill=hexc("FFF0B8"))
        d.ellipse([7, 15, 11, 19], fill=hexc("C8962E"), outline=OUT)
        d.line([(9, 2), (9, 6)], fill=OUT)
        # 音符
        d.ellipse([15, 3, 18, 6], fill=hexc("B58CFF"), outline=OUT)
        d.line([(18, 4), (18, 0)], fill=OUT)
    both_ends(img, cap)
    slot(img)
    return img


def ancient_guardian():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("E9E4DA"), hexc("B7B0A4"), hexc("FFFFFF"), hexc("8E8A80"))
    d = ImageDraw.Draw(img)
    for x in range(18, 240, 9):
        d.line([(x, 6), (x + 4, 6)], fill=hexc("A39C90"))
        d.line([(x + 4, 17), (x + 8, 17)], fill=hexc("A39C90"))

    def cap(c):
        d = ImageDraw.Draw(c)
        d.rectangle([2, 4, 15, 19], fill=hexc("D6D0C4"), outline=OUT)
        d.line([(3, 5), (14, 5)], fill=hexc("FFFFFF"))
        d.rectangle([5, 7, 12, 15], fill=hexc("2BAA81"), outline=OUT)
        d.rectangle([6, 8, 9, 10], fill=hexc("8CE8C3"))
        d.point((7, 9), fill=hexc("D3FFEE"))
    both_ends(img, cap)
    slot(img)
    return img


def ordo():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("5E4430"), hexc("35251A"), hexc("7A5A40"), hexc("1E140E"))
    d = ImageDraw.Draw(img)
    # 積もる雪（上）と毛皮の縁（下）
    for x in range(14, 242):
        h = 2 + (1 if (x * 7) % 5 == 0 else 0)
        d.line([(x, 4), (x, 4 + h)], fill=hexc("F4F8FF"))
    for x in range(14, 242, 2):
        d.line([(x, 17), (x, 19 if x % 4 == 0 else 18)], fill=hexc("E8E2D6"))

    def cap(c):
        d = ImageDraw.Draw(c)
        for (x, y) in ((3, 8), (8, 12), (13, 8)):
            d.ellipse([x - 3, y - 3, x + 3, y + 3], outline=hexc("E2B65A"), width=2)
            d.ellipse([x - 4, y - 4, x + 4, y + 4], outline=OUT)
        d.ellipse([7, 15, 13, 21], fill=hexc("E2B65A"), outline=OUT)
        d.point((10, 18), fill=hexc("8FD3FF"))
    both_ends(img, cap)
    slot(img)
    return img


def reflecta():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("EEF2FF"), hexc("A8B4D8"), hexc("FFFFFF"), hexc("7C88B0"))
    d = ImageDraw.Draw(img)
    for x in range(20, 236, 14):
        d.line([(x, 17), (x + 7, 6)], fill=hexc("D8E0F8"))
    d.line([(14, 5), (241, 5)], fill=hexc("9A7CF0"))
    d.line([(14, 18), (241, 18)], fill=hexc("9A7CF0"))

    def cap(c):
        d = ImageDraw.Draw(c)
        d.polygon([(2, 12), (9, 1), (13, 12), (9, 22)], fill=hexc("C9A8FF"), outline=OUT)
        d.polygon([(9, 1), (13, 12), (9, 12)], fill=hexc("F0F4FF"))
        d.polygon([(12, 14), (17, 6), (19, 16)], fill=hexc("8FF0FF"), outline=OUT)
    both_ends(img, cap)
    slot(img)
    return img


def mune():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("5FA8C8"), hexc("2E6E9E"), hexc("A8F7FF"), hexc("1E4868"))
    d = ImageDraw.Draw(img)
    for x in range(16, 238, 10):
        d.arc([x, 4, x + 10, 10], 200, 340, fill=hexc("A8F7FF"))
        d.arc([x + 5, 13, x + 15, 19], 20, 160, fill=hexc("7FDDE8"))

    def cap(c):
        d = ImageDraw.Draw(c)
        d.arc([1, 1, 15, 15], 90, 350, fill=hexc("A8F7FF"), width=2)
        d.arc([4, 4, 12, 12], 120, 360, fill=hexc("D8FCFF"), width=1)
        d.ellipse([11, 14, 17, 20], fill=hexc("F4F2EB"), outline=OUT)
        d.point((13, 16), fill=hexc("FFFFFF"))
    both_ends(img, cap)
    slot(img)
    return img


def valgrim():
    """9階：近衛の青い帯に、白銀の鎖（盾の誓い）と、両端の盾"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("3C5A9E"), hexc("1E3670"), hexc("9CC8FF"), hexc("12244E"))
    d = ImageDraw.Draw(img)
    for x in range(16, 238, 8):
        d.ellipse([x, 3, x + 5, 7], outline=hexc("EAF4FF"))
        d.ellipse([x + 4, 16, x + 9, 20], outline=hexc("C4DCF2"))

    def cap(c):
        d = ImageDraw.Draw(c)
        d.polygon([(2, 4), (16, 4), (16, 14), (9, 21), (2, 14)], fill=hexc("2C4A9A"), outline=OUT)
        d.line([(9, 6), (9, 17)], fill=hexc("EAF4FF"))
        d.line([(5, 10), (13, 10)], fill=hexc("EAF4FF"))
        d.point((9, 10), fill=hexc("9CC8FF"))
    both_ends(img, cap)
    slot(img)
    return img


def forgotten_queen():
    """10階：霜の白銀の板に、うすいオーロラの帯（緑と紫）と霜の結晶。両はしは記憶の結晶の冠（中に小さな人影）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("EEF4FA"), hexc("A8BCD4"), hexc("FFFFFF"), hexc("6C8EB4"))
    d = ImageDraw.Draw(img)
    # オーロラ：上の縁に緑、下の縁に紫の、ゆるい波
    for x in range(16, 240):
        y_top = 6 + int(round(math.sin(x / 9.0) * 0.8))
        y_bot = 17 + int(round(math.sin(x / 11.0 + 1.3) * 0.8))
        img.putpixel((x, y_top), hexc("96F0CE", 150))
        img.putpixel((x, y_bot), hexc("C6B4EA", 170))
    # 霜の結晶（小さな十字）
    for x in range(22, 236, 18):
        for (cx, cy) in ((x, 4),):
            d.point((cx, cy), fill=hexc("FFFFFF"))
            d.point((cx - 1, cy), fill=hexc("D8ECFF"))
            d.point((cx + 1, cy), fill=hexc("D8ECFF"))
    speckle(img, hexc("FFFFFF", 200), 40, 11, y0=5, y1=8)

    def cap(c):
        d = ImageDraw.Draw(c)
        # 冠：三つの尖り（白銀）と、まん中の記憶の結晶（藤色。中に小さな人影）
        d.polygon([(2, 18), (2, 8), (6, 12), (10, 3), (14, 12), (18, 8), (18, 18)], fill=hexc("DCE6F2"), outline=OUT)
        d.line([(3, 17), (17, 17)], fill=hexc("8CAACC"))
        d.polygon([(10, 7), (13, 11), (10, 16), (7, 11)], fill=hexc("C6B4EA"), outline=hexc("6C5A9E"))
        d.line([(10, 10), (10, 13)], fill=hexc("4A3A7A"))
        d.point((10, 9), fill=hexc("4A3A7A"))
        d.point((2, 8), fill=hexc("96F0CE"))
        d.point((18, 8), fill=hexc("96F0CE"))
    both_ends(img, cap)
    slot(img)
    return img


def grand_borer():
    """11階：黒曜石の板に真鍮の鋲と青い回路の線。両はしは掘削の刃（らせんの溝）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("3A2E3E"), hexc("1A141E"), hexc("6A5A72"), hexc("0E0A10"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("5A4A66"), 60, 12)
    # 青い回路：上の縁と下の縁を、折れ曲がって走る線
    pts_top = []
    x = 18
    y = 6
    while x < 238:
        pts_top.append((x, y))
        x += 7
        pts_top.append((x, y))
        y = 7 if y == 6 else 6
    d.line(pts_top, fill=hexc("4496D4"))
    d.line([(18, 17), (238, 17)], fill=hexc("2C6A9E"))
    for x in range(30, 230, 28):
        d.point((x, 17), fill=hexc("9AD8FF"))
    # 真鍮の鋲
    for x in range(16, 242, 14):
        d.point((x, 5), fill=hexc("CCA04C"))
        d.point((x, 18), fill=hexc("8A6A44"))

    def cap(c):
        d = ImageDraw.Draw(c)
        # 掘削の刃：左を向いた円すい（鋼）と、真鍮の根元、らせんの溝
        d.polygon([(1, 12), (13, 5), (13, 19)], fill=hexc("9AA0A8"), outline=OUT)
        for i, x in enumerate(range(4, 13, 3)):
            d.line([(x, 12 - (x - 1) // 2 + 1), (x + 2, 12 + (x - 1) // 2 - 1)], fill=hexc("5A606A"))
        d.rectangle([13, 6, 18, 18], fill=hexc("CCA04C"), outline=OUT)
        d.line([(14, 7), (14, 17)], fill=hexc("F2D48A"))
        d.point((16, 12), fill=hexc("E25A14"))
    both_ends(img, cap)
    slot(img)
    return img


def forgeheart():
    """12階：黒鉄の板に、赤く焼けた継ぎ目と真鍮の鋲。両はしは金床と、その上で燃える火"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("5A524A"), hexc("2A2622"), hexc("8A8076"), hexc("16120E"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("3E3832"), 70, 13)
    # 赤く焼けた継ぎ目（縦の割れ目。上から下へ、赤 → 金）
    for x in range(26, 232, 22):
        for y in range(5, 19):
            if SLOT[1] <= y <= SLOT[3]:
                continue
            col = hexc("FFC24A") if y in (5, 18) else hexc("FF7A2A") if y in (6, 17) else hexc("D23A14")
            img.putpixel((x, y), col)
        img.putpixel((x + 1, 6), hexc("D23A14", 140))
        img.putpixel((x - 1, 17), hexc("D23A14", 140))
    # 真鍮の鋲（継ぎ目の間）
    for x in range(37, 232, 22):
        d.point((x, 6), fill=hexc("E0B060"))
        d.point((x, 17), fill=hexc("A07A3A"))

    def cap(c):
        d = ImageDraw.Draw(c)
        # 金床：上の平らな面と、左へのびる角、細い腰と台
        d.polygon([(1, 9), (5, 7), (18, 7), (18, 11), (14, 11), (13, 14), (17, 18), (6, 18), (10, 14), (9, 11), (4, 11)],
                  fill=hexc("4A4440"), outline=OUT)
        d.line([(6, 8), (17, 8)], fill=hexc("8A8076"))
        # 金床の上で燃える火（赤橙と金）
        d.polygon([(11, 6), (12, 1), (14, 4), (15, 0), (17, 6)], fill=hexc("FF7A2A"), outline=hexc("D23A14"))
        d.point((14, 4), fill=hexc("FFC24A"))
        d.point((13, 5), fill=hexc("FFC24A"))
    both_ends(img, cap)
    slot(img)
    return img


def archivist():
    """13階：白い石の板。上の縁に本の背の並び、下の縁に青い回路の線と光の点。両はしはレンズの目（真鍮の縁）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("C8CDD2"), hexc("7A8188"), hexc("F2F4F6"), hexc("3E444A"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("A2A9B0"), 64, 17)
    # 上の縁：本の背（くすんだ赤・緑・紺・茶・黄土が並ぶ。ところどころ白く欠けた本）
    books = ["7A2A28", "2A5A40", "2C427C", "5E3C20", "84681E"]
    x = 16
    k = 0
    while x < 240:
        w = 2 + (k * 7) % 3
        col = hexc("EEF1F4") if k % 11 == 7 else hexc(books[(k * 3) % len(books)])
        d.rectangle([x, 5, x + w - 1, 7], fill=col)
        d.point((x, 5), fill=hexc("CCA04C"))
        x += w + 1
        k += 1
    # 下の縁：青い回路の線と、光の点
    d.line([(16, 17), (240, 17)], fill=hexc("2E7ABA"))
    for x in range(24, 236, 18):
        d.point((x, 17), fill=hexc("CCEBFF"))
        d.point((x, 18), fill=hexc("4FA8E6"))

    def cap(c):
        d = ImageDraw.Draw(c)
        # レンズの目：真鍮の丸い縁に、青く光るレンズと白い光
        d.ellipse([2, 3, 18, 19], fill=hexc("8C6424"), outline=OUT)
        d.ellipse([4, 5, 16, 17], fill=hexc("14528F"))
        d.ellipse([6, 7, 14, 15], fill=hexc("2E8AD0"))
        d.ellipse([8, 9, 12, 13], fill=hexc("86CAF4"))
        d.point((9, 9), fill=hexc("FFFFFF"))
        d.point((8, 10), fill=hexc("CCEBFF"))
    both_ends(img, cap)
    slot(img)
    return img


def chorus():
    """14階：実験棟の白い板。上の縁に椅子の背もたれの並び、下の縁に黄と黒の縞と、青い同期の線。両はしは、顔のない白い頭（口だけ黒い）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("D4D9DE"), hexc("7E858C"), hexc("F6F8FA"), hexc("3E444A"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("B4BAC0"), 64, 23)
    # 上の縁：椅子の背もたれ（白樺の木）が、すき間をあけて並ぶ
    for x in range(18, 238, 6):
        d.rectangle([x, 4, x + 2, 7], fill=hexc("C0B28B"))
        d.point((x, 4), fill=hexc("E8DFC0"))
    # 下の縁：黄と黒の縞と、青い同期の線
    for x in range(16, 240):
        d.point((x, 18), fill=hexc("E0B826") if (x // 2) % 2 else hexc("24242C"))
    d.line([(16, 17), (240, 17)], fill=hexc("3A80C2"))
    for x in range(26, 236, 20):
        d.point((x, 17), fill=hexc("DDF0FF"))

    def cap(c):
        d = ImageDraw.Draw(c)
        # 顔のない白い頭：青い目の線と、黒く開いた口
        d.ellipse([3, 3, 17, 19], fill=hexc("E9EEF2"), outline=OUT)
        d.line([(6, 9), (14, 9)], fill=hexc("7CBCEE"))
        d.rectangle([8, 13, 11, 15], fill=hexc("05070F"))
        d.point((7, 6), fill=hexc("FFFFFF"))
    both_ends(img, cap)
    slot(img)
    return img


def executor():
    """15階：白い磁器の板（外套の白）。上の縁に、まん中で切れた白い糸の房が垂れる。下の縁に、青緑の回路の線が、ところどころ断たれて
    途切れる（切れ目は黒）。両はしは「∅」の紋（黒い円に、白い輪と斜めの線）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("E6EAEE"), hexc("848C96"), hexc("FAFBFC"), hexc("3A3A44"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("C8D0D8"), 64, 29)
    # 上の縁：切れた白い糸（長さがまちまち。先がちぎれる）
    for k, x in enumerate(range(18, 238, 5)):
        length = 2 + (k * 5) % 3
        d.line([(x, 4), (x, 4 + length)], fill=hexc("F4F7FA"))
        d.point((x, 5 + length), fill=hexc("A3ACB7"))
    # 下の縁：青緑の回路の線（12ごとに、断たれた黒い切れ目）
    for x in range(16, 240):
        cut = (x // 12) % 3 == 1 and x % 12 in (5, 6)
        d.point((x, 17), fill=hexc("1A1A20") if cut else hexc("38B9A6"))
    for x in range(22, 236, 24):
        d.point((x, 17), fill=hexc("EFFFFC"))

    def cap(c):
        d = ImageDraw.Draw(c)
        # 「∅」：黒い円に、白い輪と、右上から左下への斜めの線
        d.ellipse([3, 3, 17, 19], fill=hexc("06070C"), outline=OUT)
        d.ellipse([5, 5, 15, 17], outline=hexc("F4F6FA"))
        d.line([(14, 5), (6, 17)], fill=hexc("F4F6FA"))
    both_ends(img, cap)
    slot(img)
    return img


def heaven_wing():
    """16階：白金の板。下の縁の細い線は、左半分が金（白の翼アルエ）・右半分が空色（灰の翼ルエ）で、まん中の金の点で結ばれる。上の縁に
    小さな羽根が並ぶ（左は白、右は灰）。両はしは、ひろげた翼（左は白い羽根に金の縁、右は灰の羽根に空色の縁。左右で色がちがう）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("F0EADA"), hexc("9C9482"), hexc("FDFBF5"), hexc("4A4438"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("D8CFB8"), 60, 31)
    # 上の縁：羽根の列（左半分は白、右半分は灰）
    for k, x in enumerate(range(18, 238, 4)):
        left = x < W // 2
        d.line([(x, 4), (x + 1, 6)], fill=hexc("FAFBFC") if left else hexc("A2A9B4"))
        d.point((x + 2, 6), fill=hexc("C8D0DC") if left else hexc("6E7684"))
    # 下の縁：金（左）と空色（右）の細い線。まん中で結ぶ
    for x in range(16, 240):
        d.point((x, 17), fill=hexc("DDB052") if x < W // 2 else hexc("6AAAD8"))
    d.rectangle([W // 2 - 2, 16, W // 2 + 1, 18], fill=hexc("FFF2C8"), outline=OUT)

    def wing(c, feather, edge, shade):
        d = ImageDraw.Draw(c)
        # ひろげた翼：上から下へ短くなる3枚の羽根（外へ向く）
        for k, (y, length) in enumerate(((4, 16), (9, 13), (14, 10))):
            d.polygon([(20, y + 1), (20 - length, y - 1 + k), (20 - length + 2, y + 2 + k), (20, y + 4)], fill=feather, outline=OUT)
            d.line([(19, y + 2), (21 - length + 2, y + k)], fill=edge)
        d.rectangle([17, 4, 21, 19], fill=shade, outline=OUT)
        d.point((19, 6), fill=edge)

    left = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    wing(left, hexc("F4F6F8"), hexc("DDB052"), hexc("E6D8A6"))
    right = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    wing(right, hexc("A2A9B4"), hexc("6AAAD8"), hexc("8A929E"))
    img.alpha_composite(left, (0, 0))
    img.alpha_composite(right.transpose(Image.FLIP_LEFT_RIGHT), (W - 24, 0))
    slot(img)
    return img


def hanamori():
    """17階：生成りの板（庭師の服の色）。下の縁に、緑の蔓が這い、ところどころ桃色の小さな花が咲く。上の縁に、散った花びら（桃と白）。
    両はしは五弁の花：左は桃色の花に金の芯（咲いている記憶）、右は白い花に灰の芯（白い花＝記憶が消えていく）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("EEE7D6"), hexc("9A9078"), hexc("FBF8EE"), hexc("4A4234"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("D8CFBA"), 60, 37)
    # 上の縁：散った花びら（桃と白が交互。2ピクセルの小さな粒）
    for k, x in enumerate(range(20, 236, 7)):
        y = 4 + (k * 3) % 2
        col = hexc("F0AEC4") if k % 2 == 0 else hexc("FFFFFF")
        d.point((x, y), fill=col)
        d.point((x + 1, y), fill=hexc("D06E8E") if k % 2 == 0 else hexc("BEC2C8"))
    # 下の縁：波打つ緑の蔓と、葉。14ピクセルごとに桃色の花
    for x in range(16, 240):
        y = 17 if (x // 4) % 2 == 0 else 18
        d.point((x, y), fill=hexc("417236"))
        if x % 9 == 4:
            d.point((x, y - 1), fill=hexc("6C9E5C"))
    for x in range(24, 236, 14):
        d.point((x, 16), fill=hexc("F0AEC4"))
        d.point((x - 1, 17), fill=hexc("E28CA8"))
        d.point((x + 1, 17), fill=hexc("E28CA8"))
        d.point((x, 17), fill=hexc("F0D07C"))

    def flower(c, petal, edge, core):
        d = ImageDraw.Draw(c)
        cx, cy = 10, 11
        for k in range(5):
            a = k * 2 * math.pi / 5 - math.pi / 2
            px, py = cx + math.cos(a) * 5.0, cy + math.sin(a) * 5.0
            d.ellipse([px - 3.2, py - 3.2, px + 3.2, py + 3.2], fill=petal, outline=OUT)
        for k in range(5):
            a = k * 2 * math.pi / 5 - math.pi / 2
            d.line([(cx, cy), (cx + math.cos(a) * 4.5, cy + math.sin(a) * 4.5)], fill=edge)
        d.ellipse([cx - 2.4, cy - 2.4, cx + 2.4, cy + 2.4], fill=core, outline=OUT)

    left = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    flower(left, hexc("F0AEC4"), hexc("D06E8E"), hexc("F0D07C"))
    right = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    flower(right, hexc("F3F5F6"), hexc("BEC2C8"), hexc("A6AAB2"))
    img.alpha_composite(left, (0, 0))
    img.alpha_composite(right.transpose(Image.FLIP_LEFT_RIGHT), (W - 24, 0))
    slot(img)
    return img


def inquirer():
    """18階：白い大理石の板（灰の筋がうっすら）。上の縁に、金の点線（誓いの文の金のふち）。下の縁に、細い金の線と、まん中の小さな天秤の
    支点。両はしは天秤の皿：左は金の皿、右は銀の皿（東と西の皿。問いかけの像が量る）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("F2F0EA"), hexc("A8A49A"), hexc("FDFCF8"), hexc("4A463E"))
    d = ImageDraw.Draw(img)
    # 大理石の灰の筋（斜めの細い線）
    for x0 in range(22, 236, 23):
        for k in range(5):
            x = x0 + k
            y = 6 + (k * 3 + x0) % 11
            if 5 <= y <= 17:
                d.point((x, y), fill=hexc("D2CEC4"))
    # 上の縁：金の点線
    for x in range(18, 238, 3):
        d.point((x, 4), fill=hexc("DDB052"))
    # 下の縁：細い金の線と、まん中の支点（三角）
    for x in range(16, 240):
        d.point((x, 17), fill=hexc("C49234"))
    d.polygon([(W // 2 - 3, 18), (W // 2, 14), (W // 2 + 3, 18)], fill=hexc("F0CE82"), outline=OUT)

    def pan(c, metal, rim, chain):
        d = ImageDraw.Draw(c)
        # 吊りひも（2本）と、浅い皿
        d.line([(10, 3), (5, 12)], fill=chain)
        d.line([(10, 3), (15, 12)], fill=chain)
        d.rectangle([9, 2, 11, 4], fill=rim, outline=OUT)
        d.chord([2, 9, 18, 19], 0, 180, fill=metal, outline=OUT)
        d.line([(3, 13), (17, 13)], fill=rim)

    left = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    pan(left, hexc("DDB052"), hexc("FBE6B0"), hexc("A07224"))
    right = Image.new("RGBA", (24, H), (0, 0, 0, 0))
    pan(right, hexc("B4BBC6"), hexc("E6EAF0"), hexc("808894"))
    img.alpha_composite(left, (0, 0))
    img.alpha_composite(right.transpose(Image.FLIP_LEFT_RIGHT), (W - 24, 0))
    slot(img)
    return img


def gate_core():
    """19階：外殻の暗い金属の板。上の縁に、青白い光の糸の点線（循環路）。下の縁に、四つの門の色の小さな点が並ぶ（断絶の赤・忘却の白・
    静寂の青・零化の灰）。両はしは、まわりを環が回る黒い球（守護領域の核）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("3D4454"), hexc("14171E"), hexc("616A80"), hexc("0A0C12"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("252A35"), 50, 41)
    for x in range(18, 238, 3):
        d.point((x, 4), fill=hexc("94DAF0"))
    gates = [hexc("E0604E"), hexc("F0F1F3"), hexc("6A8CD2"), hexc("9898A2")]
    for k, x in enumerate(range(20, 236, 12)):
        d.point((x, 17), fill=gates[k % 4])
        d.point((x + 1, 17), fill=gates[k % 4])

    def orb(c):
        d = ImageDraw.Draw(c)
        d.ellipse([3, 4, 17, 18], outline=hexc("DDB052"))
        d.ellipse([6, 7, 14, 15], fill=hexc("0A0C12"), outline=OUT)
        d.point((10, 11), fill=hexc("94DAF0"))
        d.line([(2, 14), (18, 8)], fill=hexc("6A8CD2"))
    both_ends(img, orb)
    slot(img)
    return img


def keeper_bar(color, light, dark):
    """19階の門の番人：暗い金属の板に、門の色のふち。両はしは、門の色の光る菱形（門の結界）"""
    def make():
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        plate(img, hexc("303644"), hexc("14171E"), hexc(light), hexc("0A0C12"))
        d = ImageDraw.Draw(img)
        speckle(img, hexc("252A35"), 40, 43)
        for x in range(16, 240):
            d.point((x, 17), fill=hexc(color) if x % 4 else hexc(dark))

        def gem(c):
            d = ImageDraw.Draw(c)
            d.polygon([(3, 12), (10, 3), (17, 12), (10, 21)], fill=hexc(color), outline=OUT)
            d.polygon([(7, 12), (10, 7), (13, 12), (10, 17)], fill=hexc(light))
        both_ends(img, gem)
        slot(img)
        return img
    return make


def projection_bar(color, light, dark):
    """20階の NULL の投影体：白い長衣の板（淡い灰のすじ）。上の縁に、ごく薄い金の点線（光輪の欠片）。下の縁に、環の力の色の細い線。
    両はしは、目鼻のない白い面に一本の線（∅の斜線）と、まわりの環の色のふち"""
    def make():
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        plate(img, hexc("F2F3F5"), hexc("B8BCC4"), hexc("FFFFFF"), hexc("8A8E98"))
        d = ImageDraw.Draw(img)
        speckle(img, hexc("D8DBE0"), 30, 47)
        for x in range(18, 238, 4):
            d.point((x, 4), fill=hexc("DAC690"))
        for x in range(16, 240):
            d.point((x, 17), fill=hexc(color) if x % 5 else hexc(dark))

        def mask(c):
            d = ImageDraw.Draw(c)
            d.ellipse([3, 4, 17, 20], fill=hexc("F6F7F8"), outline=hexc(color))
            d.line([(14, 7), (6, 17)], fill=hexc("2A2C34"))
            d.point((10, 3), fill=hexc(light))
        both_ends(img, mask)
        slot(img)
        return img
    return make


def null_body():
    """12月7日（その19の2）：NULL。白い長衣の板に、ひびのような細い金の筋（壊れた環の欠片）。下の縁は、切れた糸の灰の点線。
    両はしは、目鼻のない白い面に一本の線と、まわりを囲む壊れた金の環（欠けた輪）"""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("FAFAF8"), hexc("C4C8D0"), hexc("FFFFFF"), hexc("9EA2AA"))
    d = ImageDraw.Draw(img)
    speckle(img, hexc("E4E6EA"), 26, 53)
    # 上の縁：ごく薄い金の点線（ところどころ欠ける）・ひびの金の筋
    for x in range(18, 238, 3):
        if (x // 3) % 9 not in (4, 5):
            d.point((x, 4), fill=hexc("E8D49A"))
    for x0, x1, y0, y1 in ((60, 72, 6, 9), (128, 120, 5, 8), (190, 202, 7, 5)):
        d.line([(x0, y0), (x1, y1)], fill=hexc("D8C690"))
    # 下の縁：切れた糸（灰の点線。ところどころ垂れる）
    for x in range(16, 240):
        if x % 6 < 4:
            d.point((x, 17), fill=hexc("B8BCC6"))
        if x % 23 == 0:
            d.line([(x, 17), (x, 19)], fill=hexc("C8CCD4"))

    def mask(c):
        d = ImageDraw.Draw(c)
        d.arc([1, 2, 19, 22], 200, 520, fill=hexc("E8D49A"))
        d.ellipse([4, 5, 16, 19], fill=hexc("FAFAF8"), outline=hexc("9EA2AA"))
        d.line([(13, 8), (7, 16)], fill=hexc("2A2A30"))
    both_ends(img, mask)
    slot(img)
    return img


def default():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    plate(img, hexc("3A3D4A"), hexc("22242C"), hexc("5A5E70"), hexc("14151A"))

    def cap(c):
        d = ImageDraw.Draw(c)
        d.polygon([(3, 12), (10, 4), (16, 12), (10, 20)], fill=hexc("E2B65A"), outline=OUT)
    both_ends(img, cap)
    slot(img)
    return img


BARS = {"veldhorn": veldhorn, "old_ward": old_ward, "hydram": hydram, "cantare": cantare,
        "ancient_guardian": ancient_guardian, "ordo": ordo, "reflecta": reflecta, "mune": mune, "valgrim": valgrim,
        "forgotten_queen": forgotten_queen, "grand_borer": grand_borer, "forgeheart": forgeheart, "archivist": archivist,
        "chorus": chorus, "executor": executor, "heaven_wing": heaven_wing, "hanamori": hanamori, "inquirer": inquirer,
        "gate_core": gate_core, "sever_keeper": keeper_bar("E0604E", "F08A76", "8A1C1A"),
        "oblivion_keeper": keeper_bar("F0F1F3", "FFFFFF", "A2A6AE"), "silence_keeper": keeper_bar("6A8CD2", "90AEE4", "2C4486"),
        "null_keeper": keeper_bar("9898A2", "BABAC2", "4E4E58"),
        # 12月7日：20階の NULL の投影体（四つの環）
        "sever_projection": projection_bar("D8443A", "F08A76", "8A1C1A"),
        "oblivion_projection": projection_bar("C9CED9", "FFFFFF", "8E95A6"),
        "silence_projection": projection_bar("6A8CD2", "90AEE4", "2C4486"),
        "zero_projection": projection_bar("4E4E58", "9898A2", "1A1A20"),
        # 12月7日（その19の2）：NULL
        "null_body": null_body,
        "default": default}


def sheet(images, out):
    """確認画像：3倍にして、帯に色を入れて並べる。"""
    scale = 3
    rows = len(images)
    s = Image.new("RGBA", (W * scale + 40, rows * (H * scale + 18) + 10), (34, 36, 44, 255))
    colors = {"veldhorn": "E2B65A", "old_ward": "7ED957", "hydram": "4FB6F0", "cantare": "F2C94C", "ancient_guardian": "4FCC9E",
              "ordo": "BFEFFF", "reflecta": "C9A8FF", "mune": "A8F7FF", "valgrim": "9CC8FF", "forgotten_queen": "C6B4EA",
              "grand_borer": "FFB458", "forgeheart": "FF7A2A", "archivist": "7EC8FF", "chorus": "9AD8FF", "executor": "F4F6FA",
              "heaven_wing": "FFE6A8", "hanamori": "FFB6D6", "inquirer": "FFE9A8", "gate_core": "8EE8FF",
              "sever_keeper": "E0604E", "oblivion_keeper": "F0F1F3", "silence_keeper": "6A8CD2", "null_keeper": "9898A2",
              "sever_projection": "F0F1F3", "oblivion_projection": "F0F1F3", "silence_projection": "F0F1F3",
              "zero_projection": "F0F1F3", "null_body": "FAFAF8", "default": "E0C89A"}
    for i, (name, img) in enumerate(images.items()):
        filled = img.copy()
        d = ImageDraw.Draw(filled)
        d.rectangle([20, 9, 20 + 150, 14], fill=hexc(colors[name]))
        d.rectangle([20 + 150, 9, 235, 14], fill=hexc("140F14", 224))
        big = filled.resize((W * scale, H * scale), Image.NEAREST)
        s.alpha_composite(big, (20, 10 + i * (H * scale + 18)))
    s.save(out)


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out_dir = os.path.join(repo, "src/main/resources/assets/amemaru/textures/gui/boss_bar")
    os.makedirs(out_dir, exist_ok=True)
    images = {}
    for name, fn in BARS.items():
        img = fn()
        img.save(os.path.join(out_dir, name + ".png"))
        images[name] = img
    check = sys.argv[2] if len(sys.argv) > 2 else None
    if check:
        os.makedirs(check, exist_ok=True)
        sheet(images, os.path.join(check, "boss_bars_check.png"))
    print("wrote", len(images), "boss bars")


if __name__ == "__main__":
    main()
