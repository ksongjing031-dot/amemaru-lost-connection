"""塔の階の見本の絵（build_floor1.py の --render から呼ぶ）。

  floor1_map.png      上から見た地図（いちばん上のブロックの色と、陰。道・小川・石柱・広間・入口・湧く所の印）
  floor1_<所>.png     バニラのテクスチャで描いた絵（mapgen/render.py の Scene。範囲を切り出して描く）
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw

from mapgen.world import World, block

COLORS = {
    "grass_block": (106, 160, 72), "dirt": (134, 96, 67), "coarse_dirt": (119, 85, 59), "sand": (219, 207, 163),
    "gravel": (136, 126, 126), "clay": (160, 166, 179), "water": (63, 118, 228), "stone": (125, 125, 125),
    "andesite": (136, 136, 136), "polished_andesite": (132, 135, 134), "diorite": (188, 188, 188),
    "polished_diorite": (192, 193, 194), "calcite": (223, 224, 220), "stone_bricks": (122, 121, 122),
    "mossy_stone_bricks": (115, 121, 105), "cracked_stone_bricks": (118, 117, 118), "chiseled_stone_bricks": (119, 118, 119),
    "cobblestone": (127, 127, 127), "mossy_cobblestone": (110, 118, 94), "moss_block": (89, 109, 45),
    "moss_carpet": (89, 109, 45), "oak_leaves": (60, 110, 40), "birch_leaves": (96, 140, 60), "oak_log": (109, 85, 50),
    "birch_log": (216, 215, 210), "amemaru:lost_blank": (250, 252, 255), "amemaru:tower_pillar": (95, 227, 160),
    "amemaru:floor_seal": (255, 230, 160), "green_stained_glass": (102, 127, 51), "sea_lantern": (172, 199, 190),
    "prismarine": (99, 156, 151), "quartz_bricks": (234, 229, 221), "smooth_quartz": (236, 230, 223),
    "chiseled_quartz_block": (231, 226, 218), "quartz_pillar": (235, 230, 222), "light_blue_stained_glass_pane": (102, 153, 216),
    "grass": (106, 160, 72), "tall_grass": (106, 160, 72), "fern": (96, 150, 64), "dandelion": (255, 236, 79),
    "poppy": (237, 48, 44), "oxeye_daisy": (214, 230, 230), "azure_bluet": (200, 210, 220), "cornflower": (70, 100, 220),
    "lantern": (200, 160, 80), "spruce_sign": (115, 85, 50), "stone_brick_wall": (122, 121, 122),
    "mossy_stone_brick_wall": (115, 121, 105), "stone_brick_slab": (122, 121, 122), "mossy_stone_brick_slab": (115, 121, 105),
    "polished_andesite_stairs": (132, 135, 134), "chain": (60, 60, 70), "vine": (60, 110, 40),
    # 11月22日に足した所
    "dark_oak_leaves": (44, 88, 30), "dark_oak_log": (60, 46, 26), "dark_oak_wood": (60, 46, 26), "podzol": (106, 76, 40),
    "large_fern": (96, 150, 64), "brown_mushroom": (150, 110, 80), "red_mushroom": (200, 40, 40), "tuff": (108, 109, 102),
    "glow_lichen": (112, 140, 120), "amemaru:tower_chest": (255, 200, 40), "amemaru:tower_switch": (80, 220, 255),
    "amemaru:tower_gate": (120, 230, 255), "stone_brick_stairs": (122, 121, 122), "dirt_path": (148, 122, 65),
    "mossy_stone_brick_wall": (115, 121, 105), "cobblestone_slab": (127, 127, 127), "smooth_basalt": (72, 72, 78),
    "sea_lantern": (172, 199, 190), "water": (63, 118, 228), "oak_wood": (109, 85, 50),
}
SKIP_TOP = {"barrier", "light_blue_stained_glass_pane", "grass", "tall_grass", "fern", "dandelion", "poppy", "oxeye_daisy",
            "azure_bluet", "cornflower", "moss_carpet", "vine", "chain", "large_fern", "brown_mushroom", "red_mushroom", "glow_lichen"}
LEAVES = {"oak_leaves", "birch_leaves", "dark_oak_leaves"}


def top_map(f, data, path, scale=2):
    n = f.w
    top = np.zeros((n, n), dtype=int)
    rgb = np.zeros((n, n, 3), dtype=float)
    columns = {}
    for (x, y, z), st in f.blocks.items():
        if st[0] in SKIP_TOP:
            continue
        if y > columns.get((x, z), (-1, None))[0]:
            columns[(x, z)] = (y, st[0])
    for (x, z), (y, name) in columns.items():
        top[x, z] = y
        rgb[x, z] = COLORS.get(name, (200, 0, 200))
    # 陰（北西から光）
    shade = np.ones((n, n))
    dzx = np.zeros((n, n))
    dzx[1:, 1:] = top[1:, 1:] - top[:-1, :-1]
    shade += np.clip(dzx * 0.12, -0.35, 0.35)
    rgb = np.clip(rgb * shade[:, :, None], 0, 255)
    img = Image.fromarray(rgb.transpose(1, 0, 2).astype(np.uint8), "RGB").resize((n * scale, n * scale), Image.NEAREST)
    dr = ImageDraw.Draw(img)
    colors = {"tsunomofu": (255, 240, 200), "ishikure_soldier": (160, 160, 160), "crystal_bee": (120, 255, 200),
              "kakekiba_wolf": (255, 80, 80)}
    for z in data["spawns"]:
        cx, _, cz = z["center"]
        r = z["radius"]
        col = colors.get(z["enemy"].split(":")[1], (255, 0, 255))
        dr.ellipse(((cx - r) * scale, (cz - r) * scale, (cx + r) * scale, (cz + r) * scale), outline=col, width=2)
        for p in z.get("route", []):
            dr.rectangle(((p[0] - 1) * scale, (p[2] - 1) * scale, (p[0] + 1) * scale, (p[2] + 1) * scale), outline=col)
    for i, p in enumerate(data["pillars"]):
        x, _, z = p["pos"]
        dr.ellipse(((x - 4) * scale, (z - 4) * scale, (x + 4) * scale, (z + 4) * scale), outline=(255, 255, 0), width=3)
        dr.text(((x + 5) * scale, (z - 3) * scale), "P%d" % i, fill=(255, 255, 0))
    for c in data.get("chests", []):
        x, _, z = c["pos"]
        dr.rectangle(((x - 2) * scale, (z - 2) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 160, 0), width=2)
    for g in data.get("switches", []):
        for st in g["stones"]:
            dr.ellipse(((st[0] - 2) * scale, (st[2] - 2) * scale, (st[0] + 3) * scale, (st[2] + 3) * scale), outline=(0, 200, 255), width=2)
    for g in data.get("guardians", []):
        x, _, z = g["pos"]
        dr.rectangle(((x - 3) * scale, (z - 3) * scale, (x + 3) * scale, (z + 3) * scale), outline=(255, 0, 0), width=3)
    e = data["entrance"]["pos"]
    dr.rectangle(((e[0] - 2) * scale, (e[2] - 2) * scale, (e[0] + 2) * scale, (e[2] + 2) * scale), outline=(0, 255, 255), width=2)
    img.save(path)
    return path


def sub_world(f, x0, y0, z0, x1, y1, z1):
    """範囲を切り出した World（見本の絵のため。Modのブロックは、近い色のバニラのブロックに置きかえる）"""
    w = World(x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1)
    swap = {"amemaru:lost_blank": block("white_concrete"), "amemaru:tower_pillar": block("emerald_block"),
            "amemaru:floor_seal": block("yellow_stained_glass"), "amemaru:tower_chest": block("barrel", facing="up", open=False),
            "amemaru:tower_switch": block("chiseled_quartz_block"), "amemaru:tower_gate": block("light_blue_stained_glass")}
    for (x, y, z), st in f.blocks.items():
        if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1:
            if st[0] == "barrier":
                continue
            st = swap.get(st[0], st)
            w.blocks[(x - x0, y - y0, z - z0)] = st
    return w


def render_all(f, data, out, only=None):
    os.makedirs(out, exist_ok=True)
    print("描きました:", top_map(f, data, os.path.join(out, "floor1_map.png")))
    from mapgen.render import Scene
    hx, hz = 192, 58
    views = [
        # (名前, 範囲, 目, 見る所)
        ("hall_front", (hx - 40, 6, hz - 40, hx + 40, 47, hz + 66), (hx + 26, 34, hz + 92), (hx, 16, hz + 20)),
        ("hall_inside", (hx - 40, 6, hz - 40, hx + 40, 47, hz + 66), (hx + 2, 18, hz + 26), (hx - 6, 17, hz - 18)),
        ("hall_top", (hx - 40, 6, hz - 40, hx + 40, 47, hz + 66), (hx, 120, hz + 12), (hx, 10, hz + 11)),
    ]
    for (px, _, pz), i in zip([p["pos"] for p in data["pillars"]], range(3)):
        views.append(("pillar%d" % i, (px - 22, 4, pz - 22, px + 22, 40, pz + 22), (px + 14, 26, pz + 16), (px, 16, pz)))
    ex, _, ez = data["return_circle"]["center"]
    ex, ez = int(ex), int(ez)
    views.append(("entrance", (ex - 30, 4, ez - 60, ex + 30, 40, ez + 14), (ex + 6, 19, ez + 10), (ex - 4, 14, ez - 40)))
    views.append(("bridge", (150, 4, 170, 250, 40, 250), (176, 22, 236), (200, 11, 205)))
    # 11月22日に足した所：西の丘（東から・巻き道の上から）・洞・東の遺跡（上から・広場から）・北西の林・結晶の窪み・2つ目の小川
    views.append(("hill", (20, 4, 186, 120, 46, 280), (112, 30, 262), (62, 20, 230)))
    views.append(("hill_ledge", (20, 4, 186, 120, 46, 280), (44, 26, 250), (62, 27, 222)))
    views.append(("hill_cave", (36, 6, 200, 96, 30, 256), (80, 16, 233), (68, 14, 230)))
    views.append(("ruins_top", (280, 4, 160, 356, 46, 230), (318, 90, 236), (318, 8, 196)))
    views.append(("ruins_plaza", (280, 4, 160, 356, 46, 230), (292, 18, 196), (330, 12, 195)))
    views.append(("ruins_sanctum", (280, 4, 160, 356, 46, 230), (324, 25, 200), (336, 12, 192)))
    views.append(("woods", (40, 4, 60, 160, 46, 160), (150, 26, 118), (96, 14, 104)))
    views.append(("woods_floor", (40, 4, 60, 160, 46, 160), (124, 17, 112), (98, 15, 104)))
    views.append(("hollow", (300, 4, 40, 350, 40, 84), (334, 24, 78), (324, 12, 60)))
    views.append(("stream2", (100, 4, 260, 260, 40, 360), (190, 24, 350), (186, 10, 310)))
    # 11月23日：西の野の地割れ（北東の縁から谷を見下ろす・谷の底から橋を見上げる）と、南東の古い庭の迷路
    views.append(("rift", (90, 0, 180, 176, 40, 290), (170, 30, 196), (126, 6, 236)))
    views.append(("rift_floor", (90, 0, 180, 176, 40, 290), (138, 8, 244), (124, 12, 222)))
    views.append(("maze", (218, 4, 300, 292, 40, 362), (292, 30, 304), (250, 12, 332)))
    # 11月30日：1階の道中（東の岩場と切り通し・川べりの回り道・道標のたき火・丘の立石・古い祈り場・ツノモフの柵・狼の巣穴）
    views.append(("ridge", (196, 0, 140, 300, 46, 240), (206, 30, 214), (252, 14, 186)))
    views.append(("cut", (196, 0, 140, 300, 46, 240), (221, 13, 182), (262, 12, 191)))
    views.append(("river_path", (196, 0, 196, 340, 46, 270), (214, 22, 236), (276, 10, 246)))
    views.append(("rest_spot", (164, 6, 80, 222, 40, 124), (190, 21, 113), (190, 15, 96)))
    views.append(("hill_stones", (30, 10, 196, 96, 46, 250), (60, 36, 200), (58, 28, 218)))
    views.append(("pen", (180, 4, 240, 222, 36, 282), (190, 20, 250), (201, 12, 261)))
    views.append(("den", (44, 4, 38, 96, 44, 84), (80, 24, 72), (66, 14, 56)))
    if getattr(f, "prayer", None):
        rx, rz = f.prayer
        cy = f.cave_floor
        views.append(("prayer_room", (rx - 16, cy - 4, rz - 16, rx + 16, cy + 12, rz + 16), (rx + 1.6, cy + 2.4, rz + 1.2),
                      (rx - 2, cy + 1.5, rz - 2)))
        # 洞の真ん中から、つるに隠れた通路の口を見る
        import math as _m
        ccx, ccz = 62.5 + _m.cos(_m.radians(12.0)) * 6.0, 228.5 + _m.sin(_m.radians(12.0)) * 6.0
        ux, uz = _m.cos(_m.radians(215.0)), _m.sin(_m.radians(215.0))
        views.append(("prayer_entry", (rx - 8, cy - 4, rz - 8, rx + 24, cy + 12, rz + 24), (ccx - ux * 1.5, cy + 1.7, ccz - uz * 1.5),
                      (ccx + ux * 6.0, cy + 2.0, ccz + uz * 6.0)))
    for name, (x0, y0, z0, x1, y1, z1), eye, target in views:
        if only and name not in only:
            continue
        w = sub_world(f, x0, y0, z0, x1, y1, z1)
        sc = Scene(w)
        e = (eye[0] - x0, eye[1] - y0, eye[2] - z0)
        t = (target[0] - x0, target[1] - y0, target[2] - z0)
        path = os.path.join(out, "floor1_%s.png" % name)
        sc.render(eye=e, target=t, width=960, height=540, fov=70 if name != "hall_top" else 50, path=path)
        print("描きました:", path)
