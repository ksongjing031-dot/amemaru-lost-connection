"""18階の祈願の★5：ガチャ限のユニーク武器「誓痕の拳」（モンク。12月7日【補完】）。

  python3 tools/artgen/make_gacha_oathscar.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only oath_scar_fists_icon で、持ち物の絵を32×32に）

形の決め方【補完】：18階「神域の神殿」の誓いの碑（四つに割れて、各所に散っていた碑）の欠片を、拳に打ちこんだ籠手。誓いの文
「我らはつながる。傷つくことを、知りながら」を、碑に走る金の傷の筋と、仲間の傷を量る手首の天秤に写した。
11月30日のご指示「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」のとおり GeckoLib で描き、
ユニーク（専用モデルと専用エフェクト）なので、誓金の祈拳（コモン）より一段光らせて動かす：
  - 甲：誓いの鋼の青みの白。拳は鋼の板と、金の節の帯。掌は金の板
  - 手の甲：金の台の上に、白い大理石の誓いの碑の板（上は尖ったアーチ）。板は四つの欠片に割れていて、割れ目を金で継いである
            （金継ぎ）。継ぎ目の金の筋は、まっすぐな十字ではなく、傷のようにぎざぎざに走る（四本の筋と、右上へ分かれる細い
            ひび。筋の下には暗い金の継ぎ目。光る筋は、その上で順に灯っては消える）。割れても、継いで、つながっている
  - 手首：紺の革の手首に、文字を刻んだ金の腕輪。碑の台の下から、小さな金の天秤が下がる（竿がゆっくり傾き、皿はいつも下を
          向いて揺れる。左の皿に、誓いの文の金の光）
  - ふだん：金の継ぎ目が、ひとつずつ灯っては消え、最後にみな、いっしょに灯る。天秤がゆっくり傾く
  - 使ったとき：継ぎ目がみな同時に強く灯り（傷を引き受けて拳が重くなる）、天秤が大きく傾いて戻る
誓金の祈拳（白い甲と金の拳・数珠と光輪）・11階の掘削の拳・12階の双炉の拳甲（炉と小槌）・6階の雪灯の拳甲と重ならないよう、
手の甲の金で継いだ碑の板と、手首の天秤にした。
持ち方は、ほかの籠手と同じ（両手にはめる。オーロラ氷シリーズの籠手の値）。座標の決め方・書き出し方は
tools/artgen/make_oathgold_gear.py と同じ（Java 版の籠手の座標で組んで、Bedrock へ直す。色も誓金シリーズの塗り方）。
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_oathgold_gear as og  # noqa: E402
from materials import RAMPS  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, weapons_hold_sheet  # noqa: E402
from icon_kit import IconKit  # noqa: E402
from oathgold_icons import PAL  # noqa: E402

NAME = "oath_scar_fists"
CREDIT = "AMEMARU: 18階の祈願の★5「誓痕の拳」（12月7日。tools/artgen/make_gacha_oathscar.py で生成）"
#: 碑の板の前の面（z。小さいほど甲の外）
FACE = 4.3
#: 割れ目のまん中（四つの欠片が出会う所）
JOINT = (7.95, 7.8)
#: 金の継ぎ目（傷の筋）：(はじまりの点, 向き〈+x から左回りの度〉, 箱の長さ, 細い)。四本は割れ目のまん中から上・左・下・右へ、
#: 少しずつ曲がって走り（まっすぐな十字にしない）、5本目は、右の筋のなかほどから右上へ分かれる細いひび
SCARS = ((JOINT, 80.0, 2, False), (JOINT, 189.0, 2, False), (JOINT, 256.0, 2, False), (JOINT, -12.0, 2, False),
         ((8.56, 7.67), 58.0, 2, True))
IDLE = 4.0
STEP = 0.55
TINY = [0.01, 0.01, 0.01]
ON = [1, 1, 1]


def lit(start, end, length=IDLE):
    """start〜end 秒のあいだだけ灯る（それ以外はとても小さくして、下の暗い金の溝だけが見える）。"""
    frames = {"0.0": TINY if start > 0.0 else ON}
    if start > 0.0:
        frames["%.2f" % (start - 0.04)] = TINY
    frames["%.2f" % start] = ON
    frames["%.2f" % end] = ON
    frames["%.2f" % (end + 0.06)] = TINY
    frames["%.2f" % length] = TINY if start > 0.0 else ON
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


def seam(start, angle, size, thin):
    """継ぎ目の1本：はじまりの点から angle（+x から左回りの度）の向きへのびる細い箱の、まん中・箱の長さ・回す角度・細いか。
    箱は (1, size, 1) を inflate で細くする（長さは size − 0.76 ほど）。回す角度は、箱の +y を (−sin θ, cos θ) へ向ける θ。"""
    import math
    length = size - (0.78 if thin else 0.76)
    a = math.radians(angle)
    dx, dy = math.cos(a), math.sin(a)
    center = (round(start[0] + dx * length / 2.0, 3), round(start[1] + dy * length / 2.0, 3))
    rot = math.degrees(math.atan2(-dx, dy))
    return center, size, round(rot, 2), thin


def small_pan(w, bone, x, y, z, glow_mat=None):
    """小さな天秤の皿：竿のはし (x, y) から、二本の細い鎖（長さ1.2）で下がる金の皿（1.5×0.5×1.5）。誓金シリーズの皿
    （make_oathgold_gear.pan）より短く吊って、手首の高さに収める。glow_mat があれば、皿の上に光の玉。"""
    for side in (-1, 1):
        w.centered(bone, f"{bone}_chain_{side}", (x + side * 0.36, y - 0.75, z), (1, 2, 1), "og_gold", inflate=-0.4,
                   rot_deg=-side * 14, axis="z", tags={"base": 4.8})
    w.centered(bone, f"{bone}_dish", (x, y - 1.55, z), (2, 1, 2), "og_gold", inflate=-0.25, tags={"base": 4.4})
    w.centered(bone, f"{bone}_lip", (x, y - 1.3, z), (2, 1, 2), "og_gold", inflate=-0.4, tags={"base": 5.4})
    if glow_mat:
        w.centered(bone, f"{bone}_light", (x, y - 1.05, z), (1, 1, 1), glow_mat, inflate=-0.17, glow=True, tags={"base": 3.4})


def build_oath_scar():
    w = Weapon(NAME, 64, 64)
    w.bone("root", (8, 6, 8))
    seams = [seam(*one) for one in SCARS]
    for k, (center, _, _, _) in enumerate(seams):
        w.bone(f"scar_{k}", (center[0], center[1], FACE), parent="root")
    w.bone("beam", (8, 5.1, 4.45), parent="root")
    w.bone("pan_l", (5.9, 5.1, 4.45), parent="beam")
    w.bone("pan_r", (10.1, 5.1, 4.45), parent="beam")
    # 手首の紺の革と、文字を刻んだ金の腕輪・誓いの鋼の甲・親指・金の掌の板
    w.box("root", "cuff", (5.5, 3.4, 5.5), (5, 2, 5), "og_navy", inflate=0.25, tags={"base": 3.0})
    w.box("root", "bracelet", (5.5, 4.9, 5.5), (5, 1, 5), "og_gold", inflate=0.34, tags={"base": 4.6, "text": True})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "og_steel", inflate=0.05, tags={"base": 4.6})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "og_steel", inflate=-0.05, tags={"base": 4.4})
    w.box("root", "palm", (5.5, 6.2, 10.0), (5, 3, 1), "og_gold", inflate=0.08, tags={"base": 4.2})
    # 拳：金の節の帯と、鋼の拳の板（打つ面のふちが明るい）
    w.box("root", "knuckle_band", (5.5, 9.0, 5.5), (5, 1, 5), "og_gold", inflate=0.12, tags={"base": 4.4})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "og_steel", inflate=0.2, tags={"base": 4.9, "edge": "top"})
    # 手の甲：金の台と、白い大理石の誓いの碑の板（2.7×2.7。上は尖ったアーチ）
    w.centered("root", "tablet_base", (8, 7.9, 5.25), (4, 4, 1), "og_gold", inflate=-0.2, tags={"base": 4.0})
    w.centered("root", "tablet", (8, 7.8, FACE + 0.35), (3, 3, 1), "og_marble", inflate=-0.15, tags={"base": 5.1})
    w.centered("root", "tablet_arch", (8, 9.2, FACE + 0.55), (1, 1, 1), "og_marble", inflate=0.02, rot_deg=45.0, axis="z",
               tags={"base": 5.3})
    # 金の継ぎ目（傷の筋）：下に暗い金の継ぎ目（いつも見える。少し細い）と、その上に灯る筋（光る）。分かれるひびは細く
    for k, (center, length, deg, thin) in enumerate(seams):
        x, y = center
        w.centered("root", f"scar_bed_{k}", (x, y, FACE + 0.05), (1, length, 1), "og_gold", inflate=-0.41 if thin else -0.38,
                   rot_deg=deg, axis="z", tags={"base": 2.6})
        w.centered(f"scar_{k}", f"scar_{k}", (x, y, FACE - 0.02), (1, length, 1), "og_oath", inflate=-0.39 if thin else -0.35,
                   rot_deg=deg, axis="z", glow=True, tags={"base": 3.4})
    # 手首の天秤：碑の台の下から下がる柱と、竿・両はしの皿（左の皿に、誓いの文の金の光）
    w.centered("root", "beam_post", (8, 5.55, 4.5), (1, 1, 1), "og_gold", inflate=-0.25, tags={"base": 4.8})
    w.centered("beam", "beam", (8, 5.1, 4.45), (5, 1, 1), "og_gold", inflate=-0.26, tags={"base": 4.8})
    for side, x in (("l", 5.9), ("r", 10.1)):
        w.centered("beam", f"beam_tip_{side}", (x, 5.32, 4.45), (1, 1, 1), "og_gold", inflate=-0.32, tags={"base": 5.2})
    small_pan(w, "pan_l", 5.9, 5.1, 4.45, glow_mat="og_oath")
    small_pan(w, "pan_r", 10.1, 5.1, 4.45)

    # ふだん：継ぎ目がひとつずつ灯っては消え（0.55 秒ずつ。灯る間は 0.5 秒）、最後にみな、いっしょに灯る。天秤はゆっくり傾く
    beam_idle, pan_idle = og.tilt(5.0, IDLE, IDLE)
    idle = {"beam": beam_idle, "pan_l": pan_idle, "pan_r": pan_idle}
    for k in range(len(SCARS)):
        start = 0.1 + STEP * k
        frames = lit(start, start + 0.5)["scale"]
        # みな、いっしょに灯る（2.9〜3.6 秒）
        frames["2.86"] = TINY
        frames["2.90"] = [1.15, 1.15, 1.15]
        frames["3.60"] = ON
        frames["3.66"] = TINY
        idle[f"scar_{k}"] = {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}
    # 使ったとき：継ぎ目がみな同時に強く灯り（大きくはじけてから、灯ったまま少しずつ戻る）、天秤が大きく傾いて戻る
    swing = {"0.0": [0, 0, 0], "0.1": [0, 0, 18], "0.28": [0, 0, -11], "0.45": [0, 0, 5], "0.6": [0, 0, 0]}
    use = {"beam": {"rotation": swing}, "pan_l": {"rotation": {t: [0, 0, -v[2]] for t, v in swing.items()}},
           "pan_r": {"rotation": {t: [0, 0, -v[2]] for t, v in swing.items()}}}
    for k in range(len(SCARS)):
        use[f"scar_{k}"] = {"scale": {"0.0": ON, "%.2f" % (0.05 + 0.02 * k): [1.8, 1.8, 1.8], "0.35": [1.2, 1.2, 1.2],
                                      "0.6": ON}}
    return w, anim(w.name, IDLE, idle, 0.6, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 甲を正面から見た籠手：鋼の拳と金の節の帯・暗い金の台の上の白い碑の板（尖ったアーチ・ぎざぎざに走る金の継ぎ目と、右上へ
# 分かれるひび）・親指。手首に文字を刻んだ金の腕輪と紺の革、その下に小さな金の天秤の竿と皿（左の皿に金の光）

KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join([
    "...sSSSSSSSSSs..",
    "...oGgGgGgGgGo..",
    "...aSSSoMoSSSa..",
    "...aooooMooooa..",
    "...aoMMmMyMmoas.",
    "...aoMmMyMyMoaS.",
    "...aoyygyyyMoaS.",
    "...aoMmMyMyyoas.",
    "...aomMymMmMoa..",
    "...aonmyMmMnoa..",
    "...aoooooooooa..",
    "...oGgGgGgGgGo..",
    "...tuNuuguuNut..",
    "...ogggggggggo..",
    "...gYg.....ggg..",
    "................",
]))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_oath_scar, "gauntlets", lambda: java_display("gauntlets"), "誓痕の拳（モンク・18階の祈願の★5）",
          "手の甲の白い誓いの碑の板（四つの欠片を金で継いだ）\n傷のように走って順に灯る金の継ぎ目\n碑の台から下がって傾く小さな天秤")


def palette():
    return [("誓いの鋼・大理石・金", [RAMPS["og_steel"][i] for i in (2, 4, 6)] + [RAMPS["og_marble"][i] for i in (3, 5)]
             + [RAMPS["og_gold"][i] for i in (2, 4, 6)]),
            ("誓いの文の金（光る）・紺", [og.OATH_GLOW[i] for i in (1, 3, 5)] + [RAMPS["og_navy"][i] for i in (2, 4)])]


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_gacha_oathscar"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), og.OathgoldWeaponPainter, credit=CREDIT)
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "gacha_f18_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（18階の祈願の★5）・Lv78", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "gacha_f18_sheet.png"), "18階の祈願の★5（誓痕の拳）",
                   "ユニーク・モンク・Lv78｜12月7日【補完】：11階からの武器は GeckoLib（手の甲の、四つの欠片を金で継いだ誓いの碑の"
                   "板と、傷のように走って灯る継ぎ目・手首の小さな天秤）", rows, palette=palette())
    import shutil
    for name in ("gacha_f18_sheet.png", "gacha_f18_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
