"""11月30日：女王シリーズ（10階のボス「忘却の女王」のレア。職業ごと。エピック）を書き出す。

使い方: python3 tools/datagen/build_gear_queen.py
（このあと python3 tools/datagen/build_floor10_data.py と python3 tools/datagen/add_party_attacks.py で、女王の落とし物に入る）

決まっていること（Phase 0-A）：
- 20章「装備の世代」：第2章 凍てつく記憶。「霜銀シリーズ → 女王シリーズ（10階のレア）」
- 【11月23日に決定】第2章からの霜銀・灼鋼・天輝の各シリーズと、女王・執行者・神域の各シリーズは、すべて職業ごと
- 【11月25日に決定】防具は一式全部（頭・胴・脚・足）そろえた形
- 20章：職業ごとに見た目の方向性を変える（ナイトは重い金属鎧、ウィザードはローブ、ヒーラーは白い法衣と鈴、アーチャーは軽い革と
  羽根飾り、ローグは黒い軽装と布、モンクは道着と籠手）

こちらで決めたこと【補完】（守護者シリーズ＝5階の章ボスのレアと同じ形）：
- 6職業 × 武器1・防具一式4（頭・胴〈霜衣〉・脚・足）＝ 30品。エピック・第2世代・Lv42から（10階のおすすめ Lv40〜47）・
  その職業だけ・装備で持ち主が決まる
- 女王だけが落とす。武器4%・防具は各3%（天井あり）。自分の今の戦闘職の品だけを引く（`job_match`）
- 数値は、霜銀シリーズの同じ品の1.6倍。会心・速さのような小さな数（4まで）は、はね上がらないよう +1
- 武器の特殊効果「記憶の絆」（新しい特殊効果 `kindred_power`）：10ブロック以内の、**違うパーティ**（またはパーティなし）の味方1人ごとに、
  与えるダメージ +4%（5人まで）。10階の「ひとりの記憶は凍っても、ふたりの記憶は凍らない」（記憶の灯）から
- 霜衣（胴）の特殊効果：ロスト耐性 +20%（`lost_resist`。忘却に抗う）
- 一式の効果：同じ職業の女王の頭・胴・脚・足を4つとも着ると、受けるダメージ −5%（`set_effects`。守護者シリーズと同じ）
- 修理：冠のかけらとオーロラの霜氷（10階の素材）

書き出すもの：equipment/queen_*.json、item_types.json（武器と防具の一式）、tags/items/weapons/<職業>.json（weapon_tags.sync）、言語。
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_queen_gear.py。仕様書：docs/gear/queen.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import weapon_tags  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA = os.path.join(ROOT, "src/main/resources/data/amemaru")
DEFS = os.path.join(DATA, "amemaru")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/amemaru")
MANIFEST = os.path.join(ROOT, "src/main/resources/amemaru/item_types.json")

LEVEL = 42
GENERATION = 2
RATIO = 1.6
SERIES = "女王シリーズ"
JOB_NAMES = OrderedDict([("knight", "ナイト"), ("wizard", "ウィザード"), ("healer", "ヒーラー"), ("archer", "アーチャー"),
                         ("rogue", "ローグ"), ("monk", "モンク")])

WEAPON_EFFECTS = [{"type": "kindred_power", "threshold": 10, "percent": 4}]
CHEST_EFFECTS = [{"type": "lost_resist", "percent": 20}]
SET_EFFECTS = [{"type": "damage_reduction", "percent": 5}]
REPAIR_BIG = [{"item": "amemaru:crown_shard", "count": 1}, {"item": "amemaru:aurora_ice", "count": 2}]
REPAIR_SMALL = [{"item": "amemaru:crown_shard", "count": 1}, {"item": "amemaru:aurora_ice", "count": 1}]

# 職業 → (霜銀の武器, 女王の武器のID, 種類, 名前, 説明)
WEAPONS = OrderedDict([
    ("knight", ("frost_silver_greatsword", "queen_greatsword", "greatsword", "女王の氷冠剣",
                "女王の冠と同じ氷で鍛えた両手剣。鍔は小さな冠の形で、柄頭の紫の結晶の中に、だれかの小さな影が見える。"
                "知らない人と肩を並べて振るうと、刃のオーロラが明るくなる。")),
    ("wizard", ("frost_silver_staff", "queen_staff", "staff", "女王の記憶杖",
                "白銀の杖の先の、氷の冠の輪。輪の中に浮かぶ紫の記憶の結晶は、持ち主が忘れかけたことを、そっと照らす。")),
    ("healer", ("frost_silver_bell_staff", "queen_bell_staff", "bell_staff", "女王の雪鈴杖",
                "女王の寝所に下がっていた、氷の鈴の杖。鳴らすと、オーロラの帯がほどけるように揺れる。王女の子守歌の音がする、と言う人もいる。")),
    ("archer", ("frost_silver_bow", "queen_bow", "bow", "女王の霜月弓",
                "三日月のように反った、透きとおる氷の弓。弭（ゆはず）の紫の結晶が、射る前の一瞬だけ、オーロラの色に変わる。")),
    ("rogue", ("frost_silver_daggers", "queen_daggers", "daggers", "女王の双氷刃",
               "細く薄い、二本ひと組の氷の刃。柄の紫の結晶は、女王の侍従が胸に下げていたもの。刃は音もなく、記憶の糸だけを断つ。")),
    ("monk", ("frost_silver_gauntlets", "queen_gauntlets", "fist", "女王の氷華拳",
              "拳の甲に六つの花びらの氷華を咲かせた籠手。打ち込むたびに花びらが散り、すぐにまた咲く。")),
])

# 職業 → (シリーズのID, 胴の呼び名, [(霜銀のID, 女王のID, 名前, 説明), ...]) 胴は「霜衣」
ARMOR = OrderedDict([
    ("knight", ("queen_knight", "重鎧", [
        ("frost_silver_knight_helm", "queen_knight_helm", "女王の兜",
         "額に氷の冠をいただいた、白銀の兜。冠のまん中の紫の結晶に、小さな人影が閉じこめられている。"),
        ("frost_silver_knight_cuirass", "queen_knight_mantle", "女王の霜衣（重鎧）",
         "女王のドレスのすその段を写した、白銀の重い鎧。背にオーロラの短い帳が下がり、忘れさせる力を、少しだけはね返す。"),
        ("frost_silver_knight_greaves", "queen_knight_greaves", "女王の脚甲",
         "膝に氷の棘を立てた、白銀の脚甲。"),
        ("frost_silver_knight_sabatons", "queen_knight_sabatons", "女王の鉄靴",
         "つま先に氷の結晶をはめた鉄靴。歩いたあとに、薄く霜が残る。"),
    ])),
    ("wizard", ("queen_wizard", "法衣", [
        ("frost_silver_wizard_hat", "queen_wizard_hat", "女王の尖り帽",
         "夜の藍の尖り帽。頭の上に、氷の冠の輪が浮かんで、ゆっくり回る。"),
        ("frost_silver_wizard_robe", "queen_wizard_mantle", "女王の霜衣（法衣）",
         "段になった白い長衣に、オーロラの帯を背に流したもの。帯は、唱えるたびに緑と紫に揺れる。"),
        ("frost_silver_wizard_legwear", "queen_wizard_legwear", "女王の下衣",
         "すそが鐘の形に広がる、白い長い下衣。"),
        ("frost_silver_wizard_shoes", "queen_wizard_shoes", "女王の布靴",
         "氷の粒を縫いとめた、白い布の靴。"),
    ])),
    ("healer", ("queen_healer", "白衣", [
        ("frost_silver_healer_hood", "queen_healer_hood", "女王の白頭巾",
         "肩までの白いヴェールに、小さな氷の冠と、額の涙の形の結晶。"),
        ("frost_silver_healer_robe", "queen_healer_mantle", "女王の霜衣（白衣）",
         "女王のドレスを写した、三段のすその白い法衣。胸の紫の結晶が、癒した人の名前を覚えている。"),
        ("frost_silver_healer_legwear", "queen_healer_legwear", "女王の白下衣",
         "すそに氷の鈴を並べた、白い下衣。"),
        ("frost_silver_healer_shoes", "queen_healer_shoes", "女王の白靴",
         "銀の紐で結ぶ、白い靴。"),
    ])),
    ("archer", ("queen_archer", "革鎧", [
        ("frost_silver_archer_cap", "queen_archer_cap", "女王の羽根帽",
         "片側に、氷の結晶の羽根を三枚立てた帽子。"),
        ("frost_silver_archer_jerkin", "queen_archer_mantle", "女王の霜衣（革鎧）",
         "氷青の革の胴に、白銀の小札と、弓を引く肩だけの氷の肩当て。背の矢筒は、氷の結晶の形。"),
        ("frost_silver_archer_leggings", "queen_archer_leggings", "女王の革脚絆",
         "すねに氷の板を当てた、軽い脚絆。"),
        ("frost_silver_archer_boots", "queen_archer_boots", "女王の長靴",
         "白い毛皮の折り返しと、氷の留め金の長靴。"),
    ])),
    ("rogue", ("queen_rogue", "黒装束", [
        ("frost_silver_rogue_mask", "queen_rogue_mask", "女王の覆面",
         "顔をおおう、のっぺりとした白い面と、紫の涙の線。女王の侍従たちの顔のように、何も描かれていない。"),
        ("frost_silver_rogue_garb", "queen_rogue_mantle", "女王の霜衣（黒装束）",
         "夜の藍の装束に、白銀のレースと、ななめのオーロラの帯。"),
        ("frost_silver_rogue_leggings", "queen_rogue_leggings", "女王の黒脚絆",
         "すねに白銀のレースを巻いた、音のしない脚絆。"),
        ("frost_silver_rogue_tabi", "queen_rogue_tabi", "女王の足袋",
         "底に氷の薄板を張った、藍の足袋。"),
    ])),
    ("monk", ("queen_monk", "道着", [
        ("frost_silver_monk_headband", "queen_monk_headband", "女王の鉢巻",
         "額に冠のかけらを一つ結んだ、白い鉢巻。"),
        ("frost_silver_monk_gi", "queen_monk_mantle", "女王の霜衣（道着）",
         "白い道着に、氷青の段の帯と、紫の記憶の玉の数珠。"),
        ("frost_silver_monk_hakama", "queen_monk_hakama", "女王の袴",
         "すそに氷の房を下げた、氷青の袴。"),
        ("frost_silver_monk_sandals", "queen_monk_sandals", "女王の草鞋",
         "氷の鼻緒の、白い草鞋。"),
    ])),
])


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def frost(name):
    with open(os.path.join(DEFS, "equipment", name + ".json"), encoding="utf-8") as fp:
        return json.load(fp)


def scale(stats):
    """霜銀の数値を1.6倍に。会心・速さのような小さな数（4まで）は +1。"""
    out = OrderedDict()
    for key, value in stats.items():
        out[key] = value + 1 if value <= 4 else int(round(value * RATIO))
    return out


def gear():
    """ID → 装備の定義（30品）。"""
    out = OrderedDict()
    for job, (base_id, wid, kind, name, desc) in WEAPONS.items():
        base = frost(base_id)
        out[wid] = OrderedDict([
            ("slot", "weapon"), ("generation", GENERATION), ("series", "%s（%s）" % (SERIES, JOB_NAMES[job])), ("rarity", "epic"),
            ("required_level", LEVEL), ("jobs", ["amemaru:" + job]), ("stats", scale(base["stats"])),
            ("durability", int(round(base["durability"] * 1.25 / 10.0)) * 10), ("binding", "on_equip"),
            ("effects", WEAPON_EFFECTS), ("rare", True), ("repair", REPAIR_BIG), ("description", desc),
        ])
    for job, (series, _label, pieces) in ARMOR.items():
        for base_id, pid, _name, desc in pieces:
            base = frost(base_id)
            chest = base["slot"] == "chest"
            entry = OrderedDict([
                ("slot", base["slot"]), ("generation", GENERATION), ("series", "%s（%s）" % (SERIES, JOB_NAMES[job])),
                ("rarity", "epic"), ("required_level", LEVEL), ("jobs", ["amemaru:" + job]), ("stats", scale(base["stats"])),
                ("durability", int(round(base["durability"] * 1.25 / 10.0)) * 10), ("binding", "on_equip"),
            ])
            if chest:
                entry["effects"] = CHEST_EFFECTS
            entry["rare"] = True
            entry["repair"] = REPAIR_BIG if chest else REPAIR_SMALL
            entry["set_effects"] = SET_EFFECTS
            entry["description"] = desc
            out[pid] = entry
    return out


def names():
    out = OrderedDict()
    for _job, (_b, wid, _k, name, desc) in WEAPONS.items():
        out[wid] = (name, desc)
    for _job, (_s, _l, pieces) in ARMOR.items():
        for _b, pid, name, desc in pieces:
            out[pid] = (name, desc)
    return out


def weapon_ids():
    return [w[1] for w in WEAPONS.values()]


def rare_drops():
    """女王の落とし物（武器4%・防具はそれぞれ3%。自分の今の戦闘職の品だけ。天井に数える）。"""
    weapons = set(weapon_ids())
    return [{"item": "amemaru:" + item, "chance": 4 if item in weapons else 3, "rarity": "epic", "job_match": True}
            for item in names()]


def update_manifest():
    with open(MANIFEST, encoding="utf-8") as fp:
        data = json.load(fp, object_pairs_hook=OrderedDict)
    weapons = [w for w in data["weapons"] if not w["id"].startswith("queen_")]
    for _job, (_b, wid, kind, _n, _d) in WEAPONS.items():
        weapons.append(OrderedDict([("id", wid), ("kind", kind)]))
    data["weapons"] = weapons
    armor = [a for a in data["armor"] if not a["series"].startswith("queen_")]
    slots = ("head", "chest", "legs", "feet")
    for _job, (series, _l, pieces) in ARMOR.items():
        armor.append(OrderedDict([("series", series),
                                  ("pieces", OrderedDict((slot, p[1]) for slot, p in zip(slots, pieces)))]))
    data["armor"] = armor
    write(MANIFEST, data)


def update_lang():
    lang = OrderedDict()
    for item, (name, desc) in names().items():
        lang["item.amemaru." + item] = name
        lang["item.amemaru." + item + ".desc"] = desc
    # 新しい特殊効果「記憶の絆」の説明文
    lang["effect.amemaru.kindred_power"] = "%sブロック以内の、違うパーティ（またはパーティなし）の味方1人ごとに、与えるダメージ +%s%%（5人まで）"
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        with open(path, encoding="utf-8") as fp:
            data = json.load(fp, object_pairs_hook=OrderedDict)
        data.update(lang)
        write(path, data)


def main():
    defs = gear()
    for item, entry in defs.items():
        write(os.path.join(DEFS, "equipment", item + ".json"), entry)
    update_manifest()
    update_lang()
    weapon_tags.sync()
    print("女王シリーズ：", len(defs), "品")


if __name__ == "__main__":
    main()
