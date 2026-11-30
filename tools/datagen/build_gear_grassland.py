"""11月30日：1階「草原」の防具「草原シリーズ」（重鎧・法衣・軽装の3系統。1〜2階は職業どうしで分け合う）を書き出す。

使い方: python3 tools/datagen/build_gear_grassland.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう、アクセサリーは章ごとのままにしてください」と、
そのときのお答え「1階からそろえる」（1〜10階のどの階にも、その階の武器と防具がそろうようにする）・「今のまま階ごと」
（アクセサリーは変えない）から。1階には武器（見習い装備）しかなく、防具がなかったので、1階の素材で作る防具を足す。

決まっていること：
- 11月23日に決定：1〜2階は見習い装備と古代石シリーズ。防具は重鎧・法衣・軽装の3系統を、職業どうしで分け合う
  （重鎧＝ナイト、法衣＝ウィザード・ヒーラー、軽装＝アーチャー・ローグ・モンク）。3階からは職業ごと
- 20章：職業ごとの見た目の方向性（ナイトは重い金属鎧、ウィザードはローブ、ヒーラーは白い法衣と鈴、アーチャーは軽い革と
  羽根飾り、ローグは黒い軽装と布、モンクは道着と籠手）

こちらで決めたこと【補完】：
- 第1世代・コモン（防具工房で作る。熟練度1）。Lv3 から（1階のおすすめ Lv1〜8。見張りの石刃などの1階のレアは Lv8〜10）
- 数値は、古代石シリーズ（Lv10）の同じ場所の品の半分くらい（1より小さくはしない）
- 素材は1階の苔鉄・ツノモフの毛玉・欠けた牙・結晶蜂の針（どれも1階の雑魚から落ちる）。重鎧は綿入れの上に苔鉄の小板、
  法衣はツノモフの毛と草を編んだ帽子、軽装は欠け牙の狼の革とツノモフの毛の耳当て

書き出すもの：equipment/*.json、recipes/workshop/*.json、item_types.json（防具のシリーズ）、言語。
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_grassland_gear.py。仕様書：docs/gear/grassland.md
"""
import json
import os
from collections import OrderedDict

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(ROOT, "src/main/resources/data/amemaru")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/amemaru")
MANIFEST = os.path.join(ROOT, "src/main/resources/amemaru/item_types.json")

LEVEL = 3
GENERATION = 1
SERIES = "草原シリーズ"


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def ing(*pairs):
    return [{"item": "amemaru:" + item, "count": count} for item, count in pairs]


# 系統 → (モデルのID, 系統の名前, 使える職業, 胴の耐久, [(ID, 場所, 名前, 数値, 材料, 熟練度, 経験, 修理, 説明), ...])
FAMILIES = OrderedDict([
    ("plate", ("grassland_plate", "重鎧", ["knight"], 220, [
        ("grassland_helm", "head", "草原の鍋兜", {"defense": 1, "hp": 7},
         ing(("moss_iron", 2), ("tsunomofu_fluff", 1)), 1, 6, ing(("moss_iron", 1)),
         "苔鉄を打ち出した、つばの広い鍋のような兜。両わきに、ツノモフの柔らかな角を模した小さな飾りがつく。"),
        ("grassland_cuirass", "chest", "草原の綿入れ鎧", {"defense": 2, "hp": 11},
         ing(("tsunomofu_fluff", 3), ("moss_iron", 2), ("chipped_fang", 1)), 1, 8, ing(("tsunomofu_fluff", 1), ("moss_iron", 1)),
         "ツノモフの毛を詰めて菱目に縫った綿入れに、苔鉄の胸板を当てた鎧。腰に、草の色の垂れ布。"),
        ("grassland_greaves", "legs", "草原の脚当て", {"defense": 2, "hp": 9},
         ing(("tsunomofu_fluff", 2), ("moss_iron", 1), ("chipped_fang", 1)), 1, 6, ing(("tsunomofu_fluff", 1)),
         "綿入れの脚衣に、苔鉄の膝当てと革の帯。"),
        ("grassland_sabatons", "feet", "草原の鉄靴", {"defense": 1, "hp": 5},
         ing(("chipped_fang", 2), ("moss_iron", 1), ("tsunomofu_fluff", 1)), 1, 6, ing(("chipped_fang", 1)),
         "つま先に苔鉄をかぶせた革の靴。口に、ツノモフの白い毛のふち。"),
    ])),
    ("cloth", ("grassland_cloth", "法衣", ["wizard", "healer"], 190, [
        ("grassland_hat", "head", "草原の旅帽", {"defense": 1, "mp": 9, "magic": 1},
         ing(("tsunomofu_fluff", 2), ("bee_stinger", 1)), 1, 6, ing(("tsunomofu_fluff", 1)),
         "草原の長い草を編んだ、つばの広い旅帽。草の色のリボンに、ツノモフの毛の玉がひとつ。"),
        ("grassland_robe", "chest", "草原の旅衣", {"defense": 1, "mp": 14, "magic": 1},
         ing(("tsunomofu_fluff", 4), ("bee_stinger", 1), ("crystal_shard", 1)), 1, 8, ing(("tsunomofu_fluff", 1)),
         "生成りの毛の長衣に、草の色の肩掛け。背に麦の穂の縫い取り。腰の紐に、結晶蜂の針の小さな飾り。"),
        ("grassland_skirt", "legs", "草原の長裾", {"defense": 1, "mp": 9},
         ing(("tsunomofu_fluff", 3), ("bee_stinger", 1)), 1, 6, ing(("tsunomofu_fluff", 1)),
         "すそを草の色で縁どった、生成りの長い裾。"),
        ("grassland_slippers", "feet", "草原の布靴", {"defense": 1, "mp": 5},
         ing(("tsunomofu_fluff", 2), ("chipped_fang", 1)), 1, 6, ing(("tsunomofu_fluff", 1)),
         "やわらかな革の布靴。甲に、ツノモフの毛の玉。"),
    ])),
    ("light", ("grassland_light", "軽装", ["archer", "rogue", "monk"], 200, [
        ("grassland_cap", "head", "草原の耳当て帽", {"defense": 1, "hp": 5, "crit": 1},
         ing(("chipped_fang", 1), ("tsunomofu_fluff", 2)), 1, 6, ing(("tsunomofu_fluff", 1)),
         "欠け牙の狼の革の帽子に、ツノモフの毛の耳当て。額に、欠けた牙の飾り。"),
        ("grassland_vest", "chest", "草原の革胴着", {"defense": 2, "hp": 9},
         ing(("chipped_fang", 3), ("tsunomofu_fluff", 2), ("moss_iron", 1)), 1, 8, ing(("chipped_fang", 1), ("tsunomofu_fluff", 1)),
         "草の色の上着に、前の開いた革の胴着。首まわりに、ツノモフの毛の襟。胸に、欠けた牙の首飾り。"),
        ("grassland_leggings", "legs", "草原の革脚絆", {"defense": 1, "hp": 7},
         ing(("chipped_fang", 2), ("tsunomofu_fluff", 1)), 1, 6, ing(("chipped_fang", 1)),
         "膝に草の色の当て布をした、革の脚絆。"),
        ("grassland_shoes", "feet", "草原の巻き革靴", {"defense": 1, "hp": 2, "speed": 1},
         ing(("chipped_fang", 1), ("tsunomofu_fluff", 1)), 1, 6, ing(("chipped_fang", 1)),
         "足首に草の紐を巻いた、軽い革の靴。草原を音もなく歩ける。"),
    ])),
])


def recipe(mastery, exp, ingredients, item):
    return {"type": "amemaru:workshop", "workshop": "armor", "mastery": mastery, "mastery_exp": exp, "ingredients": ingredients,
            "result": {"item": "amemaru:" + item}}


def main():
    lang = OrderedDict()
    manifest = json.load(open(MANIFEST, encoding="utf-8"))
    series_ids = {a["series"] for a in manifest["armor"]}
    count = 0
    for key, (series, family, jobs, durability, pieces) in FAMILIES.items():
        slots = OrderedDict()
        for item, slot, name, stats, materials, mastery, exp, repair, desc in pieces:
            write(os.path.join(DATA, "amemaru/equipment", item + ".json"), {
                "slot": slot, "generation": GENERATION, "series": SERIES + "（" + family + "）", "rarity": "common",
                "required_level": LEVEL, "jobs": ["amemaru:" + j for j in jobs], "stats": stats,
                "durability": durability if slot == "chest" else durability - 30, "binding": "none", "repair": repair,
                "description": desc})
            write(os.path.join(DATA, "recipes/workshop", item + ".json"), recipe(mastery, exp, materials, item))
            slots[slot] = item
            lang["item.amemaru." + item] = name
            count += 1
        if series not in series_ids:
            manifest["armor"].append({"series": series, "pieces": dict(slots)})
    write(MANIFEST, manifest)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = json.load(open(path, encoding="utf-8"))
        data.update(lang)
        write(path, data)
    print("草原シリーズ：防具", count, "品（3系統）")


if __name__ == "__main__":
    main()
