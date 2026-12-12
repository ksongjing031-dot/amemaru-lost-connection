"""12月12日：モンクの「拳のマーク」（連撃の技の印）を、今の textures/gui/skill_hud.png に描き足す。

使い方: python3 tools/artgen/make_fist_mark.py   （リポジトリの一番上で）

絵は make_phase2_art.py の draw_fist_marks（あちらで skill_hud.png を作り直しても、同じ印が入る）。ここでは、ほかの絵
（スキル枠・ゲージ・節）に手をつけず、y=144〜159・x=0〜67 の所だけを消して描き直す。位置は SkillHudArt.java の U_FIST*。
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, HERE)

import make_phase2_art as art  # noqa: E402

PATH = os.path.join(ROOT, "src/main/resources/assets/amemaru/textures/gui/skill_hud.png")

atlas = Image.open(PATH).convert("RGBA")
px = atlas.load()
for y in range(144, 160):
    for x in range(0, 68):
        px[x, y] = art.CLEAR
art.draw_fist_marks(atlas)
atlas.save(PATH)
print(PATH)
