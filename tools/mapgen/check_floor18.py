"""塔の18階（build_floor18.py が組み立てる設計データ）を確かめる（12月7日【補完】）。

使い方: python3 tools/mapgen/check_floor18.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。ただし奈落の高さ abyss_y より下へ落ちたら、
道ではなく「戻される」とみなす。柵・塀・板ガラス・鉄格子は越えられない。天秤の紋・天秤の皿は踏める）
  1. 扉がみな閉じている：入口から、降り口の休み処・石板・列柱の参道・創設者の広間（誓いの碑の欠片をはめる所4つに手が届く・
     創設者たちの誓いの台）・天秤の前室・静寂の聖堂（欠片「傷つくことを、」の祠）・祈りの小部屋・誓約の石像の間（欠片「我らは」）・
     光喰いの地下堂（欠片「つながる。」）へ行ける。逆さの回廊の床の切れ目は、歩いては渡れない。奥の回廊へは行けない（至聖所の扉）
  2. 逆さの回廊を渡り（床の切れ目を天井を歩いて越えたものとする）、天秤の扉が開く：封じられた書庫（最終断絶の計画書・欠片
     「知りながら」・書庫の灯）へ行ける。天秤の紋：床の紋の上は天井がある（天井へ落ちたとき、ぶつかる所がある）・天井の紋の下は
     床がある（床へ戻ったとき、立てる所がある）。天秤の扉の床の皿に立てる
  3. 至聖所の扉も開く：奥の回廊・至聖所の前庭（中継の灯・選ぶ宝箱）へ行ける。宝箱・中継の灯・休み処・石板・名のある魔物・湧く所・
     追跡と防衛の所に、みな届く。問いの間へは行けない（封印）
  4. 封印も開く：問いの間のまん中・ボスの出る所・出口の円・次の階への円・天秤の皿（東西）・答えの円（南北）へ行ける
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor18 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "cobweb", "white_carpet", "string", "white_wall_banner",
            "amemaru:gravity_glyph", "amemaru:balance_plate", "tripwire_hook", "candle"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "campfire", "soul_campfire", "lightning_rod", "amemaru:sanctum_door",
           "amemaru:oath_shrine", "amemaru:oath_slot", "amemaru:sanctum_record", "water", "white_stained_glass", "glass", "lectern"}


def tables(f):
    passable = np.zeros(len(f.states), dtype=bool)
    standable = np.zeros(len(f.states), dtype=bool)
    for i, st in enumerate(f.states):
        if st is None or st[0] in PASSABLE:
            passable[i] = True
        elif st[0] not in BLOCKED and not st[0].endswith(BLOCKED_SUFFIX):
            standable[i] = True
    return passable, standable


def volume(f, data, crossed=False, balance=False, door=False, seal=False):
    v = f.v.copy()
    s = data["sanctum"]
    if crossed:
        # 床の切れ目を、天井を歩いて越えたものとする（床があることにする）
        stone = f.idx(B.block("smooth_quartz"))
        for zone in s["gravity"]["zones"]:
            x0, _, z0, x1, _, z1 = zone["box"]
            sub = v[x0:x1 + 1, zone["floor_y"], z0:z1 + 1]
            sub[sub == 0] = stone
    boxes = []
    if balance:
        boxes += [b["door"]["box"] for b in s["balances"]]
    if door:
        boxes.append(s["door"]["box"])
    for x0, y0, z0, x1, y1, z1 in boxes:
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
            for dy in range(-4, 2):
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
    s = data["sanctum"]
    phrases = {p["id"]: p for p in s["phrases"]}
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    route = data["route"]
    tablets = {t["title"]: t["pos"] for t in route["tablets"]}
    relics = {r["id"]: r["pos"] for r in data["relics"]}
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    arena = [B.ARENA[0], B.G + 1, B.ARENA[1]]
    ncor = [432, B.G + 1, 400]
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    def touch(seen, label, pos):
        if not touchable(seen, pos):
            problems.append("手が届かない：" + label + " " + str(pos))

    # 1. 扉がみな閉じている
    seen = reach(f, data, volume(f, data), start)
    expect(seen, "休み処 降り口", route["rest_spots"][0]["pos"], radius=4)
    expect(seen, "休み処 広間", route["rest_spots"][1]["pos"], radius=4)
    expect(seen, "広間の灯", waypoints["hall"])
    for title in ("神殿の入口の碑", "参道の碑", "広間の銘", "創設者の像の銘", "天秤の前室の札", "聖堂の札", "祈りの小部屋の書きつけ",
                  "石像の間の碑", "地下堂の札"):
        expect(seen, "石板 " + title, tablets[title])
    for pid, ph in phrases.items():
        touch(seen, "欠片をはめる所 " + pid, ph["slot"])
    for pid in ("we", "connect", "hurt"):
        touch(seen, "欠片の祠 " + pid, phrases[pid]["shrine"])
    touch(seen, "創設者たちの誓い", relics["founders_oath"])
    expect(seen, "（まだ）書庫", waypoints["archive"], want=False)
    expect(seen, "（まだ）奥の回廊", ncor, want=False, radius=4)
    # 天秤の紋：床の紋の上に天井・天井の紋の下に床
    for g in s["gravity"]["floor_glyphs"]:
        x, y, z = g
        if f.name_at(x, B.GRAV_TOP, z) is None:
            problems.append("床の紋の上に天井がない：" + str(g))
        if f.name_at(x, y, z) != "amemaru:gravity_glyph":
            problems.append("床の紋のブロックがない：" + str(g))
    for g in s["gravity"]["ceiling_glyphs"]:
        x, y, z = g
        if f.name_at(x, B.G, z) is None:
            problems.append("天井の紋の下に床がない：" + str(g))
        if f.name_at(x, y + 1, z) is None:
            problems.append("天井の紋の上に天井がない：" + str(g))
    expect(seen, "回廊・一の戻る所", s["gravity"]["zones"][0]["checkpoint"]["pos"], radius=1.0, dy=1)
    # 2. 逆さの回廊を渡り、天秤の扉が開く
    seen = reach(f, data, volume(f, data, crossed=True), start)
    for zone in s["gravity"]["zones"]:
        expect(seen, "回廊の戻る所 " + zone["id"], zone["checkpoint"]["pos"], radius=1.0, dy=1)
    for b in s["balances"]:
        expect(seen, "天秤の床の皿 " + b["id"], b["floor"], radius=1.0, dy=1)
        x, y, z = b["ceiling"]
        if f.name_at(x, y + 1, z) is None or f.name_at(x, B.G, z) is None:
            problems.append("天井の皿の上に天井・下に床がない：" + str(b["ceiling"]))
    expect(seen, "（まだ）書庫", waypoints["archive"], want=False)
    seen = reach(f, data, volume(f, data, crossed=True, balance=True), start)
    expect(seen, "書庫の灯", waypoints["archive"])
    touch(seen, "最終断絶の計画書", relics["final_severance"])
    touch(seen, "欠片の祠 knowing", phrases["knowing"]["shrine"])
    expect(seen, "（まだ）奥の回廊", ncor, want=False, radius=4)
    # 3. 至聖所の扉も開く
    seen = reach(f, data, volume(f, data, crossed=True, balance=True, door=True), start)
    expect(seen, "奥の回廊", ncor, radius=4)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for title, pos in tablets.items():
        expect(seen, "石板 " + title, pos)
    for rid, pos in relics.items():
        touch(seen, "古代記録 " + rid, pos)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=5)
    for c in data["chests"]:
        expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], dy=4)
    for zn in data["spawns"]:
        centers = [zn["center"]] + [d["center"] for d in zn.get("daily", []) if "center" in d]
        for c in centers:
            expect(seen, "湧く所 " + zn["id"], c, radius=max(1.0, zn["radius"] * 0.7), dy=6)
    expect(seen, "防衛の台", route["defenses"][0]["altar"], radius=8)
    for sp in route["defenses"][0]["spawns"]:
        expect(seen, "防衛の敵の出る所", sp, radius=1.0, dy=1)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡の出る所", sp, radius=2.0, dy=4)
    expect(seen, "追跡の逃げこむ所", route["chases"][0]["den"], radius=2.0, dy=3)
    if s.get("noa"):
        expect(seen, "誓いの間のノアの立つ所", s["noa"][:3])
    expect(seen, "（まだ）問いの間", arena, want=False, radius=8)
    # 4. 封印も開く
    seen = reach(f, data, volume(f, data, crossed=True, balance=True, door=True, seal=True), start)
    expect(seen, "問いの間のまん中", arena, radius=6)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    for key in ("pans", "answers"):
        for k, p in enumerate(data["boss_marks"][key]):
            expect(seen, "%s %d" % (key, k), p, radius=3.0, dy=1)
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("18階：問題なし（欠片 %d・紋 %d+%d・宝箱 %d）" % (len(phrases), len(s["gravity"]["floor_glyphs"]),
                                                    len(s["gravity"]["ceiling_glyphs"]), len(data["chests"])))


if __name__ == "__main__":
    main()
