"""街の襲撃の箱（ブロック）・持ち物の絵・霧の矢・スポーンエッグのモデルを作る（11月30日【補完】）。

  python3 tools/artgen/make_raid_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only supply_pack,raid_badge     # 持ち物の絵（16×16）を32×32に

ブロック（JavaModel の立体のモデル。絵は models/block と同じ名前の textures/block/<名前>.png）：
  raid_crate        前線の箱：鉄の帯を巻いた木箱の上に、赤い回復薬の小瓶を6本（3×2）。前にギルドの青い布の札と結晶の印
  raid_crate_depot  ギルドの補給所：大きな木箱に、ギルドの青い布をかけ、上に大結晶から分けた小さな結晶（光る）
持ち物（16×16）：supply_pack（補給の荷：青い布の包みを縄で結び、上から回復薬の小瓶の首がのぞく）・
  raid_badge（襲撃の記章：結界の柱の形の銀の枠に、水色の大結晶の欠片。下に白と青のリボン）
弾：textures/entity/mist_arrow.png（霧の射手の矢。右が先。16×16）
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_castle_things import CASTLE, CastleThingPainter  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 街の襲撃の箱（tools/artgen/make_raid_things.py で生成）"
RAIDT = {
    "crate_wood": ramp("#3A2614", "#4E341C", "#664526", "#7E5832", "#966C40", "#AE8252", "#C89A68"),
    "potion_red": ramp("#4A0E16", "#6E1622", "#942232", "#B83444", "#D44E5C", "#E87882", "#F6AAB0"),
    "vial_glass": ramp("#6E8C98", "#86A4B0", "#A0BCC6", "#BAD2DA", "#D2E4EA", "#E6F2F6", "#F8FDFF"),
    "cork": ramp("#3E2A16", "#56391E", "#6E4A28", "#866034", "#9C7442", "#B48A56", "#CCA36E"),
    "guild_cloth": ramp("#0E1A3A", "#16264E", "#203466", "#2C4480", "#3A569A", "#4E6CB2", "#6A88C8"),
    "glow_crystal": ramp("#2E7EA0", "#3E96B8", "#58B0CE", "#7CCAE0", "#A6E0EE", "#D2F2F8", "#FFFFFF"),
}


class RaidThingPainter(CastleThingPainter):
    def ramp(self, name):
        return RAIDT.get(name) or super().ramp(name)

    def paint_crate_wood(self, c):
        """木箱の板：横の板の継ぎ目と木目"""
        tone = self.std(c, "crate_wood", base=3.6, noise=0.25, blob=0.25, up=1.1, down=0.9)
        if abs(float(c.n[1])) < 0.6:
            if c.j % 4 == 0:
                tone -= 1.0   # 板の継ぎ目
            elif (c.i + int(hsh(c.j // 4, 0, 71) * 7)) % 9 == 0:
                tone -= 0.5   # 木目
        elif (c.i % 4) == 0:
            tone -= 0.8
        return pick(RAIDT["crate_wood"], tone)

    def paint_potion_red(self, c):
        """小瓶：赤い回復薬の入ったガラス（左上に光）"""
        tone = 3.8 + (self.tex(c, 72) - 0.5) * 0.4
        if c.i == 0 and c.j <= 1:
            return pick(RAIDT["vial_glass"], 6.0)
        if c.j == 0:
            return pick(RAIDT["vial_glass"], 4.6)   # 中身の上の、すきま
        return pick(RAIDT["potion_red"], tone + (0.6 if c.i == 0 else 0.0))

    def paint_vial_glass(self, c):
        tone = 4.6 + self.bevel(c, up=0.8, down=0.6)
        return pick(RAIDT["vial_glass"], tone)

    def paint_cork(self, c):
        tone = self.std(c, "cork", base=3.8, noise=0.4, blob=0.2, up=1.0, down=0.8)
        return pick(RAIDT["cork"], tone)

    def paint_guild_cloth(self, c):
        """ギルドの青い布：ひだと、前の面の結晶の印（ひし形）"""
        tone = self.std(c, "guild_cloth", base=3.8, noise=0.2, blob=0.2, up=1.0, down=1.0)
        if c.el.tags.get("emblem") and c.n[2] > 0.6:
            u = (c.i + 0.5) / c.W - 0.5
            v = (c.j + 0.5) / c.H - 0.5
            if abs(u) * c.W / max(1, c.H) + abs(v) < 0.32:
                return pick(RAIDT["glow_crystal"], 4.6 + (0.8 if u < 0 else 0.0))
            if min(c.i, c.W - 1 - c.i) == 0:
                return pick(CASTLE["gilt"], 4.4)
        if abs(float(c.n[1])) < 0.6 and c.i % 3 == 0:
            tone -= 0.5
        return pick(RAIDT["guild_cloth"], tone)

    def paint_glow_crystal(self, c):
        tone = 4.6 + self.bevel(c, up=1.0, down=0.5)
        if (c.i + c.j) % 4 == 0:
            tone += 0.6
        return pick(RAIDT["glow_crystal"], tone)


# ---------------------------------------------------------------- ブロック

def build_raid_crate():
    m = JavaModel("raid_crate", tex_w=64, tex_h=64)
    m.box("body", (1, 0, 1), (15, 10, 15), "crate_wood")
    for k, (x, z) in enumerate(((1, 1), (13.5, 1), (1, 13.5), (13.5, 13.5))):
        m.box("post_%d" % k, (x - 0.2, 0, z - 0.2), (x + 1.7, 10.4, z + 1.7), "walnut_dark", tags={"grain": True})
    m.box("band", (0.8, 6, 0.8), (15.2, 7, 15.2), "iron_dark", tags={"rivets": True})
    m.box("label", (5, 2, 15), (11, 5, 15.3), "guild_cloth", tags={"emblem": True})
    for row, z in enumerate((4.5, 9.5)):
        for col, x in enumerate((3.5, 7, 10.5)):
            n = row * 3 + col
            m.box("vial_%d" % n, (x, 10, z), (x + 2, 12.5, z + 2), "potion_red")
            m.box("neck_%d" % n, (x + 0.5, 12.5, z + 0.5), (x + 1.5, 13.5, z + 1.5), "vial_glass")
            m.box("cork_%d" % n, (x + 0.5, 13.5, z + 0.5), (x + 1.5, 14, z + 1.5), "cork")
    return m


def build_raid_crate_depot():
    m = JavaModel("raid_crate_depot", tex_w=64, tex_h=64)
    m.box("body", (0.5, 0, 0.5), (15.5, 10, 15.5), "crate_wood")
    for k, (x, z) in enumerate(((0.5, 0.5), (13.8, 0.5), (0.5, 13.8), (13.8, 13.8))):
        m.box("post_%d" % k, (x - 0.2, 0, z - 0.2), (x + 1.9, 10.4, z + 1.9), "walnut_dark", tags={"grain": True})
    m.box("cover", (0.2, 10, 0.2), (15.8, 11.2, 15.8), "guild_cloth")
    m.box("flap", (2, 3.5, 15.5), (14, 10.2, 15.9), "guild_cloth", tags={"emblem": True})
    m.box("flap_back", (4, 5, 0.1), (12, 10.2, 0.5), "guild_cloth")
    m.box("crystal", (6.5, 11.2, 6.5), (9.5, 13.2, 9.5), "glow_crystal", glow=True)
    m.box("crystal_tip", (7.25, 13.2, 7.25), (8.75, 14, 8.75), "glow_crystal", glow=True)
    m.box("crystal_base", (5.5, 11.2, 5.5), (10.5, 11.8, 10.5), "gilt")
    return m


BLOCKS = [build_raid_crate, build_raid_crate_depot]

# ---------------------------------------------------------------- 持ち物の絵

PAL = {
    # 補給の荷
    "C": "#A8B8D2", "c": "#7488A8", "k": "#4A5A78", "K": "#2E3850", "w": "#E2EAF6",
    "r": "#C09A62", "R": "#7A5C36",
    "p": "#E0505A", "P": "#9C2A36", "g": "#DCEFF6", "o": "#8A6A44",
    # 襲撃の記章
    "S": "#EEF2F8", "s": "#B8C2D0", "d": "#7C8698", "D": "#4E5666",
    "q": "#D2F6FF", "Q": "#72D2EE", "n": "#2E8EB0",
    "W": "#F6F8FB", "V": "#C4CAD4", "b": "#5878BC", "B": "#34508E",
}
KIT = IconKit(PAL)
KIT.add("supply_pack", """
................
......Rr.rR.....
.......rrr......
....kCCCRCCk....
...kCCCCrCCCk...
..kCwCCCCCCCCk..
..kCwCCCCCCCCk..
.kCCCCCCoCCCCCk.
.kCCCCCCgCCCCCk.
.kCCCCCgppgCCck.
.kcCCCCgpPgCcck.
.kccCCCgPPgccck.
..kccccggggcck..
..kkcccccccckk..
...KkkkkkkkkK...
................
""")
KIT.add("raid_badge", """
.....dSSSSd.....
....dSssssSd....
.....dssssd.....
.....sSdDSs.....
.....sSqqSs.....
.....sqQqQs.....
.....sqQnQs.....
.....sQqnQs.....
.....sQnQns.....
.....sSQnSs.....
.....sSdDSs.....
....dSssssSd....
...dSSssssSSd...
....WbB..BbW....
...WbB....BbW...
...VB......BV...
""")


def mist_arrow():
    """霧の射手の矢（16×16。右が先）：白い霧の矢羽・灰白の矢柄・淡い鋼の矢じり。左の端は霧に溶ける"""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for x in range(3, 13):
        px[x, 7] = (226, 230, 236, 255)
        px[x, 8] = (186, 192, 202, 255)
    # 矢じり
    for x, rows in ((12, (6, 7, 8, 9)), (13, (6, 7, 8, 9)), (14, (7, 8)), (15, (7, 8))):
        for y in rows:
            px[x, y] = (210, 226, 236, 255) if y == 7 else (150, 170, 186, 255)
    # 矢羽（左右に広がる霧の羽）と、溶ける尾
    for x, rows in ((2, (5, 6, 9, 10)), (3, (5, 6, 9, 10)), (4, (6, 9)), (1, (6, 7, 8, 9))):
        for y in rows:
            px[x, y] = (238, 242, 248, 235)
    for x, a in ((0, 90), (1, 150)):
        for y in (7, 8):
            px[x, y] = (244, 246, 250, a)
    return im


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(RaidThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    write_json(os.path.join(base, "blockstates/raid_crate.json"), {"variants": {
        "depot=false": {"model": "amemaru:block/raid_crate"},
        "depot=true": {"model": "amemaru:block/raid_crate_depot"},
    }})
    for name in KIT.names():
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    for name in ("lost_soldier", "lamp_snuffer", "pillar_gnawer", "mist_archer", "lost_herald"):
        write_json(os.path.join(base, "models/item", name + "_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    mist_arrow().save(os.path.join(base, "textures/entity/mist_arrow.png"))
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 7, 8), size=(200, 200)) for m, tex in built]
        sheet = Image.new("RGBA", (200 * len(tiles) + 160, 200), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        for k, name in enumerate(KIT.names()):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((64, 64), Image.NEAREST)
            sheet.alpha_composite(icon, (200 * len(tiles) + 8 + 72 * (k % 2), 20))
        arrow = mist_arrow().resize((64, 64), Image.NEAREST)
        sheet.alpha_composite(arrow, (200 * len(tiles) + 44, 110))
        sheet.save(os.path.join(out, "raid_things_check.png"))
        print(os.path.join(out, "raid_things_check.png"))
    print("ok：ブロック", len(built), "持ち物", len(KIT.names()))


if __name__ == "__main__":
    main()
