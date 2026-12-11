"""17日目の街のできごと（Phase 8 その16の2。12月7日）：セレナの告白・クエスト「許しの鐘」・ユニーク「呼び戻しの鐘（鈴杖）」・
寄せ書きのデータ（装備の定義・品の種類・クエスト・会話・物語の場面・言葉）。

  python3 tools/datagen/build_forgive_bell.py

Phase 0-A（確定）：
  - 8章のセレナ：「17日目 リリアに秘蹟の真実を告白し、許される」。過去【補完 B17。26章の質問2で、このまま採用】：古代から続く
    「記憶守」の家系。教会に伝わる禁じられた儀式「忘却の秘蹟」。14年前、夫を失って壊れかけたマルグリット（リリアの母）に懇願されて
    秘蹟を行った。痛みは消えたが、夫への愛も、娘の記憶も一緒に消えた。口調：一人称「わたくし」・「〜ですね」「〜なのです」
  - 8章のリリア：「17日目 セレナの告白を受け止めて許す」。毎朝、療養所の母に「はじめまして」と挨拶してから仕事に行く
  - 9章の17階：「街ではセレナがリリアに秘蹟の真実を告白する」。11章の物語フラグ serena_confession「17日目の告白イベント」
  - 23章のユニーク：呼び戻しの鐘（鈴杖）。見た目「古い銀の鐘。鳴らすと余韻が光の輪になる」。固有スキル「鐘の余韻：回復した相手の
    まわりに、5秒間被ダメージが10%減る輪ができる」。背景「記憶守の家に伝わる鐘。セレナが秘蹟ではなく「呼び戻し」に使うと決めた日の
    もの」。入手「物語：17日目のセレナの告白の後、「許しの鐘」クエストを最初に終えた人にセレナが託す」。取引不可
  - 16章の前夜祭：寄せ書き「大結晶に一人一言（20字以内）。17日目から受付。決戦の「答えの光」に使う」

まだ出さないもの：エンディングの「療養所のマルグリットがリリアに『おかえり』」「セレナが教会の鐘を鳴らし、マルグリットとリリアを
見つめる」・20日目のセレナの「消せません。……痛みを消せば、愛も消えるのです」・NULLの目的（○18日目）・ノアの正体。
こちらで決めたこと【補完】は docs/phase8_town17.md。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DEFS, LANG, REPO, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

#: 17日目までに出さない言葉（NULLの目的は18日目・ノアの正体は出さない）と、エンディングの台詞
NG_WORDS = ("最終断絶", "NULLの心", "切り離された", "おかえり、リリア", "痛みを消せば、愛も消える", "まだ、そこにいたのか")

DAY = 17
QUEST = "amemaru:forgive_bell"
SERENA = "amemaru:serena"
LILIA = "amemaru:lilia"
DORAN = "amemaru:doran"
CONFESSION = "amemaru:story/serena_confession"
CONFESSION_SERVER = "amemaru:ch4/serena_confession"
STARTED = "amemaru:story/forgive_bell_started"
LILIA_SEEN = "amemaru:story/forgive_bell_lilia"
DORAN_SEEN = "amemaru:story/forgive_bell_doran"
DONE = "amemaru:story/forgive_bell_done"
RUNG = "amemaru:story/forgive_bell_rung"
LEVEL = 72

#: 呼び戻しの鐘の数値【補完】：23章「同じ時期のレジェンダリーより少し上（+5〜10%）」。結び打ちの剣「ふたつ名」と同じく、
#: 17階の工房の品（露花の鈴蘭杖・Lv68：魔力74・MP186・回復力16）の約1.12倍を Lv72 に置く（ユニークの倍率1.40）
STATS = OrderedDict([("magic", 83), ("mp", 208), ("heal_power", 18)])
ECHO = OrderedDict([("type", "bell_echo"), ("threshold", 5), ("percent", 10)])


def equipment():
    return OrderedDict([("recall_bell", OrderedDict([
        ("_comment", "呼び戻しの鐘（ヒーラーの鈴杖。Phase 0-A 23章のユニーク。17日目のセレナの告白のあと、クエスト「許しの鐘」を最初に"
                     "終えた人にセレナが託す。サーバーにひとつだけ。取引不可。固有スキル「鐘の余韻」は特殊効果 bell_echo。12月7日【補完】。"
                     "tools/datagen/build_forgive_bell.py）"),
        ("slot", "weapon"),
        ("generation", 4),
        ("series", "呼び戻しの鐘"),
        ("rarity", "unique"),
        ("required_level", LEVEL),
        ("jobs", ["amemaru:healer"]),
        ("stats", STATS),
        ("fixed", True),
        ("durability", 1100),
        ("binding", "bound"),
        ("effects", [ECHO]),
        ("rare", True),
        ("repair", [OrderedDict([("item", "amemaru:crystal_shard"), ("count", 3)])]),
        ("description", "古い銀の鐘。鳴らすと、余韻が光の輪になる。記憶守の家に伝わる鐘。セレナが秘蹟ではなく「呼び戻し」に使うと決めた日の"
                        "もの。くもりを記憶の露で清め、切れた吊り紐を光の糸で結び直してある。（23章のユニーク。サーバーにひとつだけ）"),
    ]))])


def quests():
    return OrderedDict([("forgive_bell", OrderedDict([
        ("_comment", "17日目（11章の serena_confession）：セレナの告白（town/serena_confession）のあとに始まる。セレナが十四年鳴らせずにいた、"
                     "記憶守の家の古い銀の鐘を、もう一度鳴らす支度をする【補完】。報告はセレナと話して、会話の終わり（amemaru:forgive_bell）。"
                     "最初に終えた人に、23章のユニーク「呼び戻しの鐘」が託される（town/RecallBellService）"),
        ("name", "許しの鐘"),
        ("kind", "story"),
        ("giver", SERENA),
        ("report", SERENA),
        ("board", False),
        ("description", "セレナが十四年、鳴らせずにいた記憶守の家の古い銀の鐘。くもった鐘を17階の「記憶の露」で清め、切れた吊り紐を"
                        "「光の糸」で結び直そう。鐘の舌はドランに、鳴らす日のことはリリアに。そろったら、結びの教会のセレナのところへ。"),
        ("requires", OrderedDict()),
        ("objectives", [
            OrderedDict([("type", "collect"), ("item", "amemaru:memory_dew"), ("count", 3), ("consume", True),
                         ("label", "記憶の露を3つ届ける（くもった鐘を清める）")]),
            OrderedDict([("type", "collect"), ("item", "amemaru:light_thread"), ("count", 2), ("consume", True),
                         ("label", "光の糸を2本届ける（切れた吊り紐を結び直す）")]),
            OrderedDict([("type", "talk"), ("npc", DORAN), ("label", "武器工房")]),
            OrderedDict([("type", "talk"), ("npc", LILIA), ("label", "冒険者ギルド")]),
        ]),
        ("rewards", OrderedDict([
            ("knots", 1600),
            ("exp", 2600),
            ("affinity", OrderedDict([(SERENA, 40), (LILIA, 20)])),
            ("flags", [DONE]),
        ])),
        ("order", 166),
    ]))])


# ================================================================ 会話

def dialogues():
    out = OrderedDict()
    out["serena/confession"] = OrderedDict([
        ("_comment", "17日目（day_min 17）から、セレナに話しかけると、リリアに秘蹟の真実を告白する場面（town/serena_confession）へ"
                     "（0-A 8章「17日目 リリアに秘蹟の真実を告白し、許される」）。一人一度。台詞は【補完】"),
        ("npc", SERENA),
        ("priority", 48),
        ("conditions", OrderedDict([("opening", 2), ("day_min", DAY), ("flags_none", [CONFESSION])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "{player}さん。……よかった、来てくださって"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "今日、リリアに話さなければならないことがあります。十四年、言えずにいたことです"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("text", "わたくしひとりでは、きっと、また黙ってしまう。……そばにいて、くださいますか"),
                                ("choices", [
                                    choice("そばにいる", "s4"),
                                    choice("聞かせてほしい", "s4"),
                                ])])),
            ("s4", OrderedDict([("expression", "smile"), ("text", "ありがとうございます。……リリアを、呼んであります")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:play_event"), ("event", "amemaru:town/serena_confession")])]),
    ])
    out["serena/forgive_bell"] = OrderedDict([
        ("_comment", "クエスト「許しの鐘」を受けている間（告白のあと）。会話の終わりに amemaru:forgive_bell：終えていれば（話しかけたときに"
                     "報告されて story/forgive_bell_done）、鐘を鳴らす場面。最初に終えた人には、呼び戻しの鐘を託す場面（town/recall_bell_given）、"
                     "ほかの人には town/forgive_bell_rung。終えていなければ、足りないものを伝える。台詞は【補完】"),
        ("npc", SERENA),
        ("priority", 47),
        ("conditions", OrderedDict([("opening", 2), ("day_min", DAY), ("flags_all", [STARTED]), ("flags_none", [RUNG])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "鐘の支度は、いかがですか"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "くもりを清める記憶の露と、吊り紐を結び直す光の糸。鐘の舌はドランさんに、鳴らす日のことはリリアに"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("text", "そろったら、もう一度、この鐘を鳴らしましょう。……十四年ぶりに")])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:forgive_bell")])]),
    ])
    out["lilia/forgive_bell"] = OrderedDict([
        ("_comment", "クエスト「許しの鐘」の「鐘を鳴らす日を伝える」（話す目標はリリアと話せば進む）。告白を受け止めて許したあとのリリア"
                     "（0-A 8章「17日目 セレナの告白を受け止めて許す」）。エンディングの母のことば〈おかえり〉には触れない。台詞は【補完】"),
        ("npc", LILIA),
        ("priority", 47),
        ("conditions", OrderedDict([("opening", 2), ("day_min", DAY), ("flags_all", [STARTED]), ("flags_none", [LILIA_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "あ、{player}さん。……さっきは、そばにいてくれて、ありがとうございました"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "鐘を鳴らすんですか？ セレナさんの家の、古い鐘"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "smile"), ("text", "聞きに行きますね。仕事の前に、母の部屋に寄ってから"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("text", "セレナさん、ずっと鳴らせなかったんだと思います。……今度は、ちゃんと鳴りますよ。きっと")])),
        ])),
        ("end_actions", [flags(LILIA_SEEN)]),
    ])
    out["doran/forgive_bell"] = OrderedDict([
        ("_comment", "クエスト「許しの鐘」の「鐘の舌を直してもらう」（話す目標はドランと話せば進む）。ドランの18日目の台詞には触れない。"
                     "台詞は【補完】"),
        ("npc", DORAN),
        ("priority", 46),
        ("conditions", OrderedDict([("opening", 2), ("day_min", DAY), ("flags_all", [STARTED]), ("flags_none", [DORAN_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "おう、{player}。……教会の鐘の舌だと？ 見せてみろ"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "……銀の鐘に、鉄の舌か。これじゃあ鳴りが濁る。誰だ、こんな継ぎ方をしたのは"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "grin"), ("text", "銀で打ち直してやる。……鐘ってのは、鳴らすためにあるんだ。黙らせとくもんじゃねぇ")])),
        ])),
        ("end_actions", [flags(DORAN_SEEN)]),
    ])
    return out


# ================================================================ 物語の場面

def at(x, y, z):
    """街の中心（大結晶）からの位置。anchor の crystal は街の中心の +0.5（ブロックのまん中）なので、NPC の立つ所から 0.5 を引く。"""
    return OrderedDict([("anchor", "crystal"), ("offset", [x, y, z])])


def actor(aid, npc, pos, yaw, expression=None):
    d = OrderedDict([("type", "amemaru:actor"), ("id", aid), ("npc", npc), ("pos", at(*pos)), ("yaw", yaw)])
    if expression:
        d["expression"] = expression
    return d


def move(aid, pos, ticks, wait=True):
    return OrderedDict([("type", "amemaru:actor_move"), ("id", aid), ("to", at(*pos)), ("ticks", ticks), ("wait", wait)])


def look(aid, pos=None):
    d = OrderedDict([("type", "amemaru:actor_look"), ("id", aid)])
    if pos is not None:
        d["look_at"] = at(*pos)
    return d


def camera(pos, ticks=20, wait=False):
    return OrderedDict([("type", "amemaru:camera"), ("look_at", at(*pos)), ("ticks", ticks), ("wait", wait)])


def sound(name, volume=0.8, pitch=1.0):
    return OrderedDict([("type", "amemaru:sound"), ("sound", name), ("volume", volume), ("pitch", pitch)])


def ring(pos, radius, count=28):
    """鐘の余韻の光の輪（場面の粒。shape ring：輪にそって粒を置き、外へ広げる）。"""
    return OrderedDict([("type", "amemaru:particles"), ("particle", "minecraft:end_rod"), ("shape", "ring"), ("pos", at(*pos)),
                        ("radius", radius), ("count", count)])


def fade(frm, to, ticks=20):
    return OrderedDict([("type", "amemaru:fade"), ("from", frm), ("to", to), ("ticks", ticks)])


# 結びの教会（tools/mapgen/build_church.py）：内陣の祭壇は x −102・z 0、内陣の床の足もとは +4。セレナの立つ所は祭壇の前（−98.5, 4, 0.5）。
# 内陣のアーチの段は x −96。身廊の足もとは +3、入口は x −72。リリアは入口から真ん中の通路を歩いてきて、段の下に立つ
SERENA_AT = (-99.0, 4.0, 0.0)
LILIA_IN = (-76.0, 3.0, 0.0)
LILIA_AT = (-95.0, 3.0, 1.5)
MID = (-97.0, 4.6, 0.6)
BELL_AT = (-98.4, 5.4, 0.0)


def story():
    out = OrderedDict()
    out["serena_confession"] = OrderedDict([
        ("_comment", "17日目のセレナの告白（0-A 8章のセレナ「17日目 リリアに秘蹟の真実を告白し、許される」・リリア「17日目 セレナの告白を"
                     "受け止めて許す」・11章の物語フラグ serena_confession）。セレナの会話 serena/confession から（本人だけ。一人一度）。"
                     "見る所は結びの教会の内陣の前（セレナは祭壇の前に立つ本物のNPC。リリアは役者で、入口から歩いてくる）。過去は 0-A 8章の"
                     "セレナの過去【補完 B17】のとおりで、足さない。エンディングの母のことばと、20日目のセレナの台詞は使わない。終わると"
                     "物語フラグ（本人・サーバー）と、クエスト「許しの鐘」。台詞は【補完】"),
        ("title", "セレナの告白"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            camera(SERENA_AT[:1] + (5.6,) + SERENA_AT[2:]),
            actor("lilia", LILIA, LILIA_IN, 90.0),
            sound("minecraft:block.amethyst_block.chime", 0.5, 0.8),
            sub("セレナ「……来てくれて、ありがとう。リリア」", 90),
            move("lilia", LILIA_AT, 80),
            look("lilia", MID),
            sub("リリア「セレナさん？ 改まって、どうしたんですか。{player}さんまで」", 110),
            sub("セレナ「十四年前のことを、話させてください。あなたのお母さま――マルグリットさんのことです」", 120),
            camera(MID),
            sub("セレナ「あの方の記憶を消したのは、ロストではありません。……わたくしです」", 120),
            sub("…………", 60),
            sub("セレナ「この教会には、つながりを一時、断ち切る禁じられた儀式が伝わっています。『忘却の秘蹟』」", 130),
            sub("セレナ「ハロルドさんを亡くして、壊れかけていたマルグリットさんに、どうか消してほしいと頼まれて……」", 130),
            sub("セレナ「わたくしは、鐘を鳴らしました」", 90),
            sub("セレナ「痛みは、消えました。けれど、ハロルドさんへの愛も、あなたのことも、一緒に消えてしまった」", 130),
            sub("セレナ「あなたが毎朝『はじめまして』と言いに来るたびに、わたくしは……言えませんでした。十四年、ずっと」", 140),
            sub("…………", 70),
            sub("リリア「……知ってました、って言えたら、かっこよかったんですけど。知りませんでした」", 120),
            sub("リリア「でも、母の部屋に来るとき、セレナさんがいつも少しだけ、泣きそうな顔をしてたのは、知ってます」", 130),
            sub("リリア「母は毎朝、わたしに『はじめまして』って言います。……それでも、毎朝、笑ってくれるんです」", 130),
            sub("リリア「母が今、苦しくないのは、セレナさんがそばにいてくれたからでもあるんですよね」", 120),
            sub("リリア「許します。……ううん、ちがうな。許すとか、それだけじゃなくて」", 110),
            sub("リリア「いっしょに、取り戻しましょう。母の記憶。セレナさんも、わたしも」", 110),
            sub("セレナ「……ありがとう、リリア」", 90),
            sound("minecraft:block.amethyst_block.resonate", 0.6, 0.9),
            sub("セレナは、白い布につつんだ古い銀の鐘を取り出した。くもって、吊り紐が切れている。", 120),
            sub("セレナ「記憶守の家に伝わる鐘です。あの日、わたくしは決めました。この鐘は、呼び戻すためだけに鳴らす、と」", 140),
            sub("セレナ「けれど、黙っていたわたくしには、鳴らせなかった。……{player}さん。この鐘の支度を、手伝ってくださいますか」",
                140),
            fade("none", "black"),
            OrderedDict([("type", "amemaru:actor_remove"), ("id", "lilia")]),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            fade("black", "none", 30),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            OrderedDict([("type", "amemaru:start_quest"), ("quest", QUEST)]),
            flags(CONFESSION, STARTED),
            flags(CONFESSION_SERVER, server=True),
        ]),
    ])
    out["forgive_bell_rung"] = OrderedDict([
        ("_comment", "クエスト「許しの鐘」を終えた人が、セレナと話したあと（鐘がもう誰かに託されているとき。RecallBellService#ceremony が"
                     "流す）。セレナが清めた鐘を一度鳴らし、余韻が光の輪になる。鐘を託した人の名前は字幕のあとのチャットで伝える。台詞は【補完】"),
        ("title", "許しの鐘"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            camera(BELL_AT),
            sub("セレナ「……支度が、ととのいました。くもりが晴れて、舌も銀に」", 100),
            sound("minecraft:block.bell.use", 0.7, 1.6),
            ring(BELL_AT, 1.2),
            sub("十四年ぶりに、古い銀の鐘が鳴った。余韻が、光の輪になって広がっていく。", 120),
            sound("minecraft:block.amethyst_block.chime", 0.7, 1.4),
            ring(BELL_AT, 2.4, 40),
            sub("セレナ「……ありがとうございます、{player}さん。この音を、ずっと忘れていました」", 120),
            sub("セレナ「鐘は、もう、ほかの方に託しました。けれど、わたくしの鈴も、また澄んで鳴るようになりました」", 130),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        ]),
    ])
    out["recall_bell_given"] = OrderedDict([
        ("_comment", "クエスト「許しの鐘」を最初に終えた人が、セレナと話したあと（23章：セレナが託す。RecallBellService#ceremony が流す）。"
                     "セレナが清めた鐘を一度鳴らし、余韻が光の輪になって広がり、鐘を手渡す。台詞は【補完】"),
        ("title", "呼び戻しの鐘"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            camera(BELL_AT),
            sub("セレナ「……支度が、ととのいました。くもりが晴れて、舌も銀に」", 100),
            sound("minecraft:block.bell.use", 0.7, 1.6),
            ring(BELL_AT, 1.2),
            sub("十四年ぶりに、古い銀の鐘が鳴った。余韻が、光の輪になって広がっていく。", 120),
            sound("minecraft:block.amethyst_block.chime", 0.7, 1.4),
            ring(BELL_AT, 2.4, 40),
            sub("セレナ「この音です。……あの日、わたくしが誓った音」", 110),
            sub("セレナ「この鐘は、呼び戻す人の手にあるべきです。わたくしの手には、もう、この鈴がありますから」", 130),
            sub("セレナ「{player}さん。どうか、この鐘を」", 90),
            sound("minecraft:block.amethyst_block.chime", 0.9, 1.1),
            sub("呼び戻しの鐘を託された。鳴らすと、癒した人のまわりに、余韻が光の輪になって残る。", 130),
            sub("セレナ「つながりは、灯りです。……その鐘で、だれかの灯りを、呼び戻してあげてください」", 120),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
        ]),
    ])
    return out


# ================================================================ 品の種類・タグ

def merge_item_types():
    path = os.path.join(REPO, "src/main/resources/amemaru/item_types.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    weapons = [w for w in d["weapons"] if w["id"] != "recall_bell"]
    weapons.append(OrderedDict([("id", "recall_bell"), ("kind", "bell_staff"), ("model", "geckolib")]))
    d["weapons"] = weapons
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_tags():
    path = os.path.join(REPO, "src/main/resources/data/amemaru/tags/items/weapons/healer.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    if "amemaru:recall_bell" not in d["values"]:
        d["values"].append("amemaru:recall_bell")
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


# ================================================================ 言葉

LANG_AFTER = OrderedDict()
LANG_AFTER["item.amemaru.emil_strike_hammer.desc"] = OrderedDict([
    ("item.amemaru.recall_bell", "呼び戻しの鐘"),
])
LANG_AFTER["tooltip.amemaru.emil_strike_hammer.skill"] = OrderedDict([
    ("tooltip.amemaru.recall_bell.unique", "ユニーク（サーバーにひとつだけ）"),
    ("tooltip.amemaru.recall_bell.crest", "刻まれた紋：記憶守の家の結び目"),
    ("tooltip.amemaru.recall_bell.holder", "託された人：%s（%s日目。セレナから）"),
])
LANG_AFTER["effect.amemaru.twin_resonance"] = OrderedDict([
    ("effect.amemaru.bell_echo", "鐘の余韻：回復した相手のまわりに、%s秒間被ダメージが%s%%減る輪ができる"),
])
LANG_AFTER["message.amemaru.twin_resonance"] = OrderedDict([
    ("message.amemaru.recall_bell.given_all", "%sが、セレナから「呼び戻しの鐘」を託された"),
    ("message.amemaru.recall_bell.given", "セレナから「呼び戻しの鐘」を託された。癒した人のまわりに、余韻が光の輪になって残る"),
    ("message.amemaru.recall_bell.taken", "古い銀の鐘は、%sに託されている"),
    ("message.amemaru.forgive_bell.not_done", "鐘の支度が、まだそろっていない（%s）"),
    ("message.amemaru.forgive_bell.not_started", "まだ、セレナから鐘の話を聞いていない"),
    ("message.amemaru.board.closed", "寄せ書きは、%s日目から受け付けます"),
    ("message.amemaru.board.written", "大結晶に、寄せ書きを刻んだ：「%s」"),
    ("message.amemaru.board.empty", "ひとことを書いてから、刻もう"),
    ("message.amemaru.board.too_long", "寄せ書きは%s字までです"),
    ("message.amemaru.board.hidden", "あなたの寄せ書きは、管理者が隠しています"),
    ("message.amemaru.board.wait", "少し待ってから、書きなおそう"),
    ("screen.amemaru.board.title", "寄せ書き ― 大結晶に一人一言"),
    ("screen.amemaru.board.hint", "決戦の日、ここに刻んだことばが「答えの光」になって流れます（%s字まで。書きなおせます）"),
    ("screen.amemaru.board.write", "刻む"),
    ("screen.amemaru.board.mine", "あなたのことば：%s"),
    ("screen.amemaru.board.mine_none", "まだ刻んでいません"),
    ("screen.amemaru.board.count", "刻まれたことば：%s"),
    ("screen.amemaru.board.closed", "寄せ書きは、%s日目から"),
    ("screen.amemaru.board.page", "%s / %s"),
    ("screen.amemaru.board.none", "まだ、だれも刻んでいません"),
    ("screen.amemaru.glow.board", "寄せ書き"),
    ("commands.amemaru.board.list", "寄せ書き %s 件（隠しているもの %s 件）"),
    ("commands.amemaru.board.line", "%s：「%s」（%s日目）%s"),
    ("commands.amemaru.board.hidden_mark", "［隠している］"),
    ("commands.amemaru.board.hide", "%sの寄せ書きを隠した"),
    ("commands.amemaru.board.show", "%sの寄せ書きを戻した"),
    ("commands.amemaru.board.none", "%sの寄せ書きはない"),
    ("commands.amemaru.board.clear", "寄せ書きを空にした"),
    ("commands.amemaru.board.wrote", "%sの寄せ書きを書いた"),
    ("commands.amemaru.board.refused", "書けなかった：%s"),
    ("commands.amemaru.recall_bell.reset", "呼び戻しの鐘の台帳を空にした"),
    ("commands.amemaru.recall_bell.status", "呼び戻しの鐘：%s"),
    ("commands.amemaru.recall_bell.nobody", "まだ誰にも託されていない"),
    ("commands.amemaru.recall_bell.holder", "%s（%s日目）"),
    ("commands.amemaru.recall_bell.given", "%sに呼び戻しの鐘を託した"),
    ("commands.amemaru.recall_bell.not_given", "託せなかった（もう託されている）"),
])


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
    for d in (equipment(), quests(), dialogues(), story(), LANG_AFTER):
        walk(d)
    for t in texts:
        if t.startswith("amemaru:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("まだ出さない言葉「%s」があります：%s" % (w, t))
    # 1吹き出し・字幕は60字まで（{player} は数えない）
    for d in list(dialogues().values()):
        for node in d["nodes"].values():
            n = len(node["text"].replace("{player}", ""))
            if n > 60:
                raise SystemExit("吹き出しが長すぎます（%d字）：%s" % (n, node["text"]))
    for d in story().values():
        for step in d["steps"]:
            if step.get("type") == "amemaru:subtitle":
                n = len(step["text"].replace("{player}", ""))
                if n > 60:
                    raise SystemExit("字幕が長すぎます（%d字）：%s" % (n, step["text"]))


def merge_lang():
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


def main():
    check_words()
    for fid, data in equipment().items():
        write(os.path.join(DEFS, "equipment", fid + ".json"), data)
    for qid, data in quests().items():
        write(os.path.join(DEFS, "quests", qid + ".json"), data)
    for name, data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", name + ".json"), data)
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events", "town", name + ".json"), data)
    merge_item_types()
    merge_tags()
    merge_lang()
    print("equipment", len(equipment()), "quests", len(quests()), "dialogues", len(dialogues()), "story", len(story()))


if __name__ == "__main__":
    main()
