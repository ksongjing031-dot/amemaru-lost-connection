"""16階の祈願の★5：ガチャ限のユニーク武器「風見の鈴杖」（ヒーラー。12月6日【補完】）。

  python3 tools/artgen/make_gacha_weathervane.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only weathervane_bell_icon で、持ち物の絵を32×32に）

形の決め方【補完】：16階「天空の回廊」の風見の島で、白い柱の上に立っていた金の風見を、鈴杖の頭に移したもの。0-A 16階の
「誰かが残って橋を支え、仲間を先へ送る」と、天門の双翼の「対の契り」（墜ちた片方を、もう片方が呼び戻す）を、風見の鈴が
呼ぶ風（倒れた仲間を呼び戻し、癒した仲間の背を押す追い風）に写した。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、天輝の鍵鈴杖（コモン。頭の上が y 25.5）より一段大きく（風見の上の日の玉が y 30）、
光らせて動かす：
  - 柄：白金の柄と、空色の布を巻いた握り（金の輪）。下のはしに金の石突き
  - 白い柱：金の台と、白金の柱・金の柱頭と白金の板（風見の島の白い柱を小さくしたもの）。柱のまわりを、上昇気流の淡い青緑の
            細い輪が二つ、のぼっては消える
  - 方角の腕：柱頭の上に、金の十字の腕（四方の先に、光る金の古代文字の点）
  - 風見：金の軸の上で、金の矢がまわる。矢じりは金のひし形、矢の尾に白い旗（先駆けの風の白い旗。二枚に分かれた燕の尾）。
          軸の上に、光る日の玉。矢じりの先に光の糸で鈴（白金の鈴・金のふち・光る舌）が下がる
  - ふだん：風見が、風を探すように左右に揺れ（6秒）、旗がはためき、鈴がゆれる。上昇気流の輪が、柱にそってのぼっては消える
  - 使ったとき：風見が二回まわり、鈴が大きくゆれて舌が光り、上昇気流の輪が広がる。日の玉が強く光る
天輝の鍵鈴杖（鍵の形）・天輝の橋剣（浮き板と台）・双翼の外套（白と灰の翼）と重ならないよう、翼と浮き板と鍵は使わない。
座標と持ち方は、ほかの鈴杖と同じ（柄のまん中が x 8・z 8、握りが y 0〜6。持ち方はオーロラ氷の鈴杖の書き出した値）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_skyglow_gear as sk  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, spin, weapons_hold_sheet  # noqa: E402
from make_halo_gear import seg_ring  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from skyglow_icons import PAL  # noqa: E402

NAME = "weathervane_bell"
CREDIT = "AMEMARU: 16階の祈願の★5「風見の鈴杖」（12月6日。tools/artgen/make_gacha_weathervane.py で生成）"
#: 風見の軸のまん中（矢の高さ）と、矢の左右のはし（矢じりは左＝一人称で画面のまん中の側、白い旗の尾は右）
VANE = (8.0, 29.0, 8.0)
ARROW_L, ARROW_R = 1.0, 16.0
#: 矢じりのまん中と、その下に下がる鈴のつり元
HEAD = (ARROW_L - 0.6, VANE[1], 8.0)
BELL = (HEAD[0], VANE[1] - 1.4, 8.0)
#: 風見の上の日の玉
SUN = (8.0, 32.4, 8.0)
#: 柱に巻く光の糸（らせん。下の y・上の y・半径・ひと巻きの数・点の数）
HELIX = (13.6, 21.6, 1.95, 1.75, 14)
HIDE = [0.01, 0.01, 0.01]


def build_weathervane():
    w = Weapon(NAME, 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("gust_a", (8, 15, 8), parent="root")
    w.bone("gust_b", (8, 15, 8), parent="root")
    w.bone("helix", (8, 17.6, 8), parent="root")
    w.bone("vane", VANE, parent="root")
    w.bone("flag", (ARROW_R - 1.4, VANE[1] + 0.5, 8.0), parent="vane")
    w.bone("bell", BELL, parent="vane")
    w.bone("sun", SUN, parent="root")
    # 柄：金の石突き・白金の柄・空色の布を巻いた握り（金の輪）・金の節
    w.box("root", "foot", (7, -10, 7), (2, 2, 2), "sk_gold", inflate=-0.25, tags={"base": 4.4})
    w.box("root", "foot_tip", (7.5, -11, 7.5), (1, 1, 1), "sk_gold", inflate=-0.2, tags={"base": 3.8})
    w.box("root", "shaft", (7.5, -8, 7.5), (1, 21, 1), "sk_plat", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "sk_sky", inflate=-0.3, tags={"wrap": True, "base": 3.4})
    w.box("root", "grip_ring_b", (7, -0.7, 7), (2, 1, 2), "sk_gold", inflate=-0.22, tags={"base": 4.4})
    w.box("root", "grip_ring_t", (7, 5.7, 7), (2, 1, 2), "sk_gold", inflate=-0.22, tags={"base": 4.4})
    w.box("root", "node", (7, 8, 7), (2, 2, 2), "sk_gold", inflate=-0.3, tags={"base": 4.6})
    # 白い柱：金の台・白金の柱（金の帯ふたつ）・金の柱頭と白金の板・金の丸屋根
    w.box("root", "plinth", (6, 12, 6), (4, 1, 4), "sk_gold", inflate=-0.12, tags={"base": 4.2, "lines": True})
    w.box("root", "column", (6.5, 13, 6.5), (3, 9, 3), "sk_plat", inflate=-0.05, tags={"base": 5.5, "panel": True})
    for k, y in enumerate((15, 19)):
        w.box("root", f"band_{k}", (6.5, y, 6.5), (3, 1, 3), "sk_gold", inflate=0.02, tags={"base": 4.4})
    w.box("root", "capital", (6, 22, 6), (4, 1, 4), "sk_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "abacus", (5.5, 23, 5.5), (5, 1, 5), "sk_plat", inflate=-0.15, tags={"base": 5.2, "trim_top": "sk_gold"})
    w.box("root", "dome", (6.5, 24, 6.5), (3, 1, 3), "sk_gold", inflate=-0.1, tags={"base": 4.8})
    # 柱に巻く光の糸（らせん）
    y0, y1, radius, turns, count = HELIX
    for k in range(count):
        t = k / (count - 1)
        a = math.radians(360.0 * turns * t)
        pos = (8.0 + math.cos(a) * radius, y0 + (y1 - y0) * t, 8.0 + math.sin(a) * radius)
        w.centered("helix", f"thread_{k}", pos, (1, 1, 1), "sk_light", inflate=-0.33, glow=True, tags={"base": 3.0})
    # 上昇気流の細い輪（柱のまわり。のぼっては消える）
    seg_ring(w, "gust_a", "gust_a", (8, 15, 8), 3.1, 14, plane="xz", mat="sk_wind", glow=True, thick=0.3, base=3.4)
    seg_ring(w, "gust_b", "gust_b", (8, 15, 8), 2.7, 12, plane="xz", mat="sk_wind", glow=True, thick=0.3, base=3.8)
    # 方角の腕：金の十字と、四方の先の光る古代文字の札
    w.centered("root", "arm_x", (8, 25.6, 8), (9, 1, 1), "sk_gold", inflate=-0.28, tags={"base": 4.4})
    w.centered("root", "arm_z", (8, 25.6, 8), (1, 1, 9), "sk_gold", inflate=-0.28, tags={"base": 4.2})
    for k, (x, z) in enumerate(((3.6, 8.0), (12.4, 8.0), (8.0, 3.6), (8.0, 12.4))):
        w.centered("root", f"plate_{k}", (x, 25.6, z), (1, 1, 1), "sk_gold", inflate=0.08, tags={"base": 5.0})
        w.centered("root", f"letter_{k}", (x, 25.6, z), (1, 1, 1), "sk_sun", inflate=0.14, glow=True, tags={"base": 3.0})
    # 風見の軸と、上の日の玉（光る芯と、縦と横にのびる光の筋）
    w.centered("root", "spindle", (8, 28.5, 8), (1, 7, 1), "sk_gold", inflate=-0.28, tags={"base": 4.6})
    w.centered("sun", "sun", SUN, (2, 2, 2), "sk_sun", inflate=-0.2, glow=True, tags={"base": 3.6})
    w.centered("sun", "sun_ray_v", SUN, (1, 4, 1), "sk_sun", inflate=-0.36, glow=True, tags={"base": 4.2})
    w.centered("sun", "sun_ray_h", SUN, (4, 1, 1), "sk_sun", inflate=-0.36, glow=True, tags={"base": 4.2})
    # 風見の矢：金の矢と、軸の輪・矢じり（金のひし形と光る芯）・矢じりの根もとの返し
    w.centered("vane", "arrow", ((ARROW_L + ARROW_R) / 2.0, VANE[1], 8), (int(ARROW_R - ARROW_L), 1, 1), "sk_gold",
               inflate=-0.26, tags={"base": 4.6})
    w.centered("vane", "hub", (8, VANE[1], 8), (2, 2, 2), "sk_gold", inflate=-0.35, tags={"base": 5.0})
    w.centered("vane", "head", HEAD, (3, 3, 1), "sk_gold", inflate=-0.1, rot_deg=45, axis="z", tags={"base": 4.9})
    w.centered("vane", "head_core", HEAD, (1, 1, 1), "sk_light", inflate=0.0, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.4})
    for k, dy in enumerate((0.9, -0.9)):
        w.centered("vane", f"barb_{k}", (ARROW_L + 1.6, VANE[1] + dy, 8), (2, 1, 1), "sk_gold", inflate=-0.3,
                   rot_deg=-30 if dy > 0 else 30, axis="z", tags={"base": 4.4})
    # 矢の尾の白い旗（先駆けの風の白い旗。二枚に分かれた燕の尾。金の旗竿）
    w.centered("vane", "flag_pole", (ARROW_R - 1.6, VANE[1] + 1.8, 8), (1, 4, 1), "sk_gold", inflate=-0.34, tags={"base": 4.4})
    w.centered("flag", "flag_main", (ARROW_R - 0.4, VANE[1] + 2.2, 8), (3, 4, 1), "sk_cloud", inflate=-0.1, tags={"base": 5.4})
    # 燕の尾：旗の上と下のはしだけが、右へのびる（まん中に切れこみ）
    w.centered("flag", "flag_tail_u", (ARROW_R + 2.1, VANE[1] + 3.75, 8), (2, 1, 1), "sk_cloud", inflate=-0.06, tags={"base": 5.2})
    w.centered("flag", "flag_tail_d", (ARROW_R + 2.1, VANE[1] + 0.65, 8), (2, 1, 1), "sk_cloud", inflate=-0.06, tags={"base": 5.0})
    w.centered("flag", "flag_seam", (ARROW_R - 1.4, VANE[1] + 2.2, 8), (1, 4, 1), "sk_gold", inflate=-0.36, tags={"base": 4.8})
    # 矢じりの下に下がる鈴：光の糸・白金の鈴（大きめ）・金のふち・光る舌
    bx, by, bz = BELL
    w.centered("bell", "hanger", (bx, by - 0.1, bz), (1, 1, 1), "sk_gold", inflate=-0.28, tags={"base": 4.6})
    w.centered("bell", "cord", (bx, by - 1.1, bz), (1, 2, 1), "sk_light", inflate=-0.38, glow=True, tags={"base": 3.0})
    w.centered("bell", "bell_top", (bx, by - 2.4, bz), (2, 1, 2), "sk_plat", inflate=-0.1, tags={"base": 5.4})
    w.centered("bell", "bell_body", (bx, by - 3.8, bz), (3, 2, 3), "sk_plat", inflate=-0.1, tags={"base": 5.2})
    w.centered("bell", "bell_lip", (bx, by - 5.2, bz), (4, 1, 4), "sk_plat", inflate=-0.2, tags={"base": 4.8, "trim": "sk_gold"})
    w.centered("bell", "clapper", (bx, by - 5.8, bz), (1, 1, 1), "sk_light", inflate=-0.05, glow=True, tags={"base": 3.4})

    # ふだん（6秒）：風見が、風を探すように左右に揺れる（始めと終わりが同じ向き）。旗がはためき、鈴がゆれる。
    # 上昇気流の輪が、柱にそってのぼっては消える（二つが半分ずつずれて）。光の糸のらせんが、ゆっくり回る
    idle = {
        "vane": {"rotation": {"0.0": [0, 0, 0], "1.5": [0, 35, 0], "3.0": [0, -20, 0], "4.5": [0, 12, 0], "6.0": [0, 0, 0]}},
        "flag": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 18, 0], "1.0": [0, -6, 0], "1.5": [0, 14, 0], "2.0": [0, 0, 0],
                              "2.5": [0, 18, 0], "3.0": [0, -6, 0], "3.5": [0, 14, 0], "4.0": [0, 0, 0], "4.5": [0, 18, 0],
                              "5.0": [0, -6, 0], "5.5": [0, 14, 0], "6.0": [0, 0, 0]}},
        "bell": {"rotation": {"0.0": [0, 0, 0], "0.75": [0, 0, 9], "1.5": [0, 0, 0], "2.25": [0, 0, -9], "3.0": [0, 0, 0],
                              "3.75": [0, 0, 9], "4.5": [0, 0, 0], "5.25": [0, 0, -9], "6.0": [0, 0, 0]}},
        "sun": {"scale": {"0.0": [1, 1, 1], "1.5": [1.35, 1.35, 1.35], "3.0": [1, 1, 1], "4.5": [1.35, 1.35, 1.35], "6.0": [1, 1, 1]}},
        "helix": spin("y", 6.0),
    }
    # 上昇気流の輪のひとめぐり（3秒。6秒のあいだに2回）：(この輪が出てからの秒, 大きさ, 上への高さ)
    gust = ((0.0, 0.5, 0.0), (1.2, 1.15, 3.5), (2.4, 1.3, 6.0), (2.9, 0.01, 7.0), (3.0, 0.5, 0.0))

    def gust_at(dt):
        """ひとめぐりの dt 秒の (大きさ, 高さ)（となりの点のあいだは、まっすぐにつなぐ）。"""
        dt %= 3.0
        for (t0, s0, y0), (t1, s1, y1) in zip(gust, gust[1:]):
            if t0 <= dt <= t1:
                f = 0.0 if t1 == t0 else (dt - t0) / (t1 - t0)
                return s0 + (s1 - s0) * f, y0 + (y1 - y0) * f
        return gust[0][1], gust[0][2]

    for bone, phase in (("gust_a", 0.0), ("gust_b", 1.5)):
        times = {0.0, 6.0}
        for k in range(2):
            for dt, _s, _y in gust[:-1]:
                times.add(round((phase + 3.0 * k + dt) % 6.0, 2))
        frames_s, frames_p = {}, {}
        for t in sorted(times):
            sc, y = gust_at(t - phase)
            frames_s["%.2f" % t] = [round(sc, 4)] * 3
            frames_p["%.2f" % t] = [0, round(y, 4), 0]
        idle[bone] = {"scale": frames_s, "position": frames_p}
    # 使ったとき（0.8秒）：風見が二回まわり、鈴が大きくゆれて舌が光り、上昇気流の輪が広がる。日の玉が強く光る
    use = {
        "vane": {"rotation": {"0.0": [0, 0, 0], "0.4": [0, 400, 0], "0.8": [0, 720, 0]}},
        "flag": {"rotation": {"0.0": [0, 0, 0], "0.2": [0, 28, 0], "0.5": [0, 20, 0], "0.8": [0, 0, 0]}},
        "bell": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 28], "0.3": [0, 0, -20], "0.5": [0, 0, 10], "0.8": [0, 0, 0]},
                 "scale": {"0.0": [1, 1, 1], "0.15": [1.25, 1.25, 1.25], "0.8": [1, 1, 1]}},
        "sun": {"scale": {"0.0": [1, 1, 1], "0.12": [2.0, 2.0, 2.0], "0.8": [1, 1, 1]}},
        "helix": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, -360, 0]}},
        "gust_a": {"scale": {"0.0": [1, 1, 1], "0.3": [2.0, 2.0, 2.0], "0.7": HIDE, "0.8": [1, 1, 1]},
                   "position": {"0.0": [0, 0, 0], "0.3": [0, 4, 0], "0.7": [0, 8, 0], "0.8": [0, 0, 0]}},
        "gust_b": {"scale": {"0.0": [1, 1, 1], "0.2": [1.6, 1.6, 1.6], "0.6": HIDE, "0.8": [1, 1, 1]},
                   "position": {"0.0": [0, 0, 0], "0.2": [0, 2, 0], "0.6": [0, 6, 0], "0.8": [0, 0, 0]}},
    }
    return w, anim(w.name, 6.0, idle, 0.8, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 縦の鈴杖：上に金の風見（左に光る芯の矢じり・右に燕の尾の白い旗。軸の上に日の玉。立体と同じ向き）、矢じりの下に下がる鈴、
# その下に方角の腕の光る点と金の柱頭・金の帯の白い柱・金の台。下に空色の握り・白金の柄・金の石突き

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    ".......y........",
    "..GG...g....CCC.",
    ".GGLggggygggCC..",
    "..GG...g....CCC.",
    "..l...yGy.......",
    ".wWw..gGGg......",
    ".WWW..WWWv......",
    ".gLg..WWWv......",
    "......gggg......",
    "......WWWv......",
    "......gGGg......",
    ".......Ss.......",
    ".......Ss.......",
    ".......sd.......",
    ".......wv.......",
    ".......gg.......",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_weathervane, "bell_staff", lambda: java_display("bell_staff"), "風見の鈴杖（ヒーラー）",
          "白い柱の上でまわる金の風見と白い旗の尾\n矢じりの先に下がる鈴と、方角の腕\nのぼっては消える上昇気流の輪")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_weathervane"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), sk.SkyglowWeaponPainter, credit=CREDIT)
    # 持ち物の絵は、export_geo_weapon が textures/item/<名前>_icon.png に書く
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f16_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（16階の祈願の★5）・Lv70", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f16_sheet.png"), "16階の祈願の★5（風見の鈴杖）",
                   "ユニーク・ヒーラー・Lv70｜12月6日【補完】：11階からの武器は GeckoLib（白い柱の上でまわる金の風見・"
                   "矢じりの先の鈴・のぼっては消える上昇気流の輪）",
                   rows, palette=sk.palette())
    import shutil
    for name in ("gacha_f16_sheet.png", "gacha_f16_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
