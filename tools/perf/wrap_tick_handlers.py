#!/usr/bin/env python3
"""12月12日（Phase 9 その1）：毎tickの処理を、時間を測る形に包む（Perf.begin / Perf.end）。

  python3 tools/perf/wrap_tick_handlers.py [--check]

- `@SubscribeEvent public static void onServerTick(TickEvent.ServerTickEvent event) {` を、
  時間を測る onServerTick と、もとの中身の onServerTickTimed に分ける（名札は Perf.key(クラス.class)）。
- `onPlayerTick(TickEvent.PlayerTickEvent event)` も同じ（クライアントの側は測らない。名札は Perf.playerKey）。
- もう包んである所は、そのまま。--check は、包んでいない所があれば名前を出して 1 で終わる（書きかえない）。
"""
import glob
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "java", "jp", "amemaru", "lostconnection")
IMPORT = "import jp.amemaru.lostconnection.core.perf.Perf;"

SERVER = re.compile(r"(?P<i>    )@SubscribeEvent\n    public static void onServerTick\(TickEvent\.ServerTickEvent event\) \{\n")
PLAYER = re.compile(r"(?P<i>    )@SubscribeEvent\n    public static void onPlayerTick\(TickEvent\.PlayerTickEvent event\) \{\n")


def server_wrapper(cls):
    return (
        "    @SubscribeEvent\n"
        "    public static void onServerTick(TickEvent.ServerTickEvent event) {\n"
        "        long perfStart = Perf.begin(PERF_TICK);\n"
        "        try {\n"
        "            onServerTickTimed(event);\n"
        "        } finally {\n"
        "            Perf.end(PERF_TICK, perfStart);\n"
        "        }\n"
        "    }\n"
        "\n"
        "    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */\n"
        f"    private static final Perf.Key PERF_TICK = Perf.key({cls}.class);\n"
        "\n"
        "    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {\n"
    )


def player_wrapper(cls):
    return (
        "    @SubscribeEvent\n"
        "    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {\n"
        "        if (event.side != net.minecraftforge.fml.LogicalSide.SERVER) {\n"
        "            onPlayerTickTimed(event);\n"
        "            return;\n"
        "        }\n"
        "        long perfStart = Perf.begin(PERF_PLAYER);\n"
        "        try {\n"
        "            onPlayerTickTimed(event);\n"
        "        } finally {\n"
        "            Perf.end(PERF_PLAYER, perfStart);\n"
        "        }\n"
        "    }\n"
        "\n"
        "    /** 12月12日（Phase 9 その1）：このプレイヤーごとの処理にかかる時間を測る（/amemaru admin perf）。 */\n"
        f"    private static final Perf.Key PERF_PLAYER = Perf.playerKey({cls}.class);\n"
        "\n"
        "    private static void onPlayerTickTimed(TickEvent.PlayerTickEvent event) {\n"
    )


def add_import(text):
    if IMPORT in text:
        return text
    imports = list(re.finditer(r"^import [^\n]+;\n", text, re.M))
    if not imports:
        package = re.search(r"^package [^\n]+;\n", text, re.M)
        return text[:package.end()] + "\n" + IMPORT + "\n" + text[package.end():]
    # 同じ並びの所（jp.amemaru の import の最後）に入れる。なければ import の最初
    ours = [m for m in imports if m.group(0).startswith("import jp.amemaru.")]
    if ours:
        at = ours[-1].end()
        return text[:at] + IMPORT + "\n" + text[at:]
    at = imports[0].start()
    return text[:at] + IMPORT + "\n" + text[at:]


def main():
    check = "--check" in sys.argv
    missing = []
    changed = 0
    for path in sorted(glob.glob(os.path.join(ROOT, "**", "*.java"), recursive=True)):
        with open(path, encoding="utf-8") as fp:
            text = fp.read()
        cls = os.path.splitext(os.path.basename(path))[0]
        new = text
        if SERVER.search(new) and "onServerTickTimed" not in new:
            missing.append(path)
            new = SERVER.sub(lambda m: server_wrapper(cls), new, count=1)
        if PLAYER.search(new) and "onPlayerTickTimed" not in new:
            missing.append(path)
            new = PLAYER.sub(lambda m: player_wrapper(cls), new, count=1)
        if new != text and not check:
            new = add_import(new)
            with open(path, "w", encoding="utf-8") as fp:
                fp.write(new)
            changed += 1
    if check:
        for path in missing:
            print("not timed:", os.path.relpath(path))
        sys.exit(1 if missing else 0)
    print("wrapped files:", changed)


if __name__ == "__main__":
    main()
