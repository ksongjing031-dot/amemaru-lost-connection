"""塔の12階「溶岩の工房」の地形と道中とボスの大金床の間を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor12.json）を
書き出す（12月1日。その11。第3章。改善計画 B-8「10〜20階に使う設計基準」の第3章の物差しで作る）。

Phase 0-A 9章の12階（確定）：溶岩の上の古代の大工房。巨大な金床、自動で動く槌の腕、鋳型、運搬帯。中央に二つの炉が並ぶ「結びの炉」。
雑魚は自動槌（固定された罠のような敵）・溶鉄スライム・鋳型の騎士・火花の精・炉の番犬。ボスは炉心の巨人フォージハート（冷却材で装甲を
冷やしたあと、2人が同時に核を打つ「双打」でしか割れない）。ギミックは双つの炉（2人が息を合わせてふいごと槌を動かすリズムミニゲームで、
扉の鍵を鍛える。生産職が活躍できる場面）。古代記録「工房長の手記」。12日目（結びの炉のそばで、同じ動きを繰り返すエミルの残響に出会う。
ドランが過去を語り、「二人打ち」のクエストが始まる）。ロストの侵食：目的を忘れて動き続ける機械。第3章の色は赤橙・真鍮・黒曜石・青い回路。

使い方:
  python3 tools/mapgen/build_floor12.py                        # Modの structures/map/floor12/ と floors/floor12.json を書き直す
  python3 tools/mapgen/build_floor12.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月1日【補完】。docs/phase8_forge.md）：
  - 816×816、高さ128。工房の床は y40（立つのは 41。11階と同じ）。壁と天井は工房の石組み。ボスの大金床の間は床が y30
  - 区画（14）：鋳造場の門（入口。練習の炉）→ 溶岩の運河（橋）・運搬帯の回廊（西。一方通行の運搬帯）・冷却塔（東。冷たい水盤と
    冷却材のタンク。休み処）→ 自動槌の列（北。リズムで抜ける）・鋳型の間（北西。鋳型の騎士長の間・工房長の書斎）・番犬の檻（北東。
    強敵の道の奥に灼牙の番犬）→ 白い工房（北西の奥。目的を忘れた機械。深い所・隠し部屋）・火花の炉室（北東の奥）→ 西の炉・東の炉・
    結びの炉の間（双つの炉で鍵を鍛える。二つの鍵で北の大扉が開く）→ 大金床への坂 → 大金床の間（ボス）
  - 熱（heat）：11階の熱の決まりをそのまま使う。溶岩の運河・自動槌の列・火花の炉室・炉の部屋・大金床の間は熱い。冷却塔の水盤で冷える
  - 双つの炉（forge）：ふいごと金床を、拍に合わせて二人で動かす（tower/forge/ForgeService）。西と東の炉の鍵がそろうと大扉が開く
  - 封印は「大扉が開いた（みんな。その日のうち）＋名のある魔物2体（人ごと）」（forge+guardians）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・岩を詰める・書き出す）を、そのまま借りる（FLOOR だけ12にする）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 12
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、12階の印で置く
from build_floor11 import (Floor, Rand, block, carve, carve_disk, carve_line, carve_rect, chain, chest, edge_walls, fence,  # noqa: E402
                           finalize, lantern, light, log, return_circle, save_pieces, sign, slab, stairs, thing, wall_sign,
                           waypoint, campfire, light_grid, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G, AF = b11.G, b11.AF
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor12_forge"
DEEP_LOOT = "amemaru:chests/floor12_deep"

R = Rand(1212)

# 工房の石組み（岩の代わり。壁と天井）
b11.ROCK = [("deepslate_bricks", 30), ("cracked_deepslate_bricks", 8), ("polished_blackstone_bricks", 24),
            ("cracked_polished_blackstone_bricks", 8), ("deepslate_tiles", 14), ("blackstone", 8), ("basalt", 8)]
FORGE_FLOOR = [("polished_blackstone_bricks", 34), ("deepslate_tiles", 24), ("polished_deepslate", 20), ("cracked_deepslate_tiles", 10),
               ("polished_blackstone", 12)]
BRASS_FLOOR = [("polished_blackstone", 30), ("smooth_basalt", 26), ("deepslate_tiles", 20), ("waxed_cut_copper", 14),
               ("waxed_exposed_cut_copper", 10)]
CANAL_FLOOR = [("smooth_basalt", 30), ("blackstone", 26), ("polished_blackstone", 20), ("basalt", 20), ("magma_block", 4)]
COOL_FLOOR = [("prismarine_bricks", 20), ("dark_prismarine", 14), ("calcite", 26), ("smooth_stone", 20), ("polished_diorite", 20)]
MOLD_FLOOR = [("polished_andesite", 24), ("andesite", 16), ("deepslate_tiles", 20), ("polished_blackstone_bricks", 20), ("gravel", 8),
              ("cobbled_deepslate", 12)]
KENNEL_FLOOR = [("packed_mud", 20), ("mud_bricks", 20), ("coarse_dirt", 14), ("polished_blackstone", 22), ("blackstone", 24)]
STUDY_FLOOR = [("dark_oak_planks", 40), ("spruce_planks", 30), ("polished_deepslate", 30)]
ARENA_FLOOR = [("polished_blackstone_bricks", 30), ("deepslate_tiles", 26), ("smooth_basalt", 20), ("chiseled_deepslate", 6),
               ("cracked_polished_blackstone_bricks", 18)]
WHITE = b11.WHITE

S_FORGE, S_BRASS, S_CANAL, S_COOL, S_MOLD, S_KENNEL, S_STUDY, S_ARENA2, S_WHITE2 = 21, 22, 23, 24, 25, 26, 27, 28, 29
b11.STYLE_TABLE.update({S_FORGE: FORGE_FLOOR, S_BRASS: BRASS_FLOOR, S_CANAL: CANAL_FLOOR, S_COOL: COOL_FLOOR, S_MOLD: MOLD_FLOOR,
                        S_KENNEL: KENNEL_FLOOR, S_STUDY: STUDY_FLOOR, S_ARENA2: ARENA_FLOOR, S_WHITE2: WHITE})

ENTRY = (408, 792)
ENT = (344, 722, 472, 800)          # 鋳造場の門（入口の広場）
CANAL = (300, 560, 520, 712)        # 溶岩の運河の大広間
CANAL_Z = ((600, 612), (664, 676))  # 二本の溶岩の運河（z）
BELT = (48, 600, 300, 792)          # 運搬帯の回廊（西）
COOL = (532, 624, 712, 780)         # 冷却塔（東。休み処）
HAMMER = (372, 412, 444, 560)       # 自動槌の列（北）
MOLDS = (48, 380, 280, 580)         # 鋳型の間（北西）
CAPTAIN = (60, 392, 140, 452)       # 鋳型の騎士長の間（鋳型の間の西の奥）
STUDY = (196, 470, 264, 540)        # 工房長の書斎
KENNEL = (540, 384, 792, 584)       # 番犬の檻（北東）
ALPHA = (704, 396, 790, 468)        # 灼牙の番犬の寝床（強敵の道の奥）
WHITE_W = (40, 120, 260, 360)       # 白い工房（北西の奥。深い所）
SPARK = (604, 150, 792, 360)        # 火花の炉室（北東の奥）
FORGE_W = (226, 250, 316, 350)      # 西の炉
FORGE_E = (500, 250, 590, 350)      # 東の炉
BOND = (330, 236, 486, 412)         # 結びの炉の間
RAMP = (398, 140, 418, 235)         # 大金床への坂
ARENA = (408, 88)                   # 大金床の間のまん中
ARENA_R = 56


def stone_at(table, x, y, z, salt=0):
    return block(R.pick(table, x, y, z, salt))


def forge_thing(index, group):
    return Compound({"id": String("amemaru:floor_thing"), "floor": Int(FLOOR), "index": Int(index), "group": String(group)})


# ================================================================ 2Dの形

def layout(f):
    # 鋳造場の門と、溶岩の運河の大広間
    carve_rect(f, ENT, ceil=14, dome=10, style=S_FORGE)
    carve_rect(f, CANAL, ceil=22, dome=16, style=S_CANAL)
    carve_line(f, [(408, 712), (408, 722)], w=10, style=S_FORGE)        # 門から運河へ
    # 運搬帯の回廊（西。回廊の網）
    for box in ((60, 612, 288, 626), (60, 690, 288, 704), (60, 766, 288, 780)):
        carve_rect(f, box, ceil=10, style=S_BRASS)
    for x in (68, 176, 280):
        carve_rect(f, (x - 8, 612, x + 8, 780), ceil=10, style=S_BRASS)
    carve_line(f, [(344, 752), (288, 752)], w=5, style=S_BRASS)          # 入口から
    carve_line(f, [(288, 640), (300, 640)], w=5, style=S_CANAL)         # 運河の西へ
    # 冷却塔（東。休み処）
    carve_rect(f, COOL, ceil=20, dome=12, style=S_COOL)
    carve_line(f, [(472, 752), (532, 752)], w=5, style=S_FORGE)
    carve_line(f, [(520, 690), (532, 690)], w=5, style=S_CANAL)         # 運河の東へ
    # 自動槌の列（北）
    carve_rect(f, HAMMER, ceil=18, style=S_FORGE)
    # 鋳型の間（北西）と、騎士長の間・書斎
    carve_rect(f, MOLDS, ceil=16, dome=8, style=S_MOLD)
    carve_rect(f, CAPTAIN, ceil=14, dome=6, style=S_FORGE)
    carve_rect(f, STUDY, ceil=10, style=S_STUDY)
    carve_line(f, [(176, 580), (176, 612)], w=5, style=S_MOLD)          # 回廊から
    carve_line(f, [(300, 588), (270, 588), (270, 576)], w=4, style=S_CANAL)   # 運河の北西から
    # 番犬の檻（北東）と、灼牙の番犬の寝床
    carve_rect(f, KENNEL, ceil=16, dome=10, style=S_KENNEL)
    carve_rect(f, ALPHA, ceil=14, dome=8, style=S_KENNEL)
    carve_line(f, [(520, 588), (556, 588), (556, 576)], w=5, style=S_CANAL)   # 運河の北東から
    carve_line(f, [(610, 584), (610, 624)], w=5, style=S_COOL)          # 冷却塔から
    # 白い工房（北西の奥）
    carve_rect(f, (40, 300, 200, 360), ceil=12, dome=8, style=S_WHITE2)
    carve_rect(f, (40, 120, 130, 300), ceil=14, dome=8, style=S_WHITE2)
    carve_disk(f, 196, 210, 56, ceil=12, dome=18, style=S_WHITE2)
    carve_line(f, [(130, 230), (150, 230)], w=5, style=S_WHITE2)
    carve_line(f, [(140, 360), (140, 380)], w=5, style=S_MOLD)          # 鋳型の間から
    carve_line(f, [(200, 330), (226, 330)], w=4, style=S_WHITE2)        # 西の炉へ（西の戸）
    # 火花の炉室（北東の奥）
    carve_rect(f, SPARK, ceil=22, dome=14, style=S_BRASS)
    carve_line(f, [(660, 360), (660, 384)], w=5, style=S_KENNEL)        # 番犬の檻から
    carve_line(f, [(590, 300), (604, 300)], w=4, style=S_BRASS)         # 東の炉へ（東の戸）
    # 炉の部屋と、結びの炉の間（炉の部屋とは、戸口でつなぐ）
    carve_rect(f, FORGE_W, ceil=16, dome=6, style=S_FORGE)
    carve_rect(f, FORGE_E, ceil=16, dome=6, style=S_FORGE)
    carve_rect(f, BOND, ceil=24, dome=14, style=S_FORGE)
    carve_line(f, [(316, 330), (330, 330)], w=4, style=S_FORGE)
    carve_line(f, [(486, 330), (500, 330)], w=4, style=S_FORGE)
    # 大金床への坂と、大金床の間
    carve_rect(f, RAMP, ceil=10, style=S_FORGE)
    carve_disk(f, ARENA[0], ARENA[1], ARENA_R, floor=AF, ceil=28, dome=14, style=S_ARENA2)
    ramp_heights(f)


def ramp_heights(f):
    x0, z0, x1, z1 = RAMP
    for z in range(z0, z1 + 1):
        t = (z1 - z) / float(z1 - z0)
        fl = int(round(G - (G - AF) * min(1.0, max(0.0, (t - 0.12) / 0.76))))
        f.fh[x0:x1 + 1, z] = fl
        f.ch[x0:x1 + 1, z] = fl + 10


# ================================================================ 部品

def pillar(f, x, z, top, mat="polished_blackstone_bricks", cap="chiseled_polished_blackstone"):
    for y in range(G + 1, top):
        f.put(x, y, z, block(mat))
    f.put(x, top, z, block(cap))
    f.reserved[x, z] = True


def belt(f, cells, facing):
    """運搬帯：床の面を、運搬帯のブロックにする（上に乗ると facing の向きへ運ばれる）"""
    for (x, z) in cells:
        f.put(x, int(f.fh[x, z]), z, block("amemaru:conveyor_belt", facing=facing))
        f.reserved[x, z] = True


def belt_strip(f, x0, z0, x1, z1, facing):
    cells = [(x, z) for x in range(min(x0, x1), max(x0, x1) + 1) for z in range(min(z0, z1), max(z0, z1) + 1)]
    belt(f, cells, facing)


def coolant_tank(f, x, z, y=None):
    """冷却材のタンク（右クリックで冷却材の瓶。上に管）"""
    yy = (int(f.fh[x, z]) + 1) if y is None else y
    f.put(x, yy, z, block("amemaru:coolant_tank"))
    f.put(x, yy + 1, z, block("lightning_rod", facing="up", powered=False, waterlogged=False))
    f.reserved[x, z] = True
    return [x, yy, z]


def anvil_big(f, cx, cz, y, length=7, facing_x=True):
    """飾りの大きな金床（黒い石組みと鉄のブロック）"""
    for k in range(-length // 2, length // 2 + 1):
        x, z = (cx + k, cz) if facing_x else (cx, cz + k)
        f.put(x, y + 1, z, block("polished_blackstone_bricks"))
        for w in (-1, 0, 1):
            xx, zz = (x, z + w) if facing_x else (x + w, z)
            f.put(xx, y + 3, zz, block("iron_block") if abs(k) < length // 2 else block("polished_blackstone"))
            f.reserved[xx, zz] = True
        f.put(x, y + 2, z, block("polished_blackstone"))


def hammer_arm(f, x, z, top):
    """自動槌の腕の飾り（天井から鎖で下がる黒い槌）"""
    for y in range(top - 5, top):
        f.put(x, y, z, chain())
    f.put(x, top - 6, z, block("polished_blackstone"))
    f.put(x, top - 7, z, block("iron_block"))


def mold(f, x, z, y=None):
    """鋳型（騎士の形の鋳型。鉄の落とし戸と大釜）"""
    yy = (int(f.fh[x, z]) + 1) if y is None else y
    f.put(x, yy, z, block("cauldron"))
    for dx, dz, facing in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        f.put(x + dx, yy, z + dz, block("iron_trapdoor", facing=facing, half="bottom", open=True, powered=False, waterlogged=False))
        f.reserved[x + dx, z + dz] = True
    f.reserved[x, z] = True


def furnace_block(f, cx, cz, facing):
    """炉の本体（溶鉱炉・黒い石組み・中の溶岩の光）。facing は炉の口の向き"""
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            for y in range(G + 1, G + 6):
                edge = abs(dx) == 2 or abs(dz) == 2
                if edge or y >= G + 4:
                    f.put(cx + dx, y, cz + dz, block("polished_blackstone_bricks") if y < G + 5 else block("blackstone"))
                else:
                    f.put(cx + dx, y, cz + dz, block("magma_block") if y == G + 1 else block("lava", level=0) if y == G + 2 else None)
            f.reserved[cx + dx, cz + dz] = True
    f.put(cx, G + 6, cz, block("blackstone_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False))
    f.put(cx, G + 7, cz, block("blackstone_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False))
    dx, dz = {"north": (0, -2), "south": (0, 2), "east": (2, 0), "west": (-2, 0)}[facing]
    f.put(cx + dx, G + 2, cz + dz, block("blast_furnace", facing=facing, lit=True))
    f.put(cx + dx, G + 3, cz + dz, block("iron_bars", north=dz == 0, south=dz == 0, east=dx == 0, west=dx == 0, waterlogged=False))


def forge_station(f, fid, name, cx, cz, facing, door=None, required=True, needs=None, story="", anvil_at=None, echo=None):
    """双つの炉の台：炉の本体・ふいご（炉の左）・金床（炉の右）。ふいごと金床は7つ離す（ひとりで両方は打てない）。
    anvil_at：金床を別の所に置く（結びの炉は、左の炉にふいご・右の炉に金床）"""
    furnace_block(f, cx, cz, facing)
    ox, oz = {"north": (0, -5), "south": (0, 5), "east": (5, 0), "west": (-5, 0)}[facing]
    sx, sz = {"north": (1, 0), "south": (-1, 0), "east": (0, 1), "west": (0, -1)}[facing]
    bx, bz = cx + ox - sx * 4, cz + oz - sz * 4
    ax, az = (cx + ox + sx * 3, cz + oz + sz * 3) if anvil_at is None else anvil_at
    face_back = {"north": "south", "south": "north", "east": "west", "west": "east"}[facing]
    f.put(bx, G + 1, bz, block("amemaru:forge_bellows", facing=face_back), forge_thing(len(f.forges), fid))
    f.put(ax, G + 1, az, block("amemaru:forge_anvil", facing=face_back), forge_thing(len(f.forges), fid))
    f.reserved[bx, bz] = True
    f.reserved[ax, az] = True
    # 台の下の真鍮の板（立つ所の目印）
    for (px, pz) in ((bx + ox // 5, bz + oz // 5), (ax + ox // 5, az + oz // 5)):
        f.put(px, G, pz, block("waxed_cut_copper"))
    entry = {"id": fid, "name": name, "furnace": [cx, G + 1, cz], "bellows": [bx, G + 1, bz], "anvil": [ax, G + 1, az],
             "required": required}
    if door:
        entry["door"] = door
    if needs:
        entry["needs"] = needs
    if story:
        entry["story"] = story
    if echo:
        entry["echo"] = echo
    f.forges.append(entry)
    return entry


def iron_door(f, x0, z0, x1, z1, y0=None, height=5):
    """鉄格子の戸（双つの炉で開ける）。box を返す"""
    yy = G + 1 if y0 is None else y0
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(yy, yy + height):
                f.put(x, y, z, block("iron_bars", north=x0 == x1, south=x0 == x1, east=z0 == z1, west=z0 == z1, waterlogged=False))
    return {"box": [min(x0, x1), yy, min(z0, z1), max(x0, x1), yy + height - 1, max(z0, z1)], "block": "minecraft:iron_bars"}


def wall_off(f, x0, z0, x1, z1, mat="polished_blackstone_bricks"):
    """歩ける所の一部を、石組みでふさぐ（床から天井まで）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(int(f.fh[x, z]) + 1, int(f.ch[x, z])):
                f.put(x, y, z, block(mat))
            f.reserved[x, z] = True


def lava_canal(f, x0, z0, x1, z1, depth=3):
    b11.lava_pool(f, x0, z0, x1, z1, depth=depth)


def bridge(f, x0, z0, x1, z1, mat="polished_blackstone_bricks", rail="blackstone_wall"):
    """溶岩の上の橋（床の高さ G。両わきに低い塀）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.put(x, G, z, block(mat))
            for y in range(G - 2, G):
                f.put(x, y, z, block("blackstone"))
            if x in (x0, x1) and (x1 - x0) < (z1 - z0) or z in (z0, z1) and (z1 - z0) < (x1 - x0):
                f.put(x, G + 1, z, block(rail, up=True, north="none", south="none", east="none", west="none", waterlogged=False))
            f.reserved[x, z] = True


# ================================================================ 区画

def entrance(f):
    x0, z0, x1, z1 = ENT
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["12階", "溶岩の工房", "", "槌の音を聞け"])
    # 門（北の大きな黒い石組みの口と、真鍮の梁）
    for x in range(396, 421):
        for y in range(G + 1, G + 14):
            if x in (396, 397, 419, 420) or y >= G + 12:
                f.put(x, y, 724, block("polished_blackstone_bricks") if y < G + 12 else block("waxed_cut_copper"))
    for x in range(398, 419):
        for y in range(G + 1, G + 12):
            f.put(x, y, 724, None)
    wall_sign(f, 408, G + 11, 725, "south", ["溶岩の運河", "", "工房の本館へ", ""])
    for (lx, lz) in ((360, 760), (456, 760), (380, 788), (436, 788), (360, 732), (456, 732)):
        pillar(f, lx, lz, G + 7)
        f.put(lx, G + 6, lz + 1, lantern(hanging=True))
    # 練習の炉（東の小部屋。ひとりでもふたりでも。鍛えると、物置の戸が開く）
    furnace_room = (440, 728, 470, 750)
    for x in range(furnace_room[0], furnace_room[2] + 1):
        for z in range(furnace_room[1], furnace_room[3] + 1):
            f.put(x, G, z, stone_at(BRASS_FLOOR, x, 0, z, 5))
    door = iron_door(f, 466, 754, 470, 754, height=4)
    forge_station(f, "practice", "練習の炉", 455, 734, "south", door=door, required=False)
    wall_sign(f, 455, G + 4, 740, "south", ["練習の炉", "ふいごと金床を", "拍に合わせて", "右クリック"])
    # 物置（戸の南。まわりを石組みの壁で囲う）
    wall_off(f, 463, 754, 465, 754)
    wall_off(f, 471, 754, 472, 754)
    wall_off(f, 463, 755, 463, 763)
    wall_off(f, 464, 763, 472, 763)
    wall_off(f, 473, 755, 473, 763)        # 東の壁（冷却塔への通路の幅が、物置の東まで届くので）
    for x in range(464, 473):
        for z in range(755, 763):
            for y in range(G + 1, G + 5):
                f.put(x, y, z, None)
            f.put(x, G, z, block("dark_oak_planks"))
            f.reserved[x, z] = True
    i = chest(f, 468, G + 1, 760, "north")
    f.chest_loot[i] = CHEST_LOOT
    f.put(465, G + 1, 760, block("barrel", facing="up", open=False))
    i = chest(f, cx - 11, G + 1, cz - 2, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=5)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 16, z1]})


def canal(f):
    x0, z0, x1, z1 = CANAL
    for (za, zb) in CANAL_Z:
        lava_canal(f, x0 + 1, za, x1 - 1, zb, depth=4)
        # 橋（まん中の大橋は運搬帯で北へ運ぶ。西と東の細い橋は歩く）
        bridge(f, 396, za - 1, 420, zb + 1)
        belt_strip(f, 402, za - 1, 414, zb + 1, "north")
        bridge(f, 320, za - 1, 326, zb + 1)
        bridge(f, 490, za - 1, 496, zb + 1)
    for (px, pz) in ((340, 580), (476, 580), (340, 700), (476, 700), (360, 640), (456, 640)):
        pillar(f, px, pz, G + 14)
        f.put(px, G + 13, pz + 1, lantern(hanging=True))
    i = chest(f, 312, G + 1, 640, "east")
    f.chest_loot[i] = CHEST_LOOT
    coolant_tank(f, 470, 650)
    f.heat_zones.append({"id": "canal", "name": "溶岩の運河", "box": [x0, G - 6, z0, x1, G + 24, z1], "rate": 2.2})
    light_grid(f, x0, z0, x1, z1, step=9, level=11, above=6)
    # 石板は、どの階も「彫りの石」（chiseled_stone_bricks）。近づくと読める石の目じるし（12月1日：黒石の彫り石から直した）
    f.route["heat_tablet"] = (420, G + 1, 712)
    f.put(420, G + 1, 712, block("chiseled_stone_bricks"))
    sign(f, 420, G + 1, 714, 0, ["工房の心得", "", "近づくと読める", ""])
    f.story_zones.append({"id": "canal", "box": [x0, G - 4, z0, x1, G + 20, z1]})


def belts(f):
    """運搬帯の回廊：外回りは一方通行（入口 → 北の鋳型の間へ運ぶ）。中の近道は南へ戻る（逆には歩けない）"""
    # 入口からの通路（西へ運ぶ）
    belt_strip(f, 290, 750, 336, 754, "west")
    # 南の回廊（西へ）→ 西の縦の回廊（北へ）→ 北の回廊（東へ）→ 鋳型の間への口（x176 を北へ）
    belt_strip(f, 70, 770, 274, 776, "west")
    belt_strip(f, 64, 630, 72, 776, "north")
    belt_strip(f, 64, 616, 172, 622, "east")
    belt_strip(f, 172, 584, 180, 622, "north")
    # 近道（東の縦の回廊。北の回廊から入口の通路へ、南へ戻る。幅いっぱいの運搬帯なので、逆には歩けない。
    # まん中の東西の回廊を横切る所だけは、ふつうの床）
    belt_strip(f, 272, 628, 288, 688, "south")
    belt_strip(f, 272, 706, 288, 746, "south")
    for (px, pz) in ((176, 660), (176, 730), (120, 698), (230, 698)):
        pillar(f, px, pz, G + 9)
    i = chest(f, 110, G + 1, 694, "south")
    f.chest_loot[i] = CHEST_LOOT
    i = chest(f, 240, G + 1, 700, "north")
    f.chest_loot[i] = CHEST_LOOT
    f.route["belt_tablet"] = (296, G + 1, 744)
    f.put(296, G + 1, 744, block("chiseled_stone_bricks"))
    sign(f, 296, G + 1, 742, 8, ["運搬帯の注意書き", "", "近づくと読める", ""])
    light_grid(f, *BELT, step=8, level=11, above=5)
    f.story_zones.append({"id": "belts", "box": [BELT[0], G, BELT[1], BELT[2], G + 12, BELT[3]]})


def cooling(f):
    x0, z0, x1, z1 = COOL
    cx, cz = 610, 700
    # 冷たい水盤（休み処。熱が早く冷える）と、冷却材のタンク
    for x in range(cx - 6, cx + 7):
        for z in range(cz - 6, cz + 7):
            d = math.hypot(x - cx, z - cz)
            if d <= 4.8:
                f.put(x, G, z, block("water", level=0))
                f.put(x, G - 1, z, block("prismarine_bricks"))
            elif d <= 6.2:
                f.put(x, G, z, block("dark_prismarine"))
                f.put(x, G + 1, z, block("prismarine_brick_slab", type="bottom", waterlogged=False))
            f.reserved[x, z] = True
    f.put(cx, G - 1, cz, block("sea_lantern"))
    f.cool_spots.append({"id": "cool_basin", "name": "冷却塔の水盤", "pos": [cx, G + 1, cz], "radius": 8.0, "rate": 16.0})
    f.route["cool_rest"] = (cx, G + 1, cz)
    # 塔の中の管（冷却材が流れる。飾り）
    for (px, pz) in ((560, 650), (660, 650), (560, 760), (660, 760)):
        for y in range(G + 1, G + 18):
            f.put(px, y, pz, block("waxed_oxidized_copper") if y % 4 else block("waxed_weathered_cut_copper"))
        f.reserved[px, pz] = True
    for (tx, tz) in ((580, 670), (640, 670), (580, 730), (640, 730)):
        coolant_tank(f, tx, tz)
    for (bx, bz, facing) in ((596, 714, "north"), (624, 714, "north"), (596, 686, "south"), (624, 686, "south")):
        f.put(bx, G + 1, bz, stairs("spruce", facing))
    campfire(f, 652, G + 1, 700)
    f.route["cool_fire"] = (652, G + 1, 700)
    # 冷却塔の守り（防衛のできごと）の祭壇：冷却材の管の継ぎ目（青緑の銅）と、青い灯。右クリックで始まる（12月1日：置き忘れていた）
    f.route["cool_altar"] = (560, G + 1, 700)
    f.put(560, G + 1, 700, block("waxed_oxidized_cut_copper"))
    f.put(560, G + 2, 700, block("soul_lantern", hanging=False, waterlogged=False))
    f.reserved[560, 700] = True
    f.put(591, G + 1, 700, block("polished_blackstone_bricks"))
    f.put(591, G + 2, 700, block("polished_blackstone_bricks"))
    f.reserved[591, 700] = True
    wall_sign(f, 590, G + 2, 700, "west", ["冷却塔", "", "水盤のそばで", "熱が早く冷える"])
    waypoint(f, "cool", "冷却塔の灯", 610, G + 1, 718, 0)
    f.reserved[610, 718] = True
    # 冷却材の練習の的（タンクの瓶を投げると、湯気が立つ）
    f.route["cool_tablet"] = (630, G + 1, 744)
    f.put(630, G + 1, 744, block("chiseled_stone_bricks"))
    sign(f, 630, G + 1, 742, 8, ["冷却材の使い方", "", "近づくと読める", ""])
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=5)
    f.story_zones.append({"id": "cool", "box": [x0, G, z0, x1, G + 20, z1]})


def hammers(f):
    """自動槌の列：両わきの柱の槌が、拍に合わせて通り道を打つ（自動槌は湧く所で置く）"""
    x0, z0, x1, z1 = HAMMER
    for z in range(z0 + 8, z1 - 4, 12):
        for x in (x0 + 4, x1 - 4):
            hammer_arm(f, x, z, int(f.ch[x, z]))
            anvil_big(f, x, z, G, length=3, facing_x=False)
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            if (z - z0) % 6 == 0:
                pillar(f, x, z, G + 16)
    coolant_tank(f, 408, 548)
    f.heat_zones.append({"id": "hammers", "name": "自動槌の列", "box": [x0, G - 2, z0, x1, G + 20, z1], "rate": 1.2})
    light_grid(f, x0, z0, x1, z1, step=8, level=11, above=6)
    f.story_zones.append({"id": "hammers", "box": [x0, G, z0, x1, G + 18, z1]})


def molds(f):
    x0, z0, x1, z1 = MOLDS
    for x in range(150, 272, 12):
        for z in (404, 428, 452, 476, 500):
            if STUDY[0] - 3 <= x <= STUDY[2] + 3 and z >= STUDY[1] - 3:
                continue
            mold(f, x, z)
    for (px, pz) in ((150, 392), (150, 560), (270, 392), (270, 560), (110, 520)):
        pillar(f, px, pz, G + 15)
        f.put(px, G + 14, pz + 1, lantern(hanging=True))
    # 鋳型の騎士長の間（西の奥。鋳型の祭壇）
    cx, cz = 100, 422
    for (mx, mz) in ((84, 408), (116, 408), (84, 436), (116, 436)):
        mold(f, mx, mz)
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 2, cz + 3):
            f.put(x, G + 1, z, block("polished_blackstone_bricks"))
            f.reserved[x, z] = True
    f.put(cx, G + 2, cz, block("anvil", facing="east"))
    i = chest(f, 70, G + 1, 446, "east", "captain")
    f.chest_loot[i] = CHEST_LOOT
    f.guardians.append({"id": "captain", "enemy": "amemaru:mold_knight", "variant": "amemaru:mold_knight_captain",
                        "pos": [cx + 0.5, G + 1, cz + 7.5], "respawn_seconds": 300, "activation": 26, "pillar": -1})
    i = chest(f, 260, G + 1, 566, "north")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=6)
    f.story_zones.append({"id": "molds", "box": [x0, G, z0, x1, G + 16, z1]})


def study(f):
    """工房長の書斎（古代記録「工房長の手記」の石板。本棚と設計図の台）"""
    x0, z0, x1, z1 = STUDY
    for x in range(x0, x1 + 1):
        for y in range(G + 1, G + 6):
            for z in (z0, z1):
                if f.play[x, z] and not f.reserved[x, z]:
                    f.put(x, y, z, block("bookshelf"))
    for z in range(z0, z1 + 1):
        for y in range(G + 1, G + 6):
            if f.play[x1, z] and not f.reserved[x1, z] and not (500 <= z <= 510):
                f.put(x1, y, z, block("bookshelf"))
    for (tx, tz) in ((214, 490), (234, 490), (214, 516), (234, 516)):
        f.put(tx, G + 1, tz, block("cartography_table"))
        f.put(tx + 1, G + 1, tz, block("lectern", facing="south", has_book=False, powered=False))
    f.put(246, G + 1, 504, block("chiseled_bookshelf", facing="west", slot_0_occupied=True, slot_1_occupied=True,
                                 slot_2_occupied=False, slot_3_occupied=True, slot_4_occupied=False, slot_5_occupied=True))
    f.route["record"] = (226, G + 1, 528)
    f.put(226, G + 1, 528, block("chiseled_stone_bricks"))
    sign(f, 226, G + 1, 526, 8, ["工房長の手記", "", "近づくと読める", ""])
    i = chest(f, 256, G + 1, 534, "west")
    f.chest_loot[i] = CHEST_LOOT
    for (lx, lz) in ((206, 480), (254, 480), (206, 530)):
        f.put(lx, G + 1, lz, block("lantern", hanging=False, waterlogged=False))
    f.story_zones.append({"id": "study", "box": [x0, G, z0, x1, G + 10, z1]})


def kennel(f):
    x0, z0, x1, z1 = KENNEL
    # 檻（鉄格子の囲い。戸は開いている）
    for (kx, kz) in ((570, 410), (570, 470), (570, 530), (650, 520), (730, 540)):
        for dx in range(-6, 7):
            for dz in range(-5, 6):
                if abs(dx) == 6 or abs(dz) == 5:
                    if dz == 5 and abs(dx) <= 1:
                        continue
                    for y in range(G + 1, G + 4):
                        f.put(kx + dx, y, kz + dz, block("iron_bars", north=abs(dx) == 6, south=abs(dx) == 6, east=abs(dz) == 5,
                                                         west=abs(dz) == 5, waterlogged=False))
                    f.reserved[kx + dx, kz + dz] = True
        f.put(kx, G + 1, kz, block("brown_carpet"))
    # 灼牙の番犬の寝床（強敵の道の奥。北東のはし）
    ax, az = 748, 430
    for x in range(ax - 5, ax + 6):
        for z in range(az - 4, az + 5):
            if math.hypot(x - ax, (z - az) * 1.2) <= 4.6:
                f.put(x, G, z, block("magma_block") if (x + z) % 3 == 0 else block("blackstone"))
                f.reserved[x, z] = True
    i = chest(f, 778, G + 1, 404, "west", "alpha")
    f.chest_loot[i] = CHEST_LOOT
    f.guardians.append({"id": "alpha", "enemy": "amemaru:forge_hound", "variant": "amemaru:forge_hound_alpha",
                        "pos": [ax + 0.5, G + 1, az + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    # 強敵の道（細い通路。両わきの檻から番犬）
    for z in range(470, 482):
        for x in (690, 700):
            for y in range(G + 1, G + 4):
                f.put(x, y, z, block("iron_bars", north=True, south=True, east=False, west=False, waterlogged=False))
    i = chest(f, 560, G + 1, 572, "north")
    f.chest_loot[i] = CHEST_LOOT
    f.heat_zones.append({"id": "kennel_lair", "name": "灼牙の番犬の寝床", "box": [ALPHA[0], G - 2, ALPHA[1], ALPHA[2], G + 16, ALPHA[3]],
                         "rate": 1.8})
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=6)
    f.story_zones.append({"id": "kennel", "box": [x0, G, z0, x1, G + 16, z1]})


def white_workshop(f):
    """白い工房（ロストの侵食：目的を忘れて動き続ける機械。深い所。隠し部屋）"""
    x0, z0, x1, z1 = WHITE_W
    for (mx, mz) in ((176, 190), (226, 240), (165, 245), (90, 170), (180, 330), (120, 330)):
        hammer_arm(f, mx, mz, int(f.ch[mx, mz]))
        anvil_big(f, mx, mz, G, length=3)
    for x in range(156, 236, 8):
        belt(f, [(x, 210), (x + 1, 210), (x + 2, 210), (x + 3, 210)], "east")
    # 隠し部屋（西の白い壁の割れ目の奥。白い粉の床）
    b11.carve_rect_late(f, (22, 198, 34, 214), floor=G, ceil=6, style=S_WHITE2)
    for z in range(205, 208):
        for y in range(G + 1, G + 3):
            for x in range(35, 40):
                f.put(x, y, z, None)
    f.put(37, G + 3, 206, block("cobweb"))
    i = chest(f, 26, G + 1, 206, "east")
    f.chest_loot[i] = DEEP_LOOT
    i = chest(f, 210, G + 1, 168, "south")
    f.chest_loot[i] = DEEP_LOOT
    light_grid(f, x0, z0, x1, z1, step=10, level=8, above=6)
    f.story_zones.append({"id": "white", "box": [x0, G, z0, x1, G + 16, z1]})


def spark_room(f):
    x0, z0, x1, z1 = SPARK
    for (fx, fz) in ((636, 200), (720, 200), (680, 290), (752, 300)):
        furnace_block(f, fx, fz, "south")
    i = chest(f, 780, G + 1, 168, "west")
    f.chest_loot[i] = CHEST_LOOT
    f.heat_zones.append({"id": "spark", "name": "火花の炉室", "box": [x0, G - 2, z0, x1, G + 24, z1], "rate": 1.6})
    light_grid(f, x0, z0, x1, z1, step=9, level=11, above=6)
    f.story_zones.append({"id": "spark", "box": [x0, G, z0, x1, G + 22, z1]})


def forge_rooms(f):
    """西の炉・東の炉（鍛えた鍵で、結びの炉の間の北の大扉の錠が一つずつ開く）と、結びの炉の間"""
    gate = iron_door(f, 398, 236, 418, 236, height=9)
    forge_station(f, "west", "西の炉", 271, 290, "south", required=True)
    forge_station(f, "east", "東の炉", 545, 290, "south", required=True)
    f.forge_gates.append({"id": "great", "name": "結びの炉の間の大扉", "door": gate, "needs": ["west", "east"]})
    for (fx0, fz0, fx1, fz1) in (FORGE_W, FORGE_E):
        light_grid(f, fx0, fz0, fx1, fz1, step=8, level=12, above=6)
        f.heat_zones.append({"id": "forge_%d" % fx0, "name": "炉の部屋", "box": [fx0, G - 2, fz0, fx1, G + 18, fz1], "rate": 1.0})
    # 結びの炉（まん中。二つの炉が並ぶ。エミルの残響がいる。鍛えると、エミルの金槌が残る）
    furnace_block(f, 420, 300, "south")
    # エミルの残響：右の炉の金床の東どなりに立ち、金床に向かって、同じ動き（槌と彫刻刀）をくり返す（ForgeService が置く）
    forge_station(f, "bond", "結びの炉", 396, 300, "south", required=False, story="emil", anvil_at=(420, 305),
                  echo={"npc": "amemaru:echo_emil", "pos": [422.0, G + 1, 305.5], "yaw": 90.0})
    f.reserved[422, 305] = True
    f.route["bond_anvil"] = (408, G + 1, 312)
    anvil_big(f, 408, 320, G, length=5)
    f.story_zones.append({"id": "bond", "box": [BOND[0], G, BOND[1], BOND[2], G + 24, BOND[3]]})
    # 結びの炉のそば（エミルの残響に出会う・ドランが再会する。場面がよく見える近さ）
    f.story_zones.append({"id": "bond_forge", "box": [384, G, 292, 440, G + 12, 324]})
    f.story_zones.append({"id": "forge_w", "box": [FORGE_W[0], G, FORGE_W[1], FORGE_W[2], G + 16, FORGE_W[3]]})
    f.story_zones.append({"id": "forge_e", "box": [FORGE_E[0], G, FORGE_E[1], FORGE_E[2], G + 16, FORGE_E[3]]})
    # 結びの炉の間の詰所（中継の灯・青い魂のたき火）
    waypoint(f, "bond", "結びの炉の間の灯", 360, G + 1, 396, 0)
    f.put(372, G + 1, 396, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["bond_rest"] = (372, G + 1, 396)
    f.reserved[360, 396] = True
    f.route["forge_tablet"] = (446, G + 1, 396)
    f.put(446, G + 1, 396, block("chiseled_stone_bricks"))
    sign(f, 446, G + 1, 398, 0, ["双つの炉の掟", "", "近づくと読める", ""])
    i = chest(f, 470, G + 1, 404, "west")
    f.chest_loot[i] = "amemaru:chests/floor12_choice_medicine"
    f.chest_choice[i] = "bond"
    i = chest(f, 470, G + 1, 398, "west")
    f.chest_loot[i] = "amemaru:chests/floor12_choice_tools"
    f.chest_choice[i] = "bond"
    for (px, pz) in ((346, 250), (470, 250), (346, 380), (470, 380)):
        pillar(f, px, pz, G + 20)
        f.put(px, G + 19, pz + 1, lantern(hanging=True))
    light_grid(f, *BOND, step=9, level=12, above=7)


def ramp(f):
    x0, z0, x1, z1 = RAMP
    light_grid(f, x0, z0, x1, z1, step=6, level=11, above=4)
    f.put(400, G + 1, 224, block("chiseled_stone_bricks"))
    f.route["boss_tablet"] = (400, G + 1, 224)
    sign(f, 400, G + 1, 222, 0, ["大金床の記録板", "", "近づくと読める", ""])
    zs = 146
    for x in range(x0, x1 + 1):
        for y in range(AF + 1, AF + 9):
            f.put(x, y, zs, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, zs))
    sign(f, x0 + 2, AF + 1, zs + 3, 8, ["大金床の間", "", "炉心の巨人が", "眠っている"])


def arena(f):
    """大金床の間：まん中の大金床・四つの冷却材のタンク（角）・東と西の冷却の弁・北の双つの炉（炉の暴走）・ふちを回る運搬帯"""
    cx, cz = ARENA
    top = AF + 2
    anvil_big(f, cx, cz + 18, AF, length=9)
    tanks = []
    for (tx, tz) in ((378, 58), (438, 58), (438, 118), (378, 118)):
        for x in range(tx - 1, tx + 2):
            for z in range(tz - 1, tz + 2):
                f.put(x, AF, z, block("dark_prismarine"))
        tanks.append(coolant_tank(f, tx, tz, y=AF + 1))
    valves = []
    for (vx, vz) in ((358, 88), (458, 88)):
        for x in range(vx - 2, vx + 3):
            for z in range(vz - 2, vz + 3):
                for y in range(AF + 1, top + 1):
                    f.put(x, y, z, block("waxed_cut_copper") if y == top else block("polished_blackstone"))
                f.reserved[x, z] = True
        f.put(vx, top + 1, vz, block("amemaru:coolant_valve", facing="north"))
        valves.append([vx, top + 1, vz])
        # 12月5日：台は高さ2で、上がれず弁に触れなかった。北の側に、1段の踏み台（幅3）を足す（東と西の側は、
        # ふちを回る運搬帯がすぐそばを通るので、ふさがない）
        for x in range(vx - 1, vx + 2):
            f.put(x, AF + 1, vz - 3, block("polished_blackstone"))
            f.reserved[x, vz - 3] = True
    furnaces = []
    for (fx, fz) in ((384, 46), (432, 46)):
        for dx in range(-3, 4):
            for dz in range(-2, 3):
                for y in range(AF + 1, AF + 7):
                    edge = abs(dx) == 3 or abs(dz) == 2
                    f.put(fx + dx, y, fz + dz, block("polished_blackstone_bricks") if edge or y >= AF + 5 else
                          block("magma_block") if y == AF + 1 else block("lava", level=0) if y == AF + 2 else None)
                f.reserved[fx + dx, fz + dz] = True
        f.put(fx, AF + 3, fz + 2, block("iron_bars", north=False, south=False, east=True, west=True, waterlogged=False))
        furnaces.append([fx, AF + 1, fz + 4])
    # 出口の円と次の階への円の台（北の壁の前の高い段。運搬帯より先に置く）
    for x in range(392, 426):
        for z in range(34, 42):
            if f.play[x, z]:
                for yy in range(AF + 1, top + 1):
                    f.put(x, yy, z, block("polished_blackstone_bricks") if yy == top else block("blackstone"))
                f.reserved[x, z] = True
    # ふちを回る運搬帯（時計回り。半径 46〜48）
    ring = []
    for k in range(0, 360, 2):
        a = math.radians(k)
        for r in (46, 47, 48):
            x = int(round(cx + math.cos(a) * r))
            z = int(round(cz + math.sin(a) * r))
            if not f.play[x, z] or f.reserved[x, z]:
                continue
            tx, tz = -math.sin(a), math.cos(a)
            facing = ("east" if tx > 0 else "west") if abs(tx) > abs(tz) else ("south" if tz > 0 else "north")
            f.put(x, AF, z, block("amemaru:conveyor_belt", facing=facing))
            f.reserved[x, z] = True
            ring.append([x, AF + 1, z])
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
    for k in range(16):
        a = k * math.pi / 8
        lx = int(round(cx + math.cos(a) * (ARENA_R - 3)))
        lz = int(round(cz + math.sin(a) * (ARENA_R - 3)))
        if not f.play[lx, lz] or f.reserved[lx, lz]:
            continue
        for yy in range(AF + 1, AF + 8):
            f.put(lx, yy, lz, block("polished_basalt", axis="y"))
        f.put(lx, AF + 8, lz, block("shroomlight"))
        f.reserved[lx, lz] = True
    light_grid(f, cx - ARENA_R, cz - ARENA_R, cx + ARENA_R, cz + ARENA_R, step=8, level=13, above=8)
    f.boss_marks = {
        "center": [[cx, AF + 1, cz]],
        "anvil": [[cx, AF + 1, cz + 18]],
        "tanks": tanks,
        "valves": valves,
        "furnaces": furnaces,
        "ring": ring[::6],
    }
    f.heat_zones.append({"id": "arena", "name": "大金床の間", "box": [cx - ARENA_R, AF - 2, cz - ARENA_R, cx + ARENA_R, AF + 40,
                                                                   cz + ARENA_R], "rate": 1.6, "arena": True})
    for (tx, _, tz) in tanks:
        f.cool_spots.append({"id": "tank_%d_%d" % (tx, tz), "name": "冷却材のタンクのそば", "pos": [tx, AF + 1, tz], "radius": 3.0,
                             "rate": 10.0, "arena": True})
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, AF, cz - ARENA_R, cx + ARENA_R, AF + 30, cz + ARENA_R]})


# ================================================================ 敵の出る所

# (id, 敵, x, y, z, 半径, 最大, 湧きなおし秒, (組の最小, 最大), 近づく距離)
SPAWNS = [
    # 入口と運河
    ("ent_sprites", "spark_sprite", 400, G + 1, 740, 10, 2, 90, (1, 2), 28),
    ("canal_slimes_s", "molten_slime", 360, G + 1, 700, 14, 3, 90, (1, 2), 32),
    ("canal_slimes_n", "molten_slime", 460, G + 1, 580, 14, 3, 90, (1, 2), 32),
    ("canal_sprites", "spark_sprite", 408, G + 1, 640, 16, 4, 80, (2, 3), 34),
    ("canal_hounds", "forge_hound", 340, G + 1, 586, 10, 2, 100, (1, 2), 32),
    # 運搬帯の回廊
    ("belt_slimes_w", "molten_slime", 68, G + 1, 700, 8, 2, 90, (1, 1), 28),
    ("belt_slimes_n", "molten_slime", 120, G + 1, 619, 8, 2, 90, (1, 2), 28),
    ("belt_sprites", "spark_sprite", 176, G + 1, 700, 12, 3, 80, (2, 3), 30),
    ("belt_knights", "mold_knight", 230, G + 1, 773, 8, 2, 110, (1, 1), 30),
    # 冷却塔（休み処のまわりは少ない）
    ("cool_sprites", "spark_sprite", 680, G + 1, 760, 10, 2, 120, (1, 2), 26),
    # 自動槌の列（自動槌は動かない。両わきに並ぶ）
    # 自動槌は動かない。湧く所の半径は、定義の決まりの最小の 1（0 は読めない。12月1日）
    ("hammer_1w", "auto_hammer", 380, G + 1, 428, 1, 1, 160, (1, 1), 30),
    ("hammer_1e", "auto_hammer", 436, G + 1, 440, 1, 1, 160, (1, 1), 30),
    ("hammer_2w", "auto_hammer", 380, G + 1, 464, 1, 1, 160, (1, 1), 30),
    ("hammer_2e", "auto_hammer", 436, G + 1, 476, 1, 1, 160, (1, 1), 30),
    ("hammer_3w", "auto_hammer", 380, G + 1, 500, 1, 1, 160, (1, 1), 30),
    ("hammer_3e", "auto_hammer", 436, G + 1, 512, 1, 1, 160, (1, 1), 30),
    ("hammer_4w", "auto_hammer", 380, G + 1, 536, 1, 1, 160, (1, 1), 30),
    ("hammer_sprites", "spark_sprite", 408, G + 1, 480, 10, 3, 80, (2, 2), 30),
    # 鋳型の間
    ("mold_knights_e", "mold_knight", 220, G + 1, 420, 18, 3, 100, (1, 2), 34),
    ("mold_knights_s", "mold_knight", 200, G + 1, 556, 14, 2, 100, (1, 1), 32),
    ("mold_slimes", "molten_slime", 120, G + 1, 500, 14, 3, 90, (1, 2), 30),
    ("mold_hammers", "auto_hammer", 180, G + 1, 466, 1, 1, 160, (1, 1), 28),
    # 番犬の檻
    ("kennel_hounds_w", "forge_hound", 600, G + 1, 450, 18, 3, 90, (2, 2), 36),
    ("kennel_hounds_e", "forge_hound", 690, G + 1, 530, 16, 3, 90, (1, 2), 34),
    ("kennel_hounds_path", "forge_hound", 695, G + 1, 490, 6, 2, 100, (2, 2), 30),
    ("kennel_sprites", "spark_sprite", 760, G + 1, 560, 12, 2, 90, (1, 2), 30),
    ("kennel_knights", "mold_knight", 620, G + 1, 400, 10, 2, 110, (1, 1), 30),
    # 白い工房（深い所。強い組）
    ("white_knights_s", "mold_knight", 170, G + 1, 330, 20, 3, 90, (2, 2), 38),
    ("white_hammers_a", "auto_hammer", 186, G + 1, 196, 1, 1, 140, (1, 1), 30),
    ("white_hammers_b", "auto_hammer", 224, G + 1, 226, 1, 1, 140, (1, 1), 30),
    ("white_slimes", "molten_slime", 90, G + 1, 220, 18, 4, 80, (2, 3), 36),
    ("white_hounds", "forge_hound", 210, G + 1, 200, 26, 4, 90, (2, 3), 40),
    ("white_sprites", "spark_sprite", 250, G + 1, 260, 18, 3, 80, (2, 3), 34),
    # 火花の炉室
    ("spark_sprites_w", "spark_sprite", 640, G + 1, 250, 22, 5, 70, (3, 4), 40),
    ("spark_sprites_e", "spark_sprite", 750, G + 1, 250, 22, 5, 70, (3, 4), 40),
    ("spark_slimes", "molten_slime", 660, G + 1, 220, 18, 3, 90, (1, 2), 34),
    ("spark_hounds", "forge_hound", 700, G + 1, 330, 14, 2, 90, (1, 2), 32),
    # 炉の部屋と結びの炉の間
    ("forge_w_knights", "mold_knight", 260, G + 1, 330, 10, 2, 110, (1, 1), 30),
    ("forge_e_knights", "mold_knight", 556, G + 1, 330, 10, 2, 110, (1, 1), 30),
    ("bond_sprites", "spark_sprite", 450, G + 1, 260, 12, 2, 100, (1, 2), 30),
]

DAILY = {
    "canal_sprites": [{}, {"center": (380, 690)}, {"center": (440, 586), "group": [3, 3]}],
    "belt_sprites": [{}, {"center": (120, 773)}, {"center": (68, 650), "group": [3, 3]}],
    "mold_knights_e": [{}, {"center": (250, 452)}, {"center": (190, 404), "group": [2, 2]}],
    "kennel_hounds_w": [{}, {"center": (640, 420)}, {"center": (580, 540), "group": [3, 3]}],
    "white_hounds": [{}, {"center": (226, 180)}, {"center": (170, 240), "group": [3, 3]}],
    "spark_sprites_w": [{}, {"center": (630, 330)}, {"center": (640, 170), "group": [4, 4]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if not f.play[x, z]:
            raise SystemExit("湧く所が歩ける所の外：%s %s" % (id_, (x, z)))
        yy = int(f.fh[x, z]) + 1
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


# ================================================================ 道中（休み処・石板・追跡・防衛・群れが散る）

HEAT_TEXT = ("工房の床の下は、溶岩の海だ。運河のそばでは、体に熱がたまる。熱がたまるほど、足が重くなる。冷却塔の水盤で休むか、"
             "冷却材の瓶を仲間に浴びせて冷やし合え。氷の魔法も、まわりごと冷やす")
BELT_TEXT = ("運搬帯は、一方へしか運ばない。外回りは、北の鋳型の間へ。まん中の近道は、入口へ戻る道で、逆には歩けない。"
             "運ばれながらでも、戦える")
COOL_TEXT = ("冷却材のタンクを右クリックすると、冷却材の瓶が出る。瓶は、右クリックで投げる。当たった所のまわりの熱が冷め、"
             "熱い鎧はしばらく冷える。タンクは三本まで。少し待つと、また満ちる")
FORGE_TEXT = ("双つの炉の掟。炉は、ふたりで打つ。炉の光が脈を打つ拍に合わせ、ひとりはふいごを、ひとりは金床を、同じ拍で右クリックせよ。"
              "八つの拍がそろえば、鍵が鍛え上がる。拍を外せば、鍵は冷める。工房の職人（生産職）は、拍の幅が広い。"
              "\nひとりで来たときは、古い自動のふいごが動く。金床だけを、拍に合わせて打て。西の炉と東の炉の鍵がそろえば、北の大扉が開く")
BOSS_TEXT = ("炉心の巨人は、燃える鎧に守られている。冷却材の瓶を、赤く光る鎧に当てて冷やせ。すべての鎧が冷えると、胸の炉心が開く。"
             "炉心は、ふたりが同じ瞬間に打たなければ割れない（双打）。\n大金床が律動を刻むときは、波の拍を見て輪の外へ。"
             "タンクが空になったら、東と西の冷却の弁を、それぞれ誰かが押さえて満たせ。炉が暴走したら、ふた組の双打で炉心を止めよ")
# 古代記録「工房長の手記」（records/f12_forgemaster.json の2枚と同じ文。石板を読むと、記録帳に残る）
RECORD_TEXT = ("二人の職人の糸を響き合わせて打つ。これを「結びの鍛造」と名づける。一人では、決して届かない硬さに届く。"
               "\n工房は、剣を打つ所になった。結びの鍛造は、もう二人の名を刻まない。")


def route_json(f):
    cx, cy, cz = f.route["cool_fire"]
    bx, by, bz = f.route["bond_rest"]
    return {
        "rest_spots": [{"id": "cool", "name": "冷却塔", "pos": [cx, cy, cz], "radius": 8.0},
                       {"id": "bond", "name": "結びの炉の間の詰所", "pos": [bx, by, bz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["heat_tablet"]), "title": "工房の心得", "text": HEAT_TEXT},
            {"pos": list(f.route["belt_tablet"]), "title": "運搬帯の注意書き", "text": BELT_TEXT},
            {"pos": list(f.route["cool_tablet"]), "title": "冷却材の使い方", "text": COOL_TEXT},
            {"pos": list(f.route["forge_tablet"]), "title": "双つの炉の掟", "text": FORGE_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "大金床の記録板", "text": BOSS_TEXT},
            {"pos": list(f.route["record"]), "title": "工房長の手記", "text": RECORD_TEXT},
        ],
        "chases": [{
            "id": "ingot_hound", "name": "鍛鉄の地金をくわえた炉の番犬", "enemy": "amemaru:forge_hound",
            "variant": "amemaru:forge_hound_carrier", "spots": [[600, G + 1, 440], [640, G + 1, 560], [720, G + 1, 520]],
            "den": [610, G + 1, 404], "activation": 44, "notice": 12, "respawn_seconds": 240, "exp": 220,
            "items": [{"item": "amemaru:forged_ingot", "count": 3}, {"item": "amemaru:forge_heart_shard", "count": 1}],
            "escaped": "%sは、檻の奥の暗がりへ逃げこんだ……",
            "caught": "%sに追いついた！ くわえていた地金は、まだ赤く温かい",
        }],
        "defenses": [{
            "id": "cool_tower", "name": "冷却塔の守り", "altar": list(f.route["cool_altar"]), "radius": 26, "reach": 7, "seconds": 60,
            "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:spark_sprite", "count": 3},
                      {"at": 10, "enemy": "amemaru:forge_hound", "count": 2},
                      {"at": 20, "enemy": "amemaru:spark_sprite", "count": 3},
                      {"at": 30, "enemy": "amemaru:molten_slime", "count": 2},
                      {"at": 40, "enemy": "amemaru:forge_hound", "count": 2}],
            "spawns": [[536, G + 1, 640], [536, G + 1, 770], [600, G + 1, 772], [680, G + 1, 640]],
            "exp": 300,
            "items": [{"item": "amemaru:forged_ingot", "count": 2}, {"item": "amemaru:coolant_gel", "count": 2}],
            "start": "冷却塔を守れ！ %s秒、火花の精に管を焼かせるな",
            "done": "%sを守りきった！ 管の中を、冷たい水がまた流れはじめた",
            "failed": "%sの管が、火花に焼き切られてしまった……",
        }],
        "scatter": {"guardian": "alpha", "enemy": "amemaru:forge_hound", "seconds": 600,
                    "message": "灼牙の番犬が倒れると、炉の番犬たちは、檻の奥へ散っていった……"},
    }


# ================================================================ 階の定義

def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    top = f.arena_top
    return {
        "_comment": "塔の12階「溶岩の工房」（tools/mapgen/build_floor12.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 3,
        "name": "溶岩の工房",
        "chapter_title": "第3章　灼熱の深層",
        "recommended_level": [48, 55],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor12/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:forgeheart",
            "name": "大金床の間",
            "spawn": {"pos": [cx + 0.5, AF + 1, cz - 14.5], "yaw": 0},
            "arena": {"center": [cx + 0.5, AF + 1, cz + 0.5], "radius": ARENA_R + 1.0, "y_min": AF - 2, "y_max": AF + 42},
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
        "pillars_done": "二つの鍵が錠に収まり、結びの炉の間の大扉が、重い音を立てて開いた……",
        "spawns": spawn_zones(f),
        "guardians": f.guardians,
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 工房の熱気（赤い霧・火の粉）
        "environment": {"fog": [24, 140], "fog_color": "#3A1A0C", "weather": "embers"},
        "abyss_y": AF - 6,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "forge+guardians",
        "heat": {"rise": 2.2, "fall": 2.0, "max": 100, "zones": f.heat_zones, "cool": f.cool_spots,
                 "slow": [[50, 0.10], [75, 0.20], [100, 0.30]], "frost_skill": 35.0, "frost_radius": 8.0,
                 "frost_skills": ["amemaru:wizard/" + n for n in ("frost_circle", "frost_mist", "ice_shard", "blizzard", "ice_garden",
                                                                   "absolute_zero")]},
        # 双つの炉（12月1日【補完】）：拍の間（tempo 秒）・拍の幅（window 秒。生産職は smith_window）・鍵が鍛え上がる拍の数
        # late：遅れて届く分のゆとり（通信の遅れ。拍のあとだけ広い）
        "forge": {"tempo": 0.8, "window": 0.15, "smith_window": 0.25, "late": 0.15, "beats": 8, "idle_beats": 8,
                  "furnaces": f.forges, "gates": f.forge_gates},
        "relics": [],
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.forges = []
    f.forge_gates = []
    layout(f)
    b11.rock_fill(f)
    carve(f)
    edge_walls(f)
    arena(f)
    ramp(f)
    forge_rooms(f)
    spark_room(f)
    white_workshop(f)
    kennel(f)
    study(f)
    molds(f)
    hammers(f)
    cooling(f)
    belts(f)
    canal(f)
    entrance(f)
    finalize(f)
    # 12月5日：歩ける所の直し（落ちると出られない穴・意図しない奈落の縁・階の外へ出られる所。fixes/floor12.json）
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, 12)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor12") if out else os.path.join(RES, "structures", "map", "floor12")
    json_path = os.path.join(out, "floor12.json") if out else os.path.join(RES, "amemaru", "floors", "floor12.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "炉:", [x["id"] for x in f.forges],
          "熱い所:", len(f.heat_zones), "冷える所:", len(f.cool_spots), "見えない灯:", f.lights)
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor12_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (36, 30, 30)
    colors = {S_FORGE: (120, 100, 96), S_BRASS: (170, 120, 70), S_CANAL: (90, 70, 66), S_COOL: (110, 170, 180), S_MOLD: (140, 140, 136),
              S_KENNEL: (120, 90, 70), S_STUDY: (150, 110, 70), S_ARENA2: (110, 70, 60), S_WHITE2: (240, 240, 240)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    for (x0, y0, z0, x1, y1, z1) in f.lava:
        rgb[x0:x1 + 1, z0:z1 + 1] = (255, 110, 20)
    belt_id = [i for i, s in enumerate(f.states) if s is not None and s[0] == "amemaru:conveyor_belt"]
    if belt_id:
        mask = np.isin(f.v, np.array(belt_id, dtype=np.uint16)).any(axis=1)
        rgb[mask] = (60, 200, 255)
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    for zn in data["heat"]["zones"]:
        x0, _, z0, x1, _, z1 = zn["box"]
        dr.rectangle((x0 * scale, z0 * scale, x1 * scale, z1 * scale), outline=(255, 60, 0), width=1)
    for c in data["heat"]["cool"]:
        x, _, z = c["pos"]
        r = c["radius"]
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=(80, 160, 255), width=2)
    cols = {"auto_hammer": (200, 160, 60), "molten_slime": (255, 80, 40), "spark_sprite": (255, 220, 0), "mold_knight": (200, 200, 255),
            "forge_hound": (200, 60, 60)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    for fz in data["forge"]["furnaces"]:
        for key, col in (("bellows", (0, 255, 120)), ("anvil", (255, 255, 0))):
            x, _, z = fz[key]
            dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=col, width=2)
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
