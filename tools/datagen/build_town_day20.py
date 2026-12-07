"""20日目の街のできごと（Phase 8 その19の6。12月8日）：決戦の朝のNPCめぐりと、最終決戦の間の持ち場の会話。

  python3 tools/datagen/build_town_day20.py

Phase 0-A（確定）：
  - 8章の「20日間での変化」の20日目：リリア「支援隊を率いる」／ガルド「防衛隊を率いる」／ドラン「支援隊の修理を指揮」／
    セレナ「結界を支える祈りを指揮」／ノア「NULLに語りかける」（決戦の問いかけのあと。その19の2の2で作った）
  - 17章の役割：本隊・防衛隊・支援隊（工房・教会・料理屋で補給・修理・祈り）。「役割は前夜祭で登録し、途中で入れ替えられる
    （倒れた本隊の人が支援隊へ移る、など）」
  - 8章の口ぐせ：リリア「おかえりなさい！」・ガルド「生きて戻れ。それが命令だ」・ドラン「鉄は嘘をつかねぇ」・セレナ「つながりは、
    灯りです」・エルネスト「実に、実に興味深い！」・ポッカ爺「魚は、待てる人のとこに来るんだなぁ」・ジゼル「さあ、運命の輪を
    回しましょう」・バルド「……行くのか」
  - 11章の日ごとの表（20日目）：最終決戦（管理者が開始）とエンディング／エピローグの街／全員参加

書き出すもの：
  - dialogues/<人>/day20.json：決戦の朝（20日目、決戦が始まる前）の会話。一人一度（本人の物語フラグ）。リリア・ガルド・ドラン・
    セレナ・エルネスト・バルド・ペトラ・ポッカ・ジゼル・ユノ・扉の前のノア。店や窓口のある人は、そのまま店や窓口も開ける
  - dialogues/<人>/battle.json：最終決戦の間（決戦が始まってから、結びまで）の、持ち場の会話。何度でも。ガルド（防衛隊に加わる）・
    リリア（支援隊に加わる。ギルドの窓口も）・ドラン（身につけている装備を、ただで直す〈amemaru:battle_repair〉）・セレナ（祈りを
    手伝う＝支援隊に加わる）
  - dialogues/yuno/world_wish.json：エンディングのあと、世界の祈願（20階の祈願）のこと（一人一度）
  - progression/days.json の20日目の一言（日が進んだときに、全員に）

まだ出さないもの：エンディングの言葉（マルグリット「……リリア？ おかえり」・リリアの「ただいま」・ガルドが団員11人の名前を呼ぶ・
ドランの金槌の三つ目の名前・セレナが鐘を鳴らす・石板の最後の一行「……呼び声に、応えて」・リンク・コアの最後の台詞・ノアの「またね」・
「この先は、まだ誰も知らない」）・決戦の問いかけの段階の台詞（セレナ「消せません。……痛みを消せば、愛も消えるのです」・NULL との対話）・
ノアの正体。台詞は【補完】（確定の言葉と口ぐせはそのまま）。こちらで決めたことは docs/phase8_town20.md。
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")

#: サーバーの物語の印
STARTED = "amemaru:ch4/finale_started"
MUSUBI = "amemaru:ch4/finale_musubi"
ENDING = "amemaru:ch4/ending_done"
EPILOGUE = "amemaru:ch4/epilogue"
#: まだ出さない言葉（エンディング・問いかけの段階・ノアの正体）
NG = ["リリア？", "ただいま", "呼び声に、応えて", "金槌に三つ目", "三つ目の名前", "一人ずつ呼", "ひとりずつ呼", "十一人", "11人", "鐘を鳴ら",
      "またね", "まだ誰も知らない", "役目は終わりました", "取り戻すでしょう", "消せません", "痛みを消せば", "理解できません",
      "守りたかった", "見届け", "NULLの心", "切り離された", "NULLの一部"]
#: 20日目の一言（日が進んだとき）
DAY20_ANNOUNCE = "20日目の朝。大結晶が、いつもより強く脈打っている。……今日、塔の頂で、すべてが決まる"


def write(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")
    return path


def expressions(npc):
    """そのNPCの表情（npcs/<人>.json の expressions。ない表情は、顔の絵がない）。"""
    with open(os.path.join(DATA, "npcs", npc.split(":")[1] + ".json"), encoding="utf-8") as f:
        return set(json.load(f).get("expressions", []))


def check(name, obj):
    have = expressions(obj["npc"])
    for key, n in obj["nodes"].items():
        if n.get("expression") and n["expression"] not in have:
            raise SystemExit(f"{name} の {key}：{obj['npc']} に表情「{n['expression']}」がありません（{sorted(have)}）")
    texts = []
    for node in obj["nodes"].values():
        texts.append(node["text"])
        texts.extend(c["text"] for c in node.get("choices", []))
    joined = "\n".join(texts)
    for word in NG:
        if word in joined:
            raise SystemExit(f"{name} に、まだ出さない言葉「{word}」があります")
    for node in obj["nodes"].values():
        if len(node["text"]) > 60:
            raise SystemExit(f"{name} の吹き出しが長すぎます（{len(node['text'])}字）：{node['text']}")
        for c in node.get("choices", []):
            if len(c["text"]) > 24:
                raise SystemExit(f"{name} の選ぶ言葉が長すぎます：{c['text']}")
    return obj


def seen_flag(npc):
    return "amemaru:story/%s_day20_seen" % npc


def mark(npc):
    return [{"type": "amemaru:set_flags", "add": [seen_flag(npc)]}]


def morning(npc, comment, nodes, start="s1", has_job=False, extra=None, priority=51):
    """決戦の朝の会話（20日目・決戦が始まる前・一人一度）。優先度は51：その人のふだんの物語の会話より先。前夜祭の会話（52）よりは後
    （テストモードの管理者は日の範囲を見ないので、19日目には前夜祭の会話が先に出る）。"""
    c = {"opening": 2}
    if has_job:
        c["has_job"] = True
    c.update({"day_min": 20, "flags_none": [STARTED, ENDING, EPILOGUE, seen_flag(npc)]})
    if extra:
        c.update(extra)
    return {"_comment": comment, "npc": "amemaru:" + npc, "priority": priority, "conditions": c, "start": start,
            "nodes": nodes, "end_actions": mark(npc)}


def battle(npc, comment, nodes, start="s1", priority=51):
    """最終決戦の間（決戦が始まってから、結びまで）の、持ち場の会話。何度でも。優先度は51：まだ見ていない物語の会話や、
    ふたつ星の剣の待ちの会話（ドラン 44〜50）より先に、持ち場の話が出る（物語の会話は、決戦のあとに出る）。"""
    return {"_comment": comment, "npc": "amemaru:" + npc, "priority": priority,
            "conditions": {"opening": 2, "flags_all": [STARTED], "flags_none": [MUSUBI, ENDING, EPILOGUE]},
            "start": start, "nodes": nodes}


def node(text, nxt=None, expression=None, choices=None, speaker=None):
    n = {}
    if speaker:
        n["speaker"] = speaker
    if expression:
        n["expression"] = expression
    n["text"] = text
    if nxt:
        n["next"] = nxt
    if choices:
        n["choices"] = choices
    return n


def choice(text, nxt, actions=None):
    c = {"text": text, "next": nxt}
    if actions:
        c["actions"] = actions
    return c


def role(r):
    return [{"type": "amemaru:battle_roster", "role": r}]


# ================================================================ 決戦の朝

def lilia_day20():
    return morning("lilia", "20日目の朝のリリア（Phase 0-A 8章「20日目 支援隊を率いる」）。一人一度。補給結晶・工房・教会の三つの持ち場と、"
                   "19日目のガルドの演説「前に立つ者だけが、戦うのではない」を受ける。台詞は【補完】。エンディングの「ただいま」には触れない", {
        "s1": node("{player}さん、おかえりなさい！……今日は、朝いちばんに言いたくて", "s2", "smile"),
        "s2": node("今日は、わたしが支援隊を率います。マスターに、任されたんです", "s3"),
        "s3": node("補給結晶から前線へ運んで、工房ではドランさんが直して、教会ではセレナさんが祈ります", "s4"),
        "s4": node("前に立つ人だけが戦うんじゃないって、マスターも言ってましたよね", expression="worried", choices=[
            choice("支援隊を、頼りにしてる", "a1"), choice("リリアも、無理しないで", "a2")]),
        "a1": node("はい！ 一皿だって一本の薬だって、途切れさせません", "s5", "smile"),
        "a2": node("わたしは街にいますから。……今日は、わたしが心配する番です", "s5"),
        "s5": node("帰ってきたら、また『おかえりなさい』を言わせてくださいね", expression="smile"),
    }, has_job=True)


def gard_day20():
    return morning("gard", "20日目の朝のガルド（Phase 0-A 8章「20日目 防衛隊を率いる」・口ぐせ「生きて戻れ。それが命令だ」）。一人一度。"
                   "15年前の第七次遠征（自分が前に出た）と、今日（街に残って、帰る場所を守る）を重ねる。「名前を呼べ」は19日目の演説"
                   "（「生きて戻れ。そして、戻ったら、互いの名前を呼べ」）を受ける。台詞は【補完】。エンディング（団員11人の名前を呼ぶ）には触れない", {
        "n0": node("ギルドの入口。ガルドは深紅のマントの留め具を、締めなおしていた。", "s1", speaker="narration"),
        "s1": node("……{player}か。今日、俺はこの街に残る", "s2"),
        "s2": node("防衛隊は、俺が率いる。大結晶には、指一本触れさせん", "s3", "stern"),
        "s3": node("十五年前は、俺が前に出て、帰る場所を誰かに任せた", "s4"),
        "s4": node("今日は逆だ。前に出る者が帰ってくる場所を、俺が守る", choices=[
            choice("必ず戻ります", "a1"), choice("街を頼みます", "a2")]),
        "a1": node("当然だ。……戻ったら、名前を呼べ。俺も、お前の名を呼ぶ", "s5"),
        "a2": node("……任せろ。お前は、前だけ見ていろ", "s5"),
        "s5": node("生きて戻れ。それが命令だ", expression="stern"),
    }, start="n0", has_job=True)


def doran_day20():
    return morning("doran", "20日目の朝のドラン（Phase 0-A 8章「20日目 支援隊の修理を指揮」・口ぐせ「鉄は嘘をつかねぇ」）。一人一度。"
                   "修理は炉の前と作業庭で（docs/map_style.md）。決戦の間は、ほかの人の装備を直すと CP が2倍（town.BattleDayService）。"
                   "台詞は【補完】。エンディングの金槌には触れない", {
        "n0": node("工房の炉が、夜明け前から赤く燃えていた。", "s1", speaker="narration"),
        "s1": node("おう、{player}。朝っぱらから炉に火を入れといたぜ", "s2", "grin"),
        "s2": node("今日の修理は、オレが仕切る。職人どもを、炉の前と作業庭に並べてな", "s3"),
        "s3": node("傷んだ得物は、戦いの合間でも持ってこい。……全部、直してやる", "s4"),
        "s4": node("職人の連中にも言っとけ。今日、人の得物を直した手は、いつもの倍、街の力になる", choices=[
            choice("頼りにしてる", "a1"), choice("ドランも、無理しないで", "a2")]),
        "a1": node("へっ。鉄は嘘をつかねぇ。オレの腕もな", "s5", "grin"),
        "a2": node("無理しねぇ鍛冶屋なんざ、鍛冶屋じゃねぇよ", "s5"),
        "s5": node("行ってこい。……折れたら、また打ちなおしてやる"),
    }, start="n0")


def serena_day20():
    return morning("serena", "20日目の朝のセレナ（Phase 0-A 8章「20日目 結界を支える祈りを指揮」・口ぐせ「つながりは、灯りです」）。一人一度。"
                   "教会の祈り（礼拝堂で4人で満ち、零化の波を和らげる。その19の2）。17日目の告白のあとの「もう、逃げません」。台詞は【補完】。"
                   "問いかけの段階の言葉と、エンディングの鐘には触れない", {
        "n0": node("教会の礼拝堂。セレナは、祭壇の灯をひとつずつともしていた。", "s1", speaker="narration"),
        "s1": node("おはようございます、{player}さん。……眠れましたか", "s2"),
        "s2": node("今日は、わたくしが教会で祈りをまとめます。結界を支える祈りです", "s3"),
        "s3": node("白い波が大結晶を打つとき、ここで四人が祈れば、波はずいぶん和らぎます", "s4"),
        "s4": node("手の空いた方がいたら、どうか教会へ。わたくしが、皆さんの祈りをつなぎます", choices=[
            choice("セレナも、気をつけて", "a1"), choice("祈れる人を探しておく", "a2")]),
        "a1": node("……ありがとうございます。わたくしは、もう、逃げません", "s5", "smile"),
        "a2": node("助かります。祈りは、数が力になりますから", "s5"),
        "s5": node("つながりは、灯りです。……いってらっしゃい", expression="smile"),
    }, start="n0")


def ernesto_day20():
    return morning("ernesto", "20日目の朝のエルネスト（0-A に20日目の変化はない【補完】）。一人一度。記録帳の最後の頁を空けて待つ。石板の最後の"
                   "一行は、まだ読めない（エンディングで読めるようになる。伏線1）。口ぐせ「実に、実に興味深い！」", {
        "s1": node("おお、{player}！ 今日という日を、わしは一字も書きもらさんぞ", "s2", "excited"),
        "s2": node("記録帳の最後の頁は、空けてある。君たちが今日、なにを選ぶのかを書くためにのう", "s3"),
        "s3": node("石板の最後の一行は……まだ読めん。三十年、あと一歩で止まったままじゃ", "s4", "worried"),
        "s4": node("じゃが、今朝はなぜか、石板がほんのりあたたかい。……あくまで、わしの気のせいじゃがのう", "s5"),
        "s5": node("実に、実に興味深い一日になるぞ。……必ず、続きを聞かせておくれ", expression="excited"),
    })


def bard_day20():
    return morning("bard", "20日目の朝の門番バルド（第七次遠征の数少ない生き残り・ガルドの元部下・無口。口ぐせ「……行くのか」）。一人一度。"
                   "15年前は団長と門をくぐり、今日は団長が街に残る【補完】。行くと答えると、行く階を選ぶ画面を開く（いつもの会話と同じ）", {
        "s1": node("……来たか", "s2"),
        "s2": node("十五年前、俺は団長と、この門をくぐった。……帰ってきたのは、わずかだった", "s3"),
        "s3": node("今日、団長は街に残る。俺は、この門を開けておく", "s4"),
        "s4": node("……行くのか", choices=[
            choice("行く", "end", [{"type": "amemaru:open_floor_select"}]),
            choice("まだ準備がある", "a2")]),
        "a2": node("……そうか。準備のできた者から、行け"),
    })


def petra_day20():
    return morning("petra", "20日目の朝のペトラ（料理人。ポッカ爺から魚を仕入れる。「〜ですね」）。一人一度。前夜祭の決戦の料理（食べたときから"
                   "45分）と、決戦の間は補給結晶から前線へ送ること【補完】。店も開ける", {
        "s1": node("{player}さん、おはようございます。今朝は早くから、厨房に火を入れてますね", "s2", "laugh"),
        "s2": node("昨夜の決戦の料理、ちゃんと持ってますか？ 食べたときから45分ですよ", "s3"),
        "s3": node("戦いの間は、ここで作った料理を、リリアさんの補給結晶から前線へ送ります", "s4"),
        "s4": node("ポッカ爺さんの魚、いちばんいいのを残してあります。……帰ってきたら、食べてくださいね", expression="laugh", choices=[
            choice("店を見る", "end", [{"type": "amemaru:open_restaurant"}]),
            choice("またあとで", "end")]),
    }, extra={"flags_all": ["amemaru:project/restaurant"]})


def pokka_day20():
    return morning("pokka", "20日目の朝のポッカ爺（釣り堀の主人。「〜だなぁ」。口ぐせ「魚は、待てる人のとこに来るんだなぁ」）。一人一度【補完】。"
                   "釣り具屋も開ける", {
        "s1": node("おお、{player}。今朝はなぁ、魚がやけに静かなんだなぁ", "s2", "laugh"),
        "s2": node("ペトラ嬢ちゃんに、いちばんいい魚を渡しておいたんだなぁ", "s3"),
        "s3": node("わしは戦えんが、竿を握って待つのは得意なんだなぁ", "s4"),
        "s4": node("魚は、待てる人のとこに来るんだなぁ。……わしは、あんたらを待っとるよ", expression="laugh", choices=[
            choice("釣り具屋を見る", "end", [{"type": "amemaru:open_fishing"}]),
            choice("またあとで", "end")]),
    })


def gisele_day20():
    return morning("gisele", "20日目の朝のジゼル（カジノ支配人。勝っても負けても笑う人が好き。街の噂の出どころ。口ぐせ「さあ、運命の輪を"
                   "回しましょう」）。一人一度【補完】。カジノも開ける", {
        "s1": node("あら、{player}。今日はさすがに、賭けにくる顔じゃないわね", "s2", "laugh"),
        "s2": node("街じゅう、噂でもちきりよ。……みんな、あなたたちの話ばかり", "s3"),
        "s3": node("勝っても負けても笑う人が、わたしは好き。でも今日は、勝って笑って帰ってきて", "s4"),
        "s4": node("さあ、運命の輪を回しましょう。……今日だけは、あなたたちの手で", expression="laugh", choices=[
            choice("カジノを見る", "end", [{"type": "amemaru:open_casino"}]),
            choice("またあとで", "end")]),
    })


def yuno_day20():
    return morning("yuno", "20日目の朝の祈願所の巫女ユノ（【補完】の人）。一人一度。祈願所も、今日は祈りの場。祈願も開ける", {
        "s1": node("おはようございます。今日は、祈願所も祈りの場です", "s2"),
        "s2": node("教会では、セレナさまが祈りをまとめるそうです。わたしも、ここで祈ります", "s3"),
        "s3": node("塔の主たちの記憶も、きっと、あなたたちの背中を押してくれます", expression="smile", choices=[
            choice("祈願する", "end", [{"type": "amemaru:open_gacha"}]),
            choice("いってきます", "a1")]),
        "a1": node("……どうか、ご無事で", expression="smile"),
    })


def noa_gate_day20():
    return morning("noa_gate", "20日目の朝、中枢の扉の前のノア（19日目から扉を支えに残っている。0-A 8章「20日目 NULLに語りかける」は"
                   "決戦の問いかけのあと〈その19の2の2〉）。一人一度。正体には触れない。エンディングの「またね」は使わない【補完】", {
        "s1": node("……来たね、{player}", "s2"),
        "s2": node("扉の向こうで、白い静けさが待ってる", "s3"),
        "s3": node("でも、今日は、ひとりで行くんじゃないよ", choices=[
            choice("ノアは？", "a1"), choice("行ってくる", "s4")]),
        "a1": node("わたしも、あとから行く。……みんなの声、ちゃんと聞いていたいから", "s4"),
        "s4": node("……いってらっしゃい", expression="smile"),
    }, priority=45)


# ================================================================ 最終決戦の間（持ち場）

def gard_battle():
    return battle("gard", "最終決戦の間のガルド（大結晶の西の持ち場で、防衛隊を率いる。Phase 0-A 8章・17章「役割は途中で入れ替えられる」）。何度でも。"
                  "防衛隊に加わる・本隊に戻る・防衛の戦い方。{battle_role} は今の役割。台詞は【補完】", {
        "s1": node("{player}。……持ち場はどうした（今：{battle_role}）", expression="stern", choices=[
            choice("防衛隊に加わる", "d1", role("defense")),
            choice("防衛の戦い方を聞く", "t1"),
            choice("本隊に戻る", "m1", role("main")),
            choice("なんでもない", "bye")]),
        "d1": node("いい顔だ。北の門で止めろ。柱が折れたら、しゃがんで光を注げ"),
        "t1": node("白の軍勢は、大結晶を狙ってくる。柱を守り、灯を消させるな", "t2"),
        "t2": node("白い大旗が上がったら、旗手を落とせ。……軍勢が崩れる"),
        "m1": node("前を頼む。……生きて戻れ。それが命令だ", expression="stern"),
        "bye": node("……行け"),
    })


def lilia_battle():
    return battle("lilia", "最終決戦の間のリリア（補給結晶のそばの持ち場で、支援隊を率いる。Phase 0-A 8章・17章「倒れた本隊の人が支援隊へ"
                   "移る」）。何度でも。支援隊に加わる・支援隊の仕事・ギルドの窓口。{battle_role} は今の役割。優先度は49（職業がまだの人には、"
                   "職業選び〈50〉が先）。台詞は【補完】", {
        "s1": node("{player}さん、おかえりなさい！ 支援隊は、ここです（今：{battle_role}）", expression="smile", choices=[
            choice("支援隊に加わる", "j1", role("support")),
            choice("支援隊の仕事を聞く", "t1"),
            choice("ギルドの窓口を見たい", "end", [{"type": "amemaru:open_guild", "tab": "quests"}]),
            choice("なんでもない", "bye")]),
        "j1": node("ありがとうございます！ まずは、料理や薬を補給結晶へ", expression="smile"),
        "t1": node("料理や薬、修理の道具を手に持って補給結晶にふれると、前線の補給箱へ届きます", "t2"),
        "t2": node("工房ではドランさんが直して、教会ではセレナさんが祈りをまとめています", "t3"),
        "t3": node("倒れた人も、ここからまた支えられます。……持ち場は、途中で変えていいんです"),
        "bye": node("はい。……どうか、気をつけて"),
    }, priority=49)


def doran_battle():
    return battle("doran", "最終決戦の間のドラン（工房で、支援隊の修理を指揮。Phase 0-A 8章）。何度でも。身につけている装備を、ただで直す"
                   "（amemaru:battle_repair。ひとり10分に1回。結果はチャットに）・修理の段取り。台詞は【補完】", {
        "s1": node("おう、{player}。得物の具合はどうだ", choices=[
            choice("装備を直してもらう", "r1", [{"type": "amemaru:battle_repair"}]),
            choice("修理の段取りを聞く", "t1"),
            choice("なんでもない", "bye")]),
        "r1": node("……どれ、見せてみろ"),
        "t1": node("傷んだ得物は、オレがただで直してやる。ひとり十分に一度だ", "t2"),
        "t2": node("職人の連中は、人の得物を直してやれ。今日は、いつもの倍、街の力になる", "t3"),
        "t3": node("前線の連中には、修理の道具を補給結晶から送ってやれ"),
        "bye": node("鉄は嘘をつかねぇ。……行ってこい"),
    })


def serena_battle():
    return battle("serena", "最終決戦の間のセレナ（教会で、結界を支える祈りを指揮。Phase 0-A 8章）。何度でも。祈りを手伝う（支援隊に加わる）・"
                   "祈り方（礼拝堂でしゃがむ。4人で満ちる。その19の2）。台詞は【補完】", {
        "s1": node("{player}さん。……白い波が来るたびに、皆さんの祈りが結界を支えています", choices=[
            choice("祈りを手伝う（支援隊）", "p1", role("support")),
            choice("祈り方を聞く", "t1"),
            choice("なんでもない", "bye")]),
        "p1": node("ありがとうございます。礼拝堂で、膝をついて祈ってください", expression="smile"),
        "t1": node("礼拝堂の中で、しゃがんで祈ってください。四人そろえば、祈りが満ちます", "t2"),
        "t2": node("祈りが満ちていれば、白い波はずいぶん和らぎます。大結晶も、少しずつ戻ります"),
        "bye": node("つながりは、灯りです。……どうか、ご無事で"),
    })


# ================================================================ エンディングのあと

def yuno_world_wish():
    flag = "amemaru:story/yuno_world_wish_seen"
    return {
        "_comment": "エンディングのあとの祈願所の巫女ユノ（12月8日：20階の祈願「世界の祈願」のこと。札はエピローグで10枚届き、そのあとは"
                    "16〜19階のボスを2回目から倒すと出る。docs/gear/gacha_f20.md）。エピローグの台詞のあと、一人一度。台詞は【補完】",
        "npc": "amemaru:yuno",
        "priority": 28,
        "conditions": {"flags_all": [ENDING], "flags_none": [flag]},
        "start": "s1",
        "nodes": {
            "s1": node("世界の祈願が、ひらきました。再び灯ったリンク・コアの記憶です", "s2", "smile"),
            "s2": node("祈願札は、エピローグを迎えた方みなに、十枚ずつ届いています", "s3"),
            "s3": node("そのあとは、十六階から十九階の主を、もう一度倒すと手に入ります", choices=[
                choice("祈願する", "end", [{"type": "amemaru:open_gacha"}]),
                choice("またあとで", "end")]),
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": [flag]}],
    }


#: town.BattleDayService の言葉（ドランの修理・役割の入れ替えの知らせ）
LANG = {
    "message.amemaru.battle_repair.closed": "決戦が始まったら、ただで直してやる。……今は、いつもの修理だ",
    "message.amemaru.battle_repair.wait": "さっき直したばかりだろうが。あと%s分、もたせろ",
    "message.amemaru.battle_repair.none": "……どこも傷んじゃいねぇよ。行ってこい",
    "message.amemaru.battle_repair.done": "……よし。こいつで、もうひと暴れできる",
    "message.amemaru.battle_repair.count": "ドランが、身につけている装備を%s点直した（決戦の間は、ただ。次は%s分後から）",
    "message.amemaru.battle_day.respawn": "役割は、途中で変えられる：支援隊なら補給結晶のそばのリリアに、防衛隊なら大結晶の西のガルドに話す",
}


def merge_lang():
    paths = []
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang", name)
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        data.update(LANG)
        with open(path, "w", encoding="utf-8") as f:
            f.write(json.dumps(data, ensure_ascii=False, indent=2) + "\n")
        paths.append(path)
    return paths


def days_announce():
    path = os.path.join(DATA, "progression", "days.json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    data["days"]["20"]["announce"] = DAY20_ANNOUNCE
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + "\n")
    return path


def main():
    out = []
    for rel, make in (("dialogues/lilia/day20.json", lilia_day20), ("dialogues/gard/day20.json", gard_day20),
                      ("dialogues/doran/day20.json", doran_day20), ("dialogues/serena/day20.json", serena_day20),
                      ("dialogues/ernesto/day20.json", ernesto_day20), ("dialogues/bard/day20.json", bard_day20),
                      ("dialogues/petra/day20.json", petra_day20), ("dialogues/pokka/day20.json", pokka_day20),
                      ("dialogues/gisele/day20.json", gisele_day20), ("dialogues/yuno/day20.json", yuno_day20),
                      ("dialogues/noa_gate/day20.json", noa_gate_day20),
                      ("dialogues/gard/battle.json", gard_battle), ("dialogues/lilia/battle.json", lilia_battle),
                      ("dialogues/doran/battle.json", doran_battle), ("dialogues/serena/battle.json", serena_battle),
                      ("dialogues/yuno/world_wish.json", yuno_world_wish)):
        out.append(write(rel, check(rel, make())))
    out.append(days_announce())
    out.extend(merge_lang())
    for p in out:
        print(os.path.relpath(p, ROOT))


if __name__ == "__main__":
    main()
