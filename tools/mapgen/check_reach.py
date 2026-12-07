"""各階の「歩いて行ける所」を調べる（12月5日）。

塔の各階を組み立てスクリプト（build_floorN.py）で作り、入口から歩いて行ける所（立てるマス）をたどって、次の4つを洗い出す。

1. 手が届かない仕掛け：右クリックや踏む仕掛け（floorN.json の位置）に、歩いて行ける所から手が届かない（目から 4.5 ブロック・
   あいだに壁がない）。12階の冷却の弁（高さ2の台の上）のようなもの
2. 出られない所：入口から行けるのに、そこから入口へ歩いて戻れない所（11階のボス部屋の、高さ2の壁で囲まれた所のようなもの）
3. 奈落の縁：歩いて行ける所のとなりが、下に何もない（奈落・階の外へ落ちる）所
4. 奈落の高さより下の床：奈落のある階で、歩いて行ける床が abyss_y より下にある（歩くだけで「奈落に落ちた」ことになる）

歩き方の決まり（Minecraft のプレイヤーと同じくらい）：
- 立てるマス：足もとが固いブロックで、体の2マスがあいている（扉・仕掛けの門は開いているものとする）
- となりへは、1段までなら上がれる（ジャンプ）。下りは 20 段まで（それより深い所へは落ちない）
- はしご・つるは上下に動ける。水の中は泳いで上下に動ける

python3 check_reach.py <階> [<階> ...]   → out/reach/floorN.json（見つかったもの）と floorN_reach.png（地図）
"""
import collections
import importlib
import json
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, HERE)
OUT = os.path.join(HERE, "out", "reach")

AIR, PASS, WATER, LAVA, HAZARD, SOLID, TALL, LEAVES, CLIMB, OPEN = range(10)
FREE = (AIR, PASS, CLIMB, OPEN)
PASS_NAMES = {
    "grass", "tall_grass", "fern", "large_fern", "dead_bush", "dandelion", "poppy", "blue_orchid", "allium", "azure_bluet",
    "oxeye_daisy", "cornflower", "lily_of_the_valley", "sunflower", "lilac", "rose_bush", "peony", "snow", "redstone_wire",
    "lever", "tripwire", "tripwire_hook", "glow_lichen", "sculk_vein", "moss_carpet", "sugar_cane", "brown_mushroom",
    "red_mushroom", "crimson_roots", "warped_roots", "nether_sprouts", "hanging_roots", "spore_blossom", "pink_petals", "torch",
    "wall_torch", "soul_torch", "soul_wall_torch", "redstone_torch", "redstone_wall_torch", "rail", "powered_rail",
    "detector_rail", "activator_rail", "string", "light", "small_dripleaf",
}
PASS_SUFFIX = ("_sign", "_banner", "_carpet", "_button", "_pressure_plate", "_sapling", "_tulip", "_coral_fan", "_torch")
CLIMB_NAMES = {"ladder", "vine", "scaffolding", "twisting_vines", "twisting_vines_plant", "weeping_vines", "weeping_vines_plant",
               "cave_vines", "cave_vines_plant"}
WATER_NAMES = {"water", "bubble_column", "kelp", "kelp_plant", "seagrass", "tall_seagrass"}
HAZARD_NAMES = {"fire", "soul_fire", "magma_block", "cobweb", "powder_snow", "sweet_berry_bush", "wither_rose", "cactus"}
OPEN_SUFFIX = ("_door", "_fence_gate", "_trapdoor")

MAX_DROP = 20        # これより深くは落ちない（落ちれば下りられるが、ふつうは歩かない）
REACH = 4.5          # 手が届く距離（目から、ブロックのいちばん近い所まで）
EYE = 1.62


def classify(st):
    if st is None:
        return AIR
    name = st[0]
    if ":" in name:
        if name.startswith("minecraft:"):
            name = name[len("minecraft:"):]
        else:
            return SOLID
    props = dict(st[1]) if len(st) > 1 and st[1] else {}
    if name in ("air", "cave_air", "void_air", "structure_void"):
        return AIR
    if name in WATER_NAMES:
        return WATER
    if name == "lava":
        return LAVA
    if name in HAZARD_NAMES:
        return HAZARD
    if name in CLIMB_NAMES:
        return CLIMB
    if name.endswith(OPEN_SUFFIX):
        return OPEN
    if name in PASS_NAMES or name.endswith(PASS_SUFFIX):
        return WATER if props.get("waterlogged") == "true" else PASS
    if name.endswith("_leaves"):
        return LEAVES
    if name.endswith(("_fence", "_pane")) or name == "iron_bars" or (
            name.endswith("_wall") and not name.endswith(("_wall_sign", "_wall_banner", "_wall_torch"))):
        return TALL
    return SOLID


def load_floor(n):
    m = importlib.import_module("build_floor%d" % n)
    r = m.build()
    f = r[0] if isinstance(r, tuple) else r
    if hasattr(f, "v"):
        return f.v, list(f.states)
    states = [None]
    index = {}
    v = np.zeros((f.w, f.h, f.d), dtype=np.uint16)
    for (x, y, z), st in f.blocks.items():
        i = index.get(st)
        if i is None:
            i = len(states)
            states.append(st)
            index[st] = i
        v[x, y, z] = i
    return v, states


# ---------------------------------------------------------------- floorN.json から：開く所・仕掛け

DOOR_KEYS = ("seal", "gate", "door", "doors", "opens", "closes", "veil", "reveal")


def _box(o):
    if isinstance(o, list) and len(o) == 6 and all(isinstance(x, (int, float)) for x in o):
        return [int(o[0]), int(o[1]), int(o[2]), int(o[3]), int(o[4]), int(o[5])]
    if (isinstance(o, list) and len(o) == 2 and all(isinstance(p, list) and len(p) == 3 for p in o)):
        a, b = o
        return [int(min(a[0], b[0])), int(min(a[1], b[1])), int(min(a[2], b[2])),
                int(max(a[0], b[0])), int(max(a[1], b[1])), int(max(a[2], b[2]))]
    return None


def open_boxes(data):
    """扉・門・封印の箱（仕掛けを解けば開くので、歩くときは通れるものとする）。"""
    out = []

    def walk(o, path):
        if isinstance(o, dict):
            for k, v in o.items():
                named = [q for q in path if not q.isdigit()]
                if k in DOOR_KEYS or (k == "box" and named and named[-1] in DOOR_KEYS):
                    b = _box(v)
                    if b:
                        out.append(("/".join(path + [k]), b))
                        continue
                walk(v, path + [k])
        elif isinstance(o, list):
            for i, x in enumerate(o):
                walk(x, path + [str(i)])
    walk(data, [])
    return out


# 手で触る仕掛け（右クリック）と、乗る仕掛け（踏む）
TOUCH_PATHS = {
    "archive/records/fragments", "archive/terminal", "bells/bells/pos", "bells/stele", "boss_marks/anvil", "boss_marks/arena_bells",
    "boss_marks/binding_daises", "boss_marks/braziers", "boss_marks/console", "boss_marks/consoles", "boss_marks/keys",
    "boss_marks/lamps", "boss_marks/levers", "boss_marks/prisms", "boss_marks/seat", "boss_marks/tanks", "boss_marks/valves",
    "bulkhead/consoles/pos", "chests/pos", "floodgates/valves", "forge/furnaces/anvil", "forge/furnaces/bellows",
    "hearths/pos", "memory_statues/pos", "light_mazes/mirrors/pos", "lineage/clues/pos",
    "lineage/plates/pos", "lineage/portraits/pos", "lineage/queen/pos", "lineage/queen/latch", "lineage/passage/doors/latch",
    "lost_woods/bell", "lost_woods/exits/post", "memory_lamps/lamps/pos", "memory_lamps/braziers/pos", "murals/panels/pos",
    "nexus/gates/pedestals", "nexus/observatory/recess", "pillars/pos", "relics/pos", "route/defenses/altar",
    "route/fragments/pieces/pos", "route/fragments/frame", "route/rest_spots/pos", "route/tablets/pos", "songs/chime",
    "switches/stones", "tablet/pos", "tracks/lines/junctions/lever", "travel_stone", "waypoints/pos",
    # 12月6日（17階）：記憶の花・門の水盤
    "garden/flowers/pos", "garden/gates/basin",
    # 12月7日（18階）：誓いの碑の欠片をはめる所・欠片の祠
    "sanctum/phrases/slot", "sanctum/phrases/shrine",
    # 12月7日（19階）：糸の泉・結節・鳴らない鐘
    "core/circuits/well", "core/circuits/node", "boss_marks/bells", "boss_marks/knots",
}
# 12月7日（18階）：床の天秤の紋と、天秤の扉の床の皿（乗る。天井の紋と皿は、天井を歩いて触れるので見ない）
STEP_PATHS = {"songs/plates", "boss_marks/sound_plates", "sanctum/gravity/floor_glyphs", "sanctum/balances/floor",
              # 12月7日（19階）：門の間の四色の印・力と守りの台（上に立つ）。結び杭は柱なので、手が届けばよい（そばに立つ）
              "boss_marks/sigils", "boss_marks/pedestals"}


def raised_boxes(data):
    """仕掛けを解くと浮かぶ・現れる足場（8階の沈んだ石橋など）。歩くときは、あるものとする。"""
    out = []

    def walk(o, path):
        if isinstance(o, dict):
            for k, v in o.items():
                if k == "raises" and isinstance(v, list):
                    for r in v:
                        b = _box(r.get("box")) if isinstance(r, dict) else None
                        if b:
                            out.append((r.get("block", ""), b))
                    continue
                walk(v, path + [k])
        elif isinstance(o, list):
            for x in o:
                walk(x, path)
    walk(data, [])
    return out


def touch_points(data):
    out = []

    def walk(o, path):
        key = "/".join(p for p in path if not p.isdigit())
        if isinstance(o, list) and len(o) == 3 and all(isinstance(x, (int, float)) for x in o):
            if key in TOUCH_PATHS:
                out.append(("touch", key, [int(math.floor(o[0])), int(math.floor(o[1])), int(math.floor(o[2]))]))
            elif key in STEP_PATHS:
                out.append(("step", key, [int(math.floor(o[0])), int(math.floor(o[1])), int(math.floor(o[2]))]))
            return
        if isinstance(o, dict):
            for k, v in o.items():
                walk(v, path + [k])
        elif isinstance(o, list):
            for i, x in enumerate(o):
                walk(x, path + [str(i)])
    for k, v in data.items():
        if k in ("spawns", "story_zones", "guardians", "entrance", "origin", "size", "boss_room", "return_circle"):
            continue
        walk(v, [k])
    return out


# ---------------------------------------------------------------- 立てるマスと、つながり

class Walk:
    def __init__(self, cls):
        self.cls = cls
        X, Y, Z = cls.shape
        self.shape = cls.shape
        free = np.isin(cls, FREE)
        wet = cls == WATER
        body = free | wet
        support = np.isin(cls, (SOLID, LEAVES, TALL))
        node = np.zeros(cls.shape, dtype=bool)
        # 立つ：足もとが固く、体の2マスがあく（水の中も立てる）
        node[:, 1:Y - 1, :] = support[:, 0:Y - 2, :] & body[:, 1:Y - 1, :] & body[:, 2:Y, :]
        # はしご・つる・水の中（足もとがなくても、つかまる・泳ぐ）
        node[:, 0:Y - 1, :] |= (np.isin(cls[:, 0:Y - 1, :], (CLIMB, WATER))) & body[:, 1:Y, :]
        # 溶岩・火の中には立たない
        node &= ~np.isin(cls, (LAVA, HAZARD))
        self.node = node
        self.climb = np.isin(cls, (CLIMB, WATER))
        self.free = free
        self.body = body
        xs, ys, zs = np.nonzero(node)
        order = np.lexsort((ys, zs, xs))
        self.xs, self.ys, self.zs = xs[order], ys[order], zs[order]
        col = self.xs.astype(np.int64) * Z + self.zs
        self.col_start = np.full(X * Z, -1, dtype=np.int64)
        self.col_end = np.full(X * Z, -1, dtype=np.int64)
        if len(col):
            change = np.nonzero(np.diff(col))[0] + 1
            starts = np.concatenate(([0], change))
            ends = np.concatenate((change, [len(col)]))
            self.col_start[col[starts]] = starts
            self.col_end[col[starts]] = ends
        self.Z = Z

    def column(self, x, z):
        X, Y, Z = self.shape
        if not (0 <= x < X and 0 <= z < Z):
            return None
        c = x * Z + z
        s = self.col_start[c]
        if s < 0:
            return None
        return s, self.col_end[c]

    def nearest_node(self, x, y, z, radius=3):
        best = None
        for dx in range(-radius, radius + 1):
            for dz in range(-radius, radius + 1):
                r = self.column(x + dx, z + dz)
                if r is None:
                    continue
                for i in range(r[0], r[1]):
                    d = abs(dx) + abs(dz) + abs(int(self.ys[i]) - y) * 2
                    if best is None or d < best[0]:
                        best = (d, i)
        return None if best is None else best[1]

    def moves(self, i):
        """マス i から、となりへ動ける先。"""
        x, y, z = int(self.xs[i]), int(self.ys[i]), int(self.zs[i])
        X, Y, Z = self.shape
        out = []
        head_up = y + 2 < Y and self.body[x, y + 2, z]
        # 水面で泳いでいる人は、水面より1段高い岸（足もとから2段）まで上がれる
        surface = self.cls[x, y, z] == WATER and y + 1 < Y and self.cls[x, y + 1, z] != WATER
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            r = self.column(nx, nz)
            if r is None:
                continue
            # 体（2マス）が、となりの列の y と y+1 に入れるか
            can_side = self.body[nx, y, nz] and y + 1 < Y and self.body[nx, y + 1, nz]
            best = -1
            for k in range(r[1] - 1, r[0] - 1, -1):
                ty = int(self.ys[k])
                if ty == y + 2 and surface:
                    if head_up and y + 3 < Y and self.body[x, y + 3, z] and self.body[nx, y + 2, nz] and self.body[nx, y + 3, nz]:
                        best = k
                        break
                    continue
                if ty == y + 1:
                    # 塀・柵・板ガラスの上（高さ1.5）へは、跳んでも上がれない（12月5日）
                    if self.cls[nx, y, nz] == TALL:
                        continue
                    if head_up and self.body[nx, y + 1, nz] and y + 2 < Y and self.body[nx, y + 2, nz]:
                        best = k
                        break
                    continue
                if ty > y + 1:
                    continue
                if not can_side:
                    break
                if ty < y - MAX_DROP:
                    break
                # y から ty まで、となりの列があいている（落ちる途中に何もない）
                if ty == y or np.all(self.body[nx, ty:y + 1, nz]):
                    best = k
                break
            if best >= 0:
                out.append(best)
        # はしご・水：上下
        if self.climb[x, y, z] or (y + 1 < Y and self.climb[x, y + 1, z]):
            r = self.column(x, z)
            for k in range(r[0], r[1]):
                ty = int(self.ys[k])
                if ty == y + 1 or ty == y - 1:
                    out.append(k)
        return out


def bfs(w, start, reverse_of=None):
    n = len(w.xs)
    seen = np.zeros(n, dtype=bool)
    if start is None:
        return seen, {}
    seen[start] = True
    dq = collections.deque([start])
    edges = collections.defaultdict(list)
    while dq:
        i = dq.popleft()
        for j in w.moves(i):
            edges[j].append(i)
            if not seen[j]:
                seen[j] = True
                dq.append(j)
    return seen, edges


def back_reach(starts, edges, n):
    """どのマスから、starts のどれかへ歩いて戻れるか（逆向きにたどる）。"""
    ok = np.zeros(n, dtype=bool)
    dq = collections.deque()
    for s in starts:
        if s is not None and not ok[s]:
            ok[s] = True
            dq.append(s)
    while dq:
        j = dq.popleft()
        for i in edges.get(j, ()):
            if not ok[i]:
                ok[i] = True
                dq.append(i)
    return ok


# ---------------------------------------------------------------- 手が届くか

def can_touch(w, cls, seen, target):
    """歩いて行ける所から、目（足もと + 1.62）と仕掛けのまん中を結ぶ線が、ほかのブロックに当たらず、4.5 ブロック以内か。
    仕掛けの見た目は1マスより小さいことが多いので、まん中で確かめる（12月5日：12階の弁は、台のかどの上をかすめる線では
    届くことになっていたが、ゲームでは触れなかった）。"""
    tx, ty, tz = target
    cx, cy, cz = tx + 0.5, ty + 0.5, tz + 0.5
    best = None
    for dx in range(-6, 7):
        for dz in range(-6, 7):
            r = w.column(tx + dx, tz + dz)
            if r is None:
                continue
            for k in range(r[0], r[1]):
                if not seen[k]:
                    continue
                ny = int(w.ys[k])
                if ny < ty - 6 or ny > ty + 3:
                    continue
                eye = (tx + dx + 0.5, ny + EYE, tz + dz + 0.5)
                d = math.dist(eye, (cx, cy, cz))
                if d <= REACH and clear_line(cls, eye, target):
                    return True, (d, k)
                if best is None or d < best[0]:
                    best = (d, k)
    return False, best


def clear_line(cls, eye, target):
    tx, ty, tz = target
    X, Y, Z = cls.shape
    p = (tx + 0.5, ty + 0.5, tz + 0.5)
    d = math.dist(eye, p)
    steps = max(2, int(d * 8))
    for i in range(1, steps):
        t = i / steps
        x = int(math.floor(eye[0] + (p[0] - eye[0]) * t))
        y = int(math.floor(eye[1] + (p[1] - eye[1]) * t))
        z = int(math.floor(eye[2] + (p[2] - eye[2]) * t))
        if (x, y, z) == (tx, ty, tz):
            return True
        if 0 <= x < X and 0 <= y < Y and 0 <= z < Z and cls[x, y, z] in (SOLID, TALL, LEAVES):
            return False
    return True


# ---------------------------------------------------------------- まとめ

def clusters(points, gap=2):
    """近い点どうしをまとめる（x, z の格子で）。"""
    if not points:
        return []
    pts = sorted(set(points))
    index = {p: i for i, p in enumerate(pts)}
    parent = list(range(len(pts)))

    def find(a):
        while parent[a] != a:
            parent[a] = parent[parent[a]]
            a = parent[a]
        return a
    for p in pts:
        x, y, z = p
        for dx in range(-gap, gap + 1):
            for dz in range(-gap, gap + 1):
                for dy in (-1, 0, 1):
                    q = (x + dx, y + dy, z + dz)
                    if q in index:
                        a, b = find(index[p]), find(index[q])
                        if a != b:
                            parent[a] = b
    groups = collections.defaultdict(list)
    for p in pts:
        groups[find(index[p])].append(p)
    return sorted(groups.values(), key=len, reverse=True)


def run(n):
    data = json.load(open(os.path.join(REPO, "src/main/resources/data/amemaru/amemaru/floors/floor%d.json" % n)))
    v, states = load_floor(n)
    kinds = np.array([classify(st) for st in states], dtype=np.uint8)
    cls = kinds[v]
    del v
    for label, (x0, y0, z0, x1, y1, z1) in open_boxes(data):
        sub = cls[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1]
        sub[np.isin(sub, (SOLID, TALL))] = OPEN
    for block, (x0, y0, z0, x1, y1, z1) in raised_boxes(data):
        cls[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = TALL if block.endswith(("_wall", "_fence")) else SOLID
    # 12月7日（18階）：逆さの回廊の床の切れ目は、天井を歩いて渡る（重さの向きを変える仕掛け）。歩くときは、床があるものとする
    for zone in ((data.get("sanctum") or {}).get("gravity") or {}).get("zones", []):
        x0, _, z0, x1, _, z1 = zone["box"]
        fy = zone["floor_y"]
        sub = cls[x0:x1 + 1, fy, z0:z1 + 1]
        sub[sub == AIR] = SOLID
    w = Walk(cls)
    ent = data["entrance"]["pos"]
    start = w.nearest_node(int(math.floor(ent[0])), int(ent[1]), int(math.floor(ent[2])))
    seen, edges = bfs(w, start)
    total = len(w.xs)
    # 入口へ戻れる所（ボス部屋は、部屋の出口の魔法陣へ戻れればよい）
    goals = [start]
    for key in ("exit", "next"):
        # 12月7日（20階）：ボス部屋のない階（最終決戦の戦場）
        c = (data.get("boss_room") or {}).get(key, {}).get("center")
        if c:
            goals.append(w.nearest_node(int(math.floor(c[0])), int(c[1]), int(math.floor(c[2]))))
    back = back_reach(goals, edges, total)
    report = {"floor": n, "nodes": int(total), "reachable": int(seen.sum())}
    # 1. 手が届かない仕掛け
    bad_touch = []
    for kind, key, p in touch_points(data):
        if kind == "step":
            ok = False
            for dy in (0, 1):
                r = w.column(p[0], p[2])
                if r is None:
                    continue
                for k in range(r[0], r[1]):
                    if seen[k] and int(w.ys[k]) == p[1] + dy:
                        ok = True
            if not ok:
                bad_touch.append({"what": key, "pos": p, "kind": "step"})
            continue
        ok, info = can_touch(w, cls, seen, p)
        if not ok and key in ("route/tablets/pos", "tablet/pos"):
            # 石板は、まわり2ブロックのどのブロックを右クリックしても読める（TowerService）
            for ddx in range(-2, 3):
                for ddy in range(-2, 3):
                    for ddz in range(-2, 3):
                        q = [p[0] + ddx, p[1] + ddy, p[2] + ddz]
                        if ddx * ddx + ddy * ddy + ddz * ddz > 4 or not (0 <= q[0] < cls.shape[0] and 0 <= q[1] < cls.shape[1]
                                                                          and 0 <= q[2] < cls.shape[2]):
                            continue
                        if cls[q[0], q[1], q[2]] in (SOLID, TALL, PASS, OPEN, CLIMB) and can_touch(w, cls, seen, q)[0]:
                            ok = True
                            break
                    if ok:
                        break
                if ok:
                    break
        if not ok:
            near = None
            if info:
                k = info[1]
                near = {"dist": round(info[0], 2), "at": [int(w.xs[k]), int(w.ys[k]), int(w.zs[k])]}
            bad_touch.append({"what": key, "pos": p, "kind": "touch", "nearest": near})
    report["unreachable_touch"] = bad_touch
    # 2. 出られない所
    trapped = [(int(w.xs[i]), int(w.ys[i]), int(w.zs[i])) for i in np.nonzero(seen & ~back)[0]]
    report["traps"] = [{"size": len(c), "center": [int(np.mean([p[0] for p in c])), int(np.mean([p[1] for p in c])),
                                                   int(np.mean([p[2] for p in c]))],
                        "box": [min(p[0] for p in c), min(p[1] for p in c), min(p[2] for p in c),
                                max(p[0] for p in c), max(p[1] for p in c), max(p[2] for p in c)]}
                       for c in clusters(trapped)]
    # 3. 奈落の縁（となりの列に、MAX_DROP より深くまで足場がない／下に何もない）
    X, Y, Z = cls.shape
    abyss = data.get("abyss_y")
    edge_pts = []
    deep_pts = []
    support = np.isin(cls, (SOLID, LEAVES, TALL, WATER, LAVA, CLIMB))
    for i in np.nonzero(seen)[0]:
        x, y, z = int(w.xs[i]), int(w.ys[i]), int(w.zs[i])
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < X and 0 <= nz < Z):
                edge_pts.append((x, y, z))
                continue
            if not (w.body[nx, y, nz] and y + 1 < Y and w.body[nx, y + 1, nz]):
                continue
            col = support[nx, :y, nz]
            hits = np.nonzero(col)[0]
            floor_y = int(hits[-1]) if len(hits) else -1
            if floor_y < 0 or (abyss is not None and floor_y + 1 < abyss):
                edge_pts.append((x, y, z))
                break
            if y - floor_y - 1 > MAX_DROP:
                deep_pts.append((x, y, z))
                break
    report["void_edges"] = [{"cells": len(c), "center": [int(np.mean([p[0] for p in c])), int(np.mean([p[1] for p in c])),
                                                        int(np.mean([p[2] for p in c]))],
                             "box": [min(p[0] for p in c), min(p[1] for p in c), min(p[2] for p in c),
                                     max(p[0] for p in c), max(p[1] for p in c), max(p[2] for p in c)]}
                            for c in clusters(edge_pts, gap=3)]
    report["deep_drops"] = [{"cells": len(c), "center": [int(np.mean([p[0] for p in c])), int(np.mean([p[1] for p in c])),
                                                        int(np.mean([p[2] for p in c]))]} for c in clusters(deep_pts, gap=3)]
    # 4. 奈落の高さより下の、歩いて行ける床
    low = []
    if abyss is not None:
        low = [(int(w.xs[i]), int(w.ys[i]), int(w.zs[i])) for i in np.nonzero(seen & (w.ys < abyss))[0]]
    report["below_abyss"] = [{"cells": len(c), "center": [int(np.mean([p[0] for p in c])), int(np.mean([p[1] for p in c])),
                                                         int(np.mean([p[2] for p in c]))]} for c in clusters(low)]
    os.makedirs(OUT, exist_ok=True)
    json.dump(report, open(os.path.join(OUT, "floor%d.json" % n), "w"), ensure_ascii=False, indent=1)
    np.savez_compressed(os.path.join(OUT, "floor%d_cells.npz" % n), seen=np.stack([w.xs[seen], w.ys[seen], w.zs[seen]]),
                        trapped=np.array(trapped, dtype=np.int32).reshape(-1, 3), edges=np.array(edge_pts, dtype=np.int32).reshape(-1, 3),
                        deep=np.array(deep_pts, dtype=np.int32).reshape(-1, 3))
    print("%d階: 立てるマス %d・入口から行ける %d・届かない仕掛け %d・出られない所 %d か所（%d マス）・奈落の縁 %d か所（%d マス）・奈落より下 %d マス"
          % (n, total, int(seen.sum()), len(bad_touch), len(report["traps"]), len(trapped), len(report["void_edges"]),
             len(edge_pts), len(low)))
    return report


if __name__ == "__main__":
    for a in sys.argv[1:]:
        run(int(a))
