package jp.amemaru.lostconnection.tower.nexus;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.CutService;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.NexusS2C;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 15階「召喚装置の中枢」の結び門・白の縁・異界観測所の扉（12月1日。Phase 0-A 9章の15階）【補完】。
 *
 * <ul>
 *   <li>断ち糸の帳：結び門の前の箱（{@link FloorFeatures.KnotGate#veil}）に入った人は、いちばん近い仲間とのつながりを断ち切られる
 *       （{@link CutService#cut}。ひとりなら {@link CutService#cutAlone}）。同じ人は、しばらくはもう一度切られない</li>
 *   <li>結び目：断ち切られたふたりが、門の結びの台のそばで結び直すと（{@link CutService.Listener}）、門の結び目がひとつともる（同じ
 *       ふたりは、同じ門で1回まで）。要る数（階にいる人の数で決まる）がともると、門が開く（みんなで同じ。その日のうち。封印の条件
 *       {@code knots}）</li>
 *   <li>白の縁：NULLの力が直接及ぶ所（Phase 0-A 9章の15階「縁が白く、無音」）。中にいる人は、決まった秒ごとにロスト状態「静寂」</li>
 *   <li>異界観測所：執行者を初めて倒すと（サーバーの物語フラグ {@link #EXECUTOR_DOWN}）、白い壁が消えて、石板のくぼみのある扉が
 *       現れる。くぼみに触れると、エルネストが駆けつけ、石板がはまって扉が開く（{@link #TABLET_EVENT}・{@link #OBSERVATORY_OPEN}）。
 *       中の台座で召喚記録を読むと、サーバー全体に召喚記録が流れる（{@link #SUMMON_EVENT}。Phase 0-A 4章「15日目の演出の流れ」）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class NexusService {
    /** 15階の初撃破（サーバー。Phase 0-A 11章の物語フラグ executor_down）。 */
    public static final ResourceLocation EXECUTOR_DOWN = AmemaruMod.id("ch3/executor_down");
    /** 異界観測所の扉が開いた（サーバー）。 */
    public static final ResourceLocation OBSERVATORY_OPEN = AmemaruMod.id("ch3/observatory_open");
    /** 召喚記録の再生（サーバー。Phase 0-A 11章の物語フラグ summon_truth）。 */
    public static final ResourceLocation SUMMON_TRUTH = AmemaruMod.id("ch3/summon_truth");
    /** エルネストの石板がはまる場面。 */
    public static final ResourceLocation TABLET_EVENT = AmemaruMod.id("floor15/tablet");
    /** 召喚記録の再生の場面（サーバー全体に流す）。 */
    public static final ResourceLocation SUMMON_EVENT = AmemaruMod.id("floor15/summon_record");
    /** 召喚記録を見届けた人の称号のできごと（称号「結び手」）。 */
    public static final String TRUTH_WITNESSED = "truth_witnessed";

    /** 帳をくぐった人の、もう一度は切られない時（人 → tick）。 */
    private static final Map<UUID, Long> VEILED = new HashMap<>();
    /** 白の縁に入っている秒（人 → 秒）。 */
    private static final Map<UUID, Integer> RIM = new HashMap<>();
    private static boolean listening;

    private NexusService() {
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_nexus";
        /** 開いた門（"階:門"）。 */
        private final Set<String> open = new LinkedHashSet<>();
        /** ともった結び目（"階:門" → 結んだふたりのキー）。 */
        private final Map<String, Set<String>> knots = new HashMap<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            data.open.addAll(tag.getCompound("open").getAllKeys());
            CompoundTag k = tag.getCompound("knots");
            for (String gate : k.getAllKeys()) {
                data.knots.put(gate, new LinkedHashSet<>(k.getCompound(gate).getAllKeys()));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag o = new CompoundTag();
            for (String key : open) {
                o.putBoolean(key, true);
            }
            tag.put("open", o);
            CompoundTag k = new CompoundTag();
            for (Map.Entry<String, Set<String>> e : knots.entrySet()) {
                CompoundTag one = new CompoundTag();
                for (String pair : e.getValue()) {
                    one.putBoolean(pair, true);
                }
                k.put(e.getKey(), one);
            }
            tag.put("knots", k);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean isOpen(int floor, String gate) {
            return open.contains(floor + ":" + gate);
        }

        boolean setOpen(int floor, String gate) {
            boolean added = open.add(floor + ":" + gate);
            if (added) {
                setDirty();
            }
            return added;
        }

        public int lit(int floor, String gate) {
            return knots.getOrDefault(floor + ":" + gate, Set.of()).size();
        }

        /** 結び目をひとつともす（同じふたりは一度だけ。ともしたら true）。自動テストからも。 */
        public boolean tie(int floor, String gate, String pair) {
            boolean added = knots.computeIfAbsent(floor + ":" + gate, k -> new LinkedHashSet<>()).add(pair);
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!open.isEmpty() || !knots.isEmpty()) {
                open.clear();
                knots.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 結び目

    /** 結び直しの知らせを受ける（サーバーが動き出したときに一度だけ）。 */
    static void ensureListening() {
        if (!listening) {
            listening = true;
            CutService.listen(NexusService::onRetied);
        }
    }

    /** 結び直した：門の結びの台のそばなら、結び目がひとつともる。 */
    static void onRetied(ServerPlayer a, @Nullable ServerPlayer b, CutService.Cut cut) {
        MinecraftServer server = a.server;
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Nexus nexus = def.features().nexus();
            if (nexus == null || !def.contains(a.position())) {
                continue;
            }
            for (FloorFeatures.KnotGate gate : nexus.gates()) {
                if (Data.get(server).isOpen(def.number(), gate.id()) || !nearPedestal(def, nexus, gate, a, b)) {
                    continue;
                }
                String pair = b == null ? a.getUUID().toString() : pairKey(a.getUUID(), b.getUUID());
                if (!Data.get(server).tie(def.number(), gate.id(), pair)) {
                    a.displayClientMessage(Component.translatable("message.amemaru.nexus.same_pair", gate.name()).withStyle(ChatFormatting.GRAY),
                            true);
                    return;
                }
                light(server, def, nexus, gate, a, b);
                return;
            }
        }
    }

    private static boolean nearPedestal(FloorDef def, FloorFeatures.Nexus nexus, FloorFeatures.KnotGate gate, ServerPlayer a,
                                        @Nullable ServerPlayer b) {
        double r = nexus.pedestalRange() * nexus.pedestalRange();
        for (BlockPos p : gate.pedestals()) {
            Vec3 c = Vec3.atCenterOf(def.world(p));
            if (a.distanceToSqr(c) <= r || b != null && b.distanceToSqr(c) <= r) {
                return true;
            }
        }
        return false;
    }

    private static void light(MinecraftServer server, FloorDef def, FloorFeatures.Nexus nexus, FloorFeatures.KnotGate gate, ServerPlayer a,
                              @Nullable ServerPlayer b) {
        int lit = Data.get(server).lit(def.number(), gate.id());
        int need = nexus.need(Math.max(1, onFloor(server, def).size()));
        ServerLevel level = a.serverLevel();
        BlockPos pedestal = def.world(gate.pedestals().get(0));
        level.playSound(null, pedestal, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.6F, 1.2F);
        level.sendParticles(ParticleTypes.END_ROD, pedestal.getX() + 0.5, pedestal.getY() + 1.2, pedestal.getZ() + 0.5, 30, 0.4, 0.8, 0.4, 0.04);
        for (ServerPlayer p : onFloor(server, def)) {
            p.displayClientMessage(Component.translatable("message.amemaru.nexus.knot", gate.name(), Math.min(lit, need), need)
                    .withStyle(ChatFormatting.AQUA), true);
        }
        AmemaruMod.LOGGER.info("[amemaru] Knot tied at {} on floor {} by {}{} ({}/{})", gate.id(), def.number(), a.getGameProfile().getName(),
                b == null ? "" : " and " + b.getGameProfile().getName(), lit, need);
        if (lit >= need) {
            open(server, def, gate);
        } else {
            ServerLevel tower = FloorDefs.towerLevel(server);
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
    }

    /** 門を開ける（その日のうち）。 */
    private static void open(MinecraftServer server, FloorDef def, FloorFeatures.KnotGate gate) {
        if (!Data.get(server).setOpen(def.number(), gate.id())) {
            return;
        }
        for (ServerPlayer p : onFloor(server, def)) {
            p.sendSystemMessage(Component.translatable("message.amemaru.nexus.open", gate.name()).withStyle(ChatFormatting.AQUA));
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
            BlockPos min = def.world(gate.door().min());
            tower.playSound(null, min, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.8F);
        }
        AmemaruMod.LOGGER.info("[amemaru] Knot gate {} opened on floor {}", gate.id(), def.number());
        StoryEventManager.triggerZone(server, def.number(), "gate_" + gate.id(), onFloor(server, def));
        syncFloor(server, def);
    }

    private static String pairKey(UUID a, UUID b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }

    // ================================================================ ブロックを合わせる（門・結び目の灯・観測所）

    /** 門・結び目の灯・観測所の扉を、今のようすに合わせる。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Nexus nexus = def.features().nexus();
        if (nexus == null) {
            return;
        }
        Data data = Data.get(level.getServer());
        for (FloorFeatures.KnotGate gate : nexus.gates()) {
            boolean open = data.isOpen(def.number(), gate.id());
            int lit = open ? gate.knots().size() : data.lit(def.number(), gate.id());
            for (int i = 0; i < gate.knots().size(); i++) {
                BlockPos at = def.world(gate.knots().get(i));
                if (!level.isLoaded(at)) {
                    continue;
                }
                BlockState want = (i < lit ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
                if (level.getBlockState(at).getBlock() != want.getBlock()) {
                    level.setBlock(at, want, Block.UPDATE_ALL);
                }
            }
            setDoor(level, def, gate.door(), open);
        }
        FloorFeatures.Observatory obs = nexus.observatory();
        if (obs != null) {
            StoryState story = StoryState.get(level.getServer());
            boolean revealed = story.has(EXECUTOR_DOWN);
            boolean opened = story.has(OBSERVATORY_OPEN);
            setDoor(level, def, obs.reveal(), revealed);
            setDoor(level, def, obs.door(), opened);
            BlockPos recess = def.world(obs.recess());
            if (level.isLoaded(recess) && level.getBlockState(recess).getBlock() instanceof NexusBlocks.Recess) {
                int mode = opened ? NexusBlocks.FILLED : revealed ? NexusBlocks.REVEALED : NexusBlocks.SEALED;
                BlockState state = level.getBlockState(recess);
                if (state.getValue(NexusBlocks.MODE) != mode) {
                    level.setBlock(recess, state.setValue(NexusBlocks.MODE, mode), Block.UPDATE_ALL);
                }
            }
        }
    }

    /** 門を開け閉めする（開けば空気。閉じれば決まったブロック。中に人がいれば閉じない）。変わったら true。 */
    private static boolean setDoor(ServerLevel level, FloorDef def, FloorFeatures.Door door, boolean open) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        if (!open && anyoneIn(level, min, max)) {
            return false;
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
        if (changed && level.isLoaded(min)) {
            Vec3 c = new Vec3((min.getX() + max.getX()) / 2.0 + 0.5, (min.getY() + max.getY()) / 2.0 + 0.5, (min.getZ() + max.getZ()) / 2.0 + 0.5);
            level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y, c.z, 60, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.02);
            level.playSound(null, c.x, c.y, c.z, open ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS,
                    1.6F, 0.6F);
        }
        return changed;
    }

    private static boolean anyoneIn(ServerLevel level, BlockPos min, BlockPos max) {
        AABB box = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(0.3);
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && box.intersects(p.getBoundingBox())) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ 毎 tick（帳・白の縁・ブロックを合わせる）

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
    private static final Perf.Key PERF_TICK = Perf.key(NexusService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ensureListening();
        MinecraftServer server = event.getServer();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        long now = tower.getGameTime();
        if (now % 5 == 2) {
            tickVeils(server, now);
        }
        if (now % 20 == 13) {
            tickRims(server);
        }
        if (now % 100 == 40) {
            for (FloorDef def : FloorDefs.all()) {
                FloorFeatures.Nexus nexus = def.features().nexus();
                if (nexus != null && !nexus.gates().isEmpty() && tower.isLoaded(def.world(nexus.gates().get(0).door().min()))) {
                    reconcile(tower, def);
                } else if (nexus != null && nexus.observatory() != null && tower.isLoaded(def.world(nexus.observatory().recess()))) {
                    reconcile(tower, def);
                }
            }
        }
        if (now % 200 == 90) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().nexus() != null) {
                    syncFloor(server, def);
                }
            }
        }
    }

    /** 断ち糸の帳：入った人を、いちばん近い仲間（いなければひとり）と断ち切る。 */
    private static void tickVeils(MinecraftServer server, long now) {
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Nexus nexus = def.features().nexus();
            if (nexus == null || nexus.gates().isEmpty()) {
                continue;
            }
            List<ServerPlayer> players = onFloor(server, def);
            for (ServerPlayer p : players) {
                if (CutService.isCut(p) || VEILED.getOrDefault(p.getUUID(), 0L) > now) {
                    continue;
                }
                FloorFeatures.KnotGate gate = veilAt(def, nexus, p.position());
                if (gate == null || Data.get(server).isOpen(def.number(), gate.id())) {
                    continue;
                }
                passVeil(server, def, nexus, gate, p, players, now);
            }
        }
    }

    /** 帳をくぐった（自動テストからも）。 */
    public static void passVeil(MinecraftServer server, FloorDef def, FloorFeatures.Nexus nexus, FloorFeatures.KnotGate gate, ServerPlayer p,
                                List<ServerPlayer> players, long now) {
        ServerPlayer partner = null;
        double best = nexus.pairRange() * nexus.pairRange();
        for (ServerPlayer other : players) {
            if (other == p || !other.isAlive() || other.isSpectator() || CutService.isCut(other)) {
                continue;
            }
            double d = other.distanceToSqr(p);
            if (d <= best) {
                best = d;
                partner = other;
            }
        }
        int ticks = nexus.cutSeconds() * 20;
        if (partner != null) {
            CutService.cut(p, partner, ticks, "veil:" + gate.id());
            VEILED.put(partner.getUUID(), now + nexus.veilCooldown() * 20L);
        } else {
            CutService.cutAlone(p, ticks, "veil:" + gate.id());
        }
        VEILED.put(p.getUUID(), now + nexus.veilCooldown() * 20L);
        p.sendSystemMessage(Component.translatable("message.amemaru.nexus.veil", gate.name()).withStyle(ChatFormatting.WHITE));
    }

    @Nullable
    private static FloorFeatures.KnotGate veilAt(FloorDef def, FloorFeatures.Nexus nexus, Vec3 pos) {
        Vec3 o = def.originVec();
        for (FloorFeatures.KnotGate gate : nexus.gates()) {
            if (gate.veil().move(o).contains(pos)) {
                return gate;
            }
        }
        return null;
    }

    /** 白の縁：中にいる人は、決まった秒ごとにロスト状態「静寂」（1秒ごとに数える）。 */
    private static void tickRims(MinecraftServer server) {
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Nexus nexus = def.features().nexus();
            if (nexus == null || nexus.rims().isEmpty()) {
                continue;
            }
            for (ServerPlayer p : onFloor(server, def)) {
                if (!inRim(def, nexus, p.position())) {
                    RIM.remove(p.getUUID());
                    continue;
                }
                int seconds = RIM.merge(p.getUUID(), 1, Integer::sum);
                if (seconds == 1) {
                    p.displayClientMessage(Component.translatable("message.amemaru.nexus.rim").withStyle(ChatFormatting.WHITE), true);
                }
                if (seconds % nexus.rimSeconds() == 0) {
                    LostService.inflict(p, ModEffects.LOST_SILENCE.get(), nexus.rimSeconds() * 20 + 30);
                    p.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.6, 0.8, 0.6, 0.01);
                }
            }
        }
    }

    /** その所が、白の縁の中か。 */
    public static boolean inRim(FloorDef def, FloorFeatures.Nexus nexus, Vec3 pos) {
        Vec3 o = def.originVec();
        for (AABB box : nexus.rims()) {
            if (box.move(o).contains(pos)) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ 異界観測所

    /** 石板のくぼみに触れた。 */
    public static void useRecess(ServerPlayer player, BlockPos pos) {
        StoryState story = StoryState.get(player.server);
        if (story.has(OBSERVATORY_OPEN)) {
            player.displayClientMessage(Component.translatable("message.amemaru.nexus.recess_open").withStyle(ChatFormatting.AQUA), true);
            return;
        }
        if (!story.has(EXECUTOR_DOWN)) {
            player.displayClientMessage(Component.translatable("message.amemaru.nexus.recess_sealed").withStyle(ChatFormatting.GRAY), true);
            player.serverLevel().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.5F);
            return;
        }
        if (StoryEventManager.isPlaying(player)) {
            return;
        }
        // エルネストが駆けつけ、石板がはまる（場面の終わりに、サーバーの物語フラグ OBSERVATORY_OPEN が立って、扉が開く）
        StoryEventManager.play(player, TABLET_EVENT, false);
    }

    /** 古代記録を受け取った（TempleService から）：召喚記録なら、サーバー全体に召喚記録を流す（ほかの人にも）。 */
    public static void onRelicTaken(ServerPlayer reader, int floor, FloorFeatures.Relic relic) {
        if (!SUMMON_EVENT.toString().equals(relic.event())) {
            return;
        }
        StoryState story = StoryState.get(reader.server);
        if (story.has(SUMMON_TRUTH)) {
            return;
        }
        story.add(SUMMON_TRUTH);
        for (ServerPlayer p : reader.server.getPlayerList().getPlayers()) {
            if (p != reader && !StoryEventManager.isPlaying(p)) {
                StoryEventManager.play(p, SUMMON_EVENT, false);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] {} read the summoning record; played for everyone online", reader.getGameProfile().getName());
    }

    /** 場面を見終えた（StoryEventManager から）：召喚記録を見届けた人に、称号のできごと（見逃した人は、記憶の再生で）。 */
    public static void onSceneFinished(ServerPlayer player, ResourceLocation event, boolean replay) {
        if (SUMMON_EVENT.equals(event)) {
            jp.amemaru.lostconnection.guild.TitleService.onEvent(player, TRUTH_WITNESSED);
        }
        if (TABLET_EVENT.equals(event) || SUMMON_EVENT.equals(event)) {
            ServerLevel tower = FloorDefs.towerLevel(player.server);
            FloorDef def = FloorDefs.byNumber(15);
            if (tower != null && def != null) {
                reconcile(tower, def);
            }
        }
    }

    // ================================================================ 封印・数・管理者

    /** 結び門がすべて開いたか（封印の条件 knots）。 */
    public static boolean allOpen(MinecraftServer server, FloorDef def) {
        FloorFeatures.Nexus nexus = def.features().nexus();
        if (nexus == null) {
            return true;
        }
        for (FloorFeatures.KnotGate gate : nexus.gates()) {
            if (!Data.get(server).isOpen(def.number(), gate.id())) {
                return false;
            }
        }
        return true;
    }

    /** [開いた門, 門の数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Nexus nexus = def.features().nexus();
        if (nexus == null) {
            return new int[]{0, 0};
        }
        int open = 0;
        for (FloorFeatures.KnotGate gate : nexus.gates()) {
            if (Data.get(server).isOpen(def.number(), gate.id())) {
                open++;
            }
        }
        return new int[]{open, nexus.gates().size()};
    }

    /** 開いた門の印（門の並びの順のビット。物語の画面の封印の進み）。 */
    public static int openBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.Nexus nexus = def.features().nexus();
        int bits = 0;
        if (nexus != null) {
            for (int i = 0; i < nexus.gates().size(); i++) {
                if (Data.get(server).isOpen(def.number(), nexus.gates().get(i).id())) {
                    bits |= 1 << i;
                }
            }
        }
        return bits;
    }

    /** 管理者：すべての門を開けたことにする（{@code gate} があれば、その門だけ）。 */
    public static void solve(MinecraftServer server, FloorDef def, @Nullable String gateId) {
        FloorFeatures.Nexus nexus = def.features().nexus();
        if (nexus == null) {
            return;
        }
        for (FloorFeatures.KnotGate gate : nexus.gates()) {
            if (gateId == null || gate.id().equals(gateId)) {
                open(server, def, gate);
            }
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
    }

    /** 管理者・自動テスト：結び目をひとつともす（ふたりのキーは決まった文字。開いていれば何もしない）。 */
    public static boolean tieAdmin(MinecraftServer server, FloorDef def, String gateId, String pair) {
        FloorFeatures.Nexus nexus = def.features().nexus();
        FloorFeatures.KnotGate gate = nexus == null ? null : nexus.gate(gateId);
        if (gate == null || Data.get(server).isOpen(def.number(), gateId) || !Data.get(server).tie(def.number(), gateId, pair)) {
            return false;
        }
        int need = nexus.need(Math.max(1, onFloor(server, def).size()));
        if (Data.get(server).lit(def.number(), gateId) >= need) {
            open(server, def, gate);
        } else {
            ServerLevel tower = FloorDefs.towerLevel(server);
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
        return true;
    }

    /** 進行日が変わった（管理者のリセットからも）：結び目は消え、門は閉じる。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        VEILED.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().nexus() != null) {
                    reconcile(tower, def);
                    syncFloor(server, def);
                }
            }
        }
    }

    /** 自動テスト：帳の「もう一度は切られない」を消す。 */
    public static void clearVeiled() {
        VEILED.clear();
    }

    // ================================================================ HUD（階にいる人へ。門ごとのようす）

    /** 階にいる人へ、門ごとのようすを知らせる（NexusS2C）。 */
    public static void syncFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> players = onFloor(server, def);
        if (players.isEmpty()) {
            return;
        }
        CompoundTag tag = state(server, def);
        for (ServerPlayer p : players) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new NexusS2C(tag));
        }
    }

    /** HUD に出すようす：階・門ごとの名前・ともった結び目・要る数・開いたか。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("floor", def.number());
        FloorFeatures.Nexus nexus = def.features().nexus();
        if (nexus == null) {
            return tag;
        }
        int need = nexus.need(Math.max(1, onFloor(server, def).size()));
        ListTag list = new ListTag();
        for (FloorFeatures.KnotGate gate : nexus.gates()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", gate.id());
            one.putString("name", gate.name());
            one.putString("where", gate.where());
            boolean open = Data.get(server).isOpen(def.number(), gate.id());
            one.putBoolean("open", open);
            one.putInt("lit", open ? need : Math.min(need, Data.get(server).lit(def.number(), gate.id())));
            one.putInt("need", need);
            list.add(one);
        }
        tag.put("gates", list);
        return tag;
    }

    static List<ServerPlayer> onFloor(MinecraftServer server, FloorDef def) {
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
