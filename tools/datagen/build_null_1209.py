"""12月9日のご要望（NULL の技）のデータを書き出す【補完】：

  - NULLの攻撃が少し見ずらい
  - NULLの攻撃のレパートリーが少ない
  - NULLの攻撃が避けやすい（もっと後半の攻撃などを用意する）
  - NULLの攻撃が地味。もっと攻撃のモーションやエフェクトを追加する

  python3 tools/datagen/build_null_1209.py

数とことばのもとは build_finale2_data.py（NULL の技・声・技の名前・知らせ）。そちらを全部書き直すと、ほかの組が足した言葉の並びまで
動くので、ここでは NULL の定義（enemies/null_body.json）だけを書き直し、増やした言葉を、目じるしの言葉のすぐあとへ足す
（すでにあれば、中身だけそろえる）。ja_jp.json と en_us.json は同じ中身にする。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_finale2_data as f2  # noqa: E402
from build_floor4_data import DEFS, LANG, write  # noqa: E402

# 増やした技（NullBody.SKILLS と同じ）
NEW_SKILLS = ("thread_rain", "unravel", "sever_cross", "line_chain", "lone_mark", "zero_grid")
NEW_LINES = ("late", "thread_rain", "unravel", "sever_cross", "lone_mark", "zero_grid")


def entries():
    """（目じるしの言葉, 足す言葉）の並び。"""
    lines = OrderedDict(("finale.amemaru.null_body." + k, f2.NULL_BODY_LINES[k]) for k in NEW_LINES)
    boss = OrderedDict((k, v) for k, v in f2.LANG_BOSS.items()
                       if k.split(".")[-1] in ("tier_late", "line_triple") or any(k.endswith("." + n) or ("." + n + "_") in k
                                                                                  for n in NEW_SKILLS))
    cast = OrderedDict((k, v) for k, v in f2.LANG_CAST.items()
                       if k.split(".")[-1] in NEW_SKILLS + ("finger_back", "line_triple"))
    return [("finale.amemaru.null_body.floor", lines),
            ("boss.amemaru.null_body.barrier", boss),
            ("cast.amemaru.null_body.barrier", cast)]


def check(parts):
    for _anchor, items in parts:
        for k, v in items.items():
            for w in f2.NG_WORDS:
                if w in v:
                    raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, v))
            if k.startswith("finale.amemaru.null_body.") and ("！" in v or "!" in v):
                raise SystemExit("NULL の言葉に「！」があります：" + v)
    skills = f2.ENEMIES["null_body"]["skills"]
    for name in NEW_SKILLS:
        if name not in skills:
            raise SystemExit("NULL の定義に技がありません：" + name)
    if len(parts[0][1]) != len(NEW_LINES) or len(parts[2][1]) != len(NEW_SKILLS) + 2:
        raise SystemExit("足す言葉の数が合いません：%d・%d" % (len(parts[0][1]), len(parts[2][1])))


def merge(parts):
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, items in parts:
            keys = list(d.keys())
            if anchor not in keys:
                raise SystemExit("言葉の目じるしがない: " + anchor)
            missing = [(k, v) for k, v in items.items() if k not in d]
            for k, v in items.items():
                if k in d:
                    d[k] = v
            if missing:
                out = list(d.items())
                i = keys.index(anchor) + 1
                # 目じるしのすぐあとに、すでに足した言葉が並んでいれば、そのあとへ
                while i < len(out) and out[i][0] in items:
                    i += 1
                d = OrderedDict(out[:i] + missing + out[i:])
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def main():
    f2.check_words()
    parts = entries()
    check(parts)
    write(os.path.join(DEFS, "enemies", "null_body.json"), f2.ENEMIES["null_body"])
    merge(parts)
    print("null_body skills", len(f2.ENEMIES["null_body"]["skills"]), "lines", sum(len(p[1]) for p in parts))


if __name__ == "__main__":
    main()
