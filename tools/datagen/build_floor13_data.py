"""13階「崩壊した研究都市」のデータ（敵・落とし物・宝箱・物語・13日目のエルネストの会話とクエスト・素材・言葉）を書き出す
（12月1日。Phase 8 その12）。

  python3 tools/mapgen/build_floor13.py        # 先に floors/floor13.json を作る
  python3 tools/datagen/build_floor13_data.py
  python3 tools/datagen/add_party_attacks.py   # ボスの全員を狙う技（一斉の印・大技）を書き足す

Phase 0-A 9章の13階（確定）：接続研究院の都市。折れた空中回廊、光る古代文字の看板、講義棟。椅子に白衣がかかったまま時が止まって
いる。雑魚は警備機兵ウォーデン・失敗作（実験で生まれた、ロスト混じりの合成獣）・ログゴースト（最後の言葉を繰り返す研究者の残響）・
浮遊観測球。ボスは記録管理機アーキビスト（侵入者を「不要な記録」として削除しようとする。3つの区画から認証鍵を集めると止まる）。
ギミックは記録の再構成（都市中に散った記録の欠片を、パーティで手分けして集める。tower/archive/ArchiveService）。古代記録は
「全域同期計画・概要書」（records/f13_sync_plan.json）・「管理者開発記録」（f13_admin_log.json。NULLの誕生）・「観測環」という名前
だけが出る記録（f13_ring_memo.json「接続研究院の備忘録」。伏線）。物語は13日目：大断絶の真相に近づく。ロストの侵食：建物の一部が
まるごと白く欠けている。

13日目の流れ【補完】：
  1. 欠片を拾い集め、中央広場の再構成台で記録を再構成する（ArchiveService が、台のそばの人に記録の文を見せ、記録帳に残し、
     物語の場所 archive_plan・archive_admin・archive_ring を流す）。読んだ人に、本人の物語フラグ ch3/read_* と、クエスト
     「研究都市の記録」（city_records。13階の古代記録を3つ）
  2. 3つ読んで街のエルネストに話す（会話 ernesto/sync_plan）：解読して「実に、実に興味深い！」……そして青ざめる（0-A 8章の
     エルネスト「13〜14日目 大断絶の真相に青ざめる」）

明かす順番（Phase 0-A 11章からの決まり）に合わせる（12月1日に確かめた）：
  - 13日目に出してよい：「全域同期」「実験の内容」（全域同期計画の中身）・NULLの誕生と本来の役割（痛みを数え、ゼロに近づける
    管理者。人を守るために作られた）
  - 大断絶の原因が全域同期の実験だったことは、13日目は「におわせる」だけ（△。はっきり言うのは14日目）
  - NULLの過去（優しかった頃・実験への反対）は、16〜17日目まで出さない
  - 14日目までは「召喚」「呼ばれた」「選ばれた」、17日目までは「最終断絶」を言葉に出さない（「呼」の字も使わない）
"""
import json
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import DATA, DEFS, LANG, REPO, pool, st, write  # noqa: E402
from build_floor6_data import choice, flags, sub  # noqa: E402

FLOOR = 13
ASSETS = os.path.join(REPO, "src/main/resources/assets/amemaru")
NG_WORDS = ("召喚", "呼", "選ばれた", "最終断絶", "NULLの心", "切り離された")


def enemy(comment, name, level, desc, stats, exp, skills, behavior, loot, rare, model=None, pity=None, bestiary=True, lost=False):
    d = OrderedDict()
    d["_comment"] = comment
    d["name"] = name
    if model:
        d["model"] = model
    d["floor"] = FLOOR
    d["level"] = level
    d["description"] = desc
    d["stats"] = stats
    d["exp"] = exp
    d["skills"] = skills
    d["behavior"] = behavior
    if loot is not None:
        drops = OrderedDict([("loot_table", "amemaru:entities/" + loot)])
        if pity is not None:
            drops["pity"] = pity
        drops["rare"] = rare
        d["drops"] = drops
    if lost:
        d["lost"] = True
    if not bestiary:
        d["bestiary"] = False
    return d


# 研究の都の色：蒼（魔力）と紫（MP）の結晶果
FRUITS = [{"item": "amemaru:crystal_fruit_azure", "chance": 0.6}, {"item": "amemaru:crystal_fruit_violet", "chance": 0.3}]
SHARD = [{"item": "amemaru:archive_core_shard", "chance": 0.8}]

ENEMIES = OrderedDict()
ENEMIES["warden"] = enemy(
    "警備機兵ウォーデン（13階の雑魚。Phase 0-A 9章の13階「警備機兵ウォーデン」。enemy/archive/Warden.java）。警棒の打ちつけ（baton。"
    "前の扇。当たると bind_seconds 秒、足が重くなる）。盾：前（front_angle）から受けるダメージは × front_taken。背中の核（後ろ "
    "back_angle）は × back_taken。数値は【補完】",
    "警備機兵ウォーデン", 53,
    "接続研究院を守っていた、白い装甲の警備の機兵。左腕に大きな盾、右手に拘束の警棒。背中の動力の核だけが、青くむき出しに"
    "なっている。……守るべき研究員は、もう一人もいないのに。",
    st(5600, 336, 46, 0.22, 24, 14), 110,
    OrderedDict([("baton", {"power": 1.15, "windup": 0.9, "cooldown": 2.4, "range": 2.8, "angle": 100})]),
    OrderedDict([("front_taken", 0.4), ("front_angle", 80), ("back_taken", 1.5), ("back_angle", 80), ("bind_seconds", 1.5)]),
    "warden", FRUITS + SHARD)
ENEMIES["warden_cast"] = enemy(
    "警備統括機が合図で集めた応援の機兵（図鑑には出さない。Warden.CAST）。統括機が倒れると止まる。落とし物はない。数値は【補完】",
    "応援の警備機兵", 53,
    "警備統括機の合図で駆けつけた、応援の警備機兵。装甲の塗りが新しい。統括機が倒れると、その場で止まってしまう。",
    st(3400, 320, 36, 0.26, 24, 16), 40,
    OrderedDict([("baton", {"power": 1.0, "windup": 0.9, "cooldown": 2.6, "range": 2.6, "angle": 100})]),
    OrderedDict([("front_taken", 0.4), ("front_angle", 80), ("back_taken", 1.5), ("back_angle", 80), ("bind_seconds", 1.0)]),
    None, None, model="amemaru:warden", bestiary=False)
ENEMIES["warden_supervisor"] = enemy(
    "警備統括機（13階の名のある魔物。北西の警備詰所の司令室の守り手）。大きな警備機兵。summon（応援の警備機兵 warden_cast を count 体"
    "集める。cooldown 秒ごと）。数値は【補完】",
    "警備統括機", 56,
    "警備詰所の司令室に立つ、ひときわ大きな警備機兵。肩の灯がともると、都市じゅうの機兵が駆けつけてくる。胸の札には"
    "「警備統括」とだけ刻まれている。",
    st(36000, 352, 48, 0.22, 28, 16), 820,
    OrderedDict([
        ("baton", {"power": 1.35, "windup": 0.9, "cooldown": 2.2, "range": 3.2, "angle": 110}),
        ("summon", {"power": 0.0, "windup": 1.5, "cooldown": 18.0, "range": 22.0, "count": 2}),
    ]),
    OrderedDict([("front_taken", 0.4), ("front_angle", 80), ("back_taken", 1.5), ("back_angle", 80), ("bind_seconds", 2.0),
                 ("scale", 1.4)]),
    "warden", [{"item": "amemaru:archive_core_shard", "chance": 40.0}, {"item": "amemaru:warden_plate", "chance": 60.0},
               # 12月1日：13階のレアのお守り「統括機の認証札」（5%。tools/datagen/build_floor_accessories.py）
               {"item": "amemaru:supervisor_pass", "chance": 5.0},
               {"item": "amemaru:crystal_fruit_azure", "chance": 6.0}], model="amemaru:warden")
ENEMIES["failed_chimera"] = enemy(
    "失敗作（13階の雑魚。Phase 0-A 9章の13階「失敗作（実験で生まれた、ロスト混じりの合成獣）」。enemy/archive/FailedChimera.java）。"
    "爪（claw。前の扇。当たると fade_chance の確率でロスト状態「薄れ」fade_seconds 秒）。flicker_interval 秒ごとに flicker_seconds 秒、"
    "体じゅうが白くちらつき、そのあいだ受けるダメージは × flicker_taken。数値は【補完】",
    "失敗作", 53,
    "研究院の実験で生まれた、つぎはぎの体の獣。ところどころが白く抜けていて、ときどき体じゅうが白くちらつく。ちらついている間は、"
    "打っても手ごたえがない。",
    st(5200, 334, 34, 0.30, 24, 14), 106,
    OrderedDict([("claw", {"power": 1.2, "windup": 0.8, "cooldown": 2.2, "range": 2.8, "angle": 110})]),
    OrderedDict([("flicker_interval", 10.0), ("flicker_seconds", 3.0), ("flicker_taken", 0.3), ("fade_chance", 0.25),
                 ("fade_seconds", 6.0)]),
    "failed_chimera", FRUITS + SHARD, lost=True)
ENEMIES["fused_chimera"] = enemy(
    "融けあった失敗作（13階の名のある魔物。北東の飼育区画の強敵の道の奥、いちばん奥の檻の守り手。改善計画 B-8 の第3章「強敵の道の奥に"
    "隠しボス」）。roar（白い咆哮。まわりの円。当たるとロスト状態「薄れ」）。倒すと、檻の失敗作が散る（階の定義の route.scatter）。"
    "数値は【補完】",
    "融けあった失敗作", 56,
    "飼育区画のいちばん奥の檻で、いくつもの失敗作が融けあってしまったもの。白い咆哮を浴びると、自分の輪郭まで薄れていく。"
    "檻の札に書かれた番号は、ひとつではなかった。",
    st(40000, 356, 38, 0.28, 30, 18), 860,
    OrderedDict([
        ("claw", {"power": 1.4, "windup": 0.8, "cooldown": 2.0, "range": 3.4, "angle": 120}),
        ("roar", {"power": 1.2, "windup": 1.6, "cooldown": 14.0, "range": 6.0}),
    ]),
    OrderedDict([("flicker_interval", 9.0), ("flicker_seconds", 3.0), ("flicker_taken", 0.3), ("fade_chance", 0.35),
                 ("fade_seconds", 6.0), ("scale", 1.6)]),
    "failed_chimera", [{"item": "amemaru:archive_core_shard", "chance": 40.0}, {"item": "amemaru:chimera_hide", "chance": 60.0},
                       # 12月1日：13階のレアのお守り「檻の番号札」（5%。tools/datagen/build_floor_accessories.py）
                       {"item": "amemaru:cage_number_tag", "chance": 5.0},
                       {"item": "amemaru:crystal_fruit_violet", "chance": 6.0}], model="amemaru:failed_chimera", lost=True)
ENEMIES["log_ghost"] = enemy(
    "ログゴースト（13階の雑魚。Phase 0-A 9章の13階「ログゴースト（最後の言葉を繰り返す研究者の残響）」。enemy/archive/LogGhost.java）。"
    "宙に浮き、光の文字を撃つ（needle。1階の結晶蜂と同じ動き。当たると silence_chance の確率でロスト状態「静寂」silence_seconds 秒）。"
    "まわり speak_range に人がいると、ときどき最後の言葉をくり返す（言葉 message.amemaru.log_ghost.line0〜5）。数値は【補完】",
    "ログゴースト", 52,
    "白衣の研究者の残響。足はなく、胸の前に抱えた光の板に、文字が流れつづけている。近くに人がいると、最後の言葉を、何度でも"
    "くり返す。",
    st(2600, 320, 18, 0.28, 24, 14), 94,
    OrderedDict([("needle", {"power": 0.95, "windup": 0.8, "cooldown": 2.6, "range": 12.0, "speed": 0.9})]),
    OrderedDict([("keep_distance", 6), ("hover_height", 1.2), ("silence_chance", 0.3), ("silence_seconds", 5.0), ("speak_range", 12.0)]),
    "log_ghost", FRUITS + SHARD, lost=True)
ENEMIES["log_ghost_carrier"] = enemy(
    "記録の写しを抱えたログゴースト（13階の追跡のできごと【提案】）。ログゴーストの見た目を借りる。だれも襲わない（attack 0・"
    "aggro_range 0・技なし）。人が気づく距離に入るか傷つくと、講義棟の控え室の暗がり（巣）へ飛んで逃げる。巣に着く前に倒すと、"
    "ごほうび。数値は【補完】",
    "記録の写しを抱えたログゴースト", 52,
    "記録の写しを、大事そうに抱えたログゴースト。人の気配を感じると、講義棟の控え室の暗がりへ逃げていく。",
    st(2600, 0, 18, 0.34, 18, 0), 60, OrderedDict(),
    OrderedDict([("keep_distance", 4), ("hover_height", 1.2), ("speak_range", 10.0), ("scale", 1.1)]),
    "log_ghost", [{"item": "amemaru:crystal_fruit_azure", "chance": 3.0}], model="amemaru:log_ghost", bestiary=False, lost=True)
ENEMIES["observer_orb"] = enemy(
    "浮遊観測球（13階の雑魚。Phase 0-A 9章の13階「浮遊観測球」。enemy/archive/ObserverOrb.java）。宙に浮き、レンズから光の針を撃つ"
    "（needle）。観測（scan：狙った人をレンズの光で mark_seconds 秒照らす。まわり ally_range の敵は照らされた人を狙い、haste_seconds 秒"
    "速くなる）。数値は【補完】",
    "浮遊観測球", 52,
    "研究院の空を見張っていた観測の球。白い外殻のまん中に、青く光る大きなレンズ。まわりを細い環が回っている。レンズの光に"
    "照らされた者は、まわりの敵にすぐ見つかってしまう。",
    st(2400, 316, 18, 0.30, 26, 16), 92,
    OrderedDict([
        ("needle", {"power": 0.9, "windup": 0.8, "cooldown": 2.6, "range": 13.0, "speed": 1.1}),
        ("scan", {"power": 0.0, "windup": 0.6, "cooldown": 12.0, "range": 14.0}),
    ]),
    OrderedDict([("keep_distance", 7), ("hover_height", 3.5), ("mark_seconds", 6.0), ("haste_seconds", 6.0), ("ally_range", 12.0),
                 ("scan_range", 14.0)]),
    "observer_orb", FRUITS + SHARD)


def archivist_rare():
    # ボスのレア「記録者の眼鏡」（Phase 0-A 20章の13階のボスのレア「記録者の眼鏡（頭：古代記録の場所が光って見える）」4%。出ないと
    # 少しずつ出やすくなる）。品の定義は tools/datagen/build_gear_porcelain.py（13階の装備と一緒に。12月1日）
    return [{"item": "amemaru:recorder_glasses", "chance": 4, "rarity": "epic"},
            {"item": "amemaru:archive_core_shard", "chance": 100, "count": 2, "pity": False},
            {"item": "amemaru:crystal_fruit_azure", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_violet", "chance": 20, "pity": False},
            {"item": "amemaru:crystal_fruit_gold", "chance": 15, "pity": False}]


ENEMIES["archivist"] = enemy(
    "13階のボス、記録管理機アーキビスト（Phase 0-A 9章の13階「記録管理機アーキビスト。侵入者を『不要な記録』として削除しようとする。"
    "3つの区画から認証鍵を集めると止まる」。enemy/boss/Archivist.java）。12月1日の基準（docs/boss_standard.md）で作った。技：slam（書架の"
    "打ちつけ。前の扇。angle）・ring（索引の環。まわりの円。押し返す push）・rain（索引の雨。みんなの足もと radius）・delete（削除の光。"
    "ひとりに『不要な記録』の印。windup のあと、円 radius の中の人みなで一撃を分ける。ひとりなら × alone、何人かなら × group ÷ 人数）・"
    "lock（第2段階から。区画の封鎖：光の殻（受けるダメージ × shield_taken）。三つの区画の認証台に鍵が出る。台に乗ると鍵を手にし"
    "（運ぶ人は足が遅い。carry_slow）、まん中の端末へ運ぶと差しこまれる。三つそろうと stop_seconds 秒止まり、受けるダメージ × "
    "stop_taken。seconds 秒のうちにそろわなければ、削除の波（みんなに power）。cooldown 秒ごと）・purge（第3段階。全削除の秒読み。"
    "seconds 秒のうちにそろわなければ、認証台のそば safe_radius の外の人に power。そろえば stop_seconds 秒止まる）。数値は【補完】",
    "記録管理機アーキビスト", 59,
    "大記録庫を守る、書架と光の板でできた大きな管理機。まん中の青いレンズの目で、記録を一つずつ読んでいる。不要と決めた記録は、"
    "ためらいなく削除する。……入ってきた者も、記録のひとつとして。",
    st(210000, 312, 32, 0.12, 64, 48), 4600,
    OrderedDict([
        ("slam", {"power": 1.2, "windup": 1.0, "anim_windup": 0.9, "cooldown": 3.6, "range": 6.5, "angle": 100}),
        ("ring", {"power": 1.3, "windup": 1.4, "anim_windup": 1.2, "cooldown": 13.0, "range": 7.5, "push": 1.0, "first": 6.0}),
        ("rain", {"power": 1.1, "windup": 2.0, "anim_windup": 1.2, "cooldown": 16.0, "range": 40.0, "radius": 2.6, "first": 10.0}),
        ("delete", {"power": 2.2, "windup": 4.0, "anim_windup": 4.0, "cooldown": 22.0, "range": 40.0, "radius": 3.0, "alone": 1.6,
                    "group": 1.2, "first": 14.0}),
        ("lock", {"power": 1.4, "windup": 0.0, "cooldown": 45.0, "range": 0.0, "seconds": 40.0, "shield_taken": 0.15, "carry_slow": 1,
                  "stop_seconds": 8.0, "stop_taken": 1.6}),
        ("purge", {"power": 2.6, "windup": 0.0, "cooldown": 50.0, "range": 0.0, "seconds": 25.0, "safe_radius": 3.2,
                   "stop_seconds": 10.0}),
    ]),
    OrderedDict([("hp_bars", 5)]),
    "archivist", archivist_rare(), pity=True)

LOOT = {
    "warden": [pool("amemaru:warden_plate", 0.6), pool("amemaru:research_paper", 0.3), pool("amemaru:signal_crystal", 0.1)],
    "failed_chimera": [pool("amemaru:chimera_hide", 0.6, 1, 2), pool("amemaru:research_paper", 0.25),
                       pool("amemaru:echo_fragment", 0.05)],
    "log_ghost": [pool("amemaru:ghost_ink", 0.6), pool("amemaru:research_paper", 0.35), pool("amemaru:echo_fragment", 0.04)],
    "observer_orb": [pool("amemaru:lens_shard", 0.6), pool("amemaru:signal_crystal", 0.15), pool("amemaru:research_paper", 0.2)],
    "archivist": [pool("amemaru:research_paper", None, 4, 6), pool("amemaru:archive_core_shard", None, 1, 2),
                  pool("amemaru:signal_crystal", None, 2, 4), pool("amemaru:lens_shard", 0.8, 1, 2), pool("amemaru:knot_cord", 0.6, 1, 2),
                  pool("amemaru:clear_echo", 0.5)],
}


def e(item, weight, lo=1, hi=1, roll=False):
    x = OrderedDict([("type", "minecraft:item"), ("name", item), ("weight", weight)])
    fns = []
    if hi > 1 or lo > 1:
        fns.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if roll:
        fns.append({"function": "amemaru:roll_accessory"})
    if fns:
        x["functions"] = fns
    return x


# 13階のアクセサリー（12月1日。tools/datagen/build_floor_accessories.py）。選ぶ宝箱（道具箱）・奥の宝箱に入る（11・12階と同じ）
F13_ACCESSORIES = ["amemaru:porcelain_battle_ring", "amemaru:porcelain_wisdom_ring", "amemaru:lens_necklace",
                   "amemaru:signal_bracelet", "amemaru:index_card_charm", "amemaru:record_clasp"]


def chest_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:research_paper", 14, 1, 3), e("amemaru:warden_plate", 12, 1, 3), e("amemaru:chimera_hide", 12, 1, 3),
                         e("amemaru:ghost_ink", 12, 1, 3), e("amemaru:lens_shard", 10, 1, 3), e("amemaru:signal_crystal", 6, 1, 2),
                         e("amemaru:knot_cord", 9, 1, 2), e("amemaru:polishing_powder", 8, 1, 3), e("minecraft:bread", 6, 1, 3),
                         e("amemaru:echo_fragment", 5)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.14}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:crystal_fruit_azure", "weight": 3},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_violet", "weight": 2},
                                     {"type": "minecraft:item", "name": "amemaru:crystal_fruit_white", "weight": 1}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.15}]},
        ],
    }


def deep_table():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 4, "max": 6},
             "entries": [e("amemaru:research_paper", 18, 2, 4), e("amemaru:warden_plate", 14, 2, 4), e("amemaru:lens_shard", 14, 2, 4),
                         e("amemaru:signal_crystal", 12, 1, 3), e("amemaru:polishing_powder", 8, 1, 3), e("amemaru:echo_fragment", 6)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:archive_core_shard"}]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F13_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.5}]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:clear_echo"}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.35}]},
        ],
    }


def choice_medicine():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:healing_potion_medium", 20, 1, 2), e("amemaru:antidote", 12, 2, 3), e("amemaru:mana_water_medium", 18, 1, 2),
                         e("amemaru:herb_tea", 12, 1, 2), e("amemaru:healing_potion_small", 10, 1, 2)]},
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "amemaru:healing_potion_medium",
                                      "functions": [{"function": "minecraft:set_count", "count": 2}]}],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.5}]},
        ],
    }


def choice_tools():
    return {
        "type": "minecraft:chest",
        "pools": [
            {"rolls": {"type": "minecraft:uniform", "min": 3, "max": 5},
             "entries": [e("amemaru:research_paper", 20, 3, 5), e("amemaru:warden_plate", 16, 3, 5), e("amemaru:lens_shard", 14, 2, 4),
                         e("amemaru:signal_crystal", 10, 1, 2), e("amemaru:echo_fragment", 8)]},
            {"rolls": 1, "entries": [e(a, 3 if "ring" in a else 2, roll=True) for a in F13_ACCESSORIES],
             "conditions": [{"condition": "minecraft:random_chance", "chance": 0.4}]},
        ],
    }


# ================================================================ 物語（13日目）

# Phase 0-A 11章の「物語フラグの案」の sync_plan（13階の計画書を読む）
READ_PLAN = "amemaru:ch3/sync_plan"
READ_ADMIN = "amemaru:ch3/read_admin_log"
READ_RING = "amemaru:ch3/read_ring_memo"
ERNESTO_SEEN = "amemaru:story/ernesto_sync_plan_seen"
ERNESTO_PALE = "amemaru:ch3/ernesto_pale"
CITY_QUEST = "amemaru:city_records"


def zone_event(zid, title, comment, steps, conditions):
    return OrderedDict([
        ("_comment", comment),
        ("title", title),
        ("trigger", OrderedDict([("type", "amemaru:floor_zone"), ("floor", FLOOR), ("zone", zid)])),
        ("scope", "player"),
        ("once", False),
        ("replayable", True),
        ("conditions", conditions),
        ("steps", steps),
    ])


def story():
    out = OrderedDict()
    out["enter"] = OrderedDict([
        ("_comment", "初めて13階に入ったとき（本人だけ）。接続研究院の都市。折れた空中回廊、光る古代文字の看板、講義棟。椅子に白衣がかかった"
                     "まま時が止まっている（Phase 0-A 9章の13階）。記録の再構成の手引き。台詞は【補完】"),
        ("title", "崩壊した研究都市"),
        ("trigger", OrderedDict([("type", "amemaru:floor_enter"), ("floor", FLOOR)])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:sound"), ("sound", "minecraft:block.beacon.ambient"), ("volume", 0.9), ("pitch", 0.7)]),
            OrderedDict([("type", "amemaru:title"), ("title", "第3章　灼熱の深層"), ("subtitle", "13階　崩壊した研究都市"), ("ticks", 110)]),
            sub("夜のように暗い天井の下に、白い石の都市が広がっていた。光る古代文字の看板が、誰もいない通りを照らしている。", 130),
            sub("椅子の背に、白衣がかかったまま。……ここだけ、時が止まっているようだ。", 120),
            sub("都市の記録は砕けて、あちこちに散っている。欠片を拾い集め、中央広場の再構成台で、読める形に戻そう。", 130, False),
        ]),
    ])
    zones = [
        ("avenue", "研究院の大通り", "研究院の大通り（本人だけ。一人一度）。光る古代文字の看板と、折れた空中回廊の切れはし【補完】",
         ["大通りの両わきに、白い建物が並んでいる。壁の看板で、古代の文字が青く光っている。",
          "頭の上を、空中回廊が渡っている。……まん中で、ぽっきりと折れたまま。"]),
        ("lecture", "講義棟", "講義棟（本人だけ。一人一度）。段の椅子に白衣・黒板・ログゴースト【補完】",
         ["段になった椅子が、教壇を囲んでいる。どの椅子の背にも、白衣がかかったままだ。",
          "黒板に、最後の講義の題が残っている。教壇のそばで、白い影が、同じ言葉をくり返している。"]),
        ("dorm", "研究員の寮", "研究員の寮（本人だけ。一人一度）。談話室の青い魂のたき火（休み処）【補完】",
         ["寮の談話室。青い魂のたき火が、静かに燃えている。ここなら、ひと息つける。",
          "机の上に、書きかけの手紙。あて名の所だけ、白くかすれて読めない。"]),
        ("plaza", "中央広場", "中央広場（本人だけ。一人一度）。再構成台と、半分白く欠けた噴水【補完】",
         ["広場のまん中に、光の板を組んだ台がある。都市の案内板にあった、再構成台だ。",
          "噴水は半分が白く欠けて、水のない水盤だけが残っている。",
          "欠片は、誰が拾っても、みんなの分になる。手分けして集めて、この台に手をかざそう。"]),
        ("skyway", "折れた空中回廊", "折れた空中回廊（本人だけ。一人一度）。まん中の折れ目と、白く欠けた東寄り【補完】",
         ["建物と建物をつなぐ、空中の回廊。下の広場が、ずいぶん小さく見える。",
          "回廊は、まん中で折れている。東の方は、白く欠けて消えていた。……足もとに気をつけよう。"]),
        ("stacks", "記録保管庫", "記録保管庫（本人だけ。一人一度）。本棚の迷路と浮遊観測球・防衛のできごとの閲覧台【補完】",
         ["背の高い書架が、迷路のように並んでいる。書架の間を、宙に浮いた観測球が見張っている。",
          "閲覧台の上の記録を、白い獣がかじっていた跡がある。……ここの記録は、守らないと消えてしまう。"]),
        ("observatory", "観測塔", "観測塔（本人だけ。一人一度）。らせん階段の上の展望と、記録室の帳面【補完】",
         ["細い塔が、天井の暗がりへ伸びている。らせん階段の上に、大きな望遠鏡が見える。",
          "記録室の帳面に、同じ言葉が何度も出てくる。「観測環」。……何のことだろう。"]),
        ("security", "警備詰所", "警備詰所（本人だけ。一人一度）。見張りの部屋と、警備機兵【補完】",
         ["暗い画面が並ぶ、見張りの部屋。光る点が、都市の地図の上を、今もゆっくり動いている。",
          "白い装甲の機兵が、持ち場を守りつづけている。盾の正面からでは、歯が立たない。背中に回りこもう。"]),
        ("lab", "飼育区画", "飼育区画（本人だけ。一人一度）。失敗作の檻と、強敵の道【補完】",
         ["鉄格子の檻が並んでいる。中にいるのは、つぎはぎの体の獣だ。ところどころが、白く抜けている。",
          "檻の札には、番号だけが書かれている。名前は、ひとつもない。"]),
        ("white", "白く欠けた区画", "白く欠けた区画（本人だけ。一人一度）。ロストの侵食「建物の一部がまるごと白く欠けている」。中継の灯から"
                                    "遠い深い所（改善計画 B-8 の第3章「撤退か前進か」）【補完】",
         ["建物が、まるごと白く欠けている。欠けた所の向こうには、何もない。",
          "ここは、中継の灯から遠い。進むか、引き返すか。……決めるのは、自分たちだ。"]),
        ("admin", "管理棟", "管理棟（本人だけ。一人一度）。受付の広間と、管理者開発室【補完】",
         ["管理棟の受付。壁の掲示板に、色あせた日程表が貼られたままだ。",
          "奥の部屋で、画面がひとつだけ光っている。扉の札には「管理者開発室」とある。"]),
        ("front", "記録庫の前室", "記録庫の前室（本人だけ。一人一度）。記録庫の大扉と三つの錠・休み処【補完】",
         ["記録庫の大扉。扉の上に、三つの錠が並んでいる。",
          "三つの記録を再構成すれば、錠は光る。……扉の向こうから、低い駆動の音が聞こえる。"]),
        ("arena", "大記録庫", "大記録庫（本人だけ。一人一度）。ボスの前の物語【補完】",
         ["円い大広間を、天井まで届く書架がぐるりと囲んでいる。三つの区画に、認証台が見える。",
          "まん中で、書架と光の板でできた管理機が、青いレンズの目を開いた。",
          "管理機「侵入者を確認。……不要な記録として、削除します」"]),
    ]
    for zid, title, comment, lines in zones:
        flag = "amemaru:story/city_%s_seen" % zid
        steps = [sub(t, 120) for t in lines[:-1]] + [sub(lines[-1], 120, False), flags(flag)]
        out[zid] = zone_event(zid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    # 記録の再構成（ArchiveService が、再構成台のそばの人に流す。記録の文そのものは、台が古代記録として見せる）
    records = [
        ("plan", "全域同期計画", READ_PLAN,
         "「全域同期計画・概要書」を再構成したとき（台のそばの人。一人一度。ArchiveService が物語の場所 archive_plan として流す）。"
         "Phase 0-A 9章の13階の古代記録（全員の心を完全につなげる計画＝過ち3）。13日目は、大断絶とのつながりを「におわせる」だけ。"
         "本人の物語フラグ ch3/sync_plan（0-A 11章の物語フラグの案）と、クエスト city_records。台詞は【補完】",
         ["再構成台の光が、静かにおさまった。頁の終わりに、計画書の日付が刻まれている。",
          "古い暦の日付だ。……どこかで聞いた年のような気がする。",
          "全員の心を、ひとつに。この計画は、どうなったのだろう。街のエルネストに、見せに行こう。"]),
        ("admin", "管理者の誕生", READ_ADMIN,
         "「管理者開発記録」を再構成したとき（台のそばの人。一人一度。物語の場所 archive_admin）。NULLの誕生と本来の役割（13日目に"
         "出してよい）。NULLの過去（優しかった頃・実験への反対）は出さない（16〜17日目）。本人の物語フラグ ch3/read_admin_log と、"
         "クエスト city_records。台詞は【補完】",
         ["管理者、NULL。……10階の通信の装置で聞いた、あの名だ。",
          "痛みを数え、ゼロに近づける役目。はじめは、人を守るための管理者だったのだろうか。",
          "頁の終わりに、起動試験に立ち会った人たちの名前が並んでいる。どの名前も、白くかすれて読めない。"]),
        ("ring", "観測環", READ_RING,
         "「接続研究院の備忘録」を再構成したとき（台のそばの人。一人一度。物語の場所 archive_ring）。「観測環」という名前だけが出る"
         "（伏線。何を観測していたのかは書かない）。本人の物語フラグ ch3/read_ring_memo と、クエスト city_records。台詞は【補完】",
         ["観測環。……観測塔の帳面にも、この名前だけがあった。",
          "何を観測していたのかは、どこにも書かれていない。"]),
    ]
    for rid, title, flag, comment, lines in records:
        steps = [OrderedDict([("type", "amemaru:wait"), ("ticks", 50)])]
        steps += [sub(t, 130) for t in lines[:-1]]
        steps += [flags(flag), OrderedDict([("type", "amemaru:start_quest"), ("quest", CITY_QUEST)]), sub(lines[-1], 130, False)]
        out["archive_" + rid] = zone_event("archive_" + rid, title, comment, steps, OrderedDict([("flags_none", [flag])]))
    out["first_kill"] = OrderedDict([
        ("_comment", "13階のボスの初撃破（倒したパーティの画面だけ。サーバー全体には知らせが出る）。記録を守りつづけた管理機の最期。"
                     "物語フラグ ch3/archivist_down（サーバー全体）。台詞は【補完】"),
        ("title", "記録管理機アーキビスト"),
        ("trigger", OrderedDict([("type", "amemaru:floor_first_kill"), ("floor", FLOOR)])),
        ("scope", "party"),
        ("once", True),
        ("replayable", True),
        ("steps", [
            OrderedDict([("type", "amemaru:wait"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:hud"), ("hide", True)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "none"), ("to", "black"), ("ticks", 30)]),
            OrderedDict([("type", "amemaru:fade"), ("from", "black"), ("to", "none"), ("ticks", 60)]),
            OrderedDict([("type", "amemaru:title"), ("title", "崩壊した研究都市　踏破"), ("subtitle", "第3章　灼熱の深層"), ("ticks", 110)]),
            sub("青いレンズの目が、ゆっくりと暗くなった。管理機は、書架の輪のまん中で動きを止めた。", 120),
            sub("最後に、管理機の板に、一行だけ文字が流れた。「記録を、保存しますか」", 140),
            sub("……誰に向けた問いだったのだろう。都市の記録を、ずっとひとりで守ってきた管理機だった。", 140),
            sub("大記録庫の北で、次の階への円が、青く光りはじめた。", 110),
            OrderedDict([("type", "amemaru:hud"), ("hide", False)]),
            flags("amemaru:ch3/archivist_down", server=True),
        ]),
    ])
    return out


# ================================================================ 13日目：エルネスト（会話）

def dialogues():
    out = OrderedDict()
    out[("ernesto", "sync_plan")] = OrderedDict([
        ("_comment", "13日目（day_min 13）に、13階の記録を3つ読んだ人（ch3/sync_plan・read_admin_log・read_ring_memo）がエルネストと"
                     "話す。記録を解読し、全域同期計画に「実に、実に興味深い！」……そして青ざめる（0-A 8章のエルネスト「13〜14日目 大断絶の"
                     "真相に青ざめる」）。大断絶とのつながりは日付が近いことに気づくだけ（13日目は△。はっきりするのは14日目）。NULLは誕生と"
                     "本来の役割だけ（過去は16〜17日目）。クエスト city_records の報告。物語フラグ ch3/ernesto_pale。台詞は【補完】"),
        ("npc", "amemaru:ernesto"),
        ("priority", 46),
        ("conditions", OrderedDict([("opening", 2), ("day_min", 13), ("flags_all", [READ_PLAN, READ_ADMIN, READ_RING]),
                                    ("flags_none", [ERNESTO_SEEN])])),
        ("start", "s1"),
        ("nodes", OrderedDict([
            ("s1", OrderedDict([("text", "おお、{player}。……ん？ その記録帳、何やら分厚くなっておるのう"),
                                ("choices", [
                                    choice("13階の研究都市で、記録を再構成した", "s2", actions=[{"type": "amemaru:decipher_records"}]),
                                ])])),
            ("s2", OrderedDict([("text", "研究都市！ 古代の者たちが、つながりを研究しておった都じゃな。どれどれ……"), ("next", "s3")])),
            ("s3", OrderedDict([("expression", "excited"),
                                ("text", "「全域同期計画」。すべての人の心を、ひとつの回路で完全につなぐ……実に、実に興味深い！"),
                                ("next", "s4")])),
            ("s4", OrderedDict([("expression", "excited"),
                                ("text", "誤解も、孤独もなくなる。古代の者たちは、なんと大きな夢を見ておったのじゃ"), ("next", "s5")])),
            ("s5", OrderedDict([("expression", "worried"), ("text", "…………いや。待て"), ("next", "s6")])),
            ("s6", OrderedDict([("expression", "worried"),
                                ("text", "この計画書の日付じゃ。古い暦で、この年……大断絶の年の、ほんの少し前ではないか"), ("next", "s7")])),
            ("s7", OrderedDict([("expression", "worried"),
                                ("text", "……たまたま、かもしれん。まだ決めつけるのは早い。わしの仮説じゃ。仮説じゃが……"),
                                ("choices", [
                                    choice("管理者の記録もあった", "s8"),
                                    choice("顔が、青い", "a1"),
                                ])])),
            ("a1", OrderedDict([("expression", "worried"),
                                ("text", "……そうか。年寄りの顔色など、気にせんでよい。それより、もうひとつの記録じゃ"), ("next", "s8")])),
            ("s8", OrderedDict([("text", "「管理者開発記録」。回路の調停役として、管理者を作る。名は、NULL。痛みを数え、ゼロに近づける役目……"),
                                ("next", "s9")])),
            ("s9", OrderedDict([("text", "NULLは、はじめは人を守るために作られた管理者じゃったのか。……10階の記録とは、まるで別のものに"
                                         "見えるのう"),
                                ("next", "s10")])),
            ("s10", OrderedDict([("text", "それに、この「観測環」。何を観測しておったのか、どこにも書いておらん。……わからんことばかりじゃ"),
                                 ("next", "s11")])),
            ("s11", OrderedDict([("expression", "worried"),
                                 ("text", "{player}。わしは、少し怖くなってきた。じゃが、読むのをやめるわけにはいかん。この先の階の記録も、"
                                          "持ってきてくれんか")])),
        ])),
        ("end_actions", [
            OrderedDict([("type", "amemaru:report_quest"), ("quest", CITY_QUEST)]),
            OrderedDict([("type", "amemaru:set_flags"), ("add", [ERNESTO_SEEN, ERNESTO_PALE])]),
        ]),
    ])
    return out


# ================================================================ クエスト

def quests():
    out = OrderedDict()
    out["city_records"] = OrderedDict([
        ("_comment", "13日目（13階）：記録の再構成で、研究都市の3つの古代記録を読み、エルネストに見せる（記録を1つ再構成すると始まる。"
                     "エルネストの会話 ernesto/sync_plan で報告）【補完】"),
        ("name", "研究都市の記録"),
        ("kind", "story"),
        ("giver", "amemaru:ernesto"),
        ("report", "amemaru:ernesto"),
        ("board", False),
        ("description", "13階の崩壊した研究都市で、砕けた記録の欠片を集め、中央広場の再構成台で3つの記録を読める形に戻そう。"
                        "読んだ記録は、街のギルドの資料室にいるエルネストに見せよう。"),
        ("requires", OrderedDict()),
        ("objectives", [OrderedDict([("type", "record"), ("count", 3), ("floor", FLOOR),
                                     ("label", "13階の古代記録を3つ読む")])]),
        ("rewards", OrderedDict([("knots", 1000), ("exp", 1500), ("affinity", OrderedDict([("amemaru:ernesto", 30)])),
                                 ("flags", ["amemaru:story/city_records_reported"])])),
        ("order", 160),
    ])
    return out


# ================================================================ 素材

MATERIALS = OrderedDict([
    ("research_paper", ("研究院の書きつけ", "uncommon",
                        "研究院の机に残っていた、古い書きつけの束。古代の式が、すき間なく並んでいる。13階の装備とアクセサリーの材料になる。")),
    ("warden_plate", ("警備機兵の装甲片", "common",
                      "警備機兵の白い装甲のかけら。表には傷ひとつないのに、裏側は黒く焼け焦げている。13階の装備とアクセサリーの材料になる。")),
    ("chimera_hide", ("つぎはぎの皮", "common",
                      "失敗作の体をつないでいた皮。縫い目の所だけ、白く抜けている。13階の装備とアクセサリーの材料になる。")),
    ("ghost_ink", ("残響のインク", "common",
                   "ログゴーストの光の板からこぼれた、青いインク。紙に垂らすと、ひとりでに文字が浮かんでは消える。13階の装備と"
                   "アクセサリーの材料になる。")),
    ("lens_shard", ("観測レンズのかけら", "common",
                    "浮遊観測球のレンズのかけら。のぞくと、遠くの物が少しだけ近くに見える。13階の装備とアクセサリーの材料になる。")),
    ("signal_crystal", ("信号の結晶", "uncommon",
                        "研究都市の看板や画面に光を送っていた、青い結晶。今も、かすかに信号を発している。13階の装備とアクセサリーの"
                        "材料になる。")),
    ("archive_core_shard", ("記録核のかけら", "rare",
                            "大記録庫の記録核からこぼれた、青白く光るかけら。耳を近づけると、遠い誰かの声がする。13階の名のある魔物と"
                            "ボスが持つ。13階の装備の材料になる。")),
])

PRICES = OrderedDict([("amemaru:research_paper", 120), ("amemaru:warden_plate", 65), ("amemaru:chimera_hide", 65),
                      ("amemaru:ghost_ink", 60), ("amemaru:lens_shard", 60), ("amemaru:signal_crystal", 140),
                      ("amemaru:archive_core_shard", 1350)])


# ================================================================ 言葉

LOG_GHOST_LINES = [
    "……同期まで、あと三日。今夜は、早く帰ろう",
    "……娘の誕生日には、間に合うはずだ",
    "……数値が、おかしい。誰か、上に知らせて……",
    "……講義はここまで。続きは、また明日",
    "……観測環の当番、また代わってもらえないかな",
    "……みんなと、ひとつになれるなら。怖くなんか、ない",
]

LANG_AFTER = OrderedDict()
LANG_AFTER["entity.amemaru.coolant_flask"] = OrderedDict([
    ("entity.amemaru.warden", "警備機兵ウォーデン"), ("entity.amemaru.failed_chimera", "失敗作"),
    ("entity.amemaru.log_ghost", "ログゴースト"), ("entity.amemaru.observer_orb", "浮遊観測球"),
    ("entity.amemaru.archivist", "記録管理機アーキビスト"),
])
LANG_AFTER["item.amemaru.coolant_flask.desc"] = OrderedDict([
    ("item.amemaru.warden_spawn_egg", "警備機兵ウォーデンのスポーンエッグ"), ("item.amemaru.failed_chimera_spawn_egg", "失敗作のスポーンエッグ"),
    ("item.amemaru.log_ghost_spawn_egg", "ログゴーストのスポーンエッグ"), ("item.amemaru.observer_orb_spawn_egg", "浮遊観測球のスポーンエッグ"),
    ("item.amemaru.archivist_spawn_egg", "記録管理機アーキビストのスポーンエッグ"),
])
LANG_AFTER["block.amemaru.forge_anvil"] = OrderedDict([
    ("block.amemaru.record_fragment", "記録の欠片"), ("block.amemaru.reconstruction_terminal", "再構成台"),
])
LANG_AFTER["boss.amemaru.forgeheart.meltdown_broken"] = OrderedDict([
    ("boss.amemaru.intro.archivist", "第13階層「崩壊した研究都市」　大記録庫"),
    ("cast.amemaru.archivist.slam", "書架の打ちつけ（前の扇）"),
    ("cast.amemaru.archivist.ring", "索引の環（まわりの円。押し返す）"),
    ("cast.amemaru.archivist.rain", "索引の雨（みんなの足もと）"),
    ("cast.amemaru.archivist.delete", "削除の光（青い円に、仲間と集まれ）"),
    ("cast.amemaru.archivist.lock", "区画の封鎖（三つの認証鍵を、まん中の端末へ）"),
    ("cast.amemaru.archivist.purge", "全削除の秒読み（鍵を急げ！）"),
    ("cast.amemaru.archivist.volley", "記録の光弾（全員の足もと）"),
    ("cast.amemaru.archivist.nova_in", "消去の嵐 ― 管理機の足もとへ"),
    ("cast.amemaru.archivist.nova_safe", "保存の光 ― 金の円へ"),
    ("status.amemaru.archivist.watch", "管理機が、入ってきた者を読み取っている。削除の光（青い円）には、仲間と集まろう"),
    ("status.amemaru.archivist.lock_0", "区画の封鎖 ― 認証鍵 0/3。西・東・南の認証台に乗って鍵を取り、まん中の端末へ（あと %1$s 秒）"),
    ("status.amemaru.archivist.lock_1", "区画の封鎖 ― 認証鍵 1/3。残りの鍵を、まん中の端末へ（あと %1$s 秒）"),
    ("status.amemaru.archivist.lock_2", "区画の封鎖 ― 認証鍵 2/3。あとひとつで、管理機が止まる（あと %1$s 秒）"),
    ("status.amemaru.archivist.lock_3", "区画の封鎖 ― 認証鍵 3/3"),
    ("status.amemaru.archivist.purge_0", "全削除の秒読み ― 認証鍵 0/3。間に合わなければ、認証台のそばの金の円へ（あと %1$s 秒）"),
    ("status.amemaru.archivist.purge_1", "全削除の秒読み ― 認証鍵 1/3。間に合わなければ、認証台のそばの金の円へ（あと %1$s 秒）"),
    ("status.amemaru.archivist.purge_2", "全削除の秒読み ― 認証鍵 2/3。あとひとつ！（あと %1$s 秒）"),
    ("status.amemaru.archivist.purge_3", "全削除の秒読み ― 認証鍵 3/3"),
    ("status.amemaru.archivist.stopped", "管理機が止まった！ 攻めどき（あと %1$s 秒）"),
    ("boss.amemaru.archivist.line.start", "管理機の青いレンズが開いた。「侵入者を確認。……不要な記録として、削除します」"),
    ("boss.amemaru.archivist.line.phase2", "管理機「記録の保全のため、区画を封鎖します」。光の殻が、管理機を包みこんだ"),
    ("boss.amemaru.archivist.line.phase3", "管理機「全記録の整理を開始します。……全削除まで、秒読み」"),
    ("boss.amemaru.archivist.line.lock", "三つの区画の認証台に、認証鍵が浮かび上がった！"),
    ("boss.amemaru.archivist.line.purge", "認証鍵が、また浮かび上がった！ 全削除の前に、三つそろえよう"),
    ("boss.amemaru.archivist.line.stopped", "三つの鍵がそろった。管理機の目から、光が消えていく……！"),
    ("boss.amemaru.archivist.line.defeat", "管理機の書架が、音を立てて崩れた。散らばった光の板が、ひとつ、またひとつと消えていく"),
    ("boss.amemaru.archivist.tip.delete", "削除の光：ひとりに「不要な記録」の印（青い円）がつく。数秒のあと、円の中の人みなで一撃を分けて"
                                         "受ける。ひとりで受けると重い。仲間のそばに立とう"),
    ("boss.amemaru.archivist.tip.lock", "区画の封鎖：管理機は光の殻をまとい、攻撃がほとんど通らない。西・東・南の区画の認証台に乗ると鍵を"
                                       "手にする。まん中の端末へ運べば差しこまれる。三つそろうと、管理機が止まる"),
    ("boss.amemaru.archivist.tip.purge", "全削除の秒読み：鍵がまた出る。秒読みのうちに三つそろえないと、認証台のそば（金の円）の外の人に、"
                                        "全削除の一撃"),
    ("boss.amemaru.archivist.tip.carry", "鍵を運ぶ人は、足が遅くなる。盾役が運び、ほかの人は管理機を引きつけて守ろう（ひとりのときは、"
                                        "秒読みが長い）"),
    ("boss.amemaru.archivist.key_taken", "認証鍵を手にした！ まん中の端末へ運ぼう"),
    ("boss.amemaru.archivist.key_inserted", "認証鍵が差しこまれた（%s/%s）"),
    ("boss.amemaru.archivist.stopped", "管理機が止まった！ いまのうちに攻めよう"),
    ("boss.amemaru.archivist.purged", "全削除の一撃が、大記録庫を走り抜けた……！"),
    ("boss.amemaru.archivist.wave", "削除の波が、大記録庫を走り抜けた……！ 鍵は台に戻った"),
    ("boss.amemaru.archivist.marked", "「不要な記録」の印がついた！ 仲間のそばへ！"),
])
LANG_AFTER["message.amemaru.molten_slime.hardened"] = OrderedDict(
    [("message.amemaru.archive.taken", "「%s」のこの欠片は、もう拾われている"),
     ("message.amemaru.archive.fragment", "%sが「%s」の欠片を拾った（%s/%s）"),
     ("message.amemaru.archive.complete", "「%s」の欠片がそろった！ 中央広場の再構成台で、読める形に戻そう"),
     ("message.amemaru.archive.status", "%s %s/%s"),
     ("message.amemaru.archive.status_done", "%s 再構成ずみ"),
     ("message.amemaru.archive.none", "まだ、欠片のそろった記録はない（%s）"),
     ("message.amemaru.archive.rebuilt", "「%s」を再構成した！ 記録庫の大扉の錠が、ひとつ光った"),
     ("message.amemaru.log_ghost.said", "ログゴースト「%s」"),
     ("message.amemaru.observer_orb.scanned", "浮遊観測球のレンズに照らされた！ まわりの敵に見つかりやすい")]
    + [("message.amemaru.log_ghost.line%d" % i, t) for i, t in enumerate(LOG_GHOST_LINES)])
LANG_AFTER["message.amemaru.seal.forge"] = OrderedDict([
    ("message.amemaru.seal.archive", "封印は、まだ閉じている。記録の欠片を集めて中央広場で再構成し、記録庫の大扉を開けよう（%s/%s）"),
])
LANG_AFTER["hud.amemaru.forge.hint_smith"] = OrderedDict([
    ("hud.amemaru.archive.head", "記録の再構成"),
    ("hud.amemaru.archive.head_open", "記録の再構成 ― 大扉が開いた"),
    ("hud.amemaru.archive.rebuilt", "再構成ずみ"),
    ("hud.amemaru.archive.ready", "台へ！"),
    ("hud.amemaru.archive.count", "%s/%s"),
])
LANG_AFTER["commands.amemaru.floor.furnace_forged"] = OrderedDict([
    ("commands.amemaru.floor.archive_solved", "%s階の記録を、すべて再構成したことにしました（%s/%s）"),
    ("commands.amemaru.floor.archive_reset", "記録の欠片と再構成を、朝のようすに戻しました（扉も閉じます）"),
    ("commands.amemaru.floor.no_archive", "%s階には、記録の再構成がありません"),
    ("commands.amemaru.floor.no_record", "記録「%s」が見つかりません"),
    ("commands.amemaru.floor.record_gathered", "記録「%s」の欠片を、すべて拾ったことにしました"),
])
LANG_AFTER["commands.amemaru.solo.part.forge"] = OrderedDict([
    ("commands.amemaru.solo.part.archive", "記録の再構成"),
])


def item_lang():
    out = OrderedDict()
    for mid, (name, _r, desc) in MATERIALS.items():
        out["item.amemaru." + mid] = name
        out["item.amemaru." + mid + ".desc"] = desc
    return out


def check_words():
    texts = []

    def walk(x):
        if isinstance(x, dict):
            for v in x.values():
                walk(v)
        elif isinstance(x, list):
            for v in x:
                walk(v)
        elif isinstance(x, str):
            texts.append(x)
    for d in (story(), {k[1]: v for k, v in dialogues().items()}, quests(), LANG_AFTER, MATERIALS):
        walk(d)
    for data in ENEMIES.values():
        texts.append(data["name"])
        texts.append(data["description"])
    for t in texts:
        if t.startswith("amemaru:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("13章の決まりで、まだ出さない言葉「%s」があります：%s" % (w, t))


def merge_lang():
    LANG_AFTER["item.amemaru.emil_hammer.desc"] = item_lang()
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in LANG_AFTER.items():
            items = [(k, v) for k, v in d.items() if k not in entries]
            keys = [k for k, _ in items]
            if anchor not in keys:
                raise SystemExit("言葉の目じるしがない: " + anchor)
            i = keys.index(anchor) + 1
            items = items[:i] + list(entries.items()) + items[i:]
            d = OrderedDict(items)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_item_types():
    path = os.path.join(REPO, "src/main/resources/amemaru/item_types.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    mats = [m for m in d["materials"] if m["id"] not in MATERIALS]
    for mid, (_name, rarity, _desc) in MATERIALS.items():
        mats.append(OrderedDict([("id", mid), ("rarity", rarity)]))
    d["materials"] = mats
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def merge_prices():
    path = os.path.join(DEFS, "market_prices", "default.json")
    with open(path, encoding="utf-8") as fp:
        d = json.load(fp, object_pairs_hook=OrderedDict)
    prices = d["prices"]
    for k, v in PRICES.items():
        prices[k] = v
    d["prices"] = OrderedDict(sorted(prices.items()))
    with open(path, "w", encoding="utf-8") as fp:
        fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def item_models():
    for egg in ("warden", "failed_chimera", "log_ghost", "observer_orb", "archivist"):
        write(os.path.join(ASSETS, "models/item", egg + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})


def main():
    check_words()
    for name, data in ENEMIES.items():
        write(os.path.join(DEFS, "enemies", name + ".json"), data)
    for name, pools in LOOT.items():
        write(os.path.join(DATA, "loot_tables/entities", name + ".json"), {"type": "minecraft:entity", "pools": pools})
    write(os.path.join(DATA, "loot_tables/chests/floor13_city.json"), chest_table())
    write(os.path.join(DATA, "loot_tables/chests/floor13_deep.json"), deep_table())
    write(os.path.join(DATA, "loot_tables/chests/floor13_choice_medicine.json"), choice_medicine())
    write(os.path.join(DATA, "loot_tables/chests/floor13_choice_tools.json"), choice_tools())
    for name, data in story().items():
        write(os.path.join(DEFS, "story_events/floor13", name + ".json"), data)
    for (npc, name), data in dialogues().items():
        write(os.path.join(DEFS, "dialogues", npc, name + ".json"), data)
    for name, data in quests().items():
        write(os.path.join(DEFS, "quests", name + ".json"), data)
    merge_item_types()
    merge_prices()
    merge_lang()
    item_models()
    print("enemies", len(ENEMIES), "story", len(story()), "dialogues", len(dialogues()), "quests", len(quests()), "items",
          len(MATERIALS))


if __name__ == "__main__":
    main()
