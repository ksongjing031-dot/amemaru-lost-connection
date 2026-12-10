"""状態「零化」のアイコン（18×18。12月10日）。

  python3 tools/artgen/make_zero_rot_icon.py [assets/amemaru のフォルダ]

20階の NULL の技に当たるたびに重なる状態（ModEffects.ZERO_ROT）。白い∅の紋（NULL の面の一本の線）と、その斜線の先で紅く切れた糸、
紋のまわりに欠けていく白い輪（重なるほど、つながりがほどけていく）。描き方は make_phase2_art.py の状態のアイコンと同じ（効果の色
#D8D4E6）。
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_phase2_art as art  # noqa: E402

WHITE = art.hexc("F4F2FA")
PALE = art.hexc("BDB8CC")
INK = art.hexc("2A2533")
CUT = art.hexc("D8283E")


def e_zero_rot(c):
    # 欠けていく輪（右上が欠ける）
    c.arc([1, 1, 16, 16], 120, 400, PALE, 1)
    # ∅の紋：白い円と、斜めの一本線
    c.ellipse(4, 4, 13, 13, outline=WHITE, width=2)
    c.line([(3, 14), (14, 3)], WHITE, 2)
    c.px(8, 9, INK)
    c.px(9, 8, INK)
    # 斜線の先で、紅く切れた糸
    c.line([(14, 3), (16, 1)], CUT, 1)
    c.px(15, 4, CUT)
    c.px(2, 16, CUT)
    c.px(1, 15, CUT)


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else "src/main/resources/assets/amemaru"
    path = os.path.join(root, "textures/mob_effect/zero_rot.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    art.effect_icon(e_zero_rot).save(path)
    print("wrote", path)


if __name__ == "__main__":
    main()
