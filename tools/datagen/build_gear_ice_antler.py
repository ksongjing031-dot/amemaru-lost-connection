"""11月30日：7階「氷の森林」の職業ごとの装備「氷角シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。

使い方: python3 tools/datagen/build_gear_ice_antler.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）。7階には、ボスのレアの
鏡氷の短剣（ローグ）しかなく、工房で作るシリーズがなかったので足す。共通の書き出しは floor_gear.py。

こちらで決めたこと【補完】：
- 第2世代・コモン（工房で作る）。Lv28 から（7階のおすすめ Lv28〜35）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.12倍（3以下の小さな数はそのまま）。耐久は1.06倍
- 素材は7階の鏡氷・氷角・つらら蝙蝠の翼・吹雪の芯と、名のある魔物とボスが持つプリズムの欠片（武器・盾・胴に1つ）。
  19章の三すくみ（第2章から）：武器に結晶細工、防具と盾に補強金具を1つ
- 名前は、7階のボスのレア「鏡氷の短剣」とまぎれないよう「鏡氷」でなく「氷角」（氷角鹿の角）にした
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_ice_antler_gear.py。仕様書：docs/gear/ice_antler.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import build, ing  # noqa: E402

NAMES = {
    "sword": "氷角の剣", "greatsword": "氷角の大剣", "staff": "氷角の杖", "bell_staff": "氷角の鈴杖",
    "bow": "氷角の弓", "daggers": "氷角の双短剣", "gauntlets": "氷角の籠手", "shield": "氷角の盾",
    "knight_helm": "氷角の兜", "knight_cuirass": "氷角の胴鎧", "knight_greaves": "氷角の脚甲", "knight_sabatons": "氷角の鉄靴",
    "wizard_hat": "氷角の翼頭巾", "wizard_robe": "氷角の長衣", "wizard_legwear": "氷角の下衣", "wizard_shoes": "氷角の布靴",
    "healer_hood": "氷角の白頭巾", "healer_robe": "氷角の白法衣", "healer_legwear": "氷角の白下衣", "healer_shoes": "氷角の白靴",
    "archer_cap": "氷角の角帽", "archer_jerkin": "氷角の狩り胴着", "archer_leggings": "氷角の革脚絆", "archer_boots": "氷角の長靴",
    "rogue_mask": "氷角の蝙蝠頭巾", "rogue_garb": "氷角の黒装束", "rogue_leggings": "氷角の黒脚絆", "rogue_tabi": "氷角の足袋",
    "monk_headband": "氷角の鉢巻", "monk_gi": "氷角の道着", "monk_hakama": "氷角の袴", "monk_sandals": "氷角の草鞋",
}

DESCRIPTIONS = {
    "sword": "鏡氷を研いだ片手剣。鍔は、左右へ分かれる二本の氷角の枝。刃に、ななめの映り込みが走る。",
    "greatsword": "幅の広い鏡氷の刃に、枝分かれした氷角の鍔をつけた両手剣。柄頭にプリズムの欠片。",
    "staff": "一本の氷角を、そのまま杖にしたもの。枝が左右へ交互に伸び、先にプリズムの欠片をのせる。",
    "bell_staff": "ふたまたに開いた氷角のあいだに、鏡氷の横木からプリズムの鈴を下げた杖。鳴らすと、音が七色に分かれて聞こえる。",
    "bow": "二本の氷角をそのまま腕にした弓。弭の近くから、角の枝が外へ伸びる。",
    "daggers": "鏡氷の細い刃に、つらら蝙蝠の翼の形の鍔。薄闇でも、刃だけが白く光って見える。",
    "gauntlets": "つらら蝙蝠の翼の革の籠手に、鏡氷の板と、拳の上の氷角の短い枝。",
    "shield": "鏡氷の凧形の盾。表に、枝分かれした氷角の紋と、まん中のプリズムの欠片。",
    "knight_helm": "鏡氷の兜。頭の両わきから、枝分かれした氷角が大きく立つ。",
    "knight_cuirass": "鏡氷の胴鎧。肩当ての外に氷角の枝が並び、下に夜の色の蝙蝠の翼の革。",
    "knight_greaves": "鏡氷の腿当てと、膝の氷角の短い枝。",
    "knight_sabatons": "つま先に氷角をかぶせた、鏡氷の鉄靴。",
    "wizard_hat": "つらら蝙蝠の翼の革でつくった頭巾。顔のまわりを鏡氷で縁どり、額にプリズムの欠片。うしろへ翼が垂れる。",
    "wizard_robe": "夜の色の長衣に、肩から背へ蝙蝠の翼の小さな肩掛け。胸に鏡氷の板。",
    "wizard_legwear": "すそが翼のふちのように波打つ、夜の色の下衣。",
    "wizard_shoes": "鏡氷の留め具の、夜の色の布の靴。",
    "healer_hood": "白い鹿革の頭巾に、枝を出す小さな氷角の冠と、額のプリズムの雫。",
    "healer_robe": "白い鹿革の法衣。肩から氷角の色の帯が二本下がり、胸にプリズムの雫の首飾り。",
    "healer_legwear": "すそを夜の色で縁どった、白い長い下衣。",
    "healer_shoes": "鹿革の白い靴と、鏡氷の留め金。",
    "archer_cap": "子鹿の斑点のある鹿革の頭巾。頭の上に、子鹿のような短い氷角が二本。",
    "archer_jerkin": "子鹿の斑点のある鹿革の胴着に、鏡氷の胸当て。背の矢筒に、氷角を削った矢。",
    "archer_leggings": "膝に鏡氷の当てをつけた、鹿革の脚絆。",
    "archer_boots": "ひざ下までの鹿革の長靴。外に、氷角の小さな枝の飾り。",
    "rogue_mask": "つらら蝙蝠の翼の革の頭巾。頭の上に、蝙蝠の三角の耳。目のまわりを鏡氷の覆面がおおう。",
    "rogue_garb": "夜の色の装束に、肩の鏡氷のかけら。腰に、プリズムの色の細い布。",
    "rogue_leggings": "すねに鏡氷の当てをつけた、夜の色の脚絆。",
    "rogue_tabi": "底に鏡氷を張った、夜の色の足袋。",
    "monk_headband": "額に、氷角の短い枝を三本並べた鉢巻。",
    "monk_gi": "淡い氷の色の道着に、夜の色の帯。首にプリズムの珠の数珠。",
    "monk_hakama": "夜の色の袴。すそに鏡氷の帯。",
    "monk_sandals": "鏡氷の底に、夜の色の鼻緒の草鞋。",
}

WEAPON_MAIN = {"sword": 5, "greatsword": 7, "staff": 3, "bell_staff": 4, "bow": 2, "daggers": 4, "gauntlets": 4}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 22, "chest": 30, "legs": 26, "feet": 22}


def recipe(suffix, job, slot):
    if slot == "weapon":
        extra = ("ice_antler", 4 if suffix in ("bow", "staff") else 2)
        return ing(("mirror_ice", WEAPON_MAIN[suffix]), extra, ("blizzard_core", 1), ("prism_shard", 1)), 5, 32
    if slot == "offhand":
        return ing(("mirror_ice", 6), ("ice_antler", 2), ("prism_shard", 1)), 5, 32
    n = COUNT[slot]
    if job == "knight":
        mats = [("mirror_ice", n + 1), ("ice_antler", 1), ("icicle_wing", 1)]
    elif job in ("wizard", "rogue"):
        mats = [("icicle_wing", n), ("mirror_ice", 1), ("blizzard_core", 1)]
    else:
        mats = [("frozen_fur", n), ("ice_antler", 1), ("mirror_ice", 1)]
    if slot == "chest":
        mats.append(("prism_shard", 1))
    return ing(*mats), (5 if slot == "chest" else 4), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("mirror_ice", 2 if suffix in ("greatsword", "shield") else 1), ("ice_antler", 1))
    if job == "knight":
        return ing(("mirror_ice", 2 if slot == "chest" else 1))
    if job in ("wizard", "rogue"):
        return ing(("icicle_wing", 2 if slot == "chest" else 1))
    return ing(("frozen_fur", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "ice_antler", "series": "氷角シリーズ", "level": 28, "generation": 2, "factor": 1.12, "durability": 1.06,
    "base": "frost_silver", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe, "repair": repair,
}

if __name__ == "__main__":
    build(SPEC)
