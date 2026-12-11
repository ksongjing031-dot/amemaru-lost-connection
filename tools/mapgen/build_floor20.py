"""塔の20階「世界の中枢」の地形（最終決戦の戦場）を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor20.json）を
書き出す（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その19。第4章「忘却された神域」の終わり）。

Phase 0-A 9章の20階（確定）：虚空に浮かぶリンク・コアの間。戦場は中央と四つの環の足場に分かれる（17章）。敵は白の眷属（波のように
押し寄せる）。ボスは NULL。物語は最終決戦とエンディング。6章のリンク・コア（確定・補完）：直径20ブロックほどの、内側から光る球状の
結晶。表面に古代文字が流れる。12の細い環が、それぞれ違う角度でゆっくり回る（暗い環は灰色、光る環は温かい金色）。最終決戦中は
NULLの白に侵され、表面に「∅」の紋が浮かぶ。17章：四つの環は中枢の中で離れた区画に置く（1か所18人まで）。

使い方:
  python3 tools/mapgen/build_floor20.py                        # Modの structures/map/floor20/ と floors/floor20.json を書き直す
  python3 tools/mapgen/build_floor20.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月7日【補完】。docs/phase8_finale.md）：
  - 576×576、高さ128。虚空に浮かぶ白い足場（白い石英と、ごく薄い金の筋）。床は y40（立つのは 41）。y22（奈落 abyss_y）より下へ
    落ちると、決戦の間は自分の環の足場へ、そうでなければ入口へ戻される
  - まん中（288, 288）：コアの間（半径38の円い足場）。上（y76）にリンク・コアの球（クライアントが描く。半径10）。まわりに、12の環の
    灯台（大陸の12の中継都市。コネリアの灯台だけ、かすかに光る）
  - 四つの環の足場（半径30。まん中から x と z に ±120）：北西＝断絶の環・北東＝忘却の環・南東＝静寂の環・南西＝零化の環。
    足場のまわりに低い環の縁（まん中の方だけ口）。環ごとの仕掛けの印（結び杭・四色の印・鳴らない鐘・力と守りの台。19階の門の間と
    同じ）と、白の眷属が湧く所（奥の縁）・転移で着く所（まん中寄り）
  - 降り口（南。半径18）：戻りの円・旅の石・入口の碑・宝箱（守り手なし）。北へ、コアの間への光の橋（幅7）。コアの間から四つの環へ、
    光の橋（幅5）
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 20
b11.FLOOR = FLOOR          # 11階の部品（旅の石の FloorThing など）を、20階の印で置く
b11.SIZE = 576             # 20階は 576×576
from build_floor11 import (Floor, Rand, block, carve, chest, finalize, return_circle, save_pieces, sign, thing,  # noqa: E402
                           NEXT_DX)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G = b11.G
ABYSS = G - 18             # これより下へ落ちると戻される
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")

R = Rand(2020)
# 降り口の宝箱（決戦の前の支度。守り手はいない）
CHEST_LOOT = "amemaru:chests/floor20_arrival"

# 足場の下（白い結晶の殻。ふちから遠いほど深い）
b11.ROCK = [("calcite", 30), ("smooth_quartz", 18), ("diorite", 14), ("white_terracotta", 12), ("quartz_block", 14),
            ("polished_diorite", 12)]
CORE = [("smooth_quartz", 32), ("quartz_bricks", 18), ("calcite", 18), ("white_concrete", 10), ("polished_diorite", 10),
        ("quartz_block", 12)]
HALO = [("smooth_quartz", 40), ("calcite", 30), ("quartz_bricks", 30)]
LIGHT = [("white_stained_glass", 64), ("light_gray_stained_glass", 18), ("smooth_quartz", 18)]
ARRIVE = [("smooth_quartz", 30), ("quartz_bricks", 24), ("calcite", 22), ("polished_diorite", 24)]
RING_SEVER = [("smooth_quartz", 34), ("quartz_bricks", 24), ("calcite", 22), ("polished_diorite", 12), ("red_terracotta", 8)]
RING_OBLIVION = [("smooth_quartz", 30), ("calcite", 30), ("white_concrete", 18), ("quartz_bricks", 14), ("light_blue_terracotta", 8)]
RING_SILENCE = [("smooth_quartz", 30), ("calcite", 22), ("quartz_bricks", 18), ("packed_ice", 14), ("light_blue_concrete", 8),
                ("polished_diorite", 8)]
RING_NULL = [("smooth_quartz", 30), ("quartz_bricks", 20), ("calcite", 18), ("gray_concrete", 12), ("black_concrete", 8),
             ("polished_diorite", 12)]

S_CORE, S_HALO, S_LIGHT, S_ARRIVE, S_SEVER, S_OBLIVION, S_SILENCE, S_NULL = 121, 122, 123, 124, 125, 126, 127, 128
b11.STYLE_TABLE.update({S_CORE: CORE, S_HALO: HALO, S_LIGHT: LIGHT, S_ARRIVE: ARRIVE, S_SEVER: RING_SEVER,
                        S_OBLIVION: RING_OBLIVION, S_SILENCE: RING_SILENCE, S_NULL: RING_NULL})

C = (288, 288)                       # まん中（コアの間）
CORE_R = 38                          # コアの間の半径
CORE_Y = G + 36                      # リンク・コアの球のまん中（球の半径10。クライアントが描く）
CORE_SPHERE = 10.0
BEACON_R = 27                        # 12の環の灯台の半径
RING_D = 120                         # 環の足場のまん中（まん中から x と z に）
RING_R = 30                          # 環の足場の半径
ARRIVAL = (288, 486)                 # 降り口のまん中
ARRIVAL_R = 18
ENTRY = (288, 496)                   # 戻りの円

# 環（北西・北東・南東・南西）。19階の四門と同じ並び（{@code BattleRoster.GATES}）
RINGS = [
    ("sever", "断絶の環", "amemaru:sever_projection", -1, -1, S_SEVER),
    ("oblivion", "忘却の環", "amemaru:oblivion_projection", 1, -1, S_OBLIVION),
    ("silence", "静寂の環", "amemaru:silence_projection", 1, 1, S_SILENCE),
    ("null", "零化の環", "amemaru:zero_projection", -1, 1, S_NULL),
]
RING_COLORS = {"sever": ("red_concrete", "crimson_planks", "red_stained_glass"),
               "oblivion": ("white_concrete", "light_blue_concrete", "white_stained_glass"),
               "silence": ("light_blue_concrete", "blue_ice", "light_blue_stained_glass"),
               "null": ("black_concrete", "gray_concrete", "gray_stained_glass")}

BEACON_NAMES = ["ヴェスタ", "アルノー", "セレシア", "ドゥーラ", "イルミナ", "カナン", "コネリア", "ソルヴェ", "ミルネア", "ラスト",
                "オルフェ", "ティエラ"]
CONELIA_BEACON = 6                   # 第七中継都市コネリア（いまも灯っている環）

GUIDE_TEXT = ("ここは、世界の中枢。リンク・コアの間。\n"
              "……環の足場は、四つ。断ち切り、忘れさせ、黙らせ、ゼロに戻す。\n"
              "……どの足場にも、ひとりで立つ者は、いなかった。")
CORE_TEXT = ("……十二の環は、十二の街。ひとつの街に、ひとつの環。\n"
             "……糸は、ここで巡り、ここで記される。\n"
             "……いま灯っているのは、ひとつだけ。")


def polar(r, deg, c=C):
    a = math.radians(deg)
    return c[0] + r * math.cos(a), c[1] + r * math.sin(a)


def ipolar(r, deg, c=C):
    x, z = polar(r, deg, c)
    return int(math.floor(x + 0.5)), int(math.floor(z + 0.5))


def slab(mat, kind="bottom"):
    return block(mat + "_slab", type=kind, waterlogged=False)


def stairs(mat, facing, half="bottom"):
    return block(mat + "_stairs", facing=facing, half=half, shape="straight", waterlogged=False)


def wall(mat="diorite_wall"):
    return block(mat, up=True, north="none", south="none", east="none", west="none", waterlogged=False)


def ring_center(sx, sz):
    return C[0] + sx * RING_D, C[1] + sz * RING_D


def toward_center_deg(sx, sz):
    """環の足場のまん中から、コアの間の方への向き（度。東が0・南が90）"""
    return math.degrees(math.atan2(-sz, -sx))


# ================================================================ 2Dの形

def disk(f, cx, cz, r, style, floor=G):
    b11.carve_disk(f, cx, cz, r, floor=floor, ceil=60, style=style)


def strip(f, a, b, hw, style):
    """a から b への、幅 2hw+1 のまっすぐな帯（斜めでもよい）"""
    ax, az = a
    bx, bz = b
    x0, x1 = int(min(ax, bx) - hw - 2), int(max(ax, bx) + hw + 2)
    z0, z1 = int(min(az, bz) - hw - 2), int(max(az, bz) + hw + 2)
    dx, dz = bx - ax, bz - az
    length = math.hypot(dx, dz)
    ux, uz = dx / length, dz / length
    for x in range(max(0, x0), min(SIZE, x1 + 1)):
        for z in range(max(0, z0), min(SIZE, z1 + 1)):
            rx, rz = x + 0.5 - ax, z + 0.5 - az
            along = rx * ux + rz * uz
            side = abs(rx * uz - rz * ux)
            if -0.5 <= along <= length + 0.5 and side <= hw + 0.5:
                f.play[x, z] = True
                f.fh[x, z] = G
                f.ch[x, z] = G + 60
                f.style[x, z] = style


def bridge_ends(sx, sz):
    """コアの間から環の足場への光の橋の、両はし（コアの間のふちの少し内・環の足場のふちの少し内）"""
    deg = math.degrees(math.atan2(sz, sx))
    rc = ring_center(sx, sz)
    a = polar(CORE_R - 3, deg)
    b = polar(RING_R - 3, deg + 180.0, rc)
    return a, b


def layout(f):
    disk(f, C[0], C[1], CORE_R, S_CORE)
    disk(f, ARRIVAL[0], ARRIVAL[1], ARRIVAL_R, S_ARRIVE)
    # 降り口からコアの間への光の橋
    a, b = (C[0] + 0.5, ARRIVAL[1] - ARRIVAL_R + 3), (C[0] + 0.5, C[1] + CORE_R - 3)
    strip(f, a, b, 3, S_LIGHT)
    f.bridge_axes.append((a, b, 3))
    for (_rid, _name, _proj, sx, sz, style) in RINGS:
        cx, cz = ring_center(sx, sz)
        disk(f, cx, cz, RING_R, style)
        a, b = bridge_ends(sx, sz)
        a, b = (a[0] + 0.5, a[1] + 0.5), (b[0] + 0.5, b[1] + 0.5)
        strip(f, a, b, 2, S_LIGHT)
        f.bridge_axes.append((a, b, 2))


def rim(f, cx, cz, r, wall_fn):
    """円い足場のふち（となりが虚空のマス）に手すりを置く。光の橋のマスは置かない（橋の手すりは bridges が置く）。
    wall_fn(x, z) が置く"""
    for x in range(int(cx - r - 1), int(cx + r + 2)):
        for z in range(int(cz - r - 1), int(cz + r + 2)):
            d = math.hypot(x + 0.5 - cx - 0.5, z + 0.5 - cz - 0.5)
            if d > r + 0.5 or not ground_ok(f, x, z) or f.style[x, z] == S_LIGHT:
                continue
            edge = False
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, nz = x + dx, z + dz
                if not (0 <= nx < SIZE and 0 <= nz < SIZE) or not f.play[nx, nz]:
                    edge = True
                    break
            if edge:
                wall_fn(x, z)


def undersides(f):
    """足場の下を、白い結晶の殻にする（ふちから遠いほど深い。光の橋は殻を持たない）"""
    from scipy import ndimage  # noqa: PLC0415
    land = f.play & (f.style != S_LIGHT)
    dist = ndimage.distance_transform_edt(land)
    rock_ids = [f.idx(block(n)) for n, _ in b11.ROCK]
    xs, zs = np.nonzero(land)
    for x, z in zip(xs.tolist(), zs.tolist()):
        fh = int(f.fh[x, z])
        depth = 2 + min(26, int(dist[x, z] * 0.75) + (hash((x * 31, z * 17)) % 3))
        y0 = max(2, fh - depth)
        sel = rock_ids[(x * 7 + z * 13) % len(rock_ids)]
        col = f.v[x, y0:fh, z]
        col[col == 0] = sel
    # 殻の下の先（つららのように垂れる白い結晶。いくつか）
    for (cx, cz, r) in [(C[0], C[1], CORE_R)] + [(ring_center(sx, sz)[0], ring_center(sx, sz)[1], RING_R)
                                                  for (_i, _n, _p, sx, sz, _s) in RINGS]:
        for k in range(10):
            ang = k * 36 + (cx + cz) % 17
            x, z = ipolar(r * 0.45, ang, (cx, cz))
            depth = 8 + (k * 7) % 9
            for y in range(G - 26 - depth, G - 20):
                if 0 <= x < SIZE and 0 <= z < SIZE and 2 <= y:
                    if f.v[x, y, z] == 0:
                        f.put(x, y, z, block("calcite" if (y + k) % 3 else "smooth_quartz"))


# ================================================================ 小さな部品

def ground_ok(f, x, z, y=G):
    return 0 <= x < SIZE and 0 <= z < SIZE and f.play[x, z] and int(f.fh[x, z]) == y and not f.reserved[x, z]


def tablet(f, key, x, z, title, sign_rot=0, y=G):
    """石板（近づくと読める）と、その札。石板の石は、どの階も同じ彫りの石（chiseled_stone_bricks。道中の決まり）"""
    f.route[key] = (x, y + 1, z)
    f.put(x, y + 1, z, block("chiseled_stone_bricks"))
    f.reserved[x, z] = True
    sx, sz = x, z + 2
    if sign_rot == 8:
        sz = z - 2
    if f.play[sx, sz] and not f.reserved[sx, sz]:
        sign(f, sx, y + 1, sz, sign_rot, [title, "", "近づくと読める", ""])
        f.reserved[sx, sz] = True


def campfire(f, key, x, z, y=G):
    f.put(x, y + 1, z, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route[key] = (x, y + 1, z)
    f.reserved[x, z] = True
    for (bx, bz) in ((x - 3, z), (x + 3, z), (x, z - 3)):
        if f.play[bx, bz] and not f.reserved[bx, bz]:
            f.put(bx, y + 1, bz, slab("smooth_quartz"))
            f.reserved[bx, bz] = True


def light_post(f, x, z, top, base=G, lamp="sea_lantern"):
    """白い柱に灯（光の橋の手すりの柱・足場の縁の柱）"""
    if not (0 <= x < SIZE and 0 <= z < SIZE):
        return
    f.put(x, base + 1, z, block("chiseled_quartz_block"))
    for y in range(base + 2, top):
        f.put(x, y, z, block("quartz_pillar", axis="y"))
    f.put(x, top, z, block(lamp))
    f.put(x, top + 1, z, block("end_rod", facing="up"))
    f.reserved[x, z] = True


# ================================================================ 区画

def core_hall(f):
    """コアの間：白い円い足場。まん中に∅の紋（NULLに侵された印）と金の環の紋。12の環の灯台。ふちに低い欄干"""
    cx, cz = C
    for x in range(cx - CORE_R - 1, cx + CORE_R + 2):
        for z in range(cz - CORE_R - 1, cz + CORE_R + 2):
            if not f.play[x, z]:
                continue
            d = math.hypot(x + 0.5 - cx - 0.5, z + 0.5 - cz - 0.5)
            # 同心の金の筋（ごく薄い金）と、白い環
            if 33.0 <= d <= 33.9 or 21.0 <= d <= 21.8:
                f.put(x, G, z, block("smooth_sandstone"))
            elif 12.0 <= d <= 13.0:
                f.put(x, G, z, block("chiseled_quartz_block"))
            elif d <= 9.5:
                f.put(x, G, z, block("white_concrete"))
    # まん中の∅（黒い円と斜めの線）。NULLの白に侵された印
    for x in range(cx - 9, cx + 10):
        for z in range(cz - 9, cz + 10):
            d = math.hypot(x + 0.5 - cx - 0.5, z + 0.5 - cz - 0.5)
            diag = abs((x - cx) + (z - cz)) <= 0.8 and d <= 8.6
            if 6.6 <= d <= 7.8 or diag:
                f.put(x, G, z, block("black_concrete"))
    f.put(cx, G, cz, block("gold_block"))
    # 12の環の灯台（大陸の12の中継都市。コネリアの灯台だけ灯っている）
    beacons = []
    for k in range(12):
        deg = -90 + k * 30
        x, z = ipolar(BEACON_R, deg)
        f.put(x, G + 1, z, block("chiseled_quartz_block"))
        f.put(x, G + 2, z, block("quartz_pillar", axis="y"))
        f.put(x, G + 3, z, block("quartz_pillar", axis="y"))
        f.put(x, G + 4, z, block("amemaru:core_conduit", lit=k == CONELIA_BEACON))
        f.reserved[x, z] = True
        beacons.append({"id": "beacon_%d" % k, "name": BEACON_NAMES[k], "pos": [x, G + 4, z], "lit": k == CONELIA_BEACON})
        # 灯台の名の札（内がわ）
        sx, sz = ipolar(BEACON_R - 2, deg)
        if ground_ok(f, sx, sz):
            rot = int(round(((deg + 90.0) % 360.0) / 22.5)) % 16
            sign(f, sx, G + 1, sz, (rot + 8) % 16, ["環の灯台", BEACON_NAMES[k], "", ""])
            f.reserved[sx, sz] = True
    f.core_beacons = beacons
    # 前線の補給箱の所（最終決戦の間だけ、決戦が置く。ここでは場所だけ決める。灯台と橋の口のあいだ）
    f.supply_boxes = []
    for deg in (-75, 15, 165, 255):
        x, z = ipolar(31, deg)
        assert f.play[x, z] and not f.reserved[x, z], "コアの間の補給箱の所がふさがっている"
        f.reserved[x, z] = True
        f.supply_boxes.append([x, G + 1, z])
    # 欄干（橋の口をあけて）
    def rail(x, z):
        if (x * 3 + z * 5) % 9 == 0:
            f.put(x, G + 1, z, block("quartz_bricks"))
            f.put(x, G + 2, z, block("end_rod", facing="up"))
        else:
            f.put(x, G + 1, z, wall("diorite_wall"))
        f.reserved[x, z] = True
    rim(f, cx, cz, CORE_R, rail)
    tablet(f, "core_tablet", cx, cz + 18, "コアの間の銘", sign_rot=0)
    f.story_zones.append({"id": "core_hall", "box": [cx - CORE_R, G, cz - CORE_R, cx + CORE_R, G + 30, cz + CORE_R]})


def arrival(f):
    """降り口：戻りの円・旅の石・入口の碑・休み処。北へコアの間への光の橋"""
    ax, az = ARRIVAL
    ex, ez = ENTRY
    return_circle(f, ex, G, ez)
    f.exit_circle = (ex, ez)
    f.travel_stone = (ax - 9, G + 1, az + 4)
    f.put(ax - 9, G + 1, az + 4, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[ax - 9, az + 4] = True
    sign(f, ax + 7, G + 1, az + 4, 8, ["20階", "世界の中枢", "リンク・コアの間", ""])
    f.reserved[ax + 7, az + 4] = True
    campfire(f, "arrival_rest", ax + 10, az - 4)
    tablet(f, "guide_tablet", ax - 8, az - 6, "中枢の縁の碑", sign_rot=0)
    # 降り口の宝箱（光の橋の口の西。決戦の前の支度）
    assert f.play[ax - 6, az - 12] and not f.reserved[ax - 6, az - 12], "降り口の宝箱の所がふさがっている"
    i = chest(f, ax - 6, G + 1, az - 12, "east")
    f.chest_loot[i] = CHEST_LOOT
    f.reserved[ax - 6, az - 12] = True
    for (px, pz) in ((ax - 13, az - 10), (ax + 13, az - 10), (ax - 13, az + 10), (ax + 13, az + 10)):
        light_post(f, px, pz, G + 7)

    def rail(x, z):
        if (x * 5 + z * 3) % 8 == 0:
            f.put(x, G + 1, z, block("quartz_bricks"))
            f.put(x, G + 2, z, block("end_rod", facing="up"))
        else:
            f.put(x, G + 1, z, wall("diorite_wall"))
        f.reserved[x, z] = True
    rim(f, ax, az, ARRIVAL_R, rail)
    f.story_zones.append({"id": "enter", "box": [ax - ARRIVAL_R, G, az - ARRIVAL_R, ax + ARRIVAL_R, G + 20, az + ARRIVAL_R]})


def bridges(f):
    """光の橋：白いガラスの床。ふちに白い欄干と、ときどき灯"""
    xs, zs = np.nonzero(f.play & (f.style == S_LIGHT))
    for x, z in zip(xs.tolist(), zs.tolist()):
        edge = False
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < SIZE and 0 <= nz < SIZE) or not f.play[nx, nz]:
                edge = True
                break
        if not edge or f.reserved[x, z]:
            continue
        f.put(x, G, z, block("smooth_quartz"))
        if (x + z) % 11 == 0:
            f.put(x, G + 1, z, block("quartz_bricks"))
            f.put(x, G + 2, z, block("end_rod", facing="up"))
        else:
            f.put(x, G + 1, z, block("white_stained_glass_pane", north=False, south=False, east=False, west=False,
                                     waterlogged=False))
        f.reserved[x, z] = True
    # 橋の下に、光の筋（糸）がぶらさがる
    for x, z in zip(xs.tolist(), zs.tolist()):
        if (x * 7 + z * 3) % 29 == 0 and f.get(x, G - 1, z) is None:
            f.put(x, G - 1, z, block("end_rod", facing="down"))


def ring(f, rid, name, proj, sx, sz, style):
    """環の足場：まるい足場（半径30）。まわりに低い環の縁（まん中の方だけ口）。環ごとの仕掛けの印・眷属の湧く所・着く所"""
    cx, cz = ring_center(sx, sz)
    dark, accent, glass = RING_COLORS[rid]
    to_c = toward_center_deg(sx, sz)
    # 床の模様：環の色の輪（二重）と、まん中の印
    for x in range(cx - RING_R, cx + RING_R + 1):
        for z in range(cz - RING_R, cz + RING_R + 1):
            if not f.play[x, z] or f.reserved[x, z]:
                continue
            d = math.hypot(x + 0.5 - cx - 0.5, z + 0.5 - cz - 0.5)
            if 19.2 <= d <= 20.2:
                f.put(x, G, z, block(dark))
            elif 24.6 <= d <= 25.2:
                f.put(x, G, z, block(accent))
            elif d <= 1.6:
                f.put(x, G, z, block(accent))
            elif 4.2 <= d <= 5.0:
                f.put(x, G, z, block("smooth_sandstone"))
    # 環の縁（高さ2の低い壁。色の帯と、ところどころの灯）。まん中の方の口（橋）は空ける
    def edge(x, z):
        if (x * 3 + z * 7) % 10 == 0:
            light_post(f, x, z, G + 5, lamp="sea_lantern")
        else:
            # 高さ2（落ちないように）：下は色ガラスのブロック、上は色ガラスの板（つながりは finalize が決める）
            f.put(x, G + 1, z, block(glass))
            f.put(x, G + 2, z, block(glass + "_pane", north=False, south=False, east=False, west=False, waterlogged=False))
            f.reserved[x, z] = True
    rim(f, cx, cz, RING_R, edge)
    marks = []
    key = None
    if rid == "sever":
        # 結び杭（4本。柱の上に赤い結び目）
        key = "knots"
        for (dx, dz) in ((-14, 0), (14, 0), (0, -14), (0, 14)):
            x, z = cx + dx, cz + dz
            f.put(x, G, z, block("chiseled_quartz_block"))
            f.put(x, G + 1, z, block("chain", axis="y", waterlogged=False))
            f.put(x, G + 2, z, block("chain", axis="y", waterlogged=False))
            f.put(x, G + 3, z, block("red_nether_bricks"))
            f.reserved[x, z] = True
            marks.append([x, G + 1, z])
    elif rid == "oblivion":
        # 四色の印（床の円）
        key = "sigils"
        for (dx, dz, color) in ((-13, -13, "red"), (13, -13, "blue"), (13, 13, "yellow"), (-13, 13, "lime")):
            x, z = cx + dx, cz + dz
            for xx in range(x - 3, x + 4):
                for zz in range(z - 3, z + 4):
                    if math.hypot(xx - x, zz - z) <= 2.6 and f.play[xx, zz] and not f.reserved[xx, zz]:
                        f.put(xx, G, zz, block(color + "_concrete"))
            marks.append([x, G + 1, z])
    elif rid == "silence":
        # 鳴らない鐘（4つ）
        key = "bells"
        for j, (dx, dz) in enumerate(((-14, 0), (14, 0), (0, -14), (0, 14))):
            x, z = cx + dx, cz + dz
            f.put(x, G + 1, z, block("amemaru:silent_bell"), thing(j, "silence"))
            f.reserved[x, z] = True
            marks.append([x, G + 1, z])
    else:
        # 力の台（赤）と守りの台（青）
        key = "pedestals"
        for (dx, mat) in ((-10, "redstone_block"), (10, "lapis_block")):
            x, z = cx + dx, cz
            for xx in range(x - 2, x + 3):
                for zz in range(z - 2, z + 3):
                    if math.hypot(xx - x, zz - z) <= 2.3 and f.play[xx, zz]:
                        f.put(xx, G, zz, block(mat))
            marks.append([x, G + 1, z])
    f.boss_marks[key] = marks
    # 前線の補給箱の所（着く所のそば。最終決戦の間だけ、決戦が置く）
    bx, bz = ipolar(RING_R - 8, to_c - 16.0, (cx, cz))
    assert f.play[bx, bz] and not f.reserved[bx, bz], name + "の補給箱の所がふさがっている"
    f.reserved[bx, bz] = True
    f.supply_boxes.append([bx, G + 1, bz])
    # 転移で着く所（まん中の方の縁の内がわ）と、眷属の湧く所（奥の縁）
    ax, az = polar(RING_R - 7, to_c, (cx, cz))
    arrive = [math.floor(ax) + 0.5, G + 1, math.floor(az) + 0.5]
    # 環のまん中を向く（Minecraft の向き：南が0・西が90・北が180・東が-90）
    arrive_yaw = round(math.degrees(math.atan2(-(cx + 0.5 - arrive[0]), cz + 0.5 - arrive[2])), 1)
    spawns = []
    for off in (-70, -35, 0, 35, 70):
        x, z = ipolar(RING_R - 5, to_c + 180.0 + off, (cx, cz))
        spawns.append([x, G + 1, z])
    # 環の名の札（橋の口の左）
    nx, nz = ipolar(RING_R - 4, to_c + 14.0, (cx, cz))
    if ground_ok(f, nx, nz):
        rot = int(round(((to_c + 90.0) % 360.0) / 22.5)) % 16
        sign(f, nx, G + 1, nz, rot, [name, "", "NULLの投影体", ""])
        f.reserved[nx, nz] = True
    f.rings.append({"id": rid, "name": name, "projection": proj, "center": [cx + 0.5, G + 1, cz + 0.5], "radius": RING_R,
                    "arrive": {"pos": arrive, "yaw": arrive_yaw}, "spawns": spawns, "marks": key})
    f.story_zones.append({"id": "ring_" + rid, "box": [cx - RING_R, G, cz - RING_R, cx + RING_R, G + 24, cz + RING_R]})


def halo_arcs(f):
    """コアの間のまわりの虚空に浮かぶ、こわれた環の弧（白い石英に、ごく薄い金の筋。歩けない飾り）"""
    arcs = [(56, G + 18, ((10, 70), (125, 165), (250, 330))),
            (78, G + 9, ((-20, 25), (60, 110), (150, 215), (280, 320))),
            (104, G + 27, ((30, 95), (170, 240), (300, 350)))]
    for (r, y, spans) in arcs:
        for (a0, a1) in spans:
            steps = int(abs(a1 - a0) * math.pi * r / 180.0 * 2) + 1
            for i in range(steps + 1):
                deg = a0 + (a1 - a0) * i / steps
                for dr in (-0.6, 0.0, 0.6):
                    x, z = ipolar(r + dr, deg)
                    if not (0 <= x < SIZE and 0 <= z < SIZE) or f.play[x, z]:
                        continue
                    gold = abs(dr) < 0.1 and int(deg) % 9 == 0
                    f.put(x, y, z, block("smooth_sandstone" if gold else "smooth_quartz"))
            # 弧のはし（欠けた先）に、垂れる光の糸
            for deg in (a0, a1):
                x, z = ipolar(r, deg)
                if 0 <= x < SIZE and 0 <= z < SIZE and not f.play[x, z]:
                    f.put(x, y - 1, z, block("end_rod", facing="down"))


def build():
    f = Floor()
    f.rings = []
    f.bridge_axes = []
    f.core_beacons = []
    layout(f)
    carve(f)
    core_hall(f)
    arrival(f)
    for (rid, name, proj, sx, sz, style) in RINGS:
        ring(f, rid, name, proj, sx, sz, style)
    bridges(f)
    halo_arcs(f)
    undersides(f)
    finalize(f)
    return f


# ================================================================ 階の定義

def finale_json(f):
    cx, cz = C
    ax, az = ARRIVAL
    return {
        "center": [cx + 0.5, G + 1, cz + 0.5],
        "radius": CORE_R,
        "core": [cx + 0.5, CORE_Y, cz + 0.5],
        "core_radius": CORE_SPHERE,
        "arrival": {"pos": [ax + 0.5, G + 1, az - 6.5], "yaw": 180},
        "hall": {"pos": [cx + 0.5, G + 1, cz + 24.5], "yaw": 180},
        "beacons": f.core_beacons,
        "conelia_beacon": CONELIA_BEACON,
        "rings": f.rings,
        # 決戦の数（【補完】。docs/phase8_finale.md）
        "half_seconds": 600,
        "all_seconds": 1200,
        "two_team_max": 30,
        "ring_quota": 0.15,
        "wave_seconds": 45,
        "wave_size": [4, 7],
        "wave_cap": 14,
        "hp_per_extra_player": 0.45,
        "attack_per_extra_player": 0.04,
        "pace_per_extra_player": 0.02,
        "hp_min_players": 2,
        # 段階2「白の侵攻」（その19の2）：長さ（秒）と、NULL を削れる下限（共有HPの割合）
        "invasion_seconds": 600,
        "invasion_floor": 0.2,
        # 前線の補給箱（コアの間に4つ・環の足場に1つずつ。最終決戦の間だけ置く）
        "supply_boxes": f.supply_boxes,
    }


def route_json(f):
    rx, ry, rz = f.route["arrival_rest"]
    tabs = [("guide_tablet", "中枢の縁の碑", GUIDE_TEXT), ("core_tablet", "コアの間の銘", CORE_TEXT)]
    return {
        "rest_spots": [{"id": "arrival", "name": "中枢の縁のたき火", "pos": [rx, ry, rz], "radius": 6.0}],
        "tablets": [{"pos": list(f.route[key]), "title": title, "text": text} for key, title, text in tabs],
    }


def floor_json(f):
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    return {
        "_comment": "塔の20階「世界の中枢」（tools/mapgen/build_floor20.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 4,
        "name": "世界の中枢",
        "chapter_title": "第4章　忘却された神域",
        "recommended_level": [80, 86],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor20/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "pillars": [],
        "spawns": [],
        "guardians": [],
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 虚空に浮かぶ白い足場（遠くは白い霧に溶ける）
        "environment": {"fog": [70, 300], "fog_color": "#C9CED9", "sky": "nexus", "weather": "threads"},
        "abyss_y": ABYSS,
        "waypoints": [],
        "travel_stone": list(f.travel_stone),
        "finale": finale_json(f),
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor20") if out else os.path.join(RES, "structures", "map", "floor20")
    json_path = os.path.join(out, "floor20.json") if out else os.path.join(RES, "amemaru", "floors", "floor20.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "環:", [r["id"] for r in f.rings],
          "灯台:", len(f.core_beacons), "印:", {k: len(v) for k, v in f.boss_marks.items()})
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor20_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (196, 200, 212)
    colors = {S_CORE: (236, 234, 226), S_HALO: (226, 226, 226), S_LIGHT: (250, 250, 255), S_ARRIVE: (220, 220, 214),
              S_SEVER: (232, 200, 200), S_OBLIVION: (240, 244, 250), S_SILENCE: (200, 222, 240), S_NULL: (170, 170, 176)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    fin = data["finale"]
    for r in fin["rings"]:
        x, _, z = r["center"]
        rr = r["radius"]
        dr.ellipse(((x - rr) * scale, (z - rr) * scale, (x + rr) * scale, (z + rr) * scale), outline=(255, 60, 160), width=2)
        ax, _, az = r["arrive"]["pos"]
        dr.rectangle(((ax - 2) * scale, (az - 2) * scale, (ax + 2) * scale, (az + 2) * scale), outline=(0, 160, 255), width=2)
        for (sx, _y, sz) in r["spawns"]:
            dr.ellipse(((sx - 2) * scale, (sz - 2) * scale, (sx + 2) * scale, (sz + 2) * scale), outline=(90, 90, 90), width=2)
    for b in fin["beacons"]:
        x, _, z = b["pos"]
        col = (255, 200, 60) if b["lit"] else (120, 120, 120)
        dr.ellipse(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), fill=col)
    for k, marks in data["boss_marks"].items():
        for (x, _y, z) in marks:
            dr.rectangle(((x - 1) * scale, (z - 1) * scale, (x + 1) * scale, (z + 1) * scale), outline=(200, 0, 0), width=2)
    x, _, z = fin["core"]
    dr.ellipse(((x - 10) * scale, (z - 10) * scale, (x + 10) * scale, (z + 10) * scale), outline=(255, 190, 40), width=3)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 200, 200), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
