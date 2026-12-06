"""23章のユニーク「呼び戻しの鐘（鈴杖）」（ヒーラー。17日目のクエスト「許しの鐘」を最初に終えた人にセレナが託す。12月7日【補完】）。

  python3 tools/artgen/make_recall_bell.py <リポジトリ> [確認画像の出力先]
  （続けて python3 tools/artgen/enhance_icons.py . --only recall_bell_icon で、持ち物の絵を32×32に）

Phase 0-A 23章（確定）：見た目「古い銀の鐘。鳴らすと余韻が光の輪になる」。背景「記憶守の家に伝わる鐘。セレナが秘蹟ではなく
「呼び戻し」に使うと決めた日のもの」。セレナの色（8章）：白・淡い青・銀。
形の決め方【補完】：
  - 柄：古い銀の柄（くすんだ斑）と、白い布を巻いた握り（銀の輪）。まん中に、記憶守の家の結び目の紋（銀の板に、淡い青白に光る
        ひし形の結び目）。下のはしに銀の石突き
  - 輪：柄の先に、古い銀の大きな輪（前を向く円）。いちばん上に、淡い青白に光る小さな星（セレナの司祭服の星の刺繍）
  - 鐘：輪のいちばん上から、古い銀の鐘が下がる（丸い肩・くびれ・広がる口・薄いふち。くびれに、記憶守の紋の彫りの帯）。
        中に銀の舌、先は淡い青白に光る玉
  - 余韻：鐘の口から、淡い青白の細い光の輪が、二つ、かわるがわる広がっては消える（0-A「鳴らすと余韻が光の輪になる」）
  - リボン：輪の下に、セレナの淡い青のリボン（結び目と二本の尾）
  - ふだん（4秒）：鐘が左右にゆっくり揺れ、舌が少し遅れて揺れる。余韻の輪が広がっては消える。星が息をするように光る
  - 使ったとき（0.8秒）：鐘が大きく揺れて鳴り、舌が打ち、余韻の輪が大きく広がる。星が強く光る
ほかの鈴杖（露花の鈴蘭杖・風見の鈴杖〈金の風見と日の玉〉・ふたつ名の鈴杖〈黒と銀の二つの鈴〉・忘れじの鈴杖・聖歌の大鈴）と
重ならないよう、大きな輪の中に下がる一つの古い銀の鐘と、余韻の輪にした（金は使わない）。
座標と持ち方は、ほかの鈴杖と同じ（柄のまん中が x 8・z 8、握りが y 0〜6。持ち方はオーロラ氷の鈴杖の書き出した値）。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_skyglow_gear as sk  # noqa: E402
from make_scorch_steel_gear import Weapon, anim, export_geo_weapon, hold_views, java_display, weapons_hold_sheet  # noqa: E402
from make_halo_gear import seg_ring  # noqa: E402
from make_forged_iron_gear import glow_pick  # noqa: E402
from materials import RAMPS, hexc, pick  # noqa: E402
from icon_kit import IconKit  # noqa: E402

NAME = "recall_bell"
CREDIT = "AMEMARU: 23章のユニーク「呼び戻しの鐘」（12月7日。tools/artgen/make_recall_bell.py で生成）"
#: 前を向く大きな輪のまん中と半径
HOOP = (8.0, 23.6, 8.0)
HOOP_R = 4.3
#: 鐘のつり元（輪のいちばん上の内がわ）と、鐘の口のまん中（余韻の輪が出る所）
PIVOT = (8.0, 27.5, 8.0)
MOUTH = (8.0, 21.6, 8.0)
#: 輪の上の星
STAR = (8.0, 28.9, 8.0)
HIDE = [0.01, 0.01, 0.01]


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 古い銀（すこし青みのある、くすんだ銀）
    "rc_silver": ramp("#454A54", "#5D636E", "#787F8A", "#959CA7", "#B2B8C2", "#CDD2DA", "#E9ECF1"),
    # セレナの淡い青（リボン・握りの糸）
    "rc_blue": ramp("#304A68", "#3F5D80", "#53739A", "#6A8CB4", "#86A8CC", "#A8C4E0", "#CCDFF0"),
    # 鐘の内がわ（暗い）
    "rc_dark": ramp("#111318", "#181B22", "#20242C", "#292E38", "#333945", "#3E4552", "#4A5260"),
})
#: 光る淡い青白（余韻の輪・舌の玉・星・結び目の紋）
RC_GLOW = ramp("#6E94C4", "#8EAED6", "#B0C8E6", "#D0E0F4", "#E8F1FC", "#FFFFFF")


class RecallBellPainter(sk.SkyglowWeaponPainter):
    def paint_rc_silver(self, c):
        """古い銀：面取りが明るく、ところどころくすんだ斑（黒ずみ）。engrave で、横の面に彫りの帯（1段おきに暗い点）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.4) + self.bevel(c, up=1.2, down=1.2) + (self.tex(c, 1701) - 0.5) * 0.2
        if not tags.get("plain") and self.blob(c, 1.6, 1703) > 0.68:
            tone -= 0.9
        side = c.face.d not in ("up", "down")
        if tags.get("engrave") and side and c.H >= 2 and (c.i + self.eid(c)) % 2 == 0 and c.j == c.H // 2:
            tone -= 1.4
        if tags.get("rim") and side:
            tone += 0.8
        return pick(RAMPS["rc_silver"], tone)

    def paint_rc_blue(self, c):
        return self.cloth(c, "rc_blue", c.el.tags.get("base", 4.0))

    def paint_rc_dark(self, c):
        return pick(RAMPS["rc_dark"], c.el.tags.get("base", 3.0) + (self.tex(c, 1711) - 0.5) * 0.4)

    def paint_rc_glow(self, c):
        """光る淡い青白：まん中ほど明るい。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.0) + inner * 0.9 + (self.tex(c, 1721) - 0.5) * 0.4
        return glow_pick(RC_GLOW, tone)


def build_bell():
    w = Weapon(NAME, 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("bell", PIVOT, parent="root")
    w.bone("tongue", (8.0, 23.4, 8.0), parent="bell")
    w.bone("echo_a", MOUTH, parent="root")
    w.bone("echo_b", MOUTH, parent="root")
    w.bone("star", STAR, parent="root")
    w.bone("ribbon", (8.9, 19.0, 8.0), parent="root")
    # 柄：銀の石突き・古い銀の柄・白い布を巻いた握り（銀の輪）
    w.box("root", "foot", (7, -10, 7), (2, 2, 2), "rc_silver", inflate=-0.25, tags={"base": 4.0})
    w.box("root", "foot_tip", (7.5, -11, 7.5), (1, 1, 1), "rc_silver", inflate=-0.2, tags={"base": 3.6})
    w.box("root", "shaft", (7.5, -8, 7.5), (1, 27, 1), "rc_silver", inflate=-0.05, tags={"base": 4.4})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "sk_cloud", inflate=-0.3, tags={"wrap": True, "base": 4.8})
    w.box("root", "grip_ring_b", (7, -0.7, 7), (2, 1, 2), "rc_silver", inflate=-0.22, tags={"base": 4.6})
    w.box("root", "grip_ring_t", (7, 5.7, 7), (2, 1, 2), "rc_silver", inflate=-0.22, tags={"base": 4.6})
    w.box("root", "grip_thread", (7, 2.5, 7), (2, 1, 2), "rc_blue", inflate=-0.26, tags={"base": 4.4})
    # 記憶守の家の結び目の紋（銀の板と、前と裏の光るひし形）
    w.centered("root", "crest", (8, 10.5, 8), (3, 3, 1), "rc_silver", inflate=-0.15, tags={"base": 4.8, "rim": True})
    for face, z in (("f", 7.42), ("b", 8.58)):
        w.centered("root", f"knot_{face}", (8, 10.5, z), (2, 2, 1), "rc_glow", inflate=-0.36, rot_deg=45, axis="z", glow=True,
                   tags={"base": 3.0})
    w.box("root", "collar", (7, 15, 7), (2, 1, 2), "rc_silver", inflate=-0.2, tags={"base": 4.6})
    w.centered("root", "joint", (8, 19.2, 8), (2, 1, 2), "rc_silver", inflate=-0.12, tags={"base": 4.8})
    # 前を向く大きな輪（古い銀）と、上の光る星
    seg_ring(w, "root", "hoop", HOOP, HOOP_R, 22, plane="xy", mat="rc_silver", glow=False, thick=0.75, base=4.9)
    for el in w.g.elements:
        if el.name.startswith("hoop_"):
            el.tags["plain"] = True
    w.centered("star", "star_h", STAR, (3, 1, 1), "rc_glow", inflate=-0.3, glow=True, tags={"base": 3.4})
    w.centered("star", "star_v", STAR, (1, 3, 1), "rc_glow", inflate=-0.3, glow=True, tags={"base": 3.4})
    w.centered("star", "star_core", STAR, (1, 1, 1), "rc_glow", inflate=0.08, glow=True, tags={"base": 4.2})
    # 鐘：つり元・丸い肩・くびれ（彫りの帯）・広がる口・薄いふち。内がわは暗い
    px, py, pz = PIVOT
    w.centered("bell", "hanger", (px, py - 0.1, pz), (1, 1, 1), "rc_silver", inflate=-0.2, tags={"base": 4.6})
    # 段ごとに少しずつ広げて、丸い肩・くびれ・広がる口のふくらみにする（箱の大きさは整数なので、inflate で丸める）
    for name, y, size, h, inflate, tags in (("crown", 26.6, 2, 1, -0.05, {"base": 4.8}),
                                            ("shoulder", 25.75, 3, 1, -0.1, {"base": 5.0}),
                                            ("waist_u", 24.85, 3, 1, 0.08, {"base": 4.7, "engrave": True}),
                                            ("waist_l", 23.95, 3, 1, 0.22, {"base": 4.5}),
                                            ("flare", 23.0, 4, 1, -0.02, {"base": 4.6}),
                                            ("lip", 22.2, 5, 1, -0.3, {"base": 4.9, "rim": True})):
        w.centered("bell", name, (px, y, pz), (size, h, size), "rc_silver", inflate=inflate, tags=dict(tags))
    w.centered("bell", "hollow", (px, 22.2, pz), (3, 1, 3), "rc_dark", inflate=-0.05, tags={"base": 2.6})
    # 舌：銀の棒と、光る玉（口から少しのぞく）
    w.centered("tongue", "rod", (px, 22.6, pz), (1, 2, 1), "rc_silver", inflate=-0.4, tags={"base": 4.4})
    w.centered("tongue", "ball", (px, 21.4, pz), (1, 1, 1), "rc_glow", inflate=0.06, glow=True, tags={"base": 3.6})
    # 余韻の光の輪（鐘の口から。広がっては消える）
    seg_ring(w, "echo_a", "echo_a", MOUTH, 2.0, 12, plane="xz", mat="rc_glow", glow=True, thick=0.3, base=3.4)
    seg_ring(w, "echo_b", "echo_b", MOUTH, 1.7, 10, plane="xz", mat="rc_glow", glow=True, thick=0.3, base=3.8)
    # セレナの淡い青のリボン（輪の下の柄に結ぶ。結び目と二本の尾）
    w.centered("ribbon", "ribbon_knot", (8.95, 18.9, 8.0), (1, 1, 1), "rc_blue", inflate=0.04, tags={"base": 4.6})
    w.centered("ribbon", "ribbon_tail_a", (9.55, 17.5, 8.0), (1, 3, 1), "rc_blue", inflate=-0.26, rot_deg=-14, axis="z",
               tags={"base": 4.2})
    w.centered("ribbon", "ribbon_tail_b", (9.05, 17.1, 8.0), (1, 3, 1), "rc_blue", inflate=-0.3, rot_deg=6, axis="z",
               tags={"base": 3.8})

    # ふだん（4秒）：鐘が左右にゆっくり揺れ、舌が少し遅れて揺れる。星が息をし、リボンがゆれる
    idle = {
        "bell": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 6], "2.0": [0, 0, 0], "3.0": [0, 0, -6], "4.0": [0, 0, 0]}},
        "tongue": {"rotation": {"0.0": [0, 0, 0], "1.3": [0, 0, -7], "2.3": [0, 0, 0], "3.3": [0, 0, 7], "4.0": [0, 0, 0]}},
        "star": {"scale": {"0.0": [1, 1, 1], "2.0": [1.3, 1.3, 1.3], "4.0": [1, 1, 1]}},
        "ribbon": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 7], "2.0": [0, 0, -3], "3.0": [0, 0, 5], "4.0": [0, 0, 0]}},
    }
    # 余韻の輪のひとめぐり（2秒。4秒のあいだに2回）：(この輪が出てからの秒, 大きさ, 下への深さ)
    echo = ((0.0, 0.45, 0.0), (1.5, 2.3, -0.8), (1.8, 2.5, -0.9), (1.85, 0.01, -0.9), (2.0, 0.45, 0.0))

    def echo_at(dt):
        dt %= 2.0
        for (t0, s0, y0), (t1, s1, y1) in zip(echo, echo[1:]):
            if t0 <= dt <= t1:
                f = 0.0 if t1 == t0 else (dt - t0) / (t1 - t0)
                return s0 + (s1 - s0) * f, y0 + (y1 - y0) * f
        return echo[0][1], echo[0][2]

    for bone, phase in (("echo_a", 0.0), ("echo_b", 1.0)):
        times = {0.0, 4.0}
        for k in range(2):
            for dt, _s, _y in echo[:-1]:
                times.add(round((phase + 2.0 * k + dt) % 4.0, 2))
        frames_s, frames_p = {}, {}
        for t in sorted(times):
            sc, y = echo_at(t - phase)
            frames_s["%.2f" % t] = [round(sc, 4)] * 3
            frames_p["%.2f" % t] = [0, round(y, 4), 0]
        idle[bone] = {"scale": frames_s, "position": frames_p}
    # 使ったとき（0.8秒）：鐘が大きく揺れて鳴り、舌が打ち、余韻の輪が大きく広がって消える。星が強く光る
    use = {
        "bell": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 24], "0.3": [0, 0, -18], "0.5": [0, 0, 10], "0.8": [0, 0, 0]},
                 "scale": {"0.0": [1, 1, 1], "0.12": [1.15, 1.15, 1.15], "0.8": [1, 1, 1]}},
        "tongue": {"rotation": {"0.0": [0, 0, 0], "0.15": [0, 0, -28], "0.35": [0, 0, 22], "0.6": [0, 0, -8], "0.8": [0, 0, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.2": [1.5, 1.5, 1.5], "0.8": [1, 1, 1]}},
        "star": {"scale": {"0.0": [1, 1, 1], "0.12": [2.0, 2.0, 2.0], "0.8": [1, 1, 1]}},
        "echo_a": {"scale": {"0.0": [0.5, 0.5, 0.5], "0.5": [3.3, 3.3, 3.3], "0.7": HIDE, "0.8": [1, 1, 1]},
                   "position": {"0.0": [0, 0, 0], "0.5": [0, -1.0, 0], "0.8": [0, 0, 0]}},
        "echo_b": {"scale": {"0.0": [0.3, 0.3, 0.3], "0.4": [2.5, 2.5, 2.5], "0.6": HIDE, "0.8": [1, 1, 1]},
                   "position": {"0.0": [0, 0, 0], "0.4": [0, -0.6, 0], "0.8": [0, 0, 0]}},
    }
    return w, anim(w.name, 4.0, idle, 0.8, use)


# ---------------------------------------------------------------- 持ち物の絵（16×16。enhance_icons.py で32×32に）
# 縦の鈴杖：上に光る星、前を向く古い銀の輪の中に下がる鐘（光る舌）、輪の下に淡い青のリボン、白い握り、銀の石突き

PAL = {
    "S": "#CDD2DA", "s": "#787F8A", "B": "#B2B8C2", "b": "#5D636E", "L": "#E9ECF1", "d": "#20242C",
    "Y": "#D0E0F4", "W": "#FFFFFF", "G": "#E8F1FC", "C": "#F1F5F9", "c": "#B9C4D2", "R": "#86A8CC", "r": "#53739A",
}


def icon_fn(px, py):
    """まん中は x 8（柄の2ピクセルのあいだ）。"""
    # 星（輪の上。2ピクセルの芯と、左右の腕）
    if py < 1.0 and abs(px - 8.0) < 1.0:
        return "Y"
    if 1.0 <= py < 2.0 and abs(px - 8.0) < 2.0:
        return "W" if abs(px - 8.0) < 1.0 else "Y"
    # 前を向く輪（細く。鐘とのあいだをあける）
    d = math.hypot(px - 8.0, py - 6.6)
    if abs(d - 4.7) < 0.5:
        return "S" if (px - 8.0) + (py - 6.6) < -1.5 else "s"
    # 鐘（上が細く、口が広い。輪の内がわに収める）：行ごとの幅（ピクセル）
    widths = {3: 2, 4: 4, 5: 4, 6: 4, 7: 6, 8: 6}
    row = int(py)
    if row in widths and abs(px - 8.0) < widths[row] / 2.0:
        if row == 8:
            return "L"
        return "B" if px < 8.0 else "b"
    # 舌の光る玉
    if abs(px - 8.0) < 1.0 and 9.4 < py <= 10.4:
        return "G"
    # リボン（輪の下の柄の右。結び目と、下がる尾）
    if int(py) == 12 and 9.0 <= px <= 11.0:
        return "R"
    if int(py) == 13 and 10.0 <= px <= 11.0:
        return "r"
    # 柄・握り・石突き
    if 7.0 <= px < 9.0 and 11.3 <= py:
        if 13.0 <= py <= 15.0:
            return "C" if px < 8.0 else "c"
        if py >= 15.0:
            return "s"
        return "S" if px < 8.0 else "s"
    return None


KIT = IconKit(PAL)
KIT.add(NAME + "_icon", "\n".join("".join((icon_fn(x + 0.5, y + 0.5) or ".") for x in range(16)) for y in range(16)))


def icon():
    return KIT.icon(NAME + "_icon")


WEAPON = (build_bell, "bell_staff", lambda: java_display("bell_staff"), "呼び戻しの鐘（ヒーラー）",
          "前を向く古い銀の輪の中に下がる、古い銀の鐘（光る舌）\n鐘の口から広がっては消える余韻の光の輪\n記憶守の結び目の紋・セレナの淡い青のリボン")


def palette():
    return [("古い銀", [RAMPS["rc_silver"][i] for i in (1, 3, 5, 6)]),
            ("余韻の光（光る）", [RC_GLOW[i] for i in (1, 3, 4, 5)]),
            ("白い布・淡い青", [RAMPS["sk_cloud"][5], RAMPS["sk_cloud"][3], RAMPS["rc_blue"][4], RAMPS["rc_blue"][2]])]


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else "."
    out = sys.argv[2] if len(sys.argv) > 2 else "/tmp/gear_recall_bell"
    os.makedirs(out, exist_ok=True)
    build, kind, disp, label, note = WEAPON
    w, animations = build()
    tex = export_geo_weapon(repo, w, animations, icon(), disp(), RecallBellPainter, credit=CREDIT)
    tp, fp = hold_views(w.g, tex, disp())
    weapons_hold_sheet(os.path.join(repo, "docs", "gear", "recall_bell_hold_sheet.png"), [(label, tp, fp)])
    from setsheet import make_set_sheet
    rows = [{"label": label, "rarity": "ユニーク（23章。サーバーにひとつ）・Lv72", "note": note, "model": w.g, "tex": tex, "icon": icon()}]
    make_set_sheet(os.path.join(repo, "docs", "gear", "recall_bell_sheet.png"), "呼び戻しの鐘（23章のユニーク）",
                   "ユニーク・ヒーラー・Lv72｜12月7日【補完】：17日目、クエスト「許しの鐘」を最初に終えた人にセレナが託す（GeckoLib：古い銀の輪の中の"
                   "鐘・広がっては消える余韻の光の輪）",
                   rows, palette=palette())
    import shutil
    for name in ("recall_bell_sheet.png", "recall_bell_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
