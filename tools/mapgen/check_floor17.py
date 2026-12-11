"""塔の17階（build_floor17.py が組み立てる設計データ）を確かめる（12月6日【補完】）。

使い方: python3 tools/mapgen/check_floor17.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。ただし奈落の高さ abyss_y より下へ落ちたら、
道ではなく「戻される」とみなす。柵・塀・板ガラス・鉄格子は越えられない。記憶の花・咲いた花・守りの花は通り抜けられる）
  1. 門がみな閉じている：入口から、降り口の休み処・石板（庭の入口の碑・記憶の花の手引き）・はじめの門の水盤に届く。噴水の広場へは
     行けない（はじめのつぼみの門の扉）
  2. はじめの門だけ開く：噴水の広場・古い人々の花畑・蝶の温室・藤棚の奥の東屋（生け垣の陰の細い道）・花畑と温室と花壇の門の水盤へ
     行ける。庭師の道具小屋・温室の奥・思い出の花壇へは行けない
  3. 小さな門が4つとも開く：庭師の道具小屋（庭師のメモ）・温室の奥・思い出の花壇・管理者の東屋（NULLの観察記録）・白い花の野・
     棘の小道と北の空き地・大つぼみの門前（中継の灯・選ぶ宝箱・大つぼみの門の水盤）へ行ける。宝箱・中継の灯・休み処・石板・
     古代記録・名のある魔物・湧く所・追跡と防衛の所・記憶の花（右クリックで手が届く）に、みな届く。円庭へは行けない
  4. 大つぼみの門も開く（封印は閉じたまま）：円庭へは行けない（封印）
  5. 封印も開く：円庭のまん中・ボスの出る所・出口の円・次の階への円・守りの花6本のまわり（剪定の円の中に立てる）へ行ける
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor17 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "cobweb", "white_carpet", "string", "white_banner", "amemaru:memory_flower",
            "amemaru:bloom_flower", "amemaru:guard_flower", "pink_petals", "dead_bush", "rose_bush", "hanging_roots", "cave_vines",
            "poppy", "dandelion", "cornflower", "allium", "azure_bluet", "oxeye_daisy", "pink_tulip", "orange_tulip", "red_tulip",
            "white_tulip", "lily_of_the_valley", "blue_orchid", "azalea", "flowering_azalea"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "campfire", "soul_campfire", "lightning_rod", "amemaru:bud_door",
           "amemaru:garden_basin", "amemaru:garden_record", "water", "white_stained_glass", "glass", "potted_flowering_azalea_bush"}


def tables(f):
    passable = np.zeros(len(f.states), dtype=bool)
    standable = np.zeros(len(f.states), dtype=bool)
    for i, st in enumerate(f.states):
        if st is None or st[0] in PASSABLE:
            passable[i] = True
        elif st[0] not in BLOCKED and not st[0].endswith(BLOCKED_SUFFIX):
            standable[i] = True
    return passable, standable


def volume(f, data, gates=(), seal=False):
    v = f.v.copy()
    for g in data["garden"]["gates"]:
        if g["id"] in gates:
            x0, y0, z0, x1, y1, z1 = g["door"]["box"]
            v[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = 0
    if seal:
        for (x, y, z) in f.seal_cells:
            v[x, y, z] = 0
    return v


def stand_mask(f, v):
    passable, standable = tables(f)
    p = passable[v]
    s = standable[v]
    below = np.zeros_like(p)
    below[:, 1:, :] = s[:, :-1, :]
    head = np.zeros_like(p)
    head[:, :-1, :] = p[:, 1:, :]
    return p & head & below, p


def bfs(stand, p, seeds, abyss):
    seen = np.zeros_like(stand)
    q = deque()
    for s in seeds:
        if stand[s] and not seen[s]:
            seen[s] = True
            q.append(s)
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
                if stand[nx, yy, nz] and yy >= abyss:
                    nxt = (nx, yy, nz)
            if nxt is not None and not seen[nxt]:
                seen[nxt] = True
                q.append(nxt)
    return seen


def reach(f, data, v, start):
    stand, p = stand_mask(f, v)
    if not stand[start]:
        raise SystemExit("入口に立てない：" + str(start))
    return bfs(stand, p, [start], data["abyss_y"])


def near(seen, pos, radius=2.2, dy=2):
    x, y, z = (int(math.floor(c)) for c in pos)
    r = int(math.ceil(radius))
    return bool(seen[max(0, x - r):x + r + 1, max(0, y - dy):y + dy + 1, max(0, z - r):z + r + 1].any())


def touchable(seen, pos):
    """右クリックで手が届くか（目から 4.5 まで）。"""
    bx, by, bz = pos
    best = None
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            for dy in range(-2, 2):
                x, y, z = bx + dx, by + dy, bz + dz
                if 0 <= x < B.SIZE and 0 <= z < B.SIZE and 0 < y < B.HEIGHT and seen[x, y, z]:
                    eye = (x + 0.5, y + 1.62, z + 0.5)
                    d = math.dist(eye, (bx + 0.5, by + 0.5, bz + 0.5))
                    best = d if best is None else min(best, d)
    return best is not None and best <= 4.5


def main():
    f = B.build()
    data = B.floor_json(f)
    ex, ez = B.ENTRY
    start = (ex, B.G + 1, ez - 8)
    garden = data["garden"]
    gates = {g["id"]: g for g in garden["gates"]}
    small = ("first", "west", "east", "north")
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    route = data["route"]
    tablets = {t["title"]: t["pos"] for t in route["tablets"]}
    relics = {r["id"]: r["pos"] for r in data["relics"]}
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    arena = [B.ARENA[0], B.G + 1, B.ARENA[1]]
    hub = [B.HUB[0], B.G + 1, B.HUB[1] + 14]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    # 1. 門がみな閉じている
    seen = reach(f, data, volume(f, data), start)
    expect(seen, "休み処 降り口", route["rest_spots"][0]["pos"], radius=4)
    for title in ("庭の入口の碑", "記憶の花の手引き"):
        expect(seen, "石板 " + title, tablets[title])
    expect(seen, "はじめの門の水盤", gates["first"]["basin"])
    expect(seen, "（まだ）噴水の広場", hub, want=False, radius=6)
    # 2. はじめの門だけ開く
    seen = reach(f, data, volume(f, data, gates=("first",)), start)
    expect(seen, "噴水の広場", hub, radius=6)
    expect(seen, "噴水の灯", waypoints["hub"])
    for gid in ("west", "east", "north"):
        expect(seen, gid + " の門の水盤", gates[gid]["basin"])
    for title in ("花畑の書きつけ", "温室の札", "藤棚の書きつけ", "噴水の銘"):
        expect(seen, "石板 " + title, tablets[title])
    expect(seen, "（まだ）庭師のメモ", relics["gardener"], want=False)
    expect(seen, "（まだ）温室の奥", guardians["great_moth"], want=False, dy=5)
    expect(seen, "（まだ）花壇の灯", waypoints["bed"], want=False)
    # 3. 小さな門が4つとも開く
    seen = reach(f, data, volume(f, data, gates=small), start)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for title, pos in tablets.items():
        expect(seen, "石板 " + title, pos)
    for rid, pos in relics.items():
        if not touchable(seen, pos):
            problems.append("古代記録に手が届かない：" + rid + " " + str(pos))
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=5)
    for c in data["chests"]:
        expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    for zn in data["spawns"]:
        centers = [zn["center"]] + [d["center"] for d in zn.get("daily", []) if "center" in d]
        for c in centers:
            expect(seen, "湧く所 " + zn["id"], c, radius=zn["radius"] * 0.7, dy=6)
    expect(seen, "防衛の台", route["defenses"][0]["altar"], radius=8)
    for sp in route["defenses"][0]["spawns"]:
        expect(seen, "防衛の敵の出る所", sp, radius=1.0, dy=1)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡の出る所", sp, radius=2.0, dy=4)
    expect(seen, "追跡の逃げこむ所", route["chases"][0]["den"], radius=2.0, dy=3)
    for fl in garden["flowers"]:
        if not touchable(seen, fl["pos"]):
            problems.append("記憶の花に手が届かない：" + fl["kind"] + " " + str(fl["pos"]))
    for g in garden["gates"]:
        if not touchable(seen, g["basin"]):
            problems.append("門の水盤に手が届かない：" + g["id"] + " " + str(g["basin"]))
        if g["blooms"] and len(g["blooms"]) < min(8, g["need"]):
            problems.append("咲いた花の並ぶ所が少ない：" + g["id"] + " " + str(len(g["blooms"])))
    if garden.get("noa"):
        expect(seen, "思い出の花壇のノアの立つ所", garden["noa"][:3])
    expect(seen, "（まだ）円庭", arena, want=False, radius=8)
    # 4. 大つぼみの門も開く（封印は閉じたまま）
    seen = reach(f, data, volume(f, data, gates=small + ("great",)), start)
    expect(seen, "（まだ）円庭", arena, want=False, radius=8)
    # 5. 封印も開く
    seen = reach(f, data, volume(f, data, gates=small + ("great",), seal=True), start)
    expect(seen, "円庭のまん中", arena, radius=6)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    for k, p in enumerate(data["boss_marks"]["flowers"]):
        expect(seen, "守りの花 %d のそば" % k, p, radius=3.0, dy=1)
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("17階：問題なし（記憶の花 %d・門 %d・宝箱 %d）" % (len(garden["flowers"]), len(garden["gates"]), len(data["chests"])))


if __name__ == "__main__":
    main()
