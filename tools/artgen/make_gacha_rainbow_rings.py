"""20階の祈願の★5：ガチャ限のユニーク武器「虹環の誓剣」（ナイト。12月8日【補完】）。

  python3 tools/artgen/make_gacha_rainbow_rings.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only rainbow_ring_oath_sword_icon で、持ち物の絵を32×32に）

形の決め方【補完】：Phase 0-A 6章のリンク・コア（内側から光る結晶の球。12の細い環が、それぞれ違う角度・速さで回る。再起動のあとは
虹色の光を放つ）と、エンディングで十二の環がひとつずつ灯ったところを、鍔に抱いた誓剣にした。11月30日のご指示「11層からは魔法使いの
武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、ユニーク（専用モデルと専用エフェクト）
なので、暁光の灯台剣（コモン）より一段大きく、光らせて動かす：
  - 刃：透きとおった結晶の刃（うすい藤色の白。左のふちが明るく、斜めの面の線と、うすい虹のつや）。刃の芯を、虹の七つの色の光の
        筋が、根もとから切っ先へ順に灯ってのぼる（虹が刃をのぼる）
  - 鍔：暁の金の横木（刻み）と、両はしの、上へ反る金の爪。横木の上に白殻の台
  - コア：台の上に浮かぶ、内側から光る結晶の球（白と、うすい虹のつや）
  - 十二の環：コアのまわりに、光の点でできた十二の細い環（虹の十二の色。赤から、橙・山吹・黄・若草・緑・青緑・空・青・藍・菫・桃）。
        環ごとに傾きが違い、それぞれ違う速さと向きで、刃のまわりをめぐる。はじめはコアの中にしまわれていて、ひとつずつ広がって
        灯り、十二そろうとコアが強く光り、しばらくして、またみなコアへ帰る（8秒）
  - 柄：虚空の藍を巻いた握りと、暁の金の柄頭・柄頭の小さな光の粒
  - 振るうと：コアが大きく光り、十二の環がいっせいに大きく広がり、虹の筋がいっせいに灯る
暁光の灯台剣（鍔の灯台の灯室）・十二灯大剣（藍の円盤の十二の灯）・14階の同心の大剣（鍔の三つの輪）と重ならないよう、透きとおった刃を
のぼる虹と、コアの球からひとつずつ広がる、光の点の十二の環にした（環は、Java 版と GeckoLib で x の向きが逆になっても同じに
見えるよう、まわる向きも左右で同じ数にした）。座標の決め方・書き出し方・塗り方は tools/artgen/make_dawnlight_gear.py と同じ
（持ち方の値は、ほかの剣と同じ）。仕様書：docs/gear/gacha_f20.md
"""
import colorsys
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_dawnlight_gear as dl  # noqa: E402
from materials import RAMPS, hexc, pick  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, spin, weapons_hold_sheet  # noqa: E402
from make_forged_iron_gear import glow_pick  # noqa: E402
from icon_kit import IconKit  # noqa: E402

NAME = "rainbow_ring_oath_sword"
CREDIT = "AMEMARU: 20階の祈願の★5「虹環の誓剣」（12月8日。tools/artgen/make_gacha_rainbow_rings.py で生成）"
IDLE = 8.0
#: コアの球のまん中（Java の座標）
CORE = (8.0, 7.0, 8.0)
#: 十二の環の半径・点の数
RING_R = 2.7
RING_DOTS = 8
#: 環がひとつずつ灯るはじめの秒と間・みなコアへ帰る秒
RING_FROM = 0.5
RING_STEP = 0.4
RING_BACK = 6.8
#: 虹の筋（刃の芯。根もとから七つ）の色の番号と、のぼるはじめの秒と間
STRIP_HUES = (0, 1, 3, 5, 7, 9, 10)
STRIP_Y0 = 10.0
STRIP_FROM = (0.3, 4.3)
STRIP_STEP = 0.22

#: 虹の十二の色（固有スキルの演出〈UniqueSkillFx の RAINBOW〉と同じ順）
RAINBOW = ("#FF6B6B", "#FF9A5A", "#FFC45A", "#FFE66B", "#C8F06B", "#7EE68A", "#5FE0C8", "#6BD4FF", "#7FA8FF", "#A08CFF",
           "#D08CFF", "#FF8CD0")


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 透きとおった結晶の刃（うすい藤色の白）
    "rr_crystal": ramp("#7C82A6", "#9399BC", "#AEB4D2", "#C7CCE4", "#DCE0F2", "#EDEFFA", "#FCFCFF"),
})
#: コアの球（白と、うすい虹のつや。光る）
CORE_GLOW = ramp("#C8C0E8", "#DAD4F2", "#E9E5F9", "#F4F2FD", "#FBFAFF", "#FFFFFF")


def hue_glow(k):
    """虹の k 番目の色の、光る色の段（暗い 0 → 明るい 5）。"""
    r, g, b = hexc(RAINBOW[k])
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    out = []
    for t in range(6):
        ss = max(0.12, s * (1.15 - 0.17 * t))
        vv = min(1.0, v * (0.78 + 0.06 * t))
        rr, gg, bb = colorsys.hsv_to_rgb(h, min(1.0, ss), vv)
        out.append((int(round(rr * 255)), int(round(gg * 255)), int(round(bb * 255)), 255))
    return out


HUE_GLOWS = [hue_glow(k) for k in range(12)]


class RainbowPaint:
    """虹環の誓剣の塗り方（結晶の刃・コアの球・虹の十二の色）。"""

    def paint_rr_crystal(self, c):
        """透きとおった結晶の刃：面取りの明るさ・斜めの面の線（ななめにならぶ、少し暗い筋）・edge の向きのふちを明るく・
        前と裏の面に、うすい虹のつや（上へ行くほど色が替わる）。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.7) + self.bevel(c, up=1.0, down=0.9) + (self.tex(c, 4101) - 0.5) * 0.16
        if side and c.W >= 2 and c.H >= 3 and (c.i + c.j) % 4 == 0:
            tone -= 0.7
        if tags.get("edge") and side and d[tags["edge"]] == 0:
            tone += 1.1
        col = pick(RAMPS["rr_crystal"], tone)
        if c.face.d in ("front", "back") and c.H >= 3:
            k = int(((c.H - 1 - c.j) / max(1, c.H - 1)) * 11.99) % 12
            tint = hexc(RAINBOW[k])
            mix = 0.13
            col = tuple(int(round(col[n] * (1.0 - mix) + tint[n] * mix)) for n in range(3)) + (255,)
        return col

    def paint_rr_core(self, c):
        """コアの球（光る）：まん中ほど明るく、ふちに、うすい虹のつや。"""
        tone = self.glow_tone(c, 3.2, 4111)
        col = glow_pick(CORE_GLOW, tone)
        d = c.edge_dist()
        if min(d.values()) == 0 and c.W >= 2 and c.H >= 2:
            k = (c.i * 5 + c.j * 3 + self.eid(c)) % 12
            tint = hexc(RAINBOW[k])
            col = tuple(int(round(col[n] * 0.7 + tint[n] * 0.3)) for n in range(3)) + (255,)
        return col

    def paint_rr_hue(self, c):
        """虹の十二の色のひとつ（光る。tags の hue で色を選ぶ）。"""
        return glow_pick(HUE_GLOWS[c.el.tags.get("hue", 0) % 12], self.glow_tone(c, 3.4, 4121))


class RainbowWeaponPainter(RainbowPaint, dl.DawnWeaponPainter):
    pass


def at(t):
    return "%.2f" % t


def ring_dot(k, j):
    """k 番目の環の j 番目の点（コアのまん中からのずれ。Java の座標）。環は、水平の円を、環ごとの傾き（x のまわり）と向き（y の
    まわり）でまわしたもの。"""
    tilt = math.radians(28.0 + 44.0 * ((k * 5) % 12) / 11.0)
    turn = math.radians(k * 30.0)
    radius = RING_R + 0.08 * (k % 3)
    t = 2.0 * math.pi * j / RING_DOTS + k * 0.37
    x, y, z = math.cos(t) * radius, 0.0, math.sin(t) * radius
    y, z = y * math.cos(tilt) - z * math.sin(tilt), y * math.sin(tilt) + z * math.cos(tilt)
    x, z = x * math.cos(turn) + z * math.sin(turn), -x * math.sin(turn) + z * math.cos(turn)
    return x, y, z


def ring_frames(k):
    """k 番目の環：はじめはコアにしまわれ（小さく）、ひとつずつ広がって灯り、RING_BACK 秒にみなコアへ帰る。"""
    t_on = RING_FROM + RING_STEP * k
    small, big = [0.22] * 3, [1.0] * 3
    frames = {"0.0": small, at(t_on): small, at(t_on + 0.18): [1.18] * 3, at(t_on + 0.36): big,
              at(RING_BACK): big, at(RING_BACK + 0.45): small, at(IDLE): small}
    return dict(sorted(frames.items(), key=lambda kv: float(kv[0])))


def build_rainbow_ring_sword():
    w = Weapon(NAME, 64, 64)
    cx, cy, cz = CORE
    w.bone("root", (8, 2, 8))
    w.bone("core", CORE, parent="root")
    for k in range(12):
        w.bone(f"ring_{k}", CORE, parent="root")
    for i in range(len(STRIP_HUES)):
        w.bone(f"strip_{i}", (8.0, STRIP_Y0 + 2 * i + 1.0, 8.0), parent="root")

    # 柄頭（暁の金と、小さな光の粒）・握り（虚空の藍を巻く）・握りの金の輪
    w.box("root", "pommel", (7, -5, 7), (2, 1, 2), "dl_gold", inflate=0.05, tags={"base": 4.4, "notch": True})
    w.centered("root", "pommel_mote", (8, -5.6, 8), (1, 1, 1), "rr_core", inflate=-0.1, rot_deg=45, axis="y", glow=True,
               tags={"base": 3.6})
    w.box("root", "grip", (7.5, -4, 7.5), (1, 7, 1), "dl_void", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2.5, 7), (2, 1, 2), "dl_gold", inflate=-0.25, tags={"base": 4.8})
    # 鍔：暁の金の横木（刻み）と、両はしの上へ反る金の爪・横木の上の白殻の台
    w.box("root", "guard", (3.5, 3.5, 7), (9, 1, 2), "dl_gold", inflate=-0.02, tags={"base": 4.2, "notch": True})
    for side in (-1, 1):
        w.centered("root", f"guard_claw_{side}", (8 + side * 4.6, 4.9, 8), (1, 2, 1), "dl_gold", inflate=-0.08, rot_deg=-side * 28,
                   axis="z", tags={"base": 4.8})
    w.box("root", "cradle", (6, 4.5, 6.5), (4, 1, 3), "dl_shell", inflate=-0.1, tags={"base": 4.6, "trim": "dl_gold"})
    for side in (-1, 1):
        w.centered("root", f"cradle_prong_{side}", (8 + side * 1.6, 5.7, 8), (1, 2, 1), "dl_gold", inflate=-0.3,
                   rot_deg=-side * 18, axis="z", tags={"base": 5.0})
    # コアの球（内側から光る結晶：二つの箱を45度ずらして重ね、まん中に明るい芯）
    w.centered("core", "core_a", CORE, (2, 2, 2), "rr_core", inflate=0.05, glow=True, tags={"base": 3.4})
    w.centered("core", "core_b", CORE, (2, 2, 2), "rr_core", inflate=-0.12, rot_deg=45, axis="y", glow=True, tags={"base": 3.8})
    w.centered("core", "core_in", CORE, (1, 1, 1), "rr_core", inflate=0.25, rot_deg=45, axis="z", glow=True, tags={"base": 4.8})
    # 十二の環（光の点。環ごとに虹の色）
    for k in range(12):
        for j in range(RING_DOTS):
            dx, dy, dz = ring_dot(k, j)
            w.centered(f"ring_{k}", f"ring_{k}_{j}", (cx + dx, cy + dy, cz + dz), (1, 1, 1), "rr_hue", inflate=-0.31, glow=True,
                       tags={"hue": k, "base": 3.6})
    # 刃：透きとおった結晶（左のふちが明るい）・根もとの金の帯・細くなる切っ先
    w.box("root", "ricasso", (7, 8.6, 7.5), (2, 1, 1), "dl_gold", inflate=0.06, tags={"base": 4.6})
    w.box("root", "blade", (6.5, 9.6, 7.5), (3, 14, 1), "rr_crystal", tags={"base": 4.7, "edge": "left"})
    w.box("root", "blade_up", (7, 23.6, 7.5), (2, 2, 1), "rr_crystal", inflate=-0.04, tags={"base": 5.0, "edge": "left"})
    w.box("root", "tip", (7.5, 25.6, 7.5), (1, 2, 1), "rr_crystal", inflate=-0.12, tags={"base": 5.5})
    # 虹の筋（刃の芯を、前と裏へ少しはみ出して通る七つ）
    for i, hue in enumerate(STRIP_HUES):
        w.box(f"strip_{i}", f"strip_{i}", (7.5, STRIP_Y0 + 2 * i, 7.0), (1, 2, 2), "rr_hue", inflate=-0.22, glow=True,
              tags={"hue": hue, "base": 3.8})

    # ふだん：十二の環が、それぞれ違う向きと速さで刃のまわりをめぐり、ひとつずつ広がって灯る。十二そろうとコアが強く光り、
    # RING_BACK 秒にみなコアへ帰る。虹の筋は、根もとから切っ先へ順に灯ってのぼる（8秒に二度）
    idle = {}
    for k in range(12):
        turns = 1 if k % 4 in (0, 3) else 2
        sign = 1 if k % 2 == 0 else -1
        idle[f"ring_{k}"] = {"rotation": spin("y", IDLE, turns=turns, sign=sign)["rotation"], "scale": ring_frames(k)}
    lit = RING_FROM + RING_STEP * 11 + 0.36
    core = {"0.0": [1, 1, 1]}
    for k in range(12):
        t = RING_FROM + RING_STEP * k
        core[at(t)] = [1.12, 1.12, 1.12]
        core[at(t + 0.15)] = [1, 1, 1]
    core.update({at(lit + 0.1): [1.75, 1.75, 1.75], at(lit + 0.45): [1, 1, 1], at(RING_BACK + 0.45): [1.3, 1.3, 1.3],
                 at(RING_BACK + 0.75): [1, 1, 1], at(IDLE): [1, 1, 1]})
    idle["core"] = {"scale": dict(sorted(core.items(), key=lambda kv: float(kv[0])))}
    for i in range(len(STRIP_HUES)):
        times = [t0 + STRIP_STEP * i for t0 in STRIP_FROM]
        idle[f"strip_{i}"] = dl.flashes(times, IDLE, big=1.7, small=1.0, width=0.2)

    # 振るうと：コアが大きく光り、十二の環がいっせいに大きく広がり、虹の筋がいっせいに灯る
    use = {"core": {"scale": {"0.0": [1, 1, 1], "0.12": [2.1, 2.1, 2.1], "0.6": [1, 1, 1]}}}
    for k in range(12):
        use[f"ring_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.1": [1.45, 1.45, 1.45], "0.45": [1.1, 1.1, 1.1], "0.6": [1, 1, 1]}}
    for i in range(len(STRIP_HUES)):
        t = 0.03 + 0.03 * i
        use[f"strip_{i}"] = {"scale": {"0.0": [1, 1, 1], at(t): [1.9, 1.9, 1.9], at(t + 0.3): [1, 1, 1], "0.6": [1, 1, 1]}}
    return w, anim(w.name, IDLE, idle, 0.6, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 左下の柄から右上の切っ先へ。透きとおった結晶の刃（芯に、根もとの赤から切っ先の菫へ、虹の筋）。鍔のまん中に、白いコアの球と、
# それを囲む虹の八つの色の環（十二の環を、絵の小ささに合わせて、ひとつの虹の環に）。鍔は、刃に直角の暁の金の横木。柄は虚空の藍と、
# 暁の金の柄頭（形を式で描くと、環の点がとぎれて読めなかったので、文字の並びで描いた）

PAL = {
    # 結晶の刃（明るい・影）
    "S": "#FCFCFF", "s": "#C7CCE4",
    # 暁の金（明るい・中）
    "G": "#F8D898", "g": "#D6963E",
    # 虚空の藍
    "v": "#2B2B5A",
    # コア（白）
    "C": "#FFFFFF",
    # 虹（赤・橙・黄・緑・空・青・菫・桃）
    "1": "#FF6B6B", "2": "#FF9A5A", "3": "#FFE66B", "4": "#7EE68A", "5": "#6BD4FF", "6": "#7F8CFF", "7": "#D08CFF",
    "8": "#FF8CD0",
}


def icon_rows():
    """16×16 の文字の並び。"""
    return [
        "................",
        "..............SS",
        ".............S7s",
        "............S6s.",
        "...........S5s..",
        "..........S4s...",
        ".........S3s....",
        "..G.....S2s.....",
        "...g...S1s......",
        "....g12g........",
        "....8CC3........",
        "....7CC4........",
        "....v65g........",
        "...v....g.......",
        "..v......G......",
        ".G..............",
    ]


KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join(icon_rows()))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_rainbow_ring_sword, "sword", lambda: java_display("sword"), "虹環の誓剣（ナイト）",
          "結晶の刃と、芯をのぼる虹の七色\n鍔のコアの球と、十二の環\n（光の点の環。違う傾きでめぐる）")


def palette():
    return [("結晶の刃・暁の金・虚空の藍", [RAMPS["rr_crystal"][i] for i in (1, 3, 5)] + [RAMPS["dl_gold"][i] for i in (2, 4, 6)]
             + [RAMPS["dl_void"][i] for i in (2, 4)]),
            ("コアの球（光る）", [CORE_GLOW[i] for i in (0, 2, 5)]),
            ("十二の環の虹の色（光る）", [HUE_GLOWS[k][3][:3] for k in range(12)])]


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_rainbow_rings"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), RainbowWeaponPainter, credit=CREDIT)
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f20_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（20階の祈願の★5）・Lv86", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f20_sheet.png"), "20階の祈願の★5（虹環の誓剣）",
                   "ユニーク・ナイト・Lv86｜12月8日【補完】：11階からの武器は GeckoLib（透きとおった刃をのぼる虹・鍔のコアの球と、"
                   "ひとつずつ広がって灯る十二の環）", rows, palette=palette())
    import shutil
    for name in ("gacha_f20_sheet.png", "gacha_f20_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
