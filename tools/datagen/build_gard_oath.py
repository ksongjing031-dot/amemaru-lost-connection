"""19日目の決戦前夜のガルド（Phase 8 その18の2の3つ目。12月7日）：ガルドの依頼「団員の名前」（結晶騎士団の遺品11個の回収）と、
23章のユニーク「誓いの残り火（片手剣と盾）」のデータ（装備の定義・品の種類・タグ・クエスト・会話・言葉）。

  python3 tools/datagen/build_gard_oath.py

Phase 0-A（確定）：
  - 12章のガルド：「元・結晶騎士団長。15年前の第七次塔遠征で5階の古代守護者に挑み、ロストで団員同士が互いを認識できなくなって連携が崩れ、
    壊滅。副団長ハロルドら11人を失う」。「9日目 団員の名前を思い出せなくなる → 10日目 戻る → … → 19日目 旧団長剣を託す → 20日目
    防衛隊を率いる → エンディングで団員11人の名前を一人ずつ呼ぶ」。9日目の立ち直り「騎士団の遺品を集める個人クエスト」
  - 16章の前夜祭の NPCめぐり：「ガルド：自分の依頼をすべて終えた人に旧団長剣を託す（ユニーク装備）。『俺の仲間の名前を、もう一度呼ばせて
    くれ』」
  - 23章「誓いの残り火（片手剣と盾）」：見た目「深紅のマントの切れ端を巻いた古い騎士剣と、焦げたワタリガラスの紋章の盾」。固有スキル
    「残り火の誓い：自分のHPが30%を切ると、周りの味方のHPが少しずつ回復する」。背景「ガルドが団長だった頃の剣。15年間、鞘から抜かれ
    なかった（今のガルドはドランの剣を使う）」。入手「物語：19日目、ガルドの依頼（騎士団の遺品11個の回収）を最初にすべて終えた人に
    託される」。取引不可

まだ出さないもの：20日目の台詞（防衛隊を率いる）・エンディング（団員11人の名前を一人ずつ呼ぶ）・ほかのエンディングの言葉。
台詞と、団員の7人の名前（ハロルド・エーリク・マティアス・ヨナスのほか）・遺品の品は【補完】。こちらで決めたことは docs/phase8_town19.md。
"""
import json
import os
from collections import OrderedDict

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang")
ITEM_TYPES = os.path.join(ROOT, "src", "main", "resources", "amemaru", "item_types.json")
KNIGHT_TAG = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "tags", "items", "weapons", "knight.json")

#: 0-A の確定の言葉
GARD_LINE = "俺の仲間の名前を、もう一度呼ばせてくれ"
#: まだ出さない言葉（20日目・エンディング・ノアの正体）
NG = ["率いる", "指揮", "防衛隊", "リリア？ おかえり", "ただいま", "呼び声に、応えて", "金槌に三つ目", "消せません", "NULLの心",
      "切り離された", "NULLの一部"]
FESTIVAL = ["amemaru:ch4/festival", "amemaru:ch4/festival_done"]
STARTED = "amemaru:story/knight_names_started"
DONE = "amemaru:story/knight_names_done"
FIRST = "amemaru:story/ember_oath_first"
CANDIDATE = "amemaru:story/ember_oath_candidate"
DONE_SEEN = "amemaru:story/gard_relics_done_seen"
EVE_SEEN = "amemaru:story/gard_eve_seen"
OATH_SEEN = "amemaru:story/gard_eve_oath_seen"
LEVEL = 80

#: 結晶騎士団の11人と遺品（KnightOathService.RELICS と同じ並び）。(鍵, 名前, 品, 階, 階の名前, 説明)
RELICS = [
    ("oswald", "オスヴァルト", "冑の羽根飾り", 1, "始まりの草原",
     "結晶騎士団の冑に挿していた白い羽根飾り。根もとの金具に「オスヴァルト」と刻まれている。遠征の始まりの草原に残されていた。"),
    ("ilse", "イルゼ", "銀の髪留め", 2, "忘れられた森",
     "小さな結晶をはめた銀の髪留め。裏に「イルゼ」と刻まれている。森の古い木の根もとで、苔に埋もれていた。"),
    ("klaus", "クラウス", "外套の留め具", 3, "古代の水路",
     "騎士団の外套を留めていた金具。「クラウス」の名が刻まれ、水路の水に洗われて光っている。"),
    ("dirk", "ディルク", "革の手帳", 3, "古代の水路",
     "水を吸って波打った革の手帳。表紙の裏に「ディルク」。遠征の道のりが細かい字で書きこまれ、5階の手前で途切れている。"),
    ("jonas", "ヨナス", "角笛", 4, "崩壊した神殿",
     "合図に使った小さな角笛。吹き口に「ヨナス」と刻まれている。神殿の柱の陰に転がっていた。"),
    ("bernd", "ベルント", "肩当て", 4, "崩壊した神殿",
     "大きな鋼の肩当て。内がわに「ベルント」と刻まれている。神殿の崩れた階段の下から見つかった。"),
    ("harold", "ハロルド", "剣帯", 5, "古代守護者の祭壇",
     "副団長の剣帯。留め金の裏に「ハロルド」と刻まれている。祭壇のそばの石のすき間にはさまっていた。"),
    ("erik", "エーリク", "籠手", 5, "古代守護者の祭壇",
     "片方だけの籠手。手首の内がわに「エーリク」と刻まれている。祭壇の前の床に残っていた。"),
    ("matthias", "マティアス", "盾の欠片", 5, "古代守護者の祭壇",
     "割れた盾のひとかけら。結晶騎士団の紋の一部と、「マティアス」の名が残っている。"),
    ("cedric", "セドリック", "祈りの数珠", 5, "古代守護者の祭壇",
     "すり切れた紐に通した祈りの数珠。いちばん大きな玉に「セドリック」と刻まれている。"),
    ("anselm", "アンセルム", "剣の鍔", 5, "古代守護者の祭壇",
     "折れた剣から外れた鍔。裏に「アンセルム」の名が刻まれている。"),
]

#: 誓いの残り火の数値【補完】：23章「同じ時期のレジェンダリーより少し上（+5〜10%）」。呼び戻しの鐘と同じく、その日の工房の品
#: （光脈の導管剣・Lv76：攻撃72／光脈の門盾：防御26・HP92）の約1.12倍を Lv80 に置く（ユニークの倍率1.40）
SWORD_STATS = OrderedDict([("attack", 81)])
SHIELD_STATS = OrderedDict([("defense", 29), ("hp", 103)])
EMBER = OrderedDict([("type", "ember_oath"), ("threshold", 30), ("percent", 2)])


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
        if len(node["text"].replace("{player}", "")) > 60:
            raise SystemExit(f"{name} の吹き出しが長すぎます：{node['text']}")
    return obj


# ================================================================ 装備

def equipment():
    common = [("generation", 4), ("series", "誓いの残り火"), ("rarity", "unique"), ("required_level", LEVEL), ("jobs", ["amemaru:knight"])]
    sword = OrderedDict([("_comment", "誓いの残り火（ナイトの片手剣。Phase 0-A 23章のユニーク。19日目、ガルドの依頼「団員の名前」〈結晶騎士団の遺品11個の"
                                      "回収〉を最初にすべて終えた人に、ガルドが盾と一緒に託す。サーバーにひとつだけ。取引不可。固有スキル「残り火の誓い」は"
                                      "特殊効果 ember_oath。12月7日【補完】。tools/datagen/build_gard_oath.py）"),
                         ("slot", "weapon")] + common + [
        ("stats", SWORD_STATS), ("fixed", True), ("durability", 1100), ("binding", "bound"), ("effects", [EMBER]), ("rare", True),
        ("repair", [OrderedDict([("item", "amemaru:crystal_shard"), ("count", 3)])]),
        ("description", "深紅のマントの切れ端を巻いた、古い騎士剣。ガルドが結晶騎士団の団長だった頃の剣で、15年間、鞘から抜かれなかった。"
                        "鍔の奥で、小さな残り火がまだ消えずにいる。（23章のユニーク。サーバーにひとつだけ）")])
    shield = OrderedDict([("_comment", "誓いの残り火（ナイトの盾。剣と対の品。Phase 0-A 23章のユニーク。固有スキル「残り火の誓い」は剣と同じで、"
                                       "どちらかを持っていれば働く〈重ねても強くならない〉。12月7日【補完】。tools/datagen/build_gard_oath.py）"),
                          ("slot", "offhand")] + common + [
        ("stats", SHIELD_STATS), ("fixed", True), ("durability", 1280), ("binding", "bound"), ("effects", [EMBER]), ("rare", True),
        ("repair", [OrderedDict([("item", "amemaru:crystal_shard"), ("count", 3)])]),
        ("description", "焦げたワタリガラスの紋章の盾。結晶騎士団の団長が、15年前の第七次塔遠征で掲げていた盾。ふちの焦げあとに、"
                        "まだ温もりが残っている。（23章のユニーク。サーバーにひとつだけ）")])
    return OrderedDict([("ember_oath_sword", sword), ("ember_oath_shield", shield)])


# ================================================================ クエスト

def quests():
    objectives = []
    for key, knight, thing, floor, place, _desc in RELICS:
        objectives.append(OrderedDict([("type", "collect"), ("item", "amemaru:knight_relic_" + key), ("count", 1), ("consume", True),
                                       ("label", f"{knight}の{thing}（{floor}階・{place}）")]))
    return OrderedDict([("knight_names", OrderedDict([
        ("_comment", "ガルドの依頼「団員の名前」（Phase 0-A 12章の9日目の立ち直り「騎士団の遺品を集める個人クエスト」・23章「ガルドの依頼（騎士団の"
                     "遺品11個の回収）」）。9日目から、ガルドに話しかけると頼まれる（gard/relics_request の amemaru:knight_names）。遺品は1〜5階の"
                     "魔物を倒すと、受けている人にだけ落ちることがある（town/KnightOathService）。報告はガルドと話す。最初に終えた人に、19日目に"
                     "「誓いの残り火」を託す【補完】"),
        ("name", "団員の名前"),
        ("kind", "story"),
        ("giver", "amemaru:gard"),
        ("report", "amemaru:gard"),
        ("board", False),
        ("description", "15年前の第七次塔遠征で散った、結晶騎士団の11人。遺品には、ひとりひとりの名前が刻んである。遠征の通った1階から5階で、"
                        "11人分の遺品を探して、ガルドに届けよう。遺品は、その階の魔物を倒すと落ちることがある（名のある魔物と、階のボスからは"
                        "落ちやすい）。"),
        ("requires", OrderedDict()),
        ("objectives", objectives),
        ("rewards", OrderedDict([("knots", 2400), ("exp", 4000), ("affinity", OrderedDict([("amemaru:gard", 40)])),
                                 ("flags", [DONE])])),
        ("order", 168)]))])


# ================================================================ 会話

def node(text, nxt=None, expression=None, speaker=None, actions=None):
    n = OrderedDict()
    if speaker:
        n["speaker"] = speaker
    if expression:
        n["expression"] = expression
    n["text"] = text
    if nxt:
        n["next"] = nxt
    if actions:
        n["actions"] = actions
    return n


def chain(lines):
    """[(text, expression, speaker, actions)] を s1→s2→… の場面にする。"""
    nodes = OrderedDict()
    for k, (text, expression, speaker, actions) in enumerate(lines):
        nxt = f"s{k + 2}" if k + 1 < len(lines) else None
        nodes[f"s{k + 1}"] = node(text, nxt, expression, speaker, actions)
    return nodes


def relics_request():
    return OrderedDict([
        ("_comment", "9日目から（Phase 0-A 12章「9日目 団員の名前を思い出せなくなる」・9日目の立ち直り「騎士団の遺品を集める個人クエスト」）。"
                     "ガルドが、塔で散った11人の遺品を集めてほしいと頼む（クエスト knight_names を受ける。受けられなかったら、また頼まれる）。"
                     "台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 39),
        ("conditions", OrderedDict([("opening", 2), ("has_job", True), ("day_min", 9), ("flags_none", [STARTED])])),
        ("start", "s1"),
        ("nodes", chain([
            ("……頼みがある。聞いてくれるか", "stern", None, None),
            ("15年前、塔で散った団員は11人だ。あいつらの遺品が、まだ塔に残っているはずだ", None, None, None),
            ("冑の飾りにも、籠手にも、名前を刻ませてあった", None, None, None),
            ("俺が名前を呼べなくなっても、刻んだ名前は消えん。……だから、拾ってきてくれ", "stern", None, None),
            ("遠征の通った道だ。1階から5階。11人分、頼む", None, None, None),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:knight_names")])]),
    ])


DONE_LINES_HEAD = [
    ("……11人分、そろったか", None, None, None),
    ("ガルドは遺品をひとつずつ手に取り、刻まれた名前を、指でなぞった。声には出さない。", None, "narration", None),
    ("名前は、今は呼ばん。……全部が終わってからだ", "stern", None, None),
]


def relics_done_first():
    return OrderedDict([
        ("_comment", "ガルドの依頼「団員の名前」を最初に終えた人（18日目まで）。剣と盾は、19日目の決戦前夜に託す（gard/eve_oath）。台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 43),
        ("conditions", OrderedDict([("opening", 2), ("day_max", 18), ("flags_all", [DONE, FIRST]), ("flags_none", [DONE_SEEN])])),
        ("start", "s1"),
        ("nodes", chain(DONE_LINES_HEAD + [
            ("お前が、いちばん先だった。……渡したいものがある", None, None, None),
            ("決戦の前の晩に、取りに来い", "smile", None, None),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", [DONE_SEEN])])]),
    ])


def relics_done():
    return OrderedDict([
        ("_comment", "ガルドの依頼「団員の名前」を終えた人（一度だけ）。団員の名前は呼ばない（エンディングで、ひとりずつ呼ぶ）。台詞は【補完】"),
        ("npc", "amemaru:gard"),
        ("priority", 36),
        ("conditions", OrderedDict([("opening", 2), ("flags_all", [DONE]), ("flags_none", [DONE_SEEN])])),
        ("start", "s1"),
        ("nodes", chain(DONE_LINES_HEAD + [
            ("遺品は、ギルドの奥の棚に並べておく。……ありがとう", None, None, None),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", [DONE_SEEN])])]),
    ])


def gard_eve():
    return OrderedDict([
        ("_comment", "19日目の前夜祭の NPCめぐり（ガルド）。剣と盾を託される人でない人に（一人一度）。台詞は【補完】。20日目の役目（隊を率いる）と、"
                     "エンディング（団員の名前をひとりずつ呼ぶ）には触れない"),
        ("npc", "amemaru:gard"),
        ("priority", 52),
        ("conditions", OrderedDict([("opening", 2), ("has_job", True), ("day_min", 19), ("day_max", 19), ("flags_any", list(FESTIVAL)),
                                    ("flags_none", [EVE_SEEN, CANDIDATE])])),
        ("start", "s1"),
        ("nodes", chain([
            ("ギルドの奥。ガルドは窓辺に立って、広場の灯りを見ていた。", None, "narration", None),
            ("……来たか。15年前の前の晩は、こんなに明るくなかった", None, None, None),
            ("あの晩、俺たちは名前を呼び合わずに眠った。明日も呼べると思っていたからな", "stern", None, None),
            ("今夜は呼んでおけ。仲間の名前を。……明日の朝も、呼べるように", None, None, None),
            ("行け。祭りは、まだ続いている", "smile", None, None),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", [EVE_SEEN])])]),
    ])


def gard_eve_oath():
    return OrderedDict([
        ("_comment", "19日目の前夜祭の NPCめぐり（Phase 0-A 16章「ガルド：自分の依頼をすべて終えた人に旧団長剣を託す（ユニーク装備）。『俺の仲間の"
                     "名前を、もう一度呼ばせてくれ』」・23章「誓いの残り火」）。ガルドの依頼を最初に終えた人に、剣と盾を託す（amemaru:ember_oath）。"
                     "前夜祭の最中か、おひらきのあと（中枢の扉が開いたあとも）。台詞は【補完】（確定の言葉はそのまま）"),
        ("npc", "amemaru:gard"),
        ("priority", 53),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 19), ("day_max", 19),
                                    ("flags_any", ["amemaru:ch4/core_gate"] + list(FESTIVAL)), ("flags_all", [CANDIDATE]),
                                    ("flags_none", [OATH_SEEN])])),
        ("start", "s1"),
        ("nodes", chain([
            ("ガルドは、深紅の布に包んだ細長いものを、奥の棚から下ろした。", None, "narration", None),
            ("……11人分の遺品を、ひとつ残らず持ち帰ってくれたな", None, None, None),
            ("これは、俺が団長だった頃の剣と盾だ。15年、鞘から抜かなかった", "stern", None, None),
            ("布をほどくと、深紅のマントの切れ端を巻いた古い騎士剣と、焦げたワタリガラスの紋章の盾が現れた。", None, "narration",
             [OrderedDict([("type", "amemaru:ember_oath")])]),
            ("今の俺には、ドランの剣がある。……これは、お前が持っていけ", None, None, None),
            ("明日、これを持って行ってくれ。そして、帰ってきたら――", None, None, None),
            (GARD_LINE, "smile", None, None),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", [OATH_SEEN, EVE_SEEN])])]),
    ])


def dialogues():
    return OrderedDict([
        ("gard/relics_request", relics_request()),
        ("gard/relics_done_first", relics_done_first()),
        ("gard/relics_done", relics_done()),
        ("gard/eve", gard_eve()),
        ("gard/eve_oath", gard_eve_oath()),
    ])


# ================================================================ 品の種類・タグ・言葉

def merge_item_types():
    with open(ITEM_TYPES, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    d["weapons"] = [w for w in d["weapons"] if w["id"] != "ember_oath_sword"] + [
        OrderedDict([("id", "ember_oath_sword"), ("kind", "sword"), ("model", "geckolib")])]
    d["shields"] = [s for s in d["shields"] if s["id"] != "ember_oath_shield"] + [OrderedDict([("id", "ember_oath_shield")])]
    keys = {"knight_relic_" + r[0] for r in RELICS}
    d["materials"] = [m for m in d["materials"] if m["id"] not in keys] + [
        OrderedDict([("id", "knight_relic_" + r[0]), ("rarity", "rare")]) for r in RELICS]
    with open(ITEM_TYPES, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_tags():
    with open(KNIGHT_TAG, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    if "amemaru:ember_oath_sword" not in d["values"]:
        d["values"].append("amemaru:ember_oath_sword")
    with open(KNIGHT_TAG, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def lang():
    out = OrderedDict()
    for key, knight, thing, _floor, _place, desc in RELICS:
        out["item.amemaru.knight_relic_" + key] = f"{knight}の{thing}"
        out["item.amemaru.knight_relic_" + key + ".desc"] = desc
    out.update(OrderedDict([
        ("item.amemaru.ember_oath_sword", "誓いの残り火（片手剣）"),
        ("item.amemaru.ember_oath_shield", "誓いの残り火（盾）"),
        ("effect.amemaru.ember_oath", "残り火の誓い：自分のHPが%s%%を切ると、まわり8ブロックの味方のHPが、1秒ごとに最大HPの%s%%ずつ回復する"),
        ("tooltip.amemaru.ember_oath.holder", "ガルドから託された人：%1$s（%2$s日目）"),
        ("message.amemaru.knight_relic.dropped", "結晶騎士団の遺品が見つかった：%s"),
        ("message.amemaru.ember_oath.first", "11人分の遺品を、最初にそろえて届けた。ガルドが、決戦の前の晩に渡したいものがあるそうだ"),
        ("message.amemaru.ember_oath.first_now", "11人分の遺品を、最初にそろえて届けた"),
        ("message.amemaru.ember_oath.given", "ガルドから、旧団長の剣と盾「誓いの残り火」を託された。自分のHPが30%を切ると、まわりの味方のHPが少しずつ回復する"),
        ("message.amemaru.ember_oath.delivered", "ギルドから届け物：ガルドの旧団長の剣と盾（「誓いの残り火」を受け取った）"),
        ("message.amemaru.ember_oath.given_all", "ガルドが、%sに旧団長の剣と盾を託した"),
        ("message.amemaru.ember_oath.pending", "ガルドの剣と盾は、%sが次に来たときに届きます"),
        ("message.amemaru.ember_oath.burning", "残り火の誓い：まわりの仲間の傷が、少しずつふさがっていく"),
        ("commands.amemaru.ember_oath.holder", "誓いの残り火：%1$s（%2$s日目）"),
        ("commands.amemaru.ember_oath.nobody", "誓いの残り火：まだだれにも託していません"),
        ("commands.amemaru.ember_oath.first", "ガルドの依頼を最初に終えた人：%1$s（%2$s日目）"),
        ("commands.amemaru.ember_oath.no_first", "ガルドの依頼を終えた人は、まだいません"),
        ("commands.amemaru.ember_oath.relics", "%1$s：遺品 %2$s/%3$s"),
        ("commands.amemaru.ember_oath.given", "%sに誓いの残り火を託しました"),
        ("commands.amemaru.ember_oath.already", "誓いの残り火は、もう託しています（%s）"),
        ("commands.amemaru.ember_oath.relic", "%1$sに「%2$s」を渡しました"),
        ("commands.amemaru.ember_oath.relic_none", "%s階の遺品は、もうすべて持っています"),
        ("commands.amemaru.ember_oath.reset", "誓いの残り火の台帳（最初に終えた人と持ち主）を消しました"),
    ]))
    return out


def merge_lang():
    entries = lang()
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        d.update(entries)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def main():
    out = []
    for fid, data in equipment().items():
        out.append(write(os.path.join("equipment", fid + ".json"), data))
    for qid, data in quests().items():
        out.append(write(os.path.join("quests", qid + ".json"), data))
    for name, data in dialogues().items():
        out.append(write(os.path.join("dialogues", name + ".json"), check(name, data)))
    merge_item_types()
    merge_tags()
    merge_lang()
    for p in out:
        print(os.path.relpath(p, ROOT))


if __name__ == "__main__":
    main()
