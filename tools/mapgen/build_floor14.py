"""塔の14階「封印された実験区画」の地形と道中とボスの同期実験場を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義
（floors/floor14.json）を書き出す（12月1日。その13。第3章。改善計画 B-8「10〜20階に使う設計基準」の第3章の物差しで作る）。

Phase 0-A 9章の14階（確定）：封鎖された実験棟。無数の椅子が円形に並ぶ「同期実験場」。警報灯と非常隔壁。「異界観測所」への通路は封鎖
されて、見えるだけ。雑魚は隔離兵器（壁を作ってパーティを分断する）・同期体ユニゾン（3体がまったく同じ動きをし、ダメージも共有する）・
警報ドローン（鳴ると敵が増える）・欠落の塊（触れるとロスト状態）。ボスは同期体の集合コーラス（実験の参加者の残響が融合した巨体。分裂した体が
HPを共有し、均等に削らないと回復する）。ギミックは4か所の封印を、制限時間内にほぼ同時に解除する。古代記録「同期実験・最終日の記録」。
14日目（大断絶の真相が分かる）。ロストの侵食：ロストの発生地点。パーティHUDが乱れる状態が頻発する。第3章の色は赤橙・真鍮・黒曜石・
青い回路（14階は実験棟の白い壁と、赤い警報灯と、青い回路の線）。

使い方:
  python3 tools/mapgen/build_floor14.py                        # Modの structures/map/floor14/ と floors/floor14.json を書き直す
  python3 tools/mapgen/build_floor14.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月1日【補完】。docs/phase8_lab.md）：
  - 816×816、高さ128。床は y40（立つのは 41。11〜13階と同じ）。実験棟の中なので、どこも天井がある（白い天井と光の板）。
    ボスの同期実験場は床が y30
  - 区画：搬入口（入口）→ 除染の間 → 中央の大廊下（半ば閉じた非常隔壁）→ 封印の環（中央の制御広間を囲む四角い廊下。四つの角に封印盤の
    部屋）→ 動力棟（南西）・被験者棟（南東。休み処）・同期訓練棟（北西。同期体の二重唱）・観測準備棟（北東。警報の区画・「異界観測所」への
    封鎖された通路）→ 隔離区画（北西の奥。隠し部屋）・欠落の溜まり（北東の奥。ロストの発生地点・強敵の道の奥に欠落の母塊）→
    第一隔壁の前（休み処・選ぶ宝箱・第一隔壁）→ 制御室（古代記録「同期実験・最終日の記録」）→ 実験場への階段 → 同期実験場（ボス）
  - 4つの封印（bulkhead）：封印の環の四つの角の封印盤を、ほぼ同時に構える（構えの秒は人数で変わる。ひとりなら長い）。四つがそろうと
    第一隔壁が開く（tower/lab/BulkheadService）。ロストの発生地点（vents）の中は、ときどきロスト状態「乱れ」
  - 封印は「第一隔壁が開いた（みんな。その日のうち）＋名のある魔物2体（人ごと）」（bulkhead+guardians）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・岩を詰める・書き出す）を、そのまま借りる（FLOOR だけ14にする）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 14
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、14階の印で置く
from build_floor11 import (Floor, Rand, block, carve, chest, edge_walls, finalize, light, return_circle,  # noqa: E402
                           save_pieces, sign, stairs, thing, wall_sign, waypoint, light_grid, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G, AF = b11.G, b11.AF
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor14_lab"
DEEP_LOOT = "amemaru:chests/floor14_deep"

R = Rand(1414)

# 実験棟の壁（岩の代わり。白い壁と、灰の柱）
b11.ROCK = [("white_concrete", 22), ("smooth_quartz", 18), ("light_gray_concrete", 18), ("quartz_bricks", 12), ("polished_diorite", 10),
            ("gray_concrete", 10), ("calcite", 8), ("iron_block", 2)]
LAB_FLOOR = [("smooth_quartz", 28), ("white_concrete", 22), ("calcite", 18), ("quartz_bricks", 16), ("polished_diorite", 16)]
HALL_FLOOR = [("light_gray_concrete", 30), ("polished_andesite", 24), ("smooth_stone", 22), ("gray_concrete", 14), ("stone_bricks", 8),
              ("iron_block", 2)]
POWER_FLOOR = [("polished_deepslate", 28), ("deepslate_tiles", 24), ("gray_concrete", 18), ("polished_blackstone", 14), ("iron_block", 4),
               ("cracked_deepslate_tiles", 12)]
WARD_FLOOR = [("birch_planks", 34), ("smooth_quartz", 22), ("white_terracotta", 20), ("light_gray_concrete", 24)]
TRAIN_FLOOR = [("white_concrete", 28), ("smooth_quartz", 24), ("polished_diorite", 26), ("light_blue_terracotta", 14), ("cyan_terracotta", 8)]
OBS_FLOOR = [("polished_blackstone", 26), ("deepslate_tiles", 26), ("calcite", 16), ("smooth_quartz", 16), ("polished_deepslate", 16)]
CELL_FLOOR = [("gray_concrete", 34), ("polished_andesite", 26), ("cracked_stone_bricks", 14), ("light_gray_concrete", 26)]
FRONT_FLOOR = [("polished_deepslate", 26), ("deepslate_tiles", 26), ("polished_blackstone_bricks", 22), ("chiseled_deepslate", 6),
               ("cracked_deepslate_tiles", 20)]
ARENA_FLOOR = [("smooth_quartz", 30), ("white_concrete", 26), ("calcite", 20), ("polished_diorite", 18), ("light_blue_terracotta", 6)]
WHITE = b11.WHITE

S_LAB, S_HALL, S_POWER, S_WARD, S_TRAIN, S_OBS, S_CELL, S_POOL, S_FRONT, S_ARENA = 51, 52, 53, 54, 55, 56, 57, 58, 59, 60
b11.STYLE_TABLE.update({S_LAB: LAB_FLOOR, S_HALL: HALL_FLOOR, S_POWER: POWER_FLOOR, S_WARD: WARD_FLOOR, S_TRAIN: TRAIN_FLOOR,
                        S_OBS: OBS_FLOOR, S_CELL: CELL_FLOOR, S_POOL: WHITE, S_FRONT: FRONT_FLOOR, S_ARENA: ARENA_FLOOR})

ENTRY = (408, 792)
ENT = (352, 740, 464, 800)          # 搬入口（入口の広場）
DECON = (380, 680, 436, 739)        # 除染の間
MAIN = (398, 574, 418, 679)         # 中央の大廊下（封印の環の南の辺まで）
RING = (300, 390, 516, 570)         # 封印の環（廊下のまん中の線の四つの角）
RING_W = 3                          # 封印の環の廊下の幅（2w+1 = 7）
HUB = (352, 436, 464, 524)          # 中央の制御広間（環の内がわ）
POWER = (60, 600, 296, 740)         # 動力棟（南西）
WARD = (520, 600, 756, 740)         # 被験者棟（南東。休み処）
TRAIN = (60, 240, 270, 380)         # 同期訓練棟（北西）
OBSERVE = (546, 240, 756, 380)      # 観測準備棟（北東。警報の区画）
CELLS = (40, 60, 260, 200)          # 隔離区画（北西の奥。隠し部屋）
POOL = (556, 60, 700, 200)          # 欠落の溜まり（北東の奥。深い所）
VOID = (720, 60, 800, 210)          # 「異界観測所」の手前の暗がり（見えるだけ。歩けない。ガラスの壁 z 211 のすぐ北）
FRONT = (340, 300, 476, 383)        # 第一隔壁の前
GATE_Z = 299                        # 第一隔壁（封印の条件）
CONTROL = (366, 216, 450, 298)      # 制御室（古代記録）
RAMP = (398, 140, 418, 215)         # 同期実験場への階段（北のはしは実験場に入る）
ARENA = (408, 88)                   # 同期実験場のまん中
ARENA_R = 56

# 封印盤（封印の環の四つの角の部屋。id, 名前, 棟, 角）
CONSOLES = [
    ("power", "動力棟の封印盤", "動力棟", (RING[0], RING[3])),
    ("ward", "被験者棟の封印盤", "被験者棟", (RING[2], RING[3])),
    ("training", "訓練棟の封印盤", "訓練棟", (RING[0], RING[1])),
    ("observe", "観測棟の封印盤", "観測棟", (RING[2], RING[1])),
]


def lab_thing(index, group):
    return Compound({"id": String("amemaru:floor_thing"), "floor": Int(FLOOR), "index": Int(index), "group": String(group)})


def stone_at(table, x, y, z, salt=0):
    return block(R.pick(table, x, y, z, salt))


# ================================================================ 2Dの形

def layout(f):
    c = b11
    # 搬入口・除染の間・中央の大廊下
    c.carve_rect(f, ENT, ceil=14, dome=4, style=S_HALL)
    c.carve_rect(f, DECON, ceil=9, style=S_LAB)
    c.carve_line(f, [(408, 679), (408, 676)], w=6, ceil=9, style=S_LAB)
    c.carve_rect(f, MAIN, ceil=10, style=S_HALL)
    # 点検路（分かれ道）：除染の間の西と東から、細く暗い管の道で封印の環の南の辺へ（大廊下の警報を避けられるが、遠回りで、
    # 欠落の塊とロストの発生地点がある）
    c.carve_line(f, [(379, 712), (366, 712), (366, 574)], w=1, ceil=4, style=S_CELL)
    c.carve_line(f, [(437, 712), (450, 712), (450, 574)], w=1, ceil=4, style=S_CELL)
    # 封印の環（四角い廊下）と、四つの角の封印盤の部屋
    x0, z0, x1, z1 = RING
    c.carve_line(f, [(x0, z0), (x1, z0), (x1, z1), (x0, z1), (x0, z0)], w=RING_W, ceil=8, style=S_HALL)
    for (_, _, _, (cx, cz)) in CONSOLES:
        c.carve_rect(f, (cx - 11, cz - 11, cx + 11, cz + 11), ceil=10, dome=3, style=S_LAB)
    # 中央の制御広間（環の内がわ）と、環へのつなぎ（南・北・東・西）
    c.carve_rect(f, HUB, ceil=14, dome=5, style=S_LAB)
    c.carve_line(f, [(408, 525), (408, 566)], w=5, ceil=9, style=S_HALL)
    c.carve_line(f, [(408, 394), (408, 435)], w=5, ceil=9, style=S_HALL)
    c.carve_line(f, [(304, 480), (351, 480)], w=3, ceil=8, style=S_HALL)
    c.carve_line(f, [(465, 480), (512, 480)], w=3, ceil=8, style=S_HALL)
    # 四つの棟と、封印の環のつなぎ
    c.carve_rect(f, POWER, ceil=14, dome=4, style=S_POWER)
    c.carve_line(f, [(290, 574), (290, 599)], w=3, ceil=8, style=S_POWER)
    c.carve_rect(f, WARD, ceil=9, style=S_WARD)
    c.carve_line(f, [(526, 574), (526, 599)], w=3, ceil=8, style=S_WARD)
    c.carve_rect(f, TRAIN, ceil=12, style=S_TRAIN)
    c.carve_line(f, [(271, 370), (300, 370), (300, 388)], w=3, ceil=8, style=S_TRAIN)
    c.carve_rect(f, OBSERVE, ceil=12, style=S_OBS)
    c.carve_line(f, [(545, 370), (516, 370), (516, 388)], w=3, ceil=8, style=S_OBS)
    # 奥：隔離区画（訓練棟の北）と、欠落の溜まり（観測棟の北。強敵の道）
    c.carve_rect(f, CELLS, ceil=9, style=S_CELL)
    c.carve_line(f, [(150, 201), (150, 239)], w=3, ceil=7, style=S_CELL)
    c.carve_rect(f, POOL, ceil=16, dome=8, style=S_POOL)
    c.carve_line(f, [(620, 201), (620, 239)], w=2, ceil=6, style=S_POOL)
    # 「異界観測所」への通路（観測棟の北東のすみから北へ。ガラスの壁で行き止まり）
    c.carve_line(f, [(742, 239), (742, 214)], w=3, ceil=7, style=S_OBS)
    # 第一隔壁の前・制御室・実験場への階段・同期実験場
    c.carve_rect(f, FRONT, ceil=14, dome=3, style=S_FRONT)
    c.carve_line(f, [(408, 384), (408, 386)], w=8, ceil=9, style=S_FRONT)
    c.carve_rect(f, CONTROL, ceil=11, style=S_FRONT)
    c.carve_rect(f, RAMP, ceil=10, style=S_FRONT)
    ramp_heights(f)
    c.carve_disk(f, ARENA[0], ARENA[1], ARENA_R + 1, floor=AF, ceil=32, style=S_ARENA, dome=6)


def ramp_heights(f):
    x0, z0, x1, z1 = RAMP
    for z in range(z0, z1 + 1):
        t = (z1 - z) / float(z1 - z0)
        fl = int(round(G - (G - AF) * min(1.0, max(0.0, (t - 0.12) / 0.76))))
        f.fh[x0:x1 + 1, z] = fl
        f.ch[x0:x1 + 1, z] = fl + 10


def lab_ceiling(f):
    """実験棟の天井：白い天井に、光の板（ところどころ）と、青い回路の線。欠落の溜まりは白い天井のまま"""
    xs, zs = np.nonzero(f.play)
    panel = f.idx(block("sea_lantern"))
    white = [f.idx(block("white_concrete")), f.idx(block("smooth_quartz")), f.idx(block("white_concrete"))]
    circuit = f.idx(block("light_blue_stained_glass"))
    for x, z in zip(xs.tolist(), zs.tolist()):
        y = int(f.ch[x, z])
        if y >= HEIGHT - 1 or int(f.style[x, z]) == S_POOL:
            continue
        if x % 9 == 4 and z % 9 == 4:
            f.v[x, y, z] = panel
        elif (x % 18 == 0 or z % 18 == 0) and int(f.style[x, z]) in (S_HALL, S_LAB):
            f.v[x, y, z] = circuit
        else:
            f.v[x, y, z] = white[(x * 7 + z * 3) % 3]


# ================================================================ 部品

def pillar(f, x, z, top, mat="quartz_pillar", cap="chiseled_quartz_block"):
    for y in range(int(f.fh[x, z]) + 1, top):
        f.put(x, y, z, block(mat, axis="y") if mat.endswith("pillar") else block(mat))
    f.put(x, top, z, block(cap))
    f.reserved[x, z] = True


def chair(f, x, z, facing, mat="birch", tag=False):
    """椅子（階段）。被験者の椅子には、番号の札（白い旗）が背に下がる。facing は座った人が向く方"""
    back = {"north": "south", "south": "north", "east": "west", "west": "east"}[facing]
    y = int(f.fh[x, z]) + 1
    f.put(x, y, z, stairs(mat, back))
    f.reserved[x, z] = True
    if tag:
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


def alarm_light(f, x, y, z):
    """警報灯（壁に埋めた赤いガラスの奥に、光る石）。壁の中の所に置く"""
    if f.get(x, y, z) is None:
        return
    f.put(x, y, z, block("red_stained_glass"))


def alarm_lights(f, x0, z0, x1, z1, y_off=5, step=12):
    """歩ける所のすぐ外の壁に、警報灯を並べる"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.play[x, z] or (x * 3 + z * 5) % step:
                continue
            near = any(0 <= x + dx < SIZE and 0 <= z + dz < SIZE and f.play[x + dx, z + dz] for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if not near:
                continue
            fl = G
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < SIZE and 0 <= z + dz < SIZE and f.play[x + dx, z + dz]:
                    fl = int(f.fh[x + dx, z + dz])
            y = fl + y_off
            if f.get(x, y, z) is not None:
                f.put(x, y, z, block("red_stained_glass"))
                # 奥の光る石（ガラスの向こう）
                for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    bx, bz = x - dx, z - dz
                    if 0 <= x + dx < SIZE and 0 <= z + dz < SIZE and f.play[x + dx, z + dz] and 0 <= bx < SIZE and 0 <= bz < SIZE:
                        if not f.play[bx, bz]:
                            f.put(bx, y, bz, block("shroomlight"))


def hazard_frame(f, x0, x1, z, y0, y1):
    """非常隔壁のふち（黄と黒の縞）"""
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            if x in (x0, x1) or y == y1:
                f.put(x, y, z, block("yellow_concrete") if (x + y) % 2 else block("black_concrete"))


def half_bulkhead(f, z, gap=(404, 412), low=3):
    """半ば閉じた非常隔壁（大廊下を横切る鉄の壁。まん中の低い口と、両わきの点検口だけ通れる）"""
    x0, _, x1, _ = MAIN
    for x in range(x0, x1 + 1):
        top = int(f.ch[x, z])
        for y in range(G + 1, top):
            in_gap = gap[0] <= x <= gap[1] and y <= G + low
            side = (x in (x0 + 1, x0 + 2, x1 - 1, x1 - 2)) and y <= G + 2
            if in_gap or side:
                continue
            f.put(x, y, z, block("iron_block") if (x + y) % 5 else block("polished_blackstone_bricks"))
        f.reserved[x, z] = True
    for x in range(gap[0] - 1, gap[1] + 2):
        f.put(x, G + low + 1, z, block("yellow_concrete") if x % 2 else block("black_concrete"))
    for side in (x0 - 1, x1 + 1):
        alarm_light(f, side, G + 6, z)


def door_gap(f, x0, z0, x1, z1, height=4):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(G + 1, G + 1 + height):
                f.put(x, y, z, None)


def wall_off(f, x0, z0, x1, z1, mat="white_concrete"):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(int(f.fh[x, z]) + 1, int(f.ch[x, z])):
                f.put(x, y, z, block(mat))
            f.reserved[x, z] = True


def partition(f, x0, z0, x1, z1, mat="light_gray_concrete", height=5, doors=()):
    """部屋の仕切り（床から height の高さの壁。doors の所は口を開ける）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if any(dx0 <= x <= dx1 and dz0 <= z <= dz1 for (dx0, dz0, dx1, dz1) in doors):
                continue
            for y in range(int(f.fh[x, z]) + 1, min(int(f.ch[x, z]), int(f.fh[x, z]) + 1 + height)):
                f.put(x, y, z, block(mat))
            f.reserved[x, z] = True


def whiten(f, x0, z0, x1, z1, salt=0, amount=0.55):
    """ロストの侵食：白く欠けた壁（白い石と白い粉の塊）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (0 <= x < SIZE and 0 <= z < SIZE) or f.play[x, z]:
                continue
            h = (x * 92837111) ^ (z * 689287499) ^ salt
            h = ((h ^ (h >> 13)) * 0x5BD1E995) & 0xFFFF
            if h / 65535.0 > amount:
                continue
            for y in range(G - 2, G + 20):
                if f.get(x, y, z) is not None:
                    f.put(x, y, z, block("white_concrete") if (x + y + z) % 3 else block("white_concrete_powder"))


def vent(f, x, z, r):
    """ロストの発生地点（白い噴き出し口。まわりは白く欠ける）。乱れの箱を返す"""
    y = int(f.fh[x, z])
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            if math.hypot(dx, dz) <= r + 0.3 and f.play[x + dx, z + dz]:
                f.put(x + dx, int(f.fh[x + dx, z + dz]), z + dz, block("white_concrete_powder") if (dx + dz) % 2 else block("calcite"))
    f.put(x, y, z, block("amemaru:lacuna_vent"))
    f.reserved[x, z] = True
    f.vents.append([x - r, y, z - r, x + r, y + 7, z + r])


def console(f, cid, index, x, z, facing):
    """封印盤（右クリックで構える）"""
    f.put(x, G + 1, z, block("amemaru:seal_console", facing=facing, mode=0), lab_thing(index, cid))
    f.reserved[x, z] = True
    f.consoles[cid] = [x, G + 1, z]


# ================================================================ 区画

def entrance(f):
    x0, z0, x1, z1 = ENT
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["14階", "封印された実験区画", "", "警報は、まだ鳴っている"])
    # 搬入口の大きな扉の枠（黄と黒の縞）と、荷車の台
    hazard_frame(f, 392, 424, 739, G + 1, G + 11)
    for x in range(393, 424):
        for y in range(G + 1, G + 11):
            f.put(x, y, 739, None)
    for (bx, bz) in ((362, 760), (362, 784), (454, 760), (454, 784)):
        for dx in range(-2, 3):
            for dz in range(-1, 2):
                f.put(bx + dx, G + 1, bz + dz, block("iron_block") if dz == 0 else block("polished_andesite_slab", type="bottom",
                                                                                           waterlogged=False))
                f.reserved[bx + dx, bz + dz] = True
    i = chest(f, cx - 11, G + 1, cz - 2, "east")
    f.chest_loot[i] = CHEST_LOOT
    # 搬入口の掲示（石板：4つの封印のしかた）
    f.route["guide_tablet"] = (420, G + 1, 770)
    f.put(420, G + 1, 770, block("chiseled_stone_bricks"))
    sign(f, 420, G + 1, 772, 0, ["搬入口の掲示", "", "近づくと読める", ""])
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=6, step=10)
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=6)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 18, z1]})


def decon(f):
    """除染の間：白い壁と、天井から下がる散水の管。開いたままの第一の非常隔壁（搬入口の北）"""
    x0, z0, x1, z1 = DECON
    for x in range(x0 + 4, x1 - 3, 8):
        for z in range(z0 + 6, z1 - 5, 10):
            top = int(f.ch[x, z]) - 1
            f.put(x, top, z, block("iron_bars", north=False, south=False, east=False, west=False, waterlogged=False))
            f.put(x, top - 1, z, block("hopper", facing="down", enabled=True))
            f.reserved[x, z] = True
    # 除染の間の縞の床（入口と出口）
    for x in range(x0, x1 + 1):
        for z in (z0 + 1, z1 - 1):
            f.put(x, G, z, block("yellow_concrete") if x % 2 else block("black_concrete"))
    vent(f, 388, 704, 2)
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=5, step=9)
    light_grid(f, x0, z0, x1, z1, step=7, level=12, above=5)
    f.story_zones.append({"id": "decon", "box": [x0, G, z0, x1, G + 12, z1]})


def ducts(f):
    """点検路（大廊下の西と東の細い管の道）：天井の低い暗い道。銅の管と、ロストの発生地点"""
    for (x, zs) in ((366, range(578, 711, 8)), (450, range(578, 711, 8))):
        for z in zs:
            f.put(x - 1, G + 4, z, block("waxed_cut_copper"))
            f.put(x + 1, G + 4, z, block("waxed_cut_copper"))
    vent(f, 366, 650, 1)
    light_grid(f, 364, 574, 368, 714, step=9, level=7, above=3)
    light_grid(f, 448, 574, 452, 714, step=9, level=7, above=3)
    f.story_zones.append({"id": "ducts", "box": [362, G, 574, 454, G + 6, 716]})


def main_corridor(f):
    """中央の大廊下：半ば閉じた非常隔壁（3枚）・警報灯・青い回路の線"""
    x0, z0, x1, z1 = MAIN
    for z in (655, 625, 595):
        half_bulkhead(f, z)
    for z in range(z0, z1 + 1):
        if z % 6 == 0:
            f.put(x0, G, z, block("light_blue_glazed_terracotta", facing="north"))
            f.put(x1, G, z, block("light_blue_glazed_terracotta", facing="north"))
    vent(f, 403, 640, 2)
    alarm_lights(f, x0 - 1, z0, x1 + 1, z1, y_off=5, step=8)
    light_grid(f, x0, z0, x1, z1, step=7, level=11, above=5)
    f.story_zones.append({"id": "corridor", "box": [x0, G, z0, x1, G + 12, z1]})


def ring(f):
    """封印の環：四角い廊下（警報灯）と、四つの角の封印盤の部屋"""
    x0, z0, x1, z1 = RING
    alarm_lights(f, x0 - 12, z0 - 12, x1 + 12, z1 + 12, y_off=5, step=11)
    for k, (cid, name, where, (cx, cz)) in enumerate(CONSOLES):
        # 部屋の外がわの角に、封印盤（環の角の、外向き）
        ox = cx - 8 if cx == x0 else cx + 8
        oz = cz - 8 if cz == z0 else cz + 8
        facing = ("south" if cz == z0 else "north")
        console(f, cid, k, ox, oz, facing)
        # 封印盤の台（低い段）と、まわりの柱
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if (dx, dz) != (0, 0) and f.play[ox + dx, oz + dz]:
                    f.put(ox + dx, G, oz + dz, block("polished_blackstone_bricks") if max(abs(dx), abs(dz)) == 2 else block("smooth_quartz"))
        for (px, pz) in ((cx - 10, cz - 10), (cx + 10, cz - 10), (cx - 10, cz + 10), (cx + 10, cz + 10)):
            if f.play[px, pz] and not f.reserved[px, pz]:
                pillar(f, px, pz, G + 9, mat="iron_block", cap="light_blue_stained_glass")
        sx = ox + (3 if cx == x0 else -3)
        sign(f, sx, G + 1, oz, 4 if cx == x0 else 12, [where, "の封印盤", "", "右クリックで構える"])
        f.story_zones.append({"id": "seal_" + cid, "box": [cx - 11, G, cz - 11, cx + 11, G + 10, cz + 11]})
    # 環の東の辺のロストの発生地点
    vent(f, x1, 470, 2)
    light_grid(f, x0 - RING_W, z0 - RING_W, x1 + RING_W, z1 + RING_W, step=7, level=11, above=5)


def hub(f):
    """中央の制御広間：まん中の大きな制御台（光らない画面）・石板「封印の手順」・監視の窓"""
    x0, z0, x1, z1 = HUB
    cx, cz = 408, 480
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 4, cz + 5):
            edge = abs(x - cx) == 6 or abs(z - cz) == 4
            f.put(x, G + 1, z, block("polished_blackstone") if edge else block("black_stained_glass"))
            f.reserved[x, z] = True
    for x in range(cx - 5, cx + 6, 2):
        f.put(x, G + 2, cz - 3, block("light_blue_stained_glass_pane", north=False, south=False, east=True, west=True, waterlogged=False))
    for (bx, bz, facing) in ((cx - 8, cz, "east"), (cx + 8, cz, "west"), (cx, cz - 6, "south"), (cx, cz + 6, "north")):
        chair(f, bx, bz, facing, mat="birch")
    f.route["seals_tablet"] = (cx - 14, G + 1, cz + 10)
    f.put(cx - 14, G + 1, cz + 10, block("chiseled_stone_bricks"))
    sign(f, cx - 14, G + 1, cz + 12, 0, ["封印の手順", "", "近づくと読める", ""])
    # 監視の窓（北の壁。四つの棟の暗い画面）
    for x in range(x0 + 8, x1 - 7):
        for y in range(G + 4, G + 8):
            if f.get(x, y, z0 - 1) is not None:
                f.put(x, y, z0 - 1, block("black_stained_glass") if (x + y) % 6 else block("cyan_stained_glass"))
    for (px, pz) in ((x0 + 6, z0 + 6), (x1 - 6, z0 + 6), (x0 + 6, z1 - 6), (x1 - 6, z1 - 6)):
        pillar(f, px, pz, G + 12, mat="quartz_pillar", cap="sea_lantern")
    i = chest(f, x1 - 3, G + 1, z1 - 3, "west")
    f.chest_loot[i] = CHEST_LOOT
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=6, step=12)
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=6)
    f.story_zones.append({"id": "hub", "box": [x0, G, z0, x1, G + 16, z1]})


def power(f):
    """動力棟：回路の管と大きな変圧器・動力炉（防衛のできごと）・追跡のできごとの巣（充電台）"""
    x0, z0, x1, z1 = POWER
    # 変圧器（鉄の塊と、青い光の管）
    for (tx, tz) in ((100, 640), (160, 640), (220, 640), (100, 710), (220, 710)):
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                for y in range(G + 1, G + 7):
                    edge = abs(dx) == 3 or abs(dz) == 3
                    if edge:
                        f.put(tx + dx, y, tz + dz, block("iron_block") if y % 3 else block("polished_blackstone"))
                    elif y == G + 6:
                        f.put(tx + dx, y, tz + dz, block("light_blue_stained_glass"))
                f.reserved[tx + dx, tz + dz] = True
        f.put(tx, G + 7, tz, block("sea_lantern"))
    # 天井を走る管（銅）
    for x in range(x0 + 2, x1 - 1):
        for z in (620, 690):
            top = int(f.ch[x, z]) - 1
            f.put(x, top, z, block("waxed_cut_copper"))
    # 動力炉（まん中。防衛のできごとの台）
    ax, az = 160, 700
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if math.hypot(dx, dz) <= 4.3:
                f.put(ax + dx, G, az + dz, block("polished_blackstone_bricks") if math.hypot(dx, dz) > 2.5 else block("light_blue_glazed_terracotta",
                                                                                                                       facing="north"))
    f.put(ax, G + 1, az, block("lodestone"))
    f.put(ax, G + 2, az, block("end_rod", facing="up"))
    f.route["power_altar"] = (ax, G + 1, az)
    f.reserved[ax, az] = True
    # 追跡のできごとの巣（ドローンの充電台。北西のすみ）
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            f.put(74 + dx, G, 612 + dz, block("waxed_copper_block"))
    f.put(74, G + 1, 612, block("lightning_rod", facing="up", powered=False, waterlogged=False))
    f.reserved[74, 612] = True
    i = chest(f, x0 + 3, G + 1, z1 - 3, "east")
    f.chest_loot[i] = CHEST_LOOT
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=6, step=12)
    light_grid(f, x0, z0, x1, z1, step=8, level=10, above=6)
    f.story_zones.append({"id": "power", "box": [x0, G, z0, x1, G + 16, z1]})


def ward(f):
    """被験者棟：番号の札の寝台が並ぶ部屋・被験者の控室（休み処の青い魂のたき火・中継の灯）"""
    x0, z0, x1, z1 = WARD
    # 部屋の仕切り（北の列と南の列。廊下は z 664〜676）
    for x in range(x0 + 20, x1 - 10, 24):
        partition(f, x, z0, x, 662, doors=[(x, 640, x, 644)])
        partition(f, x, 678, x, z1, doors=[(x, 690, x, 694)])
    partition(f, x0 + 20, 662, x1 - 10, 662, doors=[(dx - 2, 662, dx + 2, 662) for dx in range(x0 + 32, x1 - 10, 24)])
    partition(f, x0 + 20, 678, x1 - 10, 678, doors=[(dx - 2, 678, dx + 2, 678) for dx in range(x0 + 32, x1 - 10, 24)])
    for x in range(x0 + 24, x1 - 14, 24):
        # 北の列の寝台は、頭が北の壁（足は南）。南の列は、頭が南の壁。番号の札は、頭の上の壁に
        for (head, foot, facing, wall_z, sign_facing) in ((z0, z0 + 1, "north", z0, "south"), (z1, z1 - 1, "south", z1, "north")):
            for k in range(0, 16, 4):
                bx = x + k
                f.put(bx, G + 1, foot, block("white_bed", facing=facing, part="foot", occupied=False))
                f.put(bx, G + 1, head, block("white_bed", facing=facing, part="head", occupied=False))
                f.reserved[bx, foot] = True
                f.reserved[bx, head] = True
                wall_sign(f, bx, G + 3, wall_z, sign_facing, ["被験者", "", "No." + str(bx - x0 + 101), ""])
    # 被験者の控室（休み処。棟の東のはし）
    rx, rz = 742, 670
    f.put(rx, G + 1, rz, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["ward_rest"] = (rx, G + 1, rz)
    for (bx, bz, facing) in ((738, 670, "east"), (746, 670, "west"), (742, 666, "south"), (742, 674, "north")):
        chair(f, bx, bz, facing, tag=facing in ("east", "north"))
    waypoint(f, "ward", "被験者の控室の灯", 742, G + 1, 690, 0)
    f.reserved[742, 690] = True
    vent(f, 600, 700, 2)
    i = chest(f, x1 - 3, G + 1, z0 + 3, "west")
    f.chest_loot[i] = CHEST_LOOT
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=5, step=12)
    light_grid(f, x0, z0, x1, z1, step=8, level=11, above=5)
    f.story_zones.append({"id": "ward", "box": [x0, G, z0, x1, G + 12, z1]})


def training(f):
    """同期訓練棟：同じ形の訓練室が3つ並ぶ（同期体）・石板「同期訓練の記録」・名のある魔物「同期体の二重唱デュエット」"""
    x0, z0, x1, z1 = TRAIN
    # 3つの訓練室（仕切り）。どの部屋にも、同じ並びの椅子と、まん中の白い円
    for k, rx in enumerate((x0, x0 + 70, x0 + 140)):
        if k > 0:
            partition(f, rx, z0, rx, z1 - 30, height=7, doors=[(rx, 300, rx, 306)])
        cx, cz = rx + 35, 290
        for dx in range(-6, 7):
            for dz in range(-6, 7):
                d = math.hypot(dx, dz)
                if 5.2 <= d <= 6.2:
                    f.put(cx + dx, G, cz + dz, block("light_blue_glazed_terracotta", facing="north"))
        for (bx, bz, facing) in ((cx - 10, cz, "east"), (cx + 10, cz, "west"), (cx, cz - 10, "south")):
            chair(f, bx, bz, facing, mat="birch", tag=True)
    f.route["training_tablet"] = (x1 - 8, G + 1, z1 - 8)
    f.put(x1 - 8, G + 1, z1 - 8, block("chiseled_stone_bricks"))
    sign(f, x1 - 8, G + 1, z1 - 10, 8, ["同期訓練の記録", "", "近づくと読める", ""])
    # 名のある魔物：同期体の二重唱（西の訓練室の奥）
    dx, dz = 90, 258
    for x in range(dx - 6, dx + 7):
        for z in range(dz - 5, dz + 6):
            if math.hypot(x - dx, (z - dz) * 1.2) <= 6.2:
                f.put(x, G, z, block("light_blue_terracotta") if (x + z) % 2 else block("white_concrete"))
                f.reserved[x, z] = True
    f.guardians.append({"id": "duet", "enemy": "amemaru:unison", "variant": "amemaru:synced_duet",
                        "pos": [dx + 0.5, G + 1, dz + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, x0 + 3, G + 1, z0 + 3, "east", "duet")
    f.chest_loot[i] = CHEST_LOOT
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=6, step=12)
    light_grid(f, x0, z0, x1, z1, step=8, level=11, above=6)
    f.story_zones.append({"id": "training", "box": [x0, G, z0, x1, G + 14, z1]})


def observe(f):
    """観測準備棟：レンズの台と星図・石板「観測準備室の日誌」・「異界観測所」への封鎖された通路（ガラスと鉄格子。見えるだけ）"""
    x0, z0, x1, z1 = OBSERVE
    for (lx, lz) in ((590, 280), (650, 280), (710, 280), (620, 340), (690, 340)):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                f.put(lx + dx, G, lz + dz, block("polished_blackstone_bricks"))
                f.reserved[lx + dx, lz + dz] = True
        for y in range(G + 1, G + 4):
            f.put(lx, y, lz, block("waxed_copper_block") if y < G + 3 else block("tinted_glass"))
        f.put(lx, G + 4, lz, block("light_blue_stained_glass"))
    # 星図（北の壁。暗い石に、星のような光）
    for x in range(x0 + 4, x1 - 3):
        for y in range(G + 3, G + 10):
            if f.get(x, y, z0 - 1) is not None:
                h = (x * 31 + y * 17) % 23
                f.put(x, y, z0 - 1, block("sea_lantern") if h == 0 else block("black_concrete") if h % 3 else block("blue_concrete"))
    f.route["observe_tablet"] = (x0 + 8, G + 1, z1 - 8)
    f.put(x0 + 8, G + 1, z1 - 8, block("chiseled_stone_bricks"))
    sign(f, x0 + 8, G + 1, z1 - 10, 8, ["観測準備室の日誌", "", "近づくと読める", ""])
    # 「異界観測所」への通路：北のはしのガラスと鉄格子（見えるだけ。歩けない）
    gz = 211
    for x in range(737, 748):
        for y in range(G + 1, G + 8):
            f.put(x, y, gz, block("light_blue_stained_glass"))
            f.put(x, y, gz + 1, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
    for x in range(737, 748):
        f.put(x, G + 8, gz + 1, block("yellow_concrete") if x % 2 else block("black_concrete"))
    wall_sign(f, 742, G + 5, gz + 2, "south", ["異界観測所", "", "この先、封鎖", ""])
    sign(f, 739, G + 1, 222, 8, ["異界観測所へ", "", "通路は封鎖されている", ""])
    f.story_zones.append({"id": "observatory", "box": [734, G, 213, 750, G + 10, 239]})
    i = chest(f, x1 - 3, G + 1, z1 - 3, "west")
    f.chest_loot[i] = CHEST_LOOT
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=6, step=10)
    light_grid(f, x0, z0, x1, z1, step=8, level=10, above=6)
    f.story_zones.append({"id": "observe", "box": [x0, G, z0, x1, G + 14, z1]})


def void_room(f):
    """「異界観測所」の手前の暗がり（ガラスの向こう。歩けない）：暗い床と、遠くに浮かぶ光の球（星のような）"""
    x0, z0, x1, z1 = VOID
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            for y in range(G - 2, G + 22):
                inside = x0 <= x <= x1 and z0 <= z <= z1 and G + 1 <= y <= G + 20
                if inside:
                    f.put(x, y, z, None)
                elif f.get(x, y, z) is None and not f.play[x, z]:
                    f.put(x, y, z, block("black_concrete"))
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.put(x, G, z, block("black_concrete") if (x + z) % 7 else block("blue_stained_glass"))
    for k in range(40):
        h = (k * 2654435761) & 0xFFFFFF
        x = x0 + 2 + h % (x1 - x0 - 3)
        z = z0 + 2 + (h >> 8) % (z1 - z0 - 3)
        y = G + 6 + (h >> 16) % 13
        f.put(x, y, z, block("sea_lantern") if k % 3 else block("glowstone"))


def cells(f):
    """隔離区画：独房の並び（鉄格子）・隔離兵器・石板「隔離棟の注意書き」（隠し部屋）・隠し部屋（西の壁の割れ目の奥）"""
    x0, z0, x1, z1 = CELLS
    for (kx, kz) in [(x, z) for x in range(60, 250, 26) for z in (80, 180)]:
        for dx in range(-8, 9):
            for dz in range(-8, 9):
                if abs(dx) == 8 or abs(dz) == 8:
                    if (dz == 8 and kz == 80 or dz == -8 and kz == 180) and abs(dx) <= 1:
                        continue
                    for y in range(G + 1, G + 4):
                        f.put(kx + dx, y, kz + dz, block("iron_bars", north=False, south=False, east=False, west=False, waterlogged=False))
                    f.reserved[kx + dx, kz + dz] = True
        f.put(kx, G + 1, kz, block("white_bed", facing="north", part="foot", occupied=False))
        f.put(kx, G + 1, kz - 1, block("white_bed", facing="north", part="head", occupied=False))
        f.reserved[kx, kz] = True
        f.reserved[kx, kz - 1] = True
    vent(f, 150, 130, 3)
    whiten(f, x0 - 8, z0 - 8, x0 + 30, z1 + 8, salt=14, amount=0.6)
    # 隠し部屋（西の壁の割れ目の奥。白い粉の床）
    b11.carve_rect_late(f, (22, 122, 34, 138), floor=G, ceil=6, style=S_POOL)
    for z in range(129, 132):
        for y in range(G + 1, G + 3):
            for x in range(35, 40):
                f.put(x, y, z, None)
    f.put(37, G + 3, 130, block("cobweb"))
    f.route["cells_tablet"] = (26, G + 1, 126)
    f.put(26, G + 1, 126, block("chiseled_stone_bricks"))
    sign(f, 28, G + 1, 126, 4, ["隔離棟の注意書き", "", "近づくと読める", ""])
    i = chest(f, 26, G + 1, 134, "east")
    f.chest_loot[i] = DEEP_LOOT
    i = chest(f, x1 - 3, G + 1, z0 + 3, "west")
    f.chest_loot[i] = CHEST_LOOT
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=5, step=11)
    light_grid(f, x0, z0, x1, z1, step=9, level=9, above=5)
    f.story_zones.append({"id": "cells", "box": [x0, G, z0, x1, G + 12, z1]})


def pool(f):
    """欠落の溜まり：ロストの発生地点（白い噴き出し口が並ぶ）・強敵の道の奥に名のある魔物「欠落の母塊」・撤退か前進かの宝箱"""
    x0, z0, x1, z1 = POOL
    whiten(f, x0 - 8, z0 - 8, x1 + 8, z1 + 8, salt=41, amount=0.8)
    for (vx, vz) in ((590, 160), (640, 110), (670, 170)):
        vent(f, vx, vz, 4)
    # 強敵の道（細い通路。両わきが白く欠けている）
    for z in range(205, 236):
        for x in (616, 624):
            for y in range(G + 1, G + 4):
                if f.get(x, y, z) is not None:
                    f.put(x, y, z, block("white_concrete_powder"))
    # 名のある魔物：欠落の母塊（溜まりの北のはし）
    mx, mz = 628, 84
    for x in range(mx - 7, mx + 8):
        for z in range(mz - 6, mz + 7):
            if math.hypot(x - mx, (z - mz) * 1.2) <= 6.6:
                f.put(x, G, z, block("white_concrete_powder") if (x + z) % 3 == 0 else block("calcite"))
                f.reserved[x, z] = True
    f.guardians.append({"id": "mother", "enemy": "amemaru:lacuna_mass", "variant": "amemaru:lacuna_mother",
                        "pos": [mx + 0.5, G + 1, mz + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, x1 - 4, G + 1, z0 + 4, "west", "mother")
    f.chest_loot[i] = CHEST_LOOT
    # 撤退か前進か：溜まりの北西のはしの宝箱（中継の灯から遠い）
    i = chest(f, x0 + 4, G + 1, z0 + 4, "east")
    f.chest_loot[i] = DEEP_LOOT
    light_grid(f, x0, z0, x1, z1, step=10, level=8, above=6)
    f.story_zones.append({"id": "pool", "box": [x0, G, z0, x1, G + 20, z1]})


def front(f):
    """第一隔壁の前：第一隔壁（4つの封印で開く。上に四つの錠）・休み処（中継の灯・青い魂のたき火）・選ぶ宝箱・石板"""
    x0, z0, x1, z1 = FRONT
    gate = {"box": [394, G + 1, GATE_Z, 422, G + 10, GATE_Z], "block": "minecraft:iron_block"}
    for x in range(394, 423):
        for y in range(G + 1, G + 11):
            f.put(x, y, GATE_Z, block("iron_block"))
    f.gate = gate
    # 隔壁のふち（黄と黒の縞）と、上の四つの錠
    for x in range(392, 425):
        for y in range(G + 11, G + 15):
            f.put(x, y, GATE_Z, block("yellow_concrete") if (x + y) % 2 else block("black_concrete"))
    for x in (392, 393, 423, 424):
        for y in range(G + 1, G + 11):
            f.put(x, y, GATE_Z, block("yellow_concrete") if (x + y) % 2 else block("black_concrete"))
    f.locks = []
    for k, (cid, name, where, _) in enumerate(CONSOLES):
        lx = 398 + k * 7
        f.put(lx, G + 12, GATE_Z, block("polished_blackstone"))
        f.locks.append([lx, G + 12, GATE_Z])
        wall_sign(f, lx, G + 11, GATE_Z + 1, "south", ["", where, "", ""])
    waypoint(f, "front", "第一隔壁の前の灯", 360, G + 1, 370, 0)
    f.put(372, G + 1, 370, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["front_rest"] = (372, G + 1, 370)
    f.reserved[360, 370] = True
    for (bx, bz, facing) in ((368, 370, "east"), (376, 370, "west"), (372, 366, "south")):
        chair(f, bx, bz, facing)
    f.route["front_tablet"] = (446, G + 1, 370)
    f.put(446, G + 1, 370, block("chiseled_stone_bricks"))
    sign(f, 446, G + 1, 372, 0, ["第一隔壁の銘", "", "近づくと読める", ""])
    i = chest(f, 470, G + 1, 376, "west")
    f.chest_loot[i] = "amemaru:chests/floor14_choice_medicine"
    f.chest_choice[i] = "front"
    i = chest(f, 470, G + 1, 370, "west")
    f.chest_loot[i] = "amemaru:chests/floor14_choice_tools"
    f.chest_choice[i] = "front"
    for (px, pz) in ((346, 306), (470, 306), (346, 378), (470, 378)):
        pillar(f, px, pz, G + 13, mat="iron_block", cap="sea_lantern")
    alarm_lights(f, x0 - 1, z0 - 1, x1 + 1, z1 + 1, y_off=7, step=9)
    light_grid(f, *FRONT, step=9, level=12, above=7)
    f.story_zones.append({"id": "front", "box": [x0, G, z0, x1, G + 16, z1]})


def control(f):
    """制御室：古代記録「同期実験・最終日の記録」の端末・並んだ制御台と椅子・北の窓（実験場への階段を見下ろす）"""
    x0, z0, x1, z1 = CONTROL
    for z in (240, 256, 272):
        desk(f, x0 + 8, z, x1 - 8, z)
        for x in range(x0 + 10, x1 - 8, 5):
            chair(f, x, z + 2, "north", mat="birch", tag=(x + z) % 3 == 0)
    # 記録の端末（北の窓の前のまん中）
    rx, rz = 408, 224
    f.put(rx, G + 1, rz, block("amemaru:record_console", facing="south"), lab_thing(0, "last_day"))
    f.reserved[rx, rz] = True
    f.relics.append({"id": "last_day", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:ch3/severance_truth",
                     "event": "amemaru:floor14/last_day", "record": "amemaru:f14_last_day"})
    for x in range(x0 + 4, x1 - 3):
        if 398 <= x <= 418:
            continue
        for y in range(G + 3, G + 9):
            if f.get(x, y, z0 - 1) is not None:
                f.put(x, y, z0 - 1, block("tinted_glass") if (x + y) % 5 else block("light_blue_stained_glass"))
    i = chest(f, x1 - 3, G + 1, z1 - 3, "west")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=8, level=11, above=6)
    f.story_zones.append({"id": "control", "box": [x0, G, z0, x1, G + 12, z1]})


def ramp(f):
    x0, z0, x1, z1 = RAMP
    light_grid(f, x0, z0, x1, z1, step=6, level=11, above=4)
    f.put(400, G + 1, 210, block("chiseled_stone_bricks"))
    f.route["boss_tablet"] = (400, G + 1, 210)
    sign(f, 400, G + 1, 208, 0, ["同期実験場の注意書き", "", "近づくと読める", ""])
    zs = 146
    for x in range(x0, x1 + 1):
        for y in range(AF + 1, AF + 9):
            f.put(x, y, zs, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, zs))
    sign(f, x0 + 2, AF + 1, zs + 3, 8, ["同期実験場", "", "わたしたちは", "ひとつ"])


def arena(f):
    """同期実験場：まん中の同期装置・無数の椅子の輪（外がわの段）・4つの封印盤（東西南北）・北の出口の段"""
    cx, cz = ARENA
    top = AF + 2
    # まん中の同期装置（光の輪）
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            d = math.hypot(x - cx, z - cz)
            if d <= 4.2:
                f.put(x, AF, z, block("sea_lantern") if 2.6 <= d <= 3.4 else block("light_blue_glazed_terracotta", facing="north"))
                f.reserved[x, z] = True
    # 無数の椅子の輪（半径 40〜52。外ほど高い段。8つの通路と、北の出口と南の入口はあける）
    for x in range(cx - 54, cx + 55):
        for z in range(cz - 54, cz + 55):
            d = math.hypot(x - cx, z - cz)
            if d < 40.0 or d > 52.5 or not f.play[x, z] or f.reserved[x, z]:
                continue
            a = (math.degrees(math.atan2(z - cz, x - cx)) + 360.0) % 360.0
            if any(abs(((a - g + 180.0) % 360.0) - 180.0) < 3.2 for g in range(0, 360, 45)):
                continue
            if z < 46 and 380 < x < 436 or z > 130 and 396 < x < 420:
                continue
            tier = int((d - 40.0) // 2.5)
            for y in range(AF + 1, AF + 1 + tier):
                f.put(x, y, z, block("smooth_quartz") if (x + z) % 2 else block("white_concrete"))
            f.fh[x, z] = AF + tier
            if (d - 40.0) % 2.5 < 1.0:
                # 椅子（座った人が、まん中の同期装置を向く。階段の背は、その反対）
                dx, dz = cx - x, cz - z
                look = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
                f.put(x, AF + 1 + tier, z, stairs("birch", {"north": "south", "south": "north", "east": "west", "west": "east"}[look]))
            f.reserved[x, z] = True
    # 4つの封印盤（全員同期の儀。東西南北・半径36）
    rite = []
    for k, (dx, dz, facing) in enumerate(((0, -36, "south"), (36, 0, "west"), (0, 36, "north"), (-36, 0, "east"))):
        x, z = cx + dx, cz + dz
        for ex in range(-2, 3):
            for ez in range(-2, 3):
                f.put(x + ex, AF, z + ez, block("polished_blackstone_bricks") if max(abs(ex), abs(ez)) == 2 else block("smooth_quartz"))
                f.reserved[x + ex, z + ez] = True
        f.put(x, AF + 1, z, block("amemaru:seal_console", facing=facing, mode=0), lab_thing(k, "rite"))
        rite.append([x, AF + 1, z])
    # 出口の円と次の階への円の台（北の壁の前の高い段）
    for x in range(392, 426):
        for z in range(34, 42):
            if f.play[x, z]:
                for yy in range(AF + 1, top + 1):
                    f.put(x, yy, z, block("polished_blackstone_bricks") if yy == top else block("smooth_quartz"))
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
    for k in range(12):
        a = k * math.pi / 6
        lx = int(round(cx + math.cos(a) * 30))
        lz = int(round(cz + math.sin(a) * 30))
        if not f.play[lx, lz] or f.reserved[lx, lz]:
            continue
        for yy in range(AF + 1, AF + 8):
            f.put(lx, yy, lz, block("quartz_pillar", axis="y"))
        f.put(lx, AF + 8, lz, block("sea_lantern"))
        f.reserved[lx, lz] = True
    light_grid(f, cx - ARENA_R, cz - ARENA_R, cx + ARENA_R, cz + ARENA_R, step=8, level=13, above=8)
    f.boss_marks = {"center": [[cx, AF + 1, cz]], "consoles": rite}
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, AF, cz - ARENA_R, cx + ARENA_R, AF + 30, cz + ARENA_R]})


# ================================================================ 敵の出る所

# (id, 敵, x, y, z, 半径, 最大, 湧きなおし秒, (組の最小, 最大), 近づく距離)
SPAWNS = [
    # 搬入口・除染の間・大廊下
    ("ent_mass", "lacuna_mass", 380, G + 1, 752, 8, 1, 120, (1, 1), 26),
    ("decon_isolator", "isolator", 408, G + 1, 700, 10, 1, 110, (1, 1), 28),
    ("main_drones", "alarm_drone", 408, G + 4, 640, 10, 2, 90, (1, 2), 30),
    ("main_unison", "unison", 408, G + 1, 610, 6, 3, 120, (3, 3), 30),
    ("duct_mass_w", "lacuna_mass", 366, G + 1, 620, 2, 1, 120, (1, 1), 24),
    ("duct_mass_e", "lacuna_mass", 450, G + 1, 660, 2, 1, 120, (1, 1), 24),
    # 封印の環（四つの辺）
    ("ring_s_isolator", "isolator", 360, G + 1, 570, 6, 1, 110, (1, 1), 28),
    ("ring_s_unison", "unison", 460, G + 1, 570, 5, 3, 120, (3, 3), 28),
    ("ring_w_unison", "unison", 300, G + 1, 480, 5, 3, 120, (3, 3), 28),
    ("ring_e_mass", "lacuna_mass", 516, G + 1, 500, 5, 2, 100, (1, 2), 28),
    ("ring_n_drones", "alarm_drone", 408, G + 4, 390, 8, 2, 100, (1, 1), 28),
    # 中央の制御広間
    ("hub_isolators", "isolator", 380, G + 1, 460, 12, 2, 100, (1, 2), 32),
    ("hub_unison", "unison", 440, G + 1, 500, 8, 3, 120, (3, 3), 30),
    # 動力棟
    ("power_isolators", "isolator", 130, G + 1, 670, 20, 3, 90, (1, 2), 34),
    ("power_mass", "lacuna_mass", 240, G + 1, 680, 16, 2, 100, (1, 2), 30),
    ("power_unison", "unison", 160, G + 1, 620, 8, 3, 120, (3, 3), 30),
    # 被験者棟（休み処のまわりは少ない）
    ("ward_unison_w", "unison", 570, G + 1, 670, 8, 3, 120, (3, 3), 30),
    ("ward_unison_e", "unison", 660, G + 1, 670, 8, 3, 120, (3, 3), 30),
    ("ward_mass", "lacuna_mass", 620, G + 1, 700, 10, 2, 100, (1, 1), 28),
    # 同期訓練棟（同期体が多い）
    ("train_unison_w", "unison", 95, G + 1, 330, 10, 3, 110, (3, 3), 32),
    ("train_unison_m", "unison", 165, G + 1, 300, 10, 6, 110, (3, 3), 32),
    ("train_unison_e", "unison", 235, G + 1, 300, 10, 3, 110, (3, 3), 32),
    ("train_drones", "alarm_drone", 165, G + 4, 350, 10, 1, 120, (1, 1), 30),
    # 観測準備棟（警報の区画。ドローンが多い）
    ("obs_drones_w", "alarm_drone", 600, G + 4, 310, 14, 3, 90, (1, 2), 34),
    ("obs_drones_e", "alarm_drone", 700, G + 4, 310, 14, 3, 90, (1, 2), 34),
    ("obs_isolators", "isolator", 650, G + 1, 360, 12, 2, 100, (1, 1), 30),
    # 隔離区画（深い所。強い組）
    ("cells_isolators", "isolator", 150, G + 1, 130, 22, 3, 90, (1, 2), 36),
    ("cells_mass", "lacuna_mass", 90, G + 1, 130, 16, 3, 90, (1, 2), 32),
    ("cells_unison", "unison", 220, G + 1, 130, 8, 3, 120, (3, 3), 30),
    # 欠落の溜まり（深い所。塊が多い）
    ("pool_mass_s", "lacuna_mass", 620, G + 1, 170, 20, 4, 80, (2, 2), 36),
    ("pool_mass_n", "lacuna_mass", 600, G + 1, 110, 18, 3, 80, (1, 2), 34),
    ("pool_drones", "alarm_drone", 650, G + 5, 140, 16, 2, 100, (1, 1), 32),
    ("pool_path", "lacuna_mass", 620, G + 1, 220, 2, 2, 100, (1, 1), 26),
    # 第一隔壁の前（休み処のまわりは少ない）
    ("front_drone", "alarm_drone", 440, G + 4, 330, 8, 1, 120, (1, 1), 28),
]

DAILY = {
    "train_unison_m": [{}, {"center": (95, 300)}, {"center": (235, 340), "group": [3, 3]}],
    "obs_drones_w": [{}, {"center": (620, 350)}, {"center": (580, 270), "group": [2, 2]}],
    "power_isolators": [{}, {"center": (220, 620)}, {"center": (90, 700), "group": [2, 2]}],
    "cells_mass": [{}, {"center": (200, 170)}, {"center": (70, 90), "group": [2, 2]}],
    "pool_mass_s": [{}, {"center": (660, 150)}, {"center": (580, 120), "group": [2, 2]}],
    "hub_isolators": [{}, {"center": (436, 450)}, {"center": (380, 510), "group": [2, 2]}],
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
                    e["center"] = [dx, int(f.fh[dx, dz]) + 1 + (yy - int(f.fh[x, z]) - 1), dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板・追跡・防衛・警報・群れが散る）

GUIDE_TEXT = ("実験区画の搬入口の掲示。「実験の日より、区画は封鎖中。第一隔壁は、四つの棟の封印盤で閉じている」……古い掲示の下に、"
              "新しい走り書き。「封印の環の四つの角に、封印盤がある。四つをほぼ同時に構えれば、第一隔壁が開く。手分けしろ」"
              "\n警報灯が赤いままだ。白く欠けた所に長くいると、仲間の並びが乱れる。名前を読んで、確かめろ")
SEALS_TEXT = ("封印の手順。封印盤に手をかざす（右クリック）と、盤が構えになる。構えは少しの間だけ続く（人が少ないほど長い）。"
              "\n四つの封印盤が同時に構えになると、封印が解ける。構えのまま時間が切れると警報が鳴り、しばらく構えられない。警備が駆けつける。"
              "\n右上の欄に、四つの盤の残りの秒が出る。ほかの角の仲間と、合わせろ")
TRAINING_TEXT = ("同期訓練の記録。「被験者は三人一組。同じ時に、同じ動き。ひとりが傷つけば、三人が傷つく」。"
                 "\n頁のすみに、別の字で。「二人の同期体は、同じだけ傷つけないと、歌いだす。歌は傷を癒やす。少ない方を、先に」")
OBSERVE_TEXT = ("観測準備室の日誌。「観測環の調整、本日も延期」「異界観測所への通路は、実験の日から封鎖」。"
                "\n最後の頁に、震えた字で一行だけ。「回路が、まだ鳴っている」")
CELLS_TEXT = ("隔離棟の注意書き。「隔離兵器は、ふたりのあいだに壁を立てる。離れた者を、先に狙う。壁を回りこめ。兵器を倒せば、壁は消える」"
              "\n「欠落の塊に触れるな。触れた者は、仲間の並びが乱れる。乱れたら、仲間のそばでしゃがめ（結び直し）」")
FRONT_TEXT = ("第一隔壁の銘。「この先、同期実験場。全域同期の実験は、ここで行われる」。"
              "\n隔壁の上の四つの錠は、四つの封印盤に応える。構えれば橙に、解ければ緑に光る")
BOSS_TEXT = ("同期実験場の注意書き。実験の参加者の残響が、ひとつに融けあっている。"
             "\n白い糸で結ばれた二人は、痛みを分けあう。十分に離れるか、回復役にほどいてもらえ。"
             "\n体が分かれたら、手分けして、同じだけ削れ。削られない体は歌い、傷を癒やす。"
             "\n実験場の四つの封印盤が光ったら、四つを同時に構えよ。儀が破れれば、残響は止まる")


def route_json(f):
    wx, wy, wz = f.route["ward_rest"]
    fx, fy, fz = f.route["front_rest"]
    return {
        "rest_spots": [{"id": "ward", "name": "被験者の控室", "pos": [wx, wy, wz], "radius": 8.0},
                       {"id": "front", "name": "第一隔壁の前", "pos": [fx, fy, fz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["guide_tablet"]), "title": "搬入口の掲示", "text": GUIDE_TEXT},
            {"pos": list(f.route["seals_tablet"]), "title": "封印の手順", "text": SEALS_TEXT},
            {"pos": list(f.route["training_tablet"]), "title": "同期訓練の記録", "text": TRAINING_TEXT},
            {"pos": list(f.route["observe_tablet"]), "title": "観測準備室の日誌", "text": OBSERVE_TEXT},
            {"pos": list(f.route["cells_tablet"]), "title": "隔離棟の注意書き", "text": CELLS_TEXT},
            {"pos": list(f.route["front_tablet"]), "title": "第一隔壁の銘", "text": FRONT_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "同期実験場の注意書き", "text": BOSS_TEXT},
        ],
        "chases": [{
            "id": "lens_drone", "name": "レンズを抱えた警報ドローン", "enemy": "amemaru:alarm_drone",
            "variant": "amemaru:alarm_drone_carrier", "spots": [[200, G + 1, 620], [120, G + 1, 690], [250, G + 1, 720]],
            "den": [74, G + 2, 612], "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 260,
            "items": [{"item": "amemaru:alarm_lens", "count": 3}, {"item": "amemaru:bulkhead_plate", "count": 1}],
            "escaped": "%sは、充電台の中へ逃げこんだ……",
            "caught": "%sを落とした！ 抱えていたレンズは、まだ割れていない",
        }],
        "defenses": [{
            "id": "power_guard", "name": "動力炉の守り", "altar": list(f.route["power_altar"]), "radius": 26, "reach": 7, "seconds": 60,
            "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:lacuna_mass", "count": 2},
                      {"at": 10, "enemy": "amemaru:isolator", "count": 1},
                      {"at": 20, "enemy": "amemaru:lacuna_mass", "count": 3},
                      {"at": 30, "enemy": "amemaru:unison", "count": 3},
                      {"at": 40, "enemy": "amemaru:lacuna_mass", "count": 2}],
            "spawns": [[80, G + 1, 620], [280, G + 1, 620], [80, G + 1, 730], [280, G + 1, 730]],
            "exp": 340,
            "items": [{"item": "amemaru:sync_thread", "count": 2}, {"item": "amemaru:lacuna_dust", "count": 2}],
            "start": "動力炉を守れ！ %s秒、欠落の塊に炉の光を食べさせるな",
            "done": "%sを守りきった！ 動力炉の青い光が、静かに戻った",
            "failed": "%sの光が、白く欠けてしまった……",
        }],
        "alarms": [
            {"id": "observe_alarm", "name": "観測準備棟の警報", "box": [OBSERVE[0], G, OBSERVE[1], OBSERVE[2], G + 14, OBSERVE[3]],
             "enemy": "amemaru:isolator", "count": 1, "points": 2, "cooldown_seconds": 60, "by": ["amemaru:alarm_drone"],
             "spawns": [[560, G + 1, 250], [740, G + 1, 250], [560, G + 1, 370], [740, G + 1, 370]],
             "text": "警報ドローンの赤い灯が回る！ 隔離兵器が駆けつけてくる"},
            {"id": "corridor_alarm", "name": "大廊下の警報", "box": [MAIN[0], G, MAIN[1], MAIN[2], G + 12, MAIN[3]],
             "enemy": "amemaru:unison", "count": 3, "points": 1, "cooldown_seconds": 90, "by": ["amemaru:alarm_drone"],
             "spawns": [[408, G + 1, 676], [408, G + 1, 578]],
             "text": "警報ドローンの赤い灯が回る！ 同期体の隊が駆けつけてくる"},
        ],
        "scatter": {"guardian": "mother", "enemy": "amemaru:lacuna_mass", "seconds": 600,
                    "message": "欠落の母塊が崩れると、白い塊たちは、溜まりの奥へ散っていった……"},
    }


# ================================================================ 階の定義

def bulkhead_json(f):
    consoles = []
    for cid, name, where, _ in CONSOLES:
        consoles.append({"id": cid, "name": name, "where": where, "pos": f.consoles[cid]})
    return {"name": "第一隔壁", "consoles": consoles, "hold": [150, 50, 35, 15], "lock_seconds": 10,
            "alarm": {"enemy": "amemaru:isolator", "variant": "amemaru:isolator_cast", "count": 1}, "gate": f.gate, "locks": f.locks,
            "vents": f.vents, "vent_seconds": 12, "vent_ticks": 160}


def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    top = f.arena_top
    return {
        "_comment": "塔の14階「封印された実験区画」（tools/mapgen/build_floor14.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 3,
        "name": "封印された実験区画",
        "chapter_title": "第3章　灼熱の深層",
        "recommended_level": [56, 63],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor14/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:chorus",
            "name": "同期実験場",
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
        "pillars_done": "四つの錠が緑に光り、第一隔壁が、重い音を立てて開いた……",
        "spawns": spawn_zones(f),
        "guardians": f.guardians,
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 実験棟の白い霧（少し赤い。警報灯）
        "environment": {"fog": [26, 160], "fog_color": "#2A2226"},
        "abyss_y": AF - 6,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "bulkhead+guardians",
        "bulkhead": bulkhead_json(f),
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.consoles = {}
    f.vents = []
    f.gate = None
    f.locks = []
    layout(f)
    b11.rock_fill(f)
    carve(f)
    lab_ceiling(f)
    edge_walls(f)
    arena(f)
    ramp(f)
    control(f)
    front(f)
    void_room(f)
    pool(f)
    cells(f)
    observe(f)
    training(f)
    ward(f)
    power(f)
    hub(f)
    ring(f)
    main_corridor(f)
    ducts(f)
    decon(f)
    entrance(f)
    finalize(f)
    # 12月5日：歩ける所の直し（落ちると出られない穴・意図しない奈落の縁・階の外へ出られる所。fixes/floor14.json）
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, 14)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor14") if out else os.path.join(RES, "structures", "map", "floor14")
    json_path = os.path.join(out, "floor14.json") if out else os.path.join(RES, "amemaru", "floors", "floor14.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "封印盤:", sorted(f.consoles),
          "発生地点:", len(f.vents), "見えない灯:", f.lights)
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor14_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (30, 32, 40)
    colors = {S_LAB: (220, 224, 228), S_HALL: (150, 150, 156), S_POWER: (80, 84, 96), S_WARD: (200, 186, 150), S_TRAIN: (150, 200, 220),
              S_OBS: (70, 70, 110), S_CELL: (120, 120, 120), S_POOL: (250, 250, 250), S_FRONT: (70, 70, 90), S_ARENA: (190, 210, 230)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"isolator": (255, 90, 70), "unison": (120, 200, 255), "alarm_drone": (255, 230, 0), "lacuna_mass": (255, 255, 255)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    for c in data["bulkhead"]["consoles"]:
        x, _, z = c["pos"]
        dr.rectangle(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 150, 40), width=3)
    for v in data["bulkhead"]["vents"]:
        dr.rectangle((v[0] * scale, v[2] * scale, v[3] * scale, v[5] * scale), outline=(200, 200, 255), width=2)
    for c in data["chests"]:
        x, _, z = c["pos"]
        dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(255, 140, 0), width=2)
    for g in data["guardians"]:
        x, _, z = g["pos"]
        dr.rectangle(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 0, 0), width=3)
    for w in data["waypoints"]:
        x, _, z = w["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(120, 230, 255), width=3)
    for r in data["relics"]:
        x, _, z = r["pos"]
        dr.ellipse(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 255, 255), width=3)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 255, 255), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
