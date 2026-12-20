"""Phase 7 の施設の担当NPCの見た目（プレイヤーと同じ形の 64×64 のスキン）を作る。

11月23日に決定：重要なNPCでも、見た目はそれほどこだわらなくてよい。立体的なモデルでなく、人の形のスキンと顔の絵で見分けられれば
十分（作り込みは会話・物語・仕組みを優先する）。形の作り方は tools/artgen/make_npc_skins.py の Skin を使う。

使い方: python3 tools/artgen/make_facility_npcs.py [--preview 出力.png]

作るもの：textures/entity/npc/<名前>.png と、表情の差分 <名前>_<表情>.png（顔の正面だけが違う）
  pokka（ポッカ爺。釣り堀の主人。Phase 0-A 8章：70代、陽気な釣り好き。【補完】白い髪とふさふさの白いひげ、日に焼けた肌、
         麦わら帽子、釣り堀の色（青緑と白）のシャツに、ポケットの多い生成りの釣りベスト、まくった袖、深緑のゴム長靴）
  gisele（ジゼル・ノワール。カジノの支配人。Phase 0-A 8章：年齢不詳。洒落た女性。【補完】長い黒髪、右に寄せた小さな紫の帽子と
          金の帯と黒い羽根、カジノの色（紫・金・黒。docs/map_style.md）のドレス、黒い長い手袋、金の耳飾りと首飾り、赤い口紅）
  yuno（祈願所の巫女ユノ。11月27日。塔の入口の広間で、階ごとの祈願＝ガチャを引かせる。【補完】銀の長い髪と金の星の髪飾り、
        白い衣に塔の色（水色）の帯と袖の飾り紐、肩の金の縁、白い長い袴）
  petra（ペトラ・ポム。料理人。Phase 0-A 8章：20代。マルタの娘。魚料理が得意。【補完】赤茶の髪をうしろで結び、白い料理人の帽子、
         料理屋の色（橙。tools/mapgen/build_market.py）の前かけ、まくった白い袖、緑の目とそばかす）
  berta（ベルタ・オークス。防具工房の親方。12月20日に置いた。Phase 0-A 8章：40代。寡黙で几帳面な甲冑師。寸法に厳しい。
         口ぐせ「寸法、測らせて」。ドランの元弟子で、騎士団の鎧を打っていた。【補完】焦げ茶の髪に白髪まじり、うしろで固く結った髷、
         首にかけた黄色の巻き尺、防具工房の色（灰と赤。docs/map_style.md）の灰青のシャツと、赤い縁の厚い革の前かけ、左の腕に
         鋲を打った鋼の腕甲、灰色の切れ長の目と、まっすぐな眉）
  aurelian（オーレリアン・ヴェイル。装飾工房の主。12月20日に置いた。Phase 0-A 8章：30代。物腰の柔らかな結晶細工師。宝石と
         古代結晶の目利き。口ぐせ「石の声を聞いてごらん」。【補完】肩までの銀に近い薄紫の髪を、装飾工房の色（水色と白。
         docs/map_style.md）のリボンでうしろに結ぶ。右目に金縁の片眼鏡（宝石を見るルーペ）、白いシャツに水色のタイと
         アメジストの留め石、紫の胴着に金のボタン、すみれ色の目）

使い方（12月20日に足した）：--only berta,aurelian で、その人の絵だけを書く（ほかの人の絵は書きなおさない）
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_npc_skins import Skin, noisy, preview  # noqa: E402

ROOT = "src/main/resources/assets/amemaru"


def pokka():
    s = Skin(False, 97)
    r = s.rng
    hair, hair_d = "#EEEDE6", "#C9C7BC"
    skin, skin_d = "#C98E62", "#A8714C"
    straw, straw_d, band = "#E2C576", "#B8994E", "#2E8C82"
    shirt, shirt_l = "#3FA39A", "#E8F2F0"
    vest, vest_d, pocket = "#C9B98E", "#A6966E", "#B3A37A"
    pants, pants_d = "#6B5A44", "#4E412F"
    boot, boot_d = "#2F5A3A", "#1F3E28"

    def head(face, x, y, w, h):
        if face == "top":
            return noisy(r, hair, 0.05)
        if face == "bottom":
            return noisy(r, hair_d, 0.05)                        # ひげの下
        if face == "front":
            return skin
        if face == "back":
            return noisy(r, hair if y < 6 else skin_d, 0.05)
        # 横：耳のまわりまで白い髪、下はひげ
        if y <= 1 or y >= 6 or (face == "right" and x <= 1) or (face == "left" and x >= 6):
            return noisy(r, hair, 0.05)
        return skin
    s.head(head)

    def hat(face, x, y, w, h):
        # 麦わら帽子：てっぺんと、まわりの上の2段。下から3段目に青緑の帯
        if face == "top":
            return noisy(r, straw, 0.08) if (x + y) % 3 else noisy(r, straw_d, 0.06)
        if face == "bottom":
            return None
        if y <= 1:
            return noisy(r, straw, 0.08) if (x + y) % 3 else noisy(r, straw_d, 0.06)
        if y == 2:
            return band
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face == "front":
            if y <= 1 and 2 <= x <= 5:
                return shirt_l if y == 0 else shirt                # えりもと
            # ベストの前（真ん中はシャツが見える）
            if 3 <= x <= 4:
                return shirt if (y // 2) % 2 else shirt_l
            if (x in (1, 6)) and y in (4, 5, 8, 9):
                return pocket                                    # ポケット
            if (x in (1, 6)) and y in (3, 7):
                return vest_d
            return noisy(r, vest if y < 10 else vest_d, 0.05)
        if face == "back":
            if y >= 10:
                return vest_d
            return noisy(r, vest, 0.05)
        if face == "top":
            return vest
        if face == "bottom":
            return vest_d
        return noisy(r, vest, 0.05)
    s.body(body)
    # 上着の層：胸まで垂れた白いひげ
    def beard(face, x, y, w, h):
        if face == "front" and 2 <= x <= 5 and y <= 1:
            return noisy(r, hair, 0.04)
        if face == "front" and 3 <= x <= 4 and y == 2:
            return noisy(r, hair_d, 0.04)
        return None
    s.body(beard, layer=True)

    def arm(face, x, y, w, h):
        if face == "top":
            return shirt
        if face == "bottom":
            return skin_d
        if y <= 4:
            # 青緑と白のチェックのシャツ（まくった袖）
            return shirt if (x + y) % 2 else shirt_l
        if y == 5:
            return shirt_l
        return noisy(r, skin, 0.05)
    s.arm("right", arm)
    s.arm("left", arm)

    def leg(face, x, y, w, h):
        if face == "top":
            return pants_d
        if face == "bottom":
            return boot_d
        if y >= 7:
            return noisy(r, boot if y < 11 else boot_d, 0.04)     # ゴム長靴
        return noisy(r, pants, 0.05)
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "h": hair_d, "S": skin, "s": skin_d, "W": "#F4F2EA", "E": "#2A2622", "M": "#B0574A", "T": "#FFFFFF",
           "B": "#9AA0A0", "k": "#7E5A3E"}
    faces = {
        # 太い白い眉、目じりのしわ、ふさふさの口ひげと、白いあごひげ
        "": ["H H H H H H H H", "H h H S S H h H", "H H H S S H H H", "S k S S S S k S",
             "S E W S S W E S", "S S S s s S S S", "H H W W W W H H", "H H H H H H H H"],
        "laugh": ["H H H H H H H H", "H h H S S H h H", "H H H S S H H H", "S k S S S S k S",
                  "S E E S S E E S", "S S S s s S S S", "H W M T T M W H", "H H H H H H H H"],
    }
    return s, pal, faces


def gisele():
    """支配人ジゼル・ノワール（11月23日の直し：大人びた、きちんとした支配人の姿に）。
    黒い仕立ての上着に、紫の胴着と白い襟飾り、金の飾りボタン。黒髪は高くまとめて金の櫛で留める。"""
    s = Skin(True, 113)
    r = s.rng
    hair, hair_d, sheen, hair_l = "#231A2E", "#150F1C", "#4B3466", "#6A4C8C"
    skin, skin_s, skin_d = "#F2D5C4", "#E2BBA8", "#C99A86"
    coat, coat_l, coat_d = "#1F1A24", "#34293E", "#120E16"
    plum, plum_l, plum_d = "#5B2A73", "#7C3E99", "#3F1C52"
    gold, gold_l, gold_d = "#E3BD5A", "#F6DE8E", "#A9873A"
    lace, lace_d = "#F2EEF0", "#C9C2CC"
    gem, gem_l = "#9C4DCC", "#D9A6F2"
    skirt, skirt_l, skirt_d = "#4A1F5E", "#6A2E85", "#321440"
    glove, glove_l = "#16121A", "#2E2636"
    shoe = "#141018"

    def head(face, x, y, w, h):
        if face == "top":
            return noisy(r, sheen if (x + y) % 5 == 0 else hair, 0.04)
        if face == "bottom":
            return noisy(r, hair_d, 0.04)
        if face == "front":
            return skin
        if face == "back":
            if y == 7:
                return noisy(r, hair_d, 0.04)                      # 結い上げた髪の生えぎわ
            return noisy(r, sheen if (x * 3 + y) % 7 == 0 else hair, 0.04)
        # 横：耳の上まで髪。耳もとに金の小さな耳飾り
        if y <= 3 or (face == "right" and x <= 1) or (face == "left" and x >= 6):
            return noisy(r, sheen if (x + y) % 6 == 0 else hair, 0.04)
        if y == 5 and ((face == "right" and x == 3) or (face == "left" and x == 4)):
            return gold
        return skin_s if y == 7 else skin
    s.head(head)

    def hat(face, x, y, w, h):
        # 高くまとめた髪（頭のうしろの上に髷）と、金の櫛。前は流した前髪の厚み
        if face == "top":
            if 2 <= x <= 5 and y >= 4:
                return noisy(r, hair_l if (x + y) % 3 == 0 else sheen, 0.04)   # 髷の上の照り
            return None
        if face == "bottom":
            return None
        if face == "back":
            if 2 <= x <= 5 and 1 <= y <= 4:
                if y == 2 and x in (2, 5):
                    return gold_l                                  # 櫛の両端
                if y == 2:
                    return gold                                    # 金の櫛
                return noisy(r, sheen if (x + y) % 2 else hair, 0.04)
            return None
        if face == "front":
            if y == 1 and 1 <= x <= 5:
                return noisy(r, sheen if x % 2 else hair, 0.04)    # 前髪の厚み
            if y == 2 and 4 <= x <= 6:
                return noisy(r, hair, 0.04)                        # 右へ流した前髪
            return None
        if face in ("right", "left") and y <= 2 and (x >= 4 if face == "right" else x <= 3):
            return noisy(r, hair, 0.04)                            # 耳の上へ流した髪
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face == "front":
            if y == 0:
                return lace if 3 <= x <= 4 else (coat_l if x in (1, 6) else coat)      # 襟もと
            if 1 <= y <= 3 and 3 <= x <= 4:
                if y == 2 and x == 3:
                    return gem                                     # 紫の石のブローチ
                if y == 2 and x == 4:
                    return gem_l
                return lace if (x + y) % 2 else lace_d            # 白い襟飾り（ひだ）
            if 1 <= y <= 3 and x in (2, 5):
                return plum_l                                      # 胴着の縁
            if 4 <= y <= 7 and 2 <= x <= 5:
                if x in (2, 5) and y in (4, 6):
                    return gold                                    # 二列の金ボタン
                return noisy(r, plum if x in (3, 4) else plum_d, 0.03)   # 紫の胴着
            if y == 8:
                return gold_d if 2 <= x <= 5 else gold             # 腰の金の飾り帯
            if y >= 9 and 2 <= x <= 5:
                return noisy(r, skirt_l if x in (3, 4) and y == 9 else skirt, 0.03)  # 上着の合わせから見えるスカート
            # 黒い上着（左右）。肩と縁に明るい面
            if x in (1, 6) and y <= 7:
                return coat_l
            if y == 11:
                return gold_d                                      # 上着のすその金の縁
            return noisy(r, coat, 0.03)
        if face == "back":
            if y == 8:
                return gold
            if y >= 9:
                return noisy(r, coat_d if x in (3, 4) else coat, 0.03)   # 上着のすその切れ込み
            if x in (3, 4) and 2 <= y <= 7:
                return coat_l                                      # 背中の縫い目
            return noisy(r, coat, 0.03)
        if face == "top":
            return coat_l if x in (0, 7) else coat
        if face == "bottom":
            return skirt_d
        if y == 8:
            return gold
        return noisy(r, coat_l if y <= 1 else coat, 0.03)
    s.body(body)

    def arm(face, x, y, w, h):
        if face == "top":
            return gold if y in (0, 3) else coat_l                  # 肩の金の飾り縁
        if face == "bottom":
            return glove
        if y == 0:
            return gold
        if y <= 5:
            return noisy(r, coat_l if (face == "front" and x == 0) else coat, 0.03)
        if y == 6:
            return plum_l                                          # 袖口の紫
        if y == 7:
            return gold                                            # 袖口の金
        return glove_l if (face == "front" and x == 1) else glove  # 黒い長い手袋（照り）
    s.arm("right", arm)
    s.arm("left", arm)

    def leg(face, x, y, w, h):
        if face == "top":
            return skirt_d
        if face == "bottom":
            return shoe
        if y >= 10:
            if y == 10 and face == "front" and x == 1:
                return gold                                        # 靴の金の留め金
            return shoe
        if y == 9:
            return gold_d                                          # すその金の縁
        # 長いスカート：たてのひだ（明るい・暗いの縞）
        if face == "front":
            return noisy(r, skirt_l if x == 1 else (skirt_d if x == 3 else skirt), 0.03)
        return noisy(r, skirt_d if x % 2 else skirt, 0.03)
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "h": sheen, "S": skin, "s": skin_s, "B": "#5A3A50", "L": "#1A1020", "E": "#6B3FA0",
           "M": "#A8283C", "m": "#7A1A2C", "D": "#4A3040"}
    faces = {
        # 細い眉、切れ長の目（濃いまつげと紫の瞳）、鼻すじの影、閉じた赤い唇、左の目もとのほくろ
        "": ["H H h H H H H H", "H h H H H h H H", "H S S S S S S H", "S B B S S B B S",
             "S L E S S E L S", "S s S S s S D S", "S S S M M S S S", "S S S S S S S S"],
        # 目を細めた笑い（口もとだけ品よくほころぶ）
        "laugh": ["H H h H H H H H", "H h H H H h H H", "H S S S S S S H", "S B B S S B B S",
                  "S L L S S L L S", "S s S S s S D S", "S S m M M m S S", "S S S S S S S S"],
    }
    return s, pal, faces


def petra():
    s = Skin(True, 131)
    r = s.rng
    hair, hair_d = "#B8673A", "#8E4A28"
    skin, skin_d = "#F2CFB4", "#DDB096"
    cap, cap_d = "#F6F4EE", "#D9D5CA"
    shirt, shirt_d = "#F0E6D2", "#D6C9AE"
    apron, apron_d, apron_l = "#E2822E", "#B9661F", "#F2A24E"
    skirt, skirt_d = "#5B3A2A", "#3F281C"
    boot = "#4A3324"

    def head(face, x, y, w, h):
        if face == "top":
            return noisy(r, hair, 0.05)
        if face == "bottom":
            return noisy(r, hair_d, 0.05)
        if face == "front":
            return skin
        if face == "back":
            return noisy(r, hair if y < 7 else hair_d, 0.05)       # うしろで結んだ髪
        if y <= 2 or (face == "right" and x <= 1) or (face == "left" and x >= 6):
            return noisy(r, hair, 0.05)
        return skin
    s.head(head)

    def hat(face, x, y, w, h):
        # 白い料理人の帽子（低い形）と、うしろで結んだ髪の房
        if face == "top":
            return noisy(r, cap, 0.03)
        if face == "bottom":
            return None
        if y <= 1:
            return noisy(r, cap if y == 0 else cap_d, 0.03)
        if face == "back" and 2 <= y <= 6 and 3 <= x <= 4:
            return noisy(r, hair_d, 0.05)                          # 髪の房
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face == "front":
            if y <= 1 and 2 <= x <= 5:
                return skin if y == 0 else shirt
            if 1 <= x <= 6 and y >= 2:
                if y == 5:
                    return apron_d                                 # 前かけのひも
                if y in (8, 9) and x in (2, 5):
                    return apron_l                                 # ポケット
                return noisy(r, apron, 0.04)                       # 橙の前かけ（料理屋の色）
            return noisy(r, shirt, 0.04)
        if face == "back":
            if y == 5:
                return apron_d
            return noisy(r, shirt if y < 10 else shirt_d, 0.04)
        if face in ("top", "bottom"):
            return shirt_d
        return noisy(r, shirt, 0.04) if y != 5 else apron_d
    s.body(body)

    def arm(face, x, y, w, h):
        if face == "top":
            return shirt
        if face == "bottom":
            return skin_d
        if y <= 4:
            return noisy(r, shirt, 0.04)                           # まくった白い袖
        if y == 5:
            return shirt_d
        return noisy(r, skin, 0.04)
    s.arm("right", arm)
    s.arm("left", arm)

    def leg(face, x, y, w, h):
        if face == "top":
            return skirt_d
        if face == "bottom":
            return boot
        if y <= 6:
            return noisy(r, skirt if (x + y) % 4 else skirt_d, 0.04)
        if y >= 10:
            return boot
        return noisy(r, "#3A2A20", 0.04)
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "h": hair_d, "S": skin, "s": skin_d, "W": "#FFFFFF", "E": "#3C5A2A", "L": "#3A2418", "M": "#C8504A",
           "T": "#FFFFFF", "P": "#F0A8A0", "F": "#D8A070"}
    faces = {
        # 明るい緑の目、そばかす、にこやかな口
        "": ["H H H H H H H H", "H h S S S S h H", "S L L S S L L S", "S W E S S E W S",
             "S F S S S S F S", "S P S s s S P S", "S S S M M S S S", "S S S S S S S S"],
        "laugh": ["H H H H H H H H", "H h S S S S h H", "S S S S S S S S", "S L L S S L L S",
                  "S F S S S S F S", "S P S s s S P S", "S S M T T M S S", "S S S M M S S S"],
    }
    return s, pal, faces


def yuno():
    """祈願所の巫女ユノ（11月27日。塔の入口の広間で、階ごとの祈願＝ガチャを引かせる【補完】）。
    銀の長い髪を、金の星の髪飾りで留める。白い衣に、塔の色（水色）の帯と袖の飾り紐、肩に金の縁。白い長い袴と、白い足袋。
    """
    s = Skin(True, 177)
    r = s.rng
    hair, hair_d, hair_l = "#D9DDE6", "#AEB3C2", "#F2F4F8"
    skin, skin_d = "#F4D8C2", "#DFBCA4"
    robe, robe_d, robe_l = "#F4F3EE", "#D8D6CE", "#FFFFFF"
    sash, sash_d = "#6FC4EC", "#3E8FC2"
    gold, gold_d = "#E2B65A", "#B88A34"
    hakama, hakama_d = "#ECEBE5", "#C9C7BF"
    tabi = "#F8F8F8"

    def head(face, x, y, w, h):
        if face == "top":
            return noisy(r, hair if (x + y) % 5 else hair_l, 0.04)
        if face == "bottom":
            return noisy(r, hair_d, 0.04)
        if face == "front":
            return skin
        if face == "back":
            return noisy(r, hair if (x + y) % 4 else hair_d, 0.04)        # 長い銀の髪
        if y <= 2 or (face == "right" and x <= 2) or (face == "left" and x >= 5):
            return noisy(r, hair, 0.04)
        return skin
    s.head(head)

    def hat(face, x, y, w, h):
        # 金の星の髪飾り（右の横）と、前髪のひと房
        if face == "right" and 1 <= y <= 3 and 2 <= x <= 4:
            return gold if (x, y) != (3, 2) else "#FFF2C0"
        if face == "front" and y == 1 and x in (0, 7):
            return hair
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face == "front":
            if y == 0 and 3 <= x <= 4:
                return skin
            if y <= 1 and x in (2, 5):
                return gold                                            # 衿の金の縁
            if 6 <= y <= 7:
                return sash if y == 6 else sash_d                      # 水色の帯
            if y >= 8 and x in (3, 4):
                return noisy(r, sash, 0.04)                            # 帯の結びの垂れ
            return noisy(r, robe if x not in (0, 7) else robe_d, 0.03)
        if face == "back":
            if 6 <= y <= 7:
                return sash if y == 6 else sash_d
            if 2 <= y <= 9 and 3 <= x <= 4:
                return noisy(r, hair, 0.04)                            # 背に落ちる髪
            return noisy(r, robe, 0.03)
        if face in ("top", "bottom"):
            return robe_d
        if 6 <= y <= 7:
            return sash if y == 6 else sash_d
        return noisy(r, robe, 0.03)
    s.body(body)

    def arm(face, x, y, w, h):
        if face == "top":
            return gold if x in (0, 2) else robe
        if face == "bottom":
            return skin_d
        if y == 0:
            return gold                                                # 肩の金の縁
        if y >= 10:
            return skin                                                # 手
        if y in (7, 8):
            return sash if y == 7 else robe_l                          # 袖の水色の飾り紐
        return noisy(r, robe if y < 9 else robe_d, 0.03)               # 広い白い袖
    s.arm("right", arm)
    s.arm("left", arm)

    def leg(face, x, y, w, h):
        if face == "top":
            return hakama_d
        if face == "bottom":
            return tabi
        if y >= 11:
            return tabi
        return noisy(r, hakama if (x + y) % 5 else hakama_d, 0.03)    # 白い長い袴
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "h": hair_d, "S": skin, "s": skin_d, "W": "#FFFFFF", "E": "#4A8FC8", "L": "#5A6070", "M": "#D46A78",
           "T": "#FFFFFF", "P": "#F2B4B0", "G": gold}
    faces = {
        # 水色の目、静かにほほえむ口
        "": ["H H H H H H H H", "H h S S S S h H", "S L L S S L L S", "S W E S S E W S",
             "S S S S S S S S", "S P S s s S P S", "S S S M M S S S", "S S S S S S S S"],
        "smile": ["H H H H H H H H", "H h S S S S h H", "S S S S S S S S", "S L L S S L L S",
                  "S S S S S S S S", "S P S s s S P S", "S S M S S M S S", "S S S M M S S S"],
    }
    return s, pal, faces


def berta():
    """防具工房の親方ベルタ・オークス（12月20日）。40代。寡黙で几帳面な甲冑師。寸法に厳しい（首に巻き尺）。
    焦げ茶の髪に白髪まじり、うしろで固く結った髷。灰青のシャツに、赤い縁の厚い革の前かけ。左の腕に鋼の腕甲、右の腕に革の巻き。"""
    s = Skin(True, 211)
    r = s.rng
    hair, hair_d, gray = "#4A3328", "#33231B", "#8E8983"
    skin, skin_d = "#E2B492", "#C79472"
    shirt, shirt_d, shirt_l = "#5E6B7A", "#46505C", "#76849A"
    apron, apron_d, apron_l = "#5C4232", "#3F2C21", "#7A5A44"
    red, red_d = "#A3322C", "#7A221E"
    tape, tape_d, tick = "#E8C84A", "#C2A236", "#3A3020"
    steel, steel_d, steel_l, rivet = "#9AA3AD", "#6E7680", "#D0D7DE", "#5A6068"
    wrap, wrap_d = "#8A6646", "#6A4C34"
    pants, pants_d = "#3E3833", "#2C2723"
    boot, boot_d = "#2E2420", "#1E1814"

    def head(face, x, y, w, h):
        if face == "top":
            return noisy(r, gray if (x * 5 + y * 3) % 11 == 0 else hair, 0.05)    # 白髪まじり
        if face == "bottom":
            return noisy(r, hair_d, 0.05)
        if face == "front":
            return skin
        if face == "back":
            return noisy(r, gray if (x * 3 + y * 5) % 13 == 0 else hair, 0.05)
        # 横：こめかみから耳の上へ、きっちりなでつけた髪
        if y <= 1 or (face == "right" and x <= 1) or (face == "left" and x >= 6):
            return noisy(r, gray if (x + y) % 7 == 0 else hair, 0.05)
        return skin_d if y == 7 else skin
    s.head(head)

    def hat(face, x, y, w, h):
        # うしろで固く結った髷（頭のうしろの下。角を落として丸く）に、鋼の留め針を一本横に通す
        if face == "back" and y == 4 and x in (1, 6):
            return steel_l                                          # 留め針の両端
        if face == "back" and 2 <= x <= 5 and 3 <= y <= 6:
            if y in (3, 6) and x in (2, 5):
                return None
            if y == 4:
                return steel                                        # 留め針
            if (x, y) in ((3, 3), (4, 5)):
                return noisy(r, hair, 0.04)                         # 髷の照り
            return noisy(r, gray if (x, y) == (2, 5) else hair_d, 0.05)
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face == "front":
            # 首にかけた巻き尺（胸の両わきへ垂れる。目盛りの黒い点）
            if x in (2, 5) and y <= 6:
                return tick if y % 2 == 1 and y >= 2 else (tape if y < 6 else tape_d)
            if y <= 1:
                return skin if 3 <= x <= 4 and y == 0 else shirt_l if x in (3, 4) else shirt   # 襟もと
            # 厚い革の前かけ（赤い縁。胸当てから下まで）
            if 2 <= y and 1 <= x <= 6:
                if x in (1, 6):
                    return red if y >= 3 else shirt
                if y == 8:
                    return apron_d                                  # 腰のひも
                if y == 9 and x == 3:
                    return steel_l                                  # ひもの金具
                return noisy(r, apron_l if y == 2 else apron, 0.05)
            return noisy(r, shirt, 0.04)
        if face == "back":
            if y == 0 and 2 <= x <= 5:
                return tape                                         # うなじにかかった巻き尺
            if y == 8:
                return apron_d                                      # 前かけのひも（背中で結ぶ）
            if x in (2, 5) and y <= 7:
                return red_d                                        # 前かけの肩ひも
            return noisy(r, shirt if y < 10 else shirt_d, 0.04)
        if face == "top":
            return tape if 2 <= x <= 5 and y in (1, 2) else shirt
        if face == "bottom":
            return apron_d
        if y == 8:
            return apron_d
        return noisy(r, shirt, 0.04)
    s.body(body)

    def arm_right(face, x, y, w, h):
        if face == "top":
            return shirt
        if face == "bottom":
            return skin_d
        if y <= 3:
            return noisy(r, shirt, 0.04)                            # まくった袖
        if y == 4:
            return shirt_d
        if 7 <= y <= 9:
            return wrap if (x + y) % 2 else wrap_d                  # 手首の革の巻き
        return noisy(r, skin, 0.04)
    s.arm("right", arm_right)

    def arm_left(face, x, y, w, h):
        if face == "top":
            return shirt
        if face == "bottom":
            return skin_d
        if y <= 3:
            return noisy(r, shirt, 0.04)
        if y == 4:
            return shirt_d
        if 5 <= y <= 9:
            # 鋲を打った鋼の腕甲（騎士団の鎧を打っていた名残り）
            if face == "front" and y in (5, 9) and x in (0, 2):
                return rivet
            if y == 5:
                return steel_l
            return steel_d if y == 9 else noisy(r, steel, 0.03)
        return noisy(r, skin, 0.04)
    s.arm("left", arm_left)

    def leg(face, x, y, w, h):
        if face == "top":
            return pants_d
        if face == "bottom":
            return boot_d
        if y >= 8:
            if y == 11 and face == "front":
                return steel_d                                      # 鉄の先芯の入った長靴
            return noisy(r, boot, 0.04)
        return noisy(r, pants if y != 7 else pants_d, 0.04)
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "h": gray, "S": skin, "s": skin_d, "B": "#2E211A", "W": "#F2EEE8", "E": "#5A6E80", "L": "#2A2420",
           "M": "#A0625A", "m": "#82483F", "C": "#C9926F"}
    faces = {
        # まっすぐな眉と眉間の小さなしわ、灰色の切れ長の目、きゅっと結んだ口
        "": ["H H h H H H H H", "H h S S S S h H", "S B B C S B B S", "S W E S S E W S",
             "S S S s s S S S", "S S S S S S S S", "S S S m m S S S", "S S S S S S S S"],
        # めったに見せない、口もとだけのほほえみ
        "smile": ["H H h H H H H H", "H h S S S S h H", "S B B S S B B S", "S W E S S E W S",
                  "S S S s s S S S", "S S S S S S S S", "S S M S S M S S", "S S S M M S S S"],
    }
    return s, pal, faces


def aurelian():
    """装飾工房の主オーレリアン・ヴェイル（12月20日）。30代。物腰の柔らかな結晶細工師。宝石と古代結晶の目利き。
    肩までの銀に近い薄紫の髪を水色のリボンでうしろに結ぶ。右目に金縁の片眼鏡。白いシャツに水色のタイとアメジストの留め石、
    紫の胴着に金のボタン。"""
    s = Skin(False, 233)
    r = s.rng
    hair, hair_d, hair_l = "#CFC6E0", "#A79DBF", "#EEE9F6"
    ribbon, ribbon_d = "#6FC4EC", "#3E8FC2"
    skin, skin_d = "#F2D8C6", "#DDBBA6"
    shirt, shirt_d = "#F4F2EE", "#D9D5CC"
    tie, tie_d = "#7FC8E8", "#4F9CC4"
    gem, gem_l = "#9C6ADB", "#D2B4F4"
    vest, vest_d, vest_l = "#4E3A78", "#3A2A5A", "#6A54A0"
    stitch = "#8FB8E0"
    gold, gold_d = "#E2C15E", "#B8953A"
    pants, pants_d = "#3A3C48", "#2A2C36"
    shoe, shoe_d = "#5A4030", "#3E2C20"

    def head(face, x, y, w, h):
        if face == "top":
            return noisy(r, hair_l if (x + y) % 5 == 0 else hair, 0.04)
        if face == "bottom":
            return noisy(r, hair_d, 0.04)
        if face == "front":
            return skin
        if face == "back":
            return noisy(r, hair if (x + y) % 4 else hair_d, 0.04)
        # 横：耳をおおう、やわらかな髪
        if y <= 2 or (face == "right" and x <= 2) or (face == "left" and x >= 5):
            return noisy(r, hair_l if (x * 3 + y) % 7 == 0 else hair, 0.04)
        return skin
    s.head(head)

    def hat(face, x, y, w, h):
        # 横に流した前髪のひと房、肩までの毛先（横）、うしろで結んだ髪と水色のリボン
        if face == "front" and y == 1 and 4 <= x <= 7:
            return noisy(r, hair if x % 2 else hair_l, 0.04)
        if face in ("right", "left") and y >= 4:
            back_side = (face == "right" and x <= 2) or (face == "left" and x >= 5)
            return noisy(r, hair if (x + y) % 3 else hair_d, 0.04) if back_side else None
        if face == "back" and 3 <= x <= 4 and y >= 4:
            if y == 5:
                return ribbon if x == 3 else ribbon_d
            return noisy(r, hair_d if y == 7 else hair, 0.04)
        return None
    s.hat(hat)

    def body(face, x, y, w, h):
        if face == "front":
            if y <= 3 and 3 <= x <= 4:
                if y == 2:
                    return gem if x == 3 else gem_l                # アメジストの留め石
                return tie if y < 3 else tie_d                     # 水色のタイ
            if y <= 1 and x in (2, 5):
                return shirt                                       # シャツの襟
            if y >= 10:
                if y == 10:
                    return gold if 3 <= x <= 4 else "#4A3628"     # ベルトと金の留め金
                return noisy(r, pants, 0.03)
            if x in (2, 5):
                return stitch if y % 3 == 1 else vest_l            # 胴着の縁の刺繍
            if 3 <= x <= 4:
                if x == 4 and y in (4, 6, 8):
                    return gold                                    # 金のボタン
                return noisy(r, vest, 0.03)
            return noisy(r, vest_d if x in (0, 7) else vest, 0.03)
        if face == "back":
            if y <= 2 and 3 <= x <= 4:
                return noisy(r, hair, 0.04)                        # 背にかかる結んだ髪の毛先
            if y >= 10:
                return "#4A3628" if y == 10 else noisy(r, pants, 0.03)
            if x in (1, 6) and 2 <= y <= 8 and y % 3 == 2:
                return stitch                                      # 背の刺繍（両わきの小さな菱）
            return noisy(r, vest, 0.03)
        if face == "top":
            return vest_d if x in (0, 7) else shirt
        if face == "bottom":
            return pants_d
        if y >= 10:
            return "#4A3628" if y == 10 else noisy(r, pants, 0.03)
        return noisy(r, vest_d, 0.03)
    s.body(body)

    def arm(face, x, y, w, h):
        if face == "top":
            return shirt
        if face == "bottom":
            return skin_d
        if y == 8:
            return vest                                            # 紫の袖口
        if y == 9:
            return tie if face == "front" and x in (1, 2) else shirt_d   # 水色の結晶の腕輪
        if y >= 10:
            return noisy(r, skin, 0.03)
        return noisy(r, shirt if (x + y) % 6 else shirt_d, 0.03)    # 白いシャツの袖
    s.arm("right", arm)
    s.arm("left", arm)

    def leg(face, x, y, w, h):
        if face == "top":
            return pants_d
        if face == "bottom":
            return shoe_d
        if y >= 10:
            return shoe if y == 10 else shoe_d
        return noisy(r, pants_d if (face == "front" and x == 3) else pants, 0.03)   # ズボンの折り目
    s.leg("right", leg)
    s.leg("left", leg)
    pal = {"H": hair, "h": hair_d, "S": skin, "s": skin_d, "B": "#9A8FB4", "W": "#FFFFFF", "E": "#7A58B0", "G": gold,
           "g": gold_d, "l": "#DDF2F8", "L": "#5A4E6E", "M": "#C27A80"}
    faces = {
        # やさしい眉、すみれ色の目。右目（絵の左）に金縁の片眼鏡と、ほおへ垂れる細い鎖
        "": ["H H H H H H H H", "H h H H h H H H", "H G G S S B B H", "G l E G S E W S",
             "S G G S S S S S", "S g S s s S S S", "S S S M M S S S", "S S S S S S S S"],
        # 目を細めた、やわらかな笑み
        "smile": ["H H H H H H H H", "H h H H h H H H", "H G G S S B B H", "G L L G S L L S",
                  "S G G S S S S S", "S g S s s S S S", "S S M S S M S S", "S S S M M S S S"],
    }
    return s, pal, faces


NPCS = {"pokka": pokka, "gisele": gisele, "petra": petra, "yuno": yuno, "berta": berta, "aurelian": aurelian}


def build(root, only=None):
    written = []
    for name, maker in NPCS.items():
        if only and name not in only:
            continue
        skin, pal, faces = maker()
        for expression, rows in faces.items():
            skin.face(rows, pal)
            path = os.path.join(root, "textures", "entity", "npc", name + ("_" + expression if expression else "") + ".png")
            skin.save(path)
            written.append(path)
    return written


if __name__ == "__main__":
    only = None
    if "--only" in sys.argv:
        only = set(sys.argv[sys.argv.index("--only") + 1].split(","))
    paths = build(ROOT, only)
    if "--preview" in sys.argv:
        preview(paths, sys.argv[sys.argv.index("--preview") + 1])
    print("\n".join(paths))
