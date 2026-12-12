package jp.amemaru.lostconnection.tower.core;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.CoreS2C;
import jp.amemaru.lostconnection.progression.ProgressionData;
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
import net.minecraft.world.entity.Entity;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 19階「リンク・コアの守護領域」の循環路の再接続と、中枢の扉（12月7日。Phase 0-A 9章の19階のギミック「循環路の再接続。光の糸を
 * 運んで暗い循環路をつなぐ。つないだ数だけ、サーバーのコネクション量が増える」・ロストの侵食「暗い循環路」・11章「19階が攻略されて
 * いなくても、管理者が中枢の扉を開けられる」）【補完】。
 *
 * <ul>
 *   <li>糸の泉（{@link CoreBlocks.ThreadWell}）を右クリックすると、その循環路の光の糸（{@link LightThreadItem}）を受け取る（ひとり
 *       ひとすじ。もうつながった循環路の泉からは受け取れない）。循環路の守り霊（{@link CircuitSpirit}）が泉から現れて、運ぶ人について飛ぶ</li>
 *   <li>糸は、その循環路の上でしか運べない（循環路から {@code carry_range} より離れると、ほどけて泉へ帰る。泉と結節のまわり
 *       {@code end_range} のうちは、離れてもよい）。断ちの刃（{@link #cutBy}）・倒れる・奈落・ほかの階・日が変わると、糸は切れる</li>
 *   <li>結節（{@link CoreBlocks.ThreadNode}）を、その循環路の糸を持って右クリックすると、つながる（その日のうち）。導管が光り、階にいる人
 *       みなに知らせ、つないだ人にコネクション量（行動 {@code circuit_link}）。はじめてつながったのを見た人に、場面 {@code circuit_lit}</li>
 *   <li>ロストの侵食：つながっていない循環路の上にいると、{@code erosion_seconds} 秒ごとに暗がりがたまり、{@code erosion_stacks} たまると
 *       「薄れ」</li>
 *   <li>中枢の扉：物語フラグ {@link #CORE_GATE}（四門突破・管理者）で開く（ずっと）。開いていると、扉の前にノア（{@link #NOA_GATE}）</li>
 *   <li>門の結界：門の番人が膝をつくと開いた光になる（{@link #setGateOpen}。ボスの {@code GateKeeper} から）</li>
 *   <li>進行日が変わると、つながった循環路は暗くなる。持っている前の日の糸は切れる</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class CoreService {
    /** 物語フラグ：19階の四門突破（中枢の扉が開いた。0-A 11章 core_gate。サーバー全体・ずっと）。 */
    public static final ResourceLocation CORE_GATE = AmemaruMod.id("ch4/core_gate");
    /** コネクション量の行動：循環路をつなぐ。 */
    public static final ResourceLocation CIRCUIT_ACTION = AmemaruMod.id("circuit_link");
    /** 中枢の扉の前のノア（街のノアとは別に、19階に立つ）。 */
    public static final ResourceLocation NOA_GATE = AmemaruMod.id("noa_gate");
    /** 物語の場所：循環路がつながった（階にいる人。一人一度）。 */
    public static final String ZONE_CIRCUIT_LIT = "circuit_lit";
    /** 物語の場所：四門突破（守護領域にいる人）。 */
    public static final String ZONE_CORE_GATE = "core_gate";
    /** 右クリックの間（tick）。 */
    static final int TOUCH_GAP = 8;
    /** ノアを置く、扉のまわりの人の距離。 */
    static final double NOA_RANGE = 64.0;

    /** 運んでいる人 → 糸と守り霊。 */
    private static final Map<UUID, Carry> CARRY = new HashMap<>();
    /** 暗がり：人 → [暗い循環路の上にいた秒, たまった暗がり]。 */
    private static final Map<UUID, int[]> EROSION = new HashMap<>();
    private static final Map<UUID, Long> TOUCHED = new HashMap<>();
    private static final Set<UUID> SYNCED = new HashSet<>();
    /** 門の結界が開いている門：階 → 門。 */
    private static final Map<Integer, Set<String>> OPEN_GATES = new HashMap<>();
    /** ボスの四門のようす（HUD）：階 → ようす。 */
    private static final Map<Integer, CompoundTag> GATE_HUD = new HashMap<>();

    record Carry(int floor, String circuit, @Nullable UUID spirit) {
    }

    private CoreService() {
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_core";
        /** その日につながった循環路（"階:循環路" → "UUID|名前"）。 */
        private final Map<String, String> connected = new LinkedHashMap<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            CompoundTag in = tag.getCompound("connected");
            for (String key : in.getAllKeys()) {
                data.connected.put(key, in.getString(key));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag in = new CompoundTag();
            connected.forEach(in::putString);
            tag.put("connected", in);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean isConnected(int floor, String circuit) {
            return connected.containsKey(floor + ":" + circuit);
        }

        /** つないだ人の名前（つながっていなければ空）。 */
        public String connectedBy(int floor, String circuit) {
            String v = connected.get(floor + ":" + circuit);
            if (v == null) {
                return "";
            }
            int bar = v.indexOf('|');
            return bar < 0 ? v : v.substring(bar + 1);
        }

        public int count(int floor) {
            int n = 0;
            String prefix = floor + ":";
            for (String key : connected.keySet()) {
                if (key.startsWith(prefix)) {
                    n++;
                }
            }
            return n;
        }

        boolean connect(int floor, String circuit, @Nullable UUID who, String name) {
            String key = floor + ":" + circuit;
            if (connected.containsKey(key)) {
                return false;
            }
            connected.put(key, (who == null ? "-" : who.toString()) + "|" + name);
            setDirty();
            return true;
        }

        public void clear() {
            if (!connected.isEmpty()) {
                connected.clear();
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
    private static final Perf.Key PERF_TICK = Perf.key(CoreService.class);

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
        if (now % 20 == 11) {
            tickStrayThreads(server, tower);
            SYNCED.removeIf(id -> {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                return p == null || p.level() != tower || coreAt(p.position()) == null;
            });
        }
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Core core = def.features().core();
            if (core == null) {
                continue;
            }
            List<ServerPlayer> players = onFloor(server, def);
            if (players.isEmpty()) {
                continue;
            }
            if (now % 5 == 0) {
                tickCarriers(tower, def, core, players);
            }
            if (now % 20 == 3) {
                tickErosion(def, core, players);
                tickNoa(tower, def, core, players);
                for (ServerPlayer p : players) {
                    if (SYNCED.add(p.getUUID())) {
                        syncTo(p, def);
                    }
                }
            }
            if (now % 100 == 60) {
                reconcile(tower, def);
            }
            if (now % 40 == 17) {
                syncFloor(server, def);
            }
        }
    }

    // ================================================================ 光の糸

    private static boolean touchedRecently(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Long last = TOUCHED.get(player.getUUID());
        if (last != null && now - last < TOUCH_GAP) {
            return true;
        }
        TOUCHED.put(player.getUUID(), now);
        return false;
    }

    /** 糸の泉に触れた（{@link CoreBlocks.ThreadWell} から）：光の糸を受け取る。 */
    public static void takeThread(ServerPlayer player, BlockPos pos) {
        FloorDef def = coreAt(player.position());
        FloorFeatures.Core core = def == null ? null : def.features().core();
        if (core == null || touchedRecently(player)) {
            return;
        }
        FloorFeatures.Circuit circuit = core.circuitAt(pos.subtract(def.world(BlockPos.ZERO)));
        if (circuit == null) {
            return;
        }
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        int day = ProgressionData.currentDay(server);
        dropStale(player, day);
        Data data = Data.get(server);
        if (data.isConnected(def.number(), circuit.id())) {
            player.displayClientMessage(Component.translatable("message.amemaru.core.well_done", circuit.name(),
                    data.connectedBy(def.number(), circuit.id())).withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.6F);
            return;
        }
        ItemStack held = LightThreadItem.find(player);
        if (!held.isEmpty()) {
            String key = LightThreadItem.circuit(held).equals(circuit.id()) ? "message.amemaru.core.well_same" : "message.amemaru.core.well_one";
            player.displayClientMessage(Component.translatable(key, LightThreadItem.name(held)).withStyle(ChatFormatting.YELLOW), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.8F);
            return;
        }
        ItemStack stack = LightThreadItem.create(ModItems.CIRCUIT_THREAD.get(), def.number(), circuit.id(), circuit.name(), day);
        if (!player.getInventory().add(stack)) {
            player.displayClientMessage(Component.translatable("message.amemaru.core.full").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        Vec3 c = Vec3.atCenterOf(pos);
        level.sendParticles(CoreBlocks.THREAD, c.x, c.y + 0.8, c.z, 30, 0.3, 0.5, 0.3, 0.03);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4F, 1.3F);
        player.displayClientMessage(Component.translatable("message.amemaru.core.took", circuit.name()).withStyle(ChatFormatting.AQUA), true);
        startCarry(level, def, core, player, circuit);
        AmemaruMod.LOGGER.info("[amemaru] {} took the light thread of {} on floor {}", player.getGameProfile().getName(), circuit.id(),
                def.number());
        syncTo(player, def);
    }

    /** 運びはじめる（守り霊を出す）。 */
    private static void startCarry(ServerLevel level, FloorDef def, FloorFeatures.Core core, ServerPlayer player, FloorFeatures.Circuit circuit) {
        Carry old = CARRY.remove(player.getUUID());
        dismissSpirit(level, old);
        CircuitSpirit spirit = CircuitSpirit.summon(level, player, def.world(Vec3.atBottomCenterOf(circuit.well())), core.spiritRange(),
                core.wardSeconds());
        CARRY.put(player.getUUID(), new Carry(def.number(), circuit.id(), spirit == null ? null : spirit.getUUID()));
    }

    private static void dismissSpirit(ServerLevel level, @Nullable Carry carry) {
        if (carry == null || carry.spirit() == null) {
            return;
        }
        Entity e = level.getEntity(carry.spirit());
        if (e != null) {
            level.sendParticles(CoreBlocks.THREAD, e.getX(), e.getY(), e.getZ(), 20, 0.3, 0.3, 0.3, 0.04);
            e.discard();
        }
    }

    /** 運んでいる糸の循環路（運んでいなければ空）。 */
    public static String carrying(ServerPlayer player) {
        ItemStack held = LightThreadItem.find(player);
        return held.isEmpty() ? "" : LightThreadItem.circuit(held);
    }

    /** その人の守り霊（いなければ null）。 */
    @Nullable
    public static CircuitSpirit spiritOf(ServerPlayer player) {
        Carry carry = CARRY.get(player.getUUID());
        if (carry == null || carry.spirit() == null) {
            return null;
        }
        return player.serverLevel().getEntity(carry.spirit()) instanceof CircuitSpirit s && s.isAlive() ? s : null;
    }

    /**
     * 断ちの刃に当たった（断絶の尖兵から）：守り霊が受け止められれば受け止め、できなければ糸が切れる。
     *
     * @return 糸が切れたら true（運んでいない・受け止めたら false）
     */
    public static boolean cutBy(ServerPlayer player) {
        if (carrying(player).isEmpty()) {
            return false;
        }
        CircuitSpirit spirit = spiritOf(player);
        if (spirit != null && spirit.ward()) {
            player.displayClientMessage(Component.translatable("message.amemaru.core.warded").withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        snap(player, "message.amemaru.core.snap_cut");
        return true;
    }

    /** 糸が切れる（持ち物から消え、守り霊も消える）。{@code reason}：本人に出す言葉。 */
    public static void snap(ServerPlayer player, String reason) {
        boolean had = false;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof LightThreadItem) {
                inv.setItem(i, ItemStack.EMPTY);
                had = true;
            }
        }
        Carry carry = CARRY.remove(player.getUUID());
        dismissSpirit(player.serverLevel(), carry);
        if (had) {
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.0F, 1.4F);
            player.displayClientMessage(Component.translatable(reason).withStyle(ChatFormatting.GRAY), true);
            FloorDef def = coreAt(player.position());
            if (def != null) {
                syncTo(player, def);
            }
        }
    }

    /** 日の古い糸を、持ち物から消す（日が変わると切れる）。消した数。 */
    static int dropStale(ServerPlayer player, int day) {
        int n = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.getItem() instanceof LightThreadItem && LightThreadItem.day(stack) != day) {
                inv.setItem(i, ItemStack.EMPTY);
                n++;
            }
        }
        if (n > 0) {
            Carry carry = CARRY.remove(player.getUUID());
            dismissSpirit(player.serverLevel(), carry);
            player.displayClientMessage(Component.translatable("message.amemaru.core.stale").withStyle(ChatFormatting.GRAY), true);
        }
        return n;
    }

    /** 運ぶ人を見る：糸を手放した・循環路を外れた・守り霊がいない。 */
    private static void tickCarriers(ServerLevel level, FloorDef def, FloorFeatures.Core core, List<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            ItemStack held = LightThreadItem.find(p);
            Carry carry = CARRY.get(p.getUUID());
            if (held.isEmpty()) {
                if (carry != null) {
                    CARRY.remove(p.getUUID());
                    dismissSpirit(level, carry);
                }
                continue;
            }
            FloorFeatures.Circuit circuit = core.circuit(LightThreadItem.circuit(held));
            if (circuit == null || LightThreadItem.floor(held) != def.number()) {
                snap(p, "message.amemaru.core.snap_left");
                continue;
            }
            if (!p.isAlive()) {
                snap(p, "message.amemaru.core.snap_down");
                continue;
            }
            if (!onCircuit(def, core, circuit, p.position())) {
                snap(p, "message.amemaru.core.snap_unravel");
                continue;
            }
            if (carry == null || !circuit.id().equals(carry.circuit()) || spiritOf(p) == null) {
                Carry old = CARRY.remove(p.getUUID());
                dismissSpirit(level, old);
                CircuitSpirit spirit = CircuitSpirit.summon(level, p, p.position(), core.spiritRange(), core.wardSeconds());
                CARRY.put(p.getUUID(), new Carry(def.number(), circuit.id(), spirit == null ? null : spirit.getUUID()));
            }
        }
    }

    /** 糸を運べる所か（循環路のまん中の線から carry_range のうち・泉か結節のまわり end_range のうち）。 */
    public static boolean onCircuit(FloorDef def, FloorFeatures.Core core, FloorFeatures.Circuit circuit, Vec3 pos) {
        Vec3 local = pos.subtract(def.originVec());
        if (circuit.distance(local) <= core.carryRange()) {
            return true;
        }
        return local.distanceTo(Vec3.atBottomCenterOf(circuit.well())) <= core.endRange()
                || local.distanceTo(Vec3.atBottomCenterOf(circuit.node())) <= core.endRange();
    }

    /** 19階の外にいる人の糸を切る（ほかの階・街へ行った。毎秒）。 */
    private static void tickStrayThreads(MinecraftServer server, ServerLevel tower) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!CARRY.containsKey(p.getUUID()) && LightThreadItem.find(p).isEmpty()) {
                continue;
            }
            FloorDef def = p.level() == tower ? coreAt(p.position()) : null;
            if (def == null) {
                snap(p, "message.amemaru.core.snap_left");
            } else {
                dropStale(p, ProgressionData.currentDay(server));
            }
        }
        CARRY.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }

    /** 結節に触れた（{@link CoreBlocks.ThreadNode} から）：持っている糸をつなぐ。 */
    public static void useNode(ServerPlayer player, BlockPos pos) {
        FloorDef def = coreAt(player.position());
        FloorFeatures.Core core = def == null ? null : def.features().core();
        if (core == null || touchedRecently(player)) {
            return;
        }
        FloorFeatures.Circuit here = core.circuitAt(pos.subtract(def.world(BlockPos.ZERO)));
        if (here == null) {
            return;
        }
        MinecraftServer server = player.server;
        dropStale(player, ProgressionData.currentDay(server));
        Data data = Data.get(server);
        ItemStack held = LightThreadItem.find(player);
        if (held.isEmpty()) {
            Component text = data.isConnected(def.number(), here.id())
                    ? Component.translatable("message.amemaru.core.node_done", here.name(), data.connectedBy(def.number(), here.id()))
                    : Component.translatable("message.amemaru.core.node_empty", here.name());
            player.displayClientMessage(text.copy().withStyle(ChatFormatting.AQUA), true);
            player.sendSystemMessage(Component.translatable("message.amemaru.core.count", data.count(def.number()), core.circuits().size(),
                    core.need()).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!here.id().equals(LightThreadItem.circuit(held))) {
            player.displayClientMessage(Component.translatable("message.amemaru.core.node_other", here.name(), LightThreadItem.name(held))
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        connect(player, def, core, here);
    }

    /** 糸を結節につなぐ。つないだら true。 */
    static boolean connect(ServerPlayer player, FloorDef def, FloorFeatures.Core core, FloorFeatures.Circuit circuit) {
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        Data data = Data.get(server);
        if (!data.connect(def.number(), circuit.id(), player.getUUID(), player.getGameProfile().getName())) {
            snap(player, "message.amemaru.core.snap_already");
            return false;
        }
        // 糸と守り霊は、つながった循環路へ溶けていく
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof LightThreadItem) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        Carry carry = CARRY.remove(player.getUUID());
        dismissSpirit(level, carry);
        int got = jp.amemaru.lostconnection.connection.ConnectionService.award(player, CIRCUIT_ACTION);
        lit(level, def, circuit, true);
        int count = data.count(def.number());
        int total = core.circuits().size();
        List<ServerPlayer> players = onFloor(server, def);
        for (ServerPlayer p : players) {
            p.sendSystemMessage(Component.translatable("message.amemaru.core.connected", circuit.name(), player.getDisplayName(), count, total)
                    .withStyle(ChatFormatting.AQUA));
            if (count == core.need()) {
                p.sendSystemMessage(Component.translatable("message.amemaru.core.enough", core.need()).withStyle(ChatFormatting.GOLD));
            }
        }
        StoryEventManager.triggerZone(server, def.number(), ZONE_CIRCUIT_LIT, players);
        AmemaruMod.LOGGER.info("[amemaru] {} connected the circuit {} on floor {} ({}/{}, {} CP)", player.getGameProfile().getName(),
                circuit.id(), def.number(), count, total, got);
        reconcile(level, def);
        syncFloor(server, def);
        return true;
    }

    /** 循環路の泉・結節・導管を、つながったかどうかに合わせて光らせる（{@code ripple}：結節から泉へ光が走る粒）。 */
    private static void lit(ServerLevel level, FloorDef def, FloorFeatures.Circuit circuit, boolean ripple) {
        Data data = Data.get(level.getServer());
        boolean on = data.isConnected(def.number(), circuit.id());
        setLit(level, def.world(circuit.well()), !on, ModBlocks.THREAD_WELL.get());
        setLit(level, def.world(circuit.node()), on, ModBlocks.THREAD_NODE.get());
        for (BlockPos stud : circuit.studs()) {
            setLit(level, def.world(stud), on, ModBlocks.CORE_CONDUIT.get());
        }
        if (ripple && on) {
            List<BlockPos> studs = circuit.studs();
            for (int k = 0; k < studs.size(); k += 2) {
                Vec3 c = Vec3.atCenterOf(def.world(studs.get(k)));
                level.sendParticles(CoreBlocks.THREAD, c.x, c.y + 0.8, c.z, 6, 0.3, 0.3, 0.3, 0.02);
            }
            Vec3 n = Vec3.atCenterOf(def.world(circuit.node()));
            level.playSound(null, n.x, n.y, n.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 1.2F);
            level.playSound(null, n.x, n.y, n.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.0F, 0.8F);
            Vec3 w = Vec3.atCenterOf(def.world(circuit.well()));
            level.playSound(null, w.x, w.y, w.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.0F, 1.2F);
        }
    }

    private static void setLit(ServerLevel level, BlockPos at, boolean lit, Block block) {
        if (!level.isLoaded(at)) {
            return;
        }
        BlockState state = level.getBlockState(at);
        if (state.getBlock() == block && state.hasProperty(CoreBlocks.LIT) && state.getValue(CoreBlocks.LIT) != lit) {
            level.setBlock(at, state.setValue(CoreBlocks.LIT, lit), Block.UPDATE_ALL);
        }
    }

    // ================================================================ ロストの侵食（暗い循環路）

    /** 1秒ごと：つながっていない循環路の上にいる人に、暗がりがたまる。 */
    private static void tickErosion(FloorDef def, FloorFeatures.Core core, List<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            erode(def, core, p);
        }
    }

    /** ひとりぶんの暗がり（1秒。自動テストからも）。「薄れ」になったら true。 */
    public static boolean erode(FloorDef def, FloorFeatures.Core core, ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || !p.isAlive()) {
            EROSION.remove(p.getUUID());
            return false;
        }
        FloorFeatures.Circuit dark = darkCircuitAt(p.server, def, core, p.position());
        if (dark == null) {
            if (EROSION.remove(p.getUUID()) != null) {
                syncTo(p, def);
            }
            return false;
        }
        int[] e = EROSION.computeIfAbsent(p.getUUID(), k -> new int[2]);
        e[0]++;
        if (e[0] % core.erosionSeconds() != 0) {
            return false;
        }
        e[1]++;
        if (e[1] >= core.erosionStacks()) {
            e[1] = 0;
            LostService.inflict(p, ModEffects.LOST_FADE.get(), core.fadeSeconds() * 20);
            p.displayClientMessage(Component.translatable("message.amemaru.core.faded", dark.name()).withStyle(ChatFormatting.GRAY), true);
            p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0F, 0.6F);
            syncTo(p, def);
            return true;
        }
        p.displayClientMessage(Component.translatable("message.amemaru.core.darkness", e[1], core.erosionStacks()).withStyle(ChatFormatting.DARK_GRAY),
                true);
        syncTo(p, def);
        return false;
    }

    /** その所の、つながっていない循環路（橋の上。なければ null）。 */
    @Nullable
    public static FloorFeatures.Circuit darkCircuitAt(MinecraftServer server, FloorDef def, FloorFeatures.Core core, Vec3 pos) {
        Vec3 local = pos.subtract(def.originVec());
        Data data = Data.get(server);
        for (FloorFeatures.Circuit c : core.circuits()) {
            if (data.isConnected(def.number(), c.id())) {
                continue;
            }
            double y = local.y - c.well().getY();
            if (y < -2.0 || y > 5.0) {
                continue;
            }
            if (c.distance(local) <= core.erosionWidth()) {
                return c;
            }
        }
        return null;
    }

    /** たまった暗がり（HUD・自動テスト）。 */
    public static int darkness(ServerPlayer player) {
        int[] e = EROSION.get(player.getUUID());
        return e == null ? 0 : e[1];
    }

    // ================================================================ 鳴らない鐘（静寂の門）

    /** 鳴らない鐘を右クリックした（{@link CoreBlocks.SilentBell} から）：静寂の門番の祈りへ知らせる。 */
    public static void ringBell(ServerPlayer player, int index, BlockPos pos) {
        if (touchedRecently(player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.6F, 0.7F);
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.5);
        boolean heard = false;
        for (jp.amemaru.lostconnection.enemy.boss.GateKeeper keeper : level.getEntitiesOfClass(
                jp.amemaru.lostconnection.enemy.boss.GateKeeper.class, new AABB(pos).inflate(30.0))) {
            heard |= keeper.onBellRung(player, index);
        }
        if (!heard) {
            player.displayClientMessage(Component.translatable("message.amemaru.core.bell_idle").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ================================================================ 中枢の扉・門の結界・ノア

    /** 中枢の扉が開いているか（四門突破・管理者。ずっと）。 */
    public static boolean coreOpen(MinecraftServer server) {
        return StoryState.get(server).has(CORE_GATE);
    }

    /** 中枢の扉を開ける（四門突破・管理者）。はじめて開いたら true。 */
    public static boolean openCore(MinecraftServer server) {
        StoryState story = StoryState.get(server);
        boolean first = !story.has(CORE_GATE);
        story.add(CORE_GATE);
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().core() != null && tower != null) {
                reconcile(tower, def);
                syncFloor(server, def);
            }
        }
        if (first) {
            AmemaruMod.LOGGER.info("[amemaru] The core gate opened");
        }
        return first;
    }

    /** 管理者：中枢の扉を閉じる（物語フラグ ch4/core_gate を消す。扉の前のノアもいなくなる）。 */
    public static void closeCore(MinecraftServer server) {
        StoryState.get(server).remove(CORE_GATE);
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().core() != null && tower != null) {
                reconcile(tower, def);
                removeNoa(tower, def);
                syncFloor(server, def);
            }
        }
    }

    /** 門の結界を開く・閉じる（門の番人が膝をついた・立ち上がった。四門突破のあとは開いたまま）。 */
    public static void setGateOpen(ServerLevel level, FloorDef def, String gate, boolean open) {
        Set<String> set = OPEN_GATES.computeIfAbsent(def.number(), k -> new HashSet<>());
        boolean changed = open ? set.add(gate) : set.remove(gate);
        FloorFeatures.Core core = def.features().core();
        if (core == null) {
            return;
        }
        FloorFeatures.Gate g = core.gate(gate);
        if (g != null && g.seal() != null) {
            setSeal(level, def, g.seal(), open);
        }
        if (changed) {
            syncFloor(level.getServer(), def);
        }
    }

    public static boolean gateOpen(FloorDef def, String gate) {
        Set<String> set = OPEN_GATES.get(def.number());
        return set != null && set.contains(gate);
    }

    /** ボスの四門のようす（HUD。{@code GateCore} が毎秒。null なら消す）。 */
    public static void setGateHud(MinecraftServer server, FloorDef def, @Nullable CompoundTag tag) {
        if (tag == null) {
            if (GATE_HUD.remove(def.number()) != null) {
                syncFloor(server, def);
            }
            return;
        }
        GATE_HUD.put(def.number(), tag.copy());
        syncFloor(server, def);
    }

    private static void setSeal(ServerLevel level, FloorDef def, FloorFeatures.Door seal, boolean open) {
        BlockPos min = def.world(seal.min());
        BlockPos max = def.world(seal.max());
        for (BlockPos at : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(at)) {
                continue;
            }
            BlockState state = level.getBlockState(at);
            if (state.getBlock() == ModBlocks.GATE_SEAL.get() && state.getValue(CoreBlocks.OPEN) != open) {
                level.setBlock(at, state.setValue(CoreBlocks.OPEN, open), Block.UPDATE_ALL);
            }
        }
    }

    /** 扉を開け閉めする（開けば空気。閉じれば決まったブロック。中に人がいれば閉じない）。変わったら true。 */
    static boolean setDoor(ServerLevel level, FloorDef def, FloorFeatures.Door door, boolean open) {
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
                : (closed == null || closed == Blocks.AIR ? ModBlocks.CORE_DOOR.get() : closed).defaultBlockState();
        boolean changed = false;
        for (BlockPos at : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(at) || level.getBlockState(at).getBlock() == want.getBlock()) {
                continue;
            }
            level.setBlock(at, want, Block.UPDATE_ALL);
            changed = true;
        }
        if (changed && open && level.isLoaded(min)) {
            Vec3 c = new Vec3((min.getX() + max.getX() + 1) / 2.0, (min.getY() + max.getY() + 1) / 2.0, (min.getZ() + max.getZ() + 1) / 2.0);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 120, 2.0, 2.5, 0.6, 0.05);
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 60, 2.0, 2.5, 0.6, 0.05);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.4F, 1.2F);
        }
        return changed;
    }

    /** 階の仕掛けを、保存の状態に合わせる（泉・結節・導管・中枢の扉・門の結界。読み込まれている所だけ）。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Core core = def.features().core();
        if (core == null) {
            return;
        }
        for (FloorFeatures.Circuit c : core.circuits()) {
            lit(level, def, c, false);
        }
        if (core.door() != null) {
            setDoor(level, def, core.door(), coreOpen(level.getServer()));
        }
        boolean broken = coreOpen(level.getServer());
        for (FloorFeatures.Gate g : core.gates()) {
            if (g.seal() != null) {
                setSeal(level, def, g.seal(), broken || gateOpen(def, g.id()));
            }
        }
    }

    /** 扉が開いていれば、扉の前にノア（近くに人がいるときだけ置く）。 */
    private static void tickNoa(ServerLevel level, FloorDef def, FloorFeatures.Core core, List<ServerPlayer> players) {
        if (core.noa() == null) {
            return;
        }
        Vec3 at = def.originVec().add(core.noa());
        // 12月7日（その19の3）：エンディングで「またね」と言って姿を消したあとは、扉の前にもいない（どこへ行ったかは描かない）
        if (!coreOpen(level.getServer()) || jp.amemaru.lostconnection.story.StoryState.get(level.getServer())
                .has(jp.amemaru.lostconnection.tower.finale.EndingService.NOA_GONE)) {
            removeNoa(level, def);
            return;
        }
        if (!level.isLoaded(BlockPos.containing(at))) {
            return;
        }
        boolean near = false;
        for (ServerPlayer p : players) {
            if (p.position().distanceTo(at) <= NOA_RANGE) {
                near = true;
                break;
            }
        }
        if (near && noas(level, at).isEmpty()) {
            spawnNoa(level, def);
        }
    }

    private static List<jp.amemaru.lostconnection.npc.NpcEntity> noas(ServerLevel level, Vec3 at) {
        return level.getEntitiesOfClass(jp.amemaru.lostconnection.npc.NpcEntity.class, new AABB(at, at).inflate(8.0),
                npc -> NOA_GATE.equals(npc.npcId()));
    }

    /** 扉の前にノアを置く（自動テストからも）。 */
    @Nullable
    public static jp.amemaru.lostconnection.npc.NpcEntity spawnNoa(ServerLevel level, FloorDef def) {
        FloorFeatures.Core core = def.features().core();
        if (core == null || core.noa() == null) {
            return null;
        }
        Vec3 at = def.originVec().add(core.noa());
        jp.amemaru.lostconnection.npc.NpcEntity npc = jp.amemaru.lostconnection.core.registry.ModEntities.NPC.get().create(level);
        if (npc == null) {
            return null;
        }
        npc.setNpcId(NOA_GATE);
        npc.moveTo(at.x, at.y, at.z, core.noaYaw(), 0.0F);
        npc.setYHeadRot(core.noaYaw());
        npc.setYBodyRot(core.noaYaw());
        npc.setHome(at, core.noaYaw());
        level.addFreshEntity(npc);
        level.sendParticles(CoreBlocks.THREAD, at.x, at.y + 1.0, at.z, 20, 0.3, 0.6, 0.3, 0.01);
        return npc;
    }

    private static void removeNoa(ServerLevel level, FloorDef def) {
        FloorFeatures.Core core = def.features().core();
        if (core == null || core.noa() == null) {
            return;
        }
        Vec3 at = def.originVec().add(core.noa());
        if (!level.isLoaded(BlockPos.containing(at))) {
            return;
        }
        for (jp.amemaru.lostconnection.npc.NpcEntity npc : noas(level, at)) {
            npc.discard();
        }
    }

    /** 扉の前のノアの数（自動テスト。読み込まれている所だけ）。 */
    public static int noaCount(ServerLevel level, FloorDef def) {
        FloorFeatures.Core core = def.features().core();
        if (core == null || core.noa() == null) {
            return 0;
        }
        return noas(level, def.originVec().add(core.noa())).size();
    }

    // ================================================================ 封印・管理者・日

    /** 封印の条件 circuits：その日のうちに、決まった数の循環路がつながったか。 */
    public static boolean enough(MinecraftServer server, FloorDef def) {
        FloorFeatures.Core core = def.features().core();
        return core == null || Data.get(server).count(def.number()) >= core.need();
    }

    /** [その日につながった循環路の数, 封印に要る数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Core core = def.features().core();
        return new int[]{Data.get(server).count(def.number()), core == null ? 0 : core.need()};
    }

    public static boolean connected(MinecraftServer server, FloorDef def, String circuit) {
        return Data.get(server).isConnected(def.number(), circuit);
    }

    /** 管理者・自動テスト：循環路をつないだことにする（{@code name}：つないだ人の名前）。つないだら true。 */
    public static boolean connectAdmin(MinecraftServer server, FloorDef def, String circuit, String name) {
        FloorFeatures.Core core = def.features().core();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (core == null || tower == null || core.circuit(circuit) == null) {
            return false;
        }
        if (!Data.get(server).connect(def.number(), circuit, null, name)) {
            return false;
        }
        reconcile(tower, def);
        syncFloor(server, def);
        return true;
    }

    /** 管理者：すべての循環路をつないだことにする。 */
    public static void solve(MinecraftServer server, FloorDef def, String name) {
        FloorFeatures.Core core = def.features().core();
        if (core == null) {
            return;
        }
        for (FloorFeatures.Circuit c : core.circuits()) {
            connectAdmin(server, def, c.id(), name);
        }
    }

    /** 進行日が変わった（管理者のリセットからも）：循環路は暗くなる。持っている糸は切れる。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        EROSION.clear();
        int day = ProgressionData.currentDay(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            dropStale(p, day);
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().core() == null) {
                continue;
            }
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
    }

    /** 自動テスト：運ぶ人・暗がり・触れた時・門の結界・四門のようすを消す。 */
    public static void clearLive() {
        CARRY.clear();
        EROSION.clear();
        TOUCHED.clear();
        OPEN_GATES.clear();
        GATE_HUD.clear();
    }

    /** 自動テスト：運ぶ人を1回見る。 */
    public static void testTickCarriers(ServerLevel level, FloorDef def, List<ServerPlayer> players) {
        FloorFeatures.Core core = def.features().core();
        if (core != null) {
            tickCarriers(level, def, core, players);
        }
    }

    // ================================================================ HUD（階にいる人へ）

    public static void syncFloor(MinecraftServer server, FloorDef def) {
        for (ServerPlayer p : onFloor(server, def)) {
            syncTo(p, def);
        }
    }

    public static void syncTo(ServerPlayer player, FloorDef def) {
        CompoundTag tag = state(player.server, def);
        ItemStack held = LightThreadItem.find(player);
        tag.putString("thread", held.isEmpty() ? "" : LightThreadItem.name(held));
        CircuitSpirit spirit = spiritOf(player);
        tag.putBoolean("ward", spirit != null && spirit.wardReady());
        tag.putInt("darkness", darkness(player));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CoreS2C(tag));
    }

    /** HUD に使うようす：階・循環路（名前・つながったか・つないだ人）・要る数・中枢の扉・四門。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("floor", def.number());
        FloorFeatures.Core core = def.features().core();
        if (core == null) {
            return tag;
        }
        Vec3 o = def.originVec();
        tag.putDouble("ox", o.x);
        tag.putDouble("oy", o.y);
        tag.putDouble("oz", o.z);
        Data data = Data.get(server);
        ListTag circuits = new ListTag();
        for (FloorFeatures.Circuit c : core.circuits()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", c.id());
            one.putString("name", c.name());
            one.putBoolean("lit", data.isConnected(def.number(), c.id()));
            one.putString("by", data.connectedBy(def.number(), c.id()));
            one.putInt("nx", c.node().getX());
            one.putInt("ny", c.node().getY());
            one.putInt("nz", c.node().getZ());
            one.putInt("wx", c.well().getX());
            one.putInt("wy", c.well().getY());
            one.putInt("wz", c.well().getZ());
            circuits.add(one);
        }
        tag.put("circuits", circuits);
        tag.putInt("need", core.need());
        tag.putBoolean("core_gate", coreOpen(server));
        CompoundTag gates = GATE_HUD.get(def.number());
        if (gates != null) {
            tag.put("gates", gates.copy());
        }
        return tag;
    }

    /** 守護領域の階（その所を含む、core のある階。なければ null）。 */
    @Nullable
    public static FloorDef coreAt(Vec3 pos) {
        for (FloorDef def : FloorDefs.all()) {
            if (def.features().core() != null && def.contains(pos)) {
                return def;
            }
        }
        return null;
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

    /** 四門の環（ボスの部屋のまん中のあたり）にいる人（場面を流す人）。 */
    public static List<ServerPlayer> inDomain(MinecraftServer server, FloorDef def, double radius) {
        List<ServerPlayer> out = new ArrayList<>();
        FloorFeatures.Core core = def.features().core();
        if (core == null || core.hall() == null) {
            return out;
        }
        Vec3 c = def.originVec().add(core.hall());
        for (ServerPlayer p : onFloor(server, def)) {
            if (p.position().distanceTo(c) <= radius) {
                out.add(p);
            }
        }
        return out;
    }

    /** 自動テスト：持っている糸の数。 */
    public static int threads(ServerPlayer player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof LightThreadItem) {
                n += stack.getCount();
            }
        }
        return n;
    }

    /** 自動テスト：決まった印の中のものを数える（使わない印を消す）。 */
    static Set<String> openGates(int floor) {
        return new LinkedHashSet<>(OPEN_GATES.getOrDefault(floor, Set.of()));
    }
}
