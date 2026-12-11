"""11階の祈願の★5：ガチャ限のユニーク武器「炉心の双刃」（ローグ。12月1日【補完】）。

  python3 tools/artgen/make_gacha_core_fire.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only core_fire_daggers_icon で、持ち物の絵を32×32に）

形の決め方【補完】：掘削機兵グランドボーラーの胸の炉心（装甲板をはがすと出る、青白く燃える炉の心臓）を、二つに割って打ち直した双刃。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり、11階からの
武器は GeckoLib で描き、ユニーク（専用モデルと専用エフェクト）なので、灼鋼シリーズ（コモン）より一段光らせて動かす：
  - 刃：黒い灼鋼の幅広の刃。まん中を、光る溶けた鉄の溝が柄から先へ走り、明るい溶けた鉄のかたまりが、溝にそって先へ流れつづける
  - 刃の背：掘削機兵の刃を写した、先の赤い小さな歯（4つ）
  - 鍔：真鍮の炉の籠（上と下の板・四本の格子）の中で、炉心（白く燃える赤橙の玉）が脈を打つ
  - 鍔の上：刃の根もとを、傾いた二つの火の粉の輪が、逆向きにめぐる（輪ごと首をふるように回る）
  - 手のまわり：三つの火の粉が、ゆっくり上下しながら回る
  - 使ったとき：輪と火の粉が速く回って広がり、炉心が強く脈を打つ
持ち方は、灼鋼の三日月刃と同じ（オーロラ氷シリーズの短剣の値）。双刃なので、左手にも同じ形を持つ（TwinWeapons）。
座標の決め方・書き出し方は tools/artgen/make_scorch_steel_gear.py と同じ（Java 版の武器の座標で組んで、Bedrock へ直す）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_scorch_steel_gear as ssg  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from scorch_steel_icons import PAL  # noqa: E402

NAME = "core_fire_daggers"
CREDIT = "AMEMARU: 11階の祈願の★5「炉心の双刃」（12月1日。tools/artgen/make_gacha_core_fire.py で生成）"


def ember_ring(w, bone, name, center, radius, count, tilt_x, tilt_z, base=3.4):
    """火の粉の輪：center（Java の座標）のまわりに、傾けた輪の上に小さな光る粒を並べる。"""
    cx, cy, cz = center
    ax, az = math.radians(tilt_x), math.radians(tilt_z)
    for k in range(count):
        a = 2.0 * math.pi * k / count
        x, y, z = math.cos(a) * radius, 0.0, math.sin(a) * radius
        # x のまわりに傾ける
        y, z = y * math.cos(ax) - z * math.sin(ax), y * math.sin(ax) + z * math.cos(ax)
        # z のまわりに傾ける
        x, y = x * math.cos(az) - y * math.sin(az), x * math.sin(az) + y * math.cos(az)
        size = (1, 1, 1)
        w.centered(bone, f"{name}_{k}", (cx + x, cy + y, cz + z), size, "sc_glow", inflate=-0.28 if k % 2 else -0.2,
                   rot_deg=45, axis="y", glow=True, tags={"base": base + (0.6 if k % 3 == 0 else 0.0)})


def build_core_fire():
    w = ssg.Weapon(NAME, 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("core", (8, 4.5, 8), parent="root")
    w.bone("flow", (8, 7.5, 8), parent="root")
    w.bone("ring_a", (8, 9.0, 8), parent="root")
    w.bone("ring_b", (8, 9.0, 8), parent="root")
    w.bone("embers", (8, 1.0, 8), parent="root")
    # 柄頭と柄
    w.box("root", "pommel", (7, -2.6, 7), (2, 1, 2), "sc_brass", inflate=-0.1, tags={"studs": True})
    w.box("root", "pommel_core", (7.5, -3.1, 7.5), (1, 1, 1), "sc_core", inflate=-0.12, glow=True)
    w.box("root", "grip", (7.5, -1.6, 7.5), (1, 5, 1), "sc_soot", inflate=0.15, tags={"wrap": True})
    # 鍔：真鍮の炉の籠（下の板・上の板・四本の格子）と、中の炉心
    w.box("root", "cage_bottom", (5.5, 3.0, 6.5), (5, 1, 3), "sc_brass", inflate=-0.05, tags={"studs": True, "base": 3.6})
    w.box("root", "cage_top", (6.0, 6.0, 7.0), (4, 1, 2), "sc_brass", inflate=-0.05, tags={"lines": True})
    for k, (x, z) in enumerate(((6.0, 7.5), (9.0, 7.5), (7.5, 6.0), (7.5, 9.0))):
        w.box("root", f"cage_bar_{k}", (x, 4.0, z), (1, 2, 1), "sc_brass", inflate=-0.32, tags={"base": 4.3})
    w.box("core", "core", (7, 4, 7), (2, 2, 2), "sc_core", inflate=-0.12, glow=True)
    # 刃：黒い灼鋼の幅広の刃（両わき）と、まん中の光る溶けた鉄の溝。先へ行くほど細くなり（3→2→1）、小さな切っ先で終わる
    w.box("root", "blade_l", (6.5, 7.0, 7.5), (1, 6, 1), "sc_steel", inflate=0.02, tags={"veins": True, "base": 3.2})
    w.box("root", "blade_r", (8.5, 7.0, 7.5), (1, 6, 1), "sc_steel", inflate=0.02, tags={"veins": True, "base": 3.4})
    w.box("root", "fuller", (7.5, 7.0, 7.5), (1, 6, 1), "sc_glow", glow=True, tags={"base": 3.0})
    w.box("root", "blade_mid", (7.0, 13.0, 7.5), (2, 2, 1), "sc_steel", tags={"veins": True, "base": 3.5})
    w.box("root", "fuller_end", (7.5, 13.0, 7.5), (1, 1, 1), "sc_glow", inflate=0.03, glow=True, tags={"base": 2.6})
    w.box("root", "blade_top", (7.5, 15.0, 7.5), (1, 2, 1), "sc_steel", tags={"base": 3.9})
    w.centered("root", "tip", (8.0, 17.1, 8.0), (1, 1, 1), "sc_steel", inflate=-0.12, rot_deg=45, axis="z",
               tags={"base": 5.0})
    w.box("root", "blade_edge_l", (5.9, 7.6, 7.5), (1, 6, 1), "sc_steel", inflate=-0.3, tags={"base": 5.2})
    # 刃の背の、掘削の刃の小さな歯（先が赤い）
    for k, y in enumerate((7.6, 9.1, 10.6, 12.1)):
        w.centered("root", f"tooth_{k}", (9.9, y, 8.0), (1, 1, 1), "sc_steel", inflate=-0.18, rot_deg=45, axis="z",
                   tags={"base": 4.0})
        w.centered("root", f"tooth_tip_{k}", (10.35, y + 0.45, 8.0), (1, 1, 1), "sc_glow", inflate=-0.36, rot_deg=45,
                   axis="z", glow=True, tags={"base": 2.4})
    # 溝を先へ流れる、明るい溶けた鉄のかたまり
    w.box("flow", "flow", (7.5, 7.2, 7.5), (1, 2, 1), "sc_glow", inflate=0.08, glow=True, tags={"base": 5.0})
    # 刃の根もとをめぐる、傾いた二つの火の粉の輪
    ember_ring(w, "ring_a", "ring_a", (8.0, 9.0, 8.0), 3.2, 10, 28, 0)
    ember_ring(w, "ring_b", "ring_b", (8.0, 9.0, 8.0), 3.2, 10, -20, 30, base=2.8)
    # 手のまわりを回る三つの火の粉
    for k in range(3):
        a = 2.0 * math.pi * k / 3
        cx, cz = 8 + math.cos(a) * 5.0, 8 + math.sin(a) * 5.0
        w.centered("embers", f"ember_{k}", (cx, 1.0 + 0.8 * k, cz), (1, 1, 1), "sc_glow", inflate=-0.18, rot_deg=45,
                   axis="y", glow=True, tags={"base": 3.2})
    # 炉心は 1.2 秒ごとに脈を打ち、溶けた鉄は 1.2 秒で溝を先へ流れて消え、根もとからまた流れる（2.4 秒で2回）
    pulse = [1, 1, 1]
    big = [1.22, 1.22, 1.22]
    idle = {
        "core": {"scale": {"0.0": pulse, "0.3": big, "0.6": pulse, "1.2": pulse, "1.5": big, "1.8": pulse, "2.4": pulse}},
        "flow": {"position": {"0.0": [0, 0, 0], "1.0": [0, 4.6, 0], "1.19": [0, 5.0, 0], "1.2": [0, 0, 0],
                              "2.2": [0, 4.6, 0], "2.39": [0, 5.0, 0], "2.4": [0, 0, 0]},
                 "scale": {"0.0": [1, 0.4, 1], "0.2": [1, 1, 1], "0.9": [1, 1, 1], "1.19": [0.2, 0.2, 0.2],
                           "1.2": [1, 0.4, 1], "1.4": [1, 1, 1], "2.1": [1, 1, 1], "2.39": [0.2, 0.2, 0.2], "2.4": [1, 0.4, 1]}},
        "ring_a": ssg.spin("y", 2.4),
        "ring_b": ssg.spin("y", 2.4, turns=2, sign=-1),
        "embers": {"rotation": {"0.0": [0, 0, 0], "1.2": [0, -180, 0], "2.4": [0, -360, 0]},
                   "position": {"0.0": [0, 0, 0], "0.6": [0, 0.6, 0], "1.2": [0, 0, 0], "1.8": [0, -0.4, 0], "2.4": [0, 0, 0]}},
    }
    use = {
        "core": {"scale": {"0.0": [1, 1, 1], "0.1": [1.5, 1.5, 1.5], "0.5": [1, 1, 1]}},
        "ring_a": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 900, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.15": [1.45, 1.2, 1.45], "0.5": [1, 1, 1]}},
        "ring_b": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, -900, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.15": [1.45, 1.2, 1.45], "0.5": [1, 1, 1]}},
        "embers": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, -540, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.2": [1.4, 1, 1.4], "0.5": [1, 1, 1]}},
    }
    return w, ssg.anim(w.name, 2.4, idle, 0.5, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    "................",
    "..K..........K..",
    "..kK........Kk..",
    "..dOK......KOd..",
    "...dOK....KOd...",
    "...kdOK..KOdk...",
    "....kdOKKOdk....",
    ".....kdOOdk.....",
    "....yYuMMuYy....",
    "...yu.yOOy.uy...",
    "....sz.yy.zs....",
    "...sz......zs...",
    "..sz........zs..",
    ".yy..........yy.",
    ".uO..........Ou.",
    "................",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_core_fire, "daggers", lambda: ssg.java_display("daggers"), "炉心の双刃（ローグ・11階の祈願の★5）",
          "黒い灼鋼の刃と、溝を流れる溶けた鉄\n真鍮の籠の中で脈を打つ炉心・めぐる火の粉の輪")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_core_fire"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = ssg.export_geo_weapon(repo, w, animations, icon(), disp(), ssg.ScorchWeaponPainter, credit=CREDIT)
    # 持ち物の絵は、export_geo_weapon が textures/item/<名前>_icon.png に書く
    tp, fp = ssg.hold_views(w.g, tex, disp())
    ssg.weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f11_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（11階の祈願の★5）・Lv50", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f11_sheet.png"), "11階の祈願の★5（炉心の双刃）",
                   "ユニーク・ローグ・Lv50｜12月1日【補完】：11階からの武器は GeckoLib（流れる溶けた鉄・脈を打つ炉心・めぐる火の粉の輪）",
                   rows, palette=ssg.palette())
    print("ok")


if __name__ == "__main__":
    main()
