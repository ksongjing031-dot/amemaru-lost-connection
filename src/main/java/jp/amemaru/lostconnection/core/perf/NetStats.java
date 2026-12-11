package jp.amemaru.lostconnection.core.perf;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import jp.amemaru.lostconnection.AmemaruMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.BiConsumer;

/**
 * 12月12日（Phase 9 その1）：通信を数える（Phase 0-B 11章「通信：変わったものだけを送る。演出は近くの人にだけ送る」の確かめ）。
 *
 * <ul>
 *   <li>このModの通信：サーバーからクライアントへの種類ごとの件数と大きさ（バイト）。{@code ModNetwork} の登録で、書き出し
 *       （encoder）を {@link #counted} で包む。まわりの何人に送っても、作るのは1回なので、件数は「作った数」</li>
 *   <li>バニラの通信：つながっている人ごとの送る口（Netty）に数える口を足し、種類ごとの件数を数える（粒の通信
 *       {@code ClientboundLevelParticlesPacket} など。こちらは送った人の数だけ数える）</li>
 * </ul>
 * どちらも 1秒ごとに {@link Perf} が箱に移す。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class NetStats {
    /** 粒の通信の名前。 */
    public static final String PARTICLES = "ClientboundLevelParticlesPacket";
    /** 送る口に足す数える口の名前。 */
    public static final String HANDLER = "amemaru_perf";

    private static final Map<Class<?>, Counter> MOD = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Counter> VANILLA = new ConcurrentHashMap<>();
    private static final CountingHandler COUNTING = new CountingHandler();

    private NetStats() {
    }

    /** 種類ひとつの数。 */
    private static final class Counter {
        private final String name;
        private final LongAdder count = new LongAdder();
        private final LongAdder bytes = new LongAdder();
        private final long[] bucketCount = new long[Perf.SECONDS];
        private final long[] bucketBytes = new long[Perf.SECONDS];

        private Counter(String name) {
            this.name = name;
        }
    }

    /** 種類ひとつの、窓の間の数。 */
    public record Row(String name, long count, long bytes) {
    }

    /** このModのパケットの書き出しを包み、件数と大きさを数える。 */
    public static <M> BiConsumer<M, FriendlyByteBuf> counted(BiConsumer<M, FriendlyByteBuf> encoder) {
        return (message, buf) -> {
            int start = buf.writerIndex();
            encoder.accept(message, buf);
            Counter counter = MOD.computeIfAbsent(message.getClass(), type -> new Counter(type.getSimpleName()));
            counter.count.increment();
            counter.bytes.add(Math.max(0, buf.writerIndex() - start));
        };
    }

    /** まだ箱に移していない（いまの1秒の）このModの件数（GameTest 用）。 */
    public static long pendingCount(Class<?> type) {
        Counter counter = MOD.get(type);
        return counter == null ? 0L : counter.count.sum();
    }

    /** バニラの通信を1件数える（Netty のスレッドから）。 */
    static void vanilla(Object message) {
        if (message instanceof BundlePacket<?> bundle) {
            for (Object inner : bundle.subPackets()) {
                vanilla(inner);
            }
            return;
        }
        Counter counter = VANILLA.computeIfAbsent(message.getClass(), type -> {
            String name = type.getName();
            return new Counter(name.substring(name.lastIndexOf('.') + 1));
        });
        counter.count.increment();
    }

    /** 1秒の終わり：箱に移す。返すのは {このModの件数, このModのバイト, 粒の通信の件数}。 */
    static long[] roll(int index) {
        long modCount = 0L;
        long modBytes = 0L;
        for (Counter counter : MOD.values()) {
            counter.bucketCount[index] = counter.count.sumThenReset();
            counter.bucketBytes[index] = counter.bytes.sumThenReset();
            modCount += counter.bucketCount[index];
            modBytes += counter.bucketBytes[index];
        }
        long particles = 0L;
        for (Counter counter : VANILLA.values()) {
            counter.bucketCount[index] = counter.count.sumThenReset();
            counter.bucketBytes[index] = 0L;
            if (PARTICLES.equals(counter.name)) {
                particles += counter.bucketCount[index];
            }
        }
        return new long[]{modCount, modBytes, particles};
    }

    static void reset() {
        for (Map<Class<?>, Counter> map : List.of(MOD, VANILLA)) {
            for (Counter counter : map.values()) {
                counter.count.reset();
                counter.bytes.reset();
                java.util.Arrays.fill(counter.bucketCount, 0L);
                java.util.Arrays.fill(counter.bucketBytes, 0L);
            }
        }
    }

    /** 窓の間の、種類ごとの数（多い順。このModは大きさの順、バニラは件数の順）。 */
    static List<Row> rows(boolean mod, int[] indexes) {
        List<Row> rows = new ArrayList<>();
        for (Counter counter : (mod ? MOD : VANILLA).values()) {
            long count = 0L;
            long bytes = 0L;
            for (int index : indexes) {
                count += counter.bucketCount[index];
                bytes += counter.bucketBytes[index];
            }
            if (count > 0L) {
                rows.add(new Row(counter.name, count, bytes));
            }
        }
        rows.sort(mod ? Comparator.comparingLong(Row::bytes).reversed() : Comparator.comparingLong(Row::count).reversed());
        return rows;
    }

    // ---------------------------------------------------------------- バニラの通信の数える口

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            attach(player);
        }
    }

    /** その人の送る口に、数える口を足す（足せないとき・もうあるときは何もしない）。 */
    public static boolean attach(ServerPlayer player) {
        try {
            if (player.connection == null || player.connection.connection == null) {
                return false;
            }
            Channel channel = player.connection.connection.channel();
            if (channel == null || channel.pipeline().get(HANDLER) != null) {
                return false;
            }
            channel.pipeline().addLast(HANDLER, COUNTING);
            return true;
        } catch (RuntimeException e) {
            AmemaruMod.LOGGER.debug("[amemaru] Could not count the packets of {} ({})", player.getGameProfile().getName(), e.toString());
            return false;
        }
    }

    /** 送るものを数えて、そのまま次へ渡す。 */
    @ChannelHandler.Sharable
    private static final class CountingHandler extends ChannelOutboundHandlerAdapter {
        @Override
        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
            try {
                vanilla(msg);
            } catch (RuntimeException ignored) {
                // 数えられなくても、送るものは止めない
            }
            super.write(ctx, msg, promise);
        }
    }
}
