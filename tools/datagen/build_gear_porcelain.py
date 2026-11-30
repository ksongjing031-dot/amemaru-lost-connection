"""12月1日：13階「崩壊した研究都市」の職業ごとの装備「白磁シリーズ」（6職業の武器7・盾1・防具一式24）と、13階のボスのレア
「記録者の眼鏡」を書き出す。

使い方: python3 tools/datagen/build_gear_porcelain.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、第3章の3つ目の13階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（回る・浮かぶ部品。技の仕組みは変えない）。11階の灼鋼・12階の鍛鉄と形が重ならないようにする。

こちらで決めたこと【補完】【提案】：
- 名前は「白磁シリーズ」【提案】（13階の警備機兵の陶器のように白い装甲と、研究院の白い石から。13階のテーマ「記録」「観測」
  「全員をつなぐ回路」を形に入れる：光の札・観測のレンズと環・青い回路・記録の書）
- 第3世代・コモン（工房で作る）。Lv52 から（13階の敵は Lv52〜56・ボスは Lv59）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.84倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.42倍
  （4レベルで0.06ずつ。12階は1.36倍）
- 素材は13階の警備機兵の装甲片・研究院の書きつけ・つぎはぎの皮・残響のインク・観測レンズのかけら・信号の結晶と、名のある魔物と
  ボスが持つ記録核のかけら（武器・盾・胴に1つ）。19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は11・12階と同じ：武器・盾・胴は6、ほかは5（第3章の上限の8の手前）
- 13階に布の素材はないので、法衣（ウィザード・ヒーラー）は、布のように柔らかい古代の紙「研究院の書きつけ」を重ねて仕立てる。
  革の防具（アーチャー・ローグ・モンク）は、失敗作の「つぎはぎの皮」をなめした薄い革
- 記録者の眼鏡：Phase 0-A 20章のボスのレア「記録者の眼鏡（頭：古代記録の場所が光って見える）」4%。エピック・第3世代・Lv56・
  どの職業も（頭）。特殊効果「記録の在りか」（record_sight：まだ読んでいない古代記録の場所が、threshold ブロックのうちで光って見える）
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_porcelain_gear.py。仕様書：docs/gear/porcelain.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, half_up, ing, read, write  # noqa: E402

NAMES = {
    "sword": "白磁の索引剣", "greatsword": "白磁の観測大剣", "staff": "白磁の記録の書", "bell_staff": "白磁の信号鈴杖",
    "bow": "白磁の照準弓", "daggers": "白磁の頁切り", "gauntlets": "白磁の機兵籠手", "shield": "白磁の盾",
    "knight_helm": "白磁の兜", "knight_cuirass": "白磁の胴鎧", "knight_greaves": "白磁の脚甲", "knight_sabatons": "白磁の鉄靴",
    "wizard_hat": "白磁の講師帽", "wizard_robe": "白磁の講師衣", "wizard_legwear": "白磁の下衣", "wizard_shoes": "白磁の革靴",
    "healer_hood": "白磁の医務頭巾", "healer_robe": "白磁の医務衣", "healer_legwear": "白磁の医務裾", "healer_shoes": "白磁の医務靴",
    "archer_cap": "白磁の観測帽", "archer_jerkin": "白磁の観測胴着", "archer_leggings": "白磁の観測脚絆", "archer_boots": "白磁の長靴",
    "rogue_mask": "白磁の単眼面", "rogue_garb": "白磁の書庫装束", "rogue_leggings": "白磁の脚絆", "rogue_tabi": "白磁の足袋",
    "monk_headband": "白磁の鉢巻", "monk_gi": "白磁の道着", "monk_hakama": "白磁の袴", "monk_sandals": "白磁の草鞋",
}

DESCRIPTIONS = {
    "sword": "陶器のように白い刃に、青い回路の線が走る剣。鍔のまん中に観測のレンズ。刃のまわりを四枚の光の札がめぐり、一枚ずつ裏返る。",
    "greatsword": "白い大きな刃の両手剣。鍔のまん中に青いレンズの目。刃のまわりを、観測の環が傾きながら回る。",
    "staff": "白い磁器の表紙の、記録の書。手の前に開いて浮かび、光の頁がひとりでにめくれる。まわりを、文字の流れる光の板が回る。",
    "bell_staff": "白い磁器の灯籠の中で、信号の結晶が青く明滅する杖。灯籠のまわりを細い環が回り、下に二つの白い鈴が下がる。",
    "bow": "白い磁器の腕に、青い回路の線の弓。握りの前に浮かぶ照準のレンズが、ゆっくり回る。弦は青く光る。",
    "daggers": "書庫で頁を切った、細く白い双刃。刃のふちは残響のインクで青く光り、手のまわりを光の文字がめぐる。",
    "gauntlets": "警備機兵の装甲と同じ、白い磁器の籠手。手の甲の青い核が脈を打ち、拳のまわりを小さな白い板が回る。",
    "shield": "警備機兵の盾と同じ形の、白い磁器の盾。まん中の観測のレンズから、下へ青い回路が走る。裏は黒く焼け焦げている。",
    "knight_helm": "白い磁器の兜。目のすき間に、青い一本の線。",
    "knight_cuirass": "白い磁器の胴鎧。黒い鋼の継ぎ目と、胸のまん中の観測のレンズ。",
    "knight_greaves": "白い磁器の板を重ねた脚甲。膝に黒い鋼の当て。",
    "knight_sabatons": "黒い鋼の底の、白い磁器の鉄靴。",
    "wizard_hat": "研究院の講師がかぶった、紺の角帽。板の角から青い房が下がり、前に小さなレンズの記章。",
    "wizard_robe": "紺の内着の上に、白い講師の上着。襟もとに真鍮の留め金、腰に紺の本。",
    "wizard_legwear": "すそに青い線の、紺の長い下衣。",
    "wizard_shoes": "真鍮の留め具の、革の靴。",
    "healer_hood": "白い頭巾の額に、青い線と、青い十字の白い記章。",
    "healer_robe": "研究院の医務室の、白い長衣。青い線の襟と合わせ、腰に薬の小瓶、背に白い医務の箱。",
    "healer_legwear": "すそに青い線の、白い長い下衣。",
    "healer_shoes": "紺の留めひもの、白い靴。",
    "archer_cap": "観測塔の当番がかぶった、白い磁器のひさしの革の帽子。右目の前に、観測のレンズを下ろしている。",
    "archer_jerkin": "白い磁器の肩当ての、革の胴着。背の矢筒に、青い羽根の矢。",
    "archer_leggings": "膝に白い磁器の当ての、革の脚絆。",
    "archer_boots": "白い磁器のつま先と、紺の折り返しの革の長靴。",
    "rogue_mask": "顔を覆う白い磁器の面。右目に観測のレンズ、左目に細いすき間。",
    "rogue_garb": "書庫の暗がりに溶ける、紺の装束。胸を交差するインクの染みた帯。",
    "rogue_leggings": "すねに白い磁器の当ての、紺の脚絆。",
    "rogue_tabi": "底に白い磁器を張った、紺の足袋。",
    "monk_headband": "額に小さな観測のレンズの、白い鉢巻。",
    "monk_gi": "紺の打ち合わせの白い道着。胸に白い磁器の円盤の首飾り、前腕に白い磁器の当て。",
    "monk_hakama": "紺の袴。すそに白い帯。",
    "monk_sandals": "白い磁器の底に、紺の鼻緒の草鞋。",
}

# 武器：警備機兵の装甲片の数と、そのほかの材料（どれにも記録核のかけらを1つ）
WEAPON_MATS = {
    "sword": [("warden_plate", 5), ("signal_crystal", 2), ("ghost_ink", 1)],
    "greatsword": [("warden_plate", 7), ("lens_shard", 2), ("signal_crystal", 1)],
    "staff": [("research_paper", 4), ("ghost_ink", 3), ("signal_crystal", 1)],
    "bell_staff": [("warden_plate", 3), ("signal_crystal", 3), ("lens_shard", 1)],
    "bow": [("warden_plate", 2), ("lens_shard", 3), ("chimera_hide", 1)],
    "daggers": [("warden_plate", 4), ("ghost_ink", 2), ("chimera_hide", 1)],
    "gauntlets": [("warden_plate", 4), ("chimera_hide", 3), ("signal_crystal", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 32, "chest": 40, "legs": 36, "feet": 32}
ARMOR_MATS = {
    "knight": lambda n: [("warden_plate", n + 1), ("signal_crystal", 1), ("lens_shard", 1)],
    "wizard": lambda n: [("research_paper", n), ("ghost_ink", 1), ("signal_crystal", 1)],
    "healer": lambda n: [("research_paper", n), ("lens_shard", 1), ("signal_crystal", 1)],
    "archer": lambda n: [("chimera_hide", n), ("lens_shard", 1), ("warden_plate", 1)],
    "rogue": lambda n: [("chimera_hide", n), ("ghost_ink", 1), ("warden_plate", 1)],
    "monk": lambda n: [("chimera_hide", n), ("signal_crystal", 1), ("warden_plate", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("archive_core_shard", 1)), 6, 42
    if slot == "offhand":
        return ing(("warden_plate", 6), ("lens_shard", 2), ("signal_crystal", 1), ("archive_core_shard", 1)), 6, 42
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("archive_core_shard", 1))
    return ing(*mats), (6 if slot == "chest" else 5), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("warden_plate", 2 if suffix in ("greatsword", "shield") else 1), ("signal_crystal", 1))
    if job == "knight":
        return ing(("warden_plate", 2 if slot == "chest" else 1))
    if job in ("wizard", "healer"):
        return ing(("research_paper", 2 if slot == "chest" else 1))
    return ing(("chimera_hide", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "porcelain", "series": "白磁シリーズ", "level": 52, "generation": 3, "factor": 1.84, "durability": 1.42,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# ---------------------------------------------------------------- 13階のボスのレア「記録者の眼鏡」

GLASSES = "recorder_glasses"
GLASSES_NAME = "記録者の眼鏡"
GLASSES_DESC = ("記録管理機アーキビストのレンズの目を、小さく磨いて枠にはめた眼鏡。かけると、まだ読んでいない古代記録のある所が、"
                "青い光の柱になって見える。都市の記録を、ひとつ残らず読もうとした者の眼鏡。")
EFFECT_LANG = {"effect.amemaru.record_sight": "まだ読んでいない古代記録のある所が、光って見える（%sブロックのうち）"}
SIGHT_BLOCKS = 48


def recorder_glasses():
    base = read(os.path.join(DATA, "amemaru/equipment", "frost_silver_archer_cap.json"))
    # 霜銀の軽装の頭（防御3・HP17・会心3）の1.96倍（Lv56。6階からの「1レベルで3%」の続き）を、レアなので6%上げた【補完】
    stats = OrderedDict()
    for key, value in base["stats"].items():
        stats[key] = value if value <= 3 else half_up(value * 1.96 * 1.06)
    write(os.path.join(DATA, "amemaru/equipment", GLASSES + ".json"), OrderedDict([
        ("slot", "head"), ("generation", 3), ("series", "13階のレア装備"), ("rarity", "epic"), ("required_level", 56),
        ("jobs", []),
        ("stats", stats),
        # 耐久：霜銀の軽装の頭（310）の1.48倍（Lv56。4レベルで0.06ずつ）
        ("durability", half_up(base["durability"] * 1.48 / 10.0) * 10), ("binding", "on_equip"),
        ("effects", [OrderedDict([("type", "record_sight"), ("percent", 100), ("threshold", SIGHT_BLOCKS)])]),
        ("rare", True),
        ("repair", ing(("lens_shard", 2), ("archive_core_shard", 1))),
        ("description", GLASSES_DESC)]))
    manifest = read(MANIFEST)
    if not any(a["series"] == GLASSES for a in manifest["armor"]):
        manifest["armor"].append(OrderedDict([("series", GLASSES), ("pieces", OrderedDict([("head", GLASSES)]))]))
    write(MANIFEST, manifest)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + GLASSES] = GLASSES_NAME
        data.update(EFFECT_LANG)
        write(path, data)
    print(GLASSES_NAME, "：エピック・Lv56・どの職業も（頭。まだ読んでいない古代記録の場所が光って見える）", dict(stats))


if __name__ == "__main__":
    build(SPEC)
    recorder_glasses()
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
