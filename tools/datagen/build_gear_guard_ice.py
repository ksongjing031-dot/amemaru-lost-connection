"""11月30日：9階「氷結した王城」の職業ごとの装備「近衛氷シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。

使い方: python3 tools/datagen/build_gear_guard_ice.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）。9階には、ボスのレアの
近衛の誓盾（ナイト）と祈願の銀冠の王弓（アーチャー）しかなく、工房で作るシリーズがなかったので足す。共通の書き出しは floor_gear.py。

こちらで決めたこと【補完】：
- 第2世代・コモン（工房で作る）。Lv36 から（9階の敵は Lv34〜40・ボスは Lv42）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.36倍（3以下の小さな数はそのまま）。耐久は1.18倍
- 素材は9階の王城の霜氷・近衛の氷・氷の蹄鉄・ほどけた頁・猟犬の青い首輪・前掛けのレースと、名のある魔物とボスが持つ
  王家の封蝋（武器・盾・胴に1つ）。19章の三すくみ（第2章から）：武器に結晶細工、防具と盾に補強金具を1つ
- 熟練度は第2章の上限（5）まで：武器・盾・胴は5、ほかは4
- 名前は、9階の素材「近衛の氷」から。近衛氷の闘環・智環（9階のアクセサリー）と同じ「王城の近衛」の品
- 見た目は「凍った王城の人たち」：近衛兵（ナイト）・王家の書庫の司書（ウィザード）・城の侍女（ヒーラー）・王家の狩人（アーチャー）・
  仮面の騎兵（ローグ）・蹄鉄を額にいただく門の守り手（モンク）
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_guard_ice_gear.py。仕様書：docs/gear/guard_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import build, ing  # noqa: E402

NAMES = {
    "sword": "近衛氷の剣", "greatsword": "近衛氷の大剣", "staff": "近衛氷の杖", "bell_staff": "近衛氷の鈴杖",
    "bow": "近衛氷の弓", "daggers": "近衛氷の双短剣", "gauntlets": "近衛氷の籠手", "shield": "近衛氷の盾",
    "knight_helm": "近衛氷の兜", "knight_cuirass": "近衛氷の胴鎧", "knight_greaves": "近衛氷の脚甲", "knight_sabatons": "近衛氷の鉄靴",
    "wizard_hat": "近衛氷の司書帽", "wizard_robe": "近衛氷の司書服", "wizard_legwear": "近衛氷の下衣", "wizard_shoes": "近衛氷の布靴",
    "healer_hood": "近衛氷の侍女帽", "healer_robe": "近衛氷の侍女服", "healer_legwear": "近衛氷の長裾", "healer_shoes": "近衛氷の留め靴",
    "archer_cap": "近衛氷の三角帽", "archer_jerkin": "近衛氷の狩り上着", "archer_leggings": "近衛氷の狩り脚衣", "archer_boots": "近衛氷の長靴",
    "rogue_mask": "近衛氷の仮面頭巾", "rogue_garb": "近衛氷の騎兵服", "rogue_leggings": "近衛氷の騎兵脚衣", "rogue_tabi": "近衛氷の騎兵靴",
    "monk_headband": "近衛氷の蹄鉄鉢巻", "monk_gi": "近衛氷の道着", "monk_hakama": "近衛氷の袴", "monk_sandals": "近衛氷の草鞋",
}

DESCRIPTIONS = {
    "sword": "近衛の氷を細く研いだ剣。手を包む銀の籠の鍔と、王家の封蝋の柄頭。",
    "greatsword": "近衛の氷の長い両手剣。刃の根もとに受けの小さな角、鍔のはしは丸く巻き、青い房が下がる。",
    "staff": "大きな羽ペンの形の杖。白い羽の先で、消えた名前を書きもどすという。ペン先は銀で、青い封蝋のインクが光る。",
    "bell_staff": "銀の八角の輪の中に、王家の雪の花の印をはめた杖。輪の下の両わきから、青いリボンの小さな鈴が下がる。",
    "bow": "青い漆の弓。両の弭は、青い首輪をつけた猟犬の頭。握りに、名前の消えた銀の名札。",
    "daggers": "反りのある細い刃の短剣。手を守る銀の弓形の鍔と、封蝋の柄頭。氷の騎兵が腰に下げていたもの。",
    "gauntlets": "白い手袋に、甲の氷の蹄鉄。青い袖口に、銀の飾り紐。",
    "shield": "上の角に槍をかける切りこみのある、騎兵の盾。表は王家の青と白に分けられ、まん中に雪の花の印。",
    "knight_helm": "近衛の氷の兜。頭の上に銀の飾り立て、うしろに長い青い馬の毛の房。",
    "knight_cuirass": "近衛の氷の胴鎧に、雪の花の印の青い陣羽織。肩に銀の房の肩章。",
    "knight_greaves": "外に青い線の入った、近衛の氷の脚甲。",
    "knight_sabatons": "かかとに銀の拍車をつけた、近衛の氷の鉄靴。",
    "wizard_hat": "王家の書庫の司書の、平たい青い帽子。銀の帯に封蝋の飾りと、一本の羽ペン。",
    "wizard_robe": "高い襟の、青い司書の上着。胸に白いレースのタイと銀のボタン。腰から、名前の消えた頁が下がる。",
    "wizard_legwear": "すそに頁の切れはしが下がる、青い長い下衣。",
    "wizard_shoes": "銀の留め金の、黒い布の靴。",
    "healer_hood": "白いレースの縁飾りのついた、城の侍女の帽子。うしろに長い青いリボンが二本。",
    "healer_robe": "青い服に、レースのふちの白い前掛け。ふくらんだ袖と、胸の封蝋の留め具。",
    "healer_legwear": "青い長いすそと、下からのぞく白いレースのすそ。",
    "healer_shoes": "銀の留め金の、黒い靴。",
    "archer_cap": "王家の狩人の、青い三角帽。左に封蝋の花形の飾り。",
    "archer_jerkin": "黒い狩りの上着に、猟犬の青い首輪をつないだたすき。腰に氷の角笛。",
    "archer_leggings": "白い乗馬の脚衣と、ひざの銀の留め具。",
    "archer_boots": "折り返しのある、黒い長い乗馬靴。",
    "rogue_mask": "黒い頭巾と、両はしが上へはね上がった銀の仮面。額に封蝋の青い石。",
    "rogue_garb": "胸に銀の飾り紐を横に並べた、青い騎兵の上着。左の肩に、白い毛皮のふちの上着をかける。",
    "rogue_leggings": "腿に銀の飾り結びのある、青い騎兵の脚衣。",
    "rogue_tabi": "上のふちがとがった、黒い騎兵の靴。",
    "monk_headband": "額に、上を向いた氷の蹄鉄をつけた青い鉢巻。",
    "monk_gi": "白い道着に、青い打ち合わせと帯。背に雪の花の印。首に封蝋の珠の数珠。",
    "monk_hakama": "青い袴。すそに銀の帯。",
    "monk_sandals": "近衛の氷の底に、青い鼻緒の草鞋。",
}

WEAPON_MAIN = {"sword": 5, "greatsword": 7, "staff": 3, "bell_staff": 4, "bow": 2, "daggers": 4, "gauntlets": 4}
WEAPON_EXTRA = {"staff": ("torn_page", 3), "bow": ("hound_collar", 3), "bell_staff": ("lace_scrap", 2),
                "daggers": ("ice_horseshoe", 2), "gauntlets": ("ice_horseshoe", 3)}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 24, "chest": 32, "legs": 28, "feet": 24}
ARMOR_MATS = {
    "knight": lambda n: [("guard_ice", n + 1), ("castle_ice", 1), ("hound_collar", 1)],
    "wizard": lambda n: [("lace_scrap", n), ("torn_page", 1), ("castle_ice", 1)],
    "healer": lambda n: [("lace_scrap", n), ("castle_ice", 1), ("guard_ice", 1)],
    "archer": lambda n: [("hound_collar", n), ("ice_horseshoe", 1), ("castle_ice", 1)],
    "rogue": lambda n: [("hound_collar", n), ("lace_scrap", 1), ("ice_horseshoe", 1)],
    "monk": lambda n: [("lace_scrap", n), ("ice_horseshoe", 1), ("castle_ice", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        extra = WEAPON_EXTRA.get(suffix, ("guard_ice", 2))
        second = ("hound_collar", 1) if extra[0] == "guard_ice" else ("guard_ice", 1)
        return ing(("castle_ice", WEAPON_MAIN[suffix]), extra, second, ("royal_seal", 1)), 5, 34
    if slot == "offhand":
        return ing(("guard_ice", 6), ("castle_ice", 2), ("ice_horseshoe", 1), ("royal_seal", 1)), 5, 34
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("royal_seal", 1))
    return ing(*mats), (5 if slot == "chest" else 4), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("guard_ice", 2 if suffix in ("greatsword", "shield") else 1), ("castle_ice", 1))
    if job == "knight":
        return ing(("guard_ice", 2 if slot == "chest" else 1))
    if job in ("archer", "rogue"):
        return ing(("hound_collar", 2 if slot == "chest" else 1))
    return ing(("lace_scrap", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "guard_ice", "series": "近衛氷シリーズ", "level": 36, "generation": 2, "factor": 1.36, "durability": 1.18,
    "base": "frost_silver", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe, "repair": repair,
}

if __name__ == "__main__":
    build(SPEC)
