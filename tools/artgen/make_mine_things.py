"""11階「灼熱の坑道」の仕掛けのブロック・荷車の絵・持ち物の絵を作る（11月30日【補完】）。

  python3 tools/artgen/make_mine_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only scorch_ore,drill_tip,lava_scale,ember_wing,faded_lamp,blast_stone,magma_core

第3章の色（Phase 0-A 9章：赤橙・真鍮・黒曜石・青い回路）にそろえる。

ブロック（JavaModel の立体のモデル。絵は models/block と同じ名前の textures/block/<名前>.png。表は南向き）：
  track_lever           分かれ道の切り替えの台：黒曜石の台座（上に青い回路の古い線）に、煤けた鉄の箱と真鍮の歯車。
                        鉄の大きなレバーが手前（南）へ倒れている。合図の灯は暗い
  track_lever_switched  （切り替わっている）レバーが向こう（北）へ倒れ、合図の灯が赤橙に光る
溶けた岩：textures/block/molten_rock.png（16×16 を8枚の動く絵。ボスの「溶岩が満ちる」床。blockstates/molten_rock.json）
火の粉の弾：textures/entity/ember_bolt.png（火喰いコウモリ。16×16。右が先）
荷車：textures/entity/ore_cart.png（64×32。バニラのトロッコのモデルの形に合わせた割り付け：壁の外と内・底の上と下）。
  煤けた鉄の板を真鍮の帯で留め、角に鋲。底は黒い鉄の板
持ち物（16×16）：scorch_ore（灼鋼の原石）・drill_tip（掘削の刃先）・lava_scale（溶岩の鱗）・ember_wing（火の粉の翼膜）・
  faded_lamp（消えかけの坑夫の灯）・blast_stone（爆ぜ石のかけら）・magma_core（溶岩の核）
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

CREDIT = "AMEMARU: 11階の仕掛け（tools/artgen/make_mine_things.py で生成）"
MINE = {
    "obsidian": ramp("#08060C", "#120E18", "#1C1624", "#281F32", "#342A42", "#443654", "#584668"),
    "sooty_iron": ramp("#141214", "#1E1B1C", "#2A2626", "#373130", "#463E3C", "#58504C", "#6E6560"),
    "brass": ramp("#4A3010", "#6A4818", "#8C6424", "#B08236", "#CCA04C", "#E2BE6E", "#F4DCA0"),
    "circuit": ramp("#1A4A78", "#22609A", "#2E7ABA", "#4496D4", "#68B4E8", "#9CD2F6", "#D6F0FF"),
    "signal_dim": ramp("#2A1410", "#3A1C14", "#4A2418", "#5A2E1E", "#6C3A26", "#804830", "#94583C"),
    "glow_signal": ramp("#8A2A08", "#B83E0C", "#E25A14", "#F8822A", "#FFAA52", "#FFD08C", "#FFF0D2"),
    "grip": ramp("#2A1008", "#3E180C", "#562212", "#702E18", "#8A3C20", "#A44E2C", "#BE623A"),
}


class MineThingPainter(CastleThingPainter):
    def ramp(self, name):
        return MINE.get(name) or super().ramp(name)

    def paint_obsidian(self, c):
        """黒曜石の台座：紫がかった黒に、ところどころ光る筋。上の面に、青い回路の古い線（角で折れる細い線と、つなぎの点）"""
        tone = self.std(c, "obsidian", base=3.0, noise=0.3, blob=0.4, up=1.0, down=0.8, specks=0.03)
        if c.el.tags.get("circuit") and c.n[1] > 0.6:
            u, v = c.i, c.j
            on = (v == c.H // 2 and 1 <= u <= c.W - 2) or (u == 2 and 2 <= v <= c.H // 2) or (u == c.W - 3 and c.H // 2 <= v <= c.H - 3)
            if on:
                return pick(MINE["circuit"], 4.2 + (0.8 if (u + v) % 3 == 0 else 0.0))
            if (u, v) in ((2, 2), (c.W - 3, c.H - 3)):
                return pick(MINE["circuit"], 5.6)
        return pick(MINE["obsidian"], tone)

    def paint_sooty_iron(self, c):
        """煤けた鉄の板：板の継ぎ目と、角の鋲（rivets）"""
        tone = self.std(c, "sooty_iron", base=3.4, noise=0.3, blob=0.35, up=1.3, down=1.0, specks=0.02)
        if c.el.tags.get("rivets") and (c.i in (1, c.W - 2)) and (c.j in (1, c.H - 2)):
            return pick(MINE["brass"], 4.6)
        if c.el.tags.get("seams") and c.i % 6 == 5:
            tone -= 0.8
        return pick(MINE["sooty_iron"], tone)

    def paint_brass(self, c):
        """真鍮：面取りの光。歯車（gear）は、ふちに歯（1つおきに明るい）と、まん中の軸"""
        tone = 4.0 + self.bevel(c, up=1.4, down=1.0) + (self.tex(c, 81) - 0.5) * 0.5
        if c.el.tags.get("gear") and abs(float(c.n[0])) > 0.6:
            u = (c.i + 0.5) / c.W - 0.5
            v = (c.j + 0.5) / c.H - 0.5
            r = (u * u + v * v) ** 0.5
            if r > 0.5:
                return (0, 0, 0, 0)
            if r < 0.12:
                return pick(MINE["sooty_iron"], 2.4)
            if r > 0.38:
                a = np.arctan2(v, u)
                return pick(MINE["brass"], 5.2 if int((a + np.pi) / (np.pi / 4)) % 2 == 0 else 3.0)
        return pick(MINE["brass"], tone)

    def paint_signal_dim(self, c):
        tone = 3.6 + self.bevel(c, up=1.0, down=0.6)
        return pick(MINE["signal_dim"], tone)

    def paint_glow_signal(self, c):
        tone = 4.8 + self.bevel(c, up=1.0, down=0.4)
        if (c.i + c.j) % 3 == 0:
            tone += 0.6
        return pick(MINE["glow_signal"], tone)

    def paint_grip(self, c):
        """レバーの握り：使いこんだ赤茶の革を巻いた所（斜めの巻き筋）"""
        tone = self.std(c, "grip", base=3.6, noise=0.2, blob=0.2, up=1.0, down=0.8)
        if (c.i + c.j) % 3 == 0:
            tone -= 0.8
        return pick(MINE["grip"], tone)


# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_track_lever(switched=False):
    m = JavaModel("track_lever_switched" if switched else "track_lever", tex_w=64, tex_h=64)
    m.box("plinth", (1, 0, 1), (15, 3, 15), "obsidian", tags={"circuit": True})
    m.box("housing", (4, 3, 5), (12, 8, 11), "sooty_iron", tags={"rivets": True, "seams": True})
    m.box("band", (3.8, 7, 4.8), (12.2, 8, 11.2), "brass")
    m.box("gear_e", (12, 3.5, 6), (12.6, 8.5, 11), "brass", tags={"gear": True}, faces=("east", "west"))
    m.box("gear_w", (3.4, 4, 6.5), (4, 7.5, 10), "brass", tags={"gear": True}, faces=("east", "west"))
    m.box("slot", (7, 8, 6), (9, 8.4, 10), "sooty_iron")
    # レバー：ふだんは手前（南）へ、切り替わると向こう（北）へ倒れる。軸は箱の上のまん中
    angle = -22.5 if switched else 22.5
    rot = ((8, 8, 8), "x", angle)
    m.box("rod", (7.3, 8, 7.3), (8.7, 18, 8.7), "sooty_iron", rot=rot)
    m.box("grip", (7, 15, 7), (9, 19, 9), "grip", rot=rot)
    m.box("cap", (6.8, 19, 6.8), (9.2, 19.6, 9.2), "brass", rot=rot)
    m.box("pivot", (6.5, 8, 7), (9.5, 9.2, 9), "brass")
    # 合図の灯（箱の前の上）
    if switched:
        m.box("signal", (10, 8, 9), (12, 10, 11), "glow_signal", glow=True)
    else:
        m.box("signal", (10, 8, 9), (12, 10, 11), "signal_dim")
    m.box("signal_cap", (9.8, 10, 8.8), (12.2, 10.5, 11.2), "brass")
    return m


BLOCKS = [lambda: build_track_lever(False), lambda: build_track_lever(True)]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}

# ---------------------------------------------------------------- 荷車の絵（バニラのトロッコのモデルの割り付け。64×32）

ORE_CART_IRON = MINE["sooty_iron"]
ORE_CART_BRASS = MINE["brass"]


def ore_cart():
    """壁（16×8×2 の箱。texOffs 0,0）：外の面 (2,2)〜(18,10)・内の面 (20,2)〜(36,10)・上下と横の細い面。
    底（20×16×2 の箱。texOffs 0,10）：上の面 (2,12)〜(22,28)・下の面 (24,12)〜(44,28)・ふち"""
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = im.load()

    def iron(x, y, base, salt):
        t = base + (hsh(x, y, salt) - 0.5) * 0.7
        return pick(ORE_CART_IRON, t)

    # 壁の箱の全部（0..37, 0..10）をまず鉄で
    for y in range(0, 10):
        for x in range(0, 38):
            px[x, y] = iron(x, y, 3.2, 91)
    # 外の面：上と下のふちに真鍮の帯、板の継ぎ目、角の鋲
    for x in range(2, 18):
        px[x, 2] = pick(ORE_CART_BRASS, 4.6 if x % 3 else 5.4)
        px[x, 9] = pick(ORE_CART_BRASS, 3.4)
        for y in range(3, 9):
            if x in (7, 12):
                px[x, y] = pick(ORE_CART_IRON, 1.8)
    for (x, y) in ((3, 4), (16, 4), (3, 7), (16, 7), (9, 5), (10, 5)):
        px[x, y] = pick(ORE_CART_BRASS, 5.2)
    # 内の面：煤で暗く、こすれた跡
    for x in range(20, 36):
        for y in range(2, 10):
            t = 2.2 + (hsh(x, y, 92) - 0.5) * 0.6
            if y == 9 and hsh(x, 0, 93) < 0.5:
                t += 0.8
            px[x, y] = pick(ORE_CART_IRON, t)
        px[x, 2] = pick(ORE_CART_BRASS, 3.6)
    # 上のふち（0..36, 0..2）：真鍮
    for x in range(2, 36):
        for y in range(0, 2):
            px[x, y] = pick(ORE_CART_BRASS, 4.2 + (0.6 if (x + y) % 4 == 0 else 0.0))
    # 底の箱（0..44, 10..28）
    for y in range(10, 28):
        for x in range(0, 46):
            px[x, y] = iron(x, y, 2.6, 94)
    # 底の上（荷の下）：横の板と、ふちの真鍮
    for x in range(2, 22):
        for y in range(12, 28):
            t = 2.4 + (hsh(x, y, 95) - 0.5) * 0.5
            if (y - 12) % 4 == 3:
                t -= 0.8
            px[x, y] = pick(ORE_CART_IRON, t)
    # 底の下：車輪の軸受けの影と、真鍮の鋲
    for x in range(24, 44):
        for y in range(12, 28):
            t = 1.8 + (hsh(x, y, 96) - 0.5) * 0.4
            if x in (27, 40) and 13 <= y <= 26:
                t = 3.6
            px[x, y] = pick(ORE_CART_IRON, t)
    for (x, y) in ((25, 13), (42, 13), (25, 26), (42, 26)):
        px[x, y] = pick(ORE_CART_BRASS, 5.0)
    return im


# ---------------------------------------------------------------- 溶けた岩（ボスの「溶岩が満ちる」床）と、火の粉の弾

def molten_rock(frames=8):
    """溶けた岩（16×16 の絵を8枚、縦に並べた動く絵）：赤橙に光る溶けた面に、黒い冷えた殻のかけらが流れる"""
    im = Image.new("RGBA", (16, 16 * frames), (0, 0, 0, 255))
    px = im.load()
    glow = ramp("#7A1E06", "#A8300A", "#D24A10", "#F06A1C", "#FF9238", "#FFBE6A", "#FFE6B0")
    crust = ramp("#140C0A", "#1E1210", "#2A1A14", "#3A241A", "#4C3020", "#603C26", "#764A2E")
    for f in range(frames):
        t = f / frames
        for y in range(16):
            for x in range(16):
                # ゆっくり流れる2つの波（つなぎ目がないように、16の周期で）
                a = np.sin((x + 16 * t) * np.pi / 8.0) + np.sin((y * 0.5 + x * 0.25 + 16 * t) * np.pi / 8.0)
                b = np.sin((y - 16 * t) * np.pi / 8.0 + x * np.pi / 16.0)
                v = 3.2 + a * 0.8 + b * 0.5 + (hsh(x, y, 140) - 0.5) * 0.6
                cr = hsh((x + int(16 * t)) % 16 // 3, y // 3, 141)
                if cr < 0.22 and (x + y + f) % 5 != 0:
                    px[x, y + 16 * f] = pick(crust, 2.6 + (hsh(x, y, 142) - 0.5))
                else:
                    px[x, y + 16 * f] = pick(glow, v)
    return im


def ember_bolt():
    """火の粉の弾（16×16。右が先）：橙の芯と、うしろへ細くなる火の尾"""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for x in range(0, 16):
        w = max(0, (x - 2) // 4)
        for y in range(8 - w - 1, 8 + w + 1):
            if 0 <= y < 16:
                if x >= 12:
                    c = (255, 236, 180, 255)
                elif x >= 8:
                    c = (255, 170, 80, 255)
                else:
                    c = (226, 90, 20, 120 + x * 15)
                px[x, y] = c
    for (x, y) in ((13, 7), (14, 7), (14, 8), (15, 7)):
        px[x, y] = (255, 250, 230, 255)
    return im


# ---------------------------------------------------------------- 持ち物の絵

PAL = {
    # 灼鋼の原石：黒い岩に、赤橙に光る鋼の筋
    "R": "#2A2224", "r": "#3E3236", "q": "#5A4A4E", "O": "#E2501A", "o": "#FF8A3A", "y": "#FFD27A",
    # 掘削の刃先：真鍮の台に、黒い鋼の刃
    "B": "#8C6424", "b": "#CCA04C", "h": "#F4DCA0", "S": "#2A2E36", "s": "#4E5664", "w": "#A8B4C4",
    # 溶岩の鱗：黒曜石の色の鱗の縁が、赤く光る
    "K": "#140E18", "k": "#2E2238", "m": "#E25A14", "M": "#FFAA52",
    # 火の粉の翼膜：赤茶の膜に、橙の火の粉
    "W": "#4A1C12", "v": "#7A2E1A", "f": "#C0461E", "e": "#FFB458",
    # 消えかけの坑夫の灯：煤けた鉄の籠に、弱い青白い火
    "I": "#1E1B1C", "i": "#463E3C", "l": "#6E6560", "c": "#9CD2F6", "C": "#D6F0FF",
    # 爆ぜ石：灰色の岩に、黄の亀裂
    "G": "#4A4644", "g": "#6E6862", "a": "#94908A", "x": "#FFE070",
    # 溶岩の核：脈打つ赤い核を、黒い殻が包む
    "N": "#1C0A06", "n": "#5A1A0A", "p": "#C8320E", "P": "#FF7A2A", "t": "#FFF0C0",
}
KIT = IconKit(PAL)
KIT.add("scorch_ore", """
................
................
.....RRRRr......
....RrqqrRR.....
...RrOorqqrR....
..RrqoyOrrqrR...
..RrqrOoOqrrR...
..RqrrqrOyorR...
..RrOorqrOorR...
..RroyOrqrrqR...
...RrOorrOorR...
...RRrqrryORR...
....RRRrrrRR....
......RRRR......
................
................
""")
KIT.add("drill_tip", """
................
.......w........
......wsS.......
......wsS.......
.....wssSS......
.....wsSsS......
....wssSsSS.....
....wsSsSsS.....
...wssSsSsSS....
...SSSSSSSSS....
...BbhbbbbbB....
...BbbbbbbbB....
....BbbbbbB.....
.....BBBBB......
......BBB.......
................
""")
KIT.add("lava_scale", """
................
................
......kkkk......
....kkKKKKkk....
...kKKmmmmKKk...
..kKmMKKKKmKk...
..kKmKkkkkKmKk..
..kKmKkMMkKmKk..
..kKmKkMMkKmKk..
..kKmKkkkkKmKk..
...kKmKKKKmKk...
...kKKmmmmKKk...
....kkKKKKkk....
......kkkk......
................
................
""")
KIT.add("ember_wing", """
................
..W.............
..WvW...........
..WvvW..........
..WvfvW.....e...
..WvffvW........
..WvfefvW...e...
..WvffffvW......
..WvfefffvW.e...
..WvvffeffvW....
..WWvvfffffvW...
....WWvvvffffW..
.......WWvvvvW..
...........WW...
................
................
""")
KIT.add("faded_lamp", """
................
.......ll.......
......l..l......
.....IiiiiI.....
....IiIIIIiI....
....Ii.cc.iI....
....I.cCCc.I....
....I.cCCc.I....
....Ii.cc.iI....
....IiIIIIiI....
.....IiiiiI.....
......IiiI......
.....IIIIII.....
................
................
................
""")
KIT.add("blast_stone", """
................
................
.......GGG......
.....GGgggG.....
....GgaxgggG....
...GgagxagggG...
...Ggaaxxgg.G...
..GggaggxggaG...
..GggxxgaxggG...
..GgxgagaaxgG...
...GggaggagG....
...GGggxggGG....
.....GGGGGG.....
................
................
................
""")
KIT.add("magma_core", """
................
................
......NNNN......
....NNnnnnNN....
...NnnppppnnN...
...NnpPPPPpnN...
..NnpPPttPPpnN..
..NnpPtttPPpnN..
..NnpPPttPPpnN..
..NnppPPPPppnN..
...NnnppppnnN...
...NNnnnnnnNN...
....NNNNNNNN....
......NNNN......
................
................
""")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    built = []
    for build in BLOCKS:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(MineThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    variants = {}
    for f, y in SOUTH_Y.items():
        for sw in (False, True):
            v = {"model": "amemaru:block/track_lever" + ("_switched" if sw else "")}
            if y:
                v["y"] = y
            variants["facing=%s,switched=%s" % (f, "true" if sw else "false")] = v
    write_json(os.path.join(base, "blockstates/track_lever.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/track_lever.json"), {"parent": "amemaru:block/track_lever"})
    ore_cart().save(os.path.join(base, "textures/entity/ore_cart.png"))
    ember_bolt().save(os.path.join(base, "textures/entity/ember_bolt.png"))
    molten_rock().save(os.path.join(base, "textures/block/molten_rock.png"))
    write_json(os.path.join(base, "textures/block/molten_rock.png.mcmeta"), {"animation": {"frametime": 4, "interpolate": True}})
    write_json(os.path.join(base, "models/block/molten_rock.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": "amemaru:block/molten_rock"}})
    write_json(os.path.join(base, "blockstates/molten_rock.json"), {"variants": {"": {"model": "amemaru:block/molten_rock"}}})
    for name in KIT.names():
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 8, 8), size=(200, 220)) for m, tex in built]
        sheet = Image.new("RGBA", (200 * len(tiles) + 300, 220), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        cart = ore_cart().resize((256, 128), Image.NEAREST)
        sheet.alpha_composite(cart, (200 * len(tiles) + 20, 6))
        for k, name in enumerate(KIT.names()):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((32, 32), Image.NEAREST)
            sheet.alpha_composite(icon, (200 * len(tiles) + 20 + 38 * k, 150))
        sheet.save(os.path.join(out, "mine_things_check.png"))
        print(os.path.join(out, "mine_things_check.png"))
    print("ok：ブロック", len(built), "持ち物", len(KIT.names()))


if __name__ == "__main__":
    main()
