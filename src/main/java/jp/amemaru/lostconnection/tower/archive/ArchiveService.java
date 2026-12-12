package jp.amemaru.lostconnection.tower.archive;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.ArchiveS2C;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.TowerService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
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
 * 13階「崩壊した研究都市」の記録の再構成（12月1日。Phase 0-A 9章の13階「記録の再構成。都市中に散った記録の欠片を、パーティで手分けして
 * 集める」）【補完】。
 *
 * <ul>
 *   <li>記録の欠片（{@link ArchiveBlocks.Fragment}）を右クリックすると拾える（みんなで同じ。その日のうち）。拾った欠片は光が消え、
 *       階にいる人みんなに「「…」の欠片（2/4）」と知らせる。欠片がそろうと「中央広場の再構成台へ」</li>
 *   <li>再構成台（{@link ArchiveBlocks.Terminal}）を右クリックすると、欠片がそろった記録をすべて再構成する。まわりの人に記録の文が流れ
 *       （同じ階・同じ名前の古代記録が記録帳に残る）、物語の場所「archive_&lt;印&gt;」のできごとが流れる。門は、{@code needs} の記録が
 *       すべて再構成されると開く（記録庫の大扉）</li>
 *   <li>進行日が変わると、欠片は元の所に戻り（光る）、門は閉じる（ほかの階の仕掛けと同じ）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class ArchiveService {
    /** 再構成した記録の文を見せる、再構成台からの距離（ブロック）。 */
    public static final double READ_RANGE = 24.0;
    /**
     * 記録の物語の場面を待っている人（ほかの場面を見ている間に再構成された記録。その場面が終わってから流す。12月1日：中央広場の場面を
     * 見ている間に台を使うと、記録の場面〈読んだ印のフラグ〉が流れないままになるため）。人 → [階, 場所]。
     */
    private static final Map<UUID, List<Object[]>> PENDING_SCENES = new HashMap<>();

    private ArchiveService() {
    }

    // ================================================================ 保存（その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_archive";
        private final Set<String> fragments = new LinkedHashSet<>();
        private final Set<String> rebuilt = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            data.fragments.addAll(tag.getCompound("fragments").getAllKeys());
            data.rebuilt.addAll(tag.getCompound("rebuilt").getAllKeys());
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag f = new CompoundTag();
            for (String key : fragments) {
                f.putBoolean(key, true);
            }
            tag.put("fragments", f);
            CompoundTag r = new CompoundTag();
            for (String key : rebuilt) {
                r.putBoolean(key, true);
            }
            tag.put("rebuilt", r);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean collected(int floor, String record, int index) {
            return fragments.contains(floor + ":" + record + ":" + index);
        }

        boolean collect(int floor, String record, int index) {
            boolean added = fragments.add(floor + ":" + record + ":" + index);
            if (added) {
                setDirty();
            }
            return added;
        }

        public boolean rebuilt(int floor, String record) {
            return rebuilt.contains(floor + ":" + record);
        }

        boolean rebuild(int floor, String record) {
            boolean added = rebuilt.add(floor + ":" + record);
            if (added) {
                setDirty();
            }
            return added;
        }

        public void clear() {
            if (!fragments.isEmpty() || !rebuilt.isEmpty()) {
                fragments.clear();
                rebuilt.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 欠片を拾う

    /** 欠片を拾う（右クリック）。新しく拾えたら true。 */
    public static boolean collect(ServerPlayer player, int floor, String recordId, int index) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.Archive archive = def == null ? null : def.features().archive();
        FloorFeatures.ArchiveRecord record = archive == null ? null : archive.record(recordId);
        if (record == null || index < 0 || index >= record.fragments().size()) {
            return false;
        }
        MinecraftServer server = player.server;
        Data data = Data.get(server);
        if (data.rebuilt(floor, recordId) || !data.collect(floor, recordId, index)) {
            player.displayClientMessage(Component.translatable("message.amemaru.archive.taken", record.name(), index + 1)
                    .withStyle(ChatFormatting.GRAY), true);
            // 12月5日：光ったまま残っていた欠片（読みこまれていなかった所）なら、ここで光を消す
            ServerLevel here = towerOf(player.serverLevel());
            if (here != null) {
                reconcile(here, def);
            }
            return false;
        }
        ServerLevel level = player.serverLevel();
        Vec3 at = Vec3.atCenterOf(def.world(record.fragments().get(index)));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1.0F, 1.3F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.5F, 1.8F);
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.3, at.z, 14, 0.3, 0.4, 0.3, 0.03);
        int have = collectedCount(data, floor, record);
        int all = record.fragments().size();
        for (ServerPlayer p : onFloor(server, def)) {
            p.displayClientMessage(Component.translatable("message.amemaru.archive.fragment", player.getDisplayName(), record.name(), index + 1,
                    have, all)
                    .withStyle(style -> style.withColor(record.color())), false);
            if (have >= all) {
                p.displayClientMessage(Component.translatable("message.amemaru.archive.complete", record.name())
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Archive fragment {}#{} on floor {} by {} ({}/{})", recordId, index, floor,
                player.getGameProfile().getName(), have, all);
        ServerLevel tower = towerOf(level);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
        return true;
    }

    /** 拾った欠片の番号（1つ目が bit 0）。HUD の点を、拾った欠片の所だけ光らせる（12月5日）。 */
    static int gotBits(Data data, int floor, FloorFeatures.ArchiveRecord record) {
        int bits = 0;
        for (int i = 0; i < record.fragments().size() && i < 31; i++) {
            if (data.collected(floor, record.id(), i)) {
                bits |= 1 << i;
            }
        }
        return bits;
    }

    /** 拾った欠片の番号（自動テストから）。 */
    public static int gotBits(MinecraftServer server, FloorDef def, String recordId) {
        FloorFeatures.Archive archive = def.features().archive();
        FloorFeatures.ArchiveRecord record = archive == null ? null : archive.record(recordId);
        return record == null ? 0 : gotBits(Data.get(server), def.number(), record);
    }

    private static int collectedCount(Data data, int floor, FloorFeatures.ArchiveRecord record) {
        int n = 0;
        for (int i = 0; i < record.fragments().size(); i++) {
            if (data.collected(floor, record.id(), i)) {
                n++;
            }
        }
        return n;
    }

    /** その記録の欠片がそろったか。 */
    public static boolean complete(MinecraftServer server, int floor, FloorFeatures.ArchiveRecord record) {
        return collectedCount(Data.get(server), floor, record) >= record.fragments().size();
    }

    // ================================================================ 再構成台

    /** 再構成台を使う（右クリック）。欠片がそろった記録を、すべて再構成する。再構成した数を返す。 */
    public static int useTerminal(ServerPlayer player, int floor) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.Archive archive = def == null ? null : def.features().archive();
        if (archive == null) {
            return 0;
        }
        MinecraftServer server = player.server;
        Data data = Data.get(server);
        List<FloorFeatures.ArchiveRecord> ready = new ArrayList<>();
        for (FloorFeatures.ArchiveRecord record : archive.records()) {
            if (!data.rebuilt(floor, record.id()) && collectedCount(data, floor, record) >= record.fragments().size()) {
                ready.add(record);
            }
        }
        if (ready.isEmpty()) {
            // 今日もう再構成された記録で、この人がまだ読んでいないもの（あとから台へ来た人）は、台がもう一度見せる
            for (FloorFeatures.ArchiveRecord record : archive.records()) {
                if (data.rebuilt(floor, record.id()) && !record.text().isEmpty() && !hasRead(player, def, record)) {
                    show(server, def, record, List.of(player));
                    return 0;
                }
            }
            // まだ再構成できる記録がない：それぞれの欠片の数を知らせる
            Component status = Component.empty();
            boolean first = true;
            for (FloorFeatures.ArchiveRecord record : archive.records()) {
                if (!first) {
                    status = status.copy().append(Component.literal("・"));
                }
                first = false;
                Component one = data.rebuilt(floor, record.id())
                        ? Component.translatable("message.amemaru.archive.status_done", record.name())
                        : Component.translatable("message.amemaru.archive.status", record.name(), collectedCount(data, floor, record),
                        record.fragments().size());
                status = status.copy().append(one.copy().withStyle(style -> style.withColor(record.color())));
            }
            player.displayClientMessage(Component.translatable("message.amemaru.archive.none", status).withStyle(ChatFormatting.GRAY), false);
            player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.6F, 0.6F);
            return 0;
        }
        ServerLevel level = player.serverLevel();
        Vec3 t = Vec3.atCenterOf(def.world(archive.terminal()));
        List<ServerPlayer> readers = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.position().distanceTo(t) <= READ_RANGE) {
                readers.add(p);
            }
        }
        if (!readers.contains(player)) {
            readers.add(player);
        }
        for (FloorFeatures.ArchiveRecord record : ready) {
            rebuild(server, level, def, record, readers);
        }
        ServerLevel tower = towerOf(level);
        boolean opened = tower != null && reconcile(tower, def);
        if (opened) {
            for (ServerPlayer p : onFloor(server, def)) {
                if (!def.pillarsDoneMessage().isEmpty()) {
                    p.displayClientMessage(Component.literal(def.pillarsDoneMessage()).withStyle(ChatFormatting.GOLD), false);
                }
            }
        }
        syncFloor(server, def);
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
        return ready.size();
    }

    private static void rebuild(MinecraftServer server, ServerLevel level, FloorDef def, FloorFeatures.ArchiveRecord record,
                                List<ServerPlayer> readers) {
        if (!Data.get(server).rebuild(def.number(), record.id())) {
            return;
        }
        Vec3 t = Vec3.atCenterOf(def.world(def.features().archive().terminal()));
        level.playSound(null, t.x, t.y, t.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.4F);
        level.playSound(null, t.x, t.y, t.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, t.x, t.y + 1.2, t.z, 40, 0.5, 0.8, 0.5, 0.05);
        level.sendParticles(ParticleTypes.ENCHANT, t.x, t.y + 1.6, t.z, 60, 0.8, 1.0, 0.8, 0.4);
        for (ServerPlayer p : onFloor(server, def)) {
            p.displayClientMessage(Component.translatable("message.amemaru.archive.rebuilt", record.name())
                    .withStyle(style -> style.withColor(record.color()).withBold(true)), false);
        }
        AmemaruMod.LOGGER.info("[amemaru] Archive record {} on floor {} rebuilt ({} reader(s))", record.id(), def.number(), readers.size());
        show(server, def, record, readers);
    }

    /**
     * 再構成した記録を見せる：記録の文（古代文字が、大結晶の仲立ちで読める字に変わる。同じ階・同じ題の古代記録が記録帳に残る）と、
     * 記録の物語（物語の場所 {@code archive_<story>}）。
     */
    private static void show(MinecraftServer server, FloorDef def, FloorFeatures.ArchiveRecord record, List<ServerPlayer> readers) {
        if (!record.text().isEmpty()) {
            FloorDef.Tablet tablet = new FloorDef.Tablet(def.features().archive().terminal(), record.title(), record.text());
            for (ServerPlayer p : readers) {
                TowerService.showTablet(p, def, tablet);
            }
        }
        if (!record.story().isEmpty()) {
            String zone = "archive_" + record.story();
            for (ServerPlayer p : readers) {
                if (StoryEventManager.isPlaying(p)) {
                    PENDING_SCENES.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(new Object[]{def.number(), zone});
                } else {
                    StoryEventManager.triggerZone(server, def.number(), zone, List.of(p));
                }
            }
        }
    }

    /** ほかの場面が終わった人に、待っていた記録の場面を1つずつ流す（20 tick ごと）。 */
    private static void playPendingScenes(MinecraftServer server) {
        if (PENDING_SCENES.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, List<Object[]>> entry : new ArrayList<>(PENDING_SCENES.entrySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || entry.getValue().isEmpty()) {
                PENDING_SCENES.remove(entry.getKey());
                continue;
            }
            if (StoryEventManager.isPlaying(player)) {
                continue;
            }
            Object[] next = entry.getValue().remove(0);
            StoryEventManager.triggerZone(server, (Integer) next[0], (String) next[1], List.of(player));
            if (entry.getValue().isEmpty()) {
                PENDING_SCENES.remove(entry.getKey());
            }
        }
    }

    /** 自動テスト：記録の場面を待っている数（その人）。 */
    public static int pendingScenes(ServerPlayer player) {
        List<Object[]> list = PENDING_SCENES.get(player.getUUID());
        return list == null ? 0 : list.size();
    }

    /** その人が、この記録（同じ階・同じ題の古代記録）を記録帳に持っているか。記録帳に載らない記録は、読んだとみなす。 */
    public static boolean hasRead(ServerPlayer player, FloorDef def, FloorFeatures.ArchiveRecord record) {
        jp.amemaru.lostconnection.player.PlayerData data =
                jp.amemaru.lostconnection.player.PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return true;
        }
        for (jp.amemaru.lostconnection.guild.RecordDef r : jp.amemaru.lostconnection.guild.RecordDefs.sorted()) {
            if (r.floor() == def.number() && r.title().equals(record.title())) {
                return data.getGuild().records().containsKey(r.id());
            }
        }
        return true;
    }

    // ================================================================ 欠片の光と門

    /** 塔の世界（人が塔の外にいるとき・自動テストのときも、ブロックは塔の世界だけで変える）。なければ null。 */
    @Nullable
    private static ServerLevel towerOf(ServerLevel level) {
        return level.dimension().equals(FloorDefs.TOWER) ? level : FloorDefs.towerLevel(level.getServer());
    }

    /** 欠片の光と門を、保存の状態に合わせる（中に人がいれば、閉じるのを待つ）。新しく開いた門があれば true。 */
    public static boolean reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Archive archive = def.features().archive();
        if (archive == null) {
            return false;
        }
        Data data = Data.get(level.getServer());
        for (FloorFeatures.ArchiveRecord record : archive.records()) {
            boolean rebuilt = data.rebuilt(def.number(), record.id());
            for (int i = 0; i < record.fragments().size(); i++) {
                BlockPos at = def.world(record.fragments().get(i));
                if (!level.isLoaded(at)) {
                    continue;
                }
                BlockState state = level.getBlockState(at);
                if (state.getBlock() instanceof ArchiveBlocks.Fragment && state.hasProperty(ArchiveBlocks.LIT)) {
                    boolean lit = !rebuilt && !data.collected(def.number(), record.id(), i);
                    if (state.getValue(ArchiveBlocks.LIT) != lit) {
                        level.setBlock(at, state.setValue(ArchiveBlocks.LIT, lit), Block.UPDATE_ALL);
                    }
                }
            }
        }
        boolean opened = false;
        for (FloorFeatures.ArchiveGate gate : archive.gates()) {
            boolean open = gateOpen(data, def.number(), gate);
            opened |= setDoor(level, def, gate.door(), open) && open;
        }
        return opened;
    }

    private static boolean gateOpen(Data data, int floor, FloorFeatures.ArchiveGate gate) {
        for (String need : gate.needs()) {
            if (!data.rebuilt(floor, need)) {
                return false;
            }
        }
        return true;
    }

    /** 戸を開け閉めする。変わったら true。 */
    private static boolean setDoor(ServerLevel level, FloorDef def, FloorFeatures.Door door, boolean open) {
        if (!open && anyoneIn(level, def, door)) {
            return false;
        }
        Block closed = ForgeRegistries.BLOCKS.getValue(door.block());
        BlockState want = open ? Blocks.AIR.defaultBlockState()
                : (closed == null || closed == Blocks.AIR ? Blocks.IRON_BARS : closed).defaultBlockState();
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
            level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 40, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.02);
            level.playSound(null, c.x, c.y, c.z, open ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1.6F,
                    0.7F);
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

    /** 門がすべて開いたか（封印の条件 archive）。 */
    public static boolean allOpen(MinecraftServer server, FloorDef def) {
        FloorFeatures.Archive archive = def.features().archive();
        if (archive == null) {
            return true;
        }
        Data data = Data.get(server);
        for (FloorFeatures.ArchiveGate gate : archive.gates()) {
            if (!gateOpen(data, def.number(), gate)) {
                return false;
            }
        }
        return true;
    }

    /** [再構成した記録, 記録の数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Archive archive = def.features().archive();
        if (archive == null) {
            return new int[]{0, 0};
        }
        Data data = Data.get(server);
        int done = 0;
        for (FloorFeatures.ArchiveRecord record : archive.records()) {
            if (data.rebuilt(def.number(), record.id())) {
                done++;
            }
        }
        return new int[]{done, archive.records().size()};
    }

    /** 再構成した記録の印（記録の並びの順のビット。物語の画面の封印の進み）。 */
    public static int rebuiltBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.Archive archive = def.features().archive();
        if (archive == null) {
            return 0;
        }
        Data data = Data.get(server);
        int bits = 0;
        for (int i = 0; i < archive.records().size(); i++) {
            if (data.rebuilt(def.number(), archive.records().get(i).id())) {
                bits |= 1 << i;
            }
        }
        return bits;
    }

    /** その記録を再構成したか。 */
    public static boolean rebuilt(MinecraftServer server, int floor, String record) {
        return Data.get(server).rebuilt(floor, record);
    }

    /** その欠片を拾ったか。 */
    public static boolean collected(MinecraftServer server, int floor, String record, int index) {
        return Data.get(server).collected(floor, record, index);
    }

    /** 管理者：すべての欠片を拾い、すべての記録を再構成したことにする（記録の文は流さない）。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        FloorFeatures.Archive archive = def.features().archive();
        if (archive == null) {
            return;
        }
        Data data = Data.get(server);
        for (FloorFeatures.ArchiveRecord record : archive.records()) {
            for (int i = 0; i < record.fragments().size(); i++) {
                data.collect(def.number(), record.id(), i);
            }
            data.rebuild(def.number(), record.id());
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    /** 管理者：その記録の欠片をすべて拾ったことにする（再構成は、再構成台で）。 */
    public static boolean gather(MinecraftServer server, FloorDef def, String recordId) {
        FloorFeatures.Archive archive = def.features().archive();
        FloorFeatures.ArchiveRecord record = archive == null ? null : archive.record(recordId);
        if (record == null) {
            return false;
        }
        Data data = Data.get(server);
        for (int i = 0; i < record.fragments().size(); i++) {
            data.collect(def.number(), record.id(), i);
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        syncFloor(server, def);
        return true;
    }

    /** 進行日が変わった（管理者のリセットからも）：欠片は元の所に戻り、門は閉じる。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().archive() != null) {
                    reconcile(tower, def);
                    syncFloor(server, def);
                }
            }
        }
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    // ================================================================ 毎 tick（欠片の光と門を合わせる・欠片のきらめき）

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
    private static final Perf.Key PERF_TICK = Perf.key(ArchiveService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (event.getServer().getTickCount() % 20 == 7) {
            playPendingScenes(event.getServer());
        }
        ServerLevel tower = FloorDefs.towerLevel(event.getServer());
        if (tower == null) {
            return;
        }
        long now = tower.getGameTime();
        if (now % 100 == 0) {
            for (FloorDef def : FloorDefs.all()) {
                FloorFeatures.Archive archive = def.features().archive();
                // 12月5日：再構成台から遠い所（台の辺りが読みこまれていない）にいる人のまわりの欠片も、光を合わせる
                if (archive != null && (tower.isLoaded(def.world(archive.terminal())) || !onFloor(event.getServer(), def).isEmpty())) {
                    reconcile(tower, def);
                }
            }
        }
        if (now % 200 == 40) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().archive() != null) {
                    syncFloor(event.getServer(), def);
                }
            }
        }
    }

    // ================================================================ HUD（階にいる人へ。記録ごとの欠片の数）

    /** 階にいる人へ、記録ごとの欠片の数を知らせる（ArchiveS2C）。 */
    public static void syncFloor(MinecraftServer server, FloorDef def) {
        List<ServerPlayer> players = onFloor(server, def);
        if (players.isEmpty()) {
            return;
        }
        CompoundTag tag = state(server, def);
        for (ServerPlayer p : players) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ArchiveS2C(tag));
        }
    }

    /** HUD に出すようす：階・記録ごとの名前と色と、拾った欠片の数・再構成したか。 */
    public static CompoundTag state(MinecraftServer server, FloorDef def) {
        CompoundTag tag = new CompoundTag();
        FloorFeatures.Archive archive = def.features().archive();
        tag.putInt("floor", def.number());
        if (archive == null) {
            return tag;
        }
        Data data = Data.get(server);
        ListTag list = new ListTag();
        for (FloorFeatures.ArchiveRecord record : archive.records()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", record.id());
            one.putString("name", record.name());
            one.putInt("color", record.color());
            one.putInt("have", collectedCount(data, def.number(), record));
            one.putInt("all", record.fragments().size());
            one.putInt("got", gotBits(data, def.number(), record));
            one.putBoolean("rebuilt", data.rebuilt(def.number(), record.id()));
            list.add(one);
        }
        tag.put("records", list);
        tag.putBoolean("open", allOpen(server, def));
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

    /** 欠片のブロックの所の、記録と番号（なければ null）。自動テストと CI から。 */
    @Nullable
    public static BlockPos fragmentPos(FloorDef def, String recordId, int index) {
        FloorFeatures.Archive archive = def.features().archive();
        FloorFeatures.ArchiveRecord record = archive == null ? null : archive.record(recordId);
        return record == null || index < 0 || index >= record.fragments().size() ? null : def.world(record.fragments().get(index));
    }
}
