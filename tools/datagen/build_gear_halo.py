"""12月1日：14階「封印された実験区画」の職業ごとの装備「蒼環シリーズ」（6職業の武器7・盾1・防具一式24）と、14階のボスのレア
「同期の弓」を書き出す。

使い方: python3 tools/datagen/build_gear_halo.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、第3章の4つ目の14階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（回る・浮かぶ部品。技の仕組みは変えない）。11階の灼鋼・12階の鍛鉄・13階の白磁と形が重ならない
ようにする。

こちらで決めたこと【補完】【提案】：
- 名前は「蒼環シリーズ」【提案】（14階の同期体の頭の上の蒼い輪・同期実験場の椅子の輪・封印の環から。14階のテーマ「同期」
  「封印」「隔離」「警報」を形に入れる：封印盤の4つの印・隔壁の鋼板と黄と黒の縞・赤い警報灯・同期の糸の光・欠落の白）。
  品の ID の頭は halo（蒼い輪）
- 第3世代・コモン（工房で作る）。Lv56 から（14階の敵は Lv56〜60・ボスは Lv63）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.96倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.48倍
  （4レベルで0.06ずつ。13階は1.42倍）
- 素材は14階の隔壁の鋼板・同期の糸・警報灯のレンズ・欠落の粉・被験者の名札・同期回路の線と、名のある魔物とボスが持つ同期核の
  かけら（武器・盾・胴に1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は11〜13階と同じ：武器・盾・胴は6、ほかは5（第3章の上限の8の手前）
- 14階に皮の素材はないので、布の防具（ウィザード・ヒーラー）と軽装（アーチャー・ローグ・モンク）は、同期の糸を織った布で
  仕立てる（同期服と同じ、薄くて丈夫な布）。重鎧（ナイト）と盾は隔壁の鋼板
- 同期の弓：Phase 0-A 20章のボスのレア「同期の弓（弓：同じ敵を狙う味方がいると攻撃+）」3%。エピック・第3世代・Lv60・
  アーチャー。特殊効果「同期の照準」（shared_aim：同じ敵を threshold 秒のうちに攻撃した、ほかの味方1人ごとに、その敵に与える
  ダメージ +percent%。3人まで）。数値は霜銀の弓の2.08倍（Lv60）を、レアなので6%上げた
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_halo_gear.py。仕様書：docs/gear/halo.md・docs/gear/rare_f14.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "蒼環の封印剣", "greatsword": "蒼環の隔壁大剣", "staff": "蒼環の鏡写しの書", "bell_staff": "蒼環の遊環鈴杖",
    "bow": "蒼環の警報弓", "daggers": "蒼環の糸断ち", "gauntlets": "蒼環の隔離籠手", "shield": "蒼環の盾",
    "knight_helm": "蒼環の兜", "knight_cuirass": "蒼環の胴鎧", "knight_greaves": "蒼環の脚甲", "knight_sabatons": "蒼環の鉄靴",
    "wizard_hat": "蒼環の同期冠", "wizard_robe": "蒼環の研究衣", "wizard_legwear": "蒼環の下衣", "wizard_shoes": "蒼環の短靴",
    "healer_hood": "蒼環の光輪頭巾", "healer_robe": "蒼環の同期服", "healer_legwear": "蒼環の同期裾", "healer_shoes": "蒼環の同期靴",
    "archer_cap": "蒼環の監視帽", "archer_jerkin": "蒼環の監視胴着", "archer_leggings": "蒼環の監視脚絆", "archer_boots": "蒼環の長靴",
    "rogue_mask": "蒼環の防護面", "rogue_garb": "蒼環の潜入装束", "rogue_leggings": "蒼環の脚絆", "rogue_tabi": "蒼環の足袋",
    "monk_headband": "蒼環の鉢巻", "monk_gi": "蒼環の訓練着", "monk_hakama": "蒼環の袴", "monk_sandals": "蒼環の草鞋",
}

DESCRIPTIONS = {
    "sword": "隔壁の鋼の剣。鍔は丸い封印盤で、四つの印がひとつずつ蒼く灯る。刃の上を、細い蒼い輪がめぐる。",
    "greatsword": "隔壁の鋼板を重ねた、幅の広い両手剣。根もとに黄と黒の縞。鍔の上で、赤い警報灯がゆっくり回る。",
    "staff": "封印の留め金の、黒い鋼の表紙の書。となりに、白く透けた同じ書が浮かび、頁のめくれまで鏡のように写す。",
    "bell_staff": "隔壁の鋼の柄の先に、蒼く光る大きな輪。輪に通した四つの小さな白い輪が、歩くたびに澄んだ音を立てる。",
    "bow": "隔壁の鋼の腕の、黄と黒の縞の弓。腕の先の二つの赤い警報灯が、かわるがわる灯る。弦は蒼く光る同期の糸。",
    "daggers": "同期の糸を断つための、細い黒い双刃。刃のふちが蒼く光る。手のまわりを、二重のらせんの光の粒がめぐる。",
    "gauntlets": "隔離兵器の壁の発生器を、手の甲に据えた籠手。二本の角の先が蒼く灯り、手首を蒼い輪がめぐる。",
    "shield": "非常隔壁の扉を切り出した、四角い鋼の盾。下のふちに黄と黒の縞、上に赤い警報灯、まん中に丸い封印盤。",
    "knight_helm": "隔壁の鋼の兜。目のすき間に赤い警報のガラス、頭の上に黄と黒の縞の板。",
    "knight_cuirass": "隔壁の鋼板を重ねた胴鎧。胸に丸い封印盤、肩当てに黄と黒の縞。",
    "knight_greaves": "隔壁の鋼板の脚甲。膝に黄と黒の縞。",
    "knight_sabatons": "厚い鋼の底の、隔壁の鋼の鉄靴。",
    "wizard_hat": "同期実験の研究員がつけた、頭をめぐる細い輪。こめかみに二つの小さな受信器。",
    "wizard_robe": "深い青緑の、襟の高い研究衣。胸に被験者を見守った当番の札、すそに同期の糸の線。",
    "wizard_legwear": "すそに蒼い線の、深い青緑の下衣。",
    "wizard_shoes": "黒い鋼の留め具の、同期の布の短靴。",
    "healer_hood": "銀色の同期の布の頭巾。頭の上に、同期体と同じ蒼い輪が浮かぶ。",
    "healer_robe": "実験の日に、被験者たちが着た銀白の同期服。体をめぐる蒼い糸の線と、胸の番号の札。",
    "healer_legwear": "蒼い糸の線の、銀白の同期服の裾。",
    "healer_shoes": "銀白の、底のやわらかい同期服の靴。",
    "archer_cap": "警報の監視員がかぶった、鋼のひさしの帽子。目の前に赤い警報のレンズを下ろしている。",
    "archer_jerkin": "灰色の同期の布の胴着。左の腕に黄と黒の縞の腕章、肩に赤い警報灯。",
    "archer_leggings": "膝に鋼の当ての、灰色の脚絆。",
    "archer_boots": "鋼のつま先の、灰色の長靴。",
    "rogue_mask": "封鎖された区画を抜けるための、防護の面。口もとに二つの丸いろ過の筒、目は蒼いガラス。",
    "rogue_garb": "暗がりに溶ける黒灰の装束。胸を交差する帯に、同期の糸を巻いた小さな糸巻き。",
    "rogue_leggings": "すねに鋼の当ての、黒灰の脚絆。",
    "rogue_tabi": "底に鋼を張った、黒灰の足袋。",
    "monk_headband": "額に小さな蒼い輪の、銀白の鉢巻。",
    "monk_gi": "同期訓練棟の、銀白の訓練着。胸に被験者の番号の札、袖口に蒼い糸の線。",
    "monk_hakama": "深い青緑の袴。すそに蒼い線。",
    "monk_sandals": "鋼の底に、青緑の鼻緒の草鞋。",
}

# 武器：隔壁の鋼板などの材料（どれにも同期核のかけらを1つ）
WEAPON_MATS = {
    "sword": [("bulkhead_plate", 5), ("sync_coil", 2), ("sync_thread", 1)],
    "greatsword": [("bulkhead_plate", 7), ("alarm_lens", 2), ("sync_coil", 1)],
    "staff": [("sync_thread", 4), ("lacuna_dust", 3), ("sync_coil", 1)],
    "bell_staff": [("bulkhead_plate", 3), ("sync_coil", 3), ("sync_thread", 1)],
    "bow": [("bulkhead_plate", 2), ("alarm_lens", 3), ("sync_thread", 1)],
    "daggers": [("bulkhead_plate", 4), ("sync_thread", 2), ("lacuna_dust", 1)],
    "gauntlets": [("bulkhead_plate", 4), ("lacuna_dust", 3), ("sync_coil", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 32, "chest": 40, "legs": 36, "feet": 32}
ARMOR_MATS = {
    "knight": lambda n: [("bulkhead_plate", n + 1), ("sync_coil", 1), ("alarm_lens", 1)],
    "wizard": lambda n: [("sync_thread", n), ("subject_tag", 1), ("sync_coil", 1)],
    "healer": lambda n: [("sync_thread", n), ("lacuna_dust", 1), ("sync_coil", 1)],
    "archer": lambda n: [("sync_thread", n), ("alarm_lens", 1), ("bulkhead_plate", 1)],
    "rogue": lambda n: [("sync_thread", n), ("lacuna_dust", 1), ("bulkhead_plate", 1)],
    "monk": lambda n: [("sync_thread", n), ("subject_tag", 1), ("bulkhead_plate", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("chorus_core_shard", 1)), 6, 42
    if slot == "offhand":
        return ing(("bulkhead_plate", 6), ("alarm_lens", 2), ("sync_coil", 1), ("chorus_core_shard", 1)), 6, 42
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("chorus_core_shard", 1))
    return ing(*mats), (6 if slot == "chest" else 5), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("bulkhead_plate", 2 if suffix in ("greatsword", "shield") else 1), ("sync_coil", 1))
    if job == "knight":
        return ing(("bulkhead_plate", 2 if slot == "chest" else 1))
    return ing(("sync_thread", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "halo", "series": "蒼環シリーズ", "level": 56, "generation": 3, "factor": 1.96, "durability": 1.48,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 14階のボスのレア「同期の弓」

BOW = "sync_bow"
BOW_NAME = "同期の弓"
BOW_DESC = ("同期体の集合コーラスの、ほどけた同期の糸をより合わせて弦にした弓。二つの白い輪を合わせた腕のあいだで、三本の糸が"
            "ひとつの弦に結ばれる。仲間と同じ敵を狙うと、糸がそろって鳴り、矢が重くなる。")
EFFECT_LANG = {"effect.amemaru.shared_aim": "同じ敵を%s秒のうちに攻撃した味方1人ごとに、その敵に与えるダメージ +%s%%（3人まで）"}
AIM_SECONDS = 5
AIM_PERCENT = 8


def sync_bow():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_bow.json"))
    # 霜銀の弓（攻撃26・会心4）の2.08倍（Lv60。6階からの「1レベルで3%」の続き）を、レアなので6%上げた【補完】
    stats = OrderedDict()
    for key, value in base["stats"].items():
        stats[key] = value if value <= 3 else half_up(value * 2.08 * 1.06)
    write(os.path.join(DATA, "amemaru/equipment", BOW + ".json"), OrderedDict([
        ("slot", "weapon"), ("generation", 3), ("series", "14階のレア装備"), ("rarity", "epic"), ("required_level", 60),
        ("jobs", ["amemaru:archer"]),
        ("stats", stats),
        # 耐久：霜銀の弓（550）の1.54倍（Lv60。4レベルで0.06ずつ）
        ("durability", half_up(base["durability"] * 1.54 / 10.0) * 10), ("binding", "on_equip"),
        ("effects", [OrderedDict([("type", "shared_aim"), ("percent", AIM_PERCENT), ("threshold", AIM_SECONDS)])]),
        ("rare", True),
        ("repair", ing(("sync_thread", 2), ("chorus_core_shard", 1))),
        ("description", BOW_DESC)]))
    manifest = read(MANIFEST)
    entry = OrderedDict([("id", BOW), ("kind", "bow"), ("model", "geckolib")])
    if not any(w["id"] == BOW for w in manifest["weapons"]):
        manifest["weapons"].append(entry)
    else:
        manifest["weapons"] = [entry if w["id"] == BOW else w for w in manifest["weapons"]]
    write(MANIFEST, manifest)
    path = os.path.join(DATA, "tags/items/weapons", "archer.json")
    data = read(path)
    if "amemaru:" + BOW not in data["values"]:
        data["values"].append("amemaru:" + BOW)
    write(path, data)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + BOW] = BOW_NAME
        data.update(EFFECT_LANG)
        write(path, data)
    print(BOW_NAME, "：エピック・Lv60・アーチャー（同じ敵を狙う味方1人ごとに +%d%%。%d秒・3人まで）" % (AIM_PERCENT, AIM_SECONDS),
          dict(stats))


if __name__ == "__main__":
    build(SPEC)
    sync_bow()
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
