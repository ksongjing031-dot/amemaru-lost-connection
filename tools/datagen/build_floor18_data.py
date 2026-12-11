"""18階「神域の神殿」のデータ（敵・落とし物・宝箱・物語・18日目のエルネスト・ノアの会話とクエスト・素材・言葉）を書き出す
（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その17。第4章「忘却された神域」）。

  python3 tools/mapgen/build_floor18.py        # 先に floors/floor18.json を作る
  python3 tools/datagen/build_floor18_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の18階（確定）：白と金の大神殿。創設者たちの像と、誓いの碑。重力の向きが変わる回廊。雑魚は白の神殿騎士・誓約の石像・
沈黙の司祭（範囲の音を消す）・光喰い。ボスは問いかけの像（NULLの投影体。フェーズの合間に、参加者全員へ問いを出す。多数決で次のフェーズの
攻撃が変わる。正解はなく、答えは記録されて最終決戦で使われる）。ギミックは誓いの碑（各自が碑の欠片を一つずつ拾ってはめると、古代の誓いの文が
完成する「我らはつながる。傷つくことを、知りながら」）。古代記録「創設者たちの誓い」（records/f18_founders_oath.json）と「最終断絶の計画書」
（records/f18_final_severance.json。どちらも文は変えない）。物語は18日目：NULLの目的が判明する。NULLがノアに「まだ、そこにいたのか」と
語りかける。ロストの侵食：完全な静寂の区画がある。物語フラグ null_goal（0-A 11章：18階の計画書を読む）。

18日目の流れ（【補完】）：
  1. 18階に入ると、白い大階段。創設者の広間のまん中の誓いの碑は、言葉が4つ欠けている。欠片は神殿の四方の祠にある
  2. 誓いの間（碑のそば）に初めて入ると、碑の場面。創設者たちの誓いの台を読むと、記録の場面（本人だけ）
  3. 封じられた書庫で「最終断絶の計画書」を読むと、NULLの目的の場面（本人。0-A 18日目）。サーバーで初めて読まれたときは、ほかの人みなにも
     NULLの声（16日目から、NULLは全体に語りかける）。サーバーの物語フラグ ch4/null_goal。エルネストへ（クエスト「最終断絶の計画書」）
  4. 4つの欠片がそろうと誓いの文が完成し（階にいる人みなに場面）、至聖所の扉が開く。完成した碑の前（誓いの間）で、ノアの場面：
     NULLの声がノアに「……まだ、そこにいたのか」（一人一度。ノアは答えない。正体には触れない）
  5. 問いの間で、問いかけの像。答えは AnswerRecord に残る（最終決戦で使う）

明かす順番（Phase 0-A 12章の情報公開の管理表）に合わせる：
  - 18日目に出してよい：NULLの目的（最終断絶 ○18日目）・「最終断絶」という言葉・NULLの5行目「ですから、私は消します。あなたがたが、
    もう二度と泣かないように」・NULLのノアへの「まだ、そこにいたのか」
  - 出さない：ノアの正体（✕。NULLの心・一部・切り離された、とは言わない。NPCも断定しない）・19日目の「……呼んだのは、わたし……」・
    20日目とエンディングの台詞
  - NULLの口調：です・ます。「！」を使わない（下の check_words が確かめる。ノアへの「まだ、そこにいたのか」は確定の言葉のまま）
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import actor, choice, flags, remove, sub  # noqa: E402

FLOOR = 18
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "呼んだのは、わたし", "おかえり", "痛みを消せば、愛も消える",
            "見届けましょう", "あいつと打った日々")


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


# 神殿の色：白と金の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_white", "chance": 0.6}, {"item": "amemaru:crystal_fruit_gold", "chance": 0.25}]
HALO = [{"item": "amemaru:broken_halo", "chance": 0.5}]

ENEMIES = OrderedDict()
ENEMIES["temple_knight"] = enemy(
    "白の神殿騎士（18階の雑魚。Phase 0-A 9章の18階「白の神殿騎士」。enemy/sanctum/TempleKnight.java）。主のいない神殿を守り続ける、白い鎧の"
    "騎士。誓剣の薙ぎ（slash。前の扇）。誓剣の突き（thrust：少し離れた人へ線の印。width）。盾の構え（guard：正面の人へ大盾を seconds 秒"
    "構える。構えている間は、正面 angle 度から受けるダメージが front 倍。横か後ろへ回れば、ふつうに通る）。数値は【補完】",
    "白の神殿騎士", 73,
    "白い鎧に、金のふちの大盾。主のいない神殿を、今も守り続けている。兜の奥に、顔はない。",
    st(8200, 430, 44, 0.28, 26, 16), 170,
    OrderedDict([
        ("slash", {"power": 1.15, "windup": 0.9, "cooldown": 2.8, "range": 3.6, "angle": 110}),
        ("thrust", {"power": 1.35, "windup": 1.1, "cooldown": 8.0, "range": 7.5, "width": 1.4}),
        ("guard", {"power": 0.0, "windup": 0.4, "cooldown": 14.0, "range": 6.0, "seconds": 4.0, "front": 0.3, "angle": 100}),
    ]),
    OrderedDict(),
    "temple_knight", FRUITS + HALO)
ENEMIES["oath_statue"] = enemy(
    "誓約の石像（18階の雑魚。Phase 0-A 9章の18階「誓約の石像」。enemy/sanctum/OathStatue.java）。誓いを守る者を見つめる、灰白の石の像。"
    "台の上で眠っていて、wake_range まで近づくか打つと目覚める。誓いの守り（まわり lone_range に仲間のいない人が打っても、受けるダメージが"
    " lone_taken 倍。階にひとりなら守らない）。石の拳（fist：まわりの円）。誓約の鎖（chain：仲間から離れてひとりでいる人を、鎖で縛る"
    "〈縫い止め seconds 秒〉。迎えに来た仲間がそばでしゃがむ・清め・時間でほどける）。数値は【補完】",
    "誓約の石像", 74,
    "灰白の石の像。台の上で、両手を組んで眠っている。ひとりで歩く者を見ると、ゆっくり目を開く。",
    st(11000, 440, 56, 0.16, 20, 10), 185,
    OrderedDict([
        ("punch", {"power": 1.2, "windup": 1.0, "cooldown": 3.0, "range": 3.4, "angle": 90}),
        ("fist", {"power": 1.45, "windup": 1.4, "cooldown": 9.0, "range": 3.5}),
        ("chain", {"power": 0.5, "windup": 1.2, "cooldown": 14.0, "range": 14.0, "radius": 1.8, "seconds": 4.0}),
    ]),
    OrderedDict([("wake_range", 5.0), ("lone_range", 8.0), ("lone_taken", 0.3)]),
    "oath_statue", FRUITS)
ENEMIES["silent_priest"] = enemy(
    "沈黙の司祭（18階の雑魚。Phase 0-A 9章の18階「沈黙の司祭（範囲の音を消す）」。enemy/sanctum/SilentPriest.java）。灰白の長衣に、口を"
    "ふさぐ白い面。仲間の後ろに下がって祈る（keep より近づかれると離れる）。香炉打ち（censer。前の扇）。沈黙の祈り（hush：ひとりの足もとに"
    "円の印〈radius〉。円の中の人をロスト状態「静寂」の強さ1〈効果音・予兆の音・予兆の印・仲間の欄が消える〉seconds 秒）。白い祈祷（mend："
    "まわりの魔物を heal 癒やす。崩せる構え〈break × 最大HP〉）。数値は【補完】",
    "沈黙の司祭", 73,
    "灰白の長衣に、口をふさぐ白い面。香炉から、音を吸う煙が立ちのぼる。祈りの声は、だれにも聞こえない。",
    st(6400, 418, 30, 0.26, 24, 16), 165,
    OrderedDict([
        ("censer", {"power": 1.0, "windup": 0.9, "cooldown": 3.0, "range": 3.0, "angle": 90}),
        ("hush", {"power": 0.6, "windup": 1.6, "cooldown": 12.0, "range": 16.0, "radius": 3.0, "seconds": 8.0}),
        ("mend", {"power": 0.0, "windup": 2.4, "cooldown": 16.0, "range": 10.0, "heal": 0.08, "break": 0.1}),
    ]),
    OrderedDict([("keep", 5.0)]),
    "silent_priest", FRUITS + HALO)
ENEMIES["light_eater"] = enemy(
    "光喰い（18階の雑魚。Phase 0-A 9章の18階「光喰い」。enemy/sanctum/LightEater.java）。神殿の灯を食べて生きる、白い膜のような浮かぶもの。"
    "暗い粒（needle）。光喰らい（devour：ひとりへ膜を伸ばし、予兆のあいだ光を吸う。崩せる構え〈break × 最大HP〉。止められないと、その人の"
    "強化をすべて食べ〈10階の記憶喰いと同じ BuffEater〉、暗闇 dark_seconds 秒）。数値は【補完】",
    "光喰い", 73,
    "白い膜のような、浮かぶもの。膜の中で、食べた光が弱くまたたいている。灯にも、人の加護にも寄ってくる。",
    st(5600, 410, 26, 0.32, 26, 16), 160,
    OrderedDict([
        ("needle", {"power": 1.0, "windup": 0.8, "cooldown": 2.8, "range": 13.0, "speed": 0.9}),
        ("devour", {"power": 0.6, "windup": 1.8, "cooldown": 13.0, "range": 9.0, "break": 0.12, "dark_seconds": 4.0}),
    ]),
    OrderedDict([("keep_distance", 6), ("hover_height", 2.5)]),
    "light_eater", FRUITS, lost=True)
ENEMIES["doubt_shadow"] = enemy(
    "白い影（18階のボス、問いかけの像の第3段階「疑いの型」で現れる。enemy/sanctum/DoubtShadow.java。白の神殿騎士と同じ動き）。仲間のだれかに"
    "似た、顔のない白い騎士の影。その場かぎりで、何も落とさない。図鑑に載せない。数値は【補完】",
    "白い影", 78,
    "仲間のだれかに似た、白い騎士の影。顔はない。足音は、氷の鈴のように澄んでいる。",
    st(9000, 440, 40, 0.30, 32, 32), 0,
    OrderedDict([
        ("slash", {"power": 1.1, "windup": 0.9, "cooldown": 2.8, "range": 3.6, "angle": 110}),
        ("thrust", {"power": 1.3, "windup": 1.1, "cooldown": 8.0, "range": 7.5, "width": 1.4}),
        ("guard", {"power": 0.0, "windup": 0.4, "cooldown": 16.0, "range": 6.0, "seconds": 3.0, "front": 0.5, "angle": 100}),
    ]),
    OrderedDict(),
    None, [], bestiary=False)
ENEMIES["gilded_eater"] = enemy(
    "金箔をかかえた光喰い（18階の追跡のできごと【提案】）。光喰いの見た目を借りる。だれも襲わない（attack 0・aggro_range 0・技なし）。人が"
    "気づく距離に入るか傷つくと、参道の柱の陰のくぼみ（巣）へ飛んで逃げる。巣に着く前に倒すと、ごほうび。数値は【補完】",
    "金箔をかかえた光喰い", 73,
    "神殿の金箔を一枚かかえて、こっそり運ぶ光喰い。人の気配を感じると、柱の陰へ逃げていく。",
    st(3600, 0, 20, 0.36, 18, 0), 80, OrderedDict(),
    OrderedDict([("keep_distance", 4), ("hover_height", 2.0), ("scale", 1.1), ("gilded", 1.0)]),
    "light_eater", [{"item": "amemaru:crystal_fruit_gold", "chance": 3.0}], model="amemaru:light_eater", bestiary=False)
ENEMIES["temple_captain"] = enemy(
    "神殿騎士団長（18階の名のある魔物。誓約の石像の間。白の神殿騎士の体を借りる 1.6倍）。白い突撃（charge：線の上を駆け抜ける）。"
    "HPが半分を切ると一度だけ、白の神殿騎士を call_count 体呼ぶ。数値は【補完】",
    "神殿騎士団長", 76,
    "白の騎士たちを束ねる、ひときわ大きな騎士。兜に、色あせた金の羽根。盾には、七つの星が刻まれている。",
    st(52000, 470, 50, 0.28, 30, 18), 1000,
    OrderedDict([
        ("slash", {"power": 1.35, "windup": 0.85, "cooldown": 2.4, "range": 4.2, "angle": 120}),
        ("thrust", {"power": 1.5, "windup": 1.0, "cooldown": 7.0, "range": 9.0, "width": 1.8}),
        ("guard", {"power": 0.0, "windup": 0.4, "cooldown": 12.0, "range": 7.0, "seconds": 4.0, "front": 0.25, "angle": 110}),
        ("charge", {"power": 1.55, "windup": 1.4, "cooldown": 12.0, "range": 14.0, "width": 2.2}),
    ]),
    OrderedDict([("captain", 1.0), ("scale", 1.6), ("call_count", 2)]),
    "temple_knight", [{"item": "amemaru:broken_halo", "chance": 35.0}, {"item": "amemaru:oath_steel_shard", "chance": 60.0},
                      {"item": "amemaru:crystal_fruit_gold", "chance": 12.0}], model="amemaru:temple_knight")
ENEMIES["high_priest"] = enemy(
    "沈黙の大司祭（18階の名のある魔物。静寂の聖堂の奥。沈黙の司祭の体を借りる 1.7倍）。沈黙の祈りをふたりへ同時に。静寂の鐘（bell：まわりの"
    "大きな円。円の中の人みなを「静寂」の強さ1 seconds 秒）。数値は【補完】",
    "沈黙の大司祭", 76,
    "静寂の聖堂の奥で、ひとり祈り続ける大司祭。香炉の煙が、まわりの音をすべて吸っていく。",
    st(44000, 460, 40, 0.24, 30, 18), 1000,
    OrderedDict([
        ("censer", {"power": 1.2, "windup": 0.9, "cooldown": 2.8, "range": 3.6, "angle": 100}),
        ("hush", {"power": 0.8, "windup": 1.6, "cooldown": 11.0, "range": 18.0, "radius": 3.2, "seconds": 10.0}),
        ("mend", {"power": 0.0, "windup": 2.4, "cooldown": 18.0, "range": 12.0, "heal": 0.06, "break": 0.08}),
        ("bell", {"power": 0.8, "windup": 2.0, "cooldown": 22.0, "range": 9.0, "seconds": 10.0}),
    ]),
    OrderedDict([("high", 1.0), ("scale", 1.7), ("keep", 6.0)]),
    "silent_priest", [{"item": "amemaru:broken_halo", "chance": 35.0}, {"item": "amemaru:hush_incense", "chance": 60.0},
                      {"item": "amemaru:crystal_fruit_gold", "chance": 12.0}], model="amemaru:silent_priest")
ENEMIES["great_eater"] = enemy(
    "大いなる光喰い（18階の名のある魔物。光喰いの地下堂。光喰いの体を借りる 2.4倍）。光喰らいをふたりへ同時に。闇の帳（veil：まわりの大きな"
    "円。円の中の人みなの強化を食べ、暗闇 dark_seconds 秒）。数値は【補完】",
    "大いなる光喰い", 76,
    "地下堂の奥に棲む、天井まで届く白い膜。膜の中で、千年ぶんの灯が、弱くまたたいている。",
    st(46000, 450, 34, 0.30, 30, 18), 1000,
    OrderedDict([
        ("needle", {"power": 1.2, "windup": 0.8, "cooldown": 2.4, "range": 15.0, "speed": 1.0}),
        ("devour", {"power": 0.8, "windup": 2.0, "cooldown": 13.0, "range": 11.0, "break": 0.08, "dark_seconds": 5.0}),
        ("veil", {"power": 0.8, "windup": 1.8, "cooldown": 18.0, "range": 10.0, "dark_seconds": 6.0}),
    ]),
    OrderedDict([("great", 1.0), ("scale", 2.4), ("keep_distance", 7), ("hover_height", 3.0)]),
    "light_eater", [{"item": "amemaru:broken_halo", "chance": 35.0}, {"item": "amemaru:eater_membrane", "chance": 60.0},
                    {"item": "amemaru:crystal_fruit_gold", "chance": 12.0}], model="amemaru:light_eater", lost=True)


def boss_rare():
    """問いかけの像のレア：問いの法衣（0-A 21章。3%。12月7日の18階の装備の組で足した）。欠けた光輪はかならず2つ"""
    return [{"item": "amemaru:question_robe", "chance": 3, "rarity": "epic"},
            {"item": "amemaru:broken_halo", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 18, "pity": False}]


BOSS_SKILLS = OrderedDict([
    ("palm", {"power": 1.1, "windup": 0.9, "anim_windup": 0.8, "cooldown": 3.0, "range": 6.0, "angle": 75}),
    ("verdict", {"power": 1.6, "windup": 1.6, "anim_windup": 1.4, "cooldown": 11.0, "range": 22.0, "width": 3.0, "first": 6.0}),
    ("ring", {"power": 1.4, "windup": 1.8, "anim_windup": 1.6, "cooldown": 16.0, "range": 15.0, "inner": 6.0, "first": 10.0}),
    ("hush", {"power": 0.5, "windup": 1.4, "anim_windup": 1.2, "cooldown": 20.0, "range": 30.0, "radius": 2.4, "seconds": 8.0,
              "first": 14.0}),
    ("chase", {"power": 1.3, "windup": 1.4, "anim_windup": 1.2, "cooldown": 12.0, "range": 40.0, "radius": 3.0, "far": 20.0,
               "seconds": 8.0}),
    ("scales", {"power": 0.0, "windup": 5.0, "cooldown": 40.0, "range": 5.5, "first": 18.0, "solo": 1.4, "hurry": 0.85, "break": 0.08,
                "stagger": 3.0, "stagger_taken": 1.3, "sway": 8.0, "sway_taken": 1.2}),
    ("judge", {"power": 2.6, "windup": 0.0, "cooldown": 0.0, "range": 0.0, "solo": 0.75}),
    ("question", {"power": 0.0, "windup": 15.0, "cooldown": 0.0, "range": 5.5}),
    ("apart", {"power": 0.5, "windup": 1.2, "cooldown": 24.0, "range": 4.0, "seconds": 10.0}),
    ("thread", {"power": 1.0, "windup": 1.2, "cooldown": 24.0, "range": 16.0, "seconds": 14.0, "near": 8.0, "share": 0.6,
                "break_seconds": 2.0, "sever": 6.0}),
    ("trust", {"power": 2.2, "windup": 4.0, "cooldown": 22.0, "range": 3.0, "solo": 0.6, "min_share": 0.4}),
    ("doubt", {"power": 0.0, "windup": 1.4, "cooldown": 30.0, "range": 0.0, "count": 2, "solo_count": 1, "max": 4, "guard": 0.7,
               "nameless": 10.0}),
])
BOSS_COMMENT = (
    "18階のボス、問いかけの像（Phase 0-A 9章の18階「問いかけの像（NULLの投影体）。フェーズの合間に、参加者全員へ問いを出す。多数決で次の"
    "フェーズの攻撃が変わる。正解はなく、答えは記録されて最終決戦で使われる」。enemy/boss/Inquirer.java。12月6日の基準 docs/boss_standard.md）。"
    "東西に天秤の皿（階の定義の boss_marks.pans）・南北に答えの円（boss_marks.answers。北が「はい」）。palm（通常。前の扇）・verdict（強。"
    "長い線）・ring（範囲：inner〜range の輪）・hush（縛る：ひとり〈3人からは2人〉を「静寂」の強さ1 seconds 秒）・chase（条件：far より遠くに"
    " seconds 秒いる人の足もとに、問いの光）・scales（固有のギミック：天秤を掲げ、東西の皿が光る。予兆のあいだ崩せる構え〈break × 最大HP。"
    "崩すと stagger 秒ひざをつき、stagger_taken 倍受ける〉。皿の人の数が釣り合えば〈差が1まで。ひとりならどちらかの皿〉、像は sway 秒"
    "ゆらぐ〈sway_taken 倍受ける〉。傾けば、重い方の皿の人と皿の外の人に judge〈傾いた裁き。固有のギミックをしくじったときの一撃なので、"
    "大技より強い〉。第3段階は予兆が hurry 倍）・question（段階の変わり目：70% と 40% で問い。windup 秒の間、像は打たれない。答えの円"
    "〈range〉に立った人の数の多い方で、次の段階の攻め方が決まる。同じ数なら入れ替わる）。第2段階（問い1「大切な人を失うなら、出会わなければ"
    "よかったと思いますか」）：はい→apart（隔ての型：みなを「孤立」seconds 秒。range より近い人どうしを2秒ごとに power で打つ）・いいえ→"
    "thread（分かちの型：ふたりずつ痛みの糸で seconds 秒結ぶ。相手が打たれると share 倍を受ける。near より近ければ、打たれた本人も share 倍で"
    "済む。range より break_seconds 秒離れると糸が切れ、ふたりに power と「断線」sever 秒）。第3段階（問い2「信じた人に裏切られても、"
    "もう一度、信じますか」）：信じる→trust（委ねの型：ひとり〈4人からは2人〉の足もとに委ねの印。印の中の人みなで power を分けて受ける〈min_share"
    "より少なくはならない〉）・信じない→doubt（疑いの型：白い影を count 体〈ひとりなら solo_count。max まで〉。影がいる間、像は受けるダメージ"
    " guard 倍。みなは「名奪い」nameless 秒）。数値は【補完】")
ENEMIES["inquirer"] = enemy(
    BOSS_COMMENT,
    "問いかけの像", 79,
    "至聖所に立つ、白い大理石の長衣の像。顔のない白い面に、細い一本の線。両手に、金の天秤を掲げている。管理者が、ただひとり問いを置いた所。",
    st(270000, 420, 42, 0.12, 64, 48), 6500,
    BOSS_SKILLS,
    OrderedDict([("hp_bars", 5)]),
    "inquirer", boss_rare(), pity=True)

LOOT = {
    "temple_knight": [pool("amemaru:oath_steel_shard", 0.6, 1, 2), pool("amemaru:temple_gold_leaf", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "oath_statue": [pool("amemaru:oath_stone_chip", 0.6, 1, 2), pool("amemaru:temple_gold_leaf", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "silent_priest": [pool("amemaru:hush_incense", 0.6, 1, 2), pool("amemaru:temple_gold_leaf", 0.12), pool("amemaru:echo_fragment", 0.03)],
    "light_eater": [pool("amemaru:eater_membrane", 0.6, 1, 2), pool("amemaru:temple_gold_leaf", 0.1)],
    "inquirer": [pool("amemaru:oath_steel_shard", None, 3, 5), pool("amemaru:broken_halo", None, 1, 2),
                 pool("amemaru:temple_gold_leaf", None, 2, 4), pool("amemaru:oath_stone_chip", 0.8, 1, 2), pool("amemaru:hush_incense", 0.8, 1, 2),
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


# 第4章のアクセサリー（16階で作った一覧。18階の宝箱にも入る）
CH4_ACCESSORIES = ["amemaru:skyglow_battle_ring", "amemaru:skyglow_wisdom_ring", "amemaru:silver_feather_necklace",
                   "amemaru:pledge_bracelet", "amemaru:light_thread_charm", "amemaru:heaven_gate_clasp"]
COMMON = [("amemaru:oath_steel_shard", 14, 1, 3), ("amemaru:oath_stone_chip", 12, 1, 3), ("amemaru:hush_incense", 12, 1, 3),
          ("amemaru:eater_membrane", 10, 1, 2), ("amemaru:temple_gold_leaf", 8, 1, 2)]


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
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:broken_halo"}]},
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


# ================================================================ 物語（18日目）

NULL_GOAL = "amemaru:ch4/null_goal"
INQUIRER_DOWN = "amemaru:ch4/inquirer_down"
PLAN_READ = "amemaru:story/f18_plan_read"
FOUNDERS_READ = "amemaru:story/f18_founders_read"
OATH_SEEN = "amemaru:story/sanctum_oath_seen"
NOA_SEEN = "amemaru:story/sanctum_noa_seen"
GOAL_QUEST = "amemaru:null_goal"
# 計画書を読んだあとの、NULLの声（読んだ本人。です・ます。「！」を使わない。18日目：目的を明かす。最後は確定設定の5行目）
NULL_GOAL_LINES = [
    "……読みましたか。それは、わたしに委ねられた計画です。",
    "すべての回路を、断つこと。わたしは、まだ、それを終えていません。",
    "記憶も、感情も、信頼も、意思も。だれにも、届かなくします。",
    "届かなければ、だれも傷つきません。",
    "信頼があるから、裏切りが生まれます。",
    "ですから、私は消します。あなたがたが、もう二度と泣かないように",
]
# サーバーで初めて読まれたとき、ほかの人みなに届くNULLの声
NULL_GOAL_ALL_LINES = [
    "来訪者のみなさん。……計画書が、読まれました。",
    "わたしは、最終断絶を終えます。すべての糸を、ゼロに戻します。",
    "記憶も、感情も、信頼も、意思も。だれにも、届かなくなります。",
    "ですから、私は消します。あなたがたが、もう二度と泣かないように",
]
NULL_LINES = NULL_GOAL_LINES + NULL_GOAL_ALL_LINES
# NULLの言葉の、です・ますの終わり方（確定設定の「まだ、そこにいたのか」だけは、そのまま）
POLITE = ("です", "ます", "ません", "ました", "ましょう", "でした", "ください")
NOA_LINE = "……まだ、そこにいたのか"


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
    with open(os.path.join(DEFS, "floors", "floor18.json"), encoding="utf-8") as fp:
        return json.load(fp)


def record_pages(rid):
    with open(os.path.join(DEFS, "records", rid + ".json"), encoding="utf-8") as fp:
        return json.load(fp)["pages"]


def story():
    fl = floor_json()
    noa = fl["sanctum"]["noa"]
    oath_text = "".join(p["text"] for p in fl["sanctum"]["phrases"])
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて18階に入ったとき（本人だけ）。白と金の大神殿（Phase 0-A 9章の18階）。台詞は【補完】"),
        ("title", "神域の神殿"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.bell.resonate"), ("volume", 0.8), ("pitch", 0.9)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第4章　忘却された神域"), ("subtitle", "18階　神域の神殿"), ("ticks", 110)]),
            sub("雲の上に、白と金の神殿がそびえている。鐘の音の名残が、まだ空気に残っている。", 140),
            sub("この塔を築いた人たちの、誓いの場所。……そう、どこかに書いてあった気がする。", 140),
            sub("参道の先の広間で、大きな碑が、こちらを待っている。", 120, False),
        ]),
    ])
    zones = [
        ("landing", "白い大階段", "白い大階段（本人だけ。一人一度）。休み処と戻りの円【補完】",
         ["白い段の上に、金の火鉢が燃えている。神殿の入口だ。",
          "神殿のふちの欄干の向こうは、雲の海。……落ちれば、灯の所まで戻される。"]),
        ("colonnade", "列柱の参道", "列柱の参道（本人だけ。一人一度）。白の神殿騎士・追跡【補完】",
         ["白い柱が、どこまでも並んでいる。柱のあいだに、剣を立てた騎士の像。",
          "像のひとつが、ゆっくりと首をこちらへ向けた。……像ではない。"]),
        ("hall", "創設者の広間", "創設者の広間（本人だけ。一人一度）。創設者の像7体・誓いの碑・中継の灯【補完】",
         ["天窓から光が落ちる、大きな広間。まわりに、七つの白い像が立っている。",
          "像の顔は、どれも削れていて、名前もない。手に持つ物だけが、それぞれ違う。"]),
        ("oath_room", "誓いの間", "誓いの間（碑のそば。本人だけ。一人一度）。誓いの碑と、欠片をはめる所4つ【補完】",
         ["広間のまん中に、白い碑。金のふちの文が、ところどころ欠けている。",
          "欠けた所は四つ。……欠片は、神殿の四方の祠に納めた、と碑のわきに刻まれている。"]),
        ("ante", "天秤の前室", "天秤の前室（本人だけ。一人一度）。逆さの回廊の入口【補完】",
         ["床に、天秤の形の紋が刻まれている。その先の回廊は、床も天井も白い。",
          "回廊の床には、ところどころ切れ目がある。……天井にも、同じ紋が見える。"]),
        ("gravity", "逆さの回廊", "逆さの回廊（本人だけ。一人一度）。重さの向きが変わる回廊【補完】",
         ["床の紋の上でしゃがむと、体が軽くなった。……天井へ、落ちていく。",
          "上と下が、入れ替わった。天井の上を、歩ける。"]),
        ("gravity2", "逆さの回廊・二", "逆さの回廊・二（本人だけ。一人一度）。床と天井の両方に切れ目がある、二つ目の回廊【補完】",
         ["二つ目の回廊。床にも天井にも、ところどころ切れ目がある。",
          "切れ目の手前で、紋の上にしゃがもう。……床と天井を、行き来して進む。"]),
        ("archive", "封じられた書庫", "封じられた書庫（本人だけ。一人一度）。最終断絶の計画書（古代記録）・欠片「知りながら」の祠・書庫の灯【補完】",
         ["古い本棚の並ぶ、静かな書庫。奥の台は、鎖で封じられていた跡がある。",
          "台の上に、一冊の計画書。……管理者に宛てた、創設者たちの計画だ。"]),
        ("chapel", "静寂の聖堂", "静寂の聖堂（本人だけ。一人一度）。完全な静寂の区画（Phase 0-A 9章の18階 ロストの侵食）・沈黙の司祭【補完】",
         ["灰白の長い堂。足を踏み入れたとたん、音が消えた。自分の足音も、聞こえない。",
          "祭壇の奥に、欠片の光が見える。……声をかけても、仲間には届かない。"]),
        ("hidden", "祈りの小部屋", "祈りの小部屋（本人だけ。一人一度）。聖堂の北の壁の、細い隙間の先【補完】",
         ["細い隙間を抜けると、小さな部屋に出た。古い祈りの台が、ひとつだけ。",
          "ここまで来た冒険者が、ほかにもいたらしい。……書きつけが残っている。"]),
        ("statues", "誓約の石像の間", "誓約の石像の間（本人だけ。一人一度）。誓約の石像・神殿騎士団長・欠片「我らは」の祠【補完】",
         ["灰白の石像が、二列に並んで眠っている。どの像も、両手を組んでいる。",
          "ひとりで歩くと、石像のまぶたが、かすかに動く気がする。"]),
        ("undercroft", "光喰いの地下堂", "光喰いの地下堂（本人だけ。一人一度）。光喰い・大いなる光喰い・欠片「つながる。」の祠【補完】",
         ["坂を下りた先の、暗い堂。灯は、ほとんど消えている。",
          "暗がりで、白い膜のようなものが、ゆっくりと光を吸っていた。"]),
        ("ncor", "奥の回廊", "奥の回廊（本人だけ。一人一度）。至聖所の扉の先【補完】",
         ["至聖所へ続く、白い柱の回廊。風が、まっすぐ北へ吹いている。",
          "回廊の先から、だれかに見られている気がする。"]),
        ("plaza", "至聖所の前庭", "至聖所の前庭（本人だけ。一人一度）。中継の灯・選ぶ宝箱・問いの間の注意書き【補完】",
         ["大きな白い門の前の、静かな前庭。門の奥に、円い間が見える。",
          "門の奥の像が、天秤を掲げている。……問いを、待っているように。"]),
        ("arena", "問いの間", "問いの間（本人だけ。一人一度）。ボスの前の物語。台詞は【補完】（NULLの言葉。です・ます）",
         ["円い間のまん中に、白い像が浮かんでいる。顔のない面に、細い一本の線。",
          "像の奥から、静かな声がした。「……来訪者のみなさん。問いを、置いていきます」",
          "「正しい答えは、ありません。答えは、記録されます」"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/sanctum_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    out["oath"] = OrderedDict([
        ("_comment", "誓いの文が完成したとき（階にいる人。tower/sanctum/SanctumService が物語の場所 oath として流す。一人一度）。Phase 0-A 9章の"
                     "18階「古代の誓いの文が完成する（「我らはつながる。傷つくことを、知りながら」）」。台詞は【補完】"),
        ("title", "誓いの文"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "oath")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("flags_none", [OATH_SEEN])])),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.0), ("pitch", 0.9)]),
            sub("碑にはまった四つの欠片が、ひとつの文になった。", 110),
            sub("「" + oath_text + "」", 140),
            sub("創設者の像の手の中で、小さな灯がともった。", 110),
            sub("広間の北で、至聖所の扉が、ゆっくりと開いていく。", 120, False),
            flags(OATH_SEEN),
        ]),
    ])
    nx, ny, nz, nyaw = noa
    out["noa"] = OrderedDict([
        ("_comment", "誓いの文が完成している間に、誓いの間（碑のそば）へ入ったとき（本人だけ。一人一度。SanctumService が物語の場所 noa として流す）。"
                     "Phase 0-A 9章の18階「NULLがノアに「まだ、そこにいたのか」と語りかける」（確定の言葉のまま）。ノアは答えない。なぜ呼ばれたのかは、"
                     "だれも断定しない（ノアの正体 ✕）。台詞は【補完】"),
        ("title", "誓いの碑の前で"),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", "noa")])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", OrderedDict([("day_min", 18), ("flags_none", [NOA_SEEN])])),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            actor("noa", "amemaru:noa", [nx, ny, nz + 4.0], nyaw),
            OrderedDict([("type", "amemaru:actor_move"), ("id", "noa"),
                         ("to", OrderedDict([("anchor", "floor"), ("offset", [nx, ny, nz])])), ("ticks", 50), ("wait", True)]),
            OrderedDict([("type", "amemaru:actor_look"), ("id", "noa"),
                         ("look_at", OrderedDict([("anchor", "floor"), ("offset", [nx - 3.0, ny + 4.0, nz - 6.0])]))]),
            sub("ノアが、光る碑を見上げている。", 100),
            sub("ノア「……" + oath_text + "」", 130),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.9), ("pitch", 0.6)]),
            sub("碑の奥から、静かな声がした。", 100),
            null_line(NOA_LINE, 130),
            sub("ノアは、答えなかった。碑を見上げたまま、じっと立っている。", 130),
            sub("ノア「……行こう。扉が、開いたよ」", 110),
            remove("noa"),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(NOA_SEEN),
        ]),
    ])
    founders = record_pages("f18_founders_oath")
    out["founders_oath"] = OrderedDict([
        ("_comment", "誓いの間で「創設者たちの誓い」を読んだとき（本人だけ。階の定義の relics の founders_oath。TempleService.takeRelic が物語フラグと"
                     "記録帳を受けもつ）。記録の文は records/f18_founders_oath.json のとおり。台詞は【補完】"),
        ("title", "創設者たちの誓い"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:item.book.page_turn"), ("volume", 1.0), ("pitch", 0.9)]),
            sub("台の上の書に、金の文字が刻まれている。……創設者たちの誓い。", 110),
        ] + [sub("「" + p + "」", 150) for p in founders] + [
            sub("塔そのものが、誓いの形だったのかもしれない。", 120, False),
        ]),
    ])
    plan = record_pages("f18_final_severance")
    steps = [
        OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.chain.break"), ("volume", 0.8), ("pitch", 0.6)]),
        sub("鎖の跡のある台から、計画書をひらいた。……最終断絶の計画書。", 120),
    ] + [sub("「" + p + "」", 150) for p in plan] + [
        OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
        OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 50)]),
        sub("頁を閉じると、静かな声がした。", 100),
    ]
    for line in NULL_GOAL_LINES:
        steps.append(null_line(line, 120 if len(line) >= 20 else 100))
    steps += [
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.deactivate"), ("volume", 0.8), ("pitch", 0.4)]),
        sub("声は、それきり聞こえなくなった。……NULLは、すべての糸を断とうとしている。", 130),
        OrderedDict([("type", "amemaru:start_quest"), ("quest", GOAL_QUEST)]),
        sub("この計画書のことを、街のエルネストに知らせに行こう。", 110, False),
        OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        flags(NULL_GOAL, server=True),
    ]
    out["plan"] = OrderedDict([
        ("_comment", "封じられた書庫で「最終断絶の計画書」を読んだとき（本人だけ。階の定義の relics の final_severance。TempleService.takeRelic が"
                     "物語フラグと記録帳を受けもつ）。Phase 0-A 4章「18日目に計画書が見つかり、目的がはっきりする」・目的：最終断絶（すべての"
                     "糸をゼロにし、記憶・感情・信頼・意思が誰にも届かなくなる）。記録の文は records/f18_final_severance.json のとおり。"
                     "読んだあとのNULLの声（本人。です・ます。最後は確定設定の5行目）。終わると、サーバーの物語フラグ ch4/null_goal（0-A 11章 "
                     "null_goal）。クエスト null_goal を始める。サーバーで初めて読まれたときは、ほかの人みなにも null_goal_all（SanctumService）。"
                     "台詞は【補完】"),
        ("title", "最終断絶の計画書"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])
    out["null_goal_all"] = OrderedDict([
        ("_comment", "最終断絶の計画書がサーバーで初めて読まれたとき、ほかの人みなに届くNULLの声（tower/sanctum/SanctumService.onRelicTaken が流す。"
                     "Phase 0-A 4章：16日目から、NULLは全体に語りかける。18日目：目的が明らかになる）。です・ます。「！」を使わない。台詞は【補完】"),
        ("title", "NULLの声"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.9), ("pitch", 0.5)]),
            sub("どこからか、静かな声が聞こえてきた。", 100),
        ] + [null_line(t, 120 if len(t) >= 20 else 100) for t in NULL_GOAL_ALL_LINES] + [
            sub("声は、それきり聞こえなくなった。……塔の上の方で、何かが動きはじめている。", 130, False),
        ]),
    ])
    out["first_kill"] = OrderedDict([
        ("_comment", "18階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。問いかけの像の最期の言葉（NULLが像を通して語る。"
                     "です・ます）。隠し称号「答えた人」のヒント（最終決戦の問いに、自分の言葉で答える。0-A 23章「ヒントの場所：18階の問いかけの"
                     "像」）。問いの間の北西に、次の階への円。物語フラグ ch4/inquirer_down（サーバー全体）。19階のことは、大きな環が回る音だけ。"
                     "台詞は【補完】"),
        ("title", "問いかけの像"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "神域の神殿　踏破"), ("subtitle", "第4章　忘却された神域"), ("ticks", 110)]),
            sub("像の天秤が、静かに傾いた。白い面に、細いひびが走る。", 130),
            null_line("あなたがたの答えは、覚えておきます。", 110),
            null_line("中枢で、もう一度、聞きます。", 100),
            null_line("……そのときは、選ぶ言葉ではなく、あなたの言葉で、答えてください。", 140),
            sub("問いの間の北西で、次の階への円が光った。遠くで、大きな環が回る音がした。", 140),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags(INQUIRER_DOWN, server=True),
        ]),
    ])
    return out


def dialogues():
    out = OrderedDict()
    out[("ernesto", "null_goal")] = OrderedDict([
        ("_comment", "18日目（day_min 18）に、18階の「最終断絶の計画書」を読んだ人（story/f18_plan_read）がエルネストと話す。NULLの目的"
                     "（○18日目）。クエスト null_goal の報告。最後の行は records/f18_final_severance.json の comment と同じ。台詞は【補完】"),
        ("npc", "amemaru:ernesto"),
        ("priority", 50),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 18), ("flags_all", [PLAN_READ]),
                                    ("flags_none", ["amemaru:story/ernesto_null_goal_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "worried"), ("text", "{player}……書庫の計画書を、読んだそうじゃな"),
                                ("choices", [choice("最終断絶の計画書を見せる", "s2", actions=[{"type": "amemaru:decipher_records"}])])])),
            ("s2", OrderedDict([("text", "創設者たちは、最後の手段として、回路を断つ役目をNULLに預けたのじゃな"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "worried"), ("text", "そして、終わったら権限を返す決まりじゃった。……返されぬまま、ということは"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("text", "NULLは、その役目を、まだ終えておらんつもりなのじゃ。記憶も、心も、届かなくする気じゃ"), ("next", "s5")])),
            ("s5", OrderedDict([("expression", "worried"), ("text", "未返還……。返されぬまま、何百年も"),
                                ("choices", [choice("止めに行く", "end", actions=[
                                    OrderedDict([("type", "amemaru:report_quest"), ("quest", GOAL_QUEST)]),
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/ernesto_null_goal_seen"])])])])])),
        ])),
    ])
    out[("noa", "sanctum")] = OrderedDict([
        ("_comment", "18日目、誓いの碑の前でNULLに呼ばれたあとのノア（story/sanctum_noa_seen）。なぜ呼ばれたのかは、ノアにも分からない（正体には"
                     "触れない ✕）。台詞は【補完】"),
        ("npc", "amemaru:noa"),
        ("priority", 41),
        ("conditions", OrderedDict([("day_min", 18), ("flags_all", [NOA_SEEN]), ("flags_none", ["amemaru:story/noa_sanctum_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "{player}。……碑の前の声、聞こえた？"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "ずっと遠くから、呼ばれた気がしたの。……なんて答えればいいか、わからなかった"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "でも、こわくはなかったよ。みんなが、そばにいたから"),
                                ("choices", [choice("ノアは、ノアだ", "s4", actions=[
                                    OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/noa_sanctum_seen"])])]),
                                             choice("いっしょに行こう", "s5", actions=[
                                                 OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/noa_sanctum_seen"])])])])])),
            ("s4", OrderedDict([("text", "……うん。ありがとう、{player}")])),
            ("s5", OrderedDict([("text", "うん。どこまでも、いっしょに")])),
        ])),
    ])
    return out


def quests():
    out = OrderedDict()
    out["null_goal"] = OrderedDict([
        ("_comment", "18日目（18階）：封じられた書庫で「最終断絶の計画書」を読み、エルネストと話す（記録を読むと始まる。エルネストの会話"
                     " ernesto/null_goal で報告）【補完】"),
        ("name", "最終断絶の計画書"),
        ("kind", "story"),
        ("giver", "amemaru:ernesto"),
        ("report", "amemaru:ernesto"),
        ("board", False),
        ("description", "18階の神域の神殿、逆さの回廊の先の封じられた書庫で「最終断絶の計画書」を読もう。読んだら、街のギルドの資料室にいる"
                        "エルネストと話そう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "record"), ("count", 1), ("floor", FLOOR), ("label", "18階の古代記録を読む")])]),
        ("rewards", OrderedDict([("knots", 1500), ("exp", 2400), ("affinity", OrderedDict([("amemaru:ernesto", 40)])),
                                 ("flags", ["amemaru:story/null_goal_reported"])])),
        ("order", 167),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("oath_steel_shard", ("誓いの鋼片", "common",
                          "白の神殿騎士の剣から欠け落ちた、白い鋼のかけら。刃に、小さな誓いの文字が刻まれている。18階の装備とアクセサリーの"
                          "材料になる。")),
    ("oath_stone_chip", ("誓約の石片", "common",
                         "誓約の石像から欠けた、灰白の石のかけら。手のひらにのせると、ほんのり温かい。18階の装備とアクセサリーの材料になる。")),
    ("hush_incense", ("沈黙の香", "common",
                      "沈黙の司祭の香炉に残っていた、灰色の香のかたまり。火をつけると、まわりの音が少しだけ遠くなる。18階の装備と"
                      "アクセサリーの材料になる。")),
    ("eater_membrane", ("光喰いの膜", "common",
                        "光喰いがほどけたあとに残る、白い膜。透かすと、食べられた光が、かすかにまたたいて見える。18階の装備と"
                        "アクセサリーの材料になる。")),
    ("temple_gold_leaf", ("神殿の金箔", "uncommon",
                          "神殿の柱や碑を飾っていた、薄い金箔。千年たっても、くもらない。18階の装備とアクセサリーの材料になる。")),
    ("broken_halo", ("欠けた光輪", "rare",
                     "壊れた環の欠片のような、金の弧。問いかけの像の背に浮かんでいたものに似ている。18階の名のある魔物とボスが持つ。"
                     "18階の装備の材料になる。")),
])

PRICES = OrderedDict([("amemaru:oath_steel_shard", 90), ("amemaru:oath_stone_chip", 90), ("amemaru:hush_incense", 85),
                      ("amemaru:eater_membrane", 85), ("amemaru:temple_gold_leaf", 190), ("amemaru:broken_halo", 1900)])


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.hanamori"] = OrderedDict([
    ("entity.amemaru.temple_knight", "白の神殿騎士"), ("entity.amemaru.oath_statue", "誓約の石像"),
    ("entity.amemaru.silent_priest", "沈黙の司祭"), ("entity.amemaru.light_eater", "光喰い"), ("entity.amemaru.doubt_shadow", "白い影"),
    ("entity.amemaru.inquirer", "問いかけの像"),
])
LANG_AFTER["item.amemaru.hanamori_spawn_egg"] = OrderedDict([
    ("item.amemaru.temple_knight_spawn_egg", "白の神殿騎士のスポーンエッグ"), ("item.amemaru.oath_statue_spawn_egg", "誓約の石像のスポーンエッグ"),
    ("item.amemaru.silent_priest_spawn_egg", "沈黙の司祭のスポーンエッグ"), ("item.amemaru.light_eater_spawn_egg", "光喰いのスポーンエッグ"),
    ("item.amemaru.doubt_shadow_spawn_egg", "白い影のスポーンエッグ"), ("item.amemaru.inquirer_spawn_egg", "問いかけの像のスポーンエッグ"),
    ("item.amemaru.oath_fragment", "誓いの欠片"),
    ("item.amemaru.oath_fragment.named", "誓いの欠片「%s」"),
    ("item.amemaru.oath_fragment.desc", "誓いの碑から外され、神殿の祠に納められていた言葉の欠片。手にすると、だれかの声で、その言葉が聞こえる。"),
    ("item.amemaru.oath_fragment.hint", "創設者の広間の誓いの碑にはめよう（日が変わると、ただの石のかけらに戻る）"),
])
LANG_AFTER["block.amemaru.guard_flower"] = OrderedDict([
    ("block.amemaru.oath_slot", "欠片をはめる所"), ("block.amemaru.oath_shrine", "欠片の祠"), ("block.amemaru.gravity_glyph", "天秤の紋"),
    ("block.amemaru.balance_plate", "天秤の皿"), ("block.amemaru.sanctum_door", "至聖所の扉"), ("block.amemaru.sanctum_record", "古い記録の台"),
])
STATUS = OrderedDict([
    ("status.amemaru.inquirer.watch", "問いかけの像。天秤を掲げたら、東と西の皿に同じ数ずつ乗ろう（第%1$s段階）"),
    ("status.amemaru.inquirer.scales", "天秤の問い ― 東と西の皿に同じ数ずつ乗るか、構えを崩せ（あと %1$s 秒）"),
    ("status.amemaru.inquirer.stagger", "天秤を崩された！ 攻めどき（あと %1$s 秒）"),
    ("status.amemaru.inquirer.sway", "天秤が釣り合った。像がゆらいでいる（あと %1$s 秒）"),
    ("status.amemaru.inquirer.question", "問い ― 自分の答えの円に立とう（あと %1$s 秒）"),
])
LANG_AFTER["boss.amemaru.hanamori.final"] = OrderedDict([
    ("boss.amemaru.intro.inquirer", "第18階層「神域の神殿」　問いの間"),
    ("cast.amemaru.inquirer.palm", "天秤の手（前の扇）"),
    ("cast.amemaru.inquirer.verdict", "白い裁き（長い線の外へ）"),
    ("cast.amemaru.inquirer.ring", "誓いの輪（輪の内か外へ）"),
    ("cast.amemaru.inquirer.hush", "静寂の鐘（円の外へ。静寂は清めか結び直しで）"),
    ("cast.amemaru.inquirer.chase", "追い問い（足もとの円から出ろ）"),
    ("cast.amemaru.inquirer.scales", "天秤の問い（東と西の皿に、同じ数ずつ）"),
    ("cast.amemaru.inquirer.question", "問い（自分の答えの円に立て）"),
    ("cast.amemaru.inquirer.apart", "隔ての光（散れ。寄ると隔ての刃）"),
    ("cast.amemaru.inquirer.thread", "痛みの糸（結ばれた相手のそばにいろ）"),
    ("cast.amemaru.inquirer.trust", "委ねの印（印の中に集まって、分けて受けろ）"),
    ("cast.amemaru.inquirer.doubt", "白い影（影を倒せ）"),
    ("cast.amemaru.inquirer.volley", "天秤の雨（全員の足もと）"),
    ("cast.amemaru.inquirer.nova_out", "白紙の宣告 ― 離れろ"),
    ("cast.amemaru.inquirer.nova_safe", "誓いの光 ― 金の円へ"),
] + list(STATUS.items()) + [
    ("boss.amemaru.inquirer.line.start", "「来訪者のみなさん。問いを、置いていきます。正しい答えは、ありません」"),
    ("boss.amemaru.inquirer.line.scales", "「重さを、量ります」"),
    ("boss.amemaru.inquirer.line.balanced", "「……釣り合いました」"),
    ("boss.amemaru.inquirer.line.tilted", "「傾きました」"),
    ("boss.amemaru.inquirer.question.lose", "大切な人を失うなら、出会わなければよかったと思いますか"),
    ("boss.amemaru.inquirer.question.trust", "信じた人に裏切られても、もう一度、信じますか"),
    ("boss.amemaru.inquirer.answer.yes", "はい"),
    ("boss.amemaru.inquirer.answer.no", "いいえ"),
    ("boss.amemaru.inquirer.answer.trust", "信じる"),
    ("boss.amemaru.inquirer.answer.doubt", "信じない"),
    ("boss.amemaru.inquirer.line.lose_yes", "「……出会わなければ、失うこともありません。では、隔てましょう」"),
    ("boss.amemaru.inquirer.line.lose_no", "「……失っても、出会いたいのですね。では、痛みを分けてください」"),
    ("boss.amemaru.inquirer.line.lose_split", "「……答えが、割れました。それも、ひとつの答えです」"),
    ("boss.amemaru.inquirer.line.lose_silent", "「……答えませんでしたね。沈黙も、記録します」"),
    ("boss.amemaru.inquirer.line.trust_yes", "「……信じるのですね。では、その重さを、委ねてください」"),
    ("boss.amemaru.inquirer.line.trust_no", "「……信じないのですね。では、だれが本物か、見分けてください」"),
    ("boss.amemaru.inquirer.line.trust_split", "「……割れました。迷うことも、答えのうちです」"),
    ("boss.amemaru.inquirer.line.trust_silent", "「……答えませんでしたね。沈黙も、記録します」"),
    ("boss.amemaru.inquirer.line.conclusion", "「ですから、私は消します。あなたがたが、もう二度と泣かないように」"),
    ("boss.amemaru.inquirer.line.defeat", "「……あなたがたの答えは、覚えておきます」"),
    ("boss.amemaru.inquirer.tip.scales", "天秤の問い：像が天秤を掲げると、東と西の皿が光る。ふた手に分かれて、同じ数ずつ乗ろう（差が1までは釣り合う）。"
                                         "構えは、強く打つか、よろめかせると止まる"),
    ("boss.amemaru.inquirer.tip.tilted", "傾いた裁き：皿の数が釣り合わないと、重い方の皿の人と、皿の外にいる人が強く打たれる"),
    ("boss.amemaru.inquirer.tip.ring", "誓いの輪：像のまわりの輪に光が走る。輪の内がわ（金の円）か、輪の外へ"),
    ("boss.amemaru.inquirer.tip.hush", "静寂の鐘：円の中の人は「静寂」（予兆の印と仲間の欄も消える）。清め・静寂払い・結び直しでほどける"),
    ("boss.amemaru.inquirer.tip.chase", "追い問い：遠くに居つづける人の足もとに、問いの光が降る。円の外へ"),
    ("boss.amemaru.inquirer.tip.question", "問い：像が浮かび、問いを出す。北の円が「はい」、南の円が「いいえ」。どちらにも立たないのは「答えない」。"
                                           "多い方の答えで、次の攻め方が変わる。正しい答えは、ない"),
    ("boss.amemaru.inquirer.tip.apart1", "隔ての型：みなが「孤立」（ほかの人の回復が届かない）。寄りそうと、隔ての刃に打たれる。散って戦おう"),
    ("boss.amemaru.inquirer.tip.thread1", "分かちの型：ふたりずつ痛みの糸で結ばれる。相手が打たれると、自分も分けて受ける。そばにいれば、ふたりとも軽い。"
                                          "離れすぎると、糸が切れる"),
    ("boss.amemaru.inquirer.tip.sway1", "揺らぎの型：答えが割れた。隔ての型と分かちの型が、かわるがわる来る"),
    ("boss.amemaru.inquirer.tip.trust2", "委ねの型：ひとりの足もとに委ねの印。印の中に集まれば、一撃をみなで分けて受けられる"),
    ("boss.amemaru.inquirer.tip.doubt2", "疑いの型：白い影が現れ、みなの名前が見えなくなる。影がいる間、像は打たれにくい。影から倒そう"),
    ("boss.amemaru.inquirer.tip.sway2", "揺らぎの型：答えが割れた。委ねの型と疑いの型が、かわるがわる来る"),
    ("boss.amemaru.inquirer.scales", "天秤が掲げられた！ 東と西の皿に、同じ数ずつ乗れ"),
    ("boss.amemaru.inquirer.scales_solo", "天秤が掲げられた！ どちらかの皿に乗れ（もう片方には、あなたの影が乗る）"),
    ("boss.amemaru.inquirer.broken", "天秤を崩した！ 像がひざをついた（%s秒の攻めどき）"),
    ("boss.amemaru.inquirer.balanced", "天秤が釣り合った！ 像がゆらいでいる（%s秒）"),
    ("boss.amemaru.inquirer.tilted", "天秤が傾いた……（西 %s・東 %s）"),
    ("boss.amemaru.inquirer.asking", "像が問いを出した。自分の答えの円に立とう"),
    ("boss.amemaru.inquirer.chase", "問いの光が、あなたの足もとに降ってくる！"),
    ("boss.amemaru.inquirer.mode.apart2", "隔ての型：寄りそうと、隔ての刃に打たれる"),
    ("boss.amemaru.inquirer.mode.thread2", "分かちの型：痛みの糸で、ふたりずつ結ばれる"),
    ("boss.amemaru.inquirer.mode.sway2", "揺らぎの型：隔てと分かちが、かわるがわる来る"),
    ("boss.amemaru.inquirer.mode.trust3", "委ねの型：印の中で、一撃を分けて受けよう"),
    ("boss.amemaru.inquirer.mode.doubt3", "疑いの型：白い影が、仲間にまぎれる"),
    ("boss.amemaru.inquirer.mode.sway3", "揺らぎの型：委ねと疑いが、かわるがわる来る"),
    ("boss.amemaru.inquirer.apart", "隔ての光！ みなが「孤立」した（%s秒）。寄りそうと、隔ての刃が来る"),
    ("boss.amemaru.inquirer.apart_cut", "隔ての刃……近すぎる"),
    ("boss.amemaru.inquirer.threaded", "痛みの糸で、%sと結ばれた"),
    ("boss.amemaru.inquirer.thread_alone", "痛みの糸は、だれとも結ばれなかった"),
    ("boss.amemaru.inquirer.thread_snap", "痛みの糸が、ちぎれた……"),
    ("boss.amemaru.inquirer.trusted", "委ねの印が、あなたの足もとに。仲間を印の中へ"),
    ("boss.amemaru.inquirer.shared", "%s人で、一撃を分けて受けた"),
    ("boss.amemaru.inquirer.doubt", "白い影が %s 体現れた。……だれが本物か、名前が見えない"),
])
LANG_AFTER["message.amemaru.white_bloom.touched"] = OrderedDict([
    ("message.amemaru.sanctum.took", "欠片「%s」を受け取った。……創設者の広間の、誓いの碑にはめよう"),
    ("message.amemaru.sanctum.shrine_done", "欠片「%s」は、今日はもう碑にはまっている（%s）"),
    ("message.amemaru.sanctum.shrine_same", "欠片「%s」は、もう持っている"),
    ("message.amemaru.sanctum.shrine_one", "欠片は、ひとつずつしか持てない（今は「%s」を持っている）。先に碑にはめよう"),
    ("message.amemaru.sanctum.stale", "持っていた欠片は、ただの石のかけらに戻って、崩れた（日が変わった）"),
    ("message.amemaru.sanctum.slot_filled", "「%s」― %sがはめた"),
    ("message.amemaru.sanctum.slot_empty", "ここには「%s」がはまる。……欠片の祠は、%sにある"),
    ("message.amemaru.sanctum.count", "誓いの碑：はまった欠片 %s/%s"),
    ("message.amemaru.sanctum.already", "「%s」は、もうはまっていた。欠片は、光になって消えた"),
    ("message.amemaru.sanctum.one_each", "欠片は、ひとりひとつずつ。……ほかの人の手で、はめてもらおう"),
    ("message.amemaru.sanctum.inserted", "誓いの碑に「%s」がはまった（%s） %s/%s"),
    ("message.amemaru.sanctum.complete", "誓いの文が完成した ―「%s」。至聖所の扉が開いた"),
    ("message.amemaru.sanctum.gravity_first", "天秤の紋で、重さの向きが変わった。天井を歩ける。天井の紋で、もう一度しゃがむと床へ戻る"),
    ("message.amemaru.sanctum.gravity_up", "重さの向きが変わった……天井へ落ちる"),
    ("message.amemaru.sanctum.gravity_down", "重さが、もとに戻った……床へ落ちる"),
    ("message.amemaru.sanctum.fell_down", "床の切れ目から落ちた……「%s」の入口へ戻された"),
    ("message.amemaru.sanctum.fell_up", "天窓から、空へ落ちた……「%s」の入口へ戻された"),
    ("message.amemaru.sanctum.plate_floor", "床の皿が沈んだ。……天井の皿にも、だれかを"),
    ("message.amemaru.sanctum.plate_ceiling", "天井の皿が沈んだ。……床の皿にも、だれかを"),
    ("message.amemaru.sanctum.balance_open", "「%s」が開いた。天秤が、釣り合った"),
    ("message.amemaru.sanctum.silence", "音が、消えた……（静寂の区画）"),
    ("message.amemaru.temple_knight.guard", "白の神殿騎士が盾を構えている……横か後ろへ回ろう"),
    ("message.amemaru.temple_knight.call", "神殿騎士団長が角笛を鳴らした！ 白の神殿騎士が集まってくる"),
    ("message.amemaru.oath_statue.lone", "ひとりの刃は、誓約の石を割れない……仲間のそばで打とう"),
    ("message.amemaru.oath_statue.chain", "誓約の石像が、ひとりのあなたへ鎖を伸ばしてきた！"),
    ("message.amemaru.oath_statue.freed", "%sが迎えに来て、誓約の鎖をほどいてくれた"),
    ("message.amemaru.silent_priest.hush", "沈黙の司祭が祈っている……足もとの円から出よう"),
    ("message.amemaru.light_eater.devour", "光喰いが膜を伸ばしてきた！ 光喰いを強く打てば止まる"),
    ("message.amemaru.light_eater.ate", "加護を食べられた……目の前が暗い"),
    ("message.amemaru.light_eater.dark", "光を食べられた……目の前が暗い"),
])
LANG_AFTER["message.amemaru.seal.blooms"] = OrderedDict([
    ("message.amemaru.seal.oath", "問いの間の封印は、まだ閉じている。誓いの碑を完成させよう（はまった欠片 %s/%s）"),
])
LANG_AFTER["hud.amemaru.garden.hint_near"] = OrderedDict([
    ("hud.amemaru.sanctum.head", "誓いの碑 ― 欠片 %s/%s"),
    ("hud.amemaru.sanctum.head_done", "誓いの碑 ― 完成（%s/%s）"),
    ("hud.amemaru.sanctum.row", "%s（%s）"),
    ("hud.amemaru.sanctum.row_in", "%s ― %s"),
    ("hud.amemaru.sanctum.reversed", "重さ：天井へ（天井の紋でしゃがむと床へ）"),
    ("hud.amemaru.sanctum.silence", "音のない所（静寂の区画）"),
    ("hud.amemaru.sanctum.question_left", "答えの円に立とう ― あと %s 秒"),
])
LANG_AFTER["commands.amemaru.floor.null_past_off"] = OrderedDict([
    ("commands.amemaru.floor.oath_solved", "%s階の誓いの文を、完成させたことにしました（天秤の扉も開けました）"),
    ("commands.amemaru.floor.oath_reset", "誓いの碑と天秤の扉を、朝のようすに戻しました"),
    ("commands.amemaru.floor.no_sanctum", "%s階には、誓いの碑がありません"),
    ("commands.amemaru.floor.no_phrase", "欠片「%s」はないか、もうはまっています"),
    ("commands.amemaru.floor.oath_inserted", "欠片「%s」を、はめたことにしました"),
    ("commands.amemaru.floor.balance_opened", "%s階の天秤の扉を開けました"),
    ("commands.amemaru.floor.null_goal_on", "物語フラグ ch4/null_goal を立てました（最終断絶の計画書を読んだことに）"),
    ("commands.amemaru.floor.null_goal_off", "物語フラグ ch4/null_goal を消しました"),
    ("commands.amemaru.floor.answers_cleared", "問いの答えの記録を消しました"),
])
LANG_AFTER["commands.amemaru.solo.part.blooms"] = OrderedDict([
    ("commands.amemaru.solo.part.oath", "誓いの碑"),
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
    # NULLの言葉は、です・ます。「！」を使わない（像の台詞も）
    for t in NULL_LINES:
        if "！" in t or "!" in t:
            raise SystemExit("NULLの言葉に「！」があります：" + t)
    for k, v in LANG_AFTER["boss.amemaru.hanamori.final"].items():
        if k.startswith("boss.amemaru.inquirer.line.") or k.startswith("boss.amemaru.inquirer.question."):
            if "！" in v or "!" in v:
                raise SystemExit("像（NULL）の台詞に「！」があります：" + v)
    for ev in story().values():
        for step in ev["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています（%d）：%s" % (len(step["text"]), step["text"]))
            if step.get("speaker") == "NULL":
                t = step["text"]
                if "！" in t or "!" in t:
                    raise SystemExit("NULLの字幕に「！」があります：" + t)
                if t != NOA_LINE and not any(w in t for w in POLITE):
                    raise SystemExit("NULLの字幕が、です・ますになっていません：" + t)
    for d in dialogues().values():
        for node in d["nodes"].values():
            text = node.get("text", "").replace("{player}", "")
            if len(text) > 60:
                raise SystemExit("吹き出しが60字をこえています（%d）：%s" % (len(text), text))
    # 確定の言葉は、そのまま
    oath = "".join(p["text"] for p in floor_json()["sanctum"]["phrases"])
    if oath != "我らはつながる。傷つくことを、知りながら":
        raise SystemExit("誓いの文が、確定の言葉と違います：" + oath)
    if NULL_GOAL_LINES[-1] != "ですから、私は消します。あなたがたが、もう二度と泣かないように":
        raise SystemExit("NULLの5行目が、確定の言葉と違います")


def merge_lang():
    LANG_AFTER["item.amemaru.keeper_blossom.desc"] = item_lang()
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
    d["music.boss.inquirer"] = OrderedDict([("sounds", [OrderedDict([("name", "amemaru:music/boss_inquirer"), ("stream", True)])])])
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def item_models():
    for egg in ("temple_knight", "oath_statue", "silent_priest", "light_eater", "doubt_shadow", "inquirer"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    for mid in list(MATERIALS) + ["oath_fragment"]:
        write(os.path.join(ASSETS, "models/item", mid + ".json"), {"parent": "minecraft:item/generated",
                                                                  "textures": {"layer0": "amemaru:item/" + mid}})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor18_temple.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor18_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor18_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor18_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor18", name + ".json"), data)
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
