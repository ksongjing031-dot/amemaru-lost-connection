"""12月21日：設計書にいたのに街にいなかったNPCを置き、カジノの前に「酒に飲まれたギャンブラー」を置く。

  python3 tools/datagen/build_town_npcs.py

ご指示（12月21日）：
  - もともとの設計書にいたはずのNPCが足りないです。確認してください
  - 追加でカジノ前に「酒に飲まれたギャンブラー」というNPCを設置しましょう。アイテム「度数の高いお酒」を用意し渡すことで
    その日の当たり台のヒントをもらえる。「度数の高いお酒」は茶と香辛料で買えるようにする
  - （同じ日の2回目）度数の高いお酒はグスタフからの購入に変更する → ギルドの酒場の主人グスタフが売る（茶と香辛料では売らない）

設計書（Phase 0-A）と建築の文書で「置く」と決めていたのに、街にいなかったNPC（docs/map_style.md の「まだのもの」）：
  - 7章の施設の表・8章「補完したNPC」：倉庫番ハーヴィ・クロウ（個人倉庫）・雑貨屋の店主マルタ・ポム（商店街）・市場監督
    フィン・ロッソ（フリーマーケット）・教会の見習いティナ（教会）・療養所で暮らすマルグリット・フェルン（エンディングの場面の
    役者だけだった）
  - 7章「NPCとして置くのは代表の30〜40人」・建築の文書：商店街のほかの12軒の店の人と、ギルドの酒場の主人（どちらも
    「Phase 5 で置く」のままだった）。名前・人物・台詞は【補完】
  - カジノの係と門の衛兵は、建築の文書で「置かずに窓口・卓のブロックで遊びの画面を開く【補完】」としていたので置かない

立つ所（docs/map_style.md で決めてあった所。足もとの高さは道の高さから。ブロックの真ん中）：
  ハーヴィ＝個人倉庫の受付棟のカウンターの内側の真ん中、窓口（契約・拡張の呼び鈴）の後ろ（x 49、+3、z −71。南を向く）
  商店街の13軒＝カウンターの内側の真ん中（tools/mapgen/build_market.py の店の人の立ち位置 (a, 5)。通りを向く）
  フィン＝市場監督の小屋の台の内側（x −28、+1、z 64。南の台を向く）
  ティナ＝教会のこれまでの記録の書見台の前（x −74、+3、z 7。北の身廊を向く）
  マルグリット＝療養所の2階の自分の部屋（x −100、+8、z −18。南の扉を向く）
  酒場の主人＝ギルドの1階の酒場のカウンターの裏（tools/mapgen/build_guild.py の (u 4, v 16)＝x 30、+3、z −91。西を向く）
  酒に飲まれたギャンブラー【補完】＝カジノの前の小広場、入口の南の柱のそば（x 10、+1、z 88。西の市場通りを向く）

作るもの（data/amemaru/amemaru）：npcs/<名前>.json（マルグリットは立つ所を足す）・dialogues/<名前>/*.json。
言葉のファイル（ja_jp.json・en_us.json。同じ中身）に、度数の高いお酒の名前と説明・ギャンブラーのヒントの言葉を入れる。
台詞は【補完】。1吹き出し40字まで（最大60字）、1つの会話の吹き出しは16まで、選択肢は4つまで・40字まで（DialogueDef）。
"""
import json
import os
from collections import OrderedDict

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang")

#: どの日にも出る会話なので、12章の早い時期に使わない言葉は入れない
NG = ["召喚", "呼ばれ", "選ばれ", "管理者", "NULL", "ヌル", "リンク・コア", "全域同期", "最終断絶"]
#: エンディングのあと（ch4/epilogue）の会話だけは、リリアの母のことを言ってよい（12章の情報公開の管理表）
EPILOGUE = "amemaru:ch4/epilogue"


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
    bubbles = 0
    for key, node in obj.get("nodes", {}).items():
        t = node.get("text", "")
        if t:
            bubbles += 1
        if len(t) > 60:
            raise SystemExit("%s の %s が長すぎます（%d字）" % (name, key, len(t)))
        choices = node.get("choices", [])
        if len(choices) > 4:
            raise SystemExit("%s の %s の選択肢が多すぎます" % (name, key))
        for c in choices:
            if len(c["text"]) > 40:
                raise SystemExit("%s の %s の選択肢が長すぎます：%s" % (name, key, c["text"]))
            if c["next"] != "end" and c["next"] not in obj["nodes"]:
                raise SystemExit("%s の %s の選択肢の行き先がありません：%s" % (name, key, c["next"]))
        if node.get("next") and node["next"] not in obj["nodes"]:
            raise SystemExit("%s の %s の行き先がありません：%s" % (name, key, node["next"]))
    if bubbles > 16:
        raise SystemExit("%s の吹き出しが多すぎます（%d）" % (name, bubbles))
    spoken = "".join(n.get("text", "") + "".join(c["text"] for c in n.get("choices", [])) for n in obj["nodes"].values())
    if EPILOGUE not in text and ("母" in spoken or "娘" in spoken):
        raise SystemExit(name + " で、エンディングの前にマルグリットとリリアのことを言っています")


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


def choice(text, nxt="end", actions=None, conditions=None):
    c = OrderedDict([("text", text)])
    if conditions:
        c["conditions"] = conditions
    c["next"] = nxt
    if actions:
        c["actions"] = actions
    return c


def chain(prefix, lines, expressions=None):
    """吹き出しを順につなぐ（prefix1 → prefix2 → …）。expressions は {番号: 表情}。"""
    nodes = OrderedDict()
    for i, text in enumerate(lines, 1):
        nxt = prefix + str(i + 1) if i < len(lines) else None
        nodes[prefix + str(i)] = node(text, nxt, (expressions or {}).get(i))
    return nodes


def dialogue(comment, npc, priority, start_nodes, conditions=None, end_actions=None):
    d = OrderedDict([("_comment", comment), ("npc", "amemaru:" + npc), ("priority", priority)])
    if conditions:
        d["conditions"] = conditions
    first = next(iter(start_nodes))
    d["start"] = first
    if end_actions:
        d["end_actions"] = end_actions
    d["nodes"] = start_nodes
    return d


def epilogue(npc, label, lines, expressions=None):
    """決戦のあとのエピローグ（コネリアの場面が終わると、最初に話しかけたときに一度だけ。ほかの人のエピローグと同じ形）。"""
    flag = "amemaru:story/epilogue_" + npc
    return dialogue("決戦のあとのエピローグの%s（0-A 17章「NPCがエピローグの台詞に変わり」。ほかのNPCのエピローグと同じく、コネリアの"
                    "場面が終わると〈サーバー全体の印 ch4/epilogue〉、最初に話しかけたときに一度だけ。そのあとは、いつもの会話）。12月21日。"
                    "台詞は【補完】" % label, npc, 30, chain("e", lines, expressions),
                    conditions=OrderedDict([("opening", 2), ("flags_any", [EPILOGUE]), ("flags_none", [flag])]),
                    end_actions=[OrderedDict([("type", "amemaru:set_flags"), ("add", [flag])])])


def open_shop(trade):
    return [OrderedDict([("type", "amemaru:open_shop"), ("shop", "amemaru:" + trade)])]


# ================================================================ NPC の定義
def npc_def(comment, name, title, skin, slim, pos, yaw, roles, expressions=(), appears=None):
    d = OrderedDict([("_comment", comment), ("name", name), ("title", title),
                     ("skin", "amemaru:textures/entity/npc/%s.png" % skin), ("slim", slim), ("portrait_y", 1.34),
                     ("expressions", list(expressions)),
                     ("home", OrderedDict([("place", "conelia"), ("pos", list(pos)), ("yaw", yaw)])),
                     ("roles", list(roles)), ("talk_range", 5)])
    if appears:
        d["appears"] = appears
    return d


SKIN_NOTE = "見た目はプレイヤーと同じ形のスキン（11月23日に決定。tools/artgen/make_town_npcs.py）。tools/datagen/build_town_npcs.py で作る"

#: 商店街の店の人（【補完】）：ID, 店, 名前, 肩書き, 細い腕か, 立つ所 (x, z), 向き, 人物, 台詞
SHOPKEEPERS = [
    ("hanna", "bakery", "ハンナ", "パン屋のおかみ", True, (-9.5, 38.5), -90,
     "40代。朝いちばんに窯に火を入れる、豪快で明るいおかみさん。口ぐせ「焼きたてだよ」",
     "いらっしゃい、焼きたてだよ！",
     ["毎朝、まだ暗いうちから窯に火を入れてるのさ",
      "キャンディーも作ってるよ。戦いの前に、ひと粒どうだい？",
      "マルタさんとこのペトラちゃんは、小さいころから、うちのパンが大好きでね"]),
    ("tomas", "greengrocer", "トマス", "八百屋の主人", False, (-9.5, 44.5), -90,
     "60代。城壁の内の小さな畑を守ってきた、のんびりした八百屋。口ぐせ「土は正直だ」",
     "いらっしゃい。今朝とれた野菜だよ",
     ["城壁の内の小さな畑だがね、土は正直だ。手をかけただけ実る",
      "根菜はスープに、ベリーは贈り物にいい。覚えておきな",
      "わしのじゃがいもは、ポッカ爺の釣った魚とよく合うんだ"]),
    ("rosalie", "apothecary", "ロザリー", "薬屋の主", True, (-9.5, 50.5), -90,
     "30代。几帳面で落ち着いた薬師。療養所へ薬を届けている。口ぐせ「お大事に」",
     "いらっしゃいませ。薬のことなら、何でも聞いてください",
     ["回復薬は、戦いの最中にも使えます。塔へ行く前に、いくつかどうぞ",
      "2階の森へ行くなら、解毒薬を。ポコダケの胞子は毒ですから",
      "療養所へ薬を届けるのも、わたしの仕事です。……お大事に"]),
    ("gordon", "tools", "ゴードン", "道具屋の主人", False, (10.5, 34.5), 90,
     "50代。膝を悪くして店を継いだ元冒険者。口ぐせ「道具は命綱だぞ」",
     "よう。道具は命綱だぞ。ちゃんと持ってるか？",
     ["帰還の羽根は、塔の中で3秒持てば門へ帰れる。逃げるのも勇気だ",
      "携帯修理具は、防具と手持ちの装備をまとめて直せる。遠出の前にな",
      "おれも昔は冒険者だった。膝を悪くして、今はこのとおりだがな"]),
    ("luca", "lights", "ルカ", "灯り屋の若主人", False, (10.5, 43.5), 90,
     "20代。街の結晶灯の名残りを見て回るのが好きな、灯り屋の若主人。口ぐせ「暗い所ほど、灯りが要る」",
     "いらっしゃい。暗い所ほど、灯りが要るんだ",
     ["手提げランタンは、持つだけでまわりが明るくなる。暗い階にいいよ",
      "灯りの小瓶は、置いた所を90秒照らすんだ。仲間の足もともね",
      "街の結晶灯は、古代の灯りの名残りなんだって。いつか全部灯したいな"]),
    ("sophie", "cloth", "ソフィ", "仕立て屋", True, (10.5, 50.5), 90,
     "30代。おしゃれが好きな仕立て屋。口ぐせ「似合う色、ありますよ」",
     "いらっしゃいませ。似合う色、ありますよ",
     ["うちの服は見た目だけ。守りも強さも変わらないけど、気分が変わります",
      "藍と生成り、どちらも仕立てました。ゆっくり選んでくださいね",
      "冒険のあとこそ、きれいな服で街を歩いてほしいんです"]),
    ("boris", "butcher", "ボリス", "肉屋の主人", False, (-9.5, 65.5), -90,
     "40代。大柄で豪快な肉屋。燻製小屋の火を親の代から守る。口ぐせ「肉は裏切らねえ」",
     "よう！　肉は裏切らねえぞ",
     ["焼いた肉を食えば、HPが少し戻る。塔のひと休みにどうだ",
      "燻製小屋の火は、親父の代から絶やしたことがねえんだ",
      "ハンナのパンにはさむと、うまいんだこれが"]),
    ("hermann", "books", "ヘルマン", "本と地図の店主", False, (-9.5, 71.5), -90,
     "70代。眼鏡の古書店主。地図を描き写すのが楽しみ",
     "……おや、いらっしゃい。ゆっくり見ていきなさい",
     ["地図は、見た者の目の数だけ正しくなる。わしはそう思っとるよ",
      "塔の階の地図なら、ギルドの壁に貼ってあるはずじゃ",
      "古い本には、ときどき古代の文字がまじっておる。わしには読めんがの"]),
    ("nico", "leather", "ニコ", "革職人", False, (-9.5, 82.5), -90,
     "20代。無口な革職人。防具工房のベルタに縫い方を習った。口ぐせ「……縫い目、見て」",
     "……いらっしゃい",
     ["……縫い目、見て。ひと針ずつ、まっすぐ",
      "……修理具もある。旅の前に",
      "……ベルタさんに、縫い方を習った。鎧の裏の革"]),
    ("lene", "flowers", "リーネ", "花屋", True, (-9.5, 88.5), -90,
     "20代。療養所のマルグリットに毎週花を届けている花屋。口ぐせ「お花、いかがですか」",
     "いらっしゃいませ。お花、いかがですか？",
     ["お花は贈り物にどうぞ。もらってうれしくない人は、いませんから",
      "療養所のマルグリットさんにも、毎週お花を届けているんです",
      "マルグリットさんの窓辺は、街でいちばん花がきれいなんですよ"]),
    ("oscar", "hardware", "オスカー", "金物屋の主人", False, (-9.5, 94.5), -90,
     "50代。頑固な金物屋。武器工房のドランとは鉄の話で張り合う。口ぐせ「鉄の良し悪しは、音でわかる」",
     "いらっしゃい。鉄の良し悪しは、音でわかるもんだ",
     ["苔鉄も古代石も、工房の材料ならうちにある。結晶の欠片もな",
      "ドランの奴は、うちの鉄にいちいち文句をつけやがる",
      "……まあ、文句をつけるのは、ちゃんと見てる証拠だがな"]),
]


def npcs():
    out = OrderedDict()
    out["harvey"] = npc_def(
        "ハーヴィ・クロウ（Phase 0-A 7章：個人倉庫の担当NPC「倉庫番ハーヴィ・クロウ」・8章「補完したNPC」：倉庫番。60代。几帳面な"
        "金庫番。預かった物を決して間違えない。「〜でございます」。口ぐせ「お預かりいたしました」。ガルドの騎士団時代の会計係）。"
        "12月21日のご指示「もともとの設計書にいたはずのNPCが足りないです」で置いた。立つ所は個人倉庫の受付棟のカウンターの内側の"
        "真ん中、契約・拡張の窓口の後ろ（docs/map_style.md「ハーヴィ・クロウは構造物に入っていない」の立つ所。南を向く）。話しかけると"
        "個人倉庫の画面（amemaru:open_storage。預けた品・契約と拡張・受け取り箱のどれも開ける。11月20日に決定「ハーヴィの窓口と、"
        "地下1層の小部屋の呼び出しの封印箱の両方で開ける」）。" + SKIN_NOTE,
        "ハーヴィ", "倉庫番", "harvey", False, (49.5, 3, -70.5), 0, ["storage"], ["smile"])
    out["marta"] = npc_def(
        "マルタ・ポム（Phase 0-A 7章：商店街の担当NPC「雑貨屋マルタ・ポムほか」・8章「補完したNPC」：雑貨屋の店主。50代。世話好きで"
        "街の噂に詳しい。「〜だよ！」。口ぐせ「ちゃんと食べてるかい？」。リリアの食事の世話をする母代わり。ペトラの母）。12月21日に"
        "置いた。立つ所は雑貨屋のカウンターの内側の真ん中（tools/mapgen/build_market.py の店の人の立ち位置。通りを向く）。話しかけると"
        "雑貨屋の画面（amemaru:open_shop。カウンターの呼び鈴からも開く）。" + SKIN_NOTE,
        "マルタ", "雑貨屋の店主", "marta", True, (10.5, 2, 28.5), 90, ["shop"], ["laugh"])
    out["fin"] = npc_def(
        "フィン・ロッソ（Phase 0-A 7章：フリーマーケット区画の担当NPC「市場監督フィン・ロッソ」・8章「補完したNPC」：市場監督。20代。"
        "数字が好きな若い商人。相場表を自分で作っている。口ぐせ「相場は生き物なんだ」。ギルドの依頼で市場を仕切る。7章「寄付で露店の"
        "数が増える（フィンが寄付を募り）」）。12月21日に置いた。立つ所は市場監督の小屋の台の内側（docs/map_style.md の立つ所。南の"
        "台を向く）。話しかけると取引所（amemaru:open_market。小屋の近くなので露店も借りられる）と、露店を増やす寄付。" + SKIN_NOTE,
        "フィン", "市場監督", "fin", False, (-27.5, 1, 64.5), 0, ["free_market"], ["grin"])
    out["tina"] = npc_def(
        "ティナ（Phase 0-A 7章：教会の担当NPC「セレナ、見習いティナ」・8章「補完したNPC」：教会の見習い。15歳。人見知りだが勤勉。"
        "「あ、あの……」から話し始める。セレナを尊敬している）。12月21日に置いた。立つ所はこれまでの記録の書見台の前（docs/map_style.md"
        "「ティナはこれまでの記録の書見台の前」。北の身廊を向く）。話しかけると「これまでの記録」（7章の教会の役割「これまでの記録"
        "（物語の振り返り）」。amemaru:open_replay。大結晶の記憶の石と同じ、記憶の再生の一覧）。" + SKIN_NOTE,
        "ティナ", "教会の見習い", "tina", True, (-73.5, 3, 7.5), 180, ["church_apprentice"], ["smile"])
    out["gustav"] = npc_def(
        "グスタフ（ギルドの酒場の主人。名前・人物は【補完】：50代。寡黙だが面倒見のいい元冒険者。口ぐせ「生きて帰る奴が、いちばん強い」）。"
        "docs/map_style.md「NPC（リリア・ガルド・酒場の主人）は構造物に入っていない」の酒場の主人。12月21日に置いた。立つ所は"
        "ギルドの1階の酒場のカウンターの裏（tools/mapgen/build_guild.py の (u 4, v 16)。西の腰かけを向く）。街の店と施設の場所を"
        "教える。12月21日の2回目のご指示「度数の高いお酒はグスタフからの購入に変更する」で、度数の高いお酒（カジノの前の「酒に"
        "飲まれたギャンブラー」に渡す）を売る（ギルドの酒場の店。amemaru:open_shop。カウンターの呼び鈴はない）。" + SKIN_NOTE,
        "グスタフ", "ギルドの酒場の主人", "gustav", False, (30.5, 3, -90.5), 90, ["guild_tavern"])
    for key, trade, name, title, slim, (x, z), yaw, person, _, _ in SHOPKEEPERS:
        out[key] = npc_def(
            "%s（商店街の%s。名前・人物は【補完】：%s）。Phase 0-A 7章「商店街：雑貨屋マルタ・ポムほか」と、docs/map_style.md「商店街の"
            "店の人（マルタ・ペトラと、ほかの12軒）は構造物に入っていない。立つ所（カウンターの内側の真ん中、b=5）は決めてある」の"
            "店の人。12月21日に置いた。通りを向く。話しかけると店の画面（amemaru:open_shop。カウンターの呼び鈴からも開く）。%s"
            % (name, title, person, SKIN_NOTE), name, title, key, slim, (x, 2, z), yaw, ["shop"])
    out["yasmina"] = npc_def(
        "ヤスミナ（商店街の茶と香辛料の店主。名前・人物は【補完】：40代。南の町から香辛料を運んでいた商人で、交易が細って帰れず、"
        "この街に店を開いた。口ぐせ「香りは旅の記憶よ」）。12月21日に置いた。立つ所はカウンターの内側の真ん中（通りを向く）。"
        "話しかけると店の画面（amemaru:open_shop。カウンターの呼び鈴からも開く）。" + SKIN_NOTE,
        "ヤスミナ", "茶と香辛料の店主", "yasmina", True, (10.5, 2, 64.5), 90, ["shop"])
    out["gambler"] = npc_def(
        "酒に飲まれたギャンブラー（12月21日のご指示「カジノ前に「酒に飲まれたギャンブラー」というNPCを設置しましょう。アイテム"
        "「度数の高いお酒」を用意し渡すことでその日の当たり台のヒントをもらえる」）。人物は【補完】：昔は腕のいい勝負師だったが、"
        "今は酒に飲まれてカジノの前に入りびたる。立つ所はカジノの前の小広場、入口の南の柱のそば（西の市場通りを向く）。会話で"
        "度数の高いお酒を1本渡すと、その日の当たり台のヒントを1つ話す（1人1日3本まで。casino/GamblerService）。" + SKIN_NOTE,
        "酒に飲まれたギャンブラー", "カジノの前の常連", "gambler", False, (10.5, 1, 88.5), 90, ["casino_front"], ["drunk"])
    return out


def marguerite(path):
    with open(path, encoding="utf-8") as f:
        d = json.load(f, object_pairs_hook=OrderedDict)
    d["_comment"] = ("マルグリット（Phase 0-A 8章「補完したNPC」：療養所で暮らす女性。リリアの母。花を育てている。リリアを「親切な受付の"
                     "お嬢さん」だと思っている。穏やか。14年前の秘蹟で、娘の記憶をなくした）。エンディングの場面の役者（12月7日）。"
                     "12月21日のご指示「もともとの設計書にいたはずのNPCが足りないです」で、療養所の2階の自分の部屋にも立つようにした"
                     "（docs/map_style.md「マルグリットは療養所の2階の自分の部屋（x −100、+8、z −18）」。南の扉を向く）。台詞は12章の"
                     "情報公開の管理表のとおり、エンディングまでは娘のことを言わない（毎朝来る受付のお嬢さんのことだけ）。見た目は "
                     "tools/artgen/make_ending_npcs.py【補完】")
    out = OrderedDict()
    for k, v in d.items():
        out[k] = v
        if k == "expressions":
            out["home"] = OrderedDict([("place", "conelia"), ("pos", [-99.5, 8, -17.5]), ("yaw", 0)])
            out["roles"] = ["sanatorium"]
    return out


# ================================================================ 会話
def dialogues():
    out = OrderedDict()
    # ---- ハーヴィ
    nodes = OrderedDict()
    nodes["s1"] = node("いらっしゃいませ。個人倉庫の窓口でございます", choices=[
        choice("倉庫を開く", actions=[OrderedDict([("type", "amemaru:open_storage"), ("access", "box")])]),
        choice("届いた品を受け取る", actions=[OrderedDict([("type", "amemaru:open_storage"), ("access", "receive")])]),
        choice("倉庫のことを聞く", "q1"),
        choice("またね")])
    nodes.update(chain("q", [
        "こちらの封印箱は古代のもので、契約なさったご本人の糸にしか応えません",
        "ですから、どなたの品も、決して取り違えはいたしません",
        "市場でお買いになった品は、こちらの受け取り口にお届けしております",
        "地下の小部屋の封印箱からも、同じ倉庫が開けます",
        "お預かりいたしました品は、わたくしが命に代えてもお守りいたします"], {5: "smile"}))
    out["harvey/default"] = dialogue(
        "倉庫番ハーヴィ（Phase 0-A 8章「〜でございます」・口ぐせ「お預かりいたしました」）。12月21日。個人倉庫の画面を開く"
        "（amemaru:open_storage）。倉庫のこと（7章：古代の封印箱は契約した本人の糸にしか反応しない）。台詞は【補完】",
        "harvey", 10, nodes)
    out["harvey/epilogue"] = epilogue("harvey", "ハーヴィ", [
        "おかえりなさいませ。皆さまの品は、ひとつ残らず無事でございます",
        "ガルド様が、団員のお名前をおひとりずつ呼んでおられましたね",
        "わたくしも騎士団の帳簿で、あの方々のお名前をお預かりしておりました",
        "お預かりいたしました。……皆さまの、これからの日々も"], {4: "smile"})

    # ---- マルタ
    nodes = OrderedDict()
    nodes["s1"] = node("いらっしゃい！　ちゃんと食べてるかい？", expression="laugh", choices=[
        choice("店を見る", actions=open_shop("general")),
        choice("街の話を聞く", "r1"),
        choice("またね")])
    nodes.update(chain("r", [
        "回復薬と帰還の羽根は、塔へ行く前に買っておくんだよ！",
        "塔で拾った素材なら、うちで買い取るからね。ほかの店は買わないよ",
        "リリアちゃんたら、放っておくとすぐ食事を抜くんだから。困った子だよ",
        "うちのペトラは魚料理が得意でね。あたしより上手なんだよ",
        "あんたも、倒れる前にちゃんと食べな！"], {5: "laugh"}))
    out["marta/default"] = dialogue(
        "雑貨屋の店主マルタ（Phase 0-A 8章「〜だよ！」・口ぐせ「ちゃんと食べてるかい？」・リリアの食事の世話をする母代わり・ペトラの母）。"
        "12月21日。雑貨屋の画面を開く（amemaru:open_shop。塔の素材の買い取りは雑貨屋だけ）。台詞は【補完】", "marta", 10, nodes)
    out["marta/epilogue"] = epilogue("marta", "マルタ", [
        "おかえり！　よく帰ってきたね！",
        "リリアちゃんがね、今朝は泣きながら、朝ごはんを三杯もおかわりしたんだよ",
        "あんたも、ちゃんと食べるんだよ！"], {1: "laugh", 3: "laugh"})

    # ---- フィン
    nodes = OrderedDict()
    nodes["s1"] = node("やあ、フリーマーケットへようこそ。相場は生き物なんだ", choices=[
        choice("取引所を開く", actions=[OrderedDict([("type", "amemaru:open_market")])]),
        choice("露店を増やす寄付", actions=[OrderedDict([("type", "amemaru:open_donation")])]),
        choice("市場のことを聞く", "m1"),
        choice("またね")])
    nodes.update(chain("m", [
        "出品はみんな、ひとつの台帳に載る。街のどこからでも見られるよ",
        "「市場の手帳」があれば、取引所を持ち歩ける。リリアさんがくれるんだ",
        "露店を借りれば自分の店が出せる。屋根の上に、店の名前が出るんだよ",
        "値段は相場の半分から2倍まで。売れた数で、次の日の相場が動くんだ",
        "数字を見てるとさ、街の元気がわかるんだよ"], {5: "grin"}))
    out["fin/default"] = dialogue(
        "市場監督フィン（Phase 0-A 8章：数字が好きな若い商人。口ぐせ「相場は生き物なんだ」。7章：露店の貸し出し・取引所・相場表、"
        "寄付で露店が増える）。12月21日。取引所（amemaru:open_market）と、露店を増やす寄付（amemaru:open_donation）。台詞は【補完】",
        "fin", 10, nodes)
    out["fin/epilogue"] = epilogue("fin", "フィン", [
        "見てよ、この相場表。昨日から、街じゅうの数字が上向きなんだ",
        "人が笑うと、市場も元気になる。相場は生き物なんだ",
        "……ありがとう。この街を、守ってくれて"], {1: "grin"})

    # ---- ティナ
    nodes = OrderedDict()
    nodes["s1"] = node("あ、あの……結びの教会へ、ようこそ……", choices=[
        choice("「これまでの記録」を見る", actions=[OrderedDict([("type", "amemaru:open_replay")])]),
        choice("教会のことを聞く", "c1"),
        choice("またね")])
    nodes.update(chain("c", [
        "あ、あの……「これまでの記録」には、この街で起きたことが残っています",
        "ご自分が見たことも、見られなかったことも、思い返せるんです",
        "大結晶の記憶の石と、同じものなんです。……わたし、ここの係なので",
        "セレナさまは、すごい方なんです。わたしも、いつか……",
        "……な、なんでもないです。ご、ごゆっくり"], {4: "smile"}))
    out["tina/default"] = dialogue(
        "教会の見習いティナ（Phase 0-A 8章：15歳。人見知りだが勤勉。「あ、あの……」から話し始める。セレナを尊敬している）。12月21日。"
        "「これまでの記録」（7章の教会の役割。amemaru:open_replay）。台詞は【補完】", "tina", 10, nodes)
    out["tina/epilogue"] = epilogue("tina", "ティナ", [
        "あ、あの……おかえりなさい",
        "「これまでの記録」に、新しい一頁が増えました",
        "セレナさまの鐘、とてもきれいでした。……わたしも、いつか鳴らしたいです"], {3: "smile"})

    # ---- マルグリット（エンディングまでは、娘のことを言わない）
    nodes = OrderedDict()
    nodes["s1"] = node("あら、お客さま？　こんな所まで、ようこそ", "s2", "smile")
    nodes["s2"] = node("わたしはマルグリット。ここで、花を育てているの", choices=[
        choice("花のことを聞く", "f1"),
        choice("またね")])
    nodes.update(chain("f", [
        "窓辺の花はね、毎朝ギルドの受付のお嬢さんが、水をくれるの",
        "毎朝、「はじめまして」って言うのよ。ふふ、おかしな子でしょう？",
        "……でもね、あの子の声を聞くと、なぜか胸があたたかくなるの",
        "セレナさまも、よく様子を見に来てくださるのよ"], {3: "smile"}))
    out["marguerite/default"] = dialogue(
        "療養所のマルグリット（Phase 0-A 8章：花を育てている。リリアを「親切な受付のお嬢さん」だと思っている。穏やか）。12月21日。"
        "12章の情報公開の管理表「リリアの母のこと：第1章は△（毎朝療養所へ行く）」のとおり、娘のことは言わない。台詞は【補完】",
        "marguerite", 10, nodes)
    out["marguerite/after"] = dialogue(
        "エンディングのあとのマルグリット（コネリアの場面「……リリア？　おかえり」のあと。いつもの会話）。12月21日。台詞は【補完】",
        "marguerite", 20, chain("a", [
            "あら、こんにちは。今朝もリリアが、花に水をくれたのよ",
            "あの子ったら、毎朝「ただいま」って言うの。……ふふ",
            "わたしも毎朝、「おかえり」って言うのよ"], {1: "smile", 3: "smile"}),
        conditions=OrderedDict([("flags_any", [EPILOGUE])]))
    out["marguerite/epilogue"] = epilogue("marguerite", "マルグリット", [
        "……あら、あなた。少し、聞いてくださる？",
        "娘がね、帰ってきたの。……ずっと、そばにいてくれたのに",
        "十四年も、待たせてしまったわ",
        "これからは毎朝、「おかえり」って言えるの"], {1: "tears", 4: "smile"})

    # ---- 商店街の12軒の店の人（茶と香辛料は下で）
    for key, trade, name, title, _, _, _, person, greeting, lines in SHOPKEEPERS:
        nodes = OrderedDict()
        nodes["s1"] = node(greeting, choices=[
            choice("店を見る", actions=open_shop(trade)),
            choice("話を聞く", "t1"),
            choice("またね")])
        nodes.update(chain("t", lines))
        out[key + "/default"] = dialogue(
            "商店街の%s・%s（12月21日。名前・人物・台詞は【補完】：%s）。店の画面を開く（amemaru:open_shop）"
            % (title, name, person), key, 10, nodes)

    # ---- ヤスミナ（茶と香辛料。度数の高いお酒は、12月21日の2回目のご指示でギルドの酒場のグスタフが売ることにした）
    nodes = OrderedDict()
    nodes["s1"] = node("いらっしゃい。香りは旅の記憶よ", choices=[
        choice("店を見る", actions=open_shop("tea")),
        choice("話を聞く", "t1"),
        choice("またね")])
    nodes.update(chain("t", [
        "南の町から香辛料を運んでいたの。交易が細って、ここに根をおろしたのよ",
        "香草茶を飲めば、MPが少し戻るわ。塔のおともにどうぞ",
        "どの茶葉にもね、生まれた土地の香りが残っているのよ"]))
    out["yasmina/default"] = dialogue(
        "商店街の茶と香辛料の店主ヤスミナ（12月21日。名前・人物・台詞は【補完】）。店の画面を開く（amemaru:open_shop）",
        "yasmina", 10, nodes)

    # ---- グスタフ（ギルドの酒場の主人。12月21日の2回目：度数の高いお酒を売る）
    nodes = OrderedDict()
    nodes["s1"] = node("……いらっしゃい。座っていけ。話くらいは聞く", choices=[
        choice("度数の高いお酒を買う", actions=open_shop("guild_tavern")),
        choice("店と施設の場所を聞く", "g1"),
        choice("噂を聞く", "r1"),
        choice("またね")])
    nodes.update(chain("g", [
        "商店街は中央広場の南だ。塔の素材は、雑貨屋のマルタが買い取る",
        "個人倉庫は、このギルドの東どなりだ。窓口のハーヴィに言え",
        "フリーマーケットは商店街の西だ。市場監督のフィンが仕切ってる",
        "工房は街の東だ。武器はドラン、防具はベルタ、装飾はオーレリアン",
        "カジノは商店街の南のほうの東側。教会と療養所は、街の西だ"]))
    nodes.update(chain("r", [
        "カジノの前の酔っぱらいは、昔は腕のいい勝負師だったらしい",
        "うちの強い酒を一本やれば、当たり台をしゃべるそうだ",
        "……一日三本までだとよ。飲ませすぎるな",
        "おれも昔は冒険者だった。……生きて帰る奴が、いちばん強い"]))
    out["gustav/default"] = dialogue(
        "ギルドの酒場の主人グスタフ（12月21日。名前・人物・台詞は【補完】）。度数の高いお酒の店（12月21日の2回目のご指示「度数の"
        "高いお酒はグスタフからの購入に変更する」。amemaru:open_shop）・街の店と施設の場所（商店街・個人倉庫・フリーマーケット・"
        "工房・カジノ・教会）・噂", "gustav", 10, nodes)

    # ---- 酒に飲まれたギャンブラー
    has = "amemaru:gambler/has_liquor"
    told = "amemaru:gambler/told_all"
    heard = "amemaru:gambler/heard"
    closed = "amemaru:gambler/closed"
    nodes = OrderedDict()
    nodes["s1"] = node("……ヒック。なんだ、おまえも負けに来たのか", choices=[
        choice("度数の高いお酒を渡す", "d1", actions=[OrderedDict([("type", "amemaru:gambler_drink")])],
               conditions=OrderedDict([("flags_all", [has]), ("flags_none", [told, closed])])),
        choice("当たり台のことを聞く", "a1"),
        choice("今日聞いた話をもう一度", "r1", conditions=OrderedDict([("flags_all", [heard])])),
        choice("またね")])
    nodes["d1"] = node("{gambler_hint}", "d2", "drunk")
    nodes["d2"] = node("{gambler_more}")
    nodes.update(chain("a", [
        "当たり台？　……タダでしゃべるわけねえだろ",
        "喉が焼けるような強い酒がありゃ、口がすべるかもな。……ヒック",
        "ギルドの酒場のグスタフが、いいのを置いてる。一本でひとつ、しゃべってやらあ",
        "三本ありゃ、台まで教えてやるよ。……ま、一日三本までだがな"], {2: "drunk"}))
    nodes["r1"] = node("{gambler_recap}", "r2")
    nodes["r2"] = node("……あとは自分の目で確かめな。ヒック")
    out["gambler/default"] = dialogue(
        "酒に飲まれたギャンブラー（12月21日のご指示）。度数の高いお酒を渡すと（amemaru:gambler_drink）、その日の当たり台のヒントを"
        "1つ（{gambler_hint}。①島 ②島の番号のどちらの半分か ③台番号のおしまいの数字。1人1日3本まで）。{gambler_recap} は今日聞いた"
        "ヒントのまとめ。条件の amemaru:gambler/* は立てる印ではなく、いまの様子（casino/GamblerService）。台詞は【補完】",
        "gambler", 10, nodes)
    out["gambler/told_all"] = dialogue(
        "酒に飲まれたギャンブラー：今日のヒントを3つとも聞いたあと（12月21日）。台詞は【補完】", "gambler", 12, OrderedDict([
            ("s1", node("……もう全部しゃべっちまったよ。続きは明日だ。ヒック", expression="drunk", choices=[
                choice("今日聞いた話をもう一度", "r1"),
                choice("またね")])),
            ("r1", node("{gambler_recap}", "r2")),
            ("r2", node("……あとは自分の目で確かめな"))]),
        conditions=OrderedDict([("flags_all", [told])]))
    out["gambler/closed"] = dialogue(
        "酒に飲まれたギャンブラー：カジノが開く前・遊べる台がないとき（12月21日）。お酒は受け取らない。台詞は【補完】", "gambler", 14,
        chain("s", ["……ヒック。カジノが開くのを待ってるんだ",
                    "開いたら、また来な。当たり台なら、この鼻がかぎつけるぜ"]),
        conditions=OrderedDict([("flags_all", [closed])]))
    return out


# ================================================================ 言葉
def lang_groups():
    item = OrderedDict([
        ("item.amemaru.strong_liquor", "度数の高いお酒"),
        ("item.amemaru.strong_liquor.desc", "喉が焼けるほど強いお酒。カジノの前の酔っぱらいが、これに目がない"),
    ])
    gambler = OrderedDict([
        ("message.amemaru.gambler.gave", "度数の高いお酒を渡した（今日 %s／%s 本目）"),
        ("gambler.amemaru.floor.base", "地下の"),
        ("gambler.amemaru.floor.new", "2階の"),
        ("gambler.amemaru.hint1.hot", "……ヒック。今日いちばん出るのは、%s「%s」の島だ"),
        ("gambler.amemaru.hint1.even", "今日はまあまあだな。いちばんましなのは、%s「%s」の島だ"),
        ("gambler.amemaru.hint1.cold", "今日はどこも渋いぜ。それでも%s「%s」の島が、まだましだ"),
        ("gambler.amemaru.hint2.low", "その島の、番号の若いほうの半分だ。……ヒック"),
        ("gambler.amemaru.hint2.high", "その島の、番号の大きいほうの半分だ。……ヒック"),
        ("gambler.amemaru.hint3", "台の番号の、おしまいの数字は「%s」だ。まちがいねえ"),
        ("gambler.amemaru.more", "……もう一杯ありゃ、もっと思い出せるかもな"),
        ("gambler.amemaru.last", "……あとは、おまえの運しだいだ。ヒック"),
        ("gambler.amemaru.failed", "……ん？　酒はどこだ。ヒック"),
        ("gambler.amemaru.half.low", "若い"),
        ("gambler.amemaru.half.high", "大きい"),
        ("gambler.amemaru.recap.none", "……まだ何も話しちゃいねえよ"),
        ("gambler.amemaru.recap.1", "今日の当たりは、%s「%s」の島だ"),
        ("gambler.amemaru.recap.2", "今日の当たりは、%s「%s」の島の、番号の%sほうの半分だ"),
        ("gambler.amemaru.recap.3", "%s「%s」の島の、番号の%sほうの半分。おしまいの数字は「%s」だ"),
    ])
    # 目じるしのキー → その後ろに並べる新しいキー
    return [("item.amemaru.job_change_token", item), ("message.amemaru.keeper.refine_enhanced", gambler)]


def apply_lang(path, groups):
    with open(path, encoding="utf-8") as f:
        data = json.load(f, object_pairs_hook=OrderedDict)
    pending = OrderedDict()
    for _, group in groups:
        pending.update(group)
    out = OrderedDict()
    for key, value in data.items():
        if key in pending:
            out[key] = pending.pop(key)
        else:
            out[key] = value
        for anchor, group in groups:
            if anchor == key:
                for k in group:
                    if k in pending and k not in data:
                        out[k] = pending.pop(k)
    for k, v in pending.items():
        out[k] = v
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write("\n")


def main():
    written = []
    for key, d in npcs().items():
        written.append(write("npcs/%s.json" % key, d))
    mg = os.path.join(DATA, "npcs", "marguerite.json")
    written.append(write("npcs/marguerite.json", marguerite(mg)))
    for key, d in dialogues().items():
        check(key, d)
        written.append(write("dialogues/%s.json" % key, d))
    groups = lang_groups()
    for name in ("ja_jp.json", "en_us.json"):
        apply_lang(os.path.join(LANG, name), groups)
    # ヒントの言葉の長さ（いちばん長い島の名前を入れて、吹き出しの60字に収まるか）
    longest = max(["輝きの塔", "P 結び目の森 甘", "ノットランプ", "星詠みの塔", "沈黙の湖 LT", "月影の大鐘"], key=len)
    for k, v in groups[1][1].items():
        filled = v.replace("%s", "2階の", 1).replace("%s", longest, 1).replace("%s", "大きい", 1).replace("%s", "0", 1)
        if len(filled) > 60:
            raise SystemExit("ヒントの言葉が長すぎます：" + k + "（" + str(len(filled)) + "字）")
    print("\n".join(os.path.relpath(p, ROOT) for p in written))
    print("NPC", len(npcs()) + 1, "・会話", len(dialogues()))


if __name__ == "__main__":
    main()
