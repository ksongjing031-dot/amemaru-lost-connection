"""15階「召喚装置の中枢」の仕掛けのブロック・持ち物・状態のアイコンの絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_nexus_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only severed_thread,sentry_prism,observer_lens,circuit_stone,executor_shard

この階の色（Phase 0-A 9章の15階：光る回路の大空洞・異界観測環・NULLの白）にそろえる。黒い岩と青緑の回路、白い糸と白い磁器。

ブロック（JavaModel の立体のモデル。表は南向き。blockstates は facing で回す）：
  knot_pedestal      結びの台：黒い石の低い柱の上に、青緑に光る結び目の輪（二本の糸が結ばれた形）
  tablet_recess      石板のくぼみ：白い磁器の枠石の表（南）に、石板が一枚入るほどの四角いくぼみ。mode=0 暗い（白い壁の奥）・
                     mode=1 くぼみのふちが青緑に光る（扉が現れた）・mode=2 エルネストの古い石板がはまり、文字が光る。
                     tablet_recess_0・_1・_2 の3つのモデル
  summon_pedestal    召喚記録の台座：白い磁器の台座の上に、斜めに立てた石板（白く光る文字）。まわりに青緑の回路の輪
  observation_plate  観測記録の板：細い黒い脚の上の、斜めの観測の板（七つの点を結んだ星図が光る）
持ち物（16×16）：severed_thread（断たれた糸）・sentry_prism（無垢の多面体）・observer_lens（観測レンズ）・circuit_stone（回路石）・
  executor_shard（執行者の鋏のかけら）
状態のアイコン（18×18）：mob_effect/lost_unreached（届かぬ手）・lost_isolation（孤立）・lost_nameless（名奪い）・cut（断ち切り）・
  pair_bond（絆）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_archive_things import ArchiveThingPainter  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 15階の仕掛け（tools/artgen/make_nexus_things.py で生成）"
NEXT = {
    "nexus_rock": ramp("#0E1114", "#15191E", "#1D2329", "#262D35", "#303943", "#3C4652", "#4A5662"),
    "porcelain": ramp("#7A838E", "#959EA8", "#AFB7C0", "#C7CED5", "#DCE1E6", "#ECF0F3", "#FAFBFC"),
    "old_tablet": ramp("#3E3A34", "#544F46", "#6B6559", "#837C6E", "#9C9484", "#B5AE9C", "#CEC8B6"),
    "glow_circuit": ramp("#0B5149", "#137266", "#1F9585", "#38B9A6", "#6FE3D0", "#B0F5EA", "#EFFFFC"),
    "glow_white": ramp("#B8C0CA", "#C8D0D8", "#D6DCE2", "#E2E7EC", "#EDF0F3", "#F6F8FA", "#FFFFFF"),
    "thread": ramp("#8C96A2", "#A3ACB7", "#B8C0CA", "#CCD3DB", "#DEE3E9", "#EDF0F4", "#FAFBFC"),
}


class NexusThingPainter(ArchiveThingPainter):
    def ramp(self, name):
        return NEXT.get(name) or super().ramp(name)

    def paint_nexus_rock(self, c):
        """黒い岩：細かい斑と、青緑の回路の筋（circuit：3ピクセルごとの線がところどころ光る）"""
        tone = self.std(c, "nexus_rock", base=3.4, noise=0.3, blob=0.35, up=1.2, down=1.0, specks=0.03)
        if c.el.tags.get("circuit") and abs(float(c.n[1])) < 0.6 and c.i % 4 == 1 and hsh(c.i, c.j // 2, 951 + self.eid(c)) > 0.45:
            return pick(NEXT["glow_circuit"], 3.0 + (c.j % 3) * 0.3)
        return pick(NEXT["nexus_rock"], tone)

    def paint_porcelain(self, c):
        """白い磁器：なめらかな白。ふちに細い溝"""
        tone = self.std(c, "porcelain", base=4.6, noise=0.15, blob=0.2, up=1.0, down=1.1)
        d = c.edge_dist()
        if c.el.tags.get("groove") and min(d.values()) == 1 and c.W > 4 and c.H > 4:
            tone -= 0.8
        return pick(NEXT["porcelain"], tone)

    def paint_old_tablet(self, c):
        """エルネストの古い石板：くすんだ石。表に彫られた文字の列（letters：光るのは glow の部品）"""
        tone = self.std(c, "old_tablet", base=3.8, noise=0.35, blob=0.4, up=1.1, down=1.0, specks=0.04)
        if c.el.tags.get("letters") and c.W > 4 and c.H > 4 and c.j % 3 == 1 and 1 <= c.i < c.W - 1:
            if hsh(c.i // 2, c.j, 952) > 0.3:
                tone -= 1.2
        return pick(NEXT["old_tablet"], tone)

    def paint_tablet_letters(self, c):
        """石板の文字（光る。文字の列だけ。ほかは透ける）"""
        if c.j % 3 == 1 and 1 <= c.i < c.W - 1 and hsh(c.i // 2, c.j, 953) > 0.35:
            return pick(NEXT["glow_circuit"], 5.2)
        return None

    def paint_record_letters(self, c):
        """召喚記録の白く光る文字の列"""
        if c.j % 2 == 1 and 1 <= c.i < c.W - 1 and hsh(c.i // 2, c.j, 954) > 0.3:
            return pick(NEXT["glow_white"], 5.6)
        return None

    def paint_star_chart(self, c):
        """観測の板の星図：七つの点を結んだ線（白い点。ひとつだけ金）"""
        pts = [(2, 3), (5, 2), (8, 4), (11, 3), (12, 7), (9, 9), (5, 8)]
        sx = c.W / 14.0
        sy = c.H / 12.0
        for k, (px, py) in enumerate(pts):
            if abs(c.i - px * sx) < 0.8 and abs(c.j - py * sy) < 0.8:
                return pick(NEXT["glow_white"], 6.0) if k != 4 else (255, 214, 120, 255)
        for (a, b) in zip(pts, pts[1:]):
            ax, ay = a[0] * sx, a[1] * sy
            bx, by = b[0] * sx, b[1] * sy
            L = math.hypot(bx - ax, by - ay)
            if L <= 0:
                continue
            t = ((c.i - ax) * (bx - ax) + (c.j - ay) * (by - ay)) / (L * L)
            if 0 <= t <= 1:
                qx, qy = ax + t * (bx - ax), ay + t * (by - ay)
                if math.hypot(c.i - qx, c.j - qy) < 0.45:
                    return pick(NEXT["glow_circuit"], 3.6)
        return pick(NEXT["nexus_rock"], 1.4 + (self.tex(c, 955) - 0.5) * 0.3)

    def paint_glow_circuit(self, c):
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        return pick(NEXT["glow_circuit"], 5.2 - r * 1.2 + (self.tex(c, 956) - 0.5) * 0.3)

    def paint_dim_circuit(self, c):
        return pick(NEXT["glow_circuit"], 1.6 + (self.tex(c, 957) - 0.5) * 0.3)

    def paint_thread(self, c):
        tone = 4.8 + (self.tex(c, 958) - 0.5) * 0.6 + self.bevel(c, up=0.3, down=0.5)
        if (c.i + c.j) % 3 == 0:
            tone -= 0.7
        return pick(NEXT["thread"], tone)

    def paint_recess_dark(self, c):
        return pick(NEXT["nexus_rock"], 0.8 + (self.tex(c, 959) - 0.5) * 0.3)


# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_knot_pedestal():
    m = JavaModel("knot_pedestal", tex_w=64, tex_h=64)
    m.box("base", (2, 0, 2), (14, 2, 14), "nexus_rock", tags={"circuit": True})
    m.box("column", (4, 2, 4), (12, 9, 12), "nexus_rock", tags={"circuit": True})
    m.box("cap", (3, 9, 3), (13, 10, 13), "porcelain", tags={"groove": True})
    # 結び目の輪（二本の糸が交わった形。青緑に光る）
    m.box("ring_a", (4, 10, 7), (12, 12, 9), "glow_circuit", glow=True)
    m.box("ring_b", (7, 10, 4), (9, 12, 12), "glow_circuit", glow=True)
    m.box("knot", (6.5, 11, 6.5), (9.5, 13, 9.5), "thread")
    return m


def build_recess(mode):
    m = JavaModel("tablet_recess_%d" % mode, tex_w=64, tex_h=64)
    # 枠石（白い磁器）。表（南）の面は、くぼみのまわりの四つの板で作る
    m.box("back", (0, 0, 0), (16, 16, 13), "porcelain", tags={"groove": True})
    m.box("frame_top", (0, 13, 13), (16, 16, 16), "porcelain")
    m.box("frame_bottom", (0, 0, 13), (16, 3, 16), "porcelain")
    m.box("frame_west", (0, 3, 13), (3, 13, 16), "porcelain")
    m.box("frame_east", (13, 3, 13), (16, 13, 16), "porcelain")
    # くぼみの底
    m.plane("hole", (3, 3, 13.01), (13, 13, 13.01), "recess_dark", facing="south")
    if mode >= 1:
        # くぼみのふちが青緑に光る
        m.plane("rim_top", (3, 12.5, 15.99), (13, 13, 15.99), "glow_circuit", facing="south", glow=True)
        m.plane("rim_bottom", (3, 3, 15.99), (13, 3.5, 15.99), "glow_circuit", facing="south", glow=True)
    if mode == 2:
        # エルネストの古い石板（文字が光る）
        m.box("tablet", (3.5, 3.5, 13), (12.5, 12.5, 15), "old_tablet", tags={"letters": True})
        m.plane("letters", (4, 4, 15.01), (12, 12, 15.01), "tablet_letters", facing="south", glow=True)
    return m


def build_summon_pedestal():
    m = JavaModel("summon_pedestal", tex_w=64, tex_h=64)
    m.box("base", (1, 0, 1), (15, 2, 15), "nexus_rock", tags={"circuit": True})
    m.plane("ring", (1.5, 2.01, 1.5), (14.5, 2.01, 14.5), "dim_circuit", facing="up", glow=True)
    m.box("column", (3, 2, 3), (13, 9, 13), "porcelain", tags={"groove": True})
    m.box("top", (2, 9, 2), (14, 10, 14), "porcelain")
    # 斜めに立てた石板（北へ傾く。表は南）
    m.box("slab", (3, 10, 6), (13, 17, 8), "porcelain", rot=((8, 10, 7), "x", -22.5))
    m.plane("record", (4, 11, 8.01), (12, 16, 8.01), "record_letters", facing="south", rot=((8, 10, 7), "x", -22.5), glow=True)
    return m


def build_observation_plate():
    m = JavaModel("observation_plate", tex_w=64, tex_h=64)
    m.box("foot", (4, 0, 4), (12, 1, 12), "nexus_rock")
    m.box("leg", (7, 1, 7), (9, 8, 9), "nexus_rock")
    m.box("board", (3, 8, 5), (13, 9, 13), "porcelain", rot=((8, 8.5, 9), "x", -22.5))
    m.plane("chart", (3.5, 9.01, 5.5), (12.5, 9.01, 12.5), "star_chart", facing="up", rot=((8, 8.5, 9), "x", -22.5), glow=True)
    return m


BLOCKS = [build_knot_pedestal, lambda: build_recess(0), lambda: build_recess(1), lambda: build_recess(2), build_summon_pedestal,
          build_observation_plate]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


# ---------------------------------------------------------------- 持ち物の絵

PAL = {
    # 断たれた糸：白い糸の束（まん中でぷつりと切れている）
    "W": "#EDF0F4", "w": "#FAFBFC", "v": "#B8C0CA", "V": "#8C96A2",
    # 無垢の多面体：白い八面体（面ごとの明るさ）
    "A": "#F8FAFB", "a": "#D2D8DE", "s": "#A0A8B1", "S": "#6C747E",
    # 観測レンズ：黒い枠と、青緑のガラス（まん中に瞳）
    "K": "#13191E", "k": "#2E3A44", "L": "#2AA6B2", "l": "#98E6EA", "m": "#E2FCFC", "P": "#04060A",
    # 回路石：黒い石に、青緑に光る回路
    "R": "#1D2329", "r": "#303943", "G": "#1F9585", "g": "#6FE3D0", "h": "#EFFFFC",
    # 執行者の鋏のかけら：白い鋼のかけらに、細い糸がからむ
    "E": "#DEE4EA", "e": "#F4F7FA", "F": "#8E99A5", "f": "#56606C", "t": "#CCD3DB",
}
KIT = IconKit(PAL)
KIT.add("severed_thread", """
................
..........v.....
.........vW.....
........vWw.....
.......vWW......
......vWWv......
.....vWwV.......
.....wV.........
.........w......
........Vwv.....
.......vWWv.....
......vWWv......
.....vWwv.......
....vWWv........
.....vv.........
................
""")
KIT.add("sentry_prism", """
................
.......A........
......AAa.......
.....AAAaa......
....AAAAaaa.....
...AAAAAaaas....
..AAAAAAaaaas...
.sAAAAAAaaaasS..
..sssssSSSSSS...
...sssssSSSSS...
....ssssSSSS....
.....sssSSS.....
......ssSS......
.......sS.......
................
................
""")
KIT.add("observer_lens", """
................
................
.....kkkkkk.....
....kKKKKKKk....
...kKLLLLLLKk...
..kKLllllllLKk..
..kKLlmmllllKk..
..kKLlmPPlllKk..
..kKLllPPlllKk..
..kKLllllllLKk..
...kKLLLLLLKk...
....kKKKKKKk....
.....kkkkkk.....
................
................
................
""")
KIT.add("circuit_stone", """
................
................
.....rrrrr......
....rRRRRRr.....
...rRRgGRRRr....
..rRRRgRRRRRr...
..rRGGhGGGgRr...
..rRRRgRRRGRr...
..rRRRgRRRGRr...
..rRgGGRRRhRr...
...rRgRRRRgRr...
....rRRRRRRr....
.....rrrrrr.....
................
................
................
""")
KIT.add("executor_shard", """
................
.............e..
............eE..
...........eEF..
..........eEF...
.........eEF....
........eEFt....
.......eEFt.....
......eEFtt.....
.....eEFt..t....
....eEFf....t...
...eEFf......t..
...EFf..........
...Ff...........
................
................
""")

ICONS = KIT.names()


def effect_icons():
    from make_phase2_art import Canvas, hexc
    out = {}
    white = hexc("F4F7FA")
    grey = hexc("8E99A5")
    teal = hexc("38B9A6")
    dark = hexc("2E3A44")
    red = hexc("D05050")
    gold = hexc("ECBE48")
    # 届かぬ手：のびる手と、とどかない光の輪（間に×）
    c = Canvas(18, 18)
    c.rect(1, 9, 7, 11, hexc("C8D0D8"))
    c.rect(7, 8, 9, 12, hexc("C8D0D8"))
    for k in range(4):
        c.rect(9, 7 + k, 10, 7 + k, hexc("C8D0D8"))
    c.ellipse(12, 4, 17, 9, outline=teal)
    c.line([(11, 11), (14, 14)], red)
    c.line([(14, 11), (11, 14)], red)
    c.outline_alpha()
    out["lost_unreached"] = c.img
    # 孤立：ひとりの人影を、白い輪が囲む（外に、うすい三人）
    c = Canvas(18, 18)
    c.ellipse(4, 4, 13, 13, outline=white)
    c.rect(8, 6, 9, 7, white)
    c.rect(7, 8, 10, 11, white)
    for (x, y) in ((1, 1), (15, 2), (2, 15)):
        c.rect(x, y, x + 1, y + 1, grey)
    c.outline_alpha()
    out["lost_isolation"] = c.img
    # 名奪い：白く塗りつぶされた名札（横の線が白い影に消える）
    c = Canvas(18, 18)
    c.rect(2, 5, 15, 12, hexc("E6EAEE"), outline=grey)
    c.rect(4, 7, 13, 8, white)
    c.rect(4, 10, 9, 10, white)
    c.line([(3, 14), (14, 3)], dark)
    c.outline_alpha()
    out["lost_nameless"] = c.img
    # 断ち切り：白い糸が、まん中で鋏に断たれる
    c = Canvas(18, 18)
    c.line([(1, 9), (6, 9)], white, width=2)
    c.line([(11, 9), (16, 9)], white, width=2)
    c.line([(7, 3), (11, 15)], grey)
    c.line([(11, 3), (7, 15)], grey)
    c.ellipse(5, 13, 8, 16, outline=dark)
    c.ellipse(10, 13, 13, 16, outline=dark)
    c.outline_alpha()
    out["cut"] = c.img
    # 絆：二本の糸が結ばれた、金と青緑の結び目
    c = Canvas(18, 18)
    c.line([(1, 4), (8, 9), (16, 14)], teal, width=2)
    c.line([(1, 14), (8, 9), (16, 4)], gold, width=2)
    c.ellipse(6, 7, 11, 12, fill=white)
    c.outline_alpha()
    out["pair_bond"] = c.img
    return out


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(NexusThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    # 向きのないもの
    for name in ("knot_pedestal", "summon_pedestal", "observation_plate"):
        write_json(os.path.join(base, "blockstates", name + ".json"), {"variants": {"": {"model": "amemaru:block/" + name}}})
        write_json(os.path.join(base, "models/item", name + ".json"), {"parent": "amemaru:block/" + name})
    # 石板のくぼみ（表は南。mode で光と石板が変わる）
    variants = {}
    for f, y in SOUTH_Y.items():
        for mode in (0, 1, 2):
            v = {"model": "amemaru:block/tablet_recess_%d" % mode}
            if y:
                v["y"] = y
            variants["facing=%s,mode=%d" % (f, mode)] = v
    write_json(os.path.join(base, "blockstates/tablet_recess.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/tablet_recess.json"), {"parent": "amemaru:block/tablet_recess_2"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    effects = effect_icons()
    for name, img in effects.items():
        img.save(os.path.join(base, "textures/mob_effect", name + ".png"))
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 8, 8), size=(200, 220)) for m, tex in built]
        sheet = Image.new("RGBA", (max(200 * len(tiles), 40 + 38 * (len(ICONS) + len(effects))), 300), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((32, 32), Image.NEAREST)
            sheet.alpha_composite(icon, (20 + 38 * k, 240))
        for k, (name, img) in enumerate(effects.items()):
            eff = img.convert("RGBA").resize((36, 36), Image.NEAREST)
            sheet.alpha_composite(eff, (20 + 38 * (len(ICONS) + k), 238))
        sheet.save(os.path.join(out, "nexus_things_check.png"))
        print(os.path.join(out, "nexus_things_check.png"))
    print("ok：ブロック", len(built), "持ち物", len(ICONS), "状態", len(effects))


if __name__ == "__main__":
    main()
