"""塔の13階「崩壊した研究都市」の地形と道中とボスの大記録庫を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor13.json）を
書き出す（12月1日。その12。第3章。改善計画 B-8「10〜20階に使う設計基準」の第3章の物差しで作る）。

Phase 0-A 9章の13階（確定）：接続研究院の都市。折れた空中回廊、光る古代文字の看板、講義棟。椅子に白衣がかかったまま時が止まっている。
雑魚は警備機兵ウォーデン・失敗作（実験で生まれた、ロスト混じりの合成獣）・ログゴースト（最後の言葉を繰り返す研究者の残響）・浮遊観測球。
ボスは記録管理機アーキビスト（侵入者を「不要な記録」として削除しようとする。3つの区画から認証鍵を集めると止まる）。ギミックは記録の
再構成（都市中に散った記録の欠片を、パーティで手分けして集める）。古代記録「全域同期計画・概要書」「管理者開発記録」と「観測環」という
名前だけが出る記録。13日目（大断絶の真相に近づく）。ロストの侵食：建物の一部がまるごと白く欠けている。第3章の色は赤橙・真鍮・黒曜石・
青い回路（13階は研究院の白い石と、光る青い古代文字）。

使い方:
  python3 tools/mapgen/build_floor13.py                        # Modの structures/map/floor13/ と floors/floor13.json を書き直す
  python3 tools/mapgen/build_floor13.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月1日【補完】。docs/phase8_city.md）：
  - 816×816、高さ128。通りの床は y40（立つのは 41。11・12階と同じ）。通りと広場の上は高い（夜の色の天井に、星のような灯）。
    建物の中は低い天井。折れた空中回廊は y56（立つのは 57）。ボスの大記録庫は床が y30
  - 区画（14）：研究院の正門（入口）→ 大通り → 講義棟（西）・研究員の寮（東。休み処）→ 中央広場（再構成台・空中回廊）→
    記録保管庫（西）・観測塔（東）→ 警備詰所（北西。警備統括機）・飼育区画（北東。強敵の道の奥に融けあった失敗作）→
    白く欠けた区画（北西の奥。深い所・隠し部屋）・管理棟（北東の奥）→ 記録庫の前室（休み処・記録庫の大扉）→ 大記録庫への階段 → 大記録庫（ボス）
  - 記録の再構成（archive）：記録3つ × 欠片4つ。欠片は区画をまたいで散る（手分けして集める）。中央広場の再構成台で再構成すると、
    記録の文が流れ（古代記録が記録帳に残る）、3つで記録庫の大扉が開く（tower/archive/ArchiveService）
  - 封印は「記録庫の大扉が開いた（みんな。その日のうち）＋名のある魔物2体（人ごと）」（archive+guardians）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・岩を詰める・書き出す）を、そのまま借りる（FLOOR だけ13にする）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 13
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、13階の印で置く
from build_floor11 import (Floor, Rand, block, carve, chain, chest, edge_walls, finalize, lantern, light, return_circle,  # noqa: E402
                           save_pieces, sign, slab, stairs, thing, wall_sign, waypoint, campfire, light_grid, NEXT_DX, Compound, Int,
                           String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G, AF = b11.G, b11.AF
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor13_city"
DEEP_LOOT = "amemaru:chests/floor13_deep"
DECK = G + 16              # 空中回廊の床のブロック（立つのは 57）
OBS_DECK = G + 24          # 観測塔の展望の床（立つのは 65）

R = Rand(1313)

# 研究院の石組み（岩の代わり。建物の壁と天井）
b11.ROCK = [("stone_bricks", 26), ("polished_andesite", 18), ("smooth_stone", 14), ("calcite", 12), ("light_gray_concrete", 10),
            ("cracked_stone_bricks", 8), ("tuff", 6), ("white_concrete", 6)]
STREET_FLOOR = [("polished_andesite", 30), ("stone_bricks", 22), ("smooth_stone", 20), ("andesite", 10), ("cracked_stone_bricks", 10),
                ("light_gray_concrete", 8)]
PLAZA_FLOOR = [("smooth_quartz", 26), ("calcite", 24), ("polished_diorite", 22), ("white_terracotta", 14), ("quartz_bricks", 14)]
HALL_FLOOR = [("spruce_planks", 40), ("dark_oak_planks", 24), ("polished_deepslate", 18), ("deepslate_tiles", 18)]
DORM_FLOOR = [("birch_planks", 50), ("oak_planks", 26), ("smooth_stone", 24)]
STACK_FLOOR = [("dark_oak_planks", 44), ("deepslate_tiles", 28), ("polished_deepslate", 28)]
OBS_FLOOR = [("calcite", 34), ("polished_blackstone", 22), ("smooth_quartz", 22), ("polished_deepslate", 22)]
SEC_FLOOR = [("gray_concrete", 34), ("polished_andesite", 26), ("iron_block", 4), ("light_gray_concrete", 20), ("stone_bricks", 16)]
LAB_FLOOR = [("mud_bricks", 22), ("packed_mud", 18), ("gray_concrete", 22), ("polished_andesite", 20), ("moss_block", 6),
             ("cracked_stone_bricks", 12)]
ADMIN_FLOOR = [("quartz_bricks", 34), ("polished_deepslate", 26), ("smooth_quartz", 20), ("deepslate_tiles", 20)]
VAULT_FLOOR = [("deepslate_tiles", 30), ("polished_blackstone_bricks", 24), ("polished_deepslate", 24), ("chiseled_deepslate", 6),
               ("cracked_deepslate_tiles", 16)]
WHITE = b11.WHITE

S_STREET, S_PLAZA, S_HALL, S_DORM, S_STACK, S_OBS, S_SEC, S_LAB, S_ADMIN, S_VAULT, S_WHITE3 = 31, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41
b11.STYLE_TABLE.update({S_STREET: STREET_FLOOR, S_PLAZA: PLAZA_FLOOR, S_HALL: HALL_FLOOR, S_DORM: DORM_FLOOR, S_STACK: STACK_FLOOR,
                        S_OBS: OBS_FLOOR, S_SEC: SEC_FLOOR, S_LAB: LAB_FLOOR, S_ADMIN: ADMIN_FLOOR, S_VAULT: VAULT_FLOOR, S_WHITE3: WHITE})
SKY = {S_STREET, S_PLAZA}  # 夜の色の天井（星の灯）にする所

ENTRY = (408, 792)
ENT = (344, 726, 472, 800)          # 研究院の正門（入口の広場）
AVE = (384, 562, 432, 725)          # 大通り
PLAZA = (296, 420, 520, 561)        # 中央広場
LECTURE = (150, 636, 310, 752)      # 講義棟の大講義室（西）
DORM = (486, 600, 690, 770)         # 研究員の寮（東。休み処）
STACKS = (60, 400, 280, 560)        # 記録保管庫（西）
OBS = (540, 400, 770, 560)          # 観測塔の下の広間（東）
TOWER = (700, 472)                  # 観測塔のまん中
TOWER_R = 15
SEC = (60, 200, 270, 370)           # 警備詰所（北西）
SUPERVISOR = (70, 210, 150, 280)    # 警備統括機の司令室（警備詰所の北西の奥）
LAB = (550, 200, 790, 370)          # 飼育区画（北東）
FUSED = (706, 208, 790, 280)        # 融けあった失敗作の檻（強敵の道の奥）
WHITE_D = (40, 60, 250, 188)        # 白く欠けた区画（北西の奥。深い所）
ADMIN = (560, 60, 790, 188)         # 管理棟（北東の奥）
FRONT = (330, 238, 486, 412)        # 記録庫の前室
RAMP = (398, 140, 418, 237)         # 大記録庫への階段（北のはしは大記録庫に入る）
ARENA = (408, 88)                   # 大記録庫のまん中
ARENA_R = 56
DORM_ROOMS = list(range(494, 670, 24))   # 寮の部屋の西のはし（廊下の届く所まで）


def south_skip(x):
    """寮の南の部屋のうち、談話室（x 552〜620）と重なるもの"""
    return x + 18 >= 552 and x <= 620

# 記録の再構成：記録3つ × 欠片4つ（区画をまたいで散る）。色は欠片と字の色
RECORDS = [
    ("plan", "全域同期計画・概要書", "#7EC8FF", "plan"),
    ("admin", "管理者開発記録", "#FFD27A", "admin"),
    ("ring", "接続研究院の備忘録", "#C9A8FF", "ring"),
]


def stone_at(table, x, y, z, salt=0):
    return block(R.pick(table, x, y, z, salt))


def city_thing(index, group):
    return Compound({"id": String("amemaru:floor_thing"), "floor": Int(FLOOR), "index": Int(index), "group": String(group)})


# ================================================================ 2Dの形

def layout(f):
    c = b11
    # 研究院の正門と大通り（高い。夜の色の天井）
    c.carve_rect(f, ENT, ceil=26, dome=4, style=S_STREET)
    c.carve_rect(f, AVE, ceil=28, style=S_STREET)
    # 中央広場（いちばん高い。空中回廊が上を渡る）
    c.carve_rect(f, PLAZA, ceil=30, dome=6, style=S_PLAZA)
    # 講義棟（西。大通りから入る廊下と、大講義室）
    c.carve_line(f, [(383, 690), (312, 690)], w=3, ceil=7, style=S_HALL)
    c.carve_rect(f, LECTURE, ceil=14, style=S_HALL)
    c.carve_rect(f, (226, 756, 306, 772), ceil=7, style=S_HALL)                 # 講義棟の南の控え室
    c.carve_line(f, [(300, 750), (300, 757)], w=2, ceil=6, style=S_HALL)
    # 研究員の寮（東。まん中の廊下と、北と南の部屋）
    c.carve_line(f, [(433, 684), (486, 684)], w=3, ceil=7, style=S_DORM)
    c.carve_rect(f, (486, 680, 690, 688), ceil=8, style=S_DORM)
    for x in DORM_ROOMS:
        c.carve_rect(f, (x, 610, x + 18, 674), ceil=8, style=S_DORM)             # 北の部屋
        c.carve_line(f, [(x + 9, 675), (x + 9, 679)], w=1, ceil=5, style=S_DORM)
        if not south_skip(x):
            c.carve_rect(f, (x, 694, x + 18, 760), ceil=8, style=S_DORM)         # 南の部屋
            c.carve_line(f, [(x + 9, 689), (x + 9, 693)], w=1, ceil=5, style=S_DORM)
    c.carve_rect(f, (552, 694, 620, 762), ceil=10, style=S_DORM)                # 談話室（休み処）
    c.carve_line(f, [(586, 689), (586, 693)], w=3, ceil=6, style=S_DORM)
    # 大通りと広場のつなぎ
    c.carve_line(f, [(408, 560), (408, 564)], w=24, ceil=28, style=S_STREET)
    # 記録保管庫（西）と観測塔の下の広間（東）
    c.carve_rect(f, STACKS, ceil=12, style=S_STACK)
    c.carve_line(f, [(281, 488), (295, 488)], w=4, ceil=8, style=S_STACK)
    c.carve_rect(f, OBS, ceil=12, style=S_OBS)
    c.carve_line(f, [(521, 488), (539, 488)], w=4, ceil=8, style=S_OBS)
    c.carve_disk(f, TOWER[0], TOWER[1], TOWER_R, ceil=40, style=S_OBS)
    # 警備詰所（北西）・飼育区画（北東）と、そのつなぎ
    c.carve_rect(f, SEC, ceil=10, style=S_SEC)
    c.carve_line(f, [(170, 399), (170, 371)], w=4, ceil=7, style=S_SEC)
    c.carve_rect(f, LAB, ceil=12, style=S_LAB)
    c.carve_line(f, [(640, 399), (640, 371)], w=4, ceil=7, style=S_LAB)
    # 白く欠けた区画（北西の奥）と管理棟（北東の奥）
    c.carve_rect(f, WHITE_D, ceil=16, dome=6, style=S_WHITE3)
    c.carve_line(f, [(150, 199), (150, 189)], w=4, ceil=8, style=S_SEC)
    c.carve_rect(f, ADMIN, ceil=10, style=S_ADMIN)
    c.carve_line(f, [(660, 199), (660, 189)], w=4, ceil=8, style=S_LAB)
    # 記録庫の前室（広場の北）と、東西の近道（警備詰所・飼育区画へ）
    c.carve_rect(f, FRONT, ceil=16, dome=4, style=S_VAULT)
    c.carve_line(f, [(408, 419), (408, 413)], w=8, ceil=10, style=S_VAULT)
    c.carve_line(f, [(329, 300), (271, 300)], w=3, ceil=7, style=S_SEC)
    c.carve_line(f, [(487, 300), (549, 300)], w=3, ceil=7, style=S_LAB)
    # 大記録庫への階段と、大記録庫
    c.carve_rect(f, RAMP, ceil=10, style=S_VAULT)
    ramp_heights(f)
    c.carve_disk(f, ARENA[0], ARENA[1], ARENA_R + 1, floor=AF, ceil=34, style=S_VAULT, dome=6)


def ramp_heights(f):
    x0, z0, x1, z1 = RAMP
    for z in range(z0, z1 + 1):
        t = (z1 - z) / float(z1 - z0)
        fl = int(round(G - (G - AF) * min(1.0, max(0.0, (t - 0.12) / 0.76))))
        f.fh[x0:x1 + 1, z] = fl
        f.ch[x0:x1 + 1, z] = fl + 10


def sky_ceiling(f):
    """通りと広場の天井を、夜の色に（濃い青と黒の石。ところどころに星のような灯）。"""
    xs, zs = np.nonzero(f.play)
    dark = [f.idx(block("black_concrete")), f.idx(block("blue_concrete")), f.idx(block("black_concrete")),
            f.idx(block("tinted_glass"))]
    star = f.idx(block("sea_lantern"))
    for x, z in zip(xs.tolist(), zs.tolist()):
        if int(f.style[x, z]) not in SKY:
            continue
        y = int(f.ch[x, z])
        if y >= HEIGHT - 1:
            continue
        h = (x * 73856093) ^ (z * 19349663) ^ 0x51F
        h = ((h ^ (h >> 13)) * 0x5BD1E995) & 0xFFFFFF
        f.v[x, y, z] = star if h % 97 == 0 else dark[h % len(dark)]


# ================================================================ 部品

def pillar(f, x, z, top, mat="quartz_pillar", cap="chiseled_quartz_block"):
    for y in range(int(f.fh[x, z]) + 1, top):
        f.put(x, y, z, block(mat, axis="y") if mat.endswith("pillar") else block(mat))
    f.put(x, top, z, block(cap))
    f.reserved[x, z] = True


def lamp_post(f, x, z, height=5):
    y0 = int(f.fh[x, z]) + 1
    for y in range(y0, y0 + height):
        f.put(x, y, z, block("iron_bars", north=False, south=False, east=False, west=False, waterlogged=False))
    f.put(x, y0 + height, z, block("sea_lantern"))
    f.reserved[x, z] = True


def glow_sign(f, x, y, z, facing, lines):
    """光る古代文字の看板：青い光の板（海のランタン）の前に、看板の札（古代文字の訳）。"""
    dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[facing]
    f.put(x, y, z, block("sea_lantern"))
    f.put(x, y + 1, z, block("light_blue_stained_glass"))
    f.put(x, y - 1, z, block("light_blue_stained_glass"))
    wall_sign(f, x + dx, y, z + dz, facing, lines)


def windows(f, x0, z0, x1, z1, y_rows=(3, 4, 9, 10), step=4):
    """通りに面した建物の壁に、窓（暗いガラス）を並べる。歩ける所のすぐ外の壁にだけ置く。"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.play[x, z]:
                continue
            near = any(0 <= x + dx < SIZE and 0 <= z + dz < SIZE and f.play[x + dx, z + dz] and int(f.style[x + dx, z + dz]) in SKY
                       for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if not near or (x + z) % step not in (0, 1):
                continue
            for dy in y_rows:
                y = G + dy
                if f.get(x, y, z) is not None:
                    f.put(x, y, z, block("gray_stained_glass_pane" if (x * 7 + z) % 5 else "light_blue_stained_glass_pane",
                                         north=False, south=False, east=False, west=False, waterlogged=False))


def coat_chair(f, x, z, facing, coat=True, mat="birch"):
    """椅子（階段）。白衣がかかったまま（椅子の背に、白い旗が下がる）。facing は座った人が向く方。"""
    back = {"north": "south", "south": "north", "east": "west", "west": "east"}[facing]
    y = int(f.fh[x, z]) + 1
    f.put(x, y, z, stairs(mat, back))
    f.reserved[x, z] = True
    if coat:
        dx, dz = {"north": (0, 1), "south": (0, -1), "east": (-1, 0), "west": (1, 0)}[facing]
        if f.play[x + dx, z + dz] and not f.reserved[x + dx, z + dz]:
            f.put(x + dx, y, z + dz, block("white_wall_banner", facing=back))
            f.reserved[x + dx, z + dz] = True


def desk(f, x0, z0, x1, z1, top="polished_andesite_slab"):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            y = int(f.fh[x, z]) + 1
            f.put(x, y, z, block(top, type="top", waterlogged=False))
            f.reserved[x, z] = True


def bookshelf_row(f, x0, z0, x1, z1, height=5):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.reserved[x, z] or any(f.reserved[x + dx, z + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                continue
            y0 = int(f.fh[x, z]) + 1
            for y in range(y0, y0 + height):
                f.put(x, y, z, block("bookshelf") if (y - y0) % 3 else block("dark_oak_planks"))
            f.reserved[x, z] = True


def fragment(f, rid, index, x, y, z):
    """記録の欠片（浮かぶ光の板。右クリックで拾う）。"""
    f.put(x, y, z, block("amemaru:record_fragment", lit=True), city_thing(index, rid))
    f.reserved[x, z] = True
    f.fragments[rid][index] = [x, y, z]


def door_gap(f, x0, z0, x1, z1, height=4):
    """壁の口（歩ける所どうしをつなぐ。床から height まで空気に）。"""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(G + 1, G + 1 + height):
                f.put(x, y, z, None)


def wall_off(f, x0, z0, x1, z1, mat="stone_bricks"):
    """歩ける所の一部を、石組みでふさぐ（床から天井まで）。"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(int(f.fh[x, z]) + 1, int(f.ch[x, z])):
                f.put(x, y, z, block(mat))
            f.reserved[x, z] = True


def light_door(f, x0, z0, x1, z1, y0=None, height=9):
    """記録庫の大扉（光の扉。記録の再構成で開く）。box を返す。"""
    yy = G + 1 if y0 is None else y0
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(yy, yy + height):
                f.put(x, y, z, block("light_blue_stained_glass"))
    return {"box": [min(x0, x1), yy, min(z0, z1), max(x0, x1), yy + height - 1, max(z0, z1)], "block": "minecraft:light_blue_stained_glass"}


def whiten(f, x0, z0, x1, z1, salt=0, amount=0.55):
    """ロストの侵食：建物の一部が、まるごと白く欠けている（白い石と白い粉の塊・欠けた所は空気）。"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.play[x, z]:
                continue
            h = (x * 92837111) ^ (z * 689287499) ^ salt
            h = ((h ^ (h >> 13)) * 0x5BD1E995) & 0xFFFF
            if h / 65535.0 > amount:
                continue
            for y in range(G + 1, G + 18):
                if f.get(x, y, z) is not None:
                    f.put(x, y, z, block("white_concrete") if (x + y + z) % 3 else block("calcite"))


# ================================================================ 区画

def entrance(f):
    x0, z0, x1, z1 = ENT
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["13階", "崩壊した研究都市", "", "記録は、まだ残っている"])
    # 研究院の正門（白い石の大きな枠と、光る古代文字の看板）
    for x in range(392, 425):
        for y in range(G + 1, G + 16):
            if x in (392, 393, 423, 424) or y >= G + 13:
                f.put(x, y, 727, block("quartz_pillar", axis="y") if x in (392, 424) else block("smooth_quartz"))
    for x in range(394, 423):
        for y in range(G + 1, G + 13):
            f.put(x, y, 727, None)
    glow_sign(f, 408, G + 14, 727, "south", ["接続研究院", "", "（古代文字の訳）", ""])
    for (lx, lz) in ((356, 760), (460, 760), (376, 790), (440, 790), (356, 734), (460, 734)):
        lamp_post(f, lx, lz, height=5)
    for (bx, bz) in ((372, 748), (372, 770), (444, 748), (444, 770)):
        coat_chair(f, bx, bz, "east" if bx < 408 else "west", coat=(bx + bz) % 2 == 0, mat="spruce")
    i = chest(f, cx - 11, G + 1, cz - 2, "east")
    f.chest_loot[i] = CHEST_LOOT
    # 都市の案内板（石板：記録の再構成のしかた）
    f.route["guide_tablet"] = (420, G + 1, 744)
    f.put(420, G + 1, 744, block("chiseled_stone_bricks"))
    sign(f, 420, G + 1, 746, 0, ["都市の案内板", "", "近づくと読める", ""])
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=6)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 20, z1]})


def avenue(f):
    x0, z0, x1, z1 = AVE
    for z in range(z0 + 6, z1, 18):
        lamp_post(f, 386, z, height=6)
        lamp_post(f, 430, z, height=6)
    for z in range(z0 + 14, z1 - 4, 24):
        coat_chair(f, 387, z, "east", coat=z % 48 < 24, mat="spruce")
        coat_chair(f, 429, z, "west", coat=z % 48 >= 24, mat="spruce")
    # 光る古代文字の看板（両わきの建物の壁）
    for (gz, text) in ((600, ["第三講義棟", "", "→ 西", ""]), (690, ["研究員の寮", "", "→ 東", ""]), (650, ["中央広場", "", "↑ 北", ""])):
        glow_sign(f, 383, G + 6, gz, "east", text)
        glow_sign(f, 433, G + 6, gz + 4, "west", text)
    # 折れた空中回廊の切れはし（大通りの上を渡り、まん中で折れている）
    for x in range(x0, x1 + 1):
        if 404 <= x <= 410:
            continue
        for z in range(640, 645):
            f.put(x, DECK, z, block("smooth_stone_slab", type="top", waterlogged=False) if 0 < z - 640 < 4 else block("quartz_bricks"))
        if x % 6 == 0:
            for y in range(DECK + 1, DECK + 3):
                f.put(x, y, 640, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
                f.put(x, y, 644, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
    for z in range(640, 645):
        f.put(403, DECK - 1, z, block("chain", axis="y", waterlogged=False))
    light_grid(f, x0, z0, x1, z1, step=10, level=11, above=8)
    f.story_zones.append({"id": "avenue", "box": [x0, G, z0, x1, G + 26, z1]})


def lecture(f):
    """講義棟：段の椅子（白衣がかかったまま）・教壇と黒板・ログゴースト。教壇の上に、概要書の欠片"""
    x0, z0, x1, z1 = LECTURE
    # 段の床（南ほど高い。2列ごとに1段）
    for z in range(z0 + 26, z1 + 1):
        rise = min(6, (z - (z0 + 26)) // 14)
        for x in range(x0, 296):           # 東のはし（x 296〜）は平らな通路（廊下と控え室から、教壇の前へ）
            for y in range(G + 1, G + 1 + rise):
                f.put(x, y, z, block("spruce_planks"))
            f.fh[x, z] = G + rise
    # 段の椅子（北の教壇を向く）
    for z in range(z0 + 30, z1 - 2, 7):
        for x in range(x0 + 10, 288, 3):
            if 224 <= x <= 236:
                continue        # まん中の通路
            coat_chair(f, x, z, "north", coat=(x * 3 + z) % 4 == 0, mat="birch")
    # 教壇と黒板
    desk(f, 210, 650, 250, 652)
    for x in range(176, 285):
        for y in range(G + 3, G + 11):
            f.put(x, y, z0, block("black_concrete") if (x + y) % 7 else block("cyan_concrete"))
    for (gx, text) in ((190, ["全員の心を", "", "完全に", "つなげれば"]), (230, ["誤解も、争いも", "孤独も", "", "なくなる"]),
                       (270, ["本日の講義", "", "全域同期の", "理論 第三回"])):
        wall_sign(f, gx, G + 6, z0 + 1, "south", text)
    f.put(230, G + 1, 652, block("lectern", facing="north", has_book=False, powered=False))
    fragment(f, "plan", 0, 236, G + 2, 651)
    # 講義棟の黒板の走り書き（石板）
    f.route["lecture_tablet"] = (296, G + 1, 646)
    f.put(296, G + 1, 646, block("chiseled_stone_bricks"))
    sign(f, 296, G + 1, 648, 8, ["講義棟の黒板", "", "近づくと読める", ""])
    for x in range(295, 296):
        for z in range(z0 + 26, z1 + 1):
            f.put(x, int(f.fh[x - 1, z]) + 1, z, block("spruce_fence", north=True, south=True, east=False, west=False,
                                                       waterlogged=False))
    i = chest(f, 230, G + 1, 760, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=7)
    f.story_zones.append({"id": "lecture", "box": [x0, G, z0, x1, G + 20, z1]})


def dorm(f):
    """研究員の寮：部屋（寝台・机・白衣のかかった椅子）と、談話室（休み処の青い魂のたき火・中継の灯）。部屋の一つに、概要書の欠片"""
    for x in DORM_ROOMS:
        for (rz0, rz1) in ((610, 674), (694, 760)):
            if rz0 == 694 and south_skip(x):
                continue
            bz = rz0 + 3 if rz0 == 610 else rz1 - 3
            f.put(x + 3, G + 1, bz, block("white_bed", facing="north" if rz0 == 610 else "south", part="foot", occupied=False))
            f.put(x + 3, G + 1, bz - 1 if rz0 == 610 else bz + 1, block("white_bed", facing="north" if rz0 == 610 else "south",
                                                                         part="head", occupied=False))
            f.reserved[x + 3, bz] = True
            desk(f, x + 12, (rz0 + 4) if rz0 == 610 else (rz1 - 6), x + 15, (rz0 + 5) if rz0 == 610 else (rz1 - 5), top="birch_slab")
            coat_chair(f, x + 13, (rz0 + 7) if rz0 == 610 else (rz1 - 8), "north" if rz0 == 610 else "south")
            f.put(x + 9, G + 6, (rz0 + rz1) // 2, light(10))
    fragment(f, "plan", 1, 653, G + 2, 615)
    # 談話室（休み処）
    rx, rz = 586, 728
    f.put(rx, G + 1, rz, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["dorm_rest"] = (rx, G + 1, rz)
    for (bx, bz, facing) in ((582, 728, "east"), (590, 728, "west"), (586, 724, "south"), (586, 732, "north")):
        coat_chair(f, bx, bz, facing, coat=facing in ("east", "north"))
    waypoint(f, "dorm", "研究員の寮の灯", 600, G + 1, 750, 0)
    f.reserved[600, 750] = True
    i = chest(f, 614, G + 1, 700, "west")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, 486, 680, 690, 688, step=8, level=11, above=4)
    light_grid(f, 552, 694, 620, 762, step=8, level=12, above=6)
    f.story_zones.append({"id": "dorm", "box": [486, G, 600, 690, G + 12, 770]})


def plaza(f):
    """中央広場：再構成台（まん中）・欠けた噴水・白衣のかかった外の席・空中回廊（上）"""
    x0, z0, x1, z1 = PLAZA
    cx, cz = 408, 490
    # 再構成台（白い石の台座と、まわりの青い光の輪）
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            d = math.hypot(x - cx, z - cz)
            if d <= 4.4:
                f.put(x, G, z, block("light_blue_glazed_terracotta", facing="north") if 3.0 <= d else block("smooth_quartz"))
                f.reserved[x, z] = True
    f.put(cx, G + 1, cz, block("amemaru:reconstruction_terminal", facing="south"), city_thing(0, "terminal"))
    f.terminal = [cx, G + 1, cz]
    for (px, pz) in ((cx - 4, cz - 4), (cx + 4, cz - 4), (cx - 4, cz + 4), (cx + 4, cz + 4)):
        pillar(f, px, pz, G + 4)
        f.put(px, G + 5, pz, block("sea_lantern"))
    # 欠けた噴水（南。半分が白く欠けている）と、縁の概要書の欠片
    fx, fz = 408, 532
    for x in range(fx - 6, fx + 7):
        for z in range(fz - 6, fz + 7):
            d = math.hypot(x - fx, z - fz)
            if d <= 6.2:
                white = x > fx + 1
                if d >= 5.2:
                    f.put(x, G + 1, z, block("white_concrete") if white else block("quartz_bricks"))
                else:
                    f.put(x, G, z, block("white_concrete_powder") if white else block("water", level=0))
                f.reserved[x, z] = True
    for y in range(G + 1, G + 5):
        f.put(fx, y, fz, block("quartz_pillar", axis="y"))
    f.put(fx, G + 5, fz, block("sea_lantern"))
    fragment(f, "plan", 3, fx - 5, G + 2, fz)
    # 外の席（白衣がかかったまま）
    for (tx, tz) in ((330, 450), (330, 530), (486, 450), (486, 530)):
        desk(f, tx - 1, tz - 1, tx + 1, tz + 1, top="smooth_quartz_slab")
        coat_chair(f, tx, tz - 3, "south", coat=True)
        coat_chair(f, tx, tz + 3, "north", coat=(tx + tz) % 3 == 0)
        coat_chair(f, tx - 3, tz, "east", coat=False)
    for (lx, lz) in ((310, 432), (506, 432), (310, 550), (506, 550), (360, 500), (456, 500)):
        lamp_post(f, lx, lz, height=6)
    # 光る古代文字の看板（広場のまわり）
    glow_sign(f, 295, G + 8, 470, "east", ["記録保管庫", "", "← 西", ""])
    glow_sign(f, 521, G + 8, 470, "west", ["観測塔", "", "東 →", ""])
    glow_sign(f, 380, G + 9, 419, "south", ["記録庫", "", "↑ 北", ""])
    skyway(f)
    # 再構成台のそばの石板（記録の再構成の決まり）
    f.route["terminal_tablet"] = (420, G + 1, 502)
    f.put(420, G + 1, 502, block("chiseled_stone_bricks"))
    sign(f, 420, G + 1, 504, 0, ["再構成台", "", "近づくと読める", ""])
    i = chest(f, 300, G + 1, 556, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=10, level=12, above=8)
    f.story_zones.append({"id": "plaza", "box": [x0, G, z0, x1, G + 30, z1]})


def skyway(f):
    """折れた空中回廊：広場の北の上を東西に渡る（y56）。西と東の塔の階段から上がる。まん中で折れ（2つの間は跳べる）、
    東寄りは白く欠けて渡れない（西からは行けない所に、研究院の備忘録の欠片）"""
    z0, z1 = 430, 434
    for x in range(300, 517):
        if 402 <= x <= 403 or 440 <= x <= 447:
            continue
        for z in range(z0, z1 + 1):
            f.put(x, DECK, z, block("quartz_bricks") if z in (z0, z1) else block("smooth_stone"))
        f.put(x, DECK + 1, z0, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
        if not (300 <= x <= 302 or 514 <= x <= 516):
            f.put(x, DECK + 1, z1, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
        if x % 12 == 0:
            for y in range(G + 1, DECK):
                f.put(x, y, 432, block("quartz_pillar", axis="y"))
            f.reserved[x, 432] = True
    for x in (440, 447):
        for z in range(z0, z1 + 1):
            f.put(x, DECK, z, block("white_concrete"))
    # 西と東の階段（広場の床から、まっすぐ回廊の高さへ。下は石で埋めた段）と、回廊への踊り場
    for (top_x, step_dir) in ((301, 1), (515, -1)):
        for k in range(DECK - G):
            x = top_x + step_dir * k            # k=0 がいちばん上（回廊の高さ）
            y = DECK - k
            for z in (436, 437):
                for yy in range(G + 1, y + 1):
                    f.put(x, yy, z, block("smooth_stone") if yy == y else block("stone_bricks"))
                f.reserved[x, z] = True
        for z in range(z1 + 1, 438):
            for w in (0, -step_dir):                 # 踊り場は、いちばん上の段と、その外側だけ（段に重ねない）
                f.put(top_x + w, DECK, z, block("smooth_stone"))
                f.reserved[top_x + w, z] = True
    fragment(f, "ring", 1, 456, DECK + 1, 432)
    f.route["skyway_west_end"] = (396, DECK + 1, 432)
    i = chest(f, 310, DECK + 1, 432, "east")
    f.chest_loot[i] = CHEST_LOOT
    for x in range(300, 517, 16):
        f.put(x, DECK + 4, 432, light(11))
    f.story_zones.append({"id": "skyway", "box": [300, DECK - 1, 426, 516, DECK + 8, 446]})


def stacks(f):
    """記録保管庫：本棚の迷路（浮遊観測球）。西の奥と東の奥のくぼみに、欠片。防衛のできごと「記録保管庫の守り」の閲覧台"""
    x0, z0, x1, z1 = STACKS
    fragment(f, "plan", 2, 70, G + 1, 520)
    fragment(f, "admin", 3, 270, G + 1, 410)
    # 閲覧台（記録保管庫の守り）
    f.route["stacks_altar"] = (170, G + 1, 480)
    for x in range(164, 177):
        for z in range(474, 487):
            if 166 <= x <= 174 and 476 <= z <= 484:
                f.put(x, G, z, block("polished_deepslate"))
            f.reserved[x, z] = True
    f.put(170, G + 1, 480, block("chiseled_bookshelf", facing="south", slot_0_occupied=True, slot_1_occupied=True, slot_2_occupied=False,
                                 slot_3_occupied=True, slot_4_occupied=False, slot_5_occupied=True))
    f.put(170, G + 2, 480, block("soul_lantern", hanging=False, waterlogged=False))
    # 通り道（広場への口・詰所への口のまわり）は本棚を置かない
    for (bx0, bz0, bx1, bz1) in ((262, 480, 280, 496), (160, 400, 180, 418)):
        f.reserved[bx0:bx1 + 1, bz0:bz1 + 1] = True
    for z in range(z0 + 8, z1 - 6, 10):
        x = x0 + 8
        gap = (z * 7) % 5
        while x < x1 - 8:
            run = 14 + (x + z) % 9
            if (x // 20 + gap) % 3 != 0:
                bookshelf_row(f, x, z, min(x1 - 8, x + run), z + 1, height=5)
            x += run + 4
    i = chest(f, 64, G + 1, 404, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=6)
    f.story_zones.append({"id": "stacks", "box": [x0, G, z0, x1, G + 14, z1]})


def observatory(f):
    """観測塔：下の広間（記録室）と、らせん階段で上がる展望（y64）。展望の望遠鏡のそばと、記録室に、研究院の備忘録の欠片"""
    x0, z0, x1, z1 = OBS
    tx, tz = TOWER
    # らせん階段（塔の壁にそって、時計回りに上がる）
    # 道すじにそって細かくたどり、1段に3マスほど（上がりきるまで、ほぼひと回り）。下は石で埋める（らせんの壁）
    rises = OBS_DECK - G
    stair = {}
    for n in range(2400):
        t = n / 2399.0
        a = math.radians(-90.0 + t * 335.0)
        y = min(OBS_DECK, G + 1 + int(t * rises))
        for r in (TOWER_R - 4, TOWER_R - 3, TOWER_R - 2):
            x = int(round(tx + math.cos(a) * r))
            z = int(round(tz + math.sin(a) * r))
            if (x, z) not in stair:
                stair[(x, z)] = y
    hole = set()
    for (x, z), y in stair.items():
        for yy in range(G + 1, y + 1):
            f.put(x, yy, z, block("calcite") if yy == y else block("smooth_quartz"))
        f.reserved[x, z] = True
        if OBS_DECK - 4 <= y < OBS_DECK:
            hole.add((x, z))
    # 展望（輪の床）と望遠鏡
    for x in range(tx - TOWER_R, tx + TOWER_R + 1):
        for z in range(tz - TOWER_R, tz + TOWER_R + 1):
            d = math.hypot(x - tx, z - tz)
            if 5.5 <= d <= TOWER_R - 0.5 and (x, z) not in hole:
                f.put(x, OBS_DECK, z, block("polished_blackstone") if d > TOWER_R - 1.5 else block("calcite"))
            if TOWER_R - 1.5 < d <= TOWER_R - 0.5:
                f.put(x, OBS_DECK + 1, z, block("iron_bars", north=False, south=False, east=False, west=False, waterlogged=False))
    for y in range(G + 1, OBS_DECK + 6):
        f.put(tx, y, tz, block("waxed_copper_block") if y < OBS_DECK + 3 else block("lightning_rod", facing="up", powered=False,
                                                                                           waterlogged=False))
    f.put(tx, OBS_DECK + 6, tz, block("amethyst_cluster", facing="up", waterlogged=False))
    # 12月5日：塔の、下の広間の屋根より上には壁がなく、らせん階段から広間の屋根へ出て、屋根のふちから奈落へ落ちた。
    # 広間の天井より上から塔の天井まで、塔のまわりを壁で囲む（広間の中から塔へ入る所はそのまま）
    for x in range(tx - TOWER_R - 2, tx + TOWER_R + 3):
        for z in range(tz - TOWER_R - 2, tz + TOWER_R + 3):
            if TOWER_R <= math.hypot(x - tx, z - tz) < TOWER_R + 1.5:
                for y in range(G + 13, G + 41):
                    if f.v[x, y, z] == 0:
                        f.put(x, y, z, block("smooth_quartz"))
    f.reserved[tx, tz] = True
    fragment(f, "ring", 0, tx, OBS_DECK + 1, tz - 9)
    f.route["obs_deck"] = (tx, OBS_DECK + 1, tz - 9)
    # 記録室（下の広間の南西）：研究院の備忘録の欠片と、観測の帳面の石板
    bookshelf_row(f, 560, 540, 600, 541, height=4)
    fragment(f, "ring", 3, 580, G + 1, 534)
    f.route["obs_tablet"] = (620, G + 1, 530)
    f.put(620, G + 1, 530, block("chiseled_stone_bricks"))
    sign(f, 620, G + 1, 532, 0, ["観測塔の帳面", "", "近づくと読める", ""])
    i = chest(f, 766, G + 1, 404, "west")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=11, above=6)
    for k in range(8):
        a = k * math.pi / 4
        f.put(int(tx + math.cos(a) * 10), OBS_DECK + 4, int(tz + math.sin(a) * 10), light(12))
        f.put(int(tx + math.cos(a) * 10), G + 12, int(tz + math.sin(a) * 10), light(12))
    f.story_zones.append({"id": "observatory", "box": [x0, G, z0, x1, OBS_DECK + 10, z1]})


def security(f):
    """警備詰所：見張りの部屋（暗い画面と光る点）・武器庫・司令室（名のある魔物「警備統括機」）。見張りの部屋に、管理者の記録の欠片"""
    x0, z0, x1, z1 = SEC
    # 見張りの部屋（北東。暗い画面の壁）
    for x in range(200, 262):
        for y in range(G + 2, G + 7):
            f.put(x, y, z0, block("black_stained_glass") if (x + y) % 5 else block("light_blue_stained_glass"))
    desk(f, 206, 214, 256, 215)
    for x in range(208, 256, 6):
        coat_chair(f, x, 218, "north", coat=x % 12 == 2)
    fragment(f, "admin", 0, 226, G + 2, 214)
    # 武器庫（南。鉄の棚）
    for x in range(80, 180, 8):
        for y in range(G + 1, G + 4):
            f.put(x, y, 350, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
    # 司令室（名のある魔物：警備統括機）
    sx, sz = 108, 240
    for x in range(sx - 4, sx + 5):
        for z in range(sz - 4, sz + 5):
            f.put(x, G, z, block("polished_blackstone") if (x + z) % 2 else block("gray_concrete"))
            f.reserved[x, z] = True
    i = chest(f, 74, G + 1, 214, "east", "supervisor")
    f.chest_loot[i] = CHEST_LOOT
    f.guardians.append({"id": "supervisor", "enemy": "amemaru:warden", "variant": "amemaru:warden_supervisor",
                        "pos": [sx + 0.5, G + 1, sz + 0.5], "respawn_seconds": 300, "activation": 28, "pillar": -1})
    i = chest(f, 264, G + 1, 366, "west")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=6)
    f.story_zones.append({"id": "security", "box": [x0, G, z0, x1, G + 14, z1]})


def lab(f):
    """飼育区画：失敗作の檻（鉄格子）・強敵の道（細い通路。両わきの檻）・奥の融けあった失敗作の檻。入口の部屋に、研究院の備忘録の欠片"""
    x0, z0, x1, z1 = LAB
    for (kx, kz) in ((580, 230), (580, 290), (640, 250), (640, 320), (740, 330)):
        for dx in range(-7, 8):
            for dz in range(-6, 7):
                if abs(dx) == 7 or abs(dz) == 6:
                    if dz == 6 and abs(dx) <= 1:
                        continue
                    for y in range(G + 1, G + 4):
                        f.put(kx + dx, y, kz + dz, block("iron_bars", north=False, south=False, east=False, west=False, waterlogged=False))
                    f.reserved[kx + dx, kz + dz] = True
        f.put(kx, G + 1, kz, block("white_carpet"))
    # 強敵の道（細い通路。両わきの檻から失敗作）
    for z in range(286, 300):
        for x in (690, 702):
            for y in range(G + 1, G + 4):
                f.put(x, y, z, block("iron_bars", north=False, south=False, east=False, west=False, waterlogged=False))
    # 融けあった失敗作の檻（強敵の道の奥。北東のはし）
    fx, fz = 752, 240
    for x in range(fx - 7, fx + 8):
        for z in range(fz - 6, fz + 7):
            if math.hypot(x - fx, (z - fz) * 1.2) <= 6.4:
                f.put(x, G, z, block("white_concrete_powder") if (x + z) % 3 == 0 else block("packed_mud"))
                f.reserved[x, z] = True
    i = chest(f, 786, G + 1, 212, "west", "fused")
    f.chest_loot[i] = CHEST_LOOT
    f.guardians.append({"id": "fused", "enemy": "amemaru:failed_chimera", "variant": "amemaru:fused_chimera",
                        "pos": [fx + 0.5, G + 1, fz + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    fragment(f, "ring", 2, 600, G + 1, 362)
    i = chest(f, 556, G + 1, 366, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=6)
    f.story_zones.append({"id": "lab", "box": [x0, G, z0, x1, G + 14, z1]})


def white_district(f):
    """白く欠けた区画（ロストの侵食：建物の一部がまるごと白く欠けている。深い所）。隠し部屋と、管理者の記録の欠片"""
    x0, z0, x1, z1 = WHITE_D
    whiten(f, x0 - 6, z0 - 6, x1 + 6, z1 + 6, salt=13, amount=0.75)
    for (bx, bz) in ((80, 90), (150, 120), (210, 80), (120, 160)):
        for x in range(bx - 6, bx + 7):
            for z in range(bz - 4, bz + 5):
                if (abs(x - bx) == 6 or abs(z - bz) == 4) and not (z == bz + 4 and abs(x - bx) <= 1):
                    top = G + 3 + ((x * 13 + z * 7) % 5)
                    for y in range(G + 1, top):
                        f.put(x, y, z, block("white_concrete") if (x + y) % 4 else block("calcite"))
                    f.reserved[x, z] = True
        coat_chair(f, bx, bz, "north", coat=True, mat="birch")
    fragment(f, "admin", 1, 152, G + 1, 121)
    # 隠し部屋（西の白い壁の割れ目の奥。白い粉の床）
    b11.carve_rect_late(f, (22, 112, 34, 128), floor=G, ceil=6, style=S_WHITE3)
    for z in range(119, 122):
        for y in range(G + 1, G + 3):
            for x in range(35, 40):
                f.put(x, y, z, None)
    f.put(37, G + 3, 120, block("cobweb"))
    i = chest(f, 26, G + 1, 120, "east")
    f.chest_loot[i] = DEEP_LOOT
    i = chest(f, 240, G + 1, 66, "south")
    f.chest_loot[i] = DEEP_LOOT
    light_grid(f, x0, z0, x1, z1, step=10, level=8, above=6)
    f.story_zones.append({"id": "white", "box": [x0, G, z0, x1, G + 20, z1]})


def admin(f):
    """管理棟：受付の広間・管理者開発室（机と光る画面・管理者の記録の欠片）"""
    x0, z0, x1, z1 = ADMIN
    for x in range(700, 786):
        for y in range(G + 2, G + 8):
            f.put(x, y, z0, block("black_stained_glass") if (x * 3 + y) % 7 else block("cyan_stained_glass"))
    desk(f, 710, 80, 780, 81)
    for x in range(712, 780, 6):
        coat_chair(f, x, 84, "north", coat=x % 4 == 0)
    fragment(f, "admin", 2, 744, G + 2, 80)
    f.route["admin_tablet"] = (600, G + 1, 120)
    f.put(600, G + 1, 120, block("chiseled_stone_bricks"))
    sign(f, 600, G + 1, 122, 0, ["管理棟の掲示", "", "近づくと読める", ""])
    i = chest(f, 786, G + 1, 180, "west")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=11, above=6)
    f.story_zones.append({"id": "admin", "box": [x0, G, z0, x1, G + 14, z1]})


def front(f):
    """記録庫の前室：記録庫の大扉（光の扉。記録の再構成で開く）・休み処（中継の灯・青い魂のたき火）・選ぶ宝箱・石板"""
    gate = light_door(f, 398, 238, 418, 238, height=10)
    f.archive_gates.append({"id": "vault", "name": "記録庫の大扉", "door": gate, "needs": [r[0] for r in RECORDS]})
    # 扉の上の三つの錠（記録の色の光）
    for x in range(394, 423):
        for y in range(G + 11, G + 17):
            f.put(x, y, 238, block("polished_blackstone_bricks"))
    for k, (rid, name, color, _) in enumerate(RECORDS):
        x = 400 + k * 8
        f.put(x, G + 13, 238, block("sea_lantern"))
        wall_sign(f, x, G + 12, 239, "south", ["", name[:8], "", ""])
    waypoint(f, "front", "記録庫の前室の灯", 360, G + 1, 396, 0)
    f.put(372, G + 1, 396, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["front_rest"] = (372, G + 1, 396)
    f.reserved[360, 396] = True
    f.route["vault_tablet"] = (446, G + 1, 396)
    f.put(446, G + 1, 396, block("chiseled_stone_bricks"))
    sign(f, 446, G + 1, 398, 0, ["記録庫の大扉の銘", "", "近づくと読める", ""])
    i = chest(f, 470, G + 1, 404, "west")
    f.chest_loot[i] = "amemaru:chests/floor13_choice_medicine"
    f.chest_choice[i] = "front"
    i = chest(f, 470, G + 1, 398, "west")
    f.chest_loot[i] = "amemaru:chests/floor13_choice_tools"
    f.chest_choice[i] = "front"
    for (px, pz) in ((346, 252), (470, 252), (346, 380), (470, 380)):
        pillar(f, px, pz, G + 14)
        f.put(px, G + 15, pz, block("sea_lantern"))
    light_grid(f, *FRONT, step=9, level=12, above=7)
    f.story_zones.append({"id": "front", "box": [FRONT[0], G, FRONT[1], FRONT[2], G + 18, FRONT[3]]})


def ramp(f):
    x0, z0, x1, z1 = RAMP
    light_grid(f, x0, z0, x1, z1, step=6, level=11, above=4)
    f.put(400, G + 1, 226, block("chiseled_stone_bricks"))
    f.route["boss_tablet"] = (400, G + 1, 226)
    sign(f, 400, G + 1, 224, 0, ["大記録庫の注意書き", "", "近づくと読める", ""])
    zs = 146
    for x in range(x0, x1 + 1):
        for y in range(AF + 1, AF + 9):
            f.put(x, y, zs, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, zs))
    sign(f, x0 + 2, AF + 1, zs + 3, 8, ["大記録庫", "", "記録管理機が", "見張っている"])


def arena(f):
    """大記録庫：まん中の端末・三つの区画の認証台（西・東・南）・まわりの高い書架の輪・北の出口の段"""
    cx, cz = ARENA
    top = AF + 2
    # まん中の端末（認証鍵を差しこむ所）
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            if math.hypot(x - cx, z - cz) <= 3.2:
                f.put(x, AF, z, block("light_blue_glazed_terracotta", facing="north"))
                f.reserved[x, z] = True
    f.put(cx, AF + 1, cz, block("respawn_anchor", charges=4))
    # 三つの区画の認証台（低い壁で区切られた、くぼみ）
    keys = []
    for (kx, kz) in ((370, 70), (446, 70), (408, 126)):
        for x in range(kx - 3, kx + 4):
            for z in range(kz - 3, kz + 4):
                f.put(x, AF, z, block("polished_deepslate") if math.hypot(x - kx, z - kz) > 1.5 else block("sea_lantern"))
                f.reserved[x, z] = True
        f.put(kx, AF + 1, kz, block("lectern", facing="north", has_book=False, powered=False))
        keys.append([kx, AF + 2, kz])
        for (dx, dz) in ((-5, 0), (5, 0), (0, -5), (0, 5)):
            if math.hypot(kx + dx - cx, kz + dz - cz) > 12:
                for y in range(AF + 1, AF + 3):
                    f.put(kx + dx, y, kz + dz, block("polished_blackstone_brick_wall", up=True, north="none", south="none", east="none",
                                                     west="none", waterlogged=False))
    # 出口の円と次の階への円の台（北の壁の前の高い段）
    for x in range(392, 426):
        for z in range(34, 42):
            if f.play[x, z]:
                for yy in range(AF + 1, top + 1):
                    f.put(x, yy, z, block("polished_blackstone_bricks") if yy == top else block("deepslate_tiles"))
                f.reserved[x, z] = True
    exc, ezc = 398, 37
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, top, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("gold_block"))
    for sx in (396, 420):
        for k in range(1, top - AF):
            for w in range(-1, 2):
                for y in range(AF + 1, top - k + 1):
                    f.put(sx + w, y, 41 + k, block("polished_blackstone"))
                f.reserved[sx + w, 41 + k] = True
    f.exit_circle = (exc, ezc)
    f.arena_top = top
    # まわりの高い書架の輪（半径 51〜53。ところどころ白く欠けている）
    for k in range(0, 360, 2):
        a = math.radians(k)
        for r in (52, 53):
            x = int(round(cx + math.cos(a) * r))
            z = int(round(cz + math.sin(a) * r))
            if not f.play[x, z] or f.reserved[x, z] or (z < 46 and 380 < x < 436):
                continue
            hgt = 8 if (k // 10) % 4 else 3
            for y in range(AF + 1, AF + 1 + hgt):
                white = (k // 10) % 7 == 3
                f.put(x, y, z, block("white_concrete") if white else block("bookshelf") if (y - AF) % 4 else block("dark_oak_planks"))
            f.reserved[x, z] = True
    for k in range(12):
        a = k * math.pi / 6
        lx = int(round(cx + math.cos(a) * 44))
        lz = int(round(cz + math.sin(a) * 44))
        if not f.play[lx, lz] or f.reserved[lx, lz]:
            continue
        for yy in range(AF + 1, AF + 9):
            f.put(lx, yy, lz, block("quartz_pillar", axis="y"))
        f.put(lx, AF + 9, lz, block("sea_lantern"))
        f.reserved[lx, lz] = True
    light_grid(f, cx - ARENA_R, cz - ARENA_R, cx + ARENA_R, cz + ARENA_R, step=8, level=13, above=8)
    f.boss_marks = {
        "center": [[cx, AF + 1, cz]],
        "console": [[cx, AF + 1, cz]],
        "keys": keys,
    }
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, AF, cz - ARENA_R, cx + ARENA_R, AF + 30, cz + ARENA_R]})


# ================================================================ 敵の出る所

# (id, 敵, x, y, z, 半径, 最大, 湧きなおし秒, (組の最小, 最大), 近づく距離)
SPAWNS = [
    # 正門と大通り
    ("ent_ghosts", "log_ghost", 408, G + 1, 744, 10, 2, 90, (1, 2), 28),
    ("ave_wardens", "warden", 408, G + 1, 660, 14, 2, 100, (1, 1), 32),
    ("ave_orbs", "observer_orb", 408, G + 1, 600, 12, 3, 80, (1, 2), 32),
    # 講義棟（ログゴーストが多い）
    ("lecture_ghosts_n", "log_ghost", 230, G + 1, 672, 20, 4, 80, (2, 3), 34),
    ("lecture_ghosts_s", "log_ghost", 200, G + 1, 740, 16, 3, 90, (1, 2), 30),
    ("lecture_chimera", "failed_chimera", 290, G + 1, 700, 8, 1, 120, (1, 1), 30),
    # 研究員の寮（休み処のまわりは少ない）
    ("dorm_ghosts", "log_ghost", 640, G + 1, 684, 16, 3, 90, (1, 2), 30),
    ("dorm_orbs", "observer_orb", 520, G + 1, 640, 8, 1, 110, (1, 1), 26),
    # 中央広場
    ("plaza_wardens", "warden", 340, G + 1, 490, 16, 2, 100, (1, 2), 34),
    ("plaza_orbs", "observer_orb", 470, G + 1, 470, 18, 4, 80, (2, 3), 36),
    ("plaza_ghosts", "log_ghost", 408, G + 1, 450, 14, 2, 90, (1, 2), 30),
    # 記録保管庫
    ("stacks_orbs", "observer_orb", 150, G + 1, 440, 22, 4, 80, (2, 3), 36),
    ("stacks_ghosts", "log_ghost", 220, G + 1, 530, 18, 3, 90, (1, 2), 32),
    ("stacks_wardens", "warden", 100, G + 1, 470, 12, 2, 110, (1, 1), 30),
    # 観測塔
    ("obs_orbs", "observer_orb", 620, G + 1, 470, 20, 4, 80, (2, 3), 36),
    ("obs_wardens", "warden", 740, G + 1, 530, 12, 2, 110, (1, 1), 30),
    ("obs_deck_orbs", "observer_orb", 700, OBS_DECK + 1, 484, 4, 2, 120, (1, 1), 24),
    # 警備詰所（ウォーデンが多い）
    ("sec_wardens_e", "warden", 220, G + 1, 260, 22, 4, 90, (2, 2), 36),
    ("sec_wardens_s", "warden", 130, G + 1, 330, 18, 3, 100, (1, 2), 34),
    ("sec_orbs", "observer_orb", 180, G + 1, 290, 14, 2, 90, (1, 2), 30),
    # 飼育区画（失敗作が多い）
    ("lab_chimeras_w", "failed_chimera", 610, G + 1, 260, 18, 3, 90, (1, 2), 34),
    ("lab_chimeras_e", "failed_chimera", 720, G + 1, 340, 16, 3, 90, (1, 2), 34),
    ("lab_chimeras_path", "failed_chimera", 696, G + 1, 292, 4, 2, 100, (2, 2), 28),
    ("lab_ghosts", "log_ghost", 600, G + 1, 330, 12, 2, 100, (1, 1), 30),
    # 白く欠けた区画（深い所。強い組）
    ("white_chimeras", "failed_chimera", 120, G + 1, 100, 24, 4, 80, (2, 3), 40),
    ("white_ghosts", "log_ghost", 200, G + 1, 140, 22, 4, 80, (2, 3), 38),
    ("white_wardens", "warden", 180, G + 1, 80, 16, 3, 90, (2, 2), 36),
    # 管理棟
    ("admin_wardens", "warden", 640, G + 1, 120, 18, 3, 90, (1, 2), 34),
    ("admin_orbs", "observer_orb", 740, G + 1, 140, 16, 3, 90, (1, 2), 32),
    ("admin_ghosts", "log_ghost", 700, G + 1, 100, 12, 2, 100, (1, 2), 30),
    # 記録庫の前室（休み処のまわりは少ない）
    ("front_orbs", "observer_orb", 450, G + 1, 280, 10, 2, 110, (1, 1), 30),
]

DAILY = {
    "lecture_ghosts_n": [{}, {"center": (190, 700)}, {"center": (270, 670), "group": [3, 3]}],
    "plaza_orbs": [{}, {"center": (350, 450)}, {"center": (470, 540), "group": [3, 3]}],
    "stacks_orbs": [{}, {"center": (240, 440)}, {"center": (100, 530), "group": [3, 3]}],
    "sec_wardens_e": [{}, {"center": (200, 320)}, {"center": (240, 230), "group": [3, 3]}],
    "lab_chimeras_w": [{}, {"center": (640, 230)}, {"center": (590, 330), "group": [2, 2]}],
    "white_chimeras": [{}, {"center": (200, 160)}, {"center": (80, 150), "group": [3, 3]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if not f.play[x, z]:
            raise SystemExit("湧く所が歩ける所の外：%s %s" % (id_, (x, z)))
        yy = y if y > G + 1 else int(f.fh[x, z]) + 1
        zone = {"id": id_, "enemy": "amemaru:" + enemy, "center": [x, yy, z], "radius": radius, "max": max_,
                "respawn_seconds": respawn, "group": list(group), "activation": activation}
        daily = DAILY.get(id_)
        if daily:
            days = []
            for d in daily:
                e = {}
                if "center" in d:
                    dx, dz = d["center"]
                    if not f.play[dx, dz]:
                        raise SystemExit("日替わりの湧く所が歩ける所の外：%s %s" % (id_, (dx, dz)))
                    e["center"] = [dx, int(f.fh[dx, dz]) + 1, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板・追跡・防衛・群れが散る）・記録の文

GUIDE_TEXT = ("接続研究院へ、ようこそ。都市の記録は、大記録庫に収められている。……古い掲示の下に、新しい走り書き。"
              "「記録は砕けて、都市じゅうに散った。欠片を拾い、中央広場の再構成台へ持っていけ。三つの記録がそろえば、記録庫の大扉が開く」"
              "\n欠片は、誰が拾っても、みんなの分になる。手分けして集めよ")
TERMINAL_TEXT = ("再構成台。欠片がそろった記録を、ここで読める形に戻す。台に手をかざせ（右クリック）。"
                 "\n概要書の欠片は、南の講義棟と寮・広場・西の保管庫に。管理者の記録の欠片は、北西の詰所と白く欠けた所・北東の管理棟・保管庫の東に。"
                 "研究院の備忘録の欠片は、東の観測塔の上と下・空中回廊・北東の飼育区画に")
LECTURE_TEXT = ("黒板の走り書き。「全員の心を、完全につなげる。誤解も、争いも、孤独もなくなる」。その下に、別の人の字で、"
                "小さく書き足してある。「でも、痛みは？」。答えは書かれていない")
OBS_TEXT = ("観測の帳面。毎晩、同じ空の同じ所を測った数が並ぶ。最後の頁だけ、字が乱れている。"
            "「観測環の調整、本日も延期。研究院の全員が、別の計画に駆り出されている」……")
ADMIN_TEXT = ("管理棟の掲示。「管理者の起動の日程。立ち会う者は、記録の番号を控えておくこと」。"
              "掲示の端に、誰かの落書き。小さな丸の中に、斜めの線。")
VAULT_TEXT = ("記録庫の大扉の銘。「ここに、都市のすべての記録を収める。不要な記録は、管理機が削除する」。"
              "\n扉の上の三つの錠は、三つの記録に応える。記録を再構成すれば、錠は光る")
BOSS_TEXT = ("大記録庫の注意書き。記録管理機アーキビストは、侵入者を「不要な記録」として削除しようとする。"
             "削除の光に照らされた者は、仲間のそばに立て。ひとりでいると、削除が重くなる。"
             "\n管理機が区画を封じたら、三つの区画の認証台に鍵が出る。三つの鍵を、まん中の端末へ。鍵がそろうと、管理機は止まる"
             "（鍵を運ぶ者は、足が遅い。守れ）。全削除の秒読みが始まったら、急げ")

# 記録の再構成で読める3つの古代記録（records/f13_sync_plan.json・f13_admin_log.json・f13_ring_memo.json の題と頁。再構成台で
# 再構成すると、同じ階・同じ題の古代記録が記録帳に残る。文は記録の定義から読み、ここでは書き直さない）
RECORD_FILES = {"plan": "f13_sync_plan", "admin": "f13_admin_log", "ring": "f13_ring_memo"}


def record_text(rid):
    with open(os.path.join(RES, "amemaru", "records", RECORD_FILES[rid] + ".json"), encoding="utf-8") as fp:
        d = json.load(fp)
    return d["title"], "\n".join(d["pages"])


def route_json(f):
    dx, dy, dz = f.route["dorm_rest"]
    fx, fy, fz = f.route["front_rest"]
    return {
        "rest_spots": [{"id": "dorm", "name": "研究員の寮の談話室", "pos": [dx, dy, dz], "radius": 8.0},
                       {"id": "front", "name": "記録庫の前室", "pos": [fx, fy, fz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["guide_tablet"]), "title": "都市の案内板", "text": GUIDE_TEXT},
            {"pos": list(f.route["terminal_tablet"]), "title": "再構成台", "text": TERMINAL_TEXT},
            {"pos": list(f.route["lecture_tablet"]), "title": "講義棟の黒板", "text": LECTURE_TEXT},
            {"pos": list(f.route["obs_tablet"]), "title": "観測塔の帳面", "text": OBS_TEXT},
            {"pos": list(f.route["admin_tablet"]), "title": "管理棟の掲示", "text": ADMIN_TEXT},
            {"pos": list(f.route["vault_tablet"]), "title": "記録庫の大扉の銘", "text": VAULT_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "大記録庫の注意書き", "text": BOSS_TEXT},
        ],
        "chases": [{
            "id": "copy_ghost", "name": "記録の写しを抱えたログゴースト", "enemy": "amemaru:log_ghost",
            "variant": "amemaru:log_ghost_carrier", "spots": [[300, G + 1, 700], [262, G + 1, 646], [290, G + 1, 764]],
            "den": [236, G + 1, 764], "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 240,
            "items": [{"item": "amemaru:research_paper", "count": 3}, {"item": "amemaru:archive_core_shard", "count": 1}],
            "escaped": "%sは、控え室の暗がりへ溶けて消えた……",
            "caught": "%sに追いついた！ 抱えていた写しは、まだ読める",
        }],
        "defenses": [{
            "id": "stacks_guard", "name": "記録保管庫の守り", "altar": list(f.route["stacks_altar"]), "radius": 26, "reach": 7, "seconds": 60,
            "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:failed_chimera", "count": 2},
                      {"at": 10, "enemy": "amemaru:observer_orb", "count": 2},
                      {"at": 20, "enemy": "amemaru:failed_chimera", "count": 2},
                      {"at": 30, "enemy": "amemaru:log_ghost", "count": 3},
                      {"at": 40, "enemy": "amemaru:failed_chimera", "count": 2}],
            "spawns": [[70, G + 1, 410], [270, G + 1, 550], [70, G + 1, 550], [270, G + 1, 420]],
            "exp": 320,
            "items": [{"item": "amemaru:research_paper", "count": 2}, {"item": "amemaru:lens_shard", "count": 2}],
            "start": "記録保管庫を守れ！ %s秒、失敗作に閲覧台の記録を食べさせるな",
            "done": "%sを守りきった！ 閲覧台の記録が、静かに光を取り戻した",
            "failed": "%sの記録が、白く食い荒らされてしまった……",
        }],
        "scatter": {"guardian": "fused", "enemy": "amemaru:failed_chimera", "seconds": 600,
                    "message": "融けあった失敗作が倒れると、檻の失敗作たちは、白い区画の奥へ散っていった……"},
    }


# ================================================================ 階の定義

def archive_json(f):
    records = []
    for rid, name, color, story in RECORDS:
        title, text = record_text(rid)
        frs = f.fragments[rid]
        if any(p is None for p in frs):
            raise SystemExit("記録の欠片が足りない：%s %s" % (rid, frs))
        records.append({"id": rid, "name": name, "color": color, "title": title, "text": text, "fragments": frs, "story": story})
    return {"terminal": f.terminal, "records": records, "gates": f.archive_gates}


def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    top = f.arena_top
    return {
        "_comment": "塔の13階「崩壊した研究都市」（tools/mapgen/build_floor13.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 3,
        "name": "崩壊した研究都市",
        "chapter_title": "第3章　灼熱の深層",
        "recommended_level": [52, 59],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor13/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:archivist",
            "name": "大記録庫",
            "spawn": {"pos": [cx + 0.5, AF + 1, cz - 14.5], "yaw": 0},
            "arena": {"center": [cx + 0.5, AF + 1, cz + 0.5], "radius": ARENA_R + 1.0, "y_min": AF - 2, "y_max": AF + 40},
            "seal": [[min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)]],
            "start_radius": 46,
            "respawn_seconds": 180,
            "max_players": 6,
            "hp_min_players": 2,
            "hp_per_extra_player": 0.45,
            "attack_per_extra_player": 0.05,
            "pace_per_extra_player": 0.03,
            "enrage_seconds": 1080,
            "exit": {"center": [exc + 0.5, top + 1, ezc + 0.5], "radius": 2.6},
            "next": {"center": [exc + NEXT_DX + 0.5, top + 1, ezc + 0.5], "radius": 2.6},
        },
        "pillars": [],
        "pillars_done": "三つの錠が記録の色に光り、記録庫の大扉の光が、静かにほどけた……",
        "spawns": spawn_zones(f),
        "guardians": f.guardians,
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 研究都市の夜（青い霧）
        "environment": {"fog": [28, 170], "fog_color": "#1A2234"},
        "abyss_y": AF - 6,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "archive+guardians",
        "archive": archive_json(f),
        "relics": [],
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.fragments = {rid: [None] * 4 for rid, _, _, _ in RECORDS}
    f.archive_gates = []
    f.terminal = None
    layout(f)
    b11.rock_fill(f)
    carve(f)
    sky_ceiling(f)
    edge_walls(f)
    windows(f, 0, 0, SIZE - 1, SIZE - 1)
    arena(f)
    ramp(f)
    front(f)
    admin(f)
    white_district(f)
    lab(f)
    security(f)
    observatory(f)
    stacks(f)
    plaza(f)
    dorm(f)
    lecture(f)
    avenue(f)
    entrance(f)
    finalize(f)
    # 12月5日：歩ける所の直し（落ちると出られない穴・意図しない奈落の縁・階の外へ出られる所。fixes/floor13.json）
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, 13)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor13") if out else os.path.join(RES, "structures", "map", "floor13")
    json_path = os.path.join(out, "floor13.json") if out else os.path.join(RES, "amemaru", "floors", "floor13.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "記録:", {k: len(v) for k, v in f.fragments.items()},
          "見えない灯:", f.lights)
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor13_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (30, 32, 40)
    colors = {S_STREET: (120, 120, 128), S_PLAZA: (200, 200, 196), S_HALL: (150, 110, 70), S_DORM: (190, 170, 120), S_STACK: (90, 70, 50),
              S_OBS: (170, 170, 200), S_SEC: (110, 110, 120), S_LAB: (120, 100, 80), S_ADMIN: (200, 190, 200), S_VAULT: (70, 70, 90),
              S_WHITE3: (245, 245, 245)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"warden": (120, 160, 255), "failed_chimera": (255, 120, 60), "log_ghost": (220, 220, 255), "observer_orb": (255, 230, 0)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    rcol = {"plan": (126, 200, 255), "admin": (255, 210, 122), "ring": (201, 168, 255)}
    for rec in data["archive"]["records"]:
        for (x, _, z) in rec["fragments"]:
            dr.rectangle(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=rcol[rec["id"]], width=3)
    tx, _, tz = data["archive"]["terminal"]
    dr.ellipse(((tx - 5) * scale, (tz - 5) * scale, (tx + 5) * scale, (tz + 5) * scale), outline=(0, 255, 255), width=3)
    for c in data["chests"]:
        x, _, z = c["pos"]
        dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(255, 140, 0), width=2)
    for g in data["guardians"]:
        x, _, z = g["pos"]
        dr.rectangle(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 0, 0), width=3)
    for w in data["waypoints"]:
        x, _, z = w["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(120, 230, 255), width=3)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 255, 255), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
