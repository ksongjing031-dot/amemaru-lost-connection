"""12月10日のご指示（ボスと NULL の守りを通る技・零化・零の刻）のデータを書き出す【補完】：

  - アクセサリー、防具をしっかりと積んだ時に敵の攻撃がほとんど効かない。NULLやボスには防御貫通の攻撃などをつけて
    しっかりとHPが削れるようにする
  - NULLは今までとは違うハラハラするような戦いにする
  - （夜）一度倒した後もう一度NULLが出てきたときに4つ目の途中から攻撃が通らなくなってしまいました（段階4の様子の文）

  python3 tools/datagen/build_null_1210.py

数とことばのもとは build_finale2_data.py。build_null_1209.py と同じく、NULL の定義（enemies/null_body.json）だけを書き直し、
増やした言葉を、目じるしの言葉のすぐあとへ足す（すでにあれば、中身だけそろえる）。ja_jp.json と en_us.json は同じ中身にする。
"""
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_finale2_data as f2  # noqa: E402
import build_null_1209 as n9  # noqa: E402
from build_floor4_data import DEFS, write  # noqa: E402

NEW_BOSS = ("zero_rot", "zero_hour", "zero_hour_safe", "zero_hour_hit")


def entries():
    """（目じるしの言葉, 足す言葉）の並び。"""
    return [
        ("finale.amemaru.null_body.zero_grid",
         OrderedDict([("finale.amemaru.null_body.zero_hour", f2.NULL_BODY_LINES["zero_hour"])])),
        ("boss.amemaru.null_body.zero_grid",
         OrderedDict(("boss.amemaru.null_body." + k, f2.LANG_BOSS["boss.amemaru.null_body." + k]) for k in NEW_BOSS)),
        ("cast.amemaru.null_body.zero_grid",
         OrderedDict([("cast.amemaru.null_body.zero_hour", f2.LANG_CAST["cast.amemaru.null_body.zero_hour"])])),
        ("status.amemaru.null_body.barrier",
         OrderedDict((k, f2.LANG_STATUS[k]) for k in ("status.amemaru.null_body.zero_hour", "status.amemaru.null_body.sever",
                                                      "status.amemaru.null_body.sever_floor"))),
        ("hud.amemaru.finale.barrier", OrderedDict([("hud.amemaru.finale.sever", f2.LANG_HUD["hud.amemaru.finale.sever"])])),
        ("effect.amemaru.pair_bond", OrderedDict([("effect.amemaru.zero_rot", "零化")])),
    ]


def check(parts):
    for _anchor, items in parts:
        for k, v in items.items():
            for w in f2.NG_WORDS:
                if w in v:
                    raise SystemExit("12章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, v))
            if k.startswith("finale.amemaru.null_body.") and ("！" in v or "!" in v):
                raise SystemExit("NULL の言葉に「！」があります：" + v)
    body = f2.ENEMIES["null_body"]
    if "zero_hour" not in body["skills"]:
        raise SystemExit("NULL の定義に、零の刻がありません")
    for key in ("pierce", "hp_floor", "floor_fade"):
        if key not in body["behavior"]:
            raise SystemExit("NULL の定義に、守りを通る数がありません：" + key)


def main():
    f2.check_words()
    parts = entries()
    check(parts)
    write(os.path.join(DEFS, "enemies", "null_body.json"), f2.ENEMIES["null_body"])
    n9.merge(parts)
    print("null_body skills", len(f2.ENEMIES["null_body"]["skills"]), "lines", sum(len(p[1]) for p in parts))


if __name__ == "__main__":
    main()
