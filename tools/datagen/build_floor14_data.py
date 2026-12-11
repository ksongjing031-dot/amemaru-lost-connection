"""14階「封印された実験区画」のデータ（敵・落とし物・宝箱・物語・14日目のエルネストの会話とクエスト・素材・言葉）を書き出す
（12月1日。Phase 8 その13）。

  python3 tools/mapgen/build_floor14.py        # 先に floors/floor14.json を作る
  python3 tools/datagen/build_floor14_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の14階（確定）：封鎖された実験棟。無数の椅子が円形に並ぶ「同期実験場」。警報灯と非常隔壁。「異界観測所」への通路は封鎖
されて、見えるだけ。雑魚は隔離兵器（壁を作ってパーティを分断する）・同期体ユニゾン（3体がまったく同じ動きをし、ダメージも共有する）・
警報ドローン（鳴ると敵が増える）・欠落の塊（触れるとロスト状態）。ボスは同期体の集合コーラス（実験の参加者の残響が融合した巨体。
分裂した体がHPを共有し、均等に削らないと回復する。「わたしたちは、ひとつ。……くるしい」）。ギミックは4か所の封印を、制限時間内に
ほぼ同時に解除する（tower/lab/BulkheadService）。古代記録「同期実験・最終日の記録」（records/f14_last_day.json。文は変えない）。
物語は14日目：大断絶の真相が分かる。ロストの侵食：ロストの発生地点。パーティHUDが乱れる状態（ロスト状態「乱れ」）が頻発する。

14日目の流れ【補完】：
  1. 4つの封印を解いて第一隔壁を開け、制御室の記録の端末で「同期実験・最終日の記録」を読む（階の定義の relics の last_day。
     本人の物語フラグ ch3/severance_truth〈0-A 11章の物語フラグの案〉と、クエスト「最終日の記録」）
  2. 街のエルネストに話す（会話 ernesto/severance_truth）：大断絶の原因が全域同期の実験だったと分かり、青ざめる（0-A 8章の
     エルネスト「13〜14日目 大断絶の真相に青ざめる」。「わしの四十年は……」は15日目）
  ※ ドランと武器職人のプレイヤーの「剣の仕上げ」（12章「14日目 武器職人のプレイヤーと二人打ちで剣を完成」）は、次の組で作る

明かす順番（Phase 0-A 11章からの決まり）に合わせる（12月1日に確かめた）：
  - 14日目に出してよい：大断絶の原因（全域同期の実験。○14日目）・実験の瞬間、全員が全員の痛みを感じ、回路が悲鳴で満ちたこと・
    NULLがその悲鳴をすべて受け止めたこと（0-A 3章の年表の「14階」の行）
  - NULLの過去（優しかった頃・実験への反対）は、16〜17日目まで出さない。NULLの目的（最終断絶）は18日目まで出さない
  - 14日目までは「召喚」「呼ばれた」「選ばれた」、17日目までは「最終断絶」を言葉に出さない（「呼」の字も使わない）。
    ノアを「NULLの心・一部・切り離された」と言わない
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

FLOOR = 14
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("召喚", "呼", "選ばれた", "最終断絶", "NULLの心", "切り離された")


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


# 実験区画の色：蒼（魔力）と白（ロストの白）の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_azure", "chance": 0.6}, {"item": "amemaru:crystal_fruit_white", "chance": 0.3}]
SHARD = [{"item": "amemaru:chorus_core_shard", "chance": 0.8}]

ENEMIES = OrderedDict()
ENEMIES["isolator"] = enemy(
    "隔離兵器（14階の雑魚。Phase 0-A 9章の14階「隔離兵器（壁を作ってパーティを分断する）」。enemy/lab/Isolator.java）。腕の薙ぎ"
    "（swipe。前の扇）。隔離の壁（wall：そば wall_range に人が2人以上いて、いちばん近い2人が wall_apart より近いと、2人のまん中に"
    "長さ wall_length・高さ wall_height の白い壁を wall_seconds 秒。人のいる所・空気でない所には立てない。兵器が倒れると消える）。"
    "孤立：そば ally_range に仲間のいない人には × isolated_taken。数値は【補完】",
    "隔離兵器", 57,
    "実験区画の隔離の機械。四つ脚の白い台の上に、壁を出す発生器の塔が立っている。人と人のあいだに白い壁を立て、離れた者から"
    "先に狙う。……実験の日、ここで誰と誰が引き離されたのだろう。",
    st(6200, 360, 50, 0.20, 24, 14), 120,
    OrderedDict([
        ("swipe", {"power": 1.2, "windup": 0.9, "cooldown": 2.6, "range": 3.0, "angle": 110}),
        ("wall", {"power": 0.0, "windup": 1.5, "cooldown": 14.0, "range": 14.0}),
    ]),
    OrderedDict([("wall_range", 14.0), ("wall_apart", 14.0), ("wall_length", 9.0), ("wall_height", 4.0), ("wall_seconds", 8.0),
                 ("ally_range", 5.0), ("isolated_taken", 1.25)]),
    "isolator", FRUITS + SHARD)
ENEMIES["isolator_cast"] = enemy(
    "警報で駆けつけた隔離兵器（図鑑には出さない。警報ドローンの警報・4つの封印の警報で出る。AlarmDrone.CAST）。落とし物はない。"
    "数値は【補完】",
    "応援の隔離兵器", 57,
    "警報を聞いて駆けつけた隔離兵器。塗りが新しく、壁の発生器はまだ温まっていない。",
    st(3600, 340, 40, 0.22, 24, 16), 40,
    OrderedDict([
        ("swipe", {"power": 1.0, "windup": 0.9, "cooldown": 2.8, "range": 2.8, "angle": 110}),
        ("wall", {"power": 0.0, "windup": 1.8, "cooldown": 18.0, "range": 14.0}),
    ]),
    OrderedDict([("wall_range", 12.0), ("wall_apart", 12.0), ("wall_length", 7.0), ("wall_height", 4.0), ("wall_seconds", 6.0),
                 ("ally_range", 5.0), ("isolated_taken", 1.15)]),
    None, None, model="amemaru:isolator", bestiary=False)
ENEMIES["unison"] = enemy(
    "同期体ユニゾン（14階の雑魚。Phase 0-A 9章の14階「同期体ユニゾン（3体がまったく同じ動きをし、ダメージも共有する）」。"
    "enemy/lab/Unison.java）。湧く所の群れ（3体）で1つの隊。頭の体が動き、ほかの体は隊の並びのまま、同じ向き・同じ時に掌打"
    "（palm。前の扇）。どれかの体が受けたダメージは、ほかの体も同じだけ受ける（範囲の技は、当たった体の数だけ効く）。HPと経験は"
    "1体ぶん（3体で隊）。数値は【補完】",
    "同期体ユニゾン", 57,
    "実験で同期された被験者の残響。白い同期服に、頭の上の青い輪。三人一組で、まったく同じ動きをする。ひとりが傷つけば、三人が"
    "傷つく。……三人は、最後まで同じ顔をしていた。",
    st(4200, 330, 30, 0.28, 24, 14), 52,
    OrderedDict([("palm", {"power": 1.1, "windup": 0.9, "cooldown": 2.4, "range": 2.6, "angle": 100})]),
    OrderedDict([("squad", 3)]),
    "unison", FRUITS)
ENEMIES["synced_duet"] = enemy(
    "同期体の二重唱デュエット（14階の名のある魔物。北西の同期訓練棟の西の訓練室の守り手）。ユニゾンの体を借りる。相方の体を自分で"
    "出す（pair_spawn。2体の隊。HPはひとつ）。均等に削らないと回復する：even_window 秒ごとに体ごとの受けた量をくらべ、少ない体が"
    "even_ratio に届かなければ、その体が歌いはじめる（sing_seconds 秒のうちに最大HPの sing_break だけ削れば止まる。止めなければ"
    " even_heal 回復）。ボスの「分裂」の答えを先に学ぶ中ボス（改善計画 B-8・道中の基準の中ボス）。数値は【補完】",
    "同期体の二重唱デュエット", 60,
    "訓練室の奥で、二人の同期体が、ひとつの歌を歌いつづけている。片方だけを傷つけると、もう片方が歌い、傷をふさいでしまう。"
    "二人の胸の札には、同じ日付が刻まれている。",
    st(30000, 372, 40, 0.26, 28, 16), 450,
    OrderedDict([("palm", {"power": 1.3, "windup": 0.9, "cooldown": 2.2, "range": 3.2, "angle": 110})]),
    OrderedDict([("squad", 2), ("pair_spawn", 1), ("even_window", 6.0), ("even_ratio", 0.35), ("even_heal", 0.06), ("even_min", 0.015),
                 ("sing_seconds", 3.0), ("sing_break", 0.02), ("scale", 1.5)]),
    "unison", [{"item": "amemaru:chorus_core_shard", "chance": 35.0}, {"item": "amemaru:sync_thread", "chance": 60.0},
               # 12月1日：14階のレアのお守り「同じ日付の名札」（5%。tools/datagen/build_floor_accessories.py）
               {"item": "amemaru:same_date_tag", "chance": 5.0},
               {"item": "amemaru:crystal_fruit_azure", "chance": 6.0}], model="amemaru:unison")
ENEMIES["alarm_drone"] = enemy(
    "警報ドローン（14階の雑魚。Phase 0-A 9章の14階「警報ドローン（鳴ると敵が増える）」。enemy/lab/AlarmDrone.java）。宙に浮いて光の針"
    "を撃つ（needle）。見張り：前 watch_angle 度・watch_range の中の人を spot_seconds 秒見続けると、警報（alarm の cooldown 秒に1度）。"
    "警報の区画（階の定義の route.alarms）の中なら区画の出る所から、外ならドローンのそばに応援の隔離兵器が call_count 体。数値は【補完】",
    "警報ドローン", 56,
    "実験区画を見回る、小さな機械。四つの羽根が回り、下を照らす探照灯の上で、赤い警報灯が回っている。見つかれば、警報が鳴る。",
    st(2400, 330, 18, 0.32, 26, 16), 96,
    OrderedDict([
        ("needle", {"power": 0.9, "windup": 0.8, "cooldown": 2.6, "range": 13.0, "speed": 1.1}),
        ("alarm", {"power": 0.0, "windup": 0.0, "cooldown": 30.0, "range": 14.0}),
    ]),
    OrderedDict([("keep_distance", 7), ("hover_height", 3.0), ("watch_range", 14.0), ("watch_angle", 70.0), ("spot_seconds", 1.5),
                 ("call_count", 2)]),
    "alarm_drone", FRUITS)
ENEMIES["alarm_drone_carrier"] = enemy(
    "レンズを抱えた警報ドローン（14階の追跡のできごと【提案】）。警報ドローンの見た目を借りる。だれも襲わない（attack 0・aggro_range 0・"
    "技なし）。人が気づく距離に入るか傷つくと、動力棟の北西の充電台（巣）へ飛んで逃げる。巣に着く前に倒すと、ごほうび。数値は【補完】",
    "レンズを抱えた警報ドローン", 56,
    "割れていない警報灯のレンズを抱えた警報ドローン。人の気配を感じると、充電台へ逃げていく。",
    st(2600, 0, 18, 0.36, 18, 0), 60, OrderedDict(),
    OrderedDict([("keep_distance", 4), ("hover_height", 2.0), ("scale", 1.1)]),
    "alarm_drone", [{"item": "amemaru:crystal_fruit_azure", "chance": 3.0}], model="amemaru:alarm_drone", bestiary=False)
ENEMIES["lacuna_mass"] = enemy(
    "欠落の塊（14階の雑魚。Phase 0-A 9章の14階「欠落の塊（触れるとロスト状態）」。enemy/lab/LacunaMass.java）。ゆっくり近づき、"
    "触れた人（contact）を1秒ごとに少し打ち（touch）、ロスト状態「乱れ」disorder_seconds 秒（sever_chance で「断線」sever_seconds 秒も）。"
    "数値は【補完】",
    "欠落の塊", 56,
    "ロストの発生地点から湧く、白い空白のかたまり。輪郭だけが、かすかに揺れている。触れると、仲間の並びが乱れて見える。",
    st(4800, 300, 28, 0.20, 22, 12), 100,
    OrderedDict([("touch", {"power": 0.55, "windup": 0.0, "cooldown": 1.0, "range": 1.4})]),
    OrderedDict([("contact", 1.3), ("disorder_seconds", 8.0), ("sever_chance", 0.3), ("sever_seconds", 4.0)]),
    "lacuna_mass", FRUITS, lost=True)
ENEMIES["lacuna_mother"] = enemy(
    "欠落の母塊（14階の名のある魔物。北東の欠落の溜まりの強敵の道の奥の守り手。改善計画 B-8 の第3章「強敵の道の奥に隠しボス」）。"
    "小さな塊を産む（birth。count 体。そばの塊が birth_cap 体まで）。白い脈動（pulse。まわりの円。当たるとロスト状態「乱れ」）。"
    "倒すと、溜まりの塊が散る（階の定義の route.scatter）。数値は【補完】",
    "欠落の母塊", 60,
    "ロストの発生地点のまん中に居座る、大きな白い空白。脈打つたびに、小さな塊が生まれ落ちる。近くにいるだけで、仲間の顔が"
    "思い出せなくなる。",
    st(42000, 360, 36, 0.18, 30, 18), 880,
    OrderedDict([
        ("touch", {"power": 0.7, "windup": 0.0, "cooldown": 1.0, "range": 2.2}),
        ("birth", {"power": 0.0, "windup": 0.8, "cooldown": 16.0, "range": 12.0, "count": 2}),
        ("pulse", {"power": 1.3, "windup": 1.6, "cooldown": 12.0, "range": 7.0}),
    ]),
    OrderedDict([("contact", 1.8), ("disorder_seconds", 10.0), ("sever_chance", 0.4), ("sever_seconds", 5.0), ("birth_cap", 6),
                 ("scale", 2.2)]),
    "lacuna_mass", [{"item": "amemaru:chorus_core_shard", "chance": 40.0}, {"item": "amemaru:lacuna_dust", "chance": 60.0},
                    # 12月1日：14階のレアのお守り「欠落の芯」（5%。tools/datagen/build_floor_accessories.py）
                    {"item": "amemaru:lacuna_core_charm", "chance": 5.0},
                    {"item": "amemaru:crystal_fruit_white", "chance": 6.0}], model="amemaru:lacuna_mass", lost=True)


def chorus_rare():
    # ボスのレア「同期の弓」（Phase 0-A 20章の14階のボスのレア「同期の弓（弓：同じ敵を狙う味方がいると攻撃+）」3%。出ないと
    # 少しずつ出やすくなる）。品の定義は tools/datagen/build_gear_halo.py（14階の装備と一緒に。12月1日）
    return [{"item": "amemaru:sync_bow", "chance": 3, "rarity": "epic"},
            {"item": "amemaru:chorus_core_shard", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 15, "pity": False}]


ENEMIES["chorus"] = enemy(
    "14階のボス、同期体の集合コーラス（Phase 0-A 9章の14階「同期体の集合コーラス。実験の参加者の残響が融合した巨体。分裂した体がHPを"
    "共有し、均等に削らないと回復する。『わたしたちは、ひとつ。……くるしい』」。enemy/boss/Chorus.java）。12月1日の基準"
    "（docs/boss_standard.md）で作った。技：hands（手の群れ。前の扇。angle）・lines（斉唱の線。人の方へ count 本の線の印。width）・"
    "wail（嘆きの輪。まわりの円。押し返す push）・thread（同期の糸。2人を seconds 秒結ぶ。片方への一撃をもう片方も × share 受ける。"
    "break_range より離れて break_seconds 秒か、回復役のほどく技で切れる）・split（第2段階。分裂：parts 体〈ひとりなら solo_parts〉に"
    "分かれ、半径 range の輪に散る。HPはひとつ。window 秒ごとに体ごとの受けた量をくらべ、少ない体が ratio に届かなければ歌いはじめ、"
    "sing 秒のうちに最大HPの break を削れば止まる。止めなければ heal 回復。seconds 秒で合わさり、cooldown 秒でまた分かれる）・"
    "rite（第3段階。全員同期の儀：seconds 秒〈ひとりなら1.6倍〉のうちに、実験場の4つの封印盤が同時に構えになれば〈構えは hold 秒。"
    "2人なら hold_2・3人なら hold_3・ひとりなら solo_hold〉stop 秒止まり × stop_taken 受ける。間に合わなければ全員同期：みんなに power・"
    "ロスト状態「乱れ」disorder 秒・sync_seconds 秒の痛みの共有〈× sync_share〉。cooldown 秒ごと）。数値は【補完】",
    "同期体の集合コーラス", 63,
    "同期実験場の椅子の輪のまん中に、白い人影がいくつも溶けあった巨体が立っている。顔のない頭が輪になって並び、ひとつの声で歌う。"
    "「わたしたちは、ひとつ。……くるしい」",
    st(228000, 336, 34, 0.12, 64, 48), 5000,
    OrderedDict([
        ("hands", {"power": 1.25, "windup": 1.0, "anim_windup": 0.9, "cooldown": 3.6, "range": 6.5, "angle": 110}),
        ("lines", {"power": 1.3, "windup": 1.6, "anim_windup": 1.2, "cooldown": 13.0, "range": 34.0, "count": 3, "width": 3.2,
                   "first": 8.0}),
        ("wail", {"power": 1.3, "windup": 1.4, "anim_windup": 1.2, "cooldown": 12.0, "range": 8.0, "push": 1.0, "first": 5.0}),
        ("thread", {"power": 0.0, "windup": 0.0, "cooldown": 24.0, "range": 40.0, "seconds": 8.0, "share": 0.6, "break_range": 16.0,
                    "break_seconds": 2.0, "first": 12.0}),
        ("split", {"power": 0.0, "windup": 0.0, "cooldown": 25.0, "range": 22.0, "seconds": 50.0, "parts": 3, "solo_parts": 2,
                   "window": 6.0, "ratio": 0.5, "min": 0.01, "sing": 2.5, "break": 0.012, "heal": 0.05}),
        ("rite", {"power": 2.4, "windup": 0.0, "cooldown": 50.0, "range": 0.0, "seconds": 30.0, "hold": 6.0, "hold_2": 14.0,
                  "hold_3": 9.0, "solo_hold": 25.0, "stop": 10.0, "stop_taken": 1.6, "sync_seconds": 6.0, "sync_share": 0.3,
                  "disorder": 10.0}),
    ]),
    OrderedDict([("hp_bars", 5)]),
    "chorus", chorus_rare(), pity=True)
ENEMIES["chorus_part"] = enemy(
    "コーラスの分かれた体（14階のボスの第2段階。図鑑には出さない。enemy/boss/ChorusPart.java）。HPはボスとひとつ（受けたダメージは"
    "ボスのHPから引く）。その場から動かず、嘆きの輪（wail。まわりの円）と手の群れ（hands。前の扇）。落とし物はない。数値は【補完】",
    "コーラスの分かれた体", 63,
    "同期体の集合から分かれた体。動かずに、輪の上で歌いつづけている。傷は、ひとつの体に返っていく。",
    st(9999999, 336, 34, 0.0, 40, 40), 0,
    OrderedDict([
        ("wail", {"power": 1.0, "windup": 1.4, "cooldown": 11.0, "range": 7.0}),
        ("hands", {"power": 1.0, "windup": 1.0, "cooldown": 4.2, "range": 5.5, "angle": 110}),
    ]),
    OrderedDict([("scale", 1.0)]),
    None, None, model="amemaru:chorus", bestiary=False)

LOOT = {
    "isolator": [pool("amemaru:bulkhead_plate", 0.6), pool("amemaru:subject_tag", 0.3), pool("amemaru:sync_coil", 0.1)],
    "unison": [pool("amemaru:sync_thread", 0.5), pool("amemaru:subject_tag", 0.2), pool("amemaru:echo_fragment", 0.03)],
    "alarm_drone": [pool("amemaru:alarm_lens", 0.6), pool("amemaru:sync_coil", 0.15), pool("amemaru:subject_tag", 0.2)],
    "lacuna_mass": [pool("amemaru:lacuna_dust", 0.6, 1, 2), pool("amemaru:subject_tag", 0.2), pool("amemaru:echo_fragment", 0.05)],
    "chorus": [pool("amemaru:subject_tag", None, 4, 6), pool("amemaru:chorus_core_shard", None, 1, 2),
               pool("amemaru:sync_coil", None, 2, 4), pool("amemaru:alarm_lens", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2),
               pool("amemaru:clear_echo", 0.5)],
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


# 14階のアクセサリー（12月1日。tools/datagen/build_floor_accessories.py）。選ぶ宝箱（道具箱）・奥の宝箱に入る（11〜13階と同じ。
# できるまでは、13階のアクセサリーを入れていた）
F14_ACCESSORIES = ["amemaru:halo_battle_ring", "amemaru:halo_wisdom_ring", "amemaru:subject_tag_necklace",
                   "amemaru:sync_thread_bracelet", "amemaru:alarm_lamp_charm", "amemaru:seal_dial_clasp"]


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:subject_tag", 14, 1, 3), e("amemaru:bulkhead_plate", 12, 1, 3), e("amemaru:sync_thread", 12, 1, 3),
                         e("amemaru:alarm_lens", 12, 1, 3), e("amemaru:lacuna_dust", 10, 1, 3), e("amemaru:sync_coil", 6, 1, 2),
                         e("amemaru:knot_cord", 9, 1, 2), e("amemaru:polishing_powder", 8, 1, 3), e("minecraft:bread", 6, 1, 3),
                         e("amemaru:echo_fragment", 5)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.15}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_azure", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 2},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_violet", "weight": 1}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.15}]},
        ],
    }


def deep_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
             "entries": [e("amemaru:subject_tag", 18, 2, 4), e("amemaru:bulkhead_plate", 14, 2, 4), e("amemaru:alarm_lens", 14, 2, 4),
                         e("amemaru:sync_coil", 12, 1, 3), e("amemaru:polishing_powder", 8, 1, 3), e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:chorus_core_shard"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F14_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.5}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.35}]},
        ],
    }


def choice_medicine():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:healing_potion_medium", 20, 1, 2), e("amemaru:antidote", 12, 2, 3), e("amemaru:mana_water_medium", 18, 1, 2),
                         e("amemaru:herb_tea", 12, 1, 2), e("amemaru:knot_cord", 12, 1, 2), e("amemaru:healing_potion_small", 8, 1, 2)]},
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
             "entries": [e("amemaru:subject_tag", 20, 3, 5), e("amemaru:bulkhead_plate", 16, 3, 5), e("amemaru:alarm_lens", 14, 2, 4),
                         e("amemaru:sync_coil", 10, 1, 2), e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F14_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（14日目）

# Phase 0-A 11章の「物語フラグの案」の severance_truth（14階の最終日の記録を読む）
READ_LAST_DAY = "amemaru:ch3/severance_truth"
ERNESTO_SEEN = "amemaru:story/ernesto_severance_seen"
ERNESTO_TRUTH = "amemaru:ch3/ernesto_truth"
LAB_QUEST = "amemaru:lab_record"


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


def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて14階に入ったとき（本人だけ）。封鎖された実験棟。警報灯と非常隔壁（Phase 0-A 9章の14階）。4つの封印の手引き。"
                     "台詞は【補完】"),
        ("title", "封印された実験区画"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:event.raid.horn"), ("volume", 0.4), ("pitch", 1.4)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第3章　灼熱の深層"), ("subtitle", "14階　封印された実験区画"), ("ticks", 110)]),
            sub("白い壁の廊下に、赤い警報灯が回りつづけている。音は、もう何年も鳴りやんでいないようだ。", 130),
            sub("あちこちの非常隔壁が、半ば閉じたまま止まっている。奥の第一隔壁は、四つの棟の封印で固く閉ざされていた。", 130),
            sub("封印の環の四つの角に、封印盤がある。四つを、ほぼ同時に構えよう。……手分けが要りそうだ。", 130, False),
        ]),
    ])
    zones = [
        ("decon", "除染の間", "除染の間（本人だけ。一人一度）。散水の管と、白く欠けた床【補完】",
         ["天井から、散水の管が下がっている。床の縞の向こうで、白い粒が静かに噴き上がっていた。",
          "白く欠けた所に長くいると、仲間の並びが乱れる。……名前を読んで、確かめよう。"]),
        ("corridor", "中央の大廊下", "中央の大廊下（本人だけ。一人一度）。半ば閉じた非常隔壁と警報ドローン【補完】",
         ["大廊下を、鉄の隔壁が三枚、半ばまでふさいでいる。下の低い口と、両わきの点検口だけが開いている。",
          "隔壁の上で、赤い灯を回すドローンが見張っている。見つかれば、警報が鳴る。"]),
        ("ducts", "点検路", "点検路（本人だけ。一人一度）。大廊下の西と東の、細く暗い管の道（分かれ道）【補完】",
         ["天井の低い、細い点検路。警報ドローンの目は届かないが、白い塊が、管のすき間を這っている。"]),
        ("hub", "中央の制御広間", "中央の制御広間（本人だけ。一人一度）。封印の環の内がわ。光らない制御台と監視の窓【補完】",
         ["大きな制御台が、黒い画面を並べたまま止まっている。北の窓には、四つの棟の暗い画面。",
          "この広間を、四角い廊下がぐるりと囲んでいる。四つの角の封印盤が、第一隔壁の錠だ。"]),
        ("power", "動力棟", "動力棟（本人だけ。一人一度）。変圧器と回路の管・動力炉（防衛のできごと）【補完】",
         ["低くうなる変圧器が並んでいる。回路の管の中を、青い光がゆっくり流れていく。",
          "まん中の動力炉の光が、ところどころ白く欠けている。……塊が、炉の光を食べているのだろうか。"]),
        ("ward", "被験者棟", "被験者棟（本人だけ。一人一度）。番号の札の寝台・被験者の控室（休み処）【補完】",
         ["同じ形の寝台が、どこまでも並んでいる。頭の上の札には、名前の代わりに番号だけ。",
          "控室に、青い魂のたき火が燃えている。ここなら、ひと息つける。"]),
        ("training", "同期訓練棟", "同期訓練棟（本人だけ。一人一度）。同じ形の訓練室が3つ・同期体の群れ【補完】",
         ["同じ形の訓練室が、三つ並んでいる。白い円のまわりで、白い人影が、三人ずつ同じ動きをくり返している。",
          "奥の部屋から、二つの声が重なる歌が聞こえる。"]),
        ("observe", "観測準備棟", "観測準備棟（本人だけ。一人一度）。レンズの台と星図・警報の区画【補完】",
         ["レンズの台と、星図の壁。……観測環の調整は、ここで行われていたらしい。",
          "天井の近くを、警報ドローンが何機も回っている。見つかれば、隔離兵器が駆けつける。"]),
        ("observatory", "異界観測所への通路", "「異界観測所」への通路（本人だけ。一人一度。0-A 4章の前触れ「14日目『異界観測所』へ続く通路が"
                                            "封鎖されているのが見える」）。名前と封鎖だけ。何を観測していたのかは言わない【補完】",
         ["通路の先が、厚いガラスと鉄格子でふさがれている。札には「異界観測所」とだけ。",
          "ガラスの向こうは暗く、遠くに、光の球のようなものがいくつも浮かんでいる。……今は、先へ進めない。"]),
        ("cells", "隔離区画", "隔離区画（本人だけ。一人一度）。独房の並びと隔離兵器・隠し部屋【補完】",
         ["鉄格子の独房が、二列に並んでいる。寝台がひとつずつ。誰も、いない。",
          "西の壁が、白く崩れかけている。……その奥に、すき間が見える。"]),
        ("pool", "欠落の溜まり", "欠落の溜まり（本人だけ。一人一度）。ロストの発生地点（0-A のロストの侵食）。中継の灯から遠い深い所"
                               "（改善計画 B-8 の第3章「撤退か前進か」）【補完】",
         ["部屋じゅうが白い。床のあちこちから、白い粒が噴き上がっている。……ここが、ロストの湧く所なのか。",
          "ここは、中継の灯から遠い。進むか、引き返すか。……決めるのは、自分たちだ。"]),
        ("front", "第一隔壁の前", "第一隔壁の前（本人だけ。一人一度）。第一隔壁と四つの錠・休み処【補完】",
         ["巨大な鉄の隔壁が、行く手をふさいでいる。上に、四つの錠が並んでいる。",
          "隔壁の向こうから、低い歌のような音が聞こえる。……たくさんの声が、ひとつに重なっている。"]),
        ("control", "制御室", "制御室（本人だけ。一人一度）。並んだ制御台と、記録の端末【補完】",
         ["制御台が、何列も並んでいる。どの椅子も、北の窓の方を向いたまま。",
          "窓の正面に、記録の端末がひとつ。画面の端で、白い光が、かすかにまたたいている。"]),
        ("arena", "同期実験場", "同期実験場（本人だけ。一人一度）。ボスの前の物語。「わたしたちは、ひとつ。……くるしい」（確定）",
         ["円い大広間を、椅子の輪が段になって囲んでいる。数えきれないほどの椅子が、すべて、まん中を向いている。",
          "まん中で、白い人影がいくつも溶けあった巨体が、ゆっくり顔を上げた。",
          "「わたしたちは、ひとつ。……くるしい」"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/lab_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    # 封印盤の部屋（どれか1つに初めて入ったとき。4つで同じ印）
    seal_flag = "amemaru:story/lab_seal_room_seen"
    for cid, where in (("power", "動力棟"), ("ward", "被験者棟"), ("training", "訓練棟"), ("observe", "観測棟")):
        out["seal_" + cid] = zone_event(
            "seal_" + cid, "封印盤", "封印の環の角の、封印盤の部屋（本人だけ。4つのどれかに初めて入ったとき一度）【補完】",
            [sub("台の上に、封印盤がある。札には「%sの封印盤」。手をかざすと、構えになるらしい。" % where, 120),
             sub("構えは、少しの間しか続かない。ほかの角の仲間と、右上の欄で秒を合わせよう。", 120, False), flags(seal_flag)],
            OrderedDict([("flags_none", [seal_flag])]))
    # 封印が解けた（BulkheadService が、階にいる人みなに流す）
    out["bulkhead_open"] = OrderedDict([
        ("_comment", "4つの封印が解け、第一隔壁が開いたとき（階にいる人みな。tower/lab/BulkheadService が物語の場所 bulkhead_open として"
                     "流す。その日に一度）【補完】"),
        ("title", "第一隔壁"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "bulkhead_open")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.piston.extend"), ("volume", 1.0), ("pitch", 0.5)]),
            sub("四つの錠が、緑に光った。区画じゅうの警報灯が、ひとつ、またひとつと消えていく。", 120),
            sub("第一隔壁が開いた。奥は、制御室。……その先から、たくさんの声が重なった歌が聞こえる。", 120, False),
        ]),
    ])
    # 古代記録「同期実験・最終日の記録」（制御室の記録の端末。relics の last_day。TempleService.takeRelic が本人のフラグ
    # ch3/severance_truth を立て、記録帳に残し、この場面を流す）
    out["last_day"] = OrderedDict([
        ("_comment", "制御室の記録の端末で「同期実験・最終日の記録」を読んだとき（本人だけ。階の定義の relics の last_day。"
                     "TempleService.takeRelic が物語フラグ ch3/severance_truth〈0-A 11章の物語フラグの案〉と記録帳を受けもつ）。"
                     "大断絶の原因が全域同期の実験だったと分かる（○14日目）。0-A 3章の年表「実験の瞬間、全員が全員の痛みを感じ、回路が悲鳴で"
                     "満ちる。NULLはその悲鳴をすべて受け止めた」。NULLの過去・目的には触れない。クエスト lab_record を始める。台詞は【補完】"),
        ("title", "同期実験・最終日の記録"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.8), ("pitch", 0.6)]),
            sub("端末の画面に、白い光で文字が浮かび上がった。古い暦の日付。全域同期の実験の、最終日。", 130),
            sub("「同期実験、最終日。回路が、悲鳴で満ちた」", 130),
            sub("全員の心が、ひとつにつながった瞬間。……全員が、全員の痛みを、同時に感じた。", 140),
            sub("その日付は、大断絶の年と同じだった。", 120),
            sub("「NULLの記録：つながりは、痛みを増幅する」。……悲鳴をすべて受け止めたのは、管理者NULLだった。", 150),
            OrderedDict([("type", "amemaru:start_quest"), ("quest", LAB_QUEST)]),
            sub("この記録を、街のエルネストに見せに行こう。", 110, False),
        ]),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "14階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。実験の参加者の残響が、ひとりひとりに"
                     "ほどけていく。物語フラグ ch3/chorus_down（サーバー全体）。台詞は【補完】"),
        ("title", "同期体の集合コーラス"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "black"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "black"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "封印された実験区画　踏破"), ("subtitle", "第3章　灼熱の深層"), ("ticks", 110)]),
            sub("ひとつだった歌が、ほどけていく。白い巨体から、人影がひとり、またひとりと離れていった。", 130),
            sub("離れた人影は、それぞれ違う顔で、椅子の輪の方へ歩いていく。……ひとりひとりの、顔だった。", 140),
            sub("最後に、小さな声が重なった。「……ありがとう。もう、いたくない」", 140),
            sub("同期実験場の北で、次の階への円が、青く光りはじめた。", 110),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags("amemaru:ch3/chorus_down", server=True),
        ]),
    ])
    return out


# ================================================================ 14日目：エルネスト（会話）

def dialogues():
    out = OrderedDict()
    out[("ernesto", "severance_truth")] = OrderedDict([
        ("_comment", "14日目（day_min 14）に、14階の「同期実験・最終日の記録」を読んだ人（ch3/severance_truth）がエルネストと話す。"
                     "大断絶の原因が全域同期の実験だったことが分かり、青ざめる（0-A 8章のエルネスト「13〜14日目 大断絶の真相に青ざめる」。"
                     "0-A 11章の表「大断絶の原因（全域同期実験）△13日目→○14日目」）。NULLは悲鳴を受け止めたことだけ（0-A 3章の年表の14階の行）。"
                     "NULLの過去（優しかった頃・実験への反対）と目的は言わない。「わしの四十年は……」は15日目。クエスト lab_record の報告。"
                     "物語フラグ ch3/ernesto_truth。台詞は【補完】"),
        ("npc", "amemaru:ernesto"),
        ("priority", 47),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 14), ("flags_all", [READ_LAST_DAY]), ("flags_none", [ERNESTO_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "worried"), ("text", "{player}か。……昨日から、ろくに眠れておらんのじゃ。あの計画書の日付が、"
                                                                     "頭から離れんでのう"),
                                ("choices", [
                                    choice("14階で、実験の最終日の記録を見つけた", "s2", actions=[{"type": "amemaru:decipher_records"}]),
                                ])])),
            ("s2", OrderedDict([("expression", "worried"), ("text", "最終日の……。見せてくれ。……古い暦の日付じゃ。これは——"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("expression", "worried"), ("text", "大断絶の年と、同じ日付じゃ。……仮説などでは、なかった"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("expression", "worried"),
                                ("text", "「回路が、悲鳴で満ちた」。全員の心をひとつにつないだ瞬間、全員が、全員の痛みを、同時に感じたのじゃ"),
                                ("next", "s5")])),
            ("s5", OrderedDict([("expression", "worried"),
                                ("text", "それで、回路が焼き切れた。記憶は届かなくなり、魔力はめぐらなくなり、文明は崩れた。……それが、大断絶じゃ"),
                                ("choices", [
                                    choice("NULLの記録もあった", "s6"),
                                    choice("みんな、つながりたかっただけなのに", "a1"),
                                ])])),
            ("a1", OrderedDict([("expression", "worried"),
                                ("text", "……そうじゃ。誤解も孤独もない世界を、本気で夢見ておった。善意の計画ほど、止めにくいものはない"),
                                ("next", "s6")])),
            ("s6", OrderedDict([("expression", "worried"),
                                ("text", "「つながりは、痛みを増幅する」。……NULLは、その悲鳴を、すべて受け止めたのじゃな。ひとりで"),
                                ("next", "s7")])),
            ("s7", OrderedDict([("expression", "worried"),
                                ("text", "わしは、古代の者たちの夢に、ずっと胸を躍らせてきた。じゃが、その夢の行き着いた先が、これか……"),
                                ("next", "s8")])),
            ("s8", OrderedDict([("expression", "worried"),
                                ("text", "……すまん、{player}。年寄りの顔色など、気にせんでくれ。わしは、まだ読む。読まねばならん"),
                                ("next", "s9")])),
            ("s9", OrderedDict([("text", "この記録は、資料室で大事に預かる。次の階の記録も、持ってきてくれんか。……頼んだぞ")])),
        ])),
        ("end_actions", [
            OrderedDict([("type", "amemaru:report_quest"), ("quest", LAB_QUEST)]),
            OrderedDict([("type", "amemaru:set_flags"), ("add", [ERNESTO_SEEN, ERNESTO_TRUTH])]),
        ]),
    ])
    return out


# ================================================================ クエスト

def quests():
    out = OrderedDict()
    out["lab_record"] = OrderedDict([
        ("_comment", "14日目（14階）：制御室の記録の端末で「同期実験・最終日の記録」を読み、エルネストに見せる（記録を読むと始まる。"
                     "エルネストの会話 ernesto/severance_truth で報告）【補完】"),
        ("name", "最終日の記録"),
        ("kind", "story"),
        ("giver", "amemaru:ernesto"),
        ("report", "amemaru:ernesto"),
        ("board", False),
        ("description", "14階の封印された実験区画で、4つの封印を解いて第一隔壁を開け、制御室の記録の端末で「同期実験・最終日の記録」を"
                        "読もう。読んだ記録は、街のギルドの資料室にいるエルネストに見せよう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "record"), ("count", 1), ("floor", FLOOR),
                                     ("label", "14階の古代記録を読む")])]),
        ("rewards", OrderedDict([("knots", 1100), ("exp", 1700), ("affinity", OrderedDict([("amemaru:ernesto", 30)])),
                                 ("flags", ["amemaru:story/lab_record_reported"])])),
        ("order", 161),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("subject_tag", ("被験者の名札", "uncommon",
                     "実験区画の寝台や椅子に残っていた、番号だけの名札。裏に、小さく名前が書きこまれているものもある。14階の装備と"
                     "アクセサリーの材料になる。")),
    ("bulkhead_plate", ("隔壁の鋼板", "common",
                        "隔離兵器の装甲と、非常隔壁の鋼板のかけら。黄と黒の縞が、まだ残っている。14階の装備とアクセサリーの材料になる。")),
    ("sync_thread", ("同期の糸", "common",
                     "同期体の頭の輪からほどけた、細い光の糸。指に巻くと、遠くの誰かの鼓動が伝わる気がする。14階の装備とアクセサリーの"
                     "材料になる。")),
    ("alarm_lens", ("警報灯のレンズ", "common",
                    "警報ドローンの赤いレンズ。光にかざすと、部屋じゅうが赤く染まる。14階の装備とアクセサリーの材料になる。")),
    ("lacuna_dust", ("欠落の粉", "common",
                     "欠落の塊が崩れたあとに残る、白い粉。手のひらに乗せると、重さを感じない。14階の装備とアクセサリーの材料になる。")),
    ("sync_coil", ("同期回路の線", "uncommon",
                   "実験区画の壁の中を走っていた、青く光る回路の線。今も、かすかに脈を打っている。14階の装備とアクセサリーの材料になる。")),
    ("chorus_core_shard", ("同期核のかけら", "rare",
                           "同期実験場の装置の核からこぼれた、白く光るかけら。耳を近づけると、たくさんの声がひとつに重なって聞こえる。"
                           "14階の名のある魔物とボスが持つ。14階の装備の材料になる。")),
])

PRICES = OrderedDict([("amemaru:subject_tag", 125), ("amemaru:bulkhead_plate", 70), ("amemaru:sync_thread", 70),
                      ("amemaru:alarm_lens", 65), ("amemaru:lacuna_dust", 65), ("amemaru:sync_coil", 150),
                      ("amemaru:chorus_core_shard", 1450)])


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.archivist"] = OrderedDict([
    ("entity.amemaru.isolator", "隔離兵器"), ("entity.amemaru.unison", "同期体ユニゾン"), ("entity.amemaru.alarm_drone", "警報ドローン"),
    ("entity.amemaru.lacuna_mass", "欠落の塊"), ("entity.amemaru.chorus", "同期体の集合コーラス"),
    ("entity.amemaru.chorus_part", "コーラスの分かれた体"),
])
LANG_AFTER["item.amemaru.archivist_spawn_egg"] = OrderedDict([
    ("item.amemaru.isolator_spawn_egg", "隔離兵器のスポーンエッグ"), ("item.amemaru.unison_spawn_egg", "同期体ユニゾンのスポーンエッグ"),
    ("item.amemaru.alarm_drone_spawn_egg", "警報ドローンのスポーンエッグ"), ("item.amemaru.lacuna_mass_spawn_egg", "欠落の塊のスポーンエッグ"),
    ("item.amemaru.chorus_spawn_egg", "同期体の集合コーラスのスポーンエッグ"),
])
LANG_AFTER["block.amemaru.reconstruction_terminal"] = OrderedDict([
    ("block.amemaru.seal_console", "封印盤"), ("block.amemaru.record_console", "記録の端末"),
    ("block.amemaru.lacuna_vent", "ロストの発生地点"),
])
LANG_AFTER["effect.amemaru.lost_oblivion"] = OrderedDict([("effect.amemaru.lost_disorder", "乱れ")])
LANG_AFTER["message.amemaru.lost.lost_oblivion"] = OrderedDict([
    ("message.amemaru.lost.lost_disorder", "ロスト状態「乱れ」：パーティの欄の並びが乱れる（名前を読んで確かめよう）"),
])
LANG_AFTER["boss.amemaru.archivist.marked"] = OrderedDict([
    ("boss.amemaru.intro.chorus", "第14階層「封印された実験区画」　同期実験場"),
    ("cast.amemaru.chorus.hands", "手の群れ（前の扇）"),
    ("cast.amemaru.chorus.lines", "斉唱の線（線の外へ）"),
    ("cast.amemaru.chorus.wail", "嘆きの輪（まわりの円。押し返す）"),
    ("cast.amemaru.chorus.thread", "同期の糸（結ばれた二人は、離れるか、ほどいてもらえ）"),
    ("cast.amemaru.chorus.split", "分裂（体を手分けして、同じだけ削れ）"),
    ("cast.amemaru.chorus.rite", "全員同期の儀（四つの封印盤を同時に！）"),
    ("cast.amemaru.chorus.sync", "全員同期"),
    ("cast.amemaru.chorus.volley", "合唱の印（全員の足もと）"),
    ("cast.amemaru.chorus.nova_out", "嘆きの大合唱 ― 離れろ"),
    ("cast.amemaru.chorus.nova_safe", "静けさの輪 ― 金の円へ"),
    ("status.amemaru.chorus.watch", "残響が、ひとつの声で歌っている。白い糸で結ばれたら、離れるか、ほどいてもらおう"),
    ("status.amemaru.chorus.split", "分裂 ― 体を手分けして、同じだけ削れ（合わさるまで あと %1$s 秒）"),
    ("status.amemaru.chorus.singing", "分裂 ― 削られていない体が歌っている！ 歌う体を急いで削れ（あと %1$s 秒）"),
    ("status.amemaru.chorus.rite_0", "全員同期の儀 ― 封印盤 0/4。四つを同時に構えよ（あと %1$s 秒）"),
    ("status.amemaru.chorus.rite_1", "全員同期の儀 ― 封印盤 1/4。ほかの封印盤も、構えが切れる前に（あと %1$s 秒）"),
    ("status.amemaru.chorus.rite_2", "全員同期の儀 ― 封印盤 2/4。あと二つ（あと %1$s 秒）"),
    ("status.amemaru.chorus.rite_3", "全員同期の儀 ― 封印盤 3/4。あとひとつ！（あと %1$s 秒）"),
    ("status.amemaru.chorus.rite_4", "全員同期の儀 ― 封印盤 4/4"),
    ("status.amemaru.chorus.open_stopped", "儀が破れた！ 残響が止まっている。攻めどき（あと %1$s 秒）"),
    ("boss.amemaru.chorus.line.start", "白い巨体の、輪になった顔が、いっせいにこちらを向いた。「わたしたちは、ひとつ。……くるしい」"),
    ("boss.amemaru.chorus.line.phase2", "「ひとつ……ひとつで、いたい……」。巨体が、ほどけるように分かれていく"),
    ("boss.amemaru.chorus.line.split", "残響が、椅子の輪の上に散った。どの体も、同じ声で歌っている"),
    ("boss.amemaru.chorus.line.merge", "散った体が、ひとつに戻っていく"),
    ("boss.amemaru.chorus.line.phase3", "「もういちど……みんなで、つながろう」。実験場の四つの封印盤が、ひとつずつ光りはじめた"),
    ("boss.amemaru.chorus.line.rite", "全員同期の儀が始まる！ 四つの封印盤を、同時に構えよう"),
    ("boss.amemaru.chorus.line.broken", "四つの封印盤がそろった。歌が、ぷつりと途切れた……！"),
    ("boss.amemaru.chorus.line.sync", "「つながって……みんな、いっしょに……」。白い光が、実験場じゅうの人を結んだ"),
    ("boss.amemaru.chorus.line.defeat", "重なっていた声が、ひとつ、またひとつと、ほどけていく"),
    ("boss.amemaru.chorus.tip.thread", "同期の糸：二人が白い糸で結ばれる。どちらかが受けた一撃を、もう片方も受ける。16マス以上離れて2秒で"
                                      "切れる。回復役のほどく技でも切れる"),
    ("boss.amemaru.chorus.tip.split", "分裂：体がいくつかに分かれる。HPはひとつ。体を手分けして、同じだけ削ろう。盾役も攻め手も、"
                                     "受け持つ体を決めよう"),
    ("boss.amemaru.chorus.tip.even", "歌う体：あまり削られていない体が、歌いはじめた（金の光）。歌い終わる前に削れば止まる。止めないと、"
                                    "傷が癒える"),
    ("boss.amemaru.chorus.tip.rite", "全員同期の儀：実験場の四つの封印盤（東西南北）を、同時に構えよう。構えは数秒しか続かない（人が"
                                    "少ないほど長い）。間に合わないと、みんなに強い一撃と「乱れ」"),
    ("boss.amemaru.chorus.threaded", "%sと、白い糸で結ばれた！ 離れるか、回復役にほどいてもらおう"),
    ("boss.amemaru.chorus.thread_cut", "白い糸が切れた！"),
    ("boss.amemaru.chorus.singing", "削られていない体が、歌いはじめた！ 金に光る体を削れ"),
    ("boss.amemaru.chorus.song_broken", "歌が止まった！"),
    ("boss.amemaru.chorus.healed", "歌が実験場を満たし、残響の傷が癒えた……"),
    ("boss.amemaru.chorus.console_idle", "封印盤は、静かだ。……儀が始まると光る"),
    ("boss.amemaru.chorus.console_armed", "封印盤を構えた（%s/%s）"),
    ("boss.amemaru.chorus.stopped", "儀が破れた！ 残響が止まっている。いまのうちに攻めよう"),
    ("boss.amemaru.chorus.synced", "全員同期……！ 痛みが、みんなに流れこんでくる"),
])
LANG_AFTER["message.amemaru.archive.rebuilt"] = OrderedDict([
    ("message.amemaru.bulkhead.already", "封印は、もう解けている"),
    ("message.amemaru.bulkhead.locked", "警報が鳴っている。封印盤は、あと%s秒は構えられない"),
    ("message.amemaru.bulkhead.armed", "%sが「%s」を構えた（%s/%s。構えは%s秒）"),
    ("message.amemaru.bulkhead.rearmed", "%sが「%s」を構え直した（%s/%s。構えは%s秒）"),
    ("message.amemaru.bulkhead.released", "四つの封印が解けた！ %sが開く"),
    ("message.amemaru.bulkhead.alarm", "構えが切れた……！ 警報が鳴った。警備が駆けつける（%s秒は構えられない）"),
    ("message.amemaru.bulkhead.vent", "白い粒が噴き上がっている……ここにいると、仲間の並びが乱れる"),
    ("message.amemaru.isolator.wall", "白い壁が立った！ 回りこむか、隔離兵器を倒せ"),
    ("message.amemaru.unison.sing", "片方の同期体が歌いはじめた！ 歌い終わる前に削れ"),
    ("message.amemaru.unison.healed", "歌が重なり、同期体の傷が癒えた……"),
    ("message.amemaru.alarm_drone.alarm", "警報ドローンの赤い灯が回る！ 敵が駆けつけてくる"),
])
LANG_AFTER["message.amemaru.seal.archive"] = OrderedDict([
    ("message.amemaru.seal.bulkhead", "封印は、まだ閉じている。封印の環の四つの角の封印盤（%s）をほぼ同時に構え、第一隔壁を開けよう"),
])
LANG_AFTER["hud.amemaru.archive.count"] = OrderedDict([
    ("hud.amemaru.lab.head", "4つの封印"),
    ("hud.amemaru.lab.head_open", "4つの封印 ― 第一隔壁が開いた"),
    ("hud.amemaru.lab.open", "封印は解けた"),
    ("hud.amemaru.lab.locked", "警報：あと%s秒は構えられない"),
    ("hud.amemaru.lab.hold", "構えは%s秒。四つを同時に"),
])
LANG_AFTER["commands.amemaru.floor.record_gathered"] = OrderedDict([
    ("commands.amemaru.floor.seals_solved", "%s階の4つの封印を、解いたことにしました"),
    ("commands.amemaru.floor.seals_reset", "4つの封印を、朝のようすに戻しました（隔壁も閉じます）"),
    ("commands.amemaru.floor.no_seals", "%s階には、4つの封印がありません"),
    ("commands.amemaru.floor.no_console", "封印盤「%s」が見つからないか、もう解けています"),
    ("commands.amemaru.floor.console_armed", "封印盤「%s」を構えたことにしました"),
])
LANG_AFTER["commands.amemaru.solo.part.archive"] = OrderedDict([
    ("commands.amemaru.solo.part.bulkhead", "4つの封印"),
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
    # 階の定義の言葉（石板・看板のできごと・警報）も
    with open(os.path.join(DEFS, "floors", "floor14.json"), encoding="utf-8") as fp:
        walk(json.load(fp))
    for t in texts:
        if t.startswith("amemaru:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("13章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))


def merge_lang():
    LANG_AFTER["item.amemaru.archive_core_shard.desc"] = item_lang()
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
    for egg in ("isolator", "unison", "alarm_drone", "lacuna_mass", "chorus"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor14_lab.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor14_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor14_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor14_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor14", name + ".json"), data)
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
