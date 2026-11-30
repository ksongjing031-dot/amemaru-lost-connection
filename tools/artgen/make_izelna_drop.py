"""10階のユニーク「イゼルナの雫」の、体に表示するモデル・動き（11月30日【補完】）。

22章の隠し条件のユニーク：9階の女王の書簡3通を、女王を倒す前に10階の玉座へ届けた人が、女王を倒したときに受け取る首飾り。

  python3 tools/artgen/make_izelna_drop.py <リポジトリ> [確認画像の出力先]
  （持ち物の絵は tools/artgen/make_throne_things.py の ICONS["izelna_drop"]。続けて enhance_icons.py）

ユニークの決まり（docs/gear/README.md「レアリティの見せ方」）：専用のモデルと演出。
  - 首の後ろを回って胸の前へV字に下りる、細い霜銀の鎖
  - 鎖の先に、涙の形の透きとおった氷（雫）。中に、小さなオーロラ（緑と紫。光る）
  - 雫は、ゆっくり左右にゆれ、中のオーロラが少しずつ回る【補完】
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel  # noqa: E402
from make_gear_accessories import gcube  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES  # noqa: E402
from make_floor_accessory_art import FloorAccessoryPainter, LOCAL, neck_cord  # noqa: E402
from materials import pick  # noqa: E402

NAME = "izelna_drop"
CX, CY, CZ = 0.0, 19.6, -3.0     # 雫のまん中（胸の前）


def build():
    g = GeoModel(NAME, 64, 64)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    g.bone("drop", (-CX, CY + 2.2, CZ), parent="armorBody")
    g.bone("drop_light", (-CX, CY, CZ), parent="drop")
    neck_cord(g, "frost_silver", inflate=-0.25)
    # 留め具と、涙の形の雫（下が丸く、上が細い）
    gcube(g, "drop", "bail", (CX - 0.5, CY + 1.7, CZ - 0.5), (1, 1, 1), "frost_silver", inflate=-0.22)
    gcube(g, "drop", "tip", (CX - 0.5, CY + 0.9, CZ - 0.5), (1, 1, 1), "tear", inflate=-0.18)
    gcube(g, "drop", "body", (CX - 1, CY - 1.0, CZ - 1), (2, 2, 2), "tear", inflate=-0.05)
    gcube(g, "drop", "belly", (CX - 1, CY - 1.6, CZ - 1), (2, 1, 2), "tear", inflate=-0.2)
    # 中の小さなオーロラ（光る）
    gcube(g, "drop_light", "aurora_g", (CX - 0.5, CY - 0.9, CZ - 0.5), (1, 1, 1), "aurora", inflate=-0.15, glow=True,
          rot=(0, 45, 0), pivot=(CX, CY, CZ), tags={"green": True})
    gcube(g, "drop_light", "aurora_v", (CX - 0.5, CY - 0.4, CZ - 0.5), (1, 1, 1), "aurora", inflate=-0.3, glow=True,
          rot=(0, 15, 0), pivot=(CX, CY, CZ))
    return g


def animations():
    sway = {"0.0": [0, 0, 4], "2.0": [0, 0, -4], "4.0": [0, 0, 4]}
    spin = {"0.0": [0, 0, 0], "4.0": [0, 360, 0]}
    return {"animation.%s.idle" % NAME: {
        "loop": True, "animation_length": 4.0,
        "bones": {"drop": {"rotation": sway}, "drop_light": {"rotation": spin}}}}


class DropPainter(FloorAccessoryPainter):
    def paint_tear(self, c):
        """透きとおった氷：ふちが明るく、まん中は淡い。上の面に白いつや"""
        tone = 4.6 + self.bevel(c, up=1.2, down=0.6)
        if min(c.i, c.j, c.W - 1 - c.i, c.H - 1 - c.j) == 0:
            tone += 0.6
        rgb = pick(LOCAL["ice"], tone)
        return (*rgb[:3], 170)

    def paint_aurora(self, c):
        if c.el.tags.get("green"):
            return (126, 236, 194, 255)
        return pick(LOCAL["aurora"], 2.6 + self.bevel(c, up=0.6, down=0.4))


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else None
    g = build()
    g.pack()
    frames = g.paint(DropPainter(g), frames=1)
    g.save(repo, "accessory", frames, animations=animations())
    if out:
        from render import render_many
        from PIL import Image
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(g, frames[0])], yaw=yaw, pitch=12, scale=40.0, center=(CX, CY + 1.0, CZ), size=(200, 200))
                 for yaw in (180, 150, 90)]
        sheet = Image.new("RGBA", (600, 200), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        sheet.save(os.path.join(out, "izelna_drop_check.png"))
    print("イゼルナの雫：モデル・動き", math.pi > 3)


if __name__ == "__main__":
    main()
