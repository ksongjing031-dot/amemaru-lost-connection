"""12月7日：17階「記憶の庭園」の職業ごとの装備「露花シリーズ」（6職業の武器7・盾1・防具一式24）と、17階のボスのレア
「庭守りの剪定鋏」を書き出す。

使い方: python3 tools/datagen/build_gear_dewbloom.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、17階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（回る・浮かぶ・咲く部品。技の仕組みは変えない）。11〜16階のシリーズと形が重ならないようにする。

Phase 0-A 20章（確定）：第4章の装備は「天輝シリーズ → 神域シリーズ（16〜19階のレア）」。17階の工房のシリーズの名前は決まっていない。
21章（確定）：17階のボスのレア「庭守りの剪定鋏（拳装備：攻撃のたびに少し回復）」3%。

こちらで決めたこと【補完】【提案】：
- 名前は「露花シリーズ」（17階の素材「記憶の露」と、記憶の花から）。品の ID の頭は dewbloom。17階のテーマ「記憶の花」「庭師と剪定」
  「つぼみの門」「白い花（忘却）」「蝶」を形に入れる：深い葉の緑の七宝・青さびの青銅（庭の門と格子）・薔薇の紅・藤の紫・
  花びらのクリーム色・光る露。武器の形は、11〜16階（翼剣・橋剣・門大剣・鈴の籠・鍵鈴杖・羽刃・鯨弓など）と重ならないよう、
  薔薇剣（蔓の巻く刃）・藤棚大剣（格子の刃と下がる藤の房）・押花書・鈴蘭杖（鈴蘭の花が鈴）・蔓弓・棘刃・牡丹拳にした
- 0-A の「神域シリーズ（16〜19階のレア）」は、第4章のボスのレアのシリーズとして、別の組で作る。この組は、工房で作る露花シリーズと、
  21章のボスのレア「庭守りの剪定鋏」
- 第4世代（第4章）・コモン（工房で作る）。Lv68 から（17階の敵は Lv69〜72・ボスは Lv75）
- 数値は霜銀シリーズ（Lv24）の同じ品の2.32倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.66倍
  （4レベルで0.06ずつ。16階は1.60倍）
- 素材は17階の庭師の鋏のかけら・記憶喰いの鱗粉・残響の棘・白い花びらと記憶の露、名のある魔物とボスが持つ庭守りの花冠（武器・盾・胴に
  1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は16階と同じ（第4章）：武器・盾・胴は7、ほかは6。もらえる熟練の経験は、16階より少し多い
- 重鎧（ナイト）と盾は、庭師の鋏のかけらを打ち直した板に、緑の七宝をかけたもの。布の防具（ウィザード・ヒーラー）と軽装（アーチャー・
  ローグ・モンク）は、白い花びらを重ねて織った布（ウィザードとローグは、記憶喰いの鱗粉で染める）
- 庭守りの剪定鋏：21章のボスのレア「庭守りの剪定鋏（拳装備：攻撃のたびに少し回復）」3%。エピック・第4世代・Lv72・モンクの籠手
  （拳装備。両手にはめる）。特殊効果「攻撃が当たると100%の確率で、与えたダメージの4%だけHPが回復する」（heal_on_hit。近接もスキルも）。
  数値は霜銀の籠手（攻撃26・HP44）の2.44倍（Lv72）を、レアなので6%上げた。耐久は1.72倍
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_dewbloom_gear.py。仕様書：docs/gear/dewbloom.md・docs/gear/rare_f17.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "露花の薔薇剣", "greatsword": "露花の藤棚大剣", "staff": "露花の押花書", "bell_staff": "露花の鈴蘭杖",
    "bow": "露花の蔓弓", "daggers": "露花の棘刃", "gauntlets": "露花の牡丹拳", "shield": "露花の花窓盾",
    "knight_helm": "露花の薔薇兜", "knight_cuirass": "露花の胸甲", "knight_greaves": "露花の脚甲", "knight_sabatons": "露花の鉄靴",
    "wizard_hat": "露花の花帽", "wizard_robe": "露花の藤衣", "wizard_legwear": "露花の下衣", "wizard_shoes": "露花の短靴",
    "healer_hood": "露花の頭巾", "healer_robe": "露花の法衣", "healer_legwear": "露花の裾", "healer_shoes": "露花の靴",
    "archer_cap": "露花の葉帽", "archer_jerkin": "露花の胴着", "archer_leggings": "露花の脚絆", "archer_boots": "露花の長靴",
    "rogue_mask": "露花の蝶面", "rogue_garb": "露花の装束", "rogue_leggings": "露花の細袴", "rogue_tabi": "露花の足袋",
    "monk_headband": "露花の鉢巻", "monk_gi": "露花の道着", "monk_hakama": "露花の袴", "monk_sandals": "露花の草鞋",
}

DESCRIPTIONS = {
    "sword": "緑の七宝の刃に、青さびの青銅の蔓が巻きついた剣。鍔に紅い薔薇がひとつ咲き、蔓の葉先に露が光る。振るうと、薔薇がひらく。",
    "greatsword": "庭の藤棚の格子を写した、幅の広い両手剣。青銅の格子の刃から、藤の花の房が下がって揺れる。振るうと、房から光る花びらが散る。",
    "staff": "押し花をはさんだ、緑の革の表紙の書。上に大きな記憶の露がひと粒浮かび、その中で小さな花が咲いては閉じる。まわりを花びらがめぐる。",
    "bell_staff": "鈴蘭の茎を写した、ゆるく曲がった鈴杖。茎の先に白い鈴蘭の花が五つ下がり、鈴の代わりに澄んだ音で鳴る。花の中に露が灯る。",
    "bow": "二本の蔓をより合わせた腕の弓。腕の先で小さな花が咲き、葉が風にそよぐ。弦は、記憶の露をつないだ光る糸。",
    "daggers": "薔薇の棘を写した、反りのある黒緑の刃。刃の背に小さな棘が並び、つけ根に紅い花びら。振るうたびに、花びらがこぼれる。",
    "gauntlets": "手の甲に大きな牡丹のつぼみをいただいた、青銅と七宝の籠手。拳を振るうたびに、つぼみがひらいて、また閉じる。",
    "shield": "庭の礼拝堂の花窓を写した、まるい盾。青銅の枠の中に、緑と紅と藤の色の七宝が、八重の花の形にはまる。",
    "knight_helm": "緑の七宝の兜。青銅の葉の稜線と、こめかみに紅い薔薇。",
    "knight_cuirass": "緑の七宝の胸甲。青銅の縁と、胸に花窓の印。肩に青銅の葉の当て。",
    "knight_greaves": "緑の七宝の脚甲。膝に青銅の葉。",
    "knight_sabatons": "青銅の縁の、緑の七宝の鉄靴。",
    "wizard_hat": "つばの広い藤色の帽子。帽子のまわりに、色とりどりの花をさした帯。",
    "wizard_robe": "藤色の衣。すそに葉の刺繍、胸に紅い薔薇の留め具。",
    "wizard_legwear": "すそに葉の刺繍の、藤色の下衣。",
    "wizard_shoes": "青銅の留め具の、藤色の短靴。",
    "healer_hood": "白い花びらを織ったクリーム色の頭巾。額に鈴蘭の小枝。",
    "healer_robe": "白い花びらを織ったクリーム色の法衣。葉の緑の帯と、胸に鈴蘭の留め具。",
    "healer_legwear": "クリーム色の裾。すそに緑の筋。",
    "healer_shoes": "やわらかいクリーム色の布の靴。",
    "archer_cap": "葉を重ねた形の、緑の帽子。横に一輪の花。",
    "archer_jerkin": "緑の胴着に、花びらを重ねた肩掛け。胸に青銅の葉の留め具。",
    "archer_leggings": "膝に青銅の当ての、緑の脚絆。",
    "archer_boots": "足首に葉の飾りの、緑の長靴。",
    "rogue_mask": "蝶の翅の形の面。記憶喰いの鱗粉で、白紫に染めてある。",
    "rogue_garb": "暮れの庭の色の装束。肩に、たたんだ蝶の翅の肩掛け。",
    "rogue_leggings": "すねに青銅の当ての、暮れの庭の色の細袴。",
    "rogue_tabi": "底に花びらの布を張った足袋。足音が、葉ずれにまぎれる。",
    "monk_headband": "横に一輪の花をさした、緑の鉢巻。",
    "monk_gi": "クリーム色の道着に、庭師の緑の前掛け。前掛けのポケットに、小さな剪定鋏。",
    "monk_hakama": "緑の袴。すそに花びらの刺繍。",
    "monk_sandals": "青銅の底に、緑の鼻緒の草鞋。",
}

# 武器：鋏のかけら・棘などの材料（どれにも庭守りの花冠を1つ）
WEAPON_MATS = {
    "sword": [("shear_shard", 4), ("echo_thorn", 2), ("memory_dew", 1)],
    "greatsword": [("shear_shard", 6), ("white_petal", 2), ("memory_dew", 1)],
    "staff": [("white_petal", 4), ("moth_scale", 2), ("memory_dew", 2)],
    "bell_staff": [("white_petal", 3), ("memory_dew", 2), ("shear_shard", 2)],
    "bow": [("echo_thorn", 3), ("white_petal", 3), ("memory_dew", 1)],
    "daggers": [("echo_thorn", 4), ("shear_shard", 2), ("moth_scale", 1)],
    "gauntlets": [("shear_shard", 4), ("white_petal", 2), ("memory_dew", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 37, "chest": 48, "legs": 42, "feet": 37}
ARMOR_MATS = {
    "knight": lambda n: [("shear_shard", n + 1), ("echo_thorn", 1), ("memory_dew", 1)],
    "wizard": lambda n: [("moth_scale", n), ("white_petal", 1), ("memory_dew", 1)],
    "healer": lambda n: [("white_petal", n), ("memory_dew", 1), ("moth_scale", 1)],
    "archer": lambda n: [("white_petal", n), ("echo_thorn", 1), ("shear_shard", 1)],
    "rogue": lambda n: [("moth_scale", n), ("echo_thorn", 1), ("shear_shard", 1)],
    "monk": lambda n: [("white_petal", n), ("shear_shard", 1), ("echo_thorn", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("keeper_blossom", 1)), 7, 50
    if slot == "offhand":
        return ing(("shear_shard", 5), ("white_petal", 2), ("memory_dew", 1), ("keeper_blossom", 1)), 7, 50
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("keeper_blossom", 1))
    return ing(*mats), (7 if slot == "chest" else 6), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("shear_shard", 2 if suffix in ("greatsword", "shield") else 1), ("white_petal", 1))
    if job == "knight":
        return ing(("shear_shard", 2 if slot == "chest" else 1))
    if job in ("wizard", "rogue"):
        return ing(("moth_scale", 2 if slot == "chest" else 1))
    return ing(("white_petal", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "dewbloom", "series": "露花シリーズ", "level": 68, "generation": 4, "factor": 2.32, "durability": 1.66,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 17階のボスのレア「庭守りの剪定鋏」

SHEARS = "keeper_shears"
SHEARS_NAME = "庭守りの剪定鋏"
SHEARS_DESC = ("庭守りの人形ハナモリの大きな剪定鋏を、拳に合わせて打ち直した籠手。拳の先で、二枚の刃が咲く花のようにひらいて閉じる。"
               "手の甲の金の花冠が、刈った記憶のかわりに、持ち主の傷を少しずつ癒やす。")
LV = 72
FACTOR = 2.44        # 霜銀（Lv24）から Lv72：48レベル × 3%
DURABILITY = 1.72    # 4レベルで0.06ずつ（Lv68 は1.66）


def keeper_shears():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_gauntlets.json"))
    stats = OrderedDict()
    for key, value in base["stats"].items():
        stats[key] = value if value <= 3 else half_up(value * FACTOR * 1.06)
    write(os.path.join(DATA, "amemaru/equipment", SHEARS + ".json"), OrderedDict([
        ("slot", "weapon"), ("generation", 4), ("series", "17階のレア装備"), ("rarity", "epic"), ("required_level", LV),
        ("jobs", ["amemaru:monk"]),
        ("stats", stats),
        ("durability", half_up(base["durability"] * DURABILITY / 10.0) * 10), ("binding", "on_equip"),
        # 0-A 21章「攻撃のたびに少し回復」：当たるたびに（100%）、与えたダメージの4%【補完】。近接もスキルも
        ("effects", [OrderedDict([("type", "heal_on_hit"), ("chance", 100), ("percent", 4), ("source", "any")])]),
        ("rare", True),
        ("repair", ing(("shear_shard", 2), ("keeper_blossom", 1))),
        ("description", SHEARS_DESC)]))
    manifest = read(MANIFEST)
    entry = OrderedDict([("id", SHEARS), ("kind", "fist"), ("model", "geckolib")])
    if any(w["id"] == SHEARS for w in manifest["weapons"]):
        manifest["weapons"] = [entry if w["id"] == SHEARS else w for w in manifest["weapons"]]
    else:
        manifest["weapons"].append(entry)
    write(MANIFEST, manifest)
    path = os.path.join(DATA, "tags/items/weapons/monk.json")
    tag = read(path)
    if "amemaru:" + SHEARS not in tag["values"]:
        tag["values"].append("amemaru:" + SHEARS)
    write(path, tag)
    print(SHEARS_NAME, "：エピック・Lv%d・モンク（当たるたびに与えたダメージの4%%回復）" % LV, dict(stats))


if __name__ == "__main__":
    build(SPEC)
    keeper_shears()
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + SHEARS] = SHEARS_NAME
        write(path, data)
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
