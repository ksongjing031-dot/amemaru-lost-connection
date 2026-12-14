"""12月14日（カジノの景品・リリアの店・ポッカの竿）の言葉を、日本語と英語の言語ファイルに書く（2つの表は同じ中身）。

使い方: python3 -I tools/datagen/build_casino_goods_lang.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANG = [os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang", n) for n in ("ja_jp.json", "en_us.json")]

TEXTS = {
    # 品の名前（ご指示の名前：ガベル・釣り竿・いい釣り竿・すごい釣り竿。ほかはご判断の名前）
    "item.amemaru.gavel": "ガベル",
    "item.amemaru.revive_medal": "起き上がりのメダル",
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
    "tooltip.amemaru.gavel.line2": "外れると、ガベルは砕ける（当たれば残る）",
    "tooltip.amemaru.gavel.line3": "ボス・レイドのボスには効かない。カジノの景品",
    "tooltip.amemaru.revive_medal.line1": "持っていると、倒れたときに一度だけ、その場でHP %s%%で起き上がる",
    "tooltip.amemaru.revive_medal.line2": "使うとなくなる。奈落・決闘・仕掛けで倒れたときには効かない。カジノの景品",
    "tooltip.amemaru.lucky_candy.line": "食べると、7種のキャンディーのどれか1つの効き目が%s倍で3分（運しだい）",
    "tooltip.amemaru.fortune.line": "使うと%1$s分のあいだ、倒した敵の落とし物が%2$s倍（自分の分）",
    "tooltip.amemaru.consumable.hp_mp_percent": "使うと、最大HPと最大MPの%s%%が戻る",
    "tooltip.amemaru.consumable.cooldown_item": "使ったあと%s秒は、同じ品が使えない",
    "tooltip.amemaru.angler_rod.lure": "入れ食い %1$s段：魚がかかるまでの待ち時間が%2$s秒短い",
    "tooltip.amemaru.angler_rod.durability": "耐久 %s",
    # 知らせ
    "message.amemaru.gavel.no_target": "ガベルを振るう相手がいない（%sブロック以内の敵を見て使う）",
    "message.amemaru.gavel.immune": "%sには、ガベルの裁きが届かない",
    "message.amemaru.gavel.killed": "ガベルの裁き！ %sを倒した",
    "message.amemaru.gavel.broke": "裁きは外れ、ガベルが砕けた……（%s）",
    "message.amemaru.gavel.avoided": "%sに裁きが届かなかった（ガベルは無事）",
    "message.amemaru.revive_medal.used": "起き上がりのメダルが砕け、その場で起き上がった",
    "message.amemaru.revive_medal.party": "%sが、起き上がりのメダルで立ち上がった",
    "message.amemaru.fortune.used": "%1$sの香りが広がる……%3$s分のあいだ、落とし物が+%2$s%%",
    "message.amemaru.consumable.full_both": "HPもMPも満タンです",
    "effect.amemaru.fortune": "強運",
    "screen.amemaru.fishing.buy_rods": "竿を買う",
    # NPC の店でも出るので「カウンター」を外した。転職の証の買える所を知らせる
    "message.amemaru.shop.too_far": "店から離れすぎています",
    "message.amemaru.job.need_token": "転職には「転職の証」が%s個要ります（冒険者ギルドの受付のリリアから買えます）",
}


def main():
    for path in LANG:
        with open(path, encoding="utf-8") as f:
            lang = json.load(f)
        lang.update(TEXTS)
        with open(path, "w", encoding="utf-8") as f:
            f.write(json.dumps(lang, ensure_ascii=False, indent=2) + "\n")
    print("言葉", len(TEXTS))


if __name__ == "__main__":
    main()
