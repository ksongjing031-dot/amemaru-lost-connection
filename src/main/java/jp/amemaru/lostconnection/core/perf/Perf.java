package jp.amemaru.lostconnection.core.perf;

import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 12月12日（Phase 9 その1）：負荷を測る（Phase 0-B 11章「Phase 9で、サーバーの1tickの時間（目安50ミリ秒以内）を測りながら、
 * 敵と演出の上限を調整します」）。
 *
 * <ul>
 *   <li>1tickの時間：{@code ServerTickEvent} のはじめ（いちばん先）から終わり（いちばん後）まで。直近60秒ぶんを残す</li>
 *   <li>このModの処理ごとの時間：毎tickの処理（{@code ServerTickEvent}）とプレイヤーごとの処理（{@code PlayerTickEvent} など）は、
 *       それぞれの処理が {@link #begin}・{@link #end} ではさむ（{@link Key}）。バニラの {@code /perf start} の記録にも
 *       「amemaru:〇〇」の名前で出る</li>
 *   <li>敵：このModの敵の tick（{@code AmemaruMob#tick} の、AI・移動などをふくむ所）を、敵の種類ごとに</li>
 *   <li>通信は {@link NetStats}</li>
 * </ul>
 * 1秒（20tick）ごとに箱に移し、直近60秒ぶんを残す。サーバーのスレッドだけで書き、読む。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class Perf {
    /** 残しておく秒の数（1秒ごとの箱）。 */
    public static final int SECONDS = 60;
    /** 1tickの時間を残しておく数（直近60秒ぶん）。 */
    public static final int TICK_RING = 1200;
    /** 記録の間の1tickの時間の分け方（1ミリ秒ずつ。最後の箱は、それより長いもの）。 */
    public static final int HISTOGRAM = 1001;

    /** 処理の種類。 */
    public enum Kind {
        /** 毎tickの処理（{@code ServerTickEvent}）。 */
        SERVER,
        /** プレイヤーごと・生き物ごとの処理（{@code PlayerTickEvent}・{@code LivingTickEvent}）。 */
        PLAYER
    }

    /** 時間を測る処理ひとつ（クラスごと）。 */
    public static final class Key {
        private final String name;
        private final String group;
        private final Kind kind;
        private final String section;
        private long nanos;
        private long peak;
        private long calls;
        private final long[] bucketNanos = new long[SECONDS];
        private final long[] bucketPeak = new long[SECONDS];
        private final long[] bucketCalls = new long[SECONDS];

        private Key(String name, String group, Kind kind) {
            this.name = name;
            this.group = group;
            this.kind = kind;
            this.section = AmemaruMod.MOD_ID + ":" + name;
        }

        /** クラスの名前（例：{@code GardenService}）。 */
        public String name() {
            return name;
        }

        /** パッケージの一つ目（例：{@code tower}）。表示の分類に使う。 */
        public String group() {
            return group;
        }

        public Kind kind() {
            return kind;
        }
    }

    /** 敵の種類ひとつ。 */
    private static final class EnemyStat {
        private final EntityType<?> type;
        private long nanos;
        private long ticks;
        private final long[] bucketNanos = new long[SECONDS];
        private final long[] bucketTicks = new long[SECONDS];

        private EnemyStat(EntityType<?> type) {
            this.type = type;
        }
    }

    private static final List<Key> KEYS = new CopyOnWriteArrayList<>();
    private static final Map<EntityType<?>, EnemyStat> ENEMIES = new IdentityHashMap<>();
    private static final List<Session> SESSIONS = new CopyOnWriteArrayList<>();

    private static final long[] SECOND_TICKS = new long[SECONDS];
    private static final long[] SECOND_TICK_NANOS = new long[SECONDS];
    private static final long[] SECOND_TICK_MAX = new long[SECONDS];
    private static final long[] SECOND_WALL = new long[SECONDS];
    private static final long[] SECOND_GC_COUNT = new long[SECONDS];
    private static final long[] SECOND_GC_MILLIS = new long[SECONDS];
    private static final long[] TICK_NANOS = new long[TICK_RING];

    private static long second;
    private static long tickCount;
    private static long tickStart;
    private static long secondStart;
    private static int ticksThisSecond;
    private static long tickNanosThisSecond;
    private static long tickMaxThisSecond;
    private static long lastGcCount = -1L;
    private static long lastGcMillis;
    @Nullable
    private static volatile MinecraftServer server;

    private Perf() {
    }

    // ---------------------------------------------------------------- 測る所から呼ぶ

    /** 毎tickの処理（{@code ServerTickEvent}）の名札。クラスの static な欄で1回だけ作る。 */
    public static Key key(Class<?> owner) {
        return register(owner, Kind.SERVER);
    }

    /** プレイヤーごと・生き物ごとの処理（{@code PlayerTickEvent}・{@code LivingTickEvent}）の名札。 */
    public static Key playerKey(Class<?> owner) {
        return register(owner, Kind.PLAYER);
    }

    private static Key register(Class<?> owner, Kind kind) {
        String name = owner.getSimpleName();
        String pkg = owner.getPackageName();
        String base = AmemaruMod.class.getPackageName() + ".";
        String group = pkg.startsWith(base) ? pkg.substring(base.length()) : pkg;
        int dot = group.indexOf('.');
        if (dot > 0) {
            group = group.substring(0, dot);
        }
        Key key = new Key(name, group, kind);
        KEYS.add(key);
        return key;
    }

    /** 処理のはじめ。返した値を {@link #end} に渡す。 */
    public static long begin(Key key) {
        MinecraftServer current = server;
        if (current != null) {
            ProfilerFiller profiler = current.getProfiler();
            profiler.push(key.section);
        }
        return System.nanoTime();
    }

    /** 処理の終わり。 */
    public static void end(Key key, long started) {
        long spent = System.nanoTime() - started;
        key.nanos += spent;
        key.calls++;
        if (spent > key.peak) {
            key.peak = spent;
        }
        MinecraftServer current = server;
        if (current != null) {
            current.getProfiler().pop();
        }
    }

    /** このModの敵の tick にかかった時間（サーバーのスレッドから）。 */
    public static void enemy(EntityType<?> type, long nanos) {
        EnemyStat stat = ENEMIES.get(type);
        if (stat == null) {
            stat = new EnemyStat(type);
            ENEMIES.put(type, stat);
        }
        stat.nanos += nanos;
        stat.ticks++;
    }

    // ---------------------------------------------------------------- tick のはじめと終わり

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        server = event.getServer();
        resetAll();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        server = null;
        SESSIONS.clear();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTickStart(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            if (server == null) {
                server = event.getServer();
            }
            tickStart = System.nanoTime();
            if (secondStart == 0L) {
                secondStart = tickStart;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTickEnd(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || tickStart == 0L) {
            return;
        }
        long now = System.nanoTime();
        long spent = now - tickStart;
        tickStart = 0L;
        TICK_NANOS[(int) (tickCount % TICK_RING)] = spent;
        tickCount++;
        ticksThisSecond++;
        tickNanosThisSecond += spent;
        if (spent > tickMaxThisSecond) {
            tickMaxThisSecond = spent;
        }
        for (Session session : SESSIONS) {
            session.addTick(spent);
        }
        if (ticksThisSecond >= 20) {
            roll(now);
            jp.amemaru.lostconnection.admin.perf.PerfService.afterSecond(event.getServer());
        }
    }

    private static void roll(long now) {
        int index = (int) (second % SECONDS);
        SECOND_TICKS[index] = ticksThisSecond;
        SECOND_TICK_NANOS[index] = tickNanosThisSecond;
        SECOND_TICK_MAX[index] = tickMaxThisSecond;
        SECOND_WALL[index] = Math.max(1L, now - secondStart);
        secondStart = now;
        long serverNanos = 0L;
        long playerNanos = 0L;
        for (Key key : KEYS) {
            key.bucketNanos[index] = key.nanos;
            key.bucketPeak[index] = key.peak;
            key.bucketCalls[index] = key.calls;
            if (key.kind == Kind.SERVER) {
                serverNanos += key.nanos;
            } else {
                playerNanos += key.nanos;
            }
            key.nanos = 0L;
            key.peak = 0L;
            key.calls = 0L;
        }
        long enemyNanos = 0L;
        long enemyTicks = 0L;
        for (EnemyStat stat : ENEMIES.values()) {
            stat.bucketNanos[index] = stat.nanos;
            stat.bucketTicks[index] = stat.ticks;
            enemyNanos += stat.nanos;
            enemyTicks += stat.ticks;
            stat.nanos = 0L;
            stat.ticks = 0L;
        }
        long[] net = NetStats.roll(index);
        long[] gc = gc();
        SECOND_GC_COUNT[index] = gc[0];
        SECOND_GC_MILLIS[index] = gc[1];
        for (Session session : SESSIONS) {
            session.addSecond(index, SECOND_WALL[index], serverNanos, playerNanos, enemyNanos, enemyTicks, net, gc);
        }
        second++;
        ticksThisSecond = 0;
        tickNanosThisSecond = 0L;
        tickMaxThisSecond = 0L;
    }

    private static long[] gc() {
        long count = 0L;
        long millis = 0L;
        try {
            for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
                count += Math.max(0L, bean.getCollectionCount());
                millis += Math.max(0L, bean.getCollectionTime());
            }
        } catch (RuntimeException e) {
            return new long[]{0L, 0L};
        }
        long[] delta = lastGcCount < 0L ? new long[]{0L, 0L} : new long[]{Math.max(0L, count - lastGcCount), Math.max(0L, millis - lastGcMillis)};
        lastGcCount = count;
        lastGcMillis = millis;
        return delta;
    }

    private static void resetAll() {
        second = 0L;
        tickCount = 0L;
        tickStart = 0L;
        secondStart = 0L;
        ticksThisSecond = 0;
        tickNanosThisSecond = 0L;
        tickMaxThisSecond = 0L;
        Arrays.fill(SECOND_TICKS, 0L);
        Arrays.fill(SECOND_TICK_NANOS, 0L);
        Arrays.fill(SECOND_TICK_MAX, 0L);
        Arrays.fill(SECOND_WALL, 0L);
        Arrays.fill(SECOND_GC_COUNT, 0L);
        Arrays.fill(SECOND_GC_MILLIS, 0L);
        Arrays.fill(TICK_NANOS, 0L);
        for (Key key : KEYS) {
            key.nanos = 0L;
            key.peak = 0L;
            key.calls = 0L;
            Arrays.fill(key.bucketNanos, 0L);
            Arrays.fill(key.bucketPeak, 0L);
            Arrays.fill(key.bucketCalls, 0L);
        }
        ENEMIES.clear();
        NetStats.reset();
        SESSIONS.clear();
    }

    // ---------------------------------------------------------------- 読む

    /** これまでに数え終えた秒の数。 */
    public static long seconds() {
        return second;
    }

    /** これまでに測った tick の数。 */
    /** 前の tick 全体にかかった時間（ナノ秒。まだ測っていなければ 0。12月12日：階を少しずつ建てる時間の目安に）。 */
    public static long lastTickNanos() {
        return tickCount <= 0 ? 0L : TICK_NANOS[(int) ((tickCount - 1) % TICK_RING)];
    }

    public static long ticks() {
        return tickCount;
    }

    /** 名札の一覧（測る処理の数を確かめる）。 */
    public static List<Key> keys() {
        return List.copyOf(KEYS);
    }

    /** 直近 {@code seconds} 秒（数え終えた秒だけ。1〜59）のようす。 */
    public static Window window(int seconds) {
        int wanted = Math.max(1, Math.min(SECONDS - 1, seconds));
        int available = (int) Math.min(wanted, second);
        int[] indexes = new int[available];
        for (int i = 0; i < available; i++) {
            indexes[i] = (int) ((second - 1 - i) % SECONDS);
        }
        long ticks = 0L;
        long tickNanos = 0L;
        long tickMax = 0L;
        long wall = 0L;
        long gcCount = 0L;
        long gcMillis = 0L;
        for (int index : indexes) {
            ticks += SECOND_TICKS[index];
            tickNanos += SECOND_TICK_NANOS[index];
            tickMax = Math.max(tickMax, SECOND_TICK_MAX[index]);
            wall += SECOND_WALL[index];
            gcCount += SECOND_GC_COUNT[index];
            gcMillis += SECOND_GC_MILLIS[index];
        }
        List<KeyTime> keys = new ArrayList<>();
        long serverNanos = 0L;
        long playerNanos = 0L;
        for (Key key : KEYS) {
            long nanos = 0L;
            long peak = 0L;
            long calls = 0L;
            for (int index : indexes) {
                nanos += key.bucketNanos[index];
                peak = Math.max(peak, key.bucketPeak[index]);
                calls += key.bucketCalls[index];
            }
            if (key.kind == Kind.SERVER) {
                serverNanos += nanos;
            } else {
                playerNanos += nanos;
            }
            if (calls > 0L) {
                keys.add(new KeyTime(key, nanos, peak, calls));
            }
        }
        keys.sort(Comparator.comparingLong(KeyTime::nanos).reversed());
        List<EnemyTime> enemies = new ArrayList<>();
        long enemyNanos = 0L;
        long enemyTicks = 0L;
        for (EnemyStat stat : ENEMIES.values()) {
            long nanos = 0L;
            long count = 0L;
            for (int index : indexes) {
                nanos += stat.bucketNanos[index];
                count += stat.bucketTicks[index];
            }
            enemyNanos += nanos;
            enemyTicks += count;
            if (count > 0L) {
                enemies.add(new EnemyTime(stat.type, nanos, count));
            }
        }
        enemies.sort(Comparator.comparingLong(EnemyTime::nanos).reversed());
        long tickWindow = Math.min(ticks, Math.min(tickCount, TICK_RING));
        long[] recent = new long[(int) tickWindow];
        for (int i = 0; i < tickWindow; i++) {
            recent[i] = TICK_NANOS[(int) ((tickCount - 1 - i) % TICK_RING)];
        }
        Arrays.sort(recent);
        long p95 = recent.length == 0 ? 0L : recent[Math.min(recent.length - 1, (int) Math.ceil(recent.length * 0.95) - 1)];
        return new Window(available, ticks, tickNanos, tickMax, p95, wall, serverNanos, playerNanos, enemyNanos, enemyTicks, keys,
                enemies, NetStats.rows(true, indexes), NetStats.rows(false, indexes), gcCount, gcMillis);
    }

    /** 処理ひとつの、窓の間の時間。 */
    public record KeyTime(Key key, long nanos, long peak, long calls) {
    }

    /** 敵の種類ひとつの、窓の間の時間（{@code ticks} は「体 × tick」の数）。 */
    public record EnemyTime(EntityType<?> type, long nanos, long ticks) {
    }

    /** 直近の数秒のようす。 */
    public record Window(int seconds, long ticks, long tickNanos, long tickMax, long tickP95, long wallNanos, long serverNanos,
                         long playerNanos, long enemyNanos, long enemyTicks, List<KeyTime> keys, List<EnemyTime> enemies,
                         List<NetStats.Row> mod, List<NetStats.Row> vanilla, long gcCount, long gcMillis) {
        public double avgTickMs() {
            return ticks == 0L ? 0.0 : tickNanos / 1.0E6 / ticks;
        }

        public double maxTickMs() {
            return tickMax / 1.0E6;
        }

        public double p95TickMs() {
            return tickP95 / 1.0E6;
        }

        public double tps() {
            return wallNanos <= 0L ? 20.0 : Math.min(20.0, ticks / (wallNanos / 1.0E9));
        }

        /** 窓の間の合計を、1tickあたりのミリ秒に。 */
        public double perTickMs(long nanos) {
            return ticks == 0L ? 0.0 : nanos / 1.0E6 / ticks;
        }

        /** 窓の間の数を、1秒あたりに。 */
        public double perSecond(long count) {
            return wallNanos <= 0L ? 0.0 : count / (wallNanos / 1.0E9);
        }

        /** このModの処理の合計（毎tick・プレイヤーごと・敵）の、1tickあたりのミリ秒。 */
        public double modMs() {
            return perTickMs(serverNanos + playerNanos + enemyNanos);
        }

        /** 敵1体の1tickあたりのミリ秒。 */
        public double enemyPerMobMs() {
            return enemyTicks == 0L ? 0.0 : enemyNanos / 1.0E6 / enemyTicks;
        }

        /** 敵の数の平均（窓の間）。 */
        public double enemyAverage() {
            return ticks == 0L ? 0.0 : enemyTicks / (double) ticks;
        }

        public long modCount() {
            long sum = 0L;
            for (NetStats.Row row : mod) {
                sum += row.count();
            }
            return sum;
        }

        public long modBytes() {
            long sum = 0L;
            for (NetStats.Row row : mod) {
                sum += row.bytes();
            }
            return sum;
        }

        public long vanillaCount() {
            long sum = 0L;
            for (NetStats.Row row : vanilla) {
                sum += row.count();
            }
            return sum;
        }

        /** バニラの粒の通信の数。 */
        public long particleCount() {
            for (NetStats.Row row : vanilla) {
                if (NetStats.PARTICLES.equals(row.name())) {
                    return row.count();
                }
            }
            return 0L;
        }
    }

    // ---------------------------------------------------------------- 記録の間のまとめ

    /** 記録（{@code perf log}・{@code perf stress}）の間を、はじめから足し合わせる。 */
    public static Session openSession() {
        Session session = new Session();
        SESSIONS.add(session);
        return session;
    }

    public static void closeSession(Session session) {
        SESSIONS.remove(session);
    }

    /** 記録の間の足し合わせ。 */
    public static final class Session {
        private final int[] histogram = new int[HISTOGRAM];
        private long ticks;
        private long tickNanos;
        private long tickMax;
        private long wallNanos;
        private long serverNanos;
        private long playerNanos;
        private long enemyNanos;
        private long enemyTicks;
        private long modCount;
        private long modBytes;
        private long particles;
        private long gcCount;
        private long gcMillis;
        private int seconds;
        private final Map<Key, Long> keyNanos = new HashMap<>();

        private Session() {
        }

        private void addTick(long nanos) {
            ticks++;
            tickNanos += nanos;
            tickMax = Math.max(tickMax, nanos);
            histogram[(int) Math.min(HISTOGRAM - 1, nanos / 1_000_000L)]++;
        }

        private void addSecond(int index, long wall, long server, long player, long enemy, long enemyCount, long[] net, long[] gc) {
            seconds++;
            wallNanos += wall;
            serverNanos += server;
            playerNanos += player;
            enemyNanos += enemy;
            enemyTicks += enemyCount;
            modCount += net[0];
            modBytes += net[1];
            particles += net[2];
            gcCount += gc[0];
            gcMillis += gc[1];
            for (Key key : KEYS) {
                long nanos = key.bucketNanos[index];
                if (nanos > 0L) {
                    keyNanos.merge(key, nanos, Long::sum);
                }
            }
        }

        public long ticks() {
            return ticks;
        }

        public int seconds() {
            return seconds;
        }

        public double avgTickMs() {
            return ticks == 0L ? 0.0 : tickNanos / 1.0E6 / ticks;
        }

        public double maxTickMs() {
            return tickMax / 1.0E6;
        }

        /** 1tickの時間の、下から {@code fraction}（0〜1）の所（ミリ秒。1ミリ秒きざみ）。 */
        public double percentileMs(double fraction) {
            if (ticks == 0L) {
                return 0.0;
            }
            long target = (long) Math.ceil(ticks * fraction);
            long seen = 0L;
            for (int ms = 0; ms < HISTOGRAM; ms++) {
                seen += histogram[ms];
                if (seen >= target) {
                    return ms + 1;
                }
            }
            return HISTOGRAM;
        }

        /** {@code limitMs} を超えた tick の数。 */
        public long ticksOver(double limitMs) {
            long count = 0L;
            for (int ms = (int) Math.floor(limitMs); ms < HISTOGRAM; ms++) {
                count += histogram[ms];
            }
            return count;
        }

        public double perTickMs(long nanos) {
            return ticks == 0L ? 0.0 : nanos / 1.0E6 / ticks;
        }

        public double serverMs() {
            return perTickMs(serverNanos);
        }

        public double playerMs() {
            return perTickMs(playerNanos);
        }

        public double enemyMs() {
            return perTickMs(enemyNanos);
        }

        public double modMs() {
            return perTickMs(serverNanos + playerNanos + enemyNanos);
        }

        public double enemyPerMobMs() {
            return enemyTicks == 0L ? 0.0 : enemyNanos / 1.0E6 / enemyTicks;
        }

        public double enemyAverage() {
            return ticks == 0L ? 0.0 : enemyTicks / (double) ticks;
        }

        public double perSecond(long count) {
            return wallNanos <= 0L ? 0.0 : count / (wallNanos / 1.0E9);
        }

        public double modKbPerSecond() {
            return perSecond(modBytes) / 1024.0;
        }

        public double modPacketsPerSecond() {
            return perSecond(modCount);
        }

        public double particlesPerSecond() {
            return perSecond(particles);
        }

        public long gcCount() {
            return gcCount;
        }

        public long gcMillis() {
            return gcMillis;
        }

        /** 重い処理の上位（記録の間の1tickあたり）。 */
        public List<Map.Entry<Key, Long>> topKeys(int count) {
            List<Map.Entry<Key, Long>> list = new ArrayList<>(keyNanos.entrySet());
            list.sort(Map.Entry.<Key, Long>comparingByValue().reversed());
            return list.subList(0, Math.min(count, list.size()));
        }
    }

    /** ミリ秒の見せ方（10未満は小数2けた、それより上は1けた）。 */
    public static String ms(double value) {
        return value < 10.0 ? String.format(Locale.ROOT, "%.2fms", value) : String.format(Locale.ROOT, "%.1fms", value);
    }
}
