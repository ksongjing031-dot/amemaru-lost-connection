"""17階「記憶の庭園」のデータ（敵・落とし物・宝箱・物語・17日目のエルネスト・ノアの会話とクエスト・素材・言葉）を書き出す
（12月6日夜のご指示「続きから再開して次の層をつくってください」。Phase 8 その16。第4章「忘却された神域」）。

  python3 tools/mapgen/build_floor17.py        # 先に floors/floor17.json を作る
  python3 tools/datagen/build_floor17_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の17階（確定）：記憶が花として咲く庭園。花に触れると、その記憶が短く再生される。古代の人々の記憶に混じって、この20日間の
プレイヤー自身の記憶の花も咲いている（サーバーの記録から作る。W7：出すのはMinecraftのプレイヤー名と、その人が実際にしたことの記録だけ。
性格や台詞は付けない）。雑魚は庭師人形・記憶喰いの蝶・棘の残響・白い花（触れると「忘却」状態）。ボスは庭守りの人形ハナモリ（記憶の花を
「剪定」して消そうとする。守るべき花を守りながら戦う）。ギミックは記憶の花を咲かせる（tower/garden/GardenService）。古代記録「NULLの観察記録」
（records/f17_null_watch.json。文は変えない）と「庭師のメモ」（records/f17_gardener.json。隠し称号のヒント）。物語は17日目：NULLの過去が
明らかになる。ノアの記憶の花だけがない（「わたしの花は、ないね」）。ロストの侵食：白い花が記憶を消していく。物語フラグ null_past
（0-A 11章：17階の記録を読む）。

17日目の流れ（【補完】）：
  1. 17階に入ると、庭の入口。つぼみの門は、違う人どうしの助け合い（回復・蘇生・連携技・結び直し・縛めをほどく・水盤でふたり並んで
     しゃがむ）で咲く記憶の花の数で開く。ひとりなら、水盤でしゃがめば咲く
  2. 思い出の花壇に入ると、ノアの場面（本人だけ。一人一度）。塔を登った人たちの記憶の花の中に、ノアの花だけがない
  3. 管理者の東屋で「NULLの観察記録」を読むと、NULLの過去の場面（本人だけ）。終わるとサーバーの物語フラグ ch4/null_past。
     エルネストへ（クエスト「NULLの観察記録」）
  4. 庭師の道具小屋で「庭師のメモ」を読むと、白い花に触れずに通り抜けた人への、庭の礼の話（隠し称号のヒント）

明かす順番（Phase 0-A 12章の情報公開の管理表）に合わせる：
  - 17日目に出してよい：NULLの過去（優しかった頃・実験への反対 ○16〜17日目）・ノアの花がないこと（17日目）
  - 出さない：NULLの目的（最終断絶 ○18日目）・「最終断絶」という言葉（17日目まで）・ノアの正体（✕。花がない理由も、だれも断定しない）・
    18日目のNULLの「まだ、そこにいたのか」・NULLの「……私は消します」の行
  - NULLの口調：です・ます。「！」を使わない（下の check_words が確かめる）
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import actor, choice, flags, remove, sub  # noqa: E402

FLOOR = 17
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("最終断絶", "NULLの心", "切り離された", "まだ、そこにいたのか", "私は消します", "わたしは消します", "つながりを消す",
            "すべてを消す", "ノアの正体", "NULLの一部")


def enemy(comment, name, level, desc, stats, exp, skills, behavior, loot, rare, model=None, pity=None, bestiary=True, lost=False):
    d = OrderedDict()
    d["_comment"] = comment
    d["name"] = name
    if model:
        d["model"] = model
    d["floor"] = FLOOR
    d["level"] = level
    d["description"] = desc
    d["stats"] = stats
    d["exp"] = exp
    d["skills"] = skills
    d["behavior"] = behavior
    if loot is not None:
        drops = OrderedDict([("loot_table", "amemaru:entities/" + loot)])
        if pity is not None:
            drops["pity"] = pity
        drops["rare"] = rare
        d["drops"] = drops
    if lost:
        d["lost"] = True
    if not bestiary:
        d["bestiary"] = False
    return d


# 庭の色：花の桃色と、葉の緑の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_white", "chance": 0.6}, {"item": "amemaru:crystal_fruit_azure", "chance": 0.3}]
CROWN = [{"item": "amemaru:keeper_blossom", "chance": 0.6}]

ENEMIES = OrderedDict()
ENEMIES["garden_doll"] = enemy(
    "庭師人形（17階の雑魚。Phase 0-A 9章の17階「庭師人形」。enemy/garden/GardenDoll.java）。記憶の庭園の手入れをつづける白い陶器の人形。"
    "刈りこみ（shears。前の扇）。踏みこみ刈り（lunge：少し離れた人へ線の印。予兆のあとで線の上を踏みこむ。width）。数値は【補完】",
    "庭師人形", 69,
    "白い陶器の顔に、緑の前掛け。大きな剪定鋏をかかえた人形。主のいない庭を、今日も手入れしている。",
    st(7000, 404, 34, 0.30, 26, 16), 155,
    OrderedDict([
        ("shears", {"power": 1.15, "windup": 0.85, "cooldown": 2.6, "range": 3.4, "angle": 100}),
        ("lunge", {"power": 1.3, "windup": 1.1, "cooldown": 8.0, "range": 9.0, "width": 1.6}),
    ]),
    OrderedDict(),
    "garden_doll", FRUITS + CROWN)
ENEMIES["memory_moth"] = enemy(
    "記憶喰いの蝶（17階の雑魚。Phase 0-A 9章の17階「記憶喰いの蝶」。enemy/garden/MemoryMoth.java）。花の記憶を吸って生きる、白紫の大きな"
    "蝶。鱗粉の粒（needle）。記憶喰い（devour：ひとりへ光の糸を伸ばし、予兆のあいだ記憶を吸う。崩せる構え〈break × 最大HP を削るか、"
    "よろめかせると止まる〉。止められないと、ロスト状態「忘却」oblivion_seconds 秒）。数値は【補完】",
    "記憶喰いの蝶", 69,
    "白紫の大きな蝶。翅の模様が、だれかの顔のように見える。花から花へ、記憶を吸って渡っていく。",
    st(5000, 392, 24, 0.32, 26, 16), 140,
    OrderedDict([
        ("needle", {"power": 1.0, "windup": 0.8, "cooldown": 2.8, "range": 13.0, "speed": 0.9}),
        ("devour", {"power": 0.6, "windup": 2.0, "cooldown": 12.0, "range": 10.0, "break": 0.12}),
    ]),
    OrderedDict([("keep_distance", 6), ("hover_height", 2.5), ("oblivion_seconds", 8.0)]),
    "memory_moth", FRUITS, lost=True)
ENEMIES["thorn_echo"] = enemy(
    "棘の残響（17階の雑魚。Phase 0-A 9章の17階「棘の残響」。enemy/garden/ThornEcho.java）。踏みにじられた花壇の記憶が、棘の茂みになって"
    "動き出したもの。棘の鞭（lash。前の線）。棘の檻（cage：ひとりの足もとに円の印。円の中の人を seconds 秒閉じこめる。仲間がそばで"
    "しゃがむとほどける〈記憶の庭園では、記憶の花が咲く〉・清め・時間）。数値は【補完】",
    "棘の残響", 70,
    "黒ずんだ薔薇の蔓が、人の形に絡まったもの。踏みにじられた花壇の記憶が、棘になって動き出したという。",
    st(8800, 410, 42, 0.18, 24, 14), 160,
    OrderedDict([
        ("lash", {"power": 1.1, "windup": 0.9, "cooldown": 3.0, "range": 6.0, "width": 1.4}),
        ("cage", {"power": 0.6, "windup": 1.2, "cooldown": 14.0, "range": 12.0, "radius": 1.6, "seconds": 5.0}),
    ]),
    OrderedDict(),
    "thorn_echo", FRUITS)
ENEMIES["white_bloom"] = enemy(
    "白い花（17階の雑魚。Phase 0-A 9章の17階「白い花（触れると「忘却」状態）」・ロストの侵食「白い花が記憶を消していく」。"
    "enemy/garden/WhiteBloom.java）。記憶を吸いつくして真っ白になった、背の高い花。動かない。白い吐息（breath：まわりの小さな円。"
    "当たると「忘却」）。素手や刃でそばから打つ（touch_reach のうち）と、白い花に触れたことになる（「忘却」。隠し称号「白い花を摘まなかった人」を"
    "もう取れない）。数値は【補完】",
    "白い花", 70,
    "記憶を吸いつくして、真っ白になった花。風もないのに、ゆっくり揺れている。触れた者の記憶を、ひとつ持っていく。",
    st(4200, 380, 20, 0.0, 12, 8), 120,
    OrderedDict([
        ("breath", {"power": 0.9, "windup": 1.2, "cooldown": 6.0, "range": 2.6}),
    ]),
    OrderedDict([("oblivion_seconds", 6.0), ("touch_reach", 4.0)]),
    "white_bloom", [{"item": "amemaru:crystal_fruit_white", "chance": 0.8}], lost=True)
ENEMIES["petal_bearer"] = enemy(
    "記憶の花びらを運ぶ蝶（17階の追跡のできごと【提案】）。記憶喰いの蝶の見た目を借りる。だれも襲わない（attack 0・aggro_range 0・技なし）。"
    "人が気づく距離に入るか傷つくと、温室の花びらの寝床（巣）へ飛んで逃げる。巣に着く前に倒すと、ごほうび。数値は【補完】",
    "記憶の花びらを運ぶ蝶", 69,
    "記憶の花びらを、一枚かかえて運ぶ蝶。人の気配を感じると、温室の奥の寝床へ逃げていく。",
    st(3400, 0, 20, 0.36, 18, 0), 75, OrderedDict(),
    OrderedDict([("keep_distance", 4), ("hover_height", 2.0), ("scale", 1.1)]),
    "memory_moth", [{"item": "amemaru:crystal_fruit_white", "chance": 3.0}], model="amemaru:memory_moth", bestiary=False)
ENEMIES["head_gardener"] = enemy(
    "庭師頭（17階の名のある魔物。庭師の道具小屋の前の庭。花畑のつぼみの門の先。庭師人形の体を借りる 1.6倍）。剪定の嵐（spin：まわりの円）。"
    "HPが半分を切ると一度だけ、庭師人形を call_count 体呼ぶ。数値は【補完】",
    "庭師頭", 72,
    "庭師人形を束ねる、ひときわ大きな人形。胸に、色あせた庭師の名札。鋏の刃だけが、今も新しく光っている。",
    st(46000, 448, 44, 0.30, 30, 18), 950,
    OrderedDict([
        ("shears", {"power": 1.35, "windup": 0.85, "cooldown": 2.4, "range": 4.0, "angle": 120}),
        ("lunge", {"power": 1.5, "windup": 1.0, "cooldown": 7.0, "range": 11.0, "width": 2.0}),
        ("spin", {"power": 1.5, "windup": 1.4, "cooldown": 11.0, "range": 4.5}),
    ]),
    OrderedDict([("head", 1.0), ("scale", 1.6), ("call_count", 2)]),
    "garden_doll", [{"item": "amemaru:keeper_blossom", "chance": 35.0}, {"item": "amemaru:shear_shard", "chance": 60.0},
                    {"item": "amemaru:crystal_fruit_white", "chance": 12.0}], model="amemaru:garden_doll")
ENEMIES["great_moth"] = enemy(
    "大翅の記憶喰い（17階の名のある魔物。温室の奥。温室のつぼみの門の先。記憶喰いの蝶の体を借りる 2.6倍）。記憶喰いをふたりへ同時に。"
    "鱗粉の嵐（storm：みなの足もとに円の印。radius）。数値は【補完】",
    "大翅の記憶喰い", 72,
    "温室の奥に棲む、両の翅を広げると人の背丈ほどもある蝶。翅に浮かぶ顔は、ひとつではない。",
    st(40000, 440, 36, 0.30, 30, 18), 950,
    OrderedDict([
        ("needle", {"power": 1.2, "windup": 0.8, "cooldown": 2.4, "range": 15.0, "speed": 1.0}),
        ("devour", {"power": 0.8, "windup": 2.2, "cooldown": 14.0, "range": 12.0, "break": 0.08}),
        ("storm", {"power": 1.2, "windup": 1.4, "cooldown": 13.0, "range": 20.0, "radius": 2.6}),
    ]),
    OrderedDict([("great", 1.0), ("scale", 2.6), ("keep_distance", 7), ("hover_height", 3.0), ("oblivion_seconds", 8.0)]),
    "memory_moth", [{"item": "amemaru:keeper_blossom", "chance": 35.0}, {"item": "amemaru:moth_scale", "chance": 60.0},
                    {"item": "amemaru:crystal_fruit_white", "chance": 12.0}], model="amemaru:memory_moth", lost=True)
ENEMIES["old_thorn"] = enemy(
    "古い棘の残響（17階の名のある魔物。棘の小道の北の空き地。棘の残響の体を借りる 1.8倍）。棘の檻をふたりへ同時に。棘の茂み（thicket："
    "まわりのいくつかの所と、人の足もとに円の印。棘が突き出す）。数値は【補完】",
    "古い棘の残響", 72,
    "棘の小道の奥で、長い年月をかけて大きくなった棘の茂み。中心に、枯れた花束がひとつ埋もれている。",
    st(58000, 452, 50, 0.16, 30, 18), 1050,
    OrderedDict([
        ("lash", {"power": 1.3, "windup": 0.9, "cooldown": 2.8, "range": 7.0, "width": 1.8}),
        ("cage", {"power": 0.8, "windup": 1.2, "cooldown": 12.0, "range": 14.0, "radius": 1.8, "seconds": 5.0}),
        ("thicket", {"power": 1.4, "windup": 1.4, "cooldown": 12.0, "range": 8.0, "radius": 2.4, "count": 4}),
    ]),
    OrderedDict([("old", 1.0), ("scale", 1.8)]),
    "thorn_echo", [{"item": "amemaru:keeper_blossom", "chance": 35.0}, {"item": "amemaru:echo_thorn", "chance": 60.0},
                   {"item": "amemaru:crystal_fruit_white", "chance": 12.0}], model="amemaru:thorn_echo")


def boss_rare():
    """庭守りの人形ハナモリのレア：庭守りの剪定鋏（0-A 21章。3%。12月7日の17階の装備の組で足した）。花冠はかならず2つ"""
    return [{"item": "amemaru:keeper_shears", "chance": 3, "rarity": "epic"},
            {"item": "amemaru:keeper_blossom", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 15, "pity": False}]


BOSS_SKILLS = OrderedDict([
    ("snip", {"power": 1.1, "windup": 0.9, "anim_windup": 0.8, "cooldown": 3.0, "range": 5.5, "angle": 70}),
    ("mow", {"power": 1.6, "windup": 1.6, "anim_windup": 1.4, "cooldown": 10.0, "range": 7.5, "angle": 200, "first": 5.0}),
    ("hedge", {"power": 1.4, "windup": 1.8, "anim_windup": 1.6, "cooldown": 16.0, "range": 14.0, "inner": 6.0, "first": 9.0}),
    ("vine", {"power": 0.6, "windup": 1.2, "anim_windup": 1.0, "cooldown": 18.0, "range": 24.0, "radius": 1.8, "seconds": 6.0, "solo": 0.5,
              "first": 14.0}),
    ("throw", {"power": 1.3, "windup": 1.2, "anim_windup": 1.0, "cooldown": 12.0, "range": 40.0, "width": 2.0, "far": 18.0, "seconds": 8.0}),
    ("prune", {"power": 1.2, "windup": 3.5, "cooldown": 26.0, "range": 3.5, "first": 12.0, "solo": 1.4, "solo_radius": 1.3, "break": 0.06,
               "stagger": 3.0, "stagger_taken": 1.3, "edge": 0.08, "edge_max": 3, "refuge": 4.0, "ward": 0.1, "regrow": 15.0,
               "regrow_range": 8.0, "min_share": 0.4, "stumps": 6.0}),
    ("twin", {"power": 1.2, "windup": 4.5, "cooldown": 34.0, "range": 3.5, "first": 10.0, "solo": 1.4, "break": 0.09}),
    ("seeds", {"power": 0.0, "windup": 1.4, "cooldown": 30.0, "range": 0.0, "first": 15.0, "count": 3, "solo_count": 2, "max": 6,
               "ring": 0.35, "hurry": 0.8}),
    ("storm", {"power": 0.8, "windup": 1.6, "cooldown": 0.0, "range": 10.0, "push": 1.2}),
    ("final", {"power": 1.2, "windup": 6.0, "cooldown": 40.0, "range": 3.5, "first": 6.0, "solo": 1.4, "break": 0.12}),
    ("wither", {"power": 2.6, "windup": 0.0, "cooldown": 0.0, "range": 12.0, "solo": 0.75, "oblivion": 5.0, "heal": 0.03, "barren": 1.6}),
])
BOSS_COMMENT = (
    "17階のボス、庭守りの人形ハナモリ（Phase 0-A 9章の17階「記憶の花を「剪定」して消そうとする。守るべき花を守りながら戦う」。enemy/boss/"
    "Hanamori.java。12月6日の基準 docs/boss_standard.md）。円庭のまわりに守りの花6本（階の定義の boss_marks.flowers）。snip（通常。"
    "第2段階から二度）・mow（強。前の広い扇）・hedge（範囲：inner〜range の輪）・vine（縛る。清め・仲間がそばでしゃがむ・時間）・throw（条件："
    "far より遠くに seconds 秒いる人へ。行きと帰りの線）・prune（固有のギミック：守りの花のそばへ跳び、花のまわりに円。予兆のあいだ崩せる"
    "構え〈break × 最大HP。崩すと stagger 秒ひざをつき、stagger_taken 倍受ける〉。円の中に人がいれば花は守られ、円の中の人で power を分けて"
    "受ける〈min_share より少なくはならない〉。だれもいなければ花は刈られ、wither〈白い風：花のまわり range の人に power。固有のギミックを"
    "しくじったときの一撃なので、大技より強い。円庭の全員に「忘却」oblivion 秒。ハナモリは heal 癒え、鋏が研がれる〈edge ずつ。"
    "edge_max まで〉〉。刈られた花は、regrow 秒のあと、そば regrow_range で助け合いが起きると、また咲く。咲いている守りの花のそば refuge の"
    "人は、受けるダメージが ward 減る〈記憶の加護〉）。第2段階（65〜30%）：storm（段階の変わり目の花嵐。帽子の花が満開）・twin（判断："
    "向かい合う2本を同時に剪定）・seeds（白い花の魔物を呼ぶ。咲いている間は剪定の予兆が hurry 倍）。第3段階（30%〜）：帽子の花が白く枯れ、"
    "刈られた花の切り株から白い吐息（stumps 秒ごと）・final（最後の剪定：残った花をすべて同時に。ひとりなら2本、ふたりなら3本まで。"
    "花がひとつもなければ、円庭の全員に wither.barren）。数値は【補完】")
ENEMIES["hanamori"] = enemy(
    BOSS_COMMENT,
    "庭守りの人形ハナモリ", 75,
    "記憶の庭園の円庭を守る、背の高い陶器の人形。つばの広い帽子に花を挿し、大きな剪定鋏を持つ。庭の花を、ひとつずつ切りそろえていく。"
    "――咲きすぎた記憶は、庭を荒らすから。",
    st(250000, 400, 40, 0.14, 64, 48), 6000,
    BOSS_SKILLS,
    OrderedDict([("hp_bars", 5)]),
    "hanamori", boss_rare(), pity=True)

LOOT = {
    "garden_doll": [pool("amemaru:shear_shard", 0.6, 1, 2), pool("amemaru:memory_dew", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "memory_moth": [pool("amemaru:moth_scale", 0.6, 1, 2), pool("amemaru:memory_dew", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "thorn_echo": [pool("amemaru:echo_thorn", 0.6, 1, 2), pool("amemaru:memory_dew", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "white_bloom": [pool("amemaru:white_petal", 0.7, 1, 2), pool("amemaru:memory_dew", 0.08)],
    "hanamori": [pool("amemaru:shear_shard", None, 3, 5), pool("amemaru:keeper_blossom", None, 1, 2),
                 pool("amemaru:memory_dew", None, 2, 4), pool("amemaru:moth_scale", 0.8, 1, 2), pool("amemaru:echo_thorn", 0.8, 1, 2),
                 pool("amemaru:knot_cord", 0.6, 1, 2), pool("amemaru:clear_echo", 0.6)],
}


def e(item, weight, lo=1, hi=1, roll=False):
    x = OrderedDict([("type", "minecraft:item"), ("name", item), ("weight", weight)])
    fns = []
    if hi > 1 or lo > 1:
        fns.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if roll:
        fns.append({"function": "amemaru:roll_accessory"})
    if fns:
        x["functions"] = fns
    return x


# 第4章のアクセサリー（16階で作った一覧。17階の宝箱にも入る）
CH4_ACCESSORIES = ["amemaru:skyglow_battle_ring", "amemaru:skyglow_wisdom_ring", "amemaru:silver_feather_necklace",
                   "amemaru:pledge_bracelet", "amemaru:light_thread_charm", "amemaru:heaven_gate_clasp"]
COMMON = [("amemaru:shear_shard", 14, 1, 3), ("amemaru:moth_scale", 12, 1, 3), ("amemaru:echo_thorn", 12, 1, 3),
          ("amemaru:white_petal", 8, 1, 2), ("amemaru:memory_dew", 8, 1, 2)]


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e(i, w, lo, hi) for i, w, lo, hi in COMMON] + [e("amemaru:knot_cord", 10, 1, 2),
                                                                        e("amemaru:polishing_powder", 8, 1, 3),
                                                                        e("minecraft:bread", 6, 1, 3), e("amemaru:echo_fragment", 5)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.18}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_azure", "weight": 2},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_gold", "weight": 1}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.16}]},
        ],
    }


def deep_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
             "entries": [e(i, w + 4, lo + 1, hi + 1) for i, w, lo, hi in COMMON] + [e("amemaru:polishing_powder", 8, 1, 3),
                                                                                    e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:keeper_blossom"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in CH4_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.5}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


def choice_medicine():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:healing_potion_medium", 20, 1, 2), e("amemaru:antidote", 10, 2, 3), e("amemaru:mana_water_medium", 18, 1, 2),
                         e("amemaru:herb_tea", 12, 1, 2), e("amemaru:knot_cord", 16, 1, 3), e("amemaru:healing_potion_small", 8, 1, 2)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:healing_potion_medium",
                                      "functions": [{"function": "minecraft:set_count", "count": 2}]}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.5}]},
        ],
    }


def choice_tools():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e(i, w + 6, lo + 2, hi + 2) for i, w, lo, hi in COMMON] + [e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in CH4_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（17日目）

NULL_PAST = "amemaru:ch4/null_past"
HANAMORI_DOWN = "amemaru:ch4/hanamori_down"
NULL_WATCH_READ = "amemaru:story/f17_null_watch_read"
GARDENER_READ = "amemaru:story/f17_gardener_read"
FLOWERBED_SEEN = "amemaru:story/garden_flowerbed_seen"
WATCH_QUEST = "amemaru:null_watch"
# 観察記録を読んだあとの、NULLの声（本人だけ。過去だけを話す。目的には触れない）。です・ます。「！」を使わない
NULL_PAST_LINES = [
    "……読みましたか。それは、わたしが見てきたものです。",
    "裏切りも、嫉妬も、別れも、争いも。わたしは、毎日、見ていました。",
    "痛みの記録は、毎日、届きました。ひとつ残らず、受け取りました。",
    "わたしは、反対しました。つながりを強めれば、痛みも増幅する、と。",
    "聞き入れられませんでした。……それだけのことです。",
]
# 古代の人々の記憶（花畑・温室・小屋などの花。本人の画面の字幕に、ひとつ流れる）
ANCIENT = OrderedDict([
    ("a1", "……市場の朝。焼きたてのパンの匂いと、だれかの笑い声。"),
    ("a2", "……祭りの夜。手をつないだ子どもが、灯りの数を数えている。"),
    ("a3", "……「必ず戻る」と言った背中。その人は、戻ってこなかった。"),
    ("a4", "……友の秘密を、金貨三枚で売った。友は、まだ知らない。"),
    ("a5", "……褒められるのは、いつも妹。わたしの絵は、だれも見ない。"),
    ("a6", "……境の石をめぐって、隣の家と口をきかなくなった。十年も。"),
    ("a7", "……初めての研究発表。手が震えて、声が出なかった。"),
    ("a8", "……年老いた犬の頭を、最後になでた日。あたたかかった。"),
    ("a9", "……「つながれば、もう誰も孤独じゃない」と、だれかが言った。"),
    ("a10", "……婚礼の鐘。花びらが、雨みたいに降っていた。"),
    ("a11", "……兄の剣を、黙って持ち出した。返せないまま、兄は旅立った。"),
    ("a12", "……庭の花に水をやる、小さな手。毎朝、同じ時間に。"),
    ("a13", "……「さよなら」が言えなかった。言えば、本当になる気がして。"),
    ("a14", "……あの人が笑うと、胸が痛む。わたしの隣では、ないから。"),
    ("a15", "……星を見ながら、名前のない約束をした。ふたりだけの約束。"),
    ("a16", "……塔の窓から、街の灯りを見下ろしていた。だれかが、ずっと見ていた。"),
])


def zone_event(zid, title, comment, steps, conditions):
    return OrderedDict([
        ("_comment", comment),
        ("title", title),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", zid)])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", conditions),
        ("steps", steps),
    ])


def null_line(text, ticks):
    d = sub(text, ticks)
    d["speaker"] = "NULL"
    return d


def floor_json():
    with open(os.path.join(DEFS, "floors", "floor17.json"), encoding="utf-8") as fp:
        return json.load(fp)


def story():
    fl = floor_json()
    noa = fl["garden"]["noa"]
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて17階に入ったとき（本人だけ）。記憶が花として咲く庭園・つぼみの門（Phase 0-A 9章の17階）。台詞は【補完】"),
        ("title", "記憶の庭園"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.chime"), ("volume", 0.8), ("pitch", 1.2)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第4章　忘却された神域"), ("subtitle", "17階　記憶の庭園"), ("ticks", 110)]),
            sub("雲の上に、庭が浮かんでいる。花の香りが、風に乗って届く。", 130),
            sub("花のひとつに手を近づけると、知らない誰かの声が、かすかに聞こえた。", 140),
            sub("咲いているのは、花ではない。……だれかの記憶だ。", 120),
            sub("道の先は、大きなつぼみの門でふさがれている。", 120, False),
        ]),
    ])
    zones = [
        ("landing", "花門の降り口", "花門の降り口（本人だけ。一人一度）。休み処と戻りの円【補完】",
         ["雲の切れ間に浮かぶ、花の庭の入口。花のアーチが、奥へ続いている。",
          "庭のふちの生け垣の向こうは、雲の海。……落ちれば、灯の所まで戻される。"]),
        ("path", "はじめの小径", "はじめの小径（本人だけ。一人一度）。はじめのつぼみの門と水盤【補完】",
         ["小径の先に、固く閉じたつぼみの門がある。門のそばに、小さな水盤。",
          "仲間を助けると、足もとに花がひとつ咲いた。……門が、少しふくらんだ気がする。"]),
        ("hub", "噴水の広場", "噴水の広場（本人だけ。一人一度）。噴水・中継の灯・防衛の台【補完】",
         ["白い石の広場のまん中で、噴水が澄んだ音を立てている。",
          "広場から、西と東と北へ道が分かれている。北の道は、またつぼみの門。"]),
        ("fields", "古い人々の花畑", "古い人々の花畑（本人だけ。一人一度）。古代の人々の記憶の花【補完】",
         ["花壇が、どこまでも並んでいる。花の一本一本から、古い声がこぼれてくる。",
          "笑い声も、泣き声もある。……見たくない記憶も、咲いている。"]),
        ("shed", "庭師の道具小屋", "庭師の道具小屋（本人だけ。一人一度）。庭師のメモ（古代記録）・庭師頭【補完】",
         ["木の小屋のまわりに、鋏や如雨露が、きちんと並べてある。",
          "小屋の机の上に、古い書きつけが一枚。……庭師の字だ。"]),
        ("greenhouse", "蝶の温室", "蝶の温室（本人だけ。一人一度）。記憶喰いの蝶・追跡【補完】",
         ["白い枠のガラスの温室。中は、花と、たくさんの蝶。",
          "蝶が花にとまるたび、花の色が少しずつ薄くなっていく。"]),
        ("inner", "温室の奥", "温室の奥（本人だけ。一人一度）。大翅の記憶喰い（名のある魔物）【補完】",
         ["温室の奥の離れ。大きな影が、ゆっくり翅を開いた。",
          "翅に浮かぶ顔が、こちらを見た気がした。……ひとつではない。"]),
        ("gazebo", "管理者の東屋", "管理者の東屋（本人だけ。一人一度）。NULLの観察記録（古代記録）【補完】",
         ["白い石の東屋。ここからは、庭のすべてが見渡せる。",
          "まん中の台に、古い記録が残されている。……管理者の記録だ。"]),
        ("white", "白い花の野", "白い花の野（本人だけ。一人一度）。ロストの侵食（Phase 0-A 9章の17階「白い花が記憶を消していく」）。中継の灯"
                              "から遠い深い所（撤退か前進か）【補完】",
         ["一面の、白い花。色も、香りも、声もない。",
          "ここの花は、記憶を吸いつくして白くなったらしい。……触れないほうがいい。"]),
        ("thorn", "棘の小道", "棘の小道（本人だけ。一人一度）。棘の残響・古い棘の残響【補完】",
         ["細い道の両わきに、黒ずんだ薔薇が茂っている。棘が、こちらへ伸びてくる。",
          "道の奥で、何かが、ゆっくりと身を起こした。"]),
        ("plaza", "大つぼみの門前", "大つぼみの門前（本人だけ。一人一度）。大つぼみの門と水盤【補完】",
         ["花の生け垣の大きな壁に、大きなつぼみの門。",
          "門は、庭じゅうで咲いた花の数に応えて開くらしい。"]),
        ("hidden", "藤棚の奥の東屋", "藤棚の奥の東屋（本人だけ。一人一度）。生け垣の陰の細い道の先【補完】",
         ["生け垣の陰の細い道を抜けると、紫の花が垂れる、静かな棚に出た。",
          "ここまで来た冒険者が、ほかにもいたらしい。……書きつけが残っている。"]),
        ("arena", "庭守りの円庭", "庭守りの円庭（本人だけ。一人一度）。ボスの前の物語。台詞は【補完】",
         ["円い庭のまわりに、金色の花が6本。まん中に、背の高い人形が立っている。",
          "人形は、大きな鋏を鳴らした。「……咲きすぎた記憶は、庭を荒らします」",
          "「切りそろえましょう。ひとつずつ」"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/garden_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    nx, ny, nz, nyaw = noa
    out["flowerbed"] = OrderedDict([
        ("_comment", "思い出の花壇に入ったとき（本人だけ。一人一度）。塔を登った人たちの記憶の花（1〜16階のボスを初めて倒した日と、倒した人の"
                     "名前。サーバーの記録）の中に、ノアの花だけがない（Phase 0-A 9章の17階「ノアの記憶の花だけがない（「わたしの花は、"
                     "ないね」）」）。なぜないのかは、だれも断定しない（ノアの正体 ✕）。台詞は【補完】"),
        ("title", "思い出の花壇"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "flowerbed")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [FLOWERBED_SEEN])])),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            sub("円い花壇に、金色の花が並んでいる。花の一本一本に、名前が刻まれている。", 130),
            sub("……知っている名前もある。この塔を登った人たちの、記憶の花だ。", 130),
            actor("noa", "amemaru:noa", [nx, ny, nz + 5.0], nyaw),
            OrderedDict([("type", "amemaru:actor_move"), ("id", "noa"),
                         ("to", OrderedDict([("anchor", "floor"), ("offset", [nx, ny, nz])])), ("ticks", 50), ("wait", True)]),
            sub("ノア「みんなの花、きれいだね。ちゃんと、覚えてるんだ」", 120),
            OrderedDict([("type", "amemaru:actor_look"), ("id", "noa"),
                         ("look_at", OrderedDict([("anchor", "floor"), ("offset", [nx, ny + 0.5, nz - 3.0])]))]),
            sub("ノアが、花壇のはしの、何も咲いていない土を見つめた。", 120),
            sub("ノア「……わたしの花は、ないね」", 110),
            sub("その土だけが、何も咲かずに、やわらかい。", 110),
            sub("ノア「ううん、いいの。わたしは、ここにいるから」", 120),
            remove("noa"),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(FLOWERBED_SEEN, "amemaru:story/garden_flowerbed_zone_seen"),
        ]),
    ])
    out["great"] = OrderedDict([
        ("_comment", "大つぼみの門が開いたとき（階にいる人みな。tower/garden/GardenService が物語の場所 great として流す。その日に一度）【補完】"),
        ("title", "大つぼみの門"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "great")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.0), ("pitch", 1.3)]),
            sub("庭じゅうの花が、いっせいに揺れた。……大つぼみの門が、ゆっくりと開いていく。", 130, False),
        ]),
    ])
    out["gardener"] = OrderedDict([
        ("_comment", "庭師の道具小屋で「庭師のメモ」を読んだとき（本人だけ。階の定義の relics の gardener。TempleService.takeRelic が物語フラグと"
                     "記録帳を受けもつ）。記録の文は records/f17_gardener.json のとおり（隠し称号「白い花を摘まなかった人」のヒント）。台詞は【補完】"),
        ("title", "庭師のメモ"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:item.book.page_turn"), ("volume", 1.0), ("pitch", 0.9)]),
            sub("古い書きつけ。丁寧な、庭師の字。", 100),
            sub("「この庭の花は、触れると誰かの記憶を見せる。見たくない記憶もある」", 140),
            sub("「白い花には触れないでおくれ。あれは、まだ咲いている途中の記憶だから」", 140),
            sub("「最後まで触れずに通り抜けた人には、庭がそっと礼を言うだろう」", 130, False),
        ]),
    ])
    steps = [
        OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.8), ("pitch", 0.7)]),
        sub("台の上の記録に、古い文字が浮かび上がった。……管理者の、観察の記録。", 120),
        sub("「管理者NULL：人は、別れのたびに痛む。痛みを減らす方法を学習中」", 140),
        sub("「管理者NULL：全域同期計画に反対。完全な接続は、痛みを分けるのではなく、増やす」", 150),
        OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
        OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 50)]),
        sub("記録の文字が消えたあと、静かな声がした。", 110),
    ]
    for line in NULL_PAST_LINES:
        steps.append(null_line(line, 110 if len(line) >= 20 else 90))
    steps += [
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.deactivate"), ("volume", 0.8), ("pitch", 0.4)]),
        sub("声は、それきり聞こえなくなった。……NULLは、計画に反対していた。", 130),
        OrderedDict([("type", "amemaru:start_quest"), ("quest", WATCH_QUEST)]),
        sub("この記録を、街のエルネストに見せに行こう。", 110, False),
        OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        flags(NULL_PAST, server=True),
    ]
    out["null_watch"] = OrderedDict([
        ("_comment", "管理者の東屋で「NULLの観察記録」を読んだとき（本人だけ。階の定義の relics の null_watch。TempleService.takeRelic が物語フラグと"
                     "記録帳を受けもつ）。NULLの過去（900〜1001年：裏切り・嫉妬・別れ・争いを見続け、痛みの記録を受け取る。1001年：全域同期計画に"
                     "「つながりを強めれば、痛みも増幅する」と反対、研究院は聞き入れなかった。Phase 0-A 9章の17階）。記録の文は records/"
                     "f17_null_watch.json のとおり。読んだあとのNULLの声（本人だけ。過去だけ。目的〈○18日目〉には触れない）。終わると、"
                     "サーバーの物語フラグ ch4/null_past（0-A 11章 null_past）。クエスト null_watch を始める。台詞は【補完】"),
        ("title", "NULLの観察記録"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "17階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。ハナモリの最期の言葉。円庭の北西に、次の階への"
                     "円。物語フラグ ch4/hanamori_down（サーバー全体）。18階のことは、遠い鐘の音だけ。台詞は【補完】"),
        ("title", "庭守りの人形"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "記憶の庭園　踏破"), ("subtitle", "第4章　忘却された神域"), ("ticks", 110)]),
            sub("「……刈りきれませんでした。こんなに、たくさん」", 130),
            sub("人形の手から、鋏が落ちた。帽子の花が、ひとひらずつ散っていく。", 140),
            sub("「咲かせておきましょう。……痛くても、あなたたちの記憶ですから」", 140),
            sub("円庭の北西で、次の階への円が光った。遠くで、鐘の音がした気がする。", 140),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(HANAMORI_DOWN, server=True),
        ]),
    ])
    return out


def dialogues():
    out = OrderedDict()
    out[("ernesto", "null_watch")] = OrderedDict([
        ("_comment", "17日目（day_min 17）に、17階の「NULLの観察記録」を読んだ人（story/f17_null_watch_read）がエルネストと話す。NULLの過去"
                     "（○16〜17日目）。目的には触れない。クエスト null_watch の報告。最後の行は records/f17_null_watch.json の comment と"
                     "同じ。台詞は【補完】"),
        ("npc", "amemaru:ernesto"),
        ("priority", 49),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 17), ("flags_all", [NULL_WATCH_READ]),
                                    ("flags_none", ["amemaru:story/ernesto_null_watch_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "worried"), ("text", "{player}……庭の東屋で、NULLの観察記録を読んだそうじゃな"),
                                ("choices", [choice("NULLの観察記録を見せる", "s2", actions=[{"type": "amemaru:decipher_records"}])])])),
            ("s2", OrderedDict([("text", "裏切り、嫉妬、別れ、争い。……管理者は、それを毎日見ておったのか"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "worried"), ("text", "痛みを減らす方法を、学ぼうとしておった。……ひとり残らずの痛みを"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("text", "そして、全域同期計画に反対した。「痛みを分けるのではなく、増やす」と"), ("next", "s5")])),
            ("s5", OrderedDict([("expression", "worried"), ("text", "NULLは計画に反対しておった……。止められなかったのは、人の方じゃったか"),
                                ("choices", [choice("いっしょに調べよう", "end", actions=[
                                    OrderedDict([("type", "amemaru:report_quest"), ("quest", WATCH_QUEST)]),
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/ernesto_null_watch_seen"])])])])])),
        ])),
    ])
    out[("noa", "garden")] = OrderedDict([
        ("_comment", "17日目、思い出の花壇の場面を見たあとのノア（story/garden_flowerbed_seen）。自分の花がないことを、静かに受けとめる。なぜないの"
                     "かは、ノアにも分からない（正体には触れない ✕）。台詞は【補完】"),
        ("npc", "amemaru:noa"),
        ("priority", 40),
        ("conditions", OrderedDict([("day_min", 17), ("flags_all", [FLOWERBED_SEEN]), ("flags_none", ["amemaru:story/noa_garden_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "{player}。……庭の花壇のこと、気にしてくれてるの？"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "わたしの花がなかったのは、どうしてかな。わたしにも、わからない"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "でもね、みんなの花は、ちゃんと咲いてた。それが、うれしかったの"),
                                ("choices", [choice("ノアの花も、いつか咲く", "s4", actions=[
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/noa_garden_seen"])])]),
                                             choice("ノアは、ここにいる", "s5", actions=[
                                                 OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/noa_garden_seen"])])])])])),
            ("s4", OrderedDict([("text", "……うん。じゃあ、そのときは、いっしょに見てね")])),
            ("s5", OrderedDict([("text", "……うん。{player}が覚えていてくれるなら、それでいいの")])),
        ])),
    ])
    return out


def quests():
    out = OrderedDict()
    out["null_watch"] = OrderedDict([
        ("_comment", "17日目（17階）：管理者の東屋で「NULLの観察記録」を読み、エルネストと話す（記録を読むと始まる。エルネストの会話"
                     " ernesto/null_watch で報告）【補完】"),
        ("name", "NULLの観察記録"),
        ("kind", "story"),
        ("giver", "amemaru:ernesto"),
        ("report", "amemaru:ernesto"),
        ("board", False),
        ("description", "17階の記憶の庭園、思い出の花壇の北西の管理者の東屋で「NULLの観察記録」を読もう。読んだら、街のギルドの資料室にいる"
                        "エルネストと話そう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "record"), ("count", 1), ("floor", FLOOR), ("label", "17階の古代記録を読む")])]),
        ("rewards", OrderedDict([("knots", 1400), ("exp", 2200), ("affinity", OrderedDict([("amemaru:ernesto", 40)])),
                                 ("flags", ["amemaru:story/null_watch_reported"])])),
        ("order", 165),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("shear_shard", ("庭師の鋏のかけら", "common",
                     "庭師人形の剪定鋏から欠け落ちた、薄い刃のかけら。今も、花の茎を切る音がする気がする。17階の装備とアクセサリーの材料になる。")),
    ("moth_scale", ("記憶喰いの鱗粉", "common",
                    "記憶喰いの蝶の翅からこぼれた、白紫の鱗粉。指につくと、知らない誰かの声が、少しだけ聞こえる。17階の装備とアクセサリーの"
                    "材料になる。")),
    ("echo_thorn", ("残響の棘", "common",
                    "棘の残響がほどけたあとに残る、黒ずんだ薔薇の棘。触れると、踏みにじられた花の痛みが、ちくりと伝わる。17階の装備と"
                    "アクセサリーの材料になる。")),
    ("white_petal", ("白い花びら", "common",
                     "白い花から散った、色のない花びら。何の記憶だったのか、もう誰にも分からない。17階の装備とアクセサリーの材料になる。")),
    ("memory_dew", ("記憶の露", "uncommon",
                    "記憶の花の葉に、朝ごとに宿る露。のぞきこむと、小さな景色が映って、すぐに消える。17階の装備とアクセサリーの材料になる。")),
    ("keeper_blossom", ("庭守りの花冠", "rare",
                        "庭守りたちが帽子に挿していた、金色の花を編んだ冠。枯れることがない。17階の名のある魔物とボスが持つ。17階の装備の"
                        "材料になる。")),
])

PRICES = OrderedDict([("amemaru:shear_shard", 85), ("amemaru:moth_scale", 85), ("amemaru:echo_thorn", 80), ("amemaru:white_petal", 70),
                      ("amemaru:memory_dew", 180), ("amemaru:keeper_blossom", 1800)])


# ================================================================ 言葉

HELP_KINDS = OrderedDict([
    ("revive", "仲間を起こした"), ("heal", "仲間を癒やした"), ("support", "仲間を支えた"), ("link", "ふたりで技をつないだ"),
    ("retie", "結び直した"), ("free", "縛めをほどいた"), ("hands", "水盤で手を重ねた"), ("solo", "水盤で祈った"),
])
LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.heaven_wing"] = OrderedDict([
    ("entity.amemaru.garden_doll", "庭師人形"), ("entity.amemaru.memory_moth", "記憶喰いの蝶"), ("entity.amemaru.thorn_echo", "棘の残響"),
    ("entity.amemaru.white_bloom", "白い花"), ("entity.amemaru.hanamori", "庭守りの人形ハナモリ"),
])
LANG_AFTER["item.amemaru.heaven_wing_spawn_egg"] = OrderedDict([
    ("item.amemaru.garden_doll_spawn_egg", "庭師人形のスポーンエッグ"), ("item.amemaru.memory_moth_spawn_egg", "記憶喰いの蝶のスポーンエッグ"),
    ("item.amemaru.thorn_echo_spawn_egg", "棘の残響のスポーンエッグ"), ("item.amemaru.white_bloom_spawn_egg", "白い花のスポーンエッグ"),
    ("item.amemaru.hanamori_spawn_egg", "庭守りの人形ハナモリのスポーンエッグ"),
])
LANG_AFTER["block.amemaru.heaven_gate_panel"] = OrderedDict([
    ("block.amemaru.memory_flower", "記憶の花"), ("block.amemaru.bud_door", "つぼみの門の扉"), ("block.amemaru.garden_basin", "門の水盤"),
    ("block.amemaru.bloom_flower", "助け合いの花"), ("block.amemaru.garden_record", "古い記録の台"), ("block.amemaru.guard_flower", "守りの花"),
])
STATUS = OrderedDict([
    ("status.amemaru.hanamori.watch", "庭守りの人形ハナモリ。守りの花のそばへ跳んだら、花のまわりの円に立とう"),
    ("status.amemaru.hanamori.edge", "鋏が研がれている（刈られた花 %1$s。与えるダメージが上がる）"),
    ("status.amemaru.hanamori.prune", "剪定 ― 花のまわりの円に立つか、構えを崩せ（あと %1$s 秒）"),
    ("status.amemaru.hanamori.stagger", "剪定を崩された！ 攻めどき（あと %1$s 秒）"),
])
LANG_AFTER["boss.amemaru.heaven_wing.freed"] = OrderedDict([
    ("boss.amemaru.intro.hanamori", "第17階層「記憶の庭園」　庭守りの円庭"),
    ("cast.amemaru.hanamori.snip", "刈りこみ（前の扇）"),
    ("cast.amemaru.hanamori.mow", "大刈り（前の広い扇）"),
    ("cast.amemaru.hanamori.hedge", "生け垣（輪の内か外へ）"),
    ("cast.amemaru.hanamori.vine", "蔓の縛め（縫い止め。そばでしゃがめば、ほどける）"),
    ("cast.amemaru.hanamori.throw", "追い鋏（線の外へ。鋏は戻ってくる）"),
    ("cast.amemaru.hanamori.prune", "剪定（守りの花のまわりの円に立て）"),
    ("cast.amemaru.hanamori.twin", "二つ刈り（2本の花を同時に。分かれて守るか、構えを崩せ）"),
    ("cast.amemaru.hanamori.seeds", "白い種まき（白い花が咲く）"),
    ("cast.amemaru.hanamori.storm", "花嵐（離れろ）"),
    ("cast.amemaru.hanamori.final", "最後の剪定（残った花をすべて。構えを崩すか、花ごとに立て）"),
    ("cast.amemaru.hanamori.volley", "花びらの印（全員の足もと）"),
    ("cast.amemaru.hanamori.nova_out", "庭守りの大剪定 ― 離れろ"),
    ("cast.amemaru.hanamori.nova_safe", "陽だまりの円 ― 金の円へ"),
] + list(STATUS.items()) + [
    ("boss.amemaru.hanamori.line.start", "人形が、大きな鋏を鳴らした。「咲きすぎた記憶は、庭を荒らします。……切りそろえましょう」"),
    ("boss.amemaru.hanamori.line.phase2", "「まだ、こんなに」。帽子の花が、いっせいに開いた"),
    ("boss.amemaru.hanamori.line.phase3", "「……白い花が、ふえていく」。帽子の花が、白く枯れはじめた"),
    ("boss.amemaru.hanamori.line.defeat", "「……刈りきれませんでした。こんなに、たくさん」"),
    ("boss.amemaru.hanamori.tip.prune", "剪定：ハナモリが守りの花のそばへ跳び、花のまわりに円の印。だれかが円の中に立てば、花は守られる（円の中の人で分けて"
                                        "受ける）。構えは、強く打つか、よろめかせると止まる"),
    ("boss.amemaru.hanamori.tip.wither", "白い風：だれもいない花は刈られ、花のまわりに強い一撃と、円庭の全員に「忘却」。ハナモリは少し癒え、鋏が研がれる"),
    ("boss.amemaru.hanamori.tip.regrow", "刈られた花のそばで助け合う（癒やす・起こす・技をつなぐ・結び直す・縛めをほどく）と、花はまた咲く"),
    ("boss.amemaru.hanamori.tip.hedge", "生け垣：ハナモリのまわりの輪に棘が伸びる。輪の内がわ（金の円）か、輪の外へ"),
    ("boss.amemaru.hanamori.tip.vine", "蔓の縛め：縫い止められた仲間のそばで、しゃがむと、ほどける（清めでも、時間でも）"),
    ("boss.amemaru.hanamori.tip.throw", "追い鋏：遠くに居つづける人へ、鋏が飛ぶ。行きと帰りの2回。線の外へ"),
    ("boss.amemaru.hanamori.tip.twin", "二つ刈り：2本の花を同時に剪定する。ふた手に分かれて両方を守るか、1本を選ぶか、構えを崩すか"),
    ("boss.amemaru.hanamori.tip.seeds", "白い種まき：白い花が咲く。咲いている間は、剪定の予兆が短い。遠くから散らそう（触れると「忘却」）"),
    ("boss.amemaru.hanamori.tip.final", "最後の剪定：残った花をすべて同時に。構えを崩すか、花ごとにだれかが立つ。刈られた切り株からは、白い吐息"),
    ("boss.amemaru.hanamori.regrown", "%sと%sの助け合いで、守りの花が、また咲いた"),
    ("boss.amemaru.hanamori.freed", "蔓の縛めが、ほどけた"),
    ("boss.amemaru.hanamori.broken", "剪定を止めた！ ハナモリがひざをついた（%s秒の攻めどき）"),
    ("boss.amemaru.hanamori.saved", "%sが、守りの花を守りぬいた"),
    ("boss.amemaru.hanamori.cut", "守りの花が刈られた……白い風が吹く（鋏の研ぎ %s）"),
    ("boss.amemaru.hanamori.barren", "守る花が、もうない……白い風が、円庭を吹き抜ける"),
    ("boss.amemaru.hanamori.seeds", "白い種がまかれた！ 白い花が %s 本"),
    ("boss.amemaru.hanamori.crown", "帽子の花が満開になった！ 刈りこみが二度になる"),
    ("boss.amemaru.hanamori.prune", "剪定！ 守りの花のまわりの円に立て"),
    ("boss.amemaru.hanamori.twin", "二つ刈り！ %s本の花を同時に――分かれて守れ"),
    ("boss.amemaru.hanamori.final", "最後の剪定！ 残った%s本の花を、すべて――"),
])
LANG_AFTER["message.amemaru.wing_soldier.revived"] = OrderedDict(
    [("message.amemaru.garden.help." + k, v) for k, v in HELP_KINDS.items()] + [
        ("message.amemaru.garden.bloom_gate", "%sので、記憶の花が咲いた ―「%s」%s/%s"),
        ("message.amemaru.garden.bloom", "%sので、記憶の花が咲いた（今日の花 %s）"),
        ("message.amemaru.garden.gate_open", "つぼみの門「%s」が開いた（%s）"),
        ("message.amemaru.garden.great_open", "庭じゅうの花が応えた ―「%s」が開いた（今日の花 %s）"),
        ("message.amemaru.garden.basin", "「%s」の水盤。違う人がふたり並んでしゃがむと、花が咲く"),
        ("message.amemaru.garden.basin_solo", "「%s」の水盤。ひとりなら、そばで%s秒しゃがむと、花が咲く"),
        ("message.amemaru.garden.basin_open", "「%s」は、今日はもう開いている"),
        ("message.amemaru.garden.basin_holding", "ふたりで手を重ねている……（%s/%s）"),
        ("message.amemaru.garden.basin_solo_holding", "水盤に祈っている……（%s/%s）"),
        ("message.amemaru.garden.white_field", "花が、白い……記憶が、こぼれていく"),
        ("message.amemaru.garden.white_flower", "白い花に触れた。……何も、残っていない。指先から、何かがこぼれた"),
        ("message.amemaru.garden.empty_soil", "何も咲いていない土。……やわらかい"),
        ("message.amemaru.garden.bud", "まだ、つぼみのまま。……%s階の主を、だれかが倒す日を待っている"),
        ("message.amemaru.garden.memory_one", "%s日目、%sを倒した %s"),
        ("message.amemaru.garden.memory_many", "%s日目、%sを倒した %sたち"),
        ("message.amemaru.garden.speaker_ancient", "記憶の花"),
        ("message.amemaru.garden.speaker_bed", "思い出の花壇"),
        ("message.amemaru.garden.speaker_white", "白い花"),
    ] + [("message.amemaru.garden.ancient." + k, v) for k, v in ANCIENT.items()] + [
        ("message.amemaru.garden_doll.call", "庭師頭が鈴を鳴らした！ 庭師人形が集まってくる"),
        ("message.amemaru.memory_moth.devour", "記憶喰いの蝶が、光の糸を伸ばしてきた！ 蝶を強く打てば止まる"),
        ("message.amemaru.thorn_echo.caged", "棘の檻に閉じこめられた！ 仲間にそばでしゃがんでもらえ"),
        ("message.amemaru.thorn_echo.freed", "%sが、棘の檻をほどいてくれた"),
        ("message.amemaru.white_bloom.touched", "白い花に触れてしまった……技がひとつ、思い出せない"),
    ])
LANG_AFTER["message.amemaru.seal.bridges"] = OrderedDict([
    ("message.amemaru.seal.blooms", "円庭の封印は、まだ閉じている。大つぼみの門を開こう（今日の花 %s/%s）"),
])
LANG_AFTER["hud.amemaru.sky.hint"] = OrderedDict([
    ("hud.amemaru.garden.head", "記憶の花 ― 今日 %s"),
    ("hud.amemaru.garden.great", "%s %s/%s"),
    ("hud.amemaru.garden.great_open", "%s ― 開いた（%s/%s）"),
    ("hud.amemaru.garden.hint", "門のそばで助け合うと、花が咲く"),
    ("hud.amemaru.garden.hint_near", "この門のそば：癒やす・起こす・守る・つなぐ"),
])
LANG_AFTER["commands.amemaru.floor.null_voice"] = OrderedDict([
    ("commands.amemaru.floor.blooms_solved", "%s階のつぼみの門を、すべて開けたことにしました（大つぼみの門も）"),
    ("commands.amemaru.floor.blooms_reset", "記憶の花とつぼみの門を、朝のようすに戻しました"),
    ("commands.amemaru.floor.no_garden", "%s階には、つぼみの門がありません"),
    ("commands.amemaru.floor.no_bud_gate", "つぼみの門「%s」はありません"),
    ("commands.amemaru.floor.bloomed", "「%s」のそばで、記憶の花を %s 咲かせました"),
    ("commands.amemaru.floor.null_past_on", "物語フラグ ch4/null_past を立てました（NULLの観察記録を読んだことに）"),
    ("commands.amemaru.floor.null_past_off", "物語フラグ ch4/null_past を消しました"),
])
LANG_AFTER["commands.amemaru.solo.part.bridges"] = OrderedDict([
    ("commands.amemaru.solo.part.blooms", "大つぼみの門"),
])


def item_lang():
    out = OrderedDict()
    for mid, (name, _r, desc) in MATERIALS.items():
        out["item.amemaru." + mid] = name
        out["item.amemaru." + mid + ".desc"] = desc
    return out


def check_words():
    texts = []

    def walk(x):
        if isinstance(x, dict):
            for k, v in x.items():
                if k != "_comment":
                    walk(v)
        elif isinstance(x, list):
            for v in x:
                walk(v)
        elif isinstance(x, str):
            texts.append(x)
    for d in (story(), {k[1]: v for k, v in dialogues().items()}, quests(), LANG_AFTER, MATERIALS):
        walk(d)
    for data in ENEMIES.values():
        texts.append(data["name"])
        texts.append(data["description"])
    walk(floor_json())
    for t in texts:
        if t.startswith("amemaru:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))
    # NULLの言葉は、です・ます。「！」を使わない
    for t in NULL_PAST_LINES:
        if "！" in t or "!" in t:
            raise SystemExit("NULLの言葉に「！」があります：" + t)
    for ev in story().values():
        for step in ev["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています（%d）：%s" % (len(step["text"]), step["text"]))
            if step.get("speaker") == "NULL" and "！" in step["text"]:
                raise SystemExit("NULLの字幕に「！」があります：" + step["text"])
    for d in dialogues().values():
        for node in d["nodes"].values():
            text = node.get("text", "").replace("{player}", "")
            if len(text) > 60:
                raise SystemExit("吹き出しが60字をこえています（%d）：%s" % (len(text), text))
    for k, t in ANCIENT.items():
        if len(t) > 60:
            raise SystemExit("記憶の花の言葉が60字をこえています（%d）：%s" % (len(t), t))
    # 記憶の花の鍵は、地図の花と同じ
    keys = {f.get("key") for f in floor_json()["garden"]["flowers"] if f["kind"] == "ancient"}
    if not keys <= set(ANCIENT):
        raise SystemExit("地図の記憶の花の鍵が、言葉にありません：%s" % sorted(keys - set(ANCIENT)))


def merge_lang():
    LANG_AFTER["item.amemaru.guild_key.desc"] = item_lang()
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in LANG_AFTER.items():
            items = [(k, v) for k, v in d.items() if k not in entries]
            keys = [k for k, _ in items]
            if anchor not in keys:
                raise SystemExit("言葉の目じるしがない: " + anchor)
            i = keys.index(anchor) + 1
            items = items[:i] + list(entries.items()) + items[i:]
            d = OrderedDict(items)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_item_types():
    path = os.path.join(REPO, "src/main/resources/amemaru/item_types.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    mats = [m for m in d["materials"] if m["id"] not in MATERIALS]
    for mid, (_name, rarity, _desc) in MATERIALS.items():
        mats.append(OrderedDict([("id", mid), ("rarity", rarity)]))
    d["materials"] = mats
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_prices():
    path = os.path.join(DEFS, "market_prices", "default.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    prices = d["prices"]
    for k, v in PRICES.items():
        prices[k] = v
    d["prices"] = OrderedDict(sorted(prices.items()))
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_sounds():
    path = os.path.join(ASSETS, "sounds.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    d["music.boss.hanamori"] = OrderedDict([("sounds", [OrderedDict([("name", "amemaru:music/boss_hanamori"), ("stream", True)])])])
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def item_models():
    for egg in ("garden_doll", "memory_moth", "thorn_echo", "white_bloom", "hanamori"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    for mid in MATERIALS:
        write(os.path.join(ASSETS, "models/item", mid + ".json"), {"parent": "minecraft:item/generated",
                                                                  "textures": {"layer0": "amemaru:item/" + mid}})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor17_garden.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor17_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor17_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor17_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor17", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    for name, data in quests().items():
        write(os.path.join(DEFS, "quests", name + ".json"), data)
    merge_item_types()
    merge_prices()
    merge_sounds()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "quests", len(quests()), "items",
          len(MATERIALS))


if __name__ == "__main__":
    main()
