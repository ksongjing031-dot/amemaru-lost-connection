"""塔の15階「召喚装置の中枢」の地形と道中とボスの中枢を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor15.json）を
書き出す（12月1日。その14。第3章の締め・章ボスのレイド。改善計画 B-8「10〜20階に使う設計基準」の第3章の締めの物差しで作る）。

Phase 0-A 9章の15階（確定）：光る回路の大空洞に浮かぶ巨大な環状装置（異界観測環）。奥に古代研究施設（異界観測所）。観測所の窓には、
いくつもの光の球が浮かぶ星空。雑魚は断絶の刃（白い刃の人形。仲間をつなぐ線を切る）・無垢の歩哨（白い幾何学の兵）・観測装置の暴走体。
ボスは断絶の執行者（レイド最大18人）。ギミックは、切られた仲間と「結び直す」。古代記録「召喚記録」と「観測記録」7枚。15日目（召喚の真相）。
ロストの侵食：NULLの力が直接及ぶ。縁が白く、無音。

使い方:
  python3 tools/mapgen/build_floor15.py                        # Modの structures/map/floor15/ と floors/floor15.json を書き直す
  python3 tools/mapgen/build_floor15.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月1日【補完】。docs/phase8_nexus.md）：
  - 672×672、高さ128（Phase 8 の表「15階 召喚装置の中枢（章ボス・レイド）道 2 ＋ 中枢・8区画」。11〜14階の 816 より小さい）。
    歩くのは y40（立つのは 41）。大空洞は天井が高く（y110 あたり）、岩の島と光の橋のあいだは、底の見えない暗がり（奈落 abyss_y。
    落ちると中継の灯か入口へ戻される）
  - 区画（8）：降り口（南。休み処）→ 回路の大空洞（浮かぶ岩の島と光の橋。無垢の歩哨）→ 第一の結び門 → 環の基部（中央。中継の灯）→
    断ち糸の回廊（西。断絶の刃。西の結び門の奥に白鋏の処刑人形）・観測装置の区画（東。観測装置の暴走体。東の結び門の奥に主観測機）→
    白の縁（北西と北東の奥。NULLの力が直接及ぶ所。無音。強敵の道と撤退か前進かの宝箱）→ 中枢への橋（北。中継の灯・選ぶ宝箱）→
    中枢（ボス。巨大な環の下の円い台。奥に異界観測所。扉は執行者を倒すまで白い岩壁の奥）
  - 結び門（nexus.gates）：門の前の「断ち糸の帳」をくぐると、仲間とのつながりが断ち切られる。門の結びの台のそばで結び直すと、門の
    結び目がともる（tower/nexus/NexusService）。封印は「結び門がすべて開いた（みんな。その日のうち）＋名のある魔物2体（人ごと）」
    （knots+guardians）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・岩を詰める・書き出す）を、そのまま借りる（FLOOR と SIZE を15階に）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 15
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、15階の印で置く
b11.SIZE = 672             # 15階は 672×672（道 2 ＋ 中枢）
from build_floor11 import (Floor, Rand, block, carve, chest, edge_walls, finalize, light, return_circle,  # noqa: E402
                           save_pieces, sign, thing, wall_sign, waypoint, light_grid, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G = b11.G
PIT = 4                    # 島と橋のあいだの暗がりの底（落ちる前に、奈落で戻される）
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor15_nexus"
DEEP_LOOT = "amemaru:chests/floor15_deep"

R = Rand(1515)

# 大空洞の岩（黒い岩に、白い筋）
b11.ROCK = [("deepslate", 30), ("polished_deepslate", 12), ("tuff", 16), ("smooth_basalt", 14), ("blackstone", 12), ("calcite", 6),
            ("cobbled_deepslate", 10)]
CIRCUIT = [("polished_deepslate", 30), ("deepslate_tiles", 24), ("polished_blackstone", 14), ("cracked_deepslate_tiles", 10),
           ("tuff", 12), ("smooth_basalt", 10)]
BRIDGE = [("smooth_quartz", 40), ("calcite", 30), ("white_concrete", 20), ("quartz_bricks", 10)]
LANDING = [("polished_andesite", 26), ("deepslate_tiles", 24), ("polished_deepslate", 26), ("stone_bricks", 14), ("tuff", 10)]
WEST_FLOOR = [("polished_blackstone", 30), ("polished_deepslate", 26), ("deepslate_tiles", 20), ("gray_concrete", 14), ("calcite", 10)]
EAST_FLOOR = [("deepslate_tiles", 28), ("polished_blackstone_bricks", 22), ("calcite", 18), ("smooth_quartz", 14), ("polished_deepslate", 18)]
BASE_FLOOR = [("polished_deepslate", 28), ("deepslate_tiles", 22), ("chiseled_deepslate", 6), ("polished_blackstone", 20),
              ("dark_prismarine", 10), ("tuff", 14)]
ARENA_FLOOR = [("smooth_quartz", 30), ("calcite", 26), ("white_concrete", 20), ("polished_diorite", 16), ("quartz_bricks", 8)]
OBS_FLOOR = [("polished_deepslate", 34), ("deepslate_tiles", 30), ("calcite", 18), ("polished_blackstone", 18)]
WHITE = b11.WHITE

S_PIT, S_CIRCUIT, S_BRIDGE, S_LANDING, S_WEST, S_EAST, S_BASE, S_RIM, S_ARENA, S_OBS = 61, 62, 63, 64, 65, 66, 67, 68, 69, 70
b11.STYLE_TABLE.update({S_PIT: b11.ROCK, S_CIRCUIT: CIRCUIT, S_BRIDGE: BRIDGE, S_LANDING: LANDING, S_WEST: WEST_FLOOR, S_EAST: EAST_FLOOR,
                        S_BASE: BASE_FLOOR, S_RIM: WHITE, S_ARENA: ARENA_FLOOR, S_OBS: OBS_FLOOR})

CAVERN = (12, 12, 659, 664)        # 大空洞（ここが、みな歩ける所の器。島のない所は暗がり。階のふちから4は空ける）
ENTRY = (336, 648)                  # 戻りの円
LANDING_BOX = (296, 598, 376, 658)  # 降り口の岩棚
CAVERN_ISLES = [(336, 540, 34), (248, 560, 22), (424, 560, 22), (300, 470, 14), (372, 470, 14)]
FIRST_GATE_Z = 438                  # 第一の結び門（橋の上の広場）
FIRST_PLAZA = (329, 428, 343, 458)  # 第一の結び門の広場（結びの台が二つ。南に断ち糸の帳）
BASE = (336, 372, 34)               # 環の基部（まん中の島）
WEST_A = (130, 336, 236, 412)       # 断ち糸の回廊（手前）
WEST_GATE_X = 126                   # 西の結び門
WEST_B = (36, 230, 122, 452)        # 西の奥（白鋏の処刑人形）
EAST_A = (436, 336, 542, 412)       # 観測装置の区画（手前）
EAST_GATE_X = 546                   # 東の結び門
EAST_B = (550, 230, 636, 452)       # 東の奥（主観測機）
RIM_W = (36, 120, 160, 226)         # 白の縁（北西）
RIM_E = (512, 120, 636, 226)        # 白の縁（北東）
BRIDGE_N = (330, 172, 342, 338)     # 中枢への橋（北のはしは中枢の台に入る）
SEAL_Z = 186                        # 中枢の封印（橋の北のはし）
ARENA = (336, 128)                  # 中枢のまん中
ARENA_R = 52
OBS = (296, 24, 376, 74)            # 異界観測所（建物の外の壁まで。南の壁 z 74 に扉）
OBS_PASS = (330, 75, 342, 82)       # 中枢の台から観測所の扉への細い道（白い岩壁 z 76 が、執行者を倒すまでふさぐ）
OBS_DOOR_Z = 76                     # 白い岩壁（扉を隠す）
RING_Y = 88                         # 異界観測環の高さ（輪のまん中）
RING_R = 38
HIDDEN = (14, 322, 26, 338)         # 隠れた岩棚（西の奥の西。白い糸の陰の細い道の先）


def nexus_thing(index, group):
    return Compound({"id": String("amemaru:floor_thing"), "floor": Int(FLOOR), "index": Int(index), "group": String(group)})


def stone_at(table, x, y, z, salt=0):
    return block(R.pick(table, x, y, z, salt))


# ================================================================ 2Dの形

def isle(f, cx, cz, r, style=S_CIRCUIT, ceil=None):
    """浮かぶ島（円）。天井は大空洞のまま"""
    b11.carve_disk(f, cx, cz, r, floor=G, ceil=ceil or 10, style=style)


def rect(f, box, style, r=0):
    """長四角の島（r があると、四つの角を半径 r の円で落とし、岩の島らしくする）"""
    b11.carve_rect(f, box, floor=G, ceil=10, style=style)
    if r <= 0:
        return
    x0, z0, x1, z1 = box
    for (cx, cz, sx, sz) in ((x0 + r, z0 + r, -1, -1), (x1 - r, z0 + r, 1, -1), (x0 + r, z1 - r, -1, 1), (x1 - r, z1 - r, 1, 1)):
        for dx in range(0, r + 1):
            for dz in range(0, r + 1):
                if math.hypot(dx, dz) > r + 0.3:
                    x, z = cx + sx * dx, cz + sz * dz
                    f.fh[x, z] = PIT
                    f.style[x, z] = S_PIT


def walk(f, pts, w, style=S_BRIDGE):
    b11.carve_line(f, pts, w=w, floor=G, ceil=10, style=style)


def layout(f):
    # 大空洞（底の見えない暗がり。天井は高い）
    b11.carve_rect(f, CAVERN, floor=PIT, ceil=102, dome=10, style=S_PIT)
    # 降り口と、回路の大空洞の島々・光の橋
    rect(f, LANDING_BOX, S_LANDING, r=14)
    for (cx, cz, r) in CAVERN_ISLES:
        isle(f, cx, cz, r)
    walk(f, [(336, 600), (336, 574)], 3)
    walk(f, [(306, 552), (270, 560)], 2)
    walk(f, [(366, 552), (402, 560)], 2)
    walk(f, [(248, 538), (300, 484)], 2)
    walk(f, [(424, 538), (372, 484)], 2)
    walk(f, [(336, 506), (336, 406)], 3)
    b11.carve_rect(f, FIRST_PLAZA, floor=G, ceil=10, style=S_BRIDGE)
    walk(f, [(300, 470), (336, 470)], 2)
    walk(f, [(372, 470), (336, 470)], 2)
    # 環の基部（まん中の島）
    isle(f, BASE[0], BASE[1], BASE[2], style=S_BASE)
    # 断ち糸の回廊（西）と、その奥
    walk(f, [(302, 372), (236, 372)], 3)
    rect(f, WEST_A, S_WEST, r=12)
    rect(f, (WEST_GATE_X - 3, 366, WEST_A[0] - 1, 378), S_WEST)
    rect(f, WEST_B, S_WEST, r=14)
    # 隠れた岩棚（西の奥の西のはしから、白い糸の陰の細い道）
    walk(f, [(35, 330), (27, 330)], 0, style=S_WEST)
    rect(f, HIDDEN, S_RIM, r=4)
    # 観測装置の区画（東）と、その奥
    walk(f, [(370, 372), (436, 372)], 3)
    rect(f, EAST_A, S_EAST, r=12)
    rect(f, (EAST_A[2] + 1, 366, EAST_GATE_X + 3, 378), S_EAST)
    rect(f, EAST_B, S_EAST, r=14)
    # 白の縁（北西・北東の奥。西と東の奥から、北へ細い道）
    walk(f, [(80, 230), (80, 210)], 2, style=S_RIM)
    rect(f, RIM_W, S_RIM, r=16)
    walk(f, [(592, 230), (592, 210)], 2, style=S_RIM)
    rect(f, RIM_E, S_RIM, r=16)
    # 中枢への橋（北）・橋のたもとの台（中継の灯・選ぶ宝箱）
    b11.carve_rect(f, BRIDGE_N, floor=G, ceil=10, style=S_BRIDGE)
    isle(f, 336, 300, 16, style=S_BASE)
    # 中枢（円い台）と、異界観測所（北）・観測所の扉への細い道
    isle(f, ARENA[0], ARENA[1], ARENA_R, style=S_ARENA)
    rect(f, OBS, S_OBS)
    b11.carve_rect(f, OBS_PASS, floor=G, ceil=10, style=S_BRIDGE)


def island_undersides(f):
    """浮かぶ島の下を、とがった岩にする（ふちから遠いほど深い）"""
    from scipy import ndimage  # noqa: PLC0415
    land = f.play & (f.fh >= G)
    dist = ndimage.distance_transform_edt(land)
    rock_ids = [f.idx(block(n)) for n, _ in b11.ROCK]
    xs, zs = np.nonzero(land)
    for x, z in zip(xs.tolist(), zs.tolist()):
        depth = 4 + min(26, int(dist[x, z] * 0.7) + (hash((x * 31, z * 17)) % 3))
        y0 = max(PIT + 2, G - depth)
        sel = rock_ids[(x * 7 + z * 13) % len(rock_ids)]
        f.v[x, y0:G - 2, z] = sel


def circuits(f):
    """島の床に、青緑の回路の線（暗い海晶石の筋と、光る節）"""
    land = f.play & (f.fh == G)
    for (x0, z0, x1, z1, step) in ((20, 20, 651, 668, 16),):
        for x in range(x0, x1, step):
            for z in range(z0, z1):
                if land[x, z] and f.style[x, z] in (S_CIRCUIT, S_BASE, S_LANDING):
                    f.put(x, G, z, block("sea_lantern") if z % 12 == 0 else block("dark_prismarine"))
        for z in range(z0, z1, step):
            for x in range(x0, x1):
                if land[x, z] and f.style[x, z] in (S_CIRCUIT, S_BASE, S_LANDING):
                    f.put(x, G, z, block("sea_lantern") if x % 12 == 0 else block("prismarine_bricks"))


def bridge_rails(f):
    """光の橋と中枢の台のふち（青い硝子の欄干と、ときどき光る柱。中枢の台は2段で、レイドの戦いで落ちにくい）"""
    land = f.play & (f.fh == G)
    pit = f.play & (f.fh < G)
    near = np.zeros_like(land)
    near[1:, :] |= pit[:-1, :]
    near[:-1, :] |= pit[1:, :]
    near[:, 1:] |= pit[:, :-1]
    near[:, :-1] |= pit[:, 1:]
    railed = np.isin(f.style, [S_BRIDGE, S_ARENA])
    xs, zs = np.nonzero(land & near & railed & ~f.reserved)
    for x, z in zip(xs.tolist(), zs.tolist()):
        if f.get(x, G + 1, z) is not None:
            continue
        tall = f.style[x, z] == S_ARENA
        if (x + z) % 9 == 0:
            f.put(x, G + 1, z, block("quartz_pillar", axis="y"))
            f.put(x, G + 2, z, block("sea_lantern") if not tall else block("quartz_pillar", axis="y"))
            if tall:
                f.put(x, G + 3, z, block("sea_lantern"))
        else:
            f.put(x, G + 1, z, block("light_blue_stained_glass_pane"))
            if tall:
                f.put(x, G + 2, z, block("light_blue_stained_glass_pane"))


# ================================================================ 部品

def pedestal(f, gid, index, x, z):
    f.put(x, G + 1, z, block("amemaru:knot_pedestal"), nexus_thing(index, gid))
    f.reserved[x, z] = True


def gate_wall(f, axis, fixed, lo, hi, door_lo, door_hi, mat):
    """門の壁：道の幅ぜんぶ（lo〜hi。両はしは暗がりへ1つ出す）を、床から G+10 までふさぐ。扉の所（door_lo〜door_hi・G+1〜G+7）は
    白い硝子（結び目がそろうと空気になる）"""
    for t in range(lo - 1, hi + 2):
        x, z = (t, fixed) if axis == "x" else (fixed, t)
        for y in range(G + 1, G + 11):
            if door_lo <= t <= door_hi and y <= G + 7:
                f.put(x, y, z, block("white_stained_glass"))
            else:
                f.put(x, y, z, block(mat))
        f.reserved[x, z] = True


def knot_gate(f, gid, name, where, door, veil, pedestals, knots_at):
    """結び門：扉（門の壁は gate_wall で先に立てる）・帳（白い糸の垂れ幕。見た目。くぐると断ち切られるのは NexusService）・
    結びの台・結び目の灯（門の上）"""
    (vx0, vy0, vz0, vx1, vy1, vz1) = veil
    for x in range(vx0, vx1 + 1):
        for z in range(vz0, vz1 + 1):
            if (x + z) % 2 == 0 and f.play[x, z]:
                f.put(x, G + 6, z, block("white_wool") if (x * 3 + z) % 5 else block("cobweb"))
                for y in range(G + 3, G + 6):
                    if (x + y + z) % 3 == 0:
                        f.put(x, y, z, block("string"))
    for k, (px, pz) in enumerate(pedestals):
        pedestal(f, gid, k, px, pz)
        # 台の足もと（光る回路の輪）
        for ddx in (-1, 0, 1):
            for ddz in (-1, 0, 1):
                if (ddx or ddz) and f.play[px + ddx, pz + ddz] and f.fh[px + ddx, pz + ddz] == G:
                    f.put(px + ddx, G, pz + ddz, block("prismarine_bricks"))
    for (kx, ky, kz) in knots_at:
        f.put(kx, ky, kz, block("polished_deepslate"))
    f.gates.append({"id": gid, "name": name, "where": where, "veil": list(veil), "pedestals": [[px, G + 1, pz] for px, pz in pedestals],
                    "door": {"box": list(door), "block": "minecraft:white_stained_glass"},
                    "knots": [list(k) for k in knots_at]})


def pylon(f, x, z, top, mat="polished_deepslate"):
    for y in range(G + 1, top):
        f.put(x, y, z, block(mat))
        f.put(x + 1, y, z, block(mat))
        f.put(x, y, z + 1, block(mat))
        f.put(x + 1, y, z + 1, block(mat))
    for (dx, dz) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        f.put(x + dx, top, z + dz, block("sea_lantern"))
        f.reserved[x + dx, z + dz] = True


def hanging_threads(f, x0, z0, x1, z1, step=5, salt=0):
    """天井から垂れた、切れた糸（白い羊毛の房と、糸）"""
    for x in range(x0, x1 + 1, step):
        for z in range(z0, z1 + 1, step):
            h = (x * 31 + z * 17 + salt) % 7
            if not f.play[x, z] or f.reserved[x, z] or f.fh[x, z] != G:
                continue
            top = G + 22
            bottom = G + 6 + h
            for y in range(bottom, top):
                f.put(x, y, z, block("string") if y > bottom else block("white_wool"))


def star_field(f, x0, z0, x1, z1, y0, y1, count, salt=0):
    """暗がりに浮かぶ光の球（星空）"""
    for k in range(count):
        h = (k * 2654435761 + salt) & 0xFFFFFFFF
        x = x0 + h % max(1, x1 - x0)
        z = z0 + (h >> 8) % max(1, z1 - z0)
        y = y0 + (h >> 16) % max(1, y1 - y0)
        if f.get(x, y, z) is None:
            f.put(x, y, z, block("end_rod", facing="up") if k % 3 else block("sea_lantern"))


# ================================================================ 区画

def landing(f):
    x0, z0, x1, z1 = LANDING_BOX
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["15階", "召喚装置の中枢", "", "糸を、結び直せ"])
    # 休み処（青い魂のたき火と、腰かけ石）
    f.put(358, G + 1, 620, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["landing_rest"] = (358, G + 1, 620)
    f.reserved[358, 620] = True
    for (bx, bz) in ((354, 620), (362, 620), (358, 616)):
        f.put(bx, G + 1, bz, block("polished_blackstone_slab", type="bottom", waterlogged=False))
        f.reserved[bx, bz] = True
    i = chest(f, 304, G + 1, 640, "east")
    f.chest_loot[i] = CHEST_LOOT
    f.route["guide_tablet"] = (316, G + 1, 620)
    f.put(316, G + 1, 620, block("chiseled_stone_bricks"))
    sign(f, 316, G + 1, 622, 0, ["降り口の碑", "", "近づくと読める", ""])
    light_grid(f, x0, z0, x1, z1, step=8, level=13, above=6)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 20, z1]})
    f.story_zones.append({"id": "landing", "box": [x0, G, z0, x1, G + 20, z1]})


def cavern(f):
    for (cx, cz, r) in CAVERN_ISLES:
        for k in range(max(2, r // 9)):
            a = (k * 2.4 + cx * 0.01)
            px = int(round(cx + math.cos(a) * r * 0.6))
            pz = int(round(cz + math.sin(a) * r * 0.6))
            if f.play[px, pz] and not f.reserved[px, pz]:
                pylon(f, px, pz, G + 5 + (k % 3) * 2, mat="polished_blackstone")
        light_grid(f, cx - r, cz - r, cx + r, cz + r, step=9, level=12, above=6)
    i = chest(f, 248, G + 1, 568, "north")
    f.chest_loot[i] = CHEST_LOOT
    i = chest(f, 424, G + 1, 552, "south")
    f.chest_loot[i] = CHEST_LOOT
    f.route["cavern_tablet"] = (346, G + 1, 520)
    f.put(346, G + 1, 520, block("chiseled_stone_bricks"))
    sign(f, 346, G + 1, 522, 0, ["結び門の手引き", "", "近づくと読める", ""])
    f.story_zones.append({"id": "cavern", "box": [214, G, 500, 458, G + 24, 590]})
    # 第一の結び門（基部へ渡る橋の上）
    z = FIRST_GATE_Z
    px0, pz0, px1, pz1 = FIRST_PLAZA
    gate_wall(f, "x", z, px0, px1, 333, 339, "polished_deepslate")
    knot_gate(f, "first", "第一の結び門", "回路の大空洞", (333, G + 1, z, 339, G + 7, z), (px0, G, z + 12, px1, G + 6, z + 16),
              [(px0 + 2, z + 6), (px1 - 2, z + 6)], [(334, G + 9, z), (336, G + 9, z), (338, G + 9, z)])
    light_grid(f, px0, pz0, px1, pz1, step=6, level=12, above=5)


def base(f):
    cx, cz, r = BASE
    # 巨大な環を支える柱（四本）と、北の空の環へのびる管
    for (dx, dz) in ((-22, -12), (22, -12), (-22, 14), (22, 14)):
        pylon(f, cx + dx, cz + dz, G + 26)
    # 回路の結び目（防衛のできごと「回路の結び目の守り」の台。まん中）
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            d = math.hypot(dx, dz)
            if d <= 4.3:
                f.put(cx + dx, G, cz + dz, block("polished_blackstone_bricks") if d > 2.5 else block("prismarine_bricks"))
    f.put(cx, G, cz, block("sea_lantern"))
    f.put(cx, G + 1, cz, block("lodestone"))
    f.put(cx, G + 2, cz, block("end_rod", facing="up"))
    f.route["base_altar"] = (cx, G + 1, cz)
    f.reserved[cx, cz] = True
    waypoint(f, "base", "環の基部の灯", cx - 6, G + 1, cz + 18, 0)
    f.reserved[cx - 6, cz + 18] = True
    f.put(cx + 6, G + 1, cz + 18, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["base_rest"] = (cx + 6, G + 1, cz + 18)
    f.reserved[cx + 6, cz + 18] = True
    f.route["base_tablet"] = (cx + 14, G + 1, cz + 4)
    f.put(cx + 14, G + 1, cz + 4, block("chiseled_stone_bricks"))
    sign(f, cx + 14, G + 1, cz + 6, 0, ["環の基部の銘", "", "近づくと読める", ""])
    i = chest(f, cx - 16, G + 1, cz - 4, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, cx - r, cz - r, cx + r, cz + r, step=8, level=13, above=6)
    f.story_zones.append({"id": "base", "box": [cx - r, G, cz - r, cx + r, G + 26, cz + r]})


def west(f):
    x0, z0, x1, z1 = WEST_A
    hanging_threads(f, x0, z0, x1, z1, step=5, salt=1)
    i = chest(f, x0 + 6, G + 1, z0 + 4, "south")
    f.chest_loot[i] = CHEST_LOOT
    f.route["west_tablet"] = (x1 - 8, G + 1, z1 - 4)
    f.put(x1 - 8, G + 1, z1 - 4, block("chiseled_stone_bricks"))
    sign(f, x1 - 8, G + 1, z1 - 2, 0, ["断ち糸の回廊", "", "近づくと読める", ""])
    light_grid(f, x0, z0, x1, z1, step=8, level=11, above=6)
    f.story_zones.append({"id": "west", "box": [x0, G, z0, x1, G + 24, z1]})
    # 西の結び門（回廊の西のはし）
    gx = WEST_GATE_X
    gate_wall(f, "z", gx, 366, 378, 369, 375, "polished_blackstone")
    knot_gate(f, "west", "西の結び門", "断ち糸の回廊", (gx, G + 1, 369, gx, G + 7, 375), (gx + 8, G, 358, gx + 14, G + 6, 386),
              [(gx + 5, 366), (gx + 5, 378)], [(gx, G + 9, 370), (gx, G + 9, 372), (gx, G + 9, 374)])
    # 西の奥：白鋏の処刑人形（名のある魔物）
    bx0, bz0, bx1, bz1 = WEST_B
    hanging_threads(f, bx0, bz0, bx1, bz1, step=6, salt=2)
    mx, mz = 76, 300
    f.guardians.append({"id": "shear", "enemy": "amemaru:severing_blade", "variant": "amemaru:shear_puppet",
                        "pos": [mx + 0.5, G + 1, mz + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, bx0 + 4, G + 1, bz0 + 30, "east", "shear")
    f.chest_loot[i] = CHEST_LOOT
    i = chest(f, bx0 + 4, G + 1, bz1 - 4, "east")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, bx0, bz0, bx1, bz1, step=8, level=11, above=6)
    # 隠れた岩棚（白い糸の陰の、細い岩の道の先。深い所の宝箱と、だれかの書きつけ）
    hx0, hz0, hx1, hz1 = HIDDEN
    for y in range(G + 2, G + 8):
        f.put(31, y, 330, block("string") if y < G + 7 else block("white_wool"))
    f.put(29, G + 3, 330, block("cobweb"))
    i = chest(f, hx0 + 2, G + 1, hz0 + 8, "east")
    f.chest_loot[i] = DEEP_LOOT
    f.route["hidden_tablet"] = (hx0 + 6, G + 1, hz0 + 3)
    f.put(hx0 + 6, G + 1, hz0 + 3, block("chiseled_stone_bricks"))
    sign(f, hx0 + 6, G + 1, hz0 + 5, 0, ["岩棚の書きつけ", "", "近づくと読める", ""])
    light_grid(f, hx0, hz0, hx1, hz1, step=6, level=9, above=4)
    f.story_zones.append({"id": "hidden", "box": [hx0, G, hz0, hx1, G + 12, hz1]})


def east(f):
    x0, z0, x1, z1 = EAST_A
    # 観測のレンズの台（空の外へ向いたまま）と、七つの点の星図
    for k, (lx, lz) in enumerate(((452, 348), (476, 400), (500, 348), (524, 400))):
        for y in range(G + 1, G + 4):
            f.put(lx, y, lz, block("polished_blackstone_wall"))
        f.put(lx, G + 4, lz, block("tinted_glass"))
        f.put(lx, G + 5, lz, block("light_blue_stained_glass"))
        f.reserved[lx, lz] = True
    i = chest(f, x1 - 6, G + 1, z0 + 4, "south")
    f.chest_loot[i] = CHEST_LOOT
    # 追跡のできごとの巣（観測装置の休み台。北東のすみ）
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            f.put(x1 - 8 + dx, G, z0 + 10 + dz, block("waxed_copper_block"))
    f.put(x1 - 8, G + 1, z0 + 10, block("lightning_rod", facing="up", powered=False, waterlogged=False))
    f.reserved[x1 - 8, z0 + 10] = True
    f.route["east_den"] = (x1 - 8, G + 2, z0 + 10)
    f.route["east_tablet"] = (x0 + 8, G + 1, z1 - 4)
    f.put(x0 + 8, G + 1, z1 - 4, block("chiseled_stone_bricks"))
    sign(f, x0 + 8, G + 1, z1 - 2, 0, ["観測装置の銘", "", "近づくと読める", ""])
    light_grid(f, x0, z0, x1, z1, step=8, level=11, above=6)
    f.story_zones.append({"id": "east", "box": [x0, G, z0, x1, G + 24, z1]})
    gx = EAST_GATE_X
    gate_wall(f, "z", gx, 366, 378, 369, 375, "polished_blackstone_bricks")
    knot_gate(f, "east", "東の結び門", "観測装置の区画", (gx, G + 1, 369, gx, G + 7, 375), (gx - 14, G, 358, gx - 8, G + 6, 386),
              [(gx - 5, 366), (gx - 5, 378)], [(gx, G + 9, 370), (gx, G + 9, 372), (gx, G + 9, 374)])
    bx0, bz0, bx1, bz1 = EAST_B
    mx, mz = 596, 300
    f.guardians.append({"id": "prime", "enemy": "amemaru:runaway_observer", "variant": "amemaru:prime_observer",
                        "pos": [mx + 0.5, G + 1, mz + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, bx1 - 4, G + 1, bz0 + 30, "west", "prime")
    f.chest_loot[i] = CHEST_LOOT
    i = chest(f, bx1 - 4, G + 1, bz1 - 4, "west")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, bx0, bz0, bx1, bz1, step=8, level=11, above=6)


def rims(f):
    for box, side in ((RIM_W, "w"), (RIM_E, "e")):
        x0, z0, x1, z1 = box
        # 白い縁：床も岩も白く欠け、白い粒が漂う（見た目。静寂は NexusService）
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if f.play[x, z] and f.fh[x, z] == G and (x * 7 + z * 3) % 11 == 0 and not f.reserved[x, z]:
                    f.put(x, G + 1, z, block("white_carpet"))
        f.rims.append([x0, G, z0, x1, G + 20, z1])
        i = chest(f, (x0 + x1) // 2, G + 1, z0 + 6, "south")
        f.chest_loot[i] = DEEP_LOOT
        light_grid(f, x0, z0, x1, z1, step=9, level=9, above=6)
        f.story_zones.append({"id": "rim", "box": [x0, G, z0, x1, G + 20, z1]})


def bridge(f):
    x0, z0, x1, z1 = BRIDGE_N
    # 橋のたもとの台：中継の灯・選ぶ宝箱・石板
    waypoint(f, "bridge", "中枢への橋の灯", 326, G + 1, 304, 0)
    f.reserved[326, 304] = True
    f.put(346, G + 1, 304, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["bridge_rest"] = (346, G + 1, 304)
    f.reserved[346, 304] = True
    i = chest(f, 348, G + 1, 296, "west")
    f.chest_loot[i] = "amemaru:chests/floor15_choice_medicine"
    f.chest_choice[i] = "bridge"
    i = chest(f, 348, G + 1, 292, "west")
    f.chest_loot[i] = "amemaru:chests/floor15_choice_tools"
    f.chest_choice[i] = "bridge"
    f.route["boss_tablet"] = (324, G + 1, 292)
    f.put(324, G + 1, 292, block("chiseled_stone_bricks"))
    sign(f, 324, G + 1, 294, 0, ["中枢の注意書き", "", "近づくと読める", ""])
    # 中枢の封印（橋の北のはし）
    for x in range(x0 - 1, x1 + 2):
        for y in range(G + 1, G + 9):
            f.put(x, y, SEAL_Z, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                    "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, SEAL_Z))
        f.reserved[x, SEAL_Z] = True
    sign(f, x0 + 2, G + 1, SEAL_Z + 3, 8, ["中枢", "", "接続を", "確認"])
    light_grid(f, x0, z0, x1, z1, step=6, level=12, above=4)
    f.story_zones.append({"id": "bridge", "box": [x0 - 16, G, 280, x1 + 16, G + 20, 320]})


def arena(f):
    """中枢：巨大な環の下の円い台。北のはしに、出口の円と次の階の円。さらに北に、異界観測所"""
    cx, cz = ARENA
    # 台のふちの光る柱（12本）
    for k in range(12):
        a = k * math.pi / 6
        lx = int(round(cx + math.cos(a) * (ARENA_R - 4)))
        lz = int(round(cz + math.sin(a) * (ARENA_R - 4)))
        if not f.play[lx, lz] or f.reserved[lx, lz] or abs(lx - cx) < 8 and lz > cz:
            continue
        for yy in range(G + 1, G + 7):
            f.put(lx, yy, lz, block("quartz_pillar", axis="y"))
        f.put(lx, G + 7, lz, block("sea_lantern"))
        f.reserved[lx, lz] = True
    # まん中の環の影（床の青緑の輪）
    for x in range(cx - 20, cx + 21):
        for z in range(cz - 20, cz + 21):
            d = math.hypot(x - cx, z - cz)
            if 17.5 <= d <= 19.0 and f.play[x, z]:
                f.put(x, G, z, block("prismarine_bricks"))
            elif d <= 1.2:
                f.put(x, G, z, block("sea_lantern"))
    # 宙に浮かぶ巨大な環（異界観測環。少し傾いた輪。黒い鋼の殻と、光る内がわ）
    for k in range(900):
        a = k * math.pi / 450
        for t in range(-2, 3):
            r = RING_R + t
            x = int(round(cx + math.cos(a) * r))
            z = int(round(cz + math.sin(a) * r * 0.35))
            y = int(round(RING_Y + math.sin(a) * r * 0.45))
            for dy in ((0, 1) if abs(t) <= 1 else (0,)):
                if abs(t) == 0:
                    mat = "sea_lantern" if k % 30 == 0 else "light_blue_stained_glass"
                else:
                    mat = "polished_deepslate" if dy == 0 else "deepslate_tiles"
                yy = y + dy
                if 0 < yy < HEIGHT - 6 and 0 <= x < SIZE and 0 <= z < SIZE and f.get(x, yy, z) is None:
                    f.put(x, yy, z, block(mat))
    # 出口の円（北西のはし）と、次の階の円
    exc, ezc = cx - 30, cz - 32
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, G, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("gold_block"))
                    f.reserved[x, z] = True
    f.exit_circle = (exc, ezc)
    light_grid(f, cx - ARENA_R, cz - ARENA_R, cx + ARENA_R, cz + ARENA_R, step=8, level=13, above=8)
    f.boss_marks = {"center": [[cx, G + 1, cz]]}
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, G, cz - ARENA_R + 6, cx + ARENA_R, G + 30, cz + ARENA_R]})


OBS_RECORDS = [(306, 64), (366, 64), (302, 46), (370, 46), (310, 32), (362, 32), (336, 56)]


def observatory(f):
    """異界観測所：白い磁器の壁と黒い床。北の大きな窓の外に、光の球が浮かぶ星空（七つの大きな灯）。南の扉は、執行者を倒すまで
    白い岩壁（reveal）の奥。扉の上に石板のくぼみ。中に召喚記録の台座と、散った観測記録の板7枚・伏線の2行"""
    x0, z0, x1, z1 = OBS
    top = G + 16
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            wall = x in (x0, x1) or z in (z0, z1)
            if wall:
                for y in range(G + 1, top + 1):
                    window = z == z0 and G + 3 <= y <= G + 14 and x0 + 4 <= x <= x1 - 4
                    f.put(x, y, z, block("light_blue_stained_glass") if window else block("calcite") if (x + y) % 6 else
                          block("smooth_quartz"))
                f.reserved[x, z] = True
            f.put(x, top + 1, z, block("smooth_quartz_slab", type="bottom", waterlogged=False))
    # 柱
    for px in range(x0 + 8, x1 - 4, 12):
        for pz in (z0 + 8, z1 - 8):
            for y in range(G + 1, top + 1):
                f.put(px, y, pz, block("quartz_pillar", axis="y"))
            f.reserved[px, pz] = True
    # 南の扉（幅7・高さ5。開くまでは白い硝子）と、扉の枠・扉のすぐ上の石板のくぼみ（扉の前に立って手が届く高さ）
    door = (333, G + 1, z1, 339, G + 5, z1)
    for x in range(333, 340):
        for y in range(G + 1, G + 6):
            f.put(x, y, z1, block("white_stained_glass"))
    for y in range(G + 1, G + 8):
        f.put(332, y, z1, block("chiseled_quartz_block"))
        f.put(340, y, z1, block("chiseled_quartz_block"))
    for x in range(332, 341):
        f.put(x, G + 6, z1, block("chiseled_quartz_block"))
        f.put(x, G + 7, z1, block("chiseled_quartz_block"))
    recess = (336, G + 6, z1)
    f.put(recess[0], recess[1], recess[2], block("amemaru:tablet_recess", facing="south", mode=0), nexus_thing(0, "recess"))
    # 白い岩壁（執行者を倒すまで、扉を隠す。細い道の幅ぜんぶ。両はしは暗がりへ1つ出す）
    rx0, _, rx1, _ = OBS_PASS
    reveal = (rx0 - 1, G + 1, OBS_DOOR_Z, rx1 + 1, G + 11, OBS_DOOR_Z)
    for x in range(rx0 - 1, rx1 + 2):
        for y in range(G + 1, G + 12):
            f.put(x, y, OBS_DOOR_Z, block("white_concrete"))
        f.reserved[x, OBS_DOOR_Z] = True
    # 12月5日：細い道（z75〜76）の両わきは暗がりで、白い岩壁が消えると、壁の両はし（暗がりへ1つ出した所）から奈落へ落ちた。
    # 両わきに床を1つずつ足し（壁の両はしの下も床になる）、そのそとに中枢の台のふちと同じ青い硝子の欄干を付ける
    for z in (OBS_DOOR_Z - 1, OBS_DOOR_Z):
        for x in (rx0 - 1, rx1 + 1, rx0 - 2, rx1 + 2):
            f.put(x, G, z, block("smooth_quartz"))
        f.put(rx0 - 2, G + 1, z, block("light_blue_stained_glass_pane", north=True, south=True, east=z == OBS_DOOR_Z, west=False,
                                       waterlogged=False))
        f.put(rx1 + 2, G + 1, z, block("light_blue_stained_glass_pane", north=True, south=True, east=False, west=z == OBS_DOOR_Z,
                                       waterlogged=False))
        f.reserved[rx0 - 2, z] = True
        f.reserved[rx1 + 2, z] = True
    f.observatory = {"reveal": {"box": list(reveal), "block": "minecraft:white_concrete"},
                     "door": {"box": list(door), "block": "minecraft:white_stained_glass"},
                     "recess": list(recess), "noah": [336.5, G + 1, z0 + 4.5, 180.0]}
    # 召喚記録の台座（奥のまん中）と、観測記録の板7枚
    sx, sz = 336, z0 + 12
    f.put(sx, G + 1, sz, block("amemaru:summon_pedestal"), nexus_thing(0, "summoning"))
    f.reserved[sx, sz] = True
    f.relics.append({"id": "summoning", "pos": [sx, G + 1, sz], "items": [], "flag": "amemaru:story/f15_summoning",
                     "event": "amemaru:floor15/summon_record", "record": "amemaru:f15_summoning",
                     "requires": "amemaru:ch3/observatory_open"})
    for k, (ox, oz) in enumerate(OBS_RECORDS):
        f.put(ox, G + 1, oz, block("amemaru:observation_plate"), nexus_thing(k, "observation_%d" % (k + 1)))
        f.reserved[ox, oz] = True
        f.relics.append({"id": "observation_%d" % (k + 1), "pos": [ox, G + 1, oz], "items": [],
                         "flag": "amemaru:story/f15_observation_%d" % (k + 1), "event": "",
                         "record": "amemaru:f15_observation_%d" % (k + 1), "requires": "amemaru:ch3/observatory_open"})
    # 壁の伏線の2行（石板。説明はしない）
    f.route["wall_tablet_1"] = (x0 + 3, G + 1, z0 + 20)
    f.put(x0 + 3, G + 1, z0 + 20, block("chiseled_stone_bricks"))
    f.route["wall_tablet_2"] = (x1 - 3, G + 1, z0 + 20)
    f.put(x1 - 3, G + 1, z0 + 20, block("chiseled_stone_bricks"))
    light_grid(f, x0 + 1, z0 + 1, x1 - 1, z1 - 1, step=7, level=12, above=6)
    # 窓の外の星空（光の球）と、七つの大きな灯（ひとつは、色が違う＝応えた灯。壁の伏線「観測された灯：七。応答：一」）
    star_field(f, x0 - 40, 14, x1 + 40, z0 - 2, G - 12, G + 30, 260, salt=15)
    seven = [(300, 16, G + 10), (314, 14, G + 15), (326, 18, G + 7), (346, 15, G + 13), (358, 19, G + 9), (372, 16, G + 16),
             (336, 17, G + 19)]
    for k, (gx, gz, gy) in enumerate(seven):
        mat = "pearlescent_froglight" if k == 6 else "sea_lantern"
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    if abs(dx) + abs(dy) + abs(dz) <= 1:
                        f.put(gx + dx, gy + dy, gz + dz, block(mat))
    f.story_zones.append({"id": "observatory", "box": [x0, G, z0, x1, G + 14, z1]})


# ================================================================ 敵の湧く所

SPAWNS = [
    # 降り口（少ない）
    ("landing_sentry", "innocent_sentry", 336, G + 1, 590, 4, 3, 120, (3, 3), 24),
    # 回路の大空洞（歩哨の隊が多い）
    ("cavern_c_sentry", "innocent_sentry", 336, G + 1, 540, 14, 3, 110, (3, 3), 30),
    ("cavern_w_sentry", "innocent_sentry", 248, G + 1, 560, 10, 3, 110, (3, 3), 28),
    ("cavern_e_sentry", "innocent_sentry", 424, G + 1, 560, 10, 3, 110, (3, 3), 28),
    ("cavern_w_blade", "severing_blade", 300, G + 1, 470, 6, 1, 110, (1, 1), 26),
    ("cavern_e_observer", "runaway_observer", 372, G + 4, 470, 6, 1, 110, (1, 1), 26),
    ("first_gate_blade", "severing_blade", 336, G + 1, 470, 4, 1, 120, (1, 1), 24),
    # 環の基部（いろいろ）
    ("base_sentry", "innocent_sentry", 336, G + 1, 360, 12, 3, 110, (3, 3), 30),
    ("base_blade", "severing_blade", 316, G + 1, 380, 8, 2, 110, (1, 2), 28),
    ("base_observer", "runaway_observer", 356, G + 4, 380, 8, 1, 120, (1, 1), 28),
    # 断ち糸の回廊（刃が多い）
    ("west_blade_e", "severing_blade", 210, G + 1, 372, 14, 3, 90, (1, 2), 32),
    ("west_blade_w", "severing_blade", 150, G + 1, 372, 14, 3, 90, (1, 2), 32),
    ("west_sentry", "innocent_sentry", 180, G + 1, 400, 8, 3, 120, (3, 3), 28),
    ("west_b_blade_n", "severing_blade", 80, G + 1, 260, 14, 3, 90, (1, 2), 32),
    ("west_b_blade_s", "severing_blade", 80, G + 1, 420, 14, 2, 100, (1, 2), 30),
    # 観測装置の区画（暴走体が多い）
    ("east_observer_w", "runaway_observer", 462, G + 4, 372, 14, 3, 90, (1, 2), 32),
    ("east_observer_e", "runaway_observer", 520, G + 4, 372, 14, 3, 90, (1, 2), 32),
    ("east_sentry", "innocent_sentry", 490, G + 1, 350, 8, 3, 120, (3, 3), 28),
    ("east_b_observer_n", "runaway_observer", 592, G + 4, 260, 14, 3, 90, (1, 2), 32),
    ("east_b_blade_s", "severing_blade", 592, G + 1, 420, 14, 2, 100, (1, 2), 30),
    # 白の縁（深い所。強い組）
    ("rim_w_mix", "severing_blade", 98, G + 1, 170, 22, 4, 80, (2, 2), 36),
    ("rim_w_sentry", "innocent_sentry", 120, G + 1, 200, 12, 3, 100, (3, 3), 32),
    ("rim_e_mix", "runaway_observer", 574, G + 4, 170, 22, 4, 80, (2, 2), 36),
    ("rim_e_sentry", "innocent_sentry", 552, G + 1, 200, 12, 3, 100, (3, 3), 32),
    # 中枢への橋（たもとは少ない）
    ("bridge_sentry", "innocent_sentry", 336, G + 1, 240, 4, 3, 120, (3, 3), 26),
    ("bridge_observer", "runaway_observer", 336, G + 5, 270, 6, 1, 120, (1, 1), 26),
]

DAILY = {
    "cavern_c_sentry": [{}, {"center": (320, 520)}, {"center": (352, 556), "group": [3, 3]}],
    "west_blade_e": [{}, {"center": (196, 350)}, {"center": (224, 396), "group": [2, 2]}],
    "east_observer_w": [{}, {"center": (476, 350)}, {"center": (448, 396), "group": [2, 2]}],
    "rim_w_mix": [{}, {"center": (70, 150)}, {"center": (130, 160), "group": [2, 2]}],
    "rim_e_mix": [{}, {"center": (602, 150)}, {"center": (542, 160), "group": [2, 2]}],
    "base_sentry": [{}, {"center": (350, 386)}, {"center": (322, 356), "group": [3, 3]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if not f.play[x, z] or f.fh[x, z] != G:
            raise SystemExit("湧く所が島の上でない：%s %s" % (id_, (x, z)))
        zone = {"id": id_, "enemy": "amemaru:" + enemy, "center": [x, y, z], "radius": radius, "max": max_,
                "respawn_seconds": respawn, "group": list(group), "activation": activation}
        daily = DAILY.get(id_)
        if daily:
            days = []
            for d in daily:
                e = {}
                if "center" in d:
                    dx, dz = d["center"]
                    if not f.play[dx, dz] or f.fh[dx, dz] != G:
                        raise SystemExit("日替わりの湧く所が島の上でない：%s %s" % (id_, (dx, dz)))
                    e["center"] = [dx, y, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板）

GUIDE_TEXT = ("降り口の碑。「ここより下は、召喚装置の中枢。観測環を守る者がいる」……古い碑文の下に、新しい走り書き。"
              "\n「白い糸の帳をくぐると、仲間とのつながりが断ち切られる。断ち切られたら、相手とふたりで近づいて、しゃがめ。3秒で結び直せる」"
              "\n「暗がりの縁に気をつけろ。落ちれば、灯の所まで戻される」")
GATES_TEXT = ("結び門の手引き。門の前の帳で断ち切られたふたりが、門の結びの台のそばで結び直すと、門の結び目がひとつともる。"
              "\n同じふたりの結び目は、ひとつの門に一度だけ。人が多いほど、要る結び目は増える（右上の欄）。ひとりなら、しゃがみ続けて"
              "（6秒）自分の糸を結び直せ")
BASE_TEXT = ("環の基部の銘。「異界観測環。空の外の灯を観測し、呼びかけるための装置」。"
             "\n「中枢への橋は、三つの結び門と、二つの守り手の先にある」")
WEST_TEXT = ("断ち糸の回廊の書きつけ。「刃の人形は、ふたりのあいだの見えない線を探す。白い線が見えたら、ふたりは断ち切られる」。"
             "\n「断ち切られたふたりには、仲間の回復も強化も届かない。急いで、ふたりで近づいてしゃがめ」")
EAST_TEXT = ("観測装置の銘。「観測の光は、離れて立つ者を探す。光を浴びた者は、孤立する（仲間の回復と強化が届かず、ひとりだと多く受ける）」。"
             "\n「仲間のそばで戦え。離れた者から、見つかる」")
BOSS_TEXT = ("中枢の注意書き。異界観測環の下に、断絶の執行者がいる。"
             "\nふたりのあいだに白い線が引かれたら、断ち切られる。ふたりで近づいて、しゃがんで結び直せ。"
             "\n名前と姿が白い影になったら、武器の形と声で見分けよ。檻に閉じこめられた仲間は、外から何人かで叩けば開く。"
             "\nすべてのつながりが切れたら、近くのだれとでも結び直せ。新しい絆がそろえば、執行者の鎧は崩れる")
WALL_1 = "観測環は、こちらの呼びかけだけでは開かない。向こう側にも、同じ形のつながりが要る"
WALL_2 = "観測された灯：七。応答：一"
HIDDEN_TEXT = ("岩棚の書きつけ。かすれた字で。「帳をくぐって、相棒と断ち切られた。台のそばでしゃがんで、背中を合わせて、"
               "やっと糸が戻った」\n「ひとりで来たときは、しゃがんで待て。糸は、ゆっくりだが、自分で結び直せる」")


def route_json(f):
    lx, ly, lz = f.route["landing_rest"]
    bx, by, bz = f.route["base_rest"]
    rx, ry, rz = f.route["bridge_rest"]
    return {
        "rest_spots": [{"id": "landing", "name": "降り口のたき火", "pos": [lx, ly, lz], "radius": 6.0},
                       {"id": "base", "name": "環の基部のたき火", "pos": [bx, by, bz], "radius": 6.0},
                       {"id": "bridge", "name": "橋のたもとのたき火", "pos": [rx, ry, rz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["guide_tablet"]), "title": "降り口の碑", "text": GUIDE_TEXT},
            {"pos": list(f.route["cavern_tablet"]), "title": "結び門の手引き", "text": GATES_TEXT},
            {"pos": list(f.route["base_tablet"]), "title": "環の基部の銘", "text": BASE_TEXT},
            {"pos": list(f.route["west_tablet"]), "title": "断ち糸の回廊の書きつけ", "text": WEST_TEXT},
            {"pos": list(f.route["east_tablet"]), "title": "観測装置の銘", "text": EAST_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "中枢の注意書き", "text": BOSS_TEXT},
            {"pos": list(f.route["wall_tablet_1"]), "title": "観測所の壁", "text": WALL_1},
            {"pos": list(f.route["wall_tablet_2"]), "title": "観測所の壁", "text": WALL_2},
            {"pos": list(f.route["hidden_tablet"]), "title": "岩棚の書きつけ", "text": HIDDEN_TEXT},
        ],
        "chases": [{
            "id": "chart_observer", "name": "星図を抱えた観測装置", "enemy": "amemaru:runaway_observer",
            "variant": "amemaru:runaway_observer_carrier",
            "spots": [[452, G + 1, 396], [500, G + 1, 404], [524, G + 1, 352]],
            "den": list(f.route["east_den"]), "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 300,
            "items": [{"item": "amemaru:observer_lens", "count": 3}, {"item": "amemaru:circuit_stone", "count": 1}],
            "escaped": "%sは、休み台の中へ逃げこんだ……",
            "caught": "%sを落とした！ 抱えていた星図の板は、まだ光っている",
        }],
        "defenses": [{
            "id": "circuit_guard", "name": "回路の結び目の守り", "altar": list(f.route["base_altar"]), "radius": 28, "reach": 7,
            "seconds": 60, "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:innocent_sentry", "count": 3},
                      {"at": 10, "enemy": "amemaru:severing_blade", "count": 1},
                      {"at": 20, "enemy": "amemaru:runaway_observer", "count": 2},
                      {"at": 30, "enemy": "amemaru:innocent_sentry", "count": 3},
                      {"at": 40, "enemy": "amemaru:severing_blade", "count": 2}],
            "spawns": [[312, G + 1, 356], [360, G + 1, 356], [312, G + 1, 392], [360, G + 1, 392]],
            "exp": 380,
            "items": [{"item": "amemaru:circuit_stone", "count": 2}, {"item": "amemaru:severed_thread", "count": 2}],
            "start": "回路の結び目を守れ！ %s秒、白い兵に結び目を断たせるな",
            "done": "%sを守りきった！ 回路の光が、北の空の環へ、また流れはじめた",
            "failed": "%sの光が、白く断たれてしまった……",
        }],
        "scatter": {"guardian": "prime", "enemy": "amemaru:runaway_observer", "seconds": 600,
                    "message": "主観測機が落ちると、観測装置の暴走体たちは、レンズを伏せて区画の奥へ散っていった……"},
    }


# ================================================================ 階の定義

GATE_ORDER = {"first": 0, "west": 1, "east": 2}


def nexus_json(f):
    return {
        "gates": sorted(f.gates, key=lambda g: GATE_ORDER[g["id"]]),
        # 階にいる人の数 → 要る結び目の数（ひとりでも1。6人から2・12人から3）
        "need": [[1, 1], [6, 2], [12, 3]],
        "cut_seconds": 60,
        "veil_cooldown": 30,
        "pair_range": 12.0,
        "pedestal_range": 4.0,
        "rims": f.rims,
        "rim_seconds": 4,
        "observatory": f.observatory,
    }


def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    return {
        "_comment": "塔の15階「召喚装置の中枢」（tools/mapgen/build_floor15.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 3,
        "name": "召喚装置の中枢",
        "chapter_title": "第3章　灼熱の深層",
        "recommended_level": [60, 67],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor15/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:executor",
            "name": "異界観測環の下",
            "spawn": {"pos": [cx + 0.5, G + 1, cz - 12.5], "yaw": 0},
            "arena": {"center": [cx + 0.5, G + 1, cz + 0.5], "radius": ARENA_R + 1.0, "y_min": G - 2, "y_max": G + 40},
            "seal": [[min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)]],
            "start_radius": 44,
            "respawn_seconds": 180,
            "max_players": 18,
            "hp_min_players": 6,
            "hp_per_extra_player": 0.5,
            "attack_per_extra_player": 0.04,
            "pace_per_extra_player": 0.02,
            "enrage_seconds": 2100,
            "exit": {"center": [exc + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
            "next": {"center": [exc + NEXT_DX + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
        },
        "pillars": [],
        "pillars_done": "三つの結び門の結び目が、すべて青緑に光った。中枢の封印が、ほどけていく……",
        "spawns": spawn_zones(f),
        "guardians": sorted(f.guardians, key=lambda g: g["id"] != "shear"),
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 大空洞の暗がり（深い青。回路の光）
        "environment": {"fog": [30, 190], "fog_color": "#101A22"},
        "abyss_y": G - 14,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "knots+guardians",
        "nexus": nexus_json(f),
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.gates = []
    f.rims = []
    f.observatory = None
    layout(f)
    b11.rock_fill(f)
    carve(f)
    island_undersides(f)
    edge_walls(f)
    circuits(f)
    observatory(f)
    arena(f)
    bridge(f)
    rims(f)
    east(f)
    west(f)
    base(f)
    cavern(f)
    landing(f)
    bridge_rails(f)
    finalize(f)
    # 12月5日：歩ける所の直し（落ちると出られない穴・意図しない奈落の縁・階の外へ出られる所。fixes/floor15.json）
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, 15)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor15") if out else os.path.join(RES, "structures", "map", "floor15")
    json_path = os.path.join(out, "floor15.json") if out else os.path.join(RES, "amemaru", "floors", "floor15.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "結び門:", [g["id"] for g in f.gates],
          "白の縁:", len(f.rims), "見えない灯:", f.lights)
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor15_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (12, 16, 22)
    colors = {S_CIRCUIT: (60, 70, 80), S_BRIDGE: (220, 230, 235), S_LANDING: (120, 120, 126), S_WEST: (80, 80, 96), S_EAST: (90, 100, 120),
              S_BASE: (70, 110, 110), S_RIM: (250, 250, 250), S_ARENA: (200, 214, 228), S_OBS: (160, 170, 190)}
    land = f.play & (f.fh == G)
    for s, col in colors.items():
        rgb[(f.style == s) & land] = col
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"severing_blade": (255, 90, 70), "innocent_sentry": (240, 240, 255), "runaway_observer": (110, 220, 200)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    for g in data["nexus"]["gates"]:
        v = g["veil"]
        dr.rectangle((v[0] * scale, v[2] * scale, v[3] * scale, v[5] * scale), outline=(255, 255, 255), width=2)
        for p in g["pedestals"]:
            dr.rectangle(((p[0] - 2) * scale, (p[2] - 2) * scale, (p[0] + 2) * scale, (p[2] + 2) * scale), outline=(110, 220, 200), width=2)
        b = g["door"]["box"]
        dr.rectangle((b[0] * scale, b[2] * scale, b[3] * scale, b[5] * scale), outline=(255, 150, 40), width=3)
    for v in data["nexus"]["rims"]:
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
        dr.ellipse(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(255, 255, 255), width=2)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 255, 255), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
