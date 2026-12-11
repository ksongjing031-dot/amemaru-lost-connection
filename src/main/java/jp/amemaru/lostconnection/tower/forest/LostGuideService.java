package jp.amemaru.lostconnection.tower.forest;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.party.Party;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.tower.BossRoom;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorRuntime;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 隠し称号「迷子の案内人」（12月7日。その19の3の3。Phase 0-A 22章「2階で、道に迷っているほかのパーティと一緒に出口まで行く」。
 * ヒントは2階の森番の日誌）【補完】。
 *
 * <ul>
 *   <li>迷っている人：2階の迷いの森で、霧に巻かれて区画の入口へ戻された人（{@link LostWoodsService#loop}。そのあと10分）</li>
 *   <li>一緒に行く：迷っている人の12ブロック以内に、ほかのパーティの人（迷っていない人）がいると、その人と一緒に歩いた秒を数える</li>
 *   <li>出口：迷っている人が、森の出口の「森番の空き地」（ボスの部屋）に着いたとき、30秒以上一緒に歩いて、そのとき16ブロック以内にいる
 *       ほかのパーティの人に、この称号</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class LostGuideService {
    public static final int FLOOR = 2;
    public static final String EVENT = "guided_lost_party";
    /** 迷ってから「迷っている」とみなす間（tick。10分）。 */
    public static final long LOST_TICKS = 20L * 60L * 10L;
    /** 一緒に歩いているとみなす距離・出口で近くにいるとみなす距離・一緒に歩いた秒。 */
    public static final double NEAR = 12.0;
    public static final double EXIT_NEAR = 16.0;
    public static final int TOGETHER_SECONDS = 30;

    private static final Map<UUID, Long> LOST = new HashMap<>();
    private static final Map<UUID, Map<UUID, Integer>> TOGETHER = new HashMap<>();

    private LostGuideService() {
    }

    /** 迷いの森で、区画の入口へ戻された。 */
    public static void onLooped(ServerPlayer player) {
        LOST.put(player.getUUID(), player.server.overworld().getGameTime());
    }

    /** 迷っているか（自動テストからも）。 */
    public static boolean lost(UUID who, long now) {
        Long at = LOST.get(who);
        return at != null && now - at <= LOST_TICKS;
    }

    /** 一緒に歩いた秒（自動テスト）。 */
    public static int together(UUID lost, UUID guide) {
        return TOGETHER.getOrDefault(lost, Map.of()).getOrDefault(guide, 0);
    }

    /** 自動テスト：記録を消す。 */
    public static void clear() {
        LOST.clear();
        TOGETHER.clear();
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
    private static final Perf.Key PERF_TICK = Perf.key(LostGuideService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || LOST.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        if (now % 20 != 11) {
            return;
        }
        LOST.entrySet().removeIf(e -> now - e.getValue() > LOST_TICKS);
        TOGETHER.keySet().removeIf(who -> !LOST.containsKey(who));
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        List<ServerPlayer> onFloor = new ArrayList<>();
        for (ServerPlayer p : tower.players()) {
            FloorDef def = FloorDefs.floorAt(tower, p.position());
            if (def != null && def.number() == FLOOR && !p.isSpectator()) {
                onFloor.add(p);
            }
        }
        FloorRuntime runtime = TowerService.runtime(FLOOR);
        BossRoom exit = runtime == null ? null : runtime.bossRoom();
        tick(onFloor, pos -> exit != null && exit.inside(pos), now);
    }

    /** 1秒ごと：一緒に歩いた秒を数え、迷っている人が出口に着いたら、案内した人に称号。 */
    public static void tick(List<ServerPlayer> onFloor, java.util.function.Predicate<net.minecraft.world.phys.Vec3> atExit, long now) {
        for (ServerPlayer lost : onFloor) {
            if (!lost(lost.getUUID(), now)) {
                continue;
            }
            Map<UUID, Integer> with = TOGETHER.computeIfAbsent(lost.getUUID(), k -> new HashMap<>());
            for (ServerPlayer guide : onFloor) {
                if (guide == lost || lost(guide.getUUID(), now) || sameParty(lost, guide) || guide.distanceTo(lost) > NEAR) {
                    continue;
                }
                with.merge(guide.getUUID(), 1, Integer::sum);
            }
            if (!atExit.test(lost.position())) {
                continue;
            }
            // 森の出口（森番の空き地）に着いた
            for (ServerPlayer guide : onFloor) {
                if (guide != lost && !sameParty(lost, guide) && with.getOrDefault(guide.getUUID(), 0) >= TOGETHER_SECONDS
                        && guide.distanceTo(lost) <= EXIT_NEAR) {
                    TitleService.onEvent(guide, EVENT);
                    AmemaruMod.LOGGER.info("[amemaru] {} guided {} out of the lost woods", guide.getGameProfile().getName(),
                            lost.getGameProfile().getName());
                }
            }
            LOST.remove(lost.getUUID());
            TOGETHER.remove(lost.getUUID());
        }
    }

    private static boolean sameParty(ServerPlayer a, ServerPlayer b) {
        Party pa = PartyService.partyOf(a);
        return pa != null && pa == PartyService.partyOf(b);
    }
}
