"""20階「世界の中枢」のデータ（白の眷属・NULL の投影体・落とし物・物語・素材・言葉）を書き出す
（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その19。第4章「忘却された神域」の終わり）。

  python3 tools/mapgen/build_floor20.py        # 先に floors/floor20.json を作る
  python3 tools/datagen/build_floor20_data.py

Phase 0-A 9章の20階（確定）：虚空に浮かぶリンク・コアの間。戦場は中央と四つの環の足場に分かれる（17章）。敵は白の眷属（波のように押し寄せる）。
ボスは NULL。物語は最終決戦とエンディング。17章の最終決戦（【提案】の進行。管理者が開戦を宣言してから）：
  0 出陣式（開戦の30分前から。大結晶前に集合。ガルドの号令とリンク・コアの声。各隊が転移する）
  1 四つの環（約20分。各環で NULL の投影体と戦う。25人時は、前半10分に断絶の環と忘却の環、後半10分に静寂の環と零化の環。本隊のダメージは
    すべて共有HPに加算される）
  2〜5 白の侵攻・問いかけ・最終断絶・結び（次の組。その19の2）
この組では、20階の戦場と、出陣式・四つの環を作る。

明かす順番（Phase 0-A 12章の情報公開の管理表）に合わせる：
  - 20日目に出してよい：NULL の目的（最終断絶。18日目から）・ガルドの20日目（防衛隊を率いる）・リリアの20日目（支援隊を率いる）
  - まだ出さない（エンディングの組）：マルグリット「……リリア？ おかえり」・リリアの「ただいま」・教会の鐘・エルネストの石板の最後の一行・
    ドランの金槌に三つ目の名前・ガルドが団員11人の名前を一人ずつ呼ぶ・リンク・コアの最後の台詞・ノアの「またね」。問いかけの段階の言葉
    （セレナの「消せません」ほか。その19の2）。ノアの正体（ずっと出さない）
  - NULL は です・ます で話し、「！」は使わない
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import flags, sub  # noqa: E402
import build_floor19_data as f19  # noqa: E402

FLOOR = 20
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "おかえり", "ただいま", "痛みを消せば、愛も消える", "見届けましょう",
            "あいつと打った日々", "三つ目の名前", "呼び声に、応えて", "役目は終わりました", "またね", "まだ、そこにいたのか",
            "この先は、まだ誰も知らない", "理解できません", "まもり　たかっ　た")
# 出陣式の場面の長さの上限（tick。FinaleService.OPENING_TICKS より少し短く）
OPENING_TICKS = 1400

MATERIALS = OrderedDict([
    ("unravelled_thread", ("ほどけた白糸", "common",
                           "白の眷属がほどけたあとに残る、細い白い糸。指に巻くと、かすかに冷たい。20階の装備の素材。")),
    ("zero_mask_shard", ("零の面のかけら", "common",
                         "零の眷属の白い面の、欠けたかけら。何も映さないのに、のぞきこむと少しだけ目が離せない。20階の装備の素材。")),
    ("white_shell_shard", ("白殻のかけら", "common",
                           "白の巨眷属の殻のかけら。軽いのに、ひとりの力では割れない。20階の装備の素材。")),
    ("core_mote", ("中枢の光粒", "uncommon",
                   "世界の中枢に漂う、温かい光の粒。リンク・コアからこぼれたものらしい。20階の装備の素材。")),
    ("projection_afterglow", ("投影の残光", "rare",
                              "NULL の投影体がほどけたあとに残る、白い光。手のひらの上で、ゆっくりと形を失っていく。20階の装備の素材。")),
])
PRICES = OrderedDict([
    ("amemaru:unravelled_thread", 130),
    ("amemaru:zero_mask_shard", 140),
    ("amemaru:white_shell_shard", 150),
    ("amemaru:core_mote", 420),
    ("amemaru:projection_afterglow", 2400),
])


def enemy(comment, name, level, desc, stats, exp, skills, behavior, loot, rare, model=None, pity=None, bestiary=True):
    d = f19.enemy(comment, name, level, desc, stats, exp, skills, behavior, loot, rare, model=model, pity=pity, bestiary=bestiary)
    d["floor"] = FLOOR
    return d


FRUITS = [{"item": "amemaru:crystal_fruit_white", "chance": 0.5}, {"item": "amemaru:crystal_fruit_gold", "chance": 0.3}]

ENEMIES = OrderedDict()
ENEMIES["white_kin"] = enemy(
    "白の眷属（20階の雑魚。Phase 0-A 9章の20階「白の眷属（波のように押し寄せる）」・3章の白の眷属「切れた糸から白い兵を作る」。"
    "enemy/finale/WhiteKin.java）。小さな NULL のような白い人型。白い指（grasp。前の扇。当たると fade_chance % で「薄れ」fade_seconds 秒）。"
    "ひとりの者を狙う：まわり alone_range ブロックに仲間のいない人を先にねらい、その人へは alone_power 倍。最終決戦の環の足場に、波で"
    "押し寄せる（tower/finale/FinaleService）。数値は【補完】",
    "白の眷属", 83,
    "目鼻のない白い面に、一本の線。手の先は、ほどけた白い糸。ひとりでいる者のもとへ、音もなく集まってくる。",
    st(5200, 450, 30, 0.3, 26, 16), 140,
    OrderedDict([
        ("grasp", {"power": 1.05, "windup": 0.7, "cooldown": 1.8, "range": 3.0, "angle": 90}),
    ]),
    OrderedDict([("alone_range", 6.0), ("alone_power", 1.3), ("fade_chance", 30.0), ("fade_seconds", 4.0)]),
    "white_kin", [{"item": "amemaru:core_mote", "chance": 4.0}])
ENEMIES["zero_kin"] = enemy(
    "零の眷属（20階の雑魚。enemy/finale/ZeroKin.java）。宙に浮かぶ白い面。相手から keep_distance ほど離れて浮く。零の輪（zero：狙った人の"
    "足もとに灰の輪〈range〉。windup 秒。輪の中に share_need 人以上いれば、みなで分けて受け、強化をひとつずつ失うだけ。ひとりで受けると、"
    "強化をすべて失い「届かぬ手」unreached 秒。溜めの間に break × 最大HP を削るか、よろめかせると止まる）。数値は【補完】",
    "零の眷属", 83,
    "体のない、白い面だけの眷属。面のまわりを白い糸が回る。見つめられると、身につけた力が少しずつ抜けていく。",
    st(4200, 380, 24, 0.3, 28, 18), 160,
    OrderedDict([
        ("zero", {"power": 1.1, "windup": 2.0, "cooldown": 9.0, "range": 2.8, "share_need": 2, "unreached": 5.0, "break": 0.35,
                  "cast_range": 16.0}),
    ]),
    OrderedDict([("keep_distance", 7.0), ("hover_height", 2.5)]),
    "zero_kin", [{"item": "amemaru:core_mote", "chance": 5.0}])
ENEMIES["white_colossus"] = enemy(
    "白の巨眷属（20階の雑魚の大きいもの。enemy/finale/WhiteColossus.java）。白の殻（受けるダメージ shell_taken 倍。break_seconds 秒の"
    "うちに break_hitters 人の別々の人に打たれると割れ、broken_seconds 秒はふつうに通る。ひとりで戦っているなら solo_hits 回で割れる）。"
    "白の突進（charge。長い線）・地鳴らし（slam。まわりの円）。数値は【補完】",
    "白の巨眷属", 84,
    "白い殻をまとった、大きな眷属。殻はひとりの力では割れない。三方から打たれると、はじめて白い糸の体が見える。",
    st(26000, 540, 50, 0.22, 30, 18), 520,
    OrderedDict([
        ("charge", {"power": 1.7, "windup": 1.4, "cooldown": 12.0, "range": 16.0, "min_range": 6.0, "speed": 0.9, "width": 2.2,
                    "recover": 1.2}),
        ("slam", {"power": 1.4, "windup": 1.2, "cooldown": 6.0, "range": 4.5, "angle": 360}),
    ]),
    OrderedDict([("shell_taken", 0.3), ("break_seconds", 5.0), ("break_hitters", 3), ("broken_seconds", 10.0), ("solo_hits", 12),
                 ("scale", 1.0)]),
    "white_colossus", [{"item": "amemaru:core_mote", "chance": 15.0}])

# ---------------------------------------------------------------- ボス：NULL の投影体（四つの環）


def scaled(skills, k=1.1):
    out = OrderedDict()
    for name, s in skills.items():
        s = OrderedDict(s)
        if "power" in s and s["power"] > 0:
            s["power"] = round(s["power"] * k, 2)
        out[name] = s
    return out


PROJECTION_NOTE = (
    "20階の最終決戦の段階1「四つの環」の、NULL の投影体（Phase 0-A 17章「各環でNULLの投影体と戦い、共有HPを削る。各環でNULLの力"
    "（断絶・忘却・静寂・零化）が一つずつ強く出る」。enemy/finale/NullProjection.java。19階の四門の番人〈GateKeeper〉と同じ四つの力の形）。"
    "最終決戦（tower/finale/FinaleService）が、区切りのはじめに環の足場のまん中へ出す。HPは共有HPのうち、その環が受けもつ分（stats.hp × "
    "人数の補正〈環で戦う隊の人数。floor20.json の finale〉）。削ったぶんは、そのまま共有HPから減る。HPが0になると膝をつかず、ほどけて消える"
    "（その環を越えた）。時間切れの投影体は、削られなかったぶんを持ったまま退く（落とし物はない）。環のギミックに要る数（結び杭・鳴らない鐘）"
    "は、環にいる人が多いほど増える（6人までは2・12人から3・18人で4）。技の威力は番人の1.1倍。ふつうの技：strike・slash・wave・volley。"
    "第2段階（HP 50%から）で gate（環のギミック）。")
PROJECTIONS = OrderedDict([
    ("sever", ("sever_projection", "NULLの投影体（断絶）",
               "断絶の環に現れる NULL の投影体。白い長衣の袖から、赤く切れた糸が垂れている。近くにいると、隣の人の気配が遠くなる。",
               "環の力：断ちの線・断ちの糸・断絶の環（結び杭）")),
    ("oblivion", ("oblivion_projection", "NULLの投影体（忘却）",
                  "忘却の環に現れる NULL の投影体。白い長衣のまわりに、白い霧がこもる。名前を呼ぼうとすると、喉の奥で言葉がほどける。",
                  "環の力：忘却の霧・名の消失・忘却の環（四色の印）")),
    ("silence", ("silence_projection", "NULLの投影体（静寂）",
                 "静寂の環に現れる NULL の投影体。白い長衣の背に、淡い青の光の輪。そばでは、自分の足音さえ聞こえない。",
                 "環の力：静寂の鐘・音のない刃・静寂の環（鳴らない鐘）")),
    ("null", ("zero_projection", "NULLの投影体（零化）",
              "零化の環に現れる NULL の投影体。白い長衣の胸に、黒い∅の紋。触れたものの力を、ゼロへ引き戻していく。",
              "環の力：零の場・零への秒読み・零化の環（力の台と守りの台）")),
])


def projection_rare():
    """投影体の落とし物：投影の残光はかならず1つ（削った人それぞれに）。20階のボスのレアは、20階の装備の組で足す【補完】"""
    return [{"item": "amemaru:projection_afterglow", "chance": 100, "count": 1, "pity": False},
            {"item": "amemaru:crystal_fruit_white", "chance": 22, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False}]


for gid, (eid, name, desc, own) in PROJECTIONS.items():
    skills = OrderedDict(f19.KEEPER_COMMON)
    skills.update(f19.KEEPER_OWN[gid])
    ENEMIES[eid] = enemy(PROJECTION_NOTE + own + "。数値は【補完】", name, 86, desc,
                         st(90000, 470, 46, 0.16, 56, 40), 8000, scaled(skills), OrderedDict([("hp_bars", 3)]),
                         "null_projection", projection_rare(), pity=True)

LOOT = {
    "white_kin": [pool("amemaru:unravelled_thread", 0.6, 1, 2), pool("amemaru:core_mote", 0.08)],
    "zero_kin": [pool("amemaru:zero_mask_shard", 0.55, 1, 2), pool("amemaru:core_mote", 0.1)],
    "white_colossus": [pool("amemaru:white_shell_shard", 0.75, 1, 2), pool("amemaru:unravelled_thread", 0.5, 1, 2),
                       pool("amemaru:core_mote", 0.25)],
    "null_projection": [pool("amemaru:core_mote", None, 2, 4), pool("amemaru:unravelled_thread", None, 2, 4),
                        pool("amemaru:zero_mask_shard", None, 1, 3), pool("amemaru:white_shell_shard", None, 1, 3),
                        pool("amemaru:clear_echo", 0.6), pool("amemaru:knot_cord", 0.6, 1, 2)],
}

# ---------------------------------------------------------------- 物語


def core_line(text, ticks, wait=True):
    d = sub(text, ticks, wait)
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


ASSEMBLY_GARD = [
    ("ガルド「――時間だ」", 80),
    ("ガルド「本隊は、中枢へ。四つの環を越えて、奥へ進め」", 120),
    ("ガルド「防衛隊は、俺とここに残る。大結晶には、指一本触れさせん」", 130),
    ("ガルド「支援隊は、リリアに続け。工房、教会、料理屋。前に立つ者を、後ろから支えろ」", 150),
    ("ガルド「……昨日の命令を、覚えているな」", 100),
    ("ガルド「生きて戻れ。そして、戻ったら、互いの名前を呼べ」", 130),
    ("ガルド「――出陣だ！」", 80),
]
ASSEMBLY_CORE = [
    ("……みなさんの声が、ここまで、届いています。", 120),
    ("……道を、開きます。わたしのところまで、来てください。", 130),
]


def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて20階に入ったとき（本人だけ）。世界の中枢・リンク・コアの間（Phase 0-A 9章の20階・6章のリンク・コアのデザイン）。"
                     "台詞は【補完】"),
        ("title", "世界の中枢"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.resonate"), ("volume", 1.0), ("pitch", 0.5)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第4章　忘却された神域"), ("subtitle", "20階　世界の中枢"), ("ticks", 110)]),
            sub("足もとは、白い石の足場。その向こうは、果てのない白い虚空。", 130),
            sub("空の高みに、大きな光の球が浮かんでいる。そのまわりを、十二の細い環が回る。", 140),
            sub("……リンク・コア。世界の心臓。その光は、ところどころ白く塗りつぶされていた。", 140, False),
        ]),
    ])
    zones = [
        ("core_hall", "コアの間", "コアの間（まん中の円い足場。本人だけ。一人一度）。12の環の灯台【補完】",
         ["円い足場のまん中に、黒い∅の紋。……NULLの印だ。",
          "足場のふちに、十二の灯台が並ぶ。灯っているのは、ひとつだけ。",
          "……コネリアの方角の灯台だ。"]),
        ("ring_sever", "断絶の環", "断絶の環の足場（本人だけ。一人一度）【補完】",
         ["赤い糸くずの舞う、環の足場。四本の杭に、切れた糸が絡みついている。",
          "……ここでは、つながりが細く、切れやすい。"]),
        ("ring_oblivion", "忘却の環", "忘却の環の足場（本人だけ。一人一度）【補完】",
         ["白い霧のこもる、環の足場。床に、四つの色の印。",
          "……ここにいると、何かを忘れそうになる。"]),
        ("ring_silence", "静寂の環", "静寂の環の足場（本人だけ。一人一度）【補完】",
         ["音のない、環の足場。柱の上の鐘は、揺れても鳴らない。",
          "……自分の足音さえ、聞こえない。"]),
        ("ring_null", "零化の環", "零化の環の足場（本人だけ。一人一度）【補完】",
         ["灰色の、環の足場。赤い台と青い台が、向かい合っている。",
          "……ここでは、積み上げたものが、ゼロへ引き戻される。"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/nexus_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    steps = [
        OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
        OrderedDict([("type", "amemaru:actor"), ("id", "gard"), ("npc", "amemaru:gard"),
                     ("pos", OrderedDict([("anchor", "crystal"), ("offset", [-10.0, 1.0, 0.0])])), ("yaw", 90.0),
                     ("expression", "stern")]),
        OrderedDict([("type", "amemaru:camera"), ("look_at", OrderedDict([("anchor", "crystal"), ("offset", [-10.0, 2.6, 0.0])])),
                     ("ticks", 30), ("wait", False)]),
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.bell.use"), ("volume", 0.9), ("pitch", 0.6)]),
        sub("大結晶の前に、冒険者たちが集まっている。だれも、何も言わない。", 110),
    ] + [sub(t, n) for t, n in ASSEMBLY_GARD] + [
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 1.0), ("pitch", 0.8)]),
        OrderedDict([("type", "amemaru:particles"), ("particle", "minecraft:end_rod"),
                     ("pos", OrderedDict([("anchor", "crystal"), ("offset", [0, 10, 0])])), ("count", 80), ("spread", 5.0)]),
        OrderedDict([("type", "amemaru:camera"), ("look_at", OrderedDict([("anchor", "crystal"), ("offset", [0.0, 12.0, 0.0])])),
                     ("ticks", 40), ("wait", False)]),
        sub("大結晶が、ひときわ強く光った。光の奥から、声が聞こえる。", 110),
    ] + [core_line(t, n) for t, n in ASSEMBLY_CORE] + [
        OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "white"), ("ticks", 30)]),
        OrderedDict([("type", "amemaru:fade"), ("from", "white"), ("to", "none"), ("ticks", 30)]),
        sub("大結晶から、光の柱が立ちのぼった。本隊の足もとに、転移の光が灯る。", 100, False),
        OrderedDict([("type", "amemaru:actor_remove"), ("id", "gard")]),
        OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        flags("amemaru:story/finale_assembly_seen"),
    ]
    out["assembly"] = OrderedDict([
        ("_comment", "最終決戦の段階0「出陣式」（Phase 0-A 17章「大結晶前に集合。ガルドの号令とリンク・コアの声。各隊が転移する」）。"
                     "管理者の finale start（予告の時間が来たときも）で、入っている人の画面で流す（tower/finale/FinaleService）。場面が終わると、"
                     "本隊が20階の環の足場へ転移する。ガルドは役者で、大結晶の西に立って広場を向く（前夜祭の演説と同じ所）。ガルドの20日目"
                     "（防衛隊を率いる）・リリアの20日目（支援隊を率いる）は20日目なので出してよい。リンク・コアの声は字幕の style core"
                     "（20日目は完全な文。0-A 6章の声の変化）。エンディングの台詞は使わない。台詞は【補完】"),
        ("title", "出陣式"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])
    return out


def scene_ticks(ev):
    total = 0
    for s in ev["steps"]:
        if s.get("wait", True) and "ticks" in s and s["type"] in ("amemaru:subtitle", "amemaru:fade", "amemaru:wait", "amemaru:title"):
            total += s["ticks"]
    return total


# ---------------------------------------------------------------- 言葉

NULL_LINES = OrderedDict([
    ("sever", OrderedDict([
        ("start", "……つながりは、ここで切れます。痛みと、一緒に"),
        ("phase", "切っても、切っても、また結ぶのですね。……なぜですか"),
        ("unravel", "……この環は、ほどけました。けれど、糸はまた切れます"),
        ("withdraw", "時間です。この環は、閉じます"),
    ])),
    ("oblivion", OrderedDict([
        ("start", "忘れてしまえば、もう痛くありません。思い出す必要は、ないのです"),
        ("phase", "名前を呼び合うたびに、失う痛みも増えるのですよ"),
        ("unravel", "……忘れないのですね。それほどまでに"),
        ("withdraw", "時間です。忘れたものは、そのままです"),
    ])),
    ("silence", OrderedDict([
        ("start", "声は、要りません。静かであれば、だれも傷つきません"),
        ("phase", "……それでも、声をかけ合うのですか"),
        ("unravel", "……静けさの中で、なお響くものがあるのですね"),
        ("withdraw", "時間です。ここは、静かなままです"),
    ])),
    ("null", OrderedDict([
        ("start", "すべてを、ゼロに戻しましょう。はじめから、なにもなかったように"),
        ("phase", "積み上げたものほど、崩れるときに痛むのです"),
        ("unravel", "……ゼロには、戻らないのですね"),
        ("withdraw", "時間です。ここは、ゼロのままです"),
    ])),
])

PROJ_TIPS = OrderedDict([
    ("tip.cutline", "断ちの線：投影体から一番遠い人へ、長い線。線の上の人は「断線」になる"),
    ("tip.tether", "断ちの糸：ふたりが糸で結ばれる。終わるまで、相手のそば（8ブロックのうち）にいよう"),
    ("tip.gate_sever", "断絶の環：環の結び杭が光る。人が多いほど多くの杭（6人までは2本・12人から3本・18人で4本）のそばに、だれかが立とう"),
    ("tip.fog", "忘却の霧：円の中の人は、スキルの枠がひとつ使えなくなる（忘却）。清めか結び直しでほどける"),
    ("tip.erase", "名の消失：名前を奪われ、足が止まる。仲間がそばでしゃがむと、ほどける"),
    ("tip.gate_oblivion", "忘却の環：床の四色の印のうち、ひとつが3秒だけ光る。覚えて、その印の上へ"),
    ("tip.bell", "静寂の鐘：円の中の人は「静寂」（予兆の印と仲間の欄も消える）。静寂払い・清め・結び直しでほどける"),
    ("tip.mute", "音のない刃：音も床の印もない。投影体が手を高く掲げたら、まわりから離れよう"),
    ("tip.gate_silence", "静寂の環：投影体が祈る。環の鳴らない鐘を鳴らすか（人が多いほど多く）、祈りの構えを崩そう"),
    ("tip.zero", "零の場：投影体の足もとの円の中の人は、強化がすべて消え、回復が届かなくなる"),
    ("tip.countdown", "零への秒読み：印の人は、0になる前に仲間から離れよう（まわりの人の強化も消える）"),
    ("tip.gate_null", "零化の環：力の台（赤）と守りの台（青）が光る。多くの人が乗った台で、しばらくの戦い方が変わる。だれも乗らないと、みなの強化が消える"),
    ("broken", "構えを崩した！ 投影体がゆらいだ（%s秒の攻めどき）"),
    ("volley", "環の波動！ 足もとの円から出よう"),
    ("tether", "断ちの糸で結ばれた……相手のそば（%sブロックのうち）にいよう"),
    ("tether_snap", "断ちの糸が切れた……「孤立」"),
    ("tether_held", "断ちの糸を、ほどいた"),
    ("erased", "名前を奪われた……仲間にしゃがんでもらおう"),
    ("freed", "%sが、名前を呼び戻してくれた"),
    ("countdown", "零への秒読み（%s秒）！ 仲間から離れよう"),
    ("gate.sever", "断絶の環！ 結び杭に、%s本以上"),
    ("gate.oblivion", "忘却の環！ 光っているのは「%s」の印。覚えて、その上へ"),
    ("gate.silence", "静寂の環！ 鳴らない鐘を%sつ鳴らすか、祈りを崩せ"),
    ("gate.null", "零化の環！ 力の台か、守りの台に乗れ"),
    ("sigil.red", "赤"),
    ("sigil.blue", "青"),
    ("sigil.yellow", "黄"),
    ("sigil.lime", "緑"),
    ("gate_stopped", "環のギミックを止めた！"),
    ("gate_failed.sever", "全断絶……環の上のすべての糸が切れた"),
    ("gate_failed.oblivion", "忘却の光……"),
    ("gate_failed.silence", "完全な静寂……"),
    ("gate_failed.null", "零化……すべての力が、ゼロに戻った"),
    ("bell_rung", "%sが鳴らない鐘を鳴らした（%s/%s）"),
    ("choice_power", "力の台に決まった（%s秒）：投影体が受けるダメージが増える。みなが受けるダメージも増える"),
    ("choice_guard", "守りの台に決まった（%s秒）：みなが受けるダメージが減る。投影体が受けるダメージも減る"),
])
PROJ_CAST_COMMON = OrderedDict([
    ("strike", "白の掌（前の扇）"),
    ("slash", "白の一閃（長い線の外へ。構えは崩せる）"),
    ("wave", "環の波（輪の内がわか、外へ）"),
    ("volley", "環の波動（全員の足もと）"),
])
PROJ_CAST_OWN = {
    "sever": [("special", "断ちの線（一番遠い人へ）"), ("bind", "断ちの糸（結ばれた相手のそばにいろ）"), ("gate", "断絶の環（結び杭に立て）")],
    "oblivion": [("special", "忘却の霧（円の外へ）"), ("bind", "名の消失（仲間がしゃがんでほどく）"), ("gate", "忘却の環（光った印を覚えろ）")],
    "silence": [("special", "静寂の鐘（円の外へ）"), ("bind", "音のない刃（手が掲げられたら離れろ）"), ("gate", "静寂の環（鳴らない鐘を鳴らせ）")],
    "null": [("special", "零の場（足もとの円から離れろ）"), ("bind", "零への秒読み（印の人は仲間から離れろ）"), ("gate", "零化の環（力か守りか、台を選べ）")],
}
PROJ_STATUS = {
    "sever": ("断絶の環の NULL の投影体。削ったぶんは共有HPから減る（HPが半分を切ると、環のギミック）",
              "断絶の環 ― 光った結び杭に立て（あと %1$s 秒）"),
    "oblivion": ("忘却の環の NULL の投影体。削ったぶんは共有HPから減る（HPが半分を切ると、環のギミック）",
                 "忘却の環 ― 光った印を覚えて、その上へ（あと %1$s 秒）"),
    "silence": ("静寂の環の NULL の投影体。削ったぶんは共有HPから減る（HPが半分を切ると、環のギミック）",
                "静寂の環 ― 鳴らない鐘を鳴らすか、祈りを崩せ（あと %1$s 秒）"),
    "null": ("零化の環の NULL の投影体。削ったぶんは共有HPから減る（HPが半分を切ると、環のギミック）",
             "零化の環 ― 力の台か守りの台に乗れ（多い方に決まる。あと %1$s 秒）"),
}

FINALE_LANG = OrderedDict([
    ("finale.amemaru.stage.idle", "まだ始まっていない"),
    ("finale.amemaru.stage.assembly", "段階0　出陣式"),
    ("finale.amemaru.stage.rings", "段階1　四つの環"),
    ("finale.amemaru.stage.invasion", "段階2　白の侵攻"),
    ("finale.amemaru.stage.question", "段階3　問いかけ"),
    ("finale.amemaru.stage.severance", "段階4　最終断絶"),
    ("finale.amemaru.stage.musubi", "段階5　結び"),
    ("finale.amemaru.stage.ended", "終わった"),
    ("finale.amemaru.prepare", "最終決戦まで、あと%s分。大結晶の前に集まってください"),
    ("finale.amemaru.assembly", "出陣式 ― 大結晶の前で、ガルドの号令"),
    ("finale.amemaru.rings_begin.1", "段階1「四つの環」― 四つの環を、順に越えよ（ひとつ%s分）"),
    ("finale.amemaru.rings_begin.2", "段階1「四つの環」― 前半は断絶の環と忘却の環（%s分）"),
    ("finale.amemaru.rings_begin.4", "段階1「四つの環」― 四つの環を、同時に越えよ（%s分）"),
    ("finale.amemaru.step", "次の環へ ― %s"),
    ("finale.amemaru.step_done", "この区切りの環を、すべて越えた！ %s秒後に、次の環へ"),
    ("finale.amemaru.step_done_last", "四つの環を、すべて越えた！ %s秒後に、コアの間へ"),
    ("finale.amemaru.step_timeout", "時間だ。越えられなかった環の投影体は、光の中へ退いた"),
    ("finale.amemaru.rings_done", "四つの環が終わった（越えた環 %s/4・NULL の残り %s%%）。本隊は、コアの間へ"),
    ("finale.amemaru.ring_cleared", "%sの投影体が、ほどけた（共有HP −%s%%）"),
    ("finale.amemaru.your_ring", "あなたの環：%s"),
    ("finale.amemaru.wave", "白の眷属の波（%s体）！"),
    ("finale.amemaru.joined", "最終決戦の本隊に加わった。塔の門から20階へ。降り口から光の橋を渡り、自分の環へ"),
    ("hud.amemaru.finale.title", "最終決戦"),
    ("hud.amemaru.finale.opening", "出陣式 ― まもなく転移"),
    ("hud.amemaru.finale.assembly", "決戦まで %s"),
    ("hud.amemaru.finale.step", "%s（%s/%s）"),
    ("hud.amemaru.finale.pause", "次の環まで %s秒"),
    ("hud.amemaru.finale.left", "残り %s"),
    ("hud.amemaru.finale.pool", "NULL　%s%%"),
    ("hud.amemaru.finale.people", "%s人"),
    ("hud.amemaru.finale.cleared", "越えた"),
    ("hud.amemaru.finale.withdrawn", "閉じた"),
    ("hud.amemaru.finale.waiting", "まだ"),
    ("commands.amemaru.finale.done", "決戦：%s（いま：%s）"),
    ("commands.amemaru.finale.failed", "決戦：%s はできません（いま：%s）"),
    ("commands.amemaru.finale.wave", "%sに白の眷属を%s体出した"),
    ("commands.amemaru.finale.team", "隊%sに%s人を入れた"),
    ("commands.amemaru.finale.send", "%s人を、それぞれの環へ送った"),
    ("commands.amemaru.finale.status.stage", "段階：%s・隊の数 %s・区切り %s/%s"),
    ("commands.amemaru.finale.status.time", "残り %s秒・NULL の共有HP %s%%（全体 %s）"),
    ("commands.amemaru.finale.status.ring", "・%s：%s（削った %s / 受けもち %s・波 %s）"),
    ("commands.amemaru.finale.status.team", "・隊%s（%s人）：%s"),
    ("message.amemaru.zero_kin.alone", "ひとりで零の輪を受けた……強化が消え、回復が届かない"),
    ("message.amemaru.white_colossus.shell", "白の殻：%s人で打てば割れる"),
    ("message.amemaru.white_colossus.broken", "白の殻が割れた！ しばらく、ふつうに通る"),
])


def lang_entries():
    """LANG_AFTER（目じるしのキーのあとに足す言葉）"""
    after = OrderedDict()
    ents = OrderedDict()
    for eid, data in ENEMIES.items():
        ents["entity.amemaru." + eid] = data["name"]
    after["entity.amemaru.null_keeper"] = ents
    eggs = OrderedDict()
    for eid, data in ENEMIES.items():
        eggs["item.amemaru.%s_spawn_egg" % eid] = data["name"] + "のスポーンエッグ"
    after["item.amemaru.null_keeper_spawn_egg"] = eggs
    mats = OrderedDict()
    for mid, (name, _r, desc) in MATERIALS.items():
        mats["item.amemaru." + mid] = name
        mats["item.amemaru." + mid + ".desc"] = desc
    after["item.amemaru.gate_fragment.desc"] = mats
    boss = OrderedDict()
    for k, v in PROJ_TIPS.items():
        boss["boss.amemaru.null_projection." + k] = v
    after["boss.amemaru.gate_keeper.choice_guard"] = boss
    # 環の足場に入ったときの題（ボスの登場の帯。19階の「四門の環」のあと）
    after["boss.amemaru.intro.gate_core"] = OrderedDict([("boss.amemaru.intro.finale", "第20階層「世界の中枢」　四つの環")])
    casts = OrderedDict()
    statuses = OrderedDict()
    for gid, (eid, _n, _d, _o) in PROJECTIONS.items():
        for k, v in PROJ_CAST_COMMON.items():
            casts["cast.amemaru.%s.%s" % (eid, k)] = v
        for k, v in PROJ_CAST_OWN[gid]:
            casts["cast.amemaru.%s.%s" % (eid, k)] = v
        watch, gate = PROJ_STATUS[gid]
        statuses["status.amemaru.%s.watch" % eid] = watch
        statuses["status.amemaru.%s.gate_%s" % (eid, gid)] = gate
        statuses["status.amemaru.%s.open_stagger" % eid] = "投影体がゆらいだ！ 攻めどき（あと %1$s 秒）"
        statuses["status.amemaru.%s.fallen" % eid] = "ほどけていく……"
    after["cast.amemaru.null_keeper.gate"] = casts
    after["status.amemaru.null_keeper.gate_null"] = statuses
    lines = OrderedDict()
    for gid, d in NULL_LINES.items():
        for k, v in d.items():
            lines["finale.amemaru.null.%s.%s" % (gid, k)] = v
    fin = OrderedDict(FINALE_LANG)
    fin.update(lines)
    after["festival.amemaru.role.support"] = fin
    return after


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
    walk(story())
    walk(lang_entries())
    for data in ENEMIES.values():
        texts.append(data["name"])
        texts.append(data["description"])
    for t in texts:
        if t.startswith("amemaru:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))
    for gid, d in NULL_LINES.items():
        for v in d.values():
            if "！" in v or "!" in v:
                raise SystemExit("NULL の言葉に「！」があります：" + v)
    for ev in story().values():
        for step in ev["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています（%d）：%s" % (len(step["text"]), step["text"]))
    t = scene_ticks(story()["assembly"])
    if t > OPENING_TICKS - 40:
        raise SystemExit("出陣式の場面が長すぎます（%d tick。%d まで）" % (t, OPENING_TICKS - 40))


def merge_lang():
    after = lang_entries()
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in after.items():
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
    for egg in ENEMIES:
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    for mid in MATERIALS:
        write(os.path.join(ASSETS, "models/item", mid + ".json"), {"parent": "minecraft:item/generated",
                                                                  "textures": {"layer0": "amemaru:item/" + mid}})


def arrival_chest():
    """降り口の宝箱（決戦の前の支度。回復薬と魔力の水・20階の素材。ときどき中枢の光粒と結晶果）"""
    e = f19.e
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:healing_potion_medium", 20, 1, 2), e("amemaru:mana_water_medium", 18, 1, 2),
                         e("amemaru:unravelled_thread", 14, 1, 3), e("amemaru:zero_mask_shard", 10, 1, 2),
                         e("amemaru:white_shell_shard", 10, 1, 2), e("amemaru:herb_tea", 8, 1, 2), e("minecraft:bread", 6, 1, 3)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:core_mote"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.25}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_azure", "weight": 2},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_gold", "weight": 2}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.18}]},
        ],
    }


def main():
    check_words()
    write(os.path.join(DATA, "loot_tables/chests/floor20_arrival.json"), arrival_chest())
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor20", name + ".json"), data)
    merge_item_types()
    merge_prices()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "items", len(MATERIALS), "assembly ticks", scene_ticks(story()["assembly"]))


if __name__ == "__main__":
    main()
