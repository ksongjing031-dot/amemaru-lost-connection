"""12階「溶岩の工房」の仕掛けのブロック・持ち物の絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_forge_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only coolant_flask,forged_ingot,hammer_pin,molten_drop,mold_shard,spark_ember,hound_fang,coolant_gel,forge_heart_shard,emil_hammer

第3章の色（Phase 0-A 9章：赤橙・真鍮・黒曜石・青い回路）にそろえる。

ブロック（JavaModel の立体のモデル。表は南向き。blockstates は facing で回す）：
  conveyor_belt        運搬帯：黒鉄の枠に、上を流れる黒い帯（textures/block/conveyor_belt_top.png は動く絵。帯の筋が北へ流れる）。
                       ふつうの立方体のモデル（parent cube）。向きは facing（北向きが回さない形）
  coolant_tank_0〜3    冷却材のタンク：黒鉄の台座に、真鍮の帯の太い筒。前の窓から青い冷却材が見える（charges の数だけ高い。光る）
  coolant_valve        冷却の弁：床から立つ太い管に、真鍮の大きな輪のハンドル（表は南）
  forge_bellows        炉のふいご：二枚の木の板を革のひだでつないだ大きなふいご。真鍮の口が炉の方（北）を向く
  forge_anvil          炉の金床：真鍮の帯の木の台に、黒鉄の金床。上に、赤く焼けた鍵の地金（光る）
持ち物（16×16）：coolant_flask（冷却材の瓶）・forged_ingot（鍛鉄の地金）・hammer_pin（槌の留め金）・molten_drop（溶鉄のしずく）・
  mold_shard（鋳型のかけら）・spark_ember（火花の結晶）・hound_fang（番犬の灼牙）・coolant_gel（冷却材のゲル）・
  forge_heart_shard（炉心のかけら）・emil_hammer（エミルの金槌）
"""
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_castle_things import CastleThingPainter  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 12階の仕掛け（tools/artgen/make_forge_things.py で生成）"
FORGE = {
    "black_iron": ramp("#0C0C10", "#15151A", "#1F1F25", "#2A2A31", "#37373F", "#47474F", "#5C5C66"),
    "brass": ramp("#4A3010", "#6A4818", "#8C6424", "#B08236", "#CCA04C", "#E2BE6E", "#F4DCA0"),
    "glass": ramp("#24343E", "#2E4250", "#3A5262", "#486676", "#5A7C8C", "#7096A6", "#90B4C2"),
    "glow_coolant": ramp("#1A5A7A", "#22789E", "#2E96C0", "#46B2DA", "#6CCCEC", "#A0E2F6", "#DAF6FF"),
    "glow_hot": ramp("#6A1404", "#94220A", "#C23A10", "#E2561A", "#F8782A", "#FFA050", "#FFD090"),
    "wood": ramp("#2A1A0E", "#3A2614", "#4C321C", "#604026", "#764E30", "#8E603C", "#A6744A"),
    "leather": ramp("#1E120C", "#2C1A10", "#3C2416", "#4E301C", "#623C24", "#784A2E", "#8E5A38"),
    "pipe": ramp("#1E2226", "#283036", "#343E46", "#424E58", "#52606C", "#667684", "#7E8E9C"),
}


class ForgeThingPainter(CastleThingPainter):
    def ramp(self, name):
        return FORGE.get(name) or super().ramp(name)

    def paint_black_iron(self, c):
        """黒鉄の板：継ぎ目（seams）と、角の真鍮の鋲（rivets）"""
        tone = self.std(c, "black_iron", base=3.4, noise=0.3, blob=0.35, up=1.3, down=1.0, specks=0.02)
        if c.el.tags.get("rivets") and (c.i in (1, c.W - 2)) and (c.j in (1, c.H - 2)):
            return pick(FORGE["brass"], 4.6)
        if c.el.tags.get("seams") and c.i % 6 == 5:
            tone -= 0.8
        return pick(FORGE["black_iron"], tone)

    def paint_brass(self, c):
        """真鍮：面取りの光。輪のハンドル（wheel）は、ふちの輪と十字のスポーク（ほかは透明）"""
        tone = 4.0 + self.bevel(c, up=1.4, down=1.0) + (self.tex(c, 81) - 0.5) * 0.5
        if c.el.tags.get("wheel") and abs(float(c.n[2])) > 0.6:
            u = (c.i + 0.5) / c.W - 0.5
            v = (c.j + 0.5) / c.H - 0.5
            r = (u * u + v * v) ** 0.5
            if r > 0.5:
                return (0, 0, 0, 0)
            if not (r > 0.36 or r < 0.12 or abs(u) < 0.07 or abs(v) < 0.07):
                return (0, 0, 0, 0)
        return pick(FORGE["brass"], tone)

    def paint_glass(self, c):
        """タンクの窓のまわりのくもった硝子"""
        tone = 3.4 + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 82) - 0.5) * 0.4
        if (c.i + c.j) % 7 == 0:
            tone += 1.2
        return pick(FORGE["glass"], tone)

    def paint_glow_coolant(self, c):
        tone = 4.2 + (self.tex(c, 83) - 0.5) * 0.6
        if c.j <= 1:
            tone += 1.0     # 上の面の明るい泡
        if (c.i * 3 + c.j * 5) % 11 == 0:
            tone += 1.2
        return pick(FORGE["glow_coolant"], tone)

    def paint_glow_hot(self, c):
        tone = 4.0 + self.bevel(c, up=1.0, down=0.4) + (self.tex(c, 84) - 0.5) * 0.5
        return pick(FORGE["glow_hot"], tone)

    def paint_wood(self, c):
        tone = self.std(c, "wood", base=3.6, noise=0.3, blob=0.25, up=1.0, down=0.8)
        if c.j % 4 == 0 and abs(float(c.n[1])) < 0.6:
            tone -= 0.7
        return pick(FORGE["wood"], tone)

    def paint_leather(self, c):
        """ふいごの革のひだ（横の折り目）"""
        tone = self.std(c, "leather", base=3.4, noise=0.25, blob=0.25, up=0.9, down=0.8)
        if c.j % 2 == 0:
            tone -= 0.9
        return pick(FORGE["leather"], tone)

    def paint_pipe(self, c):
        tone = self.std(c, "pipe", base=3.6, noise=0.2, blob=0.2, up=1.4, down=1.0)
        if c.el.tags.get("bands") and c.j % 5 == 0:
            return pick(FORGE["brass"], 4.0)
        return pick(FORGE["pipe"], tone)


# ---------------------------------------------------------------- ブロック（表は南 +z）

def build_coolant_tank(charges):
    m = JavaModel("coolant_tank_%d" % charges, tex_w=64, tex_h=64)
    m.box("plinth", (2, 0, 2), (14, 2, 14), "black_iron", tags={"rivets": True})
    m.box("drum", (3, 2, 3), (13, 15, 13), "glass")
    m.box("band_low", (2.8, 3, 2.8), (13.2, 4, 13.2), "brass")
    m.box("band_high", (2.8, 13, 2.8), (13.2, 14, 13.2), "brass")
    m.box("lid", (3.5, 15, 3.5), (12.5, 16, 12.5), "black_iron", tags={"rivets": True})
    m.box("spout", (7, 5, 13), (9, 7, 15), "brass")
    # 前の窓から見える冷却材（残りの数だけ高い。0 なら暗い底だけ）
    if charges > 0:
        top = 4 + 3 * charges
        m.box("coolant", (5, 4, 12.9), (11, top, 13.1), "glow_coolant", glow=True, faces=("south",))
        m.box("coolant_side", (12.9, 4, 5), (13.1, top, 11), "glow_coolant", glow=True, faces=("east",))
        m.box("coolant_side_w", (2.9, 4, 5), (3.1, top, 11), "glow_coolant", glow=True, faces=("west",))
    return m


def build_coolant_valve():
    m = JavaModel("coolant_valve", tex_w=64, tex_h=64)
    m.box("flange", (3, 0, 3), (13, 2, 13), "black_iron", tags={"rivets": True})
    m.box("pipe", (5, 2, 5), (11, 10, 11), "pipe", tags={"bands": True})
    m.box("stem", (7, 6, 10), (9, 8, 13), "pipe")
    m.box("wheel", (2, 1, 13), (14, 13, 14), "brass", tags={"wheel": True}, faces=("north", "south"))
    m.box("hub", (6.5, 5.5, 12.5), (9.5, 8.5, 14.5), "black_iron")
    m.box("gauge", (6, 10, 6), (10, 12, 10), "brass")
    m.box("gauge_glass", (7, 11.6, 7), (9, 12.2, 9), "glow_coolant", glow=True, faces=("up",))
    return m


def build_forge_bellows():
    m = JavaModel("forge_bellows", tex_w=64, tex_h=64)
    m.box("stand", (2, 0, 3), (14, 3, 13), "black_iron", tags={"rivets": True})
    m.box("board_low", (2, 3, 2), (14, 4, 14), "wood")
    m.box("folds", (3, 4, 3), (13, 8, 13), "leather")
    m.box("board_high", (2, 8, 2), (14, 9, 14), "wood")
    m.box("handle", (6, 9, 9), (10, 10, 15), "wood")
    m.box("grip", (5.5, 9.5, 14), (10.5, 11.5, 15.5), "brass")
    # 口（北の炉の方へ）
    m.box("nozzle", (6.5, 4.5, 0), (9.5, 7.5, 3), "brass")
    m.box("nozzle_tip", (7, 5, -0.5), (9, 7, 0.5), "black_iron")
    return m


def build_forge_anvil():
    m = JavaModel("forge_anvil", tex_w=64, tex_h=64)
    m.box("stump", (4, 0, 4), (12, 5, 12), "wood")
    m.box("stump_band", (3.8, 3, 3.8), (12.2, 4, 12.2), "brass")
    m.box("waist", (6, 5, 5), (10, 8, 11), "black_iron")
    m.box("face", (3, 8, 4), (13, 11, 12), "black_iron", tags={"rivets": True})
    m.box("horn", (13, 8.5, 6), (16, 10.5, 10), "black_iron")
    m.box("heel", (1, 9, 5.5), (3, 11, 10.5), "black_iron")
    # 赤く焼けた鍵の地金
    m.box("ingot", (5.5, 11, 6.5), (10.5, 12, 9.5), "glow_hot", glow=True)
    return m


BLOCKS = [lambda: build_coolant_tank(0), lambda: build_coolant_tank(1), lambda: build_coolant_tank(2),
          lambda: build_coolant_tank(3), build_coolant_valve, build_forge_bellows, build_forge_anvil]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}
NORTH_Y = {"north": 0, "east": 90, "south": 180, "west": 270}


# ---------------------------------------------------------------- 運搬帯（立方体の絵：上は動く帯、横は黒鉄の枠）

def belt_top(frames=8):
    """上の面（16×16 を8枚。帯の筋が、1枚ごとに2ピクセルずつ北＝上へ流れる）：黒いゴムの帯に、真鍮の横の留め板"""
    rubber = ramp("#0E0E10", "#16161A", "#1E1E22", "#26262C", "#303036", "#3C3C44", "#4A4A54")
    im = Image.new("RGBA", (16, 16 * frames), (0, 0, 0, 255))
    px = im.load()
    for f in range(frames):
        shift = (f * 2) % 16
        for y in range(16):
            for x in range(16):
                yy = (y + shift) % 16
                if x in (0, 15):
                    px[x, y + 16 * f] = pick(FORGE["black_iron"], 3.6 if y % 4 else 4.6)      # 枠の縁
                    continue
                if x in (1, 14):
                    px[x, y + 16 * f] = pick(FORGE["black_iron"], 2.0)
                    continue
                if yy % 8 == 0:
                    px[x, y + 16 * f] = pick(FORGE["brass"], 4.2 if x % 3 else 5.0)           # 留め板
                elif yy % 8 == 1:
                    px[x, y + 16 * f] = pick(FORGE["brass"], 2.6)
                else:
                    t = 3.0 + (hsh(x, yy, 151) - 0.5) * 0.6
                    if x in (5, 10):
                        t -= 0.6
                    px[x, y + 16 * f] = pick(rubber, t)
            # 流れの向きの矢じるし（まん中に、うすい「へ」の字）
        for k in range(2):
            ay = (6 + k * 8 - shift) % 16
            for d in range(3):
                for (ax, dy) in ((7 - d, d), (8 + d, d)):
                    yy = (ay + dy) % 16
                    px[ax, yy + 16 * f] = pick(FORGE["brass"], 3.2)
    return im


def belt_side():
    """横の面：黒鉄の枠に、歯車の軸の丸と、真鍮の帯。上のふちに、帯の黒い厚み"""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    px = im.load()
    for y in range(16):
        for x in range(16):
            t = 3.2 + (hsh(x, y, 152) - 0.5) * 0.6
            if y <= 1:
                px[x, y] = pick(FORGE["black_iron"], 1.6)
            elif y == 2 or y == 13:
                px[x, y] = pick(FORGE["brass"], 4.4 if x % 4 else 5.2)
            else:
                px[x, y] = pick(FORGE["black_iron"], t)
    for cx in (4, 11):
        for y in range(5, 11):
            for x in range(cx - 2, cx + 3):
                if (x - cx) ** 2 + (y - 8) ** 2 <= 5:
                    px[x, y] = pick(FORGE["brass"], 3.6 if (x + y) % 2 else 4.6)
        px[cx, 8] = pick(FORGE["black_iron"], 1.4)
    return im


def belt_bottom():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = pick(FORGE["black_iron"], 2.4 + (hsh(x, y, 153) - 0.5) * 0.5)
    return im


# ---------------------------------------------------------------- 持ち物の絵

PAL = {
    # 冷却材の瓶：くもった硝子の瓶に、青く光る冷却材。真鍮の栓
    "G": "#3A5262", "g": "#5A7C8C", "c": "#2E96C0", "C": "#6CCCEC", "W": "#DAF6FF", "B": "#8C6424", "b": "#CCA04C",
    # 鍛鉄の地金：黒鉄の延べ棒に、白い光の筋
    "I": "#1F1F25", "i": "#37373F", "j": "#5C5C66", "k": "#8A8A96", "w": "#C8CCD6",
    # 槌の留め金：真鍮の太いピン（とh＝明るい）
    "h": "#F4DCA0", "o": "#6A4818",
    # 溶鉄のしずく：赤橙の芯と黒い滓
    "M": "#B8420C", "m": "#F68A26", "y": "#FFD27A", "S": "#1C100C", "s": "#42281C",
    # 鋳型のかけら：鋳鉄の灰に、逆さの模様
    "K": "#1B1F24", "q": "#30363E", "Q": "#4D555F", "r": "#626B76",
    # 火花の結晶：黄色く光る小さな結晶
    "F": "#D08E1C", "f": "#FFD050", "e": "#FFF2B8",
    # 番犬の灼牙：赤く焼けた鋼の牙
    "R": "#94220A", "t": "#E2561A", "T": "#FFA050", "u": "#2A2A31",
    # 冷却材のゲル：青いゲルの丸いかたまり
    "L": "#22789E", "l": "#46B2DA", "v": "#A0E2F6",
    # 炉心のかけら：金色に脈打つかけら
    "A": "#8A5208", "a": "#E09A18", "x": "#FFD860", "X": "#FFFAE0",
    # エミルの金槌：使いこんだ木の柄と、小さな鉄の頭（柄に細い線＝名前）
    "D": "#4C321C", "d": "#8E603C", "n": "#C8A070", "N": "#B0B8C0", "p": "#6E767E",
}
KIT = IconKit(PAL)
KIT.add("coolant_flask", """
................
......bBBb......
......BbbB......
.......GG.......
.......gG.......
......GggG......
.....GgWccG.....
....GgWCCccG....
....GgCCCccG....
....GcCCCccG....
....GccCccccG...
.....GcccccG....
......GGGGG.....
................
................
................
""")
KIT.add("forged_ingot", """
................
................
................
................
.....iiiiiiiI...
....ijjkkwjjiI..
...ijkwwkjjjiI..
..ijjkkjjjjjiII.
..IiiiiiiiiiiIII
..IIIIIIIIIIIIII
...IIIIIIIIIIII.
................
................
................
................
................
""")
KIT.add("hammer_pin", """
................
................
...........obo..
..........obhbo.
.........obhbo..
........obhbo...
.......obhbo....
......obhbo.....
.....obhbo......
....obhbo.......
...obhbo........
..obhbo.........
..ooboo.........
...oo...........
................
................
""")
KIT.add("molten_drop", """
................
.......MM.......
......MmmM......
......Mmym......
.....MmyymM.....
....MmmyymmM....
....MmyyymmM....
...MmmyyymmsM...
...MmmmyymsSM...
...MsmmmmmsSM...
....MSsmmsSSM...
....SSMmmMSS....
.....SSSSSS.....
................
................
................
""")
KIT.add("mold_shard", """
................
................
..KKKK..........
..KqqQKK........
..KqQrqQKK......
..KqQKKrqQKK....
..KqrKqKqrQqK...
...KqQKqKrqQK...
...KqqrKKqQqK...
....KqQqqQqqK...
....KKqQqrQK....
......KKqQKK....
........KKK.....
................
................
................
""")
KIT.add("spark_ember", """
................
.......e........
.......f........
...e..FfF..e....
....FFfefFF.....
.....FfeefF.....
...eFfeXefF.....
.....FfeefF.....
....FFfefFF.....
...e..FfF..e....
.......f........
.......e........
................
................
................
................
""")
KIT.add("hound_fang", """
................
................
..uuuuuu........
..uRRRRuu.......
...utTTRRu......
....utTTRRu.....
.....utTTRu.....
......utTRRu....
.......utTRu....
........utRu....
.........utRu...
..........utu...
...........uu...
................
................
................
""")
KIT.add("coolant_gel", """
................
................
................
......LLLL......
....LLllllLL....
...LlllvvllLL...
...LllvvvlllL...
..LllvvllllllL..
..LlllllllllLL..
..LLlllllllLL...
...LLLllllLL....
.....LLLLLL.....
................
................
................
................
""")
KIT.add("forge_heart_shard", """
................
................
.......AA.......
......AaaA......
.....AaxxaA.....
....AaxXXxaA....
...AaxXXXxxaA...
...AaxxXxxaaA...
....AaxxxaaA....
.....AaxaaA.....
......AaaA......
.......AA.......
................
................
................
................
""")
KIT.add("emil_hammer", """
................
................
.........pNNp...
........pNNNNp..
.......pNNNNp...
........pNdp....
.......Ddd......
......Ddnd......
.....Ddnd.......
....Ddnd........
...Ddnd.........
..Dddd..........
..DDd...........
................
................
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
        tex = m.paint(ForgeThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    # 冷却材のタンク（残りの数）
    write_json(os.path.join(base, "blockstates/coolant_tank.json"),
               {"variants": {"charges=%d" % k: {"model": "amemaru:block/coolant_tank_%d" % k} for k in range(4)}})
    write_json(os.path.join(base, "models/item/coolant_tank.json"), {"parent": "amemaru:block/coolant_tank_3"})
    # 向きのあるもの（表は南）
    for name in ("coolant_valve", "forge_bellows", "forge_anvil"):
        variants = {}
        for f, y in SOUTH_Y.items():
            v = {"model": "amemaru:block/" + name}
            if y:
                v["y"] = y
            variants["facing=" + f] = v
        write_json(os.path.join(base, "blockstates", name + ".json"), {"variants": variants})
        write_json(os.path.join(base, "models/item", name + ".json"), {"parent": "amemaru:block/" + name})
    # 運搬帯（北向きが回さない形。帯の筋は北へ流れる）
    belt_top().save(os.path.join(base, "textures/block/conveyor_belt_top.png"))
    write_json(os.path.join(base, "textures/block/conveyor_belt_top.png.mcmeta"), {"animation": {"frametime": 2}})
    belt_side().save(os.path.join(base, "textures/block/conveyor_belt_side.png"))
    belt_bottom().save(os.path.join(base, "textures/block/conveyor_belt_bottom.png"))
    write_json(os.path.join(base, "models/block/conveyor_belt.json"),
               {"parent": "minecraft:block/cube",
                "textures": {"particle": "amemaru:block/conveyor_belt_side", "up": "amemaru:block/conveyor_belt_top",
                             "down": "amemaru:block/conveyor_belt_bottom", "north": "amemaru:block/conveyor_belt_side",
                             "south": "amemaru:block/conveyor_belt_side", "east": "amemaru:block/conveyor_belt_side",
                             "west": "amemaru:block/conveyor_belt_side"}})
    variants = {}
    for f, y in NORTH_Y.items():
        v = {"model": "amemaru:block/conveyor_belt"}
        if y:
            v["y"] = y
        variants["facing=" + f] = v
    write_json(os.path.join(base, "blockstates/conveyor_belt.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/conveyor_belt.json"), {"parent": "amemaru:block/conveyor_belt"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 8, 8), size=(200, 220)) for m, tex in built]
        sheet = Image.new("RGBA", (200 * len(tiles), 300), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        top = belt_top().resize((64, 512), Image.NEAREST).crop((0, 0, 64, 64))
        sheet.alpha_composite(top, (10, 228))
        sheet.alpha_composite(belt_side().resize((64, 64), Image.NEAREST), (84, 228))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((32, 32), Image.NEAREST)
            sheet.alpha_composite(icon, (170 + 38 * k, 240))
        sheet.save(os.path.join(out, "forge_things_check.png"))
        print(os.path.join(out, "forge_things_check.png"))
    print("ok：ブロック", len(built) + 1, "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
