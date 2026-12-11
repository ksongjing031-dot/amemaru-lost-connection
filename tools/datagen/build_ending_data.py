"""最終決戦のエンディングのデータ（場面・エピローグの台詞・マルグリット・言葉）を書き出す
（12月7日のご指示「テストは後でまとめてやるので残りの層も作ってください」。Phase 8 その19の3）。

  python3 tools/datagen/build_ending_data.py            # 書き出す（カメラの場所は ending_cameras.json から）
  python3 tools/datagen/build_ending_data.py --city     # 街の形（tools/mapgen/check_city.py）から、カメラの場所を探し直す
                                                        # （はじめの形と育ったあとの形の両方で、カメラが空気の中にあり、
                                                        #  映す人の顔まで、さえぎる物がないこと）

Phase 0-A 17章「エンディング」（確定の言葉はそのまま。一字も変えない）：
  - NULLが倒れ、リンク・コアが再起動する。12の環がすべて光り、カメラが塔の頂からコネリア、さらに遠くの村々へ光が広がるのを映す【確定】
  - コネリアに活気が戻る【確定】。NPCの短い場面を順に見せる
  - 療養所のマルグリットが、リリアを見て「……リリア？　おかえり」。リリアが初めて「ただいま」と言う
  - ガルドが大結晶の前で、団員11人の名前を一人ずつ呼ぶ
  - ドランが金槌に、相棒になったプレイヤーの名前を刻む
  - セレナが教会の鐘を鳴らし、マルグリットとリリアを見つめる
  - エルネストの石板の最後の一行が光り、読めるようになる。「……呼び声に、応えて」（伏線1。意味は説明しない）
  - リンク・コアの最後の台詞【確定】「あなたたちの役目は終わりました。」「この世界は、再びつながりを取り戻すでしょう。」
    「……ですが、あなたたちがここへ来た理由は、本当にそれだけだったのでしょうか。」
  - 大結晶の前に「見慣れたようで見慣れない光」の扉が現れる【確定】（光の色は、いつもの夜に見ていた画面の明かりのような色【提案】）
  - ノアが扉の横に立ち、「またね」とだけ言って光に紛れて消える。どこへ行ったかは描かない（伏線3）
  - 扉に触れても何も起きず、「この先は、まだ誰も知らない」とだけ表示される。帰るかどうかは明言しない【確定】
  - 決戦後のエピローグ【提案】：NPCがエピローグの台詞に変わり、光の扉は広場に残り続ける（管理者が終えるまで）
明かさないこと：ノアの正体（ずっと）・石板の一行の意味・コアの中にNULLが残っているか・帰るかどうか。
つなぎの地の文・ドランとエルネストの短い台詞・エピローグの台詞・場面の場所は【補完】。
"""
import json
import math
import os
import sys
from collections import OrderedDict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from build_floor4_data import LANG, DEFS, REPO, write  # noqa: E402
from build_floor6_data import flags, sub  # noqa: E402

CAMERAS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "ending_cameras.json")
FORGED = "amemaru:ch3/futatsuna_forged"

# ---------------------------------------------------------------- 確定の言葉（0-A 17章・6章。一字も変えない）

MARGUERITE = "……リリア？　おかえり"
LILIA = "ただいま"
CORE_LAST = ["あなたたちの役目は終わりました。", "この世界は、再びつながりを取り戻すでしょう。",
             "……ですが、あなたたちがここへ来た理由は、本当にそれだけだったのでしょうか。"]
TABLET = "……呼び声に、応えて"
NOA = "またね"
DOOR_TOUCH = "この先は、まだ誰も知らない"
#: 結晶騎士団の11人（tools/datagen/build_gard_oath.py の RELICS と同じ並び。ガルドが一人ずつ呼ぶ）
KNIGHTS = ["オスヴァルト", "イルゼ", "クラウス", "ディルク", "ヨナス", "ベルント", "ハロルド", "エーリク", "マティアス", "セドリック",
           "アンセルム"]
# 出さない言葉（ノアの正体・伏線の意味・帰るかどうか）
NG_WORDS = ("NULLの心", "切り離された", "NULLの一部", "ノアの正体", "元の世界", "帰れる", "帰れない", "帰らない", "現実",
            "管理者権限", "画面の明かり")

# ---------------------------------------------------------------- 場面の場所（大結晶の真ん中から。x・z はブロックの真ん中、y は足もと）

#: 役者の立つ所（向きは Minecraft の yaw：0 南・90 西・180 北・−90 東）
SPOTS = {
    "marguerite_room": ((-102, 3, -15), -40.0),     # 療養所の1階の小さな部屋（窓辺）
    "lilia_door": ((-99, 3, -13), 124.0),           # 部屋の扉の内がわ
    "lilia_room": ((-100, 3, -14), 120.0),
    "gard": ((-11, 1, 0), -90.0),                   # 大結晶の西。大結晶を向く
    "doran": ((88, 2, -17), 180.0),                 # 工房の奥（ドランのいつもの所）
    "serena": ((-77, 22, -14), -90.0),              # 鐘楼の鐘の間
    "marguerite_front": ((-66, 1, -3), 90.0),       # 教会前広場（鐘楼を見あげる）
    "lilia_front": ((-66, 1, -1), 90.0),
    "ernesto": ((33, 10, -67), -90.0),              # エルネストの部屋（東を向く）
    "noa": ((2.6, 1, 10.2), 0.0),                   # 光の扉の横（南を向く）
}
DOOR = (0, 1, 10)

#: カメラを探す場面：(見る所, さえぎる物がないこと, 好きな向き〈見る所からカメラへ〉, 好きな距離, 好きな高さ, 探す所の真ん中, 探す半径)
SHOTS = OrderedDict([
    ("sanatorium", dict(look=(-101.0, 4.4, -14.5), see=[(-102, 4.5, -15), (-100, 4.5, -14)], dir=(0.8, -0.6), dist=2.6, h=4.6,
                        near=(-100.5, 4.6, -14.5), r=4.0)),
    ("gard", dict(look=(-8.0, 3.2, 0.0), see=[(-11, 2.6, 0)], dir=(-0.35, 1.0), dist=6.0, h=2.8, near=(-10.0, 2.8, 5.0), r=5.0)),
    ("doran", dict(look=(88.0, 3.4, -17.0), see=[(88, 3.5, -17)], dir=(0.35, -1.0), dist=2.8, h=3.6, near=(88.5, 3.6, -19.5), r=4.0)),
    ("belfry", dict(look=(-77.0, 23.4, -14.0), see=[(-77, 23.5, -14)], dir=(1.0, 0.4), dist=8.0, h=24.0, near=(-69.0, 24.0, -11.0),
                    r=8.0)),
    ("belfry_down", dict(look=(-66.0, 2.2, -2.0), see=[(-66, 2.5, -3), (-66, 2.5, -1)], dir=(-1.0, -1.0), dist=13.0, h=22.5,
                         near=(-74.0, 23.0, -13.0), r=4.5)),
    ("ernesto", dict(look=(33.0, 11.4, -67.0), see=[(33, 11.5, -67)], dir=(1.0, 0.25), dist=2.5, h=11.6, near=(35.5, 11.6, -66.5),
                     r=3.0)),
    ("door", dict(look=(0.8, 3.2, 10.0), see=[(0, 3.0, 10), (2.6, 2.6, 10.2)], dir=(0.0, 1.0), dist=9.0, h=2.5, near=(0.5, 2.5, 19.0),
                  r=4.0)),
    ("core", dict(look=(0.0, 18.0, 0.0), see=[], dir=(0.5, 1.0), dist=18.0, h=2.4, near=(8.0, 2.4, 16.0), r=5.0)),
])

AIRLIKE = {"air", "cave_air", "void_air", "light", "barrier", "torch", "wall_torch", "soul_torch", "soul_wall_torch", "short_grass",
           "grass", "fern", "tall_grass", "snow", "rail"}


def clear(name):
    return name in AIRLIKE or "glass" in name or name.endswith("_pane") or name.endswith("_carpet") or name.endswith("_button")


def block(p):
    return (math.floor(p[0] + 0.5), math.floor(p[1]), math.floor(p[2] + 0.5))


def sight(city, a, b):
    """a から b まで、さえぎる物がないか（0.1 ずつ。b のそば 0.3 は見ない）。"""
    dx, dy, dz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
    d = math.sqrt(dx * dx + dy * dy + dz * dz)
    n = max(1, int((d - 0.3) / 0.1))
    for i in range(n + 1):
        t = i * 0.1 / d
        p = (a[0] + dx * t, a[1] + dy * t, a[2] + dz * t)
        if not clear(city.name(*block(p))):
            return False
    return True


def find_cameras():
    """街の形（はじめと育ったあと）から、場面ごとにカメラの場所を探す。"""
    sys.path.insert(0, os.path.join(REPO, "tools", "mapgen"))
    import check_city  # noqa: E402
    cities = [check_city.City("start"), check_city.City("grown")]
    out = OrderedDict()
    for name, s in SHOTS.items():
        look = s["look"]
        pdx, pdz = s["dir"]
        pl = math.hypot(pdx, pdz)
        pdx, pdz = pdx / pl, pdz / pl
        best = None
        cx, cy, cz = s["near"]
        r = s["r"]
        steps = int(r * 2)
        for ix in range(-steps, steps + 1):
            for iz in range(-steps, steps + 1):
                for iy in range(-4, 5):
                    p = (cx + ix * 0.5, cy + iy * 0.5, cz + iz * 0.5)
                    vx, vy, vz = p[0] - look[0], p[1] - look[1], p[2] - look[2]
                    dist = math.sqrt(vx * vx + vy * vy + vz * vz)
                    hl = math.hypot(vx, vz)
                    if dist < 1.8 or hl < 0.5:
                        continue
                    ang = math.degrees(math.acos(max(-1.0, min(1.0, (vx * pdx + vz * pdz) / hl))))
                    score = ang / 25.0 + abs(dist - s["dist"]) * 0.6 + abs(p[1] - s["h"]) * 0.5
                    if best is not None and score >= best[0]:
                        continue
                    ok = True
                    for city in cities:
                        if not clear(city.name(*block(p))):
                            ok = False
                            break
                        if any(not sight(city, p, q) for q in s["see"]):
                            ok = False
                            break
                    if ok:
                        best = (score, p)
        if best is None:
            raise SystemExit("カメラの場所が見つかりません：" + name)
        out[name] = [round(v, 2) for v in best[1]]
        print("camera", name, out[name], "score %.2f" % best[0])
    # 決まった場所（空の上の見おろし・大結晶の前）も、空気の中か確かめる
    for name, p in FIXED_CAMERAS.items():
        for city in cities:
            if not clear(city.name(*block(p))):
                raise SystemExit("決まったカメラの場所が、ブロックの中です：" + name + " " + str(p))
    for spot, (p, _) in SPOTS.items():
        for city in cities:
            feet = block(p)
            if not clear(city.name(*feet)) or not clear(city.name(feet[0], feet[1] + 1, feet[2])):
                raise SystemExit("役者の立つ所が、ブロックの中です：" + spot + " " + str(p))
            if clear(city.name(feet[0], feet[1] - 1, feet[2])):
                print("  （足もとが空気：" + spot + "。役者は浮いて見えるかもしれない）")
    with open(CAMERAS, "w", encoding="utf-8") as fp:
        json.dump(out, fp, ensure_ascii=False, indent=2)
        fp.write("\n")
    return out


#: 空の上と大結晶のまわり（街の形から探さない所。探すときに空気の中かだけ確かめる）
FIXED_CAMERAS = OrderedDict([
    ("sky_north", (0.0, 75.0, -170.0)),
    ("sky_north_to", (0.0, 68.0, -118.0)),
    ("sky_rise", (0.0, 88.0, -46.0)),
    ("sky_rise_to", (0.0, 112.0, 58.0)),
])


def cameras():
    if "--city" in sys.argv or not os.path.exists(CAMERAS):
        return find_cameras()
    with open(CAMERAS, encoding="utf-8") as fp:
        return json.load(fp, object_pairs_hook=OrderedDict)


# ---------------------------------------------------------------- 手順の道具

def at(p, anchor="crystal"):
    return OrderedDict([("anchor", anchor), ("offset", [float(v) for v in p])])


def says(speaker, text, ticks, style=None):
    s = sub(text, ticks)
    s["speaker"] = speaker
    if style:
        s["style"] = style
    return s


def sound(name, volume=1.0, pitch=1.0, pos=None):
    d = OrderedDict([("type", "amemaru:sound"), ("sound", name), ("volume", volume), ("pitch", pitch)])
    if pos is not None:
        d["pos"] = at(pos)
    return d


def hud(hide):
    return OrderedDict([("type", "amemaru:hud"), ("hide", hide)])


def fade(frm, to, ticks, wait=False):
    return OrderedDict([("type", "amemaru:fade"), ("from", frm), ("to", to), ("ticks", ticks), ("wait", wait)])


def camera(pos, look, ticks, to=None, look_to=None, anchor="crystal", cut=True):
    d = OrderedDict([("type", "amemaru:camera"), ("pos", at(pos, anchor))])
    if to is not None:
        d["to"] = at(to, anchor)
    d["look_at"] = at(look, anchor)
    if look_to is not None:
        d["look_to"] = at(look_to, anchor)
    d["ticks"] = ticks
    d["wait"] = False
    if not cut:
        d["cut"] = False
    return d


def look(target, ticks, anchor="crystal"):
    return OrderedDict([("type", "amemaru:camera"), ("look_at", at(target, anchor)), ("ticks", ticks), ("wait", False)])


def release():
    return OrderedDict([("type", "amemaru:camera"), ("mode", "release")])


def actor(aid, npc, spot, expression=None, pos=None, yaw=None):
    p, y = SPOTS[spot] if spot else (pos, yaw)
    d = OrderedDict([("type", "amemaru:actor"), ("id", aid), ("npc", "amemaru:" + npc), ("pos", at(p)), ("yaw", y)])
    if expression:
        d["expression"] = expression
    return d


def move(aid, spot, ticks):
    return OrderedDict([("type", "amemaru:actor_move"), ("id", aid), ("to", at(SPOTS[spot][0])), ("ticks", ticks), ("wait", False)])


def remove(aid):
    return OrderedDict([("type", "amemaru:actor_remove"), ("id", aid)])


def particles(pos, count, spread, particle="minecraft:end_rod"):
    return OrderedDict([("type", "amemaru:particles"), ("particle", particle), ("pos", at(pos)), ("count", count),
                        ("spread", spread)])


def fx(name, pos, ticks, anchor="crystal"):
    return OrderedDict([("type", "amemaru:fx"), ("name", name), ("pos", at(pos, anchor)), ("ticks", ticks), ("wait", False)])


def wait(ticks):
    return OrderedDict([("type", "amemaru:wait"), ("ticks", ticks)])


def only_if(step, flag, present=True):
    step[("if_story" if present else "unless_story")] = flag
    return step


def event(comment, name, steps):
    return OrderedDict([
        ("_comment", comment),
        ("title", name),
        ("trigger", OrderedDict([("type", "amemaru:admin")])),
        ("scope", "player"),
        ("replayable", True),
        ("steps", steps),
    ])


def head(spot, up=1.5):
    p = SPOTS[spot][0]
    return (p[0], p[1] + up, p[2])


# ---------------------------------------------------------------- 場面

#: リンク・コアの球の真ん中（20階の原点から。floors/floor20.json の finale.core）
CORE = (288.5, 76.0, 288.5)


def reboot_event():
    c = CORE
    steps = [
        hud(True),
        camera((c[0] + 34, c[1] - 8, c[2] + 34), c, 360, to=(c[0] - 30, c[1] - 2, c[2] + 38), anchor="floor"),
        sound("minecraft:block.beacon.power_select", 1.6, 0.7),
        sub("リンク・コアの奥で、小さな光がともった。", 90),
        sub("光は球いっぱいに満ちて、白い紋を、内側から溶かしていく。", 100),
        sound("minecraft:block.beacon.activate", 1.6, 1.0),
        sub("十二の環が、ひとつずつ、金色に灯っていく。", 100),
        sound("minecraft:block.amethyst_block.resonate", 1.6, 1.2),
        sub("リンク・コアが、目を覚ました。", 80),
        sub("虹色の光が、塔の頂から、世界へあふれ出していく。", 100),
        fade("none", "white", 40, wait=True),
        fx("white", c, 1, anchor="floor"),
        release(),
        hud(False),
        flags("amemaru:story/core_reboot_seen"),
    ]
    return event("リンク・コアの再起動（0-A 17章「NULLが倒れ、リンク・コアが再起動する。12の環がすべて光り」【確定】・6章「再起動後は"
                 "虹色の光を放つ」）。光が核を貫いた場面のあと、20階にいる人だけ（tower/finale/EndingService）。カメラは本人を離れ、"
                 "リンク・コアの球のまわりを回る。12の環がひとつずつ光るのは、決戦の札の reboot の知らせ（client/ClientFinale）。"
                 "地の文は【補完】", "リンク・コアの再起動", steps)


def reboot_city_event():
    steps = [
        hud(True),
        OrderedDict([("type", "amemaru:camera"), ("look_at", at((0.0, 60.0, -150.0), "player")), ("ticks", 40), ("wait", False)]),
        fx("sky_pillar", (0.0, -20.0, -170.0), 320, anchor="player"),
        sound("minecraft:block.beacon.activate", 1.2, 0.8),
        sub("北の空に、光の柱が立った。塔の頂の方角だ。", 100),
        sub("柱のまわりで、十二の環が、ひとつずつ灯っていく。", 100),
        sound("minecraft:block.amethyst_block.resonate", 1.2, 1.2),
        sub("リンク・コアが、目を覚ました。", 80),
        sub("あたたかい光が、空いっぱいに広がっていく。", 90),
        fade("none", "white", 40, wait=True),
        fx("white", (0.0, 0.0, 0.0), 1, anchor="player"),
        release(),
        hud(False),
        flags("amemaru:story/core_reboot_seen"),
    ]
    return event("リンク・コアの再起動を、20階の外で見る（地上の防衛隊・支援隊と、ほかの階の人。tower/finale/EndingService）。"
                 "北の空（本人から北）に光の柱と12の環（client/ClientEnding の sky_pillar）。地の文は【補完】",
                 "北の空の光", steps)


def ending_event(cam):
    door_look = (0.8, 3.2, 10.0)
    steps = [
        hud(True),
        fade("white", "none", 70),
        # ---- 塔の頂から、コネリアへ、さらに遠くの村々へ光が広がる【確定】
        camera(FIXED_CAMERAS["sky_north"], (0.0, 28.0, 0.0), 170, to=FIXED_CAMERAS["sky_north_to"]),
        fx("light_wave", (0.0, 0.0, 0.0), 420),
        sound("minecraft:block.beacon.power_select", 1.0, 0.9),
        sub("塔の頂から、光がまっすぐに降りてくる。", 90),
        sub("光は大結晶に届き、輪になって、コネリアの街へ広がっていく。", 90),
        camera(FIXED_CAMERAS["sky_rise"], (0.0, 10.0, 40.0), 200, to=FIXED_CAMERAS["sky_rise_to"], look_to=(0.0, 0.0, 520.0)),
        sound("minecraft:block.amethyst_block.resonate", 1.0, 1.1),
        sub("城壁を越え、湖を越えて――遠くの村々まで。", 100),
        sub("途切れていた糸が、あちこちで、そっと結び直されていく。", 100),
        fade("none", "white", 20, wait=True),
        # ---- 療養所：マルグリットとリリア
        actor("marguerite", "marguerite", "marguerite_room"),
        actor("lilia", "lilia", "lilia_door"),
        camera(cam["sanatorium"], (-101.0, 4.4, -14.5), 400),
        fade("white", "none", 30),
        sub("療養所の小さな部屋。窓辺に、マルグリットが立っている。", 100),
        sound("minecraft:block.wooden_door.open", 0.8, 1.0, pos=SPOTS["lilia_door"][0]),
        sub("毎朝の「はじめまして」を言おうとして、リリアは息をのんだ。", 100),
        actor("marguerite", "marguerite", "marguerite_room", expression="tears"),
        says("マルグリット", MARGUERITE, 120),
        move("lilia", "lilia_room", 30),
        actor("lilia", "lilia", "lilia_room", expression="smile"),
        says("リリア", LILIA, 100),
        sub("戻ってきたのは、名前だけではなかった。十四年ぶんの朝が、ふたりの間にあった。", 120),
        fade("none", "white", 20, wait=True),
        remove("marguerite"),
        remove("lilia"),
        # ---- 大結晶の前：ガルドが団員11人の名前を一人ずつ呼ぶ
        actor("gard", "gard", "gard", expression="stern"),
        camera(cam["gard"], (-8.0, 3.2, 0.0), 40 * len(KNIGHTS) + 260, look_to=(-6.0, 9.0, 0.0)),
        fade("white", "none", 30),
        sub("大結晶の前に、ガルドが立っている。", 90),
    ]
    for name in KNIGHTS:
        steps.append(says("ガルド", name, 44))
    steps += [
        sub("十五年ぶりに呼ばれた名前が、ひとつずつ、光の中へ溶けていった。", 110),
        fade("none", "white", 20, wait=True),
        remove("gard"),
        # ---- 工房：ドランが金槌に三つ目の名前を刻む（二人打ちをした人がいれば、その名前）
        actor("doran", "doran", "doran"),
        camera(cam["doran"], head("doran", 0.4), 360),
        fade("white", "none", 30),
        sound("minecraft:block.anvil.use", 0.5, 1.4, pos=SPOTS["doran"][0]),
        sub("工房の奥で、ドランが金槌の柄に、細いたがねを当てている。", 100),
        only_if(sub("柄には、ドランとエミルの名。その下に、三つ目の名前――{futatsuna_smith}。", 120), FORGED),
        only_if(says("ドラン", "……これで三人だ。重くなったぜ", 100), FORGED),
        only_if(sub("柄には、ドランとエミルの名。ドランはその下を、そっと空けたままにした。", 120), FORGED, present=False),
        only_if(says("ドラン", "……いつか、ここに刻む名前ができるさ", 100), FORGED, present=False),
        fade("none", "white", 20, wait=True),
        remove("doran"),
        # ---- 教会：セレナが鐘を鳴らし、マルグリットとリリアを見つめる
        actor("serena", "serena", "serena"),
        actor("marguerite", "marguerite", "marguerite_front", expression="smile"),
        actor("lilia", "lilia", "lilia_front", expression="smile"),
        camera(cam["belfry"], head("serena", 1.4), 160),
        fade("white", "none", 30),
        sound("minecraft:block.bell.use", 1.6, 0.9, pos=SPOTS["serena"][0]),
        sub("教会の鐘が鳴る。鐘を鳴らしているのは、セレナだ。", 100),
        sound("minecraft:block.bell.use", 1.6, 0.9, pos=SPOTS["serena"][0]),
        camera(cam["belfry_down"], (-66.0, 2.2, -2.0), 240),
        sub("鐘楼から見おろす教会の前に、マルグリットとリリアが並んで立っている。", 110),
        sound("minecraft:block.bell.use", 1.6, 0.9, pos=SPOTS["serena"][0]),
        sub("セレナは鐘を鳴らしながら、ふたりを見つめていた。", 110),
        fade("none", "white", 20, wait=True),
        remove("serena"),
        remove("marguerite"),
        remove("lilia"),
        # ---- エルネストの石板：最後の一行が光り、読めるようになる（意味は説明しない）
        actor("ernesto", "ernesto", "ernesto", expression="excited"),
        camera(cam["ernesto"], head("ernesto", 1.2), 320),
        fade("white", "none", 30),
        sound("minecraft:block.enchantment_table.use", 1.0, 0.8, pos=SPOTS["ernesto"][0]),
        sub("エルネストの手の中で、古い石板が光りはじめた。", 100),
        sub("四十年、読めなかった最後の一行。", 80),
        says("", TABLET, 120, style="ancient"),
        says("エルネスト", "……読める。読めるぞ……", 90),
        fade("none", "white", 20, wait=True),
        remove("ernesto"),
        # ---- リンク・コアの最後の台詞【確定】
        camera(cam["core"], (0.0, 18.0, 0.0), 420, look_to=(0.0, 24.0, 0.0)),
        fade("white", "none", 30),
        sound("minecraft:block.amethyst_block.chime", 1.4, 0.8),
        says("リンク・コア", CORE_LAST[0], 120, style="core"),
        says("リンク・コア", CORE_LAST[1], 130, style="core"),
        says("リンク・コア", CORE_LAST[2], 170, style="core"),
        # ---- 大結晶の前の光の扉【確定】と、ノアの「またね」
        camera(cam["door"], door_look, 600),
        fx("door", DOOR, 60),
        sound("minecraft:block.beacon.activate", 1.0, 1.4, pos=DOOR),
        sub("大結晶の前に、見慣れたようで見慣れない光の扉が、静かに立ちあがった。", 120),
        sub("どこかで見たことがあるような、やわらかな光だった。", 100),
        actor("noa", "noa", "noa"),
        particles(SPOTS["noa"][0], 20, 0.6),
        sub("扉のそばに、ノアが立っていた。", 90),
        says("ノア", NOA, 90),
        particles((SPOTS["noa"][0][0], 2.0, SPOTS["noa"][0][2]), 60, 0.9),
        sound("minecraft:block.amethyst_block.chime", 1.0, 1.6, pos=SPOTS["noa"][0]),
        remove("noa"),
        sub("光にまぎれて、ノアの姿は見えなくなった。", 110),
        wait(40),
        release(),
        hud(False),
        flags("amemaru:story/ending_seen"),
    ]
    return event("最終決戦のエンディング（コネリア。0-A 17章「エンディング」の順のまま：光が広がる【確定】・療養所のマルグリットとリリア"
                 "（確定の言葉）・ガルドが団員11人の名前を一人ずつ・ドランが金槌に三つ目の名前（二人打ちをした人。いなければ、空けたまま）"
                 "・セレナの鐘とマルグリットとリリア・エルネストの石板（確定の一行。意味は説明しない）・リンク・コアの最後の台詞【確定】・"
                 "光の扉【確定】とノアの「またね」（どこへ行ったかは描かない）。カメラは本人を離れて映す（場所は tools/datagen/"
                 "build_ending_data.py が街の形から探した ending_cameras.json）。地の文・ドランとエルネストの短い台詞は【補完】。"
                 "見終えると本人の印 story/ending_seen", "エンディング", steps)


EVENTS = OrderedDict([
    ("floor20/reboot", lambda cam: reboot_event()),
    ("town/reboot", lambda cam: reboot_city_event()),
    ("town/ending", ending_event),
])

# ---------------------------------------------------------------- エピローグの台詞（一人一度。そのあとは、いつもの会話と店）

EPILOGUE = OrderedDict([
    ("lilia", ("smile", [
        "{player}さん、おかえりなさい",
        "母が、朝いちばんに、わたしの名前を呼んでくれるんです。……「はじめまして」じゃなくて",
        "だから今日は、わたしからも言いました。「ただいま」って。……ふふ、二回目です",
    ])),
    ("gard", (None, [
        "……来たか、{player}",
        "団員の名前は、もう二度と忘れん。お前たちの名前もだ",
        "この街の門は、いつでも開いている。急ぐ理由は、もうない。好きなだけ、顔を見せに来い",
    ])),
    ("doran", ("grin", [
        "よう、{player}。金槌がな、ちょいと重くなったんだ",
        "名前ってのは、刻むと重くなる。……悪くねぇ重さだ",
        "また何か打とうぜ。今度は、急がねぇやつをな",
    ])),
    ("serena", ("smile", [
        "{player}さん。鐘の音が、こんなに軽く聞こえる日が来るなんて",
        "マルグリットさんとリリアさん……今朝も、ふたりで祈りに来てくださいました",
        "わたくしの祈りも、少しだけ、軽くなった気がします",
    ])),
    ("ernesto", ("excited", [
        "おお、結び手どの。石板の最後の一行、あれは読めたんじゃ",
        "……じゃが、意味はまだわからん。わからんことが残っておるのは、ええことじゃ",
        "わしの研究は、まだ終わらん。記録帳の続きを、また見せておくれ",
    ])),
    ("bard", (None, [
        "おう、{player}。塔の踏破の記録は、ここに残しておくぞ",
        "1階から20階まで、どの頁にも、お前さんたちの名前がある",
    ])),
    ("pokka", ("laugh", [
        "おう、{player}。湖の魚も、なんだか機嫌がいいんだなぁ",
        "今日は、なんでも釣れそうな気がするんだなぁ",
    ])),
    ("gisele", ("laugh", [
        "あら、{player}。大勝負の後の街は、いい顔をしてるわね",
        "今夜の卓は、少しだけ明るくしておくわ。……勝ち負けより、笑い声が聞きたいもの",
    ])),
    ("petra", ("laugh", [
        "{player}さん！　お祝いの料理、まだまだありますよ",
        "母さんが、今日は鍋をふたつ出すって張り切ってるんです",
    ])),
    ("yuno", ("smile", [
        "{player}さま。塔の星たちも、静かに光っています",
        "祈りは、これからも続けますね。……結んだ縁が、ほどけないように",
    ])),
])


def epilogue_dialogue(npc, expression, lines):
    nodes = OrderedDict()
    for i, text in enumerate(lines):
        node = OrderedDict()
        if expression:
            node["expression"] = expression
        node["text"] = text
        if i + 1 < len(lines):
            node["next"] = "s%d" % (i + 2)
        nodes["s%d" % (i + 1)] = node
    seen = "amemaru:story/epilogue_" + npc
    return OrderedDict([
        ("_comment", "決戦のあとのエピローグ（0-A 17章「決戦後のエピローグ【提案】：NPCがエピローグの台詞に変わり」・26章の回答4・5）。"
                     "コネリアの場面が終わると（サーバー全体の印 ch4/epilogue）、最初に話しかけたときに一度だけ。そのあとは、いつもの会話と店"
                     "（店や窓口をふさがないため）。帰るかどうか・ノアの正体・石板の一行の意味は言わない。台詞は【補完】"),
        ("npc", "amemaru:" + npc),
        ("priority", 30),
        ("conditions", OrderedDict([("opening", 2), ("flags_any", ["amemaru:ch4/epilogue"]), ("flags_none", [seen])])),
        ("start", "s1"),
        ("end_actions", [OrderedDict([("type", "amemaru:set_flags"), ("add", [seen])])]),
        ("nodes", nodes),
    ])


MARGUERITE_NPC = OrderedDict([
    ("_comment", "マルグリット（Phase 0-A 8章。リリアの母。療養所にいる。14年前の秘蹟で、娘の記憶をなくした）。エンディングの場面の役者"
                 "としてだけ使う（街には置かない）。見た目は tools/artgen/make_ending_npcs.py【補完】"),
    ("name", "マルグリット"),
    ("title", "療養所の人"),
    ("skin", "amemaru:textures/entity/npc/marguerite.png"),
    ("slim", True),
    ("portrait_y", 1.12),
    ("expressions", ["smile", "tears"]),
    ("talk_range", 5),
])

# ---------------------------------------------------------------- 言葉

LANG_ENDING = OrderedDict([
    ("finale.amemaru.ending.reboot", "リンク・コアが目を覚ました。12の環が、すべて光っている"),
    ("finale.amemaru.ending.epilogue", "コネリアの大結晶の前に、光の扉が残った"),
    ("finale.amemaru.ending.door_touch", DOOR_TOUCH),
])
LANG_ADMIN = OrderedDict([
    ("commands.amemaru.finale.status.ending", "・エンディング：段取り %s（次まで %s秒）・再起動 %s・光の扉 %s・エピローグ %s"),
])


def lang_entries():
    after = OrderedDict()
    after["finale.amemaru.musubi.pierce_words"] = LANG_ENDING
    after["commands.amemaru.finale.status.severance"] = LANG_ADMIN
    return after


def check_words(cam):
    texts = []

    def walk(x):
        if isinstance(x, dict):
            for k, v in x.items():
                if k != "_comment":
                    walk(v)
        elif isinstance(x, list):
            for v in x:
                walk(v)
        elif isinstance(x, str):
            texts.append(x)
    built = {name: build(cam) for name, build in EVENTS.items()}
    for b in built.values():
        walk(b)
    for npc, (expression, lines) in EPILOGUE.items():
        walk(lines)
    walk(lang_entries())
    for t in texts:
        if t.startswith("amemaru:") or t.startswith("minecraft:"):
            continue
        for w in NG_WORDS:
            if w in t:
                raise SystemExit("出さない言葉「%s」があります：%s" % (w, t))
    ending = built["town/ending"]["steps"]

    def has(speaker, text):
        return any(s.get("type") == "amemaru:subtitle" and s.get("speaker") == speaker and s.get("text") == text for s in ending)
    for speaker, text in [("マルグリット", MARGUERITE), ("リリア", LILIA), ("ノア", NOA), ("", TABLET)] + \
            [("リンク・コア", t) for t in CORE_LAST] + [("ガルド", n) for n in KNIGHTS]:
        if not has(speaker, text):
            raise SystemExit("確定の言葉がありません：" + speaker + "「" + text + "」")
    # 順番（0-A 17章のとおり）：光 → マルグリット → ガルド → ドラン → セレナ → エルネスト → コアの最後の台詞 → 扉 → ノア
    order = []
    for s in ending:
        if s.get("type") == "amemaru:fx":
            order.append(s["name"])
        elif s.get("type") == "amemaru:subtitle" and s.get("speaker") in ("マルグリット", "ガルド", "ドラン", "エルネスト", "ノア",
                                                                         "リンク・コア"):
            order.append(s["speaker"])
        elif s.get("type") == "amemaru:sound" and s.get("sound") == "minecraft:block.bell.use":
            order.append("鐘")
    seq = []
    for o in order:
        if not seq or seq[-1] != o:
            seq.append(o)
    want = ["light_wave", "マルグリット", "ガルド", "ドラン", "鐘", "エルネスト", "リンク・コア", "door", "ノア"]
    got = [o for o in seq if o in want]
    if got != want:
        raise SystemExit("エンディングの順番が 0-A 17章と違います：" + " → ".join(got))
    if [s.get("text") for s in ending if s.get("speaker") == "ガルド"] != KNIGHTS:
        raise SystemExit("ガルドが呼ぶ団員の名前が、11人の並びと違います")
    # リリアの「ただいま」は、マルグリットの「おかえり」のあと
    texts_in_order = [s.get("text") for s in ending if s.get("type") == "amemaru:subtitle"]
    if texts_in_order.index(LILIA) < texts_in_order.index(MARGUERITE):
        raise SystemExit("リリアの「ただいま」が、マルグリットの言葉より先です")
    for b in built.values():
        for step in b["steps"]:
            if step.get("type") == "amemaru:subtitle" and len(step["text"]) > 60:
                raise SystemExit("字幕が60字をこえています：" + step["text"])
    for npc, (expression, lines) in EPILOGUE.items():
        for t in lines:
            if len(t) > 60:
                raise SystemExit("台詞が60字をこえています：" + t)
    if LANG_ENDING["finale.amemaru.ending.door_touch"] != DOOR_TOUCH:
        raise SystemExit("扉の言葉が確定と違います")
    return built


def merge_lang():
    after = lang_entries()
    for name in ("ja_jp.json", "en_us.json"):
        path = os.path.join(LANG, name)
        with open(path, encoding="utf-8") as fp:
            d = json.load(fp, object_pairs_hook=OrderedDict)
        for anchor, entries in after.items():
            items = [(k, v) for k, v in d.items() if k not in entries]
            keys = [k for k, _ in items]
            if anchor not in keys:
                raise SystemExit("言葉の目じるしがない: " + anchor)
            i = keys.index(anchor) + 1
            items = items[:i] + list(entries.items()) + items[i:]
            d = OrderedDict(items)
        with open(path, "w", encoding="utf-8") as fp:
            fp.write(json.dumps(d, ensure_ascii=False, indent=2) + "\n")


def main():
    cam = cameras()
    built = check_words(cam)
    for name, data in built.items():
        write(os.path.join(DEFS, "story_events", name + ".json"), data)
    for npc, (expression, lines) in EPILOGUE.items():
        write(os.path.join(DEFS, "dialogues", npc, "epilogue.json"), epilogue_dialogue(npc, expression, lines))
    write(os.path.join(DEFS, "npcs", "marguerite.json"), MARGUERITE_NPC)
    merge_lang()
    print("events", len(built), "epilogue", len(EPILOGUE), "lang", sum(len(v) for v in lang_entries().values()))


if __name__ == "__main__":
    main()
