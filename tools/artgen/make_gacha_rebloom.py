"""17階の祈願の★5：ガチャ限のユニーク武器「返り花の双刃」（ローグ。12月7日【補完】）。

  python3 tools/artgen/make_gacha_rebloom.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only rebloom_daggers_icon で、持ち物の絵を32×32に）

形の決め方【補完】：17階「記憶の庭園」で、庭守りの人形ハナモリに刈られた守りの花の茎を、二振りの刃に打ち直したもの。円庭の
「刈られた花は、助け合いでまた咲く」を、刃の先で眠るつぼみが、仲間と助け合うたびにひらく形に写した。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、露花の棘刃（コモン。先が y 18）より一段大きく、光らせて動かす：
  - 刃：若葉の色の鋼の、まっすぐな細い茎の刃（根もとが広く、先へ細い。両のふちが明るい）。前と裏のまん中に、光る金の葉脈と、
        斜め上へ分かれる細い脈。刃の途中から、左右に一枚ずつ小さな葉が芽吹く
  - つぼみ：刃の先で、紅い花のつぼみが眠る（四枚の花びらが芯をつつむ。根もとに緑の萼）。花びらのすき間から、記憶の花の桃色の
            芯がのぞく
  - 鍔：金の輪と、左右へひらく二枚の葉（茎の節の葉）。蔓の木を巻いた握り。柄頭は金のつぼみと、光る花粉
  - 刃のまわりを、紅とクリーム色の花びらの輪がめぐる（ひとつおきに光る）
  - ふだん：つぼみが息をするように少しだけひらいては閉じ、花びらの輪がゆっくりめぐる
  - 使ったとき：つぼみが大きくひらいて満開になり（芯が強く光る）、花びらの輪が広がって速く回る
露花の棘刃（反った黒緑の棘の刃と、こぼれる花びら）・庭守りの剪定鋏（二枚の鋼の刃）・7階の鏡月の双刃（三日月の刃）・11階の炉心の双刃
（黒い刃と炉の籠）と重ならないよう、まっすぐな茎の刃と、先のつぼみにした。
座標と持ち方は、ほかの双短剣と同じ（握りのまん中が x 8・z 8、y 1.5 のあたり。持ち方はオーロラ氷の双短剣の書き出した値）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_dewbloom_gear as db  # noqa: E402
from materials import RAMPS, hexc, pick  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, spin, weapons_hold_sheet  # noqa: E402
from make_forged_iron_gear import repeat  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from dewbloom_icons import PAL, along  # noqa: E402

NAME = "rebloom_daggers"
CREDIT = "AMEMARU: 17階の祈願の★5「返り花の双刃」（12月7日。tools/artgen/make_gacha_rebloom.py で生成）"
#: つぼみのまん中
BUD = (8.0, 20.4, 8.0)
#: 刃をめぐる花びらの輪のまん中と半径
ORBIT = (8.0, 11.6, 8.0)
ORBIT_R = 2.3

RAMPS.update({
    # 若葉の色の鋼（明るい緑がかった銀）
    "rb_leafsteel": [hexc(h) for h in ("#3E5A48", "#527260", "#6A8C78", "#86A892", "#A4C2AE", "#C4DCCB", "#E6F4EA")],
})


class RebloomPainter(db.DewbloomWeaponPainter):
    def paint_rb_leafsteel(self, c):
        """若葉の色の鋼：面取りが明るく、左右のふちがとくに明るい（刃）。"""
        d = c.edge_dist()
        tone = c.el.tags.get("base", 4.4) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 1901) - 0.5) * 0.24
        if c.face.d not in ("up", "down") and c.W >= 2 and (d["left"] == 0 or d["right"] == 0):
            tone += 0.8
        return pick(RAMPS["rb_leafsteel"], tone)


BLADE = ((4.6, 4, 2), (8.6, 4, 2), (12.6, 3, 2), (15.6, 2, 1), (17.6, 2, 1))


def build_rebloom():
    w = Weapon(NAME, 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("bud", BUD, parent="root")
    w.bone("petals", BUD, parent="bud")
    w.bone("orbit", ORBIT, parent="root")
    w.bone("pommel", (8, -2.3, 8), parent="root")
    # 握りと柄頭（金のつぼみと光る花粉）
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "db_bark", inflate=0.15, tags={"wrap": True, "base": 3.2})
    w.box("pommel", "pommel_bud", (7.5, -2.6, 7.5), (1, 1, 1), "db_gold", inflate=0.1, tags={"base": 4.6})
    w.centered("pommel", "pommel_pollen", (8, -3.0, 8), (1, 1, 1), "db_pollen", inflate=-0.25, glow=True, tags={"base": 3.4})
    # 鍔：金の輪と、左右へひらく二枚の葉
    w.box("root", "guard_ring", (7, 3.8, 7), (2, 1, 2), "db_gold", inflate=0.08, tags={"base": 4.6})
    for side, x, ang in (("l", 5.9, 24), ("r", 10.1, -24)):
        w.centered("root", f"guard_leaf_{side}", (x, 4.7, 8), (3, 1, 1), "db_leaf", inflate=0.05, rot_deg=ang, axis="z",
                   tags={"base": 4.0})
        w.centered("root", f"guard_leaf_tip_{side}", (x + (-1.6 if side == "l" else 1.6), 5.6, 8), (1, 1, 1), "db_leaf",
                   inflate=-0.12, rot_deg=ang * 1.8, axis="z", tags={"base": 4.4})
    # 刃：若葉の色の鋼のまっすぐな茎（先へ細く）
    for k, (y0, h, wd) in enumerate(BLADE):
        w.box("root", f"blade_{k}", (8 - wd / 2.0, y0, 7.5), (wd, h, 1), "rb_leafsteel", inflate=-0.06 - 0.03 * k,
              tags={"base": 4.4 + 0.15 * k})
    # 前と裏の光る金の葉脈と、斜め上へ分かれる細い脈
    for face, z in (("f", 7.4), ("b", 8.6)):
        w.centered("root", f"vein_{face}", (8, 11.6, z), (1, 13, 1), "db_pollen", inflate=-0.4, glow=True, tags={"base": 3.0})
        for k, y in enumerate((7.4, 10.6, 13.8)):
            for side in (-1, 1):
                w.centered("root", f"vein_{face}_{k}_{'l' if side < 0 else 'r'}", (8 + side * 0.45, y + 0.5, z), (1, 2, 1), "db_pollen",
                           inflate=-0.42, rot_deg=-side * 40, axis="z", glow=True, tags={"base": 2.8})
    # 刃の途中から芽吹く小さな葉
    for side, x, y, ang in (("l", 6.4, 9.6, 30), ("r", 9.6, 13.4, -30)):
        w.centered("root", f"sprout_{side}", (x, y, 8), (2, 1, 1), "db_leaf", inflate=-0.02, rot_deg=ang, axis="z", tags={"base": 4.0})
    # つぼみ：緑の萼と、芯をつつむ四枚の紅い花びら・光る芯・先の尖り
    bx, by, bz = BUD
    for side, x, ang in (("l", bx - 0.9, 34), ("r", bx + 0.9, -34)):
        w.centered("bud", f"sepal_{side}", (x, by - 1.6, bz), (1, 2, 1), "db_leaf", inflate=-0.05, rot_deg=ang, axis="z",
                   tags={"base": 3.8})
    for face, z, ang in (("f", bz - 0.9, 34), ("b", bz + 0.9, -34)):
        w.centered("bud", f"sepal_{face}", (bx, by - 1.6, z), (1, 2, 1), "db_leaf", inflate=-0.05, rot_deg=ang, axis="x",
                   tags={"base": 3.6})
    w.centered("bud", "core", (bx, by - 0.1, bz), (1, 2, 1), "db_bloom", inflate=0.02, glow=True, tags={"base": 3.4})
    for name, frm, size, base in (("left", (bx - 1.5, by - 1.0, bz - 1.0), (1, 3, 2), 3.6),
                                  ("right", (bx + 0.5, by - 1.0, bz - 1.0), (1, 3, 2), 4.0),
                                  ("front", (bx - 1.0, by - 1.0, bz - 1.5), (2, 3, 1), 4.2),
                                  ("back", (bx - 1.0, by - 1.0, bz + 0.5), (2, 3, 1), 3.8)):
        w.box("petals", f"petal_{name}", frm, size, "db_rose", inflate=0.02, tags={"base": base})
    w.centered("petals", "tip", (bx, by + 2.3, bz), (1, 1, 1), "db_rose", inflate=-0.1, tags={"base": 3.2})
    # 刃をめぐる花びらの輪（ひとつおきに光る）
    ox, oy, oz = ORBIT
    for k in range(6):
        a = math.radians(60 * k)
        pos = (ox + math.sin(a) * ORBIT_R, oy + 0.6 * math.sin(a * 2.0), oz + math.cos(a) * ORBIT_R)
        if k % 2 == 0:
            w.centered("orbit", f"orbit_{k}", pos, (1, 1, 1), "db_bloom", inflate=-0.12, rot_deg=45, axis="y", glow=True,
                       tags={"base": 3.0})
        else:
            mat, tags = (("db_rose", {"base": 4.4}), ("db_cream", {"petal": True, "base": 5.0}))[(k // 2) % 2]
            w.centered("orbit", f"orbit_{k}", pos, (1, 1, 1), mat, inflate=-0.08, rot_deg=45, axis="y", tags=tags)
    # ふだん（4秒）：つぼみが息をするように少しひらいては閉じ、花びらの輪がゆっくりめぐる。柄頭の花粉が脈を打つ
    idle = {
        "petals": repeat({"x": {"scale": {"0.0": [1, 1, 1], "1.0": [1.18, 1.06, 1.18], "2.0": [1, 1, 1]}}}, 2.0, 2)["x"],
        "bud": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 4], "4.0": [0, 0, 0]}},
        "orbit": spin("y", 4.0),
        "pommel": repeat({"x": {"scale": {"0.0": [1, 1, 1], "1.0": [1.25, 1.25, 1.25], "2.0": [1, 1, 1]}}}, 2.0, 2)["x"],
    }
    # 使ったとき（0.6秒）：つぼみが大きくひらいて満開になり、芯が強く光る。花びらの輪が広がって速く回る
    use = {
        "petals": {"scale": {"0.0": [1, 1, 1], "0.1": [1.9, 1.2, 1.9], "0.35": [1.7, 1.15, 1.7], "0.6": [1, 1, 1]}},
        "bud": {"scale": {"0.0": [1, 1, 1], "0.1": [1.3, 1.3, 1.3], "0.6": [1, 1, 1]}},
        "orbit": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 720, 0]},
                  "scale": {"0.0": [1, 1, 1], "0.15": [1.45, 1.2, 1.45], "0.6": [1, 1, 1]}},
        "pommel": {"scale": {"0.0": [1, 1, 1], "0.1": [1.6, 1.6, 1.6], "0.6": [1, 1, 1]}},
    }
    return w, anim(w.name, 4.0, idle, 0.6, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）

PAL2 = dict(PAL)
PAL2.update({"Q": "#E6F4EA", "X": "#A4C2AE"})


def icon_fn(px, py):
    """左下の柄から右上へ、若葉の色の鋼のまっすぐな刃（まん中に金の葉脈）。先に紅いつぼみと緑の萼。鍔の金の輪と葉"""
    tip = (12.6, 3.4)
    if math.hypot(px - 13.4, py - 2.6) < 1.55:
        d = math.hypot(px - 13.4, py - 2.6)
        if d < 0.55:
            return "P"
        return "R" if px + py < 16.0 else "r"
    t, v, _ = along(px, py, (5.4, 10.6), tip)
    if 0.0 <= t <= 1.0:
        half = 1.15 - 0.6 * t
        if abs(v) <= half:
            if abs(v) < 0.32:
                return "G"
            return "Q" if v < 0 else "X"
    for sx, sy in ((11.8, 4.6), (12.4, 3.0)):
        if math.hypot(px - sx, py - sy) < 0.6:
            return "L"
    for lx, ly in ((7.0, 8.0), (10.0, 6.8)):
        if math.hypot(px - lx, py - ly) < 0.75:
            return "L" if px < lx else "l"
    t2, v2, _ = along(px, py, (5.4, 10.6), (2.4, 13.6))
    if 0.0 <= t2 <= 1.0 and abs(v2) < 0.6:
        return "k" if t2 < 0.75 else "g"
    t3, v3, _ = along(px, py, (3.4, 9.0), (7.4, 13.0))
    if 0.0 <= t3 <= 1.0 and abs(v3) < 0.6:
        return "g" if 0.35 < t3 < 0.65 else "L"
    if math.hypot(px - 3.0, py - 4.6) < 0.8:
        return "R"
    return None


KIT = IconKit(PAL2)
KIT.add(NAME + "_icon", "\n".join("".join((icon_fn(x + 0.5, y + 0.5) or ".") for x in range(16)) for y in range(16)))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_rebloom, "daggers", lambda: java_display("daggers"), "返り花の双刃（ローグ）",
          "若葉の色の鋼の茎の刃と、光る金の葉脈・芽吹く葉\n刃の先で眠る紅いつぼみ（振るうと満開）\nめぐる紅とクリーム色の花びらの輪")


def palette():
    return [("若葉の鋼・金・葉", [RAMPS["rb_leafsteel"][i] for i in (2, 4, 6)] + [RAMPS["db_gold"][4], RAMPS["db_leaf"][3],
                                                                         RAMPS["db_leaf"][5]]),
            ("記憶の花・花粉（光る）", [db.BLOOM_GLOW[2], db.BLOOM_GLOW[4], db.POLLEN_GLOW[2], db.POLLEN_GLOW[4]]),
            ("薔薇・クリーム色・蔓", [RAMPS["db_rose"][3], RAMPS["db_rose"][5], RAMPS["db_cream"][5], RAMPS["db_bark"][4]])]


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_rebloom"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), RebloomPainter, credit=CREDIT)
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f17_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（17階の祈願の★5）・Lv74", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f17_sheet.png"), "17階の祈願の★5（返り花の双刃）",
                   "ユニーク・ローグ・Lv74｜12月7日【補完】：11階からの武器は GeckoLib（若葉の色の鋼の茎の刃と金の葉脈・"
                   "刃の先で眠り、振るうとひらく紅いつぼみ・めぐる花びらの輪）",
                   rows, palette=palette())
    import shutil
    for name in ("gacha_f17_sheet.png", "gacha_f17_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
