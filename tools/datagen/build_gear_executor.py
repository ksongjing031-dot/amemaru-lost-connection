"""12月1日：執行者シリーズ（15階のボス「断絶の執行者」のレア。職業ごと。エピック）を書き出す。

使い方: python3 tools/datagen/build_gear_executor.py
（このあと python3 tools/datagen/build_floor15_data.py と python3 tools/datagen/add_party_attacks.py で、執行者の落とし物に入る）

決まっていること（Phase 0-A）：
- 21章「装備の世代」：第3章 灼熱の鍛造。「灼鋼シリーズ → 執行者シリーズ（15階のレア）」
- 【11月23日に決定】第2章からの女王・執行者・神域の各シリーズは職業ごと。【11月25日に決定】防具は一式全部（頭・胴・脚・足）
- 20章：職業ごとに見た目の方向性を変える（ナイトは重い金属鎧、ウィザードはローブ、ヒーラーは白い法衣と鈴、アーチャーは軽い革と
  羽根飾り、ローグは黒い軽装と布、モンクは道着と籠手）
- 10章：断絶の執行者は、白い仮面の長身の処刑人。外套は切れた糸の束。両手に白い大鋏。色は白・灰・切れ目の黒
- 11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」：ボスのレアも
  職業ごとに一段豪華な形（GeckoLib。回る・浮かぶ部品と光る筋）

こちらで決めたこと【補完】（10階の女王シリーズと同じ形）：
- 6職業 × 武器1・防具一式4（頭・胴〈糸衣〉・脚・足）＝ 30品。エピック・第3世代・Lv64から（15階のボスのレアの断ち鋏の双剣・
  結び直しの外套と同じ）・その職業だけ・装備で持ち主が決まる
- 執行者だけが落とす。武器4%・防具は各3%（天井あり）。自分の今の戦闘職の品だけを引く（`job_match`）
- 数値は、霜銀シリーズの同じ品の2.33倍（Lv64 の「1レベルで3%」の2.20倍を、レアなので6%上げた。断ち鋏の双剣と同じ）。
  会心・速さのような小さな数（4まで）は +1。耐久は霜銀の1.60倍
- 見た目の印：執行者の白い仮面（目の切れ目が一つ）・切れた糸の束（結び直した）・白い大鋏の刃・白と灰と、白く光る黒い切れ目。
  プレイヤーの品は「断ち切る者の品を、結び直す者の品にした」形で、結び目が青緑に光る
- 武器の特殊効果「結び手の刃」（新しい特殊効果 `retie_edge`）：結び直してから10秒のあいだ、与えるダメージ +15%（ロスト状態の
  結び直しと、15階の断ち切りの結び直し。ひとりの結び直しも）
- 糸衣（胴）の特殊効果「孤の守り」（新しい特殊効果 `lone_guard`）：まわり6ブロックに味方がいないとき、受けるダメージ −10%
  （15階の「孤立」〈近くに味方がいないと多く受ける〉に抗う。ひとりで遊ぶときにも効く）
- 一式の効果：同じ職業の執行者の頭・胴・脚・足を4つとも着ると、受けるダメージ −5%（`set_effects`。守護者・女王シリーズと同じ）
- 修理：執行者の鋏のかけらと断たれた糸（15階の素材）
- ナイトの断ち大剣は、断ち鋏の双剣（大鋏の片刃）と対になる、もう片方の刃【補完】

書き出すもの：equipment/executor_*.json、item_types.json（武器〈GeckoLib〉と防具の一式）、tags/items/weapons/<職業>.json
（weapon_tags.sync）、言語。見た目（モデル・絵・持ち物の絵）は tools/artgen/make_executor_gear.py。仕様書：docs/gear/executor.md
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

LEVEL = 64
GENERATION = 3
RATIO = 2.33
DURABILITY = 1.60
SERIES = "執行者シリーズ"
PREFIX = "executor_"
JOB_NAMES = OrderedDict([("knight", "ナイト"), ("wizard", "ウィザード"), ("healer", "ヒーラー"), ("archer", "アーチャー"),
                         ("rogue", "ローグ"), ("monk", "モンク")])

WEAPON_EFFECTS = [{"type": "retie_edge", "threshold": 10, "percent": 15}]
CHEST_EFFECTS = [{"type": "lone_guard", "threshold": 6, "percent": 10}]
SET_EFFECTS = [{"type": "damage_reduction", "percent": 5}]
REPAIR_BIG = [{"item": "amemaru:executor_shard", "count": 1}, {"item": "amemaru:severed_thread", "count": 2}]
REPAIR_SMALL = [{"item": "amemaru:executor_shard", "count": 1}, {"item": "amemaru:severed_thread", "count": 1}]

# 職業 → (霜銀の武器, 執行者の武器のID, 種類, 名前, 説明)
WEAPONS = OrderedDict([
    ("knight", ("frost_silver_greatsword", "executor_greatsword", "greatsword", "執行者の断ち大剣",
                "執行者の白い大鋏の、もう片方の刃を鍛え直した両手剣。刃を横切る黒い切れ目が、結び直したばかりの手の中で、白く光る。")),
    ("wizard", ("frost_silver_staff", "executor_staff", "staff", "執行者の断章書",
                "白い表紙を、黒い切れ目が横切る魔導書。切り離された頁は宙に浮き、唱えるたびに、光る糸で綴じ直される。")),
    ("healer", ("frost_silver_bell_staff", "executor_bell_staff", "bell_staff", "執行者の籠鈴杖",
                "杖の先の、白い糸を編んだ小さな檻。扉はひらいていて、中の鈴は自由に鳴る。閉じこめるための檻が、癒しの鈴の籠になった。")),
    ("archer", ("frost_silver_bow", "executor_bow", "bow", "執行者の双鋏弓",
                "二枚の白い鋏の刃を、腕にした弓。弦は、ほどけた外套の糸を一本により合わせたもの。")),
    ("rogue", ("frost_silver_daggers", "executor_daggers", "daggers", "執行者の仮面刃",
               "割れた白い仮面のかけらを研いだ、二本ひと組の刃。刃の面に、目の切れ目が一つずつ残っている。")),
    ("monk", ("frost_silver_gauntlets", "executor_gauntlets", "fist", "執行者の束糸拳",
              "切れた糸の束を幾重にも巻いた籠手。打ち込むたびに糸が締まり、拳の結び目が光る。")),
])

# 職業 → (シリーズのID, 胴の呼び名, [(霜銀のID, 執行者のID, 名前, 説明), ...]) 胴は「糸衣」
ARMOR = OrderedDict([
    ("knight", ("executor_knight", "重鎧", [
        ("frost_silver_knight_helm", "executor_knight_helm", "執行者の仮面兜",
         "目の切れ目が一つだけの、のっぺりとした白い仮面の兜。切れ目の奥が、かすかに白く光る。"),
        ("frost_silver_knight_cuirass", "executor_knight_mantle", "執行者の糸衣（重鎧）",
         "黒い切れ目の走る白い板の鎧に、切れた糸の束の外套を結び直して重ねたもの。ひとりで立つとき、糸が固く締まる。"),
        ("frost_silver_knight_greaves", "executor_knight_greaves", "執行者の脚甲",
         "膝に、黒い切れ目の走る白い板を当てた脚甲。"),
        ("frost_silver_knight_sabatons", "executor_knight_sabatons", "執行者の鉄靴",
         "白い鉄靴。足首に、切れた糸を結んだ房が下がる。"),
    ])),
    ("wizard", ("executor_wizard", "法衣", [
        ("frost_silver_wizard_hat", "executor_wizard_hat", "執行者の半面帽",
         "左目をおおう白い半面のついた、高い灰色の帽子。"),
        ("frost_silver_wizard_robe", "executor_wizard_mantle", "執行者の糸衣（法衣）",
         "糸の束を幾重にも垂らした灰色の長衣。すそで、ほどけた糸が一本ずつ結び直されている。"),
        ("frost_silver_wizard_legwear", "executor_wizard_legwear", "執行者の下衣",
         "すそに糸の房を下げた、灰色の長い下衣。"),
        ("frost_silver_wizard_shoes", "executor_wizard_shoes", "執行者の布靴",
         "白い布の靴。つま先に、黒い切れ目の飾り。"),
    ])),
    ("healer", ("executor_healer", "白衣", [
        ("frost_silver_healer_hood", "executor_healer_hood", "執行者の白ヴェール",
         "目もとに細い切れ目のある、白い薄布のヴェール。額の結び目が、そっと光る。"),
        ("frost_silver_healer_robe", "executor_healer_mantle", "執行者の糸衣（白衣）",
         "切れた糸を結び直して織った、白い法衣。肩から背へ、結び目が星のように並ぶ。"),
        ("frost_silver_healer_legwear", "executor_healer_legwear", "執行者の白下衣",
         "すそに小さな結び目を並べた、白い下衣。"),
        ("frost_silver_healer_shoes", "executor_healer_shoes", "執行者の白靴",
         "糸の紐で結ぶ、白い靴。"),
    ])),
    ("archer", ("executor_archer", "革鎧", [
        ("frost_silver_archer_cap", "executor_archer_cap", "執行者の刃羽根帽",
         "片側に、小さな鋏の刃を羽根のように二枚立てた、灰色の帽子。"),
        ("frost_silver_archer_jerkin", "executor_archer_mantle", "執行者の糸衣（革鎧）",
         "灰色の革の胴に、白い板の肩当てと、背に結んだ糸の束。矢筒は、白い大鋏の柄の形。"),
        ("frost_silver_archer_leggings", "executor_archer_leggings", "執行者の革脚絆",
         "すねに白い板を当てた、軽い灰色の脚絆。"),
        ("frost_silver_archer_boots", "executor_archer_boots", "執行者の長靴",
         "糸の房を折り返しに下げた、灰色の長靴。"),
    ])),
    ("rogue", ("executor_rogue", "黒装束", [
        ("frost_silver_rogue_mask", "executor_rogue_mask", "執行者の白面",
         "顔ぜんぶをおおう白い仮面。目の切れ目のほかは、何もない。"),
        ("frost_silver_rogue_garb", "executor_rogue_mantle", "執行者の糸衣（黒装束）",
         "黒い装束に、切れた糸の束を肩から垂らしたもの。胸を交差する帯に、白い刃のかけらが留めてある。"),
        ("frost_silver_rogue_leggings", "executor_rogue_leggings", "執行者の黒脚絆",
         "すねに糸を巻いた、音のしない黒い脚絆。"),
        ("frost_silver_rogue_tabi", "executor_rogue_tabi", "執行者の足袋",
         "底に白い薄板を張った、黒い足袋。"),
    ])),
    ("monk", ("executor_monk", "道着", [
        ("frost_silver_monk_headband", "executor_monk_headband", "執行者の糸鉢巻",
         "切れた糸を何本もより合わせた鉢巻。うしろで固く結び、端が長く垂れる。"),
        ("frost_silver_monk_gi", "executor_monk_mantle", "執行者の糸衣（道着）",
         "白い道着に、黒い切れ目の帯と、結び目を並べた糸のたすき。"),
        ("frost_silver_monk_hakama", "executor_monk_hakama", "執行者の袴",
         "すそに糸の房を下げた、灰色の袴。"),
        ("frost_silver_monk_sandals", "executor_monk_sandals", "執行者の草鞋",
         "糸の鼻緒の、白い草鞋。"),
    ])),
])

EFFECT_LANG = {
    "effect.amemaru.retie_edge": "結び直してから%s秒のあいだ、与えるダメージ +%s%%（ロスト状態の結び直しと、断ち切りの結び直し）",
    "effect.amemaru.lone_guard": "まわり%sブロックに味方がいないとき、受けるダメージ −%s%%",
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def frost(name):
    with open(os.path.join(DEFS, "equipment", name + ".json"), encoding="utf-8") as fp:
        return json.load(fp)


def scale(stats):
    """霜銀の数値を2.33倍に。会心・速さのような小さな数（4まで）は +1。"""
    out = OrderedDict()
    for key, value in stats.items():
        out[key] = value + 1 if value <= 4 else int(round(value * RATIO))
    return out


def durability(base):
    return int(round(base * DURABILITY / 10.0)) * 10


def gear():
    """ID → 装備の定義（30品）。"""
    out = OrderedDict()
    for job, (base_id, wid, _kind, _name, desc) in WEAPONS.items():
        base = frost(base_id)
        out[wid] = OrderedDict([
            ("slot", "weapon"), ("generation", GENERATION), ("series", "%s（%s）" % (SERIES, JOB_NAMES[job])), ("rarity", "epic"),
            ("required_level", LEVEL), ("jobs", ["amemaru:" + job]), ("stats", scale(base["stats"])),
            ("durability", durability(base["durability"])), ("binding", "on_equip"),
            ("effects", WEAPON_EFFECTS), ("rare", True), ("repair", REPAIR_BIG), ("description", desc),
        ])
    for job, (_series, _label, pieces) in ARMOR.items():
        for base_id, pid, _name, desc in pieces:
            base = frost(base_id)
            chest = base["slot"] == "chest"
            entry = OrderedDict([
                ("slot", base["slot"]), ("generation", GENERATION), ("series", "%s（%s）" % (SERIES, JOB_NAMES[job])),
                ("rarity", "epic"), ("required_level", LEVEL), ("jobs", ["amemaru:" + job]), ("stats", scale(base["stats"])),
                ("durability", durability(base["durability"])), ("binding", "on_equip"),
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


def armor_names():
    return [p[1] for _s, _l, pieces in ARMOR.values() for p in pieces]


def rare_drops():
    """執行者の落とし物（武器4%・防具はそれぞれ3%。自分の今の戦闘職の品だけ。天井に数える）。"""
    weapons = set(weapon_ids())
    return [{"item": "amemaru:" + item, "chance": 4 if item in weapons else 3, "rarity": "epic", "job_match": True}
            for item in names()]


def update_manifest():
    with open(MANIFEST, encoding="utf-8") as fp:
        data = json.load(fp, object_pairs_hook=OrderedDict)
    ours = set(weapon_ids())
    weapons = [w for w in data["weapons"] if w["id"] not in ours]
    for _job, (_b, wid, kind, _n, _d) in WEAPONS.items():
        weapons.append(OrderedDict([("id", wid), ("kind", kind), ("model", "geckolib")]))
    data["weapons"] = weapons
    series_ids = {s for s, _l, _p in ARMOR.values()}
    armor = [a for a in data["armor"] if a["series"] not in series_ids]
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
    lang.update(EFFECT_LANG)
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
    print("執行者シリーズ：", len(defs), "品")


if __name__ == "__main__":
    main()
