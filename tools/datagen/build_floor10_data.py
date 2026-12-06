"""10階「忘却の玉座」のデータ（敵・落とし物・宝箱・物語・10日目の会話・古代記録・素材・温もりの灯・イゼルナの雫・言葉）を書き出す
（11月30日。Phase 8 その9）。

  python3 tools/mapgen/build_floor10.py        # 先に floors/floor10.json を作る
  python3 tools/datagen/build_floor10_data.py
  python3 tools/datagen/add_party_attacks.py   # 女王の全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の10階（確定）：永遠のオーロラの下、氷の玉座の間。記憶の欠片が宙を漂う。雑魚は忘却の侍従・氷華のつぼみ（時間で爆発）・
記憶喰い（倒されると周囲のプレイヤーの強化を消す）。ボスは忘却の女王（10章。章ボス・レイド最大18人）。ギミックは違うパーティの
メンバー同士で「記憶の灯」に一緒に立つ（混成チーム）。古代記録「NULLの通信記録」（records/f10_null_signal.json。NULLの名前が初めて
出る）。物語は10日目：凍った記憶が解け、街の人々の記憶が戻る（物語フラグ ch2/queen_down。サーバー全体）。ロストの侵食：階層そのものが
ロストの塊。22章：9階の女王の書簡3通を女王を倒す前に玉座へ届けた人に、ユニーク「イゼルナの雫」。ボスのレア（20章）の女王シリーズ
（職業ごと）は tools/datagen/build_gear_queen.py（11月30日）。10階のアクセサリーと名のある魔物のレアのお守りは
tools/datagen/build_floor_accessories.py（11月30日）。数値・台詞・素材・名のある魔物は【補完】。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

FLOOR = 10
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")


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


FRUITS = [{"item": "amemaru:crystal_fruit_white", "chance": 0.6}, {"item": "amemaru:crystal_fruit_violet", "chance": 0.3}]
CROWN = [{"item": "amemaru:crown_shard", "chance": 0.8}]

ATTENDANT_SKILLS = OrderedDict([
    ("lantern", {"power": 1.1, "windup": 0.8, "cooldown": 2.6, "range": 2.6, "angle": 100}),
    ("bow", {"power": 0.8, "windup": 1.1, "cooldown": 9.0, "range": 4.0, "angle": 70}),
])

ENEMIES = OrderedDict()
ENEMIES["forgotten_attendant"] = enemy(
    "忘却の侍従（10階の雑魚。Phase 0-A 9章の10階）。女王に仕えつづける侍従の残響（enemy/throne/ForgottenAttendant.java）。手燭の一振り"
    "（lantern。前の扇。凍える）と、忘却の礼（bow。前の細い扇。当たるとロスト状態「忘却」：behavior.forget_seconds 秒、スキル枠をひとつ"
    "忘れる。仲間のそばでしゃがんで3秒の結び直しか、ヒーラーのほどく技で思い出す。女王の忘却の刻印の予習）。数値は【補完】",
    "忘却の侍従", 42,
    "白と銀のお仕着せの、侍従の残響。手に、消えかけた銀の手燭。来る人ごとに、うやうやしく礼をして、ささやく。"
    "――お忘れなさいませ。陛下が、そうお望みです。",
    st(3000, 262, 26, 0.24, 24, 12), 86, ATTENDANT_SKILLS, OrderedDict([("forget_seconds", 6.0)]),
    "forgotten_attendant", FRUITS + CROWN)
ENEMIES["forgotten_attendant_head"] = enemy(
    "侍従長（10階の名のある魔物。侍従の回廊の北の庭の宝箱の守り手）。忘却の侍従の長。凍てつく抱擁（embrace：ひとりの足もとに印。"
    "そこにいた人を氷像にする。seconds 秒で砕けて最大HPの shatter を受ける。庭の温もりの灯の台から灯を運んで溶かす。女王の第2段階の予習）。"
    "ひとりで戦っているときは solo_seconds 秒で、砕けても solo_shatter。忘却の礼が長い。数値は【補完】",
    "侍従長", 45,
    "女王の衣を預かる、背の高い侍従長の残響。銀の燭台を三つ束ねた大きな手燭。両腕を広げて、迷いこんだ人を抱きしめる。"
    "――寒くはございませんか。すぐに、何も感じなくなりますゆえ。",
    st(26000, 280, 30, 0.25, 28, 16), 680,
    OrderedDict([
        ("lantern", {"power": 1.3, "windup": 0.8, "cooldown": 2.4, "range": 3.0, "angle": 110}),
        ("bow", {"power": 0.9, "windup": 1.0, "cooldown": 8.0, "range": 4.5, "angle": 80}),
        ("embrace", {"power": 0.0, "windup": 1.8, "cooldown": 16.0, "range": 14.0, "radius": 1.8, "seconds": 15.0, "solo_seconds": 4.0,
                     "shatter": 0.45, "solo_shatter": 0.15}),
    ]),
    OrderedDict([("forget_seconds", 8.0), ("scale", 1.3)]),
    "forgotten_attendant", [{"item": "amemaru:crown_shard", "chance": 40.0}, {"item": "amemaru:attendant_cord", "chance": 60.0},
                            {"item": "amemaru:everlit_wick", "chance": 5.0},
                            {"item": "amemaru:crystal_fruit_violet", "chance": 6.0}], model="amemaru:forgotten_attendant")
ENEMIES["forgotten_queen_attendant"] = enemy(
    "女王の侍従（10階のボス、忘却の女王が呼ぶ。見た目は忘却の侍従。enemy/boss/ForgottenQueen.java の attendants）。図鑑には出さず、"
    "落とし物もない。数値は【補完】",
    "女王の侍従", 45,
    "女王の呼び声に、玉座の間のふちの氷から現れた侍従の残響。",
    st(9000, 250, 26, 0.25, 48, 32), 0, ATTENDANT_SKILLS, OrderedDict([("forget_seconds", 6.0)]),
    None, [], model="amemaru:forgotten_attendant", bestiary=False)
ENEMIES["ice_bud"] = enemy(
    "氷華のつぼみ（10階の雑魚。Phase 0-A 9章の10階「氷華のつぼみ（時間で爆発）」。enemy/throne/IceBud.java）。動かない。人が近づくと"
    "（behavior.wake_range）ひらきはじめ、bloom.windup 秒でひらききると弾ける（円 bloom.range。凍えが2つ。弾けたつぼみは消え、落とし物は"
    "ない）。ひらききる前に倒せば弾けない。弾けると、まわり（chain_range）の眠っているつぼみが chain_windup 秒でひらく。数値は【補完】",
    "氷華のつぼみ", 41,
    "庭の雪から伸びた、氷の花のつぼみ。花びらの奥で、閉じこめられた光が脈を打つ。近づく足音に合わせて、ゆっくりとひらいていく。",
    st(1100, 270, 10, 0.0, 16, 0), 60,
    OrderedDict([("bloom", {"power": 1.6, "windup": 4.0, "cooldown": 0.0, "range": 3.5})]),
    OrderedDict([("wake_range", 5.5), ("chain_range", 5.0), ("chain_windup", 1.5), ("close_seconds", 6.0)]),
    "ice_bud", FRUITS + [{"item": "amemaru:crown_shard", "chance": 0.4}])
ENEMIES["memory_eater"] = enemy(
    "記憶喰い（10階の雑魚。Phase 0-A 9章の10階「記憶喰い（倒されると周囲のプレイヤーの強化を消す）」。enemy/throne/MemoryEater.java）。"
    "噛みつき（bite。連携支援と障壁を食べる。食べるたびに eat_power 強くなる。eat_max まで）。倒されると弾け、まわり（burst_radius）の"
    "人の強化をすべて消す。HPが swell を切ると腹がふくらみ、弾ける範囲の白い輪が見える。数値は【補完】",
    "記憶喰い", 42,
    "白く透きとおった、ふくらんだ体に大きな口。腹の中で、食べた記憶の欠片が光っている。倒すと、腹の中の光がまわりへ弾ける。"
    "――そのとき、近くにいた人の「強さ」も、いっしょに食べられてしまう。",
    st(2400, 248, 14, 0.27, 24, 12), 80,
    OrderedDict([("bite", {"power": 1.0, "windup": 0.7, "cooldown": 2.2, "range": 2.4, "angle": 90})]),
    OrderedDict([("burst_radius", 5.0), ("swell", 0.3), ("eat_power", 0.1), ("eat_max", 5.0)]),
    "memory_eater", FRUITS + CROWN, lost=True)
ENEMIES["memory_eater_glutton"] = enemy(
    "大食らい（10階の名のある魔物。記憶喰いの洞のまん中の宝箱の守り手）。大きな記憶喰い。吸いこみ（gulp：まわり range の人を口へ"
    "引き寄せる。しゃがんでいると引き寄せられない。口の前の人を噛む）。弾ける範囲が広い（burst_radius）。数値は【補完】",
    "大食らい", 45,
    "洞いっぱいにふくらんだ記憶喰い。腹の中で、何百もの記憶の欠片が渦を巻いている。息を吸いこむと、洞の空気ごと、あたりの人が"
    "口へ引き寄せられる。",
    st(24000, 270, 18, 0.26, 28, 16), 640,
    OrderedDict([
        ("bite", {"power": 1.2, "windup": 0.7, "cooldown": 2.0, "range": 3.2, "angle": 110}),
        ("gulp", {"power": 1.4, "windup": 2.0, "cooldown": 12.0, "range": 8.0, "pull": 0.12, "bite_range": 3.0}),
    ]),
    OrderedDict([("burst_radius", 9.0), ("swell", 0.3), ("eat_power", 0.12), ("eat_max", 6.0), ("scale", 1.6)]),
    "memory_eater", [{"item": "amemaru:crown_shard", "chance": 40.0}, {"item": "amemaru:memory_shard", "chance": 60.0},
                     {"item": "amemaru:glutton_stone", "chance": 5.0},
                     {"item": "amemaru:crystal_fruit_crimson", "chance": 6.0}], model="amemaru:memory_eater", lost=True)
ENEMIES["memory_eater_carrier"] = enemy(
    "冠のかけらを抱えた記憶喰い（11月30日。10階の追跡のできごと【提案】）。記憶喰いの見た目を借りる。だれも襲わない（attack 0・"
    "aggro_range 0・技なし）。人が気づく距離に入るか傷つくと、記憶喰いの洞のねぐらへ漂って逃げ、ときどき止まって冠のかけらを抱え直す。"
    "巣に着く前に倒すと、ごほうび（倒されて弾けても、まわりの強化は消える）。数値は【補完】",
    "冠のかけらを抱えた記憶喰い", 42,
    "女王の冠から欠け落ちたかけらを、腹にしまいこんで漂う記憶喰い。かけらの中に、小さな人影が見える。",
    st(2400, 0, 14, 0.3, 18, 0), 55, OrderedDict(),
    OrderedDict([("burst_radius", 4.0), ("swell", 0.3), ("scale", 1.1)]),
    "memory_eater", [{"item": "amemaru:crystal_fruit_white", "chance": 3.0}], model="amemaru:memory_eater", bestiary=False)


def queen_rare():
    # 11月30日：女王シリーズ（10階のレア。職業ごと。武器4%・防具は各3%。自分の今の戦闘職の品だけ。tools/datagen/build_gear_queen.py）
    import build_gear_queen
    return build_gear_queen.rare_drops() + [{"item": "amemaru:crown_shard", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_violet", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 15, "pity": False}]


ENEMIES["forgotten_queen"] = enemy(
    "10階のボス、忘却の女王（Phase 0-A 10章。章ボス・レイド最大18人。enemy/boss/ForgottenQueen.java）。11月30日の基準"
    "（docs/boss_standard.md）で作った。技：fan（氷の扇。通常攻撃）・lance（予兆つきの氷槍。帯の上の氷像は割れる）・blizzard（吹雪。"
    "仲間のそば huddle・温もりの灯の台のそば fire では sheltered 倍で凍えない。冠が輝いていると glow 倍）・mark（忘却の刻印。"
    "1+参加者/per 人、max まで。seconds 秒スキル枠をひとつ忘れる）・roll（雪の名簿。パーティごとにひとりの名を消そうとする。windup 秒の"
    "うちに同じパーティの仲間が range の中へ来れば守れる。守れないと忘却 forget_seconds 秒とひと突き）・shards（記憶の欠片。range より"
    "遠くに after 秒いる人へ）・prayer（冠の祈り。崩せる構え。最大HPの break_ratio を削るか、よろめきで崩れて open_seconds 秒の"
    "攻めどき open_taken 倍。崩せないと冠が輝いて heal を戻す）・freeze（凍らせてあげる。第2段階から。count+参加者/per 人を seconds 秒の"
    "氷像に。砕けるとダウン。ひとりなら solo_seconds 秒・solo_shatter）・oblivion（全忘却。第3段階。windup 秒、玉座の前の4つの記憶の灯。"
    "外の人は power と fail_seconds 秒の全忘却。砕けた氷像ひとつごとに per_shatter 秒長くかかる（shatter_max まで）。灯が人数に足り、"
    "success_ratio の人が耐えると冠が砕ける：weakened.taken＋溶かした氷像ごとに per_thaw 倍、技の間 weakened.pace 倍）・attendants"
    "（女王の侍従。count+参加者/per 体、max まで）・share（レイドの分かち合い「女王の裁き」）。段階の変わり目（雪解けの刻）でダウンした人は"
    "revive_hp% で起きる。22章：書簡3通が玉座に届くと letters_seconds 秒手が止まる（一度だけ）。数値は【補完】",
    "忘却の女王", 47,
    "氷の玉座と溶けあった、長いドレスの女王。顔は美しく、目だけが白く空白。冠は記憶の結晶で、中に小さな人影が閉じこめられている。"
    "背には、永遠のオーロラ。――忘れなさい。そうすれば、もう痛くない。",
    st(300000, 268, 26, 0.18, 64, 48), 6000,
    OrderedDict([
        ("fan", {"power": 1.2, "windup": 1.0, "anim_windup": 0.9, "cooldown": 4.0, "range": 7.0, "angle": 100}),
        ("lance", {"power": 1.6, "windup": 1.8, "anim_windup": 1.5, "cooldown": 11.0, "range": 30.0, "width": 2.6, "lines": 2, "per": 6,
                   "max_lines": 5, "break_damage": 0.25, "first": 8.0}),
        ("blizzard", {"power": 0.55, "windup": 2.2, "anim_windup": 2.0, "cooldown": 26.0, "range": 0.0, "pulses": 3, "huddle": 4.0,
                      "fire": 4.0, "sheltered": 0.5, "glow": 1.5, "first": 16.0}),
        ("mark", {"power": 0.0, "windup": 1.2, "anim_windup": 1.2, "cooldown": 20.0, "range": 40.0, "per": 5, "max": 4, "seconds": 15.0,
                  "first": 12.0}),
        ("roll", {"power": 1.2, "windup": 5.0, "anim_windup": 1.0, "cooldown": 38.0, "range": 4.0, "forget_seconds": 18.0, "first": 24.0}),
        ("shards", {"power": 1.0, "windup": 1.5, "cooldown": 0.0, "range": 26.0, "after": 8.0, "radius": 2.2}),
        ("prayer", {"power": 0.0, "windup": 4.0, "anim_windup": 4.0, "cooldown": 34.0, "range": 0.0, "break_ratio": 0.02,
                    "open_seconds": 6.0, "open_taken": 1.3, "heal": 0.02, "letters_seconds": 4.0, "first": 30.0}),
        ("freeze", {"power": 0.0, "windup": 2.5, "anim_windup": 2.0, "cooldown": 40.0, "range": 0.0, "count": 3, "per": 8, "max": 5,
                    "seconds": 20.0, "solo_seconds": 5.0, "solo_shatter": 0.25, "first": 4.0}),
        ("oblivion", {"power": 2.6, "windup": 10.0, "anim_windup": 10.0, "cooldown": 60.0, "range": 4.0, "shatter_max": 3,
                      "per_shatter": 1.0, "fail_seconds": 12.0, "success_ratio": 0.75, "crown_open": 8.0, "revive_hp": 30.0}),
        ("attendants", {"power": 0.0, "windup": 1.5, "anim_windup": 1.5, "cooldown": 45.0, "range": 0.0, "count": 1, "per": 6, "max": 4,
                        "first": 20.0}),
        ("weakened", {"power": 0.0, "windup": 0.0, "cooldown": 0.0, "range": 0.0, "taken": 1.25, "per_thaw": 0.05, "pace": 1.15}),
        ("share", {"power": 260.0, "windup": 3.0, "cooldown": 50.0, "range": 4.5, "first": 40.0}),
    ]),
    OrderedDict([("hp_bars", 5)]),
    "forgotten_queen", queen_rare(), pity=True, raid=True)

LOOT = {
    "forgotten_attendant": [pool("amemaru:attendant_cord", 0.6), pool("amemaru:aurora_ice", 0.25)],
    "ice_bud": [pool("amemaru:bud_petal", 0.65), pool("amemaru:aurora_ice", 0.2)],
    "memory_eater": [pool("amemaru:memory_shard", 0.6), pool("amemaru:aurora_ice", 0.2), pool("amemaru:echo_fragment", 0.1)],
    "forgotten_queen": [pool("amemaru:aurora_ice", None, 4, 6), pool("amemaru:crown_shard", None, 1, 2), pool("amemaru:memory_shard", None, 2, 4),
                        pool("amemaru:bud_petal", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2), pool("amemaru:clear_echo", 0.5)],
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


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:aurora_ice", 14, 1, 3), e("amemaru:attendant_cord", 12, 1, 3), e("amemaru:bud_petal", 12, 1, 3),
                         e("amemaru:memory_shard", 12, 1, 3), e("amemaru:castle_ice", 8, 1, 2), e("amemaru:frost_silver", 9, 1, 2),
                         e("amemaru:knot_cord", 9, 1, 2), e("amemaru:polishing_powder", 8, 1, 3), e("minecraft:bread", 6, 1, 3),
                         e("amemaru:echo_fragment", 5)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.14}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_violet", "weight": 2},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_crimson", "weight": 1}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.15}]},
        ],
    }


# 10階のアクセサリー（11月30日。tools/datagen/build_floor_accessories.py。それまでは9階の品が選ぶ宝箱・奥の宝箱に入っていた）
F10_ACCESSORIES = ["amemaru:aurora_ice_battle_ring", "amemaru:aurora_ice_wisdom_ring", "amemaru:memory_vial_necklace",
                   "amemaru:frost_bloom_bracelet", "amemaru:white_doll_charm"]


def deep_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
             "entries": [e("amemaru:aurora_ice", 18, 2, 4), e("amemaru:attendant_cord", 14, 2, 4), e("amemaru:bud_petal", 14, 2, 4),
                         e("amemaru:memory_shard", 12, 1, 3), e("amemaru:polishing_powder", 8, 1, 3), e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crown_shard"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F10_ACCESSORIES],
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
             "entries": [e("amemaru:aurora_ice", 20, 3, 5), e("amemaru:attendant_cord", 16, 3, 5), e("amemaru:bud_petal", 14, 2, 4),
                         e("amemaru:memory_shard", 12, 2, 3), e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F10_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（10日目）

def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて10階に入ったとき（本人だけ）。永遠のオーロラの下、氷の玉座の間。記憶の欠片が宙を漂う。ロストの侵食：階層そのものが"
                     "ロストの塊（Phase 0-A 9章の10階）。台詞は【補完】"),
        ("title", "忘却の玉座"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.resonate"), ("volume", 0.8), ("pitch", 0.5)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第2章　凍てついた記憶"), ("subtitle", "10階　忘却の玉座"), ("ticks", 110)]),
            sub("頭上に、オーロラが流れている。沈むことのない光。この階には、朝も夜もない。", 120),
            sub("宙に、白いかけらが漂っている。手を伸ばすと、誰かの笑い声が、ほんの一瞬だけ聞こえた。", 120),
            sub("足もとの白い抜けは、地面が欠けているのではない。……この階そのものが、ロストの塊なのだ。", 130, False),
        ]),
    ])
    zones = [
        ("town", "凍った記憶の町", "凍った記憶の町（本人だけ。一人一度）。食卓を囲んだまま凍った家族、踊りのさなかで止まった人たち【補完】",
         ["白い町。どの家の食卓にも、凍った家族が座っている。……誰の顔にも、目鼻がない。",
          "広場では、踊りのさなかの人たちが止まっている。手を取り合ったまま、相手の名前だけが、どこにもない。"]),
        ("princess", "王女の部屋", "隠し部屋「王女の部屋」（本人だけ。一人一度）。白紙の灯でひらく白い壁の奥【補完】",
         ["小さな寝台と、鏡台。鏡台の上に、空っぽの写真立てが並んでいる。",
          "窓のそばに、手を伸ばした少女の像。……その指の先で、白い灯が、かすかにゆれていた。"]),
        ("garden", "氷華の庭", "氷華の庭（本人だけ。一人一度）。氷の花のつぼみと、白い塔【補完】",
         ["一面の氷の花。つぼみの奥で、光が脈を打っている。近づくと、つぼみがゆっくりとひらきはじめた。",
          "庭の北の隅に、白い塔が立っている。てっぺんで、何かが光っている。"]),
        ("cloister", "侍従の回廊", "侍従の回廊（本人だけ。一人一度）。侍従たちの礼【補完】",
         ["白い柱の回廊。侍従の残響たちが、来る人ごとに、うやうやしく礼をする。",
          "「お忘れなさいませ」――ささやきを聞くと、頭の中で、なにかがひとつ、白くなった気がした。"]),
        ("cave", "記憶喰いの洞", "記憶喰いの洞（本人だけ。一人一度）。食べ残された記憶の欠片【補完】",
         ["白い洞。床に、食べ残された記憶の欠片が散らばっている。拾い上げると、知らない誰かの誕生日の歌が聞こえた。",
          "奥で、何かが大きく息を吸いこむ音がする。"]),
        ("plaza", "三つの灯の広場", "三つの灯の広場（本人だけ。一人一度）。三つの記憶の灯と、忘却の大門【補完】",
         ["広場に、三つの記憶の灯が立っている。どれも、消えている。",
          "北の大門は、白い氷で閉ざされている。三つの灯がそろってともれば、開くのだろうか。",
          "……ひとりの記憶は凍っても、ふたりの記憶は凍らない。灯の台座に、そう刻まれていた。"]),
        ("forecourt", "玉座の前庭", "玉座の前庭（本人だけ。一人一度）。女王の碑とたき火【補完】",
         ["玉座の間の前の、小さな前庭。たき火のそばだけが、ほんの少し温かい。",
          "扉の向こうから、歌のような、すすり泣きのような声が聞こえる。"]),
        ("throne", "忘却の玉座の間", "忘却の玉座の間（本人だけ。一人一度）。ボスの前の物語【補完】",
         ["円い広間の奥、氷の玉座に、女王が座っている。オーロラが、その背で静かにゆれている。",
          "「……また、来たのね。忘れに来たの？ それとも、忘れさせに来たの？」"]),
    ]
    for zid, title, comment, lines in zones:
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags("amemaru:story/throne_%s_seen" % zid)]
        out[zid] = OrderedDict([
            ("_comment", comment),
            ("title", title),
            ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", zid)])),
            ("scope", "player"),
            ("once", False),
            ("replayable", True),
            ("conditions", OrderedDict([("flags_none", ["amemaru:story/throne_%s_seen" % zid])])),
            ("steps", steps),
        ])
    out["letters"] = OrderedDict([
        ("_comment", "9階の女王の書簡3通を、玉座の座へ届けたとき（本人だけ。tower/throne/ThroneService）。22章の隠し条件。女王を倒すと、"
                     "ユニーク「イゼルナの雫」を受け取る。台詞は【補完】"),
        ("title", "玉座への書簡"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            sub("三通の手紙を、氷の玉座の座に置いた。", 100),
            sub("「わたしは、あなたたちを忘れたくない」――一通目のその一行だけが、氷の上で、ほのかに光った。", 140),
            sub("……どこかで、誰かが息をのむ音がした。", 100, False),
        ]),
    ])
    out["null_record"] = OrderedDict([
        ("_comment", "玉座の奥の、通信の装置（古代記録「NULLの通信記録」。女王を倒したあとに読める。TempleService.takeRelic の relic "
                     "null_relay・requires ch2/queen_down）。NULLの名前が初めて出る【確定】。台詞は【補完】"),
        ("title", "NULLの通信記録"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.8), ("pitch", 0.6)]),
            sub("凍りついていた装置が、白い光を吐いた。乾いた声が、文字になって浮かび上がる。", 120),
            sub("「管理者NULL：対象地域の記憶を回収。苦痛指数、ゼロ」", 140),
            sub("NULL。……女王に「忘れれば、もう誰も泣かない」とささやいた、白き声の名前。", 140, False),
            flags("amemaru:ch2/null_named", server=True),
        ]),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "10階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。撃破の台詞は本来の女王の声で"
                     "（Phase 0-A 10章）。10日目：凍った記憶が解け、街の人々の記憶が戻る（物語フラグ ch2/queen_down。サーバー全体。"
                     "ガルド・リリア・セレナ・ポッカ爺・街の人の記憶が戻る）。NULLの存在を示す記録は、玉座の奥の通信の装置【確定】。台詞は【補完】"),
        ("title", "忘却の女王"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 40)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 80)]),
            OrderedDict([("type", "amemaru:title"), ("title", "忘却の玉座　踏破"), ("subtitle", "第2章　凍てついた記憶"), ("ticks", 110)]),
            sub("砕けた冠から、小さな人影がこぼれ落ちた。人影は、ひとつ、またひとつと、光になって空へのぼっていく。", 140),
            sub("「……ありがとう。わたしは、ほんとうは、忘れたくなかったの」", 140),
            sub("やわらかな声だった。白い目に、一瞬だけ、色が戻った気がした。", 120),
            sub("オーロラが、ほどけるように揺れた。凍っていた記憶が、塔の下へ、街へと流れていく。", 130),
            sub("玉座の奥で、何かが白く光っている。……古い、通信の装置だ。", 120),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags("amemaru:ch2/queen_down", server=True),
        ]),
    ])
    return out


# ================================================================ 10日目：記憶が戻る（会話）

def dialogues():
    out = OrderedDict()
    out[("gard", "names_back")] = OrderedDict([
        ("_comment", "10日目（10階の女王の撃破 ch2/queen_down）から、ガルドは結晶騎士団の団員の名前を思い出す（Phase 0-A 12章のガルド"
                     "「9日目 団員の名前を思い出せなくなる → 10日目 戻る」）。9日目の「忘れた」会話を聞いた人に。台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 44),
        ("conditions", OrderedDict([("opening", 2), ("flags_all", ["amemaru:ch2/queen_down", "amemaru:story/gard_forgot_seen"]),
                                    ("flags_none", ["amemaru:story/gard_names_back_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "smile"), ("text", "……戻ったか。聞け。今朝、名前が出てきた"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "ハロルド。エーリク。マティアス。ヨナス……10人とも、ひとりずつ、口に出せた。紙に書いた名前も、"
                                         "ちゃんと読める"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "塔の上で、凍っていたものが溶けたそうだな。お前たちが、溶かしたんだろう"), ("next", "s4")])),
            ("s4", OrderedDict([("expression", "stern"),
                                ("text", "名前を呼べない朝は、二度とごめんだ。……だから、毎朝呼ぶ。生きている者の名前も、そうでない者の名前もな"),
                                ("choices", [
                                    choice("よかった", "a1"),
                                    choice("女王も、ほんとうは忘れたくなかった", "a2"),
                                ])])),
            ("a1", OrderedDict([("text", "ああ。……礼を言う。それと、命令は変わらん。生きて戻れ")])),
            ("a2", OrderedDict([("text", "……そうか。忘れたくないのに、忘れるしかなかった。俺も、15年前は、そうだったのかもしれん"),
                                ("next", "a3")])),
            ("a3", OrderedDict([("text", "行け。上は、まだ続いている。生きて戻れ")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/gard_names_back_seen"])])]),
    ])
    out[("lilia", "remembered")] = OrderedDict([
        ("_comment", "10日目（ch2/queen_down）から、リリアはプレイヤーを完全に思い出す（Phase 0-A 12章・13章「7日目 プレイヤーを忘れる → "
                     "『ただいま』で少しずつ思い出す」。10日目のボス撃破で完全に戻る）。7日目の忘れた会話を見た人に。台詞は【補完】"),
        ("npc", "amemaru:lilia"),
        ("priority", 45),
        ("conditions", OrderedDict([("opening", 2), ("has_job", True), ("flags_all", ["amemaru:ch2/queen_down", "amemaru:ch2/lilia_forgot"]),
                                    ("flags_none", ["amemaru:story/lilia_remembered_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "smile"), ("text", "{player}さん！ ……おかえりなさい"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "ぜんぶ、思い出しました。最初にギルドに来た日のことも、そのあと毎日『ただいま』って言ってくれたことも"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("expression", "sad"), ("text", "忘れていたあいだ、きっとたくさん、さびしい思いをさせましたよね"),
                                ("choices", [
                                    choice("ただいま", "a1"),
                                    choice("思い出してくれて、ありがとう", "a2"),
                                ])])),
            ("a1", OrderedDict([("expression", "smile"), ("text", "……はい。おかえりなさい、{player}さん。何度でも言いますね")])),
            ("a2", OrderedDict([("expression", "smile"),
                                ("text", "お礼を言うのは、わたしのほうです。……もう、忘れません。忘れたくないって、ちゃんと思えたから")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/lilia_remembered_seen"])])]),
    ])
    out[("serena", "null_name")] = OrderedDict([
        ("_comment", "10日目（ch2/queen_down）から、セレナが「白き声」の名前について話す（NULLの名前が判明する【確定】。玉座の奥の通信の"
                     "装置の記録 f10_null_signal）。記憶の相談所は閉じる（街の人の記憶が戻った）。台詞は【補完】"),
        ("npc", "amemaru:serena"),
        ("priority", 40),
        ("conditions", OrderedDict([("opening", 2), ("flags_all", ["amemaru:ch2/queen_down"]),
                                    ("flags_none", ["amemaru:story/serena_null_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "街の人たちの記憶が、今朝、いっせいに戻りました。記憶の相談所は、今日で閉じます"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "……玉座の奥に、古い通信の装置があったそうですね。そこに、名前が残っていたと"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "sad"), ("text", "NULL。苦しみをゼロにするために、記憶ごと回収する。……忘却の秘蹟と、同じ理屈です"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("text", "痛みは消えます。けれど、愛しい人の記憶も一緒に消える。わたしは、それをよく知っています"),
                                ("next", "s5")])),
            ("s5", OrderedDict([("text", "どうか、気をつけて。白き声は、やさしい声でささやきます。……忘れなさい、と")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/serena_null_seen"])])]),
    ])
    out[("pokka", "fish_back")] = OrderedDict([
        ("_comment", "10日目（ch2/queen_down）から、ポッカ爺は魚の名前をすべて思い出す（6日目からの、魚の名前を忘れていた間の続き）。"
                     "台詞は【補完】"),
        ("npc", "amemaru:pokka"),
        ("priority", 38),
        ("conditions", OrderedDict([("opening", 2), ("flags_all", ["amemaru:ch2/queen_down", "amemaru:ch2/lost_in_town"]),
                                    ("flags_none", ["amemaru:story/pokka_fish_back_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "smile"), ("text", "おお、お前さんか！ 聞いてくれ、今朝、湖をのぞいたらな"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "泳いでおる魚の名前が、ぜんぶ口から出てきおった。小石ウグイ、苔ブナ、霧ナマズ……ははは"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("text", "名前を呼べるというのは、ありがたいことじゃのう。また釣りに来い")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/pokka_fish_back_seen"])])]),
    ])
    return out


# ================================================================ 古代記録（道中の石板）

QUEEN_STELE = ("忘れなさい、と女王は言う。けれど、印を受けた者は、仲間の手で思い出せる。凍った者は、温もりの灯で溶ける。",
               "すべてが白く消えるときは、違う組の者と、記憶の灯のもとへ。ひとりの記憶は消えても、ふたりの記憶は消えない。")
ATTENDANT_NOTES = ("王女さまは、白い声がくる前の晩も、いつもの歌をうたっていた。わたしは歌の名前を、もう思い出せない。",
                   "けれど、王女さまと誰かが一緒に歌うと、灯が明るくなったことだけは覚えている。ひとりでは、灯は暗いままだった。")

RECORDS = OrderedDict([
    ("f10_queen_stele", OrderedDict([
        ("title", "女王の碑"), ("floor", 10), ("category", "lost"), ("pages", list(QUEEN_STELE)),
        ("comment", "忘れさせる力にも、ほどき方がある。ひとりでは届かぬ記憶も、ふたりなら届く……この碑を刻んだ者は、女王を止めたかったのじゃろうな"),
        ("hint", "10階：忘却の玉座の前庭"), ("order", 91)])),
    ("f10_attendant_notes", OrderedDict([
        ("title", "侍従の手記"), ("floor", 10), ("category", "people"), ("pages", list(ATTENDANT_NOTES)),
        ("comment", "名前も歌も忘れても、誰かと一緒にいたときの明るさだけは、覚えておったか。記憶とは、そういうものかもしれんのう"),
        ("hint", "10階：凍った記憶の町の、白い壁の奥"), ("order", 92)])),
])


# ================================================================ 素材・温もりの灯・イゼルナの雫

MATERIALS = OrderedDict([
    ("aurora_ice", ("オーロラの霜氷", "uncommon",
                    "玉座の間の床から削り取った、緑と紫の光を内に宿す霜の氷。のぞきこむと、沈まないオーロラがゆっくり流れている。"
                    "10階の装備とアクセサリーの材料になる。")),
    ("attendant_cord", ("侍従の銀紐", "common",
                        "忘却の侍従のお仕着せを飾っていた、銀の飾り紐。結び目の形だけが、几帳面に残っている。10階のアクセサリーの材料になる。")),
    ("bud_petal", ("氷華の花びら", "common",
                   "弾ける前に摘みとった、氷の花の花びら。手の中で、まだ小さく脈を打っている。10階のアクセサリーの材料になる。")),
    ("memory_shard", ("記憶の欠片", "common",
                      "記憶喰いの腹から転がり出た、白く光るかけら。耳に当てると、知らない誰かの声が、ひと言だけ聞こえる。"
                      "10階のアクセサリーの材料になる。")),
    ("crown_shard", ("冠のかけら", "rare",
                     "忘却の女王の冠から欠け落ちた、記憶の結晶のかけら。中に、ほんの小さな人影が閉じこめられている。"
                     "10階の名のある魔物とボスが持つ。")),
])

TOOLS = OrderedDict([
    ("warmth_lantern", ("温もりの灯", "warmth",
                        "玉座の間の、温もりの灯の台でともした灯。持っている間は重くて足が遅く、走れない。凍った仲間（氷像）のそばに"
                        "立つと、氷が溶ける（灯は使い切る）。しばらくすると燃えつきる。")),
])

IZELNA = OrderedDict([
    ("_comment", "イゼルナの雫（Phase 0-A の22章の隠し条件のユニーク。首飾り。9階の隠し部屋の女王の書簡3通を、女王を倒す前に10階の玉座へ"
                 "届けた人が、女王を倒したときに受け取る。取引不可。tower/throne/ThroneService）【補完】"),
    ("slot", "necklace"),
    ("generation", 2),
    ("floor", 10),
    ("rarity", "unique"),
    ("effects", [OrderedDict([("type", "lost_resist"), ("percent", 25)]), OrderedDict([("type", "regen"), ("percent", 1)])]),
])
IZELNA_NAME = "イゼルナの雫"
IZELNA_DESC = ("女王イゼルナが、白き声を受け入れる前の晩に流した涙が、凍ってできた雫。中で、小さなオーロラがゆれている。"
               "身につけた人は、忘れることに少しだけ強くなり、ゆっくりと傷が癒える。――わたしは、ほんとうは、忘れたくなかったの。")


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.valgrim"] = OrderedDict([
    ("entity.amemaru.forgotten_attendant", "忘却の侍従"), ("entity.amemaru.ice_bud", "氷華のつぼみ"),
    ("entity.amemaru.memory_eater", "記憶喰い"), ("entity.amemaru.forgotten_queen", "忘却の女王"),
])
LANG_AFTER["item.amemaru.valgrim_spawn_egg"] = OrderedDict([
    ("item.amemaru.forgotten_attendant_spawn_egg", "忘却の侍従のスポーンエッグ"), ("item.amemaru.ice_bud_spawn_egg", "氷華のつぼみのスポーンエッグ"),
    ("item.amemaru.memory_eater_spawn_egg", "記憶喰いのスポーンエッグ"), ("item.amemaru.forgotten_queen_spawn_egg", "忘却の女王のスポーンエッグ"),
])
LANG_AFTER["boss.amemaru.valgrim.tip.release"] = OrderedDict([
    ("boss.amemaru.intro.forgotten_queen", "第10階層「忘却の玉座」　玉座の間"),
    ("cast.amemaru.forgotten_queen.fan", "氷の扇（前の扇）"), ("cast.amemaru.forgotten_queen.lance", "氷槍（床の帯。帯の上の氷像は割れる）"),
    ("cast.amemaru.forgotten_queen.blizzard", "吹雪（部屋じゅう。仲間か灯の台のそばへ）"),
    ("cast.amemaru.forgotten_queen.mark", "忘却の刻印（スキルをひとつ忘れる）"),
    ("cast.amemaru.forgotten_queen.roll", "雪の名簿（パーティの仲間のそばへ）"),
    ("cast.amemaru.forgotten_queen.prayer", "冠の祈り（崩せる構え）"),
    ("cast.amemaru.forgotten_queen.freeze", "凍らせてあげる（氷像）"),
    ("cast.amemaru.forgotten_queen.oblivion", "全忘却（記憶の灯へ）"),
    ("cast.amemaru.forgotten_queen.summon", "侍従を呼ぶ"),
    ("cast.amemaru.forgotten_queen.falter", "女王の手が止まった"),
    ("cast.amemaru.forgotten_queen.volley", "氷の雨（全員の足もと）"),
    ("cast.amemaru.forgotten_queen.nova_out", "凍てつく息 ― 女王から離れろ"),
    ("cast.amemaru.forgotten_queen.nova_in", "白い渦 ― 女王のそばへ"),
    ("cast.amemaru.forgotten_queen.nova_safe", "オーロラの帳 ― 金の円へ"),
    ("cast.amemaru.forgotten_queen.share", "女王の裁き（みんなで受ける）"),
    ("status.amemaru.forgotten_queen.prayer", "冠の祈り ― 崩せる構え（よろめきか、大きく削って止める）。あと %1$s 秒"),
    ("status.amemaru.forgotten_queen.open_prayer", "祈りが崩れた！ 女王が膝をついている。攻めどき（あと %1$s 秒）"),
    ("status.amemaru.forgotten_queen.open_letters", "書簡の字を見て、女王の手が止まった。攻めどき（あと %1$s 秒）"),
    ("status.amemaru.forgotten_queen.open_crown", "冠が砕けた！ 女王が弱っている。攻めどき（あと %1$s 秒）"),
    ("status.amemaru.forgotten_queen.oblivion", "全忘却 ― 玉座の前の記憶の灯へ。違うパーティの人と一緒なら速い（あと %1$s 秒）"),
    ("boss.amemaru.forgotten_queen.line.start", "「忘れなさい。そうすれば、もう痛くない」"),
    ("boss.amemaru.forgotten_queen.line.phase2", "「凍らせてあげる。悲しい記憶ごと」"),
    ("boss.amemaru.forgotten_queen.line.freeze", "「凍らせてあげる。悲しい記憶ごと」 足もとに、氷の花がひらく"),
    ("boss.amemaru.forgotten_queen.line.phase3", "「どうして、忘れてくれないの」 冠の中の人影が、いっせいに光った"),
    ("boss.amemaru.forgotten_queen.line.oblivion", "「忘れて。ぜんぶ、ぜんぶ、白くしてあげる」 世界が、白くかすんでいく"),
    ("boss.amemaru.forgotten_queen.line.oblivion_fail", "「ほら……もう、だれの名前も、思い出せないでしょう？」"),
    ("boss.amemaru.forgotten_queen.line.crown", "冠が、音を立てて砕けた。こぼれた人影が、光になって空へのぼっていく"),
    ("boss.amemaru.forgotten_queen.line.prayer_broken", "「……っ。どうして、祈らせてくれないの」 女王が膝をついた"),
    ("boss.amemaru.forgotten_queen.line.prayer_done", "冠が強く輝いた。凍える風が、強くなっていく"),
    ("boss.amemaru.forgotten_queen.line.attendants", "「侍従たち。お客さまを、もてなしなさい」"),
    ("boss.amemaru.forgotten_queen.line.letters", "「……その字は……わたしの……」 女王の手が、玉座を見つめたまま止まった"),
    ("boss.amemaru.forgotten_queen.line.defeat", "「……ありがとう。わたしは、ほんとうは、忘れたくなかったの」"),
    ("boss.amemaru.forgotten_queen.tip.start", "忘却の女王：レイドのボス。刻印・名簿・吹雪は、仲間のそばにいるほど軽い。ひとりで遠くにいると、記憶の欠片が降る"),
    ("boss.amemaru.forgotten_queen.tip.lance", "氷槍：床に出た長い帯から、氷の槍が突き出す。帯の横へよけよう。帯の上の氷像は、割れて出られる"),
    ("boss.amemaru.forgotten_queen.tip.blizzard", "吹雪：部屋じゅうに3度。仲間のそば（4ブロック）か、温もりの灯の台のそばにいると、半分で凍えない"),
    ("boss.amemaru.forgotten_queen.tip.mark", "忘却の刻印：スキルの枠がひとつ白くなった（使えない）。仲間のそばでしゃがんで3秒の結び直しか、ヒーラーの"
                                              "ほどく技で思い出せる"),
    ("boss.amemaru.forgotten_queen.tip.roll", "雪の名簿：パーティのひとりの名が消されそうになる（そのパーティにだけ見える）。5秒のうちに、同じパーティの"
                                              "仲間がそばへ。パーティに入っていない人は、だれがそばに来てもよい"),
    ("boss.amemaru.forgotten_queen.tip.shards", "記憶の欠片：女王から遠く離れ続けると、足もとに欠片が降る"),
    ("boss.amemaru.forgotten_queen.tip.prayer", "冠の祈り：高い鈴の音は「崩せる」。よろめきの技か、大きく削れば止まり、女王が膝をつく。"
                                                "止められないと冠が輝き、次の吹雪が強い"),
    ("boss.amemaru.forgotten_queen.tip.freeze", "凍らせてあげる：何人かが氷像になる。放っておくと砕けてダウン。部屋のふちの温もりの灯の台から灯を"
                                                "運んで溶かそう（運ぶ人は遅い。だれかが守る）"),
    ("boss.amemaru.forgotten_queen.tip.statues", "氷像は、温もりの灯で溶かすか、女王の氷槍の帯へ誘って割らせるか。溶かすと女王の冠にひびが入り、"
                                                 "砕けると最後の全忘却が重くなる"),
    ("boss.amemaru.forgotten_queen.tip.thawed", "氷像が溶けた！ 女王の冠に、ひびが入った"),
    ("boss.amemaru.forgotten_queen.tip.thaw_time", "雪解けの刻：段階が変わると、倒れていた人はみな起き、氷像は溶ける"),
    ("boss.amemaru.forgotten_queen.tip.oblivion", "第3段階：全忘却が来る。玉座の前の4つの記憶の灯の場所を覚えておこう"),
    ("boss.amemaru.forgotten_queen.tip.lamps", "全忘却：画面が白くなり、名前とパーティの欄が消える。玉座の前の記憶の灯に立とう。違うパーティの人と"
                                               "一緒なら2秒・同じパーティだけなら5秒・ひとりなら8秒でともり、灯の輪の中の人は耐えられる"),
    ("boss.amemaru.forgotten_queen.tip.crown", "冠が砕けた！ 女王は弱り、全忘却はもう来ない"),
    ("boss.amemaru.forgotten_queen.tip.attendants", "女王の侍従：忘却の礼に当たると、スキルをひとつ忘れる。先に倒すか、ナイトが引きつけよう"),
    ("boss.amemaru.forgotten_queen.mark_warn", "女王の刻印が、あなたの頭上に浮かんだ……"),
    ("boss.amemaru.forgotten_queen.freeze_warn", "足もとに、氷の花がひらきはじめた！"),
    ("boss.amemaru.forgotten_queen.roll_self", "女王が、あなた（%1$s）の名を消そうとしている！ %2$s秒のうちに、パーティの仲間のそばへ"),
    ("boss.amemaru.forgotten_queen.roll_mate", "女王が、仲間の %1$s の名を消そうとしている！ %2$s秒のうちに、そばへ行こう"),
    ("boss.amemaru.forgotten_queen.roll_self_any", "女王が、あなた（%1$s）の名を消そうとしている！ %2$s秒のうちに、だれかのそばへ"),
    ("boss.amemaru.forgotten_queen.roll_any", "女王が、%1$s の名を消そうとしている！ %2$s秒のうちに、そばへ行けば守れる"),
    ("boss.amemaru.forgotten_queen.roll_saved", "仲間がそばにいた。あなたの名前は、消えなかった"),
    ("boss.amemaru.forgotten_queen.roll_lost", "名前が雪に埋もれた……スキルをひとつ忘れた"),
    ("boss.amemaru.forgotten_queen.lamp_holding", "記憶の灯 %1$s（%2$s）"),
])
LANG_AFTER["message.amemaru.seal.lineage"] = OrderedDict([
    ("message.amemaru.seal.lamps", "玉座の間の扉は、まだ閉じている。三つの灯の広場の記憶の灯をそろえ、忘却の大門を開こう（%s/%s）"),
])
LANG_AFTER["message.amemaru.lost.lost_silence"] = OrderedDict([
    ("message.amemaru.lost.lost_oblivion", "ロスト状態「忘却」：記憶が白くかすむ"),
    ("message.amemaru.lost.oblivion_slot_hit", "ロスト状態「忘却」：スキル枠 %s を忘れた（仲間のそばでしゃがんで3秒で思い出す）"),
    ("message.amemaru.lost.oblivion_slot", "スキル枠 %s を忘れている（仲間のそばでしゃがんで3秒の結び直しか、ヒーラーのほどく技で思い出す）"),
    ("message.amemaru.lamp.holding", "%s %s（%s）"),
    ("message.amemaru.lamp.mode.mixed", "違う組の人と一緒：%s秒"),
    ("message.amemaru.lamp.mode.same", "同じ組だけ：%s秒（違う組の人がいると速い）"),
    ("message.amemaru.lamp.mode.solo", "ひとり：%s秒（だれかと一緒だと速い）"),
    ("message.amemaru.lamp.mixed_line", "ふたりの記憶が、灯をともした"),
    ("message.amemaru.lamp.lit", "%sがともった"),
    ("message.amemaru.lamp.door", "%sがともり、閉ざされていた道が開いた"),
    ("message.amemaru.lamp.group_lit", "%sがともった（%s %s/%s。%s秒のうちに、ほかの灯も）"),
    ("message.amemaru.lamp.group_open", "三つの記憶の灯がそろった！ %sが、音もなく開いていく"),
    ("message.amemaru.lamp.group_fade", "%sの灯が、消えてしまった……"),
    ("message.amemaru.lamp.all_open", "忘却の大門が開いた（この日のうちは開いたまま）"),
    ("message.amemaru.lamp.inspect", "記憶の灯。そばに立つと、灯がともる。\n違う組（パーティ）の人と一緒なら %s秒・同じ組の人だけなら %s秒・"
                                     "ひとりなら %s秒。\n――ひとりの記憶は凍っても、ふたりの記憶は凍らない。"),
    ("message.amemaru.lamp.inspect_lit", "記憶の灯は、白く明るくともっている。\n（違う組の人と一緒なら %s秒・同じ組だけなら %s秒・ひとりなら %s秒でともる）"),
    ("message.amemaru.lamp.arena_title", "玉座の前の記憶の灯"),
    ("message.amemaru.lamp.arena_text", "女王が「全忘却」を唱えるとき、この灯に立つと耐えられる。\n違う組の人と一緒なら %s秒・同じ組だけなら %s秒・"
                                        "ひとりなら %s秒でともる。"),
    ("message.amemaru.warmth.encased_self", "氷像になった！ 動けない。仲間が温もりの灯を運んでくれるのを待とう（%s秒で砕ける）"),
    ("message.amemaru.warmth.encased_other", "%sが氷像になった！ 温もりの灯の台から灯を運んで溶かそう（%s秒で砕ける）"),
    ("message.amemaru.warmth.encased_skill", "凍っていて、なにもできない……"),
    ("message.amemaru.warmth.thawed_self", "氷が溶けた。温かい……（%s）"),
    ("message.amemaru.warmth.thawed_by", "%sの氷を溶かした！"),
    ("message.amemaru.warmth.broken_self", "女王の氷槍が氷を砕いた。出られたが、傷を負った"),
    ("message.amemaru.warmth.shattered", "%sの氷像が、砕けてしまった……"),
    ("message.amemaru.warmth.have", "温もりの灯は、もう持っている"),
    ("message.amemaru.warmth.taken", "温もりの灯を手に取った。凍った仲間のそばに立つと、氷が溶ける（%s秒で燃えつきる。運ぶ間は足が遅い）"),
    ("message.amemaru.warmth.thawing", "%sの氷を溶かしている…… %s%%"),
    ("message.amemaru.warmth.left", "氷像：あと %s秒で砕ける"),
    ("message.amemaru.warmth.burnt", "温もりの灯が、燃えつきた"),
    ("message.amemaru.warmth.out", "温もりの灯は、玉座の階の外では消えてしまう"),
    ("message.amemaru.throne.title", "氷の玉座"),
    ("message.amemaru.throne.seat", "女王の、氷の玉座。座のくぼみに、何かを置いた跡がある。……手紙くらいの大きさだ。"),
    ("message.amemaru.throne.seat_letters", "氷の玉座の座に、あなたが届けた書簡が %s 通、置かれている。"),
    ("message.amemaru.throne.too_late", "玉座は、もう空っぽだ。……手紙を受け取る人は、もういない"),
    ("message.amemaru.throne.already", "この書簡（%s通目）は、もう玉座に届けた"),
    ("message.amemaru.throne.delivered", "女王の書簡（%s通目）を、玉座へ届けた（%s/3）"),
    ("message.amemaru.throne.drop", "%sが、ユニーク「イゼルナの雫」を受け取った！"),
    ("message.amemaru.throne.drop_line", "崩れた玉座の上に、ひとしずくの氷が残っていた。……女王が、届いた手紙の上に落とした涙"),
    ("message.amemaru.relic.locked.null_relay", "通信の装置は、凍りついて動かない。……女王の力が、まだこの間を覆っている"),
    ("message.amemaru.forgotten_attendant.embrace_warn", "侍従長が両腕を広げた。足もとが凍りはじめる！"),
    ("message.amemaru.forgotten_attendant.embrace_hint", "仲間が氷像になった！ 回廊の北の庭の温もりの灯の台から灯を運んで溶かそう"),
    ("message.amemaru.forgotten_attendant.head_last", "侍従長の残響「……陛下の御衣を……どなたか……お預かりくださいませ……」"),
    ("message.amemaru.memory_eater.ate", "記憶喰いに、強化を食べられた！"),
    ("message.amemaru.memory_eater.burst", "記憶喰いが弾けた！ かかっていた強化が、すべて消えた"),
])
LANG_AFTER["commands.amemaru.floor.lineage_passage"] = OrderedDict([
    ("commands.amemaru.floor.no_lamps", "%s階には、記憶の灯がありません"),
    ("commands.amemaru.floor.lamps_solved", "%s階の記憶の灯をすべてともし、扉を開けました（組 %s/%s）"),
    ("commands.amemaru.floor.lamps_reset", "記憶の灯を、朝の消えた灯に戻しました（扉も閉じます）"),
])
LANG_AFTER["commands.amemaru.solo.part.lineage"] = OrderedDict([
    ("commands.amemaru.solo.part.lamps", "記憶の灯"),
])
LANG_AFTER["block.amemaru.study_latch"] = OrderedDict([
    ("block.amemaru.memory_lamp", "記憶の灯"), ("block.amemaru.warmth_brazier", "温もりの灯の台"),
    ("block.amemaru.throne_seat", "氷の玉座"), ("block.amemaru.null_relay", "通信の装置"),
])
LANG_AFTER["effect.amemaru.lost_silence"] = OrderedDict([
    ("effect.amemaru.lost_oblivion", "忘却"),
])
LANG_AFTER["tooltip.amemaru.heat_crystal"] = OrderedDict([
    ("tooltip.amemaru.warmth_lantern", "凍った仲間のそばに立つと、氷が溶ける"),
    ("tooltip.amemaru.warmth_lantern.left", "あと %s秒で燃えつきる"),
])


def item_lang():
    out = OrderedDict()
    for table in (MATERIALS,):
        for mid, (name, _r, desc) in table.items():
            out["item.amemaru." + mid] = name
            out["item.amemaru." + mid + ".desc"] = desc
    for tid, (name, _kind, desc) in TOOLS.items():
        out["item.amemaru." + tid] = name
        out["item.amemaru." + tid + ".desc"] = desc
    out["item.amemaru.izelna_drop"] = IZELNA_NAME
    out["item.amemaru.izelna_drop.desc"] = IZELNA_DESC
    return out


def merge_lang():
    LANG_AFTER["item.amemaru.queen_letter_3.desc"] = item_lang()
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
    tools = [t for t in d["tools"] if t["id"] not in TOOLS]
    for tid, (_name, kind, _desc) in TOOLS.items():
        tools.append(OrderedDict([("id", tid), ("kind", kind), ("stack", 1)]))
    d["tools"] = tools
    acc = [a for a in d["accessories"] if a["id"] != "izelna_drop"]
    acc.append(OrderedDict([("id", "izelna_drop"), ("slot", "necklace"), ("model", "geckolib")]))
    d["accessories"] = acc
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def item_models():
    # 11月30日：ユニークの首飾り（イゼルナの雫）の持ち物の絵も、ほかのアクセサリーと同じ平らな絵
    for mid in list(MATERIALS) + list(TOOLS) + ["izelna_drop"]:
        write(os.path.join(ASSETS, "models/item", mid + ".json"),
              {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + mid}})
    for egg in ("forgotten_attendant", "ice_bud", "memory_eater", "forgotten_queen"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def main():
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor10_throne.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor10_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor10_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor10_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor10", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    for rid, data in RECORDS.items():
        write(os.path.join(DEFS, "records", rid + ".json"), data)
    write(os.path.join(DEFS, "accessories", "izelna_drop.json"), IZELNA)
    merge_item_types()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "items", len(MATERIALS) + len(TOOLS) + 1)


if __name__ == "__main__":
    main()
