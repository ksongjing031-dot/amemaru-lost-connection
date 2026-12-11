package jp.amemaru.lostconnection.tower.throne;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.party.PartyService;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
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
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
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
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 10階「忘却の玉座」の記憶の灯（11月30日。Phase 0-A 9章の10階「違うパーティのメンバー同士で「記憶の灯」に一緒に立つ（混成チーム）」）
 * 【補完】。
 *
 * <ul>
 *   <li>灯のそば（{@code radius}）に立つと、灯がともる。かかる時間は、立っている人の組み合わせで変わる：<b>違う組（パーティ）の人と
 *       一緒</b>なら {@code hold.mixed} 秒（2秒）・同じ組の人だけなら {@code hold.same} 秒（5秒）・ひとりなら {@code hold.solo} 秒
 *       （8秒）。パーティに入っていない人どうしは「違う組」に数える。ひとり確認モードの練習用の人形は「違う組の人」に数える</li>
 *   <li>{@code opens} のある灯（参道の灯・白紙の灯）：ともると箱が開き、進行日が変わるまで開いたまま（みんなの分）</li>
 *   <li>組の灯（三つの灯の広場）：ともってから {@code lit_seconds} 秒（階にひとりなら {@code solo_lit_seconds} 秒）だけ灯る。組の灯が
 *       同時にすべてともると、組の {@code opens}（忘却の大門）が開き、進行日が変わるまで開いたまま。封印の条件 {@code lamps}</li>
 *   <li>同じ決まり（{@link #mode}・{@link #holdSeconds}）を、女王の「全忘却」（玉座の間の4つの灯）も使う
 *       （{@code enemy.boss.ForgottenQueen}）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class MemoryLampService {
    /** 灯のそばに立っている人の組み合わせ。 */
    public enum Mode { NONE, SOLO, SAME, MIXED }

    /** 灯の組の名前（玉座の間の4つの灯。女王が使う）。 */
    public static final String ARENA = "arena";
    private static final int STEP = 5;
    /** ともしかけの進み（「階:灯」→ tick）。 */
    private static final Map<String, Integer> PROGRESS = new HashMap<>();
    /** 組の灯が消える時刻（「階:灯」→ ゲーム時刻）。 */
    private static final Map<String, Long> LIT_UNTIL = new HashMap<>();

    private MemoryLampService() {
    }

    // ================================================================ 保存（みんなの分。進行日が変わるまで）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_memory_lamps";
        private final Set<String> lit = new LinkedHashSet<>();
        private final Set<String> groups = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            for (Tag t : tag.getList("lit", Tag.TAG_STRING)) {
                data.lit.add(t.getAsString());
            }
            for (Tag t : tag.getList("groups", Tag.TAG_STRING)) {
                data.groups.add(t.getAsString());
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag a = new ListTag();
            lit.forEach(k -> a.add(StringTag.valueOf(k)));
            tag.put("lit", a);
            ListTag b = new ListTag();
            groups.forEach(k -> b.add(StringTag.valueOf(k)));
            tag.put("groups", b);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean lit(int floor, String lamp) {
            return lit.contains(floor + ":" + lamp);
        }

        boolean light(int floor, String lamp) {
            boolean added = lit.add(floor + ":" + lamp);
            if (added) {
                setDirty();
            }
            return added;
        }

        public boolean groupOpen(int floor, String group) {
            return groups.contains(floor + ":" + group);
        }

        boolean openGroup(int floor, String group) {
            boolean added = groups.add(floor + ":" + group);
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!lit.isEmpty() || !groups.isEmpty()) {
                lit.clear();
                groups.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 決まり（女王の「全忘却」も使う）

    /**
     * 灯のそばの人の組み合わせ。{@code standIns}：ひとり確認モードの練習用の人形の数（違う組の人に数える）。
     */
    public static Mode mode(List<ServerPlayer> near, int standIns) {
        if (near.isEmpty()) {
            return Mode.NONE;
        }
        if (standIns > 0) {
            return Mode.MIXED;
        }
        if (near.size() == 1) {
            return Mode.SOLO;
        }
        for (int i = 0; i < near.size(); i++) {
            for (int j = i + 1; j < near.size(); j++) {
                if (!PartyService.sameParty(near.get(i), near.get(j))) {
                    return Mode.MIXED;
                }
            }
        }
        return Mode.SAME;
    }

    /** その組み合わせで、灯がともるまでの秒（NONE なら無限）。 */
    public static double holdSeconds(FloorFeatures.LampHold hold, Mode mode) {
        return switch (mode) {
            case MIXED -> hold.mixed();
            case SAME -> hold.same();
            case SOLO -> hold.solo();
            default -> Double.POSITIVE_INFINITY;
        };
    }

    /** 灯のそば（水平に {@code radius}・高さの差3まで）にいる、動ける人。 */
    public static List<ServerPlayer> near(ServerLevel level, Vec3 at, double radius, @Nullable List<ServerPlayer> among) {
        List<ServerPlayer> list = new ArrayList<>();
        Iterable<ServerPlayer> pool = among != null ? among : level.players();
        for (ServerPlayer player : pool) {
            if (player.level() != level || !player.isAlive() || player.isSpectator() || DownHandler.isDown(player)) {
                continue;
            }
            double dx = player.getX() - at.x;
            double dz = player.getZ() - at.z;
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - at.y) < 3.0) {
                list.add(player);
            }
        }
        return list;
    }

    @Nullable
    private static FloorFeatures.MemoryLamps lamps(@Nullable FloorDef def) {
        return def == null ? null : def.features().memoryLamps();
    }

    // ================================================================ 数える（封印の条件 lamps）

    /** 開いた灯の組の数と、ぜんぶの数。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.MemoryLamps lamps = lamps(def);
        if (lamps == null) {
            return new int[]{0, 0};
        }
        Data data = Data.get(server);
        int done = 0;
        for (FloorFeatures.LampGroup group : lamps.groups()) {
            done += data.groupOpen(def.number(), group.id()) ? 1 : 0;
        }
        return new int[]{done, lamps.groups().size()};
    }

    /** 開いた灯の組の印（組の順に1ビットずつ。封印の進みの表示）。 */
    public static int groupBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.MemoryLamps lamps = lamps(def);
        if (lamps == null) {
            return 0;
        }
        Data data = Data.get(server);
        int bits = 0;
        for (int k = 0; k < lamps.groups().size(); k++) {
            if (data.groupOpen(def.number(), lamps.groups().get(k).id())) {
                bits |= 1 << k;
            }
        }
        return bits;
    }

    public static boolean allOpen(MinecraftServer server, FloorDef def) {
        int[] c = count(server, def);
        return c[1] > 0 && c[0] == c[1];
    }

    /** その灯が、いまともっているか（扉の灯はその日のうち・組の灯は消えるまで。組が開いていれば、組の灯はともったまま）。 */
    public static boolean litNow(MinecraftServer server, FloorDef def, FloorFeatures.MemoryLamp lamp, long now) {
        Data data = Data.get(server);
        if (!lamp.group().isEmpty()) {
            return data.groupOpen(def.number(), lamp.group()) || LIT_UNTIL.getOrDefault(key(def, lamp), 0L) > now;
        }
        return data.lit(def.number(), lamp.id());
    }

    private static String key(FloorDef def, FloorFeatures.MemoryLamp lamp) {
        return def.number() + ":" + lamp.id();
    }

    // ================================================================ 灯のそばに立つ

    /**
     * 灯のそばに立っている人で、灯を進める（{@link #STEP} tick ごと。自動テストからも呼ぶ。{@code among} は数える人。null なら
     * 世界のプレイヤー）。ともったら true。
     */
    public static boolean hold(ServerLevel level, FloorDef def, FloorFeatures.MemoryLamp lamp, @Nullable List<ServerPlayer> among, int ticks) {
        MinecraftServer server = level.getServer();
        FloorFeatures.MemoryLamps lamps = lamps(def);
        if (lamps == null) {
            return false;
        }
        long now = level.getGameTime();
        String key = key(def, lamp);
        if (litNow(server, def, lamp, now)) {
            PROGRESS.remove(key);
            return false;
        }
        Vec3 at = def.world(Vec3.atBottomCenterOf(lamp.pos()));
        List<ServerPlayer> near = near(level, at, lamp.radius(), among);
        Mode mode = mode(near, SoloTest.standIns(level, at, lamp.radius(), 3.0));
        if (mode == Mode.NONE) {
            PROGRESS.remove(key);
            return false;
        }
        double seconds = holdSeconds(lamps.hold(), mode);
        int need = Math.max(1, (int) Math.round(seconds * 20.0));
        int done = PROGRESS.getOrDefault(key, 0) + ticks;
        PROGRESS.put(key, done);
        // 灯へ白い光が集まる（違う組の人と一緒なら、光が多い）
        int specks = mode == Mode.MIXED ? 6 : mode == Mode.SAME ? 3 : 2;
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y + 1.2, at.z, specks, 1.2, 0.6, 1.2, 0.6);
        if (done % 20 < ticks) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F,
                    0.6F + 0.8F * Math.min(1.0F, done / (float) need));
        }
        int filled = Math.min(5, done * 5 / need);
        Component bar = Component.literal("■".repeat(filled) + "□".repeat(5 - filled));
        Component how = Component.translatable("message.amemaru.lamp.mode." + mode.name().toLowerCase(java.util.Locale.ROOT),
                formatSeconds(seconds));
        for (ServerPlayer player : near) {
            player.displayClientMessage(Component.translatable("message.amemaru.lamp.holding", lamp.name(), bar, how)
                    .withStyle(ChatFormatting.AQUA), true);
        }
        if (done < need) {
            return false;
        }
        PROGRESS.remove(key);
        light(level, def, lamps, lamp, near, mode);
        return true;
    }

    private static String formatSeconds(double seconds) {
        return Math.abs(seconds - Math.rint(seconds)) < 1.0E-6 ? String.valueOf((int) Math.rint(seconds))
                : String.format(java.util.Locale.ROOT, "%.1f", seconds);
    }

    /** 灯がともった（管理者・自動テストからも。{@code by} は空でよい）。 */
    public static void light(ServerLevel level, FloorDef def, FloorFeatures.MemoryLamps lamps, FloorFeatures.MemoryLamp lamp,
                             List<ServerPlayer> by, Mode mode) {
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        Data data = Data.get(server);
        BlockPos at = def.world(lamp.pos());
        level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.6F, 1.2F);
        level.playSound(null, at, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 0.8F, 1.5F);
        level.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1.2, at.getZ() + 0.5, 40, 0.6, 1.0, 0.6, 0.06);
        if (mode == Mode.MIXED) {
            // 違う組の人と一緒にともした：ふたりの記憶が、灯をともす（Phase 0-A の混成チーム）
            for (ServerPlayer player : by) {
                ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, "",
                        Component.translatable("message.amemaru.lamp.mixed_line").getString(), 70));
            }
        }
        if (lamp.group().isEmpty()) {
            if (!data.light(def.number(), lamp.id())) {
                return;
            }
            setLit(level, at, true);
            if (lamp.opens() != null) {
                fill(level, def, lamp.opens(), Blocks.AIR.defaultBlockState());
            }
            for (ServerPlayer player : playersOn(level, def)) {
                player.displayClientMessage(Component.translatable(lamp.opens() != null ? "message.amemaru.lamp.door" : "message.amemaru.lamp.lit",
                        lamp.name()).withStyle(ChatFormatting.AQUA), false);
            }
            AmemaruMod.LOGGER.info("[amemaru] Memory lamp {} on floor {} lit ({})", lamp.id(), def.number(), mode);
            return;
        }
        FloorFeatures.LampGroup group = lamps.group(lamp.group());
        if (group == null) {
            return;
        }
        boolean alone = SoloTest.on() || SoloTest.aloneOnFloor(server, def.number());
        int seconds = alone ? Math.max(group.litSeconds(), group.soloLitSeconds()) : group.litSeconds();
        LIT_UNTIL.put(key(def, lamp), now + seconds * 20L);
        setLit(level, at, true);
        List<FloorFeatures.MemoryLamp> members = lamps.lampsOf(group.id());
        int on = 0;
        for (FloorFeatures.MemoryLamp member : members) {
            on += litNow(server, def, member, now) ? 1 : 0;
        }
        if (on >= members.size()) {
            openGroup(level, def, lamps, group);
            return;
        }
        for (ServerPlayer player : playersOn(level, def)) {
            player.displayClientMessage(Component.translatable("message.amemaru.lamp.group_lit", lamp.name(), group.name(), on, members.size(),
                    seconds).withStyle(ChatFormatting.AQUA), false);
        }
    }

    /** 組の灯がすべてともった：組の扉が開く（その日のうち）。管理者・自動テストからも。 */
    public static void openGroup(ServerLevel level, FloorDef def, FloorFeatures.MemoryLamps lamps, FloorFeatures.LampGroup group) {
        MinecraftServer server = level.getServer();
        if (!Data.get(server).openGroup(def.number(), group.id())) {
            return;
        }
        for (FloorFeatures.MemoryLamp member : lamps.lampsOf(group.id())) {
            setLit(level, def.world(member.pos()), true);
            LIT_UNTIL.remove(key(def, member));
        }
        if (group.opens() != null) {
            fill(level, def, group.opens(), Blocks.AIR.defaultBlockState());
            BlockPos min = def.world(group.opens().min());
            level.playSound(null, min, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.6F);
        }
        boolean all = allOpen(server, def);
        for (ServerPlayer player : playersOn(level, def)) {
            ModNetwork.sendTo(player, new AnnouncementS2C(AnnouncementS2C.Kind.STORY,
                    Component.translatable("message.amemaru.lamp.group_open", group.name()).getString()));
            if (all) {
                player.sendSystemMessage(Component.translatable("message.amemaru.lamp.all_open").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Memory lamp group {} on floor {} opened (all={})", group.id(), def.number(), all);
        resyncStory(server);
    }

    // ================================================================ 右クリック（灯の名前と、ともし方）

    /** 記憶の灯を右クリックした。 */
    public static void inspect(ServerPlayer player, int floor, int index, String group, BlockPos pos) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.MemoryLamps lamps = lamps(def);
        if (def == null || lamps == null) {
            return;
        }
        if (ARENA.equals(group)) {
            ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT,
                    Component.translatable("message.amemaru.lamp.arena_title").getString(),
                    Component.translatable("message.amemaru.lamp.arena_text", formatSeconds(lamps.hold().mixed()),
                            formatSeconds(lamps.hold().same()), formatSeconds(lamps.hold().solo())).getString(), 200));
            return;
        }
        if (index < 0 || index >= lamps.lamps().size()) {
            return;
        }
        FloorFeatures.MemoryLamp lamp = lamps.lamps().get(index);
        boolean on = litNow(player.server, def, lamp, player.level().getGameTime());
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.ANCIENT, lamp.name(),
                Component.translatable(on ? "message.amemaru.lamp.inspect_lit" : "message.amemaru.lamp.inspect",
                        formatSeconds(lamps.hold().mixed()), formatSeconds(lamps.hold().same()), formatSeconds(lamps.hold().solo())).getString(),
                160));
        player.serverLevel().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
    }

    // ================================================================ 管理者

    /** すべての灯をともし、組を開く（管理者・自動テスト）。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        ServerLevel tower = FloorDefs.towerLevel(server);
        FloorFeatures.MemoryLamps lamps = lamps(def);
        if (tower == null || lamps == null) {
            return;
        }
        for (FloorFeatures.MemoryLamp lamp : lamps.lamps()) {
            if (lamp.group().isEmpty() && !Data.get(server).lit(def.number(), lamp.id())) {
                light(tower, def, lamps, lamp, List.of(), Mode.SOLO);
            }
        }
        for (FloorFeatures.LampGroup group : lamps.groups()) {
            openGroup(tower, def, lamps, group);
        }
    }

    /** 進行日が変わった（管理者のリセットからも）：灯は消え、扉は閉じる（中に人がいれば、出るまで待つ）。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        PROGRESS.clear();
        LIT_UNTIL.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (FloorDef def : FloorDefs.all()) {
                if (lamps(def) != null) {
                    reconcile(tower, def);
                }
            }
        }
        resyncStory(server);
    }

    // ================================================================ 見えているもの

    /** 灯と扉を、保存の状態に合わせる（読み込まれている所だけ）。 */
    public static void reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.MemoryLamps lamps = lamps(def);
        if (lamps == null) {
            return;
        }
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        Data data = Data.get(server);
        for (FloorFeatures.MemoryLamp lamp : lamps.lamps()) {
            boolean on = litNow(server, def, lamp, now);
            setLit(level, def.world(lamp.pos()), on);
            if (lamp.opens() != null) {
                boolean open = data.lit(def.number(), lamp.id());
                if (open || !anyoneIn(level, def, lamp.opens())) {
                    fill(level, def, lamp.opens(), open ? Blocks.AIR.defaultBlockState() : stateOf(lamp.opens(), Blocks.BLUE_ICE));
                }
            }
        }
        for (FloorFeatures.LampGroup group : lamps.groups()) {
            if (group.opens() == null) {
                continue;
            }
            boolean open = data.groupOpen(def.number(), group.id());
            if (open || !anyoneIn(level, def, group.opens())) {
                fill(level, def, group.opens(), open ? Blocks.AIR.defaultBlockState() : stateOf(group.opens(), Blocks.PACKED_ICE));
            }
        }
    }

    /** 灯のブロックの見た目（ともる・消える）。 */
    public static void setLit(ServerLevel level, BlockPos pos, boolean lit) {
        if (!level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ThroneBlocks.MemoryLamp && state.getValue(ThroneBlocks.LIT) != lit) {
            level.setBlock(pos, state.setValue(ThroneBlocks.LIT, lit), 3);
        }
    }

    private static BlockState stateOf(FloorFeatures.Door door, Block fallback) {
        Block block = ForgeRegistries.BLOCKS.getValue(door.block());
        return (block == null || block == Blocks.AIR ? fallback : block).defaultBlockState();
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

    /** 箱の中を、そのブロックにする（変わる所だけ）。 */
    static void fill(ServerLevel level, FloorDef def, FloorFeatures.Door door, BlockState want) {
        BlockPos min = def.world(door.min());
        BlockPos max = def.world(door.max());
        boolean changed = false;
        for (BlockPos at : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(at)) {
                continue;
            }
            BlockState now = level.getBlockState(at);
            if (now.getBlock() == want.getBlock()) {
                continue;
            }
            level.setBlock(at.immutable(), want, 3);
            changed = true;
        }
        if (changed && level.isLoaded(min)) {
            Vec3 c = new Vec3((min.getX() + max.getX()) / 2.0 + 0.5, (min.getY() + max.getY()) / 2.0 + 0.5, (min.getZ() + max.getZ()) / 2.0 + 0.5);
            level.sendParticles(want.isAir() ? ParticleTypes.SNOWFLAKE : ParticleTypes.CLOUD, c.x, c.y, c.z, 60,
                    Math.max(0.6, (max.getX() - min.getX()) / 2.0), Math.max(0.6, (max.getY() - min.getY()) / 2.0),
                    Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.05);
            level.playSound(null, c.x, c.y, c.z, want.isAir() ? SoundEvents.GLASS_BREAK : SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1.6F, 0.6F);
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
    private static final Perf.Key PERF_TICK = Perf.key(MemoryLampService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = event.getServer();
        int tick = server.getTickCount();
        if (tick % STEP != 2) {
            return;
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower == null) {
            return;
        }
        long now = tower.getGameTime();
        for (FloorDef def : FloorDefs.all()) {
            FloorFeatures.MemoryLamps lamps = lamps(def);
            if (lamps == null) {
                continue;
            }
            List<ServerPlayer> here = playersOn(tower, def);
            if (here.isEmpty()) {
                continue;
            }
            for (FloorFeatures.MemoryLamp lamp : lamps.lamps()) {
                String key = key(def, lamp);
                Long until = LIT_UNTIL.get(key);
                if (until != null && until <= now && !Data.get(server).groupOpen(def.number(), lamp.group())) {
                    // 組の灯が、ほかの灯がそろう前に消えた
                    LIT_UNTIL.remove(key);
                    setLit(tower, def.world(lamp.pos()), false);
                    for (ServerPlayer player : here) {
                        player.displayClientMessage(Component.translatable("message.amemaru.lamp.group_fade", lamp.name())
                                .withStyle(ChatFormatting.GRAY), false);
                    }
                }
                hold(tower, def, lamp, here, STEP);
            }
            if (tick % 40 == 2) {
                reconcile(tower, def);
            }
        }
    }

    static List<ServerPlayer> playersOn(ServerLevel level, FloorDef def) {
        List<ServerPlayer> list = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            FloorDef here = FloorDefs.floorAt(level, p.position());
            if (here != null && here.number() == def.number()) {
                list.add(p);
            }
        }
        return list;
    }

    private static void resyncStory(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerData data = PlayerDataCapability.get(player).orElse(null);
            if (data != null) {
                data.markDirty(PlayerData.SYNC_STORY);
            }
        }
    }

    /** 自動テスト：ともしかけの進みを消す。 */
    public static void resetProgress() {
        PROGRESS.clear();
        LIT_UNTIL.clear();
    }
}
