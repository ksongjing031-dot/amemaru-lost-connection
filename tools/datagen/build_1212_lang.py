#!/usr/bin/env python3
"""12月12日の直し（モンクの連撃を「拳のマーク」に作り直し・階を何tickかに分けて建てる）：画面の言葉を、ja_jp.json と en_us.json に入れる。

  python3 tools/datagen/build_1212_lang.py

どちらの言葉のファイルも同じ中身（日本語）。今あるキーは置きかえ、ないキーは目じるしのキーのすぐ後ろに並べる。
"""
import json
import os
from collections import OrderedDict

LANG = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "amemaru", "lang")
# 目じるしのキー → その後ろに並べる新しいキー（今あるキーは、その場で置きかえる）
ANCHORS = {"combat.amemaru.chain_finish": "combat.amemaru.chain", "commands.amemaru.map.building": "commands.amemaru.map.loading"}

HELP = ("節をクリックで選び、右の「取る」ボタンで取ります（同じ節をダブルクリックしても取れます）。取れるのは、となりの節が取れている"
        "節だけです。まん中の下にある職業の核から、道をのばしていきます。スキルの節は、取ったあとも同じボタンで段階を上げられます"
        "（最大5段。第5段は上位職から）。ドラッグで木を動かし、ホイールで拡大・縮小します。右上の「全体」で木の全体、「核へ」で核の"
        "まわりを見ます。右上に拳の札がついた技（モンク）は「拳のマーク」の技です。前と違う拳の技を3つつなぐと、3つ目（締め）の"
        "ダメージが大きく上がります。")


def entries():
    e = OrderedDict()
    # 前は「連撃 %s」（数）。今は「連撃」の字のあとに、拳の印を3つ並べる（SkillHud.drawCombo）
    e["hud.amemaru.combo"] = "連撃"
    e["combat.amemaru.chain_finish"] = "締め！"
    e["screen.amemaru.skill_tree.help"] = HELP
    # 階は何tickかに分けて建てる（FloorBuild。1tickが長く止まらないように）
    e["commands.amemaru.map.building"] = "%sを建てはじめました（サーバーが止まらないよう、少しずつ建てます。建て終えたら知らせます）"
    return e


def apply(path):
    with open(path, encoding="utf-8") as f:
        data = json.load(f, object_pairs_hook=OrderedDict)
    new = entries()
    out = OrderedDict()
    for key, value in data.items():
        out[key] = new.pop(key, value) if key in new else value
        for k, anchor in ANCHORS.items():
            if anchor == key and k in new and k not in data:
                out[k] = new.pop(k)
    for k, v in new.items():
        out[k] = v
    with open(path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
        f.write("\n")


for name in ("ja_jp.json", "en_us.json"):
    apply(os.path.join(LANG, name))
    print("wrote", name)
