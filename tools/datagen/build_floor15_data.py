"""15階「召喚装置の中枢」のデータ（敵・落とし物・宝箱・物語・15日目のエルネストの会話とクエスト・素材・言葉）を書き出す
（12月1日。Phase 8 その14。第3章の締め・章ボスのレイド）。

  python3 tools/mapgen/build_floor15.py        # 先に floors/floor15.json を作る
  python3 tools/datagen/build_floor15_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の15階（確定）：光る回路の大空洞に浮かぶ巨大な環状装置（異界観測環）。奥に古代研究施設（異界観測所）。観測所の窓には、
いくつもの光の球が浮かぶ星空。雑魚は断絶の刃（白い刃の人形。仲間をつなぐ線を切る）・無垢の歩哨（白い幾何学の兵）・観測装置の暴走体。
ボスは断絶の執行者（10章。レイド最大18人）。ギミックは、切られた仲間と「結び直す」（tower/nexus/NexusService・combat/CutService）。
古代記録「召喚記録」（4章）と「観測記録」7枚（伏線5。records/f15_*.json。文は変えない）。物語は15日目：召喚の真相が明かされる【確定】。
ロストの侵食：NULLの力が直接及ぶ。縁が白く、無音（白の縁。ロスト状態「静寂」）。

15日目の流れ（0-A 4章「15日目の演出の流れ【提案】」のとおり）：
  1. 3つの結び門を開け（断ち糸の帳をくぐると、仲間とのつながりが断ち切られる。門の結びの台のそばで結び直すと、結び目がともる）、
     名のある魔物2体を倒して、中枢の封印を解く。断絶の執行者を倒す（サーバーの初撃破で、物語フラグ ch3/executor_down）
  2. 観測環の奥に、異界観測所の扉が現れる。扉の石板のくぼみに触れると、エルネストが駆けつけ、40年前から持っていた石板がはまる
     （場面 floor15/tablet。サーバーの物語フラグ ch3/observatory_open で扉が開く）
  3. 観測所の奥の台座で召喚記録を読むと、リンク・コアの声で、召喚記録がサーバー全体に流れる（場面 floor15/summon_record。字幕・
     一行一吹き出し）。画面中央に確定文。続けて、コネリアの大結晶の前のNPCの反応（リリア・ガルド・ドラン・セレナ・エルネスト）と、
     観測所の星空を黙って見上げるノア。この日から、街の人はプレイヤーを「結び手」と呼ぶ（称号「結び手」）
  4. 観測所の壁に、伏線の2行だけ（伏線1・伏線5。説明はしない）。観測記録7枚が、観測所に散っている

明かす順番（Phase 0-A 11章からの決まり）に合わせる（12月1日に確かめた）：
  - 15日目に出してよい：召喚されたこと（○）・呼んだのがリンク・コアであること（○）・選ばれた理由は関係性（○）・NULLが召喚に気づき、
    断絶の執行者を差し向けていたこと（4章【補完】。執行者はNULLの作）。「複数の世界」「なぜ接続できたか」は伏線だけ（△）
  - 明かさない：なぜ現実世界とエルディアが接続できたのか・なぜ「あめまるさん」が選ばれたのかの根本の仕組み・以前からの関係・
    エルディアを作ったのは誰か（4章「明かさないこと」）
  - NULLの過去（優しかった頃・実験への反対）は16〜17日目まで、NULLの目的（最終断絶）は18日目まで出さない。
    「最終断絶」は17日目まで言葉に出さない。ノアを「NULLの心・一部・切り離された」と言わない
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import actor, choice, flags, remove, sub  # noqa: E402

FLOOR = 15
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("最終断絶", "NULLの心", "切り離された", "優しかった", "実験に反対")


def enemy(comment, name, level, desc, stats, exp, skills, behavior, loot, rare, model=None, pity=None, bestiary=True, lost=False,
          raid=False):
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
    if raid:
        d["raid"] = True
    return d


# 中枢の色：白（ロストの白・無垢）と、回路の青緑の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_white", "chance": 0.6}, {"item": "amemaru:crystal_fruit_azure", "chance": 0.3}]
SHARD = [{"item": "amemaru:executor_shard", "chance": 0.6}]

ENEMIES = OrderedDict()
# 12月1日（15階の装備の組）：断絶の刃・無垢の歩哨・白鋏の処刑人形は、NULLの力が切れた糸から作った白の眷属（Phase 0-A 5章）なので、
# ロストの魔物（lost。図鑑で白く光る。15階のボスのレア「断ち鋏の双剣」のロスト狩りが効く）【補完】
ENEMIES["severing_blade"] = enemy(
    "断絶の刃（15階の雑魚。Phase 0-A 9章の15階「断絶の刃（白い刃の人形。仲間をつなぐ線を切る）」。enemy/nexus/SeveringBlade.java）。"
    "刃の薙ぎ（slash。前の扇）。糸断ち（sever：そば sever_range にいる、まだ断ち切られていない2人〈あいだが sever_apart まで〉の"
    "あいだに白い線を引き、予兆のあとで断ち切る。sever_seconds 秒。ひとりならその人だけ）。数値は【補完】",
    "断絶の刃", 61,
    "切れた糸で上から吊られた、白い刃の人形。顔はなく、両腕の先が細い刃になっている。人と人のあいだに見えない線を見つけると、"
    "音もなく近づいて、それを断つ。",
    st(5600, 368, 24, 0.30, 26, 16), 130,
    OrderedDict([
        ("slash", {"power": 1.15, "windup": 0.8, "cooldown": 2.4, "range": 3.2, "angle": 110}),
        ("sever", {"power": 0.0, "windup": 1.2, "cooldown": 16.0, "range": 10.0}),
    ]),
    OrderedDict([("sever_range", 10.0), ("sever_apart", 16.0), ("sever_seconds", 40.0)]),
    "severing_blade", FRUITS + SHARD, lost=True)
ENEMIES["innocent_sentry"] = enemy(
    "無垢の歩哨（15階の雑魚。Phase 0-A 9章の15階「無垢の歩哨（白い幾何学の兵）」。0-A 5章の NULL の力「白の眷属：切れた糸から白い兵を"
    "作る」。enemy/nexus/InnocentSentry.java）。槍の突き（thrust。前の扇）。白の閃き（flash：前の扇の人を少し打ち、ロスト状態「名奪い」"
    "flash_seconds 秒）。隊列：そば formation_range に、ほかの歩哨が2体以上いると、受けるダメージ × formation_taken。数値は【補完】",
    "無垢の歩哨", 61,
    "白い立方体の胴に、八面体の頭。頭の上に、細い白い輪が浮かんでいる。三体で隊を組み、同じ向きに槍を構える。胸のどこにも、名前は"
    "ない。",
    st(7600, 352, 52, 0.20, 24, 14), 135,
    OrderedDict([
        ("thrust", {"power": 1.2, "windup": 0.9, "cooldown": 2.8, "range": 3.4, "angle": 70}),
        ("flash", {"power": 0.6, "windup": 1.0, "cooldown": 12.0, "range": 7.0, "angle": 70}),
    ]),
    OrderedDict([("flash_seconds", 6.0), ("formation_range", 5.0), ("formation_taken", 0.7)]),
    "innocent_sentry", FRUITS, lost=True)
ENEMIES["runaway_observer"] = enemy(
    "観測装置の暴走体（15階の雑魚。Phase 0-A 9章の15階「観測装置の暴走体」。enemy/nexus/RunawayObserver.java）。宙に浮いて光の針を"
    "撃つ（needle）。観測の光（observe：そばの人のうち、まわり alone_range にほかの人がいちばん少ない人 observe_count 人へ光を当て、"
    "予兆のあとでロスト状態「孤立」isolate_seconds 秒と「届かぬ手」unreached_seconds 秒）。数値は【補完】",
    "観測装置の暴走体", 62,
    "異界観測環のまわりで、空の外を見ていた観測の機械。止める者がいなくなっても、ずっと何かを探している。離れて立つ者を、"
    "見つけたがる。",
    st(4600, 360, 22, 0.30, 26, 16), 120,
    OrderedDict([
        ("needle", {"power": 0.95, "windup": 0.8, "cooldown": 2.6, "range": 13.0, "speed": 1.1}),
        ("observe", {"power": 0.5, "windup": 1.4, "cooldown": 16.0, "range": 16.0}),
    ]),
    OrderedDict([("keep_distance", 7), ("hover_height", 3.0), ("alone_range", 6.0), ("observe_count", 1), ("isolate_seconds", 8.0),
                 ("unreached_seconds", 4.0)]),
    "runaway_observer", FRUITS)
ENEMIES["runaway_observer_carrier"] = enemy(
    "星図を抱えた観測装置（15階の追跡のできごと【提案】）。観測装置の暴走体の見た目を借りる。だれも襲わない（attack 0・aggro_range 0・"
    "技なし）。人が気づく距離に入るか傷つくと、観測装置の区画の北東のすみの休み台（巣）へ飛んで逃げる。巣に着く前に倒すと、ごほうび。"
    "数値は【補完】",
    "星図を抱えた観測装置", 61,
    "七つの点を結んだ星図の板を、大事そうに抱えた観測の機械。人の気配を感じると、休み台へ逃げていく。",
    st(3000, 0, 20, 0.36, 18, 0), 70, OrderedDict(),
    OrderedDict([("keep_distance", 4), ("hover_height", 2.0), ("scale", 1.1)]),
    "runaway_observer", [{"item": "amemaru:crystal_fruit_azure", "chance": 3.0}], model="amemaru:runaway_observer", bestiary=False)
ENEMIES["shear_puppet"] = enemy(
    "白鋏の処刑人形（15階の名のある魔物。西の断ち糸の回廊の奥、西の結び門の守り手。断絶の刃の体を借りる）。糸断ちが速く、遠くまで"
    "届く（ボスの「断ち切り」の答え〈ふたりで近づいてしゃがむ〉を先に学ぶ中ボス。改善計画 B-8）。数値は【補完】",
    "白鋏の処刑人形", 64,
    "大きな白い鋏を両腕に縫いつけた、ひときわ大きな人形。吊り糸はすべて断たれているのに、まだ立っている。……誰かの代わりに、"
    "断ちつづけるために。",
    st(50000, 410, 40, 0.30, 30, 18), 950,
    OrderedDict([
        ("slash", {"power": 1.4, "windup": 0.8, "cooldown": 2.2, "range": 4.2, "angle": 120}),
        ("sever", {"power": 0.0, "windup": 1.0, "cooldown": 9.0, "range": 14.0}),
    ]),
    OrderedDict([("sever_range", 14.0), ("sever_apart", 20.0), ("sever_seconds", 50.0), ("scale", 1.8)]),
    "severing_blade", [{"item": "amemaru:executor_shard", "chance": 35.0}, {"item": "amemaru:severed_thread", "chance": 60.0},
                       # 12月1日：15階のレアのお守り「白鋏の糸留め」（5%。tools/datagen/build_floor_accessories.py）
                       {"item": "amemaru:shear_knot_charm", "chance": 5.0},
                       {"item": "amemaru:crystal_fruit_white", "chance": 6.0}], model="amemaru:severing_blade", lost=True)
ENEMIES["prime_observer"] = enemy(
    "主観測機（15階の名のある魔物。東の観測装置の区画の奥、東の結び門の守り手。観測装置の暴走体の体を借りる）。観測の光が二人に"
    "届き、長く続く（離れた人ほど狙われる。仲間のそばで戦う答えを先に学ぶ中ボス）。数値は【補完】",
    "主観測機", 64,
    "観測環の調整をつかさどっていた、大きな観測の機械。レンズの奥で、七つの小さな光が、順にまたたいている。",
    st(46000, 400, 34, 0.28, 30, 18), 920,
    OrderedDict([
        ("needle", {"power": 1.1, "windup": 0.8, "cooldown": 2.2, "range": 15.0, "speed": 1.2}),
        ("observe", {"power": 0.6, "windup": 1.2, "cooldown": 10.0, "range": 20.0}),
    ]),
    OrderedDict([("keep_distance", 8), ("hover_height", 3.5), ("alone_range", 7.0), ("observe_count", 2), ("isolate_seconds", 10.0),
                 ("unreached_seconds", 5.0), ("scale", 2.0)]),
    "runaway_observer", [{"item": "amemaru:executor_shard", "chance": 35.0}, {"item": "amemaru:observer_lens", "chance": 60.0},
                         # 12月1日：15階のレアのお守り「主観測機の瞳」（5%。tools/datagen/build_floor_accessories.py）
                         {"item": "amemaru:prime_lens_charm", "chance": 5.0},
                         {"item": "amemaru:crystal_fruit_azure", "chance": 6.0}], model="amemaru:runaway_observer")


def executor_rare():
    # ボスのレア（Phase 0-A 20章の15階「断ち鋏の双剣（短剣：ロスト状態の敵に大ダメージ）／結び直しの外套（防具：結び直しの時間が
    # 半分）」各3%。出ないと少しずつ出やすくなる）。品の定義は tools/datagen/build_gear_stargazer.py（15階の装備と一緒に。12月1日）。
    # 12月1日：執行者シリーズ（21章。15階のレア。職業ごと。武器4%・防具は各3%。自分の今の戦闘職の品だけ。
    # tools/datagen/build_gear_executor.py）
    import build_gear_executor
    return [{"item": "amemaru:severing_shears", "chance": 3, "rarity": "epic"},
            {"item": "amemaru:retie_mantle", "chance": 3, "rarity": "epic"}] + build_gear_executor.rare_drops() + [
            {"item": "amemaru:executor_shard", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 15, "pity": False}]


ENEMIES["executor"] = enemy(
    "15階の章ボス、断絶の執行者（Phase 0-A 10章・9章の15階。レイド最大18人。enemy/boss/Executor.java）。NULLが作った防衛存在。"
    "12月1日の基準（docs/boss_standard.md）で作った。技：shears（白い刃の連撃。前の扇を二度。angle・second）・sweep（外套の糸の薙ぎ。"
    "まわりの円）・throw（大鋏投げ。遠くの人への線。width）・sever（断ち切り。2人のあいだに白い線を引き、予兆のあとで断ち切る〈seconds 秒。"
    "ひとりならその人〉。2人が近づいてしゃがみ、3秒触れ合うと結び直せる）・nameless（第2段階から。名を奪う：みなにロスト状態「名奪い」"
    "seconds 秒）・cage（第2段階から。孤立の檻：1人を閉じこめ、外から need 人が叩くと開く〈ひとりなら中から solo_hits 回〉。seconds 秒で"
    "中の人に power。固有のギミックをしくじったときの一撃なので、大技 nova より強い）・all_sever（第3段階。全断絶：みなのつながりを seconds 秒断ち切る。近くのだれとでも結び直すと絆〈bond_seconds 秒〉。"
    "絆が参加した人の数 × ratio〈ひとりなら1〉にそろうと、鎧が崩れて break 秒止まり × break_taken 受ける。cooldown 秒ごと）。"
    "数値は【補完】",
    "断絶の執行者", 67,
    "白い仮面の、長身の処刑人。外套は、千年のあいだに切れた無数の糸の束。両手に白い大鋏を下げ、胸に「∅」の紋が刻まれている。"
    "――接続を確認。切断する。",
    st(360000, 372, 38, 0.13, 64, 48), 7500,
    OrderedDict([
        ("shears", {"power": 1.3, "windup": 0.9, "anim_windup": 0.8, "cooldown": 4.0, "range": 6.5, "angle": 120, "second": 0.45}),
        ("sweep", {"power": 1.2, "windup": 1.3, "anim_windup": 1.1, "cooldown": 11.0, "range": 8.0, "first": 4.0}),
        ("throw", {"power": 1.2, "windup": 1.4, "anim_windup": 1.2, "cooldown": 12.0, "range": 30.0, "width": 2.4, "first": 6.0}),
        ("sever", {"power": 0.0, "windup": 1.5, "cooldown": 18.0, "range": 40.0, "seconds": 40.0, "first": 10.0}),
        ("nameless", {"power": 0.0, "windup": 0.0, "cooldown": 45.0, "range": 0.0, "seconds": 20.0}),
        ("cage", {"power": 2.6, "windup": 1.2, "cooldown": 30.0, "range": 40.0, "seconds": 20.0, "need": 3, "solo_hits": 8,
                  "first": 15.0}),
        ("all_sever", {"power": 0.0, "windup": 0.0, "cooldown": 55.0, "range": 0.0, "seconds": 30.0, "bond_seconds": 30.0,
                       "ratio": 0.5, "break": 8.0, "break_taken": 1.6, "first": 4.0}),
    ]),
    OrderedDict([("hp_bars", 5)]),
    "executor", executor_rare(), pity=True, raid=True)
ENEMIES["executor_cage"] = enemy(
    "孤立の檻（15階のボスの第2段階。図鑑には出さない。enemy/boss/ExecutorCage.java）。攻撃はしない（attack 0）。倒れない（HPは減らない）。"
    "落とし物はない。数値は【補完】",
    "孤立の檻", 67,
    "白い糸を編んだ、鳥かごのような檻。中の者を、外のつながりから切り離す。",
    st(9999999, 0, 0, 0.0, 1, 0), 0, OrderedDict(), OrderedDict([("scale", 1.0)]),
    None, None, bestiary=False)

LOOT = {
    "severing_blade": [pool("amemaru:severed_thread", 0.6, 1, 2), pool("amemaru:circuit_stone", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "innocent_sentry": [pool("amemaru:sentry_prism", 0.6), pool("amemaru:severed_thread", 0.2), pool("amemaru:circuit_stone", 0.1)],
    "runaway_observer": [pool("amemaru:observer_lens", 0.6), pool("amemaru:circuit_stone", 0.15), pool("amemaru:echo_fragment", 0.03)],
    "executor": [pool("amemaru:severed_thread", None, 4, 6), pool("amemaru:executor_shard", None, 1, 2),
                 pool("amemaru:circuit_stone", None, 2, 4), pool("amemaru:observer_lens", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2),
                 pool("amemaru:clear_echo", 0.6)],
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


# 15階のアクセサリー（12月1日。tools/datagen/build_floor_accessories.py）。選ぶ宝箱（道具箱）・奥の宝箱に入る（11〜14階と同じ。
# できるまでは、14階のアクセサリーを入れていた）
F15_ACCESSORIES = ["amemaru:stargazer_battle_ring", "amemaru:stargazer_wisdom_ring", "amemaru:prism_necklace",
                   "amemaru:retied_thread_bracelet", "amemaru:orrery_charm", "amemaru:seven_star_clasp"]


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:severed_thread", 14, 1, 3), e("amemaru:sentry_prism", 12, 1, 3), e("amemaru:observer_lens", 12, 1, 3),
                         e("amemaru:circuit_stone", 8, 1, 2), e("amemaru:knot_cord", 10, 1, 2), e("amemaru:polishing_powder", 8, 1, 3),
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
             "entries": [e("amemaru:severed_thread", 18, 2, 4), e("amemaru:sentry_prism", 14, 2, 4), e("amemaru:observer_lens", 14, 2, 4),
                         e("amemaru:circuit_stone", 12, 1, 3), e("amemaru:polishing_powder", 8, 1, 3), e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:executor_shard"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F15_ACCESSORIES],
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
             "entries": [e("amemaru:severed_thread", 20, 3, 5), e("amemaru:sentry_prism", 16, 3, 5), e("amemaru:observer_lens", 14, 2, 4),
                         e("amemaru:circuit_stone", 10, 1, 2), e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F15_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（15日目）

# Phase 0-A 11章の物語フラグの案：executor_down（15階の初撃破）・summon_truth（召喚記録の再生）
EXECUTOR_DOWN = "amemaru:ch3/executor_down"
OBSERVATORY_OPEN = "amemaru:ch3/observatory_open"
SUMMON_TRUTH = "amemaru:ch3/summon_truth"
READ_SUMMONING = "amemaru:story/f15_summoning_read"
ERNESTO_SEEN = "amemaru:story/ernesto_summon_seen"
ERNESTO_TRUTH = "amemaru:ch3/ernesto_summon"
SUMMON_QUEST = "amemaru:summon_record"
# 召喚記録の文面（Phase 0-A 4章「召喚記録の文面案【提案】」。リンク・コアの声。一行が一吹き出し）
SUMMON_LINES = [
    "召喚記録　第一号",
    "接続先を確認。「あめまるさん」と呼ばれる集い。",
    "この者たちは、長い時をかけて言葉を交わしてきた。",
    "ぶつかり、離れ、それでも戻ってきた。",
    "特別な力は、ない。",
    "けれど、つながりは一度も途切れなかった。",
    "……この者たちならば。",
]
# 確定文（Phase 0-A 4章「再生の後、画面中央に確定文を表示します」）
TRUTH_TEXT = ("召喚されたのは、特別な力を持つ英雄だからではない。特別な力を持っていなくても、誰かとつながり続けてきた人々だったから"
              "である。")
# 大結晶の前のNPCの反応（Phase 0-A 4章。ノアは観測所の星空を黙って見上げる）
REACTIONS = [
    ("リリア", "……いつか、帰っちゃうんですか？"),
    ("ガルド", "呼ばれようが迷い込もうが、お前たちは俺の冒険者だ"),
    ("ドラン", "なんだ、そんなことかよ。……ここにいるなら、それでいい"),
    ("セレナ", "つながりが、あなたたちを連れてきてくれたのですね"),
    ("エルネスト", "わしの四十年は、この一頁のためにあった"),
]


def core(text, ticks):
    """リンク・コアの声（大結晶の声と同じ字幕の形）。"""
    d = sub(text, ticks)
    d["style"] = "core"
    return d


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


def floor_json():
    with open(os.path.join(DEFS, "floors", "floor15.json"), encoding="utf-8") as fp:
        return json.load(fp)


def story():
    fl = floor_json()
    obs = fl["nexus"]["observatory"]
    door = obs["door"]["box"]
    recess = obs["recess"]
    # エルネストが駆けつける所：中枢の台（扉の南へ9）から、扉の前（南へ2。白い岩壁のあった所）へ。くぼみは扉のすぐ上なので、
    # 立つ高さは扉の下のはし（床の上）
    ern_from = [recess[0] + 0.5 + 3.0, door[1], recess[2] + 9.5]
    ern_to = [recess[0] + 0.5, door[1], recess[2] + 2.5]
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて15階に入ったとき（本人だけ）。光る回路の大空洞に浮かぶ巨大な環状装置（Phase 0-A 9章の15階）。結び門の手引き。"
                     "台詞は【補完】"),
        ("title", "召喚装置の中枢"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.8), ("pitch", 0.5)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第3章　灼熱の深層"), ("subtitle", "15階　召喚装置の中枢"), ("ticks", 110)]),
            sub("足もとの岩に、青緑の回路が光っている。大空洞の底は見えない。", 130),
            sub("遠く北の空に、巨大な環が浮かんでいる。ゆっくりと、何かを数えるように回っている。", 130),
            sub("道の先々に、白い糸の帳が垂れている。……くぐれば、仲間とのつながりが断ち切られる。", 130),
            sub("断ち切られても、ふたりで近づいてしゃがめば、結び直せる。門の結びの台のそばで、結び直そう。", 130, False),
        ]),
    ])
    zones = [
        ("landing", "降り口", "降り口（本人だけ。一人一度）。休み処と戻りの円【補完】",
         ["降り口の岩棚に、青い魂のたき火が燃えている。ここなら、ひと息つける。",
          "岩棚の下は、果てのない暗がり。ところどころで、回路の光が脈を打っている。"]),
        ("cavern", "回路の大空洞", "回路の大空洞（本人だけ。一人一度）。浮かぶ岩の島と、白い幾何学の兵【補完】",
         ["浮かぶ岩の島を、光る回路の橋がつないでいる。",
          "白い兵が、三体ずつ隊を組んで、橋を見張っている。胸のどこにも、名前はない。"]),
        ("west", "断ち糸の回廊", "断ち糸の回廊（本人だけ。一人一度）。吊られた白い刃の人形と、垂れた切れた糸【補完】",
         ["天井から、無数の白い糸が垂れている。どれも、途中でぷつりと切れている。",
          "切れた糸の先に、白い刃の人形が吊られている。……人と人のあいだの線を、探している。"]),
        ("east", "観測装置の区画", "観測装置の区画（本人だけ。一人一度）。レンズと星図、暴走する観測の機械【補完】",
         ["大きなレンズが、空の外へ向いたまま止まっている。壁一面に、七つの点を結んだ星図。",
          "浮かぶ観測の機械が、まだ動いている。……離れて立つ者を、見つけたがっているようだ。"]),
        ("base", "環の基部", "環の基部（本人だけ。一人一度）。巨大な環を支える柱・中継の灯【補完】",
         ["見上げるほどの柱が、北の空の環へ、太い管を伸ばしている。管の中を、青緑の光が上へ流れていく。",
          "柱の根もとに、中継の灯がある。灯せば、次からここへ来られる。"]),
        ("rim", "白の縁", "白の縁（本人だけ。一人一度）。NULLの力が直接及ぶ所（Phase 0-A 9章の15階「縁が白く、無音」）。中継の灯から遠い"
                        "深い所（改善計画 B-8 の第3章「撤退か前進か」）【補完】",
         ["岩の縁が、白く欠けている。足音が、しない。自分の息の音さえ、聞こえない。",
          "白い空白の向こうに、何かがいる気配がする。……進むか、引き返すか。決めるのは、自分たちだ。"]),
        ("bridge", "中枢への橋", "中枢への橋（本人だけ。一人一度）。北の中枢へ渡る、長い光の橋【補完】",
         ["光の橋が、まっすぐ北へ伸びている。その先の大きな円い台の上に、巨大な環が浮かんでいる。",
          "環の下で、白い外套の影が、こちらを見ている。"]),
        ("hidden", "隠れた岩棚", "隠れた岩棚（本人だけ。一人一度）。白い糸の陰の細い道の先【補完】",
         ["白い糸の陰に、細い岩の道が続いていた。その先の小さな岩棚に、古い書きつけが残っている。",
          "ここまで来た冒険者が、ほかにもいたらしい。……糸を結び直しながら。"]),
        ("observatory", "異界観測所", "異界観測所（本人だけ。一人一度。扉が開いてから入れる）。観測所の窓の星空（Phase 0-A 9章の15階"
                                       "「観測所の窓には、いくつもの光の球が浮かぶ星空」）。壁の伏線は石板（説明はしない）【補完】",
         ["白い磁器の壁に囲まれた、静かな部屋。北の大きな窓の外に、光の球がいくつも浮かんでいる。",
          "ひときわ大きな七つの灯。そのうちのひとつだけが、ほかと違う色で、またたいている。"]),
        ("arena", "異界観測環の下", "中枢（本人だけ。一人一度）。ボスの前の物語。開戦の台詞は「接続を確認。切断する」（確定。ボスが言う）",
         ["円い台の上に、巨大な環が浮かんでいる。環の内がわは、星のない夜空のように暗い。",
          "白い仮面の処刑人が、両手の大鋏をゆっくりと開いた。外套の糸が、風もないのに揺れている。",
          "仮面の奥から、平らな声がした。……来訪者の数を、数えている。"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/nexus_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    # 結び門が開いた（NexusService が、階にいる人みなに流す）
    for gid, name, text in (("first", "第一の結び門", "白い糸の帳が、ほどけるように消えていく。……この先は、環の基部だ。"),
                            ("west", "西の結び門", "門の結び目が、青緑に光った。中枢への橋の、西の錠が外れた。"),
                            ("east", "東の結び門", "門の結び目が、青緑に光った。中枢への橋の、東の錠が外れた。")):
        out["gate_" + gid] = OrderedDict([
            ("_comment", "%sが開いたとき（階にいる人みな。tower/nexus/NexusService が物語の場所 gate_%s として流す。その日に一度）【補完】"
             % (name, gid)),
            ("title", name),
            ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "gate_" + gid)])),
            ("scope", "player"),
            ("once", False),
            ("replayable", True),
            ("steps", [
                OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.0), ("pitch", 0.8)]),
                sub("結び目が、すべてともった。%s" % text, 120, False),
            ]),
        ])
    out["first_kill"] = OrderedDict([
        ("_comment", "15階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。撃破の台詞（0-A 10章）。観測環の奥に、"
                     "異界観測所の扉が現れる（0-A 4章「15日目の演出の流れ」）。物語フラグ ch3/executor_down（0-A 11章の executor_down。"
                     "サーバー全体）。台詞は【補完】"),
        ("title", "断絶の執行者"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "召喚装置の中枢　踏破"), ("subtitle", "第3章　灼熱の深層"), ("ticks", 110)]),
            sub("「……なぜ……切っても……結び直す……」", 130),
            sub("白い外套が、ほどけていく。千年分の切れた糸が、ひとすじずつ、風のない空へ散っていった。", 140),
            sub("仮面が落ち、胸の「∅」の紋が、静かに消えた。", 120),
            sub("そのとき、頭の上の環が、ひときわ明るく光った。……環の奥の岩壁が、白く崩れていく。", 140),
            sub("崩れた壁の向こうに、古い扉が現れた。扉のすぐ上に、石板が一枚入るほどの、くぼみがある。", 140),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(EXECUTOR_DOWN, server=True),
        ]),
    ])
    out["tablet"] = OrderedDict([
        ("_comment", "異界観測所の扉の、石板のくぼみに触れたとき（本人の画面。tower/nexus/NexusService.useRecess が流す。執行者の初撃破の"
                     "あと、扉が開くまで）。エルネストが駆けつけ、40年前から持っていた石板が、くぼみにぴたりとはまる（0-A 4章・8章の"
                     "エルネスト「15日目、彼の石板が観測所の扉の鍵になる【確定】」）。終わると、サーバーの物語フラグ ch3/observatory_open"
                     "で扉が開く。「わしの四十年は……」は、記録を読んだあと。台詞は【補完】"),
        ("title", "石板のくぼみ"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            sub("くぼみに手をかざすと、扉の縁に、細い青緑の光が走った。……けれど、扉は動かない。", 120),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:entity.player.levelup"), ("volume", 0.4), ("pitch", 1.4)]),
            actor("ernesto", "amemaru:ernesto", ern_from, 0.0),
            OrderedDict([("type", "amemaru:camera"), ("look_at", OrderedDict([("anchor", "floor"),
                                                                           ("offset", [ern_from[0], ern_from[1] + 1.4, ern_from[2]])])),
                         ("ticks", 20), ("wait", False)]),
            sub("エルネスト「待っておくれ！　……はぁ、はぁ。年寄りに、この橋は長すぎるわい」", 120),
            OrderedDict([("type", "amemaru:actor_move"), ("id", "ernesto"),
                         ("to", OrderedDict([("anchor", "floor"), ("offset", ern_to)])), ("ticks", 50), ("wait", True)]),
            OrderedDict([("type", "amemaru:actor_look"), ("id", "ernesto"),
                         ("look_at", OrderedDict([("anchor", "floor"), ("offset", [recess[0] + 0.5, recess[1] + 0.5, recess[2] + 0.5])]))]),
            sub("エルネスト「このくぼみ……形が、同じじゃ。わしが四十年、肌身離さず持っておった、この石板と」", 130),
            sub("エルネストが、ふところから古い石板を取り出した。塔の根もとで見つけた、あの一枚だ。", 120),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.end_portal_frame.fill"), ("volume", 1.0), ("pitch", 0.8)]),
            sub("石板が、くぼみに、ぴたりとはまった。", 110),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.2), ("pitch", 0.6)]),
            sub("扉の文字がひとつずつ灯り、重い音を立てて、扉が開いていく。", 120),
            sub("エルネスト「……入ろう。わしも、読みたい。この奥に、何が書かれておるのかを」", 120),
            remove("ernesto"),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(OBSERVATORY_OPEN, server=True),
        ]),
    ])
    steps = [
        OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 1.0), ("pitch", 0.7)]),
        sub("台座の石板が、白く光りはじめた。……遠く、コネリアの大結晶と同じ光だ。", 120),
        OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
        OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 50)]),
    ]
    for line in SUMMON_LINES:
        steps.append(core(line, 110 if len(line) < 20 else 130))
    steps += [
        OrderedDict([("type", "amemaru:wait"), ("ticks", 30)]),
        # 確定文は一文。画面の幅に収まるよう、読点の所で二つに分けて、続けて出す（文は変えない）
        OrderedDict([("type", "amemaru:title"), ("title", ""), ("subtitle", TRUTH_TEXT[:TRUTH_TEXT.index("。") + 1]), ("ticks", 130)]),
        OrderedDict([("type", "amemaru:wait"), ("ticks", 130)]),
        OrderedDict([("type", "amemaru:title"), ("title", ""), ("subtitle", TRUTH_TEXT[TRUTH_TEXT.index("。") + 1:]), ("ticks", 170)]),
        OrderedDict([("type", "amemaru:wait"), ("ticks", 170)]),
        sub("――同じころ、コネリアの大結晶の前。", 110),
    ]
    for who, text in REACTIONS:
        steps.append(sub("%s「%s」" % (who, text), 120))
    steps += [
        sub("観測所の窓の前で、ノアが、何も言わずに星空を見上げている。", 130),
        sub("この日から、街の人は、あなたたちを「結び手」と呼ぶ。", 120, False),
        OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        OrderedDict([("type", "amemaru:start_quest"), ("quest", SUMMON_QUEST)]),
        flags(SUMMON_TRUTH, server=True),
        flags(READ_SUMMONING),
    ]
    out["summon_record"] = OrderedDict([
        ("_comment", "異界観測所の奥の台座で「召喚記録」を読んだとき（階の定義の relics の summoning。TempleService.takeRelic が記録帳を"
                     "受けもち、tower/nexus/NexusService.onRelicTaken が、サーバーにいるほかの人の画面にも流す。0-A 4章「リンク・コアの声で、"
                     "字幕をつけてサーバー全体に流します。一行が一吹き出しです」）。召喚記録の文面（0-A 4章の案）・画面中央の確定文・"
                     "大結晶の前のNPCの反応・星空を見上げるノア（0-A 4章「15日目の演出の流れ」）。物語フラグ ch3/summon_truth（0-A 11章の"
                     "summon_truth。サーバー全体）。見届けた人に称号「結び手」（NexusService.onSceneFinished。見逃した人は、記憶の再生で）。"
                     "クエスト summon_record を始める"),
        ("title", "召喚記録"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])
    return out


# ================================================================ 15日目：エルネスト（会話）

def dialogues():
    out = OrderedDict()
    out[("ernesto", "summon_truth")] = OrderedDict([
        ("_comment", "15日目（day_min 15）に、召喚記録を見届けた人（story/f15_summoning_read）がエルネストと話す。召喚の真相（○15日目：召喚"
                     "されたこと・呼んだのがリンク・コアであること・選ばれた理由は関係性）。石板の話（0-A 8章のエルネスト「15日目『わしの四十年"
                     "は、この一頁のためにあった』」）。なぜ接続できたのかは、分からないまま（△）。NULLの過去・目的は言わない。"
                     "クエスト summon_record の報告。物語フラグ ch3/ernesto_summon。台詞は【補完】"),
        ("npc", "amemaru:ernesto"),
        ("priority", 48),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 15), ("flags_all", [READ_SUMMONING]), ("flags_none", [ERNESTO_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "happy"), ("text", "{player}か！　……座ってくれ。今日は、話したいことが山ほどあるんじゃ"),
                                ("choices", [
                                    choice("召喚記録を、一緒に見た", "s2", actions=[{"type": "amemaru:decipher_records"}]),
                                ])])),
            ("s2", OrderedDict([("expression", "happy"),
                                ("text", "あの石板はのう、わしがこの街に来た年に、塔の根もとで拾ったものじゃ。読めぬ文字の、最初の一頁だけ"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("expression", "happy"),
                                ("text", "学院を追われ、笑われ、それでも手放せなんだ。……四十年じゃ。四十年、この一頁の続きを探しておった"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("expression", "happy"),
                                ("text", "そして、続きは、お前さんたちのことじゃった。リンク・コアが、お前さんたちを呼んだのじゃな"),
                                ("next", "s5")])),
            ("s5", OrderedDict([("text", "強い者でも、選ばれた勇者でもない。途切れずに、つながりつづけてきた者たちを。……実に、実に興味深い！"),
                                ("choices", [
                                    choice("どうして、わたしたちの世界とつながったの？", "a1"),
                                    choice("エルネストさんの四十年は、無駄じゃなかった", "s6"),
                                ])])),
            ("a1", OrderedDict([("expression", "worried"),
                                ("text", "……そればかりは、記録にも書いておらなんだ。観測環は、こちらの呼びかけだけでは開かぬ、とだけ"),
                                ("next", "s6")])),
            ("s6", OrderedDict([("expression", "happy"), ("text", "わしの四十年は、この一頁のためにあった。……そう思えることが、うれしいのじゃよ"),
                                ("next", "s7")])),
            ("s7", OrderedDict([("text", "さて、結び手どの。石板の最後の一行は、まだ読めんのじゃ。読めたら、いちばんに知らせるからのう")])),
        ])),
        ("end_actions", [
            OrderedDict([("type", "amemaru:report_quest"), ("quest", SUMMON_QUEST)]),
            OrderedDict([("type", "amemaru:set_flags"), ("add", [ERNESTO_SEEN, ERNESTO_TRUTH])]),
        ]),
    ])
    return out


# ================================================================ クエスト

def quests():
    out = OrderedDict()
    out["summon_record"] = OrderedDict([
        ("_comment", "15日目（15階）：異界観測所の奥の台座で「召喚記録」を読み、エルネストと話す（記録を読むと始まる。エルネストの会話"
                     " ernesto/summon_truth で報告）【補完】"),
        ("name", "召喚記録"),
        ("kind", "story"),
        ("giver", "amemaru:ernesto"),
        ("report", "amemaru:ernesto"),
        ("board", False),
        ("description", "15階の召喚装置の中枢で、断絶の執行者を倒し、観測環の奥の異界観測所で「召喚記録」を読もう。読んだら、街のギルドの"
                        "資料室にいるエルネストと話そう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "record"), ("count", 1), ("floor", FLOOR),
                                     ("label", "15階の古代記録を読む")])]),
        ("rewards", OrderedDict([("knots", 1300), ("exp", 2000), ("affinity", OrderedDict([("amemaru:ernesto", 40)])),
                                 ("flags", ["amemaru:story/summon_record_reported"])])),
        ("order", 162),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("severed_thread", ("断たれた糸", "common",
                        "断絶の刃の吊り糸と、執行者の外套からほどけた、白い糸。どれも、まん中でぷつりと切れている。15階の装備と"
                        "アクセサリーの材料になる。")),
    ("sentry_prism", ("無垢の多面体", "common",
                      "無垢の歩哨の頭から落ちた、白い八面体。どの面にも、何も映らない。15階の装備とアクセサリーの材料になる。")),
    ("observer_lens", ("観測レンズ", "common",
                       "観測装置の暴走体のレンズ。のぞきこむと、遠くの灯が、ひとつだけまたたく。15階の装備とアクセサリーの材料になる。")),
    ("circuit_stone", ("回路石", "uncommon",
                       "大空洞の岩に走る、青緑に光る回路のかけら。指でなぞると、かすかな脈が伝わってくる。15階の装備とアクセサリーの"
                       "材料になる。")),
    ("executor_shard", ("執行者の鋏のかけら", "rare",
                        "白い大鋏の刃のかけら。どんな糸も断つはずの刃に、細い糸が一本、からみついている。15階の名のある魔物とボスが"
                        "持つ。15階の装備の材料になる。")),
])

PRICES = OrderedDict([("amemaru:severed_thread", 75), ("amemaru:sentry_prism", 75), ("amemaru:observer_lens", 70),
                      ("amemaru:circuit_stone", 160), ("amemaru:executor_shard", 1600)])


# ================================================================ 言葉

STATUS = OrderedDict([
    ("status.amemaru.executor.watch", "執行者が、来訪者のつながりを数えている。白い線で断ち切られたら、ふたりで近づいてしゃがみ、結び直そう"),
    ("status.amemaru.executor.caged", "孤立の檻 ― 閉じこめられた仲間の檻を、外からみんなで叩こう"),
    ("status.amemaru.executor.broken", "鎧が崩れた！ 攻めどき（あと %1$s 秒）"),
])
for have in range(10):
    for need in range(1, 10):
        if have <= need:
            STATUS["status.amemaru.executor.all_sever_%d_%d" % (have, need)] = (
                "全断絶 ― 絆 %d/%d。近くのだれとでも、ふたりでしゃがんで結び直そう（あと %%1$s 秒）" % (have, need))

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.chorus_part"] = OrderedDict([
    ("entity.amemaru.severing_blade", "断絶の刃"), ("entity.amemaru.innocent_sentry", "無垢の歩哨"),
    ("entity.amemaru.runaway_observer", "観測装置の暴走体"), ("entity.amemaru.executor", "断絶の執行者"),
    ("entity.amemaru.executor_cage", "孤立の檻"),
])
LANG_AFTER["item.amemaru.chorus_spawn_egg"] = OrderedDict([
    ("item.amemaru.severing_blade_spawn_egg", "断絶の刃のスポーンエッグ"), ("item.amemaru.innocent_sentry_spawn_egg", "無垢の歩哨のスポーンエッグ"),
    ("item.amemaru.runaway_observer_spawn_egg", "観測装置の暴走体のスポーンエッグ"),
    ("item.amemaru.executor_spawn_egg", "断絶の執行者のスポーンエッグ"),
])
LANG_AFTER["block.amemaru.lacuna_vent"] = OrderedDict([
    ("block.amemaru.knot_pedestal", "結びの台"), ("block.amemaru.tablet_recess", "石板のくぼみ"),
    ("block.amemaru.summon_pedestal", "召喚記録の台座"), ("block.amemaru.observation_plate", "観測記録の板"),
])
LANG_AFTER["effect.amemaru.lost_disorder"] = OrderedDict([
    ("effect.amemaru.lost_unreached", "届かぬ手"), ("effect.amemaru.lost_isolation", "孤立"), ("effect.amemaru.lost_nameless", "名奪い"),
    ("effect.amemaru.cut", "断ち切り"), ("effect.amemaru.pair_bond", "絆"),
])
LANG_AFTER["message.amemaru.lost.lost_disorder"] = OrderedDict([
    ("message.amemaru.lost.lost_unreached", "ロスト状態「届かぬ手」：どの回復も届かない"),
    ("message.amemaru.lost.lost_isolation", "ロスト状態「孤立」：仲間の回復と強化が届かず、そばにだれもいないと多く受ける"),
    ("message.amemaru.lost.lost_nameless", "ロスト状態「名奪い」：仲間の名前と姿が、白い影になった（武器の形と声で見分けよう）"),
    ("message.amemaru.cut.pair", "%sとのつながりが、断ち切られた！ ふたりで近づいてしゃがみ、3秒触れ合えば結び直せる"),
    ("message.amemaru.cut.alone", "つながりが、断ち切られた！ しゃがみ続けて（6秒）、自分の糸を結び直そう"),
    ("message.amemaru.cut.any", "全断絶――すべてのつながりが切れた！ 近くのだれとでも、ふたりでしゃがんで結び直そう"),
    ("message.amemaru.cut.hint", "断ち切られている間は、パーティから一時的に外れる（仲間の欄から消え、回復と強化が届かない）。"
                                 "相手とふたりで近づいてしゃがみ、3秒触れ合う「結び直し」で戻る"),
    ("message.amemaru.cut.retying", "%sと結び直している……%s%%"),
    ("message.amemaru.cut.retying_alone", "自分の糸を、結び直している……%s%%"),
    ("message.amemaru.cut.retied", "%sと、結び直した！"),
    ("message.amemaru.cut.retied_alone", "糸を、結び直した！"),
    ("message.amemaru.cut.faded", "断ち切りが、ほどけた"),
])
LANG_AFTER["boss.amemaru.chorus.synced"] = OrderedDict([
    ("boss.amemaru.intro.executor", "第15階層「召喚装置の中枢」　異界観測環の下"),
    ("cast.amemaru.executor.shears", "白い刃の連撃（前の扇を二度）"),
    ("cast.amemaru.executor.sweep", "外套の糸の薙ぎ（まわりの円）"),
    ("cast.amemaru.executor.throw", "大鋏投げ（線の外へ）"),
    ("cast.amemaru.executor.sever", "断ち切り（線で結ばれた二人が、断ち切られる）"),
    ("cast.amemaru.executor.nameless", "名を奪う（名前と姿が白い影に）"),
    ("cast.amemaru.executor.cage", "孤立の檻（外から、みんなで叩け）"),
    ("cast.amemaru.executor.all_sever", "全断絶（近くのだれとでも、結び直せ）"),
    ("cast.amemaru.executor.broken", "鎧が崩れた"),
    ("cast.amemaru.executor.volley", "断ち糸の印（全員の足もと）"),
    ("cast.amemaru.executor.nova_out", "断ち糸の嵐 ― 離れろ"),
    ("cast.amemaru.executor.nova_safe", "結び目の光 ― 金の円へ"),
] + list(STATUS.items()) + [
    ("boss.amemaru.executor.line.start", "白い仮面の処刑人が、大鋏を開いた。「接続を確認。切断する」"),
    ("boss.amemaru.executor.line.phase2", "「名は不要。個は不要」。白い光が、中枢じゅうの人の顔を、塗りつぶしていく"),
    ("boss.amemaru.executor.line.phase3", "「つながりのない来訪者は、ただの迷い人だ」。外套の糸が、いっせいに逆立った"),
    ("boss.amemaru.executor.line.broken", "結び直された絆が、白い鎧を内から押し割った……！"),
    ("boss.amemaru.executor.line.defeat", "「……なぜ……切っても……結び直す……」"),
    ("boss.amemaru.executor.tip.sever", "断ち切り：二人のあいだに白い線が引かれると、断ち切られる。断ち切られた二人はパーティから一時的に外れる"
                                       "（回復と強化が届かない）。二人で近づいてしゃがみ、3秒触れ合えば結び直せる"),
    ("boss.amemaru.executor.tip.nameless", "名を奪う：仲間の名前と姿が、白い影になる。武器の形と、声かけで見分けよう。仲間のそばでしゃがむ"
                                          "結び直しでも、ほどける"),
    ("boss.amemaru.executor.tip.cage", "孤立の檻：閉じこめられた仲間の檻を、外から違う人が何人か叩くと開く。中の人は、仲間の回復と強化が届かない"),
    ("boss.amemaru.executor.tip.all_sever", "全断絶：みなのつながりが切れる。近くのだれとでも、ふたりでしゃがんで結び直すと、新しい絆ができる。"
                                           "絆がそろうと、鎧が崩れる"),
    ("boss.amemaru.executor.severed", "%sと%sが、断ち切られた！ ふたりで近づいて、しゃがんで結び直せ"),
    ("boss.amemaru.executor.severed_alone", "%sが、断ち切られた！ しゃがみ続けて、糸を結び直せ"),
    ("boss.amemaru.executor.nameless", "名前と姿が、白い影になった……！ 武器の形と、声で見分けよう"),
    ("boss.amemaru.executor.caged", "%sが、孤立の檻に閉じこめられた！ 外から%s人で叩け"),
    ("boss.amemaru.executor.cage_inside", "檻は、中からは開かない。外から仲間に叩いてもらおう"),
    ("boss.amemaru.executor.cage_hits", "檻を叩いた（%s/%s）"),
    ("boss.amemaru.executor.cage_hitters", "檻を叩いた人（%s/%s）"),
    ("boss.amemaru.executor.cage_open", "孤立の檻が開いた！"),
    ("boss.amemaru.executor.cage_crush", "孤立の檻が閉じきった……！ %sに、重い一撃"),
    ("boss.amemaru.executor.all_sever", "全断絶！ 近くのだれとでも、ふたりでしゃがんで結び直せ（絆 %s で鎧が崩れる）"),
    ("boss.amemaru.executor.all_sever_end", "全断絶が、ほどけた"),
    ("boss.amemaru.executor.bond", "新しい絆が結ばれた！（%s/%s）"),
])
LANG_AFTER["message.amemaru.alarm_drone.alarm"] = OrderedDict([
    ("message.amemaru.nexus.veil", "「%s」の前の、断ち糸の帳をくぐった。……仲間とのつながりが、断ち切られた"),
    ("message.amemaru.nexus.knot", "「%s」の結び目が、ひとつともった（%s/%s）"),
    ("message.amemaru.nexus.same_pair", "このふたりの結び目は、もう「%s」にともっている。ほかの人と結び直そう"),
    ("message.amemaru.nexus.open", "「%s」の結び目が、すべてともった。門が開く！"),
    ("message.amemaru.nexus.rim", "白い縁だ……音が、消えていく"),
    ("message.amemaru.nexus.pedestal", "「%s」の結びの台（結び目 %s/%s）。帳で断ち切られたふたりが、このそばで結び直すと、結び目がともる"),
    ("message.amemaru.nexus.pedestal_cut", "「%s」の結びの台（結び目 %s/%s）。断ち切られた相手と、このそばでしゃがんで結び直そう"),
    ("message.amemaru.nexus.pedestal_open", "「%s」は、もう開いている"),
    ("message.amemaru.nexus.recess_sealed", "石板が一枚入るほどの、くぼみがある。……扉は、固く閉ざされている"),
    ("message.amemaru.nexus.recess_open", "くぼみには、エルネストの石板がはまっている。扉は開いている"),
    ("message.amemaru.relic.locked.summoning", "台座の石板は、扉の奥。……扉が開くまで、読めない"),
] + [("message.amemaru.relic.locked.observation_%d" % i, "観測記録の板は、観測所の扉の奥にある") for i in range(1, 8)])
LANG_AFTER["message.amemaru.seal.bulkhead"] = OrderedDict([
    ("message.amemaru.seal.knots", "中枢の封印は、まだ閉じている。結び門をすべて開けよう（%s/%s）"),
])
LANG_AFTER["hud.amemaru.lab.hold"] = OrderedDict([
    ("hud.amemaru.nexus.head", "結び門"),
    ("hud.amemaru.nexus.head_open", "結び門 ― すべて開いた"),
    ("hud.amemaru.nexus.open", "中枢への道が開いた"),
    ("hud.amemaru.nexus.hint", "帳で断ち切られたら、台のそばで結び直そう"),
    ("hud.amemaru.nexus.cut", "断ち切られている ― 相手とふたりでしゃがもう"),
])
LANG_AFTER["commands.amemaru.floor.console_armed"] = OrderedDict([
    ("commands.amemaru.floor.knots_solved", "%s階の結び門を、開けたことにしました"),
    ("commands.amemaru.floor.knots_reset", "結び門を、朝のようすに戻しました（門も閉じ、断ち切りもすべてほどけます）"),
    ("commands.amemaru.floor.no_knots", "%s階には、その結び門がありません"),
    ("commands.amemaru.floor.knot_tied", "結び門「%s」の結び目を、ひとつともしたことにしました"),
])
LANG_AFTER["commands.amemaru.solo.part.bulkhead"] = OrderedDict([
    ("commands.amemaru.solo.part.knots", "結び門"),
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
            for v in x.values():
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
                raise SystemExit("13章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))
        # 吹き出しと字幕は60字まで（{player} は数えない）
    for ev in story().values():
        for step in ev["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています（%d）：%s" % (len(step["text"]), step["text"]))
    for d in dialogues().values():
        for node in d["nodes"].values():
            text = node.get("text", "").replace("{player}", "")
            if len(text) > 60:
                raise SystemExit("吹き出しが60字をこえています（%d）：%s" % (len(text), text))


def merge_lang():
    LANG_AFTER["item.amemaru.chorus_core_shard.desc"] = item_lang()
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


def item_models():
    for egg in ("severing_blade", "innocent_sentry", "runaway_observer", "executor"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor15_nexus.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor15_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor15_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor15_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor15", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    for name, data in quests().items():
        write(os.path.join(DEFS, "quests", name + ".json"), data)
    merge_item_types()
    merge_prices()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "quests", len(quests()), "items",
          len(MATERIALS))


if __name__ == "__main__":
    main()
