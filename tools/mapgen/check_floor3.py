"""塔の3階（build_floor3.py が組み立てる設計データ）を確かめる（Phase 8 その2【補完】）。

使い方: python3 tools/mapgen/check_floor3.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも・水は泳げる。
階段・板・柵のような形のブロックは、通れない固いものとして数える）
  1. 水が流れ出さない：水門の水の区画が「満ちている・引いた」どの組み合わせでも、水のとなり（東西南北と下）に空気がない
     （置いたとき・水を戻したときに、水が流れ出して、ほかの所を水びたしにしないように）
  2. 水門を1つも開けていないとき：入口から、水門①の2つのハンドル・西の貯水槽・東の水車の間・ネズミの巣穴まで歩いて行ける。
     白い流れ（水門②の扉の奥）と、ボスの部屋（封印の奥）へは入れない
  3. 水門をすべて開けたとき：入口から、すべての宝箱・中継の灯・水門のハンドル・守り手・古代記録の掲示・封印の前まで行ける。
     封印を通れば、ボスの部屋の中から戻りの円まで行ける
  4. ハンドルの前（向いている方の1マス）に立てる
  5. 11月30日（道中）：管理局の点検路は、水門を開けたときだけ通れ、南のはしから北のはしまで歩いて行ける（歩く長さを出す。
     45秒のうちに歩いて抜けられる長さか）。点検路の水門を開けると、管理局の金庫が沈み、扉が閉じて入れない。
     水門を開けていないとき、点検路の両はしのハンドル・金庫の宝箱・水車番の隠し部屋（覚え書きと選ぶ宝箱）・
     水路番のたき火・大水門の石板・鍵をくわえた水門ネズミの出る所と巣穴へ行ける
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor3 as B  # noqa: E402

# light：見えない灯（11月24日に足した。当たり判定がない）
PASSABLE = {"water", "spruce_sign", "dark_oak_wall_sign", "light", "vine"}
DIRS = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}


def tables(f):
    n = len(f.states)
    solid = np.zeros(n, dtype=bool)
    wet = np.zeros(n, dtype=bool)
    for i, st in enumerate(f.states):
        if st is None:
            continue
        name = st[0]
        props = dict(st[1])
        wet[i] = name == "water" or props.get("waterlogged") == "true"
        solid[i] = name not in PASSABLE
    return solid, wet


def state_volume(f, open_gates, seal_open, used=()):
    """水門 open_gates を開けたときの立体（v のコピー）。used：その日に一度開いて、閉じた水門（ほかの区画を沈めたまま。11月30日）"""
    v = f.v.copy()
    water = f.idx(B.WATER)
    drained = set()
    flooded = set()
    for g in B_GATES(f):
        if g["id"] in open_gates:
            drained.update(g["drains"])
            for door in g.get("doors", []):
                x0, y0, z0, x1, y1, z1 = door["box"]
                v[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = 0
        if g["id"] in open_gates or g["id"] in used:
            flooded.update(g.get("floods", []))
            for door in g.get("closes", []):
                x0, y0, z0, x1, y1, z1 = door["box"]
                v[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = f.idx(B.block(door["block"].split(":", 1)[1]))
    dry = dry_table(f)
    for sec in f.water_sections:
        if sec["id"] in drained:
            x0, low, z0, x1, high, z1 = sec["box"]
            sub = v[x0:x1 + 1, low + 1:high + 1, z0:z1 + 1]
            sub[sub == water] = 0
            # 水を含んだブロック（階段・見えない灯など）は、ゲームと同じく水が抜ける
            v[x0:x1 + 1, low + 1:high + 1, z0:z1 + 1] = dry[sub]
    # 11月30日：沈めた区画（はじめは乾いている。ゲームと同じく、空気を水にし、水を含める物は水を含ませる）
    for (sid, x0, z0, x1, z1, low, high) in f.dry_sections:
        if sid in flooded:
            sub = v[x0:x1 + 1, low + 1:high + 1, z0:z1 + 1]
            sub[sub == 0] = water
            v[x0:x1 + 1, low + 1:high + 1, z0:z1 + 1] = wet_table(f)[sub]
    if seal_open:
        for (x, y, z) in f.seal_cells:
            v[x, y, z] = 0
    return v


def wet_table(f):
    """ブロックの番号 → 水を含んだ番号（waterlogged=false のものだけ変わる）"""
    n = len(f.states)
    table = np.arange(n, dtype=f.v.dtype)
    for i, st in enumerate(list(f.states)):
        if st is not None and dict(st[1]).get("waterlogged") == "false":
            props = dict(st[1])
            props["waterlogged"] = "true"
            table[i] = f.idx(B.block(st[0], **props))
    if len(f.states) > n:
        table = np.concatenate([table, np.arange(n, len(f.states), dtype=f.v.dtype)])
    return table


def dry_table(f):
    """ブロックの番号 → 水を含んでいない番号（水を含んだものだけ変わる）"""
    n = len(f.states)
    table = np.arange(n, dtype=f.v.dtype)
    for i, st in enumerate(list(f.states)):
        if st is not None and dict(st[1]).get("waterlogged") == "true":
            props = dict(st[1])
            props["waterlogged"] = "false"
            table[i] = f.idx(B.block(st[0], **props))
    if len(f.states) > n:
        table = np.concatenate([table, np.arange(n, len(f.states), dtype=f.v.dtype)])
    return table


def B_GATES(f):
    return B.floor_json(f)["floodgates"]


def water_leaks(f, v):
    """水のとなり（東西南北と下）が空気の所。水を含んだブロック（ゲームでは水が流れ出す）も水と同じに見る"""
    _, wet_t = tables(f)
    w = wet_t[v]
    air = v == 0
    leaks = []
    for (dx, dy, dz) in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, -1, 0)):
        nb = np.zeros_like(air)
        xs = slice(max(0, -dx), B.SIZE - max(0, dx))
        xd = slice(max(0, dx), B.SIZE - max(0, -dx))
        ys = slice(max(0, -dy), B.HEIGHT - max(0, dy))
        yd = slice(max(0, dy), B.HEIGHT - max(0, -dy))
        zs = slice(max(0, -dz), B.SIZE - max(0, dz))
        zd = slice(max(0, dz), B.SIZE - max(0, -dz))
        nb[xs, ys, zs] = air[xd, yd, zd]
        bad = w & nb
        if bad.any():
            pts = np.argwhere(bad)
            leaks.extend([tuple(int(c) for c in p) + ((dx, dy, dz),) for p in pts[:5]])
            if len(pts) > 5:
                leaks.append(("…", len(pts)))
    return leaks


class Walker:
    def __init__(self, f, v):
        solid_t, wet_t = tables(f)
        self.solid = solid_t[v]
        self.water = wet_t[v] & ~self.solid | (v == f.idx(B.WATER))
        self.passable = ~self.solid
        p = self.passable
        below_solid = np.zeros_like(p)
        below_solid[:, 1:, :] = self.solid[:, :-1, :]
        head = np.zeros_like(p)
        head[:, :-1, :] = p[:, 1:, :]
        self.stand = p & head & (below_solid | self.water)

    def reach(self, start):
        sx, sy, sz = start
        if not self.stand[sx, sy, sz]:
            for dy in range(-2, 3):
                if 0 <= sy + dy < B.HEIGHT and self.stand[sx, sy + dy, sz]:
                    sy += dy
                    break
        seen = np.zeros_like(self.stand)
        seen[sx, sy, sz] = True
        q = deque([(sx, sy, sz)])
        st, pa, wa = self.stand, self.passable, self.water
        H = B.HEIGHT
        while q:
            x, y, z = q.popleft()
            nexts = []
            for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, nz = x + dx, z + dz
                if not (0 <= nx < B.SIZE and 0 <= nz < B.SIZE):
                    continue
                if st[nx, y, nz]:
                    nexts.append((nx, y, nz))
                elif y + 2 < H and st[nx, y + 1, nz] and pa[x, y + 2, z]:
                    nexts.append((nx, y + 1, nz))
                elif pa[nx, y, nz] and y + 1 < H and pa[nx, y + 1, nz]:
                    yy = y - 1
                    while yy > 0 and pa[nx, yy, nz] and not st[nx, yy, nz]:
                        yy -= 1
                    if yy > 0 and st[nx, yy, nz]:
                        nexts.append((nx, yy, nz))
            if wa[x, y, z]:
                for yy in (y + 1, y - 1):
                    if 0 < yy < H - 1 and st[x, yy, z]:
                        nexts.append((x, yy, z))
            for c in nexts:
                if not seen[c]:
                    seen[c] = True
                    q.append(c)
        return seen


def walk_steps(walker, start, box):
    """start から箱 box（x0, y0, z0, x1, y1, z1）までの歩数（幅優先。たどり着けなければ None）"""
    sx, sy, sz = start
    if not walker.stand[sx, sy, sz]:
        for dy in range(-2, 3):
            if walker.stand[sx, sy + dy, sz]:
                sy += dy
                break
    x0, y0, z0, x1, y1, z1 = box
    dist = {(sx, sy, sz): 0}
    q = deque([(sx, sy, sz)])
    st, pa = walker.stand, walker.passable
    while q:
        x, y, z = q.popleft()
        d = dist[(x, y, z)]
        if x0 <= x <= x1 and z0 <= z <= z1 and y0 - 1 <= y <= y1:
            return d
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for ny in (y, y + 1, y - 1):
                nx, nz = x + dx, z + dz
                if st[nx, ny, nz] and (ny <= y or pa[x, y + 2, z]) and (nx, ny, nz) not in dist:
                    dist[(nx, ny, nz)] = d + 1
                    q.append((nx, ny, nz))
                    break
    return None


def near(seen, pos, radius=3.2, dy=3):
    x, y, z = pos
    r = int(math.ceil(radius))
    sub = seen[max(0, x - r):x + r + 1, max(0, y - dy):y + dy + 1, max(0, z - r):z + r + 1]
    return bool(sub.any())


def main():
    f = B.build()
    data = B.floor_json(f)
    problems = []
    gate_ids = ["first", "deep", "moat"]
    # 1. 水が流れ出さない（水門の組み合わせごと。排水は、ボスの部屋だけ）
    combos = [(), ("first",), ("first", "deep"), ("first", "deep", "moat"), ("drain",), ("first", "deep", "moat", "drain"),
              ("conduit",), ("first", "deep", "moat", "conduit"), ("first", "deep", "moat", "drain", "conduit")]
    for combo in combos:
        v = state_volume(f, set(combo), seal_open=False)
        leaks = water_leaks(f, v)
        if leaks:
            problems.append("水が流れ出す（開いた水門 %s）：%s" % (combo or "なし", leaks[:8]))
    # 点検路の水門を一度開けて、閉じたあと（金庫は沈んだまま）
    for combo in ((), ("first", "deep", "moat")):
        v = state_volume(f, set(combo), seal_open=False, used={"conduit"})
        leaks = water_leaks(f, v)
        if leaks:
            problems.append("水が流れ出す（点検路の水門を開けて閉じたあと。開いた水門 %s）：%s" % (combo or "なし", leaks[:8]))
    ex, ez = B.ENTRY
    start = (ex, B.UP + 1, ez - 8)
    # 2. 水門を開けていないとき
    v = state_volume(f, set(), seal_open=False)
    seen = Walker(f, v).reach(start)
    print("水門を開けていないとき、入口から立てる所:", int(seen.sum()))
    must = [("水門①のハンドル（西）", data["floodgates"][0]["valves"][0]), ("水門①のハンドル（東）", data["floodgates"][0]["valves"][1]),
            ("監督機兵", [int(c) for c in data["guardians"][0]["pos"]]), ("ネズミの親分", [int(c) for c in data["guardians"][2]["pos"]]),
            ("古代記録の掲示", data["tablet"]["pos"]), ("中継の灯 広間", data["waypoints"][0]["pos"]),
            ("中継の灯 西の貯水槽", data["waypoints"][1]["pos"]), ("中継の灯 東の水車の間", data["waypoints"][2]["pos"])]
    # 11月30日：道中
    route = data["route"]
    conduit = next(g for g in data["floodgates"] if g["id"] == "conduit")
    must += [("点検路のハンドル（南）", conduit["valves"][0]), ("点検路のハンドル（北）", conduit["valves"][1]),
             ("水路番のたき火", route["rest_spots"][0]["pos"]), ("巣穴（鍵をくわえた水門ネズミ）", route["chases"][0]["den"])]
    for k, t in enumerate(route["tablets"]):
        must.append(("石板 " + t["title"], t["pos"]))
    for k, p in enumerate(route["chases"][0]["spots"]):
        must.append(("鍵をくわえた水門ネズミの出る所 %d" % k, p))
    for i, c in enumerate(data["chests"]):
        if c.get("choice") or c["loot"].endswith("floor3_vault"):
            must.append(("宝箱 %d（%s）" % (i, c.get("choice", "金庫")), c["pos"]))
    for name, pos in must:
        if not near(seen, tuple(pos)):
            problems.append("（水門を開けていないとき）行けない：" + name + " " + str(pos))
    # 点検路：閉じているとき（水が満ちて、扉が閉じている）は、中に入れない
    cx0, cz0, cx1, cz1 = B.CONDUIT
    mid = ((cx0 + cx1) // 2, B.UP + 1, (cz0 + cz1) // 2)
    if near(seen, mid, radius=1.5, dy=1):
        problems.append("点検路の水門を開けていないのに、点検路の中に入れる")
    # 白い流れは、大水門の前の回廊（ネズミの巣穴から。堀を泳いで渡る）からも行ける。水門②の扉は、沈んだ区画からの近道
    sunken_seen = seen[B.SUNKEN[0]:B.SUNKEN[2] + 1, B.LOW + 1:B.LOW + 3, B.SUNKEN[1]:B.SUNKEN[3] + 1]
    print("水門を開けていないとき、沈んだ区画の床に立てる所（泳いで行ける水の底）:", int(sunken_seen.sum()))
    cx, cz = B.ARENA
    if near(seen, (cx, B.LOW + 1, cz), radius=18):
        problems.append("封印を通らずに、ボスの部屋へ入れる（水門を開けていないとき）")
    # 3. 水門をすべて開けたとき
    v = state_volume(f, set(gate_ids), seal_open=False)
    seen = Walker(f, v).reach(start)
    print("水門をすべて開けたとき、入口から立てる所:", int(seen.sum()))
    targets = []
    for i, c in enumerate(data["chests"]):
        targets.append(("宝箱 %d" % i, c["pos"]))
    for wp in data["waypoints"]:
        targets.append(("中継の灯 " + wp["name"], wp["pos"]))
    for g in data["floodgates"]:
        if g["id"] == "drain":
            continue
        for k, p in enumerate(g["valves"]):
            targets.append(("ハンドル %s %d" % (g["id"], k), p))
    for g in data["guardians"]:
        if g["id"] == "lord":
            targets.append(("主ナマズの溜まりのそば", [int(g["pos"][0]), B.LOW + 1, int(g["pos"][2]) + 10]))
        else:
            targets.append(("守り手 " + g["id"], [int(c) for c in g["pos"]]))
    targets.append(("古代記録の掲示", data["tablet"]["pos"]))
    targets.append(("道しるべの石", data["travel_stone"]))
    seal = data["boss_room"]["seal"]
    sx = (seal[0][0] + seal[1][0]) // 2
    targets.append(("封印の前", [sx, seal[0][1], seal[0][2] + 1]))
    zone = data["story_zones"][0]["box"]
    targets.append(("物語の場所 " + data["story_zones"][0]["id"], [(zone[0] + zone[3]) // 2, B.LOW + 1, (zone[2] + zone[5]) // 2]))
    for name, pos in targets:
        if not near(seen, tuple(pos)):
            problems.append("（水門をすべて開けたとき）行けない：" + name + " " + str(pos))
    if near(seen, (cx, B.LOW + 1, cz), radius=18):
        problems.append("封印を通らずに、ボスの部屋へ入れる（水門をすべて開けたとき）")
    # 封印を通る：ボスの部屋の中・戻りの円・排水のハンドル
    v = state_volume(f, set(gate_ids), seal_open=True)
    seen = Walker(f, v).reach(start)
    ex_c = data["boss_room"]["exit"]["center"]
    for name, pos in (("ボスの部屋のまん中", [cx, B.LOW + 1, cz]), ("ボスの部屋の戻りの円", [int(ex_c[0]), int(ex_c[1]), int(ex_c[2])]),
                      ("排水のハンドル（西）", data["floodgates"][3]["valves"][0]), ("排水のハンドル（東）", data["floodgates"][3]["valves"][1])):
        if not near(seen, tuple(pos)):
            problems.append("（封印を通ったとき）行けない：" + name + " " + str(pos))
    # 5. 点検路を開けたとき：南のはしから北のはしまで、点検路を通って歩ける。金庫は沈んで入れない
    v = state_volume(f, {"conduit"}, seal_open=False)
    walker = Walker(f, v)
    ends = [g for g in route["timed"] if g["gate"] == "conduit"][0]["ends"]
    south = ends[0]
    start_c = ((south[0] + south[3]) // 2, B.UP + 1, (south[2] + south[5]) // 2)
    steps = walk_steps(walker, start_c, ends[1])
    if steps is None:
        problems.append("点検路を開けても、南のはしから北のはしまで歩けない")
    else:
        print("点検路を開けたとき、南のはしから北のはしまで歩く長さ: %d マス（歩いて約 %.0f 秒・走って約 %.0f 秒。水が戻るまで %d 秒）"
              % (steps, steps / 4.317, steps / 5.612, conduit["seconds"]))
        if steps / 4.317 > conduit["seconds"] * 0.85:
            problems.append("点検路が長すぎる（歩いて %.0f 秒）" % (steps / 4.317))
    seen_c = walker.reach(start)
    vault = next(c for c in data["chests"] if c["loot"].endswith("floor3_vault"))
    if near(seen_c, tuple(vault["pos"]), radius=2.5):
        problems.append("点検路の水門を開けても、金庫の宝箱へ行ける（沈んでいない）")
    ex_ = conduit["flood_exit"]
    if not near(seen_c, tuple(ex_), radius=1.5, dy=1):
        problems.append("金庫から押し出す所に立てない：" + str(ex_))
    # 4. ハンドルの前に立てる
    w = Walker(f, state_volume(f, set(gate_ids) | {"drain"}, seal_open=True))
    for g in data["floodgates"]:
        for k, (x, y, z) in enumerate(g["valves"]):
            st = f.get(x, y, z)
            facing = dict(st[1]).get("facing", "north")
            dx, dz = DIRS[facing]
            if not (w.stand[x + dx, y, z + dz] or w.stand[x + dx, y - 1, z + dz] or w.stand[x + dx, y + 1, z + dz]):
                problems.append("ハンドルの前に立てない：%s %d %s" % (g["id"], k, (x, y, z)))
    # 守り手の湧く所が、固いブロックの中でない
    for g in data["guardians"]:
        x, y, z = (int(math.floor(c)) for c in g["pos"])
        if w.solid[x, y, z]:
            problems.append("守り手の所がブロックの中：" + g["id"])
    print("宝箱:", len(data["chests"]), "中継の灯:", len(data["waypoints"]), "守り手:", [g["id"] for g in data["guardians"]],
          "湧く所:", len(data["spawns"]))
    if problems:
        print("問題:")
        for p in problems:
            print("  -", p)
        sys.exit(1)
    print("問題なし")


if __name__ == "__main__":
    main()
