"""看板が、読める向きか確かめる（11月24日のご指示「すべての階層で壁側に看板が向いていて見づらいところがあります」。
11月29日のご指示「看板が建物側を向いていて見づらいものや壁のブロックに埋まっているものがあるので見直して来る道の方向に文字を
見せるように設置」で、街と6〜9階も見るようにし、壁の看板も見るようにした）。

使い方: python3 tools/mapgen/check_signs.py [階 ...] [--city] [--json 出す所]
        （何も書かなければ 1〜9 階と街。階だけ書けばその階だけ。--city は街だけ）

構造物ファイル（塔の階は src/main/resources/data/amemaru/structures/map/floorN/、街は conelia/ を地図を組むときの位置に並べる
（check_city.py）。はじめの形と育ったあとの形）を読み、看板ごとに、字の面（立て看板は rotation、壁の看板は facing の向き。
この Mod の看板は、ふつう字を表にだけ書いている）を、仕掛けをすべて解いた形（扉・門・封印を開けた形）で見る：
  1. すぐ前のマスが、ふさがっていない（立て看板も壁の看板も。ふさがっていると、看板が壁に埋まって字が見えない）
  2. 壁の看板は、うしろ（付けた所）に壁がある
  3. 前の3マスのうちに壁があって、後ろは空いている（壁を向いている）ことがない
  4. 字の面の側に、人の立てる所（入口・中央広場から歩いて行けて、看板が見える所。看板から5ブロック・高さ ±2）がある
     （後ろの側にだけあるのは、建物側・壁側を向いている）
  5. 人が来る側を向いている：歩いて看板のまわり（4ブロック・看板から見える所）にはじめて着くあたりが、字の面の側（正面から
     70 度のうち）にある（壁の看板は、付けた壁と反対にしか向けないので見ない）
おかしい看板は、直す向き（人が来る側にいちばん近く、前の3マスに壁のない向き。16 方位）を添えて出す。終わりの値はおかしい看板の数。
両面に字のある看板（吊り看板と、裏にも同じ字を書いた立て看板。11月29日：自由市場の露店の札と、地下遊技場・新台の間の島の札を
両面にした）は、向きを見ない（両側がふさがっていないかだけ見る）。
"""
import glob
import json
import math
import os
import sys
from collections import deque

import nbtlib
import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
STRUCT = os.path.join(ROOT, "src/main/resources/data/amemaru/structures/map")
FLOORS = os.path.join(ROOT, "src/main/resources/data/amemaru/amemaru/floors")

# 当たり判定のない（または、立つのにも見るのにも邪魔にならない）もの
PASSABLE_WORDS = ("_sign", "light", "grass", "fern", "bluet", "cornflower", "dandelion", "lily_of_the_valley", "oxeye_daisy", "poppy",
                  "mushroom", "carpet", "banner", "vine", "lichen", "button", "water", "sound_plate", "floor_seal", "chain", "end_rod",
                  "lightning_rod")
SOLID_EXCEPTIONS = ("mushroom_block", "grass_block", "mushroom_stem")
FACING = {"south": 0, "west": 4, "north": 8, "east": 12}
NAMES = ["南", "南南西", "南西", "西南西", "西", "西北西", "北西", "北北西", "北", "北北東", "北東", "東北東", "東", "東南東", "南東", "南南東"]
APPROACH_RADIUS = 4
FACE_COS = math.cos(math.radians(70))


def passable(name):
    short = name.split(":", 1)[1]
    if short == "snow":
        return True     # 積もった雪（薄い。上を歩けて、見るのも邪魔しない。11月29日：前は壁として数え、6〜9階の看板を見誤った）
    if any(w in short for w in SOLID_EXCEPTIONS):
        return False
    return short == "air" or any(w in short for w in PASSABLE_WORDS)


def load(floor):
    with open(os.path.join(FLOORS, "floor%d.json" % floor), encoding="utf-8") as fh:
        d = json.load(fh)
    sx, sy, sz = d["size"]
    piece = d["piece_size"]
    solid = np.zeros((sx, sy + 8, sz), dtype=bool)
    water = np.zeros((sx, sy + 8, sz), dtype=bool)
    signs = []
    for path in glob.glob(os.path.join(STRUCT, "floor%d" % floor, "p*_*.nbt")):
        px, pz = (int(v) for v in os.path.basename(path)[1:-4].split("_"))
        t = nbtlib.load(path)
        pal = []
        for e in t["palette"]:
            props = {str(k): str(v) for k, v in e.get("Properties", {}).items()}
            pal.append((str(e["Name"]), props))
        for b in t["blocks"]:
            x, y, z = (int(v) for v in b["pos"])
            x += px * piece
            z += pz * piece
            name, props = pal[int(b["state"])]
            if not (0 <= x < sx and 0 <= y < solid.shape[1] and 0 <= z < sz):
                continue
            if not passable(name):
                solid[x, y, z] = True
            if name.endswith(":water") or props.get("waterlogged") == "true" and not name.endswith("_sign"):
                water[x, y, z] = True
            if name.endswith("_sign"):
                text, back = side_lines(b.get("nbt"), "front_text"), side_lines(b.get("nbt"), "back_text")
                sign = sign_of(name, props)
                if sign is None:
                    continue
                rot, kind = sign
                signs.append({"pos": (x, y, z), "rot": rot, "wall": kind == "wall", "kind": kind, "name": name,
                              "both": kind == "stand" and bool(back), "text": text, "where": "%d階" % floor})
    # 仕掛けをすべて解いたときの形で見る（壁画・歌・水門の扉、仕掛け石の門、ボスの部屋の封印を開ける）
    boxes = []
    for m in d.get("murals", []) + d.get("songs", []) + d.get("light_mazes", []):
        if "door" in m:
            boxes.append(m["door"]["box"])
    lineage = d.get("lineage") or {}
    for g in lineage.get("groups", []):
        if "door" in g:
            boxes.append(g["door"]["box"])
    if lineage.get("queen") and "door" in lineage["queen"]:
        boxes.append(lineage["queen"]["door"]["box"])
    for g in d.get("floodgates", []):
        for door in g.get("doors") or []:
            boxes.append(door["box"])
    for sw in d.get("switches", []):
        (a0, b0, c0), (a1, b1, c1) = sw["gate"]
        boxes.append([a0, b0, c0, a1, b1, c1])
    # 12月6日（17階）：つぼみの門（助け合いの花で開く）
    for g in (d.get("garden") or {}).get("gates", []):
        boxes.append(g["door"]["box"])
    # 12月7日（18階）：至聖所の扉（誓いの文で開く）・天秤の扉
    sanctum = d.get("sanctum") or {}
    if sanctum.get("door"):
        boxes.append(sanctum["door"]["box"])
    for b in sanctum.get("balances", []):
        boxes.append(b["door"]["box"])
    (a0, b0, c0), (a1, b1, c1) = d["boss_room"]["seal"]
    boxes.append([a0, b0, c0, a1, b1, c1])
    for x0, y0, z0, x1, y1, z1 in boxes:
        solid[min(x0, x1):max(x0, x1) + 1, min(y0, y1):max(y0, y1) + 1, min(z0, z1):max(z0, z1) + 1] = False
    # 3階：水門で水を引いた形（水の区画の水を、low の1つ上から high まで引く。tower/waterway/FloodgateService.queue と同じ。
    # 11月29日：前は水を残したままで、沈んだ区画・堀の向こうの看板を「歩いて行けない」と見誤った）
    sections = {w["id"]: w for w in d.get("water_sections", [])}
    for g in d.get("floodgates", []):
        for sid in g.get("drains") or []:
            w = sections.get(sid)
            if w is None:
                continue
            x0, y0, z0, x1, y1, z1 = w["box"]
            water[min(x0, x1):max(x0, x1) + 1, w["low"] + 1:w["high"] + 1, min(z0, z1):max(z0, z1) + 1] = False
    # 8階：鐘をすべて鳴らした形（入江の鐘で石橋が浮かび、湖の鐘で祠のふたが開く。11月29日）
    for bell in d.get("bells", []):
        for r in bell.get("raises") or []:
            x0, y0, z0, x1, y1, z1 = r["box"]
            sl = (slice(min(x0, x1), max(x0, x1) + 1), slice(min(y0, y1), max(y0, y1) + 1), slice(min(z0, z1), max(z0, z1) + 1))
            solid[sl] = True
            water[sl] = False
        for o in bell.get("opens") or []:
            x0, y0, z0, x1, y1, z1 = o["box"]
            solid[min(x0, x1):max(x0, x1) + 1, min(y0, y1):max(y0, y1) + 1, min(z0, z1):max(z0, z1) + 1] = False
    # 12月7日（18階）：逆さの回廊の床の切れ目は、天井を歩いて渡る。歩くときは、床があるものとする
    for zone in (sanctum.get("gravity") or {}).get("zones", []):
        x0, _, z0, x1, _, z1 = zone["box"]
        solid[x0:x1 + 1, zone["floor_y"], z0:z1 + 1] = True
    entrance = tuple(int(math.floor(v)) for v in d["entrance"]["pos"])
    return solid, signs, entrance, water


def side_lines(nbt, side):
    """看板の片面（front_text か back_text）の、空でない行。"""
    lines = []
    if nbt is None or side not in nbt:
        return lines
    for line in nbt[side]["messages"]:
        v = str(line)
        try:
            v = json.loads(v)
            v = v if isinstance(v, str) else v.get("text", "")
        except (ValueError, AttributeError):
            pass
        if v:
            lines.append(v)
    return lines


def sign_of(name, props):
    """看板の (向き 0〜15, 種類)。種類は stand（立て看板）・wall（壁の看板）・hanging（吊り看板。両面に字）。看板でなければ None。"""
    if not name.endswith("_sign"):
        return None
    if name.endswith("_hanging_sign"):
        if "rotation" in props:
            return int(props["rotation"]), "hanging"
        return FACING.get(props.get("facing"), 0), "hanging"
    if "rotation" in props:
        return int(props["rotation"]), "stand"
    if "facing" in props:
        return FACING[props["facing"]], "wall"
    return None


def front_vec(rot):
    a = math.radians(rot * 22.5)
    return -math.sin(a), math.cos(a)


def stand_grid(solid, water=None):
    """立てる所（足と頭が空いていて、足の下が固い）。water があれば、水に浮いている所（足が水の中）も入れる（泳いで渡れる）。"""
    stand = np.zeros_like(solid)
    below = solid[:, :-2, :]
    if water is not None:
        below = below | (water[:, 1:-1, :] & ~water[:, 2:, :])
    stand[:, 1:-1, :] = ~solid[:, 1:-1, :] & ~solid[:, 2:, :] & below
    return stand


def walk(stand, start):
    """入口から歩いた歩数（立てる所ごと。行けない所は -1）。1段は上がれる・下りは8段まで。"""
    sx, sy, sz = stand.shape
    dist = np.full(stand.shape, -1, dtype=np.int32)
    x, y, z = start
    for dy in range(0, 4):
        if 0 <= y - dy < sy and stand[x, y - dy, z]:
            y -= dy
            break
        if 0 <= y + dy < sy and stand[x, y + dy, z]:
            y += dy
            break
    if not stand[x, y, z]:
        return dist
    dist[x, y, z] = 0
    q = deque([(x, y, z)])
    steps = (0, 1, -1, -2, -3, -4, -5, -6, -7, -8)
    while q:
        x, y, z = q.popleft()
        d = dist[x, y, z] + 1
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < sx and 0 <= nz < sz):
                continue
            for dy in steps:
                ny = y + dy
                if 0 < ny < sy - 1 and stand[nx, ny, nz]:
                    if dist[nx, ny, nz] < 0:
                        dist[nx, ny, nz] = d
                        q.append((nx, ny, nz))
                    break
    return dist


class FloorWorld:
    """塔の階（numpy の格子。入口から歩いた歩数）。"""

    def __init__(self, floor):
        solid, signs, entrance, water = load(floor)
        self.grid = solid
        self.signs = signs
        self.dist_grid = walk(stand_grid(solid, water), entrance)
        self.label = "%d階" % floor

    def solid(self, x, y, z):
        g = self.grid
        if not (0 <= x < g.shape[0] and 0 <= z < g.shape[2]):
            return True
        if not (0 <= y < g.shape[1]):
            return False
        return bool(g[x, y, z])

    def dist(self, x, y, z):
        g = self.dist_grid
        if 0 <= x < g.shape[0] and 0 <= y < g.shape[1] and 0 <= z < g.shape[2]:
            return int(g[x, y, z])
        return -1

    def holds(self, x, y, z):
        """壁の看板を付けられるか（ブロックがある）。"""
        return self.solid(x, y, z)


class CityWorld:
    """コネリアの街（check_city.py の並べた街。中央広場の大結晶の南から歩いた歩数）。stage は start（はじめの形）か grown。"""

    def __init__(self, stage):
        sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
        import check_city as cc
        self.cc = cc
        cc.IRON_OK = True   # 鉄の扉（倉庫の小部屋など）も、仕組みで開くので通れる
        self.city = cc.City(stage)
        self.label = "街（%s）" % ("はじめの形" if stage == "start" else "育ったあとの形")
        start = (0, 1, 12)
        reach, via = cc.walk(self.city, [start], cc.BOUNDS)
        self.d = {start: 0}

        def depth(c):
            chain = []
            while c not in self.d:
                chain.append(c)
                c = via[c]
            d0 = self.d[c]
            for cell in reversed(chain):
                d0 += 1
                self.d[cell] = d0
            return d0

        for c in reach:
            depth(c)
        self.signs = []
        origins = {}
        for name, (ox, oy, oz), fac, base in cc.town_placements() + cc.PLACEMENTS:
            origins[name] = (ox, oy, oz)
        for (x, y, z), st in self.city.world.items():
            props = dict(st[1])
            sign = sign_of(st[0], props)
            if sign is None:
                continue
            rot, kind = sign
            owner = self.city.owner.get((x, y, z))
            o = origins.get(owner, (0, 0, 0))
            local = (x - o[0], y - o[1], z - o[2])
            text, back = sign_texts(owner).get(local, ([], []))
            self.signs.append({"pos": (x, y, z), "rot": rot, "wall": kind == "wall", "kind": kind, "name": "minecraft:" + st[0],
                               "both": kind == "stand" and bool(back), "text": text,
                               "where": "%s（%s・構造物の中 %d, %d, %d）" % (self.label, owner, local[0], local[1], local[2]),
                               "owner": owner, "local": local})

    def solid(self, x, y, z):
        return self.cc.full_cube(self.city.name(x, y, z))

    def dist(self, x, y, z):
        return self.d.get((x, y, z), -1)

    def holds(self, x, y, z):
        """壁の看板を付けられるか（空気・水・草花でない。柵・塀・ガラス・葉・板などにも付けられる）。"""
        n = self.city.name(x, y, z)
        return n not in ("air", "cave_air", "void_air", "structure_void", "water", "light", "__lot__") and n not in self.cc.FLOWERS


_TEXTS = {}


def sign_texts(owner):
    """街の構造物の看板の字（構造物の中の位置 → (表の行, 裏の行)）。"""
    if owner in _TEXTS:
        return _TEXTS[owner]
    out = {}
    path = os.path.join(STRUCT, "conelia", owner + ".nbt") if owner else None
    if path and os.path.exists(path):
        t = nbtlib.load(path)
        for b in t["blocks"]:
            nbt = b.get("nbt")
            if nbt is None or "front_text" not in nbt:
                continue
            out[tuple(int(c) for c in b["pos"])] = (side_lines(nbt, "front_text"), side_lines(nbt, "back_text"))
    _TEXTS[owner] = out
    return out


def visible(world, pos, cell):
    """看板（の真ん中）から、そのマスに立つ人の目（足もとから 1.6）まで、固いブロックにさえぎられずに見えるか。"""
    x0, y0, z0 = pos
    ax, ay, az = x0 + 0.5, y0 + 0.5, z0 + 0.5
    bx, by, bz = cell[0] + 0.5, cell[1] + 1.6, cell[2] + 0.5
    n = int(max(abs(bx - ax), abs(by - ay), abs(bz - az)) * 4) + 1
    for i in range(1, n):
        t = i / n
        x, y, z = int(math.floor(ax + (bx - ax) * t)), int(math.floor(ay + (by - ay) * t)), int(math.floor(az + (bz - az) * t))
        if (x, y, z) == (x0, y0, z0):
            continue
        if world.solid(x, y, z):
            return False
    return True


def near_cells(world, pos, radius):
    """看板のまわり（radius ブロック・高さ 6 下から 2 上まで。門の上の看板は下から見上げる）で、歩いて行けて看板が見える所：[(歩数, 横の向き dx/r, dz/r)]（向きごとにいちばん近い高さ）"""
    x0, y0, z0 = pos
    cells = []
    for dx in range(-radius, radius + 1):
        for dz in range(-radius, radius + 1):
            r = math.hypot(dx, dz)
            if r < 1 or r > radius:
                continue
            best = None
            for dy in range(-6, 3):
                x, y, z = x0 + dx, y0 + dy, z0 + dz
                d = world.dist(x, y, z)
                if d >= 0 and (best is None or d < best) and visible(world, pos, (x, y, z)):
                    best = d
            if best is not None:
                cells.append((best, dx / r, dz / r))
    return cells


def approach(world, pos):
    """看板のまわり（看板から見える所）で、入口からはじめて着くあたり（いちばん早く着く所から3歩のうちの所）の、
    看板から見た向き（平均）。着けなければ None。"""
    cells = near_cells(world, pos, APPROACH_RADIUS)
    if not cells:
        return None
    first = min(c[0] for c in cells)
    vx = sum(c[1] for c in cells if c[0] <= first + 3)
    vz = sum(c[2] for c in cells if c[0] <= first + 3)
    n = math.hypot(vx, vz)
    if n < 1e-6:
        return None
    return vx / n, vz / n


def sides(world, pos, rot):
    """字の面の側と後ろの側の、歩いて行けて看板が見える所の数（看板から5ブロック。字の面の側になければ、高い所の看板
    （門の上・建物の正面の高い所）として、12ブロック・14下までの所から見上げられるかも見る）。"""
    fx, fz = front_vec(rot)

    def count(cells):
        front = back = 0
        for _, vx, vz in cells:
            dot = vx * fx + vz * fz
            if dot >= 0.2:
                front += 1
            elif dot <= -0.2:
                back += 1
        return front, back

    front, back = count(near_cells(world, pos, 5))
    if front == 0:
        front, back = count(far_cells(world, pos, 12, 14))
    return front, back


def far_cells(world, pos, radius, below):
    """看板の前の遠く（radius ブロック・below 下まで）で、歩いて行けて看板が見える所（字の面の側を見るだけなので、間引いて見る）。"""
    x0, y0, z0 = pos
    cells = []
    for dx in range(-radius, radius + 1, 2):
        for dz in range(-radius, radius + 1, 2):
            r = math.hypot(dx, dz)
            if r < 1 or r > radius:
                continue
            for dy in range(-below, 3):
                x, y, z = x0 + dx, y0 + dy, z0 + dz
                if world.dist(x, y, z) >= 0 and visible(world, pos, (x, y, z)):
                    cells.append((world.dist(x, y, z), dx / r, dz / r))
                    break
    return cells


def wall_ahead(world, pos, rot, reach):
    fx, fz = front_vec(rot)
    x, y, z = pos
    for k in range(1, reach + 1):
        nx, nz = x + int(round(fx * k)), z + int(round(fz * k))
        if world.solid(nx, y, nz) or world.solid(nx, y + 1, nz):
            return k
    return None


def best_rotation(vec):
    dx, dz = vec
    # front_vec(rot) = (-sin a, cos a) なので a = atan2(-dx, dz)
    a = math.degrees(math.atan2(-dx, dz)) % 360
    return int(round(a / 22.5)) % 16


def reasons_for(world, s):
    """1枚の看板のおかしい所（なければ空）と、人が来る側の向き（16 方位。わからなければ None）。"""
    pos, rot, kind = s["pos"], s["rot"], s["kind"]
    reasons = []
    fx, fz = front_vec(rot)
    x, y, z = pos
    front_cell = (x + int(round(fx)), y, z + int(round(fz)))
    back_cell = (x - int(round(fx)), y, z - int(round(fz)))
    if kind == "hanging" or s.get("both"):
        if world.solid(*front_cell) and world.solid(*back_cell):
            reasons.append("両側がふさがっている（壁に埋まっている）")
        return reasons, None
    if world.solid(*front_cell):
        reasons.append("字の面のすぐ前がふさがっている（看板が壁に埋まって、字が見えない）")
    if kind == "wall" and not world.holds(*back_cell):
        reasons.append("付けた所に壁がない")
    ahead = wall_ahead(world, pos, rot, 3)
    behind = wall_ahead(world, pos, (rot + 8) % 16, 3)
    if kind == "stand" and ahead is not None and ahead > 1 and behind is None:
        reasons.append("%dマス前が壁で、後ろは空いている（壁を向いている）" % ahead)
    front, back = sides(world, pos, rot)
    if front == 0 and back > 0:
        reasons.append("字の面の側に人の立てる所がない（後ろの側にだけある。建物側・壁側を向いている）")
    come = approach(world, pos)
    want = None
    if come is None and front == 0 and back == 0:
        reasons.append("歩いて行けない")
    elif come is not None:
        want = best_rotation(come)
        if kind == "stand" and fx * come[0] + fz * come[1] < FACE_COS:
            # 壁の看板は、付けた壁と反対にしか向けないので、来る側は見ない（字の面の側に立てる所があるかは見た）
            reasons.append("人が来る側（%s）に背を向けている" % NAMES[want])
    return reasons, want


def check(world):
    bad = []
    for s in sorted(world.signs, key=lambda s: s["pos"]):
        reasons, want = reasons_for(world, s)
        if reasons:
            bad.append((s, suggest(world, s["pos"], want, s["rot"]) if s["kind"] == "stand" and not s.get("both") else None, reasons))
    return bad


def suggest(world, pos, want, rot):
    """直す向き：前の3マスに壁のない向きのうち、人が来る側にいちばん近い向き（来る側がわからなければ、今の向きの反対から探す）。
    3マスのうちに壁のない向きで、来る側から 70 度を越えるものしかなければ、すぐ前がふさがっていない（2マス先まで空いている）
    向きからも探す（11月29日：前は、壁のない向きなら来る側の反対でも選んでいた）。"""
    target = want if want is not None else (rot + 8) % 16

    def off(r):
        return min((r - target) % 16, (target - r) % 16)

    order = sorted(range(16), key=lambda r: (off(r), r % 2))
    clear = [r for r in order if wall_ahead(world, pos, r, 3) is None]
    if clear and off(clear[0]) <= 3:
        return clear[0]
    roomy = [r for r in order if (wall_ahead(world, pos, r, 3) or 99) > 2]
    if roomy and off(roomy[0]) <= 3:
        return roomy[0]
    return clear[0] if clear else target


def main():
    args = sys.argv[1:]
    out_json = None
    if "--json" in args:
        i = args.index("--json")
        out_json = args[i + 1]
        del args[i:i + 2]
    city = "--city" in args
    floors = [int(a) for a in args if a != "--city"]
    if not floors and not city:
        floors = list(range(1, 10))
        city = True
    worlds = [FloorWorld(f) for f in floors]
    if city:
        worlds += [CityWorld("start"), CityWorld("grown")]
    total = 0
    report = []
    seen = set()
    for world in worlds:
        bad = check(world)
        print("%s：看板 %d 枚・おかしい看板 %d 枚" % (world.label, len(world.signs), len(bad)))
        for s, want, reasons in bad:
            key = (s.get("owner"), s["pos"]) if s.get("owner") else (world.label, s["pos"])
            dup = key in seen
            seen.add(key)
            x, y, z = s["pos"]
            label = "／".join(s["text"][:2]) or "（字なし）"
            fix = (" → 直す向き %s(%d)" % (NAMES[want], want)) if want is not None else ""
            print("  %s(%d, %d, %d) %s 向き %s(%d)%s：%s「%s」%s" % ("" if not s.get("owner") else s["where"] + " ", x, y, z,
                  s["name"].split(":")[1], NAMES[s["rot"]], s["rot"], fix, "・".join(reasons), label, "（同じ看板）" if dup else ""))
            if not dup:
                total += 1
                report.append({"where": world.label, "owner": s.get("owner"), "local": s.get("local"), "pos": s["pos"],
                               "name": s["name"], "kind": s["kind"], "rot": s["rot"], "want": want, "reasons": reasons,
                               "text": s["text"]})
    if out_json:
        with open(out_json, "w", encoding="utf-8") as fh:
            json.dump(report, fh, ensure_ascii=False, indent=1)
    return total


if __name__ == "__main__":
    sys.exit(1 if main() else 0)
