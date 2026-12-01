"""塔の14階（build_floor14.py が組み立てる設計データ）を確かめる（12月1日【補完】）。

使い方: python3 tools/mapgen/check_floor14.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。柵・塀・板ガラス・鉄格子は越えられない。
水には入らない）
  1. はじめ：入口から、4つの封印盤・休み処（被験者の控室・第一隔壁の前）・中継の灯・石板（同期実験場の注意書きのほか）・
     名のある魔物（同期体の二重唱・欠落の母塊）・宝箱（隠し部屋・撤退か前進かの宝箱も）・防衛の動力炉・追跡のできごとの出る所と巣・
     警報の区画の駆けつける所・湧く所（日替わりも）に届く。制御室（古代記録）・実験場への階段・同期実験場へは行けない（第一隔壁）。
     「異界観測所」の手前の暗がりへは行けない（ガラスと鉄格子）
  2. 第一隔壁が開く：制御室の記録の端末・同期実験場の注意書きへ行ける。同期実験場へは行けない（封印）
  3. 封印も開く：同期実験場のまん中・4つの封印盤（全員同期の儀）・ボスの出る所・出口の円・次の階への円へ行ける。分かれた体の出る
     輪（半径22）の上に立てる
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor14 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "rail", "cobweb", "white_carpet", "white_wall_banner"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "campfire", "soul_campfire", "lectern", "lightning_rod", "hopper",
           "amemaru:seal_console", "amemaru:record_console", "amemaru:lacuna_vent", "respawn_anchor", "lodestone",
           "light_blue_stained_glass", "tinted_glass", "red_stained_glass", "black_stained_glass", "cyan_stained_glass"}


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


def volume(f, data, gate=False, seal=False):
    v = f.v.copy()
    if gate:
        box_set(v, f, data["bulkhead"]["gate"], None)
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
    route = data["route"]
    boss_tablet = [t for t in route["tablets"] if t["title"] == "同期実験場の注意書き"][0]["pos"]
    relic = data["relics"][0]["pos"]
    arena = [B.ARENA[0], B.AF + 1, B.ARENA[1]]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    def expect_exact(seen, label, pos):
        x, y, z = (int(math.floor(c)) for c in pos)
        if not seen[x, y, z]:
            problems.append("その場所に立てない：" + label + " " + str(pos))

    # 1. はじめ
    seen = reach(f, volume(f, data), start)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=4)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    for c in data["bulkhead"]["consoles"]:
        expect(seen, "封印盤 " + c["id"], c["pos"])
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for t in route["tablets"]:
        if t["title"] != "同期実験場の注意書き":
            expect(seen, "石板 " + t["title"], t["pos"])
    expect(seen, "（まだ）同期実験場の注意書き", boss_tablet, want=False)
    expect(seen, "（まだ）制御室の記録の端末", relic, want=False)
    expect(seen, "防衛の動力炉", route["defenses"][0]["altar"])
    for sp in route["defenses"][0]["spawns"]:
        expect_exact(seen, "防衛の敵の出る所", sp)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡のドローンの出る所", sp, radius=1.5, dy=3)
    expect(seen, "追跡の逃げこむ所", route["chases"][0]["den"], radius=2.0, dy=3)
    for alarm in route["alarms"]:
        for sp in alarm["spawns"]:
            expect_exact(seen, "警報で駆けつける所 " + alarm["id"], sp)
    cx0, cz0, cx1, cz1 = B.CONTROL
    behind = [c for c in data["chests"] if cx0 <= c["pos"][0] <= cx1 and cz0 <= c["pos"][2] <= cz1]
    for c in data["chests"]:
        if c not in behind:
            expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    for c in behind:
        expect(seen, "（まだ）制御室の宝箱", c["pos"], want=False)
    expect(seen, "（まだ）同期実験場", arena, want=False)
    vx0, vz0, vx1, vz1 = B.VOID
    expect(seen, "（見えるだけ）異界観測所の手前の暗がり", [(vx0 + vx1) // 2, B.G + 1, vz1 - 3], want=False, radius=4)
    for z in data["spawns"]:
        expect(seen, "湧く所 " + z["id"], z["center"], radius=z["radius"] * 0.7, dy=4)
        for day in z.get("daily", []):
            if "center" in day:
                expect(seen, "日替わりの湧く所 " + z["id"], day["center"], radius=z["radius"] * 0.7, dy=4)
    # 2. 第一隔壁
    seen = reach(f, volume(f, data, gate=True), start)
    expect(seen, "制御室の記録の端末", relic)
    for c in behind:
        expect(seen, "制御室の宝箱", c["pos"], dy=4)
    expect(seen, "同期実験場の注意書き", boss_tablet)
    expect(seen, "（まだ）同期実験場", arena, want=False)
    # 3. 封印
    seen = reach(f, volume(f, data, gate=True, seal=True), start)
    expect(seen, "同期実験場のまん中", arena, radius=6)
    marks = data["boss_marks"]
    for k, pos in enumerate(marks["consoles"]):
        expect(seen, "実験場の封印盤 %d" % k, pos, radius=3, dy=3)
    for k in range(12):
        a = k * math.pi / 6
        expect(seen, "分かれた体の輪 %d" % k, [B.ARENA[0] + math.cos(a) * 22, B.AF + 1, B.ARENA[1] + math.sin(a) * 22], radius=2)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("14階：問題なし")


if __name__ == "__main__":
    main()
