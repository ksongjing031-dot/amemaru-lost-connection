"""13階「崩壊した研究都市」の仕掛けのブロック・持ち物の絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_archive_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only research_paper,warden_plate,chimera_hide,ghost_ink,lens_shard,signal_crystal,archive_core_shard

この階の色（Phase 0-A 9章の13階：白い石の研究都市・光る古代文字の看板・青い回路）にそろえる。

ブロック（JavaModel の立体のモデル。表は南向き。blockstates は facing で回す）：
  record_fragment          記録の欠片：砕けた光の板の破片（斜めに浮かぶ大きなかけらと、下の小さなかけら。光る。半ば透ける）。
                           拾われたあと（lit=false）は record_fragment_off（光の消えた、暗い硝子のかけら）
  reconstruction_terminal  再構成台：白い石の台座に、黒い鋼の卓。上に光の板。前に三つの錠の灯（記録の色：青・金・紫）。後ろに、
                           真鍮の二本の柱のあいだの光の画面
持ち物（16×16）：research_paper（研究院の書きつけ）・warden_plate（警備機兵の装甲片）・chimera_hide（つぎはぎの皮）・
  ghost_ink（残響のインク）・lens_shard（観測レンズのかけら）・signal_crystal（信号の結晶）・archive_core_shard（記録核のかけら）
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_forge_things import ForgeThingPainter  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 13階の仕掛け（tools/artgen/make_archive_things.py で生成）"
ARCH = {
    "white_stone": ramp("#6E747A", "#8A9096", "#A6ACB2", "#C0C5CA", "#D6DADE", "#E8EBEE", "#F6F8F9"),
    "joint_dark": ramp("#101317", "#191D22", "#23282E", "#2E343B", "#3A414A", "#48505A", "#58616C"),
    "glow_panel": ramp("#3C6E9A", "#4E86B2", "#649EC8", "#7EB6DA", "#9CCCE8", "#BFE0F4", "#E6F4FF"),
    "dim_panel": ramp("#141A22", "#1C242E", "#26303C", "#323E4C", "#40505E", "#526272", "#667686"),
    "glow_lens": ramp("#0E3A6E", "#14528F", "#1E6CB0", "#2E8AD0", "#4FA8E6", "#86CAF4", "#CCEBFF"),
    "glow_gold": ramp("#7A5410", "#A0721A", "#C89428", "#E8B43C", "#FFD27A", "#FFE6A8", "#FFF6DC"),
    "glow_violet": ramp("#4A2E7A", "#60409A", "#7856B8", "#9470D2", "#B08CE8", "#C9A8FF", "#E8DCFF"),
}


class ArchiveThingPainter(ForgeThingPainter):
    def ramp(self, name):
        return ARCH.get(name) or super().ramp(name)

    def paint_white_stone(self, c):
        """研究都市の白い石：きめの細かい白。溝（grooves）の彫り"""
        tone = self.std(c, "white_stone", base=4.2, noise=0.2, blob=0.3, up=1.0, down=1.1, specks=0.02)
        tone += self.grooves(c)
        return pick(ARCH["white_stone"], tone)

    def paint_joint_dark(self, c):
        tone = self.std(c, "joint_dark", base=3.4, noise=0.2, blob=0.3, up=1.4, down=1.0)
        return pick(ARCH["joint_dark"], tone)

    def panel(self, c, ramp_name, alpha, salt):
        """光の板：文字の行（細い線が途切れながら並ぶ）。縁は明るい。jagged の板は、上のふちが砕けて欠ける"""
        d = c.edge_dist()
        if c.el.tags.get("jagged") and abs(float(c.n[1])) < 0.6:
            cut = int(hsh(c.i, salt) * 3) + (1 if c.i % 3 == 0 else 0)
            if d["top"] < cut:
                return None
            if d["top"] == cut:
                return (*pick(ARCH[ramp_name], 5.8)[:3], 240)
        if min(d.values()) == 0:
            return (*pick(ARCH[ramp_name], 5.6)[:3], 240)
        tone = 3.4 + (self.tex(c, salt + 1) - 0.5) * 0.3
        if c.j % 2 == 1 and 1 <= c.i < c.W - 1 and hsh(c.i // 2, c.j, salt + 2 + self.eid(c)) < 0.7:
            tone = 5.4
        return (*pick(ARCH[ramp_name], tone)[:3], alpha)

    def paint_glow_panel(self, c):
        return self.panel(c, "glow_panel", 190, 801)

    def paint_dim_panel(self, c):
        rgb = self.panel(c, "dim_panel", 170, 811)
        if rgb is None:
            return None
        return (*[max(0, v - 30) for v in rgb[:3]], rgb[3])

    def paint_glow_lens(self, c):
        return pick(ARCH["glow_lens"], 4.8 + self.bevel(c, up=0.8, down=0.4))

    def paint_glow_gold(self, c):
        return pick(ARCH["glow_gold"], 4.6 + self.bevel(c, up=0.8, down=0.4))

    def paint_glow_violet(self, c):
        return pick(ARCH["glow_violet"], 4.8 + self.bevel(c, up=0.8, down=0.4))


# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_fragment(lit):
    name = "record_fragment" if lit else "record_fragment_off"
    mat = "glow_panel" if lit else "dim_panel"
    m = JavaModel(name, tex_w=64, tex_h=64)
    diag = ((8, 8, 8), "y", 45)
    m.box("shard", (4, 4, 7.5), (12, 13, 8.5), mat, rot=diag, glow=lit, tags={"jagged": True})
    m.box("chip", (6.5, 2, 7.6), (9.5, 4.5, 8.4), mat, rot=((8, 3, 8), "y", -45), glow=lit)
    m.box("sliver", (11, 9, 7.7), (12.5, 12, 8.3), mat, rot=((8, 8, 8), "y", 22.5), glow=lit)
    return m


def build_terminal():
    m = JavaModel("reconstruction_terminal", tex_w=64, tex_h=64)
    m.box("base", (1, 0, 1), (15, 2, 15), "white_stone", tags={"grooves": [1.0]})
    m.box("step", (2, 2, 2), (14, 3, 14), "joint_dark")
    m.box("column", (4, 3, 4), (12, 9, 12), "white_stone")
    m.box("cap", (2, 9, 2), (14, 11, 14), "white_stone")
    m.box("desk", (3, 11, 3), (13, 12, 13), "joint_dark")
    m.plane("desk_glow", (3.5, 12.01, 3.5), (12.5, 12.01, 12.5), "glow_panel", facing="up", glow=True)
    # 前の三つの錠の灯（記録の色：概要書の青・管理者の記録の金・備忘録の紫）
    m.plane("lock_plan", (4, 9.5, 14.01), (6, 10.5, 14.01), "glow_lens", facing="south", glow=True)
    m.plane("lock_admin", (7, 9.5, 14.01), (9, 10.5, 14.01), "glow_gold", facing="south", glow=True)
    m.plane("lock_ring", (10, 9.5, 14.01), (12, 10.5, 14.01), "glow_violet", facing="south", glow=True)
    # 後ろの光の画面（真鍮の二本の柱のあいだ）
    m.box("post_w", (2, 12, 12), (3, 16, 13), "brass")
    m.box("post_e", (13, 12, 12), (14, 16, 13), "brass")
    m.box("screen", (3, 12.5, 12.4), (13, 16, 12.6), "glow_panel", glow=True, faces=("north", "south"))
    return m


BLOCKS = [lambda: build_fragment(True), lambda: build_fragment(False), build_terminal]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


# ---------------------------------------------------------------- 持ち物の絵

PAL = {
    # 研究院の書きつけ：古い紙の束に、青い古代の式の行。真鍮の留め具
    "P": "#C9C2A8", "p": "#E8E2CC", "q": "#9C947A", "L": "#3E86AE", "B": "#8C6424", "b": "#CCA04C",
    # 警備機兵の装甲片：白い装甲に青い線。裏の焼け焦げ
    "W": "#D7DDE2", "w": "#F2F5F7", "V": "#A2ABB4", "v": "#7A848E", "K": "#2A2626", "k": "#463E3C", "C": "#4FA8E6",
    # つぎはぎの皮：皮・毛皮・鱗を縫い合わせ、白く抜けた所
    "H": "#4F3940", "h": "#75575E", "F": "#443B31", "f": "#685B4C", "S": "#2F4742", "s": "#49675F", "T": "#101317",
    "X": "#F4F7F9",
    # 残響のインク：小さな硝子の瓶に、青く光るインク。木の栓
    "G": "#5A7C8C", "g": "#90B4C2", "I": "#1E6CB0", "i": "#4FA8E6", "j": "#CCEBFF", "R": "#604026", "r": "#8E603C",
    # 観測レンズのかけら：白い縁の、青いレンズの割れたかけら
    "M": "#BEC6CD", "m": "#EEF1F4", "N": "#14528F", "n": "#2E8AD0", "o": "#86CAF4", "O": "#FFFFFF",
    # 信号の結晶：青い結晶と、信号の弧
    "Q": "#1A4A78", "a": "#2E7ABA", "A": "#68B4E8", "e": "#D6F0FF", "u": "#9CD2F6",
    # 記録核のかけら：青白く光るかけら（中に文字の行）
    "Z": "#2E5A80", "z": "#649EC8", "y": "#BFE0F4", "Y": "#FFFFFF", "t": "#E6F4FF",
}
KIT = IconKit(PAL)
KIT.add("research_paper", """
................
......bBb.......
....qPPBPPPq....
...qPpppppppPq..
...PpLLpLLLpP...
...PppppppppP...
..qPpLpLLLpppP..
..PppppppppppP..
..PpLLLpLLpppP..
.qPpppppppppPq..
.PppLLpLLLpppP..
.PpppppppppppP..
.qPPPPPPPPPPPq..
..qqqqqqqqqqqq..
................
................
""")
KIT.add("warden_plate", """
................
................
....vVVVVVv.....
...vVWWWWWVv....
..vVWwwwwWWVv...
..VWwwwwwwWWV...
..VWCCCCCCCCV...
..VWWwwwwWWWV...
..VWWWwwWWWkK...
..vVWWWWWWkKK...
...vVWWWWkKKv...
....vVVVkKKv....
......vvvv......
................
................
................
""")
KIT.add("chimera_hide", """
................
....hHHH........
...hHHHHHT.fF...
..hHHXXHHTfFFF..
..HHHXHHHTFfFFF.
.hHHHHHHTTTFfFF.
.HHHHHHHTFFFfF..
..TTTTTTTsSSS...
..SsSsSSTSsSs...
...SSsSSTsSSs...
...sSSsSTSsS....
....SsSSTSs.....
.....sSST.......
................
................
................
""")
KIT.add("ghost_ink", """
................
......RrR.......
......RrR.......
.......Gg.......
.......Gg.......
......GggG......
.....GgjiiG.....
....GgjiiIIG....
....GgiiIIIG....
....GiiIIIIG....
....GiIIIIIG....
.....GIIIIG.....
......GGGG.i....
..........iji...
...........i....
................
""")
KIT.add("lens_shard", """
................
.....mMMMM......
...mMMnnnnM.....
..mMnnooonN.....
..MnnoOOoonN....
.mMnoOOooonN....
.MnnoOoooonN....
.MnnooooonnN....
.MNnnoooonNN....
..MNnnnnnNN.....
..MNNNnnN.N.....
...MMNNN.N......
.....MMN........
................
................
................
""")
KIT.add("signal_crystal", """
................
.......e........
......eAa....u..
......AAa..u..u.
.....eAAaQ..u..u
.....AAaaQ..u..u
....eAAaaQQu..u.
....AAaaaQQ..u..
....AaaaaQQ.....
...eAaaaQQQ.....
...AAaaaQQQ.....
...AaaaQQQQ.....
....aaQQQQ......
.....QQQQ.......
................
................
""")
KIT.add("archive_core_shard", """
................
........Z.......
.......ZzZ......
......ZzyzZ.....
.....ZzyYyzZ....
....ZzytYtyzZ...
....ZzyYtYyzZ...
...ZzzytYtyzzZ..
...ZzyyYtYyyzZ..
....ZzytttyzZ...
....ZzzyYyzzZ...
.....ZzzyzzZ....
......ZzzzZ.....
.......ZzZ......
........Z.......
................
""")

ICONS = KIT.names()


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(ArchiveThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        render = "minecraft:translucent" if m.name.startswith("record_fragment") else "minecraft:cutout"
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": render})
        built.append((m, tex))
    # 記録の欠片（光っている・拾われて消えた）
    write_json(os.path.join(base, "blockstates/record_fragment.json"),
               {"variants": {"lit=true": {"model": "amemaru:block/record_fragment"},
                             "lit=false": {"model": "amemaru:block/record_fragment_off"}}})
    write_json(os.path.join(base, "models/item/record_fragment.json"), {"parent": "amemaru:block/record_fragment"})
    # 再構成台（表は南）
    variants = {}
    for f, y in SOUTH_Y.items():
        v = {"model": "amemaru:block/reconstruction_terminal"}
        if y:
            v["y"] = y
        variants["facing=" + f] = v
    write_json(os.path.join(base, "blockstates/reconstruction_terminal.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/reconstruction_terminal.json"), {"parent": "amemaru:block/reconstruction_terminal"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 8, 8), size=(200, 220)) for m, tex in built]
        sheet = Image.new("RGBA", (max(200 * len(tiles), 40 + 38 * len(ICONS)), 300), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((32, 32), Image.NEAREST)
            sheet.alpha_composite(icon, (20 + 38 * k, 240))
        sheet.save(os.path.join(out, "archive_things_check.png"))
        print(os.path.join(out, "archive_things_check.png"))
    print("ok：ブロック", len(built), "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
