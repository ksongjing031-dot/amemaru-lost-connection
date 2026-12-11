"""16階「天空の回廊」のデータ（敵・落とし物・宝箱・物語・16日目のガルド・ノア・エルネストの会話とクエスト・素材・言葉）を書き出す
（12月6日。Phase 8 その15。第4章「忘却された神域」のはじめ）。

  python3 tools/mapgen/build_floor16.py        # 先に floors/floor16.json を作る
  python3 tools/datagen/build_floor16_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の16階（確定）：雲海の上に浮かぶ回廊。途切れた橋と風の流れ。世界の縁の方角を見ると、空が古代文字の壁で終わっている（伏線4）。
雑魚は天翼兵・雲鯨の幼体・風切りの残響・白の伝令（倒すとNULLの短い言葉が聞こえる）。ボスは天門の双翼アルエとルエ（2体1組で、10秒以内に
両方を倒さないと互いを蘇らせる）。ギミックは光の橋（tower/sky/SkyService）。古代記録「NULLの起動記録」（records/f16_null_boot.json。
文は変えない）。物語は16日目：天門はギルドの鍵に応えず、ノアが触れると開く。NULLが初めて全員に語りかける（声のみ）。ロストの侵食：空の
一部が真っ白。物語フラグ heaven_gate（0-A 11章。NULLの声も解禁）。

16日目の流れ（【補完】）：
  1. 16日目から、ギルドのガルドが「ギルドの鍵」を渡す（クエスト「天門」）
  2. 4つの灯の橋（風の谷・雲鯨の浅瀬・大裂け目・風切りの回廊）をその日のうちに架けると、天門の枠の灯がそろう
  3. 天門の鍵穴にギルドの鍵で触れると：鍵は回らない。ノアが現れ、門に手を当てると、古代文字が灯って門が開く（場面 floor16/heaven_gate。
     サーバーの物語フラグ ch4/heaven_gate）
  4. 少しあとで、サーバーにいる人みなの画面と全体チャットに、NULLの声（場面 floor16/null_voice）。名乗り・塔の管理者であること・
     名前を覚えていること・思想の言葉（0-A 5章の4行のうち2行）。目的には触れない
  5. 古い管理室の端末で「NULLの起動記録」を読むと、エルネストへ（クエスト「NULLの起動記録」）

明かす順番（Phase 0-A 12章の情報公開の管理表）に合わせる：
  - 16日目に出してよい：NULLの過去（優しかった頃・実験への反対 ○16〜17日目）・NULLの名前と管理者であること（○10日目・13日目）・
    エルディアの外側（△16日目：世界の縁の壁と「観測範囲外」だけ）
  - 出さない：NULLの目的（最終断絶 ○18日目）・「最終断絶」という言葉（17日目まで）・ノアの正体（✕）・18日目のNULLの「まだ、そこにいたのか」
  - NULLの口調：です・ます。「！」を使わない（下の check_words が確かめる）
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import actor, choice, flags, remove, sub  # noqa: E402

FLOOR = 16
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("最終断絶", "NULLの心", "切り離された", "まだ、そこにいたのか", "私は消します", "わたしは消します", "つながりを消す",
            "すべてを消す")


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


# 空の色：澄んだ青と、雲の白の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_azure", "chance": 0.6}, {"item": "amemaru:crystal_fruit_white", "chance": 0.3}]
PLUME = [{"item": "amemaru:twin_wing_plume", "chance": 0.6}]

ENEMIES = OrderedDict()
ENEMIES["wing_soldier"] = enemy(
    "天翼兵（16階の雑魚。Phase 0-A 9章の16階「天翼兵」。enemy/sky/WingSoldier.java）。天門を守っていた古い兵。矛の薙ぎ（halberd。"
    "前の扇）。急降下（dive：少し離れた人の足もとに円の印を置き、舞い上がってから突き下ろす。radius）。数値は【補完】",
    "天翼兵", 65,
    "白金の鎧に、背中の一対の白い翼。長柄の矛を携えた、天門の古い兵。主のいない門を、千年守りつづけている。",
    st(6400, 392, 30, 0.30, 26, 16), 145,
    OrderedDict([
        ("halberd", {"power": 1.2, "windup": 0.85, "cooldown": 2.6, "range": 3.6, "angle": 110}),
        ("dive", {"power": 1.4, "windup": 1.2, "cooldown": 9.0, "range": 14.0, "radius": 3.0}),
    ]),
    OrderedDict(),
    "wing_soldier", FRUITS + PLUME)
ENEMIES["cloud_whale"] = enemy(
    "雲鯨の幼体（16階の雑魚。Phase 0-A 9章の16階「雲鯨の幼体」。enemy/sky/CloudWhale.java）。雲海を泳ぐ雲の小さな鯨。体当たり"
    "（charge。線）。霧吹き（mist：前の扇の人を少し打ち、mist_seconds 秒、攻撃が外れやすい〈煙〉）。数値は【補完】",
    "雲鯨の幼体", 65,
    "雲でできた、小さな鯨。雲海の浅瀬を、ゆっくり泳いでいる。人なつこいが、驚くと霧を吹く。",
    st(8200, 360, 40, 0.22, 24, 14), 150,
    OrderedDict([
        ("charge", {"power": 1.3, "windup": 1.0, "cooldown": 8.0, "range": 10.0}),
        ("mist", {"power": 0.8, "windup": 1.0, "cooldown": 10.0, "range": 6.0, "angle": 80}),
    ]),
    OrderedDict([("hover_height", 1.2), ("mist_seconds", 6.0)]),
    "cloud_whale", FRUITS)
ENEMIES["gale_echo"] = enemy(
    "風切りの残響（16階の雑魚。Phase 0-A 9章の16階「風切りの残響」。enemy/sky/GaleEcho.java）。回廊を吹き抜けた古い風の名残り。"
    "宙を舞い、風の刃を飛ばす（needle）。つむじ（whirl：自分のまわりの円を打ち、外へ押し出す。しゃがむと押されにくい crouch）。"
    "数値は【補完】",
    "風切りの残響", 66,
    "回廊を吹き抜けた、古い風の名残り。半ば透ける刃の形をして、ひゅうと鳴きながら宙を舞う。",
    st(4800, 372, 22, 0.32, 26, 16), 130,
    OrderedDict([
        ("needle", {"power": 1.0, "windup": 0.8, "cooldown": 2.6, "range": 13.0, "speed": 1.2}),
        ("whirl", {"power": 1.0, "windup": 1.0, "cooldown": 9.0, "range": 4.0, "push": 0.9, "crouch": 0.3}),
    ]),
    OrderedDict([("keep_distance", 6), ("hover_height", 2.5)]),
    "gale_echo", FRUITS)
ENEMIES["white_herald"] = enemy(
    "白の伝令（16階の雑魚。Phase 0-A 9章の16階「白の伝令（倒すとNULLの短い言葉が聞こえる）」。0-A 5章の NULL の力「白の眷属」。"
    "enemy/sky/WhiteHerald.java）。白い羽根を飛ばす（needle）。白の告知（announce：まわりの円の人を少し打ち、ロスト状態「静寂」"
    "silence_seconds 秒）。倒れると、そば voice_range の人に、NULLの短い言葉が聞こえる（天門が開くまでは古い記録のかけら・開いたあとは"
    "思想の言葉）。数値は【補完】",
    "白の伝令", 66,
    "白い八面体の胴に、白い羽根の輪。顔はない。どこかへ、何かを伝えに行くところだったように見える。",
    st(5200, 368, 26, 0.28, 26, 16), 140,
    OrderedDict([
        ("needle", {"power": 0.95, "windup": 0.8, "cooldown": 2.8, "range": 13.0, "speed": 1.0}),
        ("announce", {"power": 0.6, "windup": 1.2, "cooldown": 14.0, "range": 6.0}),
    ]),
    OrderedDict([("keep_distance", 7), ("hover_height", 3.0), ("silence_seconds", 5.0), ("voice_range", 24.0)]),
    "white_herald", FRUITS, lost=True)
ENEMIES["gale_echo_bearer"] = enemy(
    "白銀羽を運ぶ風切りの残響（16階の追跡のできごと【提案】）。風切りの残響の見た目を借りる。だれも襲わない（attack 0・aggro_range 0・"
    "技なし）。人が気づく距離に入るか傷つくと、宿営の羽根置き場（巣）へ飛んで逃げる。巣に着く前に倒すと、ごほうび。数値は【補完】",
    "白銀羽を運ぶ風切りの残響", 65,
    "白銀の羽根を一枚、大事そうに巻きこんで運ぶ風。人の気配を感じると、天幕の奥へ逃げていく。",
    st(3200, 0, 20, 0.36, 18, 0), 70, OrderedDict(),
    OrderedDict([("keep_distance", 4), ("hover_height", 2.0), ("scale", 1.1)]),
    "gale_echo", [{"item": "amemaru:crystal_fruit_azure", "chance": 3.0}], model="amemaru:gale_echo", bestiary=False)
ENEMIES["cloud_whale_mother"] = enemy(
    "雲鯨の母（16階の名のある魔物。雲鯨の浅瀬の奥の淵。灯の橋 east の先。雲鯨の幼体の体を借りる 2.4倍）。霧吹きが長い。潜雲（dive：雲海へ"
    "潜って姿を消し〈打たれない〉、ひとりの足もとに円の印を置いて、予兆のあとで下から突き上げる）。HPが半分を切ると一度だけ、幼体を"
    "call_count 体呼ぶ。数値は【補完】",
    "雲鯨の母", 68,
    "雲海の淵に棲む、大きな雲の鯨。体のあちこちに、古い錨の鎖がからまっている。子を呼ぶ声は、遠い雷のように響く。",
    st(56000, 420, 46, 0.22, 30, 18), 1000,
    OrderedDict([
        ("charge", {"power": 1.6, "windup": 1.1, "cooldown": 9.0, "range": 12.0}),
        ("mist", {"power": 1.0, "windup": 1.1, "cooldown": 11.0, "range": 8.0, "angle": 90}),
        ("dive", {"power": 1.8, "windup": 1.8, "cooldown": 16.0, "range": 20.0, "radius": 4.5}),
    ]),
    OrderedDict([("mother", 1.0), ("scale", 2.4), ("hover_height", 1.6), ("call_count", 2), ("mist_seconds", 8.0)]),
    "cloud_whale", [{"item": "amemaru:twin_wing_plume", "chance": 35.0}, {"item": "amemaru:cloud_pearl", "chance": 60.0},
                    # 12月6日：16階のレアのお守り「錨鎖のかけら」（5%。tools/datagen/build_floor_accessories.py）
                    {"item": "amemaru:anchor_chain_charm", "chance": 5.0},
                    {"item": "amemaru:crystal_fruit_azure", "chance": 12.0}], model="amemaru:cloud_whale")
ENEMIES["wing_captain"] = enemy(
    "双翼の天翼長（16階の名のある魔物。天翼兵の宿営。2体1組。天翼兵の体を借りる 1.5倍）。対の契り（pair_revive 秒：片方が倒れても、"
    "もう片方が呼び戻しを歌う。その秒のうちに2体とも倒すと消える。間に合わないと revive_hp で起き上がる。ボス「天門の双翼」の、10秒以内に"
    "両方を倒さないと互いを蘇らせる決まりを先に学ぶ中ボス）。急降下が速い。数値は【補完】",
    "双翼の天翼長", 68,
    "天翼兵を率いる、二人一組の長。ひとりが膝をつけば、もうひとりが歌って呼び戻す。……天門の双翼に仕えた、古い誓いの名残り。",
    st(42000, 430, 40, 0.32, 30, 18), 900,
    OrderedDict([
        ("halberd", {"power": 1.4, "windup": 0.85, "cooldown": 2.4, "range": 4.0, "angle": 120}),
        ("dive", {"power": 1.6, "windup": 1.0, "cooldown": 7.0, "range": 16.0, "radius": 3.5}),
    ]),
    OrderedDict([("pair_revive", 10.0), ("revive_hp", 0.5), ("scale", 1.5)]),
    "wing_soldier", [{"item": "amemaru:twin_wing_plume", "chance": 35.0}, {"item": "amemaru:silver_feather", "chance": 60.0},
                     # 12月6日：16階のレアのお守り「天翼長の誓い羽」（5%。tools/datagen/build_floor_accessories.py）
                     {"item": "amemaru:captain_vow_feather", "chance": 5.0},
                     {"item": "amemaru:crystal_fruit_azure", "chance": 12.0}], model="amemaru:wing_soldier")


def boss_rare():
    """天門の双翼のレア：双翼の外套（0-A 21章。3%。12月6日の16階の装備の組で足した）。羽根飾りはかならず2つ"""
    return [{"item": "amemaru:twin_wing_mantle", "chance": 3, "rarity": "epic"},
            {"item": "amemaru:twin_wing_plume", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 15, "pity": False}]


BOSS_SKILLS = OrderedDict([
    ("pact", {"power": 2.6, "windup": 0.0, "cooldown": 0.0, "range": 9.0, "seconds": 10.0, "solo": 2.0, "revive_hp": 0.4, "solo_hp": 0.6,
              "break": 0.06, "extend": 5.0}),
    ("thrust", {"power": 1.1, "windup": 0.7, "anim_windup": 0.6, "cooldown": 3.0, "range": 5.0, "angle": 50}),
    ("sweep", {"power": 1.5, "windup": 1.4, "anim_windup": 1.2, "cooldown": 10.0, "range": 6.0, "angle": 170, "first": 5.0}),
    ("lance", {"power": 1.7, "windup": 1.6, "anim_windup": 1.4, "cooldown": 16.0, "range": 22.0, "radius": 4.5, "first": 10.0}),
    ("arrow", {"power": 1.0, "windup": 0.9, "anim_windup": 0.8, "cooldown": 3.2, "range": 28.0, "width": 1.6}),
    ("rain", {"power": 1.2, "windup": 1.6, "anim_windup": 1.4, "cooldown": 14.0, "range": 30.0, "radius": 3.0, "stack": 0.6, "first": 8.0}),
    ("gale", {"power": 0.9, "windup": 1.4, "anim_windup": 1.2, "cooldown": 18.0, "range": 30.0, "width": 6.0, "push": 1.4, "crouch": 0.3,
              "first": 12.0}),
    ("feather", {"power": 0.6, "windup": 1.0, "cooldown": 20.0, "range": 24.0, "radius": 1.8, "seconds": 6.0, "solo": 0.5, "first": 14.0}),
    ("guard", {"power": 0.0, "windup": 0.0, "cooldown": 25.0, "range": 0.0, "gap": 0.25, "seconds": 8.0, "taken": 0.5}),
    ("pincer", {"power": 1.6, "windup": 2.5, "cooldown": 34.0, "range": 15.0, "width": 3.0, "center": 2.5, "hold": 0.6, "stun": 6.0,
                "taken": 1.5, "first": 12.0}),
    ("swap", {"power": 0.0, "windup": 0.0, "cooldown": 40.0, "range": 0.0, "first": 6.0}),
    ("skywind", {"power": 0.0, "windup": 2.0, "cooldown": 14.0, "range": 0.0, "push": 1.1, "crouch": 0.2, "first": 3.0}),
    ("dance", {"power": 0.6, "windup": 1.2, "cooldown": 22.0, "range": 14.0, "width": 2.4, "seconds": 4.0, "turn": 6.0, "first": 4.0}),
])
BOSS_COMMENT = (
    "16階のボス、天門の双翼アルエとルエ（Phase 0-A 9章の16階「2体1組で、10秒以内に両方を倒さないと互いを蘇らせる」。enemy/boss/"
    "HeavenWing.java。12月6日の基準 docs/boss_standard.md）。アルエ（この定義）が部屋のボスで、戦いが始まるとルエ（heaven_wing_rue）を呼ぶ。"
    "pact（対の契り：片方のHPがなくなると墜ち、もう片方が呼び戻しの歌〈崩せる構え。break × 最大HPを削るか、よろめかせると extend 秒のびる。"
    "一度まで〉。seconds 秒〈ひとりなら solo 倍〉のうちに2体とも倒すと勝ち。間に合わないと revive_hp〈ひとりなら × solo_hp〉で蘇り、まわりに"
    "power の蘇りの光輪〈固有のギミックをしくじったときの一撃なので、大技より強い〉）。槍：thrust（通常）・sweep（強）・lance（特殊。円）。"
    "弓：arrow（通常。線）・rain（範囲。みなの足もとの円。重なると stack 倍ずつ重ねて受ける）・gale（特殊。広い帯。吹き飛ぶ。しゃがむと crouch 倍）・"
    "feather（縛る。縫い止め seconds 秒。清め・仲間がそばでしゃがむ・時間でほどける）。guard（条件：2体のHPの割合の差が gap を超えると、元気な方が"
    "弱った方をかばう。seconds 秒、受けるダメージ × taken）。第2段階：skywind（天風。戦場の全員を押す。しゃがむと crouch 倍）・swap（入れ替わり）・"
    "pincer（判断：双翼の挟撃。まん中の金の円 center で受け止めると、受けた人は × hold、2体はぶつかって stun 秒止まり × taken 受ける。"
    "だれもいないと帯の上の人みなに power）。第3段階：dance（双翼の円舞。回る2本の帯）。数値は【補完】")
ENEMIES["heaven_wing"] = enemy(
    BOSS_COMMENT,
    "天門の双翼アルエ", 71,
    "天門を守る一対の翼の騎士の、白の翼。白金の鎧と、光の槍。もう片方の翼――灰の翼ルエとは、千年前に、ひとつの誓いで結ばれている。"
    "――片翼では、門は守れない。",
    st(130000, 384, 38, 0.14, 64, 48), 5600,
    BOSS_SKILLS,
    OrderedDict([("hp_bars", 3)]),
    "heaven_wing", boss_rare(), pity=True)
ENEMIES["heaven_wing_rue"] = enemy(
    "天門の双翼の、灰の翼ルエ（16階のボスの相方。図鑑には出さない〈図鑑はアルエの項に、2体をまとめて載せる〉。落とし物・経験値はない"
    "〈アルエが倒れたときに、まとめて〉）。技と数値はアルエと同じ（heaven_wing）。風の弓を持って現れる。数値は【補完】",
    "天門の双翼ルエ", 71,
    "天門を守る一対の翼の騎士の、灰の翼。灰銀の鎧と、風の弓。",
    st(130000, 384, 38, 0.14, 64, 48), 0,
    BOSS_SKILLS,
    OrderedDict([("hp_bars", 3)]),
    None, None, model="amemaru:heaven_wing", bestiary=False)

LOOT = {
    "wing_soldier": [pool("amemaru:silver_feather", 0.6, 1, 2), pool("amemaru:skyglow_stone", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "cloud_whale": [pool("amemaru:cloud_pearl", 0.6), pool("amemaru:silver_feather", 0.15), pool("amemaru:skyglow_stone", 0.1)],
    "gale_echo": [pool("amemaru:gale_core", 0.6), pool("amemaru:skyglow_stone", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "white_herald": [pool("amemaru:light_thread", 0.6), pool("amemaru:skyglow_stone", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "heaven_wing": [pool("amemaru:silver_feather", None, 4, 6), pool("amemaru:twin_wing_plume", None, 1, 2),
                    pool("amemaru:skyglow_stone", None, 2, 4), pool("amemaru:light_thread", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2),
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


# 16階のアクセサリー（12月6日。0-A 21章の第4章の一覧。tools/datagen/build_floor_accessories.py）
F16_ACCESSORIES = ["amemaru:skyglow_battle_ring", "amemaru:skyglow_wisdom_ring", "amemaru:silver_feather_necklace",
                   "amemaru:pledge_bracelet", "amemaru:light_thread_charm", "amemaru:heaven_gate_clasp"]
COMMON = [("amemaru:silver_feather", 14, 1, 3), ("amemaru:cloud_pearl", 12, 1, 3), ("amemaru:gale_core", 12, 1, 3),
          ("amemaru:light_thread", 12, 1, 3), ("amemaru:skyglow_stone", 8, 1, 2)]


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
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_azure", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 2},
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
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:twin_wing_plume"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F16_ACCESSORIES],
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
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F16_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（16日目）

HEAVEN_GATE = "amemaru:ch4/heaven_gate"
HEAVEN_WING_DOWN = "amemaru:ch4/heaven_wing_down"
NULL_BOOT_READ = "amemaru:story/f16_null_boot_read"
KEY_GIVEN = "amemaru:story/guild_key_given"
GATE_QUEST = "amemaru:heaven_gate"
BOOT_QUEST = "amemaru:null_boot"
# NULLの声（全体チャットにも同じ文を流す。tower/sky/SkyService.VOICE_LINES と同じ数・同じ順）。です・ます。「！」を使わない
VOICE = [
    "……聞こえますか。",
    "わたしは、NULL。この塔を預かる、零位の管理者です。",
    "天門が開くのを、千年、見ていませんでした。",
    "あなたたちの名前を、わたしは覚えています。この塔に入った人の名前は、ひとり残らず。",
    "信頼があるから、裏切りが生まれます。愛情があるから、別れが悲しいのです。",
    "……それでも、登ってくるのですね。",
    "では、待っています。この塔の、いちばん上で。",
]
# 白の伝令が倒れると聞こえる言葉（天門の前：古い記録のかけら＝優しかった頃のNULL。あと：繰り返し語る言葉〈0-A 5章の4行〉）
HERALD_BEFORE = [
    "……本日の参加者、記録しました。ひとり残らず。",
    "……祭りの灯が、きれいです。みんな、笑っています。",
    "……名前を、呼ばれました。わたしの、名前を。",
    "……また、明日。明日も、来てくれますか。",
]
HERALD_AFTER = [
    "信頼があるから、裏切りが生まれます。",
    "愛情があるから、別れが悲しいのです。",
    "仲間がいるから、失うことが怖いのです。",
    "誰かを大切に思うから、傷つくのです。",
]


def null_line(text, ticks):
    d = sub(text, ticks)
    d["speaker"] = "NULL"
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
    with open(os.path.join(DEFS, "floors", "floor16.json"), encoding="utf-8") as fp:
        return json.load(fp)


def story():
    fl = floor_json()
    gate = fl["sky"]["gate"]
    kx, ky, kz = gate["keyhole"]
    nx, ny, nz, nyaw = gate["noah"]
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて16階に入ったとき（本人だけ）。雲海の上に浮かぶ回廊・途切れた橋と風の流れ・世界の縁（Phase 0-A 9章の16階）。"
                     "光の橋の手引き。台詞は【補完】"),
        ("title", "天空の回廊"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:item.elytra.flying"), ("volume", 0.5), ("pitch", 1.2)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第4章　忘却された神域"), ("subtitle", "16階　天空の回廊"), ("ticks", 110)]),
            sub("足もとの石の向こうは、どこまでも続く雲の海。風が、ごうと鳴っている。", 130),
            sub("回廊は、ところどころで途切れている。……向こう岸に、金の縁の台が見える。", 130),
            sub("東の空が、おかしい。空の果てに、白い壁のようなものが立っている。", 130),
            sub("橋の両はしの台に、人が立てば――光の橋が架かるらしい。", 120, False),
        ]),
    ])
    zones = [
        ("landing", "雲間の降り口", "雲間の降り口（本人だけ。一人一度）。休み処と戻りの円【補完】",
         ["雲の切れ間に浮かぶ、白い石の岩棚。たき火が、風に揺れている。",
          "岩棚の下には、何もない。雲の海が、ゆっくりと流れていく。"]),
        ("corridor", "始まりの回廊", "始まりの回廊（本人だけ。一人一度）。はじめの光の橋と、先駆けの風【補完】",
         ["回廊が、ぷつりと途切れている。向こう岸まで、跳べる距離ではない。",
          "白い旗が、北へ向かってはためいている。……旗の所には、向こう岸へ吹く風がある。"]),
        ("hub", "風見の島", "風見の島（本人だけ。一人一度）。金の風見・中継の灯・防衛の台【補完】",
         ["島のまん中に、金の風見を戴いた白い柱が立っている。風見は、北を指したまま止まっている。",
          "柱の根もとに、中継の灯がある。灯せば、次からここへ来られる。"]),
        ("valley", "風の谷", "風の谷（本人だけ。一人一度）。風に削られた白い岩の柱・上昇気流【補完】",
         ["風に削られた白い岩の柱が、林のように立っている。柱のあいだを、風が鳴きながら抜けていく。",
          "青い陶の床の上で、髪がふわりと持ち上がった。……上へ吹く風がある。"]),
        ("archive", "古い管理室", "古い管理室（本人だけ。一人一度）。NULLの起動記録の端末（古代記録）【補完】",
         ["白い石の小さな建物。中には、古い机と、止まった計器が並んでいる。",
          "奥の端末だけが、かすかに光っている。……まだ、何かを覚えているように。"]),
        ("shallows", "雲鯨の浅瀬", "雲鯨の浅瀬（本人だけ。一人一度）。一段低い雲の浅瀬と、雲鯨の幼体【補完】",
         ["足もとに、白い雲がふわりと積もっている。踏むと、少しだけ沈む。",
          "雲でできた小さな鯨たちが、宙をゆっくり泳いでいる。"]),
        ("lair", "雲鯨の淵", "雲鯨の母の淵（本人だけ。一人一度）。名のある魔物「雲鯨の母」【補完】",
         ["淵の雲が、低くうなっている。遠い雷のような声。",
          "雲の中から、古い錨の鎖をからませた、大きな影が浮かび上がった。"]),
        ("rift", "大裂け目", "大裂け目（本人だけ。一人一度）。中継の岩をはさむ2つの光の橋【補完】",
         ["回廊が、大きく裂けている。まん中に、岩がひとつ浮かんでいるだけ。",
          "橋は、ふたつに分けて架けるしかない。……支える者が、それぞれ要る。"]),
        ("camp", "天翼兵の宿営", "天翼兵の宿営（本人だけ。一人一度）。天幕・中継の灯・双翼の天翼長【補完】",
         ["白い天幕が並ぶ、古い宿営。矛を掛けた台が、主を待っている。",
          "天幕のあいだに、ふたりの長が背中合わせに立っている。……どちらも、相方から目を離さない。"]),
        ("white", "白い空", "白い空（本人だけ。一人一度）。ロストの侵食（Phase 0-A 9章の16階「空の一部が真っ白」）。中継の灯から遠い"
                          "深い所（撤退か前進か）【補完】",
         ["空が、白い。雲の白ではない。……何も描かれていない紙のような、白。",
          "ここにいると、名前がかすれていく気がする。……進むか、引き返すか。決めるのは、自分たちだ。"]),
        ("lookout", "縁の見張り台", "縁の見張り台（本人だけ。一人一度）。世界の縁（伏線4。東の空が、古代文字の壁で終わっている）。"
                                  "説明はしない【補完】",
         ["東の果て。空が、そこで終わっていた。",
          "空の代わりに、白い壁が立っている。壁一面に、古代の文字。……ひとつだけ、読める言葉がある。"]),
        ("gale", "風切りの回廊", "風切りの回廊（本人だけ。一人一度）。細い回廊と横風【補完】",
         ["細い回廊に、横から風が吹きつけてくる。欄干は、ところどころで途切れている。",
          "風の前に、ひゅうと音がする。……しゃがめば、足をさらわれない。"]),
        ("plaza", "天門前の広場", "天門前の広場（本人だけ。一人一度）。天門と鍵穴・四つの灯【補完】",
         ["白金の大きな門が、空に向かってそびえている。天門だ。",
          "門の枠に、灯が四つ。門のまん中に、鍵穴がひとつ。"]),
        ("hidden", "隠れた岩棚", "隠れた岩棚（本人だけ。一人一度）。上昇気流の上【補完】",
         ["風に乗って、柱の上の静かな岩棚へ出た。",
          "ここまで来た冒険者が、ほかにもいたらしい。……書きつけが残っている。"]),
        ("arena", "双翼の止まり木", "双翼の止まり木（本人だけ。一人一度）。ボスの前の物語。台詞は【補完】",
         ["円い台の東と西に、高い柱がふたつ。柱の上に、翼を畳んだ騎士が、一人ずつ。",
          "白の翼が槍を、灰の翼が弓を、ゆっくりと構えた。",
          "ふたりの声が、ひとつに重なった。……片翼では、門は守れない。"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/sky_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    out["lamps"] = OrderedDict([
        ("_comment", "天門の四つの灯がすべてともったとき（階にいる人みな。tower/sky/SkyService が物語の場所 lamps として流す。その日に一度）【補完】"),
        ("title", "天門の灯"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "lamps")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.0), ("pitch", 1.2)]),
            sub("天門の四つの灯が、すべてともった。……鍵穴が、金にまたたいている。", 120, False),
        ]),
    ])
    out["heaven_gate"] = OrderedDict([
        ("_comment", "天門の鍵穴に、ギルドの鍵を持って触れたとき（本人と、そばの人の画面。tower/sky/SkyService.useKeyhole が流す。四つの灯が"
                     "そろってから、門が開くまで）。鍵は回らない。ノアが現れ、門に手を当てると、古代文字が灯って門が開く（0-A 9章の16階"
                     "「天門はギルドの鍵に応えず、ノアが触れると開く」・8章のノア「16日目 天門を開く」）。終わると、サーバーの物語フラグ "
                     "ch4/heaven_gate（0-A 11章の heaven_gate）で門が開き、少しあとでNULLの声。なぜノアに応えたのかは、だれも断定しない。"
                     "台詞は【補完】"),
        ("title", "天門"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:camera"), ("look_at", OrderedDict([("anchor", "floor"), ("offset", [kx + 0.5, ky + 0.5, kz + 0.5])])),
                         ("ticks", 20), ("wait", False)]),
            sub("ギルドの鍵を、鍵穴に差しこんだ。", 90),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.iron_trapdoor.close"), ("volume", 1.0), ("pitch", 0.6)]),
            sub("……回らない。鍵は、穴の形に合っているのに。天門は、何も応えない。", 120),
            actor("noa", "amemaru:noa", [nx, ny, nz + 6.0], nyaw),
            OrderedDict([("type", "amemaru:actor_move"), ("id", "noa"),
                         ("to", OrderedDict([("anchor", "floor"), ("offset", [nx, ny, nz])])), ("ticks", 50), ("wait", True)]),
            sub("ノア「……かして、とは言わないよ。鍵は、あなたが持っていて」", 120),
            OrderedDict([("type", "amemaru:actor_look"), ("id", "noa"),
                         ("look_at", OrderedDict([("anchor", "floor"), ("offset", [kx + 0.5, ky + 1.5, kz - 1.0])]))]),
            sub("ノアが、門の白い面に、そっと手を当てた。", 110),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.resonate"), ("volume", 1.4), ("pitch", 0.8)]),
            sub("門の古代文字が、手の触れた所から、ひとつずつ白く灯っていく。", 120),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.4), ("pitch", 0.6)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 20)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 40)]),
            sub("重い音を立てて、天門が開いていく。", 110),
            sub("ノア「……開いた。どうしてだろう。わたしにも、わからない」", 120),
            sub("ノア「でも、こわくはなかった。……行こう。この先へ」", 110),
            remove("noa"),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(HEAVEN_GATE, server=True),
        ]),
    ])
    steps = [
        OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.deactivate"), ("volume", 1.0), ("pitch", 0.5)]),
        OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
        OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 50)]),
        sub("どこからともなく、声が響いた。塔の上からも、街の空からも、同じ声が。", 120),
    ]
    for line in VOICE:
        steps.append(null_line(line, 90 if len(line) < 20 else 110))
    steps += [
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.deactivate"), ("volume", 0.8), ("pitch", 0.4)]),
        sub("声は、それきり聞こえなくなった。……あれが、NULL。", 120),
        OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        flags("amemaru:story/null_voice_heard"),
    ]
    out["null_voice"] = OrderedDict([
        ("_comment", "天門が開いた少しあと（サーバーにいる人みなの画面。tower/sky/SkyService.startVoice が流す。全体チャットにも同じ言葉）。"
                     "NULLが初めて全員に語りかける（0-A 9章の16階・5章「16日目以降、全体チャットと字幕でNULLが語りかける」）。名乗り・塔の"
                     "管理者であること（○13日目）・名前を覚えていること（優しかった頃 ○16日目）・繰り返し語る言葉（0-A 5章の4行のうち2行）。"
                     "目的（最終断絶 ○18日目）には触れない。です・ます。「！」を使わない。台詞は【補完】"),
        ("title", "NULLの声"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])
    out["null_boot"] = OrderedDict([
        ("_comment", "古い管理室の端末で「NULLの起動記録」を読んだとき（本人だけ。階の定義の relics の null_boot。TempleService.takeRelic が"
                     "物語フラグと記録帳を受けもつ）。優しかった頃のNULL（○16〜17日目）。記録の文は records/f16_null_boot.json のとおり。"
                     "目的には触れない。クエスト null_boot を始める。台詞は【補完】"),
        ("title", "NULLの起動記録"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.8), ("pitch", 0.8)]),
            sub("端末の画面に、古い文字が浮かび上がった。……管理者の、起動の日の記録。", 120),
            sub("「管理者NULL、起動。本日の祭り、参加者四百十二名。全員の名を記録した」", 140),
            sub("「管理者NULL：子どもが転んだ。痛みの値、小。すぐに笑った。……よかった」", 140),
            sub("祭りの名前も、子どもの名前も、ひとつ残らず記録されている。", 120),
            OrderedDict([("type", "amemaru:start_quest"), ("quest", BOOT_QUEST)]),
            sub("この記録を、街のエルネストに見せに行こう。", 110, False),
        ]),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "16階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。双翼の最期の言葉。止まり木の北に、次の階への"
                     "円。物語フラグ ch4/heaven_wing_down（サーバー全体）。17階（記憶の庭園）のことは、花の香りだけ。台詞は【補完】"),
        ("title", "天門の双翼"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "天空の回廊　踏破"), ("subtitle", "第4章　忘却された神域"), ("ticks", 110)]),
            sub("「……ふたりで、墜ちたか。……ならば、それでいい」", 130),
            sub("白の翼と灰の翼が、寄り添うように膝をついた。槍と弓が、静かに光にほどけていく。", 140),
            sub("「門を通る者よ。……片翼では、どこへも行けぬ。忘れるな」", 130),
            sub("止まり木の北で、次の階への円が光った。風に乗って、かすかに花の香りがする。", 140),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(HEAVEN_WING_DOWN, server=True),
        ]),
    ])
    return out


def dialogues():
    out = OrderedDict()
    out[("gard", "heaven_key")] = OrderedDict([
        ("_comment", "16日目（day_min 16）から、ガルドが「ギルドの鍵」を渡す（Phase 0-A 9章の16階「天門はギルドの鍵に応えず」の鍵）。結晶騎士団の"
                     "ころから団長が預かってきた鍵。古い記録には「天門はこの鍵で開く」とある。クエスト heaven_gate を始める。鍵をなくした人は、"
                     "もう一度もらえる（heaven_key_again）。台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 46),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 16), ("flags_none", [KEY_GIVEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "stern"), ("text", "{player}。……来い。渡すものがある"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "ギルドの鍵だ。結晶騎士団のころから、団長が代々預かってきた"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "古い記録には、こうある。「天空の回廊の果て、天門は、この鍵で開く」"), ("next", "s4")])),
            ("s4", OrderedDict([("text", "15年前の俺たちは、5階で止まった。……この鍵を使う日は、来なかった"),
                                ("next", "s5")])),
            ("s5", OrderedDict([("expression", "stern"), ("text", "お前たちが持っていけ。……そして、生きて戻れ。それが命令だ"),
                                ("choices", [choice("鍵を受け取る", "end", actions=[
                                    OrderedDict([("type", "amemaru:give_item"), ("item", "amemaru:guild_key"), ("count", 1)]),
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", [KEY_GIVEN])]),
                                    OrderedDict([("type", "amemaru:start_quest"), ("quest", GATE_QUEST)])])])])),
        ])),
    ])
    out[("gard", "heaven_key_again")] = OrderedDict([
        ("_comment", "ギルドの鍵をもらったあと、天門が開くまで（なくした人へ、もう一度渡す）。台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 44),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 16), ("flags_all", [KEY_GIVEN]), ("flags_none", [HEAVEN_GATE])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "stern"), ("text", "天門は、まだ開かないか。……鍵は、ちゃんと持っているな"),
                                ("choices", [choice("持っている", "s2"),
                                             choice("なくしてしまった", "s3", actions=[
                                                 OrderedDict([("type", "amemaru:give_item"), ("item", "amemaru:guild_key"), ("count", 1)])])])])),
            ("s2", OrderedDict([("text", "ならいい。四つの灯をそろえてから、鍵穴へ。……生きて戻れ")])),
            ("s3", OrderedDict([("expression", "stern"), ("text", "……写しを作ってある。古い鍵は、写しても形は同じだ。今度は、なくすな")])),
        ])),
    ])
    out[("gard", "heaven_opened")] = OrderedDict([
        ("_comment", "天門が開いたあと（ch4/heaven_gate）。鍵は応えず、ノアが開けたことを聞く。NULLの声を街でも聞いた。台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 45),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 16), ("flags_all", [HEAVEN_GATE]),
                                    ("flags_none", ["amemaru:story/gard_heaven_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "stern"), ("text", "聞こえたぞ。塔の上からの声だ。……街じゅうの者が、空を見上げていた"),
                                ("next", "s2")])),
            ("s2", OrderedDict([("text", "天門は、鍵に応えず……あの娘が触れて開いた、か"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "古い記録も、間違えることがある。……だが、その鍵は持っていろ。お前たちのものだ"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("expression", "stern"), ("text", "声の主が何者でも、命令は変わらん。生きて戻れ"),
                                ("choices", [choice("わかった", "end", actions=[
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/gard_heaven_seen"])])])])])),
        ])),
    ])
    out[("noa", "heaven")] = OrderedDict([
        ("_comment", "16日目、天門が開いたあとのノア（ch4/heaven_gate）。なぜ開いたのか、ノア自身にも分からない。正体には触れない（✕）。"
                     "台詞は【補完】"),
        ("npc", "amemaru:noa"),
        ("priority", 40),
        ("conditions", OrderedDict([("day_min", 16), ("flags_all", [HEAVEN_GATE]), ("flags_none", ["amemaru:story/noa_heaven_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "{player}。……天門のこと、聞きたい？"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "どうして開いたのか、わたしにも、わからない。手を当てたら、開いただけ"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "でも、こわくはなかった。……あの声のほうが、少し、こわかった"),
                                ("choices", [choice("いっしょに行こう", "s4", actions=[
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/noa_heaven_seen"])])]),
                                             choice("ありがとう", "s4", actions=[
                                                 OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/noa_heaven_seen"])])])])])),
            ("s4", OrderedDict([("text", "……うん。わたしは、忘れないよ。{player}のこと")])),
        ])),
    ])
    out[("ernesto", "null_boot")] = OrderedDict([
        ("_comment", "16日目（day_min 16）に、16階の「NULLの起動記録」を読んだ人（story/f16_null_boot_read）がエルネストと話す。優しかった頃の"
                     "NULL（○16〜17日目）。目的には触れない。クエスト null_boot の報告。台詞は【補完】"),
        ("npc", "amemaru:ernesto"),
        ("priority", 49),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 16), ("flags_all", [NULL_BOOT_READ]),
                                    ("flags_none", ["amemaru:story/ernesto_null_boot_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "worried"), ("text", "{player}……天空の回廊の、管理室の記録を読んだそうじゃな"),
                                ("choices", [choice("NULLの起動記録を見つけた", "s2", actions=[{"type": "amemaru:decipher_records"}])])])),
            ("s2", OrderedDict([("text", "「全員の名を記録した」。……四百十二人、ひとり残らず、か"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "worried"), ("text", "転んだ子が笑って、「よかった」。……管理者が、そう書いたのじゃ"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("text", "わしは、NULLを、はじめから冷たい機械じゃと思うておった。……どうやら、違ったらしい"),
                                ("next", "s5")])),
            ("s5", OrderedDict([("expression", "worried"), ("text", "優しかった者が、なぜ、ああなったのか。……調べねばならんのう。もう少しだけ"),
                                ("choices", [choice("いっしょに調べよう", "end", actions=[
                                    OrderedDict([("type", "amemaru:report_quest"), ("quest", BOOT_QUEST)]),
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/ernesto_null_boot_seen"])])])])])),
        ])),
    ])
    return out


def quests():
    out = OrderedDict()
    out["heaven_gate"] = OrderedDict([
        ("_comment", "16日目：ガルドから「ギルドの鍵」を受け取り、16階の天門の向こうで、天門の双翼を倒す（ガルドの会話 gard/heaven_key で始まる）"
                     "【補完】"),
        ("name", "天門"),
        ("kind", "story"),
        ("giver", "amemaru:gard"),
        ("report", "amemaru:gard"),
        ("board", False),
        ("description", "ガルドから預かった「ギルドの鍵」を持って、16階・天空の回廊の果ての天門へ。四つの灯の橋を架けて天門の灯をそろえ、"
                        "門の向こうの止まり木で、天門の双翼を倒そう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "boss"), ("count", 1), ("floor", FLOOR), ("label", "天門の双翼を倒す")])]),
        ("rewards", OrderedDict([("knots", 1400), ("exp", 2200), ("affinity", OrderedDict([("amemaru:gard", 40)])),
                                 ("flags", ["amemaru:story/heaven_gate_reported"])])),
        ("order", 163),
    ])
    out["null_boot"] = OrderedDict([
        ("_comment", "16日目（16階）：古い管理室の端末で「NULLの起動記録」を読み、エルネストと話す（記録を読むと始まる。エルネストの会話"
                     " ernesto/null_boot で報告）【補完】"),
        ("name", "NULLの起動記録"),
        ("kind", "story"),
        ("giver", "amemaru:ernesto"),
        ("report", "amemaru:ernesto"),
        ("board", False),
        ("description", "16階の天空の回廊、風の谷の北の古い管理室で「NULLの起動記録」を読もう。読んだら、街のギルドの資料室にいるエルネストと"
                        "話そう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "record"), ("count", 1), ("floor", FLOOR), ("label", "16階の古代記録を読む")])]),
        ("rewards", OrderedDict([("knots", 1300), ("exp", 2000), ("affinity", OrderedDict([("amemaru:ernesto", 40)])),
                                 ("flags", ["amemaru:story/null_boot_reported"])])),
        ("order", 164),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("silver_feather", ("白銀羽", "common",
                        "天翼兵の翼から抜けた、白銀の羽根。光にかざすと、羽根の筋が細い文字のように見える。16階の装備とアクセサリーの材料になる。")),
    ("cloud_pearl", ("雲鯨の涙石", "common",
                     "雲鯨がこぼした、白く曇った丸い石。耳に当てると、遠い雨の音がする。16階の装備とアクセサリーの材料になる。")),
    ("gale_core", ("風切りの芯", "common",
                   "風切りの残響がほどけたあとに残る、透きとおった薄い刃。握ると、指のあいだを風が抜けていく。16階の装備とアクセサリーの"
                   "材料になる。")),
    ("light_thread", ("光の糸", "common",
                      "白の伝令の羽根の輪からほどけた、淡く光る糸。どこかへ、何かを伝えに行くところだったように、かすかに震えている。"
                      "16階の装備とアクセサリーの材料になる。")),
    ("skyglow_stone", ("天輝石", "uncommon",
                       "天空の回廊の石の中で、ときおり見つかる、空の色をした石。日が当たると、内がわから金に輝く。16階の装備とアクセサリーの"
                       "材料になる。")),
    ("twin_wing_plume", ("双翼の羽根飾り", "rare",
                         "白と灰の二枚の羽根を、金の糸でひとつに結んだ飾り。片方だけでは、風に乗れない。16階の名のある魔物とボスが持つ。"
                         "16階の装備の材料になる。")),
    ("guild_key", ("ギルドの鍵", "rare",
                   "結晶騎士団のころから、団長が代々預かってきた古い鍵。古い記録には「天空の回廊の果て、天門は、この鍵で開く」とある。"
                   "（16日目にガルドから預かる）")),
])

PRICES = OrderedDict([("amemaru:silver_feather", 80), ("amemaru:cloud_pearl", 80), ("amemaru:gale_core", 75),
                      ("amemaru:light_thread", 80), ("amemaru:skyglow_stone", 170), ("amemaru:twin_wing_plume", 1700)])


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.executor_cage"] = OrderedDict([
    ("entity.amemaru.wing_soldier", "天翼兵"), ("entity.amemaru.cloud_whale", "雲鯨の幼体"), ("entity.amemaru.gale_echo", "風切りの残響"),
    ("entity.amemaru.white_herald", "白の伝令"), ("entity.amemaru.heaven_wing", "天門の双翼"),
])
LANG_AFTER["item.amemaru.executor_spawn_egg"] = OrderedDict([
    ("item.amemaru.wing_soldier_spawn_egg", "天翼兵のスポーンエッグ"), ("item.amemaru.cloud_whale_spawn_egg", "雲鯨の幼体のスポーンエッグ"),
    ("item.amemaru.gale_echo_spawn_egg", "風切りの残響のスポーンエッグ"), ("item.amemaru.white_herald_spawn_egg", "白の伝令のスポーンエッグ"),
    ("item.amemaru.heaven_wing_spawn_egg", "天門の双翼のスポーンエッグ"),
])
LANG_AFTER["block.amemaru.observation_plate"] = OrderedDict([
    ("block.amemaru.bridge_pedestal", "光の橋の台"), ("block.amemaru.heaven_keyhole", "天門の鍵穴"),
    ("block.amemaru.light_bridge", "光の橋"), ("block.amemaru.heaven_gate_panel", "天門の扉"),
])
STATUS = OrderedDict([
    ("status.amemaru.heaven_wing.watch", "天門の双翼。片方を倒したら、もう片方も10秒のうちに倒そう"),
    ("status.amemaru.heaven_wing.fallen", "墜ちている。もう片方が歌っている（あと %1$s 秒で蘇る）"),
    ("status.amemaru.heaven_wing.singing", "呼び戻しの歌 ― 歌い手も倒せば、2体とも墜ちる（あと %1$s 秒）"),
    ("status.amemaru.heaven_wing.guard", "比翼の守り ― かばわれている間は、ダメージが半分（あと %1$s 秒）"),
    ("status.amemaru.heaven_wing.stunned", "ぶつかり合った！ 攻めどき（あと %1$s 秒）"),
])
LANG_AFTER["boss.amemaru.executor.bond"] = OrderedDict([
    ("boss.amemaru.intro.heaven_wing", "第16階層「天空の回廊」　双翼の止まり木"),
    ("cast.amemaru.heaven_wing.thrust", "光槍の突き（前の細い扇）"),
    ("cast.amemaru.heaven_wing.sweep", "光槍の薙ぎ（前の広い扇）"),
    ("cast.amemaru.heaven_wing.lance", "天降る槍（足もとの円の外へ）"),
    ("cast.amemaru.heaven_wing.arrow", "風矢（線の外へ）"),
    ("cast.amemaru.heaven_wing.rain", "風矢の雨（散れ。円が重なると重く受ける）"),
    ("cast.amemaru.heaven_wing.gale", "追い風の一閃（帯の外へ。しゃがむと耐えられる）"),
    ("cast.amemaru.heaven_wing.feather", "羽根の縛め（縫い止め。そばでしゃがめば、ほどける）"),
    ("cast.amemaru.heaven_wing.pincer", "双翼の挟撃（まん中の金の円で受け止めるか、帯の外へ）"),
    ("cast.amemaru.heaven_wing.dance", "双翼の円舞（回る帯をよけろ）"),
    ("cast.amemaru.heaven_wing.swap", "入れ替わり（槍と弓を取りかえた）"),
    ("cast.amemaru.heaven_wing.volley", "羽根の印（全員の足もと）"),
    ("cast.amemaru.heaven_wing.nova_out", "双翼の羽ばたき ― 離れろ"),
    ("cast.amemaru.heaven_wing.nova_safe", "天門の光 ― 金の円へ"),
] + list(STATUS.items()) + [
    ("boss.amemaru.heaven_wing.line.start", "ふたりの声が、ひとつに重なった。「門を通る者よ。片翼では、門は守れない。……双翼で、量らせてもらう」"),
    ("boss.amemaru.heaven_wing.line.phase2", "「風よ、来い」。止まり木のまわりで、空がうなりはじめた"),
    ("boss.amemaru.heaven_wing.line.phase3", "「千年、ふたりで守ってきた」。白の翼と灰の翼が、背中を合わせた"),
    ("boss.amemaru.heaven_wing.line.defeat", "「……ふたりで、墜ちたか。……ならば、それでいい」"),
    ("boss.amemaru.heaven_wing.tip.pact", "対の契り：片方のHPがなくなると墜ち、もう片方が呼び戻しの歌を歌う。10秒のうちに歌い手も倒せば、2体とも墜ちる。"
                                         "間に合わないと蘇る（まわりに強い光輪）。2体を同じだけ削ろう"),
    ("boss.amemaru.heaven_wing.tip.guard", "比翼の守り：片方ばかり削ると、元気な方がかばう（受けるダメージが半分）。2体を同じだけ削ろう"),
    ("boss.amemaru.heaven_wing.tip.rain", "風矢の雨：みなの足もとに円。円が重なると、重ねて受ける。散ってよけよう"),
    ("boss.amemaru.heaven_wing.tip.gale", "追い風の一閃：帯の上の人は、吹き飛ばされる。しゃがむと、押されにくい"),
    ("boss.amemaru.heaven_wing.tip.feather", "羽根の縛め：縫い止められた仲間のそばで、しゃがむと、ほどける（清めでも、時間でも）"),
    ("boss.amemaru.heaven_wing.tip.skywind", "天風：前ぶれのあと、止まり木の全員が一方へ押される。しゃがむと耐えられる"),
    ("boss.amemaru.heaven_wing.tip.pincer", "双翼の挟撃：2体が両はしから突っこむ。まん中の金の円で誰かが受け止めると、2体はぶつかり合って止まる（攻めどき）。"
                                           "だれもいないと、帯の上の人みなに強い一撃"),
    ("boss.amemaru.heaven_wing.tip.swap", "入れ替わり：2体が槍と弓を取りかえた。受け持ちを替えよう"),
    ("boss.amemaru.heaven_wing.tip.dance", "双翼の円舞：まん中から伸びる2本の帯が、回る。帯の来ない所へ回りこもう"),
    ("boss.amemaru.heaven_wing.fallen", "%sが墜ちた！ %sが呼び戻しの歌を歌う――%s秒のうちに倒せ"),
    ("boss.amemaru.heaven_wing.song_broken", "呼び戻しの歌が乱れた！ 墜ちた翼が蘇るまで、%s秒のびた"),
    ("boss.amemaru.heaven_wing.rising", "墜ちた翼が、蘇ろうとしている！ そばから離れろ"),
    ("boss.amemaru.heaven_wing.revived", "墜ちた翼が、蘇った……！"),
    ("boss.amemaru.heaven_wing.guard", "%sが、%sをかばっている（受けるダメージが半分）"),
    ("boss.amemaru.heaven_wing.swap", "2体が、槍と弓を取りかえた！"),
    ("boss.amemaru.heaven_wing.skywind", "横風が来る！ しゃがんで耐えろ"),
    ("boss.amemaru.heaven_wing.pincer", "双翼の挟撃！ まん中の金の円で受け止めるか、帯の外へ"),
    ("boss.amemaru.heaven_wing.collide", "2体がぶつかり合った！ %s秒の攻めどき"),
    ("boss.amemaru.heaven_wing.dance", "双翼の円舞！ 回る帯をよけろ"),
    ("boss.amemaru.heaven_wing.freed", "羽根の縛めが、ほどけた"),
])
LANG_AFTER["message.amemaru.relic.locked.observation_7"] = OrderedDict([
    ("message.amemaru.sky.calling", "「%s」の台に立っている……橋を呼んでいる（%s/%s）"),
    ("message.amemaru.sky.raised", "光の橋「%s」が架かった。どちらかの台に、だれかが残れば消えない"),
    ("message.amemaru.sky.raised_solo", "光の橋「%s」が架かった（ひとりの橋。%s秒で消える）"),
    ("message.amemaru.sky.lamp", "天門の灯が、ひとつともった ―「%s」（%s/%s）"),
    ("message.amemaru.sky.fading", "光の橋「%s」が、薄れていく！ 台に、だれかが立て"),
    ("message.amemaru.sky.scout", "%sに乗った！（運ぶのはひとりだけ。%s秒は凪ぐ）"),
    ("message.amemaru.sky.white", "空が、白い……名前が、かすれていく"),
    ("message.amemaru.sky.gate_open", "天門は、開いている"),
    ("message.amemaru.sky.gate_dark", "鍵穴は、ただの石のように冷たい。……天門の灯が、まだそろっていない（%s/%s）"),
    ("message.amemaru.sky.gate_no_key", "大きな鍵穴がある。……ギルドのガルドが、古い鍵を預かっているらしい"),
    ("message.amemaru.sky.gust_warn", "ひゅう――%s が来る！ しゃがんで耐えろ"),
    ("message.amemaru.sky.pedestal", "光の橋「%s」の台。両はしの台に人が立つと、橋が架かる"),
    ("message.amemaru.sky.pedestal_solo", "光の橋「%s」の台。ひとりなら、この上に%s秒立てば、短い間だけの橋が架かる"),
    ("message.amemaru.sky.pedestal_up", "光の橋「%s」が架かっている。だれかが台に残れば、消えない"),
    ("message.amemaru.sky.voice", "［NULL］%s"),
] + [("message.amemaru.sky.voice.%d" % (i + 1), t) for i, t in enumerate(VOICE)] + [
    ("message.amemaru.white_herald.null", "NULL"),
    ("message.amemaru.white_herald.unknown", "？？？"),
] + [("message.amemaru.white_herald.before.%d" % (i + 1), t) for i, t in enumerate(HERALD_BEFORE)]
  + [("message.amemaru.white_herald.after.%d" % (i + 1), t) for i, t in enumerate(HERALD_AFTER)] + [
    ("message.amemaru.wing_soldier.fallen", "天翼長が膝をついた！ もうひとりが呼び戻している――%s秒のうちに倒せ"),
    ("message.amemaru.wing_soldier.revived", "天翼長が、立ち上がった……！"),
])
LANG_AFTER["message.amemaru.seal.knots"] = OrderedDict([
    ("message.amemaru.seal.bridges", "止まり木の封印は、まだ閉じている。天門の灯をそろえよう（灯の橋 %s/%s）"),
])
LANG_AFTER["hud.amemaru.nexus.cut"] = OrderedDict([
    ("hud.amemaru.sky.head", "天門の灯 %s/%s"),
    ("hud.amemaru.sky.head_lit", "天門の灯 ― そろった（%s/%s）"),
    ("hud.amemaru.sky.timed", "%s：あと %s 秒"),
    ("hud.amemaru.sky.gate_open", "天門は開いている"),
    ("hud.amemaru.sky.gate_ready", "鍵穴へ。ギルドの鍵を持って"),
    ("hud.amemaru.sky.hint", "灯の橋を架けると、灯がともる"),
])
LANG_AFTER["commands.amemaru.floor.knot_tied"] = OrderedDict([
    ("commands.amemaru.floor.bridges_solved", "%s階の灯の橋を、すべて架けたことにしました（天門の灯がそろいます）"),
    ("commands.amemaru.floor.bridges_reset", "光の橋と天門の灯を、朝のようすに戻しました"),
    ("commands.amemaru.floor.no_bridges", "%s階には、光の橋がありません"),
    ("commands.amemaru.floor.no_bridge", "光の橋「%s」はありません"),
    ("commands.amemaru.floor.bridge_raised", "光の橋「%s」を架けました"),
    ("commands.amemaru.floor.gate_opened", "天門を開けました（物語フラグ ch4/heaven_gate）"),
    ("commands.amemaru.floor.gate_closed", "天門を閉じました（物語フラグ ch4/heaven_gate と、NULLの声を消しました）"),
    ("commands.amemaru.floor.null_voice", "NULLの声を、サーバーにいる人みなに流します"),
])
LANG_AFTER["commands.amemaru.solo.part.knots"] = OrderedDict([
    ("commands.amemaru.solo.part.bridges", "灯の橋"),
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
    for t in VOICE + HERALD_AFTER + HERALD_BEFORE:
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


def merge_lang():
    LANG_AFTER["item.amemaru.executor_shard.desc"] = item_lang()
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
    d["music.boss.heaven_wing"] = OrderedDict([("sounds", [OrderedDict([("name", "amemaru:music/boss_heaven_wing"), ("stream", True)])])])
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def item_models():
    for egg in ("wing_soldier", "cloud_whale", "gale_echo", "white_herald", "heaven_wing"):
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
    write(os.path.join(DATA, "loot_tables/chests/floor16_sky.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor16_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor16_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor16_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor16", name + ".json"), data)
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
