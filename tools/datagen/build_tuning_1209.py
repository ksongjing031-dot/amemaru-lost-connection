"""12月9日のご要望の調整で使う言葉を、言語ファイルに書き足す（ja_jp.json と en_us.json は同じ中身）。

使い方: python3 tools/datagen/build_tuning_1209.py

- ボス戦のかんたんモード（/amemaru admin boss easy。確かめ用）
- 最終決戦のコマンドの返事に出す「次にすること」と、始める前の確かめ（20階が建っていない・本隊がいない）
"""
import json
import os
from collections import OrderedDict

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
LANG = os.path.join(ROOT, "src/main/resources/assets/amemaru/lang")
A = "/amemaru admin "

# 目じるしのキーの後ろに、この順で入れる
ENTRIES = OrderedDict([
    ("message.amemaru.boss.solo_grace", OrderedDict([
        ("message.amemaru.boss.easy", "ボス戦のかんたんモード（確かめ用）：ボスのHP 5%・攻撃 20%・怒らない"),
    ])),
    ("commands.amemaru.boss.party_manual", OrderedDict([
        ("commands.amemaru.boss.easy_on",
         "ボス戦のかんたんモードを入れました（確かめ用。ボスのHP 5%・攻撃 20%・怒らない・倒れない仕掛けも止める。サーバーを止めるまで）。"
         "これから始まる戦いからなので、いま出ているボスは " + A + "boss respawn <階> で出し直してください"),
        ("commands.amemaru.boss.easy_off", "ボス戦のかんたんモードは切れています（ボスはふだんの強さ）。入れるのは " + A + "boss easy on"),
    ])),
    ("commands.amemaru.finale.failed", OrderedDict([
        ("commands.amemaru.finale.not_built",
         "20階がまだ建っていません。先に " + A + "map build floor 20 と " + A + "floor unlock 20 を"),
        ("commands.amemaru.finale.no_main",
         "本隊がいません：クリエイティブ・スペクテイターの人と、防衛隊・支援隊の人は、四つの環へ行きません。環で戦うなら、"
         "/gamemode survival（か adventure）にして、" + A + "festival role @s main で本隊にしてから、もう一度。"
         "街の防衛だけを見るなら、このままで大丈夫です"),
        ("commands.amemaru.finale.next.idle",
         "次：大結晶の前で " + A + "finale start（出陣式の場面。終わると本隊は20階の断絶の環へ移る）。予告から見るなら "
         + A + "finale prepare 1"),
        ("commands.amemaru.finale.next.assembly",
         "次：出陣式の場面のあと、本隊（サバイバルかアドベンチャーの人）が20階の断絶の環へ移ります。待つか、" + A + "finale rings ですぐ"),
        ("commands.amemaru.finale.next.rings",
         "次：環のまん中の NULL の投影体を倒す（" + A + "finale clear <環> でも）。ひとりなら環は順に5分ずつ。"
         + A + "finale next で次の環へ。零化の環のあとはコアの間へ移り、段階2「白の侵攻」"),
        ("commands.amemaru.finale.next.invasion",
         "次：コアの間で NULL を削る（共有HP 20% で止まる）。" + A + "finale question で、すぐ段階3「問いかけ」へ"),
        ("commands.amemaru.finale.next.question",
         "次：答えの画面（閉じたら N）で答える。" + A + "finale question next で、返答・決戦の加護・NULL との対話へ順に進む。"
         "対話が終わると段階4「最終断絶」"),
        ("commands.amemaru.finale.next.severance",
         "次：つながりが切れたら、しゃがんで6秒で結び直す（6回）。" + A + "finale rebind 6 で、すぐ NULL の核へ"),
        ("commands.amemaru.finale.next.musubi",
         "次：「結べ！」の合図で N。" + A + "finale musubi で合図をすぐ。結ぶとエンディングへ"),
        ("commands.amemaru.finale.next.ended",
         "次：エンディングの場面は " + A + "finale ending skip で先へ・スタッフロールは " + A + "finale credits。"
         "はじめからは " + A + "finale stop と " + A + "finale ending reset"),
    ])),
])


def main():
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in ENTRIES.items():
            items = [(k, v) for k, v in d.items() if k not in entries]
            keys = [k for k, _ in items]
            if anchor not in keys:
                raise SystemExit("言葉の目じるしがない: " + anchor)
            i = keys.index(anchor) + 1
            items = items[:i] + list(entries.items()) + items[i:]
            d = OrderedDict(items)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")
    print("言葉", sum(len(v) for v in ENTRIES.values()))


if __name__ == "__main__":
    main()
