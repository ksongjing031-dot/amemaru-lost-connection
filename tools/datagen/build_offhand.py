"""左手の品（1月2日のご指示「もっとオフハンドに持てるアイテムを追加」「NPCと仲良くなることでもらえる小物などにも効果を」）のデータを書き出す。

使い方: python3 tools/datagen/build_offhand.py
作るもの【補完】：
  戦扇（攻め）・香炉（支え）・手鏡（守り）を、章ごとに1つずつ（3×4＝12）。防具工房で作る。抽選・強化・分解・修理は、ほかの装備と同じ
  ゆかりの小物6つと、全員納品の記念品3つ（前は見た目だけ）。抽選はなく、ステータスは持つ人のレベルに合わせて伸びる（scaling）。壊れない
"""
import json
import os
import re

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
RES = os.path.join(ROOT, "src", "main", "resources")
DATA = os.path.join(RES, "data", "amemaru")
LEVEL = 50  # scaling の品の stats に書く目安のレベル

# 章：世代・必要レベル・耐久・工房の熟練度・経験値・相場
TIERS = [(1, 14, 540, 3, 20, 900), (2, 32, 720, 5, 32, 1500), (3, 48, 870, 6, 38, 2000), (4, 64, 1020, 7, 46, 2600)]


def fx(kind, percent, **more):
    return {"type": kind, "percent": percent, **more}


# 名前・品の説明・ステータス・効果・素材（左から2つは修理にも使う）
CRAFTED = {
    "fan": ("戦扇", "左手の品（攻め）", [
        ("bronze_fan", "水路銅の戦扇", "水路の青銅を薄くのばして骨にした扇。あおぐと、刃の先にひとすじ風が乗る。",
         {"attack": 3, "magic": 3}, [fx("extra_damage", 20, chance=8)],
         [("waterway_bronze", 4), ("gnawed_cog", 2), ("catfish_whisker", 1)]),
        ("silent_ice_fan", "静氷の戦扇", "静氷の板を重ねた扇。音を立てずに開き、閉じるときだけ小さく鳴る。",
         {"attack": 6, "magic": 6}, [fx("extra_damage", 25, chance=10)],
         [("silent_ice", 4), ("fish_scale", 2), ("lake_pearl", 1), ("reinforcement_fitting", 1)]),
        ("forged_iron_fan", "鍛鉄の戦扇", "鍛鉄の骨に、火花の模様を焼きつけた重い扇。",
         {"attack": 9, "magic": 9}, [fx("extra_damage", 25, chance=12)],
         [("forged_ingot", 4), ("hammer_pin", 2), ("forge_heart_shard", 1), ("reinforcement_fitting", 1)]),
        ("skyglow_fan", "天輝の戦扇", "白銀の羽を並べた扇。ひと振りで、雲の上の風が吹く。",
         {"attack": 12, "magic": 12}, [fx("extra_damage", 30, chance=12)],
         [("silver_feather", 4), ("skyglow_stone", 2), ("twin_wing_plume", 1), ("reinforcement_fitting", 1)]),
    ]),
    "censer": ("香炉", "左手の品（支え）", [
        ("bronze_censer", "水路銅の香炉", "澱みのゼリーを練った香をたく、小さな香炉。水のにおいがする。",
         {"mp": 15, "heal_power": 2}, [fx("regen", 0.5)],
         [("waterway_bronze", 4), ("murky_gel", 2), ("catfish_whisker", 1)]),
        ("silent_ice_censer", "静氷の香炉", "霧の糸を香にした、冷たい煙の香炉。煙は音もなく、そばの人の息を整える。",
         {"mp": 30, "heal_power": 3}, [fx("regen", 1)],
         [("silent_ice", 4), ("mist_thread", 2), ("lake_pearl", 1), ("reinforcement_fitting", 1)]),
        ("forged_iron_censer", "鍛鉄の香炉", "火花の結晶が、ひとりでに香をたきつづける香炉。",
         {"mp": 45, "heal_power": 4}, [fx("regen", 1), fx("mana_relay", 10, threshold=8)],
         [("forged_ingot", 4), ("spark_ember", 2), ("forge_heart_shard", 1), ("reinforcement_fitting", 1)]),
        ("skyglow_censer", "天輝の香炉", "光の糸をより合わせた香の煙が、雲のかたちで仲間の間をめぐる。",
         {"mp": 60, "heal_power": 5}, [fx("regen", 1.5), fx("mana_relay", 12, threshold=8)],
         [("skyglow_stone", 4), ("light_thread", 2), ("twin_wing_plume", 1), ("reinforcement_fitting", 1)]),
    ]),
    "mirror": ("手鏡", "左手の品（守り）", [
        ("bronze_mirror", "水路銅の手鏡", "みがいた青銅の手鏡。向けられた殺気を、少しだけそらす。",
         {"defense": 3, "hp": 15}, [fx("damage_reduction", 2)],
         [("waterway_bronze", 4), ("flow_crystal", 1), ("catfish_whisker", 1)]),
        ("silent_ice_mirror", "静氷の手鏡", "湖の底の氷を切り出した手鏡。冷たさまで、映して返す。",
         {"defense": 6, "hp": 30}, [fx("damage_reduction", 3), fx("cold_resist", 15)],
         [("silent_ice", 4), ("voice_stone", 2), ("lake_pearl", 1), ("reinforcement_fitting", 1)]),
        ("forged_iron_mirror", "鍛鉄の手鏡", "炉の火にかざして仕上げた、黒い鉄の手鏡。熱をはね返す。",
         {"defense": 9, "hp": 45}, [fx("damage_reduction", 4), fx("heat_resist", 15)],
         [("forged_ingot", 4), ("coolant_gel", 2), ("forge_heart_shard", 1), ("reinforcement_fitting", 1)]),
        ("skyglow_mirror", "天輝の手鏡", "雲鯨の涙石をはめた手鏡。のぞくと、自分の名前を思い出せる。",
         {"defense": 12, "hp": 60}, [fx("damage_reduction", 5), fx("lost_resist", 10)],
         [("skyglow_stone", 4), ("cloud_pearl", 2), ("twin_wing_plume", 1), ("reinforcement_fitting", 1)]),
    ]),
}

# ID・シリーズ・レアリティ・1レベルあたり・効果
GIFTS = [
    ("keepsake_lilia", "リリアゆかりの小物", "rare", {"hp": 0.8}, [fx("regen", 1)]),
    ("keepsake_gard", "ガルドゆかりの小物", "rare", {"defense": 0.1}, [fx("pair_guard", 3, threshold=8)]),
    ("keepsake_doran", "ドランゆかりの小物", "rare", {"attack": 0.1}, [fx("armor_pierce", 5)]),
    ("keepsake_serena", "セレナゆかりの小物", "rare", {"mp": 0.6}, [fx("heal_ward", 5)]),
    ("keepsake_ernesto", "エルネストゆかりの小物", "rare", {"magic": 0.1}, [fx("extra_damage", 25, chance=12, source="skill")]),
    ("keepsake_noa", "ノアゆかりの小物", "rare", {"speed": 0.08}, [fx("lost_resist", 10), fx("quick_retie", 15)]),
    ("memento_monument", "全員納品の記念品", "uncommon", {"defense": 0.06}, [fx("damage_reduction", 1)]),
    ("memento_great_forge", "全員納品の記念品", "uncommon", {"attack": 0.05, "magic": 0.05}, [fx("extra_damage", 15, chance=6)]),
    ("memento_garland", "全員納品の記念品", "uncommon", {"hp": 0.5}, [fx("ally_power", 1, threshold=8)]),
]


def dump(path, value):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(value, ensure_ascii=False, indent=2) + "\n")


def item(name):
    return "amemaru:" + name


def main():
    lang, ids, prices = {}, [], {}
    for family, series, rows in CRAFTED.values():
        for (gen, level, durability, mastery, exp, price), (name, title, text, stats, effects, mats) in zip(TIERS, rows):
            ids.append(name)
            prices[item(name)] = price
            lang["item.amemaru." + name] = title
            dump(os.path.join(DATA, "amemaru", "equipment", name + ".json"), {
                "slot": "offhand", "generation": gen, "series": series, "rarity": "common", "required_level": level, "jobs": [],
                "stats": stats, "durability": durability, "binding": "none", "effects": effects,
                "repair": [{"item": item(mats[0][0]), "count": 2}, {"item": item(mats[1][0]), "count": 1}], "description": text})
            dump(os.path.join(DATA, "recipes", "workshop", name + ".json"), {
                "type": "amemaru:workshop", "workshop": "armor", "mastery": mastery, "mastery_exp": exp,
                "ingredients": [{"item": item(m), "count": c} for m, c in mats], "result": {"item": item(name)}})
    for name, series, rarity, scaling, effects in GIFTS:
        dump(os.path.join(DATA, "amemaru", "equipment", name + ".json"), {
            "slot": "offhand", "generation": 1, "series": series, "rarity": rarity, "required_level": 1, "jobs": [],
            "stats": {k: round(v * LEVEL, 2) for k, v in scaling.items()}, "scaling": scaling, "fixed": True, "durability": 0,
            "binding": "bound", "effects": effects, "rare": True})

    # アイテムの種類（書き方をくずさないように、"offhands" の段だけを入れかえる）
    path = os.path.join(RES, "amemaru", "item_types.json")
    text = open(path, encoding="utf-8").read()
    text = re.sub(r'  "offhands": \[.*?\n  \],\n', "", text, flags=re.S)
    block = '  "offhands": [\n' + ",\n".join('    {\n      "id": "%s"\n    }' % i for i in ids) + "\n  ],\n"
    assert text.count('  "armor": [') == 1
    text = text.replace('  "armor": [', block + '  "armor": [')
    json.loads(text)
    open(path, "w", encoding="utf-8", newline="\n").write(text)

    path = os.path.join(DATA, "amemaru", "market_prices", "default.json")
    market = json.load(open(path, encoding="utf-8"))
    market["prices"] = dict(sorted({**market["prices"], **prices}.items()))
    dump(path, market)

    lang.update({
        "gear_slot.amemaru.offhand_item": "左手の品",
        "screen.amemaru.market.category.offhand": "盾・左手の品",
        "tooltip.amemaru.offhand": "左手に持っている間、効果が出る（両手持ちの武器といっしょでもよい）",
        "tooltip.amemaru.keepsake": "ゆかりの小物",
        "tooltip.amemaru.memento": "全員納品の記念品",
    })
    for code in ("ja_jp", "en_us"):
        path = os.path.join(RES, "assets", "amemaru", "lang", code + ".json")
        data = json.load(open(path, encoding="utf-8"))
        data.update(lang)
        dump(path, data)
    print("offhand", len(ids), "gifts", len(GIFTS))


if __name__ == "__main__":
    main()
