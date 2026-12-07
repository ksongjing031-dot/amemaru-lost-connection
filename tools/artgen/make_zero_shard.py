"""23章のユニーク「零の欠片「∅」」（お守り）の、体に表示するモデル・動き・持ち物の絵（12月7日。Phase 8 その19の3の4）。

Phase 0-A 23章（確定）：零の欠片「∅」（お守り）。中心が欠けた白い輪。見る角度で形が変わる。NULLの核の欠片。

  python3 tools/artgen/make_zero_shard.py <リポジトリ> [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only zero_shard

形の決め方【補完】（ユニークの決まり：専用のモデルと演出）：
  - 左の腰から下がる銀の細い紐の先に、白い輪（16の部品で、たてに立った輪。まん中は空）
  - 輪を斜めに横切る、白い一本の棒（「∅」の斜線。かすかに光る）
  - 輪は、たての軸のまわりを6秒で1回りする（正面からは丸く、横からは一本の線に見える：見る角度で形が変わる）
持ち物の絵：白い輪と、左下から右上へ抜ける斜線（∅）。輪の内がわは、うすい灰の影。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from make_gear_accessories import armored, gcube  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES  # noqa: E402
from make_floor_accessory_art import FloorAccessoryPainter, hip_cord, ICONS  # noqa: E402
from materials import hexc  # noqa: E402

NAME = "zero_shard"
CX, CY, CZ = -5.6, 7.4, -0.3     # 輪のまん中（ゲームの中の向き：体の右が +x、表が −z）。足の外
RING_R = 1.6


def build():
    g = GeoModel(NAME, 64, 64)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    g.bone("zero_ring", (-CX, CY, CZ), parent="armorBody")
    hip_cord(g, "frost_silver", "frost_silver", x=CX - 1.0)
    # 紐の先の小さな留め輪（輪の上をつかむ）
    gcube(g, "armorBody", "bail", (CX - 0.5, CY + RING_R + 0.2, CZ - 0.5), (1, 1, 1), "frost_silver", inflate=-0.25)
    # 白い輪：たてに立った輪（xy の面）。16の部品
    for i in range(16):
        a = 2 * math.pi * i / 16
        px = CX + RING_R * math.cos(a)
        py = CY + RING_R * math.sin(a)
        deg = math.degrees(a) + 90.0
        gcube(g, "zero_ring", "ring_%d" % i, (px - 0.5, py - 0.35, CZ - 0.35), (1, 1, 1), "crane_white", inflate=-0.3,
              rot=(0, 0, deg), pivot=(px, py, CZ))
    # 斜線（∅ の線）。左下から右上へ。かすかに光る
    gcube(g, "zero_ring", "slash", (CX - 2.2, CY - 0.25, CZ - 0.25), (4, 1, 1), "crane_white", inflate=-0.32,
          rot=(0, 0, -45), pivot=(CX, CY, CZ), glow=True)
    return g


def animations():
    spin = {"0.0": [0, 0, 0], "1.5": [0, 90, 0], "3.0": [0, 180, 0], "4.5": [0, 270, 0], "6.0": [0, 360, 0]}
    return {"animation.%s.idle" % NAME: {
        "loop": True, "animation_length": 6.0,
        "bones": {"zero_ring": {"rotation": spin}}}}


class ZeroShardPainter(FloorAccessoryPainter):
    pass


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で 32×32 にする）

ICONS[NAME] = ([
    "................",
    "...........s....",
    ".....WWWWW.s....",
    "...WWwwwwWWs....",
    "..Ww.....sWW....",
    "..Wd....s..W....",
    ".Ww....s...wW...",
    ".Wd...s....dW...",
    ".Wd..s.....dW...",
    ".Ww.s......wW...",
    "..Ws.....dW.....",
    "..sWw...wWW.....",
    ".s..WWwwWW......",
    "s.....WWW.......",
    "................",
    "................",
], {"W": "#F4F6FA", "w": "#C9CED8", "d": "#8E95A3", "s": "#FFFFFF"})


def paint_icon():
    from PIL import Image
    rows, pal = ICONS[NAME]
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), (*hexc(pal[ch]), 255))
    return img


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/zero_shard"
    os.makedirs(out, exist_ok=True)
    g = build()
    g.pack()
    frames = g.paint(ZeroShardPainter(g), frames=1)
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    g.save(repo, "accessory", frames, animations=animations())
    paint_icon().save(os.path.join(base, "textures/item", NAME + ".png"))
    model = os.path.join(base, "models/item", NAME + ".json")
    with open(model, "w", encoding="utf-8") as fp:
        fp.write('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "amemaru:item/%s"\n  }\n}\n' % NAME)
    sheet(out, g, frames)
    print("零の欠片：モデル・動き・持ち物の絵")


def sheet(out, g, frames):
    """確かめの絵（マネキンに着けたところ）。"""
    from setsheet import make_set_sheet
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    rows = [{"label": "零の欠片「∅」", "rarity": "ユニーク（専用のモデル・回る輪）", "rarity_color": (255, 120, 220),
             "note": "左の腰の銀の紐の先に、白い輪と斜線（∅）。\n輪は6秒で1回り（見る角度で形が変わる）",
             "pairs": [(man, mtex), (g, frames[0])], "icon": None,
             "views": [("正面", 180, 0), ("左の横", 90, 0), ("斜め", 145, 14), ("後ろ", 0, 0)]}]
    details = [{"label": "近くで", "pairs": [(g, frames[0])], "center": (CX, CY, CZ), "yaw": 160, "pitch": 10, "scale": 46},
               {"label": "着けたとき", "pairs": [(man, mtex), (armored(g, True), frames[0])], "center": (0, 12, 0), "yaw": 140,
                "pitch": 10, "scale": 13}]
    make_set_sheet(os.path.join(out, "zero_shard_sheet.png"), "零の欠片「∅」", "Phase 0-A 23章：中心が欠けた白い輪。見る角度で形が変わる",
                   rows, details=details)


if __name__ == "__main__":
    main()
