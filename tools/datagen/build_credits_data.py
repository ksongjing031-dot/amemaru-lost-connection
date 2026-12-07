"""エンディングのスタッフロールの言葉と、制作者の一覧を書き出す（12月7日。Phase 8 その19の3の2）。

  python3 tools/datagen/build_credits_data.py

Phase 0-A 13章「個人の貢献記録とスタッフロール」（一行の型はそのまま）：
  - エンディングのスタッフロールでは、全プレイヤーの名前・表示中の称号・「その人らしい一行」を流す
  - 一行の選び方：その人がサーバー内で一番上位にいる分野を選び、文の型に数字を入れる。並んだら戦闘以外の分野を優先する
  - 戦闘「〇〇体の魔物から、仲間の道を切り開いた」・生産「〇〇人のために、〇〇個の装備を打った」・商売「〇〇回の取引で、街に品物を
    巡らせた」・交流「〇〇回、倒れた仲間の手を取った」・娯楽「〇〇匹の魚と、〇〇の思い出を釣り上げた」・街「〇〇ノットを、街の明日に
    託した」・物語「〇〇枚の古代記録を、未来へ読み継いだ」
0-A 17章：スタッフロール：全プレイヤーの名前・称号・「その人らしい一行」（13章）、寄付者の銘板、NPC、制作者。スタッフロールの後：
  リンク・コアの記録に一瞬だけ「∅」が浮かび、消える（伏線2）。
22章：エンディングのスタッフロールでは、名前と一緒に称号を表示する【確定】。
見出し・節の名前・記憶魚を釣っていない人の一行・どの分野にもない人の一行・制作者の書き方は【補完】。
制作者の一覧（data/amemaru/amemaru/credits/creators.json）は、運営がデータパックで書きかえられる。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import LANG, DEFS, write  # noqa: E402

#: 13章の一行の型（〇〇 を %s に）。一字も変えない
LINES = OrderedDict([
    ("combat", "〇〇体の魔物から、仲間の道を切り開いた"),
    ("production", "〇〇人のために、〇〇個の装備を打った"),
    ("trade", "〇〇回の取引で、街に品物を巡らせた"),
    ("social", "〇〇回、倒れた仲間の手を取った"),
    ("play", "〇〇匹の魚と、〇〇の思い出を釣り上げた"),
    ("town", "〇〇ノットを、街の明日に託した"),
    ("story", "〇〇枚の古代記録を、未来へ読み継いだ"),
])

LANG_CREDITS = OrderedDict([("credits.amemaru.header", "AMEMARU: LOST CONNECTION")])
for key, text in LINES.items():
    LANG_CREDITS["credits.amemaru.line." + key] = text.replace("〇〇", "%s")
LANG_CREDITS.update([
    ("credits.amemaru.line.play_fish", "%s匹の魚を釣り上げた"),
    ("credits.amemaru.line.none", "この街に、たしかに名前を残した"),
    ("credits.amemaru.section.people", "この世界をつないだ人たち"),
    ("credits.amemaru.section.donors", "寄付者の銘板"),
    ("credits.amemaru.section.cast", "物語の人々"),
    ("credits.amemaru.section.creators", "制作"),
    ("credits.amemaru.donated", "%sノット"),
    ("credits.amemaru.cast.core", "リンク・コア"),
    ("credits.amemaru.cast.null", "NULL"),
    ("credits.amemaru.creators.default", "この世界を作った人たち"),
    ("credits.amemaru.record", "――リンク・コアの記録――"),
    ("credits.amemaru.record.links", "接続　12／12"),
    ("credits.amemaru.skip", "Esc でとばす"),
])
LANG_ADMIN = OrderedDict([("commands.amemaru.finale.credits", "スタッフロールを流した（%s人）")])

CREATORS = OrderedDict([
    ("_comment", "エンディングのスタッフロールの「制作」（Phase 0-A 17章「スタッフロール：…制作者」）。運営がデータパックで書きかえられる"
                 "（role：役目、names：名前。上から順に流れる）。いまの中身は【補完】の仮のもの（docs/phase8_finale.md）"),
    ("lines", [
        OrderedDict([("role", "企画・運営"), ("names", ["あめまるさん運営"])]),
        OrderedDict([("role", "Mod の制作"), ("names", ["Claude（Anthropic）"])]),
    ]),
])


def lang_entries():
    after = OrderedDict()
    after["finale.amemaru.ending.door_touch"] = LANG_CREDITS
    after["commands.amemaru.finale.status.ending"] = LANG_ADMIN
    return after


def check():
    for key, text in LINES.items():
        made = LANG_CREDITS["credits.amemaru.line." + key]
        if made.replace("%s", "〇〇") != text:
            raise SystemExit("一行の型が 0-A 13章と違います：" + key)
    for t in LANG_CREDITS.values():
        for ng in ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "元の世界", "管理者権限"):
            if ng in t:
                raise SystemExit("出さない言葉「%s」があります：%s" % (ng, t))


def merge_lang():
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in lang_entries().items():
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
    check()
    write(os.path.join(DEFS, "credits", "creators.json"), CREATORS)
    merge_lang()
    print("lang", sum(len(v) for v in lang_entries().values()), "creators", len(CREATORS["lines"]))


if __name__ == "__main__":
    main()
