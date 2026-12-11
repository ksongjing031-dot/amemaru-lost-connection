package jp.amemaru.lostconnection.tower.lab;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.combat.LostService;
import jp.amemaru.lostconnection.core.registry.ModEffects;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.LabS2C;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 14階「封印された実験区画」の4つの封印（12月1日。Phase 0-A 9章の14階「4か所の封印を、制限時間内にほぼ同時に解除する」）【補完】。
 *
 * <ul>
 *   <li>封印盤（{@link LabBlocks.Console}）を右クリックすると「構え」になる。構えは、階にいる人の数で決まる秒
 *       （{@link FloorFeatures.Bulkhead#holdSeconds}。ひとりなら長い）だけ続く。だれが構えても、みんなの分</li>
 *   <li>すべての封印盤が同時に構えになると、封印が解ける：第一隔壁が開き（みんな。その日のうち）、錠が緑に光り、階にいる人みなに
 *       知らせ、物語の場所「bulkhead_open」のできごとが流れる</li>
 *   <li>構えのまま時間が切れた封印盤があると、警報が鳴る：構えはすべて戻り、決まった秒は構えられない。構えていた封印盤のそばに、
 *       警備の敵が駆けつける</li>
 *   <li>ロストの発生地点（{@code vents} の箱）の中にいると、決まった秒ごとにロスト状態「乱れ」になる（0-A「パーティHUDが乱れる状態が
 *       頻発する」）</li>
 *   <li>進行日が変わると、封印は戻り、隔壁は閉じる（中に人がいれば、出るまで待つ。ほかの階の仕掛けと同じ）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class BulkheadService {
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0.15F, 0.12F), 1.6F);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.4F, 1.0F, 0.5F), 1.4F);

    /** 構え：階 → (封印盤 → 構えが切れる時)。 */
    private static final Map<Integer, Map<String, Long>> ARMED = new HashMap<>();
    /** 警報のあと、構えられない時：階 → 時。 */
    private static final Map<Integer, Long> LOCKED = new HashMap<>();
    /** ロストの発生地点にいた秒：人 → 秒。 */
    private static final Map<UUID, Integer> VENT = new HashMap<>();

    private BulkheadService() {
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_bulkhead";
        private final Set<String> released = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            data.released.addAll(tag.getCompound("released").getAllKeys());
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag r = new CompoundTag();
            for (String key : released) {
                r.putBoolean(key, true);
            }
            tag.put("released", r);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean released(int floor) {
            return released.contains(Integer.toString(floor));
        }

        boolean release(int floor) {
            boolean added = released.add(Integer.toString(floor));
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!released.isEmpty()) {
                released.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 構える

    /** 封印盤を構える（右クリック）。構えになったら true。 */
    public static boolean arm(ServerPlayer player, int floor, String consoleId) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.Bulkhead bulkhead = def == null ? null : def.features().bulkhead();
        FloorFeatures.BulkheadConsole console = bulkhead == null ? null : bulkhead.console(consoleId);
        if (console == null) {
            return false;
        }
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        Vec3 at = Vec3.atCenterOf(def.world(console.pos()));
        if (Data.get(server).released(floor)) {
            player.displayClientMessage(Component.translatable("message.amemaru.bulkhead.already").withStyle(ChatFormatting.GREEN), true);
            return false;
        }
        long now = level.getGameTime();
        long locked = LOCKED.getOrDefault(floor, Long.MIN_VALUE);
        if (now < locked) {
            player.displayClientMessage(Component.translatable("message.amemaru.bulkhead.locked", (locked - now + 19) / 20)
                    .withStyle(ChatFormatting.RED), true);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, 0.5F);
            return false;
        }
        Map<String, Long> armed = ARMED.computeIfAbsent(floor, k -> new LinkedHashMap<>());
        // 12月1日：14階のレアのお守り「同じ日付の名札」を持つ人が構えると、構えが長く続く
        int hold = (int) Math.round(bulkhead.holdSeconds(Math.max(1, onFloor(server, def).size()))
                * (1.0 + jp.amemaru.lostconnection.equipment.GearEffects.sealHold(player) / 100.0));
        boolean was = armed.containsKey(consoleId) && armed.get(consoleId) > now;
        armed.put(consoleId, now + hold * 20L);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8F, 1.4F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.6, at.z, 16, 0.3, 0.3, 0.3, 0.05);
        int count = armedCount(floor, now);
        for (ServerPlayer p : onFloor(server, def)) {
            p.displayClientMessage(Component.translatable(was ? "message.amemaru.bulkhead.rearmed" : "message.amemaru.bulkhead.armed",
                    player.getDisplayName(), console.name(), count, bulkhead.consoles().size(), hold).withStyle(ChatFormatting.GOLD), false);
        }
        AmemaruMod.LOGGER.info("[amemaru] Bulkhead console {} on floor {} armed by {} ({}/{}, {} s)", consoleId, floor,
                player.getGameProfile().getName(), count, bulkhead.consoles().size(), hold);
        if (count >= bulkhead.consoles().size()) {
            release(server, def, List.of(player));
        } else {
            ServerLevel tower = towerOf(level);
            if (tower != null) {
                reconcile(tower, def);
            }
            syncFloor(server, def);
        }
        return true;
    }

    private static int armedCount(int floor, long now) {
        Map<String, Long> armed = ARMED.get(floor);
        if (armed == null) {
            return 0;
        }
        int n = 0;
        for (long until : armed.values()) {
            if (until > now) {
                n++;
            }
        }
        return n;
    }

    /** その封印盤が、今、構えになっているか。 */
    public static boolean armed(MinecraftServer server, int floor, String consoleId) {
        Map<String, Long> armed = ARMED.get(floor);
        ServerLevel tower = FloorDefs.towerLevel(server);
        long now = tower == null ? server.overworld().getGameTime() : tower.getGameTime();
        return armed != null && armed.getOrDefault(consoleId, Long.MIN_VALUE) > now;
    }

    /** 封印が解けた（4つがそろった）。隔壁を開け、錠を緑に。 */
    private static void release(MinecraftServer server, FloorDef def, List<ServerPlayer> by) {
        ARMED.remove(def.number());
        if (!Data.get(server).release(def.number())) {
            return;
        }
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
            for (FloorFeatures.BulkheadConsole console : bulkhead.consoles()) {
                Vec3 at = Vec3.atCenterOf(def.world(console.pos()));
                if (tower.isLoaded(BlockPos.containing(at))) {
                    tower.sendParticles(GREEN, at.x, at.y + 1.0, at.z, 20, 0.4, 0.5, 0.4, 0.0);
                    tower.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
                }
            }
        }
        List<ServerPlayer> players = onFloor(server, def);
        for (ServerPlayer p : players) {
            p.displayClientMessage(Component.translatable("message.amemaru.bulkhead.released", bulkhead.name())
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
            if (!def.pillarsDoneMessage().isEmpty()) {
                p.displayClientMessage(Component.literal(def.pillarsDoneMessage()).withStyle(ChatFormatting.GOLD), false);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Bulkhead on floor {} released ({} player(s) on the floor)", def.number(), players.size());
        if (!players.isEmpty()) {
            StoryEventManager.triggerZone(server, def.number(), "bulkhead_open", players);
        }
        syncFloor(server, def);
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    /** 構えのまま時間が切れた：警報。構えはすべて戻り、しばらく構えられない。構えていた封印盤のそばに、敵が駆けつける。 */
    private static void alarm(ServerLevel level, FloorDef def, List<String> wasArmed) {
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        ARMED.remove(def.number());
        long now = level.getGameTime();
        LOCKED.put(def.number(), now + bulkhead.lockSeconds() * 20L);
        MinecraftServer server = level.getServer();
        List<ServerPlayer> players = onFloor(server, def);
        for (ServerPlayer p : players) {
            p.displayClientMessage(Component.translatable("message.amemaru.bulkhead.alarm", bulkhead.lockSeconds())
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD), false);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.7F, 1.3F);
        }
        EntityType<?> type = bulkhead.alarmEnemy() == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(bulkhead.alarmEnemy());
        for (String id : wasArmed) {
            FloorFeatures.BulkheadConsole console = bulkhead.console(id);
            if (console == null) {
                continue;
            }
            BlockPos pos = def.world(console.pos());
            if (!level.isLoaded(pos)) {
                continue;
            }
            Vec3 at = Vec3.atCenterOf(pos);
            level.sendParticles(RED, at.x, at.y + 1.2, at.z, 40, 0.8, 0.8, 0.8, 0.0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.4F, 1.6F);
            ServerPlayer near = nearest(players, at);
            for (int k = 0; k < bulkhead.alarmCount() && type != null; k++) {
                Entity entity = type.create(level);
                if (!(entity instanceof AmemaruMob mob)) {
                    if (entity != null) {
                        entity.discard();
                    }
                    continue;
                }
                double a = level.random.nextDouble() * Math.PI * 2.0;
                mob.moveTo(at.x + Math.cos(a) * 3.0, pos.getY(), at.z + Math.sin(a) * 3.0, level.random.nextFloat() * 360.0F, 0.0F);
                if (bulkhead.alarmVariant() != null) {
                    mob.setVariant(bulkhead.alarmVariant());
                }
                mob.setHome(pos);
                mob.setTransient(true);
                level.addFreshEntity(mob);
                if (near != null) {
                    mob.addThreat(near, 2.0);
                }
                level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 1.0, mob.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Bulkhead alarm on floor {} ({} console(s) were armed)", def.number(), wasArmed.size());
        reconcile(level, def);
        syncFloor(server, def);
    }

    @Nullable
    private static ServerPlayer nearest(List<ServerPlayer> players, Vec3 at) {
        ServerPlayer best = null;
        double bestD = 32.0 * 32.0;
        for (ServerPlayer p : players) {
            double d = p.position().distanceToSqr(at);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    // ================================================================ ブロック（封印盤・錠・隔壁）

    /** 塔の世界（人が塔の外にいるとき・自動テストのときも、ブロックは塔の世界だけで変える）。なければ null。 */
    @Nullable
    private static ServerLevel towerOf(ServerLevel level) {
        return level.dimension().equals(FloorDefs.TOWER) ? level : FloorDefs.towerLevel(level.getServer());
    }

    /** 封印盤・錠・隔壁を、今のようすに合わせる（中に人がいれば、隔壁が閉じるのを待つ）。新しく開いたら true。 */
    public static boolean reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        if (bulkhead == null) {
            return false;
        }
        boolean released = Data.get(level.getServer()).released(def.number());
        long now = level.getGameTime();
        Map<String, Long> armed = ARMED.getOrDefault(def.number(), Map.of());
        for (int i = 0; i < bulkhead.consoles().size(); i++) {
            FloorFeatures.BulkheadConsole console = bulkhead.consoles().get(i);
            int mode = released ? LabBlocks.RELEASED : armed.getOrDefault(console.id(), Long.MIN_VALUE) > now ? LabBlocks.ARMED : LabBlocks.IDLE;
            BlockPos at = def.world(console.pos());
            if (level.isLoaded(at)) {
                BlockState state = level.getBlockState(at);
                if (state.getBlock() instanceof LabBlocks.Console && state.getValue(LabBlocks.MODE) != mode) {
                    level.setBlock(at, state.setValue(LabBlocks.MODE, mode), Block.UPDATE_ALL);
                }
            }
            if (i < bulkhead.locks().size()) {
                BlockPos lock = def.world(bulkhead.locks().get(i));
                if (level.isLoaded(lock)) {
                    BlockState want = (mode == LabBlocks.RELEASED ? Blocks.VERDANT_FROGLIGHT : mode == LabBlocks.ARMED ? Blocks.SHROOMLIGHT
                            : Blocks.POLISHED_BLACKSTONE).defaultBlockState();
                    if (level.getBlockState(lock).getBlock() != want.getBlock()) {
                        level.setBlock(lock, want, Block.UPDATE_ALL);
                    }
                }
            }
        }
        return setDoor(level, def, bulkhead.gate(), released) && released;
    }

    /** 隔壁を開け閉めする。変わったら true。 */
    private static boolean setDoor(ServerLevel level, FloorDef def, FloorFeatures.Door door, boolean open) {
        if (!open && anyoneIn(level, def, door)) {
            return false;
        }
        Block closed = ForgeRegistries.BLOCKS.getValue(door.block());
        BlockState want = open ? Blocks.AIR.defaultBlockState()
                : (closed == null || closed == Blocks.AIR ? Blocks.IRON_BLOCK : closed).defaultBlockState();
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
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
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 40, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.02);
            level.playSound(null, c.x, c.y, c.z, open ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 1.6F, 0.5F);
            level.playSound(null, c.x, c.y, c.z, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.6F, 0.5F);
        }
        return changed;
    }

    private static boolean anyoneIn(ServerLevel level, FloorDef def, FloorFeatures.Door door) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        AABB box = new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(0.3);
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && box.intersects(p.getBoundingBox())) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ 封印・数・管理者

    /** 封印が解け、隔壁が開いたか（封印の条件 bulkhead）。 */
    public static boolean allOpen(MinecraftServer server, FloorDef def) {
        return def.features().bulkhead() == null || Data.get(server).released(def.number());
    }

    /** [今構えている封印盤（解けていれば、すべて）, 封印盤の数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        if (bulkhead == null) {
            return new int[]{0, 0};
        }
        int all = bulkhead.consoles().size();
        if (Data.get(server).released(def.number())) {
            return new int[]{all, all};
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        long now = tower == null ? server.overworld().getGameTime() : tower.getGameTime();
        return new int[]{armedCount(def.number(), now), all};
    }

    /** 解けた封印盤の印（封印盤の並びの順のビット。物語の画面の封印の進み。解けるのは4つ同時）。 */
    public static int releasedBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        if (bulkhead == null || !Data.get(server).released(def.number())) {
            return 0;
        }
        return (1 << bulkhead.consoles().size()) - 1;
    }

    /** 管理者：封印を解いたことにする。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        if (def.features().bulkhead() == null) {
            return;
        }
        release(server, def, List.of());
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
    }

    /** 管理者：その封印盤を構えたことにする（ほかの人がいなくても、構えの秒は「4人いるとき」の秒）。 */
    public static boolean armAdmin(MinecraftServer server, FloorDef def, String consoleId) {
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        if (bulkhead == null || bulkhead.console(consoleId) == null || Data.get(server).released(def.number())) {
            return false;
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        long now = tower == null ? server.overworld().getGameTime() : tower.getGameTime();
        LOCKED.remove(def.number());
        ARMED.computeIfAbsent(def.number(), k -> new LinkedHashMap<>()).put(consoleId, now + bulkhead.holdSeconds(99) * 20L);
        if (armedCount(def.number(), now) >= bulkhead.consoles().size()) {
            release(server, def, List.of());
        } else if (tower != null) {
            reconcile(tower, def);
            syncFloor(server, def);
        }
        return true;
    }

    /** 管理者・自動テスト：その階の構えと警報の間を消す（解けた封印は、そのまま）。 */
    public static void clearArmed(MinecraftServer server, FloorDef def) {
        ARMED.remove(def.number());
        LOCKED.remove(def.number());
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
    }

    /** 自動テスト：警報のあと構えられない残りの tick（なければ0）。 */
    public static long lockedTicks(MinecraftServer server, int floor) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        long now = tower == null ? server.overworld().getGameTime() : tower.getGameTime();
        return left(LOCKED.get(floor), now);
    }

    /** 残りの tick（{@code until} がなければ0。12月1日：Long.MIN_VALUE から引くとあふれて大きな数になっていたのを直した）。 */
    private static long left(@Nullable Long until, long now) {
        return until == null ? 0L : Math.max(0L, until - now);
    }

    /** 自動テスト：構えの切れる時を早める（ticks 後に切れる）。 */
    public static void testExpireIn(int floor, String consoleId, long now, int ticks) {
        Map<String, Long> armed = ARMED.get(floor);
        if (armed != null && armed.containsKey(consoleId)) {
            armed.put(consoleId, now + ticks);
        }
    }

    /** 進行日が変わった（管理者のリセットからも）：封印は戻り、隔壁は閉じる。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        ARMED.clear();
        LOCKED.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().bulkhead() != null) {
                    reconcile(tower, def);
                    syncFloor(server, def);
                }
            }
        }
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    // ================================================================ 毎 tick（構えの時間切れ・ロストの発生地点・ブロックを合わせる）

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
    private static final Perf.Key PERF_TICK = Perf.key(BulkheadService.class);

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
        if (!ARMED.isEmpty()) {
            for (Map.Entry<Integer, Map<String, Long>> entry : new ArrayList<>(ARMED.entrySet())) {
                FloorDef def = FloorDefs.byNumber(entry.getKey());
                if (def == null || def.features().bulkhead() == null) {
                    ARMED.remove(entry.getKey());
                    continue;
                }
                List<String> expired = new ArrayList<>();
                List<String> live = new ArrayList<>();
                for (Map.Entry<String, Long> e : entry.getValue().entrySet()) {
                    (e.getValue() <= now ? expired : live).add(e.getKey());
                }
                if (!expired.isEmpty()) {
                    List<String> all = new ArrayList<>(expired);
                    all.addAll(live);
                    alarm(tower, def, all);
                } else if (now % 20 == 0) {
                    syncFloor(server, def);
                }
            }
        }
        if (now % 20 == 11) {
            tickVents(server, tower);
        }
        if (now % 100 == 0) {
            for (FloorDef def : FloorDefs.all()) {
                FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
                if (bulkhead != null && tower.isLoaded(def.world(bulkhead.gate().min()))) {
                    reconcile(tower, def);
                }
            }
        }
        if (now % 200 == 60) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().bulkhead() != null) {
                    syncFloor(server, def);
                }
            }
        }
    }

    /** ロストの発生地点：中にいる人は、決まった秒ごとに「乱れ」になる（1秒ごとに数える）。 */
    private static void tickVents(MinecraftServer server, ServerLevel tower) {
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
            if (bulkhead == null || bulkhead.vents().isEmpty()) {
                continue;
            }
            for (ServerPlayer p : onFloor(server, def)) {
                if (!inVent(def, bulkhead, p.position())) {
                    VENT.remove(p.getUUID());
                    continue;
                }
                int seconds = VENT.merge(p.getUUID(), 1, Integer::sum);
                if (seconds == 1) {
                    p.displayClientMessage(Component.translatable("message.amemaru.bulkhead.vent").withStyle(ChatFormatting.WHITE), true);
                }
                if (seconds % bulkhead.ventSeconds() == 0) {
                    LostService.inflict(p, ModEffects.LOST_DISORDER.get(), bulkhead.ventTicks());
                    tower.sendParticles(ParticleTypes.WHITE_ASH, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.6, 0.8, 0.6, 0.02);
                }
            }
        }
    }

    /** その所が、ロストの発生地点の中か。 */
    public static boolean inVent(FloorDef def, FloorFeatures.Bulkhead bulkhead, Vec3 pos) {
        Vec3 o = def.originVec();
        for (AABB box : bulkhead.vents()) {
            if (box.move(o).contains(pos)) {
                return true;
            }
        }
        return false;
    }

    // ================================================================ HUD（階にいる人へ。封印盤ごとのようす）

    /** 階にいる人へ、封印盤ごとのようすを知らせる（LabS2C）。 */
    public static void syncFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> players = onFloor(server, def);
        if (players.isEmpty()) {
            return;
        }
        CompoundTag tag = state(server, def);
        for (ServerPlayer p : players) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new LabS2C(tag));
        }
    }

    /** HUD に出すようす：階・封印盤ごとの名前と、構えの残り（tick。構えていなければ0）・解けたか・警報のあとの残り。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        tag.putInt("floor", def.number());
        if (bulkhead == null) {
            return tag;
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        long now = tower == null ? server.overworld().getGameTime() : tower.getGameTime();
        boolean released = Data.get(server).released(def.number());
        Map<String, Long> armed = ARMED.getOrDefault(def.number(), Map.of());
        ListTag list = new ListTag();
        for (FloorFeatures.BulkheadConsole console : bulkhead.consoles()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", console.id());
            one.putString("name", console.where().isEmpty() ? console.name() : console.where());
            one.putInt("left", (int) Math.min(Integer.MAX_VALUE, left(armed.get(console.id()), now)));
            list.add(one);
        }
        tag.put("consoles", list);
        tag.putString("name", bulkhead.name());
        tag.putBoolean("open", released);
        tag.putInt("locked", (int) Math.min(Integer.MAX_VALUE, left(LOCKED.get(def.number()), now)));
        tag.putInt("hold", bulkhead.holdSeconds(Math.max(1, onFloor(server, def).size())));
        return tag;
    }

    private static List<ServerPlayer> onFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isSpectator() && def.contains(p.position()) && p.level() == FloorDefs.towerLevel(server)) {
                out.add(p);
            }
        }
        return out;
    }

    /** 封印盤のブロックの所（なければ null）。自動テストと CI から。 */
    @Nullable
    public static BlockPos consolePos(FloorDef def, String consoleId) {
        FloorFeatures.Bulkhead bulkhead = def.features().bulkhead();
        FloorFeatures.BulkheadConsole console = bulkhead == null ? null : bulkhead.console(consoleId);
        return console == null ? null : def.world(console.pos());
    }
}
