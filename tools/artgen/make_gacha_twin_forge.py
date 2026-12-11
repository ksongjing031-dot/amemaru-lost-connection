"""12階の祈願の★5：ガチャ限のユニーク武器「双炉の拳甲」（モンク。12月1日【補完】）。

  python3 tools/artgen/make_gacha_twin_forge.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only twin_forge_fists_icon で、持ち物の絵を32×32に）

形の決め方【補完】：炉心の巨人フォージハートの両腕で燃えていた鎧（冷却材で冷やす燃える鎧）を、二つの炉ごと打ち直した籠手。
12階の「結びの炉」（左の炉にふいご・右の炉に金床）と、ボス戦の「双打」（ふたりが同時に炉心を打つ）を、拳の上に写した。
11月30日のご指示「11層からは…役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、ユニーク（専用モデルと専用エフェクト）
なので、鍛鉄シリーズのふいご籠手（コモン）より一段光らせて動かす：
  - 拳：磨いた金床の面（左に小さな角・右にかかと）。拳の板のつけ根の継ぎ目が白く焼けて光る
  - 甲の上：銅の枠の炉の箱に、二つの炉の口が並ぶ。左はふいごの炉（青白い火）・右は金床の炉（赤橙の火）。上に二本の小さな煙突
  - 手首の背：小さなふいご（拍ごとに息をする）
  - 拳の前：左右から浮かぶ二つの小槌が、0.8秒（双つの炉の拍）ごとに、かわるがわる拳の金床の面を打つ（打つたびに火花）。
    左の小槌が打つと左の青い火が、右の小槌が打つと右の赤い火が燃え上がり、煙突から同じ色の火の粉が上る
  - まわり：青と赤の火の粉が、かわるがわる並んでめぐる
  - 使ったとき：二つの小槌が同時に打ち（双打）、二つの炉の火が大きく燃え上がり、火の粉が速く回って広がる
持ち方は、鍛鉄のふいご籠手と同じ（両手にはめる。オーロラ氷シリーズの籠手の値）。座標の決め方・書き出し方は
tools/artgen/make_forged_iron_gear.py と同じ（Java 版の籠手の座標で組んで、Bedrock へ直す。色も鍛鉄シリーズの塗り方）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_forged_iron_gear as fig  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, spin, weapons_hold_sheet  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from forged_iron_icons import PAL  # noqa: E402

NAME = "twin_forge_fists"
CREDIT = "AMEMARU: 12階の祈願の★5「双炉の拳甲」（12月1日。tools/artgen/make_gacha_twin_forge.py で生成）"
BEAT = 0.8
TINY = [0.01, 0.01, 0.01]


def at(t):
    return "%.2f" % t


def beats(pattern, n=4, period=BEAT):
    """1拍（period 秒）の動きを n 回くり返す（make_forged_iron_gear.repeat と同じ）。"""
    return fig.repeat(pattern, period, n)


def hammer(w, bone, name, head, pivot):
    """浮かぶ小槌（make_forged_iron_gear.hammer と同じ形。ユニークなので、頭は磨いて明るく、柄のはしに銅の輪）。"""
    hx, hy = head
    px, py = pivot
    ang = math.degrees(math.atan2(py - hy, px - hx))
    length = math.hypot(px - hx, py - hy)
    mid = ((hx + px) / 2.0, (hy + py) / 2.0, 8.0)
    w.centered(bone, f"{name}_handle", mid, (1, int(round(length - 1.0)), 1), "fi_leather", inflate=-0.15, rot_deg=ang - 90.0,
               axis="z", tags={"wrap": True, "base": 3.0})
    w.centered(bone, f"{name}_head", (hx, hy, 8.0), (3, 2, 2), "fi_iron", inflate=-0.1, rot_deg=ang - 90.0, axis="z",
               tags={"base": 4.0, "polish": True})
    w.centered(bone, f"{name}_band", (px + (hx - px) * 0.8, py + (hy - py) * 0.8, 8.0), (1, 1, 1), "fi_copper", inflate=0.05,
               rot_deg=ang - 90.0, axis="z", tags={"patina": False})
    w.centered(bone, f"{name}_cap", (px + (hx - px) * 0.05, py + (hy - py) * 0.05, 8.0), (1, 1, 1), "fi_copper", inflate=-0.05,
               rot_deg=ang - 90.0, axis="z", tags={"patina": False})


def build_twin_forge():
    w = Weapon(NAME, 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("bellows", (8, 4.2, 4.4), parent="root")
    w.bone("flame_l", (6.7, 7.4, 4.3), parent="root")
    w.bone("flame_r", (9.6, 7.4, 4.3), parent="root")
    w.bone("puff_l", (6.7, 11.6, 4.8), parent="root")
    w.bone("puff_r", (9.7, 11.6, 4.8), parent="root")
    w.bone("ham_l", (1.6, 14.0, 8), parent="root")
    w.bone("ham_r", (14.4, 14.0, 8), parent="root")
    w.bone("spark_l", (6.0, 12.3, 8), parent="root")
    w.bone("spark_r", (10.0, 12.3, 8), parent="root")
    w.bone("embers", (8, 7, 8), parent="root")
    # 手首の革と銅の帯・鉄の甲・親指
    w.box("root", "cuff", (5.5, 3.4, 5.5), (5, 2, 5), "fi_leather", inflate=0.25, tags={"stitch": True, "base": 3.3})
    w.box("root", "cuff_band", (5.5, 5.2, 5.5), (5, 1, 5), "fi_copper", inflate=0.34, tags={"studs": True, "patina": False})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "fi_iron", inflate=0.08, tags={"base": 3.0})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "fi_iron", inflate=-0.02, tags={"base": 3.0})
    # 拳：磨いた金床の面（左に小さな角・右にかかと）と、つけ根の白く焼けた継ぎ目
    w.box("root", "knuckles", (5.5, 9.6, 5.5), (5, 2, 5), "fi_iron", inflate=0.24, tags={"base": 3.9, "polish": True})
    w.box("root", "anvil_horn", (4.1, 10.2, 7.5), (1, 1, 1), "fi_iron", inflate=0.0, tags={"base": 4.2, "polish": True})
    w.box("root", "anvil_heel", (10.9, 10.0, 7.0), (1, 1, 2), "fi_iron", inflate=-0.05, tags={"base": 3.4})
    w.box("root", "seam_knuckle", (5.7, 9.45, 5.0), (5, 1, 1), "fi_hot", inflate=-0.35, glow=True, tags={"base": 3.0})
    w.box("root", "seam_front", (5.7, 9.45, 10.0), (5, 1, 1), "fi_hot", inflate=-0.35, glow=True, tags={"base": 2.6})
    # 甲の上の炉の箱（銅の枠）と、二つの炉の口（左は青白い火・右は赤橙の火）・二本の煙突
    w.box("root", "furnace", (5.5, 6.0, 4.3), (5, 4, 1), "fi_iron", inflate=0.12, tags={"base": 2.6})
    w.box("root", "mouth_l", (5.75, 6.4, 3.95), (2, 3, 1), "fi_copper", inflate=-0.05, tags={"base": 3.4, "patina": False})
    w.box("root", "mouth_r", (8.55, 6.4, 3.95), (2, 3, 1), "fi_copper", inflate=-0.05, tags={"base": 3.4, "patina": False})
    w.box("flame_l", "flame", (6.25, 6.7, 3.8), (1, 2, 1), "fi_cool", inflate=-0.05, glow=True, tags={"base": 3.0})
    w.box("flame_r", "flame", (9.05, 6.7, 3.8), (1, 2, 1), "fi_core", inflate=-0.05, glow=True, tags={"base": 2.4})
    w.box("root", "chimney_l", (6.2, 10.1, 4.35), (1, 1, 1), "fi_copper", inflate=-0.1, tags={"patina": False})
    w.box("root", "chimney_r", (9.2, 10.1, 4.35), (1, 1, 1), "fi_copper", inflate=-0.1, tags={"patina": False})
    w.box("puff_l", "puff", (6.2, 11.1, 4.35), (1, 1, 1), "fi_cool", inflate=-0.22, glow=True, tags={"base": 3.6})
    w.box("puff_r", "puff", (9.2, 11.1, 4.35), (1, 1, 1), "fi_core", inflate=-0.22, glow=True, tags={"base": 3.2})
    # 手首の背のふいご（銅の板2枚と、間の革のひだ）
    w.box("bellows", "board_top", (6, 4.6, 3.9), (4, 1, 1), "fi_copper", inflate=-0.15, tags={"patina": False})
    w.box("bellows", "board_bottom", (6, 3.0, 3.9), (4, 1, 1), "fi_copper", inflate=-0.15, tags={"patina": False})
    w.box("bellows", "folds", (6.3, 3.6, 4.0), (3, 1, 1), "fi_leather", inflate=0.05, tags={"folds": True, "base": 3.0})
    w.box("bellows", "nozzle", (7.5, 2.4, 4.0), (1, 1, 1), "fi_copper", inflate=-0.2, tags={"patina": False})
    # 拳の前に浮かぶ二つの小槌（柄のはしを中心に振る。頭の下の面が、拳の金床の面を打つ）と、打つ所の火花
    hammer(w, "ham_l", "ham_l", (6.0, 14.0), (1.6, 14.0))
    hammer(w, "ham_r", "ham_r", (10.0, 14.0), (14.4, 14.0))
    w.box("spark_l", "spark", (5.5, 11.8, 7.5), (1, 1, 1), "fi_hot", inflate=0.0, glow=True, tags={"base": 4.0})
    w.box("spark_r", "spark", (9.5, 11.8, 7.5), (1, 1, 1), "fi_hot", inflate=0.0, glow=True, tags={"base": 4.0})
    # まわりをめぐる、青と赤の火の粉（かわるがわる）
    for k in range(8):
        a = math.radians(45 * k)
        blue = k % 2 == 0
        w.centered("embers", f"ember_{k}", (8 + math.sin(a) * 4.7, 7.0 + (0.5 if k % 4 == 1 else -0.3), 8 + math.cos(a) * 4.7),
                   (1, 1, 1), "fi_cool" if blue else "fi_core", inflate=-0.12, glow=True,
                   tags={"base": 3.4 if blue else 2.8})

    # 1拍（0.8秒）：左の小槌が拍の頭で打ち（0.30秒）、右の小槌が裏の拍で打つ（0.70秒）。打った側の炉の火が燃え上がり、
    # 煙突から同じ色の火の粉が上る。ふいごは、左の小槌の前に息をする。左の小槌は +z で上がり、右の小槌は -z で上がる
    flare = [1.25, 1.5, 1.25]
    rest = [1, 1, 1]
    pattern = {
        "ham_l": {"rotation": {"0.0": [0, 0, 0], "0.16": [0, 0, 26], "0.30": [0, 0, -5], "0.40": [0, 0, 0], "0.80": [0, 0, 0]}},
        "ham_r": {"rotation": {"0.0": [0, 0, 0], "0.40": [0, 0, 0], "0.56": [0, 0, -26], "0.70": [0, 0, 5], "0.80": [0, 0, 0]}},
        "spark_l": fig.flash(0.30, BEAT),
        "spark_r": fig.flash(0.70, BEAT),
        "flame_l": {"scale": {"0.0": rest, "0.30": flare, "0.50": rest, "0.80": rest}},
        "flame_r": {"scale": {"0.0": [1.1, 1.2, 1.1], "0.10": rest, "0.50": rest, "0.70": flare, "0.80": [1.1, 1.2, 1.1]}},
        "bellows": {"scale": {"0.0": rest, "0.12": [1, 0.62, 1], "0.26": [1, 1.12, 1], "0.40": rest, "0.80": rest}},
        "puff_l": {"position": {"0.0": [0, 0, 0], "0.30": [0, 0, 0], "0.70": [0, 2.6, 0], "0.71": [0, 0, 0], "0.80": [0, 0, 0]},
                   "scale": {"0.0": TINY, "0.29": TINY, "0.30": rest, "0.70": [0.3, 0.3, 0.3], "0.71": TINY, "0.80": TINY}},
        # 右の火の粉は、裏の拍（0.70秒）から次の拍の 0.30秒まで上る（くり返しの境をまたぐ）
        "puff_r": {"position": {"0.0": [0, 0.65, 0], "0.30": [0, 2.6, 0], "0.31": [0, 0, 0], "0.70": [0, 0, 0], "0.80": [0, 0.65, 0]},
                   "scale": {"0.0": [0.85, 0.85, 0.85], "0.30": [0.3, 0.3, 0.3], "0.31": TINY, "0.69": TINY, "0.70": rest,
                             "0.80": [0.85, 0.85, 0.85]}},
    }
    idle = beats(pattern)
    idle["embers"] = spin("y", 3.2)
    # 使ったとき：二つの小槌が同時に打つ（双打）。二つの炉が大きく燃え上がり、火の粉が速く回って広がる
    big = [1.55, 2.2, 1.55]
    use = {
        "ham_l": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 32], "0.25": [0, 0, -6], "0.60": [0, 0, 0]}},
        "ham_r": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -32], "0.25": [0, 0, 6], "0.60": [0, 0, 0]}},
        "spark_l": fig.flash(0.25, 0.6, big=2.6),
        "spark_r": fig.flash(0.25, 0.6, big=2.6),
        "flame_l": {"scale": {"0.0": rest, "0.25": big, "0.60": rest}},
        "flame_r": {"scale": {"0.0": rest, "0.25": big, "0.60": rest}},
        "bellows": {"scale": {"0.0": rest, "0.10": [1, 0.5, 1], "0.25": [1, 1.2, 1], "0.60": rest}},
        "embers": {"rotation": {"0.0": [0, 0, 0], "0.60": [0, 540, 0]},
                   "scale": {"0.0": rest, "0.20": [1.35, 1.2, 1.35], "0.60": rest}},
    }
    return w, anim(w.name, 3.2, idle, 0.6, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 甲を正面から見た籠手：拳の金床の面・白く焼けた継ぎ目・銅の枠の炉の箱の二つの口（左は青・右は赤）・銅の帯と革の手首。
# 上で、左右の小槌が向かい合って拳を打ち、火花が散る。まわりに青と赤の火の粉

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    "................",
    "....gI....Ig....",
    "lLLqgI....IgqLLl",
    "....gi....ig....",
    ".....M....M.....",
    "...gIIIIIIIIg...",
    ".B.iIIiIIiIIi.E.",
    "...goOoOoOoOg...",
    "...gccccccccgi..",
    "...gcBbccEecgi..",
    "...gcbnccercgg..",
    "...gccccccccg...",
    ".E.giIiIiIiIg.B.",
    "...qcCcCcCcCq...",
    "...lLLtLLtLLl...",
    "....tllllllt....",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_twin_forge, "gauntlets", lambda: java_display("gauntlets"), "双炉の拳甲（モンク・12階の祈願の★5）",
          "拳の金床の面と、甲の上の二つの炉\n拍ごとに打つ二つの小槌・二色の火の粉")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_twin_forge"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), fig.ForgedWeaponPainter, credit=CREDIT)
    # 持ち物の絵は、export_geo_weapon が textures/item/<名前>_icon.png に書く
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f12_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（12階の祈願の★5）・Lv54", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f12_sheet.png"), "12階の祈願の★5（双炉の拳甲）",
                   "ユニーク・モンク・Lv54｜12月1日【補完】：11階からの武器は GeckoLib（甲の上の二つの炉・拍ごとに打つ二つの小槌・青と赤の火の粉）",
                   rows, palette=fig.palette())
    print("ok")


if __name__ == "__main__":
    main()
