"""商店街の店の品と値段・相場の基準価格を、1か所から書き出す（Phase 6）。

書き出すもの（どれも data/amemaru/amemaru/ の下。データパックで上書きできる）：
  - shops/<店>.json：店の名前・店主・売る品（値段）・買い取る品（基準価格に対する割合）
  - market_prices/default.json：相場の基準価格（Phase 0-A 20章「初期相場表の考え方【提案】」）

値段の決め方【補完】：
  - 店で売る品の基準価格は、売値の80%（Phase 0-A 20章。同じ品を2軒以上で売るときは、安い方の売値から）
  - 塔の素材は「1個を手に入れるまでの平均時間（分）× 第1章の1分あたりの稼ぎ（約33ノット）」。1分に3体倒せるとして、
    1体あたり11ノット ÷ 1体あたりの落ちる数。苔鉄40・結晶の欠片110は Phase 0-A の計算例のまま
  - 作った装備・アクセサリーは、材料の基準価格の合計 × 1.2（工房のレシピから計算。10ノット単位）
  - レアの装備は、素材と同じ計算（落ちる確率から）。草原の角笛は Phase 0-A の計算例のまま
  - 店の買い取りは、基準価格の50%（塔の素材は雑貨屋だけ。ほかの店は、自分の店で売る品を買い戻す）。
    買い取り値は売値より必ず安いので、買って売るだけでは増えない
  - 結晶果・見習い装備・光のかけら（石柱の核に使う、クエストの品）は取引できないので、表に入れない
  - 12月24日：祈願の★5（ガチャ限のユニーク武器）は、雑貨屋が買い取る（gacha_unique_buys。ご回答「店で売れるようにする」）。値段は
    相場の基準価格（ユニークの基準額 ×（1＋0.035×使えるレベル））の25%（GACHA_UNIQUE_BUY_RATIO。100ノット単位）
  - 12月14日の2回目：敵が落とす素材で、どこの店も買い取らない品は、雑貨屋が買い取る（ENEMY_DROP_MATERIALS。ご指示
    「敵からのドロップ品を売る場所がない場合、売れるようにする」）。それでノットの入手量が増えるので、回復と冒険の消耗品の値段を
    上げる（RAISE。周回の稼ぎの見込みは tools/balance/prices.py。SHOPS の数は前の値段のままで、書き出すときに掛ける）
使い方: python3 -I tools/datagen/build_shops.py
"""
import glob
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru")
OUT = os.path.join(DATA, "amemaru")

# 塔の素材（第1章）：1体あたりの落ちる数（ルートテーブルの確率 × 数の平均）と、敵の種類
PER_KILL = 11.0  # 33ノット/分 ÷ 3体/分
MATERIALS = {
    "amemaru:moss_iron": 40,            # Phase 0-A の計算例（1階の雑魚から30% → 1.1分 × 33）
    "amemaru:crystal_shard": 110,       # Phase 0-A の計算例（2階の雑魚から10% → 3.3分 × 33）
    "amemaru:ancient_stone": None,      # イシクレ兵から70%で1〜2個
    "amemaru:tsunomofu_fluff": None,    # ツノモフから70%で1〜2個
    "amemaru:bee_stinger": None,        # 結晶蜂から60%
    "amemaru:chipped_fang": None,       # カケキバ狼から50%
    "amemaru:echo_fragment": None,      # 1階の雑魚から3〜5%（平均4%）
    "amemaru:soft_horn": None,          # ツノモフから2%（レア）
    "amemaru:ishikure_core": None,      # イシクレ兵から1.5%（レア）
    # 厳選の素材（Phase 6 その4。Phase 0-A 21章「厳選素材」）【補完】
    "amemaru:polishing_powder": None,   # イシクレ兵から20%で1〜2個（採掘はまだないので、石の体を削った粉として）
    "amemaru:wavering_crystal": 280,    # 1階のボスから60%（1回5分 → 8.3分 × 33）。フリマでも
    "amemaru:binding_thread": 500,      # NPCの依頼のお礼だけ（釣り・カジノの景品は Phase 7）。少ないので高め
    "amemaru:clear_echo": 1500,         # ★4以上の分解と章のボスだけ
    # 3階の素材（Phase 8 その2）【補完】。3階の敵は1階の敵の3〜4倍の時間がかかるので、落ちる確率の計算より高め
    "amemaru:gnawed_cog": 30,           # 水門ネズミから60%で1〜2個・掃除機兵から25%
    "amemaru:murky_gel": 30,            # 澱みスライムから75%で1〜2個（分かれた小さいのからも35%）
    "amemaru:waterway_bronze": 90,      # 水路掃除機兵から60%で1〜2個・番人から3〜5個（めずらしい）
    "amemaru:catfish_whisker": 120,     # 牙ナマズから55%・番人から60%（めずらしい）
    "amemaru:flow_crystal": 600,        # 名のある魔物から35%・番人から60%・宝箱から20%（レア。流紋シリーズの芯）
    # 2階の素材（11月24日。階ごとのアクセサリーの材料）【補完】。2階の敵は1階の2〜3倍の時間がかかる
    "amemaru:old_bark": 25,             # 樹皮兵から55%で1〜2個
    "amemaru:glowcap": 25,              # ポコダケから55%で1〜2個
    "amemaru:wisp_wick": 60,            # 迷い灯から40%
    "amemaru:shade_tail": 70,           # 葉影ギツネから40%（素早く、倒しにくい）
    # 4階・5階の素材（11月24日）【補完】
    "amemaru:statue_shard": 35,         # 沈黙の石像から60%で1〜2個
    "amemaru:song_crystal": 45,         # 祈り手の残響から55%
    "amemaru:beetle_shell": 55,         # 結晶甲虫から50%（硬い）
    "amemaru:sacred_mane": 90,          # 欠けた聖獣から45%（強い）
    "amemaru:prayer_stone": 700,        # 名のある魔物から35%・カンターレから60%・宝箱から15%（レア）
    "amemaru:watcher_lens": 60,         # 監視眼から55%
    "amemaru:sentinel_plate": 60,       # 防衛兵から60%で1〜2個
    "amemaru:drone_spring": 70,         # 修復ドローンから50%
    "amemaru:jade_core_shard": 900,     # 名のある魔物から35%・古代守護者から100%（2〜3個）（レア。守護者シリーズの芯）
    # 6階の素材（11月25日。霜銀シリーズと6階のアクセサリーの材料）【補完】。6階の敵は5階の敵より少し硬い
    "amemaru:frost_silver": 90,         # 氷像の残響から25%・霜の欠け熊から40%・オルドから3〜5個・宝箱（霜銀シリーズの地金）
    "amemaru:ice_crystal": 70,          # 氷像の残響から55%で1〜2個・凍て鳥から30%・霜狼から15%
    "amemaru:frozen_fur": 40,           # 霜狼から55%・霜の欠け熊から70%で1〜2個
    "amemaru:frost_fang": 45,           # 霜狼から35%
    "amemaru:ice_feather": 45,          # 凍て鳥から60%
    # 7階の素材（11月25日。7階のアクセサリーと鏡氷の短剣の修理の材料）【補完】
    "amemaru:mirror_ice": 80,           # 写し身から55%・吹雪の精から15%
    "amemaru:ice_antler": 45,           # 氷角鹿から60%
    "amemaru:icicle_wing": 45,          # つらら蝙蝠から60%
    "amemaru:blizzard_core": 90,        # 吹雪の精から55%
    "amemaru:prism_shard": 950,         # 名のある魔物から40%・リフレクタから3〜4個・写し身から1%（レア）
    # 8階の素材（11月25日。8階のアクセサリーと湖主の髭弓の修理の材料）【補完】
    "amemaru:silent_ice": 90,           # 無音の大魚・声喰い・氷霧の亡霊から20〜25%・ムーネから4〜6個・宝箱
    "amemaru:fish_scale": 50,           # 無音の大魚から60%（叩ける間が短い）
    "amemaru:voice_stone": 85,          # 声喰いから55%
    "amemaru:crane_plume": 50,          # 凍て鶴から60%
    "amemaru:mist_thread": 50,          # 氷霧の亡霊から60%
    "amemaru:lake_pearl": 1000,         # 名のある魔物から40%・ムーネから3〜4個・雑魚から1%（レア）
    # 9階の素材（11月28日。9階のアクセサリーの材料。11月29日にこの表へ足した：前は表になく、このスクリプトが止まっていた）【補完】
    "amemaru:castle_ice": 90,           # どの雑魚からも15〜25%・ヴァルグリムから・宝箱
    "amemaru:guard_ice": 80,            # 凍れる近衛兵から55%（像の間は硬い）
    "amemaru:ice_horseshoe": 55,        # 氷の騎兵から60%
    "amemaru:torn_page": 50,            # 書架霊から60%
    "amemaru:hound_collar": 55,         # 霜の猟犬から50%
    "amemaru:lace_scrap": 50,           # 忘れられた侍女から60%
    "amemaru:royal_seal": 1050,         # 名のある魔物から40%・ヴァルグリムから2個（レア）
    # 10階の素材（11月30日。10階のアクセサリーと女王シリーズの修理の材料）【補完】
    "amemaru:aurora_ice": 95,           # どの雑魚からも20〜25%・女王から4〜6個・宝箱
    "amemaru:attendant_cord": 50,       # 忘却の侍従から60%
    "amemaru:bud_petal": 55,            # 氷華のつぼみから65%（ひらききる前に倒す）
    "amemaru:memory_shard": 55,         # 記憶喰いから60%（倒すと強化が消える）・女王から2〜4個
    "amemaru:crown_shard": 1100,        # 名のある魔物から40%・女王から2〜4個・雑魚から0.4〜0.8%（レア）
    # 11階の素材（11月30日。tools/datagen/build_floor11_data.py と同じ値。12月1日に灼鋼シリーズの材料にもなった）【補完】
    "amemaru:scorch_ore": 100,          # 掘削ゴーレム・溶岩トカゲから・宝箱・できごとのごほうび
    "amemaru:drill_tip": 55,            # 掘削ゴーレムから
    "amemaru:lava_scale": 55,           # 溶岩トカゲから
    "amemaru:ember_wing": 50,           # 火喰いコウモリから
    "amemaru:faded_lamp": 120,          # 坑夫の残響から（アンコモン）
    "amemaru:blast_stone": 50,          # 爆ぜ岩から（爆ぜる前に倒す）
    "amemaru:magma_core": 1150,         # 名のある魔物と掘削機兵から（レア）
    # 12階の素材（12月1日。tools/datagen/build_floor12_data.py と同じ値。鍛鉄シリーズの材料にもなった）【補完】
    "amemaru:forged_ingot": 110,        # どの敵からも・宝箱・できごとのごほうび
    "amemaru:hammer_pin": 60,           # 自動槌から
    "amemaru:molten_drop": 60,          # 溶鉄スライムから
    "amemaru:mold_shard": 55,           # 鋳型の騎士から
    "amemaru:spark_ember": 55,          # 火花の精から
    "amemaru:hound_fang": 60,           # 炉の番犬から
    "amemaru:coolant_gel": 130,         # ボスから・宝箱・できごとのごほうび（アンコモン）
    "amemaru:forge_heart_shard": 1250,  # 名のある魔物と炉心の巨人から（レア）
    # 13階の素材（12月1日。tools/datagen/build_floor13_data.py と同じ値。白磁シリーズの材料にもなった）【補完】
    "amemaru:research_paper": 120,      # どの敵からも・宝箱・できごとのごほうび（アンコモン）
    "amemaru:warden_plate": 65,         # 警備機兵から
    "amemaru:chimera_hide": 65,         # 失敗作から
    "amemaru:ghost_ink": 60,            # ログゴーストから
    "amemaru:lens_shard": 60,           # 浮遊観測球から
    "amemaru:signal_crystal": 140,      # 警備機兵・浮遊観測球から少し・記録管理機から（アンコモン）
    "amemaru:archive_core_shard": 1350,  # 名のある魔物と記録管理機から（レア）
    # 14階の素材（12月1日。tools/datagen/build_floor14_data.py と同じ値。蒼環シリーズの材料にもなった）【補完】
    "amemaru:subject_tag": 125,         # どの敵からも・宝箱・できごとのごほうび（アンコモン）
    "amemaru:bulkhead_plate": 70,       # 隔離兵器から
    "amemaru:sync_thread": 70,          # 同期体ユニゾンから
    "amemaru:alarm_lens": 65,           # 警報ドローンから
    "amemaru:lacuna_dust": 65,          # 欠落の塊から
    "amemaru:sync_coil": 150,           # 隔離兵器・警報ドローンから少し・コーラスから（アンコモン）
    "amemaru:chorus_core_shard": 1450,  # 名のある魔物と同期体の集合コーラスから（レア）
    # 15階の素材（12月1日。tools/datagen/build_floor15_data.py と同じ値。星見シリーズの材料にもなった）【補完】
    "amemaru:severed_thread": 75,       # 断絶の刃・白鋏の処刑人形・防衛のごほうびから
    "amemaru:sentry_prism": 75,         # 無垢の歩哨から
    "amemaru:observer_lens": 70,        # 観測装置の暴走体・主観測機・追跡のごほうびから
    "amemaru:circuit_stone": 160,       # どの敵からも少し・追跡と防衛のごほうび・断絶の執行者から（アンコモン）
    "amemaru:executor_shard": 1600,     # 名のある魔物と断絶の執行者から（レア）
    # 16階の素材（12月6日。tools/datagen/build_floor16_data.py と同じ値。天輝シリーズの材料にもなった）【補完】
    "amemaru:silver_feather": 80,       # 天翼兵・双翼の天翼長・追跡のごほうびから
    "amemaru:cloud_pearl": 80,          # 雲鯨の幼体・雲鯨の母から
    "amemaru:gale_core": 75,            # 風切りの残響から
    "amemaru:light_thread": 80,         # 白の伝令から
    "amemaru:skyglow_stone": 170,       # どの敵からも少し・追跡と防衛のごほうび・天門の双翼から（アンコモン）
    "amemaru:twin_wing_plume": 1700,    # 名のある魔物と天門の双翼から（レア）
    # 17階の素材（12月6日。tools/datagen/build_floor17_data.py と同じ値。12月7日に露花シリーズの材料にもなった）【補完】
    "amemaru:shear_shard": 85,          # 庭師人形・庭師頭・ハナモリから
    "amemaru:moth_scale": 85,           # 記憶喰いの蝶・大翅の記憶喰いから
    "amemaru:echo_thorn": 80,           # 棘の残響・古い棘の残響から
    "amemaru:white_petal": 70,          # 白い花（ハナモリの白い種まきで咲く魔物）から
    "amemaru:memory_dew": 180,          # どの敵からも少し・ハナモリから（アンコモン）
    "amemaru:keeper_blossom": 1800,     # 名のある魔物とハナモリから（レア）
    # 18階の素材（12月7日。tools/datagen/build_floor18_data.py と同じ値。誓金シリーズの材料にもなった）【補完】
    "amemaru:oath_steel_shard": 90,     # 白の神殿騎士・神殿騎士団長・問いかけの像から
    "amemaru:oath_stone_chip": 90,      # 誓約の石像から
    "amemaru:hush_incense": 85,         # 沈黙の司祭・沈黙の大司祭から
    "amemaru:eater_membrane": 85,       # 光喰い・大いなる光喰いから
    "amemaru:temple_gold_leaf": 190,    # どの敵からも少し・問いかけの像から（アンコモン）
    "amemaru:broken_halo": 1900,        # 名のある魔物と問いかけの像から（レア）
    # 19階の素材（12月7日。tools/datagen/build_floor19_data.py と同じ値。光脈シリーズの材料にもなった）【補完】
    "amemaru:ring_shard": 95,           # 環の守り手・大いなる環の守り手・門の番人から
    "amemaru:sever_edge": 95,           # 断絶の尖兵・断絶の尖兵長・門の番人から
    "amemaru:null_facet": 90,           # 白の軍勢・白の軍勢の旗手・門の番人から
    "amemaru:shell_plate": 100,         # 環の守り手・門の番人から
    "amemaru:pulse_crystal": 200,       # どの敵からも少し・門の番人から（アンコモン）
    "amemaru:gate_fragment": 2000,      # 名のある魔物と門の番人から（レア）
    # 20階の素材（12月7日。tools/datagen/build_floor20_data.py と同じ値。暁光シリーズの材料にもなった）【補完】
    "amemaru:unravelled_thread": 130,   # 白の眷属から
    "amemaru:zero_mask_shard": 140,     # 零の眷属から
    "amemaru:white_shell_shard": 150,   # 白の巨眷属から
    "amemaru:core_mote": 420,           # どの眷属からも少し（アンコモン）
    "amemaru:projection_afterglow": 2400,  # NULL の投影体から（レア）
}
DROPS = {
    "amemaru:ancient_stone": 0.7 * 1.5,
    "amemaru:tsunomofu_fluff": 0.7 * 1.5,
    "amemaru:bee_stinger": 0.6,
    "amemaru:chipped_fang": 0.5,
    "amemaru:echo_fragment": 0.04,
    "amemaru:soft_horn": 0.02,
    "amemaru:ishikure_core": 0.015,
    "amemaru:polishing_powder": 0.2 * 1.5,
}
# レアの装備（落ちる確率から。素材と同じ計算）
RARE_GEAR = {
    "amemaru:sentinel_blade": 0.01,          # イシクレ兵から1%
    "amemaru:bee_crystal_staff": 0.01,       # 結晶蜂から1%
    "amemaru:chipped_fang_greatsword": 0.008,  # カケキバ狼から0.8%
}
FIXED = {
    "amemaru:grassland_horn": 2050,          # Phase 0-A の計算例（1回5分のボスから8% → 62分 × 33）
    "amemaru:elder_branch_staff": 3300,      # 2階のボスから6%（1回6分 → 100分 × 33）【補完】
    "amemaru:prayer_bell_staff": 4600,       # 4階のボスから5%（1回7分 → 140分 × 33）【補完】
    # 階ごとのレアのお守り（名のある魔物から5〜6%。11月24日）【補完】
    "amemaru:shade_tail_charm": 2400,
    "amemaru:water_mirror_charm": 2600,
    "amemaru:broken_seal_charm": 2800,
    "amemaru:altar_knot_charm": 3000,
    # 11月25日：6階・7階の名のある魔物のレアのお守りと、7階のボスのレア（5%。1回8分 → 160分 × 33）【補完】
    "amemaru:white_fang_charm": 3200,
    "amemaru:bear_frost_charm": 3200,
    "amemaru:white_horn_charm": 3400,
    "amemaru:blizzard_lamp_charm": 3600,
    "amemaru:mirror_ice_daggers": 5300,
    # 11月25日：8階の名のある魔物のレアのお守りと、8階のボスのレア（4%。1回9分 → 225分 × 33）【補完】
    "amemaru:frost_crown_plume": 3600,
    "amemaru:thousand_voice_stone": 3800,
    "amemaru:lake_lord_whisker_bow": 7400,
    # 11月28日：9階の名のある魔物のレアのお守りと、9階のボスのレア（4%。1回10分 → 250分 × 33）【補完】
    "amemaru:bearer_tassel": 4000,
    "amemaru:binder_bookmark": 4200,
    "amemaru:royal_oath_shield": 8300,
    # 11月30日：10階の名のある魔物のレアのお守り（5%）【補完】。女王シリーズは表に入れない（守護者シリーズと同じく、エピックの基準額）
    "amemaru:everlit_wick": 4400,
    "amemaru:glutton_stone": 4600,
    # 12月1日：11階のボスのレア「掘削の拳」（4%。1回14分 → 350分 × 33）【補完】
    "amemaru:drill_fist": 11600,
    # 12月1日：11階の名のある魔物のレアのお守り（5%）【補完】
    "amemaru:foreman_pawl": 4800,
    "amemaru:flame_throat_charm": 5000,
    # 12月1日：12階のボスのレア「炉心の槌剣」（4%。1回15分 → 375分 × 33）【補完】
    "amemaru:core_hammer_sword": 12400,
    # 12月1日：12階の名のある魔物のレアのお守り（5%）【補完】。拍子木は12階の仕掛けだけに効く新しい効き目
    "amemaru:cast_iron_clappers": 5200,
    "amemaru:searing_fang_collar": 5000,
    # 12月1日：13階の名のある魔物のレアのお守り（5%）【補完】。認証札は13階のボス戦の仕掛けだけに効く新しい効き目
    "amemaru:supervisor_pass": 5200,
    "amemaru:cage_number_tag": 5000,
    # 12月1日：13階のボスのレア「記録者の眼鏡」（4%。1回15分 → 375分 × 33。どの職業もかけられる分、少し上げた）【補完】
    "amemaru:recorder_glasses": 13000,
    # 12月1日：14階のボスのレア「同期の弓」（3%。1回16分 → 533分 × 33）【補完】
    "amemaru:sync_bow": 17600,
    # 12月1日：15階のボスのレア「断ち鋏の双剣」「結び直しの外套」（各3%。レイド1回18分 → 600分 × 33）【補完】
    "amemaru:severing_shears": 19800,
    "amemaru:retie_mantle": 19800,
    # 12月6日：16階のボスのレア「双翼の外套」（3%。レイド1回19分 → 633分 × 33）【補完】
    "amemaru:twin_wing_mantle": 20900,
    # 12月7日：17階のボスのレア「庭守りの剪定鋏」（3%。レイド1回20分 → 667分 × 33）【補完】
    "amemaru:keeper_shears": 22000,
    # 12月7日：18階のボスのレア「問いの法衣」（3%。レイド1回21分 → 700分 × 33）【補完】
    "amemaru:question_robe": 23100,
    # 12月7日：19階のボスのレア「四門の印」（どの門の番人も3%。四門の同時攻略1回22分 → 733分 × 33）【補完】
    "amemaru:four_gate_seal": 24200,
    # 12月1日：14階の名のある魔物のレアのお守り（5%）【補完】。名札は14階の封印盤だけに効く新しい効き目
    "amemaru:same_date_tag": 5400,
    "amemaru:lacuna_core_charm": 5200,
    # 12月1日：15階の名のある魔物のレアのお守り（5%）【補完】。糸留めは15階のボスの絆だけに効く新しい効き目
    "amemaru:shear_knot_charm": 5600,
    "amemaru:prime_lens_charm": 5400,
    # 12月6日：16階の名のある魔物のレアのお守り（5%）【補完】。誓い羽は対の契り（天翼長とボス）だけに効く新しい効き目
    "amemaru:captain_vow_feather": 5800,
    "amemaru:anchor_chain_charm": 5600,
}
# 表にない物：レアリティごとの基準額（×（1＋0.035×装備レベル）はゲームの中で計算する。11月24日にレベルの上限を上げたため 0.08 から）【補完】
RARITY_BASE = {"common": 30, "uncommon": 100, "rare": 400, "epic": 1600, "legendary": 6000, "unique": 20000}

TOWER_MATERIALS = ["amemaru:ancient_stone", "amemaru:moss_iron", "amemaru:crystal_shard", "amemaru:tsunomofu_fluff",
                   "amemaru:bee_stinger", "amemaru:chipped_fang", "amemaru:echo_fragment", "amemaru:soft_horn",
                   "amemaru:ishikure_core", "amemaru:polishing_powder", "amemaru:wavering_crystal"]

# 店：(ファイルの名前, 名前, 店主, 売る品 [(品, 値段) か (品, 値段, 見た目の名前, 色)], 買い取る品（None は売る品を買い戻す）)
# 11月23日の直し（「色々な店があるがどこで使うかわからないものが多いので実用的なものを置く」）：どこにも使い道のない品
# （羊毛・糸・羽根・種・骨粉・鎖・ハサミ・方位磁石・時計・リード・ろうそく・カカオなど）を外し、回復・料理屋の材料・
# 贈り物・修理・帰還・灯り・工房の材料・見た目の服に入れ替えた。どの品にも USES の「使い道」を付ける（店の画面と説明文に出る）
TAILOR_INDIGO, TAILOR_NATURAL, LEATHER_BROWN = "#3B4A8C", "#E6DCC4", "#7A4E2A"
# 12月14日の2回目：SHOPS の値段は、値上げの前のもの。書き出すときに RAISE を掛ける（raised_price）
SHOPS = [
    ("general", "雑貨屋", "マルタ・ポム", [
        ("amemaru:healing_potion_small", 100), ("amemaru:mana_water_small", 120), ("amemaru:return_feather", 150),
        ("amemaru:repair_kit", 200), ("bread", 12), ("apple", 8)], TOWER_MATERIALS),
    # 11月29日：キャンディー（食べると3分、ステータスが1つ上がる）
    ("bakery", "パン屋", "ハンナ", [("bread", 12), ("cookie", 4), ("pumpkin_pie", 18), ("amemaru:candy_strength", 150),
                             ("amemaru:candy_wisdom", 150), ("amemaru:candy_iron", 150), ("amemaru:candy_gale", 150),
                             ("amemaru:candy_keen", 150), ("amemaru:candy_vigor", 150), ("amemaru:candy_mercy", 150)], None),
    ("greengrocer", "八百屋", "トマス", [("potato", 5), ("carrot", 5), ("beetroot", 4), ("apple", 8), ("sweet_berries", 4),
                                  ("melon_slice", 3)], None),
    ("apothecary", "薬屋", "ロザリー", [("amemaru:healing_potion_small", 100), ("amemaru:healing_potion_medium", 260),
                               ("amemaru:mana_water_small", 120), ("amemaru:mana_water_medium", 300), ("amemaru:antidote", 60),
                               ("amemaru:knot_cord", 150), ("honey_bottle", 24), ("glow_berries", 8)], None),
    ("tools", "道具屋", "ゴードン", [("amemaru:return_feather", 150), ("amemaru:repair_kit", 200), ("spyglass", 120)], None),
    ("lights", "ろうそくと灯り", "ルカ", [("amemaru:hand_lantern", 300), ("amemaru:lantern_vial", 40)], None),
    ("cloth", "布と仕立て", "ソフィ", [
        ("leather_helmet", 80, "tailor_hat_indigo", TAILOR_INDIGO), ("leather_chestplate", 120, "tailor_coat_indigo", TAILOR_INDIGO),
        ("leather_leggings", 100, "tailor_trousers_indigo", TAILOR_INDIGO), ("leather_boots", 70, "tailor_boots_indigo", TAILOR_INDIGO),
        ("leather_helmet", 80, "tailor_hat_natural", TAILOR_NATURAL),
        ("leather_chestplate", 120, "tailor_coat_natural", TAILOR_NATURAL),
        ("leather_leggings", 100, "tailor_trousers_natural", TAILOR_NATURAL),
        ("leather_boots", 70, "tailor_boots_natural", TAILOR_NATURAL)], None),
    ("butcher", "肉と燻製", "ボリス", [("cooked_beef", 20), ("cooked_porkchop", 20), ("cooked_mutton", 16), ("cooked_chicken", 14)], None),
    ("books", "本と地図", "ヘルマン", [("book", 30), ("paper", 6), ("map", 40)], None),
    ("leather", "革と鞄", "ニコ", [
        ("amemaru:repair_kit", 200),
        ("leather_helmet", 60, "leather_hat_brown", LEATHER_BROWN), ("leather_chestplate", 100, "leather_coat_brown", LEATHER_BROWN),
        ("leather_leggings", 80, "leather_trousers_brown", LEATHER_BROWN), ("leather_boots", 60, "leather_boots_brown", LEATHER_BROWN)],
     None),
    ("flowers", "花と種", "リーネ", [("poppy", 4), ("dandelion", 4), ("cornflower", 4), ("allium", 6)], None),
    ("hardware", "金物屋", "オスカー", [("amemaru:repair_kit", 200), ("amemaru:moss_iron", 80), ("amemaru:ancient_stone", 25),
                               ("amemaru:crystal_shard", 220)], None),
    # 12月21日：度数の高いお酒は、はじめ茶と香辛料で売ったが、同じ日の2回目のご指示「度数の高いお酒はグスタフからの購入に変更する」で、
    # ギルドの酒場（下の guild_tavern）へ移した
    ("tea", "茶と香辛料", "ヤスミナ", [("amemaru:herb_tea", 30), ("sugar", 4), ("honey_bottle", 24), ("sweet_berries", 4)], None),
    # 12月14日：NPC の会話から開く店（NPC_SHOPS。カウンターの呼び鈴はない）。買い取りはしない
    # ギルドの窓口（リリア）：転職の証（ご指示「買えないのであれば、リリアから購入できるようにする」）・やり直しの品と冒険の基本の品
    # （ご判断）。転職の証・忘れ水・白紙の誓約書の値段は【補完】。冒険の基本の品は雑貨屋と同じ値段
    ("guild_counter", "ギルドの窓口", "リリア", [
        ("amemaru:job_change_token", 3000), ("amemaru:forget_water", 800), ("amemaru:blank_oath", 800),
        ("amemaru:return_feather", 150), ("amemaru:healing_potion_small", 100), ("amemaru:mana_water_small", 120)], []),
    # ポッカの釣り具屋：釣り竿・いい釣り竿・すごい釣り竿（ご指示。値段は【補完】）
    ("pokka_tackle", "ポッカの釣り具屋", "ポッカ", [
        ("amemaru:plain_rod", 300), ("amemaru:good_rod", 1500), ("amemaru:great_rod", 6000)], []),
    # 12月21日の2回目：ギルドの酒場（グスタフ）：度数の高いお酒（ご指示「度数の高いお酒はグスタフからの購入に変更する」）。値段は【補完】の
    # まま 500（カジノの前の「酒に飲まれたギャンブラー」に1本渡すと、その日の当たり台のヒントが1つ。1日3本までで台まで決まる。
    # 第1章の15分ほどの稼ぎ）。カウンターの呼び鈴はなく、グスタフとの会話から開く
    ("guild_tavern", "ギルドの酒場", "グスタフ", [("amemaru:strong_liquor", 500)], []),
]
# 12月14日：NPC の会話から開く店（店の定義の npc。ShopService.openFromNpc）
# 12月21日：商店街の13軒にも店の人を置いた（雑貨屋のマルタ・ポムと、ほかの12軒の店の人。名前は【補完】。tools/datagen/build_town_npcs.py）。
# 店の人との会話からも、カウンターの呼び鈴からも開く（ShopService.check はどちらの近くでもよい）
NPC_SHOPS = {"guild_counter": "amemaru:lilia", "pokka_tackle": "amemaru:pokka", "general": "amemaru:marta",
             "bakery": "amemaru:hanna", "greengrocer": "amemaru:tomas", "apothecary": "amemaru:rosalie", "tools": "amemaru:gordon",
             "lights": "amemaru:luca", "cloth": "amemaru:sophie", "butcher": "amemaru:boris", "books": "amemaru:hermann",
             "leather": "amemaru:nico", "flowers": "amemaru:lene", "hardware": "amemaru:oscar", "tea": "amemaru:yasmina",
             "guild_tavern": "amemaru:gustav"}

# 12月14日の2回目（ご指示「ノットの入手量が増えるため、買える回復アイテムなどの値段を全体的に上げる」・ご判断「プレイヤーは
# レベル上げも含めて周回することがほぼ確定しているため、それから予想を立てて組み立てて」）【補完】：
#   周回の稼ぎの見込み（tools/balance/prices.py。素材をすべて雑貨屋に売る）から、HPの回復薬を「その薬が省く自然回復の待ち時間に、
#   周回で稼げるノットの2倍」にする。回復薬（小）は1〜9階の見込みで 100→150（×1.5）、回復薬（中）は10〜19階の見込みで
#   260→470（×1.8）。同じ段の品（小＝1〜9階のころの回復・冒険の消耗品と食べ物、中＝回復薬〈中〉・マナ水〈中〉）は、回復薬との
#   値段の比を変えずに、同じ倍率で上げる。道具（ランタン・望遠鏡・地図・釣り竿）・見た目の服・贈り物だけの品・料理屋の材料だけの品
#   （じゃがいも・砂糖）・塔の素材・ギルドの窓口のやり直しの品は上げない
RAISE_SMALL = 1.5
RAISE_MEDIUM = 1.8
RAISE = {
    # 回復と冒険の消耗品（小の段）
    "amemaru:healing_potion_small": RAISE_SMALL, "amemaru:mana_water_small": RAISE_SMALL, "amemaru:antidote": RAISE_SMALL,
    "amemaru:herb_tea": RAISE_SMALL, "amemaru:knot_cord": RAISE_SMALL, "amemaru:return_feather": RAISE_SMALL,
    "amemaru:repair_kit": RAISE_SMALL, "amemaru:lantern_vial": RAISE_SMALL,
    "amemaru:candy_strength": RAISE_SMALL, "amemaru:candy_wisdom": RAISE_SMALL, "amemaru:candy_iron": RAISE_SMALL,
    "amemaru:candy_gale": RAISE_SMALL, "amemaru:candy_keen": RAISE_SMALL, "amemaru:candy_vigor": RAISE_SMALL,
    "amemaru:candy_mercy": RAISE_SMALL,
    # HPかMPが戻る食べ物（11月23日の直し：右クリックですぐに少し戻る。data/minecraft/amemaru/consumables）
    "minecraft:bread": RAISE_SMALL, "minecraft:apple": RAISE_SMALL, "minecraft:carrot": RAISE_SMALL,
    "minecraft:beetroot": RAISE_SMALL, "minecraft:melon_slice": RAISE_SMALL, "minecraft:sweet_berries": RAISE_SMALL,
    "minecraft:glow_berries": RAISE_SMALL, "minecraft:honey_bottle": RAISE_SMALL, "minecraft:cookie": RAISE_SMALL,
    "minecraft:pumpkin_pie": RAISE_SMALL, "minecraft:cooked_beef": RAISE_SMALL, "minecraft:cooked_porkchop": RAISE_SMALL,
    "minecraft:cooked_mutton": RAISE_SMALL, "minecraft:cooked_chicken": RAISE_SMALL,
    # 中の段
    "amemaru:healing_potion_medium": RAISE_MEDIUM, "amemaru:mana_water_medium": RAISE_MEDIUM,
}


def nice(value):
    """値上げのあとの値段を、きりのいい数にする（四捨五入。100以上は10ノット、20以上は5ノット、それより下は1ノット単位）。"""
    step = 10 if value >= 100 else 5 if value >= 20 else 1
    return int(step * int(value / step + 0.5))


def raised_price(item, price):
    rate = RAISE.get(full(item))
    return price if rate is None else nice(price * rate)
# 見た目の服の名前（店の画面と、買った品の名前）
LOOKS = {
    "tailor_hat_indigo": "仕立ての帽子（藍）", "tailor_coat_indigo": "仕立ての上着（藍）",
    "tailor_trousers_indigo": "仕立てのズボン（藍）", "tailor_boots_indigo": "仕立ての靴（藍）",
    "tailor_hat_natural": "仕立ての帽子（生成り）", "tailor_coat_natural": "仕立ての上着（生成り）",
    "tailor_trousers_natural": "仕立てのズボン（生成り）", "tailor_boots_natural": "仕立ての靴（生成り）",
    "leather_hat_brown": "革の帽子（茶）", "leather_coat_brown": "革の上着（茶）",
    "leather_trousers_brown": "革のズボン（茶）", "leather_boots_brown": "革の靴（茶）",
}
# 品ごとの使い道（言語ファイルの itemuse.<名前空間>.<名前>。店の画面の2行目と、持ち物の説明文に出る）【補完】
FOOD_HP, FOOD_MP = "食べるとHPが少し戻る", "食べるとMPが少し戻る"
USES = {
    "amemaru:healing_potion_small": "HPが25%戻る（戦いの最中に使える）・贈り物",
    "amemaru:healing_potion_medium": "HPが50%戻る（戦いの最中に使える）",
    "amemaru:mana_water_small": "MPが30%戻る（戦いの最中に使える）",
    "amemaru:mana_water_medium": "MPが60%戻る（戦いの最中に使える）",
    "amemaru:herb_tea": "飲むとMPが15%戻る（食べ物の仲間）",
    # 11月29日：キャンディー（くわしい数は説明文。一度に1つ・料理とは別に重なる）
    "amemaru:candy_strength": "戦いの前に食べて、しばらく攻撃を上げる",
    "amemaru:candy_wisdom": "戦いの前に食べて、しばらく魔力を上げる",
    "amemaru:candy_iron": "戦いの前に食べて、しばらく防御を上げる",
    "amemaru:candy_gale": "戦いの前に食べて、しばらく素早さを上げる",
    "amemaru:candy_keen": "戦いの前に食べて、しばらく会心を上げる",
    "amemaru:candy_vigor": "戦いの前に食べて、しばらく最大HPを上げる",
    "amemaru:candy_mercy": "戦いの前に食べて、しばらく回復量を上げる",
    "amemaru:antidote": "毒を治し、そのあと30秒は毒にならない（2階のポコダケの胞子に）",
    # 11月25日：7階からのロスト状態（Phase 0-A 11章「消耗品『結び紐』でも解除」）
    "amemaru:knot_cord": "自分とまわりの仲間のロスト状態（薄れなど）をほどく（7階から）",
    "amemaru:return_feather": "塔の中で3秒持つと、街の塔の門へ帰る",
    # 12月21日：度数の高いお酒（ギルドの酒場のグスタフが売る）
    "amemaru:strong_liquor": "カジノの前の「酒に飲まれたギャンブラー」に渡すと、その日の当たり台のヒントをくれる（1日3本まで）",
    # 12月14日：ギルドの窓口（リリア）とポッカの釣り具屋
    "amemaru:job_change_token": "4日目からの転職に1つ使う（ノットも要る。お試しの3日目までは要らない）",
    "amemaru:forget_water": "使うと、スキルツリーをすべて戻す（ポイントは返る。3秒以内に2回使う）",
    "amemaru:blank_oath": "使うと、スキルツリーをすべて戻す（ポイントは返る。3秒以内に2回使う）",
    "amemaru:plain_rod": "釣り堀と湖で使う竿（魚がかかるまでが少し短い）",
    "amemaru:good_rod": "釣り堀と湖で使う竿（魚がかかるまでが短い・壊れにくい）",
    "amemaru:great_rod": "釣り堀と湖で使う竿（すぐに魚がかかる・とても壊れにくい）",
    "amemaru:repair_kit": "防具とホットバーの装備の耐久を30%ずつ戻す",
    "amemaru:hand_lantern": "手に持つと、まわりが明るくなる（暗い所で）",
    "amemaru:lantern_vial": "その場とまわりに、90秒の灯りをともす",
    "amemaru:moss_iron": "工房の材料（作る・強化・修理）・贈り物",
    "amemaru:ancient_stone": "工房の材料（古代石シリーズ・修理）・贈り物",
    "amemaru:crystal_shard": "工房の材料（+4からの強化）・贈り物",
    "minecraft:bread": FOOD_HP + "・料理屋の材料・贈り物",
    "minecraft:apple": FOOD_HP + "・料理屋の材料",
    "minecraft:carrot": FOOD_HP + "・料理屋の材料",
    "minecraft:potato": "料理屋の材料（魚と根菜のスープ）",
    "minecraft:beetroot": FOOD_HP + "・料理屋の材料",
    "minecraft:melon_slice": FOOD_HP,
    "minecraft:sweet_berries": FOOD_MP + "・贈り物",
    "minecraft:glow_berries": FOOD_MP,
    "minecraft:honey_bottle": "飲むとMPが少し戻る・料理屋の材料・贈り物",
    "minecraft:sugar": "料理屋の材料（魚の甘辛煮）",
    "minecraft:cookie": FOOD_MP + "・贈り物",
    "minecraft:pumpkin_pie": "食べるとHPが戻る",
    "minecraft:cooked_beef": "食べるとHPが戻る・贈り物",
    "minecraft:cooked_porkchop": "食べるとHPが戻る",
    "minecraft:cooked_mutton": FOOD_HP,
    "minecraft:cooked_chicken": FOOD_HP,
    "minecraft:book": "贈り物（本の好きな人に）",
    "minecraft:paper": "贈り物（本の好きな人に）",
    "minecraft:map": "使うと、まわりの地図になる（広い所で道に迷わない）",
    "minecraft:spyglass": "のぞくと遠くまで見える（広い所で道を探す）",
    "minecraft:poppy": "贈り物（花の好きな人に）",
    "minecraft:dandelion": "贈り物（花の好きな人に）",
    "minecraft:cornflower": "贈り物（花の好きな人に）",
    "minecraft:allium": "贈り物（花の好きな人に）",
}
LOOK_USE = "見た目だけの服（守りもステータスも変わらない）"
LANG = [os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru", "lang", n) for n in ("ja_jp.json", "en_us.json")]
BUY_RATIO = 0.5
# 12月24日のご回答（「ガチャで出るユニーク武器が自分の役職では使い道がない」へ「店で売れるようにする」）【補完】：祈願の★5の買い取りは、
# 相場の基準価格（20,000 ×（1＋0.035×使えるレベル）。表にない品の計算と同じ）の25%。1階の★5（Lv8）は6,400、20階の★5（Lv86）は
# 20,100ノット（ボスを2回目から倒して★5が出るまでの平均〈約22回〉の時間に、周回で稼げるノットくらい）
GACHA_UNIQUE_BUY_RATIO = 0.25
LEVEL_STEP = 0.035
# フリーマーケットに出せない品（クエストの品）【補完】。結晶果・見習い装備・装備したボスのレア装備は、ゲームの中の決まりで出せない
# 2階の結び目の灯（鐘を鳴らすともらえる）と森番の灯（ボス戦で落ちる）も、その場の仕掛けの品なので出せない（Phase 8 その1）
UNTRADEABLE = ["amemaru:light_shard", "amemaru:knot_lantern", "amemaru:warden_light"]


def full(item):
    return item if ":" in item else "minecraft:" + item


def round_to(value, step):
    return int(step * round(value / step))


def gacha_unique_buys():
    """12月24日：雑貨屋が買い取る、祈願の★5（祈願の決まりの★5の品。階の順）と、その値段（ノット）。"""
    with open(os.path.join(OUT, "gacha", "default.json"), encoding="utf-8") as f:
        gacha = json.load(f)
    entries = []
    for banner in sorted(gacha["banners"], key=lambda b: b["floor"]):
        for five in banner["pool"]["5"]:
            item = five["item"]
            with open(os.path.join(OUT, "equipment", item.split(":", 1)[1] + ".json"), encoding="utf-8") as f:
                equipment = json.load(f)
            if equipment.get("rarity") != "unique":
                raise SystemExit("祈願の★5がユニークではありません: " + item)
            base = RARITY_BASE["unique"] * (1 + LEVEL_STEP * equipment.get("required_level", 1))
            entries.append({"item": item, "price": round_to(base * GACHA_UNIQUE_BUY_RATIO, 100)})
    return entries


def material_prices():
    prices = {}
    for item, fixed in MATERIALS.items():
        if fixed is not None:
            prices[item] = fixed
        else:
            raw = PER_KILL / DROPS[item]
            prices[item] = round_to(raw, 10) if raw >= 100 else max(1, round_to(raw, 2) if raw < 20 else round_to(raw, 5))
    return prices


def crafted_prices(materials):
    """工房で作る品：材料の基準価格の合計の1.2倍。11月25日：第2章の生産職どうしの部品（補強金具・台座布・結晶細工）は、
    素材から先に値段を決め（1回で作る数で割る）、それを材料に使う品の値段に入れる"""
    recipes = []
    for path in sorted(glob.glob(os.path.join(DATA, "recipes", "workshop", "*.json"))):
        recipe = json.load(open(path, encoding="utf-8"))
        item = "amemaru:" + os.path.splitext(os.path.basename(path))[0]
        recipes.append((item, recipe))
    known = dict(materials)
    prices = {}
    left = recipes
    while left:
        later = []
        for item, recipe in left:
            if any(ing["item"] not in known for ing in recipe["ingredients"]):
                later.append((item, recipe))
                continue
            total = sum(known[ing["item"]] * ing.get("count", 1) for ing in recipe["ingredients"])
            made = recipe.get("result", {}).get("count", 1)
            prices[item] = max(10, round_to(total * 1.2 / made, 10))
            known[item] = prices[item]
        if len(later) == len(left):
            item, recipe = later[0]
            missing = [ing["item"] for ing in recipe["ingredients"] if ing["item"] not in known]
            raise SystemExit("基準価格のない材料: %s（%s）" % (missing[0], item))
        left = later
    return prices


def enemy_drop_materials():
    """敵が落とす素材（12月14日の2回目）：品 → 落とす敵のいちばん低い階。item_types.json の materials だけ（結晶果・装備・
    アクセサリー・クエストの品は入れない）。ルートテーブル（drops.loot_table）と、まれに落とす品（drops.rare）から集める。"""
    types = json.load(open(os.path.join(ROOT, "src", "main", "resources", "amemaru", "item_types.json"), encoding="utf-8"))
    kinds = set("amemaru:" + entry["id"] for entry in types.get("materials", []))
    floors = {}

    def note(item, floor):
        if item in kinds and item not in UNTRADEABLE:
            floors[item] = min(floors.get(item, floor), floor)

    def walk(node, floor):
        if isinstance(node, dict):
            if node.get("type") == "minecraft:item" and "name" in node:
                note(node["name"], floor)
            for value in node.values():
                walk(value, floor)
        elif isinstance(node, list):
            for value in node:
                walk(value, floor)

    for path in sorted(glob.glob(os.path.join(OUT, "enemies", "*.json"))):
        enemy = json.load(open(path, encoding="utf-8"))
        floor = int(enemy.get("floor", 99))
        drops = enemy.get("drops") or {}
        table = drops.get("loot_table")
        if table:
            namespace, name = table.split(":")
            file = os.path.join(ROOT, "src", "main", "resources", "data", namespace, "loot_tables", name + ".json")
            if os.path.exists(file):
                walk(json.load(open(file, encoding="utf-8")), floor)
        for rare in drops.get("rare", []):
            note(rare["item"], floor)
    return floors


def main():
    materials = material_prices()
    prices = {}
    # 店で売る品：売値の80%（安い方の売値から）
    lowest = {}
    for _, _, _, sells, _ in SHOPS:
        for entry in sells:
            item, price = entry[0], raised_price(entry[0], entry[1])
            key = full(item)
            lowest[key] = min(lowest.get(key, price), price)
    for key, price in sorted(lowest.items()):
        prices[key] = max(1, round(price * 0.8))
    prices.update(materials)
    prices.update(crafted_prices(materials))
    for item, chance in RARE_GEAR.items():
        prices[item] = round_to(PER_KILL / chance, 10)
    prices.update(FIXED)
    # 12月14日の2回目：どこの店も買い取らない、敵が落とす素材（雑貨屋が買い取る。落とす敵の階の低い順・基準価格の安い順）
    drops = enemy_drop_materials()
    bought = set(full(i) for _, _, _, sells, buys in SHOPS
                 for i in (buys if buys is not None else [e[0] for e in sells if len(e) == 2]))
    extra = sorted((i for i in drops if i not in bought), key=lambda i: (drops[i], prices.get(i, 0), i))
    missing = [i for i in extra if prices.get(i, 0) <= 0]
    if missing:
        raise SystemExit("基準価格のない、敵の落とす素材: " + ", ".join(missing))

    os.makedirs(os.path.join(OUT, "shops"), exist_ok=True)
    for key, name, keeper, sells, buys in SHOPS:
        doc = {"name": name}
        if keeper:
            doc["keeper"] = keeper
        if key in NPC_SHOPS:
            doc["npc"] = NPC_SHOPS[key]
        doc["sells"] = []
        for entry in sells:
            one = {"item": full(entry[0]), "price": raised_price(entry[0], entry[1])}
            if len(entry) > 2:
                one["look"] = entry[2]       # 見た目の服（守りも強さもない。名前は shop.amemaru.look.<名前>）
                one["color"] = entry[3]
            elif full(entry[0]) not in USES:
                raise SystemExit("使い道（USES）のない品: " + full(entry[0]) + "（" + key + "）")
            doc["sells"].append(one)
        # 見た目の服は買い取らない（同じ革の帽子でも、ほかの物と見分けられないため）。塔の素材の買い取りは雑貨屋だけ
        buy_items = buys if buys is not None else [e[0] for e in sells if len(e) == 2 and full(e[0]) not in TOWER_MATERIALS]
        if key == "general":
            buy_items = list(buy_items) + extra
        seen = []
        for i in buy_items:
            if full(i) not in seen:
                seen.append(full(i))
        for i in seen:
            if prices.get(i, 0) * BUY_RATIO >= lowest.get(i, 10 ** 9):
                raise SystemExit("買い取り値が売値以上になる: " + i)
        doc["buys"] = [{"item": i, "ratio": BUY_RATIO} for i in seen]
        if key == "general":
            # 12月24日：祈願の★5も買い取る（値段はノットで書く。相場の表にはない品）
            doc["buys"] += gacha_unique_buys()
        with open(os.path.join(OUT, "shops", key + ".json"), "w", encoding="utf-8") as f:
            json.dump(doc, f, ensure_ascii=False, indent=2)
            f.write("\n")
    os.makedirs(os.path.join(OUT, "market_prices"), exist_ok=True)
    table = {
        "_comment": "相場の基準価格（ノット。Phase 0-A 20章の考え方【提案】。数は tools/datagen/build_shops.py で計算した【補完】）。"
                    "フリーマーケットの値段の幅（基準価格の50〜200%）と、店の買い取り値に使う。表にない物は、"
                    "rarity_base ×（1＋level_step×装備レベル）。アクセサリーは、さらに品質の倍率（★1〜5）をかける。"
                    "untradeable はフリーマーケットに出せない品（クエストの品）",
        "prices": dict(sorted(prices.items())),
        "rarity_base": RARITY_BASE,
        "accessory_quality": [0.6, 0.8, 1.0, 1.6, 3.0],
        "level_step": LEVEL_STEP,
        # クエストの品（Phase 0-A 20章：取引できない）。光のかけらは1階の石柱の核に使う
        "untradeable": UNTRADEABLE,
    }
    with open(os.path.join(OUT, "market_prices", "default.json"), "w", encoding="utf-8") as f:
        json.dump(table, f, ensure_ascii=False, indent=2)
        f.write("\n")
    # 言語ファイル：使い道と、見た目の服の名前（日本語と英語の表は同じ中身）
    for path in LANG:
        with open(path, encoding="utf-8") as f:
            lang = json.load(f)
        for item, text in USES.items():
            ns, name = item.split(":")
            lang["itemuse.%s.%s" % (ns, name)] = text
        lang["itemuse.amemaru.look"] = LOOK_USE
        for look, name in LOOKS.items():
            lang["shop.amemaru.look." + look] = name
        lang["shop.amemaru.look_lore"] = "見た目の品（守りも強さもない）"
        with open(path, "w", encoding="utf-8") as f:
            f.write(json.dumps(lang, ensure_ascii=False, indent=2) + "\n")
    for k in ("amemaru:moss_iron", "amemaru:crystal_shard", "amemaru:ancient_stone_sword", "amemaru:grassland_horn",
              "amemaru:healing_potion_small"):
        print(k, prices[k])
    print("店", len(SHOPS), "・基準価格", len(prices), "・雑貨屋が新しく買い取る敵の素材", len(extra))


if __name__ == "__main__":
    main()
