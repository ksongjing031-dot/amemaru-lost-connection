"""12月21日：週ごとの全員納品の記念品の絵（16×16）。Phase 0-A 15章「達成すると全員に記念品と称号を配ります」。形は【補完】。

  - 記念碑の小石（amemaru:memento_monument）：苔のついた灰色の古代石を磨いた小石。表に金の刻み（はじまりの週の印の丸と線）
  - 大炉の火種（amemaru:memento_great_forge）：煉瓦色の栓の小びん。中に橙と黄の火と、赤い熾火
  - 結びの飾り糸（amemaru:memento_garland）：光の糸（淡い青と金）を結んだ輪。結び目に小さな鈴

ほかの品の絵（tools/artgen/make_phase2_art.py など）と同じく、濃い縁取りと、左上からの光。

使い方: python3 tools/artgen/make_memento_icons.py
"""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "amemaru")

ICONS = {
    "memento_monument": (
        {"O": (34, 36, 40), "S": (150, 154, 160), "s": (118, 122, 128), "h": (196, 200, 204), "d": (90, 94, 100),
         "G": (92, 128, 70), "g": (70, 100, 54), "Y": (236, 196, 92), "y": (190, 146, 56)},
        [
            "................",
            "......OOOO......",
            "....OOhhSSOO....",
            "...OhhSSSSSsO...",
            "..OhSSSYYYSSsO..",
            "..OhSSYSSSYSsO..",
            ".OhSSYSSYSSYSsO.",
            ".OSSSYSYYYSYSsO.",
            ".OSSSYSSYSSYSdO.",
            ".OGSSSYSSSYSsdO.",
            "..OgGSSYYYSsdO..",
            "..OggGSSSSsddO..",
            "...OggGsssddO...",
            "....OOggddOO....",
            "......OOOO......",
            "................",
        ]),
    "memento_great_forge": (
        {"O": (40, 26, 22), "B": (150, 74, 52), "b": (112, 52, 38), "G": (200, 220, 230), "g": (150, 170, 184),
         "w": (236, 244, 250), "F": (250, 168, 48), "f": (236, 108, 36), "Y": (255, 226, 110), "R": (200, 54, 40),
         "r": (140, 32, 28)},
        [
            "................",
            "......OOOO......",
            "......OBBO......",
            ".....OBbbBO.....",
            "......OBbO......",
            ".....OgGGgO.....",
            "....OgwGGGgO....",
            "...OgwGYYGGgO...",
            "...OgGYFFYGgO...",
            "...OgGFYYFGgO...",
            "...OgGfFFfGgO...",
            "...OgGfFFfGgO...",
            "...OgGRrrRGgO...",
            "....OgRrrRgO....",
            ".....OOOOOO.....",
            "................",
        ]),
    "memento_garland": (
        {"O": (30, 40, 58), "L": (150, 214, 250), "l": (96, 160, 214), "w": (232, 248, 255), "Y": (246, 212, 96),
         "y": (196, 150, 50), "K": (220, 180, 70), "k": (150, 110, 40)},
        [
            "................",
            ".....OOOOOO.....",
            "...OOLLwwLLOO...",
            "..OLlO....OlLO..",
            "..OLO......OLO..",
            ".OLO........OLO.",
            ".OLO........OYO.",
            ".OLO........OYO.",
            ".OlO........OyO.",
            "..OLO......OYO..",
            "..OlLO....OYyO..",
            "...OOLLOOYYOO...",
            ".....OOKKOO.....",
            "......OKkO......",
            "......OkkO......",
            ".......OO.......",
        ]),
}


def main():
    for name, (pal, rows) in ICONS.items():
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        assert len(rows) == 16, name
        for y, row in enumerate(rows):
            assert len(row) == 16, (name, y, row)
            for x, ch in enumerate(row):
                if ch != ".":
                    img.putpixel((x, y), pal[ch] + (255,))
        path = os.path.join(ROOT, "textures", "item", name + ".png")
        img.save(path)
        model = os.path.join(ROOT, "models", "item", name + ".json")
        with open(model, "w", encoding="utf-8") as f:
            f.write('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "amemaru:item/%s"\n  }\n}\n' % name)
        print(path)


if __name__ == "__main__":
    main()
