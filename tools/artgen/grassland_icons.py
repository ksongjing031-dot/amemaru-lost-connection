"""草原シリーズ（1階の防具）の持ち物の絵（16×16。続けて enhance_icons.py が32×32にする）。11月30日【補完】。

重鎧・法衣・軽装 × 頭・胴・脚・足 の12。ツノモフの白い毛・草の色・麦わら色のどれかが、どの品にも入る（シリーズの印）。
仕様書：docs/gear/grassland.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402

PAL = {
    # 苔鉄
    "I": "#7A887A", "i": "#5E6C5E", "j": "#384238",
    # 綿入れ（生成り）・長衣の生成り
    "Q": "#F7F2E2", "q": "#DAD1B2", "r": "#ACA284", "C": "#ECE6D2", "c": "#B2AA92",
    # ツノモフの毛
    "W": "#FFFFFF", "w": "#DAD7CA",
    # 草の色
    "G": "#86C24A", "g": "#4F8A2A", "h": "#2C5418",
    # 革
    "L": "#BA8E5A", "l": "#845C36", "k": "#4A321C",
    # 角・牙
    "H": "#ECE4CC", "n": "#AA9C7A",
    # 麦わら・琥珀
    "S": "#DCC988", "s": "#9A8240", "A": "#FFD270", "a": "#D69424",
}

KIT = IconKit(PAL)

E = "................"

# ---------------------------------------------------------------- 重鎧（ナイト）
KIT.add("grassland_helm", "\n".join([
    E,
    ".......jj.......",
    ".....jIIIIj.....",
    "....jIiiiiIj....",
    ".n..IiiiiiiI..n.",
    ".Hn.iiiiiiii.nH.",
    "..HlLLLLLLLLlH..",
    ".IIIIIIIIIIIIII.",
    "jiiiiiiiiiiiiiij",
    "...qQ......Qq...",
    "...qQ......Qq...",
    "...rq......qr...",
    E, E, E, E]))
KIT.add("grassland_cuirass", "\n".join([
    E,
    "..lLL.qQQq.LLl..",
    ".lLLLqQQQQqLLLl.",
    ".lkLqQIIIIQqLkl.",
    "..qQqQIiiIQqQq..",
    "..QqQqIiiIqQqQ..",
    "..qQqQIIIIQqQq..",
    "..QqQqQqQqQqQq..",
    "..kkkkkIIkkkkk..",
    "....hgGGGGgh....",
    "....hgGGGGgh....",
    "....hgGSSGgh....",
    "....hGGGGGGh....",
    "....sSSSSSSs....",
    E, E]))
KIT.add("grassland_greaves", "\n".join([
    E,
    "...kkkkkkkkkk...",
    "...qQqQ..QqQq...",
    "...QqQq..qQqQ...",
    "...lLLl..lLLl...",
    "...qQqQ..QqQq...",
    "...IiiI..IiiI...",
    "...IjjI..IjjI...",
    "...QqQq..qQqQ...",
    "...qQqQ..QqQq...",
    "...QqQq..qQqQ...",
    "...rrrr..rrrr...",
    E, E, E, E]))
KIT.add("grassland_sabatons", "\n".join([
    E, E, E,
    "..WwWw..........",
    "..lLLl..WwWw....",
    "..lLLl..lLLl....",
    "..lLLl..lLLl....",
    "..lLLl..lLLl....",
    "..lLLLIilLLl....",
    "..kkkkjjlLLLIi..",
    "........kkkkjj..",
    E, E, E, E, E]))

# ---------------------------------------------------------------- 法衣（ウィザード・ヒーラー）
KIT.add("grassland_hat", "\n".join([
    E, E, E, E,
    "......sSSs......",
    ".....sSSSSs.....",
    ".....SsSSsSWw...",
    ".....gGGGGgWW...",
    ".sSSSSSSSSSSSSs.",
    "sSsSsSsSsSsSsSss",
    ".ssssssssssssss.",
    E, E, E, E, E]))
KIT.add("grassland_robe", "\n".join([
    E,
    "....gGGGGGGg....",
    "..hgGGGAGGGGgh..",
    ".hgGGGGGGGGGGgh.",
    ".SSSSSSSSSSSSSS.",
    ".cCCCCCgGCCCCCc.",
    ".cCCCCCgACCCCCc.",
    "..cCCCCgGCCCCc..",
    "..cCCCCgACCCCc..",
    "..sSSSSSSSSSSs..",
    "..cCCCCCCCCCCc..",
    "..cCCCCCaCCCCc..",
    "..cCCCCCCCCCCc..",
    ".hgGGGGGGGGGGgh.",
    E, E]))
KIT.add("grassland_skirt", "\n".join([
    E,
    "....ssssssss....",
    "....cCCCCCCc....",
    "....cCCCCCCc....",
    "...cCCCCCCCCc...",
    "...cCCCCCCCCc...",
    "..cCCCCCCCCCCc..",
    "..cCCCCCCCCCCc..",
    ".cCCCCCCCCCCCCc.",
    ".hgGGGGGGGGGGgh.",
    ".sSSSSSSSSSSSSs.",
    E, E, E, E, E]))
KIT.add("grassland_slippers", "\n".join([
    E, E, E, E, E, E, E,
    "...Ww...........",
    "..lLLLl..Ww.....",
    ".lLLLLLLlLLLl...",
    ".kkkkkkklLLLLLl.",
    "........kkkkkkk.",
    E, E, E, E]))

# ---------------------------------------------------------------- 軽装（アーチャー・ローグ・モンク）
KIT.add("grassland_cap", "\n".join([
    E,
    "......WW........",
    ".....lLLLLl.....",
    "....lLLLLLLl....",
    "...lLLLHLLLLl...",
    "...lLLLHLLLLl...",
    "...gGGGGGGGGg...",
    "..kkkkkkkkkkkk..",
    "..Ww........wW..",
    "..WW........WW..",
    "..Ww........wW..",
    "...w........w...",
    E, E, E, E]))
KIT.add("grassland_vest", "\n".join([
    E,
    "...wWWWWWWWWw...",
    ".gGWlLLGGLLlWGg.",
    ".gGlLLLGGLLLlGg.",
    ".gGlLLLHGLLLlGg.",
    "..glLLLGGLLLlg..",
    "..glLLLGGLLLlg..",
    "..glLLLGGLLLlg..",
    "..kkkkkkkkkLLk..",
    "..glLLLGGLLLlg..",
    "..sSSSSSSSSSSs..",
    E, E, E, E, E]))
KIT.add("grassland_leggings", "\n".join([
    E,
    "...kkkkkkkkkk...",
    "...lLLl..lLLl...",
    "...LLLl..lLLL...",
    "...lLLl..lLLl...",
    "...gGGg..gGGg...",
    "...gGGg..gGGg...",
    "...lLLl..lLLl...",
    "...LLLl..lLLL...",
    "...lLLl..lLLl...",
    "...kkkk..kkkk...",
    E, E, E, E, E]))
KIT.add("grassland_shoes", "\n".join([
    E, E, E, E, E, E,
    "..sSs...........",
    "..lLl...sSs.....",
    "..lLl...lLl.....",
    "..lLLl..lLl.....",
    ".lLLLLLllLLl....",
    ".kkkkkkklLLLLl..",
    "........kkkkkk..",
    E, E, E]))

NAMES = KIT.names()


def icon(name):
    return KIT.icon(name)


if __name__ == "__main__":
    out = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gear_grassland"
    os.makedirs(out, exist_ok=True)
    KIT.contact_sheet(os.path.join(out, "grassland_icons.png"))
    print("ok", len(NAMES))
