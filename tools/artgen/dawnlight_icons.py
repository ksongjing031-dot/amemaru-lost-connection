"""暁光シリーズ（20階の工房の装備）と、20階の記念品「零の残光」の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。
12月7日【補完】。

防具24（6職業 × 頭・胴・脚・足）は文字の並びで描き、武器7と記念品は、形を式で決めて文字の並びにする（ななめの刃・弓の弧・輪を、
きれいに描くため）。白殻・白糸・零の面・虚空の藍・暁の金・暁のばら色のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/dawnlight.md・docs/gear/rare_f20.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 白殻（明るい・中・暗い）
    "S": "#F0EBE3", "s": "#CFC7BC", "a": "#9C938A",
    # 暁の金（明るい・中・暗い・いちばん暗い）
    "G": "#F8D898", "g": "#D6963E", "o": "#9C5A1E", "O": "#5A2E10",
    # 虚空の藍（明るい・中・暗い）
    "V": "#4F4F8C", "v": "#2B2B5A", "u": "#151534",
    # 暁のばら色（明るい・中・暗い）
    "R": "#E0A0A4", "r": "#B65C6A", "q": "#803444",
    # 白糸（明るい・中・影）
    "W": "#FDFDFF", "w": "#D7D9E1", "x": "#B0B2C0",
    # 零の面（明るい・中・影）
    "M": "#F8F7FB", "m": "#CCC9DA", "n": "#A29EB6",
    # 暗い所（目・すき間）
    "i": "#08080F", "j": "#1D1D2D",
    # 光：中枢の光粒（明るい・中）・残光（明るい・中）・暁のばら色（明るい・中）
    "C": "#FFE6BA", "c": "#F8B65E", "A": "#F1EFFA", "e": "#CCC7E8", "D": "#FDD6D2", "d": "#F2949A",
}

KIT = IconKit(PAL)
P = "dawnlight_"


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


# ---------------------------------------------------------------- ナイト（白殻の鱗の重鎧・白殻の扇・十二の点の紋・暁の金）
add("knight_helm", "", "......sSs", ".....sSSSs", "....aSSSSSSa", "...aSSsSSsSSa", "...aSSSSSSSSa", "...gggggggggg",
    "...aiiiiiiiia", "...asSSSSSSsa", "...asSSSSSSsa", "...gsSSSSSSsg", "....gssssssg", ".....aaaaaa")
add("knight_cuirass", "", ".sg..........gs", "sSSg.gggggg.gSSs", "sSSSgSSSSSSgSSSs", ".sSSSSgvvgSSSSs", "..aSSSvgCvSSSa",
    "..aSSSvCgvSSSa", "..sSSSgvvgSSSs", "..aaaaaaaaaaaa", "..sSSSSSSSSSSs", "..oggggggggggo", "..uvVuuuuuVvuu", "...gvvvvvvvvg",
    "....gggggggg")
add("knight_greaves", "", "...gssssssssg", "...sSSs..sSSs", "...aaaa..aaaa", "...sSSs..sSSs", "...sggs..sggs", "...sSSs..sSSs",
    "...aaaa..aaaa", "...sSSs..sSSs", "...gssg..gssg")
add("knight_sabatons", "", "", "", "", "..sSSs...sSSs", "..sSSs...sSSs", "..gggg...gggg", "..sSSSg..sSSSg", "..sSSSSg.sSSSSg",
    "..iiiiiiiiiiiii")

# ---------------------------------------------------------------- ウィザード（虚空の藍の帽子と衣・白殻の三日月・白糸の結び目）
add("wizard_hat", "", "..........S", ".........Ss", "......vvvS", ".....vVVvv", "....vVVVVv", "...vVVGVVVv", "...vVVVVVVv",
    "...ggggggggg", "...gogogogog", "...uuuuuuuuu")
add("wizard_robe", "", ".uv..........vu", "uvVv.SSSSSS.vVvu", "uVVVvsggggsvVVVu", ".uVVVVVWWVVVVVu", "..uVVVwWWwVVVu",
    "..uVGVVwwVVVVu", "..uVVVwVVwVVVu", "..oggggggggggo", "..uVVwVVVVwVVu", "..uVVVVVVGVVVu", "...uuuuuuuuuu")
add("wizard_legwear", "", "...uuuuuuuuuu", "...uVVVVVVVVu", "...uVVV..VVVu", "...uVVV..VVVu", "...uVVV..VVVu", "...uwVw..wVwu",
    "...uuuu..uuuu")
add("wizard_shoes", "", "", "", "", "..uVVu...uVVu", "..uVVu...uVVu", "..uVVg...uVVg", "..uVVVu..uVVVu", "..uuuuu..uuuuu")

# ---------------------------------------------------------------- ヒーラー（白糸の白い被りと衣・額の小さな日輪・暁のばら色の帯）
add("healer_hood", "", "", ".....xwwwwx", "....xwWgWWwx", "...xwWgGgWWwx", "...xwWWgWWWwx", "...xrrrrrrrrx", "...xWiiiiiiWx",
    "...xWiiiiiiWx", "...xWiiiiiiWx", "...xxWiiiiWxx", "....xwwwwwwx")
add("healer_robe", "", ".wW..........Ww", "wWWW.wWWWWw.WWWw", "wWWWwWWWWWWwWWWw", ".wWWrWWWWWWrWWw", "..wWrWWWWWWrWw",
    "..wWrWWWWWWrWw", "..wWgWWWWWWgWw", "..qrrrrrrrrrrq", "..wWwWWrrWWwWw", "..wWwWWWWWWwWw", "...rrrrrrrrrr")
add("healer_legwear", "", "...xxxxxxxxxx", "...xWWWWWWWWx", "...xWWW..WWWx", "...xWWW..WWWx", "...xWWW..WWWx", "...xWWW..WWWx",
    "...rrrr..rrrr")
add("healer_shoes", "", "", "", "", "..xWWx...xWWx", "..xWWx...xWWx", "..xWWWx..xWWWx", "..sssss..sssss")

# ---------------------------------------------------------------- アーチャー（暁のばら色の頭巾と白糸の房・藍の胴着と片肩の白殻）
add("archer_cap", "", ".....qrrrrq", "....qRRRRRRq", "...qRRRRRRRRq", "...gggggggggg", "...qRRRRRRRRq", "...qRrRRRRrRq",
    "...qRRRRRRRRq.w", "....qrrrrrrq.wW", "............wW", "...........wW")
add("archer_jerkin", "", ".aS..........vu", "aSSS.uvvvvu.vVvu", "aSSSSuRRRRuvVVVu", ".sSSvRRRRRRvVVu", "..vVvRRRRRRvVu",
    "..vVvRrRRrRvVu", "..vVvRRRRRRvVu", "..oggggggggggo", "..vVVVVVVVVVVv", "...uuuuuuuuuu")
add("archer_leggings", "", "...uuuuuuuuuu", "...uVVVu.uVVVu", "...uVVVu.uVVVu", "...sSSSs.sSSSs", "...uVVVu.uVVVu",
    "...uVVVu.uVVVu", "...uuuuu.uuuuu")
add("archer_boots", "", "", "", "", "...rRRr...rRRr", "..wwwwww.wwwwww", "...rRRr...rRRr", "...rRRRr..rRRRr", "...iiiii..iiiii")

# ---------------------------------------------------------------- ローグ（藍の頭巾と零の面・十字に結んだ白糸・暁のばら色の帯）
add("rogue_mask", "", ".....uuuuuu", "....uvvvvvvu", "...uvvvvvvvvu", "...uMMMMMMMMu", "...uMMMmMMMMu", "...uMiiiiiiMu",
    "...uMMMmMMMMu", "...uMMMMMMMMu", "....umMMMMmu", ".....uuuuuu")
add("rogue_garb", "", ".uv..........vu", "uvVv.vvvvvv.vVvu", "uVVwVVVVVVVVwVVu", ".uVVwVVVVVVwVVu", "..uVVwVVVVwVVu",
    "..uVVVwWWwVVVu", "..uVVwVVVVwVVu", "..qrrrrrrrrrrq", "..uVwVVVVVVwVu", "...uuuuuuuuuu")
add("rogue_leggings", "", "...uuuuuuuuuu", "...uvvvu.uvvvu", "...uvvvu.uvvvu", "...uSsSu.uSsSu", "...usSsu.usSsu",
    "...uvvvu.uvvvu", "...uuuuu.uuuuu")
add("rogue_tabi", "", "", "", "", "..uvvu...uvvu", "..wwww...wwww", "..uvvvu..uvvvu", "..iiiii..iiiii")

# ---------------------------------------------------------------- モンク（白糸の鉢巻・暁のばら色の道着と金の数珠・藍の袴）
add("monk_headband", "", "", "", "", "..xwwwwwwwwwwwx", ".xwWwwwwGwwwwWwx", "..xwwwwwwwwwwwx", ".............wx", "............wx",
    "...........wx")
add("monk_gi", "", ".sR..........Rs", "sRRR.qRRRRq.RRRs", "qRRRgqvRRvRqRRRq", ".qRRRgvRRvRRRRq", "..qRRvgRRvRRRq",
    "..qRRvRgsSvRRq", "..vvvvvvvgvvvv", "..qRRvRRRRgvRq", "..qRRvRRRRRgRq", "...qqqqqqqqqqq")
add("monk_hakama", "", "...uuuuuuuuuu", "...uvvvvvvvvvu", "...uvVv..vVvu", "...uvVv..vVvu", "...uvVv..vVvu", "...uvVv..vVvu",
    "...gggg..gggg")
add("monk_sandals", "", "", "", "", "", "..wWw....wWw", "..wxxw...wxxw", "..sssss..sssss")


# ---------------------------------------------------------------- 武器（形を式で決める）

def sword(px, py):
    """灯台剣：左下の柄から右上の切っ先へ。白殻の刃（根もとに暁の金の二本の帯）。鍔は灯台の灯室（金の枠と琥珀の灯）と、
    左右へ掃く白い光の筋。柄頭は白糸"""
    a, b = (6.4, 9.6), (14.2, 1.8)
    t, v, L = along(px, py, a, b)
    if 0.06 <= t <= 1.0:
        half = 1.35 if t < 0.84 else 1.35 * (1.0 - t) / 0.16
        if abs(v) <= half:
            if t > 0.84:
                return "S"
            if 0.16 < t < 0.21 or 0.26 < t < 0.31:
                return "g"
            return "S" if v < 0 else "s"
    lx, ly = 5.3, 10.7
    if abs(px - lx) < 1.6 and abs(py - ly) < 1.6:
        if abs(px - lx) < 0.7 and abs(py - ly) < 0.7:
            return "C"
        return "g" if (abs(px - lx) > 1.0 or abs(py - ly) > 1.0) else "c"
    t2, v2, _ = along(px, py, (lx - 3.4, ly - 3.4), (lx + 3.4, ly + 3.4))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.42 and not (0.3 < t2 < 0.7):
        return "A"
    t3, v3, _ = along(px, py, (4.2, 11.8), (1.6, 14.4))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.6:
        return "v" if t3 < 0.78 else "W"
    return None


def greatsword(px, py):
    """十二灯大剣：幅の広い白殻の刃（暁の金の縁）と、根もとの藍の円盤の輪にならぶ灯（琥珀）・まん中の光粒。先は長くすぼまる
    切っ先（12月10日）"""
    a, b = (5.0, 11.0), (14.3, 1.7)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 2.3 if t < 0.66 else 2.3 * (1.0 - t) / 0.34
        if abs(v) <= half:
            dc = (t - 0.3) * L
            r = math.hypot(dc, v)
            if r < 2.05:
                if r < 0.7:
                    return "C"
                ang = (math.degrees(math.atan2(v, dc)) + 360.0) % 360.0
                if r > 1.2 and int((ang + 22.5) / 45) % 2 == 0:
                    return "c"
                return "v"
            if abs(v) > half - 0.45:
                return "g" if v > 0 else "o"
            return "S" if v < 0.3 else "s"
    t3, v3, _ = along(px, py, (2.4, 8.4), (7.6, 13.6))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.85:
        return "s" if 0.25 < t3 < 0.75 else "g"
    t2, v2, _ = along(px, py, a, (2.0, 14.0))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.65:
        return "v" if t2 < 0.8 else "g"
    return None


def grimoire(px, py):
    """結び書：白殻の表紙と暁の金の角の書（頁に琥珀の点の輪）。上に、白糸の輪と、まん中の光粒・垂れる二本の端"""
    if 2.0 <= px <= 13.0 and 9.0 <= py <= 15.0:
        if (px < 3.0 or px > 12.0) and (py < 10.0 or py > 14.0):
            return "g"
        if 7.0 <= px <= 8.0:
            return "o"
        if py > 14.0:
            return "s"
        for k in range(12):
            ang = math.radians(30 * k)
            if math.hypot(px - (7.5 + math.cos(ang) * 3.6), py - (11.9 + math.sin(ang) * 1.7)) < 0.5:
                return "c"
        return "W" if px < 7.0 else "w"
    r = math.hypot(px - 7.5, py - 4.4)
    if r < 0.95:
        return "C"
    if 2.3 < r < 3.25:
        ang = (math.degrees(math.atan2(py - 4.4, px - 7.5)) + 360.0) % 360.0
        return "W" if int(ang / 40) % 2 == 0 else "w"
    for x0, s in ((6.4, -1), (8.6, 1)):
        if 7.5 <= py <= 8.9 and abs(px - (x0 + s * (py - 7.5) * 0.3)) < 0.45:
            return "x"
    return None


def bell_staff(px, py):
    """日の出杖：白殻の柄（暁の金の節）。先に暁の金の地平の弧と、弧のうしろから昇る日（琥珀）・ひらく暁の光の筋・小さな鈴"""
    if abs(px - 7.5) < 0.9 and 8.0 <= py <= 9.4:
        return "g" if py < 9.0 else "o"
    if 7.0 <= px <= 8.0 and 9.4 <= py <= 16.0:
        if int(py) in (11, 13) or py > 15.0:
            return "g"
        return "s" if int(py) % 2 else "S"
    dx, dy = (px - 7.5) / 4.8, (py - 5.4) / 3.0
    rr = math.hypot(dx, dy)
    if py >= 5.2 and 0.78 <= rr <= 1.08:
        return "g" if px < 7.5 else "o"
    d = math.hypot(px - 7.5, py - 4.6)
    if d < 1.7:
        return "C" if d < 0.95 else "c"
    for ang in (-60, -30, 0, 30, 60):
        a = math.radians(ang - 90)
        t, v, _ = along(px, py, (7.5 + math.cos(a) * 2.3, 4.6 + math.sin(a) * 2.3),
                        (7.5 + math.cos(a) * 3.9, 4.6 + math.sin(a) * 3.9))
        if 0.0 <= t <= 1.0 and abs(v) < 0.42:
            return "D" if t < 0.6 else "d"
    return None


def bow(px, py):
    """弧弓：弦は右の白糸。腕は白殻の細い弧と、内がわの暁の光の粒。腕の先に暁の金の結び目と、白糸の房"""
    cx, cy = 15.5, 8.0
    r = math.hypot(px - cx, py - cy)
    ang = math.degrees(math.atan2(py - cy, cx - px))
    if 6.6 <= r <= 7.9 and -58 <= ang <= 58:
        if abs(ang) < 9:
            return "v"
        if r < 7.05 and int(abs(ang) / 9) % 2 == 1:
            return "d"
        seg = int(abs(ang) / 18)
        return ("S" if seg % 2 == 0 else "s") if ang < 0 else ("s" if seg % 2 == 0 else "a")
    for fx, fy, sy in ((11.6, 1.7, -1), (11.6, 14.3, 1)):
        if math.hypot(px - fx, py - fy) < 0.8:
            return "g"
        for k, (ox, oy) in enumerate(((-0.9, 0.9), (-1.6, 1.4))):
            if math.hypot(px - (fx + ox), py - (fy + sy * oy)) < 0.5:
                return "W" if k == 0 else "w"
    if 11.6 <= px <= 12.4 and 2.4 <= py <= 13.6:
        return "w"
    if abs(px - 7.9) < 0.5 and abs(py - 7.6) < 0.5:
        return "c"
    return None


def daggers(px, py):
    """面刃：左下の柄から右上へ、細い白殻の刃（らせんの白糸の筋）。鍔は零の面（白い丸い面と、ひとすじの目・目の奥の琥珀）と、
    暁の金の細い枠"""
    a, b = (6.7, 9.3), (14.2, 1.8)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 0.9 if t < 0.84 else 0.9 * (1.0 - t) / 0.16
        if abs(v) <= half:
            if t < 0.84 and int(t * L * 1.3 + v) % 3 == 0:
                return "w"
            return "S" if v < 0 else "s"
    mx, my = 5.2, 10.8
    r = math.hypot(px - mx, py - my)
    if r < 2.05:
        if abs(py - my) < 0.45 and abs(px - mx) < 1.4:
            return "c" if abs(px - mx) < 0.6 else "i"
        return "M" if (px - mx) + (py - my) < 0.0 else "m"
    if r < 2.6:
        return "g"
    t3, v3, _ = along(px, py, (3.6, 12.4), (1.8, 14.2))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.6:
        return "v" if t3 < 0.7 else "W"
    return None


for _name, _fn in (("sword", sword), ("greatsword", greatsword), ("staff", grimoire), ("bell_staff", bell_staff), ("bow", bow),
                   ("daggers", daggers)):
    add(_name, *art(_fn))
# 結び拳：白殻の拳（上に暁の金の拳の板）・手の甲の白糸の大きな結び目と琥珀の光粒・垂れる二本の端・暁のばら色の手首と白糸の巻き
add("gauntlets", "", "....ggggggggg", "...gGGgGGgGGg", "...gogogogogo", "..aSSSSSSSSSSa", "..aSSwWSSWwSSa", "..aSSSwWCWwSSa",
    "..aSSwWSSWwSSa", "..aSSSSwSwSSSa", "..asssswswsssa", "...qrrrrrrrrrq", "..xwxwxwxwxwxw", "...qrRrrrrRrq")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]


def afterglow(px, py):
    """零の残光：かたむいた残光の輪（白とうすむらさき）と、輪の上の十二の光粒（琥珀）"""
    cx, cy, rx, ry = 7.5, 7.6, 6.1, 4.6
    for k in range(12):
        a = math.radians(30 * k)
        if math.hypot(px - (cx + math.cos(a) * rx), py - (cy + math.sin(a) * ry)) < 0.72:
            return "C" if k % 3 == 0 else "c"
    r = math.hypot((px - cx) / rx, (py - cy) / ry)
    if 0.86 <= r <= 1.13:
        return "A" if py < cy else "e"
    return None


add("zero_afterglow", *art(afterglow), prefix="")
KEEPSAKE_NAMES = ["zero_afterglow"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n not in KEEPSAKE_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_dawnlight"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "dawnlight_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES), len(KEEPSAKE_NAMES))
