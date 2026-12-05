"""歩ける所の直し（12月5日）：組み立てたあとに足すブロック。

`tools/mapgen/make_fixes.py` が `check_reach.py` の調べから作る `tools/mapgen/fixes/floorN.json` を、各階の build() の
終わりで置く（落ちると出られない穴を埋める・意図しない縁に塀や岩・階の外へ歩いて出られる所に見えない壁）。
  "put":  [[x, y, z, ブロック, {性質}], ...]
  "fill": [[x0, y0, z0, x1, y1, z1, ブロック, {性質}], ...]
環境変数 AMEMARU_NO_FIXES=1 のときは置かない（直しを作り直すとき）。
"""
import json
import os

from mapgen.world import block

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def path(n):
    return os.path.join(HERE, "fixes", "floor%d.json" % n)


def apply(f, n):
    if os.environ.get("AMEMARU_NO_FIXES"):
        return 0
    p = path(n)
    if not os.path.exists(p):
        return 0
    with open(p, encoding="utf-8") as fp:
        data = json.load(fp)
    count = 0
    for x0, y0, z0, x1, y1, z1, name, props in data.get("fill", []):
        state = block(name, **props)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    f.put(x, y, z, state)
                    count += 1
    for x, y, z, name, props in data.get("put", []):
        f.put(x, y, z, block(name, **props))
        count += 1
    return count
