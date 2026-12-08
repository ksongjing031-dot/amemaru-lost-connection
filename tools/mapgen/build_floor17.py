"""塔の17階「記憶の庭園」の地形と道中とボスの円庭を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor17.json）を
書き出す（12月6日夜のご指示「続きから再開して次の層をつくってください」。Phase 8 その16。第4章「忘却された神域」）。

Phase 0-A 9章の17階（確定）：記憶が花として咲く庭園。花に触れると、その記憶が短く再生される。古代の人々の記憶に混じって、この20日間の
プレイヤー自身の記憶の花も咲いている（サーバーの記録から作る。W7：出すのはMinecraftのプレイヤー名と、その人が実際にしたことの記録だけ。
性格や台詞は付けない）。雑魚は庭師人形・記憶喰いの蝶・棘の残響・白い花（触れると「忘却」状態）。ボスは庭守りの人形ハナモリ（記憶の花を
「剪定」して消そうとする。守るべき花を守りながら戦う）。ギミックは記憶の花を咲かせる（この階で蘇生・回復・連携技など、違うプレイヤー
同士の助け合いが起きるたびに花が咲き、道が開く）。古代記録「NULLの観察記録」。物語は17日目（NULLの過去が明らかになる。ノアの記憶の花
だけがない「わたしの花は、ないね」）。ロストの侵食：白い花が記憶を消していく。

使い方:
  python3 tools/mapgen/build_floor17.py                        # Modの structures/map/floor17/ と floors/floor17.json を書き直す
  python3 tools/mapgen/build_floor17.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月6日【補完】。docs/phase8_garden.md）：
  - 864×864、高さ128。雲の上に浮かぶ庭（16階の天空の回廊の上）。庭の床は y40（立つのは 41）。雲海の面は y28（クライアントが描く）。
    y22（奈落 abyss_y）より下へ落ちると、中継の灯か入口へ戻される。庭のふちは生け垣と石の欄干
  - 区画（15）：花門の降り口（南。休み処）→ はじめの小径（はじめのつぼみの門）→ 噴水の広場（まん中の南。中継の灯・防衛）→
    古い人々の花畑（西。古代の人々の記憶の花）・蝶の温室（東。追跡）→ 花畑のつぼみの門の先に庭師の道具小屋（庭師のメモ・庭師頭）・
    温室のつぼみの門の先に温室の奥（大翅の記憶喰い）→ 花壇のつぼみの門の先に思い出の花壇（プレイヤーの記憶の花・ノア・中継の灯）→
    管理者の東屋（北西。NULLの観察記録）・白い花の野（北東。ロストの侵食。奥の宝箱）・棘の小道（北。古い棘の残響）→
    大つぼみの門前（中継の灯・選ぶ宝箱・大つぼみの門）→ 庭守りの円庭（ボス。守りの花6本）。藤棚の奥の東屋（花畑の西の、生け垣の陰）
  - つぼみの門（garden.gates）：門のまわりで違う人どうしの助け合いが起きると、記憶の花が咲く。要る数で門が開く（その日のうち）。
    大つぼみの門は、階じゅうで咲いた花の数で開く。封印は「大つぼみの門（みんな。その日のうち）＋名のある魔物3体（人ごと）」
    （blooms+guardians）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・書き出す）を借りる（FLOOR と SIZE を17階に。岩を詰める rock_fill は使わない）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 17
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、17階の印で置く
b11.SIZE = 864             # 17階は 864×864
from build_floor11 import (Floor, Rand, block, carve, chest, finalize, return_circle,  # noqa: E402
                           save_pieces, sign, thing, waypoint, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G = b11.G
CLOUD_Y = G - 12           # 雲海の面（クライアントが描く）
ABYSS = G - 18             # これより下へ落ちると戻される
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor17_garden"
DEEP_LOOT = "amemaru:chests/floor17_deep"

R = Rand(1717)

# 浮かぶ庭の下の土と岩
b11.ROCK = [("dirt", 22), ("rooted_dirt", 14), ("coarse_dirt", 12), ("stone", 18), ("andesite", 12), ("tuff", 10), ("mossy_cobblestone", 12)]
LAWN = [("grass_block", 74), ("moss_block", 16), ("rooted_dirt", 3), ("coarse_dirt", 2), ("podzol", 3), ("mossy_cobblestone", 2)]
WALK = [("mossy_stone_bricks", 24), ("stone_bricks", 22), ("cracked_stone_bricks", 8), ("smooth_stone", 14), ("moss_block", 8),
        ("polished_andesite", 16), ("cobblestone", 8)]
PLAZA = [("smooth_quartz", 24), ("quartz_bricks", 22), ("calcite", 22), ("polished_diorite", 16), ("chiseled_quartz_block", 4),
         ("mossy_stone_bricks", 12)]
BED = [("grass_block", 70), ("rooted_dirt", 5), ("podzol", 5), ("moss_block", 18), ("coarse_dirt", 2)]
GREEN = [("mud_bricks", 22), ("packed_mud", 16), ("moss_block", 22), ("terracotta", 8), ("smooth_sandstone", 12), ("grass_block", 20)]
WHITE = [("white_concrete_powder", 26), ("calcite", 24), ("snow_block", 20), ("white_concrete", 16), ("bone_block", 6), ("white_wool", 8)]
ARENA_FLOOR = [("smooth_quartz", 40), ("quartz_bricks", 26), ("calcite", 20), ("moss_block", 6), ("mossy_stone_bricks", 6),
               ("chiseled_quartz_block", 2)]
THORN = [("podzol", 26), ("coarse_dirt", 22), ("rooted_dirt", 18), ("mossy_cobblestone", 14), ("packed_mud", 20)]
SHED = [("spruce_planks", 30), ("dark_oak_planks", 20), ("mossy_stone_bricks", 20), ("stone_bricks", 30)]
LANDING = [("polished_andesite", 18), ("smooth_stone", 22), ("calcite", 20), ("mossy_stone_bricks", 22), ("smooth_quartz", 18)]

S_LAWN, S_WALK, S_PLAZA, S_BED, S_GREEN, S_WHITE, S_ARENA, S_THORN, S_SHED, S_LANDING = 81, 82, 83, 84, 85, 86, 87, 88, 89, 90
b11.STYLE_TABLE.update({S_LAWN: LAWN, S_WALK: WALK, S_PLAZA: PLAZA, S_BED: BED, S_GREEN: GREEN, S_WHITE: WHITE, S_ARENA: ARENA_FLOOR,
                        S_THORN: THORN, S_SHED: SHED, S_LANDING: LANDING})

ENTRY = (432, 826)                   # 戻りの円
LANDING_BOX = (392, 776, 472, 840)   # 花門の降り口
COURT = (414, 718, 450, 744)         # はじめの門前（はじめのつぼみの門の南）
FIRST_DOOR_Z = 716                   # はじめのつぼみの門の扉
HUB = (432, 630, 34)                 # 噴水の広場
FIELDS_BOX = (150, 560, 340, 700)    # 古い人々の花畑（西）
SHED_BOX = (172, 452, 292, 522)      # 庭師の道具小屋（花畑のつぼみの門の北）
SIDE_DOOR_Z = 540                    # 花畑・温室のつぼみの門の扉
GREEN_BOX = (560, 560, 760, 700)     # 蝶の温室（東）
INNER_BOX = (640, 452, 760, 522)     # 温室の奥（温室のつぼみの門の北）
NORTH_DOOR_Z = 566                   # 花壇のつぼみの門の扉
BED_C = (432, 476, 44)               # 思い出の花壇
GAZEBO_BOX = (236, 380, 330, 440)    # 管理者の東屋（北西）
WHITE_BOX = (560, 300, 760, 440)     # 白い花の野（北東）
CLEARING = (396, 290, 468, 330)      # 棘の小道の北の空き地（古い棘の残響）
PLAZA_C = (432, 232, 30)             # 大つぼみの門前
GATE_Z = 199                         # 大つぼみの門の壁
SEAL_Z = 178                         # 円庭の封印
PASS = (426, 158, 438, 203)          # 大つぼみの門から円庭への道
ARENA = (432, 110)                   # 庭守りの円庭のまん中
ARENA_R = 52
HIDDEN = (96, 600, 128, 640)         # 藤棚の奥の東屋（花畑の西。生け垣の陰）
FLOWER_R = 28                        # 円庭の守りの花の、まん中からの距離

VANILLA_FLOWERS = ["poppy", "dandelion", "cornflower", "allium", "azure_bluet", "oxeye_daisy", "pink_tulip", "orange_tulip",
                   "red_tulip", "lily_of_the_valley", "blue_orchid"]
WHITE_FLOWERS = ["lily_of_the_valley", "oxeye_daisy", "white_tulip", "azure_bluet"]


def leaves(name="azalea_leaves"):
    return block(name, persistent=True, distance=1, waterlogged=False)


def flower_state(i):
    return block(VANILLA_FLOWERS[i % len(VANILLA_FLOWERS)])


# ================================================================ 2Dの形

def isle(f, cx, cz, r, style=S_LAWN, floor=G):
    b11.carve_disk(f, cx, cz, r, floor=floor, ceil=40, style=style)


def rect(f, box, style, r=0, floor=G):
    """長四角の庭（r があると、四つの角を半径 r の円で落とす）"""
    b11.carve_rect(f, box, floor=floor, ceil=40, style=style)
    if r <= 0:
        return
    x0, z0, x1, z1 = box
    for (cx, cz, sx, sz) in ((x0 + r, z0 + r, -1, -1), (x1 - r, z0 + r, 1, -1), (x0 + r, z1 - r, -1, 1), (x1 - r, z1 - r, 1, 1)):
        for dx in range(0, r + 1):
            for dz in range(0, r + 1):
                if math.hypot(dx, dz) > r + 0.3:
                    x, z = cx + sx * dx, cz + sz * dz
                    f.play[x, z] = False


def walk(f, pts, w, style=S_WALK, floor=G):
    b11.carve_line(f, pts, w=w, floor=floor, ceil=40, style=style)


def layout(f):
    # 花門の降り口・はじめの小径・はじめの門前・はじめのつぼみの門の道
    rect(f, LANDING_BOX, S_LANDING, r=14)
    walk(f, [(432, 776), (432, 744)], 3)
    rect(f, COURT, S_LAWN, r=6)
    walk(f, [(432, 718), (432, 664)], 3)
    # 噴水の広場
    isle(f, HUB[0], HUB[1], HUB[2], style=S_PLAZA)
    # 古い人々の花畑（西）と、花畑のつぼみの門の道・庭師の道具小屋
    walk(f, [(398, 630), (338, 630)], 3)
    rect(f, FIELDS_BOX, S_LAWN, r=18)
    walk(f, [(232, 562), (232, 520)], 3)
    rect(f, SHED_BOX, S_SHED, r=10)
    # 藤棚の奥の東屋（花畑の西。細い道）
    walk(f, [(152, 620), (126, 620)], 1, style=S_THORN)
    rect(f, HIDDEN, S_LAWN, r=4)
    # 蝶の温室（東）と、温室のつぼみの門の道・温室の奥
    walk(f, [(466, 630), (562, 630)], 3)
    rect(f, GREEN_BOX, S_GREEN, r=16)
    walk(f, [(700, 562), (700, 520)], 3)
    rect(f, INNER_BOX, S_GREEN, r=10)
    # 花壇のつぼみの門の道・思い出の花壇
    walk(f, [(432, 598), (432, 518)], 3)
    isle(f, BED_C[0], BED_C[1], BED_C[2], style=S_BED)
    # 管理者の東屋（北西）・白い花の野（北東）
    walk(f, [(392, 462), (332, 424)], 2)
    rect(f, GAZEBO_BOX, S_PLAZA, r=10)
    walk(f, [(472, 462), (562, 410)], 2, style=S_WHITE)
    rect(f, WHITE_BOX, S_WHITE, r=20)
    # 棘の小道（曲がりくねる細い道）と、北の空き地・大つぼみの門前への道
    walk(f, [(432, 434), (432, 400), (418, 378), (446, 354), (432, 332)], 2, style=S_THORN)
    rect(f, CLEARING, S_THORN, r=8)
    walk(f, [(432, 290), (432, 258)], 3)
    # 大つぼみの門前・門から円庭への道・円庭
    isle(f, PLAZA_C[0], PLAZA_C[1], PLAZA_C[2], style=S_PLAZA)
    b11.carve_rect(f, PASS, floor=G, ceil=40, style=S_PLAZA)
    isle(f, ARENA[0], ARENA[1], ARENA_R, style=S_ARENA)


def island_undersides(f):
    """浮かぶ庭の下を、土と岩の塊にする（ふちから遠いほど深い。道は薄い）。ふちから根が垂れる"""
    from scipy import ndimage  # noqa: PLC0415
    land = f.play.copy()
    dist = ndimage.distance_transform_edt(land)
    rock_ids = [f.idx(block(n)) for n, _ in b11.ROCK]
    xs, zs = np.nonzero(land)
    for x, z in zip(xs.tolist(), zs.tolist()):
        fh = int(f.fh[x, z])
        thin = f.style[x, z] in (S_WALK, S_THORN)
        depth = 2 + (min(4, int(dist[x, z])) if thin else min(28, int(dist[x, z] * 0.7) + (hash((x * 31, z * 17)) % 4)))
        y0 = max(2, fh - depth)
        sel = rock_ids[(x * 7 + z * 13) % len(rock_ids)]
        f.v[x, y0:fh, z] = sel
        if dist[x, z] <= 1.0 and (x * 5 + z * 3) % 7 == 0 and y0 > 3:
            f.put(x, y0 - 1, z, block("hanging_roots", waterlogged=False))


def rails(f):
    """庭のふち（芝と花壇は2段の生け垣。道と広場は石の欄干に、ときどき灯。円庭は生け垣の上にガラス）"""
    land = f.play.copy()
    void = ~f.play
    near = np.zeros_like(land)
    near[1:, :] |= void[:-1, :]
    near[:-1, :] |= void[1:, :]
    near[:, 1:] |= void[:, :-1]
    near[:, :-1] |= void[:, 1:]
    decor = {"white_carpet", "dead_bush", "pink_petals"} | set(VANILLA_FLOWERS) | set(WHITE_FLOWERS)
    xs, zs = np.nonzero(land & near & ~f.reserved & ~f.no_rail)
    for x, z in zip(xs.tolist(), zs.tolist()):
        y = int(f.fh[x, z]) + 1
        cur = f.name_at(x, y, z)
        if cur is not None and cur not in decor:
            continue
        st = int(f.style[x, z])
        if st in (S_WALK, S_PLAZA, S_LANDING, S_THORN, S_SHED):
            if (x + z) % 11 == 0:
                f.put(x, y, z, block("mossy_stone_bricks"))
                f.put(x, y + 1, z, block("lantern", hanging=False, waterlogged=False))
            else:
                f.put(x, y, z, block("mossy_stone_brick_wall"))
        else:
            hedge = leaves("flowering_azalea_leaves" if (x * 3 + z * 5) % 4 == 0 else "azalea_leaves")
            f.put(x, y, z, hedge)
            f.put(x, y + 1, z, hedge)
            if st == S_ARENA:
                f.put(x, y + 2, z, block("white_stained_glass_pane"))


def clouds(f, x0, z0, x1, z1, y, amount=0.003, salt=0):
    """浮かぶ小さな雲（見た目）"""
    rnd = np.random.default_rng(1700 + salt)
    n = int((x1 - x0) * (z1 - z0) * amount)
    for _ in range(n):
        cx = int(rnd.integers(x0, x1))
        cz = int(rnd.integers(z0, z1))
        cy = y + int(rnd.integers(-3, 4))
        r = int(rnd.integers(2, 6))
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                for dy in range(-1, 2):
                    if dx * dx + dz * dz + dy * dy * 6 <= r * r and 0 <= cx + dx < SIZE and 0 <= cz + dz < SIZE:
                        if not f.play[cx + dx, cz + dz] and f.get(cx + dx, cy + dy, cz + dz) is None:
                            f.put(cx + dx, cy + dy, cz + dz, block("white_wool") if (dx + dz) % 3 else block("white_concrete_powder"))


# ================================================================ 小さな部品

def ground_ok(f, x, z, y=G):
    return 0 <= x < SIZE and 0 <= z < SIZE and f.play[x, z] and int(f.fh[x, z]) == y and not f.reserved[x, z]


def tree(f, x, z, h=6, kind="cherry"):
    """桜の木（幹と、丸い葉の冠）"""
    if not ground_ok(f, x, z):
        return
    base = int(f.fh[x, z])
    for y in range(base + 1, base + h):
        f.put(x, y, z, block(kind + "_log", axis="y"))
    top = base + h
    r = 3
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            for dy in range(-1, 3):
                d = dx * dx + dz * dz + (dy - 0.5) ** 2 * 2
                if d <= r * r + 1 and f.get(x + dx, top + dy, z + dz) is None:
                    f.put(x + dx, top + dy, z + dz, leaves(kind + "_leaves"))
    f.reserved[x, z] = True


def bush(f, x, z):
    if ground_ok(f, x, z):
        f.put(x, G + 1, z, block("flowering_azalea") if (x + z) % 2 else block("azalea"))
        f.reserved[x, z] = True


def lamp_post(f, x, z, y=G):
    if 0 <= x < SIZE and 0 <= z < SIZE and f.play[x, z]:
        f.put(x, y + 1, z, block("mossy_stone_brick_wall"))
        f.put(x, y + 2, z, block("mossy_stone_brick_wall"))
        f.put(x, y + 3, z, block("lantern", hanging=False, waterlogged=False))
        f.reserved[x, z] = True


def flowerbed(f, x0, z0, x1, z1, salt=0, white=False):
    """花壇（ふちは苔の石。中は土に、いろいろな花）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not (0 <= x < SIZE and 0 <= z < SIZE) or not f.play[x, z] or f.reserved[x, z]:
                continue
            edge = x in (x0, x1) or z in (z0, z1)
            if edge:
                f.put(x, G, z, block("mossy_stone_bricks"))
            else:
                f.put(x, G, z, block("grass_block", snowy=False))
                if (x * 7 + z * 3 + salt) % 3 != 0:
                    name = WHITE_FLOWERS[(x + z * 2 + salt) % len(WHITE_FLOWERS)] if white \
                        else VANILLA_FLOWERS[(x * 5 + z + salt) % len(VANILLA_FLOWERS)]
                    f.put(x, G + 1, z, block(name))


def arch(f, x0, x1, z, top, along_x=True):
    """花のアーチ（桜の柱と、花の咲いた葉の弧）。道をまたぐ（x0〜x1 の両はしに柱）"""
    for y in range(G + 1, top):
        f.put(x0, y, z, block("cherry_log", axis="y"))
        f.put(x1, y, z, block("cherry_log", axis="y"))
    for x in range(x0, x1 + 1):
        lift = 1 if x0 < x < x1 and abs(x - (x0 + x1) / 2.0) < (x1 - x0) / 3.0 else 0
        f.put(x, top + lift, z, leaves("flowering_azalea_leaves"))
        if lift:
            f.put(x, top, z, leaves("azalea_leaves"))
    f.reserved[x0, z] = True
    f.reserved[x1, z] = True


def memory_flower(f, x, z, kind, key="", floor=0, color=0, y=G):
    """記憶の花（右クリックで、その記憶が流れる）。kind：ancient・player・empty・white"""
    look = {"ancient": 0, "player": 1, "white": 3, "empty": 4}[kind]
    f.put(x, y + 1, z, block("amemaru:memory_flower", look=str(look), color=str(color % 4)), thing(len(f.flowers), kind))
    f.reserved[x, z] = True
    d = {"pos": [x, y + 1, z], "kind": kind}
    if key:
        d["key"] = key
    if floor:
        d["floor"] = floor
    f.flowers.append(d)


def bud_gate(f, gid, name, where, x0, x1, z, top, need, center, radius, basin, blooms, total=False):
    """つぼみの門：扉（x0〜x1・G+1〜top。つぼみの門の板）と、まわりの花の生け垣・水盤・咲いた花の並ぶ所"""
    for x in range(x0, x1 + 1):
        for y in range(G + 1, top + 1):
            f.put(x, y, z, block("amemaru:bud_door"))
        f.reserved[x, z] = True
    # 扉の両わきの柱と、上の弧（扉より高い生け垣のアーチ）
    for side in (x0 - 1, x1 + 1):
        for y in range(G + 1, top + 4):
            f.put(side, y, z, block("cherry_log", axis="y"))
        if 0 <= side < SIZE:
            f.reserved[side, z] = True
    for x in range(x0 - 1, x1 + 2):
        for y in range(top + 1, top + 4):
            f.put(x, y, z, leaves("flowering_azalea_leaves" if (x + y) % 2 else "azalea_leaves"))
    # 大きなつぼみ（門の上の、桃色の丸い玉）
    cx = (x0 + x1) // 2
    br = 2 if not total else 4
    for dx in range(-br, br + 1):
        for dy in range(0, br * 2 + 1):
            for dz in range(-1, 2):
                if dx * dx + (dy - br) ** 2 + dz * dz * 2 <= br * br + 1:
                    f.put(cx + dx, top + 4 + dy, z + dz, block("pink_wool") if (dx + dy) % 3 else block("pink_terracotta"))
    door = {"box": [x0, G + 1, z, x1, top, z], "block": "amemaru:bud_door"}
    bx, bz = basin
    f.put(bx, G + 1, bz, block("amemaru:garden_basin", open=False), thing(0, gid))
    f.reserved[bx, bz] = True
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx or dz) and f.play[bx + dx, bz + dz] and int(f.fh[bx + dx, bz + dz]) == G:
                f.put(bx + dx, G, bz + dz, block("chiseled_stone_bricks") if (dx + dz) % 2 else block("mossy_stone_bricks"))
    spots = []
    for (sx, sz) in blooms:
        if f.play[sx, sz] and int(f.fh[sx, sz]) == G:
            f.put(sx, G, sz, block("moss_block"))
            f.reserved[sx, sz] = True
            spots.append([sx, G + 1, sz])
    f.gates.append({"id": gid, "name": name, "where": where, "door": door, "center": [center[0], G + 1, center[1]], "radius": radius,
                    "need": need, "basin": [bx, G + 1, bz], "blooms": spots, **({"total": True} if total else {})})


def ring_spots(cx, cz, r, n, start=0.0):
    out = []
    for k in range(n):
        a = start + 2.0 * math.pi * k / n
        out.append((int(round(cx + math.cos(a) * r)), int(round(cz + math.sin(a) * r))))
    return out


def tablet(f, key, x, z, title, sign_rot=0, y=G, face=None):
    """石板（近づくと読める）と、その札。札は石板の前（sign_rot の向き。face で札の向きだけ変える）"""
    f.route[key] = (x, y + 1, z)
    f.put(x, y + 1, z, block("chiseled_stone_bricks"))
    f.reserved[x, z] = True
    sx, sz = x, z + 2
    if sign_rot == 8:
        sz = z - 2
    elif sign_rot == 4:
        sx, sz = x + 2, z
    elif sign_rot == 12:
        sx, sz = x - 2, z
    if face is not None:
        sign_rot = face
    if f.play[sx, sz] and not f.reserved[sx, sz]:
        sign(f, sx, y + 1, sz, sign_rot, [title, "", "近づくと読める", ""])
        f.reserved[sx, sz] = True


def campfire(f, key, x, z, y=G):
    f.put(x, y + 1, z, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route[key] = (x, y + 1, z)
    f.reserved[x, z] = True
    for (bx, bz) in ((x - 3, z), (x + 3, z), (x, z - 3)):
        if f.play[bx, bz] and not f.reserved[bx, bz]:
            f.put(bx, y + 1, bz, block("spruce_slab", type="bottom", waterlogged=False))
            f.reserved[bx, bz] = True


# ================================================================ 区画

def landing(f):
    x0, z0, x1, z1 = LANDING_BOX
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["17階", "記憶の庭園", "", "手を、とりあえ"])
    f.reserved[cx + 6, cz - 6] = True
    campfire(f, "landing_rest", 454, 806)
    i = chest(f, 400, G + 1, 812, "east")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "guide_tablet", 412, 800, "庭の入口の碑")
    # 入口の花の門（くぐるだけ。扉はない）と、花壇
    arch(f, 426, 438, 778, G + 6)
    flowerbed(f, 398, 784, 410, 794, salt=1)
    flowerbed(f, 454, 784, 466, 794, salt=2)
    for (tx, tz) in ((400, 830), (464, 830), (404, 780), (460, 780)):
        tree(f, tx, tz, 5)
    clouds(f, x0 - 40, z0 - 10, x1 + 40, z1 + 20, G - 4, amount=0.002, salt=1)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 20, z1]})
    f.story_zones.append({"id": "landing", "box": [x0, G, z0, x1, G + 20, z1]})


def first_path(f):
    """はじめの小径：花のアーチの続く道と、はじめの門前。はじめのつぼみの門（3つ咲けば開く）"""
    for z in (770, 760, 750):
        arch(f, 429, 435, z, G + 5)
    x0, z0, x1, z1 = COURT
    flowerbed(f, x0 + 3, z0 + 4, x0 + 10, z1 - 4, salt=3)
    flowerbed(f, x1 - 10, z0 + 4, x1 - 3, z1 - 4, salt=4)
    tablet(f, "first_tablet", 426, 730, "記憶の花の手引き")
    i = chest(f, 426, G + 1, 724, "east")
    f.chest_loot[i] = CHEST_LOOT
    blooms = ring_spots(432, 735, 3, 8)
    bud_gate(f, "first", "はじめのつぼみの門", "はじめの小径", 429, 435, FIRST_DOOR_Z, G + 6, 3, (432, 732), 28, (432, 735), blooms)
    f.story_zones.append({"id": "path", "box": [x0, G, z0, x1, G + 20, z1 + 30]})


def hub(f):
    """噴水の広場：まん中に噴水（防衛のできごと「噴水の守り」の台）・中継の灯・休み処・石板"""
    cx, cz, r = HUB
    # 噴水（白い石の縁と水。まん中の柱の上に、花を抱く像）
    for dx in range(-7, 8):
        for dz in range(-7, 8):
            d = math.hypot(dx, dz)
            x, z = cx + dx, cz + dz
            if d <= 7.8:
                f.reserved[x, z] = True
            if 6.3 < d <= 7.8:
                f.put(x, G + 1, z, block("quartz_slab", type="bottom", waterlogged=False))
            elif d <= 6.3:
                f.put(x, G, z, block("prismarine_bricks") if d > 1.6 else block("chiseled_quartz_block"))
                if d > 1.6:
                    f.put(x, G + 1, z, block("water", level=0))
    for y in range(G + 1, G + 6):
        f.put(cx, y, cz, block("quartz_pillar", axis="y"))
    f.put(cx, G + 6, cz, block("chiseled_quartz_block"))
    f.put(cx, G + 7, cz, block("potted_flowering_azalea_bush"))
    f.route["hub_altar"] = (cx, G + 1, cz)
    waypoint(f, "hub", "噴水の灯", cx - 8, G + 1, cz + 22, 0)
    f.reserved[cx - 8, cz + 22] = True
    campfire(f, "hub_rest", cx + 10, cz + 22)
    tablet(f, "hub_tablet", cx + 18, cz + 10, "噴水の銘")
    i = chest(f, cx - 22, G + 1, cz - 14, "east")
    f.chest_loot[i] = CHEST_LOOT
    for (a, rr) in ((0.55, 26), (1.05, 27), (2.1, 26), (2.6, 27), (3.95, 26), (5.65, 27)):
        tx, tz = int(cx + math.cos(a) * rr), int(cz + math.sin(a) * rr)
        tree(f, tx, tz, 6)
    for (lx, lz) in ((cx - 12, cz - 12), (cx + 12, cz - 12), (cx - 12, cz + 12), (cx + 12, cz + 12)):
        lamp_post(f, lx, lz)
    clouds(f, cx - 90, cz - 60, cx + 90, cz + 60, G - 5, amount=0.0015, salt=2)
    f.story_zones.append({"id": "hub", "box": [cx - r, G, cz - r, cx + r, G + 24, cz + r]})


ANCIENT = [
    "a1", "a2", "a3", "a4", "a5", "a6", "a7", "a8", "a9", "a10", "a11", "a12", "a13", "a14", "a15", "a16",
]


def fields(f):
    """古い人々の花畑：花壇が並び、古代の人々の記憶の花が咲く。西の生け垣の陰に、藤棚の奥の東屋への細い道"""
    x0, z0, x1, z1 = FIELDS_BOX
    beds = []
    for bx in range(x0 + 14, x1 - 20, 30):
        for bz in range(z0 + 16, z1 - 16, 28):
            beds.append((bx, bz, bx + 18, bz + 14))
    k = 0
    for n, (a, b, c, d) in enumerate(beds):
        flowerbed(f, a, b, c, d, salt=10 + n)
        # 花壇のまん中に、古代の人々の記憶の花
        if k < 12:
            memory_flower(f, (a + c) // 2, (b + d) // 2, "ancient", key=ANCIENT[k], color=k)
            k += 1
    for (tx, tz) in ((172, 590), (318, 590), (172, 676), (318, 676), (246, 690), (262, 574)):
        tree(f, tx, tz, 6)
    tablet(f, "fields_tablet", 300, 620, "花畑の書きつけ")
    i = chest(f, x1 - 12, G + 1, z1 - 8, "west")
    f.chest_loot[i] = CHEST_LOOT
    # 花畑のつぼみの門（北）
    blooms = [(238 + k2 % 4, 566 + k2 // 4 * 2) for k2 in range(8)]
    bud_gate(f, "west", "花畑のつぼみの門", "古い人々の花畑", 229, 235, SIDE_DOOR_Z, G + 6, 4, (232, 576), 30, (244, 572), blooms)
    # 西の生け垣の陰（藤棚の奥の東屋への道。花畑からは、生け垣の衝立で見えにくい）
    for z in range(612, 629):
        for y in range(G + 1, G + 4):
            f.put(156, y, z, leaves("azalea_leaves" if (z + y) % 3 else "flowering_azalea_leaves"))
        f.reserved[156, z] = True
    hx0, hz0, hx1, hz1 = HIDDEN
    # 藤棚（紫の花が垂れる棚）と、古いベンチ
    for x in range(hx0 + 3, hx1 - 2):
        for z in range(hz0 + 4, hz1 - 3):
            f.put(x, G + 5, z, block("spruce_planks") if (x + z) % 2 else block("purple_wool"))
            if (x + z) % 3 == 0:
                f.put(x, G + 4, z, block("cave_vines", berries=False, age=25))
    for (px, pz) in ((hx0 + 3, hz0 + 4), (hx1 - 3, hz0 + 4), (hx0 + 3, hz1 - 4), (hx1 - 3, hz1 - 4)):
        for y in range(G + 1, G + 5):
            f.put(px, y, pz, block("spruce_fence", north=False, south=False, east=False, west=False, waterlogged=False))
        f.reserved[px, pz] = True
    i = chest(f, hx0 + 6, G + 1, hz0 + 6, "east")
    f.chest_loot[i] = DEEP_LOOT
    tablet(f, "hidden_tablet", hx0 + 8, hz1 - 8, "藤棚の書きつけ", face=10)
    memory_flower(f, hx1 - 8, hz0 + 10, "ancient", key=ANCIENT[12], color=1)
    f.story_zones.append({"id": "hidden", "box": [hx0, G, hz0, hx1, G + 12, hz1]})
    f.story_zones.append({"id": "fields", "box": [x0, G, z0, x1, G + 24, z1]})


def shed(f):
    """庭師の道具小屋：木の小屋（中に、庭師のメモの台）。まわりに道具の棚と、庭師頭（名のある魔物）"""
    x0, z0, x1, z1 = SHED_BOX
    bx0, bz0, bx1, bz1 = 214, 466, 250, 492
    for x in range(bx0, bx1 + 1):
        for z in range(bz0, bz1 + 1):
            edge = x in (bx0, bx1) or z in (bz0, bz1)
            for y in range(G + 1, G + 7):
                if edge:
                    door = z == bz1 and abs(x - 232) <= 1 and y <= G + 3
                    if door:
                        continue
                    window = y in (G + 3, G + 4) and (x + z) % 5 == 0 and z != bz1
                    post = (x in (bx0, bx1)) and (z in (bz0, bz1))
                    f.put(x, y, z, block("glass_pane", north=False, south=False, east=False, west=False, waterlogged=False) if window
                          else block("spruce_log", axis="y") if post else block("spruce_planks"))
            f.reserved[x, z] = edge
    # 段の屋根（濃い樫の板。まん中ほど高い。天井は G+7）
    mid = (bx0 + bx1) // 2
    for z in range(bz0 - 1, bz1 + 2):
        for x in range(bx0 - 1, bx1 + 2):
            steps = 1 + max(0, ((bx1 - bx0) // 2 + 1 - abs(x - mid)) // 5)
            for y in range(G + 7, G + 7 + steps):
                f.put(x, y, z, block("dark_oak_planks") if y == G + 7 + steps - 1 else block("spruce_planks"))
    # 小屋の中：作業台と、庭師のメモ
    for (dx, dz) in ((-12, -6), (-6, -8), (6, -8), (12, -6)):
        f.put(232 + dx, G + 1, 479 + dz, block("barrel", facing="up", open=False))
    f.put(222, G + 1, 486, block("composter", level=3))
    rx, rz = 232, 474
    f.put(rx, G + 1, rz, block("amemaru:garden_record", facing="south"), thing(0, "gardener"))
    f.reserved[rx, rz] = True
    f.relics.append({"id": "gardener", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:story/f17_gardener_read",
                     "event": "amemaru:floor17/gardener", "record": "amemaru:f17_gardener"})
    for (lx, lz) in ((220, 472), (244, 472), (220, 488), (244, 488)):
        f.put(lx, G + 6, lz, block("lantern", hanging=True, waterlogged=False))
    # 小屋の前の庭（庭師頭）
    f.guardians.append({"id": "head", "enemy": "amemaru:garden_doll", "variant": "amemaru:head_gardener",
                        "pos": [232.5, G + 1, 506.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, x0 + 8, G + 1, z0 + 8, "east", "head")
    f.chest_loot[i] = CHEST_LOOT
    flowerbed(f, x1 - 24, z1 - 16, x1 - 8, z1 - 6, salt=21)
    memory_flower(f, x1 - 16, z1 - 11, "ancient", key=ANCIENT[13], color=2)
    tree(f, x0 + 8, z1 - 8, 6)
    f.story_zones.append({"id": "shed", "box": [x0, G, z0, x1, G + 20, z1]})


def greenhouse(f):
    """蝶の温室：ガラスの大きな温室（白い枠）。中に花の棚と、記憶喰いの蝶。北東のすみに花びらの寝床（追跡の巣）"""
    x0, z0, x1, z1 = GREEN_BOX
    gx0, gz0, gx1, gz1 = x0 + 14, z0 + 14, x1 - 14, z1 - 14
    door_xs = {gx0, gx1}
    for x in range(gx0, gx1 + 1):
        for z in range(gz0, gz1 + 1):
            edge = x in (gx0, gx1) or z in (gz0, gz1)
            if not edge:
                continue
            for y in range(G + 1, G + 11):
                gap = (x in door_xs and abs(z - 630) <= 2 and y <= G + 4) or (z == gz0 and abs(x - 700) <= 2 and y <= G + 4)
                if gap:
                    continue
                frame = (x - gx0) % 8 == 0 or (z - gz0) % 8 == 0 or y == G + 10
                f.put(x, y, z, block("birch_log", axis="y") if frame and y < G + 10 else block("smooth_quartz") if frame
                      else block("white_stained_glass_pane", north=False, south=False, east=False, west=False, waterlogged=False))
            f.reserved[x, z] = True
    # 屋根（ガラスと白い梁）
    for x in range(gx0, gx1 + 1):
        for z in range(gz0, gz1 + 1):
            h = G + 11 + min(4, min(x - gx0, gx1 - x, z - gz0, gz1 - z) // 6)
            f.put(x, h, z, block("smooth_quartz") if (x - gx0) % 8 == 0 else block("white_stained_glass"))
    # 中の花の棚と、木
    for bx in range(gx0 + 8, gx1 - 12, 22):
        for bz in range(gz0 + 8, gz1 - 10, 20):
            flowerbed(f, bx, bz, bx + 12, bz + 8, salt=bx + bz)
    memory_flower(f, gx0 + 14, gz0 + 12, "ancient", key=ANCIENT[14], color=3)
    for (tx, tz) in ((gx0 + 30, gz0 + 30), (gx1 - 30, gz1 - 30), (gx0 + 30, gz1 - 30)):
        tree(f, tx, tz, 7)
    tablet(f, "green_tablet", 600, 612, "温室の札")
    i = chest(f, x0 + 10, G + 1, z1 - 10, "north")
    f.chest_loot[i] = CHEST_LOOT
    # 花びらの寝床（追跡のできごとの巣。北東のすみ）。12月7日：巣の上に立てるよう、まん中は桃色の羊毛を一段積んで、花びらはその上
    nx, nz = gx1 - 6, gz0 + 6
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            f.put(nx + dx, G, nz + dz, block("pink_wool"))
    f.put(nx, G + 1, nz, block("pink_wool"))
    f.put(nx, G + 2, nz, block("pink_petals", facing="north", flower_amount=4))
    f.reserved[nx, nz] = True
    f.route["green_den"] = (nx, G + 2, nz)
    # 温室のつぼみの門（北）
    blooms = [(682 + k % 4, 566 + k // 4 * 2) for k in range(8)]
    bud_gate(f, "east", "温室のつぼみの門", "蝶の温室", 697, 703, SIDE_DOOR_Z, G + 6, 4, (700, 576), 30, (688, 572), blooms)
    clouds(f, x0 - 20, z0 - 30, x1 + 40, z1 + 30, G - 5, amount=0.002, salt=4)
    f.story_zones.append({"id": "greenhouse", "box": [x0, G, z0, x1, G + 24, z1]})


def inner(f):
    """温室の奥：小さなガラスの離れ（大翅の記憶喰いの寝床）"""
    x0, z0, x1, z1 = INNER_BOX
    flowerbed(f, x0 + 12, z0 + 10, x0 + 30, z0 + 22, salt=31)
    flowerbed(f, x1 - 30, z0 + 10, x1 - 12, z0 + 22, salt=32)
    memory_flower(f, x0 + 21, z0 + 16, "ancient", key=ANCIENT[15], color=0)
    f.guardians.append({"id": "great_moth", "enemy": "amemaru:memory_moth", "variant": "amemaru:great_moth",
                        "pos": [700.5, G + 4, 486.5], "respawn_seconds": 300, "activation": 32, "pillar": -1})
    i = chest(f, x1 - 8, G + 1, z1 - 8, "west", "great_moth")
    f.chest_loot[i] = CHEST_LOOT
    for (tx, tz) in ((x0 + 8, z1 - 8), (x1 - 8, z0 + 8)):
        tree(f, tx, tz, 6)
    f.story_zones.append({"id": "inner", "box": [x0, G, z0, x1, G + 24, z1]})


def memory_bed(f):
    """思い出の花壇：円い花壇に、この塔を登った人たちの記憶の花（1〜16階のボスを初めて倒した記録）。ひとつだけ、何も咲いていない土"""
    cx, cz, r = BED_C
    # 花壇の輪（外の輪に16本の金の花・まん中に大きな桜）
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            d = math.hypot(dx, dz)
            x, z = cx + dx, cz + dz
            if not f.play[x, z]:
                continue
            if 17.5 <= d <= 18.5 or 25.5 <= d <= 26.5:
                f.put(x, G, z, block("mossy_stone_bricks"))
            elif 18.5 < d < 25.5:
                f.put(x, G, z, block("grass_block", snowy=False))
                if (x * 3 + z * 7) % 4 == 0:
                    f.put(x, G + 1, z, block("pink_petals", facing=["north", "east", "south", "west"][(x + z) % 4],
                                             flower_amount=1 + (x * z) % 4))
    tree(f, cx, cz, 8)
    # 外の芝に、灯の柱とつつじの茂み
    for k, (lx, lz) in enumerate(ring_spots(cx, cz, 34, 10, start=0.3)):
        if k % 2 == 0:
            lamp_post(f, lx, lz)
        else:
            bush(f, lx, lz)
    spots = ring_spots(cx, cz, 22, 17, start=-math.pi / 2)
    for k, (x, z) in enumerate(spots):
        f.put(x, G + 1, z, None)
        f.put(x, G, z, block("rooted_dirt"))
        if k == 0:
            # ノアの……何も咲いていない土（北のはし）
            memory_flower(f, x, z, "empty")
            f.noa = [x + 0.5, G + 1, z + 3.5, 180.0]
        else:
            memory_flower(f, x, z, "player", floor=k, color=k)
    waypoint(f, "bed", "花壇の灯", cx - 8, G + 1, cz + 36, 0)
    f.reserved[cx - 8, cz + 36] = True
    campfire(f, "bed_rest", cx + 10, cz + 36)
    tablet(f, "bed_tablet", cx + 30, cz + 12, "花壇の碑")
    i = chest(f, cx - 32, G + 1, cz + 14, "east")
    f.chest_loot[i] = CHEST_LOOT
    # 花壇のつぼみの門（花壇の南の道）
    blooms = [(437 + k % 4, 600 + k // 4 * 2) for k in range(8)]
    bud_gate(f, "north", "花壇のつぼみの門", "噴水の広場の北", 429, 435, NORTH_DOOR_Z, G + 6, 5, (432, 596), 28, (444, 604), blooms)
    f.story_zones.append({"id": "flowerbed", "box": [cx - r, G, cz - r, cx + r, G + 20, cz + r]})


def gazebo(f):
    """管理者の東屋：白い石の六角の東屋。まん中に、NULLの観察記録の台"""
    x0, z0, x1, z1 = GAZEBO_BOX
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for k in range(6):
        a = math.pi / 3 * k
        px, pz = int(round(cx + math.cos(a) * 7)), int(round(cz + math.sin(a) * 7))
        for y in range(G + 1, G + 7):
            f.put(px, y, pz, block("quartz_pillar", axis="y"))
        f.reserved[px, pz] = True
    for dx in range(-9, 10):
        for dz in range(-9, 10):
            d = math.hypot(dx, dz)
            if d <= 8.6:
                f.put(cx + dx, G + 7, cz + dz, block("smooth_quartz_slab", type="bottom", waterlogged=False) if d > 6
                      else block("smooth_quartz"))
            if d <= 5.0:
                f.put(cx + dx, G + 8, cz + dz, block("quartz_bricks") if d > 2 else block("chiseled_quartz_block"))
            if d <= 8.0:
                f.put(cx + dx, G, cz + dz, block("chiseled_quartz_block") if d < 1.5 else block("smooth_quartz") if d < 6
                      else block("quartz_bricks"))
    f.put(cx, G + 9, cz, block("end_rod", facing="up"))
    rx, rz = cx, cz
    f.put(rx, G + 1, rz, block("amemaru:garden_record", facing="south"), thing(0, "null_watch"))
    f.reserved[rx, rz] = True
    f.relics.append({"id": "null_watch", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:story/f17_null_watch_read",
                     "event": "amemaru:floor17/null_watch", "record": "amemaru:f17_null_watch"})
    for (lx, lz) in ((cx - 4, cz - 4), (cx + 4, cz - 4), (cx - 4, cz + 4), (cx + 4, cz + 4)):
        f.put(lx, G + 6, lz, block("lantern", hanging=True, waterlogged=False))
    tablet(f, "gazebo_tablet", cx + 18, cz + 12, "東屋の銘")
    i = chest(f, x0 + 8, G + 1, z1 - 8, "east")
    f.chest_loot[i] = CHEST_LOOT
    flowerbed(f, x1 - 18, z0 + 6, x1 - 6, z0 + 14, salt=41, white=True)
    f.story_zones.append({"id": "gazebo", "box": [x0, G, z0, x1, G + 16, z1]})


WHITE_SPOTS = [(590, 330), (612, 352), (640, 322), (662, 368), (690, 334), (716, 360), (738, 330), (600, 396), (628, 414),
               (656, 400), (684, 418), (712, 400), (740, 410), (674, 344)]


def white_field(f):
    """白い花の野（ロストの侵食。床も花も白い。白くなった記憶の花〈触れると「忘却」〉。中にいると、決まった秒ごとに「忘却」）"""
    x0, z0, x1, z1 = WHITE_BOX
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.play[x, z] and not f.reserved[x, z] and (x * 7 + z * 3) % 5 == 0:
                f.put(x, G + 1, z, block("white_carpet"))
    for (x, z) in WHITE_SPOTS:
        f.put(x, G + 1, z, None)
        memory_flower(f, x, z, "white")
    for (tx, tz) in ((620, 380), (700, 380), (660, 320)):
        if ground_ok(f, tx, tz):
            base = G
            for y in range(base + 1, base + 6):
                f.put(tx, y, tz, block("birch_log", axis="y"))
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    for dy in range(0, 2):
                        if abs(dx) + abs(dz) <= 3:
                            f.put(tx + dx, base + 6 + dy, tz + dz, block("white_wool"))
            f.reserved[tx, tz] = True
    f.whites.append([x0 - 6, G - 6, z0 - 6, x1 + 6, G + 40, z1 + 6])
    tablet(f, "white_tablet", 574, 420, "白い花の野の注意書き", face=6)
    i = chest(f, (x0 + x1) // 2, G + 1, z0 + 8, "south")
    f.chest_loot[i] = DEEP_LOOT
    f.story_zones.append({"id": "white", "box": [x0, G, z0, x1, G + 24, z1]})


def thorn_path(f):
    """棘の小道：曲がりくねる細い道。両わきに薔薇の茂み。北の空き地に、古い棘の残響（名のある魔物）"""
    xs, zs = np.nonzero(f.play)
    for x, z in zip(xs.tolist(), zs.tolist()):
        if f.style[x, z] == S_THORN and 296 <= z <= 434 and not f.reserved[x, z]:
            if (x * 5 + z * 7) % 13 == 0 and f.name_at(x, G, z) in ("podzol", "coarse_dirt", "rooted_dirt"):
                f.put(x, G + 1, z, block("dead_bush"))
    tablet(f, "thorn_tablet", 442, 440, "棘の小道の札")
    x0, z0, x1, z1 = CLEARING
    f.guardians.append({"id": "old_thorn", "enemy": "amemaru:thorn_echo", "variant": "amemaru:old_thorn",
                        "pos": [432.5, G + 1, 304.5], "respawn_seconds": 300, "activation": 28, "pillar": -1})
    i = chest(f, x0 + 6, G + 1, z0 + 6, "south", "old_thorn")
    f.chest_loot[i] = CHEST_LOOT
    for (bx, bz) in ((x0 + 10, z1 - 8), (x1 - 10, z1 - 8), (x0 + 8, z0 + 14), (x1 - 8, z0 + 14)):
        if ground_ok(f, bx, bz):
            f.put(bx, G, bz, block("podzol", snowy=False))
            f.put(bx, G + 1, bz, block("rose_bush", half="lower"))
            f.put(bx, G + 2, bz, block("rose_bush", half="upper"))
            f.reserved[bx, bz] = True
    f.story_zones.append({"id": "thorn", "box": [396, G, 290, 468, G + 20, 434]})


def plaza(f):
    """大つぼみの門前：中継の灯・休み処・選ぶ宝箱・注意書き。北に大つぼみの門（階じゅうの花の数で開く）"""
    cx, cz, r = PLAZA_C
    waypoint(f, "plaza", "大つぼみの門前の灯", 418, G + 1, 250, 180)
    f.reserved[418, 250] = True
    campfire(f, "plaza_rest", 448, 250)
    i = chest(f, 454, G + 1, 236, "west")
    f.chest_loot[i] = "amemaru:chests/floor17_choice_medicine"
    f.chest_choice[i] = "plaza"
    i = chest(f, 454, G + 1, 232, "west")
    f.chest_loot[i] = "amemaru:chests/floor17_choice_tools"
    f.chest_choice[i] = "plaza"
    tablet(f, "boss_tablet", 410, 236, "庭守りの注意書き")
    # 大つぼみの門の壁（花の生け垣の大きな壁。扉は x 426〜438・G+1〜G+11）
    for x in range(406, 459):
        for y in range(G + 1, G + 15):
            door = 426 <= x <= 438 and y <= G + 11
            if door:
                continue
            arch_part = 422 <= x <= 442 and y <= G + 14
            f.put(x, y, GATE_Z, block("cherry_log", axis="y") if x in (424, 440) and y <= G + 12
                  else leaves("flowering_azalea_leaves" if (x + y) % 3 else "azalea_leaves") if arch_part or y <= G + 12 - abs(x - 432) // 4
                  else None)
        f.reserved[x, GATE_Z] = True
    bud_gate(f, "great", "大つぼみの門", "大つぼみの門前", 426, 438, GATE_Z, G + 11, 20, (432, 232), 30, (446, 222),
             ring_spots(432, 230, 12, 16, start=math.pi), total=True)
    for (lx, lz) in ((cx - 14, cz + 8), (cx + 14, cz + 8)):
        lamp_post(f, lx, lz)
    f.story_zones.append({"id": "plaza", "box": [cx - r, G, cz - r, cx + r, G + 24, cz + r]})


def passage(f):
    """大つぼみの門から円庭への道と、円庭の封印"""
    x0, z0, x1, z1 = PASS
    # 封印は道の内がわ（両はしは欄干の塀。封印が開いても、ふちは塞がれたまま）
    for x in range(x0 + 1, x1):
        for y in range(G + 1, G + 10):
            f.put(x, y, SEAL_Z, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                   "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, SEAL_Z))
        f.reserved[x, SEAL_Z] = True
    sign(f, x0 + 2, G + 1, SEAL_Z + 3, 14, ["庭守りの円庭", "", "大つぼみの門と", "名のある魔物"])
    f.reserved[x0 + 2, SEAL_Z + 3] = True


def arena(f):
    """庭守りの円庭：円い庭。まわりに守りの花6本（花の台の上）。まん中に日時計。北西のはしに、出口の円と次の階の円"""
    cx, cz = ARENA
    flowers = []
    for k in range(6):
        a = math.radians(30 + 60 * k)
        fx, fz = int(round(cx + math.cos(a) * FLOWER_R)), int(round(cz + math.sin(a) * FLOWER_R))
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                d = math.hypot(dx, dz)
                if d <= 3.4 and f.play[fx + dx, fz + dz]:
                    f.put(fx + dx, G, fz + dz, block("moss_block") if d <= 1.6 else block("chiseled_quartz_block") if (dx + dz) % 2
                          else block("quartz_bricks"))
                    f.reserved[fx + dx, fz + dz] = True
        f.put(fx, G + 1, fz, block("amemaru:guard_flower", cut=False))
        flowers.append([fx, G + 1, fz])
    # 床の花の輪（桃色の花びら）と、まん中の日時計
    for x in range(cx - 20, cx + 21):
        for z in range(cz - 20, cz + 21):
            d = math.hypot(x - cx, z - cz)
            if 17.5 <= d <= 19.0 and f.play[x, z]:
                f.put(x, G, z, block("moss_block"))
                if (x + z) % 2 == 0:
                    f.put(x, G + 1, z, block("pink_petals", facing="north", flower_amount=2))
            elif d <= 2.6 and f.play[x, z]:
                f.put(x, G, z, block("chiseled_quartz_block") if d <= 1.2 else block("smooth_quartz"))
    exc, ezc = cx - 30, cz - 34
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, G, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("gold_block"))
                    f.reserved[x, z] = True
    f.exit_circle = (exc, ezc)
    f.boss_marks = {"center": [[cx, G + 1, cz]], "flowers": flowers}
    for (tx, tz) in ((cx - 44, cz + 12), (cx + 44, cz + 12), (cx + 40, cz - 24)):
        tree(f, tx, tz, 7)
    clouds(f, cx - 120, cz - 90, cx + 120, cz + 90, G - 8, amount=0.002, salt=6)
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, G, cz - ARENA_R + 6, cx + ARENA_R, G + 30, cz + ARENA_R - 4]})


# ================================================================ 敵の湧く所

SPAWNS = [
    # 花門の降り口・はじめの門前（少ない。はじめの門のそばで戦えば、助け合いで花が咲く）
    ("landing_doll", "garden_doll", 432, G + 1, 792, 4, 1, 120, (1, 1), 24),
    ("court_doll", "garden_doll", 432, G + 1, 730, 8, 2, 90, (1, 2), 28),
    ("court_moth", "memory_moth", 424, G + 4, 726, 6, 1, 110, (1, 1), 26),
    # 噴水の広場
    ("hub_doll", "garden_doll", 432, G + 1, 608, 12, 3, 100, (1, 2), 30),
    ("hub_moth", "memory_moth", 452, G + 4, 648, 8, 2, 110, (1, 1), 28),
    # 古い人々の花畑（西）
    ("fields_doll_e", "garden_doll", 300, G + 1, 660, 14, 3, 90, (1, 2), 32),
    ("fields_doll_w", "garden_doll", 196, G + 1, 640, 14, 3, 90, (1, 2), 32),
    ("fields_moth", "memory_moth", 246, G + 4, 610, 12, 2, 100, (1, 2), 30),
    ("west_gate_thorn", "thorn_echo", 220, G + 1, 586, 8, 2, 110, (1, 1), 28),
    ("shed_doll", "garden_doll", 260, G + 1, 504, 10, 2, 100, (1, 2), 28),
    # 蝶の温室（東。蝶が多い）
    ("green_moth_w", "memory_moth", 620, G + 4, 640, 14, 3, 90, (1, 2), 32),
    ("green_moth_e", "memory_moth", 720, G + 4, 660, 14, 3, 90, (1, 2), 32),
    ("green_doll", "garden_doll", 660, G + 1, 600, 10, 2, 100, (1, 2), 28),
    ("east_gate_thorn", "thorn_echo", 712, G + 1, 586, 8, 2, 110, (1, 1), 28),
    ("inner_moth", "memory_moth", 680, G + 4, 500, 10, 2, 100, (1, 2), 28),
    # 花壇のつぼみの門・思い出の花壇
    ("north_gate_doll", "garden_doll", 432, G + 1, 584, 6, 2, 100, (1, 2), 26),
    ("bed_moth", "memory_moth", 460, G + 4, 470, 12, 2, 110, (1, 1), 28),
    ("bed_doll", "garden_doll", 404, G + 1, 486, 10, 2, 110, (1, 1), 28),
    # 管理者の東屋
    ("gazebo_thorn", "thorn_echo", 300, G + 1, 410, 10, 2, 100, (1, 2), 28),
    # 白い花の野（深い所。白い花が多い。強い組）
    ("white_bloom_n", "white_bloom", 650, G + 1, 340, 18, 5, 70, (2, 3), 36),
    ("white_bloom_s", "white_bloom", 690, G + 1, 404, 16, 4, 70, (2, 2), 34),
    ("white_moth", "memory_moth", 620, G + 4, 370, 14, 3, 80, (2, 2), 34),
    ("white_thorn", "thorn_echo", 720, G + 1, 330, 12, 2, 90, (1, 2), 30),
    # 花畑の白い花（ロストの侵食が、もう花畑にも）
    ("fields_white", "white_bloom", 210, G + 1, 676, 8, 2, 120, (1, 1), 26),
    # 棘の小道
    ("thorn_s", "thorn_echo", 432, G + 1, 404, 6, 2, 100, (1, 2), 28),
    ("thorn_n", "thorn_echo", 440, G + 1, 356, 6, 2, 100, (1, 2), 28),
    # 大つぼみの門前
    ("plaza_doll", "garden_doll", 432, G + 1, 222, 6, 2, 120, (1, 2), 26),
]

DAILY = {
    "hub_doll": [{}, {"center": (416, 614)}, {"center": (450, 612), "group": [2, 2]}],
    "fields_doll_e": [{}, {"center": (280, 600)}, {"center": (310, 680), "group": [2, 2]}],
    "green_moth_w": [{}, {"center": (640, 600)}, {"center": (600, 670), "group": [2, 2]}],
    "white_bloom_n": [{}, {"center": (630, 360)}, {"center": (700, 330), "group": [2, 3]}],
    "thorn_s": [{}, {"center": (426, 390)}, {"center": (432, 418), "group": [2, 2]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if not f.play[x, z]:
            raise SystemExit("湧く所が庭の上でない：%s %s" % (id_, (x, z)))
        zone = {"id": id_, "enemy": "amemaru:" + enemy, "center": [x, y, z], "radius": radius, "max": max_,
                "respawn_seconds": respawn, "group": list(group), "activation": activation}
        daily = DAILY.get(id_)
        if daily:
            days = []
            for d in daily:
                e = {}
                if "center" in d:
                    dx, dz = d["center"]
                    if not f.play[dx, dz]:
                        raise SystemExit("日替わりの湧く所が庭の上でない：%s %s" % (id_, (dx, dz)))
                    e["center"] = [dx, y, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板）

GUIDE_TEXT = ("庭の入口の碑。「ここより先は、記憶の庭園。咲いているのは、花ではない。だれかの記憶だ」"
              "\n古い碑文の下に、新しい走り書き。「花に触れると、だれかの記憶が、ほんの少し流れてくる」"
              "\n「道は、つぼみの門でふさがれている。門は、ひとりでは開かないらしい」")
FIRST_TEXT = ("記憶の花の手引き。つぼみの門のそばで、仲間を助けると、記憶の花がひとつ咲く。"
              "\n癒やす・守る・強める・倒れた人を起こす・ふたりで技をつなぐ・しゃがんで結び直す・縛めをほどく。どれでもいい。"
              "\n同じふたりの助け合いは、少し間をあけないと、次の花にならない。花が門の数だけ咲けば、門が開く。"
              "\n門の水盤のそばで、ふたり並んでしゃがんでも咲く。ひとりで来たなら、水盤のそばでしゃがんで待て")
HUB_TEXT = ("噴水の銘。「この庭の門は五つ。はじめの門・花畑の門・温室の門・花壇の門、そして、大つぼみの門」。"
            "\n「大つぼみの門は、庭じゅうで咲いた花の数に応えて開く。……今日の花は、今日のうちに」")
FIELDS_TEXT = ("花畑の書きつけ。「古い人たちの花。市場の朝も、婚礼の鐘も、裏切りも、別れも、ここに咲いている」。"
               "\n「見たくない記憶もある。それでも、刈り取ってはいけない」")
GREEN_TEXT = ("温室の札。「記憶喰いの蝶に、ご注意を。蝶が光の糸を伸ばしたら、その蝶を叩くこと」。"
              "\n「記憶を吸われたら、仲間と並んでしゃがみ、結び直すこと。……花びらを運ぶ蝶は、北東のすみの寝床へ逃げます」")
BED_TEXT = ("花壇の碑。「この花壇には、塔を登った人たちの記憶が咲く。主を倒した日と、倒した人の名前だけを、花は覚えている」。"
            "\n「まだ咲いていないつぼみは、だれかが、その階の主を倒す日を待っている」")
WHITE_TEXT = ("白い花の野の注意書き。かすれた字で。「白い花に、触れてはならない。白い花は、記憶を吸いつくした花だ」"
              "\n「触れれば、技をひとつ忘れる。……遠くから、弓や魔法で散らせ。素手や刃で打てば、触れたことになる」")
THORN_TEXT = ("棘の小道の札。「棘の残響が、足もとに棘の檻を作る。閉じこめられたら、仲間にそばでしゃがんでもらえ」。"
              "\n「檻をほどくのも、助け合い。……花が咲く」")
BOSS_TEXT = ("庭守りの注意書き。円庭に、庭守りの人形ハナモリがいる。記憶の花を、剪定して消そうとする。"
             "\nハナモリが守りの花のそばへ跳んだら、花のまわりの円に立て。円の中に人がいれば、花は守られる。分けて受ければ軽い。"
             "\nだれもいないと、花は刈られ、白い風が吹く。剪定の構えは、強く打つか、よろめかせれば止まる。"
             "\n刈られた花も、そばで助け合えば、また咲く")
GAZEBO_TEXT = ("東屋の銘。「管理者の東屋。ここから、庭のすべてが見えた」。"
               "\n「管理者は毎日、ここで記録を読んだ。……痛みの記録も、ひとつ残らず」")
HIDDEN_TEXT = ("藤棚の書きつけ。「生け垣の陰に、だれも来ない棚がある。紫の花が、雨のように垂れている」"
               "\n「ここの花は、だれの記憶でもない。……ただ、咲いている」")


def route_json(f):
    lx, ly, lz = f.route["landing_rest"]
    hx, hy, hz = f.route["hub_rest"]
    bx, by, bz = f.route["bed_rest"]
    px, py, pz = f.route["plaza_rest"]
    return {
        "rest_spots": [{"id": "landing", "name": "降り口のたき火", "pos": [lx, ly, lz], "radius": 6.0},
                       {"id": "hub", "name": "噴水の広場のたき火", "pos": [hx, hy, hz], "radius": 6.0},
                       {"id": "bed", "name": "花壇のたき火", "pos": [bx, by, bz], "radius": 6.0},
                       {"id": "plaza", "name": "大つぼみの門前のたき火", "pos": [px, py, pz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["guide_tablet"]), "title": "庭の入口の碑", "text": GUIDE_TEXT},
            {"pos": list(f.route["first_tablet"]), "title": "記憶の花の手引き", "text": FIRST_TEXT},
            {"pos": list(f.route["hub_tablet"]), "title": "噴水の銘", "text": HUB_TEXT},
            {"pos": list(f.route["fields_tablet"]), "title": "花畑の書きつけ", "text": FIELDS_TEXT},
            {"pos": list(f.route["green_tablet"]), "title": "温室の札", "text": GREEN_TEXT},
            {"pos": list(f.route["bed_tablet"]), "title": "花壇の碑", "text": BED_TEXT},
            {"pos": list(f.route["white_tablet"]), "title": "白い花の野の注意書き", "text": WHITE_TEXT},
            {"pos": list(f.route["thorn_tablet"]), "title": "棘の小道の札", "text": THORN_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "庭守りの注意書き", "text": BOSS_TEXT},
            {"pos": list(f.route["gazebo_tablet"]), "title": "東屋の銘", "text": GAZEBO_TEXT},
            {"pos": list(f.route["hidden_tablet"]), "title": "藤棚の書きつけ", "text": HIDDEN_TEXT},
        ],
        "chases": [{
            "id": "petal_bearer", "name": "記憶の花びらを運ぶ蝶", "enemy": "amemaru:memory_moth",
            "variant": "amemaru:petal_bearer",
            "spots": [[600, G + 1, 650], [660, G + 1, 670], [720, G + 1, 620]],
            "den": list(f.route["green_den"]), "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 340,
            "items": [{"item": "amemaru:moth_scale", "count": 3}, {"item": "amemaru:memory_dew", "count": 1}],
            "escaped": "%sは、温室の奥の花びらの寝床へ、ひらひらと逃げこんでいった……",
            "caught": "%sがほどけた！ 抱えていた記憶の花びらが、ひらひらと降ってきた",
        }],
        "defenses": [{
            "id": "fountain_guard", "name": "噴水の守り", "altar": list(f.route["hub_altar"]), "radius": 30, "reach": 8,
            "seconds": 60, "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:garden_doll", "count": 2},
                      {"at": 10, "enemy": "amemaru:memory_moth", "count": 2},
                      {"at": 20, "enemy": "amemaru:thorn_echo", "count": 1},
                      {"at": 30, "enemy": "amemaru:garden_doll", "count": 3},
                      {"at": 40, "enemy": "amemaru:memory_moth", "count": 2}],
            "spawns": [[412, G + 1, 612], [452, G + 1, 612], [412, G + 1, 648], [452, G + 1, 648]],
            "exp": 420,
            "items": [{"item": "amemaru:memory_dew", "count": 2}, {"item": "amemaru:shear_shard", "count": 2}],
            "start": "噴水を守れ！ %s秒、人形たちに噴水の像を倒させるな",
            "done": "%sを守りきった！ 噴水の水が、また澄んだ音を立てはじめた",
            "failed": "%sの水が、白く濁ってしまった……",
        }],
        "scatter": {"guardian": "great_moth", "enemy": "amemaru:memory_moth", "seconds": 600,
                    "message": "大翅の記憶喰いが落ちると、温室の蝶たちは、主を探すように花畑の方へ散っていった……"},
    }


# ================================================================ 階の定義

GATE_ORDER = {"first": 0, "west": 1, "east": 2, "north": 3, "great": 4}
FLOWER_ORDER = {"ancient": 0, "player": 1, "empty": 2, "white": 3}


def garden_json(f):
    return {
        "pair_seconds": 8,
        "basin_seconds": 3,
        "basin_cooldown_seconds": 6,
        "basin_radius": 2.2,
        "white_seconds": 8,
        "oblivion_seconds": 6,
        "cloud_y": CLOUD_Y,
        "gates": sorted(f.gates, key=lambda g: GATE_ORDER[g["id"]]),
        "flowers": f.flowers,
        "white_fields": f.whites,
        "noa": f.noa,
    }


def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    return {
        "_comment": "塔の17階「記憶の庭園」（tools/mapgen/build_floor17.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 4,
        "name": "記憶の庭園",
        "chapter_title": "第4章　忘却された神域",
        "recommended_level": [68, 75],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor17/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:hanamori",
            "name": "庭守りの円庭",
            "spawn": {"pos": [cx + 0.5, G + 1, cz - 12.5], "yaw": 0},
            "arena": {"center": [cx + 0.5, G + 1, cz + 0.5], "radius": ARENA_R + 1.0, "y_min": G - 2, "y_max": G + 40},
            "seal": [[min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)]],
            "start_radius": 44,
            "respawn_seconds": 180,
            "max_players": 6,
            "hp_min_players": 2,
            "hp_per_extra_player": 0.45,
            "attack_per_extra_player": 0.05,
            "pace_per_extra_player": 0.03,
            "enrage_seconds": 1080,
            "exit": {"center": [exc + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
            "next": {"center": [exc + NEXT_DX + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
        },
        "pillars": [],
        "pillars_done": "大つぼみの門が開いた。円庭の封印が、ほどけていく……",
        "spawns": spawn_zones(f),
        "guardians": sorted(f.guardians, key=lambda g: g["id"]),
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 雲の上の、花の香る庭（やわらかい桃白。遠くは雲にかすむ）
        "environment": {"fog": [64, 260], "fog_color": "#F3E8EE", "sky": "garden", "weather": "petals"},
        "abyss_y": ABYSS,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "blooms+guardians",
        "garden": garden_json(f),
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.no_rail = np.zeros((SIZE, SIZE), dtype=bool)
    f.gates = []
    f.flowers = []
    f.whites = []
    f.noa = None
    layout(f)
    carve(f)
    island_undersides(f)
    landing(f)
    first_path(f)
    hub(f)
    fields(f)
    shed(f)
    greenhouse(f)
    inner(f)
    memory_bed(f)
    gazebo(f)
    white_field(f)
    thorn_path(f)
    plaza(f)
    passage(f)
    arena(f)
    rails(f)
    finalize(f)
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, FLOOR)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor17") if out else os.path.join(RES, "structures", "map", "floor17")
    json_path = os.path.join(out, "floor17.json") if out else os.path.join(RES, "amemaru", "floors", "floor17.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "門:", [g["id"] for g in f.gates],
          "記憶の花:", len(f.flowers))
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor17_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (170, 196, 226)
    colors = {S_LAWN: (120, 176, 96), S_WALK: (150, 150, 140), S_PLAZA: (236, 230, 220), S_BED: (150, 190, 110), S_GREEN: (110, 160, 120),
              S_WHITE: (255, 255, 255), S_ARENA: (226, 220, 200), S_THORN: (120, 96, 80), S_SHED: (140, 110, 80), S_LANDING: (176, 176, 180)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"garden_doll": (230, 180, 60), "memory_moth": (190, 120, 230), "thorn_echo": (200, 60, 110), "white_bloom": (200, 200, 210)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    for g in data["garden"]["gates"]:
        b = g["door"]["box"]
        dr.rectangle(((b[0] - 1) * scale, (b[2] - 1) * scale, (b[3] + 1) * scale, (b[5] + 1) * scale), outline=(255, 90, 160), width=3)
        cx, _, cz = g["center"]
        r = g["radius"]
        dr.ellipse(((cx - r) * scale, (cz - r) * scale, (cx + r) * scale, (cz + r) * scale), outline=(255, 160, 210), width=1)
        bx, _, bz = g["basin"]
        dr.rectangle(((bx - 2) * scale, (bz - 2) * scale, (bx + 2) * scale, (bz + 2) * scale), outline=(60, 160, 255), width=2)
    for fl in data["garden"]["flowers"]:
        x, _, z = fl["pos"]
        col = {"ancient": (255, 120, 180), "player": (255, 210, 60), "empty": (90, 60, 40), "white": (255, 255, 255)}[fl["kind"]]
        dr.ellipse(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), fill=col)
    for v in data["garden"]["white_fields"]:
        dr.rectangle((v[0] * scale, v[2] * scale, v[3] * scale, v[5] * scale), outline=(255, 255, 255), width=2)
    for c in data["chests"]:
        x, _, z = c["pos"]
        dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(200, 100, 0), width=2)
    for g in data["guardians"]:
        x, _, z = g["pos"]
        dr.rectangle(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 0, 0), width=3)
    for w in data["waypoints"]:
        x, _, z = w["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(0, 120, 255), width=3)
    for r in data["relics"]:
        x, _, z = r["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(60, 60, 60), width=2)
    for p in data["boss_marks"]["flowers"]:
        x, _, z = p
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 200, 0), width=2)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 200, 200), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
