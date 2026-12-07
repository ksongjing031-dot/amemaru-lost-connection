"""ユニーク装備の成長「共鳴」と「世代の更新（鍛え直し）」の言葉（12月7日。Phase 8 その19の3の6）。

  python3 tools/datagen/build_unique_growth_data.py

Phase 0-A 23章の共通のルール（確定）：
  成長（共鳴）：使うほど育つ。共鳴段階Ⅰ→Ⅱ→Ⅲで固有スキルが強まり、光や部品が増える。段階を上げる条件は「違う仲間と一緒に使うこと」
    （例：別々の仲間10人と同じ戦闘で固有スキルを使う）
  世代の更新：章が進んだら、その章の工房で生産職のプレイヤーに「鍛え直し」を頼むと、性能がその章のレジェンダリー+5〜10%に追いつく。
    早い時期の品も腐らず、生産職との交流も生まれる
  一覧：結び打ちの剣「ふたつ名」…共鳴Ⅲで三つ目の名前（打った職人）が浮かぶ
数（共鳴Ⅱは5人・Ⅲは10人・強さ1.1倍と1.2倍・手間賃）と、知らせの言葉は【補完】。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import LANG  # noqa: E402

LANG_NEW = OrderedDict([
    ("message.amemaru.resonance.title", "共鳴%s"),
    ("message.amemaru.resonance.up", "「%s」が共鳴%sになった。固有スキルが強まり、光が増えた（一緒に使った仲間 %s人）"),
    ("message.amemaru.resonance.futatsuna", "刃に、三つ目の名前が浮かんだ――「%s」"),
    ("chronicle.amemaru.resonance_three", "%sの「%s」が、共鳴Ⅲに達した"),
    ("tooltip.amemaru.unique.resonance", "共鳴%s（一緒に使った仲間 %s人。次の段は %s人）"),
    ("tooltip.amemaru.unique.resonance_max", "共鳴%s（一緒に使った仲間 %s人）"),
    ("tooltip.amemaru.futatsuna.third_name", "三つ目の名前：%s（共鳴Ⅲで浮かんだ）"),
    ("tooltip.amemaru.unique.reforged", "鍛え直し：第%s世代（%sの手で・%s日目・+%s%%）"),
    ("message.amemaru.reforge.asked", "%sに、「%s」の鍛え直しを頼んだ（第%s章の世代へ。手間賃 %s ノット）。返事を待っている"),
    ("message.amemaru.reforge.request", "%sから、ユニーク装備「%s」の鍛え直しを頼まれた（第%s章の世代へ。手間賃 %s ノットを受け取る。上乗せ +%s%%）"),
    ("message.amemaru.reforge.accept_button", "鍛え直す"),
    ("message.amemaru.reforge.decline_button", "断る"),
    ("message.amemaru.reforge.done", "「%s」が、第%s章の世代に鍛え直された（%sの手で。+%s%%）"),
    ("message.amemaru.reforge.done_smith", "%sの「%s」を、第%s章の世代に鍛え直した（手間賃 %s ノット）"),
    ("message.amemaru.reforge.declined", "%sに、鍛え直しを断られた"),
    ("message.amemaru.reforge.declined_smith", "鍛え直しの頼みを断った"),
    ("message.amemaru.reforge.refused.not_unique", "ユニーク装備ではない"),
    ("message.amemaru.reforge.refused.no_ability", "この品は、鍛え直す能力がない（共鳴で育つ）"),
    ("message.amemaru.reforge.refused.up_to_date", "もう第%1$s章の世代になっている"),
    ("message.amemaru.reforge.refused.wrong_job", "その品の工房の生産職の人にしか頼めない（武器＝武器職人・防具と盾＝防具職人・アクセサリー＝装飾師）"),
    ("message.amemaru.reforge.refused.far", "ふたりとも、その品の工房の作業台のそばにいないと頼めない"),
    ("message.amemaru.reforge.refused.no_knots", "手間賃（%2$s ノット）が足りない"),
    ("message.amemaru.reforge.refused.no_request", "鍛え直しの頼みがない（時間が過ぎた）"),
    ("message.amemaru.reforge.refused.changed", "頼んだ品を、もう手に持っていない"),
])


def merge_lang():
    anchor = "commands.amemaru.unique.given"
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        items = [(k, v) for k, v in d.items() if k not in LANG_NEW]
        keys = [k for k, _ in items]
        if anchor not in keys:
            raise SystemExit("言葉の目じるしがない: " + anchor)
        i = keys.index(anchor) + 1
        d = OrderedDict(items[:i] + list(LANG_NEW.items()) + items[i:])
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def main():
    for t in LANG_NEW.values():
        for ng in ("NULLの心", "切り離された", "NULLの一部", "ノアの正体"):
            if ng in t:
                raise SystemExit("出さない言葉「%s」があります：%s" % (ng, t))
    merge_lang()
    print("lang", len(LANG_NEW))


if __name__ == "__main__":
    main()
