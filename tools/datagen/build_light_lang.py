#!/usr/bin/env python3
"""12月12日（Phase 9 その2）：設定の画面の「演出の量」と「武器の演出」の言葉を、ja_jp.json と en_us.json に入れる。

  python3 tools/datagen/build_light_lang.py

どちらの言葉のファイルも同じ中身（日本語）。目じるしのキーのすぐ後ろに並べる（もうあれば置きかえる）。
"""
import json
import os
from collections import OrderedDict

LANG = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "amemaru", "lang")
ANCHOR = "screen.amemaru.settings.gear_sparkles.tip"


def entries():
    e = OrderedDict()
    p = "screen.amemaru.settings."
    e[p + "effects_amount"] = "演出の量：%s"
    e[p + "effects_amount.high"] = "多い"
    e[p + "effects_amount.normal"] = "ふつう"
    e[p + "effects_amount.low"] = "少ない"
    e[p + "effects_amount.tip"] = ("技・仕掛け・装備の粒の量。ふつう：これまでの見た目で、たくさんの人が技を重ねたときだけ粒を抑える。"
                                   "少ない：粒を4割に減らす（重いパソコン向け）。多い：抑える上限を高くする")
    e[p + "weapon_aura"] = "武器の演出：%s"
    e[p + "weapon_aura.tip"] = "11階からの武器とユニーク武器を持っている人の手元に、武器ごとの小さな演出（火花・花びら・羽根・紋字など）を出すか"
    return e


def main():
    new = entries()
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        items = [(k, v) for k, v in d.items() if k not in new]
        keys = [k for k, _ in items]
        if ANCHOR not in keys:
            raise SystemExit("言葉の目じるしがない: " + ANCHOR)
        i = keys.index(ANCHOR) + 1
        items = items[:i] + list(new.items()) + items[i:]
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(OrderedDict(items), ensure_ascii=False, indent=2) + "\n")
    print("settings lang entries:", len(new))


if __name__ == "__main__":
    main()
