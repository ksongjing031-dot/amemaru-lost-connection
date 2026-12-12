package jp.amemaru.lostconnection.admin;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.boss.AmemaruBoss;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.DebugS2C;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 12月7日（その19の3の7）：管理者の確かめ用の表示（Phase 0-B 10章「debug hitbox・debug hate：当たり判定とヘイトを表示する」）。
 *
 * <ul>
 *   <li>{@code debug hitbox on|off}：その人の画面に、当たり判定の箱を出す（バニラの F3+B と同じ表示。ボスの大きな見た目と、実際の
 *       当たり判定のずれを確かめる）。攻撃の当たる範囲は、これまでどおり予兆（地面の線や円）で見える</li>
 *   <li>{@code debug hate on|off}：その人のいちばん近く（32ブロック。ボスを先に）の敵の、ヘイト（敵視）の表を、0.5秒ごとに画面の下の
 *       行に出す（高い順に5人まで。いま狙っている人に「▶」）</li>
 * </ul>
 * 本人だけのもの。ログアウトとサーバーの停止で消える。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class DebugWatch {
    public static final double HATE_RANGE = 32.0;
    public static final int HATE_ROWS = 5;
    private static final Set<UUID> HATE = ConcurrentHashMap.newKeySet();

    private DebugWatch() {
    }

    /** 当たり判定の箱を、その人の画面に出す・消す。 */
    public static void hitbox(ServerPlayer player, boolean on) {
        ModNetwork.sendTo(player, new DebugS2C(DebugS2C.HITBOX, on));
    }

    /** ヘイトの表を出す・消す。変わったら true。 */
    public static boolean hate(ServerPlayer player, boolean on) {
        boolean changed = on ? HATE.add(player.getUUID()) : HATE.remove(player.getUUID());
        if (!on && changed) {
            player.displayClientMessage(Component.empty(), true);
        }
        return changed;
    }

    public static boolean watchingHate(ServerPlayer player) {
        return HATE.contains(player.getUUID());
    }

    /** いちばん近く（{@code range}）の、ヘイトの表のある敵（ボスを先に。なければ、表がなくても、いちばん近い敵）。 */
    @Nullable
    public static AmemaruMob nearest(ServerPlayer viewer, double range) {
        AmemaruMob best = null;
        double bestScore = Double.MAX_VALUE;
        for (AmemaruMob mob : viewer.level().getEntitiesOfClass(AmemaruMob.class, viewer.getBoundingBox().inflate(range),
                m -> m.isAlive() && m.distanceToSqr(viewer) <= range * range)) {
            double score = mob.distanceToSqr(viewer);
            if (mob.threatTable().isEmpty()) {
                score += 1.0e6;
            }
            if (!(mob instanceof AmemaruBoss)) {
                score += 1.0e4;
            }
            if (score < bestScore) {
                bestScore = score;
                best = mob;
            }
        }
        return best;
    }

    /** ヘイトの表（高い順）。名前はいる人の名前（いなければ、UUIDの頭）。 */
    public static List<Map.Entry<String, Double>> ranked(MinecraftServer server, AmemaruMob mob, int rows) {
        List<Map.Entry<UUID, Double>> entries = new ArrayList<>(mob.threatTable().entrySet());
        entries.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        List<Map.Entry<String, Double>> out = new ArrayList<>();
        for (Map.Entry<UUID, Double> e : entries) {
            if (out.size() >= rows) {
                break;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            String name = player != null ? player.getGameProfile().getName() : e.getKey().toString().substring(0, 8);
            out.add(Map.entry(name, e.getValue()));
        }
        return out;
    }

    /** 画面の下の行に出す文。 */
    public static Component line(ServerPlayer viewer) {
        AmemaruMob mob = nearest(viewer, HATE_RANGE);
        if (mob == null) {
            return Component.translatable("message.amemaru.debug.hate_none", (int) HATE_RANGE).withStyle(ChatFormatting.GRAY);
        }
        List<Map.Entry<String, Double>> rows = ranked(viewer.server, mob, HATE_ROWS);
        if (rows.isEmpty()) {
            return Component.translatable("message.amemaru.debug.hate_empty", mob.getDisplayName()).withStyle(ChatFormatting.GRAY);
        }
        String target = mob.getTarget() instanceof ServerPlayer p ? p.getGameProfile().getName() : "";
        MutableComponent list = Component.empty();
        for (int i = 0; i < rows.size(); i++) {
            Map.Entry<String, Double> row = rows.get(i);
            if (i > 0) {
                list.append(Component.literal(" ・ ").withStyle(ChatFormatting.DARK_GRAY));
            }
            boolean aimed = row.getKey().equals(target);
            list.append(Component.literal((aimed ? "▶" : "") + row.getKey() + " " + Math.round(row.getValue()))
                    .withStyle(aimed ? ChatFormatting.GOLD : ChatFormatting.WHITE));
        }
        return Component.translatable("message.amemaru.debug.hate", mob.getDisplayName(), list).withStyle(ChatFormatting.AQUA);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        long perfStart = Perf.begin(PERF_TICK);
        try {
            onServerTickTimed(event);
        } finally {
            Perf.end(PERF_TICK, perfStart);
        }
    }

    /** 12月12日（Phase 9 その1）：この毎tickの処理にかかる時間を測る（/amemaru admin perf）。 */
    private static final Perf.Key PERF_TICK = Perf.key(DebugWatch.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HATE.isEmpty() || event.getServer().getTickCount() % 10 != 3) {
            return;
        }
        for (UUID id : HATE) {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                player.displayClientMessage(line(player), true);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HATE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        HATE.clear();
    }
}
