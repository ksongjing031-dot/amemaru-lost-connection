"""最終決戦の段階2「白の侵攻」とコネリアの防衛・支援のデータ（NULL・白の軍勢・「大結晶の防衛」・場面・言葉）を書き出す
（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その19の2）。

  python3 tools/mapgen/build_floor20.py        # 先に floors/floor20.json（invasion_seconds・invasion_floor・supply_boxes）
  python3 tools/datagen/build_floor20_data.py  # その19 のデータ
  python3 tools/datagen/build_finale2_data.py

Phase 0-A 17章（【提案】の進行）：
  2 白の侵攻（約10分）：NULLが「零化の波」で大結晶とサーバーのコネクション量を削りにくる。防衛隊と祈りの支援隊が守り、本隊は「全断絶」
    （15階と同じく、近くの誰とでも結び直す）を耐える
  役割：防衛隊（コネリア。NULLが大結晶へ送り込む白の軍勢を防ぐ波状の防衛戦。大結晶が壊れると本隊の加護が弱まる）・支援隊（コネリアの
    工房・教会・料理屋。料理や回復薬を作って「補給結晶」で前線の補給箱へ送る。装備の修理と強化。教会で結界を支える祈り）
  1 四つの環のあいだ、コネリアでは白の軍勢の第1波
明かす順番（0-A 12章）：
  - 20日目に出してよい：ガルドの20日目（防衛隊を率いる）・リリアの20日目（支援隊を率いる）・セレナの20日目（結界を支える祈りを指揮）・
    ドランの20日目（支援隊の修理を指揮）・NULL の目的（最終断絶。18日目から）
  - まだ出さない：問いかけの言葉（「傷つくと知っていながら…」）と NULL との対話（セレナの「消せません」ほか）・決戦の加護（段階3で決まる）・
    エンディングの台詞。ノアの正体（ずっと出さない）
  - NULL は です・ます で話し、「！」は使わない
"""
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, st, write  # noqa: E402
import build_floor19_data as f19  # noqa: E402
import build_floor20_data as f20  # noqa: E402
from build_floor6_data import flags, sub  # noqa: E402

NG_WORDS = f20.NG_WORDS + ("傷つくと知っていながら", "消せません", "決戦の加護", "またね", "守りたかった", "まもり")


def enemy(comment, name, level, desc, stats, exp, skills, behavior, floor):
    d = f19.enemy(comment, name, level, desc, stats, exp, skills, behavior, None, [])
    d["floor"] = floor
    return d


ENEMIES = OrderedDict()
ENEMIES["null_body"] = enemy(
    "NULL（20階の最終決戦の段階2「白の侵攻」から。Phase 0-A 17章・5章。enemy/finale/NullBody.java）。コアの間の∅の紋の上に浮かび、"
    "歩かない。HPは決戦の共有HP（tower/finale/FinaleService。四つの環で削った残り。stats.hp は人数補正の土台で、決戦が共有HPに合わせる）。"
    "段階2では共有HPの invasion_floor より下には削れない。白い指（finger。前の扇）・断ちの白線（line：いちばん遠い人へ長い線。width）・"
    "零の輪（rings：何人かの足もとに灰の輪。share_need 人以上で分けて受ける。ひとりなら強化をすべて失い「届かぬ手」unreached 秒。"
    "max まで）・全断絶（all_sever：コアの間の人みなのつながりが seconds 秒切れる。近くのだれとでも、しゃがんで結び直す〈15階と同じ〉と、"
    "2人組の絆）・零化の波（zero_wave：コアの間に白い波。強化をひとつ消して打つ。だれかとつながっている人〈絆か、link_range ブロックに"
    "切られていない仲間〉は linked 倍。波は大結晶へ届き、大結晶と決戦のコネクション量を削る〈教会の祈りが防ぐ〉）・零化の障壁（barrier："
    "seconds 秒、何も通らない。決戦の加護で短くなる〈段階3から。その19の2の2〉）。first は出てから最初に使うまでの秒。"
    "12月9日のご要望「NULLの攻撃のレパートリーが少ない・避けやすい（後半の攻撃を）・地味」【補完】：技の段（共有HPが late_ratio を"
    "切ると後半、30%を切ると終盤〈段階4も〉）。前半から：糸の雨（thread_rain：volleys 度に分けて〈gap 秒ごと〉、みなの足もとへ上から"
    "糸が降る〈半径 range・max 人まで〉）・ほどけの環（unravel：内の円〈半径 range〉のあと、second 秒で外の輪〈コアの間のふちまで〉。"
    "後半は順が入れ替わることがある）。後半から：断ちの十字（sever_cross：コアの間を横切る十字〈幅 width・長さは真ん中から range まで〉の"
    "あと、second 秒で斜めの十字）・追う白線（line_chain：いちばん遠い人を count 度追う〈2度目から next 秒〉）・白い指の返し"
    "（finger の back_angle 度・back_windup 秒）。終盤から：ひとりの印（lone_mark：4人に1人〈max 人まで〉に印。windup 秒のあと、"
    "まわり range の仲間を打って強化をひとつ食う。印のついた人は self 倍）・零の格子（zero_grid：一辺 range の市松の升目。片方の升の"
    "あと、second 秒でもう一方）・三条の白線（line の左右に side_angle 度でもう2本）。技と技の間は pattern_gap・pattern_gap_late・"
    "pattern_gap_end 秒。"
    "12月10日のご指示「アクセサリー、防具をしっかりと積んだ時に敵の攻撃がほとんど効かない。NULLやボスには防御貫通の攻撃などをつけて"
    "しっかりとHPが削れるようにする」「NULLは今までとは違うハラハラするような戦いにする」【補完】：技は受ける人の防御の pierce を"
    "通り抜け、技の倍率 1 あたり最大HPの hp_floor は必ず削る（floor_fade 0：レベルの差で弱まらない。ほかのボスは pierce 0.25・"
    "hp_floor 0.05）。NULL の技に当たるたびに「零化」が重なり（5まで。15秒で消える）、重なるほど NULL から受けるダメージ +6%・受ける"
    "回復 −8%。後半から、零の刻（zero_hour：windup 秒を数え、金の結び目〈半径 range〉が人数＋1〈3〜max〉結ばれ、ひとつずつほどける。"
    "数え終えたとき結び目の外の人は最大HPの hit を受け、零化が stacks 重なる。中の人は零化がほどける。first は後半になってから最初に"
    "使うまでの秒）。数値は【補完】",
    "NULL", 88,
    "白い長衣の人型。目鼻のない白い面に、細い一本の線。背に、壊れたリンク・コアの環の欠片が光輪のように浮かび、袖とすその先は、"
    "切れた糸になってほどけている。",
    st(100000, 520, 50, 0.1, 64, 48), 0,
    OrderedDict([
        ("finger", {"power": 1.3, "windup": 1.0, "cooldown": 3.0, "range": 7.0, "angle": 70, "back_angle": 110, "back_windup": 0.6}),
        ("line", {"power": 1.8, "windup": 1.6, "cooldown": 11.0, "range": 26.0, "width": 2.5, "first": 6.0, "side_angle": 25}),
        ("rings", {"power": 1.4, "windup": 2.0, "cooldown": 14.0, "range": 2.8, "share_need": 2, "unreached": 5.0, "max": 6,
                   "first": 10.0}),
        ("all_sever", {"power": 0.0, "windup": 3.0, "cooldown": 55.0, "range": 0.0, "seconds": 20.0, "first": 25.0}),
        ("zero_wave", {"power": 1.2, "windup": 4.0, "cooldown": 45.0, "range": 0.0, "linked": 0.5, "link_range": 4.0, "first": 15.0}),
        ("barrier", {"power": 0.0, "windup": 0.0, "cooldown": 50.0, "range": 0.0, "seconds": 10.0, "first": 35.0}),
        # 12月9日：増やした技【補完】
        ("thread_rain", {"power": 0.9, "windup": 1.1, "cooldown": 16.0, "range": 2.2, "volleys": 3, "gap": 0.7, "max": 10, "first": 8.0}),
        ("unravel", {"power": 1.4, "windup": 2.0, "cooldown": 18.0, "range": 8.0, "second": 1.5, "first": 12.0}),
        ("sever_cross", {"power": 1.6, "windup": 1.6, "cooldown": 20.0, "range": 40.0, "width": 3.0, "second": 1.1}),
        ("line_chain", {"power": 1.4, "windup": 1.2, "cooldown": 17.0, "range": 30.0, "width": 2.5, "count": 3, "next": 0.8}),
        ("lone_mark", {"power": 1.6, "windup": 4.0, "cooldown": 24.0, "range": 5.0, "self": 0.4, "max": 4}),
        ("zero_grid", {"power": 1.8, "windup": 2.4, "cooldown": 30.0, "range": 6.0, "second": 1.4}),
        # 12月10日：零の刻【補完】
        ("zero_hour", {"power": 0.0, "windup": 9.0, "cooldown": 42.0, "range": 3.5, "hit": 0.6, "stacks": 3, "max": 7, "first": 8.0}),
    ]),
    OrderedDict([("hp_bars", 5), ("late_ratio", 0.5), ("pattern_gap", 1.5), ("pattern_gap_late", 1.0), ("pattern_gap_end", 0.6),
                 ("pierce", 0.5), ("hp_floor", 0.07), ("floor_fade", 0)]), 20)
ENEMIES["white_raider"] = enemy(
    "白の軍勢の兵（20日目の最終決戦の「大結晶の防衛」の敵。Phase 0-A 17章の防衛隊「NULLが大結晶へ送り込む白の軍勢を防ぐ波状の防衛戦」。"
    "enemy/raid/WhiteRaider.java。19階の白の軍勢〈white_host〉の形を借りる）。街の襲撃の白抜けの兵と同じ動き：結界の柱か大結晶へ歩き、"
    "着いたら叩く（pillar_wear・crystal_wear は1秒あたりの削り。襲撃の強さの倍率もかかる）。近くの人（aggro_range）には前を突く（slash）。"
    "数値は【補完】",
    "白の軍勢の兵", 82,
    "白い多面体の兵。NULL が、切れた糸から形を与えた。顔はなく、ただ大結晶の光の方へ歩いてくる。",
    st(3000, 300, 28, 0.27, 40, 10), 90,
    OrderedDict([("slash", {"power": 1.0, "windup": 0.8, "cooldown": 2.4, "range": 3.0, "angle": 100})]),
    OrderedDict([("pillar_wear", 1.4), ("crystal_wear", 2.2)]), 0)
ENEMIES["white_standard"] = enemy(
    "白の軍勢の大旗手（「大結晶の防衛」の頭。enemy/raid/WhiteStandard.java。19階の白の軍勢の旗手の形〈白い旗〉）。白い角笛の旗手と同じ動き："
    "horn_interval 秒ごとに旗を掲げ（horn_windup。崩せる構え：最大HPの horn_break を削るとよろめく〈stagger_seconds 秒、受けるダメージ "
    "stagger_taken 倍〉）、horn_range のうちの白の軍勢を horn_seconds 秒奮い立たせ（攻撃 horn_power 倍）、horn_call 体を呼ぶ。倒すと外の"
    "軍勢が散り、大結晶の光が少し戻る。数値は【補完】",
    "白の軍勢の大旗手", 84,
    "白い大旗を掲げる、背の高い白の兵。旗が振られるたび、白の軍勢の足並みがそろう。",
    st(30000, 360, 40, 0.2, 40, 10), 600,
    OrderedDict([("sweep", {"power": 1.1, "windup": 1.0, "cooldown": 3.0, "range": 3.4, "angle": 120})]),
    OrderedDict([("scale", 1.6), ("pillar_wear", 4.0), ("crystal_wear", 8.0), ("horn_interval", 25.0), ("horn_windup", 2.5),
                 ("horn_break", 0.04), ("horn_range", 20.0), ("horn_power", 1.3), ("horn_seconds", 20.0), ("horn_call", 3),
                 ("stagger_seconds", 4.0), ("stagger_taken", 1.5)]), 0)

# ---------------------------------------------------------------- コネリアの「大結晶の防衛」（events/finale_defense.json）

WR = "amemaru:white_raider"


def wave(at, raiders, archers, gnawers, dark=0, snuffers=0, leader=None):
    w = OrderedDict([("at", at)])
    if dark:
        w["dark_lamps"] = dark
    if snuffers:
        w["snuffers"] = snuffers
    if leader:
        w["leader"] = leader
    out = [OrderedDict([("enemy", WR), ("count", raiders)])]
    if archers:
        out.append(OrderedDict([("enemy", "amemaru:mist_archer"), ("count", archers)]))
    if gnawers:
        out.append(OrderedDict([("enemy", "amemaru:pillar_gnawer"), ("count", gnawers)]))
    w["outside"] = out
    return w


def line(npc, text):
    return OrderedDict([("npc", "amemaru:" + npc), ("text", text)])


def defense():
    d = OrderedDict()
    d["_comment"] = (
        "最終決戦の「大結晶の防衛」（20日目。Phase 0-A 17章の防衛隊「NULLが大結晶へ送り込む白の軍勢を防ぐ波状の防衛戦。大結晶が壊れると"
        "本隊の加護が弱まる」・進行の表「1 四つの環：コネリアでは白の軍勢の第1波」「2 白の侵攻：NULLが『零化の波』で大結晶とサーバーの"
        "コネクション量を削りにくる。防衛隊と祈りの支援隊が守る」）。街の襲撃の仕組み（raid/TownRaidEvent）をそのまま使い、最終決戦"
        "（tower/finale/FinaleService）が四つの環の始まりに始め、問いかけの始まりに終える（守りきった）。waves は段階1の第1波（四つの環の"
        "あいだ）。finale.invasion は段階2の白の侵攻の波（interval_seconds 秒ごとに、順にくり返す）。finale.zero_wave は零化の波が大結晶と"
        "決戦のコネクション量を削る量。finale.prayer は教会の祈り（礼拝堂の身廊と内陣でしゃがむ。full 人で満ち、零化の波を guard だけ防ぎ、"
        "ひとりにつき毎秒 restore_per_second 大結晶が戻る。座標は中央広場の真ん中から。y は足もと）。finale.supply_crystal は補給結晶の所"
        "（ギルドの補給所のとなり）。破られても輝きは下がらない。進行日の襲撃には選ばれない。台詞はガルド（防衛隊を率いる）・リリア"
        "（支援隊を率いる）・セレナ（結界を支える祈りを指揮）・ドラン（支援隊の修理を指揮）の20日目の役目。名前・数・台詞は【補完】"
        "（12月7日）。tools/datagen/build_finale2_data.py")
    d["type"] = "amemaru:town_raid"
    d["name"] = "大結晶の防衛"
    d["order"] = 4
    d["day"] = 20
    d["minutes"] = 60
    d["countdown_seconds"] = 0
    d["crystal"] = OrderedDict([("durability", 2400)])
    d["pillar"] = OrderedDict([("hp", 200), ("stand_back", 50), ("repair_per_second", 3.5), ("repair_radius", 4.0), ("helper_bonus", 0.6),
                               ("helpers_max", 4), ("crystal_drain", 0.6), ("guard", 0.5)])
    d["lamp"] = OrderedDict([("start_dark", 0.25), ("light_seconds", 2.0), ("light_radius", 4.5), ("suppress_radius", 12.0),
                             ("suppress_factor", 0.25), ("protected_areas", ["中央広場"])])
    d["supply"] = OrderedDict([("start_stock", 4), ("max_stock", 20), ("pack", 5), ("heal", 0.3), ("mana", 0.15), ("cooldown_seconds", 20)])
    d["frays"] = OrderedDict([("interval_seconds", 25), ("lamps", 2), ("lamps_per_player", 0.15), ("near_player", 64.0),
                              ("groups", [OrderedDict([("enemy", WR), ("weight", 8), ("count", 2)]),
                                          OrderedDict([("enemy", "amemaru:lamp_snuffer"), ("weight", 2), ("count", 1)])])])
    d["scaling"] = OrderedDict([("players_base", 0.5), ("players_per", 0.125), ("players_min", 0.5), ("players_max", 4.0), ("count", 1.0),
                                ("count_per_stage", -0.03), ("strength", 1.0), ("strength_per_stage", -0.02), ("leader_base", 1.0),
                                ("leader_per_player", 0.2), ("leader_max", 8.0)])
    d["cap"] = OrderedDict([("base", 34), ("per_player", 0.8), ("max", 100)])
    # 段階1（四つの環のあいだ。およそ20分）：第1波
    d["waves"] = [wave(0, 6, 2, 0), wave(240, 6, 2, 1, dark=3, snuffers=1), wave(480, 7, 2, 1, dark=4, snuffers=2),
                  wave(720, 7, 3, 1, dark=4, snuffers=2), wave(960, 8, 3, 2, dark=5, snuffers=2)]
    d["rewards"] = OrderedDict([("badge", "amemaru:raid_badge"), ("top_per_role", 3), ("min_fight", 12000), ("min_repair", 60),
                                ("min_carry", 2), ("min_light", 3), ("presence_seconds", 120), ("leader_heal", 0.1)])
    d["lines"] = OrderedDict([
        ("announce", [line("serena", "大結晶の光が、塔の方へ伸びています……。皆さん、それぞれの持ち場へ")]),
        ("start", [line("gard", "防衛隊、構えろ。ここが、本隊の帰ってくる場所だ"),
                   line("lilia", "支援隊は補給結晶へ。料理も薬も、前線へ送ります"),
                   line("serena", "祈りを手伝ってくださる方は、教会へ。結界は、わたくしたちが支えます"),
                   line("doran", "傷んだ得物は工房へ持ってこい。全部、直してやる")]),
        ("wave", [line("gard", "白い軍勢だ。北の門で止めろ！"),
                  line("lilia", "補給は途切れさせません。どんどん運んでください！"),
                  line("doran", "直したそばから壊しやがって……いくらでも打ち直してやる"),
                  line("gard", "まだ来るぞ。息を整えろ。本番は、これからだ")]),
        ("invasion", [line("gard", "来たぞ、本命の軍勢だ。ここで食い止める！"),
                      line("serena", "NULL の白い波が来ます。祈りを、絶やさないで"),
                      line("lilia", "本隊のみんなも、今、戦ってます。私たちも！"),
                      line("gard", "大結晶を背にしろ。一歩も退くな")]),
        ("zero_wave", [line("serena", "……白い波が、大結晶を打ちました。どうか、教会へ")]),
        ("prayer", [line("serena", "祈りが、白い波を和らげました。……皆さんの声が、届いています")]),
        ("pillar_broken", [line("doran", "{pillar}が折れた！　打ち直すぞ、しゃがんで光を注げ！"),
                           line("serena", "{pillar}が……！　近くの方、どうか光を")]),
        ("pillar_restored", [line("doran", "{pillar}、打ち直したぜ。……いい手だ")]),
        ("crystal_half", [line("serena", "大結晶の光が、半分に……。それでも、寄せ書きの言葉は、まだ光っています")]),
        ("crystal_low", [line("gard", "ここが最後の線だ。絶対に空けるな！")]),
        ("leader", [line("gard", "白い大旗だ……あれを落とせば、軍勢が崩れる。頭を狙え！")]),
        ("leader_down", [line("gard", "大旗が落ちた！　押し返せ！")]),
        ("held", [line("gard", "……持ちこたえた。あとは、本隊を信じろ")]),
        ("failed", [line("serena", "大結晶が……。いいえ、まだです。祈りは、終わっていません")]),
    ])
    d["flags"] = OrderedDict([("done", "amemaru:ch4/finale_defense_done"), ("held", "amemaru:ch4/finale_defense_held"),
                              ("failed", "amemaru:ch4/finale_defense_failed")])
    d["finale"] = OrderedDict([
        ("invasion", OrderedDict([
            ("interval_seconds", 70),
            ("waves", [wave(0, 8, 3, 2, dark=4, snuffers=2), wave(0, 9, 3, 2, dark=4, snuffers=2),
                       wave(0, 9, 4, 2, dark=5, snuffers=3, leader="amemaru:white_standard"), wave(0, 10, 4, 3, dark=5, snuffers=3),
                       wave(0, 10, 4, 3, dark=6, snuffers=3)]),
        ])),
        ("zero_wave", OrderedDict([("crystal", 140), ("erosion", 0.025)])),
        ("prayer", OrderedDict([("min", [-103, 2, -8]), ("max", [-73, 10, 8]), ("full", 4), ("guard", 0.75),
                                ("restore_per_second", 0.6)])),
        ("supply_crystal", [-4, 1, 15]),
    ])
    for w in d["finale"]["invasion"]["waves"]:
        del w["at"]
    return d


# ---------------------------------------------------------------- 場面：NULL がコアの間に降りる（段階2の始まり）

NULL_STYLE = "null"


def null_says(text, ticks):
    s = sub(text, ticks)
    s["speaker"] = "NULL"
    return s


def floor_pos(x, y, z):
    return OrderedDict([("anchor", "floor"), ("offset", [x, y, z])])


def invasion_event():
    steps = [
        OrderedDict([("type", "amemaru:camera"), ("look_at", floor_pos(288.5, 50.0, 288.5)), ("ticks", 40), ("wait", False)]),
        sub("∅の紋の上の空気が、白く裂けた。……白い長衣の人影が、音もなく降りてくる。", 90),
        OrderedDict([("type", "amemaru:particles"), ("particle", "minecraft:end_rod"), ("pos", floor_pos(288.5, 46.0, 288.5)),
                     ("count", 120), ("spread", 3.0)]),
        OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.activate"), ("volume", 2.0), ("pitch", 0.6)]),
        null_says("……ここまで、来たのですね", 70),
        null_says("四つの環は、越えられました。けれど、糸はまた切れます", 80),
        null_says("わたしは、最終断絶を終えます。すべての糸を、ゼロに戻します", 90),
        sub("遠く、コネリアの空へ向かって、白い波が走っていくのが見えた。", 80, wait=False),
        flags("amemaru:story/finale_invasion_seen"),
    ]
    return OrderedDict([
        ("_comment", "最終決戦の段階2「白の侵攻」の始まり（四つの環が終わり、本隊がコアの間へ転移したとき。tower/finale/FinaleService."
                     "beginInvasion が、本隊の人の画面で流す）。NULL がコアの間の∅の紋の上に降りる（0-A 5章の姿）。NULL の目的"
                     "（最終断絶。18日目から）に触れてよい。問いかけの言葉・NULL との対話・決戦の加護は、まだ出さない。NULL は です・ます、"
                     "「！」を使わない。台詞は【補完】"),
        ("title", "白の侵攻"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])


# ---------------------------------------------------------------- 言葉

NULL_BODY_LINES = OrderedDict([
    ("start", "切れた糸は、もう痛みません。……あなたがたの糸も、ここで"),
    ("phase", "なぜ、まだ結ぶのですか。……切れるたびに、痛むのに"),
    ("all_sever", "すべての糸を、ここで切ります"),
    ("zero_wave", "この波は、街まで届きます。光も、声も、ゼロへ"),
    ("barrier", "……その手は、届きません"),
    ("floor", "……ここから先へは、まだ届きません"),
    # 12月9日：増やした技の声（【補完】。です・ます、「！」なし。ひとつにつき一度）
    ("late", "……まだ、ほどけないのですね。では、すこし強く切ります"),
    ("thread_rain", "切った糸を、お返しします"),
    ("unravel", "結び目から、ほどきます"),
    ("sever_cross", "つなぐ道を、断ちます"),
    ("lone_mark", "ひとりになれば、もう痛みません"),
    ("zero_grid", "白と黒に、分けます。あなたがたの立つ所も"),
    # 12月10日：零の刻の声（【補完】。です・ます、「！」なし）
    ("zero_hour", "零の刻です。結ばれていない所から、ほどけていきます"),
])

LANG_FINALE = OrderedDict([
    ("finale.amemaru.invasion_begin", "段階2「白の侵攻」― NULL がコアの間に降りた。全断絶を耐え、零化の波から大結晶を守れ（%s分）"),
    ("finale.amemaru.question_hush", "戦いが止まった。……NULL が、こちらを見ている"),
    ("finale.amemaru.reserve", "控え：環はいっぱいです。コアの間で待ち、環が空いたら送られます"),
    ("finale.amemaru.left_team", "本隊を離れた（役割が変わった）"),
    ("finale.amemaru.zero_wave", "零化の波が、大結晶を打った（祈り %s人）。決戦のコネクション量 −%3$s%%"),
    ("finale.amemaru.zero_wave_guarded", "零化の波を、祈り %s人が %s%% 和らげた。決戦のコネクション量 −%s%%"),
    ("finale.amemaru.crystal_broken", "大結晶の光が砕けた……本隊の加護が弱まる"),
    ("finale.amemaru.supply.closed", "補給は、最終決戦の間だけ送れる"),
    ("finale.amemaru.supply.info", "補給結晶 ― 前線の補給 %s／%s。料理や回復薬を持って右クリックで送る"),
    ("finale.amemaru.supply.not_supply", "前線へ送れるのは、料理・食べ物・回復薬・魔力の水・薬・修理の道具"),
    ("finale.amemaru.supply.full", "前線の補給がいっぱい（%s）。受け取られるのを待とう"),
    ("finale.amemaru.supply.sent", "前線へ送った：%s ×%s（前線の補給 %s）"),
    ("finale.amemaru.supply.arrived", "支援隊から補給が届いた：%2$s ×%3$s（%1$s）"),
    ("finale.amemaru.supply.wait", "補給箱から受け取れるのは、あと %s 秒後"),
    ("finale.amemaru.supply.empty", "補給は、まだ届いていない"),
    ("finale.amemaru.supply.took", "補給箱から受け取った：%s（残り %s）"),
])
LANG_HUD = OrderedDict([
    ("hud.amemaru.finale.reserve", "控え：コアの間で待つ（環が空くと送られる）"),
    ("hud.amemaru.finale.crystal_broken", "コネリア：大結晶が砕けた（加護が弱まる）"),
    ("hud.amemaru.finale.crystal", "コネリア：大結晶 %s%%・祈り %s／%s"),
    ("hud.amemaru.finale.erosion", "零化：コネクション量 −%s%%・補給 %s"),
    ("hud.amemaru.finale.barrier", "NULL：零化の障壁（あと %s秒）"),
    # 12月10日：段階4の結び直しの数（右の決戦の札）【補完】
    ("hud.amemaru.finale.sever", "結び直し %s／%s ― 届けば、NULL の核が現れる"),
])
LANG_BOSS = OrderedDict([
    ("boss.amemaru.null_body.line", "断ちの白線 ― 線の外へ"),
    ("boss.amemaru.null_body.rings", "零の輪 ― ふたりで受ければ、分けて受けられる"),
    ("boss.amemaru.null_body.all_sever", "全断絶 ― 切られたら、近くの誰とでもしゃがんで結び直す"),
    ("boss.amemaru.null_body.all_sever_hit", "つながりが切られた……近くの誰かと、しゃがんで結び直そう"),
    ("boss.amemaru.null_body.zero_wave", "零化の波 ― 誰かのそばにいれば、半分ですむ"),
    ("boss.amemaru.null_body.zero_wave_linked", "つながっていた。零化の波を、半分で受けた"),
    ("boss.amemaru.null_body.zero_wave_alone", "ひとりで、零化の波を受けた……"),
    ("boss.amemaru.null_body.barrier", "零化の障壁（%s秒）― 今は、何も届かない"),
    # 12月9日：増やした技【補完】
    ("boss.amemaru.null_body.tier_late", "NULL が、新しい技を使いはじめた"),
    ("boss.amemaru.null_body.line_triple", "三条の白線 ― 三本の線の外へ"),
    ("boss.amemaru.null_body.thread_rain", "糸の雨 ― 足もとに糸が降る。止まらずに動く"),
    ("boss.amemaru.null_body.unravel", "ほどけの環 ― 内の円のあとは、外の輪。輪が来たら内へ戻る"),
    ("boss.amemaru.null_body.unravel_out", "ほどけの環 ― 外の輪のあとは、内の円。円が来たら外へ出る"),
    ("boss.amemaru.null_body.sever_cross", "断ちの十字 ― 十字のあとは、斜めの十字。線と線の間へ"),
    ("boss.amemaru.null_body.line_chain", "追う白線 ― 白線が三度、同じ人を追う。線の外へ"),
    ("boss.amemaru.null_body.line_chain_you", "追う白線が、あなたを追う ― 横へ動き続ける"),
    ("boss.amemaru.null_body.lone_mark", "ひとりの印 ― 印のついた人から離れる（%s秒）"),
    ("boss.amemaru.null_body.lone_mark_you", "ひとりの印がついた ― %s秒後、まわりの仲間を打つ。ひとりで離れて"),
    ("boss.amemaru.null_body.zero_grid", "零の格子 ― 赤い升から、となりの升へ。すぐに、もう一方の升"),
    # 12月10日：零化と零の刻【補完】
    ("boss.amemaru.null_body.zero_rot", "零化 ― NULL の技に当たるほど重なり、受ける傷が重く、回復が届きにくくなる（%s秒当たらなければ消える）"),
    ("boss.amemaru.null_body.zero_hour", "零の刻 ― 金の結び目の中へ。結び目は、紅く瞬いてひとつずつほどける"),
    ("boss.amemaru.null_body.zero_hour_safe", "結び目が、零の刻を受けとめた。零化がほどけた"),
    ("boss.amemaru.null_body.zero_hour_hit", "結び目の外で、零の刻を受けた……零化が重なる"),
])
LANG_CAST = OrderedDict([
    ("cast.amemaru.null_body.finger", "白い指"),
    ("cast.amemaru.null_body.line", "断ちの白線"),
    ("cast.amemaru.null_body.rings", "零の輪"),
    ("cast.amemaru.null_body.all_sever", "全断絶"),
    ("cast.amemaru.null_body.zero_wave", "零化の波"),
    ("cast.amemaru.null_body.barrier", "零化の障壁"),
    # 12月9日：増やした技【補完】
    ("cast.amemaru.null_body.finger_back", "白い指・返し"),
    ("cast.amemaru.null_body.line_triple", "三条の白線"),
    ("cast.amemaru.null_body.thread_rain", "糸の雨"),
    ("cast.amemaru.null_body.unravel", "ほどけの環"),
    ("cast.amemaru.null_body.sever_cross", "断ちの十字"),
    ("cast.amemaru.null_body.line_chain", "追う白線"),
    ("cast.amemaru.null_body.lone_mark", "ひとりの印"),
    ("cast.amemaru.null_body.zero_grid", "零の格子"),
    ("cast.amemaru.null_body.zero_hour", "零の刻"),
])
LANG_STATUS = OrderedDict([
    ("status.amemaru.null_body.barrier", "零化の障壁（あと %1$s 秒）"),
    ("status.amemaru.null_body.zero_hour", "零の刻（あと %1$s 秒）― 金の結び目の中へ"),
    # 12月10日：段階4「最終断絶」の様子（結び直しの数と、すること）【補完】
    ("status.amemaru.null_body.sever", "最終断絶 ― 結び直し %2$s／%3$s。切れたら、近くの誰かとしゃがんで結び直す（ひとりなら6秒）"),
    ("status.amemaru.null_body.sever_floor", "NULL は、もう削れない ― 結び直しを積み上げると、核が現れる（%2$s／%3$s）"),
])
LANG_RAID = OrderedDict([
    ("message.amemaru.raid.invasion_wave", "白の侵攻 ― 第%s波が、北の門へ"),
    # 最終決戦の「大結晶の防衛」は、カウントダウンなしで始まり、本隊が戦いを終える（段階3「問いかけ」）まで続く
    ("message.amemaru.raid.announce_finale", "「%1$s」：白の軍勢が、コネリアへ迫っている……！　本隊が戦いを終えるまで、大結晶を守りきれ"),
    ("message.amemaru.raid.start_sub_finale", "本隊が戦いを終えるまで、大結晶を守りきれ"),
    # 白の軍勢の大旗手の「呼び集め」（白い角笛の旗手の角笛と同じ決まり。白い大旗を掲げる）
    ("message.amemaru.raid.banner", "白い大旗が掲げられた……白の軍勢が奮い立つ！"),
    ("message.amemaru.raid.banner_broken", "大旗を止めた！　大旗手がよろめいている"),
])
LANG_RAID_HUD = OrderedDict([
    ("raid.amemaru.hud.head_invasion", "%s ― 白の侵攻 第%s波"),
    ("raid.amemaru.hud.prayer", "教会の祈り %s／%s（零化の波を和らげる）"),
])
LANG_BLOCKS = OrderedDict([
    ("block.amemaru.supply_crystal", "補給結晶"),
    ("block.amemaru.front_supply_box", "前線の補給箱"),
])
LANG_ADMIN = OrderedDict([
    ("commands.amemaru.finale.supply", "前線の補給：%s（入れた人 %s）"),
])
LANG_STATUS_ADMIN = OrderedDict([
    ("commands.amemaru.finale.status.reserves", "・控え：%s人（コアの間）"),
    ("commands.amemaru.finale.status.invasion", "・NULL を削った %s・大結晶 %s・祈り %s人・零化の波 %s回（コネクション量 −%s%%）・結び直し %s・補給 %s"),
])


def lang_entries():
    after = OrderedDict()
    ents = OrderedDict()
    for eid, data in ENEMIES.items():
        ents["entity.amemaru." + eid] = data["name"]
    after["entity.amemaru.zero_projection"] = ents
    eggs = OrderedDict()
    for eid, data in ENEMIES.items():
        eggs["item.amemaru.%s_spawn_egg" % eid] = data["name"] + "のスポーンエッグ"
    after["item.amemaru.zero_projection_spawn_egg"] = eggs
    after["boss.amemaru.intro.finale"] = OrderedDict([("boss.amemaru.intro.null_body", "第20階層「世界の中枢」　NULL")])
    after["cast.amemaru.zero_projection.gate"] = LANG_CAST
    after["status.amemaru.zero_projection.fallen"] = LANG_STATUS
    after["boss.amemaru.null_projection.choice_guard"] = LANG_BOSS
    fin = OrderedDict(LANG_FINALE)
    for k, v in NULL_BODY_LINES.items():
        fin["finale.amemaru.null_body." + k] = v
    fin.update(LANG_ADMIN)
    after["finale.amemaru.joined"] = fin
    after["hud.amemaru.finale.waiting"] = LANG_HUD
    after["message.amemaru.raid.wave"] = LANG_RAID
    after["raid.amemaru.hud.head"] = LANG_RAID_HUD
    after["block.amemaru.raid_crate"] = LANG_BLOCKS
    after["commands.amemaru.finale.status.team"] = LANG_STATUS_ADMIN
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
    walk(invasion_event())
    walk(defense())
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
    nulls = list(NULL_BODY_LINES.values()) + [s["text"] for s in invasion_event()["steps"]
                                             if s.get("type") == "amemaru:subtitle" and s.get("speaker") == "NULL"]
    for v in nulls:
        if "！" in v or "!" in v:
            raise SystemExit("NULL の言葉に「！」があります：" + v)
    for step in invasion_event()["steps"]:
        if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
            raise SystemExit("字幕が60字をこえています：" + step["text"])


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    write(os.path.join(DEFS, "events", "finale_defense.json"), defense())
    write(os.path.join(DEFS, "story_events/floor20", "invasion.json"), invasion_event())
    merge_lang()
    print("enemies", len(ENEMIES), "defense waves", len(defense()["waves"]), "invasion waves", len(defense()["finale"]["invasion"]["waves"]))


def merge_lang():
    import json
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


if __name__ == "__main__":
    main()
