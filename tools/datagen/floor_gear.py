"""階ごとの工房の装備（6職業の武器7・盾1・防具一式24）を書き出す共通の道具（11月30日）。

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で、4・5・7・8・9・10階に
1つずつシリーズを足すときに使う。階ごとのスクリプト（build_gear_prayer.py など）は、名前・説明・材料・数値の倍率だけを書く。

- 品の ID は「<頭の名前>_<決まった後ろの名前>」。後ろの名前は霜銀シリーズと流紋シリーズと同じ（knight_helm・wizard_robe など）
- 数値は、もとのシリーズ（第1世代は流紋シリーズ Lv15、第2世代は霜銀シリーズ Lv24）の同じ品に倍率をかける。3以下の小さな数
  （会心・速さ・回復量など）は、はね上がらないよう、そのまま【補完】
- 第2世代（6階から）は、19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ使う
"""
import json
import math
import os
from collections import OrderedDict

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(ROOT, "src/main/resources/data/amemaru")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/amemaru")
MANIFEST = os.path.join(ROOT, "src/main/resources/amemaru/item_types.json")

JOB_NAMES = OrderedDict([("knight", "ナイト"), ("wizard", "ウィザード"), ("healer", "ヒーラー"), ("archer", "アーチャー"),
                         ("rogue", "ローグ"), ("monk", "モンク")])

# 武器：(後ろの名前, 種類（item_types）, 職業)
WEAPON_SLOTS = [("sword", "sword", "knight"), ("greatsword", "greatsword", "knight"), ("staff", "staff", "wizard"),
                ("bell_staff", "bell_staff", "healer"), ("bow", "bow", "archer"), ("daggers", "daggers", "rogue"),
                ("gauntlets", "fist", "monk")]
# 防具：職業 → 頭・胴・脚・足の後ろの名前
ARMOR_SLOTS = OrderedDict([
    ("knight", ("helm", "cuirass", "greaves", "sabatons")),
    ("wizard", ("hat", "robe", "legwear", "shoes")),
    ("healer", ("hood", "robe", "legwear", "shoes")),
    ("archer", ("cap", "jerkin", "leggings", "boots")),
    ("rogue", ("mask", "garb", "leggings", "tabi")),
    ("monk", ("headband", "gi", "hakama", "sandals")),
])
SLOT_KEYS = ("head", "chest", "legs", "feet")


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def read(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def ing(*pairs):
    return [{"item": "amemaru:" + item, "count": count} for item, count in pairs]


def scale_stats(stats, factor):
    out = OrderedDict()
    for key, value in stats.items():
        out[key] = value if value <= 3 else half_up(value * factor)
    return out


def half_up(x):
    """四捨五入（Python の round は .5 を偶数へ寄せるので使わない）。"""
    return int(math.floor(x + 0.5))


def weapon_ids(prefix):
    return [prefix + "_" + s for s, _, _ in WEAPON_SLOTS]


def armor_ids(prefix):
    return [prefix + "_" + job + "_" + p for job, pieces in ARMOR_SLOTS.items() for p in pieces]


def all_ids(prefix):
    return weapon_ids(prefix) + [prefix + "_shield"] + armor_ids(prefix)


def build(spec):
    """spec（dict）：
    prefix・series（「祈り石シリーズ」）・level・generation・factor・base（もとのシリーズの頭の名前：ryumon か frost_silver）・
    weapon_model（なくてよい。"geckolib" なら武器を GeckoLib で描く。11階から）・durability（倍率）・names（後ろの名前 → 名前）・descriptions（後ろの名前 → 説明）・
    recipe(suffix, job, slot) → (材料, 熟練度, 経験)・repair(suffix, job, slot) → 材料
    """
    prefix = spec["prefix"]
    base = spec["base"]
    gen = spec["generation"]
    lang = OrderedDict()
    manifest = read(MANIFEST)
    weapon_known = {w["id"] for w in manifest["weapons"]}
    shield_known = {s["id"] for s in manifest["shields"]}
    series_known = {a["series"] for a in manifest["armor"]}
    tags = {}

    def base_def(suffix):
        return read(os.path.join(DATA, "amemaru/equipment", base + "_" + suffix + ".json"))

    def one(item, suffix, slot, job, workshop):
        b = base_def(suffix)
        stats = scale_stats(b["stats"], spec["factor"])
        materials, mastery, exp = spec["recipe"](suffix, job, slot)
        if gen >= 2:
            component = "crystal_filigree" if slot == "weapon" else "reinforcement_fitting"
            materials = materials + ing((component, 1))
        write(os.path.join(DATA, "amemaru/equipment", item + ".json"), OrderedDict([
            ("slot", slot), ("generation", gen), ("series", spec["series"] + "（" + JOB_NAMES[job] + "）"), ("rarity", "common"),
            ("required_level", spec["level"]), ("jobs", ["amemaru:" + job]), ("stats", stats),
            ("durability", half_up(b["durability"] * spec["durability"] / 10.0) * 10), ("binding", "none"),
            ("repair", spec["repair"](suffix, job, slot)), ("description", spec["descriptions"][suffix])]))
        write(os.path.join(DATA, "recipes/workshop", item + ".json"), OrderedDict([
            ("type", "amemaru:workshop"), ("workshop", workshop), ("mastery", mastery), ("mastery_exp", exp),
            ("ingredients", materials), ("result", {"item": "amemaru:" + item})]))
        lang["item.amemaru." + item] = spec["names"][suffix]
        return stats

    # 11月30日：11階からの武器は、職業ごとに一段豪華な形（GeckoLib で描く。回る・浮かぶ部品がある）。spec の weapon_model
    model = spec.get("weapon_model")
    for suffix, kind, job in WEAPON_SLOTS:
        item = prefix + "_" + suffix
        one(item, suffix, "weapon", job, "weapon")
        tags.setdefault(job, []).append("amemaru:" + item)
        entry = OrderedDict([("id", item), ("kind", kind)])
        if model:
            entry["model"] = model
        if item not in weapon_known:
            manifest["weapons"].append(entry)
        else:
            manifest["weapons"] = [entry if w["id"] == item else w for w in manifest["weapons"]]
    item = prefix + "_shield"
    one(item, "shield", "offhand", "knight", "armor")
    if item not in shield_known:
        manifest["shields"].append({"id": item})
    for job, pieces in ARMOR_SLOTS.items():
        slots = OrderedDict()
        for slot, piece in zip(SLOT_KEYS, pieces):
            suffix = job + "_" + piece
            item = prefix + "_" + suffix
            one(item, suffix, slot, job, "armor")
            slots[slot] = item
        series = prefix + "_" + job
        if series not in series_known:
            manifest["armor"].append({"series": series, "pieces": dict(slots)})
    write(MANIFEST, manifest)
    for job, items in tags.items():
        path = os.path.join(DATA, "tags/items/weapons", job + ".json")
        data = read(path)
        for item in items:
            if item not in data["values"]:
                data["values"].append(item)
        write(path, data)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data.update(lang)
        write(path, data)
    print(spec["series"], "：", len(all_ids(prefix)), "品（武器7・盾1・防具24）Lv", spec["level"])
