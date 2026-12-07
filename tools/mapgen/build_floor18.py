"""塔の18階「神域の神殿」の地形と道中とボスの問いの間を組み立て、構造物ファイル（48×48 の区画ごと）と階の定義（floors/floor18.json）を
書き出す（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その17。第4章「忘却された神域」）。

Phase 0-A 9章の18階（確定）：白と金の大神殿。リンク・コアを築いた古代の創設者たちの像と、誓いの碑。重力の向きが変わる回廊。
雑魚は白の神殿騎士・誓約の石像・沈黙の司祭（範囲の音を消す）・光喰い。ボスは問いかけの像（NULLの投影体。フェーズの合間に、参加者
全員へ問いを出す。多数決で次のフェーズの攻撃が変わる。正解はなく、答えは記録されて最終決戦で使われる）。ギミックは誓いの碑（各自が
碑の欠片を一つずつ拾ってはめると、古代の誓いの文が完成する「我らはつながる。傷つくことを、知りながら」）。古代記録「創設者たちの
誓い」「最終断絶の計画書」。物語は18日目（NULLの目的が判明する。NULLがノアに「まだ、そこにいたのか」と語りかける）。ロストの侵食：
完全な静寂の区画がある。

使い方:
  python3 tools/mapgen/build_floor18.py                        # Modの structures/map/floor18/ と floors/floor18.json を書き直す
  python3 tools/mapgen/build_floor18.py /tmp/out --render /tmp/out   # 別の所に書き出して、上から見た地図も描く

決まり（12月7日【補完】。docs/phase8_sanctum.md）：
  - 864×864、高さ128。雲の上に浮かぶ白と金の神殿（17階の記憶の庭園の、さらに上）。床は y40（立つのは 41）。雲海の面は y28。
    y22（奈落 abyss_y）より下へ落ちると、中継の灯か入口へ戻される
  - 区画（14）：白い大階段（降り口）→ 列柱の参道 → 創設者の広間（まん中に誓いの碑。創設者の像7体）→ 西：天秤の前室・逆さの回廊
    （重力の向きが変わる回廊。二つ）・封じられた書庫（最終断絶の計画書・欠片「知りながら」）／東：静寂の聖堂（完全な静寂の区画・
    欠片「傷つくことを、」）・祈りの小部屋（隠し）／北西：誓約の石像の間（欠片「我らは」）／北東：光喰いの地下堂（床が8段低い・
    欠片「つながる。」）→ 至聖所の扉（誓いの文が完成すると開く）→ 奥の回廊 → 至聖所の前庭 → 問いの間（ボス）
  - 誓いの碑（sanctum.phrases）：欠片の祠で欠片を受け取り、碑にはめる。欠片は、ひとりひとつずつ持てる。はめるのも、ひとりひとつ
    （階にいる、まだはめていない人が、残りの欠片より少ないときは、同じ人がもうひとつはめてよい）。4つそろうと誓いの文が完成し、
    至聖所の扉が開く（その日のうち）。封印は「誓いの文（みんな。その日のうち）＋名のある魔物3体（人ごと）」（oath+guardians）
  - 逆さの回廊（sanctum.gravity）：天秤の紋の上でしゃがむと、重さの向きが変わる（床の紋で天井へ「落ち」、天井の紋で床へ戻る）。
    床の切れ目は天井を、天井の切れ目（天窓）は床を歩いて渡る。回廊の外では、もとに戻る。落ちたら回廊の入口へ戻される
  - 天秤の扉（sanctum.balances）：床の皿と天井の皿に、同時にだれかが乗ると開く（その日のうち）。ひとりなら、皿は10秒沈んだまま
  - 静寂の区画（sanctum.silence）：中では効果音も曲も消える（ロスト状態「静寂」）

11階の作り方（tools/mapgen/build_floor11.py の Floor・掘る・書き出す）を借りる（FLOOR と SIZE を18階に。岩を詰める rock_fill は使わない）。
"""
import json
import math
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_floor11 as b11  # noqa: E402

FLOOR = 18
b11.FLOOR = FLOOR          # 11階の部品（宝箱・中継の灯・旅の石の FloorThing）を、18階の印で置く
b11.SIZE = 864             # 18階は 864×864
from build_floor11 import (Floor, Rand, block, carve, chest, finalize, return_circle,  # noqa: E402
                           save_pieces, sign, thing, waypoint, NEXT_DX, Compound, Int, String)

SIZE, HEIGHT, PIECE = b11.SIZE, b11.HEIGHT, b11.PIECE
G = b11.G
CLOUD_Y = G - 12           # 雲海の面（クライアントが描く）
ABYSS = G - 18             # これより下へ落ちると戻される
ORIGIN = (FLOOR * 4096 - SIZE // 2, 60, -SIZE // 2)
HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.normpath(os.path.join(HERE, "..", ".."))
RES = os.path.join(REPO, "src", "main", "resources", "data", "amemaru")
CHEST_LOOT = "amemaru:chests/floor18_temple"
DEEP_LOOT = "amemaru:chests/floor18_deep"

R = Rand(1818)

# 浮かぶ神殿の基壇（白い岩）
b11.ROCK = [("calcite", 26), ("diorite", 18), ("stone", 16), ("andesite", 10), ("smooth_stone", 10), ("tuff", 8), ("polished_diorite", 12)]
MARBLE = [("smooth_quartz", 34), ("quartz_bricks", 24), ("calcite", 18), ("polished_diorite", 14), ("chiseled_quartz_block", 4),
          ("smooth_sandstone", 6)]
STEPS = [("smooth_stone", 20), ("calcite", 26), ("polished_diorite", 18), ("smooth_quartz", 26), ("quartz_bricks", 10)]
HALL_FLOOR = [("smooth_quartz", 40), ("quartz_bricks", 26), ("chiseled_quartz_block", 5), ("smooth_sandstone", 11), ("calcite", 18)]
CHAPEL = [("light_gray_concrete", 22), ("polished_diorite", 24), ("smooth_stone", 24), ("white_concrete_powder", 14), ("calcite", 16)]
UNDER = [("polished_andesite", 24), ("tuff", 22), ("stone_bricks", 18), ("smooth_basalt", 10), ("polished_diorite", 14),
         ("cracked_stone_bricks", 12)]
ARCHIVE = [("dark_oak_planks", 34), ("spruce_planks", 26), ("smooth_quartz", 20), ("quartz_bricks", 20)]
STATUE = [("stone_bricks", 26), ("chiseled_stone_bricks", 8), ("polished_andesite", 22), ("smooth_stone", 22), ("calcite", 22)]
GRAVITY = [("calcite", 34), ("polished_diorite", 26), ("smooth_quartz", 26), ("light_blue_terracotta", 6), ("quartz_bricks", 8)]
ARENA_FLOOR = [("smooth_quartz", 44), ("quartz_bricks", 24), ("calcite", 20), ("chiseled_quartz_block", 4), ("smooth_sandstone", 8)]

S_MARBLE, S_STEPS, S_HALL, S_CHAPEL, S_UNDER, S_ARCHIVE, S_STATUE, S_GRAVITY, S_ARENA = 91, 92, 93, 94, 95, 96, 97, 98, 99
b11.STYLE_TABLE.update({S_MARBLE: MARBLE, S_STEPS: STEPS, S_HALL: HALL_FLOOR, S_CHAPEL: CHAPEL, S_UNDER: UNDER, S_ARCHIVE: ARCHIVE,
                        S_STATUE: STATUE, S_GRAVITY: GRAVITY, S_ARENA: ARENA_FLOOR})

ENTRY = (432, 826)                   # 戻りの円
LANDING_BOX = (392, 776, 472, 840)   # 白い大階段（降り口）
COLONNADE = (410, 664, 454, 775)     # 列柱の参道
HALL = (353, 541, 511, 663)          # 創設者の広間（中。壁は外の1マス）
HALL_TOP = G + 17                    # 広間の屋根
MON = (432, 595)                     # 誓いの碑のまん中（碑の体は x428〜436・z593〜597）
SLOT_Z = 598                         # 欠片をはめる所（碑の南の面の前）
ANTE = (306, 584, 351, 616)          # 天秤の前室（中）
C1 = (232, 596, 304, 604)            # 逆さの回廊・一（中。西へ）
C1_GAP = (258, 274)                  # 回廊・一の床の切れ目（x）
JUNC = (219, 593, 231, 607)          # 回廊の曲がり角（ふつうの重さ）
C2 = (222, 519, 230, 592)            # 逆さの回廊・二（中。北へ）
C2_FLOOR_GAPS = [(570, 580), (536, 548)]   # 回廊・二の床の切れ目（z）
C2_CEIL_GAPS = [(553, 562)]                # 回廊・二の天井の切れ目（天窓。z）
ARCH = (152, 462, 238, 517)          # 封じられた書庫（中）
CHAPEL_BOX = (521, 571, 741, 629)    # 静寂の聖堂（中）
HIDDEN = (640, 551, 664, 567)        # 祈りの小部屋（聖堂の北。隠し）
STATUE_BOX = (268, 372, 366, 472)    # 誓約の石像の間（中）
UNDER_BOX = (498, 372, 596, 472)     # 光喰いの地下堂（中。床は G-8）
UNDER_G = G - 8
NCOR = (424, 256, 440, 539)          # 奥の回廊（中）
PLAZA_C = (432, 232, 30)             # 至聖所の前庭
GATE_Z = 199                         # 至聖所の大門（いつも開いている）
SEAL_Z = 178                         # 問いの間の封印
PASS = (426, 158, 438, 203)          # 大門から問いの間への道
ARENA = (432, 110)                   # 問いの間のまん中
ARENA_R = 52
PAN_DX = 24                          # 天秤の皿（まん中から東西へ）
ANSWER_DZ = 24                       # 答えの円（まん中から南北へ）
GRAV_TOP = G + 12                    # 回廊の天井のブロック（天井を歩くとき、頭がここに当たる）


def stairs(mat, facing, half="bottom"):
    return block(mat + "_stairs", facing=facing, half=half, shape="straight", waterlogged=False)


def slab(mat, kind="bottom"):
    return block(mat + "_slab", type=kind, waterlogged=False)


def pane(name="white_stained_glass_pane"):
    return block(name, north=False, south=False, east=False, west=False, waterlogged=False)


def lantern(hanging=False):
    return block("lantern", hanging=hanging, waterlogged=False)


# ================================================================ 2Dの形

def rect(f, box, style, floor=G, r=0):
    """長四角の床（r があると、四つの角を半径 r の円で落とす）"""
    b11.carve_rect(f, box, floor=floor, ceil=40, style=style)
    if r <= 0:
        return
    x0, z0, x1, z1 = box
    for (cx, cz, sx, sz) in ((x0 + r, z0 + r, -1, -1), (x1 - r, z0 + r, 1, -1), (x0 + r, z1 - r, -1, 1), (x1 - r, z1 - r, 1, 1)):
        for dx in range(0, r + 1):
            for dz in range(0, r + 1):
                if math.hypot(dx, dz) > r + 0.3:
                    f.play[cx + sx * dx, cz + sz * dz] = False


def disk(f, cx, cz, r, style, floor=G):
    b11.carve_disk(f, cx, cz, r, floor=floor, ceil=40, style=style)


def layout(f):
    rect(f, LANDING_BOX, S_STEPS, r=14)
    rect(f, COLONNADE, S_MARBLE)
    rect(f, HALL, S_HALL)
    # 広間の南の入口（参道とつなぐ）・西の戸（前室へ）・東の戸（聖堂へ）・北の戸（至聖所の扉・北西と北東の戸）
    rect(f, (426, 663, 438, 665), S_HALL)
    rect(f, (351, 596, 353, 604), S_HALL)
    rect(f, ANTE, S_MARBLE)
    rect(f, (305, 596, 306, 604), S_GRAVITY)
    # 逆さの回廊・一（床の切れ目は、あとで抜く）・曲がり角・回廊・二
    rect(f, C1, S_GRAVITY)
    rect(f, JUNC, S_MARBLE)
    rect(f, C2, S_GRAVITY)
    rect(f, (224, 517, 228, 518), S_GRAVITY)      # 天秤の扉の所
    rect(f, ARCH, S_ARCHIVE)
    # 東：聖堂への渡り廊下・聖堂・祈りの小部屋への細い隙間
    rect(f, (511, 596, 521, 604), S_HALL)
    rect(f, CHAPEL_BOX, S_CHAPEL)
    rect(f, (652, 567, 652, 571), S_CHAPEL)
    rect(f, HIDDEN, S_CHAPEL)
    # 北西：石像の間への道・石像の間
    rect(f, (360, 473, 366, 541), S_MARBLE)
    rect(f, STATUE_BOX, S_STATUE)
    # 北東：地下堂への坂（あとで高さを下げる）・地下堂
    rect(f, (498, 473, 504, 541), S_UNDER)
    rect(f, UNDER_BOX, S_UNDER, floor=UNDER_G)
    # 北：至聖所の扉の所・奥の回廊・前庭・大門から問いの間への道・問いの間
    rect(f, (428, 539, 436, 541), S_HALL)
    rect(f, NCOR, S_MARBLE)
    disk(f, PLAZA_C[0], PLAZA_C[1], PLAZA_C[2], S_MARBLE)
    b11.carve_rect(f, PASS, floor=G, ceil=40, style=S_MARBLE)
    disk(f, ARENA[0], ARENA[1], ARENA_R, S_ARENA)


def ramp(f):
    """北東の戸から地下堂への坂（z530 から z499 まで、4マスで1段下がる）"""
    for z in range(473, 542):
        if z >= 530:
            h = G
        elif z <= 499:
            h = UNDER_G
        else:
            h = G - (530 - z) // 4
            h = max(UNDER_G, h)
        for x in range(498, 505):
            f.fh[x, z] = h


def gaps(f):
    """逆さの回廊の床の切れ目（下は雲の淵）"""
    x0, z0, x1, z1 = C1
    for x in range(C1_GAP[0], C1_GAP[1] + 1):
        for z in range(z0, z1 + 1):
            f.play[x, z] = False
    x0, z0, x1, z1 = C2
    for (za, zb) in C2_FLOOR_GAPS:
        for z in range(za, zb + 1):
            for x in range(x0, x1 + 1):
                f.play[x, z] = False


def island_undersides(f):
    """浮かぶ神殿の下を、白い岩の基壇にする（ふちから遠いほど深い。回廊は薄い）"""
    from scipy import ndimage  # noqa: PLC0415
    land = f.play | f.wall_cols
    dist = ndimage.distance_transform_edt(land)
    rock_ids = [f.idx(block(n)) for n, _ in b11.ROCK]
    xs, zs = np.nonzero(land)
    for x, z in zip(xs.tolist(), zs.tolist()):
        fh = int(f.fh[x, z]) if f.play[x, z] else G
        thin = f.style[x, z] == S_GRAVITY or (C1[0] <= x <= C1[2] and C1[1] - 1 <= z <= C1[3] + 1) \
            or (C2[0] - 1 <= x <= C2[2] + 1 and C2[1] <= z <= C2[3])
        depth = 2 + (2 if thin else min(26, int(dist[x, z] * 0.7) + (hash((x * 31, z * 17)) % 4)))
        y0 = max(2, fh - depth)
        sel = rock_ids[(x * 7 + z * 13) % len(rock_ids)]
        if f.play[x, z]:
            f.v[x, y0:fh, z] = sel
        else:
            col = f.v[x, y0:G + 1, z]
            col[col == 0] = sel


# ================================================================ 壁・屋根・柱

def wall_mat(x, y, z, base=G):
    """白い壁（下の帯は磨いた閃緑岩・まん中は石英レンガ・金の帯）"""
    h = y - base
    if h <= 1:
        return block("polished_diorite")
    if h in (7, 14):
        return block("smooth_sandstone")
    return block("quartz_bricks")


def shell(f, box, y0, y1, doors=(), mat=wall_mat, windows=None, base=G):
    """長四角（中）のまわりの壁（外の1マス）。doors：あけておく箱 (x0, y0, z0, x1, y1, z1)。windows：(下, 上, 間) の窓"""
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
        corner = x in (x0 - 1, x1 + 1) and z in (z0 - 1, z1 + 1)
        f.wall_cols[x, z] = True
        f.reserved[x, z] = True
        for y in range(y0, y1 + 1):
            if in_door(x, y, z):
                continue
            st = mat(x, y, z, base)
            if corner:
                st = block("quartz_pillar", axis="y")
            elif windows is not None:
                wl, wh, step = windows
                along = x if z in (z0 - 1, z1 + 1) else z
                if wl <= y <= wh and along % step == 0:
                    st = pane()
            f.put(x, y, z, st)


def roof(f, box, y, oculus=None, mat="smooth_quartz", skip=()):
    """平らな屋根（壁の上まで）。oculus=(cx, cz, r)：まん中の天窓。skip：天窓にする箱 (x0, z0, x1, z1)"""
    x0, z0, x1, z1 = box
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            if oculus is not None and math.hypot(x - oculus[0], z - oculus[1]) <= oculus[2]:
                continue
            if any(a <= x <= c and b <= z <= d for (a, b, c, d) in skip):
                continue
            f.put(x, y, z, block(mat))
    # 屋根のふちの金の帯
    for x in range(x0 - 1, x1 + 2):
        for z in (z0 - 1, z1 + 1):
            f.put(x, y + 1, z, slab("smooth_sandstone"))
    for z in range(z0 - 1, z1 + 2):
        for x in (x0 - 1, x1 + 1):
            f.put(x, y + 1, z, slab("smooth_sandstone"))


def pillar(f, x, z, top, base=G, cap=True):
    """白い柱（足もとと頭は彫った石英。頭に金）"""
    if not (0 <= x < SIZE and 0 <= z < SIZE):
        return
    f.put(x, base + 1, z, block("chiseled_quartz_block"))
    for y in range(base + 2, top):
        f.put(x, y, z, block("quartz_pillar", axis="y"))
    if cap:
        f.put(x, top, z, block("chiseled_quartz_block"))
        f.put(x, top + 1, z, slab("smooth_sandstone"))
    f.reserved[x, z] = True


def light_row(f, x0, z0, x1, z1, y, step=6):
    """天井の灯（海の灯を天井に埋める。上に屋根のある所だけ）"""
    for x in range(x0, x1 + 1, step):
        for z in range(z0, z1 + 1, step):
            if f.get(x, y + 1, z) is not None:
                f.put(x, y, z, block("sea_lantern"))


# ================================================================ 小さな部品

def ground_ok(f, x, z, y=G):
    return 0 <= x < SIZE and 0 <= z < SIZE and f.play[x, z] and int(f.fh[x, z]) == y and not f.reserved[x, z]


def tablet(f, key, x, z, title, sign_rot=0, y=G, face=None):
    """石板（近づくと読める）と、その札。札は石板の前（sign_rot の向き。face で札の向きだけ変える）。石板の石は、どの階も同じ
    彫りの石（chiseled_stone_bricks。道中の決まり。白い神殿の中でも、灰色の彫りの石で「読めるもの」とわかるように）"""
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
        sign_rot = 16 - sign_rot     # 東のわき（4）は東向き（12）・西のわき（12）は西向き（4）
    if f.play[sx, sz] and not f.reserved[sx, sz]:
        sign(f, sx, y + 1, sz, sign_rot, [title, "", "近づくと読める", ""])
        f.reserved[sx, sz] = True


def campfire(f, key, x, z, y=G):
    f.put(x, y + 1, z, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.route[key] = (x, y + 1, z)
    f.reserved[x, z] = True
    for (bx, bz) in ((x - 3, z), (x + 3, z), (x, z - 3)):
        if f.play[bx, bz] and not f.reserved[bx, bz]:
            f.put(bx, y + 1, bz, slab("quartz"))
            f.reserved[bx, bz] = True


def brazier(f, x, z, y=G):
    """金の火鉢（石英の台に、かがり火）"""
    f.put(x, y + 1, z, block("chiseled_quartz_block"))
    f.put(x, y + 2, z, block("campfire", lit=True, facing="north", signal_fire=False, waterlogged=False))
    f.reserved[x, z] = True


def banner(f, x, y, z, facing):
    f.put(x, y, z, block("white_wall_banner", facing=facing))


SIDES = {"s": (0, 1, 0), "n": (0, -1, 8), "e": (1, 0, 12), "w": (-1, 0, 4)}


def founder(f, key, x, z, title, emblem, side):
    """創設者の像（3×3の台に、白い姿。手に持つ物 emblem）と、台の前の札（side の側。広間のまん中を向く）"""
    sdx, sdz, face_sign = SIDES[side]
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            f.put(x + dx, G + 1, z + dz, block("chiseled_quartz_block") if (dx + dz) % 2 else block("quartz_bricks"))
            f.reserved[x + dx, z + dz] = True
    for y in range(G + 2, G + 6):
        f.put(x, y, z, block("quartz_pillar", axis="y"))
    f.put(x, G + 6, z, block("chiseled_quartz_block"))
    f.put(x, G + 7, z, block("smooth_quartz"))
    # 肩と腕（石英の階段）
    f.put(x - 1, G + 5, z, stairs("quartz", "east", "top"))
    f.put(x + 1, G + 5, z, stairs("quartz", "west", "top"))
    f.put(x + sdx, G + 4, z + sdz, emblem)
    sx, sz = x + sdx * 2, z + sdz * 2
    if f.play[sx, sz] and not f.reserved[sx, sz]:
        sign(f, sx, G + 1, sz, face_sign, ["創設者の像", title, "", ""])
        f.reserved[sx, sz] = True
    f.founders.append({"id": key, "title": title, "pos": [x, G + 1, z]})


# ================================================================ 区画

def landing(f):
    """白い大階段（降り口）：戻りの円・旅の石・休み処・入口の碑。北へ大きな階段の飾り"""
    x0, z0, x1, z1 = LANDING_BOX
    cx, cz = ENTRY
    return_circle(f, cx, G, cz)
    f.travel_stone = (cx - 8, G + 1, cz - 6)
    f.put(cx - 8, G + 1, cz - 6, block("amemaru:travel_stone"), thing(0, "travel"))
    f.reserved[cx - 8, cz - 6] = True
    sign(f, cx + 6, G + 1, cz - 6, 8, ["18階", "神域の神殿", "", "誓いを、ふたたび"])
    f.reserved[cx + 6, cz - 6] = True
    campfire(f, "landing_rest", 454, 806)
    i = chest(f, 400, G + 1, 812, "east")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "guide_tablet", 412, 800, "神殿の入口の碑")
    # 北のはしに、参道へ上がる白い段（飾り。両わきに金の火鉢）
    for (bx, bz) in ((420, 782), (444, 782), (404, 830), (460, 830)):
        brazier(f, bx, bz)
    for x in (414, 450):
        pillar(f, x, 778, G + 9)
    f.story_zones.append({"id": "enter", "box": [x0, G, z0, x1, G + 20, z1]})
    f.story_zones.append({"id": "landing", "box": [x0, G, z0, x1, G + 20, z1]})


def colonnade(f):
    """列柱の参道：二列の白い柱と、騎士の像。北のはしに広間の南の入口"""
    x0, z0, x1, z1 = COLONNADE
    for z in range(z0 + 4, z1 - 2, 8):
        pillar(f, x0 + 3, z, G + 10)
        pillar(f, x1 - 3, z, G + 10)
        # 柱の頭をつなぐ梁（白い板）
        for x in range(x0 + 3, x1 - 2):
            if (z - z0) % 16 == 4:
                f.put(x, G + 11, z, slab("smooth_quartz", "top"))
    # 道のまん中の金の線（磨いた砂岩）
    for z in range(z0, z1 + 1):
        if f.play[432, z] and not f.reserved[432, z]:
            f.put(432, G, z, block("smooth_sandstone"))
    # 騎士の像（剣を立てた白い像。列柱の外がわ）
    for z in (690, 730, 760):
        for x in (x0 + 1, x1 - 1):
            if ground_ok(f, x, z):
                f.put(x, G + 1, z, block("chiseled_quartz_block"))
                f.put(x, G + 2, z, block("quartz_pillar", axis="y"))
                f.put(x, G + 3, z, block("quartz_pillar", axis="y"))
                f.put(x, G + 4, z, block("chiseled_quartz_block"))
                f.put(x, G + 5, z, block("lightning_rod", facing="up", powered=False, waterlogged=False))
                f.reserved[x, z] = True
    tablet(f, "col_tablet", 446, 712, "参道の碑", sign_rot=12)
    i = chest(f, 414, G + 1, 700, "east")
    f.chest_loot[i] = CHEST_LOOT
    # 追いかけっこの巣（金箔を運ぶ光喰いが逃げこむ、柱の陰のくぼみ）
    nx, nz = 452, 768
    f.put(nx, G, nz, block("gold_block"))
    f.route["col_den"] = (nx, G + 1, nz)
    f.reserved[nx, nz] = True
    f.story_zones.append({"id": "colonnade", "box": [x0, G, z0, x1, G + 20, z1]})


SLOTS = [("we", "我らは", G + 5), ("connect", "つながる。", G + 4), ("hurt", "傷つくことを、", G + 3), ("knowing", "知りながら", G + 2)]


def hall(f):
    """創設者の広間：白と金の大広間。まん中に誓いの碑（欠片をはめる所4つ）。まわりに創設者の像7体。屋根のまん中に丸い天窓"""
    x0, z0, x1, z1 = HALL
    doors = [
        (426, G + 1, z1 + 1, 438, G + 10, z1 + 1),     # 南の入口（参道から）
        (x0 - 1, G + 1, 596, x0 - 1, G + 8, 604),      # 西の戸（天秤の前室へ）
        (x1 + 1, G + 1, 596, x1 + 1, G + 9, 604),      # 東の戸（聖堂へ）
        (428, G + 1, z0 - 1, 436, G + 8, z0 - 1),      # 北の戸（至聖所の扉）
        (360, G + 1, z0 - 1, 366, G + 7, z0 - 1),      # 北西の戸（石像の間へ）
        (498, G + 1, z0 - 1, 504, G + 7, z0 - 1),      # 北東の戸（地下堂へ）
    ]
    shell(f, HALL, G - 2, HALL_TOP, doors=doors, windows=(G + 9, G + 12, 6))
    roof(f, HALL, HALL_TOP, oculus=(MON[0], MON[1] + 2, 13))
    light_row(f, x0 + 4, z0 + 4, x1 - 4, z1 - 4, HALL_TOP - 1, step=12)
    # 天窓のふちの金の輪
    for k in range(64):
        a = 2.0 * math.pi * k / 64
        x, z = int(round(MON[0] + math.cos(a) * 13.5)), int(round(MON[1] + 2 + math.sin(a) * 13.5))
        f.put(x, HALL_TOP, z, block("smooth_sandstone"))
    # 内の柱の列（屋根を支える）
    for x in range(x0 + 10, x1 - 8, 16):
        for z in (z0 + 12, z1 - 12):
            if abs(x - 432) > 8:
                pillar(f, x, z, HALL_TOP - 1, cap=False)
    # 誓いの碑（白い石の大きな碑。金のふち。南の面に、欠片をはめる所4つ）
    for x in range(MON[0] - 4, MON[0] + 5):
        for z in range(MON[1] - 2, MON[1] + 3):
            top = G + 12 - (abs(x - MON[0]) // 2)
            for y in range(G + 1, top + 1):
                edge = x in (MON[0] - 4, MON[0] + 4) or y == top
                f.put(x, y, z, block("smooth_sandstone") if edge and (y + x) % 3 == 0 else
                      block("quartz_pillar", axis="y") if x in (MON[0] - 4, MON[0] + 4) else block("quartz_bricks"))
            f.reserved[x, z] = True
    f.put(MON[0], G + 13, MON[1], block("end_rod", facing="up"))
    # 碑のまわりの段（金の輪）
    for dx in range(-10, 11):
        for dz in range(-10, 11):
            d = math.hypot(dx, dz)
            x, z = MON[0] + dx, MON[1] + 2 + dz
            if 8.5 <= d <= 9.5 and f.play[x, z] and not f.reserved[x, z]:
                f.put(x, G, z, block("smooth_sandstone"))
    for name, text, y in SLOTS:
        idx = len(f.slots)
        f.put(MON[0], y, SLOT_Z, block("amemaru:oath_slot", facing="south", filled=False), thing(idx, name))
        f.slots.append({"id": name, "text": text, "slot": [MON[0], y, SLOT_Z]})
    f.reserved[MON[0], SLOT_Z] = True
    # 創設者たちの誓いの台（碑の南東）
    rx, rz = 442, 606
    f.put(rx, G + 1, rz, block("amemaru:sanctum_record", facing="south"), thing(0, "founders_oath"))
    f.reserved[rx, rz] = True
    f.relics.append({"id": "founders_oath", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:story/f18_founders_read",
                     "event": "amemaru:floor18/founders_oath", "record": "amemaru:f18_founders_oath"})
    # 創設者の像（7体。手に持つ物は、灯・鍵・糸巻き・盾・書・差しのべた手・のみ）
    founder(f, "lamp", 368, 562, "灯を掲げる人", lantern(), "e")
    founder(f, "key", 368, 640, "鍵を持つ人", block("tripwire_hook", facing="east", attached=False, powered=False), "e")
    founder(f, "thread", 496, 562, "糸を紡ぐ人", block("white_wool"), "w")
    founder(f, "shield", 496, 640, "盾を置く人", block("polished_diorite_wall", up=True, north="none", south="none", east="none",
                                                     west="none", waterlogged=False), "w")
    founder(f, "book", 432, 552, "書を開く人", block("lectern", facing="south", has_book=False, powered=False), "s")
    founder(f, "hand", 396, 646, "手を差しのべる人", block("quartz_slab", type="bottom", waterlogged=False), "e")
    founder(f, "chisel", 468, 646, "名を刻む人", block("lightning_rod", facing="up", powered=False, waterlogged=False), "w")
    waypoint(f, "hall", "広間の灯", 414, G + 1, 646, 0)
    f.reserved[414, 646] = True
    campfire(f, "hall_rest", 450, 646)
    tablet(f, "hall_tablet", 404, 612, "広間の銘", sign_rot=4)
    tablet(f, "founders_tablet", 460, 612, "創設者の像の銘", sign_rot=12)
    i = chest(f, x0 + 6, G + 1, z0 + 6, "east")
    f.chest_loot[i] = CHEST_LOOT
    for (bx, bz) in ((420, 626), (444, 626)):
        brazier(f, bx, bz)
    for z in range(z0 + 8, z1 - 6, 14):
        banner(f, x0, G + 8, z, "east")
        banner(f, x1, G + 8, z, "west")
    f.oath_room = [MON[0] - 18, G, MON[1] - 12, MON[0] + 18, G + 16, MON[1] + 22]
    f.noa = [MON[0] + 3.5, G + 1, SLOT_Z + 5.5, 180.0]
    f.story_zones.append({"id": "hall", "box": [x0, G, z0, x1, G + 16, z1]})
    f.story_zones.append({"id": "oath_room", "box": list(f.oath_room)})


def gravity_wing(f):
    """西：天秤の前室・逆さの回廊・一・曲がり角・逆さの回廊・二・天秤の扉"""
    # 天秤の前室（ふつうの重さ。手引きの札）
    x0, z0, x1, z1 = ANTE
    shell(f, ANTE, G - 2, G + 13, doors=[(x1 + 1, G + 1, 596, x1 + 1, G + 8, 604), (x0 - 1, G + 1, 596, x0 - 1, G + 11, 604)],
          windows=(G + 6, G + 8, 5))
    roof(f, ANTE, G + 14)
    light_row(f, x0 + 3, z0 + 3, x1 - 3, z1 - 3, G + 13, step=8)
    tablet(f, "ante_tablet", 330, 590, "天秤の前室の札", sign_rot=0)
    # 天秤の紋の見本（さわっても何も起きない。紋の形を見せる）
    f.put(340, G + 1, 610, block("amemaru:gravity_glyph", ceiling=False))
    f.reserved[340, 610] = True
    # 逆さの回廊・一（西へ）。壁と天井。天井は GRAV_TOP の1枚
    gx0, gz0, gx1, gz1 = C1
    shell(f, C1, G - 3, GRAV_TOP, doors=[(gx1 + 1, G + 1, gz0, gx1 + 1, G + 11, gz1), (gx0 - 1, G + 1, gz0, gx0 - 1, G + 11, gz1)],
          windows=(G + 5, G + 7, 4))
    for x in range(gx0 - 1, gx1 + 2):
        for z in range(gz0 - 1, gz1 + 2):
            f.put(x, GRAV_TOP, z, block("smooth_quartz"))
            f.put(x, GRAV_TOP + 1, z, slab("smooth_quartz"))
    # 曲がり角（ふつうの重さ）
    jx0, jz0, jx1, jz1 = JUNC
    shell(f, JUNC, G - 3, G + 13, doors=[(jx1 + 1, G + 1, gz0, jx1 + 1, G + 11, gz1), (222, G + 1, jz0 - 1, 230, G + 11, jz0 - 1)],
          windows=(G + 6, G + 8, 4))
    roof(f, JUNC, G + 13)
    f.put(225, G + 12, 600, block("sea_lantern"))
    tablet(f, "junc_tablet", 221, 605, "曲がり角の札", sign_rot=4)
    # 逆さの回廊・二（北へ）。天井に天窓（切れ目）
    cx0, cz0, cx1, cz1 = C2
    shell(f, C2, G - 3, GRAV_TOP, doors=[(cx0, G + 1, cz1 + 1, cx1, G + 11, cz1 + 1)], windows=(G + 5, G + 7, 4))
    for x in range(cx0 - 1, cx1 + 2):
        for z in range(cz0, cz1 + 1):
            if any(a <= z <= b for (a, b) in C2_CEIL_GAPS) and cx0 <= x <= cx1:
                continue
            f.put(x, GRAV_TOP, z, block("smooth_quartz"))
            f.put(x, GRAV_TOP + 1, z, slab("smooth_quartz"))
    # 天窓のふちに金の縁（下から見える）
    for (a, b) in C2_CEIL_GAPS:
        for x in range(cx0, cx1 + 1):
            f.put(x, GRAV_TOP, a - 1, block("smooth_sandstone"))
            f.put(x, GRAV_TOP, b + 1, block("smooth_sandstone"))
    # 床の切れ目のふちに金の縁（上から見える）
    for x in range(C1_GAP[0] - 1, C1_GAP[1] + 2, C1_GAP[1] - C1_GAP[0] + 2):
        for z in range(gz0, gz1 + 1):
            f.put(x, G, z, block("smooth_sandstone"))
    for (a, b) in C2_FLOOR_GAPS:
        for x in range(cx0, cx1 + 1):
            f.put(x, G, a - 1, block("smooth_sandstone"))
            f.put(x, G, b + 1, block("smooth_sandstone"))
    # 回廊の灯（壁の上の方に）
    for x in range(gx0 + 2, gx1, 8):
        f.put(x, G + 9, gz0 - 1, block("sea_lantern"))
        f.put(x, G + 9, gz1 + 1, block("sea_lantern"))
    for z in range(cz0 + 2, cz1, 8):
        f.put(cx0 - 1, G + 9, z, block("sea_lantern"))
        f.put(cx1 + 1, G + 9, z, block("sea_lantern"))
    # 天秤の紋（床の紋：しゃがむと天井へ。天井の紋：しゃがむと床へ）。西へ・北へ行く紋は x228 側、戻る紋は x224 側に
    floor_glyphs = [(282, 598), (252, 602), (228, 583), (228, 550), (224, 534), (224, 565), (226, 522)]
    ceil_glyphs = [(254, 598), (278, 602), (228, 566), (228, 532), (224, 551), (224, 584), (226, 524)]
    for (x, z) in floor_glyphs:
        f.put(x, G + 1, z, block("amemaru:gravity_glyph", ceiling=False))
        f.floor_glyphs.append([x, G + 1, z])
    for (x, z) in ceil_glyphs:
        f.put(x, GRAV_TOP - 1, z, block("amemaru:gravity_glyph", ceiling=True))
        f.ceil_glyphs.append([x, GRAV_TOP - 1, z])
    # 天秤の扉（回廊・二の北のはし）。床の皿と天井の皿
    door = {"box": [224, G + 1, 518, 228, G + 5, 518], "block": "amemaru:sanctum_door"}
    for x in range(cx0 - 1, cx1 + 2):
        for y in range(G + 1, GRAV_TOP + 1):
            if 224 <= x <= 228 and y <= G + 5:
                f.put(x, y, 518, block("amemaru:sanctum_door"))
                continue
            f.put(x, y, 518, block("quartz_bricks") if y != G + 7 else block("smooth_sandstone"))
        f.reserved[x, 518] = True
    f.put(223, G + 1, 521, block("amemaru:balance_plate", ceiling=False, lit=False))
    f.put(229, GRAV_TOP - 1, 521, block("amemaru:balance_plate", ceiling=True, lit=False))
    f.balances.append({"id": "archive", "name": "書庫の天秤の扉", "floor": [223, G + 1, 521], "ceiling": [229, GRAV_TOP - 1, 521],
                       "door": door, "hold_seconds": 2, "solo_hold_seconds": 10})
    f.gravity_zones.append({"id": "c1", "name": "逆さの回廊・一", "box": [gx0, G - 12, gz0, gx1, G + 24, gz1], "floor_y": G,
                            "ceiling_y": GRAV_TOP, "low": G - 4, "high": GRAV_TOP + 3,
                            "checkpoint": {"pos": [310.5, G + 1, 600.5], "yaw": 90}})
    f.gravity_zones.append({"id": "c2", "name": "逆さの回廊・二", "box": [cx0, G - 12, cz0, cx1, G + 24, cz1], "floor_y": G,
                            "ceiling_y": GRAV_TOP, "low": G - 4, "high": GRAV_TOP + 3,
                            "checkpoint": {"pos": [225.5, G + 1, 600.5], "yaw": 180}})
    f.wing = [JUNC[0] - 2, G - 14, C2[1] - 2, ANTE[2] + 1, G + 26, ANTE[3] + 1]
    f.story_zones.append({"id": "ante", "box": [x0, G, z0, x1, G + 14, z1]})
    f.story_zones.append({"id": "gravity", "box": [gx0, G - 2, gz0, gx1, G + 14, gz1]})
    f.story_zones.append({"id": "gravity2", "box": [cx0, G - 2, cz0, cx1, G + 14, cz1]})


def archive(f):
    """封じられた書庫：古い本棚の並ぶ部屋。最終断絶の計画書の台・欠片「知りながら」の祠・書庫の灯"""
    x0, z0, x1, z1 = ARCH
    shell(f, ARCH, G - 2, G + 12, doors=[(224, G + 1, z1 + 1, 228, G + 5, z1 + 1)], windows=(G + 6, G + 8, 7))
    roof(f, ARCH, G + 12)
    light_row(f, x0 + 4, z0 + 4, x1 - 4, z1 - 4, G + 11, step=10)
    # 本棚の列（東西に長い棚。あいだを歩く）
    for z in range(z0 + 14, z1 - 10, 8):
        for x in range(x0 + 6, x1 - 18):
            if (x - x0) % 22 in (0, 1, 2):
                continue
            for y in range(G + 1, G + 5):
                f.put(x, y, z, block("bookshelf"))
            f.reserved[x, z] = True
    # 計画書の台（北のまん中。鎖で封じられていた跡）
    rx, rz = 196, z0 + 6
    f.put(rx, G + 1, rz, block("amemaru:sanctum_record", facing="south"), thing(1, "final_severance"))
    f.reserved[rx, rz] = True
    for (cx_, cz_) in ((rx - 2, rz), (rx + 2, rz)):
        for y in range(G + 1, G + 5):
            f.put(cx_, y, cz_, block("chain", axis="y", waterlogged=False))
        f.reserved[cx_, cz_] = True
    f.relics.append({"id": "final_severance", "pos": [rx, G + 1, rz], "items": [], "flag": "amemaru:story/f18_plan_read",
                     "event": "amemaru:floor18/plan", "record": "amemaru:f18_final_severance"})
    # 欠片「知りながら」の祠（北西のすみ）
    f.shrines["knowing"] = (x0 + 12, G + 1, z0 + 6)
    waypoint(f, "archive", "書庫の灯", 214, G + 1, 506, 180)
    f.reserved[214, 506] = True
    tablet(f, "archive_tablet", 232, 496, "書庫の注意書き", sign_rot=12)
    i = chest(f, x0 + 4, G + 1, z1 - 4, "east")
    f.chest_loot[i] = DEEP_LOOT
    f.story_zones.append({"id": "archive", "box": [x0, G, z0, x1, G + 12, z1]})


def chapel(f):
    """静寂の聖堂：灰白の長い堂。柱の列で側廊を分ける。東の奥に欠片「傷つくことを、」の祠。中はすべて静寂（効果音も曲も消える）"""
    x0, z0, x1, z1 = CHAPEL_BOX
    # 渡り廊下（広間の東の戸から）
    shell(f, (513, 596, 519, 604), G - 2, G + 10, doors=[(512, G + 1, 596, 512, G + 9, 604), (520, G + 1, 596, 520, G + 9, 604)])
    roof(f, (513, 596, 519, 604), G + 10)
    shell(f, CHAPEL_BOX, G - 2, G + 17, doors=[(x0 - 1, G + 1, 596, x0 - 1, G + 9, 604), (652, G + 1, z0 - 1, 652, G + 2, z0 - 1)],
          windows=(G + 10, G + 13, 8),
          mat=lambda x, y, z, base: block("polished_diorite") if y - base <= 1 else block("smooth_stone") if (y - base) % 7 == 0
          else block("light_gray_concrete") if (x + y) % 9 == 0 else block("calcite"))
    roof(f, CHAPEL_BOX, G + 18, mat="smooth_stone")
    light_row(f, x0 + 8, z0 + 10, x1 - 8, z1 - 10, G + 17, step=20)
    for x in range(x0 + 8, x1 - 30, 10):
        for z in (580, 620):
            pillar(f, x, z, G + 16, cap=False)
    # 長い灰色の垂れ幕（音を吸う）
    for x in range(x0 + 13, x1 - 30, 20):
        for (z, facing) in ((z0, "south"), (z1, "north")):
            for y in range(G + 6, G + 12):
                f.put(x, y, z, block("light_gray_wool"))
    # 東の奥（祭壇）：一段高い台と、欠片の祠
    for x in range(x1 - 26, x1 + 1):
        for z in range(z0 + 10, z1 - 9):
            f.put(x, G, z, block("polished_diorite") if (x + z) % 3 else block("chiseled_quartz_block"))
    f.shrines["hurt"] = (x1 - 5, G + 1, 600)
    for (bx, bz) in ((x1 - 10, 588), (x1 - 10, 612)):
        f.put(bx, G + 1, bz, block("chiseled_quartz_block"))
        f.put(bx, G + 2, bz, block("candle", candles=4, lit=False, waterlogged=False))
        f.reserved[bx, bz] = True
    f.guardians.append({"id": "high_priest", "enemy": "amemaru:silent_priest", "variant": "amemaru:high_priest",
                        "pos": [x1 - 20.5, G + 1, 600.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, x1 - 14, G + 1, z0 + 12, "south", "high_priest")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "chapel_tablet", x0 + 6, 612, "聖堂の札", sign_rot=12, face=6)
    i = chest(f, x0 + 40, G + 1, z1 - 3, "north")
    f.chest_loot[i] = CHEST_LOOT
    # 祈りの小部屋（北の壁の、細い隙間の先。だれも来ない）
    hx0, hz0, hx1, hz1 = HIDDEN
    shell(f, HIDDEN, G - 2, G + 8, doors=[(652, G + 1, hz1 + 1, 652, G + 2, hz1 + 1)])
    roof(f, HIDDEN, G + 8, mat="smooth_stone")
    f.put(652, G + 7, 559, lantern(True))
    for x in (651, 653):
        for y in range(G - 2, G + 4):
            f.put(x, y, 569, block("smooth_stone"))
        f.wall_cols[x, 569] = True
        f.reserved[x, 569] = True
    for x in range(651, 654):
        f.put(x, G + 3, 569, block("smooth_stone"))
    i = chest(f, hx0 + 3, G + 1, hz0 + 3, "east")
    f.chest_loot[i] = DEEP_LOOT
    tablet(f, "hidden_tablet", hx1 - 4, hz0 + 5, "祈りの小部屋の書きつけ", sign_rot=0)
    f.silence.append({"id": "chapel", "box": [x0 - 1, G - 4, z0 - 1, x1 + 1, G + 20, z1 + 1], "complete": True})
    f.silence.append({"id": "hidden", "box": [hx0 - 1, G - 4, hz0 - 1, hx1 + 1, G + 12, hz1 + 1], "complete": True})
    f.story_zones.append({"id": "chapel", "box": [x0, G, z0, x1, G + 18, z1]})
    f.story_zones.append({"id": "hidden", "box": [hx0, G, hz0, hx1, G + 8, hz1]})


STATUE_SPOTS = [(290, 396), (344, 396), (290, 418), (344, 418), (290, 440), (344, 440), (290, 460), (344, 460)]


def statue_hall(f):
    """誓約の石像の間：灰白の石の間に、誓約の石像が二列に並ぶ（近づくと目覚める）。北の奥に欠片「我らは」の祠"""
    x0, z0, x1, z1 = STATUE_BOX
    # 広間の北西の戸からの道（低い欄干）
    for z in range(473, 540):
        for x in (359, 367):
            f.put(x, G + 1, z, block("diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)
                  if z % 6 else block("chiseled_quartz_block"))
            if z % 6 == 0:
                f.put(x, G + 2, z, lantern())
            f.reserved[x, z] = True
            f.wall_cols[x, z] = True
    shell(f, STATUE_BOX, G - 2, G + 15, doors=[(360, G + 1, z1 + 1, 366, G + 7, z1 + 1)], windows=(G + 8, G + 12, 6),
          mat=lambda x, y, z, base: block("polished_andesite") if y - base <= 1 else block("chiseled_stone_bricks")
          if (y - base) in (7, 14) else block("stone_bricks"))
    roof(f, STATUE_BOX, G + 16, mat="smooth_stone")
    light_row(f, x0 + 6, z0 + 6, x1 - 6, z1 - 6, G + 15, step=14)
    # 石像の台（目覚める前の誓約の石像の立つ所。台は空けておく）
    for (x, z) in STATUE_SPOTS:
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if f.play[x + dx, z + dz]:
                    f.put(x + dx, G, z + dz, block("chiseled_stone_bricks"))
    # 北の奥：欠片「我らは」の祠
    f.shrines["we"] = (317, G + 1, z0 + 6)
    f.guardians.append({"id": "temple_captain", "enemy": "amemaru:temple_knight", "variant": "amemaru:temple_captain",
                        "pos": [317.5, G + 1, z0 + 24.5], "respawn_seconds": 300, "activation": 30, "pillar": -1})
    i = chest(f, x0 + 6, G + 1, z0 + 6, "east", "temple_captain")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "statue_tablet", 330, z1 - 6, "石像の間の碑", sign_rot=0)
    for z in range(z0 + 10, z1 - 6, 16):
        banner(f, x0, G + 9, z, "east")
        banner(f, x1, G + 9, z, "west")
    f.story_zones.append({"id": "statues", "box": [x0, G, z0, x1, G + 15, z1]})


def undercroft(f):
    """光喰いの地下堂：床が8段低い、暗い堂。灯は少ない。北の奥に欠片「つながる。」の祠"""
    x0, z0, x1, z1 = UNDER_BOX
    # 坂の両わきの壁と屋根（坂は屋根の下）
    for z in range(473, 541):
        for x in (497, 505):
            for y in range(UNDER_G - 2, G + 8):
                f.put(x, y, z, block("stone_bricks") if y % 5 else block("polished_andesite"))
            f.reserved[x, z] = True
            f.wall_cols[x, z] = True
        for x in range(497, 506):
            f.put(x, G + 8, z, block("smooth_stone"))
    for z in range(476, 540, 9):
        f.put(501, G + 7, z, block("soul_lantern", hanging=True, waterlogged=False))
    shell(f, UNDER_BOX, UNDER_G - 2, UNDER_G + 9, doors=[(498, UNDER_G + 1, z1 + 1, 504, UNDER_G + 8, z1 + 1)],
          mat=lambda x, y, z, base: block("polished_andesite") if (y - base) <= 1 else block("stone_bricks")
          if (x + y + z) % 5 else block("cracked_stone_bricks"), base=UNDER_G)
    roof(f, UNDER_BOX, UNDER_G + 10, mat="smooth_stone")
    # 太い柱（低い天井を支える）と、消えかけの灯
    for x in range(x0 + 10, x1 - 6, 16):
        for z in range(z0 + 12, z1 - 6, 16):
            pillar(f, x, z, UNDER_G + 9, base=UNDER_G, cap=False)
    for x in range(x0 + 18, x1 - 6, 32):
        for z in range(z0 + 20, z1 - 6, 32):
            f.put(x, UNDER_G + 9, z, block("soul_lantern", hanging=True, waterlogged=False))
    f.shrines["connect"] = (547, UNDER_G + 1, z0 + 6)
    f.guardians.append({"id": "great_eater", "enemy": "amemaru:light_eater", "variant": "amemaru:great_eater",
                        "pos": [547.5, UNDER_G + 3, z0 + 26.5], "respawn_seconds": 300, "activation": 32, "pillar": -1})
    i = chest(f, x1 - 6, UNDER_G + 1, z0 + 6, "west", "great_eater")
    f.chest_loot[i] = CHEST_LOOT
    tablet(f, "under_tablet", 520, z1 - 6, "地下堂の札", sign_rot=0, y=UNDER_G)
    f.story_zones.append({"id": "undercroft", "box": [x0, UNDER_G, z0, x1, UNDER_G + 10, z1]})


# 欠片の祠のある所（碑の空いた所に触れたとき・HUD で知らせる）
SHRINE_WHERE = {"we": "誓約の石像の間の奥", "connect": "光喰いの地下堂の奥", "hurt": "静寂の聖堂の祭壇の奥",
                "knowing": "封じられた書庫"}


def shrines(f):
    """欠片の祠（4つ）"""
    for k, (name, text, _y) in enumerate(SLOTS):
        x, y, z = f.shrines[name]
        f.put(x, y, z, block("amemaru:oath_shrine", lit=True), thing(k, name))
        f.reserved[x, z] = True
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if (dx or dz) and f.play[x + dx, z + dz]:
                    f.put(x + dx, y - 1, z + dz, block("smooth_sandstone") if (dx + dz) % 2 else block("chiseled_quartz_block"))
        f.slots[k]["shrine"] = [x, y, z]
        f.slots[k]["where"] = SHRINE_WHERE[name]


def north(f):
    """至聖所の扉と、奥の回廊（柱の並ぶ、屋根のない道）"""
    door = {"box": [428, G + 1, HALL[1] - 1, 436, G + 8, HALL[1] - 1], "block": "amemaru:sanctum_door"}
    for x in range(428, 437):
        for y in range(G + 1, G + 9):
            f.put(x, y, HALL[1] - 1, block("amemaru:sanctum_door"))
    f.door = door
    x0, z0, x1, z1 = NCOR
    for z in range(z0 + 4, z1 - 2, 8):
        pillar(f, x0 - 1, z, G + 9)
        pillar(f, x1 + 1, z, G + 9)
    for z in range(z0, z1 + 1):
        for x in (x0 - 1, x1 + 1):
            if not f.reserved[x, z]:
                f.put(x, G + 1, z, block("diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False))
                f.reserved[x, z] = True
                f.wall_cols[x, z] = True
    campfire(f, "ncor_rest", 438, 420)
    tablet(f, "ncor_tablet", 426, 470, "奥の回廊の碑", sign_rot=0)
    f.story_zones.append({"id": "ncor", "box": [x0, G, z0, x1, G + 16, z1]})


def plaza(f):
    """至聖所の前庭：中継の灯・休み処・選ぶ宝箱・注意書き。北に至聖所の大門（いつも開いている）"""
    cx, cz, r = PLAZA_C
    waypoint(f, "plaza", "前庭の灯", 418, G + 1, 250, 180)
    f.reserved[418, 250] = True
    campfire(f, "plaza_rest", 448, 250)
    i = chest(f, 454, G + 1, 236, "west")
    f.chest_loot[i] = "amemaru:chests/floor18_choice_medicine"
    f.chest_choice[i] = "plaza"
    i = chest(f, 454, G + 1, 232, "west")
    f.chest_loot[i] = "amemaru:chests/floor18_choice_tools"
    f.chest_choice[i] = "plaza"
    tablet(f, "boss_tablet", 410, 236, "問いの間の注意書き")
    # 至聖所の大門（白い大きな門。扉はない）
    for x in range(406, 459):
        for y in range(G + 1, G + 16):
            door = 426 <= x <= 438 and y <= G + 12
            if door:
                continue
            top = G + 15 - abs(x - 432) // 6
            if y > top:
                continue
            f.put(x, y, GATE_Z, block("quartz_pillar", axis="y") if x in (424, 440) else
                  block("smooth_sandstone") if y in (G + 13, G + 14) else block("quartz_bricks"))
        f.reserved[x, GATE_Z] = True
    for (bx, bz) in ((cx - 14, cz + 8), (cx + 14, cz + 8)):
        brazier(f, bx, bz)
    f.story_zones.append({"id": "plaza", "box": [cx - r, G, cz - r, cx + r, G + 24, cz + r]})


def passage(f):
    """大門から問いの間への道と、問いの間の封印"""
    x0, z0, x1, z1 = PASS
    for x in range(x0 + 1, x1):
        for y in range(G + 1, G + 10):
            f.put(x, y, SEAL_Z, block("amemaru:floor_seal", sealed=False), Compound({"id": String("amemaru:floor_seal"),
                                                                                   "floor": Int(FLOOR)}))
            f.seal_cells.append((x, y, SEAL_Z))
        f.reserved[x, SEAL_Z] = True
    sign(f, x0 + 2, G + 1, SEAL_Z + 3, 14, ["問いの間", "", "誓いの文と", "名のある魔物"])
    f.reserved[x0 + 2, SEAL_Z + 3] = True


def arena(f):
    """問いの間：屋根のない円い間。まわりに柱の輪。床に ∅ の印と、天秤の皿（東西）・答えの円（南北）の金と銀の象嵌"""
    cx, cz = ARENA
    for k in range(24):
        a = 2.0 * math.pi * k / 24
        x, z = int(round(cx + math.cos(a) * (ARENA_R - 2))), int(round(cz + math.sin(a) * (ARENA_R - 2)))
        if abs(x - cx) <= 7 and z > cz:
            continue        # 南の入口
        if f.play[x, z]:
            pillar(f, x, z, G + 14)
    for x in range(cx - 10, cx + 11):
        for z in range(cz - 10, cz + 11):
            d = math.hypot(x - cx, z - cz)
            if 7.4 <= d <= 8.6:
                f.put(x, G, z, block("smooth_sandstone"))
    # ∅ の斜線（北東から南西へ）
    for t in range(-7, 8):
        f.put(cx + t, G, cz - t, block("smooth_sandstone"))
    pans = []
    for (dx, mat) in ((-PAN_DX, "smooth_sandstone"), (PAN_DX, "polished_diorite")):
        px = cx + dx
        for x in range(px - 6, px + 7):
            for z in range(cz - 6, cz + 7):
                d = math.hypot(x - px, z - cz)
                if 5.4 <= d <= 6.4:
                    f.put(x, G, z, block(mat))
                elif d < 1.2:
                    f.put(x, G, z, block("chiseled_quartz_block"))
        pans.append([px, G + 1, cz])
    answers = []
    for (dz, mat) in ((-ANSWER_DZ, "smooth_sandstone"), (ANSWER_DZ, "polished_diorite")):
        az = cz + dz
        for x in range(cx - 6, cx + 7):
            for z in range(az - 6, az + 7):
                d = math.hypot(x - cx, z - az)
                if 4.6 <= d <= 5.4:
                    f.put(x, G, z, block(mat))
        answers.append([cx, G + 1, az])
    exc, ezc = cx - 30, cz - 34
    for (qx, qz) in ((exc, ezc), (exc + NEXT_DX, ezc)):
        for x in range(qx - 2, qx + 3):
            for z in range(qz - 2, qz + 3):
                if math.hypot(x - qx, z - qz) <= 2.4:
                    f.put(x, G, z, block("smooth_quartz") if (qx, qz) == (exc, ezc) else block("gold_block"))
                    f.reserved[x, z] = True
    f.exit_circle = (exc, ezc)
    f.boss_marks = {"center": [[cx, G + 1, cz]], "pans": pans, "answers": answers}
    f.story_zones.append({"id": "arena", "box": [cx - ARENA_R, G, cz - ARENA_R + 6, cx + ARENA_R, G + 30, cz + ARENA_R - 4]})


def rails(f):
    """神殿のふち（屋根のない所だけ。白い欄干に、ときどき灯）。壁のある所には付けない"""
    land = f.play.copy()
    void = ~f.play
    xs, zs = np.nonzero(land & ~f.reserved)
    for x, z in zip(xs.tolist(), zs.tolist()):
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
        # 逆さの回廊の床の切れ目には、欄干を付けない（壁があり、切れ目を渡るのが仕掛け）
        if f.style[x, z] == S_GRAVITY:
            continue
        cur = f.name_at(x, y, z)
        if cur is not None:
            continue
        if (x + z) % 11 == 0:
            f.put(x, y, z, block("quartz_bricks"))
            f.put(x, y + 1, z, lantern())
        else:
            f.put(x, y, z, block("diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False))


def clouds(f, x0, z0, x1, z1, y, amount=0.003, salt=0):
    """浮かぶ小さな雲（見た目）"""
    rnd = np.random.default_rng(1800 + salt)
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
                        if not f.play[cx + dx, cz + dz] and not f.wall_cols[cx + dx, cz + dz] and f.get(cx + dx, cy + dy, cz + dz) is None:
                            f.put(cx + dx, cy + dy, cz + dz, block("white_wool") if (dx + dz) % 3 else block("white_concrete_powder"))


# ================================================================ 敵の湧く所

SPAWNS = [
    # 白い大階段・列柱の参道
    ("landing_knight", "temple_knight", 432, G + 1, 792, 4, 1, 120, (1, 1), 24),
    ("col_knight_s", "temple_knight", 432, G + 1, 748, 8, 2, 100, (1, 2), 28),
    ("col_knight_n", "temple_knight", 432, G + 1, 690, 8, 2, 100, (1, 2), 28),
    ("col_eater", "light_eater", 424, G + 4, 720, 8, 1, 110, (1, 1), 26),
    # 創設者の広間
    ("hall_knight_w", "temple_knight", 384, G + 1, 600, 10, 2, 100, (1, 2), 28),
    ("hall_knight_e", "temple_knight", 480, G + 1, 600, 10, 2, 100, (1, 2), 28),
    ("hall_priest", "silent_priest", 432, G + 1, 640, 8, 1, 120, (1, 1), 26),
    # 天秤の前室・封じられた書庫（回廊の中には、敵はいない）
    ("ante_priest", "silent_priest", 324, G + 1, 604, 5, 1, 120, (1, 1), 24),
    ("archive_eater", "light_eater", 190, G + 4, 492, 10, 2, 100, (1, 2), 28),
    # 静寂の聖堂（音のない所。司祭が多い）
    ("chapel_priest_w", "silent_priest", 560, G + 1, 600, 10, 2, 90, (1, 2), 30),
    ("chapel_knight", "temple_knight", 600, G + 1, 590, 10, 2, 100, (1, 2), 28),
    ("chapel_priest_m", "silent_priest", 640, G + 1, 608, 10, 2, 90, (1, 2), 30),
    ("chapel_priest_e", "silent_priest", 690, G + 1, 600, 10, 2, 90, (2, 2), 30),
    # 誓約の石像の間（石像は台の上。近づくと目覚める）
    ("statue_knight", "temple_knight", 317, G + 1, 446, 8, 2, 110, (1, 1), 26),
    # 光喰いの地下堂（暗い。光喰いが多い）
    ("under_eater_s", "light_eater", 547, UNDER_G + 4, 452, 12, 3, 80, (1, 2), 30),
    ("under_eater_m", "light_eater", 520, UNDER_G + 4, 420, 12, 3, 80, (1, 2), 30),
    ("under_eater_n", "light_eater", 576, UNDER_G + 4, 408, 12, 2, 90, (1, 2), 28),
    # 奥の回廊・前庭
    ("ncor_knight_s", "temple_knight", 432, G + 1, 484, 6, 2, 100, (1, 2), 28),
    ("ncor_priest", "silent_priest", 432, G + 1, 380, 6, 1, 110, (1, 1), 26),
    ("ncor_knight_n", "temple_knight", 432, G + 1, 300, 6, 2, 100, (1, 2), 28),
    ("plaza_knight", "temple_knight", 432, G + 1, 222, 6, 2, 120, (1, 2), 26),
]
SPAWNS += [("statue_%d" % (k + 1), "oath_statue", x, G + 1, z, 1, 1, 180, (1, 1), 12) for k, (x, z) in enumerate(STATUE_SPOTS)]

DAILY = {
    "col_knight_s": [{}, {"center": (424, 756)}, {"center": (440, 740), "group": [2, 2]}],
    "hall_knight_w": [{}, {"center": (380, 572)}, {"center": (390, 630), "group": [2, 2]}],
    "chapel_priest_m": [{}, {"center": (620, 592)}, {"center": (660, 612), "group": [2, 2]}],
    "under_eater_m": [{}, {"center": (530, 440)}, {"center": (560, 430), "group": [2, 2]}],
    "ncor_knight_s": [{}, {"center": (432, 500)}, {"center": (432, 460), "group": [2, 2]}],
}


def spawn_zones(f):
    out = []
    for (id_, enemy, x, y, z, radius, max_, respawn, group, activation) in SPAWNS:
        if not f.play[x, z]:
            raise SystemExit("湧く所が神殿の上でない：%s %s" % (id_, (x, z)))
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
                        raise SystemExit("日替わりの湧く所が神殿の上でない：%s %s" % (id_, (dx, dz)))
                    e["center"] = [dx, y, dz]
                for k in ("group", "max", "radius", "respawn_seconds"):
                    if k in d:
                        e[k] = d[k]
                days.append(e)
            zone["daily"] = days
        out.append(zone)
    return out


# ================================================================ 道中（休み処・石板）

GUIDE_TEXT = ("神殿の入口の碑。「ここより先は、神域の神殿。この塔を築いた人たちの、誓いの場所」"
              "\n古い碑文の下に、新しい走り書き。「広間のまん中の碑に、言葉が欠けている。欠片は、神殿の四方に散っている」"
              "\n「欠片は、ひとりひとつずつしか持てないらしい。……ひとりで来たなら、何度か往復することになる」")
COL_TEXT = ("参道の碑。「白の騎士たちは、今も参道を守っている。主のいない神殿を」"
            "\n「騎士が盾を構えたら、正面から打つな。横か、後ろへ回れ」")
HALL_TEXT = ("広間の銘。「誓いの碑には、四つの言葉がはまっていた。言葉は、四方の祠に分けて納めた」"
             "\n「西の書庫・東の聖堂・北西の石像の間・北東の地下堂。欠片をひとつずつ持ち帰り、碑にはめよ」"
             "\n「欠片は、ひとりにひとつ。誓いは、ひとりでは立てられないのだから」")
FOUNDERS_TEXT = ("創設者の像の銘。「灯を掲げる人・鍵を持つ人・糸を紡ぐ人・盾を置く人・書を開く人・手を差しのべる人・名を刻む人」"
                 "\n「七人は、この塔を、つながる者のために建てた。……名は、どの像にも刻まれていない」")
ANTE_TEXT = ("天秤の前室の札。「この先は、逆さの回廊。天秤の紋の上でしゃがめば、重さの向きが変わる」"
             "\n「床の紋でしゃがめば、天井へ落ちる。天井を歩き、天井の紋でしゃがめば、床へ戻る」"
             "\n「床の切れ目は天井を、天井の切れ目は床を歩いて渡れ。落ちても、ここへ戻される」")
JUNC_TEXT = ("曲がり角の札。「北の回廊には、天井にも切れ目がある。天井を歩いたまま切れ目に入ると、空へ落ちる」"
             "\n「北のはしの扉は、天秤の扉。床の皿と天井の皿に、同時にだれかが乗れば開く。ひとりなら、皿はしばらく沈んだまま」")
ARCHIVE_TEXT = ("書庫の注意書き。「この書庫は封じられている。管理者の計画を、だれにも見せないために」"
                "\n「……それでも、読む者が来たなら。読んだことを、だれかに伝えてほしい」")
CHAPEL_TEXT = ("聖堂の札。かすれた字で。「この堂では、音が消える。足音も、鐘も、歌も」"
               "\n「沈黙の司祭が祈ると、印も見えなくなる。司祭から先に倒せ。……声が届かなくても、仲間は見える」")
HIDDEN_TEXT = ("祈りの小部屋の書きつけ。「だれも来ない部屋で、ひとりで祈っていた」"
               "\n「声に出さなくても、祈りは届くと思っていた。……届いていたのだろうか」")
STATUE_TEXT = ("石像の間の碑。「誓約の石像は、誓いを守る者を見ている。ひとりで歩く者には、刃を返さない」"
               "\n「仲間のそばで打て。ひとりの刃は、誓約の石を割れない」"
               "\n「置いていかれた者がいたら、迎えに行け。……石像も、それを待っている」")
UNDER_TEXT = ("地下堂の札。「光喰いに、ご注意を。光喰いは、灯も、加護も、目の光も食べる」"
              "\n「食べられた加護は、かけ直せばいい。……暗くなったら、仲間の灯のそばへ」")
NCOR_TEXT = ("奥の回廊の碑。「この先は、至聖所。管理者が、ただひとり、問いを置いた所」"
             "\n「問いには、正しい答えはない。……答えたことは、覚えておかれる」")
BOSS_TEXT = ("問いの間の注意書き。問いの間に、問いかけの像がいる。像は、ときどき天秤を掲げ、みんなの重さを量る。"
             "\n天秤を掲げたら、東と西の皿に、同じ数ずつ乗れ。傾くと、重い方の皿と、皿の外の人が裁かれる。構えは、強く打つか、よろめかせれば止まる。"
             "\n段階が変わるとき、像は問いを出す。南北の円のうち、自分の答えの円に立て。多い方の答えで、次の攻め方が変わる。"
             "\n……答えないのも、答えだという")


def route_json(f):
    lx, ly, lz = f.route["landing_rest"]
    hx, hy, hz = f.route["hall_rest"]
    nx, ny, nz = f.route["ncor_rest"]
    px, py, pz = f.route["plaza_rest"]
    tabs = [("guide_tablet", "神殿の入口の碑", GUIDE_TEXT), ("col_tablet", "参道の碑", COL_TEXT), ("hall_tablet", "広間の銘", HALL_TEXT),
            ("founders_tablet", "創設者の像の銘", FOUNDERS_TEXT), ("ante_tablet", "天秤の前室の札", ANTE_TEXT),
            ("junc_tablet", "曲がり角の札", JUNC_TEXT), ("archive_tablet", "書庫の注意書き", ARCHIVE_TEXT),
            ("chapel_tablet", "聖堂の札", CHAPEL_TEXT), ("hidden_tablet", "祈りの小部屋の書きつけ", HIDDEN_TEXT),
            ("statue_tablet", "石像の間の碑", STATUE_TEXT), ("under_tablet", "地下堂の札", UNDER_TEXT),
            ("ncor_tablet", "奥の回廊の碑", NCOR_TEXT), ("boss_tablet", "問いの間の注意書き", BOSS_TEXT)]
    return {
        "rest_spots": [{"id": "landing", "name": "降り口のたき火", "pos": [lx, ly, lz], "radius": 6.0},
                       {"id": "hall", "name": "広間のたき火", "pos": [hx, hy, hz], "radius": 6.0},
                       {"id": "ncor", "name": "奥の回廊のたき火", "pos": [nx, ny, nz], "radius": 6.0},
                       {"id": "plaza", "name": "前庭のたき火", "pos": [px, py, pz], "radius": 6.0}],
        "tablets": [{"pos": list(f.route[key]), "title": title, "text": text} for key, title, text in tabs],
        "chases": [{
            "id": "gilded_eater", "name": "金箔をかかえた光喰い", "enemy": "amemaru:light_eater",
            "variant": "amemaru:gilded_eater",
            "spots": [[420, G + 1, 740], [444, G + 1, 712], [426, G + 1, 684]],
            "den": list(f.route["col_den"]), "activation": 40, "notice": 12, "respawn_seconds": 240, "exp": 360,
            "items": [{"item": "amemaru:temple_gold_leaf", "count": 3}, {"item": "amemaru:eater_membrane", "count": 1}],
            "escaped": "%sは、参道の柱の陰のくぼみへ、すうっと逃げこんでいった……",
            "caught": "%sがほどけた！ かかえていた金箔が、きらきらと降ってきた",
        }],
        "defenses": [{
            "id": "monument_guard", "name": "誓いの碑の守り", "altar": [MON[0], G + 1, MON[1] + 2], "radius": 30, "reach": 8,
            "seconds": 60, "hp": 100, "wear": 2.5, "cooldown_seconds": 30,
            "waves": [{"at": 0, "enemy": "amemaru:temple_knight", "count": 2},
                      {"at": 10, "enemy": "amemaru:light_eater", "count": 2},
                      {"at": 20, "enemy": "amemaru:silent_priest", "count": 1},
                      {"at": 30, "enemy": "amemaru:temple_knight", "count": 3},
                      {"at": 40, "enemy": "amemaru:light_eater", "count": 2}],
            "spawns": [[412, G + 1, 580], [452, G + 1, 580], [412, G + 1, 624], [452, G + 1, 624]],
            "exp": 440,
            "items": [{"item": "amemaru:temple_gold_leaf", "count": 2}, {"item": "amemaru:oath_steel_shard", "count": 2}],
            "start": "誓いの碑を守れ！ %s秒、騎士たちに碑を汚させるな",
            "done": "%sを守りきった！ 碑の金の縁が、また静かに光りはじめた",
            "failed": "%sの金の縁が、くもってしまった……",
        }],
        "scatter": {"guardian": "great_eater", "enemy": "amemaru:light_eater", "seconds": 600,
                    "message": "大いなる光喰いが落ちると、地下堂の光喰いたちは、灯を探すように広間の方へ散っていった……"},
    }


# ================================================================ 階の定義

def sanctum_json(f):
    return {
        "phrases": f.slots,
        "monument": [MON[0], G + 1, SLOT_Z],
        "door": f.door,
        "oath_room": f.oath_room,
        "gravity": {
            "lift": 6,
            "wing": f.wing,
            "zones": f.gravity_zones,
            "floor_glyphs": f.floor_glyphs,
            "ceiling_glyphs": f.ceil_glyphs,
        },
        "balances": f.balances,
        "silence": f.silence,
        "founders": f.founders,
        "noa": f.noa,
        "cloud_y": CLOUD_Y,
    }


def floor_json(f):
    cx, cz = ARENA
    xs = [c[0] for c in f.seal_cells]
    ys = [c[1] for c in f.seal_cells]
    zs = [c[2] for c in f.seal_cells]
    ex, ez = ENTRY
    exc, ezc = f.exit_circle
    return {
        "_comment": "塔の18階「神域の神殿」（tools/mapgen/build_floor18.py が書き出す。手で直すときは、スクリプトを直して作り直す）",
        "floor": FLOOR,
        "chapter": 4,
        "name": "神域の神殿",
        "chapter_title": "第4章　忘却された神域",
        "recommended_level": [72, 79],
        "origin": list(ORIGIN),
        "size": [SIZE, HEIGHT, SIZE],
        "structure": "amemaru:map/floor18/",
        "piece_size": PIECE,
        "entrance": {"pos": [ex + 0.5, G + 1, ez - 7.5], "yaw": 180},
        "return_circle": {"center": [ex + 0.5, G + 1, ez + 0.5], "radius": 2.6},
        "boss_room": {
            "boss": "amemaru:inquirer",
            "name": "問いの間",
            "spawn": {"pos": [cx + 0.5, G + 1, cz - 10.5], "yaw": 0},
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
        "pillars_done": "誓いの文が、碑の上で光った。問いの間の封印が、ほどけていく……",
        "spawns": spawn_zones(f),
        "guardians": sorted(f.guardians, key=lambda g: g["id"]),
        "chests": [dict({"pos": list(p), "loot": f.chest_loot.get(i, CHEST_LOOT)}, **({"guardian": g} if g else {}),
                        **({"choice": f.chest_choice[i]} if i in f.chest_choice else {}))
                   for i, (p, g) in enumerate(f.chests)],
        # 雲の上の、白と金の神殿（あたたかい白。遠くは金色の光にかすむ）
        "environment": {"fog": [72, 280], "fog_color": "#F7F1E2", "sky": "sanctum", "weather": "motes"},
        "abyss_y": ABYSS,
        "waypoints": f.waypoints,
        "travel_stone": list(f.travel_stone),
        "seal_requires": "oath+guardians",
        "sanctum": sanctum_json(f),
        "relics": f.relics,
        "boss_marks": f.boss_marks,
        "story_zones": f.story_zones,
        "route": route_json(f),
    }


def build():
    f = Floor()
    f.wall_cols = np.zeros((SIZE, SIZE), dtype=bool)
    f.slots = []
    f.shrines = {}
    f.founders = []
    f.balances = []
    f.gravity_zones = []
    f.floor_glyphs = []
    f.ceil_glyphs = []
    f.silence = []
    f.door = None
    f.wing = None
    f.oath_room = None
    f.noa = None
    layout(f)
    ramp(f)
    gaps(f)
    carve(f)
    landing(f)
    colonnade(f)
    hall(f)
    gravity_wing(f)
    archive(f)
    chapel(f)
    statue_hall(f)
    undercroft(f)
    shrines(f)
    north(f)
    plaza(f)
    passage(f)
    arena(f)
    island_undersides(f)
    rails(f)
    clouds(f, 120, 120, 760, 820, G - 6, amount=0.0012, salt=1)
    finalize(f)
    from mapgen import fixes  # noqa: PLC0415
    fixes.apply(f, FLOOR)
    return f


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if "--render" in sys.argv:
        args = [a for a in args if a != sys.argv[sys.argv.index("--render") + 1]] or args[:1]
    out = args[0] if args else None
    struct_dir = os.path.join(out, "floor18") if out else os.path.join(RES, "structures", "map", "floor18")
    json_path = os.path.join(out, "floor18.json") if out else os.path.join(RES, "amemaru", "floors", "floor18.json")
    f = build()
    count = save_pieces(f, struct_dir)
    data = floor_json(f)
    os.makedirs(os.path.dirname(json_path), exist_ok=True)
    with open(json_path, "w", encoding="utf-8") as fp:
        json.dump(data, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    print("区画:", count, "ブロック:", int(np.count_nonzero(f.v)), "宝箱:", len(f.chests), "中継の灯:", len(f.waypoints),
          "封印:", len(f.seal_cells), "守り手:", [g["id"] for g in f.guardians], "欠片:", [s["id"] for s in f.slots],
          "紋:", len(f.floor_glyphs), "+", len(f.ceil_glyphs))
    if "--render" in sys.argv:
        render_dir = sys.argv[sys.argv.index("--render") + 1]
        os.makedirs(render_dir, exist_ok=True)
        render_top(f, data, os.path.join(render_dir, "floor18_map.png"))


def render_top(f, data, path, scale=1):
    from PIL import Image, ImageDraw  # noqa: PLC0415
    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.uint8)
    rgb[:] = (190, 206, 226)
    colors = {S_MARBLE: (236, 232, 222), S_STEPS: (200, 200, 196), S_HALL: (248, 240, 214), S_CHAPEL: (176, 176, 180),
              S_UNDER: (110, 110, 118), S_ARCHIVE: (130, 96, 70), S_STATUE: (150, 150, 146), S_GRAVITY: (170, 210, 240),
              S_ARENA: (240, 226, 180)}
    for s, col in colors.items():
        rgb[(f.style == s) & f.play] = col
    rgb[f.wall_cols & ~f.play] = (90, 80, 60)
    img = Image.fromarray(rgb.transpose(1, 0, 2), "RGB").resize((SIZE * scale, SIZE * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    cols = {"temple_knight": (230, 200, 60), "oath_statue": (120, 120, 120), "silent_priest": (160, 160, 255), "light_eater": (60, 20, 80)}
    for zn in data["spawns"]:
        x, _, z = zn["center"]
        r = max(2, zn["radius"])
        col = cols.get(zn["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((x - r) * scale, (z - r) * scale, (x + r) * scale, (z + r) * scale), outline=col, width=1)
    s = data["sanctum"]
    for ph in s["phrases"]:
        x, _, z = ph["shrine"]
        dr.rectangle(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 180, 0), width=3)
    b = s["door"]["box"]
    dr.rectangle((b[0] * scale, (b[2] - 1) * scale, b[3] * scale, (b[5] + 1) * scale), outline=(255, 90, 160), width=3)
    for g in s["gravity"]["floor_glyphs"]:
        dr.rectangle(((g[0] - 1) * scale, (g[2] - 1) * scale, (g[0] + 1) * scale, (g[2] + 1) * scale), fill=(40, 120, 255))
    for g in s["gravity"]["ceiling_glyphs"]:
        dr.rectangle(((g[0] - 1) * scale, (g[2] - 1) * scale, (g[0] + 1) * scale, (g[2] + 1) * scale), fill=(255, 60, 60))
    for v in s["silence"]:
        bx = v["box"]
        dr.rectangle((bx[0] * scale, bx[2] * scale, bx[3] * scale, bx[5] * scale), outline=(80, 80, 80), width=2)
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
        dr.ellipse(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(60, 60, 60), width=2)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 3) * scale, (e[2] - 3) * scale, (e[0] + 3) * scale, (e[2] + 3) * scale), outline=(0, 200, 200), width=3)
    img.save(path)
    return path


if __name__ == "__main__":
    main()
