"""エンディングにだけ出る人の見た目（プレイヤーと同じ形の 64×64 のスキン。12月7日。Phase 8 その19の3）。

11月23日の決定のとおり、立体のモデルでなく、人の形のスキンと顔の絵で見分けられれば十分。形の作り方は
tools/artgen/make_npc_skins.py の Skin を使う。

使い方: python3 tools/artgen/make_ending_npcs.py [--preview 出力.png]

作るもの：textures/entity/npc/<名前>.png と、表情の差分 <名前>_<表情>.png（顔の正面だけが違う）
  marguerite（マルグリット。リリアの母。Phase 0-A 8章：療養所にいる。14年前の秘蹟で、娘の記憶をなくした。エンディングで
              「……リリア？　おかえり」。【補完】リリアと同じ栗色の髪に白いものがまじり、低い位置でゆるく結ぶ。リリアと同じ茶の目。
              やせて白い肌。療養所の淡い藤色の部屋着に、生成りの編みのショール（肩から胸）。白い長い裾と、やわらかい布の室内履き）
              表情：ふつう・smile（目を細めて、ほほえむ）・tears（目に涙。エンディングの「おかえり」）
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_npc_skins import Skin, noisy, preview  # noqa: E402

ROOT = "src/main/resources/assets/amemaru"


def marguerite():
    s = Skin(True, 211)
    r = s.rng
    # 髪：リリアと同じ栗色に、白いものがまじる
    hair, hair_d, gray = "#7A5038", "#5C3A26", "#B9AEA4"
    skin, skin_d = "#F3DCCB", "#DDBFAA"
    gown, gown_d, gown_l = "#C9BEDF", "#A79BC2", "#DDD5EC"
    shawl, shawl_d = "#EFE6D2", "#D2C5A8"
    hem, slipper = "#F2EFEA", "#B99A86"

    def hair_px(x, y):
        c = hair if (x * 3 + y) % 5 else gray
        return noisy(r, c, 0.05)

    def head(face, x, y, w, h):
        if face == "top":
            return hair_px(x, y)
        if face == "bottom":
            return skin_d
        if face == "front":
            return skin
        if face == "back":
            return noisy(r, hair_d if y >= 6 else hair, 0.05)
        if y <= 2 or (face == "right" and x <= 1) or (face == "left" and x >= 6):
            return hair_px(x, y)
        return skin if y < 7 else skin_d
    s.head(head)

    def hat(face, x, y, w, h):
        # 低い位置でゆるく結んだ髪の房（うしろ）と、横の髪のふくらみ
        if face == "back" and 3 <= x <= 4 and 5 <= y <= 7:
            return noisy(r, hair_d, 0.05)
        if face in ("right", "left") and 1 <= y <= 4 and (x + y) % 2 == 0:
            return hair_px(x, y)
        if face == "top" and (x + 2 * y) % 6 == 0:
            return gray
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face in ("top", "bottom"):
            return gown_d
        if y <= 4:
            # 肩から胸の編みのショール
            if face == "front" and y == 0 and 3 <= x <= 4:
                return skin
            return noisy(r, shawl if (x + y) % 3 else shawl_d, 0.04)
        if face == "front" and y == 5:
            return gown_l                                            # 胸の下のゆるい帯
        return noisy(r, gown if (x + y) % 4 else gown_d, 0.04)
    s.body(body)

    def arm(face, x, y, w, h):
        if face == "top":
            return shawl
        if face == "bottom":
            return skin_d
        if y <= 3:
            return noisy(r, shawl, 0.04)                             # ショールが肩にかかる
        if y <= 9:
            return noisy(r, gown, 0.04)                              # 長い袖
        return skin
    s.arm("right", arm)
    s.arm("left", arm)

    def leg(face, x, y, w, h):
        if face == "top":
            return gown_d
        if face == "bottom":
            return slipper
        if y <= 8:
            return noisy(r, hem if (x + y) % 5 else "#E2DED6", 0.03)  # 白い長い裾
        if y >= 10:
            return slipper
        return noisy(r, hem, 0.03)
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "G": gray, "d": hair_d, "S": skin, "s": skin_d, "W": "#FFFFFF", "E": "#6B3E22", "e": "#3B2414",
           "M": "#C9837C", "m": "#A8645E", "B": "#F0C2B4", "T": "#BFE3F2"}
    faces = {
        # リリアと同じ茶の目。少しやせて、目のまわりがやわらかい
        "": ["H H G H H H H H", "H H H H H G H H", "H d S S S S d H", "S S S S S S S S",
             "S W E S S E W S", "S s S S S S s S", "S S S M M S S S", "S S S S S S S S"],
        "smile": ["H H G H H H H H", "H H H H H G H H", "H d S S S S d H", "S S S S S S S S",
                  "S e e S S e e S", "S B S S S S B S", "S S M M M M S S", "S S S m m S S S"],
        "tears": ["H H G H H H H H", "H H H H H G H H", "H d S S S S d H", "S S S S S S S S",
                  "S W E S S E W S", "S T S S S S T S", "S S S M M S S S", "S S S m m S S S"],
    }
    return s, pal, faces


NPCS = {"marguerite": marguerite}


def build(root):
    written = []
    for name, maker in NPCS.items():
        skin, pal, faces = maker()
        for expression, rows in faces.items():
            skin.face(rows, pal)
            path = os.path.join(root, "textures", "entity", "npc", name + ("_" + expression if expression else "") + ".png")
            skin.save(path)
            written.append(path)
    return written


if __name__ == "__main__":
    paths = build(ROOT)
    if "--preview" in sys.argv:
        preview(paths, sys.argv[sys.argv.index("--preview") + 1])
    print("\n".join(paths))
