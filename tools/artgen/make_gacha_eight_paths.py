"""19階の祈願の★5：ガチャ限のユニーク武器「八路の大魔導書」（ウィザード。12月7日【補完】）。

  python3 tools/artgen/make_gacha_eight_paths.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only eight_path_tome_icon で、持ち物の絵を32×32に）

形の決め方【補完】：19階「リンク・コアの守護領域」の、外の環の糸の泉から中の環の結節へのびる八つの循環路（はじめは暗く、光の糸を
運んでつなぐと灯る）を、大魔導書の頁にひらく「八つの路の盤」に写した。盤の上を、光の糸を運ぶ人について飛ぶ循環路の守り霊がめぐる。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、光脈の循環書（コモン）より一段大きく、光らせて動かす：
  - 本：ひとまわり大きい外殻の板金の表紙（細い導管の溝・環の金のふちと四つの角）・刻みのある環の金の背と、外殻の帯
  - 裏：結節の台（環の金のふち）と、脈打つ結晶。台の四隅に、四門の四色の小さな光（断絶の赤・忘却の白・静寂の青・零化の灰）
  - 頁：くもった白い頁に、八つの路の盤。外の環（暗い導管）と、そのはしの八つの泉（いつも水色に灯る）・中の結節（環の金）・
        まん中の核（青く光る結晶）。八つの路は、はじめ暗い導管で、外から内へ、ひとつずつ水色に灯る（光の糸をつなぐように）。
        八つそろうと、核が強く光り、しばらくしてみな消えて、またはじめから灯る
  - 上：本の上を、循環路の守り霊（水色と白の、交わる二つのひし形の光と、羽ばたく二枚の淡い光の羽）がめぐる
  - 使ったとき：八つの路がいっせいに強く灯り、核が大きく光り、守り霊が速く二周し、頁がめくれる
光脈の循環書（上に浮かぶ心臓と四本の脈・まわりの白い多面片）・13階の索環の大魔導書（札の環と管理機の目）・15階の星結びの弓
（糸で結ばれる星）と重ならないよう、頁にひらく盤と、ひとつずつ灯る八つの路と、盤の上を飛ぶ守り霊にした。
本のまん中と向きは、灼鋼・光脈の魔導書と同じ（持ち方の値もそのまま）。座標の決め方・書き出し方・塗り方は
tools/artgen/make_lightvein_gear.py と同じ。守り霊の羽は左右に同じ形・同じ動きにした（Java 版と GeckoLib で x の向きが逆になっても
同じに見えるように）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_lightvein_gear as lv  # noqa: E402
from materials import RAMPS  # noqa: E402
from make_scorch_steel_gear import GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, spin, weapons_hold_sheet  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from lightvein_icons import PAL  # noqa: E402

NAME = "eight_path_tome"
CREDIT = "AMEMARU: 19階の祈願の★5「八路の大魔導書」（12月7日。tools/artgen/make_gacha_eight_paths.py で生成）"
TINY = [0.01, 0.01, 0.01]
ON = [1, 1, 1]
IDLE = 8.0
#: 盤のまん中（頁の上。頁の前の面は z 7.0）
DIAL = (8.0, 8.5)
#: 外の環（泉）と中の結節の半径
R_OUT = 4.55
R_IN = 1.3
#: 路が灯るはじめの秒と、ひとつずつの間
LIGHT_FROM = 0.5
LIGHT_STEP = 0.55
#: 八つそろって核が光る秒・みな消える秒
FLARE_AT = 5.2
DARK_AT = 7.0


def at(t):
    return "%.2f" % t


def path_angle(k):
    """k 番目の路の向き（+x から左回りの度）。22.5 度ずらした八方を、上から右回りに灯す順に並べる。"""
    return 67.5 - 45.0 * k


def spoke(angle, r0, r1):
    """r0〜r1 の路の箱：まん中・回す角度（箱の +y を路の向きへ）。"""
    a = math.radians(angle)
    dx, dy = math.cos(a), math.sin(a)
    rm = (r0 + r1) / 2.0
    center = (round(DIAL[0] + dx * rm, 3), round(DIAL[1] + dy * rm, 3))
    rot = round(math.degrees(math.atan2(-dx, dy)), 2)
    return center, rot


def lit_path(k):
    """k 番目の路：灯るまでは小さく（下の暗い導管が見える）、灯るとひとときはじけて、八つそろうと強く光り、DARK_AT で消える。"""
    t = LIGHT_FROM + LIGHT_STEP * k
    frames = {"0.0": TINY, at(t - 0.04): TINY, at(t): [1.3, 1.3, 1.3], at(t + 0.18): ON,
              at(FLARE_AT - 0.05): ON, at(FLARE_AT): [1.25, 1.25, 1.25], at(FLARE_AT + 0.35): ON,
              at(DARK_AT): ON, at(DARK_AT + 0.08): TINY, at(IDLE): TINY}
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


def build_eight_path_tome():
    w = Weapon(NAME, 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, cy, 6.92), parent="book")
    w.bone("hub", (DIAL[0], DIAL[1], 6.55), parent="book")
    for k in range(8):
        center, _ = spoke(path_angle(k), R_IN, R_OUT)
        w.bone(f"path_{k}", (center[0], center[1], 6.8), parent="book")
        a = math.radians(path_angle(k))
        w.bone(f"well_{k}", (DIAL[0] + math.cos(a) * R_OUT, DIAL[1] + math.sin(a) * R_OUT, 6.72), parent="book")
    sx, sy, sz = cx, cy + 9.0, cz - 0.4
    w.bone("spirit_orbit", (sx, sy, sz))
    w.bone("spirit", (sx + 4.6, sy, sz), parent="spirit_orbit")
    w.bone("wing_l", (sx + 4.6 - 0.45, sy, sz), parent="spirit")
    w.bone("wing_r", (sx + 4.6 + 0.45, sy, sz), parent="spirit")

    # 表紙（裏が +z。ひとまわり大きい外殻の板金。細い導管の溝・環の金のふち）・四つの角・刻みのある環の金の背と外殻の帯
    w.box("book", "cover_l", (1, 3, 8), (7, 11, 1), "lv_shell",
          tags={"base": 3.6, "circuit": True, "trim": "lv_gold", "trim_top": "lv_gold"})
    w.box("book", "cover_r", (8, 3, 8), (7, 11, 1), "lv_shell", inflate=-0.02,
          tags={"base": 3.6, "circuit": True, "trim": "lv_gold", "trim_top": "lv_gold"})
    for k, (x, y) in enumerate(((1, 3), (14, 3), (1, 13), (14, 13))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "lv_gold", inflate=0.1, tags={"base": 4.8})
    w.box("book", "spine", (7.5, 3, 8.5), (1, 11, 1), "lv_gold", inflate=0.05, tags={"base": 4.2, "notch": True})
    for k, y in enumerate((4.5, 8.0, 11.5)):
        w.box("book", f"spine_band_{k}", (7.5, y, 8.5), (1, 1, 1), "lv_shell", inflate=0.14, tags={"base": 3.2, "rim": "lv_gold"})
    # 裏：結節の台と脈打つ結晶・四隅の四門の四色の光
    w.centered("book", "node", (8, 8.5, 9.2), (4, 4, 1), "lv_shell", inflate=-0.05, tags={"base": 3.0, "rim": "lv_gold"})
    w.centered("book", "node_gem", (8, 8.5, 9.6), (2, 2, 1), "lv_pulse", inflate=-0.1, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.4})
    for k, ((dx, dy), mat) in enumerate(zip(((-1.35, 1.35), (1.35, 1.35), (1.35, -1.35), (-1.35, -1.35)),
                                            ("lv_gred", "lv_gwhite", "lv_gblue", "lv_ggray"))):
        w.centered("book", f"gate_{k}", (8 + dx, 8.5 + dy, 9.55), (1, 1, 1), mat, inflate=-0.22, glow=True, tags={"base": 3.6})
    # 頁（くもった白）と、めくれる頁
    w.box("book", "pages_l", (2, 3.5, 7), (6, 10, 1), "lv_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 3.5, 7), (6, 10, 1), "lv_page", inflate=-0.02, tags={"stack": True})
    w.box("page", "turning", (8, 3.5, 6.92), (6, 10, 0), "lv_page", tags={"base": 5.2})
    # 八つの路の盤：外の環（暗い導管。16のかけら）・中の結節（環の金）・暗い導管の路と、灯る路・泉・まん中の核
    for k in range(16):
        a = math.radians(22.5 * k)
        x, y = DIAL[0] + math.cos(a) * R_OUT, DIAL[1] + math.sin(a) * R_OUT
        rot = math.degrees(math.atan2(-math.cos(a + math.pi / 2), math.sin(a + math.pi / 2)))
        w.centered("book", f"ring_{k}", (x, y, 6.9), (1, 3, 1), "lv_crystal", inflate=-0.4, rot_deg=round(rot, 2), axis="z",
                   tags={"base": 2.4})
    for k in range(8):
        ang = path_angle(k)
        center, rot = spoke(ang, R_IN, R_OUT)
        w.centered("book", f"bed_{k}", (center[0], center[1], 6.9), (1, 4, 1), "lv_crystal", inflate=-0.38, rot_deg=rot, axis="z",
                   tags={"base": 2.2})
        w.centered(f"path_{k}", f"path_{k}", (center[0], center[1], 6.8), (1, 4, 1), "lv_thread", inflate=-0.36, rot_deg=rot,
                   axis="z", glow=True, tags={"base": 3.6})
        a = math.radians(ang)
        w.centered(f"well_{k}", f"well_{k}", (DIAL[0] + math.cos(a) * R_OUT, DIAL[1] + math.sin(a) * R_OUT, 6.72), (1, 1, 1),
                   "lv_thread", inflate=-0.12, rot_deg=45, axis="z", glow=True, tags={"base": 4.2})
        w.centered("book", f"knot_{k}", (DIAL[0] + math.cos(a) * R_IN, DIAL[1] + math.sin(a) * R_IN, 6.8), (1, 1, 1), "lv_gold",
                   inflate=-0.3, tags={"base": 4.8})
    w.centered("hub", "hub_gem", (DIAL[0], DIAL[1], 6.55), (2, 2, 1), "lv_pulse", inflate=-0.12, rot_deg=45, axis="z", glow=True,
               tags={"base": 4.0})
    w.centered("hub", "hub_core", (DIAL[0], DIAL[1], 6.35), (1, 1, 1), "lv_gwhite", inflate=-0.15, rot_deg=45, axis="z", glow=True,
               tags={"base": 4.6})
    # 守り霊：交わる二つのひし形の光（水色と白）と、左右に同じ形の淡い光の羽
    w.centered("spirit", "spirit_a", (sx + 4.6, sy, sz), (2, 2, 2), "lv_thread", inflate=-0.42, rot_deg=45, axis="z", glow=True,
               tags={"base": 4.4})
    w.centered("spirit", "spirit_b", (sx + 4.6, sy, sz), (1, 1, 1), "lv_gwhite", inflate=0.08, rot_deg=45, axis="y", glow=True,
               tags={"base": 4.8})
    for side, bone in ((-1, "wing_l"), (1, "wing_r")):
        w.centered(bone, f"{bone}_fan", (sx + 4.6 + side * 1.2, sy + 0.25, sz), (2, 1, 1), "lv_thread", inflate=-0.36,
                   rot_deg=side * 20, axis="z", glow=True, tags={"base": 3.0})

    # ふだん：本が浮き沈みし、頁がめくれる。八つの路が、外から内へひとつずつ灯り、そろうと核が強く光って、みな消える
    idle = {
        "book": {"position": {"0.0": [0, 0, 0], "2.0": [0, 0.6, 0], "4.0": [0, 0, 0], "6.0": [0, 0.6, 0], "8.0": [0, 0, 0]}},
        "page": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                              "5.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "5.9": [0, 180, 0], "8.0": [0, 180, 0]}},
        "spirit_orbit": spin("y", IDLE, turns=2),
        "spirit": {"position": {"0.0": [0, 0, 0], "1.0": [0, 0.5, 0], "2.0": [0, 0, 0], "3.0": [0, 0.5, 0], "4.0": [0, 0, 0],
                                "5.0": [0, 0.5, 0], "6.0": [0, 0, 0], "7.0": [0, 0.5, 0], "8.0": [0, 0, 0]}},
    }
    flap = {"0.0": [0, 0, 0], "0.25": [0, 0, 22], "0.5": [0, 0, 0]}
    flap_frames = {}
    for i in range(16):
        for t, v in flap.items():
            flap_frames[at(i * 0.5 + float(t))] = v
    idle["wing_l"] = {"rotation": dict(sorted(flap_frames.items(), key=lambda kv: float(kv[0])))}
    idle["wing_r"] = {"rotation": {t: [0, 0, -v[2]] for t, v in idle["wing_l"]["rotation"].items()}}
    hub = {"0.0": ON}
    for k in range(8):
        t = LIGHT_FROM + LIGHT_STEP * k
        hub[at(t)] = [1.12, 1.12, 1.12]
        hub[at(t + 0.15)] = ON
    hub.update({at(FLARE_AT): [1.8, 1.8, 1.8], at(FLARE_AT + 0.3): ON, at(FLARE_AT + 0.45): [1.35, 1.35, 1.35],
                at(FLARE_AT + 0.7): ON, at(IDLE): ON})
    idle["hub"] = {"scale": dict(sorted(hub.items(), key=lambda kv: float(kv[0])))}
    for k in range(8):
        idle[f"path_{k}"] = lit_path(k)
        idle[f"well_{k}"] = lv.flashes([LIGHT_FROM + LIGHT_STEP * k], IDLE, big=1.7, width=0.18)

    # 使ったとき：八つの路がいっせいに強く灯り、核が大きく光り、守り霊が速く二周し、頁がめくれる
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "hub": {"scale": {"0.0": ON, "0.25": [2.0, 2.0, 2.0], "0.7": ON}},
        "spirit_orbit": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]}},
    }
    for k in range(8):
        t = 0.04 + 0.025 * k
        use[f"path_{k}"] = {"scale": {"0.0": ON, at(t): [1.7, 1.7, 1.7], at(t + 0.3): ON, "0.7": ON}}
        use[f"well_{k}"] = {"scale": {"0.0": ON, at(t): [1.9, 1.9, 1.9], at(t + 0.3): ON, "0.7": ON}}
    return w, anim(w.name, IDLE, idle, 0.7, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 正面から見た開いた大きな本：外殻の表紙のふちと環の金の角・くもった白い頁に、八つの路の盤（外の環と泉・灯った五つの路と、まだ
# 暗い三つの路・まん中の青い核）。上に、守り霊の光

def icon_rows():
    """16×16 の文字の並び（盤は、絵の小ささに合わせて、まっすぐな四方と斜めの四方の八つの路にした。上・右上・右・右下・下の五つが灯り、
    左下・左・左上の三つは、まだ暗い導管）。"""
    return [
        "...........h....",
        "..........hWh...",
        "...........h....",
        "................",
        ".gssssssssssssg.",
        ".swwwqqHHqqwwws.",
        ".swwHwwhhwwHwws.",
        ".swqwjwhhwhwqws.",
        ".swqwwjpphwwqws.",
        ".swHjjpPPphhHws.",
        ".swHjjpPPphhHws.",
        ".swqwwjpphwwqws.",
        ".swqwjwhhwhwqws.",
        ".swwHwwhhwwHwws.",
        ".swwwqqHHqqwwws.",
        ".goooooooooooog.",
    ]


KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join(icon_rows()))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_eight_path_tome, "staff", grimoire_display, "八路の大魔導書（ウィザード・19階の祈願の★5）",
          "頁にひらく八つの路の盤（外から内へ、ひとつずつ灯る）\nまん中の青い核と、四門の四色の光の裏の台\n盤の上をめぐる循環路の守り霊")


def palette():
    return [("外殻の金属・くもった結晶・環の金", [RAMPS["lv_shell"][i] for i in (2, 4, 6)] + [RAMPS["lv_crystal"][i] for i in (2, 5)]
             + [RAMPS["lv_gold"][i] for i in (2, 4, 6)]),
            ("光の糸の水色・脈打つ結晶の青（光る）", [lv.THREAD_GLOW[i] for i in (1, 3, 5)] + [lv.PULSE_GLOW[i] for i in (1, 3, 5)]),
            ("四門の四色（光る）", [lv.GATE_GLOW[g][3] for g in ("red", "white", "blue", "gray")])]


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_eight_paths"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), lv.LightveinWeaponPainter, credit=CREDIT)
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f19_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（19階の祈願の★5）・Lv82", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f19_sheet.png"), "19階の祈願の★5（八路の大魔導書）",
                   "ユニーク・ウィザード・Lv82｜12月7日【補完】：11階からの武器は GeckoLib（頁にひらいて、ひとつずつ灯る八つの路の盤・"
                   "まん中の青い核・盤の上をめぐる循環路の守り霊）", rows, palette=palette())
    import shutil
    for name in ("gacha_f19_sheet.png", "gacha_f19_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
