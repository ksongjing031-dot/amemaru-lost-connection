"""12月14日（カジノの景品・リリアの店・ポッカの竿）の言葉を、日本語と英語の言語ファイルに書く（2つの表は同じ中身）。
12月14日の2回目：ガベルを「All or Nothing」に、起き上がりのメダルをやめ（REMOVED の言葉を消す）、ギャンブラー装備を足した。
店の「売る」のタブ（持っている品だけを出す・まとめて売る）の言葉も、ここで書く。

使い方: python3 -I tools/datagen/build_casino_goods_lang.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANG = [os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang", n) for n in ("ja_jp.json", "en_us.json")]

TEXTS = {
    # 品の名前（ご指示の名前：All or Nothing〈前はガベル。品の ID は gavel のまま〉・釣り竿・いい釣り竿・すごい釣り竿・ギャンブラー装備。
    # ほかはご判断の名前）
    "item.amemaru.gavel": "All or Nothing",
    "item.amemaru.gambler_hat": "ギャンブラーの帽子",
    "item.amemaru.gambler_coat": "ギャンブラーの上着",
    "item.amemaru.gambler_trousers": "ギャンブラーのズボン",
    "item.amemaru.gambler_shoes": "ギャンブラーの靴",
    "item.amemaru.fortune_incense": "強運のお香",
    "item.amemaru.jackpot_elixir": "大当たりの霊薬",
    "item.amemaru.lucky_candy": "七色のキャンディー",
    "item.amemaru.plain_rod": "釣り竿",
    "item.amemaru.good_rod": "いい釣り竿",
    "item.amemaru.great_rod": "すごい釣り竿",
    # 消耗品の説明の最後の行（ConsumableItem）【補完】
    "item.amemaru.fortune_incense.desc": "カジノの景品。火をつけると、金色の煙が運を呼びこむ",
    "item.amemaru.jackpot_elixir.desc": "カジノの景品。七色にきらめく、とっておきの霊薬",
    "item.amemaru.lucky_candy.desc": "カジノの景品。食べるまで、何の味かわからない",
    # 説明文
    "tooltip.amemaru.gavel.line1": "見ている敵（%1$sブロック以内）に右クリックで振るうと、%2$s%%でその敵を倒す",
    "tooltip.amemaru.gavel.line2": "外れると、All or Nothing は砕ける（当たれば残る）",
    "tooltip.amemaru.gavel.line3": "ボス・レイドのボスには効かない。カジノの景品",
    "tooltip.amemaru.gear.scaling": "レベルに合わせて伸びる（今は Lv%s の値）",
    # 店の「売る」のタブ（12月14日の2回目【補完】）
    "screen.amemaru.shop.sell_all": "まとめて売る",
    "screen.amemaru.shop.sell_all_sure": "本当に売る",
    "screen.amemaru.shop.sell_all_confirm": "全部で %s種類・%s個、%s ノット",
    "screen.amemaru.shop.sell_all_tip": "この店が買い取る素材を、持ち物から全部売る（2回押す）。回復薬など、素材でない品は売らない",
    "screen.amemaru.shop.nothing_owned": "この店が買い取る品を、持っていません",
    "message.amemaru.shop.sold_all": "素材を%s種類・%s個売りました（%s ノット）",
    "message.amemaru.shop.nothing_to_sell_all": "まとめて売れる素材を持っていません",
    "tooltip.amemaru.lucky_candy.line": "食べると、7種のキャンディーのどれか1つの効き目が%s倍で3分（運しだい）",
    "tooltip.amemaru.fortune.line": "使うと%1$s分のあいだ、倒した敵の落とし物が%2$s倍（自分の分）",
    "tooltip.amemaru.consumable.hp_mp_percent": "使うと、最大HPと最大MPの%s%%が戻る",
    "tooltip.amemaru.consumable.cooldown_item": "使ったあと%s秒は、同じ品が使えない",
    "tooltip.amemaru.angler_rod.lure": "入れ食い %1$s段：魚がかかるまでの待ち時間が%2$s秒短い",
    "tooltip.amemaru.angler_rod.durability": "耐久 %s",
    # 知らせ
    "message.amemaru.gavel.no_target": "All or Nothing を振るう相手がいない（%sブロック以内の敵を見て使う）",
    "message.amemaru.gavel.immune": "%sには、All or Nothing が効かない",
    "message.amemaru.gavel.killed": "All or Nothing――当たり！ %sを倒した",
    "message.amemaru.gavel.broke": "外れ……All or Nothing が砕けた（%s）",
    "message.amemaru.gavel.avoided": "%sには届かなかった（All or Nothing は無事）",
    "effect.amemaru.gamble_revive": "ギャンブラーの意地：1回の戦闘につき1回、倒れたときに、その場で HP %s%% で起き上がる",
    "message.amemaru.gamble_revive.used": "ギャンブラーの意地――その場で起き上がった（この戦闘では、もう効かない）",
    "message.amemaru.gamble_revive.party": "%sが、ギャンブラーの意地で立ち上がった",
    "message.amemaru.fortune.used": "%1$sの香りが広がる……%3$s分のあいだ、落とし物が+%2$s%%",
    "message.amemaru.consumable.full_both": "HPもMPも満タンです",
    "effect.amemaru.fortune": "強運",
    "screen.amemaru.fishing.buy_rods": "竿を買う",
    # NPC の店でも出るので「カウンター」を外した。転職の証の買える所を知らせる
    "message.amemaru.shop.too_far": "店から離れすぎています",
    "message.amemaru.job.need_token": "転職には「転職の証」が%s個要ります（冒険者ギルドの受付のリリアから買えます）",
}


# 12月14日の2回目：やめた品（起き上がりのメダル）の言葉
REMOVED = ["item.amemaru.revive_medal", "tooltip.amemaru.revive_medal.line1", "tooltip.amemaru.revive_medal.line2",
           "message.amemaru.revive_medal.used", "message.amemaru.revive_medal.party"]


def main():
    for path in LANG:
        with open(path, encoding="utf-8") as f:
            lang = json.load(f)
        for key in REMOVED:
            lang.pop(key, None)
        lang.update(TEXTS)
        with open(path, "w", encoding="utf-8") as f:
            f.write(json.dumps(lang, ensure_ascii=False, indent=2) + "\n")
    print("言葉", len(TEXTS))


if __name__ == "__main__":
    main()
