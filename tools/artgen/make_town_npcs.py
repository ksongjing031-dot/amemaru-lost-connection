"""12月21日：設計書にいたのに街にいなかったNPCと、カジノの前の「酒に飲まれたギャンブラー」の見た目（プレイヤーと同じ形の 64×64 の
スキン）を作る。

11月23日に決定：重要なNPCでも、見た目はそれほどこだわらなくてよい。人の形のスキンと顔の絵で見分けられれば十分。形の作り方は
tools/artgen/make_npc_skins.py の Skin を使い、髪型・かぶり物・服・前かけ・ひげ・眼鏡を組み合わせる「街の人の型」（person）で描く。
色と形は【補完】。

使い方: python3 tools/artgen/make_town_npcs.py [--only harvey,marta] [--preview 出力.png]

作るもの：textures/entity/npc/<名前>.png と、表情の差分 <名前>_<表情>.png（顔の正面だけが違う）
  Phase 0-A 8章「補完したNPC」（施設の担当）：
  harvey（ハーヴィ・クロウ。倉庫番。60代。几帳面な金庫番。ガルドの騎士団時代の会計係。【補完】なでつけた灰色の髪と口ひげ、
          金縁の丸眼鏡、白いシャツに黒い胴着と金の鎖（倉庫の鍵の輪）、袖の赤い留め帯、濃い灰色のズボン。表情 smile）
  marta（マルタ・ポム。雑貨屋の店主。50代。世話好き。ペトラの母。【補完】赤茶の髪をまとめて緑の三角巾、緑の服に白い前かけ、
         まくった袖、ペトラと同じ緑の目、赤いほお。表情 laugh）
  fin（フィン・ロッソ。市場監督。20代。数字が好きな若い商人。【補完】赤い髪（ロッソ）、市場監督の小屋の日よけの色（黄と橙）の
       しまの胴着、耳にはさんだ鉛筆、そばかす。表情 grin）
  tina（ティナ。教会の見習い。15歳。人見知り。セレナを尊敬。【補完】明るい茶の短い髪に白い頭巾、白い見習いの衣と水色の帯、
        青い目、困った眉。表情 smile）
  12月21日のご指示：
  gambler（酒に飲まれたギャンブラー。カジノの前の常連。【補完】ぼさぼさの黒髪と無精ひげ、赤い鼻、とろんとした目、ゆるめた赤い
           蝶ネクタイ、しわの寄ったえんじの胴着に、くたびれた生成りのシャツ、胸のポケットのカード。表情 drunk〈目を閉じて赤い顔〉）
  商店街の12軒の店の人とギルドの酒場の主人（名前・人物・見た目は【補完】。tools/datagen/build_town_npcs.py）：
  hanna（パン屋）・tomas（八百屋）・rosalie（薬屋）・gordon（道具屋）・luca（ろうそくと灯り）・sophie（布と仕立て）・
  boris（肉と燻製）・hermann（本と地図）・nico（革と鞄）・lene（花と種）・oscar（金物屋）・yasmina（茶と香辛料）・gustav（ギルドの酒場）
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_npc_skins import Skin, noisy  # noqa: E402
from PIL import Image  # noqa: E402

ROOT = "src/main/resources/assets/amemaru"

# 肌の色（明るい・ふつう・日焼け・浅黒い）
SKIN = {"fair": ("#F2D8C6", "#DDBBA6"), "light": ("#EBC9AE", "#D2AC90"), "tan": ("#D9A47E", "#BC8762"),
        "brown": ("#B47B55", "#94603F")}


def person(seed, slim, p):
    """街の人の型。p の項目（ないものは使わない）：

    skin（SKIN の名前）・hair / hair_d / hair_l（髪の色）・style（short・slick・messy・long・bob・bun・ponytail・braids・bald）・
    beard（None・mustache・full・stubble・goatee）・beard_c（ひげの色。なければ髪の色）・
    head（None か (種類, 色, 色2)：cap・kerchief・veil・beret・wrap・band）・
    top / top_d（上着）・shirt（えりもと・袖の下のシャツ）・vest / vest_d（胴着。None なら上着だけ）・
    apron / apron_d / apron_kind（full・waist）・belt（帯の色）・sleeves（long・rolled・short）・cuff（袖口の色）・
    skirt（True なら足は裾の色）・legs / legs_d・shoes / shoes_d・
    extra(s, r, part, face, x, y)（ほかの細かい絵。色を返すと上書き）
    """
    s = Skin(slim, seed)
    r = s.rng
    sk, sk_d = SKIN[p.get("skin", "light")]
    hair, hair_d = p["hair"], p.get("hair_d", p["hair"])
    hair_l = p.get("hair_l", hair)
    style = p.get("style", "short")
    beard = p.get("beard")
    beard_c = p.get("beard_c", hair)
    head = p.get("head")
    top, top_d = p["top"], p.get("top_d", p["top"])
    shirt = p.get("shirt", top)
    vest, vest_d = p.get("vest"), p.get("vest_d", p.get("vest"))
    apron, apron_d = p.get("apron"), p.get("apron_d", p.get("apron"))
    apron_kind = p.get("apron_kind", "full")
    belt = p.get("belt")
    sleeves = p.get("sleeves", "long")
    cuff = p.get("cuff")
    skirt = p.get("skirt", False)
    legs, legs_d = p["legs"], p.get("legs_d", p["legs"])
    shoes, shoes_d = p["shoes"], p.get("shoes_d", p["shoes"])
    extra = p.get("extra")
    hc = head[1] if head else None
    hc2 = head[2] if head and len(head) > 2 else hc

    def ex(part, face, x, y):
        return extra(s, r, part, face, x, y) if extra else None

    def hairpx(x, y):
        return noisy(r, hair_l if (x * 3 + y) % 7 == 0 else (hair if (x + y) % 4 else hair_d), 0.04)

    # ---- 頭
    def head_fn(face, x, y, w, h):
        e = ex("head", face, x, y)
        if e is not None:
            return e
        if face == "bottom":
            return noisy(r, beard_c if beard in ("full",) else sk_d, 0.04)
        if face == "top":
            if style == "bald":
                return noisy(r, sk if 2 <= x <= 5 and 1 <= y <= 6 else hair, 0.04)
            return hairpx(x, y)
        if face == "front":
            return sk
        # 横の面：右の面は x=0 がうしろ・x=7 が前、左の面は x=0 が前・x=7 がうしろ
        back_side = (face == "right" and x <= 2) or (face == "left" and x >= 5)
        front_edge = (face == "right" and x >= 6) or (face == "left" and x <= 1)
        if face == "back":
            if style == "bald":
                return hairpx(x, y) if 2 <= y <= 6 else noisy(r, sk, 0.04)
            if style in ("short", "slick", "messy") and y >= 6:
                return noisy(r, sk_d, 0.04)
            return hairpx(x, y)
        if beard == "full" and y >= 5 and not back_side:
            return noisy(r, beard_c, 0.04)
        if style == "bald":
            # 耳のまわりから、うしろへまわる髪
            return hairpx(x, y) if 2 <= y <= 5 and not front_edge else sk
        if style in ("long", "bob"):
            # 耳をおおう髪。ほおの前のところだけ肌
            return sk if front_edge and 3 <= y <= 7 else hairpx(x, y)
        if style in ("braids", "bun", "ponytail"):
            # うしろへまとめた髪
            return hairpx(x, y) if y <= 2 or back_side else sk
        return hairpx(x, y) if y <= 1 or (back_side and y <= 5) else sk
    s.head(head_fn)

    # ---- 上の層（髪の量・かぶり物）
    def hat_fn(face, x, y, w, h):
        e = ex("hat", face, x, y)
        if e is not None:
            return e
        if head:
            kind = head[0]
            if kind == "cap":
                if face == "top":
                    return noisy(r, hc, 0.05)
                if face == "front" and y == 1:
                    return hc2                                   # つば
                if face in ("right", "left", "back") and y <= 1:
                    return noisy(r, hc, 0.05)
                if face == "front" and y == 0:
                    return noisy(r, hc, 0.05)
            elif kind == "kerchief":
                if face == "top":
                    return noisy(r, hc, 0.05)
                if y <= 1 and face in ("front", "right", "left", "back"):
                    return noisy(r, hc if (x + y) % 3 else hc2, 0.05)
                if face == "back" and 3 <= x <= 4 and y in (2, 3):
                    return hc2                                   # うしろの結び目
            elif kind == "veil":
                if face == "top":
                    return noisy(r, hc, 0.03)
                if face == "front" and y == 0:
                    return noisy(r, hc, 0.03)
                if face == "front" and y == 1 and x in (0, 7):
                    return hc2
                if face in ("right", "left"):
                    return noisy(r, hc, 0.03) if (y <= 1 or (face == "right" and x <= 3) or (face == "left" and x >= 4)) else None
                if face == "back":
                    return noisy(r, hc if y < 7 else hc2, 0.03)
            elif kind == "beret":
                if face == "top":
                    return noisy(r, hc, 0.05)
                if face in ("front", "back", "left", "right") and y == 0:
                    return noisy(r, hc, 0.05)
                if face == "right" and y == 1 and x <= 4:
                    return noisy(r, hc2, 0.05)                    # 横へずらした丸み
            elif kind == "wrap":
                if face == "top":
                    return noisy(r, hc if (x + y) % 3 else hc2, 0.05)
                if (y <= 1 and face == "front") or (y <= 2 and face in ("right", "left", "back")):
                    return noisy(r, hc2 if y == 2 or (face == "front" and y == 1) else hc, 0.05)
                if face == "back" and 2 <= x <= 5 and 3 <= y <= 5:
                    return noisy(r, hc, 0.05)                     # うしろに垂らした布
            elif kind == "band":
                if face in ("front", "right", "left", "back") and y == 1:
                    return hc
        # 髪の量
        if style == "bun":
            if face == "back" and 2 <= x <= 5 and 1 <= y <= 3:
                return noisy(r, hair_d if (x + y) % 3 == 0 else hair, 0.05)
            if face == "top" and 2 <= x <= 5 and y >= 6:
                return noisy(r, hair, 0.05)
        if style == "ponytail":
            if face == "back" and 3 <= x <= 4 and y >= 3:
                return noisy(r, hair if y != 3 else hair_d, 0.05)
        if style == "braids":
            if face in ("right", "left") and y >= 4:
                near_front = (face == "right" and x >= 5) or (face == "left" and x <= 2)
                if near_front and x in (5, 2) or (face == "right" and x == 6) or (face == "left" and x == 1):
                    return noisy(r, hair if y % 2 else hair_d, 0.05)
        if style == "long":
            if face in ("right", "left") and y >= 5:
                back_side = (face == "right" and x <= 3) or (face == "left" and x >= 4)
                return noisy(r, hair if (x + y) % 3 else hair_d, 0.05) if back_side else None
            if face == "back" and y >= 6:
                return noisy(r, hair, 0.05)
        if style == "messy":
            if face == "top" and (x * 5 + y * 3) % 7 == 0:
                return noisy(r, hair_l, 0.05)
            if face == "front" and y == 0 and x in (1, 2, 5):
                return noisy(r, hair, 0.05)
        return None
    s.hat(hat_fn)

    # ---- 体
    def body_fn(face, x, y, w, h):
        e = ex("body", face, x, y)
        if e is not None:
            return e
        if face == "top":
            return top
        if face == "bottom":
            return legs_d
        if face == "front":
            if belt and y == 9:
                return belt
            if y >= 10 and not (apron and apron_kind == "full" and 1 <= x <= 6):
                return noisy(r, legs if not skirt else legs, 0.04)
            if apron and apron_kind == "full":
                if 1 <= x <= 6 and y >= 2:
                    return noisy(r, apron_d if y == 11 else apron, 0.04)
                if y <= 1 and x in (2, 5):
                    return apron_d                               # 肩ひも
            if apron and apron_kind == "waist" and y >= 8 and 1 <= x <= 6:
                return noisy(r, apron_d if y == 8 else apron, 0.04)
            if y <= 1 and 3 <= x <= 4:
                return shirt                                     # えりもと
            if vest:
                if 3 <= x <= 4:
                    return noisy(r, shirt, 0.03)
                return noisy(r, vest_d if x in (0, 7) else vest, 0.04)
            return noisy(r, top_d if x in (0, 7) else top, 0.04)
        if face == "back":
            if belt and y == 9:
                return belt
            if y >= 10:
                return noisy(r, legs, 0.04)
            if apron and y == (6 if apron_kind == "full" else 9) and 2 <= x <= 5:
                return apron_d                                   # うしろの結び目
            if apron and apron_kind == "full" and y <= 5 and x in (2, 5):
                return apron_d
            return noisy(r, vest if vest else top, 0.04)
        # 横
        if belt and y == 9:
            return belt
        if y >= 10:
            return noisy(r, legs, 0.04)
        return noisy(r, vest_d if vest else top_d, 0.04)
    s.body(body_fn)

    # ---- 腕
    def arm_fn(face, x, y, w, h):
        e = ex("arm", face, x, y)
        if e is not None:
            return e
        if face == "top":
            return top if not vest else shirt
        if face == "bottom":
            return sk_d
        sleeve = shirt if vest else top
        end = {"long": 9, "rolled": 3, "short": 2}[sleeves]
        if y <= end:
            return noisy(r, sleeve, 0.04)
        if y == end + 1 and sleeves != "long":
            return noisy(r, shirt if sleeves == "rolled" else sleeve, 0.04)
        if y == end + 1 and cuff:
            return cuff
        return noisy(r, sk, 0.04)
    s.arm("right", arm_fn)
    s.arm("left", arm_fn)

    # ---- 足
    def leg_fn(face, x, y, w, h):
        e = ex("leg", face, x, y)
        if e is not None:
            return e
        if face == "top":
            return legs_d
        if face == "bottom":
            return shoes_d
        if y >= 10:
            return noisy(r, shoes if y == 10 else shoes_d, 0.04)
        if skirt and y <= 7:
            return noisy(r, legs if y < 7 else legs_d, 0.04)
        if skirt:
            return noisy(r, legs_d, 0.04)
        return noisy(r, legs, 0.04)
    s.leg("right", leg_fn)
    s.leg("left", leg_fn)

    # 前かけは足の上まで（全体の前かけ）
    if apron and apron_kind == "full":
        def apron_leg(face, x, y, w, h):
            if face == "front" and y <= 3:
                return noisy(r, apron if y < 3 else apron_d, 0.04)
            return None
        s.leg("right", apron_leg, layer=True)
        s.leg("left", apron_leg, layer=True)
    return s


def face_rows(hair_row, brows, eyes, mid, mouth, chin):
    """顔の正面（8×8）の行を組む。どれも空白で区切った8文字。"""
    return [hair_row[0], hair_row[1], brows, eyes, mid, chin[0], mouth, chin[1]]


# ================================================================ 施設の担当（Phase 0-A）
def harvey():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front":
            if x == 2 and y in (4, 5):
                return "#E2C15E"                                   # 金の鎖（倉庫の鍵の輪）
            if x == 1 and y == 6:
                return "#C9A64E"
            if 3 <= x <= 4 and y == 1:
                return "#3A2A2A"                                   # 黒い細いタイ
        if part == "arm" and face in ("front", "right", "left", "back") and y == 3:
            return "#A8323A"                                       # 袖の赤い留め帯
        return None
    s = person(311, False, {
        "skin": "fair", "hair": "#A9A9A4", "hair_d": "#7E7E79", "hair_l": "#CFCFC9", "style": "slick", "beard": "mustache",
        "top": "#F2F0EA", "top_d": "#D8D4CA", "shirt": "#F2F0EA", "vest": "#26262C", "vest_d": "#18181C",
        "legs": "#45464E", "legs_d": "#33343A", "shoes": "#2A221E", "shoes_d": "#1A1512", "extra": extra})
    pal = {"H": "#A9A9A4", "h": "#7E7E79", "S": "#F2D8C6", "s": "#DDBBA6", "G": "#D8B550", "W": "#FFFFFF", "E": "#4A5A6A",
           "B": "#8E8E88", "M": "#A9A9A4", "m": "#9C6A5E", "L": "#B88A70"}
    faces = {
        # なでつけた灰色の髪、金縁の丸眼鏡、整えた口ひげ
        "": ["H H H H H H h H", "H h H H H H H H", "S B B S S B B S", "G W E G G E W G", "S G G s s G G S",
             "S S M M M M S S", "S S S m m S S S", "S S S S S S S S"],
        # 目を細めたおだやかな笑み
        "smile": ["H H H H H H h H", "H h H H H H H H", "S B B S S B B S", "G L L G G L L G", "S G G s s G G S",
                  "S S M M M M S S", "S S m S S m S S", "S S S m m S S S"],
    }
    return s, pal, faces


def marta():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and 2 <= x <= 5 and y == 6:
            return "#D9D2C2"                                       # 前かけのポケット
        return None
    s = person(523, True, {
        "skin": "light", "hair": "#9C4A2C", "hair_d": "#7A3820", "hair_l": "#B86444", "style": "bun",
        "head": ("kerchief", "#4E8A4A", "#3A6A38"),
        "top": "#4E8A4A", "top_d": "#3E7038", "shirt": "#F0E8D8",
        "apron": "#F4F0E6", "apron_d": "#D8D0C0", "apron_kind": "full", "sleeves": "rolled",
        "skirt": True, "legs": "#4E8A4A", "legs_d": "#3E7038", "shoes": "#6A4A30", "shoes_d": "#4E3622", "extra": extra})
    pal = {"H": "#9C4A2C", "h": "#7A3820", "S": "#EBC9AE", "s": "#D2AC90", "K": "#4E8A4A", "W": "#FFFFFF", "E": "#3E8A4A",
           "B": "#7A3820", "R": "#E28C80", "M": "#B04A40", "m": "#A05A4A", "T": "#FFFFFF"}
    faces = {
        # 三角巾の下の赤茶の髪、緑の目、赤いほお
        "": ["K K K K K K K K", "H H S S S S H H", "S B B S S B B S", "S W E S S E W S", "R S S s s S S R",
             "S S S S S S S S", "S S m m m m S S", "S S S S S S S S"],
        # 大きな口をあけて笑う
        "laugh": ["K K K K K K K K", "H H S S S S H H", "S B B S S B B S", "S E E S S E E S", "R S S s s S S R",
                  "S S M M M M S S", "S S M T T M S S", "S S S M M S S S"],
    }
    return s, pal, faces


def fin():
    stripe_a, stripe_b = "#F2C230", "#E8862E"

    def extra(s, r, part, face, x, y):
        if part == "body" and face in ("front", "back") and y <= 9:
            if face == "front" and 3 <= x <= 4:
                return None
            return stripe_a if (y // 2) % 2 == 0 else stripe_b       # 黄と橙のしまの胴着
        if part == "hat" and face == "right" and x == 5 and y in (2, 3, 4):
            return "#E0B860" if y < 4 else "#3A3A3A"               # 耳にはさんだ鉛筆
        return None
    s = person(647, False, {
        "skin": "light", "hair": "#C0452A", "hair_d": "#952F1C", "hair_l": "#DA6A44", "style": "messy",
        "top": "#F4F0E8", "top_d": "#DAD4C8", "shirt": "#F4F0E8", "vest": "#F2C230", "vest_d": "#E8862E",
        "sleeves": "rolled", "belt": "#5A3E28", "legs": "#6E5A44", "legs_d": "#54442F", "shoes": "#4A3424", "shoes_d": "#33241A",
        "extra": extra})
    pal = {"H": "#C0452A", "h": "#952F1C", "S": "#EBC9AE", "s": "#D2AC90", "W": "#FFFFFF", "E": "#6A4A2A", "B": "#952F1C",
           "F": "#C98A62", "M": "#A04A3A", "m": "#A0624E", "T": "#FFFFFF"}
    faces = {
        # くせのある赤い髪、そばかす
        "": ["H H h H H H h H", "H H S S H S S H", "S B B S S B B S", "S W E S S E W S", "S F S s s S F S",
             "S S S S S S S S", "S S S m m m S S", "S S S S S S S S"],
        # 歯を見せてにっと笑う
        "grin": ["H H h H H H h H", "H H S S H S S H", "S B B S S B B S", "S W E S S E W S", "S F S s s S F S",
                 "S S S S S S S S", "S S M T T T M S", "S S S S S S S S"],
    }
    return s, pal, faces


def tina():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and y == 7:
            return "#8CC8E8"                                       # 水色の帯
        if part == "body" and face == "front" and 3 <= x <= 4 and y in (2, 3):
            return "#B8E0F4" if y == 2 else "#6AAED6"               # 胸の小さな結晶の飾り（結びの教会のしるし）
        if part == "body" and face in ("back", "right", "left") and y == 7:
            return "#8CC8E8"
        return None
    s = person(729, True, {
        "skin": "fair", "hair": "#B08458", "hair_d": "#8A6440", "hair_l": "#C8A070", "style": "bob",
        "head": ("veil", "#F6F6F2", "#D8DCE0"),
        "top": "#F6F6F2", "top_d": "#DCDCD6", "shirt": "#F6F6F2", "sleeves": "long", "cuff": "#8CC8E8",
        "skirt": True, "legs": "#F6F6F2", "legs_d": "#DCDCD6", "shoes": "#7A6A5A", "shoes_d": "#5A4C40", "extra": extra})
    pal = {"V": "#F6F6F2", "H": "#B08458", "h": "#8A6440", "S": "#F2D8C6", "s": "#DDBBA6", "W": "#FFFFFF", "E": "#4A82C0",
           "B": "#8A6440", "R": "#F0B0A8", "m": "#C08070", "M": "#C06A60"}
    faces = {
        # 白い頭巾の下の短い髪、青い目、困ったように下がった眉
        "": ["V V V V V V V V", "H H H h H H H H", "S S B S S B S S", "S W E S S E W S", "S S S S S S S S",
             "S R S S S S R S", "S S S m m S S S", "S S S S S S S S"],
        # はにかんだ小さな笑み
        "smile": ["V V V V V V V V", "H H H h H H H H", "S S B S S B S S", "S E E S S E E S", "S S S S S S S S",
                  "S R S S S S R S", "S S M S S M S S", "S S S M M S S S"],
    }
    return s, pal, faces


def gambler():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front":
            if y == 0 and 2 <= x <= 5:
                return "#C0303A" if x in (2, 5) else "#8E1F28"        # ゆるめた赤い蝶ネクタイ
            if x == 6 and y in (3, 4):
                return "#F4F2EA" if y == 3 else "#C0303A"            # 胸のポケットのカード
            if (x, y) in ((1, 7), (5, 8), (2, 5)):
                return "#5A2830"                                     # しわ
        if part == "arm" and face == "front" and y == 3:
            return "#D8D0BC"
        return None
    s = person(853, False, {
        "skin": "light", "hair": "#2C2624", "hair_d": "#1C1816", "hair_l": "#4A403A", "style": "messy", "beard": "stubble",
        "top": "#E2DAC6", "top_d": "#C6BEA8", "shirt": "#E2DAC6", "vest": "#6A2A34", "vest_d": "#4E1E26",
        "sleeves": "rolled", "legs": "#38363C", "legs_d": "#28262C", "shoes": "#3A2A22", "shoes_d": "#261C16", "extra": extra})
    pal = {"H": "#2C2624", "h": "#1C1816", "S": "#EBC9AE", "s": "#D2AC90", "W": "#F4ECDC", "E": "#5A4434", "B": "#2C2624",
           "N": "#D86A5E", "R": "#E8988C", "D": "#8E7E70", "m": "#9A5A4A", "L": "#B48A70"}
    faces = {
        # ぼさぼさの黒髪、とろんとした目（まぶたが半分）、赤い鼻、無精ひげ
        "": ["H h H H h H H H", "H H S H S S H H", "S B B S S B B S", "S L E S S E L S", "S S S N N S S S",
             "D S D S S D S D", "D S m m m S S D", "S D S D D S D S"],
        # 目を閉じて、赤い顔でへらへら
        "drunk": ["H h H H h H H H", "H H S H S S H H", "S B B S S B B S", "S L L S S L L S", "R R S N N S R R",
                  "D S D S S D S D", "D S m S S m S D", "S D S m m S D S"],
    }
    return s, pal, faces


# ================================================================ 商店街の店の人とギルドの酒場の主人（【補完】）
def simple_face(top, hair, brow, eye, mouth="#9A6A5A", row1="H H S S S S H H", glasses=None, beard=None, mustache=None,
                stubble=None, cheek=None):
    """店の人の顔（表情の差分なし）。top はいちばん上の行（髪・かぶり物・はげた額の肌）、row1 は2行目の形（H が髪）。
    glasses は丸眼鏡の枠の色、beard はあごひげ、mustache は口ひげ、stubble は無精ひげの色、cheek はほおの赤み。"""
    pal = {"T": top, "H": hair, "B": brow, "E": eye, "W": "#FFFFFF", "m": mouth}
    row0 = "T T T T T T T T"
    brows = "S B B S S B B S"
    eyes = "S W E S S E W S"
    mid = "S S S s s S S S"
    if glasses:
        pal["G"] = glasses
        eyes = "G W E G G E W G"
        mid = "S G G s s G G S"
    if cheek:
        pal["R"] = cheek
        mid = "R" + mid[1:-1] + "R"
    row5, row6, row7 = "S S S S S S S S", "S S S m m S S S", "S S S S S S S S"
    if beard:
        pal["D"] = beard
        row5, row6, row7 = "D D D D D D D D", "D D S m m S D D", "D D D D D D D D"
    elif mustache:
        pal["D"] = mustache
        row5, row6 = "S S D D D D S S", "S S S m m S S S"
    elif stubble:
        pal["D"] = stubble
        row5, row6, row7 = "D S D S S D S D", "S D S m m S D S", "S S D S D D S S"
    return pal, {"": [row0, row1, brows, eyes, mid, row5, row6, row7]}


def shopkeeper(seed, slim, params, face):
    s = person(seed, slim, params)
    pal, faces = face
    pal.setdefault("S", SKIN[params.get("skin", "light")][0])
    pal.setdefault("s", SKIN[params.get("skin", "light")][1])
    return s, pal, faces


def hanna():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and 1 <= x <= 6 and y >= 2 and (x * 7 + y * 5) % 9 == 0:
            return "#F8F6F0"                                       # 前かけの粉
        return None
    return shopkeeper(901, True, {
        "skin": "light", "hair": "#E0C068", "hair_d": "#C0A048", "style": "bun", "head": ("kerchief", "#F6F2E8", "#DCD6C8"),
        "top": "#F0E4C8", "top_d": "#D6CAAE", "shirt": "#F0E4C8", "apron": "#9A6A44", "apron_d": "#7A5232", "sleeves": "rolled",
        "skirt": True, "legs": "#8A6A50", "legs_d": "#6E5440", "shoes": "#5A4030", "extra": extra},
        simple_face("#F6F2E8", "#E0C068", "#B89A48", "#5A7AA0", mouth="#B06050", cheek="#E8A090"))


def tomas():
    return shopkeeper(907, False, {
        "skin": "tan", "hair": "#E8E6DE", "hair_d": "#C8C6BE", "style": "bald", "head": ("cap", "#4A7A3A", "#3A5E2C"),
        "top": "#8A6A48", "top_d": "#6E5438", "shirt": "#D8CDB4", "apron": "#5A8A44", "apron_d": "#466E34",
        "apron_kind": "waist", "sleeves": "rolled", "legs": "#5A4A3A", "legs_d": "#463A2C", "shoes": "#3E3024"},
        simple_face("#4A7A3A", "#E8E6DE", "#B8B6AE", "#4A3A2A", mouth="#8A5A48", row1="H S S S S S S H", mustache="#E8E6DE"))


def rosalie():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and x == 5 and y in (9, 10):
            return "#6AA84A"                                       # 前かけのポケットの薬草
        return None
    return shopkeeper(911, True, {
        "skin": "fair", "hair": "#262230", "hair_d": "#18151F", "hair_l": "#3E3848", "style": "long",
        "head": ("band", "#8A5AA8"),
        "top": "#B8A0D0", "top_d": "#9A84B4", "shirt": "#EDE6F4", "apron": "#F4F2EE", "apron_d": "#D8D4CC",
        "apron_kind": "waist", "skirt": True, "legs": "#2E5A3E", "legs_d": "#22442E", "shoes": "#2E2630", "extra": extra},
        simple_face("#262230", "#262230", "#262230", "#6A4A8A", mouth="#A0606A"))


def gordon():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and y == 9 and x in (1, 6):
            return "#8A6A40"                                       # 道具の袋
        if part == "body" and face == "front" and y == 10 and x in (1, 6):
            return "#6E5230"
        return None
    return shopkeeper(919, False, {
        "skin": "light", "hair": "#6A4A30", "hair_d": "#4E3622", "style": "short", "beard": "full", "beard_c": "#7E6650",
        "top": "#4A6A9A", "top_d": "#3A5480", "shirt": "#4A6A9A", "vest": "#7A5434", "vest_d": "#5E3E24",
        "belt": "#3A2818", "sleeves": "rolled", "legs": "#5E4A36", "legs_d": "#4A3A2A", "shoes": "#3A2A1E", "extra": extra},
        simple_face("#6A4A30", "#6A4A30", "#4E3622", "#4A5A6A", mouth="#5A3A2A", beard="#7E6650"))


def luca():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and y <= 2:
            return "#E89A3A" if (x + y) % 3 else "#C87A22"           # 琥珀色の襟巻き
        if part == "body" and face == "back" and y <= 1:
            return "#E89A3A"
        return None
    return shopkeeper(929, False, {
        "skin": "fair", "hair": "#E2C878", "hair_d": "#C4A858", "hair_l": "#F2DE9A", "style": "messy",
        "top": "#2E3A5A", "top_d": "#222C46", "shirt": "#2E3A5A", "cuff": "#E89A3A",
        "legs": "#5A5A62", "legs_d": "#46464E", "shoes": "#3A2E26", "extra": extra},
        simple_face("#E2C878", "#E2C878", "#C4A858", "#C88A2A", mouth="#B07060", row1="H S H S S S H H"))


def sophie():
    def extra(s, r, part, face, x, y):
        if part == "arm" and face == "front" and y == 8 and x <= 1:
            return "#C03A4A"                                       # 手首の針山
        return None
    return shopkeeper(937, True, {
        "skin": "fair", "hair": "#A04A30", "hair_d": "#7E3622", "hair_l": "#BC6448", "style": "bob",
        "head": ("beret", "#3B4A8C", "#2E3A70"),
        "top": "#E6DCC4", "top_d": "#CCC2A8", "shirt": "#E6DCC4", "belt": "#3B4A8C", "skirt": True,
        "legs": "#3B4A8C", "legs_d": "#2E3A70", "shoes": "#2A2A36", "extra": extra},
        simple_face("#3B4A8C", "#A04A30", "#7E3622", "#3A6A5A", mouth="#C05A62"))


def boris():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and 1 <= x <= 6 and y >= 2 and (x * 5 + y * 3) % 11 == 0:
            return "#C87070"                                       # 前かけの汚れ
        if part == "body" and face == "front" and y == 0 and 2 <= x <= 5:
            return "#B83030"                                       # 首の赤い布
        return None
    return shopkeeper(941, False, {
        "skin": "light", "hair": "#1E1A18", "hair_d": "#141110", "style": "short", "beard": "mustache",
        "top": "#F0EEE8", "top_d": "#D6D2CA", "shirt": "#F0EEE8", "apron": "#F4F2EE", "apron_d": "#D8D4CC",
        "sleeves": "rolled", "legs": "#3A3A42", "legs_d": "#2A2A30", "shoes": "#2A221C", "extra": extra},
        simple_face("#1E1A18", "#1E1A18", "#141110", "#4A3A2A", mouth="#7A4A40", mustache="#1E1A18"))


def hermann():
    return shopkeeper(947, False, {
        "skin": "fair", "hair": "#EEECE6", "hair_d": "#CFCDC6", "style": "bald", "beard": "full", "beard_c": "#EEECE6",
        "top": "#3E5A44", "top_d": "#2E4434", "shirt": "#F0ECE2", "vest": "#3E5A44", "vest_d": "#2E4434",
        "legs": "#6A5A48", "legs_d": "#54473A", "shoes": "#3A2E26"},
        simple_face("#F2D8C6", "#EEECE6", "#EEECE6", "#5A6A7A", mouth="#B8A8A0", row1="H S S S S S S H", glasses="#C8A040",
                    beard="#EEECE6"))


def nico():
    return shopkeeper(953, False, {
        "skin": "light", "hair": "#4A3424", "hair_d": "#342418", "style": "ponytail",
        "top": "#E8DCC4", "top_d": "#CEC2A8", "shirt": "#E8DCC4", "apron": "#8A5A34", "apron_d": "#6E4626", "cuff": "#6E4626",
        "sleeves": "long", "legs": "#5A4434", "legs_d": "#463428", "shoes": "#3A2A1E"},
        simple_face("#4A3424", "#4A3424", "#342418", "#5A4A3A", mouth="#9A6A5A", row1="H H H S S H H H"))


def lene():
    def extra(s, r, part, face, x, y):
        if part == "hat" and face == "front" and y == 1 and x in (6, 7):
            return "#F28AA8" if x == 6 else "#F6D040"               # 髪の花飾り
        if part == "body" and face == "front" and y >= 8 and 1 <= x <= 6 and (x + y) % 3 == 0:
            return "#F28AA8"                                       # 前かけの花の柄
        return None
    return shopkeeper(967, True, {
        "skin": "fair", "hair": "#E0A070", "hair_d": "#C08050", "hair_l": "#F0BC90", "style": "braids",
        "top": "#A8D098", "top_d": "#8AB47A", "shirt": "#F4F2E8", "apron": "#F2D868", "apron_d": "#D8BC48",
        "apron_kind": "waist", "skirt": True, "legs": "#A8D098", "legs_d": "#8AB47A", "shoes": "#7A5A3A", "extra": extra},
        simple_face("#E0A070", "#E0A070", "#C08050", "#5A8A4A", mouth="#D0707A", cheek="#F4B0A8"))


def oscar():
    def extra(s, r, part, face, x, y):
        if part == "arm" and y >= 8 and face != "top":
            return "#2A2624"                                       # 黒い革の手袋
        return None
    return shopkeeper(971, False, {
        "skin": "light", "hair": "#8A8A88", "hair_d": "#6A6A68", "style": "short", "beard": "stubble",
        "top": "#4A4A50", "top_d": "#38383E", "shirt": "#4A4A50", "apron": "#6E747A", "apron_d": "#565C62",
        "legs": "#3A3A40", "legs_d": "#2A2A30", "shoes": "#262220", "extra": extra},
        simple_face("#8A8A88", "#8A8A88", "#6A6A68", "#5A6A7A", mouth="#8A6058", stubble="#9A9690"))


def yasmina():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and x in (2, 5) and y <= 9:
            return "#D8B040"                                       # 金の縁取り
        if part == "body" and face == "front" and y == 8:
            return "#C04A2A"                                       # 帯
        return None
    return shopkeeper(977, True, {
        "skin": "brown", "hair": "#1E1614", "hair_d": "#120D0C", "style": "long", "head": ("wrap", "#E8902A", "#C87018"),
        "top": "#2A8A8A", "top_d": "#1E6E6E", "shirt": "#2A8A8A", "skirt": True, "legs": "#2A8A8A", "legs_d": "#1E6E6E",
        "shoes": "#6A4428", "extra": extra},
        simple_face("#E8902A", "#1E1614", "#1E1614", "#5A3A1E", mouth="#8A4A3E"))


def gustav():
    def extra(s, r, part, face, x, y):
        if part == "body" and face == "front" and x == 6 and y <= 4:
            return "#F4F2EE"                                       # 肩にかけた白い布巾
        return None
    return shopkeeper(983, False, {
        "skin": "light", "hair": "#6A4A30", "hair_d": "#4E3622", "style": "bald", "beard": "mustache",
        "top": "#F0ECE4", "top_d": "#D6D2C8", "shirt": "#F0ECE4", "vest": "#7A5232", "vest_d": "#5E3E24",
        "apron": "#2E4A3A", "apron_d": "#22382C", "apron_kind": "waist", "sleeves": "rolled",
        "legs": "#3A342E", "legs_d": "#2A2620", "shoes": "#2A221C", "extra": extra},
        simple_face("#EBC9AE", "#6A4A30", "#6A4A30", "#4A3A2A", mouth="#8A5A48", row1="H S S S S S S H", mustache="#6A4A30"))


NPCS = {"harvey": harvey, "marta": marta, "fin": fin, "tina": tina, "gambler": gambler,
        "hanna": hanna, "tomas": tomas, "rosalie": rosalie, "gordon": gordon, "luca": luca, "sophie": sophie,
        "boris": boris, "hermann": hermann, "nico": nico, "lene": lene, "oscar": oscar, "yasmina": yasmina, "gustav": gustav}
SLIM = {"marta", "tina", "hanna", "rosalie", "sophie", "lene", "yasmina"}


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


def preview(paths, out):
    """正面と後ろを並べた絵（8倍）。腕の太さは名前から（SLIM）。"""
    cards = []
    for p in paths:
        img = Image.open(p)
        base = os.path.basename(p)[:-4].split("_")[0]
        aw = 3 if base in SLIM else 4
        for front in (True, False):
            card = Image.new("RGBA", (16, 34), (0, 0, 0, 0))
            if front:
                card.paste(img.crop((8, 8, 16, 16)), (4, 0))
                card.alpha_composite(img.crop((40, 8, 48, 16)), (4, 0))
                card.paste(img.crop((20, 20, 28, 32)), (4, 8))
                card.alpha_composite(img.crop((20, 36, 28, 48)), (4, 8))
                card.paste(img.crop((44, 20, 44 + aw, 32)), (4 - aw, 8))
                card.paste(img.crop((36, 52, 36 + aw, 64)), (12, 8))
                card.paste(img.crop((4, 20, 8, 32)), (4, 20))
                card.alpha_composite(img.crop((4, 36, 8, 48)), (4, 20))
                card.paste(img.crop((20, 52, 24, 64)), (8, 20))
                card.alpha_composite(img.crop((4, 52, 8, 64)), (8, 20))
            else:
                card.paste(img.crop((24, 8, 32, 16)), (4, 0))
                card.alpha_composite(img.crop((56, 8, 64, 16)), (4, 0))
                card.paste(img.crop((32, 20, 40, 32)), (4, 8))
                card.alpha_composite(img.crop((32, 36, 40, 48)), (4, 8))
                card.paste(img.crop((52 if aw == 4 else 51, 20, (52 if aw == 4 else 51) + aw, 32)), (12, 8))
                card.paste(img.crop((12, 20, 16, 32)), (8, 20))
                card.paste(img.crop((28, 52, 32, 64)), (4, 20))
            cards.append(card.resize((16 * 8, 34 * 8), Image.NEAREST))
    cols = 8
    rows = (len(cards) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * 136, rows * 290), (70, 80, 90, 255))
    for i, c in enumerate(cards):
        sheet.alpha_composite(c, ((i % cols) * 136 + 4, (i // cols) * 290 + 9))
    sheet.save(out)


if __name__ == "__main__":
    only = None
    if "--only" in sys.argv:
        only = set(sys.argv[sys.argv.index("--only") + 1].split(","))
    paths = build(ROOT, only)
    if "--preview" in sys.argv:
        preview(paths, sys.argv[sys.argv.index("--preview") + 1])
    print("\n".join(paths))
