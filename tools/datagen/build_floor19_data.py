"""19階「リンク・コアの守護領域」のデータ（敵・落とし物・宝箱・物語・扉の前のノア・素材・言葉）を書き出す
（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その18。第4章「忘却された神域」）。

  python3 tools/mapgen/build_floor19.py        # 先に floors/floor19.json を作る
  python3 tools/datagen/build_floor19_data.py

Phase 0-A 9章の19階（確定）：リンク・コアの外殻。巨大な同心円の環が回り、光の糸を運ぶ循環路が走る（多くは暗い）。NULLの白の軍勢が、
コネリアへ向かうために集まっている。雑魚は環の守り手・断絶の尖兵・白の軍勢（群れ）・循環路の守り霊（味方）。ボスは守護領域の四門（断絶・
忘却・静寂・零化の4つの門の番人を、4つの隊が5分以内に倒す。サーバー全体の連携）。ギミックは循環路の再接続（光の糸を運んで暗い循環路を
つなぐ。つないだ数だけ、サーバーのコネクション量が増える）。古代記録「リンク・コアの声（断片）」（records/f19_core_voice.json。文は変えない）。
物語は19日目：中枢への扉が開く。ノアが扉を支えるために残る。ロストの侵食：暗い循環路。物語フラグ core_gate（0-A 11章：19階の四門突破）。

19日目の流れ（0-A 16章。【補完】は細かい所）：
  1. 19階に入ると、外殻の縁。外の環の糸の泉で光の糸を受け取り、暗い循環路（橋）を渡って、中の環の結節につなぐ（つないだ数だけCP）
  2. 循環路が4本つながり、名のある魔物3体を倒すと、守護領域の封印が開く
  3. 四門の環に入ると、守護領域の核が4つの門の番人を呼ぶ。最初の門が開いてから決まった秒（4人から5分）のうちに、4つの門をすべて開く
  4. 四門突破：中枢の扉が開く（ch4/core_gate）。リンク・コア「あなたたちを呼んだのは、わたしです」。ノアが扉の前に残る
     （「だいじょうぶ。……明日、ちゃんと来てね」）。ノアは、そのまま扉の前に立つ（街からはいなくなる）

明かす順番（Phase 0-A 12章の情報公開の管理表）に合わせる：
  - 19日目に出してよい：「……呼んだのは、わたし……」（古代記録）・リンク・コア「あなたたちを呼んだのは、わたしです」・
    ノア「だいじょうぶ。……明日、ちゃんと来てね」
  - 出さない：ノアの正体（✕。NULLの心・一部・切り離された、とは言わない。なぜノアが扉を支えられるのかは、だれも断定しない）・
    20日目とエンディングの台詞（セレナの「消せません」・マルグリットの「おかえり」・ドランの金槌の名前など）・前夜祭の台詞（19日目の街の組）
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

FLOOR = 19
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "おかえり", "痛みを消せば、愛も消える", "見届けましょう",
            "あいつと打った日々", "三つ目の名前", "おやすみなさい。明日、待っています", "結びの夜")
# 確定の言葉（そのまま使う）
CORE_CALLED = "あなたたちを呼んだのは、わたしです"
NOA_STAY = "だいじょうぶ。……明日、ちゃんと来てね"
RECORD_LINE = "……呼んだのは、わたし……"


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


# 外殻の色：青と白の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_azure", "chance": 0.6}, {"item": "amemaru:crystal_fruit_white", "chance": 0.25}]
FRAGMENT = [{"item": "amemaru:gate_fragment", "chance": 0.4}]

ENEMIES = OrderedDict()
ENEMIES["ring_warden"] = enemy(
    "環の守り手（19階の雑魚。Phase 0-A 9章の19階「環の守り手」。enemy/core/RingWarden.java）。リンク・コアを守る古代の防衛機構。暗い金属の"
    "体のまわりを、二つの環が回る。環の打ち（strike。前の扇）。環の投げ（throw：環を投げ、線の先 range まで飛んで戻ってくる。行きと帰りの"
    "2回当たる。radius・speed）。環の守り（guard：環を速く回して seconds 秒守る。near ブロックより遠くからの攻撃〈矢・魔法〉は ranged 倍。"
    "近くで打てば、ふつうに通る）。数値は【補完】",
    "環の守り手", 78,
    "暗い金属の体のまわりを、二つの金の環が回っている。千年、外殻の環の道を巡り続けてきた、古代の防衛機構。",
    st(10400, 470, 52, 0.22, 26, 16), 200,
    OrderedDict([
        ("strike", {"power": 1.2, "windup": 0.9, "cooldown": 3.0, "range": 3.8, "angle": 110}),
        ("throw", {"power": 1.25, "windup": 1.0, "cooldown": 8.0, "range": 14.0, "radius": 1.4, "speed": 0.9, "count": 1, "spread": 35}),
        ("guard", {"power": 0.0, "windup": 0.3, "cooldown": 16.0, "range": 0.0, "seconds": 6.0, "ranged": 0.3, "near": 4.5}),
    ]),
    OrderedDict(),
    "ring_warden", FRUITS + FRAGMENT)
ENEMIES["sever_vanguard"] = enemy(
    "断絶の尖兵（19階の雑魚。Phase 0-A 9章の19階「断絶の尖兵」。enemy/core/SeverVanguard.java）。NULLの白の軍勢の先ぶれ。白い刃の体の、"
    "すばやい兵。光の糸を運ぶ人を先にねらう（behavior.carrier_range の中）。断ち（cut。前の扇）。断ちの刃（dash：線の印のあと、線の上を駆け"
    "抜けて切る。当たると「断線」seconds 秒。光の糸を運ぶ人なら、糸が切れる〈循環路の守り霊が受け止めなければ〉）。数値は【補完】",
    "断絶の尖兵", 77,
    "白い刃を寄せ集めたような、細い兵。光の糸の気配に、まっさきに振り向く。切ることしか、知らない。",
    st(7000, 480, 32, 0.34, 28, 18), 190,
    OrderedDict([
        ("cut", {"power": 1.1, "windup": 0.7, "cooldown": 2.4, "range": 3.2, "angle": 100}),
        ("dash", {"power": 1.4, "windup": 0.9, "cooldown": 9.0, "range": 12.0, "width": 1.3, "speed": 1.1, "seconds": 8.0, "min_range": 4.0,
                  "recover": 0.8}),
    ]),
    OrderedDict([("carrier_range", 18.0)]),
    "sever_vanguard", FRUITS + FRAGMENT, lost=True)
ENEMIES["white_host"] = enemy(
    "白の軍勢（19階の雑魚・群れ。Phase 0-A 9章の19階「白の軍勢（群れ）」・3章の白の眷属「切れた糸から白い兵を作る。白い幾何学の敵」。"
    "enemy/core/WhiteHost.java）。白い多面体の兵。ひとつひとつは弱い。突き（thrust。前の扇）。隊列（まわり formation_range ブロックに仲間が"
    " formation_need 体以上いると、受けるダメージ formation_taken 倍。ばらせば、ふつうに通る）。旗のもとへ（白の軍勢の旗手がいる間〈rally_range〉、"
    "だれも狙っていない白の軍勢は、旗手のまわりへ集まる）。数値は【補完】",
    "白の軍勢", 77,
    "白い多面体を積み上げたような兵。切れた糸から生まれたという。群れて固まると、刃が通りにくい。",
    st(4200, 420, 30, 0.27, 24, 14), 120,
    OrderedDict([
        ("thrust", {"power": 1.0, "windup": 0.8, "cooldown": 2.6, "range": 3.2, "angle": 70}),
    ]),
    OrderedDict([("formation_range", 4.0), ("formation_need", 2), ("formation_taken", 0.7), ("rally_range", 32.0), ("rally_keep", 5.0)]),
    "white_host", FRUITS, lost=True)
ENEMIES["thread_thief"] = enemy(
    "糸をくわえた白い影（19階の追跡のできごと【提案】）。白の軍勢の見た目を借りる。だれも襲わない（attack 0・aggro_range 0・技なし）。人が"
    "気づく距離に入るか傷つくと、中の環の壊れた橋の先（巣）へ逃げる。巣に着く前に倒すと、ごほうび。数値は【補完】",
    "糸をくわえた白い影", 77,
    "切れた光の糸を一本くわえて、こっそり運ぶ白い影。人の気配を感じると、壊れた橋の先へ逃げていく。",
    st(3800, 0, 20, 0.36, 18, 0), 90, OrderedDict(),
    OrderedDict([("thread", 1.0), ("scale", 0.9)]),
    "white_host", [{"item": "amemaru:pulse_crystal", "chance": 3.0}], model="amemaru:white_host", bestiary=False)
ENEMIES["great_warden"] = enemy(
    "大いなる環の守り手（19階の名のある魔物。中の環の北西。環の守り手の体を借りる 1.8倍）。環の投げを count 方向へ同時に。HPが半分を"
    "切ると、環の守りが long_seconds 秒になる。数値は【補完】",
    "大いなる環の守り手", 80,
    "環の守り手を束ねる、ひときわ大きな防衛機構。三つの金の環が、ゆっくりと体のまわりを回っている。",
    st(62000, 500, 58, 0.22, 30, 18), 1100,
    OrderedDict([
        ("strike", {"power": 1.35, "windup": 0.9, "cooldown": 2.8, "range": 4.4, "angle": 120}),
        ("throw", {"power": 1.35, "windup": 1.1, "cooldown": 8.0, "range": 16.0, "radius": 1.6, "speed": 0.95, "count": 3, "spread": 35}),
        ("guard", {"power": 0.0, "windup": 0.3, "cooldown": 15.0, "range": 0.0, "seconds": 6.0, "long_seconds": 10.0, "ranged": 0.3,
                   "near": 5.0}),
    ]),
    OrderedDict([("great", 1.0), ("scale", 1.8)]),
    "ring_warden", [{"item": "amemaru:gate_fragment", "chance": 35.0}, {"item": "amemaru:ring_shard", "chance": 60.0},
                    {"item": "amemaru:crystal_fruit_gold", "chance": 12.0}], model="amemaru:ring_warden")
ENEMIES["vanguard_captain"] = enemy(
    "断絶の尖兵長（19階の名のある魔物。中の環の北東。断絶の尖兵の体を借りる 1.5倍）。断ちの刃を twice 回続けて（2回めの予兆は"
    " second_windup 秒）。断絶の号令（order：まわりの円の印のあと、円の中の人みなを「断線」seconds 秒）。数値は【補完】",
    "断絶の尖兵長", 80,
    "断絶の尖兵たちの先頭に立つ、白い刃の兵。額に、赤い一本の筋。号令ひとつで、まわりの糸がいっせいに切れる。",
    st(54000, 510, 40, 0.34, 30, 20), 1100,
    OrderedDict([
        ("cut", {"power": 1.3, "windup": 0.7, "cooldown": 2.2, "range": 3.6, "angle": 110}),
        ("dash", {"power": 1.5, "windup": 0.9, "cooldown": 9.0, "range": 14.0, "width": 1.5, "speed": 1.15, "seconds": 8.0, "min_range": 4.0,
                  "recover": 0.8, "twice": 2, "second_windup": 0.6}),
        ("order", {"power": 0.6, "windup": 1.5, "cooldown": 20.0, "range": 10.0, "seconds": 8.0}),
    ]),
    OrderedDict([("captain", 1.0), ("scale", 1.5), ("carrier_range", 20.0)]),
    "sever_vanguard", [{"item": "amemaru:gate_fragment", "chance": 35.0}, {"item": "amemaru:sever_edge", "chance": 60.0},
                       {"item": "amemaru:crystal_fruit_gold", "chance": 12.0}], model="amemaru:sever_vanguard", lost=True)
ENEMIES["host_bearer"] = enemy(
    "白の軍勢の旗手（19階の名のある魔物。白の軍勢の集結地。白の軍勢の体を借りる 1.9倍。白い旗）。はじめて敵に気づくと、まわり call_range の"
    "白の軍勢を呼び集め、同じ人を狙わせる。倒すと、階の白の軍勢は散る（階の定義の route.scatter。10分）。数値は【補完】",
    "白の軍勢の旗手", 80,
    "白い旗を掲げた、背の高い白の兵。旗が振られるたび、白の軍勢が列を組み直す。旗の先は、コネリアの方を向いている。",
    st(48000, 460, 36, 0.26, 30, 18), 1100,
    OrderedDict([
        ("thrust", {"power": 1.25, "windup": 0.8, "cooldown": 2.4, "range": 3.8, "angle": 90}),
    ]),
    OrderedDict([("bearer", 1.0), ("scale", 1.9), ("call_range", 24.0)]),
    "white_host", [{"item": "amemaru:gate_fragment", "chance": 35.0}, {"item": "amemaru:null_facet", "chance": 60.0},
                   {"item": "amemaru:crystal_fruit_gold", "chance": 12.0}], model="amemaru:white_host", lost=True)

# ---------------------------------------------------------------- ボス：守護領域の四門

KEEPER_COMMON = OrderedDict([
    ("strike", {"power": 1.15, "windup": 0.9, "anim_windup": 0.8, "cooldown": 2.6, "range": 5.0, "angle": 100}),
    ("slash", {"power": 1.6, "windup": 1.6, "anim_windup": 1.4, "cooldown": 10.0, "range": 18.0, "width": 3.0, "break": 0.06, "stagger": 3.0,
               "stagger_taken": 1.3, "first": 6.0}),
    ("wave", {"power": 1.35, "windup": 1.6, "anim_windup": 1.4, "cooldown": 12.0, "range": 12.0, "inner": 5.0, "first": 9.0}),
    ("volley", {"power": 1.2, "windup": 2.0, "cooldown": 22.0, "range": 2.6, "first": 16.0}),
])
KEEPER_OWN = {
    "sever": OrderedDict([
        ("special", {"power": 1.2, "windup": 1.5, "anim_windup": 1.3, "cooldown": 14.0, "range": 26.0, "width": 2.5, "seconds": 8.0,
                     "first": 8.0}),
        ("bind", {"power": 1.0, "windup": 1.2, "cooldown": 20.0, "range": 10.0, "seconds": 10.0, "near": 4.0, "far": 8.0, "isolation": 10.0,
                  "first": 12.0}),
        ("gate", {"power": 2.4, "windup": 8.0, "cooldown": 40.0, "range": 3.0, "seconds": 8.0, "solo": 1.3, "solo_power": 0.75,
                  "stagger": 4.0, "lost": 10.0, "first": 4.0}),
    ]),
    "oblivion": OrderedDict([
        ("special", {"power": 1.0, "windup": 1.5, "anim_windup": 1.3, "cooldown": 14.0, "range": 26.0, "radius": 4.0, "seconds": 10.0,
                     "first": 8.0}),
        ("bind", {"power": 0.0, "windup": 1.0, "cooldown": 18.0, "range": 10.0, "seconds": 10.0, "root": 3.0, "first": 12.0}),
        ("gate", {"power": 2.4, "windup": 8.0, "cooldown": 40.0, "range": 3.0, "show": 3.0, "seconds": 5.0, "oblivion": 8.0, "solo": 1.3,
                  "first": 4.0}),
    ]),
    "silence": OrderedDict([
        ("special", {"power": 0.9, "windup": 1.5, "anim_windup": 1.3, "cooldown": 14.0, "range": 26.0, "radius": 3.5, "seconds": 8.0,
                     "first": 8.0}),
        ("bind", {"power": 0.0, "windup": 1.4, "cooldown": 16.0, "range": 10.0, "radius": 9.0, "silent_power": 1.8, "first": 12.0}),
        ("gate", {"power": 2.4, "windup": 6.0, "cooldown": 40.0, "range": 3.0, "seconds": 6.0, "break": 0.05, "solo": 1.3, "solo_power": 0.75,
                  "stagger": 4.0, "lost": 10.0, "first": 4.0}),
    ]),
    "null": OrderedDict([
        ("special", {"power": 1.0, "windup": 1.5, "anim_windup": 1.3, "cooldown": 16.0, "range": 26.0, "radius": 7.0, "seconds": 5.0,
                     "first": 8.0}),
        ("bind", {"power": 1.1, "windup": 0.0, "cooldown": 18.0, "range": 10.0, "seconds": 5.0, "radius": 4.0, "first": 12.0}),
        ("gate", {"power": 2.4, "windup": 8.0, "cooldown": 40.0, "range": 3.0, "seconds": 8.0, "choice_seconds": 10.0, "power_taken": 1.5,
                  "power_dealt": 1.3, "guard_taken": 0.8, "guard_dealt": 0.7, "solo": 1.3, "solo_power": 0.75, "first": 4.0}),
    ]),
}
KEEPERS = OrderedDict([
    ("sever", ("断絶の門番", "sever_keeper",
               "北西の断絶の門を守る番人。黒い鎧に、赤い糸切りの大鎌。番人の前では、どんな糸も細く見える。",
               "断ちの線（special：番人から一番遠い人へ長い線〈width〉。線の上の人に一撃と「断線」seconds 秒）・断ちの糸（bind・協力：ふたりを"
               "糸で seconds 秒結ぶ。終わったとき far より離れていれば、ふたりに一撃と「孤立」isolation 秒。ひとりなら番人と結ばれる）・断絶の門"
               "（gate：門の間に結び杭が4本〈boss_marks.knots〉。seconds 秒のうちに2本以上〈ひとりなら1本〉にだれかが range のうちに立つと止まり、"
               "番人は stagger 秒ひざをつく。止まらなければ全断絶〈みなに power と「断線」lost 秒〉）")),
    ("oblivion", ("忘却の門番", "oblivion_keeper",
                  "北東の忘却の門を守る番人。白い鎧に、顔のない白い面。手の中の灯が、見た者の記憶を少しずつ吸っていく。",
                  "忘却の霧（special：ひとりの足もとに霧の円〈radius〉。円の中の人のスキルの枠をひとつ「忘却」seconds 秒）・名の消失（bind：ひとりを"
                  "「名奪い」seconds 秒と縫い止め root 秒。仲間がそばでしゃがむとほどける）・忘却の門（gate：門の間の四色の印〈boss_marks.sigils〉の"
                  "ひとつが show 秒だけ光る。そのあと seconds 秒で、光った印の上〈range〉にいない人へ power と「忘却」oblivion 秒）")),
    ("silence", ("静寂の門番", "silence_keeper",
                 "南東の静寂の門を守る番人。青い鎧に、口のない兜。鳴らない鐘を高く掲げると、まわりの音が消える。",
                 "静寂の鐘（special：ひとり〈3人からはふたり〉の足もとに円〈radius〉。円の中の人を「静寂」の強さ1 seconds 秒）・音のない刃（bind："
                 "音も床の印もない、まわり radius の一撃 silent_power。鐘を高く掲げる体の動きだけが合図）・静寂の門（gate：番人が seconds 秒祈る〈崩せる"
                 "構え。break × 最大HP〉。門の間の鳴らない鐘4つ〈boss_marks.bells〉のうち2つ〈ひとりなら1つ〉を右クリックで鳴らすか、構えを崩すと"
                 "止まり、stagger 秒ひざをつく。止まらなければ完全な静寂〈みなに power と「静寂」lost 秒〉）")),
    ("null", ("零化の門番", "null_keeper",
              "南西の零化の門を守る番人。灰色の鎧に、何も映さない円い盾。触れたものの力を、ゼロに戻していく。",
              "零の場（special：番人の足もとから広がる円〈radius〉。円の中の人の強化をすべて消し、「届かぬ手」seconds 秒）・零への秒読み（bind："
              "ひとりに seconds 秒の印。0になると、その人のまわり radius の人みなに一撃と強化の消去）・零化の門（gate・判断を求める：門の間に"
              "力の台と守りの台〈boss_marks.pedestals。西が力〉。seconds 秒のあいだ、多くの人が乗った台で choice_seconds 秒の決めごと。"
              "力＝番人の受けるダメージ power_taken 倍・番人の攻め power_dealt 倍／守り＝番人の受けるダメージ guard_taken 倍・番人の攻め"
              " guard_dealt 倍／だれも乗らない＝みなの強化を消し、power）")),
])


def keeper_rare():
    """門の番人のレア：四門の印（0-A 21章「四門の番人 → 四門の印（お守り：全ステータスが少し上がる）」。3%。12月7日の19階の装備の組で
    足した）。どの番人も3%（番人を削った人ごとに、削った番人の数だけ引く。4つの隊に分かれれば、ひとりにつき1つの番人）【補完】。
    門の破片はかならず1つ"""
    return [{"item": "amemaru:four_gate_seal", "chance": 3, "rarity": "epic"},
            {"item": "amemaru:gate_fragment", "chance": 100, "count": 1, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 18, "pity": False}]


KEEPER_NOTE = (
    "19階のボス「守護領域の四門」の門の番人（Phase 0-A 9章の19階「断絶・忘却・静寂・零化の4つの門の番人を、4つの隊が5分以内に倒す」。"
    "enemy/boss/GateKeeper.java。12月6日の基準 docs/boss_standard.md）。守護領域の核（gate_core）が、戦いのはじめに門の間（階の定義の "
    "core.gates）へ呼ぶ。HPと人数の補正は、参加者の4分の1（切り上げ）の人数で決める。HPが0になると膝をつき（打てない）、その門が開く。"
    "最初の門が開いてから core.window_seconds のうちに4つの門が開けば四門突破（番人は倒れ、打った人それぞれに、その番人の落とし物と経験値）。"
    "間に合わなければ、番人は立ち上がる（HPはもとに戻る）。ふつうの技：strike（通常。前の扇）・slash（強。長い線。崩せる構え〈break × 最大HP〉。"
    "崩すと stagger 秒ひざをつき、stagger_taken 倍受ける）・wave（範囲：inner〜range の輪）・volley（全員を狙う技：門の間の人みなの足もとに"
    "円）。第2段階（HP 50%から）で gate（門のギミック。しくじると、固有のギミックをしくじったときの一撃〈大技より強い〉）。技の間は 0.85倍。"
    "門ごとの技：")
for gid, (name, eid, desc, own) in KEEPERS.items():
    skills = OrderedDict(KEEPER_COMMON)
    skills.update(KEEPER_OWN[gid])
    ENEMIES[eid] = enemy(KEEPER_NOTE + own + "。数値は【補完】", name, 81, desc,
                         st(80000, 440, 44, 0.16, 48, 32), 7000, skills, OrderedDict([("hp_bars", 3)]),
                         "gate_keeper", keeper_rare(), pity=True)

ENEMIES["gate_core"] = enemy(
    "19階のボス「守護領域の四門」の、守護領域の核（enemy/boss/GateCore.java）。四門の環のまん中に浮かぶ、古代の防衛機構の心臓。打てない。"
    "戦いが始まると、4つの門の間に門の番人（sever_keeper・oblivion_keeper・silence_keeper・null_keeper）を呼ぶ。最初の門が開いてから、階の定義の"
    " core.window_seconds（参加者の数で決まる。4人から5分＝0-A の確定。3人は7分・ふたりは10分・ひとりは20分【補完】）のうちに4つの門が"
    "すべて開くと四門突破：核が砕け、ボスを倒したことになる（物語フラグ ch4/core_gate。場面 core_gate）。間に合わなければ、番人は立ち"
    "上がり、門は閉じ直す。核のHPの帯は、4つの番人の残りのHPの平均（膝をついた番人は0）。戦いの間、host.cooldown 秒ごとに、四門の環へ"
    "白の軍勢を host.count 体（host.max 体まで）送る。落とし物と経験値は、それぞれの門の番人が出す（核は出さない）。核は攻撃しない"
    "（stats.attack は、技を持つ敵の決まりで1にしてある）。数値は【補完】",
    "守護領域の四門", 81,
    "四門の環のまん中に浮かぶ黒い球と、そのまわりを回る四色の環。リンク・コアの中枢を守る、古代の防衛機構の心臓。",
    st(100000, 1, 0, 0.0, 64, 0), 0,
    OrderedDict([("host", {"power": 0.0, "windup": 0.0, "cooldown": 60.0, "range": 0.0, "count": 3, "max": 9})]),
    OrderedDict([("hp_bars", 4)]),
    None, [])

LOOT = {
    "ring_warden": [pool("amemaru:ring_shard", 0.6, 1, 2), pool("amemaru:shell_plate", 0.3), pool("amemaru:pulse_crystal", 0.12),
                    pool("amemaru:echo_fragment", 0.03)],
    "sever_vanguard": [pool("amemaru:sever_edge", 0.6, 1, 2), pool("amemaru:pulse_crystal", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "white_host": [pool("amemaru:null_facet", 0.6, 1, 2), pool("amemaru:pulse_crystal", 0.1)],
    "gate_keeper": [pool("amemaru:ring_shard", None, 2, 4), pool("amemaru:sever_edge", None, 1, 3), pool("amemaru:null_facet", None, 1, 3),
                    pool("amemaru:pulse_crystal", None, 2, 3), pool("amemaru:shell_plate", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2),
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


# 第4章のアクセサリー（16階で作った一覧。19階の宝箱にも入る）
CH4_ACCESSORIES = ["amemaru:skyglow_battle_ring", "amemaru:skyglow_wisdom_ring", "amemaru:silver_feather_necklace",
                   "amemaru:pledge_bracelet", "amemaru:light_thread_charm", "amemaru:heaven_gate_clasp"]
COMMON = [("amemaru:ring_shard", 14, 1, 3), ("amemaru:sever_edge", 12, 1, 3), ("amemaru:null_facet", 12, 1, 3),
          ("amemaru:shell_plate", 10, 1, 2), ("amemaru:pulse_crystal", 8, 1, 2)]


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
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_gold", "weight": 2}],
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
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:gate_fragment"}]},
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


# ================================================================ 物語（19日目）

CORE_GATE = "amemaru:ch4/core_gate"
CORE_GATE_SEEN = "amemaru:story/core_gate_seen"
CIRCUIT_SEEN = "amemaru:story/core_circuit_seen"
VOICE_READ = "amemaru:story/f19_core_voice_read"
NOA_GATE_SEEN = "amemaru:story/noa_gate_seen"
# 四門突破のあとの、リンク・コアの声（字幕の style core。15日目の召喚記録と同じ声。確定の言葉は CORE_CALLED）
CORE_GATE_LINES = [
    "……とどきました。",
    CORE_CALLED,
    "つながりを、一度も手放さなかった人たち。だから、呼びました。",
    "扉は、長くは開いていられません。……わたしの力は、もう、わずかです。",
]


def core_line(text, ticks):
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
    with open(os.path.join(DEFS, "floors", "floor19.json"), encoding="utf-8") as fp:
        return json.load(fp)


def record_pages(rid):
    with open(os.path.join(DEFS, "records", rid + ".json"), encoding="utf-8") as fp:
        return json.load(fp)["pages"]


def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて19階に入ったとき（本人だけ）。リンク・コアの外殻（Phase 0-A 9章の19階）。台詞は【補完】"),
        ("title", "リンク・コアの守護領域"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.9), ("pitch", 0.6)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第4章　忘却された神域"), ("subtitle", "19階　リンク・コアの守護領域"),
                         ("ticks", 110)]),
            sub("足もとは、暗い金属の殻。その向こうは、底のない闇。", 130),
            sub("空いっぱいに、巨大な環がゆっくりと回っている。まん中の奥で、何かが光っている。", 140),
            sub("……耳の奥で、かすかな脈の音がする。ここは、世界の心臓の、外側だ。", 130, False),
        ]),
    ])
    zones = [
        ("landing", "外殻の縁", "外殻の縁（降り口。本人だけ。一人一度）。休み処と戻りの円【補完】",
         ["暗い金属の縁に、たき火が燃えている。外殻の降り口だ。",
          "縁の向こうは、底のない闇。……落ちれば、灯の所まで戻される。"]),
        ("yard", "白の軍勢の集結地", "白の軍勢の集結地（本人だけ。一人一度）。白の軍勢・白の軍勢の旗手・防衛のできごと【補完】",
         ["広場いっぱいに、白い兵が隊列を組んでいる。どの兵も、同じ方角を向いていた。",
          "……コネリアの方角だ。NULLの白の軍勢が、ここに集まっている。"]),
        ("outer", "外の環", "外の環（本人だけ。一人一度）。環の守り手・糸の泉・追跡のできごと【補完】",
         ["外殻をひとまわりする、環の道。ところどころに、淡く光る泉がある。",
          "泉からは、光の糸がのびている。……その先の橋は、ほとんどが暗い。"]),
        ("lookout", "北の見張り台", "北の見張り台（本人だけ。一人一度）。休み処【補完】",
         ["見張り台から、外殻のすべての環が見わたせる。",
          "まん中の塔のまわりで、四つの門が、四色に光っている。"]),
        ("circuit", "循環路", "循環路（暗い橋の上。本人だけ。一人一度）。ロストの侵食：暗い循環路【補完】",
         ["暗い橋の上を歩くと、足もとの導管が、かすかに冷たい。",
          "長くいると、心が少しずつ薄れていく気がする。……光の糸を運べば、この橋に光が戻る。"]),
        ("middle", "中の環", "中の環（本人だけ。一人一度）。結節・名のある魔物2体・中継の灯【補完】",
         ["守護領域を囲む、内がわの環の道。橋の先に、光の糸を結ぶ結節が並んでいる。",
          "環の内がわから、古い機械の唸りが聞こえる。……何かが、まだ中枢を守っている。"]),
        ("record", "記録の間", "記録の間（本人だけ。一人一度）。古代記録「リンク・コアの声（断片）」の台【補完】",
         ["小さな丸い間。まん中の台の上で、石がかすかに脈打っている。",
          "台のまわりの壁に、消えかけた文字。……声が、記録されているらしい。"]),
        ("hidden", "環の裏の小部屋", "環の裏の小部屋（本人だけ。一人一度）。中の環の内がわの、壊れた手すりの先【補完】",
         ["壊れた手すりの先に、小さな部屋が隠れていた。",
          "ここまで来た冒険者が、ほかにもいたらしい。……書きつけが残っている。"]),
        ("forecourt", "守護領域の前庭", "守護領域の前庭（本人だけ。一人一度）。中継の灯・選ぶ宝箱・守護領域の注意書き【補完】",
         ["大きな封印の門の前の、静かな前庭。門の奥に、円い広間が見える。",
          "広間のまん中に、四色の環に囲まれた、黒い球が浮かんでいる。"]),
        ("domain", "四門の環", "四門の環（本人だけ。一人一度）。ボスの前の物語。台詞は【補完】",
         ["円い広間のまん中に、黒い球が浮かんでいる。四色の環が、そのまわりを回る。",
          "広間の四方に、四つの門。……断絶、忘却、静寂、零化。",
          "球の奥で、古い機械が目を覚ます音がした。四つの門の奥で、何かが立ち上がる。"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/core_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    out["circuit_lit"] = OrderedDict([
        ("_comment", "循環路がはじめてつながったとき（階にいる人。tower/core/CoreService.connect が物語の場所 circuit_lit として流す。一人一度）。"
                     "Phase 0-A 9章の19階「光の糸を運んで暗い循環路をつなぐ。つないだ数だけ、サーバーのコネクション量が増える」。台詞は【補完】"),
        ("title", "光の戻った循環路"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "circuit_lit")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [CIRCUIT_SEEN])])),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.0), ("pitch", 1.2)]),
            sub("結節から泉へ、光が走った。暗かった橋の導管が、ひとつずつ灯っていく。", 120),
            sub("どこか遠くで、かすかな脈の音がした。……外殻が、息をしている。", 120),
            sub("光が戻るたびに、街の結晶も、少しだけ明るくなるという。", 110, False),
            flags(CIRCUIT_SEEN),
        ]),
    ])
    pages = record_pages("f19_core_voice")
    out["core_voice"] = OrderedDict([
        ("_comment", "記録の間で「リンク・コアの声（断片）」を読んだとき（本人だけ。階の定義の relics の core_voice。TempleService.takeRelic が"
                     "物語フラグと記録帳を受けもつ）。記録の文は records/f19_core_voice.json のとおり（0-A 9章の19階「……呼んだのは、わたし……」。"
                     "19日目から出してよい）。声は、15日目の召喚記録と同じ、リンク・コアの声（字幕の style core）。台詞は【補完】"),
        ("title", "リンク・コアの声（断片）"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.resonate"), ("volume", 1.0), ("pitch", 0.7)]),
            sub("台の上の石が、かすかに脈打っている。……耳を近づけると、声がした。", 120),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 20)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 40)]),
        ] + [core_line(p, 140) for p in pages] + [
            sub("声は、それきり途切れた。石の奥で、まだ何かが、脈を打っている。", 120, False),
        ]),
    ])
    fl = floor_json()
    gate_names = "・".join(g["name"] for g in fl["core"]["gates"])
    out["core_gate"] = OrderedDict([
        ("_comment", "四門突破のとき（守護領域にいる人。enemy/boss/GateCore が物語の場所 core_gate として流す。一人一度）。Phase 0-A 16章の"
                     "19日目「突破後、中枢の扉が開く。リンク・コア「あなたたちを呼んだのは、わたしです」。扉を開けたままにするため、ノアが一人で扉に"
                     "残る（「だいじょうぶ。……明日、ちゃんと来てね」）」（確定の言葉のまま）。リンク・コアの声は字幕の style core。ノアは、扉の前に"
                     "立つ（CoreService が扉の前に置く。街からはいなくなる）。なぜノアが扉を支えられるのかは、だれも断定しない（ノアの正体 ✕）。"
                     "四門突破は、ボスの初撃破と同じ時に起きるので、踏破の題もこの場面に入れた（19階には first_kill の場面を作らない）。"
                     "物語フラグ ch4/core_gate は GateCore（CoreService.openCore）が立てる。台詞は【補完】"),
        ("title", "中枢の扉"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "core_gate")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [CORE_GATE_SEEN])])),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 40)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:title"), ("title", "リンク・コアの守護領域　踏破"), ("subtitle", "第4章　忘却された神域"),
                         ("ticks", 110)]),
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            sub(gate_names + "。四つの門の光が、まん中の塔へ流れこんでいく。", 140),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.end_portal.spawn"), ("volume", 0.8), ("pitch", 1.2)]),
            sub("塔の扉に刻まれた紋が、ひとつずつ灯った。……中枢の扉が、開いていく。", 130),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 50)]),
        ] + [core_line(t, 130 if len(t) >= 20 else 110) for t in CORE_GATE_LINES] + [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.deactivate"), ("volume", 0.8), ("pitch", 0.6)]),
            sub("扉の光が、ゆらぎはじめた。開いた扉が、少しずつ閉じていく。", 120),
            sub("ノアが、扉の前に進み出た。小さな両手を、光の中へ差し入れる。", 130),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.resonate"), ("volume", 1.0), ("pitch", 1.0)]),
            sub("扉のゆらぎが、止まった。", 100),
            sub("ノア「……ここは、わたしが開けておくね」", 110),
            sub("ノア「" + NOA_STAY + "」", 140),
            sub("中枢の扉の向こうから、遠く、脈の音が聞こえる。……明日、この先へ。", 130, False),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(CORE_GATE_SEEN),
        ]),
    ])
    return out


def dialogues():
    out = OrderedDict()
    out[("noa_gate", "gate")] = OrderedDict([
        ("_comment", "19日目、四門突破のあと、中枢の扉の前に残ったノア（npcs/noa_gate.json。CoreService が扉の前に置く）。扉を開けておくために"
                     "残る（0-A 16章の19日目）。なぜ扉を支えられるのかは、ノアも、だれも断定しない（正体 ✕）。最後の行は確定の言葉のまま。"
                     "台詞は【補完】"),
        ("npc", "amemaru:noa_gate"),
        ("priority", 40),
        ("conditions", OrderedDict([("flags_none", [NOA_GATE_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "{player}。……扉は、わたしが開けておくね"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "ここにいると、ずっと遠くの声が、聞こえる気がするの"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "smile"), ("text", "でも、こわくないよ。みんなの糸が、ここまで届いてるから"),
                                ("choices", [choice("いっしょに残ろうか？", "s4", actions=[
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", [NOA_GATE_SEEN])])]),
                                             choice("必ず迎えに来る", "s5", actions=[
                                                 OrderedDict([("type", "amemaru:set_flags"), ("add", [NOA_GATE_SEEN])])])])])),
            ("s4", OrderedDict([("text", "……ううん。みんなのところに、いてあげて"), ("next", "s5")])),
            ("s5", OrderedDict([("expression", "smile"), ("text", NOA_STAY)])),
        ])),
    ])
    out[("noa_gate", "again")] = OrderedDict([
        ("_comment", "扉の前のノアと、2回目から（npcs/noa_gate.json）。台詞は【補完】"),
        ("npc", "amemaru:noa_gate"),
        ("priority", 10),
        ("conditions", OrderedDict([("flags_all", [NOA_GATE_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "smile"), ("text", "{player}。……扉は、ちゃんと開いてるよ")])),
        ])),
    ])
    return out


NPCS = OrderedDict()
NPCS["noa_gate"] = OrderedDict([
    ("_comment", "19階の中枢の扉の前に残ったノア（Phase 0-A 16章の19日目「扉を開けたままにするため、ノアが一人で扉に残る」）。四門突破"
                 "（物語フラグ ch4/core_gate）のあと、tower/core/CoreService が扉の前に置く（近くに人がいるときだけ）。街のノア（npcs/noa.json）は、"
                 "このフラグが立つと街からいなくなる。見た目は街のノアと同じ。正体は明かさない【確定】"),
    ("name", "ノア"),
    ("title", "扉の前の少女"),
    ("skin", "amemaru:textures/entity/npc/noa.png"),
    ("slim", True),
    ("model", "amemaru:npc/noa"),
    ("model_scale", 0.9),
    ("portrait_y", 0.86),
    ("expressions", ["smile", "sad"]),
    ("talk_range", 5),
])

CONNECTION_ACTIONS = OrderedDict()
CONNECTION_ACTIONS["circuit_link"] = OrderedDict([
    ("_comment", "12月7日（19階）：Phase 0-A 9章の19階「光の糸を運んで暗い循環路をつなぐ。つないだ数だけ、サーバーのコネクション量が増える」・"
                 "16章の19日目「並行して、光の糸を運んで循環路をつなぐ（つないだ数だけCP）」。1本つなぐごとに40（つないだ人に。サーバー全体にも"
                 "足される）。1日に8本まで（循環路は8本。日が変わると暗くなる）【補完】"),
    ("name", "循環路をつなぐ（19階）"),
    ("category", "story"),
    ("cp", 40),
    ("daily_limit", 8),
])


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("ring_shard", ("環の欠片", "common",
                    "環の守り手の環から欠け落ちた、金の弧。指でなぞると、かすかに回ろうとする。19階の装備とアクセサリーの材料になる。")),
    ("sever_edge", ("断ちの刃片", "common",
                    "断絶の尖兵の体から欠けた、白い刃のかけら。糸を近づけると、ひとりでに切れてしまう。19階の装備とアクセサリーの材料になる。")),
    ("null_facet", ("白の多面片", "common",
                    "白の軍勢がほどけたあとに残る、白い多面体のかけら。どの面にも、何も映らない。19階の装備とアクセサリーの材料になる。")),
    ("shell_plate", ("外殻の板金", "common",
                     "リンク・コアの外殻からはがれた、暗い金属の板。千年たっても、さびひとつない。19階の装備とアクセサリーの材料になる。")),
    ("pulse_crystal", ("脈打つ結晶", "uncommon",
                       "循環路の導管に育っていた、小さな青い結晶。手のひらの上で、心臓のように脈を打つ。19階の装備とアクセサリーの材料になる。")),
    ("gate_fragment", ("門の破片", "rare",
                       "四色のどれかにかすかに光る、重い金属の破片。守護領域の門の一部だったらしい。19階の名のある魔物と門の番人が持つ。"
                       "19階の装備の材料になる。")),
])
PRICES = OrderedDict([("amemaru:ring_shard", 95), ("amemaru:sever_edge", 95), ("amemaru:null_facet", 90), ("amemaru:shell_plate", 100),
                      ("amemaru:pulse_crystal", 200), ("amemaru:gate_fragment", 2000)])


# ================================================================ 言葉

GATE_NAMES = OrderedDict([("sever", "断絶の門"), ("oblivion", "忘却の門"), ("silence", "静寂の門"), ("null", "零化の門")])
LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.inquirer"] = OrderedDict([
    ("entity.amemaru.ring_warden", "環の守り手"), ("entity.amemaru.sever_vanguard", "断絶の尖兵"), ("entity.amemaru.white_host", "白の軍勢"),
    ("entity.amemaru.circuit_spirit", "循環路の守り霊"), ("entity.amemaru.gate_core", "守護領域の核"),
    ("entity.amemaru.sever_keeper", "断絶の門番"), ("entity.amemaru.oblivion_keeper", "忘却の門番"),
    ("entity.amemaru.silence_keeper", "静寂の門番"), ("entity.amemaru.null_keeper", "零化の門番"),
])
LANG_AFTER["item.amemaru.oath_fragment.hint"] = OrderedDict([
    ("item.amemaru.ring_warden_spawn_egg", "環の守り手のスポーンエッグ"), ("item.amemaru.sever_vanguard_spawn_egg", "断絶の尖兵のスポーンエッグ"),
    ("item.amemaru.white_host_spawn_egg", "白の軍勢のスポーンエッグ"), ("item.amemaru.gate_core_spawn_egg", "守護領域の核のスポーンエッグ"),
    ("item.amemaru.sever_keeper_spawn_egg", "断絶の門番のスポーンエッグ"), ("item.amemaru.oblivion_keeper_spawn_egg", "忘却の門番のスポーンエッグ"),
    ("item.amemaru.silence_keeper_spawn_egg", "静寂の門番のスポーンエッグ"), ("item.amemaru.null_keeper_spawn_egg", "零化の門番のスポーンエッグ"),
    ("item.amemaru.circuit_thread", "循環路の光の糸"),
    ("item.amemaru.circuit_thread.named", "光の糸（%s）"),
    ("item.amemaru.circuit_thread.desc", "糸の泉から受け取った、ひとすじの光の糸。暗い循環路の先の結節に結べば、橋に光が戻る。"),
    ("item.amemaru.circuit_thread.hint", "この循環路の橋の上を運び、中の環の結節を右クリック（橋を外れる・断ちの刃・日が変わると切れる）"),
])
LANG_AFTER["block.amemaru.sanctum_record"] = OrderedDict([
    ("block.amemaru.thread_well", "糸の泉"), ("block.amemaru.thread_node", "結節"), ("block.amemaru.core_conduit", "循環路の導管"),
    ("block.amemaru.core_door", "中枢の扉"), ("block.amemaru.gate_seal", "門の結界"), ("block.amemaru.silent_bell", "鳴らない鐘"),
    ("block.amemaru.core_record", "脈打つ記録の台"),
])
STATUS = OrderedDict()
CASTS = OrderedDict()
for gid, (name, eid, _desc, _own) in KEEPERS.items():
    STATUS["status.amemaru.%s.watch" % eid] = "%s。HPを0にすると膝をつき、門が開く（HPが半分を切ると、門のギミック）" % name
    STATUS["status.amemaru.%s.fallen" % eid] = "膝をついた ― %sが開いている（ほかの門も、時間のうちに）" % GATE_NAMES[gid]
    STATUS["status.amemaru.%s.open_stagger" % eid] = "番人がひざをついた！ 攻めどき（あと %1$s 秒）"
    CASTS["cast.amemaru.%s.strike" % eid] = "門の打ち（前の扇）"
    CASTS["cast.amemaru.%s.slash" % eid] = "門の一閃（長い線の外へ。構えは崩せる）"
    CASTS["cast.amemaru.%s.wave" % eid] = "環の波（輪の内がわか、外へ）"
    CASTS["cast.amemaru.%s.volley" % eid] = "門の波動（全員の足もと）"
STATUS["status.amemaru.sever_keeper.gate_sever"] = "断絶の門 ― 結び杭に2本以上（ひとりなら1本）立て（あと %1$s 秒）"
STATUS["status.amemaru.oblivion_keeper.gate_oblivion"] = "忘却の門 ― 光った印を覚えて、その上へ（あと %1$s 秒）"
STATUS["status.amemaru.silence_keeper.gate_silence"] = "静寂の門 ― 鳴らない鐘を2つ（ひとりなら1つ）鳴らすか、祈りを崩せ（あと %1$s 秒）"
STATUS["status.amemaru.null_keeper.gate_null"] = "零化の門 ― 力の台か守りの台に乗れ（多い方に決まる。あと %1$s 秒）"
CASTS["cast.amemaru.sever_keeper.special"] = "断ちの線（一番遠い人へ）"
CASTS["cast.amemaru.sever_keeper.bind"] = "断ちの糸（結ばれた相手のそばにいろ）"
CASTS["cast.amemaru.sever_keeper.gate"] = "断絶の門（結び杭に立て）"
CASTS["cast.amemaru.oblivion_keeper.special"] = "忘却の霧（円の外へ）"
CASTS["cast.amemaru.oblivion_keeper.bind"] = "名の消失（仲間がしゃがんでほどく）"
CASTS["cast.amemaru.oblivion_keeper.gate"] = "忘却の門（光った印を覚えろ）"
CASTS["cast.amemaru.silence_keeper.special"] = "静寂の鐘（円の外へ）"
CASTS["cast.amemaru.silence_keeper.bind"] = "音のない刃（鐘が掲げられたら離れろ）"
CASTS["cast.amemaru.silence_keeper.gate"] = "静寂の門（鳴らない鐘を鳴らせ）"
CASTS["cast.amemaru.null_keeper.special"] = "零の場（足もとの円から離れろ）"
CASTS["cast.amemaru.null_keeper.bind"] = "零への秒読み（印の人は仲間から離れろ）"
CASTS["cast.amemaru.null_keeper.gate"] = "零化の門（力か守りか、台を選べ）"
CORE_LINES = OrderedDict([
    ("boss.amemaru.gate_core.line.start", "「……侵入者。四門を、閉じます」"),
    ("boss.amemaru.gate_core.line.defeat", "「……四門、開放。中枢の扉を、開きます」"),
])
LANG_AFTER["boss.amemaru.inquirer.doubt"] = OrderedDict([
    ("boss.amemaru.intro.gate_core", "第19階層「リンク・コアの守護領域」　四門の環"),
] + list(CASTS.items()) + list(STATUS.items()) + list(CORE_LINES.items()) + [
    ("boss.amemaru.gate_core.untouchable", "守護領域の核は打てない……四つの門の番人を倒そう"),
    ("boss.amemaru.gate_core.started", "四門が閉じた。四つの門の番人を倒せ（最初の門が開いてから %s 分のうちに、すべての門を。ひとつの門に %s 人ずつ）"),
    ("boss.amemaru.gate_core.gate.sever", "断絶の門"),
    ("boss.amemaru.gate_core.gate.oblivion", "忘却の門"),
    ("boss.amemaru.gate_core.gate.silence", "静寂の門"),
    ("boss.amemaru.gate_core.gate.null", "零化の門"),
    ("boss.amemaru.gate_core.opened", "%1$sが開いた（%2$s/4）。あと %3$s:%4$s のうちに、ほかの門を"),
    ("boss.amemaru.gate_core.opened_last", "%1$sが開いた（%2$s/4）。四門、突破！"),
    ("boss.amemaru.gate_core.closed", "時間が切れた……膝をついていた番人が立ち上がり、門が閉じ直した"),
    ("boss.amemaru.gate_core.hosts", "核が、四門の環へ白の軍勢を %s 体送ってきた"),
    ("boss.amemaru.gate_core.tip.gates", "守護領域の四門：四つの門の間に番人がいる。番人のHPを0にすると膝をつき、門が開く。最初の門が開いてから"
                                         "決まった時間のうちに、四つの門をすべて開こう（4人から5分）。四つの隊に分かれ、少しずつ削って、合図で"
                                         "いっせいに倒そう"),
    ("boss.amemaru.gate_keeper.tip.cutline", "断ちの線：番人から一番遠い人へ、長い線。線の上の人は「断線」になる"),
    ("boss.amemaru.gate_keeper.tip.tether", "断ちの糸：ふたりが糸で結ばれる。終わるまで、相手のそば（8ブロックのうち）にいよう"),
    ("boss.amemaru.gate_keeper.tip.gate_sever", "断絶の門：門の間の結び杭が光る。2本以上（ひとりなら1本）のそばに、だれかが立とう"),
    ("boss.amemaru.gate_keeper.tip.fog", "忘却の霧：円の中の人は、スキルの枠がひとつ使えなくなる（忘却）。清めか結び直しでほどける"),
    ("boss.amemaru.gate_keeper.tip.erase", "名の消失：名前を奪われ、足が止まる。仲間がそばでしゃがむと、ほどける"),
    ("boss.amemaru.gate_keeper.tip.gate_oblivion", "忘却の門：床の四色の印のうち、ひとつが3秒だけ光る。覚えて、その印の上へ"),
    ("boss.amemaru.gate_keeper.tip.bell", "静寂の鐘：円の中の人は「静寂」（予兆の印と仲間の欄も消える）。静寂払い・清め・結び直しでほどける"),
    ("boss.amemaru.gate_keeper.tip.mute", "音のない刃：音も床の印もない。番人が鐘を高く掲げたら、まわりから離れよう"),
    ("boss.amemaru.gate_keeper.tip.gate_silence", "静寂の門：番人が祈る。門の間の鳴らない鐘を2つ（ひとりなら1つ）鳴らすか、祈りの構えを崩そう"),
    ("boss.amemaru.gate_keeper.tip.zero", "零の場：番人の足もとの円の中の人は、強化がすべて消え、回復が届かなくなる"),
    ("boss.amemaru.gate_keeper.tip.countdown", "零への秒読み：印の人は、0になる前に仲間から離れよう（まわりの人の強化も消える）"),
    ("boss.amemaru.gate_keeper.tip.gate_null", "零化の門：力の台（赤）と守りの台（青）が光る。多くの人が乗った台で、しばらくの戦い方が変わる。"
                                               "だれも乗らないと、みなの強化が消える"),
    ("boss.amemaru.gate_keeper.broken", "構えを崩した！ 番人がひざをついた（%s秒の攻めどき）"),
    ("boss.amemaru.gate_keeper.volley", "門の波動！ 足もとの円から出よう"),
    ("boss.amemaru.gate_keeper.tether", "断ちの糸で結ばれた……相手のそば（%sブロックのうち）にいよう"),
    ("boss.amemaru.gate_keeper.tether_snap", "断ちの糸が切れた……「孤立」"),
    ("boss.amemaru.gate_keeper.tether_held", "断ちの糸を、ほどいた"),
    ("boss.amemaru.gate_keeper.erased", "名前を奪われた……仲間にしゃがんでもらおう"),
    ("boss.amemaru.gate_keeper.freed", "%sが、名前を呼び戻してくれた"),
    ("boss.amemaru.gate_keeper.countdown", "零への秒読み（%s秒）！ 仲間から離れよう"),
    ("boss.amemaru.gate_keeper.gate.sever", "断絶の門！ 結び杭に、%s本以上"),
    ("boss.amemaru.gate_keeper.gate.oblivion", "忘却の門！ 光っているのは「%s」の印。覚えて、その上へ"),
    ("boss.amemaru.gate_keeper.gate.silence", "静寂の門！ 鳴らない鐘を%sつ鳴らすか、祈りを崩せ"),
    ("boss.amemaru.gate_keeper.gate.null", "零化の門！ 力の台か、守りの台に乗れ"),
    ("boss.amemaru.gate_keeper.sigil.red", "赤"),
    ("boss.amemaru.gate_keeper.sigil.blue", "青"),
    ("boss.amemaru.gate_keeper.sigil.yellow", "黄"),
    ("boss.amemaru.gate_keeper.sigil.lime", "緑"),
    ("boss.amemaru.gate_keeper.gate_stopped", "門のギミックを止めた！"),
    ("boss.amemaru.gate_keeper.gate_failed.sever", "全断絶……門の間のすべての糸が切れた"),
    ("boss.amemaru.gate_keeper.gate_failed.oblivion", "忘却の光……"),
    ("boss.amemaru.gate_keeper.gate_failed.silence", "完全な静寂……"),
    ("boss.amemaru.gate_keeper.gate_failed.null", "零化……すべての力が、ゼロに戻った"),
    ("boss.amemaru.gate_keeper.bell_rung", "%sが鳴らない鐘を鳴らした（%s/%s）"),
    ("boss.amemaru.gate_keeper.choice_power", "力の台に決まった（%s秒）：番人が受けるダメージが増える。みなが受けるダメージも増える"),
    ("boss.amemaru.gate_keeper.choice_guard", "守りの台に決まった（%s秒）：みなが受けるダメージが減る。番人が受けるダメージも減る"),
])
LANG_AFTER["message.amemaru.light_eater.dark"] = OrderedDict([
    ("message.amemaru.core.took", "光の糸「%s」を受け取った。……この循環路の橋を渡って、中の環の結節に結ぼう"),
    ("message.amemaru.core.well_done", "「%s」は、今日はもうつながっている（%s）"),
    ("message.amemaru.core.well_same", "光の糸「%s」は、もう持っている"),
    ("message.amemaru.core.well_one", "光の糸は、ひとりひとすじ（今は「%s」を持っている）。先に結節に結ぼう"),
    ("message.amemaru.core.full", "持ち物がいっぱいで、光の糸を受け取れない"),
    ("message.amemaru.core.warded", "守り霊が、断ちの刃を受け止めた！"),
    ("message.amemaru.core.snap_cut", "断ちの刃に、光の糸を切られた……泉からやり直そう"),
    ("message.amemaru.core.snap_left", "外殻を離れて、光の糸がほどけた……泉へ帰っていった"),
    ("message.amemaru.core.snap_down", "倒れて、光の糸がほどけた……"),
    ("message.amemaru.core.snap_unravel", "循環路の橋を外れて、光の糸がほどけた……泉へ帰っていった"),
    ("message.amemaru.core.snap_already", "その循環路は、もうつながっていた。光の糸は、橋へ溶けていった"),
    ("message.amemaru.core.stale", "持っていた光の糸は、ほどけて消えた（日が変わった）"),
    ("message.amemaru.core.node_done", "「%s」― %sがつないだ"),
    ("message.amemaru.core.node_empty", "ここには「%s」の光の糸を結ぶ。……糸の泉は、外の環にある"),
    ("message.amemaru.core.node_other", "ここは「%s」の結節。持っているのは「%s」の糸"),
    ("message.amemaru.core.count", "循環路：つながった %s/%s（封印には %s 本）"),
    ("message.amemaru.core.connected", "循環路「%s」がつながった（%s） %s/%s"),
    ("message.amemaru.core.enough", "循環路が %s 本つながった。守護領域の封印の光が、やわらいでいく"),
    ("message.amemaru.core.darkness", "暗い循環路の上で、心が薄れていく……（%s/%s）"),
    ("message.amemaru.core.faded", "「%s」の暗がりに飲まれた……「薄れ」"),
    ("message.amemaru.core.bell_idle", "鐘は鳴らなかった……今は、祈りの最中ではない"),
    ("message.amemaru.ring_warden.guard", "環の守りが、遠くからの攻撃をはじいている……近くで打とう"),
    ("message.amemaru.sever_vanguard.order", "断絶の尖兵長が号令をかけた！ 円の外へ"),
    ("message.amemaru.white_host.call", "白の軍勢の旗手が旗を振った！ 白い兵が集まってくる"),
    ("message.amemaru.white_host.formation", "白の軍勢は隊列を組んでいる……ばらして打とう"),
])
LANG_AFTER["message.amemaru.seal.oath"] = OrderedDict([
    ("message.amemaru.seal.circuits", "守護領域の封印は、まだ閉じている。循環路をつなごう（%s/%s）"),
])
LANG_AFTER["hud.amemaru.sanctum.question_left"] = OrderedDict([
    ("hud.amemaru.core.head", "循環路 ― %s/%s つながった（封印には %s）"),
    ("hud.amemaru.core.head_done", "循環路 ― %s/%s つながった（封印が開く）"),
    ("hud.amemaru.core.row", "%s（暗い）"),
    ("hud.amemaru.core.row_lit", "%s ― %s"),
    ("hud.amemaru.core.thread", "運んでいる糸：%s"),
    ("hud.amemaru.core.thread_ward", "運んでいる糸：%s（守り霊が守っている）"),
    ("hud.amemaru.core.darkness", "暗がり %s"),
    ("hud.amemaru.core.gates_head", "四門 ― 最初の門が開いてから %s 分のうちに、すべての門を"),
    ("hud.amemaru.core.gates_window", "四門 ― あと %s:%s"),
])
LANG_AFTER["commands.amemaru.floor.answers_cleared"] = OrderedDict([
    ("commands.amemaru.floor.no_core", "%s階には、循環路がありません"),
    ("commands.amemaru.floor.no_circuit", "循環路「%s」はないか、もうつながっています"),
    ("commands.amemaru.floor.circuit_connected", "循環路「%s」を、つないだことにしました"),
    ("commands.amemaru.floor.circuits_solved", "%s階の循環路を、すべてつないだことにしました"),
    ("commands.amemaru.floor.circuits_reset", "循環路を、朝のようすに戻しました（暗くなり、運んでいた糸は切れました）"),
    ("commands.amemaru.floor.core_opened", "中枢の扉を開けました（物語フラグ ch4/core_gate）"),
    ("commands.amemaru.floor.core_closed", "中枢の扉を閉じました（物語フラグ ch4/core_gate を消しました）"),
    ("commands.amemaru.floor.core_status", "循環路：%s 本つながった（封印には %s 本）・中枢の扉：%s・門の結界：%s"),
    ("commands.amemaru.floor.core_state_open", "開いている"),
    ("commands.amemaru.floor.core_state_closed", "閉じている"),
])
LANG_AFTER["commands.amemaru.solo.part.oath"] = OrderedDict([
    ("commands.amemaru.solo.part.circuits", "循環路"),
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
    for d in (story(), {k[1]: v for k, v in dialogues().items()}, LANG_AFTER, MATERIALS, NPCS):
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
    for ev in story().values():
        for step in ev["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています（%d）：%s" % (len(step["text"]), step["text"]))
            if step.get("speaker") == "NULL" and ("！" in step["text"] or "!" in step["text"]):
                raise SystemExit("NULLの字幕に「！」があります：" + step["text"])
    for d in dialogues().values():
        for node in d["nodes"].values():
            text = node.get("text", "").replace("{player}", "")
            if len(text) > 60:
                raise SystemExit("吹き出しが60字をこえています（%d）：%s" % (len(text), text))
    # 確定の言葉は、そのまま（記録の文・リンク・コアの言葉・ノアの言葉）
    if record_pages("f19_core_voice") != [RECORD_LINE]:
        raise SystemExit("リンク・コアの声（断片）の文が、確定の言葉と違います")
    texts_gate = [s.get("text", "") for s in story()["core_gate"]["steps"]]
    if CORE_CALLED not in texts_gate or ("ノア「" + NOA_STAY + "」") not in texts_gate:
        raise SystemExit("四門突破の場面に、確定の言葉がそろっていません")


def merge_lang():
    LANG_AFTER["item.amemaru.broken_halo.desc"] = item_lang()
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


def merge_town_noa():
    """街のノアは、中枢の扉が開くと（ch4/core_gate）街からいなくなる（扉の前に残る。0-A 16章の19日目）"""
    path = os.path.join(DEFS, "npcs", "noa.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    appears = d.get("appears", OrderedDict())
    appears["flags_none"] = [CORE_GATE]
    d["appears"] = appears
    note = "19日目に中枢の扉が開くと（物語フラグ ch4/core_gate）、扉の前に残るので、街からはいなくなる（npcs/noa_gate.json。12月7日）"
    if note not in d["_comment"]:
        d["_comment"] = d["_comment"] + "。" + note
    write(path, d)


def item_models():
    for egg in ("ring_warden", "sever_vanguard", "white_host", "gate_core", "sever_keeper", "oblivion_keeper", "silence_keeper",
                "null_keeper"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    for mid in list(MATERIALS) + ["circuit_thread"]:
        write(os.path.join(ASSETS, "models/item", mid + ".json"), {"parent": "minecraft:item/generated",
                                                                  "textures": {"layer0": "amemaru:item/" + mid}})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor19_shell.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor19_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor19_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor19_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor19", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    for name, data in NPCS.items():
        write(os.path.join(DEFS, "npcs", name + ".json"), data)
    for name, data in CONNECTION_ACTIONS.items():
        write(os.path.join(DEFS, "connection_actions", name + ".json"), data)
    merge_town_noa()
    merge_item_types()
    merge_prices()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "items", len(MATERIALS))


if __name__ == "__main__":
    main()
