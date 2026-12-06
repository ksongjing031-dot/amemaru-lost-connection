"""蒼環シリーズ（14階「封印された実験区画」の職業ごとの装備。コモン）と、14階のボスのレア「同期の弓」の見た目（12月1日【補完】）。

  python3 tools/artgen/make_halo_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（14階の実験区画から）：**隔壁の鋼**（黒灰の鋼板と継ぎ目）・**黄と黒の縞**（非常隔壁の印）・**赤い警報灯**・
**蒼い輪**（同期体の頭の上の輪・同期実験場の椅子の輪・封印の環）・**同期の糸**の蒼い線・**同期服**の銀白の布（わずかに青緑）・
研究員の**深い青緑**の布・**被験者の名札**。14階のテーマ「同期」「封印」「隔離」「警報」を形に入れる。13階の白磁シリーズ
（陶器の白・紺・青い回路）・12階の鍛鉄シリーズ（灰黒の鉄・銅）と見分けがつくよう、地の色を黒灰の鋼と銀白の布、光る色を
蒼（青緑）と赤にした。防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。回る・浮かぶ部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝封印剣：鍔は丸い封印盤。四つの印がひとつずつ蒼く灯り、四つそろうとまん中が光る。刃の上を細い蒼い輪がめぐる
              隔壁大剣：隔壁の鋼板を三枚重ねた刃と、根もとの黄と黒の縞。鍔の上で赤い警報灯が回る（攻撃のたびに鋼板が開く）
  ウィザード＝鏡写しの書（魔導書）：封印の留め金の黒い鋼の書。となりに白く光る同じ書が浮かび、頁のめくれを鏡のように写す
  ヒーラー  ＝遊環鈴杖：杖の先の大きな蒼い輪と、まん中の同期の核。輪に通した四つの白い小さな輪がゆれて鳴る
  アーチャー＝警報弓：黄と黒の縞の鋼の腕。腕の先の赤い警報灯が、かわるがわる灯る。弦は蒼い同期の糸
  ローグ    ＝糸断ち：細い黒い刃の、蒼く光るふち。手のまわりを、二重のらせんの光の粒（同期の糸）がめぐる
  モンク    ＝隔離籠手：手の甲に隔離兵器の壁の発生器（二本の角）。攻撃のたびに、角のあいだに白い壁が立つ。手首を蒼い輪がめぐる
同期の弓（エピック・アーチャー）は、白い腕の先の二つの白い輪から、三本の蒼い同期の糸が握りの前でひとつに結ばれる弓。
握りのまわりを、ひとつの拍で明滅する六つの白い光（ひとつの声で歌う、たくさんの声）がめぐる。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/halo.md・docs/gear/rare_f14.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick, plane_uv, repeat  # noqa: E402

CREDIT = "AMEMARU: 蒼環シリーズ（12月1日。tools/artgen/make_halo_gear.py で生成）"
PREFIX = "halo"
LEVEL = 56
#: y のまわりに回すときの向き（輪の部品を、輪にそって向ける。確認画像で上から見て合わせた）
SIGN_Y = 1


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    "hl_steel": ramp("#1B1F24", "#262B31", "#333940", "#424951", "#545C65", "#6B747D", "#89929B"),
    "hl_hazard": ramp("#5A3D08", "#7D560C", "#A27314", "#C69222", "#E0AE36", "#F0C858", "#FAE08A"),
    "hl_ink": ramp("#0B0C0E", "#111316", "#171A1E", "#1F2227", "#282C32", "#33383F", "#40464E"),
    "hl_alarm": ramp("#3A0A0A", "#5A1010", "#7E1818", "#A42424", "#C83A32", "#E2604E", "#F49A84"),
    "hl_sync": ramp("#8A9C9E", "#A2B3B4", "#B6C6C6", "#C6D4D4", "#D3DFDE", "#DFE9E8", "#EBF3F2"),
    "hl_teal": ramp("#0C2226", "#123036", "#183F46", "#205058", "#2A626B", "#367780", "#478E96"),
    "hl_thread": ramp("#0E3B3A", "#145250", "#1B6B67", "#248680", "#31A29A", "#4CBDB3", "#7DD8CE"),
    "hl_gray": ramp("#22262A", "#2B3034", "#353A3F", "#40464B", "#4C5258", "#5A6167", "#6B7279"),
    "hl_tag": ramp("#8C8A80", "#A6A398", "#BDBAAF", "#D0CDC2", "#E0DDD3", "#ECEAE2", "#F7F6F1"),
    "hl_glass": ramp("#0A2A2E", "#0F3D42", "#165358", "#1F6B70", "#2C878A", "#46A5A6", "#7CC8C6"),
    "hl_white": ramp("#6E7480", "#8A909C", "#A6ACB7", "#C0C5CE", "#D6DAE1", "#E8EBF0", "#F6F8FA"),
})
# 光る所の色（光の絵にそのまま写す）
SYNC_GLOW = ramp("#1E8C84", "#2FB0A4", "#4CD0C2", "#7EE6DA", "#B6F4EC", "#E6FFFB")
ALARM_GLOW = ramp("#8C1414", "#B82020", "#E03A30", "#F4664E", "#FCA088", "#FFE0D6")
BLANK_GLOW = ramp("#9AA0B4", "#B4B9CB", "#CDD1DE", "#E2E5EE", "#F1F3F8", "#FFFFFF")


class HaloPaint:
    """蒼環シリーズの塗り方（防具と武器で共通）。"""

    def hazard_at(self, c):
        """黄と黒の縞（ななめ。幅2ピクセル）：True なら黄、False なら黒。"""
        u, v = plane_uv(c)
        return (math.floor(u + v) // 2) % 2 == 0

    def paint_hl_steel(self, c):
        """隔壁の鋼：黒灰の鋼板。panel で横の継ぎ目（4ピクセルごと）、hazard で黄と黒の縞（縦の面）、trim_hazard で下のふちを
        縞に、rivets で四すみの鋲、seal で表と裏の面のまん中に丸い封印盤の印。"""
        tags = c.el.tags
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 3.4) + self.bevel(c, up=1.3, down=1.0) + (self.tex(c, 1401) - 0.5) * 0.16 \
            + (self.blob(c, 2.5, 1402 + self.eid(c)) - 0.5) * 0.12
        if tags.get("panel") and side and c.H >= 6 and c.j % 4 == 3:
            tone -= 1.2
        col = pick(RAMPS["hl_steel"], tone)
        d = c.edge_dist()
        if tags.get("hazard") and side:
            col = pick(RAMPS["hl_hazard"], 4.2 + self.bevel(c, up=0.6, down=0.6)) if self.hazard_at(c) \
                else pick(RAMPS["hl_ink"], 2.4 + self.bevel(c, up=0.4, down=0.3))
        if tags.get("trim_hazard") and side and d["bottom"] <= 1 and c.H > 2:
            col = pick(RAMPS["hl_hazard"], 4.2) if self.hazard_at(c) else pick(RAMPS["hl_ink"], 2.2)
        if tags.get("rivets") and side and c.W >= 4 and c.H >= 4 and d["left"] in (0, 1) and d["right"] >= 1 and \
                (d["top"] == 1 or d["bottom"] == 1) and (d["left"] == 1 or d["right"] == 1):
            col = pick(RAMPS["hl_steel"], 5.6)
        return col

    def paint_hl_hazard(self, c):
        """黄と黒の縞の塗り（面ぜんぶ）。"""
        if c.face.d in ("up", "down"):
            return pick(RAMPS["hl_hazard"], 3.4)
        return pick(RAMPS["hl_hazard"], 4.3 + self.bevel(c, up=0.6, down=0.6)) if self.hazard_at(c) \
            else pick(RAMPS["hl_ink"], 2.4)

    def paint_hl_ink(self, c):
        """黒い鋼の継ぎ目と帯：lines で細い横の筋。"""
        tags = c.el.tags
        tone = tags.get("base", 3.0) + self.bevel(c, up=1.2, down=0.8) + (self.tex(c, 1411) - 0.5) * 0.3 + self.wrap(c)
        if tags.get("lines") and c.face.d not in ("up", "down") and c.j % 2 == 1:
            tone -= 0.8
        return pick(RAMPS["hl_ink"], tone)

    def paint_hl_alarm(self, c):
        """赤い警報のガラス（防具なので光らない）：ふちが暗く、まん中が明るい。左上に光の点。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.0) + edge * 1.1 + (1.6 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 1421) - 0.5) * 0.3
        return pick(RAMPS["hl_alarm"], tone)

    def paint_hl_glass(self, c):
        """蒼いガラス（防具の目・受信器。光らない）。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.8) + edge * 1.2 + (1.6 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 1431) - 0.5) * 0.3
        return pick(RAMPS["hl_glass"], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布（ryumon_common の布と同じ印を使う。まだらが迷彩に見えないよう、ばらつきを小さくした）：trim・trim_top・lapel・
        pleats・toe_split・wrap。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 1491) - 0.5) * 0.16 + (self.blob(c, 2.0, 1492) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0  # 織り目
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9  # 袴のひだ
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6  # 足袋の割れたつま先
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.2 + (self.tex(c, 1493) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.2 + (self.tex(c, 1494) - 0.5) * 0.3)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            # 道着の打ち合わせ：上から V の字に下がる2本の線（右前）
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 2.6))
        return col

    def thread_line(self, c):
        """同期の糸の線（0＝なし・1＝線・2＝節）。threads が "front" なら前の面の2本の縦の線（胸の高さに節）、"side" なら
        横の面のまん中の縦の線。"""
        kind = c.el.tags.get("threads")
        if c.face.d in ("up", "down") or c.W < 3 or c.H < 4:
            return 0
        if kind == "front" and float(c.n[2]) < -0.6:
            if c.i in (2, c.W - 3):
                return 2 if c.j == 3 else 1
            return 0
        if kind == "side" and abs(float(c.n[0])) > 0.6:
            return 1 if c.i == c.W // 2 else 0
        return 0

    def paint_hl_sync(self, c):
        """同期の布（同期服の銀白。わずかに青緑）：threads で蒼い糸の線、spine で背に縦の糸と節。"""
        tags = c.el.tags
        col = self.cloth(c, "hl_sync", tags.get("base", 4.3))
        if tags.get("threads"):
            k = self.thread_line(c)
            if k:
                col = pick(RAMPS["hl_thread"], 4.0 if k == 1 else 5.4)
        if tags.get("spine") and float(c.n[2]) > 0.6 and abs(c.p[0]) < 0.6:
            col = pick(RAMPS["hl_thread"], 5.2 if c.j % 3 == 1 else 3.8)
        return col

    def paint_hl_teal(self, c):
        """研究員の深い青緑の布：threads で蒼い糸の線。"""
        tags = c.el.tags
        col = self.cloth(c, "hl_teal", tags.get("base", 3.0))
        if tags.get("threads") and self.thread_line(c):
            col = pick(RAMPS["hl_thread"], 4.2)
        return col

    def paint_hl_gray(self, c):
        return self.cloth(c, "hl_gray", c.el.tags.get("base", 3.0))

    def paint_hl_thread(self, c):
        """同期の糸の蒼（防具の線・輪・帯。光らない）。"""
        tone = c.el.tags.get("base", 4.0) + self.bevel(c, up=1.0, down=0.8) + (self.tex(c, 1441) - 0.5) * 0.3
        return pick(RAMPS["hl_thread"], tone)

    def paint_hl_tag(self, c):
        """被験者の名札：白っぽい札の表に、黒い番号（小さな点の並び）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.6) + self.bevel(c, up=0.8, down=0.8) + (self.tex(c, 1451) - 0.5) * 0.2
        col = pick(RAMPS["hl_tag"], tone)
        if abs(float(c.n[2])) > 0.6 and c.W >= 3 and c.H >= 2:
            d = c.edge_dist()
            if d["top"] >= 1 and d["bottom"] >= 0 and 0 < c.i < c.W - 1 and c.j == c.H // 2 and (c.i + self.eid(c)) % 3 != 2:
                col = pick(RAMPS["hl_ink"], 2.0)
        return col

    def paint_hl_white(self, c):
        """同期の弓の白い腕（溶けあった体のような、少しまだらな白）：inlay で背に蒼い糸の線（光らない所）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.6) + self.bevel(c, up=1.0, down=1.1) + (self.tex(c, 1461) - 0.5) * 0.18 \
            + (self.blob(c, 1.6, 1462 + self.eid(c)) - 0.5) * 0.5
        return pick(RAMPS["hl_white"], tone)

    # ---------------------------------------------------------------- 光る所（武器）

    def paint_hl_glow(self, c):
        """光る同期の蒼（武器の光る線・印・弦・輪）。"""
        tone = c.el.tags.get("base", 2.6) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 1471) - 0.5) * 0.5
        return glow_pick(SYNC_GLOW, tone)

    def paint_hl_red(self, c):
        """光る赤い警報灯：まん中ほど明るく、左上に光の点。"""
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 2.2) + inner * 1.4 + (1.4 if (c.i, c.j) == (0, 0) and c.W > 1 else 0.0) \
            + (self.tex(c, 1472) - 0.5) * 0.3
        return glow_pick(ALARM_GLOW, tone)

    def paint_hl_blank(self, c):
        """光る欠落の白（鏡写しの書の写し・隔離の壁・同期の弓の声の光）：ふちが少し暗い。"""
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = c.el.tags.get("base", 3.2) + (0.8 if edge > 0 else 0.0) + (self.tex(c, 1473) - 0.5) * 0.4
        return glow_pick(BLANK_GLOW, tone)

    def paint_hl_page(self, c):
        """書の頁（被験者の名札と同じ白っぽい紙）：stack で横の面に紙の重なりの線、text で灰色の行。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 4.5) + (self.tex(c, 1481) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.4 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["hl_tag"], tone)

    def paint_hl_script(self, c):
        """頁の上の、光る同期の式（式のない所は透明）：短い線と点の行。"""
        if c.face.d not in ("front", "back"):
            return None
        i, j = c.i, c.j
        row = j % 3
        e = self.eid(c)
        if row == 1 and 0 < i < c.W - 1 and (i * 3 + j * 5 + e) % 4 != 0:
            return SYNC_GLOW[2 + (i + j) % 2]
        if row == 2 and (i + e) % 3 == 1:
            return SYNC_GLOW[1]
        return None


class HaloArmorPainter(HaloPaint, RyumonPaint, ArmorPainter):
    pass


class HaloWeaponPainter(HaloPaint, RyumonPaint, Painter):
    pass


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

def seg_ring(w, bone, name, center, radius, count, plane="xz", mat="hl_glow", glow=True, thick=0.5, lit_every=0,
             lit_mat="hl_glow", base=3.0):
    """細い輪：輪にそって向いた短い棒を count 本ならべる（plane：xz＝水平の輪・xy＝z を向く輪・yz＝x を向く輪）。
    棒の太さは thick（大きさ1の箱を inflate で細くする。箱の大きさは整数）。lit_every ごとに、光る節（lit_mat）を重ねる。"""
    cx, cy, cz = center
    inflate = (thick - 1.0) / 2.0
    need = 2.0 * math.pi * radius / count * 1.05
    length = max(1, int(math.ceil(need - 2.0 * inflate)))
    seg = length
    for k in range(count):
        a_deg = 360.0 / count * k
        a = math.radians(a_deg)
        if plane == "xz":
            pos = (cx + math.sin(a) * radius, cy, cz + math.cos(a) * radius)
            w.centered(bone, f"{name}_{k}", pos, (seg, 1, 1), mat, inflate=inflate, rot_deg=SIGN_Y * a_deg, axis="y",
                       glow=glow, tags={"base": base})
        elif plane == "xy":
            pos = (cx + math.cos(a) * radius, cy + math.sin(a) * radius, cz)
            w.centered(bone, f"{name}_{k}", pos, (seg, 1, 1), mat, inflate=inflate, rot_deg=a_deg + 90, axis="z",
                       glow=glow, tags={"base": base})
        else:
            pos = (cx, cy + math.sin(a) * radius, cz + math.cos(a) * radius)
            w.centered(bone, f"{name}_{k}", pos, (1, 1, seg), mat, inflate=inflate, rot_deg=-(a_deg + 90), axis="x",
                       glow=glow, tags={"base": base})
        if lit_every and k % lit_every == 0:
            w.centered(bone, f"{name}_node_{k}", pos, (1, 1, 1), lit_mat, inflate=-0.1, glow=True, tags={"base": 4.0})


def build_sword():
    """封印剣：鍔は丸い封印盤（前を向く）。四つの印がひとつずつ蒼く灯り、四つそろうとまん中のレンズが光る。黒灰の鋼の刃の
    根もとに黄と黒の縞、まん中に蒼く光る溝。刃の上を、細い蒼い輪がめぐる。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("center", (8, 5.5, 8), parent="root")
    w.bone("halo", (8, 15, 8), parent="root")
    marks = ((8, 8.0), (10.5, 5.5), (8, 3.0), (5.5, 5.5))
    for k, (mx, my) in enumerate(marks):
        w.bone(f"mark_{k}", (mx, my, 6.2), parent="root")
    w.box("root", "pommel", (7, -3, 7), (2, 2, 2), "hl_steel", inflate=-0.15, tags={"base": 4.0})
    w.box("root", "pommel_light", (7.5, -3.6, 7.5), (1, 1, 1), "hl_glow", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -1, 7.5), (1, 4, 1), "hl_teal", inflate=0.12, tags={"wrap": True, "base": 3.4})
    w.box("root", "grip_ring", (7, 2.6, 7), (2, 1, 2), "hl_ink", inflate=-0.2, tags={"base": 3.6})
    # 封印盤：前を向いた丸い盤（黒い鋼の縁・鋼の面）と、四つの印・まん中の蒼いレンズ
    for k in range(8):
        a = 45.0 * k + 22.5
        r = math.radians(a)
        w.centered("root", f"dial_rim_{k}", (8 + math.cos(r) * 2.75, 5.5 + math.sin(r) * 2.75, 8.0), (2, 1, 3), "hl_ink",
                   inflate=-0.02, rot_deg=a + 90, axis="z", tags={"base": 3.4})
    w.box("root", "dial", (6, 3.5, 7), (4, 4, 2), "hl_steel", inflate=0.1, tags={"base": 3.8})
    w.box("root", "dial_hub", (6.5, 4, 6.6), (3, 3, 1), "hl_ink", inflate=-0.05)
    w.centered("center", "lens_f", (8, 5.5, 6.25), (1, 1, 1), "hl_glow", inflate=0.12, glow=True, tags={"base": 3.0})
    w.centered("center", "lens_b", (8, 5.5, 9.75), (1, 1, 1), "hl_glow", inflate=0.12, glow=True, tags={"base": 3.0})
    for k, (mx, my) in enumerate(marks):
        w.centered(f"mark_{k}", f"mark_{k}", (mx, my, 6.2), (1, 1, 1), "hl_glow", inflate=-0.05, glow=True, tags={"base": 2.4})
        w.centered(f"mark_{k}", f"mark_back_{k}", (mx, my, 9.8), (1, 1, 1), "hl_glow", inflate=-0.05, glow=True, tags={"base": 2.4})
    # 刃：黒灰の鋼・明るいふち・根もとの黄と黒の縞・まん中の蒼く光る溝
    w.box("root", "blade", (6, 8.4, 7.5), (4, 13, 1), "hl_steel", inflate=-0.2, tags={"base": 3.5})
    w.box("root", "edge_l", (6, 8.4, 7.5), (1, 13, 1), "hl_steel", inflate=-0.12, tags={"base": 5.0})
    w.box("root", "edge_r", (9, 8.4, 7.5), (1, 13, 1), "hl_steel", inflate=-0.12, tags={"base": 5.0})
    w.box("root", "stripes", (6.5, 8.4, 7.5), (3, 2, 1), "hl_hazard", inflate=-0.08)
    w.box("root", "groove", (7.5, 10.8, 7.5), (1, 9, 1), "hl_glow", inflate=-0.1, glow=True, tags={"base": 2.6})
    w.box("root", "tip_0", (6.5, 21.4, 7.5), (3, 1, 1), "hl_steel", inflate=-0.2, tags={"base": 4.4})
    w.box("root", "tip_1", (7, 22.4, 7.5), (2, 1, 1), "hl_steel", inflate=-0.22, tags={"base": 4.8})
    w.box("root", "tip_2", (7.5, 23.4, 7.5), (1, 1, 1), "hl_steel", inflate=-0.26, tags={"base": 5.2})
    # 刃の上をめぐる細い蒼い輪（4つの光る節）
    seg_ring(w, "halo", "halo", (8, 15, 8), 4.2, 16, plane="xz", thick=0.5, lit_every=4, base=2.8)
    # 四つの印は 0.75 秒ずつ順に灯り（大きくなって光る）、四つそろうとまん中が光る
    idle = {"halo": spin("y", 4.0)}
    for k in range(4):
        t0 = 0.25 + 0.75 * k
        idle[f"mark_{k}"] = {"scale": {"0.0": [1, 1, 1], "%.2f" % t0: [1, 1, 1], "%.2f" % (t0 + 0.15): [1.6, 1.6, 1.6],
                                       "3.20": [1.6, 1.6, 1.6], "3.50": [1, 1, 1], "4.0": [1, 1, 1]}}
    idle["center"] = {"scale": {"0.0": [1, 1, 1], "3.10": [1, 1, 1], "3.30": [1.9, 1.9, 1.9], "3.70": [1, 1, 1], "4.0": [1, 1, 1]}}
    use = {"halo": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 720, 0]},
                    "scale": {"0.0": [1, 1, 1], "0.2": [1.45, 1.2, 1.45], "0.6": [1, 1, 1]}},
           "center": {"scale": {"0.0": [1, 1, 1], "0.12": [2.0, 2.0, 2.0], "0.6": [1, 1, 1]}}}
    for k in range(4):
        use[f"mark_{k}"] = {"scale": {"0.0": [1.6, 1.6, 1.6], "0.4": [1.6, 1.6, 1.6], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


def build_greatsword():
    """隔壁大剣：隔壁の鋼板を三枚重ねた幅の広い刃（継ぎ目は黒い鋼）・根もとの黄と黒の縞・鍔の上で回る赤い警報灯。
    攻撃のたびに、鋼板が上へ開いて、警報灯が強く光る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("beacon", (8, 11.3, 8), parent="root")
    w.bone("plate_1", (8, 17, 8), parent="root")
    w.bone("plate_2", (8, 24, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "hl_steel", inflate=-0.15, tags={"base": 4.0})
    w.box("root", "pommel_light", (7.5, -5.6, 7.5), (1, 1, 1), "hl_red", inflate=-0.15, glow=True, tags={"base": 2.6})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "hl_teal", inflate=0.12, tags={"wrap": True, "base": 3.4})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "hl_ink", inflate=-0.2)
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "hl_ink", inflate=-0.2)
    # 鍔：幅の広い鋼の台（黄と黒の縞）と、左右の黒い鋼の端
    w.box("root", "guard", (3.5, 7, 6.5), (9, 2, 3), "hl_hazard", inflate=-0.05)
    w.box("root", "guard_cap_l", (2.5, 6.6, 6.3), (1, 3, 3), "hl_ink", inflate=0.05, tags={"base": 3.4})
    w.box("root", "guard_cap_r", (12.5, 6.6, 6.3), (1, 3, 3), "hl_ink", inflate=0.05, tags={"base": 3.4})
    # 鍔の上の警報灯（鋼の台と、回る赤い灯と、2枚の光の羽根）
    w.box("root", "beacon_base", (6.5, 9, 6.5), (3, 1, 3), "hl_steel", inflate=-0.05, tags={"base": 4.0})
    w.centered("beacon", "lamp", (8, 10.9, 8), (2, 2, 2), "hl_red", inflate=0.05, glow=True, tags={"base": 2.4})
    w.centered("beacon", "lamp_top", (8, 12.3, 8), (1, 1, 1), "hl_steel", inflate=-0.1, tags={"base": 4.6})
    w.centered("beacon", "vane_a", (9.8, 10.9, 8), (2, 1, 0), "hl_red", glow=True, tags={"base": 3.6})
    w.centered("beacon", "vane_b", (6.2, 10.9, 8), (2, 1, 0), "hl_red", glow=True, tags={"base": 3.6})
    # 刃：三枚の鋼板（下から上へ、少しずつ細く）・継ぎ目・ふち・根もとの縞
    w.box("root", "plate_0", (5, 12.6, 7.4), (6, 5, 1), "hl_steel", inflate=0.0, tags={"base": 3.4, "rivets": True})
    w.box("root", "stripes", (5, 12.6, 7.25), (6, 2, 1), "hl_hazard", inflate=-0.1)
    w.box("root", "seam_0", (5, 17.0, 7.3), (6, 1, 1), "hl_ink", inflate=-0.25)
    w.box("plate_1", "plate_1", (5.2, 17.4, 7.5), (6, 7, 1), "hl_steel", inflate=-0.1, tags={"base": 3.6, "rivets": True})
    w.box("plate_1", "edge_1l", (5.2, 17.4, 7.5), (1, 7, 1), "hl_steel", inflate=-0.05, tags={"base": 5.0})
    w.box("plate_1", "seam_1", (5.2, 23.6, 7.4), (6, 1, 1), "hl_ink", inflate=-0.25)
    w.box("plate_2", "plate_2", (5.6, 24.2, 7.5), (5, 7, 1), "hl_steel", inflate=-0.12, tags={"base": 3.8})
    w.box("plate_2", "edge_2l", (5.6, 24.2, 7.5), (1, 7, 1), "hl_steel", inflate=-0.08, tags={"base": 5.2})
    w.box("plate_2", "tip_0", (6, 31.2, 7.5), (4, 1, 1), "hl_steel", inflate=-0.12, tags={"base": 4.4})
    w.box("plate_2", "tip_1", (6.5, 32.2, 7.5), (3, 1, 1), "hl_steel", inflate=-0.14, tags={"base": 4.7})
    w.box("plate_2", "tip_2", (7, 33.2, 7.5), (2, 1, 1), "hl_steel", inflate=-0.18, tags={"base": 5.0})
    w.box("plate_2", "tip_3", (7.5, 34.2, 7.5), (1, 1, 1), "hl_steel", inflate=-0.22, tags={"base": 5.3})
    # 刃のまん中の蒼い光の筋（鋼板ごと）
    w.box("root", "line_0", (7.5, 14.8, 7.0), (1, 2, 1), "hl_glow", inflate=-0.3, glow=True, tags={"base": 2.4})
    w.box("plate_1", "line_1", (7.7, 18.4, 7.2), (1, 5, 1), "hl_glow", inflate=-0.3, glow=True, tags={"base": 2.4})
    w.box("plate_2", "line_2", (7.6, 25.2, 7.2), (1, 5, 1), "hl_glow", inflate=-0.3, glow=True, tags={"base": 2.4})
    idle = {"beacon": spin("y", 2.0),
            "plate_1": {"position": {"0.0": [0, 0, 0], "1.0": [0, 0.15, 0], "2.0": [0, 0, 0]}},
            "plate_2": {"position": {"0.0": [0, 0, 0], "1.0": [0, 0.3, 0], "2.0": [0, 0, 0]}}}
    use = {"beacon": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 1080, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.12": [1.7, 1.7, 1.7], "0.6": [1, 1, 1]}},
           "plate_1": {"position": {"0.0": [0, 0, 0], "0.15": [0, 1.0, 0], "0.6": [0, 0, 0]}},
           "plate_2": {"position": {"0.0": [0, 0, 0], "0.15": [0, 2.0, 0], "0.6": [0, 0, 0]}}}
    return w, anim(w.name, 2.0, idle, 0.6, use)


def build_grimoire():
    """鏡写しの書（杖から魔導書）：黒い鋼の表紙と、裏の丸い封印の留め金（黄と黒の縞の輪）。白っぽい頁に蒼く光る同期の式。
    左上に、白く光る同じ書（写し）が浮かび、浮き沈みも頁のめくれも鏡のように写す（めくれる向きは逆）。二つの書のあいだに
    蒼い糸の粒。本のまん中と向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    gx, gy = cx - 8.5, cy + 5.0
    w.bone("ghost", (gx, gy, cz))
    w.bone("ghost_page", (gx, gy, cz - 0.58), parent="ghost")
    w.bone("thread", (cx - 4.2, cy + 3.2, cz))
    # 表紙（裏が +z）と背・角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "hl_steel", tags={"base": 3.0, "panel": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "hl_steel", tags={"base": 3.0, "panel": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "hl_ink", inflate=0.05, tags={"lines": True, "base": 3.0})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "hl_hazard", inflate=0.06)
    # 裏の丸い封印の留め金（縞の輪と、まん中の蒼い光）
    for k in range(6):
        a = 60.0 * k
        r = math.radians(a)
        w.centered("book", f"clasp_{k}", (8 + math.cos(r) * 1.7, 8.5 + math.sin(r) * 1.7, 9.2), (2, 1, 1), "hl_hazard",
                   inflate=-0.12, rot_deg=a + 90, axis="z")
    w.centered("book", "clasp_core", (8, 8.5, 9.3), (1, 1, 1), "hl_glow", inflate=0.1, glow=True, tags={"base": 3.2})
    # 頁と、光る同期の式
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "hl_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "hl_page", tags={"stack": True})
    w.box("book", "script_l", (3, 4.5, 6.85), (5, 8, 0), "hl_script", glow=True)
    w.box("book", "script_r", (8, 4.5, 6.85), (5, 8, 0), "hl_script", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "hl_page", tags={"base": 4.8})
    w.box("page", "turning_script", (8, 4.5, 6.88), (5, 8, 0), "hl_script", glow=True)
    # 写し：白く光る、少し小さな同じ書（表紙・頁・めくれる頁）
    s = 0.6
    gw, gh = 10.0 * s, 9.0 * s
    w.box("ghost", "ghost_cover", (gx - gw / 2.0, gy - gh / 2.0, cz + 0.4), (6, 5, 1), "hl_blank", inflate=-0.05, glow=True,
          tags={"base": 2.6})
    w.box("ghost", "ghost_pages", (gx - gw / 2.0 + 0.5, gy - gh / 2.0 + 0.4, cz - 0.6), (5, 4, 1), "hl_blank", inflate=-0.1,
          glow=True, tags={"base": 4.2})
    w.box("ghost_page", "ghost_turning", (gx, gy - gh / 2.0 + 0.4, cz - 0.62), (3, 4, 0), "hl_blank", glow=True,
          tags={"base": 3.8})
    # 二つの書のあいだの、蒼い糸の粒
    for k in range(4):
        t = (k + 1) / 5.0
        px = (cx - 3.2) + (gx + 2.4 - (cx - 3.2)) * t
        py = (cy + 2.6) + (gy - 1.2 - (cy + 2.6)) * t
        w.centered("thread", f"bead_{k}", (px, py, cz), (1, 1, 1), "hl_glow", inflate=-0.3, glow=True, tags={"base": 3.0})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    turn_mirror = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, -180, 0],
                                "4.0": {"pre": [0, -180, 0], "post": [0, 0, 0]}, "4.9": [0, -180, 0], "6.0": [0, -180, 0]}}
    idle = {"book": bob, "ghost": bob, "page": turn, "ghost_page": turn_mirror,
            "thread": {"scale": {"0.0": [1, 1, 1], "1.5": [1, 1.25, 1], "3.0": [1, 1, 1], "4.5": [1, 1.25, 1], "6.0": [1, 1, 1]}}}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "ghost_page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, -180, 0], "0.31": [0, 0, 0], "0.6": [0, -180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "ghost": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]},
                  "scale": {"0.0": [1, 1, 1], "0.15": [1.35, 1.35, 1.35], "0.7": [1, 1, 1]}},
        "thread": {"scale": {"0.0": [1, 1, 1], "0.15": [1.5, 1.5, 1.5], "0.7": [1, 1, 1]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


def build_bell_staff():
    """遊環鈴杖：黒灰の鋼の柄（黒い鋼の節・青緑の握り）の先に、前を向いた大きな蒼い輪（4つの光る節）。まん中に同期の核が浮かび、
    柄の先と細い腕でつながる。輪の左右に、四つの白い小さな輪（遊環）が通してあり、ゆれて鳴る。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("core", (8, 21, 8), parent="root")
    w.bone("loop", (8, 21, 8), parent="root")
    rings = ((-1, 150.0), (-1, 210.0), (1, 30.0), (1, 330.0))
    for k, (side, a_deg) in enumerate(rings):
        a = math.radians(a_deg)
        w.bone(f"ring_{k}", (8 + math.cos(a) * 4.6, 21 + math.sin(a) * 4.6, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "hl_steel", inflate=-0.3, tags={"base": 4.0})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 22, 1), "hl_steel", inflate=-0.05, tags={"base": 3.4, "panel": True})
    for k, y in enumerate((-4, 7)):
        w.box("root", f"node_{k}", (7, y, 7), (2, 2, 2), "hl_ink", inflate=-0.3, tags={"base": 3.4})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "hl_teal", inflate=-0.3, tags={"wrap": True, "base": 3.4})
    w.box("root", "collar", (7, 14.6, 7), (2, 2, 2), "hl_hazard", inflate=-0.2)
    # 大きな蒼い輪（前を向く。下は柄にかかる）と、まん中の核へ向かう細い腕
    seg_ring(w, "loop", "loop", (8, 21, 8), 4.6, 20, plane="xy", mat="hl_steel", glow=False, thick=1.0, base=3.8,
             lit_every=5, lit_mat="hl_glow")
    w.box("root", "neck", (7.5, 16.4, 7.5), (1, 2, 1), "hl_steel", inflate=-0.1, tags={"base": 4.0})
    w.box("root", "spoke", (7.5, 17.9, 7.5), (1, 2, 1), "hl_glow", inflate=-0.3, glow=True, tags={"base": 2.6})
    w.centered("core", "core", (8, 21, 8), (2, 2, 2), "hl_glow", inflate=0.08, glow=True, tags={"base": 3.4})
    w.centered("core", "core_shell", (8, 21, 8), (2, 2, 2), "hl_blank", inflate=-0.3, rot_deg=45, axis="y", glow=True,
               tags={"base": 4.2})
    # 四つの遊環（白い小さな輪。大きな輪の左右に通る）
    for k, (side, a_deg) in enumerate(rings):
        a = math.radians(a_deg)
        hx, hy = 8 + math.cos(a) * 4.6, 21 + math.sin(a) * 4.6
        seg_ring(w, f"ring_{k}", f"ring_{k}", (hx + side * 0.2, hy - 1.5, 8), 1.25, 8, plane="xy", mat="hl_white", glow=False,
                 thick=0.5, base=5.0)
    # 核は2秒ごとに脈を打ち、四つの遊環が少しずつ違う間でゆれる
    idle = {"core": {"scale": {"0.0": [1, 1, 1], "0.3": [1.35, 1.35, 1.35], "1.0": [1, 1, 1], "2.0": [1, 1, 1]},
                     "rotation": {"0.0": [0, 0, 0], "2.0": [0, 180, 0]}}}
    for k in range(4):
        sw = 7 if k % 2 == 0 else -7
        idle[f"ring_{k}"] = {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, sw], "1.0": [0, 0, 0], "1.5": [0, 0, -sw],
                                          "2.0": [0, 0, 0]}}
    use = {"core": {"scale": {"0.0": [1, 1, 1], "0.15": [1.9, 1.9, 1.9], "0.8": [1, 1, 1]}},
           "loop": {"scale": {"0.0": [1, 1, 1], "0.15": [1.15, 1.15, 1.15], "0.8": [1, 1, 1]}}}
    for k in range(4):
        sw = 22 if k % 2 == 0 else -22
        use[f"ring_{k}"] = {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, sw], "0.32": [0, 0, -sw * 0.7],
                                         "0.55": [0, 0, sw * 0.3], "0.8": [0, 0, 0]}}
    return w, anim(w.name, 2.0, idle, 0.8, use)


BOW_SEGS = ((5, 4, 8.1), (9, 4, 8.7), (13, 4, 9.5), (17, 3, 10.2))


def build_bow():
    """警報弓：黒灰の鋼の腕（背に黄と黒の縞・黒い鋼の継ぎ目）。腕の先の赤い警報灯が、かわるがわる灯る。弦は蒼く光る同期の糸。
    握りの前に、鋼の小さな受信器（蒼いガラス）。弦の位置と持ち方は灼鋼・鍛鉄・白磁の弓と同じ。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("lamp_u", (10.4, 20.6, 8), parent="upper")
    w.bone("lamp_l", (10.4, -15.6, 8), parent="lower")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "hl_teal", inflate=-0.1, tags={"wrap": True, "base": 3.4})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "hl_hazard", inflate=-0.05)
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "hl_hazard", inflate=-0.05)
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "hl_glow", inflate=-0.1, glow=True)
    w.box("root", "sensor", (5.6, 1.6, 7.2), (1, 2, 2), "hl_steel", inflate=-0.05, tags={"base": 4.0})
    w.box("root", "sensor_eye", (5.1, 2.1, 7.6), (1, 1, 1), "hl_glow", inflate=-0.15, glow=True, tags={"base": 3.2})
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "hl_steel", inflate=0.15, tags={"base": 3.6})
            w.box(bone, f"stripe_{k}", (x - 1.05, yy + 0.5, 7.5), (1, h - 1, 1), "hl_hazard", inflate=-0.3)
        w.box("upper", f"joint_{k}", (x - 0.75, y0 + h - 1, 7.5), (1, 1, 1), "hl_ink", inflate=0.08)
        w.box("lower", f"joint_{k}", (x - 0.75, 5 - y0 - h, 7.5), (1, 1, 1), "hl_ink", inflate=0.08)
    # 腕の先：鋼の受けと、赤い警報灯
    for bone, lamp, y in (("upper", "lamp_u", 20.6), ("lower", "lamp_l", -15.6)):
        w.centered(bone, "tip_cup", (10.4, y, 8.0), (2, 1, 2), "hl_steel", inflate=-0.1, tags={"base": 4.2})
        w.centered(lamp, "lamp", (10.4, y + (0.9 if y > 0 else -0.9), 8.0), (1, 1, 1), "hl_red", inflate=0.15, glow=True,
                   tags={"base": 2.6})
    # 蒼く光る弦（x 10.75〜11.0。灼鋼・鍛鉄・白磁の弓と同じ所）
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "hl_glow", inflate=-0.38, glow=True, tags={"base": 3.0})
    on, off = [1.6, 1.6, 1.6], [1, 1, 1]
    idle = {"lamp_u": {"scale": {"0.0": on, "0.45": on, "0.5": off, "0.95": off, "1.0": on}},
            "lamp_l": {"scale": {"0.0": off, "0.45": off, "0.5": on, "0.95": on, "1.0": off}},
            "upper": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 0.8], "1.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, -0.8], "1.0": [0, 0, 0]}}}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "lamp_u": {"scale": {"0.0": [2.0, 2.0, 2.0], "0.5": off}},
           "lamp_l": {"scale": {"0.0": [2.0, 2.0, 2.0], "0.5": off}}}
    return w, anim(w.name, 1.0, idle, 0.5, use)


def build_daggers():
    """糸断ち：細い黒い刃と、蒼く光る両のふちと切っ先。黒い鋼の鍔の前と裏に蒼いガラス。柄頭の輪から、断たれた蒼い糸の端が
    下がる。手のまわりを、二重のらせんの光の粒（二本の同期の糸）がめぐる。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("helix", (8, 3.0, 8), parent="root")
    w.bone("cut", (8, -2.0, 8), parent="root")
    w.box("root", "pommel", (7, -2, 7), (2, 1, 2), "hl_steel", inflate=-0.15, tags={"base": 4.0})
    w.box("root", "grip", (7.5, -1.2, 7.5), (1, 5, 1), "hl_teal", inflate=0.15, tags={"wrap": True, "base": 3.2})
    w.box("root", "guard", (6, 3.8, 7), (4, 1, 2), "hl_ink", inflate=-0.15, tags={"base": 3.4})
    w.box("root", "guard_eye_f", (7.5, 3.8, 6.6), (1, 1, 1), "hl_glow", inflate=-0.12, glow=True)
    w.box("root", "guard_eye_b", (7.5, 3.8, 8.4), (1, 1, 1), "hl_glow", inflate=-0.12, glow=True)
    w.box("root", "blade", (7, 4.8, 7.5), (2, 10, 1), "hl_ink", inflate=-0.25, tags={"base": 3.6})
    w.box("root", "edge_l", (6.6, 5.0, 7.5), (1, 9, 1), "hl_glow", inflate=-0.33, glow=True, tags={"base": 2.8})
    w.box("root", "edge_r", (8.4, 5.0, 7.5), (1, 9, 1), "hl_glow", inflate=-0.33, glow=True, tags={"base": 2.8})
    w.box("root", "tip_0", (7, 14.8, 7.5), (2, 1, 1), "hl_ink", inflate=-0.27, tags={"base": 4.0})
    w.box("root", "tip_1", (7.5, 15.6, 7.5), (1, 1, 1), "hl_ink", inflate=-0.3, tags={"base": 4.4})
    w.box("root", "tip_glow", (7.5, 16.3, 7.5), (1, 1, 1), "hl_glow", inflate=-0.34, glow=True, tags={"base": 4.0})
    # 断たれた糸の端（柄頭の輪から下がる）
    w.box("cut", "loop", (7.5, -2.4, 7.5), (1, 1, 1), "hl_steel", inflate=-0.3)
    w.box("cut", "thread", (7.5, -5.4, 8.0), (1, 3, 0), "hl_glow", glow=True, tags={"base": 2.6})
    w.box("cut", "thread_end", (7.5, -6.2, 8.0), (1, 1, 0), "hl_glow", glow=True, tags={"base": 4.2})
    # 二重のらせん（二本の糸。高さを変えて 6 粒ずつ）
    for strand in range(2):
        for k in range(6):
            a = math.radians(60 * k + 180 * strand)
            y = 0.6 + k * 1.0
            w.centered("helix", f"bead_{strand}_{k}", (8 + math.sin(a) * 4.0, y, 8 + math.cos(a) * 4.0), (1, 1, 1), "hl_glow",
                       inflate=-0.22, glow=True, tags={"base": 2.4 + 0.5 * (k % 3)})
    idle = {"helix": spin("y", 2.0),
            "cut": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 0, 8], "1.5": [0, 0, -8], "2.0": [0, 0, 0]}}}
    use = {"helix": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                     "scale": {"0.0": [1, 1, 1], "0.15": [1.45, 1.2, 1.45], "0.5": [1, 1, 1]}},
           "cut": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 26], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 2.0, idle, 0.5, use)


def build_gauntlets():
    """隔離籠手（腕の座標。Java 版の籠手と同じ。両手にはめる）：黒い鋼の袖口・黄と黒の縞の帯・黒灰の鋼の甲と拳。手の甲に
    隔離兵器の壁の発生器（鋼の台と二本の角。角の先が蒼く灯る）。攻撃のたびに、角のあいだに白い壁が立つ。手首を蒼い輪がめぐる。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("tips", (8, 9.6, 4.4), parent="root")
    w.bone("wall", (8, 7.9, 4.2), parent="root")
    w.bone("cuff_ring", (8, 4.6, 8), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "hl_ink", inflate=0.2, tags={"base": 3.0, "lines": True})
    w.box("root", "cuff_band", (5.5, 5.5, 5.5), (5, 1, 5), "hl_hazard", inflate=0.3)
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "hl_steel", inflate=0.05, tags={"base": 3.6})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "hl_steel", inflate=-0.05, tags={"base": 3.4})
    w.box("root", "knuckle_joint", (5.5, 9.0, 5.5), (5, 1, 5), "hl_ink", inflate=0.12)
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "hl_steel", inflate=0.2, tags={"base": 4.0})
    # 手の甲の壁の発生器：鋼の台・二本の角（先が蒼く灯る）・角のあいだの白い壁（ふだんは見えない）
    w.box("root", "emitter", (6, 6.6, 4.6), (4, 2, 1), "hl_steel", inflate=-0.02, tags={"base": 4.2})
    for side, x in (("l", 6.3), ("r", 9.7)):
        w.centered("root", f"prong_{side}", (x, 8.6, 4.4), (1, 3, 1), "hl_ink", inflate=-0.12, tags={"base": 3.4})
        w.centered("tips", f"tip_{side}", (x, 10.3, 4.4), (1, 1, 1), "hl_glow", inflate=0.05, glow=True, tags={"base": 3.2})
    w.centered("wall", "wall", (8, 8.6, 4.2), (3, 3, 0), "hl_blank", glow=True, tags={"base": 3.6})
    # 手首をめぐる蒼い輪
    seg_ring(w, "cuff_ring", "ring", (8, 4.6, 8), 4.4, 16, plane="xz", thick=0.5, lit_every=4, base=2.8)
    hidden = [1, 0.01, 1]
    idle = repeat({"tips": {"scale": {"0.0": [1, 1, 1], "0.3": [1.4, 1.4, 1.4], "1.0": [1, 1, 1]}}}, 1.0, 4)
    idle["cuff_ring"] = spin("y", 4.0)
    idle["wall"] = {"scale": {"0.0": hidden, "4.0": hidden}}
    use = {"wall": {"scale": {"0.0": hidden, "0.08": [1, 1, 1], "0.4": [1, 1, 1], "0.5": hidden}},
           "tips": {"scale": {"0.0": [1, 1, 1], "0.08": [1.8, 1.8, 1.8], "0.5": [1, 1, 1]}},
           "cuff_ring": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 540, 0]},
                         "scale": {"0.0": [1, 1, 1], "0.12": [1.35, 1.2, 1.35], "0.5": [1, 1, 1]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "蒼環の封印剣（ナイト）",
     "丸い封印盤の鍔の四つの印が、ひとつずつ灯る\n黄と黒の縞の根もとと、刃の上をめぐる蒼い輪"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "蒼環の隔壁大剣（ナイト）",
     "隔壁の鋼板を三枚重ねた刃（攻撃のたびに開く）\n鍔の上で回る赤い警報灯"),
    (build_grimoire, "staff", grimoire_display, "蒼環の鏡写しの書（ウィザード）",
     "封印の留め金の黒い鋼の書と、頁に光る同期の式\n左上に浮かぶ白い写しが、めくれまで鏡のように写す"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "蒼環の遊環鈴杖（ヒーラー）",
     "杖の先の大きな輪と、まん中で脈を打つ同期の核\n輪に通した四つの白い遊環が、ゆれて鳴る"),
    (build_bow, "bow", lambda: java_display("bow"), "蒼環の警報弓（アーチャー）",
     "黄と黒の縞の鋼の腕・蒼く光る同期の糸の弦\n腕の先の赤い警報灯が、かわるがわる灯る"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "蒼環の糸断ち（ローグ）",
     "細い黒い刃の、蒼く光るふち・断たれた糸の端\n手のまわりをめぐる、二重のらせんの光の粒"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "蒼環の隔離籠手（モンク）",
     "手の甲の壁の発生器（攻撃のたびに白い壁が立つ）\n黄と黒の縞の帯と、手首をめぐる蒼い輪（両手にはめる）"),
)


# ================================================================ 14階のボスのレア「同期の弓」（エピック）

def build_sync_bow():
    """同期の弓：溶けあった体のような白い腕（背に蒼く光る糸の線）。腕の先に、x を向いた二つの白い輪（まん中に光る節）。
    それぞれの輪から三本の蒼い同期の糸がのび、握りの前でひとつの弦に結ばれる。握りのまわりを、ひとつの拍で明滅する六つの
    白い光がめぐる。弦の位置と持ち方は、ほかの弓と同じ。"""
    w = Weapon("sync_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("halo_u", (10.6, 21.4, 8), parent="upper")
    w.bone("halo_l", (10.6, -16.4, 8), parent="lower")
    w.bone("threads", (10.7, 2.5, 8), parent="root")
    w.bone("voices", (8, 2.5, 8), parent="root")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "hl_teal", inflate=-0.1, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "hl_white", inflate=0.0, tags={"base": 5.0})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "hl_white", inflate=0.0, tags={"base": 5.0})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "hl_glow", inflate=-0.1, glow=True, tags={"base": 3.6})
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy in (("upper", y0), ("lower", 5 - y0 - h)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "hl_white", inflate=0.22, tags={"base": 4.6 - 0.2 * k})
            w.box(bone, f"inlay_{k}", (x - 1.08, yy + 0.5, 7.5), (1, h - 1, 1), "hl_glow", inflate=-0.34, glow=True,
                  tags={"base": 2.4})
        # 腕の節：溶けあった体のような、白い小さなふくらみ（腕の背の側）
        w.box("upper", f"bulb_{k}", (x - 1.25, y0 + h - 1.2, 7.5), (1, 1, 1), "hl_white", inflate=0.12, tags={"base": 5.4})
        w.box("lower", f"bulb_{k}", (x - 1.25, 5 - y0 - h + 0.2, 7.5), (1, 1, 1), "hl_white", inflate=0.12, tags={"base": 5.4})
    # 腕の先の白い輪（x を向く）と、まん中の光る節
    for bone, y in (("halo_u", 21.4), ("halo_l", -16.4)):
        seg_ring(w, bone, bone + "_seg", (10.6, y, 8.0), 2.3, 12, plane="yz", mat="hl_white", glow=False, thick=0.6, base=5.0,
                 lit_every=3, lit_mat="hl_blank")
        w.centered(bone, bone + "_node", (10.6, y, 8.0), (1, 1, 1), "hl_glow", inflate=-0.05, glow=True, tags={"base": 4.0})
    # 三本の糸が、握りの前（y 2.5）で一つに結ばれる（上と下）
    for k, dz in enumerate((-0.9, 0.0, 0.9)):
        for half, (y0, y1) in (("u", (21.4, 2.5)), ("l", (-16.4, 2.5))):
            length = int(round(abs(y1 - y0)))
            ang = math.degrees(math.atan2(dz, abs(y1 - y0)))
            cy = (y0 + y1) / 2.0
            sign = 1 if half == "u" else -1
            w.centered("threads", f"thread_{half}_{k}", (10.7, cy, 8.0 + dz / 2.0), (1, length, 1), "hl_glow", inflate=-0.4,
                       rot_deg=sign * ang, axis="x", glow=True, tags={"base": 3.0 if k == 1 else 2.4})
    w.centered("threads", "knot", (10.7, 2.5, 8.0), (1, 1, 1), "hl_blank", inflate=-0.15, glow=True, tags={"base": 4.4})
    # 握りのまわりの細い蒼い輪と、六つの白い光（ひとつの声で歌う、たくさんの声）
    seg_ring(w, "voices", "voice_ring", (8, 2.5, 8), 3.4, 18, plane="xz", thick=0.4, base=2.4)
    for k in range(6):
        a = math.radians(60 * k)
        w.centered("voices", f"voice_{k}", (8 + math.sin(a) * 3.4, 2.5 + (0.5 if k % 2 else -0.5), 8 + math.cos(a) * 3.4),
                   (1, 1, 1), "hl_blank", inflate=0.05, glow=True, tags={"base": 4.0})
    pulse = {"0.0": [1, 1, 1], "0.2": [1.5, 1.5, 1.5], "0.75": [1, 1, 1], "1.5": [1, 1, 1]}
    idle = {"voices": {"rotation": spin("y", 3.0)["rotation"],
                       "scale": {"0.0": [1, 1, 1], "0.2": [1.15, 1.15, 1.15], "0.75": [1, 1, 1], "1.5": [1, 1, 1],
                                 "1.7": [1.15, 1.15, 1.15], "2.25": [1, 1, 1], "3.0": [1, 1, 1]}},
            "halo_u": {"rotation": spin("x", 3.0)["rotation"]},
            "halo_l": {"rotation": spin("x", 3.0, sign=-1)["rotation"]},
            "threads": {"scale": {"0.0": [1, 1, 1], "0.2": [1.6, 1, 1.6], "0.75": [1, 1, 1], "1.5": [1, 1, 1],
                                  "1.7": [1.6, 1, 1.6], "2.25": [1, 1, 1], "3.0": [1, 1, 1]}}}
    for k in range(6):
        idle[f"voice_{k}"] = {"scale": dict(pulse)}
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -6], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 6], "0.5": [0, 0, 0]}},
           "voices": {"rotation": {"0.0": [0, 0, 0], "0.5": [0, 720, 0]},
                      "scale": {"0.0": [1, 1, 1], "0.15": [1.6, 1.3, 1.6], "0.5": [1, 1, 1]}},
           "threads": {"scale": {"0.0": [2.2, 1, 2.2], "0.5": [1, 1, 1]}},
           "halo_u": {"rotation": {"0.0": [0, 0, 0], "0.5": [720, 0, 0]}},
           "halo_l": {"rotation": {"0.0": [0, 0, 0], "0.5": [-720, 0, 0]}}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


RARE = (build_sync_bow, "bow", lambda: java_display("bow"), "同期の弓（アーチャー）",
        "白い腕の先の二つの白い輪から、三本ずつの蒼い糸\n握りの前でひとつの弦に結ばれる・めぐる六つの白い光（エピック）")


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), HaloWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def halo_ring(g, bone, name, center, radius, count, mat="hl_thread", tags=None):
    """防具の輪（頭の上の輪など。水平。光らない）：輪にそって向いた短い棒を count 本（大きさ2×1×1を細くした箱）。"""
    cx, cy, cz = center
    for k in range(count):
        a_deg = 360.0 / count * k
        a = math.radians(a_deg)
        x, z = cx + math.sin(a) * radius, cz + math.cos(a) * radius
        g.cube(bone, f"{name}_{k}", (x - 1.0, cy - 0.5, z - 0.5), (2, 1, 1), mat, inflate=-0.2, rot=(0, a_deg, 0),
               pivot=(x, cy, z), tags=tags or {"base": 4.6})


def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 兜：隔壁の鋼の兜・黒い鋼の面の帯と、赤い警報のガラスの目の筋・頭の上の黄と黒の縞の板・頬当て・耳の受信器
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "hl_steel", inflate=1.0, tags={"base": 3.6, "rivets": True})
    g.cube(H, "visor", (-3.5, 26.4, -5.35), (7, 2, 1), "hl_ink", tags={"base": 2.6})
    g.cube(H, "eye_slit", (-3.0, 26.9, -5.7), (6, 1, 1), "hl_alarm", inflate=-0.2, tags={"base": 3.6})
    g.cube(H, "crest", (-0.5, 32.4, -4), (1, 2, 8), "hl_hazard", inflate=0.05)
    pair(g, H, H, "cheek", (-5.2, 24.2, -4.6), (1, 4, 5), "hl_steel", tags={"base": 3.2, "trim_hazard": True})
    pair(g, H, H, "ear", (-5.5, 27.6, -0.5), (1, 2, 2), "hl_ink", tags={"base": 3.0})
    pair(g, H, H, "ear_lens", (-5.75, 28.1, 0.0), (1, 1, 1), "hl_glass", inflate=-0.1, tags={"base": 3.4})
    # 胴：隔壁の鋼板（横の継ぎ目）・胸の丸い封印盤（四つの印）・黒い鋼の帯・草摺（下のふちが縞）
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "hl_steel", inflate=1.0, tags={"base": 3.6, "panel": True})
    g.cube(B, "dial", (-2, 17.5, -3.4), (4, 4, 1), "hl_ink", inflate=-0.05, tags={"base": 3.2})
    g.cube(B, "dial_core", (-0.5, 19.0, -3.65), (1, 1, 1), "hl_glass", inflate=0.05, tags={"base": 3.6})
    for k, (x, y) in enumerate(((-0.5, 20.6), (1.1, 19.0), (-0.5, 17.4), (-2.1, 19.0))):
        g.cube(B, f"mark_{k}", (x, y, -3.8), (1, 1, 1), "hl_thread", inflate=-0.22, tags={"base": 5.2})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "hl_ink", inflate=-0.2, tags={"lines": True})
    g.cube(B, "tasset", (-3.5, 6.5, -3.4), (7, 4, 1), "hl_steel", tags={"base": 3.4, "trim_hazard": True})
    g.cube(B, "tasset_back", (-3.5, 6.5, 2.4), (7, 4, 1), "hl_steel", tags={"base": 3.2, "trim_hazard": True})
    # 腕：黒い鋼の下着に、鋼の二の腕と小手・縞の肩当て（上の板）と鋼の肩当て（下の板）
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "hl_ink", inflate=0.55, tags={"base": 2.8, "lines": True})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "hl_steel", inflate=-0.3, tags={"base": 3.6})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "hl_steel", inflate=-0.3, tags={"base": 3.8, "trim_hazard": True})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "hl_hazard", rot=(0, 0, -12), pivot=(-5, 23, 0))
    pair(g, RA, LA, "pauldron_1", (-9.8, 20.0, -3.0), (6, 2, 6), "hl_steel", rot=(0, 0, -20), pivot=(-5, 23, 0),
         tags={"base": 3.4})
    # 脚：鋼の脚甲・縞の膝・腿の継ぎ目
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "hl_steel", inflate=0.6, tags={"base": 3.6})
    pair(g, RL, LL, "knee", (-3.4, 5.0, -3.1), (3, 3, 1), "hl_hazard")
    pair(g, RL, LL, "thigh_seam", (-4.6, 9.0, -2.7), (5, 1, 5), "hl_ink", inflate=-0.05)
    # 足：鋼の鉄靴・厚い黒い鋼の底・鋼のつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "hl_steel", inflate=0.8, tags={"base": 3.5})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "hl_ink", inflate=-0.05)
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "hl_steel", inflate=0.05, tags={"base": 4.4})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 同期冠：額をめぐる細い黒い鋼の輪・こめかみの二つの受信器（蒼いガラス）・前の小さな糸の節・目の前の薄い蒼いガラスの板
    g.cube(H, "ring_f", (-5, 29, -5), (10, 1, 1), "hl_ink", inflate=-0.2, tags={"base": 3.6})
    g.cube(H, "ring_b", (-5, 29, 4), (10, 1, 1), "hl_ink", inflate=-0.2, tags={"base": 3.6})
    pair(g, H, H, "ring_s", (-5, 29, -4), (1, 1, 8), "hl_ink", inflate=-0.2, tags={"base": 3.6})
    pair(g, H, H, "receiver", (-5.6, 27.6, -1.5), (1, 3, 3), "hl_steel", tags={"base": 3.8})
    pair(g, H, H, "receiver_eye", (-5.85, 28.6, -0.5), (1, 1, 1), "hl_glass", inflate=-0.05, tags={"base": 3.8})
    pair(g, H, H, "antenna", (-5.3, 30.4, 0.0), (1, 3, 1), "hl_ink", inflate=-0.3, rot=(0, 0, 12), pivot=(-4.8, 30.4, 0.5))
    g.cube(H, "node", (-0.5, 29.0, -5.35), (1, 1, 1), "hl_thread", inflate=0.05, tags={"base": 5.0})
    g.cube(H, "visor", (-3.5, 26.8, -4.95), (7, 2, 1), "hl_glass", inflate=-0.3, tags={"base": 3.2})
    # 研究衣：深い青緑の、襟の高い長い上着・銀白の襟の折り返し・胸の当番の札・黒い鋼の帯と腰の小さな機械・うしろのすそ
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "hl_teal", inflate=0.75, tags={"base": 3.0})
    pair(g, B, B, "lapel", (-3.2, 15, -3.05), (1, 7, 1), "hl_teal", tags={"base": 5.0})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "hl_teal", inflate=0.3, tags={"base": 3.4, "trim_top": "hl_thread"})
    g.cube(B, "tag", (0.6, 18.4, -3.2), (2, 2, 1), "hl_tag", inflate=-0.1)
    g.cube(B, "tag_clip", (1.1, 20.2, -3.25), (1, 1, 1), "hl_ink", inflate=-0.2)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "hl_ink", inflate=0.12, tags={"base": 3.0})
    g.cube(B, "device", (-6.2, 8.6, -1.5), (2, 3, 3), "hl_steel", tags={"base": 3.8})
    g.cube(B, "device_eye", (-6.45, 9.6, -0.5), (1, 1, 1), "hl_glass", inflate=-0.05)
    # 冠の受信器から腰の機械へ下がる細い線（右の胸の前を通る）
    g.cube(B, "cable", (-4.1, 12.0, -3.3), (1, 11, 1), "hl_ink", inflate=-0.3, tags={"base": 3.4})
    g.cube(B, "cable_clip", (-4.1, 17.0, -3.45), (1, 1, 1), "hl_thread", inflate=-0.15, tags={"base": 5.0})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "hl_teal", tags={"base": 2.9, "trim": "hl_thread"})
    g.cube(B, "tail_back", (-4, 6.5, 2.3), (8, 6, 1), "hl_teal", tags={"base": 2.8, "trim": "hl_thread"})
    # 背の蒼環の紋（研究員の印。8つの点の輪）
    for k in range(8):
        a = math.radians(45 * k)
        g.cube(B, f"emblem_{k}", (math.sin(a) * 2.0 - 0.5, 18.0 + math.cos(a) * 2.0, 2.6), (1, 1, 1), "hl_thread", inflate=-0.12,
               tags={"base": 5.0})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "hl_teal", inflate=0.5, tags={"base": 3.0, "threads": "side"})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "hl_sync", inflate=-0.4, tags={"base": 4.4, "trim": "hl_thread"})
    # 下衣：深い青緑と、すその蒼い線
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "hl_teal", inflate=0.75, tags={"base": 2.9})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 2, 6), "hl_teal", inflate=0.5, tags={"base": 2.6, "trim": "hl_thread"})
    # 短靴：灰色の同期の布と、黒い鋼の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "hl_gray", inflate=0.6, tags={"base": 3.4})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "hl_steel", tags={"base": 4.6})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 光輪頭巾：銀白の同期の布の頭巾・額を渡る蒼い糸の帯・頭の上に浮かぶ蒼い輪（同期体と同じ）
    hood(g, "hl_sync", tags={"base": 4.5})
    g.cube(H, "band", (-4.5, 29.4, -5.3), (9, 1, 1), "hl_thread", tags={"base": 4.2})
    pair(g, H, H, "band_side", (-5.4, 29.4, -4.6), (1, 1, 9), "hl_thread", tags={"base": 4.0})
    g.cube(H, "node", (-0.5, 29.2, -5.6), (1, 1, 1), "hl_glass", tags={"base": 4.2})
    halo_ring(g, H, "halo", (0.0, 35.2, 0.0), 4.2, 16, tags={"base": 4.8})
    # 同期服：銀白の布に、体をめぐる蒼い糸の線・高い襟・胸の番号の札・青緑の帯と袋・背の糸の節（背骨にそって）
    g.cube(B, "suit", (-4, 12, -2), (8, 12, 4), "hl_sync", inflate=0.75, tags={"base": 4.4, "threads": "front", "spine": True})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "hl_sync", inflate=0.3, tags={"base": 4.2, "trim_top": "hl_thread"})
    g.cube(B, "number", (-3.0, 18.6, -3.3), (2, 2, 1), "hl_tag", inflate=-0.1)
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "hl_teal", inflate=0.12, tags={"base": 3.0})
    g.cube(B, "pouch", (1.2, 8.4, -3.7), (3, 3, 1), "hl_teal", tags={"base": 3.4})
    for k in range(3):
        g.cube(B, f"spine_node_{k}", (-0.5, 13.5 + 3.2 * k, 2.95), (1, 1, 1), "hl_thread", inflate=0.05, tags={"base": 5.0})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "hl_sync", tags={"base": 4.2, "trim": "hl_thread"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "hl_sync", inflate=0.5, tags={"base": 4.4, "threads": "side"})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "hl_sync", inflate=-0.4, tags={"base": 4.2, "trim": "hl_thread"})
    # 同期裾：銀白と、蒼い糸の線
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "hl_sync", inflate=0.75, tags={"base": 4.3, "threads": "side"})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "hl_thread", inflate=0.5, tags={"base": 4.0})
    # 同期靴：銀白と、灰色のやわらかい底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "hl_sync", inflate=0.6, tags={"base": 4.2})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "hl_gray", inflate=0.05, tags={"base": 3.4})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 監視帽：灰色の布の帽子・鋼のひさし（下のふちが黒）・目の前に下ろした二つの赤い警報のレンズ（鋼の枠）
    g.cube(H, "cap", (-4, 29, -4), (8, 4, 8), "hl_gray", inflate=0.75, tags={"base": 4.4})
    g.cube(H, "visor", (-4, 28.6, -7.2), (8, 1, 3), "hl_steel", tags={"base": 3.8, "trim_hazard": True})
    g.cube(H, "goggle_band", (-4.5, 26.6, -5.25), (9, 1, 1), "hl_ink", tags={"base": 2.8})
    pair(g, H, H, "goggle_side", (-5.25, 26.6, -4.6), (1, 1, 9), "hl_ink", tags={"base": 2.6})
    pair(g, H, H, "goggle_rim", (-3.6, 26.0, -5.6), (3, 3, 1), "hl_steel", inflate=-0.05, tags={"base": 4.0})
    pair(g, H, H, "goggle", (-3.1, 26.5, -5.85), (2, 2, 1), "hl_alarm", inflate=-0.08, tags={"base": 3.4})
    # 監視胴着：灰色の布の胴着・胸を斜めに渡る黒い帯・黒い鋼の帯と腰の機械・左の腕の縞の腕章・右の肩の赤い警報灯・背の矢筒
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "hl_gray", inflate=0.6, tags={"base": 4.6})
    g.cube(B, "strap", (-6, 17.5, -3.2), (12, 1, 1), "hl_ink", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.0})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "hl_ink", tags={"base": 2.8})
    g.cube(B, "device", (2.2, 7.6, -3.4), (2, 3, 1), "hl_steel", tags={"base": 3.8})
    g.cube(B, "device_eye", (2.7, 8.6, -3.65), (1, 1, 1), "hl_alarm", inflate=-0.05, tags={"base": 3.8})
    g.cube(B, "quiver", (1, 13, 2.6), (3, 9, 2), "hl_steel", rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6), tags={"base": 3.2})
    g.cube(B, "quiver_band", (1, 19, 2.6), (3, 1, 2), "hl_hazard", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6))
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "hl_thread", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.8})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "hl_gray", inflate=0.45, tags={"base": 4.4})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "hl_steel", inflate=-0.35, tags={"base": 3.6})
    g.cube(LA, "armband", (4.0, 17.0, -2.0), (4, 2, 4), "hl_hazard", inflate=0.55)
    g.cube(RA, "lamp_base", (-8.4, 23.6, -1.5), (3, 1, 3), "hl_steel", tags={"base": 3.8})
    g.cube(RA, "lamp", (-7.9, 24.4, -1.0), (2, 2, 2), "hl_alarm", inflate=-0.05, tags={"base": 3.6})
    # 監視脚絆：灰色と、膝の鋼の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "hl_gray", inflate=0.45, tags={"base": 4.2})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "hl_steel", tags={"base": 3.8, "trim_hazard": True})
    # 長靴：灰色の長靴・鋼のつま先・黒い鋼の底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "hl_gray", inflate=0.7, tags={"base": 3.6})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.6), (3, 2, 1), "hl_steel", inflate=0.05, tags={"base": 4.2})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "hl_ink", inflate=-0.1)
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 防護面：黒灰の頭巾・口もとをおおう鋼の面と二つの丸いろ過の筒（縞の輪）・蒼いガラスの目
    hood(g, "hl_gray", tags={"base": 2.2})
    g.cube(H, "face", (-4, 23.2, -5.15), (8, 8, 1), "hl_gray", tags={"base": 1.8})
    g.cube(H, "eyes_frame", (-3.6, 26.4, -5.3), (7, 2, 1), "hl_ink", tags={"base": 2.6})
    pair(g, H, H, "eye", (-3.1, 26.7, -5.55), (2, 1, 1), "hl_glass", inflate=0.05, tags={"base": 3.6})
    g.cube(H, "muzzle", (-2.5, 24.0, -6.0), (5, 3, 2), "hl_steel", inflate=-0.2, tags={"base": 3.6})
    g.cube(H, "grille", (-1.5, 24.5, -6.35), (3, 2, 1), "hl_ink", inflate=-0.25, tags={"base": 2.4, "lines": True})
    pair(g, H, H, "filter", (-4.6, 23.6, -6.4), (2, 2, 2), "hl_steel", rot=(0, 25, 0), pivot=(-3.6, 24.6, -5.4), tags={"base": 3.8})
    pair(g, H, H, "filter_ring", (-4.75, 24.2, -6.55), (2, 1, 2), "hl_hazard", inflate=0.1, rot=(0, 25, 0),
         pivot=(-3.6, 24.6, -5.4))
    # 潜入装束：黒灰の装束・胸を交差する黒い帯と、まん中の糸巻き（蒼い糸）・青緑の帯と袋
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "hl_gray", inflate=0.6, tags={"base": 2.9})
    g.cube(B, "mantle", (-5, 21, -3), (10, 3, 6), "hl_gray", inflate=0.35, tags={"base": 2.2, "trim": "hl_teal"})
    g.cube(B, "strap_a", (-6, 17.5, -3.2), (12, 1, 1), "hl_ink", rot=(0, 0, 40), pivot=(0, 18, -2.7), tags={"base": 3.0})
    g.cube(B, "strap_b", (-6, 17.5, -3.2), (12, 1, 1), "hl_ink", rot=(0, 0, -40), pivot=(0, 18, -2.7), tags={"base": 3.0})
    g.cube(B, "spool", (-1.5, 16.8, -3.9), (3, 2, 1), "hl_steel", tags={"base": 4.0})
    g.cube(B, "spool_thread", (-1, 17.3, -4.15), (2, 1, 1), "hl_thread", inflate=0.05, tags={"base": 4.6})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "hl_teal", inflate=0.05, tags={"base": 3.0})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "hl_ink", tags={"base": 3.2})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "hl_gray", inflate=0.45, tags={"base": 2.8})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "hl_ink", inflate=-0.35, tags={"base": 3.0})
    # 脚絆：黒灰と、すねの鋼の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "hl_gray", inflate=0.45, tags={"base": 2.4})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "hl_steel", tags={"base": 3.6})
    # 足袋：黒灰と、鋼の底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "hl_gray", inflate=0.6, tags={"toe_split": True, "base": 2.3})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "hl_steel", inflate=-0.2, tags={"base": 3.8})
    return g


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 鉢巻：銀白の鉢巻・額の小さな蒼い輪（まん中があいている）・うしろに垂れる二本の端（すそに蒼い線）
    g.cube(H, "band", (-4, 29.05, -4), (8, 1, 8), "hl_sync", inflate=1.05, tags={"base": 4.6})
    for k, (x, y) in enumerate(((-0.5, 30.4), (0.5, 29.4), (-0.5, 28.4), (-1.5, 29.4))):
        g.cube(H, f"ring_{k}", (x, y, -5.55), (1, 1, 1), "hl_thread", inflate=-0.1, tags={"base": 4.8})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "hl_sync", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 4.4, "trim": "hl_thread"})
    # 訓練着：銀白の道着（青緑の打ち合わせ）・青緑の帯と結び目・胸の番号の札・袖口の蒼い線・前腕の青緑の巻き布
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "hl_sync", inflate=0.6, tags={"lapel": "hl_teal", "lapel_tone": 3.4, "base": 4.5})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "hl_teal", inflate=-0.2, tags={"base": 3.0})
    g.cube(B, "knot", (-1.5, 10.6, -4.2), (3, 2, 1), "hl_teal", inflate=0.05, tags={"base": 3.4})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, -4.1), (1, 4, 1), "hl_teal", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, -3.6),
               tags={"base": 3.2})
    g.cube(B, "number", (1.0, 18.0, -2.95), (2, 2, 1), "hl_tag", inflate=-0.1)
    g.cube(B, "bib", (-2.5, 15.5, 2.15), (5, 4, 1), "hl_tag", tags={"base": 4.6})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "hl_sync", inflate=0.45, tags={"base": 4.4, "trim": "hl_thread"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "hl_teal", inflate=0.4, tags={"wrap": True, "base": 3.2})
    pair(g, RA, LA, "sensor", (-9, 14.0, -3), (6, 1, 6), "hl_steel", inflate=-0.45, tags={"base": 3.8})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "hl_steel", inflate=-0.05, tags={"base": 3.8})
    pair(g, RA, LA, "shoulder_node", (-7.0, 24.3, -0.5), (1, 1, 1), "hl_thread", inflate=-0.1, tags={"base": 5.0})
    pair(g, RA, LA, "sensor_node", (-8.9, 14.0, -0.5), (1, 1, 1), "hl_thread", inflate=-0.05, tags={"base": 5.0})
    # 袴：深い青緑の袴（ひだ）と、すその蒼い線
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "hl_teal", inflate=0.8, tags={"pleats": True, "base": 3.0})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "hl_thread", inflate=-0.05, tags={"base": 4.2})
    # 草鞋：鋼の底・青緑の鼻緒・足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "hl_steel", inflate=-0.2, tags={"base": 3.8})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "hl_teal", tags={"base": 3.4})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "hl_teal", inflate=-0.05, tags={"base": 3.0})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "蒼環の重鎧（ナイト）",
               "pieces": (("兜", "head", PREFIX + "_knight_helm"), ("胴鎧", "chest", PREFIX + "_knight_cuirass"),
                          ("脚甲", "legs", PREFIX + "_knight_greaves"), ("鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "隔壁の鋼の兜と、赤い警報のガラスの\n目の筋・頭の上の黄と黒の縞の板。\n胸の丸い封印盤（四つの印）と、\n縞の肩当て・草摺のふち。"},
    "wizard": {"build": build_wizard, "title": "蒼環の研究衣（ウィザード）",
               "pieces": (("同期冠", "head", PREFIX + "_wizard_hat"), ("研究衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("短靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "頭をめぐる細い輪と、こめかみの\n二つの受信器・目の前の蒼いガラス。\n深い青緑の襟の高い研究衣と、\n胸の当番の札・背の蒼環の紋。"},
    "healer": {"build": build_healer, "title": "蒼環の同期服（ヒーラー）",
               "pieces": (("光輪頭巾", "head", PREFIX + "_healer_hood"), ("同期服", "chest", PREFIX + "_healer_robe"),
                          ("同期裾", "legs", PREFIX + "_healer_legwear"), ("同期靴", "feet", PREFIX + "_healer_shoes")),
               "note": "銀白の頭巾と、頭の上に浮かぶ\n同期体と同じ蒼い輪。\n体をめぐる蒼い糸の線の同期服と、\n胸の番号の札・背の糸の節。"},
    "archer": {"build": build_archer, "title": "蒼環の監視胴着（アーチャー）",
               "pieces": (("監視帽", "head", PREFIX + "_archer_cap"), ("監視胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("監視脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "鋼のひさしの帽子と、目の前に\n下ろした二つの赤い警報のレンズ。\n左の腕の黄と黒の縞の腕章と、\n右の肩の赤い警報灯・背の矢筒。"},
    "rogue": {"build": build_rogue, "title": "蒼環の潜入装束（ローグ）",
              "pieces": (("防護面", "head", PREFIX + "_rogue_mask"), ("潜入装束", "chest", PREFIX + "_rogue_garb"),
                         ("脚絆", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "口もとの鋼の面と、二つの丸い\nろ過の筒・蒼いガラスの目。\n肩をおおう短い覆いと、胸を交差する\n黒い帯・まん中の同期の糸の糸巻き。"},
    "monk": {"build": build_monk, "title": "蒼環の訓練着（モンク）",
             "pieces": (("鉢巻", "head", PREFIX + "_monk_headband"), ("訓練着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額に小さな蒼い輪の銀白の鉢巻と、\nうしろに垂れる二本の端。\n青緑の打ち合わせの銀白の訓練着と、\n胸と背の番号の札・肩と前腕の計測器。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

def build_shield():
    """蒼環の盾：非常隔壁の扉を切り出した四角い鋼の盾（四すみを落とす）。黒い鋼のふちと横の継ぎ目・下のふちの黄と黒の縞・
    上の赤い警報灯（鋼の台）・まん中の丸い封印盤（四つの蒼い印と、まん中の蒼いガラス）。裏は鋼のまま。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((7.0, 8.0, 4.8), (-7.0, 7.0, 5.6), (-8.0, -7.0, 4.8))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "hl_steel", tags={"base": 3.5, "panel": k == 1})
        m.box(f"rim_l_{k}", (-half - 0.45, y0, 0.9), (-half, y1, 2.9), "hl_ink")
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.45, y1, 2.9), "hl_ink")
    m.box("rim_top", (-5.25, 8.0, 0.9), (5.25, 8.45, 2.9), "hl_ink")
    m.box("rim_bottom", (-5.25, -8.45, 0.9), (5.25, -8.0, 2.9), "hl_ink")
    # 下のふちの黄と黒の縞
    m.box("stripes", (-5.6, -7.6, 2.75), (5.6, -5.2, 3.0), "hl_hazard")
    # 横の継ぎ目と鋲
    m.box("seam", (-5.6, 1.6, 2.75), (5.6, 2.0, 2.95), "hl_ink")
    for k, x in enumerate((-4.6, 4.6)):
        for j, y in enumerate((6.4, -4.4)):
            m.box(f"rivet_{k}_{j}", (x - 0.4, y - 0.4, 2.75), (x + 0.4, y + 0.4, 3.05), "hl_steel", tags={"base": 5.4})
    # 上の赤い警報灯（鋼の台）
    m.box("lamp_base", (-1.3, 5.6, 2.75), (1.3, 6.4, 3.25), "hl_steel", tags={"base": 4.2})
    m.box("lamp", (-0.9, 6.4, 2.85), (0.9, 7.6, 3.55), "hl_alarm", tags={"base": 3.6})
    # まん中の丸い封印盤（黒い鋼の盤・四つの蒼い印・まん中の蒼いガラス）
    m.box("dial_v", (-1.6, -3.2, 2.75), (1.6, 3.2, 3.2), "hl_ink", tags={"base": 3.0})
    m.box("dial_h", (-3.2, -1.6, 2.75), (3.2, 1.6, 3.2), "hl_ink", tags={"base": 3.0})
    m.box("dial_d", (-2.6, -2.6, 2.75), (2.6, 2.6, 3.15), "hl_ink", tags={"base": 3.2})
    for k, (x, y) in enumerate(((0.0, 2.4), (2.4, 0.0), (0.0, -2.4), (-2.4, 0.0))):
        m.box(f"mark_{k}", (x - 0.45, y - 0.45, 3.1), (x + 0.45, y + 0.45, 3.4), "hl_thread", tags={"base": 5.0})
    m.box("core", (-0.8, -0.8, 3.1), (0.8, 0.8, 3.5), "hl_glass", tags={"base": 3.6})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "hl_ink")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "hl_ink")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "hl_teal", tags={"wrap": True})
    return m


def export_shield(repo, painter_cls):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(painter_cls(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "蒼環の盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "非常隔壁の扉を切り出した四角い鋼の盾\n下のふちの縞・上の赤い警報灯・まん中の封印盤",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("隔壁の鋼・黄と黒の縞・赤い警報", [RAMPS["hl_steel"][i] for i in (2, 4, 6)] + [RAMPS["hl_hazard"][4], RAMPS["hl_ink"][2],
                                                                        RAMPS["hl_alarm"][4]]),
        ("光る同期の蒼・警報の赤・欠落の白", [SYNC_GLOW[2], SYNC_GLOW[4], ALARM_GLOW[2], ALARM_GLOW[4], BLANK_GLOW[2],
                                     BLANK_GLOW[4]]),
        ("同期服の銀白・研究員の青緑・糸・灰・名札・ガラス", [RAMPS["hl_sync"][4], RAMPS["hl_teal"][4], RAMPS["hl_thread"][4],
                                              RAMPS["hl_gray"][4], RAMPS["hl_tag"][4], RAMPS["hl_glass"][4]]),
    ]


def main():
    import halo_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_halo"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "蒼環シリーズ（14階の工房の装備）／ 12月1日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, HaloArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS) + [RARE],
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    rare = [rows.pop()]
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo, HaloWeaponPainter))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "蒼環シリーズの武器と盾（14階）",
                   "コモン（工房で作る）・Lv%d｜12月1日【補完】：11階からの武器は職業ごとに一段豪華な形（回る・浮かぶ部品と光る筋）" % LEVEL,
                   rows, palette=palette())
    rare[0]["rarity"] = "エピック（14階のボスのレア・3%）・Lv60"
    make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f14_sheet.png"), "14階のボスのレア（同期の弓）",
                   "エピック・Lv60・アーチャー｜12月1日【補完】：二つの白い輪から三本ずつの同期の糸・めぐる六つの白い光・"
                   "同じ敵を狙う味方1人ごとに攻撃 +8%（3人まで）",
                   rare, palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", "rare_f14_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
