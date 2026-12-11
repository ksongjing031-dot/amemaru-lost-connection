"""近衛氷シリーズ（9階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。近衛の氷・王家の青と白と銀・
封蝋・頁・レースのどれかが、どの品にも入る（シリーズの印）。仕様書：docs/gear/guard_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 近衛の氷
    "I": "#C6DEF0", "i": "#90B4D2", "j": "#5E84A6",
    # 王家の青
    "B": "#4466BC", "b": "#28418C", "c": "#16265E",
    # 銀
    "S": "#F4F6F8", "s": "#CAD0D8", "t": "#949CA8",
    # 白い布・レース・羽
    "W": "#FFFFFF", "w": "#E0E3E8",
    # 封蝋
    "V": "#6874D6", "v": "#323894",
    # 頁
    "P": "#ECE8D8", "p": "#BCB29C",
    # 夜の黒
    "K": "#262A38", "k": "#40465A",
    # 暗がり
    "D": "#101418",
}

KIT = IconKit(PAL)
E = "................"
P = "guard_ice_"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(P + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト（近衛兵）
add("knight_helm", ".......SS.......", ".......ss.......", "....jiIIIIij....", "...jiIIIIIIij...", "...iIIIIIIIIi.b.",
    "...ssssssssss.Bb", "...iDDDDDDDDi.bB", "...iIIIDDIIIi.Bb", "...iIIIDDIIIi.bB", "...jiIIIIIIij.Bb", "....jjiiiijj..b.",
    "..............B.")
add("knight_cuirass", E, "..sSSs....sSSs..", ".tsSSsiIIisSSst.", ".t.jiBBBBBBij.t.", ".t.jiBBWWBBij.t.", "...jiBWWWWBij...",
    "...jiBBWWBBij...", "...jiBBBBBBij...", "...ssssssssss...", "....sBBBBBBs....", "....sBBBBBBs....", "....tttttttt....")
add("knight_greaves", E, "...ssssssssss...", "..BiIIi..iIIiB..", "..BIIIi..iIIIB..", "..BsSSs..sSSsB..", "..BiIIi..iIIiB..",
    "..BIIIi..iIIIB..", "..BiIIi..iIIiB..", "..cjiij..jiijc..")
add("knight_sabatons", E, E, E, "..iIIi..........", "..iIIi..iIIi....", "..IIIi..iIIi....", "..iIIi..IIIi....",
    ".tiIIi..iIIi....", ".SiIIIIiiIIi....", "..jjjjjjIIIIIi..", "........jjjjjj..")

# ---------------------------------------------------------------- ウィザード（書庫の司書）
add("wizard_hat", "..........Ww....", ".........WWw....", "........WWw.....", "..bBBBBBBBBBBb..", ".bBBBBBBBBBBBBb.",
    "..cbbbbbbbbbbc..", "...sVssssssss...", "...ssssssssss...")
add("wizard_robe", "..bB........Bb..", "..bBbb....bbBb..", ".bBBBBbWWbBBBBb.", "bBBBBBbWWbBBBBBb", "bBb.sBBSSBBs.bBb",
    "bBb.sBBBBBBs.bBb", "bBb.sBBSSBBs.bBb", "WsW.KKKKKKKK.WsW", "....PbBBBBbP....", "....pbBBBBbp....",
    "...sbBBBBBBbs...", "...ssssssssss...")
add("wizard_legwear", E, "....KKKKKKKK....", "....bBBBBBBb....", "....bBBBBBBb....", "...bBBBBBBBBb...", "...bBBBBBBBBb...",
    "..bBBBBBBBBBBb..", "..PBBBBBBBBBBP..", "..pssssssssssp..", "..p..........p..")
add("wizard_shoes", E, E, E, E, E, E, E, E, "..kKKk..........", ".kKSSKk.kKKk....", ".KKKKKKkKSSKk...", ".DDDDDDDKKKKKKk.",
    "........DDDDDDD.")

# ---------------------------------------------------------------- ヒーラー（城の侍女）
add("healer_hood", ".....wWWWWw.....", "....wWWWWWWw....", "...W.W.W.W.W.W..", "...WWWWWWWWWW...", "...wWWWWWWWWw...",
    "..bw........wb..", "..bw........wb..", "..b..........b..", "..B..........B..", "..b..........b..", "..B..........B..")
add("healer_robe", E, "..bBBb....bBBb..", ".bBBBBBVVBBBBBb.", ".bBBbW.WW.WbBBb.", ".bBBbWWWWWWbBBb.", "WwBBbWWWWWWbBBwW",
    "...bbWWWWWWbb...", "...bWWWWWWWWb...", "...bWWWWWWWWb...", "...bWwWwWwWwb...", "...b.W.W.W.W.b..")
add("healer_legwear", E, "....bbbbbbbb....", "....bBBBBBBb....", "....bBBBBBBb....", "...bBBBBBBBBb...", "...bBBBBBBBBb...",
    "..bBBBBBBBBBBb..", "..bBBBBBBBBBBb..", ".WWWWWWWWWWWWWW.", ".W.W.W.W.W.W.W..")
add("healer_shoes", E, E, E, E, E, E, E, E, "..wWWw..........", ".KKSSKK.wWWw....", ".KKKKKKKKSSKKk..", ".DDDDDDDKKKKKKk.",
    "........DDDDDDD.")

# ---------------------------------------------------------------- アーチャー（王家の狩人）
add("archer_cap", E, E, E, "......bBBb......", ".....bBBBBb.....", "....bBBBBBBb....", ".ssbBBBBBBBBbss.", "sBBBBBBBBBBBBBBs",
    ".sBBVBBBBBBBBBs.", "..ssBBBBBBBBss..", "....ssBBBBss....", "......sBBs......", ".......ss.......")
add("archer_jerkin", E, "..kKKk....kKKk..", ".kKKKKKKKKBbKKk.", ".kKKKKKKKBbKKKk.", ".kKKKKKKSbKKKKk.", ".kKKKKKBbKKKKKk.",
    "..kKKKBbKKKKKk..", "..kKKSbKKKKKKk..", "IiBBBBBBBBBBBB..", "iS..............")
add("archer_leggings", E, "...KKKKKKKKKK...", "...wWWw..wWWw...", "...WWWw..wWWW...", "..swWWw..wWWws..", "...wWWw..wWWw...",
    "...WWWw..wWWW...", "...wWWw..wWWw...", "...wwww..wwww...")
add("archer_boots", E, E, "..kkkk..........", "..KKKK..kkkk....", "..KKKK..KKKK....", "..KKKK..KKKK....", "..KKKK..KKKK....",
    "..KKKK..KKKK....", "..KKKKKKKKKK....", "..DDDDDDKKKKKK..", "........DDDDDD..")

# ---------------------------------------------------------------- ローグ（仮面の騎兵）
add("rogue_mask", E, "....kKKKKKKk....", "...kKKKKKKKKk.V.", "..kKKKKKKKKKKkV.", "..kKKKKKKKKKKk..", "S.kKKKKKKKKKKk.S",
    ".SsssDDsVsDDsssS", "..kKssssssssKk..", "..kK........Kk..", "..kKK......KKk..", "...kKKKKKKKKk...")
add("rogue_garb", E, "..bBBb....WWWW..", ".bBBBBBBBBkKKKW.", ".bBsSSSSsBkKKKk.", ".bBBBBBBBBkKKKk.", ".bBsSSSSsBkKKKk.",
    "..bBBBBBBBkKKKk.", "..bsSSSSsBkKKKk.", "..ssBsBsBskKKKk.", "..bBBBBBBBWWWWW.", "..cccccccc......")
add("rogue_leggings", E, "...cccccccccc...", "...bBBb..bBBb...", "...sSSs..sSSs...", "...bSSb..bSSb...", "...bBBb..bBBb...",
    "...BBBb..bBBB...", "...bBBb..bBBb...", "...cccc..cccc...")
add("rogue_tabi", E, E, E, "...kk....kk.....", "..kKKk..kKKk....", "..KSKK..KSKK....", "..KKKK..KKKK....",
    "..KKKK..KKKK....", "..KKKKKkKKKK....", "..DDDDDDKKKKKK..", "........DDDDDD..")

# ---------------------------------------------------------------- モンク（門の守り手）
add("monk_headband", E, E, E, ".....I....I.....", ".....I....I.....", ".....iS..Si.....", "..bbbiIIIIibbb..",
    ".bBBBBBBBBBBBBbB", "..cccccccccccBb.", ".............Bb.", "..............b.")
add("monk_gi", E, "...wWWWWWWWWw...", ".wWWWVWWWWVWWWw.", ".wWWWbVWWVbWWWw.", ".wWWWWbVVbWWWWw.", ".wWWWWWbbWWWWWw.",
    "..wWWWWWbWWWWw..", "..BBBBBBBBBBBB..", "..wWWWWWWWWWWw..", "..bbWWWWWWWWbb..", "..wwwwwwwwwwww..")
add("monk_hakama", E, "...cccccccccc...", "...bBbBbBbBbB...", "...bBbBbBbBbB...", "..bBbBbBbBbBbB..", "..bBbBbBbBbBbB..",
    ".bBbBbBbBbBbBbB.", ".bBbBbBbBbBbBbB.", ".SSSSSSSSSSSSSS.", ".tttttttttttttt.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..bBBb..........", ".ibIIbi.bBBb....", ".IIIIIIibIIbi...", ".jjjjjjjIIIIIIi.",
    "........jjjjjjj.")

# ---------------------------------------------------------------- 武器
add("sword", ".............Ij.", "............IBj.", "...........IBi..", "..........IBi...", ".........IBi....",
    "........IBi.....", ".......IBi......", "......IBi.......", "..ss.IIi........", "..sSsIi.........", "...sSSs.........",
    "...tsSSs........", "..tbBsts........", ".tbBt.s.........", ".Vt.ss..........", ".v..............")
add("greatsword", "............IIj.", "...........IBIj.", "..........IBIj..", ".........IBIj...", "........IBIj....",
    ".......IBIj.....", "......IBIj......", ".....bBbj.......", "..S.bBbs........", "..sSsBb.........", "...sssS.........",
    "....KsS.........", "...KK..S........", "..KK.....B......", ".KK.............", "Vv..............")
add("staff", ".............Ww.", "...........WWWw.", "..........WWWw..", ".........WWWwW..", "........WWWwW...",
    ".......WWwWW....", "......WWwW......", ".....WPw........", "....BBW.........", "....BB..........", "...PB...........",
    "..BB............", "..P.............", ".s..............", ".S..............", "V...............")
add("bell_staff", ".....sSSSs......", "....s..I..s.....", "...s.I.I.I.s....", "...s..IVI..s....", "...s.I.I.I.s....",
    "....s..I..s.....", "...t.sSsSs.t....", "..sSs..s..sSs...", "..ttt..s..ttt...", ".......w........", "......ww........",
    "......w.........", ".....s..........", ".....s..........", "....s...........", "....t...........")
add("bow", "......iII.......", "......IbbW......", "......bB.W......", ".....bB...W.....", "....bB....W.....",
    "...bB......W....", "...bB......W....", "...sV......W....", "...sV......W....", "...bB......W....", "...bB......W....",
    "....bB....W.....", ".....bB...W.....", "......bB.W......", "......IbbW......", "......iII.......")
add("daggers", "..............I.", "............IIi.", "...........Ii...", "..........Ii....", ".........Ii.....",
    "...I....sIi.....", "...II..KsI......", "...iIIsKK.......", "....iIKKs.......", ".....KKsS.......", "....ssKK........",
    "...sVs.KK.......", "....s...Ii......", ".........II.....", "...........I....")
add("gauntlets", E, E, E, "....tSSSSSSt....", "...tSsSsSsSSt...", "...wWWiIIiWWw...", "...wWiWWWWiWw...", "...wWiWWWWiWw...",
    "...wWWWWWWWWw...", "..ssssssssssss..", "..bBBBBBBBBBBb..", "..cccccccccccc..")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_guard_ice"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "guard_ice_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
