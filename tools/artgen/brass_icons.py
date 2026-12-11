"""真鍮シリーズ（5階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。真鍮・暗い鋼・
レンズ・ぜんまい・翠の核片のどれかが、どの品にも入る（シリーズの印）。仕様書：docs/gear/brass.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 真鍮
    "S": "#F2DC98", "s": "#C4A248", "t": "#7E6222",
    # 暗い鋼
    "I": "#767E8A", "i": "#474D57", "j": "#2A2E35",
    # レンズ
    "L": "#EEF9FF", "l": "#8CC2DA", "e": "#3E7698",
    # 翠の核片
    "J": "#86E2AE", "g": "#26A06C",
    # 炭色の布
    "C": "#5B6169", "c": "#393D43", "d": "#202226",
    # 白い布
    "W": "#FFFFFF", "w": "#D4D0C7", "x": "#A29E95",
    # 革
    "R": "#92684A", "r": "#60402E", "k": "#352218",
    # 暗がり
    "D": "#101214",
}

KIT = IconKit(PAL)
E = "................"
P = "brass_"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(P + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", E, ".......st.......", ".....iIsIi......", "....iIIsIIi.....", "...iSSSSSSSSi...", "..t.SsjLLjsS.t..",
    "..s.SsjlljsS.s..", "..t.SsSjjSsS.t..", "...iSSSSSSSSi...", "...itststststi..", "....iSSSSSSi....", ".....jjjjjj.....")
add("knight_cuirass", E, "SSSs.iIIIIi.sSSS", "SsSs.iIIIIi.sSsS", "tttt.SSSSSS.tttt", "SsSsiSsSSsSiSsSs", "sSsSiSsJJsSiSsSs",
    "tttt.SsJJsS.tttt", ".....SSSSSS.....", "....iSSSSSSi....", "...jjjjSSjjjj...", "...SsS.ii.SsS...", "...tst.ii.tst...",
    "......ijji......")
add("knight_greaves", E, "...jjjjjjjjjj...", "...iIIi..iIIi...", "...IIIi..iIII...", "...iIIi..iIIi...", "...SsSs..sSsS...",
    "...StSs..sStS...", "...iIIi..iIIi...", "...StSt..tStS...", "...tStS..StSt...", "...iIIi..iIIi...", "...jjjj..jjjj...")
add("knight_sabatons", E, E, E, "..iIIi..........", "..iIIi..iIIi....", "..IIIi..iIIi....", "..iIIi..IIIi....",
    "..iIIi..iIIi....", "..iIIISsiIIi....", "..jjjjttIIIISs..", "........jjjjtt..")

# ---------------------------------------------------------------- ウィザード
add("wizard_hat", E, "....dcCCCCcd....", "...dcCCCCCCcd...", "..sSSSSSSSSSSs..", "..cCsDDDDDDsCc..", "..cCsSlLSDDsCc..",
    "..cCsSSSDDDsCc..", "..cCsDDDDDDsCc..", ".dcCCsDDDDsCCcd.", ".dcCCCssssCCCcd.", "..dcccccccccd...")
add("wizard_robe", E, "...cCCCCCCCCc...", "..cCCCCCCCCCCc..", ".cCCCCCCCCCCCCc.", ".sSSSSSSSSSSSSs.", ".cCCCCSSSSCCCCc.",
    ".cCCCCSlLSCCCCc.", "..cCCCSLlSCCCc..", "..cCCCSSSSCCCc..", "..cCCCCsSCCCCc..", "..jjjjjsSjjjjj..", "..cCCCCtSCCCCc..",
    "..cCCCCsSCCCCc..", "..dcccccccccdd..")
add("wizard_legwear", E, "....jjjjjjjj....", "....cCCCCCCc....", "....cCCCCCCc....", "...cCCCCCCCCc...", "...cCCCCCCCCc...",
    "..cCCCCCCCCCCc..", "..cCCCCCCCCCCc..", ".cCCCCCCCCCCCCc.", ".sSSSSSSSSSSSSs.", ".tttttttttttttt.")
add("wizard_shoes", E, E, E, E, E, E, E, "..cCCc..........", ".cCCICc.cCCc....", ".CCCCCCcCICCc...", ".dddddddCCCCCCc.",
    "........ddddddd.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", "......sLLs......", "....wWsllsWw....", "...wWWWsWWWWw...", "..sSSSSSSSSSSs..", "..wWWDDDDDDWWw..",
    "..wWDDDDDDDDWw..", "..wWDDDDDDDDWw..", "..wWDDDDDDDDWw..", ".wWWwDDDDDDwWWw.", ".wWWWwwwwwwWWWw.", "..xwwwwwwwwwwx..")
add("healer_robe", E, "...cCCCCCCCCc...", "..wWWWWWWWWWWw..", ".wWWWSWWWWSWWWw.", ".wWWWWWWWWWWWWw.", ".wWWWSWWWWSWWWw.",
    ".wWWWWWWWWWWWWw.", "..wWWSWWWWSWWw..", "..kkkkkkkkkkkk..", "..RrWWWWWWWsRr..", "..rrWWWWWWWtrr..", "..xwwwwwwwwwwx..")
add("healer_legwear", E, "....kkkkkkkk....", "....wWWWWWWw....", "....wWWWWWWw....", "...wWWWWWWWWw...", "...wWWWWWWWWw...",
    "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", ".wWWWWWWWWWWWWw.", ".cCCCCCCCCCCCCc.", ".dddddddddddddd.")
add("healer_shoes", E, E, E, E, E, E, E, "..rRRr..........", ".rRRsRr.rRRr....", ".RRRRRRrRsRRr...", ".kkkkkkkRRRRRRr.",
    "........kkkkkkk.")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", E, ".....rRRRRr.....", "....rRRRRRRr....", "...rRRRRRRRRr...", "..kSSSkkkkSSSk..", "..SlLSkkkkSlLS..",
    "..SSSS....SSSS..", "...rk......kr...", "...k........k...")
add("archer_jerkin", "...........Ii...", "..rRRr...rSSSs..", ".rRRRRRRRStSSs..", ".rRRRRRRkRRRRr..", ".rRRRRRkRRRRRr..",
    ".rRRRRJRRRRRRr..", ".rRRRkRRRRRRRr..", "..rRkRRRRRRRr...", "..kkkkkkkkkkk...", "..rRRRRRRRRRr...", "..rrrrrrrrrrr...")
add("archer_leggings", E, "...jjjjjjjjjj...", "...cCCc..cCCc...", "...CCCc..cCCC...", "...cCCc..cCCc...", "...SsSs..sSsS...",
    "...tttt..tttt...", "...cCCc..cCCc...", "...CCCc..cCCC...", "...cCCc..cCCc...", "...dddd..dddd...")
add("archer_boots", E, E, "..rRRr..........", "..rRRS..rRRr....", "..rRRr..rRRS....", "..RRRS..rRRr....", "..rRRr..RRRS....",
    "..rRRS..rRRr....", "..rRRRRrrRRS....", "..kkkkkkrRRRRr..", "........kkkkkk..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", E, "....dcCCCCcd....", "...dcCCCCCCcd...", "..dcSSSSSSSScd..", "..cSSiLSSiLSSc..", "..cSSlLSSlLSSc..",
    "..cStttttttSc...", "..cSSSSSSSSSSc..", "..cSSsSSSSsSSc..", "...cSSSSSSSSc...", "....dcCCCCcd....")
add("rogue_garb", E, "...cCCCCCCCCc...", "..cCCCCCCCCSCc..", ".cCCCCCCCCSICCc.", ".cCCCCCCCSCCCCc.", ".cCCCCCCSICCCCc.",
    ".cCCCCCSCCCCCCc.", "..cCCCSICCCCCc..", "..jjjjjjjjjjjj..", "..cCCSCCCCCCCc..", "..cCSCCCCCCCCc..", "..dddddddddddd..")
add("rogue_leggings", E, "...dddddddddd...", "...cCCc..cCCc...", "...CCCc..cCCC...", "...cCCc..cCCc...", "...SsSs..sSsS...",
    "...tttt..tttt...", "...SsSs..sSsS...", "...cCCc..cCCc...", "...CCCc..cCCC...", "...dddd..dddd...")
add("rogue_tabi", E, E, E, E, "..cCCc..........", "..cCCc..cCCc....", "..CCCc..cCCc....", "..cCCc..CCCc....",
    "..cCCCdCcCCc....", "..iiiiiicCCCdC..", "........iiiiii..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, E, E, E, E, E, "..cCCSSSSSSCCc..", ".cCCCStJJtSCCCcC", "..dccSSSSSScdcCd", "..............cC",
    "..............Cc", "..............d.")
add("monk_gi", E, ".SSs..wWWw..ww..", ".StSwWWcWcWWWww.", ".SSSWWWWccWWWWw.", ".wWWWWWWcWWWWWw.", ".wWWWWWWcWWWWWw.",
    ".sSsWWWWcWWWsSs.", ".tStcCCCCCCCtSt.", "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", "..xwwwwwwwwwwx..")
add("monk_hakama", E, "...dddddddddd...", "...cCcCcCcCcC...", "...cCcCcCcCcC...", "..cCcCcCcCcCcC..", "..cCcCcCcCcCcC..",
    ".cCcCcCcCcCcCcC.", ".cCcCcCcCcCcCcC.", ".sSSSSSSSSSSSSs.", ".tttttttttttttt.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..cCCc..........", ".icIIci.cCCc....", ".IIIIIIicIIci...", ".jjjjjjjIIIIIIi.",
    "........jjjjjjj.")

# ---------------------------------------------------------------- 武器
add("sword", ".............Ii.", "............ISi.", "...........ISi..", "..........ISi...", ".........ISi....",
    "........ISi.....", ".......ISi......", "......ISi.......", "..s..ISi........", "..Ss.Ii.........", "...SLSs.........",
    "....rSS.........", "...rR..s........", "..rR............", ".sr.............", ".S..............")
add("greatsword", "............IIi.", "...........IISi.", "..........IISi..", ".........ISSi...", "........ISsi....",
    ".......IStI.....", "......ISsI......", ".....ISti.......", "..t.ISsi........", "..StSIi.........", "...SStS.........",
    "....rSS.........", "...rR..t........", "..rR............", ".Sr.............", "Jg..............")
add("staff", "..........LlL...", ".........SSSSS..", ".........StStS..", ".........SJSJS..", ".........SSSSS..",
    "..........sSs...", "..........iI....", ".........iI.....", "........sS......", ".......iI.......", "......cC........",
    ".....cC.........", "....iI..........", "...iI...........", "..sS............")
add("bell_staff", "........SSSSSSS.", "........S.sSs.S.", "........t.SSS.t.", "........S.SSS.S.", "........t.sLs.t.",
    "........SSSSSSS.", "...........iI...", "..........iI....", ".........sS.....", "........iI......", ".......wW.......",
    "......wW........", ".....iI.........", "....iI..........", "...sS...........")
add("bow", "........sS......", ".......iIx......", "......tt.x......", ".....iI...x.....", "....iI....x.....",
    "....sS.....x....", "...iI......x....", "...rRJ.....x....", "...rRJ.....x....", "...iI......x....", "....sS.....x....",
    "....iI....x.....", ".....iI...x.....", "......tt.x......", ".......iIx......", "........sS......")
add("daggers", ".............I..", "............II..", "...........IsI..", "..........IsI...", ".........IsI....",
    "...I....SsI.....", "...II..tSI......", "...IsI.St.......", "....IsSt........", ".....tSt........", "....JtSt........",
    "...Jgt.tS.......", "....t...Is......", ".........II.....", "..........I.....")
add("gauntlets", E, E, E, "....tSSSSSSt....", "...tSsStSsSSt...", "...iIIIIIIIIi...", "...iIIILlIIIii..", "...iIIIllIIIii..",
    "...SSSSSSSSSS...", "...iIIIIIIIIi...", "..StStStStStSt..", "..tStStStStStS..", "...jjjjjjjjjj...")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_brass"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "brass_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
