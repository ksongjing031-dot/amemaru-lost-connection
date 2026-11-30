"""塔の10階（build_floor10.py が組み立てる設計データ）を確かめる（11月30日【補完】）。

使い方: python3 tools/mapgen/check_floor10.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。柵・塀・板ガラスは越えられない）
  1. 灯をまだともしていない：入口から、凍った記憶の町・氷華の庭・記憶喰いの洞・三つの灯の広場（3つの記憶の灯）・侍従の回廊（西と東の
     戸から）・侍従長と大食らい・庭の記憶の灯と防衛の敵の出る所・冠のかけらの記憶喰いの出る所と巣・白い塔の上の奥の宝箱・
     参道の灯と白紙の灯・中継の灯に届く。王女の部屋と、玉座の前庭へは行けない。回廊へは南の門からは入れない（参道の灯の戸）
  2. 白紙の灯：王女の部屋（手記と選ぶ宝箱）へ入れる
  3. 忘却の大門が開く：玉座の前庭（たき火・女王の碑）へ行ける。玉座の間へは行けない（封印）
  4. 封印も開く：玉座の間のまん中・4つの記憶の灯・4つの温もりの灯の台・通信の装置・玉座の座（22章の書簡を届ける所）・出口の円・
     次の階への円へ行ける
  5. 湧く所・守り手の出る所が、立てる所にある（日替わりの所も）
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor10 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "snow", "soul_wall_torch", "white_tulip", "lily_of_the_valley",
            "white_carpet", "spruce_pressure_plate"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:village_statue", "amemaru:tower_chest",
           "amemaru:floor_seal", "amemaru:waypoint", "amemaru:travel_stone", "amemaru:memory_lamp", "amemaru:warmth_brazier",
           "amemaru:throne_seat", "amemaru:null_relay", "spruce_leaves", "campfire", "soul_campfire", "flower_pot", "lectern",
           "amethyst_cluster", "pointed_dripstone"}


def tables(f):
    passable = np.zeros(len(f.states), dtype=bool)
    standable = np.zeros(len(f.states), dtype=bool)
    for i, st in enumerate(f.states):
        if st is None or st[0] in PASSABLE or st[0].endswith("_candle"):
            passable[i] = True
        elif st[0] not in BLOCKED and not st[0].endswith(BLOCKED_SUFFIX):
            standable[i] = True
    return passable, standable


def box_set(v, f, box, state):
    x0, y0, z0, x1, y1, z1 = box
    i = 0 if state is None else f.idx(state)
    v[min(x0, x1):max(x0, x1) + 1, min(y0, y1):max(y0, y1) + 1, min(z0, z1):max(z0, z1) + 1] = i


def volume(f, data, approach=False, blank=False, gate=False, seal=False):
    v = f.v.copy()
    lamps = {l["id"]: l for l in data["memory_lamps"]["lamps"]}
    if approach:
        box_set(v, f, lamps["approach"]["opens"]["box"], None)
    if blank:
        box_set(v, f, lamps["blank_wall"]["opens"]["box"], None)
    if gate:
        box_set(v, f, data["memory_lamps"]["groups"][0]["opens"]["box"], None)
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
                if stand[nx, yy, nz] and yy >= B.G - 9:
                    nxt = (nx, yy, nz)
            if nxt is not None and not seen[nxt]:
                seen[nxt] = True
                q.append(nxt)
    return seen


def near(seen, pos, radius=2.2, dy=2):
    x, y, z = (int(math.floor(c)) for c in pos)
    r = int(math.ceil(radius))
    return bool(seen[max(0, x - r):x + r + 1, max(0, y - dy):y + dy + 1, max(0, z - r):z + r + 1].any())


def main():
    f = B.build()
    data = B.floor_json(f)
    ex, ez = B.ENTRY
    start = (ex, B.G + 1, ez - 8)
    lamps = {l["id"]: l["pos"] for l in data["memory_lamps"]["lamps"]}
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    route = data["route"]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    # 1. はじめ
    seen = reach(f, volume(f, data), start)
    for lid in ("approach", "blank_wall", "plaza_w", "plaza_c", "plaza_e"):
        expect(seen, "記憶の灯 " + lid, lamps[lid], radius=3.5)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    expect(seen, "庭の記憶の灯", route["defenses"][0]["altar"])
    for sp in route["defenses"][0]["spawns"]:
        expect(seen, "防衛の敵の出る所", sp)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "冠のかけらの記憶喰いの出る所", sp)
    expect(seen, "記憶喰いの巣", route["chases"][0]["den"])
    expect(seen, "侍従の詰所", route["rest_spots"][0]["pos"], radius=4)
    for b in data["memory_lamps"]["braziers"]:
        if b["owner"] == "head_attendant":
            expect(seen, "回廊の温もりの灯の台", b["pos"])
    deep = [c for c in data["chests"] if c["loot"].endswith("floor10_deep")]
    expect(seen, "白い塔の上の奥の宝箱", deep[0]["pos"])
    choice = [c for c in data["chests"] if "choice" in c]
    for c in choice:
        expect(seen, "（まだ）王女の部屋の宝箱", c["pos"], want=False, radius=1.5)
    expect(seen, "（まだ）玉座の前庭のたき火", route["rest_spots"][1]["pos"], want=False, radius=4)
    expect(seen, "（まだ）玉座の間", [B.ARENA[0], B.G + 1, B.ARENA[1]], want=False)
    for z in data["spawns"]:
        expect(seen, "湧く所 " + z["id"], z["center"], radius=z["radius"] * 0.7)
        for day in z.get("daily", []):
            if "center" in day:
                expect(seen, "日替わりの湧く所 " + z["id"], day["center"], radius=z["radius"] * 0.7)
    # 2. 白紙の灯
    seen = reach(f, volume(f, data, blank=True), start)
    for c in choice:
        expect(seen, "王女の部屋の宝箱", c["pos"])
    expect(seen, "侍従の手記", route["tablets"][1]["pos"])
    # 3. 忘却の大門
    seen = reach(f, volume(f, data, approach=True, blank=True, gate=True), start)
    expect(seen, "前庭のたき火", route["rest_spots"][1]["pos"], radius=4)
    expect(seen, "女王の碑", route["tablets"][0]["pos"])
    expect(seen, "（まだ）玉座の間", [B.ARENA[0], B.G + 1, B.ARENA[1]], want=False)
    # 4. 封印
    seen = reach(f, volume(f, data, approach=True, blank=True, gate=True, seal=True), start)
    expect(seen, "玉座の間のまん中", [B.ARENA[0], B.G + 1, B.ARENA[1]])
    for k, pos in enumerate(data["boss_marks"]["lamps"]):
        expect(seen, "全忘却の記憶の灯 %d" % k, pos, radius=3.5)
    for k, pos in enumerate(data["boss_marks"]["braziers"]):
        expect(seen, "温もりの灯の台 %d" % k, pos)
    for relic in data["relics"]:
        expect(seen, "通信の装置", relic["pos"])
    expect(seen, "玉座の座（書簡を届ける所）", data["boss_marks"]["seat"][0])
    br = data["boss_room"]
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("10階：問題なし")


if __name__ == "__main__":
    main()
