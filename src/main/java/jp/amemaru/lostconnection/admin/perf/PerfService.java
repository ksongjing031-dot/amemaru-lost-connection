package jp.amemaru.lostconnection.admin.perf;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.core.config.ServerConfig;
import jp.amemaru.lostconnection.core.perf.Perf;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.TowerEnemyCap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 12月12日（Phase 9 その1）：負荷の見せ方と記録（{@code /amemaru admin perf}。Phase 0-B 11章）。
 *
 * <ul>
 *   <li>{@link #census}：いまの人・敵・チャンク・エンティティ・メモリの数（場所ごと）</li>
 *   <li>見張り（{@code perf watch}）：その管理者の画面の下に、1秒ごとに1行</li>
 *   <li>記録（{@code perf log}）：決めた秒ごとに、ワールドの {@code generated/amemaru/perf/perf-<日時>.csv} へ1行。止めると、
 *       まとめ（{@link #summaryLines}）をチャットと同じ名前の {@code .txt} に出す</li>
 *   <li>自動の記録：設定 {@code perfAutoLogSeconds}（初期60秒）ごとに {@code auto-<日付>.csv} へ1行（あとから重かった時を
 *       見られるように）</li>
 *   <li>重いときの知らせ：直近5秒の1tickの平均が設定 {@code perfWarnMs}（初期50ミリ秒）を超えたら、オンラインの管理者に
 *       知らせる（5分に1回まで。負荷のテストの間は知らせない）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class PerfService {
    /** 1tickの平均の目安（Phase 0-B 11章：50ミリ秒以内）。 */
    public static final double LIMIT_MS = 50.0;
    /** ふだんの目安【補完】（docs/phase9.md「負荷の目安」）。 */
    public static final double GOOD_MS = 25.0;
    /** 重いときの知らせの間（tick。5分）。 */
    public static final long ALERT_COOLDOWN = 20L * 60L * 5L;
    public static final String FOLDER = "perf";
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter FILE_DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter LINE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 記録のファイルの1行目（Excel で文字が化けないよう、はじめに BOM をつける）。 */
    public static final String HEADER = "時刻,記録の秒,人,塔の人,街の人,敵,塔の敵,ボス,負荷のテストの敵,1tick平均ms,1tick 95%ms,1tick最大ms,TPS,"
            + "毎tickの処理ms,プレイヤーごとms,敵ms,敵1体ms,通信件/秒,通信KB/秒,粒の通信件/秒,チャンク,エンティティ,メモリ使用MB,メモリ上限MB,"
            + "GC回,GCms,いちばん重い処理,その時間ms";

    private static final Set<UUID> WATCHERS = ConcurrentHashMap.newKeySet();
    @Nullable
    private static ManualLog manual;
    @Nullable
    private static Perf.Session autoSession;
    private static int autoSeconds;
    private static long lastAlert = Long.MIN_VALUE / 2;

    private PerfService() {
    }

    // ---------------------------------------------------------------- いまの数

    /** いまの数（場所ごと）。 */
    public static final class Census {
        public int players;
        public int playersTown;
        public int playersTower;
        public final Map<Integer, Integer> floorPlayers = new TreeMap<>();
        public int enemies;
        public int enemiesTown;
        public int enemiesTower;
        public int bosses;
        public int stress;
        public final Map<EntityType<?>, Integer> enemyTypes = new IdentityHashMap<>();
        public int entities;
        public int chunks;
        public int chunksTown;
        public int chunksTower;
        public long memoryUsed;
        public long memoryMax;
    }

    /** いまの数を数える（全部のエンティティを見るので、毎tickは呼ばない）。 */
    public static Census census(MinecraftServer server) {
        Census census = new Census();
        for (ServerLevel level : server.getAllLevels()) {
            boolean town = level.dimension() == Level.OVERWORLD;
            boolean tower = level.dimension() == FloorDefs.TOWER;
            int chunks = level.getChunkSource().getLoadedChunksCount();
            census.chunks += chunks;
            if (town) {
                census.chunksTown += chunks;
            } else if (tower) {
                census.chunksTower += chunks;
            }
            for (ServerPlayer player : level.players()) {
                census.players++;
                if (town) {
                    census.playersTown++;
                } else if (tower) {
                    census.playersTower++;
                    FloorDef floor = FloorDefs.floorAt(level, player.position());
                    if (floor != null) {
                        census.floorPlayers.merge(floor.number(), 1, Integer::sum);
                    }
                }
            }
            for (Entity entity : level.getAllEntities()) {
                census.entities++;
                if (!(entity instanceof AmemaruMob mob) || !mob.isAlive()) {
                    continue;
                }
                census.enemies++;
                census.enemyTypes.merge(mob.getType(), 1, Integer::sum);
                if (mob instanceof AmemaruBoss) {
                    census.bosses++;
                }
                if (PerfStress.isStress(mob)) {
                    census.stress++;
                }
                if (town) {
                    census.enemiesTown++;
                } else if (tower) {
                    census.enemiesTower++;
                }
            }
        }
        Runtime runtime = Runtime.getRuntime();
        census.memoryUsed = runtime.totalMemory() - runtime.freeMemory();
        census.memoryMax = runtime.maxMemory();
        return census;
    }

    // ---------------------------------------------------------------- 1秒ごと

    /** 1秒ごと（{@link Perf} から。サーバーのスレッド）。 */
    public static void afterSecond(MinecraftServer server) {
        try {
            PerfStress.afterSecond(server);
            watch(server);
            if (manual != null) {
                manual.afterSecond(server);
            }
            autoLog(server);
            alert(server);
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.warn("[amemaru][perf] {}", e.toString());
        }
    }

    // ---------------------------------------------------------------- 見張り（画面の下に1秒ごと）

    /** 見張りを出す・消す。変わったら true。 */
    public static boolean watch(ServerPlayer player, boolean on) {
        boolean changed = on ? WATCHERS.add(player.getUUID()) : WATCHERS.remove(player.getUUID());
        if (on) {
            // ヘイトの表と同じ行を使うので、ヘイトの表は止める
            jp.amemaru.lostconnection.admin.DebugWatch.hate(player, false);
        } else if (changed) {
            player.displayClientMessage(Component.empty(), true);
        }
        return changed;
    }

    public static boolean watching(ServerPlayer player) {
        return WATCHERS.contains(player.getUUID());
    }

    private static void watch(MinecraftServer server) {
        if (WATCHERS.isEmpty()) {
            return;
        }
        Perf.Window window = Perf.window(1);
        Census census = census(server);
        Component line = watchLine(window, census);
        for (UUID id : List.copyOf(WATCHERS)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) {
                WATCHERS.remove(id);
                continue;
            }
            player.displayClientMessage(line, true);
        }
    }

    /** 見張りの1行。 */
    public static Component watchLine(Perf.Window window, Census census) {
        return Component.translatable("commands.amemaru.perf.watch", Perf.ms(window.avgTickMs()), Perf.ms(window.maxTickMs()),
                Perf.ms(window.modMs()), census.enemies, kb(window.perSecond(window.modBytes())),
                whole(window.perSecond(window.particleCount())), gb(census.memoryUsed), gb(census.memoryMax))
                .withStyle(tickColor(window.avgTickMs()));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WATCHERS.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- 記録

    /** 記録の間の、いちばん多いとき。 */
    public static final class Peaks {
        public int players;
        public int enemies;
        public long memory;

        void add(Census census) {
            players = Math.max(players, census.players);
            enemies = Math.max(enemies, census.enemies);
            memory = Math.max(memory, census.memoryUsed);
        }
    }

    /** 管理者が始めた記録（{@code perf log on}）。 */
    private static final class ManualLog {
        private final Path file;
        private final int interval;
        private final Perf.Session whole;
        private final Peaks peaks = new Peaks();
        private final String who;
        private Perf.Session part;
        private int seconds;
        private int lines;

        private ManualLog(Path file, int interval, String who) {
            this.file = file;
            this.interval = interval;
            this.who = who;
            this.whole = Perf.openSession();
            this.part = Perf.openSession();
        }

        private void afterSecond(MinecraftServer server) {
            seconds++;
            if (seconds % interval != 0) {
                return;
            }
            Census census = census(server);
            peaks.add(census);
            append(file, csvLine(part, census, seconds));
            lines++;
            Perf.closeSession(part);
            part = Perf.openSession();
        }
    }

    /** 記録しているファイル（していなければ null）。 */
    @Nullable
    public static Path logFile() {
        return manual == null ? null : manual.file;
    }

    /** 記録を始める。始めたら書くファイル、始められなければ null（{@code problem} に理由）。 */
    @Nullable
    public static Path startLog(MinecraftServer server, int interval, String who, StringBuilder problem) {
        if (manual != null) {
            problem.append(folder(server).relativize(manual.file).toString());
            return null;
        }
        Path file = folder(server).resolve("perf-" + LocalDateTime.now().format(FILE_TIME) + ".csv");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "﻿" + HEADER + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            problem.append(e.getMessage());
            return null;
        }
        manual = new ManualLog(file, Math.max(1, Math.min(600, interval)), who);
        AmemaruMod.LOGGER.info("[amemaru][perf] {} started a performance log: {}", who, file);
        return file;
    }

    /** 記録を止め、まとめを返す（していなければ null）。まとめは、同じ名前の .txt にも書く。 */
    @Nullable
    public static List<Component> stopLog(MinecraftServer server) {
        ManualLog log = manual;
        if (log == null) {
            return null;
        }
        manual = null;
        Perf.closeSession(log.whole);
        Perf.closeSession(log.part);
        log.peaks.add(census(server));
        String duration = duration(log.whole.seconds());
        List<Component> lines = summaryLines(log.whole, log.peaks, duration);
        StringBuilder text = new StringBuilder();
        text.append("負荷の記録のまとめ（").append(LocalDateTime.now().format(LINE_TIME)).append("・").append(log.who).append("）\n");
        text.append("記録のファイル：").append(log.file.getFileName()).append("（").append(log.lines).append("行・")
                .append(log.interval).append("秒ごと）\n");
        for (Component line : lines) {
            text.append(line.getString()).append('\n');
        }
        String name = log.file.getFileName().toString();
        Path summary = log.file.resolveSibling(name.substring(0, name.length() - 4) + ".txt");
        try {
            Files.writeString(summary, text.toString(), StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            AmemaruMod.LOGGER.warn("[amemaru][perf] Could not write the summary ({})", e.toString());
        }
        AmemaruMod.LOGGER.info("[amemaru][perf] performance log stopped: {}\n{}", log.file, text);
        return lines;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (manual != null) {
            stopLog(event.getServer());
        }
        if (autoSession != null) {
            Perf.closeSession(autoSession);
            autoSession = null;
        }
        autoSeconds = 0;
        WATCHERS.clear();
        lastAlert = Long.MIN_VALUE / 2;
    }

    private static void autoLog(MinecraftServer server) {
        int interval = ServerConfig.value(ServerConfig.PERF_AUTO_LOG_SECONDS);
        if (interval <= 0) {
            if (autoSession != null) {
                Perf.closeSession(autoSession);
                autoSession = null;
            }
            return;
        }
        if (autoSession == null) {
            autoSession = Perf.openSession();
            autoSeconds = 0;
            return;
        }
        autoSeconds++;
        if (autoSeconds % interval != 0) {
            return;
        }
        Path file = folder(server).resolve("auto-" + LocalDateTime.now().format(FILE_DAY) + ".csv");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, "﻿" + HEADER + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE);
            }
        } catch (IOException e) {
            AmemaruMod.LOGGER.warn("[amemaru][perf] Could not write the automatic log ({})", e.toString());
        }
        append(file, csvLine(autoSession, census(server), Perf.seconds()));
        Perf.closeSession(autoSession);
        autoSession = Perf.openSession();
    }

    /** 記録のフォルダ（ワールドの generated/amemaru/perf）。 */
    public static Path folder(MinecraftServer server) {
        return server.getWorldPath(LevelResource.GENERATED_DIR).resolve(AmemaruMod.MOD_ID).resolve(FOLDER);
    }

    private static void append(Path file, String line) {
        try {
            Files.writeString(file, line + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            AmemaruMod.LOGGER.warn("[amemaru][perf] Could not write {} ({})", file.getFileName(), e.toString());
        }
    }

    /** 記録の1行（{@link #HEADER} の順）。 */
    public static String csvLine(Perf.Session part, Census census, long second) {
        List<Map.Entry<Perf.Key, Long>> top = part.topKeys(1);
        String topName = top.isEmpty() ? "" : top.get(0).getKey().group() + "/" + top.get(0).getKey().name();
        double topMs = top.isEmpty() ? 0.0 : part.perTickMs(top.get(0).getValue());
        double tps = part.ticks() == 0L || part.seconds() == 0 ? 20.0 : Math.min(20.0, part.ticks() / (double) part.seconds());
        return String.join(",",
                LocalDateTime.now().format(LINE_TIME),
                Long.toString(second),
                Integer.toString(census.players),
                Integer.toString(census.playersTower),
                Integer.toString(census.playersTown),
                Integer.toString(census.enemies),
                Integer.toString(census.enemiesTower),
                Integer.toString(census.bosses),
                Integer.toString(census.stress),
                number(part.avgTickMs(), 2),
                number(part.percentileMs(0.95), 0),
                number(part.maxTickMs(), 2),
                number(tps, 1),
                number(part.serverMs(), 3),
                number(part.playerMs(), 3),
                number(part.enemyMs(), 3),
                number(part.enemyPerMobMs(), 4),
                number(part.modPacketsPerSecond(), 1),
                number(part.modKbPerSecond(), 2),
                number(part.particlesPerSecond(), 1),
                Integer.toString(census.chunks),
                Integer.toString(census.entities),
                Long.toString(census.memoryUsed / (1024L * 1024L)),
                Long.toString(census.memoryMax / (1024L * 1024L)),
                Long.toString(part.gcCount()),
                Long.toString(part.gcMillis()),
                topName,
                number(topMs, 3));
    }

    /** 記録のまとめの行（チャットとファイル）。 */
    public static List<Component> summaryLines(Perf.Session session, Peaks peaks, String duration) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("commands.amemaru.perf.summary.title", duration, session.ticks()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("commands.amemaru.perf.summary.tick", Perf.ms(session.avgTickMs()),
                Perf.ms(session.percentileMs(0.95)), Perf.ms(session.maxTickMs())).withStyle(tickColor(session.avgTickMs())));
        lines.add(Component.translatable("commands.amemaru.perf.summary.mod", Perf.ms(session.serverMs()), Perf.ms(session.playerMs()),
                Perf.ms(session.enemyMs()), String.format(Locale.ROOT, "%.3fms", session.enemyPerMobMs())).withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.summary.peak", peaks.players, peaks.enemies, gb(peaks.memory))
                .withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("commands.amemaru.perf.summary.net", whole(session.modPacketsPerSecond()),
                kb(session.modKbPerSecond() * 1024.0), whole(session.particlesPerSecond())).withStyle(ChatFormatting.WHITE));
        MutableComponent top = Component.empty();
        List<Map.Entry<Perf.Key, Long>> keys = session.topKeys(5);
        for (int i = 0; i < keys.size(); i++) {
            if (i > 0) {
                top.append("、");
            }
            top.append(keyName(keys.get(i).getKey())).append(" " + Perf.ms(session.perTickMs(keys.get(i).getValue())));
        }
        if (keys.isEmpty()) {
            top.append(Component.translatable("commands.amemaru.perf.top.none"));
        }
        lines.add(Component.translatable("commands.amemaru.perf.summary.top", top).withStyle(ChatFormatting.GRAY));
        long over = session.ticksOver(LIMIT_MS);
        if (session.avgTickMs() <= LIMIT_MS) {
            lines.add(Component.translatable("commands.amemaru.perf.summary.ok", Perf.ms(LIMIT_MS), Perf.ms(LIMIT_MS), over)
                    .withStyle(ChatFormatting.GREEN));
        } else {
            lines.add(Component.translatable("commands.amemaru.perf.summary.over", Perf.ms(LIMIT_MS), Perf.ms(LIMIT_MS), over)
                    .withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    // ---------------------------------------------------------------- 重いときの知らせ

    private static void alert(MinecraftServer server) {
        double limit = ServerConfig.value(ServerConfig.PERF_WARN_MS);
        if (limit <= 0.0 || PerfStress.running() || Perf.seconds() < 5L) {
            return;
        }
        Perf.Window window = Perf.window(5);
        if (window.avgTickMs() <= limit || server.getTickCount() - lastAlert < ALERT_COOLDOWN) {
            return;
        }
        lastAlert = server.getTickCount();
        Component heaviest = window.keys().isEmpty() ? Component.translatable("commands.amemaru.perf.alert.none")
                : Component.empty().append(keyName(window.keys().get(0).key())).append(" " + Perf.ms(window.perTickMs(window.keys().get(0).nanos())));
        Component message = Component.translatable("commands.amemaru.perf.alert", Perf.ms(window.avgTickMs()), Perf.ms(limit), heaviest)
                .withStyle(ChatFormatting.RED);
        AmemaruMod.LOGGER.warn("[amemaru][perf] The server is slow: {} per tick on average (limit {}). Heaviest: {}",
                Perf.ms(window.avgTickMs()), Perf.ms(limit), heaviest.getString());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.hasPermissions(2)) {
                player.sendSystemMessage(message);
            }
        }
    }

    // ---------------------------------------------------------------- 見せ方

    /** 処理の名前（分類・クラスの名前）。 */
    public static Component keyName(Perf.Key key) {
        return Component.translatableWithFallback("commands.amemaru.perf.group." + key.group(), key.group())
                .append("・" + key.name());
    }

    /** 1tickの時間の色（25ミリ秒まで緑、50ミリ秒まで黄、それより上は赤）。 */
    public static ChatFormatting tickColor(double ms) {
        return ms <= GOOD_MS ? ChatFormatting.GREEN : ms <= LIMIT_MS ? ChatFormatting.YELLOW : ChatFormatting.RED;
    }

    public static String kb(double bytes) {
        return String.format(Locale.ROOT, "%.1fKB", bytes / 1024.0);
    }

    public static String gb(long bytes) {
        return String.format(Locale.ROOT, "%.1fGB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    public static String whole(double value) {
        return String.format(Locale.ROOT, "%.0f", value);
    }

    public static String number(double value, int digits) {
        return String.format(Locale.ROOT, "%." + digits + "f", value);
    }

    /** 秒を「〇分〇秒」に。 */
    public static String duration(long seconds) {
        long minutes = seconds / 60L;
        long rest = seconds % 60L;
        if (minutes >= 60L) {
            return (minutes / 60L) + "時間" + (minutes % 60L) + "分";
        }
        return minutes > 0L ? minutes + "分" + rest + "秒" : rest + "秒";
    }

    /** 上限の見せ方（0 は「なし」）。 */
    public static Component cap(int cap) {
        return cap <= 0 ? Component.translatable("commands.amemaru.perf.unlimited") : Component.literal(Integer.toString(cap));
    }

    /** 塔の敵の、いまの数と上限。 */
    public static int towerCount(MinecraftServer server) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        return tower == null ? 0 : TowerEnemyCap.count(tower);
    }
}
