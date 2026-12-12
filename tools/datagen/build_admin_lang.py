#!/usr/bin/env python3
"""12月12日（Phase 9 その4）：管理者のコマンドの一覧（/amemaru admin help）の言葉を、ja_jp.json と en_us.json に入れる。

  python3 tools/datagen/build_admin_lang.py

どちらの言葉のファイルも同じ中身（日本語）。目じるしのキーのすぐ後ろに並べる（もうあれば置きかえる）。
コマンドの分類と並びは admin/AdminHelp.java の CATEGORIES。説明はここの CMD。
"""
import json
import os
from collections import OrderedDict

LANG = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "amemaru", "lang")
ANCHOR = "commands.amemaru.perf.alert.none"

CATEGORY = OrderedDict([
    ("progress", "進行"),
    ("finale", "決戦"),
    ("events", "催し"),
    ("story", "物語"),
    ("players", "プレイヤー"),
    ("economy", "経済"),
    ("tower", "塔と敵"),
    ("town", "街"),
    ("admin", "管理"),
    ("check", "確認"),
])

CMD = OrderedDict([
    # 進行
    ("day", "進行日を進める・決める・見る（その日の階の解放と街の変化がまとめて起きる。day next in <分> で予告つき）"),
    ("floor", "塔の階を開く・閉じる・ようす・一覧・移る（floor unlock <階> in <分> で予告つき）"),
    ("announce", "予告とカウントダウンを、全員の画面に出す"),
    ("schedule", "予告の一覧と、取り消し"),
    ("blessing", "「結晶の加護」を一段上げる（ボスへの与ダメージ+5%、最大+20%）"),
    ("map", "マップを設計データから建てる・建て直す・書き出す"),
    ("epilogue", "エピローグの街に切り替える・終える・ようす（先にバックアップを取る）"),
    # 決戦
    ("finale", "最終決戦：出陣式の予告・開戦・段階を進める・環・NULL・ようす・やめる（返事に「次：」が出る）"),
    # 催し
    ("event", "催し（釣り大会・襲撃・祭り・品評会・カジノナイトなど）の一覧・始める・終える"),
    ("raid", "街の襲撃：回を決めて始める・取りやめる・結果を決めて終える・ようす"),
    ("fishing", "釣り：魚を渡す・釣ったことにする・図鑑・釣り具屋の画面・釣り大会"),
    ("casino", "カジノ：チップ・画面・卓・地下遊技場の台・館の勘定"),
    ("festival", "前夜祭：ようす・記念撮影・ガルドの演説・役割と門の担当・盛り上げ"),
    ("bell", "呼び戻しの鐘：託した人・託す・台帳を空にする"),
    ("board", "寄せ書き：一覧・隠す・戻す・空にする・画面を開く"),
    ("project", "寄付と共同事業：ようす・寄付・完成・施設を変える・初めに戻す"),
    ("donation", "露店の区画の寄付：集まった額・足す・初めに戻す・広げる"),
    # 物語
    ("story", "ストーリーイベントを起こす・やり直す・一覧・オープニング"),
    ("flag", "物語の印（フラグ）を足す・消す・見る"),
    ("npc", "街のNPCを置く・一覧・消す"),
    ("quest", "クエストを始める・終えたことにする・初めに戻す・一覧・画面を開く"),
    ("record", "古代記録：見つけたことにする・解読・記録帳・忘れる"),
    ("bond", "NPCとの親密度を決める・足す・見る"),
    ("chronicle", "冒険日誌（新しい順に10件）"),
    # プレイヤー
    ("level", "レベルを決める・上げる・経験値を足す・ステータスを振り直す・ようす"),
    ("job", "職業を決める・外す・上位職にする・戻す・装備一式を渡す・ようす"),
    ("skill", "スキルを覚えさせる・振り直す・待ち時間を消す・ゲージを決める"),
    ("money", "所持金（ノット）を見る・決める・渡す・取る"),
    ("title", "称号を授ける・取り消す・一覧・ユニーク称号をその場で作る・期間限定の称号"),
    ("unique", "ユニーク装備の台帳：ようす・復元・授与・見回り"),
    ("connection", "コネクション量（CP）と大結晶の輝き段階：サーバー全体・足す・決める・段階・人ごと"),
    ("down", "ダウンにする・すぐ起こす・すぐ教会へ戻す"),
    ("church", "教会での復活の場所を見る・決める・消す・移る"),
    ("party", "すべてのパーティの一覧"),
    ("gacha", "祈願：画面を開く・祈願札を渡す・引く・天井の回数"),
    ("gear", "装備を、決まったレアリティ・品質・強化で渡す・耐久を決める"),
    ("accessory", "アクセサリーを、決まったサブステータスと品質で渡す"),
    ("production", "生産職と熟練度を決める・外す"),
    ("fruit", "結晶果（ステータスの実）の数を決める"),
    ("adventure", "冒険の記録（図鑑・倒した数など）を見る"),
    ("duel", "決闘：決闘場・一覧・止める"),
    ("commission", "依頼台：一覧・取り消す"),
    # 経済
    ("economy", "通貨の総量と、毎日の発行・回収・移動・直近の出し入れ"),
    ("market", "フリマ：出品の一覧・不正な出品の取り消し・露店・相場の要素"),
    ("storage", "個人倉庫を見る・復旧・容量を変える（オフラインの人も）"),
    ("shop", "店の一覧と、呼び鈴への店の割り当て"),
    # 塔と敵
    ("boss", "ボスを出し直す・技を出させる・HPを決める・かんたんモード・みんなで受ける一撃"),
    ("enemy", "敵を呼ぶ・片付ける"),
    ("route", "道中のできごと：今日の場所・すぐ出す"),
    ("solo", "ひとり確認モード：階を朝の形に戻す・ボスの門の前へ移る"),
    ("pillars", "石柱の起動を戻す・済ませる（確かめ用）"),
    ("chests", "古代の宝箱を、開けていない形に戻す（確かめ用）"),
    ("dummy", "目の前に訓練人形を置く"),
    # 街
    ("city", "街を建てる・見どころへ移る・クリエイティブで直した所を書き出す"),
    # 管理
    ("backup", "バックアップを今すぐ取る・一覧"),
    ("reset", "データをリセットする（確認を挟み、先にバックアップを取る）"),
    ("log", "管理者の操作の記録を、新しいものから見る"),
    ("testmode", "まだ公開していない会話やイベントを、自分だけが確かめる"),
    ("perf", "負荷を測る：いま・重い処理・画面の下に出す・記録・負荷のテスト"),
    ("help", "この一覧と、コマンドごとの使い方"),
    # 確認
    ("debug", "確かめ用の表示：ステータス・HPとMP・当たり判定・ヘイト・守り"),
])


def entries():
    e = OrderedDict()
    p = "commands.amemaru.help."
    e[p + "title"] = "― 管理者のコマンド（/amemaru admin …）―"
    e[p + "hint"] = "名前を押すと使い方が出ます（/amemaru admin help <名前>）。運営の手引きは docs/admin_guide.md"
    e[p + "unknown"] = "「%s」という管理者のコマンドはありません（/amemaru admin help で一覧）"
    e[p + "detail_title"] = "― /amemaru admin %s ―"
    e[p + "more"] = "（ほか %s 行）"
    e[p + "in_category"] = "分類：%s"
    for key, name in CATEGORY.items():
        e[p + "category." + key] = name
    for key, text in CMD.items():
        e[p + "cmd." + key] = text
    return e


def map_entries():
    """塔の階を順に建てる（map build floor all）。目じるし：commands.amemaru.map.built"""
    e = OrderedDict()
    p = "commands.amemaru.map."
    e[p + "all_start"] = "塔の階を、1つずつ順に建てます：%s階ぶん（%s）。止める：/amemaru admin map build floor all stop"
    e[p + "all_next"] = "%s階を建てます（%s／%s）"
    e[p + "all_done"] = "塔の階を建て終えました（建てた階 %s／%s）。/amemaru admin floor list で確かめられます"
    e[p + "all_none"] = "建てる階がありません（すべて建てています）"
    e[p + "all_running"] = "もう順に建てています（残り %s 階）"
    e[p + "all_not_running"] = "順に建てていません"
    e[p + "all_stopped"] = "順に建てるのを止めました（残りの %s 階は建てません。建てている途中の階は、そのまま建て終えます）"
    return e


def market_entries():
    """品ごとの相場（market price）。目じるし：commands.amemaru.market.factor"""
    e = OrderedDict()
    p = "commands.amemaru.market."
    e[p + "price"] = "%s：基準 %s ノット・倍率 %s%%・いまの相場 %s ノット（フリマに出せる値段 %s〜%s ノット）"
    e[p + "price_set"] = "%sの相場を変えました：基準 %s ノット・倍率 %s%%・いまの相場 %s ノット（フリマに出せる値段 %s〜%s ノット）"
    e[p + "price_none"] = "%sには相場がありません（相場表にない品か、フリマに出せない品）"
    e[p + "price_no_item"] = "「%s」という品はありません"
    return e


def insert(d, anchor, new):
    items = [(k, v) for k, v in d.items() if k not in new]
    keys = [k for k, _ in items]
    if anchor not in keys:
        raise SystemExit("言葉の目じるしがない: " + anchor)
    i = keys.index(anchor) + 1
    return OrderedDict(items[:i] + list(new.items()) + items[i:])


def main():
    groups = [(ANCHOR, entries()), ("commands.amemaru.map.built", map_entries()), ("commands.amemaru.market.factor", market_entries())]
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, new in groups:
            d = insert(d, anchor, new)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")
    print("admin lang entries:", sum(len(n) for _, n in groups), "commands:", len(CMD))


if __name__ == "__main__":
    main()
