"""持ち物の絵（16×16）を、文字の並びで描くための道具（11月30日。階ごとの装備のシリーズで使い回す）。

女王シリーズの queen_icons.py と同じ描き方：1文字＝1点（"." は空き）。色は文字ごとの表で決め、まわりの縁は自動で足す。
16×16の絵は、続けて enhance_icons.py が32×32にする。

  kit = IconKit(PAL)
  kit.add("grassland_helm", \"\"\"...16文字×16行...\"\"\")
  kit.icon("grassland_helm").save(...)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from materials import hexc  # noqa: E402
from pixelart import Pixel  # noqa: E402


class IconKit:
    def __init__(self, pal, outline="#13161B"):
        self.pal = pal
        self.outline = outline
        self.art = {}

    def add(self, name, art):
        self.check(name, art)
        self.art[name] = art

    def names(self):
        return list(self.art)

    def check(self, name, art):
        rows = [r for r in art.split("\n") if r != ""]
        if len(rows) != 16:
            raise ValueError(f"{name}: 16行ではない（{len(rows)}）")
        out = []
        for k, r in enumerate(rows):
            if len(r) != 16:
                raise ValueError(f"{name}: {k}行目が16文字ではない（{len(r)}）：{r!r}")
            for ch in r:
                if ch not in ". " and ch not in self.pal:
                    raise ValueError(f"{name}: {k}行目に、色の表にない文字「{ch}」")
            out.append(r.replace(" ", "."))
        return out

    def pixel(self, name):
        p = Pixel()
        for y, row in enumerate(self.check(name, self.art[name])):
            for x, ch in enumerate(row):
                if ch != ".":
                    p.put(x, y, hexc(self.pal[ch]))
        p.outline(self.outline)
        return p

    def icon(self, name):
        return self.pixel(name).icon()

    def contact_sheet(self, path, names=None):
        """16×16（上）と、enhance_icons.py で32×32にしたもの（下）を並べた確かめの絵。"""
        from PIL import Image
        import enhance_icons
        names = names or self.names()
        cols = 8
        rows = (len(names) + cols - 1) // cols
        cell = 32 * 4 + 8
        sheet = Image.new("RGBA", (cols * cell, rows * cell * 2), (48, 52, 60, 255))
        for k, name in enumerate(names):
            im16 = self.icon(name).image()
            sheet.alpha_composite(im16.resize((128, 128), Image.NEAREST), ((k % cols) * cell + 4, (k // cols) * cell * 2 + 4))
            big = enhance_icons.enhance(im16, name).resize((128, 128), Image.NEAREST)
            sheet.alpha_composite(big, ((k % cols) * cell + 4, (k // cols) * cell * 2 + cell + 4))
        sheet.save(path)
