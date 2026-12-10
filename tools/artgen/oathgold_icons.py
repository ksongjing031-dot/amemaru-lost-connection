"""誓金シリーズ（18階の工房の装備）と、18階のボスのレア「問いの法衣」の持ち物の絵（16×16。続けて enhance_icons.py が32×32に
する）。12月7日【補完】。

防具24（6職業 × 頭・胴・脚・足）と法衣は文字の並びで描き、武器7は、形を式で決めて文字の並びにする（ななめの刃・弓の弧・浮かぶ
天秤を、きれいに描くため）。白い大理石・白の七宝・金・紺・灰・膜の淡い藤色のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/oathgold.md・docs/gear/rare_f18.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 白い大理石（明るい・中・影）
    "M": "#FAF9F5", "m": "#DAD7CE", "n": "#A8A49B",
    # 白の七宝の板（明るい・中・影）
    "W": "#F6F7F9", "w": "#D0D4DB", "v": "#979DA8",
    # 神殿の金（明るい・中・暗い・いちばん暗い）
    "G": "#FAE6A8", "g": "#D8B04C", "o": "#9A7426", "O": "#5C4314",
    # 誓いの鋼（明るい・中・暗い）
    "S": "#EAF0F6", "s": "#AEB8C6", "a": "#707C8C",
    # 夜の紺（明るい・中・暗い）
    "N": "#5A66A2", "u": "#333E72", "t": "#1D2548",
    # 沈黙の灰（明るい・中・暗い）
    "A": "#A8A7B0", "c": "#76757E", "d": "#4C4C54",
    # 光喰いの膜（明るい・中・暗い）
    "V": "#F0EEF8", "e": "#C2BCD4", "f": "#8E86A6",
    # 白い布（明るい・中・影）
    "C": "#FCFBF8", "k": "#E6E4DE", "x": "#BEBCB6",
    # 暗い所（目・すき間）
    "i": "#17171F", "j": "#32323E",
    # 光：光輪（明るい・中）・誓いの文の金・香の煙と問いの光・膜の光
    "H": "#FFF2D4", "h": "#F0D088", "Y": "#FCE8AE", "y": "#E6BE58", "B": "#D4E0F0", "b": "#A2B6D2", "L": "#D0C8EE",
}

KIT = IconKit(PAL)
P = "oathgold_"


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


# ---------------------------------------------------------------- ナイト（白の七宝の重鎧・金の光輪と天秤・紺の上衣）
add("knight_helm", "", "....ggggggg", "...g.......g", "....ggggggg", ".......o", ".....vWWWWv", "....vWWWWWWv", "...vWWWWWWWWv",
    "...vWWWWWWWWv", "...vggggggggv", "...viiiiiiiiv", "...vWwWWWWwWv", "...vWWWWWWWWv", "....vwwwwwwv", ".....vvvvvv")
add("knight_cuirass", "", ".vg..........gv", "vWWg.gggggg.gWWv", "vWWWgWWWWWWgWWWv", ".vWWWWWgWWWWWWv", "..wWWWgggggWWw",
    "..wWWWgWgWgWWw", "..wWWWWWWWWWWw", "..vWWWWWWWWWWv", "..oggggggggggo", "..vuuNuuuuNuuv", "...guuuuuuuug", "....gggggggg")
add("knight_greaves", "", "...gvvvvvvvvg", "...vWWw..wWWv", "...vWWw..wWWv", "...vgGg..gGgv", "...vWWw..wWWv", "...vWWw..wWWv",
    "...vWWw..wWWv", "...gvvg..gvvg")
add("knight_sabatons", "", "", "", "", "..vWWv...vWWv", "..vWWv...vWWv", "..gggg...gggg", "..vWWWg..vWWWg", "..vWWWWg.vWWWWg",
    "..ooooooooooooo")

# ---------------------------------------------------------------- ウィザード（紺の書記の衣と、金の文字・白い羽根の筆）
add("wizard_hat", "", ".....gggggg", "....tuuuuuuN", "....tuuuuuuN", "..C.tuuuuuuN", "..CCtuuuuuuN", "...CtuuuuuuN", "...Cgggggggg",
    "....gogogogo", "...tuuuuuuuuN", "...tttttttttt")
add("wizard_robe", "", ".tu..........ut", "tuNu.CCCCCC.uNut", "tuuNuCkkkkCuNuut", ".tuuugCggCguuut", "..tuuguGGuguut",
    "..tuuguuuuguut", "..tuuguuuuguut", "..oggggggggggo", "..tuuguuuuguxt", "..tuggogogoggt", "...tttttttttt")
add("wizard_legwear", "", "...tttttttttt", "...tuuuuuuuut", "...tuuu..uuut", "...tuuu..uuut", "...tuuu..uuut", "...gogo..gogo",
    "...tttt..tttt")
add("wizard_shoes", "", "", "", "", "..tuut...tuut", "..tuut...tuut", "..tuug...tuug", "..tuuut..tuuut", "..ttttt..ttttt")

# ---------------------------------------------------------------- ヒーラー（白い祭服と、紺の帯・金の輪）
add("healer_hood", "", ".....xkkkkx", "....xkCCCCkx", "...xkCCCCCCkx", "...gggggGgggg", "...xkiiiiiikx", "...xCiiiiiiCx",
    "...xCiiiiiiCx", "...xCiiiiiiCx", "...xxCiiiiCxx", "....xkkkkkkx")
add("healer_robe", "", ".gk..........kg", "gkCC.kCCCCk.CCkg", "gCCCkCCCCCCkCCCg", ".kCCuCCCCCCuCCk", "..kCuCCCCCCuCk",
    "..kCuCCCCCCuCk", "..kCgCCCCCCgCk", "..oggggggggggo", "..kCuCCCCgguCk", "..kCuCCCCgguCk", "...gggggggggg")
add("healer_legwear", "", "...xxxxxxxxxx", "...xCCCCCCCCx", "...xCCC..CCCx", "...xCCC..CCCx", "...xCCC..CCCx", "...xCCC..CCCx",
    "...gggg..gggg")
add("healer_shoes", "", "", "", "", "..xCCx...xCCx", "..xCCx...xCCx", "..xCCCx..xCCCx", "..ttttt..ttttt")

# ---------------------------------------------------------------- アーチャー（白い胴着と、紺の肩掛け・金の天秤の当て）
add("archer_cap", "", ".....xkkkkx", "....xkCCCCkx", "...xkCCCCCCkx", "...kxkxkxkxkx", "...xCCgggCCCx", "...xCCgGgCCCx",
    "...xkCCCCCCkx..t", "....xkkkkkkx..ut", "............ut", "...........ut")
add("archer_jerkin", "", ".uN..........Nu", "uNNg.tuuuut.gNNu", "uNNNgtNNNNtgNNNu", ".xkCtgCCCCCCCkx", "..xCCtgCCCCCCx",
    "..xCCCtgCCCCCx", "..xCCCCtgCCCCx", "..tuuuuggguuut", "..xCCCCCCCCCCx", "...xxxxxxxxxx")
add("archer_leggings", "", "...xxxxxxxxxx", "...xCCCx.xCCCx", "...xCCCx.xCCCx", "...xgGgx.xgGgx", "...xCCCx.xCCCx", "...xCCCx.xCCCx",
    "...xxxxx.xxxxx")
add("archer_boots", "", "", "", "", "...xCCx...xCCx", "..tuNut..tuNut", "...xCCx...xCCx", "...xCCCg..xCCCg", "...ttttt..ttttt")

# ---------------------------------------------------------------- ローグ（灰の装束と、膜の肩掛け・金の封じの印）
add("rogue_mask", "", ".....dddddd", "....dccccccd", "...dcccccccccd", "...feeeeeeeeef", "...diiccccciid", "...dccccccccd",
    "...dccgggccccd", "...dccgiigcccd", "....dcgggccd", ".....dddddd")
add("rogue_garb", "", ".eV..........Ve", "eVVe.dccccd.eVVe", "eVVVecAAAAceVVVe", ".dcciAAAAAAicccd", "..dccicAAicccd",
    "..dcccicicccd", "..jjjjjgGgjjjj", "..dcccgiigcccd", "..dcccccccccd", "...ffffffffff")
add("rogue_leggings", "", "...dddddddddd", "...dcccd.dcccd", "...dcccd.dcccd", "...dgGgd.dgGgd", "...dgGgd.dgGgd", "...dcccd.dcccd",
    "...ddddd.ddddd")
add("rogue_tabi", "", "", "", "", "..dccd...dccd", "..dccd...dccd", "..dcccd..dcccd", "..eeeee..eeeee")

# ---------------------------------------------------------------- モンク（白い道着と、白い石の数珠・金の額環）
add("monk_headband", "", "", "", "", "..ogggggggggggo", ".ogGgggggggggGgo", "..ogggggggggggo", ".......gGg...tu", "............tu",
    "...........tu")
add("monk_gi", "", ".gk..........kg", "gkCC.kCCCCk.CCkg", "kCCCnkuCCuCkCCCk", ".kCCCnuCCuCCCCk", "..kCCunCCuCCCk",
    "..kCCuCngGuCCk", "..tttttttntttt", "..kCCuCCCCnuCk", "..kCCuCCCCCnCk", "...xxxxxxxxxxx")
add("monk_hakama", "", "...tttttttttt", "...tuuuuuuuuut", "...tuNu..uNut", "...tuNu..uNut", "...tuNu..uNut", "...tuNu..uNut",
    "...gggg..gggg")
add("monk_sandals", "", "", "", "", "", "..uNu....uNu", "..uttu...uttu", "..mmmmm..mmmmm")

# ---------------------------------------------------------------- 18階のボスのレア「問いの法衣」（白い法衣・紺の襟・金の天秤・問いの石）
add("robe", "", ".kC....gg....Ck", "kCCC.tuNNut.CCCk", "kCCCCguuuugCCCCk", "kCCCCCCgCCCCCCCk", ".kCCCCgggggCCCk.", ".kCgkCgCgCgCkgk.",
    "..kgkCCCCCCkgk", "..kgkCCbBCCkgk", "..oggggggggggo", "..tuNkCCCCkNut", "..tuNkCCCCkNut", "..ggggCCCCgggg", "...kCCCCCCCCk",
    "....xxxxxxxx", prefix="question_")


# ---------------------------------------------------------------- 武器（形を式で決める）

def sword(px, py):
    """天秤剣：左下の柄から右上の切っ先へ。白い鋼の刃（まん中に金の文字の溝）。鍔は天秤の竿（柄と直角）と、両はしに下がる金の皿"""
    a, b = (6.2, 9.8), (14.2, 1.8)
    t, v, L = along(px, py, a, b)
    if 0.04 <= t <= 1.0:
        half = 1.45 if t < 0.82 else 1.45 * (1.0 - t) / 0.18
        if abs(v) <= half:
            if t > 0.82:
                return "S"
            if abs(v) < 0.45 and t > 0.12:
                return "y" if (int(t * 12) % 2 == 0) else "Y"
            return "S" if v < 0 else "s"
    # 天秤の竿（刃と直角）と両はしの皿
    t2, v2, _ = along(px, py, (2.6, 6.2), (9.8, 13.4))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.55:
        return "g" if 0.3 < t2 < 0.7 else "G"
    for cx, cy in ((2.4, 8.6), (9.4, 15.0)):
        if abs(py - cy) < 0.55 and abs(px - cx) < 1.3:
            return "g"
        if cy - 2.2 < py < cy - 0.5 and abs(px - cx) < 0.4:
            return "o"
    t3, v3, _ = along(px, py, a, (2.6, 13.4))
    if 0.15 <= t3 <= 1.0 and abs(v3) < 0.6:
        return "u" if t3 < 0.8 else "g"
    return None


def greatsword(px, py):
    """碑大剣：幅の広い白い大理石の刃（金の縁と、灯る四つの欠片）。切っ先の上に、金の光輪"""
    a, b = (5.0, 11.0), (13.0, 3.0)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 2.1 if t < 0.84 else 2.1 * (1.0 - t) / 0.16
        if abs(v) <= half:
            if abs(v) > half - 0.6:
                return "g" if v > 0 else "G"
            for k in range(4):
                if abs(t - (0.25 + 0.17 * k)) < 0.05 and abs(v) < 0.8:
                    return "Y"
            return "M" if v < 0 else "m"
    d = math.hypot(px - 14.0, py - 1.6)
    if 1.0 <= d <= 1.75 and not (px > 14.6 and py > 1.6):
        return "h" if int(math.degrees(math.atan2(py - 1.6, px - 14.0)) // 60) % 2 else "g"
    t2, v2, _ = along(px, py, a, (2.0, 14.0))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.65:
        return "u" if t2 < 0.8 else "g"
    t3, v3, _ = along(px, py, (2.4, 8.4), (7.6, 13.6))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.85:
        return "m" if 0.25 < t3 < 0.75 else "g"
    return None


def grimoire(px, py):
    """問答書：白い革の表紙と金の角の書（頁に金の文字）。上に、小さな金の天秤（柱と竿・二つの皿の光）"""
    if 2.0 <= px <= 13.0 and 9.0 <= py <= 15.0:
        if (px < 3.0 or px > 12.0) and (py < 10.0 or py > 14.0):
            return "g"
        if 7.0 <= px <= 8.0:
            return "o"
        if py > 14.0:
            return "k"
        if int(py) % 2 == 1 and 3.0 <= px <= 12.0 and int(px * 1.7) % 4 != 0:
            return "y"
        return "C" if px < 7.0 else "k"
    if 7.0 <= px <= 8.0 and 2.4 <= py <= 7.4:
        return "g"
    if abs(py - 2.6) < 0.5 and 3.0 <= px <= 12.0:
        return "G"
    for cx, glow in ((3.6, "Y"), (11.4, "B")):
        if abs(px - cx) < 0.45 and 3.0 < py < 5.4:
            return "o"
        if abs(py - 5.8) < 0.5 and abs(px - cx) < 1.4:
            return "g"
        if abs(py - 4.9) < 0.5 and abs(px - cx) < 0.6:
            return glow
    if abs(py - 7.9) < 0.5 and 6.0 <= px <= 9.0:
        return "o"
    if abs(px - 7.5) < 0.5 and 0.5 <= py < 1.6:
        return "H"
    return None


def bell_staff(px, py):
    """香炉杖：白い大理石の柄と、右へ曲がって下を向く金の鉤。鉤の先から下がる香炉（光る帯）と、昇る煙"""
    if 6.0 <= px <= 7.0 and 4.0 <= py <= 16.0:
        if 10.0 <= py <= 12.0:
            return "u"
        if py > 15.0 or 7.0 <= py <= 7.8:
            return "g"
        return "M" if px < 6.5 else "m"
    d = math.hypot(px - 9.0, py - 4.0)
    ang = math.degrees(math.atan2(4.0 - py, px - 9.0))
    if 2.0 <= d <= 2.9 and -30 <= ang <= 180:
        return "G" if ang > 70 else "g"
    if abs(px - 11.5) < 0.45 and 5.0 <= py < 7.0:
        return "o"
    if 7.0 <= py <= 11.0 and abs(px - 11.5) <= 1.6 and not (py > 10.3 and abs(px - 11.5) > 1.0):
        if abs(py - 8.8) < 0.5:
            return "H"
        return "g" if px < 11.5 else "o"
    for sx, sy in ((12.6, 2.2), (13.6, 0.8)):
        if math.hypot(px - sx, py - sy) < 0.65:
            return "B"
    return None


def bow(px, py):
    """光輪弓：弦は右の光の糸。腕は白い大理石と金の縁。握りのまわりに、金の光輪（光る節）"""
    cx, cy = 15.5, 8.0
    r = math.hypot(px - cx, py - cy)
    ang = math.degrees(math.atan2(py - cy, cx - px))
    if 6.6 <= r <= 7.9 and -58 <= ang <= 58:
        if abs(ang) < 9:
            return "u"
        return "g" if r > 7.5 else ("M" if ang < 0 else "m")
    d = math.hypot(px - 7.6, py - 8.0)
    if 2.6 <= d <= 3.35:
        a2 = math.degrees(math.atan2(py - 8.0, px - 7.6))
        return "H" if int((a2 + 360) // 45) % 2 == 0 else "g"
    for fx, fy in ((11.6, 1.6), (11.6, 14.4)):
        if math.hypot(px - fx, py - fy) < 0.75:
            return "H"
    if 11.6 <= px <= 12.4 and 2.4 <= py <= 13.6:
        return "h"
    return None


def daggers(px, py):
    """沈黙刃：左下の柄から右上の先へ、まっすぐ細る灰白の刃（溝が藤色に光る）。封じの印の鍔と、柄頭から下がる膜の帯"""
    a, b = (5.2, 10.8), (13.6, 2.4)
    t, v, L = along(px, py, a, b)
    if 0.1 <= t <= 1.0:
        half = 1.3 * (1.0 - t) + 0.3
        if abs(v) <= half:
            if abs(v) < 0.4 and t < 0.85:
                return "L"
            return "s" if v < 0 else "a"
    if math.hypot(px - 5.2, py - 10.8) < 1.5:
        return "i" if abs(px - py + 5.6) < 0.5 and math.hypot(px - 5.2, py - 10.8) < 1.0 else "g"
    t2, v2, _ = along(px, py, a, (2.6, 13.4))
    if 0.3 <= t2 <= 1.0 and abs(v2) < 0.6:
        return "c" if t2 < 0.85 else "g"
    for k, (vx, vy) in enumerate(((2.0, 14.2), (1.2, 15.2), (2.4, 15.4))):
        if math.hypot(px - vx, py - vy) < 0.7:
            return "e" if k != 2 else "L"
    return None


for _name, _fn in (("sword", sword), ("greatsword", greatsword), ("staff", grimoire), ("bell_staff", bell_staff), ("bow", bow),
                   ("daggers", daggers)):
    add(_name, *art(_fn))
# 祈拳：白い拳（上に金の拳の板）・手の甲の前の光輪（光る節）と、金の円板・親指・手首の紺と白い石の数珠と房
add("gauntlets", "", "....ggggggggg", "...gGGgGGgGGg", "...gogogogogo", "..nMMMMMMMMMn", "..nMMhgggHMMn", "..nMhgGYGghMnn",
    "..nMMhgggHMnMn", "..nMMMMMMMMnMn", "...nMMMMMMnMMn", "...tuuuuuuuut", "..mMmMmMmMmMm", "...tuNuuuNut", "......g", "......H")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
RARE_NAMES = ["question_robe"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n not in RARE_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_oathgold"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "oathgold_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
