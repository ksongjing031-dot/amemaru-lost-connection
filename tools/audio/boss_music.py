"""ボスごとの曲を作る（11月25日のご指示「ボス戦ではもっとエフェクトやボス固有のBGMを追加する」）。

ボスに1曲ずつ。どれもこのファイルの楽譜と synth.py の計算だけで作る、オリジナルの曲です（既存の曲・録音は使わない）。
くり返し流しても切れ目がないように作り、Ogg Vorbis で書き出して、sounds.json に「music.boss.<ボス>」として足す。

  python3 tools/audio/boss_music.py            # 5曲を作り直す
  python3 tools/audio/boss_music.py veldhorn   # 1曲だけ
  python3 tools/audio/boss_music.py --wav /tmp/wav  # 確かめ用に WAV も書き出す

曲（【補完】題・調・速さはこちらで決めたもの）：
- 1階 ヴェルドホーン「草原を裂く角」：ニ短調・148。太鼓と駆けるベース、金管の旋律
- 2階 オールドウォード「古樹は目を覚ます」：ホ短調（ドリア）・112。木の打楽器・カリンバ・笛・森の合唱
- 3階 ハイドラム「大水門の機関」：ハ短調・136。機械の脈打つベース・金属の打撃・水の雫・こだまするシンセ
- 4階 カンターレ「祈りの残響」：イ短調（フリギア）・3拍子・138。合唱・鐘・オルガン・ティンパニ
- 5階 古代守護者「祭壇の守護者」：嬰ハ短調・156。弦の刻み・金管・合唱・太鼓・ティンパニ
- 6階 村長の残響オルド「凍てついた村の灯」：ニ短調・3拍子・132。オルゴールの鈴・弦・合唱・そりの鈴・ティンパニ
  （11月25日。雪の村のワルツが、追いこむほど重く速く聞こえるように）
- 7階 鏡像獣リフレクタ「鏡の湖」：ホ短調・4拍子・140。ガラスの鈴の分散和音が左右を行き来する（湖の鏡に映る音）。
  はじめは旋律を、半小節遅れの小さな「映り」が追いかける。なかほどは、旋律を上下にひっくり返した「鏡の旋律」を合唱と弦で。
  終わりは金管と太鼓で、もとの旋律をはっきりと（11月25日）
- 8階 声なき湖主ムーネ「声なき湖」：嬰ヘ短調・4拍子・126。氷の下の心音（低い太鼓の2つ打ち）が、ずっと鳴っている。
  湖の鐘（5つの音の動機）が、向こう岸からこだまして返る。はじめは笛の旋律が、ところどころ半小節だけ途切れる（声が消える）。
  なかほどは合唱がゆっくり歌い、8小節ごとに1小節、心音と氷のきしみだけを残して、すべての音が消える。
  終わりは金管と太鼓と鐘で、旋律をはっきりと（11月25日）
- 9階 氷の近衛長ヴァルグリム「近衛の誓い」：ト短調・4拍子・120。行進の小太鼓と、金管の「誓いの動機」。
  なかほどは、合唱が誓いの歌をゆっくり歌い、兵の足音（低い太鼓）だけが残る（守れなかった隊長の祈り）。
  終わりは小太鼓の連打と、金管と弦の刻みで、行進をはっきりと（11月28日）
- 10階 忘却の女王「忘却の玉座」：ロ短調・3拍子・120（ゆっくりした円舞曲）。オルゴールの「忘れられた子守歌」が、
  ところどころ音を落としながら鳴る（記憶が欠ける）。オーロラの帳のような長いパッドと、氷の鐘。なかほどは合唱が子守歌を
  ゆっくり歌い、竪琴の分散和音。終わりは金管とティンパニと弦の刻みで、子守歌をはっきりと（ふたりの記憶は消えない。11月30日）
- 11階 掘削機兵グランドボーラー「灼熱の掘削」：ハ短調（和声的短音階）・4拍子・144。金床の打撃（16分の機械の刻み）と、低く唸る掘削の
  ベース。はじめは金管の太い動機（掘れ・掘れ）を、金床がこだまのように追う。なかほどは溶岩が満ちるように、低いパッドと合唱が
  ゆっくり上がり、蒸気の噴き出す音。終わりは太鼓と金管と弦の刻みで、動機をはっきりと（11月30日）
- 15階 断絶の執行者「断ち切りの刻」：ニ短調・4拍子・132。白い大鋏の「ちょきん」（金属の短い打撃と、はじく弦）が拍の頭を断ち、
  低い弦の刻みと、平らな合唱の一音（接続を確認・切断する）。なかほどは名を奪う：旋律の音が一つずつ白く抜けていき、残った音だけが
  鐘でこだまする。終わりは全断絶と絆：一拍ごとにすべての音が断ち切られて途切れ、そのすき間から、二つの声が同じ旋律を少しずつ
  寄せて結び直し、金管とティンパニで重なる（12月1日）
- 16階 天門の双翼アルエとルエ「双翼の誓い」：ヘ短調・4拍子・140。白の翼（金管。左）と灰の翼（笛。右）が、2小節ずつ旋律を受け渡す
  （掛け合い）。竪琴の分散和音と、4小節ごとに吹き抜ける風。なかほどは天風と呼び戻しの歌：太鼓が半分の速さに落ち、合唱がゆっくり
  「呼び戻しの歌」を歌い、笛がこだまで追う。片方の翼が墜ちたように金管が黙り、風と合唱だけが残る。やがてティンパニがせり上がり、
  金管が戻る（蘇り）。終わりは比翼：二つの翼が同じ旋律を、ずれずに重ねて（金管と笛を同じ拍で）、弦の刻みとティンパニ（12月6日）
- 17階 庭守りの人形ハナモリ「花守りの剪定」：ホ短調・3拍子・150（庭の円舞曲）。オルゴールの鈴が庭の円舞曲を弾き、1拍めごとに庭師の
  鋏の「ちょきん」（高い金属の短い打撃）。はじく弦の「ずん・ちゃっ・ちゃっ」と、竪琴。なかほどは剪定：オルゴールの旋律の音が、
  ところどころ鋏の音に切り取られて抜け（だんだん多く）、合唱が低く「おー」と記憶を歌う。白い風（24小節）で和音が白く褪せる。
  28小節から、笛が切り取られた音を拾い直し、ティンパニがせり上がる（助け合いで花がまた咲く）。終わりは「咲かせておきましょう」：
  金管が旋律をはっきり歌い、オルゴールが1オクターブ上で重なる。弦の刻みと太鼓。鋏は鳴りつづけるが、もう旋律は切れない（12月6日）
- 18階 問いかけの像「問いの天秤」：嬰ト短調・4拍子・112。神殿のオルガンと合唱の上で、鐘が「問いの動機」（上がって、答えずに止まる
  4つの音）を鳴らし、そのあと1小節だまる。拍ごとに低い太鼓が左と右へ交互に揺れる（天秤）。なかほどは問い：オルガンの一音と、時を
  刻む拍子木だけになり、合唱がひとりで問いの動機を歌う。左の笛（はい）と右の金管（いいえ）が、2小節ずつ答えを返す。24小節めは、
  まるごと1小節の静寂（音のない聖堂）。終わりは「答えは記録されます」：金管と弦の刻みとティンパニで、問いの動機が初めて主音まで
  下りて終わる（あなたの言葉で、答える。12月7日）
- 19階 守護領域の四門「四門の脈」：ロ短調・4拍子・128。リンク・コアの心音（低い太鼓の「どくん・どくん」）が、ずっと鳴っている。
  はじめは四つの門の動機を、四つの楽器が1つずつ受け持つ（断絶＝金管・忘却＝合唱・静寂＝鐘〈ところどころ音が消える〉・零化＝オルガン
  の一音）。なかほどは「決まった時のうちに」：拍子木が時を刻み、16分の弦の刻みがせり上がる。四つの動機が、少しずつ重なりはじめる。
  終わりは四門突破：四つの動機が同じ和音で重なり、金管とティンパニと合唱。心音が強くなる（12月7日）
- 13階 記録管理機アーキビスト「記録を読む目」：嬰ヘ短調・4拍子・128。16分の分散和音（記録を一枚ずつ読む機械）と、時計の刻み
  （拍子木と金属の針）。なかほどは全削除の秒読み：鐘が4小節ごとに3・2・1と数を落とし、合唱と走る弦がせり上がる。終わりは金管の
  「索引の動機」を合唱が受け、分散和音が戻る（12月1日）
"""

import json
import os
import subprocess
import sys
import tempfile

import numpy as np
from scipy.io import wavfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import synth as S  # noqa: E402

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "amemaru")
OUT_DIR = os.path.join(ASSETS, "sounds", "music")

TITLES = {
    "veldhorn": "草原を裂く角",
    "old_ward": "古樹は目を覚ます",
    "hydram": "大水門の機関",
    "cantare": "祈りの残響",
    "ancient_guardian": "祭壇の守護者",
    "ordo": "凍てついた村の灯",
    "reflecta": "鏡の湖",
    "mune": "声なき湖",
    "valgrim": "近衛の誓い",
    "forgotten_queen": "忘却の玉座",
    "grand_borer": "灼熱の掘削",
    "forgeheart": "双つの炉",
    "archivist": "記録を読む目",
    "chorus": "ひとつの声",
    "executor": "断ち切りの刻",
    "heaven_wing": "双翼の誓い",
    "hanamori": "花守りの剪定",
    "inquirer": "問いの天秤",
    "gate_core": "四門の脈",
    "finale": "四つの環",
    "null_body": "白の侵攻",
}


# ---------------------------------------------------------------- 楽譜の道具

def line(text):
    """"D5:1 A4:.5 r:.5 | ..." → [(音名 か None, 拍)]。| は読みやすさのためだけ。"""
    out = []
    for tok in text.replace("|", " ").split():
        name, beats = tok.split(":")
        out.append((None if name == "r" else name, float(beats)))
    return out


def play(song, bus, bar, text, inst, pan=0.0, gain=1.0, legato=0.92, octave=0):
    t = song.beat(bar)
    for name, beats in line(text):
        if name is not None:
            f = S.freq(S.midi(name) + 12 * octave)
            song.put(bus, t, inst(f, song.dur(beats) * legato), pan=pan, gain=gain)
        t += song.dur(beats)


def triad(names):
    return [S.freq(n) for n in names.split()]


def chords_each_bar(song, bus, bars, voicings, inst, beats=None, pan=0.0, gain=1.0):
    beats = beats or song.beats_per_bar
    for bar, v in zip(bars, voicings):
        song.put(bus, song.beat(bar), inst(triad(v), song.dur(beats) * 0.98), pan=pan, gain=gain)


def arpeggio(song, bus, bar, notes, order, step_beats, inst, pan=0.0, gain=1.0, length=0.9, pan_walk=0.0):
    """和音の音を order の順に、step_beats ごとに鳴らす（1小節分）。"""
    count = int(round(song.beats_per_bar / step_beats))
    fs = [S.freq(n) for n in notes.split()]
    for k in range(count):
        f = fs[order[k % len(order)] % len(fs)]
        p = pan + (pan_walk * (1 if k % 2 == 0 else -1))
        song.put(bus, song.beat(bar, k * step_beats), inst(f, song.dur(step_beats) * length), pan=p, gain=gain)


# ---------------------------------------------------------------- 1階 ヴェルドホーン

def veldhorn():
    song = S.Song(148, 32, seed=11)
    rng = song.rng
    song.bus("kick", -15.0, 0.05)
    song.bus("snare", -18.5, 0.22)
    song.bus("hats", -27.0, 0.12)
    song.bus("taiko", -18.0, 0.3)
    song.bus("boom", -23.0, 0.25)
    song.bus("riser", -27.0, 0.3)
    song.bus("bass", -19.0, 0.04)
    song.bus("pad", -26.0, 0.45)
    song.bus("ost", -24.5, 0.25)
    song.bus("stab", -22.0, 0.3)
    song.bus("lead", -18.5, 0.3)

    roots = ["D2", "D2", "Bb1", "C2", "D2", "D2", "Bb1", "A1",
             "G1", "D2", "Bb1", "F1", "G1", "D2", "Eb2", "A1",
             "D2", "D2", "Bb1", "C2", "D2", "D2", "Bb1", "A1",
             "Bb1", "C2", "D2", "D2", "Bb1", "C2", "A1", "A1"]
    voice = {"D2": "D3 A3 D4 F4", "Bb1": "Bb2 F3 Bb3 D4", "C2": "C3 G3 C4 E4", "A1": "A2 E3 A3 C#4",
             "G1": "G2 D3 G3 Bb3", "F1": "F2 C3 F3 A3", "Eb2": "Eb3 Bb3 Eb4 G4"}
    arp = {"D2": "D4 F4 A4 D5", "Bb1": "Bb3 D4 F4 Bb4", "C2": "C4 E4 G4 C5", "A1": "A3 C#4 E4 A4",
           "G1": "G3 Bb3 D4 G4", "F1": "F3 A3 C4 F4", "Eb2": "Eb4 G4 Bb4 Eb5"}

    kick = [S.kick(rng, 1.0) for _ in range(3)]
    sn = [S.snare(rng) for _ in range(3)]
    hc = [S.hat(rng) for _ in range(4)]
    ho = S.hat(rng, True)
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(32):
        sec = bar // 8
        # キック・スネア・ハイハット
        if sec == 3 and bar >= 28:
            song.pattern("kick", pick(kick), "x...x...x...x...", [bar])
        elif sec == 1:
            song.pattern("kick", pick(kick), "x.....x.x.....x.", [bar])
        else:
            song.pattern("kick", pick(kick), "x.......x.....x.", [bar])
        if bar in (7, 23):
            song.pattern("snare", pick(sn), "....x.......x.xx", [bar])
        elif bar == 31:
            song.pattern("snare", pick(sn), "x.x.x.x.xxxxxxxx", [bar], gain=0.8)
        elif bar == 30:
            song.pattern("snare", pick(sn), "....x...x.x.x.x.", [bar], gain=0.8)
        else:
            song.pattern("snare", pick(sn), "....x.......x...", [bar])
        if sec in (1, 2):
            song.pattern("hats", pick(hc), "xoooxoooxoooxooo", [bar], humanize=0.004)
        else:
            song.pattern("hats", pick(hc), "x.o.x.o.x.o.x.o.", [bar], humanize=0.004)
        if bar % 4 == 3:
            song.put("hats", song.beat(bar, 3.5), ho, gain=0.7)
        # 太鼓：2小節ごとの頭と、区切りの前の連打
        if bar % 2 == 0:
            song.put("taiko", song.beat(bar), S.taiko(rng, 62.0), pan=-0.2)
        if bar % 8 == 7:
            for k, b in enumerate((2.0, 2.5, 3.0, 3.25, 3.5, 3.75)):
                song.put("taiko", song.beat(bar, b), S.taiko(rng, 80.0 + 12 * (k % 2), 0.7), pan=0.3 * (1 if k % 2 else -1), gain=0.8)
        if bar % 8 == 0:
            song.put("boom", song.beat(bar), S.boom(rng))
        if bar % 8 == 7 and bar != 31:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4)))
        if bar == 30:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8)))
        # 駆けるベース（タ・タタ）
        root = S.freq(roots[bar])
        for beat in range(4):
            for step in (0.0, 0.5, 0.75):
                song.put("bass", song.beat(bar, beat + step), S.bass(root, song.dur(0.22), bright=650.0), gain=1.0 if step == 0 else 0.8)
        # 弦の和音（ずっと）と、刻み（Aの前半はなし）
        song.put("pad", song.beat(bar), S.strings(triad(voice[roots[bar]]), song.dur(4) * 0.98, a=0.3), gain=0.8 if sec == 0 else 1.0)
        if not (sec == 0 and bar < 4):
            arpeggio(song, "ost", bar, arp[roots[bar]], [0, 2, 3, 2, 1, 2, 3, 2], 0.5, S.staccato_strings, pan=0.35, gain=0.85 if sec == 0 else 1.0)
        # 金管：Aは小節の頭で短く、Cは長く
        if sec == 3 and bar < 28:
            song.put("stab", song.beat(bar), S.brass(triad(voice[roots[bar]]), song.dur(3.8), a=0.25, bright=2200.0), pan=-0.25)
        elif bar % 2 == 0 or sec == 2:
            song.put("stab", song.beat(bar), S.brass(triad(voice[roots[bar]]), song.dur(0.7)), pan=-0.25)
            song.put("stab", song.beat(bar, 2.5), S.brass(triad(voice[roots[bar]]), song.dur(0.4)), pan=-0.25, gain=0.75)

    melody_a = ("D5:1.5 E5:.5 F5:1 A5:1 | G5:1 F5:.5 E5:.5 D5:2 | Bb4:1 D5:1 F5:1 G5:.5 F5:.5 | E5:2 C5:1 E5:1 |"
                " D5:1.5 E5:.5 F5:1 A5:1 | C6:1 Bb5:.5 A5:.5 G5:1 F5:1 | Bb5:1.5 A5:.5 G5:1 F5:1 | E5:1 F5:.5 E5:.5 C#5:2")
    melody_b = ("D5:2 Bb4:1 G4:1 | A4:3 F4:1 | D5:1.5 C5:.5 Bb4:1 D5:1 | C5:3 r:1 |"
                " G5:2 F5:1 D5:1 | F5:2 E5:1 D5:1 | Eb5:1.5 D5:.5 C5:1 Bb4:1 | A4:2 C#5:1 E5:1")
    melody_c = "r:4 | r:4 | r:4 | r:4 | F5:1 D5:1 F5:1 Bb5:1 | G5:1 E5:1 G5:1 C6:1 | A5:2 E5:1 C#5:1 | A5:4"
    brass_lead = lambda f, on: S.brass([f], on, bright=3000.0, a=0.02)  # noqa: E731
    saw_lead = lambda f, on: S.lead(f, on, kind="saw", bright=3800.0)  # noqa: E731
    play(song, "lead", 0, melody_a, brass_lead, pan=0.1)
    play(song, "lead", 8, melody_b, lambda f, on: S.strings([f], on, a=0.06, r=0.3, bright=3500.0), pan=-0.1, gain=1.3, octave=1)
    play(song, "lead", 16, melody_a, brass_lead, pan=0.1)
    play(song, "lead", 16, melody_a, saw_lead, pan=-0.15, gain=0.5, octave=-1)
    play(song, "lead", 24, melody_c, brass_lead, pan=0.1)
    return song, S.reverb_ir(1.9, 0.02, 7000.0, seed=3)


# ---------------------------------------------------------------- 2階 オールドウォード

def old_ward():
    song = S.Song(112, 32, seed=22)
    rng = song.rng
    song.bus("logs", -19.0, 0.3)
    song.bus("wood", -27.0, 0.3)
    song.bus("shaker", -29.0, 0.2)
    song.bus("taiko", -19.0, 0.35)
    song.bus("kal", -21.0, 0.35, echo_beats=0.75, echo_fb=0.35)
    song.bus("cello", -21.0, 0.35)
    song.bus("choir", -24.0, 0.55)
    song.bus("flute", -19.0, 0.4)
    song.bus("brass", -23.0, 0.35)
    song.bus("trem", -26.0, 0.3)
    song.bus("riser", -28.0, 0.4)

    names = ["Em", "Em", "C", "D", "Em", "Em", "C", "B",
             "Am", "Em", "C", "B", "Am", "Em", "C", "B",
             "Em", "D", "C", "D", "Em", "D", "C", "B",
             "C", "D", "Em", "Em", "C", "D", "B", "B"]
    voice = {"Em": "E3 B3 E4 G4", "C": "C3 G3 C4 E4", "D": "D3 A3 D4 F#4", "B": "B2 F#3 B3 D#4", "Am": "A2 E3 A3 C4"}
    low = {"Em": "E2", "C": "C2", "D": "D2", "B": "B1", "Am": "A1"}
    kal = {"Em": "E4 G4 B4 E5", "C": "C4 E4 G4 C5", "D": "D4 F#4 A4 D5", "B": "B3 D#4 F#4 B4", "Am": "A3 C4 E4 A4"}
    log_hi = [S.tom(rng, 180.0, 0.25) for _ in range(2)]
    log_lo = [S.tom(rng, 120.0, 0.3) for _ in range(2)]
    wb = [S.woodblock(rng, 950.0), S.woodblock(rng, 1250.0)]
    sh = [S.shaker(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(32):
        sec = bar // 8
        name = names[bar]
        # 木の太鼓（高・低）と拍子木
        song.pattern("logs", pick(log_lo), "x.....x...x.....", [bar], pan=-0.2, humanize=0.006)
        song.pattern("logs", pick(log_hi), "...x.....x...x.x" if sec >= 2 else "...x.......x....", [bar], pan=0.25, humanize=0.006)
        song.pattern("wood", pick(wb), "..o...o...o...o.", [bar], pan=0.5, humanize=0.004)
        if sec in (1, 2, 3):
            song.pattern("shaker", pick(sh), "xoooxoooxoooxooo", [bar], pan=-0.4, humanize=0.006)
        if sec >= 2 and bar % 2 == 0:
            song.put("taiko", song.beat(bar), S.taiko(rng, 58.0, 1.3))
        if sec == 3:
            song.pattern("taiko", lambda: S.taiko(rng, 72.0, 0.6), "x...x...x...x...", [bar], gain=0.6)
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6000.0))
        # カリンバ（ずっと。こだまが左右に）
        arpeggio(song, "kal", bar, kal[name], [0, 2, 3, 1, 2, 3, 1, 2], 0.5, lambda f, on: S.kalimba(f, on), pan=0.0, pan_walk=0.35)
        # 低い弦（チェロ）
        song.put("cello", song.beat(bar), S.strings([S.freq(low[name]), S.freq(low[name]) * 2], song.dur(4) * 0.98, a=0.4, r=0.8, bright=1600.0))
        # 森の合唱（B と A'）
        if sec in (1, 2):
            song.put("choir", song.beat(bar), S.choir(triad(voice[name]), song.dur(4) * 0.97, vowel="u"))
        if sec == 3 and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(triad(voice[name]), song.dur(8) * 0.97, vowel="o", a=0.8))
        # C：低い金管と、刻む弦
        if sec == 3:
            song.put("brass", song.beat(bar), S.brass(triad(voice[name]), song.dur(3.6), a=0.3, bright=1500.0), pan=-0.2)
            arpeggio(song, "trem", bar, kal[name], [0, 0, 2, 2, 1, 1, 3, 3], 0.25, lambda f, on: S.staccato_strings(f * 0.5, on, 2500.0), pan=0.3)

    flute = lambda f, on: S.flute(f, on, rng)  # noqa: E731
    melody_b = ("E5:1.5 D5:.5 C5:1 B4:1 | G4:2 B4:1 E5:1 | G5:1.5 F#5:.5 E5:1 D5:1 | D#5:2 F#5:1 B4:1 |"
                " C5:1 E5:1 A5:1.5 G5:.5 | F#5:1 E5:1 B4:2 | C5:1 E5:.5 G5:.5 F#5:1 E5:1 | D#5:3 r:1")
    melody_a2 = ("B4:1 E5:1 F#5:1 G5:1 | A5:1.5 G5:.5 F#5:2 | E5:1 G5:1 C6:1 B5:1 | A5:3 F#5:1 |"
                 " G5:1.5 F#5:.5 E5:1 B4:1 | D5:1 E5:.5 F#5:.5 A5:2 | G5:1 E5:1 C5:1 E5:1 | D#5:4")
    play(song, "flute", 8, melody_b, flute, pan=0.15)
    play(song, "flute", 16, melody_a2, flute, pan=0.15)
    play(song, "flute", 16, melody_a2, lambda f, on: S.kalimba(f, on), pan=-0.3, gain=0.5, octave=-1)
    melody_c = "r:4 | r:4 | E5:1 G5:1 B5:2 | A5:1 G5:1 F#5:2 | E5:1 C5:1 E5:1 G5:1 | F#5:1 D5:1 F#5:1 A5:1 | B5:4 | D#5:4"
    play(song, "flute", 24, melody_c, flute, pan=0.15)
    return song, S.reverb_ir(2.8, 0.03, 5200.0, seed=5)


# ---------------------------------------------------------------- 3階 ハイドラム

def hydram():
    song = S.Song(136, 32, seed=33)
    rng = song.rng
    song.bus("kick", -15.5, 0.05)
    song.bus("clap", -19.5, 0.3)
    song.bus("hats", -26.0, 0.12)
    song.bus("metal", -22.0, 0.35)
    song.bus("toms", -21.0, 0.3)
    song.bus("boom", -21.0, 0.3)
    song.bus("drops", -24.0, 0.5, echo_beats=0.75, echo_fb=0.4)
    song.bus("bass", -18.5, 0.03)
    song.bus("pad", -25.0, 0.5)
    song.bus("arp", -23.0, 0.25, echo_beats=0.75, echo_fb=0.42)
    song.bus("lead", -19.0, 0.3)
    song.bus("horn", -21.0, 0.3)
    song.bus("riser", -27.0, 0.3)

    names = ["Cm", "Cm", "Ab", "Bb", "Cm", "Cm", "Ab", "G",
             "Fm", "Cm", "Ab", "Eb", "Fm", "Cm", "Db", "G",
             "Cm", "Cm", "Ab", "Bb", "Cm", "Cm", "Ab", "G",
             "Ab", "Bb", "Cm", "Cm", "Ab", "Bb", "G", "G"]
    root = {"Cm": "C2", "Ab": "Ab1", "Bb": "Bb1", "G": "G1", "Fm": "F1", "Eb": "Eb2", "Db": "Db2"}
    voice = {"Cm": "C3 G3 C4 Eb4", "Ab": "Ab2 Eb3 Ab3 C4", "Bb": "Bb2 F3 Bb3 D4", "G": "G2 D3 G3 B3",
             "Fm": "F2 C3 F3 Ab3", "Eb": "Eb3 Bb3 Eb4 G4", "Db": "Db3 Ab3 Db4 F4"}
    arp = {"Cm": "C4 Eb4 G4 C5", "Ab": "Ab3 C4 Eb4 Ab4", "Bb": "Bb3 D4 F4 Bb4", "G": "G3 B3 D4 G4",
           "Fm": "F3 Ab3 C4 F4", "Eb": "Eb4 G4 Bb4 Eb5", "Db": "Db4 F4 Ab4 Db5"}
    kick = [S.kick(rng, 1.1, 0.45, 44.0) for _ in range(3)]
    clap = [S.snare(rng, 230.0, 0.28, 1.2) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    drop_notes = ["C5", "Eb5", "G5", "Bb5", "C6", "G5"]

    for bar in range(32):
        sec = bar // 8
        name = names[bar]
        breakdown = sec == 3 and bar < 28
        if not breakdown:
            song.pattern("kick", pick(kick), "x..x..x...x..x.." if sec != 1 else "x..x..x...x.....", [bar])
            song.pattern("clap", pick(clap), "....x.......x...", [bar])
            song.pattern("hats", pick(hats), "xoxoxoxoxoxoxoxo", [bar], humanize=0.003, accent=4)
            for k, step in enumerate((6, 14)):
                song.put("metal", song.beat(bar, step * 0.25), S.metal_hit(rng, 300.0 + 40 * k, 0.9, 5.0), pan=-0.5 if k == 0 else 0.5, gain=0.8)
        else:
            song.pattern("kick", pick(kick), "x...............", [bar])
            if bar >= 26:
                song.pattern("toms", lambda: S.tom(rng, 95.0 + 10 * rng.random(), 0.45), "x.x.x.x.x.x.xxxx", [bar], gain=0.7 + 0.1 * (bar - 26))
        if bar in (28, 29, 30, 31):
            song.pattern("kick", pick(kick), "x...x...x...x...", [bar])
        if bar % 8 == 0:
            song.put("boom", song.beat(bar), S.boom(rng, 2.8, 38.0))
            song.put("metal", song.beat(bar), S.metal_hit(rng, 180.0, 2.4, 8.0), gain=0.9)
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4)))
        # 水の雫（Aと、Cのはじめ）
        if sec in (0, 3):
            for k in range(3):
                beat = float(rng.integers(0, 16)) * 0.25
                song.put("drops", song.beat(bar, beat), S.drop(rng, S.freq(drop_notes[int(rng.integers(len(drop_notes)))])),
                         pan=float(rng.uniform(-0.7, 0.7)), gain=0.8)
        # 脈打つベース（16分）
        if not breakdown:
            r = S.freq(root[name])
            for step in range(16):
                f = r * (2.0 if step in (3, 11) else 1.0)
                song.put("bass", song.beat(bar, step * 0.25), S.bass(f, song.dur(0.2), kind="square", bright=900.0, sub=0.6),
                         gain=1.0 if step % 4 == 0 else 0.75)
        else:
            song.put("bass", song.beat(bar), S.bass(S.freq(root[name]), song.dur(3.8), kind="saw", bright=400.0, sub=0.8, r=0.5))
        # 水の中のような和音
        song.put("pad", song.beat(bar), S.pad(triad(voice[name]), song.dur(4) * 0.98, bright=1400.0 if sec != 3 else 900.0))
        # こだまするシンセ（Bと A'）
        if sec in (1, 2):
            arpeggio(song, "arp", bar, arp[name], [0, 1, 2, 3, 2, 1, 3, 2, 0, 1, 2, 3, 2, 1, 2, 3], 0.25, lambda f, on: S.arp_synth(f, on),
                     pan=0.0, pan_walk=0.2)

    horn = lambda f, on: S.brass([f], on, bright=1800.0, a=0.05)  # noqa: E731
    melody_b = ("C5:2 Ab4:1 F4:1 | G4:3 Eb4:1 | C5:1.5 Bb4:.5 Ab4:1 C5:1 | Bb4:3 r:1 |"
                " F5:2 Eb5:1 C5:1 | Eb5:2 D5:1 C5:1 | Db5:1.5 C5:.5 Bb4:1 Ab4:1 | G4:2 B4:1 D5:1")
    melody_a2 = ("G5:1 Eb5:.5 F5:.5 G5:1 Bb5:1 | C6:1.5 Bb5:.5 G5:2 | Ab5:1 G5:.5 F5:.5 Eb5:1 C5:1 | D5:2 F5:1 Bb5:1 |"
                 " G5:1 Eb5:.5 F5:.5 G5:1 C6:1 | Eb6:1.5 D6:.5 C6:1 G5:1 | Ab5:1 C6:1 Bb5:1 Ab5:1 | G5:2 B4:1 D5:1")
    melody_c = "r:4 | r:4 | r:4 | r:4 | C5:1 Eb5:1 Ab5:2 | D5:1 F5:1 Bb5:2 | B5:2 G5:1 D5:1 | G5:4"
    play(song, "horn", 8, melody_b, horn, pan=-0.1)
    play(song, "lead", 16, melody_a2, lambda f, on: S.lead(f, on, kind="square", bright=3000.0), pan=0.1)
    play(song, "lead", 24, melody_c, lambda f, on: S.lead(f, on, kind="saw", bright=2600.0), pan=0.1)
    play(song, "horn", 24, melody_c, horn, pan=-0.1, gain=0.8, octave=-1)
    return song, S.reverb_ir(1.7, 0.015, 8000.0, seed=9)


# ---------------------------------------------------------------- 4階 カンターレ

def cantare():
    song = S.Song(138, 48, beats_per_bar=3, seed=44)
    rng = song.rng
    song.bus("bells", -20.0, 0.55)
    song.bus("choir", -21.0, 0.6)
    song.bus("lowchoir", -23.0, 0.5)
    song.bus("organ", -22.0, 0.45)
    song.bus("frame", -20.0, 0.35)
    song.bus("shaker", -29.0, 0.25)
    song.bus("timp", -19.0, 0.4)
    song.bus("brass", -22.0, 0.4)
    song.bus("ost", -24.0, 0.3)
    song.bus("riser", -28.0, 0.5)

    names = (["Am", "Am", "Bb", "Bb", "Am", "Am", "G", "G", "F", "F", "E", "E"]
             + ["Dm", "Dm", "Am", "Am", "Bb", "Bb", "F", "F", "Dm", "Dm", "E", "E"]
             + ["Am", "Am", "Bb", "Bb", "Am", "Am", "G", "G", "F", "F", "E", "E"]
             + ["F", "G", "Am", "Am", "F", "G", "E", "E", "Bb", "Bb", "E", "E"])
    voice = {"Am": "A3 C4 E4 A4", "Bb": "Bb3 D4 F4 Bb4", "G": "G3 B3 D4 G4", "F": "F3 A3 C4 F4", "E": "E3 G#3 B3 E4",
             "Dm": "D3 F3 A3 D4"}
    low = {"Am": "A1", "Bb": "Bb1", "G": "G1", "F": "F1", "E": "E1", "Dm": "D2"}
    ost = {"Am": "A3 C4 E4", "Bb": "Bb3 D4 F4", "G": "G3 B3 D4", "F": "F3 A3 C4", "E": "E3 G#3 B3", "Dm": "D3 F3 A3"}
    frame = [S.taiko(rng, 95.0, 0.9, 0.6) for _ in range(2)]
    sh = [S.shaker(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 12
        name = names[bar]
        # 合唱の和音（2小節ずつ）
        if bar % 2 == 0:
            vowel = "a" if sec in (0, 2) else "o"
            song.put("choir", song.beat(bar), S.choir(triad(voice[name]), song.dur(6) * 0.97, vowel=vowel, a=0.5, r=1.0),
                     gain=0.8 if sec == 0 else 1.0)
        # 低い声の刻み（Bから）
        if sec >= 1:
            song.put("lowchoir", song.beat(bar), S.choir([S.freq(low[name]) * 2], song.dur(0.9), vowel="a", a=0.03, r=0.25), pan=-0.2)
            song.put("lowchoir", song.beat(bar, 2), S.choir([S.freq(low[name]) * 2], song.dur(0.6), vowel="a", a=0.03, r=0.2),
                     pan=-0.2, gain=0.7)
        # オルガンの低い音（Bから）
        if sec >= 1 and bar % 2 == 0:
            song.put("organ", song.beat(bar), S.organ([S.freq(low[name]) * 2, S.freq(low[name]) * 3], song.dur(6) * 0.97))
        # 太鼓とシェイカー
        if sec >= 1:
            song.put("frame", song.beat(bar), pick(frame)(), pan=0.1)
            if sec >= 2:
                song.put("frame", song.beat(bar, 2), pick(frame)(), pan=-0.1, gain=0.55)
            song.pattern("shaker", pick(sh), "xoxoxo", [bar], steps_per_bar=6, pan=0.4, humanize=0.006)
        if sec >= 2 and bar % 2 == 0:
            song.put("timp", song.beat(bar), S.timpani(rng, S.freq(low[name]) * 2))
        if bar in (46, 47):
            for k in range(12):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("E2"), 0.6), gain=0.35 + 0.05 * k + 0.4 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(6), 7000.0))
        if bar % 12 == 11 and bar != 47:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(3), 6000.0))
        # Cの金管と弦の刻み
        if sec == 3:
            song.put("brass", song.beat(bar), S.brass(triad(voice[name]), song.dur(2.8), a=0.15, bright=2200.0), pan=-0.2)
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1, 2, 1], 0.5, S.staccato_strings, pan=0.3)

    bell = lambda f, on: S.bell(f, 2.4)  # noqa: E731
    melody_a = ("A5:1 C6:1 E6:1 | D6:2 C6:1 | Bb5:1 D6:1 F6:1 | E6:2 D6:1 | C6:1 B5:1 A5:1 | E5:3 |"
                " G5:1 B5:1 D6:1 | C6:2 B5:1 | A5:1 C6:1 F6:1 | E6:2 D6:1 | C6:1 B5:1 G#5:1 | E5:3")
    melody_b = ("D5:2 F5:1 | A5:3 | G5:1 F5:1 E5:1 | E5:3 | F5:2 D5:1 | Bb4:3 |"
                " C5:1 F5:1 A5:1 | G5:3 | F5:2 E5:1 | D5:3 | E5:1 G#5:1 B5:1 | E5:3")
    melody_c = ("A5:1 C6:1 A5:1 | B5:1 D6:1 B5:1 | C6:2 E6:1 | E6:3 | A5:1 C6:1 A5:1 | B5:1 D6:1 G6:1 | G#5:3 | B5:3 |"
                " Bb5:1 D6:1 F6:1 | D6:2 Bb5:1 | G#5:1 B5:1 E6:1 | E6:3")
    play(song, "bells", 0, melody_a, bell, pan=0.2)
    play(song, "choir", 12, melody_b, lambda f, on: S.choir([f], on, vowel="a", a=0.08, r=0.4), pan=0.1, gain=1.4)
    play(song, "bells", 24, melody_a, bell, pan=0.2)
    play(song, "choir", 24, melody_a, lambda f, on: S.choir([f], on, vowel="o", a=0.08, r=0.4), pan=-0.1, gain=1.2, octave=-1)
    play(song, "bells", 36, melody_c, bell, pan=0.2)
    play(song, "brass", 36, melody_c, lambda f, on: S.brass([f], on, bright=2600.0), pan=0.1, gain=0.9, octave=-1)
    return song, S.reverb_ir(4.2, 0.04, 6000.0, seed=13)


# ---------------------------------------------------------------- 5階 古代守護者

def ancient_guardian():
    song = S.Song(156, 40, seed=55)
    rng = song.rng
    song.bus("kick", -16.0, 0.08)
    song.bus("snare", -19.0, 0.3)
    song.bus("taiko", -17.5, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("boom", -20.0, 0.3)
    song.bus("hats", -28.0, 0.15)
    song.bus("bass", -19.5, 0.05)
    song.bus("ost", -22.0, 0.25)
    song.bus("pad", -25.0, 0.45)
    song.bus("brass", -20.0, 0.35)
    song.bus("choir", -22.0, 0.55)
    song.bus("bells", -24.0, 0.5)
    song.bus("lead", -18.5, 0.35)
    song.bus("riser", -26.0, 0.4)

    names = ["C#m", "C#m", "A", "A", "B", "B", "G#", "G#",
             "C#m", "A", "B", "G#m", "F#m", "D", "G#", "G#",
             "A", "B", "C#m", "C#m", "A", "B", "G#", "G#",
             "C#m", "C#m", "A", "A", "B", "B", "G#", "G#",
             "F#m", "G#m", "A", "B", "F#m", "G#m", "G#", "G#"]
    root = {"C#m": "C#2", "A": "A1", "B": "B1", "G#": "G#1", "G#m": "G#1", "F#m": "F#1", "D": "D2"}
    voice = {"C#m": "C#3 G#3 C#4 E4", "A": "A2 E3 A3 C#4", "B": "B2 F#3 B3 D#4", "G#": "G#2 D#3 G#3 B#3",
             "G#m": "G#2 D#3 G#3 B3", "F#m": "F#2 C#3 F#3 A3", "D": "D3 A3 D4 F#4"}
    kick = [S.kick(rng, 1.0) for _ in range(3)]
    sn = [S.snare(rng, 200.0) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(40):
        sec = bar // 8
        name = names[bar]
        half = sec == 2
        r = S.freq(root[name])
        if half:
            song.pattern("kick", pick(kick), "x...............", [bar])
            song.pattern("snare", pick(sn), "........x.......", [bar], gain=0.9)
            if bar % 2 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2))
        else:
            song.pattern("kick", pick(kick), "x..x....x..x..x." if sec in (1, 3) else "x.......x..x....", [bar])
            song.pattern("snare", pick(sn), "....x.......x...", [bar])
            song.pattern("hats", pick(hats), "x.x.x.x.x.x.x.x.", [bar], humanize=0.003)
            song.pattern("taiko", lambda: S.taiko(rng, 66.0, 0.9), "x.......x.......", [bar], pan=-0.15)
        if bar % 8 == 7:
            for k in range(8):
                song.put("taiko", song.beat(bar, 2 + k * 0.25), S.taiko(rng, 78.0 + 10 * (k % 2), 0.6), pan=0.35 * (1 if k % 2 else -1),
                         gain=0.6 + 0.05 * k)
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4)))
        if bar % 8 == 0:
            song.put("boom", song.beat(bar), S.boom(rng, 2.6, 40.0))
        if bar in (38, 39):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("G#2"), 0.5), gain=0.3 + 0.03 * k + 0.25 * (bar - 38))
        # ベース（8分）と弦の刻み（16分）
        if not half:
            for step in range(8):
                song.put("bass", song.beat(bar, step * 0.5), S.bass(r, song.dur(0.4), bright=600.0), gain=1.0 if step % 2 == 0 else 0.8)
            rr, ff = r * 4, r * 6
            seq = [rr, rr, ff, rr, rr * 2, rr, ff, rr, rr, rr, ff, rr, rr * 2, ff, rr * 2, ff]
            for k, f in enumerate(seq):
                song.put("ost", song.beat(bar, k * 0.25), S.staccato_strings(f, song.dur(0.2)), pan=0.3 if k % 2 else -0.3,
                         gain=1.0 if k % 4 == 0 else 0.75)
        else:
            song.put("bass", song.beat(bar), S.bass(r, song.dur(3.8), bright=350.0, sub=0.8, r=0.5))
        song.put("pad", song.beat(bar), S.strings(triad(voice[name]), song.dur(4) * 0.98, a=0.35, bright=2400.0))
        # 金管：A は打ちこみ、B と A' は長く、D は打ちこみ
        if sec in (0, 4):
            for b in (0.0, 1.5, 3.0):
                song.put("brass", song.beat(bar, b), S.brass(triad(voice[name]), song.dur(0.6)), pan=-0.2, gain=1.0 if b == 0 else 0.8)
        elif sec in (1, 3):
            song.put("brass", song.beat(bar), S.brass(triad(voice[name]), song.dur(3.8), a=0.12, bright=2400.0), pan=-0.2, gain=0.85)
        # 合唱（B・C・A'）と鐘（C）
        if sec in (1, 2, 3) and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(triad(voice[name]), song.dur(8) * 0.97, vowel="a" if sec != 2 else "o", a=0.4))
        if half:
            for b in (0.0, 1.5, 3.0):
                song.put("bells", song.beat(bar, b), S.bell(S.freq(voice[name].split()[2]) * 2, 2.0), pan=0.3, gain=0.8)

    brass_lead = lambda f, on: S.brass([f], on, bright=3200.0, a=0.02)  # noqa: E731
    melody_b = ("G#4:1.5 C#5:.5 E5:1 G#5:1 | F#5:1 E5:.5 D#5:.5 C#5:2 | D#5:1.5 E5:.5 F#5:1 B5:1 | G#5:2 F#5:1 D#5:1 |"
                " A5:1.5 G#5:.5 F#5:1 C#5:1 | D5:1 F#5:1 A5:1 D6:1 | G#5:1 B#5:1 D#6:1 B#5:1 | G#5:4")
    melody_c = ("r:4 | r:4 | E5:2 G#5:2 | F#5:1 E5:1 D#5:2 | C#5:2 E5:2 | D#5:1 F#5:1 B5:2 | B#5:2 G#5:2 | G#5:4")
    melody_a2 = ("C#5:1 E5:1 G#5:2 | F#5:1 E5:1 D#5:1 E5:1 | C#5:1.5 B4:.5 A4:1 C#5:1 | E5:3 r:1 |"
                 " D#5:1 F#5:1 B5:2 | A5:1 G#5:1 F#5:1 D#5:1 | B#4:1.5 D#5:.5 G#5:2 | G#5:4")
    melody_d = ("C#5:1 F#5:1 A5:2 | D#5:1 G#5:1 B5:2 | E5:1 A5:1 C#6:2 | F#5:1 B5:1 D#6:2 |"
                " A5:2 C#6:2 | B5:2 D#6:2 | G#5:4 | B#5:2 D#6:2")
    play(song, "lead", 8, melody_b, brass_lead, pan=0.1)
    play(song, "lead", 8, melody_b, lambda f, on: S.strings([f], on, a=0.05, r=0.25, bright=3600.0), pan=-0.2, gain=0.7, octave=-1)
    play(song, "lead", 16, melody_c, lambda f, on: S.choir([f], on, vowel="a", a=0.1, r=0.4), pan=0.0, gain=1.5)
    play(song, "lead", 24, melody_a2, brass_lead, pan=0.1)
    play(song, "lead", 24, melody_a2, lambda f, on: S.choir([f], on, vowel="a", a=0.08, r=0.3), pan=-0.1, gain=1.2)
    play(song, "lead", 32, melody_d, brass_lead, pan=0.1)
    return song, S.reverb_ir(2.4, 0.025, 7000.0, seed=17)


# ---------------------------------------------------------------- 6階 村長の残響オルド（11月25日）

def ordo():
    song = S.Song(132, 48, beats_per_bar=3, seed=66)
    rng = song.rng
    song.bus("box", -19.0, 0.6)
    song.bus("strings", -22.0, 0.5)
    song.bus("choir", -22.0, 0.55)
    song.bus("bass", -21.0, 0.25)
    song.bus("sleigh", -28.0, 0.3)
    song.bus("timp", -19.0, 0.4)
    song.bus("taiko", -21.0, 0.35)
    song.bus("ost", -24.0, 0.3)
    song.bus("brass", -23.0, 0.4)
    song.bus("riser", -28.0, 0.5)

    names = (["Dm", "Dm", "Bb", "Bb", "Gm", "Gm", "A", "A", "Dm", "Dm", "F", "C", "Bb", "Gm", "A", "A"]
             + ["Gm", "Gm", "Dm", "Dm", "Bb", "Bb", "A", "A", "Gm", "C", "F", "Dm", "Bb", "Gm", "A", "A"]
             + ["Dm", "Bb", "Gm", "A", "Dm", "Bb", "C", "A", "Bb", "C", "Dm", "Dm", "Gm", "Bb", "A", "A"])
    voice = {"Dm": "D3 F3 A3 D4", "Bb": "Bb2 D3 F3 Bb3", "Gm": "G2 Bb2 D3 G3", "A": "A2 C#3 E3 A3", "F": "F2 A2 C3 F3",
             "C": "C3 E3 G3 C4"}
    low = {"Dm": "D2", "Bb": "Bb1", "Gm": "G1", "A": "A1", "F": "F1", "C": "C2"}
    ost = {"Dm": "D4 F4 A4", "Bb": "D4 F4 Bb4", "Gm": "D4 G4 Bb4", "A": "C#4 E4 A4", "F": "C4 F4 A4", "C": "C4 E4 G4"}
    sl = [S.shaker(rng, 0.06) for _ in range(4)]
    drum = [S.taiko(rng, 82.0, 0.9, 0.7) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        # 3拍子：1拍目に低い音、2・3拍目に和音（弦）
        song.put("bass", song.beat(bar), S.bass(S.freq(low[name]), song.dur(1.0), rng, bright=520.0, kind="sine", sub=0.7), pan=0.0)
        chord = triad(voice[name])
        for k in (1, 2):
            song.put("strings", song.beat(bar, k), S.strings(chord, song.dur(0.8), a=0.03, r=0.2, bright=2400.0), pan=0.15,
                     gain=0.7 if sec == 0 else 0.85)
        # そりの鈴（2から）
        if sec >= 1:
            song.pattern("sleigh", pick(sl), "xox", [bar], steps_per_bar=3, pan=0.4, humanize=0.006)
        # 合唱（2小節ずつ。3から強く）
        if bar % 2 == 0 and sec >= 1:
            song.put("choir", song.beat(bar), S.choir(chord, song.dur(6) * 0.97, vowel="o" if sec == 1 else "a", a=0.5, r=1.0),
                     gain=0.8 if sec == 1 else 1.0)
        # 太鼓とティンパニ（3から）
        if sec >= 2:
            song.put("taiko", song.beat(bar), pick(drum)(), pan=-0.1)
            if bar % 2 == 1:
                song.put("taiko", song.beat(bar, 2), pick(drum)(), pan=0.1, gain=0.6)
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1, 2, 1], 0.5, S.staccato_strings, pan=0.3)
        if sec >= 1 and bar % 4 == 0:
            song.put("timp", song.beat(bar), S.timpani(rng, S.freq(low[name]) * 2))
        if bar in (46, 47):
            for k in range(12):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("A1") * 2, 0.6), gain=0.35 + 0.05 * k + 0.4 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(6), 6500.0))
        if bar % 16 == 15 and bar != 47:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(3), 5500.0))
        if sec == 2 and bar % 2 == 0:
            song.put("brass", song.beat(bar), S.brass(chord, song.dur(2.6), a=0.12, bright=2000.0), pan=-0.2, gain=0.8)

    box = lambda f, on: S.bell(f, 1.6, index=2.2, ratio=4.0)  # noqa: E731
    melody_a = ("A5:1 D6:1 E6:1 | F6:2 E6:1 | D6:1 F6:1 Bb6:1 | A6:3 | G6:1 F6:1 E6:1 | D6:2 Bb5:1 | A5:1 C#6:1 E6:1 | A5:3 |"
                " A5:1 D6:1 E6:1 | F6:2 G6:1 | A6:2 F6:1 | G6:1 E6:1 C6:1 | D6:2 Bb5:1 | Bb5:1 D6:1 G6:1 | E6:2 C#6:1 | A5:3")
    melody_b = ("Bb5:2 A5:1 | G5:3 | F5:1 A5:1 D6:1 | D6:3 | D6:2 C6:1 | Bb5:1 A5:1 G5:1 | A5:1 C#6:1 E6:1 | E6:3 |"
                " Bb5:2 A5:1 | G5:2 C6:1 | C6:1 A5:1 F5:1 | F5:3 | F5:1 G5:1 Bb5:1 | Bb5:2 G5:1 | A5:1 E5:1 C#5:1 | A4:3")
    melody_c = ("D6:1 F6:1 A6:1 | Bb6:2 A6:1 | G6:1 F6:1 E6:1 | E6:3 | D6:1 F6:1 A6:1 | Bb6:2 D7:1 | C7:1 Bb6:1 G6:1 | A6:3 |"
                " Bb6:2 A6:1 | C7:2 Bb6:1 | A6:1 F6:1 D6:1 | D6:3 | G6:1 F6:1 E6:1 | Bb6:2 G6:1 | E6:1 C#6:1 A5:1 | A5:3")
    play(song, "box", 0, melody_a, box, pan=0.25)
    play(song, "choir", 16, melody_b, lambda f, on: S.choir([f], on, vowel="a", a=0.08, r=0.4), pan=0.1, gain=1.4, octave=-1)
    play(song, "box", 16, melody_b, box, pan=0.25, gain=0.6)
    play(song, "box", 32, melody_c, box, pan=0.2)
    play(song, "brass", 32, melody_c, lambda f, on: S.brass([f], on, bright=2400.0), pan=0.1, gain=0.85, octave=-1)
    return song, S.reverb_ir(3.6, 0.035, 6500.0, seed=19)


# ---------------------------------------------------------------- 7階 鏡像獣リフレクタ

def reflecta():
    song = S.Song(140, 48, seed=77)
    rng = song.rng
    song.bus("glass", -21.0, 0.7)
    song.bus("mirror", -27.0, 0.75)
    song.bus("lead", -19.0, 0.45)
    song.bus("strings", -22.0, 0.5)
    song.bus("choir", -22.0, 0.55)
    song.bus("bass", -20.0, 0.2)
    song.bus("taiko", -20.0, 0.35)
    song.bus("metal", -27.0, 0.45)
    song.bus("timp", -19.0, 0.4)
    song.bus("ost", -24.0, 0.35)
    song.bus("brass", -22.0, 0.4)
    song.bus("riser", -28.0, 0.5)

    names = (["Em", "Em", "C", "B", "Em", "D", "B7", "Em", "G", "Bm", "Am", "Em", "C", "D", "Am", "B"]
             + ["Am", "Am", "D", "C", "Am", "Em", "B", "B", "C", "G", "Am", "Em", "Am", "D", "B", "B"]
             + ["Em", "Em", "C", "B", "Em", "D", "B7", "Em", "G", "Bm", "Am", "Em", "C", "D", "Am", "B"])
    voice = {"Em": "E3 G3 B3 E4", "C": "C3 E3 G3 C4", "B": "B2 D#3 F#3 B3", "B7": "B2 D#3 A3 B3", "D": "D3 F#3 A3 D4",
             "G": "G2 B2 D3 G3", "Bm": "B2 D3 F#3 B3", "Am": "A2 C3 E3 A3"}
    low = {"Em": "E2", "C": "C2", "B": "B1", "B7": "B1", "D": "D2", "G": "G1", "Bm": "B1", "Am": "A1"}
    arp = {"Em": "E5 G5 B5 E6", "C": "E5 G5 C6 E6", "B": "D#5 F#5 B5 D#6", "B7": "D#5 F#5 A5 B5", "D": "D5 F#5 A5 D6",
           "G": "D5 G5 B5 D6", "Bm": "D5 F#5 B5 D6", "Am": "C5 E5 A5 C6"}
    glass = lambda f, on: S.bell(f, 1.3, index=1.5, ratio=7.0)  # noqa: E731
    drum = [S.taiko(rng, 76.0, 0.9, 0.75) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        # ガラスの鈴の分散和音（8分。左右に行き来する＝鏡に映る音）
        arpeggio(song, "glass", bar, arp[name], [0, 2, 1, 3, 2, 1, 3, 0], 0.5, glass, pan=0.0, pan_walk=0.55,
                 gain=0.55 if sec == 0 else 0.45)
        # 弦の和音（ずっと）。合唱は2から
        song.put("strings", song.beat(bar), S.strings(chord, song.dur(4) * 0.98, a=0.4, r=0.6, bright=2600.0), pan=-0.1,
                 gain=0.7 if sec == 0 else 0.85)
        if sec >= 1 and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord, song.dur(8) * 0.97, vowel="o" if sec == 1 else "a", a=0.6, r=1.0),
                     gain=0.8 if sec == 1 else 1.0)
        # ベース：はじめは2分、2からは8分で脈打つ
        if sec == 0:
            for k in (0, 2):
                song.put("bass", song.beat(bar, k), S.bass(S.freq(low[name]), song.dur(1.8), rng, bright=500.0, kind="sine", sub=0.7))
        else:
            for k in range(8):
                song.put("bass", song.beat(bar, k * 0.5), S.bass(S.freq(low[name]), song.dur(0.42), rng, bright=900.0, kind="saw",
                                                                  sub=0.6), gain=1.0 if k % 2 == 0 else 0.7)
        # 太鼓（2から）と金属の打撃（3から。2拍目と4拍目）
        if sec >= 1:
            song.put("taiko", song.beat(bar), pick(drum)(), pan=-0.1)
            song.put("taiko", song.beat(bar, 2.5 if bar % 2 else 2), pick(drum)(), pan=0.1, gain=0.65)
        if sec == 2:
            for k in (1, 3):
                song.put("metal", song.beat(bar, k), S.metal_hit(rng, 620.0, 0.7, 5.0), pan=0.3 if k == 1 else -0.3, gain=0.6)
            arpeggio(song, "ost", bar, arp[name], [0, 1, 2, 1], 0.25, S.staccato_strings, pan=0.25, gain=0.7)
            if bar % 2 == 0:
                song.put("brass", song.beat(bar), S.brass(chord, song.dur(3.6), a=0.1, bright=2200.0), pan=-0.2, gain=0.7)
        if bar % 8 == 0 and sec >= 1:
            song.put("timp", song.beat(bar), S.timpani(rng, S.freq(low[name]) * 2))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("B1") * 2, 0.6),
                         gain=0.3 + 0.04 * k + 0.35 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 7000.0))
        if bar % 16 == 15 and bar != 47:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6000.0))

    melody_a = ("E5:1 G5:1 B5:1 E6:1 | D6:1.5 B5:.5 G5:2 | C6:1 E6:1 D6:1 C6:1 | B5:3 r:1 |"
                " E5:1 G5:1 B5:1 E6:1 | F#6:1.5 E6:.5 D6:2 | C6:1 A5:1 F#5:1 D#5:1 | E5:3 r:1 |"
                " G5:1 B5:1 D6:1 G6:1 | F#6:1.5 D6:.5 B5:2 | A5:1 C6:1 E6:1 A6:1 | G6:2 F#6:2 |"
                " E6:1 D6:1 C6:1 B5:1 | A5:1 G5:1 F#5:2 | E5:1 F#5:1 G5:1 A5:1 | B5:4")
    # 鏡の旋律（もとの旋律の上り下りを、ひっくり返した形）
    melody_b = ("A5:1 C6:1 E6:1 A6:1 | G6:1.5 E6:.5 C6:2 | D6:1 F#6:1 A6:1 F#6:1 | E6:3 r:1 |"
                " A5:1 C6:1 E6:1 A6:1 | B6:1.5 G6:.5 E6:2 | D#6:1 F#6:1 B6:1 F#6:1 | D#6:3 r:1 |"
                " E6:1 G6:1 C7:1 G6:1 | D6:1.5 G6:.5 B6:2 | A6:1 E6:1 C6:1 A5:1 | B5:2 G5:2 |"
                " C6:1 E6:1 A6:1 E6:1 | F#6:1 A6:1 D6:2 | B5:1 D#6:1 F#6:1 B6:1 | B6:4")
    lead = lambda f, on: S.bell(f, 1.8, index=2.4, ratio=3.5)  # noqa: E731
    play(song, "lead", 0, melody_a, lead, pan=-0.25)
    # 映り：半小節遅れて、右から小さく追いかける
    play(song, "mirror", 0, "r:2 " + melody_a.rsplit("B5:4", 1)[0] + "B5:2", glass, pan=0.45, gain=0.9)
    play(song, "choir", 16, melody_b, lambda f, on: S.choir([f], on, vowel="a", a=0.08, r=0.4), pan=0.1, gain=1.35, octave=-1)
    play(song, "lead", 16, melody_b, lead, pan=-0.2, gain=0.55)
    play(song, "lead", 32, melody_a, lead, pan=-0.15, octave=1, gain=0.8)
    play(song, "brass", 32, melody_a, lambda f, on: S.brass([f], on, bright=2400.0), pan=0.1, gain=0.9)
    return song, S.reverb_ir(3.2, 0.03, 7200.0, seed=23)


# ---------------------------------------------------------------- 8階 声なき湖主ムーネ

def mune():
    song = S.Song(126, 48, seed=88)
    rng = song.rng
    song.bus("bells", -22.0, 0.75, echo_beats=1.5, echo_fb=0.38)   # 湖の鐘（向こう岸から、こだまが返る）
    song.bus("deep", -22.0, 0.7)
    song.bus("strings", -22.0, 0.5)
    song.bus("choir", -21.0, 0.6)
    song.bus("lead", -19.0, 0.5)
    song.bus("bass", -20.0, 0.2)
    song.bus("heart", -18.0, 0.25)
    song.bus("taiko", -20.0, 0.35)
    song.bus("ice", -27.0, 0.55)
    song.bus("timp", -19.0, 0.4)
    song.bus("ost", -24.0, 0.35)
    song.bus("brass", -22.0, 0.4)
    song.bus("riser", -28.0, 0.5)

    names_a = ["F#m", "F#m", "D", "E", "F#m", "A", "Bm", "C#", "A", "D", "Bm", "E", "D", "Bm", "C#", "C#"]
    names_b = ["D", "Bm", "E", "A", "Bm", "D", "E", "E", "D", "F#m", "Bm", "D", "Bm", "C#", "C#", "C#"]
    names = names_a + names_b + names_a
    voice = {"F#m": "F#3 A3 C#4 F#4", "D": "D3 F#3 A3 D4", "E": "E3 G#3 B3 E4", "Bm": "B2 D3 F#3 B3", "A": "A2 C#3 E3 A3",
             "C#": "C#3 F3 G#3 C#4"}
    low = {"F#m": "F#1", "D": "D2", "E": "E2", "Bm": "B1", "A": "A1", "C#": "C#2"}
    ost = {"F#m": "F#4 A4 C#5", "D": "F#4 A4 D5", "E": "G#4 B4 E5", "Bm": "F#4 B4 D5", "A": "A4 C#5 E5", "C#": "F4 G#4 C#5"}
    # 途切れる所（半小節：はじめの3つ。1小節まるごと：なかほどの2つ）
    half_cut = {3, 7, 11}
    full_cut = {23, 31}
    lake_bell = lambda f, on: S.bell(f, 3.0, index=2.6, ratio=1.41)  # noqa: E731
    motif = ["F#5", "A5", "B5", "C#6", "E6"]
    drum = [S.taiko(rng, 70.0, 0.9, 0.7) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        cut_half = bar in half_cut
        cut_full = bar in full_cut
        # 氷の下の心音（2つ打ち）。ずっと。終わりへ向かって強く
        for k, g in ((0.0, 1.0), (0.5, 0.6)):
            song.put("heart", song.beat(bar, k), S.kick(rng, punch=0.6, length=0.55, low=38.0), gain=g * (0.7 + 0.15 * sec))
        # 氷のきしみ（高い金属の打撃を、ときどき）
        if bar % 4 == 2 or cut_full:
            song.put("ice", song.beat(bar, 2.5 if not cut_full else 1.0), S.metal_hit(rng, 2400.0 + 300.0 * (bar % 3), 1.4, 7.0),
                     pan=0.5 if bar % 8 < 4 else -0.5, gain=0.6)
        if cut_full:
            continue
        hold = 2.0 if cut_half else 4.0
        # 弦の和音（低く、長く）
        song.put("strings", song.beat(bar), S.strings(chord, song.dur(hold) * 0.98, a=0.6 if sec == 0 else 0.3, r=0.5,
                                                         bright=2000.0 if sec == 0 else 2600.0), pan=-0.1, gain=0.65 if sec == 0 else 0.85)
        # 湖の鐘：はじめは2小節ごとに5つの音の動機。なかほどは1小節に1つ、低い鐘。終わりは毎小節の動機
        if sec == 0 and bar % 2 == 0:
            for k, n in enumerate(motif):
                song.put("bells", song.beat(bar, k * 0.5), lake_bell(S.freq(n), 0), pan=-0.4 + 0.2 * k, gain=0.6)
        elif sec == 1:
            song.put("deep", song.beat(bar), S.bell(S.freq(low[name]) * 4, 4.0, index=3.2, ratio=1.41), pan=0.0, gain=0.8)
        elif sec == 2 and not cut_half:
            order = motif if bar % 2 == 0 else list(reversed(motif))
            for k, n in enumerate(order):
                song.put("bells", song.beat(bar, k * 0.5), lake_bell(S.freq(n), 0), pan=-0.4 + 0.2 * k, gain=0.45)
        # ベース：はじめは全音符、なかほどから8分で脈打つ
        if sec == 0:
            song.put("bass", song.beat(bar), S.bass(S.freq(low[name]), song.dur(hold * 0.95), rng, bright=420.0, kind="sine", sub=0.8))
        else:
            for k in range(8):
                song.put("bass", song.beat(bar, k * 0.5), S.bass(S.freq(low[name]), song.dur(0.42), rng, bright=800.0, kind="saw",
                                                                  sub=0.6), gain=1.0 if k % 2 == 0 else 0.7)
        # 合唱（なかほどから。2小節ずつ）
        if sec >= 1 and bar % 2 == 0 and (bar + 1) not in full_cut:
            song.put("choir", song.beat(bar), S.choir(chord, song.dur(8) * 0.97, vowel="o" if sec == 1 else "a", a=0.7, r=1.0),
                     gain=0.7 if sec == 1 else 0.95)
        # 太鼓（なかほどから）・刻み（終わり）・金管
        if sec >= 1:
            song.put("taiko", song.beat(bar), pick(drum)(), pan=-0.1)
            if sec == 2:
                song.put("taiko", song.beat(bar, 2), pick(drum)(), pan=0.1, gain=0.7)
                song.put("taiko", song.beat(bar, 3.5), pick(drum)(), pan=0.15, gain=0.5)
        if sec == 2:
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1], 0.25, S.staccato_strings, pan=0.25, gain=0.7)
            if bar % 2 == 0:
                song.put("brass", song.beat(bar), S.brass(chord, song.dur(3.6), a=0.1, bright=2200.0), pan=-0.2, gain=0.7)
        if bar % 8 == 0 and sec >= 1:
            song.put("timp", song.beat(bar), S.timpani(rng, S.freq(low[name]) * 2))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("C#2") * 2, 0.6),
                         gain=0.3 + 0.04 * k + 0.35 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 6500.0))
        if bar % 16 == 15 and bar != 47:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 5500.0))

    melody_a = ("F#5:2 A5:1 C#6:1 | B5:1.5 A5:.5 F#5:2 | D6:2 C#6:1 B5:1 | C#6:2 r:2 |"
                " F#5:2 A5:1 C#6:1 | E6:1.5 D6:.5 C#6:1 B5:1 | A5:1 B5:1 C#6:1 D6:1 | C#6:2 r:2 |"
                " A5:2 C#6:1 E6:1 | F#6:1.5 E6:.5 D6:2 | B5:1 D6:1 F#6:1 E6:1 | E6:2 r:2 |"
                " D6:1 C#6:1 B5:1 A5:1 | B5:1 A5:1 F#5:2 | G#5:1 A5:1 B5:1 C#6:1 | C#6:4")
    melody_b = ("D5:3 E5:1 | F#5:4 | E5:2 D5:2 | C#5:4 |"
                " B4:3 C#5:1 | D5:2 F#5:2 | E5:4 | r:4 |"
                " D5:2 F#5:2 | A5:3 G#5:1 | F#5:2 E5:2 | D5:4 |"
                " B4:2 D5:2 | C#5:2 F5:2 | G#5:4 | r:4")
    flute = lambda f, on: S.flute(f, on, rng)  # noqa: E731
    play(song, "lead", 0, melody_a, flute, pan=-0.2, gain=0.9)
    play(song, "choir", 16, melody_b, lambda f, on: S.choir([f], on, vowel="a", a=0.1, r=0.5), pan=0.1, gain=1.4)
    play(song, "lead", 16, melody_b, flute, pan=-0.2, gain=0.45, octave=1)
    play(song, "lead", 32, melody_a, lambda f, on: S.bell(f, 1.8, index=2.4, ratio=3.5), pan=-0.15, gain=0.85)
    play(song, "brass", 32, melody_a, lambda f, on: S.brass([f], on, bright=2400.0), pan=0.1, gain=0.9, octave=-1)
    return song, S.reverb_ir(4.2, 0.04, 6000.0, seed=29)


# ---------------------------------------------------------------- 9階 氷の近衛長ヴァルグリム

def valgrim():
    song = S.Song(120, 48, seed=99)
    rng = song.rng
    song.bus("snare", -23.0, 0.35)
    song.bus("march", -20.0, 0.3)       # 兵の足音（低い太鼓）
    song.bus("strings", -22.0, 0.5)
    song.bus("choir", -21.0, 0.6)
    song.bus("brass", -20.0, 0.45)
    song.bus("lead", -20.0, 0.45)
    song.bus("bells", -25.0, 0.7)
    song.bus("bass", -20.0, 0.2)
    song.bus("timp", -19.0, 0.4)
    song.bus("ost", -24.0, 0.35)
    song.bus("riser", -28.0, 0.5)

    names_a = ["Gm", "Gm", "Eb", "D", "Gm", "Bb", "Cm", "D", "Eb", "Bb", "Cm", "Gm", "Eb", "F", "D", "D"]
    names_b = ["Cm", "Gm", "Eb", "Bb", "Cm", "Gm", "D", "D", "Eb", "Bb", "Cm", "Gm", "Ab", "Eb", "D", "D"]
    names = names_a + names_b + names_a
    voice = {"Gm": "G3 Bb3 D4 G4", "Eb": "Eb3 G3 Bb3 Eb4", "D": "D3 F#3 A3 D4", "Bb": "Bb2 D3 F3 Bb3", "Cm": "C3 Eb3 G3 C4",
             "F": "F3 A3 C4 F4", "Ab": "Ab2 C3 Eb3 Ab3"}
    low = {"Gm": "G1", "Eb": "Eb2", "D": "D2", "Bb": "Bb1", "Cm": "C2", "F": "F1", "Ab": "Ab1"}
    ost = {"Gm": "G4 Bb4 D5", "Eb": "G4 Bb4 Eb5", "D": "F#4 A4 D5", "Bb": "F4 Bb4 D5", "Cm": "G4 C5 Eb5", "F": "F4 A4 C5",
           "Ab": "Ab4 C5 Eb5"}
    drum = [S.taiko(rng, 64.0, 0.9, 0.8) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    chime = lambda f, on: S.bell(f, 2.2, index=2.0, ratio=2.0)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        # 兵の足音：1拍目と3拍目の低い太鼓（ずっと。なかほどは小さく）
        for k in (0, 2):
            song.put("march", song.beat(bar, k), pick(drum)(), pan=-0.1 if k == 0 else 0.1, gain=(0.55 if sec == 1 else 0.9))
        # 行進の小太鼓（はじめと終わり）：タ・タタ・タ・タタタ
        if sec != 1:
            for k, g in ((0.0, 0.9), (1.0, 0.6), (1.5, 0.55), (2.0, 0.8), (3.0, 0.6), (3.25, 0.45), (3.5, 0.55), (3.75, 0.5)):
                song.put("snare", song.beat(bar, k), S.snare(rng, 200.0, 0.22, 1.0), pan=0.25, gain=g * (1.0 if sec == 2 else 0.8))
        # 弦の和音（低く）。なかほどは長く
        song.put("strings", song.beat(bar), S.strings(chord, song.dur(4) * 0.98, a=0.25 if sec != 1 else 0.6, r=0.5,
                                                         bright=2400.0), pan=-0.1, gain=0.75 if sec == 0 else 0.85)
        # ベース：行進は4分、なかほどは全音符
        if sec == 1:
            song.put("bass", song.beat(bar), S.bass(S.freq(low[name]), song.dur(3.8), rng, bright=420.0, kind="sine", sub=0.8))
        else:
            for k in range(4):
                song.put("bass", song.beat(bar, k), S.bass(S.freq(low[name]), song.dur(0.8), rng, bright=800.0, kind="saw", sub=0.6),
                         gain=1.0 if k % 2 == 0 else 0.75)
        # 合唱（なかほど。2小節ずつ）と、近衛の鐘（なかほどの4小節ごと）
        if sec == 1 and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord, song.dur(8) * 0.97, vowel="o", a=0.8, r=1.2), gain=0.8)
        if sec == 1 and bar % 4 == 0:
            song.put("bells", song.beat(bar), chime(S.freq(low[name]) * 8, 0), pan=0.3, gain=0.6)
        # 刻み（終わり）
        if sec == 2:
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1], 0.25, S.staccato_strings, pan=0.25, gain=0.75)
            if bar % 2 == 0:
                song.put("brass", song.beat(bar), S.brass(chord, song.dur(3.6), a=0.08, bright=2200.0), pan=-0.2, gain=0.6)
        if bar % 4 == 0 and sec != 1:
            song.put("timp", song.beat(bar), S.timpani(rng, S.freq(low[name]) * 2))
        if bar in (46, 47):
            for k in range(16):
                song.put("snare", song.beat(bar, k * 0.25), S.snare(rng, 210.0, 0.16, 1.1), pan=0.2,
                         gain=0.3 + 0.03 * k + 0.3 * (bar - 46))
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("D2") * 2, 0.6), gain=0.25 + 0.03 * k + 0.3 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 6500.0))
        if bar % 16 == 15 and bar != 47:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 5500.0))

    # 誓いの動機（金管）
    melody_a = ("G4:1 D5:1 Bb4:1.5 A4:.5 | G4:2 D4:2 | Eb5:1 D5:1 C5:1 Bb4:1 | A4:3 r:1 |"
                " G4:1 Bb4:1 D5:1 G5:1 | F5:1.5 Eb5:.5 D5:2 | C5:1 Eb5:1 G5:1 Eb5:1 | D5:3 r:1 |"
                " Eb5:1.5 D5:.5 C5:1 Bb4:1 | D5:2 Bb4:2 | C5:1 D5:1 Eb5:1 G5:1 | G5:2 D5:2 |"
                " Eb5:1 D5:1 C5:1 Bb4:1 | C5:1 Bb4:1 A4:2 | A4:1 Bb4:1 C5:1 F#4:1 | A4:3 r:1")
    # 誓いの歌（合唱。ゆっくり）
    melody_b = ("G4:2 Bb4:2 | C5:3 Bb4:1 | G4:2 Bb4:2 | D5:4 |"
                " Eb5:2 D5:2 | C5:2 Bb4:2 | A4:4 | r:4 |"
                " Bb4:2 C5:2 | D5:3 Eb5:1 | C5:2 Bb4:2 | Bb4:4 |"
                " C5:2 Eb5:2 | Eb5:2 D5:2 | D5:4 | r:4")
    horn = lambda f, on: S.brass([f], on, bright=2300.0)  # noqa: E731
    play(song, "brass", 0, melody_a, horn, pan=-0.15, gain=0.9)
    play(song, "choir", 16, melody_b, lambda f, on: S.choir([f], on, vowel="a", a=0.1, r=0.5), pan=0.1, gain=1.4)
    play(song, "lead", 16, melody_b, lambda f, on: S.flute(f, on, rng), pan=-0.2, gain=0.4, octave=1)
    play(song, "brass", 32, melody_a, horn, pan=-0.1, gain=1.0)
    play(song, "lead", 32, melody_a, lambda f, on: S.bell(f, 1.6, index=2.2, ratio=3.5), pan=0.2, gain=0.6, octave=1)
    return song, S.reverb_ir(3.4, 0.03, 6800.0, seed=31)


# ---------------------------------------------------------------- 10階 忘却の女王

def forgotten_queen():
    song = S.Song(120, 48, beats_per_bar=3, seed=110)
    rng = song.rng
    song.bus("box", -19.0, 0.65)        # オルゴール（忘れられた子守歌）
    song.bus("pad", -24.0, 0.7)         # オーロラの帳
    song.bus("strings", -22.0, 0.5)
    song.bus("choir", -21.0, 0.65)
    song.bus("harp", -23.0, 0.55)
    song.bus("bells", -25.0, 0.75)
    song.bus("bass", -21.0, 0.25)
    song.bus("brass", -21.0, 0.45)
    song.bus("timp", -19.0, 0.4)
    song.bus("ost", -24.0, 0.35)
    song.bus("riser", -28.0, 0.5)

    names_a = ["Bm", "Bm", "G", "G", "Em", "Em", "F#", "F#", "Bm", "D", "G", "A", "Em", "G", "F#", "F#"]
    names_b = ["G", "G", "D", "D", "Em", "Em", "Bm", "Bm", "G", "A", "D", "Bm", "Em", "F#", "F#", "F#"]
    names = names_a + names_b + names_a
    voice = {"Bm": "B2 D3 F#3 B3", "G": "G2 B2 D3 G3", "Em": "E3 G3 B3 E4", "F#": "F#2 A#2 C#3 F#3", "D": "D3 F#3 A3 D4",
             "A": "A2 C#3 E3 A3"}
    low = {"Bm": "B1", "G": "G1", "Em": "E2", "F#": "F#1", "D": "D2", "A": "A1"}
    harp_notes = {"Bm": "B3 D4 F#4 B4", "G": "G3 B3 D4 G4", "Em": "E4 G4 B4 E5", "F#": "F#3 A#3 C#4 F#4", "D": "D4 F#4 A4 D5",
                  "A": "A3 C#4 E4 A4"}
    ost = {"Bm": "F#4 B4 D5", "G": "G4 B4 D5", "Em": "G4 B4 E5", "F#": "F#4 A#4 C#5", "D": "F#4 A4 D5", "A": "E4 A4 C#5"}
    chime = lambda f, on: S.bell(f, 2.8, index=2.4, ratio=3.01)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        # オーロラの帳（2小節ずつ、長くゆっくり）
        if bar % 2 == 0:
            song.put("pad", song.beat(bar), S.pad(chord, song.dur(6) * 0.98, bright=1600.0, a=1.0, r=1.6), pan=-0.25, gain=0.8)
            song.put("pad", song.beat(bar, 0.5), S.pad([f * 2 for f in chord[1:]], song.dur(5.5) * 0.98, bright=2400.0, a=1.2, r=1.6),
                     pan=0.3, gain=0.45)
        # 弦（なかほどと終わり）
        if sec >= 1:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(3) * 0.98, a=0.3 if sec == 1 else 0.12, r=0.6,
                                                             bright=2600.0), pan=-0.1, gain=0.7 if sec == 1 else 0.85)
        # ベース：円舞曲の1拍目（終わりは2・3拍目にも短く）
        song.put("bass", song.beat(bar), S.bass(S.freq(low[name]), song.dur(2.6), rng, bright=520.0, kind="sine", sub=0.8))
        if sec == 2:
            for k in (1, 2):
                song.put("ost", song.beat(bar, k), S.staccato_strings(S.freq(ost[name].split()[k - 1]), song.dur(0.4)), pan=0.25,
                         gain=0.7)
        # 竪琴の分散和音（なかほど）
        if sec == 1:
            arpeggio(song, "harp", bar, harp_notes[name], [0, 1, 2, 3, 2, 1], 0.5, lambda f, on: S.pluck(f, on, bright=1.1),
                     pan=0.35, gain=0.8, pan_walk=0.1)
        # 氷の鐘（4小節ごと）と、ティンパニ（終わり）
        if bar % 4 == 0:
            song.put("bells", song.beat(bar), chime(S.freq(low[name]) * 16, 0), pan=0.4, gain=0.55)
        if sec == 2 and bar % 2 == 0:
            song.put("timp", song.beat(bar), S.timpani(rng, S.freq(low[name]) * 2, 1.8))
            song.put("brass", song.beat(bar), S.brass(chord, song.dur(5.6), a=0.1, bright=2100.0), pan=-0.2, gain=0.55)
        if bar in (46, 47):
            for k in range(12):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("F#2") * 2, 0.6), gain=0.25 + 0.04 * k + 0.3 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(6), 6500.0))
        if bar % 16 == 15 and bar != 47:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(3), 5200.0))

    # 忘れられた子守歌（オルゴール）。はじめは、ところどころ音が抜ける（記憶が欠ける）
    lullaby = ("B4:1 D5:1 F#5:1 | E5:2 D5:1 | C#5:1 D5:1 E5:1 | F#5:3 |"
               " G5:1 F#5:1 E5:1 | D5:2 B4:1 | C#5:1 A#4:1 C#5:1 | F#4:3 |"
               " B4:1 D5:1 F#5:1 | A5:2 G5:1 | F#5:1 E5:1 D5:1 | E5:3 |"
               " G5:1.5 F#5:.5 E5:1 | D5:1 C#5:1 B4:1 | A#4:1 C#5:1 E5:1 | F#5:3")
    hole = set(int(rng.integers(0, 48)) for _ in range(9))
    box = lambda f, on: S.bell(f, 1.6, index=1.6, ratio=4.0)  # noqa: E731
    t = song.beat(0)
    for i, (n, beats) in enumerate(line(lullaby)):
        if n is not None and i not in hole:
            song.put("box", t, box(S.freq(n), song.dur(beats)), pan=0.15, gain=0.85)
        t += song.dur(beats)
    play(song, "choir", 16, lullaby.replace(":1 ", ":1 ").replace("F#5:3", "F#5:3"), lambda f, on: S.choir([f], on, vowel="o", a=0.15,
                                                                                                       r=0.6), pan=-0.05, gain=1.3,
         octave=-1)
    play(song, "box", 16, lullaby, box, pan=0.2, gain=0.45)
    play(song, "brass", 32, lullaby, lambda f, on: S.brass([f], on, bright=2400.0), pan=-0.15, gain=0.85, octave=-1)
    play(song, "box", 32, lullaby, box, pan=0.2, gain=0.7)
    return song, S.reverb_ir(4.2, 0.035, 6400.0, seed=41)


def grand_borer():
    song = S.Song(144, 48, seed=111)
    rng = song.rng
    song.bus("kick", -15.0, 0.05)
    song.bus("snare", -18.5, 0.22)
    song.bus("hats", -27.0, 0.12)
    song.bus("anvil", -21.0, 0.35)       # 金床（機械の刻み）
    song.bus("boom", -21.0, 0.3)
    song.bus("steam", -26.0, 0.4)        # 蒸気の噴き出し
    song.bus("bass", -18.0, 0.03)        # 掘削の唸り
    song.bus("pad", -25.0, 0.5)
    song.bus("choir", -22.0, 0.6)
    song.bus("strings", -22.0, 0.4)
    song.bus("ost", -24.0, 0.3)
    song.bus("brass", -19.5, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.4)

    names_a = ["Cm", "Cm", "Ab", "G", "Cm", "Cm", "Fm", "G", "Cm", "Bb", "Ab", "G", "Fm", "Ab", "G", "G"]
    names_b = ["Ab", "Ab", "Fm", "Fm", "Cm", "Cm", "Db", "G", "Ab", "Bb", "Cm", "Ab", "Fm", "Db", "G", "G"]
    names = names_a + names_b + names_a
    root = {"Cm": "C2", "Ab": "Ab1", "G": "G1", "Fm": "F1", "Bb": "Bb1", "Db": "Db2"}
    voice = {"Cm": "C3 G3 C4 Eb4", "Ab": "Ab2 Eb3 Ab3 C4", "G": "G2 D3 G3 B3", "Fm": "F2 C3 F3 Ab3", "Bb": "Bb2 F3 Bb3 D4",
             "Db": "Db3 Ab3 Db4 F4"}
    ost = {"Cm": "G4 C5 Eb5", "Ab": "Ab4 C5 Eb5", "G": "G4 B4 D5", "Fm": "F4 Ab4 C5", "Bb": "F4 Bb4 D5", "Db": "F4 Ab4 Db5"}
    kick = [S.kick(rng, 1.15, 0.45, 42.0) for _ in range(3)]
    snare = [S.snare(rng, 200.0, 0.3, 1.1) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    anvil = lambda k: S.metal_hit(rng, 420.0 + 35 * (k % 3), 0.7, 7.0)  # noqa: E731

    def steam(length):
        """蒸気の噴き出し：高い音だけの吹く音が、すっと立ち上がって消える"""
        n = int(length * S.SR)
        x = S.highpass(S.noise(n, rng), 2400.0)
        t = np.arange(n) / n
        return x * (np.minimum(1.0, t * 25.0) * (1.0 - t) ** 1.6) * 0.45

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        rise = sec == 1
        # 太鼓（Bは軽く、溶岩が満ちていくように）
        if not rise:
            song.pattern("kick", pick(kick), "x..x..x.x..x..x." if sec == 2 else "x...x..x..x.x...", [bar])
            song.pattern("snare", pick(snare), "....x.......x...", [bar])
            song.pattern("hats", pick(hats), "x.x.x.x.x.x.x.x.", [bar], humanize=0.003, accent=4)
        else:
            song.pattern("kick", pick(kick), "x.......x.......", [bar])
            if bar % 4 == 3:
                song.pattern("snare", pick(snare), "........x.x.xxxx", [bar], gain=0.7)
        # 金床の刻み（機械の16分。A と終わり）
        if sec != 1:
            for step, g in ((0, 1.0), (3, 0.6), (6, 0.8), (8, 1.0), (11, 0.6), (14, 0.8)):
                song.put("anvil", song.beat(bar, step * 0.25), anvil(step), pan=-0.4 if step % 2 == 0 else 0.4, gain=g)
        if bar % 8 == 0:
            song.put("boom", song.beat(bar), S.boom(rng, 2.6, 36.0))
            song.put("anvil", song.beat(bar), S.metal_hit(rng, 160.0, 2.6, 9.0), gain=0.9)
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6000.0))
        # 蒸気（4小節ごと、裏で）
        if bar % 4 == 2:
            song.put("steam", song.beat(bar, 2.5), steam(song.dur(1.5)), pan=float(rng.uniform(-0.6, 0.6)))
        # 掘削の唸り（8分の刻みのベース。B は長くうねる）
        r = S.freq(root[name])
        if not rise:
            for step in range(8):
                f = r * (2.0 if step in (3, 7) else 1.0)
                song.put("bass", song.beat(bar, step * 0.5), S.bass(f, song.dur(0.42), kind="saw", bright=820.0, sub=0.7),
                         gain=1.0 if step % 2 == 0 else 0.8)
        else:
            song.put("bass", song.beat(bar), S.bass(r, song.dur(3.9), kind="saw", bright=420.0, sub=0.9, r=0.5))
        # 和音（Bは低いパッドと合唱が上がっていく）
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4) * 0.98, bright=1200.0 + (600.0 if rise else 0.0)))
        if rise and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord[1:], song.dur(7.6), vowel="a", a=0.4, r=0.8), pan=-0.1,
                     gain=0.55 + 0.03 * (bar - 16))
        if sec == 2:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4) * 0.98, a=0.08, bright=3000.0), gain=0.8)
            for k in range(4):
                song.put("ost", song.beat(bar, k + 0.5), S.staccato_strings(S.freq(ost[name].split()[k % 3]), song.dur(0.35)),
                         pan=0.25, gain=0.7)
        if sec == 2 and bar % 2 == 0:
            song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.6))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("G2") * 2, 0.5), gain=0.25 + 0.03 * k)
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 7000.0))

    # 掘れ・掘れの動機（金管）。A ははじめに、終わりははっきりと
    motif = ("C4:1.5 C4:.5 Eb4:1 G4:1 | F4:1.5 Eb4:.5 D4:2 | C4:1.5 C4:.5 Eb4:1 Ab4:1 | G4:3 r:1 |"
             " Ab4:1.5 G4:.5 F4:1 Eb4:1 | D4:1.5 Eb4:.5 F4:2 | G4:1 Ab4:1 B3:1 D4:1 | C4:3 r:1 |"
             " C5:1.5 B4:.5 C5:1 G4:1 | Ab4:1.5 G4:.5 F4:2 | Eb4:1 F4:1 G4:1 Ab4:1 | G4:4 |"
             " Ab4:1 G4:1 F4:1 Eb4:1 | D4:1 Eb4:1 F4:1 D4:1 | B3:1 D4:1 F4:1 Ab4:1 | G4:4")
    horn = lambda f, on: S.brass([f, f * 1.5], on, bright=2000.0, a=0.04)  # noqa: E731
    play(song, "brass", 0, motif, horn, pan=-0.15, gain=0.75, octave=-1)
    play(song, "choir", 16, motif, lambda f, on: S.choir([f], on, vowel="o", a=0.2, r=0.6), pan=0.05, gain=1.1, octave=-1)
    play(song, "brass", 32, motif, lambda f, on: S.brass([f, f * 2], on, bright=2600.0), pan=-0.1, gain=0.9, octave=-1)
    return song, S.reverb_ir(2.6, 0.025, 6000.0, seed=43)


def forgeheart():
    """12階の炉心の巨人（12月1日）：大工房の金床。二つの槌が左右で打ち交わす「二人打ち」の刻み（左の拍・右の裏拍）と、
    4小節ごとに二つがそろう一打。Dの短調。Bは炉の暴走（低い合唱と、走る弦）。終わりは金管の動機を合唱が受ける"""
    song = S.Song(132, 48, seed=121)
    rng = song.rng
    song.bus("kick", -15.0, 0.05)
    song.bus("snare", -18.5, 0.22)
    song.bus("hats", -27.0, 0.12)
    song.bus("anvil_l", -21.0, 0.35)     # 左の槌
    song.bus("anvil_r", -21.0, 0.35)     # 右の槌
    song.bus("boom", -21.0, 0.3)
    song.bus("bass", -18.0, 0.03)
    song.bus("pad", -25.0, 0.5)
    song.bus("choir", -22.0, 0.6)
    song.bus("strings", -22.0, 0.4)
    song.bus("ost", -24.0, 0.3)
    song.bus("brass", -19.5, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.4)

    names_a = ["Dm", "Dm", "Bb", "C", "Dm", "Dm", "Gm", "A", "Dm", "F", "Bb", "A", "Gm", "Bb", "A", "A"]
    names_b = ["Bb", "Bb", "Gm", "Gm", "Dm", "Dm", "Eb", "A", "Bb", "C", "Dm", "Bb", "Gm", "Eb", "A", "A"]
    names = names_a + names_b + names_a
    root = {"Dm": "D2", "Bb": "Bb1", "C": "C2", "Gm": "G1", "A": "A1", "F": "F1", "Eb": "Eb2"}
    voice = {"Dm": "D3 A3 D4 F4", "Bb": "Bb2 F3 Bb3 D4", "C": "C3 G3 C4 E4", "Gm": "G2 D3 G3 Bb3", "A": "A2 E3 A3 C#4",
             "F": "F2 C3 F3 A3", "Eb": "Eb3 Bb3 Eb4 G4"}
    ost = {"Dm": "A4 D5 F5", "Bb": "Bb4 D5 F5", "C": "G4 C5 E5", "Gm": "G4 Bb4 D5", "A": "A4 C#5 E5", "F": "A4 C5 F5",
           "Eb": "G4 Bb4 Eb5"}
    kick = [S.kick(rng, 1.15, 0.45, 44.0) for _ in range(3)]
    snare = [S.snare(rng, 210.0, 0.3, 1.1) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    left = lambda k: S.metal_hit(rng, 520.0 + 20 * (k % 2), 0.8, 7.5)  # noqa: E731
    right = lambda k: S.metal_hit(rng, 690.0 + 25 * (k % 2), 0.7, 7.0)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        storm = sec == 1
        # 太鼓
        if not storm:
            song.pattern("kick", pick(kick), "x...x...x...x..." if sec == 0 else "x..x..x.x..x..x.", [bar])
            song.pattern("snare", pick(snare), "....x.......x...", [bar])
            song.pattern("hats", pick(hats), "..x...x...x...x.", [bar], humanize=0.003, accent=4)
        else:
            song.pattern("kick", pick(kick), "x.......x.......", [bar])
            if bar % 4 == 3:
                song.pattern("snare", pick(snare), "........x.x.xxxx", [bar], gain=0.7)
        # 二人打ち：左の槌は表の拍、右の槌は裏の拍で打ち交わす。4小節目の頭で、二つがそろう
        if not storm or bar % 2 == 0:
            for beat in range(4):
                song.put("anvil_l", song.beat(bar, beat), left(beat), pan=-0.55, gain=1.0 if beat % 2 == 0 else 0.75)
                song.put("anvil_r", song.beat(bar, beat + 0.5), right(beat), pan=0.55, gain=0.85)
        if bar % 4 == 3:
            song.put("anvil_l", song.beat(bar, 3.75), left(0), pan=-0.3, gain=1.1)
            song.put("anvil_r", song.beat(bar, 3.75), right(0), pan=0.3, gain=1.1)
        if bar % 8 == 0:
            song.put("boom", song.beat(bar), S.boom(rng, 2.6, 38.0))
            song.put("anvil_l", song.beat(bar), S.metal_hit(rng, 180.0, 2.8, 9.0), pan=-0.2, gain=0.9)
            song.put("anvil_r", song.beat(bar), S.metal_hit(rng, 240.0, 2.6, 9.0), pan=0.2, gain=0.8)
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6000.0))
        # ベース（8分。B は長くうねる）
        r = S.freq(root[name])
        if not storm:
            for step in range(8):
                f = r * (2.0 if step in (3, 6) else 1.0)
                song.put("bass", song.beat(bar, step * 0.5), S.bass(f, song.dur(0.42), kind="saw", bright=760.0, sub=0.7),
                         gain=1.0 if step % 2 == 0 else 0.8)
        else:
            song.put("bass", song.beat(bar), S.bass(r, song.dur(3.9), kind="saw", bright=420.0, sub=0.9, r=0.5))
        # 和音
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4) * 0.98, bright=1100.0 + (700.0 if storm else 0.0)))
        if storm and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord[1:], song.dur(7.6), vowel="a", a=0.4, r=0.8), pan=-0.1,
                     gain=0.55 + 0.03 * (bar - 16))
        if storm:
            for k in range(8):
                song.put("ost", song.beat(bar, k * 0.5), S.staccato_strings(S.freq(ost[name].split()[k % 3]), song.dur(0.3)),
                         pan=-0.25 if k % 2 == 0 else 0.25, gain=0.6)
        if sec == 2:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4) * 0.98, a=0.08, bright=3000.0), gain=0.8)
        if sec == 2 and bar % 2 == 0:
            song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.6))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("A2") * 2, 0.5), gain=0.25 + 0.03 * k)
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 7000.0))

    # 打て・刻めの動機（金管）。二つの句が呼び交わす
    motif = ("D4:1 F4:1 A4:1.5 G4:.5 | F4:1 E4:1 D4:2 | D4:1 F4:1 Bb4:1.5 A4:.5 | A4:3 r:1 |"
             " Bb4:1 A4:1 G4:1 F4:1 | E4:1 F4:1 G4:2 | A4:1 Bb4:1 C#4:1 E4:1 | D4:3 r:1 |"
             " D5:1.5 C5:.5 A4:1 F4:1 | G4:1.5 F4:.5 E4:2 | F4:1 G4:1 A4:1 Bb4:1 | A4:4 |"
             " Bb4:1 A4:1 G4:1 F4:1 | E4:1 F4:1 G4:1 E4:1 | C#4:1 E4:1 G4:1 Bb4:1 | A4:4")
    horn = lambda f, on: S.brass([f, f * 1.5], on, bright=2000.0, a=0.04)  # noqa: E731
    play(song, "brass", 0, motif, horn, pan=-0.15, gain=0.75, octave=-1)
    play(song, "choir", 16, motif, lambda f, on: S.choir([f], on, vowel="o", a=0.2, r=0.6), pan=0.05, gain=1.1, octave=-1)
    play(song, "brass", 32, motif, lambda f, on: S.brass([f, f * 2], on, bright=2600.0), pan=-0.1, gain=0.9, octave=-1)
    return song, S.reverb_ir(2.4, 0.025, 6000.0, seed=47)


def archivist():
    """13階の記録管理機（12月1日）：大記録庫。16分の分散和音（記録を一枚ずつ読む機械）と、時計の刻み（拍子木と金属の針）。
    嬰ヘ短調・4拍子・128。Bは全削除の秒読み：鐘が4小節ごとに3・2・1と数を落とし、合唱と走る弦がせり上がる。
    終わりは金管の「索引の動機」を合唱が受け、分散和音が戻る"""
    song = S.Song(128, 48, seed=131)
    rng = song.rng
    song.bus("kick", -15.5, 0.05)
    song.bus("snare", -19.0, 0.22)
    song.bus("hats", -27.5, 0.12)
    song.bus("tick", -24.0, 0.2)          # 拍子木（時計の刻み）
    song.bus("needle", -27.0, 0.25)       # 金属の針（裏拍）
    song.bus("bass", -18.5, 0.03)
    song.bus("pad", -25.0, 0.5)
    song.bus("arp", -24.0, 0.3, echo_beats=0.75, echo_fb=0.3)   # 読みとりの分散和音
    song.bus("bell", -21.0, 0.6)
    song.bus("choir", -22.0, 0.6)
    song.bus("strings", -22.0, 0.4)
    song.bus("ost", -24.5, 0.3)
    song.bus("brass", -19.5, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.4)

    names_a = ["F#m", "F#m", "D", "E", "F#m", "F#m", "Bm", "C#", "F#m", "A", "D", "C#", "Bm", "D", "C#", "C#"]
    names_b = ["D", "D", "Bm", "Bm", "F#m", "F#m", "G", "C#", "D", "E", "F#m", "D", "Bm", "G", "C#", "C#"]
    names = names_a + names_b + names_a
    root = {"F#m": "F#1", "D": "D2", "E": "E2", "Bm": "B1", "C#": "C#2", "A": "A1", "G": "G1"}
    voice = {"F#m": "F#3 C#4 F#4 A4", "D": "D3 A3 D4 F#4", "E": "E3 B3 E4 G#4", "Bm": "B2 F#3 B3 D4",
             "C#": "C#3 G#3 C#4 E#4", "A": "A2 E3 A3 C#4", "G": "G2 D3 G3 B3"}
    arp = {"F#m": "F#4 A4 C#5 F#5", "D": "F#4 A4 D5 F#5", "E": "G#4 B4 E5 G#5", "Bm": "F#4 B4 D5 F#5",
           "C#": "G#4 C#5 E#5 G#5", "A": "E4 A4 C#5 E5", "G": "G4 B4 D5 G5"}
    kick = [S.kick(rng, 1.1, 0.45, 46.0) for _ in range(3)]
    snare = [S.snare(rng, 230.0, 0.28, 1.2) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        count = sec == 1
        # 太鼓（Bは秒読み：太鼓は軽く、拍子木が前に出る）
        if not count:
            song.pattern("kick", pick(kick), "x.....x...x....." if sec == 0 else "x.....x.x.x...x.", [bar])
            song.pattern("snare", pick(snare), "....x.......x...", [bar])
            song.pattern("hats", pick(hats), "x.x.x.x.x.x.x.x.", [bar], humanize=0.003, accent=2)
        else:
            song.pattern("kick", pick(kick), "x.......x.......", [bar])
            if bar % 4 == 3:
                song.pattern("snare", pick(snare), "........x.x.xxxx", [bar], gain=0.7)
        # 時計の刻み：拍子木は表の拍、金属の針は裏拍（Bは、拍子木が拍ごとに強く鳴る）
        for beat in range(4):
            song.put("tick", song.beat(bar, beat), S.woodblock(rng, 1250.0 if beat == 0 else 980.0, 0.1),
                     pan=-0.35, gain=(1.0 if count else 0.7) * (1.15 if beat == 0 else 1.0))
            song.put("needle", song.beat(bar, beat + 0.5), S.metal_hit(rng, 2400.0, 0.18, 3.0), pan=0.4, gain=0.6)
        # 読みとりの分散和音（16分。Bの秒読みの間は、半分の小節だけ）
        notes = arp[name].split()
        steps = 16 if not count else (16 if bar % 2 == 0 else 8)
        for k in range(steps):
            f = S.freq(notes[(k * 3 + bar) % 4] if k % 4 else notes[0])
            song.put("arp", song.beat(bar, k * 0.25), S.arp_synth(f, song.dur(0.22), bright=3600.0),
                     pan=-0.3 if k % 2 == 0 else 0.3, gain=0.75 if k % 4 else 0.95)
        # 秒読みの鐘：4小節ごとに、3つ・2つ・1つと数を落とす（Bのはじめの12小節）。最後の4小節は鐘がそろって鳴る
        if count and bar % 4 == 0 and bar < 28:
            n = 3 - (bar - 16) // 4
            for k in range(n):
                song.put("bell", song.beat(bar, k * 1.0), S.bell(S.freq("C#5"), 2.4), gain=0.9)
        if count and bar == 28:
            for k in range(4):
                song.put("bell", song.beat(bar, k * 1.0), S.bell(S.freq("F#4") * (1.0 if k % 2 == 0 else 1.5), 2.8), gain=1.0)
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6500.0))
        # ベース（8分。Bは長くうねる）
        r = S.freq(root[name])
        if not count:
            for step in range(8):
                f = r * (2.0 if step in (3, 7) else 1.0)
                song.put("bass", song.beat(bar, step * 0.5), S.bass(f, song.dur(0.42), kind="saw", bright=820.0, sub=0.7),
                         gain=1.0 if step % 2 == 0 else 0.8)
        else:
            song.put("bass", song.beat(bar), S.bass(r, song.dur(3.9), kind="saw", bright=460.0, sub=0.9, r=0.5))
        # 和音
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4) * 0.98, bright=1200.0 + (600.0 if count else 0.0)))
        if count and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord[1:], song.dur(7.6), vowel="o", a=0.4, r=0.8), pan=-0.1,
                     gain=0.55 + 0.03 * (bar - 16))
        if count:
            o = voice[name].split()[1:]
            for k in range(8):
                song.put("ost", song.beat(bar, k * 0.5), S.staccato_strings(S.freq(o[k % 3]) * 2, song.dur(0.3)),
                         pan=-0.25 if k % 2 == 0 else 0.25, gain=0.55 + 0.02 * (bar - 16))
        if sec == 2:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4) * 0.98, a=0.08, bright=3000.0), gain=0.8)
        if sec == 2 and bar % 2 == 0:
            song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.6))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("C#2") * 2, 0.5), gain=0.25 + 0.03 * k)
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 7000.0))

    # 索引の動機（金管）：同じ音を三つ並べてから上へ（記録を一枚ずつめくる）。二つ目の句は下へ戻る
    motif = ("F#4:.5 F#4:.5 F#4:.5 A4:.5 C#5:2 | B4:1 A4:1 G#4:2 | F#4:.5 F#4:.5 F#4:.5 A4:.5 D5:2 | C#5:3 r:1 |"
             " D5:1 C#5:1 B4:1 A4:1 | G#4:1 A4:1 B4:2 | A4:1 B4:1 C#5:1 E#4:1 | F#4:3 r:1 |"
             " A5:1.5 G#5:.5 F#5:1 C#5:1 | D5:1.5 C#5:.5 B4:2 | C#5:1 D5:1 E5:1 F#5:1 | E#5:4 |"
             " F#5:1 E5:1 D5:1 C#5:1 | B4:1 C#5:1 D5:1 B4:1 | G#4:1 B4:1 D5:1 E#5:1 | F#5:4")
    horn = lambda f, on: S.brass([f, f * 1.5], on, bright=2100.0, a=0.04)  # noqa: E731
    play(song, "brass", 0, motif, horn, pan=-0.15, gain=0.72, octave=-1)
    play(song, "choir", 16, motif, lambda f, on: S.choir([f], on, vowel="a", a=0.2, r=0.6), pan=0.05, gain=1.05, octave=-1)
    play(song, "brass", 32, motif, lambda f, on: S.brass([f, f * 2], on, bright=2700.0), pan=-0.1, gain=0.88, octave=-1)
    return song, S.reverb_ir(2.6, 0.03, 6500.0, seed=53)


def chorus():
    """14階の同期体の集合（12月1日）：同期実験場。たくさんの声がひとつの旋律を同時に歌う合唱と、心臓の鼓動のような太鼓（どん・どん）、
    同期の脈を打つ分散和音、遠い警報の鐘。ホ短調・4拍子・116。Bは分裂：声が二つに分かれて、半小節ずれて追いかけあう（輪唱）。
    Cは全員同期の儀：声がひとつに戻り、警報の鐘と金管がせり上がる。終わりは、ひとつの声が細くほどけていく"""
    song = S.Song(116, 48, seed=141)
    rng = song.rng
    song.bus("kick", -14.5, 0.06)
    song.bus("snare", -20.0, 0.25)
    song.bus("hats", -28.0, 0.12)
    song.bus("bass", -18.5, 0.03)
    song.bus("pad", -24.5, 0.55)
    song.bus("arp", -25.0, 0.35, echo_beats=0.75, echo_fb=0.35)   # 同期の脈
    song.bus("choir", -20.5, 0.65)
    song.bus("choir2", -22.5, 0.65)                                # 分かれた声（輪唱）
    song.bus("bell", -22.0, 0.6)
    song.bus("strings", -22.5, 0.45)
    song.bus("brass", -20.0, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.4)

    names_a = ["Em", "Em", "C", "D", "Em", "Em", "Am", "B", "Em", "G", "C", "B", "Am", "C", "B", "B"]
    names_b = ["C", "C", "Am", "Am", "Em", "Em", "F", "B", "C", "D", "Em", "C", "Am", "F", "B", "B"]
    names = names_a + names_b + names_a
    root = {"Em": "E1", "C": "C2", "D": "D2", "Am": "A1", "B": "B1", "G": "G1", "F": "F1"}
    voice = {"Em": "E3 B3 E4 G4", "C": "C3 G3 C4 E4", "D": "D3 A3 D4 F#4", "Am": "A2 E3 A3 C4", "B": "B2 F#3 B3 D#4",
             "G": "G2 D3 G3 B3", "F": "F2 C3 F3 A3"}
    arp = {"Em": "E4 G4 B4 E5", "C": "E4 G4 C5 E5", "D": "F#4 A4 D5 F#5", "Am": "E4 A4 C5 E5", "B": "F#4 B4 D#5 F#5",
           "G": "G4 B4 D5 G5", "F": "F4 A4 C5 F5"}
    kick = [S.kick(rng, 1.15, 0.5, 44.0) for _ in range(3)]
    snare = [S.snare(rng, 210.0, 0.3, 1.1) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        split = sec == 1
        # 心臓の鼓動（どん・どん）。Cは、鼓動が速くなる
        heart = "x..x............" if sec == 0 else "x..x....x..x...." if split else "x..x..x.x..x..x."
        song.pattern("kick", pick(kick), heart, [bar])
        if sec != 0 or bar % 2 == 1:
            song.pattern("snare", pick(snare), "....x.......x..." if sec != 2 else "....x.......x.x.", [bar], gain=0.8)
        if sec != 0:
            song.pattern("hats", pick(hats), "x.x.x.x.x.x.x.x.", [bar], humanize=0.003, accent=2)
        # 同期の脈（8分の分散和音。Bは左右に分かれて、ずれる）
        notes = arp[name].split()
        for k in range(8):
            f = S.freq(notes[(k + bar) % 4])
            pan = (-0.45 if k % 2 == 0 else 0.45) if split else (-0.15 if k % 2 == 0 else 0.15)
            song.put("arp", song.beat(bar, k * 0.5 + (0.25 if split and k % 2 else 0.0)), S.arp_synth(f, song.dur(0.4), bright=3000.0),
                     pan=pan, gain=0.8 if k % 4 else 1.0)
        # ベース
        r = S.freq(root[name])
        for step in range(4):
            song.put("bass", song.beat(bar, step), S.bass(r * (2.0 if step == 3 else 1.0), song.dur(0.9), kind="saw", bright=620.0, sub=0.8),
                     gain=1.0 if step == 0 else 0.8)
        # 和音と、たくさんの声の「う」（Aはそろって、Bは二つに分かれて左右から）
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4) * 0.98, bright=1300.0 + (500.0 if sec == 2 else 0.0)))
        if bar % 2 == 0:
            if split:
                song.put("choir", song.beat(bar), S.choir(chord[1:], song.dur(7.6), vowel="u", a=0.5, r=0.8), pan=-0.4, gain=0.6)
                song.put("choir2", song.beat(bar, 2.0), S.choir(chord[:3], song.dur(7.0), vowel="u", a=0.5, r=0.8), pan=0.4, gain=0.55)
            else:
                song.put("choir", song.beat(bar), S.choir(chord[1:], song.dur(7.6), vowel="u", a=0.5, r=0.8), pan=0.0,
                         gain=0.55 if sec == 0 else 0.75)
        # 遠い警報の鐘（Cは2小節ごと。高い音と、その半音上がぶつかる）
        if sec == 2 and bar % 2 == 0:
            song.put("bell", song.beat(bar), S.bell(S.freq("B5"), 2.2), gain=0.7, pan=-0.3)
            song.put("bell", song.beat(bar, 0.5), S.bell(S.freq("C6"), 2.0), gain=0.6, pan=0.3)
        if sec == 2:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4) * 0.98, a=0.1, bright=3200.0), gain=0.8)
            if bar % 2 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.6))
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6000.0))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("B1") * 2, 0.5), gain=0.25 + 0.03 * k)

    # ひとつの声の旋律（同じ音で始まり、上へ伸びて、ため息のように下りる）。Bは半小節おくれて、もうひとつの声が追う（輪唱）
    motif = ("E4:1 E4:1 G4:1 B4:1 | A4:1.5 G4:.5 F#4:2 | E4:1 G4:1 B4:1 E5:1 | D#5:3 r:1 |"
             " C5:1 B4:1 A4:1 G4:1 | F#4:1 G4:1 A4:2 | B4:1 A4:1 G4:1 F#4:1 | E4:3 r:1 |"
             " G4:1 B4:1 E5:1.5 D5:.5 | C5:1.5 B4:.5 A4:2 | B4:1 C5:1 D#5:1 F#5:1 | E5:4 |"
             " D5:1 C5:1 B4:1 A4:1 | G4:1 A4:1 B4:1 G4:1 | F#4:1 A4:1 C5:1 D#5:1 | E5:4")
    play(song, "choir", 0, motif, lambda f, on: S.choir([f, f * 2], on, vowel="a", a=0.15, r=0.5), pan=0.0, gain=0.95, octave=-1)
    play(song, "choir", 16, motif, lambda f, on: S.choir([f], on, vowel="a", a=0.15, r=0.5), pan=-0.35, gain=0.95, octave=-1)
    play(song, "choir2", 16.5, motif, lambda f, on: S.choir([f], on, vowel="o", a=0.15, r=0.5), pan=0.35, gain=0.9, octave=-1)
    play(song, "choir", 32, motif, lambda f, on: S.choir([f, f * 2], on, vowel="a", a=0.12, r=0.5), pan=0.0, gain=1.05, octave=-1)
    play(song, "brass", 32, motif, lambda f, on: S.brass([f, f * 1.5], on, bright=2400.0), pan=-0.1, gain=0.7, octave=-1)
    return song, S.reverb_ir(3.0, 0.03, 6000.0, seed=59)


def executor():
    """15階の断絶の執行者（12月1日）：異界観測環の下。白い大鋏の「ちょきん」（金属の短い打撃と、はじく弦）が拍の頭を断ち、低い弦の刻みと、
    平らな合唱の一音。ニ短調・4拍子・132。Aは執行（鋏の刻みと、旋律）。Bは名を奪う：旋律の音が、ひとつずつ白く抜けていき（鳴らない）、
    残った音だけを鐘がこだまで返す。Cは全断絶と絆：一拍ごとにすべての音が断ち切られて途切れ（各小節の4拍めは無音）、二つの声が
    同じ旋律を半拍のずれから少しずつ寄せて、最後の4小節でぴたりと重なる（結び直し）。金管とティンパニ"""
    song = S.Song(132, 48, seed=151)
    rng = song.rng
    song.bus("kick", -14.5, 0.06)
    song.bus("snip", -19.0, 0.3)                                   # 大鋏の「ちょきん」
    song.bus("snare", -20.0, 0.25)
    song.bus("hats", -28.5, 0.12)
    song.bus("bass", -18.5, 0.03)
    song.bus("ostinato", -23.0, 0.35)                              # 低い弦の刻み
    song.bus("pad", -25.0, 0.55)
    song.bus("choir", -20.5, 0.65)
    song.bus("choir2", -22.0, 0.65)                                # 結び直すもうひとつの声
    song.bus("bell", -22.5, 0.55, echo_beats=0.75, echo_fb=0.4)   # 抜けた音のこだま
    song.bus("strings", -22.5, 0.45)
    song.bus("brass", -20.0, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.4)

    names_a = ["Dm", "Dm", "Bb", "A", "Dm", "Dm", "Gm", "A", "Dm", "F", "Bb", "A", "Gm", "Bb", "A", "A"]
    names_b = ["Bb", "Bb", "Gm", "Gm", "Dm", "Dm", "Eb", "A", "Bb", "C", "Dm", "Bb", "Gm", "Eb", "A", "A"]
    names = names_a + names_b + names_a
    root = {"Dm": "D2", "Bb": "Bb1", "A": "A1", "Gm": "G1", "F": "F1", "C": "C2", "Eb": "Eb2"}
    voice = {"Dm": "D3 A3 D4 F4", "Bb": "Bb2 F3 Bb3 D4", "A": "A2 E3 A3 C#4", "Gm": "G2 D3 G3 Bb3", "F": "F2 C3 F3 A3",
             "C": "C3 G3 C4 E4", "Eb": "Eb3 Bb3 Eb4 G4"}
    kick = [S.kick(rng, 1.2, 0.45, 46.0) for _ in range(3)]
    snare = [S.snare(rng, 230.0, 0.28, 1.2) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    snips = [S.metal_hit(rng, 1400.0 + 120.0 * k, 0.22, 9.0) for k in range(3)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        cut = sec == 2 and bar < 44          # 全断絶：4拍めは、すべて断ち切られて無音
        # 鋏の「ちょきん」（拍の頭）。Cは裏拍にも
        snip_pat = "x...x...x...x..." if sec != 2 else "x.x.x.x.x.x....."
        song.pattern("snip", pick(snips), snip_pat, [bar], gain=0.9)
        song.pattern("kick", pick(kick), "x.....x...x....." if sec == 0 else "x.....x.x.x....." if sec == 1 else "x..x..x.x.x.....", [bar])
        if sec != 0 or bar % 2 == 1:
            song.pattern("snare", pick(snare), "....x.......x..." if not cut else "....x...........", [bar], gain=0.8)
        if sec != 0:
            song.pattern("hats", pick(hats), "x.x.x.x.x.x.x.x." if not cut else "x.x.x.x.x.x.....", [bar], humanize=0.003, accent=2)
        # 低い弦の刻み（8分。Cは4拍めで断ち切られる）
        r = S.freq(root[name])
        for k in range(8):
            if cut and k >= 6:
                continue
            song.put("ostinato", song.beat(bar, k * 0.5), S.staccato_strings(r * (4.0 if k % 2 else 2.0), song.dur(0.42), bright=2600.0),
                     pan=-0.2 if k % 2 else 0.2, gain=0.9 if k % 4 == 0 else 0.7)
        for step in range(4):
            if cut and step == 3:
                continue
            song.put("bass", song.beat(bar, step), S.bass(r * (1.5 if step == 2 else 1.0), song.dur(0.85), kind="saw", bright=560.0, sub=0.85),
                     gain=1.0 if step == 0 else 0.8)
        # 和音と、平らな合唱の一音（「う」。2小節ごと）
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(3.0 if cut else 4.0) * 0.98, bright=1200.0 + (400.0 if sec == 2 else 0.0)))
        if bar % 2 == 0 and sec != 2:
            song.put("choir", song.beat(bar), S.choir(chord[1:3], song.dur(7.6), vowel="u", a=0.4, r=0.8), pan=0.0,
                     gain=0.55 if sec == 0 else 0.45)
        if sec == 2:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(3.0 if cut else 4.0) * 0.98, a=0.08, bright=3200.0), gain=0.8)
            if bar % 2 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.4))
        if bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6500.0))
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("A1") * 2, 0.5), gain=0.25 + 0.03 * k)

    # 執行の旋律（同じ音を三度断ち、上へ跳んで、半音で下りる）
    motif = ("D4:1 D4:.5 D4:.5 A4:2 | Bb4:1 A4:1 G4:1 F4:1 | E4:1 F4:1 G4:1 A4:1 | A4:3 r:1 |"
             " D5:1 C5:1 Bb4:1 A4:1 | G4:1.5 F4:.5 E4:2 | F4:1 G4:1 A4:1 C#5:1 | D5:3 r:1 |"
             " F5:1 E5:1 D5:1.5 C5:.5 | Bb4:1.5 A4:.5 G4:2 | A4:1 Bb4:1 C#5:1 E5:1 | D5:4 |"
             " Bb4:1 A4:1 G4:1 F4:1 | E4:1 F4:1 G4:1 E4:1 | C#4:1 E4:1 G4:1 Bb4:1 | A4:4")
    notes = line(motif)
    # A：合唱と金管で、はっきりと
    play(song, "choir", 0, motif, lambda f, on: S.choir([f, f * 2], on, vowel="a", a=0.12, r=0.45), pan=0.0, gain=0.95, octave=-1)
    # B：名を奪う。旋律の音が、ひとつずつ抜けていく（抜けた音は鳴らさず、残った音を鐘がこだまで返す）
    t = song.beat(16)
    for k, (n, beats) in enumerate(notes):
        if n is not None:
            f = S.freq(S.midi(n) - 12)
            lost = hsh_drop(k, 16)
            if not lost:
                song.put("choir", t, S.choir([f], song.dur(beats) * 0.9, vowel="o", a=0.15, r=0.5), pan=-0.1, gain=0.9)
                song.put("bell", t, S.bell(f * 2, 1.6), gain=0.45, pan=0.25)
        t += song.dur(beats)
    # C：全断絶と絆。もうひとつの声が、半拍おくれから少しずつ寄せて、最後の4小節で重なる
    play(song, "choir", 32, motif, lambda f, on: S.choir([f, f * 2], on, vowel="a", a=0.1, r=0.45), pan=-0.3, gain=1.0, octave=-1)
    t = song.beat(32)
    total = sum(b for _, b in notes)
    acc = 0.0
    for n, beats in notes:
        lag = max(0.0, 0.5 * (1.0 - acc / (total - 16.0))) if acc < total - 16.0 else 0.0
        if n is not None:
            f = S.freq(S.midi(n) - 12)
            song.put("choir2", t + song.dur(lag), S.choir([f], song.dur(beats) * 0.9, vowel="o", a=0.1, r=0.45), pan=0.3, gain=0.9)
        t += song.dur(beats)
        acc += beats
    play(song, "brass", 40, " ".join(motif.split("|")[8:]), lambda f, on: S.brass([f, f * 1.5], on, bright=2500.0), pan=0.0, gain=0.75,
         octave=-1)
    return song, S.reverb_ir(2.6, 0.03, 6500.0, seed=61)


def heaven_wing():
    """16階の天門の双翼（12月6日）：天空の回廊の止まり木。ヘ短調・4拍子・140。Aは掛け合い：白の翼アルエ（金管。左）と灰の翼ルエ
    （笛。右）が、2小節ずつ旋律を受け渡す。竪琴の分散和音と、4小節ごとに吹き抜ける風。Bは天風と呼び戻しの歌：太鼓は半分の速さ、
    合唱がゆっくり歌い、笛が1拍おくれのこだまで追う。24〜27小節は片方の翼が墜ちたように、太鼓も金管も黙り、風と合唱と竪琴だけ。
    28小節からティンパニとタムがせり上がり、金管が戻る（蘇り）。Cは比翼：金管と笛が同じ旋律を、同じ拍で重ねる。弦の刻みとティンパニ"""
    song = S.Song(140, 48, seed=161)
    rng = song.rng
    song.bus("kick", -14.5, 0.06)
    song.bus("snare", -20.0, 0.25)
    song.bus("hats", -28.5, 0.12)
    song.bus("toms", -21.0, 0.3)
    song.bus("bass", -19.0, 0.03)
    song.bus("harp", -24.0, 0.45, echo_beats=0.75, echo_fb=0.3)
    song.bus("pad", -26.0, 0.55)
    song.bus("strings", -23.0, 0.45)
    song.bus("ostinato", -23.5, 0.35)
    song.bus("choir", -20.5, 0.65)
    song.bus("brass", -19.5, 0.35)                                  # 白の翼アルエ（左）
    song.bus("flute", -20.5, 0.45, echo_beats=1.0, echo_fb=0.25)    # 灰の翼ルエ（右）
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -26.0, 0.4)

    names_a = ["Fm", "Fm", "Db", "Eb", "Fm", "Fm", "Db", "C", "Fm", "Ab", "Db", "Eb", "Bbm", "Db", "C", "C"]
    names_b = ["Db", "Db", "Bbm", "Bbm", "Fm", "Fm", "Eb", "Eb", "Db", "Eb", "Fm", "Db", "Bbm", "Ab", "C", "C"]
    names = names_a + names_b + names_a
    root = {"Fm": "F1", "Db": "Db2", "Eb": "Eb2", "C": "C2", "Bbm": "Bb1", "Ab": "Ab1"}
    voice = {"Fm": "F2 C3 F3 Ab3", "Db": "Db2 Ab2 Db3 F3", "Eb": "Eb2 Bb2 Eb3 G3", "C": "C2 G2 C3 E3", "Bbm": "Bb1 F2 Bb2 Db3",
             "Ab": "Ab1 Eb2 Ab2 C3"}
    arp = {"Fm": "F4 Ab4 C5 F5", "Db": "Db4 F4 Ab4 Db5", "Eb": "Eb4 G4 Bb4 Eb5", "C": "C4 E4 G4 C5", "Bbm": "Bb3 Db4 F4 Bb4",
           "Ab": "Ab3 C4 Eb4 Ab4"}
    kick = [S.kick(rng, 1.15, 0.45, 48.0) for _ in range(3)]
    snare = [S.snare(rng, 210.0, 0.3, 1.1) for _ in range(3)]
    hats = [S.hat(rng) for _ in range(4)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    harp = lambda f, on: S.pluck(f, on, bright=1.2, decay=2.6)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        fallen = sec == 1 and 24 <= bar < 28        # 片方の翼が墜ちた：太鼓と金管が黙る
        half = sec == 1 and bar < 24                 # 天風：太鼓は半分の速さ
        rising = sec == 1 and bar >= 28              # 蘇り：せり上がる
        r = S.freq(root[name])
        if sec != 1:
            song.pattern("kick", pick(kick), "x.....x...x....." if sec == 0 else "x..x..x.x.x.....", [bar])
            song.pattern("snare", pick(snare), "....x.......x...", [bar], gain=0.85)
            song.pattern("hats", pick(hats), "x.x.x.x.x.x.x.x." if sec == 0 else "xxxxxxxxxxxxxxxx", [bar], humanize=0.003, accent=2,
                         gain=1.0 if sec == 0 else 0.7)
        elif half:
            song.pattern("kick", pick(kick), "x.......x.......", [bar])
            song.pattern("snare", pick(snare), "........x.......", [bar], gain=0.75)
            song.pattern("hats", lambda: S.shaker(rng), "x.x.x.x.x.x.x.x.", [bar], gain=0.6)
        elif rising:
            for k in range(4 * (bar - 27)):
                song.put("toms", song.beat(bar, k * (4.0 / (4 * (bar - 27)))), S.tom(rng, 120.0 - 10.0 * (k % 3), 0.4),
                         pan=-0.3 if k % 2 else 0.3, gain=0.5 + 0.05 * k)
            song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.6), gain=0.8)
        elif bar == 24:
            song.put("toms", song.beat(bar), S.boom(rng, 2.5, 40.0), gain=0.7)
        # ベース（A・Cは8分の脈。Bは長く）
        if sec == 1:
            if not fallen:
                song.put("bass", song.beat(bar), S.bass(r, song.dur(3.8), kind="saw", bright=420.0, sub=0.9))
        else:
            for k in range(8):
                song.put("bass", song.beat(bar, k * 0.5), S.bass(r * (2.0 if k in (3, 7) else 1.0), song.dur(0.42), kind="saw", bright=620.0,
                                                                  sub=0.8), gain=1.0 if k % 2 == 0 else 0.75)
        # 竪琴の分散和音（左右へ揺れる）
        arpeggio(song, "harp", bar, arp[name], [0, 1, 2, 3, 2, 1, 2, 3], 0.5, harp, pan=0.0, pan_walk=0.4,
                 gain=0.9 if not fallen else 1.1)
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4.0) * 0.98, bright=1500.0 if sec != 1 else 1100.0))
        if sec == 2:
            arpeggio(song, "ostinato", bar, arp[name], [0, 0, 2, 2, 1, 1, 3, 3], 0.5,
                     lambda f, on: S.staccato_strings(f * 0.5, on, 2800.0), pan=0.25)
            if bar % 2 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.4))
        if sec == 1:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4.0) * 0.98, a=0.4, bright=2200.0), gain=0.7)
        # 風（4小節ごと。Bの天風は長く強い）
        if sec != 1 and bar % 4 == 3:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 7000.0))
        if sec == 1 and bar in (17, 21, 25):
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(8), 5200.0), gain=1.2)
        if bar in (46, 47):
            for k in range(16):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("C2") * 2, 0.5), gain=0.25 + 0.03 * k)

    # 双翼の旋律（2小節ずつ、白の翼〈金管〉と灰の翼〈笛〉が受け渡す）
    phrases = ["F4:1.5 C5:.5 Ab4:1 G4:1 | F4:1 G4:1 Ab4:1 C5:1",
               "Db5:1.5 C5:.5 Ab4:1 F4:1 | Eb4:1 F4:1 G4:2",
               "F4:1.5 C5:.5 Ab4:1 G4:1 | F4:1 Ab4:1 C5:1 F5:1",
               "Eb5:1 Db5:1 C5:1 Bb4:1 | C5:3 r:1",
               "C5:1.5 F5:.5 Eb5:1 Db5:1 | C5:1 Ab4:1 F4:2",
               "Db5:1.5 Eb5:.5 F5:1 Db5:1 | Eb5:1 Db5:1 C5:1 Bb4:1",
               "Bb4:1 Db5:1 F5:1 Db5:1 | Ab4:1 Bb4:1 C5:2",
               "C5:1 Bb4:1 Ab4:1 G4:1 | E4:2 G4:1 C5:1"]
    brass = lambda f, on: S.brass([f, f * 1.5], on, bright=2400.0)  # noqa: E731
    flute = lambda f, on: S.flute(f, on, rng)  # noqa: E731
    for k, ph in enumerate(phrases):
        if k % 2 == 0:
            play(song, "brass", k * 2, ph, brass, pan=-0.45, gain=0.85, octave=-1)
        else:
            play(song, "flute", k * 2, ph, flute, pan=0.45, gain=0.95, octave=1)
    # 呼び戻しの歌（B。合唱がゆっくり。笛が1拍おくれのこだまで追う。24〜27小節は笛も黙る）
    song_b = ("Ab4:2 C5:2 | Db5:3 C5:1 | Bb4:2 Db5:2 | F5:4 | C5:2 Ab4:2 | F4:4 | G4:2 Bb4:2 | Eb5:4 |"
              " Db5:2 F5:2 | Ab5:3 G5:1 | F5:2 Eb5:2 | C5:4 | Bb4:2 Db5:2 | C5:2 Ab4:2 | G4:2 E4:2 | C5:4")
    play(song, "choir", 16, song_b, lambda f, on: S.choir([f, f * 1.5], on, vowel="o", a=0.35, r=0.8), pan=0.0, gain=0.95, octave=-1)
    t = song.beat(16) + song.dur(1.0)
    for n, beats in line(song_b):
        if n is not None and not (song.beat(24) <= t < song.beat(28)):
            song.put("flute", t, S.flute(S.freq(S.midi(n)), song.dur(beats) * 0.7, rng), pan=0.5, gain=0.45)
        t += song.dur(beats)
    # 蘇り：金管が戻る（30〜31小節）
    play(song, "brass", 30, "G4:1 C5:1 E5:1 G5:1 | C5:4", brass, pan=-0.45, gain=0.9, octave=-1)
    # C：比翼。金管と笛が、同じ旋律を同じ拍で（オクターブで重ねる）。合唱が支える
    whole = " | ".join(phrases)
    play(song, "brass", 32, whole, brass, pan=-0.35, gain=0.8, octave=-1)
    play(song, "flute", 32, whole, flute, pan=0.35, gain=0.85, octave=1)
    for bar in range(32, 48, 2):
        song.put("choir", song.beat(bar), S.choir(triad(voice[names[bar]])[1:3], song.dur(7.6), vowel="a", a=0.4, r=0.8), gain=0.5)
    return song, S.reverb_ir(2.8, 0.03, 6800.0, seed=67)


def hanamori():
    """17階の庭守りの人形ハナモリ（12月6日）：記憶の庭園の円庭。ホ短調・3拍子・150。Aは庭の円舞曲：オルゴールの鈴の旋律、1拍めごとの
    鋏の「ちょきん」、はじく弦の「ずん・ちゃっ・ちゃっ」、竪琴。Bは剪定：オルゴールの旋律の音が、鋏の音に切り取られて抜ける（16〜23小節は
    3音に1つ、24〜27小節は2音に1つ）。合唱が低く記憶を歌う。24小節で白い風が吹き、和音が白く褪せる（明るさを落とす）。28〜31小節は、
    切り取られた音を笛が拾い直し（助け合いで花がまた咲く）、ティンパニとタムがせり上がる。Cは「咲かせておきましょう」：金管が旋律を
    はっきり歌い、オルゴールが1オクターブ上で重なる。弦の刻み・太鼓・ティンパニ。鋏は鳴りつづけるが、旋律はもう切れない"""
    song = S.Song(150, 48, beats_per_bar=3, seed=171)
    rng = song.rng
    song.bus("box", -19.0, 0.6)
    song.bus("pluck", -23.0, 0.35)
    song.bus("bass", -21.0, 0.25)
    song.bus("snip", -20.5, 0.3)                                    # 庭師の鋏の「ちょきん」
    song.bus("shaker", -29.0, 0.3)
    song.bus("harp", -24.5, 0.45, echo_beats=0.75, echo_fb=0.3)
    song.bus("pad", -27.0, 0.55)
    song.bus("choir", -21.0, 0.6)
    song.bus("strings", -23.0, 0.45)
    song.bus("flute", -21.0, 0.45, echo_beats=1.0, echo_fb=0.25)    # 拾い直す笛
    song.bus("brass", -20.5, 0.35)
    song.bus("ost", -24.0, 0.3)
    song.bus("taiko", -21.0, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("toms", -22.0, 0.3)
    song.bus("riser", -27.0, 0.45)

    names = (["Em", "Em", "C", "C", "Am", "Am", "B", "B", "Em", "Em", "G", "D", "C", "Am", "B", "B"]
             + ["C", "C", "G", "G", "Am", "Am", "Em", "Em", "C", "D", "G", "Em", "Am", "C", "B", "B"]
             + ["Em", "C", "Am", "B", "Em", "C", "D", "B", "C", "D", "Em", "Em", "Am", "C", "B", "B"])
    voice = {"Em": "E3 G3 B3 E4", "C": "C3 E3 G3 C4", "Am": "A2 C3 E3 A3", "B": "B2 D#3 F#3 B3", "G": "G2 B2 D3 G3",
             "D": "D3 F#3 A3 D4"}
    low = {"Em": "E2", "C": "C2", "Am": "A1", "B": "B1", "G": "G1", "D": "D2"}
    arp = {"Em": "E4 G4 B4 E5", "C": "C4 E4 G4 C5", "Am": "A3 C4 E4 A4", "B": "B3 D#4 F#4 B4", "G": "G3 B3 D4 G4",
           "D": "D4 F#4 A4 D5"}
    ost = {"Em": "E4 G4 B4", "C": "E4 G4 C5", "Am": "E4 A4 C5", "B": "D#4 F#4 B4", "G": "D4 G4 B4", "D": "D4 F#4 A4"}
    snips = [S.metal_hit(rng, 1750.0 + 140.0 * k, 0.16, 8.5) for k in range(3)]
    shakes = [S.shaker(rng, 0.06) for _ in range(4)]
    drum = [S.taiko(rng, 84.0, 0.9, 0.7) for _ in range(2)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    harp = lambda f, on: S.pluck(f, on, bright=1.1, decay=2.4)  # noqa: E731

    def snip(t, pan=0.0, gain=1.0):
        song.put("snip", t, pick(snips)(), pan=pan, gain=gain)
        song.put("pluck", t, S.pluck(S.freq("E6"), 0.08, bright=1.6, decay=9.0), pan=pan, gain=0.35 * gain)

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        white = sec == 1 and 24 <= bar < 28        # 白い風：和音が褪せる
        regrow = sec == 1 and bar >= 28            # 花がまた咲く：せり上がる
        r = S.freq(low[name])
        # 3拍子：1拍めに低い音、2・3拍めに、はじく弦の和音
        song.put("bass", song.beat(bar), S.bass(r, song.dur(1.0), rng, bright=520.0, kind="sine", sub=0.7))
        for k in (1, 2):
            for f in chord[1:]:
                song.put("pluck", song.beat(bar, k), S.pluck(f * 2.0, song.dur(0.5), bright=0.9, decay=5.0), pan=0.15 * (1 if k == 1 else -1),
                         gain=0.45 if not white else 0.3)
        # 鋏の「ちょきん」（1拍め。Cは3拍めにも軽く）
        snip(song.beat(bar), pan=-0.25 if bar % 2 else 0.25, gain=0.9 if sec != 1 else 0.75)
        if sec == 2:
            snip(song.beat(bar, 2), pan=0.3 if bar % 2 else -0.3, gain=0.45)
        if sec != 1 or regrow:
            song.pattern("shaker", pick(shakes), "xox", [bar], steps_per_bar=3, pan=0.35, humanize=0.005, gain=0.8 if sec == 0 else 1.0)
        # 竪琴（Aは2小節に1つ、Cは毎小節）
        if (sec == 0 and bar % 2 == 1) or sec == 2 or regrow:
            arpeggio(song, "harp", bar, arp[name], [0, 1, 2, 3, 2, 1], 0.5, harp, pan=0.0, pan_walk=0.35, gain=0.8)
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(3.0) * 0.98, bright=600.0 if white else 1500.0))
        # 合唱（B。2小節ずつ、低く「おー」）
        if sec == 1 and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord[:3], song.dur(6) * 0.97, vowel="o", a=0.5, r=1.0), gain=0.75 if not white else 0.55)
        if sec == 1:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(3.0) * 0.98, a=0.4, bright=1800.0 if white else 2400.0), gain=0.6)
        if white and bar == 24:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(9), 4200.0), gain=1.1)
        if regrow:
            hits = 3 * (bar - 27)
            for k in range(hits):
                song.put("toms", song.beat(bar, k * (3.0 / hits)), S.tom(rng, 130.0 - 12.0 * (k % 3), 0.35), pan=-0.3 if k % 2 else 0.3,
                         gain=0.45 + 0.05 * k)
            song.put("timp", song.beat(bar), S.timpani(rng, r * 2, 1.4), gain=0.7 + 0.1 * (bar - 28))
        # C：弦の刻み・太鼓・ティンパニ
        if sec == 2:
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1, 2, 1], 0.5, S.staccato_strings, pan=0.3)
            song.put("taiko", song.beat(bar), pick(drum)(), pan=-0.1)
            if bar % 2 == 1:
                song.put("taiko", song.beat(bar, 2), pick(drum)(), pan=0.1, gain=0.6)
            if bar % 4 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2))
        if sec == 0 and bar % 8 == 7:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(3), 6000.0), gain=0.7)
        if bar in (46, 47):
            for k in range(12):
                song.put("timp", song.beat(bar, k * 0.25), S.timpani(rng, S.freq("B1") * 2, 0.6), gain=0.35 + 0.05 * k + 0.3 * (bar - 46))
        if bar == 46:
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(6), 6500.0))

    box = lambda f, on: S.bell(f, 1.6, index=2.2, ratio=4.0)  # noqa: E731
    melody_a = ("B5:1 E6:1 F#6:1 | G6:2 F#6:1 | E6:1 G6:1 C7:1 | B6:3 | A6:1 G6:1 F#6:1 | E6:2 C6:1 | B5:1 D#6:1 F#6:1 | B5:3 |"
                " B5:1 E6:1 F#6:1 | G6:2 A6:1 | B6:2 G6:1 | A6:1 F#6:1 D6:1 | E6:2 C6:1 | C6:1 E6:1 A6:1 | F#6:2 D#6:1 | B5:3")
    melody_b = ("G5:1 C6:1 E6:1 | E6:2 D6:1 | D6:1 G6:1 B6:1 | B6:2 A6:1 | A6:1 E6:1 C6:1 | C6:2 B5:1 | B5:1 E6:1 G6:1 | G6:3 |"
                " G6:1 E6:1 C6:1 | D6:1 F#6:1 A6:1 | B6:2 G6:1 | E6:3 | A5:1 C6:1 E6:1 | G6:2 E6:1 | D#6:1 F#6:1 A6:1 | B6:3")
    melody_c = ("E6:1 G6:1 B6:1 | C7:2 B6:1 | A6:1 G6:1 E6:1 | F#6:3 | E6:1 G6:1 B6:1 | E6:2 G6:1 | F#6:1 A6:1 D7:1 | B6:3 |"
                " C7:2 B6:1 | A6:2 F#6:1 | G6:1 F#6:1 E6:1 | B6:3 | C7:1 B6:1 A6:1 | G6:2 E6:1 | D#6:1 F#6:1 B6:1 | B5:3")
    play(song, "box", 0, melody_a, box, pan=0.25)
    # B：剪定。オルゴールの音が鋏に切り取られて抜ける（16〜23小節は3音に1つ、24〜27小節は2音に1つ）。28〜31小節は笛が拾い直す
    t = song.beat(16)
    k = 0
    for n, beats in line(melody_b):
        if n is not None:
            f = S.freq(S.midi(n))
            if t < song.beat(24):
                cut = k % 3 == 2
            elif t < song.beat(28):
                cut = k % 2 == 1
            else:
                cut = False
            if cut:
                snip(t, pan=0.35, gain=0.6)
            else:
                song.put("box", t, box(f, song.dur(beats) * 0.92), pan=0.25, gain=0.8)
            if t >= song.beat(28):
                song.put("flute", t, S.flute(f * 0.5, song.dur(beats) * 0.85, rng), pan=-0.35, gain=0.9)
            k += 1
        t += song.dur(beats)
    # C：咲かせておきましょう。金管が旋律を歌い、オルゴールが1オクターブ上で重なる
    play(song, "box", 32, melody_c, box, pan=0.2)
    play(song, "brass", 32, melody_c, lambda f, on: S.brass([f, f * 1.5], on, bright=2400.0), pan=-0.1, gain=0.85, octave=-1)
    for bar in range(32, 48, 2):
        song.put("choir", song.beat(bar), S.choir(triad(voice[names[bar]])[1:3], song.dur(5.6), vowel="a", a=0.4, r=0.8), gain=0.5)
    return song, S.reverb_ir(3.0, 0.03, 6800.0, seed=71)


def inquirer():
    """18階の問いかけの像（12月7日）：神域の神殿の問いの間。嬰ト短調・4拍子・112。Aは天秤の問い：オルガンと合唱の上で、鐘が問いの動機
    （上がって、主音に戻らずに止まる4つの音）を鳴らし、1小節だまる。拍ごとに低い太鼓が左と右へ交互に揺れる（天秤の皿）。Bは問い：
    オルガンの一音と拍子木だけ。合唱がひとりで問いの動機を歌い、左の笛（はい）と右の金管（いいえ）が2小節ずつ答えを返す。24小節めは、
    まるごと1小節の静寂。25小節めから、弦がそっと戻り、ティンパニがせり上がる。Cは「答えは記録されます」：金管が旋律を歌い、弦の刻みと
    太鼓とティンパニ。問いの動機は、ここで初めて主音まで下りて終わる"""
    song = S.Song(112, 48, beats_per_bar=4, seed=181)
    rng = song.rng
    song.bus("organ", -21.0, 0.6)
    song.bus("bell", -20.0, 0.55, echo_beats=1.5, echo_fb=0.3)
    song.bus("choir", -20.5, 0.65)
    song.bus("pad", -27.0, 0.55)
    song.bus("bass", -21.5, 0.25)
    song.bus("scale", -21.0, 0.3)                                   # 左右に揺れる太鼓（天秤の皿）
    song.bus("tick", -27.0, 0.35)                                   # 拍子木（時を刻む）
    song.bus("flute", -21.0, 0.45, echo_beats=1.0, echo_fb=0.25)    # はい（左）
    song.bus("brass", -20.5, 0.35)                                  # いいえ（右）・C の旋律
    song.bus("strings", -23.0, 0.45)
    song.bus("ost", -24.0, 0.3)
    song.bus("taiko", -21.0, 0.35)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.45)

    names = (["G#m", "G#m", "E", "E", "C#m", "C#m", "D#m", "D#m", "G#m", "G#m", "E", "B", "C#m", "E", "D#m", "D#m"]
             + ["G#m", "G#m", "E", "E", "C#m", "C#m", "D#m", "D#m", "G#m", "E", "B", "F#", "C#m", "E", "D#m", "D#m"]
             + ["G#m", "E", "B", "F#", "G#m", "E", "C#m", "D#m", "E", "F#", "G#m", "B", "C#m", "D#m", "G#m", "G#m"])
    voice = {"G#m": "G#2 B2 D#3 G#3", "E": "E2 G#2 B2 E3", "B": "B2 D#3 F#3 B3", "F#": "F#2 A#2 C#3 F#3", "C#m": "C#3 E3 G#3 C#4",
             "D#m": "D#3 F#3 A#3 D#4"}
    low = {"G#m": "G#1", "E": "E1", "B": "B1", "F#": "F#1", "C#m": "C#2", "D#m": "D#2"}
    ost = {"G#m": "G#4 B4 D#5", "E": "G#4 B4 E5", "B": "F#4 B4 D#5", "F#": "F#4 A#4 C#5", "C#m": "G#4 C#5 E5", "D#m": "F#4 A#4 D#5"}
    drum = [S.taiko(rng, 76.0, 1.0, 0.8) for _ in range(2)]
    ticks = [S.woodblock(rng, 1250.0 + 60.0 * k, 0.09) for k in range(3)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    bell = lambda f, on: S.bell(f, 3.2, index=2.6, ratio=3.5)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        r = S.freq(low[name])
        hush = sec == 1 and bar == 24            # まるごと1小節の静寂
        quiet = sec == 1 and bar < 24            # 問い：オルガンの一音と拍子木だけ
        back = sec == 1 and bar >= 25            # 弦がそっと戻る
        if hush:
            continue
        if sec != 1 or back:
            song.put("organ", song.beat(bar), S.organ(chord, song.dur(4.0) * 0.98), gain=0.8 if sec == 0 else 0.6)
            song.put("bass", song.beat(bar), S.bass(r, song.dur(2.0), rng, bright=420.0, kind="sine", sub=0.8))
            song.put("bass", song.beat(bar, 2), S.bass(r, song.dur(2.0), rng, bright=420.0, kind="sine", sub=0.8), gain=0.8)
        else:
            # 問い：オルガンの一音（主音）を長く
            if bar % 4 == 0:
                song.put("organ", song.beat(bar), S.organ([S.freq("G#2"), S.freq("D#3")], song.dur(16.0) * 0.98), gain=0.55)
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4.0) * 0.98, bright=900.0 if quiet else 1500.0), gain=0.5 if quiet else 0.8)
        # 天秤の皿：拍ごとに、低い太鼓が左と右へ（A と C）
        if sec != 1:
            for k in range(4):
                song.put("scale", song.beat(bar, k), pick(drum)(), pan=-0.45 if k % 2 == 0 else 0.45, gain=0.8 if k % 2 == 0 else 0.6)
        # 拍子木（B）：時を刻む
        if sec == 1:
            for k in range(4):
                song.put("tick", song.beat(bar, k), pick(ticks)(), pan=0.2 if k % 2 else -0.2, gain=0.7 if k == 0 else 0.45)
        if back:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4.0) * 0.98, a=0.6, bright=2000.0), gain=0.35 + 0.08 * (bar - 25))
            song.put("timp", song.beat(bar, 3), S.timpani(rng, r * 2, 1.2), gain=0.4 + 0.08 * (bar - 25))
        if sec == 0 and bar % 2 == 0:
            song.put("choir", song.beat(bar), S.choir(chord[1:3], song.dur(8) * 0.97, vowel="a", a=0.6, r=1.0), gain=0.6)
        # C：弦の刻み・太鼓・ティンパニ・合唱
        if sec == 2:
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1, 0, 1, 2, 1], 0.5, S.staccato_strings, pan=0.3)
            song.put("taiko", song.beat(bar), pick(drum)(), pan=-0.1)
            song.put("taiko", song.beat(bar, 2.5), pick(drum)(), pan=0.1, gain=0.6)
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4.0) * 0.98, a=0.3, bright=2600.0), gain=0.55)
            if bar % 4 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2))
            if bar % 2 == 0:
                song.put("choir", song.beat(bar), S.choir(chord[1:3], song.dur(7.6), vowel="a", a=0.4, r=0.8), gain=0.5)
        if bar in (15, 31):
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6000.0), gain=0.8)
        if bar in (46, 47):
            for k in range(8):
                song.put("timp", song.beat(bar, k * 0.5), S.timpani(rng, S.freq("D#2") * 2, 0.6), gain=0.35 + 0.05 * k + 0.25 * (bar - 46))

    # A：鐘の問いの動機（上がって、主音に戻らずに止まる）。2小節ごとに、1小節だまる
    ask = "G#4:1 B4:1 D#5:1 E5:1 | r:4"
    for bar in (0, 4, 8, 12):
        play(song, "bell", bar, ask, bell, pan=-0.2 if bar % 8 == 0 else 0.2)
    play(song, "bell", 2, "C#5:1 E5:1 G#5:2 | r:4", bell, pan=0.2)
    play(song, "bell", 6, "D#5:1 F#5:1 A#5:2 | r:4", bell, pan=-0.2)
    play(song, "bell", 10, "B4:1 D#5:1 F#5:1 G#5:1 | r:4", bell, pan=0.2)
    play(song, "bell", 14, "D#5:1 F#5:1 A#5:1 C#6:1 | r:4", bell, pan=-0.2)
    # B：問い。合唱がひとりで問いの動機を歌い、笛（はい。左）と金管（いいえ。右）が2小節ずつ答える
    for bar in (16, 20):
        for n, beats, at in (("G#4", 1.0, 0.0), ("B4", 1.0, 1.0), ("D#5", 1.0, 2.0), ("E5", 1.0, 3.0)):
            song.put("choir", song.beat(bar, at), S.choir([S.freq(n)], song.dur(beats) * 0.95, vowel="o", a=0.15, r=0.4, voices=2),
                     gain=0.8)
    play(song, "flute", 18, "D#5:1 C#5:1 B4:2 | G#4:4", lambda f, on: S.flute(f, on, rng), pan=-0.45, gain=0.9)
    play(song, "brass", 22, "E4:1 D#4:1 C#4:2 | D#4:4", lambda f, on: S.brass([f], on, bright=1800.0), pan=0.45, gain=0.8)
    play(song, "flute", 25, "B4:2 D#5:2 | C#5:2 B4:2 | G#4:4", lambda f, on: S.flute(f, on, rng), pan=-0.45, gain=0.85)
    play(song, "brass", 28, "E4:2 G#4:2 | F#4:2 E4:2 | D#4:4", lambda f, on: S.brass([f], on, bright=2000.0), pan=0.45, gain=0.8)
    # C：答えは記録されます。金管が旋律を歌い、問いの動機は主音まで下りて終わる
    melody_c = ("G#4:1 B4:1 D#5:1 E5:1 | D#5:2 B4:2 | G#4:1 B4:1 D#5:1 F#5:1 | E5:4 |"
                " E5:1 F#5:1 G#5:1 B5:1 | A#5:2 F#5:2 | G#5:2 E5:1 C#5:1 | D#5:4 |"
                " E5:1 D#5:1 C#5:1 B4:1 | C#5:2 F#5:2 | D#5:1 E5:1 F#5:1 G#5:1 | B5:2 G#5:2 |"
                " G#5:1 E5:1 C#5:1 E5:1 | D#5:2 A#4:2 | G#4:1 B4:1 D#5:1 E5:1 | D#5:1 B4:1 G#4:2")
    play(song, "brass", 32, melody_c, lambda f, on: S.brass([f, f * 1.5], on, bright=2600.0), pan=-0.1, gain=0.85)
    play(song, "bell", 32, melody_c, bell, pan=0.25, gain=0.45, octave=1)
    return song, S.reverb_ir(3.6, 0.04, 6200.0, seed=81)


def gate_core():
    """19階の守護領域の四門（12月7日）：リンク・コアの守護領域の四門の環。ロ短調・4拍子・128。どの節にも、リンク・コアの心音（低い太鼓の
    「どくん・どくん」。1拍めと、その8分あと）。Aは四つの門：4小節ずつ、断絶（金管。左）・忘却（合唱）・静寂（鐘。右。ところどころ音が
    消える）・零化（オルガンの一音。和音がだんだん痩せる）が、それぞれの動機を鳴らす。Bは「決まった時のうちに」：拍子木が時を刻み、
    16分の弦の刻みと、ライザー。四つの動機が2小節ずつ重なりはじめる。Cは四門突破：四つの動機を同じ和音で重ね、金管・弦・合唱・ティンパニ。
    最後の2小節は、心音とティンパニの連打で、はじめへ戻る"""
    song = S.Song(128, 48, beats_per_bar=4, seed=191)
    rng = song.rng
    song.bus("heart", -18.5, 0.25)                                  # 心音
    song.bus("pad", -26.0, 0.55)
    song.bus("bass", -21.5, 0.25)
    song.bus("brass", -20.5, 0.35)                                  # 断絶
    song.bus("choir", -20.5, 0.65)                                  # 忘却
    song.bus("bell", -21.0, 0.55, echo_beats=1.0, echo_fb=0.28)     # 静寂
    song.bus("organ", -22.0, 0.6)                                   # 零化
    song.bus("tick", -27.0, 0.35)
    song.bus("ost", -24.0, 0.3)
    song.bus("strings", -23.0, 0.45)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.45)

    names = (["Bm", "Bm", "G", "G", "Em", "Em", "F#", "F#", "Bm", "Bm", "D", "D", "Em", "G", "F#", "F#"]
             + ["Bm", "G", "Em", "F#", "Bm", "G", "Em", "F#", "Bm", "D", "Em", "F#", "G", "Em", "F#", "F#"]
             + ["Bm", "G", "D", "A", "Bm", "G", "Em", "F#", "G", "A", "Bm", "D", "Em", "F#", "Bm", "Bm"])
    voice = {"Bm": "B2 D3 F#3 B3", "G": "G2 B2 D3 G3", "Em": "E2 G2 B2 E3", "F#": "F#2 A#2 C#3 F#3", "D": "D3 F#3 A3 D4",
             "A": "A2 C#3 E3 A3"}
    low = {"Bm": "B1", "G": "G1", "Em": "E2", "F#": "F#1", "D": "D2", "A": "A1"}
    ost = {"Bm": "B4 D5 F#5", "G": "B4 D5 G5", "Em": "B4 E5 G5", "F#": "A#4 C#5 F#5", "D": "A4 D5 F#5", "A": "A4 C#5 E5"}
    beat = [S.taiko(rng, 58.0, 1.0, 1.0) for _ in range(2)]
    ticks = [S.woodblock(rng, 1300.0 + 50.0 * k, 0.08) for k in range(3)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    bell = lambda f, on: S.bell(f, 2.8, index=2.8, ratio=3.5)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        r = S.freq(low[name])
        # 心音（どの節にも。C は強く）
        song.put("heart", song.beat(bar), pick(beat)(), gain=0.9 if sec < 2 else 1.0)
        song.put("heart", song.beat(bar, 0.5), pick(beat)(), gain=0.55 if sec < 2 else 0.75)
        if sec == 2:
            song.put("heart", song.beat(bar, 2), pick(beat)(), gain=0.8)
            song.put("heart", song.beat(bar, 2.5), pick(beat)(), gain=0.5)
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4.0) * 0.98, bright=1200.0 if sec == 0 else 1700.0), gain=0.7)
        song.put("bass", song.beat(bar), S.bass(r, song.dur(2.0), rng, bright=380.0, kind="sine", sub=0.9))
        song.put("bass", song.beat(bar, 2), S.bass(r, song.dur(2.0), rng, bright=380.0, kind="sine", sub=0.9), gain=0.75)
        if sec == 0 and 12 <= bar < 16:
            # 零化：オルガンの和音が、小節ごとに一音ずつ痩せていく
            thin = chord[:max(1, 4 - (bar - 12))]
            song.put("organ", song.beat(bar), S.organ(thin, song.dur(4.0) * 0.98), gain=0.75)
        if sec == 1:
            for k in range(4):
                song.put("tick", song.beat(bar, k), pick(ticks)(), pan=0.25 if k % 2 else -0.25, gain=0.75 if k == 0 else 0.45)
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1], 0.25, S.staccato_strings, pan=0.25, gain=0.4 + 0.02 * (bar - 16))
        if sec == 2:
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1, 0, 2, 1, 2], 0.5, S.staccato_strings, pan=0.3)
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4.0) * 0.98, a=0.3, bright=2600.0), gain=0.55)
            if bar % 2 == 0:
                song.put("choir", song.beat(bar), S.choir(chord[1:3], song.dur(7.6), vowel="a", a=0.4, r=0.8), gain=0.5)
            if bar % 4 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2))
        if bar in (15, 31):
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6500.0), gain=0.8)
        if bar in (46, 47):
            for k in range(8):
                song.put("timp", song.beat(bar, k * 0.5), S.timpani(rng, S.freq("F#2") * 2, 0.6), gain=0.35 + 0.05 * k + 0.25 * (bar - 46))

    sever = "B4:1 B4:0.5 D5:0.5 F#5:2 | E5:1 D5:1 C#5:2"
    oblivion = "F#4:2 G4:1 F#4:1 | E4:2 D4:2"
    silence = "D5:1 r:1 F#5:1 r:1 | E5:1 r:1 C#5:2"
    # A：四つの門。4小節ずつ受け持つ
    for bar in (0, 2):
        play(song, "brass", bar, sever, lambda f, on: S.brass([f, f * 1.5], on, bright=2200.0), pan=-0.4, gain=0.85)
    for bar in (4, 6):
        play(song, "choir", bar, oblivion, lambda f, on: S.choir([f], on, vowel="o", a=0.3, r=0.6, voices=3), gain=0.8)
    for bar in (8, 10):
        play(song, "bell", bar, silence, bell, pan=0.4, gain=0.8)
    # B：決まった時のうちに。四つの動機が2小節ずつ重なりはじめる
    play(song, "brass", 16, sever, lambda f, on: S.brass([f], on, bright=2000.0), pan=-0.4, gain=0.7)
    play(song, "choir", 18, oblivion, lambda f, on: S.choir([f], on, vowel="o", a=0.3, r=0.6, voices=3), gain=0.7)
    play(song, "bell", 20, silence, bell, pan=0.4, gain=0.7)
    play(song, "brass", 22, sever, lambda f, on: S.brass([f], on, bright=2200.0), pan=-0.4, gain=0.75)
    play(song, "choir", 22, oblivion, lambda f, on: S.choir([f], on, vowel="o", a=0.3, r=0.6, voices=3), gain=0.65)
    play(song, "bell", 24, silence, bell, pan=0.4, gain=0.75)
    play(song, "brass", 26, sever, lambda f, on: S.brass([f], on, bright=2400.0), pan=-0.4, gain=0.8)
    play(song, "choir", 28, oblivion, lambda f, on: S.choir([f], on, vowel="o", a=0.3, r=0.6, voices=3), gain=0.7)
    play(song, "bell", 28, silence, bell, pan=0.4, gain=0.7)
    # C：四門突破。四つの動機を同じ和音で重ねる
    melody_c = ("B4:1 B4:0.5 D5:0.5 F#5:2 | E5:1 D5:1 C#5:2 | B4:1 D5:1 F#5:1 A5:1 | G5:2 F#5:2 |"
                " B4:1 B4:0.5 D5:0.5 F#5:2 | E5:1 F#5:1 G5:2 | A5:1 G5:1 F#5:1 E5:1 | F#5:4 |"
                " G5:2 F#5:1 E5:1 | A5:2 G5:1 F#5:1 | B5:2 A5:1 F#5:1 | D5:2 F#5:2 |"
                " E5:1 G5:1 B5:1 G5:1 | F#5:2 C#5:2 | D5:1 C#5:1 B4:2 | B4:4")
    play(song, "brass", 32, melody_c, lambda f, on: S.brass([f, f * 1.5], on, bright=2600.0), pan=-0.1, gain=0.85)
    play(song, "bell", 32, melody_c, bell, pan=0.3, gain=0.4, octave=1)
    for bar in range(32, 46, 4):
        play(song, "choir", bar, oblivion, lambda f, on: S.choir([f], on, vowel="a", a=0.3, r=0.6, voices=3), gain=0.55)
    return song, S.reverb_ir(3.0, 0.03, 6500.0, seed=91)


def finale():
    """20階の最終決戦の段階1「四つの環」（12月7日）：NULL の投影体と戦う四つの環。嬰ハ短調・4拍子・132。どの節にも、リンク・コアの心音
    （19階より少し温かい、低い太鼓の「どくん・どくん」）と、NULL の気配（高い耳鳴りのような、細く長い一音。0-A 5章「無音に近い、
    高い耳鳴りのような音」）。Aは四つの環：1小節ずつ、断絶（金管。左）・忘却（合唱）・静寂（鐘。ところどころ音が消える）・零化（オルガン。
    和音が痩せる）の動機が、19階より速く入れ替わる。Bは戦い：16分の弦の刻みと太鼓。金管が「結びの動機」（上がって、上でほどける
    4つの音）を吹き、鐘が答える。白の眷属の波のように、4小節ごとにライザー。Cは共有HP：結びの動機を、金管・合唱・弦で同じ和音に重ね、
    ティンパニ。最後の2小節は心音とティンパニの連打で、はじめへ戻る"""
    song = S.Song(132, 48, beats_per_bar=4, seed=201)
    rng = song.rng
    song.bus("heart", -18.0, 0.25)
    song.bus("ring", -31.0, 0.7)                                    # NULL の気配（高い耳鳴り）
    song.bus("pad", -26.0, 0.55)
    song.bus("bass", -21.5, 0.25)
    song.bus("brass", -20.0, 0.35)
    song.bus("choir", -20.5, 0.65)
    song.bus("bell", -21.0, 0.55, echo_beats=1.0, echo_fb=0.28)
    song.bus("organ", -22.5, 0.6)
    song.bus("ost", -24.0, 0.3)
    song.bus("strings", -23.0, 0.45)
    song.bus("drum", -21.0, 0.3)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.45)

    names = (["C#m", "C#m", "A", "A", "F#m", "F#m", "G#", "G#", "C#m", "E", "A", "G#", "F#m", "A", "G#", "G#"]
             + ["C#m", "A", "F#m", "G#", "C#m", "A", "B", "G#", "C#m", "E", "F#m", "G#", "A", "B", "G#", "G#"]
             + ["C#m", "A", "E", "B", "C#m", "A", "F#m", "G#", "A", "B", "C#m", "E", "F#m", "G#", "C#m", "C#m"])
    voice = {"C#m": "C#3 E3 G#3 C#4", "A": "A2 C#3 E3 A3", "F#m": "F#2 A2 C#3 F#3", "G#": "G#2 C3 D#3 G#3", "E": "E3 G#3 B3 E4",
             "B": "B2 D#3 F#3 B3"}
    low = {"C#m": "C#2", "A": "A1", "F#m": "F#1", "G#": "G#1", "E": "E2", "B": "B1"}
    ost = {"C#m": "C#5 E5 G#5", "A": "C#5 E5 A5", "F#m": "C#5 F#5 A5", "G#": "C5 D#5 G#5", "E": "B4 E5 G#5", "B": "B4 D#5 F#5"}
    beat = [S.taiko(rng, 62.0, 1.0, 1.0) for _ in range(2)]
    drums = [S.taiko(rng, 96.0, 0.7, 0.6) for _ in range(3)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    bell = lambda f, on: S.bell(f, 2.6, index=2.6, ratio=3.5)  # noqa: E731

    for bar in range(48):
        sec = bar // 16
        name = names[bar]
        chord = triad(voice[name])
        r = S.freq(low[name])
        song.put("heart", song.beat(bar), pick(beat)(), gain=0.9)
        song.put("heart", song.beat(bar, 0.5), pick(beat)(), gain=0.55)
        # NULL の気配：小節の頭から、細く長い高い一音（C は少し弱く。結びの動機が勝る）
        if bar % 2 == 0:
            song.put("ring", song.beat(bar), S.pad([S.freq("G#6")], song.dur(8.0) * 0.98, bright=9000.0),
                     gain=0.5 if sec < 2 else 0.3)
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4.0) * 0.98, bright=1300.0 if sec == 0 else 1800.0), gain=0.65)
        song.put("bass", song.beat(bar), S.bass(r, song.dur(2.0), rng, bright=400.0, kind="sine", sub=0.9))
        song.put("bass", song.beat(bar, 2), S.bass(r, song.dur(2.0), rng, bright=400.0, kind="sine", sub=0.9), gain=0.75)
        if sec == 0 and bar % 4 == 3:
            # 零化：オルガンの和音が、一音ずつ痩せる（四つの環のひとつめぐりの終わりに）
            thin = chord[:max(1, 4 - (bar // 4) % 4)]
            song.put("organ", song.beat(bar), S.organ(thin, song.dur(4.0) * 0.98), gain=0.7)
        if sec >= 1:
            arpeggio(song, "ost", bar, ost[name], [0, 1, 2, 1, 0, 2, 1, 2], 0.5, S.staccato_strings, pan=0.25,
                     gain=0.4 if sec == 1 else 0.5)
            for k in (0, 1.5, 2, 3, 3.5):
                song.put("drum", song.beat(bar, k), pick(drums)(), pan=-0.2 if k % 2 else 0.2, gain=0.7 if k in (0, 2) else 0.4)
        if sec == 2:
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4.0) * 0.98, a=0.3, bright=2700.0), gain=0.55)
            if bar % 4 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2))
        if bar in (15, 19, 23, 27, 31):
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6800.0), gain=0.7)
        if bar in (46, 47):
            for k in range(8):
                song.put("timp", song.beat(bar, k * 0.5), S.timpani(rng, S.freq("G#2") * 2, 0.6), gain=0.35 + 0.05 * k + 0.25 * (bar - 46))

    sever = "C#5:1 C#5:0.5 E5:0.5 G#5:2"
    oblivion = "G#4:2 A4:1 G#4:1"
    silence = "E5:1 r:1 G#5:1 r:1"
    # A：四つの環。1小節ずつ受け持ち、4小節でひとめぐり
    for bar in range(0, 16, 4):
        play(song, "brass", bar, sever, lambda f, on: S.brass([f, f * 1.5], on, bright=2200.0), pan=-0.4, gain=0.8)
        play(song, "choir", bar + 1, oblivion, lambda f, on: S.choir([f], on, vowel="o", a=0.3, r=0.6, voices=3), gain=0.75)
        play(song, "bell", bar + 2, silence, bell, pan=0.4, gain=0.75)
    # B：結びの動機（上がって、上でほどける4つの音）を金管が吹き、鐘が答える
    knot = "C#5:1 E5:1 G#5:1 C#6:1 | B5:2 G#5:2"
    answer = "E5:1 G#5:1 B5:1 E6:1 | D#6:2 B5:2"
    for bar in (16, 20, 24, 28):
        play(song, "brass", bar, knot, lambda f, on: S.brass([f], on, bright=2300.0), pan=-0.2, gain=0.8)
        play(song, "bell", bar + 2, answer, bell, pan=0.3, gain=0.6)
    # C：結びの動機を同じ和音で重ねる
    melody_c = ("C#5:1 E5:1 G#5:1 C#6:1 | B5:2 G#5:2 | A5:1 G#5:1 F#5:1 E5:1 | D#5:2 B4:2 |"
                " C#5:1 E5:1 G#5:1 C#6:1 | E6:2 D#6:2 | C#6:1 B5:1 A5:1 G#5:1 | G#5:4 |"
                " A5:2 G#5:1 F#5:1 | B5:2 A5:1 G#5:1 | C#6:2 B5:1 G#5:1 | E5:2 G#5:2 |"
                " F#5:1 A5:1 C#6:1 A5:1 | G#5:2 D#5:2 | E5:1 D#5:1 C#5:2 | C#5:4")
    play(song, "brass", 32, melody_c, lambda f, on: S.brass([f, f * 1.5], on, bright=2600.0), pan=-0.1, gain=0.85)
    play(song, "bell", 32, melody_c, bell, pan=0.3, gain=0.35, octave=1)
    for bar in range(32, 46, 2):
        play(song, "choir", bar, "C#5:4 | B4:4" if bar % 4 == 0 else "A4:4 | G#4:4",
             lambda f, on: S.choir([f, f * 1.25], on, vowel="a", a=0.4, r=0.8, voices=3), gain=0.5)
    return song, S.reverb_ir(3.4, 0.035, 6400.0, seed=101)


def null_body():
    """20階の最終決戦の段階2「白の侵攻」（12月7日。その19の2）：コアの間に降りた NULL との戦い。ヘ短調・4拍子・116。NULL の気配
    （高い耳鳴りのような細く長い音。0-A 5章）が、四つの環の曲より近く、二つの音で揺れる。リンク・コアの心音は、ときどき途切れる
    （零化の波）。Aは NULL：合唱が、下へほどけていく「断ちの動機」（結びの動機を逆さにした4つの音）を歌い、オルガンの和音が痩せる。
    Bは全断絶：弦の刻みと太鼓。断ちの動機を金管が強く吹き、鐘が遠く答える（コネリアの鐘）。Cは結び直し：金管と合唱が、四つの環の曲の
    「結びの動機」で、断ちの動機に答える。最後の2小節は心音とティンパニで、はじめへ戻る"""
    song = S.Song(116, 40, beats_per_bar=4, seed=202)
    rng = song.rng
    song.bus("heart", -18.5, 0.25)
    song.bus("ring", -30.0, 0.7)
    song.bus("pad", -25.5, 0.55)
    song.bus("bass", -21.0, 0.25)
    song.bus("brass", -20.0, 0.35)
    song.bus("choir", -20.0, 0.7)
    song.bus("bell", -22.0, 0.6, echo_beats=1.5, echo_fb=0.32)
    song.bus("organ", -22.0, 0.6)
    song.bus("strings", -22.5, 0.45)
    song.bus("drum", -21.0, 0.3)
    song.bus("timp", -19.0, 0.4)
    song.bus("riser", -27.0, 0.45)

    names = (["Fm", "Fm", "Db", "Db", "Bbm", "Bbm", "C", "C", "Fm", "Ab", "Db", "C", "Bbm", "Db", "C", "C"]
             + ["Fm", "Db", "Bbm", "C", "Fm", "Db", "Eb", "C", "Fm", "Ab", "Bbm", "C"]
             + ["Db", "Eb", "Fm", "Ab", "Bbm", "C", "Db", "Eb", "Fm", "C", "Fm", "Fm"])
    voice = {"Fm": "F3 Ab3 C4 F4", "Db": "Db3 F3 Ab3 Db4", "Bbm": "Bb2 Db3 F3 Bb3", "C": "C3 E3 G3 C4", "Ab": "Ab2 C3 Eb3 Ab3",
             "Eb": "Eb3 G3 Bb3 Eb4"}
    low = {"Fm": "F1", "Db": "Db2", "Bbm": "Bb1", "C": "C2", "Ab": "Ab1", "Eb": "Eb2"}
    beat = [S.taiko(rng, 58.0, 1.0, 1.0) for _ in range(2)]
    drums = [S.taiko(rng, 92.0, 0.7, 0.6) for _ in range(3)]
    pick = lambda xs: (lambda: xs[int(rng.integers(len(xs)))])  # noqa: E731
    bell = lambda f, on: S.bell(f, 3.2, index=2.4, ratio=3.5)  # noqa: E731

    for bar in range(40):
        sec = 0 if bar < 16 else 1 if bar < 28 else 2
        name = names[bar]
        chord = triad(voice[name])
        r = S.freq(low[name])
        # リンク・コアの心音（零化の波：4小節ごとに、ひと拍だけ途切れる）
        if bar % 4 != 3:
            song.put("heart", song.beat(bar), pick(beat)(), gain=0.85)
        song.put("heart", song.beat(bar, 0.5), pick(beat)(), gain=0.5)
        # NULL の気配：二つの高い音で、ゆっくり揺れる
        if bar % 2 == 0:
            song.put("ring", song.beat(bar), S.pad([S.freq("C7" if bar % 4 == 0 else "Db7")], song.dur(8.0) * 0.98, bright=9500.0),
                     gain=0.55 if sec == 0 else 0.4)
        song.put("pad", song.beat(bar), S.pad(chord, song.dur(4.0) * 0.98, bright=1200.0 if sec == 0 else 1700.0), gain=0.62)
        song.put("bass", song.beat(bar), S.bass(r, song.dur(2.0), rng, bright=380.0, kind="sine", sub=0.95))
        song.put("bass", song.beat(bar, 2), S.bass(r, song.dur(2.0), rng, bright=380.0, kind="sine", sub=0.95), gain=0.7)
        if sec == 0 and bar % 2 == 1:
            # オルガンの和音が、一音ずつ痩せる
            thin = chord[:max(1, 4 - (bar // 2) % 4)]
            song.put("organ", song.beat(bar), S.organ(thin, song.dur(4.0) * 0.98), gain=0.65)
        if sec >= 1:
            for k in (0, 1, 1.5, 2, 3, 3.5):
                song.put("drum", song.beat(bar, k), pick(drums)(), pan=-0.2 if k % 2 else 0.2, gain=0.7 if k in (0, 2) else 0.38)
            song.put("strings", song.beat(bar), S.strings(chord, song.dur(4.0) * 0.98, a=0.25, bright=2400.0),
                     gain=0.45 if sec == 1 else 0.55)
            if bar % 4 == 0:
                song.put("timp", song.beat(bar), S.timpani(rng, r * 2))
        if bar in (15, 19, 23, 27):
            song.put("riser", song.beat(bar), S.riser(rng, song.dur(4), 6400.0), gain=0.7)
        if bar in (38, 39):
            for k in range(8):
                song.put("timp", song.beat(bar, k * 0.5), S.timpani(rng, S.freq("C2") * 2, 0.6), gain=0.35 + 0.05 * k + 0.25 * (bar - 38))

    # A：断ちの動機（結びの動機を逆さに。上から、下へほどける4つの音）を合唱が歌う
    cut = "C6:1 Ab5:1 F5:1 C5:1 | Db5:2 C5:2"
    for bar in range(0, 16, 4):
        play(song, "choir", bar, cut, lambda f, on: S.choir([f], on, vowel="o", a=0.35, r=0.8, voices=3), gain=0.7)
    # B：全断絶。断ちの動機を金管が強く吹き、遠くの鐘（コネリアの鐘）が答える
    for bar in (16, 20, 24):
        play(song, "brass", bar, cut, lambda f, on: S.brass([f, f * 1.5], on, bright=2200.0), pan=-0.3, gain=0.8)
        play(song, "bell", bar + 2, "F5:2 Ab5:2 | G5:4", bell, pan=0.4, gain=0.55)
    # C：結び直し。結びの動機（上がって、上でほどける）で答える
    knot = "C5:1 F5:1 Ab5:1 C6:1 | Bb5:2 Ab5:2 | Db6:1 C6:1 Bb5:1 Ab5:1 | G5:4"
    for bar in (28, 32):
        play(song, "brass", bar, knot, lambda f, on: S.brass([f, f * 1.5], on, bright=2500.0), pan=-0.1, gain=0.85)
        play(song, "choir", bar, "F4:4 | Db4:4 | Bb3:4 | C4:4",
             lambda f, on: S.choir([f, f * 1.25], on, vowel="a", a=0.4, r=0.8, voices=3), gain=0.5)
    play(song, "bell", 36, "C6:2 Ab5:2 | G5:4", bell, pan=0.3, gain=0.4)
    return song, S.reverb_ir(3.8, 0.035, 6000.0, seed=102)


def hsh_drop(k, bars):
    """名を奪う：旋律の k 番めの音が抜けるか（前の半分は少しずつ、後ろの半分はほとんど抜ける。決まった並び）"""
    pattern = [0, 0, 1, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1, 1, 0, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1, 1, 1,
               0, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1, 1, 1, 1]
    return bool(pattern[k % len(pattern)])


SONGS = {
    "veldhorn": veldhorn,
    "old_ward": old_ward,
    "hydram": hydram,
    "cantare": cantare,
    "ancient_guardian": ancient_guardian,
    "ordo": ordo,
    "reflecta": reflecta,
    "mune": mune,
    "valgrim": valgrim,
    "forgotten_queen": forgotten_queen,
    "grand_borer": grand_borer,
    "forgeheart": forgeheart,
    "archivist": archivist,
    "chorus": chorus,
    "executor": executor,
    "heaven_wing": heaven_wing,
    "hanamori": hanamori,
    "inquirer": inquirer,
    "gate_core": gate_core,
    "finale": finale,
    "null_body": null_body,
}


# ---------------------------------------------------------------- 書き出し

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


def update_sounds(names):
    path = os.path.join(ASSETS, "sounds.json")
    with open(path, encoding="utf-8") as f:
        sounds = json.load(f)
    for name in names:
        sounds["music.boss." + name] = {"sounds": [{"name": "amemaru:music/boss_" + name, "stream": True}]}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(sounds, f, ensure_ascii=False, indent=2)
        f.write("\n")


def report(name, stereo, song):
    mono = stereo.mean(axis=0)
    peak = float(np.max(np.abs(stereo)))
    rms = float(np.sqrt(np.mean(stereo ** 2)))
    seam = float(np.max(np.abs(stereo[:, 0] - stereo[:, -1])))
    side = float(np.sqrt(np.mean((stereo[0] - stereo[1]) ** 2)) / max(1e-9, np.sqrt(np.mean(mono ** 2))))
    print(f"{name}: {song.length:.1f}秒・{song.bpm}BPM・{song.bars}小節 / ピーク {20 * np.log10(peak):.1f} dBFS・"
          f"RMS {20 * np.log10(rms):.1f} dBFS・つなぎ目の段差 {seam:.4f}・広がり {side:.2f}")


def main(argv):
    wav_dir = None
    if "--wav" in argv:
        i = argv.index("--wav")
        wav_dir = argv[i + 1]
        argv = argv[:i] + argv[i + 2:]
    names = [a for a in argv if not a.startswith("-")] or list(SONGS)
    os.makedirs(OUT_DIR, exist_ok=True)
    for k, name in enumerate(SONGS):
        if name not in names:
            continue
        song, ir = SONGS[name]()
        stereo = song.mixdown(ir)
        report(name, stereo, song)
        encode(stereo, os.path.join(OUT_DIR, "boss_" + name + ".ogg"), 7100 + k, wav_dir, "boss_" + name)
    update_sounds(list(SONGS))


if __name__ == "__main__":
    main(sys.argv[1:])
