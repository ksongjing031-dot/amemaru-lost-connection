"""18日目の街のできごと（Phase 8 その17の2。12月7日）：ドランの18日目の言葉・2回目と3回目の街の襲撃・襲撃のあとのガルドの会話の
データ（襲撃の定義・物語の場面・会話）。

  python3 tools/datagen/build_town_day18.py

Phase 0-A（確定）：
  - 8章のドラン（20日間での変化）：「18日目 NULLの思想に揺れるプレイヤーに『それでも、あいつと打った日々はオレの宝だ』」。
    NULLへの感情【確定：複雑な感情】：「相棒なんか持たなきゃ、こんな思いはしなかった」と思った夜が何度もある。だからNULLの言葉が
    半分わかってしまう。過去【補完】：20年前まで、彫金師エミル・カーヴァーと二人で工房を営んでいた。エミルはロストに侵され、
    ドランのことも鍛冶のことも忘れて塔へ消えた。口調：一人称「オレ」・「〜だろうが」「〜じゃねぇ」・口ぐせ「鉄は嘘をつかねぇ」・
    エルネストを「じじい」と呼ぶ
  - 日ごとの表：14日目「2回目の襲撃（夜）」・18日目「3回目の襲撃（決戦の予行演習）」。15章の街の襲撃イベント：物語に合わせた3回
    （9・14・18日目の夜）・15分間、大結晶の耐久を守りきれば勝ち・輝き段階で敵の数と強さが変わる・役割（戦う／柱を直す／物資を
    運ぶ／灯をともす）・全員に記念品とCP・役割ごとの上位に称号・失敗したら一晩だけ一段下がる
  - 18日目は、NULLの目的（最終断絶）を出してよい（12章の情報公開の管理表 ○18日目）

2回目（14日目）の襲撃は、14日目の組（12月1日）で足すはずだったものを、ここで足す（docs/phase8_raid.md の「14日目・18日目の回は、
その章を作るときに足す」。仕組みは1回目のまま、数と台詞だけを変える）。

まだ出さないもの：ドランの20日目（支援隊の修理を指揮）とエンディングの金槌の三つ目の名前・19日目の「呼んだのは、わたし」・20日目と
エンディングの台詞・ノアの正体。2回目（14日目）には、召喚の言葉（15日目から）と最終断絶（18日目から）も出さない。
こちらで決めたこと【補完】は docs/phase8_town18.md。
"""
import copy
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DEFS, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

DORAN = "amemaru:doran"
GARD = "amemaru:gard"
LILIA = "amemaru:lilia"
SERENA = "amemaru:serena"
#: 0-A 8章のドランの18日目の言葉（確定。このとおりに使う）
TREASURE = "それでも、あいつと打った日々はオレの宝だ"
NULL_GOAL = "amemaru:ch4/null_goal"
TREASURE_SEEN = "amemaru:story/doran_treasure_seen"

#: どの日にも出さない言葉（19日目・20日目・エンディング・ノアの正体）
NG_ALWAYS = ("呼んだのは、わたし", "おかえり", "痛みを消せば、愛も消える", "NULLの心", "NULLの一部", "切り離された", "支援隊",
             "三つ目の名前", "またね")
#: 14日目（2回目の襲撃）に出さない言葉（召喚の言葉は15日目から・最終断絶とNULLの目的は18日目から・ドランの18日目の言葉）
NG_DAY14 = NG_ALWAYS + ("召喚", "呼ばれた", "選ばれた", "最終断絶", "二度と泣かないように", "まだ、そこにいたのか", TREASURE)


def line(npc, text):
    return OrderedDict([("npc", npc), ("text", text)])


# ================================================================ 襲撃の定義（events/town_raid_2.json・town_raid_3.json）

def base_raid():
    with open(os.path.join(DEFS, "events", "town_raid_1.json"), encoding="utf-8") as fp:
        return json.load(fp, object_pairs_hook=OrderedDict)


def wave(at, soldiers, archers, gnawers=0, dark=0, snuffers=0, leader=None):
    w = OrderedDict([("at", at)])
    if dark:
        w["dark_lamps"] = dark
    if snuffers:
        w["snuffers"] = snuffers
    if leader:
        w["leader"] = leader
    outside = [OrderedDict([("enemy", "amemaru:lost_soldier"), ("count", soldiers)]),
               OrderedDict([("enemy", "amemaru:mist_archer"), ("count", archers)])]
    if gnawers:
        outside.append(OrderedDict([("enemy", "amemaru:pillar_gnawer"), ("count", gnawers)]))
    w["outside"] = outside
    return w


def raid2():
    """2回目（14日目の夜）「灰霧の夜」【補完】：霧が灰色に濃くなり、列が長い。10日目に団員の名前を取り戻したガルドが、こんどは
    顔と名前のそろった人々を率いる。強さは14階のふつうの敵に合わせる（輝き段階7のころで、HPは約0.5倍・攻撃は約1倍）。"""
    d = base_raid()
    d["_comment"] = ("2回目の街の襲撃（Phase 0-A 15章「街の襲撃イベント」・日ごとの表「14日目：2回目の襲撃（夜）」）。確定：15分間、"
                     "大結晶の耐久を守りきる・輝き段階で敵の数と強さが変わる・役割（戦う／柱を直す／物資を運ぶ／灯をともす）・全員に"
                     "記念品とCP・役割ごとの上位に称号・失敗したら一晩だけ一段下がる。名前・数・台詞は【補完】。14日目の組で足すはずだった"
                     "回を、12月7日（18日目の街の組）に足した。tools/datagen/build_town_day18.py")
    d["name"] = "灰霧の夜"
    d["order"] = 2
    d["day"] = 14
    d["minutes"] = 15
    d["crystal"]["durability"] = 1300
    d["pillar"]["hp"] = 140
    d["pillar"]["repair_per_second"] = 3.0
    d["frays"]["interval_seconds"] = 22
    d["scaling"]["strength"] = 2.0
    d["scaling"]["leader_base"] = 0.8
    d["cap"] = OrderedDict([("base", 34), ("per_player", 0.7), ("max", 100)])
    d["waves"] = [
        wave(0, 6, 2),
        wave(120, 6, 2, 1, dark=4, snuffers=2),
        wave(270, 7, 3, 1, dark=5, snuffers=2),
        wave(420, 8, 3, 2, dark=5, snuffers=3),
        wave(570, 9, 4, 2, dark=6, snuffers=3),
        wave(690, 7, 3, 1, dark=5, snuffers=2, leader="amemaru:lost_herald"),
    ]
    d["rewards"]["min_fight"] = 6000
    d["rewards"]["min_repair"] = 50
    d["lines"] = OrderedDict([
        ("announce", [line(SERENA, "また、大結晶の光が揺らいでいます……。二度目です。皆さん、落ち着いて、街の中へ")]),
        ("start", [line(GARD, "持ち場につけ！　今夜は、ひとりも欠けさせん。名前を覚えた顔ばかりだ"),
                   line(LILIA, "補給所は大結晶の前です！　荷を増やしました、前線の箱まで運んでください！")]),
        ("wave", [line(GARD, "霧が濃くなる……次が来るぞ！　北の門を空けるな！"),
                  line(DORAN, "来やがったな！　二人で打った鋼だ、そう簡単に折れやしねぇ！"),
                  line(LILIA, "街路の灯が消されています！　ともせる方、お願いします！"),
                  line(GARD, "まだだ。夜明けまで、踏みとどまれ！")]),
        ("leader", [line(GARD, "角笛の旗手……前の夜より、ひとまわり大きい。落とせ！")]),
        ("leader_down", [line(GARD, "頭が落ちた！　押し返せ、霧へ帰してやれ！")]),
        ("pillar_broken", [line(SERENA, "{pillar}が折れました……！　そばでしゃがんで、光を注いでください"),
                           line(DORAN, "{pillar}がやられた！　しゃがんで、光を注いでやれ！")]),
        ("pillar_restored", [line(SERENA, "{pillar}に、光が戻りました。……皆さんの糸です")]),
        ("crystal_half", [line(SERENA, "大結晶の光が、半分に……。それでも、糸は切れていません")]),
        ("crystal_low", [line(GARD, "これより後ろはない！　大結晶の前に立て！")]),
        ("held", [line(GARD, "……朝だ。今度は、守った顔をひとりずつ覚えている。よくやった")]),
        ("failed", [line(SERENA, "結界が……。朝には光が戻ります。……今夜ここに立ってくださったことは、消えません")]),
    ])
    d["flags"] = OrderedDict([("done", "amemaru:ch3/raid2_done"), ("held", "amemaru:ch3/raid2_held"),
                              ("failed", "amemaru:ch3/raid2_failed")])
    return d


def raid3():
    """3回目（18日目の夜）「白き前触れの夜」【補完】：0-A の「決戦の予行演習」。白い旗を掲げた霧の軍勢が、決戦の日の前触れのように
    来る。ガルドは「決戦の稽古」と呼んで、誰がどこに立つかを体で覚えさせる。強さは18階のふつうの敵に合わせる（輝き段階9のころで、
    HPは約0.4倍・攻撃は約1倍。数は2回目より多い）。"""
    d = base_raid()
    d["_comment"] = ("3回目の街の襲撃（Phase 0-A 15章「街の襲撃イベント」・日ごとの表「18日目：3回目の襲撃（決戦の予行演習）」）。確定："
                     "15分間、大結晶の耐久を守りきる・輝き段階で敵の数と強さが変わる・役割（戦う／柱を直す／物資を運ぶ／灯をともす）・"
                     "全員に記念品とCP・役割ごとの上位に称号・失敗したら一晩だけ一段下がる。18日目なので、NULLの目的（最終断絶）に触れて"
                     "よい（12章 ○18日目）。名前・数・台詞は【補完】（12月7日）。tools/datagen/build_town_day18.py")
    d["name"] = "白き前触れの夜"
    d["order"] = 3
    d["day"] = 18
    d["minutes"] = 15
    d["crystal"]["durability"] = 1600
    d["pillar"]["hp"] = 180
    d["pillar"]["repair_per_second"] = 3.5
    d["frays"]["interval_seconds"] = 20
    d["scaling"]["strength"] = 2.8
    d["scaling"]["leader_base"] = 1.0
    d["cap"] = OrderedDict([("base", 38), ("per_player", 0.8), ("max", 110)])
    d["waves"] = [
        wave(0, 7, 3),
        wave(105, 7, 3, 1, dark=4, snuffers=2),
        wave(225, 8, 3, 2, dark=5, snuffers=3),
        wave(345, 8, 4, 2, dark=5, snuffers=3),
        wave(465, 9, 4, 2, dark=6, snuffers=3),
        wave(585, 10, 4, 3, dark=6, snuffers=4),
        wave(690, 8, 3, 2, dark=5, snuffers=3, leader="amemaru:lost_herald"),
    ]
    d["rewards"]["min_fight"] = 10000
    d["rewards"]["min_repair"] = 60
    d["lines"] = OrderedDict([
        ("announce", [line(SERENA, "大結晶が、これまでになく揺らいでいます……。皆さん、どうか持ち場へ")]),
        ("start", [line(GARD, "聞け！　これは決戦の稽古だ。決戦の日に誰がどこに立つか、今夜、体で覚えろ！"),
                   line(LILIA, "補給所は大結晶の前です！　決戦の日も、ここから運びます。道を覚えてください！")]),
        ("wave", [line(GARD, "白い旗の軍勢だ……押し返せ！　北の門を空けるな！"),
                  line(DORAN, "来やがれ！　断たせやしねぇよ、オレたちの糸は！"),
                  line(LILIA, "灯を消させないで！　ひとつでも多く、ともしてください！"),
                  line(GARD, "まだだ。本番は、これより長いぞ。踏みとどまれ！")]),
        ("leader", [line(GARD, "白い旗手だ……あれを落とせば、霧が崩れる。決戦でも同じだ、頭を狙え！")]),
        ("leader_down", [line(GARD, "旗手が落ちた！　覚えておけ、この手ごたえだ！")]),
        ("pillar_broken", [line(DORAN, "{pillar}が折れた！　打ち直すぞ、しゃがんで光を注げ！"),
                           line(SERENA, "{pillar}が……！　近くの方、どうか光を")]),
        ("pillar_restored", [line(DORAN, "{pillar}、打ち直したぜ。……いい手だ")]),
        ("crystal_half", [line(SERENA, "大結晶の光が、半分に……。それでも、皆さんの寄せ書きの言葉が、まだ光っています")]),
        ("crystal_low", [line(GARD, "ここが最後の線だ！　決戦の日も、ここは空けるな！")]),
        ("held", [line(GARD, "……朝だ。稽古は終わりだ。次は、本番で会おう")]),
        ("failed", [line(SERENA, "結界が……。朝には光が戻ります。……稽古で倒れたことは、本番で立つ力になります")]),
    ])
    d["flags"] = OrderedDict([("done", "amemaru:ch4/raid3_done"), ("held", "amemaru:ch4/raid3_held"),
                              ("failed", "amemaru:ch4/raid3_failed")])
    return d


# ================================================================ 物語の場面（story_events/raid/raid2_*・raid3_*）

def scene(raid, kind, title, comment, lines):
    steps = [OrderedDict([("type", "amemaru:hud"), ("hide", False)])]
    if kind != "start":
        steps.append(OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]))
    for k, (text, ticks) in enumerate(lines):
        steps.append(sub(text, ticks, wait=k < len(lines) - 1))
    return OrderedDict([
        ("_comment", comment),
        ("title", title),
        ("trigger", OrderedDict([("type", "amemaru:raid_" + kind), ("raid", "amemaru:" + raid)])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("steps", steps),
    ])


def scenes():
    out = OrderedDict()
    out["raid2_start"] = scene(
        "town_raid_2", "start", "灰霧の夜",
        "2回目の街の襲撃の予告（カウントダウンの間に、街と塔前広場にいる人の画面で。襲撃の画面は隠さない。塔の中で戦っている人は"
        "止めない）。日ごとの表「14日目：2回目の襲撃（夜）」。10日目に団員の名前を取り戻したガルド。台詞は【補完】",
        [("塔のふもとから、灰色の霧が流れこんでくる。前の夜より、霧の兵の列が長い。", 120),
         ("城壁の上で、ガルドが、持ち場につく顔をひとりずつ確かめていた。", 110)])
    out["raid2_held"] = scene(
        "town_raid_2", "held", "灰霧の夜　守りきった",
        "2回目の街の襲撃を守りきった（街と塔前広場にいる人の画面。敵を霧に戻したあと。結果の画面は隠さない）。物語の印 ch3/raid2_done・"
        "ch3/raid2_held は襲撃の定義が立てる。台詞は【補完】",
        [("霧が晴れていく。東の空が、白みはじめていた。", 110),
         ("ガルドは、持ち場から戻ってくる人たちの名前を、ひとりずつ口にした。", 120),
         ("「……今度は、全員の名前が言える。それが、こんなにありがたいとはな」", 130)])
    out["raid2_failed"] = scene(
        "town_raid_2", "failed", "灰霧の夜　破られた結界",
        "2回目の街の襲撃で結界が破られた（街と塔前広場にいる人の画面）。重い罰は与えない（大結晶の輝きが一晩だけ一段下がる）。"
        "物語の印 ch3/raid2_done・ch3/raid2_failed は襲撃の定義が立てる。台詞は【補完】",
        [("結界の光が細くなり、灰色の霧は、朝の光にほどけて消えた。", 110),
         ("大結晶の輝きは、ひと晩だけ弱まっている。けれど、誰の名前も、欠けてはいない。", 130),
         ("「……顔も名前も、全部ここにある。次は、守りきるぞ」", 120)])
    out["raid3_start"] = scene(
        "town_raid_3", "start", "白き前触れの夜",
        "3回目の街の襲撃の予告（カウントダウンの間に、街と塔前広場にいる人の画面で）。日ごとの表「18日目：3回目の襲撃（決戦の予行演習）」。"
        "18日目なので、最終断絶に触れてよい（12章 ○18日目）。17日目から大結晶のまわりに浮かぶ寄せ書きの言葉。台詞は【補完】",
        [("最終断絶の計画書のことは、もう街じゅうに知れていた。……白い霧が、塔のふもとから流れこんでくる。", 130),
         ("霧の兵は、白い旗を掲げていた。まるで、決戦の日の前触れのように。", 110),
         ("大結晶のまわりに浮かぶ寄せ書きの言葉が、霧の中で、かすかに光っていた。", 110)])
    out["raid3_held"] = scene(
        "town_raid_3", "held", "白き前触れの夜　守りきった",
        "3回目の街の襲撃（決戦の予行演習）を守りきった（街と塔前広場にいる人の画面）。物語の印 ch4/raid3_done・ch4/raid3_held は"
        "襲撃の定義が立てる。台詞は【補完】",
        [("霧が晴れていく。白い旗は、ひとつ残らず倒れていた。", 110),
         ("ガルドは、柱から柱へ、持ち場をひとつずつ指さして数えた。", 120),
         ("「……覚えたな。決戦の日も、ここに立つ」", 120)])
    out["raid3_failed"] = scene(
        "town_raid_3", "failed", "白き前触れの夜　破られた結界",
        "3回目の街の襲撃（決戦の予行演習）で結界が破られた（街と塔前広場にいる人の画面）。重い罰は与えない（大結晶の輝きが一晩だけ"
        "一段下がる）。物語の印 ch4/raid3_done・ch4/raid3_failed は襲撃の定義が立てる。台詞は【補完】",
        [("結界の光が細くなり、白い霧は、朝の光にほどけて消えた。", 110),
         ("大結晶の輝きは、ひと晩だけ弱まっている。寄せ書きの言葉は、まだ、そこに浮かんでいた。", 130),
         ("「……稽古でよかった。次は、倒れたところから立て」", 120)])
    return out


# ================================================================ 会話（dialogues/doran/day18_treasure・gard/raid2_after・gard/raid3_after）

def node(text, nxt=None, expression=None, choices=None):
    n = OrderedDict()
    if expression:
        n["expression"] = expression
    n["text"] = text
    if choices:
        n["choices"] = choices
    elif nxt:
        n["next"] = nxt
    return n


def dialogues():
    out = OrderedDict()
    out["doran/day18_treasure"] = OrderedDict([
        ("_comment", "18日目（day_min 18）、NULLの目的（最終断絶）が知れたあと（サーバーの物語フラグ ch4/null_goal。だれかが18階の計画書を"
                     "読んだ）。0-A 8章のドランの18日目「NULLの思想に揺れるプレイヤーに『それでも、あいつと打った日々はオレの宝だ』」"
                     "（確定の言葉）と、NULLへの感情「相棒なんか持たなきゃ、こんな思いはしなかったと思った夜が何度もある。だからNULLの言葉が"
                     "半分わかってしまう」。ほかの台詞は【補完】"),
        ("npc", DORAN),
        ("priority", 50),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 18), ("flags_all", [NULL_GOAL]), ("flags_none", [TREASURE_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("……おう、{player}。浮かねぇ顔してやがるな", "s2")),
            ("s2", node("じじいから聞いたぜ。最終断絶、だったか", "s2b")),
            ("s2b", node("全部の糸を断っちまえば、もう誰も泣かねぇ、ってな", choices=[
                choice("NULLの言うことも、わかる気がする", "a1"),
                choice("……迷っている", "a2"),
            ])),
            ("a1", node("……わかるさ。オレにも、半分わかっちまう", "s3")),
            ("a2", node("迷うのは、まっとうなやつの証拠だ", "s3")),
            ("s3", node("エミルが塔へ消えてから、何度も思ったさ", "s3b")),
            ("s3b", node("相棒なんか持たなきゃ、こんな思いはしなかった、ってな", "s4")),
            ("s4", node(TREASURE, "s5", expression="grin")),
            ("s5", node("痛みごと消しちまったら、あの日々もなかったことになる", "s5b")),
            ("s5b", node("……そいつだけは、ごめんだね", "s6")),
            ("s6", node("迷ったままでいい。迷ったままでも、槌は振れる", "s7")),
            ("s7", node("鉄は嘘をつかねぇ。……行ってこい")),
        ])),
        ("end_actions", [flags(TREASURE_SEEN)]),
    ])
    out["gard/raid2_after"] = OrderedDict([
        ("_comment", "2回目の街の襲撃のあと（物語フラグ ch3/raid2_done）。3回目のあと（ch4/raid3_done）は出さない。10日目に団員の名前を"
                     "取り戻したガルド（0-A 12章のガルド「9日目 団員の名前を思い出せなくなる」・15年前に団員を失った過去）。台詞は【補完】"),
        ("npc", GARD),
        ("priority", 40),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 14), ("flags_all", ["amemaru:ch3/raid2_done"]),
                                    ("flags_none", ["amemaru:ch4/raid3_done", "amemaru:story/gard_raid2_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("……昨夜は、全員の名前が出てきた。あたりまえのことが、ありがたかった", "s2", expression="stern")),
            ("s2", node("九日目の夜は、背中しか覚えられなかった。今度は、顔と名前がそろっていた", "s3")),
            ("s3", node("15年前の団員の名前も、今なら全部言える", "s3b")),
            ("s3b", node("……あいつらにも、昨夜のことを話してやりたい", choices=[
                choice("話してあげて", "a1"),
                choice("次も守る", "a2"),
            ])),
            ("a1", node("ああ。……墓の前で、ゆっくりな", "s4", expression="smile")),
            ("a2", node("頼もしいな。だが、無茶はするな", "s4")),
            ("s4", node("行け。……命令は変わらん。生きて戻れ")),
        ])),
        ("end_actions", [flags("amemaru:story/gard_raid2_seen")]),
    ])
    out["gard/raid3_after"] = OrderedDict([
        ("_comment", "3回目の街の襲撃（決戦の予行演習）のあと（物語フラグ ch4/raid3_done）。決戦の日に、誰がどこに立つか。台詞は【補完】"),
        ("npc", GARD),
        ("priority", 41),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 18), ("flags_all", ["amemaru:ch4/raid3_done"]),
                                    ("flags_none", ["amemaru:story/gard_raid3_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("昨夜の稽古、見ていたぞ", "s2", expression="stern")),
            ("s2", node("決戦の日は、霧の数も、夜の長さも、昨夜より上だろう。……だが、立つ場所は同じだ", "s3")),
            ("s3", node("柱を直す者、荷を運ぶ者、灯をともす者、前に出る者", "s3b")),
            ("s3b", node("昨夜、それぞれが自分の場所を見つけた", choices=[
                choice("自分の場所は、ここだ", "a1"),
                choice("まだ迷っている", "a2"),
            ])),
            ("a1", node("いい顔だ。その顔のまま、本番に来い", "s4", expression="smile")),
            ("a2", node("迷っていい。決戦の日に、そこに立っていればいい", "s4")),
            ("s4", node("行け。……命令は変わらん。生きて戻れ")),
        ])),
        ("end_actions", [flags("amemaru:story/gard_raid3_seen")]),
    ])
    return out


# ================================================================ 確かめと書き出し

def texts(obj):
    if isinstance(obj, dict):
        for k, v in obj.items():
            if k == "_comment":
                continue
            yield from texts(v)
    elif isinstance(obj, list):
        for v in obj:
            yield from texts(v)
    elif isinstance(obj, str):
        yield obj


def check(name, obj, ng):
    for t in texts(obj):
        for word in ng:
            if word in t:
                raise SystemExit("%s：まだ出さない言葉「%s」が入っている：%s" % (name, word, t))


def main():
    r2 = raid2()
    r3 = raid3()
    check("town_raid_2", r2, NG_DAY14)
    check("town_raid_3", r3, NG_ALWAYS)
    write(os.path.join(DEFS, "events", "town_raid_2.json"), r2)
    write(os.path.join(DEFS, "events", "town_raid_3.json"), r3)
    for name, data in scenes().items():
        check(name, data, NG_DAY14 if name.startswith("raid2") else NG_ALWAYS)
        write(os.path.join(DEFS, "story_events", "raid", name + ".json"), data)
    found = False
    for name, data in dialogues().items():
        check(name, data, NG_DAY14 if "raid2" in name else NG_ALWAYS)
        found = found or TREASURE in list(texts(data))
        write(os.path.join(DEFS, "dialogues", name + ".json"), data)
    if not found:
        raise SystemExit("ドランの18日目の言葉（確定）が、会話に入っていません")
    print("襲撃 2 ・場面 %d ・会話 %d" % (len(scenes()), len(dialogues())))


if __name__ == "__main__":
    main()
