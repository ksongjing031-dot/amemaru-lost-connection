"""12階「溶岩の工房」のデータ（敵・落とし物・宝箱・物語・12日目のドランの会話とクエスト・エミルの残響・素材・言葉）を書き出す
（12月1日。Phase 8 その11）。

  python3 tools/mapgen/build_floor12.py        # 先に floors/floor12.json を作る
  python3 tools/datagen/build_floor12_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の12階（確定）：溶岩の上の古代の大工房。巨大な金床、自動で動く槌の腕、鋳型、運搬帯。中央に二つの炉が並ぶ「結びの炉」。
雑魚は自動槌（固定された罠のような敵）・溶鉄スライム・鋳型の騎士・火花の精・炉の番犬。ボスは炉心の巨人フォージハート（冷却材で装甲を
冷やしたあと、2人が同時に核を打つ「双打」でしか割れない）。ギミックは双つの炉（2人が息を合わせてふいごと槌を動かすリズムミニゲームで、
扉の鍵を鍛える。生産職が活躍できる場面）。古代記録「工房長の手記」（records/f12_forgemaster.json。工房長の書斎の石板で読める）。
物語は12日目：結びの炉のそばで、同じ動きを繰り返すエミルの残響に出会う。ドランが過去を語り、「二人打ち」のクエストが始まる。
ロストの侵食：目的を忘れて動き続ける機械。第3章の色：赤橙・真鍮・黒曜石・青い回路。

12章のドラン（確定）：「12日目 溶岩の工房でエミルの残響と再会し、過去を語る → 14日目 武器職人のプレイヤーと二人打ちで剣を完成」。
過去（0-A 8章【補完】をそのまま使う）：20年前まで彫金師エミル・カーヴァーと二人で工房を営んでいた。ドランが打ち、エミルが魔力の回路を
彫る「二人打ち」。古代の技「結びの鍛造」を再現した剣を作りかけていたとき、エミルがロストに侵され、ドランのことも鍛冶のことも忘れて
塔へ消えた。剣は今も未完のまま工房の奥にある。23章の「エミルの一打」（エミルが最後まで握っていた金槌。12階で残響から託される）。

12日目の流れ【補完】：
  1. 結びの炉のそばに来る（場所 bond_forge）：金床のそばで、同じ動きを繰り返すエミルの残響に出会う（残響は ForgeService が置くNPC）
  2. 結びの炉を鍛え上げる（物語の印 forge_emil）：残響の手が止まり、金槌を金床に置いて消える（エミルの金槌。クエスト emil_hammer）
  3. 街のドランに金槌を見せる（会話 doran/emil_hammer）：「会わせろ」。ドランが結びの炉の間へ来る
  4. 結びの炉のそばに、もう一度来る（場所 bond_forge）：ドランが残響と再会し、過去を語る。クエスト「二人打ち」（doran_twin_strike）が始まる
  剣の仕上げ（14日目）は、14階と一緒に作る（会話 doran/twin_strike_wait が、それまでの間をつなぐ）。

12章に合わせる（12月1日に確かめた）：14日目までは「召喚」「呼ばれた」「選ばれた」、13階の前なので「全域同期」「実験の内容」も
言葉に出さない。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import actor, choice, flags, remove, sub  # noqa: E402

FLOOR = 12
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("全域同期", "実験の内容", "召喚", "呼ばれた", "選ばれた")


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


FRUITS = [{"item": "amemaru:crystal_fruit_crimson", "chance": 0.6}, {"item": "amemaru:crystal_fruit_amber", "chance": 0.3}]
SHARD = [{"item": "amemaru:forge_heart_shard", "chance": 0.8}]

ENEMIES = OrderedDict()
ENEMIES["auto_hammer"] = enemy(
    "自動槌（12階の雑魚。Phase 0-A 9章の12階「自動槌（固定された罠のような敵）」。enemy/forge/AutoHammer.java）。動かない・押されない。"
    "近づいた人の方へ腕を回し、前を打つ（slam。前の扇。熱が heat たまる）。打った直後の open_seconds 秒は腕が下りて継ぎ目が見え、"
    "受けるダメージ × open_taken。ふだんは × closed_taken。ロストの侵食「目的を忘れて動き続ける機械」。数値は【補完】",
    "自動槌", 48,
    "工房の柱に据えつけられた、黒い鉄の槌の腕。真鍮の歯車がきしむたび、決まった拍で振り下ろされる。打った直後は腕が下りきり、"
    "継ぎ目の奥の歯車がのぞく。……打つべき鉄は、もうどこにもないのに。",
    st(5200, 312, 44, 0.0, 12, 7), 100,
    OrderedDict([("slam", {"power": 1.3, "windup": 1.0, "cooldown": 2.4, "range": 3.4, "angle": 110, "heat": 8.0})]),
    OrderedDict([("open_seconds", 1.2), ("open_taken", 1.6), ("closed_taken", 0.6)]),
    "auto_hammer", FRUITS + SHARD, lost=True)
ENEMIES["molten_slime"] = enemy(
    "溶鉄スライム（12階の雑魚。Phase 0-A 9章の12階「溶鉄スライム」。enemy/forge/MoltenSlime.java）。押しつぶし（slam。まわりの円。"
    "熱）と体当たり（touch）。通った跡に溶鉄（踏むと熱が trail_heat たまる）。冷気の魔法か冷却材の瓶で harden_seconds 秒固まり、"
    "受けるダメージ × harden_taken。倒すと小さな溶鉄スライム（molten_slime_small）に split 匹分かれる。数値は【補完】",
    "溶鉄スライム", 48,
    "鋳型からこぼれた溶けた鉄が、冷えきらないまま動き出したもの。通った跡はしばらく赤く光り、踏むと熱い。冷気を浴びると、"
    "表面が黒く固まって動けなくなる。",
    st(4400, 300, 30, 0.18, 20, 12), 96,
    OrderedDict([
        ("slam", {"power": 1.2, "windup": 1.1, "cooldown": 4.0, "range": 2.6, "angle": 360, "heat": 8.0}),
        ("touch", {"power": 0.9, "windup": 0.5, "cooldown": 1.6, "range": 1.8, "angle": 90, "heat": 4.0}),
    ]),
    OrderedDict([("trail_heat", 2.5), ("harden_seconds", 3.0), ("harden_taken", 1.5), ("split", 2)]),
    "molten_slime", FRUITS + SHARD)
ENEMIES["molten_slime_small"] = enemy(
    "小さな溶鉄スライム（溶鉄スライムが倒れたときに分かれる。図鑑には出さない）。体当たりだけ。これ以上は分かれない。数値は【補完】",
    "小さな溶鉄スライム", 48,
    "倒した溶鉄スライムから分かれた、小さなかたまり。すぐに冷えて固まりそうなのに、しぶとく転がってくる。",
    st(1200, 280, 20, 0.24, 18, 12), 30,
    OrderedDict([("touch", {"power": 0.8, "windup": 0.5, "cooldown": 1.4, "range": 1.4, "angle": 90, "heat": 3.0})]),
    OrderedDict([("trail_heat", 1.5), ("harden_seconds", 3.0), ("harden_taken", 1.5), ("split", 0), ("scale", 0.55)]),
    None, None, model="amemaru:molten_slime", bestiary=False)
ENEMIES["mold_knight"] = enemy(
    "鋳型の騎士（12階の雑魚。Phase 0-A 9章の12階「鋳型の騎士」。enemy/forge/MoldKnight.java）。斬りつけ（slash。前の扇）。"
    "左手の盾で、正面（front_angle）からの攻撃は × front_taken。初めて倒れると鋳型に戻り、recast_seconds 秒で HP の recast_hp の"
    "割合で鋳直される。鋳型を mold_hits 回打てば、鋳型ごと砕ける。数値は【補完】",
    "鋳型の騎士", 49,
    "工房の鋳型で鋳られた、黒い鉄の騎士。左手に分厚い盾、右手に鋳物の剣。打ち倒しても鋳型に戻り、少しすると鋳直されて"
    "立ち上がる。鋳型ごと砕かなければ、何度でも。",
    st(5000, 318, 40, 0.24, 24, 14), 104,
    OrderedDict([("slash", {"power": 1.15, "windup": 0.9, "cooldown": 2.4, "range": 2.8, "angle": 100})]),
    OrderedDict([("front_taken", 0.5), ("front_angle", 70), ("recast_seconds", 6.0), ("recast_hp", 0.4), ("mold_hits", 3)]),
    "mold_knight", FRUITS + SHARD)
ENEMIES["mold_knight_cast"] = enemy(
    "鋳型の騎士長が鋳出した騎士（図鑑には出さない）。鋳型に戻らない（MoldKnight.CAST）。落とし物はない。数値は【補完】",
    "鋳出されたばかりの騎士", 49,
    "鋳型の騎士長が、鋳型から鋳出した騎士。急いで鋳られたせいか、鉄がまだ赤い。",
    st(3200, 300, 34, 0.26, 24, 16), 40,
    OrderedDict([("slash", {"power": 1.0, "windup": 0.9, "cooldown": 2.6, "range": 2.6, "angle": 100})]),
    OrderedDict([("front_taken", 0.5), ("front_angle", 70), ("recast_seconds", 0.0)]),
    None, None, model="amemaru:mold_knight", bestiary=False)
ENEMIES["mold_knight_captain"] = enemy(
    "鋳型の騎士長（12階の名のある魔物。鋳型の間の奥、騎士長の間の宝箱の守り手）。大きな鋳型の騎士。summon（鋳型から騎士を count 体"
    "鋳出す。cooldown 秒ごと。鋳出した騎士は鋳型に戻らない）。騎士長は鋳型に戻らない。数値は【補完】",
    "鋳型の騎士長", 52,
    "鋳型の間を治める、大きな鋳型の騎士。肩に古い工房の紋章。剣を掲げると、まわりの鋳型から騎士が鋳出される。"
    "盾の裏には、すり減った文字で「工房を守れ」とだけ刻まれている。",
    st(34000, 330, 46, 0.24, 28, 16), 780,
    OrderedDict([
        ("slash", {"power": 1.35, "windup": 0.9, "cooldown": 2.2, "range": 3.2, "angle": 110}),
        ("summon", {"power": 0.0, "windup": 1.5, "cooldown": 18.0, "range": 22.0, "count": 2}),
    ]),
    OrderedDict([("front_taken", 0.5), ("front_angle", 70), ("recast_seconds", 0.0), ("scale", 1.4)]),
    "mold_knight", [{"item": "amemaru:forge_heart_shard", "chance": 40.0}, {"item": "amemaru:mold_shard", "chance": 60.0},
                    # 12月1日：12階のレアのお守り「鋳鉄の拍子木」（5%。tools/datagen/build_floor_accessories.py）
                    {"item": "amemaru:cast_iron_clappers", "chance": 5.0},
                    {"item": "amemaru:crystal_fruit_crimson", "chance": 6.0}], model="amemaru:mold_knight")
ENEMIES["spark_sprite"] = enemy(
    "火花の精（12階の雑魚。Phase 0-A 9章の12階「火花の精」。enemy/forge/SparkSprite.java）。空に浮き、火花の針を飛ばす（needle。"
    "1階の結晶蜂と同じ動き。当たると熱が heat たまる）。倒れると爆ぜて、まわり burst_radius の人に熱が burst_heat たまる。"
    "冷却材の瓶が当たると、消える。数値は【補完】",
    "火花の精", 48,
    "炉から跳ねた火花が、そのまま宙に残って形をもったもの。羽音のかわりに、ぱちぱちと爆ぜる音がする。冷やされると、"
    "ひとたまりもない。",
    st(2200, 296, 16, 0.32, 24, 14), 88,
    OrderedDict([("needle", {"power": 0.9, "windup": 0.8, "cooldown": 2.6, "range": 12.0, "speed": 1.0})]),
    OrderedDict([("keep_distance", 6), ("hover_height", 3.5), ("heat", 5.0), ("burst_heat", 8.0), ("burst_radius", 3.0)]),
    "spark_sprite", FRUITS + SHARD)
ENEMIES["forge_hound"] = enemy(
    "炉の番犬（12階の雑魚。Phase 0-A 9章の12階「炉の番犬」。enemy/forge/ForgeHound.java）。噛みつき（bite。前の扇）と飛びかかり"
    "（charge。短い突進）。当たると熱が heat たまる。はじめて敵を見つけると遠吠え（howl。まわり radius の番犬が seconds 秒速くなる）。"
    "数値は【補完】",
    "炉の番犬", 49,
    "炉の火を守るために作られた、黒鉄の骨組みの犬。口の奥と背の継ぎ目で、炉の火が燃えている。一匹が吠えると、檻じゅうの番犬が"
    "駆けつける。",
    st(3800, 316, 28, 0.34, 28, 16), 98,
    OrderedDict([
        ("bite", {"power": 1.1, "windup": 0.7, "cooldown": 2.0, "range": 2.4, "angle": 90}),
        ("charge", {"power": 1.4, "windup": 1.0, "cooldown": 8.0, "range": 10.0, "min_range": 4.0, "speed": 0.7, "width": 1.6,
                    "recover": 1.0}),
        ("howl", {"power": 0.0, "windup": 0.5, "cooldown": 0.0, "range": 0.0, "radius": 12.0, "seconds": 6.0}),
    ]),
    OrderedDict([("heat", 6.0)]),
    "forge_hound", FRUITS + SHARD)
ENEMIES["forge_hound_alpha"] = enemy(
    "灼牙の番犬（12階の名のある魔物。番犬の檻の奥、強敵の道の寝床の宝箱の守り手）。大きな炉の番犬。炎の息（breath：前の扇に長い予兆。"
    "熱が heat たまる）。倒すと、檻の番犬が散る（階の定義の route.scatter）。数値は【補完】",
    "灼牙の番犬", 52,
    "番犬の檻の奥に陣取る、ひときわ大きな炉の番犬。牙は赤く焼けた鋼で、吐く息は炎そのもの。首には「第一炉　番犬」と刻まれた"
    "真鍮の札が下がっている。",
    st(30000, 332, 36, 0.34, 32, 18), 760,
    OrderedDict([
        ("bite", {"power": 1.3, "windup": 0.7, "cooldown": 1.8, "range": 2.8, "angle": 100}),
        ("charge", {"power": 1.6, "windup": 1.0, "cooldown": 7.0, "range": 12.0, "min_range": 4.0, "speed": 0.75, "width": 2.2,
                    "recover": 1.0}),
        ("howl", {"power": 0.0, "windup": 0.5, "cooldown": 0.0, "range": 0.0, "radius": 16.0, "seconds": 8.0}),
        ("breath", {"power": 1.5, "windup": 1.6, "cooldown": 10.0, "range": 9.0, "angle": 60, "heat": 20.0}),
    ]),
    OrderedDict([("heat", 8.0), ("scale", 1.6)]),
    "forge_hound", [{"item": "amemaru:forge_heart_shard", "chance": 40.0}, {"item": "amemaru:hound_fang", "chance": 60.0},
                    # 12月1日：12階のレアのお守り「灼牙の首輪」（5%。tools/datagen/build_floor_accessories.py）
                    {"item": "amemaru:searing_fang_collar", "chance": 5.0},
                    {"item": "amemaru:crystal_fruit_amber", "chance": 6.0}], model="amemaru:forge_hound")
ENEMIES["forge_hound_carrier"] = enemy(
    "鍛鉄の地金をくわえた炉の番犬（12階の追跡のできごと【提案】）。炉の番犬の見た目を借りる。だれも襲わない（attack 0・aggro_range 0・"
    "技なし）。人が気づく距離に入るか傷つくと、檻の奥の寝床へ逃げ、ときどき止まって地金をくわえ直す。寝床に着く前に倒すと、ごほうび。"
    "数値は【補完】",
    "鍛鉄の地金をくわえた炉の番犬", 49,
    "まだ赤い鍛鉄の地金を、大事そうにくわえた炉の番犬。人の足音を聞くと、檻の奥の寝床へ一目散に逃げていく。",
    st(3800, 0, 28, 0.38, 18, 0), 60, OrderedDict(),
    OrderedDict([("scale", 1.1)]),
    "forge_hound", [{"item": "amemaru:crystal_fruit_amber", "chance": 3.0}], model="amemaru:forge_hound", bestiary=False)


def forgeheart_rare():
    # ボスのレア「炉心の槌剣」（Phase 0-A 20章の12階のボスのレア「炉心の槌剣（両手剣：連携の追撃+10%）」4%。出ないと少しずつ
    # 出やすくなる）。品の定義は tools/datagen/build_gear_forged_iron.py（12階の装備と一緒に。12月1日）
    return [{"item": "amemaru:core_hammer_sword", "chance": 4, "rarity": "epic"},
            {"item": "amemaru:forge_heart_shard", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_crimson", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_amber", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 15, "pity": False}]


ENEMIES["forgeheart"] = enemy(
    "12階のボス、炉心の巨人フォージハート（Phase 0-A 9章の12階「炉心の巨人フォージハート。冷却材で装甲を冷やしたあと、2人が同時に"
    "核を打つ「双打」でしか割れない」。enemy/boss/Forgeheart.java）。12月1日の基準（docs/boss_standard.md）で作った。技：hammer（大槌。"
    "前の扇）・sweep（なぎ払い。広い扇。吹き飛ばす）・stomp（踏みつけ。まわりの円。熱）・slag（溶滓の雨。みんなの足もと。熱）・"
    "plates（燃える鎧4つ。熱い鎧1つごとに plate_taken 減る。冷却材の瓶を当てると、いちばん近い鎧が冷える（reach）。すべて冷えると"
    "胸の扉が開き、炉心が core_seconds 秒（第3段階は core_seconds_final）見える。そのあいだは open_taken 倍まで通る。別の2人が"
    "twin_window 秒以内に正面（core_angle）から炉心を打つと双打。双打が twin_need 回（第3段階は twin_final 回。ひとりのときは"
    "twin_need）そろうと炉心にひびが入り、stagger_seconds 秒よろめき、cracked_seconds 秒は cracked_taken 倍。閉じると鎧はまた燃える）・"
    "rhythm（大金床の律動。第2段階から。大金床から beat 秒ごとに waves 回、衝撃の波が travel 秒で range まで広がる。地面にいる人に"
    "当たる。跳んでかわす）・valves（第2段階に入ると四隅のタンクが空になる。東と西の冷却の弁を、別の人がそれぞれ押さえ続けると"
    "seconds 秒で満ちる。ひとりのときは片方でよい）・flare（炉の火柱。第3段階。みんなの足もと。熱）・meltdown（炉心の暴走。炉心が"
    " limit 秒割れないと。崩せる構え（break_ratio）。止まると open_seconds 秒膝をつく。止められないと、冷却材のタンクの safe_radius の"
    "外の人が power と熱 heat）。数値は【補完】",
    "炉心の巨人フォージハート", 55,
    "古代の大工房が、自らの炉の火を守るために鍛えた巨人。黒鉄の体を、赤く燃える鎧が覆う。胸の扉の奥で、工房のすべての炉を"
    "つなぐ炉心が燃えている。何を打つための火だったのか、巨人はもう覚えていない。",
    st(190000, 300, 30, 0.14, 64, 48), 4200,
    OrderedDict([
        ("hammer", {"power": 1.2, "windup": 1.0, "anim_windup": 0.9, "cooldown": 3.6, "range": 6.5, "angle": 90}),
        ("sweep", {"power": 1.6, "windup": 1.5, "anim_windup": 1.3, "cooldown": 12.0, "range": 8.5, "angle": 200, "push": 1.2,
                   "first": 8.0}),
        ("stomp", {"power": 1.3, "windup": 1.4, "anim_windup": 1.2, "cooldown": 13.0, "range": 7.5, "heat": 8.0}),
        ("slag", {"power": 1.1, "windup": 2.0, "anim_windup": 1.2, "cooldown": 18.0, "range": 40.0, "radius": 2.6, "heat": 10.0,
                  "first": 14.0}),
        ("plates", {"power": 0.0, "windup": 0.0, "cooldown": 0.0, "range": 0.0, "plate_taken": 0.2, "reach": 2.6, "open_taken": 1.0,
                    "core_seconds": 8.0, "core_seconds_final": 10.0, "open_stagger": 2.0, "core_angle": 80, "twin_window": 1.0,
                    "twin_need": 1, "twin_final": 2, "stagger_seconds": 4.0, "cracked_seconds": 10.0, "cracked_taken": 1.6}),
        ("rhythm", {"power": 1.0, "windup": 1.6, "anim_windup": 1.4, "cooldown": 26.0, "range": 26.0, "beat": 0.9, "waves": 3,
                    "travel": 1.2, "band": 1.2, "heat": 6.0, "first": 6.0}),
        ("valves", {"power": 0.0, "windup": 0.0, "cooldown": 0.0, "range": 0.0, "seconds": 4.0}),
        ("flare", {"power": 1.2, "windup": 1.4, "anim_windup": 1.2, "cooldown": 16.0, "range": 30.0, "radius": 2.2, "heat": 14.0,
                   "heat_boost": 1.8}),
        ("meltdown", {"power": 2.6, "windup": 5.0, "anim_windup": 5.0, "cooldown": 0.0, "range": 0.0, "limit": 80.0, "break_ratio": 0.02,
                      "safe_radius": 3.0, "heat": 50.0, "open_seconds": 5.0}),
    ]),
    OrderedDict([("hp_bars", 5)]),
    "forgeheart", forgeheart_rare(), pity=True)

LOOT = {
    "auto_hammer": [pool("amemaru:hammer_pin", 0.6), pool("amemaru:forged_ingot", 0.3)],
    "molten_slime": [pool("amemaru:molten_drop", 0.6, 1, 2), pool("amemaru:forged_ingot", 0.25)],
    "mold_knight": [pool("amemaru:mold_shard", 0.6), pool("amemaru:forged_ingot", 0.3)],
    "spark_sprite": [pool("amemaru:spark_ember", 0.6), pool("amemaru:forged_ingot", 0.2)],
    "forge_hound": [pool("amemaru:hound_fang", 0.6), pool("amemaru:forged_ingot", 0.25), pool("amemaru:echo_fragment", 0.05)],
    "forgeheart": [pool("amemaru:forged_ingot", None, 4, 6), pool("amemaru:forge_heart_shard", None, 1, 2),
                   pool("amemaru:hammer_pin", None, 2, 4), pool("amemaru:coolant_gel", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2),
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


# 12階のアクセサリー（12月1日。tools/datagen/build_floor_accessories.py）。選ぶ宝箱（道具箱）・奥の宝箱に入る（11階と同じ）
F12_ACCESSORIES = ["amemaru:forged_iron_battle_ring", "amemaru:forged_iron_wisdom_ring", "amemaru:twin_hammer_necklace",
                   "amemaru:coolant_bracelet", "amemaru:bellows_charm", "amemaru:mold_clasp"]


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:forged_ingot", 14, 1, 3), e("amemaru:hammer_pin", 12, 1, 3), e("amemaru:molten_drop", 12, 1, 3),
                         e("amemaru:mold_shard", 12, 1, 3), e("amemaru:spark_ember", 10, 1, 3), e("amemaru:hound_fang", 10, 1, 3),
                         e("amemaru:scorch_ore", 6, 1, 2), e("amemaru:knot_cord", 9, 1, 2), e("amemaru:polishing_powder", 8, 1, 3),
                         e("minecraft:bread", 6, 1, 3), e("amemaru:echo_fragment", 5)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.14}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_crimson", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_amber", "weight": 2},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 1}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.15}]},
        ],
    }


def deep_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
             "entries": [e("amemaru:forged_ingot", 18, 2, 4), e("amemaru:hammer_pin", 14, 2, 4), e("amemaru:mold_shard", 14, 2, 4),
                         e("amemaru:coolant_gel", 12, 1, 3), e("amemaru:polishing_powder", 8, 1, 3), e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:forge_heart_shard"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F12_ACCESSORIES],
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
                         e("amemaru:herb_tea", 12, 1, 2), e("amemaru:healing_potion_small", 10, 1, 2)]},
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
             "entries": [e("amemaru:forged_ingot", 20, 3, 5), e("amemaru:hammer_pin", 16, 3, 5), e("amemaru:mold_shard", 14, 2, 4),
                         e("amemaru:coolant_gel", 10, 1, 2), e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F12_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（12日目）

ECHO_MET = "amemaru:ch3/emil_echo_met"
HAMMER = "amemaru:ch3/emil_hammer"
FOLLOWS = "amemaru:ch3/doran_follows"
REUNION = "amemaru:ch3/doran_reunion"
TWIN_READY = "amemaru:ch3/twin_strike_ready"
TWIN_DONE = "amemaru:ch3/twin_strike_done"
# エミルの残響の立つ所（floors/floor12.json の forge.furnaces の bond の echo と同じ）
ECHO_POS = (422.0, 41, 305.5)


def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて12階に入ったとき（本人だけ）。溶岩の上の古代の大工房。巨大な金床、自動で動く槌の腕、鋳型、運搬帯（Phase 0-A 9章の"
                     "12階）。熱と双つの炉の手引き。台詞は【補完】"),
        ("title", "溶岩の工房"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.anvil.use"), ("volume", 0.9), ("pitch", 0.6)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第3章　灼熱の深層"), ("subtitle", "12階　溶岩の工房"), ("ticks", 110)]),
            sub("鉄を打つ音が、どこまでも響いている。溶岩の川の上に、古代の大工房が広がっていた。", 120),
            sub("誰もいないのに、槌は振り下ろされ、運搬帯は回りつづけている。……何を作っているのだろう。", 120),
            sub("熱い所では、体に熱がたまる。冷却塔の水盤や、冷気の魔法で冷やそう。双つの炉は、ふたりで息を合わせて打つ。", 130, False),
        ]),
    ])
    zones = [
        ("canal", "溶岩の運河", "溶岩の運河（本人だけ。一人一度）。二本の溶岩の運河と、運搬帯の橋【補完】",
         ["二本の溶岩の運河が、工房を横切って流れている。橋の上は、焼けるように熱い。",
          "運河のほとりに、溶けた鉄を運んだ樋が並んでいる。……樋は、今も空のまま傾いている。"]),
        ("belts", "運搬帯の回廊", "運搬帯の回廊（本人だけ。一人一度）。一方通行の運搬帯【補完】",
         ["床の運搬帯が、低い音を立てて回りつづけている。乗ると、勝手に運ばれていく。",
          "運搬帯は、一方にしか流れない。流れに逆らって歩くのは、骨が折れそうだ。"]),
        ("cool", "冷却塔", "冷却塔（本人だけ。一人一度）。冷たい水盤と冷却材のタンク。休み処【補完】",
         ["冷たい水が、水盤の中で静かに揺れている。そばにいると、体の熱がすうっと引いていく。",
          "壁ぎわに、青い冷却材のタンク。冷却材の瓶を汲んでおけば、熱い所で役に立ちそうだ。"]),
        ("hammers", "自動槌の列", "自動槌の列（本人だけ。一人一度）。決まった拍で空の金床を打つ槌の腕【補完】",
         ["天井から下がった黒い槌の腕が、決まった拍で、空の金床を打ちつづけている。",
          "打った直後、腕が下りきる一瞬がある。……拍を読めば、抜けられそうだ。"]),
        ("molds", "鋳型の間", "鋳型の間（本人だけ。一人一度）。騎士の形の鋳型【補完】",
         ["騎士の形をした鋳型が、ずらりと並んでいる。いくつかの鋳型は、もう空だ。",
          "鋳型の騎士は、倒しても鋳型に戻る。鋳型ごと砕かなければ、何度でも立ち上がる。"]),
        ("study", "工房長の書斎", "工房長の書斎（本人だけ。一人一度）。古代記録「工房長の手記」の石板【補完】",
         ["小さな書斎。机の上に、すすけた帳面と、職人の名前を書いた札が並んでいる。",
          "札の多くには、二つの名前が並んで書かれていた。……ふたりで一組の職人だったのだろうか。"]),
        ("kennel", "番犬の檻", "番犬の檻（本人だけ。一人一度）。炉の番犬の檻と、強敵の道【補完】",
         ["鉄格子の檻が、いくつも並んでいる。奥から、炉の火のような低いうなり声が聞こえる。"]),
        ("white", "白い工房", "白い工房（本人だけ。一人一度）。ロストの侵食「目的を忘れて動き続ける機械」【補完】",
         ["槌が、何もない白い床を打ちつづけている。運搬帯は、何も載せずに回っている。",
          "……作るものを忘れても、機械は止まらない。ここは、ロストに呑まれた工房だ。"]),
        ("spark", "火花の炉室", "火花の炉室（本人だけ。一人一度）。宙に浮く火花の群れ【補完】",
         ["炉から跳ねた火花が、宙に浮いたまま、蛍のように群れている。"]),
        ("bond", "結びの炉の間", "結びの炉の間（本人だけ。一人一度）。二つの炉が並ぶ「結びの炉」。奥の炉のそばにエミルの残響がいる【補完】",
         ["結びの炉の間。部屋の奥で、二つの炉が肩を並べて燃えている。北の壁には、二つの錠のついた大扉。",
          "……どこからか、小さな槌の音が聞こえる。カン、カン、と、同じ拍で。"]),
        ("forge_w", "西の炉", "西の炉（本人だけ。一人一度）。双つの炉の手引き【補完】",
         ["大きな炉が、口を開けて待っている。脇に、ふいごと金床。",
          "ひとりがふいごを、ひとりが金床を。炉の光の拍に合わせて、同時に打てば、鍵が鍛え上がる。"]),
        ("forge_e", "東の炉", "東の炉（本人だけ。一人一度）【補完】",
         ["東の炉。西の炉と同じ形をしている。……二つの鍵で、ひとつの大扉を開けるのだ。"]),
        ("arena", "大金床の間", "大金床の間（本人だけ。一人一度）。ボスの前の物語【補完】",
         ["円い大広間のまん中に、巨大な金床がすえられている。四隅に、冷却材のタンク。",
          "金床のそばで、黒鉄の巨人が、胸の炉心を燃やしながら、ゆっくりと身を起こした。"]),
    ]
    for zid, title, comment, lines in zones:
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags("amemaru:story/forge_%s_seen" % zid)]
        out[zid] = OrderedDict([
            ("_comment", comment),
            ("title", title),
            ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", zid)])),
            ("scope", "player"),
            ("once", False),
            ("replayable", True),
            ("conditions", OrderedDict([("flags_none", ["amemaru:story/forge_%s_seen" % zid])])),
            ("steps", steps),
        ])
    out["meet"] = OrderedDict([
        ("_comment", "結びの炉のそばに初めて来たとき（場所 bond_forge。本人だけ。一人一度）：同じ動きを繰り返すエミルの残響に出会う（Phase 0-A 9章の12階の物語"
                     "「結びの炉のそばで、同じ動きを繰り返すエミルの残響に出会う」）。残響そのものは、tower/forge/ForgeService が金床のそばに"
                     "置くNPC（npcs/echo_emil.json。いつまでも槌と彫刻刀の動きをくり返す）。物語フラグ ch3/emil_echo_met。台詞は【補完】"),
        ("title", "結びの炉"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "bond_forge")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [ECHO_MET])])),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.anvil.place"), ("volume", 0.5), ("pitch", 1.5)]),
            sub("右の炉の金床のそばに、人の影がある。小さな槌を振り下ろし、彫刻刀の先で、何かを刻んでいる。", 140),
            sub("……同じ動きだ。打って、刻んで、また打つ。いつも同じところで手が止まり、また始めからくり返している。", 140),
            sub("影「……あと、ひと打ち。……あと、ひと打ち」", 120),
            sub("顔は白く抜けていて、見えない。金床の上の鉄には、髪の毛ほどに細い線が、何本も刻まれている。", 130),
            sub("結びの炉は、ふいごと金床を、ふたりで打つ炉だ。この影のそばで、炉を打ってみよう。", 130, False),
            flags(ECHO_MET),
        ]),
    ])
    out["emil"] = OrderedDict([
        ("_comment", "結びの炉を鍛え上げたとき（打った人だけ。一人一度。ForgeService が物語の場所 forge_emil として流す）：残響の手が止まり、"
                     "小さな金槌を金床に置いて消える（23章「鍛冶の金槌『エミルの一打』：エミルが最後まで握っていた金槌。12階で残響から"
                     "託される」の物語の品。ユニークの品そのものは、14日目に剣を打った武器職人が受け取る）。エミルの金槌（emil_hammer）を"
                     "渡し、クエスト emil_hammer（ドランに見せる）を始める。物語フラグ ch3/emil_hammer。エミルはドランのことを忘れている"
                     "（確定）ので、名前は出さず「あいつ」と言う。台詞は【補完】"),
        ("title", "あと、ひと打ち"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "forge_emil")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [HAMMER])])),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 20)]),
            sub("鍵が鍛え上がった瞬間、影の手が、ぴたりと止まった。", 110),
            sub("影はゆっくりと顔を上げ、ふいごと金床のそばに立つ者を、かわるがわる見た。", 130),
            sub("影「……ああ。そうだ。……ふたりで、打つんだった」", 120),
            sub("影は、握っていた小さな金槌を、そっと金床の上に置いた。", 120),
            sub("影「……あいつに、渡して……くれ。……あと、ひと打ち、だって」", 130),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.resonate"), ("volume", 1.0), ("pitch", 0.6)]),
            sub("そう言うと、影は白く薄れて、消えていった。金床の上に、金槌だけが残っている。", 130),
            OrderedDict([("type", "amemaru:give_item"), ("item", "amemaru:emil_hammer")]),
            OrderedDict([("type", "amemaru:start_quest"), ("quest", "amemaru:emil_hammer")]),
            flags(HAMMER),
            sub("金槌の柄に、細い線で二つの名前が彫られている。「エミル」と「ドラン」。……街の鍛冶屋に、見せに行こう。", 150, False),
        ]),
    ])
    out["reunion"] = OrderedDict([
        ("_comment", "ドランがエミルの残響と再会し、過去を語る（12章のドラン「12日目 溶岩の工房でエミルの残響と再会し、過去を語る」・9章の"
                     "12階「ドランが過去を語り、『二人打ち』のクエストが始まる」）。街でエミルの金槌を見せた人（ch3/doran_follows）が、"
                     "結びの炉のそば（場所 bond_forge）に来ると流れる（本人だけ。一人一度）。ドランは役者（灯の転移で来た）。残響は ForgeService の置いたNPCの"
                     "まま（ドランに気づかず、同じ動きをくり返す）。過去は 0-A 8章のドランの過去【補完】のとおりで、足さない。"
                     "クエスト「二人打ち」（doran_twin_strike）を始める。物語フラグ ch3/doran_reunion。台詞は【補完】"),
        ("title", "二人打ち"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "bond_forge")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("day_min", 12), ("flags_all", [FOLLOWS]), ("flags_none", [REUNION])])),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "black"), ("ticks", 20)]),
            actor("doran", "amemaru:doran", (418.5, 41, 309.5), 150.0),
            OrderedDict([("type", "amemaru:camera"), ("look_at", OrderedDict([("anchor", "floor"),
                                                                             ("offset", [ECHO_POS[0], ECHO_POS[1] + 1.2, ECHO_POS[2]])])),
                         ("ticks", 20), ("wait", False)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "black"), ("to", "none"), ("ticks", 30)]),
            sub("ドラン「……ここか。結びの炉」", 100),
            OrderedDict([("type", "amemaru:actor_move"), ("id", "doran"),
                         ("to", OrderedDict([("anchor", "floor"), ("offset", [420.5, 41, 307.5])])), ("ticks", 40), ("wait", True)]),
            OrderedDict([("type", "amemaru:actor_look"), ("id", "doran"),
                         ("look_at", OrderedDict([("anchor", "floor"), ("offset", [ECHO_POS[0], ECHO_POS[1] + 1.5, ECHO_POS[2]])]))]),
            sub("ドラン「…………エミル」", 110),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.anvil.place"), ("volume", 0.5), ("pitch", 1.5)]),
            sub("影は振り向かない。小さな槌を振り下ろし、刻み、また振り下ろす。", 120),
            sub("ドラン「オレだ。ドランだ。……わかんねぇか。そうだろうな」", 120),
            OrderedDict([("type", "amemaru:actor_look"), ("id", "doran")]),
            sub("ドラン「……話しておく。20年前の話だ」", 100),
            sub("ドラン「オレとこいつは、ふたりで工房をやってた。オレが打って、こいつが魔力の回路を彫る。『二人打ち』だ」", 150),
            sub("ドラン「古代の技――『結びの鍛造』を、ふたりで再現しようとしてた。剣を一本、作りかけてたんだ」", 150),
            sub("ドラン「その途中で、こいつはロストに侵された。オレのことも、鍛冶のことも忘れて……塔へ消えた」", 150),
            sub("ドラン「剣は、今もオレの工房の奥にある。仕上げのひと打ちを残したまま、20年だ」", 140),
            sub("ドラン「……あと、ひと打ち、か。こいつは、まだ覚えてやがるんだな。打つ相手のことは、忘れちまったのに」", 150),
            sub("ドラン「相棒なんか持たなきゃ、こんな思いはしなかった。……そう思った夜が、何度もある」", 140),
            sub("ドラン「……だがな。鉄は嘘をつかねぇ。あいつと打った剣は、まだ半分、生きてる」", 140),
            sub("ドラン「あいつの剣を、仕上げてぇ。オレと二人打ちができる武器職人がいる。……おまえか、おまえの仲間の誰かだ」", 150),
            sub("ドラン「まずは、地金と炉心のかけらだ。この工房のものでなきゃ、あいつの回路は乗らねぇ」", 140),
            OrderedDict([("type", "amemaru:start_quest"), ("quest", "amemaru:doran_twin_strike")]),
            flags(REUNION),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "black"), ("ticks", 20)]),
            remove("doran"),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            OrderedDict([("type", "amemaru:fade"), ("from", "black"), ("to", "none"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            sub("ドランは、灯の転移で街へ戻っていった。……鍛鉄の地金と、炉心のかけらを集めて、ドランに届けよう。", 140, False),
        ]),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "12階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。目的を忘れて火を守りつづけた巨人の最期。"
                     "第3章の「過ち2」（工房が兵器づくりに使われた）の入り口。物語フラグ ch3/forgeheart_down（サーバー全体）。台詞は【補完】"),
        ("title", "炉心の巨人フォージハート"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "black"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "black"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "溶岩の工房　踏破"), ("subtitle", "第3章　灼熱の深層"), ("ticks", 110)]),
            sub("胸の炉心が、ひとつ大きく脈打って、静かに暗くなった。", 120),
            sub("開いた胸の扉の内側に、古い文字が刻まれている。「この火は、ふたりの職人のために」", 140),
            sub("……工房が剣ばかりを打つようになっても、この巨人は、火を守りつづけた。誰のための火だったのかも、忘れたまま。", 150),
            sub("大金床の間の北で、次の階への円が、赤く光りはじめた。", 110),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags("amemaru:ch3/forgeheart_down", server=True),
        ]),
    ])
    return out


# ================================================================ 12日目：ドランとエミルの残響（会話）

def dialogues():
    out = OrderedDict()
    out[("doran", "emil_hammer")] = OrderedDict([
        ("_comment", "12日目（day_min 12）に、エミルの金槌（ch3/emil_hammer）を持ってきた人がドランと話す。ドランは金槌を預かり（クエスト"
                     " emil_hammer の報告）、残響に会わせろと言う（ch3/doran_follows。次に結びの炉の間に入ると、再会の場面 floor12/reunion）。"
                     "過去は、まだここでは語らない（工房で、残響の前で語る）。台詞は【補完】"),
        ("npc", "amemaru:doran"),
        ("priority", 47),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 12), ("flags_all", [HAMMER]),
                                    ("flags_none", ["amemaru:story/doran_emil_hammer_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "おう、戻ったか。……おい。その手に持ってるのは、なんだ"),
                                ("choices", [
                                    choice("結びの炉の影が、置いていった", "s2"),
                                    choice("柄に、二つの名前が彫られている", "s2"),
                                ])])),
            ("s2", OrderedDict([("text", "……見せろ"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "……エミルの金槌だ。間違いねぇ。この柄の傷は、オレが若ぇころにつけたもんだ"), ("next", "s4")])),
            ("s4", OrderedDict([("text", "結びの炉のそばで、同じ動きをくり返す影、だと？ ……そいつは、何をしてた"),
                                ("choices", [
                                    choice("小さな槌で打って、彫刻刀で刻んでいた", "a1"),
                                    choice("「あと、ひと打ち」と言っていた", "a2"),
                                ])])),
            ("a1", OrderedDict([("text", "……打って、刻んで、また打つ。……あいつの手だ。あいつの手の動きだ"), ("next", "s5")])),
            ("a2", OrderedDict([("text", "…………あの野郎。20年たっても、まだそこで止まってやがるのか"), ("next", "s5")])),
            ("s5", OrderedDict([("text", "金槌は、オレが預かる。……それから、頼みがある"), ("next", "s6")])),
            ("s6", OrderedDict([("text", "オレを、結びの炉の間まで連れてけ。灯の転移なら、オレの足でも行ける。……会って、確かめてぇ"),
                                ("next", "s7")])),
            ("s7", OrderedDict([("text", "支度をしてくる。おまえが結びの炉の間に着いたら、オレもすぐ行く")])),
        ])),
        ("end_actions", [
            OrderedDict([("type", "amemaru:report_quest"), ("quest", "amemaru:emil_hammer")]),
            OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/doran_emil_hammer_seen", FOLLOWS])]),
        ]),
    ])
    out[("doran", "twin_strike_wait")] = OrderedDict([
        ("_comment", "クエスト「二人打ち」で、地金と炉心のかけらを届けたあと（ch3/twin_strike_ready）、剣の仕上げ（14日目。14階と一緒に作る）"
                     "までの間のドラン。台詞は【補完】。12月20日：この間も、最後に作業を頼める（いつもの会話の代わりに出るため）"),
        ("npc", "amemaru:doran"),
        ("priority", 44),
        ("conditions", OrderedDict([("opening", 2), ("flags_all", [TWIN_READY]), ("flags_none", [TWIN_DONE])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "地金と炉心のかけら、たしかに受け取った。……あとは、オレの腕だ"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "あいつの彫った線を、もう一度なぞれるようになるまで、少しだけ時間をくれ。剣の仕上げは、そのときだ"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("text", "鉄は嘘をつかねぇ。……オレも、もう逃げねぇよ"), ("choices", [
                OrderedDict([("text", "作業を頼みたい"), ("next", "end"),
                             ("actions", [OrderedDict([("type", "amemaru:open_workshop"), ("workshop", "weapon")])])]),
                OrderedDict([("text", "またな"), ("next", "end")]),
            ])])),
        ])),
    ])
    out[("echo_emil", "murmur")] = OrderedDict([
        ("_comment", "12階の結びの炉のそばの、エミルの残響に話しかけたとき。残響は話しかけた人に気づかず、同じ言葉をくり返す。台詞は【補完】"),
        ("npc", "amemaru:echo_emil"),
        ("priority", 10),
        ("conditions", OrderedDict()),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "……あと、ひと打ち"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "……回路が、つながらない。……打つ手が、もうひとつ……"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "……あと、ひと打ち。……あと、ひと打ち")])),
        ])),
    ])
    return out


# ================================================================ クエスト

def quests():
    out = OrderedDict()
    out["emil_hammer"] = OrderedDict([
        ("_comment", "12日目（12階）：結びの炉で、エミルの残響が置いていった金槌を、ドランに見せる（結びの炉を鍛え上げると始まる。"
                     "ドランの会話で報告）【補完】"),
        ("name", "エミルの金槌"),
        ("kind", "story"),
        ("giver", "amemaru:doran"),
        ("report", "amemaru:doran"),
        ("board", False),
        ("description", "12階の結びの炉のそばで、影が小さな金槌を置いていった。柄には「エミル」と「ドラン」の名前。"
                        "街の武器工房のドランに見せよう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "collect"), ("item", "amemaru:emil_hammer"), ("count", 1), ("consume", True),
                                     ("label", "エミルの金槌をドランに見せる")])]),
        ("rewards", OrderedDict([("knots", 400), ("exp", 600), ("affinity", OrderedDict([("amemaru:doran", 20)])),
                                 ("flags", ["amemaru:story/emil_hammer_reported"])])),
        ("order", 150),
    ])
    out["doran_twin_strike"] = OrderedDict([
        ("_comment", "12日目（12階）：ドランがエミルの残響と再会し、過去を語ったあとに始まる「二人打ち」（Phase 0-A 9章の12階「『二人打ち』の"
                     "クエストが始まる」）。未完の剣の仕上げに要る、12階の地金と炉心のかけらを届ける。剣を二人打ちで仕上げるのは14日目"
                     "（12章のドラン。14階と一緒に作る）。届けると ch3/twin_strike_ready【補完】"),
        ("name", "二人打ち"),
        ("kind", "story"),
        ("giver", "amemaru:doran"),
        ("report", "amemaru:doran"),
        ("board", False),
        ("description", "ドランは20年前、相棒のエミルと「二人打ち」で剣を作りかけていた。その剣を仕上げるために、12階の鍛鉄の地金と"
                        "炉心のかけらを集めて、ドランに届けよう。"),
        ("requires", OrderedDict()),
        ("objectives", [
            OrderedDict([("type", "collect"), ("item", "amemaru:forged_ingot"), ("count", 5), ("consume", True),
                         ("label", "鍛鉄の地金を5つ届ける")]),
            OrderedDict([("type", "collect"), ("item", "amemaru:forge_heart_shard"), ("count", 1), ("consume", True),
                         ("label", "炉心のかけらを1つ届ける")]),
        ]),
        ("rewards", OrderedDict([("knots", 900), ("exp", 1400), ("affinity", OrderedDict([("amemaru:doran", 30)])),
                                 ("flags", [TWIN_READY])])),
        ("order", 151),
    ])
    return out


def echo_npc():
    return OrderedDict([
        ("_comment", "12階の結びの炉のそばの、エミルの残響（Phase 0-A 9章の12階「同じ動きを繰り返すエミルの残響」・8章のドランの過去の"
                     "「彫金師エミル・カーヴァー」【補完】）。街には立たない（home がない）。tower/forge/ForgeService が、結びの炉の金床の"
                     "東どなり（floors/floor12.json の forge.furnaces の bond の echo）に置く。立体のモデルの idle は、槌と彫刻刀の同じ動きの"
                     "くり返し（tools/artgen/make_npc_models.py の echo_emil・npc_anims.py）。頭の骨は人の方を向かない（head_e）"),
        ("name", "エミルの残響"),
        ("title", "彫金師の残響"),
        ("skin", "amemaru:textures/entity/npc/echo_emil.png"),
        ("slim", False),
        ("model", "amemaru:npc/echo_emil"),
        ("model_scale", 1.0),
        ("portrait_y", 1.3),
        ("talk_range", 4),
    ])


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("forged_ingot", ("鍛鉄の地金", "uncommon",
                      "工房の炉で鍛えられた鉄の地金。叩くと、澄んだ高い音がする。12階の装備とアクセサリーの材料になる。")),
    ("hammer_pin", ("槌の留め金", "common",
                    "自動槌の腕をつないでいた、太い真鍮の留め金。何万回もの打撃に耐え、角がまるくすり減っている。12階の装備とアクセサリーの材料になる。")),
    ("molten_drop", ("溶鉄のしずく", "common",
                     "溶鉄スライムのかけら。冷えて固まっても、芯にはまだ赤い光が残っている。12階の装備とアクセサリーの材料になる。")),
    ("mold_shard", ("鋳型のかけら", "common",
                    "鋳型の騎士を鋳た鋳型のかけら。内側に、騎士の鎧の模様が逆さに刻まれている。12階の装備とアクセサリーの材料になる。")),
    ("spark_ember", ("火花の結晶", "common",
                     "火花の精が消えたあとに残る、小さな結晶。手のひらの上で、ときどきぱちりと爆ぜる。12階の装備とアクセサリーの材料になる。")),
    ("hound_fang", ("番犬の灼牙", "common",
                    "炉の番犬の牙。赤く焼けた鋼でできていて、冷めてもほんのり温かい。12階の装備とアクセサリーの材料になる。")),
    ("coolant_gel", ("冷却材のゲル", "uncommon",
                     "冷却塔の管を流れていた、青く冷たいゲル。触れると、指先がしびれるほど冷たい。12階の装備とアクセサリーの材料になる。")),
    ("forge_heart_shard", ("炉心のかけら", "rare",
                           "工房の炉心からこぼれた、脈打つ金色のかけら。工房じゅうの炉の火は、ここから分けられていた。"
                           "12階の名のある魔物とボスが持つ。12階の装備の材料になる。")),
    ("emil_hammer", ("エミルの金槌", "rare",
                     "結びの炉のそばで、影が置いていった小さな彫金の金槌。柄に、細い線で「エミル」と「ドラン」の名前が彫られている。"
                     "街の武器工房のドランに見せよう。")),
])

# 物語の品（店では売り買いしない）
KEY_ITEMS = ("emil_hammer",)

PRICES = OrderedDict([("amemaru:forged_ingot", 110), ("amemaru:hammer_pin", 60), ("amemaru:molten_drop", 60), ("amemaru:mold_shard", 55),
                      ("amemaru:spark_ember", 55), ("amemaru:hound_fang", 60), ("amemaru:coolant_gel", 130),
                      ("amemaru:forge_heart_shard", 1250)])


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.ore_cart"] = OrderedDict([
    ("entity.amemaru.auto_hammer", "自動槌"), ("entity.amemaru.molten_slime", "溶鉄スライム"),
    ("entity.amemaru.mold_knight", "鋳型の騎士"), ("entity.amemaru.spark_sprite", "火花の精"),
    ("entity.amemaru.forge_hound", "炉の番犬"), ("entity.amemaru.forgeheart", "炉心の巨人フォージハート"),
    ("entity.amemaru.coolant_flask", "冷却材の瓶"),
])
LANG_AFTER["item.amemaru.grand_borer_spawn_egg"] = OrderedDict([
    ("item.amemaru.auto_hammer_spawn_egg", "自動槌のスポーンエッグ"), ("item.amemaru.molten_slime_spawn_egg", "溶鉄スライムのスポーンエッグ"),
    ("item.amemaru.mold_knight_spawn_egg", "鋳型の騎士のスポーンエッグ"), ("item.amemaru.spark_sprite_spawn_egg", "火花の精のスポーンエッグ"),
    ("item.amemaru.forge_hound_spawn_egg", "炉の番犬のスポーンエッグ"),
    ("item.amemaru.forgeheart_spawn_egg", "炉心の巨人フォージハートのスポーンエッグ"),
    ("item.amemaru.coolant_flask", "冷却材の瓶"),
    ("item.amemaru.coolant_flask.desc", "右クリックで投げる。割れると、まわりの人の熱を冷まし、溶鉄スライムを固め、火花の精を消す。"
                                        "炉心の巨人の燃える鎧に当てると、その鎧が冷える"),
])
LANG_AFTER["block.amemaru.molten_rock"] = OrderedDict([
    ("block.amemaru.conveyor_belt", "運搬帯"), ("block.amemaru.coolant_tank", "冷却材のタンク"),
    ("block.amemaru.coolant_valve", "冷却の弁"), ("block.amemaru.forge_bellows", "炉のふいご"), ("block.amemaru.forge_anvil", "炉の金床"),
])
LANG_AFTER["boss.amemaru.grand_borer.burning"] = OrderedDict([
    ("boss.amemaru.intro.forgeheart", "第12階層「溶岩の工房」　大金床の間"),
    ("cast.amemaru.forgeheart.hammer", "大槌（前の扇）"),
    ("cast.amemaru.forgeheart.sweep", "なぎ払い（広い扇。吹き飛ばす）"),
    ("cast.amemaru.forgeheart.stomp", "踏みつけ（まわりの円）"),
    ("cast.amemaru.forgeheart.slag", "溶滓の雨（みんなの足もと）"),
    ("cast.amemaru.forgeheart.rhythm", "大金床の律動（波の拍に合わせて跳べ）"),
    ("cast.amemaru.forgeheart.flare", "炉の火柱（みんなの足もと）"),
    ("cast.amemaru.forgeheart.meltdown", "炉心の暴走（冷却材のタンクのそばへ！）"),
    ("cast.amemaru.forgeheart.stagger", "よろめいている"),
    ("cast.amemaru.forgeheart.volley", "火の粉の雨（全員の足もと）"),
    ("cast.amemaru.forgeheart.nova_out", "炉の熱波 ― 巨人から離れろ"),
    ("cast.amemaru.forgeheart.nova_safe", "冷却の霧 ― 金の円へ"),
    ("status.amemaru.forgeheart.plates_4", "燃える鎧 4つ ― 冷却材のタンクで瓶を汲み、赤く光る鎧に当てて冷やそう"),
    ("status.amemaru.forgeheart.plates_3", "燃える鎧 3つ ― 冷却材の瓶を当てて冷やそう"),
    ("status.amemaru.forgeheart.plates_2", "燃える鎧 2つ ― 冷却材の瓶を当てて冷やそう"),
    ("status.amemaru.forgeheart.plates_1", "燃える鎧 1つ ― あと1つで、胸の炉心が開く"),
    ("status.amemaru.forgeheart.plates_0", "燃える鎧 0"),
    ("status.amemaru.forgeheart.open_core", "炉心が開いた！ ふたりで同時に、正面から炉心を打て（双打。あと %1$s 秒）"),
    ("status.amemaru.forgeheart.open_cracked", "炉心にひびが入った！ 攻めどき（あと %1$s 秒）"),
    ("status.amemaru.forgeheart.tanks_empty", "タンクが空だ ― 東と西の冷却の弁を、それぞれ誰かが押さえて満たそう"),
    ("status.amemaru.forgeheart.valves", "冷却材が満ちていく……（あと %1$s 秒）"),
    ("status.amemaru.forgeheart.meltdown", "炉心の暴走 ― 冷却材のタンクのそばへ！ 大きく削れば止まる（あと %1$s 秒）"),
    ("status.amemaru.forgeheart.open_meltdown", "暴走が止まった！ 巨人が膝をついている。攻めどき（あと %1$s 秒）"),
    ("boss.amemaru.forgeheart.line.start", "巨人の胸の奥で、炉心がごうと燃え上がった。四つの鎧が、赤く光りはじめる"),
    ("boss.amemaru.forgeheart.line.phase2", "大金床が、ひとりでに鳴りはじめた。……冷却材のタンクの管が、音を立てて干上がっていく"),
    ("boss.amemaru.forgeheart.line.phase3", "炉の暴走。北の双つの炉が、天井まで火を噴き上げた"),
    ("boss.amemaru.forgeheart.line.core", "鎧がすべて冷えた！ 胸の扉が開き、炉心がむき出しになる"),
    ("boss.amemaru.forgeheart.line.cracked", "ふたつの打撃が重なった。炉心に、ひびが走る！"),
    ("boss.amemaru.forgeheart.line.meltdown", "炉心が、甲高い音を立てはじめた。……暴走する！"),
    ("boss.amemaru.forgeheart.line.defeat", "炉心の火が、静かに小さくなっていく。最後に、金床を打つような澄んだ音が、一度だけ響いた"),
    ("boss.amemaru.forgeheart.tip.plates", "燃える鎧：熱い間は、攻撃がほとんど通らない。大金床の間の四隅の冷却材のタンクを右クリックして瓶を"
                                          "汲み、投げて鎧に当てよう。当たった所にいちばん近い鎧が冷える"),
    ("boss.amemaru.forgeheart.tip.cooled", "鎧が冷えた！ 4つ全部を冷やすと、胸の炉心が開く"),
    ("boss.amemaru.forgeheart.tip.twin", "双打：炉心は、別のふたりが同時に（1秒のうちに）正面から打たないと割れない。声をかけ合って打とう"
                                        "（ひとりのときは、すばやく2回打てばよい）"),
    ("boss.amemaru.forgeheart.tip.cracked", "炉心にひびが入っている間は、受けるダメージがとても多い。長い詠唱も、いまのうちに"),
    ("boss.amemaru.forgeheart.tip.rhythm", "大金床の律動：大金床から、拍ごとに衝撃の波が広がる。波が足もとに来たら跳ぶか、輪の外にいよう"),
    ("boss.amemaru.forgeheart.tip.valves", "タンクが空になった！ 大金床の間の東と西にある冷却の弁を、それぞれ誰かが押さえつづける"
                                          "（右クリックを続ける）と、タンクが満ちる。ほかの人は巨人を引きつけよう"),
    ("boss.amemaru.forgeheart.tip.final", "炉の暴走：大金床の間が熱くなり、炉の火柱が降る。炉心は、開いている間に双打を2回そろえないと割れない"),
    ("boss.amemaru.forgeheart.tip.meltdown", "炉心の暴走：炉心が長く割れないと、炉心が暴走する。冷却材のタンクのそばへ逃げるか、大きく削って止めよう"),
    ("boss.amemaru.forgeheart.plate_cooled", "燃える鎧が冷えた！（残り %s）"),
    ("boss.amemaru.forgeheart.plates_hot", "胸の扉が閉じた。鎧が、また赤く燃えはじめる"),
    ("boss.amemaru.forgeheart.twin_more", "双打！ 炉心が揺らいだ（%s/%s）。もうひと組！"),
    ("boss.amemaru.forgeheart.rhythm_warn", "大金床が鳴る！ 波の拍に合わせて跳べ"),
    ("boss.amemaru.forgeheart.tanks_full", "冷却材のタンクが満ちた！"),
    ("boss.amemaru.forgeheart.meltdown_broken", "炉心の暴走を崩した！"),
])
LANG_AFTER["message.amemaru.drill_golem.foreman_last"] = OrderedDict([
    ("message.amemaru.forge.already", "%sの鍵は、もう鍛え上がっている（この日のうちは、開いたまま）"),
    ("message.amemaru.forge.auto_bellows", "ひとりのときは、古い自動のふいごが動く。金床を、拍に合わせて打とう"),
    ("message.amemaru.forge.good", "拍がそろった！（%s/%s）"),
    ("message.amemaru.forge.miss", "拍が外れた……鍵が少し冷めた（%s/%s）"),
    ("message.amemaru.forge.forged", "%sで、鍵が鍛え上がった！"),
    ("message.amemaru.forge.cooled", "%sの火が落ち、鍵が冷めてしまった……"),
    ("message.amemaru.coolant.empty", "タンクは空だ。少し待つと、冷却材が満ちてくる"),
    ("message.amemaru.mold_knight.mold", "鋳型の騎士が鋳型に戻った！ 鋳直される前に、鋳型を%s回打って砕け"),
    ("message.amemaru.mold_knight.shattered", "鋳型ごと砕いた！"),
    ("message.amemaru.molten_slime.hardened", "溶鉄スライムが冷えて固まった！"),
])
LANG_AFTER["message.amemaru.seal.tracks"] = OrderedDict([
    ("message.amemaru.seal.forge", "封印は、まだ閉じている。西の炉と東の炉で鍵を鍛え、結びの炉の間の大扉を開けよう（%s/%s）"),
])
LANG_AFTER["hud.amemaru.tracks.closed"] = OrderedDict([
    ("hud.amemaru.forge.head", "%s"),
    ("hud.amemaru.forge.forged", "鍵が鍛え上がった！"),
    ("hud.amemaru.forge.good", "そろった！"),
    ("hud.amemaru.forge.miss", "外れた……"),
    ("hud.amemaru.forge.solo", "ふいごはひとりでに動く。光の玉が右のはしに着く瞬間に、金床を打とう"),
    ("hud.amemaru.forge.hint", "光の玉が右のはしに着く瞬間に、ふいごと金床を同時に打とう"),
    ("hud.amemaru.forge.hint_smith", "工房の職人の手：拍の幅が広い。光の玉が右のはしに着く瞬間に打とう"),
])
LANG_AFTER["commands.amemaru.floor.heat_set"] = OrderedDict([
    ("commands.amemaru.floor.forge_solved", "%s階の双つの炉の鍵を、鍛え上げたことにしました（%s/%s）"),
    ("commands.amemaru.floor.forge_reset", "双つの炉を、朝のようすに戻しました（扉も閉じます）"),
    ("commands.amemaru.floor.no_forge", "%s階には、双つの炉がありません"),
    ("commands.amemaru.floor.no_furnace", "炉「%s」が見つかりません"),
    ("commands.amemaru.floor.furnace_forged", "炉「%s」の鍵を、鍛え上げたことにしました"),
])
LANG_AFTER["commands.amemaru.solo.part.tracks"] = OrderedDict([
    ("commands.amemaru.solo.part.forge", "双つの炉"),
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
        texts.append(data["description"])
    for t in texts:
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))


def merge_lang():
    LANG_AFTER["item.amemaru.magma_core.desc"] = item_lang()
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
    for egg in ("auto_hammer", "molten_slime", "mold_knight", "spark_sprite", "forge_hound", "forgeheart"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor12_forge.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor12_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor12_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor12_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor12", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    for name, data in quests().items():
        write(os.path.join(DEFS, "quests", name + ".json"), data)
    write(os.path.join(DEFS, "npcs", "echo_emil.json"), echo_npc())
    merge_item_types()
    merge_prices()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "quests", len(quests()), "items",
          len(MATERIALS))


if __name__ == "__main__":
    main()
