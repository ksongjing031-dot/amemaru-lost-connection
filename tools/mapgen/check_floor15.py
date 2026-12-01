"""塔の15階（build_floor15.py が組み立てる設計データ）を確かめる（12月1日【補完】）。

使い方: python3 tools/mapgen/check_floor15.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。ただし奈落の高さ abyss_y より下へ落ちたら、
道ではなく「戻される」とみなす。柵・塀・板ガラス・鉄格子は越えられない）
  1. はじめ：入口から、降り口の休み処・石板（降り口の碑・結び門の手引き）・大空洞の宝箱・第一の結び門の結びの台と帳・湧く所に届く。
     環の基部・断ち糸の回廊・観測装置の区画・中枢への橋・中枢・観測所へは行けない（第一の結び門）
  2. 第一の結び門が開く：環の基部（中継の灯・休み処・防衛の台と敵の出る所）・断ち糸の回廊と観測装置の区画（結びの台・石板・追跡の
     できごとの出る所と巣）・中枢への橋のたもと（中継の灯・選ぶ宝箱・中枢の注意書き）へ行ける。西と東の奥（名のある魔物）・白の縁・
     隠れた岩棚・中枢へは行けない
  3. 西と東の結び門も開く：名のある魔物2体・西と東の奥の宝箱・白の縁の宝箱・隠れた岩棚の宝箱と書きつけへ行ける。中枢へは行けない（封印）
  4. 封印も開く：中枢のまん中・ボスの出る所・出口の円・次の階への円へ行ける。観測所の扉の前へは行けない（白い岩壁）
  5. 白い岩壁が崩れる（執行者の初撃破）：扉の前に立ち、扉のすぐ上のくぼみに手が届く（目から4.5まで）。観測所の中へは行けない
  6. 扉が開く（石板がはまる）：召喚記録の台座・観測記録の板7枚・壁の伏線の石板へ行ける
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor15 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "cobweb", "white_carpet", "string"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "campfire", "soul_campfire", "lightning_rod", "lodestone",
           "amemaru:knot_pedestal", "amemaru:summon_pedestal", "amemaru:observation_plate", "amemaru:tablet_recess",
           "light_blue_stained_glass", "white_stained_glass", "tinted_glass"}


def tables(f):
    passable = np.zeros(len(f.states), dtype=bool)
    standable = np.zeros(len(f.states), dtype=bool)
    for i, st in enumerate(f.states):
        if st is None or st[0] in PASSABLE:
            passable[i] = True
        elif st[0] not in BLOCKED and not st[0].endswith(BLOCKED_SUFFIX):
            standable[i] = True
    return passable, standable


def box_set(v, box):
    x0, y0, z0, x1, y1, z1 = box
    v[min(x0, x1):max(x0, x1) + 1, min(y0, y1):max(y0, y1) + 1, min(z0, z1):max(z0, z1) + 1] = 0


def volume(f, data, gates=(), seal=False, reveal=False, door=False):
    v = f.v.copy()
    for g in data["nexus"]["gates"]:
        if g["id"] in gates:
            box_set(v, g["door"]["box"])
    if seal:
        for (x, y, z) in f.seal_cells:
            v[x, y, z] = 0
    obs = data["nexus"]["observatory"]
    if reveal:
        box_set(v, obs["reveal"]["box"])
    if door:
        box_set(v, obs["door"]["box"])
    return v


def reach(f, v, start, abyss):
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
                # 奈落より下へ落ちたら、戻される（道ではない）
                if stand[nx, yy, nz] and yy >= abyss:
                    nxt = (nx, yy, nz)
            if nxt is not None and not seen[nxt]:
                seen[nxt] = True
                q.append(nxt)
    return seen


def near(seen, pos, radius=2.2, dy=2):
    x, y, z = (int(math.floor(c)) for c in pos)
    r = int(math.ceil(radius))
    return bool(seen[max(0, x - r):x + r + 1, max(0, y - dy):y + dy + 1, max(0, z - r):z + r + 1].any())


def within(box, pos):
    x0, z0, x1, z1 = box
    return x0 <= pos[0] <= x1 and z0 <= pos[2] <= z1


def main():
    f = B.build()
    data = B.floor_json(f)
    ex, ez = B.ENTRY
    abyss = data["abyss_y"]
    start = (ex, B.G + 1, ez - 8)
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    route = data["route"]
    tablets = {t["title"] + ("2" if t["text"] == B.WALL_2 else ""): t["pos"] for t in route["tablets"]}
    relics = {r["id"]: r["pos"] for r in data["relics"]}
    gates = {g["id"]: g for g in data["nexus"]["gates"]}
    obs = data["nexus"]["observatory"]
    arena = [B.ARENA[0], B.G + 1, B.ARENA[1]]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    def expect_exact(seen, label, pos):
        x, y, z = (int(math.floor(c)) for c in pos)
        if not seen[x, y, z]:
            problems.append("その場所に立てない：" + label + " " + str(pos))

    def spawns_in(seen, boxes, want):
        for zn in data["spawns"]:
            centers = [zn["center"]] + [d["center"] for d in zn.get("daily", []) if "center" in d]
            for c in centers:
                if any(within(b, c) for b in boxes):
                    expect(seen, ("湧く所 " if want else "（まだ）湧く所 ") + zn["id"], c, want=want, radius=zn["radius"] * 0.7, dy=4)

    south = [(200, 420, 480, 664)]         # 第一の結び門より南（降り口・大空洞。西と東の奥は入れない）
    middle = [(126, 172, 546, 419)]        # 環の基部・回廊と区画の手前・橋（西と東の結び門の内がわ）
    wings = [B.WEST_B, B.EAST_B, B.RIM_W, B.RIM_E, B.HIDDEN]

    # 1. はじめ
    seen = reach(f, volume(f, data), start, abyss)
    expect(seen, "休み処 降り口", route["rest_spots"][0]["pos"], radius=4)
    for title in ("降り口の碑", "結び門の手引き"):
        expect(seen, "石板 " + title, tablets[title])
    for p in gates["first"]["pedestals"]:
        expect(seen, "第一の結び門の結びの台", p)
    v = gates["first"]["veil"]
    expect(seen, "第一の結び門の帳", [(v[0] + v[3]) // 2, B.G + 1, (v[2] + v[5]) // 2], radius=2)
    for c in data["chests"]:
        if any(within(b, c["pos"]) for b in south):
            expect(seen, "宝箱 " + c["loot"], c["pos"], dy=4)
    spawns_in(seen, south, True)
    expect(seen, "（まだ）環の基部の灯", waypoints["base"], want=False)
    expect(seen, "（まだ）断ち糸の回廊の書きつけ", tablets["断ち糸の回廊の書きつけ"], want=False)
    expect(seen, "（まだ）中枢の注意書き", tablets["中枢の注意書き"], want=False)
    expect(seen, "（まだ）中枢", arena, want=False, radius=8)
    expect(seen, "（まだ）召喚記録の台座", relics["summoning"], want=False)
    # 2. 第一の結び門
    seen = reach(f, volume(f, data, gates=("first",)), start, abyss)
    for wid in ("base", "bridge"):
        expect(seen, "中継の灯 " + wid, waypoints[wid])
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for title in ("環の基部の銘", "断ち糸の回廊の書きつけ", "観測装置の銘", "中枢の注意書き"):
        expect(seen, "石板 " + title, tablets[title])
    for gid in ("west", "east"):
        for p in gates[gid]["pedestals"]:
            expect(seen, gid + "の結び門の結びの台", p)
        v = gates[gid]["veil"]
        expect(seen, gid + "の結び門の帳", [(v[0] + v[3]) // 2, B.G + 1, (v[2] + v[5]) // 2], radius=2)
    expect(seen, "防衛の台", route["defenses"][0]["altar"])
    for sp in route["defenses"][0]["spawns"]:
        expect_exact(seen, "防衛の敵の出る所", sp)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡の出る所", sp, radius=1.5, dy=3)
    expect(seen, "追跡の逃げこむ所", route["chases"][0]["den"], radius=2.0, dy=3)
    for c in data["chests"]:
        if any(within(b, c["pos"]) for b in middle):
            expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    spawns_in(seen, middle, True)
    for gid, pos in guardians.items():
        expect(seen, "（まだ）守り手 " + gid, pos, want=False, dy=4)
    spawns_in(seen, wings, False)
    expect(seen, "（まだ）中枢", arena, want=False, radius=8)
    # 3. 西と東の結び門
    seen = reach(f, volume(f, data, gates=("first", "west", "east")), start, abyss)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=4)
    for c in data["chests"]:
        if any(within(b, c["pos"]) for b in wings):
            expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    expect(seen, "石板 岩棚の書きつけ", tablets["岩棚の書きつけ"])
    spawns_in(seen, wings, True)
    expect(seen, "（まだ）中枢", arena, want=False, radius=8)
    # 4. 封印
    seen = reach(f, volume(f, data, gates=("first", "west", "east"), seal=True), start, abyss)
    expect(seen, "中枢のまん中", arena, radius=6)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    door = obs["door"]["box"]
    front = [(door[0] + door[3]) // 2, B.G + 1, door[5] + 1]
    expect_seen_front = near(seen, front, radius=0.5, dy=0)
    if expect_seen_front:
        problems.append("届いてしまう：（まだ）観測所の扉の前 " + str(front))
    # 5. 白い岩壁が崩れる
    seen = reach(f, volume(f, data, gates=("first", "west", "east"), seal=True, reveal=True), start, abyss)
    expect_exact(seen, "観測所の扉の前", front)
    rx, ry, rz = obs["recess"]
    eye = (front[0] + 0.5, front[1] + 1.62, front[2] + 0.5)
    face = (rx + 0.5, ry + 0.5, rz + 1.0)
    if math.dist(eye, face) > 4.5:
        problems.append("くぼみに手が届かない：%.2f" % math.dist(eye, face))
    expect(seen, "（まだ）召喚記録の台座", relics["summoning"], want=False)
    # 6. 扉が開く
    seen = reach(f, volume(f, data, gates=("first", "west", "east"), seal=True, reveal=True, door=True), start, abyss)
    for rid, pos in relics.items():
        expect(seen, "古代記録 " + rid, pos)
    expect(seen, "石板 観測所の壁", tablets["観測所の壁"])
    expect(seen, "石板 観測所の壁（2）", tablets["観測所の壁2"])
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("15階：問題なし")


if __name__ == "__main__":
    main()
