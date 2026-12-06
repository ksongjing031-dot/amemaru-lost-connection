"""鍛鉄シリーズ（12階の工房の装備）と、12階のボスのレア「炉心の槌剣」の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。
12月1日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7と炉心の槌剣（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。鍛鉄（槌目の残る
灰黒の鉄）・銅・冷却材の青・白く焼けた金・工房の革のどれかが、どの品にも入る（シリーズの印）。武器は、手に持つと GeckoLib の
立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。仕様書：docs/gear/forged_iron.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 鍛鉄
    "I": "#8A8A92", "i": "#55555C", "g": "#333338", "D": "#1A1A1C",
    # 銅
    "C": "#ECB088", "c": "#B86A3C", "q": "#7A3E1E",
    # 冷却材の青
    "B": "#C0ECFA", "b": "#46A8D4", "n": "#1E6488",
    # 白く焼けた金（溶けた鉄）
    "O": "#FFC24A", "o": "#E89A2C", "M": "#FFF2C8",
    # 工房の革
    "L": "#966A44", "l": "#644128", "t": "#3A2416",
    # 煤の布
    "S": "#6C655C", "s": "#46413C", "z": "#2A2724",
    # 白い布
    "W": "#FFFFFC", "w": "#E6E2DA", "v": "#C0BCB2",
    # 番犬の牙
    "F": "#FAF6EA", "f": "#CCBC98",
    # 鋳型の砂
    "m": "#A0947E", "k": "#74695A",
    # 火花の色（羽根の矢）
    "E": "#FF9A3C", "e": "#D0501A", "r": "#7A2008",
}

KIT = IconKit(PAL)
E = "................"
P = "forged_iron_"


def add(name, *rows, prefix=P):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(prefix + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", E, "...gIIIIIIg.....", ".....giig.......", "....gccccg......", "....giIIIIig....", "...giIIiIIIig...",
    "...iIIIIIiIIi...", "...iIiIIIIIIi...", "...cDcDcDcDcc...", "...cDcDcDcDcc...", "...iIIIIIIIIi...", "...giicccciig...",
    "....gggggggg....")
add("knight_cuirass", E, "iIgi........igIi", "giIgcgIIIIgcgIig", ".gigiIIiIIIigig.", "..g.iIIccIIi.g..", "....iIcBbcIi....",
    "....iIcbncIi....", "....iIIccIIi....", "....cCcCcCcc....", "....iIiIIiIi....", "....giIIIIig....", ".....g....g.....")
add("knight_greaves", E, "...cccccccccc...", "...iIIi..iIIi...", "...IiIi..iIiI...", "...cCCc..cCCc...", "...cqqc..cqqc...",
    "...iIIi..iIIi...", "...IIIi..iIII...", "...iIIi..iIIi...", "...giig..giig...")
add("knight_sabatons", E, E, E, "..iIIi..........", "..iIIi..iIIi....", "..IiIi..iIIi....", "..iIIi..IiIi....",
    "..iIIi..iIIi....", "..iIIICciIIi....", "..ggggcqIIIICc..", "........ggggcq..")

# ---------------------------------------------------------------- ウィザード（鋳物師）
add("wizard_hat", E, ".....zSSSSz.....", ".....sSSSSs.....", ".....sSSSSs.....", ".....sSSSSs.....", ".....sSmmSs.....",
    ".....sSmkSs.....", "....cCccccCc....", "....sSSSSSSs....", "zzsSSSSSSSSSSszz", ".zzzzzzzzzzzzzz.")
add("wizard_robe", E, "...sSSSSSSSSs...", ".sSSSlLLLLlSSSs.", "sSs.SlLLLLlS.sSs", "SSS.SlLCcLlS.SSS", "SSS.SlLLLLlS.SSS",
    "SSS.SlLcCLlS.SSS", "lLl.SlLLLLlS.lLl", "....cccccccc....", "....sSlLLlSbBb..", "....sSlLLlSnbn..", "....zSSSSSSz....")
add("wizard_legwear", E, "....cccccccc....", "....SSSSSSSS....", "....sSSSSSSs....", "...sSSSSSSSSs...", "...sSSSSSSSSs...",
    "..sSSSSSSSSSSs..", "..sssssssssssss.", ".zszszszszszszs.", ".zzzzzzzzzzzzzz.")
add("wizard_shoes", E, E, E, E, E, E, E, E, "..tLLt..........", ".tLcCLt.tLLt....", ".LLLLLLtLcCLt...", ".ttttttlLLLLLLt.",
    "........ttttttt.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", E, "......wWWw......", ".....wWWWWw.....", "....wWWWWWWw....", "...wWWWbBWWWw...", "...wccCbBCccw...",
    "..wWWWWccWWWWw..", "..wWvDDDDDDvWw..", "..wWvDDDDDDvWw..", "..vwvDDDDDDvwv..", "...vwwwwwwwwv...")
add("healer_robe", E, "..wWWw....wWWw..", ".wWWWwccccwWWWw.", ".vWWvwlWWWwvWWv.", "..vv.wbLWWw.vv..", "..wW.wWbLWw.Ww..",
    "..wW.wWWbLw.Ww..", "..cC.cccccl.Cc..", ".....wWWWWw.....", "....wWWWWWWw....", "....vvvvvvvv....")
add("healer_legwear", E, "....cccccccc....", "....wWWWWWWw....", "....wWWWWWWw....", "...wWWWWWWWWw...", "...wWWWWWWWWw...",
    "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", "..cCCCCCCCCCCc..", "..qqqqqqqqqqqq..")
add("healer_shoes", E, E, E, E, E, E, E, E, "..wWWw..........", ".wWcCWw.wWWw....", ".WWWWWWwWcCWw...", ".vvvvvvvWWWWWWw.",
    "........vvvvvvv.")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", E, "....tlLLLLlt....", "...lLLLLLLLLl...", "..lLLLLLLLLLLl..", ".tlFfFfFfFfFflt.", "tlL.f.f.f.f.fLlt",
    "tlLDDDDDDDDDDLlt", ".tl.DDDDDDDD.lt.", "..t..tttttt..t..")
add("archer_jerkin", E, "..tLLt....tLLt..", ".tLLcIlLLlIcLLt.", ".tLLlcLLIlLLLLt.", ".tLIlLcLLlLILLt.", ".tLLlLLcIlLLLLt.",
    "..tLIlLlcLlILt..", "..tLLlLLLcLLLt..", "..tttttttttttt..", "..sSSSSSSSSSSs..", "..ssssssssssss..")
add("archer_leggings", E, "...tttttttttt...", "...lLLl..lLLl...", "...LLLl..lLLL...", "...lLLl..lLLl...", "...iIIi..iIIi...",
    "...gIIg..gIIg...", "...lLLl..lLLl...", "...LLLl..lLLL...", "...tttt..tttt...")
add("archer_boots", E, E, "..lLLl..........", "..lLLl..lLLl....", "..cCCc..lLLl....", "..lLLl..cCCc....", "..lLLl..lLLl....",
    "..lLLl..lLLl....", "..lLLLLllLLl....", "..ttttttlLLLLl..", "........tttttt..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", E, "....zsSSSSsz....", "...sSSSSSSSSs...", "..sSSSSSSSSSSs..", "..cCnbBccBbncC..", "..cqnbbccbbnqc..",
    "..sSSSSSSSSSSs..", "..zsSSSSSSSSsz..", "...zSsSsSsSsz...", "....zzzzzzzz....")
add("rogue_garb", E, "..zSSz....zSSz..", ".zScSSSSSSSScSz.", ".zSScSSSSSScSSz.", ".zSSScSSSScSSSz.", ".zSSSSclLcSSSSz.",
    "..zSSSlLLlSSSz..", "..zSSSlLLlSSSz..", "..llllllllllll..", "..zSSSlLLlSSSz..", "..zzzzzzzzzzzz..")
add("rogue_leggings", E, "...llllllllll...", "...sSSs..sSSs...", "...SSSs..sSSS...", "...sSSs..sSSs...", "...iIIi..iIIi...",
    "...IiIi..iIiI...", "...iIIi..iIIi...", "...sSSs..sSSs...", "...zzzz..zzzz...")
add("rogue_tabi", E, E, E, E, "..sSSs..........", "..sSSs..sSSs....", "..SSSs..sSSs....", "..sSSs..SSSs....",
    "..sSSSzSsSSs....", "..iiiiiisSSSzS..", "........iiiiii..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, E, E, E, E, ".....wgIIgw.....", ".wWWWwIIIIwWWWw.", "..vvvvwiiwvvvWw.", ".............Ww.",
    "..............w.", "..............w.")
add("monk_gi", E, "...sSSSSSSSSs...", ".sSSSwSSSSwSSSs.", ".sSSSswSSwsSSSs.", ".sSSSSswwsSSSSs.", ".sSSSSSswSSSSSs.",
    "..sSSSSSsSSSSs..", "..tlLLLLLLLLlt..", "..sSSSSSSSSSSs..", "..iISSSSSSSSIi..", "..ssssssssssss..")
add("monk_hakama", E, "...zzzzzzzzzz...", "...sSsSsSsSsS...", "...sSsSsSsSsS...", "..sSsSsSsSsSsS..", "..sSsSsSsSsSsS..",
    ".sSsSsSsSsSsSsS.", ".sSsSsSsSsSsSsS.", ".cCCCCCCCCCCCCc.", ".qqqqqqqqqqqqqq.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..cCCc..........", ".icIIci.cCCc....", ".IIIIIIicIIci...", ".gggggggIIIIIIi.",
    "........ggggggg.")

# ---------------------------------------------------------------- 武器（手に持つと立体。この絵は持ち物の枠・額縁・地面）
add("sword", ".............Ii.", "............IMi.", "...........IMi..", "..........IMi...", ".........IMi....",
    "...i....IMi.....", "..iIi..IMi......", "...i..IMi.......", ".gIIIIMi.i......", "..gIIIi.iIi.....", "....gIgg.i......",
    "...lL..gg.......", "..lL............", ".cC.............", ".q..............")
add("greatsword", "............IIi.", "...........IMIi.", "..........IMIi..", ".........IMIi.O.", "..gIi...IMIi.O.O",
    "..iIIi.IMIi...O.", "...gi.IMIi......", "gIIIIIMIi.......", ".gIIIIIi........", "..gIIIgg..iIi...", "...giggg..giIi..",
    "...lLgg....gi...", "..lL............", ".lL.............", "cC..............", "q...............")
add("staff", "......gIIg......", ".....gOOMOg.....", "......gIIg..O...", "......O.........", ".giiiiicciiiiig.",
    ".iCCCCCccCCCCCi.", ".iCooCCccCoCCCi.", ".iCCCoCccCCooCi.", ".iCoCCCccCCCCCi.", ".iCCooCccCoCoCi.", ".iCCCCCccCCCCCi.",
    ".icccccccccccci.", ".giiiiibbiiiiig.", E, "...O........O...")
add("bell_staff", "....b..cCc..b...", "......cBbBc.....", "...b..cbBbc..b..", "......cBbBc.....", "...iI.ccCcc.iI..",
    "..iIIi..c..iIIi.", "..gbbg..c..gbbg.", "......gi........", "......gi........", ".....gi.........", ".....lL.........",
    "....lL..........", "....gi..........", "...gi...........", "..cC............", "..q.............")
add("bow", E, ".........cc.....", "........gIiO....", ".......gIi.O....", "......gIi..O....", ".....cCc...O....",
    ".....CqC...O....", "......lL...O....", "......lLM..O....", "......lL...O....", ".....cCc...O....", ".....CqC...O....",
    "......gIi..O....", ".......gIi.O....", "........gIiO....", ".........cc.....")
add("daggers", ".........iIi....", "..........IIi...", "..........FIIM..", "..........FIIM..", ".........fFIIM..",
    ".........FIIM...", "........fIIM....", "......iIIMM.....", "....FiiiIMf.....", ".....ilLi..M....", "......lL........",
    "......lL...M....", ".O....cC....O...", "..M.............")
add("gauntlets", E, E, "....gIIIIIIg....", "...gIIIIIIIIg...", "...iIIoOOoIIi...", "...iIiIIIIiIi...", "...iIIIiIIIIi...",
    "...iIIIIIIiIi...", ".O.cccccccccc.M.", "..lLtLLtLLtLl...", ".M.tLLtLLtLLt.O.")

# ---------------------------------------------------------------- 12階のボスのレア（炉心の槌剣）
add("core_hammer_sword", "...........IIi..", "..........IoIi..", ".........IoIi...", "........IoIi....", ".......IoMi.....",
    "......IoIi......", ".giI.IoIi.......", ".gIIgoIi........", "gIIcOOcIg.......", ".gIcMOcIIg......", "..gIIccIIIg.....",
    "...gIIgIIg......", "....lLgig.......", "...lL..g........", "..cC............", "..q.............", prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")] + ["core_hammer_sword"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_forged_iron"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "forged_iron_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
