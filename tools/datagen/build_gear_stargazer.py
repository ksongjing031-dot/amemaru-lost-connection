"""12月1日：15階「召喚装置の中枢」の職業ごとの装備「星見シリーズ」（6職業の武器7・盾1・防具一式24）と、15階のボスのレア
「断ち鋏の双剣」「結び直しの外套」を書き出す。

使い方: python3 tools/datagen/build_gear_stargazer.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、第3章の締めの15階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（回る・浮かぶ部品。技の仕組みは変えない）。11階の灼鋼・12階の鍛鉄・13階の白磁・14階の蒼環と
形が重ならないようにする。

こちらで決めたこと【補完】【提案】：
- 名前は「星見シリーズ」【提案】（15階の異界観測環と異界観測所から。空の外の灯を見る、観測の道具の形。15階のテーマ「観測」
  「回路」「断ち切りと結び直し」「七つの灯」を形に入れる：大空洞の黒い岩・青緑の回路の線・観測レンズ・無垢の多面体の白・
  断たれた糸を結び直した白い糸・七つの星）。品の ID の頭は stargazer
- Phase 0-A 21章の「執行者シリーズ（15階のレア）」は、断絶の執行者のレアの装備のシリーズ（10階の女王シリーズと同じ扱い）として、
  別の組で作る。この組は、工房で作る星見シリーズと、20章のボスのレア2つ
- 第3世代・コモン（工房で作る）。Lv60 から（15階の敵は Lv61〜64・ボスは Lv67）
- 数値は霜銀シリーズ（Lv24）の同じ品の2.08倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.54倍
  （4レベルで0.06ずつ。14階は1.48倍）
- 素材は15階の断たれた糸・無垢の多面体・観測レンズ・回路石と、名のある魔物とボスが持つ執行者の鋏のかけら（武器・盾・胴に1つ）。
  19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は11〜14階と同じ：武器・盾・胴は6、ほかは5（第3章の上限の8の手前）
- 15階に皮の素材はないので、布の防具（ウィザード・ヒーラー）と軽装（アーチャー・ローグ・モンク）は、断たれた糸を結び直して
  織った白い布で仕立てる。重鎧（ナイト）と盾は、無垢の多面体を磨いた白い板と、回路石の黒い板
- 断ち鋏の双剣：Phase 0-A 20章のボスのレア「断ち鋏の双剣（短剣：ロスト状態の敵に大ダメージ）」3%。エピック・第3世代・Lv64・
  ローグ。特殊効果「ロスト狩り」（lost_bane：ロストの魔物〈敵の定義の lost。図鑑で白く光る敵〉に与えるダメージ +percent%）。
  数値は霜銀の短剣の2.20倍（Lv64）を、レアなので6%上げた
- 結び直しの外套：20章のボスのレア「結び直しの外套（防具：結び直しの時間が半分）」3%。エピック・第3世代・Lv64・どの職業も着られる
  胴の防具。特殊効果「早結び」（quick_retie：結び直しにかかる時間 −percent%。ロスト状態の結び直しと、15階の断ち切りの結び直し。
  ふたりのどちらかが着ていれば効く）。数値は霜銀の軽装の胴（防御7・HP36・会心2）の2.20倍を、レアなので6%上げた
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_stargazer_gear.py。仕様書：docs/gear/stargazer.md・docs/gear/rare_f15.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "星見の環剣", "greatsword": "星見の観測大剣", "staff": "星見の星図書", "bell_staff": "星見の天球鈴杖",
    "bow": "星見の照準弓", "daggers": "星見の結び糸", "gauntlets": "星見の回路籠手", "shield": "星見の盾",
    "knight_helm": "星見の兜", "knight_cuirass": "星見の胴鎧", "knight_greaves": "星見の脚甲", "knight_sabatons": "星見の鉄靴",
    "wizard_hat": "星見の観測帽", "wizard_robe": "星見の観測衣", "wizard_legwear": "星見の下衣", "wizard_shoes": "星見の短靴",
    "healer_hood": "星見の頭巾", "healer_robe": "星見の法衣", "healer_legwear": "星見の裾", "healer_shoes": "星見の靴",
    "archer_cap": "星見の遠眼帽", "archer_jerkin": "星見の胴着", "archer_leggings": "星見の脚絆", "archer_boots": "星見の長靴",
    "rogue_mask": "星見の面", "rogue_garb": "星見の装束", "rogue_leggings": "星見の細袴", "rogue_tabi": "星見の足袋",
    "monk_headband": "星見の鉢巻", "monk_gi": "星見の道着", "monk_hakama": "星見の袴", "monk_sandals": "星見の草鞋",
}

DESCRIPTIONS = {
    "sword": "黒い回路石の刃に、青緑の回路の線。鍔は小さな観測の環で、二つの白い輪が交わって回る。刃にそって、七つの星がひとつずつ灯る。",
    "greatsword": "無垢の多面体を磨いた白い板を、回路石の芯に重ねた両手剣。鍔に大きな観測レンズ。レンズのまわりを、細い白い輪がめぐる。",
    "staff": "黒い回路石の表紙の書。上に、七つの点を結んだ光の星図が浮かび、ゆっくり回る。頁をめくると、星図の線がつなぎかわる。",
    "bell_staff": "杖の先に、三つの輪を組んだ天球の籠。籠の中で白い鈴が浮かび、輪が回るたびに、澄んだ音が鳴る。",
    "bow": "黒い回路石の腕の先に、二つの観測レンズ。握りの前に照準の輪が浮かぶ。弦は、断たれた糸を結び直した白い糸。",
    "daggers": "細い白い双刃。二つの刃の柄頭を、結び直した白い糸がつなぐ。糸の結び目が、青緑に光る。",
    "gauntlets": "黒い回路石の籠手。手の甲に観測レンズ、指まで青緑の回路の線が走る。手首を、白い輪がめぐる。",
    "shield": "丸い観測環を切り出した盾。黒い回路石の縁に、白い多面体の板。まん中に大きな観測レンズ。",
    "knight_helm": "白い多面体の板の兜。目のすき間の奥に、青緑のレンズ。",
    "knight_cuirass": "白い板と黒い回路石を重ねた胴鎧。胸に青緑の回路の線と、七つの星の印。",
    "knight_greaves": "白い板の脚甲。膝に黒い回路石。",
    "knight_sabatons": "黒い回路石の底の、白い板の鉄靴。",
    "wizard_hat": "観測所の研究員がかぶった、つばの広い黒い帽子。片目の前に、小さな観測レンズを下ろしている。",
    "wizard_robe": "夜空の色の観測衣。すそに七つの星の刺繍、胸に回路の線。",
    "wizard_legwear": "すそに白い星の刺繍の、夜空の色の下衣。",
    "wizard_shoes": "黒い回路石の留め具の、夜空の色の短靴。",
    "healer_hood": "結び直した白い糸の布の頭巾。額に、青緑の小さな結び目。",
    "healer_robe": "結び直した白い糸の布の法衣。胸から肩へ、青緑の結び目の線がつながっている。",
    "healer_legwear": "白い糸の布の裾。すそに青緑の結び目。",
    "healer_shoes": "やわらかい白い糸の布の靴。",
    "archer_cap": "遠くの灯を見るための、二つのレンズの遠眼鏡を額に上げた帽子。",
    "archer_jerkin": "灰色の布の胴着。肩から胸へ、青緑の回路の線と、黒い回路石の留め具。",
    "archer_leggings": "膝に白い板の当ての、灰色の脚絆。",
    "archer_boots": "黒い回路石のつま先の、灰色の長靴。",
    "rogue_mask": "顔の下半分をおおう白い面。目のすき間の奥に、青緑の光。",
    "rogue_garb": "暗がりに溶ける黒い装束。胸を交差する帯に、白い糸を巻いた小さな糸巻き。",
    "rogue_leggings": "すねに白い板の当ての、黒い細袴。",
    "rogue_tabi": "底に回路石を張った、黒い足袋。",
    "monk_headband": "額に小さな観測レンズの、白い鉢巻。",
    "monk_gi": "結び直した白い糸の布の道着。黒い帯に、青緑の回路の線。",
    "monk_hakama": "夜空の色の袴。すそに白い星の刺繍。",
    "monk_sandals": "黒い回路石の底に、白い鼻緒の草鞋。",
}

# 武器：無垢の多面体・回路石などの材料（どれにも執行者の鋏のかけらを1つ）
WEAPON_MATS = {
    "sword": [("sentry_prism", 4), ("circuit_stone", 2), ("severed_thread", 1)],
    "greatsword": [("sentry_prism", 6), ("observer_lens", 2), ("circuit_stone", 1)],
    "staff": [("severed_thread", 4), ("observer_lens", 2), ("circuit_stone", 2)],
    "bell_staff": [("sentry_prism", 3), ("circuit_stone", 2), ("observer_lens", 2)],
    "bow": [("severed_thread", 3), ("observer_lens", 3), ("circuit_stone", 1)],
    "daggers": [("sentry_prism", 3), ("severed_thread", 3), ("circuit_stone", 1)],
    "gauntlets": [("sentry_prism", 4), ("circuit_stone", 2), ("observer_lens", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 33, "chest": 42, "legs": 37, "feet": 33}
ARMOR_MATS = {
    "knight": lambda n: [("sentry_prism", n + 1), ("circuit_stone", 1), ("observer_lens", 1)],
    "wizard": lambda n: [("severed_thread", n), ("observer_lens", 1), ("circuit_stone", 1)],
    "healer": lambda n: [("severed_thread", n), ("sentry_prism", 1), ("circuit_stone", 1)],
    "archer": lambda n: [("severed_thread", n), ("observer_lens", 1), ("sentry_prism", 1)],
    "rogue": lambda n: [("severed_thread", n), ("circuit_stone", 1), ("sentry_prism", 1)],
    "monk": lambda n: [("severed_thread", n), ("observer_lens", 1), ("sentry_prism", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("executor_shard", 1)), 6, 44
    if slot == "offhand":
        return ing(("sentry_prism", 6), ("observer_lens", 2), ("circuit_stone", 1), ("executor_shard", 1)), 6, 44
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("executor_shard", 1))
    return ing(*mats), (6 if slot == "chest" else 5), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("sentry_prism", 2 if suffix in ("greatsword", "shield") else 1), ("circuit_stone", 1))
    if job == "knight":
        return ing(("sentry_prism", 2 if slot == "chest" else 1))
    return ing(("severed_thread", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "stargazer", "series": "星見シリーズ", "level": 60, "generation": 3, "factor": 2.08, "durability": 1.54,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 15階のボスのレア「断ち鋏の双剣」「結び直しの外套」

SHEARS = "severing_shears"
SHEARS_NAME = "断ち鋏の双剣"
SHEARS_DESC = ("断絶の執行者の白い大鋏の、二枚の刃を外して鍛え直した双剣。ロストの魔物の白い糸を、根もとから断つ。二本の柄頭の"
               "あいだに、執行者が断ちきれなかった細い糸が一本、からみついたまま残っている。")
MANTLE = "retie_mantle"
MANTLE_NAME = "結び直しの外套"
MANTLE_DESC = ("断絶の執行者の外套から、千年分の切れた糸を一本ずつ結び直して仕立てた外套。着ていると、仲間と結び直すのが早い"
               "（ふたりのどちらかが着ていれば）。結び目のひとつひとつが、かすかに青緑に光る。")
EFFECT_LANG = {
    "effect.amemaru.lost_bane": "ロストの魔物に与えるダメージ +%s%%",
    "effect.amemaru.quick_retie": "結び直しにかかる時間 −%s%%（ロスト状態の結び直しと、断ち切りの結び直し。ふたりのどちらかが着ていれば）",
}
BANE_PERCENT = 50
RETIE_PERCENT = 50
LV = 64
FACTOR = 2.20        # 霜銀（Lv24）から Lv64：40レベル × 3%
DURABILITY = 1.60    # 4レベルで0.06ずつ（Lv60 は1.54）


def rare_stats(base):
    stats = OrderedDict()
    for key, value in base["stats"].items():
        stats[key] = value if value <= 3 else half_up(value * FACTOR * 1.06)
    return stats


def severing_shears():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_daggers.json"))
    stats = rare_stats(base)
    write(os.path.join(DATA, "amemaru/equipment", SHEARS + ".json"), OrderedDict([
        ("slot", "weapon"), ("generation", 3), ("series", "15階のレア装備"), ("rarity", "epic"), ("required_level", LV),
        ("jobs", ["amemaru:rogue"]),
        ("stats", stats),
        ("durability", half_up(base["durability"] * DURABILITY / 10.0) * 10), ("binding", "on_equip"),
        ("effects", [OrderedDict([("type", "lost_bane"), ("percent", BANE_PERCENT)])]),
        ("rare", True),
        ("repair", ing(("sentry_prism", 2), ("executor_shard", 1))),
        ("description", SHEARS_DESC)]))
    manifest = read(MANIFEST)
    entry = OrderedDict([("id", SHEARS), ("kind", "daggers"), ("model", "geckolib")])
    if not any(w["id"] == SHEARS for w in manifest["weapons"]):
        manifest["weapons"].append(entry)
    else:
        manifest["weapons"] = [entry if w["id"] == SHEARS else w for w in manifest["weapons"]]
    write(MANIFEST, manifest)
    path = os.path.join(DATA, "tags/items/weapons", "rogue.json")
    data = read(path)
    if "amemaru:" + SHEARS not in data["values"]:
        data["values"].append("amemaru:" + SHEARS)
    write(path, data)
    print(SHEARS_NAME, "：エピック・Lv%d・ローグ（ロストの魔物に +%d%%）" % (LV, BANE_PERCENT), dict(stats))


def retie_mantle():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_archer_jerkin.json"))
    stats = rare_stats(base)
    write(os.path.join(DATA, "amemaru/equipment", MANTLE + ".json"), OrderedDict([
        ("slot", "chest"), ("generation", 3), ("series", "15階のレア装備"), ("rarity", "epic"), ("required_level", LV),
        ("jobs", []),
        ("stats", stats),
        ("durability", half_up(base["durability"] * DURABILITY / 10.0) * 10), ("binding", "on_equip"),
        ("effects", [OrderedDict([("type", "quick_retie"), ("percent", RETIE_PERCENT)])]),
        ("rare", True),
        ("repair", ing(("severed_thread", 3), ("executor_shard", 1))),
        ("description", MANTLE_DESC)]))
    manifest = read(MANIFEST)
    if not any(a["series"] == MANTLE for a in manifest["armor"]):
        manifest["armor"].append(OrderedDict([("series", MANTLE), ("pieces", OrderedDict([("chest", MANTLE)]))]))
    write(MANIFEST, manifest)
    print(MANTLE_NAME, "：エピック・Lv%d・どの職業も（胴。結び直しの時間 −%d%%）" % (LV, RETIE_PERCENT), dict(stats))


if __name__ == "__main__":
    build(SPEC)
    severing_shears()
    retie_mantle()
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + SHEARS] = SHEARS_NAME
        data["item.amemaru." + MANTLE] = MANTLE_NAME
        data.update(EFFECT_LANG)
        write(path, data)
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
