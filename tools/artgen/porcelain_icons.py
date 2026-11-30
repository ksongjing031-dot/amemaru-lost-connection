"""白磁シリーズ（13階の工房の装備）と、13階のボスのレア「記録者の眼鏡」の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。
12月1日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7と記録者の眼鏡（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。陶器のように白い
磁器・黒い鋼の継ぎ目・青い回路の線・光る青（レンズと光の札）・紺の布・研究院の紙・つぎはぎの皮のどれかが、どの品にも入る
（シリーズの印）。武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/porcelain.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 白い磁器
    "W": "#FAFCFD", "w": "#E0E5E8", "v": "#B4BCC2", "u": "#7C848C",
    # 黒い鋼の継ぎ目
    "D": "#3A414A", "d": "#191D22",
    # 青い回路の線（塗り）
    "B": "#62AAE0", "b": "#2870B0", "n": "#14406E",
    # 光る青（レンズ・光の札）
    "L": "#CCEBFF", "l": "#4FA8E6",
    # 紺の布
    "N": "#3C4E7C", "m": "#253154", "k": "#141C32",
    # つぎはぎの皮（なめした革）
    "H": "#67525B", "h": "#45363D", "t": "#2A2126",
    # 研究院の紙
    "P": "#EDE8D8", "p": "#CEC7B2", "q": "#A49C86",
    # 真鍮（眼鏡の枠・留め具）
    "Y": "#E2BE6E", "y": "#B08236", "o": "#6A4818",
    # 光の文字（残響のインク）
    "I": "#9CCCF0",
}

KIT = IconKit(PAL)
E = "................"
P = "porcelain_"


def add(name, *rows, prefix=P):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(prefix + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト（白い磁器の重鎧）
add("knight_helm", E, ".....uvvvvu.....", "....vwWWWWwv....", "...vwWWWWWWwv...", "...vwWWWWWWwv...", "...vwWwWWWwwv...",
    "...dbbbbbbbbd...", "...vwWWWWWWwv...", "...vwWWWWWWwv...", "...uvwwWWwwvu...", "....DvwwwwvD....", ".....DDDDDD.....")
add("knight_cuirass", E, "wWv........vWw..", "vWwDvwWWWWwvDwWv", ".vwDwWWWWWWwDwv.", "..D.wWWWWWWw.D..", "....bbbbbbbb....",
    "....wWWWWWWw....", "....wWWwWWWw....", "....DdDDDDdD....", "....wWWWWWWw....", "....vwWWWWwv....", ".....D....D.....")
add("knight_greaves", E, "...DDDDDDDDDD...", "...wWWw..wWWw...", "...WwWw..wWwW...", "...DddD..DddD...", "...vWWv..vWWv...",
    "...wWWw..wWWw...", "...WWWw..wWWW...", "...wWWw..wWWw...", "...uvvu..uvvu...")
add("knight_sabatons", E, E, E, "..DddD..........", "..wWWw..DddD....", "..WwWw..wWWw....", "..wWWw..WwWw....",
    "..wWWw..wWWw....", "..wWWWWwwWWw....", "..uvvvvdWWWWWw..", "........uvvvvd..")

# ---------------------------------------------------------------- ウィザード（研究院の講師。紺の角帽）
add("wizard_hat", E, E, ".......k........", ".....kmNmk......", "...kmNNYNNmk....", ".kmNNNNNNNNNmk..", "...kmNNNNNmk.b..",
    ".....kmNmk...b..", "....mNNNNNm..b..", "....mNlLlNm..B..", "....mNNNNNm.bBb.", "....kmmmmmk.....")
add("wizard_robe", E, "mNk........kNm..", "kNmwWwwwwwWwmNk.", ".kmwWWYyYWWwmk..", "..kwWWWWWWWWwk..", "...wWmNNNNmWw...",
    "...wWmNNNNmWw...", "...wWmNNNNmWw...", "...wWmbbbbmWw...", "...wWmNNNNmWw...", "...vwmNNNNmwv...", "....kkkkkkkk....")
add("wizard_legwear", E, "...kkkkkkkkkk...", "...mNNm..mNNm...", "...NmNm..mNmN...", "...mNNm..mNNm...", "...mNNm..mNNm...",
    "...NNNm..mNNN...", "...mNNm..mNNm...", "...bbbb..bbbb...", "...kkkk..kkkk...")
add("wizard_shoes", E, E, E, E, "..hHHh..........", "..hHHh..hHHh....", "..HhHh..hHHh....", "..hHHh..HhHh....",
    "..hHWHHthHHh....", "..tttthHHWHHHh..", "........tttttt..")

# ---------------------------------------------------------------- ヒーラー（医務室の白い長衣）
add("healer_hood", E, ".....vwwwwv.....", "....vwWWWWwv....", "...vwWWWWWWwv...", "...wWYyLLyYWw...", "...wWkkkkkkWw...",
    "...wWkkkkkkWw...", "...wWWkkkkWWw...", "...vwWWWWWWwv...", "....vwwwwwwv....", ".....vvvvvv.....")
add("healer_robe", E, "wWv........vWw..", "vWwbvwWWWWwvbwWv", ".vwbwWWWWWWwbwv.", "..v.wWWbWWWw.v..", "....wWWbWWWw....",
    "....wWlbWWWw....", "....wWWbWWlw....", "....bbbbbbbb....", "....wWWWWWWw....", "....vwWWWWwv....", ".....v....v.....")
add("healer_legwear", E, "...vvvvvvvvvv...", "...wWWw..wWWw...", "...WwWw..wWwW...", "...wWWw..wWWw...", "...wWWw..wWWw...",
    "...WWWw..wWWW...", "...wWWw..wWWw...", "...bbbb..bbbb...", "...vvvv..vvvv...")
add("healer_shoes", E, E, E, E, "..vwwv..........", "..wWWw..vwwv....", "..WwWw..wWWw....", "..wWWw..WwWw....",
    "..wWbWWvwWWw....", "..vvvvwWWbWWWw..", "........vvvvvv..")

# ---------------------------------------------------------------- アーチャー（観測塔の当番）
add("archer_cap", E, E, ".....thhhht.....", "....tHHHHHHt....", "...tHHHHHHHHt...", "...hHHHHHHHHh...", "...tHHHHHHHHt...",
    ".DvwWWWWWWWWwvD.", "..uvvvvvvvvvvu..", "..yYYy..........", "..YlLY..........", "..YLlY..........", "..yYYy..........")
add("archer_jerkin", E, "tHh........vWw..", "hHhthHHHHHHtvwWv", ".hhhHHHHHHHHhwv.", "..tHHHHHHmWWt...", "....hHHHmHWWh...",
    "....hHHmHHWWh...", "....hHmHHHHHh...", "....tDDDDDDDt...", "....hHHHHHyHh...", "....thHHHHYht...", ".....t....y.....")
add("archer_leggings", E, "...tttttttttt...", "...hHHh..hHHh...", "...HhHh..hHhH...", "...wWWw..wWWw...", "...vwwv..vwwv...",
    "...hHHh..hHHh...", "...HHHh..hHHH...", "...hHHh..hHHh...", "...thht..thht...")
add("archer_boots", E, E, E, "..hHHh..........", "..hHHh..hHHh....", "..HhHh..hHHh....", "..wWWw..HhHh....",
    "..hHHh..wWWw....", "..hHHHHhhHHh....", "..ttttthHHHHHh..", "........tttttt..")

# ---------------------------------------------------------------- ローグ（書庫の暗がり）
add("rogue_mask", E, ".....kmmmmk.....", "....kmNNNNmk....", "...kmNNNNNNmk...", "...mNkkkkkkNm...", "...mkkkkLlkkm...",
    "...mkkkkllkkm...", "...mNkkkkkkNm...", "...kmNNNNNNmk...", "....kmmmmmmk....", ".....kkkkkk.....")
add("rogue_garb", E, "mNk........kNm..", "kNmkmNNNNNNmkmNk", ".kmNlNNNNNNlNmk.", "..kNNlNNNNlNNk..", "....mNNlNlNm....",
    "....mNNNlNNm....", "....mNNlNlNm....", "....tttttttt....", "....mNNNNNNm....", "....kmNNNNmk....", ".....k....k.....")
add("rogue_leggings", E, "...kkkkkkkkkk...", "...mNNm..mNNm...", "...NmNm..mNmN...", "...wWWw..wWWw...", "...vwwv..vwwv...",
    "...mNNm..mNNm...", "...NNNm..mNNN...", "...mNNm..mNNm...", "...kmmk..kmmk...")
add("rogue_tabi", E, E, E, E, "..mNNm..........", "..mNNm..mNNm....", "..NmNm..mNNm....", "..mNNm..NmNm....",
    "..mNkNNmmNNm....", "..wwwwwmNNkNNNm.", "........wwwwww..")

# ---------------------------------------------------------------- モンク（白い道着）
add("monk_headband", E, E, E, E, E, "...vwwwwwwwwv...", "..vwWWWLlWWWwv..", "..vwWWWllWWWwv..", "...vwwwwwwwwv...",
    "..........wv....", "..........vw....", "...........w....")
add("monk_gi", E, "wWv........vWw..", "vWwvwWWWWWWwvwWv", ".vwwkWWWWWWkwwv.", "..v.wkWWWWkw.v..", "....wWkWWkWw....",
    "....wWWkkWWw....", "....wWWWkWWw....", "....mNNNNNNm....", "....wWWWWWWw....", "....vwWWWWwv....", ".....v....v.....")
add("monk_hakama", E, "...kkkkkkkkkk...", "...mNNNNNNNNm...", "...NmNmNNmNmN...", "...mNmNNNNmNm...", "...NmNm..mNmN...",
    "...mNNm..mNNm...", "...NNNm..mNNN...", "...mNNm..mNNm...", "...wwww..wwww...")
add("monk_sandals", E, E, E, E, E, "...k............", "..kNk.....k.....", "..mNm....kNk....", "..wWw....mNm....",
    "..wWWwvvvwWw....", "..vvvvvvwWWWWw..", "........vvvvvv..")

# ---------------------------------------------------------------- 武器
add("sword", ".........L......", "........lWl.....", ".......vWlv.....", "......vWlWv.....", ".....vWlWv......",
    "....vWlWv...L...", "...vWlWv........", "..vWlWv....L....", ".dLWWv..........", "dDlDd...........", ".dDd............",
    "..hd............", ".hd.............", "tY..............")
add("greatsword", "...........wWv..", "..........wWlv..", ".........wWlWv..", "........wWlWv...", ".......wWlWv....",
    "..LLL.wWlWv.....", ".L...LWlWv......", "L...wWlWv.L.....", ".L.vWlWvL.......", "..dDLlDd........", ".dDLlDd.........",
    "..dDDd..........", "..hhd...........", ".hh.............", "tY..............")
add("staff", E, E, ".l..............", "lLl.wwwwwwwwww..", ".l..wPPPPwPPPPw.", "....wPIIPwPIIPw.", "....wPPPPwPPPPw.",
    "....wPIIPwPIIPw.", "....wPPPPwPPPPw.", "....wPIIPwPIIPw.", "....wwwwwwwwwww.", "......l......Ll.", ".............l..")
add("bell_staff", E, ".......d........", "....l.vwv.l.....", ".....wWlWw......", "....lwLLLwl.....", ".....wWlWw......",
    "....l.vwv.l.....", ".....D.d.D......", ".....w.d.w......", ".....v.d.v......", ".......d........",
    ".......h........", ".......h........", ".......d........", ".......d........", ".......u........")
add("bow", E, ".........vw.....", "........vwWL....", ".......vwW.L....", "......vwW..L....", ".....bWw...L....",
    ".....WbW...L....", "..lL..hH...L....", ".lLLl.hH...L....", "..lL..hH...L....", ".....WbW...L....", ".....bWw...L....",
    "......vwW..L....", ".......vwW.L....", "........vwWL....", ".........vw.....")
add("daggers", "..........wWl...", "..........WWl...", ".........wWl....", ".........WWl....", "........wWl.....",
    "........WWl.....", ".......wWl......", "......DdD..I....", ".......h........", "...I...h....I...", ".......h........",
    "......dYd.......", "..I..........I..")
add("gauntlets", E, E, "....uvvvvvvu....", "...vwWWWWWWwv...", "...wWWWddWWWw...", "...wWWdLLdWWw...", "...wWWdLldWWw...",
    "...wWWWddWWWw...", "...vwWWWWWWwv...", ".v.DDDDDDDDDD.w.", "..hHtHHtHHtHh...", ".w.tHHtHHtHHt.v.")

# ---------------------------------------------------------------- 13階のボスのレア（記録者の眼鏡）
add("recorder_glasses", E, E, E, E, ".yYYy....yYYy...", "yLllLy..yLllLy..", "YlLLlYooYlLLlY..", "YlLLlY..YlLLlY..",
    "yLllLy..yLllLy..", ".yYYy....yYYy.y.", "..............y.", ".............y..", "............o...", prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n != "recorder_glasses"]
RARE_NAMES = ["recorder_glasses"]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_porcelain"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "porcelain_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
