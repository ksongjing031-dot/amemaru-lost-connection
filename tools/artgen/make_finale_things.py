"""20階「世界の中枢」の素材の絵（16×16。続けて enhance_icons.py で32×32にする）を作る（12月7日【補完】）。

  python3 tools/artgen/make_finale_things.py <リポジトリ> [確認画像の出力先]
  python3 tools/artgen/enhance_icons.py . --only unravelled_thread,zero_mask_shard,white_shell_shard,core_mote,projection_afterglow

作るもの：unravelled_thread（ほどけた白糸）・zero_mask_shard（零の面のかけら）・white_shell_shard（白殻のかけら）・core_mote（中枢の光粒）・
projection_afterglow（投影の残光）
"""
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from icon_kit import IconKit  # noqa: E402
from make_garden_things import art  # noqa: E402
from make_iceforest_things import write_json  # noqa: E402
from make_sky_things import along  # noqa: E402

PAL = {
    # ほどけた白糸（白い糸の輪と、ほつれた先）
    "T": "#FFFFFF", "t": "#E2E4E8", "u": "#B4B8C0", "U": "#868A94",
    # 零の面のかけら（白い面に、黒い線のきれはし）
    "F": "#FFFFFF", "f": "#E6E8EB", "g": "#C4C7CD", "G": "#9A9EA6", "x": "#2A2C34",
    # 白殻のかけら（陶器のような白い板。灰の継ぎ目）
    "S": "#FBFBFC", "s": "#DFE1E4", "h": "#B8BBC2", "H": "#868A94", "j": "#6C707A",
    # 中枢の光粒（温かい金の光）
    "C": "#FFF8E6", "c": "#FAE6B4", "o": "#F0CE82", "O": "#C6963C", "*": "#FFFFFF",
    # 投影の残光（白い光に、ごく薄い金）
    "L": "#FFFFFF", "l": "#F1F4F7", "m": "#D4DAE3", "M": "#AEB8C8", "y": "#E8D8AC",
}


def unravelled_thread(px, py):
    """ほどけた白糸：ゆるく巻いた白い糸の輪（左上）と、右下へ垂れてほつれた先"""
    cx, cy = 6.5, 6.5
    r = math.hypot(px - cx, py - cy)
    if abs(r - 4.2) < 0.75:
        return "T" if py < cy else "u"
    if abs(r - 2.4) < 0.6 and px > cx - 1.5:
        return "t"
    # 垂れる糸（右下へ、ゆるく曲がる）
    t, v, L = along(px, py, (9.5, 9.0), (14.0, 14.5))
    if 0.0 <= t <= 1.0 and abs(v - math.sin(t * 6.0) * 0.6) < 0.55:
        return "t" if t < 0.6 else "U"
    # ほつれた先（細い毛が三本）
    for (ex, ey) in ((14.5, 12.5), (12.5, 15.0)):
        tt, vv, _ = along(px, py, (13.0, 13.5), (ex, ey))
        if 0.0 <= tt <= 1.0 and abs(vv) < 0.4:
            return "u"
    return None


def zero_mask_shard(px, py):
    """零の面のかけら：白い面の、割れたかけら（三角に近い形）。表に、黒い一本の線のきれはし"""
    pts = [(2.5, 4.0), (13.5, 2.5), (11.0, 13.5), (4.0, 12.5)]
    for k in range(4):
        (x0, y0), (x1, y1) = pts[k], pts[(k + 1) % 4]
        if (x1 - x0) * (py - y0) - (y1 - y0) * (px - x0) < 0:
            return None
    # 割れ目（右下のふちが、ぎざぎざ）
    if px + py > 22.5 and (int(px) + int(py)) % 2 == 0:
        return None
    t, v, _ = along(px, py, (11.5, 4.5), (5.5, 11.0))
    if 0.15 <= t <= 0.85 and abs(v) < 0.55:
        return "x"
    if py < 5.5 or px < 4.0:
        return "F"
    if px + py > 19.0:
        return "G"
    return "f" if (int(px) + int(py * 2)) % 5 else "g"


def white_shell_shard(px, py):
    """白殻のかけら：少し傾いた、厚みのある白い板。上のふちが明るく、横の継ぎ目が一本"""
    t, v, _ = along(px, py, (2.0, 10.0), (14.0, 6.0))
    if not (0.0 <= t <= 1.0 and -4.0 <= v <= 3.0):
        return None
    if t > 0.85 and v > 1.0:
        return None
    if v < -3.0:
        return "S"
    if abs(v - 0.0) < 0.5:
        return "H"
    if v > 2.2:
        return "j"
    if v > 1.0:
        return "h"
    return "s"


def core_mote(px, py):
    """中枢の光粒：温かい金の小さな光の球。まん中が白く、ふちは橙の金。右上に小さなきらめき"""
    r = math.hypot(px - 7.5, py - 9.0)
    if abs(px - 13.5) < 0.6 and abs(py - 2.5) < 1.2 or abs(py - 2.5) < 0.6 and abs(px - 13.5) < 1.2:
        return "*"
    if r > 4.6:
        return None
    if r < 1.4:
        return "C"
    if r < 2.6:
        return "c"
    if r < 3.8:
        return "o"
    return "O"


def projection_afterglow(px, py):
    """投影の残光：下から上へ細く揺れる、白い光（炎のような形）。根もとに、ごく薄い金"""
    if py < 1.5 or py > 14.5:
        return None
    sway = math.sin(py * 0.7) * 1.2
    width = 4.2 * max(0.0, math.sin(math.pi * (py - 1.5) / 13.0)) ** 0.8
    x = px - 8.0 - sway * (1.0 - (py - 1.5) / 13.0)
    if abs(x) > width:
        return None
    if py > 12.0:
        return "y"
    if abs(x) < width * 0.35:
        return "L"
    if abs(x) < width * 0.7:
        return "l"
    return "m" if py < 9.0 else "M"


ICON_FNS = [("unravelled_thread", unravelled_thread), ("zero_mask_shard", zero_mask_shard), ("white_shell_shard", white_shell_shard),
            ("core_mote", core_mote), ("projection_afterglow", projection_afterglow)]
KIT = IconKit(PAL)
for _name, _fn in ICON_FNS:
    KIT.add(_name, art(_fn))
ICONS = KIT.names()


def main():
    repo = sys.argv[1] if len(sys.argv) > 1 else os.path.normpath(os.path.join(os.path.dirname(__file__), "..", ".."))
    out = sys.argv[2] if len(sys.argv) > 2 else None
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    for name in ICONS:
        KIT.icon(name).save(os.path.join(base, "textures/item", name + ".png"))
        write_json(os.path.join(base, "models/item", name + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}})
    if out:
        os.makedirs(out, exist_ok=True)
        sheet = Image.new("RGBA", (100 * len(ICONS) + 10, 110), (44, 52, 64, 255))
        for k, name in enumerate(ICONS):
            icon = Image.open(os.path.join(base, "textures/item", name + ".png")).convert("RGBA").resize((80, 80), Image.NEAREST)
            sheet.alpha_composite(icon, (10 + 100 * k, 15))
        sheet.save(os.path.join(out, "finale_things_check.png"))
        print(os.path.join(out, "finale_things_check.png"))
    print("ok：持ち物", len(ICONS))


if __name__ == "__main__":
    main()
