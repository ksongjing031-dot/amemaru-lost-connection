"""12月1日：11階「灼熱の坑道」の職業ごとの装備「灼鋼シリーズ」（6職業の武器7・盾1・防具一式24）と、11階のボスのレア
「掘削の拳」を書き出す。

使い方: python3 tools/datagen/build_gear_scorch_steel.py

Phase 0-A 20章（確定）：第3章の世代は「灼熱の鍛造」（灼鋼・溶岩核・古代回路）、代表の装備は「灼鋼シリーズ → 執行者シリーズ
（15階のレア）」。11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、灼鋼シリーズを第3章のはじめの11階の
シリーズにする（6階の霜銀シリーズと同じ）。11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器を
もっと豪華なものにして」で、武器は職業ごとに一段豪華な形にし、GeckoLib で描く（回る・浮かぶ部品。技の仕組みは変えない）。

こちらで決めたこと【補完】：
- 第3世代・コモン（工房で作る）。Lv44 から（11階の敵は Lv44〜48・ボスは Lv51）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.60倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.30倍
- 素材は11階の灼鋼の原石・掘削の刃先・溶岩の鱗・火の粉の翼膜・消えかけの坑夫の灯・爆ぜ石のかけらと、名のある魔物とボスが持つ
  溶岩の核（武器・盾・胴に1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ
- 熟練度は第3章の上限（8）の手前：武器・盾・胴は6、ほかは5（第2章のシリーズは5と4）
- 11階に布の素材はないので、布と革は火の粉の翼膜をなめしたもの、アーチャーの胴着は溶岩の鱗
- 掘削の拳：Phase 0-A 20章のボスのレア「掘削の拳（拳装備：防御を一部無視）」4%。エピック・第3世代・Lv48・モンク。
  特殊効果「防御を一部無視」（armor_pierce：敵の防御の30%を無視する）
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_scorch_steel_gear.py。仕様書：docs/gear/scorch_steel.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, ing, read, write  # noqa: E402

NAMES = {
    "sword": "灼鋼の翼剣", "greatsword": "灼鋼の翼大剣", "staff": "灼鋼の魔導書", "bell_staff": "灼鋼の聖鈴杖",
    "bow": "灼鋼の翼弓", "daggers": "灼鋼の三日月刃", "gauntlets": "灼鋼の数珠籠手", "shield": "灼鋼の盾",
    "knight_helm": "灼鋼の兜", "knight_cuirass": "灼鋼の胴鎧", "knight_greaves": "灼鋼の脚甲", "knight_sabatons": "灼鋼の鉄靴",
    "wizard_hat": "灼鋼の炉帽", "wizard_robe": "灼鋼の炉衣", "wizard_legwear": "灼鋼の下衣", "wizard_shoes": "灼鋼の布靴",
    "healer_hood": "灼鋼の灯頭巾", "healer_robe": "灼鋼の白衣", "healer_legwear": "灼鋼の白裾", "healer_shoes": "灼鋼の白靴",
    "archer_cap": "灼鋼の翼頭巾", "archer_jerkin": "灼鋼の鱗胴着", "archer_leggings": "灼鋼の鱗脚絆", "archer_boots": "灼鋼の長靴",
    "rogue_mask": "灼鋼の煤除け面", "rogue_garb": "灼鋼の煤装束", "rogue_leggings": "灼鋼の煤脚絆", "rogue_tabi": "灼鋼の足袋",
    "monk_headband": "灼鋼の鉢巻", "monk_gi": "灼鋼の道着", "monk_hakama": "灼鋼の袴", "monk_sandals": "灼鋼の草鞋",
}

DESCRIPTIONS = {
    "sword": "真鍮の翼を左右に広げた鍔の、灼鋼の剣。鍔のまん中に溶岩の核の宝玉。刃の芯を、赤橙の熱の筋が走る。",
    "greatsword": "大きな真鍮の翼の鍔と、溶岩の核の宝玉の両手剣。刃のわきに、青い回路の光の紋章が浮かんで、ゆっくり回る。",
    "staff": "黒曜石の表紙を真鍮の角で留めた魔導書。手の前に開いて浮かび、ページを青い回路の文字が走る。まわりを光る文字の輪が回り、"
             "ページがひとりでにめくれる。",
    "bell_staff": "灼鋼の柄の先に、赤橙に光る輪。輪から下がる三つの真鍮の鈴が、輪にそってゆっくり回る。",
    "bow": "火の粉の翼膜を羽根の板のように重ねた、長い灼鋼の弓。弦は赤橙に光る。",
    "daggers": "三日月の形に反った、灼鋼の双刃。手のまわりを、小さな飛び刃が二つ回る。",
    "gauntlets": "黒曜石の拳の板をはめた、灼鋼の籠手。手首のまわりを、赤橙に光る数珠がめぐる。",
    "shield": "黒曜石の板を真鍮の帯で留めた、灼鋼の盾。まん中に溶岩の核。",
    "knight_helm": "黒曜石の面頬と、前へ反った真鍮の飾りの、灼鋼の兜。",
    "knight_cuirass": "黒曜石の板を重ねた肩当てと、胸に青い回路の円の紋の、灼鋼の胴鎧。真鍮の鋲の帯。",
    "knight_greaves": "膝に黒曜石の板の、灼鋼の脚甲。",
    "knight_sabatons": "つま先に真鍮をかぶせた、灼鋼の鉄靴。",
    "wizard_hat": "つばの広い煤色の帽子。真鍮の帯に、坑夫の遮光眼鏡をかける。",
    "wizard_robe": "煤色の長衣に、赤橙のすそと青い回路の刺繍。胸に真鍮の歯車の留め具。",
    "wizard_legwear": "すその赤橙が、煤色へ溶けていく下衣。",
    "wizard_shoes": "真鍮の留め具の、煤色の布の靴。",
    "healer_hood": "白い頭巾の額に、坑夫の灯をひとつ。",
    "healer_robe": "真鍮のふちどりの白い法衣。腰に、小さな坑夫の灯を下げる。",
    "healer_legwear": "すそに真鍮の帯の、白い長い下衣。",
    "healer_shoes": "真鍮の留め具の、白い靴。",
    "archer_cap": "火喰いコウモリの翼の形の耳当てを下げた、煤色の頭巾。",
    "archer_jerkin": "溶岩トカゲの鱗を重ねた胴着。背の矢筒に、赤橙の羽根の矢。",
    "archer_leggings": "膝に溶岩の鱗の当ての、煤色の脚絆。",
    "archer_boots": "真鍮の留め具の、煤色の長靴。",
    "rogue_mask": "口もとを覆う坑夫の煤除けの面と、煤色の頭巾。",
    "rogue_garb": "煤色の装束に、胸を交差する真鍮の帯。",
    "rogue_leggings": "すねに灼鋼の当ての、煤色の脚絆。",
    "rogue_tabi": "底に灼鋼を張った、煤色の足袋。",
    "monk_headband": "額に真鍮の板を付けた、赤橙の鉢巻。",
    "monk_gi": "赤橙の道着に、煤色の打ち合わせ。首に黒曜石の数珠。",
    "monk_hakama": "煤色の袴。すそに赤橙の帯。",
    "monk_sandals": "灼鋼の底に、真鍮の鼻緒の草鞋。",
}

# 武器：灼鋼の原石の数と、そのほかの材料（どれにも溶岩の核を1つ）
WEAPON_MATS = {
    "sword": [("scorch_ore", 5), ("drill_tip", 2), ("lava_scale", 1)],
    "greatsword": [("scorch_ore", 7), ("drill_tip", 2), ("lava_scale", 1)],
    "staff": [("scorch_ore", 3), ("ember_wing", 3), ("faded_lamp", 1)],
    "bell_staff": [("scorch_ore", 4), ("blast_stone", 3), ("faded_lamp", 1)],
    "bow": [("scorch_ore", 2), ("ember_wing", 3), ("lava_scale", 1)],
    "daggers": [("scorch_ore", 4), ("drill_tip", 2), ("ember_wing", 1)],
    "gauntlets": [("scorch_ore", 4), ("blast_stone", 3), ("drill_tip", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 28, "chest": 36, "legs": 32, "feet": 28}
ARMOR_MATS = {
    "knight": lambda n: [("scorch_ore", n + 1), ("drill_tip", 1), ("lava_scale", 1)],
    "wizard": lambda n: [("ember_wing", n), ("scorch_ore", 1), ("faded_lamp", 1)],
    "healer": lambda n: [("ember_wing", n), ("faded_lamp", 1), ("scorch_ore", 1)],
    "archer": lambda n: [("lava_scale", n), ("ember_wing", 1), ("scorch_ore", 1)],
    "rogue": lambda n: [("ember_wing", n), ("blast_stone", 1), ("scorch_ore", 1)],
    "monk": lambda n: [("ember_wing", n), ("blast_stone", 1), ("drill_tip", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("magma_core", 1)), 6, 38
    if slot == "offhand":
        return ing(("scorch_ore", 6), ("lava_scale", 2), ("drill_tip", 1), ("magma_core", 1)), 6, 38
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("magma_core", 1))
    return ing(*mats), (6 if slot == "chest" else 5), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("scorch_ore", 2 if suffix in ("greatsword", "shield") else 1), ("drill_tip", 1))
    if job == "knight":
        return ing(("scorch_ore", 2 if slot == "chest" else 1))
    if job == "archer":
        return ing(("lava_scale", 2 if slot == "chest" else 1))
    return ing(("ember_wing", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "scorch_steel", "series": "灼鋼シリーズ", "level": 44, "generation": 3, "factor": 1.60, "durability": 1.30,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 11階のボスのレア「掘削の拳」

FIST = "drill_fist"
FIST_NAME = "掘削の拳"
FIST_DESC = ("掘削機兵グランドボーラーの刃を、拳に合わせて打ち直した籠手。拳の先で、小さな掘削の刃が回る。"
             "どんなに硬い鎧も、少しずつ削り取っていく。")
EFFECT_LANG = {"effect.amemaru.armor_pierce": "攻撃が当たるとき、敵の防御の %s%% を無視する"}


def drill_fist():
    write(os.path.join(DATA, "amemaru/equipment", FIST + ".json"), OrderedDict([
        ("slot", "weapon"), ("generation", 3), ("series", "11階のレア装備"), ("rarity", "epic"), ("required_level", 48),
        ("jobs", ["amemaru:monk"]),
        # 霜銀の籠手（攻撃26・HP44）の1.72倍（Lv48）を、レアなので少し上げた【補完】
        ("stats", OrderedDict([("attack", 48), ("hp", 80)])),
        ("durability", 760), ("binding", "on_equip"),
        ("effects", [OrderedDict([("type", "armor_pierce"), ("percent", 30)])]),
        ("rare", True),
        ("repair", ing(("scorch_ore", 2), ("magma_core", 1))),
        ("description", FIST_DESC)]))
    manifest = read(MANIFEST)
    entry = OrderedDict([("id", FIST), ("kind", "fist"), ("model", "geckolib")])
    if any(w["id"] == FIST for w in manifest["weapons"]):
        manifest["weapons"] = [entry if w["id"] == FIST else w for w in manifest["weapons"]]
    else:
        manifest["weapons"].append(entry)
    write(MANIFEST, manifest)
    path = os.path.join(DATA, "tags/items/weapons/monk.json")
    tag = read(path)
    if "amemaru:" + FIST not in tag["values"]:
        tag["values"].append("amemaru:" + FIST)
    write(path, tag)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + FIST] = FIST_NAME
        data.update(EFFECT_LANG)
        write(path, data)
    print(FIST_NAME, "：エピック・Lv48・モンク（防御の30%を無視）")


if __name__ == "__main__":
    build(SPEC)
    drill_fist()
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
