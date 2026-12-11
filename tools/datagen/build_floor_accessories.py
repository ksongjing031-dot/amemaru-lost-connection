"""階ごとのアクセサリーと、その材料の素材を書き出す（11月24日のご指示「階層ごとにアクセサリーも追加しましょう」）。

  python3 -I tools/datagen/build_floor_accessories.py

決め方【補完】：
  - 1階の品（苔鉄の闘環・智環・草原の首飾り・石くれの腕輪・道標のお守り。Phase 0-A 21章の第1章の一覧）のあとに、
    2〜5階でも、その階の素材で作る5つ（闘環・智環・首飾り・腕輪・お守り）を装飾師が作れるようにする。
    メインステータスの上限は、章の1つ目の階を1倍として、1階ごとに +5%（AccessoryDef#mainFactor）。サブの幅・厳選・強化は章のまま
  - 2〜5階の名のある魔物（中ボス）が、その階の「レアのお守り」（固有の特殊効果つき。光らないお守りで、体には出さない）を落とす
  - 2階には素材が無かったので、4種類の敵から1つずつ素材を足す（古樹の樹皮・光茸のかさ・迷い灯の芯・葉影の尾）
  - 4階・5階の素材もここで決める（敵のドロップは、4階・5階の敵を作るときに入れる）

書き出すもの：
  data/amemaru/amemaru/accessories/<ID>.json・data/amemaru/recipes/workshop/<ID>.json・
  src/main/resources/amemaru/item_types.json（アクセサリーと素材の一覧に足す）・言語ファイル（日本語と同じものを en_us にも）・
  models/item/<ID>.json（持ち物の絵は tools/artgen/make_floor_accessory_art.py）
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = os.path.join(ROOT, "src", "main", "resources")
DATA = os.path.join(RES, "data", "amemaru")
ASSETS = os.path.join(RES, "assets", "amemaru")

# ---------------------------------------------------------------- 素材
# (ID, 名前, レアリティ, 階, 説明)
MATERIALS = [
    ("old_bark", "古樹の樹皮", "common", 2,
     "樹皮兵の体からはがれた、古い樹の皮。古代の管の錆が染みて、ところどころ赤い。2階のアクセサリーの材料になる。"),
    ("glowcap", "光茸のかさ", "common", 2,
     "ポコダケの頭の、霧の中で淡く光るかさ。乾かしても、しばらく光が消えない。2階のアクセサリーの材料になる。"),
    ("wisp_wick", "迷い灯の芯", "uncommon", 2,
     "迷い灯の奥で燃えていた、細い光の芯。持つと、少しだけ道が分かる気がする。2階のアクセサリーの材料になる。"),
    ("shade_tail", "葉影の尾", "uncommon", 2,
     "葉影ギツネのふさふさした尾の毛。光を吸う、黒みがかった緑。2階のアクセサリーの材料になる。"),
    ("statue_shard", "石像のかけら", "common", 4,
     "動き出した石像から欠け落ちた、白い石のかけら。表面に、古代の祈りの文字が薄く残る。4階の装備とアクセサリーの材料になる。"),
    ("song_crystal", "歌声の結晶", "common", 4,
     "祈り手の残響が消えたあとに残る、小さな結晶。耳を近づけると、かすかに歌が聞こえる。4階のアクセサリーの材料になる。"),
    ("beetle_shell", "甲虫の結晶殻", "uncommon", 4,
     "結晶甲虫の背中の殻。刃は通さないが、魔力には弱い。4階のアクセサリーの材料になる。"),
    ("sacred_mane", "聖獣のたてがみ", "uncommon", 4,
     "神殿の守護獣の、金色のたてがみ。ところどころ、白く色が抜けている。4階のアクセサリーの材料になる。"),
    ("prayer_stone", "祈り石", "rare", 4,
     "神殿の祭壇に長く置かれていた、乳白色の石。手のひらにのせると、温かい。4階の名のある魔物とボスが持つ。"),
    ("watcher_lens", "監視眼のレンズ", "common", 5,
     "監視眼ウォッチャーの目の奥にあった、薄い水晶のレンズ。のぞくと、遠くの物が少し近く見える。5階のアクセサリーの材料になる。"),
    ("sentinel_plate", "防衛兵の装甲片", "common", 5,
     "防衛兵センチネルの盾と体をおおっていた、真鍮の板。古代の継ぎ目の模様がある。5階の装備とアクセサリーの材料になる。"),
    ("drone_spring", "修復ドローンのぜんまい", "uncommon", 5,
     "修復ドローンの中で回っていた、細いぜんまい。まだ少しだけ、ほどけようとする力が残っている。5階のアクセサリーの材料になる。"),
    ("jade_core_shard", "翠の核片", "rare", 5,
     "古代の防衛兵器の胸にはまる、翠の結晶のかけら。中で、細い光の糸が結び目を作っている。5階の名のある魔物とボスが持つ。"),
]

# ---------------------------------------------------------------- アクセサリー
# 効き目の説明（言語ファイルの .effect。数値は effects と同じにする）


def effect_text(effect):
    kind = effect["type"]
    if kind == "extra_damage":
        return "攻撃が当たると%d%%の確率で、与えたダメージの%d%%を追加で与える" % (effect["chance"], effect["percent"])
    if kind == "damage_reduction":
        return "敵から受けるダメージ −%s%%" % fmt(effect["percent"])
    if kind == "heal_on_hit":
        return "攻撃が当たると%d%%の確率で、与えたダメージの%d%%だけHPが回復する" % (effect["chance"], effect["percent"])
    if kind == "execute":
        return "HPが%d%%以下の敵に与えるダメージ +%d%%" % (effect["threshold"], effect["percent"])
    if kind == "move_speed":
        return "移動の速さ +%s%%" % fmt(effect["percent"])
    if kind == "regen":
        return "5秒ごとに、最大HPの%s%%だけHPが回復する" % fmt(effect["percent"])
    if kind == "cold_resist":
        return "寒さ（凍え・凍結）と、遅くなる効果の時間 −%s%%" % fmt(effect["percent"])
    if kind == "lost_resist":
        return "ロスト耐性 +%s%%（ロスト状態の時間が短くなる）" % fmt(effect["percent"])
    if kind == "ally_power":
        return "%sブロック以内の味方1人ごとに、与えるダメージ +%s%%（5人まで）" % (fmt(effect["threshold"]), fmt(effect["percent"]))
    if kind == "heat_resist":
        return "熱がたまりにくい（熱のたまり方 −%s%%。冷えるのは変わらない）" % fmt(effect["percent"])
    if kind == "forge_rhythm":
        return "双つの炉の拍の幅 +%s%%（拍に合わせやすい）" % fmt(effect["percent"])
    if kind == "key_carry":
        return "大記録庫で認証鍵を運ぶときの足の重さ −%s%%" % fmt(effect["percent"])
    if kind == "seal_hold":
        return "14階の封印盤の構えが続く時間 +%s%%" % fmt(effect["percent"])
    if kind == "bond_keep":
        return "断絶の執行者の全断絶のあと、結び直してできた絆が続く時間 +%s%%" % fmt(effect["percent"])
    if kind == "pact_window":
        return "対の契り（墜ちた片方が蘇るまで）の時間 +%s%%" % fmt(effect["percent"])
    if kind == "all_stats":
        return "全ステータス +%s%%（HP・MP・攻撃・魔力・防御・素早さ・会心）" % fmt(effect["percent"])
    raise ValueError(kind)


def fmt(value):
    return ("%d" % value) if abs(value - round(value)) < 1e-9 else ("%.1f" % value)


def ing(*pairs):
    return [{"item": "amemaru:" + name, "count": count} for name, count in pairs]


# (ID, 名前, 枠, メイン（None は枠のとおり）, 階, レアリティ, 体に出すか, レシピ（None は作れない）, 熟練度, 熟練の経験, 効き目, 説明)
ACCESSORIES = [
    # 2階「忘れられた森」：古樹の樹皮と光茸の、森の灯のひと揃い
    ("bark_battle_ring", "樹皮の闘環", "ring", ["attack"], 2, "uncommon", False,
     ing(("old_bark", 3), ("moss_iron", 2), ("glowcap", 1)), 2, 12, [],
     "古樹の樹皮を苔鉄の芯に巻きつけた指輪。光茸の粉で、継ぎ目が淡く光る。"),
    ("bark_wisdom_ring", "樹皮の智環", "ring", ["magic"], 2, "uncommon", False,
     ing(("old_bark", 3), ("moss_iron", 2), ("wisp_wick", 1)), 2, 12, [],
     "樹皮の指輪の内側に、迷い灯の芯を一筋だけ通したもの。魔力の流れを、迷わず指先へ導く。"),
    ("glowcap_necklace", "光茸の首飾り", "necklace", None, 2, "uncommon", True,
     ing(("glowcap", 3), ("shade_tail", 1), ("crystal_shard", 1)), 2, 12, [],
     "葉影の尾の毛を撚った紐に、光茸のかさを3つ下げた首飾り。霧の中でも、仲間に自分の場所を知らせる。"),
    ("rootknot_bracelet", "根結びの腕輪", "bracelet", None, 2, "uncommon", True,
     ing(("old_bark", 4), ("ancient_stone", 2), ("moss_iron", 1)), 2, 12, [],
     "古代の管に巻きついていた根の形を写して、樹皮と石で編んだ腕輪。ほどけにくい結び目が、腕を守る。"),
    ("wisp_charm", "迷い灯のお守り", "charm", None, 2, "uncommon", True,
     ing(("wisp_wick", 2), ("shade_tail", 1), ("echo_fragment", 1)), 2, 12, [],
     "小さな灯籠に迷い灯の芯を入れ、腰に下げるお守り。もう道に迷わないように、という願いを込めて作る。"),
    ("shade_tail_charm", "葉隠れの尾飾り", "charm", None, 2, "rare", False, None, 0, 0,
     [{"type": "extra_damage", "chance": 10, "percent": 25}],
     "葉隠れの長の尾の先の、ひときわ濃い毛を束ねた飾り。死角からの一撃が、ときどき深く入る。2階の名のある魔物が落とす。"),
    # 3階「古代の水路」：水路の青銅と流水の結晶のひと揃い
    ("bronze_battle_ring", "水路銅の闘環", "ring", ["attack"], 3, "uncommon", False,
     ing(("waterway_bronze", 3), ("gnawed_cog", 2), ("catfish_whisker", 1)), 2, 14, [],
     "水路の青銅を打ち延ばした指輪。歯車の歯の形の刻みが、握りを確かにする。"),
    ("bronze_wisdom_ring", "水路銅の智環", "ring", ["magic"], 3, "uncommon", False,
     ing(("waterway_bronze", 3), ("murky_gel", 2), ("catfish_whisker", 1)), 2, 14, [],
     "澱みのゼリーで磨いた、緑青の青い指輪。指にはめると、魔力の水がゆっくり巡る。"),
    ("clearwater_necklace", "澄み水の首飾り", "necklace", None, 3, "uncommon", True,
     ing(("flow_crystal", 1), ("murky_gel", 3), ("catfish_whisker", 1)), 3, 16, [],
     "ナマズのひげを撚った紐に、流水の結晶の雫を下げた首飾り。結晶の中の水は、決して濁らない。"),
    ("cogwheel_bracelet", "歯車の腕輪", "bracelet", None, 3, "uncommon", True,
     ing(("gnawed_cog", 4), ("waterway_bronze", 2)), 2, 14, [],
     "かじられた歯車を4つ噛み合わせた、ごつい腕輪。歯がそろうと、ぴたりと止まる。"),
    ("whisker_charm", "ナマズひげのお守り", "charm", None, 3, "uncommon", True,
     ing(("catfish_whisker", 2), ("murky_gel", 2), ("echo_fragment", 1)), 3, 16, [],
     "青銅の小さな水門の札に、ナマズのひげを結んだお守り。水の流れを読む、水路の番人の守り。"),
    ("water_mirror_charm", "水鏡のお守り", "charm", None, 3, "rare", False, None, 0, 0,
     [{"type": "damage_reduction", "percent": 3}],
     "水門の底で見つかる、鏡のように澄んだ水の膜を閉じこめた札。受けた一撃の、ほんの少しを水が受け流す。3階の名のある魔物が落とす。"),
    # 4階「崩壊した神殿」：祈り石と鈴の音のひと揃い
    ("prayer_battle_ring", "祈り石の闘環", "ring", ["attack"], 4, "uncommon", False,
     ing(("statue_shard", 3), ("beetle_shell", 2), ("prayer_stone", 1)), 3, 18, [],
     "祈り石を石像のかけらの台に埋めた指輪。拳を握ると、石が少し温かくなる。"),
    ("prayer_wisdom_ring", "祈り石の智環", "ring", ["magic"], 4, "uncommon", False,
     ing(("statue_shard", 3), ("song_crystal", 2), ("prayer_stone", 1)), 3, 18, [],
     "祈り石のまわりに、歌声の結晶を細かくはめた指輪。耳をすますと、祈りの歌が聞こえる。"),
    ("chime_necklace", "鈴音の首飾り", "necklace", None, 4, "uncommon", True,
     ing(("song_crystal", 3), ("sacred_mane", 1), ("crystal_shard", 1)), 3, 18, [],
     "聖獣のたてがみの紐に、歌声の結晶で作った小さな鈴を下げた首飾り。歩くたびに、澄んだ音がする。"),
    ("mural_bracelet", "壁画の腕輪", "bracelet", None, 4, "uncommon", True,
     ing(("statue_shard", 4), ("beetle_shell", 2)), 3, 18, [],
     "手をつなぐ古代の人の壁画を、石像のかけらに彫って輪にした腕輪。輪の上で、人の列がどこまでも続く。"),
    ("mane_charm", "聖獣の毛のお守り", "charm", None, 4, "uncommon", True,
     ing(("sacred_mane", 2), ("song_crystal", 1), ("echo_fragment", 1)), 3, 18, [],
     "聖獣のたてがみを、白い石の輪に巻いて下げるお守り。神殿を守った獣の、最後の勇気をもらう。"),
    ("broken_seal_charm", "欠けた聖印", "charm", None, 4, "rare", False, None, 0, 0,
     [{"type": "heal_on_hit", "chance": 12, "percent": 5}],
     "神殿の祈り手が首にかけていた、欠けた石の聖印。打つたびに、祈りの残り香が傷をふさぐ。4階の名のある魔物が落とす。"),
    # 5階「古代守護者の祭壇」：真鍮と翠のひと揃い
    ("brass_battle_ring", "真鍮の闘環", "ring", ["attack"], 5, "uncommon", False,
     ing(("sentinel_plate", 3), ("drone_spring", 2), ("jade_core_shard", 1)), 3, 20, [],
     "防衛兵の装甲を打ち直した真鍮の指輪。翠の核片の粒が、継ぎ目に光る。"),
    ("brass_wisdom_ring", "真鍮の智環", "ring", ["magic"], 5, "uncommon", False,
     ing(("sentinel_plate", 3), ("watcher_lens", 2), ("jade_core_shard", 1)), 3, 20, [],
     "監視眼のレンズを、真鍮の輪に小さくはめた指輪。のぞくと、魔力の結び目が見える。"),
    ("jade_necklace", "翠核の首飾り", "necklace", None, 5, "uncommon", True,
     ing(("jade_core_shard", 1), ("watcher_lens", 2), ("drone_spring", 2)), 3, 20, [],
     "翠の核片を真鍮の枠で包み、細い鎖で下げた首飾り。守護者の胸の結晶と、同じ色で光る。"),
    ("sentinel_bracelet", "防衛兵の腕輪", "bracelet", None, 5, "uncommon", True,
     ing(("sentinel_plate", 4), ("drone_spring", 2)), 3, 20, [],
     "防衛兵の盾の縁を、手首に合わせて曲げた腕輪。古代の兵の、ゆるがない守り。"),
    ("lens_charm", "監視眼のお守り", "charm", None, 5, "uncommon", True,
     ing(("watcher_lens", 2), ("drone_spring", 1), ("echo_fragment", 2)), 3, 20, [],
     "レンズをはめた真鍮の目玉のお守り。もう見つからないように、ではなく、仲間を見失わないように。"),
    ("altar_knot_charm", "結び台の欠片", "charm", None, 5, "rare", False, None, 0, 0,
     [{"type": "execute", "threshold": 30, "percent": 10}],
     "祭壇の結び台から欠け落ちた、真鍮と翠の小さなかけら。弱った敵への最後の一撃に、力を添える。5階の名のある魔物が落とす。"),
    # 6階「凍結した村」（第2章のはじめ。Phase 0-A 21章の第2章の一覧から：霜銀の闘環・智環・氷晶の首飾り・雪灯のお守り。
    # 腕輪は、6階の素材の「凍て毛皮の腕輪」にした【補完】。一覧の「凍て鶴の腕輪」は、凍て鶴の出る8階で作る）。素材は
    # tools/datagen/build_floor6_data.py（霜銀・氷晶・凍て毛皮・霜狼の牙・凍て鳥の羽根）
    # 第2章からのアクセサリーは、防具職人が織る「台座布」を1つ使う（0-A 19章の三すくみ【提案】。
    # 部品は tools/datagen/build_gear_frost_silver.py）
    ("frost_silver_battle_ring", "霜銀の闘環", "ring", ["attack"], 6, "uncommon", False,
     ing(("frost_silver", 3), ("frost_fang", 2), ("ice_crystal", 1), ("pedestal_cloth", 1)), 4, 22, [],
     "霜銀を打ち延ばした白い指輪。霜狼の牙を削った飾りが、拳の上で冷たく光る。"),
    ("frost_silver_wisdom_ring", "霜銀の智環", "ring", ["magic"], 6, "uncommon", False,
     ing(("frost_silver", 3), ("ice_feather", 2), ("ice_crystal", 1), ("pedestal_cloth", 1)), 4, 22, [],
     "霜銀の輪に、溶けない氷晶を一粒はめた指輪。のぞくと、凍った誰かの声が聞こえる気がする。"),
    ("ice_crystal_necklace", "氷晶の首飾り", "necklace", None, 6, "uncommon", True,
     ing(("ice_crystal", 3), ("frozen_fur", 1), ("frost_silver", 1), ("pedestal_cloth", 1)), 4, 22, [],
     "凍て毛皮の紐に、霜銀の留め金で氷晶の柱を下げた首飾り。どんな火のそばでも、決して溶けない。"),
    ("frozen_fur_bracelet", "凍て毛皮の腕輪", "bracelet", None, 6, "uncommon", True,
     ing(("frozen_fur", 4), ("frost_silver", 2), ("pedestal_cloth", 1)), 4, 22, [],
     "霜の獣の毛皮を手首に巻き、霜銀の留め具でとめた腕輪。雪の村の猟師たちが、冬の初めに作った。"),
    ("snowlight_charm", "雪灯のお守り", "charm", None, 6, "uncommon", True,
     ing(("ice_crystal", 2), ("ice_feather", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 4, 22, [],
     "小さな霜銀の灯籠に、淡く光る氷晶を入れたお守り。凍った村の家々は、冬の夜にこの灯を戸口に下げた。"),
    ("white_fang_charm", "群れ長の白牙", "charm", None, 6, "rare", False, None, 0, 0,
     [{"type": "extra_damage", "chance": 12, "percent": 20}],
     "霜狼の群れ長の、白い牙を革紐で結んだ飾り。群れを率いた狼の、迷いのない一撃が宿る。6階の名のある魔物が落とす。"),
    ("bear_frost_charm", "霜熊の氷の棘", "charm", None, 6, "rare", False, None, 0, 0,
     [{"type": "cold_resist", "percent": 25}],
     "霜の欠け熊の主の背に生えていた、溶けない氷の棘。持つ者の体から、寒さを遠ざける。6階の名のある魔物が落とす。"),
    # 7階「氷の森林」（11月25日）：鏡氷と氷角のひと揃い。素材は tools/datagen/build_floor7_data.py（鏡氷・氷角・つらら蝙蝠の翼・
    # 吹雪の芯・プリズムの欠片）。第2章の品なので、防具職人の「台座布」を1つ使う。レアのお守りは、白角（名のある氷角鹿）と
    # 吹雪の大精が落とす。「吹雪の灯」のロスト耐性は、7階から出るロスト状態に（Phase 0-A 11章「ロスト耐性で短くなる」）【補完】
    ("mirror_ice_battle_ring", "鏡氷の闘環", "ring", ["attack"], 7, "uncommon", False,
     ing(("mirror_ice", 3), ("ice_antler", 2), ("prism_shard", 1), ("pedestal_cloth", 1)), 4, 24, [],
     "鏡氷を霜銀の芯に巻いた指輪。拳を握ると、映りこんだ自分の拳が、ほんの少し遅れて握られる。"),
    ("mirror_ice_wisdom_ring", "鏡氷の智環", "ring", ["magic"], 7, "uncommon", False,
     ing(("mirror_ice", 3), ("blizzard_core", 2), ("prism_shard", 1), ("pedestal_cloth", 1)), 4, 24, [],
     "鏡氷の輪に、プリズムの欠片を一粒はめた指輪。魔力を通すと、指先に小さな虹がかかる。"),
    ("ice_antler_necklace", "氷角の首飾り", "necklace", None, 7, "uncommon", True,
     ing(("ice_antler", 3), ("frozen_fur", 1), ("mirror_ice", 1), ("pedestal_cloth", 1)), 4, 24, [],
     "凍て毛皮の紐に、枝分かれした氷角のかけらを下げた首飾り。歩くたびに、角の先が鈴のように鳴る。"),
    ("icicle_bracelet", "つららの腕輪", "bracelet", None, 7, "uncommon", True,
     ing(("icicle_wing", 3), ("frost_silver", 2), ("pedestal_cloth", 1)), 4, 24, [],
     "つらら蝙蝠の翼の骨を、霜銀の留め具でとめた腕輪。外側に、溶けないつららが三本下がる。"),
    ("passphrase_charm", "合言葉の札", "charm", None, 7, "uncommon", True,
     ing(("mirror_ice", 2), ("blizzard_core", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 4, 24, [],
     "鏡氷の小さな札に、仲間と決めた合言葉を刻んで腰に下げるお守り。名前を呼べなくなっても、同じ言葉を言えるように。"),
    ("white_horn_charm", "白角の欠片", "charm", None, 7, "rare", False, None, 0, 0,
     [{"type": "move_speed", "percent": 6}],
     "氷角鹿の主「白角」の角の先を、革紐で結んだ飾り。鏡の森を音もなく駆けた鹿の、軽い足どりが宿る。7階の名のある魔物が落とす。"),
    ("blizzard_lamp_charm", "吹雪の灯", "charm", None, 7, "rare", False, None, 0, 0,
     [{"type": "lost_resist", "percent": 20}],
     "吹雪の大精の衣のすそに灯っていた、オーロラ色の小さな灯。吹雪の中でも、仲間の名前を見失わない。7階の名のある魔物が落とす。"),
    # 8階「沈黙の湖」（11月25日）：静氷と湖の生きもののひと揃い。腕輪は Phase 0-A 21章の第2章の一覧の「凍て鶴の腕輪」（確定）。
    # ほかの名前と中身は【補完】。素材は tools/datagen/build_floor8_data.py（静氷・大魚の鱗・声石・凍て鶴の冠羽・霧の糸・湖の真珠）。
    # レアのお守りは、霜冠（名のある凍て鶴。「鶴は千年」で、HPが少しずつ戻る）と千声喰い（仲間の声を集めて力に変える）が落とす
    ("silent_ice_battle_ring", "静氷の闘環", "ring", ["attack"], 8, "uncommon", False,
     ing(("silent_ice", 3), ("fish_scale", 2), ("lake_pearl", 1), ("pedestal_cloth", 1)), 4, 26, [],
     "音を吸う静氷を、霜銀の芯に巻いた指輪。拳を握っても、音ひとつ立たない。"),
    ("silent_ice_wisdom_ring", "静氷の智環", "ring", ["magic"], 8, "uncommon", False,
     ing(("silent_ice", 3), ("voice_stone", 2), ("lake_pearl", 1), ("pedestal_cloth", 1)), 4, 26, [],
     "静氷の輪に、青く光る声石を一粒はめた指輪。魔力を通すと、遠い誰かの声が、かすかに指先へ響く。"),
    ("fish_scale_necklace", "大魚の鱗の首飾り", "necklace", None, 8, "uncommon", True,
     ing(("fish_scale", 3), ("mist_thread", 1), ("silent_ice", 1), ("pedestal_cloth", 1)), 4, 26, [],
     "霧の糸に、無音の大魚の白い鱗を重ねて下げた首飾り。光にかざすと、湖の底の色に変わる。"),
    ("frost_crane_bracelet", "凍て鶴の腕輪", "bracelet", None, 8, "uncommon", True,
     ing(("crane_plume", 3), ("frost_silver", 2), ("pedestal_cloth", 1)), 4, 26, [],
     "凍て鶴の冠羽を、霜銀の輪に編みこんだ腕輪。冬の朝の光の色をしている。"),
    ("bell_charm", "鐘の音のお守り", "charm", None, 8, "uncommon", True,
     ing(("silent_ice", 2), ("voice_stone", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 4, 26, [],
     "静氷を小さな鐘の形に削ったお守り。振っても鳴らないが、仲間を呼びたいときだけ、胸の中で鳴る気がする。"),
    ("frost_crown_plume", "霜冠の冠羽", "charm", None, 8, "rare", False, None, 0, 0,
     [{"type": "regen", "percent": 1.5}],
     "凍て鶴の長「霜冠」の、七色に光る霜の冠羽。鶴は千年――持つ者の傷を、ゆっくりと癒やす。8階の名のある魔物が落とす。"),
    ("thousand_voice_stone", "千の声の喉石", "charm", None, 8, "rare", False, None, 0, 0,
     [{"type": "ally_power", "threshold": 8, "percent": 3}],
     "千声喰いののどの奥にあった、青い石。そばにいる仲間の声を集めて、力に変える。8階の名のある魔物が落とす。"),
    # 9階「氷結した王城」（11月28日）：近衛の氷と王家のひと揃い。名前と中身は【補完】。素材は tools/datagen/build_floor9_data.py
    # （王城の霜氷・近衛の氷・氷の蹄鉄・ほどけた頁・猟犬の青い首輪・前掛けのレース・王家の封蝋）。
    # レアのお守りは、霜蹄の旗手（号令を受けたように足が前へ出る）と綴じ手（忘れたくない名前の頁を、抜け落ちないように綴じる）が落とす
    ("guard_ice_battle_ring", "近衛氷の闘環", "ring", ["attack"], 9, "uncommon", False,
     ing(("guard_ice", 3), ("ice_horseshoe", 2), ("royal_seal", 1), ("pedestal_cloth", 1)), 4, 28, [],
     "近衛兵の鎧から剥がれた青い氷を、霜銀の芯に巻いた指輪。握ると、盾を構えたときのように背筋がのびる。"),
    ("guard_ice_wisdom_ring", "近衛氷の智環", "ring", ["magic"], 9, "uncommon", False,
     ing(("guard_ice", 3), ("torn_page", 2), ("royal_seal", 1), ("pedestal_cloth", 1)), 4, 28, [],
     "近衛の氷の輪に、ほどけた頁の切れ端を細く巻いた指輪。頁の文字は読めないが、魔力を通すと青白く浮かぶ。"),
    ("portrait_necklace", "肖像の首飾り", "necklace", None, 9, "uncommon", True,
     ing(("lace_scrap", 3), ("castle_ice", 1), ("royal_seal", 1), ("pedestal_cloth", 1)), 4, 28, [],
     "侍女の前掛けのレースに、小さな楕円の額を下げた首飾り。額の中は白いまま。持ち主が誰かを思い浮かべると、うっすら色がつく。"),
    ("horseshoe_bracelet", "氷の蹄鉄の腕輪", "bracelet", None, 9, "uncommon", True,
     ing(("ice_horseshoe", 3), ("frost_silver", 2), ("pedestal_cloth", 1)), 4, 28, [],
     "氷の騎兵の馬が落とした蹄鉄を、霜銀の輪に打ち直した腕輪。歩くと、遠い石畳の蹄の音がする気がする。"),
    ("name_charm", "名札のお守り", "charm", None, 9, "uncommon", True,
     ing(("guard_ice", 2), ("hound_collar", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 4, 28, [],
     "王城の名札をまねた、小さな銀の札のお守り。自分の名前を刻んでおけば、忘れても札が覚えていてくれる。"),
    ("bearer_tassel", "旗手の房飾り", "charm", None, 9, "rare", False, None, 0, 0,
     [{"type": "move_speed", "percent": 6}],
     "霜蹄の旗手の、凍った青い旗の房飾り。持つと、号令を受けたように足が前へ出る。9階の名のある魔物が落とす。"),
    ("binder_bookmark", "綴じ糸の栞", "charm", None, 9, "rare", False, None, 0, 0,
     [{"type": "lost_resist", "percent": 25}],
     "綴じ手が頁を綴じていた、銀の糸の栞。挟んだ頁は決して抜け落ちない――忘れたくない名前も。9階の名のある魔物が落とす。"),
    # 10階「忘却の玉座」（11月30日）：オーロラの霜氷と記憶のひと揃い。名前と中身は【補完】。素材は tools/datagen/build_floor10_data.py
    # （オーロラの霜氷・侍従の銀紐・氷華の花びら・記憶の欠片・冠のかけら）。第2章の品なので、防具職人の「台座布」を1つ使う。
    # レアのお守りは、侍従長（凍てつく抱擁。そばの温もりの灯で溶かす）と大食らい（強化を食べる）が落とす
    ("aurora_ice_battle_ring", "オーロラ氷の闘環", "ring", ["attack"], 10, "uncommon", False,
     ing(("aurora_ice", 3), ("attendant_cord", 2), ("crown_shard", 1), ("pedestal_cloth", 1)), 4, 30, [],
     "玉座の間の床から削ったオーロラの霜氷を、霜銀の芯に巻いた指輪。拳を握ると、氷の中の光の帯が、拳の向きへ流れる。"),
    ("aurora_ice_wisdom_ring", "オーロラ氷の智環", "ring", ["magic"], 10, "uncommon", False,
     ing(("aurora_ice", 3), ("memory_shard", 2), ("crown_shard", 1), ("pedestal_cloth", 1)), 4, 30, [],
     "オーロラの霜氷の輪に、記憶の欠片を一粒はめた指輪。魔力を通すと、欠片の中の知らない誰かが、ひと言だけささやく。"),
    ("memory_vial_necklace", "記憶の小瓶の首飾り", "necklace", None, 10, "uncommon", True,
     ing(("memory_shard", 3), ("attendant_cord", 1), ("aurora_ice", 1), ("pedestal_cloth", 1)), 4, 30, [],
     "侍従の銀紐に、氷の小瓶を下げた首飾り。瓶の中には記憶の欠片がひとつ。振ると、白い光が雪のように舞う。"
     "忘れたくない日を、ひとつだけしまっておける。"),
    ("frost_bloom_bracelet", "氷華の腕輪", "bracelet", None, 10, "uncommon", True,
     ing(("bud_petal", 3), ("frost_silver", 2), ("pedestal_cloth", 1)), 4, 30, [],
     "霜銀の細い輪に、弾ける前に摘みとった氷華を一輪とめた腕輪。花びらは手首の脈に合わせて、小さく開いたり閉じたりする。"),
    ("white_doll_charm", "白布の人形", "charm", None, 10, "uncommon", True,
     ing(("attendant_cord", 2), ("memory_shard", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 4, 30, [],
     "白い布の端切れを縫い合わせ、侍従の銀紐で腰に下げる、顔のない小さな人形。顔を描きこむのは持ち主の仕事――"
     "思い出せた日に、ひと筆ずつ描いていく。"),
    ("everlit_wick", "消えない燭芯", "charm", None, 10, "rare", False, None, 0, 0,
     [{"type": "cold_resist", "percent": 30}],
     "侍従長の三つ束ねの手燭の、まん中に残っていた燭芯。火はないのに、握ると手のひらが温かい。持つ者の体から、"
     "凍える冷たさを遠ざける。10階の名のある魔物が落とす。"),
    ("glutton_stone", "大食らいの胃石", "charm", None, 10, "rare", False, None, 0, 0,
     [{"type": "heal_on_hit", "chance": 15, "percent": 5}],
     "大食らいの腹の底に沈んでいた、白く丸い石。食べた記憶を、少しずつ力に変えてきた。打つたびに、ほんの少し傷がふさがる。"
     "10階の名のある魔物が落とす。"),
    # 11階「灼熱の坑道」（12月1日）：Phase 0-A 21章の第3章の一覧（確定）「灼鋼の闘環／智環・溶岩核の首飾り・回路の腕輪・
    # 炉火のお守り・歯車の留め具」。歯車の留め具は、第3章（11日目）から開く6つ目の枠「留め具」の、はじめての品。中身は【補完】。
    # 素材は tools/datagen/build_floor11_data.py（灼鋼の原石・掘削の刃先・溶岩の鱗・火の粉の翼膜・消えかけの坑夫の灯・爆ぜ石の
    # かけら・溶岩の核）。第2章からの品なので、防具職人の「台座布」を1つ使う。熟練度は第3章の上限（8）の手前の5。
    # レアのお守りは、錆鉄の掘削長（地鳴り）と炎呑みの大コウモリ（炎の息）が落とす
    ("scorch_steel_battle_ring", "灼鋼の闘環", "ring", ["attack"], 11, "uncommon", False,
     ing(("scorch_ore", 3), ("drill_tip", 2), ("magma_core", 1), ("pedestal_cloth", 1)), 5, 34, [],
     "灼鋼の原石を溶岩の熱で打ち延ばした、太い指輪。拳を握ると、輪の割れ目の赤い筋が、ひと呼吸だけ明るくなる。"),
    ("scorch_steel_wisdom_ring", "灼鋼の智環", "ring", ["magic"], 11, "uncommon", False,
     ing(("scorch_ore", 3), ("faded_lamp", 1), ("magma_core", 1), ("pedestal_cloth", 1)), 5, 34, [],
     "灼鋼の細い輪に、溶岩の核のかけらを一粒はめた指輪。魔力を通すと、核の奥で小さな炎が、文字のように揺れる。"),
    ("magma_core_necklace", "溶岩核の首飾り", "necklace", None, 11, "uncommon", True,
     ing(("magma_core", 1), ("scorch_ore", 2), ("lava_scale", 1), ("pedestal_cloth", 1)), 5, 34, [],
     "灼鋼の細い籠に溶岩の核を閉じこめ、煤色の紐で下げた首飾り。胸に当てると、坑道の底の熱が、鼓動のように伝わってくる。"),
    ("circuit_bracelet", "回路の腕輪", "bracelet", None, 11, "uncommon", True,
     ing(("scorch_ore", 2), ("drill_tip", 2), ("blast_stone", 1), ("pedestal_cloth", 1)), 5, 34, [],
     "掘削ゴーレムの胸の回路を写した、灼鋼の腕輪。青い線は、どこへもつながっていない。それでも、ときどき指先がしびれる。"),
    ("furnace_fire_charm", "炉火のお守り", "charm", None, 11, "uncommon", True,
     ing(("faded_lamp", 1), ("ember_wing", 2), ("scorch_ore", 1), ("pedestal_cloth", 1)), 5, 34, [],
     "真鍮の小さな炉の形のお守り。中の火種は、坑夫の消えかけの灯から分けてもらった。腰で揺れるたびに、帰り道を照らす気がする。"),
    ("gear_clasp", "歯車の留め具", "clasp", None, 11, "uncommon", True,
     ing(("scorch_ore", 2), ("drill_tip", 2), ("echo_fragment", 1), ("pedestal_cloth", 1)), 5, 34, [],
     "掘削機の歯車を削り出した、真鍮の留め具。胸と肩の上で、マントや帯を留める。止まったはずの歯車が、ときどき一目盛りだけ進む。"),
    ("foreman_pawl", "錆鉄の歯止め", "charm", None, 11, "rare", False, None, 0, 0,
     [{"type": "damage_reduction", "percent": 4}],
     "錆鉄の掘削長の胸の歯車にかかっていた、錆びた歯止め。どんなに揺れても、逆には回らない。持つ者を、押し返す力から守る。"
     "11階の名のある魔物が落とす。"),
    ("flame_throat_charm", "炎呑みの喉袋", "charm", None, 11, "rare", False, None, 0, 0,
     [{"type": "heat_resist", "percent": 30}],
     "炎呑みの大コウモリが、溶岩の川の熱を呑みこんでいた喉の袋。中はいつもぬるい。持つ者の体に、熱がたまりにくくなる。"
     "11階の名のある魔物が落とす。"),
    # 12階「溶岩の工房」（12月1日）：Phase 0-A 21章の第3章の一覧は11階で使ったので、12階の品は【補完】。11階と同じ6つの枠
    # （闘環・智環・首飾り・腕輪・お守り・留め具）を、12階の工房の物（二人打ちの槌・冷却材・ふいご・鋳型）で作る。素材は
    # tools/datagen/build_floor12_data.py（鍛鉄の地金・槌の留め金・溶鉄のしずく・鋳型のかけら・火花の結晶・番犬の灼牙・冷却材の
    # ゲル・炉心のかけら）。防具職人の「台座布」を1つ使う。熟練度は11階と同じ5。レアのお守りは、鋳型の騎士長（騎士を鋳出す
    # 拍）と灼牙の番犬（足の速い番犬の群れ）が落とす。鋳鉄の拍子木は、12階の仕掛け「双つの炉」の拍の幅を広くする新しい効き目
    ("forged_iron_battle_ring", "鍛鉄の闘環", "ring", ["attack"], 12, "uncommon", False,
     ing(("forged_ingot", 3), ("hammer_pin", 2), ("forge_heart_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "鍛鉄の地金を叩き延ばした、槌目の残る太い指輪。拳を握ると、輪の内側で、打った回数を数えるような小さな音がする。"),
    ("forged_iron_wisdom_ring", "鍛鉄の智環", "ring", ["magic"], 12, "uncommon", False,
     ing(("forged_ingot", 3), ("coolant_gel", 1), ("forge_heart_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "細い鍛鉄の輪に、冷却材のしずくを閉じこめたガラス玉をはめた指輪。魔力を通すと、玉の中の青が、ゆっくり渦を巻く。"),
    ("twin_hammer_necklace", "双槌の首飾り", "necklace", None, 12, "uncommon", True,
     ing(("hammer_pin", 2), ("forged_ingot", 2), ("forge_heart_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "二本の小さな槌を、柄で交わらせて革紐で下げた首飾り。工房の職人が「二人打ち」の相棒と分け合った印だという。"),
    ("coolant_bracelet", "冷却の腕輪", "bracelet", None, 12, "uncommon", True,
     ing(("coolant_gel", 2), ("forged_ingot", 2), ("molten_drop", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "銅の帯に、冷却材の小瓶をはめこんだ腕輪。腕の熱を吸って、瓶の青がほんの少しだけ明るくなる。"),
    ("bellows_charm", "ふいごのお守り", "charm", None, 12, "uncommon", True,
     ing(("spark_ember", 2), ("forged_ingot", 1), ("hound_fang", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "手のひらほどの、銅の板と革のふいごのお守り。腰で揺れるたびに、小さく息を吐く。炉の火を絶やさないように、という願い。"),
    ("mold_clasp", "鋳型の留め具", "clasp", None, 12, "uncommon", True,
     ing(("mold_shard", 2), ("forged_ingot", 2), ("echo_fragment", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "鋳型のかけらに鉄を流して作った、鋳鉄の留め具。胸と肩の上で帯を留める。表の模様は、型の中で逆さに刻まれていたもの。"),
    ("cast_iron_clappers", "鋳鉄の拍子木", "charm", None, 12, "rare", False, None, 0, 0,
     [{"type": "forge_rhythm", "percent": 60}],
     "鋳型の騎士長の胸の中で、騎士を鋳出す拍を刻んでいた、二枚の鋳鉄の板。打ち合わせると、澄んだ音が拍を教えてくれる。"
     "双つの炉の拍に合わせやすくなる。12階の名のある魔物が落とす。"),
    ("searing_fang_collar", "灼牙の首輪", "charm", None, 12, "rare", False, None, 0, 0,
     [{"type": "move_speed", "percent": 6}],
     "灼牙の番犬の首にあった、「第一炉　番犬」と刻まれた真鍮の札の下がる鉄の首輪。外しても、まだほんのり熱い。"
     "持つ者の足を、群れの先頭を走る番犬のように速くする。"
     "12階の名のある魔物が落とす。"),
    # 13階「崩壊した研究都市」（12月1日）：11・12階と同じ6つの枠（闘環・智環・首飾り・腕輪・お守り・留め具）を、13階の研究都市の物
    # （警備機兵の白い装甲・観測レンズ・信号の結晶・研究院の書きつけ・残響のインク）で作る【補完】。素材は
    # tools/datagen/build_floor13_data.py（警備機兵の装甲片・研究院の書きつけ・つぎはぎの皮・残響のインク・観測レンズのかけら・
    # 信号の結晶・記録核のかけら）。防具職人の「台座布」を1つ使う。熟練度は11・12階と同じ5。レアのお守りは、警備統括機（胸の札）と
    # 融けあった失敗作（檻の札）が落とす。統括機の認証札は、13階のボス戦の仕掛け「認証鍵を運ぶ」の足の重さを軽くする新しい効き目
    ("porcelain_battle_ring", "白磁の闘環", "ring", ["attack"], 13, "uncommon", False,
     ing(("warden_plate", 3), ("signal_crystal", 2), ("archive_core_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "警備機兵の白い装甲を削って磨いた、磁器のように白い指輪。拳を握ると、内側に彫った細い溝が、ひとすじ青く見える。"),
    ("porcelain_wisdom_ring", "白磁の智環", "ring", ["magic"], 13, "uncommon", False,
     ing(("warden_plate", 2), ("ghost_ink", 2), ("archive_core_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "白い磁器の細い輪に、残響のインクで小さな式を書きこんだ指輪。魔力を通すと、式の文字が浮かんでは消える。"),
    ("lens_necklace", "観測レンズの首飾り", "necklace", None, 13, "uncommon", True,
     ing(("lens_shard", 2), ("warden_plate", 1), ("archive_core_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "観測レンズのかけらを白い磁器の輪にはめ、紺の紐で下げた首飾り。のぞくと、遠くの物が少しだけ近くに見える。"),
    ("signal_bracelet", "信号の腕輪", "bracelet", None, 13, "uncommon", True,
     ing(("signal_crystal", 2), ("warden_plate", 2), ("ghost_ink", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "白い磁器の帯に、信号の結晶をはめた腕輪。結晶の奥に、研究都市の看板と同じ青い点が、かすかに見える。"),
    ("index_card_charm", "索引札のお守り", "charm", None, 13, "uncommon", True,
     ing(("research_paper", 2), ("ghost_ink", 1), ("chimera_hide", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "研究院の書きつけを小さく切って束ね、紺の紐でくくったお守り。一枚ごとに、知らない誰かの名前と、その日の記録が書かれている。"),
    ("record_clasp", "記録の留め具", "clasp", None, 13, "uncommon", True,
     ing(("warden_plate", 2), ("research_paper", 2), ("echo_fragment", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "白い磁器の小さな板に、記録の書の背の形を浮き彫りにした留め具。胸と肩の上で紺の帯を留める。裏には、読めない番号が刻まれている。"),
    ("supervisor_pass", "統括機の認証札", "charm", None, 13, "rare", False, None, 0, 0,
     [{"type": "key_carry", "percent": 50}],
     "警備統括機の胸に下がっていた、「警備統括」と刻まれた白い磁器の札。持つ者を、大記録庫の仕掛けが統括機だと思いこむ。"
     "認証鍵を運ぶ足が軽くなる。13階の名のある魔物が落とす。"),
    ("cage_number_tag", "檻の番号札", "charm", None, 13, "rare", False, None, 0, 0,
     [{"type": "lost_resist", "percent": 25}],
     "飼育区画のいちばん奥の檻に下がっていた、いくつもの番号が重ねて書かれた札。持つ者の輪郭を、白く薄れさせない。"
     "13階の名のある魔物が落とす。"),
    # 14階「封印された実験区画」（12月1日）：11〜13階と同じ6つの枠（闘環・智環・首飾り・腕輪・お守り・留め具）を、14階の実験区画の物
    # （隔壁の鋼板と黄と黒の縞・同期の糸と同期回路の線・警報灯のレンズ・被験者の名札・封印盤）で作る【補完】。素材は
    # tools/datagen/build_floor14_data.py（被験者の名札・隔壁の鋼板・同期の糸・警報灯のレンズ・欠落の粉・同期回路の線・同期核のかけら）。
    # 防具職人の「台座布」を1つ使う。熟練度は11〜13階と同じ5。レアのお守りは、同期体の二重唱（胸の名札）と欠落の母塊（まん中の芯）が
    # 落とす。同じ日付の名札は、14階の封印盤（4つの封印・ボスの儀）の構えを長くする新しい効き目
    ("halo_battle_ring", "蒼環の闘環", "ring", ["attack"], 14, "uncommon", False,
     ing(("bulkhead_plate", 3), ("sync_coil", 2), ("chorus_core_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "隔壁の鋼を細く打ち延ばした指輪。内側に、黄と黒の縞を一筋だけ刻んである。拳を握ると、縞が指に食いこんで、気が引きしまる。"),
    ("halo_wisdom_ring", "蒼環の智環", "ring", ["magic"], 14, "uncommon", False,
     ing(("sync_thread", 2), ("sync_coil", 2), ("chorus_core_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "同期回路の線を細い輪にして、同期の糸を巻いた指輪。魔力を通すと、糸がかすかに蒼く脈を打つ。"),
    ("subject_tag_necklace", "名札の首飾り", "necklace", None, 14, "uncommon", True,
     ing(("subject_tag", 2), ("bulkhead_plate", 1), ("chorus_core_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "実験区画の寝台に残っていた、番号だけの名札を、細い鋼の鎖に通した首飾り。裏に小さく書かれた名前を、忘れないように身につける。"),
    ("sync_thread_bracelet", "同期の糸の腕輪", "bracelet", None, 14, "uncommon", True,
     ing(("sync_thread", 3), ("sync_coil", 1), ("lacuna_dust", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "同期の糸を三本より合わせて編んだ腕輪。手首に巻くと、遠くの誰かの鼓動が、かすかに伝わってくる気がする。"),
    ("alarm_lamp_charm", "警報灯のお守り", "charm", None, 14, "uncommon", True,
     ing(("alarm_lens", 2), ("bulkhead_plate", 1), ("sync_thread", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "警報ドローンの赤いレンズを、鋼の小さな枠にはめて腰に下げるお守り。危ないものが近づくと、赤い光が強くなる気がする。"),
    ("seal_dial_clasp", "封印盤の留め具", "clasp", None, 14, "uncommon", True,
     ing(("bulkhead_plate", 2), ("sync_coil", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "封印盤を小さく写した、丸い鋼の留め具。四つの蒼い印のまわりに、黄と黒の縞。胸と肩の上で、黒い帯を留める。"),
    ("same_date_tag", "同じ日付の名札", "charm", None, 14, "rare", False, None, 0, 0,
     [{"type": "seal_hold", "percent": 30}],
     "同期体の二重唱の二人の胸に下がっていた、同じ日付が刻まれた二枚の名札。持つ者が構えた封印盤は、もうひとりが支えている"
     "ように、構えが長く続く。14階の名のある魔物が落とす。"),
    ("lacuna_core_charm", "欠落の芯", "charm", None, 14, "rare", False, None, 0, 0,
     [{"type": "lost_resist", "percent": 30}],
     "欠落の母塊のまん中に沈んでいた、白く透けた小さな芯。握ると、手のひらの輪郭が、かえってくっきり見える。持つ者を、"
     "白い空白に呑ませない。14階の名のある魔物が落とす。"),
    # 15階「召喚装置の中枢」（12月1日）：11〜14階と同じ6つの枠（闘環・智環・首飾り・腕輪・お守り・留め具）を、15階の中枢の物
    # （回路石の黒い岩・観測レンズ・無垢の多面体・断たれた糸と結び目・異界観測環・七つの星）で作る【補完】。素材は
    # tools/datagen/build_floor15_data.py（断たれた糸・無垢の多面体・観測レンズ・回路石・執行者の鋏のかけら）。防具職人の
    # 「台座布」を1つ使う。熟練度は11〜14階と同じ5。レアのお守りは、白鋏の処刑人形（鋏の要の糸留め）と主観測機（曇りのない瞳）が
    # 落とす。白鋏の糸留めは、15階のボスの全断絶のあとの絆を長く続かせる新しい効き目
    ("stargazer_battle_ring", "星見の闘環", "ring", ["attack"], 15, "uncommon", False,
     ing(("circuit_stone", 2), ("sentry_prism", 2), ("executor_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "回路石を削り出した黒い指輪に、無垢の多面体の白い小さな面をひとつはめたもの。拳を握ると、回路の線がかすかに熱をもつ。"),
    ("stargazer_wisdom_ring", "星見の智環", "ring", ["magic"], 15, "uncommon", False,
     ing(("observer_lens", 2), ("circuit_stone", 2), ("executor_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "観測レンズの小さなかけらを、細い回路の線で留めた指輪。のぞくと、ここにない星がひとつ見える気がする。"),
    ("prism_necklace", "多面体の首飾り", "necklace", None, 15, "uncommon", True,
     ing(("sentry_prism", 2), ("severed_thread", 1), ("executor_shard", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "無垢の歩哨の白い多面体を小さく磨いて、結び直した糸に下げた首飾り。どの面にも、持ち主の顔が小さく映る。"),
    ("retied_thread_bracelet", "結び直しの腕輪", "bracelet", None, 15, "uncommon", True,
     ing(("severed_thread", 3), ("circuit_stone", 1), ("observer_lens", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "断たれた糸を、結び目をいくつも作って結び直した腕輪。結び目の数だけ、誰かと手をつないだ覚えがある。"),
    ("orrery_charm", "観測環のお守り", "charm", None, 15, "uncommon", True,
     ing(("observer_lens", 1), ("circuit_stone", 2), ("severed_thread", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "異界観測環を小さく写した、二つの輪が交わるお守り。まん中に観測レンズ。腰に下げると、輪がゆっくり回る気がする。"),
    ("seven_star_clasp", "七つ星の留め具", "clasp", None, 15, "uncommon", True,
     ing(("circuit_stone", 2), ("sentry_prism", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 5, 36, [],
     "回路石の黒い丸い板に、七つの小さな星を打った留め具。胸と肩の上で、夜空の色の帯を留める。"),
    ("shear_knot_charm", "白鋏の糸留め", "charm", None, 15, "rare", False, None, 0, 0,
     [{"type": "bond_keep", "percent": 50}],
     "白鋏の処刑人形の鋏の要に、からみついていた糸を、結び目ごと切り取ったもの。断絶の執行者の全断絶のあとに結び直した絆が、"
     "長く続く。15階の名のある魔物が落とす。"),
    ("prime_lens_charm", "主観測機の瞳", "charm", None, 15, "rare", False, None, 0, 0,
     [{"type": "lost_resist", "percent": 30}],
     "主観測機の中心にひとつだけあった、曇りのないレンズ。のぞきこむと、白い影になった仲間の顔が、少しだけ見える。持つ者を、"
     "名を奪う白さに呑ませない。15階の名のある魔物が落とす。"),
    # 16階「天空の回廊」（12月6日）：Phase 0-A 21章の第4章の一覧（確定）「天輝の闘環／智環・白銀羽の首飾り・誓約の腕輪・
    # 光糸のお守り・天門の留め具」（11階が第3章の一覧を使ったのと同じく、第4章のはじめの16階で使う）。中身は【補完】。素材は
    # tools/datagen/build_floor16_data.py（白銀羽・雲鯨の涙石・風切りの芯・光の糸・天輝石・双翼の羽根飾り）。第2章からの品なので、
    # 防具職人の「台座布」を1つ使う。熟練度は第4章のはじめなので、11〜15階より1つ上げた6（第4章の上限10の手前）。レアのお守りは、
    # 双翼の天翼長（2体1組の対の契り）と雲鯨の母（体にからまった錨の鎖）が落とす。天翼長の誓い羽は、天翼長とボスの天門の双翼の
    # 「対の契り」（墜ちた片方が蘇るまでの時間）を長くする新しい効き目
    ("skyglow_battle_ring", "天輝の闘環", "ring", ["attack"], 16, "uncommon", False,
     ing(("skyglow_stone", 2), ("silver_feather", 2), ("twin_wing_plume", 1), ("pedestal_cloth", 1)), 6, 38, [],
     "天輝石を磨いた白金の指輪に、細い金の縁。拳を握ると、輪の内がわに、天門の古代文字がひとつだけ浮かぶ。"),
    ("skyglow_wisdom_ring", "天輝の智環", "ring", ["magic"], 16, "uncommon", False,
     ing(("light_thread", 2), ("skyglow_stone", 2), ("twin_wing_plume", 1), ("pedestal_cloth", 1)), 6, 38, [],
     "白金の細い輪に、光の糸を三重に巻いた指輪。魔力を通すと、糸の一本が、光の橋のように指の先まで伸びる。"),
    ("silver_feather_necklace", "白銀羽の首飾り", "necklace", None, 16, "uncommon", True,
     ing(("silver_feather", 3), ("light_thread", 1), ("twin_wing_plume", 1), ("pedestal_cloth", 1)), 6, 38, [],
     "天翼兵の白銀羽を三枚、扇のように重ねて、光の糸で下げた首飾り。高い所に立つと、羽根が、風の来る方を向く。"),
    ("pledge_bracelet", "誓約の腕輪", "bracelet", None, 16, "uncommon", True,
     ing(("skyglow_stone", 2), ("light_thread", 2), ("gale_core", 1), ("pedestal_cloth", 1)), 6, 38, [],
     "白金の輪と灰色の輪を、光の糸でひとつに結んだ腕輪。天門の双翼の誓いを写したもの。片方だけでは、外れない。"),
    ("light_thread_charm", "光糸のお守り", "charm", None, 16, "uncommon", True,
     ing(("light_thread", 3), ("cloud_pearl", 1), ("skyglow_stone", 1), ("pedestal_cloth", 1)), 6, 38, [],
     "光の糸を、白金の小さな糸巻きに巻いたお守り。腰で揺れるたびに、糸の端が、来た道のほうへなびく。"),
    ("heaven_gate_clasp", "天門の留め具", "clasp", None, 16, "uncommon", True,
     ing(("skyglow_stone", 2), ("cloud_pearl", 1), ("echo_fragment", 1), ("pedestal_cloth", 1)), 6, 38, [],
     "天門の扉を小さく写した、白金の板の留め具。金の縁と、まん中に鍵穴。胸と肩の上で、空色の帯を留める。"),
    ("captain_vow_feather", "天翼長の誓い羽", "charm", None, 16, "rare", False, None, 0, 0,
     [{"type": "pact_window", "percent": 30}],
     "双翼の天翼長が、ふたりで一枚ずつ分けて持っていた、白と灰の羽根を結んだもの。片方が膝をついても、もう片方の歌が、"
     "長く届く。16階の名のある魔物が落とす。"),
    ("anchor_chain_charm", "錨鎖のかけら", "charm", None, 16, "rare", False, None, 0, 0,
     [{"type": "lost_resist", "percent": 30}],
     "雲鯨の母の体にからまっていた、古い錨の鎖のかけら。どこにもつながっていないのに、握ると、足もとが重く落ち着く。持つ者を、"
     "白い空の薄れに呑ませない。16階の名のある魔物が落とす。"),
    # 12月7日：19階のボスのレア（Phase 0-A 21章「四門の番人 → 四門の印（お守り：全ステータスが少し上がる）」。3%）。エピック・作れない。
    # 「少し」は +4%【補完】（HP・MP・攻撃・魔力・防御・素早さ・会心。振り分けられるステータスのすべて）
    ("four_gate_seal", "四門の印", "charm", None, 19, "epic", False, None, 0, 0,
     [{"type": "all_stats", "percent": 4}],
     "守護領域の四つの門の番人が、門の鍵として胸に抱いていた小さな印。環の金でふちどった黒い外殻の板の四隅に、断絶の赤・忘却の白・"
     "静寂の青・零化の灰の四つの石がはまり、まん中の結晶が、かすかに脈を打つ。四つの門が、持つ者の力を少しずつ押し上げる。"
     "19階のボス「守護領域の四門」の番人が落とす。"),
]

# 1階の品（Phase 3 からある）：階の印と、効き目の説明だけ足す
FLOOR1 = ["moss_iron_battle_ring", "moss_iron_wisdom_ring", "grassland_necklace", "ishikure_bracelet", "waystone_charm",
          "grassland_horn"]


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")


def read_json(path):
    with open(path, encoding="utf-8") as fp:
        return json.load(fp)


def add_lang(entries):
    for name in ("ja_jp", "en_us"):
        path = os.path.join(ASSETS, "lang", name + ".json")
        data = read_json(path)
        for key, value in entries.items():
            data[key] = value
        write_json(path, data)


def main():
    lang = {}
    manifest_path = os.path.join(RES, "amemaru", "item_types.json")
    manifest = read_json(manifest_path)

    # 素材
    known = {m["id"] for m in manifest["materials"]}
    for mid, name, rarity, floor, desc in MATERIALS:
        if mid not in known:
            entry = {"id": mid}
            if rarity != "common":
                entry["rarity"] = rarity
            manifest["materials"].append(entry)
        lang["item.amemaru." + mid] = name
        lang["item.amemaru." + mid + ".desc"] = desc
        write_json(os.path.join(ASSETS, "models", "item", mid + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + mid}})

    # アクセサリー
    known = {a["id"] for a in manifest["accessories"]}
    for (aid, name, slot, main, floor, rarity, body, recipe, mastery, exp, effects, desc) in ACCESSORIES:
        if aid not in known:
            entry = {"id": aid, "slot": slot}
            if body:
                entry["model"] = "geckolib"
            manifest["accessories"].append(entry)
        definition = {
            "_comment": "%s（%d階。11月24日「階層ごとにアクセサリーも追加しましょう」【補完】。tools/datagen/build_floor_accessories.py）"
                        % (name, floor),
            "slot": slot,
            "generation": (floor - 1) // 5 + 1,
            "floor": floor,
            "rarity": rarity,
        }
        if main:
            definition["main"] = main
        if effects:
            definition["effects"] = effects
        write_json(os.path.join(DATA, "amemaru", "accessories", aid + ".json"), definition)
        if recipe:
            write_json(os.path.join(DATA, "recipes", "workshop", aid + ".json"), {
                "type": "amemaru:workshop",
                "workshop": "accessory",
                "mastery": mastery,
                "mastery_exp": exp,
                "ingredients": recipe,
                "result": {"item": "amemaru:" + aid},
            })
        lang["item.amemaru." + aid] = name
        lang["item.amemaru." + aid + ".desc"] = desc + ("（%d階の品）" % floor)
        if effects:
            lang["item.amemaru." + aid + ".effect"] = "・".join(effect_text(e) for e in effects)
        write_json(os.path.join(ASSETS, "models", "item", aid + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + aid}})

    # 1階の品：階の印
    for aid in FLOOR1:
        path = os.path.join(DATA, "amemaru", "accessories", aid + ".json")
        data = read_json(path)
        if data.get("floor") != 1:
            items = list(data.items())
            out = {}
            for key, value in items:
                out[key] = value
                if key == "generation":
                    out["floor"] = 1
            if "floor" not in out:
                out["floor"] = 1
            write_json(path, out)
        if "effects" in data:
            lang["item.amemaru." + aid + ".effect"] = "・".join(effect_text(e) for e in data["effects"])
    # 12月1日：特殊効果 heat_resist の説明文の1行（SpecialEffect.describe() が使う。11階のレアのお守り「炎呑みの喉袋」）
    lang["effect.amemaru.heat_resist"] = "熱がたまりにくい（熱のたまり方 −%s%%。冷えるのは変わらない）"
    # 12月1日：特殊効果 forge_rhythm（12階のレアのお守り「鋳鉄の拍子木」。双つの炉の拍の幅が広くなる）
    lang["effect.amemaru.forge_rhythm"] = "双つの炉の拍の幅 +%s%%（拍に合わせやすい）"
    # 12月1日：特殊効果 key_carry（13階のレアのお守り「統括機の認証札」。大記録庫で認証鍵を運ぶ足の重さが軽くなる）
    lang["effect.amemaru.key_carry"] = "大記録庫で認証鍵を運ぶときの足の重さ −%s%%"
    # 12月1日：特殊効果 seal_hold（14階のレアのお守り「同じ日付の名札」。封印盤の構えが長く続く）
    lang["effect.amemaru.seal_hold"] = "14階の封印盤の構えが続く時間 +%s%%"
    # 12月1日：特殊効果 bond_keep（15階のレアのお守り「白鋏の糸留め」。全断絶のあとの絆が長く続く）
    lang["effect.amemaru.bond_keep"] = "断絶の執行者の全断絶のあと、結び直してできた絆が続く時間 +%s%%"
    # 12月6日：特殊効果 pact_window（16階のレアのお守り「天翼長の誓い羽」。対の契りの時間が長くなる）
    lang["effect.amemaru.pact_window"] = "対の契り（墜ちた片方が蘇るまで）の時間 +%s%%"
    # 12月7日：特殊効果 all_stats（19階のボスのレア「四門の印」。振り分けられるステータスのすべてが少し上がる）
    lang["effect.amemaru.all_stats"] = "全ステータス +%s%%（HP・MP・攻撃・魔力・防御・素早さ・会心）"
    write_json(manifest_path, manifest)
    add_lang(lang)
    print("素材", len(MATERIALS), "アクセサリー", len(ACCESSORIES))


if __name__ == "__main__":
    main()
