#!/usr/bin/env python3
"""12月13日（ご指示「スキルツリーとパッシブツリーを分ける」・ご判断「別々のポイント」）：画面の言葉を、ja_jp.json と en_us.json に入れる。

  python3 tools/datagen/build_skills1213_lang.py

どちらの言葉のファイルも同じ中身（日本語）。今あるキーは置きかえ、ないキーは目じるしのキーのすぐ後ろに並べる。
"""
import json
import os
from collections import OrderedDict

LANG = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "amemaru", "lang")
# 目じるしのキー → その後ろに並べる新しいキー（今あるキーは、その場で置きかえる）
ANCHORS = {
    "screen.amemaru.skill_tree.passive_points": "screen.amemaru.skill_tree.points",
    "screen.amemaru.skill_tree.tree_skill": "screen.amemaru.skill_tree.passive_points",
    "screen.amemaru.skill_tree.tree_passive": "screen.amemaru.skill_tree.tree_skill",
    "message.amemaru.skill.learn.passive_points": "message.amemaru.skill.learn.points",
    "message.amemaru.skill.tree_split": "message.amemaru.skill.tree_migrated",
    "effect.amemaru.invisible": "effect.amemaru.hidden",
    "effect.amemaru.loot_mark": "effect.amemaru.invisible",
}

HELP = ("スキルツリーとパッシブツリーの2つがあります（左上のつまみか Tab キーで切りかえ）。スキルツリーではアクティブスキル・奥義・型を、"
        "パッシブツリーではパッシブスキル・ステータスの節・大きな節を取ります。節をクリックで選び、右の「取る」ボタンで取ります（同じ節を"
        "ダブルクリックしても取れます）。取れるのは、となりの節が取れている節だけです。まん中の職業の核から、道をのばしていきます。"
        "スキルの節は、取ったあとも同じボタンで段階を上げられます（最大5段。第5段は上位職から）。ドラッグで木を動かし、ホイールで"
        "拡大・縮小します。右上の「全体」で木の全体、「核へ」で核のまわりを見ます。右上に拳の札がついた技（モンク）は「拳のマーク」の"
        "技です。前と違う拳の技を3つつなぐと、3つ目（締め）のダメージが大きく上がります。")

POINTS_HELP = ("スキルポイントは、レベルが1上がるごとに1、5の倍数のレベルではさらに1もらえ、スキルツリー（アクティブスキル・奥義・型）に"
               "使います。パッシブポイントは、レベルが1上がるごとに1、偶数のレベルではさらに1もらえ、パッシブツリー（パッシブスキル・"
               "ステータスの節・大きな節）に使います（すべての節は取れないので、どの道を進むかでビルドが変わります）。やり直すには"
               "「忘れ水」か「白紙の誓約書」を使います（どちらのツリーも、取った節がすべて戻ります）。")


def entries():
    e = OrderedDict()
    e["screen.amemaru.skill_tree.points"] = "スキルポイント %s"
    e["screen.amemaru.skill_tree.passive_points"] = "パッシブポイント %s"
    e["screen.amemaru.skill_tree.tree_skill"] = "スキルツリー %s"
    e["screen.amemaru.skill_tree.tree_passive"] = "パッシブツリー %s"
    e["screen.amemaru.skill_tree.help"] = HELP
    e["screen.amemaru.skill_tree.help_short"] = "ドラッグ移動・ホイール拡大・Tab で切りかえ"
    e["screen.amemaru.skill_tree.points_help"] = POINTS_HELP
    e["screen.amemaru.status.skill_points"] = "スキル %s・パッシブ %s"
    e["screen.amemaru.status.points"] = "スキルポイント %s・パッシブポイント %s（Jで振る）"
    e["screen.amemaru.status.points_hint"] = ("スキルポイントはスキルツリー、パッシブポイントはパッシブツリー（どちらも %s）で、節を取ったり"
                                              "スキルの段階を上げたりするのに使います。レベルが上がるともらえます。")
    e["message.amemaru.level_up"] = "レベルが%sに上がりました。スキルポイント +%s・パッシブポイント +%s（%sキーでスキルツリー）"
    e["message.amemaru.skill.learn.points"] = "スキルポイントが足りません（%s要ります）"
    e["message.amemaru.skill.learn.passive_points"] = "パッシブポイントが足りません（%s要ります）"
    e["message.amemaru.skill.tree_split"] = ("スキルツリーが新しくなりました（スキルツリーとパッシブツリーに分かれ、ポイントもスキルポイントと"
                                             "パッシブポイントの2つになりました）。使っていたポイントをすべて戻したので、スキルツリー（Jキー）で"
                                             "振り直してください。")
    e["commands.amemaru.level.info.points"] = "スキルポイント：残り %s・使った %s／パッシブポイント：残り %s・使った %s（取った節 %s）"
    e["commands.amemaru.job.info.points"] = "残りスキルポイント %s・パッシブポイント %s（使った %s）、ゲージ %s / %s"
    # ローグの透明化・掠め取りの状態（12月13日）
    e["effect.amemaru.invisible"] = "透明"
    e["effect.amemaru.loot_mark"] = "獲物の印"
    return e


def apply(path):
    with open(path, encoding="utf-8") as f:
        data = json.load(f, object_pairs_hook=OrderedDict)
    new = entries()
    out = OrderedDict()
    for key, value in data.items():
        out[key] = new.pop(key, value) if key in new else value
        # 目じるしのキーの後ろに、新しいキーを並べる（つづけて並ぶものも）
        placed = True
        while placed:
            placed = False
            last = next(reversed(out))
            for k, anchor in ANCHORS.items():
                if anchor == last and k in new and k not in data:
                    out[k] = new.pop(k)
                    placed = True
    for k, v in new.items():
        out[k] = v
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write("\n")


if __name__ == "__main__":
    for name in ("ja_jp.json", "en_us.json"):
        apply(os.path.join(LANG, name))
        print("wrote", name)
