"""暁光シリーズ（20階「世界の中枢」の職業ごとの装備。コモン）と、20階の記念品「零の残光」の見た目（12月7日【補完】）。

  python3 tools/artgen/make_dawnlight_gear.py <リポジトリ> [確認画像の出力先] [--preview] [--weapons]
  （続けて python3 tools/artgen/enhance_icons.py . --only <持ち物の名前,…> で、持ち物の絵を32×32に）

シリーズの印（20階の世界の中枢と、最終決戦のあとの夜明けから）：白の巨眷属の**白殻**（あたたかい真珠の白。鱗のように重ねた板）・
白の眷属がほどけた**白糸**（よりの筋と結び目）・零の眷属の**零の面**（つめたい白と、うすむらさきの影）・**虚空の藍**（深い藍の布）・
**暁の金**（環の金より赤みのある金）・**暁のばら色**の布。光る色は、中枢に漂う光粒の**あたたかい琥珀**と、残光の**白**、暁の**ばら色**。
19階の光脈シリーズ（青みの黒い外殻と青緑・水色と青の光）・18階の誓金シリーズ（白い大理石と紺と金・端正な天秤と輪と碑）とは、
地の色（あたたかい白と藍とばら色）と光の色（琥珀）、形のくせ（結び目とほどけた糸・鱗の殻・十二の点の輪・昇る日）で見分けられる。
防具はコモンの決まりのまま（光らない・動かない）。

**武器は11月30日のご指示**「11層からは魔法使いの武器を杖から魔導書にするなど役職の武器をもっと豪華なものにして」で、
職業ごとに一段豪華な形にした（GeckoLib で描く。揺れる・めぐる・灯る部品と、光る部分がある。技の仕組みは変えない）：
  ナイト    ＝灯台剣：鍔が小さな灯台の灯室（暁の金の台と四本の柱・白殻の屋根）。灯室の中で光粒の灯が脈を打ち、白い光の筋が
              ぐるりとまわって、まわりを掃く。刃は白殻を鱗のように重ねた白い刃と、根もとの暁の金の二本の帯
              十二灯大剣：白殻を重ねた幅の広い刃（両の縁は暁の金）。刃の根もとに虚空の藍の円盤があり、十二の灯が輪にならぶ。
              灯は時計まわりに、ひとつずつ灯っていき、十二がそろうと、まん中の光粒が大きく灯る（十二の環の灯台）
  ウィザード＝結び書（魔導書）：白殻の表紙を、ほどけた白糸で十字に結んだ書。頁には、灯る十二の点の輪。本の上で、ほどけた白糸の
              輪がゆるんでは結ばれ、まん中の光粒を包む（結ばれるたびに光粒が灯る）。ほどけた二本の端が揺れる
  ヒーラー  ＝日の出杖：白殻の柄（暁の金の節・藍を巻いた握り）。先に暁の金の地平の弧。弧のうしろから、光の玉（日）が昇っては沈み、
              高く昇ると、うしろに光の筋がひらく。弧の下に小さな金の鈴
  アーチャー＝弧弓：白殻の細い腕（三つの節が外へ反る）。腕の内がわのふちに、夜明けの光の粒がならび、腕の先から握りへ順に灯る。
              腕の先に暁の金の結び目と、揺れる白糸の房。弦は白糸（ほかの弓と同じ所）
  ローグ    ＝面刃：鍔に零の面のかけら（白い面と、ひとすじの目のすき間）。目のすき間に、琥珀の光がかすかにまたたき、振るうと灯る。
              細い白殻の刃に、白糸がらせんに巻きつき、ゆっくりめぐる
  モンク    ＝結び拳：白殻の板を重ねた籠手。手の甲で白糸が大きな結び目をつくり、ほどけた二本の端が手首の方へ垂れて揺れる。
              結び目の中の光粒が、打つたびに灯る。手首に暁のばら色の布と白糸の巻き
暁光の灯盾（コモン・盾）は、まるい白殻の盾。藍の面に、十二の灯の点（暁の金）が輪にならび、まん中に白糸の二重の輪と暁の金の玉
（光らない）。

20階の記念品「零の残光」（エピック・頭の見た目の装備）は、頭のうしろに、すこし傾けてかかる、うすい残光の輪（光る）と、輪の上の
十二の小さな光粒（光る。十二の環の灯台）。防具なので動かない。

座標：武器は Java 版のモデルと同じ「握りのまん中が (8, 2, 8) あたり・刃が +y」の座標で組む（make_scorch_steel_gear.py の Weapon）。
魔導書は灼鋼の魔導書と同じまん中と向きなので、持ち方の値もそのまま使う。仕様書：docs/gear/dawnlight.md・docs/gear/rare_f20.md
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from javamodel import JavaModel  # noqa: E402
from materials import RAMPS, Painter, hexc, pick  # noqa: E402
from make_gear_ancient_armor import ArmorPainter, ARMOR_BONES, H, B, RA, LA, RL, LL, RB, LB, pair  # noqa: E402
from ryumon_common import RyumonPaint  # noqa: E402
import floor_gear_art as fga  # noqa: E402
from make_scorch_steel_gear import (GRIMOIRE_C, Weapon, anim, export_geo_weapon, grimoire_display, hold_views, hood,  # noqa: E402
                                    java_display, spin, weapons_hold_sheet)
from make_forged_iron_gear import glow_pick, plane_uv  # noqa: E402
from make_dewbloom_gear import sway  # noqa: E402

CREDIT = "AMEMARU: 暁光シリーズ（12月7日。tools/artgen/make_dawnlight_gear.py で生成）"
PREFIX = "dawnlight"
LEVEL = 80
KEEPSAKE = "zero_afterglow"


def ramp(*hexes):
    return [hexc(h) for h in hexes]


RAMPS.update({
    # 白の巨眷属の白殻（あたたかい真珠の白）
    "dl_shell": ramp("#7E766E", "#9C938A", "#B8AFA4", "#CFC7BC", "#E2DBD1", "#F0EBE3", "#FBF8F3"),
    # 虚空の藍（布と、暗い所）
    "dl_void": ramp("#07071A", "#0D0D26", "#151534", "#1F1F46", "#2B2B5A", "#3B3B72", "#4F4F8C"),
    # 暁の金（光らない。赤みのある金）
    "dl_gold": ramp("#5A2E10", "#7A4216", "#9C5A1E", "#BC762A", "#D6963E", "#EAB862", "#F8D898"),
    # 暁のばら色の布
    "dl_rose": ramp("#4A1A26", "#642634", "#803444", "#9C4656", "#B65C6A", "#CC7A84", "#E0A0A4"),
    # ほどけた白糸（つめたい白）
    "dl_thread": ramp("#9A9CAC", "#B0B2C0", "#C5C7D3", "#D7D9E1", "#E5E7ED", "#F1F2F5", "#FDFDFF"),
    # 零の面（つめたい白と、うすむらさきの影）
    "dl_mask": ramp("#8A869E", "#A29EB6", "#B8B4CA", "#CCC9DA", "#DDDBE7", "#EBEAF1", "#F8F7FB"),
    # すき間
    "dl_ink": ramp("#040408", "#08080F", "#0E0E18", "#151522", "#1D1D2D", "#26263A", "#303048"),
})
# 光る所の色（光の絵にそのまま写す）
CORE_GLOW = ramp("#E07A1E", "#F0983A", "#F8B65E", "#FCD08A", "#FFE6BA", "#FFF8EA")
AFTER_GLOW = ramp("#968EC6", "#B2ACD8", "#CCC7E8", "#E0DDF2", "#F1EFFA", "#FFFFFF")
DAWN_GLOW = ramp("#DE5468", "#EA727E", "#F2949A", "#F8B6B6", "#FDD6D2", "#FFF2EE")


class DawnPaint:
    """暁光シリーズの塗り方（防具と武器で共通）。"""

    def paint_dl_shell(self, c):
        """白殻：面取りの明るさ・つやのむら。scales で、鱗のように重ねた板（段ごとに下のふちが暗く、少しずらした弧）。
        trim／trim_top／rim で暁の金のふち、edge でその向きのふち（刃）を明るく。"""
        tags = c.el.tags
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        tone = tags.get("base", 4.6) + self.bevel(c, up=1.0, down=0.9) + (self.tex(c, 3101) - 0.5) * 0.18 \
            + (self.blob(c, 2.6, 3102) - 0.5) * 0.3
        if tags.get("edge") and side and d[tags["edge"]] == 0:
            tone += 1.0
        if tags.get("scales") and side and c.H >= 3 and c.W >= 2:
            u, _ = plane_uv(c)
            row = c.j // 3
            off = 1.5 if row % 2 else 0.0
            cell = (u + off) % 3.0
            curve = abs(cell - 1.5) * 0.5
            if (c.j % 3) == 2 or ((c.j % 3) == 1 and curve > 0.6):
                tone -= 1.0
            elif (c.j % 3) == 0:
                tone += 0.35
        col = pick(RAMPS["dl_shell"], tone)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.6)
        if tags.get("rim") and side and min(d.values()) == 0 and c.W >= 3 and c.H >= 3:
            col = pick(RAMPS[tags["rim"]], 4.4 + (self.tex(c, 3103) - 0.5) * 0.3)
        return col

    def paint_dl_gold(self, c):
        """暁の金（光らない）：面取りの明るさが強い。notch で、等しい間の刻み。"""
        tags = c.el.tags
        tone = tags.get("base", 4.2) + self.bevel(c, up=1.4, down=1.1) + (self.tex(c, 3111) - 0.5) * 0.3
        if tags.get("notch") and c.face.d not in ("up", "down") and c.W >= 3:
            u, _ = plane_uv(c)
            if int(math.floor(u)) % 3 == 0:
                tone -= 1.3
        return pick(RAMPS["dl_gold"], tone)

    def paint_dl_thread(self, c):
        """ほどけた白糸：よりの斜めの筋（明るい筋と影の筋が、ななめにならぶ）。"""
        tags = c.el.tags
        tone = tags.get("base", 4.6) + self.bevel(c, up=0.6, down=0.6) + (self.tex(c, 3121) - 0.5) * 0.2
        u, v = plane_uv(c)
        twist = (math.floor(u * 1.0) + math.floor(v * 1.0)) % 3
        tone += (0.5 if twist == 0 else (-0.5 if twist == 2 else 0.0))
        return pick(RAMPS["dl_thread"], tone)

    def paint_dl_mask(self, c):
        """零の面：つめたい白。ふちがうすむらさきの影。"""
        tags = c.el.tags
        d = c.edge_dist()
        tone = tags.get("base", 4.8) + self.bevel(c, up=0.8, down=1.2) + (self.blob(c, 2.0, 3131) - 0.5) * 0.3
        if min(d.values()) == 0 and c.W > 2 and c.H > 2:
            tone -= 0.6
        return pick(RAMPS["dl_mask"], tone)

    def paint_dl_ink(self, c):
        tone = c.el.tags.get("base", 2.0) + self.bevel(c, up=1.0, down=0.6) + (self.tex(c, 3141) - 0.5) * 0.3
        return pick(RAMPS["dl_ink"], tone)

    def cloth(self, c, ramp_name, base=3.0):
        """布：trim・trim_top・trim_side・lapel・pleats・toe_split・wrap（これまでのシリーズと同じ印）と、stitch（白糸の縫い取り：
        横の点線）・stars（虚空の布に、まばらな小さな光の点）。"""
        tags = c.el.tags
        tone = tags.get("base", base) + (self.tex(c, 3151) - 0.5) * 0.16 + (self.blob(c, 2.0, 3152) - 0.5) * 0.12
        tone += 0.16 if (c.i + 2 * c.j) % 4 == 0 else 0.0
        tone += self.bevel(c, up=0.7, down=0.8) + self.wrap(c)
        if tags.get("pleats") and c.face.d not in ("up", "down") and c.i % 2 == 0:
            tone -= 0.9
        if tags.get("toe_split") and c.n[2] < -0.6 and c.i == 1:
            tone -= 1.6
        col = pick(RAMPS[ramp_name], tone)
        d = c.edge_dist()
        side = c.face.d not in ("up", "down")
        if tags.get("stitch") and side and c.H >= 4 and min(d.values()) > 0:
            if c.j % 5 == 3 and c.i % 2 == 0:
                col = pick(RAMPS["dl_thread"], 2.6)
        if tags.get("stars") and side and min(d.values()) > 0 and c.W >= 3 and c.H >= 3:
            h = (self.eid(c) * 131 + c.i * 17 + c.j * 29) % 23
            if h == 0:
                col = pick(RAMPS["dl_thread"], 5.4)
            elif h == 7:
                col = pick(RAMPS["dl_gold"], 5.0)
        if tags.get("trim") and side and d["bottom"] == 0:
            col = pick(RAMPS[tags["trim"]], 4.4 + (self.tex(c, 3153) - 0.5) * 0.3)
        if tags.get("trim_top") and side and d["top"] == 0:
            col = pick(RAMPS[tags["trim_top"]], 4.4 + (self.tex(c, 3154) - 0.5) * 0.3)
        if tags.get("trim_side") and side and (d["left"] == 0 or d["right"] == 0) and c.W >= 3:
            col = pick(RAMPS[tags["trim_side"]], 4.4)
        lapel = tags.get("lapel")
        if lapel and c.n[2] < -0.6:
            x = c.i - c.W / 2.0
            k = c.j * 0.5
            if abs(abs(x + 0.5) - (c.W / 2.0 - 0.5 - k)) < 0.6 and c.j <= c.H - 3:
                col = pick(RAMPS[lapel], tags.get("lapel_tone", 4.0))
        return col

    def paint_dl_void(self, c):
        return self.cloth(c, "dl_void", c.el.tags.get("base", 3.2))

    def paint_dl_rose(self, c):
        return self.cloth(c, "dl_rose", c.el.tags.get("base", 3.6))

    def paint_dl_cloth_white(self, c):
        return self.cloth(c, "dl_thread", c.el.tags.get("base", 4.8))

    def paint_dl_emblem(self, c):
        """十二の点の輪の紋（前の面）：藍の円盤に、暁の金の点の輪（明るい点と暗い点がかわるがわる）と、まん中の白殻の点。
        前の面のほかは藍。"""
        if c.face.d not in ("front", "back"):
            return self.paint_dl_void(c)
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        x, y = c.i - cx, c.j - cy
        r = math.hypot(x, y)
        R = min(c.W, c.H) / 2.0 - 0.75
        if r <= 0.75:
            return pick(RAMPS["dl_shell"], 5.4)
        if abs(r - R) < 0.6:
            ang = (math.degrees(math.atan2(y, x)) + 360.0) % 360.0
            return pick(RAMPS["dl_gold"], 5.4 if int((ang + 15.0) / 30.0) % 2 == 0 else 3.8)
        return pick(RAMPS["dl_void"], 3.0 + (self.tex(c, 3161) - 0.5) * 0.3)

    # ---------------------------------------------------------------- 光る所（武器と記念品）

    def glow_tone(self, c, base, salt):
        d = c.edge_dist()
        inner = min(d["left"], d["right"], d["top"], d["bottom"])
        return c.el.tags.get("base", base) + inner * 0.9 + (self.tex(c, salt) - 0.5) * 0.4

    def paint_dl_core(self, c):
        """中枢の光粒（あたたかい琥珀）。"""
        return glow_pick(CORE_GLOW, self.glow_tone(c, 3.0, 3171))

    def paint_dl_after(self, c):
        """残光（白とうすむらさき）。"""
        return glow_pick(AFTER_GLOW, self.glow_tone(c, 3.2, 3172))

    def paint_dl_dawn(self, c):
        """暁のばら色の光。"""
        return glow_pick(DAWN_GLOW, self.glow_tone(c, 3.0, 3173))

    def paint_dl_page(self, c):
        """書の頁（白糸を漉いたような白）：stack で横の面に紙の重なりの線。"""
        tags = c.el.tags
        d = c.edge_dist()
        edge = min(d["left"], d["right"], d["top"], d["bottom"])
        tone = tags.get("base", 5.2) + (self.tex(c, 3181) - 0.5) * 0.4 - (0.8 if edge == 0 and c.W > 2 and c.H > 2 else 0.0)
        if c.face.d in ("up", "down", "left", "right") and tags.get("stack"):
            tone = 4.0 + (0.6 if c.j % 2 else -0.4)
        return pick(RAMPS["dl_thread"], tone)

    def paint_dl_dots(self, c):
        """頁の上の、灯る点（線のない所は透明）：見開きの二頁で、十二の点の輪（片がわの頁に六つ）。"""
        if c.face.d not in ("front", "back"):
            return None
        side = c.el.tags.get("side", 1)
        cx = (c.W - 0.5) if side > 0 else -0.5
        cy = (c.H - 1) / 2.0
        R = min(c.H / 2.0 - 1.0, c.W - 1.2)
        for k in range(6):
            a = math.radians(-75 + 30 * k)
            px = cx - side * math.cos(a) * R
            py = cy + math.sin(a) * R
            if abs(c.i - px) < 0.6 and abs(c.j - py) < 0.6:
                return CORE_GLOW[3 + (k % 2)]
        return None


class DawnArmorPainter(DawnPaint, RyumonPaint, ArmorPainter):
    pass


class DawnWeaponPainter(DawnPaint, RyumonPaint, Painter):
    pass


# ================================================================ 動き

def flashes(times, length, big=1.8, small=1.0, width=0.22):
    """times の秒ごとに、ひととき大きく灯る。"""
    frames = {"0.0": [small] * 3}
    for t in sorted(times):
        a, b = max(0.0, t - width), min(length, t + width)
        if a > 0.0:
            frames["%.2f" % a] = [small] * 3
        frames["%.2f" % t] = [big] * 3
        if b < length:
            frames["%.2f" % b] = [small] * 3
    frames["%.2f" % length] = [small] * 3
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


def hold_lit(t_on, t_off, length, big=1.6, small=0.7, fade=0.18):
    """t_on 秒に灯り、t_off 秒まで灯ったまま、そのあと消える（大きさで見せる。消えている間は小さく）。"""
    frames = {"0.0": [small] * 3, "%.2f" % t_on: [small] * 3, "%.2f" % min(length, t_on + fade): [big] * 3,
              "%.2f" % t_off: [big] * 3, "%.2f" % min(length, t_off + fade): [small] * 3, "%.2f" % length: [small] * 3}
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


def pulse(length, beats, big=1.3, small=1.0, width=0.35):
    """beats の秒ごとに、ゆっくりふくらんで戻る。"""
    frames = {"0.0": [small] * 3}
    for t in beats:
        frames["%.2f" % max(0.0, t - width)] = [small] * 3
        frames["%.2f" % t] = [big] * 3
        frames["%.2f" % min(length, t + width)] = [small] * 3
    frames["%.2f" % length] = [small] * 3
    return {"scale": dict(sorted(frames.items(), key=lambda kv: float(kv[0])))}


# ================================================================ 武器（GeckoLib。Java 版の武器と同じ座標で組む）

LANTERN = (8.0, 6.6, 8.0)


def build_sword():
    """灯台剣：鍔が小さな灯台の灯室（暁の金の台・四本の柱・白殻の屋根と金の頂）。灯室の中で光粒の灯が脈を打ち、白い光の筋（前と
    うしろへのびる二枚の板）がぐるりとまわって、まわりを掃く。刃は白殻を鱗のように重ねた白い刃（左のふちが明るい）と、根もとの暁の
    金の二本の帯・細い切っ先。柄は藍を巻いた握りと、白糸の結び目の柄頭。振るうと、灯が大きく灯り、光の筋が速く二回まわる。"""
    w = Weapon(PREFIX + "_sword", 64, 64)
    lx, ly, lz = LANTERN
    w.bone("root", (8, 2, 8))
    w.bone("lamp", (lx, ly, lz), parent="root")
    w.bone("beam", (lx, ly, lz), parent="root")
    # 柄頭（白糸の結び目と、短い二本の端）と握り
    w.centered("root", "pommel_knot", (8, -3.4, 8), (2, 1, 2), "dl_thread", inflate=0.1, tags={"base": 4.8})
    for side in (-1, 1):
        w.centered("root", f"pommel_tail_{side}", (8 + side * 0.7, -4.4, 8), (1, 2, 1), "dl_thread", inflate=-0.22,
                   rot_deg=side * 18, axis="z", tags={"base": 4.4})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 7, 1), "dl_void", inflate=0.12, tags={"wrap": True, "base": 3.2})
    # 灯室：台（暁の金）・四本の柱・白殻の屋根と金の頂
    w.box("root", "gallery", (5.5, 4, 5.5), (5, 1, 5), "dl_gold", inflate=-0.15, tags={"base": 4.2, "notch": True})
    w.box("root", "gallery_shell", (6, 3.4, 6), (4, 1, 4), "dl_shell", inflate=-0.2, tags={"base": 4.2})
    for k, (x, z) in enumerate(((6.5, 6.5), (9.5, 6.5), (9.5, 9.5), (6.5, 9.5))):
        w.centered("root", f"post_{k}", (x, 6.6, z), (1, 3, 1), "dl_gold", inflate=-0.32, tags={"base": 4.6})
    w.box("root", "roof", (6, 8, 6), (4, 1, 4), "dl_shell", inflate=-0.05, tags={"base": 4.8, "trim": "dl_gold"})
    w.box("root", "roof_top", (7, 9, 7), (2, 1, 2), "dl_shell", inflate=-0.1, tags={"base": 5.2})
    # 灯（光粒）と、まわる光の筋
    w.centered("lamp", "lamp", (lx, ly, lz), (1, 1, 1), "dl_core", inflate=0.35, glow=True, tags={"base": 3.4})
    w.centered("lamp", "lamp_in", (lx, ly, lz), (1, 1, 1), "dl_core", inflate=-0.1, rot_deg=45, axis="y", glow=True,
               tags={"base": 4.6})
    for side in (-1, 1):
        w.centered("beam", f"beam_{side}", (lx, ly, lz + side * 2.6), (0, 1, 3), "dl_after", inflate=0.0, glow=True,
                   tags={"base": 3.6})
    # 刃：白殻の鱗の板・明るいふち・根もとの金の帯・切っ先
    w.box("root", "ricasso", (7, 10, 7.5), (2, 2, 1), "dl_gold", inflate=0.05, tags={"base": 4.4})
    w.box("root", "blade", (6.5, 11, 7.5), (3, 12, 1), "dl_shell", tags={"base": 4.6, "edge": "left", "scales": True})
    for k, y in enumerate((12.4, 13.6)):
        w.box("root", f"band_{k}", (6.4, y, 7.4), (3, 1, 1), "dl_gold", inflate=-0.3, tags={"base": 4.8 - 0.4 * k})
    w.box("root", "blade_up", (7, 23, 7.5), (2, 2, 1), "dl_shell", inflate=-0.04, tags={"base": 5.0})
    w.box("root", "tip", (7.5, 25, 7.5), (1, 2, 1), "dl_shell", inflate=-0.12, tags={"base": 5.6})
    idle = {"beam": spin("y", 3.0), "lamp": pulse(3.0, (0.75, 2.25), big=1.35)}
    use = {"beam": {"rotation": {"0.0": [0, 0, 0], "0.6": [0, 720, 0]}},
           "lamp": {"scale": {"0.0": [1, 1, 1], "0.08": [1.9, 1.9, 1.9], "0.35": [1, 1, 1], "0.6": [1, 1, 1]}}}
    return w, anim(w.name, 3.0, idle, 0.6, use)


DISC_C = (8.0, 14.5)
DISC_R = 2.35


def build_greatsword():
    """十二灯大剣：白殻を重ねた幅の広い刃（鱗の板・両の縁は刻みのある暁の金・角を落とした切っ先と金の頂）。刃の根もとに虚空の藍の
    円盤（前と裏。暁の金の細いふち）があり、十二の灯（光粒）が輪にならぶ。灯は時計まわりに、ひとつずつ灯っていき、十二がそろうと、
    まん中の光粒が大きく灯って、またしずかになる（十二の環の灯台）。鍔は暁の金の弧と白殻の台。振るうと、十二の灯がいっせいに灯る。"""
    w = Weapon(PREFIX + "_greatsword", 64, 64)
    cx, cy = DISC_C
    w.bone("root", (8, 2, 8))
    w.bone("core", (cx, cy, 8), parent="root")
    for k in range(12):
        a = math.radians(90 - 30 * k)
        x, y = cx + math.cos(a) * DISC_R, cy + math.sin(a) * DISC_R
        w.bone(f"lamp_{k}", (x, y, 8), parent="root")
    w.box("root", "pommel", (7, -5, 7), (2, 2, 2), "dl_gold", inflate=-0.1, tags={"base": 4.2, "notch": True})
    w.centered("root", "pommel_mote", (8, -5.6, 8), (1, 1, 1), "dl_core", inflate=-0.12, glow=True, tags={"base": 3.0})
    w.box("root", "grip", (7.5, -3, 7.5), (1, 10, 1), "dl_void", inflate=0.12, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring", (7, 2, 7), (2, 1, 2), "dl_gold", inflate=-0.2, tags={"base": 4.6})
    # 鍔：白殻の台と、暁の金の二つの弧
    w.box("root", "guard", (3.5, 7, 6.5), (9, 2, 3), "dl_shell", inflate=-0.05, tags={"base": 4.6, "trim": "dl_gold"})
    for side in (-1, 1):
        w.centered("root", f"guard_arc_{side}", (8 + side * 4.4, 9.2, 8), (1, 3, 1), "dl_gold", inflate=-0.12, rot_deg=-side * 26,
                   axis="z", tags={"base": 4.8, "notch": True})
    # 刃：白殻の鱗の板と、暁の金の縁・切っ先
    w.box("root", "slab", (5, 9, 7.5), (6, 19, 1), "dl_shell", tags={"base": 4.6, "scales": True})
    for side, x in (("l", 4), ("r", 11)):
        w.box("root", f"rail_{side}", (x, 9, 7.25), (1, 19, 1), "dl_gold", inflate=0.3, tags={"base": 4.2, "notch": True})
    for k, (x0, wd, inf) in enumerate(((5.5, 5, 0.0), (6.5, 3, -0.03))):
        w.box("root", f"point_{k}", (x0, 28 + k, 7.5), (wd, 1, 1), "dl_shell", inflate=inf, tags={"base": 5.0 + 0.3 * k})
    w.box("root", "apex", (7.5, 30, 7.5), (1, 1, 1), "dl_gold", inflate=-0.1, tags={"base": 5.2})
    # 藍の円盤（前と裏）：八角の二枚と、暁の金の細いふち
    for face, z in (("f", 6.9), ("b", 9.1)):
        w.centered("root", f"disc_{face}", (cx, cy, z), (5, 5, 1), "dl_void", inflate=0.15, tags={"base": 2.8})
        w.centered("root", f"disc_{face}_b", (cx, cy, z), (5, 5, 1), "dl_void", inflate=0.15, rot_deg=45, axis="z",
                   tags={"base": 2.8})
        w.centered("root", f"disc_rim_{face}", (cx, cy, z + (0.12 if face == "f" else -0.12)), (6, 6, 1), "dl_gold",
                   inflate=0.05, rot_deg=22.5, axis="z", tags={"base": 4.4})
    # 十二の灯と、まん中の光粒
    for k in range(12):
        a = math.radians(90 - 30 * k)
        x, y = cx + math.cos(a) * DISC_R, cy + math.sin(a) * DISC_R
        for face, z in (("f", 6.25), ("b", 9.75)):
            w.centered(f"lamp_{k}", f"lamp_{k}_{face}", (x, y, z), (1, 1, 1), "dl_core", inflate=-0.24, glow=True,
                       tags={"base": 3.2})
    for face, z in (("f", 6.2), ("b", 9.8)):
        w.centered("core", f"core_{face}", (cx, cy, z), (1, 1, 1), "dl_core", inflate=0.05, rot_deg=45, axis="z", glow=True,
                   tags={"base": 3.8})
    length = 8.0
    idle = {"core": hold_lit(4.6, 6.0, length, big=1.9, small=1.0, fade=0.3)}
    for k in range(12):
        idle[f"lamp_{k}"] = hold_lit(0.6 + 0.33 * k, 6.0, length, big=1.6, small=0.55)
    use = {"core": {"scale": {"0.0": [1, 1, 1], "0.15": [2.0, 2.0, 2.0], "0.7": [1, 1, 1]}}}
    for k in range(12):
        use[f"lamp_{k}"] = {"scale": {"0.0": [0.55, 0.55, 0.55], "0.1": [1.8, 1.8, 1.8], "0.5": [1.4, 1.4, 1.4], "0.7": [0.55, 0.55, 0.55]}}
    return w, anim(w.name, length, idle, 0.7, use)


RING_SEGS = 10


def build_grimoire():
    """結び書（杖から魔導書）：白殻の表紙（暁の金の角と背）を、ほどけた白糸で十字に結んだ書（表紙の外がわの十字と、背の結び目）。
    白い頁には、灯る十二の点の輪（見開きで一つの輪）。本の上に、ほどけた白糸の輪（十の糸の切れはし）が浮かび、ゆるんで大きくなっては、
    しまって結ばれ、まん中の光粒を包む（結ばれるたびに光粒が灯る）。輪からほどけた二本の端が垂れて揺れる。めくれる頁。本のまん中と
    向きは灼鋼の魔導書と同じ。"""
    w = Weapon(PREFIX + "_staff", 64, 64)
    cx, cy, cz = GRIMOIRE_C
    w.bone("book", GRIMOIRE_C)
    w.bone("page", (8.0, 8.5, 6.92), parent="book")
    hx, hy, hz = cx, cy + 9.0, cz - 0.6
    w.bone("float", (hx, hy, hz))
    w.bone("ring", (hx, hy, hz), parent="float")
    w.bone("mote", (hx, hy, hz), parent="float")
    w.bone("end_l", (hx - 1.0, hy - 3.0, hz), parent="float")
    w.bone("end_r", (hx + 1.0, hy - 3.0, hz), parent="float")
    # 表紙（裏が +z）と背・暁の金の角
    w.box("book", "cover_l", (2, 4, 8), (6, 9, 1), "dl_shell", tags={"base": 4.6, "trim": "dl_gold", "scales": True})
    w.box("book", "cover_r", (8, 4, 8), (6, 9, 1), "dl_shell", inflate=-0.02, tags={"base": 4.6, "trim": "dl_gold", "scales": True})
    w.box("book", "spine", (7.5, 4, 8.5), (1, 9, 1), "dl_gold", inflate=0.05, tags={"base": 4.2, "notch": True})
    for k, (x, y) in enumerate(((2, 4), (13, 4), (2, 12), (13, 12))):
        w.box("book", f"corner_{k}", (x, y, 7.8), (1, 1, 2), "dl_gold", inflate=0.06, tags={"base": 4.8})
    # 表紙の外がわの十字の白糸（左右の表紙それぞれに二本）と、背の結び目
    for k, (x0, rz) in enumerate(((5.0, 52), (5.0, -52), (11.0, 52), (11.0, -52))):
        w.centered("book", f"cord_{k}", (x0, 8.5, 9.15), (1, 10, 1), "dl_thread", inflate=-0.3, rot_deg=rz, axis="z",
                   tags={"base": 4.8})
    w.centered("book", "knot", (8, 8.5, 9.45), (2, 2, 1), "dl_thread", inflate=0.0, rot_deg=45, axis="z", tags={"base": 5.0})
    # 頁と、灯る十二の点の輪
    w.box("book", "pages_l", (3, 4.5, 7), (5, 8, 1), "dl_page", tags={"stack": True})
    w.box("book", "pages_r", (8, 4.5, 7), (5, 8, 1), "dl_page", inflate=-0.02, tags={"stack": True})
    w.box("book", "dots_l", (3, 4.5, 6.85), (5, 8, 0), "dl_dots", glow=True, tags={"side": 1})
    w.box("book", "dots_r", (8, 4.5, 6.85), (5, 8, 0), "dl_dots", glow=True, tags={"side": -1})
    w.box("page", "turning", (8, 4.5, 6.92), (5, 8, 0), "dl_page", tags={"base": 5.4})
    # 白糸の輪（前を向く輪。糸の切れはしを輪にならべる）と、まん中の光粒
    radius = 3.0
    for k in range(RING_SEGS):
        a = math.radians(360.0 / RING_SEGS * k)
        x, y = hx + math.cos(a) * radius, hy + math.sin(a) * radius
        w.centered("ring", f"seg_{k}", (x, y, hz), (2, 1, 1), "dl_thread", inflate=-0.22, rot_deg=math.degrees(a) + 90,
                   axis="z", tags={"base": 4.8 + (0.3 if k % 2 else 0.0)})
    w.centered("mote", "mote", (hx, hy, hz), (1, 1, 1), "dl_core", inflate=0.4, glow=True, tags={"base": 3.4})
    w.centered("mote", "mote_in", (hx, hy, hz), (1, 1, 1), "dl_core", inflate=0.0, rot_deg=45, axis="z", glow=True,
               tags={"base": 4.6})
    for side, bone in ((-1, "end_l"), (1, "end_r")):
        w.centered(bone, f"{bone}_a", (hx + side * 1.0, hy - 3.6, hz), (1, 2, 1), "dl_thread", inflate=-0.26, tags={"base": 4.6})
        w.centered(bone, f"{bone}_b", (hx + side * 1.3, hy - 5.2, hz), (1, 2, 1), "dl_thread", inflate=-0.3, rot_deg=side * 14,
                   axis="z", tags={"base": 4.2})
    bob = {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.6, 0], "3.0": [0, 0, 0], "4.5": [0, 0.6, 0], "6.0": [0, 0, 0]}}
    turn = {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0], "1.9": [0, 180, 0],
                         "4.0": {"pre": [0, 180, 0], "post": [0, 0, 0]}, "4.9": [0, 180, 0], "6.0": [0, 180, 0]}}
    # 輪：ゆるむ（大きく）→ 結ばれる（しまる）をくり返し、ゆっくりまわる
    knot = {"scale": {"0.0": [1.2, 1.2, 1.0], "1.2": [1.2, 1.2, 1.0], "1.8": [0.8, 0.8, 1.0], "2.6": [0.8, 0.8, 1.0],
                      "3.4": [1.2, 1.2, 1.0], "4.2": [1.2, 1.2, 1.0], "4.8": [0.8, 0.8, 1.0], "5.4": [0.8, 0.8, 1.0],
                      "6.0": [1.2, 1.2, 1.0]},
            "rotation": {"0.0": [0, 0, 0], "6.0": [0, 0, -120]}}
    idle = {"book": bob, "page": turn,
            "float": {"position": {"0.0": [0, 0, 0], "1.5": [0, 0.8, 0], "3.0": [0, 0, 0], "4.5": [0, 0.8, 0], "6.0": [0, 0, 0]}},
            "ring": knot, "mote": pulse(6.0, (2.1, 5.1), big=1.5, width=0.5),
            "end_l": sway(10.0, 3.0, 6.0, phase=0.0), "end_r": sway(10.0, 3.0, 6.0, phase=1.5)}
    use = {
        "page": {"rotation": {"0.0": [0, 0, 0], "0.3": [0, 180, 0], "0.31": [0, 0, 0], "0.6": [0, 180, 0]}},
        "book": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.0, 0], "0.7": [0, 0, 0]}},
        "float": {"position": {"0.0": [0, 0, 0], "0.2": [0, 1.4, 0], "0.7": [0, 0, 0]}},
        "ring": {"scale": {"0.0": [1.2, 1.2, 1.0], "0.15": [0.7, 0.7, 1.0], "0.45": [0.7, 0.7, 1.0], "0.7": [1.2, 1.2, 1.0]},
                 "rotation": {"0.0": [0, 0, 0], "0.7": [0, 0, -360]}},
        "mote": {"scale": {"0.0": [1, 1, 1], "0.2": [1.9, 1.9, 1.9], "0.5": [1, 1, 1], "0.7": [1, 1, 1]}},
    }
    return w, anim(w.name, 6.0, idle, 0.7, use)


SUN_C = (8.0, 20.4, 8.6)


def build_bell_staff():
    """日の出杖：白殻の柄（暁の金の石突きと節・藍を巻いた握り・白殻の節の段）。先に暁の金の地平の弧（下にふくらむ弧）。弧のうしろ
    から、光の玉（日）が昇っては沈み、高く昇ると、うしろに五本の光の筋がひらく。弧の下に小さな金の鈴。振るうと、日がいちど高く
    昇って大きく灯り、光の筋がひらき、鈴が大きく揺れる。"""
    w = Weapon(PREFIX + "_bell_staff", 64, 64)
    sx, sy, sz = SUN_C
    w.bone("root", (8, 2, 8))
    w.bone("sun", (sx, sy, sz), parent="root")
    w.bone("rays", (sx, sy, sz + 0.4), parent="sun")
    w.bone("bell", (8, 17.0, 8), parent="root")
    w.box("root", "foot", (7, -8, 7), (2, 2, 2), "dl_gold", inflate=-0.3, tags={"base": 4.4})
    w.box("root", "shaft", (7.5, -6, 7.5), (1, 23, 1), "dl_shell", inflate=-0.02, tags={"base": 4.6})
    for k, y in enumerate((-2.0, 9.0, 13.0)):
        w.box("root", f"node_{k}", (7, y, 7), (2, 1, 2), "dl_gold", inflate=-0.28, tags={"base": 4.6})
    w.box("root", "grip", (7, 0, 7), (2, 6, 2), "dl_void", inflate=-0.3, tags={"wrap": True, "base": 3.2})
    for k in range(3):
        w.box("root", f"segment_{k}", (7, 10 + k, 7), (2, 1, 2), "dl_shell", inflate=-0.35 + 0.05 * k, tags={"base": 4.8 - 0.2 * k})
    w.box("root", "collar", (7, 16.4, 7), (2, 1, 2), "dl_gold", inflate=-0.2, tags={"base": 4.6, "notch": True})
    # 地平の弧（下にふくらむ弧。九つの金の板）
    for k in range(9):
        a = math.radians(200 + 140.0 / 8 * k)
        x, y = 8 + math.cos(a) * 4.0, 21.2 + math.sin(a) * 3.0
        w.centered("root", f"arc_{k}", (x, y, 8), (2, 1, 1), "dl_gold", inflate=-0.12, rot_deg=math.degrees(a) + 90, axis="z",
                   tags={"base": 4.6 if k % 2 else 4.2})
    w.centered("root", "arc_seat", (8, 18.2, 8), (2, 1, 2), "dl_gold", inflate=-0.1, tags={"base": 4.4})
    # 日（光の玉）と、うしろの光の筋
    w.centered("sun", "sun_a", (sx, sy, sz), (2, 2, 2), "dl_core", inflate=0.1, rot_deg=45, axis="y", glow=True, tags={"base": 3.4})
    w.centered("sun", "sun_b", (sx, sy, sz), (2, 2, 2), "dl_core", inflate=0.1, rot_deg=45, axis="x", glow=True, tags={"base": 3.8})
    for k in range(5):
        ang = -60 + 30 * k
        a = math.radians(90 + ang)
        x, y = sx + math.cos(a) * 2.8, sy + math.sin(a) * 2.8
        w.centered("rays", f"ray_{k}", (x, y, sz + 0.6), (1, 3, 0), "dl_dawn", inflate=-0.05, rot_deg=ang, axis="z", glow=True,
                   tags={"base": 3.2})
    # 鈴
    w.centered("bell", "bell_hang", (8, 17.0, 8), (1, 1, 1), "dl_gold", inflate=-0.35, tags={"base": 4.6})
    w.centered("bell", "bell_body", (8, 16.3, 8), (1, 1, 1), "dl_gold", inflate=0.12, tags={"base": 4.8})
    w.centered("bell", "bell_lip", (8, 15.6, 8), (2, 1, 2), "dl_gold", inflate=-0.3, tags={"base": 4.4})
    length = 6.0
    rise = {"position": {"0.0": [0, -2.2, 0], "1.0": [0, -2.2, 0], "2.6": [0, 1.6, 0], "4.0": [0, 1.6, 0], "5.4": [0, -2.2, 0],
                         "6.0": [0, -2.2, 0]}}
    rays = {"scale": {"0.0": [0.2, 0.2, 1], "2.2": [0.2, 0.2, 1], "2.8": [1, 1, 1], "4.0": [1, 1, 1], "4.6": [0.2, 0.2, 1],
                      "6.0": [0.2, 0.2, 1]}}
    idle = {"sun": rise, "rays": rays, "bell": sway(8.0, 3.0, length, phase=0.5)}
    use = {"sun": {"position": {"0.0": [0, -2.2, 0], "0.25": [0, 2.4, 0], "0.6": [0, 2.0, 0], "0.9": [0, -2.2, 0]},
                   "scale": {"0.0": [1, 1, 1], "0.25": [1.5, 1.5, 1.5], "0.9": [1, 1, 1]}},
           "rays": {"scale": {"0.0": [0.2, 0.2, 1], "0.25": [1.3, 1.3, 1], "0.7": [1, 1, 1], "0.9": [0.2, 0.2, 1]}},
           "bell": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, -24], "0.3": [0, 0, 18], "0.5": [0, 0, -6], "0.9": [0, 0, 0]}}}
    return w, anim(w.name, length, idle, 0.9, use)


BOW_SEGS = ((5, 5, 8.2), (10, 5, 9.0), (15, 4, 10.0))


def build_bow():
    """弧弓：白殻の細い腕（三つの節が、外へ少しずつ反る。節の上のふちに暁の金）。腕の内がわのふちに、夜明けの光の粒がならび、腕の
    先から握りへ、順に灯る。腕の先に暁の金の結び目と、揺れる白糸の房（三本）。藍を巻いた握りと暁の金の輪・小さな光粒の矢受け。弦は
    白糸（x 10.75〜11.0。ほかの弓と同じ所）。振るうと、腕がしなり、光の粒がいっせいに灯って、房が大きく揺れる。"""
    w = Weapon(PREFIX + "_bow", 64, 64)
    w.bone("root", (8, 2.5, 8))
    w.bone("upper", (8.5, 5, 8), parent="root")
    w.bone("lower", (8.5, 0, 8), parent="root")
    w.bone("tassel_u", (10.4, 20.4, 8), parent="upper")
    w.bone("tassel_l", (10.4, -15.4, 8), parent="lower")
    w.box("root", "grip", (7, 0, 7), (2, 5, 2), "dl_void", inflate=-0.1, tags={"wrap": True, "base": 3.2})
    w.box("root", "grip_ring_t", (7, 4.6, 7), (2, 1, 2), "dl_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "grip_ring_b", (7, -0.6, 7), (2, 1, 2), "dl_gold", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "rest", (9, 2, 7.5), (1, 1, 1), "dl_core", inflate=-0.1, glow=True)
    for k, (y0, h, x) in enumerate(BOW_SEGS):
        for bone, yy, sign in (("upper", y0, 1), ("lower", 5 - y0 - h, -1)):
            w.box(bone, f"limb_{k}", (x - 0.5, yy, 7.5), (1, h, 1), "dl_shell", inflate=0.12 - 0.02 * k,
                  tags={"base": 4.6 + 0.2 * k, "edge": "left"})
            w.box(bone, f"limb_lip_{k}", (x - 0.5, yy + (h - 1 if sign > 0 else 0), 7.5), (1, 1, 1), "dl_gold", inflate=0.18,
                  tags={"base": 4.6})
            for s in range(2):
                yy2 = yy + (h - 1.0) * (0.3 + 0.4 * s)
                name = f"{bone}_glow_{k}_{s}"
                w.bone(name, (x + 0.7, yy2 + 0.5, 8), parent=bone)
                w.centered(name, name, (x + 0.7, yy2 + 0.5, 8), (1, 1, 1), "dl_dawn", inflate=-0.26, glow=True, tags={"base": 3.2})
    for bone, y, sign in (("tassel_u", 20.4, 1), ("tassel_l", -15.4, -1)):
        w.centered(bone, f"{bone}_knot", (10.4, y, 8), (2, 1, 2), "dl_gold", inflate=-0.15, tags={"base": 4.8})
        for t in range(3):
            w.centered(bone, f"{bone}_strand_{t}", (9.6 + 0.6 * t, y - sign * 1.6, 8), (1, 3, 1), "dl_thread", inflate=-0.32,
                       rot_deg=(t - 1) * 12, axis="z", tags={"base": 4.8 - 0.2 * t})
    w.box("root", "string", (10.375, -15.4, 7.5), (1, 36, 1), "dl_thread", inflate=-0.38, tags={"base": 5.4})
    # 光の粒は、腕の先（節 2）から握り（節 0）へ順に灯る
    order = [(2, 1), (2, 0), (1, 1), (1, 0), (0, 1), (0, 0)]
    idle = {"upper": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 1.0], "4.0": [0, 0, 0]}},
            "lower": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -1.0], "4.0": [0, 0, 0]}},
            "tassel_u": sway(9.0, 2.0, 4.0, phase=0.0), "tassel_l": sway(9.0, 2.0, 4.0, phase=1.0)}
    for n, (k, s) in enumerate(order):
        for b in ("upper", "lower"):
            idle[f"{b}_glow_{k}_{s}"] = flashes([0.5 + 0.2 * n, 2.5 + 0.2 * n], 4.0, big=1.9)
    use = {"upper": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, -7], "0.5": [0, 0, 0]}},
           "lower": {"rotation": {"0.0": [0, 0, 0], "0.12": [0, 0, 7], "0.5": [0, 0, 0]}},
           "tassel_u": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, 26], "0.3": [0, 0, -14], "0.5": [0, 0, 0]}},
           "tassel_l": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, -26], "0.3": [0, 0, 14], "0.5": [0, 0, 0]}}}
    for k, s in order:
        for b in ("upper", "lower"):
            use[f"{b}_glow_{k}_{s}"] = {"scale": {"0.0": [1, 1, 1], "0.08": [2.2, 2.2, 2.2], "0.35": [1, 1, 1], "0.5": [1, 1, 1]}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


HELIX = 9


def build_daggers():
    """面刃：鍔に零の面のかけら（白い面と、ひとすじの目のすき間・面のまわりの暁の金の細い枠）。目のすき間の奥に琥珀の光があり、かすかに
    またたいて、振るうと大きく灯る。刃は細い白殻の刃（左のふちが明るい・細い切っ先）に、白糸がらせんに巻きつき、ゆっくりめぐる。柄は藍を
    巻いた握りと、白糸の結び目の柄頭。振るうと、らせんがしまり、目の光が灯る。"""
    w = Weapon(PREFIX + "_daggers", 64, 64)
    w.bone("root", (8, 1.5, 8))
    w.bone("helix", (8, 10, 8), parent="root")
    w.bone("eye", (8, 5.2, 6.8), parent="root")
    w.centered("root", "pommel_knot", (8, -2.4, 8), (1, 1, 1), "dl_thread", inflate=0.22, rot_deg=45, axis="y", tags={"base": 5.0})
    w.box("root", "grip", (7.5, -1.6, 7.5), (1, 5, 1), "dl_void", inflate=0.15, tags={"wrap": True, "base": 3.0})
    w.box("root", "grip_cap", (7, 3.4, 7), (2, 1, 2), "dl_gold", inflate=-0.1, tags={"base": 4.4})
    # 鍔：零の面（前と裏の二つの白い面・目のすき間と、奥の琥珀の光・あいだの暁の金の細い枠）
    w.centered("root", "mask_frame", (8, 5.4, 8.0), (5, 4, 1), "dl_gold", inflate=-0.15, tags={"base": 4.2})
    for face, z, dz in (("f", 7.35, -0.47), ("b", 8.65, 0.47)):
        w.centered("root", f"mask_{face}", (8, 5.4, z), (4, 3, 1), "dl_mask", inflate=-0.1, tags={"base": 5.0})
        w.centered("root", f"mask_chin_{face}", (8, 3.95, z), (2, 1, 1), "dl_mask", inflate=-0.12, tags={"base": 4.6})
        w.centered("root", f"mask_brow_{face}", (8, 6.95, z), (2, 1, 1), "dl_mask", inflate=-0.15, tags={"base": 5.2})
        w.centered("root", f"slit_{face}", (8, 5.5, z + dz - 0.05 * (1 if dz < 0 else -1)), (3, 1, 0), "dl_ink", tags={"base": 0.8})
        w.centered("eye", f"eye_{face}", (8, 5.5, z + dz + (-0.04 if dz < 0 else 0.04)), (2, 1, 0), "dl_core", inflate=-0.1,
                   glow=True, tags={"base": 3.6})
    # 刃：細い白殻の刃と、らせんの白糸
    w.box("root", "blade", (7.5, 7, 7.5), (1, 10, 1), "dl_shell", inflate=0.12, tags={"base": 4.8, "edge": "left"})
    w.box("root", "blade_tip", (7.5, 17, 7.5), (1, 2, 1), "dl_shell", inflate=-0.1, tags={"base": 5.4})
    for k in range(HELIX):
        a = math.radians(k * 80.0)
        y = 7.6 + k * 1.05
        w.centered("helix", f"helix_{k}", (8 + math.cos(a) * 0.95, y, 8 + math.sin(a) * 0.95), (1, 1, 1), "dl_thread",
                   inflate=-0.28, tags={"base": 4.8 + (0.4 if k % 2 else 0.0)})
    idle = {"helix": spin("y", 4.0, sign=-1), "eye": flashes([0.9, 1.3, 3.1], 4.0, big=1.6, small=0.8, width=0.15)}
    use = {"helix": {"scale": {"0.0": [1, 1, 1], "0.1": [0.7, 1.0, 0.7], "0.4": [1, 1, 1], "0.5": [1, 1, 1]},
                     "rotation": {"0.0": [0, 0, 0], "0.5": [0, -180, 0]}},
           "eye": {"scale": {"0.0": [0.8, 0.8, 0.8], "0.08": [2.0, 1.6, 1.6], "0.35": [1.2, 1.2, 1.2], "0.5": [0.8, 0.8, 0.8]}}}
    return w, anim(w.name, 4.0, idle, 0.5, use)


def build_gauntlets():
    """結び拳（腕の座標。Java 版の籠手と同じ。両手にはめる）：白殻の板を重ねた甲と掌・親指・刻みのある暁の金の拳の帯と節の板・
    暁のばら色の手首の布と白糸の巻き。手の甲で、白糸が大きな結び目（まん中の玉と、左右の二つの輪）をつくり、ほどけた二本の端が
    手首の方へ垂れて揺れる。結び目の中の光粒が、ゆっくり脈を打ち、打つたびに大きく灯る。"""
    w = Weapon(PREFIX + "_gauntlets", 64, 64)
    w.bone("root", (8, 6, 8))
    w.bone("knot", (8, 7.6, 4.7), parent="root")
    w.bone("end_l", (7.2, 6.6, 4.6), parent="root")
    w.bone("end_r", (8.8, 6.6, 4.6), parent="root")
    w.box("root", "cuff", (5.5, 4, 5.5), (5, 2, 5), "dl_rose", inflate=0.25, tags={"base": 3.6})
    w.box("root", "cuff_wrap", (5.5, 4.6, 5.5), (5, 1, 5), "dl_thread", inflate=0.32, tags={"base": 4.6})
    w.box("root", "mitt", (5.5, 6, 5.5), (5, 4, 5), "dl_shell", inflate=0.05, tags={"base": 4.6, "scales": True})
    w.box("root", "palm", (5.5, 6.2, 10.0), (5, 3, 1), "dl_shell", inflate=0.08, tags={"base": 4.2})
    w.box("root", "thumb", (10.5, 7, 6.5), (1, 3, 2), "dl_shell", inflate=-0.05, tags={"base": 4.6})
    w.box("root", "knuckle_band", (5.5, 9.0, 5.5), (5, 1, 5), "dl_gold", inflate=0.12, tags={"base": 4.2})
    w.box("root", "knuckles", (5.5, 9.4, 5.5), (5, 2, 5), "dl_gold", inflate=0.2, tags={"base": 4.6, "notch": True})
    # 結び目：まん中の玉・左右の輪（ななめの白糸）・中の光粒
    w.centered("knot", "knot_core", (8, 7.6, 4.85), (2, 2, 1), "dl_thread", inflate=-0.05, rot_deg=45, axis="z", tags={"base": 5.0})
    for side in (-1, 1):
        w.centered("knot", f"loop_{side}", (8 + side * 1.6, 8.1, 4.95), (2, 1, 1), "dl_thread", inflate=-0.1, rot_deg=-side * 24,
                   axis="z", tags={"base": 4.6})
        w.centered("knot", f"loop_tip_{side}", (8 + side * 2.4, 7.5, 4.95), (1, 1, 1), "dl_thread", inflate=-0.15,
                   tags={"base": 4.4})
    w.centered("knot", "mote", (8, 7.6, 4.45), (1, 1, 1), "dl_core", inflate=-0.12, glow=True, tags={"base": 3.4})
    for side, bone in ((-1, "end_l"), (1, "end_r")):
        x = 8 + side * 0.8
        w.centered(bone, f"{bone}_a", (x, 6.0, 4.75), (1, 2, 1), "dl_thread", inflate=-0.26, rot_deg=side * 10, axis="z",
                   tags={"base": 4.8})
        w.centered(bone, f"{bone}_b", (x + side * 0.3, 4.6, 4.7), (1, 2, 1), "dl_thread", inflate=-0.3, rot_deg=side * 18, axis="z",
                   tags={"base": 4.4})
    idle = {"knot": pulse(2.4, (0.6, 1.8), big=1.12), "end_l": sway(8.0, 2.4, 2.4, phase=0.0),
            "end_r": sway(8.0, 2.4, 2.4, phase=0.6)}
    use = {"knot": {"scale": {"0.0": [1, 1, 1], "0.06": [1.3, 1.3, 1.3], "0.3": [1, 1, 1], "0.5": [1, 1, 1]}},
           "end_l": {"rotation": {"0.0": [0, 0, 0], "0.08": [0, 0, -22], "0.3": [0, 0, 12], "0.5": [0, 0, 0]}},
           "end_r": {"rotation": {"0.0": [0, 0, 0], "0.08": [0, 0, 22], "0.3": [0, 0, -12], "0.5": [0, 0, 0]}}}
    return w, anim(w.name, 2.4, idle, 0.5, use)


WEAPONS = (
    (build_sword, "sword", lambda: java_display("sword"), "暁光の灯台剣（ナイト）",
     "白殻の鱗の刃と、鍔の灯台の灯室\n灯室の中で脈打つ光粒と、まわって掃く白い光の筋"),
    (build_greatsword, "greatsword", lambda: java_display("greatsword"), "暁光の十二灯大剣（ナイト）",
     "白殻の幅の広い刃と、暁の金の縁\n藍の円盤の十二の灯が、ひとつずつ灯ってゆく"),
    (build_grimoire, "staff", grimoire_display, "暁光の結び書（ウィザード）",
     "白糸で十字に結んだ白殻の表紙と、頁の十二の点\n上でほどけた白糸の輪が結ばれ、光粒を包む"),
    (build_bell_staff, "bell_staff", lambda: java_display("bell_staff"), "暁光の日の出杖（ヒーラー）",
     "白殻の柄と、暁の金の地平の弧\n弧のうしろから昇っては沈む日と、ひらく光の筋・小さな鈴"),
    (build_bow, "bow", lambda: java_display("bow"), "暁光の弧弓（アーチャー）",
     "白殻の細い腕と、内がわの夜明けの光の粒\n先から握りへ順に灯る光・揺れる白糸の房と白糸の弦"),
    (build_daggers, "daggers", lambda: java_display("daggers"), "暁光の面刃（ローグ）",
     "鍔の零の面と、目のすき間にまたたく光\n細い白殻の刃にめぐる、らせんの白糸"),
    (build_gauntlets, "gauntlets", lambda: java_display("gauntlets"), "暁光の結び拳（モンク）",
     "白殻の板の甲と、暁の金の拳\n手の甲の白糸の大きな結び目と、揺れる二本の端（両手にはめる）"),
)


def run_geo_weapons(repo, out, icon_fn, items, hold_path):
    rows = []
    hold = []
    for build, kind, disp, label, note in items:
        w, animations = build()
        tex = export_geo_weapon(repo, w, animations, icon_fn(w.name), disp(), DawnWeaponPainter, credit=CREDIT)
        rows.append({"label": label, "rarity": "", "note": note, "model": w.g, "tex": tex, "icon": icon_fn(w.name)})
        tp, fp = hold_views(w.g, tex, disp())
        hold.append((label, tp, fp))
    weapons_hold_sheet(hold_path, hold)
    return rows


# ================================================================ 防具（コモン：光らない・動かない）

def build_knight():
    g = fga.new_armor(PREFIX + "_knight")
    # 白殻兜：白殻を鱗のように重ねた兜・目のすき間・頬当て・額の暁の金の帯・頭の上の白殻の扇の飾り（三枚）
    g.cube(H, "helm", (-4, 24, -4), (8, 8, 8), "dl_shell", inflate=1.0, tags={"base": 4.6, "scales": True})
    g.cube(H, "visor", (-3.5, 26.2, -5.35), (7, 2, 1), "dl_ink", tags={"base": 1.6})
    g.cube(H, "brow_band", (-4.5, 28.4, -5.4), (9, 1, 1), "dl_gold", inflate=0.05, tags={"base": 4.6, "notch": True})
    pair(g, H, H, "cheek", (-5.2, 24.0, -4.6), (1, 4, 5), "dl_shell", tags={"base": 4.4, "trim": "dl_gold"})
    for k, rz in enumerate((-24, 0, 24)):
        g.cube(H, f"fan_{k}", (-1.0, 32.6, -1.5), (2, 4, 3), "dl_shell", inflate=-0.1, rot=(0, 0, rz), pivot=(0, 32.6, 0),
               tags={"base": 4.8 + 0.2 * (k == 1), "trim_top": "dl_gold"})
    # 白殻胸甲：鱗の板・胸の十二の点の紋（藍の円盤）・首の暁の金のふち・藍の下衣のすそ・肩の重ね板
    g.cube(B, "plate", (-4, 12, -2), (8, 12, 4), "dl_shell", inflate=1.0, tags={"base": 4.6, "scales": True, "trim": "dl_gold"})
    g.cube(B, "emblem", (-3.0, 14.5, -3.4), (6, 6, 1), "dl_emblem", tags={"base": 3.0})
    g.cube(B, "emblem_rim", (-3.5, 14.0, -3.2), (7, 7, 1), "dl_gold", inflate=-0.05, tags={"base": 4.4})
    g.cube(B, "neck_rim", (-4.5, 23.4, -3.5), (9, 1, 7), "dl_gold", inflate=-0.1, tags={"base": 4.2, "notch": True})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "dl_shell", inflate=-0.2, tags={"base": 4.0, "rim": "dl_gold"})
    g.cube(B, "tasset", (-3.5, 5.5, -3.4), (7, 6, 1), "dl_void", tags={"base": 3.0, "trim": "dl_gold"})
    g.cube(B, "tasset_back", (-3.5, 5.5, 2.4), (7, 6, 1), "dl_void", tags={"base": 2.8, "trim": "dl_gold"})
    pair(g, RA, LA, "arm", (-8, 12, -2), (4, 12, 4), "dl_void", inflate=0.55, tags={"base": 3.0})
    pair(g, RA, LA, "upper", (-9, 16.2, -3), (6, 4, 6), "dl_shell", inflate=-0.3, tags={"base": 4.4, "scales": True})
    pair(g, RA, LA, "vambrace", (-9, 11.6, -3), (6, 4, 6), "dl_shell", inflate=-0.3, tags={"base": 4.6, "trim": "dl_gold"})
    pair(g, RA, LA, "pauldron_0", (-9.8, 21.6, -3.0), (6, 2, 6), "dl_shell", rot=(0, 0, -12), pivot=(-5, 23, 0),
         tags={"base": 4.8, "trim": "dl_gold"})
    pair(g, RA, LA, "pauldron_1", (-10.0, 19.8, -2.6), (4, 2, 5), "dl_shell", rot=(0, 0, -24), pivot=(-5, 23, 0),
         tags={"base": 4.4, "trim": "dl_gold"})
    # 白殻脚甲：鱗の板と、膝の暁の金の当て
    pair(g, RL, LL, "leg", (-3.9, 4, -2), (4, 8, 4), "dl_shell", inflate=0.6, tags={"base": 4.6, "scales": True})
    pair(g, RL, LL, "knee", (-3.4, 6.0, -3.1), (3, 2, 1), "dl_gold", tags={"base": 4.6})
    # 白殻鉄靴：白殻と、暁の金のふちとつま先
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 4, 4), "dl_shell", inflate=0.8, tags={"base": 4.5, "trim_top": "dl_gold"})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "dl_ink", inflate=-0.05, tags={"base": 2.6})
    pair(g, RB, LB, "toe", (-3.4, -0.6, -3.7), (3, 2, 1), "dl_gold", inflate=0.05, tags={"base": 4.4})
    return g


def build_wizard():
    g = fga.new_armor(PREFIX + "_wizard")
    # 宵帽：虚空の藍の長い帽子（うしろへ折れる先）・暁の金の帯・先の白殻の三日月の飾り
    g.cube(H, "cap", (-4, 30, -4), (8, 3, 8), "dl_void", inflate=0.9, tags={"base": 3.2, "stars": True})
    g.cube(H, "cap_mid", (-3, 33.6, -2.5), (6, 3, 6), "dl_void", inflate=0.5, rot=(-12, 0, 0), pivot=(0, 33.6, 0),
           tags={"base": 3.4, "stars": True})
    g.cube(H, "cap_tip", (-2, 36.2, 0.0), (4, 3, 4), "dl_void", inflate=0.2, rot=(-34, 0, 0), pivot=(0, 36.2, 2.0),
           tags={"base": 3.6})
    g.cube(H, "band", (-4.5, 30, -4.5), (9, 1, 9), "dl_gold", inflate=0.45, tags={"base": 4.2, "notch": True})
    for k, (y, z, rx) in enumerate(((38.6, 3.2, -20), (39.4, 1.6, -60), (38.8, 0.2, -110))):
        g.cube(H, f"moon_{k}", (-0.5, y - 1.0, z - 0.5), (1, 2, 1), "dl_shell", inflate=0.05, rot=(rx, 0, 0), pivot=(0, y, z),
               tags={"base": 5.0})
    # 結び衣：藍の長い衣（まばらな光の点）・白殻の高い襟・胸の白糸の大きな結び目と垂れる二本の端・帯
    g.cube(B, "coat", (-4, 12, -2), (8, 12, 4), "dl_void", inflate=0.75, tags={"base": 3.1, "stars": True})
    g.cube(B, "collar", (-4.6, 22.0, -3.0), (9, 3, 6), "dl_shell", inflate=0.35, tags={"base": 4.6, "trim_top": "dl_gold"})
    g.cube(B, "knot", (-1, 18.2, -3.3), (2, 2, 1), "dl_thread", inflate=0.1, rot=(0, 0, 45), pivot=(0, 19.2, -2.8),
           tags={"base": 5.0})
    pair(g, B, B, "loop", (-3.0, 18.6, -3.25), (2, 1, 1), "dl_thread", inflate=0.0, rot=(0, 0, -20), pivot=(-1.0, 19.1, -2.75),
         tags={"base": 4.8})
    pair(g, B, B, "tail", (-1.6, 12.6, -3.3), (1, 6, 1), "dl_thread", inflate=-0.05, rot=(0, 0, -8), pivot=(-1.1, 18.4, -2.8),
         tags={"base": 4.6})
    g.cube(B, "belt", (-5, 11, -3.25), (10, 1, 6), "dl_gold", inflate=0.12, tags={"base": 4.2, "notch": True})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "dl_void", tags={"base": 3.0, "stitch": True})
    g.cube(B, "tail_back", (-4, 5.5, 2.3), (8, 7, 1), "dl_void", tags={"base": 2.9, "stars": True, "trim": "dl_gold"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "dl_void", inflate=0.5, tags={"base": 3.1})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "dl_shell", inflate=-0.4, tags={"base": 4.4, "trim": "dl_gold"})
    # 宵裾：藍と、すその白糸の縫い取り
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "dl_void", inflate=0.75, tags={"base": 3.0, "stitch": True})
    # 宵靴：藍と、暁の金の留め具
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "dl_void", inflate=0.6, tags={"base": 2.9})
    pair(g, RB, LB, "buckle", (-2.9, 1.6, -3.0), (2, 1, 1), "dl_gold", tags={"base": 4.6})
    return g


def build_healer():
    g = fga.new_armor(PREFIX + "_healer")
    # 日輪の被り：白糸の白い被り・額の暁の金の小さな日輪（円盤と、短い光の筋）
    hood(g, "dl_cloth_white", tags={"base": 4.8})
    g.cube(H, "sun", (-1.0, 29.8, -5.6), (2, 2, 1), "dl_gold", inflate=0.1, tags={"base": 5.0})
    for k in range(7):
        a = math.radians(-90 + 30 * k)
        x, y = math.cos(a) * 1.9, 30.8 + math.sin(a) * 1.9
        if y < 30.0:
            continue
        g.cube(H, f"ray_{k}", (x - 0.5, y - 0.5, -5.7), (1, 1, 1), "dl_gold", inflate=-0.22, tags={"base": 4.6})
    g.cube(H, "brow", (-4.5, 29.4, -5.3), (9, 1, 1), "dl_rose", inflate=-0.05, tags={"base": 3.8})
    # 暁衣：白い衣・肩から前へ垂れる暁のばら色の帯（暁の金のすそ）・ばら色の帯・肩の白殻の当て
    g.cube(B, "robe", (-4, 12, -2), (8, 12, 4), "dl_cloth_white", inflate=0.75, tags={"base": 4.8})
    g.cube(B, "collar", (-4.5, 22.5, -2.5), (9, 2, 5), "dl_cloth_white", inflate=0.3, tags={"base": 4.5, "trim_top": "dl_rose"})
    pair(g, B, B, "stole", (-3.7, 7.6, -3.35), (1, 15, 1), "dl_rose", inflate=0.05, tags={"base": 3.8, "trim": "dl_gold"})
    g.cube(B, "sash", (-5, 11, -3.25), (10, 1, 6), "dl_rose", inflate=0.12, tags={"base": 3.6})
    g.cube(B, "sash_knot", (-1.0, 10.4, -3.8), (2, 2, 1), "dl_rose", inflate=0.05, tags={"base": 4.0})
    g.cube(B, "skirt_front", (-4, 6.5, -3.0), (8, 5, 1), "dl_cloth_white", tags={"base": 4.6, "trim": "dl_rose"})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "dl_cloth_white", inflate=0.5, tags={"base": 4.7})
    pair(g, RA, LA, "cuff", (-9, 11.3, -3), (6, 2, 6), "dl_rose", inflate=-0.4, tags={"base": 3.8, "trim": "dl_gold"})
    pair(g, RA, LA, "shoulder", (-8.8, 22.2, -2.8), (5, 1, 5), "dl_shell", rot=(0, 0, -12), pivot=(-5, 23, 0), tags={"base": 4.8})
    # 白裳：白と、すその暁のばら色の筋
    pair(g, RL, LL, "skirt", (-3.9, 3, -2), (4, 9, 4), "dl_cloth_white", inflate=0.75, tags={"base": 4.7})
    pair(g, RL, LL, "hem", (-4.4, 2, -3), (5, 1, 6), "dl_rose", inflate=0.5, tags={"base": 3.8})
    # 白履：白と、白殻の底
    pair(g, RB, LB, "shoe", (-3.9, 0, -2), (4, 3, 4), "dl_cloth_white", inflate=0.6, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.6, -0.7, -2.7), (5, 1, 5), "dl_shell", inflate=0.05, tags={"base": 4.0})
    return g


def build_archer():
    g = fga.new_armor(PREFIX + "_archer")
    # 房頭巾：暁のばら色の頭巾・額の暁の金の帯・うしろに下げた白糸の房二つ
    g.cube(H, "wrap", (-4, 27, -4), (8, 6, 8), "dl_rose", inflate=0.8, tags={"base": 3.6, "wrap": True})
    g.cube(H, "wrap_top", (-3, 33.4, -3), (6, 1, 6), "dl_rose", inflate=0.3, tags={"base": 3.8})
    g.cube(H, "band", (-4.5, 29.2, -4.5), (9, 1, 9), "dl_gold", inflate=0.6, tags={"base": 4.4, "notch": True})
    for k, (x, rz) in enumerate(((-2.0, 10), (1.0, -10))):
        g.cube(H, f"tassel_knot_{k}", (x, 28.4, 4.6), (1, 1, 1), "dl_gold", inflate=0.1, tags={"base": 4.8})
        g.cube(H, f"tassel_{k}", (x, 23.4, 4.9), (1, 5, 1), "dl_thread", inflate=0.05, rot=(8, 0, rz), pivot=(x + 0.5, 28.4, 5.0),
               tags={"base": 4.8})
    # 片殻胴着：藍の胴着・弓を引く方（右）の肩だけ白殻の大きな当て・白殻の矢筒（暁のばら色の矢羽）・帯
    g.cube(B, "jerkin", (-4, 12, -2), (8, 12, 4), "dl_void", inflate=0.6, tags={"base": 3.1, "stitch": True})
    g.cube(B, "breast", (-3.5, 15, -3.1), (7, 7, 1), "dl_rose", inflate=0.15, tags={"base": 3.6, "trim": "dl_gold"})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 1, 7), "dl_gold", tags={"base": 4.0, "notch": True})
    for k, x in enumerate((0.8, 2.0)):
        g.cube(B, f"quiver_{k}", (x, 13, 2.6), (1, 9, 1), "dl_shell", inflate=0.2, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.6, "scales": True})
    g.cube(B, "quiver_band", (0.6, 19, 2.4), (3, 1, 2), "dl_gold", inflate=0.1, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
           tags={"base": 4.4})
    for k, x in enumerate((1.2, 2.2, 3.2)):
        g.cube(B, f"fletch_{k}", (x, 22, 3.1), (1, 2, 1), "dl_rose", inflate=-0.12, rot=(0, 0, 22.5), pivot=(2.5, 17.5, 3.6),
               tags={"base": 4.4})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "dl_void", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "bracer", (-9, 11.6, -3), (6, 4, 6), "dl_rose", inflate=-0.35, tags={"base": 3.6, "trim": "dl_gold"})
    g.cube(RA, "pauldron", (-10.0, 21.0, -3.2), (6, 3, 6), "dl_shell", inflate=0.1, rot=(0, 0, -16), pivot=(-6, 23, 0),
           tags={"base": 4.8, "scales": True, "trim": "dl_gold"})
    g.cube(RA, "pauldron_lip", (-10.4, 20.0, -2.8), (4, 2, 5), "dl_shell", inflate=0.0, rot=(0, 0, -28), pivot=(-6, 23, 0),
           tags={"base": 4.4, "trim": "dl_gold"})
    # 旅脚絆：藍と、膝の白殻の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "dl_void", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "knee", (-3.4, 5.5, -2.8), (3, 3, 1), "dl_shell", tags={"base": 4.6, "rim": "dl_gold"})
    # 旅靴：ばら色の旅靴・足首の白糸の巻き
    pair(g, RB, LB, "boot", (-3.9, 0, -2), (4, 5, 4), "dl_rose", inflate=0.7, tags={"base": 3.4})
    pair(g, RB, LB, "ankle", (-4.4, 3.0, -2.5), (5, 1, 5), "dl_thread", inflate=0.1, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.85, -0.95, -3.0), (6, 1, 6), "dl_ink", inflate=-0.1, tags={"base": 2.6})
    return g


def build_rogue():
    g = fga.new_armor(PREFIX + "_rogue")
    # 零面：藍の頭巾と、顔をおおう零の面（つめたい白。ひとすじの目のすき間・面のまん中の縦の継ぎ目）
    hood(g, "dl_void", tags={"base": 3.0})
    g.cube(H, "face", (-4, 23.0, -5.15), (8, 7, 1), "dl_mask", tags={"base": 5.0})
    g.cube(H, "face_seam", (-0.5, 23.2, -5.45), (1, 3, 1), "dl_mask", inflate=-0.2, tags={"base": 3.8})
    g.cube(H, "slit", (-3.4, 26.6, -5.55), (7, 1, 1), "dl_ink", tags={"base": 0.8})
    pair(g, H, H, "mask_edge", (-4.6, 23.2, -5.0), (1, 6, 1), "dl_mask", inflate=-0.1, tags={"base": 4.2})
    # 結び装束：藍の装束（まばらな光の点）・胸で十字に結んだ白糸と結び目・暁のばら色の帯・白い背の一枚
    g.cube(B, "garb", (-4, 12, -2), (8, 12, 4), "dl_void", inflate=0.6, tags={"base": 3.0, "stars": True})
    g.cube(B, "strap_a", (-6, 17.5, -3.4), (12, 1, 1), "dl_thread", rot=(0, 0, 40), pivot=(0, 18, -2.9), tags={"base": 4.8})
    g.cube(B, "strap_b", (-6, 17.5, -3.4), (12, 1, 1), "dl_thread", rot=(0, 0, -40), pivot=(0, 18, -2.9), tags={"base": 4.8})
    g.cube(B, "strap_knot", (-1, 17.0, -3.8), (2, 2, 1), "dl_thread", inflate=0.05, rot=(0, 0, 45), pivot=(0, 18, -3.3),
           tags={"base": 5.0})
    g.cube(B, "sash", (-5, 10.5, -3.4), (10, 1, 7), "dl_rose", inflate=0.05, tags={"base": 3.6})
    pair(g, B, B, "pouch", (-4.9, 7.6, -3.0), (1, 3, 2), "dl_void", tags={"base": 2.8})
    g.cube(B, "back", (-4.2, 12.0, 2.9), (8, 9, 1), "dl_mask", inflate=0.02, tags={"base": 4.6})
    pair(g, RA, LA, "sleeve", (-8, 12, -2), (4, 12, 4), "dl_void", inflate=0.45, tags={"base": 3.0})
    pair(g, RA, LA, "wrist", (-9, 11.6, -3), (6, 2, 6), "dl_thread", inflate=-0.35, tags={"base": 4.6})
    pair(g, RA, LA, "shoulder", (-9.4, 22.4, -2.5), (5, 1, 5), "dl_mask", rot=(0, 0, -14), pivot=(-6.9, 22.9, 0),
         tags={"base": 4.8})
    # 藍細袴：藍と、すねの白殻の当て
    pair(g, RL, LL, "legging", (-3.9, 4, -2), (4, 8, 4), "dl_void", inflate=0.45, tags={"base": 3.0})
    pair(g, RL, LL, "shin", (-3.4, 4.5, -2.8), (3, 4, 1), "dl_shell", tags={"base": 4.6})
    # 白糸足袋：藍と、足首の白糸の結び
    pair(g, RB, LB, "tabi", (-3.9, 0, -2), (4, 4, 4), "dl_void", inflate=0.6, tags={"toe_split": True, "base": 3.0})
    pair(g, RB, LB, "tie", (-4.4, 3.0, -2.5), (5, 1, 5), "dl_thread", inflate=0.05, tags={"base": 4.6})
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "dl_ink", inflate=-0.2, tags={"base": 2.6})
    return g


BEADS = 9


def build_monk():
    g = fga.new_armor(PREFIX + "_monk")
    # 結び鉢巻：白糸をよった鉢巻と、額の光粒の色の玉（光らない）・うしろで結んだ長い二本の端
    g.cube(H, "band", (-4, 29.3, -4), (8, 1, 8), "dl_thread", inflate=0.75, tags={"base": 4.8})
    g.cube(H, "bead", (-0.5, 29.0, -5.5), (1, 2, 1), "dl_gold", inflate=0.12, tags={"base": 5.2})
    g.cube(H, "back_knot", (-1.0, 28.8, 4.4), (2, 2, 1), "dl_thread", inflate=0.1, rot=(0, 0, 45), pivot=(0, 29.8, 4.9),
           tags={"base": 5.0})
    for k, (x, rz) in enumerate(((-1.5, 12), (0.5, -12))):
        g.cube(H, f"tail_{k}", (x, 21.5, 4.7), (1, 7, 1), "dl_thread", inflate=-0.05, rot=(10, 0, rz), pivot=(x + 0.5, 28.5, 5.0),
               tags={"base": 4.6})
    # 暁道着：暁のばら色の道着（藍の打ち合わせ）・藍の帯と背の結び目・胸にななめにかけた光粒の色の数珠（白殻の親玉）・白殻の肩当て
    g.cube(B, "gi", (-4, 12, -2), (8, 12, 4), "dl_rose", inflate=0.6, tags={"lapel": "dl_void", "lapel_tone": 3.0, "base": 3.8})
    g.cube(B, "belt", (-5, 11, -3.5), (10, 2, 7), "dl_void", inflate=-0.2, tags={"base": 2.8})
    g.cube(B, "back_knot", (-1.5, 10.6, 2.9), (3, 2, 1), "dl_void", inflate=0.15, tags={"base": 3.2})
    for k, (x, rz) in enumerate(((-1.6, 10), (0.6, -10))):
        g.cube(B, f"knot_end_{k}", (x, 6.8, 3.0), (1, 4, 1), "dl_void", inflate=-0.05, rot=(0, 0, rz), pivot=(x + 0.5, 10.8, 3.5),
               tags={"base": 3.0, "trim": "dl_gold"})
    for k in range(BEADS):
        t = k / (BEADS - 1)
        x, y = -4.4 + 8.4 * t, 22.4 - 10.0 * t
        mat, base = ("dl_shell", 5.2) if k == BEADS // 2 else ("dl_gold", 4.8)
        g.cube(B, f"bead_{k}", (x - 0.5, y - 0.5, -3.55), (1, 1, 1), mat, inflate=0.05 if k == BEADS // 2 else -0.05,
               tags={"base": base})
        g.cube(B, f"bead_back_{k}", (-x - 0.5, y - 0.5, 2.55), (1, 1, 1), "dl_gold", inflate=-0.05, tags={"base": 4.6})
    pair(g, RA, LA, "sleeve", (-8, 17, -2), (4, 7, 4), "dl_rose", inflate=0.45, tags={"base": 3.8, "trim": "dl_void"})
    pair(g, RA, LA, "wrap", (-8, 12, -2), (4, 5, 4), "dl_thread", inflate=0.4, tags={"wrap": True, "base": 4.4})
    pair(g, RA, LA, "shoulder_pad", (-8.8, 23.4, -2.8), (5, 1, 5), "dl_shell", inflate=-0.05, tags={"base": 4.6, "rim": "dl_gold"})
    # 宵袴：藍の袴（ひだ）と、すその暁の金の筋
    pair(g, RL, LL, "hakama", (-3.9, 2, -2), (4, 10, 4), "dl_void", inflate=0.8, tags={"pleats": True, "base": 3.0})
    pair(g, RL, LL, "hem", (-4.9, 1.6, -3), (6, 1, 6), "dl_gold", inflate=-0.05, tags={"base": 4.2})
    # 白糸草鞋：白殻の底・白糸の鼻緒と足首のひも
    pair(g, RB, LB, "sole", (-4.85, -0.9, -3.0), (6, 1, 6), "dl_shell", inflate=-0.2, tags={"base": 4.4})
    pair(g, RB, LB, "strap", (-3.4, 0.3, -2.9), (3, 1, 1), "dl_thread", tags={"base": 4.8})
    pair(g, RB, LB, "ankle", (-4.2, 1.2, -2.3), (5, 1, 5), "dl_thread", inflate=-0.05, tags={"base": 4.6})
    return g


SETS = {
    "knight": {"build": build_knight, "title": "暁光の白殻鎧（ナイト）",
               "pieces": (("白殻兜", "head", PREFIX + "_knight_helm"), ("白殻胸甲", "chest", PREFIX + "_knight_cuirass"),
                          ("白殻脚甲", "legs", PREFIX + "_knight_greaves"), ("白殻鉄靴", "feet", PREFIX + "_knight_sabatons")),
               "note": "白殻を鱗のように重ねた兜と、\n頭の上の白殻の扇・額の暁の金の帯。\n鱗の板の胸甲と、胸の\n十二の点の紋（藍の円盤）。"},
    "wizard": {"build": build_wizard, "title": "暁光の結び衣（ウィザード）",
               "pieces": (("宵帽", "head", PREFIX + "_wizard_hat"), ("結び衣", "chest", PREFIX + "_wizard_robe"),
                          ("宵裾", "legs", PREFIX + "_wizard_legwear"), ("宵靴", "feet", PREFIX + "_wizard_shoes")),
               "note": "虚空の藍の長い帽子と、\n先の白殻の三日月の飾り。\n藍の衣の胸の、白糸の大きな\n結び目と垂れる二本の端。"},
    "healer": {"build": build_healer, "title": "暁光の暁衣（ヒーラー）",
               "pieces": (("日輪の被り", "head", PREFIX + "_healer_hood"), ("暁衣", "chest", PREFIX + "_healer_robe"),
                          ("白裳", "legs", PREFIX + "_healer_legwear"), ("白履", "feet", PREFIX + "_healer_shoes")),
               "note": "白糸の白い被りと、\n額の暁の金の小さな日輪。\n肩から垂れる暁のばら色の帯と、\nばら色の帯の結び目。"},
    "archer": {"build": build_archer, "title": "暁光の片殻胴着（アーチャー）",
               "pieces": (("房頭巾", "head", PREFIX + "_archer_cap"), ("片殻胴着", "chest", PREFIX + "_archer_jerkin"),
                          ("旅脚絆", "legs", PREFIX + "_archer_leggings"), ("旅靴", "feet", PREFIX + "_archer_boots")),
               "note": "暁のばら色の頭巾と、\nうしろに下げた白糸の房二つ。\n藍の胴着と、弓を引く方の肩だけの\n白殻の当て・白殻の矢筒。"},
    "rogue": {"build": build_rogue, "title": "暁光の結び装束（ローグ）",
              "pieces": (("零面", "head", PREFIX + "_rogue_mask"), ("結び装束", "chest", PREFIX + "_rogue_garb"),
                         ("藍細袴", "legs", PREFIX + "_rogue_leggings"), ("白糸足袋", "feet", PREFIX + "_rogue_tabi")),
              "note": "藍の頭巾と、零の面のかけらを\n合わせた白い面（ひとすじの目）。\n藍の装束の胸で十字に結んだ\n白糸と、暁のばら色の帯。"},
    "monk": {"build": build_monk, "title": "暁光の暁道着（モンク）",
             "pieces": (("結び鉢巻", "head", PREFIX + "_monk_headband"), ("暁道着", "chest", PREFIX + "_monk_gi"),
                        ("宵袴", "legs", PREFIX + "_monk_hakama"), ("白糸草鞋", "feet", PREFIX + "_monk_sandals")),
             "note": "白糸の鉢巻と、うしろで結んだ\n長い二本の端・額の玉。\n暁のばら色の道着に、ななめに\nかけた光粒の色の数珠。"},
}


# ================================================================ 20階の記念品「零の残光」（エピック・頭の見た目の装備）

AFTER_SEGS = 32
AFTER_C = (0.0, 30.6, 5.2)
AFTER_R = 5.6
AFTER_TILT = 16.0


def ring_point(a_deg, radius=AFTER_R, center=AFTER_C, tilt=AFTER_TILT):
    """頭のうしろの輪の上の点（輪は xy の面を、上がうしろへ倒れるよう x のまわりに tilt 度かたむける）。"""
    a = math.radians(a_deg)
    t = math.radians(tilt)
    x = math.cos(a) * radius
    yy = math.sin(a) * radius
    return center[0] + x, center[1] + yy * math.cos(t), center[2] + yy * math.sin(t)


def build_keepsake():
    """零の残光：頭のうしろに、上がすこしうしろへ傾いてかかる、うすい残光の輪（光る。二十四の細い節）と、輪の上の十二の小さな光粒
    （光る。十二の環の灯台）。頭のボーンだけに置く（頭の動きにつれて動く）。防具なので動かない。"""
    g = fga.new_armor(KEEPSAKE, tex_h=64)
    for k in range(AFTER_SEGS):
        a_deg = 360.0 / AFTER_SEGS * k
        x, y, z = ring_point(a_deg)
        g.cube(H, f"ring_{k}", (x - 1.0, y - 0.5, z - 0.5), (2, 1, 1), "dl_after", inflate=-0.3,
               rot=(-AFTER_TILT, 0, -(a_deg + 90)), pivot=(x, y, z), glow=True, tags={"base": 3.4})
    for k in range(12):
        x, y, z = ring_point(90 - 30 * k, radius=AFTER_R)
        g.cube(H, f"mote_{k}", (x - 0.5, y - 0.5, z - 0.9), (1, 1, 1), "dl_core", inflate=-0.16, glow=True, tags={"base": 3.6})
    return g


def export_keepsake(repo, out, icon_fn):
    from geomodel import mannequin, paint_mannequin
    g = build_keepsake()
    frames = fga.paint_model(g, DawnArmorPainter)
    used = max(c.uv[1] + c.block()[1] for c in g.elements)
    print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
    if used > g.tex_h:
        raise SystemExit(g.name + "：絵の高さが足りない")
    g.save(repo, "armor", frames)
    fga.save_item_icons(repo, [KEEPSAKE], icon_fn)
    fga.preview(g, frames[0], os.path.join(out, KEEPSAKE + "_preview.png"))
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    icon = [("零の残光", icon_fn(KEEPSAKE))]
    views = [("正面", 180, 0), ("背中", 0, 0), ("斜め", -145, 14), ("横", -90, 0)]
    return {"label": "零の残光", "rarity": "エピック・記念品・Lv1",
            "note": "頭のうしろの残光の輪\n輪の上の十二の光粒\n（見た目の装備）",
            "pairs": [(man, mtex), (g, frames[0])], "views": views, "icons": icon}


# ================================================================ 盾（Java 版のモデル。持ち物の枠でも立体）

class RingPaint:
    """灯盾の前の面：まるい盾の、虚空の藍の面に、十二の灯の点（暁の金）が輪にならび、内がわに白糸の二重の輪（外の丸い輪と、
    内のひし形の輪）。まん中に暁の金の玉。外のふちは白殻（RingPaint でなく、ふちの箱）。前のほかの面（横・裏）は白殻。"""

    def paint_dl_ringface(self, c):
        if float(c.n[2]) < 0.6:
            return self.paint_dl_shell(c)
        x, y = float(c.p[0]), float(c.p[1])
        noise = (self.tex(c, 3191) - 0.5) * 0.3
        r = math.hypot(x, y)
        if r <= 0.8:
            return pick(RAMPS["dl_gold"], 5.0 + noise)
        if abs(abs(x) + abs(y) - 1.6) < 0.5:
            return pick(RAMPS["dl_thread"], 5.2 + noise)
        if abs(r - 3.0) < 0.55:
            return pick(RAMPS["dl_thread"], 4.2 + noise)
        for k in range(12):
            a = math.radians(30 * k)
            if math.hypot(x - math.cos(a) * 4.4, y - math.sin(a) * 4.4) < 0.62:
                return pick(RAMPS["dl_gold"], 5.0 + noise)
        return pick(RAMPS["dl_void"], 3.0 + noise + (0.4 if r > 5.4 else 0.0))


class DawnShieldPainter(RingPaint, DawnWeaponPainter):
    pass


def build_shield():
    """暁光の灯盾：まるい白殻の盾（段ごとの箱で円に近づける）。前の面に、藍の面と十二の灯の点・白糸の二重の輪と金の玉（RingPaint）。
    外のふちは白殻（ところどころ暁の金の留め）。裏は白殻と、藍を巻いた握り。"""
    m = JavaModel(PREFIX + "_shield_model", 64, 64)
    R = 6.6
    rows = []
    y = -R
    step = 1.1
    while y < R - 1e-6:
        y1 = min(R, y + step)
        mid = (y + y1) / 2.0
        half = math.sqrt(max(0.0, R * R - mid * mid))
        rows.append((y, y1, half))
        y = y1
    for k, (y0, y1, half) in enumerate(rows):
        if half < 1.2:
            continue
        m.box(f"body_{k}", (-half + 0.5, y0, 1.0), (half - 0.5, y1, 2.75), "dl_ringface")
        m.box(f"rim_l_{k}", (-half, y0, 0.9), (-half + 0.5, y1, 2.9), "dl_shell", tags={"base": 4.8})
        m.box(f"rim_r_{k}", (half - 0.5, y0, 0.9), (half, y1, 2.9), "dl_shell", tags={"base": 4.6})
    top = rows[-1]
    bottom = rows[0]
    m.box("rim_top", (-top[2] + 0.5, top[1] - 0.5, 0.9), (top[2] - 0.5, top[1], 2.9), "dl_shell", tags={"base": 5.0})
    m.box("rim_bottom", (-bottom[2] + 0.5, bottom[0], 0.9), (bottom[2] - 0.5, bottom[0] + 0.5, 2.9), "dl_shell", tags={"base": 4.2})
    for k, (x, y) in enumerate(((0.0, R - 0.3), (0.0, -R + 0.3), (-R + 0.3, 0.0), (R - 0.3, 0.0))):
        m.box(f"clasp_{k}", (x - 0.6, y - 0.6, 0.6), (x + 0.6, y + 0.6, 2.95), "dl_gold", tags={"base": 4.6})
    m.box("grip_bracket_top", (-1, 1.5, -3), (1, 2.5, 1), "dl_shell")
    m.box("grip_bracket_low", (-1, -2.5, -3), (1, -1.5, 1), "dl_shell")
    m.box("grip", (-1, -2.5, -4.5), (1, 2.5, -3), "dl_void", tags={"wrap": True})
    return m


def export_shield(repo):
    import weapons
    from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI
    m = build_shield()
    m.cull_hidden_faces()
    m.pack()
    tex = m.paint(DawnShieldPainter(m), frames=1)
    normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
    weapons.export_shield(repo, PREFIX + "_shield", m, tex, CREDIT, normal, blocking)
    print("wrote", PREFIX + "_shield", "部品", len(m.elements))
    return {"label": "暁光の灯盾（ナイト）", "rarity": "コモン（工房で作る）・Lv%d" % LEVEL,
            "note": "まるい白殻の盾\n藍の面の十二の灯の点・白糸の二重の輪と、まん中の暁の金の玉",
            "model": m, "tex": tex[0], "gui": SHIELD_GUI}


def palette():
    return [
        ("白殻・暁の金・虚空の藍", [RAMPS["dl_shell"][i] for i in (3, 5)] + [RAMPS["dl_gold"][i] for i in (3, 5)]
         + [RAMPS["dl_void"][i] for i in (2, 4)]),
        ("光粒・残光・暁（光る）", [CORE_GLOW[2], CORE_GLOW[4], AFTER_GLOW[2], AFTER_GLOW[4], DAWN_GLOW[2], DAWN_GLOW[4]]),
        ("白糸・零の面・暁のばら色・すき間", [RAMPS["dl_thread"][4], RAMPS["dl_mask"][4], RAMPS["dl_mask"][2], RAMPS["dl_rose"][3],
                                     RAMPS["dl_rose"][5], RAMPS["dl_ink"][3]]),
    ]


def main():
    import dawnlight_icons as icons
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    repo = args[0] if args else "."
    out = args[1] if len(args) > 1 else "/tmp/gear_dawnlight"
    os.makedirs(out, exist_ok=True)
    preview_only = "--preview" in sys.argv
    from setsheet import make_set_sheet
    if "--weapons" not in sys.argv:
        title = "暁光シリーズ（20階の工房の装備）／ 12月7日【補完】／ コモン・光らない ／ 128×128の絵"
        fga.run_armor(repo, out, SETS, DawnArmorPainter, PREFIX, title, "コモン", LEVEL, icons.icon, palette=palette(),
                      preview_only=preview_only)
        if preview_only:
            g = build_keepsake()
            frames = fga.paint_model(g, DawnArmorPainter)
            fga.preview(g, frames[0], os.path.join(out, KEEPSAKE + "_preview.png"))
            return
        fga.save_item_icons(repo, icons.ARMOR_NAMES, icons.icon)
        keep = export_keepsake(repo, out, icons.icon)
        make_set_sheet(os.path.join(repo, "docs", "gear", "rare_f20_sheet.png"), "20階の記念品「零の残光」",
                       "エピック・頭の見た目の装備（ステータスなし）｜12月7日【補完】：0-A 20章「NULL → 全員に記念品」",
                       [keep], palette=palette(), row_h=460)
    rows = run_geo_weapons(repo, out, icons.icon, list(WEAPONS),
                           hold_path=os.path.join(repo, "docs", "gear", PREFIX + "_hold_sheet.png"))
    for r in rows:
        r["rarity"] = "コモン（工房で作る）・Lv%d" % LEVEL
    rows.append(export_shield(repo))
    sheet = os.path.join(repo, "docs", "gear", PREFIX + "_sheet.png")
    make_set_sheet(sheet, "暁光シリーズの武器と盾（20階）",
                   "コモン（工房で作る）・Lv%d｜12月7日【補完】：11階からの武器は職業ごとに一段豪華な形（揺れる・めぐる・灯る部品）" % LEVEL,
                   rows, palette=palette())
    import shutil
    for name in (PREFIX + "_sheet.png", PREFIX + "_hold_sheet.png"):
        shutil.copy(os.path.join(repo, "docs", "gear", name), os.path.join(out, name))
    print("ok")


if __name__ == "__main__":
    main()
