"""祈願（ガチャ）の決まり・祈願札・ガチャ限の武器とアクセサリーを書き出す（11月27日）。

  python3 -I tools/datagen/build_gacha.py

11月27日のご指示：
  「ガチャ限定の武器や装備を追加する。ガチャを回すときはボスを二回目以上から倒すと出る専用アイテムを使う。
    専用アイテムは各層のボスから各層ごとの専用アイテムを出す仕組みにしてガチャも各層のごとのガチャにする。
    ガチャからはガチャ限のユニーク武器も作る」
決め方【補完】：
  - 祈願札（その階のボスを2回目以降に倒すと、参加した一人ずつに1〜3枚。12月24日：5枚から変えた）。1枚で1回、10枚で10回
    （★4以上が1つは出る）
  - 星：★5 1.5%（その階のガチャ限のユニーク武器。職業は階ごとに替わる）・★4 9%（その階のガチャ限のアクセサリー2つと結晶果2つ。
    12月24日：13.5%から下げ、アクセサリーを出にくくした）・★3 89.5%（その階の素材・結晶の欠片・薬）。★5が出ないまま70回目は
    必ず★5（天井。祈願ごと・人ごと。12月24日：60回から上げた）
  - ユニーク武器は、その階の上のレベルで使える、その階のレアより少し強い武器（いつも上限の数。本人専用）と、固有の特殊効果2つ
  - アクセサリーはレジェンダリー（いつも体に出さない指輪とお守り）。固有の特殊効果1つ
  - 引ける所：塔の入口の広間の祈願所の巫女ユノ（npcs/yuno.json）

書き出すもの：
  data/amemaru/amemaru/gacha/default.json・equipment/<ユニーク武器>.json・accessories/<アクセサリー>.json・
  src/main/resources/amemaru/item_types.json（足す）・言語ファイル（ja_jp と en_us は同じ）・models/item/<祈願札・アクセサリー>.json
  （ユニーク武器のモデルと絵は tools/artgen/make_gacha_weapons.py、祈願札とアクセサリーの絵は tools/artgen/make_gacha_art.py）
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, "src", "main", "resources")
DATA = os.path.join(RES, "data", "amemaru")
ASSETS = os.path.join(RES, "assets", "amemaru")

# 12月24日のご指示「ガチャの札のドロップ量を減らす。ドロップ量をランダムで1〜3にする。ガチャの天井を少し上げる。ガチャのレジェンダリーが
# 出すぎるので、もっと出づらくする」：祈願札は5枚 → 1〜3枚（その間でランダム。一人ずつ引く）、天井は60回 → 70回【補完】、★4は
# 13.5% → 9%【補完】。★4の中の重さも、アクセサリー（レジェンダリー）3 → 2・結晶果 2 → 3 にした【補完】（1回で結晶果が出る確率は
# 13.5%×4/10 ＝ 9%×6/10 ＝ 5.4% のまま。レジェンダリーのアクセサリーは 8.1% → 3.6%）
BOSS_TOKENS = [1, 3]
RATE_FIVE = 1.5
RATE_FOUR = 9.0
PITY = 70
ACCESSORY_WEIGHT = 2
FRUIT_WEIGHT = 3

# (階, 祈願のID, 祈願の名前, 色, 祈願札のID, 祈願札の名前, 祈願札の説明, ボス)
BANNERS = [
    (1, "grassland", "草原の祈願", "#E2B65A", "wish_tag_grassland", "草原の祈願札", "草原の主の記憶が、薄い琥珀の札になったもの", "草原の主ヴェルドホーン"),
    (2, "forest", "森の祈願", "#7ED957", "wish_tag_forest", "森の祈願札", "森番の古樹の記憶が、若葉の色の札になったもの", "森番の古樹オールドウォード"),
    (3, "waterway", "水路の祈願", "#4FB6F0", "wish_tag_waterway", "水路の祈願札", "大水門の番人の記憶が、青銅のふちの札になったもの", "大水門の番人ハイドラム"),
    (4, "temple", "神殿の祈願", "#F2C94C", "wish_tag_temple", "神殿の祈願札", "祈りの残響の記憶が、金の文字の札になったもの", "祈りの残響カンターレ"),
    (5, "altar", "祭壇の祈願", "#4FCC9E", "wish_tag_altar", "祭壇の祈願札", "古代守護者の記憶が、翠の格子の札になったもの", "古代守護者"),
    (6, "village", "雪村の祈願", "#BFEFFF", "wish_tag_village", "雪村の祈願札", "村長の残響の記憶が、雪の結晶の札になったもの", "村長の残響オルド"),
    (7, "iceforest", "氷林の祈願", "#C9A8FF", "wish_tag_iceforest", "氷林の祈願札", "鏡像獣の記憶が、鏡の面の札になったもの", "鏡像獣リフレクタ"),
    (8, "lake", "湖の祈願", "#A8F7FF", "wish_tag_lake", "湖の祈願札", "声なき湖主の記憶が、真珠色の札になったもの", "声なき湖主ムーネ"),
    # 11月29日：9階（11月28日に9階を作ったとき、祈願を足し忘れていた）
    (9, "castle", "王城の祈願", "#9DB4F2", "wish_tag_castle", "王城の祈願札", "氷の近衛長の記憶が、銀の紋章の札になったもの", "氷の近衛長ヴァルグリム"),
    # 11月30日：10階（第2章の締め。10階を作ったあとに、1つずつ足す予定だった祈願）
    (10, "throne", "玉座の祈願", "#E2B8F2", "wish_tag_throne", "玉座の祈願札", "忘却の女王の記憶が、オーロラのふちの札になったもの", "忘却の女王"),
    # 12月1日：11階（第3章のはじめ。11階を作ったあとに、装備・アクセサリーのあとで足す予定だった祈願）
    (11, "mine", "坑道の祈願", "#F28C38", "wish_tag_mine", "坑道の祈願札", "掘削機兵の記憶が、灼鋼のふちの札になったもの",
     "掘削機兵グランドボーラー"),
    # 12月1日：12階（装備・アクセサリーのあとで足す祈願）。色は燃える鎧の赤（11階の炉の赤橙と見分けがつくよう、赤に寄せた）
    (12, "forge", "工房の祈願", "#E85A3C", "wish_tag_forge", "工房の祈願札", "炉心の巨人の記憶が、鍛鉄のふちの札になったもの",
     "炉心の巨人フォージハート"),
    # 12月1日：13階（装備・アクセサリーのあとで足す祈願）。色は記録管理機の目の青（13階のボスの体力の帯と同じ）
    (13, "archive", "記録庫の祈願", "#7EC8FF", "wish_tag_archive", "記録庫の祈願札", "記録管理機の記憶が、白磁のふちの札になったもの",
     "記録管理機アーキビスト"),
    # 12月1日：14階（装備・アクセサリーのあとで足す祈願）。色は同期の糸の蒼（ボスの体力の帯の淡い青は13階の記録庫の青に近いので、
    # 見分けがつくよう、蒼環シリーズの光る青緑に寄せた）
    (14, "lab", "実験区画の祈願", "#6EDCCB", "wish_tag_lab", "実験区画の祈願札", "同期体の集合の記憶が、隔壁の鋼のふちの札になったもの",
     "同期体の集合コーラス"),
    # 12月1日：15階（第3章の締め。装備・アクセサリーのあとで足す祈願）。色は断絶の執行者の白（ほんの少し青。ほかの階の祈願の色と
    # 見分けがつく、ただひとつの白）。祈願札は、執行者の白い体に走る黒い切れ目のふちと、結ばれた二つの輪の紋（make_gacha_art.py）
    (15, "nexus", "中枢の祈願", "#E8EEF8", "wish_tag_nexus", "中枢の祈願札", "断絶の執行者の記憶が、黒い切れ目のふちの札になったもの",
     "断絶の執行者"),
    # 12月6日：16階（第4章のはじめ。階 → 装備 → アクセサリーのあとで足す祈願）。色は光の橋の淡い金白（ボスの体力の帯は黄。
    # 4階の神殿の金〈#F2C94C〉より淡く、15階の中枢の白より温かい）。祈願札は、白と灰の羽のふち（アルエとルエの翼）と、
    # 天門のアーチの紋（make_gacha_art.py）
    (16, "sky", "天空の祈願", "#F5E3A3", "wish_tag_sky", "天空の祈願札", "天門の双翼の記憶が、白と灰の羽のふちの札になったもの",
     "天門の双翼アルエとルエ"),
    # 12月7日：17階（階 → 装備のあとで足す祈願。第4章のアクセサリーは16階の組）。色は記憶の花の桃色（ボスの体力の帯の桃色に近い。
    # 10階の玉座の淡い藤色〈#E2B8F2〉より赤い）。祈願札は、押し花のふち（緑の葉と桃色・クリーム色・藤色の小さな花）と、
    # 金の芯の五弁の花の紋（make_gacha_art.py）
    (17, "garden", "庭園の祈願", "#F2A7C8", "wish_tag_garden", "庭園の祈願札", "庭守りの人形の記憶が、押し花のふちの札になったもの",
     "庭守りの人形ハナモリ"),
    # 12月7日：18階（階 → 装備のあとで足す祈願）。色は光輪のあたたかい白（16階の天空の淡い金〈#F5E3A3〉より白く、15階の中枢の
    # 青みの白〈#E8EEF8〉よりあたたかい）。祈願札は、白い大理石のふちに金の縁と、金の天秤の紋（make_gacha_art.py）
    (18, "sanctum", "神域の祈願", "#FFF4D6", "wish_tag_sanctum", "神域の祈願札", "問いかけの像の記憶が、金の天秤の札になったもの",
     "問いかけの像"),
    # 12月7日：19階（階 → 装備のあとで足す祈願）。色は、外殻のくもった結晶と脈打つ結晶の青紫（ボスの体力の帯の、核の水色は
    # 8階の湖の真珠色〈#A8F7FF〉・13階の記録庫の青〈#7EC8FF〉・14階の青緑〈#6EDCCB〉に近いので、どの祈願の色からも離れた青紫に）。
    # 祈願札は、外殻の暗い金属のふちと、四隅の四つの門と、まん中の核の光の紋（make_gacha_art.py）
    (19, "core", "守護領域の祈願", "#7F8CF8", "wish_tag_core", "守護領域の祈願札", "守護領域の四門の記憶が、外殻の板金の札になったもの",
     "守護領域の四門"),
    # 12月8日：20階（階 → 装備のあとで足す祈願）。20階「世界の中枢」は15階「召喚装置の中枢」（中枢の祈願）と名前が重なるので、
    # 「世界の祈願」にした。20階にはボスの部屋がなく、最終決戦の NULL は一度しか倒せないので、祈願札の手に入れ方を変えた（下の
    # AFTER_ENDING）。引くのは、最終決戦のあとに再び灯ったリンク・コアの記憶。色は、再び灯った十二の環の、暁の金とばら色のあいだの
    # 淡い橙（どの祈願の色からも離れた色）。祈願札は、虚空の藍のふちに、暁の金の環をまとった光の玉の紋（make_gacha_art.py）
    (20, "world", "世界の祈願", "#FFC48C", "wish_tag_world", "世界の祈願札", "再び灯ったリンク・コアの、十二の環の記憶が、暁の金の札になったもの",
     "リンク・コア"),
]

# 12月8日【補完】：エンディングのあとの祈願（20階）の祈願札の手に入れ方。20階にはボスの部屋がなく、最終決戦の NULL は一度しか
# 倒せない（1回目のボスでは祈願札が出ない、というこれまでの決まりのままでは、一枚も手に入らない）ので、
#   - gift：エンディングを流し終えた（エピローグに入った）ときに、サーバーにいる人みなに、ひとり gift 枚（10回引ける。★4以上が1つ）。
#     そのあとに入った人には、入ったときに。ひとりに一度だけ（20階の記念品「零の残光」と同じ渡し方）
#   - from〜to：そのあと、その階のボスを2回目から倒すと、その階の祈願札（BOSS_TOKENS 枚）に加えて、この祈願の札も BOSS_TOKENS 枚
#     （12月24日：どちらも1〜3枚。別々に引く）。
#     第4章の階のボス（16〜19階）にした（1階のボスのように、すぐ倒せる相手で札をためられないように）
AFTER_ENDING = {20: {"gift": 10, "from": 16, "to": 19}}

# ★5：ガチャ限のユニーク武器
# (階, ID, 名前, 種類, 職業, 使えるレベル, ステータス, 耐久, 特殊効果, 説明)
UNIQUES = [
    (1, "earth_horn_greatsword", "大地角の大剣", "greatsword", "knight", 8, {"attack": 22}, 460,
     [{"type": "extra_damage", "chance": 25, "percent": 50}],
     "草原の主が祈願に残した記憶から、もう一度形になった大剣。刃は苔むした大地の石、鍔からは象牙の角が二本、空へ反り返る。"
     "振り下ろすたびに刃の琥珀の筋が光り、地の底が遅れてうなる。"),
    (2, "millennium_tree_staff", "千年樹の杖", "staff", "wizard", 13, {"magic": 21, "mp": 50}, 520,
     [{"type": "heal_on_hit", "chance": 100, "percent": 4, "source": "skill"}, {"type": "regen", "percent": 1}],
     "森番の古樹が千年かけて抱いてきた種を、生きた枝が包む杖。杖の先で種が灯のように脈を打ち、葉のあいだを小さな光が飛ぶ。"
     "魔法が当たるたびに、樹液の光が持ち手へ戻ってくる。"),
    (3, "tide_chime_bow", "潮鳴りの弓", "bow", "archer", 17, {"attack": 16, "crit": 3}, 560,
     [{"type": "double_hit", "chance": 25, "percent": 50}],
     "大水門の青銅の管を、そのまま弓に曲げたもの。握りに小さな水門のハンドルがあり、弦を引くと管の中で水が鳴る。"
     "放った矢のあとを、水の写しがもう一本追いかける。"),
    (4, "hymn_great_bell", "聖歌の大鈴", "bell_staff", "healer", 20, {"magic": 24, "mp": 60, "heal_power": 7}, 600,
     [{"type": "heal_ward", "percent": 10}, {"type": "ally_power", "threshold": 8, "percent": 3}],
     "崩れた神殿で、最後まで鳴っていた大鈴。白い大理石の柄の先で金の鈴が揺れ、まわりに紫の音の羽が浮かぶ。"
     "鈴の音に包まれた仲間は、少しだけ強くなる。"),
    (5, "jade_oath_sword", "翠晶の誓剣", "sword", "knight", 25, {"attack": 22, "hp": 40}, 640,
     [{"type": "damage_reduction", "percent": 6}, {"type": "execute", "threshold": 30, "percent": 15}],
     "古代守護者の誓いを写した片手剣。白い石の刃の根もとに、翠の結晶の環が浮かんで回る。"
     "持ち主が、倒れかけた敵へ踏みこむとき、環が強く光る。"),
    (6, "snowlight_fists", "雪灯の拳甲", "gauntlets", "monk", 30, {"attack": 26, "hp": 50}, 680,
     [{"type": "double_hit", "chance": 30, "percent": 40}, {"type": "cold_resist", "percent": 30}],
     "凍った村の暖炉の火を、そのまま閉じこめた籠手。毛皮のふちと金の鎖、甲には雪灯のように光る結晶。"
     "拳が当たると、もう一つの雪の拳が続く。"),
    (7, "mirror_moon_daggers", "鏡月の双刃", "daggers", "rogue", 34, {"attack": 30, "crit": 6}, 720,
     [{"type": "double_hit", "chance": 30, "percent": 60}, {"type": "lost_resist", "percent": 15}],
     "氷の森の鏡が映した、三日月の形の双刃。刃の面がプリズムのように光を割り、振るたびに、鏡の写しの刃がもう一度走る。"
     "薄れにも、少し強い。"),
    (8, "still_lake_pearl_staff", "静湖の真珠杖", "staff", "wizard", 38, {"magic": 40, "mp": 100}, 760,
     [{"type": "extra_damage", "chance": 25, "percent": 60, "source": "skill"}, {"type": "warning_ear", "percent": 100}],
     "沈黙の湖の底で眠っていた真珠を、波紋の環が囲む杖。湖主のひげのような細い糸が、杖の先から流れる。"
     "静寂の中でも、迫る音だけは聞こえる。"),
    # 11月29日【補完】：職業は階ごとに替わる（1〜8階はナイト・ウィザード・アーチャー・ヒーラー・ナイト・モンク・ローグ・
    # ウィザード）ので、9階はアーチャー。近衛の隊列の射手の弓：仲間と並ぶほど強く、弱った敵を逃さない
    (9, "silver_crown_bow", "銀冠の王弓", "bow", "archer", 42, {"attack": 32, "crit": 7}, 800,
     [{"type": "execute", "threshold": 30, "percent": 15}, {"type": "ally_power", "threshold": 8, "percent": 3}],
     "氷の近衛長が最後まで守ろうとした、王家の冠の銀を打ち直した長弓。弓の両はしに冠の尖りが立ち、弦を引くと霜の紋章が浮かぶ。"
     "近衛の隊列と並んで射るほど、矢は重くなる。"),
    # 11月30日【補完】：10階はヒーラー（1〜9階でヒーラー・モンク・ローグが1本ずつだったので、そのうち10階の「忘れた記憶を取り戻す」に
    # いちばん合う癒し手に）。女王が最後まで手放さなかった記憶の鈴：癒した仲間を守り、忘却（ロスト状態）に強い
    (10, "never_forget_bell", "忘れじの鈴杖", "bell_staff", "healer", 46, {"magic": 48, "mp": 120, "heal_power": 13}, 840,
     [{"type": "heal_ward", "percent": 12}, {"type": "lost_resist", "percent": 25}],
     "忘却の玉座で、女王が最後まで手放さなかった記憶の鈴。オーロラの帯が柄を巻き、氷の灯籠の中で、記憶の灯が鈴の舌になって揺れる。"
     "まわりには、取り戻した記憶の欠片が浮かぶ。鳴らすたびに、忘れかけた名前がひとつ戻ってくる。"),
    # 12月1日【補完】：11階はローグ（1〜10階でモンクとローグが1本ずつだったうち、11階のボスのレアが籠手（モンク）なので、ローグに）。
    # 掘削機兵の胸の炉心（装甲板をはがすと出る）を割って打った双刃：燃える一撃と、熱に強い。11月30日のご指示
    # 「11層からは…役職の武器をもっと豪華なものにして」で、GeckoLib で描く（回る火の粉の輪・脈を打つ炉心。tools/artgen/make_gacha_core_fire.py）
    # 数は、ほかの階と同じく「その階の工房の品の1.4〜1.5倍・その階のボスのレア（掘削の拳。エピックで攻撃60）より少し上」（いつも上限で攻撃62）
    (11, "core_fire_daggers", "炉心の双刃", "daggers", "rogue", 50, {"attack": 44, "crit": 8}, 880,
     [{"type": "extra_damage", "chance": 20, "percent": 60}, {"type": "heat_resist", "percent": 30}],
     "掘削機兵の胸で燃えていた炉心を、二つに割って打ち直した双刃。黒い刃の芯を溶けた鉄が流れ、鍔の籠の中で炉心が脈を打つ。"
     "振るたびに、手のまわりを火の粉の輪がめぐり、熱は持ち主を避けて流れる。"),
    # 12月1日【補完】：12階はモンク（1〜11階で、モンクだけが1本（6階）。12階のボスのレア「炉心の槌剣」がナイトの大剣なので、モンクに）。
    # 炉心の巨人の両腕で燃えていた鎧を、二つの炉ごと打ち直した籠手。12階の「双打」（ふたりが同時に打つ）と「二人打ち」にちなんで、
    # 片方の拳が当たるともう片方が続き（二重の当たり）、仲間の起点の技に合わせた追撃が重くなる（連携の追撃。ボスのレアと同じ働き）。
    # 11月30日のご指示で GeckoLib の豪華な形（甲の上の二つの炉・拍ごとに拳を打つ二つの小槌。tools/artgen/make_gacha_twin_forge.py）。
    # 数は、ほかの階と同じく「その階の工房の品（鍛鉄のふいご籠手・攻撃45）の約1.5倍・その階のボスのレアより少し上」（いつも上限で攻撃67）
    (12, "twin_forge_fists", "双炉の拳甲", "gauntlets", "monk", 54, {"attack": 48, "hp": 80}, 920,
     [{"type": "double_hit", "chance": 30, "percent": 70}, {"type": "link_finisher", "percent": 10}],
     "炉心の巨人の両腕で燃えていた鎧を、二つの炉ごと打ち直した籠手。甲の上で、青白いふいごの炉と赤い金床の炉が肩を並べ、"
     "浮かぶ二つの小槌が、拍に合わせて拳を打つ。片方の拳が当たると、もう片方が続く。仲間の一打に合わせた拳は、なお重い。"),
    # 12月1日【補完】：13階はウィザード（1〜12階で、どの職業も2本ずつ。13階は記録の階なので、ウィザードの魔導書に。11月30日のご指示
    # 「魔法使いの武器を杖から魔導書に」の、祈願の★5で初めての魔導書）。記録管理機の胸で回っていた索引の環を、白磁の大きな魔導書に
    # 移したもの。13階の「記録」と「全員をつなぐ回路」にちなんで、ときどき光の札がもう一枚、敵を打ち（extra_damage）、仲間がそばに
    # いるほど強い（ally_power）。11月30日のご指示で GeckoLib の豪華な形（tools/artgen/make_gacha_index_tome.py）。
    # 数は、ほかの階と同じく「その階の工房の品（白磁の記録の書・魔力64・MP147）の約1.06倍」（いつも上限で魔力95）
    (13, "index_ring_tome", "索環の大魔導書", "staff", "wizard", 58, {"magic": 68, "mp": 156}, 960,
     [{"type": "extra_damage", "chance": 25, "percent": 40}, {"type": "ally_power", "threshold": 8, "percent": 3}],
     "記録管理機アーキビストの胸で回っていた索引の環を、白い磁器の表紙の大きな魔導書に移したもの。開くと、千の頁が光の札になって"
     "舞い上がり、持ち主のまわりを環になってめぐる。ときどき、札がもう一枚、敵を打つ。仲間がそばにいるほど、頁はよく響く。"),
    # 12月1日【補完】：14階はナイト（1〜13階でナイトの★5は1階と5階の2本だけで、いちばん長く出ていない。14階のボスのレアが弓
    # 〈アーチャー〉なので、ナイトに）。同期体の集合の胸で、三つの輪が重なって回っていた「同期の核」を、鍔に抱いた大剣。14階の
    # 「全員が全員の痛みを感じた」実験を、持ち主の側へ写して、仲間の痛みを少し代わりに受け（oath_guard）、仲間の輪を守る（party_ward）。
    # 11月30日のご指示で GeckoLib の豪華な形（鍔の核のまわりを、三つの輪が別々の向きに回り、ときどき同じ向きにそろう。
    # tools/artgen/make_gacha_concentric.py）。数は、ほかの階と同じく「その階の工房の品（蒼環の隔壁大剣・攻撃88）の約1.06倍」
    # （いつも上限で攻撃130）
    (14, "concentric_greatsword", "同心の大剣", "greatsword", "knight", 62, {"attack": 93}, 1000,
     [{"type": "oath_guard", "threshold": 8, "percent": 8}, {"type": "party_ward", "threshold": 8, "percent": 4}],
     "同期体の集合の胸で、三つの輪が重なって回っていた同期の核を、鍔に抱いた大剣。三つの輪はばらばらに回り、ときどき、ひとつの輪の"
     "ように重なる。持ち主は、そばの仲間の痛みを少し代わりに受け、仲間の輪を守る。……痛みを分け合うのは、ひとりで抱えるためではない。"),
    # 12月1日【補完】：15階はアーチャー（3巡目は13階のウィザード・14階のナイトのあと、いちばん長く出ていないのは9階のアーチャー。
    # 15階のボスのレアは、断ち鋏の双剣〈ローグ〉と、結び直しの外套・執行者シリーズ〈どの職業にも〉）。主観測機のレンズの奥で、順にまたたいていた七つの光と、観測所の
    # 星空の窓・観測記録7枚にちなむ。15日目から街の人に「結び人」と呼ばれることを、敵から敵へ星を結ぶ矢に写した。特殊効果は、
    # パーティの外の人とも結ぶほど強く（kindred_power。10階の女王シリーズと同じ働き。9階の銀冠の王弓・13階の索環の大魔導書の
    # ally_power とは別のものに）、白い影に呑まれたもの（ロストの魔物）をよく射抜く（lost_bane）。11月30日のご指示で GeckoLib の豪華な形
    # （腕の先の観測レンズと、握りのまわりで順に灯る七つの星・光の糸で結ばれる星図。tools/artgen/make_gacha_startie.py）。数は、
    # ほかの階と同じく「その階の工房の品（星見の照準弓・攻撃54・会心8）の約1.06倍」
    (15, "star_tie_bow", "星結びの弓", "bow", "archer", 66, {"attack": 57, "crit": 8}, 1040,
     [{"type": "kindred_power", "threshold": 10, "percent": 4}, {"type": "lost_bane", "percent": 15}],
     "主観測機のレンズの奥で、順にまたたいていた七つの光を、握りのまわりに宿した弓。弦は、結び直した白い糸。放った矢は、星と星を"
     "結ぶように、光の糸を引く。……結び人の弓は、断つためではなく、結ぶために鳴る。"),
    # 12月6日【補完】：16階はヒーラー（3巡目は、いちばん長く出ていない職業から。13階のウィザード・14階のナイト・15階のアーチャーの
    # あとは、10階から出ていないヒーラー。16階のボスのレアは、双翼の外套〈どの職業にも〉）。風見の島の白い柱の上で、千年、風の向きを
    # 指してきた金の風見を、鈴杖の頭に移したもの。0-A 16階の「誰かが残って橋を支え、仲間を先へ送る」と、天門の双翼の「対の契り」
    # （墜ちた片方を、もう片方が呼び戻す）にちなんで、倒れた仲間を早く・多くのHPで起こし（quick_revive。新しい特殊効果）、回復した
    # 仲間の背を、追い風で押す（heal_haste。新しい特殊効果「送り風」）。4階の聖歌の大鈴・10階の忘れじの鈴杖（どちらも heal_ward）とは
    # 別の働きに。形は、天輝の鍵鈴杖（鍵の形）・天輝の橋剣（浮き板と台）・双翼の外套（白と灰の翼）と重ならないよう、まわる金の風見と、
    # 矢じりの先に下がる鈴・白い柱にした（tools/artgen/make_gacha_weathervane.py）。数は、ほかの階と同じく「その階の工房の品
    # （天輝の鍵鈴杖・魔力70・MP176・回復力15）の約1.06倍」
    (16, "weathervane_bell", "風見の鈴杖", "bell_staff", "healer", 70, {"magic": 74, "mp": 187, "heal_power": 16}, 1080,
     [{"type": "quick_revive", "percent": 40, "threshold": 20}, {"type": "heal_haste", "percent": 15}],
     "風見の島の白い柱の上で、千年、風の向きを指してきた金の風見を、鈴杖の頭に移したもの。白い旗の尾が風をとらえ、矢じりの先で"
     "鈴が鳴る。鈴の音は、倒れた仲間を呼び戻す風になり、癒した仲間の背を押す追い風になる。……風見は、だれかを先へ送るために、"
     "ここに残る。"),
    # 12月7日【補完】：17階はローグ（3巡目は、いちばん長く出ていない職業から。13階のウィザード・14階のナイト・15階のアーチャー・
    # 16階のヒーラーのあとは、11階から出ていないローグ〈モンクは12階〉。17階のボスのレアは、庭守りの剪定鋏〈モンク〉）。
    # ハナモリに刈られた守りの花の茎を、二振りの刃に打ち直したもの。0-A 17階の「助け合いで咲く記憶の花」と、刈られた花が
    # 助け合いでまた咲く円庭の決まりにちなんで、仲間と助け合うと刃が冴え（help_bloom。新しい特殊効果「返り花」）、枯れかけた
    # 枝を落とす剪定のように、弱った敵をよく斬る（execute）。7階の鏡月の双刃（写しの刃と薄れ）・11階の炉心の双刃（追加の火と熱）
    # とは別の働きに。形は、露花の棘刃（反った黒緑の棘）・庭守りの剪定鋏（二枚の鋼の刃）と重ならないよう、若葉の色の鋼の茎の刃と、
    # 刃の先で眠る紅いつぼみ・鍔の萼と葉にした（tools/artgen/make_gacha_rebloom.py）。数は、ほかの階と同じく「その階の工房の品
    # （露花の棘刃・攻撃60・会心9）の約1.06倍」
    (17, "rebloom_daggers", "返り花の双刃", "daggers", "rogue", 74, {"attack": 64, "crit": 9}, 1120,
     [{"type": "help_bloom", "threshold": 8, "percent": 15}, {"type": "execute", "threshold": 30, "percent": 15}],
     "刈られた守りの花の茎を、二振りの刃に打ち直した双刃。若葉の色の鋼に金の葉脈が走り、刃の先で、紅いつぼみが眠っている。"
     "仲間と手を貸し合うたびに、つぼみがひらいて、刃が冴える。枯れかけた枝は、ひと振りで落とす。……刈られた花は、"
     "助け合いで、また咲く。"),
    # 12月7日【補完】：18階はモンク（3巡目は、いちばん長く出ていない職業から。13階のウィザード・14階のナイト・15階のアーチャー・
    # 16階のヒーラー・17階のローグのあとは、12階から出ていないモンク。18階のボスのレアは、問いの法衣〈どの職業も〉）。
    # 0-A の18階の誓いの文「我らはつながる。傷つくことを、知りながら」から、仲間の傷を引き受け（oath_guard。9階の近衛の誓盾と
    # 同じ働き）、受けた傷の重さを拳に乗せる（oath_scar。新しい特殊効果「誓痕」）。6階の雪灯の拳甲・12階の双炉の拳甲とは別の働きに。
    # 形は、誓金の祈拳（数珠と光輪）・11階の掘削の拳・17階の庭守りの剪定鋏と重ならないよう、手の甲に誓いの碑の白い石板（四つの
    # 欠片の溝に、傷のように走る金の筋）と、手首の天秤の腕輪にした（tools/artgen/make_gacha_oathscar.py）。数は、ほかの階と同じく
    # 「その階の工房の品（誓金の祈拳・攻撃63・HP107）の約1.06倍」
    (18, "oath_scar_fists", "誓痕の拳", "gauntlets", "monk", 78, {"attack": 67, "hp": 113}, 1160,
     [{"type": "oath_scar", "threshold": 8, "percent": 5}, {"type": "oath_guard", "threshold": 6, "percent": 10}],
     "誓いの碑の欠片を、拳に打ちこんだ籠手。手の甲の白い石板に、金の筋が傷のように走っている。仲間の傷を引き受けるたびに、"
     "筋が灯り、拳が重くなる。……我らはつながる。傷つくことを、知りながら。"),
    # 12月7日【補完】：19階はウィザード（4巡目のはじめ。いちばん長く出ていない職業から。13階のウィザード・14階のナイト・15階の
    # アーチャー・16階のヒーラー・17階のローグ・18階のモンクのあとは、13階から出ていないウィザード。19階のボスのレアは、四門の印
    # 〈お守り。どの職業も〉）。0-A 19階の「循環路の再接続。光の糸を運んで暗い循環路をつなぐ。つないだ数だけ、サーバーのコネクション量が
    # 増える」から、魔法に使った光（MP）が、そばのほかのプレイヤーへ流れて戻り（mana_relay。新しい特殊効果「循環」）、19階に集まる
    # NULLの白の軍勢（ロストの魔物）をよく打つ（lost_bane。15階の星結びの弓と同じ働き）。2階の千年樹の杖・8階の静湖の真珠杖・13階の
    # 索環の大魔導書とは別の働きに。形は、光脈の循環書（上に浮かぶ心臓と四本の脈）・13階の索環の大魔導書（札の環と管理機の目）・
    # 15階の星結びの弓（糸で結ばれる星）と重ならないよう、頁にひらく「八つの路の盤」（外の環の泉から中の結節へ、八つの路がひとつずつ
    # 灯る）と、盤の上を飛ぶ循環路の守り霊にした（tools/artgen/make_gacha_eight_paths.py）。数は、ほかの階と同じく「その階の工房の品
    # （光脈の循環書・魔力90・MP205）の約1.06倍」
    (19, "eight_path_tome", "八路の大魔導書", "staff", "wizard", 82, {"magic": 95, "mp": 217}, 1200,
     [{"type": "mana_relay", "threshold": 10, "percent": 20}, {"type": "lost_bane", "percent": 15}],
     "リンク・コアの外殻で、暗く眠っていた八つの循環路を、頁の盤に写した大魔導書。めくるたびに、外の環の泉から中の結節へ、"
     "光の路がひとつずつ灯ってゆく。盤の上を、循環路の守り霊が飛ぶ。魔法に使った光は、そばの仲間のもとへ流れて戻る。"
     "……灯した路は、だれかのもとへつながっている。"),
    # 12月8日【補完】：20階はナイト（4巡目の2つ目。19階のウィザードのあとは、いちばん長く出ていない職業から。14階のナイト・15階の
    # アーチャー・16階のヒーラー・17階のローグ・18階のモンク・19階のウィザードのあとは、14階から出ていないナイト。ナイトの★5は、
    # 1階と14階が大剣なので、5階の「翠晶の誓剣」と同じ片手剣〈盾と持てる〉）。0-A 6章のリンク・コアの姿（内側から光る結晶の球と、
    # それぞれ違う角度・速さで回る12の細い環。再起動のあとは虹色の光を放つ）を、鍔に抱いた誓剣にした。最終決戦の「零化の波」で、
    # つながっている人は半分ですんだ（その19の2【補完】。つながりが人を守った）ことから、打つたびに灯が分かれて、いちばん傷ついた
    # ほかのプレイヤーを癒し（lamp_share。新しい特殊効果「分け灯」）、ナイトらしく、受けるダメージを少し減らす（damage_reduction。
    # 5階の翠晶の誓剣の6%より強く）。形は、暁光の灯台剣（鍔の灯台の灯室）・十二灯大剣（藍の円盤の十二の灯）・14階の同心の大剣（鍔の三つの輪）と
    # 重ならないよう、透きとおった刃をのぼる虹と、鍔のコアの球からひとつずつ広がる十二の環（光の点でできた環）にした
    # （tools/artgen/make_gacha_rainbow_rings.py）。数は、ほかの階と同じく「その階の工房の品（暁光の灯台剣・攻撃75）の約1.06倍」。
    # Lv は、ほかの階と同じく「その階の工房の品（Lv80）＋6」
    (20, "rainbow_ring_oath_sword", "虹環の誓剣", "sword", "knight", 86, {"attack": 80}, 1240,
     [{"type": "lamp_share", "threshold": 10, "percent": 8}, {"type": "damage_reduction", "percent": 8}],
     "再び灯ったリンク・コアの球を、鍔に抱いた誓剣。透きとおった刃の芯を、虹の光が、根もとから切っ先へのぼってゆく。鍔のまわりでは、"
     "十二の細い環が、それぞれ違う傾きと速さでめぐり、ひとつずつ灯っては、またコアへ帰る。打つたびに灯が分かれ、いちばん傷ついた"
     "仲間のもとへ飛ぶ。……ひとつの灯は、分けても減らない。"),
]
KIND_TO_ITEM = {"gauntlets": "fist"}   # item_types.json の kind（籠手は fist）
# GeckoLib で描くユニーク武器（12月1日：11階から。item_types.json に "model": "geckolib" を書く）
GEO_UNIQUES = {"core_fire_daggers", "twin_forge_fists", "index_ring_tome", "concentric_greatsword", "star_tie_bow",
               "weathervane_bell", "rebloom_daggers", "oath_scar_fists", "eight_path_tome", "rainbow_ring_oath_sword"}

# ★4：ガチャ限のアクセサリー（指輪とお守り。体には出さない）
# (階, ID, 名前, 枠, 特殊効果, 説明)
ACCESSORIES = [
    (1, "reed_whistle_ring", "草笛の指輪", "ring", {"type": "move_speed", "percent": 5},
     "草原の風を受けて鳴る、草笛の形の指輪。走るほど、軽い音がする。"),
    (1, "sunny_spot_charm", "陽だまりのお守り", "charm", {"type": "regen", "percent": 1},
     "草原の日なたの温かさを、小さな琥珀に閉じこめたお守り。"),
    (2, "moss_cloak_ring", "苔衣の指輪", "ring", {"type": "damage_reduction", "percent": 4},
     "苔をまとった古樹の枝を巻いた指輪。打たれても、苔がやわらかく受け止める。"),
    (2, "forest_light_charm", "森灯のお守り", "charm", {"type": "heal_on_hit", "chance": 30, "percent": 3},
     "迷い灯の光を、葉の形の器に入れたお守り。"),
    (3, "cogwheel_ring", "歯車の指輪", "ring", {"type": "extra_damage", "chance": 10, "percent": 30},
     "水路の機兵の歯車を磨いた指輪。噛み合うたびに、一撃が重くなる。"),
    (3, "clear_water_charm", "澄み水のお守り", "charm", {"type": "regen", "percent": 1.5},
     "大水門の澄んだ水を、青銅の小瓶に詰めたお守り。"),
    (4, "echo_note_ring", "残響の指輪", "ring", {"type": "ally_power", "threshold": 8, "percent": 2},
     "祈りの歌の残響を、銀の輪に刻んだ指輪。仲間の声が、指先に届く。"),
    (4, "bell_tone_charm", "鈴音のお守り", "charm", {"type": "heal_ward", "percent": 6},
     "神殿の小さな鈴を下げたお守り。癒しの鈴に合わせて鳴り、癒した仲間を守る。"),
    (5, "knot_lattice_ring", "結び目の指輪", "ring", {"type": "party_ward", "threshold": 8, "percent": 3},
     "結び台の格子を写した、白い石の指輪。"),
    (5, "record_core_charm", "記録核のお守り", "charm", {"type": "execute", "threshold": 30, "percent": 8},
     "翠の記録核の、ほんのかけら。弱った敵のほころびを、そっと教える。"),
    (6, "frost_weave_ring", "霜編みの指輪", "ring", {"type": "cold_resist", "percent": 30},
     "雪村の毛糸で、霜の模様を編みこんだ指輪。"),
    (6, "hearth_fire_charm", "暖炉火のお守り", "charm", {"type": "regen", "percent": 1.5},
     "雪灯亭の暖炉の火を、一粒だけ移した温かいお守り。"),
    (7, "mirror_shard_ring", "鏡片の指輪", "ring", {"type": "double_hit", "chance": 15, "percent": 30},
     "氷の鏡のかけらをはめた指輪。攻撃の影を、もう一つ映す。"),
    (7, "twilight_charm", "薄明のお守り", "charm", {"type": "lost_resist", "percent": 20},
     "夜明け前の氷林の光を閉じこめたお守り。薄れに抗う。"),
    (8, "ripple_ring", "波紋の指輪", "ring", {"type": "extra_damage", "chance": 15, "percent": 40},
     "湖の波紋を、真珠色の輪に写した指輪。"),
    (8, "pearl_charm", "真珠のお守り", "charm", {"type": "warning_ear", "percent": 100},
     "湖主のひげの根もとの真珠を、糸で包んだお守り。静けさの中で、迫る音を知らせる。"),
    # 11月29日【補完】：9階。近衛の誓い（仲間の一撃を代わりに受ける）と、近衛長の氷槍の一突き
    (9, "silver_crest_ring", "銀紋の指輪", "ring", {"type": "oath_guard", "threshold": 6, "percent": 5},
     "近衛の紋章を刻んだ銀の指輪。そばの仲間へ向いた一撃を、少しだけ代わりに受ける。"),
    (9, "spear_tip_charm", "槍穂のお守り", "charm", {"type": "execute", "threshold": 30, "percent": 10},
     "近衛長の氷槍の、穂先のかけら。弱った敵へ、最後の一突きを導く。"),
    # 11月30日【補完】：10階。記憶の灯のまわりに集まる仲間（違うパーティどうしで灯に立つ仕掛け）と、女王のオルゴールの子守歌
    (10, "memory_lamp_ring", "記憶灯の指輪", "ring", {"type": "party_ward", "threshold": 8, "percent": 4},
     "玉座の間の記憶の灯を、侍従の銀紐の輪にともした指輪。灯のまわりに集まった仲間を、そっと守る。"),
    (10, "lullaby_charm", "子守歌のお守り", "charm", {"type": "regen", "percent": 2},
     "女王のオルゴールの、いちばん小さな歯車。耳もとで、忘れられた子守歌がかすかに鳴り、傷を少しずつふさぐ。"),
    # 12月1日【補完】：11階。掘削機兵の刃（硬い鎧を削る。ボスのレア「掘削の拳」と同じ働きを、指輪の小ささで）と、坑道の線路の
    # 切り替えの台（荷車が走る線路）
    (11, "drill_blade_ring", "掘削刃の指輪", "ring", {"type": "armor_pierce", "percent": 12},
     "掘削機兵の刃の、いちばん小さな刃先を、灼鋼の輪にはめた指輪。硬い鎧ほど、よく噛む。"),
    (11, "switch_charm", "転轍のお守り", "charm", {"type": "move_speed", "percent": 8},
     "選鉱場の切り替えの台から外れた、小さな真鍮のレバーの札。坑夫たちは、これを持って線路の上を走った。足が軽くなる。"),
    # 12月1日【補完】：12階。鍛冶の相槌（親方と相方がかわるがわる打つ槌。「二人打ち」。連携の追撃）と、冷却塔の冷たい水盤（熱に強い）
    (12, "aizuchi_ring", "相槌の指輪", "ring", {"type": "link_finisher", "percent": 6},
     "親方と相方が、かわるがわる打つ槌の音を、鍛鉄の輪に刻んだ指輪。仲間の一打に、次の一打がぴたりと合う。"),
    (12, "basin_water_charm", "水盤のお守り", "charm", {"type": "heat_resist", "percent": 25},
     "冷却塔の水盤の冷たい水を、銅の小さな盃に封じたお守り。熱が寄ってくると、盃の水が静かに揺れて、熱を散らす。"),
    # 12月1日【補完】：13階。記録の在りか（ボスのレア「記録者の眼鏡」の半分の距離）と、記録の保全（受けるダメージを減らす）
    (13, "catalog_ring", "目録の指輪", "ring", {"type": "record_sight", "percent": 100, "threshold": 24},
     "大記録庫の目録の、いちばん小さな索引のレンズを、白い磁器の輪にはめた指輪。のぞくと、まだ読まれていない記録の在りかが、"
     "うっすら光って見える。"),
    (13, "preservation_charm", "保全の札", "charm", {"type": "damage_reduction", "percent": 5},
     "記録庫の棚に一枚ずつ下がっていた、「保全」と刻まれた白い磁器の札。記録を傷つけないための札だったが、持つ者の身も、"
     "少しだけ守る。"),
    # 12月1日【補完】：14階。同じ敵を狙う仲間（ボスのレア「同期の弓」と同じ働きを、指輪の小ささで。半分の +4%）と、欠落の白
    # （ロストの発生地点。ロスト耐性）
    (14, "unison_ring", "斉唱の指輪", "ring", {"type": "shared_aim", "percent": 4, "threshold": 5},
     "同期体の頭の上の蒼い輪を、小さく写した指輪。仲間と同じ敵を狙うと、輪がかすかに鳴り、ひとつの声のように重なる。"),
    (14, "named_blank_charm", "名書きの白札", "charm", {"type": "lost_resist", "percent": 20},
     "欠落の白に、自分の名前を書きこんだ札。書いた名前だけは、白い空白にも消せない。"),
    # 12月1日【補完】：15階。結び直し（ボスのレア「結び直しの外套」と同じ働きを、指輪の小ささで。半分の −25%）と、ひとりの守り
    # （執行者シリーズの糸衣「孤の守り」と同じ働きを、お守りの小ささで。半分の −5%）
    (15, "retie_ring", "結び人の指輪", "ring", {"type": "quick_retie", "percent": 25},
     "結び直した白い糸を、ひと巻きだけ指に結んだ指輪。結び目は、ほどけてもすぐに、もとの形を思い出す。"),
    (15, "lone_star_charm", "ひとつ星のお守り", "charm", {"type": "lone_guard", "threshold": 6, "percent": 5},
     "観測所の星空の窓に、ひとつだけ離れて光っていた星を写したお守り。ひとりのときほど、強く光る気がする。"),
    # 12月6日【補完】：16階。天門の双翼の「片翼では、門は守れない」（そばに仲間がいるときの守り。15階の「ひとつ星のお守り」の逆）と、
    # ボスのレア「双翼の外套」の「ゆっくり落ちる」の半分の働き（落ちたときのダメージが半分。6階の寒さ・12階の熱のように、16階の
    # 落ちる高さに抗う）
    (16, "paired_wing_ring", "比翼の指輪", "ring", {"type": "pair_guard", "threshold": 6, "percent": 5},
     "白い羽根と灰の羽根を一枚ずつ並べ、根もとを金の糸で結んだ指輪。片方の翼だけでは飛べない一対の鳥のように、そばに仲間がいる"
     "ときほど、強く守る。"),
    (16, "cotton_cloud_charm", "綿雲のお守り", "charm", {"type": "fall_guard", "percent": 50},
     "雲海の上の、ひとつまみの綿雲を、白金の細い輪に閉じこめたお守り。落ちる人の下に、ふわりと集まってくる。"),
    # 12月7日【補完】：17階。助け合いで咲く記憶の花（★5「返り花の双刃」の返り花を、指輪の小ささで。8秒 +6%）と、白い花の忘却
    # （ロスト状態「忘却」に抗う。忘れな草。花言葉は「わたしを忘れないで」）
    (17, "pressed_flower_ring", "押し花の指輪", "ring", {"type": "help_bloom", "threshold": 8, "percent": 6},
     "記憶の庭園で、だれかと手を貸し合ったときに咲いた小さな花を、押し花にして、透かしの金の輪にはめた指輪。仲間と助け合うたびに、"
     "花びらがかすかに色づく。"),
    (17, "forget_me_not_charm", "忘れな草のお守り", "charm", {"type": "lost_resist", "percent": 25},
     "空色の小さな忘れな草を、ひと房、結んだお守り。白い花の野の風にも、色が抜けない。花言葉は「わたしを忘れないで」。"),
    # 12月7日【補完】：18階。誓いの碑の誓い（★5「誓痕の拳」の誓痕を、指輪の小ささで。10%ごとに +2%）と、静寂の聖堂（ロスト状態
    # 「静寂」に抗う。新しい特殊効果 hush_ward「静寂よけ」。沈黙の司祭の香を、逆に清めの香として小袋に。完全な静寂の区画の中では
    # 途切れない〈LostService#keep〉）
    (18, "oath_ring", "誓いの指輪", "ring", {"type": "oath_scar", "threshold": 8, "percent": 2},
     "金の細い輪に、誓いの碑のかけらをひとつ留めた指輪。傷を負うたびに、かけらの奥で、小さな文字が灯る。"),
    (18, "hush_sachet", "静けさの香袋", "charm", {"type": "hush_ward", "percent": 50},
     "沈黙の司祭の香を、白い布で包みなおした小袋。焚かずに持つと、ふしぎと音が遠のかない。"),
    # 12月7日【補完】：19階。循環路の結節（★5「八路の大魔導書」の循環を、指輪の小ささで。使ったMPの6%）と、循環路の守り霊（光の糸を
    # 運ぶ人について飛び、断絶の尖兵の断ちの刃を受け止める）の淡い光（ロスト状態「断線」に抗う。新しい特殊効果 sever_ward「断線よけ」。
    # 18階の「静寂よけ」と同じ働きを、断線に）
    (19, "node_ring", "結節の指輪", "ring", {"type": "mana_relay", "threshold": 10, "percent": 6},
     "外殻の板金の細い輪に、循環路の結節をひとつ留めた指輪。魔法を使うたびに、結節の奥を光が走り、そばの仲間のもとへ抜けてゆく。"),
    (19, "warden_lamp_charm", "守り灯のお守り", "charm", {"type": "sever_ward", "percent": 50},
     "循環路の守り霊の淡い光を、環の金の小さな灯籠に入れたお守り。断ちの刃の冷たさを、光がやわらげる。"),
    # 12月8日【補完】：20階。分け灯（★5「虹環の誓剣」の分け灯を、指輪の小ささで。与えたダメージの3%）と、届かぬ手（ロスト状態
    # 「届かぬ手」〈受ける回復が0になる〉に抗う。新しい特殊効果 reach_ward「届かぬ手よけ」。18階の「静寂よけ」・19階の「断線よけ」と
    # 同じ働きを、届かぬ手に。最終決戦の「零の輪」と、この祈願の札が出る16〜19階のボスのうち、19階の門の番人の「届かぬ手」にも）
    (20, "lamp_share_ring", "分け灯の指輪", "ring", {"type": "lamp_share", "threshold": 10, "percent": 3},
     "暁の金の細い輪に、中枢の光粒をひと粒、小さな灯籠に入れて留めた指輪。打つたびに灯がふたつに分かれ、いちばん傷ついた仲間の"
     "もとへ飛んでゆく。"),
    (20, "hand_lamp_charm", "手灯のお守り", "charm", {"type": "reach_ward", "percent": 50},
     "ほどけた白糸で編んだ小さな袋に、中枢の光粒をひと粒入れたお守り。白い空白のなかでも、のばした手の先を、ほのかに照らす。"),
]

# ★4の結晶果（階ごとに2つ）と、★3（その階の素材・結晶の欠片・薬）
FRUITS = {1: ("crimson", "jade"), 2: ("azure", "jade"), 3: ("amber", "azure"), 4: ("white", "azure"), 5: ("gold", "violet"),
          6: ("crimson", "white"), 7: ("violet", "gold"), 8: ("azure", "amber"), 9: ("gold", "white"), 10: ("violet", "jade"),
          11: ("crimson", "amber"), 12: ("gold", "azure"), 13: ("azure", "violet"), 14: ("azure", "white"), 15: ("white", "gold"),
          # 12月6日：白は雲海の白、琥珀は光の橋の淡い金（まだ使っていない組）
          16: ("white", "amber"),
          # 12月7日：紅は記憶の薔薇、菫は藤（まだ使っていない組）
          17: ("crimson", "violet"),
          # 12月7日：琥珀は神殿の金箔、菫は光喰いの膜（まだ使っていない組）
          18: ("amber", "violet"),
          # 12月7日：白は白の軍勢の白の多面体、菫は外殻のくもった結晶（まだ使っていない組）
          19: ("white", "violet"),
          # 12月8日：金は暁の金、琥珀は中枢の光粒（まだ使っていない組）
          20: ("gold", "amber")}
MATERIALS = {
    1: ["ancient_stone", "moss_iron", "tsunomofu_fluff", "bee_stinger", "chipped_fang"],
    2: ["old_bark", "glowcap", "wisp_wick", "shade_tail", "moss_iron"],
    3: ["gnawed_cog", "murky_gel", "waterway_bronze", "catfish_whisker", "flow_crystal"],
    4: ["statue_shard", "song_crystal", "beetle_shell", "sacred_mane"],
    5: ["watcher_lens", "sentinel_plate", "drone_spring", "jade_core_shard"],
    6: ["frost_silver", "ice_crystal", "frozen_fur", "frost_fang"],
    7: ["ice_feather", "mirror_ice", "ice_antler", "icicle_wing"],
    8: ["fish_scale", "voice_stone", "crane_plume", "mist_thread"],
    9: ["castle_ice", "guard_ice", "torn_page", "hound_collar"],
    10: ["aurora_ice", "attendant_cord", "bud_petal", "memory_shard"],
    11: ["scorch_ore", "drill_tip", "lava_scale", "ember_wing"],
    12: ["forged_ingot", "hammer_pin", "molten_drop", "mold_shard"],
    13: ["research_paper", "warden_plate", "chimera_hide", "ghost_ink"],
    14: ["subject_tag", "bulkhead_plate", "sync_thread", "alarm_lens"],
    15: ["severed_thread", "sentry_prism", "observer_lens", "circuit_stone"],
    16: ["silver_feather", "cloud_pearl", "gale_core", "light_thread", "skyglow_stone"],
    17: ["shear_shard", "moth_scale", "echo_thorn", "white_petal", "memory_dew"],
    18: ["oath_steel_shard", "oath_stone_chip", "hush_incense", "eater_membrane", "temple_gold_leaf"],
    19: ["ring_shard", "sever_edge", "null_facet", "shell_plate", "pulse_crystal"],
    20: ["white_shell_shard", "unravelled_thread", "zero_mask_shard", "core_mote"],
}
# 12月8日【補完】：★3に、ほかの素材より出にくく入れる品（ID, いくつ, 重み）。20階の素材は、最終決戦の白の眷属と NULL の投影体
# （と降り口の宝箱）からしか出ず（決戦のあとの20階には魔物が出ない）、投影の残光は NULL の投影体からしか出ないのに、暁光シリーズの
# 武器・盾・胴に1つずつ要るので、決戦に来られなかった人や、あとから来た人も作れるように、世界の祈願の★3に1つずつ、まれに入れる
# （ほかの素材の重み4に対して1）
RARE_THREE = {20: [("projection_afterglow", 1, 1)]}


def effect_text(effect):
    kind = effect["type"]
    p = fmt(effect.get("percent", 0))
    if kind == "extra_damage":
        return "攻撃が当たると%d%%の確率で、与えたダメージの%s%%を追加で与える" % (effect["chance"], p)
    if kind == "damage_reduction":
        return "敵から受けるダメージ −%s%%" % p
    if kind == "heal_on_hit":
        return "攻撃が当たると%d%%の確率で、与えたダメージの%s%%だけHPが回復する" % (effect["chance"], p)
    if kind == "execute":
        return "HPが%d%%以下の敵に与えるダメージ +%s%%" % (effect["threshold"], p)
    if kind == "move_speed":
        return "移動の速さ +%s%%" % p
    if kind == "regen":
        return "5秒ごとに、最大HPの%s%%だけHPが回復する" % p
    if kind == "cold_resist":
        return "寒さ（凍え・凍結）と、遅くなる効果の時間 −%s%%" % p
    if kind == "lost_resist":
        return "ロスト耐性 +%s%%（ロスト状態の時間が短くなる）" % p
    if kind == "ally_power":
        return "%sブロック以内の味方1人ごとに、与えるダメージ +%s%%（5人まで）" % (fmt(effect["threshold"]), p)
    if kind == "heal_ward":
        return "スキルで味方を回復すると、その味方の防御 +%s%%（5秒）" % p
    if kind == "party_ward":
        return "%sブロック以内に味方が3人以上いると、自分とその味方の受けるダメージ −%s%%" % (fmt(effect["threshold"]), p)
    if kind == "double_hit":
        return "攻撃が当たると%d%%の確率で、写しがもう一度当たる（与えたダメージの%s%%）" % (effect["chance"], p)
    if kind == "warning_ear":
        return "ロスト状態「静寂」の間も、予兆の音が自分にだけ聞こえる"
    if kind == "oath_guard":
        return "%sブロック以内の味方が受けるダメージの%s%%を、代わりに受ける" % (fmt(effect["threshold"]), p)
    if kind == "armor_pierce":
        return "攻撃が当たるとき、敵の防御の %s%% を無視する" % p
    if kind == "heat_resist":
        return "熱がたまりにくい（熱のたまり方 −%s%%。冷えるのは変わらない）" % p
    if kind == "link_finisher":
        return "連携が決まった追撃のダメージ +%s%%" % p
    if kind == "record_sight":
        return "まだ読んでいない古代記録のある所が、光って見える（%sブロックのうち）" % fmt(effect["threshold"])
    if kind == "shared_aim":
        return "同じ敵を%s秒のうちに攻撃した味方1人ごとに、その敵に与えるダメージ +%s%%（3人まで）" % (fmt(effect["threshold"]), p)
    if kind == "lost_bane":
        return "ロストの魔物に与えるダメージ +%s%%" % p
    if kind == "quick_retie":
        return "結び直しにかかる時間 −%s%%（ロスト状態の結び直しと、断ち切りの結び直し。ふたりのどちらかが着けていれば。合わせて −50%%まで）" % p
    if kind == "lone_guard":
        return "まわり%sブロックに味方がいないとき、受けるダメージ −%s%%（同じ効果は重ならず、いちばん大きいものが効く）" % (
            fmt(effect["threshold"]), p)
    if kind == "pair_guard":
        return "まわり%sブロックに味方がいるとき、受けるダメージ −%s%%（同じ効果は重ならず、いちばん大きいものが効く）" % (
            fmt(effect["threshold"]), p)
    if kind == "fall_guard":
        return "落ちたときのダメージ −%s%%" % p
    if kind == "help_bloom":
        return "ほかのプレイヤーと助け合う（回復・蘇生・支え・連携技・結び直し）と、%s秒のあいだ、与えるダメージ +%s%%" % (
            fmt(effect["threshold"]), p)
    if kind == "oath_scar":
        return "直前の%s秒に受けたダメージが、最大HPの10%%になるごとに、与えるダメージ +%s%%（5段まで。仲間の代わりに受けた分も数える）" % (
            fmt(effect["threshold"]), p)
    if kind == "hush_ward":
        return "ロスト状態「静寂」の時間 −%s%%" % p
    if kind == "mana_relay":
        return "スキルでMPを使うと、使ったMPの%s%%が、%sブロック以内のほかのプレイヤー（4人まで）に戻る" % (p, fmt(effect["threshold"]))
    if kind == "sever_ward":
        return "ロスト状態「断線」の時間 −%s%%" % p
    if kind == "lamp_share":
        return LAMP_SHARE_TEXT % (p, fmt(effect["threshold"]))
    if kind == "reach_ward":
        return "ロスト状態「届かぬ手」の時間 −%s%%" % p
    raise ValueError(kind)


# 12月8日：20階の祈願で足した特殊効果「分け灯」の説明文（装備の説明の1行と、アクセサリーの効き目の行で同じ）
LAMP_SHARE_TEXT = "攻撃が当たると、与えたダメージの%s%%だけ、%sブロック以内で、HPの割合がいちばん低いほかのプレイヤーが回復する"


def fmt(value):
    return ("%d" % value) if abs(value - round(value)) < 1e-9 else ("%.1f" % value)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")


def read_json(path):
    with open(path, encoding="utf-8") as fp:
        return json.load(fp)


def banner_json():
    banners = []
    for floor, bid, name, color, token, token_name, _desc, boss in BANNERS:
        unique = next(u for u in UNIQUES if u[0] == floor)
        accessories = [a for a in ACCESSORIES if a[0] == floor]
        fruit = FRUITS[floor]
        potion = "healing_potion_small" if floor <= 3 else "healing_potion_medium"
        water = "mana_water_small" if floor <= 3 else "mana_water_medium"
        three = [{"item": "amemaru:crystal_shard", "count": [2, 4], "weight": 6},
                 {"item": "amemaru:" + potion, "count": [2, 3], "weight": 5},
                 {"item": "amemaru:" + water, "count": [2, 3], "weight": 5},
                 {"item": "amemaru:repair_kit", "weight": 2},
                 {"item": "amemaru:return_feather", "count": [1, 2], "weight": 2}]
        for m in MATERIALS[floor]:
            three.append({"item": "amemaru:" + m, "count": [2, 4], "weight": 4})
        for m, count, weight in RARE_THREE.get(floor, []):
            three.append({"item": "amemaru:" + m, "count": [count, count], "weight": weight})
        one = {
            "id": bid,
            "floor": floor,
            "name": name,
            "text": "%sの記憶を引く。★5は「%s」（%s）。" % (boss, unique[2], JOB_NAMES[unique[4]]),
            "token": "amemaru:" + token,
            "color": color,
            "rates": {"5": RATE_FIVE, "4": RATE_FOUR},
            "pity": PITY,
            "pool": {
                "5": [{"item": "amemaru:" + unique[1]}],
                "4": [{"item": "amemaru:" + a[1], "weight": ACCESSORY_WEIGHT} for a in accessories]
                     + [{"item": "amemaru:crystal_fruit_" + f, "weight": FRUIT_WEIGHT} for f in fruit],
                "3": three,
            },
        }
        if floor in AFTER_ENDING:
            one["after_ending"] = dict(AFTER_ENDING[floor])
        banners.append(one)
    return {
        "_comment": [
            "祈願（ガチャ）の決まり（11月27日のご指示。tools/datagen/build_gacha.py で書き出す。数は【補完】）。",
            "boss_tokens：その階のボスを2回目以降に倒すと、参加した一人ずつにその階の祈願札をいくつ渡すか（[少ない数, 多い数] なら、その間で"
            "一人ずつランダム。12月24日：5枚から1〜3枚に）。",
            "ten：10回まとめて引くと、guarantee の星以上が1つは出る。npc_range：祈願所の巫女から何ブロックまで離れて引けるか。",
            "banners：階ごとの祈願。rates は★5・★4の確率（%。のこりは★3）、pity は★5が出ないまま何回目で必ず★5か（天井）。"
            "12月24日：★4を13.5%から9%、天井を60回から70回にし、★4の重さをアクセサリー2・結晶果3にした（レジェンダリーを出にくく）。",
            "after_ending（12月8日。20階の世界の祈願）：その階にはボスの部屋がないので、祈願札は gift（エンディングを流し終えたときに、"
            "ひとり何枚。ひとりに一度）と、そのあと from〜to 階のボスを2回目から倒したとき（その階の祈願札に加えて boss_tokens 枚）で"
            "手に入る。祈願は、エンディングを流し終えると開く。",
        ],
        "boss_tokens": BOSS_TOKENS,
        "ten": {"count": 10, "guarantee": 4},
        "npc_range": 8,
        "banners": banners,
    }


JOB_NAMES = {"knight": "ナイト", "wizard": "ウィザード", "healer": "ヒーラー", "archer": "アーチャー", "rogue": "ローグ", "monk": "モンク"}


def main():
    lang = {}
    manifest_path = os.path.join(RES, "amemaru", "item_types.json")
    manifest = read_json(manifest_path)

    # 祈願札（素材の一覧に足す。重なる）
    known = {m["id"] for m in manifest["materials"]}
    for floor, bid, name, color, token, token_name, desc, boss in BANNERS:
        if token not in known:
            manifest["materials"].append({"id": token, "rarity": "epic"})
        lang["item.amemaru." + token] = token_name
        if floor in AFTER_ENDING:
            # 12月8日：エンディングのあとの祈願（20階）は、手に入れ方がちがう（AFTER_ENDING）
            after = AFTER_ENDING[floor]
            lang["item.amemaru." + token + ".desc"] = (
                desc + "。エピローグを迎えたときに、ひとり%d枚届く。そのあとは、%d〜%d階のボスを2回目から倒すと、その階の祈願札と"
                       "いっしょに手に入る。塔の入口の祈願所で「%s」を1回引ける。" % (after["gift"], after["from"], after["to"], name))
        else:
            lang["item.amemaru." + token + ".desc"] = (desc + "。%d階のボス（%s）を2回目から倒すと手に入る。塔の入口の祈願所で「%s」を1回引ける。"
                                                       % (floor, boss, name))
        write_json(os.path.join(ASSETS, "models", "item", token + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + token}})

    # ★5：ユニーク武器
    known = {w["id"] for w in manifest["weapons"]}
    for (floor, wid, name, kind, job, level, stats, durability, effects, desc) in UNIQUES:
        if wid not in known:
            entry = {"id": wid, "kind": KIND_TO_ITEM.get(kind, kind)}
            if wid in GEO_UNIQUES:
                entry["model"] = "geckolib"
            manifest["weapons"].append(entry)
        write_json(os.path.join(DATA, "amemaru", "equipment", wid + ".json"), {
            "_comment": "%s（%d階の祈願の★5。ガチャ限のユニーク武器。11月27日【補完】。tools/datagen/build_gacha.py）" % (name, floor),
            "slot": "weapon",
            "generation": (floor - 1) // 5 + 1,
            "series": "%d階の祈願" % floor,
            "rarity": "unique",
            "required_level": level,
            "jobs": ["amemaru:" + job],
            "stats": stats,
            "fixed": True,
            "durability": durability,
            "binding": "bound",
            "effects": effects,
            "rare": True,
            "repair": [{"item": "amemaru:crystal_shard", "count": 3}],
            "description": desc + "（%d階の祈願の品）" % floor,
        })
        lang["item.amemaru." + wid] = name

    # ★4：アクセサリー
    known = {a["id"] for a in manifest["accessories"]}
    for (floor, aid, name, slot, effect, desc) in ACCESSORIES:
        if aid not in known:
            entry = {"id": aid, "slot": slot}
            if effect["type"] == "warning_ear":
                # アクセサリーの定義はサーバーにしかないので、クライアントが音を分けられるように種類にも書く
                entry["warning_ear"] = True
            manifest["accessories"].append(entry)
        write_json(os.path.join(DATA, "amemaru", "accessories", aid + ".json"), {
            "_comment": "%s（%d階の祈願の★4。ガチャ限のアクセサリー。11月27日【補完】。tools/datagen/build_gacha.py）" % (name, floor),
            "slot": slot,
            "generation": (floor - 1) // 5 + 1,
            "floor": floor,
            "rarity": "legendary",
            "effects": [effect],
        })
        lang["item.amemaru." + aid] = name
        lang["item.amemaru." + aid + ".desc"] = desc + "（%d階の祈願の品）" % floor
        lang["item.amemaru." + aid + ".effect"] = effect_text(effect)
        write_json(os.path.join(ASSETS, "models", "item", aid + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + aid}})

    # 12月6日：16階の祈願で足した特殊効果の説明文（装備の説明の1行。equipment/SpecialEffect#describe）
    lang["effect.amemaru.quick_revive"] = "倒れた仲間を起こすのにかかる時間 −%s%%・起こした仲間は、最大HPの %s%% 多く戻って起き上がる"
    lang["effect.amemaru.quick_revive.time"] = "倒れた仲間を起こすのにかかる時間 −%s%%"
    lang["effect.amemaru.heal_haste"] = "スキルで味方を回復すると、その味方の移動の速さ +%s%%（4秒）"
    lang["effect.amemaru.pair_guard"] = "まわり%sブロックに味方がいるとき、受けるダメージ −%s%%"
    lang["effect.amemaru.fall_guard"] = "落ちたときのダメージ −%s%%"
    # 12月7日：17階の祈願で足した特殊効果「返り花」
    lang["effect.amemaru.help_bloom"] = "ほかのプレイヤーと助け合う（回復・蘇生・支え・連携技・結び直し）と、%s秒のあいだ、与えるダメージ +%s%%"
    # 12月7日：18階の祈願で足した特殊効果「誓痕」「静寂よけ」（ヒーラーの「静寂払い」〈ほどく〉とは別）
    lang["effect.amemaru.oath_scar"] = ("直前の%s秒に受けたダメージが、最大HPの10%%になるごとに、与えるダメージ +%s%%"
                                        "（5段まで。仲間の代わりに受けた分も数える）")
    lang["effect.amemaru.hush_ward"] = "ロスト状態「静寂」の時間 −%s%%"
    # 12月7日：19階の祈願で足した特殊効果「循環」「断線よけ」
    lang["effect.amemaru.mana_relay"] = "スキルでMPを使うと、使ったMPの%s%%が、%sブロック以内のほかのプレイヤー（4人まで）に戻る"
    lang["effect.amemaru.sever_ward"] = "ロスト状態「断線」の時間 −%s%%"
    # 12月8日：20階の祈願で足した特殊効果「分け灯」「届かぬ手よけ」と、世界の祈願（エンディングのあとの祈願）の言葉
    lang["effect.amemaru.lamp_share"] = LAMP_SHARE_TEXT
    lang["effect.amemaru.reach_ward"] = "ロスト状態「届かぬ手」の時間 −%s%%"
    lang["screen.amemaru.gacha.how_ending"] = "祈願札：エピローグで%1$s枚・%2$s〜%3$s階ボスの2回目から%4$s枚"
    lang["screen.amemaru.gacha.locked_ending"] = ("%s階の戦いが終わり、エピローグを迎えると、この祈願が開きます。祈願札は、そのときに"
                                                  "届きます。")
    lang["gacha.amemaru.ending_gift"] = "%sが%s枚届いた。塔の入口の祈願所で、「%s」を引ける"

    write_json(manifest_path, manifest)
    write_json(os.path.join(DATA, "amemaru", "gacha", "default.json"), banner_json())
    for name in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", name + ".json")
        data = read_json(path)
        data.update(lang)
        write_json(path, data)
    # 職業の武器のタグ（スキルを使うときに見る）を、装備の定義に合わせる
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import weapon_tags
    weapon_tags.sync()
    print("祈願", len(BANNERS), "・ユニーク武器", len(UNIQUES), "・アクセサリー", len(ACCESSORIES), "・言語", len(lang))


if __name__ == "__main__":
    main()
