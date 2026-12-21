"""週ごとの全員納品のごほうびの形（12月21日【補完】）。Phase 0-A 15章「週替わりのイベント」のサーバー目標：

  - 1週目「古代石 5,000個 → 塔前広場に記念碑」：記念碑は塔の入口の設計（build_tower.py の tower_plaza_monument.nbt）にある
  - 2週目「霜銀と灼鋼 各2,500個 → 工房街に大炉」：workshop_great_forge.nbt（この中で作る）
  - 3週目「光の糸 1,500本 → 前夜祭の大きな飾り」：plaza_festival_garland.nbt（この中で作る）

どちらも、達したときにだけ街に重ねる「育ったあとの形」（都市のルール⑩）。置いた所の元のブロックは消さない（書いたマスだけを置く）。

大炉【補完】：東の大通り（工房街。武器工房・防具工房・装飾工房が並ぶ通り）の突き当たり、閉じた東門の前の石畳（x 103〜109・z −3〜3）。
  門は閉じているので、通りの行き止まりで人の流れをふさがない。炉の東（x 109〜111）は城壁沿いの道として3マスあけ、炉の南北の
  通りの端（z ±3〜±4）も歩ける。5×5の煉瓦の炉（正面は西の通りの方。焚き口の中に火と赤熱の石）、
  段になった肩、まん中の煙突（先の焚き火から煙が上がる）。前に金床と砥石、看板「大炉」。街の襲撃の灯（x 110・z −4）と、
  その手前の湧き場所（x 108・z −4）は空けておく。
前夜祭の大きな飾り【補完】：中央広場の4つの大通りの入口に、光の糸の飾り門（石英の柱2本・柱の上のランタン・柱の間の高い所に渡した
  鎖〈y 7。足もとから6ブロック上〉・鎖から吊るすランタンと光の棒・広場の方を向いた旗）。道のまん中はあけ、襲撃の道（広場の
  東西南北の点）もふさがない。

座標：世界の座標（大結晶が x 0・z 0。x が東、z が南）。高さ y は道のブロックが 0（足もとが 1）。
構造物：
  - workshop_great_forge.nbt（7×15×7）：(0, 0, 0) は世界の (x 103, y 1, z −3)
  - plaza_festival_garland.nbt（45×9×45）：(0, 0, 0) は世界の (x −22, y 1, z −22)

使い方: python3 tools/mapgen/build_town_events.py [出力のフォルダ]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from mapgen.world import World, banner_nbt, block, lantern, sign_nbt, slab, stairs  # noqa: E402

FX0, FY0, FZ0 = 103, 1, -3      # 大炉の構造物
FW, FH, FD = 7, 15, 7
GX0, GY0, GZ0 = -22, 1, -22     # 飾りの構造物
GW, GH, GD = 45, 9, 45


# ---------------------------------------------------------------- 大炉
def great_forge():
    w = World(FW, FH, FD)

    def put(x, z, y, st, nbt=None):
        w.put(x - FX0, y - FY0, z - FZ0, st, nbt)

    brick = block("bricks")
    base = block("stone_bricks")
    dark = block("polished_deepslate")
    # 台（5×5）。まわりの縁は滑らかな石のハーフ
    for x in range(104, 109):
        for z in range(-2, 3):
            put(x, z, 1, base)
    # 炉の胴（y 2〜4。角は磨いた深層岩、壁は煉瓦。中は火床）
    for y in (2, 3, 4):
        for x in range(104, 109):
            for z in range(-2, 3):
                edge_x = x in (104, 108)
                edge_z = z in (-2, 2)
                if not (edge_x or edge_z):
                    continue
                put(x, z, y, dark if (edge_x and edge_z) else brick)
    # 中：赤熱の石の火床と、焚き火（火と煙）
    for x in range(105, 108):
        for z in range(-1, 2):
            put(x, z, 1, block("magma_block"))
    put(106, 0, 2, block("campfire", lit=True, facing="west", signal_fire=False, waterlogged=False))
    # 焚き口（正面＝西。まん中の縦2マスをあけ、上に鉄格子）
    put(104, 0, 2, ("air", ()))
    put(104, 0, 3, block("iron_bars", east=False, north=False, south=False, west=False, waterlogged=False))
    # 肩（y 5：5×5 の煉瓦の段、y 6：3×3）
    for x in range(104, 109):
        for z in range(-2, 3):
            if x in (104, 108) or z in (-2, 2):
                put(x, z, 5, slab("brick", "bottom"))
            else:
                put(x, z, 5, brick)
    for x in range(105, 108):
        for z in range(-1, 2):
            put(x, z, 6, brick if (x, z) == (106, 0) else slab("brick", "bottom"))
    # 煙突（y 7〜12）と、先の焚き火（煙。手は届かない）
    for y in range(7, 13):
        put(106, 0, y, brick if y < 12 else block("chiseled_stone_bricks"))
    put(106, 0, 13, block("campfire", lit=True, facing="west", signal_fire=True, waterlogged=False))
    # 前の道具：金床・砥石・樽（鍵なしの飾り。中は空）
    put(103, -2, 1, block("anvil", facing="north"))
    put(103, 2, 1, block("grindstone", face="floor", facing="north"))
    put(103, 3, 1, block("barrel", facing="up", open=False))
    # 看板（炉の正面の壁の左右。西を向く）
    put(103, -1, 3, block("spruce_wall_sign", facing="west", waterlogged=False),
        sign_nbt(["大炉", "職人と記憶の週", "霜銀と灼鋼", "各2,500"]))
    put(103, 1, 3, block("spruce_wall_sign", facing="west", waterlogged=False),
        sign_nbt(["集めてくれた", "みんなに", "感謝をこめて", "コネリアの職人より"]))
    # 炉の両肩の旗（工房街の色：赤と黒、白い縁）
    pat = [("bo", "white"), ("mc", "orange")]
    put(106, -3, 4, block("red_wall_banner", facing="north"), banner_nbt(pat))
    put(106, 3, 4, block("red_wall_banner", facing="south"), banner_nbt(pat))
    w.finalize()
    return w


# ---------------------------------------------------------------- 前夜祭の大きな飾り
def festival_garland():
    w = World(GW, GH, GD)

    def put(x, z, y, st, nbt=None):
        w.put(x - GX0, y - GY0, z - GZ0, st, nbt)

    pillar = block("quartz_pillar", axis="y")
    cap = block("chiseled_quartz_block")
    pat = [("mc", "yellow"), ("bo", "light_blue")]

    def pole(x, z, inward):
        for y in range(1, 7):
            put(x, z, y, pillar)
        put(x, z, 7, cap)
        put(x, z, 8, lantern(False))
        dx, dz = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}[inward]
        put(x + dx, z + dz, 5, block("white_wall_banner", facing=inward), banner_nbt(pat))

    def garland(cells, axis, lanterns, rods):
        for (x, z) in cells:
            put(x, z, 7, block("chain", axis=axis, waterlogged=False))
        for (x, z) in lanterns:
            put(x, z, 6, lantern(True))
        for (x, z) in rods:
            put(x, z, 6, block("end_rod", facing="down"))

    # 北の入口（大通りは x −4〜4。柱は x ±6・z −22）：広場の方は南
    pole(-6, -22, "south")
    pole(6, -22, "south")
    garland([(x, -22) for x in range(-5, 6)], "x", [(-4, -22), (0, -22), (4, -22)], [(-2, -22), (2, -22)])
    # 南の入口（建物の間は x −2〜2。柱は x ±4・z 22）：広場の方は北
    pole(-4, 22, "north")
    pole(4, 22, "north")
    garland([(x, 22) for x in range(-3, 4)], "x", [(0, 22)], [(-2, 22), (2, 22)])
    # 東の入口（大通りは z −4〜4。柱は z ±5・x 21）：広場の方は西
    pole(21, -5, "west")
    pole(21, 5, "west")
    garland([(21, z) for z in range(-4, 5)], "z", [(21, -4), (21, 0), (21, 4)], [(21, -2), (21, 2)])
    # 西の入口（柱は z ±5・x −21）：広場の方は東
    pole(-21, -5, "east")
    pole(-21, 5, "east")
    garland([(-21, z) for z in range(-4, 5)], "z", [(-21, -4), (-21, 0), (-21, 4)], [(-21, -2), (-21, 2)])
    w.finalize()
    return w


def save_all(out):
    res = []
    for name, world in (("workshop_great_forge", great_forge()), ("plaza_festival_garland", festival_garland())):
        path = os.path.join(out, name + ".nbt")
        n = world.save_structure(path, owned=lambda x, y, z: False)
        res.append((path, len(world.blocks), n))
    return res


if __name__ == "__main__":
    repo = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(repo, "src", "main", "resources", "data", "amemaru", "structures",
                                                              "map", "conelia")
    for path, blocks, palette in save_all(out):
        print(path, "blocks", blocks, "palette", palette)
