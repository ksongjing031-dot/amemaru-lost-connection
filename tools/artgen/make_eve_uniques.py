"""23章の19日目のユニーク「天門の羽根」（留め具）と「祭りの灯籠」（手に持つ飾り）の絵とモデル（12月7日【補完】）。

  python3 tools/artgen/make_eve_uniques.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only heaven_feather で、羽根の持ち物の絵を32×32に。灯籠ははじめから32×32）

Phase 0-A 23章（確定）：
  - 天門の羽根（留め具）：「白とも灰ともつかない色の一枚の羽根。光にかざすと文字のような模様が浮かぶ」。ノアが「あげる」と差し出した羽根。
    どの記録にも、この羽根の素材は載っていない（伏線3）
  - 祭りの灯籠（手に持つ飾り）：「結晶の光が揺れる小さな灯籠」。前夜祭で最も街を盛り上げた人に贈られる灯

形の決め方【補完】：
  - 羽根：胸の右上（11〜19階の留め具と同じあたり）に、古い銀の留め針で留めた一枚の羽根。針から斜めに垂れ、先が胸のまん中へ寄る。
          根もとは白く、先ほど灰（白とも灰ともつかない）。羽枝の細い筋。羽の前と裏の面に、読めない文字のような模様（淡い青。
          かすかに光る：暗い所で「浮かぶ」）。白銀羽の首飾り（16階。三枚を扇に重ねる）・天門の留め具（16階。白金の板）と
          重ならないよう、一枚だけ・銀の針・灰へうつる色にした
  - 持ち物の絵：斜めの一枚の羽根と銀の針、羽に淡い青の模様
  - 灯籠：手提げの小さな灯籠。黒い鉄の提げ輪・こげ茶の木の笠と台・四本の柱・生成りの紙の面。中に、淡い水色に光る結晶のかけら。
          台の下に、前夜祭の紅白の房。光は4枚の絵で揺れる（結晶の光が揺れる。.mcmeta で動かす）
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import mannequin, paint_mannequin  # noqa: E402
from make_gear_accessories import AccessoryPainter, gcube, new_accessory  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

FEATHER = "heaven_feather"
LANTERN = "festival_lantern"
ASSETS = "src/main/resources/assets/amemaru"

LOCAL = {
    # 白とも灰ともつかない羽（根もとは白く、先ほど灰）
    "hf_feather": ramp("#6E737A", "#878B92", "#A0A3A9", "#B8BABE", "#CDCED1", "#E0E0DF", "#F2F1EE"),
    # 古い銀（留め針と軸）
    "hf_silver": ramp("#3E4450", "#586070", "#76808E", "#97A0AC", "#B8C0CA", "#D6DCE3", "#F1F4F7"),
    # 文字のような模様（淡い青）
    "hf_glyph": ramp("#3E5A7C", "#4E6E94", "#6286AC", "#7FA2C6", "#A2C0DE", "#C6DCF0", "#E8F2FC"),
}


class FeatherPainter(AccessoryPainter):
    def paint_hf_feather(self, c):
        """羽：根もと（上）が白く、先（下）ほど灰。羽枝の細い筋（3ピクセルごとに少し暗い）。"""
        tone = 4.6 + self.bevel(c, up=0.8, down=0.9) + (self.tex(c, 1931) - 0.5) * 0.22
        tone += (float(c.p[1]) - 18.5) * 0.28
        if c.face.d not in ("up", "down") and (c.i + c.j) % 3 == 0:
            tone -= 0.45
        return pick(LOCAL["hf_feather"], tone)

    def paint_hf_silver(self, c):
        tone = 4.4 + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 1932) - 0.5) * 0.3
        return pick(LOCAL["hf_silver"], tone)

    def paint_hf_glyph(self, c):
        """文字のような模様：前と裏の面だけ。1行おきに、ずらした点（読めない）。ほかは透明。かすかに光る。"""
        if not self.facing(c):
            return None
        if c.j % 2 == 1 and c.i == (c.j // 2) % max(1, c.W):
            return pick(LOCAL["hf_glyph"], 4.4 + hsh(c.i, c.j, 1934) * 1.2)
        return None


def build_feather():
    g = new_accessory(FEATHER)
    B = "armorBody"
    px, py = 2.6, 22.0
    rot = (0, 0, -22)
    piv = (px + 0.5, py, -2.6)
    # 古い銀の留め針（頭の玉と、横に通した針）
    gcube(g, B, "pin_head", (px, py - 0.4, -3.25), (1, 1, 1), "hf_silver", inflate=-0.1)
    gcube(g, B, "pin_bar", (px - 1.2, py - 0.2, -2.95), (3, 1, 1), "hf_silver", inflate=-0.4)
    # 軸と羽（針から斜めに垂れる。上が広く、先へ細る）
    gcube(g, B, "quill", (px, py - 1.6, -3.05), (1, 2, 1), "hf_silver", inflate=-0.34, rot=rot, pivot=piv)
    gcube(g, B, "vane", (px - 1.0, py - 6.4, -3.0), (3, 5, 1), "hf_feather", inflate=-0.1, rot=rot, pivot=piv)
    gcube(g, B, "vane_low", (px - 0.5, py - 8.0, -3.0), (2, 2, 1), "hf_feather", inflate=-0.08, rot=rot, pivot=piv)
    gcube(g, B, "vane_tip", (px - 0.25, py - 8.9, -3.0), (1, 1, 1), "hf_feather", inflate=-0.12, rot=rot, pivot=piv)
    # 文字のような模様（羽に重ねた薄い板。ところどころの点だけ。かすかに光る）
    gcube(g, B, "glyphs", (px - 1.0, py - 6.4, -3.0), (3, 5, 1), "hf_glyph", inflate=-0.04, rot=rot, pivot=piv, glow=True)
    return g


# ---------------------------------------------------------------- 持ち物の絵（羽根。16×16。enhance_icons.py で32×32に）

FEATHER_PAL = {"W": "#F2F1EE", "w": "#D1D2D4", "g": "#A9ACB1", "G": "#80848B", "o": "#585D66", "s": "#D6DCE3", "S": "#8C95A2",
               "b": "#8FB0D2"}


def feather_icon_rows():
    """右上の銀の針から、左下へ斜めに垂れる一枚の羽根。羽に淡い青の模様。"""
    rows = []
    # 羽の向き：右上 (12, 3) から左下 (3, 13) へ
    ax, ay, bx, by = 12.0, 3.2, 3.4, 13.4
    length = math.hypot(bx - ax, by - ay)
    ux, uy = (bx - ax) / length, (by - ay) / length
    for y in range(16):
        row = ""
        for x in range(16):
            px, py = x + 0.5, y + 0.5
            t = (px - ax) * ux + (py - ay) * uy           # 軸にそった長さ
            d = -(px - ax) * uy + (py - ay) * ux          # 軸からの横のはなれ
            ch = "."
            # 留め針（右上。横の針と頭の玉）
            if abs(py - 2.5) < 0.6 and 11.0 <= px <= 15.0:
                ch = "S" if px < 13.5 else "s"
            if abs(px - 14.5) < 0.6 and abs(py - 2.5) < 1.1:
                ch = "s"
            if 0.0 <= t <= length:
                f = t / length
                half = 2.3 * math.sin(math.pi * min(1.0, f * 1.15 + 0.08)) ** 0.7
                if abs(d) < 0.5 and f < 0.35:
                    ch = "S"                                   # 軸（銀）
                elif abs(d) <= half:
                    edge = abs(d) > half - 0.7
                    tone = "W" if f < 0.3 else "w" if f < 0.62 else "g"
                    if edge:
                        tone = "g" if tone != "g" else "G"
                    if d > 0.6 and f > 0.75:
                        tone = "G"
                    # 模様（文字のような点）
                    if not edge and 0.3 < f < 0.85 and (x + 2 * y) % 5 == 0:
                        tone = "b"
                    ch = tone
            row += ch
        rows.append(row)
    return rows


def paint_rows(rows, pal):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                h = pal[ch].lstrip("#")
                img.putpixel((x, y), tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,))
    return img


# ---------------------------------------------------------------- 祭りの灯籠（32×32・4枚で揺れる光）

def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


IRON = [rgb(h) for h in ("#1E2026", "#2E3038", "#44474F", "#5C6068")]
WOOD = [rgb(h) for h in ("#2A1A10", "#3E2818", "#553A24", "#6E4E32", "#8A6542")]
PAPER = rgb("#E9DCC0")
PAPER_LIT = rgb("#FFF6DE")
CRYSTAL = [rgb(h) for h in ("#5FB8D6", "#8ED6EC", "#C2EEFA", "#F2FCFF")]
RED = [rgb(h) for h in ("#7A1E1E", "#A8322C", "#D04A3E")]
WHITE = rgb("#F4F1EA")


def lantern_frame(k):
    """k 番目の絵（0〜3）。光の強さが少しずつ変わる。"""
    glow = (0.55, 0.8, 1.0, 0.72)[k]
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    put = img.putpixel
    cx, cy = 15.5, 18.0
    # 提げ輪（黒い鉄の半円）
    for a in range(0, 181, 4):
        x = int(round(15.5 + 5.0 * math.cos(math.radians(a))))
        y = int(round(7.0 - 5.0 * math.sin(math.radians(a))))
        put((x, y), IRON[2] + (255,))
        if a > 40 and a < 140:
            put((x, y + 1), IRON[1] + (255,))
    for y in (7, 8):
        put((10, y), IRON[1] + (255,))
        put((21, y), IRON[1] + (255,))
    # 笠（こげ茶の木。上が細い台形）
    for y in range(8, 12):
        half = 4 + (y - 8) * 2
        for x in range(16 - half, 16 + half):
            shade = WOOD[3] if y < 10 else WOOD[2]
            if x == 16 - half or x == 15 + half:
                shade = WOOD[1]
            if y == 8:
                shade = WOOD[4] if 13 <= x <= 18 else WOOD[3]
            put((x, y), shade + (255,))
    # 本体：柱（左右と角）と紙の面
    for y in range(12, 25):
        for x in range(9, 23):
            if x in (9, 10, 21, 22):
                shade = WOOD[2] if x in (9, 22) else WOOD[3]
                put((x, y), shade + (255,))
                continue
            if y in (12, 24):
                put((x, y), WOOD[2] + (255,))
                continue
            # 紙：結晶に近いほど明るい（光の強さで揺れる）
            dist = math.hypot((x + 0.5 - cx) / 6.0, (y + 0.5 - cy) / 6.5)
            lit = max(0.0, 1.0 - dist) * glow
            c = mix(PAPER, PAPER_LIT, min(1.0, lit * 1.4))
            if x == 16 and 13 <= y <= 23:
                c = mix(c, WOOD[3], 0.55)     # まん中の細い桟
            if y == 18:
                c = mix(c, WOOD[3], 0.35)     # 横の桟
            put((x, y), c + (255,))
    # 結晶のかけら（ひし形。光る）
    for y in range(14, 23):
        half = 2.4 - abs(y - 18.0) * 0.55
        for x in range(12, 21):
            if abs(x + 0.5 - cx) <= half:
                t = 1.0 - abs(x + 0.5 - cx) / max(0.5, half)
                idx = min(3, int(t * 2 + glow * 1.6))
                put((x, y), CRYSTAL[idx] + (255,))
    # 台（こげ茶の木）と、紅白の房
    for y in (25, 26):
        for x in range(8, 24):
            put((x, y), (WOOD[1] if y == 26 else WOOD[2]) + (255,))
    put((15, 27), RED[1] + (255,))
    put((16, 27), WHITE + (255,))
    for y in range(28, 32):
        for x in (14, 15, 16, 17):
            if (x in (14, 17) and y < 29):
                continue
            c = RED[2] if x in (14, 15) else WHITE
            if y == 31:
                c = RED[1] if x in (14, 15) else rgb("#D8D2C6")
            put((x, y), c + (255,))
    return img


def build_lantern(repo):
    base = os.path.join(repo, ASSETS)
    frames = [lantern_frame(k) for k in range(4)]
    strip = Image.new("RGBA", (32, 32 * len(frames)), (0, 0, 0, 0))
    for k, f in enumerate(frames):
        strip.paste(f, (0, 32 * k))
    path = os.path.join(base, "textures", "item", LANTERN + ".png")
    strip.save(path)
    with open(path + ".mcmeta", "w", encoding="utf-8") as fp:
        json.dump({"animation": {"frametime": 5, "interpolate": True, "frames": [0, 1, 2, 3, 2, 1]}}, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    model = {"parent": "minecraft:item/handheld", "textures": {"layer0": "amemaru:item/" + LANTERN}}
    with open(os.path.join(base, "models", "item", LANTERN + ".json"), "w", encoding="utf-8") as fp:
        json.dump(model, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    return frames


class _Icon:
    def __init__(self, img):
        self._img = img

    def image(self):
        return self._img


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/eve_uniques"
    os.makedirs(out, exist_ok=True)
    base = os.path.join(repo, ASSETS)
    g = build_feather()
    g.pack()
    frames = g.paint(FeatherPainter(g), frames=1)
    g.save(repo, "accessory", frames)
    icon_path = os.path.join(base, "textures", "item", FEATHER + ".png")
    if "--sheets" not in sys.argv:
        paint_rows(feather_icon_rows(), FEATHER_PAL).save(icon_path)
        model = {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + FEATHER}}
        with open(os.path.join(base, "models", "item", FEATHER + ".json"), "w", encoding="utf-8") as fp:
            json.dump(model, fp, ensure_ascii=False, indent=2)
            fp.write("\n")
    lantern = build_lantern(repo)
    # 確認画像（人形に着けた羽根と、持ち物の絵・灯籠の4枚の絵）
    from setsheet import make_set_sheet
    import shutil
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    big = Image.new("RGBA", (4 * 34, 34), (0, 0, 0, 0))
    for k, f in enumerate(lantern):
        big.paste(f, (k * 34 + 1, 1))
    rows = [
        {"label": "天門の羽根", "rarity": "ユニーク・取引不可", "rarity_color": (255, 140, 220),
         "note": "留め具（胸の右上）\n古い銀の留め針で留めた\n一枚の羽根\n白とも灰ともつかない色\n羽に読めない文字の模様\n（かすかに光る）",
         "pairs": [(man, mtex), (g, frames[0])], "icon": _Icon(Image.open(icon_path).convert("RGBA")),
         "views": [("正面", 180, 0), ("右の横", -90, 0), ("斜め", -145, 14)]},
    ]
    path = os.path.join(repo, "docs", "gear", "eve_uniques_sheet.png")
    make_set_sheet(path, "19日目の23章のユニーク（天門の羽根・祭りの灯籠）",
                   "天門の羽根：19日目、ノアとの親密度が一番高い人にノアが渡す｜祭りの灯籠：前夜祭で最も街を盛り上げた人に（運営からの授与）",
                   rows, details=[{"label": "羽根（胸の右上）", "pairs": [(man, mtex), (g, frames[0])], "center": (1.5, 19.5, -1), "yaw": 205,
                                   "pitch": 12, "scale": 26}])
    sheet = Image.open(path).convert("RGBA")
    lantern_big = big.resize((big.width * 6, big.height * 6), Image.NEAREST)
    canvas = Image.new("RGBA", (max(sheet.width, lantern_big.width + 80), sheet.height + lantern_big.height + 90), (28, 32, 40, 255))
    canvas.paste(sheet, (0, 0))
    from PIL import ImageDraw
    d = ImageDraw.Draw(canvas)
    try:
        from setsheet import font
        f = font(28, True)
    except Exception:  # noqa: BLE001
        f = None
    d.text((40, sheet.height + 14), "祭りの灯籠（手に持つ飾り）：結晶の光が揺れる4枚の絵（32×32。.mcmeta で動かす）", fill=(230, 234, 240, 255), font=f)
    canvas.paste(lantern_big, (40, sheet.height + 60), lantern_big)
    canvas.save(path)
    shutil.copy(path, os.path.join(out, os.path.basename(path)))
    print("ok", path)


if __name__ == "__main__":
    main()
