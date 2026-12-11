"""12月7日：20階「世界の中枢」の職業ごとの装備「暁光シリーズ」（6職業の武器7・盾1・防具一式24）と、
20階の記念品「零の残光」（見た目の装備。0-A 20章「NULL → 全員に記念品（見た目の装備「零の残光」）」）を書き出す。

使い方: python3 -I tools/datagen/build_gear_dawnlight.py

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」で、20階にも、その階のシリーズを1つ作る。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、武器は職業ごとに
一段豪華な形にし、GeckoLib で描く（揺れる・めぐる・灯る部品。技の仕組みは変えない）。11〜19階のシリーズと形が重ならないようにする。

Phase 0-A 20章（確定）：第4章の装備は「天輝シリーズ → 神域シリーズ（16〜19階のレア）」。20階の工房のシリーズの名前は決まっていない。
20章のボスごとのレア装備：20階・NULL「全員に記念品（見た目の装備「零の残光」）。ユニーク装備は23章」。

こちらで決めたこと【補完】【提案】：
- 名前は「暁光シリーズ」（世界の中枢で、リンク・コアが再起動し、十二の環の灯台がひとつずつ灯って、夜が明けるところから）。品の ID の
  頭は dawnlight。20階のテーマ「白の巨眷属の白い殻」「白の眷属がほどけた白い糸」「零の眷属の白い面」「中枢に漂う温かい光の粒」
  「虚空の藍」「十二の環と灯台」「結び」を形に入れる：白殻（あたたかい真珠の白）・ほどけた白糸と結び目・零の面の冷たい白・虚空の
  深い藍・夜明けの金（環の金より赤みのある暁の金）・暁のばら色の布・中枢の光粒の温かい琥珀色の光（武器だけ光る）
- 武器の形は、11〜19階（翼剣・橋剣・門大剣・薔薇剣・藤棚大剣・天秤剣・碑大剣・導管剣・四門大剣・押花書・問答書・循環書・鈴蘭杖・
  香炉杖・結節杖・蔓弓・光輪弓・外殻弓・棘刃・沈黙刃・断ち刃・牡丹拳・祈拳・脈拳など）と重ならないよう、灯台剣（鍔の灯室の中で
  光粒の灯がまわり、光の筋が掃く）・十二灯大剣（刃の藍の円盤に輪にならぶ十二の灯が、ひとつずつ灯る）・結び書（表紙を十字に結んだ
  白糸と、本の上でほどけた糸がひとりでに輪に結ばれて光粒を包む）・日の出杖（地平の弧のうしろから、光の玉が昇っては沈む）・弧弓
  （内がわのふちが夜明けの光で灯り、先の白糸の房が揺れる）・面刃（鍔の零の面の目に光が灯り、刃に白糸が巻きつく）・結び拳（手の
  甲の大きな結び目と、揺れるほどけた二本の端）にした
- 第4世代（第4章）・コモン（工房で作る）。Lv80 から（20階の敵は Lv83〜84・投影体は Lv86・NULL は Lv88）
- 数値は霜銀シリーズ（Lv24）の同じ品の2.68倍（6階からの「1レベルで3%」の続き。3以下の小さな数はそのまま）。耐久は1.84倍
  （4レベルで0.06ずつ。19階は1.78倍）
- 素材は20階のほどけた白糸・零の面のかけら・白殻のかけら・中枢の光粒と、NULL の投影体が残す投影の残光（武器・盾・胴に1つ）。
  19章の三すくみ：武器に結晶細工、防具と盾に補強金具を1つ（共通の書き出しが足す）
- 熟練度は19階と同じ（第4章）：武器・盾・胴は7、ほかは6。もらえる熟練の経験は、19階より少し多い
- 重鎧（ナイト）は、白殻のかけらを重ねた鱗の板に、暁の金のふち。盾と大剣も白殻。布の防具（ウィザード）は虚空の藍の布に白糸の
  結び、（ヒーラー）は白糸を織った白い布に暁のばら色。軽装（アーチャー）は暁のばら色と藍の布に白殻の片肩、ローグは零の面と藍の
  装束、モンクは暁のばら色の道着と白糸の鉢巻
- 記念品「零の残光」：頭の見た目の装備（どの職業も・Lv1・ステータスなし・壊れない・取引できない）。最終決戦のあと（エンディングを
  流し終えたとき）に、サーバーにいる全員へ。あとから入った人には、入ったときに1つ（tower/finale/ZeroAfterglow.java）
見た目（モデル・絵・持ち物の絵）は tools/artgen/make_dawnlight_gear.py。仕様書：docs/gear/dawnlight.md・docs/gear/rare_f20.md
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from floor_gear import ASSETS, DATA, MANIFEST, build, ing, read, write  # noqa: E402

NAMES = {
    "sword": "暁光の灯台剣", "greatsword": "暁光の十二灯大剣", "staff": "暁光の結び書", "bell_staff": "暁光の日の出杖",
    "bow": "暁光の弧弓", "daggers": "暁光の面刃", "gauntlets": "暁光の結び拳", "shield": "暁光の灯盾",
    "knight_helm": "暁光の白殻兜", "knight_cuirass": "暁光の白殻胸甲", "knight_greaves": "暁光の白殻脚甲",
    "knight_sabatons": "暁光の白殻鉄靴",
    "wizard_hat": "暁光の宵帽", "wizard_robe": "暁光の結び衣", "wizard_legwear": "暁光の宵裾", "wizard_shoes": "暁光の宵靴",
    "healer_hood": "暁光の日輪の被り", "healer_robe": "暁光の暁衣", "healer_legwear": "暁光の白裳", "healer_shoes": "暁光の白履",
    "archer_cap": "暁光の房頭巾", "archer_jerkin": "暁光の片殻胴着", "archer_leggings": "暁光の旅脚絆", "archer_boots": "暁光の旅靴",
    "rogue_mask": "暁光の零面", "rogue_garb": "暁光の結び装束", "rogue_leggings": "暁光の藍細袴", "rogue_tabi": "暁光の白糸足袋",
    "monk_headband": "暁光の結び鉢巻", "monk_gi": "暁光の暁道着", "monk_hakama": "暁光の宵袴", "monk_sandals": "暁光の白糸草鞋",
}

DESCRIPTIONS = {
    "sword": "白殻の刃の鍔に、小さな灯台の灯室をのせた剣。灯室の中で光粒の灯がめぐり、光の筋が、まわりを掃いていく。",
    "greatsword": "白殻を重ねた幅の広い両手剣。刃の藍の円盤に十二の灯が輪にならび、ひとつずつ灯っていく。",
    "staff": "白殻の表紙を、ほどけた白糸で十字に結んだ書。本の上で、ほどけた糸がひとりでに輪に結ばれ、温かい光粒を包む。",
    "bell_staff": "白殻の柄の先に、暁の金の地平の弧をのせた鈴杖。弧のうしろから、温かい光の玉が昇っては沈み、下で小さな鈴が揺れる。",
    "bow": "白殻の細い腕の弓。腕の内がわのふちが、夜明けの光で灯る。先に結んだ白糸の房が、風に揺れる。",
    "daggers": "鍔に零の面のかけらをはめた短剣。白い刃に白糸が巻きつき、振るうと、面の目のすき間に光が灯る。",
    "gauntlets": "白殻の板を重ねた籠手。手の甲で白糸が大きな結び目をつくり、ほどけた二本の端が揺れる。打つたびに、結び目が光る。",
    "shield": "まるい白殻の盾。藍の面に、十二の灯の点が輪にならぶ。まん中に、白糸の二重の輪と、暁の金の玉。",
    "knight_helm": "白殻を鱗のように重ねた兜。頭の上に、白殻の扇の飾り。額に暁の金の帯。",
    "knight_cuirass": "白殻の鱗の板を重ねた胸甲。胸に、十二の金の点が輪にならぶ藍の円盤。",
    "knight_greaves": "白殻の鱗の脚甲。膝に、暁の金の当て。",
    "knight_sabatons": "暁の金のふちの、白殻の鉄靴。",
    "wizard_hat": "虚空の藍の長い帽子。先に、白殻の三日月の飾り。",
    "wizard_robe": "虚空の藍の長い衣。胸で、白糸の大きな結び目を結び、ほどけた端を垂らす。",
    "wizard_legwear": "すそに白糸の縫い取りの、藍の裾。",
    "wizard_shoes": "暁の金の留め具の、藍の靴。",
    "healer_hood": "白糸を織った白い被り。額に、暁の金の小さな日輪。",
    "healer_robe": "白糸を織った白い衣。肩から、暁のばら色の帯を垂らす。",
    "healer_legwear": "すそに暁のばら色の筋の、白い裳。",
    "healer_shoes": "やわらかい白糸の履物。",
    "archer_cap": "暁のばら色の頭巾。うしろに、白糸の房を二つ下げる。",
    "archer_jerkin": "藍の胴着に、弓を引く方の肩だけ白殻の当て。背に、白殻の矢筒。",
    "archer_leggings": "膝に白殻の当ての、藍の脚絆。",
    "archer_boots": "足首に白糸を巻いた、ばら色の旅靴。",
    "rogue_mask": "零の面のかけらを合わせた白い面。目のすき間は、ひとすじだけ。",
    "rogue_garb": "虚空の藍の装束。胸で、白糸を十字に結ぶ。",
    "rogue_leggings": "すねに白殻の当ての、藍の細袴。",
    "rogue_tabi": "白糸で足首を結んだ足袋。足音を、虚空にとかす。",
    "monk_headband": "白糸をよった鉢巻。うしろで結んだ長い端と、額の光粒の玉。",
    "monk_gi": "暁のばら色の道着に、藍の帯。胸に、光粒の色の数珠をかけている。",
    "monk_hakama": "宵の藍の袴。すそに暁の金の筋。",
    "monk_sandals": "白殻の底に、白糸の鼻緒の草鞋。",
}

# 武器：白殻・白糸・面のかけら・光粒の材料（どれにも投影の残光を1つ）
WEAPON_MATS = {
    "sword": [("white_shell_shard", 4), ("unravelled_thread", 2), ("core_mote", 1)],
    "greatsword": [("white_shell_shard", 6), ("zero_mask_shard", 2), ("core_mote", 1)],
    "staff": [("unravelled_thread", 3), ("core_mote", 2), ("zero_mask_shard", 2)],
    "bell_staff": [("white_shell_shard", 3), ("core_mote", 2), ("unravelled_thread", 2)],
    "bow": [("white_shell_shard", 3), ("unravelled_thread", 3), ("core_mote", 1)],
    "daggers": [("zero_mask_shard", 4), ("unravelled_thread", 2), ("core_mote", 1)],
    "gauntlets": [("white_shell_shard", 4), ("unravelled_thread", 2), ("core_mote", 1)],
}
COUNT = {"head": 3, "chest": 5, "legs": 4, "feet": 3}
EXP = {"head": 43, "chest": 56, "legs": 48, "feet": 43}
ARMOR_MATS = {
    "knight": lambda n: [("white_shell_shard", n + 1), ("zero_mask_shard", 1), ("core_mote", 1)],
    "wizard": lambda n: [("unravelled_thread", n), ("core_mote", 1), ("zero_mask_shard", 1)],
    "healer": lambda n: [("unravelled_thread", n), ("white_shell_shard", 1), ("core_mote", 1)],
    "archer": lambda n: [("white_shell_shard", n), ("unravelled_thread", 1), ("zero_mask_shard", 1)],
    "rogue": lambda n: [("zero_mask_shard", n), ("unravelled_thread", 1), ("white_shell_shard", 1)],
    "monk": lambda n: [("unravelled_thread", n), ("core_mote", 1), ("white_shell_shard", 1)],
}


def recipe(suffix, job, slot):
    if slot == "weapon":
        return ing(*WEAPON_MATS[suffix], ("projection_afterglow", 1)), 7, 58
    if slot == "offhand":
        return ing(("white_shell_shard", 5), ("zero_mask_shard", 2), ("core_mote", 1), ("projection_afterglow", 1)), 7, 58
    mats = ARMOR_MATS[job](COUNT[slot])
    if slot == "chest":
        mats.append(("projection_afterglow", 1))
    return ing(*mats), (7 if slot == "chest" else 6), EXP[slot]


def repair(suffix, job, slot):
    if slot in ("weapon", "offhand"):
        if suffix == "daggers":
            main = "zero_mask_shard"
        elif suffix in ("bow", "staff"):
            main = "unravelled_thread"
        else:
            main = "white_shell_shard"
        return ing((main, 2 if suffix in ("greatsword", "shield") else 1), ("core_mote", 1))
    if job in ("knight", "archer", "monk"):
        return ing(("white_shell_shard", 2 if slot == "chest" else 1))
    if job == "rogue":
        return ing(("zero_mask_shard", 2 if slot == "chest" else 1))
    return ing(("unravelled_thread", 2 if slot == "chest" else 1))


SPEC = {
    "prefix": "dawnlight", "series": "暁光シリーズ", "level": 80, "generation": 4, "factor": 2.68, "durability": 1.84,
    "base": "frost_silver", "weapon_model": "geckolib", "names": NAMES, "descriptions": DESCRIPTIONS, "recipe": recipe,
    "repair": repair,
}

# 20階の記念品「零の残光」（見た目の装備。頭）
KEEPSAKE = "zero_afterglow"
KEEPSAKE_NAME = "零の残光"
KEEPSAKE_DESC = ("世界の中枢から持ち帰った、白いひとすじの光。頭のうしろに、うすい光の輪がかかる。輪の上の十二の小さな光は、"
                 "十二の環の灯台のように、かすかにまたたいている。")


def keepsake():
    """見た目の装備（cosmetic）：ステータスはない。どの職業も・Lv1・壊れない・取引できない（ひとりに一つの記念品）。"""
    write(os.path.join(DATA, "amemaru/equipment", KEEPSAKE + ".json"), OrderedDict([
        ("_comment", "20階の記念品「零の残光」（Phase 0-A 20章「NULL → 全員に記念品（見た目の装備「零の残光」）」）。見た目の装備："
                     "ステータスはなく、強化・鍛え直しもできない【補完】。最終決戦のあと、全員に1つ（tower/finale/ZeroAfterglow.java）。"
                     "tools/datagen/build_gear_dawnlight.py で書き出す"),
        ("slot", "head"), ("generation", 4), ("series", "最終決戦の記念品"), ("rarity", "epic"), ("required_level", 1),
        ("jobs", []), ("stats", OrderedDict()), ("cosmetic", True), ("fixed", True), ("durability", 0), ("binding", "bound"),
        ("rare", True), ("description", KEEPSAKE_DESC)]))
    manifest = read(MANIFEST)
    if not any(a["series"] == KEEPSAKE for a in manifest["armor"]):
        manifest["armor"].append({"series": KEEPSAKE, "pieces": {"head": KEEPSAKE}})
        write(MANIFEST, manifest)
    for code in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = read(path)
        data["item.amemaru." + KEEPSAKE] = KEEPSAKE_NAME
        write(path, data)


if __name__ == "__main__":
    build(SPEC)
    keepsake()
    # 言語ファイルの日本語と英語は同じ中身
    ja = read(os.path.join(ASSETS, "lang", "ja_jp.json"))
    en = read(os.path.join(ASSETS, "lang", "en_us.json"))
    if ja != en:
        raise SystemExit("ja_jp と en_us がそろっていない")
    print(json.dumps({"ok": True}))
