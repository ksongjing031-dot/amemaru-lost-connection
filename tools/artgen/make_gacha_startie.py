"""15階の祈願の★5：ガチャ限のユニーク武器「星結びの弓」（アーチャー。12月1日【補完】）。

  python3 tools/artgen/make_gacha_startie.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only star_tie_bow_icon で、持ち物の絵を32×32に）

形の決め方【補完】：15階「召喚装置の中枢」の名のある魔物・主観測機のレンズの奥で、順にまたたいていた七つの光と、観測所の星空の窓
（観測記録7枚）を、握りの前に抱いた弓。15日目から街の人に「結び手」と呼ばれることを、星と星を光の糸で結ぶ形にした。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、星見の照準弓（コモン）より一段大きく（腕が一節長い）、光らせて動かす：
  - 腕：無垢の多面体の白い腕（五節。節は明るい白）。腕の背にそって、青緑の光の糸が走る。握りに近い三節の外に、観測環の細い弧
  - 腕の先：白い多面体の冠と、弦を結んだ青緑の結び目
  - 握り：結び直した白い糸を巻いた握りと、白い多面体の輪。矢を置く所に小さな星
  - 握りの前：七星の環（白い多面体の細い輪と、輪にそってならぶ七つの星）。まん中に、主観測機のレンズ（青緑の光・黒い瞳）。
             ふだんは、環がゆっくり回り、星がひとつずつ順に灯る。七つそろうと、星と星を結ぶ光の糸（七芒星）が環の中に広がる
  - 弦：白く光る、結び直した糸（ところどころに青緑の結び目）
  - 使ったとき：環が速く回り、七つの星とレンズが強く光り、七芒星が大きく広がる。腕が少ししなる
座標と持ち方は、ほかの弓と同じ（握りのまん中が (8, 2.5, 8)・弦は x 10.75〜11.0。make_stargazer_gear.py の座標と塗り方）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_stargazer_gear as sg  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, weapons_hold_sheet  # noqa: E402
from make_halo_gear import seg_ring  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from stargazer_icons import PAL  # noqa: E402

NAME = "star_tie_bow"
CREDIT = "AMEMARU: 15階の祈願の★5「星結びの弓」（12月1日。tools/artgen/make_gacha_startie.py で生成）"
#: 腕の節（下の y・高さ・x）。星見の照準弓（四節。腕の先が y 20）より一節長い（腕の先が y 24・下は −19）
SEGS = ((5, 4, 8.1), (9, 4, 8.6), (13, 4, 9.2), (17, 4, 9.8), (21, 3, 10.3))
TOP = 24.0
BOTTOM = 5.0 - TOP
STARS = 7
#: 七星の環のまん中と半径（握りの前。輪は z を向く＝横から見て丸い）
RING = (3.8, 2.5, 8.0)
RADIUS = 2.7
#: 星が灯る間（秒）と、七つそろったあとの間
STEP = 0.35
FIRST = 0.3
HIDE = [0.01, 0.01, 0.01]


def star_pos(k):
    a = math.radians(90.0 + 360.0 / STARS * k)
    return (RING[0] + math.cos(a) * RADIUS, RING[1] + math.sin(a) * RADIUS, RING[2])


def thread(w, bone, name, p, q, z, mat="sg_glow", base=3.0, glow=True, inflate=-0.38):
    """p から q へ（xy の面で）、細い糸を張る（大きさは整数なので、少し長めにして、両はしを星や節の中に隠す）。"""
    dx, dy = q[0] - p[0], q[1] - p[1]
    length = int(math.ceil(math.hypot(dx, dy)))
    ang = math.degrees(math.atan2(dx, dy))
    w.centered(bone, name, ((p[0] + q[0]) / 2.0, (p[1] + q[1]) / 2.0, z), (1, length, 1), mat, inflate=inflate, rot_deg=-ang,
               axis="z", glow=glow, tags={"base": base})


def build_star_tie():
    w = Weapon(NAME, 128, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("ring", RING, parent="root")
    w.bone("chart", RING, parent="ring")
    w.bone("lens", RING, parent="root")
    for k in range(STARS):
        w.bone(f"star_{k}", star_pos(k), parent="ring")
    # 握り：結び直した白い糸を巻いた握り・白い多面体の輪・矢を置く所の小さな星
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "sg_thread", inflate=-0.1, tags={"wrap": True, "base": 4.4})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "sg_prism", inflate=-0.05, tags={"base": 5.0})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "sg_prism", inflate=-0.05, tags={"base": 5.0})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "sg_starlight", inflate=-0.1, glow=True, tags={"base": 3.2})
    # 腕：白い多面体の五節と、背の青緑の光の糸・明るい白の節
    for k, (y0, h, x) in enumerate(SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "sg_prism", inflate=0.15, tags={"base": 5.0})
            w.box(bone, f"thread_{k}", (x - 1.05, yy + 0.5, 7.5), (1, h - 1, 1), "sg_glow", inflate=-0.32, glow=True,
                  tags={"base": 2.6})
        w.box("upper", f"joint_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "sg_prism", inflate=0.08, tags={"base": 5.6})
        w.box("lower", f"joint_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "sg_prism", inflate=0.08, tags={"base": 5.6})
    # 握りに近い三節の外の、観測環の細い弧（腕の背から離れて走り、両はしで腕につながる）
    for bone, sign in (("upper", 1), ("lower", -1)):
        pts = []
        for y0, h, x in SEGS[:3]:
            mid = y0 + h / 2.0
            pts.append((x - 2.1, mid if sign > 0 else 5.0 - mid))
        for k in range(len(pts) - 1):
            thread(w, bone, f"arc_{k}", pts[k], pts[k + 1], 8.0, mat="sg_prism", base=5.0, glow=False, inflate=-0.28)
        start = (SEGS[0][2] - 0.6, 5.0 if sign > 0 else 0.0)
        end_y = SEGS[3][0] if sign > 0 else 5.0 - SEGS[3][0]
        thread(w, bone, "arc_in", start, pts[0], 8.0, mat="sg_prism", base=5.0, glow=False, inflate=-0.28)
        thread(w, bone, "arc_out", pts[-1], (SEGS[3][2] - 0.6, end_y), 8.0, mat="sg_prism", base=5.0, glow=False, inflate=-0.28)
        for k, p in enumerate(pts):
            w.centered(bone, f"arc_node_{k}", (p[0], p[1], 8.0), (1, 1, 1), "sg_glow", inflate=-0.22, glow=True,
                       tags={"base": 3.4})
    # 腕の先：白い多面体の冠と、弦を結んだ青緑の結び目
    for bone, y, sign in (("upper", TOP, 1), ("lower", BOTTOM, -1)):
        w.centered(bone, "tip_cap", (10.3, y + sign * 0.5, 8.0), (2, 1, 2), "sg_prism", inflate=-0.05, tags={"base": 5.0})
        w.centered(bone, "tip_crown", (10.3, y + sign * 1.3, 8.0), (1, 1, 1), "sg_prism", inflate=0.0, rot_deg=45, axis="z",
                   tags={"base": 5.4})
        w.centered(bone, "tip_knot", (10.9, y, 8.0), (1, 1, 1), "sg_glow", inflate=-0.12, glow=True, tags={"base": 3.4})
    # 弦：白く光る、結び直した糸（x 10.75〜11.0。ほかの弓と同じ所）と、青緑の結び目
    w.box("root", "string", (10.375, BOTTOM - 0.4, 7.5), (1, int(TOP - BOTTOM + 1), 1), "sg_white", inflate=-0.38, glow=True,
          tags={"base": 3.4})
    for k, y in enumerate((-12.0, -4.0, 9.0, 17.0)):
        w.box("root", f"knot_{k}", (10.375, y, 7.5), (1, 1, 1), "sg_glow", inflate=-0.3, glow=True, tags={"base": 3.0})
    # 握りの前の七星の環：白い多面体の細い輪と、それを握りにつなぐ二本の支え
    seg_ring(w, "ring", "ring", RING, RADIUS, 14, plane="xy", mat="sg_prism", glow=False, thick=0.5, base=5.0)
    w.box("root", "hold_u", (6.1, 3.3, 7.6), (2, 1, 1), "sg_prism", inflate=-0.22, tags={"base": 4.8})
    w.box("root", "hold_b", (6.1, 0.7, 7.6), (2, 1, 1), "sg_prism", inflate=-0.22, tags={"base": 4.8})
    # 七つの星（輪の上。光る白に少し金の、小さな箱と、縦と横にのびる細い光の筋＝四つの角の星）
    for k in range(STARS):
        p = star_pos(k)
        w.centered(f"star_{k}", f"star_{k}", p, (1, 1, 1), "sg_starlight", inflate=-0.08, glow=True, tags={"base": 2.8})
        w.centered(f"star_{k}", f"ray_v_{k}", p, (1, 2, 1), "sg_starlight", inflate=-0.32, glow=True, tags={"base": 3.8})
        w.centered(f"star_{k}", f"ray_h_{k}", p, (2, 1, 1), "sg_starlight", inflate=-0.32, glow=True, tags={"base": 3.8})
    # 星と星を結ぶ光の糸（七芒星：ひとつおきの星を結ぶ。前と後ろの面）
    for side, z in (("f", 7.6), ("b", 8.4)):
        for k in range(STARS):
            thread(w, "chart", f"chart_{side}_{k}", star_pos(k), star_pos((k + 2) % STARS), z, base=3.2)
    # 主観測機のレンズ（青緑の光・黒い瞳）
    w.centered("lens", "lens", RING, (3, 3, 1), "sg_lensglow", inflate=-0.3, glow=True, tags={"base": 2.0, "pupil": True})

    # ふだん（4秒）：環がゆっくり回り（4秒で星ひとつ分。始めと終わりが同じ形）、星が 0.35 秒ずつ順に灯る。七つそろうと、
    # レンズが光って七芒星が広がり、しばらくして消える
    lit = FIRST + STEP * (STARS - 1) + 0.15
    idle = {
        "ring": {"rotation": {"0.0": [0, 0, 0], "4.0": [0, 0, -360.0 / STARS]}},
        "chart": {"scale": {"0.0": HIDE, "%.2f" % lit: HIDE, "%.2f" % (lit + 0.3): [1, 1, 1], "3.45": [1, 1, 1],
                            "3.70": HIDE, "4.0": HIDE}},
        "lens": {"scale": {"0.0": [1, 1, 1], "%.2f" % lit: [1, 1, 1], "%.2f" % (lit + 0.15): [1.5, 1.5, 1.5],
                           "%.2f" % (lit + 0.45): [1.15, 1.15, 1.15], "3.45": [1.15, 1.15, 1.15], "3.70": [1, 1, 1],
                           "4.0": [1, 1, 1]}},
        "upper": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 0.8], "4.0": [0, 0, 0]}},
        "lower": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -0.8], "4.0": [0, 0, 0]}},
    }
    for k in range(STARS):
        t0 = FIRST + STEP * k
        idle[f"star_{k}"] = {"scale": {"0.0": [1, 1, 1], "%.2f" % t0: [1, 1, 1], "%.2f" % (t0 + 0.15): [1.9, 1.9, 1.9],
                                       "3.45": [1.9, 1.9, 1.9], "3.75": [1, 1, 1], "4.0": [1, 1, 1]}}
    # 使ったとき（0.6秒）：環が速く回って少し広がり、七つの星とレンズが強く光り、七芒星が大きく広がる。腕が少ししなる
    use = {
        "ring": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 0, -720]},
                 "scale": {"0.0": [1, 1, 1], "0.15": [1.3, 1.3, 1.3], "0.6": [1, 1, 1]}},
        "chart": {"scale": {"0.0": HIDE, "0.1": [1.3, 1.3, 1.3], "0.4": [1.3, 1.3, 1.3], "0.6": HIDE}},
        "lens": {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 2.0, 2.0], "0.6": [1, 1, 1]}},
        "upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
        "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
    }
    for k in range(STARS):
        use[f"star_{k}"] = {"scale": {"0.0": [2.2, 2.2, 2.2], "0.35": [2.2, 2.2, 2.2], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 白い腕の弓（腕の背に星・先に光る星）と、白く光る弦（まん中に青緑の結び目）。握りの前に、七つの星の環とレンズ

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    "..........O.....",
    ".........yWy....",
    "........YW.Z....",
    ".......wW...Z...",
    "..Y...YW....Z...",
    ".w.w..wW....Z...",
    "Y...Y.zZ....Z...",
    "w.T.wwzZ....T...",
    "Y...Y.zZ....Z...",
    ".w.w..wW....Z...",
    ".Y.Y..YW....Z...",
    ".......wW...Z...",
    "........YW.Z....",
    ".........yWy....",
    "..........O.....",
    "................",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_star_tie, "bow", lambda: java_display("bow"), "星結びの弓（アーチャー）",
          "白い多面体の腕と、背を走る光の糸\n握りの前の七星の環と、主観測機のレンズ\n七つそろうと広がる七芒星")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_startie"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), sg.StargazerWeaponPainter, credit=CREDIT)
    # 持ち物の絵は、export_geo_weapon が textures/item/<名前>_icon.png に書く
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f15_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（15階の祈願の★5）・Lv66", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f15_sheet.png"), "15階の祈願の★5（星結びの弓）",
                   "ユニーク・アーチャー・Lv66｜12月1日【補完】：11階からの武器は GeckoLib（七星の環と主観測機のレンズ・"
                   "順に灯る七つの星・七つそろうと広がる七芒星）",
                   rows, palette=sg.palette())
    import shutil
    for name in ("gacha_f15_sheet.png", "gacha_f15_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
