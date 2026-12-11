"""12月1日：12階「溶岩の工房」の職業ごとの装備「鍛鉄シリーズ」（6職業の武器7・盾1・防具一式24）と、12階のボスのレア
「炉心の槌剣」を書き出す。

使い方: python3 tools/datagen/build_gear_forged_iron.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、第3章の2つ目の12階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（回る・浮かぶ部品。技の仕組みは変えない）。11階の灼鋼シリーズと形が重ならないようにする。

こちらで決めたこと【補完】【提案】：
- 名前は「鍛鉄シリーズ」【提案】（12階の素材「鍛鉄の地金」から。12階のテーマ「二人打ち」「結びの鍛造」を形に入れる）
- 第3世代・コモン（工房で作る）。Lv48 から（12階の敵は Lv48〜52・ボスは Lv55）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.72倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.36倍
  （4レベルで0.06ずつ。11階は1.30倍）
- 素材は12階の鍛鉄の地金・槌の留め金・溶鉄のしずく・鋳型のかけら・火花の結晶・番犬の灼牙・冷却材のゲルと、名のある魔物と
  ボスが持つ炉心のかけら（武器・盾・胴に1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は11階と同じ：武器・盾・胴は6、ほかは5（第3章の上限の8の手前）
- 12階に布の素材はないので、布と革の防具は、冷却材のゲルをしみこませた燃えにくい布（工房の前掛けの布）
- 炉心の槌剣：Phase 0-A 20章のボスのレア「炉心の槌剣（両手剣：連携の追撃+10%）」4%。エピック・第3世代・Lv52・ナイト（大剣）。
  特殊効果「連携の追撃」（link_finisher：連携が決まった追撃のダメージ +10%）
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_forged_iron_gear.py。仕様書：docs/gear/forged_iron.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "鍛鉄の双打剣", "greatsword": "鍛鉄の金床大剣", "staff": "鍛鉄の鋳型の書", "bell_staff": "鍛鉄の冷鈴杖",
    "bow": "鍛鉄の歯車弓", "daggers": "鍛鉄の火花刃", "gauntlets": "鍛鉄のふいご籠手", "shield": "鍛鉄の盾",
    "knight_helm": "鍛鉄の兜", "knight_cuirass": "鍛鉄の胴鎧", "knight_greaves": "鍛鉄の脚甲", "knight_sabatons": "鍛鉄の鉄靴",
    "wizard_hat": "鍛鉄の鋳師帽", "wizard_robe": "鍛鉄の鋳師衣", "wizard_legwear": "鍛鉄の下衣", "wizard_shoes": "鍛鉄の革靴",
    "healer_hood": "鍛鉄の冷頭巾", "healer_robe": "鍛鉄の白衣", "healer_legwear": "鍛鉄の白裾", "healer_shoes": "鍛鉄の白靴",
    "archer_cap": "鍛鉄の牙頭巾", "archer_jerkin": "鍛鉄の鋲胴着", "archer_leggings": "鍛鉄の鋲脚絆", "archer_boots": "鍛鉄の長靴",
    "rogue_mask": "鍛鉄の遮光面", "rogue_garb": "鍛鉄の工房装束", "rogue_leggings": "鍛鉄の脚絆", "rogue_tabi": "鍛鉄の足袋",
    "monk_headband": "鍛鉄の鉢巻", "monk_gi": "鍛鉄の道着", "monk_hakama": "鍛鉄の袴", "monk_sandals": "鍛鉄の草鞋",
}

DESCRIPTIONS = {
    "sword": "金床の形の鍔の、鍛鉄の剣。刃の芯が白く焼けて光る。刃の左右に二つの小槌が浮かび、かわるがわる刃を打つ。",
    "greatsword": "大きな金床の鍔の両手剣。刃の芯が白く焼けて光る。刃のまわりを火花の輪が回り、二つの槌が交互に刃を打つ。",
    "staff": "鋳型の鉄板を表紙にした魔導書。手の前に開いて浮かび、ページを溶けた金の文字が走る。上に浮かぶ小さなるつぼが、"
             "ときどき傾いて、光る湯を本へ注ぐ。",
    "bell_staff": "銅の籠の中で、冷却材の青い光の玉が揺れる杖。籠から二つの鍛鉄の鈴が下がり、まわりを青いしずくがめぐる。",
    "bow": "鍛鉄の腕の弓。握りの上と下で銅の歯車がゆっくり回り、腕の先の滑車を通る弦が金色に光る。",
    "daggers": "番犬の牙のように刻んだ刃の、鍛鉄の双刃。刃のふちが白く焼けて光り、手のまわりを火花がめぐる。",
    "gauntlets": "金床の面を拳にはめた、鍛鉄の籠手。手首の小さなふいごが息をするたび、継ぎ目が白く光る。",
    "shield": "槌目の残る鍛鉄の盾。銅のふちと、まん中の金床の紋。紋の上に、冷却材の青いガラス。",
    "knight_helm": "槌目の残る鍛鉄の兜。頭の上に、金床の角の形の飾り。",
    "knight_cuirass": "槌目の残る鍛鉄の胴鎧。銅の帯と鋲、胸のまん中に冷却材の青いガラスの小窓。",
    "knight_greaves": "膝に銅の当ての、鍛鉄の脚甲。",
    "knight_sabatons": "つま先に銅をかぶせた、鍛鉄の鉄靴。",
    "wizard_hat": "鋳物師の高い帽子。銅の帯に、小さな鋳型の印。",
    "wizard_robe": "黒い長衣の上に、工房の革の前掛け。腰に冷却材の小瓶を三つ下げる。",
    "wizard_legwear": "すそが煤で黒い、長い下衣。",
    "wizard_shoes": "銅の留め具の、革の靴。",
    "healer_hood": "白い頭巾の額に、冷却材の青いガラスをはめた銅の輪。",
    "healer_robe": "銅のふちどりの白い法衣。胸に、冷却材の小瓶を斜めに並べた帯。",
    "healer_legwear": "すそに銅の帯の、白い長い下衣。",
    "healer_shoes": "銅の留め具の、白い靴。",
    "archer_cap": "番犬の牙を額に並べた、革の頭巾。",
    "archer_jerkin": "鍛鉄の鋲を打った革の胴着。背の矢筒に、火花の色の羽根の矢。",
    "archer_leggings": "膝に鍛鉄の当ての、革の脚絆。",
    "archer_boots": "銅の留め具の、革の長靴。",
    "rogue_mask": "工房の遮光眼鏡（青いレンズ）と、口もとを覆う煤色の布。",
    "rogue_garb": "煤色の装束に、革の前掛けと、胸を交差する銅の帯。",
    "rogue_leggings": "すねに鍛鉄の当ての、煤色の脚絆。",
    "rogue_tabi": "底に鍛鉄を張った、煤色の足袋。",
    "monk_headband": "額に小さな金床の紋の、白い鉢巻。",
    "monk_gi": "煤色の道着に、革の前掛けの帯。前腕に鍛鉄の当て。",
    "monk_hakama": "煤色の袴。すそに銅の帯。",
    "monk_sandals": "鍛鉄の底に、銅の鼻緒の草鞋。",
}

# 武器：鍛鉄の地金の数と、そのほかの材料（どれにも炉心のかけらを1つ）
WEAPON_MATS = {
    "sword": [("forged_ingot", 5), ("hammer_pin", 2), ("molten_drop", 1)],
    "greatsword": [("forged_ingot", 7), ("hammer_pin", 2), ("molten_drop", 1)],
    "staff": [("forged_ingot", 3), ("mold_shard", 3), ("spark_ember", 1)],
    "bell_staff": [("forged_ingot", 4), ("coolant_gel", 3), ("spark_ember", 1)],
    "bow": [("forged_ingot", 2), ("hammer_pin", 3), ("hound_fang", 1)],
    "daggers": [("forged_ingot", 4), ("hound_fang", 2), ("spark_ember", 1)],
    "gauntlets": [("forged_ingot", 4), ("mold_shard", 3), ("hammer_pin", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 30, "chest": 38, "legs": 34, "feet": 30}
ARMOR_MATS = {
    "knight": lambda n: [("forged_ingot", n + 1), ("hammer_pin", 1), ("mold_shard", 1)],
    "wizard": lambda n: [("coolant_gel", n), ("spark_ember", 1), ("forged_ingot", 1)],
    "healer": lambda n: [("coolant_gel", n), ("molten_drop", 1), ("forged_ingot", 1)],
    "archer": lambda n: [("coolant_gel", n), ("hound_fang", 1), ("forged_ingot", 1)],
    "rogue": lambda n: [("coolant_gel", n), ("spark_ember", 1), ("hammer_pin", 1)],
    "monk": lambda n: [("coolant_gel", n), ("hound_fang", 1), ("hammer_pin", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("forge_heart_shard", 1)), 6, 40
    if slot == "offhand":
        return ing(("forged_ingot", 6), ("mold_shard", 2), ("hammer_pin", 1), ("forge_heart_shard", 1)), 6, 40
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("forge_heart_shard", 1))
    return ing(*mats), (6 if slot == "chest" else 5), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("forged_ingot", 2 if suffix in ("greatsword", "shield") else 1), ("hammer_pin", 1))
    if job == "knight":
        return ing(("forged_ingot", 2 if slot == "chest" else 1))
    return ing(("coolant_gel", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "forged_iron", "series": "鍛鉄シリーズ", "level": 48, "generation": 3, "factor": 1.72, "durability": 1.36,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 12階のボスのレア「炉心の槌剣」

SWORD = "core_hammer_sword"
SWORD_NAME = "炉心の槌剣"
SWORD_DESC = ("炉心の巨人フォージハートの大槌の頭を、鍔に打ちこんだ両手剣。鍔のまん中で、小さな炉心が脈を打って燃える。"
              "ふたりで打つ一撃に、もうひと打ちの重さが乗る。")
EFFECT_LANG = {"effect.amemaru.link_finisher": "連携が決まった追撃のダメージ +%s%%"}


def core_hammer_sword():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_greatsword.json"))
    # 霜銀の大剣（攻撃45）の1.84倍（Lv52。6階からの「1レベルで3%」の続き）を、レアなので6%上げた（掘削の拳と同じくらい）【補完】
    stats = OrderedDict()
    for key, value in base["stats"].items():
        stats[key] = value if value <= 3 else half_up(value * 1.84 * 1.06)
    write(os.path.join(DATA, "amemaru/equipment", SWORD + ".json"), OrderedDict([
        ("slot", "weapon"), ("generation", 3), ("series", "12階のレア装備"), ("rarity", "epic"), ("required_level", 52),
        ("jobs", ["amemaru:knight"]),
        ("stats", stats),
        # 耐久：霜銀の大剣（600）の1.42倍（Lv52。4レベルで0.06ずつ）
        ("durability", 860), ("binding", "on_equip"),
        ("effects", [OrderedDict([("type", "link_finisher"), ("percent", 10)])]),
        ("rare", True),
        ("repair", ing(("forged_ingot", 2), ("forge_heart_shard", 1))),
        ("description", SWORD_DESC)]))
    manifest = read(MANIFEST)
    entry = OrderedDict([("id", SWORD), ("kind", "greatsword"), ("model", "geckolib")])
    if any(w["id"] == SWORD for w in manifest["weapons"]):
        manifest["weapons"] = [entry if w["id"] == SWORD else w for w in manifest["weapons"]]
    else:
        manifest["weapons"].append(entry)
    write(MANIFEST, manifest)
    path = os.path.join(DATA, "tags/items/weapons/knight.json")
    tag = read(path)
    if "amemaru:" + SWORD not in tag["values"]:
        tag["values"].append("amemaru:" + SWORD)
    write(path, tag)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + SWORD] = SWORD_NAME
        data.update(EFFECT_LANG)
        write(path, data)
    print(SWORD_NAME, "：エピック・Lv52・ナイト（連携が決まった追撃のダメージ +10%）", dict(stats))


if __name__ == "__main__":
    build(SPEC)
    core_hammer_sword()
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
