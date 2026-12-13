"""モンク（格闘・連撃／拳装備／専用ゲージ「気」：続けて当てるとたまる／流派：剛・柔）。

11月22日のご指示「モンクなどにはコンボを用意し、複数のスキルを回すと火力が上がる」を「連撃」として作った【提案】。
12月12日のご指示「モンクのコンボの仕様変更：スキルツリーのスキルに何個か拳のマークをつける。拳マークがコンボの対象で、マークの
付いたスキルを三回まわすと、最後に打ったスキルのダメージが上昇する。拳のマークをつけるスキルは、コンボとして繋ぎやすいものを
選別する」で、次のように作り直した（前の【起】【継】【極】の型と、連撃の最大5・7はなくした）：
- 拳のマーク（"combo": "fist"）の技：クールダウンが短く（8秒まで）、詠唱・溜め・連打の時間がなく、すぐ次へつなげる8つ【補完】。
  剛：連打（3秒）・旋脚（6秒）・崩拳（6秒）・発勁（8秒）。柔：掌打（4秒）・回生拳（6秒）・空掌（6秒）・気弾（6秒）。
  どちらの流派も、Lv1で1つ・Lv5で2つ・Lv10で3つ以上そろう（2つでも「連打→旋脚→連打」と回せる）。
- 拳の技を、前と違う技で続けると連撃が1つ進む（window 秒以内。前は3秒→4秒【補完】）。3つ目（finish_at）が「締め」で、
  その技のダメージ +finish%。締めたら連撃は0に戻る。同じ技を続けると、その技から数え直し（連撃1）。時間があくと消える。
- 拳のマークのない技は、連撃を進めも切りもしない（気炎や気功・大技をはさんでも、つながったまま）【補完】。
- 連撃が進むたびに気 +ki_per_step（前と同じ）。
"""
from common import *

J = "monk"

# 12月12日（拳の連撃）：締めのダメージ +%・気の器（Lv20）と崩天（Lv32）で足す %・崩天の余震の %【補完】。
# 前の連撃（起・継・極・最大5/7）と同じくらいの火力の伸びになるよう、tools/balance/job_power.py で合わせた
FINISH = 60
VESSEL = 20
HOUTEN = 30
ECHO = 50

# 12月9日のご要望「ローグとモンクの基礎攻撃とスキルの攻撃が弱いので火力を上げる」【提案】：この職業のスキルのダメージの倍率を
# SKILL_DAMAGE 倍にして書き出す（ツールチップの%も同じ数になる）。通常の攻撃は JOB の basic_attack
SKILL_DAMAGE = 1.3
_dmg = dmg


def dmg(stat, coef, *args, **kwargs):
    return _dmg(stat, scaled(coef, SKILL_DAMAGE), *args, **kwargs)

JOB = {
    "kind": "combat",
    "order": 60,
    "name": "モンク",
    "role": "格闘・連撃",
    "description": "拳ひとつで道を開く格闘家。一撃一撃が重い（拳のダメージ+60%）。拳のマークの技を3つつなぐと、3つ目の「締め」の一撃が大きく伸びる。続けて当てるほど「気」が満ちる。",
    "color": "#FF9A5C",
    "icon": "amemaru:textures/gui/job/monk.png",
    "weapons": "amemaru:weapons/monk",
    "weapon_text": "籠手",
    "tags": ["melee", "monk"],
    # 11月25日「近接職がボス戦ですぐに倒れる」：HP +10%→+15%・防御 +5%→+15%【補完】
    "stats": {"percent": {"attack": 10, "hp": 15, "defense": 15, "mp": -10, "magic": -20}, "flat": {"speed": 2}},
    # 12月6日のご要望「モンクの一発一発のダメージを上げる」【提案】：拳（通常の攻撃）1発のダメージ +25%。スキルは、1回で当たる技の
    # 倍率を約1.15倍、何度も当たる技（連打・連環脚・百裂拳・百烈・結の連打）の1発の倍率を1.4倍にした（下の dmg）。
    # 12月9日のご要望「ローグとモンクの基礎攻撃とスキルの攻撃が弱いので火力を上げる」【提案】：拳を160%に、スキルは上の SKILL_DAMAGE 倍
    "basic_attack": 160,
    # 11月23日：近接職は、覚えられるレベルが高いスキルほど消費MPを増やす（1レベルにつき +5%。Lv10 で ×1.45、Lv30 で ×2.45）
    "skill_mp_per_level": 0.05,
    "gauge": {
        "type": "ki",
        "name": "気",
        "description": "攻撃を続けて当てるとたまる（2秒あくと、たまり方が戻る）。3秒当てないでいると減っていく。発勁・気功・轟拳などで使う。戦闘が終わると0に戻る。",
        "max": 100,
        "color": "#FF9A5C",
        "hit_gain": 6,
        "first_gain": 3,
        "window": 2.0,
        "decay_delay": 3.0,
        "decay": 15,
    },
    # 12月12日：拳の連撃（上の説明）。finish は締めのダメージ +%【補完】
    "combo": {
        "window": 4.0,
        "finish_at": 3,
        "finish": FINISH,
        "ki_per_step": 5,
    },
    # 11月27日のご指示「モンクが弱すぎる、火力が低すぎる（序盤は弱めでいいが後半で爆発的な攻撃力を）」「どの役職もどこかのタイミングで
    # 強くなるタイミングを（パワースパイク）」【補完】：練気でレベルとともに伸び、気の器（Lv20）と崩天（Lv32）で大きく跳ねる
    "awakenings": [
        {"id": "rentai", "level": 10, "name": "練気",
         "description": "拳を重ねるほど、気が練られていく。Lv10を超えた1レベルにつき、与えるダメージ+0.75%（Lv50で+30%まで）。",
         "scaling": {"from": 10, "per_level": 0.75, "cap": 30}},
        # 12月12日（拳の連撃に作り直し）：連撃の最大+2 → 締めのダメージ+%、【極】の1つごとの上乗せ → 締めのダメージ+%、
        # 余震は「連撃が最大のまま【極】」→「締め」ごとに（そのぶん%を下げた）【補完】
        {"id": "ki_vessel", "level": 20, "name": "気の器",
         "description": "体が気の器として目覚める。気の最大+50・連撃の締めのダメージ+%d%%。連撃が1つ進むたびに、最大MPの1.5%%が戻る。" % VESSEL,
         "values": {"gauge_max": 50, "combo_finish": VESSEL, "combo_mp": 1.5}},
        {"id": "houten", "level": 32, "name": "崩天",
         "description": "重ねた連撃のすべてを、一撃に。連撃の締めのダメージ+%d%%。締めると、少し遅れて、締めの一撃の%d%%の余震がもう一度入る。" % (HOUTEN, ECHO),
         "values": {"combo_finish": HOUTEN},
         "echo": {"when": ["combo_finish"], "percent": ECHO, "delay": 8}},
    ],
    "schools": [
        {"id": "hard", "name": "剛",
         "description": "拳と脚で打ち砕く流派。連打・旋脚・崩拳・発勁（拳のマーク）を回して連撃を締め、破山撃と轟拳の重い一撃で打ち砕く。",
         "color": "#FF8A5C"},
        {"id": "soft", "name": "柔",
         "description": "受けて流し、返す流派。掌打・回生拳・空掌・気弾（拳のマーク）で連撃をつなぎ、流水の構えで攻撃を打ち返し、縮地と投げで間合いを操り、気を仲間に分ける。",
         "color": "#7FD6FF"},
    ],
    "starting_skills": ["monk/jab_combo", "monk/palm_strike"],
    "starter_kit": [{"item": "amemaru:apprentice_gauntlets"}],
    "upper": {
        "name": "拳聖",
        "description": "拳で人と人をつなぐ聖者。奥義（剛の「百烈・結」か、柔の「天地流転」）と、各スキルの第5段が開く。",
        "min_level": 60,
        "min_day": 11,
    },
}

MELEE = d_target(4.5)

# ================================================================ 剛
active(J, "jab_combo", "hard", 0, 0, "連打",
       "左右の拳で三段の連撃を打ちこむ。すぐ次の技へつなげられる。",
       mp=6, cd=3, link="starter", delivery=MELEE, effects=[dmg("attack", (0.7, 0.14), hits=3, interval=4)],
       tags=["fist"], combo="fist", anim="monk_jab")
active(J, "spin_kick", "hard", 1, 0, "旋脚",
       "体ごと回って、まわりの敵を蹴り払う。",
       mp=10, cd=6, delivery=d_around((3.5, 0.5)), effects=[dmg("attack", (1.4, 0.25)), kb(0.5)], tags=["kick"],
       combo="fist", anim="monk_kick", requires="monk/jab_combo")
# 12月12日：連撃1つごとの+2〜4% → 締めのダメージ+8〜16%【補完】
passive(J, "combo_mastery", "hard", 1, "連撃の心得",
        "技と技の継ぎ目に、無駄がない。連撃の締めのダメージが、さらに上がる。", "chain_mastery", (8, 4),
        requires="monk/jab_combo")
active(J, "hakkei", "hard", 2, 0, "発勁",
       "足から背、背から掌へと力を通し、防御ごと打ち抜く。敵の防御を無視する。気が30以上あれば、30使って1.5倍。",
       mp=12, cd=8, link="finisher", delivery=MELEE,
       effects=[gauge_empower(30, 1.5), dmg("attack", (2.05, 0.35), pierce=100)], tags=["fist"], combo="fist",
       anim="monk_palm", requires="monk/spin_kick")
active(J, "collapsing_fist", "hard", 2, 1, "崩拳",
       "半歩で間合いを詰め、まっすぐな拳で敵の体勢を崩す。",
       mp=10, cd=6, delivery=d_dash((4, 0.5), 1.4), effects=[dmg("attack", (1.6, 0.3)), stagger(0.8)], tags=["fist"],
       combo="fist", anim="monk_dash_punch", requires="monk/spin_kick")
passive(J, "iron_body", "hard", 2, "鋼の肉体", "鍛えぬいた体は、刃も通しにくい。防御が上がる。", "iron_body", (6, 3),
        requires="monk/combo_mastery")
active(J, "rising_dragon", "hard", 3, 0, "昇龍脚",
       "地を蹴って跳び上がりながら、まわりの敵を蹴り上げる。",
       mp=14, cd=9, delivery=d_around(3), effects=[dmg("attack", (1.75, 0.3)), launch(0.9)], tags=["kick"],
       anim="monk_rising", requires="monk/hakkei")
active(J, "hundred_fists", "hard", 3, 1, "百裂拳",
       "前の敵に、数えきれないほどの拳を浴びせる（1.5秒）。",
       mp=16, cd=12, delivery=d_self(),
       effects=[zone(3.5, 1.5, 0.15, [dmg("attack", (0.35, 0.06))], follow=True, mode="cone", angle=60)], tags=["fist"],
       anim="monk_rush", requires="monk/collapsing_fist")
passive(J, "battle_aura", "hard", 3, "闘気", "気が満ちると、拳にも力がみなぎる。気が50以上ある間、攻撃が上がる。", "battle_aura",
        (5, 3), requires="monk/iron_body")
active(J, "mountain_breaker", "hard", 4, 0, "破山撃",
       "高く跳び、落ちる勢いのまま地面に拳を叩きつける。まわりの敵の守りを砕く。",
       mp=20, cd=14, link="finisher", delivery=d_leap(8, 4), effects=[dmg("attack", (2.55, 0.4)), armor_break(5)],
       tags=["fist"], anim="monk_slam", impact_sound="amemaru:skill.monk.mountain_breaker_impact",
       requires="monk/rising_dragon")
# 12月12日：【極】で連撃1つにつき最大HPの2〜4% → 締めると最大HPの6〜12%（前の連撃3つ分）【補完】
passive(J, "flowing_ki", "hard", 4, "気の巡り",
        "連撃を締めくくると、巡った気が体を癒す。連撃を締めると、最大HPの一部が戻る。", "flowing_ki",
        (6, 3), requires="monk/battle_aura")
active(J, "thunder_fist", "hard", 5, 0, "轟拳",
       "拳に気を溜めに溜め、ありったけを一撃に込める。溜めるほど強く、気を残らず使う（気1につき威力+0.8%）。",
       mp=24, cd=16, link="finisher", charge=(1.2, 1.0, 2.0), delivery=MELEE,
       effects=[gauge_burst(0.008), dmg("attack", (2.9, 0.3))], tags=["fist"], anim="monk_heavy",
       charge_anim="monk_charge", requires="monk/mountain_breaker")
passive(J, "finishing_blow", "hard", 5, "極めの一撃",
        "締めの一撃に、すべてを込める。連撃の締めのダメージが上がり、必ず会心になる。", "finishing_blow", (8, 4),
        requires="monk/flowing_ki")
ultimate(J, "hundred_bond", "hard", "百烈・結",
         "拳聖の奥義。百の拳で敵を打ちすえ、最後に結びの一撃を放つ。打ち終えると、まわりの仲間全員の次のスキルが強くなる。",
         mp=50, cd=90, link="finisher", delivery=MELEE,
         effects=[dmg("attack", 0.5, hits=20, interval=2), dict(dmg("attack", 2.3), delay=42),
                  dict(buff("empower_next", 6, 30), area=10)],
         requires="monk/hakkei", tags=["fist"], anim="monk_hundred")

# ================================================================ 柔
active(J, "palm_strike", "soft", 0, 0, "掌打",
       "やわらかな掌で、敵の芯を押し出す。少し吹き飛ばして、よろめかせる。",
       mp=6, cd=4, link="starter", delivery=MELEE, effects=[dmg("attack", (1.25, 0.25)), kb(0.8), stagger(0.5)],
       tags=["fist"], combo="fist", anim="monk_palm_light")
active(J, "flowing_stance", "soft", 1, 0, "流水の構え",
       "水のように構え、しばらくの間、どの向きからの攻撃も受け流して打ち返す。打ち返すたびに気がたまる。",
       mp=10, cd=14, delivery=d_self(),
       effects=[buff("parry", (3, 0.5), counters=99, all_directions=1,
                     on_success=[dmg("attack", (1.15, 0.25)), gauge(10)])],
       anim="monk_stance", requires="monk/palm_strike")
passive(J, "allied_fists", "soft", 1, "仲間の拳",
        "肩を並べて戦う仲間がいると、体が軽くなる。まわりに近接で戦う仲間がいると、素早さが上がる。", "ally_fist", (5, 3), radius=8,
        requires="monk/palm_strike")
active(J, "ki_share", "soft", 2, 0, "気功・分け与え",
       "自分の気を手のひらに集め、仲間に分け与える。気を30使って仲間を癒し、しばらく会心を上げる（気が30以上ないと使えない）。",
       mp=10, cd=15, gauge_cost=30, link="support", delivery=d_target(16, allies=True, fallback_self=True, smart=True),
       effects=[heal((1.5, 0.3), stat="attack"), buff("crit_up", 8, 10)], anim="monk_ki_give",
       requires="monk/flowing_stance")
active(J, "shrink_step", "soft", 2, 1, "縮地",
       "地を縮めるような一歩で、敵の背後へ回り込み、打ちこむ。",
       mp=10, cd=9, delivery=d_behind(10), effects=[dmg("attack", (1.15, 0.2))], tags=["fist", "move"],
       anim="monk_step", requires="monk/flowing_stance")
passive(J, "receiving_art", "soft", 2, "受けの心得",
        "受けることは、打つことの始まり。受け流しからの反撃のダメージが上がり、反撃すると気がたまる。", "counter_mastery",
        (15, 8), requires="monk/allied_fists")
active(J, "ki_bullet", "soft", 3, 0, "気弾",
       "練った気を掌から撃ち出す。離れた敵にも連撃をつなげられる。",
       mp=12, cd=6, delivery=d_projectile(20, speed=1.6, kind="ki", radius=0.5),
       effects=[dmg("attack", (1.6, 0.3)), gauge(4)], tags=["ki"], combo="fist", anim="monk_push",
       requires="monk/ki_share")
active(J, "turning_throw", "soft", 3, 1, "転身投げ",
       "敵の勢いを受け止め、体を回して背中の後ろへ投げ飛ばす（ボスは投げられない）。",
       mp=12, cd=10, delivery=MELEE, effects=[dmg("attack", (1.5, 0.25)), throw(1.0), stagger(1.2)], tags=["fist"],
       anim="monk_throw", requires="monk/shrink_step")
passive(J, "soft_way", "soft", 3, "柔の理", "力に力で逆らわない。回避が上がり、かわすたびに気がたまる。", "soft_way", (5, 2.5),
        requires="monk/receiving_art")
active(J, "ki_vortex", "soft", 4, 0, "気の渦",
       "気の渦を起こし、まわりの敵を自分のそばへ引き寄せて打つ。引き寄せられた敵は足が鈍る。",
       mp=16, cd=14, delivery=d_around((6, 0.5)), effects=[pull(1.0, 1.5), dmg("attack", (1.15, 0.2)), slow(2, 2)],
       tags=["ki"], anim="monk_vortex", requires="monk/ki_bullet")
passive(J, "calm_breath", "soft", 4, "静の呼吸",
        "呼吸を整え、気で体を満たす。戦いの間、気が50以上あると、毎秒HPが少しずつ戻る。", "calm_breath", (0.5, 0.25),
        requires="monk/soft_way")
active(J, "inch_punch", "soft", 5, 0, "寸勁",
       "拳を敵に当てたまま、一寸の間合いから気を打ちこむ。打った後、しばらく自分を気の膜が包む。",
       mp=18, cd=12, link="finisher", delivery=d_target(3.5),
       effects=[dmg("attack", (2.3, 0.35)), dict(barrier((1.0, 0.2), 6, stat="attack"), self=True)], tags=["fist"],
       anim="monk_inch", requires="monk/ki_vortex")
passive(J, "reading_flow", "soft", 5, "流れを読む",
        "相手の流れを読みきる。受け流しやかわした後3秒は、次の拳の技が同じ技でも連撃をつなぎ、ダメージも上がる。", "read_flow",
        (10, 5), requires="monk/calm_breath")
ultimate(J, "heaven_earth", "soft", "天地流転",
         "拳聖の奥義。天と地の流れに身をゆだね、8秒の間、どの向きからの攻撃も受け流して打ち返す。打ち返すたびに連撃が1つ進み、その間は締めても連撃が消えない（前と違う拳の技を使うたびに、締めになる）。",
         mp=45, cd=100, delivery=d_self(),
         effects=[buff("parry", 8, counters=99, all_directions=1,
                       on_success=[dmg("attack", 1.4), gauge(10), {"type": "combo_step"}]),
                  buff("endless_flow", 8)],
         requires="monk/flowing_stance", anim="monk_heaven")

# ================================================================ 11月24日に足したスキル（スキルツリーの作り直し）
# ご指示「モンクだと回復できるパンチや、パッシブとは別で一定時間火力上げる自身のバフ」
active(J, "kaisei_fist", "soft", 1, 3, "回生拳",
       "気を巡らせた拳で打ち、打った手応えをそのまま命に変える。与えたダメージの一部だけHPが戻る。",
       mp=10, cd=6, delivery=MELEE, effects=[dmg("attack", (1.5, 0.25), lifesteal=(30, 5))], tags=["fist"],
       combo="fist", anim="monk_palm", requires="monk/palm_strike")
active(J, "kien", "hard", 2, 3, "気炎",
       "腹の底の気を燃やし、しばらく自分の与えるダメージを上げる。使うと気が20たまる。",
       mp=16, cd=40, cdpr=-2, delivery=d_self(), effects=[buff("power_up", (10, 1), (15, 4)), gauge(20)], anim="monk_stance",
       requires="monk/spin_kick")
active(J, "air_palm", "soft", 2, 3, "空掌",
       "離れた敵へ、掌から気の塊を撃ち出す。当たった敵を大きく押し返す。",
       mp=10, cd=6, delivery=d_projectile(14, speed=1.6, kind="ki"), effects=[dmg("attack", (1.25, 0.2)), kb(1.0)], tags=["fist"],
       combo="fist", anim="monk_push", requires="monk/flowing_stance")
active(J, "chain_kicks", "hard", 3, 3, "連環脚",
       "回りながら三度蹴り、まわりの敵をまとめて打つ。",
       mp=16, cd=10, delivery=d_around(3.5), effects=[dmg("attack", (0.75, 0.12), hits=3, interval=4), kb(0.3)], tags=["kick"],
       anim="monk_kick", requires="monk/hakkei")
active(J, "back_strike", "hard", 4, 3, "背当て",
       "踏み込みざまに背中ごとぶつかり、敵を大きく吹き飛ばしてよろめかせる。",
       mp=22, cd=14, cdpr=-0.5, link="finisher", delivery=d_dash(4, 1.6), effects=[dmg("attack", (2.55, 0.35)), stagger(1.0), kb(1.4)],
       tags=["fist"], anim="monk_dash_punch", requires="monk/rising_dragon")

# ================================================================ 11月25日に足したパッシブ（近接職の守り）
# ご指示「近接職がボス戦でのダメージ受けすぎてすぐに倒れてしまう。回復系のスキルや防御力を上げるなどで対策をする」【補完】
passive(J, "adamant_body", "hard", 1, "金剛身",
        "気を体の表に張りめぐらせ、打たれても崩れない。受けるダメージが減り、気が満ちているほど、さらに減る。", "adamant_body", (6, 2),
        col=3)


# ================================================================ 12月13日：Lv100までのスキル（ご判断「1職業あたり約14」）【補完】
# ---- 剛（Lv32・Lv44・Lv66・Lv82）
active(J, "rending_fist", "hard", 6, 3, "剛拳・烈破",
       "腰を落として放つ重い正拳。守りを砕く。",
       mp=22, cd=10, delivery=MELEE, effects=[dmg("attack", (2.4, 0.35)), armor_break(5)], anim="monk_heavy",
       sound="amemaru:skill.monk.hakkei", requires="monk/thunder_fist")
active(J, "whirl_fist", "hard", 8, 1, "旋風拳",
       "体を独楽のように回し、まわりの敵へ拳を四度打ちこむ。少し押し返す。",
       mp=26, cd=12, delivery=d_around((4, 0.5)), effects=[dmg("attack", (0.7, 0.1), hits=4, interval=4), kb(0.3)], anim="monk_kick",
       sound="amemaru:skill.monk.chain_kicks", requires="monk/rending_fist")
active(J, "adamant_crush", "hard", 10, 3, "金剛・破砕",
       "金剛の体ごと跳び、拳で大地を砕く。まわりの敵を打ち上げ、よろめかせる。",
       mp=38, cd=22, delivery=d_leap(12, (4.5, 0.5)), effects=[dmg("attack", (3.8, 0.5)), stagger(1.8), launch(0.5)], anim="monk_slam",
       sound="amemaru:skill.monk.mountain_breaker", impact_sound="amemaru:skill.monk.mountain_breaker_impact",
       requires="monk/whirl_fist")
active(J, "overlord_fists", "hard", 12, 1, "百烈覇王拳",
       "覇王の拳を、目にも止まらぬ速さで十二度打ちこむ。最後によろめかせる。",
       mp=46, cd=26, link="finisher", delivery=MELEE, effects=[dmg("attack", (0.55, 0.08), hits=12, interval=2), stagger(1.0)],
       anim="monk_hundred", sound="amemaru:skill.monk.hundred_fists", requires="monk/adamant_crush")
# ---- 柔（Lv38・Lv50・Lv74・Lv90）
active(J, "flowing_palm", "soft", 7, 1, "流水掌",
       "水の流れのような掌打。敵を押し返し、与えたダメージの一部だけHPが戻る。",
       mp=20, cd=9, delivery=MELEE, effects=[dmg("attack", (1.8, 0.25), lifesteal=15), kb(0.6)], anim="monk_palm",
       sound="amemaru:skill.monk.palm_strike", requires="monk/inch_punch")
active(J, "ki_shield", "soft", 9, 3, "気の盾",
       "気を練って、体のまわりに盾を張る（8秒）。気が25たまる。",
       mp=24, cd=24, delivery=d_self(), effects=[barrier((2.2, 0.35), 8, stat="attack"), gauge(25)], anim="monk_stance",
       sound="amemaru:skill.monk.flowing_stance", requires="monk/flowing_palm")
active(J, "sky_kick", "soft", 11, 3, "天翔脚",
       "天を翔けるように跳び蹴る。通り道の敵を打ち上げる。",
       mp=36, cd=16, delivery=d_dash((9, 1), 1.6), effects=[dmg("attack", (3.4, 0.45)), launch(0.6)], anim="monk_rush",
       sound="amemaru:skill.monk.back_strike", requires="monk/ki_shield")
active(J, "selfless_state", "soft", 13, 1, "無我の境地",
       "我を忘れ、ただ流れに身をまかせる。しばらく与えるダメージ・素早さが大きく上がり、受けるダメージが減る。",
       mp=44, cd=60, delivery=d_self(),
       effects=[buff("power_up", (10, 1), (25, 4)), buff("haste", (10, 1), (20, 3)), buff("protect", (10, 1), (15, 3))],
       anim="monk_heaven", sound="amemaru:skill.monk.heaven_earth", requires="monk/sky_kick")
# ---- パッシブ（剛 Lv35・Lv55・Lv80／柔 Lv45・Lv70・Lv95）
passive(J, "steel_fist", "hard", 6, "鋼の拳", "鍛えた拳は、鋼より固い。攻撃が上がる。", "might", (5, 2.5), col=1,
        requires="monk/finishing_blow")
passive(J, "hard_peak", "hard", 8, "剛の極み", "剛の拳を極めた。剛の流派のスキルのダメージが上がる。", "school_mastery", (8, 3), col=3,
        requires="monk/steel_fist")
passive(J, "destruction", "hard", 10, "破壊の極意", "砕くべき一点を知っている。会心ダメージが上がる。", "lethality", (10, 4),
        requires="monk/hard_peak")
passive(J, "supple_body", "soft", 7, "柔の身", "しなやかな体は、打たれても折れない。防御が上がる。", "toughness", (6, 3), col=3,
        requires="monk/reading_flow")
passive(J, "heaven_breath", "soft", 9, "天地の呼吸", "天と地の気を、ひと息で巡らせる。最大HPが上がる。", "vitality", (8, 3), col=1,
        requires="monk/supple_body")
passive(J, "fist_saint", "soft", 11, "拳聖", "拳の道の果てにいる者。ボスに与えるダメージが上がる。", "boss_slayer", (8, 3),
        requires="monk/heaven_breath")

# 12月13日：足したスキルの演出（今ある演出を使う）
use_fx({"monk/rending_fist": "monk_hakkei", "monk/whirl_fist": "monk_spin_kick", "monk/adamant_crush": "monk_mountain_breaker",
        "monk/overlord_fists": "monk_hundred_bond", "monk/flowing_palm": "monk_palm_strike", "monk/ki_shield": "monk_flowing_stance",
        "monk/sky_kick": "monk_collapsing_fist", "monk/selfless_state": "monk_heaven_earth"})
