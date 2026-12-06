"""静氷シリーズ（8階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。静氷・大魚の鱗・声石・
凍て鶴の羽・霧の糸・湖の真珠のどれかが、どの品にも入る（シリーズの印）。仕様書：docs/gear/silent_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 静氷（つやのない氷）
    "M": "#D0DBE4", "m": "#9EAEBE", "n": "#6C7C8E",
    # 大魚の鱗
    "S": "#FFFFFF", "s": "#E3E6EC", "t": "#B6BAC6",
    # 声石
    "V": "#6484D8", "v": "#263C96",
    # 凍て鶴の羽と冠・くちばし
    "W": "#F2F5F7", "w": "#D4DAE0", "K": "#181B22", "C": "#A6D2E4", "Y": "#9EAA62",
    # 霧の糸
    "G": "#C8C7D5", "g": "#9593A8", "h": "#646276",
    # 湖の底の色
    "B": "#406084", "b": "#263E5A", "d": "#142438",
    # 凍った葦
    "R": "#D9D4C2", "r": "#ABA48E", "q": "#77705E",
    # 湖の真珠・ひれ
    "P": "#F8E8F0", "p": "#B8A4BE", "F": "#A4C2DA", "f": "#6A8EAE",
    # 暗がり
    "D": "#101418",
}

KIT = IconKit(PAL)
E = "................"
P = "silent_ice_"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(P + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", "...........KK...", ".........WWK....", "........WWw.....", ".......CWw......", "....nmMMMMmn....",
    "...nmMMMMMMmn...", "...mMMMMMMMMm...", "...mDDDDDDDDm...", "...mMMMMMMMMm...", "..tsmMMMMMMmst..", "..tsmMMSSMMmst..",
    "..tsmMMSSMMmst..", "...tnmmmmmmnt...")
add("knight_cuirass", E, "..sSs......sSs..", ".tsSsmMMMMmsSst.", "tsSstMMMMMMtsSst", "tst.mSsSsSsm.tst", "...mSsSVvSsSm...",
    "...msSsvvsSsm...", "...mSsSsSsSsm...", "...dddddddddd...", "...sSssSssSssS..", "...tttttttttt...")
add("knight_greaves", E, "...dddddddddd...", "...mMMm..mMMm...", "...MMMm..mMMM...", "...sSSs..sSSs...", "...tsst..tsst...",
    "...mMMm..mMMm...", "...MMMm..mMMM...", "...mMMm..mMMm...", "...nmmn..nmmn...")
add("knight_sabatons", E, E, E, "..mMMm..........", "..mMMm..mMMm....", "..MMMm..mMMm....", "..mMMm..MMMm....",
    "..mMMm..mMMm....", "..mMMMsSmMMm....", "..nnnnttMMMMsS..", "........nnnntt..")

# ---------------------------------------------------------------- ウィザード
add("wizard_hat", "..........gG....", ".........gGG....", "........gGGh....", ".......gGGGh....", "......gGGGGh....",
    ".....hgGGGGGh...", "....hgGGGGGGGh..", "...hsSSSVSSSsh..", "...hgDDDDDDgh...", "...hgGGGGGGgh...", "...hgGGGGGGgh...",
    "..hgG.G.G.G.Ggh.", "..hh..........hh")
add("wizard_robe", E, "...sSSSSSSSSs...", ".tsSSSSSSSSSSst.", "tsSttSSVVSSttSst", "hgh.hggggggh.hgh", "hgh.hggggggh.hgh",
    "ggg.hgGGGGgh.ggg", "GgG.dddddddd.GgG", "....gGGGGGGg....", "...gGGGGGGGGg...", "...GGGGGGGGGG...",
    "..GGGGGGGGGGGG..", "..G.G.G.G.G.G.G.")
add("wizard_legwear", E, "....dddddddd....", "....hggggggh....", "....hggggggh....", "...hggggggggh...", "...gggGGGGggg...",
    "..gGGGGGGGGGGg..", "..GGGGGGGGGGGG..", ".GGGGGGGGGGGGGG.", ".G.G.G.G.G.G.G..")
add("wizard_shoes", E, E, E, E, E, E, E, E, "..hggh..........", ".hggMgh.hggh....", ".gggggghhgMgh...", ".nnnnnnngggggh..",
    "........nnnnnnn.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", ".......CC.......", ".....CCCCCC.....", "....wWWWWWWw....", "...wWWWWWWWWw...", "..wWWDDDDDDWWw..",
    ".wWwWDDDDDDWwWw.", ".wWwWDDDDDDWwWw.", ".wWwWDDDDDDWwWw.", ".KwKwWWWWWWwKwK.", ".K.K.wwwwww.K.K.")
add("healer_robe", E, "..wWWpWWWWpWWw..", ".wWWWWpWWpWWWWw.", "wWWWWWWpPWWWWWWw", "wWWWWWWWWWWWWWWw", "wWWWWWWWWWWWWWWw",
    "wWWWWWWWWWWWWWWw", "Kw.dddddddddd.wK", "KK.wWWWWWWWWw.KK", "K..wWWWWWWWWw..K", "...wwwwwwwwww...")
add("healer_legwear", E, "....dddddddd....", "....wWWWWWWw....", "....wWWWWWWw....", "...wWWWWWWWWw...", "...wWWWWWWWWw...",
    "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", ".wWWWWWWWWWWWWw.", ".KKKKKKKKKKKKKK.", ".K.K.K.K.K.K.K..")
add("healer_shoes", E, E, E, E, E, E, E, E, "..wWWw..........", ".wWWPWw.wWWw....", ".WWWWWWwWPWWw...", ".tttttttWWWWWWw.",
    "........ttttttt.")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", "..K.............", "..WK............", "..W....Vv.......", "..W...sSSs......", "..W..sSsSsSs....",
    "..WtsSsSsSsSst..", "tsSsSsSsSsSsSsSt", "..tttttttttttt..", "...dbbbbbbbbd...", "....h......h....", ".....h....h.....",
    "......hhhh......")
add("archer_jerkin", "...........WK...", "..hggh...hggWh..", ".hggggggggggggh.", ".hggsSsSsSggggh.", ".hggSsSsSsggggh.",
    ".hggsSsSsSggggh.", ".hggttttttggggh.", "..hgggggggggggh.", "..ddddddddddddd.", "..hgggggggggggh.", "..hhhhhhhhhhhhh.")
add("archer_leggings", E, "...dddddddddd...", "...hggh..hggh...", "...gggh..hggg...", "...hggh..hggh...", "...sSSs..sSSs...",
    "...tSst..tsSt...", "...sSSs..sSSs...", "...hggh..hggh...", "...gggh..hggg...", "...hhhh..hhhh...")
add("archer_boots", E, E, "..sSSs..........", "..hggh..sSSs....", "..hggh..hggh....", "..gggh..hggh....", "..hggh..gggh....",
    "..hggh..hggh....", "..hgggghhggh....", "..hhhhhhhggggh..", "........hhhhhh..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", "........FF......", ".......fFF......", "....bBBfFBBb....", "...bBBBBBBBBb...", "..bBBDDDDDDBBb..",
    "..bBDDDDDDDDBb..", "..bBsSsSsSsSBb..", "..bBSsSsSsSsBb..", "..bBttttttttBb..", "...bBBBBBBBBb...", "....dbBBBBbd....")
add("rogue_garb", E, "...bBBBBBBBBb...", ".bBBBBBBBBBsSBb.", ".bBBBBBBBBsSBBb.", ".bBBBBBBBsSBBBb.", ".bBBBBBBsSBBBBb.",
    "..bBBBBsSBBBBb..", "..bBBBsSBBBBBb..", "..MMMMMMMMMMMM..", "..fbBBBBBBBBbf..", "..FbBBBBBBBBbF..", "..dddddddddddd..")
add("rogue_leggings", E, "...dddddddddd...", "...bBBb..bBBb...", "...BBBb..bBBB...", "...bBBb..bBBb...", "...sSSs..sSSs...",
    "...tSst..tsSt...", "...sSSs..sSSs...", "...bBBb..bBBb...", "...BBBb..bBBB...", "...dddd..dddd...")
add("rogue_tabi", E, E, E, E, "..bBBb..........", "..bBBb..bBBb....", "..BBBb..bBBb....", "..bBBb..BBBb....",
    "..bBBBdBbBBb....", "..mmmmmmbBBBdB..", "........mmmmmm..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, ".....qrrrrq.....", "....qRrRrRrq....", "...qrRrRrRrRq...", "...qRrRrRrRrq...", "...qrRrRrRrRq...",
    "...qRrDDDDrRq...", "...qrRrRrRrRq...", "...qddddddddq...", "...qRrRrRrRrq...", "..qrRrRrRrRrRq..", "..qqqqqqqqqqqq..")
add("monk_gi", E, "...gGGGGGGGGg...", ".gGGPGGGGPGGbBg.", ".gGGGPGGPGGbBGg.", ".gGGGGPPGGbBGGg.", ".gGGGGGGGbBGGGg.",
    "..gGGGGGbBGGGg..", "..gGGGGbBGGGGg..", "..dddddddddddd..", "..gGGGGGGGGGGg..", "..hhGGGGGGGGhh..")
add("monk_hakama", E, "...dddddddddd...", "...bBbBbBbBbB...", "...bBbBbBbBbB...", "..bBbBbBbBbBbB..", "..bBbBbBbBbBbB..",
    ".bBbBbBbBbBbBbB.", ".bBbBbBbBbBbBbB.", ".MMMMMMMMMMMMMM.", ".mmmmmmmmmmmmmm.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..gGGg..........", ".mgMMgm.gGGg....", ".MMMMMMmgMMgm...", ".nnnnnnnMMMMMMm.",
    "........nnnnnnn.")

# ---------------------------------------------------------------- 武器
add("sword", ".............Mn.", "............MSn.", "...........MSm..", "..........MSm...", ".........MSm....",
    "........MSm.....", ".......MSm......", "......MSm.......", "..mm.MMm........", "..mMmVv.........", "...mVvMm........",
    "....mMmm........", "...hg...........", "..hg............", ".Pg.............", ".P..............")
add("greatsword", "............SMS.", "...........SMMS.", "..........SMMS..", ".........SMMS...", "........SMMS....",
    ".......SMMS.....", "......SMMS......", ".....SMMS.......", "..mm.MMS........", "..mMmVv.........", "...mVvMm........",
    "....mMmm........", "...hg...........", "..hg............", ".Pg.............", "KW..............")
add("staff", "...........P....", "..........mMm...", ".........mMMMm..", ".........mVVVm..", ".........mVvVm..",
    ".........mMMMm..", "..........G.G...", ".........db.G...", "........db......", ".......db.......", "......gg........",
    ".....gg.........", "....db..........", "...db...........", "..db............", "..M.............")
add("bell_staff", ".......CC.......", "....YYWWWW......", "....m..WWKW.....", "...PPP...WW.....", "...PPP....W.....",
    "...mmm....WW....", "...........W....", "...........W....", "..........WW....", ".........Ww.....", "........gg......",
    ".......gg.......", "......wW........", ".....wW.........", "....wW..........", "...mm...........")
add("bow", "........KK......", ".......KWG......", "......WW.G......", "....wWW...G.....", "...wWW....G.....",
    "..wWW......G....", "..wWW......G....", "...dgV.....G....", "...dgV.....G....", "..wWW......G....", "..wWW......G....",
    "...wWW....G.....", "....wWW...G.....", "......WW.G......", ".......KWG......", "........KK......")
add("daggers", ".............M..", "...........FMM..", "..........FMmM..", ".........FMmM...", ".........MmM....",
    "...M....smM.....", "...MM..bsM......", "...MmMFbb.......", "....MmbbF.......", ".....bbsF.......", "....ssdb........",
    "...sPs.bb.......", "....s...Mm......", ".........MM.....", "..........M.....")
add("gauntlets", E, E, E, "....mMMMMMMm....", "...nMmMmMmMMn...", "...tSsSsSsSst...", "...tsSsVvSsSt...", "...tSsSvvsSst...",
    "...tsSsSsSsSt...", "..mMMMMMMMMMMm..", "..nmmmmmmmmmmn..", "...nnnnnnnnnn...")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_silent_ice"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "silent_ice_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
