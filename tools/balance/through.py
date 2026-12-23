"""通しのバランス（Phase 9 その3。12月13日）：1〜19階のボスまでと20階の決戦を、同じ物差しで並べる。

  python3 -I tools/balance/through.py            # 表を出す（docs/phase9_balance.md の「計算の表」）
  python3 -I tools/balance/through.py --check    # 決めごとを破るものがあれば、終わりの番号を1にする（CI で使う）

物差しは tools/balance/estimate.py（Phase 8 で1〜8階を合わせた計算）を20階まで広げたもの【補完】。データパックの JSON
（成長・職業・装備・敵・階・ルートテーブル・相場）から計算する、おおまかな目安。ゲームの中の動き（よける・ギミック・装飾品・
結晶果・料理）は入れない。

前提（どれも【補完】）：
- 人：その階のおすすめのレベルのまん中（estimate.py と同じ）。スキルツリーのポイントの55%をステータスの節に。
- 装備：その職業のふつう（common）の階ごとのシリーズ。雑魚と名のある魔物は「前の階の装備 +2」（その階の素材で作る前）、
  ボスは「その階の装備 +0」（その階の雑魚の素材で作ってから）。装備の数は抽選のまん中（85%）。ナイトは剣と盾。
- 火力（物差し）：estimate.py と同じく、ナイト 攻撃×1.8・ウィザード 魔力×2.6 に段階の伸び（Lv8から1.08・16から1.15・
  23から1.2）を掛ける。敵の防御は 100 ÷（100 ＋ 防御）。当てられる割合は 雑魚と名のある魔物 75%・ボス 55%（8階のムーネは
  叩ける間が半分）。2人はナイトとウィザード、ほかの人数は2人の平均 × 人数。
- 12月13日の2回目から、スキルツリーの作り直し（PR #155）の分も入れる：新しいパッシブ（覚えてから8レベルごとに1段・3段まで）・
  Lv32 から先のアクティブ（1つで +1.25%）・ウィザードの魔法の倍率（灯火弾 ÷ 1.3 を火力の85%に）。データから数えるので、
  作り直しの前の定義では前と同じ数になる。
- 職業ごとの火力は、別に tools/balance/job_power.py のくわしい動き（120秒、ひとつの的）で出す（物差しには使わない。
  低いレベルでは物差しより低く、高いレベルのウィザードは物差しより高く出る）。
- 敵：雑魚は 定義のHP × 0.7（設定 fieldEnemyHpMultiplier）。ボスは 定義のHP × 人数の倍率 × 1.15（設定 bossHpMultiplier）。
  ボスの技は、防御の25%を通り、技の倍率1あたり最大HPの5%は必ず削る（12月10日）。
- 経験値：雑魚は湧く所ごとの上限（max）の数を1回ずつと名のある魔物を「1周」、それにボスを1回。2人のパーティ（1人 経験値の6割）。
- お金：1周で落ちる物を、店の買い取り（相場の50%）で売ったときのノット。

目標（これまでに決めたもの）：
- 雑魚 2〜9秒・名のある魔物 25〜45秒（2人：ナイトとウィザード。11月24日）
- 敵のふつうの1回でナイト 6〜14%・ウィザード 10〜24%。強い技でナイト 30%・ウィザード 45% まで（11月24日）
- ボスの想定時間（docs/boss_standard.md の「想定時間」。2〜4人。レイドは書いてある人数）
- ボスの大技でウィザードのHPの4割〜半分ほど。しくじりは満タンなら耐えられる（docs/boss_standard.md の「受けるダメージ」）

--check で止めるもの（物差しの数の誤差より大きく、決めごとそのものを破るもの）：
- 雑魚・名のある魔物の強い技1回で、おすすめのレベルのウィザードが満タンから倒れる
- ボスのしくじり（いちばん強い技）1回で、おすすめのレベルのウィザード（その階の装備）が満タンから倒れる
- 想定の人数で、怒るまでに倒せない（物差しで）
"""
import functools
import glob
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import job_power as JP  # noqa: E402

R = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "data", "amemaru", "amemaru"))
LOOT = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "data", "amemaru", "loot_tables", "entities"))


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


G = load(os.path.join(R, "growth", "default.json"))
RULES = load(os.path.join(R, "gear_rules", "default.json"))
PRICES = load(os.path.join(R, "market_prices", "default.json"))
EQ = {os.path.basename(p)[:-5]: load(p) for p in glob.glob(os.path.join(R, "equipment", "*.json"))}
EN = {os.path.basename(p)[:-5]: load(p) for p in glob.glob(os.path.join(R, "enemies", "*.json"))}
FL = {}
for _p in glob.glob(os.path.join(R, "floors", "floor*.json")):
    _d = load(_p)
    FL[_d["floor"]] = _d
JOBS = JP.JOBS
JOB_NAME = {j: JP.job_def(j)["name"] for j in JOBS}

# サーバーの設定のはじめの値（core/config/ServerConfig.java）
ENEMY_HP = 1.0
FIELD_HP = 0.7
BOSS_HP = 1.15
PARTY_EXP_BONUS = 0.1  # 12月24日：0.2 → 0.1（設定 party.expBonusPerMember）
BOSS_PIERCE = 0.25
BOSS_FLOOR = 0.05
SHOP_BUYBACK = 0.5

ROLL = 0.85
ENTER_ENHANCE = 2
UPTIME_FIELD = 0.75
UPTIME_BOSS = 0.55
UPTIME = {"mune": 0.5}
STAT_SHARE = 0.55
NODE = {"hp": (20, 24, 28), "mp": (10, 12, 14), "attack": (2, 2, 3), "magic": (2, 2, 3), "defense": (2, 2, 3),
        "speed": (1, 1, 2), "crit": (0.8, 1.0, 1.2)}
# 12月13日（スキルツリーとパッシブツリーを分けたとき。growth の points に passive_per_level があれば）：ステータスの節はパッシブツリー
# （段の帯が5つ）にあり、パッシブポイントで取る。パッシブポイントの7割をステータスの節に使う人を考える【補完】
NODE5 = {"hp": (20, 24, 28, 32, 36), "mp": (10, 12, 14, 16, 18), "attack": (2, 2, 3, 3, 4), "magic": (2, 2, 3, 3, 4),
         "defense": (2, 2, 3, 3, 4), "speed": (1, 1, 2, 2, 2), "crit": (0.8, 1.0, 1.2, 1.4, 1.6)}
PASSIVE_STAT_SHARE = 0.7
NODE_MIX = {"knight": {"hp": 0.35, "attack": 0.3, "defense": 0.25, "crit": 0.1},
            "wizard": {"magic": 0.45, "mp": 0.2, "hp": 0.2, "crit": 0.15},
            "healer": {"magic": 0.35, "hp": 0.3, "mp": 0.2, "defense": 0.15},
            "archer": {"attack": 0.45, "crit": 0.25, "hp": 0.2, "speed": 0.1},
            "rogue": {"attack": 0.4, "crit": 0.3, "hp": 0.2, "speed": 0.1},
            "monk": {"attack": 0.4, "hp": 0.3, "crit": 0.15, "defense": 0.15}}
NOTABLE = {"knight": {"hp": 6, "attack": 6}, "wizard": {"magic": 6}, "healer": {"magic": 6}, "archer": {"attack": 6},
           "rogue": {"attack": 6}, "monk": {"attack": 6}}
WEAPON = {"knight": "sword", "wizard": "staff", "healer": "bell_staff", "archer": "bow", "rogue": "daggers", "monk": "gauntlets"}
ARMOR = ("head", "chest", "legs", "feet")
KEYS = ("hp", "mp", "attack", "magic", "defense", "speed", "crit", "crit_damage")

TARGET_NORMAL = (2.0, 9.0)
TARGET_NAMED = (25.0, 45.0)
TARGET_HIT = {"knight": (6.0, 14.0), "wizard": (10.0, 24.0)}
TARGET_STRONG = {"knight": 30.0, "wizard": 45.0}
# docs/boss_standard.md の「想定時間」（分）：(人数, 下, 上)
BOSS_TARGET = {1: (2, 9, 12), 2: (2, 14, 16), 3: (2, 13, 16), 4: (2, 10, 12), 5: (4, 15, 20), 6: (2, 12, 15), 7: (2, 12, 15),
               8: (2, 8, 12), 9: (2, 10, 14), 10: (12, 18, 25), 11: (2, 12, 16), 12: (2, 13, 16), 13: (2, 13, 16), 14: (2, 13, 16),
               15: (12, 16, 20), 16: (2, 14, 17), 17: (2, 14, 17), 18: (2, 15, 18), 19: (8, 13, 18)}
# 2体・4体で受け持つボス（全部のHPを削る）
BOSS_BODIES = {"heaven_wing": ["heaven_wing", "heaven_wing_rue"],
               "gate_core": ["sever_keeper", "oblivion_keeper", "silence_keeper", "null_keeper"]}


def mit(defense):
    return 100.0 / (100.0 + max(0.0, defense))


def tree_points(level):
    p = G["points"]
    pts = p["skill_per_level"] * max(0, level - 1) + p.get("stat_per_level", 0) * max(0, level - 1)
    if p.get("skill_bonus_every", 0) > 0:
        pts += p["skill_bonus"] * (level // p["skill_bonus_every"])
    return pts


def split_points():
    """スキルポイントとパッシブポイントに分かれているか（12月13日から）。"""
    return G["points"].get("passive_per_level", 0) > 0


def stat_node_points(level):
    """ステータスの節に使うポイント（分けた後はパッシブポイントの7割、分ける前はツリーのポイントの55%）。"""
    if not split_points():
        return tree_points(level) * STAT_SHARE
    p = G["points"]
    pts = p["passive_per_level"] * max(0, level - 1)
    if p.get("passive_bonus_every", 0) > 0:
        pts += p.get("passive_bonus", 0) * (level // p["passive_bonus_every"])
    return pts * PASSIVE_STAT_SHARE


def notable_count(level):
    """大きな節の数（分ける前：ツリーのポイント18ごとに1つ。分けた後：ステータスの節に使うポイント10ごとに1つ）。"""
    return int(stat_node_points(level)) // 10 if split_points() else tree_points(level) // 18


def band_value(stat, level):
    if split_points():
        v = NODE5[stat]
        if level < 10:
            return v[0]
        if level < 20:
            return (v[0] + v[1]) / 2
        if level < 36:
            return (v[1] + v[2]) / 2
        if level < 60:
            return (v[2] + v[3]) / 2
        return (v[3] + v[4]) / 2
    a, b, c = NODE[stat]
    return a if level < 10 else (a + b) / 2 if level < 20 else (b + c) / 2


# ---------------------------------------------------------------- 装備
def usable(item, job):
    d = EQ[item]
    jobs = [j.split(":")[-1] for j in d.get("jobs", [])]
    return job in jobs and d.get("rarity") == "common"


@functools.lru_cache(maxsize=None)
def armor_tiers(job):
    """その職業の防具の、必要なレベルの並び（階ごとのシリーズ。1階の草原〜20階の暁光）。"""
    levels = sorted({EQ[i]["required_level"] for i in EQ if usable(i, job) and EQ[i]["slot"] in ARMOR and EQ[i]["required_level"] > 1})
    return levels


def gear(job, floor):
    """その階のシリーズの装備（その職業の武器・防具4つ・ナイトの盾）。floor 0 は見習いの武器だけ。"""
    tiers = armor_tiers(job)
    if floor <= 0:
        cap = 1
        armor_level = None
    else:
        cap = tiers[min(floor, len(tiers)) - 1]
        armor_level = cap
    out = []
    weapons = [i for i in EQ if usable(i, job) and EQ[i]["slot"] == "weapon" and i.endswith("_" + WEAPON[job])
               and not (WEAPON[job] == "sword" and i.endswith("greatsword")) and EQ[i]["required_level"] <= cap]
    if weapons:
        out.append(max(weapons, key=lambda i: (EQ[i]["required_level"], i)))
    if armor_level is not None:
        for slot in ARMOR:
            pieces = [i for i in EQ if usable(i, job) and EQ[i]["slot"] == slot and EQ[i]["required_level"] == armor_level]
            if pieces:
                out.append(sorted(pieces)[0])
    if job == "knight":
        shields = [i for i in EQ if usable(i, job) and EQ[i]["slot"] == "offhand" and EQ[i]["required_level"] <= cap]
        if shields:
            out.append(max(shields, key=lambda i: (EQ[i]["required_level"], i)))
    return tuple(out)


def series_name(items):
    for i in items:
        if EQ[i]["slot"] in ARMOR:
            return EQ[i]["series"].split("（")[0]
    return EQ[items[0]]["series"].split("（")[0] if items else "なし"


# ---------------------------------------------------------------- 人
# ---------------------------------------------------------------- 12月13日（スキルツリーの作り直し・PR #155）を物差しに入れる
# Lv32〜90 のアクティブ・Lv35〜95 のパッシブ・ウィザードの魔法 1.3 倍。どれもデータ（skills/<職業>/*.json）から数えるので、
# それがない定義（作り直しの前）では、前と同じ計算になる【補完】
SKILLS = {}
for _path in glob.glob(os.path.join(R, "skills", "*", "*.json")):
    SKILLS[os.path.basename(os.path.dirname(_path)) + "/" + os.path.basename(_path)[:-5]] = load(_path)
# 新しいパッシブの種類と、物差しでの効き方（hp などは%、crit・crit_damage は数、ほかは火力の倍率）
LATE_STAT = {"vitality": "hp", "might": "attack", "arcana": "magic", "toughness": "defense", "swiftness": "speed"}
LATE_FLAT = {"keen": "crit", "lethality": "crit_damage"}
LATE_RANK_CAP = 3          # パッシブポイントは限られるので、段階は3まで（覚えてから8レベルごとに1段）
LATE_RANK_STEP = 8
SCHOOL_SHARE = 0.6         # 〇〇の極み：その流派のスキルが、火力の6割
ULTIMATE_SHARE = 0.1       # 奥義のダメージ：奥義が、火力の1割
CDR_SHARE = 0.5            # クールダウン短縮：クールダウンで止まるスキルが、火力の半分
NEW_ACTIVE_GAIN = 0.0125   # Lv32〜90 の強いアクティブ1つで、火力 +1.25%（8つで +10%）
SPELL_SHARE = 0.85         # ウィザードの火力のうち、魔法（スキル）の分（残りは杖の通常の攻撃）
PROMOTE_LEVEL = 60         # 上位職になれるレベル（jobs/*.json の upper.min_level）


def late_passives(job, level):
    """その職業で、level までに覚えるとみなす新しいパッシブ（種類 → 値の合計）。上位職からのものは PROMOTE_LEVEL から。"""
    out = {}
    for sid, d in SKILLS.items():
        if not sid.startswith(job + "/") or d.get("type") != "passive":
            continue
        p = d.get("passive") or {}
        kind = p.get("type")
        if kind not in LATE_STAT and kind not in LATE_FLAT and kind not in ("focus_flow", "school_mastery", "ultimate_power",
                                                                            "boss_slayer"):
            continue
        need = d.get("min_level", 1)
        if level < need or (d.get("upper_rank") == 1 and level < PROMOTE_LEVEL):
            continue
        rank = min(LATE_RANK_CAP, d.get("max_rank", 5), 1 + (level - need) // LATE_RANK_STEP)
        out[kind] = out.get(kind, 0.0) + p.get("value", 0.0) + p.get("value_per_rank", 0.0) * (rank - 1)
    return out


def new_actives(job, level):
    """level までに使えるようになる、Lv32 から先のアクティブの数（奥義は数えない）。"""
    n = 0
    for sid, d in SKILLS.items():
        if not sid.startswith(job + "/") or d.get("type", "active") != "active" or d.get("ultimate"):
            continue
        need = d.get("min_level", 1)
        if 32 <= need <= level and not (d.get("upper_rank") == 1 and level < PROMOTE_LEVEL):
            n += 1
    return n


def spell_scale():
    """ウィザードの魔法の倍率の伸び（灯火弾の倍率 ÷ 前の 1.3。作り直しの前は 1.0）。"""
    d = SKILLS.get("wizard/lamp_bolt", {})
    coef = max([e.get("coefficient", 0.0) for e in d.get("effects", []) if e.get("type") == "damage"] or [1.3])
    return coef / 1.3


def late_dps_mult(job, level, stats, base_stats):
    """新しいパッシブ・アクティブ・魔法の倍率で、物差しの火力が何倍になるか（ボスへの強さは boss_mult）。"""
    lp = late_passives(job, level)
    m = 1.0 + NEW_ACTIVE_GAIN * new_actives(job, level)
    m *= 1.0 + SCHOOL_SHARE * lp.get("school_mastery", 0.0) / 100.0
    m *= 1.0 + ULTIMATE_SHARE * lp.get("ultimate_power", 0.0) / 100.0
    m *= 1.0 + CDR_SHARE * lp.get("focus_flow", 0.0) / 100.0
    if job == "wizard":
        m *= 1.0 + SPELL_SHARE * (spell_scale() - 1.0)

    def crit_mult(st):
        return 1.0 + min(100.0, st["crit"]) / 100.0 * st["crit_damage"] / 100.0

    # 会心・会心ダメージ（物差しは会心を数えないので、増えた分の比だけをかける）
    return m * crit_mult(stats) / crit_mult(base_stats)


def boss_mult(job, level):
    """ボスに与えるダメージの伸び（ボス殺しのパッシブ）。"""
    return 1.0 + late_passives(job, level).get("boss_slayer", 0.0) / 100.0


@functools.lru_cache(maxsize=None)
def player(job, level, items, enhance, late=True):
    flat = {k: 0.0 for k in KEYS}
    pct = {k: 0.0 for k in KEYS}
    if late:
        for kind, v in late_passives(job, level).items():
            if kind in LATE_STAT:
                pct[LATE_STAT[kind]] += v
            elif kind in LATE_FLAT:
                flat[LATE_FLAT[kind]] += v
    up = 1 + RULES["enhance"]["percent_per_level"] / 100.0 * enhance
    for item in items:
        d = EQ[item]
        rarity = RULES["rarity_multiplier"].get(d.get("rarity", "common"), 1.0)
        for k, v in d.get("stats", {}).items():
            if k in flat:
                flat[k] += v * rarity * (1.0 if d.get("fixed") else ROLL) * up
    js = JP.job_def(job).get("stats", {})
    for k, v in js.get("percent", {}).items():
        pct[k] += v
    for k, v in js.get("flat", {}).items():
        flat[k] += v
    nodes = stat_node_points(level)
    for k, share in NODE_MIX[job].items():
        flat[k] += nodes * share * band_value(k, level)
    for k, v in NOTABLE[job].items():
        pct[k] += v * notable_count(level)
    out = {}
    for k in KEYS:
        v = G["base"].get(k, 0) + G["per_level"].get(k, 0) * (level - 1) + flat[k]
        out[k] = v * (1 + pct[k] / 100.0)
    jd = JP.job_def(job)
    out["crit"] += JP.awake_value(jd, level, "crit")
    out["crit_damage"] += JP.awake_value(jd, level, "crit_damage")
    return out


@functools.lru_cache(maxsize=None)
def dps0(job, level, items, enhance):
    """防御0の的への1秒あたりのダメージ（当てられる割合の前）。"""
    st = player(job, level, items, enhance)
    return JP.simulate(job, level, 0.0, dict(st))


def dps(job, level, items, enhance, defense):
    return dps0(job, level, items, enhance) * mit(defense)


# 物差し（estimate.py と同じ）：1秒あたりのダメージ ＝ 攻撃（魔力）× 係数 × 段階の伸び
YARD = {"knight": ("attack", 1.8), "wizard": ("magic", 2.6)}


def rank_factor(level):
    return 1.0 if level < 8 else 1.08 if level < 16 else 1.15 if level < 23 else 1.2


def yard(job, level, items, enhance, boss=False):
    """物差しの1秒あたりのダメージ（防御0・当てられる割合の前）。12月13日から、新しいパッシブ・アクティブ・魔法の倍率も入れる。"""
    stat, coef = YARD[job]
    st = player(job, level, items, enhance)
    base = player(job, level, items, enhance, late=False)
    v = st[stat] * coef * rank_factor(level) * late_dps_mult(job, level, st, base)
    return v * boss_mult(job, level) if boss else v


def pair(level, kitems, witems, enhance, boss=False):
    """ナイトとウィザードの2人の、物差しの1秒あたりのダメージ（防御0・当てられる割合の前。boss：ボスへ）。"""
    return yard("knight", level, kitems, enhance, boss) + yard("wizard", level, witems, enhance, boss)


# ---------------------------------------------------------------- 敵
def enemy(eid):
    return EN[eid.split(":")[-1]]


def powers(e):
    return {k: v["power"] for k, v in e.get("skills", {}).items()
            if isinstance(v, dict) and isinstance(v.get("power"), (int, float)) and 0 < v["power"] <= 10}


def field_enemies(floor):
    """湧く所の敵（敵の名前 → 上限の合計）。"""
    out = {}
    for s in FL[floor].get("spawns", []):
        name = s["enemy"].split(":")[-1]
        if name in EN:
            out[name] = out.get(name, 0) + s.get("max", 1)
    return out


def guardians(floor):
    """名のある魔物（姿を変えたもの〈variant〉があれば、その定義。tower/FloorGuardians が setVariant する）。"""
    out = []
    for g in FL[floor].get("guardians", []):
        name = (g.get("variant") or g["enemy"]).split(":")[-1]
        if name in EN:
            out.append(name)
    return out


def boss_bodies(floor):
    room = FL[floor].get("boss_room") or {}
    b = (room.get("boss") or ":").split(":")[-1]
    return BOSS_BODIES.get(b, [b] if b in EN else [])


def boss_hp(floor, players):
    room = FL[floor]["boss_room"]
    k = room.get("hp_per_extra_player", 0.6)
    mn = room.get("hp_min_players", 1)
    mult = 1 + k * max(0, max(players, mn) - 1)
    return sum(EN[b]["stats"]["hp"] for b in boss_bodies(floor)) * ENEMY_HP * mult * BOSS_HP


def boss_attack_mult(floor, players):
    room = FL[floor]["boss_room"]
    return 1 + room.get("attack_per_extra_player", 0.1) * max(0, players - 1)


# ---------------------------------------------------------------- 経験値・お金
def exp_to_next(level):
    return G["exp"]["base"] * G["exp"]["growth"] ** level


def levels_from(level, exp):
    """level から exp をもらうと、いくつのレベルになるか（小数。上限 max_level）。"""
    lv = float(level)
    while exp > 0 and lv < G["max_level"]:
        need = exp_to_next(int(lv)) * (1 - (lv - int(lv)))
        if exp >= need:
            exp -= need
            lv = int(lv) + 1
        else:
            lv += exp / exp_to_next(int(lv))
            exp = 0
    return lv


def exp_share(exp, people=2):
    return math.ceil(exp / people * (1 + PARTY_EXP_BONUS * (people - 1)))


def price(item):
    if item in PRICES["prices"]:
        return PRICES["prices"][item]
    key = item.split(":")[-1]
    if key in EQ:
        d = EQ[key]
        return PRICES["rarity_base"].get(d.get("rarity", "common"), 30) * (1 + PRICES["level_step"] * d.get("required_level", 1))
    return 0


def loot_value(eid):
    """1体を倒したときに落ちる物の相場の合計（期待値。ノット）。"""
    name = eid.split(":")[-1]
    path = os.path.join(LOOT, name + ".json")
    total = 0.0
    if os.path.exists(path):
        for pool in load(path).get("pools", []):
            rolls = pool.get("rolls", 1)
            rolls = (rolls.get("min", 1) + rolls.get("max", 1)) / 2 if isinstance(rolls, dict) else rolls
            chance = 1.0
            for c in pool.get("conditions", []):
                if c.get("condition") == "minecraft:random_chance":
                    chance *= c.get("chance", 1.0)
            entries = [e for e in pool.get("entries", []) if e.get("type") == "minecraft:item"]
            weight = sum(e.get("weight", 1) for e in entries) or 1
            for e in entries:
                count = 1.0
                for fn in e.get("functions", []):
                    if fn.get("function") == "minecraft:set_count":
                        c = fn.get("count")
                        count = (c.get("min", 1) + c.get("max", 1)) / 2 if isinstance(c, dict) else c
                total += rolls * chance * e.get("weight", 1) / weight * count * price(e["name"])
    for r in EN[name].get("drops", {}).get("rare", []):
        total += r.get("chance", 0) / 100.0 * r.get("count", 1) * price(r["item"])
    return total


# ---------------------------------------------------------------- 1つの階
def reference_level(floor):
    lo, hi = FL[floor]["recommended_level"]
    return lo, hi, (lo + hi) // 2


def floor_report(floor):
    lo, hi, level = reference_level(floor)
    enter = {j: gear(j, floor - 1) for j in JOBS}
    own = {j: gear(j, floor) for j in JOBS}
    rep = {"floor": floor, "lo": lo, "hi": hi, "level": level, "enter": series_name(enter["knight"]), "own": series_name(own["knight"]),
           "flags": [], "hard": []}
    pk = player("knight", level, enter["knight"], ENTER_ENHANCE)
    pw = player("wizard", level, enter["wizard"], ENTER_ENHANCE)
    rep["knight"] = pk
    rep["wizard"] = pw
    rep["pair_field"] = pair(level, enter["knight"], enter["wizard"], ENTER_ENHANCE)
    rep["pair_boss"] = pair(level, own["knight"], own["wizard"], 0, boss=True)
    # 職業ごとの火力（くわしい計算。防御0・当てられる割合の前）
    rep["dps"] = {j: dps0(j, level, own[j], 0) for j in JOBS}
    rows = []
    for name, count in sorted(field_enemies(floor).items(), key=lambda kv: EN[kv[0]]["stats"]["hp"]):
        rows.append(enemy_row(floor, name, count, False, rep, pk, pw))
    for name in guardians(floor):
        rows.append(enemy_row(floor, name, 1, True, rep, pk, pw))
    rep["enemies"] = rows
    rep["boss"] = boss_row(floor, level, hi, own, rep)
    # 経験値とお金（2人で1周＋ボス1回）
    rep["exp_lap"] = sum(exp_share(EN[n]["exp"]) * c for n, c in field_enemies(floor).items()) \
        + sum(exp_share(EN[n]["exp"]) for n in guardians(floor))
    rep["exp_boss"] = sum(exp_share(EN[b]["exp"]) for b in boss_bodies(floor))
    rep["levels_once"] = levels_from(lo, rep["exp_lap"] + rep["exp_boss"]) - lo
    need = sum(exp_to_next(lv) for lv in range(lo, hi))
    rep["laps_to_hi"] = max(0.0, need - rep["exp_boss"]) / max(1.0, rep["exp_lap"])
    money = sum(loot_value(n) * c for n, c in field_enemies(floor).items()) + sum(loot_value(n) for n in guardians(floor))
    rep["money_lap"] = money * SHOP_BUYBACK
    rep["money_boss"] = sum(loot_value(b) for b in boss_bodies(floor)) * SHOP_BUYBACK
    rep["gear_price"] = {j: sum(price("amemaru:" + i) for i in own[j]) for j in JOBS}
    return rep


def enemy_row(floor, name, count, named, rep, pk, pw):
    e = EN[name]
    hp = e["stats"]["hp"] * ENEMY_HP * (1.0 if named else FIELD_HP)
    d = e["stats"]["defense"]
    ttk = hp / (rep["pair_field"] * mit(d) * UPTIME_FIELD)
    atk = e["stats"]["attack"]
    strong = max(powers(e).values() or [1.0])
    kn = atk * mit(pk["defense"]) / pk["hp"] * 100
    wz = atk * mit(pw["defense"]) / pw["hp"] * 100
    flags = []
    lo_t, hi_t = TARGET_NAMED if named else TARGET_NORMAL
    if not lo_t <= ttk <= hi_t:
        flags.append("倒す秒")
    if atk > 0:
        if not TARGET_HIT["knight"][0] <= kn <= TARGET_HIT["knight"][1]:
            flags.append("ナイトの1回")
        if not TARGET_HIT["wizard"][0] <= wz <= TARGET_HIT["wizard"][1]:
            flags.append("ウィザードの1回")
        if kn * strong > TARGET_STRONG["knight"] or wz * strong > TARGET_STRONG["wizard"]:
            flags.append("強い技")
        if wz * strong >= 100:
            rep["hard"].append("%d階 %s：強い技1回で、おすすめのレベルのウィザードの HP の %.0f%%" % (floor, e["name"], wz * strong))
    if flags:
        rep["flags"].append("%s（%s）" % (e["name"], "・".join(flags)))
    return {"name": e["name"], "named": named, "count": count, "hp": hp, "def": d, "ttk": ttk, "knight": kn, "wizard": wz,
            "strong": strong, "flags": flags}


def boss_minutes(floor, people, per_person):
    bodies = boss_bodies(floor)
    d = EN[bodies[0]]["stats"]["defense"]
    up = UPTIME_BOSS * UPTIME.get(bodies[0], 1.0)
    return boss_hp(floor, people) / (per_person * people * mit(d) * up) / 60.0


def boss_row(floor, level, hi, own, rep):
    room = FL[floor].get("boss_room")
    bodies = boss_bodies(floor)
    if not room or not bodies:
        return None
    main = EN[bodies[0]]
    per = rep["pair_boss"] / 2.0
    per_hi = pair(hi, own["knight"], own["wizard"], 0, boss=True) / 2.0
    target = BOSS_TARGET.get(floor)
    times = {n: boss_minutes(floor, n, per) for n in (1, 2, 4, 6, 8, 12)}
    enrage = room.get("enrage_seconds", 0) / 60.0
    flags = []
    res = {"name": "・".join(EN[b]["name"] for b in bodies), "hp2": boss_hp(floor, 2), "times": times, "enrage": enrage,
           "target": target, "flags": flags}
    if target:
        n, lo_t, hi_t = target
        t = boss_minutes(floor, n, per)
        res["target_time"] = t
        res["target_time_hi"] = boss_minutes(floor, n, per_hi)
        res["ratio"] = t / ((lo_t + hi_t) / 2.0)
        if not lo_t * 0.8 <= t <= hi_t * 1.25:
            flags.append("%d人で %.1f 分（想定 %d〜%d 分）" % (n, t, lo_t, hi_t))
        if enrage and t > enrage and bodies[0] != "sever_keeper":
            rep["hard"].append("%d階 %s：%d人で %.1f 分。怒るまで（%.0f 分）に倒せない" % (floor, main["name"], n, t, enrage))
    # ボスの技（防御の25%を通る・最大HPの5%×技の倍率は必ず削る）。人数2人の強さ
    pk = player("knight", level, own["knight"], 0)
    pw = player("wizard", level, own["wizard"], 0)
    atk = main["stats"]["attack"] * boss_attack_mult(floor, 2)
    pw_list = powers(main)
    fail = max(pw_list.values()) if pw_list else 1.0
    nova = pw_list.get("nova", 0.0)

    def hit(p, power):
        raw = atk * power * mit(p["defense"] * (1 - BOSS_PIERCE))
        return max(raw, p["hp"] * BOSS_FLOOR * power) / p["hp"] * 100

    res.update({"wizard_nova": hit(pw, nova) if nova else 0.0, "wizard_fail": hit(pw, fail), "knight_fail": hit(pk, fail),
                "fail_power": fail, "fail_name": max(pw_list, key=pw_list.get) if pw_list else "", "wizard_hp": pw["hp"]})
    if res["wizard_fail"] >= 100:
        flags.append("しくじりでウィザードが満タンから倒れる（%.0f%%）" % res["wizard_fail"])
        rep["hard"].append("%d階 %s：しくじり（%s・力%.1f）1回で、おすすめのレベルのウィザードの HP の %.0f%%"
                           % (floor, main["name"], res["fail_name"], fail, res["wizard_fail"]))
    if res["wizard_nova"] and not 30 <= res["wizard_nova"] <= 65:
        flags.append("大技でウィザードの %.0f%%（4割〜半分ほど）" % res["wizard_nova"])
    for f in flags:
        rep["flags"].append("ボス：" + f)
    return res


# ---------------------------------------------------------------- 20階の決戦
def finale_report():
    f = FL.get(20, {}).get("finale")
    if not f:
        return None
    rings = f.get("rings", [])
    k = f.get("hp_per_extra_player", 0.5)
    lo, hi, level = reference_level(20)
    own = {j: gear(j, 20) for j in JOBS}
    per_person = pair(level, own["knight"], own["wizard"], 0, boss=True) / 2.0
    out = []
    for people in (8, 16, 25):
        per = max(1, people // max(1, len(rings)))
        quota = 0.0
        d = 0
        for r in rings:
            e = enemy(r["projection"])
            d = e["stats"]["defense"]
            quota += e["stats"]["hp"] * (1 + k * max(0, per - 1)) * BOSS_HP
        pool = quota / 0.6
        each = per_person * mit(d) * UPTIME_BOSS
        out.append({"people": people, "per": per, "quota": quota, "pool": pool, "ring": quota / len(rings) / (each * per) / 60.0,
                    "rest": (pool - quota) / (each * people) / 60.0})
    return out


# ---------------------------------------------------------------- レベルの進み方
def progression(laps, need_scale=1.0):
    """1階から順に、どの階も「雑魚と名のある魔物を laps 周＋ボス1回」で進むと、着いたときのレベル（日にちの上限つき。
    n 階は n 日目に開くとする）。need_scale：レベルに要る経験値の倍率（決めていただくときの見比べ用）。クエストの経験値は入れない。"""
    caps = sorted((c["from_day"], c["level_cap"]) for c in G.get("chapters", []))
    day_caps = G.get("day_caps", [])
    out = {}
    lv = 1.0
    for floor in sorted(f for f in FL if f <= 19 and FL[f].get("boss_room")):
        cap = max([c for d, c in caps if d <= floor] or [G["max_level"]])
        if day_caps:
            # 12月24日：日ごとの上限（n 階は n 日目）
            cap = min(cap, day_caps[min(floor, len(day_caps)) - 1])
        lv = min(lv, cap)
        out[floor] = lv
        exp_lap = sum(exp_share(EN[n]["exp"]) * c for n, c in field_enemies(floor).items()) \
            + sum(exp_share(EN[n]["exp"]) for n in guardians(floor))
        exp_boss = sum(exp_share(EN[b]["exp"]) for b in boss_bodies(floor))
        lv = min(cap, levels_from(int(lv), (exp_lap * laps + exp_boss) / need_scale + (lv - int(lv)) * exp_to_next(int(lv))))
    return out


# ---------------------------------------------------------------- 出力
def main():
    check = "--check" in sys.argv
    reports = [floor_report(f) for f in sorted(FL) if f <= 19 and FL[f].get("boss_room")]
    hard = [h for r in reports for h in r["hard"]]
    if check:
        for line in hard:
            print("外れ：" + line)
        print("決めごとを破るもの：%d" % len(hard))
        sys.exit(1 if hard else 0)
    print_tables(reports)


def fmt(v, digits=0):
    return ("%." + str(digits) + "f") % v


def print_tables(reports):
    print("### 1. 人の強さ（おすすめのレベルのまん中・物差し）\n")
    print("| 階 | Lv（おすすめ） | 装備（雑魚 → ボス） | ナイト HP・防御・攻撃 | ウィザード HP・防御・魔力 | 2人の1秒あたり（雑魚 → ボス） |")
    print("| --- | --- | --- | --- | --- | --- |")
    for r in reports:
        k, w = r["knight"], r["wizard"]
        print("| %d | %d（%d〜%d） | %s+%d → %s | %s・%s・%s | %s・%s・%s | %s → %s |" % (
            r["floor"], r["level"], r["lo"], r["hi"], r["enter"], ENTER_ENHANCE, r["own"], fmt(k["hp"]), fmt(k["defense"]),
            fmt(k["attack"]), fmt(w["hp"]), fmt(w["defense"]), fmt(w["magic"]), fmt(r["pair_field"]), fmt(r["pair_boss"])))
    print("\n（1秒あたりは、防御0の的に、当てられる割合を掛ける前）\n")

    print("### 2. 職業ごとの火力（くわしい計算 `job_power.py`。物差しとは別）\n")
    print("| 階 | Lv | " + " | ".join(JOB_NAME[j] for j in JOBS) + " |")
    print("| --- | --- | " + " | ".join("---" for _ in JOBS) + " |")
    for r in reports:
        base = max(r["dps"].values())
        print("| %d | %d | %s |" % (r["floor"], r["level"], " | ".join(
            "%s（%d%%）" % (fmt(r["dps"][j]), r["dps"][j] / base * 100) for j in JOBS)))
    print("\n（その階の装備 +0 で、防御0の的を120秒たたいたときの1秒あたり。かっこは、その階でいちばん高い職業を100%）\n")

    print("### 3. 雑魚と名のある魔物（2人：ナイトとウィザード）\n")
    print("| 階 | 敵 | HP | 防御 | 2人で倒す秒 | 1回でナイトの | ウィザードの | 強い技の倍率 | 目標から外れる |")
    print("| --- | --- | --- | --- | --- | --- | --- | --- | --- |")
    for r in reports:
        for e in r["enemies"]:
            print("| %d | %s%s | %s | %s | %s | %s%% | %s%% | %s | %s |" % (
                r["floor"], e["name"], "（名）" if e["named"] else "×%d" % e["count"], fmt(e["hp"]), fmt(e["def"]), fmt(e["ttk"], 1),
                fmt(e["knight"]), fmt(e["wizard"]), fmt(e["strong"], 2), "・".join(e["flags"]) or "—"))
    print()

    print("### 4. ボス\n")
    print("| 階 | ボス | HP（2人） | 1人 | 2人 | 4人 | 8人 | 12人 | 想定（docs/boss_standard.md） | 想定の人数で | おすすめの上限のレベルで | 怒るまで | 大技でウィザードの | しくじりでウィザードの |")
    print("| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |")
    for r in reports:
        b = r["boss"]
        if not b:
            continue
        t = b["times"]
        target = b["target"]
        print("| %d | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s | %s |" % (
            r["floor"], b["name"], fmt(b["hp2"]), fmt(t[1], 1), fmt(t[2], 1), fmt(t[4], 1), fmt(t[8], 1), fmt(t[12], 1),
            ("%d人で %d〜%d 分" % target) if target else "—",
            ("%s 分（%d%%）" % (fmt(b["target_time"], 1), b["ratio"] * 100)) if target else "—",
            ("%s 分" % fmt(b["target_time_hi"], 1)) if target else "—",
            fmt(b["enrage"]) + " 分" if b["enrage"] else "—",
            fmt(b["wizard_nova"]) + "%" if b["wizard_nova"] else "—",
            "%s%%（%s・力%s）" % (fmt(b["wizard_fail"]), b["fail_name"], fmt(b["fail_power"], 1))))
    print("\n（分は、当てられる割合55%での物差しの目安。1人も2人ぶんのHP〈hp_min_players〉。かっこの%は、想定のまん中を100%）\n")

    fin = finale_report()
    if fin:
        print("### 5. 20階の決戦（四つの環の投影体と、NULL の共有HP）\n")
        print("| 人数 | 1つの環 | 受けもちの合計 | 共有HP | 環で削る分 | 残り（NULL）を全員で |")
        print("| --- | --- | --- | --- | --- | --- |")
        for x in fin:
            print("| %d | %d人 | %s | %s | %s 分 | %s 分 |" % (x["people"], x["per"], fmt(x["quota"]), fmt(x["pool"]), fmt(x["ring"], 1),
                                                       fmt(x["rest"], 1)))
        print()

    print("### 6. 経験値とお金（2人で1周＝雑魚と名のある魔物を1回ずつ）\n")
    print("| 階 | 1周の経験値（1人） | ボス1回 | おすすめの下限から、1周＋ボスで | 下限→上限に要る周 | 1周のお金（店の買い取り） | ボス1回 | その階の装備一式の相場 |")
    print("| --- | --- | --- | --- | --- | --- | --- | --- |")
    for r in reports:
        prices = r["gear_price"].values()
        print("| %d | %s | %s | +%s | %s | %s | %s | %s〜%s |" % (
            r["floor"], fmt(r["exp_lap"]), fmt(r["exp_boss"]), fmt(r["levels_once"], 1), fmt(r["laps_to_hi"], 1), fmt(r["money_lap"]),
            fmt(r["money_boss"]), fmt(min(prices)), fmt(max(prices))))
    print()
    print("### 7. レベルの進み方（どの階も同じ周の数で進んだとき、その階に着いたときのレベル）\n")
    cases = [(1, 1.0), (2, 1.0), (3, 1.0)]
    prog = {c: progression(*c) for c in cases}
    print("| 階 | おすすめ | 1周ずつ | 2周ずつ | 3周ずつ |")
    print("| --- | --- | --- | --- | --- |")
    for r in reports:
        f = r["floor"]
        cells = []
        for c in cases:
            lv = prog[c][f]
            mark = "（上）" if lv > r["hi"] + 0.5 else "（下）" if lv < r["lo"] - 0.5 else ""
            cells.append("%s%s" % (fmt(lv), mark))
        print("| %d | %d〜%d | %s |" % (f, r["lo"], r["hi"], " | ".join(cells)))
    if G.get("day_caps"):
        caps_text = "日ごとの上限：" + "・".join("%d日目 %d" % (i + 1, c) for i, c in enumerate(G["day_caps"]))
    else:
        caps_text = "日にちの上限：" + "・".join("%d日目から %d" % (c["from_day"], c["level_cap"]) for c in G.get("chapters", []))
    print("\n（" + caps_text
          + "。n 階は n 日目に開くとする。「上」はおすすめの上限より上、「下」は下限より下。クエストの経験値は入れていない）\n")

    print("### 8. 目標から外れたもの\n")
    for r in reports:
        if r["flags"]:
            print("- %d階：%s" % (r["floor"], "、".join(r["flags"])))
    hard = [h for r in reports for h in r["hard"]]
    print("\n決めごとを破るもの（`--check` で CI を止める）：%d" % len(hard))
    for h in hard:
        print("- " + h)


if __name__ == "__main__":
    main()
