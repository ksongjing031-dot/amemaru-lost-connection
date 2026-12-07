"""ユニーク装備の共通の決まりと「零の欠片「∅」」のデータ（12月7日。Phase 8 その19の3の4）。

  python3 tools/datagen/build_unique_rules_data.py

Phase 0-A 23章「共通のルール」（確定）：唯一性（台帳・固有の番号・台帳にない複製は消えて管理者に記録）・名前の刻印（「〇〇が手にした」と
日付。譲渡されると「〇〇から△△へ」）・入手の演出（本人の画面・サーバー全体に告知・ちなんだ称号「〇〇の継承者」）・取引（取引不可／
譲渡のみ可）・失わない・復元・図鑑（すべてのユニーク装備と今の持ち主。未入手は「？？？」）。
零の欠片「∅」（お守り）：中心が欠けた白い輪。見る角度で形が変わる／零位：1回の戦闘につき1回、受ける攻撃を無効にする／NULLの核の欠片。
持ち主の名前を刻もうとすると一度消え、また書かれる（伏線2）／偉業：最終決戦の「結び」の瞬間、一番多くの仲間と結び直しの絆を
結んでいた人／取引不可。
図鑑の手がかりの書き方（隠し条件は書かない）・称号の説明・知らせの言葉は【補完】。
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import LANG, DEFS, REPO, write  # noqa: E402

#: 23章の17（UniqueService.ENTRIES と同じ並び）：(ID, 名前, 称号の名前, 図鑑の手がかり)
UNIQUES = [
    ("futatsuna", "結び打ちの剣「ふたつ名」", "ふたつ名の継承者", "物語：二人打ちで打ち上がる剣"),
    ("emil_hammer", "鍛冶の金槌「エミルの一打」", "エミルの一打の継承者", "物語：剣を打った武器職人へ"),
    ("gate_key", "守護者の記録核「第七の門鍵」", "第七の門鍵の継承者", "偉業：古代守護者の初撃破"),
    ("izelna_drop", "女王の涙「イゼルナの雫」", "イゼルナの雫の継承者", "隠し条件"),
    ("unbroken_spool", "断ち切れぬ糸巻き", "断ち切れぬ糸巻きの継承者", "偉業：断絶の執行者の初撃破"),
    ("observer_gaze", "観測者のまなざし", "観測者のまなざしの継承者", "隠し条件"),
    ("recall_bell", "呼び戻しの鐘", "呼び戻しの鐘の継承者", "物語：セレナから託される"),
    ("ember_oath", "誓いの残り火", "誓いの残り火の継承者", "物語：ガルドから託される"),
    ("okaeri_bookmark", "おかえりのしおり", "おかえりのしおりの継承者", "物語：リリアに、いちばんはじめに"),
    ("heaven_feather", "天門の羽根", "天門の羽根の継承者", "物語：ノアから"),
    ("pokka_rod", "ポッカの五十年竿", "五十年竿の継承者", "偉業：湖の主を、いちばんはじめに"),
    ("lucky_knot", "幸運の結び目", "幸運の結び目の継承者", "隠し条件"),
    ("true_eye_loupe", "真眼の拡大鏡", "真眼の拡大鏡の継承者", "偉業：依頼で、いちばんはじめの完璧"),
    ("first_page", "古代語の眼鏡「第一頁」", "第一頁の継承者", "物語：エルネストから"),
    ("zero_shard", "零の欠片「∅」", "零の欠片の継承者", "偉業：最終決戦の「結び」"),
    ("rainbow_banner", "虹橋の旗", "虹橋の旗の継承者", "運営からの授与"),
    ("festival_lantern", "祭りの灯籠", "祭りの灯籠の継承者", "運営からの授与（前夜祭）"),
]

ZERO_SHARD = OrderedDict([
    ("_comment", "零の欠片「∅」（Phase 0-A 23章のユニーク。お守り。零位：1回の戦闘につき1回、受ける攻撃を無効にする。偉業：最終決戦の"
                 "「結び」の瞬間、一番多くの仲間と結び直しの絆を結んでいた人。取引不可。tower/finale/ZeroShardService・"
                 "equipment/GearEffects.zeroGuard）"),
    ("slot", "charm"),
    ("generation", 4),
    ("floor", 20),
    ("rarity", "unique"),
    ("effects", [OrderedDict([("type", "zero_guard"), ("percent", 100)])]),
])

LANG_UNIQUE = OrderedDict()
for uid, name, title, how in UNIQUES:
    LANG_UNIQUE["unique.amemaru." + uid] = name
    LANG_UNIQUE["unique.amemaru." + uid + ".how"] = how
LANG_UNIQUE.update([
    ("unique.amemaru.trade.bound", "取引不可"),
    ("unique.amemaru.trade.give", "譲渡のみ可"),
    ("unique.amemaru.trade.give_once", "譲渡のみ可（最初の一回だけ）"),
    ("message.amemaru.unique.title", "ユニーク装備"),
    ("message.amemaru.unique.obtained_all", "%1$sが、ユニーク装備「%2$s」を手にした"),
    ("message.amemaru.unique.received", "ユニーク装備「%1$s」を、%2$sから受けついだ"),
    ("message.amemaru.unique.removed", "台帳にない「%s」の写しは、光になって消えた"),
    ("message.amemaru.unique.removed_admin", "［ユニーク装備の台帳］台帳にない「%1$s」の写しを、%2$sの持ち物から消しました（%3$s）"),
    ("message.amemaru.unique.misplaced", "［ユニーク装備の台帳］取引できない「%1$s」が、%2$sの持ち物にあります（台帳の持ち主：%3$s）"),
    ("tooltip.amemaru.unique.serial", "ユニーク装備　台帳 No.%s"),
    ("tooltip.amemaru.unique.first", "%1$sが手にした（%2$s日目）"),
    ("tooltip.amemaru.unique.moved", "%1$sから%2$sへ（%3$s日目）"),
    ("screen.amemaru.guild.tab.uniques", "ユニーク"),
    ("screen.amemaru.guild.uniques.holder", "%1$s（%2$s日目から）"),
    ("screen.amemaru.guild.uniques.nobody", "まだ、だれの手にもない"),
    ("commands.amemaru.unique.none", "%1$s（%2$s）：まだだれも持っていません"),
    ("commands.amemaru.unique.row", "%1$s（%2$s）：No.%3$s・%4$s（%5$s日目から）・譲渡 %6$s回"),
    ("commands.amemaru.unique.scanned", "いる人 %s人の持ち物を、台帳と照らしました"),
    ("commands.amemaru.unique.restore_failed", "「%s」は作り直せません（品がないか、ちがう名前です）"),
    ("commands.amemaru.unique.restored", "「%1$s」を台帳から作り直し、%2$sに渡しました（新しい番号）"),
    ("commands.amemaru.unique.forgot", "「%s」の台帳の記録を消しました"),
    ("item.amemaru.zero_shard", "零の欠片「∅」"),
    ("item.amemaru.zero_shard.effect", "零位：1回の戦闘につき1回、受ける攻撃を無効にする"),
    ("item.amemaru.zero_shard.desc", "中心が欠けた白い輪。見る角度で、形が変わる。NULLの核の欠片だという。持ち主の名前を刻もうとすると、"
                                     "一度消えて、また書かれる"),
    ("effect.amemaru.zero_guard", "零位：1回の戦闘につき1回、受ける攻撃を無効にする"),
    ("message.amemaru.zero_guard", "零位――攻撃が、ゼロになった"),
    ("message.amemaru.zero_shard.given", "結びの光の中から、白い小さな輪がひとつ、手の中に落ちてきた"),
])


def title_def(uid, name, title):
    return OrderedDict([
        ("_comment", "ユニーク装備「%s」にちなんだ称号（Phase 0-A 22章・23章「入手の演出：…ちなんだ称号『〇〇の継承者』を贈る【確定】」）。"
                     "手にした人（譲渡で受けついだ人も）に、equipment/UniqueService が渡す" % name),
        ("name", title),
        ("field", "story"),
        ("kind", "unique"),
        ("condition", OrderedDict([("type", "admin")])),
        ("description", "%sを手にした" % name),
        ("order", 900 + [u[0] for u in UNIQUES].index(uid)),
    ])


def lang_entries():
    return OrderedDict([("effect.amemaru.ember_oath", LANG_UNIQUE)])


def add_item_type():
    path = os.path.join(REPO, "src/main/resources/amemaru/item_types.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    acc = [a for a in d["accessories"] if a["id"] != "zero_shard"]
    acc.append(OrderedDict([("id", "zero_shard"), ("slot", "charm"), ("model", "geckolib")]))
    d["accessories"] = acc
    with open(path, "w", encoding="utf-8") as fp:
        json.dump(d, fp, ensure_ascii=False, indent=2)
        fp.write("\n")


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


def check():
    if len(UNIQUES) != 17 or len({u[0] for u in UNIQUES}) != 17:
        raise SystemExit("ユニーク装備は23章の17です")
    for t in LANG_UNIQUE.values():
        for ng in ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "管理者権限"):
            if ng in t:
                raise SystemExit("出さない言葉「%s」があります：%s" % (ng, t))
    for uid, name, title, how in UNIQUES:
        if len(title) > 16:
            raise SystemExit("称号が長すぎます（16字まで）：" + title)


def main():
    check()
    write(os.path.join(DEFS, "accessories", "zero_shard.json"), ZERO_SHARD)
    for uid, name, title, how in UNIQUES:
        write(os.path.join(DEFS, "titles", "heir_" + uid + ".json"), title_def(uid, name, title))
    add_item_type()
    merge_lang()
    print("titles", len(UNIQUES), "lang", len(LANG_UNIQUE))


if __name__ == "__main__":
    main()
