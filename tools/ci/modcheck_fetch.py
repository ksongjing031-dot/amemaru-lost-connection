"""遊ぶ人の mods フォルダと同じ jar を、Modrinth から sha1 で探して受け取る（12月14日。Modの組み合わせの確かめ）。

  python3 -I tools/ci/modcheck_fetch.py tools/ci/modcheck_mods.json client run/mods
  python3 -I tools/ci/modcheck_fetch.py tools/ci/modcheck_mods.json server server/mods
  python3 -I tools/ci/modcheck_fetch.py tools/ci/modcheck_mods.json artifact run/mods --compare   # CI の jar と同じかを比べるだけ

受け取ったファイルは sha1 をもう一度確かめる（同じファイルでなければ置かない）。Modrinth に見つからないものは、名前を出して飛ばす。
"""
import hashlib
import json
import os
import sys
import urllib.request

API = "https://api.modrinth.com/v2/version_files"
UA = "ksongjing031-dot/amemaru-lost-connection (mod compatibility check)"


def sha1(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    spec_path, group, dest = sys.argv[1], sys.argv[2], sys.argv[3]
    compare = "--compare" in sys.argv[4:]
    with open(spec_path, encoding="utf-8") as f:
        files = json.load(f)[group]
    os.makedirs(dest, exist_ok=True)
    if compare:
        bad = 0
        for name, want in sorted(files.items()):
            path = os.path.join(dest, name)
            got = sha1(path) if os.path.exists(path) else None
            same = got == want
            bad += 0 if same else 1
            print(f"{'同じ' if same else 'ちがう'}  {name}  ({got})")
        print(f"CI の jar と遊ぶ人の jar：{len(files) - bad}/{len(files)} が同じ")
        return 0
    body = json.dumps({"hashes": sorted(files.values()), "algorithm": "sha1"}).encode()
    req = urllib.request.Request(API, data=body, headers={"Content-Type": "application/json", "User-Agent": UA})
    with urllib.request.urlopen(req, timeout=60) as r:
        found = json.load(r)
    missing = []
    for name, want in sorted(files.items()):
        version = found.get(want)
        url = None
        if version:
            for fl in version.get("files", []):
                if fl.get("hashes", {}).get("sha1") == want:
                    url = fl.get("url")
        if not url:
            missing.append(name)
            print(f"::warning::Modrinth に見つかりません：{name}")
            continue
        path = os.path.join(dest, name)
        dreq = urllib.request.Request(url, headers={"User-Agent": UA})
        with urllib.request.urlopen(dreq, timeout=120) as r, open(path, "wb") as out:
            out.write(r.read())
        if sha1(path) != want:
            os.remove(path)
            missing.append(name)
            print(f"::warning::受け取ったファイルが同じではありません：{name}")
            continue
        print(f"受け取りました  {name}  ({version.get('name')} / {version.get('version_number')})")
    print(f"{group}: {len(files) - len(missing)}/{len(files)} を置きました")
    if missing:
        print("置けなかったもの：" + "、".join(missing))
    return 0


if __name__ == "__main__":
    sys.exit(main())
