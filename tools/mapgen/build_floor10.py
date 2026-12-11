"""塔の10階「忘却の玉座」の地形と道中と玉座の間を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor10.json）を
書き出す（11月30日。その9。改善計画 B-8「10〜20階に使う設計基準」で、最初から B-1〜B-5 の物差しで作る）。

Phase 0-A 9章の10階（確定）：永遠のオーロラの下、氷の玉座の間。記憶の欠片が宙を漂う。雑魚は忘却の侍従・氷華のつぼみ（時間で爆発）・
記憶喰い（倒されると周囲のプレイヤーの強化を消す）。ボスは忘却の女王（10章。レイド最大18人）。ギミックは違うパーティのメンバー同士で
「記憶の灯」に一緒に立つ（混成チーム）。古代記録「NULLの通信記録」（玉座の奥の、通信の装置）。10日目。ロストの侵食：階層そのものが
ロストの塊。22章：9階の女王の書簡3通を、女王を倒す前に玉座へ届けた人（ユニーク「イゼルナの雫」の隠し条件）。

使い方:
  python3 tools/mapgen/build_floor10.py                        # Modの structures/map/floor10/ と floors/floor10.json を書き直す
  python3 tools/mapgen/build_floor10.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（11月30日【補完】。docs/phase8_throne.md）：
  - 576×576、高さ112。地面は y30（立つのは 31）。歩ける所は1階の約1.2倍（道）＋玉座の間（レイドの広間）
  - 区画（7）：白い参道（入口）→ 凍った記憶の町（西）・氷華の庭（東）・侍従の回廊（まん中。南の門は「参道の灯」）→ 記憶喰いの洞
    （西の近道）→ 三つの灯の広場（3つの記憶の灯を同時にともすと「忘却の大門」が開く）→ 玉座の前庭 → 忘却の玉座の間（ボス）
  - 記憶の灯（memory_lamps）：灯のそばに、違う組（パーティ）の人と一緒に立つと早くともる（違う組 2秒・同じ組 5秒・ひとり 8秒）
  - 封印は「三つの灯の大門が開いた（みんな。その日のうち）＋名のある魔物2体（人ごと）」（lamps+guardians）
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mapgen.world import DATA_VERSION, block, sign_nbt  # noqa: E402
from mapgen.tower import NEXT_DX, next_circle  # noqa: E402

import nbtlib  # noqa: E402
from nbtlib.tag import Compound, Float, Int, List, String  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")

FLOOR = 10
SIZE = 576
HEIGHT = 112
PIECE = 48
ORIGIN = (40960 - SIZE // 2, 60, -SIZE // 2)
G = 30                  # 地面のブロック（立つのは 31）
CHEST_LOOT = "amemaru:chests/floor10_throne"

ENTRY = (288, 552)
ENT = (236, 496, 340, 566)          # 白い参道（入口の広場。x0, z0, x1, z1）
TOWN = (32, 300, 230, 528)          # 凍った記憶の町（西）
GARDEN = (346, 300, 544, 528)       # 氷華の庭（東）
CLOISTER = (244, 300, 332, 452)     # 侍従の回廊（壁の外の面）
CAVE = (24, 144, 140, 296)          # 記憶喰いの洞（屋根のある氷の洞）
CAVE_TOP = G + 13
PLAZA = (140, 168, 436, 292)        # 三つの灯の広場
FORE = (240, 120, 336, 162)         # 玉座の前庭
ARENA = (288, 64)                   # 忘却の玉座の間のまん中
ARENA_R = 50
THRONE = (288, 24)                  # 玉座（北の段の上）


class Rand:
    def __init__(self, seed):
        self.seed = seed

    def at(self, *key):
        h = self.seed
        for k in key:
            h = (h * 1000003) ^ (int(k) & 0xFFFFFFFF)
            h = (h ^ (h >> 13)) * 0x5BD1E995 & 0xFFFFFFFF
        return ((h ^ (h >> 15)) & 0xFFFFFF) / float(0x1000000)

    def pick(self, table, *key):
        total = sum(w for _, w in table)
        r = self.at(*key) * total
        for name, w in table:
            r -= w
            if r < 0:
                return name
        return table[-1][0]


R = Rand(20261130 + 10)

ICE_WALL = [("packed_ice", 5), ("blue_ice", 1), ("calcite", 2), ("white_concrete", 1)]
PALE_STONE = [("smooth_quartz", 4), ("quartz_bricks", 3), ("calcite", 2), ("diorite", 1)]
CLIFF = [("packed_ice", 4), ("snow_block", 3), ("calcite", 2), ("white_concrete", 1)]
BLANK = [("white_concrete", 5), ("snow_block", 3), ("white_concrete_powder", 2)]


def thing(index=0, group=""):
    return Compound({"id": String("amemaru:floor_thing"), "floor": Int(FLOOR), "index": Int(index), "group": String(group)})


def smooth_noise(n, cell, seed):
    rng = np.random.default_rng(seed)
    g = n // cell + 3
    grid = rng.uniform(-1.0, 1.0, (g, g))
    xs = np.arange(n) / cell
    i = np.floor(xs).astype(int)
    fr = xs - i
    fr = fr * fr * (3 - 2 * fr)
    a = grid[i][:, i]
    b = grid[i + 1][:, i]
    c = grid[i][:, i + 1]
    d = grid[i + 1][:, i + 1]
    fx = fr[:, None]
    fz = fr[None, :]
    return (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0.0, 1.0)
    return t * t * (3 - 2 * t)


class Floor:
    def __init__(self):
        self.v = np.zeros((SIZE, HEIGHT, SIZE), dtype=np.uint16)
        self.states = [None]
        self.index = {}
        self.nbt = {}
        self.height = None
        self.reserved = np.zeros((SIZE, SIZE), dtype=bool)
        self.chests = []
        self.waypoints = []
        self.guardians = []
        self.seal_cells = []
        self.story_zones = []
        self.relics = []
        self.statues = []
        self.lamps = []              # 記憶の灯
        self.lamp_doors = {}         # 灯の id → 開く箱
        self.braziers = []           # 温もりの灯の台（ボスと侍従長）
        self.travel_stone = None
        self.exit_circle = None
        self.boss_marks = {}
        self.lights = 0
        self.route = {}
        self.chest_loot = {}
        self.chest_choice = {}
        self.gate_box = None

    def idx(self, state):
        i = self.index.get(state)
        if i is None:
            i = len(self.states)
            self.states.append(state)
            self.index[state] = i
        return i

    def put(self, x, y, z, state, nbt=None):
        if not (0 <= x < SIZE and 0 <= y < HEIGHT and 0 <= z < SIZE):
            return
        self.v[x, y, z] = 0 if state is None else self.idx(state)
        if nbt is not None:
            self.nbt[(x, y, z)] = nbt
        else:
            self.nbt.pop((x, y, z), None)

    def get(self, x, y, z):
        if not (0 <= x < SIZE and 0 <= y < HEIGHT and 0 <= z < SIZE):
            return None
        return self.states[self.v[x, y, z]]

    def name_at(self, x, y, z):
        s = self.get(x, y, z)
        return None if s is None else s[0]

    def fill(self, x0, y0, z0, x1, y1, z1, state):
        xa, xb = sorted((x0, x1))
        ya, yb = sorted((y0, y1))
        za, zb = sorted((z0, z1))
        xa, ya, za = max(0, xa), max(0, ya), max(0, za)
        xb, yb, zb = min(SIZE - 1, xb), min(HEIGHT - 1, yb), min(SIZE - 1, zb)
        if xa > xb or ya > yb or za > zb:
            return
        self.v[xa:xb + 1, ya:yb + 1, za:zb + 1] = 0 if state is None else self.idx(state)
        if self.nbt:
            for key in [k for k in self.nbt if xa <= k[0] <= xb and ya <= k[1] <= yb and za <= k[2] <= zb]:
                self.nbt.pop(key, None)

    def clear(self, x0, y0, z0, x1, y1, z1):
        self.fill(x0, y0, z0, x1, y1, z1, None)


# ================================================================ 小さな部品

def stairs(mat, facing, half="bottom"):
    return block(mat + "_stairs", facing=facing, half=half, shape="straight", waterlogged=False)


def slab(mat, kind="bottom"):
    return block(mat + "_slab", type=kind, waterlogged=False)


def wall_block(mat):
    return block(mat + "_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)


def pane(name):
    return block(name, north=False, south=False, east=False, west=False, waterlogged=False)


def fence(wood):
    return block(wood + "_fence", north=False, south=False, east=False, west=False, waterlogged=False)


def lantern(hanging=False, soul=True):
    return block("soul_lantern" if soul else "lantern", hanging=hanging, waterlogged=False)


def light(level=12):
    return block("light", level=level, waterlogged=False)


def snow_layer(n=1):
    return block("snow", layers=n)


def candle(n=3, lit=True, color="white"):
    return block(color + "_candle", candles=n, lit=lit, waterlogged=False)


def sign(f, x, y, z, rotation, lines):
    f.put(x, y, z, block("spruce_sign", rotation=rotation, waterlogged=False), sign_nbt(lines))


def wall_sign(f, x, y, z, facing, lines):
    f.put(x, y, z, block("spruce_wall_sign", facing=facing, waterlogged=False), sign_nbt(lines))


def chest(f, x, y, z, facing, guardian=""):
    f.put(x, y, z, block("amemaru:tower_chest", facing=facing), thing(len(f.chests), ""))
    f.chests.append(((x, y, z), guardian))
    return len(f.chests) - 1


def waypoint(f, wid, name, x, y, z, yaw):
    index = len(f.waypoints)
    f.put(x, y, z, block("amemaru:waypoint"), thing(index, wid))
    ax = x + (0 if yaw in (0, 180) else (2 if yaw == -90 else -2))
    az = z + (2 if yaw == 0 else -2 if yaw == 180 else 0)
    f.waypoints.append({"id": wid, "name": name, "pos": [x, y, z], "arrive": {"pos": [ax + 0.5, y, az + 0.5], "yaw": yaw}})


def statue(f, x, y, z, skin, pose, yaw, scale=1.0):
    """凍った人の像（6階と同じブロックの実体。顔は白く抜けている＝名前と顔の空白）"""
    tag = Compound({"id": String("amemaru:village_statue"), "skin": String(skin), "pose": String(pose), "yaw": Float(yaw),
                    "scale": Float(scale), "memory": String("")})
    f.put(x, y, z, block("amemaru:village_statue"), tag)
    f.statues.append((x, y, z, skin, pose, yaw, scale))


def return_circle(f, cx, y, cz):
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            d = math.hypot(x - cx, z - cz)
            if d <= 0.6:
                f.put(x, y, z, block("chiseled_quartz_block"))
            elif d <= 1.7:
                f.put(x, y, z, block("quartz_bricks"))
            elif d <= 2.7:
                f.put(x, y, z, block("smooth_quartz"))
            elif d <= 3.3:
                f.put(x, y, z, block("polished_diorite"))
            if d <= 3.4:
                for yy in range(y + 1, y + 4):
                    f.put(x, yy, z, None)


def stone(x, y, z, table=PALE_STONE, salt=0):
    return block(R.pick(table, x, y, z, salt))


def wall_x(f, x0, x1, z, y0, y1, salt=1, table=PALE_STONE):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(y0, y1 + 1):
            f.put(x, y, z, stone(x, y, z, table, salt))


def wall_z(f, z0, z1, x, y0, y1, salt=1, table=PALE_STONE):
    for z in range(min(z0, z1), max(z0, z1) + 1):
        for y in range(y0, y1 + 1):
            f.put(x, y, z, stone(x, y, z, table, salt))


def opening(f, x0, z0, x1, z1, y0, h):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(y0, y0 + h):
                f.put(x, y, z, None)


def lamp_post(f, x, z, y, h=4):
    for k in range(h):
        f.put(x, y + 1 + k, z, wall_block("diorite") if k < h - 1 else block("polished_diorite"))
    f.put(x, y + h + 1, z, lantern())
    f.reserved[x, z] = True


def light_grid(f, x0, z0, x1, z1, y, step=7, level=11):
    for x in range(min(x0, x1) + step // 2, max(x0, x1), step):
        for z in range(min(z0, z1) + step // 2, max(z0, z1), step):
            if 0 <= x < SIZE and 0 <= z < SIZE and f.v[x, y, z] == 0:
                f.put(x, y, z, light(level))
                f.lights += 1


def frost(f, x0, z0, x1, z1, y, amount=0.08, salt=0):
    """床に雪と白い抜け（ロストの塊）"""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            if f.v[x, y, z] != 0 or f.name_at(x, y - 1, z) in (None, "water"):
                continue
            r = R.at(x, z, 900 + salt)
            if r < amount:
                f.put(x, y, z, snow_layer(1 + int(R.at(x, z, 901 + salt) * 2)))


def blank_patch(f, cx, cz, r, salt=0):
    """ロストの白い抜け：地面がまっ白に欠ける（歩ける。景色の一部が抜け落ちたように見える）"""
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            if not (0 <= x < SIZE and 0 <= z < SIZE) or f.reserved[x, z]:
                continue
            d = math.hypot(x - cx, z - cz) / max(1, r)
            if d + 0.35 * R.at(x, z, 700 + salt) < 1.0 and f.name_at(x, G, z) in ("snow_block", "calcite", "packed_ice"):
                f.put(x, G, z, block(R.pick(BLANK, x, z, 701 + salt)))


def shards(f, x0, z0, x1, z1, amount=0.0015, salt=0):
    """宙を漂う記憶の欠片（エンドロッド・アメジスト・ガラスのかけら。上の方に、まばらに）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if R.at(x, z, 800 + salt) >= amount:
                continue
            y = G + 7 + int(R.at(x, z, 801 + salt) * 14)
            if f.v[x, y, z] != 0 or f.v[x, y - 1, z] != 0:
                continue
            k = R.at(x, z, 802 + salt)
            if k < 0.4:
                f.put(x, y, z, block("end_rod", facing="up"))
            elif k < 0.7:
                f.put(x, y, z, block("amethyst_cluster", facing="up", waterlogged=False))
            elif k < 0.9:
                f.put(x, y, z, block("light_blue_stained_glass"))
            else:
                f.put(x, y, z, block("white_stained_glass"))


def campfire(f, x, y, z, soul=True):
    f.put(x, y, z, block("soul_campfire" if soul else "campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))


# ================================================================ 地形（歩ける所は平らな y30。ほかは白い雪と氷の崖）

def playable_mask():
    m = np.zeros((SIZE, SIZE), dtype=bool)

    def rect(box):
        x0, z0, x1, z1 = box
        m[x0:x1 + 1, z0:z1 + 1] = True

    for box in (ENT, TOWN, GARDEN, CLOISTER, CAVE, PLAZA, FORE):
        rect(box)
    rect((200, 506, 236, 526))      # 参道から町へ
    rect((340, 506, 376, 526))      # 参道から庭へ
    rect((276, 452, 300, 496))      # 参道から回廊の南の門へ
    rect((60, 288, 104, 300))       # 町の北から洞の口へ
    rect((140, 196, 150, 222))      # 洞の東の口から広場へ
    rect((396, 288, 432, 300))      # 庭の北から広場へ
    rect((276, 290, 300, 300))      # 回廊の北の門から広場へ
    rect((228, 366, 246, 380))      # 町から回廊の西の戸へ
    rect((330, 366, 348, 380))      # 回廊の東の戸から庭へ
    rect((276, 160, 300, 168))      # 広場の北の大門
    rect((280, 112, 296, 120))      # 前庭から玉座の間の封印へ
    xs = np.arange(SIZE) + 0.5
    X, Z = np.meshgrid(xs, xs, indexing="ij")
    m |= np.hypot(X - ARENA[0], Z - ARENA[1]) < ARENA_R + 3
    return m


def terrain(f):
    n = SIZE
    xs = np.arange(n) + 0.5
    X, Z = np.meshgrid(xs, xs, indexing="ij")
    play = playable_mask()
    f.play = play
    from scipy import ndimage  # noqa: PLC0415
    dist = ndimage.distance_transform_edt(~play)
    mtn = G + 14 + 24.0 * smoothstep(0.0, 36.0, dist) + 8.0 * smooth_noise(n, 31, 101) + 3.0 * smooth_noise(n, 9, 102)
    h = np.where(play, G, np.clip(np.round(mtn), G + 10, HEIGHT - 10)).astype(int)
    f.height = h


def fill_ground(f):
    h = f.height
    hmin = h.copy()
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        hmin = np.minimum(hmin, np.roll(np.roll(h, dx, axis=0), dz, axis=1))
    for x in range(SIZE):
        for z in range(SIZE):
            top = int(h[x, z])
            bottom = max(1, min(top, int(hmin[x, z])) - 3)
            if f.play[x, z]:
                for y in range(bottom, top):
                    f.put(x, y, z, block("packed_ice") if y < top - 1 else block("snow_block"))
                f.put(x, top, z, block("snow_block") if R.at(x, z, 1) < 0.86 else block("calcite"))
                continue
            for y in range(bottom, top):
                f.put(x, y, z, block(R.pick(CLIFF, x, y, z, 4)))
            f.put(x, top, z, block("snow_block") if R.at(x, z, 5) < 0.7 else block(R.pick(BLANK, x, z, 6)))


def edge_walls(f):
    n = SIZE
    for x in range(n):
        for z in range(n):
            if min(x, z, n - 1 - x, n - 1 - z) >= 2:
                continue
            top = int(f.height[x, z])
            for y in range(max(1, top - 2), min(HEIGHT - 3, top + 12)):
                f.put(x, y, z, block(R.pick(CLIFF, x, y, z, 7)))


# ================================================================ 記憶の灯（混成チームの灯）

def memory_lamp(f, lid, name, x, z, y=G, opens=None, group=""):
    """記憶の灯の台（3×3 の台に、灯の柱）。そばに違う組の人と一緒に立つと早くともる"""
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            edge = max(abs(dx), abs(dz)) == 2
            f.put(x + dx, y, z + dz, block("polished_diorite" if edge else "smooth_quartz"))
            for yy in range(y + 1, y + 4):
                if not (dx == 0 and dz == 0):
                    f.put(x + dx, yy, z + dz, None)
            f.reserved[x + dx, z + dz] = True
    f.put(x, y, z, block("chiseled_quartz_block"))
    f.put(x, y + 1, z, block("amemaru:memory_lamp", lit=False), thing(len(f.lamps), "lamp"))
    entry = {"id": lid, "name": name, "pos": [x, y + 1, z], "radius": 3.5}
    if opens is not None:
        entry["opens"] = opens
    if group:
        entry["group"] = group
    f.lamps.append(entry)
    return entry


def ice_door(f, x0, y0, z0, x1, y1, z1, mat="blue_ice"):
    """灯でひらく氷の戸（閉じている形で置く。開くとゲームが空気にする）"""
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                f.put(x, y, z, block(mat))
    return [min(x0, x1), min(y0, y1), min(z0, z1), max(x0, x1), max(y0, y1), max(z0, z1)]


# ================================================================ 白い参道（入口）

def entrance(f):
    cx, cz = ENTRY
    x0, z0, x1, z1 = ENT
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            d = math.hypot(x - cx, z - cz)
            if d > 3.5:
                f.put(x, G, z, block("polished_diorite") if (x + z) % 4 else block("calcite"))
    return_circle(f, cx, G, cz)
    tx, tz = cx - 8, cz - 6
    f.put(tx, G + 1, tz, block("amemaru:travel_stone"), thing(0, "travel"))
    sign(f, tx + 1, G + 1, tz, 12, ["道しるべの石", "", "触れると、ともした", "中継の灯へ"])
    f.travel_stone = (tx, G + 1, tz)
    sign(f, cx + 2, G + 1, cz + 4, 8, ["塔の門へ戻る円", "", "円の中に立つと", "塔の門へ戻ります"])
    sign(f, cx + 5, G + 1, cz - 12, 8, ["10階", "忘却の玉座", "", "忘れることを強いる場所"])
    chest(f, cx + 11, G + 1, cz - 4, "west")
    for (dx, dz) in ((-12, -14), (12, -14), (-8, 6), (8, 6), (-30, -20), (30, -20)):
        lamp_post(f, cx + dx, cz + dz, G)
    # 白い柱の並木（凍った記憶の柱。顔のない人の影が浮かぶ）
    for z in range(z0 + 6, z1 - 4, 12):
        for x in (x0 + 6, x1 - 6):
            for y in range(G + 1, G + 9):
                f.put(x, y, z, block("quartz_pillar", axis="y") if y < G + 8 else block("chiseled_quartz_block"))
            f.put(x, G + 9, z, block("end_rod", facing="up"))
    # 分かれ道の札（西の町・東の庭・北の回廊）
    sign(f, x0 + 2, G + 1, 516, 4, ["西：凍った記憶の町", "（洞の近道）", "", ""])
    sign(f, x1 - 2, G + 1, 516, 12, ["東：氷華の庭", "（白い塔）", "", ""])
    # 参道から町と庭への道
    for x in range(200, 237):
        for z in range(506, 527):
            f.put(x, G, z, block("polished_diorite") if (x + z) % 3 else block("snow_block"))
    for x in range(340, 377):
        for z in range(506, 527):
            f.put(x, G, z, block("polished_diorite") if (x + z) % 3 else block("snow_block"))
    # 回廊の南の門への道と「参道の灯」（混成チームの最初の灯。ひとりでも、時間をかければともる）
    for x in range(276, 301):
        for z in range(452, 497):
            f.put(x, G, z, block("smooth_quartz") if (z % 4) else block("calcite"))
    door = ice_door(f, 278, G + 1, 470, 298, G + 7, 471)
    f.lamp_doors["approach"] = door
    memory_lamp(f, "approach", "参道の灯", 288, 480, opens={"box": door, "block": "minecraft:blue_ice"})
    sign(f, 284, G + 1, 486, 8, ["参道の灯", "", "違う組の仲間と", "一緒に立つと早い"])
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 8, z1]})


# ================================================================ 凍った記憶の町（西）

TOWN_HOUSES = [
    # (x0, z0, 幅, 奥行き, 戸の向き)
    (44, 312, 14, 12, "south"), (66, 312, 12, 12, "south"), (130, 312, 14, 12, "south"), (152, 312, 12, 14, "south"),
    (176, 312, 14, 12, "south"), (200, 314, 14, 12, "south"),
    (44, 352, 12, 14, "east"), (44, 380, 12, 12, "east"), (44, 404, 14, 14, "east"),
    (196, 352, 16, 14, "west"), (198, 384, 14, 12, "west"), (196, 408, 16, 14, "west"),
    (44, 456, 14, 12, "north"), (66, 462, 12, 12, "north"), (88, 456, 14, 14, "north"), (150, 458, 14, 12, "north"),
    (172, 462, 12, 12, "north"), (196, 456, 16, 14, "north"), (120, 486, 16, 14, "north"), (60, 492, 14, 12, "north"),
]
PRINCESS = (84, 312, 102, 330)       # 王女の部屋（隠し部屋。x0, z0, x1, z1。白紙の灯でひらく）


def frozen_house(f, x0, z0, w, d, door, k):
    """凍った家：白い壁に青い氷の柱、屋根は半分抜け落ちている（ロストの白い穴）"""
    x1, z1 = x0 + w - 1, z0 + d - 1
    top = G + 5 + (k % 2)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.reserved[x, z] = True
            f.put(x, G, z, block("spruce_planks") if (x + z) % 5 else block("packed_ice"))
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            for y in range(G + 1, top + 1):
                if corner:
                    f.put(x, y, z, block("packed_ice"))
                elif edge:
                    f.put(x, y, z, block(R.pick(ICE_WALL, x, y, z, 10 + k)) if y != G + 3 else pane("light_blue_stained_glass_pane"))
                else:
                    f.put(x, y, z, None)
            # 屋根：半分が白く欠けている
            if R.at(x, z, 11 + k) < 0.55 or x < x0 + w // 2:
                f.put(x, top + 1, z, slab("spruce") if R.at(x, z, 12) < 0.8 else block("white_concrete"))
    # 戸
    if door == "south":
        opening(f, x0 + w // 2 - 1, z1, x0 + w // 2, z1, G + 1, 3)
    elif door == "north":
        opening(f, x0 + w // 2 - 1, z0, x0 + w // 2, z0, G + 1, 3)
    elif door == "east":
        opening(f, x1, z0 + d // 2 - 1, x1, z0 + d // 2, G + 1, 3)
    else:
        opening(f, x0, z0 + d // 2 - 1, x0, z0 + d // 2, G + 1, 3)
    # 中：食卓と、凍った家族の像（顔のない）
    mx, mz = x0 + w // 2, z0 + d // 2
    f.put(mx, G + 1, mz, fence("spruce"))
    f.put(mx, G + 2, mz, block("spruce_pressure_plate", powered=False))
    skins = [("mother", "serve"), ("man", "talk"), ("child_girl", "reach"), ("old_man", "sit_write"), ("woman", "sweep")]
    skin, pose = skins[k % len(skins)]
    statue(f, mx + 2 if mx + 2 < x1 else mx - 2, G + 1, mz, skin, pose, float((k * 70) % 360), 0.8 if skin.startswith("child") else 1.0)
    f.put(mx, top - 1, mz, lantern(hanging=True))


def town(f):
    x0, z0, x1, z1 = TOWN
    # 石畳の通り（東西に2本・南北に2本）と広場
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            street = 334 <= z <= 344 or 436 <= z <= 446 or 112 <= x <= 122 or 174 <= x <= 184
            if street:
                f.put(x, G, z, block("polished_diorite") if (x * 3 + z) % 5 else block("calcite"))
    for k, (hx, hz, w, d, door) in enumerate(TOWN_HOUSES):
        frozen_house(f, hx, hz, w, d, door, k)
    # 町の広場：凍った噴水と、踊りのさなかで止まった人たち（記憶の欠片）
    mx, mz = 140, 400
    for x in range(mx - 6, mx + 7):
        for z in range(mz - 6, mz + 7):
            d = math.hypot(x - mx, z - mz)
            if d < 6.5:
                f.put(x, G, z, block("blue_ice") if d < 3.5 else block("smooth_quartz"))
                f.reserved[x, z] = True
            if 3.5 <= d < 4.5:
                f.put(x, G + 1, z, block("quartz_slab", type="bottom", waterlogged=False))
    for y in range(G + 1, G + 5):
        f.put(mx, y, mz, block("packed_ice"))
    f.put(mx, G + 5, mz, block("end_rod", facing="up"))
    for (dx, dz, skin, pose, yaw) in ((-9, -3, "noble_man", "dance_lead", 90.0), (-7, -3, "noble_woman", "dance_follow", 270.0),
                                      (8, 5, "singer", "sing", 200.0), (6, -9, "merchant", "haggle", 20.0),
                                      (-4, 10, "child_boy", "point", 160.0), (10, -6, "priest", "pray", 300.0)):
        statue(f, mx + dx, G + 1, mz + dz, skin, pose, yaw, 0.8 if skin.startswith("child") else 1.0)
    for (lx, lz) in ((112, 330), (184, 330), (112, 450), (184, 450), (60, 340), (214, 440)):
        lamp_post(f, lx, lz, G)
    # 白い抜け（ロストの塊）：町のあちこちの地面と家が欠けている
    for k in range(18):
        blank_patch(f, x0 + 8 + int(R.at(k, 1, 30) * (x1 - x0 - 16)), z0 + 8 + int(R.at(k, 2, 30) * (z1 - z0 - 16)),
                    3 + int(R.at(k, 3, 30) * 5), salt=k)
    frost(f, x0, z0, x1, z1, G + 1, 0.05, 1)
    shards(f, x0, z0, x1, z1, 0.0018, 1)
    light_grid(f, x0, z0, x1, z1, G + 6, 9, 10)
    sign(f, 216, G + 1, 512, 2, ["凍った記憶の町", "", "時が止まったまま", "誰の名も残っていない"])
    princess_room(f)
    f.story_zones.append({"id": "town", "box": [x0, G, z0, x1, G + 10, z1]})


def princess_room(f):
    """王女の部屋（隠し部屋）：町の北の白い壁の奥。白紙の灯（違う組の人と一緒に）でひらく"""
    x0, z0, x1, z1 = PRINCESS
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            f.reserved[x, z] = True
            edge = x in (x0 - 1, x1 + 1) or z in (z0 - 1, z1 + 1)
            f.put(x, G, z, block("white_carpet") if not edge and (x + z) % 2 else block("smooth_quartz"))
            for y in range(G + 1, G + 7):
                f.put(x, y, z, block(R.pick(BLANK, x, y, z, 50)) if edge else None)
            f.put(x, G + 7, z, block("smooth_quartz"))
    # 入口の白い壁（灯でひらく）
    door = ice_door(f, 92, G + 1, z1 + 1, 94, G + 3, z1 + 1, "white_concrete")
    f.lamp_doors["blank_wall"] = door
    memory_lamp(f, "blank_wall", "白紙の灯", 93, 340, opens={"box": door, "block": "minecraft:white_concrete"})
    sign(f, 97, G + 1, 341, 8, ["白い壁の前の灯", "", "ふたりの記憶が", "そろうと、ひらく"])
    # 中：小さな寝台・鏡台・人形・王女の像（顔のない）
    f.put(x0 + 1, G + 1, z0 + 1, block("white_bed", facing="south", part="head", occupied=False))
    f.put(x0 + 1, G + 1, z0 + 2, block("white_bed", facing="south", part="foot", occupied=False))
    statue(f, x0 + 9, G + 1, z0 + 8, "child_girl", "reach_up", 180.0, 0.8)
    for x in range(x0 + 3, x0 + 7):
        f.put(x, G + 1, z0, block("birch_planks"))
        f.put(x, G + 2, z0, block("flower_pot") if x % 2 else candle(2))
    # 侍従の手記（覚え書きの石。どの階も、読める石板は彫りの石＝chiseled_stone_bricks。となりに書見台）
    f.put(x1 - 1, G + 1, z0 + 1, block("chiseled_stone_bricks"))
    f.put(x1 - 2, G + 1, z0 + 1, block("lectern", facing="south", has_book=False, powered=False))
    f.route["notes"] = (x1 - 1, G + 1, z0 + 1)
    a = chest(f, x0 + 4, G + 1, z1 - 1, "north")
    b = chest(f, x0 + 12, G + 1, z1 - 1, "north")
    f.chest_choice[a] = "princess"
    f.chest_choice[b] = "princess"
    f.chest_loot[a] = "amemaru:chests/floor10_choice_medicine"
    f.chest_loot[b] = "amemaru:chests/floor10_choice_tools"
    f.put((x0 + x1) // 2, G + 6, (z0 + z1) // 2, lantern(hanging=True))
    light_grid(f, x0, z0, x1, z1, G + 5, 6, 11)
    f.story_zones.append({"id": "princess", "box": [x0, G, z0, x1, G + 6, z1]})


# ================================================================ 氷華の庭（東）

WHITE_TOWER = (528, 318)            # 白い塔（奥の宝箱。撤退か前進か）


def garden(f):
    x0, z0, x1, z1 = GARDEN
    # 小道（十字と輪）と花壇（氷の花：白いチューリップ・すずらん・青い氷のかけら）
    gx, gz = (x0 + x1) // 2, (z0 + z1) // 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            d = math.hypot(x - gx, z - gz)
            path = abs(x - gx) <= 3 or abs(z - gz) <= 3 or 40 <= d <= 45 or 78 <= d <= 82
            if path:
                f.put(x, G, z, block("smooth_quartz") if (x + z) % 3 else block("calcite"))
            elif R.at(x, z, 60) < 0.18:
                f.put(x, G + 1, z, block("white_tulip") if R.at(x, z, 61) < 0.5 else block("lily_of_the_valley"))
            elif R.at(x, z, 62) < 0.02:
                f.put(x, G + 1, z, block("amethyst_cluster", facing="up", waterlogged=False))
    # 凍った池（4つ）
    for (px, pz, r) in ((gx - 60, gz - 60, 9), (gx + 60, gz - 60, 8), (gx - 60, gz + 60, 8), (gx + 60, gz + 60, 9)):
        for x in range(px - r, px + r + 1):
            for z in range(pz - r, pz + r + 1):
                d = math.hypot(x - px, z - pz)
                if d <= r:
                    f.put(x, G, z, block("blue_ice") if d < r - 1.5 else block("packed_ice"))
                    f.put(x, G + 1, z, None)
    # 生け垣（雪をかぶった低い垣）
    for k in range(10):
        hx = x0 + 10 + int(R.at(k, 1, 63) * (x1 - x0 - 30))
        hz = z0 + 10 + int(R.at(k, 2, 63) * (z1 - z0 - 30))
        if abs(hx - gx) < 8 or abs(hz - gz) < 8:
            continue
        for x in range(hx, hx + 10):
            f.put(x, G + 1, hz, block("spruce_leaves", distance=1, persistent=True, waterlogged=False))
            f.put(x, G + 2, hz, snow_layer(1))
    # まん中の東屋（庭の記憶の灯。防衛のできごと）
    for x in range(gx - 5, gx + 6):
        for z in range(gz - 5, gz + 6):
            d = math.hypot(x - gx, z - gz)
            if d < 5.5:
                f.put(x, G, z, block("smooth_quartz"))
                for y in range(G + 1, G + 6):
                    f.put(x, y, z, None)
                f.reserved[x, z] = True
            if 4.5 <= d < 5.5 and (x + z) % 4 == 0:
                for y in range(G + 1, G + 6):
                    f.put(x, y, z, block("quartz_pillar", axis="y"))
            if d < 5.5:
                f.put(x, G + 6, z, block("quartz_slab", type="bottom", waterlogged=False))
    f.put(gx, G + 1, gz, block("calcite"))
    f.put(gx, G + 2, gz, wall_block("diorite"))
    f.put(gx, G + 3, gz, lantern())
    f.route["lamp"] = (gx, G + 1, gz)
    sign(f, gx, G + 1, gz + 4, 0, ["庭の記憶の灯", "", "右クリックで", "灯を守る"])
    spawns = [(gx - 22, gz), (gx + 22, gz), (gx, gz - 22)]
    for (x, z) in spawns:
        for yy in range(G + 1, G + 4):
            f.put(x, yy, z, None)
        f.reserved[x, z] = True
    f.route["lamp_spawns"] = spawns
    for (lx, lz) in ((gx - 30, gz - 30), (gx + 30, gz - 30), (gx - 30, gz + 30), (gx + 30, gz + 30)):
        lamp_post(f, lx, lz, G)
    for k in range(14):
        blank_patch(f, x0 + 8 + int(R.at(k, 1, 31) * (x1 - x0 - 16)), z0 + 8 + int(R.at(k, 2, 31) * (z1 - z0 - 16)),
                    3 + int(R.at(k, 3, 31) * 4), salt=40 + k)
    white_tower(f)
    shards(f, x0, z0, x1, z1, 0.002, 2)
    light_grid(f, x0, z0, x1, z1, G + 6, 10, 10)
    sign(f, 360, G + 1, 512, 6, ["氷華の庭", "", "つぼみに近づくと", "やがて弾ける"])
    f.story_zones.append({"id": "garden", "box": [x0, G, z0, x1, G + 10, z1]})


def white_tower(f):
    """白い塔（庭の北東のすみ）。らせんの段を上ると、てっぺんに奥の宝箱（中継の灯から遠い）"""
    cx, cz = WHITE_TOWER
    r = 6
    top = G + 30
    for x in range(cx - r - 1, cx + r + 2):
        for z in range(cz - r - 1, cz + r + 2):
            d = math.hypot(x - cx, z - cz)
            if d > r + 0.5:
                continue
            f.reserved[x, z] = True
            for y in range(G, top + 1):
                if d > r - 0.5:
                    f.put(x, y, z, block("quartz_bricks") if (y + x) % 7 else pane("white_stained_glass_pane"))
                elif y == G:
                    f.put(x, y, z, block("smooth_quartz"))
                else:
                    f.put(x, y, z, None)
            f.put(x, top, z, block("smooth_quartz"))
            if d > r - 0.5:
                f.put(x, top + 1, z, wall_block("diorite"))
    # らせんの段（四角い輪を、1マスごとに1段ずつ上る。1周28マスなので、上の段と頭はぶつからない）
    a = r - 3
    ring = [(cx + dx, cz + a) for dx in range(-a, a)] + [(cx + a, cz + dz) for dz in range(a, -a, -1)] + \
           [(cx + dx, cz - a) for dx in range(a, -a, -1)] + [(cx - a, cz + dz) for dz in range(-a, a)]
    start = ring.index((cx, cz + a))
    ring = ring[start:] + ring[:start]
    steps = top - G
    for k in range(1, steps):
        sx, sz = ring[k % len(ring)]
        f.put(sx, G + k, sz, block("smooth_quartz"))
        for yy in range(G + k + 1, min(top + 2, G + k + 4)):
            f.put(sx, yy, sz, None)
        if k % 6 == 0:
            f.put(cx, G + k + 1, cz, light(12))
    # 上の床に、最後の段の上の穴
    for k in range(steps - 3, steps):
        sx, sz = ring[k % len(ring)]
        f.put(sx, top, sz, None)
    # 戸（南）
    opening(f, cx - 1, cz + r, cx + 1, cz + r, G + 1, 3)
    i = chest(f, cx, top + 1, cz, "south")
    f.chest_loot[i] = "amemaru:chests/floor10_deep"
    for (lx, lz) in ((cx + 2, cz - 2), (cx - 2, cz - 2)):
        f.put(lx, top + 1, lz, wall_block("diorite"))
        f.put(lx, top + 2, lz, lantern())


# ================================================================ 侍従の回廊（まん中）

def cloister(f):
    x0, z0, x1, z1 = CLOISTER
    h = 12
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.reserved[x, z] = True
            edge = x in (x0, x1) or z in (z0, z1)
            f.put(x, G, z, block("polished_diorite") if (x // 4 + z // 4) % 2 else block("smooth_quartz"))
            for y in range(G + 1, G + h):
                f.put(x, y, z, stone(x, y, z, PALE_STONE, 20) if edge else None)
            f.put(x, G + h, z, stone(x, G + h, z, PALE_STONE, 21) if (x + z) % 9 else block("light_blue_stained_glass"))
    # 列柱（2列）
    for z in range(z0 + 6, z1 - 4, 8):
        for x in (x0 + 16, x1 - 16):
            for y in range(G + 1, G + h):
                f.put(x, y, z, block("quartz_pillar", axis="y"))
            f.put(x, G + 6, z + 1, block("soul_wall_torch", facing="south"))
    # 回廊の戸：南（参道の灯の先）・西（町）・東（庭）・北（広場）
    opening(f, 278, z1, 298, z1, G + 1, 7)
    opening(f, x0, 368, x0, 378, G + 1, 5)
    opening(f, x1, 368, x1, 378, G + 1, 5)
    opening(f, 278, z0, 298, z0, G + 1, 7)
    for x in range(232, x0):
        for z in range(368, 379):
            f.put(x, G, z, block("polished_diorite"))
    for x in range(x1 + 1, 347):
        for z in range(368, 379):
            f.put(x, G, z, block("polished_diorite"))
    # 侍従の詰所（休み処）：西の部屋のたき火
    wx0, wz0, wx1, wz1 = x0 + 1, 412, x0 + 14, 444
    wall_x(f, wx0, wx1, wz0, G + 1, G + h - 1, 22)
    wall_z(f, wz0, wz1, wx1, G + 1, G + h - 1, 22)
    opening(f, wx1, 426, wx1, 430, G + 1, 4)
    campfire(f, wx0 + 6, G + 1, 428)
    f.route["fire"] = (wx0 + 6, G + 1, 428)
    for (bx, bz) in ((wx0 + 2, 418), (wx0 + 2, 438)):
        f.put(bx, G + 1, bz, block("white_bed", facing="east", part="foot", occupied=False))
        f.put(bx + 1, G + 1, bz, block("white_bed", facing="east", part="head", occupied=False))
    statue(f, wx0 + 9, G + 1, 420, "maid", "serve", 90.0)
    wall_sign(f, wx1 - 1, G + 2, 425, "east", ["侍従の詰所", "", "たき火のそばで", "ひと息つける"])
    # 北の庭（侍従長のいる所。温もりの灯の台が2つ）
    cx, cz = (x0 + x1) // 2, z0 + 18
    for x in range(cx - 14, cx + 15):
        for z in range(cz - 12, cz + 13):
            if math.hypot(x - cx, z - cz) < 12.5:
                f.put(x, G, z, block("blue_ice") if math.hypot(x - cx, z - cz) < 4 else block("calcite"))
    for (bx, bz) in ((cx - 16, cz), (cx + 16, cz)):
        brazier(f, bx, bz, "head_attendant")
    chest(f, cx + 8, G + 1, cz - 14, "south", guardian="head_attendant")
    f.guardians.append({"id": "head_attendant", "enemy": "amemaru:forgotten_attendant",
                        "variant": "amemaru:forgotten_attendant_head", "pos": [cx + 0.5, G + 1, cz + 0.5], "respawn_seconds": 300,
                        "activation": 30, "pillar": -1})
    sign(f, cx - 6, G + 1, cz + 14, 0, ["回廊の北の庭", "", "侍従長が", "女王の衣を守る"])
    # 中継の灯（回廊の南）
    waypoint(f, "cloister", "侍従の回廊の灯", (x0 + x1) // 2 + 4, G + 1, z1 - 8, 180)
    light_grid(f, x0, z0, x1, z1, G + 7, 7, 12)
    frost(f, x0 + 1, z0 + 1, x1 - 1, z1 - 1, G + 1, 0.03, 3)
    f.story_zones.append({"id": "cloister", "box": [x0, G, z0, x1, G + h, z1]})


def brazier(f, x, z, owner):
    """温もりの灯の台（右クリックで、温もりの灯を手にとる）"""
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            f.put(x + dx, G, z + dz, block("polished_blackstone_bricks"))
            for yy in range(G + 1, G + 4):
                f.put(x + dx, yy, z + dz, None)
            f.reserved[x + dx, z + dz] = True
    f.put(x, G + 1, z, block("amemaru:warmth_brazier"), thing(len(f.braziers), owner))
    f.braziers.append({"owner": owner, "pos": [x, G + 1, z]})


# ================================================================ 記憶喰いの洞（西の近道）

CAVE_DEN = (64, 268)                 # 追跡のできごとの巣（洞の南の、白いねぐら）
CAVE_SPOTS = [(150, 470), (90, 360), (200, 430)]


def cave(f):
    x0, z0, x1, z1 = CAVE
    for x in range(x0 - 2, x1 + 3):
        for z in range(z0 - 2, z1 + 3):
            if not (0 <= x < SIZE and 0 <= z < SIZE):
                continue
            inside = x0 <= x <= x1 and z0 <= z <= z1
            if not inside:
                continue
            f.reserved[x, z] = True
            wall = x in (x0, x1) or z in (z0, z1)
            f.put(x, G, z, block("packed_ice") if R.at(x, z, 70) < 0.7 else block("snow_block"))
            for y in range(G + 1, CAVE_TOP):
                f.put(x, y, z, block(R.pick(CLIFF, x, y, z, 71)) if wall else None)
            f.put(x, CAVE_TOP, z, block(R.pick(CLIFF, x, CAVE_TOP, z, 72)))
            f.put(x, CAVE_TOP + 1, z, block("packed_ice"))
            # つらら
            if not wall and R.at(x, z, 73) < 0.03:
                f.put(x, CAVE_TOP - 1, z, block("pointed_dripstone", vertical_direction="down", thickness="tip",
                                                  waterlogged=False))
    # 氷の柱（洞を区切る）
    for k in range(28):
        px = x0 + 6 + int(R.at(k, 1, 74) * (x1 - x0 - 12))
        pz = z0 + 6 + int(R.at(k, 2, 74) * (z1 - z0 - 12))
        if abs(pz - 210) < 6:
            continue
        r = 1 + int(R.at(k, 3, 74) * 2)
        for x in range(px - r, px + r + 1):
            for z in range(pz - r, pz + r + 1):
                if math.hypot(x - px, z - pz) <= r:
                    for y in range(G + 1, CAVE_TOP):
                        f.put(x, y, z, block("blue_ice") if (y + k) % 4 else block("packed_ice"))
    # 口：南（町から）と東（広場へ）
    for x in range(60, 105):
        for z in range(z1 - 1, z1 + 1):
            for y in range(G + 1, G + 6):
                f.put(x, y, z, None)
    for x in range(x1 - 1, 151):
        for z in range(196, 223):
            for y in range(G + 1, G + 6):
                f.put(x, y, z, None)
            f.put(x, G, z, block("packed_ice"))
    # 記憶喰いのねぐら（白い塊。巣のそばに、食べ残された記憶の欠片）
    for (nx, nz) in ((50, 180), (110, 170), (40, 240), (120, 250)):
        for x in range(nx - 3, nx + 4):
            for z in range(nz - 3, nz + 4):
                if math.hypot(x - nx, z - nz) < 3.2:
                    f.put(x, G, z, block("white_wool") if R.at(x, z, 75) < 0.6 else block("white_concrete_powder"))
        f.put(nx, G + 1, nz, block("amethyst_cluster", facing="up", waterlogged=False))
    # 大食らい（名のある魔物）の間：洞のまん中
    gx, gz = 82, 206
    for x in range(gx - 9, gx + 10):
        for z in range(gz - 9, gz + 10):
            d = math.hypot(x - gx, z - gz)
            if d < 9:
                f.put(x, G, z, block("white_concrete") if d < 3 else block("snow_block"))
                for y in range(G + 1, CAVE_TOP):
                    f.put(x, y, z, None)
    chest(f, gx - 6, G + 1, gz - 6, "east", guardian="glutton")
    f.guardians.append({"id": "glutton", "enemy": "amemaru:memory_eater", "variant": "amemaru:memory_eater_glutton",
                        "pos": [gx + 0.5, G + 1, gz + 0.5], "respawn_seconds": 300, "activation": 26, "pillar": -1})
    # 追跡のできごとの巣（南の口のそば）
    dx, dz = CAVE_DEN
    for x in range(dx - 2, dx + 3):
        for z in range(dz - 2, dz + 3):
            f.put(x, G, z, block("white_wool"))
            for y in range(G + 1, G + 4):
                f.put(x, y, z, None)
    f.route["den"] = (dx, G + 1, dz)
    for (x, z) in CAVE_SPOTS:
        for yy in range(G + 1, G + 4):
            f.put(x, yy, z, None)
        f.reserved[x, z] = True
    light_grid(f, x0, z0, x1, z1, G + 5, 8, 9)
    sign(f, 98, G + 1, 292, 8, ["記憶喰いの洞", "", "近道。倒れた記憶喰いは", "まわりの力を消す"])
    f.story_zones.append({"id": "cave", "box": [x0, G, z0, x1, CAVE_TOP, z1]})


# ================================================================ 三つの灯の広場

PLAZA_LAMPS = [("plaza_w", "西の記憶の灯", 180, 232), ("plaza_c", "まん中の記憶の灯", 288, 252), ("plaza_e", "東の記憶の灯", 396, 232)]


def plaza(f):
    x0, z0, x1, z1 = PLAZA
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            ring = (x + z) % 6 == 0
            f.put(x, G, z, block("calcite") if ring else block("polished_diorite") if (x // 6 + z // 6) % 2 else block("smooth_quartz"))
    # 3つの記憶の灯（みんなで分かれて、同じころにともす）
    for (lid, name, lx, lz) in PLAZA_LAMPS:
        memory_lamp(f, lid, name, lx, lz, group="great_gate")
        sign(f, lx - 4, G + 1, lz + 4, 0, [name, "", "3つの灯を", "同じころにともす"])
    # 舞踏会の記憶（踊りのさなかで止まった貴族たち）
    for k in range(10):
        a = k / 10 * 2 * math.pi
        sx, sz = int(288 + math.cos(a) * 26), int(228 + math.sin(a) * 18)
        statue(f, sx, G + 1, sz, "noble_man" if k % 2 == 0 else "noble_woman", "dance_lead" if k % 2 == 0 else "dance_follow",
               float((k * 36 + 90) % 360))
    # 忘却の大門（北。3つの灯がそろうと開く）
    for x in range(266, 311):
        for y in range(G + 1, G + 16):
            for z in (162, 163):
                if x < 276 or x > 300 or y > G + 10:
                    f.put(x, y, z, stone(x, y, z, PALE_STONE, 30))
    f.gate_box = ice_door(f, 276, G + 1, 162, 300, G + 10, 163, "packed_ice")
    for (dx, skin) in ((-14, "royal_guard"), (14, "royal_guard")):
        statue(f, 288 + dx, G + 1, 168, skin, "guard", 180.0)
    # 中継の灯（広場の南）
    waypoint(f, "plaza", "三つの灯の広場の灯", 292, G + 1, 284, 180)
    for (lx, lz) in ((150, 180), (426, 180), (150, 282), (426, 282), (230, 200), (346, 200)):
        lamp_post(f, lx, lz, G)
    shards(f, x0, z0, x1, z1, 0.003, 3)
    light_grid(f, x0, z0, x1, z1, G + 7, 10, 11)
    sign(f, 296, G + 1, 288, 8, ["三つの灯の広場", "", "灯をそろえると", "忘却の大門が開く"])
    f.story_zones.append({"id": "plaza", "box": [x0, G, z0, x1, G + 12, z1]})


# ================================================================ 玉座の前庭

def forecourt(f):
    x0, z0, x1, z1 = FORE
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.reserved[x, z] = True
            f.put(x, G, z, block("smooth_quartz") if (x + z) % 2 else block("polished_diorite"))
    for z in range(z0, z1 + 1, 6):
        for x in (x0, x1):
            for y in range(G + 1, G + 7):
                f.put(x, y, z, block("quartz_pillar", axis="y"))
    # 前庭のたき火（休み処）
    campfire(f, x0 + 10, G + 1, 140)
    f.route["fire2"] = (x0 + 10, G + 1, 140)
    for (bx, bz) in ((x0 + 6, 136), (x0 + 14, 144)):
        f.put(bx, G + 1, bz, slab("birch"))
    # 女王の碑（石板。ボスの手がかり）
    f.put(x1 - 10, G + 1, 140, block("chiseled_stone_bricks"))
    f.put(x1 - 10, G + 2, 140, block("quartz_pillar", axis="y"))
    f.route["tablet"] = (x1 - 10, G + 1, 140)
    sign(f, x1 - 10, G + 1, 143, 0, ["女王の碑", "", "近づくと読める", ""])
    # 侍従の控えの札（22章の手がかり：女王への手紙は、侍従が玉座へ届けた）
    sign(f, 300, G + 1, 124, 4, ["侍従の控え", "", "陛下への書簡は", "玉座へお届けすること"])
    # 封印（玉座の間の口）
    for x in range(280, 297):
        for y in range(G + 1, G + 8):
            f.put(x, y, 117, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                 "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, 117))
    for x in range(280, 297):
        for z in range(112, 121):
            f.put(x, G, z, block("smooth_quartz"))
            if z != 117:
                for y in range(G + 1, G + 7):
                    f.put(x, y, z, None)
    sign(f, 278, G + 1, 121, 0, ["忘却の玉座", "", "女王が待つ", ""])
    light_grid(f, x0, z0, x1, z1, G + 6, 7, 12)
    f.story_zones.append({"id": "forecourt", "box": [x0, G, z0, x1, G + 8, z1]})


# ================================================================ 忘却の玉座の間（ボス。レイド最大18人）

ARENA_LAMPS = [(266, 44), (310, 44), (262, 84), (314, 84)]       # 全忘却の4つの記憶の灯
ARENA_BRAZIERS = [(244, 64), (332, 64), (274, 104), (302, 104)]  # 温もりの灯の台（凍った人を溶かす）


def arena(f):
    cx, cz = ARENA
    r = ARENA_R
    for x in range(cx - r - 4, cx + r + 5):
        for z in range(cz - r - 4, cz + r + 5):
            d = math.hypot(x - cx, z - cz)
            if d >= r + 3.5 or not (0 <= x < SIZE and 0 <= z < SIZE):
                continue
            f.reserved[x, z] = True
            for y in range(G - 3, G):
                f.put(x, y, z, block("packed_ice"))
            if d >= r + 0.5:
                # 高い氷の壁（上は開いていて、オーロラが見える）
                for y in range(G, G + 26):
                    f.put(x, y, z, block(R.pick(ICE_WALL, x, y, z, 90)) if y < G + 24 else block("smooth_quartz"))
                continue
            ring = int(d) % 9
            st = "blue_ice" if ring == 0 else "smooth_quartz" if ring in (1, 8) else \
                "polished_diorite" if (int(math.degrees(math.atan2(z - cz, x - cx)) / 12) % 2) else "calcite"
            f.put(x, G, z, block(st))
            for y in range(G + 1, G + 40):
                f.put(x, y, z, None)
    # 柱（10本。オーロラへ伸びる白い柱。上に記憶の欠片）
    for k in range(10):
        a = k / 10 * 2 * math.pi + math.pi / 10
        px, pz = int(round(cx + math.cos(a) * 42)), int(round(cz + math.sin(a) * 42))
        if pz < cz - 30:
            continue
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                for y in range(G + 1, G + 20):
                    f.put(px + dx, y, pz + dz, block("quartz_pillar", axis="y") if dx == 0 or dz == 0 else block("packed_ice"))
        f.put(px, G + 20, pz, block("end_rod", facing="up"))
        f.put(px, G + 10, pz + (2 if pz < cz else -2), light(14))
    # 玉座の段（北）と玉座
    tx, tz = THRONE
    for x in range(tx - 12, tx + 13):
        for z in range(tz - 8, tz + 9):
            d = math.hypot((x - tx) / 1.4, z - tz)
            if d < 8.5:
                step = 3 if d < 3 else 2 if d < 5.5 else 1
                for y in range(G + 1, G + 1 + step):
                    f.put(x, y, z, block("smooth_quartz") if y < G + step else block("blue_ice") if d < 3 else block("quartz_bricks"))
    for y in range(G + 4, G + 12):
        for x in range(tx - 2, tx + 3):
            f.put(x, y, tz - 3, block("packed_ice") if abs(x - tx) < 2 else block("quartz_pillar", axis="y"))
    for x in range(tx - 2, tx + 3):
        if x != tx:
            f.put(x, G + 4, tz - 1, stairs("quartz", "north"))
    # 玉座の座（22章：9階の女王の書簡を、女王を倒す前にここへ届ける）
    f.put(tx, G + 4, tz - 1, block("amemaru:throne_seat", facing="south"), thing(0, "seat"))
    f.put(tx, G + 12, tz - 3, block("amethyst_cluster", facing="up", waterlogged=False))
    # 玉座の奥の通信の装置（NULLの通信記録。女王を倒すと読める）
    nx, nz = tx, tz - 9
    for x in range(nx - 2, nx + 3):
        for z in range(nz - 2, nz + 3):
            f.put(x, G, z, block("polished_deepslate"))
            for y in range(G + 1, G + 5):
                f.put(x, y, z, None)
    f.put(nx, G + 1, nz, block("amemaru:null_relay", facing="south"), thing(0, "null_relay"))
    f.relics.append({"id": "null_relay", "pos": [nx, G + 1, nz], "items": [], "flag": "amemaru:story/null_record",
                     "event": "amemaru:floor10/null_record", "record": "amemaru:f10_null_signal", "requires": "amemaru:ch2/queen_down"})
    for x in range(nx - 2, nx + 3):
        f.put(x, G + 5, nz - 2, block("crying_obsidian") if x == nx else block("polished_deepslate"))
    # 全忘却の4つの記憶の灯（女王の段の前に）
    for k, (lx, lz) in enumerate(ARENA_LAMPS):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                edge = max(abs(dx), abs(dz)) == 2
                f.put(lx + dx, G, lz + dz, block("polished_diorite" if edge else "smooth_quartz"))
        f.put(lx, G, lz, block("chiseled_quartz_block"))
        f.put(lx, G + 1, lz, block("amemaru:memory_lamp", lit=False), thing(100 + k, "arena"))
    # 温もりの灯の台（凍った人を溶かす灯）
    for (bx, bz) in ARENA_BRAZIERS:
        brazier(f, bx, bz, "queen")
    # 南の口（前庭から）
    for x in range(280, 297):
        for z in range(cz + r - 1, cz + r + 5):
            for y in range(G + 1, G + 8):
                f.put(x, y, z, None)
            f.put(x, G, z, block("smooth_quartz"))
    # 出口の円と次の階への円（玉座の段の前）
    ex, ez = cx - NEXT_DX, tz + 14
    return_circle(f, ex, G, ez)
    next_circle(f.put, ex + NEXT_DX, G, ez)
    f.exit_circle = (ex, ez)
    # 灯（壁ぞいと、頭の少し上）
    for k in range(36):
        a = k / 36 * 2 * math.pi
        x = int(round(cx + math.cos(a) * (r - 1)))
        z = int(round(cz + math.sin(a) * (r - 1)))
        f.put(x, G + 6, z, light(13))
    light_grid(f, cx - r + 4, cz - r + 4, cx + r - 4, cz + r - 4, G + 5, 8, 13)
    shards(f, cx - r, cz - r, cx + r, cz + r, 0.004, 9)
    f.boss_marks = {
        "lamps": [[x, G + 1, z] for (x, z) in ARENA_LAMPS],
        "braziers": [[x, G + 1, z] for (x, z) in ARENA_BRAZIERS],
        "adds": [[int(round(cx + math.cos(k / 6 * 2 * math.pi) * 36)), G + 1,
                  int(round(cz + math.sin(k / 6 * 2 * math.pi) * 36))] for k in range(6)],
        "throne": [[tx, G + 4, tz]],
        "seat": [[tx, G + 4, tz - 1]],
        "arena_center": [[cx, G, cz]],
    }
    f.story_zones.append({"id": "throne", "box": [cx - r, G, cz - r, cx + r, G + 20, cz + r]})


# ================================================================ 道中（休み処・石板・できごと）

QUEEN_TEXT = ("忘れなさい、と女王は言う。けれど、印を受けた者は、仲間の手で思い出せる。凍った者は、温もりの灯で溶ける。"
              "すべてが白く消えるときは、違う組の者と、記憶の灯のもとへ。ひとりの記憶は消えても、ふたりの記憶は消えない。")
NOTES_TEXT = ("王女さまは、白い声がくる前の晩も、いつもの歌をうたっていた。わたしは歌の名前を、もう思い出せない。けれど、"
              "王女さまと誰かが一緒に歌うと、灯が明るくなったことだけは覚えている。ひとりでは、灯は暗いままだった。")


def route_json(f):
    fx, fy, fz = f.route["fire"]
    gx2, gy2, gz2 = f.route["fire2"]
    dx, dy, dz = f.route["den"]
    ax, ay, az = f.route["lamp"]
    return {
        "rest_spots": [{"id": "attendant_room", "name": "侍従の詰所", "pos": [fx, fy, fz], "radius": 5.0},
                       {"id": "forecourt_fire", "name": "前庭のたき火", "pos": [gx2, gy2, gz2], "radius": 5.0}],
        "tablets": [
            {"pos": list(f.route["tablet"]), "title": "女王の碑", "text": QUEEN_TEXT},
            {"pos": list(f.route["notes"]), "title": "侍従の手記", "text": NOTES_TEXT},
        ],
        "chases": [{
            "id": "crown_shard", "name": "冠のかけらを抱えた記憶喰い", "enemy": "amemaru:memory_eater",
            "variant": "amemaru:memory_eater_carrier", "spots": [[x, G + 1, z] for (x, z) in CAVE_SPOTS],
            "den": [dx, dy, dz], "activation": 44, "notice": 12, "respawn_seconds": 240, "exp": 180,
            "items": [{"item": "amemaru:memory_shard", "count": 2}, {"item": "amemaru:aurora_ice", "count": 2},
                      {"item": "amemaru:crown_shard", "count": 1}],
            "escaped": "%sは、記憶喰いの洞のねぐらへ逃げこんだ……",
            "caught": "%sに追いついた！ 抱えていた冠のかけらの中に、小さな人影が見えた",
        }],
        "defenses": [{
            "id": "garden_lamp", "name": "庭の記憶の灯の守り", "altar": [ax, ay, az], "radius": 26, "reach": 7, "seconds": 60,
            "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:memory_eater", "count": 2},
                      {"at": 10, "enemy": "amemaru:forgotten_attendant", "count": 1},
                      {"at": 20, "enemy": "amemaru:memory_eater", "count": 2},
                      {"at": 30, "enemy": "amemaru:forgotten_attendant", "count": 2},
                      {"at": 36, "enemy": "amemaru:ice_bud", "count": 2},
                      {"at": 42, "enemy": "amemaru:memory_eater", "count": 2}],
            "spawns": [[x, G + 1, z] for (x, z) in f.route["lamp_spawns"]],
            "exp": 260,
            "items": [{"item": "amemaru:memory_shard", "count": 3}, {"item": "amemaru:aurora_ice", "count": 2},
                      {"item": "amemaru:attendant_cord", "count": 2}],
            "offering": "amemaru:crown_shard",
            "start": "灯を守れ！ %s秒、灯のそばに記憶喰いを寄せつけるな",
            "done": "%sを守りきった！ 灯の光に、庭で遊んでいた子どもたちの笑い声が、少しだけ戻った",
            "failed": "%sの灯が、記憶喰いに食べられてしまった……",
        }],
    }


# ================================================================ 敵の出る所

# (id, 敵, x, y, z, 半径, 最大, 湧きなおし秒, (組の最小, 最大), 近づく距離)
SPAWNS = [
    # 白い参道
    ("ent_attendants", "forgotten_attendant", 288, G + 1, 506, 10, 2, 90, (1, 2), 32),
    # 凍った記憶の町
    ("town_attendants_n", "forgotten_attendant", 120, G + 1, 340, 16, 3, 90, (1, 2), 36),
    ("town_attendants_s", "forgotten_attendant", 150, G + 1, 440, 16, 3, 90, (1, 2), 36),
    ("town_eaters_w", "memory_eater", 70, G + 1, 420, 14, 3, 80, (1, 2), 34),
    ("town_eaters_e", "memory_eater", 200, G + 1, 470, 14, 2, 80, (1, 2), 34),
    ("town_buds", "ice_bud", 140, G + 1, 380, 18, 4, 120, (2, 3), 30),
    ("town_attendants_sq", "forgotten_attendant", 140, G + 1, 410, 8, 2, 90, (1, 1), 30),
    # 氷華の庭
    ("garden_buds_nw", "ice_bud", 390, G + 1, 350, 18, 4, 120, (2, 3), 30),
    ("garden_buds_se", "ice_bud", 500, G + 1, 480, 18, 4, 120, (2, 3), 30),
    ("garden_buds_sw", "ice_bud", 390, G + 1, 480, 16, 3, 120, (2, 3), 30),
    ("garden_attendants", "forgotten_attendant", 445, G + 1, 380, 16, 2, 90, (1, 2), 36),
    ("garden_eaters", "memory_eater", 500, G + 1, 360, 14, 3, 80, (1, 2), 34),
    # 侍従の回廊
    ("cloister_attendants_s", "forgotten_attendant", 288, G + 1, 420, 10, 3, 90, (1, 2), 30),
    ("cloister_attendants_m", "forgotten_attendant", 288, G + 1, 372, 10, 2, 90, (1, 2), 30),
    # 記憶喰いの洞
    ("cave_eaters_s", "memory_eater", 80, G + 1, 260, 14, 3, 80, (1, 2), 30),
    ("cave_eaters_n", "memory_eater", 80, G + 1, 160, 14, 3, 80, (1, 2), 30),
    ("cave_buds", "ice_bud", 120, G + 1, 230, 12, 3, 120, (1, 2), 26),
    # 三つの灯の広場
    ("plaza_attendants_w", "forgotten_attendant", 200, G + 1, 260, 16, 3, 90, (1, 2), 36),
    ("plaza_attendants_e", "forgotten_attendant", 376, G + 1, 260, 16, 3, 90, (1, 2), 36),
    ("plaza_eaters", "memory_eater", 288, G + 1, 200, 16, 3, 80, (1, 2), 36),
    ("plaza_buds", "ice_bud", 288, G + 1, 280, 14, 3, 120, (1, 2), 30),
]

# 日替わり（進行日ごとに、3通りから選ぶ。1つ目はもとのまま）【補完】
DAILY = {
    "town_attendants_n": [{}, {"center": (90, 360)}, {"center": (160, 350), "group": [1, 1]}],
    "town_eaters_w": [{}, {"center": (80, 480)}, {"center": (60, 380), "group": [2, 2]}],
    "garden_buds_nw": [{}, {"center": (420, 330)}, {"center": (380, 420), "group": [3, 3]}],
    "garden_eaters": [{}, {"center": (520, 420)}, {"center": (460, 330), "group": [1, 1]}],
    "plaza_attendants_w": [{}, {"center": (170, 200)}, {"center": (230, 280), "group": [1, 1]}],
    "plaza_eaters": [{}, {"center": (250, 190)}, {"center": (330, 190), "group": [2, 2]}],
}


def spawn_zones():
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        zone = {"id": id_, "enemy": "amemaru:" + enemy, "center": [x, y, z], "radius": radius, "max": max_,
                "respawn_seconds": respawn, "group": list(group), "activation": activation}
        daily = DAILY.get(id_)
        if daily:
            days = []
            for d in daily:
                e = {}
                if "center" in d:
                    e["center"] = [d["center"][0], y, d["center"][1]]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ つながる形（柵・塀・板ガラス・鉄格子）

NONSOLID_SUFFIX = ("_slab", "_stairs", "_carpet", "_candle", "_torch", "_sign", "_banner", "_trapdoor", "_bed", "_button",
                   "_pressure_plate")
NONSOLID = {"snow", "light", "lantern", "soul_lantern", "chain", "end_rod", "water", "lectern", "campfire", "soul_campfire",
            "flower_pot", "white_tulip", "lily_of_the_valley", "spruce_leaves", "amethyst_cluster", "pointed_dripstone"}


def connect_kind(name):
    if name is None:
        return None
    if name.endswith("_wall"):
        return "wall"
    if name.endswith("_pane") or name == "glass_pane":
        return "pane"
    if name.endswith("_fence"):
        return "fence"
    if name == "iron_bars":
        return "bars"
    return None


def finalize(f):
    def solid(n):
        return n is not None and n not in NONSOLID and not n.endswith(NONSOLID_SUFFIX) and not n.startswith("amemaru:")

    kinds = {}
    for i, st in enumerate(f.states):
        if st is not None:
            k = connect_kind(st[0])
            if k:
                kinds[i] = k
    if not kinds:
        return
    mask = np.isin(f.v, np.array(list(kinds.keys()), dtype=np.uint16))
    for x, y, z in zip(*np.nonzero(mask)):
        x, y, z = int(x), int(y), int(z)
        st = f.states[f.v[x, y, z]]
        name, kind = st[0], kinds[int(f.v[x, y, z])]
        sides = {}
        for face, (dx, dz) in (("north", (0, -1)), ("south", (0, 1)), ("east", (1, 0)), ("west", (-1, 0))):
            n = f.name_at(x + dx, y, z + dz)
            nk = connect_kind(n)
            ok = (nk is not None and (nk == kind or {nk, kind} <= {"pane", "bars"} or {nk, kind} <= {"wall"})) \
                or (kind == "fence" and nk == "fence") or (n is not None and solid(n) and nk is None)
            sides[face] = ok
        nbt = f.nbt.get((x, y, z))
        if kind == "wall":
            above = f.name_at(x, y + 1, z)
            straight = (sides["north"] and sides["south"] and not sides["east"] and not sides["west"]) or \
                       (sides["east"] and sides["west"] and not sides["north"] and not sides["south"])
            f.put(x, y, z, block(name, up=not straight or (above is not None and above not in ("snow",)), waterlogged=False,
                                 **{k: ("low" if v else "none") for k, v in sides.items()}), nbt)
        else:
            f.put(x, y, z, block(name, waterlogged=False, **sides), nbt)


# ================================================================ 階の定義

def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    return {
        "_comment": "塔の10階「忘却の玉座」（tools/mapgen/build_floor10.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 2,
        "name": "忘却の玉座",
        "chapter_title": "第2章　凍てついた記憶",
        "recommended_level": [40, 47],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor10/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:forgotten_queen",
            "name": "忘却の玉座の間",
            "spawn": {"pos": [THRONE[0] + 0.5, G + 4, THRONE[1] + 3.5], "yaw": 0},
            "arena": {"center": [cx + 0.5, G + 1, cz + 0.5], "radius": ARENA_R + 2.0, "y_min": G - 2, "y_max": G + 36},
            "seal": [[min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)]],
            "start_radius": 40,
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
        "pillars_done": "三つの記憶の灯がそろい、忘却の大門が、音もなく開いた……",
        "spawns": spawn_zones(),
        "guardians": f.guardians,
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 永遠のオーロラ（白い霧・オーロラの空・雪）
        "environment": {"fog": [36, 200], "fog_color": "#DCE6F2", "sky": "aurora", "weather": "snow"},
        "abyss_y": G - 10,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "lamps+guardians",
        "memory_lamps": {
            # 違う組の人と一緒に 2秒・同じ組だけ 5秒・ひとり 8秒（11月30日【補完】）
            "hold": {"mixed": 2.0, "same": 5.0, "solo": 8.0},
            "lamps": f.lamps,
            "groups": [{"id": "great_gate", "name": "忘却の大門", "lit_seconds": 40, "solo_lit_seconds": 240,
                        "opens": {"box": f.gate_box, "block": "minecraft:packed_ice"}}],
            "braziers": f.braziers,
        },
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


# ================================================================ 書き出し

def save_pieces(f, out_dir):
    os.makedirs(out_dir, exist_ok=True)
    names = [None] + [s for s in f.states[1:]]
    written = 0
    for px in range(SIZE // PIECE):
        for pz in range(SIZE // PIECE):
            sub = f.v[px * PIECE:(px + 1) * PIECE, :, pz * PIECE:(pz + 1) * PIECE]
            xs, ys, zs = np.nonzero(sub)
            order = np.lexsort((xs, zs, ys))
            palette, index = [], {}
            entries = []
            for k in order:
                x, y, z = int(xs[k]), int(ys[k]), int(zs[k])
                state = names[sub[x, y, z]]
                if state is None or state[0] == "air":
                    continue
                if state not in index:
                    index[state] = len(palette)
                    palette.append(state)
                e = {"state": Int(index[state]), "pos": List[Int]([Int(x), Int(y), Int(z)])}
                wx, wz = x + px * PIECE, z + pz * PIECE
                if (wx, y, wz) in f.nbt:
                    e["nbt"] = f.nbt[(wx, y, wz)]
                entries.append(Compound(e))
            pal = []
            for name, props in palette:
                c = {"Name": String(name if ":" in name else "minecraft:" + name)}
                if props:
                    c["Properties"] = Compound({k: String(v) for k, v in props})
                pal.append(Compound(c))
            root = nbtlib.File({
                "DataVersion": Int(DATA_VERSION),
                "size": List[Int]([Int(PIECE), Int(HEIGHT), Int(PIECE)]),
                "palette": List[Compound](pal),
                "blocks": List[Compound](entries),
                "entities": List[Compound]([]),
            }, gzipped=True)
            root.save(os.path.join(out_dir, "p%d_%d.nbt" % (px, pz)))
            written += 1
    return written


def build():
    f = Floor()
    terrain(f)
    fill_ground(f)
    edge_walls(f)
    arena(f)
    forecourt(f)
    plaza(f)
    cave(f)
    cloister(f)
    town(f)
    garden(f)
    entrance(f)
    finalize(f)
    # 12月5日：歩ける所の直し（落ちると出られない穴・意図しない奈落の縁・階の外へ出られる所。fixes/floor10.json）
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, 10)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor10") if out else os.path.join(RES, "structures", "map", "floor10")
    json_path = os.path.join(out, "floor10.json") if out else os.path.join(RES, "amemaru", "floors", "floor10.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "記憶の灯:", len(f.lamps),
          "温もりの灯の台:", len(f.braziers), "像:", len(f.statues), "見えない灯:", f.lights)
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor10_map.png"))


TOP_COLORS = {
    "snow_block": (240, 244, 250), "calcite": (223, 224, 220), "packed_ice": (140, 180, 232), "blue_ice": (110, 160, 240),
    "white_concrete": (252, 252, 252), "white_concrete_powder": (246, 246, 246), "smooth_quartz": (236, 230, 223),
    "quartz_bricks": (234, 229, 221), "polished_diorite": (192, 193, 194), "chiseled_quartz_block": (231, 226, 218),
    "quartz_pillar": (235, 230, 222), "diorite": (188, 188, 188), "spruce_planks": (114, 84, 48), "spruce_slab": (114, 84, 48),
    "white_wool": (234, 236, 236), "snow": (248, 250, 252), "white_tulip": (200, 230, 210), "lily_of_the_valley": (200, 230, 210),
    "spruce_leaves": (60, 90, 60), "polished_blackstone_bricks": (48, 42, 50), "amemaru:memory_lamp": (255, 210, 80),
    "amemaru:warmth_brazier": (255, 120, 40), "amemaru:tower_chest": (255, 160, 0), "amemaru:waypoint": (120, 230, 255),
    "amemaru:floor_seal": (255, 80, 200), "amemaru:village_statue": (200, 220, 240), "amemaru:throne_seat": (120, 200, 255),
    "amemaru:null_relay": (30, 30, 40), "polished_deepslate": (60, 60, 66), "white_carpet": (240, 240, 240),
}


def render_top(f, data, path, scale=2):
    """上から見た地図（いちばん上のブロックの色と高さの陰。湧く所・記憶の灯・宝箱・守り手・温もりの灯の台）"""
    from PIL import Image, ImageDraw  # noqa: PLC0415
    v = f.v
    ys = np.arange(HEIGHT)
    filled = v != 0
    for i, st in enumerate(f.states):
        if st is not None and st[0] in ("light", "end_rod", "amethyst_cluster", "light_blue_stained_glass", "white_stained_glass"):
            filled &= v != i
    top = np.where(filled.any(axis=1), HEIGHT - 1 - np.argmax(filled[:, ::-1, :], axis=1), 0)
    rgb = np.zeros((SIZE, SIZE, 3))
    cache = {}
    for x in range(SIZE):
        for z in range(SIZE):
            idx = int(v[x, top[x, z], z])
            if idx not in cache:
                st = f.states[idx]
                name = st[0] if st else "air"
                col = TOP_COLORS.get(name)
                if col is None:
                    h = abs(hash(name)) % 997
                    col = (120 + h % 100, 120 + (h // 7) % 100, 140 + (h // 13) % 100)
                cache[idx] = col
            rgb[x, z] = cache[idx]
    shade = 1.0 + np.clip((top - G) * 0.01, -0.3, 0.3)
    rgb = np.clip(rgb * shade[:, :, None], 0, 255)
    img = Image.fromarray(rgb.transpose(1, 0, 2).astype(np.uint8), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"forgotten_attendant": (120, 80, 255), "memory_eater": (255, 80, 80), "ice_bud": (0, 200, 120)}
    for zn in data["spawns"]:
        cx, _, cz = zn["center"]
        r = zn["radius"]
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((cx - r) * scale, (cz - r) * scale, (cx + r) * scale, (cz + r) * scale), outline=col, width=2)
    for lamp in data["memory_lamps"]["lamps"]:
        x, _, z = lamp["pos"]
        dr.ellipse(((x - 5) * scale, (z - 5) * scale, (x + 5) * scale, (z + 5) * scale), outline=(255, 200, 0), width=3)
    for c in data["chests"]:
        x, _, z = c["pos"]
        dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 140, 0), width=2)
    for g in data["guardians"]:
        x, _, z = g["pos"]
        dr.rectangle(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 0, 0), width=3)
    for b in data["memory_lamps"]["braziers"]:
        x, _, z = b["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 90, 0), width=3)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 255, 255), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
