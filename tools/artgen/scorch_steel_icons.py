"""灼鋼シリーズ（11階の工房の装備）と、11階のボスのレア「掘削の拳」の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。
12月1日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7と掘削の拳（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。灼鋼（青みの黒と、
赤橙の熱の筋）・真鍮・黒曜石・青い回路・溶岩の核のどれかが、どの品にも入る（シリーズの印）。武器は、手に持つと GeckoLib の立体で、
持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。仕様書：docs/gear/scorch_steel.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 灼鋼
    "K": "#7E7E90", "k": "#4D4D5C", "d": "#2D2D37", "D": "#17171D",
    # 熱（赤橙）・溶岩の核
    "O": "#FFB458", "o": "#E06418", "r": "#8A2408", "M": "#FFE6B0",
    # 真鍮
    "Y": "#FAE6A8", "y": "#D2AC54", "u": "#906C2A",
    # 黒曜石
    "B": "#5A4A78", "b": "#35294C", "x": "#1C1529",
    # 青い回路
    "C": "#9AD8FA", "c": "#3092D4",
    # 煤の布
    "S": "#6C6156", "s": "#463F38", "z": "#2A2622",
    # 赤橙の布
    "E": "#F48C44", "e": "#C8541C", "f": "#8A2E0E",
    # 白い布
    "W": "#FFFEF9", "w": "#E3DDCF", "v": "#BCB4A4",
    # ページ
    "P": "#EEE4C8", "p": "#B8A47C",
    # 火喰いコウモリの翼膜
    "N": "#BA502C", "n": "#82301A",
    # 琥珀のガラス・坑夫の灯
    "G": "#EEA23C", "L": "#FFF0C0",
}

KIT = IconKit(PAL)
E = "................"
P = "scorch_steel_"


def add(name, *rows, prefix=P):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(prefix + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", E, ".......uY.......", "......uyYY......", "......uyy.......", "....dkKKKKkd....", "...dkKKKKKKkd...",
    "...kKKoKKKKKk...", "...kKKKKKoKKk...", "...bxxxxxxxxb...", "...bBDDDDDDBb...", "...bxxxxxxxxb...", "...dkKKyyKKkd...",
    "....dkkkkkkd....")
add("knight_cuirass", E, "bBbB........BbBb", "xbBbdkKKKKkdbBbx", ".xbxkKKKKKKkxbx.", "..x.kKbccbKk.x..", "....kKcCCcKk....",
    "....kKbccbKk....", "....kKKoKKKk....", "....yYyYyYyy....", "....bBBBBBBb....", "....xbBBBBbx....", ".....x....x.....")
add("knight_greaves", E, "...yyyyyyyyyy...", "...kKKk..kKKk...", "...KoKk..kKoK...", "...bBBb..bBBb...", "...xBBx..xBBx...",
    "...kKKk..kKKk...", "...KKKk..kKKK...", "...kKKk..kKKk...", "...dkkd..dkkd...")
add("knight_sabatons", E, E, E, "..kKKk..........", "..kKKk..kKKk....", "..KoKk..kKKk....", "..kKKk..KoKk....",
    "..kKKk..kKKk....", "..kKKKYykKKk....", "..ddddyuKKKKYy..", "........ddddyu..")

# ---------------------------------------------------------------- ウィザード
add("wizard_hat", E, E, "......zSSz......", ".....zSSSSz.....", ".....sSSSSs.....", ".....sSSSSs.....", "....uyGGyGGyu...",
    "....uyGLyGLyu...", "zzsSSSSSSSSSSszz", ".zzzzzzzzzzzzzz.")
add("wizard_robe", E, "...eEEEEEEEEe...", ".sSSSeEEEEeSSSs.", "sSs.SSSSSSSS.sSs", "SSS.SSSyySSS.SSS", "SSS.SSyYYySS.SSS",
    "SSS.ScSyySSc.SSS", "eEe.ScSSSSSc.eEe", "....yyyyyyyy....", "....sSSSSSSs....", "....sSSSSSSs....", "....eEEEEEEe....")
add("wizard_legwear", E, "....yyyyyyyy....", "....SSSSSSSS....", "....sSSSSSSs....", "...sSSSSSSSSs...", "...sSSSSSSSSs...",
    "..sSSSSSSSSSSs..", "..eeeeeeeeeeee..", ".eEEEEEEEEEEEEe.", ".ffffffffffffff.")
add("wizard_shoes", E, E, E, E, E, E, E, E, "..zSSz..........", ".zSyYSz.zSSz....", ".SSSSSSzSyYSz...", ".zzzzzzzSSSSSSz.",
    "........zzzzzzz.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", E, "......wWWw......", ".....wWWWWw.....", "....wWWWWWWw....", "...wWWWyYWWWw...", "...wWWyLLyWWw...",
    "..wWyyyLLyyyWw..", "..wWvDDDDDDvWw..", "..wWvDDDDDDvWw..", "..vwvDDDDDDvwv..", "...vwwwwwwwwv...")
add("healer_robe", E, "..wWWw....wWWw..", ".wWWWwyyyywWWWw.", ".vWWvwWWyWwvWWv.", "..vv.wWWyWw.vv..", "..wW.wWWyWw.Ww..",
    "..wW.wWWyWw.Ww..", "..yY.yyyyyy.Yy..", ".....wWWyWwuy...", "....wWWWyWWwLy..", "....vvvvvvvvuy..")
add("healer_legwear", E, "....yyyyyyyy....", "....wWWWWWWw....", "....wWWWWWWw....", "...wWWWWWWWWw...", "...wWWWWWWWWw...",
    "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", "..yYYYYYYYYYYy..", "..uuuuuuuuuuuu..")
add("healer_shoes", E, E, E, E, E, E, E, E, "..wWWw..........", ".wWyYWw.wWWw....", ".WWWWWWwWyYWw...", ".vvvvvvvWWWWWWw.",
    "........vvvvvvv.")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", E, "....zsSSSSsz....", "...sSSSSSSSSs...", "..sSbBoBBoBSs...", ".nsSDDDDDDDDSsn.", "nNsSDDDDDDDDSsNn",
    "nNnSDDDDDDDDSnNn", ".nN.s......s.Nn.", "..n..zzzzzz..n..")
add("archer_jerkin", E, "..zSSz....zSSz..", ".zSSyBbBbBbySSz.", ".zSSbByBbBbBSSz.", ".zSSoBbyBbBoSSz.", ".zSSbBbBybBbSSz.",
    "..zSBoBbBybBSz..", "..zSbBbBbByBSz..", "..zzzzzzzzzzzz..", "..sSSSSSSSSSSs..", "..ssssssssssss..")
add("archer_leggings", E, "...zzzzzzzzzz...", "...sSSs..sSSs...", "...SSSs..sSSS...", "...sSSs..sSSs...", "...bBob..boBb...",
    "...bBBb..bBBb...", "...sSSs..sSSs...", "...SSSs..sSSS...", "...zzzz..zzzz...")
add("archer_boots", E, E, "..sSSs..........", "..sSSs..sSSs....", "..yYYy..sSSs....", "..sSSs..yYYy....", "..sSSs..sSSs....",
    "..sSSs..sSSs....", "..sSSSSssSSs....", "..zzzzzzsSSSSs..", "........zzzzzz..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", E, "....zsSSSSsz....", "...sSSSSSSSSs...", "..sSSSSSSSSSSs..", "..sSeEEEEEEeSs..", "..sSDDDDDDDDSs..",
    "..yYxbBBBBbxYy..", ".yYyxbBBBBbxyYy.", "..yYsxxxxxxsYy..", "...sSSSSSSSSs...", "....zzzzzzzz....")
add("rogue_garb", E, "..zSSz....zSSz..", ".zSySSSSSSSSySz.", ".zSSySSSSSSySSz.", ".zSSSySSSSySSSz.", ".zSSSSykkySSSSz.",
    "..zSSSSkkSSSSz..", "..zSSSySSySSSz..", "..eEEEEEEEEEEe..", "..zSSSSSSSESSz..", "..zzzzzzzzEzzz..")
add("rogue_leggings", E, "...eeeeeeeeee...", "...sSSs..sSSs...", "...SSSs..sSSS...", "...sSSs..sSSs...", "...kKKk..kKKk...",
    "...KoKk..kKoK...", "...kKKk..kKKk...", "...sSSs..sSSs...", "...zzzz..zzzz...")
add("rogue_tabi", E, E, E, E, "..sSSs..........", "..sSSs..sSSs....", "..SSSs..sSSs....", "..sSSs..SSSs....",
    "..sSSSzSsSSs....", "..kkkkkksSSSzS..", "........kkkkkk..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, E, E, E, E, ".....yYYYYy.....", ".eEEEyYxxYyEEEe.", "..fffyuuuuyfffEe", ".............Ee.",
    "..............e.", "..............e.")
add("monk_gi", E, "...eEEEEEEEEe...", ".eEEEbEEEEbEEEe.", ".eEEEsbEEbsEEEe.", ".eEEEEsbbsEEEEe.", ".eEEEEEsyEEEEEe.",
    "..eEEEEEsEEEEe..", "..zSSSSSSSSSSz..", "..eEEEEEEEEEEe..", "..ffEEEEEEEEff..", "..eeeeeeeeeeee..")
add("monk_hakama", E, "...zzzzzzzzzz...", "...sSsSsSsSsS...", "...sSsSsSsSsS...", "..sSsSsSsSsSsS..", "..sSsSsSsSsSsS..",
    ".sSsSsSsSsSsSsS.", ".sSsSsSsSsSsSsS.", ".EEEEEEEEEEEEEE.", ".eeeeeeeeeeeeee.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..yYYy..........", ".kyKKyk.yYYy....", ".KKKKKKkyKKyk...", ".dddddddKKKKKKk.",
    "........ddddddd.")

# ---------------------------------------------------------------- 武器（手に持つと立体。この絵は持ち物の枠・額縁・地面）
add("sword", ".............Kk.", "............Kok.", "...........Kok..", "..........Kok...", ".........Kok....",
    "........Kok.....", ".......Kok......", "..y...Kok.......", "..yy.yOk........", "...yyOOy........", "....yOyy........",
    "...sS..yy.......", "..sS.....y......", ".yY.............", ".u..............")
add("greatsword", "............KKk.", "...........KoKk.", "..........KoKk..", ".........KoKk.cC", "........KoKk..Cc",
    ".......KoKk.....", "......KoKk......", ".y...KoKk.......", ".yy.yOKk........", "..yyOOOy........", "...yOOyyy.......",
    "...sSyy..yy.....", "..sS.....y......", ".sS.............", "yY..............", "u...............")
add("staff", E, "..C.........O...", E, ".xbbbbbyybbbbbx.", ".bPPPPPyyPPPPPb.", ".bPccPPyyPcPPPb.", ".bPPPcPyyPPccPb.",
    ".bPcPPPyyPPPPPb.", ".bPPccPyyPcPcPb.", ".bPPPPPyyPPPPPb.", ".bpppppyypppppb.", ".xbbbbbOObbbbbx.", E,
    "...O........C...")
add("bell_staff", "....OoOOoOO.....", "...O.......O....", "...yY..O..yY....", "..yYYy.O.yYYy...", "..uyyu.y.uyyu...",
    "...o..yYy..o....", ".......y........", "......kd........", "......kd........", ".....kd.........", ".....eE.........",
    "....eE..........", "....kd..........", "...kd...........", "..yY............", "..u.............")
add("bow", E, ".........yy.....", "........nKkO....", ".......nNK.O....", "......nNK..O....", ".....nNK...O....",
    "......KK...O....", "......sS...O....", "......sSo..O....", "......sS...O....", "......KK...O....", ".....nNK...O....",
    "......nNK..O....", ".......nNK.O....", "........nKkO....", ".........yy.....")
add("daggers", ".........kKk....", "..........KKk...", "...........KKo..", "...........KKo..", "..........kKKo..",
    ".........kKKo...", "........kKKo....", "......kKKoo.....", "....yyyOoy......", ".....ysSy.......", "......sS........",
    "......sS...kK...", ".kK...yY....k...", "..k.............")
add("gauntlets", E, E, "....xbBBBBbx....", "...xbBBOBBBbx...", "...dkKKKKKKkd...", "...kKKKoKKKKk...", "...kKKKoKKKKk...",
    "...kKKKKKKKKk...", ".O.yyyyyyyyyy.x.", "..eEEEEEEEEEe...", ".x.ffffffffff.O.")

# ---------------------------------------------------------------- 11階のボスのレア（掘削の拳）
add("drill_fist", ".......C........", "......kKd.......", "......yKk.......", ".....kKyKd......", ".....dKKyk......",
    "....kKyKKKd.....", "....dKKKyKk.....", "...yyyyyyyyy....", "...dkKKKKKkd....", "...kKcKKKcKk....", "...kKcccccKk....",
    "...kKKKcKKKk....", "...xbbbbbbbx....", "...yYyYyYyYy....", "...xxxxxxxxx....", prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")] + ["drill_fist"]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_scorch_steel"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "scorch_steel_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
