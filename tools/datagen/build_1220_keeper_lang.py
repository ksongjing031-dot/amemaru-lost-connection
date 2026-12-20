#!/usr/bin/env python3
"""12月20日の直し（生産職の変更は4日目からノットがかかる・工房の店主に作業を頼む。2回目：戦闘職の転職にもノット）：画面の言葉を、
ja_jp.json と en_us.json に入れる。

  python3 tools/datagen/build_1220_keeper_lang.py

どちらの言葉のファイルも同じ中身（日本語）。今あるキーは置きかえ、ないキーは目じるしのキーのすぐ後ろに並べる。
"""
import json
import os
from collections import OrderedDict

LANG = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "amemaru", "lang")


def messages():
    """サーバーからの知らせ（message.amemaru.workshop.repaired の後ろ）。"""
    e = OrderedDict()
    e["message.amemaru.workshop.need_change_knots"] = "生産職を変えるには %s ノット要ります（4日目から。最初の1回と3日目までは無料）"
    e["message.amemaru.workshop.joined_paid"] = "%2$s ノットを払って、生産職「%1$s」になりました"
    e["message.amemaru.keeper.too_far"] = "店主から離れすぎています"
    e["message.amemaru.keeper.over_cap"] = "%1$sが今作れるのは、熟練度%2$sまでの品です（章が進むと増えます）"
    e["message.amemaru.keeper.need_knots"] = "手間賃のノットが足りません（%s ノット）"
    e["message.amemaru.keeper.crafted"] = "%1$sが%2$sを作ってくれました（手間賃 %3$s ノット）"
    e["message.amemaru.keeper.enhanced"] = "%1$sが%2$sを強化してくれました（手間賃 %3$s ノット）"
    e["message.amemaru.keeper.repaired"] = "%1$sが%2$sを直してくれました（手間賃 %3$s ノット）"
    e["message.amemaru.keeper.refined"] = "%sが振り直してくれました"
    e["message.amemaru.keeper.refine_enhanced"] = "%sが強化してくれました"
    return e


def screens():
    """工房の画面（screen.amemaru.workshop.help_repair の後ろ）。"""
    e = OrderedDict()
    e["screen.amemaru.workshop.other_job"] = "生産職：%s（%sに変えると、ここで作れます）"
    e["screen.amemaru.workshop.join_paid"] = "%sに変える（%s ノット）"
    e["screen.amemaru.workshop.join_confirm"] = "もう一度押すと払います（%s ノット）"
    e["screen.amemaru.workshop.change_fee"] = "生産職を変えるには %s ノットかかります。熟練度は職業ごとに残ります"
    e["screen.amemaru.workshop.change_free"] = "今は無料で変えられます（4日目からは、変えるのにノットがかかります）"
    e["screen.amemaru.keeper.title"] = "%sに頼む（%s）"
    e["screen.amemaru.keeper.line"] = "店主：%s ・ 熟練度%sまでの品を作れます ・ 持っている %s ノット"
    e["screen.amemaru.keeper.ask_craft"] = "作ってもらう"
    e["screen.amemaru.keeper.ask"] = "頼む"
    e["screen.amemaru.keeper.over_cap"] = "店主が今作れるのは熟練度%sまで"
    e["screen.amemaru.keeper.recipe_mastery"] = "熟練度%sの品"
    e["screen.amemaru.keeper.fee"] = "手間賃 %s ノット"
    e["screen.amemaru.keeper.have"] = "持っている %s ノット"
    e["screen.amemaru.keeper.waiting"] = "手間賃を見積もっています…"
    e["screen.amemaru.keeper.repair_line"] = "店主の修理（素材×%s。生産職と同じ）"
    e["screen.amemaru.keeper.fee_included"] = "費用は手間賃こみ"
    e["screen.amemaru.keeper.help_craft"] = ("%sが作ってくれます。生産職でなくても頼めますが、素材のほかに手間賃がかかり、大成功はありません。"
                                             "生産職のプレイヤーに頼むほうが安く、コネクションも増えます。")
    e["screen.amemaru.keeper.help_enhance"] = "%sが強化してくれます（失敗しません）。素材は作業台と同じで、段が上がるほど手間賃が高くなります。"
    e["screen.amemaru.keeper.help_repair"] = "%sが直してくれます。素材は生産職と同じ量で、そのほかに手間賃がかかります。"
    e["screen.amemaru.keeper.help_refine"] = ("%sが振り直してくれます。費用には手間賃が入っています（装飾師の値引きはありません）。"
                                              "振り直すたびに費用が上がるのは、作業台と同じです。")
    e["screen.amemaru.keeper.help_accessory_enhance"] = "%sが強化してくれます（失敗しません）。費用には手間賃が入っています。"
    e["screen.amemaru.keeper.help_dismantle"] = "%sが素材に戻してくれます。★と強化段階が高いほど多く戻ります。"
    return e


def job_change():
    """12月20日の2回目：戦闘職の転職（4日目から）は「転職の証」のほかに、ノットも要る（config jobChangeKnots）。"""
    need = OrderedDict([("message.amemaru.job.need_knots", "転職には、「転職の証」のほかに%sノット要ります")])
    rule = OrderedDict([("screen.amemaru.job.rule.token_knots", "転職には「転職の証」%s個と%sノット（持っている：%s個・%sノット）")])
    confirm = OrderedDict([("screen.amemaru.job.confirm_change_token_knots", "「転職の証」%s個と%sノットを払う（ポイントは全部戻る）")])
    return need, rule, confirm


NEED, RULE, CONFIRM = job_change()
# 今あるキーの言葉を置きかえる（12月20日の2回目：転職の証の説明）
OVERRIDES = OrderedDict([("itemuse.amemaru.job_change_token", "4日目からの転職に1つ使う（ノットも要る。お試しの3日目までは要らない）")])
# 目じるしのキー → その後ろに並べる新しいキー
GROUPS = [("message.amemaru.workshop.repaired", messages()), ("screen.amemaru.workshop.help_repair", screens()),
          ("message.amemaru.job.need_token", NEED), ("screen.amemaru.job.rule.token", RULE),
          ("screen.amemaru.job.confirm_change_token", CONFIRM), ("itemuse.amemaru.job_change_token", OVERRIDES)]


def apply(path):
    with open(path, encoding="utf-8") as f:
        data = json.load(f, object_pairs_hook=OrderedDict)
    pending = OrderedDict()
    for _, group in GROUPS:
        pending.update(group)
    out = OrderedDict()
    for key, value in data.items():
        if key in pending:
            out[key] = pending.pop(key)
        else:
            out[key] = value
        for anchor, group in GROUPS:
            if anchor == key:
                for k in group:
                    if k in pending and k not in data:
                        out[k] = pending.pop(k)
    for k, v in pending.items():
        out[k] = v
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write("\n")


for name in ("ja_jp.json", "en_us.json"):
    apply(os.path.join(LANG, name))
    print("wrote", name)
