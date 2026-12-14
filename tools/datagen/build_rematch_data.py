"""2回目からの最終決戦（12月14日。ご指示「2回目以降、ラスボスをコマンドなしで行えるように仕組みを用意する」）の、ガルドの会話と言葉。

  python3 -I tools/datagen/build_rematch_data.py

ご判断（12月14日）：
  - くり返す所：エンディングまで。ただし、エンディングとスタッフロールはとばせる（Esc）
  - 加わる人：参加を選んだ人だけ
  - 始め方：ガルドに話して始める
  - 報酬：称号とユニーク装備は、2回目の参加ならなし。一人一回は手に入る

ガルドのいつもの会話（dialogues/gard/battle_roster.json。build_town_day19.py が書く）に、選択肢「もう一度の決戦」と、その先の場面を
足す（何度流しても同じになる。build_town_day19.py を流し直したら、これも流す）。会話の条件の印 amemaru:finale/rematch_* は、立てる
印ではなく、いまの様子から決まる（FinaleRematch#flag）。{rematch_state} は、いまの様子のひとこと。台詞は【補完】。
言葉は日本語と英語の言語ファイルに書く（2つの表は同じ中身）。
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")
LANG = [os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang", n) for n in ("ja_jp.json", "en_us.json")]

F = "amemaru:finale/rematch_"


def act(what, **extra):
    a = {"type": "amemaru:finale_rematch", "do": what}
    a.update(extra)
    return [a]


MENU_CHOICE = {"text": "もう一度の決戦", "next": "m0", "conditions": {"flags_all": [F + "menu"]}}

# 吹き出し（文のある場面）は、会話ぜんぶで16まで（DialogueDef。もとの10に、ここで5つ足す）。1吹き出しは60字まで・選択肢は40字まで
NODES = {
    "m0": {"expression": "stern", "text": "……あの中枢へ、もう一度か。{rematch_state}",
           "choices": [
               {"text": "決戦に挑む（皆に呼びかける）", "next": "m1", "conditions": {"flags_all": [F + "available"]}},
               {"text": "呼びかけに加わる", "next": "m_join", "conditions": {"flags_all": [F + "joinable"], "flags_none": [F + "joined"]},
                "actions": act("join")},
               {"text": "加わるのをやめる", "next": "m_quit", "conditions": {"flags_all": [F + "open", F + "joined"]}},
               {"text": "なんでもない", "next": "bye"},
           ]},
    "m1": {"expression": "stern", "text": "行くのは名乗り出た者だけだ。称号と欠片は、はじめて行く者にしか残らん。いつ発つ",
           "choices": [
               {"text": "すぐに（1分後に出陣）", "next": "m_called", "actions": act("start", minutes=1)},
               {"text": "仲間を待つ（5分後に出陣）", "next": "m_called", "actions": act("start", minutes=5)},
               {"text": "やめておく", "next": "bye"},
           ]},
    "m_called": {"text": "時が来たら、名乗り出た者を大結晶の前へ集める。……生きて戻れ。それが命令だ"},
    "m_join": {"text": "わかった。おまえの名前も、加えておく"},
    # 文のない場面（選択肢だけ。吹き出しに数えない）
    "m_quit": {"choices": [
        {"text": "加わるのをやめる", "next": "m_left", "conditions": {"flags_none": [F + "starter"]}, "actions": act("leave")},
        {"text": "呼びかけを取りやめる", "next": "m_left", "conditions": {"flags_all": [F + "starter"]}, "actions": act("cancel")},
        {"text": "やっぱり行く", "next": "bye"},
    ]},
    "m_left": {"text": "そうか。……また、いつでも来い"},
}

NOTE = ("。12月14日：選択肢「もう一度の決戦」（1回目の決戦とエンディングのあと。2回目からの最終決戦を、ガルドに話して始める・加わる・"
        "やめる。amemaru:finale_rematch。会話の条件の印 amemaru:finale/rematch_* は、いまの様子から決まる。{rematch_state} はいまの"
        "様子のひとこと。build_rematch_data.py が足す）【補完】")

TEXTS = {
    # 呼びかけ・加わる・やめる
    "finale.amemaru.rematch.invite": "%sさんが、もう一度の最終決戦を呼びかけました。%s分後に出陣します（加わる人だけ）",
    "finale.amemaru.rematch.join_button": "［加わる］",
    "finale.amemaru.rematch.join_hover": "押すと、もう一度の最終決戦に加わります（ガルドに話しても加われます）",
    "finale.amemaru.rematch.joined": "もう一度の最終決戦に加わりました（いま %s人）。",
    "finale.amemaru.rematch.joined_wait": "出陣のときに、大結晶の前へ呼ばれます。",
    "finale.amemaru.rematch.rookie": "はじめての決戦なので、決戦の称号と、ユニーク装備（まだだれも持っていなければ）を受けとれます",
    "finale.amemaru.rematch.veteran": "前の決戦に加わっているので、決戦の称号とユニーク装備は受けとれません",
    "finale.amemaru.rematch.joined_other": "%sさんが、もう一度の最終決戦に加わりました（いま %s人）",
    "finale.amemaru.rematch.left": "もう一度の最終決戦に加わるのをやめました",
    "finale.amemaru.rematch.left_other": "%sさんが、加わるのをやめました（いま %s人）",
    "finale.amemaru.rematch.cancelled": "%sさんが、もう一度の最終決戦の呼びかけを取りやめました",
    "finale.amemaru.rematch.no_one": "もう一度の最終決戦は、加わる人がいなかったので取りやめになりました",
    "finale.amemaru.rematch.reminder": "もう一度の最終決戦の出陣まで、あと1分です（いま %s人）。",
    "finale.amemaru.rematch.finished": "もう一度の最終決戦が終わりました（%s人）。ガルドに話せば、また挑めます",
    "finale.amemaru.rematch.ending_done": "もう一度の決戦は、これで終わりです。%s秒後にスタッフロールが流れます（Esc でとばせます）",
    "finale.amemaru.rematch.blocked_floor": "いまは、もう一度の最終決戦の最中です。加わった人しか20階へ行けません",
    "finale.amemaru.rematch.moved_out": "もう一度の最終決戦の最中なので、20階から塔の門へ戻りました（加わった人だけが20階にいられます）",
    "finale.amemaru.rematch.zero_wave": "零化の波を、街の祈りが %s%% 和らげた。決戦のコネクション量 −%s%%",
    # できないわけ（%s は、取りやめたあとの待ちの秒。使わない言葉もある）
    "finale.amemaru.rematch.why.ok": "呼びかけました",
    "finale.amemaru.rematch.why.disabled": "もう一度の最終決戦は、このサーバーでは使えません",
    "finale.amemaru.rematch.why.not_yet": "まだ最終決戦が終わっていません（もう一度挑めるのは、1回目の決戦とエンディングのあとです）",
    "finale.amemaru.rematch.why.busy": "いまは決戦かエンディングの最中です。終わってから呼びかけてください",
    "finale.amemaru.rematch.why.cooldown": "呼びかけが取りやめられたばかりです。あと%s秒待ってください",
    "finale.amemaru.rematch.why.not_built": "20階がまだ建っていません（管理者に知らせてください）",
    "finale.amemaru.rematch.why.not_open": "いまは、それはできません（加われるのは予告から四つの環まで。やめる・取りやめるのは予告の間だけ）",
    "finale.amemaru.rematch.why.already": "もう加わっています",
    "finale.amemaru.rematch.why.not_joined": "加わっていません",
    "finale.amemaru.rematch.why.starter": "呼びかけた人は、ガルドに話して、呼びかけを取りやめてください",
    "finale.amemaru.rematch.why.not_starter": "呼びかけを取りやめられるのは、呼びかけた人だけです",
    "finale.amemaru.rematch.why.bad_minutes": "出陣までの分は、1〜10分です",
    # ガルドの会話の {rematch_state}（ガルドの言葉で）【補完】
    "finale.amemaru.rematch.state.ok": "いまなら、だれでも皆に呼びかけられる",
    "finale.amemaru.rematch.state.open": "%sの呼びかけに、%s人が名乗り出た。出陣まで、あと%s秒",
    "finale.amemaru.rematch.state.running": "いま、%s人が中枢で戦っている",
    "finale.amemaru.rematch.state.busy": "いまは、まだ前の決戦が終わっていない",
    "finale.amemaru.rematch.state.cooldown": "呼びかけが取りやめられたばかりだ。あと%s秒、待て",
    "finale.amemaru.rematch.state.not_built": "20階への道が、まだ開いていない",
    "finale.amemaru.rematch.state.disabled": "いまは、あの中枢へは行けん",
    "finale.amemaru.rematch.state.not_yet": "まだ、あの決戦は終わっていない",
    # 場面をとばす（2回目からの決戦のエンディング）
    "hud.amemaru.story.skip": "Esc：とばす",
    # 管理者の finale status
    "commands.amemaru.finale.status.rematch": "・2回目からの決戦：最中 %s・呼びかけた人 %s・加わった人 %s人（はじめて %s人）・これまでの回数 %s・"
                                              "これまでの決戦に加わった人 %s人・いま呼びかけられるか %s",
}


def dialogue():
    path = os.path.join(DATA, "dialogues", "gard", "battle_roster.json")
    with open(path, encoding="utf-8") as f:
        d = json.load(f)
    if NOTE not in d["_comment"]:
        d["_comment"] += NOTE
    s1 = d["nodes"]["s1"]
    choices = [c for c in s1["choices"] if c.get("next") != "m0"]
    # 「なんでもない」の前に入れる（選択肢は1つの場面に4つまで）
    at = next((i for i, c in enumerate(choices) if c.get("next") == "bye"), len(choices))
    choices.insert(at, MENU_CHOICE)
    if len(choices) > 4:
        raise SystemExit(f"ガルドの会話の選択肢が {len(choices)} になります（4つまで）")
    s1["choices"] = choices
    for key in [k for k in d["nodes"] if k in NODES or k.startswith("m_") or k in ("m0", "m1", "m2")]:
        del d["nodes"][key]
    d["nodes"].update(NODES)
    bubbles = sum(1 for node in d["nodes"].values() if node.get("text"))
    if bubbles > 16:
        raise SystemExit(f"ガルドの会話の吹き出しが {bubbles}（16まで）")
    for node_id, node in d["nodes"].items():
        if len(node.get("choices", [])) > 4:
            raise SystemExit(f"場面「{node_id}」の選択肢が4つより多い")
        if len(node.get("text", "").replace("{player}", "")) > 60:
            raise SystemExit(f"場面「{node_id}」の文が60字より長い")
        for c in node.get("choices", []):
            if len(c["text"]) > 40:
                raise SystemExit(f"場面「{node_id}」の選択肢「{c['text']}」が40字より長い")
        for c in node.get("choices", []):
            if c["next"] not in d["nodes"]:
                raise SystemExit(f"場面「{node_id}」の選択肢の行き先「{c['next']}」がありません")
        if "next" in node and node["next"] not in d["nodes"]:
            raise SystemExit(f"場面「{node_id}」の行き先「{node['next']}」がありません")
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")
    return path


def lang():
    for path in LANG:
        with open(path, encoding="utf-8") as f:
            table = json.load(f)
        table.update(TEXTS)
        with open(path, "w", encoding="utf-8") as f:
            f.write(json.dumps(table, ensure_ascii=False, indent=2) + "\n")


def main():
    print(os.path.relpath(dialogue(), ROOT))
    lang()
    print("言葉", len(TEXTS))


if __name__ == "__main__":
    main()
