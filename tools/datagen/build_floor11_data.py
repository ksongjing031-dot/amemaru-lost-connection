"""11階「灼熱の坑道」のデータ（敵・落とし物・宝箱・物語・11日目のドランの会話・素材・言葉）を書き出す（11月30日。Phase 8 その10）。

  python3 tools/mapgen/build_floor11.py        # 先に floors/floor11.json を作る
  python3 tools/datagen/build_floor11_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の11階（確定）：溶岩の川が流れる深い坑道。トロッコの線路と古代の巨大な掘削機。壁に結晶の鉱脈。雑魚は掘削ゴーレム・
溶岩トカゲ・火喰いコウモリ・坑夫の残響（手を止めずに掘る亡霊。近づくと「ここで、なにを掘ってたんだっけ」）・爆ぜ岩（岩に化け、
近づくと爆発）。ボスは掘削機兵グランドボーラー（線路を切り替えてトロッコをぶつけると装甲が剥がれる。溶岩が満ちてくるフェーズ）。
ギミックはトロッコの線路の切り替え（分かれ道ごとに担当を決める）と熱ゲージ（熱い場所に長くいると動きが鈍る。冷気の魔法や休憩所で
冷やし合う）。古代記録「採掘記録」（records/f11_mining.json。道中の採掘局の詰め所の石板で読める）。物語は11日目：坑道の壁にエミルの
刻印が見つかり、ドランが動揺する（過去はまだ語らない。12日目に語る【確定】）。ロストの侵食：掘り尽くされた鉱脈が白い空洞。
第3章の色：赤橙・真鍮・黒曜石・青い回路。数値・台詞・素材の名前・名のある魔物は【補完】。

12章に合わせる（11月30日に確かめた）：11日目は、ドランの相棒の過去は匂わせるだけ（12日目に語る）。12日目までは「全域同期」
「実験の内容」、14日目までは「召喚」「呼ばれた」「選ばれた」を言葉に出さない。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

FLOOR = 11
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
CORE = [{"item": "amemaru:magma_core", "chance": 0.8}]

ENEMIES = OrderedDict()
ENEMIES["drill_golem"] = enemy(
    "掘削ゴーレム（11階の雑魚。Phase 0-A 9章の11階。enemy/mine/DrillGolem.java）。掘削の刃（drill。前の扇）と掘進（charge。線の上を"
    "突き進む。壁にぶつかると behavior.stuck_seconds 秒止まる）。正面は硬く（front_taken）、背中はもろい（back_taken）。数値は【補完】",
    "掘削ゴーレム", 44,
    "古代の採掘局が使っていた、岩を掘るための機械の人形。煤けた鉄の体を真鍮の帯で留め、右の腕の先は黒い鋼の掘削の刃。"
    "胸の奥で、青い回路が光っている。正面の装甲は硬いが、背中の継ぎ目はもろい。",
    st(4200, 290, 34, 0.2, 24, 12), 96,
    OrderedDict([
        ("drill", {"power": 1.1, "windup": 0.9, "cooldown": 2.6, "range": 2.8, "angle": 100}),
        ("charge", {"power": 1.6, "windup": 1.3, "cooldown": 9.0, "range": 12.0, "min_range": 5.0, "speed": 0.55, "width": 2.0,
                    "recover": 1.2}),
    ]),
    OrderedDict([("front_taken", 0.6), ("back_taken", 1.3), ("front_angle", 60), ("back_angle", 60), ("stuck_seconds", 2.5)]),
    "drill_golem", FRUITS + CORE)
ENEMIES["drill_golem_foreman"] = enemy(
    "錆鉄の掘削長（11階の名のある魔物。掘削機の墓場の宝箱の守り手）。大きな掘削ゴーレム。地鳴り（quake：まわりの円。熱が heat たまり、"
    "打ち上げる）。数値は【補完】",
    "錆鉄の掘削長", 48,
    "掘削機の墓場で、壊れた掘削機の山を見張りつづける、錆びた大きな掘削ゴーレム。胸の名札には「第七班　班長」とだけ刻まれている。"
    "足を踏み鳴らすたびに、坑道が揺れる。",
    st(30000, 306, 38, 0.21, 28, 16), 720,
    OrderedDict([
        ("drill", {"power": 1.3, "windup": 0.9, "cooldown": 2.4, "range": 3.2, "angle": 110}),
        ("charge", {"power": 1.8, "windup": 1.3, "cooldown": 8.0, "range": 14.0, "min_range": 5.0, "speed": 0.6, "width": 2.6,
                    "recover": 1.4}),
        ("quake", {"power": 1.4, "windup": 1.4, "cooldown": 9.0, "range": 5.0, "angle": 360, "heat": 12.0}),
    ]),
    OrderedDict([("front_taken", 0.6), ("back_taken", 1.3), ("front_angle", 60), ("back_angle", 60), ("stuck_seconds", 3.0),
                 ("scale", 1.4)]),
    "drill_golem", [{"item": "amemaru:magma_core", "chance": 40.0}, {"item": "amemaru:drill_tip", "chance": 60.0},
                    {"item": "amemaru:foreman_pawl", "chance": 5.0},
                    {"item": "amemaru:crystal_fruit_crimson", "chance": 6.0}], model="amemaru:drill_golem")
ENEMIES["lava_lizard"] = enemy(
    "溶岩トカゲ（11階の雑魚。Phase 0-A 9章の11階。enemy/mine/LavaLizard.java）。かみつき（bite。前の扇。熱が少したまる）と溶岩の唾"
    "（spit：狙った人の足もとに円。少しして溶岩が降る。熱が heat たまる）。燃えない。数値は【補完】",
    "溶岩トカゲ", 45,
    "溶岩の川のほとりに棲む、黒曜石の鱗のトカゲ。鱗の縁が赤く光り、背の割れ目から溶岩がのぞく。喉をふくらませると、"
    "熱い溶岩のかたまりを吐き出す。",
    st(3000, 296, 26, 0.26, 24, 12), 90,
    OrderedDict([
        ("bite", {"power": 1.0, "windup": 0.8, "cooldown": 2.2, "range": 2.4, "angle": 90, "heat": 4.0}),
        ("spit", {"power": 1.2, "windup": 1.4, "cooldown": 7.0, "range": 14.0, "min_range": 4.0, "radius": 2.0, "heat": 15.0}),
    ]),
    OrderedDict(),
    "lava_lizard", FRUITS + CORE)
ENEMIES["lava_lizard_carrier"] = enemy(
    "灼鋼の原石をくわえた溶岩トカゲ（11階の追跡のできごと【提案】）。溶岩トカゲの見た目を借りる。だれも襲わない（attack 0・"
    "aggro_range 0・技なし）。人が気づく距離に入るか傷つくと、溶岩の川のほとりのねぐらへ逃げ、ときどき止まって原石をくわえ直す。"
    "巣に着く前に倒すと、ごほうび。数値は【補完】",
    "灼鋼の原石をくわえた溶岩トカゲ", 45,
    "赤く光る灼鋼の原石を、大事そうにくわえた溶岩トカゲ。人の足音を聞くと、ねぐらへ一目散に走っていく。",
    st(3000, 0, 26, 0.32, 18, 0), 60, OrderedDict(),
    OrderedDict([("scale", 1.1)]),
    "lava_lizard", [{"item": "amemaru:crystal_fruit_amber", "chance": 3.0}], model="amemaru:lava_lizard", bestiary=False)
ENEMIES["fire_bat"] = enemy(
    "火喰いコウモリ（11階の雑魚。Phase 0-A 9章の11階。enemy/mine/FireBat.java）。空に浮き、火の粉の弾を吐く（needle。1階の結晶蜂と"
    "同じ動き）。当たると熱が behavior.heat たまる。数値は【補完】",
    "火喰いコウモリ", 44,
    "溶岩の熱を食べて生きる、赤茶の翼膜のコウモリ。翼の膜に、火の粉のような点が透けて見える。群れで坑道の天井にぶら下がり、"
    "通りかかる人に、食べた熱を吐きかける。",
    st(2000, 280, 16, 0.3, 24, 14), 82,
    OrderedDict([("needle", {"power": 0.9, "windup": 0.9, "cooldown": 3.0, "range": 13.0, "speed": 0.9})]),
    OrderedDict([("keep_distance", 7), ("hover_height", 4.0), ("heat", 6.0)]),
    "fire_bat", FRUITS + CORE)
ENEMIES["fire_bat_elder"] = enemy(
    "炎呑みの大コウモリ（11階の名のある魔物。火喰いの巣の宝箱の守り手）。大きな火喰いコウモリ。炎の息（breath：前の扇に長い予兆。"
    "熱が heat たまる）。倒すと、巣の火喰いコウモリが散る（階の定義の route.scatter）。数値は【補完】",
    "炎呑みの大コウモリ", 48,
    "火喰いの巣の主。溶岩の川の熱を何百年も呑みつづけ、翼を広げると坑道の幅ほどもある。胸の奥で、呑みこんだ炎がうなっている。",
    st(24000, 300, 22, 0.3, 28, 16), 680,
    OrderedDict([
        ("needle", {"power": 1.0, "windup": 0.9, "cooldown": 2.6, "range": 14.0, "speed": 1.0}),
        ("breath", {"power": 1.4, "windup": 1.6, "cooldown": 12.0, "range": 8.0, "angle": 70, "heat": 18.0}),
    ]),
    OrderedDict([("keep_distance", 7), ("hover_height", 4.5), ("heat", 8.0), ("scale", 1.8)]),
    "fire_bat", [{"item": "amemaru:magma_core", "chance": 40.0}, {"item": "amemaru:ember_wing", "chance": 60.0},
                 {"item": "amemaru:flame_throat_charm", "chance": 5.0},
                 {"item": "amemaru:crystal_fruit_amber", "chance": 6.0}], model="amemaru:fire_bat")
ENEMIES["miner_echo"] = enemy(
    "坑夫の残響（11階の雑魚。Phase 0-A 9章の11階「坑夫の残響（手を止めずに掘る亡霊。近づくと『ここで、なにを掘ってたんだっけ』）」。"
    "enemy/mine/MinerEcho.java）。だれも近づかない間は、白く抜けた壁を掘りつづける（襲わない）。近づくと（notice）つぶやき、"
    "turn_seconds 秒で向き直ってつるはしを振る（pick。前の扇）。打たれるとすぐに向き直る。数値は【補完】",
    "坑夫の残響", 45,
    "煤けた作業着の坑夫の残響。顔は白く抜け、胸の名札は読めない。腰に、消えかけた青白い灯をさげている。白く抜けた壁に向かって、"
    "手を止めずにつるはしを振りつづける。――ここで、なにを掘ってたんだっけ。",
    st(3400, 300, 24, 0.22, 20, 0), 92,
    OrderedDict([("pick", {"power": 1.2, "windup": 1.0, "cooldown": 2.8, "range": 2.6, "angle": 100})]),
    OrderedDict([("notice", 5.0), ("turn_seconds", 1.6), ("repeat_seconds", 60.0)]),
    "miner_echo", FRUITS + CORE, lost=True)
ENEMIES["burst_rock"] = enemy(
    "爆ぜ岩（11階の雑魚。Phase 0-A 9章の11階「爆ぜ岩（岩に化け、近づくと爆発）」。enemy/mine/BurstRock.java）。動かない。人が近づくか"
    "（wake_range）打たれると、ひびが光って震え（burst.windup 秒）、爆ぜる（円の中に burst.power・熱・吹き飛ばす）。爆ぜた岩は消え、"
    "落とし物はない。爆ぜる前に倒せば爆ぜない。爆ぜると、まわり（chain_range）の爆ぜ岩が chain_windup 秒で震える。数値は【補完】",
    "爆ぜ岩", 44,
    "坑道の岩に化けた、ひびの入った丸い岩。よく見ると、ひびの奥で黄色い火がかすかに光っている。うかつに近づくと、"
    "火薬庫のように爆ぜる。",
    st(1600, 310, 40, 0.0, 16, 0), 70,
    OrderedDict([("burst", {"power": 2.0, "windup": 1.6, "cooldown": 0.0, "range": 3.2, "heat": 10.0, "push": 1.0})]),
    OrderedDict([("wake_range", 3.0), ("chain_range", 4.5), ("chain_windup", 0.8)]),
    "burst_rock", FRUITS + [{"item": "amemaru:magma_core", "chance": 0.5}])


def borer_rare():
    # ボスのレア「掘削の拳」（Phase 0-A 20章の11階のボスのレア「掘削の拳（拳装備：防御を一部無視）」4%。出ないと少しずつ出やすくなる）。
    # 品の定義は tools/datagen/build_gear_scorch_steel.py（11階の装備と一緒に。12月1日）
    return [{"item": "amemaru:drill_fist", "chance": 4, "rarity": "epic"},
            {"item": "amemaru:magma_core", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_crimson", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_amber", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 15, "pity": False}]


ENEMIES["grand_borer"] = enemy(
    "11階のボス、掘削機兵グランドボーラー（Phase 0-A 9章の11階。enemy/boss/GrandBorer.java）。11月30日の基準（docs/boss_standard.md）"
    "で作った。技：drill（掘削の刃。前の扇）・bore（大掘進。長い帯）・stomp（地鳴り。まわりの円。熱）・rockfall（落盤。みんなの"
    "足もと）・charge（掘進突撃。帯の上を突き進み、土手や壁にぶつかると stuck_seconds 秒止まる）・grab（鉄の爪。ひとりの足もとに印。"
    "捕まると seconds 秒動けず、熱がたまる。仲間がそばでしゃがむ・清め・時間でほどける。ひとりなら solo_seconds）・furnace（炉を"
    "開く。seconds 秒、うしろから behind_taken 倍。うしろの近くは熱がたまる）・exhaust（排熱。うしろに linger 秒居続ける人がいると"
    "うしろへ）・plates（装甲板4枚。1枚ごとに plate_taken 減る。大空洞の線路の荷車をぶつけると1枚はがれ、impact_damage を受ける。"
    "4枚はがれると stagger_seconds 秒よろめき、exposed_seconds 秒は exposed_taken 倍。そのあと regrow 枚（第3段階は regrow_final）"
    "張り直す。第3段階は荷車が final_pace 倍の間で走る）・meltdown（炉の暴走。limit 秒はがれないと。崩せる構え（break_ratio）。"
    "荷車がぶつかっても止まる。止まると open_seconds 秒膝をつく。止められないと、冷たい風穴の safe_radius の外の人が power と熱 heat）"
    "・flood（溶岩が満ちる。第2段階のはじめと、period 秒ごと（第3段階は period_final）。rise 秒で満ち、seconds 秒（第3段階は"
    "seconds_final）。溶けた床の上は毎秒 power と熱。大空洞の熱さが boost 倍）・jam（岩投げ。第2段階から、装甲をはがした荷車の"
    "分かれ道の台を seconds 秒動かなくする）。数値は【補完】",
    "掘削機兵グランドボーラー", 51,
    "古代の採掘局の、巨大な掘削機の兵。煤けた鉄の胴を黒曜石の装甲板で囲い、右腕は大きな掘削の刃、左腕は鉄の爪。背の炉から黒い煙を"
    "吐き、胸の奥で青い回路の炉心が光っている。掘る理由を忘れてもなお、掘りつづけている。",
    st(170000, 288, 28, 0.16, 64, 48), 3800,
    OrderedDict([
        ("drill", {"power": 1.2, "windup": 1.0, "anim_windup": 0.9, "cooldown": 3.5, "range": 6.5, "angle": 90}),
        ("bore", {"power": 1.7, "windup": 1.6, "anim_windup": 1.4, "cooldown": 11.0, "range": 18.0, "width": 3.0, "heat": 6.0}),
        ("stomp", {"power": 1.3, "windup": 1.4, "anim_windup": 1.2, "cooldown": 13.0, "range": 7.5, "heat": 8.0, "push": 0.9}),
        ("rockfall", {"power": 1.1, "windup": 2.0, "anim_windup": 1.2, "cooldown": 18.0, "range": 40.0, "radius": 2.6, "first": 14.0}),
        ("charge", {"power": 1.8, "windup": 1.8, "anim_windup": 1.6, "cooldown": 20.0, "range": 26.0, "width": 3.4, "speed": 0.7,
                    "min_range": 8.0, "stuck_seconds": 3.0, "first": 10.0}),
        ("grab", {"power": 0.4, "windup": 1.2, "anim_windup": 1.0, "cooldown": 24.0, "range": 10.0, "radius": 2.0, "seconds": 6.0,
                  "solo_seconds": 2.5, "free_range": 2.4, "tick_power": 0.12, "heat": 4.0, "first": 20.0}),
        ("furnace", {"power": 0.0, "windup": 1.0, "anim_windup": 1.0, "cooldown": 34.0, "range": 9.0, "seconds": 8.0, "angle": 120,
                     "behind_taken": 1.6, "heat": 10.0, "first": 26.0}),
        ("exhaust", {"power": 1.3, "windup": 1.2, "anim_windup": 1.0, "cooldown": 14.0, "range": 7.0, "angle": 100, "linger": 6.0,
                     "heat": 20.0}),
        ("plates", {"power": 0.0, "windup": 0.0, "cooldown": 0.0, "range": 0.0, "plate_taken": 0.15, "impact_damage": 0.015,
                    "stagger_seconds": 3.5, "exposed_seconds": 14.0, "exposed_taken": 1.6, "regrow": 2, "regrow_final": 3,
                    "final_pace": 0.5}),
        ("meltdown", {"power": 2.6, "windup": 5.0, "anim_windup": 5.0, "cooldown": 0.0, "range": 0.0, "limit": 75.0, "break_ratio": 0.02,
                      "safe_radius": 3.0, "heat": 50.0, "open_seconds": 5.0}),
        ("flood", {"power": 0.3, "windup": 3.0, "cooldown": 50.0, "range": 0.0, "rise": 3.0, "seconds": 16.0, "seconds_final": 12.0,
                   "period": 50.0, "period_final": 34.0, "heat": 8.0, "boost": 2.0}),
        ("jam", {"power": 0.0, "windup": 1.5, "anim_windup": 1.2, "cooldown": 0.0, "range": 40.0, "seconds": 25.0, "hit_power": 0.8,
                 "cooldown_seconds": 12.0}),
    ]),
    OrderedDict([("hp_bars", 5)]),
    "grand_borer", borer_rare(), pity=True)

LOOT = {
    "drill_golem": [pool("amemaru:drill_tip", 0.6), pool("amemaru:scorch_ore", 0.3)],
    "lava_lizard": [pool("amemaru:lava_scale", 0.6), pool("amemaru:scorch_ore", 0.25)],
    "fire_bat": [pool("amemaru:ember_wing", 0.6), pool("amemaru:scorch_ore", 0.2)],
    "miner_echo": [pool("amemaru:faded_lamp", 0.5), pool("amemaru:scorch_ore", 0.3), pool("amemaru:echo_fragment", 0.06)],
    "burst_rock": [pool("amemaru:blast_stone", 0.6, 1, 2), pool("amemaru:scorch_ore", 0.3)],
    "grand_borer": [pool("amemaru:scorch_ore", None, 4, 6), pool("amemaru:magma_core", None, 1, 2), pool("amemaru:drill_tip", None, 2, 4),
                    pool("amemaru:faded_lamp", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2), pool("amemaru:clear_echo", 0.5)],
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


# 11階のアクセサリー（12月1日。tools/datagen/build_floor_accessories.py。Phase 0-A 21章の第3章の一覧）。選ぶ宝箱・奥の宝箱に入る
F11_ACCESSORIES = ["amemaru:scorch_steel_battle_ring", "amemaru:scorch_steel_wisdom_ring", "amemaru:magma_core_necklace",
                   "amemaru:circuit_bracelet", "amemaru:furnace_fire_charm", "amemaru:gear_clasp"]


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:scorch_ore", 14, 1, 3), e("amemaru:drill_tip", 12, 1, 3), e("amemaru:lava_scale", 12, 1, 3),
                         e("amemaru:ember_wing", 12, 1, 3), e("amemaru:blast_stone", 8, 1, 3), e("amemaru:aurora_ice", 6, 1, 2),
                         e("amemaru:knot_cord", 9, 1, 2), e("amemaru:polishing_powder", 8, 1, 3), e("minecraft:bread", 6, 1, 3),
                         e("amemaru:echo_fragment", 5)]},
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
             "entries": [e("amemaru:scorch_ore", 18, 2, 4), e("amemaru:drill_tip", 14, 2, 4), e("amemaru:lava_scale", 14, 2, 4),
                         e("amemaru:faded_lamp", 12, 1, 3), e("amemaru:polishing_powder", 8, 1, 3), e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:magma_core"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F11_ACCESSORIES],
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
             "entries": [e("amemaru:scorch_ore", 20, 3, 5), e("amemaru:drill_tip", 16, 3, 5), e("amemaru:lava_scale", 14, 2, 4),
                         e("amemaru:ember_wing", 12, 2, 3), e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F11_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（11日目）

EMIL_FLAG = "amemaru:ch3/emil_mark"


def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて11階に入ったとき（本人だけ）。第3章のはじめ。溶岩の川が流れる深い坑道。トロッコの線路と古代の巨大な掘削機。"
                     "壁に結晶の鉱脈（Phase 0-A 9章の11階）。熱と線路の手引き。台詞は【補完】"),
        ("title", "灼熱の坑道"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.lava.ambient"), ("volume", 0.9), ("pitch", 0.6)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第3章　灼熱の深層"), ("subtitle", "11階　灼熱の坑道"), ("ticks", 110)]),
            sub("熱い風が、坑道の奥から吹き上げてくる。足もとの線路は、ずっと先の闇まで続いていた。", 120),
            sub("壁の鉱脈が、赤く脈打っている。……ここは、誰かがずっと掘りつづけた場所だ。", 120),
            sub("熱い所に長くいると、体が重くなる。休み処の泉や、冷気の魔法で、仲間と冷やし合おう。", 130, False),
        ]),
    ])
    zones = [
        ("camp", "坑夫の休み処", "坑夫の休み処（本人だけ。一人一度）。冷たい湧き水の泉と、古いテント【補完】",
         ["崩れかけたテントと、冷たい湧き水の泉。泉のそばにいると、体の熱がすうっと引いていく。",
          "テントの柱に、名前の書かれた札が何枚も下がっている。……どの名前も、白くかすれて読めない。"]),
        ("river", "溶岩の川", "溶岩の川（本人だけ。一人一度）。川をまたぐ大きな橋と、古い西の橋【補完】",
         ["溶岩の川が、坑道を横切って流れている。近づくだけで、肌が焼けるように熱い。",
          "橋の上で長くとどまってはいけない。川の熱は、橋の上まで届いている。"]),
        ("gallery", "結晶の回廊", "結晶の回廊（本人だけ。一人一度）。壁の結晶の鉱脈と、採掘局の詰め所【補完】",
         ["壁一面に、結晶の鉱脈が走っている。結晶の中で、小さな光が、まだかすかに動いている。",
          "奥に、古い詰め所がある。採掘局の机と、石の板。"]),
        ("office", "採掘局の詰め所", "採掘局の詰め所（本人だけ。一人一度）。採掘記録の石板【補完】",
         ["机の上に、帳面の山。どの頁にも、掘った結晶の量と、その値段が細かく書かれている。",
          "壁の石板に、何かが刻まれている。……採掘局の、年ごとの報告のようだ。"]),
        ("graveyard", "掘削機の墓場", "掘削機の墓場（本人だけ。一人一度）。打ち捨てられた掘削機の山【補完】",
         ["壊れた掘削機が、山のように積み上げられている。どれも、刃が擦り切れるまで使われていた。",
          "山の上で、錆びた大きな機械の人形が、こちらを見下ろしている。"]),
        ("hollows", "白い空洞", "白い空洞（本人だけ。一人一度）。掘り尽くされた鉱脈が白く抜けている。ロストの侵食【補完】",
         ["掘り尽くされた鉱脈の跡が、白く抜けている。岩でも空でもない、ただの白。",
          "……ここにあった結晶は、どこへ行ったのだろう。白い穴は、何も答えない。"]),
        ("yard", "選鉱場", "選鉱場（本人だけ。一人一度）。分かれ道の多い線路と、砕石機。奥の門【補完】",
         ["線路がいくつにも分かれ、荷車が行き来していた選鉱場。奥に、大きな砕石機が口を開けている。",
          "分かれ道ごとに、切り替えの台がある。……ひとりで全部を切り替えるのは、骨が折れそうだ。"]),
        ("roost", "火喰いの巣", "火喰いの巣（本人だけ。一人一度）。火喰いコウモリの巣と、溶岩のたまり【補完】",
         ["天井いっぱいに、赤い翼がぶら下がっている。羽ばたくたびに、火の粉が雪のように降ってくる。"]),
        ("arena", "掘削の大空洞", "掘削の大空洞（本人だけ。一人一度）。ボスの前の物語【補完】",
         ["円い大空洞。まわりを線路が囲み、四本の支線がまん中へのびている。",
          "まん中で、巨大な掘削機が、ゆっくりと刃を回している。……まだ、掘りつづけているのだ。"]),
    ]
    for zid, title, comment, lines in zones:
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags("amemaru:story/mine_%s_seen" % zid)]
        out[zid] = OrderedDict([
            ("_comment", comment),
            ("title", title),
            ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", zid)])),
            ("scope", "player"),
            ("once", False),
            ("replayable", True),
            ("conditions", OrderedDict([("flags_none", ["amemaru:story/mine_%s_seen" % zid])])),
            ("steps", steps),
        ])
    out["emil"] = OrderedDict([
        ("_comment", "エミルの刻印（本人だけ。一人一度）。坑道の東の古い竪坑の部屋の壁に、細い線で彫られた刻印。彫金師の刻印で、鍛冶屋の"
                     "ドランの金槌に刻まれた名前のひとつと、同じ線の癖。見た人に物語フラグ ch3/emil_mark（ドランが動揺する会話の"
                     "きっかけ）。Phase 0-A 9章の11階「坑道の壁にエミルの刻印が見つかり、ドランが動揺する」。台詞は【補完】"),
        ("title", "壁の刻印"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "emil")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [EMIL_FLAG])])),
        ("steps", [
            sub("古い竪坑の部屋。壁の一か所だけ、岩が鏡のように磨かれている。", 110),
            sub("そこに、細い線で、ひとつの刻印が彫られていた。円と、二本の交わる線。……槌と、彫刻刀だろうか。", 140),
            sub("線は迷いがなく、髪の毛ほどに細い。こんな線を彫れる職人は、そう多くない。", 120),
            sub("刻印の下に、文字が一行。「あと、ひと打ち」――そこで、文字は途切れていた。", 130),
            sub("……この線の癖を、どこかで見た気がする。街の鍛冶屋の、古い金槌の柄で。", 130, False),
            flags(EMIL_FLAG),
        ]),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "11階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。掘る理由を忘れても掘りつづけた機械の"
                     "最期。第3章のテーマ「文明の過ちと真実」の入り口（採掘記録「つながりを結晶に蓄えれば、もう誰かを頼る必要はない」）。"
                     "物語フラグ ch3/borer_down（サーバー全体）。台詞は【補完】"),
        ("title", "掘削機兵グランドボーラー"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "black"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "black"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "灼熱の坑道　踏破"), ("subtitle", "第3章　灼熱の深層"), ("ticks", 110)]),
            sub("掘削の刃が、ゆっくりと止まった。胸の奥の青い回路が、ひとつ、またひとつと消えていく。", 140),
            sub("炉の残り火の中に、古い金属の札が見えた。「採掘局　第一号機　――つながりを、掘れ」", 140),
            sub("掘ったつながりは、結晶に蓄えられ、売られていったのだろう。……掘る理由を忘れても、この機械は掘りつづけた。", 140),
            sub("大空洞の北で、次の階への円が、赤く光りはじめた。", 110),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags("amemaru:ch3/borer_down", server=True),
        ]),
    ])
    return out


# ================================================================ 11日目：ドランが動揺する（会話）

def dialogues():
    out = OrderedDict()
    out[("doran", "emil_mark")] = OrderedDict([
        ("_comment", "11日目（day_min 11）に、11階の坑道でエミルの刻印を見た人（ch3/emil_mark）がドランと話すと、ドランが動揺する"
                     "（Phase 0-A 12章のドラン「11日目 坑道でエミルの刻印が見つかり動揺」【確定】）。相棒の過去は、まだ語らない（12日目に"
                     "語る）。匂わせるだけ【補完】。ドランの表情の絵は grin だけなので、動揺の場面はふつうの顔のまま。台詞は【補完】"),
        ("npc", "amemaru:doran"),
        ("priority", 46),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 11), ("flags_all", [EMIL_FLAG]),
                                    ("flags_none", ["amemaru:story/doran_emil_mark_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "grin"), ("text", "おう、戻ったか。今日はどんな素材を……ん？ なんだ、その顔は"),
                                ("choices", [
                                    choice("坑道の壁で、刻印を見た", "s2"),
                                    choice("円と、交わる二本の線の印だった", "s2"),
                                ])])),
            ("s2", OrderedDict([("text", "……円に、槌と彫刻刀。線は髪の毛みてぇに細くて、迷いがねぇ。……そうだな？"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("text", "どこで見た。……11階の、坑道の奥だと？"), ("next", "s4")])),
            ("s4", OrderedDict([("text", "その印を彫れるやつは、この世にひとりしかいねぇ。……いや、いなかった"),
                                ("next", "s5")])),
            ("s5", OrderedDict([("text", "下に、何か書いてあったか"),
                                ("choices", [
                                    choice("「あと、ひと打ち」と", "a1"),
                                    choice("途中で途切れていた", "a2"),
                                ])])),
            ("a1", OrderedDict([("text", "……ははっ。あの野郎、まだそんなことを言ってやがるのか"), ("next", "a3")])),
            ("a2", OrderedDict([("text", "……途切れて、か。そうか。……そうだろうな"), ("next", "a3")])),
            ("a3", OrderedDict([("text", "金槌の柄を、見たのか。ここに、名前が二つある。……ひとつはオレのだ"), ("next", "s6")])),
            ("s6", OrderedDict([("text", "……すまねぇ。今日は、話す気になれねぇ。鉄は嘘をつかねぇが、オレの口は、まだ言うことを聞かねぇ"),
                                ("next", "s7")])),
            ("s7", OrderedDict([("text", "明日、坑道のもっと奥へ行ったら……また、ここへ寄れ。そのときに話す")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/doran_emil_mark_seen"])])]),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("scorch_ore", ("灼鋼の原石", "uncommon",
                    "溶岩の熱で鍛えられた鉱石。割ると中の筋が、まだ赤く光っている。11階の装備とアクセサリーの材料になる。")),
    ("drill_tip", ("掘削の刃先", "common",
                   "掘削ゴーレムの腕の先についていた、黒い鋼の刃。何千年も岩を削ってきたのに、少しも欠けていない。11階の装備とアクセサリーの材料になる。")),
    ("lava_scale", ("溶岩の鱗", "common",
                    "溶岩トカゲの背の鱗。冷えると黒曜石のように固くなり、縁だけがいつまでも温かい。11階の装備とアクセサリーの材料になる。")),
    ("ember_wing", ("火の粉の翼膜", "common",
                    "火喰いコウモリの翼の膜。光にかざすと、火の粉のような点が透けて見える。11階の装備とアクセサリーの材料になる。")),
    ("faded_lamp", ("消えかけの坑夫の灯", "uncommon",
                    "坑夫の残響が腰にさげていた、小さな灯。青白い火は、誰かを待つように細く揺れている。11階の装備とアクセサリーの材料になる。")),
    ("blast_stone", ("爆ぜ石のかけら", "common",
                     "岩に化けていた爆ぜ岩のかけら。黄色い亀裂の奥で、まだ小さく音がする。11階の装備とアクセサリーの材料になる。")),
    ("magma_core", ("溶岩の核", "rare",
                    "溶岩の流れの底で固まった、脈打つ赤い核。坑道の熱は、ここから生まれていたのかもしれない。"
                    "11階の名のある魔物とボスが持つ。11階の装備の材料になる。")),
])

PRICES = OrderedDict([("amemaru:scorch_ore", 100), ("amemaru:drill_tip", 55), ("amemaru:lava_scale", 55), ("amemaru:ember_wing", 50),
                      ("amemaru:faded_lamp", 120), ("amemaru:blast_stone", 50), ("amemaru:magma_core", 1150)])


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.forgotten_queen"] = OrderedDict([
    ("entity.amemaru.drill_golem", "掘削ゴーレム"), ("entity.amemaru.lava_lizard", "溶岩トカゲ"),
    ("entity.amemaru.fire_bat", "火喰いコウモリ"), ("entity.amemaru.miner_echo", "坑夫の残響"),
    ("entity.amemaru.burst_rock", "爆ぜ岩"), ("entity.amemaru.grand_borer", "掘削機兵グランドボーラー"),
    ("entity.amemaru.ore_cart", "坑道の荷車"),
])
LANG_AFTER["item.amemaru.forgotten_queen_spawn_egg"] = OrderedDict([
    ("item.amemaru.drill_golem_spawn_egg", "掘削ゴーレムのスポーンエッグ"), ("item.amemaru.lava_lizard_spawn_egg", "溶岩トカゲのスポーンエッグ"),
    ("item.amemaru.fire_bat_spawn_egg", "火喰いコウモリのスポーンエッグ"), ("item.amemaru.miner_echo_spawn_egg", "坑夫の残響のスポーンエッグ"),
    ("item.amemaru.burst_rock_spawn_egg", "爆ぜ岩のスポーンエッグ"),
    ("item.amemaru.grand_borer_spawn_egg", "掘削機兵グランドボーラーのスポーンエッグ"),
])
LANG_AFTER["block.amemaru.null_relay"] = OrderedDict([
    ("block.amemaru.track_lever", "分かれ道の切り替えの台"), ("block.amemaru.molten_rock", "溶けた岩"),
])
LANG_AFTER["boss.amemaru.forgotten_queen.lamp_holding"] = OrderedDict([
    ("boss.amemaru.intro.grand_borer", "第11階層「灼熱の坑道」　掘削の大空洞"),
    ("cast.amemaru.grand_borer.drill", "掘削の刃（前の扇）"),
    ("cast.amemaru.grand_borer.bore", "大掘進（長い帯）"),
    ("cast.amemaru.grand_borer.stomp", "地鳴り（まわりの円）"),
    ("cast.amemaru.grand_borer.rockfall", "落盤（みんなの足もと）"),
    ("cast.amemaru.grand_borer.charge", "掘進突撃（帯の上を突き進む）"),
    ("cast.amemaru.grand_borer.grab", "鉄の爪（足もとの印）"),
    ("cast.amemaru.grand_borer.furnace", "炉を開く（うしろが弱い。ただし熱い）"),
    ("cast.amemaru.grand_borer.exhaust", "排熱（うしろへ）"),
    ("cast.amemaru.grand_borer.meltdown", "炉の暴走（冷たい風穴へ！）"),
    ("cast.amemaru.grand_borer.flood", "溶岩が満ちる（島か土手の上へ）"),
    ("cast.amemaru.grand_borer.jam", "岩投げ（切り替えの台へ）"),
    ("cast.amemaru.grand_borer.stagger", "よろめいている"),
    ("cast.amemaru.grand_borer.volley", "落石の雨（全員の足もと）"),
    ("cast.amemaru.grand_borer.nova_out", "炉の熱波 ― 掘削機兵から離れろ"),
    ("cast.amemaru.grand_borer.nova_in", "吸気の渦 ― 掘削機兵のそばへ"),
    ("status.amemaru.grand_borer.plates_4", "装甲板 4枚 ― 大空洞の線路の分かれ道を切り替え、荷車をぶつけてはがそう"),
    ("status.amemaru.grand_borer.plates_3", "装甲板 3枚 ― 荷車をぶつけてはがそう"),
    ("status.amemaru.grand_borer.plates_2", "装甲板 2枚 ― 荷車をぶつけてはがそう"),
    ("status.amemaru.grand_borer.plates_1", "装甲板 1枚 ― あと1枚で、炉心がむき出しになる"),
    ("status.amemaru.grand_borer.plates_0", "装甲板 0枚"),
    ("status.amemaru.grand_borer.open_core", "炉心がむき出し！ 攻めどき（あと %1$s 秒）"),
    ("status.amemaru.grand_borer.furnace", "炉が開いた ― うしろからの攻撃が多く入る。ただし、うしろは熱い（あと %1$s 秒）"),
    ("status.amemaru.grand_borer.meltdown", "炉の暴走 ― 冷たい風穴へ！ 荷車をぶつけるか、崩せば止まる（あと %1$s 秒）"),
    ("status.amemaru.grand_borer.open_meltdown", "暴走が止まった！ 掘削機兵が膝をついている。攻めどき（あと %1$s 秒）"),
    ("boss.amemaru.grand_borer.line.start", "掘削の刃が、低くうなりはじめた。胸の奥で、青い回路が目を覚ます"),
    ("boss.amemaru.grand_borer.line.phase2", "炉が真っ赤に燃え上がる。大空洞の床の割れ目から、溶岩がにじみ出してきた"),
    ("boss.amemaru.grand_borer.line.phase3", "全力掘進。まわりの線路が、ごうごうと鳴りはじめた"),
    ("boss.amemaru.grand_borer.line.exposed", "装甲板がすべてはがれた！ 青い炉心がむき出しになっている"),
    ("boss.amemaru.grand_borer.line.meltdown", "炉が、甲高い音を立てはじめた。……暴走する！"),
    ("boss.amemaru.grand_borer.line.defeat", "刃が止まる。最後に、かすれた音が一度だけ鳴った。――掘れ。つながりを、掘れ"),
    ("boss.amemaru.grand_borer.tip.plates", "装甲板：残っている間は、攻撃がほとんど通らない。大空洞のまわりの線路の分かれ道を切り替えて、荷車を支線へ送り、"
                                           "掘削機兵にぶつけよう。支線の先（大空洞の中ほど）の近くへ、掘削機兵を引きつけておくのがこつ"),
    ("boss.amemaru.grand_borer.tip.stripped", "荷車がぶつかって、装甲板がはがれた！ 4枚はがせば、炉心がむき出しになる"),
    ("boss.amemaru.grand_borer.tip.exposed", "炉心がむき出しの間は、受けるダメージがとても多い。長い詠唱も、いまのうちに"),
    ("boss.amemaru.grand_borer.tip.meltdown", "炉の暴走：装甲板が長くはがれないと、炉が暴走する。冷たい風穴（線路の輪の四隅）へ逃げるか、"
                                             "荷車をぶつけるか、よろめきか大きく削って止めよう"),
    ("boss.amemaru.grand_borer.tip.grab", "鉄の爪に捕まった仲間は動けず、熱がたまる。そばでしゃがめば、爪をこじ開けられる（ヒーラーの清めでもほどける）"),
    ("boss.amemaru.grand_borer.tip.furnace", "炉が開いた：うしろからの攻撃が多く入る。ただし、うしろの近くは熱がどんどんたまる。攻めるか、離れるか"),
    ("boss.amemaru.grand_borer.tip.exhaust", "うしろに居続けると、排熱が来る。ときどき位置を変えよう"),
    ("boss.amemaru.grand_borer.tip.flood", "溶岩が満ちてくる：大空洞の低い床は、しばらく溶けた岩になる。島・土手・冷たい風穴の上は乾いている"),
    ("boss.amemaru.grand_borer.tip.final", "全力掘進：荷車が2倍の数で走る。装甲板は張り直されたが、ぶつけるおりも増える"),
    ("boss.amemaru.grand_borer.tip.jam", "岩投げ：装甲をはがした荷車の分かれ道の台に、岩がはさまった。しばらく、ほかの分かれ道を使おう"),
    ("boss.amemaru.grand_borer.tip.stuck", "掘進突撃が土手にぶつかった！ 刃が岩にかんで、しばらく動けない"),
    ("boss.amemaru.grand_borer.plate_off", "装甲板がはがれた！（残り %s枚）"),
    ("boss.amemaru.grand_borer.plates_back", "装甲板が張り直された（%s枚）"),
    ("boss.amemaru.grand_borer.grab_warn", "鉄の爪がのびてくる！ 印の外へ"),
    ("boss.amemaru.grand_borer.held", "鉄の爪に捕まった！ 仲間がそばでしゃがむか、清めでほどける"),
    ("boss.amemaru.grand_borer.freed", "%sが、爪をこじ開けてくれた！"),
    ("boss.amemaru.grand_borer.freed_other", "%sを、爪から助け出した！"),
    ("boss.amemaru.grand_borer.meltdown_cart", "荷車がぶつかって、炉の暴走が止まった！"),
    ("boss.amemaru.grand_borer.meltdown_broken", "炉の暴走を崩した！"),
    ("boss.amemaru.grand_borer.flood_warn", "大空洞の床に、溶岩が満ちてくる！ 島か土手の上へ"),
    ("boss.amemaru.grand_borer.flood_end", "溶岩が、引いていく……"),
    ("boss.amemaru.grand_borer.burning", "溶けた床の上だ！ 熱い！"),
])
LANG_AFTER["message.amemaru.lamp.arena_text"] = OrderedDict([
    ("message.amemaru.heat.tier_1", "体が熱い……足が少し重い"),
    ("message.amemaru.heat.tier_2", "汗が止まらない。足が重い（冷える所か、冷気の魔法で冷やそう）"),
    ("message.amemaru.heat.tier_3", "熱で頭がくらくらする！ 足がひどく重い"),
    ("message.amemaru.heat.cool", "体の熱が、すっかり引いた"),
    ("message.amemaru.heat.cooled_by", "%sの冷気で、体が冷えた"),
    ("message.amemaru.heat.cooled_others", "冷気の魔法で、まわりの %s人の熱を冷ました"),
    ("message.amemaru.tracks.boss_idle", "%sは動かない。大空洞の線路は、掘削機兵が目を覚ますと動き出す"),
    ("message.amemaru.tracks.switched", "%sを切り替えた → %s（%s秒で戻る）"),
    ("message.amemaru.tracks.unswitched", "%sを戻した → %s"),
    ("message.amemaru.tracks.switched_by", "%sが%sを切り替えた → %s"),
    ("message.amemaru.tracks.reverted", "%sが、もとに戻った"),
    ("message.amemaru.tracks.stopped", "%sの荷車が、%sにぶつかって止まった"),
    ("message.amemaru.tracks.impact_miss", "荷車は空を切った……掘削機兵を、支線の先の近くへ引きつけよう"),
    ("message.amemaru.tracks.bumped", "荷車にはね飛ばされた！"),
    ("message.amemaru.tracks.delivered_yard", "%sの荷車が%sに届いた！ 選鉱場の奥の門が開いた（この日のうちは開いたまま）"),
    ("message.amemaru.tracks.delivered_practice", "%sの荷車が%sに届いた！ 鐘が鳴り、物置の鉄格子が開いた"),
    ("message.amemaru.tracks.jammed", "%sに岩がはさまって、動かない（あと %s秒）"),
    ("message.amemaru.tracks.jam_hit", "掘削機兵の投げた岩が、%sの台にはさまった！ ほかの分かれ道を使おう"),
    ("message.amemaru.miner_echo.ask", "「……ここで、なにを掘ってたんだっけ」"),
    ("message.amemaru.drill_golem.foreman_last", "「……掘れ……もっと、深く……」 錆びた声が、止まった"),
])
LANG_AFTER["message.amemaru.seal.lamps"] = OrderedDict([
    ("message.amemaru.seal.tracks", "封印は、まだ閉じている。選鉱場の分かれ道を切り替え、荷車を砕石機まで届けよう（%s/%s）"),
])
LANG_AFTER["hud.amemaru.story.guide"] = OrderedDict([
    ("hud.amemaru.heat", "熱 %s"),
    ("hud.amemaru.heat.slow", "熱 %s（足 −%s%%）"),
    ("hud.amemaru.tracks.head", "%s"),
    ("hud.amemaru.tracks.switched", "%s：切り替え中 → %s（%s秒）"),
    ("hud.amemaru.tracks.normal", "%s：まっすぐ → %s"),
    ("hud.amemaru.tracks.jammed", "%s：岩がはさまって動かない（%s秒）"),
    ("hud.amemaru.tracks.dest", "今のままなら：%s"),
    ("hud.amemaru.tracks.cart", "先頭の荷車：%sまで %s秒"),
    ("hud.amemaru.tracks.open", "奥の門：開いた"),
    ("hud.amemaru.tracks.closed", "奥の門：閉じている"),
])
LANG_AFTER["commands.amemaru.floor.lamps_reset"] = OrderedDict([
    ("commands.amemaru.floor.tracks_solved", "%s階の線路の荷車を、目当てに届けたことにしました（%s/%s）"),
    ("commands.amemaru.floor.tracks_reset", "線路を、朝のようすに戻しました（門も閉じます）"),
    ("commands.amemaru.floor.no_tracks", "%s階には、線路がありません"),
    ("commands.amemaru.floor.no_junction", "分かれ道「%s」が見つかりません"),
    ("commands.amemaru.floor.junction_switched", "分かれ道「%s」を切り替えました"),
    ("commands.amemaru.floor.heat_set", "%s人の熱を %s にしました"),
])
LANG_AFTER["commands.amemaru.solo.part.lamps"] = OrderedDict([
    ("commands.amemaru.solo.part.tracks", "線路の荷車"),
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
    for d in (story(), {k[1]: v for k, v in dialogues().items()}, LANG_AFTER, MATERIALS):
        walk(d)
    for data in ENEMIES.values():
        texts.append(data["description"])
    for t in texts:
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))


def merge_lang():
    LANG_AFTER["item.amemaru.izelna_drop.desc"] = item_lang()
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
    for egg in ("drill_golem", "lava_lizard", "fire_bat", "miner_echo", "burst_rock", "grand_borer"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor11_mine.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor11_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor11_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor11_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor11", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    merge_item_types()
    merge_prices()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "items", len(MATERIALS))


if __name__ == "__main__":
    main()
