"""氷角シリーズ（7階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。氷角・鏡氷・つらら蝙蝠の翼・
プリズムのどれかが、どの品にも入る（シリーズの印）。仕様書：docs/gear/ice_antler.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 鏡氷
    "M": "#FFFFFF", "m": "#CCD7E4", "n": "#8C9AAE", "N": "#6C7A8E",
    # 氷角
    "A": "#E8F4FC", "a": "#AECDE8", "b": "#6A98BE",
    # つらら蝙蝠の翼の革
    "B": "#4A5874", "c": "#2A3448", "d": "#141A26",
    # プリズム
    "P": "#FFC8E8", "Q": "#C8F8FF", "R": "#D8C8FF",
    # 白い鹿革
    "W": "#FFFFFF", "w": "#E1E4E9", "x": "#B4B8C0",
    # 鹿革
    "F": "#D0B692", "f": "#9C8262", "g": "#64503F",
    # 淡い氷の色の布
    "I": "#E6EEF4", "i": "#B6C8D4",
    # 暗がり
    "D": "#101418",
}

KIT = IconKit(PAL)
E = "................"
P = "ice_antler_"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(P + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", ".a.A........A.a.", ".Aa.A......A.aA.", "..aAa......aAa..", "...aA......Aa...", "....bmMMMMmb....",
    "...mMMMMMMMMm...", "...mMmMMMMmMm...", "...nddddddddn...", "...mMMMMMMMMm...", "...nmMmmmmMmn...", "....NnnnnnnN....")
add("knight_cuirass", ".a.a.a....a.a.a.", ".AaAaA....AaAaA.", ".mMMMMmMMmMMMMm.", ".nMMmMMMMMMmMMn.", "..nMMMMPQMMMMn..",
    "..nMMmMRMMmMMn..", "..nMMMMMMMMMMn..", "..dddddddddddd..", "..cBcBcBcBcBcB..", "..cBBcBBcBBcBc..", "..d.cd.cd.cd.d..")
add("knight_greaves", E, "...dddddddddd...", "...mMMm..mMMm...", "...MMMm..mMMM...", "...mMMm..mMMm...", "...aAAa..aAAa...",
    "...bAab..baAb...", "...mMMm..mMMm...", "...MMMm..mMMM...", "...nmmn..nmmn...", "...NnnN..NnnN...")
add("knight_sabatons", E, E, E, "..mMMm..........", "..mMMm..mMMm....", "..MMMm..mMMm....", "..mMMm..MMMm....",
    "..mMMm..mMMm....", "..mMMMAamMMm....", "..NNNNbbMMMMAa..", "........NNNNbb..")

# ---------------------------------------------------------------- ウィザード
add("wizard_hat", E, "....dcBBBBcd....", "...dcBBBBBBcd...", "..dcBBBPQBBBcd..", "..cBBDDDDDDBBc..", "..cBDDDDDDDDBc..",
    "..cBDDDDDDDDBc..", "..cBDDDDDDDDBc..", ".cBBcDDDDDDcBBc.", ".cBcBc....cBcBc.", ".d.d.d....d.d.d.")
add("wizard_robe", E, "...cBBBBBBBBc...", ".cBBBBBBBBBBBBc.", "cBcBBBmMMmBBBcBc", "cBcBBBmPQmBBBcBc", "cBcBBBmMMmBBBcBc",
    "d.dcBBBBBBBBcd.d", "...nmmmmmmmmn...", "..cBBBBBBBBBBc..", "..cBBBBBBBBBBc..", "..cBcBcBcBcBcB..", "..d.cd.cd.cd.d..")
add("wizard_legwear", E, "....nmmmmmmn....", "....cBBBBBBc....", "....cBBBBBBc....", "...cBBBBBBBBc...", "...cBBBBBBBBc...",
    "..cBBBBBBBBBBc..", "..cBBBBBBBBBBc..", ".cBcBcBcBcBcBcB.", ".d.cd.cd.cd.cd..")
add("wizard_shoes", E, E, E, E, E, E, E, "..cBBc..........", ".cBBMBc.cBBc....", ".BBBBBBcBMBBc...", ".dddddddBBBBBBc.",
    "........ddddddd.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", "....a..A..a.....", "....Aa.A.aA.....", "....wWWWWWWw....", "...wWWWWWWWWw...", "..wWWWWPWWWWWw..",
    "..wWDDDRDDDDWw..", "..wWDDDDDDDDWw..", "..wWDDDDDDDDWw..", ".wWWwDDDDDDwWWw.", ".aWWWwwwwwwWWWa.", "..xwwwwwwwwwwx..")
add("healer_robe", E, "...wWWWWWWWWw...", "..wWWaaaaaaWWw..", ".wWWWWWPWWWWWWw.", ".wWWWWWRWWWWWWw.", ".wWWWWWWWWWWWWw.",
    "..wWWWWWWWWWWw..", "..dddddddddddd..", "..wWaWWaWWaWWw..", "..wWbWWbWWbWWw..", "..wWWWWWWWWWWw..", "..xccccccccccx..")
add("healer_legwear", E, "....dddddddd....", "....wWWWWWWw....", "....wWWWWWWw....", "...wWWWWWWWWw...", "...wWWWWWWWWw...",
    "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", ".wWWWWWWWWWWWWw.", ".cBBBBBBBBBBBBc.", ".dddddddddddddd.")
add("healer_shoes", E, E, E, E, E, E, E, "..wWWw..........", ".wWWMWw.wWWw....", ".WWWWWWwWMWWw...", ".xxxxxxxWWWWWWw.",
    "........xxxxxxx.")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", ".....a....a.....", ".....A....A.....", ".....fFFFFf.....", "....fFFFFFFf....", "...fFFFFFFFFf...",
    "...fFFFFFFFFf...", "..gfFDDDDDDFfg..", "..gfF......Ffg..", "..gf........fg..")
add("archer_jerkin", "...........aa...", "..fFFf...fFFFf..", ".fFFFFFFFFFFFf..", ".fFFmMMMMmFFFf..", ".fFFmMMMMmFFFf..",
    ".fFFmMmMMmFFFf..", ".fFFnmmmmnFFFf..", "..fFFFFFFFFFf...", "..ddddddddddd...", "..fFFFFFFFFFf...", "..fffffffffff...")
add("archer_leggings", E, "...dddddddddd...", "...fFFf..fFFf...", "...FFFf..fFFF...", "...fFFf..fFFf...", "...mMMm..mMMm...",
    "...nmmn..nmmn...", "...fFFf..fFFf...", "...FFFf..fFFF...", "...fFFf..fFFf...", "...gggg..gggg...")
add("archer_boots", E, E, "..wWWw..........", "..fFFf..wWWw....", "..fFFa..fFFf....", "..FFFf..fFFa....", "..fFFf..FFFf....",
    "..fFFf..fFFf....", "..fFFFFffFFf....", "..ggggggfFFFFf..", "........gggggg..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", "...c........c...", "...Bc......cB...", "...BBcBBBBcBB...", "..cBBBBBBBBBBc..", "..cBBDDDDDDBBc..",
    "..cBmMMMMMMmBc..", "..cBmddMMddmBc..", "..cBmMMMMMMmBc..", "..cBDDDDDDDDBc..", "...cBDDDDDDBc...", "....dcBBBBcd....")
add("rogue_garb", E, ".mM.cBBBBBBc.Mm.", ".nmcBBBBBBBBcmn.", ".cBBBBBBBBBBBBc.", ".cBBBBBBBBBBBBc.", ".cBBBBBBBBBBBBc.",
    "..cBBBBBBBBBBc..", "..PQRPQRPQRPQR..", "..cBBBBBBBBQBc..", "..cBBBBBBBBRBc..", "..dddddddddddd..")
add("rogue_leggings", E, "...dddddddddd...", "...cBBc..cBBc...", "...BBBc..cBBB...", "...cBBc..cBBc...", "...mMMm..mMMm...",
    "...nmMm..mMmn...", "...mMMm..mMMm...", "...cBBc..cBBc...", "...BBBc..cBBB...", "...dddd..dddd...")
add("rogue_tabi", E, E, E, E, "..cBBc..........", "..cBBc..cBBc....", "..BBBc..cBBc....", "..cBBc..BBBc....",
    "..cBBBdBcBBc....", "..mmmmmmcBBBdB..", "........mmmmmm..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, E, E, E, ".......A........", ".....a.A.a......", "..cBBaBaBaBBBc..", ".cBBBBBBBBBBBBcB",
    "..dccccccccccdcB", "..............cB", "..............Bc", "..............d.")
add("monk_gi", E, "...iIIIIIIIIi...", ".iIIIPIIIIQIIIi.", ".iIIIcRIIPcIIIi.", ".iIIIIcQRcIIIIi.", ".iIIIIIcPIIIIIi.",
    "..iIIIIIcIIIIi..", "..dddddddddddd..", "..iIIIIIIIIIIi..", "..cBBIIIIIIBBc..", "..xiiiiiiiiiix..")
add("monk_hakama", E, "...dddddddddd...", "...cBcBcBcBcB...", "...cBcBcBcBcB...", "..cBcBcBcBcBcB..", "..cBcBcBcBcBcB..",
    ".cBcBcBcBcBcBcB.", ".cBcBcBcBcBcBcB.", ".mMMMMMMMMMMMMm.", ".nnnnnnnnnnnnnn.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..cBBc..........", ".mcMMcm.cBBc....", ".MMMMMMmcMMcm...", ".nnnnnnnMMMMMMm.",
    "........nnnnnnn.")

# ---------------------------------------------------------------- 武器
add("sword", ".............MN.", "............MmN.", "...........MMm..", "..........MMm...", ".........MMm....",
    "........MMm.....", ".......MMm......", "......MMm.......", "..a..MMm........", "..Aa.Mm.........", "...AaAa.........",
    "....cAA.........", "...cB..a........", "..cB............", ".Pc.............", ".Q..............")
add("greatsword", "............MMn.", "...........MMmn.", "..........MMmn..", ".........MMmn...", "........MMan....",
    ".......MMAa.....", "......MAAa......", ".....MaAa.......", "..b.MMam........", "..abnMm.........", "...aaab.........",
    "....caa.........", "...cB..b........", "..cB............", ".bc.............", "PQ..............")
add("staff", "............QP..", "...........PRQ..", "...........aA...", "........a.aA....", ".........aAa.a..",
    "........aA.a....", ".....a.aA.......", "......aAa.......", "......aA........", ".....nM.........", "....cB..........",
    "...cB...........", "..aA............", ".aA.............", "nM..............")
add("bell_staff", ".........a....a.", "........aA...Aa.", "........AmmmmA..", "........A.PQR.A.", "........A.QPQ.A.",
    ".........A.a.A..", "..........AaA...", "..........aA....", ".........aA.....", "........nM......", ".......wW.......",
    "......wW........", ".....aA.........", "....aA..........", "...nM...........")
add("bow", "........aA......", ".......aAw......", "......aA.w......", ".....aA...w.....", "..a.aA....w.....",
    "...aA......w....", "...aA......w....", "...cBP.....w....", "...cBP.....w....", "...aA......w....", "...aA......w....",
    "..a.aA....w.....", ".....aA...w.....", "......aA.w......", ".......aAw......", "........aA......")
add("daggers", ".............M..", "............MM..", "...........MmM..", "..........MmM...", ".........MmM....",
    "...M....cmM.....", "...MM..BcM......", "...MmM.BB.......", "....MmBB........", ".....BBc........", "....ccdB........",
    "...cPc.BB.......", "....c...Mm......", ".........MM.....", "..........M.....")
add("gauntlets", E, E, "....a..a..a.....", "....A..A..A.....", "....mMMMMMMm....", "...nMmMmMmMMn...", "...cBBBBBBBBc...",
    "...cBBBPQBBBcc..", "...cBBBRPBBBcc..", "...cBBBBBBBBc...", "..mMMMMMMMMMMm..", "..nmmmmmmmmmmn..", "...NNNNNNNNNN...")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_ice_antler"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "ice_antler_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
