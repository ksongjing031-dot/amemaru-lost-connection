"""最終決戦の段階3「問いかけ」・NULLとの対話・段階4「最終断絶」・段階5「結び」のデータ（場面と言葉）を書き出す
（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その19の2の2）。

  python3 tools/datagen/build_finale2_data.py  # その19の2 のデータ
  python3 tools/datagen/build_finale3_data.py

Phase 0-A 17章（確定の言葉はそのまま使う）：
  3 問いかけ（約5分）：戦闘が止まり、NULLが全員に問う。答えと寄せ書きが光になってコアへ流れ込み、20日間のコネクション量が「決戦の加護」に
    変わる。確定の問い「傷つくと知っていながら、なぜ誰かとつながろうとするのですか」。答えの選択肢4つ（確定）と、20字以内の自由記述（任意）。
    NULLの返答は、一番多かった答えに合わせて変わる。どれでも同じ結末へ進む【補完：返答の台詞】
  NULLとの対話（段階3と4の間。確定の台詞）
  4 最終断絶（約10分）：HUD・名前・パーティ表示がすべて消える。声とつながりだけが頼り。各地の「結び直し」の数が積み上がり、しきい値を
    超えるとNULLの核が現れる
  5 結び（1分）：サーバー全体のカウントダウン（3・2・1）に合わせ、全員が「結び」キーを押す。全員の光がNULLの核を貫く
  NULLは倒されるだけでなく、最後は自ら核を差し出すようにも見える（どちらにも取れる描き方）。NULLは最後に光の中へほどけ、リンク・コアに
  溶け込むように消える（完全に消えたかは描かない）
明かす順番（0-A 12章）：
  - まだ出さない：エンディングの台詞（マルグリット・リリアの「ただいま」・ガルドの団員の名前・ドランの金槌・エルネストの石板・
    リンク・コアの最後の台詞・ノアの「またね」・「この先は、まだ誰も知らない」）。ノアの正体（ずっと出さない）
  - NULL は です・ます で話し、「！」は使わない（確定の対話の台詞はそのまま）
"""
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import LANG, DEFS, write  # noqa: E402
from build_floor6_data import flags, sub  # noqa: E402

# まだ出さない言葉（エンディング・ノアの正体）
NG_WORDS = ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "おかえり", "ただいま", "三つ目の名前", "呼び声に、応えて",
            "役目は終わりました", "またね", "まだ、そこにいたのか", "この先は、まだ誰も知らない", "再びつながりを取り戻す")

# ---------------------------------------------------------------- 確定の言葉（0-A 17章。一字も変えない）

QUESTION = "傷つくと知っていながら、なぜ誰かとつながろうとするのですか"
ANSWERS = ["それでも、会いたいから", "傷ついても、忘れたくないから", "ひとりより、楽しかったから", "わからない。でも、ここにいる"]
DIALOGUE = [
    ("NULL", "……理解できません。痛みは、消せるのです"),
    ("セレナ（大結晶越しに）", "消せません。わたくしは、それを知っています。痛みを消せば、愛も消えるのです"),
    ("ドラン", "痛ぇよ。でもな、あいつと打った日々ごと捨てる気はねぇ"),
    ("リリア", "忘れられても、また『はじめまして』から始めればいいんです"),
    ("ガルド", "仲間を失うのは怖い。だが、仲間のいない俺など、想像もしたくない"),
    ("ノア", "……知ってるよ。あなたは、守りたかったんだよね"),
    ("NULL", "……わた　しは、まもり　たかっ　た"),
    ("NULL", "……ならば、見届けましょう。あなたがたの、答えを"),
]

# NULL の返答（一番多かった答えで変わる。どれでも同じ結末へ）【補完】。対話の前なので、NULL が何を守ろうとしたかは言わない
NULL_REPLIES = [
    "……会いたい。切れると知っていて、それでも、ですか",
    "……忘れたくない。痛みと一緒に、覚えているというのですね",
    "……楽しかった。その一言のために、何度でも傷つくのですか",
    "……わからないまま、ここにいる。それが、答えなのですか",
]


def says(speaker, text, ticks):
    s = sub(text, ticks)
    s["speaker"] = speaker
    return s


def sound(name, volume=1.0, pitch=1.0):
    return OrderedDict([("type", "amemaru:sound"), ("sound", name), ("volume", volume), ("pitch", pitch)])


def title(text, subtitle, ticks):
    return OrderedDict([("type", "amemaru:title"), ("title", text), ("subtitle", subtitle), ("ticks", ticks)])


def event(comment, name, steps):
    return OrderedDict([
        ("_comment", comment),
        ("title", name),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])


def question_event():
    return event(
        "最終決戦の段階3「問いかけ」の問い（0-A 17章。tower/finale/FinaleQuestion が、戦いが止まって3秒後に、どこにいる人の画面にも流す。"
        "20階の人もコネリアの人も見るので、カメラは動かさない）。確定の問いはそのまま。前の2行と NULL の前置きは【補完】。"
        "場面のあと、答えの画面が開く",
        "NULLの問いかけ",
        [
            sound("minecraft:block.amethyst_block.resonate", 1.0, 0.6),
            sub("戦いが止まった。白い長衣の人影が、ひとりひとりを見つめている。", 100),
            sub("……どこにいても、その声は聞こえた。", 70),
            says("NULL", "……ひとつだけ、聞かせてください", 80),
            says("NULL", QUESTION, 160),
            flags("amemaru:story/finale_question_seen"),
        ])


def dialogue_event():
    steps = [
        sound("minecraft:block.beacon.ambient", 1.0, 1.4),
        sub("答えの光が、リンク・コアへ流れこんでいく。白い長衣の人影は、それを見上げていた。", 100),
    ]
    for i, (speaker, text) in enumerate(DIALOGUE):
        if speaker.startswith("セレナ"):
            steps.append(sub("大結晶の光の向こうから、声が届いた。", 70))
        if speaker == "ドラン":
            steps.append(sub("コネリアのあちこちから、声が重なっていく。", 70))
        if speaker == "ノア":
            steps.append(sub("……すぐそばで、ノアの声がした。", 70))
        ticks = 80 + len(text) * 3
        steps.append(says(speaker, text, ticks))
        if i == 6:
            steps.append(sub("白い長衣の人影が、わずかに揺れた。", 80))
    steps.append(flags("amemaru:story/finale_dialogue_seen"))
    return event(
        "NULLとの対話（0-A 17章「段階3と4の間に入れます」。確定の台詞はそのまま。セレナは大結晶越しに）。tower/finale/FinaleQuestion が、"
        "決戦の加護が決まったあとに、どこにいる人の画面にも流す。台詞の間の地の文は【補完】。ノアの正体には触れない",
        "NULLとの対話",
        steps)


def severance_event():
    return event(
        "最終決戦の段階4「最終断絶」の始まり（0-A 17章「HUD・名前・パーティ表示がすべて消える。声とつながりだけが頼り」）。"
        "tower/finale/FinaleSeverance が、どこにいる人の画面にも流す。地の文は【補完】",
        "最終断絶",
        [
            title("段階4　最終断絶", "声と、つながりだけを頼りに", 100),
            sound("minecraft:block.beacon.deactivate", 1.4, 0.5),
            sub("白い静けさが、世界じゅうに広がっていく。", 90),
            sub("名前も、仲間の印も、何も見えない。……声と、つながりだけが残った。", 110),
            sub("切れたら、近くの誰かとしゃがんで結び直す。その数が積み上がれば、きっと届く。", 110),
            flags("amemaru:story/finale_severance_seen"),
        ])


def core_event():
    return event(
        "最終決戦の段階5「結び」の始まり（NULL の核が現れる。0-A 17章「NULLは倒されるだけでなく、最後は自ら核を差し出すようにも見える。"
        "倒したのか、受け入れたのか、どちらにも取れる描き方にする」）。地の文は【補完】。この場面のあと、全員の画面に合図（3・2・1）",
        "NULLの核",
        [
            sound("minecraft:block.amethyst_block.chime", 1.4, 0.8),
            sub("結び直された糸が、光になって集まっていく。", 90),
            sub("白い長衣の胸に、小さな光の核が浮かびあがった。", 90),
            sub("NULLは両手をおろし、それを差し出すように、静かに立っている。", 110),
            sub("……合図に合わせて、みんなで結ぼう。", 80),
            flags("amemaru:story/finale_core_seen"),
        ])


def pierce_event():
    return event(
        "最終決戦の段階5「結び」の終わり（0-A 17章「全員の光がNULLの核を貫く」「NULLは最後に光の中へほどけ、リンク・コアに溶け込むように"
        "消える。完全に消えたかは描かない」）。地の文は【補完】。このあとのエンディング（リンク・コアの再起動から）は、その19の3",
        "結び",
        [
            sound("minecraft:block.beacon.power_select", 1.6, 1.2),
            sub("すべての光がひとつになって、NULLの核を貫いた。", 100),
            sub("白い長衣が、光の中へほどけていく。", 90),
            sub("その光は、リンク・コアへ溶けこむように、消えていった。", 110),
            flags("amemaru:story/finale_pierce_seen"),
        ])


EVENTS = OrderedDict([
    ("question", question_event),
    ("dialogue", dialogue_event),
    ("severance", severance_event),
    ("core", core_event),
    ("pierce", pierce_event),
])

# ---------------------------------------------------------------- 言葉

LANG_FINALE = OrderedDict([("finale.amemaru.question.text", QUESTION)])
for i, a in enumerate(ANSWERS):
    LANG_FINALE["finale.amemaru.answer.%d" % i] = a
LANG_FINALE.update([
    ("finale.amemaru.question.open", "NULLの問いかけ ― 答えの画面で答えよう（%s秒。閉じても「結び」キーで開ける）"),
    ("finale.amemaru.question.answered", "答えが、光になった ― %s"),
    ("finale.amemaru.question.result", "答え：「" + ANSWERS[0] + "」%s人・「" + ANSWERS[1] + "」%s人・「" + ANSWERS[2] + "」%s人・「"
     + ANSWERS[3] + "」%s人"),
    ("finale.amemaru.question.refused.closed", "今は答えられない（答えの受付の外）"),
    ("finale.amemaru.question.refused.already", "もう答えた"),
    ("finale.amemaru.question.refused.bad_choice", "答えを選んでください"),
    ("finale.amemaru.question.refused.too_long", "ひとことは%s字まで"),
])
for i, r in enumerate(NULL_REPLIES):
    LANG_FINALE["finale.amemaru.null_reply.%d" % i] = r
LANG_FINALE.update([
    ("finale.amemaru.blessing.flow", "答えと寄せ書きが光になって、リンク・コアへ流れこんだ。20日間のつながりが、決戦の加護に変わる"),
    ("finale.amemaru.blessing.detail", "決戦の加護 %s%%（輝き段階 %s・加護の星 %s・零化 −%s%%%s）― 受けるダメージ −%s%%・零化の障壁 −%s%%"),
    ("finale.amemaru.blessing.broken", "・大結晶が砕けた"),
    ("finale.amemaru.severance.begin", "段階4「最終断絶」― HUDも名前も消えた。切れたら、近くの誰かとしゃがんで結び直せ（結び直し%s回で、"
     "NULLの核が現れる）"),
    ("finale.amemaru.severance.pulse", "最終断絶の波 ― つながりが切れた。近くの誰かと、しゃがんで結び直そう（結び直し %s／%s）"),
    ("finale.amemaru.severance.progress", "結び直しが、積み上がっていく（%s／%s）"),
    ("finale.amemaru.musubi.core", "段階5「結び」― NULLの核が現れた。合図に合わせて「結び」キーを押そう"),
    ("finale.amemaru.musubi.again", "光が届かなかった……もう一度、合図に合わせて結ぼう"),
    ("finale.amemaru.musubi.pressed", "結んだ ― あなたの光が、核へ伸びていく"),
    ("finale.amemaru.musubi.wait", "まだ早い ― 合図の「結べ！」に合わせて押そう"),
    ("finale.amemaru.musubi.pierce", "%s人の光が、NULLの核を貫いた"),
    ("finale.amemaru.musubi.pierce_words", "寄せ書きのことばが光になって、NULLの核を貫いた"),
])
LANG_HUD = OrderedDict([
    ("hud.amemaru.finale.answers", "答えた人 %s／%s"),
    ("hud.amemaru.finale.answer_key", "〔%s〕で答える（残り %s）"),
    ("hud.amemaru.finale.answered", "答えた：%s"),
    ("hud.amemaru.finale.blessing", "決戦の加護 %s%%（受けるダメージ −%s%%）"),
    ("hud.amemaru.finale.musubi_key", "合図で〔%s〕を押して結ぶ（光 %s）"),
    ("hud.amemaru.finale.musubi_done", "結んだ（光 %s）"),
    ("hud.amemaru.finale.musubi_now", "結べ！"),
    ("hud.amemaru.finale.musubi_press", "〔%s〕を押す"),
])
LANG_SCREEN = OrderedDict([
    ("screen.amemaru.finale_question.title", "NULLの問いかけ"),
    ("screen.amemaru.finale_question.text", "ひとこと"),
    ("screen.amemaru.finale_question.send", "答える"),
    ("screen.amemaru.finale_question.text_hint", "ひとこと（%s字まで・なくてもよい。光の中に流れる）"),
    ("screen.amemaru.finale_question.foot", "締め切りまで %s:%s ― 閉じても〔%s〕で開ける"),
])
LANG_KEY = OrderedDict([("key.amemaru.musubi", "結び（最終決戦の合図・問いかけに答える）")])
LANG_ADMIN = OrderedDict([
    ("commands.amemaru.finale.status.question", "・問いかけ：段取り %s・答えた %s人（%s・%s・%s・%s）・返答 %s"),
    ("commands.amemaru.finale.status.blessing", "・決戦の加護 %s（輝き段階 %s・加護の星 %s）"),
    ("commands.amemaru.finale.status.severance", "・最終断絶：結び直し %s／%s・波 %s回／結び：段取り %s・合図 %s回・光 %s"),
    ("commands.amemaru.finale.answers.head", "問いかけの答え：%s人（1：%s・2：%s・3：%s・4：%s）"),
    ("commands.amemaru.finale.answers.line", "・%s：%s %s%s"),
    ("commands.amemaru.finale.answered", "%s人の答えを入れた"),
    ("commands.amemaru.finale.hidden", "%s人の自由記述を隠した"),
    ("commands.amemaru.finale.unhidden", "%s人の自由記述を戻した"),
])


def lang_entries():
    after = OrderedDict()
    after["finale.amemaru.supply.took"] = LANG_FINALE
    after["hud.amemaru.finale.barrier"] = LANG_HUD
    after["screen.amemaru.board.title"] = LANG_SCREEN
    after["key.amemaru.unique_skill"] = LANG_KEY
    after["commands.amemaru.finale.status.invasion"] = LANG_ADMIN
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
    for build in EVENTS.values():
        walk(build())
    walk(lang_entries())
    for t in texts:
        if t.startswith("amemaru:") or t.startswith("minecraft:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))
    # NULL の言葉（確定の対話の台詞のほか）：です・ます、「！」なし。対話の前（問い・返答）は「守る」を言わない
    for build in EVENTS.values():
        for step in build()["steps"]:
            if step.get("speaker") == "NULL" and ("！" in step["text"] or "!" in step["text"]):
                raise SystemExit("NULL の言葉に「！」があります：" + step["text"])
    for t in [QUESTION] + NULL_REPLIES + [s["text"] for s in question_event()["steps"] if s.get("speaker") == "NULL"]:
        if "守" in t or "まもり" in t:
            raise SystemExit("対話の前の NULL の言葉に「守る」があります：" + t)
        if "！" in t or "!" in t:
            raise SystemExit("NULL の言葉に「！」があります：" + t)
    # 確定の台詞が、そのまま入っているか
    dialogue = dialogue_event()["steps"]
    for speaker, text in DIALOGUE:
        if not any(s.get("speaker") == speaker and s.get("text") == text for s in dialogue):
            raise SystemExit("確定の対話の台詞がありません：" + speaker + "「" + text + "」")
    if not any(s.get("text") == QUESTION for s in question_event()["steps"]):
        raise SystemExit("確定の問いがありません")
    for build in EVENTS.values():
        for step in build()["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています：" + step["text"])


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


def main():
    check_words()
    for name, build in EVENTS.items():
        write(os.path.join(DEFS, "story_events/floor20", name + ".json"), build())
    merge_lang()
    print("events", len(EVENTS), "lang", sum(len(v) for v in lang_entries().values()))


if __name__ == "__main__":
    main()
