#!/usr/bin/env python3
"""12月12日（Phase 9 その1）：負荷を測るコマンド（/amemaru admin perf）の言葉を、ja_jp.json と en_us.json に入れる。

  python3 tools/datagen/build_perf_lang.py

どちらの言葉のファイルも同じ中身（日本語）。目じるしのキーのすぐ後ろに並べる（もうあれば置きかえる）。
"""
import json
import os
from collections import OrderedDict

LANG = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "amemaru", "lang")
ANCHOR = "message.amemaru.debug.hate_none"

GROUPS = {
    "admin": "管理",
    "casino": "カジノ",
    "combat": "戦闘",
    "connection": "コネクション",
    "core": "共通",
    "economy": "経済",
    "enemy": "敵",
    "equipment": "装備",
    "fishing": "釣り",
    "guild": "ギルド",
    "item": "持ち物",
    "job": "スキル",
    "npc": "NPC",
    "party": "パーティ",
    "player": "プレイヤー",
    "progression": "進行",
    "raid": "襲撃",
    "social": "交流",
    "story": "物語",
    "tower": "塔",
    "town": "街",
}


def entries():
    e = OrderedDict()
    p = "commands.amemaru.perf."
    e[p + "waiting"] = "まだ測れていません（サーバーが動き始めて1秒たつと出ます）"
    e[p + "player_only"] = "このコマンドは、プレイヤーが使います"
    e[p + "title"] = "― 負荷のようす（直近%s秒・%s tick）―"
    e[p + "tick"] = "1tick：平均 %s・95%% %s・最大 %s（目安 %s 以内）・TPS %s"
    e[p + "mod"] = "このModの処理（1tickあたり）：毎tickの処理 %s・プレイヤーごと %s・敵 %s（平均 %s体・1体 %s）"
    e[p + "people"] = "人：%s人（%s）"
    e[p + "enemies"] = "敵：%s体（%s）・塔の湧き %s体／上限 %s（上限で湧かせなかった回数 %s）"
    e[p + "net"] = "通信（このMod）：1秒に %s件・%s（1人あたり %s）"
    e[p + "vanilla"] = "粒の通信：1秒に %s件（バニラの通信ぜんぶで 1秒に %s件）"
    e[p + "chunks"] = "読み込み中のチャンク：%s（%s）・エンティティ %s"
    e[p + "memory"] = "メモリ：使用 %s／上限 %s・GC %s回（%s）"
    e[p + "hint"] = "くわしく：/amemaru admin perf top　記録：/amemaru admin perf log on　負荷のテスト：/amemaru admin perf stress"
    e[p + "place.town"] = "街 %s"
    e[p + "place.tower"] = "塔 %s"
    e[p + "place.other"] = "ほか %s"
    e[p + "place.floor"] = "%s階 %s"
    e[p + "place.boss"] = "うちボス %s"
    e[p + "place.stress"] = "うち負荷のテスト %s"
    e[p + "unlimited"] = "なし"
    e[p + "kind.server"] = "毎tick"
    e[p + "kind.player"] = "プレイヤーごと"
    for key, name in GROUPS.items():
        e[p + "group." + key] = name
    e[p + "top.systems"] = "― 重い処理（1tickあたり・直近%s秒）―"
    e[p + "top.system"] = "%s. %s　%s（%s・1回の最大 %s）"
    e[p + "top.enemies"] = "― 敵の種類（1tickあたり。AI・移動などの時間）―"
    e[p + "top.enemy"] = "%s. %s　%s（平均 %s体・1体 %s）"
    e[p + "top.net"] = "― このModの通信（1秒あたり・大きい順）―"
    e[p + "top.net_row"] = "%s. %s　%s件・%s"
    e[p + "top.vanilla"] = "― バニラの通信（1秒あたり・多い順。ほかのModの通信もふくむ）―"
    e[p + "top.vanilla_row"] = "%s. %s　%s件"
    e[p + "top.none"] = "（まだありません）"
    e[p + "top.census"] = "（いま：このModの敵 %s体・エンティティ %s）"
    e[p + "watch"] = "1tick %s（最大 %s）｜Mod %s｜敵 %s｜通信 %s/秒｜粒 %s/秒｜メモリ %s/%s"
    e[p + "watch.on"] = "画面の下に、1秒ごとに負荷を出します（止める：/amemaru admin perf watch off）"
    e[p + "watch.off"] = "負荷の表示を止めました"
    e[p + "log.on"] = "負荷の記録を始めました：%s秒ごとに、ワールドのフォルダの %s へ（止める：/amemaru admin perf log off）"
    e[p + "log.off"] = "負荷の記録を止めました：%s（まとめは同じ名前の .txt）"
    e[p + "log.none"] = "負荷の記録はしていません（始める：/amemaru admin perf log on）"
    e[p + "log.already"] = "負荷の記録をしています：%s"
    e[p + "log.failed"] = "記録のファイルを書けませんでした：%s"
    e[p + "summary.title"] = "― 負荷のまとめ（%s・%s tick）―"
    e[p + "summary.tick"] = "1tick：平均 %s・95%% %s・最大 %s"
    e[p + "summary.mod"] = "このModの処理（1tickあたり）：毎tickの処理 %s・プレイヤーごと %s・敵 %s（1体 %s）"
    e[p + "summary.peak"] = "いちばん多いとき：人 %s人・このModの敵 %s体・メモリ %s"
    e[p + "summary.net"] = "通信（このMod）：1秒に %s件・%s　粒の通信：1秒に %s件"
    e[p + "summary.top"] = "重い処理：%s"
    e[p + "summary.ok"] = "目安に収まっています（1tickの平均が %s 以内。%s を超えた tick は %s）"
    e[p + "summary.over"] = "目安を超えています（1tickの平均が %s を超えました。%s を超えた tick は %s）"
    e[p + "stress.start"] = "負荷のテストを始めます：敵 %s体（攻撃はダメージにならず、ドロップもありません）・演出 1秒に%s・%s秒。終わると敵は消えます（止める：/amemaru admin perf stress stop）"
    e[p + "stress.spawned"] = "敵を %s体出しました（立てる所が足りず、%s体は出せませんでした）"
    e[p + "stress.progress"] = "負荷のテスト：あと%s秒・1tick 平均 %s（最大 %s）・敵 %s体"
    e[p + "stress.done"] = "負荷のテストが終わりました"
    e[p + "stress.stopped"] = "負荷のテストを止めました"
    e[p + "stress.running"] = "負荷のテストはもう動いています（止める：/amemaru admin perf stress stop）"
    e[p + "stress.none"] = "負荷のテストは動いていません"
    e[p + "stress.no_types"] = "出せる敵がありません（塔の階の定義を読み込めていません）"
    e[p + "alert"] = "⚠ サーバーが重くなっています：1tickの平均 %s（目安 %s）。いちばん重い処理：%s。くわしく：/amemaru admin perf"
    e[p + "alert.none"] = "（なし）"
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
    print("perf lang entries:", len(new))


if __name__ == "__main__":
    main()
