"""工房の店主（12月20日のご指示）：防具工房のベルタ・装飾工房のオーレリアンを置き、ドランを含む三人に作業を頼めるようにする会話。

  python3 tools/datagen/build_workshop_keepers.py

ご指示（12月20日）：
  - 「ドラン」のように防具工房と装飾工房にもお店の人を追加する
  - 三つの店主から各作業台と同じように作業をしてもらえるようにする。作業をしてもらうにはノットが掛かる（かなり高めでよい）

Phase 0-A（確定）：
  - 7章の施設の表：防具工房の担当NPCはベルタ・オークス（結晶騎士団の甲冑工房だった場所。章ごとに新しい型紙）、装飾工房は
    オーレリアン・ヴェイル（古代結晶の細工所。結晶に宿る魔力を読み、込め直す）
  - 8章「補完したNPC」：ベルタ＝防具工房の親方。40代。寡黙で几帳面な甲冑師。寸法に厳しい。一人称「あたし」。口ぐせ
    「寸法、測らせて」。ドランの元弟子でライバル。騎士団の鎧を打っていた／オーレリアン＝装飾工房の主。30代。物腰の柔らかな
    結晶細工師。宝石と古代結晶の目利き。一人称「僕」。丁寧語。口ぐせ「石の声を聞いてごらん」。エルネストに結晶の古代文字を
    習っている
  - 8章のドラン：ベルタは元弟子で今はライバル
  - 20章「NPCの修理は高めで、生産職のプレイヤーに頼むと安く、コネクションも増える」
  - 12章の言葉の決まり（1〜14日目に「召喚」「呼ばれた」「選ばれた」を使わない・1〜9日目に「管理者」を使わない ほか）

作るもの（data/amemaru/amemaru）：
  npcs/berta.json・npcs/aurelian.json（立つ所はカウンターの内側。tools/mapgen/build_armor.py と build_accessory.py の店の人の場所）
  dialogues/berta/default.json・dialogues/aurelian/default.json（いつもの会話。作業を頼む・話を聞く）
  dialogues/doran/default.json（いつもの会話を、作業を頼めるように短くした）・dialogues/doran/first.json（前の default の台詞を、
  最初の一度だけの会話にした）

台詞は【補完】。1吹き出し40字まで（最大60字）、選択肢は4つまで・40字まで（DialogueDef）。
"""
import json
import os
from collections import OrderedDict

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")

#: どの日にも出る会話なので、12章の早い時期に使わない言葉は入れない
NG = ["召喚", "呼ばれ", "選ばれ", "管理者", "NULL", "ヌル", "リンク・コア", "全域同期", "最終断絶"]


def write(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")
    return path


def check(name, obj):
    text = json.dumps(obj, ensure_ascii=False)
    for word in NG:
        if word in text:
            raise SystemExit(name + " に、まだ使わない言葉「" + word + "」があります")
    for key, node in obj.get("nodes", {}).items():
        t = node.get("text", "")
        if len(t) > 60:
            raise SystemExit("%s の %s が長すぎます（%d字）" % (name, key, len(t)))
        choices = node.get("choices", [])
        if len(choices) > 4:
            raise SystemExit("%s の %s の選択肢が多すぎます" % (name, key))
        for c in choices:
            if len(c["text"]) > 40:
                raise SystemExit("%s の %s の選択肢が長すぎます：%s" % (name, key, c["text"]))


def node(text, nxt=None, expression=None, choices=None):
    n = OrderedDict()
    if expression:
        n["expression"] = expression
    n["text"] = text
    if nxt:
        n["next"] = nxt
    if choices:
        n["choices"] = choices
    return n


def choice(text, nxt="end", actions=None):
    c = OrderedDict([("text", text), ("next", nxt)])
    if actions:
        c["actions"] = actions
    return c


def open_workshop(kind):
    return [OrderedDict([("type", "amemaru:open_workshop"), ("workshop", kind)])]


# ---------------------------------------------------------------- NPC

def npcs():
    out = OrderedDict()
    out["berta"] = OrderedDict([
        ("_comment", "ベルタ・オークス（Phase 0-A 8章「補完したNPC」：防具工房の親方。40代。寡黙で几帳面な甲冑師。寸法に厳しい。"
                     "一人称「あたし」。口ぐせ「寸法、測らせて」。ドランの元弟子でライバル。騎士団の鎧を打っていた）。12月20日のご指示"
                     "「ドランのように防具工房と装飾工房にもお店の人を追加する」で置いた。立つ所は防具工房のカウンターの内側、入口からの床の"
                     "軸の先（入口の北を向く。tools/mapgen/build_armor.py の (u 7, v 9)。docs/map_style.md「ベルタは構造物に入っていない」の"
                     "立つ所）。話しかけると、防具の制作・強化・修理を手間賃で頼める（amemaru:open_workshop。workshop/WorkshopKeeperService）。"
                     "見た目はプレイヤーと同じ形のスキン（11月23日に決定。tools/artgen/make_facility_npcs.py）。"
                     "tools/datagen/build_workshop_keepers.py で作る"),
        ("name", "ベルタ"),
        ("title", "防具工房の親方"),
        ("skin", "amemaru:textures/entity/npc/berta.png"),
        ("slim", True),
        ("portrait_y", 1.34),
        ("expressions", ["smile"]),
        ("home", OrderedDict([("place", "conelia"), ("pos", [71.5, 2, 16.5]), ("yaw", 180)])),
        ("roles", ["armor_workshop"]),
        ("talk_range", 5),
    ])
    out["aurelian"] = OrderedDict([
        ("_comment", "オーレリアン・ヴェイル（Phase 0-A 8章「補完したNPC」：装飾工房の主。30代。物腰の柔らかな結晶細工師。宝石と古代結晶の"
                     "目利き。一人称「僕」。丁寧語。口ぐせ「石の声を聞いてごらん」。エルネストに結晶の古代文字を習っている）。12月20日の"
                     "ご指示「ドランのように防具工房と装飾工房にもお店の人を追加する」で置いた。立つ所は装飾工房のガラスのカウンターの内側、"
                     "入口からの床の軸の先（入口の南を向く。tools/mapgen/build_accessory.py の (u 5〜6, v 7)。docs/map_style.md"
                     "「オーレリアンは構造物に入っていない」の立つ所）。話しかけると、アクセサリーの制作・厳選・強化・分解を手間賃で頼める"
                     "（amemaru:open_workshop。workshop/WorkshopKeeperService）。見た目はプレイヤーと同じ形のスキン（11月23日に決定。"
                     "tools/artgen/make_facility_npcs.py）。tools/datagen/build_workshop_keepers.py で作る"),
        ("name", "オーレリアン"),
        ("title", "装飾工房の主"),
        ("skin", "amemaru:textures/entity/npc/aurelian.png"),
        ("slim", False),
        ("portrait_y", 1.33),
        ("expressions", ["smile"]),
        ("home", OrderedDict([("place", "conelia"), ("pos", [32.0, 2, -13.5]), ("yaw", 0)])),
        ("roles", ["accessory_workshop"]),
        ("talk_range", 5),
    ])
    return out


# ---------------------------------------------------------------- 会話

def dialogues():
    out = OrderedDict()
    out["doran/first"] = OrderedDict([
        ("_comment", "ドランとの最初の会話（12月20日、いつもの会話 default から分けた。台詞は前の default のまま。Phase 0-A 8章：1〜10日目は"
                     "古代素材に興奮し、持ってこいと催促。口ぐせ「鉄は嘘をつかねぇ」）。一人一度（本人の印 amemaru:story/doran_first_seen）。"
                     "最後に作業を頼める"),
        ("npc", "amemaru:doran"),
        ("priority", 12),
        ("conditions", OrderedDict([("flags_none", ["amemaru:story/doran_first_seen"])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("なんだ、てめぇ。見ねぇ顔だな", "s2")),
            ("s2", node("迷い人か。武器なら、はじめは見習いのやつで十分だろうが", "s3")),
            ("s3", node("塔で古い石や結晶を拾ったら、オレのとこへ持ってこい", "s4", expression="grin")),
            ("s4", node("鉄は嘘をつかねぇ。腕もな", choices=[
                choice("作業を頼みたい", actions=open_workshop("weapon")),
                choice("またな"),
            ])),
        ])),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", ["amemaru:story/doran_first_seen"])])]),
    ])
    out["doran/default"] = OrderedDict([
        ("_comment", "ドランのいつもの会話（12月20日：作業を頼めるように短くした。最初の一度は first）。作業を頼むと、武器工房の作業台と"
                     "同じ画面が「ドランに頼む」形で開く（手間賃のノットがかかる。workshop/WorkshopKeeperService）。生産職のプレイヤーに頼む"
                     "ほうが安い（Phase 0-A 20章）。台詞は【補完】。口ぐせ「鉄は嘘をつかねぇ」"),
        ("npc", "amemaru:doran"),
        ("priority", 10),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("おう、てめぇか。今日は何の用だ", choices=[
                choice("作業を頼みたい", actions=open_workshop("weapon")),
                choice("頼むときの決まりを聞く", "k1"),
                choice("またな"),
            ])),
            ("k1", node("素材を持ってこい。オレが打つなら、手間賃のノットもしっかりもらうぜ", "k2")),
            ("k2", node("打てるのは、今この街で打てる品までだ。先の品は、時が来りゃ打ってやる", "k3")),
            ("k3", node("武器職人の仲間がいるなら、そっちに頼め。安く済むし、街の力にもなる", "k4")),
            ("k4", node("……ま、急ぎのときは来い。鉄は嘘をつかねぇ", expression="grin")),
        ])),
    ])
    out["berta/default"] = OrderedDict([
        ("_comment", "ベルタのいつもの会話（12月20日。Phase 0-A 8章：寡黙で几帳面な甲冑師。寸法に厳しい。一人称「あたし」。口ぐせ"
                     "「寸法、測らせて」。ドランの元弟子でライバル。騎士団の鎧を打っていた。7章：結晶騎士団の甲冑工房だった場所・章ごとに"
                     "新しい型紙）。作業を頼むと、防具工房の作業台と同じ画面が「ベルタに頼む」形で開く。西の飾り窓の鎧は、ベルタが最後に"
                     "打った騎士団の鎧（tools/mapgen/build_armor.py【補完】）。台詞は【補完】"),
        ("npc", "amemaru:berta"),
        ("priority", 10),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("……いらっしゃい。寸法、測らせて", choices=[
                choice("作業を頼みたい", actions=open_workshop("armor")),
                choice("この工房のことを聞く", "t1"),
                choice("ドランのことを聞く", "d1"),
                choice("またね"),
            ])),
            ("t1", node("ここは、結晶騎士団の甲冑工房だった。あたしが継いだ", "t2")),
            ("t2", node("窓の鎧は、あたしが騎士団に打った最後の一着。……帰ってこなかった鎧のほうが多い", "t3")),
            ("t3", node("鎧は、体に合わなきゃただの重い鉄。だから寸法は、きっちり測る", "t4")),
            ("t4", node("型紙は、塔の奥の素材が届くたびに増やす。頼むなら、素材と手間賃を持ってきて")),
            ("d1", node("……ドランは、あたしの師匠だった。昔の話", "d2")),
            ("d2", node("あの人の鎚は荒いけど、狂いがない。あたしは、そこに寸法を足しただけ", "d3")),
            ("d3", node("武器なら、向かいの工房。……悔しいけど、腕は確か", expression="smile")),
        ])),
    ])
    out["aurelian/default"] = OrderedDict([
        ("_comment", "オーレリアンのいつもの会話（12月20日。Phase 0-A 8章：物腰の柔らかな結晶細工師。宝石と古代結晶の目利き。一人称「僕」。"
                     "丁寧語。口ぐせ「石の声を聞いてごらん」。エルネストに結晶の古代文字を習っている。7章：結晶に宿る魔力を読み、込め直す）。"
                     "作業を頼むと、装飾工房の作業台と同じ画面が「オーレリアンに頼む」形で開く。読めない字が三つ残っているのは、工房の書見台の"
                     "「結晶文字の手習い」と同じ（tools/mapgen/build_accessory.py）。台詞は【補完】"),
        ("npc", "amemaru:aurelian"),
        ("priority", 10),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", node("いらっしゃいませ。今日は、どんな石を連れてきたのかな", expression="smile", choices=[
                choice("作業を頼みたい", actions=open_workshop("accessory")),
                choice("石の声って？", "v1"),
                choice("結晶の文字のことを聞く", "e1"),
                choice("またね"),
            ])),
            ("v1", node("石には、それぞれの響きがあるんです。よい石ほど、よく澄んでいる", "v2")),
            ("v2", node("あわてて振り直すと、響きが濁ってしまう。……石の声を聞いてごらん", "v3")),
            ("v3", node("急ぎのときは、僕が見ますよ。お代は少し、いただきますけどね", expression="smile")),
            ("e1", node("エルネスト先生に、結晶の古代文字を習っているんです", "e2")),
            ("e2", node("結晶の魔力は、文字で留められている。読めれば、込め直すこともできる", "e3")),
            ("e3", node("……まだ三つ、どうしても読めない字があるんですけどね")),
        ])),
    ])
    return out


def main():
    for name, obj in npcs().items():
        check(name, obj)
        print(write(os.path.join("npcs", name + ".json"), obj))
    for name, obj in dialogues().items():
        check(name, obj)
        print(write(os.path.join("dialogues", name + ".json"), obj))


if __name__ == "__main__":
    main()
