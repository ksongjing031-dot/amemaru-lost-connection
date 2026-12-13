"""ナイトとウィザードに足すスキル（11月22日のご指示「スキルとパッシブを増やす」）。

今あるスキル（Lv1〜15の段）は手で書いた JSON のまま。ここでは Lv20・Lv25 の段に、流派ごとにアクティブ2つ・パッシブ2つを足す。
"""
from common import *

# 12月13日のご意見「ウィザード改善：火力をもっと高くする」【補完】：ウィザードのスキルのダメージの倍率を WIZARD_DAMAGE 倍にして書き出す
# （ツールチップの%も同じ数になる）。手で書いた Lv1〜15 の段のスキルの JSON も、同じ倍率にした（12月13日）
WIZARD_DAMAGE = 1.3


def wdmg(stat, coef, *args, **kwargs):
    return dmg(stat, scaled(coef, WIZARD_DAMAGE), *args, **kwargs)

# ================================================================ ナイト：守護
K = "knight"
active(K, "iron_pledge", "guardian", 4, 0, "鉄の誓約",
       "剣を掲げて誓いを立て、まわりの仲間すべてと鎖の糸で結ぶ。8秒、仲間の受けるダメージの一部を肩代わりする。",
       mp=26, cd=30, link="support", delivery=d_around(8, allies=True),
       effects=[{"type": "shield_bond", "duration": 8, "share": 15, "share_per_rank": 5}], anim="knight_vow",
       requires="knight/oath_circle")
passive(K, "steadfast_shield", "guardian", 4, "揺るがぬ盾",
        "構えた盾は、決して揺るがない。城壁の構え・受け流し・誓いの円陣の間、受けるダメージがさらに減る。", "steadfast_shield",
        (5, 3), requires="knight/taunt_mastery")
active(K, "shield_bash", "guardian", 5, 0, "盾撃",
       "盾ごと体をぶつけ、敵をよろめかせて引きつける。誓気が15たまる。",
       mp=14, cd=10, link="starter", delivery=d_target(4.5),
       effects=[dmg("attack", (1.6, 0.25)), stagger(1.5), taunt(4), gauge(15)], anim="knight_bash",
       requires="knight/iron_pledge")
passive(K, "guardians_heart", "guardian", 5, "守り手の心",
        "仲間が危ないとき、誓いは燃え上がる。まわりの仲間のHPが3割を切ると、誓気が20たまり、5秒受けるダメージが減る（20秒に1回）。",
        "guardian_heart", (15, 5), radius=12, requires="knight/steadfast_shield")

# ================================================================ ナイト：剛剣
active(K, "great_wheel", "greatsword", 4, 0, "大車輪",
       "両手剣を振り回し、竜巻のように回り続ける（2秒）。回っている間も歩ける。誓気が20以上あれば、20使って1.3倍。",
       mp=22, cd=16, delivery=d_self(),
       effects=[gauge_empower(20, 1.3), zone(3.5, 2, 0.4, [dmg("attack", (0.6, 0.1)), kb(0.2)], follow=True)],
       anim="knight_great_wheel", requires="knight/oath_release")
passive(K, "greatsword_mastery", "greatsword", 4, "剛剣の極意",
        "剛剣の型を極めた。剛剣の流派のスキルのダメージが上がる。", "school_power", (5, 3), requires="knight/fighting_spirit")
active(K, "earth_splitter", "greatsword", 5, 0, "地裂斬",
       "大地ごと断ち割る一撃。地を走る裂け目が前の敵を打ち上げ、よろめいている敵には深く入る。",
       mp=24, cd=14, link="finisher", delivery=d_line(12, 2.0, flat=True),
       effects=[dmg("attack", (2.4, 0.35), bonus_status="amemaru:stagger", bonus=1.3), launch(0.6)],
       anim="knight_earth_split", requires="knight/great_wheel")
passive(K, "blade_chain", "greatsword", 5, "連ね斬り",
        "剛剣の技を途切れなくつなぐ。3秒以内に違う剛剣のスキルを続けて当てると、1つごとにダメージが上がる（3つまで）。",
        "blade_chain", (6, 3), requires="knight/greatsword_mastery")

# ================================================================ ウィザード：星灯
W = "wizard"
active(W, "star_ring", "starlight", 4, 0, "星の環",
       "小さな星を5つ呼び、自分のまわりを巡らせる（10秒）。近づいた敵に星がぶつかってダメージを与え、星痕を刻む。",
       mp=22, cd=18, delivery=d_self(), effects=[buff("star_ring", 10, (0.6, 0.1), count=5)], anim="wizard_star_ring",
       requires="wizard/light_veil")
passive(W, "star_guide", "starlight", 4, "星の導き",
        "星痕は、仲間の攻撃も導く。星痕のある敵は、星痕1つにつき、誰から受けるダメージも上がる。", "star_guide", (2, 1),
        requires="wizard/star_afterglow")
active(W, "comet", "starlight", 5, 0, "彗星",
       "長い尾を引く彗星を撃ち出す。当たった所で弾け、まわりの敵に大きなダメージを与え、星痕を2つ刻む。",
       mp=28, cd=12, cast=0.8, cast_lock=0, link="finisher",
       delivery=d_projectile(30, speed=1.2, kind="comet", radius=0.6, explode=4),
       effects=[wdmg("magic", (2.8, 0.4)), brand(2, 8)], anim="wizard_comet", cast_anim="wizard_comet_cast",
       impact_sound="amemaru:skill.wizard.comet_impact", requires="wizard/star_ring")
passive(W, "starry_sky", "starlight", 5, "満天",
        "星が弾けるたび、次の星が近づく。星痕を弾けさせると、星痕1つにつき、星灯の流派のスキルのクールダウンが縮む。",
        "starry_sky", (0.3, 0.15), requires="wizard/star_guide")

# ================================================================ ウィザード：氷結
active(W, "blizzard", "frost", 4, 0, "吹雪",
       "狙った地点に吹雪を起こす（6秒）。吹雪の中の敵を打ち続け、凍えを重ねていく（吹雪だけでは4つまで）。",
       mp=30, cd=18, cast=1.5, support_cast=0.75, interruptible=True, opening=1.5, delivery=d_point(20, (5, 0.5)),
       effects=[zone((5, 0.5), 6, 0.5, [wdmg("magic", (0.33, 0.05)), chill(1, 2, cap=4)]), stagger(1.0)], anim="wizard_blizzard",
       cast_anim="wizard_chant_long", requires="wizard/thunderbolt")
passive(W, "thunder_mastery", "frost", 4, "雷の心得",
        "雷の扱いに長けている。感電した敵へのダメージが上がり、感電が長く続く。", "thunder_mastery", (5, 3),
        requires="wizard/deep_chill")
active(W, "absolute_zero", "frost", 5, 0, "絶対零度",
       "まわりの空気を一瞬で凍らせる。凍えが2つ以上の敵はすぐに凍結し、ほかの敵には凍えが3つ重なる。",
       mp=30, cd=20, cast=1.5, support_cast=0.75, interruptible=True, opening=1.5, link="starter", delivery=d_around((6, 0.5)),
       effects=[wdmg("magic", (2.5, 0.2)), chill(3, 4, 5, 2.5, 2), stagger(1.0)], anim="wizard_absolute_zero",
       cast_anim="wizard_chant_long", requires="wizard/blizzard")
passive(W, "permafrost", "frost", 5, "凍土",
        "砕けた氷は、まわりも凍らせる。凍結を砕くと、氷がまわりの敵に飛び散ってダメージを与え、凍えを重ねる。", "permafrost",
        (0.8, 0.2), requires="wizard/thunder_mastery")

# ================================================================ 11月24日に足したスキル（スキルツリーの作り直し）
MELEE_K = d_target(4.5)
active(K, "sword_pressure", "greatsword", 1, 3, "剣圧",
       "大剣を振り下ろし、その風圧で前の敵をまとめて打つ。少し押し返す。",
       mp=14, cd=7, link="starter", delivery=d_line(10, 1.6), effects=[dmg("attack", (1.2, 0.2)), kb(0.4)],
       anim="knight_heavy_slash", requires="knight/charge_slash")
active(K, "war_cry", "guardian", 1, 3, "鬨の声",
       "腹の底から鬨の声を上げる。まわりの仲間（自分も）の与えるダメージが、しばらく上がる。",
       mp=20, cd=32, cdpr=-2, link="support", delivery=d_around(10, allies=True), effects=[buff("power_up", (12, 1), (10, 3))],
       anim="knight_call", requires="knight/call")
active(K, "shield_rush", "guardian", 2, 3, "盾突進",
       "盾を構えたまま突き進み、ぶつかった敵をよろめかせて、狙いを自分に向ける。",
       mp=14, cd=10, delivery=d_dash(6, 1.6), effects=[dmg("attack", (1.0, 0.15)), stagger(0.8), taunt(3)],
       anim="knight_charge_slash", requires="knight/binding_chain")
active(K, "crushing_blow", "greatsword", 3, 3, "砕骨撃",
       "全身の重さを乗せた一撃。敵の守りを砕く。",
       mp=20, cd=12, cdpr=-0.5, link="finisher", delivery=MELEE_K, effects=[dmg("attack", (2.1, 0.3)), armor_break(6)],
       anim="knight_heavy_slash", requires="knight/heavy_slash")
active(K, "iron_resolve", "guardian", 4, 3, "不動の構え",
       "足を地に縫いとめるように構える。しばらく受けるダメージが減り、与えるダメージも少し上がる。",
       mp=22, cd=36, cdpr=-2, delivery=d_self(), effects=[buff("protect", (8, 1), (20, 4)), buff("power_up", (8, 1), (8, 2))],
       anim="knight_vow", requires="knight/oath_circle")
active(W, "ice_shard", "frost", 1, 3, "氷礫",
       "小さな氷のつぶてを撃ち出す。当たった敵を少し凍えさせる。",
       mp=8, cd=3, delivery=d_projectile(18, speed=2.2, kind="lamp"), effects=[wdmg("magic", (0.9, 0.15)), chill(1)],
       anim="wizard_icicle", requires="wizard/frost_circle")
active(W, "star_shield", "starlight", 1, 3, "星屑の盾",
       "星屑を集めた薄い盾で、自分を包む。盾がダメージを受け止める。",
       mp=16, cd=24, cdpr=-1, delivery=d_self(), effects=[barrier((1.6, 0.4), 8, stat="magic")], anim="wizard_light_veil",
       requires="wizard/lamp_bolt")
active(W, "mana_focus", "starlight", 2, 3, "魔力集中",
       "息を整え、魔力をひとところに集める。しばらく自分の与えるダメージが上がり、詠唱が短くなる。",
       mp=18, cd=36, cdpr=-2, delivery=d_self(),
       # 11月30日（魔法の詠唱の設計 B-4）：詠唱を短くする手段に（詠唱が20%短くなる。【補完】）
       effects=[buff("power_up", (10, 1), (15, 4)), buff("quick_chant", (10, 1), 20)], anim="wizard_light_veil",
       requires="wizard/meteor_shower")
active(W, "frost_mist", "frost", 3, 3, "氷霧",
       "狙った所に凍てつく霧を広げる。中にいる敵に少しずつダメージを与え、凍えさせていく。",
       mp=24, cd=18, cdpr=-1, delivery=d_point(16, 4), effects=[zone(4, 6, 1.0, [wdmg("magic", (0.3, 0.05)), chill(1)])],
       anim="wizard_frost_wave", requires="wizard/icicle")
active(W, "light_lance", "starlight", 4, 3, "光槍",
       "光を槍のように細くのばし、まっすぐ遠くまで貫く。敵の守りを一部つらぬく。",
       mp=28, cd=13, cdpr=-0.5, cast=1.5, support_cast=0.75, interruptible=True, opening=1.5, delivery=d_line(20, 1.4),
       effects=[wdmg("magic", (2.8, 0.3), pierce=30), stagger(1.0)], anim="wizard_thunderbolt",
       cast_anim="wizard_chant_long", requires="wizard/star_burst")

# ================================================================ 11月25日に足したパッシブ（近接職の守り）
# ご指示「剣士は後半のパッシブで体力が少なくなると体力が急激に回復するなどを追加する」【補完】：守護の Lv21 の段の、2つ目の列
passive(K, "last_stand", "guardian", 4, "不屈の再起",
        "倒れかけても、誓いが体を立ち上がらせる。HPが3割を切ると、すぐにHPが大きく戻り、そのあと少しのあいだ戻り続ける（90秒に1回）。",
        "last_stand", (20, 5), col=1)


# ================================================================ 12月13日：Lv100までのスキル（ご判断「1職業あたり約14」）【補完】
# ---- ナイト：守護（Lv32・Lv44・Lv66・Lv82）
active(K, "oath_aegis", "guardian", 6, 3, "宣誓の盾",
       "盾を高く掲げて誓いを立てる。まわりの仲間（自分も）を守りの膜で包み、誓気が20たまる。",
       mp=24, cd=26, link="support", delivery=d_around(8, allies=True),
       effects=[barrier((1.5, 0.3), 8, stat="attack"), gauge(20)], anim="knight_vow", sound="amemaru:skill.knight.iron_pledge",
       requires="knight/shield_bash")
active(K, "chain_ward", "guardian", 8, 1, "鎖縛りの陣",
       "鎖を地に打ちこみ、まわりの敵を引き寄せて狙いを自分に向けさせる。鎖に縛られた敵は、しばらく攻撃が弱まる。",
       mp=26, cd=18, delivery=d_around((7, 0.5)),
       effects=[pull(1.2, 2.0), taunt(5), dmg("attack", (1.2, 0.2)), weaken(15, 6)], anim="knight_binding_chain",
       sound="amemaru:skill.knight.binding_chain", requires="knight/oath_aegis")
active(K, "fortress_roar", "guardian", 10, 3, "城塞の咆哮",
       "城壁のように揺るがぬ声を上げる。まわりの仲間（自分も）の受けるダメージが大きく減り、悪い状態を1つ払う。",
       mp=34, cd=45, link="support", delivery=d_around(10, allies=True),
       effects=[buff("protect", (8, 1), (25, 4)), cleanse(1)], anim="knight_call", sound="amemaru:skill.knight.unfallen_castle",
       requires="knight/chain_ward")
active(K, "holy_judgment", "guardian", 12, 1, "聖盾の裁き",
       "盾で大地を打ち、光の柱を立てる。まわりの敵を打ってよろめかせ、狙いを自分に向けさせる。誓気が25たまる。",
       mp=36, cd=24, delivery=d_around((6, 0.5)),
       effects=[dmg("attack", (3.2, 0.45)), stagger(2.0), taunt(6), gauge(25)], anim="knight_oath_circle",
       sound="amemaru:skill.knight.heaven_cleave", requires="knight/fortress_roar")
# ---- ナイト：剛剣（Lv38・Lv50・Lv74・Lv90）
active(K, "spiral_cleave", "greatsword", 7, 1, "旋断",
       "大剣ごと身をひねり、まわりの敵を二度斬り払う。少し押し返す。",
       mp=24, cd=11, delivery=d_around((4.5, 0.5)),
       effects=[dmg("attack", (1.5, 0.25), hits=2, interval=6), kb(0.4)], anim="knight_whirlwind",
       sound="amemaru:skill.knight.whirlwind", requires="knight/earth_splitter")
active(K, "dragon_thrust", "greatsword", 9, 3, "竜牙突き",
       "竜の牙のように一直線に突き進み、前の敵を貫く。守りを砕く。",
       mp=28, cd=14, link="finisher", delivery=d_dash((8, 1), 1.8),
       effects=[dmg("attack", (2.8, 0.4), pierce=20), armor_break(5)], anim="knight_charge_slash",
       sound="amemaru:skill.knight.charge_slash", requires="knight/spiral_cleave")
active(K, "ground_breaker", "greatsword", 11, 3, "大地割り",
       "高く跳び上がり、大剣ごと大地へ叩きつける。まわりの敵を打ち上げ、よろめかせる。",
       mp=38, cd=22, delivery=d_leap(14, (5, 0.5)),
       effects=[dmg("attack", (3.6, 0.5)), launch(0.7), stagger(1.5)], anim="knight_leap_slash",
       sound="amemaru:skill.knight.leap_slash", impact_sound="amemaru:skill.knight.leap_impact", requires="knight/dragon_thrust")
active(K, "heaven_earth_split", "greatsword", 13, 1, "天地両断",
       "天と地を分かつ一太刀。前の敵をまとめて断ち割り、よろめいている敵には深く入る。誓気が30以上あれば、30使って1.5倍。",
       mp=46, cd=32, link="finisher", delivery=d_line(18, 3.0, flat=True),
       effects=[gauge_empower(30, 1.5), dmg("attack", (4.8, 0.6), pierce=30, bonus_status="amemaru:stagger", bonus=1.3), launch(0.8)],
       anim="knight_heaven_cleave", sound="amemaru:skill.knight.heaven_cleave", requires="knight/ground_breaker")
# ---- ナイト：パッシブ（守護 Lv35・Lv55・Lv80／剛剣 Lv45・Lv70・Lv95）
passive(K, "fortress_body", "guardian", 6, "城壁の体", "鍛えぬいた体は、城壁のように固い。防御が上がる。", "toughness", (6, 3), col=1,
        requires="knight/guardians_heart")
passive(K, "guardian_vow", "guardian", 8, "守護の誓い", "仲間の前に立つと誓った体は、倒れない。最大HPが上がる。", "vitality", (6, 3),
        col=3, requires="knight/fortress_body")
passive(K, "aegis_field", "guardian", 10, "守護神の陣", "そばにいるだけで、仲間は守られる。まわりの仲間（自分も）の受けるダメージが減る。",
        "bell_guard", (5, 2), radius=10, requires="knight/guardian_vow")
passive(K, "brute_force", "greatsword", 7, "剛力無双", "大剣を小枝のように振るう。攻撃が上がる。", "might", (5, 2.5), col=3,
        requires="knight/blade_chain")
passive(K, "greatsword_essence", "greatsword", 9, "剛剣の真髄", "剛剣の型の、その先へ。剛剣の流派のスキルのダメージが上がる。",
        "school_mastery", (6, 3), col=1, requires="knight/brute_force")
passive(K, "giant_slayer", "greatsword", 11, "巨人殺し", "どんな巨体も、大剣の前には等しい。ボスに与えるダメージが上がる。", "boss_slayer",
        (8, 3), requires="knight/greatsword_essence")

# ---- ウィザード：星灯（Lv32・Lv44・Lv66・Lv82）
active(W, "constellation_arrows", "starlight", 6, 3, "星座の矢",
       "星座をなぞるように、星の矢を5本放つ。当たった敵に星痕を刻む。",
       mp=26, cd=9, cast=0.6, cast_lock=0, delivery=d_projectile(24, speed=1.6, count=5, spread=12, kind="lamp"),
       effects=[wdmg("magic", (0.8, 0.12)), brand(1, 8)], anim="wizard_lamp_barrage", sound="amemaru:skill.wizard.lamp_barrage",
       requires="wizard/comet")
active(W, "celestial_sphere", "starlight", 8, 1, "天球の檻",
       "狙った所に星の天球を降ろす。中の敵を星が打ち続け、星痕を重ねていく（5秒）。",
       mp=32, cd=18, cast=1.0, cast_lock=0, delivery=d_point(20, (4, 0.5)),
       effects=[zone((4, 0.5), 5, 0.5, [wdmg("magic", (0.45, 0.07)), brand(1, 6)])], anim="wizard_star_burst",
       sound="amemaru:skill.wizard.star_burst", requires="wizard/constellation_arrows")
active(W, "supernova", "starlight", 10, 3, "超新星",
       "自分を星の芯にして、光を爆ぜさせる。まわりの敵に大きなダメージを与え、吹き飛ばしてよろめかせる。",
       mp=44, cd=26, cast=1.5, support_cast=0.75, interruptible=True, opening=1.5, link="finisher", delivery=d_around((7, 0.5)),
       effects=[wdmg("magic", (4.2, 0.6)), kb(1.0), stagger(1.5)], anim="wizard_meteor_release", cast_anim="wizard_chant_long",
       sound="amemaru:skill.wizard.meteor_impact", requires="wizard/celestial_sphere")
active(W, "galactic_torrent", "starlight", 12, 1, "銀河の奔流",
       "天の川を地に降ろし、光の奔流で一直線に押し流す。守りの3割をつらぬき、星痕を2つ刻んで、よろめかせる。",
       mp=52, cd=30, cast=1.8, support_cast=0.75, interruptible=True, opening=1.5, delivery=d_line(26, 3.0),
       effects=[wdmg("magic", (1.1, 0.15), hits=5, interval=4, pierce=30), brand(2, 8), stagger(1.0)], anim="wizard_starfall_release",
       cast_anim="wizard_chant_long", sound="amemaru:skill.wizard.starfall_impact", requires="wizard/supernova")
# ---- ウィザード：氷結（Lv38・Lv50・Lv74・Lv90）
active(W, "ice_lance_rain", "frost", 7, 1, "氷槍の雨",
       "狙った所に氷の槍を降らせる（3秒）。中の敵を打ち続け、凍えを重ねる。",
       mp=30, cd=14, cast=1.0, cast_lock=0, delivery=d_point(20, (4, 0.5)),
       effects=[zone((4, 0.5), 3, 0.5, [wdmg("magic", (0.6, 0.09)), chill(1, 4)])], anim="wizard_frost_circle",
       sound="amemaru:skill.wizard.icicle", requires="wizard/absolute_zero")
active(W, "thunder_dragon", "frost", 9, 3, "雷龍",
       "雷の龍を解き放つ。龍は敵から敵へ渡り歩き、感電させる。",
       mp=34, cd=15, cast=1.0, cast_lock=0, delivery=d_chain(22, (6, 1), 10, 0.9),
       effects=[wdmg("magic", (2.2, 0.3)), shock(6)], anim="wizard_chain_lightning", sound="amemaru:skill.wizard.thunder_call",
       requires="wizard/ice_lance_rain")
active(W, "eternal_frost", "frost", 11, 3, "永久凍土",
       "足もとから永久の冬を広げる（6秒）。自分のまわりの敵を打ち続け、凍えを重ねていく。歩くと冬もついてくる。",
       mp=46, cd=30, delivery=d_self(),
       effects=[zone((6, 0.5), 6, 0.5, [wdmg("magic", (0.6, 0.08)), chill(1, 4, cap=5)], follow=True)], anim="wizard_absolute_zero",
       sound="amemaru:skill.wizard.absolute_zero", requires="wizard/thunder_dragon")
active(W, "final_thunder", "frost", 13, 1, "天雷・終焉",
       "天を裂く雷を、狙った所へ落とす。少し遅れて落ちる大雷が、まわりの敵に大きなダメージを与え、感電させてよろめかせる。",
       mp=60, cd=36, cast=2.0, support_cast=0.75, interruptible=True, opening=1.5, link="finisher", delivery=d_point(24, (6, 0.5), delay=1.0),
       effects=[wdmg("magic", (5.5, 0.7)), shock(8), stagger(2.0)], anim="wizard_thunderbolt", cast_anim="wizard_chant_long",
       sound="amemaru:skill.wizard.thunderbolt", requires="wizard/eternal_frost")
# ---- ウィザード：パッシブ（星灯 Lv35・Lv55・Lv80／氷結 Lv45・Lv70・Lv95）
passive(W, "star_mana", "starlight", 6, "星の魔力", "星の光を、自分の魔力に変える。魔力が上がる。", "arcana", (5, 2.5), col=1,
        requires="wizard/starry_sky")
passive(W, "meteor_crit", "starlight", 8, "流星の見切り", "流星の落ちる所が見える。会心が上がる。", "keen", (4, 1.5), col=3,
        requires="wizard/star_mana")
passive(W, "starlight_peak", "starlight", 10, "星灯の極み", "星灯の術を極めた。星灯の流派のスキルのダメージが上がる。", "school_mastery",
        (8, 3), requires="wizard/meteor_crit")
passive(W, "cold_focus", "frost", 7, "冷たい集中", "氷のように冷えた頭は、次の術を早く編む。クールダウンが短くなる。", "focus_flow",
        (3, 1.5), col=3, requires="wizard/permafrost")
passive(W, "frost_peak", "frost", 9, "氷雷の極み", "氷と雷は、急所で砕ける。会心ダメージが上がる。", "lethality", (10, 4), col=1,
        requires="wizard/cold_focus")
passive(W, "archmage", "frost", 11, "大魔導", "魔導の頂に立つ者。奥義のダメージが上がる。", "ultimate_power", (15, 5),
        requires="wizard/frost_peak")

# 12月13日：足したナイトのスキルの演出（今ある演出を使う。ウィザードの魔法は client/WizardFx.java に専用の演出がある）
use_fx({"knight/oath_aegis": "knight_iron_pledge", "knight/chain_ward": "knight_binding_chain", "knight/fortress_roar": "knight_call",
        "knight/holy_judgment": "knight_unfallen_castle", "knight/spiral_cleave": "knight_whirlwind",
        "knight/dragon_thrust": "knight_charge_slash", "knight/ground_breaker": "knight_leap_slash",
        "knight/heaven_earth_split": "knight_heaven_cleave"})
