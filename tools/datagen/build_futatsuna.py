"""14日目の剣の仕上げ（Phase 8 その13の2。12月1日）：ドランと武器職人の「二人打ち」・結び打ちの剣「ふたつ名」（6つの形）・
鍛冶の金槌「エミルの一打」のデータ（装備の定義・品の種類・会話・物語の場面・言葉）。

  python3 tools/datagen/build_futatsuna.py

Phase 0-A（確定）：
  - 8章のドラン：「14日目 武器職人のプレイヤーと二人打ちで剣を完成」。ドランが打ち、エミルが魔力の回路を彫る「二人打ち」。
    彼がもう一度「相棒」を持つこと（プレイヤーとの二人打ち）が、テーマへの答えの一つになる
  - 9章の14階：「ドランと武器職人のプレイヤーが剣を完成させる」
  - 23章のユニーク：結び打ちの剣「ふたつ名」（武器。受け取る人の職業に合わせて6つの形のどれかで打ち上がる。黒鉄と銀の二色の鋼を
    編んだ刃。二つの名前〈ドランとエミル〉が刻まれる。固有スキル「双打」：持ち主と別の味方が1秒以内に同じ敵を攻撃すると、共鳴の
    追撃が起きる。入手：ドランの「二人打ち」クエストを最初に終えた武器職人が打ち、自分以外の誰かに贈る〈贈られた人が持ち主〉。
    取引：譲渡のみ可〈最初の一回だけ〉）
  - 23章のユニーク：鍛冶の金槌「エミルの一打」（武器職人の道具。二つの名前が刻まれた小ぶりの金槌。打つたびに青い火花。固有スキル
    「名工の一打」：作る武器の「大成功」の確率が上がる。入手：上の剣を打った武器職人本人が受け取る。取引不可）

こちらで決めたこと【補完】は docs/phase8_sword.md。言葉の決まり（14日目までは「召喚」「呼ばれた」「選ばれた」〈「呼」の字も〉、
17日目までは「最終断絶」を出さない）を、書き出す前に確かめる。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DEFS, LANG, REPO, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

NG_WORDS = ("召喚", "呼", "選ばれた", "最終断絶", "NULLの心", "切り離された")
READY = "amemaru:ch3/twin_strike_ready"
DONE = "amemaru:ch3/twin_strike_done"
FORGED = "amemaru:ch3/futatsuna_forged"
SWORD_SEEN = "amemaru:story/doran_sword_seen"
LEVEL = 56

#: (形のID, 職業, 品の種類 kind, 形の名前, 数値, 説明)
#: 数値【補完】：同じ時期のレジェンダリーより少し上（23章「+5〜10%」）。13階の工房の品（白磁・Lv52）の約1.12倍を、14階の Lv56 に置く
#: （祈願の★5〈その階の工房の品の約1.06倍〉より少し上。ユニークの倍率1.40で、14階のレジェンダリーより7%ほど上になる）
FORMS = [
    ("futatsuna_sword", "knight", "sword", "ナイトの剣", OrderedDict([("attack", 58)]),
     "黒鉄と銀、ふたつの鋼を編んで打った片手の剣。二十年前、ドランとエミルが「結びの鍛造」で打ちかけた剣を、武器職人との二人打ちで"
     "仕上げたもの。刃の根もとに、二つの名前――ドランとエミル――が刻まれ、鍔のまわりを黒と銀の二本の糸の輪がめぐる。"
     "持ち主と仲間がほとんど同時に同じ敵を打つと、ふたつの鋼が鳴り合い、もう一太刀が走る。"),
    ("futatsuna_tome", "wizard", "staff", "ウィザードの魔導書", OrderedDict([("magic", 72), ("mp", 165)]),
     "黒鉄の表紙に、銀の糸を編みこんだ魔導書。結びの鍛造の剣が、受け取る人の手に合わせて、頁をもつ形に打ち上がったもの。表紙の"
     "まん中に、二つの名前が刻まれている。開くと、黒と銀の二本の糸が頁から立ちのぼり、仲間の一撃に合わせて結び目をつくる。"),
    ("futatsuna_bell_staff", "healer", "bell_staff", "ヒーラーの鈴杖",
     OrderedDict([("magic", 66), ("mp", 165), ("heal_power", 15)]),
     "黒鉄と銀を編んだ柄の先に、二つの鈴を下げた鈴杖。結びの鍛造の剣が、癒し手の手に合わせて打ち上がったもの。黒い鈴と銀の鈴には、"
     "それぞれ一つずつ名前が刻まれている。ふたつの鈴は、いつも同じ音で鳴る。"),
    ("futatsuna_bow", "archer", "bow", "アーチャーの弓", OrderedDict([("attack", 54), ("crit", 8)]),
     "黒鉄の上腕と、銀の下腕を編みあわせた長弓。結びの鍛造の剣が、射手の手に合わせて打ち上がったもの。握りの上下に二つの名前。"
     "弦は、黒と銀の二本の糸をより合わせてある。仲間と同じ的を射ると、二本の糸が鳴る。"),
    ("futatsuna_daggers", "rogue", "daggers", "ローグの双刃", OrderedDict([("attack", 54), ("crit", 8)]),
     "黒鉄と銀、二色の鋼を縦に合わせた細い双刃。結びの鍛造の剣が、身軽な手に合わせて打ち上がったもの。刃の根もとに二つの名前が"
     "刻まれ、柄頭から黒と銀の糸が下がる。仲間の刃と重なると、もう一閃が走る。"),
    ("futatsuna_gauntlets", "monk", "fist", "モンクの籠手", OrderedDict([("attack", 54), ("hp", 91)]),
     "黒鉄の板と銀の板を、編むように重ねた籠手。結びの鍛造の剣が、拳士の手に合わせて打ち上がったもの。手の甲に二つの名前が"
     "刻まれ、まわりを黒と銀の小さな玉がめぐる。仲間の一撃に合わせた拳は、もう一度響く。"),
]
SKILL = OrderedDict([("type", "twin_resonance"), ("threshold", 1), ("percent", 60)])


def equipment():
    out = OrderedDict()
    for fid, job, _kind, form, stats, desc in FORMS:
        out[fid] = OrderedDict([
            ("_comment", "結び打ちの剣「ふたつ名」（%s。Phase 0-A 23章のユニーク。14日目の二人打ちで打ち上がり、贈られた人の職業の形になる。"
                         "固有スキル「双打」は特殊効果 twin_resonance。12月1日【補完】。tools/datagen/build_futatsuna.py）" % form),
            ("slot", "weapon"),
            ("generation", 3),
            ("series", "結び打ちの剣（%sの形）" % form),
            ("rarity", "unique"),
            ("required_level", LEVEL),
            ("jobs", ["amemaru:" + job]),
            ("stats", stats),
            ("fixed", True),
            ("durability", 1000),
            ("binding", "bound"),
            ("effects", [SKILL]),
            ("rare", True),
            ("repair", [OrderedDict([("item", "amemaru:crystal_shard"), ("count", 3)])]),
            ("description", desc + "（23章のユニーク。サーバーに一本だけ）"),
        ])
    return out


def merge_tags():
    """職業の武器のタグ（tags/items/weapons/<職業>.json）に、その職業の形を足す。"""
    for fid, job, *_ in FORMS:
        path = os.path.join(REPO, "src/main/resources/data/amemaru/tags/items/weapons", job + ".json")
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        value = "amemaru:" + fid
        if value not in d["values"]:
            d["values"].append(value)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_item_types():
    path = os.path.join(REPO, "src/main/resources/amemaru/item_types.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    ids = {fid for fid, *_ in FORMS}
    weapons = [w for w in d["weapons"] if w["id"] not in ids]
    for fid, _job, kind, *_ in FORMS:
        weapons.append(OrderedDict([("id", fid), ("kind", kind), ("model", "geckolib")]))
    d["weapons"] = weapons
    tools = [t for t in d["tools"] if t["id"] not in ("futatsuna_blade", "emil_strike_hammer")]
    tools.append(OrderedDict([("id", "futatsuna_blade"), ("kind", "futatsuna_blade"), ("stack", 1)]))
    tools.append(OrderedDict([("id", "emil_strike_hammer"), ("kind", "emil_strike_hammer"), ("stack", 1)]))
    d["tools"] = tools
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


# ================================================================ 会話（ドラン）

def dialogues():
    out = OrderedDict()
    out["finish_sword"] = OrderedDict([
        ("_comment", "14日目（day_min 14）から、12階のクエスト「二人打ち」を終えた（ch3/twin_strike_ready）武器職人が話しかけると、剣の仕上げ"
                     "（二人打ち）が始まる（Phase 0-A 8章「14日目 武器職人のプレイヤーと二人打ちで剣を完成」）。剣がもう打ち上がっていれば出ない"
                     "（サーバーに一本。ch3/futatsuna_forged）。始まりは amemaru:twin_forge（town/TwinForgeService）。台詞は【補完】"),
        ("npc", "amemaru:doran"),
        ("priority", 49),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 14), ("flags_all", [READY]), ("flags_none", [DONE, FORGED]),
                                    ("production_job", "amemaru:weaponsmith")])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "grin"), ("text", "……来たか、{player}。今日は、炉の火の色がいい"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "あいつの彫った線を、やっとなぞれるようになった。……剣を、仕上げる"), ("next", "s3")])),
            ("s3", OrderedDict([("text", "打つのはオレだ。刻むのは、おまえだ。オレの槌が鳴ったら、次の拍までの間に、金床へ回路を刻め"),
                                ("choices", [
                                    choice("打とう", "s4", actions=[{"type": "amemaru:twin_forge"}]),
                                    choice("もう少し待ってくれ", "a1"),
                                ])])),
            ("s4", OrderedDict([("text", "炉の間の、二人打ちの金床へ来い。……待ってるぜ")])),
            ("a1", OrderedDict([("text", "おう。剣は逃げねぇ。……腹が決まったら、また声をかけろ")])),
        ])),
    ])
    out["sword_need_smith"] = OrderedDict([
        ("_comment", "14日目から、「二人打ち」を終えた人が、武器職人でないとき（剣がまだ打ち上がっていないとき）。ドランは武器職人の手を"
                     "待つ（生産職は作業台で変えられる。12月20日から、4日目からはノットがかかる）。最後に作業を頼める（12月20日）。"
                     "台詞は【補完】"),
        ("npc", "amemaru:doran"),
        ("priority", 48),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 14), ("flags_all", [READY]), ("flags_none", [DONE, FORGED])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "剣を仕上げる日が来た。……だが、刻むのは、武器職人の手じゃなきゃならねぇ"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "あいつは、オレの打った鉄に回路を彫った。……おまえか、おまえの仲間の武器職人と、二人打ちがしてぇ"),
                                ("next", "s3")])),
            ("s3", OrderedDict([("text", "武器職人には、そこの作業台でなれる。……今からだと、ノットはかかるがな"), ("choices", [
                OrderedDict([("text", "作業を頼みたい"), ("next", "end"),
                             ("actions", [OrderedDict([("type", "amemaru:open_workshop"), ("workshop", "weapon")])])]),
                OrderedDict([("text", "またな"), ("next", "end")]),
            ])])),
        ])),
    ])
    out["sword_done"] = OrderedDict([
        ("_comment", "14日目から、剣がもう打ち上がったあと（ch3/futatsuna_forged。サーバー全体）に、「二人打ち」を終えた人が話しかけると、"
                     "打ち上がった剣の話を聞いて、物語が進む（ch3/twin_strike_done）。{futatsuna_smith} は打った武器職人の名前。台詞は【補完】"),
        ("npc", "amemaru:doran"),
        ("priority", 49),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 14), ("flags_all", [READY, FORGED]), ("flags_none", [DONE])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("expression", "grin"), ("text", "おう、{player}。……剣は、打ち上がったぜ"), ("next", "s2")])),
            ("s2", OrderedDict([("text", "{futatsuna_smith}と、二人打ちでな。あいつの線を、もう一度なぞれた"), ("next", "s3")])),
            # 12月1日：1吹き出しは60字まで（CI で、66字が長すぎると言われた）。2つに分けた
            ("s3", OrderedDict([("text", "黒鉄と銀、二色の鋼を編んで、オレとエミルの名前を刻んだ"), ("next", "s3b")])),
            ("s3b", OrderedDict([("text", "……二人打ちの剣は、誰かに贈るもんだ。贈られたやつの手に合わせて、形を変える"), ("next", "s4")])),
            ("s4", OrderedDict([("text", "相棒なんか持たなきゃ、と思った夜もあった。……だが、また誰かと打てた。鉄は嘘をつかねぇ")])),
        ])),
        ("end_actions", [flags(DONE, SWORD_SEEN)]),
    ])
    return out


# ================================================================ 物語の場面（打ち上がったとき）

def story():
    out = OrderedDict()
    look = OrderedDict([("anchor", "crystal"), ("offset", [94.0, 1.5, -18.0])])
    out["twin_forge_done"] = OrderedDict([
        ("_comment", "二人打ちで剣が打ち上がったとき（打った武器職人だけ。TwinForgeService#forge が流す）。二つの名前が浮かび、ドランが"
                     "「二人打ちの剣は、誰かに贈るもんだ」と言い、エミルの金槌を渡す（23章：剣を打った武器職人本人が受け取る）。"
                     "見る所は武器工房の炉の間の、二人打ちの金床（街の中心から 94, 1, -18）。台詞は【補完】"),
        ("title", "二人打ち"),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:camera"), ("look_at", look), ("ticks", 30), ("wait", False)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.anvil.land"), ("volume", 0.6), ("pitch", 1.3)]),
            sub("ドラン「……打ち上がった」", 90),
            sub("黒鉄と銀、ふたつの鋼を編んだ刃に、二つの名前が浮かび上がった。――ドラン。エミル。", 140),
            sub("ドラン「二十年だ。……あいつが彫りかけた線を、おまえが最後まで刻んでくれた」", 130),
            # 12月1日：字幕は60字まで（CI で、長すぎると言われた）。2つに分けた
            sub("ドラン「だがな、この剣はおまえが持つんじゃねぇ。二人打ちの剣は、誰かに贈るもんだ」", 110),
            sub("ドラン「贈られたやつの手に合わせて、形を変える」", 80),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.amethyst_block.chime"), ("volume", 0.8), ("pitch", 1.2)]),
            sub("ドラン「それから、これはおまえが持て。あいつの金槌だ。……あいつも、おまえの手なら文句は言わねぇ」", 140),
            sub("鍛冶の金槌「エミルの一打」を受け取った。打つたびに、青い火花が散る。", 120),
            sub("ドラン「……ありがとよ、相棒」", 100),
            OrderedDict([("type", "amemaru:camera"), ("mode", "release")]),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            sub("結び打ちの剣「ふたつ名」を、誰かに贈ろう。", 80, False),
            sub("剣を持ってしゃがみ、贈りたい人を右クリックすると、その人の手に合わせて形を変える。", 140, False),
        ]),
    ])
    return out


# ================================================================ 言葉

#: 形ごとの品の名前（12月21日：前はどの形も「結び打ちの剣「ふたつ名」」だった。設計書との突き合わせで、弓・双刃・籠手・魔導書・鈴杖の
#: 形は、それぞれの形の名前にした。剣が受け取る人の手に合わせて形を変える話なので、図鑑の名前〈unique.amemaru.futatsuna〉と、贈る前の
#: 剣・贈ったときの知らせは「結び打ちの剣」のまま）
FORM_NAMES = OrderedDict([
    ("futatsuna_sword", "結び打ちの剣「ふたつ名」"),
    ("futatsuna_tome", "結び打ちの魔導書「ふたつ名」"),
    ("futatsuna_bell_staff", "結び打ちの鈴杖「ふたつ名」"),
    ("futatsuna_bow", "結び打ちの弓「ふたつ名」"),
    ("futatsuna_daggers", "結び打ちの双刃「ふたつ名」"),
    ("futatsuna_gauntlets", "結び打ちの籠手「ふたつ名」"),
])

LANG_AFTER = OrderedDict()
LANG_AFTER["item.amemaru.index_ring_tome"] = OrderedDict(
    [("item.amemaru." + fid, FORM_NAMES[fid]) for fid, *_ in FORMS])
LANG_AFTER["item.amemaru.warmth_lantern.desc"] = OrderedDict([
    ("item.amemaru.futatsuna_blade", "結び打ちの剣「ふたつ名」（贈る前）"),
    ("item.amemaru.futatsuna_blade.desc", "ドランとの二人打ちで打ち上がった、黒鉄と銀の二色の鋼を編んだ剣。まだ持ち主がいない。"
                                          "二人打ちの剣は、自分ではなく、誰かに贈るもの。"),
    ("item.amemaru.emil_strike_hammer", "鍛冶の金槌「エミルの一打」"),
    ("item.amemaru.emil_strike_hammer.desc", "二つの名前が刻まれた、小ぶりの金槌。エミルが最後まで握っていた。打つたびに、青い火花が散る。"),
    ("tooltip.amemaru.futatsuna.unique", "ユニーク（サーバーに一本だけ）"),
    ("tooltip.amemaru.futatsuna.names", "刻まれた名：ドラン・エミル"),
    ("tooltip.amemaru.futatsuna.smith", "打った人：%s（%s日目）"),
    ("tooltip.amemaru.futatsuna.owner", "持ち主：%s（%sから贈られた）"),
    ("tooltip.amemaru.futatsuna.skill", "固有スキル「双打」：持ち主と別の味方が1秒のうちに同じ敵を攻撃すると、共鳴の追撃"),
    ("tooltip.amemaru.futatsuna.gift", "剣を持ってしゃがみ、贈りたい人を右クリックすると、その人の手に合わせて形を変えて渡る"),
    ("tooltip.amemaru.futatsuna.forms", "形：ナイト＝剣・ウィザード＝魔導書・ヒーラー＝鈴杖・アーチャー＝弓・ローグ＝双刃・モンク＝籠手"),
    ("tooltip.amemaru.futatsuna.bound", "取引できない（贈ることだけできる。最初の一回だけ）"),
    ("tooltip.amemaru.futatsuna.no_trade", "取引できない"),
    ("tooltip.amemaru.emil_strike_hammer.unique", "ユニーク（武器職人の道具）"),
    ("tooltip.amemaru.emil_strike_hammer.names", "刻まれた名：ドラン・エミル"),
    ("tooltip.amemaru.emil_strike_hammer.holder", "受け継いだ人：%s"),
    ("tooltip.amemaru.emil_strike_hammer.skill", "固有スキル「名工の一打」：持ち物にあると、武器を作るときの「大成功」の確率 +%s%%"),
])
LANG_AFTER["effect.amemaru.key_carry"] = OrderedDict([
    ("effect.amemaru.twin_resonance", "固有スキル「双打」：持ち主と別の味方が%s秒のうちに同じ敵を攻撃すると、共鳴の追撃（その一撃の%s%%）"),
])
LANG_AFTER["hud.amemaru.lab.hold"] = OrderedDict([
    ("hud.amemaru.twin_forge.progress", "二人打ち：回路 %s/%s ― 槌が鳴ったら、次の拍までの間に金床を右クリック（残り %s 拍）"),
    ("message.amemaru.twin_forge.go", "ドランが炉の間へ向かった。武器工房の炉の間の「二人打ちの金床」へ行こう"),
    ("message.amemaru.twin_forge.line1", "打つのはオレだ。刻むのは、おまえだ。"),
    ("message.amemaru.twin_forge.line2", "オレの槌が鳴ったら、次の拍までの間に刻め。……あいつの線を、なぞるんだ。"),
    ("message.amemaru.twin_forge.early", "早い……！ 槌の音を聞いてから"),
    ("message.amemaru.twin_forge.late", "遅い……！ 次の槌が鳴る前に"),
    ("message.amemaru.twin_forge.failed", "まだ線がずれてる。……もう一度だ。気が向いたら、また声をかけろ"),
    ("message.amemaru.twin_forge.left", "二人打ちは、また今度だ"),
    ("message.amemaru.twin_forge.timeout", "来ねぇな。……炉の火は、また入れ直す。気が向いたら、声をかけろ"),
    ("message.amemaru.twin_forge.not_ready", "まだ、剣を仕上げるときではないようだ"),
    ("message.amemaru.twin_forge.already", "結び打ちの剣は、もう打ち上がっている"),
    ("message.amemaru.twin_forge.need_smith", "回路を刻むのは、武器職人の手でなければならない"),
    ("message.amemaru.twin_forge.busy", "もう二人打ちを始めている"),
    ("message.amemaru.twin_forge.no_city", "街がまだ建っていない"),
    ("message.amemaru.twin_forge.forged", "%sとドランの二人打ちで、結び打ちの剣「ふたつ名」が打ち上がった！"),
    ("message.amemaru.futatsuna.hint", "二人打ちの剣は、誰かに贈るもの。剣を持ってしゃがみ、贈りたい人を右クリックしよう"),
    ("message.amemaru.futatsuna.self", "二人打ちの剣は、自分ではなく誰かに贈るもの"),
    ("message.amemaru.futatsuna.gifted", "結び打ちの剣は、もう贈られている"),
    ("message.amemaru.futatsuna.no_job", "%sは、まだ戦う職業を選んでいない（剣は、受け取る人の職業に合わせて形を変える）"),
    ("message.amemaru.futatsuna.gifted_all", "%sが、%sに結び打ちの剣「ふたつ名」を贈った"),
    ("message.amemaru.futatsuna.received", "%sから、結び打ちの剣「ふたつ名」を贈られた。あなたの手に合わせて、剣が形を変えた"),
    ("message.amemaru.twin_resonance", "双打――ふたつの鋼が鳴り合った"),
    ("commands.amemaru.sword.reset", "結び打ちの剣の台帳を空にした"),
    ("commands.amemaru.sword.forged", "%sが剣を打ったことにした"),
    ("commands.amemaru.sword.not_forged", "剣は打てなかった（もう打ち上がっている）"),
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
    for d in (equipment(), dialogues(), story(), LANG_AFTER):
        walk(d)
    for t in texts:
        if t.startswith("amemaru:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("13章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))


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
    for name, data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", "doran", name + ".json"), data)
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events", "town", name + ".json"), data)
    merge_item_types()
    merge_tags()
    merge_lang()
    print("forms", len(FORMS), "dialogues", len(dialogues()), "story", len(story()))


if __name__ == "__main__":
    main()
