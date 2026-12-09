"""武器の待機の動き（idle）を落ち着かせる（12月9日のご要望「武器の動き方が心臓みたいで気持ち悪い。ただのブロックを周りを動かす
だけではつまらないので、スキルを使ったときのようなエフェクトをつける。大きすぎるエフェクトは戦闘の邪魔になるので気を付ける」）。

  python3 tools/artgen/calm_idle.py [--check]

animations/item/*.animation.json の待機（animation.<名前>.idle）だけを直す。使ったとき（use）はそのまま。

- 脈打つ大きさ（心臓・光の筋・宝玉・灯などが、ふくらんだり縮んだりをくり返す）：はじめの大きさのまま止める
- 粒のかわりにブロックを出し入れしていた所（火花・煙・花びら・羽毛・紋字・こだま・風・虫・流れ）：隠す（大きさ0。動きも消す）。
  代わりに、持っている間の小さな演出（client/WeaponAura.java。本物の粒）を出す
- 形の一部として順に現れる所（八つの道の扉・天の橋・光脈の大剣の扉・誓いの傷・星図・目のまばたき）と、回る輪・浮かぶ本などの
  ゆっくりした動きは、そのまま

geomodel.GeoModel.save（武器 kind="item"）からも呼ぶので、作り直しても同じになる。--check は書き換えずに、直す所があるかだけ見る。
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ANIM = os.path.join(ROOT, "src/main/resources/assets/amemaru/animations/item")

# 隠して、本物の粒に置きかえる骨（名前の頭。後ろの _0・_l などの番号は見ない）
PARTICLE_BONES = ("spark", "puff", "smoke", "petal", "down", "glyph", "echo", "gust", "fly", "stream")
# 形の一部として順に現れる・まばたく骨（そのまま）：八つの道・天の橋・光脈の大剣の扉・誓いの傷・星図・目
KEEP_BONES = ("door", "bridge", "path", "scar", "chart", "eye")


def _values(channel):
    out = []
    for value in channel.values():
        if isinstance(value, dict):
            out.extend(v for v in (value.get("pre"), value.get("post")) if v is not None)
        else:
            out.append(value)
    return out


def _first(channel):
    """いちばん早い時刻の値（pre と post があれば、そのあとの post）。"""
    t = min(channel.keys(), key=lambda k: float(k))
    value = channel[t]
    if isinstance(value, dict):
        value = value.get("post", value.get("pre"))
    return list(value)


def _base_name(bone):
    return re.sub(r"(_[0-9a-z]{1,2})+$", "", bone)


def calm_bones(bones):
    """待機の骨の動き（{骨: {channel: {時刻: 値}}}）を落ち着かせた写しと、直した所の数。"""
    out = {}
    changed = 0
    for bone, channels in bones.items():
        channels = dict(channels)
        scale = channels.get("scale")
        name = bone.split("_")[0]
        if name in KEEP_BONES or _base_name(bone) in KEEP_BONES:
            out[bone] = channels
            continue
        if isinstance(scale, dict) and len({tuple(v) for v in _values(scale)}) > 1:
            if _base_name(bone) in PARTICLE_BONES or name in PARTICLE_BONES:
                channels = {"scale": {"0.0": [0.0, 0.0, 0.0]}}
            else:
                channels["scale"] = {"0.0": _first(scale)}
            changed += 1
        out[bone] = channels
    return out, changed


def calm_animations(animations):
    """{"animation.<名前>.idle": {...}, ...} の待機だけを直した写し（geomodel から呼ぶ）。"""
    out = {}
    for key, entry in animations.items():
        if key.endswith(".idle") and isinstance(entry, dict) and isinstance(entry.get("bones"), dict):
            entry = dict(entry)
            entry["bones"], _ = calm_bones(entry["bones"])
        out[key] = entry
    return out


AURA_JAVA = os.path.join(ROOT, "src/main/java/jp/amemaru/lostconnection/client/WeaponAura.java")


def aura_missing():
    """待機の動きがある武器のうち、持っている間の小さな演出（WeaponAura.java の SERIES・UNIQUE）がないもの。"""
    with open(AURA_JAVA, encoding="utf-8") as fp:
        text = fp.read()
    series_block = text[text.index("SERIES = Map.ofEntries("):text.index("UNIQUE = Map.ofEntries(")]
    unique_block = text[text.index("UNIQUE = Map.ofEntries("):text.index("SHAPES = List.of(")]
    series = re.findall(r'Map\.entry\("([a-z_]+)", profile\(', series_block)
    unique = set(re.findall(r'Map\.entry\("([a-z_]+)", profile\(', unique_block))
    missing = []
    for path in sorted(glob.glob(os.path.join(ANIM, "*.animation.json"))):
        name = os.path.basename(path)[:-len(".animation.json")]
        if name in unique or any(name.startswith(s + "_") for s in series):
            continue
        missing.append(name)
    return missing


def main():
    check = "--check" in sys.argv
    missing = aura_missing()
    if missing:
        print("持っている間の演出（WeaponAura.java）がない武器:", " ".join(missing))
        if check:
            sys.exit(1)
    total = 0
    files = 0
    for path in sorted(glob.glob(os.path.join(ANIM, "*.animation.json"))):
        with open(path, encoding="utf-8") as fp:
            data = json.load(fp)
        count = 0
        for key, entry in data.get("animations", {}).items():
            if key.endswith(".idle") and isinstance(entry.get("bones"), dict):
                entry["bones"], n = calm_bones(entry["bones"])
                count += n
        if count:
            files += 1
            total += count
            if not check:
                with open(path, "w", encoding="utf-8") as fp:
                    json.dump(data, fp, ensure_ascii=False, indent=1)
                    fp.write("\n")
    print(("直す所" if check else "直した所"), total, "（" + str(files) + "ファイル）")
    if check and total:
        sys.exit(1)


if __name__ == "__main__":
    main()
