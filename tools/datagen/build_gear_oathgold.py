"""12月7日：18階「神域の神殿」の職業ごとの装備「誓金シリーズ」（6職業の武器7・盾1・防具一式24）と、18階のボスのレア
「問いの法衣」を書き出す。

使い方: python3 tools/datagen/build_gear_oathgold.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、18階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（揺れる・めぐる・灯る部品。技の仕組みは変えない）。11〜17階のシリーズと形が重ならないようにする。

Phase 0-A 20章（確定）：第4章の装備は「天輝シリーズ → 神域シリーズ（16〜19階のレア）」。18階の工房のシリーズの名前は決まっていない。
21章（確定）：18階のボスのレア「問いの法衣（防具：魔力とロスト耐性が上がる）」3%。

こちらで決めたこと【補完】【提案】：
- 名前は「誓金シリーズ」（18階の誓いの碑と、神殿の金箔から）。品の ID の頭は oathgold。18階のテーマ「誓いの碑と誓いの文」
  「天秤（問いかけの像・天秤の扉）」「光輪」「静寂（沈黙の司祭・香）」「白の神殿騎士」を形に入れる：白い大理石・神殿の金箔の金・
  誓いの鋼（青みの白い鋼）・夜の紺の布・沈黙の灰・光喰いの膜の淡い藤色。武器の形は、11〜17階（翼剣・橋剣・門大剣・鈴の籠・
  鍵鈴杖・羽刃・鯨弓・薔薇剣・藤棚大剣・押花書・鈴蘭杖・蔓弓・棘刃・牡丹拳など）と重ならないよう、天秤剣（鍔が天秤の竿で、
  両はしに皿が下がる）・碑大剣（誓いの碑の形の刃と、はめこまれた四つの欠片）・問答書（上に浮かぶ金の天秤）・香炉杖（下がって揺れる
  香炉と、昇る香の煙）・光輪弓（握りのうしろでめぐる光輪）・沈黙刃（封じの印の鍔と、柄頭から下がる膜の帯）・祈拳（手首の数珠と、
  手の甲の上でめぐる小さな光輪）にした
- 0-A の「神域シリーズ（16〜19階のレア）」は、第4章のボスのレアのシリーズとして、別の組で作る。この組は、工房で作る誓金シリーズと、
  21章のボスのレア「問いの法衣」
- 第4世代（第4章）・コモン（工房で作る）。Lv72 から（18階の敵は Lv73〜78・ボスは Lv79）
- 数値は霜銀シリーズ（Lv24）の同じ品の2.44倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.72倍
  （4レベルで0.06ずつ。17階は1.66倍）
- 素材は18階の誓いの鋼片・誓約の石片・沈黙の香・光喰いの膜と神殿の金箔、名のある魔物とボスが持つ欠けた光輪（武器・盾・胴に
  1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は17階と同じ（第4章）：武器・盾・胴は7、ほかは6。もらえる熟練の経験は、17階より少し多い
- 重鎧（ナイト）は、誓いの鋼片を打ち直した板に、白の七宝と金箔をかけたもの。盾と大剣は誓約の石片を磨いた白い石。布の防具（ウィザード・
  ヒーラー）と軽装（アーチャー・ローグ・モンク）は、沈黙の香で清めた布（ウィザードとローグは、光喰いの膜を重ねて染める）
- 問いの法衣：21章のボスのレア「問いの法衣（防具：魔力とロスト耐性が上がる）」3%。エピック・第4世代・Lv76・胴の防具。0-A は職業を
  決めていないので、15・16階のレアの外套と同じく、どの職業も着られる。数値は霜銀の軽装の胴（防御7・HP36）と、霜銀の衣の魔力（6）の
  2.56倍（Lv76）を、レアなので6%上げた（会心はつけない）。特殊効果「ロスト耐性 +25%」（lost_resist。ステータスと足して50%まで）。
  耐久は1.78倍
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_oathgold_gear.py。仕様書：docs/gear/oathgold.md・docs/gear/rare_f18.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "誓金の天秤剣", "greatsword": "誓金の碑大剣", "staff": "誓金の問答書", "bell_staff": "誓金の香炉杖",
    "bow": "誓金の光輪弓", "daggers": "誓金の沈黙刃", "gauntlets": "誓金の祈拳", "shield": "誓金の誓文盾",
    "knight_helm": "誓金の光輪兜", "knight_cuirass": "誓金の胸甲", "knight_greaves": "誓金の脚甲", "knight_sabatons": "誓金の鉄靴",
    "wizard_hat": "誓金の書記帽", "wizard_robe": "誓金の書記衣", "wizard_legwear": "誓金の下衣", "wizard_shoes": "誓金の短靴",
    "healer_hood": "誓金の頭巾", "healer_robe": "誓金の祭服", "healer_legwear": "誓金の裾", "healer_shoes": "誓金の靴",
    "archer_cap": "誓金の頭布", "archer_jerkin": "誓金の胴着", "archer_leggings": "誓金の脚絆", "archer_boots": "誓金の長靴",
    "rogue_mask": "誓金の沈黙面", "rogue_garb": "誓金の装束", "rogue_leggings": "誓金の細袴", "rogue_tabi": "誓金の足袋",
    "monk_headband": "誓金の額環", "monk_gi": "誓金の道着", "monk_hakama": "誓金の袴", "monk_sandals": "誓金の草鞋",
}

DESCRIPTIONS = {
    "sword": "誓いの鋼の白い刃に、誓いの文が金で刻まれた剣。鍔は天秤の竿の形で、両はしに小さな金の皿が下がって揺れる。振るうと、刻まれた文が灯る。",
    "greatsword": "誓いの碑を写した、白い石の両手剣。金の縁の刃に四つの欠片がはめこまれ、ひとつずつ順に灯る。切っ先の上に、欠けた光輪が浮かぶ。",
    "staff": "白い革の表紙に、金の天秤の留め金をつけた書。頁に問いと答えが金の文字で並ぶ。上に小さな金の天秤が浮かび、皿がゆっくり傾いては戻る。",
    "bell_staff": "白い石の柄の先の金の鉤から、香炉が下がった鈴杖。香炉が揺れるたびに鈴が澄んで鳴り、清めの香の煙が淡く昇る。",
    "bow": "白い大理石の腕に、金の縁を重ねた弓。握りのうしろに金の光輪が立ち、ゆっくりめぐる。弦は、光輪からほどいた光の糸。",
    "daggers": "灰白の細い刃の短剣。鍔に、口を閉じた封じの印。柄頭から光喰いの膜の帯が下がり、音もなく揺れる。",
    "gauntlets": "金の掌の板と白い甲の籠手。手首に白い石の数珠を巻き、手の甲の上で、小さな光輪が静かにめぐる。",
    "shield": "誓いの碑を写した、白い石の盾。金の縁の中に、誓いの文の四つの欠片が、四段に並んではまる。",
    "knight_helm": "白の七宝の兜。頭の上に、金の光輪をかたどった飾り。",
    "knight_cuirass": "白の七宝の胸甲。胸に金の天秤の印と、紺の上衣のすそ。",
    "knight_greaves": "白の七宝の脚甲。膝に金の円板。",
    "knight_sabatons": "金の縁の、白の七宝の鉄靴。",
    "wizard_hat": "紺の高い帽子。金の帯と、帯にさした白い羽根の筆。",
    "wizard_robe": "紺の書記の衣。すそと前に金で誓いの文を縫い、腰に巻物の筒。",
    "wizard_legwear": "すそに金の文字を縫った、紺の下衣。",
    "wizard_shoes": "金の留め具の、紺の短靴。",
    "healer_hood": "沈黙の香で清めた白い頭巾。額に金の輪。",
    "healer_robe": "白い祭服。肩から前へ金の縫い取りの帯を垂らし、腰に小さな香炉。",
    "healer_legwear": "白い裾。すそに金の筋。",
    "healer_shoes": "やわらかい白い布の靴。",
    "archer_cap": "白い布を巻いた頭布。額に金の天秤の当て。",
    "archer_jerkin": "白い胴着に、紺の肩掛けと金の縁の帯。背に白い石の矢筒。",
    "archer_leggings": "膝に金の当ての、白い脚絆。",
    "archer_boots": "足首に紺の巻き布の、白い長靴。",
    "rogue_mask": "口をおおう灰の面布。金の封じの印で、ひと言も漏らさない。",
    "rogue_garb": "灰の装束に、光喰いの膜の淡い肩掛け。",
    "rogue_leggings": "すねに金の当ての、灰の細袴。",
    "rogue_tabi": "底に膜を重ねた足袋。足音が、静寂にとける。",
    "monk_headband": "額をめぐる金の輪。うしろに紺の結び紐。",
    "monk_gi": "白い道着に紺の帯。胸に白い石の数珠をかけている。",
    "monk_hakama": "紺の袴。すそに金の筋。",
    "monk_sandals": "白い石の底に、紺の鼻緒の草鞋。",
}

# 武器：鋼片・石片などの材料（どれにも欠けた光輪を1つ）
WEAPON_MATS = {
    "sword": [("oath_steel_shard", 4), ("oath_stone_chip", 2), ("temple_gold_leaf", 1)],
    "greatsword": [("oath_stone_chip", 6), ("oath_steel_shard", 2), ("temple_gold_leaf", 1)],
    "staff": [("hush_incense", 3), ("eater_membrane", 2), ("temple_gold_leaf", 2)],
    "bell_staff": [("hush_incense", 3), ("temple_gold_leaf", 2), ("oath_steel_shard", 2)],
    "bow": [("oath_stone_chip", 3), ("eater_membrane", 3), ("temple_gold_leaf", 1)],
    "daggers": [("oath_steel_shard", 4), ("eater_membrane", 2), ("hush_incense", 1)],
    "gauntlets": [("oath_steel_shard", 4), ("oath_stone_chip", 2), ("temple_gold_leaf", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 38, "chest": 50, "legs": 43, "feet": 38}
ARMOR_MATS = {
    "knight": lambda n: [("oath_steel_shard", n + 1), ("oath_stone_chip", 1), ("temple_gold_leaf", 1)],
    "wizard": lambda n: [("eater_membrane", n), ("hush_incense", 1), ("temple_gold_leaf", 1)],
    "healer": lambda n: [("hush_incense", n), ("temple_gold_leaf", 1), ("eater_membrane", 1)],
    "archer": lambda n: [("hush_incense", n), ("oath_stone_chip", 1), ("oath_steel_shard", 1)],
    "rogue": lambda n: [("eater_membrane", n), ("hush_incense", 1), ("oath_steel_shard", 1)],
    "monk": lambda n: [("hush_incense", n), ("oath_steel_shard", 1), ("oath_stone_chip", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("broken_halo", 1)), 7, 52
    if slot == "offhand":
        return ing(("oath_stone_chip", 5), ("oath_steel_shard", 2), ("temple_gold_leaf", 1), ("broken_halo", 1)), 7, 52
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("broken_halo", 1))
    return ing(*mats), (7 if slot == "chest" else 6), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        main = "oath_stone_chip" if suffix in ("greatsword", "shield", "bow") else "oath_steel_shard"
        return ing((main, 2 if suffix in ("greatsword", "shield") else 1), ("temple_gold_leaf", 1))
    if job == "knight":
        return ing(("oath_steel_shard", 2 if slot == "chest" else 1))
    if job in ("wizard", "rogue"):
        return ing(("eater_membrane", 2 if slot == "chest" else 1))
    return ing(("hush_incense", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "oathgold", "series": "誓金シリーズ", "level": 72, "generation": 4, "factor": 2.44, "durability": 1.72,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 18階のボスのレア「問いの法衣」

ROBE = "question_robe"
ROBE_NAME = "問いの法衣"
ROBE_DESC = ("問いかけの像が、来訪者に問いを置くときにまとっていた白い法衣。胸に金の天秤、背に欠けた光輪の刺繍。答えを選んだ"
             "重さが、まとう人の心を、静寂と忘却から守る。")
LV = 76
FACTOR = 2.56        # 霜銀（Lv24）から Lv76：52レベル × 3%
DURABILITY = 1.78    # 4レベルで0.06ずつ（Lv72 は1.72）
LOST_RESIST = 25


def question_robe():
    light = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_archer_jerkin.json"))
    cloth = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_wizard_robe.json"))
    stats = OrderedDict()
    for key in ("defense", "hp"):
        stats[key] = half_up(light["stats"][key] * FACTOR * 1.06)
    # 0-A「魔力が上がる」：霜銀の衣の魔力（6）から【補完】
    stats["magic"] = half_up(cloth["stats"]["magic"] * FACTOR * 1.06)
    write(os.path.join(DATA, "amemaru/equipment", ROBE + ".json"), OrderedDict([
        ("slot", "chest"), ("generation", 4), ("series", "18階のレア装備"), ("rarity", "epic"), ("required_level", LV),
        ("jobs", []),
        ("stats", stats),
        ("durability", half_up(light["durability"] * DURABILITY / 10.0) * 10), ("binding", "on_equip"),
        # 0-A 21章「ロスト耐性が上がる」：+25%（ステータスと足して50%まで）【補完】
        ("effects", [OrderedDict([("type", "lost_resist"), ("percent", LOST_RESIST)])]),
        ("rare", True),
        ("repair", ing(("hush_incense", 3), ("broken_halo", 1))),
        ("description", ROBE_DESC)]))
    manifest = read(MANIFEST)
    if not any(a["series"] == ROBE for a in manifest["armor"]):
        manifest["armor"].append(OrderedDict([("series", ROBE), ("pieces", OrderedDict([("chest", ROBE)]))]))
    write(MANIFEST, manifest)
    print(ROBE_NAME, "：エピック・Lv%d・どの職業も（胴。魔力とロスト耐性 +%d%%）" % (LV, LOST_RESIST), dict(stats))


if __name__ == "__main__":
    build(SPEC)
    question_robe()
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + ROBE] = ROBE_NAME
        write(path, data)
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
