"""12月6日：16階「天空の回廊」の職業ごとの装備「天輝シリーズ」（6職業の武器7・盾1・防具一式24）と、16階のボスのレア
「双翼の外套」を書き出す。

使い方: python3 tools/datagen/build_gear_skyglow.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、第4章のはじめの16階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（回る・浮かぶ部品。技の仕組みは変えない）。11〜15階のシリーズと形が重ならないようにする。

Phase 0-A 20章（確定）：第4章の素材は「天輝石、白銀羽、光の糸」、装備は「天輝シリーズ → 神域シリーズ（16〜19階のレア）」。
21章（確定）：16階のボスのレア「双翼の外套（防具：落下がゆっくりになる）」。

こちらで決めたこと【補完】【提案】：
- 名前は0-A の「天輝シリーズ」。品の ID の頭は skyglow（素材の天輝石 skyglow_stone から）。16階のテーマ「光の橋」「翼と羽根」
  「雲海」「天門と古代文字」「風」を形に入れる：白金の板・金の縁・空色の布・雲の白・白い羽根・光の橋の板と糸。
  武器の形は、11階の灼鋼シリーズ（翼の鍔の翼剣・羽根の板を重ねた翼弓・飛び刃がめぐる三日月刃）や、4階・15階の鈴杖（鐘楼・
  天球の籠の中の鈴）と重ならないよう、橋剣（浮いた板の刃）・鯨弓（雲鯨のひれ）・羽刃（羽根の形の刃）・鍵鈴杖（ギルドの鍵の形）にした
- 0-A の「神域シリーズ（16〜19階のレア）」は、第4章のボスのレアのシリーズとして、別の組で作る。この組は、工房で作る天輝シリーズと、
  21章のボスのレア「双翼の外套」
- 第4世代（第4章）・コモン（工房で作る）。Lv64 から（16階の敵は Lv65〜68・ボスは Lv71）
- 数値は霜銀シリーズ（Lv24）の同じ品の2.20倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.60倍
  （4レベルで0.06ずつ。15階は1.54倍）
- 素材は16階の天輝石・白銀羽・光の糸と、雲鯨の涙石・風切りの芯、名のある魔物とボスが持つ双翼の羽根飾り（武器・盾・胴に1つ）。
  19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は第4章のはじめなので、11〜15階より1つ上げた：武器・盾・胴は7、ほかは6（第4章の上限の10の手前）
- 16階に皮の素材はないので、布の防具（ウィザード・ヒーラー）と軽装（アーチャー・ローグ・モンク）は、光の糸を織った布で仕立てる
  （アーチャーは白銀羽の肩掛け）。重鎧（ナイト）と盾は、天輝石を磨いた白金の板と、金の縁
- 双翼の外套：21章のボスのレア「双翼の外套（防具：落下がゆっくりになる）」3%。エピック・第4世代・Lv68・どの職業も着られる胴の防具。
  特殊効果「ゆっくり落ちる」（slow_fall：落ちるとき、ゆっくり落ちる。落下のダメージも受けない。しゃがんでいる間は、ふつうに落ちる）。
  数値は霜銀の軽装の胴の2.32倍（Lv68）を、レアなので6%上げた
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_skyglow_gear.py。仕様書：docs/gear/skyglow.md・docs/gear/rare_f16.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "天輝の橋剣", "greatsword": "天輝の門大剣", "staff": "天輝の雲海書", "bell_staff": "天輝の鍵鈴杖",
    "bow": "天輝の鯨弓", "daggers": "天輝の羽刃", "gauntlets": "天輝の雲拳", "shield": "天輝の門盾",
    "knight_helm": "天輝の翼兜", "knight_cuirass": "天輝の胸甲", "knight_greaves": "天輝の脚甲", "knight_sabatons": "天輝の鉄靴",
    "wizard_hat": "天輝の雲帽", "wizard_robe": "天輝の雲衣", "wizard_legwear": "天輝の下衣", "wizard_shoes": "天輝の短靴",
    "healer_hood": "天輝の頭巾", "healer_robe": "天輝の法衣", "healer_legwear": "天輝の裾", "healer_shoes": "天輝の靴",
    "archer_cap": "天輝の羽根帽", "archer_jerkin": "天輝の胴着", "archer_leggings": "天輝の脚絆", "archer_boots": "天輝の長靴",
    "rogue_mask": "天輝の面", "rogue_garb": "天輝の装束", "rogue_leggings": "天輝の細袴", "rogue_tabi": "天輝の足袋",
    "monk_headband": "天輝の鉢巻", "monk_gi": "天輝の道着", "monk_hakama": "天輝の袴", "monk_sandals": "天輝の草鞋",
}

DESCRIPTIONS = {
    "sword": "光の糸でつないだ白金の板を、光の橋のように重ねた刃。鍔は、橋の両はしの台を写した二つの小さな台。浮いた板は波のようにゆれ、振るうとひとつに締まる。",
    "greatsword": "天門の扉の板を写した、幅の広い白金の両手剣。刃に刻まれた金の古代文字が、一段ずつ灯る。鍔は門の楣で、まん中に鍵穴。",
    "staff": "空色の表紙の書。上に小さな雲の島が浮かび、島から光の橋が架かっては消える。島のまわりを、金の日の円がめぐる。",
    "bell_staff": "ギルドの鍵を写した、長い鍵の形の鈴杖。三つ葉の鍵の頭に白い鈴が下がり、柄の下のはしの鍵の歯に、天門の古代文字が灯る。",
    "bow": "雲鯨のひれを写した、白金と空色の腕の弓。腕の先の尾びれが、泳ぐようにゆっくりと打つ。握りに雲鯨の涙石。弦は光の糸。",
    "daggers": "天翼兵の風切り羽を写した、白い羽根の形の刃。芯に金の羽軸。手を振るたびに、小さな羽根がこぼれて舞う。",
    "gauntlets": "手首に白い雲のふくらみ、手の甲に金の日の円の籠手。手首の小さな翼が、拳を振るたびに羽ばたく。",
    "shield": "天門を写した、上が段のアーチの白金の盾。金の縁に四つの灯、まん中に鍵穴の印。",
    "knight_helm": "白金の兜。こめかみに一対の白い翼の飾り、額に金の羽根。",
    "knight_cuirass": "白金の胸甲。金の縁と、胸に天門の印。背に、たたんだ小さな翼の板。",
    "knight_greaves": "白金の脚甲。膝に金の羽根の飾り。",
    "knight_sabatons": "金の縁の、白金の鉄靴。",
    "wizard_hat": "空色のつばの広い帽子。帽子のまわりに、ちぎれ雲の飾り。",
    "wizard_robe": "空色の雲衣。すそに白い雲の刺繍、胸に金の日の円の留め具。",
    "wizard_legwear": "すそに白い雲の刺繍の、空色の下衣。",
    "wizard_shoes": "金の留め具の、空色の短靴。",
    "healer_hood": "光の糸を織った白い頭巾。額に金の光輪の飾り。",
    "healer_robe": "光の糸を織った白い法衣。肩に白い羽根、胸に金の光輪の留め具。",
    "healer_legwear": "白い光の糸の布の裾。すそに金の筋。",
    "healer_shoes": "やわらかい白い布の靴。",
    "archer_cap": "白銀羽を三枚さした、空色の帽子。",
    "archer_jerkin": "空色の胴着に、白銀羽を重ねた肩掛け。胸に金の羽根の留め具。",
    "archer_leggings": "膝に白金の当ての、空色の脚絆。",
    "archer_boots": "白い羽根の飾りの、空色の長靴。",
    "rogue_mask": "顔の下半分をおおう白金の面。頬に風の筋。",
    "rogue_garb": "夕暮れの空の色の装束。腰の帯に、三日月の留め具。",
    "rogue_leggings": "すねに白金の当ての、夕暮れの空の色の細袴。",
    "rogue_tabi": "底に白い雲の布を張った足袋。足音が、風にまぎれる。",
    "monk_headband": "額に金の日の円の、白い鉢巻。",
    "monk_gi": "光の糸を織った白い道着。空色の帯に、雲の結び目。",
    "monk_hakama": "空色の袴。すそに白い雲の刺繍。",
    "monk_sandals": "白金の底に、空色の鼻緒の草鞋。",
}

# 武器：天輝石・白銀羽などの材料（どれにも双翼の羽根飾りを1つ）
WEAPON_MATS = {
    "sword": [("skyglow_stone", 3), ("light_thread", 2), ("silver_feather", 1)],
    "greatsword": [("skyglow_stone", 5), ("cloud_pearl", 2), ("light_thread", 1)],
    "staff": [("light_thread", 4), ("cloud_pearl", 2), ("skyglow_stone", 2)],
    "bell_staff": [("skyglow_stone", 3), ("light_thread", 2), ("silver_feather", 2)],
    "bow": [("cloud_pearl", 4), ("gale_core", 2), ("light_thread", 1)],
    "daggers": [("silver_feather", 4), ("skyglow_stone", 2), ("gale_core", 1)],
    "gauntlets": [("skyglow_stone", 3), ("cloud_pearl", 2), ("gale_core", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 36, "chest": 46, "legs": 41, "feet": 36}
ARMOR_MATS = {
    "knight": lambda n: [("skyglow_stone", n + 1), ("silver_feather", 1), ("cloud_pearl", 1)],
    "wizard": lambda n: [("light_thread", n), ("cloud_pearl", 1), ("skyglow_stone", 1)],
    "healer": lambda n: [("light_thread", n), ("silver_feather", 1), ("skyglow_stone", 1)],
    "archer": lambda n: [("silver_feather", n), ("light_thread", 1), ("gale_core", 1)],
    "rogue": lambda n: [("light_thread", n), ("gale_core", 1), ("skyglow_stone", 1)],
    "monk": lambda n: [("light_thread", n), ("cloud_pearl", 1), ("silver_feather", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("twin_wing_plume", 1)), 7, 48
    if slot == "offhand":
        return ing(("skyglow_stone", 5), ("cloud_pearl", 2), ("silver_feather", 1), ("twin_wing_plume", 1)), 7, 48
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("twin_wing_plume", 1))
    return ing(*mats), (7 if slot == "chest" else 6), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("skyglow_stone", 2 if suffix in ("greatsword", "shield") else 1), ("silver_feather", 1))
    if job == "knight":
        return ing(("skyglow_stone", 2 if slot == "chest" else 1))
    if job == "archer":
        return ing(("silver_feather", 2 if slot == "chest" else 1))
    return ing(("light_thread", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "skyglow", "series": "天輝シリーズ", "level": 64, "generation": 4, "factor": 2.20, "durability": 1.60,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 16階のボスのレア「双翼の外套」

MANTLE = "twin_wing_mantle"
MANTLE_NAME = "双翼の外套"
MANTLE_DESC = ("天門の双翼の、白の翼と灰の翼の羽根を、金の糸でひとつに綴じた外套。背にたたんだ二枚の翼が、落ちるときにひらいて"
               "風をはらむ。しゃがむと、翼はたたまれる。")
EFFECT_LANG = {
    "effect.amemaru.slow_fall": "落ちるとき、ゆっくり落ちる（落下のダメージも受けない。しゃがんでいる間は、ふつうに落ちる）",
}
LV = 68
FACTOR = 2.32        # 霜銀（Lv24）から Lv68：44レベル × 3%
DURABILITY = 1.66    # 4レベルで0.06ずつ（Lv64 は1.60）


def rare_stats(base):
    stats = OrderedDict()
    for key, value in base["stats"].items():
        stats[key] = value if value <= 3 else half_up(value * FACTOR * 1.06)
    return stats


def twin_wing_mantle():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_archer_jerkin.json"))
    stats = rare_stats(base)
    write(os.path.join(DATA, "amemaru/equipment", MANTLE + ".json"), OrderedDict([
        ("slot", "chest"), ("generation", 4), ("series", "16階のレア装備"), ("rarity", "epic"), ("required_level", LV),
        ("jobs", []),
        ("stats", stats),
        ("durability", half_up(base["durability"] * DURABILITY / 10.0) * 10), ("binding", "on_equip"),
        # percent は使わないが、ほかの効き目と同じく 100 と書く（record_sight と同じ。読みこみは percent > 0 を求める）
        ("effects", [OrderedDict([("type", "slow_fall"), ("percent", 100)])]),
        ("rare", True),
        ("repair", ing(("silver_feather", 3), ("twin_wing_plume", 1))),
        ("description", MANTLE_DESC)]))
    manifest = read(MANIFEST)
    if not any(a["series"] == MANTLE for a in manifest["armor"]):
        manifest["armor"].append(OrderedDict([("series", MANTLE), ("pieces", OrderedDict([("chest", MANTLE)]))]))
    write(MANIFEST, manifest)
    print(MANTLE_NAME, "：エピック・Lv%d・どの職業も（胴。ゆっくり落ちる）" % LV, dict(stats))


if __name__ == "__main__":
    build(SPEC)
    twin_wing_mantle()
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + MANTLE] = MANTLE_NAME
        data.update(EFFECT_LANG)
        write(path, data)
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
