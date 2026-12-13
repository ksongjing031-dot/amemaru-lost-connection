"""職業ごとのスキルツリー（星座のような節のつながり）を書き出す（11月24日のご指示「スキルツリー少し改変したいです　ステータスも
スキルツリーで一緒に振る形にして、すべてのスキルが取れるではなくビルドによって変化するように」）。

使い方: python3 tools/datagen/build_skill_trees.py [--render 出力フォルダ]

書き出すもの：
- data/amemaru/amemaru/skill_trees/<職業>.json（節・つながり・位置。サーバーとクライアントが読む）
- --render を付けると、ツリーの見本の絵（<職業>_skill.png・<職業>_passive.png）も描く

12月13日（ご指示「もっとスキルツリーを複雑かつ種類を増やす」「スキルツリーとパッシブツリーを分ける」・ご判断「別々のポイント」
「1職業あたり約14」）：1つの職業に、2つのツリーを書く。節の「tree」が skill か passive。ポイントもツリーごとに別。

スキルツリー（tree が skill。スキルポイントで取る）【補完】：
- まん中に職業の核（core）。左上と右上へ、2つの流派の枝がのびる。流派の最初のスキル（無料）が核のとなり
- アクティブスキルを、段（row 0〜13）ごとに外の輪へ、列（column 3・0・1）ごとの筋に置く。同じ筋の続きの段と、1・3・5段目の
  となりの筋どうしをつなぐ。6段目から先（Lv32〜90）のスキルは、前提のスキル（requires）ともつなぐ（筋の間をジグザグに渡れる）
- 奥義は、流派のまん中の筋（column 0）の先（5段目のスキルとつなぐ。上位職になってから・Lv60）
- 11月30日（改善計画 B-3）：核の下に「型（かた）」の段（ウィザード）。核から型（Lv30・3ポイント。1つだけ）→ 型の技
  （Lv36・Lv42・2ポイント。段ごとに2つから1つ）→ 型の極み（Lv48・4ポイント）。中身は FORMS、効き目は Java の FormService

パッシブツリー（tree が passive。パッシブポイントで取る）【補完】：
- まん中にパッシブの核（pcore）。左上と右上の流派の枝に、パッシブスキルを段（row 1〜11）・列（column 3・2・1）の筋に置く
- 筋の空いた段には、ステータスの小さな節（体力・攻撃・防御・魔力・MP・会心・素早さ）。段と段の間にも数珠のように置く。1つ1ポイント
- 筋の先（11段目）と、まん中の筋の7段目あたりに、大きな節（%で上がる・名前つき）。3・6・9段目では、となりの筋どうしをつなぐ
- 4・7・10段目では、2つの流派の内側の筋を、まん中の大きな節を通る橋でつなぐ。流派をまたぐビルドは、橋を渡って作る
- 核の下（南）に、どの職業にもある「共通の枝」（体力・MP・素早さ・ロスト耐性の大きな節）
節を取るには、となりの節が取れていること（核から道がつながっていること）。
"""
import glob
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
DATA = os.path.join(ROOT, "src/main/resources/data/amemaru/amemaru")
OUT = os.path.join(DATA, "skill_trees")

JOBS = ["knight", "wizard", "healer", "archer", "rogue", "monk"]
# 流派の向き（数学の角度。0が右・90が上）。左の流派・右の流派
SCHOOL_ANGLE = [138.0, 42.0]
# 数珠の節の間（これより長いつながりには、節をはさむ）。流派の間の橋は、間を広くとる
BEAD_STEP = 52.0
BRIDGE_BEAD_STEP = 85.0

# ---------------------------------------------------------------- スキルツリー（12月13日：アクティブ・奥義・型だけ）
# 段の輪の半径（ツリーの単位。画面の倍率1で1ピクセル）：0段目 95、1段ごとに +72（5段目で 455）
SKILL_ROW_BASE = 95.0
SKILL_ROW_STEP = 72.0
# 奥義の置き場所（まん中の筋の先。5段目のスキルの外）
ULTIMATE_RADIUS = 530.0
# 流派の中の筋（外側から：足したスキル・主なアクティブ・2つ目のアクティブ）と、筋の間の角度
SKILL_LANES = [3, 0, 1]
SKILL_LANE_OFFSET = {3: 1.0, 0: 0.0, 1: -1.0}
SKILL_LANE_STEP = 15.0
# 横につなぐ段（流派の中の筋どうし）
RUNG_ROWS = [1, 3, 5]
# 12月13日に足した Lv32〜90 のスキル（6段目から先）：奥義の外の「上の段」。筋は少し内へ寄せ（column 3・1 を ±0.65）、
# 輪は 6段目 605 から1段ごとに +62。前提のスキル（requires）ともつなぐので、2つの筋の間をジグザグに渡れる
LATE_ROW = 6
LATE_ROW_BASE = 605.0
LATE_ROW_STEP = 62.0
LATE_LANE_OFFSET = {3: 0.65, 0: 0.0, 1: -0.65}

# ---------------------------------------------------------------- パッシブツリー（12月13日）
PASSIVE_ROW_BASE = 70.0
PASSIVE_ROW_STEP = 90.0
PASSIVE_LAST_ROW = 11
# 流派の中の筋（外側から column 3・2・1）と、筋の間の角度
PASSIVE_LANES = [3, 2, 1]
PASSIVE_LANE_OFFSET = {3: 1.0, 2: 0.0, 1: -1.0}
PASSIVE_LANE_STEP = 14.0
# 外側・内側の筋が始まる段（その筋のパッシブがもっと前にあれば、そこから）
SIDE_LANE_START = 2
# となりの筋どうしをつなぐ段・2つの流派を橋でつなぐ段
PASSIVE_RUNG_ROWS = [3, 6, 9]
PASSIVE_BRIDGE_ROWS = [4, 7, 10]
# まん中の筋の大きな節（空いていれば、この段。埋まっていれば次の段）
MID_NOTABLE_ROW = 7
# 共通の枝（核の下）：幹の段・2つに分かれる筋の角度・大きな節の段
COMMON_TRUNK_ROWS = [1, 2, 3]
COMMON_ANGLE = 270.0
COMMON_SPLIT = 15.0
COMMON_ROWS = [4, 5, 6, 7, 8]
COMMON_NOTABLE_ROWS = [5, 8]

# ステータスの節の値（段の帯ごと。tools/balance/estimate.py の NODE と同じ）：1〜2段目・3〜4・5〜6・7〜8・9段目から
STAT_VALUES = {"hp": (20, 24, 28, 32, 36), "mp": (10, 12, 14, 16, 18), "attack": (2, 2, 3, 3, 4), "magic": (2, 2, 3, 3, 4),
               "defense": (2, 2, 3, 3, 4), "speed": (1, 1, 2, 2, 2), "crit": (0.8, 1.0, 1.2, 1.4, 1.6)}
# 筋ごとの数珠の並び（順にくり返す）。3・2・1 は筋、rung は横のつなぎ、bridge は流派の間の橋、core は核のまわり、common は共通の枝
BEADS = {
    "knight": {"guardian": {3: ["hp", "defense"], 2: ["defense", "hp"], 1: ["hp", "attack"], "rung": ["hp"]},
               "greatsword": {3: ["attack", "crit"], 2: ["attack", "hp"], 1: ["crit", "attack"], "rung": ["attack"]},
               "bridge": ["hp", "defense", "attack"], "core": ["hp"]},
    "wizard": {"starlight": {3: ["magic", "crit"], 2: ["magic", "mp"], 1: ["crit", "magic"], "rung": ["magic"]},
               "frost": {3: ["magic", "defense"], 2: ["magic", "mp"], 1: ["mp", "magic"], "rung": ["mp"]},
               "bridge": ["mp", "hp", "magic"], "core": ["mp"]},
    "healer": {"healing": {3: ["magic", "mp"], 2: ["magic", "mp"], 1: ["mp", "hp"], "rung": ["mp"]},
               "blessing": {3: ["magic", "crit"], 2: ["defense", "magic"], 1: ["magic", "hp"], "rung": ["hp"]},
               "bridge": ["mp", "hp", "magic"], "core": ["mp"]},
    "archer": {"sniping": {3: ["attack", "crit"], 2: ["attack", "crit"], 1: ["crit", "attack"], "rung": ["attack"]},
               "rapid": {3: ["speed", "attack"], 2: ["attack", "speed"], 1: ["attack", "crit"], "rung": ["speed"]},
               "bridge": ["attack", "hp", "crit"], "core": ["attack"]},
    "rogue": {"shadow": {3: ["speed", "attack"], 2: ["attack", "crit"], 1: ["crit", "speed"], "rung": ["crit"]},
              "venom": {3: ["attack", "mp"], 2: ["attack", "hp"], 1: ["attack", "crit"], "rung": ["attack"]},
              "bridge": ["speed", "attack", "hp"], "core": ["attack"]},
    "monk": {"hard": {3: ["attack", "crit"], 2: ["attack", "hp"], 1: ["crit", "attack"], "rung": ["attack"]},
             "soft": {3: ["speed", "attack"], 2: ["hp", "attack"], 1: ["defense", "speed"], "rung": ["hp"]},
             "bridge": ["hp", "attack", "speed"], "core": ["hp"]},
}
COMMON_BEADS = {"trunk": ["hp", "defense"], "left": ["hp", "defense", "hp"], "right": ["mp", "speed", "mp"]}
# 大きな節（名前と、上がるもの）。flat は数、percent は%。流派ごとに4つ（外側の筋の先・内側の筋の先・まん中の筋の先・まん中の筋の
# 7段目あたり。パッシブスキルがある所は飛ばす）。橋は3つ（4段目・7段目・10段目のまん中）。初めの2つ（と橋の2つ）は11月24日から
NOTABLES = {
    "knight": {
        "guardian": [("城塞の心得", {}, {"defense": 8, "hp": 4}), ("揺るがぬ礎", {"hp": 60}, {"defense": 6}),
                     ("不落の誓い", {}, {"hp": 6, "defense": 6}), ("守り手の矜持", {"hp": 80}, {"hp": 4})],
        "greatsword": [("剛力", {}, {"attack": 6}), ("断ち切る型", {"crit": 3, "crit_damage": 10}, {}),
                       ("豪剣の冴え", {"crit_damage": 15}, {"attack": 3}), ("一刀の覚悟", {}, {"attack": 8})],
        "bridge": [("騎士の均衡", {}, {"hp": 4, "attack": 3}), ("誓いの重み", {"defense": 6}, {"hp": 5}),
                   ("騎士の誉れ", {}, {"hp": 5, "attack": 4, "defense": 4})],
    },
    "wizard": {
        "starlight": [("星読み", {}, {"magic": 6}), ("流星の眼", {"crit": 3, "crit_damage": 10}, {}),
                      ("星々の加護", {"cooldown_reduction": 4}, {"magic": 4}), ("天球の調べ", {}, {"magic": 8})],
        "frost": [("凍てる泉", {}, {"mp": 10, "magic": 3}), ("霜の衣", {"defense": 6}, {"hp": 6}),
                  ("氷の理", {"crit_damage": 12}, {"magic": 4}), ("永き冬", {}, {"mp": 8, "magic": 5})],
        "bridge": [("魔力の巡り", {}, {"mp": 8, "magic": 2}), ("深い詠唱", {"cooldown_reduction": 4}, {"magic": 3}),
                   ("賢者の巡り", {"cooldown_reduction": 3}, {"magic": 4, "mp": 6})],
    },
    "healer": {
        "healing": [("慈しみの手", {"heal_power": 8}, {}), ("満ちる祈り", {}, {"mp": 10, "magic": 3}),
                    ("癒しの源", {"heal_power": 10}, {"magic": 3}), ("命の芽吹き", {}, {"hp": 8, "mp": 4})],
        "blessing": [("加護の衣", {}, {"defense": 8}), ("澄んだ鈴", {"cooldown_reduction": 4}, {"magic": 3}),
                     ("鈴の調べ", {"cooldown_reduction": 4}, {"magic": 4}), ("天の盾", {}, {"defense": 8, "hp": 4})],
        "bridge": [("祈りの均衡", {}, {"hp": 4, "mp": 5}), ("癒し手の芯", {"heal_power": 5}, {"hp": 3}),
                   ("聖者の祈り", {"heal_power": 6}, {"hp": 4, "magic": 4})],
    },
    "archer": {
        "sniping": [("鷹の構え", {"crit": 3}, {"attack": 3}), ("一矢の重み", {"crit_damage": 15}, {}),
                    ("見切りの目", {"crit": 3, "crit_damage": 10}, {}), ("必中の構え", {}, {"attack": 8})],
        "rapid": [("疾風の指", {"speed": 4}, {"attack": 3}), ("矢継ぎ", {"cooldown_reduction": 4}, {"attack": 3}),
                  ("連なる風", {"speed": 4}, {"attack": 4}), ("百矢の構え", {"cooldown_reduction": 4}, {"attack": 5})],
        "bridge": [("射手の均衡", {}, {"attack": 4, "hp": 3}), ("張りつめた弦", {"crit": 2}, {"attack": 4}),
                   ("名射手の心", {"crit": 2}, {"attack": 5, "hp": 3})],
    },
    "rogue": {
        "shadow": [("闇の足", {"speed": 4, "crit": 2}, {}), ("急所の心得", {"crit_damage": 15}, {}),
                   ("影の刃", {"crit": 3}, {"attack": 5}), ("暗殺者の業", {"crit_damage": 18}, {"attack": 3})],
        "venom": [("毒の手練", {}, {"attack": 6}), ("しぶとさ", {"hp": 60}, {"defense": 5}),
                  ("猛毒の血", {}, {"attack": 7, "hp": 3}), ("毒蛇の構え", {"crit": 2, "speed": 3}, {"attack": 4})],
        "bridge": [("影と毒", {}, {"attack": 4, "hp": 3}), ("忍ぶ刃", {"crit": 3, "speed": 2}, {}),
                   ("影と毒の極意", {"crit": 2}, {"attack": 5, "hp": 3})],
    },
    "monk": {
        "hard": [("剛の拳", {}, {"attack": 6}), ("鉄の芯", {"crit": 2}, {"hp": 6}),
                 ("砕く拳", {"crit_damage": 15}, {"attack": 4}), ("金剛の体", {}, {"hp": 6, "defense": 6})],
        "soft": [("柔の体", {}, {"hp": 6, "defense": 4}), ("流れる気", {"speed": 3, "cooldown_reduction": 3}, {}),
                 ("巡る気", {"cooldown_reduction": 4}, {"hp": 4}), ("水の如し", {"speed": 4}, {"defense": 5, "hp": 3})],
        "bridge": [("剛柔一体", {}, {"attack": 3, "hp": 4}), ("練気", {"defense": 5}, {"attack": 3, "mp": 5}),
                   ("剛柔の極", {}, {"attack": 5, "hp": 4, "defense": 3})],
    },
}
# 共通の枝の大きな節（どの職業も同じ。左の筋の5段目・8段目、右の筋の5段目・8段目）【補完】
COMMON_NOTABLES = [("鍛えた体", {}, {"hp": 6}), ("旅人の知恵", {"lost_resist": 5}, {"hp": 3}),
                   ("澄んだ心", {"cooldown_reduction": 2}, {"mp": 10}), ("確かな足どり", {"speed": 3}, {"defense": 3})]


# ---------------------------------------------------------------- 11月30日：型（改善計画 B-3。名前と中身は【提案】、レベル・費用・数値は【補完】）
# 型は3つから1つ（組 "form"）、型の技は段ごとに2つから1つ（組 "<型>:1"・"<型>:2"）、型の極みは1つ。効き目（effect）は Java の FormService
FORM_LEVELS = (30, 36, 42, 48)
FORM_COSTS = (3, 2, 2, 4)
# 型の場所（核の下。数学の角度。270が真下）と、段の輪の半径（門・型・技1・技2・極み）
FORM_ANGLES = (240.0, 270.0, 300.0)
FORM_GATE = 115.0
FORM_RADIUS = (200.0, 290.0, 380.0, 465.0)
FORM_SPREAD = 7.5
# 門までの数珠（核から門まで）と、門のステータス
FORM_GATE_STAT = {"wizard": "mp"}


def _pct(v):
    return ("%g" % v)


FORMS = {
    "wizard": [
        {"form": "grand", "name": "大詠唱", "summary": "長い詠唱を、腰を据えて唱えきる型",
         "root": ("grand", {"film": 1.2, "film_extra": 1.0, "long_damage": 10},
                  lambda p: "長い詠唱（1.5秒から）と奥義を唱えはじめると、詠唱の膜（魔力×%s の障壁）に包まれる。膜がある間は、ボスの"
                            "強い一撃を受けても詠唱が途切れない。長い詠唱と奥義のダメージ+%s%%。" % (_pct(p["film"]), _pct(p["long_damage"]))),
         "tier1": [("重ね詠み", "grand_stack", {"seconds": 8, "shorten": 40},
                    lambda p: "長い詠唱（奥義も）を唱えきると、%s秒の間、次の長い詠唱（奥義も）の詠唱が%s%%短い。" % (
                        _pct(p["seconds"]), _pct(p["shorten"]))),
                   ("歩み詠み", "grand_walk", {"film_scale": 0.6},
                    lambda p: "長い詠唱と奥義を唱えている間も、足を止めずに半分の速さで歩ける。そのかわり、詠唱の膜は%s割の厚さになる。" % (
                        _pct(p["film_scale"] * 10)))],
         "tier2": [("隙詠み", "grand_open", {"stagger": 2.0},
                    lambda p: "長い詠唱と奥義が隙の敵に当たると、その敵を%s秒よろめかせる（隙がのびて、仲間の大技を合わせやすい）。" % (
                        _pct(p["stagger"]))),
                   ("膜返し", "grand_recoil", {"radius": 4, "push": 0.8, "chill": 2},
                    lambda p: "詠唱の膜がボスの強い一撃を受け止めると、まわり%sブロックの敵を押し返し、凍えを%sつ重ねる（1回の詠唱で1度）。" % (
                        _pct(p["radius"]), _pct(p["chill"])))],
         "peak": ("天文詠唱", "grand_peak", {"window": 4, "cooldown": 30},
                  lambda p: "長い詠唱（奥義も）を唱えきると、%s秒の間、次の長い詠唱（奥義はのぞく）を詠唱なしで放てる（%s秒に1回）。" % (
                      _pct(p["window"]), _pct(p["cooldown"])))},
        {"form": "chain", "name": "連唱", "summary": "短い詠唱を、途切れずにつなぐ型",
         "root": ("chain", {"max": 3, "seconds": 6, "shorten": 20},
                  lambda p: "短い詠唱の魔法を放つたびに、連唱が1つ重なる（%sつまで。%s秒たつと消え、放つたびに%s秒にもどる）。連唱1つにつき、"
                            "短い詠唱の詠唱が%s%%短くなる。" % (_pct(p["max"]), _pct(p["seconds"]), _pct(p["seconds"]), _pct(p["shorten"]))),
         "tier1": [("流れ唱え", "chain_flow", {"need": 2},
                    lambda p: "連唱が%sつ以上あるとき、短い詠唱を唱えている間も、ふつうの速さで歩ける。" % _pct(p["need"])),
                   ("即時つなぎ", "chain_link", {"interval": 3},
                    lambda p: "即時の攻撃の魔法（灯火弾・氷礫など）を放っても、連唱が1つ重なる（%s秒に1回まで）。" % _pct(p["interval"]))],
         "tier2": [("解き放ち", "chain_release", {"shorten": 50},
                    lambda p: "連唱が最大のとき長い詠唱（奥義も）を唱えはじめると、連唱をすべて使って、その詠唱が%s%%短くなる。" % (
                        _pct(p["shorten"]))),
                   ("名残の響き", "chain_echo", {"radius": 5, "power": 0.6},
                    lambda p: "連唱が時間切れで消えるとき、まわり%sブロックの敵に、魔力×%s×連唱の数のダメージ。" % (
                        _pct(p["radius"]), _pct(p["power"])))],
         "peak": ("連唱・極", "chain_peak", {"percent": 50},
                  lambda p: "連唱が最大のときに放った短い詠唱の魔法は、少し遅れてもう一度響く（ダメージの%s%%）。" % _pct(p["percent"]))},
        {"form": "stars", "name": "星結び", "summary": "星痕を仲間の攻撃とつなぐ型（支援寄り）",
         "root": ("stars", {"need": 3, "power": 50, "range": 24},
                  lambda p: "星痕が%sつ以上ある敵に、仲間（ほかのプレイヤー）の攻撃が当たると、星痕が弾ける（星爆と同じ弾け方で、威力は%s%%。"
                            "自分が%sブロックの中にいるとき）。" % (_pct(p["need"]), _pct(p["power"]), _pct(p["range"]))),
         "tier1": [("照らす星", "stars_guide", {"radius": 8, "power": 8, "seconds": 6},
                    lambda p: "星痕が弾けると（自分の星爆でも、仲間の攻撃でも）、その敵のまわり%sブロックの仲間と自分の与えるダメージが、"
                              "%s秒+%s%%。" % (_pct(p["radius"]), _pct(p["seconds"]), _pct(p["power"]))),
                   ("星渡り", "stars_hop", {"radius": 6, "brands": 2},
                    lambda p: "星痕が弾けると、まわり%sブロックのいちばん近いほかの敵に、星痕を%sつ刻む。" % (
                        _pct(p["radius"]), _pct(p["brands"])))],
         "tier2": [("星の癒し", "stars_mend", {"heal": 0.8},
                    lambda p: "仲間の攻撃で星痕が弾けると、その仲間のHPが魔力×%s戻る。" % _pct(p["heal"])),
                   ("星の楔", "stars_wedge", {"need": 4, "stagger": 1.0},
                    lambda p: "星痕が%sつ以上で弾けると、その敵を%s秒よろめかせる（崩せる構えを止める・長い詠唱の隙になる）。" % (
                        _pct(p["need"]), _pct(p["stagger"])))],
         "peak": ("星結び・極", "stars_peak", {"radius": 8, "interval": 12},
                  lambda p: "仲間の攻撃で星痕が弾けると、その仲間は連携支援を受ける（次に使うスキルの効果が上がる）。自分の星爆で弾けると、"
                            "まわり%sブロックの仲間みなが受ける（%s秒に1回）。" % (_pct(p["radius"]), _pct(p["interval"])))},
    ],
}


def form_node(node_id, form, tier, name, effect, params, desc, group, x, y):
    return {"id": node_id, "kind": "form", "tree": "skill", "name": name, "form": form, "tier": tier, "level": FORM_LEVELS[tier],
            "cost": FORM_COSTS[tier], "group": group, "effect": effect, "params": params, "description": desc(params), "x": x, "y": y}


def add_forms(tree, job):
    """核の下に、型の段を置く（型 → 型の技2段 → 型の極み）。12月13日：スキルツリーに入れ、核から型へ直接つなぐ（門の小さな節はなくした）。"""
    forms = FORMS.get(job)
    if not forms:
        return
    for k, f in enumerate(forms):
        a = FORM_ANGLES[k]
        name = f["form"]
        effect_root, params_root, desc_root = f["root"]
        x, y = polar(FORM_RADIUS[0], a)
        root = tree.add(form_node("f:" + name, name, 0, f["name"], effect_root, params_root, desc_root, "form", x, y))
        tree.link("core", root["id"])
        prev = [root["id"]]
        for tier, key in ((1, "tier1"), (2, "tier2")):
            ids = []
            for side, (tname, effect, params, desc) in enumerate(f[key]):
                x, y = polar(FORM_RADIUS[tier], a + (FORM_SPREAD if side == 0 else -FORM_SPREAD))
                node = tree.add(form_node("f:%s:%s" % (name, effect.split("_", 1)[1]), name, tier, tname, effect, params, desc,
                                          "%s:%d" % (name, tier), x, y))
                ids.append(node["id"])
                for p in prev:
                    tree.link(p, node["id"])
            prev = ids
        pname, peffect, pparams, pdesc = f["peak"]
        x, y = polar(FORM_RADIUS[3], a)
        peak = tree.add(form_node("f:%s:peak" % name, name, 3, pname, peffect, pparams, pdesc, "", x, y))
        for p in prev:
            tree.link(p, peak["id"])


def load_skills(job):
    out = []
    for path in sorted(glob.glob(os.path.join(DATA, "skills", job, "*.json"))):
        with open(path, encoding="utf-8") as f:
            d = json.load(f)
        d["id"] = job + "/" + os.path.basename(path)[:-5]
        out.append(d)
    return out


def polar(radius, degrees):
    a = math.radians(degrees)
    return radius * math.cos(a), -radius * math.sin(a)


def is_active(skill):
    return skill.get("type", "active") == "active"


class Tree:
    """節とつながり（2つのツリーを1つの入れ物に入れる。節の tree でどちらかがわかる）。"""

    def __init__(self, job):
        self.job = job
        self.nodes = []
        self.ids = {}
        self.links = set()
        self.bead_index = {}

    def add(self, node):
        if node["id"] in self.ids:
            raise ValueError("同じ節が2つ：" + node["id"])
        node["x"] = round(node["x"], 1)
        node["y"] = round(node["y"], 1)
        self.ids[node["id"]] = node
        self.nodes.append(node)
        return node

    def link(self, a, b):
        if self.ids[a].get("tree") != self.ids[b].get("tree"):
            raise ValueError("ちがうツリーの節をつなごうとした：%s・%s" % (a, b))
        self.links.add(tuple(sorted((a, b))))

    def bead_stat(self, seq):
        key = id(seq)
        i = self.bead_index.get(key, 0)
        self.bead_index[key] = i + 1
        return seq[i % len(seq)]

    def stat_node(self, node_id, x, y, seq, band):
        stat = self.bead_stat(seq)
        return self.add({"id": node_id, "kind": "stat", "tree": "passive", "x": x, "y": y, "stats": {stat: STAT_VALUES[stat][band]}})

    def chain(self, a, b, seq, band, min_beads=0, step=BEAD_STEP):
        """a と b を、ステータスの節の数珠でつなぐ（パッシブツリー）。"""
        na, nb = self.ids[a], self.ids[b]
        dist = math.hypot(nb["x"] - na["x"], nb["y"] - na["y"])
        count = max(min_beads, int(round(dist / step)) - 1)
        prev = a
        for k in range(1, count + 1):
            t = k / (count + 1)
            node = self.stat_node("b%d" % len(self.nodes), na["x"] + (nb["x"] - na["x"]) * t, na["y"] + (nb["y"] - na["y"]) * t,
                                  seq, band)
            self.link(prev, node["id"])
            prev = node["id"]
        self.link(prev, b)

    def of(self, which):
        return [n for n in self.nodes if n.get("tree") == which]


def band_of(row):
    """パッシブツリーの段の帯（ステータスの節の値。1〜2段目が0、9段目からが4）。"""
    return max(0, min(4, (row - 1) // 2))


def lane_angle(si, offset, step):
    """その流派の筋の角度（外側の筋ほど、まん中の線から離れる）。"""
    center = SCHOOL_ANGLE[si]
    outward = -1.0 if center < 90 else 1.0
    return center + outward * offset * step


def skill_position(si, row, col):
    """スキルツリーの節の位置（5段目までは3つの筋、6段目から先は奥義の外の「上の段」）。"""
    if row < LATE_ROW:
        return polar(SKILL_ROW_BASE + SKILL_ROW_STEP * row, lane_angle(si, SKILL_LANE_OFFSET[col], SKILL_LANE_STEP))
    return polar(LATE_ROW_BASE + LATE_ROW_STEP * (row - LATE_ROW), lane_angle(si, LATE_LANE_OFFSET[col], SKILL_LANE_STEP))


def passive_radius(row):
    return PASSIVE_ROW_BASE + PASSIVE_ROW_STEP * row


def notable_node(tree, spec, node_id, x, y):
    name, flat, percent = spec
    node = {"id": node_id, "kind": "notable", "tree": "passive", "name": name, "x": x, "y": y}
    if flat:
        node["stats"] = flat
    if percent:
        node["percent"] = percent
    return tree.add(node)


def skill_node(tree, s, x, y, starting, which):
    return tree.add({"id": "s:" + s["id"], "kind": "skill", "tree": which, "skill": "amemaru:" + s["id"], "x": x, "y": y,
                     "start": s["id"] in starting})


# ================================================================ スキルツリー
def build_skill_tree(tree, job, schools, skills, starting):
    tree.add({"id": "core", "kind": "core", "tree": "skill", "x": 0.0, "y": 0.0})
    by_id = {s["id"]: s for s in skills}
    for si, school in enumerate(schools):
        group = [s for s in skills if s["school"] == school and is_active(s)]
        cells = {(s["row"], s.get("column", 0)): s for s in group if not s.get("ultimate")}
        lanes = {lane: sorted(r for (r, c) in cells if c == lane) for lane in SKILL_LANES}
        for (row, col), s in sorted(cells.items()):
            if col not in SKILL_LANE_OFFSET:
                raise SystemExit("%s：アクティブの列 %d はスキルツリーの筋にありません（3・0・1 のどれか）" % (s["id"], col))
            x, y = skill_position(si, row, col)
            skill_node(tree, s, x, y, starting, "skill")

        def at(row, lane):
            s = cells.get((row, lane))
            return None if s is None else "s:" + s["id"]

        # 筋のつながり（下の段から上の段へ）
        for lane, rows in lanes.items():
            for r1, r2 in zip(rows, rows[1:]):
                tree.link(at(r1, lane), at(r2, lane))
        # 核と最初のスキル
        tree.link("core", at(0, 0))
        # 横のつなぎ：決まった段と、筋の始まりの段（筋が核へつながるように）
        starts = {lane: rows[0] for lane, rows in lanes.items() if rows}
        for row in range(0, LATE_ROW):
            present = [lane for lane in SKILL_LANES if (row, lane) in cells]
            for a, b in zip(present, present[1:]):
                if row in RUNG_ROWS or starts.get(a) == row or starts.get(b) == row:
                    tree.link(at(row, a), at(row, b))
        # 筋の始まりの段に、となりの筋がなければ、まん中の筋の同じ段（なければ下の段）へつなぐ
        for lane, row in starts.items():
            if lane == 0 or any(tree_has_link(tree, at(row, lane), at(row, other)) for other in SKILL_LANES if (row, other) in cells
                                and other != lane):
                continue
            below = max(r for r in lanes[0] if r <= row) if any(r <= row for r in lanes[0]) else lanes[0][0]
            tree.link(at(row, lane), at(below, 0))
        # 6段目から先：前提のスキルともつなぐ（同じツリーのものだけ）
        for (row, col), s in cells.items():
            if row < LATE_ROW:
                continue
            for req in s.get("requires", []):
                other = by_id.get(req["skill"])
                if other is not None and is_active(other) and not other.get("ultimate"):
                    tree.link("s:" + s["id"], "s:" + other["id"])
        # 奥義：まん中の筋の先（5段目のスキルとつなぐ）
        for s in group:
            if s.get("ultimate"):
                x, y = polar(ULTIMATE_RADIUS, lane_angle(si, 0.0, SKILL_LANE_STEP))
                skill_node(tree, s, x, y, starting, "skill")
                tree.link(at(max(lanes[0]), 0), "s:" + s["id"])
    # 11月30日：型の段（核の下）
    add_forms(tree, job)


def tree_has_link(tree, a, b):
    return tuple(sorted((a, b))) in tree.links


# ================================================================ パッシブツリー
def build_passive_tree(tree, job, schools, skills):
    tree.add({"id": "pcore", "kind": "core", "tree": "passive", "x": 0.0, "y": 0.0})
    beads = BEADS[job]
    grid = {}
    for si, school in enumerate(schools):
        cells = {(s["row"], s.get("column", 0)): s for s in skills if s["school"] == school and not is_active(s)}
        for (row, col), s in cells.items():
            if col not in PASSIVE_LANE_OFFSET or not 1 <= row <= PASSIVE_LAST_ROW:
                raise SystemExit("%s：パッシブの場所（%d段目・列 %d）がパッシブツリーにありません（1〜11段目・列 3・2・1）" % (
                    s["id"], row, col))
        specs = NOTABLES[job][school]
        lane_rows = {}
        for lane in PASSIVE_LANES:
            first = min([r for (r, c) in cells if c == lane] + [1 if lane == 2 else SIDE_LANE_START])
            lane_rows[lane] = list(range(first, PASSIVE_LAST_ROW + 1))
        # まん中の筋の大きな節の段（空いている段）
        mid_row = next(r for r in range(MID_NOTABLE_ROW, PASSIVE_LAST_ROW) if (r, 2) not in cells)
        for lane in PASSIVE_LANES:
            angle = lane_angle(si, PASSIVE_LANE_OFFSET[lane], PASSIVE_LANE_STEP)
            for row in lane_rows[lane]:
                x, y = polar(passive_radius(row), angle)
                s = cells.get((row, lane))
                if s is not None:
                    node = skill_node(tree, s, x, y, set(), "passive")
                elif row == PASSIVE_LAST_ROW:
                    node = notable_node(tree, specs[{3: 0, 1: 1, 2: 2}[lane]], "n:%s:%d" % (school, lane), x, y)
                elif lane == 2 and row == mid_row:
                    node = notable_node(tree, specs[3], "n:%s:mid" % school, x, y)
                else:
                    node = tree.stat_node("g:%s:%d:%d" % (school, row, lane), x, y, beads[school][lane], band_of(row))
                grid[(si, row, lane)] = node["id"]
        # 筋のつながり（となりの段どうしを、じかに）
        for lane in PASSIVE_LANES:
            rows = lane_rows[lane]
            for r1, r2 in zip(rows, rows[1:]):
                tree.link(grid[(si, r1, lane)], grid[(si, r2, lane)])
        # 核と、まん中の筋の始まり
        tree.chain("pcore", grid[(si, 1, 2)], beads["core"], 0, min_beads=1)
        # 横のつなぎ：決まった段と、外側・内側の筋の始まりの段
        for row in range(1, PASSIVE_LAST_ROW + 1):
            for a, b in ((3, 2), (2, 1)):
                if (si, row, a) not in grid or (si, row, b) not in grid:
                    continue
                side = a if a != 2 else b
                if row in PASSIVE_RUNG_ROWS or row == lane_rows[side][0]:
                    tree.chain(grid[(si, row, a)], grid[(si, row, b)], beads[school]["rung"], band_of(row))
    # 橋：2つの流派の内側の筋を、まん中の大きな節でつなぐ
    for k, row in enumerate(PASSIVE_BRIDGE_ROWS):
        x, y = polar(passive_radius(row), 90.0)
        node = notable_node(tree, NOTABLES[job]["bridge"][k], "n:bridge:%d" % row, x, y)
        for si in range(2):
            tree.chain(grid[(si, row, 1)], node["id"], beads["bridge"], band_of(row), min_beads=1, step=BRIDGE_BEAD_STEP)
    # 共通の枝（核の下。どの職業にもある）
    prev = "pcore"
    for row in COMMON_TRUNK_ROWS:
        x, y = polar(passive_radius(row), COMMON_ANGLE)
        node = tree.stat_node("c:trunk:%d" % row, x, y, COMMON_BEADS["trunk"], band_of(row))
        if prev == "pcore":
            # 核のとなりは、どの枝も職業の核の数珠（ナイトなら体力）
            tree.chain(prev, node["id"], beads["core"], band_of(row), min_beads=1)
        else:
            tree.link(prev, node["id"])
        prev = node["id"]
    trunk_end = prev
    ends = []
    for side, (name, sign) in enumerate((("left", -1.0), ("right", 1.0))):
        angle = COMMON_ANGLE + sign * COMMON_SPLIT
        prev = trunk_end
        k = 0
        for row in COMMON_ROWS:
            x, y = polar(passive_radius(row), angle)
            if row in COMMON_NOTABLE_ROWS:
                node = notable_node(tree, COMMON_NOTABLES[side * 2 + k], "c:%s:n%d" % (name, row), x, y)
                k += 1
            else:
                node = tree.stat_node("c:%s:%d" % (name, row), x, y, COMMON_BEADS[name], band_of(row))
            if prev == trunk_end:
                tree.chain(prev, node["id"], COMMON_BEADS[name], band_of(row), min_beads=1)
            else:
                tree.link(prev, node["id"])
            prev = node["id"]
        ends.append(prev)
    # 分かれた2つの筋を、6段目で横につなぐ
    tree.chain("c:left:6", "c:right:6", COMMON_BEADS["trunk"], band_of(6))


def build(job):
    with open(os.path.join(DATA, "jobs", job + ".json"), encoding="utf-8") as f:
        jd = json.load(f)
    schools = [s["id"] for s in jd["schools"]]
    starting = set(jd["starting_skills"])
    skills = load_skills(job)
    tree = Tree(job)
    build_skill_tree(tree, job, schools, skills, starting)
    build_passive_tree(tree, job, schools, skills)
    check(tree, skills)
    return {"_comment": "スキルツリー（tools/datagen/build_skill_trees.py が書き出す。手で直さない）。節（core：核・skill：スキル・"
                        "stat：ステータスの小さな節・notable：大きな節・form：型の節）と、つながり（links）。tree は skill（スキルツリー。"
                        "スキルポイント）か passive（パッシブツリー。パッシブポイント）。x・y はツリーの単位（右・下が正。ツリーごとに別の画面）",
            "job": "amemaru:" + job, "nodes": tree.nodes, "links": sorted([list(l) for l in tree.links])}, tree


def check(tree, skills):
    errors = []
    for s in skills:
        node = tree.ids.get("s:" + s["id"])
        if node is None:
            errors.append("スキルの節がない：" + s["id"])
        elif node["tree"] != ("skill" if is_active(s) else "passive"):
            errors.append("スキルの節のツリーがちがう：" + s["id"])
    for which, core in (("skill", "core"), ("passive", "pcore")):
        nodes = tree.of(which)
        # 近すぎる節（同じツリーの中だけ）
        for i in range(len(nodes)):
            for j in range(i + 1, len(nodes)):
                a, b = nodes[i], nodes[j]
                d = math.hypot(a["x"] - b["x"], a["y"] - b["y"])
                limit = 34 if a["kind"] != "stat" and b["kind"] != "stat" else 22
                if d < limit:
                    errors.append("節が近すぎる（%.0f）：%s と %s" % (d, a["id"], b["id"]))
        # 核からすべての節へ行けるか
        adj = {}
        for a, b in tree.links:
            adj.setdefault(a, []).append(b)
            adj.setdefault(b, []).append(a)
        seen = {core}
        stack = [core]
        while stack:
            n = stack.pop()
            for m in adj.get(n, []):
                if m not in seen:
                    seen.add(m)
                    stack.append(m)
        for n in nodes:
            if n["id"] not in seen:
                errors.append("核から行けない節（%s）：%s" % (which, n["id"]))
    if errors:
        if os.environ.get("TREE_LENIENT"):
            print("\n".join(errors[:5]), "…（%d）" % len(errors))
            return
        raise SystemExit("\n".join(errors[:30]))


def cost_summary(data):
    """ツリーごとの、すべて取るのに要るポイント（スキルは最大の段階まで。奥義は2つから1つ）。"""
    out = {}
    for which in ("skill", "passive"):
        stats = sum(1 for n in data["nodes"] if n.get("tree") == which and n["kind"] in ("stat", "notable"))
        skill_cost = 0
        count = 0
        ult = []
        for n in data["nodes"]:
            if n.get("tree") != which or n["kind"] != "skill":
                continue
            with open(os.path.join(DATA, "skills", n["skill"].split(":")[1] + ".json"), encoding="utf-8") as f:
                d = json.load(f)
            cost = sum(d.get("rank_costs", [1]))
            if d.get("ultimate"):
                ult.append(cost)
                continue
            if n.get("start"):
                cost -= d.get("rank_costs", [1])[0]
            skill_cost += cost
            count += 1
        skill_cost += max(ult) if ult else 0
        out[which] = (stats, count + (1 if ult else 0), skill_cost)
    return out


def render(job, data, out_dir):
    from PIL import Image, ImageDraw
    paths = []
    for which in ("skill", "passive"):
        nodes = [n for n in data["nodes"] if n.get("tree") == which]
        ids = {n["id"] for n in nodes}
        pad = 60
        xs = [n["x"] for n in nodes]
        ys = [n["y"] for n in nodes]
        x0, y0 = min(xs) - pad, min(ys) - pad
        w, h = int(max(xs) - x0 + pad), int(max(ys) - y0 + pad)
        img = Image.new("RGB", (w, h), (14, 18, 30))
        d = ImageDraw.Draw(img)
        pos = {n["id"]: (n["x"] - x0, n["y"] - y0) for n in nodes}
        for a, b in data["links"]:
            if a in ids:
                d.line([pos[a], pos[b]], fill=(70, 90, 130), width=2)
        colors = {"hp": (230, 90, 90), "mp": (90, 150, 240), "attack": (240, 150, 70), "magic": (190, 120, 250),
                  "defense": (200, 200, 120), "speed": (120, 230, 160), "crit": (250, 220, 90)}
        for n in nodes:
            x, y = pos[n["id"]]
            if n["kind"] == "core":
                d.ellipse([x - 22, y - 22, x + 22, y + 22], fill=(240, 210, 120), outline=(255, 255, 255), width=2)
            elif n["kind"] == "skill":
                r = 16
                fill = (60, 70, 100) if not n.get("start") else (110, 90, 40)
                d.rectangle([x - r, y - r, x + r, y + r], fill=fill, outline=(230, 190, 90) if which == "skill" else (150, 230, 190), width=2)
            elif n["kind"] == "notable":
                d.ellipse([x - 13, y - 13, x + 13, y + 13], fill=(90, 60, 110), outline=(240, 200, 255), width=2)
            elif n["kind"] == "form":
                r = 15 if n["tier"] in (0, 3) else 12
                d.polygon([(x, y - r), (x + r, y), (x, y + r), (x - r, y)], fill=(40, 70, 90), outline=(140, 230, 255))
            else:
                stat = next(iter(n["stats"]))
                d.ellipse([x - 7, y - 7, x + 7, y + 7], fill=colors.get(stat, (200, 200, 200)), outline=(20, 20, 20))
        path = os.path.join(out_dir, "%s_%s.png" % (job, which))
        img.save(path)
        paths.append(path)
    return paths


def main():
    render_dir = None
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
    os.makedirs(OUT, exist_ok=True)
    for job in JOBS:
        data, tree = build(job)
        with open(os.path.join(OUT, job + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")
        summary = cost_summary(data)
        forms = [n for n in data["nodes"] if n["kind"] == "form"]
        form_text = ""
        if forms:
            # 型は1つだけ・型の技は段ごとに1つなので、取れるのは1つの型の分（型＋技2つ＋極み）
            one = FORM_COSTS[0] + FORM_COSTS[1] + FORM_COSTS[2] + FORM_COSTS[3]
            form_text = "・型の節 %d（1つの型を極めて %d ポイント）" % (len(forms), one)
        s_stats, s_skills, s_cost = summary["skill"]
        p_stats, p_skills, p_cost = summary["passive"]
        print("%s：スキルツリー 節 %d（スキル %d）・すべて取るのに %d ポイント%s／パッシブツリー 節 %d（パッシブ %d・ステータス %d）・"
              "すべて取るのに %d ポイント・つながり %d" % (
                  job, len(tree.of("skill")), s_skills, s_cost, form_text, len(tree.of("passive")), p_skills, p_stats,
                  p_stats + p_cost, len(data["links"])))
        if render_dir:
            render(job, data, render_dir)


if __name__ == "__main__":
    main()
