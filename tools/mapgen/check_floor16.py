"""塔の16階（build_floor16.py が組み立てる設計データ）を確かめる（12月6日【補完】）。

使い方: python3 tools/mapgen/check_floor16.py

確かめること（ゲームに近い歩き方：1段は跳んで上がれる・2段は上がれない・下りは何段でも。ただし奈落の高さ abyss_y より下へ落ちたら、
道ではなく「戻される」とみなす。柵・塀・板ガラス・鉄格子は越えられない）。風は、片道のつながりとみなす（先駆けの風：箱の中へ入れれば、
押す向きの先の端のそばへ。上昇気流：箱の中へ入れれば、箱の上のほうのまわりへ）
  1. 橋も風もない：入口から、降り口の休み処・石板（降り口の碑・光の橋の手引き）・はじめの光の橋の南の台・先駆けの風の口に届く。
     風見の島・その先へは行けない（裂け目は跳び越えられない）
  2. 風だけ：どの光の橋も、両はしの台へ届く（先駆けの風で、向こう岸へひとりが渡れる）。行き止まり（古い管理室・雲鯨の母の淵）から、
     帰りの風で戻れる。隠れた岩棚（上昇気流の上）へ届く
  3. 橋だけ（風なし）：橋をすべて架けると、風見の島・風の谷・古い管理室・雲鯨の浅瀬と淵・大裂け目の中継の岩・天翼兵の宿営・白い空・
     縁の見張り台・風切りの回廊・天門前の広場へ歩いて行ける（橋の床が、両はしのたもとにつながっている）。隠れた岩棚へは行けない。
     天門の向こう（止まり木）へは行けない
  4. 天門が開く（封印は閉じたまま）：天門の前の鍵穴に手が届く（目から4.5まで）。止まり木へは行けない（封印）
  5. 封印も開く：止まり木のまん中・ボスの出る所・出口の円・次の階への円へ行ける
"""
import math
import os
import sys
from collections import deque

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor16 as B  # noqa: E402

PASSABLE = {"light", "spruce_sign", "spruce_wall_sign", "cobweb", "white_carpet", "string", "white_banner"}
BLOCKED_SUFFIX = ("_wall", "_fence", "_pane", "_bed")
BLOCKED = {"chain", "iron_bars", "end_rod", "lantern", "soul_lantern", "amemaru:tower_chest", "amemaru:floor_seal",
           "amemaru:waypoint", "amemaru:travel_stone", "campfire", "soul_campfire", "lightning_rod", "lodestone",
           "amemaru:heaven_keyhole", "amemaru:record_console", "light_blue_stained_glass", "white_stained_glass", "tinted_glass"}


def tables(f):
    passable = np.zeros(len(f.states), dtype=bool)
    standable = np.zeros(len(f.states), dtype=bool)
    for i, st in enumerate(f.states):
        if st is None or st[0] in PASSABLE:
            passable[i] = True
        elif st[0] not in BLOCKED and not st[0].endswith(BLOCKED_SUFFIX):
            standable[i] = True
    return passable, standable


def volume(f, data, bridges=(), gate=False, seal=False):
    v = f.v.copy()
    deck = f.idx(B.block("amemaru:light_bridge"))
    for b in data["sky"]["bridges"]:
        if b["id"] in bridges:
            for (x0, y0, z0, x1, y1, z1) in b["deck"]:
                v[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1] = deck
    if gate:
        x0, y0, z0, x1, y1, z1 = data["sky"]["gate"]["door"]["box"]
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


def bfs(stand, p, seeds, abyss, seen=None):
    if seen is None:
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


def wind_targets(stand, w):
    """風が運ぶ先の、立てるマス（先駆けの風：押す向きの先の端のそば。上昇気流：箱の上のほうのまわり）"""
    x0, y0, z0, x1, y1, z1 = w["box"]
    px, py, pz = w["push"]
    out = []
    if w["kind"] == "updraft":
        xa, xb = x0 - 5, x1 + 5
        za, zb = z0 - 5, z1 + 5
        ya, yb = y0 + 3, y1 + 2
    else:
        if abs(pz) >= abs(px):
            za, zb = (z0 - 8, z0 + 2) if pz < 0 else (z1 - 2, z1 + 8)
            xa, xb = x0 - 2, x1 + 2
        else:
            xa, xb = (x0 - 8, x0 + 2) if px < 0 else (x1 - 2, x1 + 8)
            za, zb = z0 - 2, z1 + 2
        ya, yb = y0 - 4, y1
    for x in range(max(0, xa), min(B.SIZE, xb + 1)):
        for z in range(max(0, za), min(B.SIZE, zb + 1)):
            for y in range(max(1, ya), min(B.HEIGHT - 2, yb + 1)):
                if stand[x, y, z]:
                    out.append((x, y, z))
    return out


def in_box(seen, w):
    x0, y0, z0, x1, y1, z1 = w["box"]
    return bool(seen[x0:x1 + 1, max(0, y0 - 1):y1 + 1, z0:z1 + 1].any())


def reach(f, data, v, start, winds):
    stand, p = stand_mask(f, v)
    abyss = data["abyss_y"]
    if not stand[start]:
        raise SystemExit("入口に立てない：" + str(start))
    seen = bfs(stand, p, [start], abyss)
    if not winds:
        return seen
    used = set()
    changed = True
    while changed:
        changed = False
        for w in data["sky"]["winds"]:
            if w["kind"] == "gust" or w["id"] in used or not in_box(seen, w):
                continue
            used.add(w["id"])
            seeds = wind_targets(stand, w)
            if not seeds:
                raise SystemExit("風が運ぶ先に立てる所がない：" + w["id"])
            before = int(seen.sum())
            seen = bfs(stand, p, seeds, abyss, seen)
            changed |= int(seen.sum()) != before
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
    sky = data["sky"]
    bridges = {b["id"]: b for b in sky["bridges"]}
    all_bridges = tuple(bridges)
    waypoints = {w["id"]: w["pos"] for w in data["waypoints"]}
    route = data["route"]
    tablets = {t["title"]: t["pos"] for t in route["tablets"]}
    relics = {r["id"]: r["pos"] for r in data["relics"]}
    guardians = {g["id"]: g["pos"] for g in data["guardians"]}
    arena = [B.ARENA[0], B.G + 1, B.ARENA[1]]
    hub = [B.HUB[0], B.G + 1, B.HUB[1] + 10]
    hidden = list(route["tablets"][[t["title"] for t in route["tablets"]].index("岩棚の書きつけ")]["pos"])
    problems = []

    def expect(seen, label, pos, want=True, radius=2.2, dy=2):
        got = near(seen, pos, radius, dy)
        if got != want:
            problems.append(("届かない" if want else "届いてしまう") + "：" + label + " " + str(pos))

    # 1. 橋も風もない
    seen = reach(f, data, volume(f, data), start, winds=False)
    expect(seen, "休み処 降り口", route["rest_spots"][0]["pos"], radius=4)
    for title in ("降り口の碑", "光の橋の手引き"):
        expect(seen, "石板 " + title, tablets[title])
    expect(seen, "はじめの橋の南の台", bridges["first"]["a"])
    expect(seen, "（まだ）はじめの橋の北の台", bridges["first"]["b"], want=False)
    expect(seen, "（まだ）風見の島", hub, want=False, radius=6)
    # 2. 風だけ
    seen = reach(f, data, volume(f, data), start, winds=True)
    for bid, b in bridges.items():
        expect(seen, bid + " の台 a", b["a"])
        expect(seen, bid + " の台 b", b["b"])
    expect(seen, "隠れた岩棚の書きつけ", hidden)
    expect(seen, "（まだ）止まり木", arena, want=False, radius=8)
    for wid in waypoints:
        expect(seen, "中継の灯 " + wid, waypoints[wid])
    # 3. 橋だけ（風なし）
    seen = reach(f, data, volume(f, data, bridges=all_bridges), start, winds=False)
    for wid, pos in waypoints.items():
        expect(seen, "中継の灯 " + wid, pos)
    for rest in route["rest_spots"]:
        expect(seen, "休み処 " + rest["id"], rest["pos"], radius=4)
    for title, pos in tablets.items():
        expect(seen, "石板 " + title, pos, want=title != "岩棚の書きつけ")
    for rid, pos in relics.items():
        expect(seen, "古代記録 " + rid, pos)
    for gid, pos in guardians.items():
        expect(seen, "守り手 " + gid, pos, dy=5)
    for c in data["chests"]:
        want = abs(c["pos"][1] - B.HIDDEN_Y - 1) > 0
        expect(seen, "宝箱 " + c["loot"] + " " + c.get("guardian", ""), c["pos"], want=want, dy=4)
    for zn in data["spawns"]:
        centers = [zn["center"]] + [d["center"] for d in zn.get("daily", []) if "center" in d]
        for c in centers:
            expect(seen, "湧く所 " + zn["id"], c, radius=zn["radius"] * 0.7, dy=6)
    expect(seen, "防衛の台", route["defenses"][0]["altar"])
    for sp in route["defenses"][0]["spawns"]:
        expect(seen, "防衛の敵の出る所", sp, radius=1.0, dy=1)
    for sp in route["chases"][0]["spots"]:
        expect(seen, "追跡の出る所", sp, radius=1.5, dy=3)
    expect(seen, "追跡の逃げこむ所", route["chases"][0]["den"], radius=2.0, dy=3)
    expect(seen, "（まだ）止まり木", arena, want=False, radius=8)
    for bid, b in bridges.items():
        expect(seen, bid + " の台 a（橋）", b["a"])
        expect(seen, bid + " の台 b（橋）", b["b"])
    # 4. 天門が開く（封印は閉じたまま）
    seen = reach(f, data, volume(f, data, bridges=all_bridges, gate=True), start, winds=True)
    kx, ky, kz = sky["gate"]["keyhole"]
    best = None
    for dx in range(-3, 4):
        for dz in range(1, 5):
            x, z = kx + dx, kz + dz
            if seen[x, B.G + 1, z]:
                eye = (x + 0.5, B.G + 1 + 1.62, z + 0.5)
                d = math.dist(eye, (kx + 0.5, ky + 0.5, kz + 0.5))
                best = d if best is None else min(best, d)
    if best is None or best > 4.5:
        problems.append("天門の鍵穴に手が届かない：%s" % best)
    expect(seen, "（まだ）止まり木", arena, want=False, radius=8)
    # 5. 封印も開く
    seen = reach(f, data, volume(f, data, bridges=all_bridges, gate=True, seal=True), start, winds=True)
    expect(seen, "止まり木のまん中", arena, radius=6)
    br = data["boss_room"]
    expect(seen, "ボスの出る所", br["spawn"]["pos"])
    expect(seen, "出口の円", br["exit"]["center"])
    expect(seen, "次の階への円", br["next"]["center"])
    if problems:
        print("\n".join(problems))
        print("問題", len(problems))
        sys.exit(1)
    print("16階：問題なし")


if __name__ == "__main__":
    main()
