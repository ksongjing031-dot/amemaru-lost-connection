"""回復と冒険の消耗品の値段の見込み（12月14日の2回目）。

  python3 -I tools/balance/prices.py            # 表を出す（docs/phase9_casino.md の「値段の見込み」）
  python3 -I tools/balance/prices.py --check    # build_shops.py の値上げの倍率が、見込みから20%より離れていれば、終わりの番号を1にする

ご指示「敵からのドロップ品を売る場所がない場合、売れるようにする。これによりノットの入手量が増えるため、買える回復アイテムなどの
値段を全体的に上げる」・ご判断「プレイヤーはレベル上げも含めて周回することがほぼ確定しているため、それから予想を立てて組み立てて」
から、周回の稼ぎを見込んで、回復薬の値段の目安を出す。

前提（どれも【補完】）：
- 周回：その階の湧く所の敵（上限の数）と名のある魔物を1回ずつ倒す「1周」をくり返す（tools/balance/through.py と同じ数え方。
  レベル上げのための周回もこの形）。人はその階のおすすめのレベルのまん中、2人（ナイトとウィザード）。
- 1周の時間：倒す時間（through.py の物差し）× 1.6（歩く・探す・待つ分）。
- 稼ぎ：落ちる素材を、雑貨屋の買い取り（相場の50%）で売ったノット。落とし物は1人ずつ（自分の分）なので、1人の稼ぎ。
  装備とアクセサリーは店で売れないので入れない（フリーマーケットの分は入れない）。結晶果も入れない。
  「前」は、雑貨屋が塔の素材（第1章の11品）だけを買い取っていたときの稼ぎ。
- 段：1〜9階を「小」（回復薬〈小〉のころ）、10〜19階を「中」（回復薬〈中〉のころ）。段の稼ぎは、階ごとの1時間の稼ぎのまん中の値。
- 回復薬の値段の目安：その薬が戻すHPを、戦闘の外の自然回復（2%/秒）で待つ秒 × その段の1秒の稼ぎ × 2。
  戦闘の外では待てば戻るので、薬は待つ時間の2倍の値打ちにして、戦闘の中（自然回復がない。ボス戦）で使う品にする。
  同じ段のほかの品（マナ水・毒消し・食べ物・キャンディーなど）は、回復薬との値段の比を変えずに、同じ倍率で上げる
  （tools/datagen/build_shops.py の RAISE）。
"""
import importlib.util
import os
import statistics
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))

TRAVEL = 1.6          # 1周の時間 ＝ 倒す時間 × 1.6
BUYBACK = 0.5         # 雑貨屋の買い取り（相場の50%）
HP_REGEN = 2.0        # 戦闘の外のHPの自然回復（%/秒。設定 hpRegenOutOfCombat）
PREMIUM = 2.0         # 待つ時間の何倍の値打ちにするか
BANDS = {"小": range(1, 10), "中": range(10, 20)}
# 段ごとの、基準にするHPの回復薬：(品, 戻す%, 値上げの前の値段, build_shops.py の倍率の名前)
REFERENCE = {"小": ("amemaru:healing_potion_small", 25, 100, "RAISE_SMALL"),
             "中": ("amemaru:healing_potion_medium", 50, 260, "RAISE_MEDIUM")}


def load(name, path):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    argv = sys.argv
    sys.argv = [path]
    try:
        spec.loader.exec_module(module)
    finally:
        sys.argv = argv
    return module


def main():
    check = "--check" in sys.argv[1:]
    t = load("through", os.path.join(HERE, "through.py"))
    shops = load("build_shops", os.path.join(ROOT, "tools", "datagen", "build_shops.py"))
    gear = set("amemaru:" + k for k in t.EQ)
    accessories = set("amemaru:" + os.path.basename(p)[:-5]
                      for p in __import__("glob").glob(os.path.join(t.R, "accessories", "*.json")))
    tower = set(shops.TOWER_MATERIALS)
    original = t.price

    def sellable_price(only=None):
        def price(item):
            if item in gear or item in accessories or (only is not None and item not in only):
                return 0
            return original(item)
        return price

    rows = []
    for floor in range(1, 20):
        rep = t.floor_report(floor)
        combat = sum(row["count"] * row["ttk"] for row in rep["enemies"])
        lap = combat * TRAVEL
        income = {}
        for key, only in (("before", tower), ("after", None)):
            t.price = sellable_price(only)
            field = sum(t.loot_value(n) * c for n, c in t.field_enemies(floor).items()) + sum(t.loot_value(n) for n in t.guardians(floor))
            boss = sum(t.loot_value(b) for b in t.boss_bodies(floor))
            income[key] = (field * BUYBACK, boss * BUYBACK)
        t.price = original
        rows.append({"floor": floor, "lap": lap, "before": income["before"][0], "after": income["after"][0],
                     "boss": income["after"][1], "hour": income["after"][0] / lap * 3600.0 if lap > 0 else 0.0,
                     "hour_before": income["before"][0] / lap * 3600.0 if lap > 0 else 0.0})

    print("階  1周  1周の稼ぎ（前→後）   1時間の稼ぎ（前→後）  ボス1回の素材")
    for r in rows:
        print("%2d %4.0f秒 %6.0f → %6.0f ノット  %7.0f → %7.0f ノット  %6.0f ノット" % (
            r["floor"], r["lap"], r["before"], r["after"], r["hour_before"], r["hour"], r["boss"]))

    bad = 0
    print()
    for band, floors in BANDS.items():
        hour = statistics.median(r["hour"] for r in rows if r["floor"] in floors)
        before = statistics.median(r["hour_before"] for r in rows if r["floor"] in floors)
        per_second = hour / 3600.0
        item, percent, old, name = REFERENCE[band]
        wait = percent / HP_REGEN
        target = PREMIUM * wait * per_second
        rate = getattr(shops, name)
        print("%s の段（%d〜%d階）：1時間の稼ぎのまん中 %.0f ノット（前 %.0f）・1秒 %.2f ノット" % (
            band, floors[0], floors[-1], hour, before, per_second))
        print("  %s（HP %d%%。待てば %.1f 秒）：目安 %.0f ノット ＝ 前の %d の ×%.2f。build_shops.py の %s ＝ ×%.2f（%d ノット）" % (
            item, percent, wait, target, old, target / old, name, rate, shops.nice(old * rate)))
        if abs(rate - target / old) / (target / old) > 0.2:
            bad += 1
            print("  ！ 倍率が見込みから20%より離れています")
    if check and bad:
        sys.exit(1)


if __name__ == "__main__":
    main()
