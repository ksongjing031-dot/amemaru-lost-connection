"""13階の祈願の★5：ガチャ限のユニーク武器「索環の大魔導書」（ウィザード。12月1日【補完】）。

  python3 tools/artgen/make_gacha_index_tome.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only index_ring_tome_icon で、持ち物の絵を32×32に）

形の決め方【補完】：記録管理機アーキビストの胸で回っていた「索引の環」を、白い磁器の表紙の大きな魔導書に移したもの。
13階の「記録」（光の札・浮かんでは消える残響のインク）と「観測」（管理機の青いレンズの目）を、本のまわりに写した。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、白磁シリーズの記録の書（コモン）より一段大きく、光らせて動かす：
  - 本：ひとまわり大きい白磁の表紙（左右とも青い回路と、真鍮の細い縁取り・四つの角の真鍮の金具）・黒い鋼の背と真鍮の帯
  - 裏：まん中に管理機の大きな観測レンズ（黒い鋼の枠と真鍮の輪）
  - 頁：紙の頁に光る残響のインクの文字。光の頁がひとりでにめくれる
  - 上：本の上に浮かぶ管理機の目（光るレンズを白磁の輪がかこむ）。ときどきまばたきし、ゆっくり回る
  - まわり：本のまわりを、8枚の光の札の「索引の環」がめぐる。その内側を、かたむいた光の文字の輪が逆向きに回る
  - 頁から光の頁が1枚ずつ舞い上がって、消える
  - 使ったとき：札の環が大きく広がって速く回り、目が大きく光り、頁がいっせいに舞い上がる
本のまん中と向きは、灼鋼・白磁の魔導書と同じ（持ち方の値もそのまま）。座標の決め方・書き出し方・塗り方は
tools/artgen/make_porcelain_gear.py と同じ。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_porcelain_gear as pg  # noqa: E402
from make_scorch_steel_gear import GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, spin, weapons_hold_sheet  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from porcelain_icons import PAL  # noqa: E402

NAME = "index_ring_tome"
CREDIT = "AMEMARU: 13階の祈願の★5「索環の大魔導書」（12月1日。tools/artgen/make_gacha_index_tome.py で生成）"
TINY = [0.01, 0.01, 0.01]


def at(t):
    return "%.2f" % t


def build_index_tome():
    w = Weapon(NAME, 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, cy, 6.92), parent="book")
    w.bone("panels", GRIMOIRE_C, parent="book")
    w.bone("glyph_tilt", GRIMOIRE_C, parent="book")
    w.bone("glyphs", GRIMOIRE_C, parent="glyph_tilt")
    w.bone("eye", (8.0, 17.6, 7.5), parent="book")
    fly = ((5.0, 13.6), (11.0, 13.4), (8.0, 13.8))
    for k, (fx, fy) in enumerate(fly):
        w.bone(f"fly_{k}", (fx, fy, 6.6), parent="book")
    # 表紙（裏が +z。ひとまわり大きい）・真鍮の縁取りの帯・四つの角の真鍮の金具・黒い鋼の背と真鍮の帯
    w.box("book", "cover_l", (1, 3, 8), (7, 11, 1), "pc_porcelain", tags={"circuit": True, "base": 4.4})
    w.box("book", "cover_r", (8, 3, 8), (7, 11, 1), "pc_porcelain", tags={"circuit": True, "base": 4.4})
    w.box("book", "trim_top", (1, 13.6, 8.6), (14, 1, 1), "pc_brass", inflate=-0.32, tags={"base": 4.4})
    w.box("book", "trim_bottom", (1, 2.4, 8.6), (14, 1, 1), "pc_brass", inflate=-0.32, tags={"base": 4.0})
    for k, (x, y) in enumerate(((1, 3), (14, 3), (1, 13), (14, 13))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "pc_brass", inflate=0.1, tags={"base": 4.6})
    w.box("book", "spine", (7.5, 3, 8.5), (1, 11, 1), "pc_joint", inflate=0.05, tags={"lines": True, "base": 3.2})
    for k, y in enumerate((4.5, 8.0, 11.5)):
        w.box("book", f"spine_band_{k}", (7.5, y, 8.5), (1, 1, 1), "pc_brass", inflate=0.12, tags={"base": 4.5})
    # 裏の大きな観測レンズ（黒い鋼の枠と真鍮の輪）
    w.box("book", "back_rim", (6, 6.5, 9), (4, 4, 1), "pc_brass", inflate=-0.05, tags={"base": 4.2})
    w.box("book", "back_frame", (6.5, 7, 9.1), (3, 3, 1), "pc_joint", inflate=-0.05)
    w.box("book", "back_eye", (7, 7.5, 9.3), (2, 2, 1), "pc_eye", inflate=0.05, glow=True, tags={"base": 2.4})
    # 頁（紙）と光る残響のインクの文字・めくれる光の頁
    w.box("book", "pages_l", (2, 3.5, 7), (6, 10, 1), "pc_paper", tags={"stack": True})
    w.box("book", "pages_r", (8, 3.5, 7), (6, 10, 1), "pc_paper", tags={"stack": True})
    w.box("book", "ink_l", (2, 3.5, 6.85), (6, 10, 0), "pc_glyph", glow=True)
    w.box("book", "ink_r", (8, 3.5, 6.85), (6, 10, 0), "pc_glyph", glow=True)
    w.box("page", "turning", (8, 3.5, 6.92), (6, 10, 0), "pc_card", glow=True)
    # 本の上に浮かぶ管理機の目：光るレンズと、白磁の輪（8つの玉）と、上下の黒い鋼のまぶた
    w.centered("eye", "eye_lens", (8.0, 17.6, 7.5), (2, 2, 2), "pc_eye", inflate=0.1, glow=True, tags={"base": 2.6})
    pg.ring_of(w, "eye", "eye_ring", (8.0, 17.6, 7.5), 2.1, 8, plane="xy", lit_every=0, base_mat="pc_porcelain")
    # 索引の環：8枚の光の札（輪の外を向く）と、札のあいだの光の玉
    for k in range(8):
        a = math.radians(45 * k)
        x = cx + math.sin(a) * 10.5
        z = cz + math.cos(a) * 10.5
        y = cy + (0.8 if k % 2 else -0.8)
        w.centered("panels", f"panel_{k}", (x, y, z), (3, 4, 0), "pc_card", rot_deg=pg.SIGN_Y * math.degrees(a), axis="y", glow=True)
        b = math.radians(45 * k + 22.5)
        w.centered("panels", f"node_{k}", (cx + math.sin(b) * 10.5, cy, cz + math.cos(b) * 10.5), (1, 1, 1), "pc_signal",
                   inflate=-0.2, glow=True, tags={"base": 3.4})
    # 内側の、かたむいた光の文字の輪（残響のインク）
    for k in range(12):
        a = math.radians(30 * k)
        w.centered("glyphs", f"glyph_{k}", (cx + math.sin(a) * 7.0, cy, cz + math.cos(a) * 7.0), (1, 1, 1), "pc_ink", inflate=-0.22,
                   glow=True, tags={"base": 2.6 + (k % 3) * 0.6})
    # 舞い上がる光の頁
    for k, (fx, fy) in enumerate(fly):
        w.centered(f"fly_{k}", f"fly_{k}", (fx, fy, 6.6), (2, 3, 0), "pc_card", glow=True)

    idle = {
        "book": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}},
        "panels": spin("y", 6.0),
        "glyph_tilt": {"rotation": {"0.0": [20, 0, 0], "6.0": [20, 0, 0]}},
        "glyphs": spin("y", 3.0, turns=1, sign=-1),
        "page": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                              "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}},
        "eye": {"rotation": {"0.0": [0, 0, 0], "3.0": [0, 180, 0], "6.0": [0, 360, 0]},
                "scale": {"0.0": [1, 1, 1], "2.4": [1, 1, 1], "2.5": [1, 0.1, 1], "2.6": [1, 1, 1], "5.2": [1, 1, 1],
                          "5.3": [1, 0.1, 1], "5.4": [1, 1, 1], "6.0": [1, 1, 1]}},
    }
    for k in range(len(fly)):
        t0 = 0.4 + 2.0 * k
        idle[f"fly_{k}"] = {
            "position": {"0.0": [0, 0, 0], at(t0): [0, 0, 0], at(t0 + 1.5): [0, 6.0, -1.0], at(t0 + 1.51): [0, 0, 0], "6.0": [0, 0, 0]},
            "rotation": {"0.0": [0, 0, 0], at(t0): [0, 0, 0], at(t0 + 1.5): [0, 0, 30 if k % 2 else -30], at(t0 + 1.51): [0, 0, 0],
                         "6.0": [0, 0, 0]},
            "scale": {"0.0": TINY, at(t0 - 0.01): TINY, at(t0): [1, 1, 1], at(t0 + 1.0): [1, 1, 1], at(t0 + 1.5): TINY, "6.0": TINY},
        }
    use = {
        "panels": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.2, 1.3], "0.7": [1, 1, 1]}},
        "glyphs": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, -720, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.2": [1.35, 1.35, 1.35], "0.7": [1, 1, 1]}},
        "eye": {"scale": {"0.0": [1, 1, 1], "0.12": [1.8, 1.8, 1.8], "0.7": [1, 1, 1]}},
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
    }
    for k in range(len(fly)):
        use[f"fly_{k}"] = {"position": {"0.0": [0, 0, 0], "0.6": [0, 7.0, -1.0], "0.7": [0, 0, 0]},
                           "scale": {"0.0": [1.3, 1.3, 1.3], "0.6": TINY, "0.7": TINY}}
    return w, anim(w.name, 6.0, idle, 0.7, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 正面から見た開いた大きな本：白磁の表紙のふちと真鍮の角・紙の頁と青く光る文字。上に管理機の目、まわりに光の札の環

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    "......yYYy......",
    ".L...yLllLy...L.",
    "......yYYy......",
    "...l........l...",
    ".YwwwwwwwwwwwwY.",
    ".wPPPPPddPPPPPw.",
    ".wPIIPPddPIIPPw.",
    "LwPPPIPddPPPIPwL",
    ".wPIIPPddPIPPPw.",
    ".wPPPIIddPPIIPw.",
    ".wPIPPPddPPPPIw.",
    ".wPPPPPddPPPPPw.",
    ".YwwwwwddwwwwwY.",
    "...l........l...",
    ".L............L.",
    "................",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_index_tome, "staff", grimoire_display, "索環の大魔導書（ウィザード・13階の祈願の★5）",
          "白磁の表紙の大きな魔導書と、上に浮かぶ管理機の目\nまわりをめぐる光の札の環・舞い上がる光の頁")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_index_tome"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), pg.PorcelainWeaponPainter, credit=CREDIT)
    # 持ち物の絵は、export_geo_weapon が textures/item/<名前>_icon.png に書く
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f13_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（13階の祈願の★5）・Lv58", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f13_sheet.png"), "13階の祈願の★5（索環の大魔導書）",
                   "ユニーク・ウィザード・Lv58｜12月1日【補完】：11階からの武器は GeckoLib（管理機の目・光の札の索引の環・舞い上がる光の頁）",
                   rows, palette=pg.palette())
    print("ok")


if __name__ == "__main__":
    main()
