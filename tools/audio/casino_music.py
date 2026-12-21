"""カジノの当たりの曲を作る（12月22日のご指示「カジノで当たった時のBGMを追加する」。ご回答：大当たり中のBGM＋当たりの曲）。

どれもこのファイルの楽譜と synth.py の計算だけで作る、オリジナルの曲です（既存の曲・録音は使わない）。

  python3 -I tools/audio/casino_music.py              # 4つを作り直す
  python3 -I tools/audio/casino_music.py --wav /tmp/w # 確かめ用に WAV も書き出す

曲（【補完】題・調・速さはこちらで決めたもの）：
- スロットのボーナス中「七つ星のボーナス」（music/casino_slot_bonus.ogg・くり返す）：ヘ長調・152・24小節。
  4つ打ちの太鼓と手拍子、オクターブで跳ねるベース、16分のシンセのきらめき、四角い波の明るい旋律。
  なかほどは旋律に鐘がこたえ、終わりは金管が旋律を重ねて、弦と鐘で広がる
- パチンコの大当たり中「結晶の大当たり」（music/casino_pachinko_jackpot.ogg・くり返す）：ニ長調・160・32小節。
  はじめは金管の刻むリフ、なかほどはノコギリ波の旋律と弦、さびは金管と旋律と合唱、終わりのさびはティンパニと1オクターブ上の旋律
- 当たりの曲「当たり！」（casino/win.ogg・1回）：ハ長調。鐘と四角い波の速い分散和音から、金管の和音とシンバル。約2.4秒
- 大当たりの曲「大当たり！」（casino/win_big.ogg・1回）：ハ長調。ティンパニの連打でせり上がり、金管の3連の呼びかけから、
  金管・弦・合唱の和音に、鐘のきらめき。約5秒

書き出すもの：src/main/resources/assets/amemaru/sounds/music/casino_*.ogg・sounds/casino/*.ogg と sounds.json の
「music.casino.slot_bonus」「music.casino.pachinko_jackpot」「casino.win」「casino.win_big」
"""

import json
import os
import subprocess
import sys
import tempfile

import numpy as np
from scipy import signal
from scipy.io import wavfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import synth as S  # noqa: E402
from boss_music import arpeggio, play, triad  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru")
MUSIC_DIR = os.path.join(ASSETS, "sounds", "music")
JINGLE_DIR = os.path.join(ASSETS, "sounds", "casino")


# ---------------------------------------------------------------- 楽器（このファイルだけで使うもの）

def clap(rng, length=0.26):
    """手拍子（3つの短いノイズの粒と、短い響き）。"""
    n = int(length * S.SR)
    t = S.seconds(n)
    burst = S.bandpass(S.noise(n, rng), 900.0, 6500.0)
    e = np.zeros(n)
    for k, d in enumerate((0.0, 0.011, 0.022)):
        i = int(d * S.SR)
        e[i:] += np.exp(-(t[i:] - d) * 190.0) * (0.75 if k < 2 else 1.0)
    tail = np.exp(-np.maximum(t - 0.022, 0.0) * 15.0) * (t >= 0.022)
    return burst * (e * 0.7 + tail * 0.3) * 0.55


def crash(rng, length=2.2):
    """シンバル（長く鳴るノイズ）。"""
    n = int(length * S.SR)
    t = S.seconds(n)
    x = S.highpass(S.noise(n, rng), 3800.0, order=2)
    shimmer = 1.0 + 0.2 * np.sin(2.0 * np.pi * 7.0 * t)
    return x * np.exp(-t * 2.2) * shimmer * 0.32


def sparkle(f, on):
    """高い鐘のきらめき（短い）。"""
    return S.bell(f, length=max(0.5, on + 0.6), index=2.0, ratio=3.0) * 0.8


# ---------------------------------------------------------------- スロットのボーナス中「七つ星のボーナス」

def slot_bonus():
    song = S.Song(152, 24, seed=31)
    rng = song.rng
    song.bus("kick", -15.5, 0.04)
    song.bus("clap", -20.0, 0.25)
    song.bus("hats", -27.5, 0.1)
    song.bus("crash", -27.0, 0.2)
    song.bus("bass", -18.5, 0.03)
    song.bus("arp", -25.5, 0.3, echo_beats=0.75, echo_fb=0.25)
    song.bus("pad", -26.5, 0.45)
    song.bus("stab", -23.0, 0.3)
    song.bus("bell", -24.0, 0.45)
    song.bus("lead", -19.0, 0.3)

    chords = ["F", "Dm", "Bb", "C", "F", "Am", "Bb", "C",
              "Bb", "C", "Am", "Dm", "Gm", "C", "F", "C",
              "Dm", "Bb", "F", "C", "Dm", "Bb", "Gm", "C"]
    voice = {"F": "F3 A3 C4 F4", "Dm": "D3 F3 A3 D4", "Bb": "Bb2 F3 Bb3 D4", "C": "C3 G3 C4 E4", "Am": "A2 E3 A3 C4",
             "Gm": "G2 D3 G3 Bb3"}
    arp = {"F": "F4 A4 C5 F5", "Dm": "D4 F4 A4 D5", "Bb": "Bb3 D4 F4 Bb4", "C": "C4 E4 G4 C5", "Am": "A3 C4 E4 A4",
           "Gm": "G3 Bb3 D4 G4"}
    roots = {"F": "F2", "Dm": "D2", "Bb": "Bb1", "C": "C2", "Am": "A1", "Gm": "G1"}

    kicks = [S.kick(rng, 1.1, 0.42, 48.0) for _ in range(3)]
    claps = [clap(rng) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    opens = [S.hat(rng, True, 0.22) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(24):
        sec = bar // 8
        name = chords[bar]
        # 4つ打ち・手拍子・ハイハット（裏で開く）
        song.pattern("kick", pick(kicks), "x...x...x...x...", [bar])
        if bar == 23:
            song.pattern("clap", pick(claps), "....x.......x.xx", [bar], gain=0.9)
        else:
            song.pattern("clap", pick(claps), "....x.......x...", [bar])
        song.pattern("hats", pick(hats), "x.o.x.o.x.o.x.o." if sec == 0 else "xoxoxoxoxoxoxoxo", [bar], humanize=0.003)
        song.pattern("hats", pick(opens), "..x...x...x...x.", [bar], gain=0.8)
        if bar % 8 == 0:
            song.put("crash", song.beat(bar), crash(rng))
        if bar == 15:
            song.put("crash", song.beat(bar, 3.5), crash(rng, 1.2), gain=0.6)
        # オクターブで跳ねるベース
        root = S.freq(roots[name])
        for beat in range(4):
            song.put("bass", song.beat(bar, beat), S.bass(root, song.dur(0.42), bright=900.0), gain=1.0)
            song.put("bass", song.beat(bar, beat + 0.5), S.bass(root * 2.0, song.dur(0.3), bright=1200.0), gain=0.75)
        # 16分のきらめき
        arpeggio(song, "arp", bar, arp[name], [0, 1, 2, 3, 2, 1, 2, 3], 0.25, S.arp_synth, pan=0.0,
                 gain=0.75 if sec == 0 else 0.9, length=0.8, pan_walk=0.35)
        # 和音：はじめはやわらかく、なかほどは金管の刻み、終わりは弦
        if sec == 0:
            song.put("pad", song.beat(bar), S.pad(triad(voice[name]), song.dur(4) * 0.98, bright=2400.0, a=0.2, r=0.6))
        elif sec == 1:
            song.put("pad", song.beat(bar), S.pad(triad(voice[name]), song.dur(4) * 0.98, bright=2000.0, a=0.2, r=0.6), gain=0.8)
            for b, length in ((0.0, 0.45), (1.5, 0.3), (3.5, 0.35)):
                song.put("stab", song.beat(bar, b), S.brass(triad(voice[name]), song.dur(length), bright=3000.0, a=0.01),
                         pan=-0.2, gain=0.9 if b == 0.0 else 0.7)
        else:
            song.put("pad", song.beat(bar), S.strings(triad(voice[name]), song.dur(4) * 0.98, a=0.12, r=0.5, bright=4200.0))
            if bar % 2 == 0:
                song.put("stab", song.beat(bar), S.brass(triad(voice[name]), song.dur(0.5), bright=3200.0, a=0.01), pan=-0.2)

    melody_a = ("C5:.5 F5:.5 A5:.5 C6:.5 A5:1 F5:1 | D5:.5 F5:.5 A5:1 G5:.5 F5:.5 D5:1 |"
                " Bb4:.5 D5:.5 F5:.5 Bb5:.5 A5:1 G5:1 | E5:1 G5:.5 C6:.5 Bb5:1 G5:1 |"
                " C5:.5 F5:.5 A5:.5 C6:.5 D6:1 C6:1 | A5:.5 C6:.5 E6:1 D6:.5 C6:.5 A5:1 |"
                " Bb5:.5 A5:.5 G5:.5 F5:.5 D5:1 F5:1 | G5:1.5 A5:.5 G5:1 E5:1")
    melody_b = ("F5:1 D5:.5 F5:.5 Bb5:1 r:1 | G5:1 E5:.5 G5:.5 C6:1 r:1 |"
                " E5:.5 A5:.5 C6:.5 E6:.5 D6:1 C6:1 | A5:2 F5:1 r:1 |"
                " G5:.5 Bb5:.5 D6:1 C6:.5 Bb5:.5 G5:1 | E5:.5 G5:.5 C6:1 Bb5:.5 G5:.5 E5:1 |"
                " F5:1 A5:1 C6:1.5 A5:.5 | G5:2 r:2")
    melody_c = ("A5:1.5 G5:.5 F5:1 D5:1 | F5:1.5 G5:.5 A5:1 Bb5:1 | C6:2 A5:1 F5:1 | G5:3 r:1 |"
                " A5:1.5 G5:.5 F5:1 A5:1 | D6:1.5 C6:.5 Bb5:1 D6:1 | C6:1 Bb5:.5 A5:.5 G5:1 Bb5:1 | C6:2 E5:.5 F5:.5 G5:1")
    square_lead = lambda f, on: S.lead(f, on, kind="square", bright=4800.0, vib=0.004)  # noqa: E731
    brass_lead = lambda f, on: S.brass([f], on, bright=3400.0, a=0.02)  # noqa: E731
    play(song, "lead", 0, melody_a, square_lead, pan=0.05)
    play(song, "lead", 8, melody_b, square_lead, pan=0.05)
    play(song, "lead", 16, melody_c, square_lead, pan=0.1)
    play(song, "lead", 16, melody_c, brass_lead, pan=-0.15, gain=0.8, octave=-1)
    # 鐘のこたえ（なかほど）と、終わりの小節の頭のきらめき
    play(song, "bell", 8, "r:3 F6:.5 D6:.5 | r:3 G6:.5 E6:.5 | r:4 | r:3 A5:.5 D6:.5 | r:4 | r:4 | r:4 | r:2 C6:.5 E6:.5 G6:.5 C7:.5",
         sparkle, pan=0.3)
    for bar in range(16, 24):
        song.put("bell", song.beat(bar), sparkle(S.freq(arp[chords[bar]].split()[-1]) * 2.0, song.dur(1)), pan=-0.3, gain=0.7)
    return song, S.reverb_ir(1.6, 0.015, 8000.0, seed=31)


# ---------------------------------------------------------------- パチンコの大当たり中「結晶の大当たり」

def pachinko_jackpot():
    song = S.Song(160, 32, seed=47)
    rng = song.rng
    song.bus("kick", -15.0, 0.04)
    song.bus("snare", -19.0, 0.22)
    song.bus("clap", -22.0, 0.25)
    song.bus("hats", -27.0, 0.1)
    song.bus("crash", -26.0, 0.2)
    song.bus("timp", -20.0, 0.35)
    song.bus("bass", -18.0, 0.03)
    song.bus("arp", -26.0, 0.3)
    song.bus("pad", -26.0, 0.45)
    song.bus("choir", -25.0, 0.5)
    song.bus("riff", -19.5, 0.25)
    song.bus("bell", -25.0, 0.45)
    song.bus("lead", -19.0, 0.3)

    chords = ["D", "G", "Bm", "A", "D", "G", "Em", "A",
              "Bm", "G", "D", "A", "Bm", "G", "Em", "A",
              "D", "A", "Bm", "G", "D", "A", "G", "A",
              "D", "A", "Bm", "F#m", "G", "D", "Em", "A"]
    voice = {"D": "D3 A3 D4 F#4", "G": "G2 D3 G3 B3", "Bm": "B2 F#3 B3 D4", "A": "A2 E3 A3 C#4", "Em": "E3 B3 E4 G4",
             "F#m": "F#2 C#3 F#3 A3"}
    arp = {"D": "D4 F#4 A4 D5", "G": "G3 B3 D4 G4", "Bm": "B3 D4 F#4 B4", "A": "A3 C#4 E4 A4", "Em": "E4 G4 B4 E5",
           "F#m": "F#3 A3 C#4 F#4"}
    roots = {"D": "D2", "G": "G1", "Bm": "B1", "A": "A1", "Em": "E2", "F#m": "F#1"}

    kicks = [S.kick(rng, 1.0, 0.45, 46.0) for _ in range(3)]
    snares = [S.snare(rng, 200.0, 0.3, 1.1) for _ in range(3)]
    claps = [clap(rng) for _ in range(2)]
    hats = [S.hat(rng) for _ in range(4)]
    opens = [S.hat(rng, True, 0.24) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(32):
        sec = bar // 8
        name = chords[bar]
        root = S.freq(roots[name])
        # 太鼓
        if sec == 1:
            song.pattern("kick", pick(kicks), "x.......x.x.....", [bar])
            song.pattern("hats", pick(hats), "x.o.x.o.x.o.x.o.", [bar], humanize=0.003)
        else:
            song.pattern("kick", pick(kicks), "x...x...x...x...", [bar])
            song.pattern("hats", pick(hats), "xoxoxoxoxoxoxoxo", [bar], humanize=0.003)
        if bar == 31:
            song.pattern("snare", pick(snares), "....x...x.x.xxxx", [bar], gain=0.85)
        elif bar == 15:
            song.pattern("snare", pick(snares), "....x.......xxxx", [bar], gain=0.85)
        else:
            song.pattern("snare", pick(snares), "....x.......x...", [bar])
        if sec >= 2:
            song.pattern("clap", pick(claps), "....x.......x...", [bar], gain=0.8)
            song.pattern("hats", pick(opens), "..x...x...x...x.", [bar], gain=0.75)
        if bar % 4 == 0 and sec != 1:
            song.put("crash", song.beat(bar), crash(rng), gain=1.0 if bar % 8 == 0 else 0.7)
        if sec == 3:
            song.put("timp", song.beat(bar), S.timpani(rng, root * 2.0, 1.4))
            if bar % 2 == 1:
                song.put("timp", song.beat(bar, 3.5), S.timpani(rng, root * 2.0, 0.8), gain=0.6)
        # ベース
        if sec == 1:
            fifth = root * 1.5
            for b, f, length, g in ((0.0, root, 1.0, 1.0), (1.5, root, 0.4, 0.75), (2.0, fifth, 0.9, 0.85), (3.0, root, 0.9, 0.9)):
                song.put("bass", song.beat(bar, b), S.bass(f, song.dur(length), bright=800.0), gain=g)
        else:
            for k in range(8):
                f = root * 2.0 if (sec == 3 and k % 2 == 1) else root
                song.put("bass", song.beat(bar, k * 0.5), S.bass(f, song.dur(0.4), bright=1000.0), gain=1.0 if k % 2 == 0 else 0.8)
        # きらめき・和音
        arpeggio(song, "arp", bar, arp[name], [0, 2, 1, 3, 2, 1, 3, 2], 0.25, S.arp_synth, gain=0.8 if sec != 1 else 0.6,
                 length=0.75, pan_walk=0.3)
        if sec == 0:
            song.put("pad", song.beat(bar), S.pad(triad(voice[name]), song.dur(4) * 0.98, bright=2200.0, a=0.15, r=0.5), gain=0.7)
        else:
            song.put("pad", song.beat(bar), S.strings(triad(voice[name]), song.dur(4) * 0.98, a=0.15 if sec == 1 else 0.08,
                                                       r=0.5, bright=3800.0))
        if sec >= 2:
            song.put("choir", song.beat(bar), S.choir(triad(voice[name]), song.dur(4) * 0.98, vowel="a", a=0.12, r=0.4),
                     gain=0.8 if sec == 2 else 1.0)
        if sec == 2 and bar % 2 == 0:
            song.put("riff", song.beat(bar), S.brass(triad(voice[name]), song.dur(0.6), bright=3200.0, a=0.01), pan=-0.2, gain=0.8)

    riff = ("D5:.5 r:.25 D5:.25 F#5:.5 A5:.5 r:.5 A5:.5 B5:.5 A5:.5 | G5:.5 r:.25 G5:.25 B5:.5 D6:.5 r:.5 D6:.5 C#6:.5 B5:.5 |"
            " B5:.5 r:.25 B5:.25 D6:.5 F#6:.5 r:.5 E6:.5 D6:.5 C#6:.5 | A5:1 E5:.5 A5:.5 C#6:1 r:1 |"
            " D5:.5 r:.25 D5:.25 F#5:.5 A5:.5 r:.5 A5:.5 B5:.5 A5:.5 | G5:.5 r:.25 G5:.25 B5:.5 D6:.5 r:.5 D6:.5 C#6:.5 B5:.5 |"
            " E5:.5 r:.25 E5:.25 G5:.5 B5:.5 r:.5 B5:.5 A5:.5 G5:.5 | A5:.5 C#6:.5 E6:.5 A6:.5 G6:.5 E6:.5 C#6:.5 A5:.5")
    verse = ("F#5:1 D5:.5 B4:.5 D5:1 F#5:1 | G5:1.5 F#5:.5 E5:1 D5:1 | F#5:1 A5:1 D6:1.5 C#6:.5 | E5:3 r:1 |"
             " F#5:1 D5:.5 B4:.5 D5:1 F#5:1 | B5:1.5 A5:.5 G5:1 B5:1 | A5:1 G5:1 E5:1 G5:1 | A5:2 C#6:1 E6:1")
    chorus = ("F#6:1.5 E6:.5 D6:1 A5:1 | C#6:1.5 B5:.5 A5:1 E6:1 | D6:1.5 C#6:.5 B5:1 F#5:1 | G5:1 B5:1 D6:1 G6:1 |"
              " F#6:1.5 E6:.5 D6:1 A6:1 | A6:1.5 G6:.5 E6:1 C#6:1 | B5:1 D6:1 G6:1 F#6:.5 E6:.5 | E6:2 D6:.5 C#6:.5 D6:1")
    chorus2 = ("A6:1.5 F#6:.5 D6:1 F#6:1 | E6:1.5 C#6:.5 A5:1 C#6:1 | D6:1 F#6:1 B6:1.5 A6:.5 | A6:2 F#6:1 C#6:1 |"
               " B5:1 D6:1 G6:1.5 F#6:.5 | F#6:1 E6:1 D6:1 A5:1 | G6:1 F#6:1 E6:1 D6:1 | E6:2 r:1 A5:.5 C#6:.5")
    brass_riff = lambda f, on: S.brass([f], on, bright=3200.0, a=0.01)  # noqa: E731
    saw_lead = lambda f, on: S.lead(f, on, kind="saw", bright=4200.0, vib=0.005)  # noqa: E731
    square_lead = lambda f, on: S.lead(f, on, kind="square", bright=5000.0, vib=0.004)  # noqa: E731
    play(song, "riff", 0, riff, brass_riff, pan=-0.1, legato=0.85)
    play(song, "riff", 0, riff, square_lead, pan=0.2, gain=0.45, legato=0.6, octave=-1)
    play(song, "lead", 8, verse, saw_lead, pan=0.05)
    play(song, "lead", 16, chorus, square_lead, pan=0.05)
    play(song, "lead", 16, chorus, brass_riff, pan=-0.2, gain=0.7, octave=-1)
    play(song, "lead", 24, chorus2, square_lead, pan=0.05)
    play(song, "lead", 24, chorus2, saw_lead, pan=-0.15, gain=0.55, octave=-1)
    for bar in (16, 18, 20, 22, 24, 26, 28, 30):
        top = S.freq(arp[chords[bar]].split()[-1]) * 2.0
        song.put("bell", song.beat(bar), sparkle(top, song.dur(1)), pan=0.3, gain=0.8)
        song.put("bell", song.beat(bar, 0.5), sparkle(top * 1.5, song.dur(1)), pan=-0.3, gain=0.6)
    return song, S.reverb_ir(1.7, 0.015, 8000.0, seed=47)


# ---------------------------------------------------------------- 当たりの曲（1回）

def win():
    song = S.Song(160, 1, tail=2.4, seed=5)
    rng = song.rng
    song.bus("hit", -17.0, 0.15)
    song.bus("crash", -24.0, 0.25)
    song.bus("brass", -17.0, 0.3)
    song.bus("bell", -19.0, 0.5)
    song.bus("lead", -18.5, 0.3)
    run = ["C5", "E5", "G5", "C6", "E6", "G6"]
    for k, n in enumerate(run):
        f = S.freq(n)
        song.put("lead", song.beat(0, k * 0.25), S.lead(f, song.dur(0.3), kind="square", bright=5200.0, vib=0.0), pan=-0.3 + k * 0.12)
        song.put("bell", song.beat(0, k * 0.25), sparkle(f * 2.0, song.dur(0.4)), pan=0.3 - k * 0.12, gain=0.6)
    song.put("hit", song.beat(0, 1.5), S.kick(rng, 1.2, 0.5, 52.0))
    song.put("crash", song.beat(0, 1.5), crash(rng, 2.4))
    song.put("brass", song.beat(0, 1.5), S.brass(triad("C4 E4 G4 C5"), song.dur(2.2), bright=3600.0, a=0.01, r=0.5))
    song.put("lead", song.beat(0, 1.5), S.lead(S.freq("C6"), song.dur(2.0), kind="square", bright=5200.0, vib=0.006))
    for k, n in enumerate(("G6", "C7", "E7")):
        song.put("bell", song.beat(0, 2.5 + k * 0.25), sparkle(S.freq(n), song.dur(0.6)), pan=(-0.4, 0.0, 0.4)[k], gain=0.7)
    return song, S.reverb_ir(1.4, 0.012, 8500.0, seed=5)


def win_big():
    song = S.Song(132, 2, tail=3.2, seed=9)
    rng = song.rng
    song.bus("timp", -16.5, 0.3)
    song.bus("hit", -17.0, 0.15)
    song.bus("crash", -23.0, 0.25)
    song.bus("riser", -26.0, 0.3)
    song.bus("brass", -16.5, 0.3)
    song.bus("strings", -21.0, 0.4)
    song.bus("choir", -23.0, 0.5)
    song.bus("bell", -20.0, 0.5)
    # ティンパニの連打（だんだん強く）と、せり上がり
    steps = 16
    for k in range(steps):
        g = 0.3 + 0.7 * (k / (steps - 1)) ** 1.5
        song.put("timp", song.beat(0, k * 0.125), S.timpani(rng, S.freq("G2"), 0.5), pan=0.15 * (1 if k % 2 else -1), gain=g)
    song.put("riser", song.beat(0), S.riser(rng, song.dur(3.0)))
    # 金管の3連の呼びかけ（G・G・G → C）
    for k in range(3):
        song.put("brass", song.beat(0, 2.0 + k / 3.0), S.brass(triad("G4 D5"), song.dur(0.28), bright=3400.0, a=0.01), gain=0.85)
    song.put("brass", song.beat(0, 3.0), S.brass(triad("G4 B4 D5 G5"), song.dur(0.9), bright=3600.0, a=0.01), gain=0.95)
    # 大きな和音
    song.put("hit", song.beat(1), S.kick(rng, 1.3, 0.6, 50.0))
    song.put("timp", song.beat(1), S.timpani(rng, S.freq("C2"), 2.6))
    song.put("crash", song.beat(1), crash(rng, 3.4))
    song.put("brass", song.beat(1), S.brass(triad("C4 E4 G4 C5 E5"), song.dur(3.6), bright=3600.0, a=0.02, r=0.9))
    song.put("strings", song.beat(1), S.strings(triad("C3 G3 C4 E4 G4"), song.dur(3.6), a=0.05, r=1.0, bright=4500.0))
    song.put("choir", song.beat(1), S.choir(triad("C4 E4 G4 C5"), song.dur(3.6), vowel="a", a=0.1, r=1.0))
    play(song, "brass", 1, "E5:.5 G5:.5 C6:3", lambda f, on: S.brass([f], on, bright=4000.0, a=0.01, r=0.8), gain=0.9)
    sparkles = ["C6", "E6", "G6", "C7", "G6", "E6", "G6", "C7", "E7"]
    for k, n in enumerate(sparkles):
        song.put("bell", song.beat(1, 1.0 + k * 0.25), sparkle(S.freq(n), song.dur(0.5)), pan=-0.5 + k * 0.12, gain=0.7)
    return song, S.reverb_ir(1.8, 0.015, 8000.0, seed=9)


# ---------------------------------------------------------------- 1回きりの音の仕上げ（くり返さない）

def oneshot_mix(song, ir, master_db=-14.0, ceiling=0.9, fade=0.4):
    dry = np.zeros((2, song.total))
    wet_send = np.zeros((2, song.total))
    for name, buf in song.buses.items():
        st = song.settings[name]
        level = S.loud(buf)
        if level <= 0:
            continue
        x = buf * (10 ** (st["level_db"] / 20.0) / level)
        dry += x
        wet_send += x * st["send"]
    wet = np.vstack([signal.fftconvolve(wet_send[c], ir[c])[:song.total] for c in range(2)])
    mix = dry + wet
    mix = np.vstack([S.highpass(mix[0], 40.0), S.highpass(mix[1], 40.0)])
    mix = S.glue(mix)
    mix *= 10 ** (master_db / 20.0) / max(S.loud(mix), 1e-9)
    mix = S.soft_clip(mix, 0.75)
    peak = np.max(np.abs(mix))
    if peak > ceiling:
        mix *= ceiling / peak
    # 終わりの静かなところを切り、少しずつ消す
    level = np.max(np.abs(mix), axis=0)
    loud_idx = np.nonzero(level > 10 ** (-58.0 / 20.0))[0]
    end = int(loud_idx[-1]) + 1 if len(loud_idx) else mix.shape[1]
    mix = mix[:, :end]
    n = min(mix.shape[1], int(fade * S.SR))
    mix[:, -n:] *= np.linspace(1.0, 0.0, n) ** 2
    return mix


# ---------------------------------------------------------------- 書き出し

LOOPS = {"slot_bonus": slot_bonus, "pachinko_jackpot": pachinko_jackpot}
JINGLES = {"win": win, "win_big": win_big}


def encode(stereo, ogg_path, serial, wav_dir=None, name=""):
    pcm = np.clip(stereo.T, -1.0, 1.0)
    pcm16 = (pcm * 32767.0).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "in.wav")
        wavfile.write(wav, S.SR, pcm16)
        if wav_dir:
            os.makedirs(wav_dir, exist_ok=True)
            wavfile.write(os.path.join(wav_dir, name + ".wav"), S.SR, pcm16)
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "3",
                        "-fflags", "+bitexact", "-flags:a", "+bitexact", "-serial_offset", str(serial), ogg_path], check=True)


def update_sounds():
    path = os.path.join(ASSETS, "sounds.json")
    with open(path, encoding="utf-8") as f:
        sounds = json.load(f)
    for name in LOOPS:
        sounds["music.casino." + name] = {"sounds": [{"name": "amemaru:music/casino_" + name, "stream": True}]}
    for name in JINGLES:
        sounds["casino." + name] = {"sounds": [{"name": "amemaru:casino/" + name}], "subtitle": "subtitles.amemaru.casino." + name}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
        f.write("\n")


def report(name, stereo, length):
    peak = float(np.max(np.abs(stereo)))
    rms = float(np.sqrt(np.mean(stereo ** 2)))
    seam = float(np.max(np.abs(stereo[:, 0] - stereo[:, -1])))
    print(f"{name}: {length:.1f}秒 / ピーク {20 * np.log10(peak):.1f} dBFS・RMS {20 * np.log10(rms):.1f} dBFS・つなぎ目の段差 {seam:.4f}")


def main(argv):
    wav_dir = None
    if "--wav" in argv:
        i = argv.index("--wav")
        wav_dir = argv[i + 1]
    os.makedirs(MUSIC_DIR, exist_ok=True)
    os.makedirs(JINGLE_DIR, exist_ok=True)
    for k, (name, make) in enumerate(LOOPS.items()):
        song, ir = make()
        stereo = song.mixdown(ir, master_db=-17.0)
        report(name, stereo, song.length)
        encode(stereo, os.path.join(MUSIC_DIR, "casino_" + name + ".ogg"), 7300 + k, wav_dir, "casino_" + name)
    for k, (name, make) in enumerate(JINGLES.items()):
        song, ir = make()
        stereo = oneshot_mix(song, ir)
        report(name, stereo, stereo.shape[1] / S.SR)
        encode(stereo, os.path.join(JINGLE_DIR, name + ".ogg"), 7350 + k, wav_dir, name)
    update_sounds()


if __name__ == "__main__":
    main(sys.argv[1:])
