"""歩ける所の直しを作る（12月5日）。`check_reach.py` と同じ調べで、次の直しを fixes/floorN.json に書く。

1. 出られない穴（入口から行けるのに、入口へ歩いて戻れない所）：まわりのふちより1段低い所まで、穴の底と同じブロックで埋める
   （1段なら上がれる）
2. 意図しない、階の外・奈落への縁（となりの列に、下まで足場がない所）
   ・階のはし（屋外の階で、地面が階のはしまで続いている所）：見えない壁（バリア）を、立つ所から階の天井まで
   ・地面の下（上に岩があるのに、まわりが掘り抜けている所。隠し部屋・洞のくぼみ）：まわりを、上の岩と同じ岩で埋める
   ・そのほか（空の下の張り出し）：縁の外に床を1つ足し、その上に床と同じ石の塀（高さ1.5。跳んでも越えられない）
   ・落ちると戻される作りの階（5階の浮かぶ道・9階の堀・15階の浮かぶ島）は、そのまま（作りの説明：docs/phase8_altar.md・
     phase8_castle.md・phase8_nexus.md）
3. 仕掛け（扉・門・帳・現れる足場）の箱の中と、手で触る・踏む仕掛けの所には置かない

python3 make_fixes.py <階> [<階> ...]   （直しを置かない形で調べて、fixes/floorN.json を書き直す）
"""
import json
import math
import os
import sys

os.environ["AMEMARU_NO_FIXES"] = "1"
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import numpy as np  # noqa: E402

import check_reach as C  # noqa: E402

REPO = C.REPO

# 落ちると戻される作りの階（縁はそのまま。穴埋めだけ）
DESIGNED_FALLS = {5, 9, 15}
ENCLOSED_LOOKUP = 40        # 立つ所の上、この高さまでに岩の天井があれば「地面の下」（中が空の山の、掘った部屋も）
ROCK_MAX = 24               # 地面の下の縁を岩で埋めるとき、立つ所からこの高さまで

WALLS = [
    ("polished_blackstone_brick", "polished_blackstone_brick_wall"), ("blackstone", "polished_blackstone_wall"),
    ("deepslate_tile", "deepslate_tile_wall"), ("deepslate_brick", "deepslate_brick_wall"),
    ("cobbled_deepslate", "cobbled_deepslate_wall"), ("deepslate", "polished_deepslate_wall"),
    ("mossy_stone_brick", "mossy_stone_brick_wall"), ("stone_brick", "stone_brick_wall"),
    ("mossy_cobble", "mossy_cobblestone_wall"), ("cobble", "cobblestone_wall"), ("prismarine", "prismarine_wall"),
    ("red_sandstone", "red_sandstone_wall"), ("sandstone", "sandstone_wall"), ("mud_brick", "mud_brick_wall"),
    ("nether_brick", "nether_brick_wall"), ("end_stone", "end_stone_brick_wall"), ("andesite", "andesite_wall"),
    ("diorite", "diorite_wall"), ("granite", "granite_wall"), ("tuff", "andesite_wall"), ("brick", "brick_wall"),
    ("quartz", "diorite_wall"), ("calcite", "diorite_wall"), ("smooth_stone", "stone_brick_wall"),
    ("white", "diorite_wall"), ("ice", "diorite_wall"), ("snow", "diorite_wall"), ("grass", "mossy_cobblestone_wall"),
    ("dirt", "mossy_cobblestone_wall"), ("moss", "mossy_cobblestone_wall"), ("mud", "mud_brick_wall"),
    ("plank", "cobblestone_wall"), ("log", "cobblestone_wall"),
]
# 埋めたり置いたりするとき、こわさない（どかさない）もの
KEEP_PASS = ("pressure_plate", "button", "lever", "sign", "banner", "rail", "tripwire", "redstone", "torch", "light",
             "candle", "lantern", "chain")
# 床・岩にそのまま使えない形
NOT_CUBE = ("slab", "stairs", "_wall", "fence", "pane", "leaves", "carpet", "door", "trapdoor", "lantern", "chest",
            "barrel", "campfire", "sign", "banner", "button", "plate", "rail", "torch", "bars", "chain", "candle", "pot",
            "amemaru:", "snow", "ladder", "vine", "scaffolding", "head", "skull", "bed", "anvil", "bell", "cauldron",
            "barrier", "light", "structure_void", "spawner", "infested")


def plain(name):
    return name[len("minecraft:"):] if name.startswith("minecraft:") else name


def cube_or(name, fallback):
    if name is None:
        return fallback
    n = plain(name)
    if ":" in n or any(s in n for s in NOT_CUBE):
        return fallback
    return n


def wall_for(name):
    n = plain(name or "")
    for key, wall in WALLS:
        if key in n:
            return wall
    return "stone_brick_wall"


def analyse(n):
    data = json.load(open(os.path.join(REPO, "src/main/resources/data/amemaru/amemaru/floors/floor%d.json" % n)))
    v, states = C.load_floor(n)
    kinds = np.array([C.classify(st) for st in states], dtype=np.uint8)
    cls = kinds[v]
    X, Y, Z = cls.shape
    guard = np.zeros(cls.shape, dtype=bool)       # 仕掛けの箱（ここには置かない）
    for label, (x0, y0, z0, x1, y1, z1) in C.open_boxes(data):
        sub = cls[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1]
        sub[np.isin(sub, (C.SOLID, C.TALL))] = C.OPEN
        guard[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = True
    for blk, (x0, y0, z0, x1, y1, z1) in C.raised_boxes(data):
        cls[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = C.TALL if blk.endswith(("_wall", "_fence")) else C.SOLID
        guard[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = True
    for kind, key, p in C.touch_points(data):
        x, y, z = p
        guard[x, y:y + 2, z] = True          # 仕掛けそのものと、そのすぐ上（宝箱のふたが開くように）
    w, seen, back = walk(data, cls)
    return data, v, states, cls, guard, w, seen, back


def walk(data, cls):
    """入口から行ける所（seen）と、そこから入口・ボス部屋の出口へ戻れる所（back）。"""
    w = C.Walk(cls)
    ent = data["entrance"]["pos"]
    start = w.nearest_node(int(math.floor(ent[0])), int(ent[1]), int(math.floor(ent[2])))
    seen, edges = C.bfs(w, start)
    goals = [start]
    for key in ("exit", "next"):
        c = data["boss_room"].get(key, {}).get("center")
        if c:
            goals.append(w.nearest_node(int(math.floor(c[0])), int(c[1]), int(math.floor(c[2]))))
    back = C.back_reach(goals, edges, len(w.xs))
    return w, seen, back


MAX_PASSES = 5


def make(n):
    """直しを作る。直したことで新しく行ける所ができることがある（穴を埋めた所から木の上へ上がれる、など）ので、直しを置いた形で
    調べ直し、新しい直しがなくなるまでくり返す（5回まで）。"""
    data, v, states, cls, guard, w, seen, back = analyse(n)
    X, Y, Z = cls.shape
    placed = {}         # 直しで置いたブロックの名前（調べ直すときの、名前の上書き）
    put = {}
    fills = []
    report = {"floor": n, "holes": [], "skipped_holes": [], "edges": {"barrier": 0, "rock": 0, "wall": 0}, "passes": 0}
    for k in range(MAX_PASSES):
        new_put, new_fills = one_pass(n, data, v, states, cls, guard, w, seen, back, placed, report, k)
        report["passes"] += 1
        if not new_put and not new_fills:
            break
        for (x, y, z), (nm, props) in new_put.items():
            cls[x, y, z] = C.classify((nm, tuple(sorted(props.items()))))
            placed[(x, y, z)] = nm
        for x0, y0, z0, x1, y1, z1, nm, props in new_fills:
            k = C.classify((nm, ()))
            for x in range(x0, x1 + 1):
                for y in range(y0, y1 + 1):
                    for z in range(z0, z1 + 1):
                        cls[x, y, z] = k
                        placed[(x, y, z)] = nm
        put.update(new_put)
        fills.extend(new_fills)
        w, seen, back = walk(data, cls)
    left = int((seen & ~back).sum())
    write(n, put, fills, report, left)
    return report


def one_pass(n, data, v, states, cls, guard, w, seen, back, placed, report, k_pass):
    """1回目は、穴をまわりのふちより1段低い所まで埋める（1段なら上がれる）。2回目からも残る穴（頭がつかえる・ななめの岩の
    すき間など）は、ふちと同じ高さまで埋める。4回目からは、立つ所そのもの（体の2マス）もふさぐ。"""
    X, Y, Z = cls.shape
    top_off = -1 if k_pass == 0 else 0

    def name_at(x, y, z):
        if (x, y, z) in placed:
            return placed[(x, y, z)]
        st = states[v[x, y, z]]
        return None if st is None else st[0]

    def fillable(x, y, z):
        """空き（空気・草花など）で、仕掛けの箱でも残すものでもない"""
        if guard[x, y, z]:
            return False
        k = cls[x, y, z]
        if k == C.AIR:
            return True
        if k in (C.PASS, C.WATER):
            nm = name_at(x, y, z) or ""
            return not any(s in nm for s in KEEP_PASS)
        return False

    def surround(x, y, z, fallback):
        """穴のまわり（同じ高さの4方）にいちばん多い、そのまま使える形のブロック。なければ下のブロック"""
        count = {}
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + dx < X and 0 <= z + dz < Z and cls[x + dx, y, z + dz] == C.SOLID:
                nm = cube_or(name_at(x + dx, y, z + dz), None)
                if nm:
                    count[nm] = count.get(nm, 0) + 1
        if count:
            return max(sorted(count), key=lambda k: count[k])
        return cube_or(name_at(x, y - 1, z), fallback)

    put = {}
    fills = []
    # ---- 1. 出られない穴を埋める
    trapped = [(int(w.xs[i]), int(w.ys[i]), int(w.zs[i])) for i in np.nonzero(seen & ~back)[0]]
    ok_nodes = seen & back
    for cluster in C.clusters(trapped):
        cs = set(cluster)
        rim = None
        for (x, y, z) in cluster:
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                r = w.column(x + dx, z + dz)
                if r is None:
                    continue
                for k in range(r[0], r[1]):
                    ny = int(w.ys[k])
                    if ok_nodes[k] and y < ny <= y + 8 and (x + dx, ny, z + dz) not in cs:
                        rim = ny if rim is None else min(rim, ny)
        box = [min(p[0] for p in cluster), min(p[1] for p in cluster), min(p[2] for p in cluster),
               max(p[0] for p in cluster), max(p[1] for p in cluster), max(p[2] for p in cluster)]
        if rim is None:
            report["skipped_holes"].append({"cells": len(cluster), "box": box, "why": "まわりに戻れるふちがない"})
            continue
        if any(p in put for p in cluster):
            continue
        cells = []
        bad = False
        for (x, y, z) in cluster:
            end = rim + top_off
            if k_pass >= 3:
                end = max(end, y + 2)
            for k in range(y, end):
                if fillable(x, k, z):
                    cells.append((x, k, z, surround(x, k, z, "stone")))
                elif cls[x, k, z] not in (C.SOLID, C.LEAVES, C.TALL):
                    bad = True
        if bad:
            report["skipped_holes"].append({"cells": len(cluster), "box": box, "why": "仕掛けや残すものがある"})
            continue
        for (x, k, z, mat) in cells:
            put[(x, k, z)] = (mat, {})
        report["holes"].append({"cells": len(cluster), "box": box, "rim": rim, "filled": len(cells)})
    # ---- 2. 縁
    if n not in DESIGNED_FALLS:
        abyss = data.get("abyss_y")
        support = np.isin(cls, (C.SOLID, C.LEAVES, C.TALL, C.WATER, C.LAVA, C.CLIMB))
        solid_above = np.isin(cls, (C.SOLID, C.LEAVES))
        walls = {}
        barrier_cols = {}
        for i in np.nonzero(seen)[0]:
            x, y, z = int(w.xs[i]), int(w.ys[i]), int(w.zs[i])
            if x in (0, X - 1) or z in (0, Z - 1):
                low = barrier_cols.get((x, z))
                barrier_cols[(x, z)] = y if low is None else min(low, y)
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, nz = x + dx, z + dz
                if not (0 <= nx < X and 0 <= nz < Z):
                    continue
                if not (w.body[nx, y, nz] and y + 1 < Y and w.body[nx, y + 1, nz]):
                    continue
                hits = np.nonzero(support[nx, :y, nz])[0]
                floor_y = int(hits[-1]) if len(hits) else -1
                if not (floor_y < 0 or (abyss is not None and floor_y + 1 < abyss)):
                    continue
                # 地面の下（立つ所の上が近くの岩の天井で、となりの列の上にも岩がある）なら、まわりを岩で埋める
                # （ななめのとなりも、すき間が見えないように）。空の下の張り出しは、上の崖がかぶっていても塀にする
                roof = np.any(solid_above[x, y + 2:min(Y, y + ENCLOSED_LOOKUP + 1), z])
                over = np.nonzero(solid_above[nx, y + 2:, nz])[0]
                if roof and len(over):
                    for ex, ez in {(nx, nz), (nx + dz, nz + dx), (nx - dz, nz - dx)}:
                        if not (0 <= ex < X and 0 <= ez < Z):
                            continue
                        if np.any(support[ex, max(0, y - 1):y, ez]):
                            continue
                        top = np.nonzero(solid_above[ex, y:, ez])[0]
                        if not len(top):
                            continue
                        ceil = y + int(top[0])
                        mat = cube_or(name_at(ex, ceil, ez), "stone")
                        ceil = min(ceil, y + ROCK_MAX)
                        for k in range(y - 1, ceil):
                            if fillable(ex, k, ez):
                                put[(ex, k, ez)] = (mat, {})
                    report["edges"]["rock"] += 1
                    continue
                base = name_at(x, y - 1, z)
                if cls[nx, y - 1, nz] in (C.AIR, C.PASS) and fillable(nx, y - 1, nz):
                    put[(nx, y - 1, nz)] = (cube_or(base, "stone_bricks"), {})
                if fillable(nx, y, nz):
                    walls[(nx, y, nz)] = wall_for(base)
                    report["edges"]["wall"] += 1
        # 塀のつながり
        for (x, y, z), wname in walls.items():
            sides = {}
            for d, (dx, dz) in (("north", (0, -1)), ("south", (0, 1)), ("east", (1, 0)), ("west", (-1, 0))):
                q = (x + dx, y, z + dz)
                conn = q in walls or (0 <= q[0] < X and 0 <= q[2] < Z and cls[q[0], y, q[2]] in (C.SOLID, C.TALL))
                sides[d] = "low" if conn else "none"
            straight = (sides["north"] == sides["south"] == "low" and sides["east"] == sides["west"] == "none") or \
                       (sides["east"] == sides["west"] == "low" and sides["north"] == sides["south"] == "none")
            props = dict(sides)
            props["up"] = "false" if straight else "true"
            props["waterlogged"] = "false"
            put[(x, y, z)] = (wname, props)
        # 階のはし：見えない壁（立つ所から天井まで）
        for (x, z), low in sorted(barrier_cols.items()):
            k = low
            while k < Y:
                if not fillable(x, k, z):
                    k += 1
                    continue
                k1 = k
                while k1 + 1 < Y and fillable(x, k1 + 1, z):
                    k1 += 1
                fills.append([x, k, z, x, k1, z, "barrier", {}])
                k = k1 + 1
            report["edges"]["barrier"] += 1
    return put, fills


def write(n, put, fills, report, left):
    out = {"floor": n,
           "note": "make_fixes.py（12月5日）で作った。穴埋め %d か所・縁（見えない壁 %d 列・岩 %d・塀 %d）"
                   % (len(report["holes"]), report["edges"]["barrier"], report["edges"]["rock"], report["edges"]["wall"]),
           "fill": fills,
           "put": [[x, y, z, nm, props] for (x, y, z), (nm, props) in sorted(put.items())]}
    os.makedirs(os.path.join(HERE, "fixes"), exist_ok=True)
    path = os.path.join(HERE, "fixes", "floor%d.json" % n)
    if out["put"] or out["fill"]:
        with open(path, "w", encoding="utf-8") as fp:
            json.dump(out, fp, ensure_ascii=False, separators=(",", ":"))
            fp.write("\n")
    elif os.path.exists(path):
        os.remove(path)
    print("%d階：%s・置くブロック %d・まとめて置く列 %d・調べ直し %d 回・残った出られない所 %d マス"
          % (n, out["note"].split("。")[1], len(out["put"]), len(fills), report["passes"], left))
    for h in report["skipped_holes"]:
        print("   埋めなかった穴", h)


if __name__ == "__main__":
    for a in sys.argv[1:]:
        make(int(a))
