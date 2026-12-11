"""執行者シリーズ（15階のボス「断絶の執行者」のレア。職業ごと）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。
12月1日【補完】。

防具24（6職業 × 頭・胴〈糸衣〉・脚・足）と武器6。白い仮面・白い板・黒い切れ目と奥の白い光・切れた糸の束・青緑の結び目のどれかが、
どの品にも入る（シリーズの印）。武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/executor.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 白い仮面
    "W": "#F0F3F6", "w": "#CBD1D8", "v": "#979FA9",
    # 白い板
    "P": "#DFE4E9", "p": "#ADB6BF", "q": "#747D88",
    # 灰色の布
    "G": "#98A0A9", "g": "#69717B", "h": "#3E444C",
    # 切れた糸
    "T": "#D8DDE3", "t": "#A8B0B9", "s": "#747C86",
    # 切れ目の黒
    "k": "#0D1018", "K": "#232938", "x": "#000000",
    # 白い大鋏の鋼
    "S": "#DEE4EA", "e": "#8E99A5",
    # 灰色の革
    "L": "#6C737B", "l": "#4A5057", "m": "#2E3236",
    # 光る切れ目の白と、結び目の青緑
    "O": "#FFFFFF", "C": "#6FE3D0", "c": "#1F9585",
}

KIT = IconKit(PAL)
E = "................"
P = "executor_"


def add(name, *rows, prefix=P):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(prefix + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト（白い仮面の兜と、切れ目の白い板）
add("knight_helm", E, ".......Se.......", "......wSe.......", "....vwWWWWwv....", "...vwWWWWWWwv...", "...wWWWWWWWWw...",
    "...wkkkOOkkkw...", "...wWWWWWWWWw...", "...vWWWWWWWWv...", "...pPWWWWWWPp...", "...qp.wWWw.pq...", "....qqqqqqqq....")
add("knight_mantle", E, "PPq........qPP..", "kPPpPPPPPPPPpPPk", ".kqpPPPPPPkOPqk.", "..k.PPPPPkOPP.k.", "....PPPPkOPPP...",
    "....PPPkOPPPP...", "....PPkOPPPPP...", "....kkkkCkkkk...", "....PPPPPPPPP...", "....tsTsTsTsT...", ".....t...t..t...")
add("knight_greaves", E, "...kkkkkkkkkk...", "...pPPp..pPPp...", "...PpPp..pPpP...", "...PkOP..PkOP...", "...pPPp..pPPp...",
    "...PPPp..pPPP...", "...pPPp..pPPp...", "...qppq..qppq...")
add("knight_sabatons", E, E, E, "..pPPp..........", "..PPPPt.pPPp....", "..PpPPt.PPPPt...", "..pPPpt.PpPPt...",
    "..PPPp..pPPPt...", "..pPPPPppPPp....", "..kkkkkpPPPPPp..", "........kkkkkk..")

# ---------------------------------------------------------------- ウィザード（高い灰色の帽子と半面・糸の束の長衣）
add("wizard_hat", "........g.......", ".......gGg......", "......gGGGg.....", "......gGGGg.....", ".....gGGGGGg....",
    ".....tTtTtTt....", "...hgGGGGGGGgh..", "..hhhhhhhhhhhh..", "........WWWw....", "........WkOw....", "........WWWw....",
    "........vWw.....")
add("wizard_mantle", E, "gGh........hGg..", "hGghWWWWWWWWhgGh", ".hgGWGGGGGGWGgh.", "..hGGGGGGkOGh...", "...GGGGGkOGG....",
    "...GGGGkOGGG....", "...gGGkOGGGg....", "...kkkkkkkkk....", "...tTtTtTtTt....", "...TtsTtTstT....", "...t.T.t.T.t....")
add("wizard_legwear", E, "...kkkkkkkkkk...", "...gGGg..gGGg...", "...GgGg..gGgG...", "...gGGg..gGGg...", "...gGGg..gGGg...",
    "...GGGg..gGGG...", "...tTtT..TtTt...", "...t.T....T.t...")
add("wizard_shoes", E, E, E, E, "..vWWv..........", "..wWWw..vWWv....", "..WwWw..wWWw....", "..wWWw..WwWw....",
    "..wWkkWvwWWw....", "..vvvvwWWkkWWw..", "........vvvvvv..")

# ---------------------------------------------------------------- ヒーラー（白いヴェールと、青緑の結び目の白い法衣）
add("healer_hood", E, E, ".....tTTTTt.....", "....tTTCCTTt....", "...tTTTTTTTTt...", "...TTkkkkkkTT...", "...TTkOOOOkTT...",
    "...TTTTTTTTTT...", "...TTtTTTTtTT...", "...tTTtTTtTTt...", "....tTTTTTTt....", ".....t.tt.t.....")
add("healer_mantle", E, "TTt........tTT..", "tTTtTWWWWWWTtTTt", ".tTCTTTTTTTTCTt.", "..t.TTCTTCTT.t..", "....TTTTTTTT....",
    "....TTTCCTTT....", "....TTTTTTTT....", "....ggggCggg....", "....TTTTTTTT....", "....tTTCTTTt....", ".....t....t.....")
add("healer_legwear", E, "...tttttttttt...", "...TTTt..tTTT...", "...TtTt..tTtT...", "...TTTt..tTTT...", "...TTTt..tTTT...",
    "...TTTt..tTTT...", "...WWWW..WWWW...", "...WCWW..WWCW...")
add("healer_shoes", E, E, E, E, "..vWWv..........", "..wWWw..vWWv....", "..WwWw..wWWw....", "..wtTw..WwWw....",
    "..wWWWWvwtTw....", "..ssssswWWWWWw..", "........ssssss..")

# ---------------------------------------------------------------- アーチャー（刃羽根の革の帽子と、白い板の肩）
add("archer_cap", E, "............S...", "...........Se.S.", ".....mllllmSeSe.", "....mLLLLLLmCe..", "...mLLLLLLLLm...",
    "...lLLLLLLLLl...", "...mLLLLLLLLm...", "..mlLLLLLLLLlm..", ".lLLLLLLLLLLLLl.", "..mmmmmmmmmmmm..")
add("archer_mantle", E, "PPq........lLm..", "PkPqlLLLLLLlmlLl", ".qplLLLLLLkOLlm.", "..m.LLLLLkOLL...", "....LLLLkOLLL...",
    "....LLLLLLLLL...", "....lLLLLLLLl...", "....kkkkkkkkk...", "....lLLLLLLLl...", "....mlLLLLLlm...", ".....m....m.....")
add("archer_leggings", E, "...mmmmmmmmmm...", "...lLLl..lLLl...", "...LlLl..lLlL...", "...pPPp..pPPp...", "...qppq..qppq...",
    "...lLLl..lLLl...", "...LLLl..lLLL...", "...mllm..mllm...")
add("archer_boots", E, E, E, "..lLLl..........", "..lLLlt.lLLl....", "..LlLlt.lLLl....", "..lLLl..LlLlt...",
    "..lLLl..lLLlt...", "..PPPPPllLLl....", "..kkkkkPPPPPPl..", "........kkkkkk..")

# ---------------------------------------------------------------- ローグ（白面と黒装束・肩の糸の束）
add("rogue_mask", E, ".....xkkkkx.....", "....xkKKKKkx....", "...xkWWWWWWkx...", "...kWWWWWWWWk...", "...kWkkkkkkWk...",
    "...kWkOOOOkWk...", "...kWWWWWWWWk...", "...kWWWWWWWWk...", "...xvWWWWWWvx...", "....xvwwwwvx....", ".....xxxxxx.....")
add("rogue_mantle", E, "kTt........tTk..", "KtTkkKKKKKKkkTtK", ".kTkKKKKKKKKkTk.", "..tgKKKKKKKKgt..", "....kgKKKKgk....",
    "....kKgSSgKk....", "....kgKCCKgk....", "....gggggggg....", "....kKKKKKKk....", "....xkKKKKkx....", ".....x....x.....")
add("rogue_leggings", E, "...xxxxxxxxxx...", "...kKKk..kKKk...", "...TtTt..tTtT...", "...kKKk..kKKk...", "...TtTt..tTtT...",
    "...kKKk..kKKk...", "...TtTt..tTtT...", "...xkkx..xkkx...")
add("rogue_tabi", E, E, E, E, "..kKKk..........", "..kKKk..kKKk....", "..KkKk..kKKk....", "..kKKk..KkKk....",
    "..kKxKKkkKKk....", "..PPPPPPkKKxKKKk", "........PPPPPP..")

# ---------------------------------------------------------------- モンク（糸の鉢巻と、結び目のたすきの白い道着）
add("monk_headband", E, E, E, E, E, "...sTtTtTtTts...", "..sTtTtTtTtTts..", "..sTtTtTtTtTts..", "...sTtTtTtTts...",
    "..........CCt...", "..........tT....", "...........Tt...", "............t...")
add("monk_mantle", E, "WWv........vWW..", "vWWvwWWWWWWwvWWv", ".vwwgWWWWWTCwwv.", "..v.wgWWWTWw.v..", "....wWgWTCWw....",
    "....wWWTgWWw....", "....wWTCWgWw....", "....kkOOOOkk....", "....wWWWWWWw....", "....vwWWWWwv....", ".....v....v.....")
add("monk_hakama", E, "...hhhhhhhhhh...", "...gGGGGGGGGg...", "...GgGgGGgGgG...", "...gGgGGGGgGg...", "...GgGg..gGgG...",
    "...gGGg..gGGg...", "...GGGg..gGGG...", "...tTtT..TtTt...", "...t.T....T.t...")
add("monk_sandals", E, E, E, E, E, "...t............", "..TTt.....t.....", "..TTT....tTt....", "..TCT....TTT....",
    "..WWWWvvvTCT....", "..vvvvvvvWWWWW..", "........vvvvvv..")

# ---------------------------------------------------------------- 武器
add("greatsword", "...........SSe..", "..........SSSe..", ".........SSSe...", "........SSSe....", ".......kOkk.....",
    "......SSSe......", ".....SSSe.......", "....SSSe........", "...eSSe.........", "..SeCeS.........", "..eS.Se.........",
    "...SeS..........", "..tk............", ".tk.............", "kC..............")
add("staff", ".W....C....W....", "..t.......t.....", "....W.....W.....", "......ttt.......", "...kkkkkkkkkk...",
    "...kWWWWkWWWWk..", "...kWWWOkWWWWk..", "...kWWOWkWWWWk..", "...kWOWWkWWWWk..", "...kOWWWkWWWWk..", "...kWWWWkWWWWk..",
    "...kkkkkkkkkkk..")
add("bell_staff", ".......C........", "......TTT.......", ".....T.T.T......", "....T.T.T.T.....", "....T.WWW.T.....",
    "....T.WWW.T.....", "....T.WWW.T.....", "....TWWWWWT.....", "....T..C..T.....", "....TTTTTTT.....", ".......ee.......",
    ".......tt.......", ".......tt.......", ".......ee.......", ".......g........", ".......g........")
add("bow", ".........t......", "........Ct......", ".......SeO......", "......Se..O.....", ".....Se...O.....",
    ".....Se....O....", "......e....O....", "..eC..tt...O....", "......e....O....", ".....Se....O....", ".....Se...O.....",
    "......Se..O.....", ".......SeO......", "........Ct......", ".........t......")
add("daggers", "............W...", "...........WW...", "..........WWS...", ".........WWS....", "........WWS.....",
    "........WkOS....", ".......WWS......", "......wWw..W....", ".......k...wv...", "...W...t........", "..vw...k........",
    ".......k........", "......sCs.......", "......t.t.......", ".......t........")
add("gauntlets", E, "....pPPPPPPp....", "...pPkkOOkkPp...", "...pPPPPPPPPp...", "...tTTTTTTTTt...", "...sTCTTCTTCs...",
    "...tTTTTTTTTt...", "...sTtTtTtTts...", "...tTTTTTTTTt...", "....TtTtTtTt....", "...t.t....t.t...", "...t......t.....")

WEAPON_NAMES = [P + s for s in ("greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_executor"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "executor_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
