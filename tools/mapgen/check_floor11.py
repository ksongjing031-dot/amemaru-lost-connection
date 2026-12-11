"""塔の11階（build_floor11.py が組み立てる設計データ）を確かめる（11月30日【補完】）。

使い方: python3 tools/mapgen/check_floor11.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。柵・塀・板ガラス・鉄格子は越えられない。
溶岩には入らない）
  1. はじめ：入口から、採石場（隠し部屋の宝箱も）・坑夫の休み処（泉と中継の灯）・エミルの刻印・溶岩の川の両岸（大橋と西の古い橋）・
     結晶の鉱脈の回廊（採掘局の詰め所の石板と、選ぶ宝箱）・掘削機の墓場（錆鉄の掘削長）・白い空洞のいちばん奥の宝箱・選鉱場
     （3つの分かれ道の台・選鉱場の灯）・火喰いの巣（炎呑みの大コウモリ）に届く。道具置き場の宝箱へは行けない（戸が閉じている）。
     深部への坂と大空洞へは行けない（選鉱場の大扉）
  2. 練習の線路の戸が開く：道具置き場の宝箱へ行ける
  3. 選鉱場の大扉が開く：深部への坂（掘削の記録板）へ行ける。大空洞へは行けない（封印）
  4. 封印も開く：大空洞のまん中・4つの切り替えの台・4つの島・4つの冷たい風穴・出口の円・次の階への円へ行ける
  5. 湧く所・守り手の出る所が、立てる所にある（日替わりの所も）
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "rail", "cobweb", "white_carpet"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "amemaru:track_lever", "campfire", "soul_campfire", "lectern",
           "amethyst_cluster", "pointed_dripstone", "lava", "water", "bell", "hopper", "anvil"}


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


def volume(f, data, practice=False, gate=False, seal=False):
    v = f.v.copy()
    lines = {ln["id"]: ln for ln in data["tracks"]["lines"]}
    if practice:
        box_set(v, f, lines["practice"]["opens"]["box"], None)
    if gate:
        box_set(v, f, lines["yard"]["opens"]["box"], None)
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


def main():
    f = B.build()
    data = B.floor_json(f)
    ex, ez = B.ENTRY
    start = (ex, B.G + 1, ez - 8)
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    lines = {ln["id"]: ln for ln in data["tracks"]["lines"]}
    route = data["route"]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    def chests(tag):
        return [c for c in data["chests"] if tag in c["loot"] or c.get("choice") == tag or c.get("guardian") == tag]

    # 1. はじめ
    seen = reach(f, volume(f, data), start)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=4)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    for spot in data["heat"]["cool"]:
        if not spot.get("arena"):
            expect(seen, "冷える所 " + spot["id"], spot["pos"], radius=spot["radius"])
    for lid in ("yard", "practice"):
        for j in lines[lid]["junctions"]:
            expect(seen, "切り替えの台 " + j["id"], j["lever"])
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for t in route["tablets"]:
        if t["title"] != "掘削の記録板":
            expect(seen, "石板 " + t["title"], t["pos"])
    expect(seen, "（まだ）掘削の記録板", [t for t in route["tablets"] if t["title"] == "掘削の記録板"][0]["pos"], want=False)
    expect(seen, "防衛の灯", route["defenses"][0]["altar"])
    for sp in route["defenses"][0]["spawns"]:
        expect(seen, "防衛の敵の出る所", sp)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡の溶岩トカゲの出る所", sp)
    expect(seen, "溶岩トカゲの巣", route["chases"][0]["den"])
    for c in data["chests"]:
        practice_box = lines["practice"]["opens"]["box"]
        inside_store = 372 <= c["pos"][0] <= 396 and 640 <= c["pos"][2] <= 662
        if inside_store:
            expect(seen, "（まだ）道具置き場の宝箱", c["pos"], want=False, radius=1.5)
        else:
            expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    expect(seen, "エミルの刻印", [760, B.G + 1, 630])
    expect(seen, "（まだ）大空洞", [B.ARENA[0], B.AF + 1, B.ARENA[1]], want=False)
    for z in data["spawns"]:
        expect(seen, "湧く所 " + z["id"], z["center"], radius=z["radius"] * 0.7, dy=4)
        for day in z.get("daily", []):
            if "center" in day:
                expect(seen, "日替わりの湧く所 " + z["id"], day["center"], radius=z["radius"] * 0.7, dy=4)
    # 2. 練習の線路の戸
    seen = reach(f, volume(f, data, practice=True), start)
    for c in data["chests"]:
        if 372 <= c["pos"][0] <= 396 and 640 <= c["pos"][2] <= 662:
            expect(seen, "道具置き場の宝箱", c["pos"])
    # 3. 選鉱場の大扉
    seen = reach(f, volume(f, data, practice=True, gate=True), start)
    expect(seen, "掘削の記録板", [t for t in route["tablets"] if t["title"] == "掘削の記録板"][0]["pos"])
    expect(seen, "（まだ）大空洞", [B.ARENA[0], B.AF + 1, B.ARENA[1]], want=False)
    # 4. 封印
    seen = reach(f, volume(f, data, practice=True, gate=True, seal=True), start)
    expect(seen, "大空洞のまん中", [B.ARENA[0], B.AF + 1, B.ARENA[1]])
    marks = data["boss_marks"]
    for k, pos in enumerate(marks["levers"]):
        expect(seen, "大空洞の切り替えの台 %d" % k, pos)
    for k, pos in enumerate(marks["islands"]):
        expect(seen, "島 %d" % k, pos)
    for k, pos in enumerate(marks["vents"]):
        expect(seen, "冷たい風穴 %d" % k, pos)
    for k, pos in enumerate(marks["impacts"]):
        expect(seen, "荷車がぶつかる所のそば %d" % k, [pos[0], B.AF + 1, pos[2]], radius=6, dy=3)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("11階：問題なし")


if __name__ == "__main__":
    main()
