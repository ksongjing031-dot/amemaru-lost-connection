"""13階「崩壊した研究都市」の敵とボスのモデル（GeckoLib）・アニメーション・絵を作る（12月1日【補完】）。

  python3 tools/artgen/make_archive_models.py <リポジトリ> [確認画像の出力先]

Phase 0-A 9章の13階：接続研究院の都市。折れた空中回廊、光る古代文字の看板、講義棟。椅子に白衣がかかったまま時が止まっている。
第3章の色は赤橙・真鍮・黒曜石・青い回路（この階は青い回路と白い石が主）。作るもの（ファイルの名前は敵のIDと同じ）:
  warden          警備機兵ウォーデン：白い装甲の警備の機兵。左腕に大きな盾（shield。前に青い線）、右手に拘束の警棒（baton。先が青く光る）。
                  兜の目のすき間は青い一本の線。背中に、青く光る動力の核（core。弱点）。右肩に合図の灯（lamp）
  failed_chimera  失敗作：つぎはぎの体の四つ足の獣。右半分は鱗、左半分は毛皮で、まん中に縫い目。右の前脚だけ大きな鉤爪。ところどころ
                  白く抜けている（ロスト）。白くちらつく間は、胴と頭に白い殻（white・white_head。ふだんは隠れていて、Java が見せる）
  log_ghost       ログゴースト：白衣の研究者の残響。足はなく、すそは消えている（半ば透ける）。顔は白く抜け、眼鏡だけが残る。
                  胸の前に、文字の流れる光の板（tablet）を両手で抱える
  observer_orb    浮遊観測球：白い外殻の球。前に青く光る大きなレンズ（lens）。まわりを細い環（ring）が回る。上に短い触角
  archivist       記録管理機アーキビスト：書架と光の板でできた大きな管理機。胴は本の詰まった書架の塔、腕も書架、手は大きな革表紙の
                  本（hand_right・hand_left）。頭はレンズの目（eye_blue。全削除の秒読みの間は赤い eye_red に替わる）。まわりを光の
                  板（panels）が回る。区画の封鎖の間は、光の殻（shield）をまとう（Java が見せる・隠す）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_castle_models import CASTLE  # noqa: E402
from make_forest_models import loop, once, posed, sheet_font  # noqa: E402
from make_forge_models import ForgeGeo, ForgePainter  # noqa: E402
from make_mine_models import MINE  # noqa: E402
from materials import RAMPS, hsh, pick, ramp  # noqa: E402

ARCHIVE = {
    # 白い装甲（警備機兵・観測球の外殻。陶器のような白に、うすい青み）
    "white_armor": ramp("#4E5660", "#68717C", "#848E98", "#A2ABB4", "#BEC6CD", "#D7DDE2", "#EEF1F4"),
    # 継ぎ目の黒い鋼（関節・腰・枠）
    "joint_dark": ramp("#101317", "#191D22", "#23282E", "#2E343B", "#3A414A", "#48505A", "#58616C"),
    # 白衣（ログゴースト。半ば透ける）
    "lab_coat": ramp("#6E7A86", "#87939E", "#A0ABB5", "#B8C2CA", "#CED6DC", "#E1E7EB", "#F3F6F8"),
    "lab_hair": ramp("#1E1C20", "#2A272C", "#36333A", "#444048", "#534E58", "#645E6A", "#77707E"),
    # 失敗作：つぎはぎの皮・毛皮・鱗
    "chimera_hide": ramp("#22191C", "#302227", "#3F2D33", "#4F3940", "#61474E", "#75575E", "#8A6970"),
    "chimera_fur": ramp("#1C1915", "#28231D", "#352E26", "#443B31", "#554A3E", "#685B4C", "#7C6D5C"),
    "chimera_scale": ramp("#14201E", "#1C2C29", "#253935", "#2F4742", "#3B5650", "#49675F", "#597970"),
    # ロストの白（白く抜けた所）
    "lost_white": ramp("#B9C2CB", "#C7CFD7", "#D4DBE1", "#E0E6EB", "#EBEFF3", "#F4F7F9", "#FFFFFF"),
    # 書架の木と、本の革表紙（紺）
    "shelf_wood": ramp("#1E120A", "#2A190E", "#382214", "#472C1A", "#583722", "#6B442B", "#7F5235"),
    "tome_cover": ramp("#0C1226", "#121A34", "#1A2444", "#232F56", "#2E3C6A", "#3C4C80", "#4E5F98"),
    # 光る：レンズの青・全削除の赤・光の板・光の殻・白いちらつき
    "glow_lens": ramp("#0E3A6E", "#14528F", "#1E6CB0", "#2E8AD0", "#4FA8E6", "#86CAF4", "#CCEBFF"),
    "glow_red_eye": ramp("#5A0A10", "#801218", "#A81C22", "#D02C30", "#EC4A48", "#FF7C74", "#FFC0B8"),
    "glow_panel": ramp("#3C6E9A", "#4E86B2", "#649EC8", "#7EB6DA", "#9CCCE8", "#BFE0F4", "#E6F4FF"),
    "glow_shield": ramp("#2A6A8A", "#3884A6", "#4AA0C2", "#62BAD8", "#82D0E8", "#AEE4F4", "#E0F8FF"),
    "glow_white": ramp("#C4CCD6", "#D0D8E0", "#DCE2E8", "#E6EBF0", "#EFF3F6", "#F7F9FB", "#FFFFFF"),
}
for _k, _v in ARCHIVE.items():
    if _k.startswith("glow_"):
        RAMPS[_k] = _v

# 本の背の色（くすんだ赤・緑・紺・茶・黄土）
BOOK_COLORS = [ramp("#3A0E10", "#521618", "#6C2022", "#862C2C", "#9E3A36"),
               ramp("#0E2A1C", "#163A28", "#1E4C34", "#285E42", "#347050"),
               ramp("#101C3A", "#182850", "#203466", "#2C427C", "#3A5292"),
               ramp("#2A1A0C", "#3A2412", "#4C3018", "#5E3C20", "#72482A"),
               ramp("#3A2C0A", "#523E10", "#6A5216", "#84681E", "#9C7E28")]


class ArchiveGeo(ForgeGeo):
    pass


class ArchivePainter(ForgePainter):
    def ramp(self, name):
        return ARCHIVE.get(name) or CASTLE.get(name) or super().ramp(name)

    def paint_white_armor(self, c):
        """白い装甲：板の継ぎ目（panel：6ピクセルごとの細い溝）と、背中側の焼け焦げ（scorched）"""
        tone = self.std(c, "white_armor", base=4.2, noise=0.2, blob=0.3, up=1.0, down=1.1, specks=0.02)
        if c.el.tags.get("panel") and abs(float(c.n[1])) < 0.6 and c.j % 6 == 5 and c.H > 6:
            tone -= 1.4
        if c.el.tags.get("scorched") and float(c.n[2]) > 0.5 and self.blob(c, 1.6, 701) < 0.3:
            return pick(MINE["sooty_iron"], 2.4 + self.tex(c, 702))
        return pick(ARCHIVE["white_armor"], tone)

    def paint_joint_dark(self, c):
        tone = self.std(c, "joint_dark", base=3.4, noise=0.2, blob=0.3, up=1.4, down=1.0)
        if c.el.tags.get("ribs") and abs(float(c.n[1])) < 0.6 and c.j % 2 == 0:
            tone -= 0.8
        return pick(ARCHIVE["joint_dark"], tone)

    def paint_lab_coat(self, c):
        """白衣：縦のひだ（folds）。すそ（hem）はちぎれて消える。半ば透ける"""
        tone = self.std(c, "lab_coat", base=4.4, noise=0.2, blob=0.3, up=0.9, down=1.0)
        if c.el.tags.get("folds") and abs(float(c.n[1])) < 0.6:
            along = c.p[0] if abs(float(c.n[2])) > 0.5 else c.p[2]
            if int(math.floor(along + 0.5)) % 3 == 0:
                tone -= 0.7
        alpha = 205
        if c.el.tags.get("hem"):
            bottom = c.edge_dist().get("bottom", 9)
            if abs(float(c.n[1])) < 0.6 and bottom <= 2:
                if (c.i + int(hsh(c.i, 703) * 3)) % 3 != 1 and bottom == 0:
                    return None
                alpha = 120 + bottom * 30
        if c.el.tags.get("fade"):
            alpha = 120
        rgb = pick(ARCHIVE["lab_coat"], tone)
        return (*rgb[:3], alpha)

    def paint_lab_hair(self, c):
        strand = hsh(int(math.floor(c.p[0] * 2 + c.p[2])), int(math.floor(c.p[1] / 1.5)), 704)
        tone = 3.6 + (strand - 0.5) * 0.8 + self.bevel(c, up=0.8, down=1.0)
        rgb = pick(ARCHIVE["lab_hair"], tone)
        return (*rgb[:3], 215)

    def paint_glasses(self, c):
        """眼鏡：上のふちは黒い縁。下はうすく透けるガラス（後ろの白い顔が見える）"""
        if c.j == 0:
            return pick(ARCHIVE["joint_dark"], 1.6 + self.tex(c, 705) * 0.5)
        rgb = pick(ARCHIVE["glow_panel"], 4.6 + self.tex(c, 724) * 0.5)
        return (*rgb[:3], 120)

    def paint_chimera_hide(self, c):
        """つぎはぎの皮：縫い目（stitch_x：その x の縦の線と、交差する短い糸）"""
        tone = self.std(c, "chimera_hide", base=3.6, noise=0.35, blob=0.45, up=1.0, down=1.0, specks=0.03)
        sx = c.el.tags.get("stitch_x")
        if sx is not None and abs(c.p[0] - sx) < 0.6:
            return pick(ARCHIVE["joint_dark"], 1.2) if int(math.floor(c.p[1] + c.p[2])) % 2 else pick(ARCHIVE["lost_white"], 2.0)
        if self.blob(c, 1.2, 706) < 0.08:
            return pick(ARCHIVE["lost_white"], 4.4 + self.tex(c, 707))   # 白く抜けた点
        return pick(ARCHIVE["chimera_hide"], tone)

    def paint_chimera_fur(self, c):
        strand = hsh(int(math.floor(c.p[0] * 2 + c.p[2])), int(math.floor(c.p[1] / 1.5)), 708)
        tone = 3.8 + (strand - 0.5) * 1.1 + self.bevel(c, up=0.9, down=1.0)
        if c.n[1] < -0.6:
            tone -= 1.0
        return pick(ARCHIVE["chimera_fur"], tone)

    def paint_chimera_scale(self, c):
        """鱗：ずらして並ぶ小さな鱗（縁が暗い）"""
        tone = self.std(c, "chimera_scale", base=3.8, noise=0.25, blob=0.3, up=1.1, down=1.0)
        row = c.j // 2
        col = (c.i + row) // 2
        if (c.j % 2 == 1) or ((c.i + row) % 2 == 1 and hsh(col, row, 709) < 0.5):
            tone -= 0.9
        return pick(ARCHIVE["chimera_scale"], tone)

    def paint_lost_white(self, c):
        tone = 4.9 + (self.tex(c, 710) - 0.5) * 0.4 + self.bevel(c, up=0.4, down=0.5)
        return pick(ARCHIVE["lost_white"], tone)

    def paint_shelf_wood(self, c):
        """書架：木の枠（側と上下）と、表の面に棚板（6ピクセルごと）と本の背（books）"""
        tone = self.std(c, "shelf_wood", base=3.6, noise=0.25, blob=0.3, up=1.2, down=1.0)
        tone += self.grain(c) if c.el.tags.get("grain") else 0.0
        if c.el.tags.get("books") and c.face.d in c.el.tags.get("books") and c.W > 4 and c.H > 4:
            d = c.edge_dist()
            if d["left"] == 0 or d["right"] == 0 or d["top"] == 0 or d["bottom"] == 0:
                return pick(ARCHIVE["shelf_wood"], tone + 0.6)   # 枠
            row = c.j // 6
            if c.j % 6 == 0:
                return pick(ARCHIVE["shelf_wood"], tone + 0.3)   # 棚板
            # 本の背：1〜3ピクセル幅の本が並ぶ。ところどころ抜けて暗い（本のない所）・白く欠けた本
            book = int(math.floor((c.i + hsh(row, 711) * 7) / (1 + int(hsh(row, c.i // 3, 712) * 2.2))))
            h = hsh(book, row, 713 + self.eid(c))
            top = 1 + int(hsh(book, row, 714) * 2)
            if h < 0.08 or (c.j % 6) < top:
                return pick(ARCHIVE["shelf_wood"], 1.0)   # 奥の暗がり
            if h > 0.95:
                return pick(ARCHIVE["lost_white"], 4.6)
            col = BOOK_COLORS[int(h * 97) % len(BOOK_COLORS)]
            t = 2.2 + (1.2 if (c.j % 6) == top else 0.0) + (self.tex(c, 715) - 0.5) * 0.6
            if (c.j % 6) == 4 and hsh(book, row, 716) < 0.5:
                return pick(MINE["brass"], 4.0)   # 背の金の帯
            return pick(col, t)
        return pick(ARCHIVE["shelf_wood"], tone)

    def paint_tome_cover(self, c):
        """革表紙：紺の革。角は真鍮の金具。表に金の円の紋"""
        tone = self.std(c, "tome_cover", base=3.4, noise=0.3, blob=0.4, up=1.0, down=1.0)
        d = c.edge_dist()
        if (d["left"] <= 1 or d["right"] <= 1) and (d["top"] <= 1 or d["bottom"] <= 1):
            return pick(MINE["brass"], 4.2 + self.tex(c, 717) * 0.6)
        if c.el.tags.get("pages") and abs(float(c.n[1])) < 0.6 and c.face.d not in ("front", "back"):
            return pick(ARCHIVE["lab_coat"], 4.6 - (c.i % 2) * 0.6)   # 小口（紙の重なり）
        if c.W > 6 and c.H > 6 and abs(float(c.n[1])) < 0.6:
            cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
            r = math.hypot(c.i - cx, c.j - cy)
            if abs(r - min(c.W, c.H) * 0.28) < 0.6:
                return pick(MINE["brass"], 4.4)
        return pick(ARCHIVE["tome_cover"], tone)

    def paint_glow_lens(self, c):
        """レンズ：まん中ほど明るい。大きなレンズ（8ピクセルから）は、輪の筋"""
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 5.6 - r * 2.0 + (self.tex(c, 718) - 0.5) * 0.3
        if min(c.W, c.H) >= 8 and abs(r - 0.6) < 0.08:
            tone += 0.8
        return pick(ARCHIVE["glow_lens"], tone)

    def paint_glow_red_eye(self, c):
        cx, cy = (c.W - 1) / 2.0, (c.H - 1) / 2.0
        r = math.hypot(c.i - cx, c.j - cy) / max(1.0, min(c.W, c.H) / 2.0)
        tone = 5.4 - r * 2.4 + (self.tex(c, 719) - 0.5) * 0.3
        if abs(r - 0.6) < 0.08:
            tone += 0.8
        return pick(ARCHIVE["glow_red_eye"], tone)

    def paint_glow_panel(self, c):
        """光の板：うすい青の板に、文字の行（細い線が途切れながら並ぶ）。縁は明るい。半ば透ける"""
        d = c.edge_dist()
        if min(d.values()) == 0:
            return (*pick(ARCHIVE["glow_panel"], 5.6)[:3], 235)
        tone = 3.4 + (self.tex(c, 720) - 0.5) * 0.3
        if c.j % 2 == 1 and 1 <= c.i < c.W - 1 and hsh(c.i // 2, c.j, 721 + self.eid(c)) < 0.7:
            tone = 5.4
        rgb = pick(ARCHIVE["glow_panel"], tone)
        return (*rgb[:3], 200)

    def paint_glow_shield(self, c):
        """光の殻：六角の網目のような明るい線と、うすく透ける面"""
        u = c.i + (c.j // 3) * 2
        line = (c.j % 3 == 0 and (u % 6) < 4) or (c.j % 3 != 0 and u % 6 == 4)
        if line:
            return (*pick(ARCHIVE["glow_shield"], 5.2)[:3], 170)
        return (*pick(ARCHIVE["glow_shield"], 3.6)[:3], 60)

    def paint_glow_white(self, c):
        tone = 5.2 + (self.tex(c, 722) - 0.5) * 0.6
        rgb = pick(ARCHIVE["glow_white"], tone)
        return (*rgb[:3], 200 if hsh(c.i, c.j, 723 + self.eid(c)) > 0.2 else 150)


# ================================================================ 警備機兵ウォーデン

def build_warden():
    g = ArchiveGeo("warden", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("leg_right", (-2.5, 15, 0), parent="root")
    g.bone("leg_left", (2.5, 15, 0), parent="root")
    g.bone("body", (0, 15, 0), parent="root")
    g.bone("head", (0, 31, 0), parent="body")
    g.bone("lamp", (-6.5, 30, 0), parent="body")
    g.bone("core", (0, 22, 4), parent="body")
    g.bone("arm_right", (-6.5, 28, 0), parent="body")
    g.bone("baton", (-6.5, 14, -1), parent="arm_right")
    g.bone("arm_left", (6.5, 28, 0), parent="body")
    g.bone("shield", (8.5, 18, -4), parent="arm_left")
    # 脚（黒い鋼の腿・白い装甲の脛・膝あて・足）
    for name, x in (("leg_right", -2.5), ("leg_left", 2.5)):
        g.cube(name, name + "_thigh", (x - 2, 9, -2), (4, 6, 4), "joint_dark", tags={"ribs": True})
        g.cube(name, name + "_shin", (x - 2.5, 2, -2.5), (5, 8, 5), "white_armor", tags={"panel": True})
        g.cube(name, name + "_knee", (x - 2, 8, -3), (4, 2, 1), "white_armor")
        g.cube(name, name + "_foot", (x - 2.5, 0, -3.5), (5, 2, 6), "joint_dark")
    # 胴（白い胸当て・青い線・黒い腰。背中に動力の核）
    g.cube("body", "waist", (-3.5, 15, -2.5), (7, 3, 5), "joint_dark", tags={"ribs": True})
    g.cube("body", "torso", (-5, 18, -3.5), (10, 11, 7), "white_armor", tags={"panel": True, "scorched": True})
    g.cube("body", "chest_line", (-5, 24, -3.5), (10, 1, 0), "glow_lens", glow=True)
    g.cube("body", "neck", (-1.5, 29, -1.5), (3, 2, 3), "joint_dark")
    g.cube("body", "pauldron_r", (-9, 26, -3), (4, 4, 6), "white_armor")
    g.cube("body", "pauldron_l", (5, 26, -3), (4, 4, 6), "white_armor")
    g.cube("core", "core_frame", (-3, 19, 3), (6, 6, 1), "joint_dark")
    g.cube("core", "core_glow", (-2, 20, 4), (4, 4, 1), "glow_lens", glow=True)
    g.cube("lamp", "lamp", (-8, 30, -1), (2, 2, 2), "glow_lens", glow=True)
    # 頭（白い兜。目のすき間は青い一本の線。短い触角）
    g.cube("head", "helm", (-3.5, 31, -3.5), (7, 7, 7), "white_armor", tags={"panel": True})
    g.cube("head", "visor", (-3.5, 34, -3.5), (7, 1, 0), "glow_lens", glow=True)
    g.cube("head", "crest", (-0.5, 38, -3), (1, 1, 5), "joint_dark")
    g.cube("head", "antenna", (2, 38, 0), (1, 3, 1), "joint_dark")
    # 右腕と拘束の警棒（先が青く光る）
    g.cube("arm_right", "upper_r", (-8.5, 21, -2), (4, 7, 4), "joint_dark", tags={"ribs": True})
    g.cube("arm_right", "fore_r", (-9, 15, -2.5), (5, 6, 5), "white_armor")
    g.cube("arm_right", "hand_r", (-8.5, 13, -2), (4, 2, 4), "joint_dark")
    g.cube("baton", "baton_rod", (-7, 3, -1.5), (1, 11, 1), "joint_dark")
    g.cube("baton", "baton_tip", (-7.5, 1, -2), (2, 2, 2), "glow_lens", glow=True)
    # 左腕と大きな盾（前に青い縦の線）
    g.cube("arm_left", "upper_l", (4.5, 21, -2), (4, 7, 4), "joint_dark", tags={"ribs": True})
    g.cube("arm_left", "fore_l", (4, 15, -2.5), (5, 6, 5), "white_armor")
    g.cube("shield", "shield_board", (5, 8, -7), (8, 16, 2), "white_armor", tags={"panel": True})
    g.cube("shield", "shield_line", (8.5, 9, -7), (1, 14, 0), "glow_lens", glow=True)
    g.cube("shield", "shield_boss", (8, 15, -8), (2, 2, 1), "joint_dark")
    return g


def warden_anims():
    baton = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.75: [-140, 10, 0], 0.9: [-20, -10, 0], 1.2: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.75: [0, 15, 0], 0.9: [0, -15, 0], 1.2: [0, 0, 0]}},
        "arm_left": {"rotation": {0: [-15, 0, 0], 1.2: [-15, 0, 0]}},
    }
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, -0.2, 0], 3.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, -12, 0], 1.5: [0, 12, 0], 3.0: [0, -12, 0]}},
            "arm_left": {"rotation": {0: [-15, 0, 0], 3.0: [-15, 0, 0]}},
            "lamp": {"scale": {0: [1, 1, 1], 1.4: [1, 1, 1], 1.5: [0.6, 0.6, 0.6], 1.6: [1, 1, 1], 3.0: [1, 1, 1]}},
        }),
        "walk": loop(1.0, {
            "leg_right": {"rotation": {0: [20, 0, 0], 0.5: [-20, 0, 0], 1.0: [20, 0, 0]}},
            "leg_left": {"rotation": {0: [-20, 0, 0], 0.5: [20, 0, 0], 1.0: [-20, 0, 0]}},
            "arm_right": {"rotation": {0: [-12, 0, 0], 0.5: [10, 0, 0], 1.0: [-12, 0, 0]}},
            "arm_left": {"rotation": {0: [-15, 0, 0], 1.0: [-15, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.25: [0, 0.5, 0], 0.5: [0, 0, 0], 0.75: [0, 0.5, 0], 1.0: [0, 0, 0]}},
        }),
        "attack": once(1.2, baton),
        "skill_baton": once(1.2, baton),
        # 応援を集める（警棒を高く掲げ、肩の灯が明滅する）
        "skill_summon": once(1.8, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.5: [-170, 0, 0], 1.4: [-170, 0, 0], 1.8: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.5: [-15, 0, 0], 1.8: [0, 0, 0]}},
            "lamp": {"scale": {0: [1, 1, 1], 0.5: [1.8, 1.8, 1.8], 0.7: [1, 1, 1], 0.9: [1.8, 1.8, 1.8], 1.1: [1, 1, 1],
                               1.3: [1.8, 1.8, 1.8], 1.5: [1, 1, 1]}},
        }),
        "death": once(1.8, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [10, 0, 0], 1.4: [80, 0, 0]}, "position": {0: [0, 0, 0], 1.4: [0, -6, 0]}},
            "leg_right": {"rotation": {0: [0, 0, 0], 1.0: [-60, 0, 0]}},
            "leg_left": {"rotation": {0: [0, 0, 0], 1.0: [-60, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.2: [30, 0, 0]}},
        }, hold=True),
    }
    return {"animation.warden." + k: v for k, v in t.items()}


# ================================================================ 失敗作

def build_failed_chimera():
    g = ArchiveGeo("failed_chimera", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 12, 0), parent="root")
    g.bone("head", (0, 15, -11), parent="body")
    g.bone("jaw", (0, 13, -15), parent="head")
    g.bone("tail", (0, 15, 9), parent="body")
    g.bone("white", (0, 12, 0), parent="body")
    g.bone("white_head", (0, 15, -11), parent="head")
    for name, x, z in (("leg_fr", -4, -6), ("leg_fl", 4, -6), ("leg_br", -4, 6), ("leg_bl", 4, 6)):
        g.bone(name, (x, 11, z), parent="root")
    # 胴：右半分は鱗、左半分は毛皮。まん中の縫い目。後ろは継ぎはぎの皮。背のこぶの一部が白く抜けている
    g.cube("body", "chest_r", (-5, 10, -9), (5, 8, 8), "chimera_scale")
    g.cube("body", "chest_l", (0, 10, -9), (5, 8, 8), "chimera_fur")
    g.cube("body", "seam", (-0.5, 18, -9), (1, 0, 8), "joint_dark")
    g.cube("body", "hind", (-4.5, 9.5, -1), (9, 7, 9), "chimera_hide", tags={"stitch_x": 0.0})
    g.cube("body", "hump", (-3, 17, -6), (6, 3, 6), "chimera_hide", tags={"stitch_x": 0.0})
    g.cube("body", "lost_chunk", (1, 17, -3), (3, 3, 3), "lost_white")
    g.cube("body", "lost_flank", (4.5, 11, 2), (1, 4, 4), "lost_white")
    g.cube("body", "neck", (-2.5, 13, -12), (5, 5, 4), "chimera_fur")
    # 頭：継ぎはぎの皮。右の目は赤く光り、左の目は白く抜けている。折れた角
    g.cube("head", "skull", (-3.5, 13, -17), (7, 6, 6), "chimera_hide", tags={"stitch_x": 0.0})
    g.cube("head", "snout", (-2.5, 13, -21), (5, 3, 4), "chimera_hide")
    g.cube("head", "eye_r", (-3.5, 16, -16), (0, 1, 2), "glow_ember", glow=True)
    g.cube("head", "eye_l", (3.5, 16, -16), (0, 1, 2), "lost_white")
    g.cube("head", "horn", (-3, 19, -14), (2, 3, 2), "chimera_scale", rot=(-20, 0, 15), pivot=(-2, 19, -13))
    g.cube("head", "ear", (1.5, 19, -13), (2, 2, 1), "chimera_fur")
    g.cube("jaw", "jaw", (-2, 11.5, -21), (4, 1.5, 5), "chimera_hide")
    g.cube("jaw", "teeth", (-1.5, 13, -20.5), (3, 1, 1), "lost_white")
    # 尾（鱗の尾。先は白く消えている）
    g.cube("tail", "tail_a", (-1, 14, 9), (2, 2, 6), "chimera_scale")
    g.cube("tail", "tail_tip", (-1.5, 13.5, 15), (3, 3, 2), "lost_white")
    # 脚：右の前脚だけ太い鱗の脚と鉤爪。ほかは毛皮と皮
    g.cube("leg_fr", "leg_fr", (-6, 1, -8), (4, 10, 4), "chimera_scale")
    g.cube("leg_fr", "claw_fr", (-6.5, 0, -10), (5, 2, 3), "drill_steel")
    g.cube("leg_fl", "leg_fl", (2.5, 1, -7.5), (3, 10, 3), "chimera_fur")
    g.cube("leg_fl", "paw_fl", (2.5, 0, -8.5), (3, 1, 4), "chimera_fur")
    g.cube("leg_br", "leg_br", (-6, 1, 4.5), (3, 10, 4), "chimera_hide")
    g.cube("leg_bl", "leg_bl", (3, 1, 4.5), (3, 10, 4), "chimera_fur")
    g.cube("leg_bl", "lost_paw", (3, 0, 4), (3, 1, 5), "lost_white")
    # 白くちらつく間の殻（ふだんは隠れている。FailedChimera#boneToggles）
    g.cube("white", "white_chest", (-5.5, 9.5, -9.5), (11, 9, 9), "glow_white", glow=True)
    g.cube("white", "white_hind", (-5, 9, -1.5), (10, 8, 10), "glow_white", glow=True)
    g.cube("white", "white_neck", (-3, 12.5, -12.5), (6, 6, 5), "glow_white", glow=True)
    g.cube("white_head", "white_skull", (-4, 12.5, -17.5), (8, 7, 7), "glow_white", glow=True)
    g.cube("white_head", "white_snout", (-3, 12.5, -21.5), (6, 4, 5), "glow_white", glow=True)
    return g


def chimera_walk(length=0.7):
    h = length / 2
    return {
        "leg_fr": {"rotation": {0: [26, 0, 0], h: [-30, 0, 0], length: [26, 0, 0]}},
        "leg_fl": {"rotation": {0: [-14, 0, 0], h: [20, 0, 0], length: [-14, 0, 0]}},
        "leg_br": {"rotation": {0: [-24, 0, 0], h: [22, 0, 0], length: [-24, 0, 0]}},
        "leg_bl": {"rotation": {0: [16, 0, 0], h: [-18, 0, 0], length: [16, 0, 0]}},
        "body": {"rotation": {0: [0, 0, -4], h: [0, 0, 5], length: [0, 0, -4]},
                 "position": {0: [0, 0, 0], h / 2: [0, 0.6, 0], h: [0, 0, 0], h * 1.5: [0, 0.4, 0], length: [0, 0, 0]}},
        "tail": {"rotation": {0: [-10, -15, 0], h: [-10, 15, 0], length: [-10, -15, 0]}},
        "head": {"rotation": {0: [0, 0, 6], h: [0, 0, -4], length: [0, 0, 6]}},
    }


def failed_chimera_anims():
    hide = {"white": {"scale": {0: [1, 1, 1]}}}
    claw = {
        "leg_fr": {"rotation": {0: [0, 0, 0], 0.6: [-85, 0, -20], 0.8: [35, 0, 10], 1.1: [0, 0, 0]},
                   "position": {0: [0, 0, 0], 0.6: [0, 3, 0], 0.8: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.6: [-10, 10, 0], 0.8: [8, -8, 0], 1.1: [0, 0, 0]}},
        "head": {"rotation": {0: [0, 0, 0], 0.6: [-15, 0, 0], 0.8: [10, 0, 0], 1.1: [0, 0, 0]}},
        "jaw": {"rotation": {0: [0, 0, 0], 0.6: [30, 0, 0], 0.9: [0, 0, 0]}},
    }
    t = {
        # 息づかい・ときどき首がひきつる
        "idle": loop(2.4, {
            **hide,
            "body": {"scale": {0: [1, 1, 1], 1.2: [1.03, 1.04, 1.0], 2.4: [1, 1, 1]}},
            "head": {"rotation": {0: [0, 0, 0], 0.9: [0, 0, 0], 1.0: [0, -16, 10], 1.15: [0, 6, -4], 1.4: [0, 0, 0], 2.4: [0, 0, 0]}},
            "tail": {"rotation": {0: [-10, -8, 0], 1.2: [-10, 8, 0], 2.4: [-10, -8, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 1.8: [0, 0, 0], 2.0: [12, 0, 0], 2.4: [0, 0, 0]}},
        }),
        "walk": loop(0.7, {**hide, **chimera_walk()}),
        "attack": once(1.1, claw),
        "skill_claw": once(1.1, claw),
        # 白い咆哮（首を引いてから、前へ吠える）
        "skill_roar": once(2.0, {
            "head": {"rotation": {0: [0, 0, 0], 1.3: [-40, 0, 0], 1.6: [10, 0, 0], 1.9: [10, 0, 0], 2.0: [0, 0, 0]}},
            "jaw": {"rotation": {0: [0, 0, 0], 1.3: [10, 0, 0], 1.6: [50, 0, 0], 1.9: [50, 0, 0], 2.0: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 1.3: [-12, 0, 0], 1.6: [6, 0, 0], 2.0: [0, 0, 0]},
                     "scale": {0: [1, 1, 1], 1.6: [1.08, 1.08, 1.08], 2.0: [1, 1, 1]}},
        }),
        "death": once(1.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.0: [0, 0, 90]}, "position": {0: [0, 0, 0], 1.0: [0, -6, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [20, 0, 0]}},
        }, hold=True),
    }
    return {"animation.failed_chimera." + k: v for k, v in t.items()}


# ================================================================ ログゴースト

def build_log_ghost():
    g = ArchiveGeo("log_ghost", 128, 128)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 6, 0), parent="root")
    g.bone("skirt", (0, 14, 0), parent="body")
    g.bone("head", (0, 24, 0), parent="body")
    g.bone("arm_right", (-4.5, 22, 0), parent="body")
    g.bone("arm_left", (4.5, 22, 0), parent="body")
    g.bone("tablet", (0, 16, -5), parent="body")
    # 白衣（胴・すそ・消えていく足もと）
    g.cube("body", "torso", (-4, 14, -2.5), (8, 10, 5), "lab_coat", tags={"folds": True})
    g.cube("body", "collar_r", (-3, 22, -3), (2, 2, 1), "lab_coat")
    g.cube("body", "collar_l", (1, 22, -3), (2, 2, 1), "lab_coat")
    g.cube("body", "shirt", (-1, 18, -3), (2, 5, 0), "silver")
    g.cube("skirt", "coat_low", (-4.5, 7, -3), (9, 7, 6), "lab_coat", tags={"folds": True, "hem": True})
    g.cube("skirt", "wisp", (-3, 2, -2), (6, 5, 4), "lab_coat", tags={"fade": True, "hem": True})
    # 頭（白く抜けた顔・黒い髪・眼鏡だけが残る）
    g.cube("head", "face", (-3.5, 24, -3.5), (7, 7, 7), "blank_face")
    g.cube("head", "hair_top", (-4, 29, -4), (8, 3, 8), "lab_hair")
    g.cube("head", "hair_back", (-4, 25, 2), (8, 4, 2), "lab_hair")
    g.cube("head", "glasses_r", (-3, 26, -4), (3, 2, 0), "glasses")
    g.cube("head", "glasses_l", (0, 26, -4), (3, 2, 0), "glasses")
    # 腕（白衣の袖と、白い手）
    g.cube("arm_right", "sleeve_r", (-6.5, 15, -2), (3, 8, 3), "lab_coat", tags={"folds": True})
    g.cube("arm_right", "hand_r", (-6, 13, -3), (2, 2, 2), "blank_face")
    g.cube("arm_left", "sleeve_l", (3.5, 15, -2), (3, 8, 3), "lab_coat", tags={"folds": True})
    g.cube("arm_left", "hand_l", (4, 13, -3), (2, 2, 2), "blank_face")
    # 光の板（文字が流れる。黒い枠）
    g.cube("tablet", "tablet_frame", (-4, 12, -5), (8, 10, 1), "joint_dark")
    g.cube("tablet", "tablet_glow", (-3.5, 12.5, -5.5), (7, 9, 0), "glow_panel", glow=True)
    return g


def log_ghost_anims():
    arms_hold = {"arm_right": {"rotation": {0: [-45, 0, 0]}}, "arm_left": {"rotation": {0: [-45, 0, 0]}}}
    t = {
        "idle": loop(3.0, {
            "body": {"position": {0: [0, 0, 0], 1.5: [0, 1.0, 0], 3.0: [0, 0, 0]}},
            "skirt": {"rotation": {0: [4, 0, 0], 1.5: [-4, 0, 0], 3.0: [4, 0, 0]}},
            "head": {"rotation": {0: [8, -6, 0], 1.5: [12, 6, 0], 3.0: [8, -6, 0]}},
            "arm_right": {"rotation": {0: [-45, 0, 0], 3.0: [-45, 0, 0]}},
            "arm_left": {"rotation": {0: [-45, 0, 0], 3.0: [-45, 0, 0]}},
            "tablet": {"rotation": {0: [-10, 0, 0], 1.5: [-14, 0, 0], 3.0: [-10, 0, 0]}},
        }),
        "walk": loop(2.0, {
            "body": {"rotation": {0: [10, 0, 0], 2.0: [10, 0, 0]}, "position": {0: [0, 0, 0], 1.0: [0, 0.8, 0], 2.0: [0, 0, 0]}},
            "skirt": {"rotation": {0: [18, 0, 0], 1.0: [24, 0, 0], 2.0: [18, 0, 0]}},
            **arms_hold,
            "tablet": {"rotation": {0: [-10, 0, 0], 2.0: [-10, 0, 0]}},
        }),
        # 光の文字（板を前へかざし、文字を放つ）
        "skill_needle": once(1.0, {
            "arm_right": {"rotation": {0: [-45, 0, 0], 0.6: [-85, 0, 0], 0.8: [-95, 0, 0], 1.0: [-45, 0, 0]}},
            "arm_left": {"rotation": {0: [-45, 0, 0], 0.6: [-85, 0, 0], 0.8: [-95, 0, 0], 1.0: [-45, 0, 0]}},
            "tablet": {"rotation": {0: [-10, 0, 0], 0.6: [-60, 0, 0], 0.8: [-80, 0, 0], 1.0: [-10, 0, 0]},
                       "position": {0: [0, 0, 0], 0.6: [0, 3, -2], 0.8: [0, 4, -3], 1.0: [0, 0, 0]},
                       "scale": {0: [1, 1, 1], 0.75: [1, 1, 1], 0.8: [1.25, 1.25, 1.25], 1.0: [1, 1, 1]}},
        }),
        # 消えていく（縮んで、すそから溶ける）
        "death": once(1.4, {
            "body": {"scale": {0: [1, 1, 1], 1.2: [0.3, 1.4, 0.3]}, "position": {0: [0, 0, 0], 1.2: [0, 6, 0]}},
            "tablet": {"scale": {0: [1, 1, 1], 0.6: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.log_ghost." + k: v for k, v in t.items()}


# ================================================================ 浮遊観測球

def build_observer_orb():
    g = ArchiveGeo("observer_orb", 64, 64)
    g.bone("root", (0, 0, 0))
    g.bone("body", (0, 6, 0), parent="root")
    g.bone("lens", (0, 6, -5), parent="body")
    g.bone("ring", (0, 6, 0), parent="body")
    # 外殻（箱を重ねて丸く見せる）と、まん中の黒い帯
    g.cube("body", "shell_core", (-4, 2, -4), (8, 8, 8), "white_armor", tags={"panel": True})
    g.cube("body", "shell_x", (-5, 3, -3), (10, 6, 6), "white_armor")
    g.cube("body", "shell_y", (-3, 1, -3), (6, 10, 6), "white_armor")
    g.cube("body", "shell_z", (-3, 3, -5), (6, 6, 10), "white_armor")
    g.cube("body", "band", (-4.5, 5.5, -4.5), (9, 1, 9), "joint_dark")
    g.cube("body", "antenna", (-0.5, 11, -0.5), (1, 2, 1), "joint_dark")
    g.cube("body", "antenna_tip", (-0.5, 13, -0.5), (1, 1, 1), "glow_lens", glow=True)
    # レンズ（青く光る大きなレンズ。黒い縁）
    g.cube("lens", "lens_rim", (-3, 3, -6), (6, 6, 1), "joint_dark")
    g.cube("lens", "lens_glow", (-2.5, 3.5, -6.5), (5, 5, 0), "glow_lens", glow=True)
    # まわりを回る細い環（8つのかけら）
    for k in range(8):
        a = k * 45
        g.cube("ring", "ring_%d" % k, (-1.5, 5.5, -7.5), (3, 1, 1), "silver" if k % 2 else "glow_lens", glow=(k % 2 == 0),
               rot=(0, a, 0), pivot=(0, 6, 0))
    return g


def observer_orb_anims():
    t = {
        "idle": loop(2.0, {
            "ring": {"rotation": {0: [0, 0, 0], 2.0: [0, 360, 0]}},
            "body": {"position": {0: [0, 0, 0], 1.0: [0, 0.8, 0], 2.0: [0, 0, 0]}},
            "lens": {"scale": {0: [1, 1, 1], 1.0: [1.06, 1.06, 1.06], 2.0: [1, 1, 1]}},
        }),
        "walk": loop(1.0, {
            "ring": {"rotation": {0: [0, 0, 0], 1.0: [0, 360, 0]}},
            "body": {"rotation": {0: [12, 0, 0], 1.0: [12, 0, 0]}},
        }),
        # 光の針（レンズがふくらんで、はじける）
        "skill_needle": once(1.0, {
            "lens": {"scale": {0: [1, 1, 1], 0.7: [1.4, 1.4, 1.4], 0.8: [0.9, 0.9, 0.9], 1.0: [1, 1, 1]}},
            "ring": {"rotation": {0: [0, 0, 0], 1.0: [0, 720, 0]}},
        }),
        # 観測（左右を見わたし、環が傾く）
        "skill_scan": once(1.2, {
            "body": {"rotation": {0: [0, 0, 0], 0.3: [0, -25, 0], 0.6: [0, 25, 0], 0.9: [0, 0, 0], 1.2: [0, 0, 0]}},
            "lens": {"scale": {0: [1, 1, 1], 0.6: [1.3, 1.3, 1.3], 1.2: [1, 1, 1]}},
            "ring": {"rotation": {0: [0, 0, 0], 0.6: [25, 360, 0], 1.2: [0, 720, 0]}},
        }),
        "death": once(1.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 90]}, "position": {0: [0, 0, 0], 0.8: [0, -4, 0]}},
            "ring": {"scale": {0: [1, 1, 1], 0.4: [1.6, 0.2, 1.6], 0.6: [0, 0, 0]}},
            "lens": {"scale": {0: [1, 1, 1], 0.5: [0.4, 0.4, 0.4]}},
        }, hold=True),
    }
    return {"animation.observer_orb." + k: v for k, v in t.items()}


# ================================================================ 記録管理機アーキビスト

PANELS = 6


def build_archivist():
    g = ArchiveGeo("archivist", 256, 256)
    g.bone("root", (0, 0, 0))
    g.bone("base", (0, 0, 0), parent="root")
    g.bone("body", (0, 18, 0), parent="root")
    g.bone("head", (0, 50, -2), parent="body")
    g.bone("eye_blue", (0, 55, -10), parent="head")
    g.bone("eye_red", (0, 55, -10), parent="head")
    g.bone("arm_right", (-17, 44, 0), parent="body")
    g.bone("hand_right", (-20, 22, -2), parent="arm_right")
    g.bone("arm_left", (17, 44, 0), parent="body")
    g.bone("hand_left", (20, 22, -2), parent="arm_left")
    g.bone("panels", (0, 40, 0), parent="body")
    g.bone("shield", (0, 0, 0), parent="root")
    # 台座（黒い鋼の台と、短い4本の脚。真鍮の縁）
    g.cube("base", "plinth", (-13, 6, -11), (26, 6, 22), "joint_dark", tags={"ribs": True})
    g.cube("base", "plinth_rim", (-13.5, 11, -11.5), (27, 1, 23), "brass")
    for k, (x, z) in enumerate(((-13, -11), (6, -11), (-13, 4), (6, 4))):
        g.cube("base", "foot_%d" % k, (x, 0, z), (7, 6, 7), "joint_dark")
        g.cube("base", "foot_glow_%d" % k, (x + 2, 2, z - 0.01 if z < 0 else z + 7), (3, 2, 0), "glow_lens", glow=True)
    # 胴（本の詰まった書架の塔。四隅の真鍮の柱。胸の光の板）
    g.cube("body", "waist", (-9, 12, -7), (18, 6, 14), "joint_dark", tags={"ribs": True})
    g.cube("body", "shelf_tower", (-12, 18, -9), (24, 26, 16), "shelf_wood", tags={"books": ("front", "back")})
    for k, (x, z) in enumerate(((-13, -10), (11, -10), (-13, 6), (11, 6))):
        g.cube("body", "post_%d" % k, (x, 18, z), (2, 26, 4), "brass")
    g.cube("body", "chest_panel", (-6, 30, -10), (12, 8, 0), "glow_panel", glow=True)
    g.cube("body", "spine", (-3, 20, 7), (6, 24, 3), "joint_dark", tags={"ribs": True})
    g.cube("body", "spine_glow", (-1, 22, 10), (2, 20, 0), "glow_lens", glow=True)
    g.cube("body", "shoulder_bar", (-18, 40, -6), (36, 4, 12), "joint_dark")
    g.cube("body", "shoulder_rim", (-18.5, 43.5, -6.5), (37, 1, 13), "brass")
    # 頭（レンズの目の箱。真鍮のひさし。まわりに光の札）
    g.cube("head", "lens_box", (-8, 46, -9), (16, 12, 14), "joint_dark", tags={"ribs": True})
    g.cube("head", "hood", (-9, 58, -10), (18, 3, 16), "brass")
    g.cube("head", "lens_rim", (-6, 50, -10), (12, 10, 1), "brass")
    g.cube("head", "card_r", (-12, 50, -4), (3, 8, 0), "glow_panel", glow=True, rot=(0, -30, 0), pivot=(-9, 54, -4))
    g.cube("head", "card_l", (9, 50, -4), (3, 8, 0), "glow_panel", glow=True, rot=(0, 30, 0), pivot=(9, 54, -4))
    g.cube("eye_blue", "eye_blue", (-5, 51, -10.5), (10, 8, 0), "glow_lens", glow=True)
    g.cube("eye_red", "eye_red", (-5, 51, -10.6), (10, 8, 0), "glow_red_eye", glow=True)
    # 腕（書架の腕。手は大きな革表紙の本）
    g.cube("arm_right", "upper_r", (-21, 32, -5), (8, 12, 10), "shelf_wood", tags={"books": ("right",)})
    g.cube("arm_right", "elbow_r", (-21.5, 30, -5.5), (9, 2, 11), "brass")
    g.cube("arm_right", "fore_r", (-22, 18, -6), (10, 12, 12), "shelf_wood", tags={"books": ("right", "front")})
    g.cube("hand_right", "tome_r", (-24, 6, -9), (12, 12, 5), "tome_cover", tags={"pages": True})
    g.cube("arm_left", "upper_l", (13, 32, -5), (8, 12, 10), "shelf_wood", tags={"books": ("left",)})
    g.cube("arm_left", "elbow_l", (12.5, 30, -5.5), (9, 2, 11), "brass")
    g.cube("arm_left", "fore_l", (12, 18, -6), (10, 12, 12), "shelf_wood", tags={"books": ("left", "front")})
    g.cube("hand_left", "tome_l", (12, 6, -9), (12, 12, 5), "tome_cover", tags={"pages": True})
    # まわりを回る光の板（6枚）
    for k in range(PANELS):
        a = k * 360.0 / PANELS
        g.cube("panels", "panel_%d" % k, (-3, 36, -23), (6, 8, 0), "glow_panel", glow=True, rot=(0, a, 0), pivot=(0, 40, 0))
    # 区画の封鎖の間の光の殻（ふだんは隠れている。Archivist#boneToggles）
    g.cube("shield", "shield_a", (-17, 1, -17), (34, 64, 34), "glow_shield", glow=True)
    return g


def archivist_anims():
    slam = {
        "arm_right": {"rotation": {0: [0, 0, 0], 0.7: [-150, 0, -15], 0.9: [-35, 0, 0], 1.3: [-35, 0, 0], 1.6: [0, 0, 0]}},
        "hand_right": {"rotation": {0: [0, 0, 0], 0.7: [-30, 0, 0], 0.9: [10, 0, 0], 1.6: [0, 0, 0]}},
        "body": {"rotation": {0: [0, 0, 0], 0.7: [-6, 10, 0], 0.9: [10, -6, 0], 1.6: [0, 0, 0]}},
    }
    spin = {"panels": {"rotation": {0: [0, 0, 0], 6.0: [0, 360, 0]}}}
    t = {
        "idle": loop(6.0, {
            **spin,
            "body": {"position": {0: [0, 0, 0], 3.0: [0, -0.8, 0], 6.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, -8, 0], 3.0: [0, 8, 0], 6.0: [0, -8, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 3.0: [-4, 0, 0], 6.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 3.0: [-4, 0, 0], 6.0: [0, 0, 0]}},
        }),
        "walk": loop(2.4, {
            "panels": {"rotation": {0: [0, 0, 0], 2.4: [0, 180, 0]}},
            "base": {"position": {0: [0, 0, 0], 0.6: [0, 0.8, 0], 1.2: [0, 0, 0], 1.8: [0, 0.8, 0], 2.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 2], 1.2: [0, 0, -2], 2.4: [0, 0, 2]},
                     "position": {0: [0, 0, 0], 0.6: [0, 0.8, 0], 1.2: [0, 0, 0], 1.8: [0, 0.8, 0], 2.4: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [-8, 0, 0], 1.2: [8, 0, 0], 2.4: [-8, 0, 0]}},
            "arm_left": {"rotation": {0: [8, 0, 0], 1.2: [-8, 0, 0], 2.4: [8, 0, 0]}},
        }),
        "attack": once(1.6, slam),
        # 書架の打ちつけ（右の本を振り上げ、前へ打ちつける）
        "skill_slam": once(1.6, slam),
        # 索引の環（光の板を引き寄せてから、まわりへ放つ）
        "skill_ring": once(1.8, {
            "panels": {"scale": {0: [1, 1, 1], 0.9: [0.55, 1, 0.55], 1.2: [1.7, 1, 1.7], 1.8: [1, 1, 1]},
                       "rotation": {0: [0, 0, 0], 1.2: [0, 240, 0], 1.8: [0, 360, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.9: [0, 0, -20], 1.2: [0, 0, 60], 1.8: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.9: [0, 0, 20], 1.2: [0, 0, -60], 1.8: [0, 0, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.9: [0, -1, 0], 1.2: [0, 1.5, 0], 1.8: [0, 0, 0]}},
        }),
        # 索引の雨（両腕を高く上げ、光の板を空へ放つ）
        "skill_rain": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.9: [-165, 0, -15], 1.3: [-165, 0, -15], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.9: [-165, 0, 15], 1.3: [-165, 0, 15], 2.0: [0, 0, 0]}},
            "panels": {"position": {0: [0, 0, 0], 1.2: [0, 14, 0], 1.6: [0, 14, 0], 2.0: [0, 0, 0]},
                       "rotation": {0: [0, 0, 0], 2.0: [0, 360, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 1.0: [-20, 0, 0], 2.0: [0, 0, 0]}},
        }),
        # 削除の光（身を乗り出し、レンズの目を絞る。最後に光る）
        "skill_delete": once(4.4, {
            "head": {"rotation": {0: [0, 0, 0], 0.6: [16, 0, 0], 4.0: [16, 0, 0], 4.4: [0, 0, 0]}},
            "body": {"rotation": {0: [0, 0, 0], 0.6: [8, 0, 0], 4.0: [8, 0, 0], 4.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-80, 0, 0], 4.0: [-80, 0, 0], 4.4: [0, 0, 0]}},
            "eye_blue": {"scale": {0: [1, 1, 1], 1.0: [0.8, 0.8, 1], 1.5: [1.15, 1.15, 1], 2.0: [0.8, 0.8, 1], 2.5: [1.15, 1.15, 1],
                                   3.0: [0.7, 0.7, 1], 3.4: [1.2, 1.2, 1], 3.7: [0.6, 0.6, 1], 4.0: [1.8, 1.8, 1], 4.4: [1, 1, 1]}},
        }),
        # 区画の封鎖（腕を胸の前で組み、光の板を引き寄せる）
        "skill_lock": once(2.0, {
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [-60, 0, 40], 1.6: [-60, 0, 40], 2.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [-60, 0, -40], 1.6: [-60, 0, -40], 2.0: [0, 0, 0]}},
            "panels": {"scale": {0: [1, 1, 1], 0.6: [0.7, 1, 0.7], 1.6: [0.7, 1, 0.7], 2.0: [1, 1, 1]}},
        }),
        # 全削除の秒読み（顔を上げ、腕を広げる。光の板が速く回る）
        "skill_purge": once(2.4, {
            "head": {"rotation": {0: [0, 0, 0], 0.8: [-25, 0, 0], 2.0: [-25, 0, 0], 2.4: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, -80], 2.0: [0, 0, -80], 2.4: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.8: [0, 0, 80], 2.0: [0, 0, 80], 2.4: [0, 0, 0]}},
            "panels": {"rotation": {0: [0, 0, 0], 2.4: [0, 720, 0]}},
            "body": {"position": {0: [0, 0, 0], 0.8: [0, 2, 0], 2.0: [0, 2, 0], 2.4: [0, 0, 0]}},
        }),
        # 止まる（三つの鍵がそろった。前へうなだれ、光の板が落ちる。10秒）
        "stopped": once(10.0, {
            "body": {"rotation": {0: [0, 0, 0], 0.6: [18, 0, 0], 9.4: [18, 0, 0], 10.0: [0, 0, 0]},
                     "position": {0: [0, 0, 0], 0.6: [0, -3, 0], 9.4: [0, -3, 0], 10.0: [0, 0, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 0.6: [30, 0, 0], 9.4: [30, 0, 0], 10.0: [0, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 0.6: [20, 0, 15], 9.4: [20, 0, 15], 10.0: [0, 0, 0]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 0.6: [20, 0, -15], 9.4: [20, 0, -15], 10.0: [0, 0, 0]}},
            "panels": {"position": {0: [0, 0, 0], 0.6: [0, -16, 0], 9.4: [0, -16, 0], 10.0: [0, 0, 0]},
                       "scale": {0: [1, 1, 1], 0.6: [0.85, 1, 0.85], 9.4: [0.85, 1, 0.85], 10.0: [1, 1, 1]}},
            "eye_blue": {"scale": {0: [1, 1, 1], 0.6: [0.3, 0.3, 1], 9.4: [0.3, 0.3, 1], 10.0: [1, 1, 1]}},
        }),
        "death": once(3.6, {
            "body": {"rotation": {0: [0, 0, 0], 1.2: [14, 0, 6], 2.8: [34, 0, 10]}, "position": {0: [0, 0, 0], 2.8: [0, -12, 0]}},
            "head": {"rotation": {0: [0, 0, 0], 2.4: [40, 0, 0]}},
            "arm_right": {"rotation": {0: [0, 0, 0], 1.8: [40, 0, 30]}},
            "arm_left": {"rotation": {0: [0, 0, 0], 1.8: [40, 0, -30]}},
            "panels": {"scale": {0: [1, 1, 1], 1.0: [1.6, 1, 1.6], 2.0: [0, 0, 0]}},
            "eye_blue": {"scale": {0: [1, 1, 1], 2.6: [0, 0, 0]}},
        }, hold=True),
    }
    return {"animation.archivist." + k: v for k, v in t.items()}


MODELS = [(build_warden, warden_anims), (build_failed_chimera, failed_chimera_anims), (build_log_ghost, log_ghost_anims),
          (build_observer_orb, observer_orb_anims), (build_archivist, archivist_anims)]


def build_all(repo):
    out = {}
    for build, anim in MODELS:
        g = build()
        g.pack()
        frames = g.paint(ArchivePainter(g), frames=1)
        g.save(repo, "entity", frames, animations=anim())
        out[g.name] = (g, frames[0])
    return out


def check_sheet(models, out_dir):
    from PIL import ImageDraw
    from render import render_many
    os.makedirs(out_dir, exist_ok=True)
    sheets = []
    layout = {
        "warden": dict(scale=6.0, center=(0, 19, 0), size=(240, 280)),
        "failed_chimera": dict(scale=7.0, center=(0, 11, -4), size=(260, 220)),
        "log_ghost": dict(scale=7.0, center=(0, 18, 0), size=(220, 280)),
        "observer_orb": dict(scale=14.0, center=(0, 6, 0), size=(220, 220)),
        "archivist": dict(scale=3.4, center=(0, 32, 0), size=(300, 320)),
    }
    poses = {
        "warden": {"arm_right": ((-140, 10, 0),)},
        "failed_chimera": {"leg_fr": ((-85, 0, -20),), "jaw": ((30, 0, 0),)},
        "log_ghost": {"arm_right": ((-85, 0, 0),), "arm_left": ((-85, 0, 0),), "tablet": ((-60, 0, 0),)},
        "observer_orb": {"ring": ((25, 30, 0),)},
        "archivist": {"arm_right": ((-150, 0, -15),), "arm_left": ((-80, 0, 0),)},
    }
    hidden = {"failed_chimera": ("white", "white_head"), "archivist": ("shield", "eye_red")}
    for name, (g, tex) in models.items():
        lay = layout[name]
        tiles = []
        # ふだん見えないボーン（白い殻・光の殻・赤い目）は、確認画像でも小さくして隠す
        base_pose = {b: ((0, 0, 0), 0.001) for b in hidden.get(name, ())}
        shown = posed(g, base_pose) if base_pose else g
        for yaw, pitch in ((150, 14), (-30, 14), (180, 0), (90, 0)):
            tiles.append(render_many([(shown, tex)], yaw=yaw, pitch=pitch, **lay))
        tiles.append(render_many([(posed(g, {**base_pose, **poses[name]}), tex)], yaw=150, pitch=14, **lay))
        # ふだん隠れている形（白い殻・光の殻と赤い目）も1枚
        if name in hidden:
            alt = {"failed_chimera": {}, "archivist": {"eye_blue": ((0, 0, 0), 0.001)}}[name]
            tiles.append(render_many([(posed(g, alt) if alt else g, tex)], yaw=150, pitch=14, **lay))
        w, h = lay["size"]
        s = Image.new("RGBA", (w * len(tiles), h + 22), (36, 40, 48, 255))
        for k, im in enumerate(tiles):
            s.alpha_composite(im, (w * k, 22))
        ImageDraw.Draw(s).text((6, 2), name + "  （斜め前・斜め後ろ・正面・横・技の形・隠れている形）", fill=(235, 235, 220),
                               font=sheet_font(15))
        sheets.append(s)
    W = max(s.size[0] for s in sheets)
    H = sum(s.size[1] for s in sheets)
    sheet = Image.new("RGBA", (W, H), (26, 28, 34, 255))
    y = 0
    for s in sheets:
        sheet.alpha_composite(s, (0, y))
        y += s.size[1]
    path = os.path.join(out_dir, "archive_models_check.png")
    sheet.save(path)
    return path


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else os.path.normpath(os.path.join(os.path.dirname(__file__), "..", ".."))
    models = build_all(repo)
    if len(sys.argv) > 2:
        print(check_sheet(models, sys.argv[2]))
    print("models written:", ", ".join(models))


if __name__ == "__main__":
    main()
