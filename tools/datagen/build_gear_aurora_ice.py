"""11月30日：10階「忘却の玉座」の職業ごとの装備「オーロラ氷シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。

使い方: python3 tools/datagen/build_gear_aurora_ice.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）。10階には、ボスのレアの
女王シリーズ（エピック・Lv42）しかなく、工房で作るシリーズがなかったので足す。共通の書き出しは floor_gear.py。

こちらで決めたこと【補完】：
- 第2世代・コモン（工房で作る）。Lv40 から（10階の敵は Lv41〜45・女王は Lv47。女王シリーズは Lv42）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.48倍（3以下の小さな数はそのまま）。耐久は1.24倍。女王シリーズ（エピック）は、
  レアリティの倍率（1.25倍）と一式の効果で、これより強い
- 素材は10階のオーロラの霜氷・侍従の銀紐・氷華の花びら・記憶の欠片と、名のある魔物と女王が持つ冠のかけら（武器・盾・胴に1つ）。
  19章の三すくみ（第2章から）：武器に結晶細工、防具と盾に補強金具を1つ
- 熟練度は第2章の上限（5）まで：武器・盾・胴は5、ほかは4
- 名前は、10階の素材「オーロラの霜氷」から。見た目は女王シリーズ（冠・段のドレス・三日月・氷華の拳）と分けて、
  10階の侍従（銀の飾り紐と灯）・氷華のつぼみ（花びら・つぼみ）・記憶の欠片・オーロラの帯から作る
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_aurora_ice_gear.py。仕様書：docs/gear/aurora_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import build, ing  # noqa: E402

NAMES = {
    "sword": "オーロラ氷の剣", "greatsword": "オーロラ氷の大剣", "staff": "オーロラ氷の杖", "bell_staff": "オーロラ氷の鈴杖",
    "bow": "オーロラ氷の弓", "daggers": "オーロラ氷の双短剣", "gauntlets": "オーロラ氷の籠手", "shield": "オーロラ氷の盾",
    "knight_helm": "オーロラ氷の兜", "knight_cuirass": "オーロラ氷の胴鎧", "knight_greaves": "オーロラ氷の脚甲",
    "knight_sabatons": "オーロラ氷の鉄靴",
    "wizard_hat": "オーロラ氷の簾帽", "wizard_robe": "オーロラ氷の長衣", "wizard_legwear": "オーロラ氷の下衣",
    "wizard_shoes": "オーロラ氷の布靴",
    "healer_hood": "オーロラ氷のつぼみ頭巾", "healer_robe": "オーロラ氷の花衣", "healer_legwear": "オーロラ氷の花裾",
    "healer_shoes": "オーロラ氷の白靴",
    "archer_cap": "オーロラ氷の流れ頭巾", "archer_jerkin": "オーロラ氷の狩り胴着", "archer_leggings": "オーロラ氷の狩り脚絆",
    "archer_boots": "オーロラ氷の長靴",
    "rogue_mask": "オーロラ氷の牙頭巾", "rogue_garb": "オーロラ氷の夜装束", "rogue_leggings": "オーロラ氷の夜脚絆",
    "rogue_tabi": "オーロラ氷の足袋",
    "monk_headband": "オーロラ氷の結び鉢巻", "monk_gi": "オーロラ氷の道着", "monk_hakama": "オーロラ氷の袴",
    "monk_sandals": "オーロラ氷の草鞋",
}

DESCRIPTIONS = {
    "sword": "氷の花のがくから伸びる、オーロラの霜氷の剣。刃の中を、緑と紫の帯がゆっくり流れる。柄頭は閉じたつぼみ。",
    "greatsword": "大きな花のがくから伸びる、幅の広いオーロラの霜氷の両手剣。鍔に侍従の銀紐の結び目と房。",
    "staff": "先に、記憶の欠片を花のように三つ開いて銀紐で束ねた杖。まん中に、オーロラの霜氷の玉。",
    "bell_staff": "先が花の茎のように曲がった杖。氷華のつぼみの形の鈴が、二つ下がる。",
    "bow": "オーロラの霜氷の弓。両の弭は花びらの形で、緑と紫のリボンが流れる。",
    "daggers": "花びらの形にふくらんだ、オーロラの霜氷の短剣。鍔は花のがく、柄頭は閉じたつぼみ。",
    "gauntlets": "侍従の銀紐を、結び目ごと巻きつけた籠手。拳の板に、記憶の欠片がひとつ。",
    "shield": "閉じた氷華のつぼみの形をした盾（上がとがり、下がまるい）。花びらの重なりと、下の花のがく。",
    "knight_helm": "オーロラの霜氷の兜。頭の上に、閉じた氷華のつぼみの飾り。",
    "knight_cuirass": "緑と紫の帯の流れる、オーロラの霜氷の胴鎧。肩に花びらを三枚重ねた肩当て、胸に銀紐の結び目。",
    "knight_greaves": "膝に花びらの当てをつけた、オーロラの霜氷の脚甲。",
    "knight_sabatons": "つま先に花びらをかぶせた、オーロラの霜氷の鉄靴。",
    "wizard_hat": "つばの広い夜の色の帽子。つばのまわりに、記憶の欠片を通した銀紐が簾のように下がる。",
    "wizard_robe": "肩の緑から、すその紫へ移るオーロラの長衣。腰の銀紐に、小さな白い灯が下がる。",
    "wizard_legwear": "すその紫が、夜の色へ溶けていく下衣。",
    "wizard_shoes": "銀紐の飾りの、夜の色の布の靴。",
    "healer_hood": "閉じた氷華のつぼみの形の頭巾。花びらが重なって、先がとがる。",
    "healer_robe": "白い法衣の肩とすそに、氷華の花びらを重ねる。胸に銀紐の結び目。",
    "healer_legwear": "すそに花びらが重なって開いた、白い長い下衣。",
    "healer_shoes": "花びらの留め具の、白い靴。",
    "archer_cap": "夜の色の頭巾。うしろから、緑と紫のオーロラの帯が長く流れる。",
    "archer_jerkin": "夜の色の胴着に、オーロラの霜氷の胸当てと銀紐。背の矢筒の矢は、記憶の欠片のやじり。",
    "archer_leggings": "膝にオーロラの霜氷の当てをつけた、夜の色の脚絆。",
    "archer_boots": "銀紐を巻いた、夜の色の長靴。",
    "rogue_mask": "夜の色の頭巾。顔のまわりに、記憶喰いの牙のような氷の歯が並ぶ。",
    "rogue_garb": "夜の色の装束に、紫の帯と、胸を交差する銀紐。",
    "rogue_leggings": "すねにオーロラの霜氷の当てをつけた、夜の色の脚絆。",
    "rogue_tabi": "底にオーロラの霜氷を張った、夜の色の足袋。",
    "monk_headband": "額に、侍従の銀紐の大きな飾り結び。うしろに長い紐の房。",
    "monk_gi": "緑の帯の道着に、夜の色の打ち合わせ。首に記憶の欠片の数珠。",
    "monk_hakama": "紫の袴。すそにオーロラの霜氷の帯。",
    "monk_sandals": "オーロラの霜氷の底に、銀紐の鼻緒の草鞋。",
}

WEAPON_MAIN = {"sword": 5, "greatsword": 7, "staff": 3, "bell_staff": 4, "bow": 2, "daggers": 4, "gauntlets": 4}
WEAPON_EXTRA = {"staff": ("memory_shard", 3), "bow": ("attendant_cord", 3), "bell_staff": ("bud_petal", 3),
                "daggers": ("bud_petal", 2), "gauntlets": ("attendant_cord", 3)}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 24, "chest": 32, "legs": 28, "feet": 24}
ARMOR_MATS = {
    "knight": lambda n: [("aurora_ice", n + 1), ("memory_shard", 1), ("attendant_cord", 1)],
    "wizard": lambda n: [("attendant_cord", n), ("aurora_ice", 1), ("memory_shard", 1)],
    "healer": lambda n: [("bud_petal", n), ("attendant_cord", 1), ("aurora_ice", 1)],
    "archer": lambda n: [("attendant_cord", n), ("bud_petal", 1), ("aurora_ice", 1)],
    "rogue": lambda n: [("attendant_cord", n), ("memory_shard", 1), ("aurora_ice", 1)],
    "monk": lambda n: [("attendant_cord", n), ("bud_petal", 1), ("memory_shard", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        extra = WEAPON_EXTRA.get(suffix, ("memory_shard", 2))
        second = ("memory_shard", 1) if extra[0] == "attendant_cord" else ("attendant_cord", 1)
        return ing(("aurora_ice", WEAPON_MAIN[suffix]), extra, second, ("crown_shard", 1)), 5, 34
    if slot == "offhand":
        return ing(("aurora_ice", 6), ("bud_petal", 2), ("attendant_cord", 1), ("crown_shard", 1)), 5, 34
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("crown_shard", 1))
    return ing(*mats), (5 if slot == "chest" else 4), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("aurora_ice", 2 if suffix in ("greatsword", "shield") else 1), ("memory_shard", 1))
    if job == "knight":
        return ing(("aurora_ice", 2 if slot == "chest" else 1))
    if job == "healer":
        return ing(("bud_petal", 2 if slot == "chest" else 1))
    return ing(("attendant_cord", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "aurora_ice", "series": "オーロラ氷シリーズ", "level": 40, "generation": 2, "factor": 1.48, "durability": 1.24,
    "base": "frost_silver", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe, "repair": repair,
}

if __name__ == "__main__":
    build(SPEC)
