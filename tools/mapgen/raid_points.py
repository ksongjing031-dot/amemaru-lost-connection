"""街の襲撃（Phase 8。Phase 0-A 15章「街の襲撃イベント」）で使う、コネリアの街の場所を書き出す（11月30日【補完】）。

check_city.py と同じく、街並みと11の施設を地図を組むときの位置に並べた街（育ったあとの形）から、次を探して
data/amemaru/amemaru/raid_city/conelia.json に書く。座標は中央広場の真ん中（大結晶の場所。道のブロックの高さ）からの位置。

  - 結晶灯（古代の結晶灯：磨いた閃緑岩の台・石英の柱3段・シーランタンの頭）：頭の場所と、そばの「湧く所」
    （灯が消えていると、ロストの軍勢がそこから入り込む。灯のそばの、立てる道か広場のマス）
  - 結界の柱（8本。build_city.py の barrier_pillars）：真ん中と、敵が柱を叩く所（いちばん近い道のマス）
  - 前線の箱（5つ）と、補給所（中央広場）：箱を置く空いたマス（足もとが固く、上が2マスあいている）
  - 外の軍勢が現れる所（北門の外の塔前広場の北のはし）
  - 道のつながり（敵が歩く道筋）：大通り・環状路・広場の要の点と、まっすぐ歩いて行ける点どうしのつながり

使い方:
  python3 tools/mapgen/raid_points.py            # 書き出して、数を見せる
  python3 tools/mapgen/raid_points.py --check    # 書き出さずに、今のファイルと同じかだけを見る
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import check_city as cc  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(HERE))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "amemaru", "amemaru", "raid_city", "conelia.json")

# 結界の柱（8本。Phase 0-A 15章「柱は街の8本で、環状路の角と交差点に立つ」）。名前は、HUD と知らせに出す。
# 11月30日【補完】：ねらいの場所が施設の足もとにあたって建っていなかった5本は、build_city.py がそばの空き地に建てる
# （PILLAR_FALLBACK。それまで建っていたのは北西・北東・南東の3本）
PILLARS = [
    ("nw", "北西の柱", (-62, -62)), ("ne", "北東の柱", (62, -62)), ("se", "南東の柱", (62, 62)),
    ("sw", "南西の柱", (-61, 68)),      # ねらい (-62, 62) は釣り堀
    ("n", "北の柱", (-8, -62)),         # ねらい (8, -62) はギルドの前庭。塔の道の西の空き地へ
    ("e", "東の柱", (51, 8)),           # ねらい (62, 8) は防具工房。環状路の内がわの空き地へ
    ("s", "南の柱", (-20, 50)),         # ねらい (-8, 62) は商店街。環状路の内がわの空き地へ
    ("w", "西の柱", (-62, -24)),        # ねらい (-62, -8) は教会前広場。広場の北の空き地へ
]
PILLAR_HEAD_Y = 8

# 道の要の点（世界の x, z。高さは、そこで立てるマスを探す）。大通りの真ん中・交差点・環状路の角・広場の入口
NODES = {
    # 中央広場（大結晶を叩く所は、台のまわり）
    "crystal_n": (0, -12), "crystal_e": (12, 0), "crystal_s": (0, 12), "crystal_w": (-12, 0),
    "plaza_n": (0, -24), "plaza_e": (24, 0), "plaza_s": (0, 24), "plaza_w": (-24, 0),
    # 塔の道（北）・北門・塔前広場
    "north_1": (0, -40), "north_x": (0, -56), "north_2": (0, -76), "north_3": (0, -96), "north_gate": (0, -110),
    "tower_1": (0, -122), "tower_2": (0, -132), "tower_3": (0, -142),
    # 工房通り（東）
    "east_1": (40, 0), "east_x": (56, 0), "east_2": (76, 0), "east_3": (96, 0),
    # 市場通り（南）
    "south_1": (0, 40), "south_x": (0, 56), "south_2": (0, 76), "south_3": (0, 96),
    # 祈りの道（西）と教会前広場
    "west_1": (-40, 0), "west_x": (-56, 0), "church": (-66, 0),
    # 環状路（角と、辺の真ん中）
    "ring_nw": (-56, -56), "ring_ne": (56, -56), "ring_se": (56, 56), "ring_sw": (-56, 56),
    "ring_n_w": (-28, -56), "ring_n_e": (28, -56), "ring_e_n": (56, -28), "ring_e_s": (56, 28),
    "ring_s_e": (28, 56), "ring_s_w": (-28, 56), "ring_w_s": (-56, 28), "ring_w_n": (-56, -28),
}
# つながり（どちら向きにも歩ける）。まっすぐ歩いて行けるかを、あとで確かめる
EDGES = [
    ("crystal_n", "plaza_n"), ("crystal_e", "plaza_e"), ("crystal_s", "plaza_s"), ("crystal_w", "plaza_w"),
    ("crystal_n", "crystal_e"), ("crystal_e", "crystal_s"), ("crystal_s", "crystal_w"), ("crystal_w", "crystal_n"),
    ("plaza_n", "north_1"), ("north_1", "north_x"), ("north_x", "north_2"), ("north_2", "north_3"), ("north_3", "north_gate"),
    ("north_gate", "tower_1"), ("tower_1", "tower_2"), ("tower_2", "tower_3"),
    ("plaza_e", "east_1"), ("east_1", "east_x"), ("east_x", "east_2"), ("east_2", "east_3"),
    ("plaza_s", "south_1"), ("south_1", "south_x"), ("south_x", "south_2"), ("south_2", "south_3"),
    ("plaza_w", "west_1"), ("west_1", "west_x"), ("west_x", "church"),
    ("north_x", "ring_n_w"), ("ring_n_w", "ring_nw"), ("north_x", "ring_n_e"), ("ring_n_e", "ring_ne"),
    ("ring_ne", "ring_e_n"), ("ring_e_n", "east_x"), ("east_x", "ring_e_s"), ("ring_e_s", "ring_se"),
    ("ring_se", "ring_s_e"), ("ring_s_e", "south_x"), ("south_x", "ring_s_w"), ("ring_s_w", "ring_sw"),
    ("ring_sw", "ring_w_s"), ("ring_w_s", "west_x"), ("west_x", "ring_w_n"), ("ring_w_n", "ring_nw"),
]
# 前線の箱（回復薬を運んで入れる所）と、補給所（荷を受け取る所）。ねらいの場所のそばの、空いたマスを探す
BOXES = [
    ("tower", "塔前広場の箱", (9, -121), True),          # 北門の外（城壁の外の前線。塔前広場は施設の中）
    ("north", "北の交差点の箱", (-8, -68), False),       # 塔の道と環状路の交差点（北の柱の北）
    ("east", "東の交差点の箱", (60, -6), False),
    ("south", "南の交差点の箱", (7, 61), False),
    ("west", "西の交差点の箱", (-52, 6), False),
]
DEPOT = ("depot", "ギルドの補給所", (4, 15), False)
# 外の軍勢が現れる所（塔前広場の北のはし。塔の門の前）
OUTSIDE_Z = (-147, -138)
OUTSIDE_X = (-18, 18)


def stand_y(city, x, z, y_from=-2, y_to=5):
    """(x, z) で立てるマスの高さ（低い方から。なければ None）"""
    for y in range(y_from, y_to + 1):
        if cc.stand(city, x, y, z):
            return y
    return None


def near_stand(city, x, z, r_min, r_max, prefer_road=True, avoid=()):
    """(x, z) から r_min〜r_max の、立てるマス（道・広場を先に。近い順）"""
    best = None
    for dx in range(-r_max, r_max + 1):
        for dz in range(-r_max, r_max + 1):
            d = math.hypot(dx, dz)
            if d < r_min or d > r_max:
                continue
            px, pz = x + dx, z + dz
            if (px, pz) in avoid:
                continue
            y = stand_y(city, px, pz)
            if y is None:
                continue
            road = cc.road_at(px, pz) is not None
            key = (0 if (road or not prefer_road) else 1, d, abs(dx) + abs(dz))
            if best is None or key < best[0]:
                best = (key, (px, y, pz))
    return None if best is None else best[1]


def box_spot(city, x, z, r_max=4, taken=(), facility_ok=False, keep_away=()):
    """箱を置けるマス：足もとが固く、そのマスと上のマスがあいている。道の真ん中（⑤）は避ける。施設の中（塔前広場のほか）と、
    段の上（足もとが道の高さでない所）は避ける"""
    best = None
    for dx in range(-r_max, r_max + 1):
        for dz in range(-r_max, r_max + 1):
            px, pz = x + dx, z + dz
            if cc.center_at(px, pz) is not None or (px, pz) in taken:
                continue
            if any(math.hypot(px - kx, pz - kz) < 4.5 for kx, kz in keep_away):
                continue
            y = stand_y(city, px, pz)
            if y is None or not cc.free(city, px, y + 2, pz):
                continue
            if not facility_ok and (y != 1 or not (city.owner.get((px, y - 1, pz)) or "").startswith("town/")):
                continue
            # 箱のまわりに、立って触れる所があるか
            if sum(1 for ex, ez in ((1, 0), (-1, 0), (0, 1), (0, -1)) if stand_y(city, px + ex, pz + ez) is not None) < 2:
                continue
            key = (math.hypot(dx, dz), abs(dx) + abs(dz))
            if best is None or key < best[0]:
                best = (key, (px, y, pz))
    return None if best is None else best[1]


def line_ok(city, a, b):
    """a から b へ、まっすぐ（1マスずつ）立てるマスが続いているか（高さの差は1まで）"""
    (ax, ay, az), (bx, by, bz) = a, b
    n = max(abs(bx - ax), abs(bz - az))
    prev = ay
    for i in range(1, n + 1):
        x = round(ax + (bx - ax) * i / n)
        z = round(az + (bz - az) * i / n)
        y = None
        for dy in (0, 1, -1, 2, -2):
            if cc.stand(city, x, prev + dy, z):
                y = prev + dy
                break
        if y is None:
            return False
        prev = y
    return True


def walk_route(city, start, nodes, reach=40):
    """start から、歩いて（跳ばずに）いちばん近い道の点へ。曲がり角だけを残した道筋（start と点は含めない）と、点の名前"""
    x, y, z = start
    bounds = ((x - reach, x + reach), (y - 6, y + 10), (z - reach, z + reach))
    seen, via = cc.walk(city, [tuple(start)], bounds)
    best = None
    for key, n in nodes.items():
        n = tuple(n)
        if n not in seen:
            continue
        # 道のりの長さ
        steps, p = 0, n
        while p != tuple(start):
            p = via[p]
            steps += 1
        if best is None or steps < best[0]:
            best = (steps, key, n)
    if best is None:
        return None, None
    path = [best[2]]
    while path[-1] != tuple(start):
        path.append(via[path[-1]])
    path.reverse()     # start → 点
    # まっすぐ歩ける所は飛ばして、曲がり角だけを残す
    out = []
    i = 0
    while i < len(path) - 1:
        j = len(path) - 1
        while j > i + 1 and not line_ok(city, path[i], path[j]):
            j -= 1
        if j < len(path) - 1:
            out.append(list(path[j]))
        i = j
    return out, best[1]


def main():
    city = cc.City("grown", town=True)
    out = {"_comment": "街の襲撃（Phase 0-A 15章）で使う、コネリアの街の場所。tools/mapgen/raid_points.py が書き出す（手で直さない）。"
                       "座標は中央広場の真ん中（大結晶の場所。道のブロックの高さ）から。y は足もと（道のブロックの上が 1）",
           "crystal": {"x": 0, "y": 9, "z": 0, "reach": 10.0}}
    # ---- 道の要の点
    nodes = {}
    for key, (x, z) in NODES.items():
        y = stand_y(city, x, z)
        if y is None:
            p = near_stand(city, x, z, 0, 3, prefer_road=True)
            if p is None:
                raise SystemExit("道の点 %s (%d, %d) のそばに立てる所がない" % (key, x, z))
            x, y, z = p
        nodes[key] = (x, y, z)
    edges = []
    for a, b in EDGES:
        if not line_ok(city, nodes[a], nodes[b]):
            raise SystemExit("道のつながり %s → %s をまっすぐ歩けない" % (a, b))
        edges.append([a, b])
    # ---- 結晶灯（点いている頭）
    kinds = cc.lamp_kinds(city)
    bases = sorted(set(kinds.get("古代の結晶灯（点）", [])))
    lamps = []
    used_spawn = set()
    for (x, y, z) in bases:
        spawn = near_stand(city, x, z, 2, 5, prefer_road=True, avoid=used_spawn)
        if spawn is None:
            continue
        used_spawn.add((spawn[0], spawn[2]))
        # いちばん近い、まっすぐ歩いて行ける道の点
        best = None
        for key, n in nodes.items():
            d = math.hypot(n[0] - spawn[0], n[2] - spawn[2])
            if d <= 40 and (best is None or d < best[0]) and line_ok(city, spawn, n):
                best = (d, key)
        route = []
        if best is None:
            route, key = walk_route(city, spawn, nodes)
            if key is None:
                print("  道の点へ行けない結晶灯（使わない）:", (x, y, z))
                continue
            best = (0, key)
        lamps.append({"head": [x, y + 4, z], "spawn": list(spawn), "node": best[1], "route": route,
                      "area": cc.road_at(x, z) or city.fac_of.get(city.owner.get((x, y, z)), "") or ""})
    # ---- 結界の柱
    pillars = []
    for key, name, (x, z) in PILLARS:
        if city.name(x, PILLAR_HEAD_Y, z) != "sea_lantern":
            raise SystemExit("柱 %s (%d, %d) が建っていない（%s）。build_city.py で街並みを作り直す" % (key, x, z, city.name(x, PILLAR_HEAD_Y, z)))
        # 敵が柱を叩く所：柱のそばの、いちばん近い道のマス（角の柱は、環状路の角のはし）
        hit = near_stand(city, x, z, 2, 6, prefer_road=True)
        best = None
        for nk, n in nodes.items():
            d = math.hypot(n[0] - hit[0], n[2] - hit[2])
            if d <= 30 and (best is None or d < best[0]) and line_ok(city, hit, n):
                best = (d, nk)
        route = []
        if best is None:
            # 道の点から柱を叩く所までの道筋（点 → 叩く所。曲がり角）
            route, nk = walk_route(city, hit, nodes)
            if nk is None:
                raise SystemExit("柱 %s を叩く所 %s から、道の点へ歩けない" % (key, hit))
            route.reverse()
            best = (0, nk)
        pillars.append({"id": key, "name": name, "x": x, "z": z, "head_y": PILLAR_HEAD_Y, "hit": list(hit), "node": best[1],
                        "route": route})
    # ---- 前線の箱と補給所
    taken = set()
    boxes = []
    for key, name, (x, z), facility_ok in BOXES + [DEPOT]:
        p = box_spot(city, x, z, taken=taken, facility_ok=facility_ok, keep_away=[(q[2][0], q[2][1]) for q in PILLARS])
        if p is None:
            raise SystemExit("箱 %s を置けるマスがない" % key)
        taken.add((p[0], p[2]))
        boxes.append({"id": key, "name": name, "pos": list(p), "depot": key == "depot"})
    # ---- 外の軍勢が現れる所（塔前広場の北のはし。4つおき）
    outside = []
    for x in range(OUTSIDE_X[0], OUTSIDE_X[1] + 1, 6):
        for z in range(OUTSIDE_Z[0], OUTSIDE_Z[1] + 1, 4):
            y = stand_y(city, x, z, -2, 6)
            if y is not None and line_ok(city, (x, y, z), nodes["tower_3"]):
                outside.append([x, y, z])
    if len(outside) < 4:
        raise SystemExit("外の軍勢が現れる所が少ない（%d）" % len(outside))
    out["nodes"] = {k: list(v) for k, v in nodes.items()}
    out["edges"] = edges
    out["pillars"] = pillars
    out["lamps"] = lamps
    out["boxes"] = boxes
    out["outside"] = outside
    out["plaza_barrier"] = {"min_x": -23, "max_x": 23, "min_z": -147, "max_z": -116}
    text = json.dumps(out, ensure_ascii=False, indent=2) + "\n"
    if "--check" in sys.argv:
        with open(OUT, encoding="utf-8") as f:
            same = f.read() == text
        print("同じ" if same else "ちがう")
        raise SystemExit(0 if same else 1)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(text)
    areas = {}
    for lamp in lamps:
        areas[lamp["area"]] = areas.get(lamp["area"], 0) + 1
    print("道の点:", len(nodes), "つながり:", len(edges), "結晶灯:", len(lamps), "/", len(bases), areas)
    print("柱:", [(p["id"], p["hit"], p["node"]) for p in pillars])
    print("箱:", [(b["id"], b["pos"]) for b in boxes])
    print("外の軍勢:", len(outside), outside[:6])
    print("書きました:", OUT)


if __name__ == "__main__":
    main()
