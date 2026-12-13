"""12月13日：Lv32〜95 のスキル（どの職業も アクティブ8・パッシブ6）と、ローグの透明化・掠め取り・毒の極み・盗賊の勘のアイコン【仮素材】。

使い方: python3 tools/artgen/make_skills1213_icons.py   （リポジトリの一番上で）

作るもの（make_phase6_icons.py と同じ「結晶と糸」の下地・色・ふち。部品も同じものを使う）:
  textures/gui/skill/<職業>/<名前>.png  スキルのアイコン（32x32）。88個
  textures/mob_effect/<名前>.png       状態のアイコン（18x18）。透明（invisible）・獲物の印（loot_mark）

同じ名前・同じ大きさで描き直したファイルを置けば、コードを変えずに差し替えられる。
"""
import math
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from make_phase2_art import (CLEAR, FIRE, GOLD, GOLD_DARK, GOLD_LIGHT, ICE, KNIGHT, OUTLINE, STEEL,  # noqa: E402
                             STEEL_DARK, VIOLET, WHITE, WIZARD, effect_icon, hexc, mix, save, shield_shape, sparkle, star,
                             sword, symbol)
from make_phase6_icons import (ARCHER, BELL, BLADE, EARTH, EARTH_DARK, FEATHER, FIST, FIST_DARK, FROST, HEALER,  # noqa: E402
                               KI, LIFE, LIFE_DARK, MARK_RED, MONK, PETAL, ROGUE, SAGE, SHADOW, SHADOW_DARK, SKIN, SMOKE,
                               THUNDER, VENOM, VENOM_DARK, WIND, WOOD_LIGHT, arrow, bell, bolt, bow, chain_links,
                               cloud, comet, cross, dagger, droplet, eye, fist, flower, greatsword, palm, person, plus_mark,
                               ring, snowflake, swirl, up_arrow, waves)

COIN = hexc("FFD25A")
COIN_DARK = hexc("B88A2A")
CROWN = hexc("FFE27A")
NOVA = hexc("FFB0E8")


# ================================================================ 小さな部品
def rays(c, cx, cy, r0, r1, n, col, width=1, rot=0):
    for i in range(n):
        a = math.radians(rot + i * 360 / n)
        c.line([(cx + math.cos(a) * r0, cy + math.sin(a) * r0), (cx + math.cos(a) * r1, cy + math.sin(a) * r1)], col, width)


def crown(c, cx, cy, w, col=CROWN):
    c.poly([(cx - w, cy + 3), (cx - w, cy - 2), (cx - w / 2, cy + 1), (cx, cy - 4), (cx + w / 2, cy + 1), (cx + w, cy - 2),
            (cx + w, cy + 3)], fill=col)
    c.line([(cx - w, cy + 3), (cx + w, cy + 3)], GOLD_DARK, 1)


def coin(c, cx, cy, r):
    c.ellipse(cx - r, cy - r, cx + r, cy + r, fill=COIN)
    c.ellipse(cx - r + 2, cy - r + 2, cx + r - 2, cy + r - 2, outline=COIN_DARK, width=1)
    c.px(cx - r / 2, cy - r / 2, WHITE)


def crack(c, x, y, col=EARTH_DARK):
    c.line([(x, y), (x - 3, y + 3), (x - 1, y + 5), (x - 4, y + 8)], col, 1)
    c.line([(x, y), (x + 3, y + 2), (x + 2, y + 5), (x + 5, y + 7)], col, 1)


def ground(c, y, col=EARTH, dark=EARTH_DARK):
    c.rect(3, y, 28, y + 3, col)
    c.line([(3, y), (28, y)], dark, 1)


def icicle(c, x, y, h, col=ICE):
    c.poly([(x - 1.5, y), (x + 1.5, y), (x, y + h)], fill=col)
    c.px(x - 0.5, y + 1, WHITE)


def flame(c, cx, cy, s, col=FIRE, core=GOLD_LIGHT):
    c.poly([(cx, cy - s * 1.6), (cx + s, cy), (cx + s * 0.6, cy + s * 0.8), (cx - s * 0.6, cy + s * 0.8), (cx - s, cy)], fill=col)
    c.poly([(cx, cy - s * 0.7), (cx + s * 0.45, cy + s * 0.2), (cx, cy + s * 0.6), (cx - s * 0.45, cy + s * 0.2)], fill=core)


def footprint(c, x, y, col):
    c.ellipse(x - 2, y - 3, x + 2, y + 2, fill=col)
    c.ellipse(x - 1.5, y + 3, x + 1.5, y + 5, fill=col)


def hat(c, cx, cy, col=VIOLET):
    c.poly([(cx, cy - 12), (cx + 7, cy + 2), (cx - 7, cy + 2)], fill=col)
    c.rect(cx - 10, cy + 2, cx + 10, cy + 4, col)
    star(c, cx + 1, cy - 4, 2.5, 1.1, GOLD_LIGHT)


def target(c, cx, cy, r):
    for i, rr in enumerate((r, r * 0.66, r * 0.33)):
        c.ellipse(cx - rr, cy - rr, cx + rr, cy + rr, outline=MARK_RED if i % 2 == 0 else WHITE, width=1)


def ghost(c, cx, top, col):
    """半分すけた人影（透明化）。"""
    person(c, cx, top, col, 1.1)
    for y in range(int(top), int(top) + 20, 3):
        c.line([(cx - 7, y), (cx + 7, y)], CLEAR, 1)


# ================================================================ ナイト
def k_oath_aegis(c):
    ring(c, 16, 16, 13, GOLD_LIGHT)
    shield_shape(c, 16, 6, 14, 18, KNIGHT, GOLD, emblem=GOLD_LIGHT)
    sparkle(c, 5, 7, GOLD_LIGHT)
    sparkle(c, 27, 25, GOLD_LIGHT)


def k_chain_ward(c):
    shield_shape(c, 16, 7, 12, 16, STEEL_DARK, STEEL)
    chain_links(c, 3, 26, 29, 6, 7, GOLD)
    chain_links(c, 3, 6, 29, 26, 7, STEEL)


def k_fortress_roar(c):
    c.rect(5, 16, 13, 27, STEEL_DARK)
    for x in (5, 9):
        c.rect(x, 13, x + 2, 16, STEEL_DARK)
    c.poly([(12, 20), (20, 15), (20, 25)], fill=GOLD)
    waves(c, 20, 20, (5, 8, 11), GOLD_LIGHT, -45, 45, 2)


def k_holy_judgment(c):
    rays(c, 16, 8, 3, 9, 8, GOLD_LIGHT)
    sword(c, 16, 4, 16, 27, STEEL, WHITE, 3)
    c.line([(11, 9), (21, 9)], GOLD, 2)
    c.line([(8, 28), (24, 28)], GOLD_LIGHT, 1)


def k_spiral_cleave(c):
    swirl(c, 16, 16, 13, KNIGHT, 1.6, 2)
    greatsword(c, 6, 26, 25, 7)


def k_dragon_thrust(c):
    comet(c, 23, 9, 3, (14, -12), FIRE)
    greatsword(c, 5, 27, 22, 10)
    c.poly([(22, 10), (27, 5), (24, 12)], fill=WHITE)


def k_ground_breaker(c):
    ground(c, 22)
    greatsword(c, 16, 3, 16, 22)
    c.line([(11, 7), (21, 7)], GOLD, 2)
    crack(c, 16, 23)
    for x in (7, 25):
        c.rect(x, 18, x + 2, 20, EARTH)


def k_heaven_earth_split(c):
    c.rect(3, 3, 28, 14, mix(KNIGHT, CLEAR, 0.6))
    ground(c, 22)
    c.line([(16, 2), (16, 29)], WHITE, 2)
    c.line([(16, 2), (16, 29)], GOLD_LIGHT, 1)
    greatsword(c, 7, 27, 24, 6)
    sparkle(c, 16, 15, WHITE, 3)


def k_fortress_body(c):
    shield_shape(c, 13, 6, 14, 18, STEEL_DARK, STEEL, emblem=STEEL)
    up_arrow(c, 25, 9)


def k_guardian_vow(c):
    shield_shape(c, 13, 6, 14, 18, KNIGHT, GOLD)
    cross(c, 13, 14, 3, MARK_RED, WHITE)
    plus_mark(c, 26, 7)


def k_aegis_field(c):
    ring(c, 16, 16, 13, mix(KNIGHT, WHITE, 0.4), 2)
    ring(c, 16, 16, 9, GOLD_LIGHT)
    shield_shape(c, 16, 10, 8, 11, KNIGHT, GOLD)


def k_brute_force(c):
    greatsword(c, 5, 26, 21, 10)
    c.line([(16, 19), (13, 16)], GOLD, 2)
    up_arrow(c, 25, 8)


def k_greatsword_essence(c):
    greatsword(c, 5, 26, 26, 5)
    greatsword(c, 5, 5, 26, 26)
    star(c, 16, 16, 5, 2.2, GOLD_LIGHT)


def k_giant_slayer(c):
    c.ellipse(9, 3, 27, 21, fill=EARTH_DARK)
    c.poly([(11, 6), (8, 1), (14, 5)], fill=EARTH)
    c.poly([(25, 6), (28, 1), (22, 5)], fill=EARTH)
    c.ellipse(13, 9, 16, 12, fill=MARK_RED)
    c.ellipse(20, 9, 23, 12, fill=MARK_RED)
    greatsword(c, 3, 29, 18, 14)


# ================================================================ ウィザード
def w_constellation_arrows(c):
    pts = [(5, 22), (11, 13), (18, 17), (25, 7)]
    c.line(pts, mix(WIZARD, WHITE, 0.4), 1)
    for x, y in pts:
        star(c, x, y, 2.6, 1.1, GOLD_LIGHT)
    for y in (24, 28):
        c.line([(14, y), (26, y - 6)], WIZARD, 1)
        c.poly([(27, y - 7), (24, y - 7), (26, y - 4)], fill=WHITE)


def w_celestial_sphere(c):
    c.ellipse(6, 6, 26, 26, fill=mix(WIZARD, CLEAR, 0.45), outline=WIZARD, width=1)
    c.arc((3, 12, 29, 20), 0, 360, GOLD_LIGHT, 1)
    for x, y in ((11, 11), (20, 20), (19, 10)):
        sparkle(c, x, y, WHITE, 1)


def w_supernova(c):
    rays(c, 16, 16, 5, 14, 12, NOVA, 2)
    rays(c, 16, 16, 4, 10, 12, WHITE, 1, 15)
    c.ellipse(11, 11, 21, 21, fill=GOLD_LIGHT)
    c.ellipse(13, 13, 19, 19, fill=WHITE)


def w_galactic_torrent(c):
    swirl(c, 16, 16, 14, WIZARD, 2.0, 2)
    swirl(c, 16, 16, 9, NOVA, 1.6, 1)
    comet(c, 25, 24, 2, (-8, -6), GOLD_LIGHT)
    sparkle(c, 7, 7, WHITE)


def w_ice_lance_rain(c):
    for x, y, h in ((7, 3, 11), (14, 8, 13), (21, 2, 12), (26, 11, 9), (10, 17, 10)):
        icicle(c, x, y, h, FROST)
    c.line([(3, 29), (29, 29)], ICE, 1)


def w_thunder_dragon(c):
    bolt(c, [(4, 26), (10, 18), (8, 14), (16, 9), (14, 5), (24, 3)])
    c.poly([(24, 3), (29, 6), (25, 8)], fill=THUNDER)
    c.ellipse(25, 4, 27, 6, fill=MARK_RED)
    bolt(c, [(18, 28), (22, 20), (20, 17), (27, 12)], mix(THUNDER, WIZARD, 0.4))


def w_eternal_frost(c):
    ring(c, 16, 16, 13, ICE, 1)
    snowflake(c, 16, 16, 11, FROST)
    snowflake(c, 16, 16, 6, WHITE)
    for a in range(0, 360, 60):
        rad = math.radians(a)
        c.px(16 + math.cos(rad) * 13, 16 + math.sin(rad) * 13, WHITE)


def w_final_thunder(c):
    crown(c, 16, 6, 7)
    bolt(c, [(16, 10), (10, 18), (17, 18), (11, 29)])
    rays(c, 11, 29, 2, 5, 6, THUNDER)


def w_star_mana(c):
    star(c, 13, 16, 10, 4.5, GOLD_LIGHT)
    up_arrow(c, 26, 8)


def w_meteor_crit(c):
    comet(c, 18, 18, 4, (12, 10), FIRE)
    plus_mark(c, 26, 7, MARK_RED)
    plus_mark(c, 26, 25)


def w_starlight_peak(c):
    ring(c, 16, 16, 12, WIZARD, 2)
    star(c, 16, 16, 9, 4, GOLD_LIGHT)
    sparkle(c, 27, 5, WHITE)


def w_cold_focus(c):
    snowflake(c, 11, 12, 8, FROST)
    eye(c, 20, 22, 7, 3, WHITE, FROST)


def w_frost_peak(c):
    snowflake(c, 13, 16, 11, FROST)
    snowflake(c, 13, 16, 5, WHITE)
    up_arrow(c, 26, 8, ICE)


def w_archmage(c):
    hat(c, 16, 15, WIZARD)
    for x in (6, 26):
        sparkle(c, x, 25, GOLD_LIGHT)
    c.line([(9, 26), (23, 26)], GOLD_LIGHT, 1)


# ================================================================ ヒーラー
def h_healing_spring(c):
    waves(c, 16, 26, (4, 8, 12), LIFE, 180, 360, 1)
    droplet(c, 16, 14, 5, SAGE)
    plus_mark(c, 24, 8, LIFE)


def h_life_flame(c):
    palm(c, 16, 22, 6, SKIN)
    flame(c, 16, 11, 5, LIFE, WHITE)


def h_grand_chorus(c):
    for cx, cy, s in ((8, 9, 8), (24, 9, 8), (16, 14, 11)):
        bell(c, cx, cy, s)
    waves(c, 16, 26, (4, 7), BELL, 200, 340, 1)


def h_heaven_veil(c):
    person(c, 16, 14, mix(HEALER, WHITE, 0.3), 0.9)
    for i, r in enumerate((13, 10)):
        c.arc((16 - r, 16 - r, 16 + r, 16 + r), 190, 350, mix(GOLD_LIGHT, WHITE, i * 0.5), 2)
    sparkle(c, 6, 6, WHITE)


def h_holy_bell_strike(c):
    bell(c, 13, 5, 12)
    rays(c, 22, 21, 3, 8, 6, GOLD_LIGHT, 1, 10)
    c.ellipse(20, 19, 24, 23, fill=WHITE)


def h_halo_grace(c):
    c.ellipse(9, 3, 23, 8, outline=GOLD_LIGHT, width=2)
    person(c, 16, 10, HEALER, 1.0)
    up_arrow(c, 26, 22)


def h_judgment_light(c):
    c.rect(13, 2, 19, 25, mix(GOLD_LIGHT, CLEAR, 0.3))
    c.line([(16, 2), (16, 25)], WHITE, 2)
    ground(c, 25, mix(GOLD, EARTH, 0.4), GOLD_DARK)
    rays(c, 16, 25, 3, 8, 6, GOLD_LIGHT, 1, 180)


def h_celestial_bell(c):
    bell(c, 16, 6, 16)
    for x, y in ((5, 5), (27, 9), (6, 24), (26, 26)):
        star(c, x, y, 2.5, 1.0, GOLD_LIGHT)


def h_deep_mercy(c):
    cross(c, 13, 16, 7, LIFE, WHITE)
    up_arrow(c, 26, 8, LIFE)


def h_full_spring(c):
    droplet(c, 13, 18, 7, SAGE)
    plus_mark(c, 25, 7, LIFE)
    plus_mark(c, 26, 24, LIFE)


def h_life_keeper(c):
    person(c, 12, 6, HEALER, 1.1)
    shield_shape(c, 23, 14, 9, 12, LIFE_DARK, LIFE)


def h_light_grace(c):
    sparkle(c, 13, 16, GOLD_LIGHT, 7)
    sparkle(c, 13, 16, WHITE, 3)
    up_arrow(c, 26, 8)


def h_blessing_peak(c):
    bell(c, 14, 7, 13)
    star(c, 25, 7, 4, 1.8, GOLD_LIGHT)


def h_miracle(c):
    flower(c, 16, 17, 7, PETAL)
    rays(c, 16, 17, 10, 14, 8, GOLD_LIGHT)


# ================================================================ アーチャー
def a_hawk_arrow(c):
    arrow(c, 5, 26, 24, 7, WOOD_LIGHT, WHITE, FEATHER, 2)
    c.poly([(13, 12), (4, 8), (10, 15)], fill=FEATHER)
    c.poly([(19, 18), (23, 27), (16, 21)], fill=FEATHER)


def a_piercing_light(c):
    c.line([(3, 16), (29, 16)], mix(GOLD_LIGHT, CLEAR, 0.3), 5)
    arrow(c, 4, 16, 25, 16, WOOD_LIGHT, WHITE, FEATHER, 1)
    target(c, 25, 16, 4)


def a_star_piercer(c):
    star(c, 23, 9, 6, 2.6, GOLD_LIGHT)
    arrow(c, 4, 28, 21, 11, WOOD_LIGHT, WHITE, FEATHER, 2)
    sparkle(c, 8, 8, WHITE)


def a_farsight_arrow(c):
    eye(c, 11, 10, 7, 3, WHITE, ARCHER)
    arrow(c, 5, 27, 26, 19, WOOD_LIGHT, WHITE, FEATHER, 1)
    target(c, 26, 19, 3)


def a_rapid_dance(c):
    swirl(c, 16, 16, 12, WIND, 1.4, 1)
    arrow(c, 4, 22, 20, 8, WOOD_LIGHT, WHITE, FEATHER)
    arrow(c, 10, 28, 26, 14, WOOD_LIGHT, WHITE, FEATHER)


def a_hundred_rain(c):
    for x, y in ((5, 4), (11, 9), (17, 3), (23, 8), (8, 16), (14, 19), (21, 15), (26, 20)):
        arrow(c, x, y, x, y + 6, WOOD_LIGHT, WHITE, FEATHER)
    c.line([(3, 29), (29, 29)], ARCHER, 1)


def a_storm_volley(c):
    for a in (-40, -20, 0, 20, 40):
        rad = math.radians(a - 90)
        arrow(c, 16, 28, 16 + math.cos(rad) * 20, 28 + math.sin(rad) * 20, WOOD_LIGHT, WHITE, FEATHER)
    waves(c, 16, 28, (24,), WIND, 220, 320, 1)


def a_gale_tempest(c):
    swirl(c, 16, 16, 14, WIND, 2.2, 2)
    for x0, y0, x1, y1 in ((4, 8, 12, 4), (22, 26, 29, 20), (5, 24, 9, 17)):
        arrow(c, x0, y0, x1, y1, WOOD_LIGHT, WHITE, FEATHER)


def a_hunter_eye(c):
    eye(c, 14, 16, 10, 5, WHITE, ARCHER)
    plus_mark(c, 26, 6)


def a_vital_shot(c):
    target(c, 18, 14, 10)
    arrow(c, 3, 29, 17, 15, WOOD_LIGHT, WHITE, FEATHER, 1)
    plus_mark(c, 27, 27, MARK_RED)


def a_sniping_peak(c):
    bow(c, 18, 16, 12, 110, 250, WOOD_LIGHT, WHITE)
    star(c, 23, 16, 5, 2.2, GOLD_LIGHT)


def a_wind_feet(c):
    for y in (10, 16, 22):
        c.line([(4, y), (18, y)], mix(WIND, CLEAR, (y - 10) / 24), 1)
    footprint(c, 20, 18, WIND)
    up_arrow(c, 26, 7, WIND)


def a_rapid_peak(c):
    for x in (8, 14, 20):
        arrow(c, x, 27, x, 9, WOOD_LIGHT, WHITE, FEATHER)
    up_arrow(c, 27, 8)


def a_dragon_bow(c):
    bow(c, 14, 16, 12, 110, 250, mix(WOOD_LIGHT, FIRE, 0.4), WHITE)
    flame(c, 23, 18, 5, FIRE, GOLD_LIGHT)


# ================================================================ ローグ
def r_vanish(c):
    ghost(c, 16, 4, mix(SHADOW, CLEAR, 0.35))
    for x, y in ((6, 8), (26, 12), (8, 24), (25, 26)):
        sparkle(c, x, y, mix(WHITE, CLEAR, 0.3), 1)


def r_plunder(c):
    dagger(c, 6, 25, 20, 9)
    coin(c, 23, 22, 6)
    sparkle(c, 27, 13, WHITE, 1)


def r_shadow_walk(c):
    person(c, 11, 6, mix(SHADOW_DARK, CLEAR, 0.2), 1.0)
    dagger(c, 26, 24, 16, 12)
    for x in (4, 7):
        c.line([(x, 28), (x + 5, 28)], SHADOW, 1)


def r_thousand_shadows(c):
    for a in range(0, 360, 45):
        rad = math.radians(a)
        x0, y0 = 16 + math.cos(rad) * 5, 16 + math.sin(rad) * 5
        x1, y1 = 16 + math.cos(rad) * 13, 16 + math.sin(rad) * 13
        dagger(c, x0, y0, x1, y1, mix(BLADE, SHADOW, 0.3 if a % 90 else 0.0))
    c.ellipse(13, 13, 19, 19, fill=SHADOW_DARK)


def r_shadow_execution(c):
    c.line([(5, 5), (27, 27)], MARK_RED, 3)
    c.line([(27, 5), (5, 27)], MARK_RED, 3)
    dagger(c, 9, 23, 23, 9)
    c.ellipse(13, 13, 19, 19, outline=WHITE, width=1)


def r_shadowless_dance(c):
    swirl(c, 16, 16, 13, SHADOW, 1.8, 2)
    dagger(c, 5, 10, 13, 4)
    dagger(c, 27, 22, 19, 28)
    sparkle(c, 16, 16, WHITE, 2)


def r_venom_fangs(c):
    for x in (11, 21):
        c.poly([(x - 3, 5), (x + 3, 5), (x, 20)], fill=WHITE)
        droplet(c, x, 25, 2.5, VENOM)
    c.arc((5, 0, 27, 10), 20, 160, VENOM_DARK, 2)


def r_toxic_fog(c):
    cloud(c, 16, 15, 7, mix(VENOM, SMOKE, 0.5), VENOM_DARK)
    for x, y in ((8, 26), (16, 28), (24, 25)):
        droplet(c, x, y, 2, VENOM)


def r_corrosion_storm(c):
    swirl(c, 16, 16, 14, VENOM, 2.0, 2)
    swirl(c, 16, 16, 8, VENOM_DARK, 1.5, 1)
    droplet(c, 25, 8, 3, VENOM)
    droplet(c, 7, 25, 3, VENOM)


def r_death_sting(c):
    dagger(c, 6, 26, 23, 9, mix(BLADE, VENOM, 0.4))
    droplet(c, 26, 22, 3.5, VENOM)
    c.ellipse(20, 3, 28, 11, outline=MARK_RED, width=1)


def r_venom_climax(c):
    for i in range(5):
        a = math.radians(-90 + i * 72)
        droplet(c, 16 + math.cos(a) * 10, 17 + math.sin(a) * 10, 2.6, VENOM)
    rays(c, 16, 17, 2, 6, 8, WHITE)


def r_thief_luck(c):
    coin(c, 12, 18, 7)
    coin(c, 22, 11, 5)
    sparkle(c, 26, 23, GOLD_LIGHT, 2)


def r_shadow_stride(c):
    for x, y in ((7, 24), (13, 18), (19, 12)):
        footprint(c, x, y, SHADOW)
    up_arrow(c, 26, 7, ROGUE)


def r_assassin_eye(c):
    eye(c, 14, 11, 9, 4, WHITE, MARK_RED)
    dagger(c, 8, 28, 22, 18)


def r_shadow_peak(c):
    dagger(c, 6, 26, 21, 11)
    star(c, 24, 8, 5, 2.2, GOLD_LIGHT)


def r_toxicologist(c):
    c.rect(12, 4, 20, 9, STEEL)
    c.ellipse(7, 9, 25, 27, fill=mix(VENOM, CLEAR, 0.25), outline=VENOM_DARK, width=1)
    c.line([(9, 19), (23, 19)], VENOM_DARK, 1)
    plus_mark(c, 27, 6, VENOM)


def r_venom_body(c):
    person(c, 12, 5, SHADOW, 1.1)
    droplet(c, 23, 22, 4.5, VENOM)


def r_shadow_king(c):
    crown(c, 16, 7, 8)
    dagger(c, 8, 28, 23, 13)
    c.ellipse(5, 14, 11, 20, fill=SHADOW_DARK)


# ================================================================ モンク
def m_rending_fist(c):
    fist(c, 13, 16, 7, FIST, FIST_DARK)
    rays(c, 24, 16, 2, 6, 5, WHITE, 1, -60)
    crack(c, 24, 20, FIST_DARK)


def m_whirl_fist(c):
    swirl(c, 16, 16, 13, KI, 1.7, 2)
    fist(c, 16, 16, 5, FIST, FIST_DARK)


def m_adamant_crush(c):
    ground(c, 23)
    fist(c, 16, 12, 6, FIST, FIST_DARK)
    for x in (9, 23):
        c.line([(x, 4), (x, 8)], WHITE, 1)
    crack(c, 16, 24)


def m_overlord_fists(c):
    for cx, cy, s in ((9, 10, 4), (22, 10, 4), (9, 22, 4), (22, 22, 4)):
        fist(c, cx, cy, s, FIST, FIST_DARK)
    rays(c, 16, 16, 1, 3, 4, WHITE, 1, 45)
    crown(c, 16, 3, 5)


def m_flowing_palm(c):
    waves(c, 10, 16, (6, 10, 14), KI, -50, 50, 1)
    palm(c, 12, 18, 6, SKIN)


def m_ki_shield(c):
    ring(c, 16, 16, 13, KI, 2)
    ring(c, 16, 16, 9, mix(KI, WHITE, 0.5), 1)
    palm(c, 16, 18, 5, SKIN)


def m_sky_kick(c):
    c.poly([(8, 26), (13, 26), (24, 9), (21, 6)], fill=SKIN)
    c.poly([(21, 6), (27, 4), (25, 10)], fill=FIST)
    for i in range(3):
        c.line([(4 + i * 3, 29), (8 + i * 3, 20)], mix(KI, CLEAR, i * 0.3), 1)


def m_selfless_state(c):
    ring(c, 16, 16, 13, mix(KI, WHITE, 0.3), 1)
    person(c, 16, 6, MONK, 1.0)
    c.line([(8, 24), (24, 24)], FIST_DARK, 2)
    sparkle(c, 16, 3, WHITE, 1)


def m_steel_fist(c):
    fist(c, 13, 17, 7, STEEL, STEEL_DARK)
    up_arrow(c, 26, 8)


def m_hard_peak(c):
    fist(c, 13, 18, 7, FIST, FIST_DARK)
    star(c, 25, 7, 4.5, 2, GOLD_LIGHT)


def m_destruction(c):
    c.ellipse(6, 6, 26, 26, fill=EARTH_DARK)
    crack(c, 16, 8, OUTLINE)
    crack(c, 12, 16, OUTLINE)
    plus_mark(c, 27, 5, MARK_RED)


def m_supple_body(c):
    person(c, 12, 5, MONK, 1.1)
    waves(c, 22, 16, (4, 7), KI, -60, 60, 1)


def m_heaven_breath(c):
    swirl(c, 14, 16, 11, KI, 1.5, 2)
    plus_mark(c, 26, 6, MARK_RED)
    plus_mark(c, 26, 26, KI)


def m_fist_saint(c):
    crown(c, 16, 6, 8)
    fist(c, 16, 19, 7, FIST, FIST_DARK)
    sparkle(c, 5, 25, GOLD_LIGHT, 1)


# ================================================================ 状態
def e_invisible(c):
    """透明（ローグの透明化）：すけた人影と、きらめき。"""
    c.ellipse(6, 2, 12, 8, fill=mix(SHADOW, CLEAR, 0.4))
    c.poly([(4, 16), (6, 9), (12, 9), (14, 16)], fill=mix(SHADOW, CLEAR, 0.4))
    for y in (4, 7, 10, 13):
        c.line([(3, y), (15, y)], CLEAR, 1)
    sparkle(c, 15, 3, WHITE, 1)


def e_loot_mark(c):
    """獲物の印（ローグの掠め取り）：金貨と、狙いの輪。"""
    c.ellipse(2, 2, 16, 16, outline=MARK_RED, width=1)
    c.ellipse(5, 5, 13, 13, fill=COIN)
    c.ellipse(7, 7, 11, 11, outline=COIN_DARK, width=1)
    c.px(6, 6, WHITE)


SKILLS = {
    # ナイト
    "knight/oath_aegis": (k_oath_aegis, KNIGHT), "knight/chain_ward": (k_chain_ward, KNIGHT),
    "knight/fortress_roar": (k_fortress_roar, KNIGHT), "knight/holy_judgment": (k_holy_judgment, KNIGHT),
    "knight/spiral_cleave": (k_spiral_cleave, KNIGHT), "knight/dragon_thrust": (k_dragon_thrust, KNIGHT),
    "knight/ground_breaker": (k_ground_breaker, KNIGHT), "knight/heaven_earth_split": (k_heaven_earth_split, KNIGHT),
    "knight/fortress_body": (k_fortress_body, KNIGHT), "knight/guardian_vow": (k_guardian_vow, KNIGHT),
    "knight/aegis_field": (k_aegis_field, KNIGHT), "knight/brute_force": (k_brute_force, KNIGHT),
    "knight/greatsword_essence": (k_greatsword_essence, KNIGHT), "knight/giant_slayer": (k_giant_slayer, KNIGHT),
    # ウィザード
    "wizard/constellation_arrows": (w_constellation_arrows, WIZARD), "wizard/celestial_sphere": (w_celestial_sphere, WIZARD),
    "wizard/supernova": (w_supernova, WIZARD), "wizard/galactic_torrent": (w_galactic_torrent, WIZARD),
    "wizard/ice_lance_rain": (w_ice_lance_rain, WIZARD), "wizard/thunder_dragon": (w_thunder_dragon, WIZARD),
    "wizard/eternal_frost": (w_eternal_frost, WIZARD), "wizard/final_thunder": (w_final_thunder, WIZARD),
    "wizard/star_mana": (w_star_mana, WIZARD), "wizard/meteor_crit": (w_meteor_crit, WIZARD),
    "wizard/starlight_peak": (w_starlight_peak, WIZARD), "wizard/cold_focus": (w_cold_focus, WIZARD),
    "wizard/frost_peak": (w_frost_peak, WIZARD), "wizard/archmage": (w_archmage, WIZARD),
    # ヒーラー
    "healer/healing_spring": (h_healing_spring, HEALER), "healer/life_flame": (h_life_flame, HEALER),
    "healer/grand_chorus": (h_grand_chorus, HEALER), "healer/heaven_veil": (h_heaven_veil, HEALER),
    "healer/holy_bell_strike": (h_holy_bell_strike, HEALER), "healer/halo_grace": (h_halo_grace, HEALER),
    "healer/judgment_light": (h_judgment_light, HEALER), "healer/celestial_bell": (h_celestial_bell, HEALER),
    "healer/deep_mercy": (h_deep_mercy, HEALER), "healer/full_spring": (h_full_spring, HEALER),
    "healer/life_keeper": (h_life_keeper, HEALER), "healer/light_grace": (h_light_grace, HEALER),
    "healer/blessing_peak": (h_blessing_peak, HEALER), "healer/miracle": (h_miracle, HEALER),
    # アーチャー
    "archer/hawk_arrow": (a_hawk_arrow, ARCHER), "archer/piercing_light": (a_piercing_light, ARCHER),
    "archer/star_piercer": (a_star_piercer, ARCHER), "archer/farsight_arrow": (a_farsight_arrow, ARCHER),
    "archer/rapid_dance": (a_rapid_dance, ARCHER), "archer/hundred_rain": (a_hundred_rain, ARCHER),
    "archer/storm_volley": (a_storm_volley, ARCHER), "archer/gale_tempest": (a_gale_tempest, ARCHER),
    "archer/hunter_eye": (a_hunter_eye, ARCHER), "archer/vital_shot": (a_vital_shot, ARCHER),
    "archer/sniping_peak": (a_sniping_peak, ARCHER), "archer/wind_feet": (a_wind_feet, ARCHER),
    "archer/rapid_peak": (a_rapid_peak, ARCHER), "archer/dragon_bow": (a_dragon_bow, ARCHER),
    # ローグ
    "rogue/vanish": (r_vanish, ROGUE), "rogue/plunder": (r_plunder, ROGUE), "rogue/shadow_walk": (r_shadow_walk, ROGUE),
    "rogue/thousand_shadows": (r_thousand_shadows, ROGUE), "rogue/shadow_execution": (r_shadow_execution, ROGUE),
    "rogue/shadowless_dance": (r_shadowless_dance, ROGUE), "rogue/venom_fangs": (r_venom_fangs, ROGUE),
    "rogue/toxic_fog": (r_toxic_fog, ROGUE), "rogue/corrosion_storm": (r_corrosion_storm, ROGUE),
    "rogue/death_sting": (r_death_sting, ROGUE), "rogue/venom_climax": (r_venom_climax, ROGUE),
    "rogue/thief_luck": (r_thief_luck, ROGUE), "rogue/shadow_stride": (r_shadow_stride, ROGUE),
    "rogue/assassin_eye": (r_assassin_eye, ROGUE), "rogue/shadow_peak": (r_shadow_peak, ROGUE),
    "rogue/toxicologist": (r_toxicologist, ROGUE), "rogue/venom_body": (r_venom_body, ROGUE),
    "rogue/shadow_king": (r_shadow_king, ROGUE),
    # モンク
    "monk/rending_fist": (m_rending_fist, MONK), "monk/whirl_fist": (m_whirl_fist, MONK),
    "monk/adamant_crush": (m_adamant_crush, MONK), "monk/overlord_fists": (m_overlord_fists, MONK),
    "monk/flowing_palm": (m_flowing_palm, MONK), "monk/ki_shield": (m_ki_shield, MONK), "monk/sky_kick": (m_sky_kick, MONK),
    "monk/selfless_state": (m_selfless_state, MONK), "monk/steel_fist": (m_steel_fist, MONK),
    "monk/hard_peak": (m_hard_peak, MONK), "monk/destruction": (m_destruction, MONK),
    "monk/supple_body": (m_supple_body, MONK), "monk/heaven_breath": (m_heaven_breath, MONK),
    "monk/fist_saint": (m_fist_saint, MONK),
}

EFFECTS = {"invisible": e_invisible, "loot_mark": e_loot_mark}


def main():
    for name, (fn, accent) in SKILLS.items():
        save(symbol(fn, accent), "textures/gui/skill/%s.png" % name)
    for name, fn in EFFECTS.items():
        save(effect_icon(fn), "textures/mob_effect/%s.png" % name)
    print(len(SKILLS), "skill icons,", len(EFFECTS), "effect icons")


if __name__ == "__main__":
    main()
