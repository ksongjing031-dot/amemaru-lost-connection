"""19日目の決戦前夜（Phase 8 その18の2の2つ目。12月7日）：前夜祭のNPCめぐり（リリア・ドラン・セレナ・エルネスト・ノア）の会話。

  python3 tools/datagen/build_town_day19_eve.py

Phase 0-A（確定）：
  - 16章の前夜祭「NPCめぐり（決戦前夜の会話）」：リリア「明日も、ちゃんと『おかえりなさい』って言わせてくださいね」（親密度5なら母のことを
    初めて自分から話す）／ドラン：武器を研ぎながら「傷つくのが怖ぇなら、最初から打たなきゃいい。……でもオレは、また打つ」／
    セレナ「明日は、わたくしも祈ります。結界を支えるのは、街のみんなです」／エルネスト：記録帳の総まとめを語る。最後の一行がまだ
    読めない石板を見せる／ノア（中枢の扉の前）：大結晶を通して「……覚えてる？　最初に会った日のこと」（ガルドは次の組）
  - 8章のリリア：父ハロルドが5階で戦死。母マルグリットは翌年、教会の秘蹟で記憶を消し、夫と一緒に娘のことも忘れた。今も毎朝、療養所の母に
    「はじめまして」と挨拶してから仕事に行く
  - 23章「天門の羽根」：ノアが「あげる」と差し出した羽根。19日目、ノアの親密度が一番高い人（同じなら先に5に達した人）に渡す

まだ出さないもの：エンディングの言葉（マルグリット「……リリア？ おかえり」・リリアが初めて「ただいま」と言う・セレナが教会の鐘を鳴らす・
石板の最後の一行「……呼び声に、応えて」）・20日目の台詞（隊を率いる・祈りを指揮・修理を指揮）・ノアの正体。台詞は【補完】
（確定の言葉はそのまま）。こちらで決めたことは docs/phase8_town19.md。
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")

#: 0-A の確定の言葉（このとおりに使う）
LILIA_LINE = "明日も、ちゃんと『おかえりなさい』って言わせてくださいね"
DORAN_LINE = "傷つくのが怖ぇなら、最初から打たなきゃいい。……でもオレは、また打つ"
SERENA_LINE = "明日は、わたくしも祈ります。結界を支えるのは、街のみんなです"
NOA_LINE = "……覚えてる？　最初に会った日のこと"
#: まだ出さない言葉
NG = ["リリア？ おかえり", "リリア？　おかえり", "ただいま", "呼び声に、応えて", "率いる", "指揮", "金槌に三つ目", "消せません",
      "NULLの心", "切り離された", "NULLの一部"]
FESTIVAL = ["amemaru:ch4/festival", "amemaru:ch4/festival_done"]


def write(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")
    return path


def check(name, obj):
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
            raise SystemExit(f"{name} の吹き出しが長すぎます：{node['text']}")
    return obj


def eve_conditions(seen, extra=None, has_job=False):
    c = {"opening": 2}
    if has_job:
        c["has_job"] = True
    c.update({"day_min": 19, "day_max": 19, "flags_any": list(FESTIVAL), "flags_none": [seen]})
    if extra:
        c.update(extra)
    return c


def lilia_choices():
    return [
        {"text": "必ず帰ってくる", "next": "a1"},
        {"text": "リリアも、無理しないで", "next": "a2"},
    ]


def lilia_eve():
    return {
        "_comment": "19日目の前夜祭のNPCめぐり（Phase 0-A 16章「リリア『明日も、ちゃんと『おかえりなさい』って言わせてくださいね』」）。一人一度。親密度5の人には lilia/eve_mother（母のことを初めて自分から話す）。台詞は【補完】（確定の言葉はそのまま）",
        "npc": "amemaru:lilia",
        "priority": 52,
        "conditions": eve_conditions("amemaru:story/lilia_eve_seen", has_job=True),
        "start": "s1",
        "nodes": {
            "s1": {"expression": "smile", "text": "{player}さん。……前夜祭、楽しんでますか？", "next": "s2"},
            "s2": {"text": "帳場から広場を見ていたら、名簿の名前が、みんな灯りの下にいるみたいで", "next": "s3"},
            "s3": {"expression": "worried", "text": "明日は、みんな塔の上へ行ってしまうんですよね", "next": "s4"},
            "s4": {"expression": "smile", "text": LILIA_LINE, "choices": lilia_choices()},
            "a1": {"expression": "smile", "text": "……はい。約束ですよ"},
            "a2": {"text": "わたしは、ここで待つのが仕事ですから。……ふふ、ありがとうございます"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/lilia_eve_seen"]}],
    }


def lilia_eve_mother():
    return {
        "_comment": "19日目の前夜祭のNPCめぐり。リリアとの親密度が5の人には、母のことを初めて自分から話す（Phase 0-A 16章「親密度5なら母のことを初めて自分から話す」・8章「今も毎朝、療養所の母に『はじめまして』と挨拶してから仕事に行く」）。エンディングの言葉は使わない。台詞は【補完】（確定の言葉はそのまま）",
        "npc": "amemaru:lilia",
        "priority": 53,
        "conditions": eve_conditions("amemaru:story/lilia_eve_seen", {"affinity_min": 5}, has_job=True),
        "start": "s1",
        "nodes": {
            "s1": {"expression": "smile", "text": "{player}さん。……少しだけ、聞いてもらってもいいですか", "next": "s2"},
            "s2": {"text": "わたしの母は、療養所にいます。マルグリットっていいます", "next": "s3"},
            "s3": {"text": "母は、わたしのことを覚えていません。だから毎朝、『はじめまして』って挨拶してから、ここに来るんです", "next": "s4"},
            "s4": {"expression": "worried", "text": "さみしくないって言ったら、うそになります。でも、母が笑ってくれる朝は、それだけでうれしいんです", "next": "s5"},
            "s5": {"expression": "smile", "text": "……母のこと、自分から話したのは、{player}さんがはじめてです", "next": "s6"},
            "s6": {"expression": "smile", "text": LILIA_LINE, "choices": lilia_choices()},
            "a1": {"expression": "smile", "text": "……はい。約束ですよ"},
            "a2": {"text": "わたしは、ここで待つのが仕事ですから。……ふふ、ありがとうございます"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/lilia_eve_seen"]}],
    }


def doran_eve():
    return {
        "_comment": "19日目の前夜祭のNPCめぐり（Phase 0-A 16章「ドラン：武器を研ぎながら『傷つくのが怖ぇなら、最初から打たなきゃいい。……でもオレは、また打つ』」）。一人一度。20日目の「支援隊の修理を指揮」とエンディングの金槌の話は使わない。台詞は【補完】（確定の言葉はそのまま）",
        "npc": "amemaru:doran",
        "priority": 52,
        "conditions": eve_conditions("amemaru:story/doran_eve_seen"),
        "start": "s1",
        "nodes": {
            "s1": {"speaker": "narration", "text": "炉の火を落とした工房で、ドランは黙って刃を研いでいた。砥石の音だけが、夜に響いている", "next": "s2"},
            "s2": {"text": "……おう、{player}か。座れよ。明日、だれかが振るう刃だ", "next": "s3"},
            "s3": {"text": "打った鋼は、いつか欠ける。持ち主が傷つけば、オレの打った刃も一緒に傷つく", "next": "s4"},
            "s4": {"text": DORAN_LINE, "next": "s5"},
            "s5": {"text": "鉄は嘘をつかねぇ。欠けたら持って帰ってこい。何度でも打ち直してやる"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/doran_eve_seen"]}],
    }


def serena_eve():
    return {
        "_comment": "19日目の前夜祭のNPCめぐり（Phase 0-A 16章「セレナ『明日は、わたくしも祈ります。結界を支えるのは、街のみんなです』」）。一人一度。20日目の「結界を支える祈りを指揮」と、20日目・エンディングの言葉は使わない。台詞は【補完】（確定の言葉はそのまま）",
        "npc": "amemaru:serena",
        "priority": 52,
        "conditions": eve_conditions("amemaru:story/serena_eve_seen"),
        "start": "s1",
        "nodes": {
            "s1": {"text": "{player}さん。今夜は、よい夜ですね", "next": "s2"},
            "s2": {"text": "わたくしは長いあいだ、祈ることを、ゆるされない気がしていました", "next": "s3"},
            "s3": {"text": "でも、リリアが許してくれて……もう一度、祈ってみようと思えたのです", "next": "s4"},
            "s4": {"text": SERENA_LINE, "next": "s5"},
            "s5": {"text": "あなたの帰る場所が、明日もここにありますように"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/serena_eve_seen"]}],
    }


def ernesto_eve():
    return {
        "_comment": "19日目の前夜祭のNPCめぐり（Phase 0-A 16章「エルネスト：記録帳の総まとめを語る。最後の一行がまだ読めない石板を見せる」・12章「19日目 記録帳の総まとめを街の人に語る → エンディングで石板の最後の一行が読めるようになる」）。一人一度。最後の一行の中身は出さない。台詞は【補完】",
        "npc": "amemaru:ernesto",
        "priority": 52,
        "conditions": eve_conditions("amemaru:story/ernesto_eve_seen"),
        "start": "s1",
        "nodes": {
            "s1": {"text": "おお、{player}か。ちょうどよい。年寄りの話を、少し聞いていきなさい", "next": "s2"},
            "s2": {"text": "この二十日で、記録帳はずいぶん厚うなった。古代の暮らし、リンクの仕組み、ロスト、そしてNULLのこともな", "next": "s3"},
            "s3": {"text": "古代の人々は、つながりすぎて傷つき、断ちすぎて迷った。……記録帳は、そのくり返しの記録じゃよ", "next": "s4"},
            "s4": {"speaker": "narration", "text": "エルネストは、古い石板を卓に置いた。刻まれた文字のいちばん下の一行だけが、かすれて読めない", "next": "s5"},
            "s5": {"text": "この最後の一行だけは、四十年かかっても読めんのじゃ。文字が、まだ眠っておるようでな", "next": "s6"},
            "s6": {"text": "明日が過ぎれば、目を覚ますかもしれん。……そのときは、いちばんに見せてやろう"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/ernesto_eve_seen"]}],
    }


NOA_OPEN = ["amemaru:ch4/core_gate", "amemaru:ch4/festival", "amemaru:ch4/festival_done"]


def noa_conditions(candidate):
    c = {"day_min": 19, "day_max": 19, "flags_any": list(NOA_OPEN), "flags_none": ["amemaru:story/noa_eve_seen"]}
    if candidate:
        c["flags_all"] = ["amemaru:story/noa_feather_candidate"]
    else:
        c["flags_none"].append("amemaru:story/noa_feather_candidate")
    return c


def noa_nodes(feather):
    nodes = {
        "s1": {"text": "{player}。……聞こえる？", "next": "s2"},
        "s2": {"text": NOA_LINE, "choices": [
            {"text": "「迷い人？」って聞かれた", "next": "a1"},
            {"text": "名前を、一度で覚えてくれた", "next": "a2"},
        ]},
        "a1": {"text": "うん。あなたは、名前を教えてくれた", "next": "f1" if feather else "s3"},
        "a2": {"text": "うん。……わたしは、忘れないよ", "next": "f1" if feather else "s3"},
        "s3": {"text": "明日、扉の向こうで、待ってる。……ちゃんと、来てね"},
    }
    if feather:
        nodes["f1"] = {"text": "……これ、あげる", "next": "f2", "actions": [{"type": "amemaru:noa_feather"}]}
        nodes["f2"] = {"speaker": "narration", "text": "白とも灰ともつかない色の、一枚の羽根。光にかざすと、文字のような模様が浮かんだ", "next": "f3"}
        nodes["f3"] = {"text": "なくさないでね。……みんなのいる所、わかるから", "next": "s3"}
    return nodes


def noa_eve():
    return {
        "_comment": "19日目のノアの決戦前夜の言葉（Phase 0-A 16章「ノア（中枢の扉の前）：大結晶を通して『……覚えてる？　最初に会った日のこと』」）。中枢の扉の前のノアに話すか、大結晶の記憶の石に触れると（town/NoaFeatherService）。一人一度。羽根を受け取る人は noa/eve_feather。ノアの正体には触れない。台詞は【補完】（確定の言葉はそのまま）",
        "npc": "amemaru:noa",
        "priority": 52,
        "conditions": noa_conditions(False),
        "start": "s1",
        "nodes": noa_nodes(False),
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/noa_eve_seen"]}],
    }


def noa_eve_feather():
    return {
        "_comment": "19日目のノアの決戦前夜の言葉で、ノアとの親密度が一番高い人（同じなら先に5に達した人）に、ノアが「あげる」と羽根を差し出す（Phase 0-A 23章「天門の羽根」。town/NoaFeatherService の amemaru:noa_feather）。羽根の素材には触れない（伏線3）。台詞は【補完】（確定の言葉はそのまま）",
        "npc": "amemaru:noa",
        "priority": 53,
        "conditions": noa_conditions(True),
        "start": "s1",
        "nodes": noa_nodes(True),
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/noa_eve_seen"]}],
    }


def main():
    out = []
    for rel, make in (("dialogues/lilia/eve.json", lilia_eve), ("dialogues/lilia/eve_mother.json", lilia_eve_mother),
                      ("dialogues/doran/eve.json", doran_eve), ("dialogues/serena/eve.json", serena_eve),
                      ("dialogues/ernesto/eve.json", ernesto_eve), ("dialogues/noa/eve.json", noa_eve),
                      ("dialogues/noa/eve_feather.json", noa_eve_feather)):
        out.append(write(rel, check(rel, make())))
    for p in out:
        print(os.path.relpath(p, ROOT))


if __name__ == "__main__":
    main()
