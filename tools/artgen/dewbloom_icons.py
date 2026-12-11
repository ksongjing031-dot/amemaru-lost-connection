"""露花シリーズ（17階の工房の装備）と、17階のボスのレア「庭守りの剪定鋏」の持ち物の絵（16×16。続けて enhance_icons.py が32×32に
する）。12月7日【補完】。

防具24（6職業 × 頭・胴・脚・足）は文字の並びで描き、武器7とレアの籠手は、形を式で決めて文字の並びにする（ななめの刃・弓の弧・
反った棘を、きれいに描くため）。緑の七宝・青銅・薔薇の紅・藤・花びらのクリーム色・葉の緑・露のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/dewbloom.md・docs/gear/rare_f17.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 緑の七宝（明るい・中・暗い）
    "E": "#5A9878", "e": "#30684C", "z": "#1A422E",
    # 青銅（明るい・中・暗い）と青さび
    "B": "#D6B474", "b": "#A47A3E", "o": "#6C4822", "p": "#58A494",
    # 薔薇の紅（明るい・中・暗い）
    "R": "#EA8C9E", "r": "#BE4458", "q": "#842034",
    # 藤（明るい・中・暗い）
    "V": "#AE9CD8", "v": "#7462A8", "w": "#4C3E78",
    # 花びらのクリーム色（明るい・中・影）
    "C": "#F7F4E8", "c": "#D6D0B8", "x": "#A69E84",
    # 葉の緑（明るい・中・暗い）
    "L": "#8CB878", "l": "#548846", "d": "#335E2A",
    # 蔓の木（明るい・暗い）
    "K": "#885A36", "k": "#5A3820",
    # 蝶の翅（明るい・中・暗い）
    "M": "#E6DEF0", "m": "#AC9CC2", "n": "#76638E",
    # 暮れの庭の色の布（明るい・中・暗い）
    "U": "#4C3E5A", "u": "#32283C", "t": "#1E1624",
    # 暗い所（目・すき間・棘）
    "i": "#161C17", "j": "#2E3A2C",
    # 金（明るい・中）
    "G": "#F2D898", "g": "#CAA046",
    # 鋏の鋼（明るい・中・暗い）
    "S": "#E6ECF2", "s": "#A0AAB6", "a": "#646E7A",
    # 光る露・記憶の花の桃色・花粉の金
    "D": "#D6F4F6", "h": "#8AD4DA", "P": "#F8CCE0", "Y": "#FAE6AC",
}

KIT = IconKit(PAL)
P = "dewbloom_"


def add(name, *rows, prefix=P):
    out = []
    for r in rows:
        if len(r) > 16:
            raise ValueError(f"{name}: 16文字をこえる行：{r!r}（{len(r)}）")
        out.append(r + "." * (16 - len(r)))
    out += ["." * 16] * (16 - len(out))
    KIT.add(prefix + name, "\n".join(out))


def art(fn):
    rows = []
    for y in range(16):
        rows.append("".join((fn(x + 0.5, y + 0.5) or ".") for x in range(16)))
    return rows


def along(px, py, a, b):
    """点を、a から b への線の上の位置 t（0〜1）と、線からのずれ v（線の向きの左がマイナス）と、線の長さに直す"""
    dx, dy = b[0] - a[0], b[1] - a[1]
    L = math.hypot(dx, dy)
    ux, uy = dx / L, dy / L
    rx, ry = px - a[0], py - a[1]
    return (rx * ux + ry * uy) / L, rx * -uy + ry * ux, L


# ---------------------------------------------------------------- ナイト（緑の七宝と青銅の重鎧・紅い薔薇）
add("knight_helm", "", "......obo", ".....eEbEe", "....eEEbEEe", "...zEEEbEEEz", ".rRzEEEEEEEEz", "rRqzbbbbbbbbz", ".rlziiiiiiiiz",
    "..lzEeEEEEeEz", "...zEEEEEEEEz", "...zbEEEEEEbz", "....zebbbbez", ".....zzzzzz")
add("knight_cuirass", "", ".zb..........bz", "zEEb.bbbbbb.bEEz", "zEEEbEEEEEEbEEEz", ".zEEEEEbbEEEEEz", "..eEEEbGGbEEEe",
    "..eEEEbGGbEEEe", "..eEEEEbbEEEEe", "..zEEEEEEEEEEz", "..obbbbbbbbbbo", "..zEEEEEEEEEEz", "...zEeEEEEeEz", "....zzzzzzzz")
add("knight_greaves", "", "...ozzzzzzzzo", "...zEEe..eEEz", "...zEEe..eEEz", "...zbBe..eBbz", "...zEEe..eEEz", "...zEEe..eEEz",
    "...zEEe..eEEz", "...ozzo..ozzo")
add("knight_sabatons", "", "", "", "", "..zEEz...zEEz", "..zEEz...zEEz", "..zEEz...zEEz", "..zEEEb..zEEEb", "..zEEEEb.zEEEEb",
    "..ooooooooooooo")

# ---------------------------------------------------------------- ウィザード（藤色の衣と、花をさした帽子）
add("wizard_hat", "", ".......vV", "......wvVv", "......wvvV", ".....wvvvvV", "....wvvvvvvV", "...RrlCclGglRr", ".wwvvvvvvvvvvvw",
    "wvvvVVVVVVVVvvvw", ".wwwwwwwwwwwwww")
add("wizard_robe", "", ".wv..........vw", "wvVv.cCCCCc.vVvw", "wvvVvcCCCCcvVvvw", ".wvvvvVrRvvvvvw", "..wvvvrRRrvvvw",
    "..wvvvvrrvvvvw", "..wvvvvvvvvvvw", "..obbbbbbbbbbo", "..wvvvvvvvvvvw", "..lLllLllLllLl", "...dddddddddd")
add("wizard_legwear", "", "...wwwwwwwwww", "...wvvvvvvvvw", "...wvvv..vvvw", "...wvvv..vvvw", "...wvvv..vvvw", "...wvvv..vvvw",
    "...lLll..lLll", "...dddd..dddd")
add("wizard_shoes", "", "", "", "", "..wvvw...wvvw", "..wvvw...wvvw", "..wvvb...wvvb", "..wvvvw..wvvvw", "..wwwww..wwwww")

# ---------------------------------------------------------------- ヒーラー（クリーム色の法衣と、鈴蘭）
add("healer_hood", "", ".....cCCCCc", "....cCCCCCCc", "...cCCCCCCCCc", "...cCClLlCCCc", "...cllCClCllc", "...cCiiiiiiCc",
    "...cCiiiiiiCc", "...cCiiiiiiCc", "...ccCiiiiCcc", "....xccccccx")
add("healer_robe", "", ".lL..........Ll", "lLCC.cCCCCc.CCLl", "LCCCcCCCCCCcCCCL", ".cCClCCbbCClCCc", "..cClCbCCbClCc",
    "..cClCCbbCClCc", "..cClCCCCCClCc", "..cClCCCCCClCc", "..llllllllllll", "..cCCCCCCCCCCc", "...xxxxxxxxxx")
add("healer_legwear", "", "...cccccccccc", "...cCCCCCCCCc", "...cCCC..CCCc", "...cCCC..CCCc", "...cCCC..CCCc", "...cCCC..CCCc",
    "...llll..llll")
add("healer_shoes", "", "", "", "", "..cCCc...cCCc", "..cCCc...cCCc", "..cCCCc..cCCCc", "..ooooo..ooooo")

# ---------------------------------------------------------------- アーチャー（緑の胴着と、花びらの肩掛け）
add("archer_cap", "", "..........Ll", ".........LlL", "........LlL", "..Rr...LlL", ".rGRdllllld", "..rdllLLLlld", "..dllLLLLLlld",
    "..dllllllllld", ".ddddddddddddd", "dlllllllllllld")
add("archer_jerkin", "", ".CC..........CC", "CCRC.dlllld.CRCC", "CRCCdlLLLLldCCRC", ".RCdllLLLLlldCR", "..dlllllBblld",
    "..dlllllblllld", "..dlllllllllld", "..kkkkkkkkkkkk", "..dlllllllllld", "...dddddddddd")
add("archer_leggings", "", "...dddddddddd", "...dllld.dllld", "...dllld.dllld", "...dbBbd.dbBbd", "...dllld.dllld", "...dllld.dllld",
    "...ddddd.ddddd")
add("archer_boots", "", "", "", "..L......L", "..Ldlld..Ldlld", "...dlld...dlld", "...dlld...dlld", "...dllld..dllld",
    "...kkkkk..kkkkk")

# ---------------------------------------------------------------- ローグ（暮れの庭の色の装束と、蝶の翅）
add("rogue_mask", "", ".....uuuuuu", "....uUUUUUUu", ".mm.uUUUUUUu.mm", "mMMmuUUUUUUumMMm", "mMiMmiiUUiimMiMm", ".mMMmuUUUUumMMm",
    "..mm.uUUUUUu.mm", "...uUUUUUUUUu", "....uuUUUUuu", ".....uuuuuu")
add("rogue_garb", "", ".mm..........mm", "mMMm.uuuuuu.mMMm", "mMMMuUUUUUUuMMMm", ".uUUkUUUUUUkUUu", "..uUUkUUUUkUUu",
    "..uUUUkUUkUUUu", "..obbbbmMbbbbo", "..uUUUUUUUUUUu", "..uUUUUUUUUUUu", "...tttttttttt")
add("rogue_leggings", "", "...uuuuuuuuuu", "...uUUUu.uUUUu", "...uUUUu.uUUUu", "...ubBbu.ubBbu", "...ubBbu.ubBbu", "...uUUUu.uUUUu",
    "...ttttt.ttttt")
add("rogue_tabi", "", "", "", "", "..uUUu...uUUu", "..uUUu...uUUu", "..uUUUu..uUUUu", "..ccccc..ccccc")

# ---------------------------------------------------------------- モンク（クリーム色の道着と、庭師の前掛け）
add("monk_headband", "", "", "", ".rR", "rGRdllllllllld", ".rRdlLLLLLLLLdlL", "...dllllllllldLl", ".............Ll",
    "............Ll")
add("monk_gi", "", ".CC..........CC", "CcCC.cCCCCc.CCcC", "cCCCclCCCClcCCCc", ".cCCClCCCClCCCc", "..cCClllllllCc",
    "..cCClllllllCc", "..llllllllllll", "..cCCldsSlllCc", "..cCClllllllCc", "...xxlllllllxx")
add("monk_hakama", "", "...dddddddddd", "...dllllllllld", "...dlll..llld", "...dlll..llld", "...dlll..llld", "...dlll..llld",
    "...rCrC..CrCr")
add("monk_sandals", "", "", "", "", "", "..lLl....lLl", "..lbbl...lbbl", "..ooooo..ooooo")


# ---------------------------------------------------------------- 武器（形を式で決める）

def sword(px, py):
    """薔薇剣：左下の柄から右上の切っ先へ。緑の七宝の刃（ふちが鋼）に、青銅の蔓がななめに巻く。葉と露。鍔の青銅の葉と紅い薔薇"""
    a, b = (5.6, 10.4), (13.8, 2.2)
    t, v, L = along(px, py, a, b)
    if math.hypot(px - 5.0, py - 11.0) <= 1.35:
        return "Y" if math.hypot(px - 5.0, py - 11.0) < 0.5 else ("R" if py < 11.0 else "r")
    if 0.06 <= t <= 1.0:
        half = 1.5 if t < 0.84 else 1.5 * (1.0 - t) / 0.16
        if abs(v) <= half:
            if t > 0.84:
                return "S"
            band = (t * 7.0 + v * 0.35) % 1.0
            if band < 0.2 and t < 0.8:
                return "b"
            if abs(v) > half - 0.5:
                return "S" if v < 0 else "s"
            return "E" if v < 0 else "e"
    for lx, ly, col in ((9.6, 4.2, "l"), (11.6, 7.6, "l")):
        if math.hypot(px - lx, py - ly) < 0.7:
            return col
    for dx, dy in ((10.4, 3.4), (12.4, 7.0)):
        if math.hypot(px - dx, py - dy) < 0.55:
            return "D"
    t2, v2, _ = along(px, py, a, (2.4, 13.6))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.6:
        return "k" if t2 < 0.8 else "b"
    t3, v3, _ = along(px, py, (3.0, 8.8), (7.8, 13.0))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.55:
        return "b" if 0.2 < t3 < 0.8 else "l"
    return None


def greatsword(px, py):
    """藤棚大剣：幅の広い緑の七宝の刃を、青銅の格子が区切る。両わきに藤の房。鍔は青銅の梁"""
    a, b = (5.0, 11.0), (13.6, 2.4)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 2.0 if t < 0.82 else 2.0 * (1.0 - t) / 0.18
        if abs(v) <= half:
            if abs(v) > half - 0.6:
                return "b" if v > 0 else "B"
            if abs(v) < 0.4 or (t * 4.0) % 1.0 < 0.14:
                return "b"
            return "E" if v < 0 else "e"
    for cx, cy in ((7.4, 3.6), (13.2, 8.2), (4.0, 6.0)):
        if abs(px - cx) <= 0.9 and cy <= py <= cy + 2.6:
            d = py - cy
            if d > 2.1:
                return "P"
            if abs(px - cx) <= 0.9 - d * 0.25:
                return "V" if d < 1.0 else "v"
    t2, v2, _ = along(px, py, a, (2.0, 14.0))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.65:
        return "k" if t2 < 0.8 else "b"
    t3, v3, _ = along(px, py, (2.6, 8.6), (7.4, 13.4))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.8:
        return "b" if 0.25 < t3 < 0.75 else "l"
    return None


def grimoire(px, py):
    """押花書：緑の革の表紙と青銅の角の書。上に、記憶の露の泡と、その中の小さな花"""
    if 2.0 <= px <= 13.0 and 9.0 <= py <= 15.0:
        if (px < 3.0 or px > 12.0) and (py < 10.0 or py > 14.0):
            return "b"
        if 7.0 <= px <= 8.0:
            return "o"
        if py > 14.0:
            return "C"
        if 4.0 <= px <= 6.0 and 11.0 <= py <= 13.0:
            return "R" if (px - 5.0) ** 2 + (py - 12.0) ** 2 < 0.8 else "l"
        return "L" if px < 7.0 else "l"
    d = math.hypot(px - 7.5, py - 5.0)
    if d < 0.7:
        return "Y"
    if d < 1.6:
        return "R" if abs(px - 7.5) < 0.6 or abs(py - 5.0) < 0.6 else None
    if 3.0 <= d <= 3.8:
        return "D" if py < 4.5 and px < 7.5 else "h"
    if abs(px - 7.5) < 0.5 and 0.5 <= py < 1.6:
        return "h"
    return None


def bell_staff(px, py):
    """鈴蘭杖：緑の茎の柄と、根もとの二枚の細い葉。上で右へ曲がる茎から、白い鈴蘭の花が三つ下がる（下のふちが外へ反り、中に露）"""
    for k, a in enumerate((125.0, 75.0, 30.0)):
        bx = 11.0 + 3.2 * math.cos(math.radians(a))
        by = 4.6 - 3.2 * math.sin(math.radians(a)) + 0.4
        dx, dy = px - bx, py - by
        if 0.0 <= dy < 1.0 and abs(dx) < 0.5:
            return "l"
        if 1.0 <= dy < 1.7 and abs(dx) < 0.7:
            return "C"
        if 1.7 <= dy < 2.8 and abs(dx) < 1.0:
            return "C" if dx < 0.2 else "c"
        if 2.8 <= dy < 3.4 and abs(dx) < 1.3:
            return "c" if abs(dx) < 0.8 else "x"
        if 3.4 <= dy < 4.0 and abs(dx) < 0.45:
            return "D"
    if 7.0 <= px <= 8.0 and 4.6 <= py <= 16.0:
        if 11.0 <= py <= 13.0:
            return "k"
        if py > 15.0:
            return "b"
        return "l" if px < 7.5 else "d"
    for lx, ang in ((5.6, 1), (9.4, -1)):
        t, v, _ = along(px, py, (7.5, 13.0), (lx, 7.4))
        if 0.0 <= t <= 1.0 and abs(v) < 0.75 * math.sin(math.pi * min(1.0, t * 1.05 + 0.05)):
            return "L" if v * ang < 0 else "l"
    d = math.hypot(px - 11.0, py - 4.6)
    ang = math.degrees(math.atan2(4.6 - py, px - 11.0))
    if 2.75 <= d <= 3.65 and 0 <= ang <= 180:
        return "L" if ang > 90 else "l"
    return None


def bow(px, py):
    """蔓弓：弦は右の露の光の糸（露の玉が三つ）。腕は蔓の木と葉。腕の先に紅い花"""
    cx, cy = 15.5, 8.0
    r = math.hypot(px - cx, py - cy)
    ang = math.degrees(math.atan2(py - cy, cx - px))
    if 6.6 <= r <= 7.9 and -56 <= ang <= 56:
        if abs(ang) < 8:
            return "k"
        return "K" if (int(r * 2) + int(ang / 9)) % 2 == 0 else "k"
    for lx, ly in ((7.4, 4.4), (7.4, 11.6)):
        if math.hypot(px - lx, py - ly) < 0.85:
            return "L" if px < lx else "l"
    for fx, fy in ((11.6, 1.8), (11.6, 14.2)):
        dd = math.hypot(px - fx, py - fy)
        if dd < 0.6:
            return "Y"
        if dd < 1.5:
            return "R" if py < fy else "r"
    if 11.6 <= px <= 12.4 and 2.5 <= py <= 13.5:
        if any(abs(py - by) < 0.5 for by in (4.5, 8.0, 11.5)):
            return "D"
        return "h"
    return None


def daggers(px, py):
    """棘刃：左下の柄から右上の先へ、反った黒緑の棘の刃（右のふちが桃色に光る・背に小さな棘）。青銅の萼と、舞う紅い花びら"""
    a = (5.0, 11.0)
    best = None
    for k in range(40):
        t = k / 39.0
        cx = a[0] + 9.0 * t + 1.6 * math.sin(math.pi * t * 0.9)
        cy = a[1] - 9.4 * t
        best = min(best or (9e9, 0), (math.hypot(px - cx, py - cy), t))
    dist, t = best
    half = 2.0 * (1.0 - t) + 0.25
    if dist <= half and t > 0.04:
        side = (px - (a[0] + 9.0 * t)) - (py - (a[1] - 9.4 * t))
        if dist > half - 0.55 and side > 0:
            return "P"
        return "j" if side < 0 else "i"
    for sx, sy in ((5.4, 7.6), (7.4, 4.8)):
        if abs(px - sx) + abs(py - sy) < 0.8:
            return "j"
    t2, v2, _ = along(px, py, a, (2.2, 13.8))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.6:
        return "k" if t2 < 0.75 else "b"
    t3, v3, _ = along(px, py, (3.4, 9.4), (6.6, 12.6))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.55:
        return "b" if 0.2 < t3 < 0.8 else "o"
    for fx, fy in ((2.4, 4.4), (12.8, 12.0)):
        if math.hypot(px - fx, py - fy) < 0.9:
            return "R" if px < fx else "r"
    return None


def shears(px, py):
    """庭守りの剪定鋏：左下の青銅の拳（上に鋼の拳の板・手の甲の金の花冠・下に緑の布の手首）から、右上へ少し開いた二枚の
    鋼の刃（向かい合うふちが露の色に光る）。刃のつけ根に金の要の鋲"""
    if math.hypot(px - 8.6, py - 7.4) < 0.9:
        return "G"
    for k, tip in enumerate(((14.8, 2.4), (12.4, 0.6))):
        t, v, _ = along(px, py, (8.6, 7.4), tip)
        if 0.0 <= t <= 1.0:
            half = 0.95 * (1.0 - t) + 0.2
            if abs(v) <= half:
                inner = v < 0 if k == 0 else v > 0
                if inner and abs(v) > half - 0.45 and t > 0.12:
                    return "D"
                return ("S" if k == 0 else "s") if not inner else ("s" if k == 0 else "a")
    dx, dy = abs(px - 5.2), abs(py - 10.8)
    if dx <= 3.3 and dy <= 3.1 and not (dx > 2.5 and dy > 2.3):
        d = math.hypot(px - 5.0, py - 11.0)
        if d < 0.6:
            return "Y"
        if 1.1 <= d <= 1.9:
            return "G" if int((math.degrees(math.atan2(py - 11.0, px - 5.0)) + 360) // 45) % 2 else "g"
        if py < 8.7:
            return "a" if px > 3.0 else "s"
        if py > 13.0:
            return "l" if px < 6.0 else "d"
        return "b" if px < 5.2 else "o"
    return None


for _name, _fn in (("sword", sword), ("greatsword", greatsword), ("staff", grimoire), ("bell_staff", bell_staff), ("bow", bow),
                   ("daggers", daggers)):
    add(_name, *art(_fn))
# 牡丹拳：緑の七宝の拳（上に青銅の指の節）・手の甲の紅い牡丹（金の芯）・親指・手首の青銅の輪と葉
add("gauntlets", "", "....obobobo", "...oBBBBBBBo", "...zEEEEEEEEz", "...zEERRrEEEz", "..zEERRYRrEEEz", "..zERRYYYRrEzEz",
    "..zEERrYrrEEzEz", "...zEErrrEEzEz", "...zEEEEEEEEz", "..LobbbbbbbboL", ".LobBbbBbbBbboL", ".lobbbbbbbbbbol", "..ooooooooooo")
add("keeper_shears", *art(shears), prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
RARE_NAMES = ["keeper_shears"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n not in RARE_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_dewbloom"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "dewbloom_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
