"""ボスの「参加者全員を狙う技」（一斉の印 volley・大技 nova）を、1〜10階のボスの定義に書き足す（11月28日【補完】。10階・11階は11月30日）。

11月28日のご指示「現在ボスが一人をターゲットしてその人にしか攻撃をしないので、ボス参加している人全員をターゲットにする攻撃を
追加して他のプレイヤーが一方的に攻撃できる状態を減らす（すごくでかい範囲攻撃やプレイヤーの立っている場所に攻撃を出すなど）」。
技の動きは enemy/boss/PartyAttacks.java（どのボスにも共通）。ここでは、ボスごとの強さ・間・大技の形だけを決める。

11月27日のボスの作り直しと同じく、ボスの定義（enemies/<ボス>.json）を直に書きかえる（何度動かしても同じになる）。
階の data の作り直し（build_floorN_data.py）でボスの定義を書き直したときは、11月27日の数値とあわせて、これをもう一度動かす。

使い方: python3 tools/datagen/add_party_attacks.py
"""
import json
import os
from collections import OrderedDict

HERE = os.path.dirname(os.path.abspath(__file__))
ENEMIES = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "data", "amemaru", "amemaru", "enemies"))

OUT, IN, SAFE = 1, 2, 4

# ボス: (一斉の印, 大技)。強さ（power）は、固有のギミックをしくじったときの一撃よりは弱く（11月27日の決まり）
PARTY = {
    "veldhorn": (
        {"power": 0.9, "windup": 1.6, "cooldown": 24.0, "range": 2.4, "waves": 2, "gap": 0.9, "first": 16.0, "lift": 0.35},
        {"power": 1.6, "windup": 2.8, "cooldown": 42.0, "range": 13.0, "kinds": OUT, "first": 34.0, "lift": 0.6}),
    "old_ward": (
        {"power": 1.0, "windup": 1.6, "cooldown": 24.0, "range": 2.5, "waves": 2, "gap": 0.9, "first": 15.0, "lift": 0.35},
        {"power": 1.8, "windup": 3.0, "cooldown": 44.0, "range": 14.0, "kinds": IN, "safe_radius": 7.0, "first": 32.0, "lift": 0.6}),
    "hydram": (
        {"power": 1.0, "windup": 1.6, "cooldown": 24.0, "range": 2.6, "waves": 2, "gap": 0.9, "first": 15.0, "lift": 0.4},
        {"power": 1.8, "windup": 3.0, "cooldown": 44.0, "range": 14.0, "kinds": OUT, "first": 32.0, "lift": 0.6}),
    "cantare": (
        {"power": 1.1, "windup": 1.5, "cooldown": 22.0, "range": 2.6, "waves": 3, "gap": 0.9, "first": 14.0, "lift": 0.35},
        {"power": 1.9, "windup": 3.2, "cooldown": 46.0, "range": 14.0, "kinds": IN, "safe_radius": 7.0, "first": 30.0, "lift": 0.6}),
    "ancient_guardian": (
        {"power": 1.1, "windup": 1.5, "cooldown": 22.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 14.0, "lift": 0.35},
        {"power": 2.0, "windup": 3.4, "cooldown": 48.0, "range": 15.0, "kinds": SAFE, "safe_count": 3, "safe_radius": 4.5,
         "first": 30.0, "lift": 0.6}),
    "ordo": (
        {"power": 1.2, "windup": 1.5, "cooldown": 22.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 14.0, "lift": 0.35},
        {"power": 2.0, "windup": 3.0, "cooldown": 44.0, "range": 15.0, "kinds": OUT | IN, "safe_radius": 7.0, "first": 30.0,
         "lift": 0.6}),
    "reflecta": (
        {"power": 1.2, "windup": 1.5, "cooldown": 22.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 14.0, "lift": 0.35},
        {"power": 2.1, "windup": 3.2, "cooldown": 46.0, "range": 15.0, "kinds": IN | SAFE, "safe_count": 3, "safe_radius": 4.5,
         "first": 30.0, "lift": 0.6}),
    "mune": (
        {"power": 1.2, "windup": 1.5, "cooldown": 22.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 14.0, "lift": 0.35},
        {"power": 2.1, "windup": 3.4, "cooldown": 48.0, "range": 15.0, "kinds": SAFE, "safe_count": 3, "safe_radius": 5.0,
         "first": 30.0, "lift": 0.6}),
    # 11月28日：9階の近衛長（しくじったときの一撃は、近衛の行進 march 3.4）
    "valgrim": (
        {"power": 1.25, "windup": 1.5, "cooldown": 22.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 14.0, "lift": 0.35},
        {"power": 2.2, "windup": 3.4, "cooldown": 46.0, "range": 15.0, "kinds": OUT | SAFE, "safe_count": 3, "safe_radius": 5.0,
         "first": 32.0, "lift": 0.6}),
    # 11月30日：10階の女王（レイド。しくじったときの一撃は、全忘却 oblivion 2.6）。大技は「白い渦（女王のそばへ）」と
    # 「オーロラの帳（部屋の金の円へ）」
    "forgotten_queen": (
        {"power": 1.25, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 18.0, "lift": 0.35},
        {"power": 2.2, "windup": 3.4, "cooldown": 50.0, "range": 16.0, "kinds": IN | SAFE, "safe_count": 4, "safe_radius": 5.0,
         "first": 40.0, "lift": 0.6}),
    # 11月30日：11階の掘削機兵（しくじったときの一撃は、炉の暴走 meltdown 2.6）。大技は「炉の熱波（離れろ）」と「吸気の渦（そばへ）」
    "grand_borer": (
        {"power": 1.25, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 18.0, "lift": 0.35},
        {"power": 2.2, "windup": 3.2, "cooldown": 48.0, "range": 15.0, "kinds": OUT | IN, "safe_radius": 7.0, "first": 36.0,
         "lift": 0.6}),
    # 12月1日：12階の炉心の巨人（しくじったときの一撃は、炉心の暴走 meltdown 2.6）。大技は「炉の熱波（離れろ）」と
    # 「冷却の霧（金の円へ）」
    "forgeheart": (
        {"power": 1.3, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 18.0, "lift": 0.35},
        {"power": 2.25, "windup": 3.2, "cooldown": 48.0, "range": 15.0, "kinds": OUT | SAFE, "safe_count": 3, "safe_radius": 5.0,
         "first": 38.0, "lift": 0.6}),
    # 12月1日：13階の記録管理機アーキビスト（しくじったときの一撃は、全削除 purge 2.6）。大技は「消去の嵐（管理機の足もとへ）」と
    # 「保存の光（金の円へ）」
    "archivist": (
        {"power": 1.3, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 18.0, "lift": 0.35},
        {"power": 2.3, "windup": 3.2, "cooldown": 48.0, "range": 15.0, "kinds": IN | SAFE, "safe_radius": 6.0, "safe_count": 3,
         "first": 40.0, "lift": 0.6}),
    # 12月1日：14階の同期体の集合コーラス（しくじったときの一撃は、全員同期 rite 2.4）。大技は「嘆きの大合唱（離れろ）」と
    # 「静けさの輪（金の円へ）」
    "chorus": (
        {"power": 1.3, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 18.0, "lift": 0.35},
        {"power": 2.2, "windup": 3.2, "cooldown": 48.0, "range": 15.0, "kinds": OUT | SAFE, "safe_radius": 6.0, "safe_count": 3,
         "first": 40.0, "lift": 0.6}),
    # 12月1日：15階の断絶の執行者（レイド。しくじったときの一撃は、孤立の檻の時間切れ cage 2.0）。大技は「断ち糸の嵐（離れろ）」と
    # 「結び目の光（金の円へ）」
    "executor": (
        {"power": 1.3, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 20.0, "lift": 0.35},
        {"power": 2.3, "windup": 3.4, "cooldown": 50.0, "range": 16.0, "kinds": OUT | SAFE, "safe_radius": 6.0, "safe_count": 4,
         "first": 42.0, "lift": 0.6}),
    # 12月6日：16階の天門の双翼（アルエだけが出す。しくじったときの一撃は、蘇りの光輪 pact 2.6）。大技は「双翼の羽ばたき（離れろ）」と
    # 「天門の光（金の円へ）」
    "heaven_wing": (
        {"power": 1.3, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 22.0, "lift": 0.35},
        {"power": 2.3, "windup": 3.4, "cooldown": 50.0, "range": 16.0, "kinds": OUT | SAFE, "safe_radius": 6.0, "safe_count": 3,
         "first": 44.0, "lift": 0.6}),
    # 12月6日：17階の庭守りの人形ハナモリ（しくじったときの一撃は、白い風 wither 2.6）。大技は「庭守りの大剪定（離れろ）」と
    # 「陽だまりの円（金の円へ）」
    "hanamori": (
        {"power": 1.3, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 22.0, "lift": 0.35},
        {"power": 2.3, "windup": 3.4, "cooldown": 50.0, "range": 16.0, "kinds": OUT | SAFE, "safe_radius": 6.0, "safe_count": 3,
         "first": 46.0, "lift": 0.6}),
    # 12月7日：18階の問いかけの像（しくじったときの一撃は、傾いた裁き judge 2.6）。大技は「天秤の雨（全員の足もと）」のあとの
    # 「白紙の宣告（離れろ）」と「誓いの光（金の円へ）」
    "inquirer": (
        {"power": 1.35, "windup": 1.5, "cooldown": 24.0, "range": 2.8, "waves": 3, "gap": 0.9, "first": 24.0, "lift": 0.35},
        {"power": 2.35, "windup": 3.4, "cooldown": 52.0, "range": 16.0, "kinds": OUT | SAFE, "safe_radius": 6.0, "safe_count": 3,
         "first": 48.0, "lift": 0.6}),
}

NOTE = ("11月28日のご指示「ボスが一人をターゲットしてその人にしか攻撃をしないので、ボス参加している人全員をターゲットにする攻撃を"
        "追加して他のプレイヤーが一方的に攻撃できる状態を減らす」【補完】：volley（一斉の印：参加者全員の足もとに円。waves 回、gap 秒ずつ"
        "遅れて追いかける）と nova（大技：kinds 1=ボスのまわり range・2=ボスのそばの金の円 safe_radius の外ぜんぶ・4=部屋の金の円"
        " safe_count 個の外ぜんぶ）を足した（enemy/boss/PartyAttacks.java。tools/datagen/add_party_attacks.py）。")


# 11月30日：1階のヴェルドホーンは、全員を狙う技をボスの形（根の牙・群れ走り）にしたので、一斉の印・大技は書き足さない
OWN_FORMS = {"veldhorn"}


def main():
    for boss, (volley, nova) in PARTY.items():
        if boss in OWN_FORMS:
            continue
        path = os.path.join(ENEMIES, boss + ".json")
        with open(path, encoding="utf-8") as fp:
            data = json.load(fp, object_pairs_hook=OrderedDict)
        skills = data.setdefault("skills", OrderedDict())
        skills["volley"] = OrderedDict(volley)
        skills["nova"] = OrderedDict(nova)
        comment = data.get("_comment", "")
        if NOTE not in comment:
            data["_comment"] = (comment + " " + NOTE).strip()
        with open(path, "w", encoding="utf-8") as fp:
            json.dump(data, fp, ensure_ascii=False, indent=2)
            fp.write("\n")
        print(boss, "volley", volley["power"], "nova", nova["power"], "kinds", nova["kinds"])


if __name__ == "__main__":
    main()
