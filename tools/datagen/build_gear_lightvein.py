"""12月7日：19階「リンク・コアの守護領域」の職業ごとの装備「光脈シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。
19階のボスのレア「四門の印」（お守り）は、階ごとのアクセサリーの書き出し（build_floor_accessories.py）で書く。

使い方: python3 tools/datagen/build_gear_lightvein.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、19階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（揺れる・めぐる・灯る部品。技の仕組みは変えない）。11〜18階のシリーズと形が重ならないようにする。

Phase 0-A 20章（確定）：第4章の装備は「天輝シリーズ → 神域シリーズ（16〜19階のレア）」。19階の工房のシリーズの名前は決まっていない。
21章（確定）：19階のボスのレア「四門の印（お守り：全ステータスが少し上がる）」。

こちらで決めたこと【補完】【提案】：
- 名前は「光脈シリーズ」（19階のリンク・コアの外殻を走る、光の糸を運ぶ循環路＝光の脈から）。品の ID の頭は lightvein。
  19階のテーマ「外殻の暗い金属の板」「循環路の導管と、そこを走る光」「脈打つ結晶（リンク・コアの心臓の脈）」「白の軍勢の白い多面体」
  「断絶の尖兵の白い刃」「環の守り手の金の弧」「四門の四色（断絶の赤・忘却の白・静寂の青・零化の灰）」を形に入れる：外殻の暗い
  金属（青みの黒）・くもった結晶・環の金・白の多面体の白・深い青緑の布・光の糸の水色（武器だけ光る）。武器の形は、11〜18階
  （翼剣・橋剣・門大剣・薔薇剣・藤棚大剣・天秤剣・碑大剣・押花書・問答書・鈴蘭杖・香炉杖・蔓弓・光輪弓・棘刃・沈黙刃・牡丹拳・
  祈拳など）と重ならないよう、導管剣（刃のまん中のガラスの導管を、光の脈が鍔から切っ先へ走る）・四門大剣（刃にならぶ四色の門の
  戸が順に開いて光る）・循環書（本の上で脈打つ結晶の心臓と、頁から心臓へ光を運ぶ四本の脈）・結節杖（四隅に四色の端子が立つ
  結節の枠と、中で脈打つ結晶と鈴・柄にらせんに巻いた光の糸）・外殻弓（重なる外殻の板の腕と、ふちの導管を先へ走る光）・断ち刃
  （光の糸で止めた白い多面片の刃が、ほどけては合わさる）・脈拳（手の甲の脈打つ結晶から、拳の四つの節へ光が走る）にした
- 0-A の「神域シリーズ（16〜19階のレア）」は、第4章のボスのレアのシリーズとして、別の組で作る。この組は、工房で作る光脈シリーズ
- 第4世代（第4章）・コモン（工房で作る）。Lv76 から（19階の敵は Lv77〜78・名のある魔物は Lv80・ボスは Lv81）
- 数値は霜銀シリーズ（Lv24）の同じ品の2.56倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.78倍
  （4レベルで0.06ずつ。18階は1.72倍）
- 素材は19階の環の欠片・断ちの刃片・白の多面片・外殻の板金と脈打つ結晶、名のある魔物と門の番人が持つ門の破片（武器・盾・胴に
  1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は18階と同じ（第4章）：武器・盾・胴は7、ほかは6。もらえる熟練の経験は、18階より少し多い
- 重鎧（ナイト）は、外殻の板金を打ち直した重ねの板に、環の金のふち。盾と大剣も外殻の板金。布の防具（ウィザード・ヒーラー）は、
  白の多面片を砕いて織りこんだ布。軽装（アーチャー・モンク）は外殻の板金の当てと青緑の布、ローグは断ちの刃片を重ねた白い装束
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_lightvein_gear.py。仕様書：docs/gear/lightvein.md・docs/gear/rare_f19.md
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, build, ing, read  # noqa: E402

NAMES = {
    "sword": "光脈の導管剣", "greatsword": "光脈の四門大剣", "staff": "光脈の循環書", "bell_staff": "光脈の結節杖",
    "bow": "光脈の外殻弓", "daggers": "光脈の断ち刃", "gauntlets": "光脈の脈拳", "shield": "光脈の門盾",
    "knight_helm": "光脈の殻兜", "knight_cuirass": "光脈の殻胸甲", "knight_greaves": "光脈の殻脚甲", "knight_sabatons": "光脈の殻鉄靴",
    "wizard_hat": "光脈の結晶帽", "wizard_robe": "光脈の導衣", "wizard_legwear": "光脈の下衣", "wizard_shoes": "光脈の短靴",
    "healer_hood": "光脈の頭巾", "healer_robe": "光脈の白衣", "healer_legwear": "光脈の裾", "healer_shoes": "光脈の靴",
    "archer_cap": "光脈の目庇", "archer_jerkin": "光脈の軽殻", "archer_leggings": "光脈の脚絆", "archer_boots": "光脈の長靴",
    "rogue_mask": "光脈の断ち面", "rogue_garb": "光脈の白影装束", "rogue_leggings": "光脈の細袴", "rogue_tabi": "光脈の足袋",
    "monk_headband": "光脈の額環", "monk_gi": "光脈の道着", "monk_hakama": "光脈の袴", "monk_sandals": "光脈の草鞋",
}

DESCRIPTIONS = {
    "sword": "外殻の板金を打った黒い刃のまん中に、くもった結晶の導管が通る剣。振るうたびに、光の脈が鍔の結節から切っ先へ走る。",
    "greatsword": "外殻の重い板を重ねた両手剣。刃に四色の小さな門の戸がならび、ひとつずつ開いては、奥の光をのぞかせる。",
    "staff": "外殻の板金の表紙に、環の金の角をつけた書。上に脈打つ結晶の心臓が浮かび、頁から四本の光の脈が、心臓へ光を運ぶ。",
    "bell_staff": "柄に光の糸をらせんに巻いた鈴杖。先の結節の枠の四隅に、四色の端子が立つ。枠の中で結晶が脈打ち、小さな鈴が鳴る。",
    "bow": "外殻の板を三枚ずつ重ねた腕の弓。腕のふちの導管を、握りから先へ光が走る。弦は、循環路からほどいた光の糸。",
    "daggers": "白の多面片を、光の糸で一本の刃に止めた短剣。片はふだん少し浮いていて、振るうと、ひとつの刃に合わさる。",
    "gauntlets": "外殻の板金の籠手。手の甲で脈打つ結晶から、四本の導管が拳の節へのびる。打つたびに、脈が拳へ走る。",
    "shield": "外殻の板金の盾。黒い十字で四つに分けた面に、断絶の赤・忘却の白・静寂の青・零化の灰がならぶ。ふちは環の金。",
    "knight_helm": "外殻の板金の兜。目のすき間に、くもった結晶の帯。頭の上に、環の金の弧の飾り。",
    "knight_cuirass": "外殻の板金を横に重ねた胸甲。胸に、環の金の枠にはめた、くもった結晶の心臓。",
    "knight_greaves": "外殻の板金の脚甲。膝に、環の金の弧。",
    "knight_sabatons": "環の金のふちの、外殻の板金の鉄靴。",
    "wizard_hat": "青緑のやわらかい帽子。額に、くもった結晶の飾り。",
    "wizard_robe": "青緑の長い衣。白い糸で、循環路の線を縫い取ってある。高い襟と、結晶の留め具。",
    "wizard_legwear": "すそに白い循環路の線を縫った、青緑の下衣。",
    "wizard_shoes": "環の金の留め具の、青緑の短靴。",
    "healer_hood": "白の多面片を織りこんだ白い頭巾。上に、環の金の弧を三つ重ねた飾り。",
    "healer_robe": "白い衣。肩から青緑の帯を垂らし、胸に小さな結節の印。",
    "healer_legwear": "すそに青緑の筋の、白い裾。",
    "healer_shoes": "やわらかい白い布の靴。",
    "archer_cap": "外殻の板金の目庇をつけた、青緑の頭巾。",
    "archer_jerkin": "青緑の胴着に、外殻の板金の軽い胸当て。背に、導管を束ねた矢筒。",
    "archer_leggings": "膝に外殻の板金の当ての、青緑の脚絆。",
    "archer_boots": "足首に環の金の帯の、黒い長靴。",
    "rogue_mask": "断ちの刃片を重ねた、白い面。目のすき間だけが暗い。",
    "rogue_garb": "白の多面片を縫いつけた、白と灰の装束。胸に、青緑の帯を交差させる。",
    "rogue_leggings": "すねに白い刃片の当ての、灰の細袴。",
    "rogue_tabi": "底に外殻の板を重ねた足袋。足音を、白にとかす。",
    "monk_headband": "額をめぐる環の金の輪。まん中に、くもった結晶。",
    "monk_gi": "青緑の道着に、黒い帯。胸に、くもった結晶の数珠をかけている。",
    "monk_hakama": "黒い袴。すそに環の金の筋。",
    "monk_sandals": "外殻の板の底に、青緑の鼻緒の草鞋。",
}

# 武器：外殻の板金・刃片などの材料（どれにも門の破片を1つ）
WEAPON_MATS = {
    "sword": [("shell_plate", 4), ("sever_edge", 2), ("pulse_crystal", 1)],
    "greatsword": [("shell_plate", 6), ("ring_shard", 2), ("pulse_crystal", 1)],
    "staff": [("null_facet", 3), ("pulse_crystal", 2), ("ring_shard", 2)],
    "bell_staff": [("ring_shard", 3), ("pulse_crystal", 2), ("shell_plate", 2)],
    "bow": [("shell_plate", 3), ("sever_edge", 3), ("pulse_crystal", 1)],
    "daggers": [("sever_edge", 4), ("null_facet", 2), ("pulse_crystal", 1)],
    "gauntlets": [("shell_plate", 4), ("ring_shard", 2), ("pulse_crystal", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 40, "chest": 53, "legs": 45, "feet": 40}
ARMOR_MATS = {
    "knight": lambda n: [("shell_plate", n + 1), ("ring_shard", 1), ("pulse_crystal", 1)],
    "wizard": lambda n: [("null_facet", n), ("pulse_crystal", 1), ("ring_shard", 1)],
    "healer": lambda n: [("null_facet", n), ("ring_shard", 1), ("pulse_crystal", 1)],
    "archer": lambda n: [("shell_plate", n), ("sever_edge", 1), ("ring_shard", 1)],
    "rogue": lambda n: [("sever_edge", n), ("null_facet", 1), ("shell_plate", 1)],
    "monk": lambda n: [("shell_plate", n), ("pulse_crystal", 1), ("ring_shard", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("gate_fragment", 1)), 7, 55
    if slot == "offhand":
        return ing(("shell_plate", 5), ("ring_shard", 2), ("pulse_crystal", 1), ("gate_fragment", 1)), 7, 55
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("gate_fragment", 1))
    return ing(*mats), (7 if slot == "chest" else 6), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        main = "sever_edge" if suffix in ("daggers", "bow") else ("null_facet" if suffix == "staff" else "shell_plate")
        return ing((main, 2 if suffix in ("greatsword", "shield") else 1), ("pulse_crystal", 1))
    if job in ("knight", "archer", "monk"):
        return ing(("shell_plate", 2 if slot == "chest" else 1))
    if job == "rogue":
        return ing(("sever_edge", 2 if slot == "chest" else 1))
    return ing(("null_facet", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "lightvein", "series": "光脈シリーズ", "level": 76, "generation": 4, "factor": 2.56, "durability": 1.78,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}


if __name__ == "__main__":
    build(SPEC)
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
