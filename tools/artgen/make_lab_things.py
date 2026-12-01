"""14階「封印された実験区画」の仕掛けのブロック・持ち物・状態のアイコンの絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_lab_things.py [リポジトリ] [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only subject_tag,bulkhead_plate,sync_thread,alarm_lens,lacuna_dust,sync_coil,chorus_core_shard

この階の色（Phase 0-A 9章の14階：実験棟の白い壁・赤い警報灯・黄と黒の縞の非常隔壁・青い同期の光・ロストの白）にそろえる。

ブロック（JavaModel の立体のモデル。表は南向き。blockstates は facing で回す）：
  seal_console    封印盤：白い台の上の、斜めの黒い盤面と、大きな引き手。mode=0 静か（青い灯・引き手は上）・mode=1 構え（橙の灯・
                  引き手は下・盤面が橙に光る）・mode=2 解けた（緑の灯）。seal_console_0・_1・_2 の3つのモデル
  record_console  記録の端末：白い卓の上の、ひびの入った画面（白いノイズの文字がまたたく）と、黒い鍵盤
  lacuna_vent     ロストの発生地点：白い粉の積もった床の石。まん中の丸い口から、白い光
持ち物（16×16）：subject_tag（被験者の名札）・bulkhead_plate（隔壁の鋼板）・sync_thread（同期の糸）・alarm_lens（警報灯のレンズ）・
  lacuna_dust（欠落の粉）・sync_coil（同期回路の線）・chorus_core_shard（同期核のかけら）
状態のアイコン（18×18）：mob_effect/lost_disorder（乱れ：入れ替わった三つの欄と、横切るノイズ）
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from javamodel import JavaModel  # noqa: E402
from make_archive_things import ArchiveThingPainter  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from materials import hsh, pick, ramp  # noqa: E402

CREDIT = "AMEMARU: 14階の仕掛け（tools/artgen/make_lab_things.py で生成）"
LABT = {
    "lab_white": ramp("#727880", "#8E949C", "#AAB0B7", "#C4C9CF", "#D9DDE1", "#EAEDF0", "#F7F9FA"),
    "hazard_yellow": ramp("#5A4206", "#7C5C0A", "#A07A10", "#C49A18", "#E0B826", "#F2D046", "#FFE88A"),
    "hazard_black": ramp("#0A0A0C", "#121216", "#1A1A20", "#24242C", "#2E2E38", "#3A3A46", "#484856"),
    "glow_orange": ramp("#6A2A06", "#8C3C0A", "#B05210", "#D26C1A", "#EC8A2C", "#FAA858", "#FFD2A0"),
    "glow_green": ramp("#0E4A1E", "#16642A", "#208038", "#2E9C4A", "#46BA62", "#78D88E", "#C0F4CC"),
    "glow_white": ramp("#B8C0CA", "#C8D0D8", "#D6DCE2", "#E2E7EC", "#EDF0F3", "#F6F8FA", "#FFFFFF"),
    "powder": ramp("#B4BCC6", "#C4CBD3", "#D2D8DE", "#DEE3E8", "#E9EDF1", "#F3F6F8", "#FFFFFF"),
}


class LabThingPainter(ArchiveThingPainter):
    def ramp(self, name):
        return LABT.get(name) or super().ramp(name)

    def paint_lab_white(self, c):
        """実験棟の白い板：細い継ぎ目（4ピクセルごと）"""
        tone = self.std(c, "lab_white", base=4.4, noise=0.2, blob=0.25, up=1.0, down=1.1, specks=0.02)
        if c.el.tags.get("panel") and abs(float(c.n[1])) < 0.6 and c.i % 4 == 3:
            tone -= 1.0
        return pick(LABT["lab_white"], tone)

    def paint_hazard(self, c):
        u = int((c.p[0] + c.p[1] + c.p[2]) // 1.5)
        tone = 4.0 + (self.tex(c, 901) - 0.5) * 0.4 + self.bevel(c, up=0.8, down=0.8)
        return pick(LABT["hazard_yellow"], tone) if u % 2 == 0 else pick(LABT["hazard_black"], tone - 0.6)

    def lamp(self, c, name):
        return pick(LABT[name] if name in LABT else self.ramp(name), 4.8 + self.bevel(c, up=0.8, down=0.4))

    def paint_glow_orange(self, c):
        return self.lamp(c, "glow_orange")

    def paint_glow_green(self, c):
        return self.lamp(c, "glow_green")

    def paint_glow_white(self, c):
        """白いノイズの文字（行のように途切れながら並ぶ。ところどころ明るい）"""
        tone = 3.6 + (self.tex(c, 902) - 0.5) * 0.6
        if c.j % 2 == 1 and hsh(c.i // 2, c.j, 903 + self.eid(c)) < 0.6:
            tone = 5.6
        return pick(LABT["glow_white"], tone)

    def paint_orange_panel(self, c):
        return self.panel_of(c, "glow_orange", 921)

    def paint_green_panel(self, c):
        return self.panel_of(c, "glow_green", 931)

    def panel_of(self, c, name, salt):
        d = c.edge_dist()
        if min(d.values()) == 0:
            return pick(LABT[name], 5.6)
        tone = 3.4 + (self.tex(c, salt) - 0.5) * 0.3
        if c.j % 2 == 1 and 1 <= c.i < c.W - 1 and hsh(c.i // 2, c.j, salt + 2 + self.eid(c)) < 0.7:
            tone = 5.4
        return pick(LABT[name], tone)

    def paint_powder(self, c):
        """白い粉：やわらかな白に、灰のざらつき"""
        tone = 4.8 + (self.tex(c, 904) - 0.5) * 0.9 + self.bevel(c, up=0.3, down=0.6)
        if self.tex(c, 905) < 0.06:
            tone -= 1.4
        return pick(LABT["powder"], tone)

    def paint_vent_mouth(self, c):
        """丸い口：まん中ほど白く光る"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = ((c.i - cx) ** 2 + (c.j - cy) ** 2) ** 0.5 / max(1.0, min(c.W, c.H) / 2.0)
        return pick(LABT["glow_white"], 6.0 - r * 2.6 + (self.tex(c, 906) - 0.5) * 0.4)


# ---------------------------------------------------------------- ブロック（表は南 +z）

PANEL = {0: "glow_panel", 1: "orange_panel", 2: "green_panel"}
LAMP = {0: "glow_lens", 1: "glow_orange", 2: "glow_green"}


def build_console(mode):
    m = JavaModel("seal_console_%d" % mode, tex_w=64, tex_h=64)
    m.box("base", (1, 0, 1), (15, 2, 15), "lab_white", tags={"panel": True})
    m.box("stripe", (1, 2, 1), (15, 3, 15), "hazard")
    m.box("column", (4, 3, 5), (12, 10, 12), "joint_dark")
    m.box("desk", (2, 10, 3), (14, 12, 14), "lab_white")
    # 斜めの盤面（南へ傾く）
    m.box("face", (3, 11.5, 4), (13, 12.5, 13), PANEL[mode], rot=((8, 12, 8.5), "x", -22.5), glow=True)
    # 錠の灯（前に三つ）
    for k, x in enumerate((4, 7, 10)):
        m.plane("lamp_%d" % k, (x, 10.6, 14.01), (x + 2, 11.6, 14.01), LAMP[mode], facing="south", glow=True)
    # 引き手（静かなときは上、構え・解けたときは下に倒れる）
    if mode == 0:
        m.box("lever_rod", (7.5, 12, 11), (8.5, 16, 12), "joint_dark")
        m.box("lever_grip", (6.5, 15, 10.5), (9.5, 16, 12.5), "hazard")
    else:
        m.box("lever_rod", (7.5, 12, 11), (8.5, 13, 15), "joint_dark")
        m.box("lever_grip", (6.5, 12, 14), (9.5, 13.5, 16), "hazard")
    return m


def build_record_console():
    m = JavaModel("record_console", tex_w=64, tex_h=64)
    m.box("base", (1, 0, 2), (15, 9, 14), "lab_white", tags={"panel": True})
    m.box("top", (0.5, 9, 1.5), (15.5, 10, 14.5), "joint_dark")
    m.box("keys", (3, 10, 9), (13, 10.6, 13), "joint_dark")
    m.plane("keys_glow", (3.5, 10.61, 9.5), (12.5, 10.61, 12.5), "glow_white", facing="up", glow=True)
    m.box("screen_frame", (2, 10, 3), (14, 16, 4.5), "lab_white")
    m.box("screen", (2.5, 10.5, 4.49), (13.5, 15.5, 4.6), "glow_white", glow=True, faces=("south",))
    return m


def build_vent():
    m = JavaModel("lacuna_vent", tex_w=64, tex_h=64)
    m.box("stone", (0, 0, 0), (16, 15, 16), "lab_white")
    m.box("powder", (0, 15, 0), (16, 16, 16), "powder")
    m.plane("mouth", (4, 16.01, 4), (12, 16.01, 12), "vent_mouth", facing="up", glow=True)
    return m


BLOCKS = [lambda: build_console(0), lambda: build_console(1), lambda: build_console(2), build_record_console, build_vent]
SOUTH_Y = {"south": 0, "west": 90, "north": 180, "east": 270}


# ---------------------------------------------------------------- 持ち物の絵

PAL = {
    # 被験者の名札：白い札に「No.」の黒い字と、細い紐
    "P": "#E9ECEF", "p": "#FFFFFF", "q": "#A7ADB4", "K": "#2A2E36", "R": "#7EC8FF", "r": "#3E86AE",
    # 隔壁の鋼板：黄と黒の縞の鋼板。ボルト
    "Y": "#E0B826", "y": "#FFE88A", "D": "#24242C", "d": "#3A3A46", "S": "#8E949C", "s": "#C4C9CF",
    # 同期の糸：青く光る糸の束
    "B": "#2A64A2", "b": "#559EDC", "c": "#A8D6F8", "C": "#DDF0FF",
    # 警報灯のレンズ：赤いドームと、黒い縁
    "E": "#A82018", "e": "#EC5034", "f": "#FFC4AC", "F": "#80140E", "G": "#1A1A20",
    # 欠落の粉：白い粉の山と、きらめき
    "W": "#DEE3E8", "w": "#F7F9FB", "X": "#B4BCC6", "x": "#FFFFFF",
    # 同期回路の線：黒い線に、青く光る芯
    "L": "#1A2230", "l": "#3A4658", "N": "#3A80C2", "n": "#7CBCEE", "o": "#DDF0FF",
    # 同期核のかけら：白く光るかけら（中に青い輪）
    "Z": "#AEB9C4", "z": "#D9E0E6", "t": "#F7F9FB", "T": "#FFFFFF", "u": "#7CBCEE", "U": "#3A80C2",
}
KIT = IconKit(PAL)
KIT.add("subject_tag", """
................
........rR......
.......r..R.....
......r....R....
.....qPPPPPPq...
....qPpppppppq..
....PpKpKKpppP..
....PpKKpKpKpP..
....PpKpKKpppP..
....PppppppppP..
....PpKKKpKKpP..
....PppppppppP..
....qPPPPPPPPq..
.....qqqqqqqq...
................
................
""")
KIT.add("bulkhead_plate", """
................
................
...dDDDDDDDDd...
..dSsYYDDYYDsd..
..DsYYDDYYDDYD..
..DYYDDYYDDYYD..
..DYDDYYDDYYDD..
..DDDYYDDYYDDD..
..DDYYDDYYDDYD..
..DYYDDYYDDYYD..
..DsDDYYDDYYsD..
..dSsDDDYYDDsd..
...dDDDDDDDDd...
................
................
................
""")
KIT.add("sync_thread", """
................
..........C.....
.........cb.....
....bbbbbbB.....
...bccccccbB....
..bcbbbbbbcbB...
..bcbCCCCbcbB...
..bcbcbbbcbcB...
..bcbcbBbcbcB...
..bcbbbbbbcbB...
...bccccccbB....
....bbbbbbB.....
.....BBBBB......
...C............
..cb............
................
""")
KIT.add("alarm_lens", """
................
................
......FFFF......
....FFeeeeFF....
...FeeeffeeeF...
...FeefxffeeF...
..FEeeffeeeeEF..
..FEeeeeeeeeEF..
..FEEeeeeeeEEF..
..GFEEEEEEEEFG..
..GGGGGGGGGGGG..
...GGGGGGGGGG...
................
................
................
................
""")
KIT.add("lacuna_dust", """
................
................
........x.......
.......xwx......
........x.......
..........x.....
.....wwW........
....wWWWWw...x..
...wWWwWWWWw....
..wWWWWWwWWWWw..
..WWXWWWWWXWWW..
.XWWWWXWWWWWWWX.
.XXWWWWWWXWWWXX.
..XXXXXXXXXXXX..
................
................
""")
KIT.add("sync_coil", """
................
.............o..
............nN..
...........lNl..
..........lNl...
...lLLl..lNl....
..lNnnNllNl.....
..LnoonNNl......
..LnoonNl.......
..lNnnNl........
...lNNl.........
...lNl..........
..lNl...........
..nN............
..o.............
................
""")
KIT.add("chorus_core_shard", """
................
.......z........
......zTz.......
.....zTtTz......
....zTtUtTz.....
...zTtuUutTz....
...ZtuU.UutZ....
..zTtU...UtTz...
...ZtuU.UutZ....
...zTtuUutTz....
....ZTtUtTZ.....
.....ZTtTZ......
......ZtZ.......
.......Z........
................
................
""")

ICONS = KIT.names()


def effect_lost_disorder():
    from make_phase2_art import Canvas, hexc
    c = Canvas(18, 18)
    rows = [(3, hexc("D8E0EA"), 2), (8, hexc("A8C0D8"), 0), (13, hexc("C8D4E0"), 3)]
    # 三つのパーティの欄（ずれて並ぶ。入れ替わった順）
    for y, col, dx in rows:
        c.rect(1 + dx, y, 13 + dx, y + 2, col)
        c.rect(2 + dx, y + 1, 4 + dx, y + 1, hexc("3A4658"))
    # 横切るノイズの線
    noise = hexc("FFFFFF")
    for (x0, x1, y) in ((0, 7, 6), (9, 17, 6), (3, 12, 11), (0, 4, 16), (12, 17, 1)):
        for x in range(x0, x1 + 1):
            if (x * 7 + y) % 3:
                c.px(x, y, noise)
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
        tex = m.paint(LabThingPainter(m), frames=1)[0]
        Image.fromarray(tex, "RGBA").save(os.path.join(base, "textures/block", m.name + ".png"))
        m.save_json(os.path.join(base, "models/block", m.name + ".json"), "amemaru:block/" + m.name, CREDIT,
                    extra={"parent": "minecraft:block/block", "render_type": "minecraft:cutout"})
        built.append((m, tex))
    # 封印盤（表は南。mode で灯と引き手が変わる）
    variants = {}
    for f, y in SOUTH_Y.items():
        for mode in (0, 1, 2):
            v = {"model": "amemaru:block/seal_console_%d" % mode}
            if y:
                v["y"] = y
            variants["facing=%s,mode=%d" % (f, mode)] = v
    write_json(os.path.join(base, "blockstates/seal_console.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/seal_console.json"), {"parent": "amemaru:block/seal_console_0"})
    # 記録の端末（表は南）
    variants = {}
    for f, y in SOUTH_Y.items():
        v = {"model": "amemaru:block/record_console"}
        if y:
            v["y"] = y
        variants["facing=" + f] = v
    write_json(os.path.join(base, "blockstates/record_console.json"), {"variants": variants})
    write_json(os.path.join(base, "models/item/record_console.json"), {"parent": "amemaru:block/record_console"})
    # ロストの発生地点
    write_json(os.path.join(base, "blockstates/lacuna_vent.json"), {"variants": {"": {"model": "amemaru:block/lacuna_vent"}}})
    write_json(os.path.join(base, "models/item/lacuna_vent.json"), {"parent": "amemaru:block/lacuna_vent"})
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    effect_lost_disorder().save(os.path.join(base, "textures/mob_effect/lost_disorder.png"))
    if out:
        from render import render_many
        os.makedirs(out, exist_ok=True)
        tiles = [render_many([(m, tex)], yaw=150, pitch=20, scale=9.0, center=(8, 8, 8), size=(200, 220)) for m, tex in built]
        sheet = Image.new("RGBA", (max(200 * len(tiles), 40 + 38 * (len(ICONS) + 1)), 300), (44, 52, 64, 255))
        for k, im in enumerate(tiles):
            sheet.alpha_composite(im, (200 * k, 0))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((32, 32), Image.NEAREST)
            sheet.alpha_composite(icon, (20 + 38 * k, 240))
        eff = Image.open(os.path.join(base, "textures/mob_effect/lost_disorder.png")).convert("RGBA").resize((36, 36), Image.NEAREST)
        sheet.alpha_composite(eff, (20 + 38 * len(ICONS), 238))
        sheet.save(os.path.join(out, "lab_things_check.png"))
        print(os.path.join(out, "lab_things_check.png"))
    print("ok：ブロック", len(built), "持ち物", len(ICONS))


if __name__ == "__main__":
    main()
