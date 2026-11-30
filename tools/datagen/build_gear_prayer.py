"""11月30日：4階「崩壊した神殿」の職業ごとの装備「祈り石シリーズ」（6職業の武器7・盾1・防具一式24）を書き出す。

使い方: python3 tools/datagen/build_gear_prayer.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）。4階は、流紋シリーズ（3階）と
霜銀シリーズ（6階）の間で、4階の素材で作るシリーズがなかったので足す。共通の書き出しは floor_gear.py。

こちらで決めたこと【補完】：
- 第1世代・コモン（工房で作る）。Lv18 から（4階のおすすめ Lv15〜22）
- 数値は流紋シリーズ（Lv15）の同じ品の1.15倍（3以下の小さな数はそのまま）。耐久は1.08倍
- 素材は4階の石像のかけら・歌声の結晶・甲虫の結晶殻・聖獣のたてがみと、名のある魔物とボスが持つ祈り石（武器・盾・胴に1つ）。
  重い鎧と武器は石像のかけら（祈りの白い石）、ローブや軽装は聖獣のたてがみを織った布が多い
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_prayer_gear.py。仕様書：docs/gear/prayer.md
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import build, ing  # noqa: E402

NAMES = {
    "sword": "祈り石の剣", "greatsword": "祈り石の大剣", "staff": "祈り石の杖", "bell_staff": "祈り石の鈴杖",
    "bow": "祈り石の弓", "daggers": "祈り石の双短剣", "gauntlets": "祈り石の籠手", "shield": "祈り石の盾",
    "knight_helm": "祈り石の兜", "knight_cuirass": "祈り石の胴鎧", "knight_greaves": "祈り石の脚甲",
    "knight_sabatons": "祈り石の鉄靴",
    "wizard_hat": "祈り石の頭巾", "wizard_robe": "祈り石の長衣", "wizard_legwear": "祈り石の下衣", "wizard_shoes": "祈り石の布靴",
    "healer_hood": "祈り石のヴェール", "healer_robe": "祈り石の聖歌衣", "healer_legwear": "祈り石の白下衣",
    "healer_shoes": "祈り石の白靴",
    "archer_cap": "祈り石のたてがみ帽", "archer_jerkin": "祈り石の狩り胴着", "archer_leggings": "祈り石の革脚絆",
    "archer_boots": "祈り石の長靴",
    "rogue_mask": "祈り石の面頬", "rogue_garb": "祈り石の黒装束", "rogue_leggings": "祈り石の黒脚絆", "rogue_tabi": "祈り石の足袋",
    "monk_headband": "祈り石の鉢巻", "monk_gi": "祈り石の道着", "monk_hakama": "祈り石の袴", "monk_sandals": "祈り石の草鞋",
}

DESCRIPTIONS = {
    "sword": "乳白色の祈り石を削り出した片手剣。刃に金の筋が一本走り、鍔は神殿の入口のアーチの形。",
    "greatsword": "神殿の柱を一本、そのまま刃にしたような両手剣。根もとに、歌声の結晶をはめたアーチの窓。",
    "staff": "金のアーチの中に、歌声の結晶をひとつ浮かせた杖。耳を近づけると、遠い祈りの歌が聞こえる。",
    "bell_staff": "杖の先に、小さな鐘楼をのせた鈴杖。柱の間で藤色の鈴が揺れ、聖獣のたてがみの房が下がる。",
    "bow": "祈り石の細い板を重ねた弓。両の弭に、聖獣の金のたてがみの房。",
    "daggers": "藤色の結晶をふちに埋めた、白い石の双短剣。鍔は小さな鈴の形。",
    "gauntlets": "たてがみの布を巻いた拳に、祈り石の板を重ねた籠手。甲に、歌声の結晶がひとつ。",
    "shield": "上が丸い、神殿の扉の形の盾。金のふちと、まん中のアーチの窓に藤色の結晶。すそに手をつなぐ人の列。",
    "knight_helm": "祈り石の兜。頭の上に、耳から耳へ渡る金のアーチ。うしろに聖獣のたてがみの房が流れる。",
    "knight_cuirass": "胸にアーチの窓を彫った祈り石の鎧。肩は鐘の形に丸く、腰に壁画の帯の垂れ。",
    "knight_greaves": "祈り石の腿当てと、藤色の結晶をはめた金の膝当て。",
    "knight_sabatons": "つま先に金をかぶせた、祈り石の鉄靴。",
    "wizard_hat": "葡萄色の頭巾。うしろに、金のアーチの後光が立つ。",
    "wizard_robe": "葡萄色の長衣に、壁画の帯を縫った白いストール。胸の留め具は歌声の結晶。",
    "wizard_legwear": "すそに金の壁画の帯を縫った、葡萄色の下衣。",
    "wizard_shoes": "金の留め金の、白い布の靴。",
    "healer_hood": "白いヴェールに、金の輪と藤色の小さな鈴。",
    "healer_robe": "白い聖歌衣に、聖獣の金のたてがみで縁どった肩掛け。すそに藤色の鈴が三つ下がる。",
    "healer_legwear": "すそを藤色で縁どった、白い長い下衣。",
    "healer_shoes": "金の紐の、白い靴。",
    "archer_cap": "革の帽子のてっぺんに、聖獣の金のたてがみを立てたもの。額に祈り石の板。",
    "archer_jerkin": "革の胴着に、甲虫の結晶殻の胸当て。弓を持つ左の肩に、祈り石の肩当て。背に藤色の矢じりの矢筒。",
    "archer_leggings": "膝に祈り石の当てをつけた革の脚絆。",
    "archer_boots": "口に金のたてがみの房をつけた、ひざ下までの革の長靴。",
    "rogue_mask": "葡萄色の頭巾と、口もとを隠す白い祈り石の面頬（金の細い線）。",
    "rogue_garb": "葡萄色の装束に、ななめの白いたすき。たすきの結び目に、藤色の結晶。",
    "rogue_leggings": "すねに白い布を巻いた、葡萄色の脚絆。",
    "rogue_tabi": "底に祈り石を張った足袋。",
    "monk_headband": "額に、アーチを彫った祈り石の板。うしろに金のたてがみの房が下がる。",
    "monk_gi": "白い道着に、葡萄色の帯。首に歌声の結晶の大きな数珠。肩に金のたてがみのふさ。",
    "monk_hakama": "葡萄色の袴。すそに金の壁画の帯。",
    "monk_sandals": "祈り石の底の草鞋。",
}

WEAPON_MAIN = {"sword": 5, "greatsword": 7, "staff": 3, "bell_staff": 4, "bow": 3, "daggers": 4, "gauntlets": 5}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 18, "chest": 24, "legs": 20, "feet": 18}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(("statue_shard", WEAPON_MAIN[suffix]), ("song_crystal", 2), ("sacred_mane", 1), ("prayer_stone", 1)), 3, 26
    if slot == "offhand":
        return ing(("statue_shard", 6), ("beetle_shell", 2), ("prayer_stone", 1)), 3, 26
    n = COUNT[slot]
    if job == "knight":
        mats = [("statue_shard", n + 1), ("beetle_shell", 1), ("sacred_mane", 1)]
    elif job in ("wizard", "healer"):
        mats = [("sacred_mane", n), ("song_crystal", 2), ("statue_shard", 1)]
    else:
        mats = [("sacred_mane", n), ("beetle_shell", 1), ("statue_shard", 1)]
    if slot == "chest":
        mats.append(("prayer_stone", 1))
    return ing(*mats), (3 if slot == "chest" else 2), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        return ing(("statue_shard", 2 if suffix in ("greatsword", "shield") else 1), ("song_crystal", 1))
    if job == "knight":
        return ing(("statue_shard", 2 if slot == "chest" else 1))
    return ing(("sacred_mane", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "prayer_stone", "series": "祈り石シリーズ", "level": 18, "generation": 1, "factor": 1.15, "durability": 1.08,
    "base": "ryumon", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe, "repair": repair,
}

if __name__ == "__main__":
    build(SPEC)
