"""光脈シリーズ（19階「リンク・コアの守護領域」の職業ごとの装備。コモン）の見た目（12月7日【補完】）。

  python3 tools/artgen/make_lightvein_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（19階のリンク・コアの外殻から）：外殻の**暗い金属**（青みの黒。重ねた板と継ぎ目）・**くもった結晶**・環の守り手の
**環の金**・白の軍勢の**白の多面体**・深い**青緑**の布・四門の**四色**（断絶の赤・忘却の白・静寂の青・零化の灰）。18階の誓金シリーズ
（白い大理石と金・紺）・14階の蒼環シリーズ（隔壁の鋼と黄と黒の縞）と見分けがつくよう、地の色を暗い外殻の金属と青緑にし、光る色を
循環路の光の糸の**水色**と、脈打つ結晶の**青**にした。防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。揺れる・めぐる・灯る部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝導管剣：外殻の黒い刃のまん中に、くもった結晶の導管。導管の中を、光の脈（六つの光）が鍔から切っ先へ順に走る。鍔は
              結節の端子（黒い台と左右の短い腕）で、まん中に脈打つ結晶の心臓（二度ずつ脈を打つ）。柄頭に環の金の弧
              四門大剣：外殻の重い板を重ねた幅の広い刃（両の縁は環の金）。刃のまん中に、四色の小さな門（赤・白・青・灰）がならび、
              門の二枚の戸が、下から順に左右へ開いて、奥の色の光をのぞかせる。切っ先の上に、白の多面体が浮かんでめぐる
  ウィザード＝循環書（魔導書）：外殻の板金の表紙（環の金の角）と、頁を走る水色の循環路の線。本の上に、脈打つ結晶の心臓が浮かび、
              頁の四隅から心臓へ、四本の光の脈がのびて、光が順に心臓へのぼる。心臓のまわりに、白の多面片が四つ
  ヒーラー  ＝結節杖：外殻の金属の柄に、光の糸がらせんに巻き、光が下から上へのぼる。柄の先の結節の枠（四本の柱と上下のふち）の
              四隅の上に、四色の端子。枠の中で脈打つ結晶と、その下で揺れる小さな金の鈴。枠はゆっくり回る
  アーチャー＝外殻弓：外殻の板を三枚ずつ重ねた腕。腕のふちの導管を、光が握りから先へ走り、腕の先の結節の結晶が灯る。弦は循環路から
              ほどいた光の糸（ほかの弓と同じ所）
  ローグ    ＝断ち刃：白の多面片を三つ、光の糸で一本の刃に止めた短剣。片はふだん少し浮いて離れ、振るうと、ひとつの刃に合わさる。
              鍔は交わる二枚の断ちの刃片と、小さな脈打つ結晶
  モンク    ＝脈拳：外殻の板金の籠手。手の甲の結節の台で結晶が脈を打ち、四本の導管を通って、光が拳の四つの節へ走る。拳は環の金の弧
光脈の門盾（コモン・盾）は、外殻の板金を黒い十字で四つに分け、断絶の赤・忘却の白・静寂の青・零化の灰をならべた盾（ふちは環の金、
まん中にくもった結晶）。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。左右に動く部品は、Java 版と GeckoLib で x の向きが逆になるので、
位置ではなく大きさ（戸を外がわのちょうつがいへ縮める）と回転で動かす。仕様書：docs/gear/lightvein.md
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
from make_forged_iron_gear import glow_pick, plane_uv  # noqa: E402
from make_dewbloom_gear import sway  # noqa: E402

CREDIT = "AMEMARU: 光脈シリーズ（12月7日。tools/artgen/make_lightvein_gear.py で生成）"
PREFIX = "lightvein"
LEVEL = 76


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 外殻の暗い金属（青みの黒）
    "lv_shell": ramp("#0E121C", "#161C2A", "#202838", "#2C364A", "#3A465E", "#4C5A76", "#62729A"),
    # くもった結晶（光らない。淡い青紫）
    "lv_crystal": ramp("#56607A", "#6E7A96", "#8894B2", "#A4B0CC", "#BEC8E0", "#D6DEEE", "#ECF0FA"),
    # 環の守り手の環の金（光らない）
    "lv_gold": ramp("#584416", "#745C1E", "#93762A", "#B29236", "#CCAC50", "#E2C678", "#F2DEA8"),
    # 白の軍勢の白の多面体（つめたい白）
    "lv_white": ramp("#9A9EA8", "#B2B6C0", "#C8CCD4", "#DADEE5", "#E8EBF0", "#F3F5F8", "#FDFEFF"),
    # 深い青緑の布
    "lv_teal": ramp("#0A1E24", "#102A32", "#183842", "#204854", "#2A5A68", "#386E7E", "#4A8496"),
    # 四門の色（光らない板）：断絶の赤・静寂の青・零化の灰（忘却の白は lv_white）
    "lv_red": ramp("#46100E", "#661A16", "#862620", "#A6382E", "#C25244", "#D87464", "#EA9A8C"),
    "lv_blue": ramp("#141E46", "#1C2A5E", "#263878", "#324890", "#445EA8", "#5A78C0", "#7894D6"),
    "lv_gray": ramp("#26262C", "#36363E", "#484852", "#5C5C66", "#72727C", "#8A8A94", "#A4A4AE"),
    # 継ぎ目・目のすき間
    "lv_ink": ramp("#05070B", "#0A0D14", "#10141E", "#171C28", "#1F2533", "#283040", "#323B4E"),
})
# 光る所の色（光の絵にそのまま写す）
THREAD_GLOW = ramp("#36A4C6", "#56BEDA", "#7AD2EA", "#A0E2F4", "#C8F2FA", "#ECFCFF")
PULSE_GLOW = ramp("#3E7EDC", "#5A98EC", "#7CB4F4", "#A2CEFA", "#C8E4FE", "#EEF8FF")
GATE_GLOW = {
    "red": ramp("#C2362C", "#DA5042", "#EC7462", "#F69C8E", "#FCC6BE", "#FFEDEA"),
    "white": ramp("#A8AEBC", "#C0C6D2", "#D6DBE4", "#E6EAF0", "#F2F4F8", "#FFFFFF"),
    "blue": ramp("#3654C6", "#4E6EDA", "#6E8CEA", "#94AEF4", "#BED0FA", "#E8F0FF"),
    "gray": ramp("#7A7690", "#8E8AA4", "#A4A0B8", "#BCB8CC", "#D4D2E0", "#F0EEF6"),
}
GATES = (("red", "lv_red"), ("white", "lv_white"), ("blue", "lv_blue"), ("gray", "lv_gray"))


class LightveinPaint:
    """光脈シリーズの塗り方（防具と武器で共通）。"""

    def paint_lv_shell(self, c):
        """外殻の暗い金属：面取りの明るさ・つやの斜めの筋。bands で横の継ぎ目（重ねた板）、circuit で前の面に細い導管の溝
        （青緑の細い線と、ところどころの結節の点）、trim／trim_top／rim で環の金のふち、edge でその向きのふち（刃）を明るく。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 3.4) + self.bevel(c, up=1.2, down=1.0) + (self.tex(c, 2101) - 0.5) * 0.2 \
            + (self.blob(c, 2.4, 2102) - 0.5) * 0.2
        if side and c.W >= 3 and c.H >= 3 and (c.i + c.j) % max(4, (c.W + c.H) // 2) == 1:
            tone += 0.4
        if tags.get("edge") and side and d[tags["edge"]] == 0:
            tone += 1.4
        if tags.get("bands") and side and c.H >= 4 and c.j % tags["bands"] == 0 and c.j > 0:
            tone -= 1.3
        col = pick(RAMPS["lv_shell"], tone)
        if tags.get("circuit") and side and c.W >= 4 and c.H >= 4 and min(d.values()) > 0:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            if ui % 4 == 1 and c.j % 6 != 0:
                col = pick(RAMPS["lv_teal"], 4.6)
            if c.j % 6 == 3 and ui % 4 in (1, 2):
                col = pick(RAMPS["lv_teal"], 5.2)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.6)
        if tags.get("rim") and side and min(d.values()) == 0 and c.W >= 3 and c.H >= 3:
            col = pick(RAMPS[tags["rim"]], 4.4 + (self.tex(c, 2103) - 0.5) * 0.3)
        return col

    def paint_lv_crystal(self, c):
        """くもった結晶（光らない）：ふちが明るく、中に雲のようなくもり。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d.values())
        tone = tags.get("base", 4.2) + self.bevel(c, up=0.9, down=0.9) + (self.blob(c, 1.8, 2111) - 0.5) * 0.9 \
            + (self.tex(c, 2112) - 0.5) * 0.2
        if edge == 0 and c.W > 1 and c.H > 1:
            tone += 0.6
        return pick(RAMPS["lv_crystal"], tone)

    def paint_lv_gold(self, c):
        """環の金（光らない）：面取りの明るさが強い。notch で、等しい間の刻み（環の欠片の目盛り）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.2) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 2121) - 0.5) * 0.3
        if tags.get("notch") and c.face.d not in ("up", "down") and c.W >= 3:
            u, _ = plane_uv(c)
            if int(math.floor(u)) % 3 == 0:
                tone -= 1.4
        return pick(RAMPS["lv_gold"], tone)

    def paint_lv_white(self, c):
        """白の多面体：面を対角で二つに分け、片方を明るく（多面体の面）。plate で、ふつうの白い板（ローグの装束・盾の面）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.6) + self.bevel(c, up=1.0, down=1.0) + (self.tex(c, 2131) - 0.5) * 0.18
        if not tags.get("plate") and c.W >= 2 and c.H >= 2:
            if (c.i / max(1, c.W - 1)) + (c.j / max(1, c.H - 1)) > 1.0:
                tone += 0.7
            else:
                tone -= 0.4
        return pick(RAMPS["lv_white"], tone)

    def gate_plate(self, c, ramp_name):
        tags = c.el.tags
        tone = tags.get("base", 4.0) + self.bevel(c, up=1.1, down=1.0) + (self.tex(c, 2141) - 0.5) * 0.22
        return pick(RAMPS[ramp_name], tone)

    def paint_lv_red(self, c):
        return self.gate_plate(c, "lv_red")

    def paint_lv_blue(self, c):
        return self.gate_plate(c, "lv_blue")

    def paint_lv_gray(self, c):
        return self.gate_plate(c, "lv_gray")

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・trim_side・lapel・pleats・toe_split・wrap（誓金シリーズと同じ印）と、circuit（淡い青灰の糸の
        循環路の縫い取り：細い縦の線と横の線、交わる所に明るい結節の点）。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 2151) - 0.5) * 0.16 + (self.blob(c, 2.0, 2152) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("circuit") and side and c.W >= 3 and c.H >= 4 and min(d.values()) > 0:
            u, _ = plane_uv(c)
            ui = int(math.floor(u))
            line = tags.get("circuit_color", "lv_crystal")
            if ui % 4 == 2 and c.j % 5 != 0:
                col = pick(RAMPS[line], 2.6)
            elif c.j % 5 == 0 and ui % 4 in (1, 2, 3):
                col = pick(RAMPS[line], 2.4)
            if c.j % 5 == 0 and ui % 4 == 2:
                col = pick(RAMPS["lv_crystal"], 5.0)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4 + (self.tex(c, 2153) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4 + (self.tex(c, 2154) - 0.5) * 0.3)
        if tags.get("trim_side") and side and (d["left"] == 0 or d["right"] == 0) and c.W >= 3:
            col = pick(RAMPS[tags["trim_side"]], 4.4)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 4.0))
        return col

    def paint_lv_teal(self, c):
        return self.cloth(c, "lv_teal", c.el.tags.get("base", 3.4))

    def paint_lv_cloth_white(self, c):
        return self.cloth(c, "lv_white", c.el.tags.get("base", 4.6))

    def paint_lv_cloth_gray(self, c):
        return self.cloth(c, "lv_gray", c.el.tags.get("base", 3.6))

    def paint_lv_ink(self, c):
        tone = c.el.tags.get("base", 2.0) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 2161) - 0.5) * 0.3
        return pick(RAMPS["lv_ink"], tone)

    # ---------------------------------------------------------------- 光る所（武器）

    def glow_tone(self, c, base, salt):
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        return c.el.tags.get("base", base) + inner * 0.9 + (self.tex(c, salt) - 0.5) * 0.4

    def paint_lv_thread(self, c):
        """循環路の光の糸（水色）。"""
        return glow_pick(THREAD_GLOW, self.glow_tone(c, 3.0, 2171))

    def paint_lv_pulse(self, c):
        """脈打つ結晶の光（青）。"""
        return glow_pick(PULSE_GLOW, self.glow_tone(c, 3.0, 2172))

    def paint_lv_gred(self, c):
        return glow_pick(GATE_GLOW["red"], self.glow_tone(c, 3.0, 2173))

    def paint_lv_gwhite(self, c):
        return glow_pick(GATE_GLOW["white"], self.glow_tone(c, 3.0, 2174))

    def paint_lv_gblue(self, c):
        return glow_pick(GATE_GLOW["blue"], self.glow_tone(c, 3.0, 2175))

    def paint_lv_ggray(self, c):
        return glow_pick(GATE_GLOW["gray"], self.glow_tone(c, 3.0, 2176))

    def paint_lv_page(self, c):
        """書の頁（くもった白）：stack で横の面に紙の重なりの線。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 5.0) + (self.tex(c, 2181) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 3.8 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["lv_white"], tone)

    def paint_lv_lines(self, c):
        """頁の上の、灯る水色の循環路の線（線のない所は透明）：二本の縦の線と、二本の横の線、交わる所に結節の点。"""
        if c.face.d not in ("front", "back"):
            return None
        if c.i == 0 or c.i == c.W - 1 or c.j == 0 or c.j == c.H - 1:
            return None
        e = self.eid(c)
        vert = c.i in (1 + e % 2, c.W - 2)
        horiz = c.j in (2, c.H - 3)
        if not (vert or horiz):
            return None
        if vert and horiz:
            return PULSE_GLOW[4]
        return THREAD_GLOW[2 + (c.i + c.j + e) % 3]


class LightveinArmorPainter(LightveinPaint, RyumonPaint, ArmorPainter):
    pass


class LightveinWeaponPainter(LightveinPaint, RyumonPaint, Painter):
    pass


# ================================================================ 動き

def _key(t):
    """キーフレームの時刻の書き方を一つにそろえる（0秒は「0.0」）。12月8日：「0.0」と「0.00」の二つの0秒ができると、GeckoLib が
    「multiple starting keyframes」で読めず、起動時に落ちていた。"""
    return "0.0" if abs(t) < 1e-9 else "%.2f" % t


def flashes(times, length, big=1.8, small=1.0, width=0.22):
    """times の秒ごとに、ひととき大きく灯る（光の脈が通る）。"""
    frames = {_key(0.0): [small] * 3}
    for t in sorted(times):
        a, b = max(0.0, t - width), min(length, t + width)
        if a > 0.0:
            frames[_key(a)] = [small] * 3
        frames[_key(t)] = [big] * 3
        if b < length:
            frames[_key(b)] = [small] * 3
    frames[_key(length)] = [small] * 3
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


def heartbeat(length, beats=(0.0,), big=1.3, small=1.0):
    """脈を打つ（beats の秒ごとに、二度ずつふくらむ。トクン、トクン）。"""
    frames = {_key(0.0): [small] * 3}
    for t in beats:
        for dt, s in ((0.0, small), (0.1, big), (0.2, small), (0.3, small + (big - small) * 0.6), (0.45, small)):
            if t + dt <= length:
                frames[_key(t + dt)] = [round(s, 3)] * 3
    frames[_key(length)] = [small] * 3
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


def run_up(count, start, step, length, big=1.9, waves=(0.0,)):
    """count 個の光が、start 秒から step 秒おきに順に灯る（下から上へ走る光の脈）。waves：波を何度出すか（ずらす秒）。"""
    return [flashes([start + w + step * k for w in waves if start + w + step * k < length], length, big=big) for k in range(count)]


def snap_open(t_open, t_close, length, small=1.0, shut=0.12):
    """戸を外がわのちょうつがいへ縮めて開ける（x の大きさ）。"""
    frames = {_key(0.0): [small, 1, 1], _key(t_open): [small, 1, 1], _key(t_open + 0.25): [shut, 1, 1],
              _key(t_close): [shut, 1, 1], _key(min(length, t_close + 0.25)): [small, 1, 1], _key(length): [small, 1, 1]}
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

SWORD_PULSES = (8.0, 10.4, 12.8, 15.2, 17.6, 20.0)


def build_sword():
    """導管剣：外殻の黒い刃（両の縁が明るい）と、まん中のくもった結晶の導管。導管の中の六つの光の脈が、鍔から切っ先へ順に灯る
    （二度ずつ）。鍔は結節の端子（黒い台と、左右の短い腕の先の環の金）で、まん中に脈打つ結晶の心臓（前と裏）。柄頭に環の金の弧と
    小さな結晶。振るうと、心臓が大きく脈打ち、脈が一気に切っ先へ走る。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("heart", (8, 5.0, 8), parent="root")
    for k, y in enumerate(SWORD_PULSES):
        w.bone(f"pulse_{k}", (8, y + 0.5, 8), parent="root")
    # 柄頭（環の金の弧）と握り
    w.box("root", "pommel", (7, -3, 7), (2, 1, 2), "lv_shell", inflate=-0.05, tags={"base": 3.6})
    for side in (-1, 1):
        w.centered("root", f"pommel_arc_{side}", (8 + side * 0.9, -3.0, 8), (1, 2, 1), "lv_gold", inflate=-0.2, rot_deg=side * 28,
                   axis="z", tags={"base": 4.6})
    w.centered("root", "pommel_gem", (8, -3.8, 8), (1, 1, 1), "lv_pulse", inflate=-0.15, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -2, 7.5), (1, 6, 1), "lv_teal", inflate=0.12, tags={"wrap": True, "base": 3.2})
    # 鍔：結節の端子（黒い台・左右の腕・腕の先の環の金）と、まん中の脈打つ心臓
    w.box("root", "guard", (6, 4, 7), (4, 2, 2), "lv_shell", inflate=-0.02, tags={"base": 3.4, "rim": "lv_gold"})
    for side, x in (("l", 4.4), ("r", 11.6)):
        w.centered("root", f"arm_{side}", (x, 5.0, 8), (3, 1, 1), "lv_shell", inflate=-0.15, tags={"base": 3.8})
        w.centered("root", f"arm_tip_{side}", (x + (-1.6 if side == "l" else 1.6), 5.0, 8), (1, 2, 1), "lv_gold", inflate=-0.1,
                   tags={"base": 4.8})
    for face, z in (("f", 6.85), ("b", 9.15)):
        w.centered("heart", f"heart_{face}", (8, 5.0, z), (2, 2, 1), "lv_pulse", inflate=-0.3, rot_deg=45, axis="z", glow=True,
                   tags={"base": 3.2})
    # 刃：外殻の黒い板・明るい縁・導管（くもった結晶）・切っ先
    w.box("root", "blade", (6.5, 6, 7.5), (3, 15, 1), "lv_shell", tags={"base": 3.6, "edge": "left"})
    for side, x in (("l", 6.2), ("r", 9.8)):
        w.centered("root", f"edge_{side}", (x, 13.5, 8), (1, 15, 1), "lv_shell", inflate=-0.36, tags={"base": 5.6})
    w.box("root", "channel", (7.5, 6.6, 7.0), (1, 14, 2), "lv_crystal", inflate=-0.22, tags={"base": 4.0})
    w.box("root", "blade_up", (7, 21, 7.5), (2, 2, 1), "lv_shell", inflate=-0.04, tags={"base": 4.0})
    w.box("root", "tip", (7.5, 23, 7.5), (1, 2, 1), "lv_shell", inflate=-0.12, tags={"base": 5.0})
    for k, y in enumerate(SWORD_PULSES):
        w.box(f"pulse_{k}", f"pulse_{k}", (7.5, y, 6.92), (1, 1, 2), "lv_thread", inflate=-0.16, glow=True, tags={"base": 3.0})
    idle = {"heart": heartbeat(4.0, beats=(0.0, 2.0), big=1.35)}
    for k, fl in enumerate(run_up(len(SWORD_PULSES), 0.5, 0.16, 4.0, waves=(0.0, 2.0))):
        idle[f"pulse_{k}"] = fl
    use = {"heart": {"scale": {"0.0": [1, 1, 1], "0.08": [1.8, 1.8, 1.8], "0.3": [1, 1, 1], "0.6": [1, 1, 1]}}}
    for k in range(len(SWORD_PULSES)):
        t = 0.08 + 0.05 * k
        use[f"pulse_{k}"] = {"scale": {"0.0": [1, 1, 1], _key(t): [2.2, 2.2, 2.2], _key(t + 0.2): [1, 1, 1], "0.6": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.6, use)


GS_GATES = (12.0, 16.5, 21.0, 25.5)


def build_greatsword():
    """四門大剣：外殻の重い板を重ねた幅の広い刃（横の継ぎ目・両の縁は環の金・上の角を落とした切っ先）。刃のまん中に、四つの小さな門
    （黒い枠と、二枚の戸）が下から赤・白・青・灰の順にならぶ（前と裏）。戸の奥に門の色の光。門は下から順に戸が左右のちょうつがいへ
    ひらいて、奥の光をのぞかせる。鍔は外殻の台と、環の金の二つの弧。切っ先の上に、白の多面体（二つの箱を45度ずつ回して重ねた形）が
    浮かんで、ゆっくりめぐる。振るうと、四つの門がいっせいにひらき、多面体が大きくなって速くめぐる。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    w.bone("root", (8, 2, 8))
    w.bone("facet", (8, 33.4, 8), parent="root")
    for k, y in enumerate(GS_GATES):
        w.bone(f"gate_{k}", (8, y, 8), parent="root")
        w.bone(f"door_{k}_l", (6.5, y, 8), parent="root")
        w.bone(f"door_{k}_r", (9.5, y, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "lv_shell", inflate=-0.1, tags={"base": 3.6, "rim": "lv_gold"})
    w.centered("root", "pommel_gem", (8, -5.6, 8), (1, 1, 1), "lv_pulse", inflate=-0.15, glow=True, tags={"base": 2.8})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "lv_teal", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "lv_gold", inflate=-0.2, tags={"base": 4.6})
    w.box("root", "grip_ring_low", (7, -3.3, 7), (2, 1, 2), "lv_gold", inflate=-0.2, tags={"base": 4.6})
    # 鍔：外殻の台と、環の金の二つの弧
    w.box("root", "guard", (3.5, 7, 6.5), (9, 2, 3), "lv_shell", inflate=-0.05, tags={"base": 3.4, "trim_top": "lv_gold"})
    for side in (-1, 1):
        w.centered("root", f"guard_arc_{side}", (8 + side * 4.6, 9.4, 8), (1, 3, 1), "lv_gold", inflate=-0.12, rot_deg=side * 24,
                   axis="z", tags={"base": 4.8, "notch": True})
    # 刃：外殻の重ね板（横の継ぎ目）と、環の金の縁・切っ先
    w.box("root", "slab", (5, 9, 7.5), (6, 19, 1), "lv_shell", tags={"base": 3.6, "bands": 4})
    for side, x in (("l", 4), ("r", 11)):
        w.box("root", f"rail_{side}", (x, 9, 7.25), (1, 19, 1), "lv_gold", inflate=0.3, tags={"base": 4.2, "notch": True})
    for k, (x0, wd, inf) in enumerate(((5.5, 5, 0.0), (6.5, 3, -0.03))):
        w.box("root", f"point_{k}", (x0, 28 + k, 7.5), (wd, 1, 1), "lv_shell", inflate=inf, tags={"base": 4.0 + 0.3 * k})
    w.box("root", "apex", (7.5, 30, 7.5), (1, 1, 1), "lv_gold", inflate=-0.1, tags={"base": 5.2})
    # 四つの門（前と裏）：黒い枠・奥の色の光・二枚の戸（色の板）
    for k, ((glow, plate), y) in enumerate(zip(GATES, GS_GATES)):
        for face, z in (("f", 6.85), ("b", 9.15)):
            w.centered("root", f"frame_{face}_{k}", (8, y, z), (4, 4, 1), "lv_ink", inflate=-0.28, tags={"base": 2.4})
            w.centered(f"gate_{k}", f"light_{face}_{k}", (8, y, z + (0.06 if face == "f" else -0.06)), (2, 2, 1),
                       "lv_g" + glow, inflate=-0.3, glow=True, tags={"base": 3.0})
            dz = -0.16 if face == "f" else 0.16
            w.centered(f"door_{k}_l", f"door_{face}_{k}_l", (7.25, y, z + dz), (2, 3, 1), plate, inflate=-0.36,
                       tags={"base": 4.2, "plate": True})
            w.centered(f"door_{k}_r", f"door_{face}_{k}_r", (8.75, y, z + dz), (2, 3, 1), plate, inflate=-0.36,
                       tags={"base": 4.0, "plate": True})
    # 切っ先の上の白の多面体
    w.centered("facet", "facet_a", (8, 33.4, 8), (2, 2, 2), "lv_white", inflate=-0.1, rot_deg=45, axis="z", tags={"base": 4.8})
    w.centered("facet", "facet_b", (8, 33.4, 8), (2, 2, 2), "lv_white", inflate=-0.2, rot_deg=45, axis="x", tags={"base": 5.2})
    w.centered("facet", "facet_core", (8, 33.4, 8), (1, 1, 1), "lv_thread", inflate=0.3, glow=True, tags={"base": 3.4})
    idle = {"facet": {"rotation": {"0.0": [0, 0, 0], "8.0": [0, 360, 0]},
                      "position": {"0.0": [0, 0, 0], "2.0": [0, 0.7, 0], "4.0": [0, 0, 0], "6.0": [0, 0.7, 0], "8.0": [0, 0, 0]}}}
    for k in range(len(GS_GATES)):
        t_open = 0.8 + 1.7 * k
        idle[f"door_{k}_l"] = snap_open(t_open, t_open + 1.1, 8.0)
        idle[f"door_{k}_r"] = snap_open(t_open, t_open + 1.1, 8.0)
        idle[f"gate_{k}"] = flashes([t_open + 0.55], 8.0, big=1.5, width=0.5)
    use = {"facet": {"scale": {"0.0": [1, 1, 1], "0.12": [1.6, 1.6, 1.6], "0.7": [1, 1, 1]},
                     "rotation": {"0.0": [0, 0, 0], "0.7": [0, 360, 0]}}}
    for k in range(len(GS_GATES)):
        use[f"door_{k}_l"] = snap_open(0.02, 0.4, 0.7)
        use[f"door_{k}_r"] = snap_open(0.02, 0.4, 0.7)
        use[f"gate_{k}"] = {"scale": {"0.0": [1, 1, 1], "0.15": [1.6, 1.6, 1.6], "0.7": [1, 1, 1]}}
    return w, anim(w.name, 8.0, idle, 0.7, use)


VEIN_SEGS = 3


def build_grimoire():
    """循環書（杖から魔導書）：外殻の板金の表紙（環の金の角・背の刻み・裏に結節の台と光る結晶）と、くもった白い頁を走る水色の
    循環路の線（灯る）。本の上に、脈打つ結晶の心臓（青く光る二つの箱を重ねた形と、外殻の四つの弁）が浮かぶ。頁の上の四隅から心臓へ、
    四本の光の脈（三つずつの光の節）がのび、光が順に心臓へのぼる。心臓のまわりを、白の多面片が四つめぐる。めくれる頁。本のまん中と
    向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    hx, hy, hz = cx, cy + 9.2, cz - 0.6
    w.bone("float", (hx, hy, hz))
    w.bone("heart", (hx, hy, hz), parent="float")
    w.bone("orbit", (hx, hy, hz), parent="float")
    # 表紙（裏が +z）と背・環の金の角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "lv_shell", tags={"base": 3.6, "trim": "lv_gold", "circuit": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "lv_shell", inflate=-0.02, tags={"base": 3.6, "trim": "lv_gold", "circuit": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "lv_gold", inflate=0.05, tags={"base": 4.2, "notch": True})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "lv_gold", inflate=0.06, tags={"base": 4.8})
    # 裏の結節の台と、光る結晶
    w.centered("book", "node", (8, 8.5, 9.2), (3, 3, 1), "lv_shell", inflate=-0.1, tags={"base": 3.0, "rim": "lv_gold"})
    w.centered("book", "node_gem", (8, 8.5, 9.6), (1, 1, 1), "lv_pulse", inflate=0.06, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.0})
    # 頁と、灯る循環路の線
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "lv_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "lv_page", inflate=-0.02, tags={"stack": True})
    w.box("book", "lines_l", (3, 4.5, 6.85), (5, 8, 0), "lv_lines", glow=True)
    w.box("book", "lines_r", (8, 4.5, 6.85), (5, 8, 0), "lv_lines", glow=True)
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "lv_page", tags={"base": 5.2})
    w.box("page", "turning_lines", (8, 4.5, 6.88), (5, 8, 0), "lv_lines", glow=True)
    # 心臓：青く光る二つの箱（45度ずつ）と、外殻の四つの弁
    w.centered("heart", "heart_a", (hx, hy, hz), (3, 3, 3), "lv_pulse", inflate=-0.45, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.4})
    w.centered("heart", "heart_b", (hx, hy, hz), (2, 2, 2), "lv_pulse", inflate=-0.1, rot_deg=45, axis="y", glow=True,
               tags={"base": 4.0})
    for k, (dx, dy) in enumerate(((0, 1.9), (0, -1.9), (1.9, 0), (-1.9, 0))):
        w.centered("heart", f"valve_{k}", (hx + dx, hy + dy, hz), (1, 1, 1), "lv_shell", inflate=0.05,
                   tags={"base": 4.0, "rim": "lv_gold"})
    # 四本の光の脈（頁の上の四隅から心臓へ。三つずつの光の節）
    starts = ((cx - 4.2, cy + 4.6), (cx + 4.2, cy + 4.6), (cx - 2.4, cy + 5.8), (cx + 2.4, cy + 5.8))
    for v, (x0, y0) in enumerate(starts):
        for s in range(VEIN_SEGS):
            f = (s + 0.5) / (VEIN_SEGS + 0.6)
            x, y = x0 + (hx - x0) * f, y0 + (hy - 1.6 - y0) * f
            ang = math.degrees(math.atan2(hy - y0, hx - x0)) - 90.0
            w.bone(f"vein_{v}_{s}", (x, y, hz), parent="float")
            w.centered(f"vein_{v}_{s}", f"vein_{v}_{s}", (x, y, hz), (1, 2, 1), "lv_thread", inflate=-0.3, rot_deg=ang, axis="z",
                       glow=True, tags={"base": 3.0})
    # まわりをめぐる白の多面片
    for k in range(4):
        a = math.radians(90 * k + 45)
        w.centered("orbit", f"facet_{k}", (hx + math.sin(a) * 4.0, hy + 0.5 * (k % 2), hz + math.cos(a) * 4.0), (1, 1, 1),
                   "lv_white", inflate=0.08, rot_deg=45, axis="z", tags={"base": 5.0})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    idle = {"book": bob, "page": turn,
            "float": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.9, 0], "3.0": [0, 0, 0], "4.5": [0, 0.9, 0], "6.0": [0, 0, 0]}},
            "heart": heartbeat(6.0, beats=(0.0, 2.0, 4.0), big=1.3), "orbit": spin("y", 6.0, sign=-1)}
    for v in range(4):
        for s in range(VEIN_SEGS):
            idle[f"vein_{v}_{s}"] = flashes([t for t in (1.4 + 0.18 * s, 3.4 + 0.18 * s, 5.4 + 0.18 * s) if t < 6.0], 6.0, big=1.9)
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "float": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.6, 0], "0.7": [0, 0, 0]}},
        "heart": {"scale": {"0.0": [1, 1, 1], "0.25": [1.7, 1.7, 1.7], "0.45": [1, 1, 1], "0.7": [1, 1, 1]}},
        "orbit": {"rotation": {"0.0": [0, 0, 0], "0.7": [0, -720, 0]}},
    }
    for v in range(4):
        for s in range(VEIN_SEGS):
            t = 0.05 + 0.06 * s
            use[f"vein_{v}_{s}"] = {"scale": {"0.0": [1, 1, 1], _key(t): [2.2, 2.2, 2.2], _key(t + 0.2): [1, 1, 1],
                                              "0.7": [1, 1, 1]}}
    return w, anim(w.name, 6.0, idle, 0.7, use)


SPIRAL = 12
NODE_C = (8.0, 21.2, 8.0)


def build_bell_staff():
    """結節杖：外殻の金属の柄（環の金の石突きと節・青緑を巻いた握り）。柄に光の糸がらせんに巻き（十二の光の節）、光が下から上へ
    のぼる。柄の先に結節の枠：四本の黒い柱と上下のふち（環の金）。四本の柱の頭に、四色の端子（赤・白・青・灰の板と、その色の光）。
    枠の中に脈打つ結晶（青く光る）と、その下で揺れる小さな金の鈴。枠はゆっくり回る。振るうと、結晶が大きく脈打ち、鈴が大きく揺れ、
    らせんの光が一気にのぼる。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    nx, ny, nz = NODE_C
    w.bone("root", (8, 2, 8))
    w.bone("frame", (nx, ny, nz), parent="root")
    w.bone("crystal", (nx, ny + 0.6, nz), parent="frame")
    w.bone("bell", (nx, ny - 0.6, nz), parent="frame")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "lv_gold", inflate=-0.3, tags={"base": 4.4})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 24, 1), "lv_shell", inflate=-0.02, tags={"base": 3.8})
    w.box("root", "node", (7, 7, 7), (2, 2, 2), "lv_gold", inflate=-0.3, tags={"base": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "lv_teal", inflate=-0.3, tags={"wrap": True, "base": 3.2})
    w.box("root", "collar", (7, 16.6, 7), (2, 2, 2), "lv_gold", inflate=-0.25, tags={"base": 4.6, "notch": True})
    # らせんの光の糸
    for k in range(SPIRAL):
        a = math.radians(k * 75.0)
        y = -4.0 + k * 1.7
        w.bone(f"spiral_{k}", (8, y, 8), parent="root")
        w.centered(f"spiral_{k}", f"spiral_{k}", (8 + math.cos(a) * 0.72, y, 8 + math.sin(a) * 0.72), (1, 1, 1), "lv_thread",
                   inflate=-0.3, glow=True, tags={"base": 3.0})
    # 結節の枠：四本の柱・上下のふち（環の金）・四色の端子
    for side, (dx, dz) in enumerate(((-2.2, -2.2), (2.2, -2.2), (2.2, 2.2), (-2.2, 2.2))):
        glow, plate = GATES[side]
        w.centered("frame", f"post_{side}", (nx + dx, ny, nz + dz), (1, 5, 1), "lv_shell", inflate=-0.12, tags={"base": 3.8})
        w.centered("frame", f"cap_{side}", (nx + dx, ny + 3.0, nz + dz), (1, 1, 1), plate, inflate=0.1,
                   tags={"base": 4.4, "plate": True})
        w.centered("frame", f"cap_light_{side}", (nx + dx, ny + 3.8, nz + dz), (1, 1, 1), "lv_g" + glow, inflate=-0.22, glow=True,
                   tags={"base": 3.2})
    for k, y in enumerate((ny - 2.6, ny + 2.6)):
        for side, (dx, dz, sx, sz) in enumerate(((0, -2.2, 5, 1), (0, 2.2, 5, 1), (-2.2, 0, 1, 5), (2.2, 0, 1, 5))):
            w.centered("frame", f"rim_{k}_{side}", (nx + dx, y, nz + dz), (sx, 1, sz), "lv_gold", inflate=-0.3,
                       tags={"base": 4.6 if k else 4.2})
    # 脈打つ結晶と、小さな金の鈴
    w.centered("crystal", "crystal_a", (nx, ny + 0.6, nz), (2, 2, 2), "lv_pulse", inflate=-0.1, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.4})
    w.centered("crystal", "crystal_b", (nx, ny + 0.6, nz), (1, 3, 1), "lv_pulse", inflate=0.05, glow=True, tags={"base": 4.0})
    w.centered("bell", "bell_hang", (nx, ny - 1.0, nz), (1, 1, 1), "lv_gold", inflate=-0.35, tags={"base": 4.6})
    w.centered("bell", "bell_body", (nx, ny - 1.7, nz), (1, 1, 1), "lv_gold", inflate=0.1, tags={"base": 4.8})
    w.centered("bell", "bell_lip", (nx, ny - 2.3, nz), (2, 1, 2), "lv_gold", inflate=-0.3, tags={"base": 4.4})
    idle = {"frame": spin("y", 12.0), "crystal": heartbeat(6.0, beats=(0.0, 2.0, 4.0), big=1.3),
            "bell": sway(8.0, 3.0, 6.0, phase=0.5)}
    for k, fl in enumerate(run_up(SPIRAL, 0.4, 0.12, 6.0, waves=(0.0, 3.0))):
        idle[f"spiral_{k}"] = fl
    use = {"crystal": {"scale": {"0.0": [1, 1, 1], "0.12": [1.8, 1.8, 1.8], "0.4": [1, 1, 1], "0.8": [1, 1, 1]}},
           "bell": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, -24], "0.3": [0, 0, 18], "0.5": [0, 0, -6], "0.8": [0, 0, 0]}},
           "frame": {"rotation": {"0.0": [0, 0, 0], "0.8": [0, 90, 0]}}}
    for k in range(SPIRAL):
        t = 0.04 + 0.04 * k
        use[f"spiral_{k}"] = {"scale": {"0.0": [1, 1, 1], _key(t): [2.2, 2.2, 2.2], _key(t + 0.16): [1, 1, 1],
                                        "0.8": [1, 1, 1]}}
    return w, anim(w.name, 6.0, idle, 0.8, use)


BOW_PLATES = ((5, 5, 8.1), (10, 5, 8.9), (15, 4, 9.9))


def build_bow():
    """外殻弓：外殻の板を三枚ずつ重ねた腕（板ごとに少しずれて、外へ反る）。腕の外がわのふちに導管（くもった結晶）が走り、光の脈が
    握りから先へ、板ごとに順に灯る。腕の先に結節の小さな台（環の金）と、灯る結晶（弦を結ぶ所）。青緑を巻いた握りと環の金の輪・
    小さな結晶の矢受け。弦は光の糸（x 10.75〜11.0。ほかの弓と同じ所）。振るうと、腕がしなり、脈が一気に走って先の結晶が強く灯る。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("tip_u", (10.9, 20.4, 8), parent="upper")
    w.bone("tip_l", (10.9, -15.4, 8), parent="lower")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "lv_teal", inflate=-0.1, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "lv_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "lv_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "lv_pulse", inflate=-0.1, glow=True)
    for k, (y0, h, x) in enumerate(BOW_PLATES):
        for bone, yy, sign in (("upper", y0, 1), ("lower", 5 - y0 - h, -1)):
            w.box(bone, f"plate_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "lv_shell", inflate=0.26 - 0.03 * k,
                  tags={"base": 3.6 + 0.2 * k, "edge": "left"})
            w.box(bone, f"plate_lip_{k}", (x - 0.5, yy + (h - 1 if sign > 0 else 0), 7.5), (1, 1, 1), "lv_gold", inflate=0.3,
                  tags={"base": 4.6})
            w.box(bone, f"conduit_{k}", (x - 1.3, yy + 0.4, 7.5), (1, h - 1, 1), "lv_crystal", inflate=-0.3, tags={"base": 4.0})
            w.bone(f"{bone}_pulse_{k}", (x - 1.3, yy + h / 2.0, 8), parent=bone)
            w.centered(f"{bone}_pulse_{k}", f"{bone}_pulse_{k}", (x - 1.3, yy + h / 2.0, 8), (1, 1, 1), "lv_thread", inflate=-0.22,
                       glow=True, tags={"base": 3.0})
    for bone, y in (("tip_u", 20.4), ("tip_l", -15.4)):
        w.centered(bone, f"{bone}_seat", (10.4, y, 8), (2, 1, 2), "lv_gold", inflate=-0.2, tags={"base": 4.6})
        w.centered(bone, f"{bone}_gem", (10.9, y + (0.7 if bone == "tip_u" else -0.7), 8), (1, 1, 1), "lv_pulse", inflate=0.0,
                   rot_deg=45, axis="z", glow=True, tags={"base": 3.4})
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "lv_thread", inflate=-0.38, glow=True, tags={"base": 3.0})
    idle = {"upper": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 1.0], "4.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -1.0], "4.0": [0, 0, 0]}},
            "tip_u": flashes([1.3], 4.0, big=1.9, width=0.3), "tip_l": flashes([1.3], 4.0, big=1.9, width=0.3)}
    for k in range(len(BOW_PLATES)):
        idle[f"upper_pulse_{k}"] = flashes([0.6 + 0.22 * k], 4.0, big=2.0)
        idle[f"lower_pulse_{k}"] = flashes([0.6 + 0.22 * k], 4.0, big=2.0)
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -7], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 7], "0.5": [0, 0, 0]}},
           "tip_u": {"scale": {"0.0": [1, 1, 1], "0.2": [2.2, 2.2, 2.2], "0.5": [1, 1, 1]}},
           "tip_l": {"scale": {"0.0": [1, 1, 1], "0.2": [2.2, 2.2, 2.2], "0.5": [1, 1, 1]}}}
    for k in range(len(BOW_PLATES)):
        t = 0.04 + 0.05 * k
        for b in ("upper", "lower"):
            use[f"{b}_pulse_{k}"] = {"scale": {"0.0": [1, 1, 1], _key(t): [2.3, 2.3, 2.3], _key(t + 0.16): [1, 1, 1],
                                               "0.5": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


DAGGER_FACETS = ((8.3, 2, 0.0), (11.3, 2, 0.35), (14.3, 2, 0.7), (16.9, 1, 1.0))


def build_daggers():
    """断ち刃：白の多面片を四つ（下の三つは同じ大きさ、切っ先は小さく）、まん中を通る光の糸（水色）で一本の刃に止めた短剣。片は
    45度回した箱（ひし形）で、ふだんは少しずつ浮いて離れ、ゆっくり合わさっては離れる。鍔は交わる二枚の断ちの刃片（白い細い板）と、
    まん中の小さな脈打つ結晶。外殻の握り（青緑を巻く）と、白い多面片の柄頭。振るうと、片がひとつの刃に合わさり、糸が強く光る。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("thread", (8, 10, 8), parent="root")
    w.bone("guard_gem", (8, 5.2, 8), parent="root")
    for k, (y, size, _lift) in enumerate(DAGGER_FACETS):
        w.bone(f"facet_{k}", (8, y, 8), parent="root")
    w.box("root", "pommel", (7.5, -2.6, 7.5), (1, 1, 1), "lv_white", inflate=0.2, rot=((0, 0, 45), (8, -2.1, 8)), tags={"base": 5.0})
    w.box("root", "grip", (7.5, -1.4, 7.5), (1, 5, 1), "lv_teal", inflate=0.15, tags={"wrap": True, "base": 3.0})
    w.box("root", "grip_cap", (7, 3.4, 7), (2, 1, 2), "lv_shell", inflate=-0.1, tags={"base": 3.6, "rim": "lv_gold"})
    # 鍔：交わる二枚の断ちの刃片と、まん中の結晶
    for side in (-1, 1):
        w.centered("root", f"edge_{side}", (8, 5.2, 8), (6, 1, 1), "lv_white", inflate=-0.3, rot_deg=side * 32, axis="z",
                   tags={"base": 5.2, "plate": True})
    w.centered("guard_gem", "guard_gem", (8, 5.2, 7.4), (1, 1, 1), "lv_pulse", inflate=0.05, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.2})
    # 刃：白の多面片（ひし形）と、まん中の光の糸
    for k, (y, size, _lift) in enumerate(DAGGER_FACETS):
        w.centered(f"facet_{k}", f"facet_{k}", (8, y, 8), (size, size, 1), "lv_white", inflate=0.18 if size > 1 else 0.12,
                   rot_deg=45, axis="z", tags={"base": 4.8 + 0.1 * k})
        w.centered(f"facet_{k}", f"facet_edge_{k}", (8, y, 8), (size, size, 1), "lv_white", inflate=0.32 if size > 1 else 0.22,
                   rot_deg=45, axis="z", tags={"base": 3.8, "plate": True})
    w.box("thread", "thread", (7.5, 6.4, 7.0), (1, 11, 2), "lv_thread", inflate=-0.4, glow=True, tags={"base": 3.0})
    idle = {"thread": {"scale": {"0.0": [1, 1, 1], "1.5": [1.2, 1.0, 1.2], "3.0": [1, 1, 1]}},
            "guard_gem": heartbeat(3.0, beats=(0.0, 1.5), big=1.35)}
    for k, (_y, _size, lift) in enumerate(DAGGER_FACETS):
        idle[f"facet_{k}"] = {"position": {"0.0": [0, 0, 0], "1.5": [0, round(lift, 2), 0], "3.0": [0, 0, 0]},
                              "rotation": {"0.0": [0, 0, 0], "1.5": [0, 0, (-1) ** k * 6], "3.0": [0, 0, 0]}}
    use = {"thread": {"scale": {"0.0": [1, 1, 1], "0.1": [2.0, 1.0, 2.0], "0.5": [1, 1, 1]}},
           "guard_gem": {"scale": {"0.0": [1, 1, 1], "0.1": [1.8, 1.8, 1.8], "0.5": [1, 1, 1]}}}
    for k, (_y, _size, lift) in enumerate(DAGGER_FACETS):
        use[f"facet_{k}"] = {"position": {"0.0": [0, round(lift * 0.5, 2), 0], "0.08": [0, -0.2 * k, 0], "0.3": [0, round(lift * 0.4, 2), 0],
                                          "0.5": [0, 0, 0]}}
    return w, anim(w.name, 3.0, idle, 0.5, use)


KNUCKLES = (6.2, 7.4, 8.6, 9.8)


def build_gauntlets():
    """脈拳（腕の座標。Java 版の籠手と同じ。両手にはめる）：外殻の板金の甲（横の継ぎ目）・環の金の拳の弧の板と節の帯・青緑の手首・
    外殻の掌の板。手の甲に結節の台（外殻と環の金のふち）と、脈打つ結晶。台から拳の四つの節へ、四本の導管（くもった結晶）が走り、
    脈を打つたびに光が節へのぼる。手首の環の金の帯に、二つの小さな光。振るうたびに、結晶が大きく脈打ち、四本の光が拳へ走る。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("heart", (8, 7.2, 4.9), parent="root")
    for k, x in enumerate(KNUCKLES):
        for s in range(2):
            w.bone(f"duct_{k}_{s}", (x, 8.2 + 0.9 * s, 5.0), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "lv_teal", inflate=0.25, tags={"base": 3.2})
    w.box("root", "cuff_band", (5.5, 4.6, 5.5), (5, 1, 5), "lv_gold", inflate=0.32, tags={"base": 4.4, "notch": True})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "lv_shell", inflate=0.05, tags={"base": 3.6, "bands": 2})
    w.box("root", "palm", (5.5, 6.2, 10.0), (5, 3, 1), "lv_shell", inflate=0.08, tags={"base": 3.2})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "lv_shell", inflate=-0.05, tags={"base": 3.8})
    w.box("root", "knuckle_band", (5.5, 9.0, 5.5), (5, 1, 5), "lv_gold", inflate=0.12, tags={"base": 4.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "lv_gold", inflate=0.2, tags={"base": 4.6, "notch": True})
    # 手の甲の結節の台と、脈打つ結晶
    w.centered("root", "seat", (8, 7.2, 5.1), (3, 3, 1), "lv_shell", inflate=-0.05, tags={"base": 3.0, "rim": "lv_gold"})
    w.centered("heart", "heart", (8, 7.2, 4.7), (2, 2, 1), "lv_pulse", inflate=-0.25, rot_deg=45, axis="z", glow=True,
               tags={"base": 3.4})
    # 四本の導管（くもった結晶）と、のぼる光
    for k, x in enumerate(KNUCKLES):
        w.centered("root", f"duct_{k}", (x, 8.6, 5.15), (1, 2, 1), "lv_crystal", inflate=-0.3, tags={"base": 4.0})
        for s in range(2):
            w.centered(f"duct_{k}_{s}", f"duct_{k}_{s}", (x, 8.2 + 0.9 * s, 5.0), (1, 1, 1), "lv_thread", inflate=-0.28, glow=True,
                       tags={"base": 3.0})
    for k, x in enumerate((6.4, 9.6)):
        w.bone(f"wrist_{k}", (x, 4.6, 4.9), parent="root")
        w.centered(f"wrist_{k}", f"wrist_{k}", (x, 4.6, 4.9), (1, 1, 1), "lv_thread", inflate=-0.25, glow=True, tags={"base": 3.2})
    idle = {"heart": heartbeat(2.4, beats=(0.0, 1.2), big=1.4),
            "wrist_0": flashes([0.6], 2.4, big=1.7), "wrist_1": flashes([1.8], 2.4, big=1.7)}
    for k in range(len(KNUCKLES)):
        for s in range(2):
            idle[f"duct_{k}_{s}"] = flashes([0.18 + 0.12 * s, 1.38 + 0.12 * s], 2.4, big=1.9, width=0.14)
    use = {"heart": {"scale": {"0.0": [1, 1, 1], "0.06": [1.9, 1.9, 1.9], "0.3": [1, 1, 1], "0.5": [1, 1, 1]}}}
    for k in range(len(KNUCKLES)):
        for s in range(2):
            t = 0.06 + 0.06 * s
            use[f"duct_{k}_{s}"] = {"scale": {"0.0": [1, 1, 1], _key(t): [2.3, 2.3, 2.3], _key(t + 0.16): [1, 1, 1],
                                              "0.5": [1, 1, 1]}}
    return w, anim(w.name, 2.4, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "光脈の導管剣（ナイト）",
     "外殻の黒い刃と、まん中のくもった結晶の導管\n鍔から切っ先へ走る光の脈・鍔の脈打つ結晶の心臓"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "光脈の四門大剣（ナイト）",
     "外殻の重い板の刃と、環の金の縁\n下から順にひらく四色の門・切っ先の上でめぐる白の多面体"),
    (build_grimoire, "staff", grimoire_display, "光脈の循環書（ウィザード）",
     "外殻の板金の表紙と、頁を走る水色の循環路\n上で脈打つ結晶の心臓と、のぼる四本の光の脈"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "光脈の結節杖（ヒーラー）",
     "らせんにのぼる光の糸の柄と、回る結節の枠\n四隅の四色の端子・脈打つ結晶と小さな鈴"),
    (build_bow, "bow", lambda: java_display("bow"), "光脈の外殻弓（アーチャー）",
     "外殻の板を三枚ずつ重ねた腕と、ふちの導管\n先へ走る光の脈・腕の先で灯る結晶と、光の弦"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "光脈の断ち刃（ローグ）",
     "光の糸で止めた白の多面片の刃\nほどけては合わさる片・交わる二枚の刃片の鍔"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "光脈の脈拳（モンク）",
     "外殻の板金の甲と、環の金の拳\n手の甲で脈打つ結晶から、四つの節へ走る光（両手にはめる）"),
)


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), LightveinWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 殻兜：外殻の板金の兜・目のすき間のくもった結晶の帯・頬当て・頭の上の環の金の弧（前から後ろへ）
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "lv_shell", inflate=1.0, tags={"base": 3.6, "bands": 3})
    g.cube(H, "visor", (-3.5, 26.2, -5.35), (7, 2, 1), "lv_ink", tags={"base": 2.0})
    g.cube(H, "eye_band", (-3.0, 26.7, -5.6), (6, 1, 1), "lv_crystal", inflate=-0.1, tags={"base": 4.6})
    pair(g, H, H, "cheek", (-5.2, 24.0, -4.6), (1, 4, 5), "lv_shell", tags={"base": 3.2, "trim": "lv_gold"})
    for k in range(7):
        a = math.radians(180.0 / 6 * k)
        y, z = 33.0 + math.sin(a) * 1.6, -3.6 + (1.0 - math.cos(a)) * 3.6
        g.cube(H, f"crest_{k}", (-0.5, y - 0.5, z - 0.5), (1, 1, 2), "lv_gold", inflate=-0.05, tags={"base": 4.8})
    # 殻胸甲：横に重ねた外殻の板（継ぎ目）・胸の環の金の枠と、くもった結晶の心臓・肩の重ね板・青緑の下衣のすそ
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "lv_shell", inflate=1.0, tags={"base": 3.6, "bands": 3, "trim": "lv_gold"})
    g.cube(B, "heart_frame", (-2, 16, -3.4), (4, 4, 1), "lv_gold", tags={"base": 4.4})
    g.cube(B, "heart", (-1, 17, -3.8), (2, 2, 1), "lv_crystal", inflate=0.05, tags={"base": 4.8})
    g.cube(B, "neck_rim", (-4.5, 23.4, -3.5), (9, 1, 7), "lv_gold", inflate=-0.1, tags={"base": 4.2, "notch": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "lv_shell", inflate=-0.2, tags={"base": 3.0, "rim": "lv_gold"})
    g.cube(B, "tasset", (-3.5, 5.5, -3.4), (7, 6, 1), "lv_teal", tags={"base": 3.4, "trim": "lv_gold"})
    g.cube(B, "tasset_back", (-3.5, 5.5, 2.4), (7, 6, 1), "lv_teal", tags={"base": 3.2, "trim": "lv_gold"})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "lv_teal", inflate=0.55, tags={"base": 3.0})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "lv_shell", inflate=-0.3, tags={"base": 3.6})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "lv_shell", inflate=-0.3, tags={"base": 3.8, "trim": "lv_gold"})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "lv_shell", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 3.8, "trim": "lv_gold"})
    pair(g, RA, LA, "pauldron_1", (-10.0, 19.8, -2.6), (4, 2, 5), "lv_shell", rot=(0, 0, -24), pivot=(-5, 23, 0),
         tags={"base": 3.4, "trim": "lv_gold"})
    # 殻脚甲：外殻の板金と、膝の環の金の弧
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "lv_shell", inflate=0.6, tags={"base": 3.6, "bands": 3})
    pair(g, RL, LL, "knee", (-3.4, 6.0, -3.1), (3, 2, 1), "lv_gold", tags={"base": 4.6})
    # 殻鉄靴：外殻の板金と、環の金のつま先と底
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "lv_shell", inflate=0.8, tags={"base": 3.5, "trim_top": "lv_gold"})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "lv_ink", inflate=-0.05, tags={"base": 2.6})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "lv_gold", inflate=0.05, tags={"base": 4.4})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 結晶帽：青緑のやわらかい帽子（うしろへ垂れる）・額の環の金の台と、くもった結晶の飾り
    g.cube(H, "cap", (-4, 30, -4), (8, 4, 8), "lv_teal", inflate=0.9, tags={"base": 3.4, "circuit": True})
    g.cube(H, "cap_fold", (-3.5, 32.5, -1), (7, 2, 6), "lv_teal", inflate=0.6, rot=(-18, 0, 0), pivot=(0, 33, 4),
           tags={"base": 3.6})
    g.cube(H, "band", (-4.5, 30, -4.5), (9, 1, 9), "lv_gold", inflate=0.45, tags={"base": 4.2, "notch": True})
    g.cube(H, "gem_seat", (-1.0, 30.6, -5.6), (2, 2, 1), "lv_gold", tags={"base": 4.6})
    g.cube(H, "gem", (-0.5, 31.0, -6.0), (1, 3, 1), "lv_crystal", inflate=0.15, tags={"base": 5.0})
    # 導衣：青緑の長い衣（白い糸の循環路の縫い取り）・高い黒い襟（環の金のふち）・結晶の留め具・帯
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "lv_teal", inflate=0.75, tags={"base": 3.3, "circuit": True})
    g.cube(B, "collar", (-4.6, 22.0, -2.6), (9, 3, 5), "lv_shell", inflate=0.35, tags={"base": 3.4, "trim_top": "lv_gold"})
    g.cube(B, "clasp", (-1, 19.4, -3.15), (2, 2, 1), "lv_gold", tags={"base": 4.6})
    g.cube(B, "clasp_gem", (-0.5, 19.7, -3.5), (1, 1, 1), "lv_crystal", inflate=0.1, tags={"base": 5.0})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "lv_shell", inflate=0.12, tags={"base": 3.2, "rim": "lv_gold"})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "lv_teal", tags={"base": 3.2, "circuit": True})
    g.cube(B, "tail_back", (-4, 5.5, 2.3), (8, 7, 1), "lv_teal", tags={"base": 3.1, "circuit": True, "trim": "lv_gold"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "lv_teal", inflate=0.5, tags={"base": 3.3})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "lv_shell", inflate=-0.4, tags={"base": 3.4, "trim": "lv_gold"})
    # 下衣：青緑と、すその白い循環路
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "lv_teal", inflate=0.75, tags={"base": 3.2, "circuit": True})
    # 短靴：青緑と、環の金の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "lv_teal", inflate=0.6, tags={"base": 3.0})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "lv_gold", tags={"base": 4.6})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 頭巾：白い頭巾と、上に重ねた環の金の弧三つの飾り（前で開いた形）・額の青緑の帯
    hood(g, "lv_cloth_white", tags={"base": 4.8})
    g.cube(H, "brow", (-4.5, 29.4, -5.3), (9, 1, 1), "lv_teal", tags={"base": 3.6})
    for k, r in enumerate((3.0, 3.8, 4.6)):
        for s in range(5):
            a = math.radians(-60 + 30 * s)
            x, z = math.sin(a) * r, math.cos(a) * r - 0.5
            g.cube(H, f"arc_{k}_{s}", (x - 0.5, 33.2 + 0.6 * k - 0.5, z - 0.5), (1, 1, 1), "lv_gold", inflate=-0.15 - 0.05 * k,
                   tags={"base": 4.8 - 0.3 * k})
    # 白衣：白い衣（すその青緑の筋）・肩から前へ垂れる青緑の帯（白い循環路）・胸の小さな結節の印・青緑の帯・肩の白い当て
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "lv_cloth_white", inflate=0.75, tags={"base": 4.8})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "lv_cloth_white", inflate=0.3, tags={"base": 4.5, "trim_top": "lv_teal"})
    pair(g, B, B, "stole", (-3.7, 7.6, -3.35), (1, 15, 1), "lv_teal", inflate=0.05, tags={"base": 3.4, "trim": "lv_gold"})
    g.cube(B, "node", (-1.0, 17.0, -3.4), (2, 2, 1), "lv_shell", tags={"base": 3.4, "rim": "lv_gold"})
    g.cube(B, "node_gem", (-0.5, 17.5, -3.75), (1, 1, 1), "lv_crystal", inflate=0.05, tags={"base": 5.0})
    g.cube(B, "sash", (-5, 11, -3.25), (10, 1, 6), "lv_teal", inflate=0.12, tags={"base": 3.4})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "lv_cloth_white", tags={"base": 4.6, "trim": "lv_teal"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "lv_cloth_white", inflate=0.5, tags={"base": 4.7})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "lv_teal", inflate=-0.4, tags={"base": 3.6, "trim": "lv_gold"})
    pair(g, RA, LA, "shoulder", (-8.8, 22.2, -2.8), (5, 1, 5), "lv_white", rot=(0, 0, -12), pivot=(-5, 23, 0), tags={"base": 4.6})
    # 裾：白と、すその青緑の筋
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "lv_cloth_white", inflate=0.75, tags={"base": 4.7})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "lv_teal", inflate=0.5, tags={"base": 3.4})
    # 靴：白と、外殻の底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "lv_cloth_white", inflate=0.6, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "lv_shell", inflate=0.05, tags={"base": 3.0})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 目庇：青緑の頭巾と、額から前へ出た外殻の板金の目庇（環の金のふち）・うしろへ垂れる端
    g.cube(H, "wrap", (-4, 27, -4), (8, 6, 8), "lv_teal", inflate=0.8, tags={"base": 3.4, "wrap": True})
    g.cube(H, "wrap_top", (-3, 33.4, -3), (6, 1, 6), "lv_teal", inflate=0.3, tags={"base": 3.6})
    g.cube(H, "visor", (-4.5, 29.8, -6.6), (9, 1, 3), "lv_shell", rot=(-10, 0, 0), pivot=(0, 30.3, -4.6),
           tags={"base": 3.6, "rim": "lv_gold"})
    g.cube(H, "visor_lens", (-3.0, 29.5, -6.9), (6, 1, 1), "lv_crystal", inflate=-0.1, rot=(-10, 0, 0), pivot=(0, 30.3, -4.6),
           tags={"base": 4.6})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 23.0, 4.8), (1, 6, 1), "lv_teal", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 29.0, 5.0),
               tags={"base": 3.2, "trim": "lv_gold"})
    # 軽殻：青緑の胴着・外殻の板金の軽い胸当て（継ぎ目）・肩の板・背の導管の束の矢筒（環の金の帯）
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "lv_teal", inflate=0.6, tags={"base": 3.3})
    g.cube(B, "breast", (-3.5, 15, -3.1), (7, 7, 1), "lv_shell", inflate=0.2, tags={"base": 3.6, "bands": 3, "trim": "lv_gold"})
    g.cube(B, "mantle", (-5, 21, -3), (10, 3, 6), "lv_shell", inflate=0.3, tags={"base": 3.4, "trim": "lv_gold"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "lv_shell", tags={"base": 3.0})
    g.cube(B, "buckle", (-1, 10.8, -3.9), (2, 1, 1), "lv_gold", inflate=0.1, tags={"base": 4.6})
    for k, x in enumerate((1.0, 2.2)):
        g.cube(B, f"tube_{k}", (x, 13, 2.6), (1, 9, 1), "lv_crystal", inflate=0.15, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.2})
    g.cube(B, "quiver_band", (0.6, 19, 2.4), (3, 1, 2), "lv_gold", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
           tags={"base": 4.4})
    g.cube(B, "quiver_band_low", (0.6, 14, 2.4), (3, 1, 2), "lv_gold", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
           tags={"base": 4.0})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "lv_white", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 5.0})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "lv_teal", inflate=0.45, tags={"base": 3.2})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "lv_shell", inflate=-0.35, tags={"base": 3.6, "trim": "lv_gold"})
    # 脚絆：青緑と、膝の外殻の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "lv_teal", inflate=0.45, tags={"base": 3.2})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "lv_shell", tags={"base": 3.8, "rim": "lv_gold"})
    # 長靴：黒い長靴・足首の環の金の帯
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "lv_shell", inflate=0.7, tags={"base": 3.2})
    pair(g, RB, LB, "ankle", (-4.4, 3.0, -2.5), (5, 1, 5), "lv_gold", inflate=0.1, tags={"base": 4.2})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "lv_ink", inflate=-0.1, tags={"base": 2.6})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 断ち面：灰の頭巾・顔をおおう白い面（断ちの刃片を重ねた板：ななめの重ね）・目のすき間
    hood(g, "lv_cloth_gray", tags={"base": 3.4})
    g.cube(H, "face", (-4, 23.0, -5.15), (8, 6, 1), "lv_white", tags={"base": 4.6, "plate": True})
    for k, (x, rz) in enumerate(((-3.6, 32), (-0.6, -32), (2.2, 32))):
        g.cube(H, f"shard_{k}", (x, 23.4, -5.5), (2, 4, 1), "lv_white", inflate=-0.2, rot=(0, 0, rz), pivot=(x + 1, 25.4, -5.0),
               tags={"base": 5.0})
    g.cube(H, "eyes", (-3.4, 26.6, -5.6), (7, 1, 1), "lv_ink", tags={"base": 1.2})
    # 白影装束：白と灰の装束（白の多面片を縫いつける）・胸を交差する青緑の帯・腰の黒い帯と結晶の留め具
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "lv_cloth_gray", inflate=0.6, tags={"base": 3.6})
    g.cube(B, "front", (-3, 13, -3.1), (6, 10, 1), "lv_cloth_white", tags={"base": 4.6})
    for k, (x, y) in enumerate(((-2.2, 20.6), (1.2, 18.2), (-2.0, 15.4), (1.0, 13.6))):
        g.cube(B, f"facet_{k}", (x, y, -3.5), (1, 1, 1), "lv_white", inflate=0.12, rot=(0, 0, 45), pivot=(x + 0.5, y + 0.5, -3.0),
               tags={"base": 5.0})
    g.cube(B, "strap_a", (-6, 17.5, -3.4), (12, 1, 1), "lv_teal", rot=(0, 0, 40), pivot=(0, 18, -2.9), tags={"base": 3.4})
    g.cube(B, "strap_b", (-6, 17.5, -3.4), (12, 1, 1), "lv_teal", rot=(0, 0, -40), pivot=(0, 18, -2.9), tags={"base": 3.4})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "lv_ink", inflate=0.05, tags={"base": 3.0})
    g.cube(B, "sash_gem", (-0.5, 10.2, -4.0), (1, 2, 1), "lv_crystal", inflate=0.1, tags={"base": 4.8})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "lv_cloth_gray", tags={"base": 3.0})
    g.cube(B, "back", (-4.2, 12.0, 2.9), (8, 9, 1), "lv_cloth_white", inflate=0.02, tags={"base": 4.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "lv_cloth_gray", inflate=0.45, tags={"base": 3.4})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "lv_white", inflate=-0.35, tags={"base": 4.6, "plate": True})
    pair(g, RA, LA, "shoulder", (-9.4, 22.4, -2.5), (5, 1, 5), "lv_white", rot=(0, 0, -14), pivot=(-6.9, 22.9, 0),
         tags={"base": 4.8})
    # 細袴：灰と、すねの白い刃片の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "lv_cloth_gray", inflate=0.45, tags={"base": 3.2})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "lv_white", tags={"base": 4.6})
    # 足袋：灰と、外殻の板を重ねた底
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "lv_cloth_gray", inflate=0.6, tags={"toe_split": True, "base": 3.2})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "lv_shell", inflate=-0.2, tags={"base": 3.2})
    return g


BEADS = 9


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 額環：額をめぐる環の金の輪（目盛りの刻み）と、まん中のくもった結晶・うしろに垂れる青緑の結び紐
    g.cube(H, "circlet", (-4, 29.3, -4), (8, 1, 8), "lv_gold", inflate=0.75, tags={"base": 4.4, "notch": True})
    g.cube(H, "gem", (-0.5, 28.8, -5.5), (1, 2, 1), "lv_crystal", inflate=0.12, tags={"base": 5.0})
    for k, (x, rz) in enumerate(((-1.5, 8), (0.5, -8))):
        g.cube(H, f"tail_{k}", (x, 22.5, 4.7), (1, 6, 1), "lv_teal", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 3.4, "trim": "lv_gold"})
    # 道着：青緑の道着（黒い打ち合わせ）・黒い帯と背の結び目・胸にななめにかけた、くもった結晶の数珠（環の金の親玉）・外殻の肩当て
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "lv_teal", inflate=0.6, tags={"lapel": "lv_shell", "lapel_tone": 3.0, "base": 3.6})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "lv_shell", inflate=-0.2, tags={"base": 2.8})
    g.cube(B, "back_knot", (-1.5, 10.6, 2.9), (3, 2, 1), "lv_shell", inflate=0.15, tags={"base": 3.2})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, 3.0), (1, 4, 1), "lv_shell", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, 3.5),
               tags={"base": 3.2, "trim": "lv_gold"})
    for k in range(BEADS):
        t = k / (BEADS - 1)
        x, y = -4.4 + 8.4 * t, 22.4 - 10.0 * t
        mat, base = ("lv_gold", 4.8) if k == BEADS // 2 else ("lv_crystal", 4.8)
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.55), (1, 1, 1), mat, inflate=0.05 if k == BEADS // 2 else -0.05,
               tags={"base": base})
        g.cube(B, f"bead_back_{k}", (-x - 0.5, y - 0.5, 2.55), (1, 1, 1), "lv_crystal", inflate=-0.05, tags={"base": 4.6})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "lv_teal", inflate=0.45, tags={"base": 3.5, "trim": "lv_shell"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "lv_shell", inflate=0.4, tags={"wrap": True, "base": 3.0})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "lv_shell", inflate=-0.05, tags={"base": 3.6, "rim": "lv_gold"})
    # 袴：黒い袴（ひだ）と、すその環の金の筋
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "lv_shell", inflate=0.8, tags={"pleats": True, "base": 3.0})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "lv_gold", inflate=-0.05, tags={"base": 4.2})
    # 草鞋：外殻の板の底・青緑の鼻緒と足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "lv_shell", inflate=-0.2, tags={"base": 3.4})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "lv_teal", tags={"base": 3.6})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "lv_teal", inflate=-0.05, tags={"base": 3.4})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "光脈の殻鎧（ナイト）",
               "pieces": (("殻兜", "head", PREFIX + "_knight_helm"), ("殻胸甲", "chest", PREFIX + "_knight_cuirass"),
                          ("殻脚甲", "legs", PREFIX + "_knight_greaves"), ("殻鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "外殻の板金の兜と、目のすき間の\nくもった結晶の帯・環の金の弧。\n横に重ねた板の胸甲と、胸の\n結晶の心臓（環の金の枠）。"},
    "wizard": {"build": build_wizard, "title": "光脈の導衣（ウィザード）",
               "pieces": (("結晶帽", "head", PREFIX + "_wizard_hat"), ("導衣", "chest", PREFIX + "_wizard_robe"),
                          ("下衣", "legs", PREFIX + "_wizard_legwear"), ("短靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "青緑のやわらかい帽子と、\n額のくもった結晶の飾り。\n白い糸の循環路を縫った青緑の衣・\n高い黒い襟と、結晶の留め具。"},
    "healer": {"build": build_healer, "title": "光脈の白衣（ヒーラー）",
               "pieces": (("頭巾", "head", PREFIX + "_healer_hood"), ("白衣", "chest", PREFIX + "_healer_robe"),
                          ("裾", "legs", PREFIX + "_healer_legwear"), ("靴", "feet", PREFIX + "_healer_shoes")),
               "note": "白い頭巾と、上に重ねた\n環の金の弧三つの飾り。\n肩から垂れる青緑の帯と、\n胸の小さな結節の印。"},
    "archer": {"build": build_archer, "title": "光脈の軽殻（アーチャー）",
               "pieces": (("目庇", "head", PREFIX + "_archer_cap"), ("軽殻", "chest", PREFIX + "_archer_jerkin"),
                          ("脚絆", "legs", PREFIX + "_archer_leggings"), ("長靴", "feet", PREFIX + "_archer_boots")),
               "note": "青緑の頭巾と、外殻の板金の\n目庇（結晶の帯）。\n外殻の軽い胸当てと肩の板・\n背の導管の束の矢筒。"},
    "rogue": {"build": build_rogue, "title": "光脈の白影装束（ローグ）",
              "pieces": (("断ち面", "head", PREFIX + "_rogue_mask"), ("白影装束", "chest", PREFIX + "_rogue_garb"),
                         ("細袴", "legs", PREFIX + "_rogue_leggings"), ("足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "灰の頭巾と、断ちの刃片を\n重ねた白い面。\n白の多面片を縫いつけた白と灰の\n装束・交差する青緑の帯。"},
    "monk": {"build": build_monk, "title": "光脈の道着（モンク）",
             "pieces": (("額環", "head", PREFIX + "_monk_headband"), ("道着", "chest", PREFIX + "_monk_gi"),
                        ("袴", "legs", PREFIX + "_monk_hakama"), ("草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "額をめぐる環の金の輪と、\nまん中のくもった結晶。\n青緑の道着に、ななめにかけた\n結晶の数珠（環の金の親玉）。"},
}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

class GatePaint:
    """門盾の前の面：黒い十字（外殻）で四つに分けた面に、左上から時計まわりに断絶の赤・忘却の白・静寂の青・零化の灰。それぞれの面に
    細い循環路の線（一段暗い色）。まん中に、くもった結晶の円と、環の金の輪。前のほかの面（横・裏）は外殻。"""

    def paint_lv_gateface(self, c):
        if float(c.n[2]) < 0.6:
            return self.paint_lv_shell(c)
        x, y = float(c.p[0]), float(c.p[1])
        noise = (self.tex(c, 2191) - 0.5) * 0.3
        r = math.hypot(x, y)
        if r <= 1.4:
            return pick(RAMPS["lv_crystal"], 4.6 + noise + (0.6 if r < 0.7 else 0.0))
        if r <= 2.1:
            return pick(RAMPS["lv_gold"], 4.6 + noise)
        if abs(x) < 0.7 or abs(y) < 0.7:
            return pick(RAMPS["lv_shell"], 3.4 + noise)
        if x < 0 and y > 0:
            name = "lv_red"
        elif x > 0 and y > 0:
            name = "lv_white"
        elif x > 0 and y < 0:
            name = "lv_blue"
        else:
            name = "lv_gray"
        tone = 4.2 + noise
        if (abs(abs(x) - 3.6) < 0.3 and abs(y) > 1.4) or (abs(abs(y) - 3.6) < 0.3 and abs(x) > 1.4):
            tone -= 1.2
        return pick(RAMPS[name], tone)


class LightveinShieldPainter(GatePaint, LightveinWeaponPainter):
    pass


def build_shield():
    """光脈の門盾：角を落とした四角の外殻の板金の盾。前の面に、黒い十字で分けた四門の四色と、まん中の結晶（GatePaint）。環の金の
    ふち（四方と、落とした角）。上下と左右の十字のはしに、小さな外殻の留め金。裏は外殻と、青緑を巻いた握り。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    rows = ((6.4, 7.4, 4.6), (-6.4, 6.4, 6.0), (-7.4, -6.4, 4.6))
    for k, (y0, y1, half) in enumerate(rows):
        m.box(f"body_{k}", (-half, y0, 1.0), (half, y1, 2.75), "lv_gateface")
        m.box(f"rim_l_{k}", (-half - 0.5, y0, 0.9), (-half, y1, 2.9), "lv_gold", tags={"base": 4.4})
        m.box(f"rim_r_{k}", (half, y0, 0.9), (half + 0.5, y1, 2.9), "lv_gold", tags={"base": 4.4})
    m.box("rim_top", (-4.6, 7.4, 0.9), (4.6, 7.9, 2.9), "lv_gold", tags={"base": 4.8})
    m.box("rim_bottom", (-4.6, -7.9, 0.9), (4.6, -7.4, 2.9), "lv_gold", tags={"base": 3.8})
    for k, (y, sign) in enumerate(((6.4, 1), (-6.4, -1))):
        for side, sx in (("l", -1), ("r", 1)):
            a, b = sx * 4.5, sx * 6.1
            m.box(f"rim_step_{side}_{k}", (min(a, b), y - 0.25, 0.9), (max(a, b), y + 0.25, 2.9), "lv_gold", tags={"base": 4.6})
    for k, (x, y) in enumerate(((0.0, 7.7), (0.0, -7.7), (-6.3, 0.0), (6.3, 0.0))):
        m.box(f"clasp_{k}", (x - 0.7, y - 0.7, 0.6), (x + 0.7, y + 0.7, 2.95), "lv_shell", tags={"base": 3.8})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "lv_shell")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "lv_shell")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "lv_teal", tags={"wrap": True})
    return m


def export_shield(repo):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(LightveinShieldPainter(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "光脈の門盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "外殻の板金を黒い十字で四つに分けた盾\n断絶の赤・忘却の白・静寂の青・零化の灰と、まん中の結晶",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("外殻の金属・くもった結晶・環の金", [RAMPS["lv_shell"][i] for i in (2, 4)] + [RAMPS["lv_crystal"][i] for i in (3, 5)]
         + [RAMPS["lv_gold"][i] for i in (3, 5)]),
        ("光の糸・脈打つ結晶・四門（光る）", [THREAD_GLOW[2], THREAD_GLOW[4], PULSE_GLOW[2], GATE_GLOW["red"][2],
                                     GATE_GLOW["white"][2], GATE_GLOW["blue"][2], GATE_GLOW["gray"][2]]),
        ("白の多面体・青緑・四門の板・継ぎ目", [RAMPS["lv_white"][4], RAMPS["lv_teal"][4], RAMPS["lv_red"][4], RAMPS["lv_blue"][4],
                                        RAMPS["lv_gray"][4], RAMPS["lv_ink"][3]]),
    ]


def main():
    import lightvein_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_lightvein"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    if "--weapons" not in sys.argv:
        title = "光脈シリーズ（19階の工房の装備）／ 12月7日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, LightveinArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
    from setsheet import make_set_sheet
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS),
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "光脈シリーズの武器と盾（19階）",
                   "コモン（工房で作る）・Lv%d｜12月7日【補完】：11階からの武器は職業ごとに一段豪華な形（揺れる・めぐる・灯る部品）" % LEVEL,
                   rows, palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
