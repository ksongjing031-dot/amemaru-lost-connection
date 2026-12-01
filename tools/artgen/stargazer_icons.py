"""星見シリーズ（15階の工房の装備）と、15階のボスのレア「断ち鋏の双剣」「結び直しの外套」の持ち物の絵（16×16。続けて
enhance_icons.py が32×32にする）。12月1日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7と、レアの2つ（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。黒い回路石・
青緑の回路の線と観測レンズ・無垢の多面体の白・夜空の色の布と星・結び直した白い糸の布のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/stargazer.md・docs/gear/rare_f15.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 黒い回路石（明るい・中・暗い）と、黒
    "K": "#4E5965", "j": "#2F3842", "k": "#1B2128", "x": "#0E1013",
    # 無垢の多面体の白
    "W": "#F8FAFB", "w": "#D2D8DE", "v": "#A0A8B1", "u": "#6C747E",
    # 回路の青緑（防具）と、光る青緑（武器）
    "C": "#47B4AA", "c": "#186760", "T": "#ACF2EA", "t": "#43C8B8",
    # 観測レンズ
    "B": "#43A3A4", "b": "#145256",
    # 夜空の色の布
    "N": "#38466E", "n": "#202A48", "m": "#10162A",
    # 結び直した白い糸の布
    "Z": "#ECEFF2", "z": "#C9CFD6", "q": "#98A0A9",
    # 灰色の布
    "G": "#626B73", "h": "#444B52", "g": "#2D3237",
    # 星の刺繍と、光る星
    "Y": "#F5EDD6", "y": "#C4B184", "O": "#FFFAEE",
    # 執行者の白い大鋏の鋼
    "S": "#E0E5EA", "s": "#939CA6",
}

KIT = IconKit(PAL)
E = "................"
P = "stargazer_"


def add(name, *rows, prefix=P):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(prefix + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト（白い多面体の板と、黒い回路石の重鎧）
add("knight_helm", E, ".......kCk......", ".....uwkCkwu....", "....uwWWkWWwu...", "...uwWWWWWWWwu..", "...vWWWWWWWWWv..",
    "...kkkbBBBbkkk..", "...vwWWWWWWWwv..", "...kwWWWWWWWwk..", "...kCvWWWWWvCk..", "...kk.vwWwv.kk..", "....kkkkkkkkk...")
add("knight_cuirass", E, "wWu........uWw..", "kwWvwWWWWWWwvWwk", ".kuvWWWWWWWWvuk.", "..k.WWkkkkWW.k..", "....WkYkCYkW....",
    "....WkCYkCkW....", "....WWkYkkWW....", "....kKkKkKkK....", "....wWWWWWWw....", "....CCCCCCCC....", ".....u....u.....")
add("knight_greaves", E, "...kkkkkkkkkk...", "...vWWv..vWWv...", "...WwWv..vWwW...", "...kCkk..kkCk...", "...kkCk..kCkk...",
    "...vWWv..vWWv...", "...WWWv..vWWW...", "...vWWv..vWWv...", "...uvvu..uvvu...")
add("knight_sabatons", E, E, E, "..kCCk..........", "..vWWv..kCCk....", "..WwWv..vWWv....", "..vWWv..WwWv....",
    "..wWWv..vWWv....", "..vWWWWvvWWv....", "..kkkkkvWWWWWv..", "........kkkkkk..")

# ---------------------------------------------------------------- ウィザード（夜空の色の観測衣と、観測レンズ）
add("wizard_hat", E, "......nNn.......", ".....nNNNn......", ".....nNYNn......", "....nNNNNNn.....", "....CCCCCCC.....",
    ".mnNNNNNNNNNnm..", "mnNNYNNNNNYNNnm.", ".mmmmmmmmmmmmm..", "....uwu.........", "....wBw.........", "....uwu.........")
add("wizard_robe", E, "nNm........mNn..", "mNnmZNNNNNNZmNnm", ".mnZzNNNCNNzZnm.", "..mZNNYNCNNNZm..", "...ZNNNNBNNYZ...",
    "...nNNNNCNNNn...", "...nkkkkkkkkn...", "...nNNYNNNNNn...", "...nNNNNNNYNn...", "...mNNNNNNNNm...", "....yYyYyYyY....")
add("wizard_legwear", E, "...kkkkkkkkkk...", "...nNNn..nNNn...", "...NnYn..nNnN...", "...nNNn..nYNn...", "...nNNn..nNNn...",
    "...NNNn..nNNN...", "...nYNn..nNNn...", "...yYyY..yYyY...", "...mmmm..mmmm...")
add("wizard_shoes", E, E, E, E, "..mNNm..........", "..mNNm..mNNm....", "..NmNm..mNNm....", "..mNNm..NmNm....",
    "..mNKNNmmNNm....", "..kkkkmNNKNNNm..", "........kkkkkk..")

# ---------------------------------------------------------------- ヒーラー（結び直した白い糸の法衣と、青緑の結び目）
add("healer_hood", E, E, ".....qzzzzq.....", "....qzZZZZzq....", "...qzZZZZZZzq...", "...zZZZZZZZZz...", "...zZzzCCzzZz...",
    "...zZhhhhhhZz...", "...zZhhhhhhZz...", "...zZZhhhhZZz...", "...qzZZZZZZzq...", "....qzzzzzzq....", ".....qqqqqq.....")
add("healer_robe", E, "zZq........qZz..", "qZzqzZZZZZZzqzZq", ".qzzCZZZZZZCzzq.", "..q.zZZZCZZz.q..", "....zZZZcZZz....",
    "....zZZZCZZz....", "....zZZZcZZz....", "....cCcCcCcC....", "....zZZZCZZz....", "....qzZZcZzq....", ".....q....q.....")
add("healer_legwear", E, "...qqqqqqqqqq...", "...zZZz..zZZz...", "...ZzZz..zZzZ...", "...zZZz..zZZz...", "...zZZz..zZZz...",
    "...ZZZz..zZZZ...", "...zZZz..zZZz...", "...CCCC..CCCC...", "...cccc..cccc...")
add("healer_shoes", E, E, E, E, "..qzzq..........", "..zZZz..qzzq....", "..ZzZz..zZZz....", "..zZZz..ZzZz....",
    "..zZCZZqzZZz....", "..hhhhzZZCZZZz..", "........hhhhhh..")

# ---------------------------------------------------------------- アーチャー（遠眼鏡の帽子と、灰色の胴着）
add("archer_cap", E, E, ".....ghhhhg.....", "....gGGGGGGg....", "...gkkGGGGkkg...", "...hkBkGGkBkh...", "...gkkGGGGkkg...",
    "...hGGGGGGGGh...", "..ghGGGGGGGGhg..", ".hGGGGGGGGGGGGh.", "..gggggggggggg..")
add("archer_jerkin", "...........YyY..", "gGh........wWv..", "hGhghGGGGGGhgwWv", ".hkhGGGGGGCGhkh.", "..g.GGGGGCGG.g..",
    "....hGGGCkGGh...", "....hGGCGGGGh...", "....hGCGGGGGh...", "....kkkkkkkkk...", "....hGGGGGGGh...", "....ghGGGGGhg...",
    ".....g....g.....")
add("archer_leggings", E, "...gggggggggg...", "...hGGh..hGGh...", "...GhGh..hGhG...", "...vWWv..vWWv...", "...uwwu..uwwu...",
    "...hGGh..hGGh...", "...GGGh..hGGG...", "...hGGh..hGGh...", "...ghhg..ghhg...")
add("archer_boots", E, E, E, "..hGGh..........", "..hGGh..hGGh....", "..GhGh..hGGh....", "..hGGh..GhGh....",
    "..hGGh..hGGh....", "..kKKKKhhGGh....", "..xxxxxkKKKKKh..", "........xxxxxx..")

# ---------------------------------------------------------------- ローグ（黒い頭巾と、顔の下半分の白い面）
add("rogue_mask", E, ".....xkkkkx.....", "....xkjjjjkx....", "...xkjjjjjjkx...", "...kjxxxxxxjk...", "...kxBbxxbBxk...",
    "...kjxxxxxxjk...", "...kvwWWWWwvk...", "...kwWWCWWWwk...", "...xvwWCWWwvx...", "....xuvwwvux....", ".....xxxxxx.....")
add("rogue_garb", E, "xjk........kjx..", "kjkxkCCCCCCkxkjk", ".kwkjjjjjjjjkwk.", "..xGGjjjjjjGGx..", "....kGGjjGGk....",
    "....kjvZZvjk....", "....kGGjjGGk....", "....CCCCCCCC....", "....kjjjjjjk....", "....xkjjjjkx....", ".....x....x.....")
add("rogue_leggings", E, "...xxxxxxxxxx...", "...kjjk..kjjk...", "...jkjk..kjkj...", "...vWWv..vWWv...", "...uwwu..uwwu...",
    "...kjjk..kjjk...", "...jjjk..kjjj...", "...kjjk..kjjk...", "...xkkx..xkkx...")
add("rogue_tabi", E, E, E, E, "..kjjk..........", "..kjjk..kjjk....", "..jkjk..kjjk....", "..kjjk..jkjk....",
    "..kjxjjkkjjk....", "..KKKKKKkjjxjjjk", "........KKKKKK..")

# ---------------------------------------------------------------- モンク（白い道着と、夜空の色の袴）
add("monk_headband", E, E, E, E, E, "...qzzkkkkzzq...", "..qzZZkBBkZZzq..", "..qzZZkkkkZZzq..", "...qzzzzzzzzq...",
    "..........zq....", "..........qz....", "...........C....")
add("monk_gi", E, "zZq........qZz..", "qZzqzZZZZZZzqzZq", ".CzznZZZZYZnzzC.", "..q.znZZZZnz.q..", "....zZnZZYZz....",
    "....zZZnnZZz....", "....zZZZnZZz....", "....kCkCkCkk....", "....zZZZZZZz....", "....qzZZZZzq....", ".....q....q.....")
add("monk_hakama", E, "...mmmmmmmmmm...", "...nNNNNNNNNn...", "...NnNnYNnNnN...", "...nNnNNNNnNn...", "...NnNn..nYnN...",
    "...nNNn..nNNn...", "...NYNn..nNNN...", "...nNNn..nNNn...", "...yYyY..yYyY...")
add("monk_sandals", E, E, E, E, E, "...q............", "..zZq.....q.....", "..zZz....qZq....", "..zZz....zZz....",
    "..kKKkjjjzZz....", "..jjjjjjjkKKKKk.", "........jjjjjj..")

# ---------------------------------------------------------------- 武器
add("sword", "..........W.....", ".........WkW....", "........WkOkW...", ".......WkkkW....", "......WkCkW.....",
    ".....WkkkW..O...", "....WkOkW.......", "..wvwWkW....O...", "..vTvkW.........", ".kwvwk.........O", ".kkCk....O......",
    "..kKk...........", "..nk............", ".nk.............", "wv..............")
add("greatsword", "...........wWw..", "..........wWkWw.", ".........wWtWw..", "........wWkWw...", ".......wWtWw....",
    "......wWkWw.....", ".....wWtWw......", "....kkkWw.......", "...kkBBk........", "..wkBTBk........", "..kkBBkw........",
    "..kKkk..........", "..nnk...........", ".nn.............", "uv..............")
add("staff", ".O...O...Y......", "..t.t...t.t.....", "...O...O...O....", "....t.t.........", ".....O..........",
    "...kkkkkkkkkk...", "...kZZZZkZZZZk..", "...kZOtZkZtOZk..", "...kZZZZkZZZZk..", "...kZtOZkZOtZk..", "...kZZZZkZZZZk..",
    "...kkkkCkkkkkk..", ".......C........")
add("bell_staff", "......wWWw......", "....wW....Ww....", "...w..kkkk..w...", "..w..k.ZZ.k..w..", ".tttkkZZZZkkttt.",
    "..w..k.OO.k..w..", "...w..kkkk..w...", "....wW....Ww....", "......wWWw......", ".......kk.......", ".......nn.......",
    ".......nn.......", ".......kk.......", ".......wk.......", ".......k........")
add("bow", ".........B......", "........kBk.....", ".......kt.Z.....", "......kt...Z....", ".....tk....Z....",
    ".....kw....Z....", "..w..nn....Z....", ".wOw.nn....T....", "..w..nn....Z....", ".....kw....Z....", ".....tk....Z....",
    "......kt...Z....", ".......kt.Z.....", "........kBk.....", ".........B......")
add("daggers", "..........wWt...", "..........wWt...", ".........wWt....", ".........wWt....", "........wWt.....",
    "........wWt.....", ".......wWt......", "......kBk..O....", ".......n........", "...O...n...O....", ".......n........",
    "......vwv.......", "..O....Z.....O..", ".......T........", ".......Z........")
add("gauntlets", E, "....wWWWWWWw....", "...vWWWWWWWWv...", "...kktkttktkk...", "...kjjjBBjjjk...", "...kjjwTTwjjk...",
    "...kjjjjjjjjk...", "...kjCjjjjCjk...", "...xkjjjjjjkx...", ".O.wWwWwWwWw.O..", "..kKkKkKkKkK....", ".w.wwwwwwwww.w..")

# ---------------------------------------------------------------- 15階のボスのレア（断ち鋏の双剣・結び直しの外套）
add("severing_shears", "............SO..", "...........SS...", "..........SSs...", "..........SSs...", ".........SSs....",
    "........SSs.....", ".......SSs......", "......SSs.......", ".....tTTt.......", "....t.kk.t......", "......kk........",
    ".....sSSs.......", "....S....S......", "....S....S......", ".....sSSs.......", "...t............", prefix="")
add("retie_mantle", E, "......cCCc......", "....qzZTTZzq....", "..qzZZZhhZZZzq..", ".qZZTZZhhZZTZZq.", ".zZZZZZhhZZZZZz.",
    ".zZZZZhhhhZZZZz.", ".zZTZZhhhhZZTZz.", ".zZZZZhhhhZZZZz.", "qZZZZhhhhhhZZZZq", "zZZTZhhhhhhZTZZz", "zZZZZhhhhhhZZZZz",
    "zZZZZhhhhhhZZZZz", "zZTZZhhhhhhZZTZz", "qzCcqhhhhhhqcCzq", prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
RARE_NAMES = ["severing_shears", "retie_mantle"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n not in RARE_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_stargazer"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "stargazer_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
