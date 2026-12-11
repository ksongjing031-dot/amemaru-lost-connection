"""最終決戦の支援隊の補給のブロック（補給結晶・前線の補給箱）と、その19の2の敵のスポーンエッグのモデルを作る（12月7日【補完】）。

  python3 tools/artgen/make_finale_support.py [リポジトリ] [確認画像の出力先]

ブロック（JavaModel の立体のモデル。絵は models/block と同じ名前の textures/block/<名前>.png）：
  supply_crystal    補給結晶（コネリアの中央広場）：白い石の台に、ごく薄い金の帯。上に、大結晶から分けた温かい白金の結晶（光る）
                    と、そのまわりに浮かぶ小さな欠片
  front_supply_box  前線の補給箱（20階）：白い石英の箱に、ごく薄い金の帯と、ギルドの青い布の札。上に、小さな白金の結晶（光る）
スポーンエッグ：null_body・white_raider・white_standard（バニラのスポーンエッグの形）
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from make_castle_things import CASTLE  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from make_raid_things import RAIDT, RaidThingPainter  # noqa: E402
from materials import pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 最終決戦の補給（tools/artgen/make_finale_support.py で生成）"
FIN = {
    "white_stone": ramp("#8E929C", "#A6AAB2", "#BEC1C8", "#D2D5DA", "#E2E4E8", "#EFF0F2", "#FAFAFB"),
    "faint_gold": ramp("#8C7444", "#A48A56", "#BCA26C", "#D0B884", "#E0CC9C", "#EEDDB6", "#FBF2DA"),
    "core_glow": ramp("#B89C62", "#CCB27A", "#DEC896", "#ECDAB2", "#F6EACC", "#FCF6E6", "#FFFFFF"),
}


class SupportPainter(RaidThingPainter):
    def ramp(self, name):
        return FIN.get(name) or super().ramp(name)

    def paint_white_stone(self, c):
        """白い石：ごく薄い灰の目地（横）"""
        tone = self.std(c, "white_stone", base=4.6, noise=0.18, blob=0.25, up=1.0, down=0.8)
        if abs(float(c.n[1])) < 0.6 and c.j % 5 == 4:
            tone -= 0.7
        return pick(FIN["white_stone"], tone)

    def paint_faint_gold(self, c):
        tone = self.std(c, "faint_gold", base=4.2, noise=0.2, blob=0.15, up=1.0, down=0.8)
        if (c.i + c.j) % 5 == 0:
            tone += 0.6
        return pick(FIN["faint_gold"], tone)

    def paint_core_glow(self, c):
        """大結晶から分けた温かい白金の結晶（光る）：ふちは明るく、筋が走る"""
        tone = 4.8 + self.bevel(c, up=1.0, down=0.4)
        if (c.i * 2 + c.j) % 6 == 0:
            tone += 0.8
        return pick(FIN["core_glow"], tone)


def build_supply_crystal():
    m = JavaModel("supply_crystal", tex_w=64, tex_h=64)
    m.box("base", (2, 0, 2), (14, 3, 14), "white_stone")
    m.box("base_band", (1.8, 2, 1.8), (14.2, 3, 14.2), "faint_gold")
    m.box("step", (3.5, 3, 3.5), (12.5, 4.5, 12.5), "white_stone")
    m.box("crystal", (5.5, 4.5, 5.5), (10.5, 12.5, 10.5), "core_glow", glow=True)
    m.box("crystal_top", (6.5, 12.5, 6.5), (9.5, 15, 9.5), "core_glow", glow=True)
    m.box("crystal_cap", (7.25, 15, 7.25), (8.75, 16, 8.75), "core_glow", glow=True)
    for k, (x, y, z) in enumerate(((2.5, 9, 7.5), (12.5, 11, 7.5), (7.5, 13, 2.5), (7.5, 8, 12.5))):
        m.box("shard_%d" % k, (x - 0.75, y, z - 0.75), (x + 0.75, y + 1.5, z + 0.75), "core_glow", glow=True)
    return m


def build_front_supply_box():
    m = JavaModel("front_supply_box", tex_w=64, tex_h=64)
    m.box("body", (1, 0, 1), (15, 9, 15), "white_stone")
    for k, (x, z) in enumerate(((1, 1), (13.5, 1), (1, 13.5), (13.5, 13.5))):
        m.box("post_%d" % k, (x - 0.2, 0, z - 0.2), (x + 1.7, 9.4, z + 1.7), "faint_gold")
    m.box("lid", (0.6, 9, 0.6), (15.4, 10, 15.4), "white_stone")
    m.box("band", (0.8, 5, 0.8), (15.2, 6, 15.2), "faint_gold")
    m.box("label", (5, 1.5, 15), (11, 4.5, 15.3), "guild_cloth", tags={"emblem": True})
    m.box("crystal_base", (6, 10, 6), (10, 10.6, 10), "gilt")
    m.box("crystal", (6.75, 10.6, 6.75), (9.25, 13, 9.25), "core_glow", glow=True)
    m.box("crystal_tip", (7.4, 13, 7.4), (8.6, 14, 8.6), "core_glow", glow=True)
    return m


BLOCKS = [build_supply_crystal, build_front_supply_box]
EGGS = ["null_body", "white_raider", "white_standard"]


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(SupportPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        write_json(os.path.join(base, "blockstates", m.name + ".json"), {"variants": {"": {"model": "amemaru:block/" + m.name}}})
        built.append((m, tex))
    for name in EGGS:
        write_json(os.path.join(base, "models/item", name + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 7, 8), size=(200, 200)) for m, tex in built]
        sheet = Image.new("RGBA", (200 * len(tiles), 200), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        sheet.save(os.path.join(out, "finale_support_check.png"))
        print(os.path.join(out, "finale_support_check.png"))
    print("ok：ブロック", len(built), "スポーンエッグ", len(EGGS))


if __name__ == "__main__":
    main()
