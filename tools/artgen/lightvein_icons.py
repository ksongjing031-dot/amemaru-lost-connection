"""光脈シリーズ（19階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。12月7日【補完】。

防具24（6職業 × 頭・胴・脚・足）は文字の並びで描き、武器7は、形を式で決めて文字の並びにする（ななめの刃・弓の弧・浮かぶ心臓を、
きれいに描くため）。外殻の暗い金属・くもった結晶・環の金・白の多面体・青緑のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/lightvein.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 外殻の暗い金属（明るい・中・暗い）
    "S": "#5A6A8E", "s": "#34405A", "a": "#1A2030",
    # くもった結晶（明るい・中・影）
    "C": "#ECF0FA", "c": "#BEC8E0", "q": "#8894B2",
    # 環の金（明るい・中・暗い・いちばん暗い）
    "G": "#F2DEA8", "g": "#CCAC50", "o": "#93762A", "O": "#584416",
    # 白の多面体（明るい・中・影）
    "W": "#FDFEFF", "w": "#DADEE5", "v": "#A8ACB6",
    # 深い青緑の布（明るい・中・暗い）
    "T": "#4A8496", "t": "#2A5A68", "u": "#183842",
    # 零化の灰（明るい・中・暗い）
    "A": "#A4A4AE", "e": "#72727C", "d": "#484852",
    # 断絶の赤・静寂の青
    "R": "#D87464", "r": "#A6382E", "B": "#6E8CEA", "b": "#324890",
    # 暗い所（目・すき間）
    "i": "#0A0D14", "j": "#232A38",
    # 光：光の糸（明るい・中）・脈打つ結晶（明るい・中）
    "H": "#C8F2FA", "h": "#7AD2EA", "P": "#C8E4FE", "p": "#7CB4F4",
}

KIT = IconKit(PAL)
P = "lightvein_"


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


# ---------------------------------------------------------------- ナイト（外殻の板金の重鎧・結晶の帯と心臓・環の金）
add("knight_helm", "", "......gggg", ".....g....g", "....aSSSSSSa", "...aSSSSSSSSa", "...aSsSSSSsSa", "...asSSSSSSsa",
    "...aiiiiiiiia", "...aiccccccia", "...asSSSSSSsa", "...gsSSSSSSsg", "...gssssssssg", "....gsssssssg", ".....aaaaaa")
add("knight_cuirass", "", ".sg..........gs", "sSSg.gggggg.gSSs", "sSSSgSSSSSSgSSSs", ".sSSSSSggSSSSSs", "..aaaaagCgaaaaa",
    "..sSSSSgcgSSSs", "..aaaaaaaaaaaa", "..sSSSSSSSSSSs", "..oggggggggggo", "..utTuuuuuTtuu", "...gttttttttg", "....gggggggg")
add("knight_greaves", "", "...gssssssssg", "...sSSs..sSSs", "...aaaa..aaaa", "...sSSs..sSSs", "...sggs..sggs", "...sSSs..sSSs",
    "...aaaa..aaaa", "...sSSs..sSSs", "...gssg..gssg")
add("knight_sabatons", "", "", "", "", "..sSSs...sSSs", "..sSSs...sSSs", "..gggg...gggg", "..sSSSg..sSSSg", "..sSSSSg.sSSSSg",
    "..iiiiiiiiiiiii")

# ---------------------------------------------------------------- ウィザード（青緑の導衣と、白い循環路・結晶の飾り）
add("wizard_hat", "", "......tuu", ".....tTTTu", "....tTTTTTu", "...tTTTTTTTu", "...tTTwTTTTTu", "...tTTwwwTTTu", "...ggggCgggg",
    "...gogoqogog", "...uuuuuuuuu")
add("wizard_robe", "", ".ut..........tu", "utTt.ssssss.tTtu", "uTTTtsgggsstTTTu", ".uTTwTTTTTTwTTu", "..uTTwwwwTTTu.",
    "..uTTwTCgTTwTu", "..uTTwTTTTwTTu", "..oggggggggggo", "..uTwTTTTTTwTu", "..uTwwwTTwwwTu", "...uuuuuuuuuu")
add("wizard_legwear", "", "...uuuuuuuuuu", "...uTTTTTTTTu", "...uTwT..TwTu", "...uTwT..TwTu", "...uTwT..TwTu", "...uwww..wwwu",
    "...uuuu..uuuu")
add("wizard_shoes", "", "", "", "", "..uTTu...uTTu", "..uTTu...uTTu", "..uTTg...uTTg", "..uTTTu..uTTTu", "..uuuuu..uuuuu")

# ---------------------------------------------------------------- ヒーラー（白い衣と、青緑の帯・環の金の弧）
add("healer_hood", "", "....g.g.g.g", ".....vwwwwv", "....vwWWWWwv", "...vwWWWWWWwv", "...tttttttttt", "...vwiiiiiiwv",
    "...vWiiiiiiWv", "...vWiiiiiiWv", "...vWiiiiiiWv", "...vvWiiiiWvv", "....vwwwwwwv")
add("healer_robe", "", ".wW..........Ww", "wWWW.wWWWWw.WWWw", "wWWWwWWWWWWwWWWw", ".wWWtWWWWWWtWWw", "..wWtWWsgWWtWw",
    "..wWtWWcsWWtWw", "..wWgWWWWWWgWw", "..uttttttttttu", "..wWtWWWWWWtWw", "..wWtWWWWWWtWw", "...tttttttttt")
add("healer_legwear", "", "...vvvvvvvvvv", "...vWWWWWWWWv", "...vWWW..WWWv", "...vWWW..WWWv", "...vWWW..WWWv", "...vWWW..WWWv",
    "...tttt..tttt")
add("healer_shoes", "", "", "", "", "..vWWv...vWWv", "..vWWv...vWWv", "..vWWWv..vWWWv", "..sssss..sssss")

# ---------------------------------------------------------------- アーチャー（青緑の胴着と、外殻の軽い胸当て・目庇）
add("archer_cap", "", ".....uttttu", "....uTTTTTTu", "...uTTTTTTTTu", "..gssssssssssg", "..sccccccccccs", "...uTTTTTTTTu",
    "...uTTTTTTTTu..t", "....uttttttu..tT", "............tT", "...........tT")
add("archer_jerkin", "", ".sg..........gs", "sSSg.uttttu.gSSs", "sSSSguTTTTugSSSs", ".uTTsSSSSSSsTTu", "..uTsaaaaaasTu",
    "..uTsSSSSSSsTu", "..uTsaaaaaasTu", "..sssssggsssss", "..uTTTTTTTTTTu", "...uuuuuuuuuu")
add("archer_leggings", "", "...uuuuuuuuuu", "...uTTTu.uTTTu", "...uTTTu.uTTTu", "...sSgSs.sSgSs", "...uTTTu.uTTTu", "...uTTTu.uTTTu",
    "...uuuuu.uuuuu")
add("archer_boots", "", "", "", "", "...sSSs...sSSs", "..gggggg.gggggg", "...sSSs...sSSs", "...sSSSs..sSSSs", "...iiiii..iiiii")

# ---------------------------------------------------------------- ローグ（白と灰の装束と、断ちの刃片の面）
add("rogue_mask", "", ".....dddddd", "....deeeeeed", "...deeeeeeeeed", "...dwWvwWvwWvd", "...diiwWwwWiid", "...dvWwvWwvWwd",
    "...dwWvwWvwWvd", "...dwvWwvWwvWd", "....dvwWvwWd", ".....dddddd")
add("rogue_garb", "", ".eA..........Ae", "eAAe.dwwwwd.eAAe", "eAAAedWWWWdeAAAe", ".dettWWWWWWttedd", "..detWtWWtWted",
    "..deWWWttWWWed", "..deWWtWWtWWed", "..iiiiiiCiiiii", "..deWWWWWWWWed", "...dddddddddd")
add("rogue_leggings", "", "...dddddddddd", "...deeed.deeed", "...deeed.deeed", "...dWwWd.dWwWd", "...dwWwd.dwWwd", "...deeed.deeed",
    "...ddddd.ddddd")
add("rogue_tabi", "", "", "", "", "..deed...deed", "..deed...deed", "..deeed..deeed", "..sssss..sssss")

# ---------------------------------------------------------------- モンク（青緑の道着と、結晶の数珠・環の金の額環）
add("monk_headband", "", "", "", "", "..ogggggggggggo", ".ogGgggCggggGgo.", "..ogggggggggggo", ".............tu", "............tu",
    "...........tu")
add("monk_gi", "", ".gT..........Tg", "gTTT.uTTTTu.TTTg", "uTTTcuaTTaTuTTTu", ".uTTTcaTTaTTTTu", "..uTTacTTaTTTu",
    "..uTTaTcgCaTTu", "..aaaaaaacaaaa", "..uTTaTTTTcaTu", "..uTTaTTTTTcTu", "...uuuuuuuuuuu")
add("monk_hakama", "", "...aaaaaaaaaa", "...asssssssssa", "...asSs..sSsa", "...asSs..sSsa", "...asSs..sSsa", "...asSs..sSsa",
    "...gggg..gggg")
add("monk_sandals", "", "", "", "", "", "..uTu....uTu", "..uttu...uttu", "..sssss..sssss")


# ---------------------------------------------------------------- 武器（形を式で決める）

def sword(px, py):
    """導管剣：左下の柄から右上の切っ先へ。外殻の黒い刃（まん中に結晶の導管と、光の脈）。鍔は結節の端子と、まん中の青い心臓"""
    a, b = (6.2, 9.8), (14.2, 1.8)
    t, v, L = along(px, py, a, b)
    if 0.06 <= t <= 1.0:
        half = 1.45 if t < 0.82 else 1.45 * (1.0 - t) / 0.18
        if abs(v) <= half:
            if t > 0.82:
                return "S"
            if abs(v) < 0.45 and t > 0.12:
                return "H" if int(t * 14) % 3 == 0 else "c"
            return "S" if v < 0 else "s"
    t2, v2, _ = along(px, py, (3.4, 7.0), (9.0, 12.6))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.7:
        if 0.42 < t2 < 0.58:
            return "P"
        return "g" if t2 < 0.12 or t2 > 0.88 else "a"
    t3, v3, _ = along(px, py, a, (2.6, 13.4))
    if 0.15 <= t3 <= 1.0 and abs(v3) < 0.6:
        return "t" if t3 < 0.82 else "g"
    return None


def greatsword(px, py):
    """四門大剣：幅の広い外殻の刃（環の金の縁と、四色の小さな門）。切っ先の上に、白の多面体"""
    a, b = (5.0, 11.0), (13.0, 3.0)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 2.1 if t < 0.84 else 2.1 * (1.0 - t) / 0.16
        if abs(v) <= half:
            if abs(v) > half - 0.6:
                return "g" if v > 0 else "G"
            for k, col in enumerate("RWBA"):
                if abs(t - (0.24 + 0.17 * k)) < 0.055 and abs(v) < 0.8:
                    return col
            return "S" if v < 0 else "s"
    if abs(px - 14.2) + abs(py - 1.5) < 1.3:
        return "W" if px < 14.2 else "w"
    t2, v2, _ = along(px, py, a, (2.0, 14.0))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.65:
        return "t" if t2 < 0.8 else "g"
    t3, v3, _ = along(px, py, (2.4, 8.4), (7.6, 13.6))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.85:
        return "s" if 0.25 < t3 < 0.75 else "g"
    return None


def grimoire(px, py):
    """循環書：外殻の表紙と環の金の角の書（頁に水色の循環路）。上に、脈打つ青い結晶の心臓と、のぼる光の脈"""
    if 2.0 <= px <= 13.0 and 9.0 <= py <= 15.0:
        if (px < 3.0 or px > 12.0) and (py < 10.0 or py > 14.0):
            return "g"
        if 7.0 <= px <= 8.0:
            return "o"
        if py > 14.0:
            return "s"
        if (int(px) in (4, 10) or int(py) == 11) and 3.0 <= px <= 12.0:
            return "h"
        return "C" if px < 7.0 else "c"
    d = abs(px - 7.5) + abs(py - 4.0)
    if d < 2.2:
        return "P" if d < 1.2 else "p"
    for (x0, y0) in ((3.4, 8.4), (11.6, 8.4)):
        t, v, _ = along(px, py, (x0, y0), (7.5, 5.4))
        if 0.0 <= t <= 0.85 and abs(v) < 0.45:
            return "H" if int(t * 6) % 2 == 0 else "h"
    for fx, fy in ((2.4, 3.0), (12.6, 3.0), (4.0, 0.8), (11.0, 0.8)):
        if abs(px - fx) + abs(py - fy) < 0.9:
            return "W"
    return None


def bell_staff(px, py):
    """結節杖：外殻の柄にらせんに巻く光の糸。柄の先の結節の枠（四隅の四色の端子）と、中の青い結晶・小さな金の鈴"""
    if 7.0 <= px <= 8.0 and 7.0 <= py <= 16.0:
        if int(py * 1.3) % 3 == 0:
            return "H"
        if py > 15.0:
            return "g"
        return "s"
    if 3.0 <= px <= 12.0 and 1.0 <= py <= 7.0:
        edge = px < 4.0 or px > 11.0 or py < 2.0 or py > 6.0
        if edge:
            corner = (px < 4.0 or px > 11.0) and (py < 2.0 or py > 6.0)
            if corner:
                return "R" if px < 4.0 and py < 2.0 else ("W" if py < 2.0 else ("B" if px > 11.0 else "A"))
            return "a" if (px < 4.0 or px > 11.0) else "g"
        if abs(px - 7.5) + abs(py - 3.6) < 1.6:
            return "P" if abs(px - 7.5) + abs(py - 3.6) < 0.8 else "p"
        if abs(px - 7.5) < 0.9 and 5.0 <= py <= 6.0:
            return "g"
    return None


def bow(px, py):
    """外殻弓：弦は右の光の糸。腕は外殻の板を重ねた弧と、ふちの光の脈。腕の先に青い結晶"""
    cx, cy = 15.5, 8.0
    r = math.hypot(px - cx, py - cy)
    ang = math.degrees(math.atan2(py - cy, cx - px))
    if 6.5 <= r <= 8.0 and -58 <= ang <= 58:
        if abs(ang) < 9:
            return "t"
        if r > 7.55:
            return "h" if int(abs(ang) / 7) % 2 == 0 else "g"
        seg = int(abs(ang) / 16)
        return ("S" if seg % 2 == 0 else "s") if ang < 0 else ("s" if seg % 2 == 0 else "a")
    for fx, fy in ((11.6, 1.6), (11.6, 14.4)):
        if math.hypot(px - fx, py - fy) < 0.85:
            return "P"
    if 11.6 <= px <= 12.4 and 2.4 <= py <= 13.6:
        return "h"
    if abs(px - 7.9) < 0.5 and abs(py - 7.6) < 0.5:
        return "p"
    return None


def daggers(px, py):
    """断ち刃：左下の柄から右上へ、少しずつ離れてならぶ白の多面片（ひし形）と、まん中を通る光の糸。交わる刃片の鍔"""
    a, b = (5.2, 10.8), (13.8, 2.2)
    t, v, L = along(px, py, a, b)
    for k, (tc, size) in enumerate(((0.28, 1.35), (0.5, 1.3), (0.72, 1.2), (0.92, 0.75))):
        d = abs((t - tc) * L) + abs(v)
        if d < size:
            return "W" if v < 0 else ("w" if d < size - 0.35 else "v")
    if 0.18 <= t <= 0.98 and abs(v) < 0.35:
        return "H"
    t2, v2, _ = along(px, py, (2.6, 9.6), (6.6, 13.6))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.5:
        return "w"
    t4, v4, _ = along(px, py, (3.2, 13.2), (7.2, 9.2))
    if 0.0 <= t4 <= 1.0 and abs(v4) < 0.5:
        return "v"
    if math.hypot(px - 5.2, py - 10.8) < 0.8:
        return "P"
    t3, v3, _ = along(px, py, a, (2.4, 13.6))
    if 0.25 <= t3 <= 1.0 and abs(v3) < 0.6:
        return "t" if t3 < 0.85 else "W"
    return None


for _name, _fn in (("sword", sword), ("greatsword", greatsword), ("staff", grimoire), ("bell_staff", bell_staff), ("bow", bow),
                   ("daggers", daggers)):
    add(_name, *art(_fn))
# 脈拳：外殻の拳（上に環の金の拳の板）・手の甲の結節の台と青い結晶・四本の光の導管・青緑の手首
add("gauntlets", "", "....ggggggggg", "...gGGgGGgGGg", "...gogogogogo", "..asHsHsHsHsa", "..asHsHsHsHsa", "..assaPPPassaa",
    "..assaPpPassSa", "..assaPPPassSa", "..asssssssssSa", "...asssssssaSSa", "...tuuuuuuuut", "..gogHgogogHgo", "...tuTuuuTut")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_lightvein"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "lightvein_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
