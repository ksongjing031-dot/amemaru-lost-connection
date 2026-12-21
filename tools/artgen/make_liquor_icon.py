"""12月21日：度数の高いお酒（amemaru:strong_liquor）の絵（16×16）。

ギルドの酒場の主人グスタフが売る（12月21日の2回目のご指示。はじめは茶と香辛料）、喉が焼けるほど強いお酒。カジノの前の「酒に飲まれたギャンブラー」に渡す品。【補完】角ばった肩の
こげ茶のびん、琥珀色の中身、コルクと赤い封蝋、生成りのラベルに「強い」しるしの小さな炎。ほかの薬びんの絵
（tools/artgen/make_phase2_art.py）と同じく、濃い縁取りと、左上からの光。

使い方: python3 tools/artgen/make_liquor_icon.py
"""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "amemaru")

PAL = {
    "O": (38, 24, 18), "C": (184, 138, 88), "c": (138, 98, 58), "R": (214, 72, 58), "r": (160, 40, 40),
    "G": (98, 56, 24), "g": (130, 78, 34), "h": (250, 226, 180), "a": (196, 116, 40), "A": (232, 160, 66),
    "L": (240, 228, 200), "l": (214, 198, 160), "X": (150, 40, 26), "Y": (238, 150, 48),
}
ROWS = [
    "......OCCO......",
    "......OccO......",
    ".....ORRRrO.....",
    "......OhGO......",
    "......OhgO......",
    ".....OGhgGO.....",
    "....OGhAaaGO....",
    "...OGhAaaaaGO...",
    "...OGlLLLLlGO...",
    "...OGLLXLLLGO...",
    "...OGLXYXLLGO...",
    "...OGlLLLLlGO...",
    "...OGhAaaaaGO...",
    "...OGAaaaaaGO...",
    "...OGGGGGGGGO...",
    "....OOOOOOOO....",
]


def main():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ROWS):
        assert len(row) == 16, (y, row)
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), PAL[ch] + (255,))
    path = os.path.join(ROOT, "textures", "item", "strong_liquor.png")
    img.save(path)
    print(path)


if __name__ == "__main__":
    main()
