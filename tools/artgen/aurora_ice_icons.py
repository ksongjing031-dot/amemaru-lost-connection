"""オーロラ氷シリーズ（10階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。オーロラの霜氷（緑と紫の帯）・
氷華の花びらとつぼみ・侍従の銀紐・記憶の欠片のどれかが、どの品にも入る（シリーズの印）。仕様書：docs/gear/aurora_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # オーロラの霜氷と帯
    "I": "#D2E4F0", "i": "#98B4CC", "j": "#62809E", "G": "#7FE3B5", "T": "#6FD0D8", "U": "#B08AE8",
    # 氷華の花びら
    "P": "#E8E2F6", "p": "#B8AAD8", "q": "#8270A8",
    # 侍従の銀紐
    "S": "#F4F6F8", "s": "#CAD0D8", "t": "#949CA8",
    # 記憶の欠片
    "W": "#FFFDF4", "w": "#E2E0E8",
    # 夜の色
    "N": "#424E94", "n": "#262E62", "m": "#141838",
    # オーロラの緑と紫の布
    "E": "#4CB29C", "e": "#22645A", "V": "#8866C8", "v": "#4C307C",
    # 白い布
    "H": "#FFFFFF", "h": "#E4E6EC",
    # 暗がり
    "D": "#101418",
}

KIT = IconKit(PAL)
E = "................"
P = "aurora_ice_"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(P + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", ".......P........", "......pPp.......", "......pPp.......", ".....eqpqe......", "....jiIIIIij....",
    "...jiIIGGIIij...", "...iIIIIIIIIi...", "...ssssssssss...", "...iDDDDDDDDi...", "...iIIIUUIIIi...", "...jiIIIIIIij...",
    "....jjiiiijj....")
add("knight_cuirass", E, "pPpP........PpPp", "pPpPjiIIIIijPpPp", ".qpqiIGGIIIiqpq.", "..q.iIIIIIIi.q..", "....iIsSSsIi....",
    "...ssIsSSsIss...", "....iIIUUIIi....", "....ssssssss....", "....pPPPPPPp....", "....qpPPPPpq....", ".....q....q.....")
add("knight_greaves", E, "...ssssssssss...", "...iIIi..iIIi...", "...IGIi..iIGI...", "...pPPp..pPPp...", "...qPPq..qPPq...",
    "...iIIi..iIIi...", "...IUIi..iIUI...", "...iIIi..iIIi...", "...jiij..jiij...")
add("knight_sabatons", E, E, E, "..iIIi..........", "..iIIi..iIIi....", "..IGIi..iIIi....", "..iIIi..IGIi....",
    "..iIIi..iIIi....", "..iIIIpPiIIi....", "..jjjjqpIIIIpP..", "........jjjjqp..")

# ---------------------------------------------------------------- ウィザード
add("wizard_hat", E, E, "......nNNn......", ".....nNNNNn.....", ".....sSSSSs.....", "nnNNNNNNNNNNNNnn", ".s.s.s.s.s.s.s..",
    ".s.s.s.s.s.s.s..", ".s.s.s.s.s.s.s..", ".W.W.W.W.W.W.W..")
add("wizard_robe", E, "...eEEEEEEEEe...", ".eEEEEEEEEEEEEe.", "eEe.EEEEEEEE.eEe", "TET.ETTTTTTE.TET", "TTT.TTTTTTTT.TTT",
    "VTV.ssssssss.VTV", "sss.VVVVVVVV.sss", "..s.vVVVVVVv....", "..W.vVVVVVVv....", "..s.vvvvvvvv....")
add("wizard_legwear", E, "....ssssssss....", "....VVVVVVVV....", "....vVVVVVVv....", "...vVVVVVVVVv...", "...vVVVVVVVVv...",
    "..vVVVVVVVVVVv..", "..nnnnnnnnnnnn..", ".nNNNNNNNNNNNNn.", ".ssssssssssssss.")
add("wizard_shoes", E, E, E, E, E, E, E, E, "..nNNn..........", ".nNsSNn.nNNn....", ".NNNNNNnNsSNn...", ".mmmmmmmNNNNNNn.",
    "........mmmmmmm.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", ".......PP.......", "......pPPp......", ".....pPPPPp.....", "....pPPpPPPp....", "...epPPPPPPpe...",
    "..pPhHHHHHHhPp..", "..pPhDDDDDDhPp..", "..qphDDDDDDhpq..", "...qhDDDDDDhq...", "....hhhhhhhh....")
add("healer_robe", E, "..pPPp....pPPp..", ".pPPPpPPPPpPPPp.", ".qPPqpPPPPpqPPq.", "..qq.hqHHqh.qq..", "..hH.hHssHh.Hh..",
    "..hH.hHHHHh.Hh..", "..sS.ssssss.Ss..", ".....hHHHHh.....", "....hHHHHHHh....", "....hhhhhhhh....")
add("healer_legwear", E, "....ssssssss....", "....hHHHHHHh....", "....hHHHHHHh....", "...hHHHHHHHHh...", "...hHHHHHHHHh...",
    "..hHHHHHHHHHHh..", "..pPPpPPPPpPPp..", "..qPPqPPPPqPPq..", "...q..q..q..q...")
add("healer_shoes", E, E, E, E, E, E, E, E, "..hHHh..........", ".hHpPHh.hHHh....", ".HHHHHHhHpPHh...", ".tttttttHHHHHHh.",
    "........ttttttt.")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", E, "....mnNNNNnm....", "...nNNNNNNNNn...", "..nNiIIWIIiNn...", "..nNDDDDDDDDNnG.", "..nNDDDDDDDDNnGE",
    "..nNDDDDDDDDNnTT", "...nN......NnTT.", "....nnnnnnnnUU..", ".............UV.", "..............V.")
add("archer_jerkin", E, "..nNNn....nNNn..", ".nNNsNNNNNNsNNn.", ".nNNNsIIIIsNNNn.", ".nNNNIsGGsINNNn.", ".nNNNIIssIINNNn.",
    "..nNNIsIIsINNn..", "..nNsIIIIIIsNn..", "..vVVVVVVVVVVv..", "..nNNNNNNNNNNn..", "..nnnnnnnnnnnn..")
add("archer_leggings", E, "...vvvvvvvvvv...", "...nNNn..nNNn...", "...NNNn..nNNN...", "...nNNn..nNNn...", "...iIIi..iIIi...",
    "...iGIi..iIGi...", "...nNNn..nNNn...", "...NNNn..nNNN...", "...nnnn..nnnn...")
add("archer_boots", E, E, "..nNNn..........", "..nNNn..nNNn....", "..sSSs..nNNn....", "..nNNn..sSSs....", "..nNNn..nNNn....",
    "..nNNn..nNNn....", "..nNNNNnnNNn....", "..mmmmmmnNNNNn..", "........mmmmmm..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", E, "....mnNNNNnm....", "...nNNNNNNNNn...", "..nNNNNNNNNNNn..", "..nNDIDIIDIDNn..", "..nNDiDiiDiDNn..",
    "..nIDDDDDDDDIn..", "..nNDDiDDiDDNn..", "..nNNNNNNNNNNn..", "...nNNNNNNNNn...", "....mmmmmmmm....")
add("rogue_garb", E, "..nNNn....nNNn..", ".nNsNNNNNNNNsNn.", ".nNNsNNNNNNsNNn.", ".nNNNsNNNNsNNNn.", ".nNNNNsWWsNNNNn.",
    "..nNNNNssNNNNn..", "..nNNNsNNsNNNn..", "..vVVVVVVVVVVv..", "..nNNNNNNNVNNn..", "..nnnnnnnnVnnn..")
add("rogue_leggings", E, "...vvvvvvvvvv...", "...nNNn..nNNn...", "...NNNn..nNNN...", "...nNNn..nNNn...", "...iIIi..iIIi...",
    "...iUIi..iIUi...", "...iIIi..iIIi...", "...nNNn..nNNn...", "...mmmm..mmmm...")
add("rogue_tabi", E, E, E, E, "..nNNn..........", "..nNNn..nNNn....", "..NNNn..nNNn....", "..nNNn..NNNn....",
    "..nNNNmNnNNn....", "..iiiiiinNNNmN..", "........iiiiii..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, E, E, E, "....Ss....sS....", ".....SssssS.....", "......sSSs......", ".nNNNNsSSsNNNNnS",
    "..mmmmmssmmmmmSs", ".............Ss.", "..............s.")
add("monk_gi", E, "...eEEEEEEEEe...", ".eEEEWEEEEWEEEe.", ".eEEEnWEEWnEEEe.", ".eEEEEnWWnEEEEe.", ".eEEEEEnnEEEEEe.",
    "..eEEEEEnEEEEe..", "..vVVVVVVVVVVv..", "..eEEEEEEEEEEe..", "..nnEEEEEEEEnn..", "..eeeeeeeeeeee..")
add("monk_hakama", E, "...mmmmmmmmmm...", "...vVvVvVvVvV...", "...vVvVvVvVvV...", "..vVvVvVvVvVvV..", "..vVvVvVvVvVvV..",
    ".vVvVvVvVvVvVvV.", ".vVvVvVvVvVvVvV.", ".IIIIIIIIIIIIII.", ".iiiiiiiiiiiiii.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..sSSs..........", ".isIIsi.sSSs....", ".IIIIIIisIIsi...", ".jjjjjjjIIIIIIi.",
    "........jjjjjjj.")

# ---------------------------------------------------------------- 武器
add("sword", ".............Iw.", "............IGj.", "...........IIi..", "..........IUi...", ".........IIi....",
    "........ITi.....", ".......IIi......", "......IGi.......", "...e.eIi........", "...eEEi.........", "....sSe.........",
    "...nN...........", "..nN............", ".pP.............", ".q..............")
add("greatsword", "............IIw.", "...........IGIj.", "..........IIIj..", ".........IUIj...", "........IIIj....",
    ".......ITIj.....", "......IIIj......", ".....IGIj.......", "..e.eIIj........", "..eEEIj..s......", "...eEEsSs.......",
    "....sSnS........", "...nN...s.......", "..nN............", ".pP.............", ".q..............")
add("staff", ".........W......", "......w..W..w...", ".......w.W.w....", "........wWw.....", ".......sIGIs....",
    "........sSs.....", ".......nN.......", "......nN........", ".....sS.........", "....nN..........", "...sS...........",
    "..nN............", ".nN.............", "sS..............")
add("bell_staff", "......eEEEe.....", ".....E.E...E....", "....pPp.p..E....", "....PPP.Pp.E....", "...pPPPpPPpE....",
    "....W...W..E....", "...........E....", "..........hH....", ".........hH.....", "........hH......", ".......eE.......",
    "......eE........", ".....eE.........", "....eE..........", "...sS...........")
add("bow", "......pPP.......", "......qPIs......", "....G.II.s......", "...G.II...s.....", "..U.II....s.....",
    "...II......s....", "...IG......s....", "...sW......s....", "...sW......s....", "...IU......s....", "...II......s....",
    "..U.II....s.....", "...G.II...s.....", "....G.II.s......", "......qPIs......", "......pPP.......")
add("daggers", "..............I.", "............IIi.", "...........IWI..", "..........IWIi..", ".........IWIi...",
    "...I....eIIi....", "...II..seIi.....", "...iWIess.......", "....iIssE.......", ".....sseE.......", "....eess........",
    "...ePe.ss.......", "....q...II......", ".........II.....", "...........I....")
add("gauntlets", E, E, E, "....iIIIWIIi....", "...jIIIIIIIIj...", "...iIsIIIIsIi...", "...iIIsIIsIIi...", "...iIIIssIIIi...",
    "...iIIsIIsIIi...", "..ssssssssssss..", "..nNNNNNNNNNNn..", "..mmmmmmmmmmmm..")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_aurora_ice"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "aurora_ice_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
