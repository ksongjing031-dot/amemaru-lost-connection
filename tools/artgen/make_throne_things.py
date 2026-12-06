"""10階「忘却の玉座」の仕掛けのブロックと、持ち物の絵を作る（11月30日【補完】）。

  python3 tools/artgen/make_throne_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only aurora_ice,attendant_cord,bud_petal,memory_shard,crown_shard,warmth_lantern,izelna_drop

ブロック（JavaModel の立体のモデル。絵は models/block と同じ名前の textures/block/<名前>.png。表は南向き）：
  memory_lamp        記憶の灯（消えている）：白い石の台と細い柱の上に、霜のかかった氷の灯籠。中の芯は暗い
  memory_lamp_lit    （ともっている）灯籠の中の芯が、白く光る（まわりの氷の格子も明るい）
  warmth_brazier     温もりの灯の台：黒い石の台の上の、浅い鉢。中で橙の熾火が光る。ふちに銀の輪
  throne_seat        氷の玉座の座：氷の座面に、紫のびろうどの座布団と銀のふち
  null_relay         通信の装置：黒い金属の台に、白いノイズの画面（光る）と、細い受け手の柱
状態のアイコン（18×18）：mob_effect/lost_oblivion  忘却：横顔の頭の影が、うしろから白くほどけて散っていく
持ち物（16×16）：aurora_ice・attendant_cord・bud_petal・memory_shard・crown_shard・warmth_lantern・izelna_drop（ユニークの首飾り。
  体に着けたときのモデルは tools/artgen/make_izelna_drop.py）
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from make_castle_things import CASTLE, CastleThingPainter, icon_from  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 10階の仕掛け（tools/artgen/make_throne_things.py で生成）"
THRONE10 = {
    "pale_stone": ramp("#6C7078", "#868A92", "#A0A4AC", "#B9BDC4", "#D0D3D9", "#E4E6EA", "#F6F7F9"),
    "lamp_ice": ramp("#46709A", "#5E8AB2", "#7CA6CA", "#9CC2DE", "#BEDBEE", "#DDEEF8", "#FFFFFF"),
    "lamp_core_dim": ramp("#2A3446", "#364256", "#445268", "#54627A", "#66748C", "#7A889E", "#909CB2"),
    "glow_lamp": ramp("#8C9CB8", "#A6B4CC", "#C0CCDE", "#D8E2EE", "#EAF0F8", "#F6F9FC", "#FFFFFF"),
    "black_stone": ramp("#0E0C10", "#18151A", "#221E26", "#2E2832", "#3A3440", "#48414E", "#58505E"),
    "glow_ember": ramp("#7A2A08", "#A8400C", "#D25E14", "#F08A2A", "#FFB458", "#FFD898", "#FFF4DC"),
    "velvet": ramp("#1E1234", "#2C1A4A", "#3C2462", "#4E307C", "#623E96", "#7A52B0", "#9670C8"),
    "relay_metal": ramp("#0C0E12", "#15181E", "#1F232A", "#2A2F38", "#363C47", "#454C58", "#58606C"),
    "glow_screen": ramp("#8C94A4", "#A6AEBC", "#C0C6D2", "#D8DCE4", "#EAECF2", "#F6F7FA", "#FFFFFF"),
}


class ThroneThingPainter(CastleThingPainter):
    def ramp(self, name):
        return THRONE10.get(name) or super().ramp(name)

    def paint_pale_stone(self, c):
        tone = self.std(c, "pale_stone", base=4.2, noise=0.2, blob=0.3, up=1.1, down=1.0, specks=0.02)
        tone += self.grooves(c)
        return pick(THRONE10["pale_stone"], tone)

    def paint_lamp_ice(self, c):
        """灯籠の氷：霜の格子（縦と横の細い明るい線）"""
        tone = 3.8 + self.bevel(c, up=1.2, down=0.8) + (self.tex(c, 401) - 0.5) * 0.5
        if c.i % 3 == 0 or c.j % 3 == 0:
            tone += 0.9
        if c.el.tags.get("lit"):
            tone += 0.8
        rgb = pick(THRONE10["lamp_ice"], tone)
        return (*rgb[:3], 210)

    def paint_lamp_core_dim(self, c):
        return pick(THRONE10["lamp_core_dim"], 3.6 + (self.tex(c, 402) - 0.5) * 0.6)

    def paint_glow_lamp(self, c):
        tone = 5.0 + (self.tex(c, 403) - 0.5) * 0.4
        return pick(THRONE10["glow_lamp"], tone)

    def paint_black_stone(self, c):
        tone = self.std(c, "black_stone", base=3.4, noise=0.25, blob=0.3, up=1.2, down=1.0, specks=0.03)
        return pick(THRONE10["black_stone"], tone)

    def paint_glow_ember(self, c):
        tone = 4.0 + (hsh(c.i, c.j, 404 + self.eid(c)) - 0.5) * 1.6
        return pick(THRONE10["glow_ember"], tone)

    def paint_velvet(self, c):
        tone = self.std(c, "velvet", base=3.8, noise=0.2, blob=0.2, up=1.2, down=1.0)
        if (c.i + c.j) % 5 == 0:
            tone += 0.5
        return pick(THRONE10["velvet"], tone)

    def paint_relay_metal(self, c):
        tone = self.std(c, "relay_metal", base=3.4, noise=0.2, blob=0.2, up=1.3, down=1.0)
        if c.el.tags.get("rivets") and c.i % 4 == 1 and c.j % 4 == 1:
            tone += 1.4
        return pick(THRONE10["relay_metal"], tone)

    def paint_glow_screen(self, c):
        """白いノイズの画面（白き声の名残）"""
        n = hsh(c.i, c.j, 405)
        tone = 4.2 + (n - 0.5) * 2.2
        if c.j % 2 == 0:
            tone -= 0.4
        return pick(THRONE10["glow_screen"], tone)


def box(m, name, frm, to, mat, **kw):
    return m.box(name, frm, to, mat, **kw)


def build_memory_lamp(lit):
    m = JavaModel("memory_lamp_lit" if lit else "memory_lamp", 64, 64)
    box(m, "base", (3, 0, 3), (13, 2, 13), "pale_stone", tags={"grooves": [1.0]})
    box(m, "column", (6, 2, 6), (10, 7, 10), "pale_stone")
    box(m, "cap", (5, 7, 5), (11, 8, 11), "pale_stone")
    box(m, "lantern", (5, 8, 5), (11, 15, 11), "lamp_ice", tags={"lit": lit})
    box(m, "core", (6.5, 9, 6.5), (9.5, 14, 9.5), "glow_lamp" if lit else "lamp_core_dim", glow=lit)
    box(m, "roof", (4.5, 15, 4.5), (11.5, 16, 11.5), "frost_silver")
    return m


def build_warmth_brazier():
    m = JavaModel("warmth_brazier", 64, 64)
    box(m, "foot", (4, 0, 4), (12, 2, 12), "black_stone")
    box(m, "stem", (6, 2, 6), (10, 6, 10), "black_stone")
    box(m, "bowl", (2, 6, 2), (14, 10, 14), "black_stone")
    box(m, "rim", (1.6, 9.6, 1.6), (14.4, 10.4, 14.4), "frost_silver")
    box(m, "embers", (3, 10, 3), (13, 11, 13), "glow_ember", glow=True)
    box(m, "coal_a", (4, 11, 5), (7, 12.5, 8), "glow_ember", glow=True)
    box(m, "coal_b", (8.5, 11, 7.5), (11.5, 13, 10.5), "glow_ember", glow=True)
    return m


def build_throne_seat():
    m = JavaModel("throne_seat", 64, 64)
    box(m, "seat", (0, 0, 0), (16, 5, 16), "lamp_ice")
    box(m, "trim", (0, 5, 0), (16, 5.8, 16), "frost_silver")
    box(m, "cushion", (1.5, 5.8, 1.5), (14.5, 8, 14.5), "velvet")
    box(m, "tassel_l", (1, 3, 15), (2.5, 5, 16.4), "velvet")
    box(m, "tassel_r", (13.5, 3, 15), (15, 5, 16.4), "velvet")
    return m


def build_null_relay():
    m = JavaModel("null_relay", 64, 64)
    box(m, "base", (2, 0, 3), (14, 3, 13), "relay_metal", tags={"rivets": True})
    box(m, "body", (3, 3, 5), (13, 12, 11), "relay_metal", tags={"rivets": True})
    box(m, "screen", (4, 5, 4.6), (12, 11, 5), "glow_screen", glow=True)
    box(m, "mast", (7.5, 12, 7.5), (8.5, 16, 8.5), "frost_silver")
    box(m, "mast_tip", (7, 15, 7), (9, 16, 9), "glow_screen", glow=True)
    return m


BLOCKS = [lambda: build_memory_lamp(False), lambda: build_memory_lamp(True), build_warmth_brazier, build_throne_seat, build_null_relay]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}

ICONS = {
    # オーロラの霜氷：青白い氷のかけらの中に、緑と紫の光の帯
    "aurora_ice": (["................",
                    "......oo........",
                    ".....oWWo.......",
                    "....oWHgWo......",
                    "...oWHggvWo.....",
                    "...oHggvvHWo....",
                    "..oHgggvvvHWo...",
                    "..oHggvvvHHHo...",
                    ".oHHgvvvHHHHbo..",
                    ".oHHHvvHHHHbbo..",
                    "..oHHHHHHHbbo...",
                    "...ooHHHHbbo....",
                    ".....ooobbo.....",
                    "........oo......",
                    "................",
                    "................"],
                   {"o": "#3E5E86", "W": "#F2FAFF", "H": "#A8CCE8", "b": "#6E96BE", "g": "#7EECC2", "v": "#B89CF0"}),
    # 侍従の銀紐：銀の飾り紐の結び目と、垂れた房
    "attendant_cord": (["................",
                        "................",
                        "..ss........ss..",
                        "...ss......ss...",
                        "....ssS..Sss....",
                        ".....sSSSSs.....",
                        "......SWWS......",
                        ".....sSWWSs.....",
                        "....ss.SS.ss....",
                        "...ss..SS..ss...",
                        "..s....SS....s..",
                        ".......pp.......",
                        "......pPPp......",
                        "......pPPp......",
                        ".......pp.......",
                        "................"],
                       {"s": "#8C9AAE", "S": "#CFD8E4", "W": "#FFFFFF", "p": "#5C3E96", "P": "#9272CA"}),
    # 氷華の花びら：透きとおる水色の花びら一枚と、まん中の筋
    "bud_petal": (["................",
                   ".......oo.......",
                   "......oWWo......",
                   ".....oWHHWo.....",
                   ".....oHHHHo.....",
                   "....oHHWHHHo....",
                   "....oHHWHHHo....",
                   "....oHHWHHbo....",
                   "....oHHWHHbo....",
                   ".....oHWHbo.....",
                   ".....oHWHbo.....",
                   "......oWbo......",
                   "......ogo.......",
                   ".......g........",
                   ".......g........",
                   "................"],
                  {"o": "#4C7EA2", "W": "#FFFFFF", "H": "#BEE0F0", "b": "#80B0D0", "g": "#4E948E"}),
    # 記憶の欠片：白く光る、細長いかけら（中に淡い紫）
    "memory_shard": (["................",
                      "..........oo....",
                      ".........oWo....",
                      "........oWHo....",
                      ".......oWHvo....",
                      "......oWHvo.....",
                      ".....oWHvHo.....",
                      "....oWHvHo......",
                      "...oWHvHo.......",
                      "...oHvHo........",
                      "..oHHHo.........",
                      "..oHHo..........",
                      "..ooo...........",
                      "................",
                      "................",
                      "................"],
                     {"o": "#7A88A6", "W": "#FFFFFF", "H": "#E0E8F4", "v": "#C6B4EA"}),
    # 冠のかけら：紫の結晶のかけらと、中の小さな人影
    "crown_shard": (["................",
                     "........o.......",
                     ".......oWo......",
                     "......oWHHo.....",
                     ".....oWHHHHo....",
                     "....oWHHkHHHo...",
                     "....oHHkkkHHo...",
                     "....oHHHkHHHo...",
                     "....oHHkHkHHo...",
                     ".....oHHHHHo....",
                     ".....ooHHHoo....",
                     ".......ooo......",
                     "......ssss......",
                     ".....sSSSSs.....",
                     "................",
                     "................"],
                    {"o": "#6E5AA8", "W": "#FFFFFF", "H": "#C6B4EA", "k": "#3C2C52", "s": "#8C9AAE", "S": "#CFD8E4"}),
    # 温もりの灯：黒い鉄の手提げ灯籠の中に、橙の火
    "warmth_lantern": (["................",
                        ".......ii.......",
                        "......i..i......",
                        ".......ii.......",
                        ".....iiiiii.....",
                        "....iiIIIIii....",
                        "....iYoOOYYi....",
                        "....iYOFFOYi....",
                        "....iYOFFOYi....",
                        "....iYoOOoYi....",
                        "....iiIIIIii....",
                        ".....iiiiii.....",
                        "................",
                        "................",
                        "................",
                        "................"],
                       {"i": "#272B32", "I": "#58606C", "Y": "#F08A2A", "o": "#D25E14", "O": "#FFB458", "F": "#FFF4DC"}),
    # イゼルナの雫：銀の鎖の先の、涙の形の氷（中に小さなオーロラ）
    "izelna_drop": (["................",
                     "..s..........s..",
                     "...s........s...",
                     "....s......s....",
                     ".....s....s.....",
                     "......ssss......",
                     ".......SS.......",
                     ".......oo.......",
                     "......oWHo......",
                     ".....oWHgHo.....",
                     ".....oHgvHo.....",
                     "....oHHvgHHo....",
                     "....oHgvvgHo....",
                     ".....oHHHHo.....",
                     "......oooo......",
                     "................"],
                    {"s": "#8C9AAE", "S": "#E6EDF4", "o": "#5A8EBA", "W": "#FFFFFF", "H": "#BEDDF4", "g": "#7EECC2", "v": "#B89CF0"}),
}


def effect_lost_oblivion():
    """忘却：横顔の頭の影が、うしろから白くほどけていく（かけらが右上へ散る）"""
    from make_phase2_art import Canvas, hexc
    c = Canvas(18, 18)
    head = hexc("A8B4C6")
    white = hexc("F4F6FA")
    c.ellipse(3, 3, 13, 13, fill=head)
    c.poly([(4, 10), (3, 13), (6, 15), (9, 15), (11, 12)], head)
    # 鼻と口のくぼみ（左向きの横顔）
    c.px(3, 8, hexc("8C98AC"))
    c.px(2, 9, head)
    # うしろ半分が白くかすむ
    c.ellipse(8, 4, 13, 12, fill=white)
    c.rect(9, 6, 12, 10, white)
    # ほどけて散る、白いかけら
    for x, y in ((14, 4), (15, 7), (14, 10), (16, 2), (16, 11), (13, 2)):
        c.px(x, y, white)
    c.px(15, 5, hexc("C6B4EA"))
    c.px(15, 9, hexc("96F0CE"))
    c.outline_alpha()
    return c.img


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(ThroneThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    write_json(os.path.join(base, "blockstates/memory_lamp.json"), {"variants": {
        "lit=false": {"model": "amemaru:block/memory_lamp"}, "lit=true": {"model": "amemaru:block/memory_lamp_lit"}}})
    write_json(os.path.join(base, "blockstates/warmth_brazier.json"), {"variants": {"": {"model": "amemaru:block/warmth_brazier"}}})
    for name in ("throne_seat", "null_relay"):
        variants = {}
        for f, y in SOUTH_Y.items():
            v = {"model": "amemaru:block/" + name}
            if y:
                v["y"] = y
            variants["facing=" + f] = v
        write_json(os.path.join(base, "blockstates", name + ".json"), {"variants": variants})
    for name in ("memory_lamp", "warmth_brazier", "throne_seat", "null_relay"):
        write_json(os.path.join(base, "models/item", name + ".json"), {"parent": "amemaru:block/" + name})
    for name, (rows, pal) in ICONS.items():
        icon_from(rows, pal).save(os.path.join(base, "textures/item", name + ".png"))
    effect_lost_oblivion().save(os.path.join(base, "textures/mob_effect/lost_oblivion.png"))
    if out:
        check(base, built, out)
    print("ok：ブロック", len(built), "持ち物", len(ICONS))


def check(base, built, out):
    from render import render_many
    os.makedirs(out, exist_ok=True)
    tiles = []
    for m, tex in built:
        tiles.append(render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 7, 8), size=(200, 200)))
    sheet = Image.new("RGBA", (200 * len(tiles), 200), (44, 52, 64, 255))
    for k, im in enumerate(tiles):
        sheet.alpha_composite(im, (200 * k, 0))
    sheet.save(os.path.join(out, "throne_blocks_check.png"))
    icons = Image.new("RGBA", (40 * len(ICONS), 40), (60, 64, 72, 255))
    for k, name in enumerate(ICONS):
        im = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((32, 32), Image.NEAREST)
        icons.alpha_composite(im, (40 * k + 4, 4))
    icons.save(os.path.join(out, "throne_icons_check.png"))


if __name__ == "__main__":
    main()
