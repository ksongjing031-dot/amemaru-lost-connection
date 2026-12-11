package jp.amemaru.lostconnection.tower.sky;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.SkyS2C;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 16階「天空の回廊」の光の橋・風の流れ・白い空・天門（12月6日。Phase 0-A 9章の16階）【補完】。
 *
 * <ul>
 *   <li>光の橋：両はしの台の上に人が立つと、橋が台 {@code a} の側から伸びて架かる。どちらかの台に人がいる間は残り、どちらにも
 *       いなくなると {@link FloorFeatures.Sky#fadeSeconds} 秒で消える（消える前に橋がちらつく）。階にひとりなら、片方の台に
 *       {@link FloorFeatures.Sky#soloHoldSeconds} 秒立つと、{@link FloorFeatures.Sky#soloSeconds} 秒だけの橋が架かる</li>
 *   <li>灯の橋（{@code required}）をその日のうちに架けると、天門の枠の灯がともる。すべてともると封印の条件 {@code bridges} がそろい、
 *       天門の鍵穴が応えるようになる（みんなで同じ。その日のうち）</li>
 *   <li>先駆けの風：人が入ると {@code carry} 秒だけ運び、そのあと {@code calm} 秒は凪ぐ（ひとりを先へ送る）。押すのはクライアント
 *       （{@code ClientSky}）。サーバーは、いつ吹き、いつ凪ぐかを決めて送る</li>
 *   <li>白い空：中にいる人は、決まった秒ごとにロスト状態「薄れ」（Phase 0-A 9章の16階「ロストの侵食：空の一部が真っ白」）</li>
 *   <li>天門：鍵穴に、ギルドの鍵を持って触れると、場面 {@link #GATE_EVENT}（鍵は応えず、ノアが触れると開く）。終わるとサーバーの
 *       物語フラグ {@link #HEAVEN_GATE} が立って扉が開き、少しあとで、サーバーにいる人みなにNULLの声 {@link #VOICE_EVENT}（字幕）と、
 *       全体チャットの言葉（Phase 0-A 5章「16日目以降、全体チャットと字幕でNULLが語りかける」）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class SkyService {
    /** 16階の天門が開いた（サーバー。Phase 0-A 11章の物語フラグ heaven_gate。NULLの声も解禁）。 */
    public static final ResourceLocation HEAVEN_GATE = AmemaruMod.id("ch4/heaven_gate");
    /** NULLが初めて全員に語りかけた（サーバー。一度だけ）。 */
    public static final ResourceLocation NULL_VOICE = AmemaruMod.id("ch4/null_voice");
    /** 天門の場面（ギルドの鍵は応えず、ノアが触れると開く）。 */
    public static final ResourceLocation GATE_EVENT = AmemaruMod.id("floor16/heaven_gate");
    /** NULLの声の場面（サーバーにいる人みなの画面）。 */
    public static final ResourceLocation VOICE_EVENT = AmemaruMod.id("floor16/null_voice");
    /** 全体チャットに流すNULLの言葉の数（{@code message.amemaru.sky.voice.1} から）。 */
    public static final int VOICE_LINES = 7;
    /** 全体チャットの言葉の間（tick。字幕と同じ速さ）。 */
    private static final int VOICE_GAP = 90;
    /** 天門の場面を、鍵穴のそばのだれに見せるか（ブロック）。 */
    private static final double GATE_WATCH = 24.0;
    /** 光の橋を、2 tick にいくつずつ伸ばすか。 */
    private static final int BUILD_STEP = 24;

    /** 橋の今のようす（"階:橋" → 状態。保存しない。サーバーが止まると、橋は消える）。 */
    private static final Map<String, Live> LIVE = new HashMap<>();
    /** 先駆けの風（"階:風" → [吹く終わり, 凪の終わり]）。 */
    private static final Map<String, long[]> SCOUTS = new HashMap<>();
    /** 白い空に入っている秒（人 → 秒）。 */
    private static final Map<UUID, Integer> WHITE = new HashMap<>();
    /** これから流すNULLの言葉（tick → 何番め。0 は字幕の場面）。 */
    private static final List<long[]> VOICE = new ArrayList<>();
    /** 階のようすを送った人（入ってきた人には、すぐ送る。風を押せるように）。 */
    private static final Set<UUID> SYNCED = new java.util.HashSet<>();

    private SkyService() {
    }

    /** 橋のようす。 */
    static final class Live {
        boolean raised;
        /** ひとりの橋の消える tick（0：人が支える橋）。 */
        long until;
        /** だれもいなくなって消える tick（0：消えない）。 */
        long fadeAt;
        /** ひとりで片方の台に立っている tick。 */
        int hold;
        /** 置いた床の数（台 a から順に伸ばす）。 */
        int placed;
        /** 伸ばす順の床（世界の位置）。 */
        List<BlockPos> order = List.of();
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_sky";
        /** その日に一度でも架かった橋（"階:橋"）。 */
        private final Set<String> raised = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            data.raised.addAll(tag.getCompound("raised").getAllKeys());
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag r = new CompoundTag();
            for (String key : raised) {
                r.putBoolean(key, true);
            }
            tag.put("raised", r);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean raisedToday(int floor, String bridge) {
            return raised.contains(floor + ":" + bridge);
        }

        boolean markRaised(int floor, String bridge) {
            boolean added = raised.add(floor + ":" + bridge);
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!raised.isEmpty()) {
                raised.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 毎 tick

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
    private static final Perf.Key PERF_TICK = Perf.key(SkyService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        long now = tower.getGameTime();
        tickVoice(server, now);
        if (now % 2 != 1) {
            return;
        }
        if (now % 20 == 11 && !SYNCED.isEmpty()) {
            // 階を出た人は、また入ったときに送り直す
            SYNCED.removeIf(id -> {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p == null || p.level() != tower) {
                    return true;
                }
                for (FloorDef def : FloorDefs.all()) {
                    if (def.features().sky() != null && def.contains(p.position())) {
                        return false;
                    }
                }
                return true;
            });
        }
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Sky sky = def.features().sky();
            if (sky == null) {
                continue;
            }
            List<ServerPlayer> players = onFloor(server, def);
            boolean changed = false;
            for (FloorFeatures.LightBridge bridge : sky.bridges()) {
                changed |= tickBridge(server, tower, def, sky, bridge, players, now);
            }
            changed |= tickScouts(def, sky, players, now);
            calmFalls(def, sky, players);
            if (now % 20 == 11) {
                tickWhite(def, sky, players);
                for (ServerPlayer p : players) {
                    if (SYNCED.add(p.getUUID())) {
                        syncTo(p, def);
                    }
                }
            }
            if (now % 100 == 41) {
                reconcile(tower, def);
            }
            if (changed || now % 200 == 91) {
                syncFloor(server, def);
            }
        }
    }

    /** 台の上に立っている人がいるか（台のまん中から {@code standRadius} のうち。台の上の高さ ±1.5）。 */
    public static boolean occupied(FloorDef def, FloorFeatures.Sky sky, BlockPos pedestal, List<ServerPlayer> players) {
        Vec3 c = Vec3.atBottomCenterOf(def.world(pedestal)).add(0.0, 0.3, 0.0);
        double r = sky.standRadius() * sky.standRadius();
        for (ServerPlayer p : players) {
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            double dx = p.getX() - c.x;
            double dz = p.getZ() - c.z;
            if (dx * dx + dz * dz <= r && Math.abs(p.getY() - c.y) <= 1.5) {
                return true;
            }
        }
        return false;
    }

    private static boolean alone(List<ServerPlayer> players) {
        return SoloTest.on() || players.size() <= 1;
    }

    /** 橋ひとつ（変わったら true）。 */
    private static boolean tickBridge(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.Sky sky,
                                      FloorFeatures.LightBridge bridge, List<ServerPlayer> players, long now) {
        String key = def.number() + ":" + bridge.id();
        Live live = LIVE.computeIfAbsent(key, k -> new Live());
        boolean a = occupied(def, sky, bridge.a(), players);
        boolean b = occupied(def, sky, bridge.b(), players);
        boolean changed = false;
        if (!live.raised) {
            if (a && b) {
                raise(server, level, def, bridge, live, 0L, players);
                return true;
            }
            if ((a || b) && alone(players)) {
                live.hold += 2;
                ServerPlayer p = nearest(def, a ? bridge.a() : bridge.b(), players);
                int need = sky.soloHoldSeconds() * 20;
                if (p != null && live.hold % 10 == 0) {
                    p.displayClientMessage(Component.translatable("message.amemaru.sky.calling", bridge.name(),
                            Math.min(sky.soloHoldSeconds(), live.hold / 20 + 1), sky.soloHoldSeconds()).withStyle(ChatFormatting.AQUA), true);
                }
                if (live.hold >= need) {
                    raise(server, level, def, bridge, live, now + sky.soloSeconds() * 20L, players);
                    return true;
                }
            } else {
                live.hold = 0;
            }
            return false;
        }
        // 架かっている：伸ばす
        if (live.placed < live.order.size()) {
            int end = Math.min(live.order.size(), live.placed + BUILD_STEP);
            BlockState deck = ModBlocks.LIGHT_BRIDGE.get().defaultBlockState();
            for (int i = live.placed; i < end; i++) {
                BlockPos at = live.order.get(i);
                if (level.isLoaded(at) && level.getBlockState(at).isAir()) {
                    level.setBlock(at, deck, Block.UPDATE_CLIENTS);
                }
            }
            if (live.placed == 0 || end == live.order.size()) {
                BlockPos at = live.order.get(end - 1);
                level.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 6, 0.4, 0.2, 0.4, 0.02);
            }
            live.placed = end;
        }
        if (live.until > 0) {
            // ひとりの橋：時間で消える
            if (now >= live.until) {
                lower(level, def, bridge, live, true);
                return true;
            }
            long left = live.until - now;
            if (left <= 60 && left % 20 == 1) {
                warnFade(level, def, bridge, live, players);
            }
            return false;
        }
        if (a || b) {
            if (live.fadeAt != 0) {
                live.fadeAt = 0;
                changed = true;
            }
            return changed;
        }
        if (live.fadeAt == 0) {
            live.fadeAt = now + Math.max(1, sky.fadeSeconds() * 20L);
            warnFade(level, def, bridge, live, players);
            return true;
        }
        if (now >= live.fadeAt) {
            lower(level, def, bridge, live, true);
            return true;
        }
        if ((live.fadeAt - now) % 20 == 1) {
            warnFade(level, def, bridge, live, players);
        }
        return false;
    }

    @Nullable
    private static ServerPlayer nearest(FloorDef def, BlockPos pedestal, List<ServerPlayer> players) {
        Vec3 c = Vec3.atCenterOf(def.world(pedestal));
        ServerPlayer best = null;
        double d = Double.MAX_VALUE;
        for (ServerPlayer p : players) {
            double e = p.distanceToSqr(c);
            if (e < d) {
                d = e;
                best = p;
            }
        }
        return best;
    }

    /** 橋を架ける（{@code until}：ひとりの橋の消える tick。0 は人が支える橋）。 */
    static void raise(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.LightBridge bridge, Live live, long until,
                      List<ServerPlayer> players) {
        live.raised = true;
        live.until = until;
        live.fadeAt = 0;
        live.hold = 0;
        live.placed = 0;
        live.order = deckOrder(def, bridge);
        BlockPos from = def.world(bridge.a());
        level.playSound(null, from, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.8F, 1.4F);
        level.playSound(null, from, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.6F);
        BlockPos to = def.world(bridge.b());
        level.playSound(null, to, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.8F, 1.4F);
        boolean first = Data.get(server).markRaised(def.number(), bridge.id());
        Component text = Component.translatable(until > 0 ? "message.amemaru.sky.raised_solo" : "message.amemaru.sky.raised", bridge.name(),
                (until - level.getGameTime()) / 20);
        for (ServerPlayer p : players) {
            if (p.distanceToSqr(Vec3.atCenterOf(from)) < 64 * 64 || p.distanceToSqr(Vec3.atCenterOf(to)) < 64 * 64) {
                p.displayClientMessage(text.copy().withStyle(ChatFormatting.AQUA), true);
            }
        }
        if (first && bridge.required()) {
            FloorFeatures.Sky sky = def.features().sky();
            int lit = litCount(server, def);
            int all = sky == null ? 0 : sky.required().size();
            for (ServerPlayer p : players) {
                p.sendSystemMessage(Component.translatable("message.amemaru.sky.lamp", bridge.name(), lit, all).withStyle(ChatFormatting.GOLD));
            }
            if (bridge.lamp() != null) {
                BlockPos lamp = def.world(bridge.lamp());
                level.playSound(null, lamp, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.6F, 1.2F);
                level.sendParticles(ParticleTypes.END_ROD, lamp.getX() + 0.5, lamp.getY() + 0.5, lamp.getZ() + 0.5, 24, 0.5, 0.5, 0.5, 0.05);
            }
            reconcile(level, def);
            if (lit >= all && all > 0) {
                StoryEventManager.triggerZone(server, def.number(), "lamps", onFloor(server, def));
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Light bridge {} raised on floor {}{}", bridge.id(), def.number(), until > 0 ? " (solo)" : "");
    }

    /** 橋を消す（{@code effects}：音と光）。 */
    static void lower(ServerLevel level, FloorDef def, FloorFeatures.LightBridge bridge, Live live, boolean effects) {
        live.raised = false;
        live.until = 0;
        live.fadeAt = 0;
        live.hold = 0;
        live.placed = 0;
        int n = 0;
        for (FloorFeatures.Door box : bridge.deck()) {
            BlockPos min = def.world(box.min());
            BlockPos max = def.world(box.max());
            for (BlockPos at : BlockPos.betweenClosed(min, max)) {
                if (level.isLoaded(at) && level.getBlockState(at).is(ModBlocks.LIGHT_BRIDGE.get())) {
                    level.setBlock(at.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (effects && (n++ % 6) == 0) {
                        level.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 1, 0.3, 0.1, 0.3, 0.01);
                    }
                }
            }
        }
        if (effects) {
            BlockPos mid = def.world(bridge.a());
            level.playSound(null, mid, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.4F, 0.6F);
        }
    }

    /** 消えかけている：橋の上の人に知らせ、橋をちらつかせる。 */
    private static void warnFade(ServerLevel level, FloorDef def, FloorFeatures.LightBridge bridge, Live live, List<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            if (onDeck(def, bridge, p.position())) {
                p.displayClientMessage(Component.translatable("message.amemaru.sky.fading", bridge.name()).withStyle(ChatFormatting.YELLOW), true);
                level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_CLUSTER_STEP, SoundSource.BLOCKS, 1.0F, 0.6F);
            }
        }
        for (int i = 0; i < live.order.size(); i += 7) {
            BlockPos at = live.order.get(i);
            level.sendParticles(ParticleTypes.WHITE_ASH, at.getX() + 0.5, at.getY() + 1.1, at.getZ() + 0.5, 2, 0.4, 0.1, 0.4, 0.0);
        }
    }

    /** その所が、橋の床の上（床の箱から上へ3マス）か。 */
    public static boolean onDeck(FloorDef def, FloorFeatures.LightBridge bridge, Vec3 pos) {
        Vec3 o = def.originVec();
        for (FloorFeatures.Door box : bridge.deck()) {
            AABB a = new AABB(box.min().getX(), box.min().getY(), box.min().getZ(), box.max().getX() + 1, box.max().getY() + 4,
                    box.max().getZ() + 1).move(o);
            if (a.contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /** 伸ばす順の床（台 a から近い順）。 */
    static List<BlockPos> deckOrder(FloorDef def, FloorFeatures.LightBridge bridge) {
        List<BlockPos> out = new ArrayList<>();
        for (FloorFeatures.Door box : bridge.deck()) {
            for (BlockPos at : BlockPos.betweenClosed(def.world(box.min()), def.world(box.max()))) {
                out.add(at.immutable());
            }
        }
        BlockPos a = def.world(bridge.a());
        out.sort(Comparator.comparingDouble(p -> p.distSqr(a)));
        return out;
    }

    /** 先駆けの風：吹いている風に人が入ると、運んでから凪ぐ（変わったら true）。 */
    private static boolean tickScouts(FloorDef def, FloorFeatures.Sky sky, List<ServerPlayer> players, long now) {
        boolean changed = false;
        Vec3 o = def.originVec();
        for (FloorFeatures.Wind wind : sky.winds()) {
            if (!FloorFeatures.Wind.SCOUT.equals(wind.kind())) {
                continue;
            }
            long[] state = SCOUTS.computeIfAbsent(def.number() + ":" + wind.id(), k -> new long[2]);
            if (now < state[1]) {
                continue;
            }
            AABB box = wind.box().move(o);
            for (ServerPlayer p : players) {
                if (!p.isSpectator() && box.contains(p.position())) {
                    state[0] = now + wind.carry() * 20L;
                    state[1] = state[0] + wind.calm() * 20L;
                    p.displayClientMessage(Component.translatable("message.amemaru.sky.scout", wind.name(), wind.calm())
                            .withStyle(ChatFormatting.AQUA), true);
                    changed = true;
                    break;
                }
            }
        }
        return changed;
    }

    /**
     * 風に乗っている人は、落ちた高さを数えない（上昇気流で持ち上げられたあと、降りたときに大きな落下のダメージを受けないように。
     * 落ちた高さはサーバーが数える）。
     */
    private static void calmFalls(FloorDef def, FloorFeatures.Sky sky, List<ServerPlayer> players) {
        Vec3 o = def.originVec();
        for (ServerPlayer p : players) {
            if (p.fallDistance <= 0.0F) {
                continue;
            }
            for (FloorFeatures.Wind wind : sky.winds()) {
                if (!FloorFeatures.Wind.GUST.equals(wind.kind()) && wind.box().move(o).inflate(0.5, 2.0, 0.5).contains(p.position())) {
                    p.fallDistance = 0.0F;
                    break;
                }
            }
        }
    }

    /** 風が今吹いているか（クライアントと同じ決まり。{@code ClientSky}）。 */
    public static boolean blowing(FloorFeatures.Wind wind, long now, long activeUntil, long calmUntil) {
        return switch (wind.kind()) {
            case FloorFeatures.Wind.SCOUT -> !(now >= activeUntil && now < calmUntil);
            case FloorFeatures.Wind.GUST -> gustPhase(wind.id(), wind.period(), now) >= wind.warn() * 20L
                    && gustPhase(wind.id(), wind.period(), now) < (wind.warn() + wind.duration()) * 20L;
            default -> true;
        };
    }

    /** 横風の、周期の中の今（tick）。風ごとに少しずらす。 */
    public static long gustPhase(String id, int period, long now) {
        long length = Math.max(1, period) * 20L;
        long offset = Math.floorMod(id.hashCode(), (int) length);
        return Math.floorMod(now + offset, length);
    }

    /** 先駆けの風の [吹く終わり, 凪の終わり]（自動テスト）。 */
    public static long[] scoutState(FloorDef def, String wind) {
        long[] s = SCOUTS.get(def.number() + ":" + wind);
        return s == null ? new long[2] : s.clone();
    }

    /** 白い空：中にいる人は、決まった秒ごとにロスト状態「薄れ」（1秒ごとに数える）。 */
    private static void tickWhite(FloorDef def, FloorFeatures.Sky sky, List<ServerPlayer> players) {
        if (sky.whiteSkies().isEmpty()) {
            return;
        }
        for (ServerPlayer p : players) {
            if (!inWhite(def, sky, p.position())) {
                WHITE.remove(p.getUUID());
                continue;
            }
            int seconds = WHITE.merge(p.getUUID(), 1, Integer::sum);
            if (seconds == 1) {
                p.displayClientMessage(Component.translatable("message.amemaru.sky.white").withStyle(ChatFormatting.WHITE), true);
            }
            if (seconds % sky.whiteSeconds() == 0) {
                LostService.inflict(p, ModEffects.LOST_FADE.get(), sky.whiteSeconds() * 20 + 30);
                p.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.6, 0.8, 0.6, 0.01);
            }
        }
    }

    /** その所が、白い空の中か。 */
    public static boolean inWhite(FloorDef def, FloorFeatures.Sky sky, Vec3 pos) {
        Vec3 o = def.originVec();
        for (AABB box : sky.whiteSkies()) {
            if (box.move(o).contains(pos)) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ ブロックを合わせる（天門の灯・天門・橋）

    /** 天門の枠の灯・天門・消えているはずの橋を、今のようすに合わせる。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Sky sky = def.features().sky();
        if (sky == null) {
            return;
        }
        Data data = Data.get(level.getServer());
        for (FloorFeatures.LightBridge bridge : sky.bridges()) {
            if (bridge.lamp() != null) {
                BlockPos at = def.world(bridge.lamp());
                if (level.isLoaded(at)) {
                    BlockState want = (data.raisedToday(def.number(), bridge.id()) ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.CALCITE)
                            .defaultBlockState();
                    if (level.getBlockState(at).getBlock() != want.getBlock()) {
                        level.setBlock(at, want, Block.UPDATE_ALL);
                    }
                }
            }
            Live live = LIVE.get(def.number() + ":" + bridge.id());
            if ((live == null || !live.raised) && level.isLoaded(def.world(bridge.a()))) {
                // サーバーが止まって状態が消えた橋・テストの残りを消す
                lower(level, def, bridge, live == null ? new Live() : live, false);
            }
        }
        FloorFeatures.HeavenGate gate = sky.gate();
        if (gate != null) {
            setDoor(level, def, gate.door(), StoryState.get(level.getServer()).has(HEAVEN_GATE));
            BlockPos keyhole = def.world(gate.keyhole());
            if (level.isLoaded(keyhole) && level.getBlockState(keyhole).getBlock() instanceof SkyBlocks.Keyhole) {
                int mode = StoryState.get(level.getServer()).has(HEAVEN_GATE) ? SkyBlocks.OPEN
                        : allLit(level.getServer(), def) ? SkyBlocks.READY : SkyBlocks.DARK;
                BlockState state = level.getBlockState(keyhole);
                if (state.getValue(SkyBlocks.MODE) != mode) {
                    level.setBlock(keyhole, state.setValue(SkyBlocks.MODE, mode), Block.UPDATE_ALL);
                }
            }
        }
    }

    /** 扉を開け閉めする（開けば空気。閉じれば決まったブロック。中に人がいれば閉じない）。変わったら true。 */
    private static boolean setDoor(ServerLevel level, FloorDef def, FloorFeatures.Door door, boolean open) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        if (!open) {
            AABB box = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(0.3);
            for (ServerPlayer p : level.players()) {
                if (!p.isSpectator() && box.intersects(p.getBoundingBox())) {
                    return false;
                }
            }
        }
        Block closed = ForgeRegistries.BLOCKS.getValue(door.block());
        BlockState want = open ? Blocks.AIR.defaultBlockState()
                : (closed == null || closed == Blocks.AIR ? Blocks.WHITE_CONCRETE : closed).defaultBlockState();
        boolean changed = false;
        for (BlockPos at : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(at) || level.getBlockState(at).getBlock() == want.getBlock()) {
                continue;
            }
            level.setBlock(at.immutable(), want, Block.UPDATE_ALL);
            changed = true;
        }
        if (changed && open && level.isLoaded(min)) {
            Vec3 c = new Vec3((min.getX() + max.getX()) / 2.0 + 0.5, (min.getY() + max.getY()) / 2.0 + 0.5, (min.getZ() + max.getZ()) / 2.0 + 0.5);
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 80, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.03);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.7F);
        }
        return changed;
    }

    // ================================================================ 天門とNULLの声

    /** 天門の鍵穴に触れた。 */
    public static void useKeyhole(ServerPlayer player, BlockPos pos) {
        StoryState story = StoryState.get(player.server);
        FloorDef def = FloorDefs.byNumber(floorAt(player));
        FloorFeatures.Sky sky = def == null ? null : def.features().sky();
        if (sky == null || sky.gate() == null) {
            return;
        }
        if (story.has(HEAVEN_GATE)) {
            player.displayClientMessage(Component.translatable("message.amemaru.sky.gate_open").withStyle(ChatFormatting.AQUA), true);
            return;
        }
        if (!allLit(player.server, def)) {
            player.displayClientMessage(Component.translatable("message.amemaru.sky.gate_dark", litCount(player.server, def),
                    sky.required().size()).withStyle(ChatFormatting.GRAY), true);
            player.serverLevel().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.5F);
            return;
        }
        if (!hasKey(player, sky.gate().key())) {
            player.displayClientMessage(Component.translatable("message.amemaru.sky.gate_no_key").withStyle(ChatFormatting.GRAY), true);
            player.serverLevel().playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
            return;
        }
        if (StoryEventManager.isPlaying(player)) {
            return;
        }
        // 鍵は応えず、ノアが触れると開く（場面の終わりに、サーバーの物語フラグ HEAVEN_GATE が立つ）。そばにいる人にも見せる
        StoryEventManager.play(player, GATE_EVENT, false);
        Vec3 c = Vec3.atCenterOf(pos);
        for (ServerPlayer other : onFloor(player.server, def)) {
            if (other != player && other.distanceToSqr(c) <= GATE_WATCH * GATE_WATCH && !StoryEventManager.isPlaying(other)) {
                StoryEventManager.play(other, GATE_EVENT, false);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] {} used the guild key at the heaven gate", player.getGameProfile().getName());
    }

    /** ギルドの鍵を持っているか。 */
    public static boolean hasKey(ServerPlayer player, ResourceLocation key) {
        Item item = ForgeRegistries.ITEMS.getValue(key);
        if (item == null) {
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                return true;
            }
        }
        return player.getOffhandItem().is(item);
    }

    private static int floorAt(ServerPlayer player) {
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().sky() != null && def.contains(player.position())) {
                return def.number();
            }
        }
        return -1;
    }

    /** 場面を見終えた（StoryEventManager から）：天門が開いたら、扉を開け、少しあとでNULLが全員に語りかける（一度だけ）。 */
    public static void onSceneFinished(ServerPlayer player, ResourceLocation event, boolean replay) {
        if (!GATE_EVENT.equals(event) || replay) {
            return;
        }
        MinecraftServer server = player.server;
        StoryState story = StoryState.get(server);
        story.add(HEAVEN_GATE);
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().sky() != null && tower != null) {
                reconcile(tower, def);
                syncFloor(server, def);
            }
        }
        if (story.add(NULL_VOICE) && tower != null) {
            startVoice(server, tower.getGameTime() + 40);
        }
    }

    /** NULLの声を流す（{@code at} の tick から。字幕の場面と、全体チャットの言葉）。管理者からも。 */
    public static void startVoice(MinecraftServer server, long at) {
        VOICE.clear();
        VOICE.add(new long[]{at, 0});
        for (int i = 1; i <= VOICE_LINES; i++) {
            VOICE.add(new long[]{at + 20 + (long) (i - 1) * VOICE_GAP, i});
        }
        AmemaruMod.LOGGER.info("[amemaru] NULL speaks to everyone online");
    }

    private static void tickVoice(MinecraftServer server, long now) {
        if (VOICE.isEmpty()) {
            return;
        }
        Iterator<long[]> it = VOICE.iterator();
        while (it.hasNext()) {
            long[] next = it.next();
            if (next[0] > now) {
                continue;
            }
            it.remove();
            List<ServerPlayer> all = server.getPlayerList().getPlayers();
            if (next[1] == 0) {
                for (ServerPlayer p : all) {
                    if (!StoryEventManager.isPlaying(p)) {
                        StoryEventManager.play(p, VOICE_EVENT, false);
                    }
                }
            } else {
                Component line = Component.translatable("message.amemaru.sky.voice", Component.translatable("message.amemaru.sky.voice." + next[1]))
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC);
                for (ServerPlayer p : all) {
                    p.sendSystemMessage(line);
                }
            }
        }
    }

    /** これから流すNULLの言葉の数（自動テスト）。 */
    public static int pendingVoice() {
        return VOICE.size();
    }

    // ================================================================ 封印・数・管理者

    /** 灯の橋を、その日のうちにすべて架けたか（封印の条件 bridges）。 */
    public static boolean allLit(MinecraftServer server, FloorDef def) {
        FloorFeatures.Sky sky = def.features().sky();
        if (sky == null) {
            return true;
        }
        for (FloorFeatures.LightBridge b : sky.required()) {
            if (!Data.get(server).raisedToday(def.number(), b.id())) {
                return false;
            }
        }
        return true;
    }

    /** ともった天門の灯の数。 */
    public static int litCount(MinecraftServer server, FloorDef def) {
        FloorFeatures.Sky sky = def.features().sky();
        int n = 0;
        if (sky != null) {
            for (FloorFeatures.LightBridge b : sky.required()) {
                if (Data.get(server).raisedToday(def.number(), b.id())) {
                    n++;
                }
            }
        }
        return n;
    }

    /** ともった天門の灯の印（灯の橋の並びの順のビット。物語の画面の封印の進み）。 */
    public static int litBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.Sky sky = def.features().sky();
        int bits = 0;
        if (sky != null) {
            List<FloorFeatures.LightBridge> req = sky.required();
            for (int i = 0; i < req.size(); i++) {
                if (Data.get(server).raisedToday(def.number(), req.get(i).id())) {
                    bits |= 1 << i;
                }
            }
        }
        return bits;
    }

    /** 今、橋が架かっているか。 */
    public static boolean isRaised(FloorDef def, String bridge) {
        Live live = LIVE.get(def.number() + ":" + bridge);
        return live != null && live.raised;
    }

    /** 管理者・自動テスト：橋を架ける（{@code solo}：ひとりの橋。人がいなくても消えない橋にするには、だれかが台に立つ）。 */
    public static boolean raiseAdmin(MinecraftServer server, FloorDef def, String id, boolean solo) {
        FloorFeatures.Sky sky = def.features().sky();
        FloorFeatures.LightBridge bridge = sky == null ? null : sky.bridge(id);
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (bridge == null || tower == null) {
            return false;
        }
        Live live = LIVE.computeIfAbsent(def.number() + ":" + id, k -> new Live());
        raise(server, tower, def, bridge, live, solo ? tower.getGameTime() + sky.soloSeconds() * 20L : 0L, onFloor(server, def));
        syncFloor(server, def);
        return true;
    }

    /** 管理者：灯の橋をすべて架けたことにする（橋は架けない。灯だけ）。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        FloorFeatures.Sky sky = def.features().sky();
        if (sky == null) {
            return;
        }
        for (FloorFeatures.LightBridge b : sky.required()) {
            Data.get(server).markRaised(def.number(), b.id());
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
    }

    /** 管理者：天門を開ける（{@code open}）・閉じる。開けるときは、NULLの声は流さない（流すときは {@link #startVoice}）。 */
    public static void setGate(MinecraftServer server, boolean open) {
        StoryState story = StoryState.get(server);
        if (open) {
            story.add(HEAVEN_GATE);
        } else {
            story.remove(HEAVEN_GATE);
            story.remove(NULL_VOICE);
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().sky() != null) {
                if (tower != null) {
                    reconcile(tower, def);
                }
                syncFloor(server, def);
            }
        }
    }

    /** 進行日が変わった（管理者のリセットからも）：灯は消え、架かっている橋は消える。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        SCOUTS.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Sky sky = def.features().sky();
            if (sky == null) {
                continue;
            }
            for (FloorFeatures.LightBridge bridge : sky.bridges()) {
                Live live = LIVE.remove(def.number() + ":" + bridge.id());
                if (tower != null && live != null && live.raised) {
                    lower(tower, def, bridge, live, false);
                }
            }
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
    }

    /**
     * 自動テスト：決まった人の一覧で、橋をひとつ進める（毎 tick の処理と同じ。{@code now} は2ずつ進める）。自動テストの人
     * （FakePlayer）は、サーバーの人の一覧にいないので、階の人の一覧のかわりに渡す。変わったら true。
     */
    public static boolean testTickBridge(MinecraftServer server, FloorDef def, String id, List<ServerPlayer> players, long now) {
        FloorFeatures.Sky sky = def.features().sky();
        FloorFeatures.LightBridge bridge = sky == null ? null : sky.bridge(id);
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (bridge == null || tower == null) {
            return false;
        }
        return tickBridge(server, tower, def, sky, bridge, players, now);
    }

    /** 自動テスト：伸びた橋の床の数（伸ばす順の数のうち）。 */
    public static int testPlaced(FloorDef def, String id) {
        Live live = LIVE.get(def.number() + ":" + id);
        return live == null ? 0 : live.placed;
    }

    /** 自動テスト：先駆けの風を、決まった人の一覧で進める。変わったら true。 */
    public static boolean testTickScouts(FloorDef def, List<ServerPlayer> players, long now) {
        FloorFeatures.Sky sky = def.features().sky();
        return sky != null && tickScouts(def, sky, players, now);
    }

    /** 自動テスト：白い空を、決まった人の一覧で1秒ぶん進める。 */
    public static void testTickWhite(FloorDef def, List<ServerPlayer> players) {
        FloorFeatures.Sky sky = def.features().sky();
        if (sky != null) {
            tickWhite(def, sky, players);
        }
    }

    /** 自動テスト：風に乗っている人の、落ちた高さを数えない処理（決まった人の一覧で）。 */
    public static void testCalmFalls(FloorDef def, List<ServerPlayer> players) {
        FloorFeatures.Sky sky = def.features().sky();
        if (sky != null) {
            calmFalls(def, sky, players);
        }
    }

    /** 自動テスト：橋の状態をすべて消す（ブロックも）。 */
    public static void clearLive(MinecraftServer server) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Sky sky = def.features().sky();
            if (sky == null) {
                continue;
            }
            for (FloorFeatures.LightBridge bridge : sky.bridges()) {
                Live live = LIVE.remove(def.number() + ":" + bridge.id());
                if (tower != null && live != null) {
                    lower(tower, def, bridge, live, false);
                }
            }
        }
        SCOUTS.clear();
        WHITE.clear();
        VOICE.clear();
    }

    // ================================================================ HUD・風（階にいる人へ）

    /** 階にいる人へ、橋・灯・風・天門のようすを知らせる（SkyS2C）。 */
    public static void syncFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> players = onFloor(server, def);
        if (players.isEmpty()) {
            return;
        }
        CompoundTag tag = state(server, def);
        for (ServerPlayer p : players) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new SkyS2C(tag));
        }
    }

    /** 階に入った人へ（すぐに風を押せるように）。 */
    public static void syncTo(ServerPlayer player, FloorDef def) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SkyS2C(state(player.server, def)));
    }

    /** HUD と風に使うようす：階・階のはじまりの位置・橋（架かっているか・今日架けたか・灯の橋か・ひとりの橋の残り）・風・白い空・天門。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("floor", def.number());
        FloorFeatures.Sky sky = def.features().sky();
        if (sky == null) {
            return tag;
        }
        Vec3 o = def.originVec();
        tag.putDouble("ox", o.x);
        tag.putDouble("oy", o.y);
        tag.putDouble("oz", o.z);
        tag.putInt("cloud_y", sky.cloudY());
        tag.putDouble("sx", def.sizeX());
        tag.putDouble("sz", def.sizeZ());
        ServerLevel tower = FloorDefs.towerLevel(server);
        long now = tower == null ? 0L : tower.getGameTime();
        Data data = Data.get(server);
        ListTag bridges = new ListTag();
        for (FloorFeatures.LightBridge b : sky.bridges()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", b.id());
            one.putString("name", b.name());
            one.putString("where", b.where());
            one.putBoolean("required", b.required());
            one.putBoolean("today", data.raisedToday(def.number(), b.id()));
            Live live = LIVE.get(def.number() + ":" + b.id());
            one.putBoolean("raised", live != null && live.raised);
            one.putLong("until", live == null ? 0L : live.until);
            bridges.add(one);
        }
        tag.put("bridges", bridges);
        ListTag winds = new ListTag();
        for (FloorFeatures.Wind w : sky.winds()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", w.id());
            one.putString("name", w.name());
            one.putString("kind", w.kind());
            AABB box = w.box();
            one.putDouble("x0", box.minX);
            one.putDouble("y0", box.minY);
            one.putDouble("z0", box.minZ);
            one.putDouble("x1", box.maxX);
            one.putDouble("y1", box.maxY);
            one.putDouble("z1", box.maxZ);
            one.putDouble("px", w.push().x);
            one.putDouble("py", w.push().y);
            one.putDouble("pz", w.push().z);
            one.putInt("period", w.period());
            one.putInt("duration", w.duration());
            one.putInt("warn", w.warn());
            one.putDouble("crouch", w.crouch());
            long[] s = SCOUTS.getOrDefault(def.number() + ":" + w.id(), new long[2]);
            one.putLong("active", s[0]);
            one.putLong("calm", s[1]);
            winds.add(one);
        }
        tag.put("winds", winds);
        ListTag white = new ListTag();
        for (AABB box : sky.whiteSkies()) {
            CompoundTag one = new CompoundTag();
            one.putDouble("x0", box.minX);
            one.putDouble("y0", box.minY);
            one.putDouble("z0", box.minZ);
            one.putDouble("x1", box.maxX);
            one.putDouble("y1", box.maxY);
            one.putDouble("z1", box.maxZ);
            white.add(one);
        }
        tag.put("white", white);
        tag.putBoolean("gate", StoryState.get(server).has(HEAVEN_GATE));
        tag.putInt("lit", litCount(server, def));
        tag.putInt("lamps", sky.required().size());
        tag.putLong("now", now);
        return tag;
    }

    public static List<ServerPlayer> onFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> out = new ArrayList<>();
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isSpectator() && p.level() == tower && def.contains(p.position())) {
                out.add(p);
            }
        }
        return out;
    }
}
