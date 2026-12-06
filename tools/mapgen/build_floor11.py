"""塔の11階「灼熱の坑道」の地形と道中とボスの大空洞を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor11.json）を
書き出す（11月30日。その10。第3章のはじめ。改善計画 B-8「10〜20階に使う設計基準」の第3章の物差しで作る）。

Phase 0-A 9章の11階（確定）：溶岩の川が流れる深い坑道。トロッコの線路と古代の巨大な掘削機。壁には結晶の鉱脈。雑魚は掘削ゴーレム・
溶岩トカゲ・火喰いコウモリ・坑夫の残響（手を止めずに掘り続ける亡霊。近づくと「ここで、なにを掘ってたんだっけ」）・爆ぜ岩（岩に化けていて、
近づくと爆発）。ボスは掘削機兵グランドボーラー（線路を切り替えてトロッコをぶつけると装甲が剥がれる。溶岩が満ちてくるフェーズ）。
ギミックはトロッコの線路切り替え（分かれ道ごとに担当を決める）と熱ゲージ（熱い場所に長くいると動きが鈍る。冷気の魔法や休憩所で
冷やし合う）。古代記録「採掘記録」。11日目（坑道の壁にエミルの刻印が見つかり、ドランが動揺する）。ロストの侵食：掘り尽くされた鉱脈が
白い空洞になっている。第3章の色は赤橙・真鍮・黒曜石・青い回路。

使い方:
  python3 tools/mapgen/build_floor11.py                        # Modの structures/map/floor11/ と floors/floor11.json を書き直す
  python3 tools/mapgen/build_floor11.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（11月30日【補完】。docs/phase8_mine.md）：
  - 816×816、高さ128。坑道の床は y40（立つのは 41）。上は岩の天井（ふつう床から9〜30）。ボスの大空洞は床が y30
  - 区画（13）：坑口（入口）→ 第一坑道（本線）・採石場（西）・坑夫の休み処（東。冷たい泉）・エミルの坑（東のはし）→ 溶岩の川
    （大橋と西の古い橋）・結晶の鉱脈の回廊（西。採掘事務所の跡）・掘削機の墓場（東）→ 白い空洞（北西。深い所）・選鉱場（線路の
    切り替え。砕石機に荷車が届くと北の大扉が開く）・火喰いの巣（北東）→ 深部への坂 → 掘削の大空洞（ボス）
  - 熱（heat）：溶岩の川・火喰いの巣・掘削機の墓場・大空洞は熱い。冷たい泉と休み処で冷える
  - 封印は「選鉱場の大扉が開いた（みんな。その日のうち）＋名のある魔物2体（人ごと）」（tracks+guardians）
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mapgen.world import DATA_VERSION, block, sign_nbt  # noqa: E402
from mapgen.tower import NEXT_DX  # noqa: E402

import nbtlib  # noqa: E402
from nbtlib.tag import Compound, Int, List, String  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")

FLOOR = 11
SIZE = 816
HEIGHT = 128
PIECE = 48
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
G = 40                  # 坑道の床のブロック（立つのは 41）
AF = G - 10             # ボスの大空洞の床（立つのは 31）
ROOF = G + 46           # 岩の上の面（これより上は空気）
CHEST_LOOT = "amemaru:chests/floor11_mine"

ENTRY = (408, 792)
ENT = (344, 722, 472, 800)          # 坑口の広場
MAIN = (400, 584, 416, 722)         # 第一坑道（本線）
QUARRY = (48, 600, 300, 792)        # 採石場（西）
CAMP = (520, 624, 684, 780)         # 坑夫の休み処（東）
EMIL = (704, 600, 790, 792)         # エミルの坑（東のはし。細い坑道）
RIVER = (300, 440, 520, 584)        # 溶岩の川の谷
LAVA_Z = (492, 520)                 # 溶岩の流れ（z）
GALLERY = (48, 380, 280, 580)       # 結晶の鉱脈の回廊（西）
YARD_GV = (540, 384, 792, 584)      # 掘削機の墓場（東）
HOLLOWS = (40, 120, 300, 360)       # 白い空洞（北西）
YARD = (320, 236, 500, 412)         # 選鉱場
ROOST = (520, 150, 792, 360)        # 火喰いの巣（北東）
RAMP = (398, 140, 418, 227)         # 深部への坂（北のはしは大空洞に入る）
ARENA = (408, 88)                   # 掘削の大空洞のまん中
ARENA_R = 56
RING_R = 44                         # 大空洞の線路の輪の半径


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


R = Rand(1111)

ROCK = [("deepslate", 40), ("cobbled_deepslate", 14), ("tuff", 16), ("blackstone", 12), ("basalt", 10), ("smooth_basalt", 8)]
MINE_FLOOR = [("tuff", 26), ("cobbled_deepslate", 22), ("gravel", 16), ("coarse_dirt", 10), ("deepslate", 14), ("andesite", 12)]
SLAG = [("blackstone", 34), ("smooth_basalt", 26), ("basalt", 20), ("magma_block", 4), ("polished_blackstone", 16)]
CRYSTAL = [("calcite", 40), ("smooth_basalt", 24), ("amethyst_block", 18), ("tuff", 18)]
WHITE = [("white_concrete", 38), ("white_concrete_powder", 22), ("calcite", 22), ("bone_block", 8), ("smooth_quartz", 10)]
QUARRY_FLOOR = [("andesite", 26), ("stone", 22), ("gravel", 22), ("tuff", 18), ("cobblestone", 12)]
CAMP_FLOOR = [("dark_oak_planks", 40), ("spruce_planks", 30), ("packed_mud", 30)]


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


class Floor:
    def __init__(self):
        self.v = np.zeros((SIZE, HEIGHT, SIZE), dtype=np.uint16)
        self.states = [None]
        self.index = {}
        self.nbt = {}
        self.play = np.zeros((SIZE, SIZE), dtype=bool)
        self.fh = np.full((SIZE, SIZE), G, dtype=np.int32)       # 床のブロックの高さ
        self.ch = np.full((SIZE, SIZE), G + 9, dtype=np.int32)   # 天井のいちばん下の空気の高さ
        self.style = np.zeros((SIZE, SIZE), dtype=np.uint8)
        self.reserved = np.zeros((SIZE, SIZE), dtype=bool)
        self.lava = []               # (x0, y0, z0, x1, y1, z1)
        self.chests = []
        self.waypoints = []
        self.guardians = []
        self.seal_cells = []
        self.story_zones = []
        self.relics = []
        self.travel_stone = None
        self.exit_circle = None
        self.boss_marks = {}
        self.lights = 0
        self.route = {}
        self.chest_loot = {}
        self.chest_choice = {}
        self.lines = []              # 線路（tracks.lines）
        self.heat_zones = []
        self.cool_spots = []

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


def fence(wood):
    return block(wood + "_fence", north=False, south=False, east=False, west=False, waterlogged=False)


def lantern(hanging=False, soul=False):
    return block("soul_lantern" if soul else "lantern", hanging=hanging, waterlogged=False)


def light(level=12):
    return block("light", level=level, waterlogged=False)


def chain():
    return block("chain", axis="y", waterlogged=False)


def log(name, axis="y"):
    return block(name, axis=axis)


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


def stone_at(table, x, y, z, salt=0):
    return block(R.pick(table, x, y, z, salt))


def campfire(f, x, y, z):
    f.put(x, y, z, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))


# ================================================================ 2Dの形（歩ける所・床と天井の高さ・床の模様）

S_MINE, S_SLAG, S_CRYSTAL, S_WHITE, S_QUARRY, S_CAMP, S_ARENA, S_YARD, S_ROOST = 1, 2, 3, 4, 5, 6, 7, 8, 9
STYLE_TABLE = {S_MINE: MINE_FLOOR, S_SLAG: SLAG, S_CRYSTAL: CRYSTAL, S_WHITE: WHITE, S_QUARRY: QUARRY_FLOOR,
               S_CAMP: CAMP_FLOOR, S_ARENA: SLAG, S_YARD: MINE_FLOOR, S_ROOST: SLAG}


def carve_rect(f, box, floor=G, ceil=9, style=S_MINE, dome=0, noise=0.0, salt=0):
    """箱を歩ける所にする（床の高さ floor・天井は床から ceil。dome があると、真ん中ほど天井が高い）"""
    x0, z0, x1, z1 = box
    xs = np.arange(x0, x1 + 1)
    zs = np.arange(z0, z1 + 1)
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    was = f.play[x0:x1 + 1, z0:z1 + 1].copy()
    f.play[x0:x1 + 1, z0:z1 + 1] = True
    f.fh[x0:x1 + 1, z0:z1 + 1] = floor
    edge = np.minimum(np.minimum(X - x0, x1 - X), np.minimum(Z - z0, z1 - Z)).astype(float)
    top = floor + ceil + dome * np.clip(edge / max(1.0, min(x1 - x0, z1 - z0) / 2.0), 0.0, 1.0) ** 0.6
    if noise:
        top = top + noise * np.sin(X * 0.21 + salt) * np.cos(Z * 0.17 + salt * 2)
    top = np.round(top).astype(np.int32)
    old = f.ch[x0:x1 + 1, z0:z1 + 1]
    f.ch[x0:x1 + 1, z0:z1 + 1] = np.where(was, np.maximum(old, top), top)
    f.style[x0:x1 + 1, z0:z1 + 1] = style


def carve_disk(f, cx, cz, r, floor=G, ceil=9, style=S_MINE, dome=0):
    x0, x1 = max(0, int(cx - r - 1)), min(SIZE - 1, int(cx + r + 1))
    z0, z1 = max(0, int(cz - r - 1)), min(SIZE - 1, int(cz + r + 1))
    xs = np.arange(x0, x1 + 1) + 0.5
    zs = np.arange(z0, z1 + 1) + 0.5
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    d = np.hypot(X - cx - 0.5, Z - cz - 0.5)
    m = d < r
    was = f.play[x0:x1 + 1, z0:z1 + 1].copy()
    f.play[x0:x1 + 1, z0:z1 + 1] |= m
    f.fh[x0:x1 + 1, z0:z1 + 1] = np.where(m, floor, f.fh[x0:x1 + 1, z0:z1 + 1])
    top = np.round(floor + ceil + dome * (1.0 - np.clip(d / r, 0.0, 1.0)) ** 0.7).astype(np.int32)
    old = f.ch[x0:x1 + 1, z0:z1 + 1]
    f.ch[x0:x1 + 1, z0:z1 + 1] = np.where(m, np.where(was, np.maximum(old, top), top), old)
    f.style[x0:x1 + 1, z0:z1 + 1] = np.where(m, style, f.style[x0:x1 + 1, z0:z1 + 1])


def carve_line(f, pts, w=4, floor=G, ceil=8, style=S_MINE):
    """坑道（折れ線。幅は 2w+1）"""
    for (ax, az), (bx, bz) in zip(pts, pts[1:]):
        steps = max(abs(bx - ax), abs(bz - az))
        for k in range(steps + 1):
            x = round(ax + (bx - ax) * k / max(1, steps))
            z = round(az + (bz - az) * k / max(1, steps))
            carve_rect(f, (x - w, z - w, x + w, z + w), floor=floor, ceil=ceil, style=style)


def layout(f):
    """区画と坑道の形（2D）"""
    # 坑口の広場と、第一坑道
    carve_rect(f, ENT, ceil=12, dome=10, style=S_MINE)
    carve_rect(f, MAIN, ceil=9, style=S_YARD)
    # 採石場（西。段になった大きな穴）と、坑口からの坑道
    carve_rect(f, QUARRY, ceil=14, dome=18, style=S_QUARRY, noise=2.0, salt=3)
    carve_line(f, [(344, 752), (300, 752)], w=4)
    # 坑夫の休み処（東）と、エミルの坑
    carve_rect(f, CAMP, ceil=11, dome=8, style=S_CAMP)
    carve_line(f, [(472, 752), (520, 752)], w=4)
    carve_line(f, [(684, 700), (716, 700), (716, 760), (760, 760), (760, 640)], w=3, ceil=7)
    # 溶岩の川の谷（南の岸・流れ・北の岸）
    carve_rect(f, RIVER, ceil=20, dome=16, style=S_SLAG, noise=2.5, salt=5)
    # 結晶の鉱脈の回廊（西。坑道の網）
    for box in ((60, 392, 268, 404), (60, 452, 268, 464), (60, 512, 268, 524), (60, 560, 268, 572)):
        carve_rect(f, box, ceil=9, style=S_CRYSTAL)
    for x in (66, 130, 196, 262):
        carve_rect(f, (x - 6, 392, x + 6, 572), ceil=9, style=S_CRYSTAL)
    carve_rect(f, (90, 404, 160, 452), ceil=10, dome=4, style=S_CAMP)            # 採掘事務所の跡
    carve_disk(f, 210, 488, 22, ceil=10, dome=10, style=S_CRYSTAL)             # 結晶の大広間
    carve_line(f, [(160, 580), (160, 604)], w=4)                                  # 採石場から
    carve_line(f, [(268, 462), (300, 462)], w=4, style=S_SLAG)                    # 溶岩の川の北の岸へ
    # 掘削機の墓場（東）
    carve_rect(f, YARD_GV, ceil=16, dome=14, style=S_SLAG, noise=2.0, salt=7)
    carve_line(f, [(602, 584), (602, 624)], w=5)                                  # 休み処から
    carve_line(f, [(520, 466), (540, 466)], w=4, style=S_SLAG)                    # 川の北の岸から
    # 白い空洞（北西。深い所）
    carve_rect(f, (40, 300, 300, 360), ceil=11, dome=8, style=S_WHITE, noise=2.0, salt=9)
    carve_rect(f, (40, 120, 120, 300), ceil=12, dome=10, style=S_WHITE, noise=2.0, salt=10)
    carve_disk(f, 190, 200, 54, ceil=10, dome=20, style=S_WHITE)
    carve_line(f, [(120, 230), (140, 230)], w=4, style=S_WHITE)
    carve_line(f, [(140, 360), (140, 380)], w=4, style=S_CRYSTAL)                 # 回廊から
    carve_line(f, [(300, 330), (320, 330)], w=4, style=S_WHITE)                   # 選鉱場の西の戸から
    # 選鉱場
    carve_rect(f, YARD, ceil=18, dome=12, style=S_YARD)
    carve_line(f, [(408, 412), (408, 440)], w=6, style=S_SLAG)                    # 川の北の岸から
    carve_line(f, [(500, 300), (520, 300)], w=4, style=S_ROOST)                   # 火喰いの巣へ
    # 火喰いの巣（北東）
    carve_rect(f, ROOST, ceil=22, dome=20, style=S_ROOST, noise=3.0, salt=11)
    carve_line(f, [(660, 360), (660, 384)], w=5, style=S_SLAG)                    # 墓場から
    # 深部への坂（選鉱場の北の大扉から、大空洞へ下りる）
    carve_rect(f, RAMP, ceil=10, style=S_SLAG)
    # 掘削の大空洞
    carve_disk(f, ARENA[0], ARENA[1], ARENA_R, floor=AF, ceil=26, dome=14, style=S_ARENA)
    ramp_heights(f)


def ramp_heights(f):
    """深部への坂：選鉱場の大扉（z 226）から、大空洞（床 AF）へ、1つずつ下りる"""
    x0, z0, x1, z1 = RAMP
    for z in range(z0, z1 + 1):
        t = (z1 - z) / float(z1 - z0)
        fl = int(round(G - (G - AF) * min(1.0, max(0.0, (t - 0.12) / 0.76))))
        f.fh[x0:x1 + 1, z] = fl
        f.ch[x0:x1 + 1, z] = fl + 10


# ================================================================ 3D：岩・掘る・床

def rock_fill(f):
    """岩のかたまり。歩ける所のまわり（横に5まで）だけ、床の下3と天井の上4まで埋める（ほかは見えないので空気のまま）。
    ばらつきは、ブロックの座標のハッシュ"""
    from scipy import ndimage  # noqa: PLC0415
    play = f.play
    dist = ndimage.distance_transform_edt(~play)
    shell = dist <= 5.0
    fh = np.where(play, f.fh, 10 ** 6)
    ch = np.where(play, f.ch, -(10 ** 6))
    lo = ndimage.minimum_filter(fh, size=13, mode="nearest")
    hi = ndimage.maximum_filter(ch, size=13, mode="nearest")
    lo = np.where(play, f.fh, lo) - 3
    hi = np.where(play, f.ch, hi) + 4
    lo = np.clip(lo, 1, HEIGHT - 2)
    hi = np.clip(hi, 1, HEIGHT - 2)
    xs = np.arange(SIZE, dtype=np.int64)
    X, Z = np.meshgrid(xs, xs, indexing="ij")
    ids = np.array([f.idx(block(n, axis="y") if n == "basalt" else block(n)) for n, _ in ROCK], dtype=np.uint16)
    weights = np.array([w for _, w in ROCK], dtype=float)
    cum = np.cumsum(weights) / weights.sum()
    for y in range(1, HEIGHT - 1):
        inside = shell & (y >= lo) & (y <= hi)
        if not inside.any():
            continue
        h = (X * 73856093) ^ (y * 19349663) ^ (Z * 83492791) ^ 0x2F6E
        h = ((h ^ (h >> 13)) * 0x5BD1E995) & 0xFFFFFF
        sel = np.clip(np.searchsorted(cum, h / float(0x1000000)), 0, len(ids) - 1)
        layer = f.v[:, y, :]
        layer[inside] = ids[sel][inside]
    f.lo = lo
    f.hi = hi


def carve(f):
    """歩ける所の、床より上・天井より下を空気に。床の面のブロックは模様の表から"""
    ys = np.arange(HEIGHT)
    for x in range(SIZE):
        play = f.play[x]
        if not play.any():
            continue
        fl = f.fh[x]
        ce = f.ch[x]
        air = (ys[None, :] > fl[:, None]) & (ys[None, :] < ce[:, None]) & play[:, None]
        col = f.v[x]
        col[air.T] = 0
    xs, zs = np.nonzero(f.play)
    for x, z in zip(xs.tolist(), zs.tolist()):
        st = int(f.style[x, z])
        table = STYLE_TABLE.get(st, MINE_FLOOR)
        f.v[x, int(f.fh[x, z]), z] = f.idx(stone_at(table, x, 0, z, st))


def edge_walls(f):
    """階のふち（4ブロック）に歩ける所が来ないことを確かめる（岩の殻があるので、ふちは閉じている）"""
    if f.play[:4, :].any() or f.play[-4:, :].any() or f.play[:, :4].any() or f.play[:, -4:].any():
        raise SystemExit("歩ける所が階のふちに近すぎる")


# ================================================================ 線路（レール・分かれ道・荷車の道すじ）

def path_cells(pts):
    """折れ線の角（x と z のどちらかが同じ）から、1マスずつの道すじ"""
    cells = [tuple(pts[0])]
    for (ax, az), (bx, bz) in zip(pts, pts[1:]):
        if ax != bx and az != bz:
            raise SystemExit("線路の角は、x か z のどちらかをそろえる：%s → %s" % ((ax, az), (bx, bz)))
        dx = (bx > ax) - (bx < ax)
        dz = (bz > az) - (bz < az)
        x, z = ax, az
        while (x, z) != (bx, bz):
            x += dx
            z += dz
            cells.append((x, z))
    return cells


def side(a, b):
    dx, dz = b[0] - a[0], b[1] - a[1]
    return {(0, -1): "north", (0, 1): "south", (1, 0): "east", (-1, 0): "west"}[(dx, dz)]


def rail_shape(dirs):
    s = set(dirs)
    if s <= {"north", "south"}:
        return "north_south"
    if s <= {"east", "west"}:
        return "east_west"
    for name in ("south_east", "south_west", "north_west", "north_east"):
        if s == set(name.split("_")):
            return name
    raise SystemExit("線路の形がない：%s" % (dirs,))


def lay_rails(f, cells, y, bed="gravel"):
    """道すじにレールを置く（下は砂利）"""
    for i, c in enumerate(cells):
        dirs = []
        if i > 0:
            dirs.append(side(c, cells[i - 1]))
        if i + 1 < len(cells):
            dirs.append(side(c, cells[i + 1]))
        if len(dirs) == 1:
            dirs = [dirs[0], {"north": "south", "south": "north", "east": "west", "west": "east"}[dirs[0]]]
        x, z = c
        f.put(x, y - 1, z, block(bed))
        f.put(x, y, z, block("rail", shape=rail_shape(dirs), waterlogged=False))
        f.put(x, y + 1, z, None)
        f.put(x, y + 2, z, None)
        f.reserved[x, z] = True


def bumper(f, x, y, z):
    """行き止まりの止め（荷車がぶつかる所）"""
    f.put(x, y, z, block("polished_blackstone_brick_wall", up=True, north="none", south="none", east="none", west="none",
                         waterlogged=False))
    f.put(x, y + 1, z, block("exposed_copper"))


def track_lever(f, x, y, z, facing, junction):
    """分かれ道の切り替えの台（右クリックで、決まった秒だけ切り替わる）"""
    f.put(x, y - 1, z, block("polished_blackstone"))
    f.put(x, y, z, block("amemaru:track_lever", facing=facing, switched=False), thing(0, junction))
    f.reserved[x, z] = True


class Line:
    """線路の1本（tracks.lines の1つ）。seg は {id: (角の並び, つぎ)}。つぎは分かれ道の id か、終わりの id"""

    def __init__(self, lid, name, y):
        self.id = lid
        self.name = name
        self.y = y
        self.segments = []
        self.junctions = []
        self.ends = []
        self.extra = {}

    def seg(self, sid, pts, nxt):
        self.segments.append({"id": sid, "points": [[x, self.y, z] for (x, z) in pts], "next": nxt})

    def junction(self, jid, name, rail, lever, normal, switched, shape_normal, shape_switched, seconds=12, solo_seconds=120):
        self.junctions.append({"id": jid, "name": name, "rail": [rail[0], self.y, rail[1]], "lever": list(lever),
                               "normal": normal, "switched": switched, "shape_normal": shape_normal,
                               "shape_switched": shape_switched, "seconds": seconds, "solo_seconds": solo_seconds})

    def end(self, eid, pos, goal=False, impact=False, radius=0.0, name=""):
        e = {"id": eid, "pos": [pos[0], self.y, pos[1]]}
        if name:
            e["name"] = name
        if goal:
            e["goal"] = True
        if impact:
            e["impact"] = True
            e["radius"] = radius
        self.ends.append(e)

    def json(self):
        out = {"id": self.id, "name": self.name, "segments": self.segments, "junctions": self.junctions, "ends": self.ends}
        out.update(self.extra)
        return out


# ================================================================ 坑道の支え・灯り

def props(f, x0, z0, x1, z1, axis, step=8, salt=0):
    """坑道の木の支え（柱と梁）と吊るしたランタン。axis は坑道の向き（"x" なら東西に長い）"""
    if axis == "x":
        for x in range(x0 + 3, x1 - 2, step):
            zc0, zc1 = z0, z1
            top = int(min(f.ch[x, zc0], f.ch[x, zc1])) - 1
            fl = int(f.fh[x, (zc0 + zc1) // 2])
            if top - fl < 4:
                continue
            for z in (zc0, zc1):
                if f.reserved[x, z]:
                    continue
                for y in range(fl + 1, top + 1):
                    f.put(x, y, z, log("stripped_dark_oak_log"))
            for z in range(zc0, zc1 + 1):
                f.put(x, top, z, log("dark_oak_log", "z"))
            mid = (zc0 + zc1) // 2
            if top - 1 > fl + 3:
                f.put(x, top - 1, mid, lantern(hanging=True))
    else:
        for z in range(z0 + 3, z1 - 2, step):
            top = int(min(f.ch[x0, z], f.ch[x1, z])) - 1
            fl = int(f.fh[(x0 + x1) // 2, z])
            if top - fl < 4:
                continue
            for x in (x0, x1):
                if f.reserved[x, z]:
                    continue
                for y in range(fl + 1, top + 1):
                    f.put(x, y, z, log("stripped_dark_oak_log"))
            for x in range(x0, x1 + 1):
                f.put(x, top, z, log("dark_oak_log", "x"))
            mid = (x0 + x1) // 2
            if top - 1 > fl + 3:
                f.put(mid, top - 1, z, lantern(hanging=True))


def light_grid(f, x0, z0, x1, z1, step=7, level=11, above=4):
    """見えない灯り（床から above の高さ。天井が低い所は天井の下）"""
    for x in range(min(x0, x1) + step // 2, max(x0, x1), step):
        for z in range(min(z0, z1) + step // 2, max(z0, z1), step):
            if not (0 <= x < SIZE and 0 <= z < SIZE) or not f.play[x, z]:
                continue
            y = min(int(f.fh[x, z]) + above, int(f.ch[x, z]) - 1)
            if f.v[x, y, z] == 0:
                f.put(x, y, z, light(level))
                f.lights += 1


def veins(f, x0, z0, x1, z1, table, amount=0.12, salt=0):
    """坑道の壁の鉱脈（壁の面のブロックを、ところどころ取りかえる）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.play[x, z]:
                continue
            near = False
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if 0 <= x + dx < SIZE and 0 <= z + dz < SIZE and f.play[x + dx, z + dz]:
                    near = True
                    nb = (x + dx, z + dz)
                    break
            if not near:
                continue
            for y in range(int(f.fh[nb]) + 1, int(f.ch[nb])):
                if R.at(x, y, z, 300 + salt) < amount:
                    f.put(x, y, z, stone_at(table, x, y, z, 301 + salt))


def ceiling_clusters(f, x0, z0, x1, z1, name, amount=0.01, salt=0):
    """天井から下がる飾り（鍾乳石・アメジストのかけら）"""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if not f.play[x, z] or f.reserved[x, z] or R.at(x, z, 400 + salt) >= amount:
                continue
            y = int(f.ch[x, z]) - 1
            if y <= int(f.fh[x, z]) + 3 or f.v[x, y + 1, z] == 0:
                continue
            if name == "pointed_dripstone":
                f.put(x, y, z, block("pointed_dripstone", vertical_direction="down", thickness="tip", waterlogged=False))
            else:
                f.put(x, y, z, block(name, facing="down", waterlogged=False))


def lava_pool(f, x0, z0, x1, z1, depth=3, surface=None):
    """溶岩だまり（床を下げて、溶岩を満たす。ふちは岩のまま）"""
    top = G - 2 if surface is None else surface
    # 溶岩が横へ流れ出ないように、まわりを岩で囲む（岩の殻は床の下3までしかないので）
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            if x0 <= x <= x1 and z0 <= z <= z1:
                continue
            for y in range(top - depth, int(f.fh[x, z])):
                if f.v[x, y, z] == 0:
                    f.put(x, y, z, block("blackstone"))
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(top - depth + 1, top + 1):
                f.put(x, y, z, block("lava", level=0))
            f.put(x, top - depth, z, block("magma_block"))
            for y in range(top + 1, int(f.fh[x, z]) + 1):
                f.put(x, y, z, None)
            f.reserved[x, z] = True
    f.lava.append((x0, top - depth + 1, z0, x1, top, z1))


# ================================================================ 坑口（入口）と第一坑道

PRACTICE_Y = G + 1
YARD_Y = G + 1


def entrance(f):
    x0, z0, x1, z1 = ENT
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["11階", "灼熱の坑道", "", "熱に気をつけて"])
    # 坑口（北の大きな木組みの口）
    for x in range(398, 419):
        for y in range(G + 1, G + 12):
            if x in (398, 399, 417, 418) or y >= G + 10:
                f.put(x, y, 724, log("dark_oak_log", "x" if y >= G + 10 else "y"))
        f.put(x, G + 10, 723, log("dark_oak_log", "x"))
    for x in range(400, 417):
        for y in range(G + 1, G + 10):
            f.put(x, y, 724, None)
    wall_sign(f, 408, G + 9, 725, "south", ["第一坑道", "", "溶岩の川へ", ""])
    f.put(400, G + 8, 725, lantern(hanging=False))
    f.put(416, G + 8, 725, lantern(hanging=False))
    # 荷車の置き場（線路の練習の荷車が出る所）と、樽と箱
    for (bx, bz) in ((360, 740), (362, 740), (360, 742), (452, 742), (454, 742), (452, 744)):
        f.put(bx, G + 1, bz, block("barrel", facing="up", open=False))
    for (bx, bz) in ((364, 790), (366, 790), (450, 790)):
        f.put(bx, G + 1, bz, block("spruce_planks"))
        f.put(bx, G + 2, bz, slab("spruce"))
    # 灯り（柱に吊るしたランタン）
    for (lx, lz) in ((360, 760), (456, 760), (380, 784), (436, 784), (360, 730), (456, 730)):
        for y in range(G + 1, G + 5):
            f.put(lx, y, lz, fence("dark_oak"))
        f.put(lx, G + 5, lz, log("stripped_dark_oak_log"))
        f.put(lx, G + 4, lz + 1, lantern(hanging=True))
        f.reserved[lx, lz] = True
    i = chest(f, cx + 11, G + 1, cz - 2, "west")
    f.chest_loot[i] = "amemaru:chests/floor11_mine"
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=5)
    ceiling_clusters(f, x0, z0, x1, z1, "pointed_dripstone", 0.012, 1)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 14, z1]})


def main_tunnel(f):
    """第一坑道（本線）：練習の線路（分かれ道ひとつ。切り替えると、西の道具置き場の鐘に荷車が届き、戸が開く）"""
    x0, z0, x1, z1 = MAIN
    props(f, x0, z0, x1, z1, "z", step=8)
    light_grid(f, x0, z0, x1, z1, step=8, level=10, above=4)
    # 道具置き場（西の小部屋。鐘に荷車が届くと、坑道がわの戸が開く）
    carve_rect_late(f, (372, 640, 396, 662), ceil=7, style=S_CAMP)
    door = [399, G + 1, 644, 399, G + 3, 646]
    for z in range(644, 647):
        for y in range(G + 1, G + 4):
            f.put(399, y, z, block("iron_bars", north=True, south=True, east=False, west=False, waterlogged=False))
            f.put(397, y, z, None)
            f.put(398, y, z, None)
        f.put(397, G, z, block("dark_oak_planks"))
        f.put(398, G, z, block("dark_oak_planks"))
    wall_sign(f, 400, G + 3, 643, "east", ["道具置き場", "", "荷車が鐘を鳴らすと", "戸が開く"])
    i = chest(f, 376, G + 1, 652, "east")
    f.chest_loot[i] = "amemaru:chests/floor11_mine"
    for (bx, bz) in ((374, 642), (374, 660), (394, 660)):
        f.put(bx, G + 1, bz, block("barrel", facing="up", open=False))
    f.put(384, G + 5, 651, lantern(hanging=True))
    # 線路：坑口の置き場 → 第一坑道（x404）→ 分かれ道（z650）。ふだんは北の止めへ、切り替えると西の鐘へ
    line = Line("practice", "第一坑道の線路", PRACTICE_Y)
    s0 = [(404, 760), (404, 650)]
    lay_rails(f, path_cells(s0), PRACTICE_Y)
    north = [(404, 650), (404, 592)]
    west = [(404, 650), (386, 650)]
    lay_rails(f, path_cells(north)[1:], PRACTICE_Y)
    lay_rails(f, path_cells(west)[1:], PRACTICE_Y)
    # 分かれ道のマスは、ふだんの形（南 → 北）で置く
    f.put(404, PRACTICE_Y, 650, block("rail", shape="north_south", waterlogged=False))
    bumper(f, 404, PRACTICE_Y, 591)
    f.put(385, PRACTICE_Y, 650, block("bell", attachment="floor", facing="east", powered=False))
    # 荷車だけが通る口（高さ1。人は通れない）
    for x in range(397, 400):
        f.put(x, PRACTICE_Y + 1, 650, block("polished_blackstone_bricks"))
        f.put(x, PRACTICE_Y + 2, 650, block("polished_blackstone_bricks"))
    track_lever(f, 407, PRACTICE_Y, 652, "west", "practice_j")
    wall_sign(f, 408, PRACTICE_Y + 1, 652, "west", ["分かれ道の台", "右クリックで", "しばらく", "線路が切り替わる"])
    line.seg("s0", s0, "practice_j")
    line.seg("north", north, "stop")
    line.seg("west", west, "bell")
    line.junction("practice_j", "第一坑道の分かれ道", (404, 650), (407, PRACTICE_Y, 652), "north", "west", "north_south", "south_west",
                  seconds=30, solo_seconds=120)
    line.end("stop", (404, 591), name="坑道の奥の止め木")
    line.end("bell", (385, 650), goal=True, name="物置の鐘")
    line.extra.update({"interval": 12, "speed": 4.0, "need": 1, "activation": 40,
                       "opens": {"box": door, "block": "minecraft:iron_bars"}, "required": False})
    f.lines.append(line)


def carve_rect_late(f, box, floor=G, ceil=8, style=S_MINE):
    """岩を掘ったあとで、小部屋を掘る（床のブロックも置く）"""
    x0, z0, x1, z1 = box
    # まわりの岩（岩の殻の外に掘ると、壁と天井がないため）
    for x in range(x0 - 4, x1 + 5):
        for z in range(z0 - 4, z1 + 5):
            if not (0 <= x < SIZE and 0 <= z < SIZE):
                continue
            inside = x0 <= x <= x1 and z0 <= z <= z1
            ys = range(floor - 3, floor + ceil + 4) if not inside else list(range(floor - 3, floor)) + list(
                range(floor + ceil, floor + ceil + 4))
            if f.play[x, z] and not inside:
                continue
            for y in ys:
                if f.v[x, y, z] == 0:
                    f.put(x, y, z, stone_at(ROCK, x, y, z, 91))
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.play[x, z] = True
            f.fh[x, z] = floor
            f.ch[x, z] = floor + ceil
            f.style[x, z] = style
            for y in range(floor + 1, floor + ceil):
                f.put(x, y, z, None)
            f.put(x, floor, z, stone_at(STYLE_TABLE.get(style, MINE_FLOOR), x, 0, z, style))


# ================================================================ 採石場（西。段になった大きな穴。爆ぜ岩）

def quarry(f):
    x0, z0, x1, z1 = QUARRY
    # 段（ふちから10ごとに1つ下がる。いちばん下は G−6）
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            d = min(x - x0, x1 - x, z - z0, z1 - z)
            fl = G - min(6, d // 10)
            if fl != G:
                for y in range(fl + 1, G + 1):
                    f.put(x, y, z, None)
                f.put(x, fl, z, stone_at(QUARRY_FLOOR, x, 0, z, 5))
                f.fh[x, z] = fl
    # 岩の山・木のクレーン・置き去りの荷車の線路
    for (px, pz, r) in ((110, 660, 5), (230, 700, 6), (150, 760, 4), (260, 640, 4)):
        for x in range(px - r, px + r + 1):
            for z in range(pz - r, pz + r + 1):
                d = math.hypot(x - px, z - pz)
                if d > r:
                    continue
                h = int((r - d) * 0.8)
                fl = int(f.fh[x, z])
                for y in range(fl + 1, fl + 1 + h):
                    f.put(x, y, z, block(R.pick(QUARRY_FLOOR, x, y, z, 6)))
                f.reserved[x, z] = True
    for (cx, cz) in ((170, 650), (90, 740)):
        fl = int(f.fh[cx, cz])
        for y in range(fl + 1, fl + 11):
            f.put(cx, y, cz, log("dark_oak_log"))
        for k in range(1, 7):
            f.put(cx + k, fl + 10, cz, log("dark_oak_log", "x"))
        for y in range(fl + 4, fl + 10):
            f.put(cx + 6, y, cz, chain())
        f.put(cx + 6, fl + 3, cz, block("anvil", facing="north"))
        f.reserved[cx, cz] = True
    lay_rails(f, path_cells([(70, 610), (70, 700), (130, 700)]), int(f.fh[70, 650]) + 1)
    # 隠し部屋（西の壁の割れ目の奥）
    carve_rect_late(f, (30, 690, 44, 706), floor=int(f.fh[48, 698]), ceil=6, style=S_CRYSTAL)
    for z in range(696, 699):
        for y in range(int(f.fh[48, 698]) + 1, int(f.fh[48, 698]) + 3):
            f.put(45, y, z, None)
            f.put(46, y, z, None)
            f.put(47, y, z, None)
    f.put(46, int(f.fh[48, 698]) + 3, 697, block("cobweb"))
    i = chest(f, 34, int(f.fh[34, 698]) + 1, 698, "east")
    f.chest_loot[i] = "amemaru:chests/floor11_deep"
    # 穴の底の宝箱
    i = chest(f, 174, int(f.fh[174, 696]) + 1, 696, "north")
    f.chest_loot[i] = "amemaru:chests/floor11_mine"
    light_grid(f, x0, z0, x1, z1, step=9, level=11, above=6)
    ceiling_clusters(f, x0, z0, x1, z1, "pointed_dripstone", 0.008, 2)
    veins(f, x0 - 4, z0 - 4, x1 + 4, z1 + 4, [("copper_ore", 3), ("deepslate_copper_ore", 3), ("tuff", 4)], 0.10, 1)


# ================================================================ 坑夫の休み処（東。冷たい泉・中継の灯）とエミルの坑

def camp(f):
    x0, z0, x1, z1 = CAMP
    cx, cz = 600, 700
    # 冷たい泉（休み処。熱が早く冷える）
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            d = math.hypot(x - cx, z - cz)
            if d <= 3.2:
                f.put(x, G, z, block("water", level=0))
                f.put(x, G - 1, z, block("calcite"))
            elif d <= 4.4:
                f.put(x, G, z, block("calcite"))
            f.reserved[x, z] = True
    f.put(cx, G - 1, cz, block("sea_lantern"))
    f.cool_spots.append({"id": "camp_spring", "name": "坑夫の泉", "pos": [cx, G + 1, cz], "radius": 6.0, "rate": 14.0})
    f.route["camp_rest"] = (cx, G + 1, cz)
    # テント・腰かけ・地図の台
    for (tx, tz, color) in ((548, 650, "red"), (548, 740, "orange"), (650, 652, "brown"), (652, 744, "red")):
        for x in range(tx - 3, tx + 4):
            for z in range(tz - 2, tz + 3):
                h = 3 - abs(z - tz)
                for y in range(G + 1, G + 1 + h):
                    if abs(z - tz) == 2 - (y - G - 1) or y == G + h:
                        f.put(x, y, z, block(color + "_wool"))
        f.reserved[tx - 3:tx + 4, tz - 2:tz + 3] = True
    for (bx, bz, facing) in ((590, 690, "south"), (610, 690, "south"), (590, 710, "north"), (610, 710, "north")):
        f.put(bx, G + 1, bz, stairs("spruce", facing))
    campfire(f, 620, G + 1, 700)
    f.route["camp_fire"] = (620, G + 1, 700)
    f.put(580, G + 1, 700, block("cartography_table"))
    wall_sign(f, 579, G + 2, 700, "west", ["坑夫の休み処", "", "泉のそばで", "熱が早く冷える"])
    waypoint(f, "camp", "坑夫の休み処の灯", 600, G + 1, 716, 0)
    f.reserved[600, 716] = True
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=5)
    f.story_zones.append({"id": "camp", "box": [x0, G, z0, x1, G + 12, z1]})


def emil_shaft(f):
    """エミルの坑（細い坑道の奥の、刻印の壁）。11日目：ドランの相棒エミルの刻印が見つかる"""
    carve_rect_late(f, (748, 626, 772, 648), ceil=7, style=S_MINE)
    x, z = 760, 626
    # 刻印の壁（北の壁。平らな玄武岩に、真鍮の筋で彫った紋）
    for xx in range(752, 769):
        for y in range(G + 1, G + 7):
            f.put(xx, y, z - 1, block("smooth_basalt"))
    mark = ["..ccccc..", ".c.....c.", "c..c.c..c", "c...c...c", "c..c.c..c", ".c.....c.", "..ccccc.."]
    for row, line in enumerate(mark):
        for col, ch in enumerate(line):
            if ch == "c":
                f.put(756 + col, G + 6 - row, z - 1, block("waxed_cut_copper"))
    f.put(760, G + 3, z - 1, block("waxed_copper_block"))
    f.put(760, G + 1, z + 1, block("amethyst_cluster", facing="up", waterlogged=False))
    f.put(757, G + 5, z + 2, lantern(hanging=False))
    f.put(763, G + 5, z + 2, lantern(hanging=False))
    f.put(757, G + 4, z + 2, block("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                                   waterlogged=False))
    f.put(763, G + 4, z + 2, block("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                                   waterlogged=False))
    i = chest(f, 768, G + 1, 640, "west")
    f.chest_loot[i] = "amemaru:chests/floor11_mine"
    props(f, 713, 700, 719, 760, "z", step=10)
    props(f, 757, 640, 763, 760, "z", step=10)
    light_grid(f, 700, 620, 790, 790, step=8, level=9, above=4)
    f.story_zones.append({"id": "emil", "box": [748, G, 626, 772, G + 8, 648]})


# ================================================================ 溶岩の川（大橋と西の古い橋）

def river(f):
    x0, z0, x1, z1 = RIVER
    lz0, lz1 = LAVA_Z
    lava_pool(f, x0, lz0, x1, lz1, depth=4)
    for x in range(x0, x1 + 1):
        for z in (lz0, lz1):
            pass
    # 大橋（x405〜411。両わきに石の手すり）
    for x in range(405, 412):
        for z in range(lz0 - 1, lz1 + 2):
            f.put(x, G, z, block("polished_blackstone_bricks"))
            f.put(x, G - 1, z, block("blackstone"))
            for y in range(G + 1, G + 5):
                f.put(x, y, z, None)
            f.reserved[x, z] = True
    for z in range(lz0 - 1, lz1 + 2):
        for x in (404, 412):
            f.put(x, G, z, block("polished_blackstone_bricks"))
            f.put(x, G + 1, z, wall_block("polished_blackstone_brick"))
            f.reserved[x, z] = True
    for z in range(lz0 + 2, lz1, 6):
        f.put(404, G + 2, z, lantern())
        f.put(412, G + 2, z, lantern())
    # 西の古い橋（x318〜320。木の板。ふちは縄の代わりの柵）
    for x in range(318, 321):
        for z in range(lz0 - 1, lz1 + 2):
            f.put(x, G, z, block("spruce_planks") if (z % 5) else block("spruce_slab", type="top", waterlogged=False))
            f.reserved[x, z] = True
    for z in range(lz0, lz1 + 1, 2):
        f.put(317, G + 1, z, fence("spruce"))
        f.put(321, G + 1, z, fence("spruce"))
    # 岸の手すり（ところどころ）と、溶岩の明かりの返り（マグマの筋）
    for x in range(x0 + 2, x1 - 1):
        if 316 <= x <= 322 or 403 <= x <= 413:
            continue
        for z in (lz0 - 1, lz1 + 1):
            if R.at(x, z, 31) < 0.35:
                f.put(x, G + 1, z, wall_block("blackstone"))
    veins(f, x0 - 4, z0 - 4, x1 + 4, z1 + 4, [("magma_block", 4), ("blackstone", 3), ("obsidian", 2)], 0.16, 2)
    # 北の岸の見張り小屋（石板：熱のこと）
    for x in range(372, 386):
        for z in range(446, 458):
            if x in (372, 385) or z in (446, 457):
                for y in range(G + 1, G + 5):
                    f.put(x, y, z, block("stripped_spruce_log", axis="y") if (x in (372, 385) and z in (446, 457))
                          else block("spruce_planks"))
            f.put(x, G + 5, z, slab("spruce"))
    for z in range(450, 454):
        for y in range(G + 1, G + 4):
            f.put(385, y, z, None)
    f.put(378, G + 1, 451, block("chiseled_stone_bricks"))
    f.put(378, G + 2, 451, block("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                                 waterlogged=False))
    f.route["heat_tablet"] = (378, G + 1, 451)
    i = chest(f, 374, G + 1, 455, "east")
    f.chest_loot[i] = "amemaru:chests/floor11_mine"
    light_grid(f, x0, z0, x1, z1, step=10, level=9, above=6)
    f.heat_zones.append({"id": "river", "name": "溶岩の川", "box": [x0, G - 6, z0, x1, G + 24, z1], "rate": 3.0})
    f.heat_zones.append({"id": "river_flow", "name": "溶岩の流れのそば", "box": [x0, G - 6, lz0 - 6, x1, G + 24, lz1 + 6], "rate": 6.0})
    f.story_zones.append({"id": "river", "box": [x0, G - 4, z0, x1, G + 20, z1]})


# ================================================================ 結晶の鉱脈の回廊（西）と採掘局の詰め所の跡

def gallery(f):
    x0, z0, x1, z1 = GALLERY
    veins(f, x0 - 4, z0 - 4, x1 + 4, z1 + 4, [("amethyst_block", 5), ("calcite", 3), ("budding_amethyst", 1),
                                               ("smooth_basalt", 2)], 0.30, 3)
    ceiling_clusters(f, x0, z0, x1, z1, "amethyst_cluster", 0.02, 3)
    for x in range(x0, x1 + 1, 2):
        for z in range(z0, z1 + 1, 2):
            if f.play[x, z] and not f.reserved[x, z] and f.style[x, z] == S_CRYSTAL and R.at(x, z, 33) < 0.03:
                f.put(x, G + 1, z, block("amethyst_cluster", facing="up", waterlogged=False))
    # 結晶の大広間の冷たい湧き水
    cx, cz = 210, 488
    for x in range(cx - 3, cx + 4):
        for z in range(cz - 3, cz + 4):
            if math.hypot(x - cx, z - cz) <= 2.8:
                f.put(x, G, z, block("water", level=0))
                f.put(x, G - 1, z, block("calcite"))
                f.reserved[x, z] = True
    f.cool_spots.append({"id": "crystal_spring", "name": "結晶の湧き水", "pos": [cx, G + 1, cz], "radius": 5.0, "rate": 10.0})
    # 採掘局の詰め所の跡（机と棚と、採掘記録の石板。選ぶ宝箱：坑夫の薬箱と道具箱）
    ox0, oz0, ox1, oz1 = 90, 404, 160, 452
    for x in range(ox0 + 4, ox1 - 3, 6):
        f.put(x, G + 1, oz0 + 3, block("bookshelf"))
        f.put(x + 1, G + 1, oz0 + 3, block("bookshelf"))
        f.put(x, G + 2, oz0 + 3, block("bookshelf"))
    for (dx, dz) in ((100, 420), (112, 420), (124, 420), (100, 432), (112, 432), (124, 432)):
        f.put(dx, G + 1, dz, block("spruce_slab", type="top", waterlogged=False))
        f.put(dx + 1, G + 1, dz, block("spruce_slab", type="top", waterlogged=False))
        f.put(dx, G + 1, dz + 1, stairs("dark_oak", "north"))
    f.put(140, G + 1, 428, block("lectern", facing="west", has_book=False, powered=False))
    f.put(142, G + 1, 428, block("chiseled_stone_bricks"))
    f.put(142, G + 2, 428, block("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                                 waterlogged=False))
    f.route["record"] = (142, G + 1, 428)
    wall_sign(f, 150, G + 2, oz0, "south", ["採掘局", "第三詰め所", "", ""])
    i = chest(f, 104, G + 1, 446, "north")
    f.chest_loot[i] = "amemaru:chests/floor11_choice_medicine"
    f.chest_choice[i] = "office"
    i = chest(f, 112, G + 1, 446, "north")
    f.chest_loot[i] = "amemaru:chests/floor11_choice_tools"
    f.chest_choice[i] = "office"
    for x in range(ox0, ox1 + 1, 10):
        f.put(x, G + 7, (oz0 + oz1) // 2, lantern(hanging=True))
    light_grid(f, x0, z0, x1, z1, step=8, level=10, above=4)
    for (lx0, lz0, lx1, lz1, axis) in ((60, 392, 268, 404, "x"), (60, 452, 268, 464, "x"), (60, 512, 268, 524, "x"),
                                       (60, 560, 268, 572, "x")):
        props(f, lx0, lz0, lx1, lz1, axis, step=12)
    f.story_zones.append({"id": "office", "box": [ox0, G, oz0, ox1, G + 10, oz1]})
    f.story_zones.append({"id": "gallery", "box": [x0, G, z0, x1, G + 14, z1]})


# ================================================================ 掘削機の墓場（東。錆びた古代の大きな掘削機）

def drill_machine(f, cx, cz, length, facing, salt=0):
    """横たわる大きな掘削機（銅の胴・鉄の帯・円錐の刃・青い回路の筋）"""
    ux, uz = {"east": (1, 0), "west": (-1, 0), "north": (0, -1), "south": (0, 1)}[facing]
    for k in range(length):
        x = cx + ux * k
        z = cz + uz * k
        r = 4 if k < length - 6 else max(1, 4 - (k - (length - 6)))
        for a in range(-r, r + 1):
            for b in range(0, 2 * r + 1):
                px = x + (a if uz != 0 else 0)
                pz = z + (a if ux != 0 else 0)
                y = G + 1 + b
                d = math.hypot(a, b - r)
                if d > r + 0.3:
                    continue
                if k >= length - 6:
                    name = "iron_block" if (k + b) % 2 else "polished_deepslate"
                elif k % 6 == 0:
                    name = "iron_block"
                elif abs(d - r) < 0.8 and (b + k) % 5 == 0:
                    name = "warped_planks" if R.at(px, y, pz, salt) < 0.2 else "waxed_oxidized_cut_copper"
                else:
                    name = R.pick([("waxed_weathered_cut_copper", 4), ("waxed_oxidized_copper", 3), ("waxed_exposed_cut_copper", 2),
                                   ("rooted_dirt", 1)], px, y, pz, salt)
                f.put(px, y, pz, block(name))
                f.reserved[px, pz] = True
    # 青い回路の筋（胴の上）
    for k in range(0, length - 6, 3):
        x = cx + ux * k
        z = cz + uz * k
        f.put(x, G + 1 + 8, z, block("prismarine_bricks"))


def graveyard(f):
    x0, z0, x1, z1 = YARD_GV
    drill_machine(f, 600, 420, 40, "east", 1)
    drill_machine(f, 760, 470, 34, "west", 2)
    drill_machine(f, 640, 560, 28, "north", 3)
    lava_pool(f, 700, 520, 716, 536, depth=3)
    lava_pool(f, 566, 470, 578, 486, depth=3)
    veins(f, x0 - 4, z0 - 4, x1 + 4, z1 + 4, [("magma_block", 2), ("copper_ore", 3), ("deepslate_copper_ore", 3)], 0.10, 4)
    i = chest(f, 690, G + 1, 446, "south", "foreman")
    f.chest_loot[i] = CHEST_LOOT
    f.guardians.append({"id": "foreman", "enemy": "amemaru:drill_golem", "variant": "amemaru:drill_golem_foreman",
                        "pos": [680.5, G + 1, 466.5], "respawn_seconds": 300, "activation": 28, "pillar": -1})
    light_grid(f, x0, z0, x1, z1, step=9, level=10, above=6)
    f.heat_zones.append({"id": "graveyard", "name": "掘削機の墓場", "box": [x0, G - 4, z0, x1, G + 24, z1], "rate": 1.5})
    f.story_zones.append({"id": "graveyard", "box": [x0, G, z0, x1, G + 20, z1]})


# ================================================================ 白い空洞（北西。掘り尽くされた鉱脈が白く抜けた所。深い）

def hollows(f):
    veins(f, 36, 116, 304, 364, WHITE, 0.62, 5)
    ceiling_clusters(f, 36, 116, 304, 364, "end_rod", 0.006, 5)
    for x in range(40, 301, 3):
        for z in range(120, 361, 3):
            if f.play[x, z] and f.style[x, z] == S_WHITE and not f.reserved[x, z] and R.at(x, z, 55) < 0.02:
                f.put(x, G + 1, z, block("bone_block", axis="y"))
    # いちばん奥の宝箱（中継の灯から遠い。強い敵の中を進むか、引き返すか）
    i = chest(f, 190, G + 1, 158, "south")
    f.chest_loot[i] = "amemaru:chests/floor11_deep"
    for x in range(184, 197):
        for z in range(152, 165):
            if math.hypot(x - 190, z - 158) <= 6.2:
                f.put(x, G, z, block("smooth_quartz"))
    light_grid(f, 40, 120, 300, 360, step=10, level=8, above=5)
    f.story_zones.append({"id": "hollows", "box": [40, G, 120, 300, G + 20, 360]})


# ================================================================ 選鉱場（線路の切り替え。砕石機に荷車が届くと、北の大扉が開く）

def yard(f):
    x0, z0, x1, z1 = YARD
    y = YARD_Y
    line = Line("yard", "選鉱場の線路", y)
    s0 = [(410, 404), (410, 372)]
    s1a = [(410, 372), (360, 372)]
    s1b = [(410, 372), (410, 336)]
    s2a = [(410, 336), (470, 336), (470, 300)]
    s2b = [(410, 336), (370, 336), (370, 290)]
    s3a = [(370, 290), (370, 252)]
    s3b = [(370, 290), (410, 290), (410, 254)]
    for k, pts in enumerate((s0, s1a, s1b, s2a, s2b, s3a, s3b)):
        cells = path_cells(pts)
        lay_rails(f, cells if k == 0 else cells[1:], y)
    # 分かれ道のマスは、ふだんの形で置く（ゲームが切り替えのたびに形を変える）
    f.put(410, y, 372, block("rail", shape="south_west", waterlogged=False))
    f.put(410, y, 336, block("rail", shape="south_east", waterlogged=False))
    f.put(370, y, 290, block("rail", shape="north_south", waterlogged=False))
    bumper(f, 359, y, 372)
    bumper(f, 470, y, 299)
    bumper(f, 370, y, 251)
    track_lever(f, 413, y, 374, "west", "yard_j1")
    track_lever(f, 413, y, 338, "west", "yard_j2")
    track_lever(f, 373, y, 292, "west", "yard_j3")
    for (lx, lz, name) in ((414, 374, "一の分かれ道"), (414, 338, "二の分かれ道"), (374, 292, "三の分かれ道")):
        wall_sign_free(f, lx, y, lz, name)
    line.seg("s0", s0, "yard_j1")
    line.seg("s1a", s1a, "west_stop")
    line.seg("s1b", s1b, "yard_j2")
    line.seg("s2a", s2a, "east_stop")
    line.seg("s2b", s2b, "yard_j3")
    line.seg("s3a", s3a, "north_stop")
    line.seg("s3b", s3b, "crusher")
    line.junction("yard_j1", "一の分かれ道", (410, 372), (413, y, 374), "s1a", "s1b", "south_west", "north_south")
    line.junction("yard_j2", "二の分かれ道", (410, 336), (413, y, 338), "s2a", "s2b", "south_east", "south_west")
    line.junction("yard_j3", "三の分かれ道", (370, 290), (373, y, 292), "s3a", "s3b", "north_south", "south_east")
    line.end("west_stop", (359, 372), name="西の止め木")
    line.end("east_stop", (470, 299), name="東の止め木")
    line.end("north_stop", (370, 251), name="北の止め木")
    line.end("crusher", (410, 253), goal=True, name="砕石機")
    # 砕石機（北のはし。銅と鉄の大きな機械。南の口で荷を受ける）
    for x in range(400, 421):
        for z in range(240, 253):
            for yy in range(G + 1, G + 9):
                edge = x in (400, 420) or z == 240 or yy == G + 8
                if edge:
                    f.put(x, yy, z, block("waxed_cut_copper") if (x + yy) % 3 else block("iron_block"))
            f.reserved[x, z] = True
    for x in range(400, 421):
        for yy in range(G + 3, G + 9):
            if not (406 <= x <= 414 and yy <= G + 5):
                f.put(x, yy, 252, block("waxed_exposed_cut_copper") if (x + yy) % 2 else block("iron_block"))
    f.put(410, G + 6, 251, block("hopper", facing="down", enabled=True))
    for x in (402, 418):
        for yy in range(G + 9, G + 14):
            f.put(x, yy, 246, chain())
    # 北の大扉（砕石機の奥の抜け道。荷車が砕石機に届くと開く）
    carve_rect_late(f, (404, 228, 416, 235), ceil=8, style=S_SLAG)
    gate = [404, G + 1, 231, 416, G + 6, 232]
    for x in range(404, 417):
        for z in (231, 232):
            for yy in range(G + 1, G + 7):
                f.put(x, yy, z, block("iron_bars", east=True, west=True, north=False, south=False, waterlogged=False))
        for z in range(228, 236):
            f.put(x, G, z, block("polished_blackstone_bricks"))
    wall_sign(f, 403, G + 3, 236, "south", ["選鉱場の大扉", "", "荷車が砕石機に", "届くと開く"])
    line.extra.update({"interval": 16, "speed": 4.0, "need": 1, "activation": 72,
                       "opens": {"box": gate, "block": "minecraft:iron_bars"}, "required": True})
    f.lines.append(line)
    # 荷の積み場（南）と、選鉱場の詰所（休み処。冷たい風）と中継の灯
    for x in range(404, 417):
        for z in range(400, 410):
            if f.v[x, G + 1, z] == 0 and not (409 <= x <= 411):
                if z in (400, 409) or x in (404, 416):
                    f.put(x, G + 1, z, block("polished_blackstone_bricks"))
    f.put(410, G + 5, 406, block("hopper", facing="down", enabled=True))
    for yy in range(G + 6, G + 10):
        f.put(410, yy, 406, chain())
    for x in range(470, 497):
        for z in range(390, 410):
            if x in (470, 496) or z in (390, 409):
                for yy in range(G + 1, G + 6):
                    f.put(x, yy, z, block("dark_oak_planks"))
            f.put(x, G + 6, z, slab("dark_oak"))
    for z in range(396, 402):
        for yy in range(G + 1, G + 4):
            f.put(470, yy, z, None)
    for (fx, fz) in ((476, 396), (490, 396), (476, 404), (490, 404)):
        f.put(fx, G + 1, fz, block("blue_ice"))
    f.cool_spots.append({"id": "yard_office", "name": "選鉱場の詰所", "pos": [483, G + 1, 400], "radius": 7.0, "rate": 12.0})
    f.route["yard_rest"] = (483, G + 1, 400)
    # 詰所の道標のたき火（青い魂の火。冷える所のまん中）
    f.put(483, G + 1, 400, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    waypoint(f, "yard", "選鉱場の灯", 440, G + 1, 404, 180)
    f.reserved[440, 404] = True
    sign(f, 436, G + 1, 404, 8, ["選鉱場", "", "荷車を砕石機へ", "分かれ道は一人ずつ"])
    f.put(452, G + 1, 404, block("chiseled_stone_bricks"))
    f.put(452, G + 2, 404, block("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                                 waterlogged=False))
    f.route["yard_tablet"] = (452, G + 1, 404)
    f.route["yard_altar"] = (440, G + 1, 380)
    f.put(440, G + 1, 380, block("chiseled_polished_blackstone"))
    f.put(440, G + 2, 380, block("lantern", hanging=False, waterlogged=False))
    # 天井を支える太い柱（選鉱場のふちに沿って）
    for x in range(x0 + 6, x1 - 5, 22):
        for z in (z0 + 3, z1 - 3):
            if f.reserved[x, z]:
                continue
            for yy in range(G + 1, int(f.ch[x, z])):
                f.put(x, yy, z, log("stripped_dark_oak_log"))
            f.put(x, G + 6, z + (1 if z == z0 + 3 else -1), lantern(hanging=False))
    light_grid(f, x0, z0, x1, z1, step=8, level=12, above=6)
    f.story_zones.append({"id": "yard", "box": [x0, G, z0, x1, G + 20, z1]})


def wall_sign_free(f, x, y, z, name):
    """立て札（台の横に立てる）"""
    sign(f, x + 1, y, z, 4, [name, "", "右クリックで", "切り替える"])


# ================================================================ 火喰いの巣（北東。熱い。名のある魔物）

def roost(f):
    x0, z0, x1, z1 = ROOST
    for (px, pz, r) in ((600, 220, 5), (720, 300, 6), (760, 190, 4), (640, 320, 4)):
        lava_pool(f, px - r, pz - r, px + r, pz + r, depth=3)
    veins(f, x0 - 4, z0 - 4, x1 + 4, z1 + 4, [("magma_block", 4), ("blackstone", 3), ("crying_obsidian", 1), ("obsidian", 2)], 0.2, 6)
    ceiling_clusters(f, x0, z0, x1, z1, "pointed_dripstone", 0.014, 6)
    # 名のある魔物の止まり木（高い岩の段の上）
    for x in range(690, 712):
        for z in range(212, 234):
            if math.hypot(x - 700, z - 223) <= 9.5:
                for yy in range(G + 1, G + 3):
                    f.put(x, yy, z, block(R.pick(SLAG, x, yy, z, 7)))
                f.fh[x, z] = G + 2
                f.reserved[x, z] = True
    for (sx, sz) in ((700, 233), (700, 234)):
        f.put(sx, G + 1, sz, block(R.pick(SLAG, sx, 1, sz, 8)))
    f.put(700, G + 1, 235, stairs("blackstone", "north"))
    f.put(700, G + 2, 233, stairs("blackstone", "north"))
    f.guardians.append({"id": "bat_elder", "enemy": "amemaru:fire_bat", "variant": "amemaru:fire_bat_elder",
                        "pos": [700.5, G + 3, 223.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, 706, G + 3, 218, "west", "bat_elder")
    f.chest_loot[i] = CHEST_LOOT
    light_grid(f, x0, z0, x1, z1, step=10, level=9, above=7)
    f.heat_zones.append({"id": "roost", "name": "火喰いの巣", "box": [x0, G - 4, z0, x1, G + 40, z1], "rate": 3.5})
    f.story_zones.append({"id": "roost", "box": [x0, G, z0, x1, G + 30, z1]})


# ================================================================ 深部への坂と封印

def ramp(f):
    x0, z0, x1, z1 = RAMP
    props(f, x0, z0 + 12, x1, z1, "z", step=10)
    light_grid(f, x0, z0, x1, z1, step=6, level=11, above=4)
    # 掘削の記録板（ボスの手がかり。坂の上）
    f.put(400, G + 1, 222, block("chiseled_stone_bricks"))
    f.put(400, G + 2, 222, block("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                                 waterlogged=False))
    f.route["boss_tablet"] = (400, G + 1, 222)
    sign(f, 400, G + 1, 220, 0, ["掘削の記録板", "", "近づくと読める", ""])
    # 封印（大空洞の口）
    zs = 146
    for x in range(x0, x1 + 1):
        for y in range(AF + 1, AF + 9):
            f.put(x, y, zs, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, zs))
    sign(f, x0 + 2, AF + 1, zs + 3, 8, ["掘削の大空洞", "", "掘削機兵が", "眠っている"])


# ================================================================ 掘削の大空洞（ボス）

RING = [(408, 52), (444, 52), (444, 88), (444, 124), (408, 124), (372, 124), (372, 88), (372, 52)]


def embank(f, cells, top):
    """線路の土手（幅3。上は top）"""
    for (x, z) in cells:
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                for y in range(AF + 1, top + 1):
                    f.put(x + dx, y, z + dz, block("polished_blackstone_bricks") if y == top else block("blackstone"))
                f.reserved[x + dx, z + dz] = True


def steps_up(f, x, z, dx, dz, top):
    """土手へ上がる段（1つずつ）"""
    for k in range(1, top - AF):
        for w in range(-1, 2):
            px = x + dx * k + (w if dz != 0 else 0)
            pz = z + dz * k + (w if dx != 0 else 0)
            for y in range(AF + 1, top - k + 1):
                f.put(px, y, pz, block("polished_blackstone"))
            f.reserved[px, pz] = True


def arena(f):
    cx, cz = ARENA
    top = AF + 2
    y = AF + 3
    veins(f, cx - ARENA_R - 6, cz - ARENA_R - 6, cx + ARENA_R + 6, cz + ARENA_R + 6,
          [("magma_block", 1), ("obsidian", 3), ("crying_obsidian", 1), ("blackstone", 4)], 0.18, 8)
    # 線路の輪（四角。角は丸めない）と、まん中へ向かう4本の支線
    ring_pts = [(408, 52), (444, 52), (444, 88), (444, 124), (408, 124), (372, 124), (372, 88), (372, 52), (408, 52)]
    ring_cells = path_cells(ring_pts)
    spurs = {"n": [(408, 52), (408, 70)], "e": [(444, 88), (426, 88)], "s": [(408, 124), (408, 106)],
             "w": [(372, 88), (390, 88)]}
    spur_cells = {k: path_cells(v) for k, v in spurs.items()}
    embank(f, ring_cells, top)
    for cells in spur_cells.values():
        embank(f, cells, top)
    lay_rails(f, ring_cells[:-1], y, bed="polished_blackstone_bricks")
    for cells in spur_cells.values():
        lay_rails(f, cells[1:], y, bed="polished_blackstone_bricks")
    # 輪の始まり（北西の角のマスは、輪の最初と最後をつなぐ形）
    f.put(372, y, 52, block("rail", shape="south_east", waterlogged=False))
    line = Line("ring", "大空洞の線路", y)
    line.seg("w_n", [(372, 88), (372, 52), (408, 52)], "ring_n")
    line.seg("n_e", [(408, 52), (444, 52), (444, 88)], "ring_e")
    line.seg("e_s", [(444, 88), (444, 124), (408, 124)], "ring_s")
    line.seg("s_w", [(408, 124), (372, 124), (372, 88)], "ring_w")
    line.seg("n_spur", spurs["n"], "impact_n")
    line.seg("e_spur", spurs["e"], "impact_e")
    line.seg("s_spur", spurs["s"], "impact_s")
    line.seg("w_spur", spurs["w"], "impact_w")
    shapes = {"n": ("east_west", "south_west"), "e": ("north_south", "north_west"), "s": ("east_west", "north_east"),
              "w": ("north_south", "south_east")}
    levers = {"n": (408, 49, "south"), "e": (447, 88, "west"), "s": (408, 127, "north"), "w": (369, 88, "east")}
    rails = {"n": (408, 52), "e": (444, 88), "s": (408, 124), "w": (372, 88)}
    names = {"n": "北の分かれ道", "e": "東の分かれ道", "s": "南の分かれ道", "w": "西の分かれ道"}
    normals = {"n": "n_e", "e": "e_s", "s": "s_w", "w": "w_n"}
    for k in ("n", "e", "s", "w"):
        rx, rz = rails[k]
        lx, lz, facing = levers[k]
        f.put(rx, y, rz, block("rail", shape=shapes[k][0], waterlogged=False))
        # 切り替えの台（土手の外がわに張り出した台）
        for ddx in range(-2, 3):
            for ddz in range(-2, 3):
                for yy in range(AF + 1, top + 1):
                    f.put(lx + ddx, yy, lz + ddz, block("polished_blackstone_bricks") if yy == top else block("blackstone"))
                f.reserved[lx + ddx, lz + ddz] = True
        track_lever(f, lx, y, lz, facing, "ring_" + k)
        line.junction("ring_" + k, names[k], rails[k], (lx, y, lz), normals[k], k + "_spur", shapes[k][0], shapes[k][1],
                      seconds=10, solo_seconds=40)
        end = spurs[k][-1]
        ex = end[0] + (0 if k in ("n", "s") else (-1 if k == "e" else 1))
        ez = end[1] + (0 if k in ("e", "w") else (1 if k == "n" else -1))
        embank(f, [(ex, ez)], top)
        bumper(f, ex, y, ez)
        line.end("impact_" + k, (ex, ez), impact=True, radius=6.0, name="大空洞の中ほど")
    line.extra.update({"start": "w_n", "interval": 6, "speed": 7.0, "boss": True, "max_junctions": 8, "required": False})
    f.lines.append(line)
    # 土手へ上がる段（四つの角の外がわと、四つの台）
    steps_up(f, 408, 47, 0, -1, top)
    steps_up(f, 449, 88, 1, 0, top)
    steps_up(f, 408, 129, 0, 1, top)
    steps_up(f, 367, 88, -1, 0, top)
    # 12月5日：土手は幅3なので、段は土手の内がわのふちの外に置く（前は土手の中に重なって段にならず、輪の内がわが高さ2の
    # 土手に囲まれて上がれなかった）
    for (sx, sz, dx, dz) in ((390, 52, 0, 1), (426, 52, 0, 1), (444, 70, -1, 0), (444, 106, -1, 0), (426, 124, 0, -1),
                             (390, 124, 0, -1), (372, 106, 1, 0), (372, 70, 1, 0)):
        steps_up(f, sx + dx, sz + dz, dx, dz, top)
    # 島（4つ。溶岩が満ちても乾いている高い所）
    islands = [(390, 70), (426, 70), (390, 106), (426, 106)]
    for (ix, iz) in islands:
        for x in range(ix - 4, ix + 5):
            for z in range(iz - 4, iz + 5):
                if math.hypot(x - ix, z - iz) <= 4.2 and not f.reserved[x, z]:
                    for yy in range(AF + 1, top + 1):
                        f.put(x, yy, z, block("basalt", axis="y") if yy < top else block("smooth_basalt"))
                    f.reserved[x, z] = True
        steps_up(f, ix, iz + 4, 0, 1, top)      # 島のふち（iz+4）のすぐ外に段（前は1マス離れていて上がれなかった）
    # 冷たい風穴（輪の四つの角。熱が冷える）
    vents = []
    for (vx, vz) in ((372, 52), (444, 52), (444, 124), (372, 124)):
        ox = vx + (-2 if vx < cx else 2)
        oz = vz + (-2 if vz < cz else 2)
        for x in range(ox - 1, ox + 2):
            for z in range(oz - 1, oz + 2):
                for yy in range(AF + 1, top + 1):
                    f.put(x, yy, z, block("packed_ice") if yy == top else block("blackstone"))
                f.reserved[x, z] = True
        f.put(ox, top, oz, block("blue_ice"))
        vents.append([ox, top + 1, oz])
        f.cool_spots.append({"id": "vent_%d" % len(vents), "name": "冷たい風穴", "pos": [ox, top + 1, oz], "radius": 3.0,
                             "rate": 16.0, "arena": True})
    # 出口の円と次の階への円（北の壁の前の高い段の上）
    for x in range(392, 426):
        for z in range(36, 46):
            if f.play[x, z]:
                for yy in range(AF + 1, top + 1):
                    f.put(x, yy, z, block("polished_blackstone_bricks") if yy == top else block("blackstone"))
                f.reserved[x, z] = True
    steps_up(f, 400, 45, 0, 1, top)          # 段のふち（z=45）のすぐ外に段（前は1マス離れていて上がれなかった）
    steps_up(f, 416, 45, 0, 1, top)
    exc, ezc = 398, 40
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, top, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("gold_block"))
    f.exit_circle = (exc, ezc)
    f.arena_top = top
    # 柱の灯り（大空洞のふち）
    for k in range(16):
        a = k * math.pi / 8
        lx = int(round(cx + math.cos(a) * (ARENA_R - 3)))
        lz = int(round(cz + math.sin(a) * (ARENA_R - 3)))
        if not f.play[lx, lz] or f.reserved[lx, lz]:
            continue
        for yy in range(AF + 1, AF + 7):
            f.put(lx, yy, lz, block("polished_basalt", axis="y"))
        f.put(lx, AF + 7, lz, block("shroomlight"))
        f.reserved[lx, lz] = True
    light_grid(f, cx - ARENA_R, cz - ARENA_R, cx + ARENA_R, cz + ARENA_R, step=8, level=13, above=8)
    f.boss_marks = {
        "center": [[cx, AF + 1, cz]],
        "levers": [[levers[k][0], y, levers[k][1]] for k in ("n", "e", "s", "w")],
        "impacts": [[e["pos"][0], y, e["pos"][2]] for e in line.ends],
        "islands": [[ix, top + 1, iz] for (ix, iz) in islands],
        "vents": vents,
        "ring": [[x, y, z] for (x, z) in RING],
        # 溶岩が満ちる低い床の範囲（線路の輪の内がわ。立つ高さ AF+1 の2つの角）。島・土手・風穴は床より高いので満ちない
        "arena_floor": [[373, AF + 1, 53], [443, AF + 1, 123]],
    }
    f.heat_zones.append({"id": "arena", "name": "掘削の大空洞", "box": [cx - ARENA_R, AF - 2, cz - ARENA_R, cx + ARENA_R, AF + 40,
                                                                    cz + ARENA_R], "rate": 2.0, "arena": True})
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, AF, cz - ARENA_R, cx + ARENA_R, AF + 30, cz + ARENA_R]})


# ================================================================ 敵の出る所

# (id, 敵, x, y, z, 半径, 最大, 湧きなおし秒, (組の最小, 最大), 近づく距離)
SPAWNS = [
    # 坑口と第一坑道（坑夫の残響は、近づいても自分からは襲わない）
    ("ent_echoes", "miner_echo", 380, G + 1, 750, 12, 2, 120, (1, 1), 30),
    ("main_bats", "fire_bat", 408, G + 1, 690, 8, 3, 90, (2, 3), 30),
    ("main_golems", "drill_golem", 408, G + 1, 620, 6, 2, 100, (1, 1), 30),
    # 採石場（爆ぜ岩は岩に化けている）
    ("quarry_rocks_w", "burst_rock", 100, G - 2, 700, 24, 4, 150, (2, 3), 24),
    ("quarry_rocks_e", "burst_rock", 230, G - 2, 730, 22, 3, 150, (1, 2), 24),
    ("quarry_golems", "drill_golem", 170, G - 5, 690, 18, 2, 100, (1, 2), 34),
    ("quarry_echoes", "miner_echo", 220, G - 1, 640, 14, 2, 120, (1, 1), 28),
    # エミルの坑
    ("emil_echoes", "miner_echo", 716, G + 1, 730, 6, 2, 120, (1, 2), 26),
    # 溶岩の川
    ("river_lizards_s", "lava_lizard", 360, G + 1, 560, 16, 3, 90, (1, 2), 34),
    ("river_lizards_n", "lava_lizard", 460, G + 1, 470, 16, 3, 90, (1, 2), 34),
    ("river_bats", "fire_bat", 408, G + 1, 550, 14, 4, 90, (2, 3), 34),
    ("river_bats_w", "fire_bat", 330, G + 1, 462, 12, 3, 90, (2, 3), 30),
    # 結晶の鉱脈の回廊
    ("gallery_golems", "drill_golem", 196, G + 1, 458, 10, 2, 100, (1, 1), 30),
    ("gallery_rocks", "burst_rock", 130, G + 1, 518, 30, 3, 150, (1, 2), 24),
    ("gallery_bats", "fire_bat", 210, G + 1, 500, 12, 3, 90, (2, 3), 30),
    ("gallery_echoes", "miner_echo", 66, G + 1, 480, 8, 2, 120, (1, 1), 26),
    # 掘削機の墓場
    ("grave_golems_w", "drill_golem", 600, G + 1, 470, 16, 3, 100, (1, 2), 36),
    ("grave_golems_e", "drill_golem", 740, G + 1, 540, 14, 2, 100, (1, 2), 34),
    ("grave_rocks", "burst_rock", 660, G + 1, 520, 22, 3, 150, (1, 2), 24),
    ("grave_lizards", "lava_lizard", 690, G + 1, 500, 12, 2, 90, (1, 1), 30),
    ("grave_echoes", "miner_echo", 620, G + 1, 400, 10, 2, 120, (1, 1), 26),
    # 白い空洞（深い所。強い組）
    ("hollow_golems_s", "drill_golem", 170, G + 1, 330, 18, 3, 90, (2, 2), 36),
    ("hollow_bats", "fire_bat", 80, G + 1, 220, 18, 4, 80, (3, 4), 36),
    ("hollow_golems_n", "drill_golem", 190, G + 1, 200, 26, 4, 90, (2, 3), 40),
    ("hollow_echoes", "miner_echo", 240, G + 1, 230, 18, 3, 100, (1, 2), 30),
    ("hollow_rocks", "burst_rock", 150, G + 1, 160, 20, 4, 140, (2, 3), 24),
    # 選鉱場
    ("yard_golems_w", "drill_golem", 344, G + 1, 330, 14, 2, 100, (1, 1), 34),
    ("yard_golems_e", "drill_golem", 470, G + 1, 260, 14, 2, 100, (1, 1), 34),
    ("yard_echoes", "miner_echo", 440, G + 1, 350, 14, 2, 120, (1, 1), 28),
    ("yard_bats", "fire_bat", 360, G + 1, 260, 12, 3, 90, (2, 3), 30),
    # 火喰いの巣
    ("roost_bats_w", "fire_bat", 580, G + 1, 260, 22, 5, 70, (3, 4), 40),
    ("roost_bats_e", "fire_bat", 760, G + 1, 260, 22, 5, 70, (3, 4), 40),
    ("roost_lizards", "lava_lizard", 650, G + 1, 200, 18, 3, 90, (1, 2), 34),
    ("roost_rocks", "burst_rock", 640, G + 1, 330, 18, 3, 150, (1, 2), 24),
]

# 日替わり（進行日ごとに、3通りから選ぶ。1つ目はもとのまま）【補完】
DAILY = {
    "quarry_rocks_w": [{}, {"center": (90, 650)}, {"center": (120, 760), "group": [3, 3]}],
    "river_bats": [{}, {"center": (360, 552)}, {"center": (450, 560), "group": [3, 3]}],
    "gallery_rocks": [{}, {"center": (196, 398)}, {"center": (66, 540), "group": [2, 2]}],
    "grave_golems_w": [{}, {"center": (640, 430)}, {"center": (580, 540), "group": [2, 2]}],
    "hollow_golems_n": [{}, {"center": (220, 170)}, {"center": (160, 230), "group": [3, 3]}],
    "roost_bats_w": [{}, {"center": (600, 300)}, {"center": (560, 200), "group": [4, 4]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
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
                    e["center"] = [dx, int(f.fh[dx, dz]) + 1, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板・追跡・防衛・群れが散る）

HEAT_TEXT = ("溶岩の川のそばでは、体に熱がたまる。熱がたまるほど、足が重くなる。泉のそばで休むか、氷の魔法で冷やし合え。"
             "熱い所を抜けるときは、まとまって速く。ひとりで長く立ち止まるな")
YARD_TEXT = ("荷車は、分かれ道の台を右クリックすると、しばらく行き先が変わる。台は一つの分かれ道に一人ずつ。荷車が近づいたら切り替えよ。"
             "三つの分かれ道をすべて砕石機の方へ向ければ、荷が砕け、北の大扉が開く")
BOSS_TEXT = ("掘削機兵は、厚い鎧に守られている。輪の線路を走る荷車を、分かれ道で内へ向けよ。荷車が止めにぶつかるとき、そのそばに掘削機兵が"
             "いれば、鎧がはがれる。誘い込む者と、切り替える者に分かれよ。\n溶岩が満ちるときは、土手と島の上へ。熱は、四つの角の冷たい風穴で"
             "冷ませ。炉が暴走したら、風穴へ逃げるか、荷車をぶつけて止めよ。最後の全力の掘進では、荷車が二倍で走る")


def route_json(f):
    cx, cy, cz = f.route["camp_fire"]
    yx, yy, yz = f.route["yard_rest"]
    ax, ay, az = f.route["yard_altar"]
    return {
        "rest_spots": [{"id": "camp", "name": "坑夫の休み処", "pos": [cx, cy, cz], "radius": 7.0},
                       {"id": "yard_office", "name": "選鉱場の詰所", "pos": [yx, yy, yz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["heat_tablet"]), "title": "見張り小屋の書きつけ", "text": HEAT_TEXT},
            {"pos": list(f.route["yard_tablet"]), "title": "選鉱場の掲示", "text": YARD_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "掘削の記録板", "text": BOSS_TEXT},
            {"pos": list(f.route["record"]), "title": "採掘記録",
             "text": "採掘局の年次報告。人々のつながりを結晶に蓄えれば、もう誰かを頼る必要はない。\n"
                     "結晶の取引量は、前の年の三倍。「つながり」は、いまや最も高く売れる品である。"},
        ],
        "chases": [{
            "id": "ore_lizard", "name": "灼鋼の原石をくわえた溶岩トカゲ", "enemy": "amemaru:lava_lizard",
            "variant": "amemaru:lava_lizard_carrier", "spots": [[210, G + 1, 470], [130, G + 1, 398], [262, G + 1, 566]],
            "den": [290, G + 1, 462], "activation": 44, "notice": 12, "respawn_seconds": 240, "exp": 200,
            "items": [{"item": "amemaru:scorch_ore", "count": 3}, {"item": "amemaru:magma_core", "count": 1}],
            "escaped": "%sは、溶岩の川へ逃げこんだ……",
            "caught": "%sに追いついた！ くわえていた原石の中で、小さな熱が脈打っている",
        }],
        "defenses": [{
            "id": "yard_lamp", "name": "選鉱場の灯の守り", "altar": [ax, ay, az], "radius": 26, "reach": 7, "seconds": 60,
            "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:fire_bat", "count": 3},
                      {"at": 10, "enemy": "amemaru:drill_golem", "count": 1},
                      {"at": 20, "enemy": "amemaru:fire_bat", "count": 3},
                      {"at": 30, "enemy": "amemaru:lava_lizard", "count": 2},
                      {"at": 40, "enemy": "amemaru:drill_golem", "count": 2}],
            "spawns": [[ax - 16, G + 1, az - 10], [ax + 16, G + 1, az - 10], [ax, G + 1, az - 24], [ax - 20, G + 1, az + 8]],
            "exp": 280,
            "items": [{"item": "amemaru:scorch_ore", "count": 2}, {"item": "amemaru:drill_tip", "count": 2}],
            "start": "灯を守れ！ %s秒、火喰いコウモリに灯を喰わせるな",
            "done": "%sを守りきった！ 灯の下で、荷車の車輪が静かに光った",
            "failed": "%sの灯が、火喰いコウモリに喰われてしまった……",
        }],
        "scatter": {"guardian": "bat_elder", "enemy": "amemaru:fire_bat", "seconds": 600,
                    "message": "炎呑みの大コウモリが落ちると、火喰いコウモリの群れが、坑道の奥へ散っていった……"},
    }


# ================================================================ つながる形（柵・塀・板ガラス・鉄格子）

NONSOLID_SUFFIX = ("_slab", "_stairs", "_carpet", "_candle", "_torch", "_sign", "_banner", "_trapdoor", "_bed", "_button",
                   "_pressure_plate")
NONSOLID = {"snow", "light", "lantern", "soul_lantern", "chain", "end_rod", "water", "lava", "lectern", "campfire",
            "soul_campfire", "rail", "bell", "hopper", "amethyst_cluster", "pointed_dripstone", "cobweb", "anvil",
            "cartography_table"}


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
            f.put(x, y, z, block(name, up=not straight or above is not None, waterlogged=False,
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
    top = f.arena_top
    return {
        "_comment": "塔の11階「灼熱の坑道」（tools/mapgen/build_floor11.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 3,
        "name": "灼熱の坑道",
        "chapter_title": "第3章　灼熱の深層",
        "recommended_level": [44, 51],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor11/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:grand_borer",
            "name": "掘削の大空洞",
            "spawn": {"pos": [cx + 0.5, AF + 1, cz - 20.5], "yaw": 0},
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
        "pillars_done": "荷が砕け、選鉱場の大扉が、重い音を立てて開いた……",
        "spawns": spawn_zones(f),
        "guardians": f.guardians,
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 坑道の熱気（赤い霧・燃えかすが舞う）
        "environment": {"fog": [22, 130], "fog_color": "#3A1C10", "weather": "embers"},
        "abyss_y": AF - 6,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "tracks+guardians",
        "heat": {"rise": 2.5, "fall": 2.0, "max": 100, "zones": f.heat_zones, "cool": f.cool_spots,
                 # 熱がたまるほど足が重くなる（50で−10%・75で−20%・100で−30%）。冷気の魔法（ウィザードの氷結の流派の、氷の技）で、
                 # まわりの仲間ごと冷える（雷の技・瞬転は冷えない）
                 "slow": [[50, 0.10], [75, 0.20], [100, 0.30]], "frost_skill": 35.0, "frost_radius": 8.0,
                 "frost_skills": ["amemaru:wizard/" + n for n in ("frost_circle", "frost_mist", "ice_shard", "blizzard", "ice_garden",
                                                                   "absolute_zero")]},
        "tracks": {"lines": [line.json() for line in f.lines]},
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
    layout(f)
    rock_fill(f)
    carve(f)
    edge_walls(f)
    arena(f)
    ramp(f)
    yard(f)
    roost(f)
    hollows(f)
    graveyard(f)
    gallery(f)
    river(f)
    emil_shaft(f)
    camp(f)
    quarry(f)
    main_tunnel(f)
    entrance(f)
    connections(f)
    finalize(f)
    # 12月5日：歩ける所の直し（落ちると出られない穴・意図しない奈落の縁・階の外へ出られる所。fixes/floor11.json）
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, 11)
    return f


def connections(f):
    """坑道（区画をつなぐ所）の支えと灯り"""
    for (x0, z0, x1, z1, axis) in ((300, 748, 344, 756, "x"), (472, 748, 520, 756, "x"), (156, 580, 164, 604, "z"),
                                   (268, 458, 300, 466, "x"), (597, 584, 607, 624, "z"), (520, 462, 540, 470, "x"),
                                   (136, 360, 144, 380, "z"), (300, 326, 320, 334, "x"), (402, 412, 414, 440, "z"),
                                   (500, 296, 520, 304, "x"), (655, 360, 665, 384, "z"), (684, 697, 716, 703, "x")):
        props(f, x0, z0, x1, z1, axis, step=8)
        light_grid(f, x0, z0, x1, z1, step=6, level=10, above=4)


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor11") if out else os.path.join(RES, "structures", "map", "floor11")
    json_path = os.path.join(out, "floor11.json") if out else os.path.join(RES, "amemaru", "floors", "floor11.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "線路:", [ln.id for ln in f.lines],
          "熱い所:", len(f.heat_zones), "冷える所:", len(f.cool_spots), "見えない灯:", f.lights)
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor11_map.png"))


def render_top(f, data, path, scale=1):
    """上から見た地図（歩ける所の床の色。天井は描かない。湧く所・線路・宝箱・守り手・熱い所）"""
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (40, 34, 32)
    colors = {S_MINE: (150, 120, 96), S_SLAG: (90, 70, 66), S_CRYSTAL: (190, 160, 220), S_WHITE: (240, 240, 240),
              S_QUARRY: (160, 156, 150), S_CAMP: (170, 120, 70), S_ARENA: (110, 70, 60), S_YARD: (140, 112, 90),
              S_ROOST: (120, 60, 50)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    for (x0, y0, z0, x1, y1, z1) in f.lava:
        rgb[x0:x1 + 1, z0:z1 + 1] = (255, 110, 20)
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    for line in data["tracks"]["lines"]:
        for seg in line["segments"]:
            pts = [(p[0] * scale, p[2] * scale) for p in seg["points"]]
            dr.line(pts, fill=(60, 220, 255), width=2)
        for j in line["junctions"]:
            x, _, z = j["lever"]
            dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(0, 255, 120), width=2)
    for zn in data["heat"]["zones"]:
        x0, _, z0, x1, _, z1 = zn["box"]
        dr.rectangle((x0 * scale, z0 * scale, x1 * scale, z1 * scale), outline=(255, 60, 0), width=1)
    for c in data["heat"]["cool"]:
        x, _, z = c["pos"]
        r = c["radius"]
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=(80, 160, 255), width=2)
    cols = {"drill_golem": (200, 160, 60), "lava_lizard": (255, 80, 40), "fire_bat": (255, 200, 0), "miner_echo": (200, 200, 255),
            "burst_rock": (160, 160, 160)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = zn["radius"]
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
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
