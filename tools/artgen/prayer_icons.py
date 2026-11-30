"""祈り石シリーズ（4階の工房の装備）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。乳白色の祈り石・金・
藤色の歌声の結晶・葡萄色・金のたてがみのどれかが、どの品にも入る（シリーズの印）。仕様書：docs/gear/prayer.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 祈り石
    "M": "#FBF7F2", "m": "#DCD0C6", "n": "#A2928A", "N": "#80706A",
    # 金
    "G": "#EECB78", "g": "#B68E3A", "o": "#6E521A",
    # 歌声の結晶（藤色）
    "V": "#E2DCFA", "v": "#A49ADB", "u": "#665E9E",
    # 葡萄色
    "P": "#94507C", "p": "#5E2C4E", "q": "#301628",
    # 白い布
    "W": "#FFFFFF", "w": "#D8D3CA", "x": "#A8A29A",
    # 聖獣のたてがみ
    "Y": "#F0D68A", "y": "#C9A046", "z": "#8A6420",
    # 甲虫の結晶殻
    "B": "#5DB4A6", "b": "#2B766E", "c": "#16403F",
    # 革
    "L": "#AE6E4A", "l": "#78462E", "k": "#422418",
    # 暗がり
    "D": "#1A1416",
}

KIT = IconKit(PAL)
E = "................"
P = "prayer_stone_"


def add(name, *rows):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(P + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト
add("knight_helm", ".......V........", "...GGGGGGGGGG...", "...G........G...", "...G.mMMMMm.G...", "...GmMMMMMMmGY..",
    "...mMMMvMMMMmY..", "...mMMMMMMMMmy..", "...nDDDDDDDDny..", "...nmMMMMMMmnz..", "...NnmmmmmmnN...", "....NnnnnnnN....")
add("knight_cuirass", E, "..mMMm....mMMm..", ".mMMMMmMMmMMMMm.", ".GGGGGmMMmGGGGG.", "..nMMGGGGGGMMn..", "..nMMGvvvvGMMn..",
    "..nMMGvVvvGMMn..", "..nMMGvvvvGMMn..", "..nMMMMMMMMMMn..", "..GGGGGGGGGGGG..", "...pPPPPPPPPp...", "...pGpGpGpGpp...",
    "...pGGGGGGGGp...", "...GGGGGGGGGG...")
add("knight_greaves", E, "...mMMm..mMMm...", "...MMMm..mMMM...", "...mMMm..mMMm...", "...mMGm..mGMm...", "...GGGG..GGGG...",
    "...GvGG..GGvG...", "...GGGG..GGGG...", "...mMMm..mMMm...", "...MMMm..mMMM...", "...nmmn..nmmn...", "...NnnN..NnnN...")
add("knight_sabatons", E, E, E, "..mMMm..........", "..mMMm..mMMm....", "..MMMm..mMMm....", "..mMMm..MMMm....",
    "..mMMm..mMMm....", "..mMMMGgmMMm....", "..NNNNooMMMMGg..", "........NNNNoo..")

# ---------------------------------------------------------------- ウィザード
add("wizard_hat", E, "..GGGGGVGGGGG...", "..G.........G...", "..G.pPPPPPp.G...", "..GpPPPPPPPpG...", "..pPPwwwwwPPp...",
    "..pPwDDDDDwPp...", "..pPwDDDDDwPp...", "..pPwDDDDDwPp...", "..qpPwDDDwPpq...", "...qpPPPPPpq....")
add("wizard_robe", E, "...pWWWWWWWWp...", "..pPWPPvPPWPp...", ".pPPWPPPPPPWPPp.", ".pPPWPPPPPPWPPp.", ".pPPWPPPPPPWPPp.",
    "..pPWGGGGGGWPp..", "..pPWPPPPPPWPp..", "..pPGPPPPPPGPp..", "..pPGPPPPPPGPp..", "..pPPPPPPPPPPp..", "..qGpGpGpGpGpq..",
    "..qGGGGGGGGGGq..")
add("wizard_legwear", E, "....GGGGGGGG....", "....pPPPPPPp....", "....pPPPPPPp....", "...pPPPPPPPPp...", "...pPPPPPPPPp...",
    "..pPPPPPPPPPPp..", "..pPPPPPPPPPPp..", ".pGpGpGpGpGpGpG.", ".GGGGGGGGGGGGGG.")
add("wizard_shoes", E, E, E, E, E, E, E, "..wWWw..........", ".wWWGWw.wWWw....", ".WWWWWWwWGWWw...", ".xxxxxxxWWWWWWw.",
    "........xxxxxxx.")

# ---------------------------------------------------------------- ヒーラー
add("healer_hood", E, "....wWWWWWWw....", "...wWWWWWWWWw...", "..wGGGGGGGGGGw..", "..wWWWWvWWWWWw..", "..wWDDDvDDDDWw..",
    "..wWDDDDDDDDWw..", "..wWDDDDDDDDWw..", ".wWWwDDDDDDwWWw.", ".wWWWwwwwwwWWWw.", "..xwwwwwwwwwwx..")
add("healer_robe", E, "...wWWWWWWWWw...", "..wWWWWWWWWWWw..", ".wWWWWWWWWWWWWw.", ".YyYyYyYyYyYyYy.", ".wWWvWWvWWvWWWw.",
    "..wWWWWWWWWWWw..", "..wGGGGGGGGGGw..", "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", "..xvvvvvvvvvvx..")
add("healer_legwear", E, "....GGGGGGGG....", "....wWWWWWWw....", "....wWWWWWWw....", "...wWWWWWWWWw...", "...wWWWWWWWWw...",
    "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", ".wWWWWWWWWWWWWw.", ".vvvvvvvvvvvvvv.", ".uuuuuuuuuuuuuu.")
add("healer_shoes", E, E, E, E, E, E, E, "..GgGg..........", "..wWWw..GgGg....", ".wWWWWw.wWWw....", ".WWWWWWwWWWWw...",
    ".xxxxxxxWWWWWw..", "........xxxxxx..")

# ---------------------------------------------------------------- アーチャー
add("archer_cap", "......YYYY......", ".....YyYYyY.....", ".....lLLLLl.....", "....lLLLLLLlz...", "...lLLLLLLLLlz..",
    "...MMMMMMMMMMy..", "...mmmmmmmmmmy..", "...lD......Dl...", "...k........k...")
add("archer_jerkin", "...........vv...", "..lLLl...lMMMm..", ".lLLLLLLLmMMMMm.", ".lLLbBBBBbLnmmn.", ".lLLbBvBBbLLLl..",
    ".lLLbBBBBbLLLl..", ".lLLbBBBBbLLLl..", "..lLLLLLLLLLl...", "..kkkkkkkkkkk...", "..lLLLLLLLLLl...", "..lllllllllll...")
add("archer_leggings", E, "...kkkkkkkkkk...", "...lLLl..lLLl...", "...LLLl..lLLL...", "...lLLl..lLLl...", "...MMMm..mMMM...",
    "...mmmn..nmmm...", "...lLLl..lLLl...", "...LLLl..lLLL...", "...lLLl..lLLl...", "...kkkk..kkkk...")
add("archer_boots", E, E, "..YyYy..........", "..lLLl..YyYy....", "..lLLl..lLLl....", "..LLLl..lLLl....", "..lLLl..LLLl....",
    "..lLLl..lLLl....", "..lLLLLllLLl....", "..kkkkkklLLLLl..", "........kkkkkk..")

# ---------------------------------------------------------------- ローグ
add("rogue_mask", E, "....qpPPPPpq....", "...qpPPPPPPpq...", "..qpPPPPPPPPpq..", "..pPPDDDDDDPPp..", "..pPDWDDDDWDPp..",
    "..pPMMMMMMMMPp..", "..pPMGGGGGGMPp..", "..pPMMMMMMMMPp..", "...pPmmmmmmPp...", "....qpPPPPpq....")
add("rogue_garb", E, "...pPPPPPPPPp...", "..pPPPPPPPPWPp..", ".pPPPPPPPPWPPPp.", ".pPPPPPPPWPPPPp.", ".pPPPPPPWPPPPPp.",
    ".pPPPPPvPPPPPPp.", "..pPPPWPPPPPPp..", "..GGGGGGGGGGGG..", "..pPPWPPPPPPPp..", "..pPWPPPPPPPPp..", "..qqqqqqqqqqqq..")
add("rogue_leggings", E, "...qqqqqqqqqq...", "...pPPp..pPPp...", "...PPPp..pPPP...", "...pPPp..pPPp...", "...pPPp..pPPp...",
    "...wWWw..wWWw...", "...WwWw..wWwW...", "...wWWw..wWWw...", "...pPPp..pPPp...", "...qqqq..qqqq...")
add("rogue_tabi", E, E, E, E, "..pPPp..........", "..pPPp..pPPp....", "..PPPp..pPPp....", "..pPPp..PPPp....",
    "..pPPPqPpPPp....", "..mmmmmmpPPPqP..", "........mmmmmm..")

# ---------------------------------------------------------------- モンク
add("monk_headband", E, E, E, E, E, E, "..wWWWMMMMWWWw..", ".wWWWWMGGMWWWWwY", "..xwwwMMMMwwwxyY", "..............yY",
    "..............Yy", "..............z.")
add("monk_gi", E, ".YyY..wWWw..YyY.", ".wWWwvWWWWvwWWw.", ".wWWWpvWWvpWWWw.", ".wWWWWpvvpWWWWw.", ".wWWWWWpVWWWWWw.",
    "..wWWWWWpWWWWw..", "..pPPPPPPPPPPp..", "..wWWWWWWWWWWw..", "..wWWWWWWWWWWw..", "..xwwwwwwwwwwx..")
add("monk_hakama", E, "...qqqqqqqqqq...", "...pPpPpPpPpP...", "...pPpPpPpPpP...", "..pPpPpPpPpPpP..", "..pPpPpPpPpPpP..",
    ".pPpPpPpPpPpPpP.", ".pPpPpPpPpPpPpP.", ".pGpGpGpGpGpGpG.", ".GGGGGGGGGGGGGG.")
add("monk_sandals", E, E, E, E, E, E, E, E, "..pPPp..........", ".mpMMpm.pPPp....", ".MMMMMMmpMMpm...", ".nnnnnnnMMMMMMm.",
    "........nnnnnnn.")

# ---------------------------------------------------------------- 武器
add("sword", ".............MN.", "............MmN.", "...........MGm..", "..........MGm...", ".........MGm....",
    "........MGm.....", ".......MGm......", "......MGm.......", "..g..MGm........", "..Gg.Mm.........", "...GvGg.........",
    "....pGG.........", "...pP..g........", "..pP............", ".vp.............", ".V..............")
add("greatsword", "............MMN.", "...........MMmN.", "..........MMmN..", ".........MMmN...", "........MMGN....",
    ".......MMvG.....", "......MvVG......", ".....MGvG.......", "..g.MMGm........", "..GgnMm.........", "...GGGg.........",
    "....pGG.........", "...pP..g........", "..pP............", ".gp.............", "Yy..............")
add("staff", "..........GGGGG.", "..........G.v.G.", "..........GvVvG.", "..........G.v.G.", "..........GGGGG.",
    "............gm..", "...........mM...", "..........mM....", ".........mM.....", "........gG......", ".......pP.......",
    "......pP........", ".....mM.........", "....mM..........", "...gG...........")
add("bell_staff", "...........V....", "..........GGG...", ".........GGGGG..", ".........m.v.m..", ".........mvVvm..",
    ".........MMMMM..", "........y.gm..y.", "........Y.mM..Y.", "..........mM....", ".........gG.....", "........wW......",
    ".......wW.......", "......mM........", ".....mM.........", "....gG..........")
add("bow", "........gY......", ".......mMw......", "......mM.w......", ".....mM...w.....", "....mM....w.....",
    "....gG.....w....", "...mM......w....", "...pPv.....w....", "...pPv.....w....", "...mM......w....", "....gG.....w....",
    "....mM....w.....", ".....mM...w.....", "......mM.w......", ".......mMw......", "........gY......")
add("daggers", ".............M..", "............MM..", "...........MmM..", "..........MmM...", ".........MmM....",
    "...M....vmM.....", "...MM..gvM......", "...MmM.Gg.......", "....MmGg........", ".....gGv........", "....vpPg........",
    "...vVp.gG.......", "....p...Mm......", ".........MM.....", "..........M.....")
add("gauntlets", E, E, E, "....nMMMMMMn....", "...nMmMmMmMMn...", "...pPPPPPPPPp...", "...pPPPvVPPPpp..", "...pPPPvvPPPpp..",
    "...GGGGGGGGGG...", "...pPPPPPPPPp...", "..YyYyYyYyYyYy..", "..YYyYYyYYyYYy..", "...zzzzzzzzzz...")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_prayer"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "prayer_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
