"""14階の祈願の★5：ガチャ限のユニーク武器「同心の大剣」（ナイト。12月1日【補完】）。

  python3 tools/artgen/make_gacha_concentric.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only concentric_greatsword_icon で、持ち物の絵を32×32に）

形の決め方【補完】：同期体の集合コーラスの胸で、三つの輪が重なって回っていた「同期の核」を、鍔に抱いた大剣。
14階の「同期」（ひとつの声で歌う、たくさんの声）と「欠落の白」（溶けあった白い体）を、剣のまわりに写した。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、蒼環の隔壁大剣（コモン）より一段大きく、光らせて動かす：
  - 刃：溶けあった体のような白い幅広の刃（ふちは明るい鋼・まん中に黒い鋼の背）。根もとから三本の蒼い同期の糸が走り、
        刃の上のほうで一本に結ばれて、切っ先まで光る（三つの声が、ひとつの声になる）
  - 鍔：黒い鋼の丸い枠に抱かれた、蒼く光る同期の核（前と後ろに白いレンズ）と、左右へのびる白い腕
  - 鍔のまわり：大きさの違う三つの蒼い輪（同心の輪）。ふだんはばらばらの向きに回り、3秒ごとに、ひとつの面にそろって
               重なる（同心）。そろったとき、核が強く光る
  - 刃の上のほう：同期体の頭の上の輪と同じ、細い蒼い輪が浮かんで、ゆっくり回りながら上下する
  - 柄：同期服の銀白の布を巻いた柄と、すその白く光る玉
  - 使ったとき：三つの輪がそろったまま大きく広がって速く回り、核が強く光り、上の輪が高く上がる
座標と持ち方は、蒼環の隔壁大剣と同じ（握りのまん中が (8, 2, 8) あたり・刃が +y。make_halo_gear.py の座標と塗り方）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_halo_gear as hg  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, spin, weapons_hold_sheet  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from halo_icons import PAL  # noqa: E402

NAME = "concentric_greatsword"
CREDIT = "AMEMARU: 14階の祈願の★5「同心の大剣」（12月1日。tools/artgen/make_gacha_concentric.py で生成）"
CORE = (8.0, 9.0, 8.0)
#: 三つの輪の半径（内・中・外）
RADII = (3.2, 4.3, 5.4)
CROWN = (8.0, 29.0, 8.0)


def ring(w, bone, name, radius, count, lit_every):
    """水平（xz）の細い蒼い輪（光る白い節つき）。そろったときに、三つとも同じ面に重なる。"""
    hg.seg_ring(w, bone, name, CORE, radius, count, plane="xz", mat="hl_glow", thick=0.5, lit_every=lit_every,
                lit_mat="hl_blank", base=2.8)


def build_concentric():
    w = Weapon(NAME, 128, 64)
    w.bone("root", (8, 2, 8))
    w.bone("core", CORE, parent="root")
    for k in range(3):
        w.bone("ring_%d" % k, CORE, parent="root")
    w.bone("crown", CROWN, parent="root")
    # 柄：同期服の銀白の布を巻いた柄・黒い鋼の輪・すその白く光る玉と鋼の受け
    w.box("root", "pommel", (7, -6.6, 7), (2, 2, 2), "hl_steel", inflate=-0.15, tags={"base": 4.2})
    w.centered("root", "pommel_orb", (8, -7.4, 8), (1, 1, 1), "hl_blank", inflate=0.15, glow=True, tags={"base": 3.8})
    w.box("root", "grip", (7.5, -4.6, 7.5), (1, 10, 1), "hl_sync", inflate=0.14, tags={"wrap": True, "base": 4.2})
    w.box("root", "grip_ring_low", (7, -4.9, 7), (2, 1, 2), "hl_ink", inflate=-0.2, tags={"base": 3.6})
    w.box("root", "grip_ring", (7, 4.8, 7), (2, 1, 2), "hl_ink", inflate=-0.2, tags={"base": 3.6})
    w.box("root", "grip_thread", (7.5, -3.6, 7.0), (1, 8, 1), "hl_glow", inflate=-0.38, glow=True, tags={"base": 2.2})
    # 鍔：左右へのびる白い腕（先は鋼）と、黒い鋼の丸い枠（前を向く8つの板）
    w.box("root", "arm_l", (2.6, 8.3, 7.3), (4, 1, 1), "hl_white", inflate=0.2, tags={"base": 4.8})
    w.box("root", "arm_r", (9.4, 8.3, 7.3), (4, 1, 1), "hl_white", inflate=0.2, tags={"base": 4.8})
    w.box("root", "arm_tip_l", (1.6, 7.8, 7.3), (1, 2, 1), "hl_steel", inflate=0.1, tags={"base": 4.6})
    w.box("root", "arm_tip_r", (13.4, 7.8, 7.3), (1, 2, 1), "hl_steel", inflate=0.1, tags={"base": 4.6})
    for k in range(8):
        a = 45.0 * k + 22.5
        r = math.radians(a)
        w.centered("root", "frame_%d" % k, (8 + math.cos(r) * 2.1, 9 + math.sin(r) * 2.1, 8.0), (2, 1, 3), "hl_ink",
                   inflate=-0.05, rot_deg=a + 90, axis="z", tags={"base": 3.4})
    w.box("root", "frame_back", (6.5, 7.5, 7.6), (3, 3, 1), "hl_steel", inflate=-0.05, tags={"base": 3.6})
    # 同期の核（光る蒼）と、前と後ろの白いレンズ
    w.centered("core", "core", CORE, (2, 2, 2), "hl_glow", inflate=0.08, glow=True, tags={"base": 3.0})
    w.centered("core", "lens_f", (8, 9, 6.55), (1, 1, 1), "hl_blank", inflate=0.05, glow=True, tags={"base": 4.2})
    w.centered("core", "lens_b", (8, 9, 9.45), (1, 1, 1), "hl_blank", inflate=0.05, glow=True, tags={"base": 4.2})
    # 刃：白い幅広の刃（下から上へ、少しずつ細く）・明るい鋼のふち・黒い鋼の背
    blade = ((4.5, 11.0, 7, 8), (5.0, 19.0, 6, 8), (5.5, 27.0, 5, 6))
    for k, (x, y, width, h) in enumerate(blade):
        w.box("root", "blade_%d" % k, (x, y, 7.5), (width, h, 1), "hl_white", inflate=0.0, tags={"base": 4.6 - 0.1 * k})
        w.box("root", "edge_l_%d" % k, (x - 0.2, y, 7.5), (1, h, 1), "hl_steel", inflate=-0.08, tags={"base": 5.6})
        w.box("root", "edge_r_%d" % k, (x + width - 0.8, y, 7.5), (1, h, 1), "hl_steel", inflate=-0.08, tags={"base": 5.6})
    w.box("root", "spine", (7.5, 11.0, 7.5), (1, 22, 1), "hl_ink", inflate=0.06, tags={"base": 3.4, "lines": True})
    w.box("root", "root_band", (4.3, 10.4, 7.3), (8, 1, 1), "hl_ink", inflate=0.1, tags={"base": 3.6})
    for k, (dx, h) in enumerate(((1.0, 1), (1.5, 1), (2.0, 1), (2.5, 1))):
        tw = 5 - k
        w.box("root", "tip_%d" % k, (5.5 + 0.5 * k, 33.0 + k, 7.5), (tw, h, 1), "hl_white", inflate=-0.06 * (k + 1),
              tags={"base": 4.8 + 0.2 * k})
    w.box("root", "tip_4", (7.5, 37.0, 7.5), (1, 1, 1), "hl_white", inflate=-0.3, tags={"base": 5.6})
    # 三本の蒼い同期の糸：根もと（x 5.8・8・10.2）から、y 27 で一本に結ばれ、切っ先まで（前と後ろの面）
    for side, z in (("f", 7.36), ("b", 8.64)):
        for k, x0 in enumerate((5.8, 8.0, 10.2)):
            dx = 8.0 - x0
            dy = 15.0
            length = int(round(math.hypot(dx, dy)))
            ang = math.degrees(math.atan2(dx, dy))
            w.centered("root", "thread_%s_%d" % (side, k), (x0 + dx / 2.0, 12.0 + dy / 2.0, z), (1, length, 1), "hl_glow",
                       inflate=-0.36, rot_deg=-ang, axis="z", glow=True, tags={"base": 2.6})
        w.centered("root", "knot_%s" % side, (8.0, 27.0, z), (1, 1, 1), "hl_blank", inflate=-0.12, glow=True, tags={"base": 4.2})
        w.centered("root", "one_%s" % side, (8.0, 31.5, z), (1, 8, 1), "hl_glow", inflate=-0.34, glow=True, tags={"base": 3.4})
    # 同心の三つの輪（内・中・外）
    for k, (radius, count, lit) in enumerate(zip(RADII, (16, 20, 24), (4, 5, 6))):
        ring(w, "ring_%d" % k, "ring_%d" % k, radius, count, lit)
    # 刃の上のほうに浮かぶ、同期体の頭の上の輪
    hg.seg_ring(w, "crown", "crown", CROWN, 2.4, 14, plane="xz", mat="hl_glow", thick=0.45, lit_every=7, lit_mat="hl_blank",
                base=3.2)

    # ふだん：内の輪は x のまわり・中の輪は z のまわりに回り、外の輪は水平のまま回る。3秒ごとに（0秒と3秒）三つとも水平に
    # そろって重なり（同心）、そのとき核が強く光る
    hold = {"0.0": 0, "0.4": 0, "2.6": 180, "3.4": 180, "5.6": 360, "6.0": 360}

    def turn(axis, sign):
        k = {"x": 0, "y": 1, "z": 2}[axis]
        keys = {}
        for t, v in hold.items():
            vec = [0, 0, 0]
            vec[k] = v * sign
            keys[t] = vec
        return {"rotation": keys}

    flash = {"0.0": [1.7, 1.7, 1.7], "0.4": [1, 1, 1], "2.8": [1, 1, 1], "3.0": [1.7, 1.7, 1.7], "3.4": [1, 1, 1],
             "5.8": [1, 1, 1], "6.0": [1.7, 1.7, 1.7]}
    idle = {
        "ring_0": turn("x", 1),
        "ring_1": turn("z", -1),
        "ring_2": spin("y", 6.0, turns=2),
        "core": {"scale": flash},
        "crown": {"rotation": spin("y", 4.0, sign=-1)["rotation"],
                  "position": {"0.0": [0, 0, 0], "1.5": [0, 0.8, 0], "3.0": [0, 0, 0], "4.5": [0, 0.8, 0], "6.0": [0, 0, 0]}},
    }
    # 使ったとき：三つの輪がそろったまま大きく広がって速く回る・核が強く光る・上の輪が高く上がる
    use = {
        "ring_0": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 360, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.2": [1.5, 1, 1.5], "0.7": [1, 1, 1]}},
        "ring_1": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, -540, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.25": [1.6, 1, 1.6], "0.7": [1, 1, 1]}},
        "ring_2": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.3": [1.7, 1, 1.7], "0.7": [1, 1, 1]}},
        "core": {"scale": {"0.0": [1, 1, 1], "0.12": [2.2, 2.2, 2.2], "0.7": [1, 1, 1]}},
        "crown": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, 720, 0]},
                  "position": {"0.0": [0, 0, 0], "0.25": [0, 3.0, 0], "0.7": [0, 0, 0]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# ななめの白い大剣（まん中に蒼い糸・切っ先で一本に）。鍔の蒼い核を、ななめの大きな蒼い輪がかこむ。すそに白い玉

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    "..............qZ",
    "............qZTZ",
    "...........qZTZq",
    "..........qZTZq.",
    ".........qZTZq..",
    "........qZTZq...",
    ".......qZTZq....",
    "......qZTZq.....",
    "...ttqZTZq......",
    ".TT.kTkq..TT....",
    "O..kTOTk....O...",
    ".TT.kTk...TT....",
    "...TTTTTTT......",
    "..vW............",
    ".vW.............",
    "OO..............",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_concentric, "greatsword", lambda: java_display("greatsword"), "同心の大剣（ナイト）",
          "白い刃と、一本に結ばれる三本の糸\n鍔の核と、3秒ごとにそろう三つの輪")


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_concentric"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), hg.HaloWeaponPainter, credit=CREDIT)
    # 持ち物の絵は、export_geo_weapon が textures/item/<名前>_icon.png に書く
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f14_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（14階の祈願の★5）・Lv62", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f14_sheet.png"), "14階の祈願の★5（同心の大剣）",
                   "ユニーク・ナイト・Lv62｜12月1日【補完】：11階からの武器は GeckoLib（同期の核・3秒ごとにそろう三つの同心の輪・"
                   "一本に結ばれる三本の糸）",
                   rows, palette=hg.palette())
    import shutil
    for name in ("gacha_f14_sheet.png", "gacha_f14_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
