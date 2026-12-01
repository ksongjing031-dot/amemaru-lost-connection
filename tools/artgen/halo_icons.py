"""蒼環シリーズ（14階の工房の装備）と、14階のボスのレア「同期の弓」の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。
12月1日【補完】。

防具24（6職業 × 頭・胴・脚・足）と武器7と同期の弓（盾は手に持つ形の立体を、持ち物の枠にもそのまま使う）。黒灰の隔壁の鋼・
黄と黒の縞・赤い警報・蒼い輪と糸・同期服の銀白・研究員の青緑・被験者の名札のどれかが、どの品にも入る（シリーズの印）。
武器は、手に持つと GeckoLib の立体で、持ち物の枠・額縁・地面ではこの絵（textures/item/<名前>_icon.png）。
仕様書：docs/gear/halo.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 隔壁の鋼（明るい・中・暗い）と、黒い鋼
    "S": "#89929B", "s": "#545C65", "g": "#333940", "K": "#282C32", "k": "#14171A",
    # 黄と黒の縞の黄
    "Y": "#F0C858", "y": "#C69222",
    # 赤い警報
    "R": "#F06A52", "r": "#A42424",
    # 光る同期の蒼（武器）と、蒼い糸（防具）
    "T": "#8EEADF", "t": "#2FB0A4", "L": "#4CBDB3", "l": "#1F7A74",
    # 研究員の深い青緑の布
    "N": "#367780", "n": "#205058", "m": "#123036",
    # 同期服の銀白
    "W": "#EEF7F6", "w": "#CFE0DF", "v": "#A6BBBC", "u": "#73878A",
    # 灰色の布
    "G": "#60686F", "h": "#3F454B", "x": "#272B2F",
    # 被験者の名札
    "P": "#F7F6F1", "p": "#BDBAAF",
    # 蒼いガラス
    "B": "#5CB8B8", "b": "#1F6B70",
    # 同期の弓の白い腕と、光る白
    "Z": "#F6F8FA", "z": "#C0C5CE", "q": "#8A909C", "O": "#FFFFFF",
}

KIT = IconKit(PAL)
E = "................"
P = "halo_"


def add(name, *rows, prefix=P):
    rows = list(rows) + [E] * (16 - len(rows))
    KIT.add(prefix + name, "\n".join(rows))


# ---------------------------------------------------------------- ナイト（隔壁の鋼の重鎧）
add("knight_helm", E, "......YkYk......", ".....gsSSSsg....", "....gsSSSSSsg...", "...gsSSSSSSSsg..", "...gsSSSSSSSsg..",
    "...kkrRRRRRrkk..", "...gsSSSSSSSsg..", "...gsSsSSSsSsg..", "...YgsSSSSSsgY..", "...kg.ssSss.gk..", "....kkkkkkkkk...")
add("knight_cuirass", E, "YkY........YkY..", "kYkgsSSSSSsgkYk.", ".gsgSSSSSSSSgsg.", "..g.SSSkkSSS.g..", "....SSkLtkSS....",
    "....SSkttkSS....", "....SSSkkSSS....", "....kKkKkKkK....", "....SsSSSSsS....", "....YkYkYkYk....", ".....k....k.....")
add("knight_greaves", E, "...kkkkkkkkkk...", "...sSSs..sSSs...", "...SsSs..sSsS...", "...kKKk..kKKk...", "...YkYk..YkYk...",
    "...sSSs..sSSs...", "...SSSs..sSSS...", "...sSSs..sSSs...", "...gssg..gssg...")
add("knight_sabatons", E, E, E, "..kKKk..........", "..sSSs..kKKk....", "..SsSs..sSSs....", "..sSSs..SsSs....",
    "..YkYk..sSSs....", "..sSSSSssSSs....", "..kkkkksSSSSSs..", "........kkkkkk..")

# ---------------------------------------------------------------- ウィザード（同期実験の研究員。深い青緑）
add("wizard_hat", E, E, "..t.........t...", "..k.........k...", "..k.kkkkkkk.k...", ".sSkk.......kSs.", ".sBk.........Bs.",
    ".sSk.........Ss.", "..kkk.....kkk...", "...kkkkLkkkk....", "....BBBBBBB.....", ".....bbbbb......")
add("wizard_robe", E, "nNm........mNn..", "mNnmwNNNNNNwmNnm", ".mnwWNNNNPpNwnm.", "..mwNNNNNPpNwm..", "...wNNNNNNNNw...",
    "...nNNNNNNNNn...", "...nNNkkkkNNn...", "...nNNsBsNNNn...", "...nNNNNNNNNn...", "...mNNNNNNNNm...", "....LLLLLLLL....")
add("wizard_legwear", E, "...kkkkkkkkkk...", "...nNNn..nNNn...", "...NnNn..nNnN...", "...nNNn..nNNn...", "...nNNn..nNNn...",
    "...NNNn..nNNN...", "...nNNn..nNNn...", "...LLLL..LLLL...", "...mmmm..mmmm...")
add("wizard_shoes", E, E, E, E, "..hGGh..........", "..hGGh..hGGh....", "..GhGh..hGGh....", "..hGGh..GhGh....",
    "..hGSGGxhGGh....", "..xxxxhGGSGGGh..", "........xxxxxx..")

# ---------------------------------------------------------------- ヒーラー（同期服の銀白と、頭の上の蒼い輪）
add("healer_hood", "....lLLLLLLl....", "...L........L...", "....lLLLLLLl....", ".....vwwwwv.....", "....vwWWWWwv....",
    "...vwWWWWWWwv...", "...wWLLBLLLWw...", "...wWkkkkkkWw...", "...wWkkkkkkWw...", "...wWWkkkkWWw...", "...vwWWWWWWwv...",
    "....vwwwwwwv....", ".....vvvvvv.....")
add("healer_robe", E, "wWv........vWw..", "vWwvwWWWWWWwvwWv", ".vwLwWWWWWWwLwv.", "..v.wPpWWWLw.v..", "....wPpWWWLw....",
    "....wWLLLLLw....", "....wWLWWWWw....", "....nnnnnnnn....", "....wWLWWLWw....", "....vwLWWLwv....", ".....v....v.....")
add("healer_legwear", E, "...vvvvvvvvvv...", "...wWWw..wWWw...", "...WLWw..wLWW...", "...wLWw..wLWw...", "...wLLw..wLLw...",
    "...WWWw..wWWW...", "...wWWw..wWWw...", "...LLLL..LLLL...", "...vvvv..vvvv...")
add("healer_shoes", E, E, E, E, "..vwwv..........", "..wWWw..vwwv....", "..WwWw..wWWw....", "..wWWw..WwWw....",
    "..wWLWWvwWWw....", "..hhhhwWWLWWWw..", "........hhhhhh..")

# ---------------------------------------------------------------- アーチャー（警報の監視員）
add("archer_cap", E, E, ".....xhhhhx.....", "....xGGGGGGx....", "...xGGGGGGGGx...", "...hGGGGGGGGh...", "...xGGGGGGGGx...",
    ".kgsSSSSSSSSsgk.", "..YkYkYkYkYkYk..", "...kkkkkkkkkk...", "...sRrs..sRrs...", "...srRs..srRs...", "....ss....ss....")
add("archer_jerkin", E, "xGh........RRk..", "hGhxhGGGGGGhsRrs", ".hYkGGGGGGGGhGh.", "..kYGGGGGGkGh...", "....hGGGGkGGh...",
    "....hGGGkGGGh...", "....hGGkGGGGh...", "....kkkkkkkkk...", "....hGGGGsRGh...", "....xhGGGGGhx...", ".....x....x.....")
add("archer_leggings", E, "...xxxxxxxxxx...", "...hGGh..hGGh...", "...GhGh..hGhG...", "...sSSs..sSSs...", "...YkYk..YkYk...",
    "...hGGh..hGGh...", "...GGGh..hGGG...", "...hGGh..hGGh...", "...xhhx..xhhx...")
add("archer_boots", E, E, E, "..hGGh..........", "..hGGh..hGGh....", "..GhGh..hGGh....", "..hGGh..GhGh....",
    "..hGGh..hGGh....", "..sSSSShhGGh....", "..kkkkksSSSSSh..", "........kkkkkk..")

# ---------------------------------------------------------------- ローグ（封鎖を抜ける防護面）
add("rogue_mask", E, ".....xhhhhx.....", "....xhGGGGhx....", "...xhGGGGGGhx...", "...hGkkkkkkGh...", "...hkBbkkbBkh...",
    "...hGkkkkkkGh...", "..yhgsSSSSsghy..", ".YsgsKkKkKsgsY..", ".ysg.sSSSs.gsy..", "..y..gsssg..y...", ".......gg.......")
add("rogue_garb", E, "xGh........hGx..", "hGhxhGGGGGGhxhGh", ".hkhGGGGGGGGhkh.", "..xkkGGGGGGkkx..", "....hkkGGkkh....",
    "....hGssLssh....", "....hkkGGkkh....", "....NNNNNNNN....", "....hkGGGGkh....", "....xhGGGGhx....", ".....x....x.....")
add("rogue_leggings", E, "...xxxxxxxxxx...", "...hGGh..hGGh...", "...GhGh..hGhG...", "...sSSs..sSSs...", "...gssg..gssg...",
    "...hGGh..hGGh...", "...GGGh..hGGG...", "...hGGh..hGGh...", "...xhhx..xhhx...")
add("rogue_tabi", E, E, E, E, "..hGGh..........", "..hGGh..hGGh....", "..GhGh..hGGh....", "..hGGh..GhGh....",
    "..hGxGGhhGGh....", "..sssssshGGxGGGh", "........ssssss..")

# ---------------------------------------------------------------- モンク（同期訓練棟の訓練着）
add("monk_headband", E, E, E, E, E, "...vwwwLLwwwv...", "..vwWWLWWLWWwv..", "..vwWWLWWLWWwv..", "...vwwwLLwwwv...",
    "..........wv....", "..........vw....", "...........w....")
add("monk_gi", E, "wWv........vWw..", "vWwvwWWWWWWwvwWv", ".LwwnWWWWWWnwwL.", "..v.wnWWPpnw.v..", "....wWnWPpWw....",
    "....wWWnnWWw....", "....wWWWnWWw....", "....nNNNNNNn....", "....wWWWWWWw....", "....vwWWWWwv....", ".....v....v.....")
add("monk_hakama", E, "...mmmmmmmmmm...", "...nNNNNNNNNn...", "...NnNnNNnNnN...", "...nNnNNNNnNn...", "...NnNn..nNnN...",
    "...nNNn..nNNn...", "...NNNn..nNNN...", "...nNNn..nNNn...", "...LLLL..LLLL...")
add("monk_sandals", E, E, E, E, E, "...m............", "..nNm.....m.....", "..nNn....mNm....", "..sSs....nNn....",
    "..sSSsgggsSs....", "..gggggggsSSSSs.", "........gggggg..")

# ---------------------------------------------------------------- 武器
add("sword", "..........S.....", ".........SgS....", "........SgtgS...", ".......SgtgS....", "......SgtgS.....",
    ".....SgtgS..T...", "....SgtgS.......", "...YkYkS....T...", "..ktKkk.........", ".kTkTk.........T", ".kktkk...T......",
    "..kKk...........", "..nk............", ".nk.............", "gs..............")
add("greatsword", "...........sSs..", "..........sStSs.", ".........sSkSs..", "........sStSs...", ".......sSkSs....",
    "......sStSs.....", ".....sSkSs......", "....YkYkS.......", "...kYkYk........", "..kYkRk.........", "..kkRRk.........",
    "..kKkk..........", "..nnk...........", ".nn.............", "gs..............")
add("staff", E, ".OOO............", ".OWOO...........", ".OOO..t.........", ".....t..........", "...kkkkkkkkkk...",
    "...kPPPPkPPPPk..", "...kPttPkPttPk..", "...kPPPPkPPPPk..", "...kPttPkPttPk..", "...kPPPPkPPPPk..", "...kkkkYkkkkkk..",
    ".......Y........")
add("bell_staff", ".....sSSSSs.....", "....s......s....", "...s..OtO...s...", "..zs..tTt...sz..", "..Zz..OtO...zZ..",
    "..zs........sz..", "...s........s...", "....s......s....", ".....sSSSSs.....", ".......Yk.......", ".......nn.......",
    ".......nn.......", ".......s........", ".......s........", ".......g........")
add("bow", ".........R......", "........sRs.....", ".......sY.T.....", "......sY...T....", ".....Ys....T....",
    ".....kY....T....", "..tB.nn....T....", ".tTBtnn....T....", "..tB.nn....T....", ".....kY....T....", ".....Ys....T....",
    "......sY...T....", ".......sY.T.....", "........sRs.....", ".........R......")
add("daggers", "..........kSt...", "..........kSt...", ".........kSt....", ".........kSt....", "........kSt.....",
    "........kSt.....", ".......kSt......", "......KtK..T....", ".......n........", "...T...n...T....", ".......n........",
    "......gsg.......", "..T....t.....T..", ".......t........")
add("gauntlets", E, ".....T....T.....", ".....k....k.....", "....uk.OO.ku....", "...gsSSSSSSsg...", "...sSSSSSSSSs...",
    "...sSSSSSSSSs...", "...sSkSSSSkSs...", "...gsSSSSSSsg...", ".t.YkYkYkYkY.T..", "..kKkKkKkKkK....", ".T.tLLLLLLLt.t..")

# ---------------------------------------------------------------- 14階のボスのレア（同期の弓）
add("sync_bow", "........zZz.....", "........ZTZ.....", "........zZzT....", ".......zZ..TT...", "......zZ...T.T..",
    "......Z....TT.T.", "..O..zt....T..T.", ".O.O.nn...OTTTT.", "..O..zt....T..T.", "......Z....TT.T.", "......zZ...T.T..",
    ".......zZ..TT...", "........zZzT....", "........ZTZ.....", "........zZz.....", prefix="")

WEAPON_NAMES = [P + s for s in ("sword", "greatsword", "staff", "bell_staff", "bow", "daggers", "gauntlets")]
ARMOR_NAMES = [n for n in KIT.names() if n not in WEAPON_NAMES and n != "sync_bow"]
RARE_NAMES = ["sync_bow"]


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_halo"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "halo_icons.png"))
    print("ok", len(ARMOR_NAMES), len(WEAPON_NAMES))
