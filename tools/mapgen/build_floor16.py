"""塔の16階「天空の回廊」の地形と道中とボスの止まり木を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor16.json）を
書き出す（12月6日。Phase 8 その15。第4章「忘却された神域」のはじめ）。

Phase 0-A 9章の16階（確定）：雲海の上に浮かぶ回廊。途切れた橋と風の流れ。世界の縁の方角を見ると、空が古代文字の壁で終わっている（伏線4）。
雑魚は天翼兵・雲鯨の幼体・風切りの残響・白の伝令（倒すとNULLの短い言葉が聞こえる）。ボスは天門の双翼アルエとルエ（2体1組で、10秒以内に
両方を倒さないと互いを蘇らせる）。ギミックは光の橋（橋の両端に人が立つと橋が現れる。誰かが残って橋を支え、仲間を先へ送る）。古代記録は
「NULLの起動記録」。物語は16日目（天門はギルドの鍵に応えず、ノアが触れると開く。NULLが初めて全員に語りかける）。ロストの侵食：空の
一部が真っ白。

使い方:
  python3 tools/mapgen/build_floor16.py                        # Modの structures/map/floor16/ と floors/floor16.json を書き直す
  python3 tools/mapgen/build_floor16.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月6日【補完】。docs/phase8_sky.md）：
  - 864×864、高さ128。岩の殻はない（空の階）。島と回廊の床は y40（立つのは 41）。雲鯨の浅瀬だけ y34。雲海の面は y28（クライアントが
    描く）。y22（奈落 abyss_y）より下へ落ちると、中継の灯か入口へ戻される
  - 区画（13）：雲間の降り口（南。休み処）→ 始まりの回廊（はじめの光の橋と、先駆けの風）→ 風見の島（まん中の南。中継の灯・防衛）→
    風の谷（西。上昇気流と風の柱。灯の橋 west の先に古い管理室〈NULLの起動記録〉）・雲鯨の浅瀬（東。一段低い。灯の橋 east の先に
    雲鯨の母の淵）→ 大裂け目（中継の岩をはさむ2つの橋。灯の橋 rift_n）→ 天翼兵の宿営（中継の灯・双翼の天翼長・追跡）→
    白い空（北東。ロストの侵食。奥の宝箱）→ 縁の見張り台（東のはし。世界の縁の碑）・風切りの回廊（北。横風。灯の橋 gale）→
    天門前の広場（中継の灯・選ぶ宝箱・天門）→ 双翼の止まり木（ボス）。隠れた岩棚（風の谷の上昇気流の上）
  - 光の橋（sky.bridges）：台 a と台 b の上に人が立つと、橋が架かる（tower/sky/SkyService）。灯の橋（required）4つを、その日のうちに
    架けると天門の枠の灯がそろう。封印は「灯の橋（みんな。その日のうち）＋名のある魔物3体（人ごと）」（bridges+guardians）
  - 天門（sky.gate）：天門前の広場の北。ギルドの鍵で鍵穴に触れると、ノアの場面（物語フラグ ch4/heaven_gate で開く）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・書き出す）を借りる（FLOOR と SIZE を16階に。岩を詰める rock_fill は使わない）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 16
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、16階の印で置く
b11.SIZE = 864             # 16階は 864×864
from build_floor11 import (Floor, Rand, block, carve, chest, finalize, return_circle,  # noqa: E402
                           save_pieces, sign, thing, waypoint, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G = b11.G
LOW = G - 6                # 雲鯨の浅瀬の床
CLOUD_Y = G - 12           # 雲海の面（クライアントが描く）
ABYSS = G - 18             # これより下へ落ちると戻される
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor16_sky"
DEEP_LOOT = "amemaru:chests/floor16_deep"

R = Rand(1616)

# 空の島の岩（白い石灰岩と、淡い砂岩・苔のない石）
b11.ROCK = [("calcite", 30), ("smooth_stone", 14), ("diorite", 14), ("polished_diorite", 10), ("andesite", 12), ("tuff", 10),
            ("smooth_sandstone", 10)]
ISLE = [("smooth_quartz", 18), ("calcite", 26), ("polished_diorite", 18), ("smooth_stone", 16), ("white_terracotta", 10),
        ("moss_block", 6), ("grass_block", 6)]
WALK = [("smooth_quartz", 40), ("quartz_bricks", 26), ("chiseled_quartz_block", 4), ("calcite", 20), ("polished_diorite", 10)]
LANDING = [("polished_andesite", 20), ("smooth_stone", 26), ("calcite", 26), ("stone_bricks", 16), ("smooth_quartz", 12)]
VALLEY = [("smooth_sandstone", 22), ("calcite", 24), ("diorite", 16), ("polished_diorite", 14), ("grass_block", 14), ("moss_block", 10)]
SHALLOWS = [("white_concrete_powder", 26), ("snow_block", 22), ("calcite", 22), ("smooth_quartz", 14), ("light_blue_concrete_powder", 8),
            ("white_wool", 8)]
CAMP = [("smooth_stone", 22), ("polished_andesite", 18), ("stone_bricks", 20), ("smooth_quartz", 20), ("gravel", 8), ("calcite", 12)]
ARCHIVE = [("polished_deepslate", 26), ("deepslate_tiles", 22), ("smooth_quartz", 26), ("calcite", 26)]
PLAZA = [("smooth_quartz", 30), ("quartz_bricks", 26), ("gold_block", 2), ("calcite", 22), ("chiseled_quartz_block", 6),
         ("polished_diorite", 14)]
ARENA_FLOOR = [("smooth_quartz", 30), ("quartz_bricks", 22), ("calcite", 22), ("polished_diorite", 12), ("chiseled_quartz_block", 6),
               ("white_concrete", 8)]
WHITE = b11.WHITE

S_ISLE, S_WALK, S_LANDING, S_VALLEY, S_SHALLOWS, S_CAMP, S_ARCHIVE, S_PLAZA, S_ARENA, S_WHITE = 71, 72, 73, 74, 75, 76, 77, 78, 79, 80
b11.STYLE_TABLE.update({S_ISLE: ISLE, S_WALK: WALK, S_LANDING: LANDING, S_VALLEY: VALLEY, S_SHALLOWS: SHALLOWS, S_CAMP: CAMP,
                        S_ARCHIVE: ARCHIVE, S_PLAZA: PLAZA, S_ARENA: ARENA_FLOOR, S_WHITE: WHITE})

ENTRY = (432, 826)                  # 戻りの円
LANDING_BOX = (392, 776, 472, 840)  # 雲間の降り口
CORRIDOR = (425, 724, 439, 776)     # 始まりの回廊（南のはしは z 724）
FIRST_NORTH = (420, 676, 444, 694)  # はじめの光の橋の北のたもと
HUB = (432, 630, 40)                # 風見の島
VALLEY_BOX = (150, 570, 330, 700)   # 風の谷
VALLEY_PERCH = (204, 556, 222, 568) # 風の谷の北の岩棚（上昇気流で上がる。先駆けの風の口）
ARCHIVE_BOX = (196, 470, 268, 520)  # 古い管理室の島
SHALLOWS_BOX = (572, 560, 780, 700) # 雲鯨の浅瀬（一段低い）
LAIR_BOX = (676, 470, 760, 530)     # 雲鯨の母の淵（浅瀬と同じ高さ）
RIFT_S = (412, 556, 452, 572)       # 大裂け目の南のはし
RIFT_ROCK = (432, 512, 12)          # 大裂け目の中継の岩
RIFT_N = (412, 450, 452, 470)       # 大裂け目の北のはし
CAMP_BOX = (372, 380, 492, 450)     # 天翼兵の宿営
WHITE_BOX = (600, 300, 760, 440)    # 白い空
LOOKOUT_BOX = (790, 384, 830, 428)  # 縁の見張り台
GALE = (429, 296, 435, 379)         # 風切りの回廊（細い。幅7）
PLAZA_C = (432, 230, 30)            # 天門前の広場
GATE_Z = 199                        # 天門の壁
SEAL_Z = 178                        # 止まり木の封印
PASS = (426, 158, 438, 203)         # 天門から止まり木への道（広場と止まり木に重ねる）
ARENA = (432, 110)                  # 双翼の止まり木のまん中
ARENA_R = 52
HIDDEN = (166, 630, 182, 650)       # 隠れた岩棚（風の谷の上昇気流の上）
HIDDEN_Y = G + 14


def sky_thing(index, group):
    return Compound({"id": String("amemaru:floor_thing"), "floor": Int(FLOOR), "index": Int(index), "group": String(group)})


# ================================================================ 2Dの形

def isle(f, cx, cz, r, style=S_ISLE, floor=G):
    b11.carve_disk(f, cx, cz, r, floor=floor, ceil=40, style=style)


def rect(f, box, style, r=0, floor=G):
    """長四角の島（r があると、四つの角を半径 r の円で落とし、雲の上の島らしくする）"""
    b11.carve_rect(f, box, floor=floor, ceil=40, style=style)
    if r <= 0:
        return
    x0, z0, x1, z1 = box
    for (cx, cz, sx, sz) in ((x0 + r, z0 + r, -1, -1), (x1 - r, z0 + r, 1, -1), (x0 + r, z1 - r, -1, 1), (x1 - r, z1 - r, 1, 1)):
        for dx in range(0, r + 1):
            for dz in range(0, r + 1):
                if math.hypot(dx, dz) > r + 0.3:
                    x, z = cx + sx * dx, cz + sz * dz
                    f.play[x, z] = False


def walk(f, pts, w, style=S_WALK, floor=G):
    b11.carve_line(f, pts, w=w, floor=floor, ceil=40, style=style)


def ramp_down(f, x0, x1, z0, z1, top, bottom):
    """東へ1段ずつ下がる坂（2マスで1段）"""
    for x in range(x0, x1 + 1):
        h = max(bottom, top - (x - x0) // 2)
        b11.carve_rect(f, (x, z0, x, z1), floor=h, ceil=40, style=S_WALK)


def layout(f):
    # 雲間の降り口・始まりの回廊・はじめの光の橋の北のたもと
    rect(f, LANDING_BOX, S_LANDING, r=14)
    b11.carve_rect(f, CORRIDOR, floor=G, ceil=40, style=S_WALK)
    rect(f, (440, 724, 452, 736), S_WALK)                   # 先駆けの風の口（南）
    b11.carve_rect(f, FIRST_NORTH, floor=G, ceil=40, style=S_WALK)
    rect(f, (440, 680, 456, 694), S_WALK)                   # 先駆けの風の降り場（北）
    walk(f, [(432, 694), (432, 664)], 3)
    # 風見の島
    isle(f, HUB[0], HUB[1], HUB[2])
    # 風の谷（西）と、北の岩棚・古い管理室の島・隠れた岩棚
    walk(f, [(394, 630), (326, 630)], 3)
    rect(f, VALLEY_BOX, S_VALLEY, r=18)
    rect(f, (222, 556, 252, 570), S_VALLEY)                 # 灯の橋 west の南のたもと（帰りの風の降り場も）
    rect(f, VALLEY_PERCH, S_VALLEY, floor=G + 10)
    rect(f, (194, 564, 203, 576), S_VALLEY)                 # 上昇気流の足もと（谷の北のはし）
    rect(f, ARCHIVE_BOX, S_ARCHIVE, r=10)
    rect(f, (238, 521, 252, 528), S_ARCHIVE)                # 帰りの風の口（管理室の南東）
    rect(f, HIDDEN, S_VALLEY, r=4, floor=HIDDEN_Y)
    # 雲鯨の浅瀬（東。坂で一段下がる）と、雲鯨の母の淵
    walk(f, [(470, 630), (556, 630)], 3)
    ramp_down(f, 557, 572, 623, 637, G, LOW)
    rect(f, SHALLOWS_BOX, S_SHALLOWS, r=20, floor=LOW)
    rect(f, (708, 556, 728, 570), S_SHALLOWS, floor=LOW)    # 灯の橋 east の南のたもと
    rect(f, LAIR_BOX, S_SHALLOWS, r=12, floor=LOW)
    rect(f, (744, 531, 756, 538), S_SHALLOWS, floor=LOW)    # 帰りの風の口（淵の南東）
    # 大裂け目（南のはし・中継の岩・北のはし）
    walk(f, [(432, 592), (432, 570)], 3)
    b11.carve_rect(f, RIFT_S, floor=G, ceil=40, style=S_WALK)
    isle(f, RIFT_ROCK[0], RIFT_ROCK[1], RIFT_ROCK[2])
    b11.carve_rect(f, RIFT_N, floor=G, ceil=40, style=S_WALK)
    # 天翼兵の宿営・白い空・縁の見張り台
    walk(f, [(432, 452), (432, 446)], 3)
    rect(f, CAMP_BOX, S_CAMP, r=16)
    walk(f, [(490, 404), (604, 404)], 2)
    rect(f, WHITE_BOX, S_WHITE, r=20)
    walk(f, [(756, 404), (794, 404)], 2, style=S_WHITE)
    rect(f, LOOKOUT_BOX, S_WALK, r=6)
    # 風切りの回廊（細い。南のはしは宿営）・先駆けの風の口・天門前の広場・天門から止まり木への道・止まり木
    b11.carve_rect(f, GALE, floor=G, ceil=40, style=S_WALK)
    rect(f, (435, 292, 446, 300), S_WALK)                   # 先駆けの風の口（灯の橋 gale の南）
    isle(f, PLAZA_C[0], PLAZA_C[1], PLAZA_C[2], style=S_PLAZA)
    b11.carve_rect(f, PASS, floor=G, ceil=40, style=S_PLAZA)
    isle(f, ARENA[0], ARENA[1], ARENA_R, style=S_ARENA)


def island_undersides(f):
    """浮かぶ島の下を、とがった岩にする（ふちから遠いほど深い。回廊・橋のたもとは薄い）"""
    from scipy import ndimage  # noqa: PLC0415
    land = f.play.copy()
    dist = ndimage.distance_transform_edt(land)
    rock_ids = [f.idx(block(n)) for n, _ in b11.ROCK]
    xs, zs = np.nonzero(land)
    for x, z in zip(xs.tolist(), zs.tolist()):
        fh = int(f.fh[x, z])
        thin = f.style[x, z] == S_WALK
        depth = 2 + (min(4, int(dist[x, z])) if thin else min(30, int(dist[x, z] * 0.8) + (hash((x * 31, z * 17)) % 4)))
        y0 = max(2, fh - depth)
        sel = rock_ids[(x * 7 + z * 13) % len(rock_ids)]
        f.v[x, y0:fh, z] = sel


def rails(f):
    """回廊・広場・止まり木のふち（白い石の欄干と、ときどき光る柱。止まり木は2段で、風に押されても落ちにくい）"""
    land = f.play.copy()
    void = ~f.play
    near = np.zeros_like(land)
    near[1:, :] |= void[:-1, :]
    near[:-1, :] |= void[1:, :]
    near[:, 1:] |= void[:, :-1]
    near[:, :-1] |= void[:, 1:]
    railed = np.isin(f.style, [S_WALK, S_ARENA, S_PLAZA, S_LANDING])
    # 光の橋の床のとなり（橋の入口）には、欄干を立てない
    gap = f.gap
    by_gap = np.zeros_like(land)
    by_gap[1:, :] |= gap[:-1, :]
    by_gap[:-1, :] |= gap[1:, :]
    by_gap[:, 1:] |= gap[:, :-1]
    by_gap[:, :-1] |= gap[:, 1:]
    xs, zs = np.nonzero(land & near & railed & ~f.reserved & ~by_gap & ~f.no_rail)
    for x, z in zip(xs.tolist(), zs.tolist()):
        y = int(f.fh[x, z]) + 1
        if f.get(x, y, z) is not None:
            continue
        tall = f.style[x, z] == S_ARENA
        if (x + z) % 9 == 0:
            f.put(x, y, z, block("quartz_pillar", axis="y"))
            f.put(x, y + 1, z, block("pearlescent_froglight", axis="y") if not tall else block("quartz_pillar", axis="y"))
            if tall:
                f.put(x, y + 2, z, block("pearlescent_froglight", axis="y"))
        else:
            f.put(x, y, z, block("diorite_wall"))
            if tall:
                f.put(x, y + 1, z, block("white_stained_glass_pane"))


def clouds(f, x0, z0, x1, z1, y, amount=0.004, salt=0):
    """浮かぶ小さな雲（白い羊毛と、白い粉のかたまり。見た目）"""
    rnd = np.random.default_rng(1600 + salt)
    n = int((x1 - x0) * (z1 - z0) * amount)
    for _ in range(n):
        cx = int(rnd.integers(x0, x1))
        cz = int(rnd.integers(z0, z1))
        cy = y + int(rnd.integers(-3, 4))
        r = int(rnd.integers(2, 6))
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                for dy in range(-1, 2):
                    if dx * dx + dz * dz + dy * dy * 6 <= r * r and 0 <= cx + dx < SIZE and 0 <= cz + dz < SIZE:
                        if not f.play[cx + dx, cz + dz] and f.get(cx + dx, cy + dy, cz + dz) is None:
                            f.put(cx + dx, cy + dy, cz + dz, block("white_wool") if (dx + dz) % 3 else block("white_concrete_powder"))


def spire(f, x, z, top, mats=("calcite", "smooth_quartz", "diorite")):
    """風の谷の、細い岩の柱（風に削られた白い岩）"""
    base = int(f.fh[x, z])
    for y in range(base + 1, top):
        w = 1 if y > top - 6 else 2
        for dx in range(-w + 1, w):
            for dz in range(-w + 1, w):
                f.put(x + dx, y, z + dz, block(mats[(y + dx + dz) % len(mats)]))
                f.reserved[x + dx, z + dz] = True


def vane(f, x, z, top):
    """風見の柱（石の柱の上に、金の風見）"""
    base = int(f.fh[x, z])
    for y in range(base + 1, top):
        f.put(x, y, z, block("quartz_pillar", axis="y"))
    f.put(x, top, z, block("gold_block"))
    f.put(x, top + 1, z, block("lightning_rod", facing="up", powered=False, waterlogged=False))
    for (dx, dz) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        f.put(x + dx, top, z + dz, block("chain", axis="x" if dx else "z"))
    f.reserved[x, z] = True


# ================================================================ 光の橋・風

def pedestal(f, bid, index, x, z, y=G):
    f.put(x, y + 1, z, block("amemaru:bridge_pedestal"), sky_thing(index, bid))
    f.reserved[x, z] = True
    # 台の足もと（金の縁どり）
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            if (dx or dz) and f.play[x + dx, z + dz] and int(f.fh[x + dx, z + dz]) == y:
                f.put(x + dx, y, z + dz, block("chiseled_quartz_block") if (dx + dz) % 2 else block("gold_block"))


def light_bridge(f, bid, name, where, a, b, x0, x1, y, z0, z1, required=False, lamp=None):
    """光の橋：台 a と台 b（(x, z)）・床（x0..x1 × z0..z1。y の高さ。ふちの x0 と x1 は、手すり代わりに一段高い光の床）"""
    deck = [[x0, y, z0, x1, y, z1], [x0, y + 1, z0, x0, y + 1, z1], [x1, y + 1, z0, x1, y + 1, z1]]
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            f.gap[x, z] = True
    pedestal(f, bid, 0, a[0], a[1], y)
    pedestal(f, bid, 1, b[0], b[1], y)
    if lamp:
        f.lamps.append(lamp)
    f.bridges.append({"id": bid, "name": name, "where": where, "a": [a[0], y + 1, a[1]], "b": [b[0], y + 1, b[1]], "deck": deck,
                      "required": required, **({"lamp": list(lamp)} if lamp else {})})


def wind(f, wid, name, kind, box, push, **extra):
    d = {"id": wid, "name": name, "kind": kind, "box": list(box), "push": list(push)}
    d.update(extra)
    f.winds.append(d)
    # 風の吹く所には、欄干を立てない（風の口へ入れるように・横風で押し出されるように）
    x0, _, z0, x1, _, z1 = box
    f.no_rail[max(0, x0 - 1):x1 + 2, max(0, z0 - 1):z1 + 2] = True


def wind_marker(f, x, z, y=G, facing="north"):
    """風の口の目じるし（白い旗の柱と、風車の羽根のような白い羊毛）"""
    for yy in range(y + 1, y + 5):
        f.put(x, yy, z, block("birch_fence"))
    f.put(x, y + 5, z, block("white_banner", rotation=0))
    f.reserved[x, z] = True


# ================================================================ 区画

def landing(f):
    x0, z0, x1, z1 = LANDING_BOX
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["16階", "天空の回廊", "", "橋を、支えよ"])
    f.put(454, G + 1, 806, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["landing_rest"] = (454, G + 1, 806)
    f.reserved[454, 806] = True
    for (bx, bz) in ((450, 806), (458, 806), (454, 802)):
        f.put(bx, G + 1, bz, block("smooth_quartz_slab", type="bottom", waterlogged=False))
        f.reserved[bx, bz] = True
    i = chest(f, 400, G + 1, 812, "east")
    f.chest_loot[i] = CHEST_LOOT
    f.route["guide_tablet"] = (412, G + 1, 800)
    f.put(412, G + 1, 800, block("chiseled_stone_bricks"))
    sign(f, 412, G + 1, 802, 0, ["降り口の碑", "", "近づくと読める", ""])
    clouds(f, x0 - 40, z0 - 10, x1 + 40, z1 + 20, G - 3, amount=0.002, salt=1)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 20, z1]})
    f.story_zones.append({"id": "landing", "box": [x0, G, z0, x1, G + 20, z1]})


def corridor(f):
    """始まりの回廊：はじめの光の橋（灯の橋ではない）と、先駆けの風"""
    light_bridge(f, "first", "始まりの橋", "始まりの回廊", (432, 728), (432, 690), 430, 434, G, 698, 723)
    wind(f, "first_wind", "始まりの先駆けの風", "scout", (445, G + 1, 690, 451, G + 9, 724), (0.0, 0.09, -0.16), carry=4, calm=40)
    wind_marker(f, 450, 734)
    f.route["first_tablet"] = (426, G + 1, 742)
    f.put(426, G + 1, 742, block("chiseled_stone_bricks"))
    sign(f, 426, G + 1, 744, 0, ["光の橋の手引き", "", "近づくと読める", ""])
    f.story_zones.append({"id": "corridor", "box": [420, G, 676, 456, G + 20, 776]})


def hub(f):
    cx, cz, r = HUB
    # 風見の灯台（防衛のできごと「風見の灯の守り」の台）
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            d = math.hypot(dx, dz)
            if d <= 4.3:
                f.put(cx + dx, G, cz + dz, block("quartz_bricks") if d > 2.5 else block("chiseled_quartz_block"))
    vane(f, cx, cz, G + 14)
    f.put(cx, G + 14, cz, block("gold_block"))
    f.route["hub_altar"] = (cx, G + 1, cz)
    waypoint(f, "hub", "風見の島の灯", cx - 8, G + 1, cz + 20, 0)
    f.reserved[cx - 8, cz + 20] = True
    f.put(cx + 8, G + 1, cz + 20, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["hub_rest"] = (cx + 8, G + 1, cz + 20)
    f.reserved[cx + 8, cz + 20] = True
    f.route["hub_tablet"] = (cx + 16, G + 1, cz + 10)
    f.put(cx + 16, G + 1, cz + 10, block("chiseled_stone_bricks"))
    sign(f, cx + 16, G + 1, cz + 12, 0, ["風見の島の銘", "", "近づくと読める", ""])
    i = chest(f, cx - 22, G + 1, cz - 14, "east")
    f.chest_loot[i] = CHEST_LOOT
    for (vx, vz) in ((cx - 26, cz + 4), (cx + 26, cz - 4), (cx, cz - 30)):
        vane(f, vx, vz, G + 8)
    clouds(f, cx - 80, cz - 60, cx + 80, cz + 60, G - 4, amount=0.0015, salt=2)
    f.story_zones.append({"id": "hub", "box": [cx - r, G, cz - r, cx + r, G + 24, cz + r]})


def valley(f):
    x0, z0, x1, z1 = VALLEY_BOX
    # 風に削られた白い岩の柱
    for k, (sx, sz) in enumerate(((180, 600), (210, 650), (250, 610), (290, 680), (306, 590), (168, 676), (270, 646), (236, 690))):
        if f.play[sx, sz] and not f.reserved[sx, sz]:
            spire(f, sx, sz, G + 14 + (k * 5) % 12)
    i = chest(f, x1 - 10, G + 1, z1 - 8, "west")
    f.chest_loot[i] = CHEST_LOOT
    f.route["valley_tablet"] = (300, G + 1, 620)
    f.put(300, G + 1, 620, block("chiseled_stone_bricks"))
    sign(f, 300, G + 1, 622, 0, ["風の谷の書きつけ", "", "近づくと読める", ""])
    # 北の岩棚へ上がる上昇気流と、岩棚から管理室の島へ渡る先駆けの風・管理室から谷へ戻る帰りの風
    wind(f, "valley_lift", "風の谷の上昇気流", "updraft", (198, G + 1, 562, 203, G + 13, 568), (0.05, 0.55, 0.0))
    for x in range(198, 204):
        for z in range(564, 569):
            if f.play[x, z]:
                f.put(x, G, z, block("light_blue_glazed_terracotta", facing="north"))
    wind(f, "valley_scout", "風の谷の先駆けの風", "scout", (207, G + 1, 506, 213, G + 15, 556), (0.0, 0.02, -0.18), carry=5, calm=40)
    wind_marker(f, 210, 566, y=G + 10)
    wind(f, "archive_return", "管理室の帰りの風", "scout", (240, G + 1, 529, 250, G + 9, 556), (0.0, 0.09, 0.16), carry=4, calm=20)
    wind_marker(f, 250, 524)
    # 灯の橋 west（風の谷 → 古い管理室の島）
    light_bridge(f, "west", "風の谷の橋", "風の谷", (232, 560), (232, 516), 230, 234, G, 521, 555, required=True,
                 lamp=(424, G + 13, GATE_Z))
    # 隠れた岩棚へ上がる上昇気流（柱の陰。少し西へ押して、岩棚へ乗せる）
    wind(f, "hidden_lift", "岩棚の上昇気流", "updraft", (183, G + 1, 636, 187, G + 17, 644), (-0.06, 0.5, 0.0))
    for x in range(183, 188):
        for z in range(636, 645):
            if f.play[x, z] and int(f.fh[x, z]) == G:
                f.put(x, G, z, block("cyan_glazed_terracotta", facing="north"))
    hx0, hz0, hx1, hz1 = HIDDEN
    i = chest(f, hx0 + 3, HIDDEN_Y + 1, hz0 + 6, "east")
    f.chest_loot[i] = DEEP_LOOT
    f.route["hidden_tablet"] = (hx0 + 4, HIDDEN_Y + 1, hz1 - 4)
    f.put(hx0 + 4, HIDDEN_Y + 1, hz1 - 4, block("chiseled_stone_bricks"))
    sign(f, hx0 + 4, HIDDEN_Y + 1, hz1 - 2, 0, ["岩棚の書きつけ", "", "近づくと読める", ""])
    f.story_zones.append({"id": "hidden", "box": [hx0, HIDDEN_Y, hz0, hx1, HIDDEN_Y + 12, hz1]})
    clouds(f, x0 - 30, z0 - 30, x1 + 10, z1 + 30, G - 5, amount=0.002, salt=3)
    f.story_zones.append({"id": "valley", "box": [x0, G, z0, x1, G + 30, z1]})


def archive(f):
    """古い管理室：白い石の小さな建物。中に、NULLの起動記録の端末（古代記録）"""
    x0, z0, x1, z1 = ARCHIVE_BOX
    bx0, bz0, bx1, bz1 = 214, 478, 250, 502
    for x in range(bx0, bx1 + 1):
        for z in range(bz0, bz1 + 1):
            edge = x in (bx0, bx1) or z in (bz0, bz1)
            for y in range(G + 1, G + 8):
                if edge:
                    window = y in (G + 3, G + 4) and (x + z) % 4 == 0 and z != bz1
                    door = z == bz1 and abs(x - 232) <= 1 and y <= G + 3
                    if door:
                        continue
                    f.put(x, y, z, block("light_blue_stained_glass") if window else block("smooth_quartz"))
                elif y == G + 7:
                    f.put(x, y, z, block("smooth_quartz_slab", type="bottom", waterlogged=False))
            f.reserved[x, z] = edge
    for x in range(bx0, bx1 + 1):
        for z in range(bz0, bz1 + 1):
            f.put(x, G + 8, z, block("quartz_bricks") if (x + z) % 2 else block("smooth_quartz"))
    # 古い机と、止まった計器（白い硝子の板・暗い灯）
    for (dx, dz) in ((-10, -6), (-4, -6), (4, -6), (10, -6), (-10, 4), (10, 4)):
        f.put(232 + dx, G + 1, 490 + dz, block("smooth_quartz_stairs", facing="south", half="top", shape="straight", waterlogged=False))
        f.put(232 + dx, G + 2, 490 + dz, block("white_stained_glass_pane"))
    rx, rz = 232, 484
    f.put(rx, G + 1, rz, block("amemaru:record_console", facing="south"), sky_thing(0, "null_boot"))
    f.reserved[rx, rz] = True
    f.relics.append({"id": "null_boot", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:story/f16_null_boot_read",
                     "event": "amemaru:floor16/null_boot", "record": "amemaru:f16_null_boot"})
    for (lx, lz) in ((220, 484), (244, 484), (220, 496), (244, 496)):
        f.put(lx, G + 6, lz, block("pearlescent_froglight", axis="y"))
    i = chest(f, x0 + 6, G + 1, z0 + 6, "south")
    f.chest_loot[i] = CHEST_LOOT
    f.story_zones.append({"id": "archive", "box": [x0, G, z0, x1, G + 16, z1]})


def shallows(f):
    x0, z0, x1, z1 = SHALLOWS_BOX
    # 雲だまり（足もとに、白い雲がふわりと積もる）
    rnd = np.random.default_rng(1661)
    for _ in range(70):
        cx = int(rnd.integers(x0 + 8, x1 - 8))
        cz = int(rnd.integers(z0 + 8, z1 - 8))
        r = int(rnd.integers(2, 5))
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                if dx * dx + dz * dz <= r * r and f.play[cx + dx, cz + dz] and not f.reserved[cx + dx, cz + dz]:
                    f.put(cx + dx, LOW + 1, cz + dz, block("white_carpet"))
    i = chest(f, x0 + 14, LOW + 1, z1 - 10, "north")
    f.chest_loot[i] = CHEST_LOOT
    f.route["shallows_tablet"] = (600, LOW + 1, 612)
    f.put(600, LOW + 1, 612, block("chiseled_stone_bricks"))
    sign(f, 600, LOW + 1, 614, 0, ["浅瀬の書きつけ", "", "近づくと読める", ""])
    # 灯の橋 east（浅瀬 → 雲鯨の母の淵）と、浅瀬の先駆けの風・淵から戻る帰りの風
    light_bridge(f, "east", "浅瀬の橋", "雲鯨の浅瀬", (718, 564), (718, 526), 716, 720, LOW, 531, 555, required=True,
                 lamp=(429, G + 14, GATE_Z))
    wind(f, "shallows_scout", "浅瀬の先駆けの風", "scout", (736, LOW + 1, 524, 742, LOW + 9, 562), (0.0, 0.09, -0.16), carry=4, calm=40)
    wind_marker(f, 739, 566, y=LOW)
    wind(f, "lair_return", "淵の帰りの風", "scout", (744, LOW + 1, 539, 756, LOW + 9, 560), (0.0, 0.09, 0.16), carry=4, calm=20)
    wind_marker(f, 750, 534, y=LOW)
    # 雲鯨の母（名のある魔物）
    lx0, lz0, lx1, lz1 = LAIR_BOX
    mx, mz = 718, 494
    f.guardians.append({"id": "mother", "enemy": "amemaru:cloud_whale", "variant": "amemaru:cloud_whale_mother",
                        "pos": [mx + 0.5, LOW + 3, mz + 0.5], "respawn_seconds": 300, "activation": 32, "pillar": -1})
    i = chest(f, lx0 + 6, LOW + 1, lz0 + 8, "east", "mother")
    f.chest_loot[i] = CHEST_LOOT
    clouds(f, x0 - 20, z0 - 40, x1 + 40, z1 + 30, LOW - 5, amount=0.003, salt=4)
    f.story_zones.append({"id": "shallows", "box": [x0, LOW, z0, x1, LOW + 30, z1]})
    f.story_zones.append({"id": "lair", "box": [lx0, LOW, lz0, lx1, LOW + 30, lz1]})


def rift(f):
    """大裂け目：中継の岩をはさむ2つの橋（南の半分は灯の橋ではない。北の半分が灯の橋 rift_n）"""
    light_bridge(f, "rift_s", "大裂け目の南の橋", "大裂け目", (432, 560), (432, 520), 430, 434, G, 524, 555)
    light_bridge(f, "rift_n", "大裂け目の架け橋", "大裂け目", (432, 504), (432, 466), 430, 434, G, 471, 500, required=True,
                 lamp=(435, G + 14, GATE_Z))
    wind(f, "rift_wind_s", "大裂け目の先駆けの風（南）", "scout", (437, G + 1, 522, 443, G + 9, 557), (0.0, 0.09, -0.16), carry=4, calm=40)
    wind_marker(f, 446, 566)
    wind(f, "rift_wind_n", "大裂け目の先駆けの風（北）", "scout", (421, G + 1, 466, 427, G + 9, 507), (0.0, 0.09, -0.16), carry=4, calm=40)
    f.route["rift_tablet"] = (418, G + 1, 566)
    f.put(418, G + 1, 566, block("chiseled_stone_bricks"))
    sign(f, 418, G + 1, 568, 0, ["大裂け目の注意書き", "", "近づくと読める", ""])
    clouds(f, 380, 470, 490, 560, G - 6, amount=0.004, salt=5)
    f.story_zones.append({"id": "rift", "box": [404, G, 450, 460, G + 24, 572]})


def camp(f):
    x0, z0, x1, z1 = CAMP_BOX
    # 天幕（白い布の三角屋根）と、矛の掛け台
    for (tx, tz) in ((388, 396), (476, 396), (388, 434), (476, 434)):
        for dx in range(-4, 5):
            for dz in range(-3, 4):
                h = 4 - abs(dx)
                for y in range(G + 1, G + 1 + h):
                    if abs(dx) == 4 - (y - G - 1) or y == G + h:
                        f.put(tx + dx, y, tz + dz, block("white_wool"))
                f.reserved[tx + dx, tz + dz] = True
    for (rx, rz) in ((404, 386), (460, 386), (404, 444), (460, 444)):
        f.put(rx, G + 1, rz, block("diorite_wall"))
        f.put(rx, G + 2, rz, block("lightning_rod", facing="up", powered=False, waterlogged=False))
        f.reserved[rx, rz] = True
    waypoint(f, "camp", "宿営の灯", 420, G + 1, 446, 180)
    f.reserved[420, 446] = True
    f.put(444, G + 1, 446, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["camp_rest"] = (444, G + 1, 446)
    f.reserved[444, 446] = True
    f.route["camp_tablet"] = (452, G + 1, 430)
    f.put(452, G + 1, 430, block("chiseled_stone_bricks"))
    sign(f, 452, G + 1, 432, 0, ["宿営の掟", "", "近づくと読める", ""])
    # 双翼の天翼長（2体1組。名のある魔物）
    for gid, (gx, gz) in (("captain_a", (420, 404)), ("captain_b", (444, 404))):
        f.guardians.append({"id": gid, "enemy": "amemaru:wing_soldier", "variant": "amemaru:wing_captain",
                            "pos": [gx + 0.5, G + 1, gz + 0.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, 432, G + 1, 388, "south", "captain_a")
    f.chest_loot[i] = CHEST_LOOT
    i = chest(f, x0 + 8, G + 1, z1 - 10, "east")
    f.chest_loot[i] = CHEST_LOOT
    # 追跡のできごとの巣（羽根の束の置き場。北東のすみ）
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            f.put(x1 - 10 + dx, G, z0 + 10 + dz, block("hay_block", axis="y"))
    f.put(x1 - 10, G + 1, z0 + 10, block("white_wool"))
    f.reserved[x1 - 10, z0 + 10] = True
    f.route["camp_den"] = (x1 - 10, G + 2, z0 + 10)
    f.story_zones.append({"id": "camp", "box": [x0, G, z0, x1, G + 24, z1]})


def white_sky(f):
    """白い空（ロストの侵食。床も岩も白く欠け、白い粒が漂う。中にいると5秒ごとにロスト状態「薄れ」）"""
    x0, z0, x1, z1 = WHITE_BOX
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if f.play[x, z] and (x * 7 + z * 3) % 13 == 0 and not f.reserved[x, z]:
                f.put(x, G + 1, z, block("white_carpet"))
    for k in range(10):
        sx = x0 + 18 + (k * 37) % (x1 - x0 - 36)
        sz = z0 + 18 + (k * 53) % (z1 - z0 - 36)
        if f.play[sx, sz] and not f.reserved[sx, sz]:
            spire(f, sx, sz, G + 8 + k % 6, mats=("white_concrete", "white_concrete_powder", "bone_block"))
    f.whites.append([x0 - 6, G - 6, z0 - 6, x1 + 6, G + 40, z1 + 6])
    i = chest(f, (x0 + x1) // 2, G + 1, z0 + 8, "south")
    f.chest_loot[i] = DEEP_LOOT
    f.story_zones.append({"id": "white", "box": [x0, G, z0, x1, G + 24, z1]})
    # 縁の見張り台（東のはし。世界の縁の碑）
    lx0, lz0, lx1, lz1 = LOOKOUT_BOX
    f.route["lookout_tablet"] = (824, G + 1, 404)
    f.put(824, G + 1, 404, block("chiseled_stone_bricks"))
    sign(f, 822, G + 1, 404, 4, ["縁の見張り台", "", "近づくと読める", ""])
    i = chest(f, lx0 + 6, G + 1, lz0 + 6, "south")
    f.chest_loot[i] = CHEST_LOOT
    f.story_zones.append({"id": "lookout", "box": [lx0, G, lz0, lx1, G + 20, lz1]})


def gale(f):
    """風切りの回廊：細い回廊。横風が吹く（しゃがむと耐えられる）。北のはしに灯の橋 gale"""
    x0, z0, x1, z1 = GALE
    for k, (gz0, gz1, side) in enumerate(((364, 378, -1), (338, 356, 1), (312, 330, -1))):
        wind(f, "gale_%d" % (k + 1), "風切りの横風", "gust", (x0 - 3, G + 1, gz0, x1 + 3, G + 7, gz1), (0.08 * side, 0.0, 0.0),
             period=10 + k * 2, duration=3, warn=2, crouch=0.15)
        # 横風の吹く所の目じるし（片側に白い旗）
        flag_x = x1 + 1 if side < 0 else x0 - 1
        if 0 <= flag_x < SIZE:
            f.put(flag_x, G + 1, (gz0 + gz1) // 2, block("white_banner", rotation=4 if side < 0 else 12))
    f.route["gale_tablet"] = (436, G + 1, 386)
    f.put(436, G + 1, 386, block("chiseled_stone_bricks"))
    sign(f, 436, G + 1, 384, 8, ["風切りの回廊", "", "近づくと読める", ""])
    # 灯の橋 gale（回廊の北のはし → 天門前の広場）と、先駆けの風
    light_bridge(f, "gale", "風切りの橋", "風切りの回廊", (432, 298), (432, 256), 430, 434, G, 260, 295, required=True,
                 lamp=(440, G + 13, GATE_Z))
    wind(f, "gale_scout", "風切りの先駆けの風", "scout", (438, G + 1, 258, 444, G + 9, 294), (0.0, 0.09, -0.16), carry=4, calm=40)
    wind_marker(f, 444, 298)
    f.story_zones.append({"id": "gale", "box": [x0 - 8, G, z0, x1 + 8, G + 20, z1]})


def plaza(f):
    """天門前の広場：中継の灯・休み処・選ぶ宝箱・注意書き。北に天門（ノアが触れると開く）"""
    cx, cz, r = PLAZA_C
    waypoint(f, "plaza", "天門前の灯", 418, G + 1, 250, 180)
    f.reserved[418, 250] = True
    f.put(446, G + 1, 250, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route["plaza_rest"] = (446, G + 1, 250)
    f.reserved[446, 250] = True
    i = chest(f, 454, G + 1, 236, "west")
    f.chest_loot[i] = "amemaru:chests/floor16_choice_medicine"
    f.chest_choice[i] = "plaza"
    i = chest(f, 454, G + 1, 232, "west")
    f.chest_loot[i] = "amemaru:chests/floor16_choice_tools"
    f.chest_choice[i] = "plaza"
    f.route["boss_tablet"] = (410, G + 1, 236)
    f.put(410, G + 1, 236, block("chiseled_stone_bricks"))
    sign(f, 410, G + 1, 238, 0, ["双翼の注意書き", "", "近づくと読める", ""])
    # 天門：白金の門の壁（x 410〜454・高さ G+18）。扉は x 426〜438・G+1〜G+11（天門の板。開くと空気）
    for x in range(408, 457):
        for y in range(G + 1, G + 19):
            door = 426 <= x <= 438 and y <= G + 11
            arch = 422 <= x <= 442 and y <= G + 15 and not door
            if door:
                f.put(x, y, GATE_Z, block("amemaru:heaven_gate_panel"))
            elif arch:
                f.put(x, y, GATE_Z, block("chiseled_quartz_block") if (x + y) % 3 == 0 else block("quartz_bricks"))
            elif y <= G + 18 - abs(x - 432) // 3:
                f.put(x, y, GATE_Z, block("smooth_quartz") if (x + y) % 5 else block("gold_block"))
        f.reserved[x, GATE_Z] = True
    # 門の枠の灯（灯の橋ごと。ともる前は方解石。light_bridge の lamp）
    for lamp in f.lamps:
        f.put(lamp[0], lamp[1], lamp[2], block("calcite"))
    # 鍵穴（扉の前の台。ノアの場面は、この前で）
    f.put(432, G + 2, GATE_Z + 2, block("amemaru:heaven_keyhole", facing="south", mode="0"), sky_thing(0, "keyhole"))
    f.put(432, G + 1, GATE_Z + 2, block("chiseled_quartz_block"))
    f.reserved[432, GATE_Z + 2] = True
    f.gate = {"door": {"box": [426, G + 1, GATE_Z, 438, G + 11, GATE_Z], "block": "amemaru:heaven_gate_panel"},
              "keyhole": [432, G + 2, GATE_Z + 2], "noah": [436.5, G + 1, GATE_Z + 4.5, 180.0], "key": "amemaru:guild_key"}
    f.story_zones.append({"id": "plaza", "box": [cx - r, G, cz - r, cx + r, G + 24, cz + r]})


def passage(f):
    """天門から止まり木への道と、止まり木の封印"""
    x0, z0, x1, z1 = PASS
    for x in range(x0 - 1, x1 + 2):
        for y in range(G + 1, G + 10):
            f.put(x, y, SEAL_Z, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                   "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, SEAL_Z))
        f.reserved[x, SEAL_Z] = True
    sign(f, x0 + 2, G + 1, SEAL_Z + 3, 8, ["双翼の止まり木", "", "灯の橋と", "名のある魔物"])


def arena(f):
    """双翼の止まり木：円い台。東と西に、2体の翼が止まる高い柱。北西のはしに、出口の円と次の階の円"""
    cx, cz = ARENA
    for (px, pz) in ((cx - 36, cz), (cx + 36, cz)):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for y in range(G + 1, G + 16):
                    if abs(dx) == 2 or abs(dz) == 2:
                        if (y + dx + dz) % 4:
                            f.put(px + dx, y, pz + dz, block("quartz_pillar", axis="y"))
                f.put(px + dx, G + 16, pz + dz, block("smooth_quartz_slab", type="bottom", waterlogged=False))
                f.reserved[px + dx, pz + dz] = True
        f.put(px, G + 17, pz, block("gold_block"))
    # 床の羽根の紋（金と白の輪）
    for x in range(cx - 24, cx + 25):
        for z in range(cz - 24, cz + 25):
            d = math.hypot(x - cx, z - cz)
            if 21.5 <= d <= 23.0 and f.play[x, z]:
                f.put(x, G, z, block("gold_block") if (x + z) % 6 == 0 else block("chiseled_quartz_block"))
            elif d <= 2.6 and f.play[x, z]:
                f.put(x, G, z, block("gold_block") if d <= 1.2 else block("chiseled_quartz_block"))
    exc, ezc = cx - 30, cz - 34
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, G, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("gold_block"))
                    f.reserved[x, z] = True
    f.exit_circle = (exc, ezc)
    f.boss_marks = {"center": [[cx, G + 1, cz]], "perches": [[cx - 36, G + 17, cz], [cx + 36, G + 17, cz]]}
    clouds(f, cx - 120, cz - 90, cx + 120, cz + 90, G - 8, amount=0.002, salt=6)
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, G, cz - ARENA_R + 6, cx + ARENA_R, G + 30, cz + ARENA_R - 4]})


# ================================================================ 敵の湧く所

SPAWNS = [
    # 雲間の降り口・始まりの回廊（少ない）
    ("landing_soldier", "wing_soldier", 432, G + 1, 790, 4, 2, 120, (1, 2), 24),
    ("first_echo", "gale_echo", 432, G + 4, 682, 4, 1, 120, (1, 1), 24),
    # 風見の島
    ("hub_soldier", "wing_soldier", 432, G + 1, 606, 12, 3, 110, (1, 2), 30),
    ("hub_herald", "white_herald", 452, G + 4, 646, 6, 1, 120, (1, 1), 26),
    # 風の谷（風切りの残響が多い）
    ("valley_echo_e", "gale_echo", 296, G + 4, 650, 14, 3, 90, (1, 2), 32),
    ("valley_echo_w", "gale_echo", 196, G + 4, 620, 14, 3, 90, (1, 2), 32),
    ("valley_soldier", "wing_soldier", 250, G + 1, 674, 10, 2, 110, (1, 2), 28),
    ("archive_herald", "white_herald", 232, G + 4, 508, 10, 3, 90, (1, 2), 30),
    # 雲鯨の浅瀬（幼体が多い）
    ("shallows_calf_w", "cloud_whale", 620, LOW + 3, 640, 14, 3, 90, (1, 2), 32),
    ("shallows_calf_e", "cloud_whale", 724, LOW + 3, 610, 14, 3, 90, (1, 2), 32),
    ("shallows_herald", "white_herald", 664, LOW + 4, 680, 6, 1, 120, (1, 1), 26),
    # 大裂け目
    ("rift_echo", "gale_echo", 432, G + 4, 512, 6, 1, 110, (1, 1), 26),
    # 天翼兵の宿営（天翼兵が多い）
    ("camp_soldier_w", "wing_soldier", 396, G + 1, 416, 12, 3, 90, (1, 2), 32),
    ("camp_soldier_e", "wing_soldier", 468, G + 1, 416, 12, 3, 90, (1, 2), 32),
    ("camp_echo", "gale_echo", 432, G + 4, 424, 8, 2, 110, (1, 1), 28),
    # 白い空（深い所。強い組）
    ("white_herald_n", "white_herald", 660, G + 4, 336, 18, 4, 80, (2, 2), 36),
    ("white_mix", "wing_soldier", 712, G + 1, 410, 16, 4, 80, (2, 2), 36),
    ("white_echo", "gale_echo", 640, G + 4, 414, 12, 2, 90, (1, 2), 32),
    # 風切りの回廊・天門前の広場
    ("gale_echo_s", "gale_echo", 432, G + 4, 360, 6, 2, 110, (1, 1), 28),
    ("gale_echo_n", "gale_echo", 432, G + 4, 316, 6, 2, 110, (1, 1), 28),
    ("plaza_soldier", "wing_soldier", 432, G + 1, 222, 6, 2, 120, (1, 2), 26),
]

DAILY = {
    "hub_soldier": [{}, {"center": (416, 614)}, {"center": (450, 610), "group": [2, 2]}],
    "valley_echo_e": [{}, {"center": (280, 600)}, {"center": (310, 680), "group": [2, 2]}],
    "shallows_calf_w": [{}, {"center": (640, 600)}, {"center": (600, 670), "group": [2, 2]}],
    "camp_soldier_w": [{}, {"center": (404, 400)}, {"center": (392, 436), "group": [2, 2]}],
    "white_herald_n": [{}, {"center": (630, 370)}, {"center": (700, 330), "group": [2, 3]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if not f.play[x, z]:
            raise SystemExit("湧く所が島の上でない：%s %s" % (id_, (x, z)))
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
                        raise SystemExit("日替わりの湧く所が島の上でない：%s %s" % (id_, (dx, dz)))
                    e["center"] = [dx, y, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板）

GUIDE_TEXT = ("降り口の碑。「ここより先は、天空の回廊。天門は、北の果てにある」……古い碑文の下に、新しい走り書き。"
              "\n「橋は途切れている。けれど、両はしの台に人が立てば、光の橋が架かる」"
              "\n「雲の下へ落ちれば、灯の所まで戻される。風に気をつけろ」")
FIRST_TEXT = ("光の橋の手引き。橋の両はしに、金の縁の台がある。両方の台に人が立つと、光の橋が架かる。"
              "\nどちらかの台に人が残っている間は、橋は消えない。だれもいなくなると、3つ数えるうちに消える。"
              "\n向こう岸へは、白い旗の立つ所から「先駆けの風」に乗れ。風が運ぶのはひとりだけ。運んだあとは、しばらく凪ぐ。"
              "\nひとりで来たなら、台に立ってしばらく待て。短い間だけの橋が架かる")
HUB_TEXT = ("風見の島の銘。「天門の灯は四つ。風の谷・雲鯨の浅瀬・大裂け目・風切りの回廊の、四つの灯の橋に応えてともる」。"
            "\n「四つの灯がそろわねば、天門の鍵穴は、ただの石」")
VALLEY_TEXT = ("風の谷の書きつけ。「青い陶の床の上には、上へ吹く風がある。乗れば、北の岩棚へ上がれる」。"
               "\n「岩棚の旗の所から、先駆けの風で、古い管理室の島へ。帰りは、管理室の南東の旗から風に乗れ」")
SHALLOWS_TEXT = ("浅瀬の書きつけ。「雲鯨の子は、人なつこい。……だが、母は違う。霧に包まれたら、攻めが当たりにくい。霧が晴れるまで待て」。"
                 "\n「母は雲の下へ潜る。足もとに印が出たら、すぐに離れろ」")
RIFT_TEXT = ("大裂け目の注意書き。「裂け目は長い。まん中の岩で、橋を二つに分けて架ける」。"
             "\n「南の橋を支える者・岩の上の者・北の岸へ渡る者。三人いれば早い。二人でも、順に支えれば渡れる」")
CAMP_TEXT = ("宿営の掟。「天翼長は、ふたりでひとつ。片方が膝をついても、もう片方が歌えば、立ち上がる」。"
             "\n「ふたりとも、十を数えるうちに倒せ。天門の双翼も、同じ契りで結ばれている」")
GALE_TEXT = ("風切りの回廊。「白い旗の向きから、横風が吹く。風の前には、ひゅうと音がする」。"
             "\n「しゃがめ。しゃがめば、風は足をさらえない」")
BOSS_TEXT = ("双翼の注意書き。天門の向こうの止まり木に、天門の双翼がいる。アルエは白金の槍、ルエは風の弓。"
             "\n片方が墜ちても、もう片方が呼び戻しの歌を歌う。十を数えるうちに、歌い手も倒せ。歌は、強く打てば乱れる。"
             "\n片方ばかり傷つければ、元気な方がかばう。二体を同じだけ削れ。"
             "\n挟み撃ちのとき、まん中の金の円で受け止める者がいれば、二体はぶつかり合って止まる。横風には、しゃがんで耐えよ")
LOOKOUT_TEXT = ("縁の見張り台の碑。かすれた字で。「東の空は、ここで終わる。白い壁に、文字が刻まれている」"
                "\n「読めたのは、ひとつの言葉だけ。……観測範囲外」")
HIDDEN_TEXT = ("岩棚の書きつけ。「上へ吹く風に、柱の陰で乗った。風見の島からは見えない、静かな岩棚」"
               "\n「下を見るな。雲の海が、どこまでも続いている」")


def route_json(f):
    lx, ly, lz = f.route["landing_rest"]
    hx, hy, hz = f.route["hub_rest"]
    px, py, pz = f.route["plaza_rest"]
    cx, cy, cz = f.route["camp_rest"]
    return {
        "rest_spots": [{"id": "landing", "name": "降り口のたき火", "pos": [lx, ly, lz], "radius": 6.0},
                       {"id": "hub", "name": "風見の島のたき火", "pos": [hx, hy, hz], "radius": 6.0},
                       {"id": "camp", "name": "宿営のたき火", "pos": [cx, cy, cz], "radius": 6.0},
                       {"id": "plaza", "name": "天門前のたき火", "pos": [px, py, pz], "radius": 6.0}],
        "tablets": [
            {"pos": list(f.route["guide_tablet"]), "title": "降り口の碑", "text": GUIDE_TEXT},
            {"pos": list(f.route["first_tablet"]), "title": "光の橋の手引き", "text": FIRST_TEXT},
            {"pos": list(f.route["hub_tablet"]), "title": "風見の島の銘", "text": HUB_TEXT},
            {"pos": list(f.route["valley_tablet"]), "title": "風の谷の書きつけ", "text": VALLEY_TEXT},
            {"pos": list(f.route["shallows_tablet"]), "title": "浅瀬の書きつけ", "text": SHALLOWS_TEXT},
            {"pos": list(f.route["rift_tablet"]), "title": "大裂け目の注意書き", "text": RIFT_TEXT},
            {"pos": list(f.route["camp_tablet"]), "title": "宿営の掟", "text": CAMP_TEXT},
            {"pos": list(f.route["gale_tablet"]), "title": "風切りの回廊", "text": GALE_TEXT},
            {"pos": list(f.route["boss_tablet"]), "title": "双翼の注意書き", "text": BOSS_TEXT},
            {"pos": list(f.route["lookout_tablet"]), "title": "縁の見張り台の碑", "text": LOOKOUT_TEXT},
            {"pos": list(f.route["hidden_tablet"]), "title": "岩棚の書きつけ", "text": HIDDEN_TEXT},
        ],
        "chases": [{
            "id": "feather_bearer", "name": "白銀羽を運ぶ風切りの残響", "enemy": "amemaru:gale_echo",
            "variant": "amemaru:gale_echo_bearer",
            "spots": [[396, G + 1, 404], [468, G + 1, 404], [432, G + 1, 432]],
            "den": list(f.route["camp_den"]), "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 320,
            "items": [{"item": "amemaru:silver_feather", "count": 3}, {"item": "amemaru:skyglow_stone", "count": 1}],
            "escaped": "%sは、天幕の奥の羽根置き場へ吹きこんでいった……",
            "caught": "%sがほどけた！ 運んでいた白銀の羽根が、ひらひらと落ちてきた",
        }],
        "defenses": [{
            "id": "vane_guard", "name": "風見の灯の守り", "altar": list(f.route["hub_altar"]), "radius": 30, "reach": 7,
            "seconds": 60, "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:wing_soldier", "count": 2},
                      {"at": 10, "enemy": "amemaru:gale_echo", "count": 2},
                      {"at": 20, "enemy": "amemaru:white_herald", "count": 1},
                      {"at": 30, "enemy": "amemaru:wing_soldier", "count": 3},
                      {"at": 40, "enemy": "amemaru:gale_echo", "count": 2}],
            "spawns": [[412, G + 1, 612], [452, G + 1, 612], [412, G + 1, 648], [452, G + 1, 648]],
            "exp": 400,
            "items": [{"item": "amemaru:skyglow_stone", "count": 2}, {"item": "amemaru:silver_feather", "count": 2}],
            "start": "風見の灯を守れ！ %s秒、風見の柱を倒させるな",
            "done": "%sを守りきった！ 金の風見が、また北を指して回りはじめた",
            "failed": "%sの灯が、白く消えてしまった……",
        }],
        "scatter": {"guardian": "mother", "enemy": "amemaru:cloud_whale", "seconds": 600,
                    "message": "雲鯨の母が雲の下へ沈むと、幼体たちは、母を探すように浅瀬の奥へ泳いでいった……"},
    }


# ================================================================ 階の定義

BRIDGE_ORDER = {"first": 0, "west": 1, "east": 2, "rift_s": 3, "rift_n": 4, "gale": 5}


def sky_json(f):
    return {
        "stand_radius": 1.4,
        "fade_seconds": 3,
        "solo_hold_seconds": 3,
        "solo_seconds": 25,
        "cloud_y": CLOUD_Y,
        "bridges": sorted(f.bridges, key=lambda b: BRIDGE_ORDER[b["id"]]),
        "winds": f.winds,
        "white_skies": f.whites,
        "white_seconds": 5,
        "gate": f.gate,
    }


def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    return {
        "_comment": "塔の16階「天空の回廊」（tools/mapgen/build_floor16.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 4,
        "name": "天空の回廊",
        "chapter_title": "第4章　忘却された神域",
        "recommended_level": [64, 71],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor16/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:heaven_wing",
            "name": "双翼の止まり木",
            "spawn": {"pos": [cx + 0.5, G + 1, cz - 12.5], "yaw": 0},
            "arena": {"center": [cx + 0.5, G + 1, cz + 0.5], "radius": ARENA_R + 1.0, "y_min": G - 2, "y_max": G + 40},
            "seal": [[min(xs), min(ys), min(zs)], [max(xs), max(ys), max(zs)]],
            "start_radius": 44,
            "respawn_seconds": 180,
            "max_players": 6,
            "hp_min_players": 2,
            "hp_per_extra_player": 0.45,
            "attack_per_extra_player": 0.05,
            "pace_per_extra_player": 0.03,
            "enrage_seconds": 1080,
            "exit": {"center": [exc + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
            "next": {"center": [exc + NEXT_DX + 0.5, G + 1, ezc + 0.5], "radius": 2.6},
        },
        "pillars": [],
        "pillars_done": "天門の四つの灯が、すべてともった。止まり木の封印が、ほどけていく……",
        "spawns": spawn_zones(f),
        "guardians": sorted(f.guardians, key=lambda g: g["id"]),
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 雲海の上の澄んだ空（白い光。遠くは雲にかすむ）
        "environment": {"fog": [70, 280], "fog_color": "#DCE8F8", "sky": "heaven"},
        "abyss_y": ABYSS,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "bridges+guardians",
        "sky": sky_json(f),
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.gap = np.zeros((SIZE, SIZE), dtype=bool)
    f.no_rail = np.zeros((SIZE, SIZE), dtype=bool)
    f.bridges = []
    f.winds = []
    f.whites = []
    f.lamps = []
    f.gate = None
    layout(f)
    carve(f)
    island_undersides(f)
    landing(f)
    corridor(f)
    hub(f)
    valley(f)
    archive(f)
    shallows(f)
    rift(f)
    camp(f)
    white_sky(f)
    gale(f)
    plaza(f)
    passage(f)
    arena(f)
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
    struct_dir = os.path.join(out, "floor16") if out else os.path.join(RES, "structures", "map", "floor16")
    json_path = os.path.join(out, "floor16.json") if out else os.path.join(RES, "amemaru", "floors", "floor16.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "光の橋:", [b["id"] for b in f.bridges],
          "風:", len(f.winds), "灯:", len(f.lamps))
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor16_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (150, 186, 226)
    colors = {S_ISLE: (196, 206, 200), S_WALK: (236, 236, 232), S_LANDING: (170, 170, 176), S_VALLEY: (200, 196, 160),
              S_SHALLOWS: (250, 252, 255), S_CAMP: (176, 176, 168), S_ARCHIVE: (120, 126, 140), S_PLAZA: (236, 224, 180),
              S_ARENA: (240, 232, 200), S_WHITE: (255, 255, 255)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    rgb[f.gap] = (255, 214, 120)
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"wing_soldier": (230, 180, 60), "cloud_whale": (120, 170, 230), "gale_echo": (90, 200, 220), "white_herald": (160, 160, 170)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    for w in data["sky"]["winds"]:
        b = w["box"]
        col = {"scout": (40, 140, 255), "updraft": (40, 220, 120), "gust": (255, 80, 80), "stream": (120, 120, 255)}[w["kind"]]
        dr.rectangle((b[0] * scale, b[2] * scale, b[3] * scale, b[5] * scale), outline=col, width=2)
    for b in data["sky"]["bridges"]:
        for p in (b["a"], b["b"]):
            dr.rectangle(((p[0] - 2) * scale, (p[2] - 2) * scale, (p[0] + 2) * scale, (p[2] + 2) * scale),
                         outline=(255, 150, 0) if b["required"] else (255, 220, 120), width=2)
    for v in data["sky"]["white_skies"]:
        dr.rectangle((v[0] * scale, v[2] * scale, v[3] * scale, v[5] * scale), outline=(255, 255, 255), width=2)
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
        dr.ellipse(((x - 2) * scale, (z - 2) * scale, (x + 2) * scale, (z + 2) * scale), outline=(80, 80, 80), width=2)
    gd = data["sky"]["gate"]["door"]["box"]
    dr.rectangle((gd[0] * scale, (gd[2] - 1) * scale, gd[3] * scale, (gd[5] + 1) * scale), outline=(200, 160, 0), width=3)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 200, 200), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
