"""19日目の街のできごと（Phase 8 その18の2。12月7日）：前夜祭「結びの夜」の会話・ガルドの演説の場面・決戦の料理のデータ。

  python3 tools/datagen/build_town_day19.py

Phase 0-A（確定）：
  - 16章の19日目の流れ：1 管理者が19階を解放する。ギルドで四門の担当隊を編成（4隊。25人なら1隊6人前後）／2 四門の同時攻略／
    3 中枢の扉・ノア／4 前夜祭「結びの夜」／5 大結晶前でガルドの演説、役割の発表／6 解散。ログアウト時にリリアの一言
    「おやすみなさい。明日、待っています」。四門を突破できなかった場合も前夜祭は開く
  - 16章の前夜祭の催し：屋台通り（決戦用の料理を作って配る。釣った魚が材料）・職人の夜なべ（修理・強化・厳選の依頼をCP2倍）・
    最後の釣り大会・特別ルーレット（景品は前夜祭限定の見た目の品）・記念撮影・NPCめぐり・共同事業の締め切り（満開）・
    役割登録（本隊・防衛隊・支援隊）・縁帳の見返し
  - 17章の役割：本隊（中枢の四つの環）・防衛隊（コネリア、白の軍勢の防衛）・支援隊（工房・教会・料理屋で補給・修理・祈り）。
    役割は前夜祭で登録し、途中で入れ替えられる
  - 12章のリリア：19日目 前夜祭を仕切る

まだ出さないもの：ガルドの20日目（防衛隊を率いる）・リリアの20日目（支援隊を率いる）・ドランの20日目（支援隊の修理を指揮）と
エンディング（金槌に三つ目の名前）・セレナの20日目の言葉・エンディングの言葉・ノアの正体。決戦前夜のNPCめぐりは次の組。
こちらで決めたこと【補完】は docs/phase8_town19.md。
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru")

#: まだ出さない言葉（20日目の隊を率いる話・エンディング・20日目の台詞・19日目の記録の言葉）
NG = ["率いる", "リリア？ おかえり", "金槌に三つ目", "消せません", "修理を指揮", "呼んだのは、わたし", "最後の一行"]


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
            raise SystemExit(f"{name} に、まだ出さない言葉「{word}」があります")
    return obj


def gate_choices():
    return [
        {"text": "断絶の門", "next": "g_ok", "actions": [{"type": "amemaru:battle_roster", "gate": "sever"}]},
        {"text": "忘却の門", "next": "g_ok", "actions": [{"type": "amemaru:battle_roster", "gate": "oblivion"}]},
        {"text": "静寂の門", "next": "g_ok", "actions": [{"type": "amemaru:battle_roster", "gate": "silence"}]},
        {"text": "零化の門", "next": "g_ok", "actions": [{"type": "amemaru:battle_roster", "gate": "null"}]},
    ]


def role_choices():
    return [
        {"text": "本隊（中枢へ進む）", "next": "r_main", "actions": [{"type": "amemaru:battle_roster", "role": "main"}]},
        {"text": "防衛隊（街で大結晶を守る）", "next": "r_defense", "actions": [{"type": "amemaru:battle_roster", "role": "defense"}]},
        {"text": "支援隊（補給・修理・祈り）", "next": "r_support", "actions": [{"type": "amemaru:battle_roster", "role": "support"}]},
        {"text": "まだ決められない", "next": "r_wait"},
    ]


def gate_team():
    return {
        "_comment": "19日目：ギルドで四門の担当隊を編成する（Phase 0-A 16章の19日目「1 管理者が19階を解放する。ギルドで四門の担当隊を編成（4隊。25人なら1隊6人前後）」）。担当の門を選ぶ（amemaru:battle_roster の gate。任せると、いちばん人の少ない門）。あとからガルドの会話 battle_roster で変えられる。19階のボスの四門の欄で、自分の門に印が付く。台詞は【補完】",
        "npc": "amemaru:gard",
        "priority": 48,
        "conditions": {"opening": 2, "day_min": 19, "flags_none": ["amemaru:story/gard_gate_team_seen"]},
        "start": "s1",
        "nodes": {
            "s1": {"expression": "stern", "text": "来たか。……19階の封が解かれた", "next": "s2"},
            "s2": {"text": "中枢の扉の前には、四つの門がある。断絶、忘却、静寂、零化", "next": "s3"},
            "s3": {"text": "四つを、同じ時のうちに落とさねばならん。一つの門に人が偏れば、ほかが間に合わん", "next": "s4"},
            "s4": {"expression": "stern", "text": "だから隊を四つに分ける。……おまえは、どの門を受け持つ",
                   "choices": [
                       {"text": "自分で選ぶ", "next": "g_pick"},
                       {"text": "任せる（人の少ない門へ）", "next": "g_ok", "actions": [{"type": "amemaru:battle_roster", "gate": "auto"}]},
                       {"text": "あとで決める", "next": "g_later"},
                   ]},
            "g_pick": {"text": "選べ", "choices": gate_choices()},
            "g_ok": {"text": "{battle_gate}だな。……門の前で迷ったら、隣の者の名前を呼べ", "next": "g_end"},
            "g_later": {"text": "いいだろう。決めたら俺に言え。担当は、あとからでも変えられる"},
            "g_end": {"text": "担当は、あとからでも変えられる。行け"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/gard_gate_team_seen"]}],
    }


def battle_role():
    return {
        "_comment": "19日目の前夜祭「結びの夜」の役割登録（Phase 0-A 16章の前夜祭「役割登録：ギルドで、本隊・防衛隊・支援隊のどれに参加するかを選ぶ（17章）」・17章「本隊（中枢の四つの環）・防衛隊（コネリア、白の軍勢の防衛）・支援隊（工房・教会・料理屋で補給・修理・祈り）。役割は前夜祭で登録し、途中で入れ替えられる（倒れた本隊の人が支援隊へ移る、など）」）。前夜祭の最中（物語の印 ch4/festival）。決めた役割は amemaru:battle_roster の role。どの隊の先頭にだれが立つかは、ここでは言わない（20日目の物語）。台詞は【補完】",
        "npc": "amemaru:gard",
        "priority": 47,
        "conditions": {"opening": 2, "day_min": 19, "flags_all": ["amemaru:ch4/festival"], "flags_none": ["amemaru:story/gard_battle_role_seen"]},
        "start": "s1",
        "nodes": {
            "s1": {"expression": "stern", "text": "前夜祭か。……リリアのやつ、朝から張り切っていたな", "next": "s2"},
            "s2": {"text": "明日の話をしておく。役割は三つだ", "next": "s3"},
            "s3": {"text": "本隊。中枢へ進み、四つの環を越えて、奥へ行く", "next": "s4"},
            "s4": {"text": "防衛隊。この街に残り、大結晶を守る。……昨夜の稽古の、本番だ", "next": "s5"},
            "s5": {"text": "支援隊。工房で直し、教会で祈り、料理屋で腹を満たす。前に立つ者を、後ろから支える", "next": "s6"},
            "s6": {"expression": "stern", "text": "おまえは、どこに立つ", "choices": role_choices()},
            "r_main": {"text": "本隊だな。……前だけを見ろ。後ろは、街が支える", "next": "r_end"},
            "r_defense": {"text": "防衛隊か。……この街を、頼む", "next": "r_end"},
            "r_support": {"text": "支援隊だな。おまえの手が、明日いちばん多くの者を救うかもしれん", "next": "r_end"},
            "r_wait": {"text": "迷っていい。前夜祭のうちに決めろ。決めたら、俺に言え", "next": "r_end"},
            "r_end": {"text": "役割は、途中で入れ替えてもいい。倒れた者が支える側に回る。それも戦いだ"},
        },
        "end_actions": [{"type": "amemaru:set_flags", "add": ["amemaru:story/gard_battle_role_seen"]}],
    }


# 12月14日：2回目からの最終決戦の選択肢「もう一度の決戦」は build_rematch_data.py が足す（これを流し直したら、あちらも流す）
def battle_roster():
    return {
        "_comment": "19日目から、ガルドのいつもの会話（later の代わり）。四門の担当（19日目の四門の担当隊）と、決戦の役割（前夜祭の役割登録。前夜祭がひらいてから）を見て、変えられる（17章「役割は前夜祭で登録し、途中で入れ替えられる」）。{battle_gate}・{battle_role} は今の担当と役割。台詞は【補完】",
        "npc": "amemaru:gard",
        "priority": 12,
        "conditions": {"opening": 2, "day_min": 19},
        "start": "s1",
        "nodes": {
            "s1": {"expression": "stern", "text": "{player}。……用か",
                   "choices": [
                       {"text": "四門の担当（今：{battle_gate}）", "next": "g1"},
                       {"text": "決戦の役割（今：{battle_role}）", "next": "r1",
                        "conditions": {"flags_any": ["amemaru:ch4/festival", "amemaru:ch4/festival_done"]}},
                       {"text": "なんでもない", "next": "bye"},
                   ]},
            "g1": {"text": "門を変えるか",
                   "choices": [
                       {"text": "自分で選ぶ", "next": "g_pick"},
                       {"text": "任せる（人の少ない門へ）", "next": "g_ok", "actions": [{"type": "amemaru:battle_roster", "gate": "auto"}]},
                       {"text": "このままでいい", "next": "bye"},
                   ]},
            "g_pick": {"text": "選べ", "choices": gate_choices()},
            "g_ok": {"text": "{battle_gate}だな。……門の前で迷ったら、隣の者の名前を呼べ"},
            "r1": {"text": "役割を変えるか。……どこに立つ", "choices": role_choices()},
            "r_main": {"text": "本隊だな。……前だけを見ろ"},
            "r_defense": {"text": "防衛隊か。……この街を、頼む"},
            "r_support": {"text": "支援隊だな。おまえの手を、頼りにしている"},
            "r_wait": {"text": "決めたら、また来い"},
            "bye": {"text": "そうか。……生きて戻れ。それが命令だ"},
        },
    }


def lilia_festival():
    return {
        "_comment": "19日目の前夜祭「結びの夜」の間（物語の印 ch4/festival）。リリアが前夜祭を仕切る（Phase 0-A 12章のリリア「19日目 前夜祭を仕切る」）。催しの案内（屋台通り・職人の夜なべ・最後の釣り大会と特別ルーレット・記念撮影・縁帳の見返し・役割登録）と、屋台（決戦用の料理だけ。料理屋が開いていない街でも）・縁帳を開く。親密度の会話（bond）と物語の会話のほうが先。決戦前夜のことば（NPCめぐり）は別の会話。台詞は【補完】",
        "npc": "amemaru:lilia",
        "priority": 14,
        "conditions": {"opening": 2, "has_job": True, "flags_all": ["amemaru:ch4/festival"]},
        "start": "s1",
        "nodes": {
            "s1": {"expression": "smile", "text": "{player}さん！ 前夜祭、来てくれたんですね。今夜は、わたしが仕切り役なんです",
                   "choices": [
                       {"text": "今夜の催しを聞く", "next": "c1"},
                       {"text": "屋台の料理を頼む", "next": "end", "actions": [{"type": "amemaru:open_restaurant", "stall": True}]},
                       {"text": "縁帳を開く", "next": "end", "actions": [{"type": "amemaru:open_connections"}]},
                       {"text": "またあとで", "next": "bye"},
                   ]},
            "c1": {"text": "広場の屋台では、決戦の料理を作ってもらえます。釣った魚が材料ですよ", "next": "c2"},
            "c2": {"text": "できた料理は、持ったまま仲間に右クリックで渡せます。明日の分、配ってあげてくださいね", "next": "c3"},
            "c3": {"text": "工房の修理や強化、厳選の依頼は、今夜だけ縁の光が倍です。職人さんたちの夜なべですね", "next": "c4"},
            "c4": {"text": "釣り大会とルーレットには、今夜だけの景品もあります。それと……あとで大結晶の前で、記念撮影です！", "expression": "smile", "next": "c5"},
            "c5": {"text": "縁帳も見返してみてください。今夜は、結び札をたくさん贈れますから", "next": "c6"},
            "c6": {"text": "明日の役割は、ガルドさんに伝えてくださいね。……ふふ、今夜は、楽しんでいきましょう", "expression": "smile"},
            "bye": {"text": "はい！ 楽しんでくださいね", "expression": "smile"},
        },
    }


def petra_festival():
    return {
        "_comment": "19日目の前夜祭「結びの夜」の間（物語の印 ch4/festival）。ペトラの料理屋に、決戦用の料理が並ぶ（Phase 0-A 16章「屋台通り：料理屋と屋台で、決戦用の料理（一時強化）を作って配る。釣った魚が材料」）。台詞は【補完】",
        "npc": "amemaru:petra",
        "priority": 20,
        "conditions": {"flags_all": ["amemaru:ch4/festival"]},
        "start": "s1",
        "nodes": {
            "s1": {"text": "今夜は前夜祭ですね！ 決戦の料理、腕によりをかけて作りますね", "expression": "laugh",
                   "choices": [
                       {"text": "料理を作ってほしい", "next": "end", "actions": [{"type": "amemaru:open_restaurant"}]},
                       {"text": "決戦の料理のことを聞く", "next": "c1"},
                       {"text": "またね", "next": "end"},
                   ]},
            "c1": {"text": "決戦の料理は、いつもより長く、強く効きます。食べたときから数えますから", "next": "c2"},
            "c2": {"text": "明日の戦いの前に食べてくださいね。効くのは一皿だけ、なのは同じです", "next": "c3"},
            "c3": {"text": "みなさんの分も作って、配ってあげてください。配るのも、前夜祭の楽しみですね", "expression": "laugh"},
        },
    }


def festival_speech():
    # 12月7日（その19の3）：中央広場の床は道の高さ（足もとは +1）。前は +2 で、1ブロック浮いていた
    gard = [-10.0, 1.0, 0.0]
    head = [-10.0, 2.6, 0.0]
    steps = [
        {"type": "amemaru:hud", "hide": True},
        {"type": "amemaru:actor", "id": "gard", "npc": "amemaru:gard", "pos": {"anchor": "crystal", "offset": gard}, "yaw": 90.0, "expression": "stern"},
        {"type": "amemaru:camera", "look_at": {"anchor": "crystal", "offset": head}, "ticks": 30, "wait": False},
        {"type": "amemaru:sound", "sound": "minecraft:block.bell.use", "volume": 0.7, "pitch": 0.8},
        {"type": "amemaru:particles", "particle": "minecraft:end_rod", "pos": {"anchor": "crystal", "offset": [0, 10, 0]}, "count": 60, "spread": 4.0},
        {"type": "amemaru:subtitle", "text": "大結晶の前に、ガルドが立った。広場のざわめきが、少しずつ静まっていく。", "ticks": 110, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「……集まってくれて、ありがとう」", "ticks": 80, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「十五年前、俺たちは塔の5階で、隣にいる仲間の名前を見失った。呼ぼうにも、名前が出てこなかった」", "ticks": 140, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「だが今、この街には、互いの名前を呼べる者が、これだけいる」", "ticks": 110, "wait": True},
        {"type": "amemaru:camera", "look_at": {"anchor": "crystal", "offset": [0, 12, 0]}, "ticks": 40, "wait": False},
        {"type": "amemaru:subtitle", "text": "ガルド「明日、中枢へ向かう。……役割を言う」", "ticks": 100, "wait": True},
        {"type": "amemaru:camera", "look_at": {"anchor": "crystal", "offset": head}, "ticks": 30, "wait": False},
        {"type": "amemaru:subtitle", "text": "ガルド「本隊。中枢へ進み、四つの環を越えて、奥へ行く」", "ticks": 100, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「防衛隊。この街に残り、大結晶を守る」", "ticks": 90, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「支援隊。工房で直し、教会で祈り、料理屋で腹を満たす。前に立つ者を、後ろから支える」", "ticks": 130, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「どの役割にも、欠けていい場所はない。前に立つ者だけが、戦うのではない」", "ticks": 120, "wait": True},
        {"type": "amemaru:subtitle", "text": "ガルド「……ひとつだけ、命令だ」", "ticks": 80, "wait": True},
        {"type": "amemaru:sound", "sound": "minecraft:block.amethyst_block.chime", "volume": 0.8, "pitch": 0.9},
        {"type": "amemaru:subtitle", "text": "ガルド「生きて戻れ。そして、戻ったら、互いの名前を呼べ」", "ticks": 120, "wait": True},
        {"type": "amemaru:particles", "particle": "minecraft:end_rod", "shape": "ring", "pos": {"anchor": "crystal", "offset": [0, 6, 0]}, "radius": 6.0, "count": 60},
        {"type": "amemaru:subtitle", "text": "広場のあちこちで、拳が上がった。だれかが仲間の名前を呼び、また別のだれかが応えた。", "ticks": 130, "wait": True},
        {"type": "amemaru:actor_remove", "id": "gard"},
        {"type": "amemaru:camera", "mode": "release"},
        {"type": "amemaru:hud", "hide": False},
    ]
    return {
        "_comment": "19日目の前夜祭「結びの夜」の、大結晶の前のガルドの演説（Phase 0-A 16章の19日目「5 大結晶前でガルドの演説、役割の発表」）。管理者の /amemaru admin festival speech で、入っている人の画面で流す。見終えた人に、役割の発表（それぞれの役割の人数と名前・自分の役割。town/FestivalService）。ガルドは役者で、大結晶の西に立って広場を向く。どの隊の先頭にだれが立つか・20日目に何が来るかは言わない。台詞は【補完】",
        "title": "前夜祭のガルドの演説",
        "trigger": {"type": "amemaru:admin"},
        "scope": "player",
        "replayable": True,
        "steps": steps,
    }


#: 決戦の料理（前夜祭の間だけ。45分。食べたときから数える）【補完】
FESTIVAL_DISHES = [
    {"item": "amemaru:dish_festival_skewer", "festival": True, "minutes": 45, "stat": "attack", "mode": "percent", "amount": 10, "fee": 50,
     "ingredients": [{"fish_stars": 2, "count": 2}, {"item": "minecraft:carrot", "count": 1}]},
    {"item": "amemaru:dish_festival_herbfish", "festival": True, "minutes": 45, "stat": "magic", "mode": "percent", "amount": 10, "fee": 50,
     "ingredients": [{"fish_stars": 2, "count": 2}, {"item": "minecraft:beetroot", "count": 1}]},
    {"item": "amemaru:dish_festival_stew", "festival": True, "minutes": 45, "stat": "hp", "mode": "percent", "amount": 12, "fee": 50,
     "ingredients": [{"fish_stars": 1, "count": 3}, {"item": "minecraft:potato", "count": 1}, {"item": "minecraft:carrot", "count": 1}]},
    {"item": "amemaru:dish_festival_glaze", "festival": True, "minutes": 45, "stat": "lost_resist", "mode": "flat", "amount": 8, "fee": 80,
     "ingredients": [{"fish_stars": 3, "count": 1}, {"item": "minecraft:honey_bottle", "count": 1}, {"item": "minecraft:sugar", "count": 1}]},
]
RESTAURANT_NOTE = "。12月7日：festival の料理は19日目の前夜祭「結びの夜」の屋台だけの決戦用の料理（前夜祭の間だけ作れる。minutes はその料理だけの効く分。作った料理は、食べたときから数える）【補完】"


def restaurant():
    path = os.path.join(DATA, "restaurant", "default.json")
    with open(path, encoding="utf-8") as f:
        d = json.load(f)
    if RESTAURANT_NOTE not in d["_comment"]:
        d["_comment"] += RESTAURANT_NOTE
    keep = [x for x in d["dishes"] if not x.get("festival")]
    d["dishes"] = keep + FESTIVAL_DISHES
    return d


def main():
    out = []
    for rel, make in (("dialogues/gard/gate_team.json", gate_team), ("dialogues/gard/battle_role.json", battle_role),
                      ("dialogues/gard/battle_roster.json", battle_roster), ("dialogues/lilia/festival.json", lilia_festival),
                      ("dialogues/petra/festival.json", petra_festival), ("story_events/town/festival_speech.json", festival_speech)):
        out.append(write(rel, check(rel, make())))
    out.append(write("restaurant/default.json", restaurant()))
    for p in out:
        print(os.path.relpath(p, ROOT))


if __name__ == "__main__":
    main()
