"""11月30日：5階「古代守護者の祭壇」の職業ごとの装備「真鍮シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。

使い方: python3 tools/datagen/build_gear_brass.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）。5階には、ボスのレアの
守護者シリーズ（エピック）しかなく、工房で作るシリーズがなかったので足す。共通の書き出しは floor_gear.py。

こちらで決めたこと【補完】：
- 第1世代・コモン（工房で作る）。Lv21 から（5階のおすすめ Lv19〜26。守護者シリーズは Lv22、6階の霜銀シリーズは Lv24）
- 数値は流紋シリーズ（Lv15）の同じ品の1.29倍（3以下の小さな数はそのまま）。耐久は1.15倍
- 素材は5階の防衛兵の装甲片（真鍮）・修復ドローンのぜんまい・監視眼のレンズと、名のある魔物とボスが持つ翠の核片（武器・盾・胴に1つ）。
  5階に布の素材はないので、ローブや軽装の布は4階の聖獣のたてがみを織ったものを使う
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_brass_gear.py。仕様書：docs/gear/brass.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import build, ing  # noqa: E402

NAMES = {
    "sword": "真鍮の剣", "greatsword": "真鍮の大剣", "staff": "真鍮の杖", "bell_staff": "真鍮の鈴杖",
    "bow": "真鍮の弓", "daggers": "真鍮の双短剣", "gauntlets": "真鍮の籠手", "shield": "真鍮の盾",
    "knight_helm": "真鍮の兜", "knight_cuirass": "真鍮の胴鎧", "knight_greaves": "真鍮の脚甲", "knight_sabatons": "真鍮の鉄靴",
    "wizard_hat": "真鍮の頭巾", "wizard_robe": "真鍮の長衣", "wizard_legwear": "真鍮の下衣", "wizard_shoes": "真鍮の布靴",
    "healer_hood": "真鍮の白頭巾", "healer_robe": "真鍮の白衣", "healer_legwear": "真鍮の白下衣", "healer_shoes": "真鍮の白靴",
    "archer_cap": "真鍮のゴーグル帽", "archer_jerkin": "真鍮の狩り胴着", "archer_leggings": "真鍮の革脚絆", "archer_boots": "真鍮の長靴",
    "rogue_mask": "真鍮の眼鏡面", "rogue_garb": "真鍮の黒装束", "rogue_leggings": "真鍮の黒脚絆", "rogue_tabi": "真鍮の足袋",
    "monk_headband": "真鍮の鉢金", "monk_gi": "真鍮の道着", "monk_hakama": "真鍮の袴", "monk_sandals": "真鍮の草鞋",
}

DESCRIPTIONS = {
    "sword": "暗い鋼の刃の背に、防衛兵の装甲を打ち直した真鍮の板を鋲で留めた片手剣。鍔のまん中に、監視眼のレンズ。",
    "greatsword": "幅の広い鋼の刃に、真鍮の継ぎ目の板を重ねた両手剣。鍔の両はしにぜんまい、柄頭に翠の核片。",
    "staff": "鋼の柄の先に、遠眼鏡のような真鍮の筒をのせた杖。筒の先のレンズの奥で、翠の核片が光の糸を結ぶ。",
    "bell_staff": "ぜんまいを巻いた真鍮の枠に、小さな真鍮の鈴を吊った杖。鳴らすと、ばねが震えて音が長く残る。",
    "bow": "鋼の腕に真鍮の板を当て、弭の近くにぜんまいを巻いた弓。引くと、ばねがきしむ。",
    "daggers": "鋼の短い刃に、真鍮の鍔と翠の柄頭。握りに、細いぜんまいが巻いてある。",
    "gauntlets": "鋼の拳に真鍮の板を重ね、手首にぜんまいを巻いた籠手。甲に、小さなレンズ。",
    "shield": "防衛兵の盾を写した、縦長の真鍮の盾。継ぎ目の模様と鋲。まん中に、翠の核をのぞかせる大きなレンズの眼。",
    "knight_helm": "鋼の兜に、真鍮の面頬。顔のまん中に、監視眼のレンズの単眼。頭の上に真鍮のひれ、耳にぜんまい。",
    "knight_cuirass": "鋼の胴に、鋲を打った真鍮の胸板と翠の核片。肩には防衛兵の盾のような、四角い真鍮の大板。",
    "knight_greaves": "鋼の脚に、真鍮の膝当て。すねに、ぜんまいの輪。",
    "knight_sabatons": "つま先に真鍮をかぶせた鋼の鉄靴。",
    "wizard_hat": "炭色の頭巾。真鍮の鉢巻きと、右の目にかける真鍮の片眼鏡。",
    "wizard_robe": "炭色の長衣。前に鋲を打った真鍮の背骨のような板と、胸にレンズの飾り。",
    "wizard_legwear": "すそを真鍮で縁どった、炭色の長い下衣。",
    "wizard_shoes": "鋼の留め具の、炭色の布の靴。",
    "healer_hood": "白い頭巾に真鍮の鉢巻き。額の上に、はね上げた拡大鏡。",
    "healer_robe": "白い修繕の上衣。真鍮のボタンが二列に並び、腰の道具帯に小袋とぜんまい。",
    "healer_legwear": "すそを炭色で縁どった、白い長い下衣。",
    "healer_shoes": "真鍮の留め金の、革の靴。",
    "archer_cap": "革の帽子に、レンズを二つはめた真鍮のゴーグル。",
    "archer_jerkin": "革の胴着。弓を持つ左の肩に真鍮の板、胸の革帯に翠の石、背に真鍮のふちの矢筒。",
    "archer_leggings": "炭色の脚絆に、真鍮の膝当て。",
    "archer_boots": "真鍮の留め金を三つ並べた、ひざ下までの革の長靴。",
    "rogue_mask": "炭色の頭巾と、顔をおおう真鍮の面。目のところに、まるいレンズが二つ。",
    "rogue_garb": "炭色の装束に、ななめの真鍮の帯。帯に、小さな刃の鞘が並ぶ。",
    "rogue_leggings": "すねに真鍮の当てをつけた、炭色の脚絆。",
    "rogue_tabi": "底に鋼を張った、炭色の足袋。",
    "monk_headband": "額に真鍮の鉢金と翠の核片。炭色の布の端が、うしろに垂れる。",
    "monk_gi": "生成りの道着に炭色の帯。右の肩に真鍮の肩当て、前腕にぜんまいを巻く。",
    "monk_hakama": "すそを真鍮で縁どった、炭色の袴。",
    "monk_sandals": "鋼の底に、炭色の鼻緒の草鞋。",
}

WEAPON_MAIN = {"sword": 5, "greatsword": 7, "staff": 3, "bell_staff": 4, "bow": 3, "daggers": 4, "gauntlets": 5}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 20, "chest": 26, "legs": 22, "feet": 20}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(("sentinel_plate", WEAPON_MAIN[suffix]), ("drone_spring", 2), ("watcher_lens", 1),
                   ("jade_core_shard", 1)), 3, 28
    if slot == "offhand":
        return ing(("sentinel_plate", 6), ("watcher_lens", 2), ("jade_core_shard", 1)), 3, 28
    n = COUNT[slot]
    if job == "knight":
        mats = [("sentinel_plate", n + 1), ("drone_spring", 1), ("moss_iron", 1)]
    else:
        mats = [("sacred_mane", n), ("sentinel_plate", 1), ("watcher_lens" if job in ("wizard", "healer", "rogue") else "drone_spring", 1)]
    if slot == "chest":
        mats.append(("jade_core_shard", 1))
    return ing(*mats), 3, EXP[slot]  # 5階は第1章：熟練度は章の上限（3）まで（胴も3。11月30日に直した）


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("sentinel_plate", 2 if suffix in ("greatsword", "shield") else 1), ("drone_spring", 1))
    if job == "knight":
        return ing(("sentinel_plate", 2 if slot == "chest" else 1))
    return ing(("sacred_mane", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "brass", "series": "真鍮シリーズ", "level": 21, "generation": 1, "factor": 1.29, "durability": 1.15,
    "base": "ryumon", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe, "repair": repair,
}

if __name__ == "__main__":
    build(SPEC)
