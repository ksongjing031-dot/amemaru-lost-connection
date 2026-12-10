"""天輝シリーズ（16階の工房の装備）と、16階のボスのレア「双翼の外套」の持ち物の絵（16×16。続けて enhance_icons.py が32×32に
する）。12月6日【補完】。

防具24（6職業 × 頭・胴・脚・足）は文字の並びで描き、武器7とレアの外套は、形を式で決めて文字の並びにする（ななめの刃・弓の弧・
三日月の刃を、きれいに描くため）。白金の板・金の縁・空色の布・雲の白・白い羽根・光の糸のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/skyglow.md・docs/gear/rare_f16.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 白金（明るい・中・影・暗い）
    "W": "#FCFBF7", "w": "#E2DFD4", "v": "#ADA99C", "u": "#6F6C62",
    # 金（明るい・中・暗い）
    "G": "#FBE6B0", "g": "#DDB052", "o": "#A07224",
    # 空色の布（明るい・中・暗い）
    "S": "#A0C2E8", "s": "#5A8CC4", "d": "#294C78",
    # 雲の白（明るい・影・暗い影）
    "C": "#FAFCFE", "c": "#D0DAE4", "e": "#A4B2C4",
    # 白い羽根・灰の羽根
    "F": "#F4F6F8", "f": "#B6BDC8", "R": "#A2A9B4", "r": "#6E7684",
    # 光の糸（光る）・光る白金
    "L": "#FFF6D8", "l": "#F0D890", "y": "#FFF8E6",
    # 風切りの芯（淡い青緑のガラス）
    "T": "#C8E9EE", "t": "#74AEBC",
    # 夕暮れの空の色（ローグ）
    "N": "#5A4A78", "n": "#3A3050", "m": "#241C36",
    # 暗い所（目・すき間）
    "k": "#2E3546",
}

KIT = IconKit(PAL)
P = "skyglow_"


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


# ---------------------------------------------------------------- ナイト（白金の板と金の縁の重鎧）
add("knight_helm", "", ".......gG", "......wWWw", ".F...wWWWWw...F", ".Ff.vWWWWWWv.fF", ".fFfWWWWWWWWfFf", "..ffWkkkkkkWff",
    "....WwWWWWwW", "....vWWWWWWv", "....vgWWWWgv", ".....vwggwv", "......vvvv")
add("knight_cuirass", "", ".vw..........wv", "vWWw.wwwwww.wWWv", "vWWWwWWWWWWwWWWv", ".vWWWWWggWWWWWv", "..wWWWgyygWWWw",
    "..wWWWgyygWWWw", "..wWWWWggWWWWw", "..vWWWWWWWWWWv", "..oggggggggggo", "..vWWWWWWWWWWv", "...vWWWWWWWWv", "....vvvvvvvv")
add("knight_greaves", "", "...uvvvvvvvvu", "...vWWw..wWWv", "...vWWw..wWWv", "...vgGw..wGgv", "...vWWw..wWWv", "...vWWw..wWWv",
    "...vWWw..wWWv", "...uvvu..uvvu")
add("knight_sabatons", "", "", "", "", "..vWWv...vWWv", "..vWWv...vWWv", "..vWWv...vWWv", "..vWWWg..vWWWg", "..vWWWWg.vWWWWg",
    "..ooooooooooooo")

# ---------------------------------------------------------------- ウィザード（空色の雲衣と、ちぎれ雲）
add("wizard_hat", "", ".......sS", "......dsSs", "......dssS", ".....dssssS", "....CcdssssCc", "...cCCcdddcCCc",
    ".ddsssssssssssd", "dsssSSSSSSSSsssd", ".dddddddddddddd")
add("wizard_robe", "", ".ds..........sd", "dsSs.dssssd.sSsd", "dssSssSSSSssSssd", ".dssssSgGsssssd", "..dsssgyygsssd",
    "..dssssggssssd", "..dssssssssssd", "..dssssssssssd", "..CcCCcCCcCCcC", "..ceccecceccec", "...eeeeeeeeee")
add("wizard_legwear", "", "...dddddddddd", "...dssssssssd", "...dsss..sssd", "...dsss..sssd", "...dsss..sssd", "...dsss..sssd",
    "...CcCc..cCcC", "...eeee..eeee")
add("wizard_shoes", "", "", "", "", "..dssd...dssd", "..dssd...dssd", "..dssg...dssg", "..dsssd..dsssd", "..ddddd..ddddd")

# ---------------------------------------------------------------- ヒーラー（光の糸の白い法衣と、金の光輪）
add("healer_hood", "", ".....cCCCCc", "....cCCCCCCc", "...cCCCggCCCc", "...cCCgCCgCCc", "...cgggggggggc", "...cCkkkkkkCc",
    "...cCkkkkkkCc", "...cCkkkkkkCc", "...ccCkkkkCcc", "....eccccccce")
add("healer_robe", "", ".FF..........FF", "FfCC.cCCCCc.CCfF", "fCCCcCCCCCCcCCCf", ".cCCCCCggCCCCCc", "..cCCCgyygCCCc",
    "..cCCCCggCCCCc", "..cCCCCCCCCCCc", "..cCCCCCCCCCCc", "..gggggggggggg", "..cCCCCCCCCCCc", "...eeeeeeeeee")
add("healer_legwear", "", "...cccccccccc", "...cCCCCCCCCc", "...cCCC..CCCc", "...cCCC..CCCc", "...cCCC..CCCc", "...cCCC..CCCc",
    "...gggg..gggg")
add("healer_shoes", "", "", "", "", "..cCCc...cCCc", "..cCCc...cCCc", "..cCCCc..cCCCc", "..eeeee..eeeee")

# ---------------------------------------------------------------- アーチャー（空色の胴着と、白銀羽の肩掛け）
add("archer_cap", "", "..........FF", ".........FfF", "....FF..FfF", "...FfF.FfF", "....dsssssd", "...dssSSSssd", "..dssSSSSSssd",
    "..dsssssssssd", ".ddddddddddddd", "dssssssssssssd")
add("archer_jerkin", "", ".FF..........FF", "FFfF.dssssd.FfFF", "FfFFdsSSSSsdFFfF", ".fFdssSSSSssdFf", "..dsssssGgsssd",
    "..dsssssgssssd", "..dssssssssssd", "..oooooooooooo", "..dssssssssssd", "...dddddddddd")
add("archer_leggings", "", "...dddddddddd", "...dsssd.dsssd", "...dsssd.dsssd", "...dWWWd.dWWWd", "...dsssd.dsssd", "...dsssd.dsssd",
    "...ddddd.ddddd")
add("archer_boots", "", "", "", "..F......F", "..Fdssd..Fdssd", "...dssd...dssd", "...dssd...dssd", "...dsssd..dsssd",
    "...ddddd..ddddd")

# ---------------------------------------------------------------- ローグ（夕暮れの空の色の装束と、白金の面）
add("rogue_mask", "", ".....nnnnnn", "....nNNNNNNn", "...nNNNNNNNNn", "...nNkkkkkkNn", "...nNtkkkktNn", "...nWWWWWWWWn",
    "...nWwWWWWwWn", "...nvWWWWWWvn", "....vvwwwwvv", ".....vvvvvv")
add("rogue_garb", "", ".nn..........nn", "nNNn.nnnnnn.nNNn", "nNNNnNNNNNNnNNNn", ".nNNNNNNNNNNNNn", "..nNNNNNNNNNNn",
    "..nNNNNNNNNNNn", "..vWWWWTtWWWWv", "..nNNNNNNNNNNn", "..nNNNNNNNNNNn", "...mmmmmmmmmm")
add("rogue_leggings", "", "...nnnnnnnnnn", "...nNNNn.nNNNn", "...nNNNn.nNNNn", "...nWWWn.nWWWn", "...nWWWn.nWWWn", "...nNNNn.nNNNn",
    "...mmmmm.mmmmm")
add("rogue_tabi", "", "", "", "", "..nNNn...nNNn", "..nNNn...nNNn", "..nNNNn..nNNNn", "..ccccc..ccccc")

# ---------------------------------------------------------------- モンク（光の糸の白い道着と、金の日の円）
add("monk_headband", "", "", "", "", "..cCCCCggCCCCc", "..cCCCgyygCCCc", "..cCCCCggCCCCcCc", ".............Cc",
    "............Cc")
add("monk_gi", "", ".CC..........CC", "CcCC.cCCCCc.CCcC", "cCCCcCCsSCCcCCCc", ".cCCCCsCCsCCCCc", "..cCCsCCCCsCCc",
    "..cCCCCCCCCCCc", "..ssssssCcssss", "..cCCCCCCCCCCc", "..cCCCCCCCCCCc", "...eeeeeeeeee")
add("monk_hakama", "", "...dddddddddd", "...dssssssssd", "...dsss..sssd", "...dsss..sssd", "...dsss..sssd", "...dsss..sssd",
    "...CcCc..CcCc")
add("monk_sandals", "", "", "", "", "", "..vsv....vsv", "..vWWv...vWWv", "..uuuuu..uuuuu")


# ---------------------------------------------------------------- 武器（形を式で決める）

def sword(px, py):
    """橋剣：左下の柄から右上の切っ先へ。白金の板を、光の糸のつなぎ目（あたたかい光）で重ねた刃。鍔は金の横木と、両はしの
    二つの小さな台（白金。上に灯）"""
    a, b = (5.6, 10.4), (13.8, 2.2)
    t, v, L = along(px, py, a, b)
    if 0.06 <= t <= 1.0:
        half = 1.5 if t < 0.84 else 1.5 * (1.0 - t) / 0.16
        if abs(v) <= half:
            seg = (t - 0.06) * 4.6
            if seg - math.floor(seg) > 0.74 and t < 0.84:
                return "l"
            return "W" if v < -0.3 else ("w" if v < 0.7 else "v")
    t2, v2, _ = along(px, py, a, (2.4, 13.6))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.6:
        return "s" if t2 < 0.8 else "g"
    for ex, ey in ((3.5, 8.3), (7.7, 12.5)):
        if max(abs(px - ex), abs(py - ey)) <= 1.2:
            return "y" if (px - ex) + (py - ey) < -1.0 else ("W" if (px - ex) < 0.3 else "w")
    t3, v3, _ = along(px, py, (3.5, 8.3), (7.7, 12.5))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.55:
        return "g"
    return None


def greatsword(px, py):
    """門大剣：幅の広い白金の刃に、金の古代文字の点。鍔は門のアーチの形。先は、長く尖った門のアーチ（12月10日）"""
    a, b = (5.0, 11.0), (14.4, 1.6)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 2.0 if t < 0.64 else 2.0 * (1.0 - t) / 0.36
        if abs(v) <= half:
            if abs(v) < 0.6 and 0.15 < t < 0.6 and int(t * 10) % 2 == 1:
                return "g"
            if abs(v) > half - 0.7:
                return "v" if v > 0 else "W"
            return "W" if v < 0 else "w"
    t2, v2, _ = along(px, py, a, (2.0, 14.0))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.65:
        return "o" if t2 < 0.8 else "g"
    t3, v3, _ = along(px, py, (2.6, 8.6), (7.4, 13.4))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.8:
        return "g" if 0.3 < t3 < 0.7 else "o"
    return None


def grimoire(px, py):
    """雲海書：空色の表紙と金の角の書。上に、小さな雲と光の橋の弧"""
    if 2.0 <= px <= 13.0 and 8.0 <= py <= 15.0:
        if (px < 3.0 or px > 12.0) and (py < 9.0 or py > 14.0):
            return "g"
        if 7.0 <= px <= 8.0:
            return "d"
        if py > 14.0:
            return "C"
        return "S" if px < 7.0 else "s"
    # 雲（三つのふくらみ）
    for cx, cy, r in ((5.5, 5.5, 1.8), (8.0, 4.6, 2.2), (10.5, 5.6, 1.7)):
        if math.hypot(px - cx, py - cy) <= r:
            return "C" if py < cy else "c"
    # 光の橋の弧（雲の下から右へ）
    d = math.hypot(px - 8.0, py - 9.5)
    if 4.4 <= d <= 5.2 and py < 8.0 and px > 11.0:
        return "L"
    return None


def daggers(px, py):
    """羽刃：左下の柄から右上の先へ、白い羽根の形の刃（金の羽軸・ところどころ切れこむ羽枝のふち・細い先）。そばに舞う小さな羽根"""
    a, b = (5.0, 11.0), (14.2, 1.8)
    t, v, L = along(px, py, a, b)
    if 0.0 <= t <= 1.0:
        half = 2.4 * math.sin(math.pi * (0.14 + 0.86 * t))
        notch = abs(v) > half - 0.55 and int(t * 7) % 2 == 1
        if abs(v) <= half and not notch:
            if abs(v) < 0.4:
                return "g"
            return "F" if v < 0 else "f"
    t2, v2, _ = along(px, py, a, (2.2, 13.8))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.6:
        return "s" if t2 < 0.75 else "g"
    t3, v3, _ = along(px, py, (3.4, 9.4), (6.6, 12.6))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.55:
        return "g"
    for fx, fy in ((2.4, 4.4), (12.8, 12.0)):
        t4, v4, _ = along(px, py, (fx - 1.0, fy + 1.0), (fx + 1.0, fy - 1.0))
        if 0.0 <= t4 <= 1.0 and abs(v4) < 0.4 + 0.45 * math.sin(math.pi * t4):
            return "F"
    return None


def bow(px, py):
    """鯨弓：弦は右の光の糸。腕は雲鯨のひれ（弦の側が白金・背の側が空色）。腕の先に、二つに分かれた尾びれ。握りの左に、
    雲鯨の涙石と小さな雲"""
    cx, cy = 15.5, 8.0
    r = math.hypot(px - cx, py - cy)
    ang = math.degrees(math.atan2(py - cy, cx - px))
    if math.hypot(px - 6.4, py - 8.0) <= 0.85:
        return "T"
    for ccx, ccy, rr in ((4.8, 6.6, 1.1), (4.6, 9.4, 1.2)):
        if math.hypot(px - ccx, py - ccy) <= rr:
            return "C" if py < ccy else "c"
    if 6.5 <= r <= 8.0 and -60 <= ang <= 60:
        if abs(ang) < 8:
            return "g"
        return ("W" if ang < 0 else "w") if r < 7.2 else ("S" if ang < 0 else "s")
    for ty, sign in ((1.9, -1), (14.1, 1)):
        for side in (-1, 1):
            t, v, _ = along(px, py, (11.8, ty), (11.8 + side * 2.0, ty + sign * 1.6))
            if 0.0 <= t <= 1.0 and abs(v) < 0.6:
                return "W" if side < 0 else "w"
    if 11.6 <= px <= 12.4 and 2.0 <= py <= 14.0:
        return "L"
    return None


def mantle(px, py):
    """双翼の外套：背にたたんだ二枚の翼（左は白・右は灰）と、胸の金の留め具"""
    if 6.6 <= px <= 9.4 and 2.0 <= py <= 4.4:
        return "g" if not (7.4 <= px <= 8.6 and 2.6 <= py <= 3.8) else "y"
    for side, light, dark in ((-1, "F", "f"), (1, "R", "r")):
        x0 = 8.0 + side * 0.6
        for k in range(4):
            fx = x0 + side * (1.6 + k * 1.3)
            top = 3.0 + k * 0.4
            bottom = 9.0 + k * 1.6
            if abs(px - fx) <= 0.8 and top <= py <= bottom:
                return light if abs(px - fx) < 0.4 else dark
    if 6.0 <= px <= 10.0 and 4.4 <= py <= 12.0:
        return "s" if py < 11.0 else "d"
    return None


for _name, _fn in (("sword", sword), ("greatsword", greatsword), ("staff", grimoire), ("bow", bow), ("daggers", daggers)):
    add(_name, *art(_fn))
# 鍵鈴杖：三つ葉の鍵の頭（上の大きな輪の中に白い鈴と光る舌・左右の小さな輪・まん中の白金の要と光る古代文字）・白金の柄と
# 空色の握り・柄の下のはしの金の鍵の歯
add("bell_staff", "......gggg", ".....g.gg.g", ".....g.CC.g", ".....gCCCCg", ".....g.yy.g", "..gg..gggg..gg", ".g..g.vWWv.g..g",
    ".g..ggWyyWgg..g", "..gg..vWWv..gg", ".......wv", ".......ss", ".......ss", ".......wv", ".......wvggg", ".......wvg",
    ".......wvggg")
# 雲拳：白金の拳（上に指の節）・手の甲の金の日の円・親指・手首の雲のふくらみ
add("gauntlets", "", "....vwvwvwv", "...vWWWWWWWv", "...wWWWWWWWWv", "...WWWggWWWWv", "..vWWgyygWWWWv", "..vWWgyygWWvWv",
    "..vWWWggWWvWWv", "...vWWWWWWvWv", "...vWWWWWWWv", "..CCcCCCcCCCc", ".CCCCcCCCCcCCCc", ".cCCCCCCCCCCCc", "..ceeccccceec",
    "...eeeeeeeee")
add("twin_wing_mantle", *art(mantle), prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
RARE_NAMES = ["twin_wing_mantle"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n not in RARE_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_skyglow"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "skyglow_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
