"""塔の19階「リンク・コアの守護領域」の地形と道中とボスの守護領域を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義
（floors/floor19.json）を書き出す（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その18。
第4章「忘却された神域」）。

Phase 0-A 9章の19階（確定）：リンク・コアの外殻。巨大な同心円の環が回り、光の糸を運ぶ循環路が走る（多くは暗い）。NULLの白の軍勢が、
コネリアへ向かうために集まっている。雑魚は環の守り手・断絶の尖兵・白の軍勢（群れ）・循環路の守り霊（味方。光の糸を運ぶ人を守る）。
ボスは守護領域の四門（断絶・忘却・静寂・零化の4つの門の番人を、4つの隊が5分以内に倒す）。ギミックは循環路の再接続（光の糸を運んで
暗い循環路をつなぐ。つないだ数だけ、サーバーのコネクション量が増える）。古代記録「リンク・コアの声（断片）」。物語は19日目（中枢への
扉が開く。ノアが扉を支えるために残る）。ロストの侵食：暗い循環路。

使い方:
  python3 tools/mapgen/build_floor19.py                        # Modの structures/map/floor19/ と floors/floor19.json を書き直す
  python3 tools/mapgen/build_floor19.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月7日【補完】。docs/phase8_core.md）：
  - 864×864、高さ128。虚空に浮かぶリンク・コアの外殻（暗い金属と、くもった結晶の床）。床は y40（立つのは 41）。y22（奈落 abyss_y）
    より下へ落ちると、中継の灯か入口へ戻される
  - まん中（432, 432）を囲む三つの環：外の環（半径300の環の道）・中の環（半径175の環の道）・守護領域（半径118まで。ボス）。外の環と
    中の環は、東西南北の道と、8本の循環路（暗い橋）でつながる。南の道のとちゅうに、白の軍勢の集結地
  - 循環路（core.circuits）：外の環の糸の泉で光の糸を受け取り、橋を渡って、中の環の結節でつなぐ。つながると橋の導管が光る（その日の
    うち）。封印は「循環路 need 本（みんな。その日のうち）＋名のある魔物3体（人ごと）」（circuits+guardians）
  - 守護領域：まん中に中枢の扉の塔。塔を囲む四門の環（半径60）。北西・北東・南東・南西に門の間（半径22）。南の道に封印

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・書き出す）を借りる（FLOOR と SIZE を19階に。岩を詰める rock_fill は使わない）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 19
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、19階の印で置く
b11.SIZE = 864             # 19階は 864×864
from build_floor11 import (Floor, Rand, block, carve, chest, finalize, return_circle,  # noqa: E402
                           save_pieces, sign, thing, waypoint, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G = b11.G
ABYSS = G - 18             # これより下へ落ちると戻される
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor19_shell"
DEEP_LOOT = "amemaru:chests/floor19_deep"

R = Rand(1919)

# 外殻の下（暗い金属の岩）
b11.ROCK = [("deepslate", 30), ("polished_deepslate", 14), ("smooth_basalt", 16), ("blackstone", 14), ("tuff", 12), ("basalt", 14)]
SHELL = [("polished_deepslate", 30), ("deepslate_tiles", 24), ("polished_blackstone", 16), ("smooth_basalt", 14), ("tuff", 16)]
PLATE = [("deepslate_tiles", 30), ("polished_deepslate", 26), ("waxed_oxidized_cut_copper", 10), ("polished_blackstone_bricks", 20),
         ("smooth_basalt", 14)]
WHITE = [("white_concrete", 40), ("smooth_quartz", 22), ("calcite", 22), ("white_concrete_powder", 16)]
DOMAIN = [("polished_deepslate", 24), ("deepslate_tiles", 22), ("chiseled_deepslate", 6), ("polished_blackstone_bricks", 24),
          ("smooth_basalt", 12), ("waxed_oxidized_cut_copper", 12)]
BRIDGE = [("smooth_basalt", 40), ("polished_blackstone", 30), ("deepslate_tiles", 30)]
RECORD = [("calcite", 30), ("polished_deepslate", 30), ("amethyst_block", 10), ("smooth_basalt", 30)]
GATEF = [("polished_blackstone_bricks", 34), ("deepslate_tiles", 30), ("chiseled_polished_blackstone", 8), ("polished_deepslate", 28)]

S_SHELL, S_PLATE, S_WHITE, S_DOMAIN, S_BRIDGE, S_RECORD, S_GATE = 101, 102, 103, 104, 105, 106, 107
b11.STYLE_TABLE.update({S_SHELL: SHELL, S_PLATE: PLATE, S_WHITE: WHITE, S_DOMAIN: DOMAIN, S_BRIDGE: BRIDGE, S_RECORD: RECORD,
                        S_GATE: GATEF})

C = (432, 432)                       # まん中（中枢の扉の塔）
R_OUT = 300                          # 外の環の道のまん中の半径（道の幅は11）
R_MID = 175                          # 中の環の道のまん中の半径
RING_W = 5                           # 環の道の半分の幅
ENTRY = (432, 826)                   # 戻りの円
LANDING_BOX = (392, 776, 472, 840)   # 外殻の縁（降り口）
YARD = (432, 668, 40)                # 白の軍勢の集結地（まん中と半径）
FORE = (402, 556, 462, 600)          # 守護領域の前庭
DOM_ROAD = (428, 490, 436, 555)      # 守護領域の南の道（両わきに壁）
SEAL_Z = 552                         # 守護領域の封印
HALL_R = 60                          # 四門の環（塔のまわりの広間）の半径
TOWER = (421, 421, 443, 443)         # 中枢の扉の塔（外の壁。中は 422〜442）
TOWER_TOP = G + 17
DOOR_Z = 443                         # 中枢の扉（塔の南の面）
GATE_D = 62                          # 門の間のまん中（まん中から x と z に）
CHAMBER_R = 22                       # 門の間の半径
RECORD_BOX = (412, 280, 452, 316)    # 記録の間
HIDDEN_BOX = (566, 424, 580, 440)    # 環の裏の小部屋（隠し）
LOOKOUT = (432, 132)                 # 北の見張り台（外の環の北）

# 循環路（外の環の糸の泉から、中の環の結節へ）。向きは、東（+x）から南（+z）へまわる角度
CIRCUITS = [
    ("ese", "東南東の循環路", 22.5), ("sse", "南南東の循環路", 67.5), ("ssw", "南南西の循環路", 112.5),
    ("wsw", "西南西の循環路", 157.5), ("wnw", "西北西の循環路", 202.5), ("nnw", "北北西の循環路", 247.5),
    ("nne", "北北東の循環路", 292.5), ("ene", "東北東の循環路", 337.5),
]
WELL_R = 297                         # 糸の泉（外の環の道の内がわ）
NODE_R = 178                         # 結節（中の環の道の外がわ）
BRIDGE_HW = 3                        # 循環路の橋の半分の幅（7マス）

# 門の間（北西・北東・南東・南西）。門（結界）は、まん中から遠い方の x の面
GATES = [
    ("sever", "断絶の門", "amemaru:sever_keeper", -1, -1),
    ("oblivion", "忘却の門", "amemaru:oblivion_keeper", 1, -1),
    ("silence", "静寂の門", "amemaru:silence_keeper", 1, 1),
    ("null", "零化の門", "amemaru:null_keeper", -1, 1),
]
GATE_COLORS = {"sever": ("red_nether_bricks", "crimson_planks"), "oblivion": ("calcite", "white_concrete"),
               "silence": ("light_gray_concrete", "blue_ice"), "null": ("black_concrete", "white_concrete")}


def polar(r, deg):
    a = math.radians(deg)
    return C[0] + r * math.cos(a), C[1] + r * math.sin(a)


def ipolar(r, deg):
    x, z = polar(r, deg)
    return int(math.floor(x + 0.5)), int(math.floor(z + 0.5))


def spot(r, deg, y=G + 1):
    x, z = ipolar(r, deg)
    return [x, y, z]


def stairs(mat, facing, half="bottom"):
    return block(mat + "_stairs", facing=facing, half=half, shape="straight", waterlogged=False)


def slab(mat, kind="bottom"):
    return block(mat + "_slab", type=kind, waterlogged=False)


def lantern(hanging=False, soul=True):
    return block("soul_lantern" if soul else "lantern", hanging=hanging, waterlogged=False)


def wall(mat="polished_blackstone_wall"):
    return block(mat, up=True, north="none", south="none", east="none", west="none", waterlogged=False)


# ================================================================ 2Dの形

def rect(f, box, style, floor=G):
    b11.carve_rect(f, box, floor=floor, ceil=40, style=style)


def disk(f, cx, cz, r, style, floor=G):
    b11.carve_disk(f, cx, cz, r, floor=floor, ceil=40, style=style)


def annulus(f, r0, r1, style):
    """まん中のまわりの環の道（半径 r0〜r1）"""
    x0, x1 = int(C[0] - r1 - 2), int(C[0] + r1 + 2)
    z0, z1 = int(C[1] - r1 - 2), int(C[1] + r1 + 2)
    xs = np.arange(x0, x1 + 1) + 0.5
    zs = np.arange(z0, z1 + 1) + 0.5
    X, Z = np.meshgrid(xs, zs, indexing="ij")
    d = np.hypot(X - C[0] - 0.5, Z - C[1] - 0.5)
    m = (d >= r0) & (d <= r1)
    f.play[x0:x1 + 1, z0:z1 + 1] |= m
    f.fh[x0:x1 + 1, z0:z1 + 1] = np.where(m, G, f.fh[x0:x1 + 1, z0:z1 + 1])
    f.ch[x0:x1 + 1, z0:z1 + 1] = np.where(m, G + 40, f.ch[x0:x1 + 1, z0:z1 + 1])
    f.style[x0:x1 + 1, z0:z1 + 1] = np.where(m, style, f.style[x0:x1 + 1, z0:z1 + 1])


def strip(f, a, b, hw, style):
    """a から b への、幅 2hw+1 のまっすぐな帯（斜めでもよい）"""
    ax, az = a
    bx, bz = b
    x0, x1 = int(min(ax, bx) - hw - 2), int(max(ax, bx) + hw + 2)
    z0, z1 = int(min(az, bz) - hw - 2), int(max(az, bz) + hw + 2)
    dx, dz = bx - ax, bz - az
    length = math.hypot(dx, dz)
    ux, uz = dx / length, dz / length
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rx, rz = x + 0.5 - ax, z + 0.5 - az
            along = rx * ux + rz * uz
            side = abs(rx * uz - rz * ux)
            if -0.5 <= along <= length + 0.5 and side <= hw + 0.5 and 0 <= x < SIZE and 0 <= z < SIZE:
                f.play[x, z] = True
                f.fh[x, z] = G
                f.ch[x, z] = G + 40
                f.style[x, z] = style


def layout(f):
    rect(f, LANDING_BOX, S_PLATE)
    rect(f, (426, 727, 438, 776), S_SHELL)                 # 南の道（降り口から外の環）
    annulus(f, R_OUT - RING_W, R_OUT + RING_W, S_SHELL)   # 外の環
    rect(f, (426, 700, 438, 728), S_WHITE)                 # 外の環から集結地へ
    disk(f, YARD[0], YARD[1], YARD[2], S_WHITE)           # 白の軍勢の集結地
    rect(f, (426, 610, 438, 636), S_WHITE)                 # 集結地から中の環へ
    annulus(f, R_MID - RING_W, R_MID + RING_W, S_SHELL)   # 中の環
    # 東西北の道（外の環と中の環をつなぐ。いつも明るい）
    rect(f, (426, 133, 438, 256), S_SHELL)
    rect(f, (608, 426, 731, 438), S_SHELL)
    rect(f, (133, 426, 256, 438), S_SHELL)
    # 北の見張り台（外の環の北のふち）
    disk(f, LOOKOUT[0], LOOKOUT[1] - 12, 12, S_PLATE)
    # 循環路の橋（8本）。橋のはしと環のふちのあいだに、ななめのすき間（小さな奈落）ができないよう、
    # 環の道のまん中から橋のはしの少し先までを、環の床でうめてから橋をかける（12月7日）
    for (_cid, _name, deg) in CIRCUITS:
        strip(f, polar(R_OUT, deg), polar(R_OUT - RING_W - 3, deg), BRIDGE_HW, S_SHELL)
        strip(f, polar(R_MID, deg), polar(R_MID + RING_W + 3, deg), BRIDGE_HW, S_SHELL)
        strip(f, polar(R_OUT - RING_W - 1, deg), polar(R_MID + RING_W + 1, deg), BRIDGE_HW, S_BRIDGE)
    # 中の環の内がわ：記録の間・環の裏の小部屋（細いすき間）・守護領域の前庭
    rect(f, (428, 262, 436, 281), S_SHELL)
    rect(f, RECORD_BOX, S_RECORD)
    rect(f, HIDDEN_BOX, S_RECORD)
    rect(f, (581, 432, 602, 432), S_RECORD)
    rect(f, (426, 598, 438, 604), S_SHELL)
    rect(f, FORE, S_PLATE)
    # 守護領域：南の道・四門の環・塔・門の間とそこへの道
    rect(f, DOM_ROAD, S_DOMAIN)
    disk(f, C[0], C[1], HALL_R, S_DOMAIN)
    for (_gid, _name, _keeper, sx, sz) in GATES:
        cx, cz = C[0] + sx * GATE_D, C[1] + sz * GATE_D
        strip(f, (C[0] + sx * 40, C[1] + sz * 40), (cx - sx * 14, cz - sz * 14), 3, S_DOMAIN)
        disk(f, cx, cz, CHAMBER_R, S_GATE)


def undersides(f):
    """外殻の下を、暗い岩の殻にする（ふちから遠いほど深い。橋は薄い）"""
    from scipy import ndimage  # noqa: PLC0415
    land = f.play | f.wall_cols
    dist = ndimage.distance_transform_edt(land)
    rock_ids = [f.idx(block(n)) for n, _ in b11.ROCK]
    xs, zs = np.nonzero(land)
    for x, z in zip(xs.tolist(), zs.tolist()):
        fh = int(f.fh[x, z]) if f.play[x, z] else G
        thin = f.style[x, z] == S_BRIDGE
        depth = 2 + (2 if thin else min(22, int(dist[x, z] * 0.6) + (hash((x * 31, z * 17)) % 4)))
        y0 = max(2, fh - depth)
        sel = rock_ids[(x * 7 + z * 13) % len(rock_ids)]
        if f.play[x, z]:
            f.v[x, y0:fh, z] = sel
        else:
            col = f.v[x, y0:G + 1, z]
            col[col == 0] = sel


# ================================================================ 小さな部品

def ground_ok(f, x, z, y=G):
    return 0 <= x < SIZE and 0 <= z < SIZE and f.play[x, z] and int(f.fh[x, z]) == y and not f.reserved[x, z]


def tablet(f, key, x, z, title, sign_rot=0, y=G, face=None):
    """石板（近づくと読める）と、その札。石板の石は、どの階も同じ彫りの石（chiseled_stone_bricks。道中の決まり）"""
    f.route[key] = (x, y + 1, z)
    f.put(x, y + 1, z, block("chiseled_stone_bricks"))
    f.reserved[x, z] = True
    sx, sz = x, z + 2
    if sign_rot == 8:
        sz = z - 2
    elif sign_rot == 4:
        sx, sz = x + 2, z
    elif sign_rot == 12:
        sx, sz = x - 2, z
    if face is not None:
        sign_rot = face
    elif sign_rot in (4, 12):
        sign_rot = 16 - sign_rot
    if f.play[sx, sz] and not f.reserved[sx, sz]:
        sign(f, sx, y + 1, sz, sign_rot, [title, "", "近づくと読める", ""])
        f.reserved[sx, sz] = True


def campfire(f, key, x, z, y=G):
    f.put(x, y + 1, z, block("soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route[key] = (x, y + 1, z)
    f.reserved[x, z] = True
    for (bx, bz) in ((x - 3, z), (x + 3, z), (x, z - 3)):
        if f.play[bx, bz] and not f.reserved[bx, bz]:
            f.put(bx, y + 1, bz, slab("polished_blackstone"))
            f.reserved[bx, bz] = True


def pylon(f, x, z, top, base=G):
    """外殻の柱（暗い金属の柱に、青い灯）"""
    if not (0 <= x < SIZE and 0 <= z < SIZE):
        return
    f.put(x, base + 1, z, block("chiseled_polished_blackstone"))
    for y in range(base + 2, top):
        f.put(x, y, z, block("polished_basalt", axis="y"))
    f.put(x, top, z, block("sea_lantern"))
    f.put(x, top + 1, z, block("end_rod", facing="up"))
    f.reserved[x, z] = True


def shell_walls(f, box, y0, y1, doors=(), mat="polished_blackstone_bricks", band="waxed_oxidized_cut_copper"):
    """長四角（中）のまわりの壁（外の1マス）。doors：あけておく箱 (x0, y0, z0, x1, y1, z1)"""
    x0, z0, x1, z1 = box

    def in_door(x, y, z):
        for (a, b, c, d, e, g) in doors:
            if a <= x <= d and b <= y <= e and c <= z <= g:
                return True
        return False
    cells = []
    for x in range(x0 - 1, x1 + 2):
        cells.append((x, z0 - 1))
        cells.append((x, z1 + 1))
    for z in range(z0, z1 + 1):
        cells.append((x0 - 1, z))
        cells.append((x1 + 1, z))
    for (x, z) in cells:
        if not (0 <= x < SIZE and 0 <= z < SIZE):
            continue
        f.wall_cols[x, z] = True
        f.reserved[x, z] = True
        for y in range(y0, y1 + 1):
            if in_door(x, y, z):
                continue
            h = y - G
            f.put(x, y, z, block(band) if h in (6, 12) else block(mat))


def flat_roof(f, box, y, mat="polished_deepslate", oculus=None):
    x0, z0, x1, z1 = box
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            if oculus is not None and math.hypot(x - oculus[0], z - oculus[1]) <= oculus[2]:
                continue
            f.put(x, y, z, block(mat))


def light_row(f, x0, z0, x1, z1, y, step=8):
    for x in range(x0, x1 + 1, step):
        for z in range(z0, z1 + 1, step):
            if f.get(x, y + 1, z) is not None:
                f.put(x, y, z, block("sea_lantern"))


# ================================================================ 区画

def landing(f):
    """外殻の縁（降り口）：戻りの円・旅の石・休み処・入口の碑。北へ南の道"""
    x0, z0, x1, z1 = LANDING_BOX
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["19階", "リンク・コアの", "守護領域", "糸の行き着く所"])
    f.reserved[cx + 6, cz - 6] = True
    campfire(f, "landing_rest", 454, 806)
    i = chest(f, 400, G + 1, 812, "east")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "guide_tablet", 412, 800, "外殻の縁の碑")
    for (px, pz) in ((404, 784), (460, 784), (404, 832), (460, 832)):
        pylon(f, px, pz, G + 8)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 20, z1]})
    f.story_zones.append({"id": "landing", "box": [x0, G, z0, x1, G + 20, z1]})


def yard(f):
    """白の軍勢の集結地：白い多面体の兵が隊列を組む広場。旗手・防衛のできごと（灯台）・札"""
    cx, cz, r = YARD
    # 白い隊列の線（床の模様）
    for x in range(cx - r + 4, cx + r - 3, 6):
        for z in range(cz - r + 4, cz + r - 3):
            if ground_ok(f, x, z) and math.hypot(x - cx, z - cz) < r - 3:
                f.put(x, G, z, block("smooth_quartz"))
    # 灯台（防衛の祭壇）：南のはし。白と青の柱
    ax, az = cx, cz + 26
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            f.put(ax + dx, G + 1, az + dz, block("polished_blackstone_bricks"))
            f.reserved[ax + dx, az + dz] = True
    f.put(ax, G + 2, az, block("lodestone"))
    f.put(ax, G + 3, az, block("sea_lantern"))
    f.put(ax, G + 4, az, block("end_rod", facing="up"))
    # 祭壇の位置は、手の届く磁石の石（台のまん中の上。右クリックは台のどこでもよい）
    f.route["beacon"] = (ax, G + 2, az)
    # 旗手の立つ所（北のはし）と旗
    f.guardians.append({"id": "host_bearer", "enemy": "amemaru:white_host", "variant": "amemaru:host_bearer",
                        "pos": [cx + 0.5, G + 1, cz - 18.5], "respawn_seconds": 300, "activation": 32, "pillar": -1})
    for (bx, bz) in ((cx - 10, cz - 26), (cx + 10, cz - 26)):
        f.put(bx, G + 1, bz, block("white_concrete"))
        for y in range(G + 2, G + 7):
            f.put(bx, y, bz, block("polished_basalt", axis="y"))
        f.put(bx, G + 6, bz + 1, block("white_wall_banner", facing="south"))
        f.reserved[bx, bz] = True
    i = chest(f, cx + 18, G + 1, cz - 18, "west", "host_bearer")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "yard_tablet", cx - 22, cz + 10, "集結地の札", sign_rot=4)
    f.story_zones.append({"id": "yard", "box": [cx - r, G, cz - r, cx + r, G + 20, cz + r]})


def outer_ring(f):
    """外の環：環の道をひとまわり。柱と灯・中継の灯（東・西）・北の見張り台（休み処）・宝箱・石板"""
    for k in range(48):
        deg = k * 7.5
        if any(abs(((deg - c[2]) + 180) % 360 - 180) < 5 for c in CIRCUITS):
            continue
        if min(abs(((deg - a) + 180) % 360 - 180) for a in (0, 90, 180, 270)) < 4:
            continue
        for r in (R_OUT - RING_W, R_OUT + RING_W):
            x, z = ipolar(r, deg)
            if ground_ok(f, x, z):
                pylon(f, x, z, G + 6 if k % 2 else G + 9)
    waypoint(f, "outer_e", "外の環・東の灯", 732, G + 1, 420, 0)
    f.reserved[732, 420] = True
    waypoint(f, "outer_w", "外の環・西の灯", 132, G + 1, 444, 180)
    f.reserved[132, 444] = True
    # 北の見張り台
    lx, lz = LOOKOUT
    campfire(f, "lookout_rest", lx + 6, lz - 14)
    tablet(f, "lookout_tablet", lx - 6, lz - 16, "北の見張り台の札", sign_rot=0)
    i = chest(f, lx, G + 1, lz - 21, "south")
    f.chest_loot[i] = CHEST_LOOT
    for (px, pz) in ((lx - 9, lz - 18), (lx + 9, lz - 18)):
        pylon(f, px, pz, G + 12)
    # 宝箱（外の環の南東・南西・北東・北西）
    for deg, facing in ((45.0, "north"), (135.0, "north"), (225.0, "south"), (315.0, "south")):
        x, z = ipolar(R_OUT + 3, deg)
        if ground_ok(f, x, z):
            i = chest(f, x, G + 1, z, facing)
            f.chest_loot[i] = CHEST_LOOT
            f.reserved[x, z] = True
    ox, oz = ipolar(R_OUT - 2, 4.0)
    tablet(f, "outer_tablet", ox, oz, "外の環の碑", sign_rot=8)
    # 追跡のできごとの巣（外の環の東南のはしの、壊れた柱のくぼみ）
    nx, nz = ipolar(R_OUT + 4, 8.0)
    f.put(nx, G, nz, block("white_concrete"))
    f.route["thief_den"] = (nx, G + 1, nz)
    f.reserved[nx, nz] = True
    f.story_zones.append({"id": "outer", "box": [700, G, 400, 742, G + 20, 464]})
    f.story_zones.append({"id": "lookout", "box": [lx - 14, G, lz - 26, lx + 14, G + 20, lz + 2]})


def circuits(f):
    """循環路：外の環の糸の泉・暗い橋の導管・中の環の結節"""
    for k, (cid, name, deg) in enumerate(CIRCUITS):
        wx, wz = ipolar(WELL_R, deg)
        nx, nz = ipolar(NODE_R, deg)
        # 糸の泉（暗い金属の台に、光る泉）
        f.put(wx, G + 1, wz, block("amemaru:thread_well", lit=True), thing(k, cid))
        f.reserved[wx, wz] = True
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if (dx or dz) and f.play[wx + dx, wz + dz]:
                    f.put(wx + dx, G, wz + dz, block("waxed_oxidized_cut_copper"))
        # 結節（中の環のふちの、黒い端子）
        f.put(nx, G + 1, nz, block("amemaru:thread_node", lit=False), thing(k, cid))
        f.reserved[nx, nz] = True
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if (dx or dz) and f.play[nx + dx, nz + dz]:
                    f.put(nx + dx, G, nz + dz, block("chiseled_polished_blackstone"))
        # 橋のまん中の導管（2マスごと。床にうめる。つながると光る）
        studs = []
        seen = set()
        r = R_OUT - RING_W - 3.0
        while r >= R_MID + RING_W + 3.0:
            x, z = ipolar(r, deg)
            if (x, z) not in seen and f.play[x, z] and f.style[x, z] == S_BRIDGE:
                seen.add((x, z))
                f.put(x, G, z, block("amemaru:core_conduit", lit=False))
                studs.append([x, G, z])
            r -= 2.0
        a = polar(WELL_R, deg)
        b = polar(NODE_R, deg)
        f.circuits.append({"id": cid, "name": name, "well": [wx, G + 1, wz], "node": [nx, G + 1, nz],
                           "from": [round(a[0], 2), round(a[1], 2)], "to": [round(b[0], 2), round(b[1], 2)], "studs": studs})
    mx, mz = polar((R_OUT + R_MID) / 2.0, 67.5)
    f.story_zones.append({"id": "circuit", "box": [int(mx) - 12, G, int(mz) - 12, int(mx) + 12, G + 16, int(mz) + 12]})


def middle_ring(f):
    """中の環：名のある魔物2体（北西・北東）・中継の灯（北）・宝箱・石板"""
    for k in range(32):
        deg = k * 11.25
        if any(abs(((deg - c[2]) + 180) % 360 - 180) < 6 for c in CIRCUITS):
            continue
        if min(abs(((deg - a) + 180) % 360 - 180) for a in (0, 90, 180, 270)) < 5:
            continue
        x, z = ipolar(R_MID + RING_W, deg)
        if ground_ok(f, x, z):
            pylon(f, x, z, G + 7)
    gx, gz = polar(R_MID, 225.0)
    f.guardians.append({"id": "great_warden", "enemy": "amemaru:ring_warden", "variant": "amemaru:great_warden",
                        "pos": [round(gx) + 0.5, G + 1, round(gz) + 0.5], "respawn_seconds": 300, "activation": 32, "pillar": -1})
    i = chest(f, int(round(gx)) - 2, G + 1, int(round(gz)) + 4, "north", "great_warden")
    f.chest_loot[i] = CHEST_LOOT
    vx, vz = polar(R_MID, 315.0)
    f.guardians.append({"id": "vanguard_captain", "enemy": "amemaru:sever_vanguard", "variant": "amemaru:vanguard_captain",
                        "pos": [round(vx) + 0.5, G + 1, round(vz) + 0.5], "respawn_seconds": 300, "activation": 32, "pillar": -1})
    i = chest(f, int(round(vx)) + 2, G + 1, int(round(vz)) + 4, "north", "vanguard_captain")
    f.chest_loot[i] = CHEST_LOOT
    waypoint(f, "middle", "中の環・北の灯", 444, G + 1, 257, 0)
    f.reserved[444, 257] = True
    tablet(f, "middle_tablet", 420, 255, "中の環の碑", sign_rot=0)
    tx, tz = ipolar(R_MID - 2, 30.0)
    tablet(f, "node_tablet", tx, tz, "結節の札", sign_rot=8)
    tablet(f, "well_tablet", 300, 700, "糸の泉の札", sign_rot=8)
    tablet(f, "circuit_tablet", 640, 640, "循環路の注意書き", sign_rot=8)
    x, z = ipolar(R_MID - 3, 160.0)
    if ground_ok(f, x, z):
        i = chest(f, x, G + 1, z, "east")
        f.chest_loot[i] = CHEST_LOOT
    f.story_zones.append({"id": "middle", "box": [404, G, 248, 460, G + 20, 270]})


def record_room(f):
    """記録の間：くもった結晶の壁の小さな間。古代記録「リンク・コアの声（断片）」の台"""
    x0, z0, x1, z1 = RECORD_BOX
    # 入口は北の面（中の環からの道）
    shell_walls(f, RECORD_BOX, G - 2, G + 12, doors=[(428, G + 1, z0 - 1, 436, G + 8, z0 - 1)], mat="calcite",
                band="amethyst_block")
    flat_roof(f, RECORD_BOX, G + 13, mat="polished_deepslate", oculus=(432, 298, 4))
    light_row(f, x0 + 4, z0 + 4, x1 - 4, z1 - 4, G + 12, step=10)
    rx, rz = 432, z0 + 12
    f.put(rx, G + 1, rz, block("amemaru:core_record", facing="north"), thing(0, "core_voice"))
    f.reserved[rx, rz] = True
    for (bx, bz) in ((rx - 4, rz), (rx + 4, rz)):
        f.put(bx, G + 1, bz, block("amethyst_block"))
        f.put(bx, G + 2, bz, block("amethyst_cluster", facing="up", waterlogged=False))
        f.reserved[bx, bz] = True
    f.relics.append({"id": "core_voice", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:story/f19_core_voice_read",
                     "event": "amemaru:floor19/core_voice", "record": "amemaru:f19_core_voice"})
    tablet(f, "record_tablet", x0 + 6, z1 - 6, "記録の間の札", sign_rot=4)
    i = chest(f, x1 - 4, G + 1, z0 + 4, "west")
    f.chest_loot[i] = DEEP_LOOT
    f.story_zones.append({"id": "record", "box": [x0, G, z0, x1, G + 12, z1]})


def hidden_room(f):
    """環の裏の小部屋（隠し）：中の環の内がわの、壊れた手すりの先の細い道の奥"""
    x0, z0, x1, z1 = HIDDEN_BOX
    shell_walls(f, HIDDEN_BOX, G - 2, G + 7, doors=[(x1 + 1, G + 1, 432, x1 + 1, G + 2, 432)], mat="polished_deepslate",
                band="amethyst_block")
    flat_roof(f, HIDDEN_BOX, G + 8)
    f.put(573, G + 7, 432, lantern(True))
    i = chest(f, x0 + 2, G + 1, z0 + 3, "east")
    f.chest_loot[i] = DEEP_LOOT
    tablet(f, "hidden_tablet", x0 + 3, z1 - 3, "環の裏の書きつけ", sign_rot=8)
    f.story_zones.append({"id": "hidden", "box": [x0, G, z0, x1, G + 8, z1]})


def forecourt(f):
    """守護領域の前庭：中継の灯・休み処・選ぶ宝箱・注意書き（ボスの手がかり）"""
    x0, z0, x1, z1 = FORE
    waypoint(f, "forecourt", "前庭の灯", 412, G + 1, 590, 180)
    f.reserved[412, 590] = True
    campfire(f, "forecourt_rest", 452, 590)
    i = chest(f, 458, G + 1, 570, "west")
    f.chest_loot[i] = "amemaru:chests/floor19_choice_medicine"
    f.chest_choice[i] = "forecourt"
    i = chest(f, 458, G + 1, 566, "west")
    f.chest_loot[i] = "amemaru:chests/floor19_choice_tools"
    f.chest_choice[i] = "forecourt"
    tablet(f, "boss_tablet", 408, 570, "守護領域の注意書き", sign_rot=4)
    tablet(f, "gates_tablet", 416, 562, "四門の銘", sign_rot=4)
    for (px, pz) in ((x0 + 2, z0 + 2), (x1 - 2, z0 + 2)):
        pylon(f, px, pz, G + 10)
    f.story_zones.append({"id": "forecourt", "box": [x0, G, z0, x1, G + 20, z1]})


def domain(f):
    """守護領域：南の道（封印）・四門の環・中枢の扉の塔・門の間4つ"""
    x0, z0, x1, z1 = DOM_ROAD
    # 南の道の両わきの壁と、封印
    for z in range(z0 + 8, z1 + 1):
        for x in (x0 - 1, x1 + 1):
            for y in range(G + 1, G + 11):
                f.put(x, y, z, block("waxed_oxidized_cut_copper") if y - G in (5, 10) else block("polished_blackstone_bricks"))
            f.wall_cols[x, z] = True
            f.reserved[x, z] = True
    for x in range(x0, x1 + 1):
        for y in range(G + 1, G + 10):
            f.put(x, y, SEAL_Z, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                   "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, SEAL_Z))
        f.reserved[x, SEAL_Z] = True
    for x in range(x0 - 1, x1 + 2):
        f.put(x, G + 10, SEAL_Z, block("polished_blackstone_bricks"))
    sign(f, x0 + 1, G + 1, SEAL_Z + 3, 0, ["守護領域", "", "循環路4本と", "名のある魔物"])
    f.reserved[x0 + 1, SEAL_Z + 3] = True
    # 四門の環：まわりに柱の輪と、床の四色の線
    cx, cz = C
    for k in range(32):
        a = 2.0 * math.pi * k / 32
        x, z = int(round(cx + math.cos(a) * (HALL_R - 2))), int(round(cz + math.sin(a) * (HALL_R - 2)))
        deg = math.degrees(a) % 360
        if min(abs(((deg - d) + 180) % 360 - 180) for d in (45, 135, 225, 315, 90)) < 9:
            continue
        if f.play[x, z]:
            pylon(f, x, z, G + 12)
    for x in range(cx - HALL_R, cx + HALL_R + 1):
        for z in range(cz - HALL_R, cz + HALL_R + 1):
            d = math.hypot(x - cx, z - cz)
            if 37.4 <= d <= 38.6 and f.play[x, z] and not f.reserved[x, z]:
                f.put(x, G, z, block("waxed_oxidized_cut_copper"))
            elif 20.4 <= d <= 21.4 and f.play[x, z] and not f.reserved[x, z]:
                f.put(x, G, z, block("chiseled_deepslate"))
    tower(f)
    for k, (gid, name, keeper, sx, sz) in enumerate(GATES):
        chamber(f, k, gid, name, keeper, sx, sz)
    f.story_zones.append({"id": "domain", "box": [cx - HALL_R, G, cz - HALL_R, cx + HALL_R, G + 30, cz + HALL_R]})


def tower(f):
    """中枢の扉の塔：暗い金属の四角い塔。南の面に中枢の扉（四門突破で開く）。中に出口の円と次の階への円"""
    x0, z0, x1, z1 = TOWER
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            if not edge:
                continue
            f.wall_cols[x, z] = True
            f.reserved[x, z] = True
            for y in range(G + 1, TOWER_TOP):
                door = z == DOOR_Z and 428 <= x <= 436 and y <= G + 10
                if door:
                    f.put(x, y, z, block("amemaru:core_door"))
                    continue
                corner = x in (x0, x1) and z in (z0, z1)
                f.put(x, y, z, block("polished_basalt", axis="y") if corner else
                      block("waxed_oxidized_cut_copper") if (y - G) % 6 == 0 else block("polished_blackstone_bricks"))
    flat_roof(f, (x0 + 1, z0 + 1, x1 - 1, z1 - 1), TOWER_TOP, mat="polished_deepslate", oculus=(432, 432, 3))
    f.door = {"box": [428, G + 1, DOOR_Z, 436, G + 10, DOOR_Z], "block": "amemaru:core_door"}
    # 扉のまわりの金の枠（結晶の縁）
    for y in range(G + 1, G + 13):
        for x in (427, 437):
            f.put(x, y, DOOR_Z, block("crying_obsidian") if y % 3 == 0 else block("amethyst_block"))
    for x in range(427, 438):
        f.put(x, G + 11, DOOR_Z, block("amethyst_block"))
        f.put(x, G + 12, DOOR_Z, block("crying_obsidian") if x % 2 else block("amethyst_block"))
    # 中：出口の円と、次の階への円。まん中に細い光の柱
    exc, ezc = 426, 430
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, G, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("amethyst_block"))
                    f.reserved[x, z] = True
    f.exit_circle = (exc, ezc)
    f.put(432, G + 1, 438, block("end_rod", facing="up"))
    f.noa = [432.5, G + 1, DOOR_Z + 4.5, 0.0]


def chamber(f, k, gid, name, keeper, sx, sz):
    """門の間：まるい間（半径22）のまわりの壁。まん中から遠い x の面に門（結界）。門ごとの仕掛けの印"""
    cx, cz = C[0] + sx * GATE_D, C[1] + sz * GATE_D
    dark, accent = GATE_COLORS[gid]
    gate_x = cx + sx * (CHAMBER_R + 1)
    for x in range(cx - CHAMBER_R - 2, cx + CHAMBER_R + 3):
        for z in range(cz - CHAMBER_R - 2, cz + CHAMBER_R + 3):
            d = math.hypot(x - cx, z - cz)
            if not (CHAMBER_R + 0.5 < d <= CHAMBER_R + 1.9):
                continue
            # 道（まん中の方）の口
            toward = (x - cx) * -sx + (z - cz) * -sz
            if toward > 0 and abs((x - cx) * sz - (z - cz) * sx) / math.sqrt(2) <= 3.6:
                continue
            f.wall_cols[x, z] = True
            f.reserved[x, z] = True
            for y in range(G + 1, G + 12):
                f.put(x, y, z, block(dark) if (y - G) % 5 == 0 else block("polished_blackstone_bricks"))
    # 門の枠と結界
    seal = {"box": [gate_x, G + 1, cz - 4, gate_x, G + 9, cz + 4], "block": "amemaru:gate_seal"}
    for z in range(cz - 6, cz + 7):
        for y in range(G + 1, G + 13):
            inside = cz - 4 <= z <= cz + 4 and y <= G + 9
            if inside:
                f.put(gate_x, y, z, block("amemaru:gate_seal", gate=k, open=False))
            else:
                f.put(gate_x, y, z, block(accent) if (y + z) % 2 else block(dark))
        f.wall_cols[gate_x, z] = True
        f.reserved[gate_x, z] = True
    # 床の模様（門の色の輪）
    for x in range(cx - CHAMBER_R, cx + CHAMBER_R + 1):
        for z in range(cz - CHAMBER_R, cz + CHAMBER_R + 1):
            d = math.hypot(x - cx, z - cz)
            if 15.4 <= d <= 16.4 and f.play[x, z] and not f.reserved[x, z]:
                f.put(x, G, z, block(dark))
            elif d <= 1.2 and f.play[x, z]:
                f.put(x, G, z, block(accent))
    marks = []
    if gid == "sever":
        # 結び杭（4本）
        for (dx, dz) in ((-12, 0), (12, 0), (0, -12), (0, 12)):
            x, z = cx + dx, cz + dz
            f.put(x, G, z, block("chiseled_polished_blackstone"))
            f.put(x, G + 1, z, block("chain", axis="y", waterlogged=False))
            f.put(x, G + 2, z, block("chain", axis="y", waterlogged=False))
            f.put(x, G + 3, z, block("red_nether_bricks"))
            f.reserved[x, z] = True
            marks.append([x, G + 1, z])
        f.boss_marks["knots"] = marks
    elif gid == "oblivion":
        # 四色の印（床の円）
        for (dx, dz, color) in ((-11, -11, "red"), (11, -11, "blue"), (11, 11, "yellow"), (-11, 11, "lime")):
            x, z = cx + dx, cz + dz
            for xx in range(x - 3, x + 4):
                for zz in range(z - 3, z + 4):
                    if math.hypot(xx - x, zz - z) <= 2.6 and f.play[xx, zz]:
                        f.put(xx, G, zz, block(color + "_concrete"))
            marks.append([x, G + 1, z])
        f.boss_marks["sigils"] = marks
    elif gid == "silence":
        # 鳴らない鐘（4つ。柱の上）
        for j, (dx, dz) in enumerate(((-12, 0), (12, 0), (0, -12), (0, 12))):
            x, z = cx + dx, cz + dz
            f.put(x, G + 1, z, block("amemaru:silent_bell"), thing(j, "silence"))
            f.reserved[x, z] = True
            marks.append([x, G + 1, z])
        f.boss_marks["bells"] = marks
    elif gid == "null":
        # 力の台（赤）と守りの台（青）
        for (dx, mat) in ((-9, "redstone_block"), (9, "lapis_block")):
            x, z = cx + dx, cz
            for xx in range(x - 2, x + 3):
                for zz in range(z - 2, z + 3):
                    if math.hypot(xx - x, zz - z) <= 2.3 and f.play[xx, zz]:
                        f.put(xx, G, zz, block(mat))
            marks.append([x, G + 1, z])
        f.boss_marks["pedestals"] = marks
    f.gates.append({"id": gid, "name": name, "keeper": keeper, "center": [cx + 0.5, G + 1, cz + 0.5], "radius": CHAMBER_R,
                    "seal": seal})


def rails(f):
    """外殻のふち（壁のない所だけ。暗い金属の手すりに、ときどき青い灯）。環の裏の小部屋への細い道のところは、手すりがない"""
    land = f.play.copy()
    void = ~f.play
    xs, zs = np.nonzero(land & ~f.reserved)
    for x, z in zip(xs.tolist(), zs.tolist()):
        if 581 <= x <= 603 and 431 <= z <= 433:
            continue
        y = int(f.fh[x, z]) + 1
        open_side = False
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, nz = x + dx, z + dz
            if not (0 <= nx < SIZE and 0 <= nz < SIZE) or (void[nx, nz] and not f.wall_cols[nx, nz]
                                                         and f.get(nx, y, nz) is None and f.get(nx, y + 1, nz) is None):
                open_side = True
                break
        if not open_side:
            continue
        if f.name_at(x, y, z) is not None:
            continue
        if (x + z) % 13 == 0:
            f.put(x, y, z, block("polished_blackstone_bricks"))
            f.put(x, y + 1, z, lantern())
        else:
            f.put(x, y, z, wall())


# ================================================================ 敵の湧く所

SPAWNS = [
    # 外殻の縁・南の道
    ("landing_warden", "ring_warden", 432, G + 1, 752, 4, 1, 120, (1, 1), 24),
    # 白の軍勢の集結地
    ("yard_host_w", "white_host", 414, G + 1, 668, 10, 4, 70, (2, 3), 30),
    ("yard_host_e", "white_host", 450, G + 1, 668, 10, 4, 70, (2, 3), 30),
    ("yard_host_n", "white_host", 432, G + 1, 640, 8, 3, 80, (2, 2), 28),
    ("yard_vanguard", "sever_vanguard", 432, G + 1, 690, 8, 1, 110, (1, 1), 26),
    # 外の環
    ("outer_warden_se", "ring_warden", 644, G + 1, 644, 6, 1, 110, (1, 1), 26),
    ("outer_warden_sw", "ring_warden", 220, G + 1, 644, 6, 1, 110, (1, 1), 26),
    ("outer_warden_nw", "ring_warden", 220, G + 1, 220, 6, 1, 110, (1, 1), 26),
    ("outer_warden_ne", "ring_warden", 644, G + 1, 220, 6, 1, 110, (1, 1), 26),
    ("outer_host_e", "white_host", 732, G + 1, 470, 6, 3, 90, (2, 2), 26),
    ("outer_host_w", "white_host", 132, G + 1, 400, 6, 3, 90, (2, 2), 26),
    # 循環路の橋（断絶の尖兵が、糸を運ぶ人を待ちぶせる）
] + [("bridge_%s" % cid, "sever_vanguard", None, G + 1, None, 4, 1, 120, (1, 1), 24) for cid, _n, _d in CIRCUITS] + [
    # 中の環
    ("middle_warden_s", "ring_warden", 432, G + 1, 607, 6, 1, 110, (1, 1), 26),
    ("middle_warden_e", "ring_warden", 607, G + 1, 470, 6, 1, 110, (1, 1), 26),
    ("middle_warden_w", "ring_warden", 257, G + 1, 400, 6, 1, 110, (1, 1), 26),
    ("middle_host_n", "white_host", 400, G + 1, 260, 6, 3, 90, (2, 2), 26),
    ("middle_host_e", "white_host", 600, G + 1, 380, 6, 3, 90, (2, 2), 26),
    ("middle_host_w", "white_host", 266, G + 1, 486, 6, 3, 90, (2, 2), 26),
    ("middle_vanguard_s", "sever_vanguard", 360, G + 1, 590, 6, 2, 100, (1, 2), 26),
    # 記録の間・前庭
    ("record_warden", "ring_warden", 432, G + 1, 300, 6, 1, 120, (1, 1), 24),
    ("fore_host", "white_host", 432, G + 1, 578, 8, 3, 90, (2, 2), 26),
]

DAILY = {
    "yard_host_w": [{}, {"center": (408, 676)}, {"center": (420, 656), "group": [3, 3]}],
    "outer_warden_se": [{}, {"center": (654, 640)}, {"center": (636, 652), "group": [1, 2]}],
    "middle_host_n": [{}, {"center": (412, 262)}, {"center": (390, 264), "group": [2, 3]}],
    "middle_vanguard_s": [{}, {"center": (370, 596)}, {"center": (350, 586), "group": [2, 2]}],
}


def spawn_zones(f):
    out = []
    bridges = {c[0]: c[2] for c in CIRCUITS}
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if x is None:
            cid = id_.split("_", 1)[1]
            x, z = ipolar((R_OUT + R_MID) / 2.0, bridges[cid])
        if not f.play[x, z]:
            raise SystemExit("湧く所が外殻の上でない：%s %s" % (id_, (x, z)))
        zone = {"id": id_, "enemy": "amemaru:" + enemy, "center": [x, y, z], "radius": radius, "max": max_,
                "respawn_seconds": respawn, "group": list(group), "activation": activation}
        daily = DAILY.get(id_)
        if daily:
            days = []
            for d in daily:
                e = {}
                if "center" in d:
                    dx, dz = d["center"]
                    if not f.play[dx, dz]:
                        raise SystemExit("日替わりの湧く所が外殻の上でない：%s %s" % (id_, (dx, dz)))
                    e["center"] = [dx, y, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板）

GUIDE_TEXT = ("外殻の縁の碑。「ここより先は、リンク・コアの外殻。世界中の糸が、ここへ流れ着く」"
              "\n古い碑文の下に、新しい走り書き。「環の道を、ぐるりとまわれ。泉で糸を受け取り、暗い橋を渡って、結節につなげ」"
              "\n「白い兵が、南の広場に集まっている。……街の方を、向いている」")
YARD_TEXT = ("集結地の札。白い兵の足あとが、隊列の形のまま残っている。"
             "\n「白の軍勢は、群れて固まると硬い。ばらして打て。旗手が倒れれば、群れは散る」")
OUTER_TEXT = ("外の環の碑。「この環は、糸を運ぶ道。かつては、どの橋にも光が流れていた」"
              "\n「いまは、ほとんどが暗い。……暗い橋の上に長くいると、心が薄れていく」")
LOOKOUT_TEXT = ("北の見張り台の札。「ここから、外殻のすべての環が見える」"
                "\n「まん中の塔に、中枢の扉。扉を守る四つの門。……四つは、同時に破らなければ閉じ直す」")
WELL_TEXT = ("糸の泉の札。「泉に触れれば、光の糸がひとすじ手に入る。ひとりに、ひとすじ」"
             "\n「糸は、その泉の橋の上でしか運べない。橋を外れると、ほどけて泉へ帰る」"
             "\n「泉の守り霊が、運ぶ人についてくる。守り霊は、断ちの刃を一度だけ受け止める」")
CIRCUIT_TEXT = ("循環路の注意書き。「断絶の尖兵は、糸を運ぶ人を先にねらう。断ちの刃に当たれば、糸は切れる」"
                "\n「運ぶ人を、仲間が守れ。暗がりで心が薄れたら、仲間のそばでしゃがんで結び直せ」")
NODE_TEXT = ("結節の札。「糸を結節に結べば、橋に光が戻る。光が戻るたびに、街の結晶も、少しだけ明るくなる」"
             "\n「守護領域の封印は、橋が四本つながるまで開かない」")
MIDDLE_TEXT = ("中の環の碑。「この環の内に、守護領域。古代の防衛機構が、今も中枢を守っている」"
               "\n「北西に大いなる環の守り手、北東に断絶の尖兵長。……どちらも、封印のかぎを持つ」")
RECORD_TEXT = ("記録の間の札。「この間には、コアの声の記録が残る。とぎれとぎれで、ほとんど読めない」"
               "\n「……読めた者は、その声を、忘れないでほしい」")
HIDDEN_TEXT = ("環の裏の書きつけ。「手すりの切れ目から、ここへ来た。だれも来ない、環の裏」"
               "\n「耳をすませると、遠くで脈の音がする。……塔が、生きているみたいだった」")
BOSS_TEXT = ("守護領域の注意書き。守護領域の四門の環に入ると、守護領域の核が、四つの門の間に門の番人を呼ぶ。"
             "\n番人を倒すと、膝をつき、その門が開く。最初の門が開いてから五分のうちに、四つの門がすべて開けば、四門突破。"
             "\n間に合わなければ、番人は立ち上がり、門は閉じ直す。……四つの隊に分かれて、少しずつ削り、合図でいっせいに倒せ")
GATES_TEXT = ("四門の銘。「北西に断絶の門。北東に忘却の門。南東に静寂の門。南西に零化の門」"
              "\n「断絶の門番は糸を切り、忘却の門番は記憶を消し、静寂の門番は音を止め、零化の門番は力を無にする」"
              "\n「四つの門が開くとき、中枢の扉もまた開く」")


def route_json(f):
    lx, ly, lz = f.route["landing_rest"]
    kx, ky, kz = f.route["lookout_rest"]
    fx, fy, fz = f.route["forecourt_rest"]
    tabs = [("guide_tablet", "外殻の縁の碑", GUIDE_TEXT), ("yard_tablet", "集結地の札", YARD_TEXT),
            ("outer_tablet", "外の環の碑", OUTER_TEXT), ("lookout_tablet", "北の見張り台の札", LOOKOUT_TEXT),
            ("well_tablet", "糸の泉の札", WELL_TEXT), ("circuit_tablet", "循環路の注意書き", CIRCUIT_TEXT),
            ("node_tablet", "結節の札", NODE_TEXT), ("middle_tablet", "中の環の碑", MIDDLE_TEXT),
            ("record_tablet", "記録の間の札", RECORD_TEXT), ("hidden_tablet", "環の裏の書きつけ", HIDDEN_TEXT),
            ("boss_tablet", "守護領域の注意書き", BOSS_TEXT), ("gates_tablet", "四門の銘", GATES_TEXT)]
    bx, by, bz = f.route["beacon"]
    return {
        "rest_spots": [{"id": "landing", "name": "縁のたき火", "pos": [lx, ly, lz], "radius": 6.0},
                       {"id": "lookout", "name": "北の見張り台のたき火", "pos": [kx, ky, kz], "radius": 6.0},
                       {"id": "forecourt", "name": "前庭のたき火", "pos": [fx, fy, fz], "radius": 6.0}],
        "tablets": [{"pos": list(f.route[key]), "title": title, "text": text} for key, title, text in tabs],
        "chases": [{
            "id": "thread_thief", "name": "糸をくわえた白い影", "enemy": "amemaru:white_host",
            "variant": "amemaru:thread_thief",
            "spots": [spot(R_OUT, 30.0), spot(R_OUT, 45.0), spot(R_OUT, 55.0)],
            "den": list(f.route["thief_den"]), "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 380,
            "items": [{"item": "amemaru:pulse_crystal", "count": 2}, {"item": "amemaru:null_facet", "count": 2}],
            "escaped": "%sは、外の環の柱のくぼみへ、すうっと消えていった……",
            "caught": "%sがほどけた！ くわえていた糸くずが、きらきらと散った",
        }],
        "defenses": [{
            "id": "beacon_guard", "name": "集結地の灯台の守り", "altar": [bx, by, bz], "radius": 30, "reach": 8,
            "seconds": 60, "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:white_host", "count": 4},
                      {"at": 10, "enemy": "amemaru:sever_vanguard", "count": 1},
                      {"at": 20, "enemy": "amemaru:white_host", "count": 4},
                      {"at": 30, "enemy": "amemaru:ring_warden", "count": 1},
                      {"at": 40, "enemy": "amemaru:white_host", "count": 5}],
            "spawns": [[412, G + 1, 650], [452, G + 1, 650], [412, G + 1, 686], [452, G + 1, 686]],
            "exp": 460,
            "items": [{"item": "amemaru:pulse_crystal", "count": 2}, {"item": "amemaru:null_facet", "count": 3}],
            "start": "灯台を守れ！ %s秒、白の軍勢に灯を消させるな",
            "done": "%sを守りきった！ 灯台の青い灯が、街の方角を照らしている",
            "failed": "%sの灯が、白く塗りつぶされてしまった……",
        }],
        "scatter": {"guardian": "host_bearer", "enemy": "amemaru:white_host", "seconds": 600,
                    "message": "白の軍勢の旗手が倒れると、集結地の白い兵たちは、隊列をくずして外の環の方へ散っていった……"},
    }


# ================================================================ 階の定義

def core_json(f):
    return {
        "circuits": f.circuits,
        "need": 4,
        "carry_range": 6.0,
        "end_range": 10.0,
        "erosion_width": 4.0,
        "erosion_seconds": 6,
        "erosion_stacks": 3,
        "fade_seconds": 20,
        "cp": 40,
        "spirit_range": 8.0,
        "ward_seconds": 20,
        "door": f.door,
        "noa": f.noa,
        "gates": f.gates,
        "hall": [C[0] + 0.5, G + 1, C[1] + 0.5, HALL_R],
        "window_seconds": [1200, 600, 420, 300],
    }


def floor_json(f):
    cx, cz = C
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    f.boss_marks["center"] = [[cx, G + 1, cz]]
    f.boss_marks["gates"] = [[int(g["center"][0]), G + 1, int(g["center"][2])] for g in f.gates]
    return {
        "_comment": "塔の19階「リンク・コアの守護領域」（tools/mapgen/build_floor19.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 4,
        "name": "リンク・コアの守護領域",
        "chapter_title": "第4章　忘却された神域",
        "recommended_level": [76, 83],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor19/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:gate_core",
            "name": "守護領域の四門",
            "spawn": {"pos": [cx + 0.5, G + 21, cz + 0.5], "yaw": 180},
            "arena": {"center": [cx + 0.5, G + 1, cz + 0.5], "radius": 118.0, "y_min": G - 2, "y_max": G + 40},
            "seal": [[min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)]],
            "start_radius": 52,
            "respawn_seconds": 180,
            "max_players": 30,
            "hp_min_players": 2,
            "hp_per_extra_player": 0.45,
            "attack_per_extra_player": 0.05,
            "pace_per_extra_player": 0.03,
            "enrage_seconds": 1800,
            "exit": {"center": [exc + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
            "next": {"center": [exc + NEXT_DX + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
        },
        "pillars": [],
        "pillars_done": "四本の循環路に光が戻った。守護領域の封印が、ほどけていく……",
        "spawns": spawn_zones(f),
        "guardians": sorted(f.guardians, key=lambda g: g["id"]),
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 虚空に浮かぶ外殻（暗い青。遠くは虚空の闇に沈む）
        "environment": {"fog": [64, 260], "fog_color": "#1A2233", "sky": "core", "weather": "threads"},
        "abyss_y": ABYSS,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "circuits+guardians",
        "core": core_json(f),
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.wall_cols = np.zeros((SIZE, SIZE), dtype=bool)
    f.circuits = []
    f.gates = []
    f.door = None
    f.noa = None
    layout(f)
    carve(f)
    landing(f)
    yard(f)
    outer_ring(f)
    circuits(f)
    middle_ring(f)
    record_room(f)
    hidden_room(f)
    forecourt(f)
    domain(f)
    undersides(f)
    rails(f)
    finalize(f)
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, FLOOR)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor19") if out else os.path.join(RES, "structures", "map", "floor19")
    json_path = os.path.join(out, "floor19.json") if out else os.path.join(RES, "amemaru", "floors", "floor19.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "循環路:", [c["id"] for c in f.circuits],
          "導管:", sum(len(c["studs"]) for c in f.circuits), "門:", [g["id"] for g in f.gates])
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor19_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (12, 16, 30)
    colors = {S_SHELL: (70, 76, 92), S_PLATE: (96, 100, 112), S_WHITE: (232, 232, 236), S_DOMAIN: (84, 92, 116),
              S_BRIDGE: (40, 44, 60), S_RECORD: (170, 150, 200), S_GATE: (120, 70, 90)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    rgb[f.wall_cols & ~f.play] = (150, 120, 80)
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"ring_warden": (230, 180, 60), "sever_vanguard": (255, 80, 80), "white_host": (255, 255, 255)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    core = data["core"]
    for c in core["circuits"]:
        for (x, _y, z) in c["studs"]:
            dr.point((x * scale, z * scale), fill=(0, 220, 255))
        x, _, z = c["well"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(0, 255, 200), width=2)
        x, _, z = c["node"]
        dr.rectangle(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 220, 0), width=2)
    for g in core["gates"]:
        x, _, z = g["center"]
        dr.ellipse(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 60, 160), width=3)
    b = core["door"]["box"]
    dr.rectangle((b[0] * scale, (b[2] - 1) * scale, b[3] * scale, (b[5] + 1) * scale), outline=(255, 90, 160), width=3)
    for c in data["chests"]:
        x, _, z = c["pos"]
        dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(200, 100, 0), width=2)
    for g in data["guardians"]:
        x, _, z = g["pos"]
        dr.rectangle(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 0, 0), width=3)
    for w in data["waypoints"]:
        x, _, z = w["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(0, 120, 255), width=3)
    for r in data["relics"]:
        x, _, z = r["pos"]
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(200, 160, 255), width=2)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 200, 200), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
