"""階ごとの工房の装備（6職業の防具・武器7・盾）の見た目を書き出す共通の道具（11月30日）。

11月30日のご指示「章ごとの装備ではなく階層ごとに装備にしましょう」（お答え：1階からそろえる）で、4・5・7・8・9・10階に
1つずつシリーズを足すときに使う。階ごとのスクリプト（make_prayer_gear.py など）は、色・塗り方・形（防具6・武器7・盾）・
持ち物の絵だけを書き、書き出しと確認画像はここで行う。持ち方と大きさは流紋シリーズ・霜銀シリーズと同じ。
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from geomodel import GeoModel, mannequin, paint_mannequin  # noqa: E402
from make_gear_ancient_armor import ARMOR_BONES, PIECE_BONES, VIEWS, subset  # noqa: E402
import weapons  # noqa: E402
from make_gear_ancient_stone import SHIELD_FIRST, SHIELD_BLOCK, SHIELD_GUI  # noqa: E402

JOB_LABEL = {"knight": "ナイト", "wizard": "ウィザード", "healer": "ヒーラー", "archer": "アーチャー", "rogue": "ローグ",
             "monk": "モンク"}


def new_armor(name, tex_h=128):
    g = GeoModel(name, 128, tex_h)
    for b, pivot in ARMOR_BONES:
        g.bone(b, pivot)
    return g


def paint_model(g, painter_cls):
    g.pack()
    return g.paint(painter_cls(g), frames=1)


def preview(g, tex, path, scale=10):
    from render import render_many
    from PIL import Image
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    ims = [render_many([(man, mtex), (g, tex)], yaw=y, pitch=p, scale=scale, size=(260, 460), center=(0, 19, 0))
           for y, p, _ in VIEWS]
    s = Image.new("RGBA", (260 * 4, 460), (40, 44, 52, 255))
    for k, im in enumerate(ims):
        s.alpha_composite(im, (260 * k, 0))
    s.save(path)


def armor_sheet(path, title, subtitle, rarity_line, note, pieces, g, tex, icon_fn, palette=None):
    """pieces：(名前, 場所 head/chest/legs/feet, 品のID) の4つ。"""
    from setsheet import make_set_sheet
    man = mannequin()
    mtex = man.paint(paint_mannequin, frames=1)[0]
    full = [(man, mtex), (g, tex)]
    icons = [(label, icon_fn(item)) for label, _, item in pieces]
    piece_views = [(label, -145, 14, [(man, mtex), (subset(g, PIECE_BONES[slot]), tex)]) for label, slot, _ in pieces]
    items = [
        {"label": "フルセット", "rarity": rarity_line, "note": note, "pairs": full, "views": [(lab, y, p) for y, p, lab in VIEWS],
         "icons": icons},
        {"label": "部位ごと", "rarity": "着た場所だけ表示", "note": "", "pairs": full, "views": piece_views, "icons": icons,
         "icon_cell": 40},
    ]
    make_set_sheet(path, title, subtitle, items, palette=palette, row_h=460)


def save_item_icons(repo, names, icon_fn):
    base = os.path.join(repo, "src/main/resources/assets/amemaru")
    for name in names:
        icon_fn(name).save(os.path.join(base, "textures/item", name + ".png"))
        with open(os.path.join(base, "models/item", name + ".json"), "w", encoding="utf-8") as fp:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "amemaru:item/" + name}}, fp,
                      ensure_ascii=False, indent=2)
            fp.write("\n")


def run_armor(repo, out, sets, painter_cls, prefix, series_title, rarity_word, level, icon_fn, palette=None, preview_only=False):
    """sets：職業 → {"build", "title", "pieces", "note"}。geo/armor/<prefix>_<職業> と docs/gear/<prefix>_<職業>_sheet.png。"""
    for job, cfg in sets.items():
        g = cfg["build"]()
        frames = paint_model(g, painter_cls)
        used = max(c.uv[1] + c.block()[1] for c in g.elements)
        print(g.name, "部品", len(g.elements), "光る部品", sum(1 for c in g.elements if c.glow), "絵の使った高さ", used, "/", g.tex_h)
        if used > g.tex_h:
            raise SystemExit(g.name + "：絵の高さが足りない")
        preview(g, frames[0], os.path.join(out, "%s_%s_preview.png" % (prefix, job)))
        if preview_only:
            continue
        g.save(repo, "armor", frames)
        armor_sheet(os.path.join(repo, "docs/gear", "%s_%s_sheet.png" % (prefix, job)), cfg["title"], series_title,
                    "%s・Lv%d・%s専用" % (rarity_word, level, JOB_LABEL[job]), cfg["note"], cfg["pieces"], g, frames[0], icon_fn,
                    palette=palette)


def run_weapons(repo, out, weapon_list, shield, painter_cls, icon_fn, credit, sheet_path, title, subtitle, rarity_line,
                palette=None, frames=1):
    """weapon_list：(作る関数, 種類, 持ち方の関数, 名前, 説明)。shield：(作る関数, 品のID, 名前, 説明) か None。"""
    rows = []
    for build, kind, disp, label, note in weapon_list:
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(painter_cls(m), frames=frames)
        icon = icon_fn(m.name)
        weapons.export_weapon(repo, m.name, m, tex, icon, kind, credit, display=disp())
        rows.append({"label": label, "rarity": rarity_line, "note": note, "model": m, "tex": tex[0], "icon": icon})
        print("wrote", m.name, "部品", len(m.elements), "光る部品", sum(1 for e in m.elements if e.glow))
    if shield:
        build, item, label, note = shield
        m = build()
        m.cull_hidden_faces()
        m.pack()
        tex = m.paint(painter_cls(m), frames=frames)
        normal, blocking = weapons.shield_display(SHIELD_FIRST, SHIELD_BLOCK, third_scale=0.95, gui=SHIELD_GUI)
        weapons.export_shield(repo, item, m, tex, credit, normal, blocking)
        rows.append({"label": label, "rarity": rarity_line, "note": note, "model": m, "tex": tex[0], "gui": SHIELD_GUI})
        print("wrote", item, "部品", len(m.elements))
    from setsheet import make_set_sheet
    make_set_sheet(sheet_path, title, subtitle, rows, palette=palette)
    import shutil
    shutil.copy(sheet_path, os.path.join(out, os.path.basename(sheet_path)))
