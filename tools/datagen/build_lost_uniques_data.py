"""23章のユニーク装備のうち、まだなかった8つのデータ（12月7日。Phase 8 その19の3の5）。

  python3 tools/datagen/build_lost_uniques_data.py

Phase 0-A 23章（確定。見た目・効果・由来・入手・取引）：
  断ち切れぬ糸巻き（腕輪）：金色の糸が巻かれた古い糸巻きの形の腕輪。切っても糸が伸びる／結び直し：60秒に1回、15ブロック先のダウン中の
      味方をすぐに蘇生／執行者の鋏でも切れなかった、誰かと誰かをつなぐ糸／偉業：断絶の執行者の初撃破レイドで「結び直し」を一番多くした人／
      取引不可
  観測者のまなざし（杖）：星図を刻んだ水晶の杖、先端に七つの小さな光／星図展開：ボスの予兆が味方全員に0.5秒早く見える／所長の杖、
      七つの光の意味は誰も知らない（伏線5）／隠し条件：15階の観測記録7枚をすべて集め、観測所の窓の前で台座に触れる（最初の一人）／
      譲渡のみ可
  おかえりのしおり（お守り）：若草色のリボンのしおり、名簿の一頁がはさまっている／帰る場所：1日1回、パーティ全員でコネリアの大結晶の
      前へ戻れる／リリアが冒険者名簿にはさんでいたしおり／物語：7日目、記憶を失ったリリアに最初に「ただいま」と言った人／取引不可
  ポッカの五十年竿（釣り竿）：飴色に油焼けした古い竿、糸が淡く光る／呼び寄せ：16ブロック以内で釣っている全員の珍しい魚の確率↑／
      湖の主「記憶の主」を最初に釣った人／譲渡のみ可
  幸運の結び目（お守り）：七色の糸で結ばれた結び目、面がサイコロのように光る／幸運の連鎖：パーティのレアドロップ確率 元の+2%／
      カジノ「ラッキーノット」の初代支配人のお守り／隠し条件：ルーレット「0」一点賭けを1日に3回当てる（最初の一人）／譲渡のみ可
  真眼の拡大鏡（装飾師の道具）：三枚のレンズを重ねた真鍮の拡大鏡／真眼：固定（ロック）に使う留め糸が1つ減る／装飾工房の初代の鏡／
      偉業：他人からの依頼で完璧なアクセサリーを最初に仕上げた装飾師／取引不可
  古代語の眼鏡「第一頁」（頭）：エルネストが三枚重ねている眼鏡の一番古い一枚／解読：塔の隠し文字が読め、隠し部屋の場所が分かる。
      持ち主が仲間を案内すれば仲間も入れる／エルネストが40年使い続けた眼鏡／物語：古代記録を100%集めた最初の人にエルネストが贈る／
      取引不可
  虹橋の旗（背中の飾り）：風がなくてもなびく七色の旗／声援：エモートで周りの味方の移動速度が10秒間+5%／ギルドが特別な功労者に贈る旗／
      運営からの授与／譲渡のみ可

【補完】：数値（装備のステータス・お守りのメイン）・置き場所（背中の飾りは留め具の枠に着け、背中に旗が立つ）・呼び寄せの1.5倍・
声援の8ブロック・案内の12ブロック・隠し文字の文・知らせの言葉・エルネストの台詞。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DEFS, LANG, REPO, write  # noqa: E402

NG = ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "管理者権限", "まだ、そこにいたのか")


def acc(comment, slot, generation, floor, effects):
    d = OrderedDict([("_comment", comment), ("slot", slot), ("generation", generation)])
    if floor:
        d["floor"] = floor
    d["rarity"] = "unique"
    d["effects"] = effects
    return d


def eff(kind, percent, threshold=None):
    d = OrderedDict([("type", kind)])
    if threshold is not None:
        d["threshold"] = threshold
    d["percent"] = percent
    return d


ACCESSORIES = OrderedDict([
    ("unbroken_spool", acc(
        "断ち切れぬ糸巻き（Phase 0-A 23章のユニーク。腕輪。結び直し：60秒に1回、15ブロック先のダウン中の味方を、しゃがんで見つめると、すぐに"
        "起こす。偉業：断絶の執行者の初撃破レイドで、結び直しをいちばん多くした人。取引不可。equipment/UniqueGifts.farRetie・"
        "enemy/boss/Executor.giveSpool）",
        "bracelet", 3, 15, [eff("far_retie", 60, 15)])),
    ("okaeri_bookmark", acc(
        "おかえりのしおり（Phase 0-A 23章のユニーク。お守り。帰る場所：1日1回、パーティ全員でコネリアの大結晶の前へ戻れる。手に持って右クリック、"
        "着けているときは固有スキルのキー【補完】。物語：記憶を失ったリリアに、最初に「ただいま」と言った人。取引不可。"
        "equipment/UniqueGifts.homeReturn・npc/LiliaMemoryService.greet）",
        "charm", 2, 7, [eff("home_return", 1)])),
    ("lucky_knot", acc(
        "幸運の結び目（Phase 0-A 23章のユニーク。お守り。幸運の連鎖：パーティのレアドロップの確率が元の確率の+2%。隠し条件：ルーレットの"
        "「0」に一点賭けして、1日に3回当てた最初の一人。譲渡のみ可。世代は、手にしたときの章のもの【補完】。equipment/GearEffects."
        "partyRareLuck・equipment/UniqueGifts.onRouletteZero）",
        "charm", 1, 0, [eff("party_rare", 2)])),
    ("rainbow_banner", acc(
        "虹橋の旗（Phase 0-A 23章のユニーク。背中の飾り。留め具の枠に着けると、背中に七色の旗が立つ【補完】。声援：エモートで、まわりの味方の"
        "移動の速さが10秒間+5%。運営からの授与（/amemaru admin unique give rainbow_banner <人>）。譲渡のみ可。世代は、授与されたときの章の"
        "もの【補完】。social/EmoteService）",
        "clasp", 1, 0, [eff("cheer", 5, 10)])),
])


def gear(comment, slot, generation, series, level, jobs, stats, durability, binding, effects, description):
    return OrderedDict([
        ("_comment", comment), ("slot", slot), ("generation", generation), ("series", series), ("rarity", "unique"),
        ("required_level", level), ("jobs", jobs), ("stats", stats), ("fixed", True), ("durability", durability),
        ("binding", binding), ("effects", effects), ("rare", True),
        ("repair", [OrderedDict([("item", "amemaru:crystal_shard"), ("count", 3)])]),
        ("description", description),
    ])


EQUIPMENT = OrderedDict([
    ("observer_gaze", gear(
        "観測者のまなざし（Phase 0-A 23章のユニーク。杖〈ウィザード〉。星図展開：ボスの予兆が、戦っている味方みなに0.5秒早く見える"
        "〈ボスの技の溜めが0.5秒長くなる〉。隠し条件：15階の観測記録7枚をすべて集め、観測所の窓の前の台座に触れた最初の一人。譲渡のみ可。"
        "数値は15階の執行者シリーズの杖と同じくらい【補完】。equipment/StarChart・equipment/UniqueGifts.touchObservatory）",
        "weapon", 3, "23章のユニーク", 62, ["amemaru:wizard"], OrderedDict([("magic", 80), ("mp", 190)]), 1000, "none",
        [eff("star_chart", 0.5)],
        "星図を刻んだ水晶の杖。先端に、七つの小さな光が灯っている。異界観測所の所長の杖だったという。七つの光の意味は、誰も知らない。"
        "かざすと、星図が開き、ボスの次の一手が、少しだけ早く見える。")),
    ("first_page", gear(
        "古代語の眼鏡「第一頁」（Phase 0-A 23章のユニーク。頭〈どの職業でもかけられる〉。解読：塔の隠し文字が読め、隠し部屋の場所が分かる。"
        "持ち主が仲間を案内すれば仲間も入れる〈そばのパーティの仲間にも隠し部屋の光が見える〉。物語：古代記録を100%集めた最初の人に、"
        "エルネストが贈る。取引不可。数値は記録者の眼鏡〈13階〉の一段上【補完】。tower/DecipherService）",
        "head", 4, "23章のユニーク", 76, [], OrderedDict([("defense", 5), ("hp", 50), ("crit", 4)]), 620, "bound",
        [eff("decipher", 12, 64)],
        "エルネストが三枚重ねてかけている眼鏡の、いちばん古い一枚。四十年、古代語を読み続けたレンズ。かけると、石板の余白に、今まで見えなかった"
        "字が浮かび、隠し部屋のありかが、金の光になって見える。")),
])

ITEM_TYPES = {
    "weapons": [OrderedDict([("id", "observer_gaze"), ("kind", "staff"), ("model", "geckolib")])],
    "armor": [OrderedDict([("series", "first_page"), ("pieces", OrderedDict([("head", "first_page")]))])],
    "accessories": [
        OrderedDict([("id", "unbroken_spool"), ("slot", "bracelet"), ("model", "geckolib")]),
        OrderedDict([("id", "okaeri_bookmark"), ("slot", "charm"), ("model", "geckolib"), ("kind", "home_bookmark")]),
        OrderedDict([("id", "lucky_knot"), ("slot", "charm"), ("model", "geckolib")]),
        OrderedDict([("id", "rainbow_banner"), ("slot", "clasp"), ("model", "geckolib")]),
    ],
    "tools": [
        OrderedDict([("id", "pokka_rod"), ("kind", "pokka_rod"), ("stack", 1)]),
        OrderedDict([("id", "true_eye_loupe"), ("kind", "unique_tool"), ("stack", 1)]),
    ],
}

#: 石板の余白の隠し文字（古代語の眼鏡「第一頁」の解読。階・石板の題・文）。伏線は答えを決めない（0-A 15章「どれか一つで答えが決まらない」）
HIDDEN = [
    (1, "道標の石板・二", "この道標を最後に立てた者より。道は、帰る者のために残す。先へ行く者のためではない。"),
    (2, "森番の石板", "森が人を迷わせるのは、迷った者を、だれかが探しに来るように。森番は、それを知っていた。"),
    (3, "大水門の石板", "水門の鍵は三つ。ひとりでは開かぬように、わざとそう作った。"),
    (4, "歌い手の石板", "歌は七節。六節までは、だれでも歌える。七節目は、応えた者だけが知っている。"),
    (5, "守り手の石板", "門を守るのは、閉じるためではない。開く日を待つためだ。"),
    (6, "村長の掲示板", "村の名簿の最後の行は、空けておくこと。いつか戻る者のために。"),
    (7, "鏡の番人の碑", "鏡が写すのは、姿ではない。つながりの形だ。だから、ひとりで覗きこむな。"),
    (8, "鳴り石の碑", "石が鳴るのは、湖の底で、だれかが名前を呼ぶからだ。"),
    (9, "近衛の碑", "近衛の誓いの続き。「王を守れぬ日は、王の名を守れ」"),
    (10, "女王の碑", "凍らせたのは、忘れたくなかったからだ。……溶ければ、また流れる。"),
    (11, "掘削の記録板", "掘り当てたのは、結晶ではない。結晶に眠る、だれかの声だ。"),
    (12, "双つの炉の掟", "炉が二つなのは、片方が消えても、もう片方が火をつなぐため。"),
    (13, "記録庫の大扉の銘", "読まれぬ記録は、まだ書き終わっていないだけだ。"),
    (14, "第一隔壁の銘", "同期とは、同じになることではない。違うまま、同じ時を刻むことだ。"),
    (15, "観測装置の銘", "観測された灯：七。応答：一。……応えた灯の名は、ここには書かない。"),
    (16, "縁の見張り台の碑", "観測範囲外。……ここから先を記した頁は、だれかが持ち出した。"),
    (17, "噴水の銘", "花は、名前を呼ばれた数だけ咲く。呼ぶ者がいなくなっても、一度咲いた花は覚えている。"),
    (18, "創設者の像の銘", "傷つくことを、知りながら。……その下に、別の手で小さく。「それでも」"),
    (19, "四門の銘", "四つの門の先に、五つ目の門はない。門の代わりに、だれかの手がある。"),
    (20, "コアの間の銘", "最後の頁は、白紙のまま残す。書くのは、ここに来た者たちだ。"),
]

ERNESTO = OrderedDict([
    ("_comment", "古代記録（1〜19階）を100%集めた人（本人の物語フラグ story/records_complete。記録を見つけたときと、エルネストに記録を読んで"
                 "もらったときに立つ）が、まだ誰も持っていないとき（サーバーの物語フラグ unique/first_page がない）にエルネストと話す。"
                 "Phase 0-A 23章のユニーク「古代語の眼鏡『第一頁』」（物語：古代記録を100%集めた最初の人にエルネストが贈る）。"
                 "台詞は【補完】（15日目の確定の台詞「わしの四十年は、この一頁のためにあった」は使わない）"),
    ("npc", "amemaru:ernesto"),
    ("priority", 50),
    ("conditions", OrderedDict([("opening", 2), ("flags_all", ["amemaru:story/records_complete"]),
                                ("flags_none", ["amemaru:unique/first_page"])])),
    ("start", "s1"),
    ("nodes", OrderedDict([
        ("s1", OrderedDict([("expression", "excited"),
                            ("text", "{player}！　……その記録帳、ずいぶん分厚くなったのう。見せてくれんか"),
                            ("choices", [OrderedDict([("text", "全部の階の記録を集めた"), ("next", "s2")])])])),
        ("s2", OrderedDict([("expression", "happy"), ("text", "一枚残らず、か。……わしが四十年かけて、集めきれなんだものを"),
                            ("next", "s3")])),
        ("s3", OrderedDict([("text", "わしの眼鏡は、三枚重ねでな。いちばん下の、いちばん古い一枚を……おぬしに譲りたい"), ("next", "s4")])),
        ("s4", OrderedDict([("text", "「第一頁」と呼んでおる。わしが初めて古代語を読んだ日から、ずっとかけておった眼鏡じゃ"),
                            ("choices", [OrderedDict([("text", "受け取る"), ("next", "s5"),
                                                      ("actions", [OrderedDict([("type", "amemaru:unique_gift"),
                                                                                ("unique", "first_page")])])])])])),
        ("s5", OrderedDict([("expression", "happy"),
                            ("text", "これをかければ、石板の余白の隠し文字が読める。隠し部屋のありかも、光って見えるはずじゃ"),
                            ("next", "s6")])),
        ("s6", OrderedDict([("text", "……仲間を、案内してやってくれ。隠し部屋は、ひとりで見つけるより、仲間と見つけたほうが、ずっと面白いぞ")])),
    ])),
])

LANG_NEW = OrderedDict([
    ("item.amemaru.unbroken_spool", "断ち切れぬ糸巻き"),
    ("item.amemaru.unbroken_spool.effect", "結び直し：15ブロック先までのダウン中の味方を、しゃがんで見つめると、すぐに起こす（60秒に1回）"),
    ("item.amemaru.unbroken_spool.desc", "金色の糸が巻かれた、古い糸巻きの形の腕輪。切っても、糸が伸びる。執行者の鋏でも切れなかった、誰かと誰かをつなぐ糸"),
    ("item.amemaru.observer_gaze", "観測者のまなざし"),
    ("item.amemaru.okaeri_bookmark", "おかえりのしおり"),
    ("item.amemaru.okaeri_bookmark.effect", "帰る場所：1日1回、パーティ全員でコネリアの大結晶の前へ戻れる（手に持って右クリック。お守りの枠に"
                                             "着けているときは、固有スキルのキー）"),
    ("item.amemaru.okaeri_bookmark.desc", "若草色のリボンのしおり。名簿の一頁が、はさまっている。リリアが冒険者名簿にはさんでいたしおり"),
    ("item.amemaru.pokka_rod", "ポッカの五十年竿"),
    ("item.amemaru.pokka_rod.desc", "飴色に油焼けした古い竿。糸が、淡く光る。ポッカ爺が五十年、湖と一緒に使ってきた竿"),
    ("tooltip.amemaru.pokka_rod.effect", "呼び寄せ：手に持って釣っていると、16ブロック以内で釣っている全員の、珍しい魚（湖の主・記憶魚・★3）が"
                                         "1.5倍出やすい"),
    ("tooltip.amemaru.pokka_rod.trade", "譲渡のみ可（手渡しはできる。露店・フリーマーケットには出せない）"),
    ("item.amemaru.lucky_knot", "幸運の結び目"),
    ("item.amemaru.lucky_knot.effect", "幸運の連鎖：パーティ（32ブロックのうち）のレアドロップの確率が、元の確率の+2%"),
    ("item.amemaru.lucky_knot.desc", "七色の糸で結ばれた結び目。面が、サイコロのように光る。カジノ「ラッキーノット」の初代支配人のお守り"),
    ("item.amemaru.true_eye_loupe", "真眼の拡大鏡"),
    ("item.amemaru.true_eye_loupe.desc", "三枚のレンズを重ねた、真鍮の拡大鏡。装飾工房の初代の鏡"),
    ("tooltip.amemaru.true_eye_loupe.effect", "真眼：持ち物にあると、アクセサリーの固定（ロック）に使う留め糸が1つ減る（依頼で振り直すときも）"),
    ("tooltip.amemaru.true_eye_loupe.trade", "取引不可"),
    ("item.amemaru.first_page", "古代語の眼鏡「第一頁」"),
    ("item.amemaru.rainbow_banner", "虹橋の旗"),
    ("item.amemaru.rainbow_banner.effect", "声援：エモート（声援のキー）で、まわり8ブロックの味方の移動の速さ+5%（10秒）"),
    ("item.amemaru.rainbow_banner.desc", "風がなくても、なびく七色の旗。ギルドが、特別な功労者に贈る旗（留め具の枠に着けると、背中に立つ）"),
    ("tooltip.amemaru.unique_tool.unique", "ユニーク装備"),
    ("effect.amemaru.home_return", "帰る場所：1日に%s回、パーティ全員でコネリアの大結晶の前へ戻れる"),
    ("effect.amemaru.party_rare", "幸運の連鎖：パーティのレアドロップの確率が、元の確率の+%s%%"),
    ("effect.amemaru.far_retie", "結び直し：%1$sブロック先までのダウン中の味方を、しゃがんで見つめると、すぐに起こす（%2$s秒に1回）"),
    ("effect.amemaru.star_chart", "星図展開：ボスの予兆が、戦っている味方みなに%s秒早く見える"),
    ("effect.amemaru.decipher", "解読：塔の隠し文字が読め、隠し部屋のありかが%1$sブロックのうちで光って見える（%2$sブロック以内の仲間にも見える）"),
    ("effect.amemaru.cheer", "声援：エモートで、まわりの味方の移動の速さ+%2$s%%（%1$s秒）"),
    ("message.amemaru.okaeri_bookmark.given", "リリア「……あの。これ、名簿にはさんであった、しおりなんです」　若草色のリボンのしおり。はさまって"
                                              "いたのは、名簿の一頁。「誰のためにはさんでいたのか、思い出せないんですけど……あなたに、持っていて"
                                              "ほしい気がして」"),
    ("message.amemaru.okaeri_bookmark.used", "おかえりのしおりは、今日はもう使った（1日に1回）"),
    ("message.amemaru.okaeri_bookmark.cannot", "いまは戻れない（ダウン中・ボス戦の最中・物語の場面の最中は使えない）"),
    ("message.amemaru.okaeri_bookmark.no_city", "帰る街が、まだない"),
    ("message.amemaru.okaeri_bookmark.home", "%sのおかえりのしおりで、コネリアの大結晶の前へ戻った。……おかえりなさい"),
    ("message.amemaru.lucky_knot.zero", "ルーレットの「0」が当たった（今日%s回目）"),
    ("message.amemaru.lucky_knot.given", "今日%s回目の「0」。……カジノ「ラッキーノット」の支配人が、奥の金庫から七色の結び目を持ってきた。"
                                         "「初代の支配人のお守りです。『0』に三度ほほえまれた方へ、と言い残して」"),
    ("message.amemaru.true_eye_loupe.given", "装飾工房の奥から、三枚のレンズを重ねた真鍮の拡大鏡が届いた。「人の頼みで、完璧を仕上げた手に」"
                                             "――工房の初代の鏡だという"),
    ("message.amemaru.pokka_rod.given", "ポッカ爺「おう……お前さんが、記憶の主を釣ったか。わしは五十年かけて、とうとう釣れなかったんだなぁ」"
                                        "　飴色に光る古い竿が、手渡された。「この竿は、お前さんが持っていくといい。湖と一緒に五十年、"
                                        "生きてきた竿なんだなぁ」"),
    ("message.amemaru.unbroken_spool.given", "執行者の鋏が落ちたあとに、金色の糸の糸巻きが残っていた。切られても、糸が伸びる。……この戦いで"
                                             "いちばん多く結び直した手（%s回）に、糸巻きがおさまった"),
    ("message.amemaru.unbroken_spool.retie", "金色の糸が伸びて、%sを結び直した（断ち切れぬ糸巻き）"),
    ("message.amemaru.unbroken_spool.retied_by", "%sの金色の糸に結び直されて、起き上がった"),
    ("message.amemaru.unbroken_spool.cooldown", "糸巻きの糸が、まだ巻き戻っていない（あと%s秒）"),
    ("message.amemaru.observer_gaze.stars", "窓の星空の光が、%s／%s、台座に灯っている"),
    ("message.amemaru.observer_gaze.given", "七枚の観測記録を手に台座に触れると、窓の星空から、七つの光がひとつずつ降りてきた。……台座に、"
                                            "星図を刻んだ水晶の杖が残っていた"),
    ("message.amemaru.first_page.given", "エルネストから、古代語の眼鏡「第一頁」を受け取った。……石板の余白に、今まで見えなかった字が見える"),
    ("message.amemaru.rainbow_banner.given", "ギルドから、特別な功労者に贈られる「%s」が授与された。風がなくても、七色にはためいている"),
    ("message.amemaru.unique.granted", "運営から、ユニーク装備「%s」が授与された"),
    ("message.amemaru.emote.cheered", "%sの声援で、足が軽くなった（+%s%%・%s秒）"),
    ("commands.amemaru.unique.give_failed", "ユニーク装備「%s」は授与できません（もう持ち主がいるか、品のないユニークです）"),
    ("commands.amemaru.unique.given", "ユニーク装備「%s」を%sに授与しました"),
])

LANG_KEYS = OrderedDict([("key.amemaru.emote", "声援のエモート（虹橋の旗を着けていると、まわりの味方の足が速くなる）")])


def check():
    texts = list(LANG_NEW.values()) + list(LANG_KEYS.values()) + [h[2] for h in HIDDEN]
    for node in ERNESTO["nodes"].values():
        texts.append(node["text"])
    for t in texts:
        for ng in NG:
            if ng in t:
                raise SystemExit("出さない言葉「%s」があります：%s" % (ng, t))
    if any("わしの四十年は、この一頁のためにあった" in n["text"] for n in ERNESTO["nodes"].values()):
        raise SystemExit("15日目の確定の台詞は使わない")
    floors = [h[0] for h in HIDDEN]
    if sorted(set(floors)) != list(range(1, 21)):
        raise SystemExit("隠し文字は1〜20階に1つずつ")
    # 石板の題が、その階のデータにあるか
    for floor, title, _ in HIDDEN:
        with open(os.path.join(DEFS, "floors", "floor%d.json" % floor), encoding="utf-8") as fp:
            d = json.load(fp)
        titles = [t["title"] for t in d.get("route", {}).get("tablets", [])]
        if title not in titles:
            raise SystemExit("%d階に石板「%s」がありません：%s" % (floor, title, titles))


def add_item_types():
    path = os.path.join(REPO, "src/main/resources/amemaru/item_types.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    for group, entries in ITEM_TYPES.items():
        if group == "armor":
            names = {e["series"] for e in entries}
            kept = [e for e in d[group] if e["series"] not in names]
        else:
            names = {e["id"] for e in entries}
            kept = [e for e in d[group] if e["id"] not in names]
        d[group] = kept + entries
    with open(path, "w", encoding="utf-8") as fp:
        json.dump(d, fp, ensure_ascii=False, indent=2)
        fp.write("\n")


def merge_lang():
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in (("message.amemaru.zero_shard.given", LANG_NEW), ("key.amemaru.musubi", LANG_KEYS)):
            items = [(k, v) for k, v in d.items() if k not in entries]
            keys = [k for k, _ in items]
            if anchor not in keys:
                raise SystemExit("言葉の目じるしがない: " + anchor)
            i = keys.index(anchor) + 1
            d = OrderedDict(items[:i] + list(entries.items()) + items[i:])
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_tags():
    """観測者のまなざし（杖）を、ウィザードの武器のタグに足す（スキルが使える）。"""
    path = os.path.join(REPO, "src/main/resources/data/amemaru/tags/items/weapons/wizard.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    if "amemaru:observer_gaze" not in d["values"]:
        d["values"].append("amemaru:observer_gaze")
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def main():
    check()
    merge_tags()
    for name, data in ACCESSORIES.items():
        write(os.path.join(DEFS, "accessories", name + ".json"), data)
    for name, data in EQUIPMENT.items():
        write(os.path.join(DEFS, "equipment", name + ".json"), data)
    write(os.path.join(DEFS, "hidden_texts.json"), OrderedDict([
        ("_comment", "石板の余白の隠し文字（Phase 0-A 23章のユニーク「古代語の眼鏡『第一頁』」の解読【補完】。眼鏡をかけて石板を読むと、本文の"
                     "続きに出る。floor：階、tablet：石板の題〈階のデータの route.tablets の title〉、text：文。"
                     "tower/DecipherService。tools/datagen/build_lost_uniques_data.py）"),
        ("texts", [OrderedDict([("floor", f), ("tablet", t), ("text", x)]) for f, t, x in HIDDEN]),
    ]))
    write(os.path.join(DEFS, "dialogues", "ernesto", "first_page.json"), ERNESTO)
    add_item_types()
    merge_lang()
    print("accessories", len(ACCESSORIES), "equipment", len(EQUIPMENT), "hidden", len(HIDDEN), "lang", len(LANG_NEW) + len(LANG_KEYS))


if __name__ == "__main__":
    main()
