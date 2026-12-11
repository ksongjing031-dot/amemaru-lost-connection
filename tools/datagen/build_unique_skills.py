"""ユニーク武器の固有スキルを書き出す（11月28日）。

  python3 -I tools/datagen/build_unique_skills.py

11月28日のご指示：「ユニーク武器や装備には特殊効果や特殊スキルをつけましょう」
決め方【補完】：
  - 祈願（ガチャ）の★5のユニーク武器（16本。9階の1本は11月29日、10階の1本は11月30日、11〜15階の1本は12月1日、16階の1本は12月6日、17〜19階の1本は12月7日）に、1つずつ「固有スキル」をつける。その武器を手に持っているときだけ、
    固有スキルのキー（初期値：Y）で使える。スキルツリーにも段階にも入らない（武器そのものの技）
  - 強さは、職業のスキル（2〜3倍・クールダウン5〜20秒）と奥義（6〜7倍・90秒）のあいだ。3〜4倍の力と、武器の階の
    ボスの記憶にちなんだ働き（打ち上げ・根・水・聖歌・誓環・凍結・写し身・波紋・氷槍・記憶の灯・炉心の火走り・結びの双打・全頁照合・同心の環・七星結び・見送りの風・花吹雪・誓痕の構え・八路の灯し）。クールダウンは35〜50秒
  - 色は、その階の祈願の色（tools/datagen/build_gacha.py の BANNERS）。演出は client/UniqueSkillFx.java
  - 詠唱と溜めはない（押した瞬間に出る）。武器の特殊効果（今までのもの）は、そのまま残す

書き出すもの：data/amemaru/amemaru/unique_skills/<武器>.json
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru", "unique_skills")

SKILLS = [
    {
        "item": "amemaru:earth_horn_greatsword",
        "name": "角鳴りの地裂き",
        "description": "大剣を地に突き立てると、草原の主の角が目の前の地面を一直線に突き破って立ち上がる。角に貫かれた敵は打ち上げられ、"
                       "しばらくよろめく。",
        "color": "#E2B65A",
        "cost": {"mp": 26},
        "cooldown": 40,
        "delivery": {"type": "line", "flat": True, "range": 9, "width": 2.4},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 3.2},
            {"type": "launch", "strength": 0.6},
            {"type": "status", "effect": "amemaru:stagger", "duration": 1.5},
        ],
        "animation": "knight_earth_split",
        "sound": "amemaru:skill.knight.heavy_slash",
        "fx": "unique_earth_horn",
    },
    {
        "item": "amemaru:millennium_tree_staff",
        "name": "千年樹の芽吹き",
        "description": "杖の種を狙った地へ放つ。種は根を張って敵の足をからめ取り、千年樹の花が開く。花が咲いている間、中の敵は"
                       "少しずつ傷つき、中の仲間は少しずつ癒える。",
        "color": "#7ED957",
        "cost": {"mp": 40},
        "cooldown": 45,
        "delivery": {"type": "point", "range": 20, "radius": 4.5, "impact_delay": 0.3},
        "effects": [
            {"type": "damage", "stat": "magic", "coefficient": 1.6},
            {"type": "root", "duration": 2.5},
            {"type": "zone", "radius": 4.5, "duration": 6, "interval": 1.0, "effects": [
                {"type": "damage", "stat": "magic", "coefficient": 0.25},
                {"type": "heal", "to": "allies", "stat": "magic", "coefficient": 0.2},
            ]},
        ],
        "animation": "wizard_frost_circle",
        "sound": "amemaru:skill.wizard.frost_circle",
        "fx": "unique_millennium",
    },
    {
        "item": "amemaru:tide_chime_bow",
        "name": "大水門の一矢",
        "description": "握りの水門を開き、水をまとった一矢を放つ。当たった所で大水門が開いたように水があふれ、まわりの敵を"
                       "押し流す。防御を3割無視する。",
        "color": "#4FB6F0",
        "cost": {"mp": 24},
        "cooldown": 35,
        "delivery": {"type": "projectile", "kind": "arrow", "range": 36, "speed": 2.6, "radius": 0.5, "explode": 3.5},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 3.0, "pierce": 30},
            {"type": "knockback", "strength": 0.9},
            {"type": "status", "effect": "amemaru:stagger", "duration": 1.0},
        ],
        "tags": ["arrow"],
        "animation": "archer_heavy",
        "sound": "amemaru:skill.archer.piercing_shot",
        "fx": "unique_tide_chime",
    },
    {
        "item": "amemaru:hymn_great_bell",
        "name": "終わらぬ聖歌",
        "description": "神殿で最後まで鳴っていた大鈴を三度鳴らす。聖歌の波が届いた仲間（自分も）を癒し、障壁で包み、しばらく"
                       "与えるダメージを上げる。",
        "color": "#F2C94C",
        "cost": {"mp": 45},
        "cooldown": 50,
        "delivery": {"type": "around", "radius": 9, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "heal", "stat": "magic", "coefficient": 1.8},
            {"type": "barrier", "stat": "magic", "coefficient": 1.2, "duration": 8},
            {"type": "buff", "buff": "power_up", "duration": 10, "value": 12},
        ],
        "animation": "healer_great_call",
        "sound": "amemaru:skill.healer.great_call",
        "fx": "unique_hymn_bell",
    },
    {
        "item": "amemaru:jade_oath_sword",
        "name": "翠環の誓い",
        "description": "古代守護者の誓いの環を、足もとに広げる。環の中の仲間（自分も）は障壁に包まれ、受けるダメージが減る。"
                       "環の中の敵は、こちらから目を離せなくなる。",
        "color": "#4FCC9E",
        "cost": {"mp": 30},
        "cooldown": 45,
        "delivery": {"type": "around", "radius": 6, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "barrier", "stat": "defense", "coefficient": 4.0, "duration": 6},
            {"type": "zone", "radius": 6, "duration": 6, "interval": 0.5, "effects": [
                {"type": "taunt", "duration": 1.5},
                {"type": "buff", "to": "allies", "buff": "ward", "duration": 1.0, "value": 20},
            ]},
        ],
        "animation": "knight_oath_circle",
        "sound": "amemaru:skill.knight.oath_circle",
        "fx": "unique_jade_oath",
    },
    {
        "item": "amemaru:snowlight_fists",
        "name": "雪灯の百裂拳",
        "description": "暖炉の火を閉じこめた拳で、前の敵へ六度打ちこむ。最後の一撃で雪が舞い、打たれた敵は凍りつく。",
        "color": "#BFEFFF",
        "cost": {"mp": 24},
        "cooldown": 40,
        "delivery": {"type": "cone", "radius": 4.5, "angle": 80},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 0.6, "hits": 6, "hit_interval": 3},
            {"type": "chill", "stacks": 5, "duration": 5, "freeze": 2},
        ],
        "tags": ["fist"],
        "animation": "monk_hundred",
        "sound": "amemaru:skill.monk.jab_combo",
        "fx": "unique_snowlight",
    },
    {
        "item": "amemaru:mirror_moon_daggers",
        "name": "鏡月の写し身",
        "description": "鏡に映った自分と入れ替わるように、狙った敵の背後へ移り、三色の刃で三度斬る。斬った敵には標が残り、"
                       "しばらくプレイヤーから受けるダメージが上がる。",
        "color": "#C9A8FF",
        "cost": {"mp": 22},
        "cooldown": 35,
        "delivery": {"type": "behind", "range": 14},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 1.3, "hits": 3, "hit_interval": 4, "backstab": 1.4},
            {"type": "mark", "value": 15, "duration": 8},
        ],
        "tags": ["blade", "move"],
        "animation": "rogue_cross",
        "sound": "amemaru:skill.rogue.shadow_strike",
        "fx": "unique_mirror_moon",
    },
    {
        "item": "amemaru:still_lake_pearl_staff",
        "name": "静湖の大波紋",
        "description": "杖の真珠を狙った地に落とす。静かな湖に落ちた真珠のように、三重の波紋が広がって敵を打ち、敵の攻撃を"
                       "しばらく弱める。",
        "color": "#A8F7FF",
        "cost": {"mp": 50},
        "cooldown": 45,
        "delivery": {"type": "point", "range": 24, "radius": 6, "impact_delay": 0.5},
        "effects": [
            {"type": "damage", "stat": "magic", "coefficient": 3.4},
            {"type": "weaken", "value": 20, "duration": 6},
            {"type": "knockback", "strength": 0.5},
        ],
        "animation": "wizard_star_burst",
        "sound": "amemaru:skill.wizard.star_burst",
        "impact_sound": "amemaru:skill.wizard.meteor_impact",
        "fx": "unique_still_lake",
    },
    {
        # 11月29日【補完】：9階の祈願の★5。氷の近衛長の槍の突きと、氷槍の列（足もとから近い順に突き上がる）にちなむ
        "item": "amemaru:silver_crown_bow",
        "name": "近衛の氷槍",
        "description": "弦に冠の霜を集めて放つと、矢が近衛の氷槍に変わって一直線に突き進む。線の上の敵をすべて貫いて守りを砕き、"
                       "少し遅れて、氷槍の列が足もとから突き上がる。",
        "color": "#9DB4F2",
        "cost": {"mp": 28},
        "cooldown": 40,
        "delivery": {"type": "line", "range": 24, "width": 2.2},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 2.0, "pierce": 25},
            {"type": "status", "effect": "amemaru:armor_break", "duration": 6},
            {"type": "damage", "stat": "attack", "coefficient": 1.4, "delay": 12},
        ],
        "tags": ["arrow"],
        "animation": "archer_star_release",
        "sound": "amemaru:skill.archer.sky_piercer",
        "fx": "unique_silver_crown",
    },
    {
        # 11月30日【補完】：10階の祈願の★5。女王の玉座の間の「記憶の灯」（仲間が集まってともす灯）と、凍った記憶が解けて
        # 名前が戻ること（10日目）にちなむ。忘却などのロスト状態もほどく
        "item": "amemaru:never_forget_bell",
        "name": "忘れじの灯",
        "description": "鈴を鳴らすと、まわりの仲間（自分も）の胸に記憶の灯がともる。仲間を癒し、悪い状態とロスト状態をすべてほどき、"
                       "障壁で包む。灯はしばらく残り、少しずつ癒しつづける。",
        "color": "#E2B8F2",
        "cost": {"mp": 48},
        "cooldown": 50,
        "delivery": {"type": "around", "radius": 10, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "heal", "stat": "magic", "coefficient": 1.6},
            {"type": "cleanse", "count": 0},
            {"type": "barrier", "stat": "magic", "coefficient": 1.0, "duration": 8},
            {"type": "regen", "stat": "magic", "coefficient": 0.15, "duration": 8},
        ],
        "animation": "healer_lantern",
        "sound": "amemaru:skill.healer.purifying_chime",
        "fx": "unique_never_forget",
    },
    {
        # 12月1日【補完】：11階の祈願の★5。掘削機兵の大掘進（一直線に掘り進む）と、坑道の線路を走る荷車にちなむ。
        # 炉心の熱で守りを溶かす（刃の当たりは防御の30%を無視し、守りを砕く）
        "item": "amemaru:core_fire_daggers",
        "name": "炉心の火走り",
        "description": "双刃を交差させて振り抜くと、刃の炉心から溶けた鉄が、線路のように一直線に地を走る。線の上の敵をすべて三度斬って"
                       "守りを溶かし、少し遅れて、線にそって火の粉が爆ぜる。",
        "color": "#F28C38",
        "cost": {"mp": 26},
        "cooldown": 40,
        "delivery": {"type": "line", "flat": True, "range": 12, "width": 2.4},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 0.95, "hits": 3, "hit_interval": 3, "pierce": 30},
            {"type": "status", "effect": "amemaru:armor_break", "duration": 6},
            {"type": "damage", "stat": "attack", "coefficient": 1.0, "delay": 14},
        ],
        "tags": ["blade"],
        "animation": "rogue_cross",
        "sound": "amemaru:skill.rogue.phantom_blades",
        "fx": "unique_core_fire",
    },
    {
        # 12月1日【補完】：12階の祈願の★5。炉心の巨人の「双打」（ふたりが1秒のうちに炉心を打つと、炉心にひびが入る）と、
        # 結びの炉の「二人打ち」にちなむ。左右の拳を同時に打ちこむ（2つの当たり）・鎧にひびを入れ（防御崩し）・よろめかせ、
        # 少し遅れて、拳の跡から二つの炉の火が噴き上がる。仲間の起点の技のあとに当てると、連携の追撃になる（link：finisher）
        "item": "amemaru:twin_forge_fists",
        "name": "結びの双打",
        "description": "甲の上の二つの炉の火を両の拳に移し、前へ踏みこんで、左右の拳を同時に打ちこむ。打たれた敵の鎧にはひびが入り、"
                       "少し遅れて、拳の跡から青と赤の二つの炉の火が噴き上がる。仲間の起点の技のあとに当てると、連携の追撃になる。",
        "color": "#E85A3C",
        "cost": {"mp": 26},
        "cooldown": 40,
        "link": "finisher",
        "delivery": {"type": "dash", "distance": 5, "width": 1.8},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 1.4, "hits": 2, "hit_interval": 2},
            {"type": "status", "effect": "amemaru:armor_break", "duration": 6},
            {"type": "status", "effect": "amemaru:stagger", "duration": 1.2},
            {"type": "damage", "stat": "attack", "coefficient": 1.0, "delay": 12},
        ],
        "tags": ["fist"],
        "animation": "monk_dash_punch",
        "sound": "amemaru:skill.monk.back_strike",
        "fx": "unique_twin_forge",
    },
    {
        # 12月1日【補完】：13階の祈願の★5。記録管理機の「索引の雨」（みんなの足もとに降る索引の札）と「不要な記録の印」（削除の光）
        # を、持ち主の側へ写した。狙った地に千の頁の光の札を4度降らせて打ち、打たれた敵に「照合の印」（標。プレイヤーから受ける
        # ダメージ +12%）を残す。3.2倍の力（0.8 × 4）
        "item": "amemaru:index_ring_tome",
        "name": "全頁照合",
        "description": "魔導書の千の頁を光の札にして舞い上げ、狙った地へ四度ふりそそがせる。札に打たれた敵には照合の印が残り、"
                       "しばらくプレイヤーから受けるダメージが上がる。",
        "color": "#7EC8FF",
        "cost": {"mp": 46},
        "cooldown": 45,
        "delivery": {"type": "point", "range": 22, "radius": 5, "impact_delay": 0.6},
        "effects": [
            {"type": "damage", "stat": "magic", "coefficient": 0.8, "hits": 4, "hit_interval": 4},
            {"type": "mark", "value": 12, "duration": 8},
        ],
        "animation": "wizard_star_burst",
        "sound": "amemaru:skill.wizard.star_burst",
        "impact_sound": "amemaru:skill.wizard.meteor_impact",
        "fx": "unique_index_rain",
    },
    {
        # 12月1日【補完】：14階の祈願の★5。同期体の集合の胸で回っていた、三つの重なる輪（同期の核）にちなむ。14階の実験は
        # 「全員が全員の痛みを感じる」ことだったが、ここでは持ち主が選んで、そばの仲間の痛みを少し引き受ける（盾結びと同じ
        # 働き）。仲間を障壁で包み、悪い状態をひとつほどく。三つの輪は持ち主についてまわり、近くの敵を打って、その攻撃を弱める。
        # 5階の翠晶の誓剣の「翠環の誓い」（環の中の敵をこちらへ向かせる・守り）、鉄の誓約（まわりの仲間との盾結び）とは、ついてまわる輪で敵を
        # 打ち、弱めるところが違う
        "item": "amemaru:concentric_greatsword",
        "name": "同心の環",
        "description": "大剣を地に突き立てると、鍔の三つの輪が広がり、まわりの仲間（自分も）と心をそろえる。仲間を障壁で包み、悪い状態を"
                       "ひとつほどき、しばらく仲間の受けるダメージの一部を代わりに受ける。輪は自分についてまわり、近くの敵を打って、"
                       "その攻撃を弱める。",
        "color": "#6EDCCB",
        "cost": {"mp": 36},
        "cooldown": 50,
        "delivery": {"type": "around", "radius": 8, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "barrier", "stat": "defense", "coefficient": 3.0, "duration": 8},
            {"type": "cleanse", "count": 1},
            {"type": "shield_bond", "duration": 8, "share": 25},
            {"type": "zone", "radius": 6, "duration": 8, "interval": 1.0, "follow": True, "effects": [
                {"type": "damage", "stat": "attack", "coefficient": 0.45},
                {"type": "weaken", "value": 15, "duration": 1.5},
            ]},
        ],
        "animation": "knight_unfallen_castle",
        "sound": "amemaru:skill.knight.unfallen_castle",
        "fx": "unique_concentric",
    },
    {
        # 12月1日【補完】：15階の祈願の★5。主観測機のレンズの奥で順にまたたいていた七つの光と、観測所の星空の窓（観測記録7枚）にちなむ。
        # 15日目から「結び手」と呼ばれるように、矢が敵から敵へ跳んで、七つの星を光の糸で結ぶ（跳ね矢と同じ「つなぎ」の届け方）。
        # 結ばれた敵には星の印（しばらく、みんなの攻撃で受けるダメージが上がる）と、短い足止め。3階の潮鳴りの弓・9階の銀冠の王弓
        # （狙った先へ一直線）とは、敵から敵へ跳んで結ぶところが違う
        "item": "amemaru:star_tie_bow",
        "name": "七星結び",
        "description": "弦を鳴らして光の矢を放つと、矢は敵から敵へ跳び、七つの星を光の糸で結ぶ。結ばれた敵はしばらく足が止まり、"
                       "プレイヤーから受けるダメージが上がる。",
        "color": "#E8EEF8",
        "cost": {"mp": 32},
        "cooldown": 40,
        "delivery": {"type": "chain", "range": 28, "jumps": 6, "jump_range": 9, "falloff": 0.95},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 1.8},
            {"type": "root", "duration": 1.5},
            {"type": "mark", "value": 10, "duration": 8},
        ],
        "tags": ["arrow"],
        "animation": "archer_star_release",
        "sound": "amemaru:skill.archer.sky_piercer",
        "fx": "unique_star_tie",
    },
    {
        # 12月6日【補完】：16階の祈願の★5。風見の島の金の風見と、0-A 16階の「誰かが残って橋を支え、仲間を先へ送る」にちなむ。
        # 風見がまわって追い風を呼び、まわりの仲間（自分も）を癒して、背を押し（足が速くなる）、倒れるほどの攻撃を一度だけ風が
        # 受け止める（身代わりの鈴と同じ働き。ヒーラーの「身代わりの鈴」は狙った1人に20秒、こちらはまわりのみなに10秒）。
        # 4階の聖歌の大鈴（障壁と力）・10階の忘れじの鈴杖（悪い状態をほどく灯）とは、足と、倒れさせない守りのところが違う
        "item": "amemaru:weathervane_bell",
        "name": "見送りの風",
        "description": "鈴杖を高く掲げると、金の風見がまわり、まわりの仲間（自分も）の背に追い風が吹く。仲間を癒し、しばらく足を"
                       "速くする。風が吹いている間に倒れるほどの攻撃を受けると、風が一度だけ受け止める（HPが4割戻る）。",
        "color": "#F5E3A3",
        "cost": {"mp": 46},
        "cooldown": 50,
        "delivery": {"type": "around", "radius": 10, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "heal", "stat": "magic", "coefficient": 1.4},
            {"type": "buff", "buff": "guardian", "duration": 10, "value": 40},
            {"type": "buff", "buff": "haste", "duration": 6, "value": 20},
        ],
        "animation": "healer_raise",
        "sound": "amemaru:skill.healer.swift_prayer",
        "fx": "unique_weathervane",
    },
    {
        # 12月7日【補完】：17階の祈願の★5。ハナモリの花嵐（第2段階のはじまりの、帽子の花が満開になる嵐）と、刈られた花が助け合いで
        # また咲く円庭の決まりにちなむ。双刃で身をひるがえして、まわりの敵を花びらの刃で四度斬り、花吹雪が6秒、持ち主について舞う。
        # 花吹雪の中の敵は花びらで少しずつ斬られ、中の仲間（自分も）は、与えるダメージが上がる（ほかのプレイヤーを強めると、
        # 助け合いになり、武器の「返り花」も咲く）。7階の鏡月の写し身（背後へ移る）・11階の炉心の火走り（一直線）とは、まわりの
        # 渦と、仲間を強める花吹雪のところが違う
        "item": "amemaru:rebloom_daggers",
        "name": "花吹雪",
        "description": "双刃を交差させて身をひるがえすと、刈られた花びらが嵐になって舞う。まわりの敵を花びらの刃で四度斬り、"
                       "花吹雪がしばらく持ち主について舞う。花吹雪の中の敵は少しずつ斬られ、中の仲間（自分も）は、与えるダメージが上がる。",
        "color": "#F2A7C8",
        "cost": {"mp": 34},
        "cooldown": 45,
        "delivery": {"type": "around", "radius": 5, "affects": "enemies"},
        "effects": [
            {"type": "damage", "stat": "attack", "coefficient": 0.75, "hits": 4, "hit_interval": 3},
            {"type": "zone", "radius": 5, "duration": 6, "interval": 1.0, "follow": True, "effects": [
                {"type": "damage", "stat": "attack", "coefficient": 0.2},
                {"type": "buff", "to": "allies", "buff": "power_up", "duration": 1.5, "value": 10},
            ]},
        ],
        "tags": ["blade"],
        "animation": "rogue_spin",
        "sound": "amemaru:skill.rogue.shadow_dance",
        "fx": "unique_rebloom",
    },
    {
        # 12月7日【補完】：18階の祈願の★5。誓いの碑の誓いの文「我らはつながる。傷つくことを、知りながら」にちなむ。拳を胸の前で
        # 合わせて構えると、手の甲の碑に金の文字が灯り、まわりの仲間（自分も）と誓いを結ぶ。しばらく仲間の受けるダメージの一部を
        # 代わりに受け（盾結びと同じ働き）、構えの輪の中の敵は、こちらから目を離せなくなり、金の拳圧で打たれる。代わりに受けた傷は
        # 武器の「誓痕」に数えるので、構えている間ほど、拳が重くなる。5階の翠晶の誓剣の「翠環の誓い」（障壁と守り）・14階の
        # 同心の大剣の「同心の環」（障壁・ほどき・弱める輪）とは、障壁を張らず、傷を受けて拳に乗せるところが違う
        "item": "amemaru:oath_scar_fists",
        "name": "誓痕の構え",
        "description": "拳を胸の前で合わせて構えると、手の甲の碑に金の文字が灯る。まわりの仲間（自分も）と誓いを結び、しばらく"
                       "仲間の受けるダメージの一部を代わりに受ける。構えの輪の中の敵は、こちらから目を離せなくなり、金の拳圧で打たれる。",
        "color": "#FFF4D6",
        "cost": {"mp": 32},
        "cooldown": 50,
        "delivery": {"type": "around", "radius": 7, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "shield_bond", "duration": 8, "share": 30},
            {"type": "zone", "radius": 5, "duration": 8, "interval": 1.0, "follow": True, "effects": [
                {"type": "taunt", "duration": 1.5},
                {"type": "damage", "stat": "attack", "coefficient": 0.3},
            ]},
        ],
        "tags": ["fist"],
        "animation": "monk_stance",
        "sound": "amemaru:skill.monk.hakkei",
        "fx": "unique_oath_scar",
    },
    {
        # 12月7日【補完】：19階の祈願の★5。0-A 19階の「循環路の再接続。光の糸を運んで暗い循環路をつなぐ」と、循環路の守り霊
        # （光の糸を運ぶ人を守り、断ちの刃を受け止める）にちなむ。魔導書をひらくと、足もとに八つの路の盤が広がり、外の環から中の
        # 結節へ、八つの路がひとつずつ灯る。灯るたびに、まわりの敵が光に打たれる（八度。魔力の0.4倍×8）。灯った路は8秒、
        # 持ち主についてまわり、2秒ごとに中の敵を打ち、中の仲間（自分も）の悪い状態（断線など）をひとつほどく。13階の
        # 「全頁照合」（狙った地へふりそそぐ札と照合の印）・8階の「三重の波紋」とは、まわりを順に打つ八つの路と、ついてまわって
        # 仲間の悪い状態をほどく盤のところが違う
        "item": "amemaru:eight_path_tome",
        "name": "八路の灯し",
        "description": "魔導書をひらくと、足もとに八つの路の盤が広がり、外の環から中の結節へ、路がひとつずつ灯る。灯るたびに、"
                       "まわりの敵が光に打たれる。灯った路はしばらく持ち主についてまわり、中の敵を打ち、中の仲間（自分も）の悪い状態を"
                       "ひとつずつほどく。",
        "color": "#7F8CF8",
        "cost": {"mp": 44},
        "cooldown": 50,
        "delivery": {"type": "around", "radius": 8, "affects": "enemies"},
        "effects": [
            {"type": "damage", "stat": "magic", "coefficient": 0.4, "hits": 8, "hit_interval": 2},
            {"type": "zone", "radius": 6, "duration": 8, "interval": 2.0, "follow": True, "effects": [
                {"type": "damage", "stat": "magic", "coefficient": 0.35},
                {"type": "cleanse", "to": "allies", "count": 1},
            ]},
        ],
        "animation": "wizard_star_burst",
        "sound": "amemaru:skill.wizard.star_burst",
        "fx": "unique_eight_paths",
    },
    {
        # 12月8日【補完】：20階の祈願の★5。0-A 6章のリンク・コア（12の細い環が、それぞれ違う角度・速さで回る。再起動のあとは虹色の
        # 光を放つ）と、エンディングで十二の環がひとつずつ灯ったことにちなむ。誓剣を胸の前に立てると、鍔のコアの球から十二の環が
        # ひとつずつ広がって虹色に灯り、まわりの仲間（自分も）を光の帳で包んで、HPを少し戻す（最大HPの12%）。環は9.6秒、持ち主に
        # ついてまわり、十二度めぐる（0.8秒ごと）。めぐるたびに、中の敵を打って自分へ引きつけ（挑発）、中の仲間（自分も）の受ける
        # ダメージを減らす（誓いの円陣と同じ守り）。14階の「同心の環」（障壁・悪い状態をほどく・仲間の痛みを代わりに受ける・敵を弱める
        # 輪）とは、癒しと、まわりの敵を引きつけて仲間を守る十二の環のところが違う
        "item": "amemaru:rainbow_ring_oath_sword",
        "name": "十二環の誓い",
        "description": "誓剣を胸の前に立てると、鍔のコアの球から十二の環がひとつずつ広がり、虹色に灯る。まわりの仲間（自分も）を"
                       "光の帳で包み、HPを少し戻す。環はしばらく持ち主についてまわり、十二度めぐる。めぐるたびに、中の敵を打って"
                       "自分へ引きつけ、中の仲間（自分も）の受けるダメージを減らす。",
        "color": "#FFC48C",
        "cost": {"mp": 40},
        "cooldown": 55,
        "delivery": {"type": "around", "radius": 10, "affects": "allies", "include_self": True},
        "effects": [
            {"type": "barrier", "stat": "defense", "coefficient": 2.5, "duration": 10},
            {"type": "heal_percent", "percent": 12},
            {"type": "zone", "radius": 6, "duration": 9.6, "interval": 0.8, "follow": True, "effects": [
                {"type": "damage", "stat": "attack", "coefficient": 0.4},
                {"type": "taunt", "duration": 1.5},
                {"type": "buff", "to": "allies", "buff": "ward", "duration": 1.2, "value": 12},
            ]},
        ],
        "animation": "knight_oath_circle",
        "sound": "amemaru:skill.knight.oath_circle",
        "fx": "unique_rainbow_rings",
    },
]


def main():
    os.makedirs(OUT, exist_ok=True)
    for skill in SKILLS:
        name = skill["item"].split(":", 1)[1]
        data = {"_comment": "ユニーク武器の固有スキル（11月28日【補完】。tools/datagen/build_unique_skills.py）"}
        data.update(skill)
        path = os.path.join(OUT, name + ".json")
        with open(path, "w", encoding="utf-8") as fp:
            json.dump(data, fp, ensure_ascii=False, indent=2)
            fp.write("\n")
        print("wrote", os.path.relpath(path, ROOT))


if __name__ == "__main__":
    main()
