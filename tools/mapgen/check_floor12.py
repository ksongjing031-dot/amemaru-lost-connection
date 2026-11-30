"""塔の12階（build_floor12.py が組み立てる設計データ）を確かめる（12月1日【補完】）。

使い方: python3 tools/mapgen/check_floor12.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。柵・塀・板ガラス・鉄格子は越えられない。
溶岩と水には入らない。運搬帯の上は歩ける所として数える＝運ばれても、ほかの道で戻れる）
  1. はじめ：入口から、練習の炉・溶岩の運河の両岸（運搬帯の橋）・運搬帯の回廊・冷却塔（水盤のそばの休み処・冷却材のタンク）・
     自動槌の列・鋳型の間（鋳型の騎士長）・工房長の書斎（工房長の手記の石板）・番犬の檻（灼牙の番犬）・白い工房の奥の宝箱・
     火花の炉室・西の炉と東の炉と結びの炉（ふいごと金床・エミルの残響の立つ所）・結びの炉の間の詰所に届く。物置の宝箱へは
     行けない（練習の炉の戸）。大金床への坂と大金床の間へは行けない（結びの炉の間の大扉）
  2. 練習の炉の戸が開く：物置の宝箱へ行ける
  3. 大扉が開く：大金床への坂（大金床の記録板）へ行ける。大金床の間へは行けない（封印）
  4. 封印も開く：大金床の間のまん中・大金床・4つの冷却材のタンク・2つの冷却の弁・ボスの出る所・出口の円・次の階への円へ行ける
  5. 湧く所・守り手の出る所が、立てる所にある（日替わりの所も）
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor12 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "dark_oak_sign", "dark_oak_wall_sign", "rail", "cobweb", "white_carpet"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "campfire", "soul_campfire", "lectern", "amethyst_cluster",
           "pointed_dripstone", "lava", "water", "bell", "hopper", "anvil", "amemaru:forge_bellows", "amemaru:forge_anvil",
           "amemaru:coolant_tank", "amemaru:coolant_valve", "cauldron", "iron_trapdoor", "barrel", "blast_furnace"}
# 物置（練習の炉の戸の南）
STORE = (464, 755, 472, 762)


def tables(f):
    passable = np.zeros(len(f.states), dtype=bool)
    standable = np.zeros(len(f.states), dtype=bool)
    for i, st in enumerate(f.states):
        if st is None or st[0] in PASSABLE or st[0].endswith("_candle"):
            passable[i] = True
        elif st[0] not in BLOCKED and not st[0].endswith(BLOCKED_SUFFIX):
            standable[i] = True
    return passable, standable


def box_set(v, f, door, state):
    x0, y0, z0, x1, y1, z1 = door["box"]
    i = 0 if state is None else f.idx(state)
    v[min(x0, x1):max(x0, x1) + 1, min(y0, y1):max(y0, y1) + 1, min(z0, z1):max(z0, z1) + 1] = i


def volume(f, data, practice=False, gate=False, seal=False):
    v = f.v.copy()
    furnaces = {x["id"]: x for x in data["forge"]["furnaces"]}
    if practice:
        box_set(v, f, furnaces["practice"]["door"], None)
    if gate:
        for g in data["forge"]["gates"]:
            box_set(v, f, g["door"], None)
    if seal:
        for (x, y, z) in f.seal_cells:
            v[x, y, z] = 0
    return v


def reach(f, v, start):
    passable, standable = tables(f)
    p = passable[v]
    s = standable[v]
    below = np.zeros_like(p)
    below[:, 1:, :] = s[:, :-1, :]
    head = np.zeros_like(p)
    head[:, :-1, :] = p[:, 1:, :]
    stand = p & head & below
    sx, sy, sz = start
    seen = np.zeros_like(stand)
    if not stand[sx, sy, sz]:
        raise SystemExit("入口に立てない：" + str(start))
    seen[sx, sy, sz] = True
    q = deque([(sx, sy, sz)])
    H = B.HEIGHT
    while q:
        x, y, z = q.popleft()
        for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < B.SIZE and 0 <= nz < B.SIZE):
                continue
            nxt = None
            if stand[nx, y, nz]:
                nxt = (nx, y, nz)
            elif y + 2 < H and stand[nx, y + 1, nz] and p[x, y + 2, z]:
                nxt = (nx, y + 1, nz)
            elif p[nx, y, nz] and p[nx, y + 1, nz]:
                yy = y - 1
                while yy > 0 and p[nx, yy, nz] and not stand[nx, yy, nz]:
                    yy -= 1
                if stand[nx, yy, nz] and yy >= B.AF - 4:
                    nxt = (nx, yy, nz)
            if nxt is not None and not seen[nxt]:
                seen[nxt] = True
                q.append(nxt)
    return seen


def near(seen, pos, radius=2.2, dy=2):
    x, y, z = (int(math.floor(c)) for c in pos)
    r = int(math.ceil(radius))
    return bool(seen[max(0, x - r):x + r + 1, max(0, y - dy):y + dy + 1, max(0, z - r):z + r + 1].any())


def in_store(pos):
    return STORE[0] <= pos[0] <= STORE[2] and STORE[1] <= pos[2] <= STORE[3]


def main():
    f = B.build()
    data = B.floor_json(f)
    ex, ez = B.ENTRY
    start = (ex, B.G + 1, ez - 8)
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    route = data["route"]
    boss_tablet = [t for t in route["tablets"] if t["title"] == "大金床の記録板"][0]["pos"]
    arena = [B.ARENA[0], B.AF + 1, B.ARENA[1]]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    # 1. はじめ
    seen = reach(f, volume(f, data), start)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=4)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    for spot in data["heat"]["cool"]:
        if not spot.get("arena"):
            expect(seen, "冷える所 " + spot["id"], spot["pos"], radius=spot["radius"] + 1.0)
    for furnace in data["forge"]["furnaces"]:
        expect(seen, furnace["name"] + "のふいご", furnace["bellows"])
        expect(seen, furnace["name"] + "の金床", furnace["anvil"])
        if furnace.get("echo"):
            expect(seen, furnace["name"] + "の残響の立つ所", furnace["echo"]["pos"])
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for t in route["tablets"]:
        if t["title"] != "大金床の記録板":
            expect(seen, "石板 " + t["title"], t["pos"])
    expect(seen, "（まだ）大金床の記録板", boss_tablet, want=False)
    expect(seen, "防衛の塔", route["defenses"][0]["altar"])
    for sp in route["defenses"][0]["spawns"]:
        expect(seen, "防衛の敵の出る所", sp)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡の番犬の出る所", sp)
    expect(seen, "番犬の寝床", route["chases"][0]["den"])
    for c in data["chests"]:
        if in_store(c["pos"]):
            expect(seen, "（まだ）物置の宝箱", c["pos"], want=False, radius=1.5)
        else:
            expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    expect(seen, "（まだ）大金床の間", arena, want=False)
    for z in data["spawns"]:
        expect(seen, "湧く所 " + z["id"], z["center"], radius=z["radius"] * 0.7, dy=4)
        for day in z.get("daily", []):
            if "center" in day:
                expect(seen, "日替わりの湧く所 " + z["id"], day["center"], radius=z["radius"] * 0.7, dy=4)
    # 2. 練習の炉の戸
    seen = reach(f, volume(f, data, practice=True), start)
    for c in data["chests"]:
        if in_store(c["pos"]):
            expect(seen, "物置の宝箱", c["pos"])
    # 3. 結びの炉の間の大扉
    seen = reach(f, volume(f, data, practice=True, gate=True), start)
    expect(seen, "大金床の記録板", boss_tablet)
    expect(seen, "（まだ）大金床の間", arena, want=False)
    # 4. 封印
    seen = reach(f, volume(f, data, practice=True, gate=True, seal=True), start)
    expect(seen, "大金床の間のまん中", arena)
    marks = data["boss_marks"]
    expect(seen, "大金床", marks["anvil"][0], radius=6, dy=3)
    for k, pos in enumerate(marks["tanks"]):
        expect(seen, "冷却材のタンク %d" % k, pos)
    for k, pos in enumerate(marks["valves"]):
        expect(seen, "冷却の弁 %d" % k, pos, dy=3)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("12階：問題なし")


if __name__ == "__main__":
    main()
