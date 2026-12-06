"""11月30日：8階「沈黙の湖」の職業ごとの装備「静氷シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。

使い方: python3 tools/datagen/build_gear_silent_ice.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）。8階には、ボスのレアの
湖主の髭弓（アーチャー）と祈願の静湖の真珠杖（ウィザード）しかなく、工房で作るシリーズがなかったので足す。共通の書き出しは floor_gear.py。

こちらで決めたこと【補完】：
- 第2世代・コモン（工房で作る）。Lv32 から（8階の敵は Lv32〜36・ボスは Lv39）
- 数値は霜銀シリーズ（Lv24）の同じ品の1.24倍（3以下の小さな数はそのまま）。耐久は1.12倍
- 素材は8階の静氷・大魚の鱗・声石・凍て鶴の冠羽・霧の糸と、名のある魔物とボスが持つ湖の真珠（武器・盾・胴に1つ）。
  19章の三すくみ（第2章から）：武器に結晶細工、防具と盾に補強金具を1つ
- 熟練度は第2章の上限（5）まで：武器・盾・胴は5、ほかは4
- 名前は、8階の素材「静氷」から。静氷の闘環・智環（8階のアクセサリー）と同じ「音を吸う氷」の品
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_silent_ice_gear.py。仕様書：docs/gear/silent_ice.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import build, ing  # noqa: E402

NAMES = {
    "sword": "静氷の剣", "greatsword": "静氷の大剣", "staff": "静氷の杖", "bell_staff": "静氷の鈴杖",
    "bow": "静氷の弓", "daggers": "静氷の双短剣", "gauntlets": "静氷の籠手", "shield": "静氷の盾",
    "knight_helm": "静氷の兜", "knight_cuirass": "静氷の胴鎧", "knight_greaves": "静氷の脚甲", "knight_sabatons": "静氷の鉄靴",
    "wizard_hat": "静氷の霧頭巾", "wizard_robe": "静氷の長衣", "wizard_legwear": "静氷の下衣", "wizard_shoes": "静氷の布靴",
    "healer_hood": "静氷の鶴頭巾", "healer_robe": "静氷の白法衣", "healer_legwear": "静氷の白下衣", "healer_shoes": "静氷の白靴",
    "archer_cap": "静氷の鱗笠", "archer_jerkin": "静氷の狩り胴着", "archer_leggings": "静氷の狩り脚絆", "archer_boots": "静氷の長靴",
    "rogue_mask": "静氷のひれ頭巾", "rogue_garb": "静氷の忍び装束", "rogue_leggings": "静氷の忍び脚絆", "rogue_tabi": "静氷の足袋",
    "monk_headband": "静氷の深編笠", "monk_gi": "静氷の道着", "monk_hakama": "静氷の袴", "monk_sandals": "静氷の草鞋",
}

DESCRIPTIONS = {
    "sword": "音を吸う静氷を研いだ片手剣。丸い鍔のまん中に声石。振っても、風を切る音がしない。",
    "greatsword": "幅の広い静氷の刃のふちに、大魚の鱗を重ねた両手剣。丸い鍔に声石、柄頭から凍て鶴の冠羽が下がる。",
    "staff": "先に静氷の小さな灯籠をつけた杖。灯籠の中で、青い声石が音もなく揺れる。",
    "bell_staff": "凍て鶴の首のように曲がった杖。くちばしの先から、湖の真珠の鈴が下がる。鳴らすと、音は胸の中でだけ響く。",
    "bow": "腕に凍て鶴の白い羽を重ねた弓。弭のあたりの羽は、風切りの黒。弦を放っても音がしない。",
    "daggers": "静氷の刃の背に、無音の大魚の透けたひれをつけた短剣。水を切るように、音もなく走る。",
    "gauntlets": "大魚の白い鱗を重ねた籠手。拳は静氷、甲に声石。",
    "shield": "大魚の鱗の形をした、下のまるい静氷の盾。表に白い鱗が重なり、まん中に声石。",
    "knight_helm": "口もとを静氷の板でおおった兜。頭の上から、凍て鶴の冠羽がうしろへ流れる。",
    "knight_cuirass": "静氷の胸板に、大魚の白い鱗を重ねた胴鎧。三段の鱗の肩当てと、胸の声石。",
    "knight_greaves": "膝に大魚の鱗を重ねた、静氷の脚甲。",
    "knight_sabatons": "鱗の甲をつけた静氷の鉄靴。氷の上を歩いても、足音がしない。",
    "wizard_hat": "霧の糸で織った高い頭巾。口もとは霧のヴェールでおおい、額に声石の輪。",
    "wizard_robe": "すそへいくほど霧のように淡くなる長衣。肩に大魚の鱗の肩掛け、胸に声石の留め具。",
    "wizard_legwear": "すそが霧のように淡くほどける下衣。",
    "wizard_shoes": "霧の糸の布の靴。静氷の留め具。",
    "healer_hood": "白い頭巾の上に、凍て鶴の淡い水色の冠。両わきに、黒い先の羽が重なる。",
    "healer_robe": "白い法衣の上に、黒い先の鶴の羽を重ねた肩掛け。首に湖の真珠の首飾り。",
    "healer_legwear": "すそに黒い先の羽を重ねた、白い長い下衣。",
    "healer_shoes": "白い布の靴に、湖の真珠の留め金。",
    "archer_cap": "大魚の白い鱗を重ねた、平たい笠。わきに凍て鶴の長い羽を一本さす。",
    "archer_jerkin": "霧の糸の胴着の胸に、大魚の鱗を重ねた当て。背の矢筒の矢羽根は凍て鶴の羽。",
    "archer_leggings": "すねに大魚の鱗の当てをつけた、霧の糸の脚絆。",
    "archer_boots": "霧の糸の長靴。ふちに大魚の鱗。",
    "rogue_mask": "湖の底の色の頭巾。頭の上に、大魚の透けた背びれが立つ。口もとを鱗の覆面がおおう。",
    "rogue_garb": "湖の底の色の装束に、大魚の鱗のたすき。腰に、透けたひれの飾り。",
    "rogue_leggings": "すねに大魚の鱗の当てをつけた、湖の底の色の脚絆。",
    "rogue_tabi": "底に静氷を張った、湖の底の色の足袋。足音を、氷が吸いこむ。",
    "monk_headband": "凍った葦で編んだ、頭をすっぽりおおう深い編笠。前の細い窓から、外が見える。",
    "monk_gi": "霧の色の道着に、湖の底の色の袈裟。首に湖の真珠の数珠。",
    "monk_hakama": "湖の底の色の袴。すそに静氷の帯。",
    "monk_sandals": "静氷の底に、霧の糸の鼻緒の草鞋。",
}

WEAPON_MAIN = {"sword": 5, "greatsword": 7, "staff": 3, "bell_staff": 4, "bow": 2, "daggers": 4, "gauntlets": 4}
WEAPON_EXTRA = {"staff": ("voice_stone", 3), "bow": ("crane_plume", 4), "bell_staff": ("crane_plume", 2),
                "daggers": ("fish_scale", 3), "gauntlets": ("fish_scale", 3)}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 24, "chest": 32, "legs": 28, "feet": 24}
ARMOR_MATS = {
    "knight": lambda n: [("silent_ice", n + 1), ("fish_scale", 1), ("voice_stone", 1)],
    "wizard": lambda n: [("mist_thread", n), ("silent_ice", 1), ("voice_stone", 1)],
    "healer": lambda n: [("mist_thread", n), ("crane_plume", 1), ("fish_scale", 1)],
    "archer": lambda n: [("fish_scale", n), ("crane_plume", 1), ("mist_thread", 1)],
    "rogue": lambda n: [("mist_thread", n), ("fish_scale", 1), ("silent_ice", 1)],
    "monk": lambda n: [("mist_thread", n), ("silent_ice", 1), ("fish_scale", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        extra = WEAPON_EXTRA.get(suffix, ("fish_scale", 2))
        second = ("fish_scale", 1) if suffix == "staff" else ("voice_stone", 1)
        return ing(("silent_ice", WEAPON_MAIN[suffix]), extra, second, ("lake_pearl", 1)), 5, 34
    if slot == "offhand":
        return ing(("silent_ice", 6), ("fish_scale", 2), ("voice_stone", 1), ("lake_pearl", 1)), 5, 34
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("lake_pearl", 1))
    return ing(*mats), (5 if slot == "chest" else 4), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("silent_ice", 2 if suffix in ("greatsword", "shield") else 1), ("fish_scale", 1))
    if job == "knight":
        return ing(("silent_ice", 2 if slot == "chest" else 1))
    if job == "archer":
        return ing(("fish_scale", 2 if slot == "chest" else 1))
    return ing(("mist_thread", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "silent_ice", "series": "静氷シリーズ", "level": 32, "generation": 2, "factor": 1.24, "durability": 1.12,
    "base": "frost_silver", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe, "repair": repair,
}

if __name__ == "__main__":
    build(SPEC)
