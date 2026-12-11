package jp.amemaru.lostconnection.tower.forge;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.ForgeS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.tower.FloorDef;
import jp.amemaru.lostconnection.tower.FloorDefs;
import jp.amemaru.lostconnection.tower.FloorFeatures;
import jp.amemaru.lostconnection.tower.SoloTest;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 12階「溶岩の工房」の双つの炉（12月1日。Phase 0-A 9章の12階「双つの炉。2人が息を合わせてふいごと槌を動かすリズムミニゲームで、
 * 扉の鍵を鍛える（生産職が活躍できる場面）」）【補完】。
 *
 * <ul>
 *   <li>だれかがふいごか金床を右クリックすると、その炉が打ちはじめる（その瞬間が拍0）。拍は {@code tempo} 秒ごと。炉の光が拍ごとに
 *       脈を打ち、拍の音が鳴る</li>
 *   <li>同じ拍の幅の中で、ふいごと金床の両方が打たれると、その拍が「そろう」（別の人どうし。ひとりのときは、ふいごがひとりでに動く）。
 *       {@code beats} の拍がそろうと、鍵が鍛え上がる（その日のうち。みんなで同じ）。炉の戸が開き、門は {@code needs} の鍵がそろうと開く</li>
 *   <li>拍の幅の外で打つ・同じ拍で二度打つと「外れ」：そろった拍が1つ冷める。{@code idle_beats} の拍のあいだ誰も打たないと、炉は冷める</li>
 *   <li>生産職（工房の職人）は、拍の幅が広い（{@code smith_window}）</li>
 *   <li>物語の印のある炉（結びの炉）が鍛え上がると、物語の場所「forge_&lt;印&gt;」のできごとを、打った人たちに流す</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class ForgeService {
    /** 外れ・そろったの見せ方（HUD）。 */
    public static final int RESULT_NONE = 0;
    public static final int RESULT_GOOD = 1;
    public static final int RESULT_MISS = 2;
    public static final int RESULT_FORGED = 3;
    /** HUD を送る、炉からの距離。 */
    private static final double HUD_RANGE = 16.0;
    /** 打っている炉（「階:炉」）。 */
    private static final Map<String, Session> SESSIONS = new LinkedHashMap<>();
    /** 自動テスト：ひとりか（null なら、その階の人の数で決める）。 */
    @Nullable
    private static Boolean testSolo;
    /** 残響を置く、人からの距離。 */
    private static final double ECHO_RANGE = 40.0;
    /** 炉を鍛え上げたあと、残響が消えている間（tick）。 */
    public static final int ECHO_AWAY_TICKS = 20 * 120;
    /** 残響が戻る tick（「階:炉」 → tick）。 */
    private static final Map<String, Long> ECHO_AWAY = new HashMap<>();

    private ForgeService() {
    }

    // ================================================================ 保存（鍛え上がった鍵。その日のうち）

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_forge";
        private final Set<String> forged = new LinkedHashSet<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            for (String key : tag.getCompound("forged").getAllKeys()) {
                data.forged.add(key);
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag f = new CompoundTag();
            for (String key : forged) {
                f.putBoolean(key, true);
            }
            tag.put("forged", f);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public boolean forged(int floor, String furnace) {
            return forged.contains(floor + ":" + furnace);
        }

        void forge(int floor, String furnace) {
            if (forged.add(floor + ":" + furnace)) {
                setDirty();
            }
        }

        public void clear() {
            if (!forged.isEmpty()) {
                forged.clear();
                setDirty();
            }
        }
    }

    // ================================================================ 打っている炉

    /** 打っている炉の1つ。拍 k は {@code start + k * tempo}（tick）。 */
    static final class Session {
        final int floor;
        final String furnace;
        final long start;
        long lastHit;
        int progress;
        int lastBeatSounded = -1;
        int result = RESULT_NONE;
        long resultAt;
        boolean solo;
        final Map<Integer, UUID> bellows = new HashMap<>();
        final Map<Integer, UUID> anvil = new HashMap<>();
        final Set<Integer> scored = new HashSet<>();
        final Set<UUID> players = new LinkedHashSet<>();

        Session(int floor, String furnace, long start) {
            this.floor = floor;
            this.furnace = furnace;
            this.start = start;
            this.lastHit = start;
        }
    }

    /** 拍の数え方（世界の物と切り離した決まり。自動テストからも）。 */
    public record Beat(int index, int offset) {
        /** {@code now} が、拍の幅（前 {@code early}・後 {@code late} tick）の中か。 */
        public boolean within(int early, int late) {
            return offset >= -early && offset <= late;
        }
    }

    /**
     * {@code now} の拍と、拍からのずれ（tick。遅れは正）。拍 k の幅は「k の前 {@code early}」から「k+1 の前 {@code early}」の手前まで
     * （拍の後ろへ広い。遅れて届く分）。
     */
    public static Beat beatAt(long start, long now, int tempoTicks, int early) {
        long dt = now - start;
        int index = (int) Math.max(0L, Math.floorDiv(dt + early, (long) tempoTicks));
        int offset = (int) (dt - (long) index * tempoTicks);
        return new Beat(index, offset);
    }

    public static int tempoTicks(FloorFeatures.Forge forge) {
        return Math.max(4, (int) Math.round(forge.tempo() * 20.0));
    }

    /** 拍の前の幅（tick）。生産職は広い。 */
    public static int earlyTicks(FloorFeatures.Forge forge, boolean smith) {
        return earlyTicks(forge, smith, 0.0);
    }

    /**
     * 拍の前の幅（tick）。{@code bonus} は装備の「双つの炉の拍の幅」（12月1日。12階のレアのお守り「鋳鉄の拍子木」。0.6 で +60%）。
     */
    public static int earlyTicks(FloorFeatures.Forge forge, boolean smith, double bonus) {
        return Math.max(1, (int) Math.round((smith ? forge.smithWindow() : forge.window()) * (1.0 + Math.max(0.0, bonus)) * 20.0));
    }

    /** 拍の後の幅（tick。遅れて届く分のゆとりを足す）。 */
    public static int lateTicks(FloorFeatures.Forge forge, boolean smith) {
        return lateTicks(forge, smith, 0.0);
    }

    public static int lateTicks(FloorFeatures.Forge forge, boolean smith, double bonus) {
        return earlyTicks(forge, smith, bonus) + (int) Math.round(forge.late() * 20.0);
    }

    /** 装備の「双つの炉の拍の幅」の分（0〜1）。 */
    public static double rhythmBonus(ServerPlayer player) {
        return jp.amemaru.lostconnection.equipment.GearEffects.forgeRhythm(player);
    }

    /** 生産職か（工房の職人）。 */
    public static boolean smith(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        return data != null && data.getAdventure().productionJob() != null;
    }

    private static String key(int floor, String furnace) {
        return floor + ":" + furnace;
    }

    // ================================================================ 打つ

    /**
     * ふいご（{@code anvil} が false）か金床を、その人が打った（ブロックの右クリック。自動テストからも）。
     * {@code now} はその時の game time。
     */
    public static void hit(ServerPlayer player, int floor, String furnaceId, boolean anvil) {
        hit(player, floor, furnaceId, anvil, player.serverLevel().getGameTime());
    }

    public static void hit(ServerPlayer player, int floor, String furnaceId, boolean anvil, long now) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.Forge forge = def == null ? null : def.features().forge();
        FloorFeatures.Furnace furnace = forge == null ? null : forge.furnace(furnaceId);
        if (furnace == null) {
            return;
        }
        MinecraftServer server = player.server;
        ServerLevel level = player.serverLevel();
        if (Data.get(server).forged(floor, furnaceId)) {
            player.displayClientMessage(Component.translatable("message.amemaru.forge.already", furnace.name())
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        int tempo = tempoTicks(forge);
        Session session = SESSIONS.get(key(floor, furnaceId));
        if (session == null) {
            session = new Session(floor, furnaceId, now);
            SESSIONS.put(key(floor, furnaceId), session);
            level.playSound(null, center(def, furnace).x, center(def, furnace).y, center(def, furnace).z, SoundEvents.FIRECHARGE_USE,
                    SoundSource.BLOCKS, 1.2F, 0.7F);
        }
        session.solo = testSolo != null ? testSolo : SoloTest.on() || SoloTest.aloneOnFloor(server, floor);
        session.players.add(player.getUUID());
        session.lastHit = now;
        if (session.solo && !anvil) {
            // ひとりのときは、ふいごがひとりでに動く（金床だけ打てばよい）
            player.displayClientMessage(Component.translatable("message.amemaru.forge.auto_bellows").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        boolean smith = smith(player);
        double bonus = rhythmBonus(player);
        int early = earlyTicks(forge, smith, bonus);
        Beat beat = beatAt(session.start, now, tempo, early);
        Map<Integer, UUID> marks = anvil ? session.anvil : session.bellows;
        Vec3 at = Vec3.atCenterOf(def.world(anvil ? furnace.anvil() : furnace.bellows()));
        if (!beat.within(early, lateTicks(forge, smith, bonus)) || marks.containsKey(beat.index())) {
            // 外れ（拍の幅の外・同じ拍で二度）
            miss(level, def, forge, furnace, session, at, now);
            return;
        }
        marks.put(beat.index(), player.getUUID());
        if (anvil) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.7F, 1.4F);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.6, at.z, 3, 0.2, 0.1, 0.2, 0.0);
        } else {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.6F);
            level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.6, at.z, 6, 0.2, 0.1, 0.2, 0.02);
        }
        score(level, def, forge, furnace, session, beat.index(), now);
        sync(level, def, forge, furnace, session, now);
    }

    /** その拍が、ふいごと金床でそろったか（別の人どうし。ひとりのときは金床だけ）。 */
    private static void score(ServerLevel level, FloorDef def, FloorFeatures.Forge forge, FloorFeatures.Furnace furnace, Session session,
                              int index, long now) {
        if (session.scored.contains(index)) {
            return;
        }
        UUID a = session.anvil.get(index);
        UUID b = session.bellows.get(index);
        if (a == null || (!session.solo && (b == null || b.equals(a)))) {
            return;
        }
        session.scored.add(index);
        session.progress++;
        session.result = RESULT_GOOD;
        session.resultAt = now;
        Vec3 anvil = Vec3.atCenterOf(def.world(furnace.anvil()));
        Vec3 fc = center(def, furnace);
        level.playSound(null, anvil.x, anvil.y, anvil.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.9F, 1.2F + session.progress * 0.05F);
        level.sendParticles(ParticleTypes.FLAME, fc.x, fc.y + 2.2, fc.z, 12, 0.5, 0.3, 0.5, 0.02);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, anvil.x, anvil.y + 0.7, anvil.z, 10, 0.3, 0.2, 0.3, 0.2);
        for (ServerPlayer player : near(level, def, furnace)) {
            player.displayClientMessage(Component.translatable("message.amemaru.forge.good", session.progress, forge.beats())
                    .withStyle(ChatFormatting.GOLD), true);
        }
        if (session.progress >= forge.beats()) {
            forged(level, def, forge, furnace, session);
        }
    }

    private static void miss(ServerLevel level, FloorDef def, FloorFeatures.Forge forge, FloorFeatures.Furnace furnace, Session session,
                             Vec3 at, long now) {
        session.progress = Math.max(0, session.progress - 1);
        session.result = RESULT_MISS;
        session.resultAt = now;
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 0.5F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.6, at.z, 6, 0.2, 0.2, 0.2, 0.01);
        for (ServerPlayer player : near(level, def, furnace)) {
            player.displayClientMessage(Component.translatable("message.amemaru.forge.miss", session.progress, forge.beats())
                    .withStyle(ChatFormatting.GRAY), true);
        }
        sync(level, def, forge, furnace, session, now);
    }

    /** 鍵が鍛え上がった。 */
    private static void forged(ServerLevel level, FloorDef def, FloorFeatures.Forge forge, FloorFeatures.Furnace furnace, Session session) {
        MinecraftServer server = level.getServer();
        Data.get(server).forge(def.number(), furnace.id());
        session.result = RESULT_FORGED;
        Vec3 fc = center(def, furnace);
        level.playSound(null, fc.x, fc.y, fc.z, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.6F, 0.8F);
        level.playSound(null, fc.x, fc.y, fc.z, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 0.6F);
        level.sendParticles(ParticleTypes.LAVA, fc.x, fc.y + 2.0, fc.z, 24, 0.8, 0.4, 0.8, 0.0);
        List<ServerPlayer> hitters = new ArrayList<>();
        for (UUID id : session.players) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                hitters.add(p);
            }
        }
        for (ServerPlayer player : near(level, def, furnace)) {
            player.displayClientMessage(Component.translatable("message.amemaru.forge.forged", furnace.name())
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        }
        AmemaruMod.LOGGER.info("[amemaru] Forge {} on floor {} forged by {} player(s){}", furnace.id(), def.number(), session.players.size(),
                session.solo ? " (solo)" : "");
        sync(level, def, forge, furnace, session, level.getGameTime());
        SESSIONS.remove(key(def.number(), furnace.id()));
        boolean opened = reconcile(level, def);
        if (opened) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (def.contains(player.position()) && !def.pillarsDoneMessage().isEmpty()) {
                    player.displayClientMessage(Component.literal(def.pillarsDoneMessage()).withStyle(ChatFormatting.GOLD), false);
                }
            }
        }
        if (furnace.echo() != null) {
            // 残響の手が止まり、白く消える（しばらくすると、また同じ動きをくり返しに戻ってくる）
            ECHO_AWAY.put(key(def.number(), furnace.id()), level.getGameTime() + ECHO_AWAY_TICKS);
            removeEcho(level, def, furnace.echo(), true);
        }
        if (!furnace.story().isEmpty()) {
            StoryEventManager.triggerZone(server, def.number(), "forge_" + furnace.story(), hitters);
        }
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    // ================================================================ 炉のそばの残響（12階の結びの炉のエミルの残響）

    /** 近くに人がいれば、残響を置く（いなければ何もしない。消えている間は消す）。 */
    private static void tickEchoes(ServerLevel level, FloorDef def, long now) {
        FloorFeatures.Forge forge = def.features().forge();
        if (forge == null) {
            return;
        }
        for (FloorFeatures.Furnace furnace : forge.furnaces()) {
            FloorFeatures.Echo echo = furnace.echo();
            if (echo == null) {
                continue;
            }
            Vec3 at = def.world(echo.pos());
            if (!level.isLoaded(BlockPos.containing(at))) {
                continue;
            }
            Long back = ECHO_AWAY.get(key(def.number(), furnace.id()));
            if (back != null && now < back) {
                removeEcho(level, def, echo, false);
                continue;
            }
            ECHO_AWAY.remove(key(def.number(), furnace.id()));
            boolean someone = false;
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.position().distanceTo(at) <= ECHO_RANGE) {
                    someone = true;
                    break;
                }
            }
            if (someone && echoesAt(level, at, echo).isEmpty()) {
                spawnEcho(level, at, echo);
            }
        }
    }

    private static List<jp.amemaru.lostconnection.npc.NpcEntity> echoesAt(ServerLevel level, Vec3 at, FloorFeatures.Echo echo) {
        return level.getEntitiesOfClass(jp.amemaru.lostconnection.npc.NpcEntity.class, new AABB(at, at).inflate(6.0),
                npc -> echo.npc().equals(npc.npcId()));
    }

    /** 残響を置く（自動テストからも）。 */
    @Nullable
    public static jp.amemaru.lostconnection.npc.NpcEntity spawnEcho(ServerLevel level, Vec3 at, FloorFeatures.Echo echo) {
        jp.amemaru.lostconnection.npc.NpcEntity npc = jp.amemaru.lostconnection.core.registry.ModEntities.NPC.get().create(level);
        if (npc == null) {
            return null;
        }
        npc.setNpcId(echo.npc());
        npc.moveTo(at.x, at.y, at.z, echo.yaw(), 0.0F);
        npc.setYHeadRot(echo.yaw());
        npc.setYBodyRot(echo.yaw());
        npc.setHome(at, echo.yaw());
        level.addFreshEntity(npc);
        level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 1.0, at.z, 12, 0.3, 0.6, 0.3, 0.01);
        return npc;
    }

    private static void removeEcho(ServerLevel level, FloorDef def, FloorFeatures.Echo echo, boolean fx) {
        Vec3 at = def.world(echo.pos());
        for (jp.amemaru.lostconnection.npc.NpcEntity npc : echoesAt(level, at, echo)) {
            if (fx) {
                level.sendParticles(ParticleTypes.WHITE_ASH, npc.getX(), npc.getY() + 1.0, npc.getZ(), 60, 0.4, 0.8, 0.4, 0.02);
                level.sendParticles(ParticleTypes.END_ROD, npc.getX(), npc.getY() + 1.0, npc.getZ(), 16, 0.3, 0.6, 0.3, 0.02);
                level.playSound(null, npc.getX(), npc.getY(), npc.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0F, 0.6F);
            }
            npc.discard();
        }
    }

    /** 自動テスト：その炉の残響の数（読み込まれている所だけ）。 */
    public static int echoCount(ServerLevel level, FloorDef def, String furnaceId) {
        FloorFeatures.Forge forge = def.features().forge();
        FloorFeatures.Furnace furnace = forge == null ? null : forge.furnace(furnaceId);
        if (furnace == null || furnace.echo() == null) {
            return 0;
        }
        return echoesAt(level, def.world(furnace.echo().pos()), furnace.echo()).size();
    }

    /** 自動テスト：残響の消えている間を、なくす。 */
    public static void resetEchoes() {
        ECHO_AWAY.clear();
    }

    // ================================================================ 戸と門

    /** 炉の戸と門を、保存の状態に合わせる（中に人がいれば、閉じるのを待つ）。新しく開いた門があれば true。 */
    public static boolean reconcile(ServerLevel level, FloorDef def) {
        FloorFeatures.Forge forge = def.features().forge();
        if (forge == null) {
            return false;
        }
        Data data = Data.get(level.getServer());
        boolean openedGate = false;
        for (FloorFeatures.Furnace furnace : forge.furnaces()) {
            if (furnace.door() != null) {
                setDoor(level, def, furnace.door(), data.forged(def.number(), furnace.id()));
            }
        }
        for (FloorFeatures.ForgeGate gate : forge.gates()) {
            boolean open = gateOpen(data, def.number(), gate);
            openedGate |= setDoor(level, def, gate.door(), open) && open;
        }
        return openedGate;
    }

    private static boolean gateOpen(Data data, int floor, FloorFeatures.ForgeGate gate) {
        for (String need : gate.needs()) {
            if (!data.forged(floor, need)) {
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
            level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 30, Math.max(0.6, (max.getX() - min.getX()) / 2.0),
                    Math.max(0.6, (max.getY() - min.getY()) / 2.0), Math.max(0.6, (max.getZ() - min.getZ()) / 2.0), 0.02);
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

    /** 門がすべて開いたか（封印の条件 forge）。 */
    public static boolean allOpen(MinecraftServer server, FloorDef def) {
        FloorFeatures.Forge forge = def.features().forge();
        if (forge == null) {
            return true;
        }
        Data data = Data.get(server);
        for (FloorFeatures.ForgeGate gate : forge.gates()) {
            if (!gateOpen(data, def.number(), gate)) {
                return false;
            }
        }
        return true;
    }

    /** [鍛え上がった封印の炉, 封印の炉の数]。 */
    public static int[] count(MinecraftServer server, FloorDef def) {
        FloorFeatures.Forge forge = def.features().forge();
        if (forge == null) {
            return new int[]{0, 0};
        }
        Data data = Data.get(server);
        int done = 0;
        List<FloorFeatures.Furnace> required = forge.required();
        for (FloorFeatures.Furnace furnace : required) {
            if (data.forged(def.number(), furnace.id())) {
                done++;
            }
        }
        return new int[]{done, required.size()};
    }

    /** 鍛え上がった封印の炉の印（1つずつのビット。物語の同期）。 */
    public static int forgedBits(MinecraftServer server, FloorDef def) {
        FloorFeatures.Forge forge = def.features().forge();
        if (forge == null) {
            return 0;
        }
        Data data = Data.get(server);
        int bits = 0;
        List<FloorFeatures.Furnace> required = forge.required();
        for (int i = 0; i < required.size(); i++) {
            if (data.forged(def.number(), required.get(i).id())) {
                bits |= 1 << i;
            }
        }
        return bits;
    }

    /** 鍛え上がったか（自動テスト・管理者）。 */
    public static boolean forged(MinecraftServer server, int floor, String furnace) {
        return Data.get(server).forged(floor, furnace);
    }

    /** 管理者：封印の炉を、すべて鍛え上がったことにする（門が開く）。 */
    public static void solve(MinecraftServer server, FloorDef def) {
        FloorFeatures.Forge forge = def.features().forge();
        if (forge == null) {
            return;
        }
        Data data = Data.get(server);
        for (FloorFeatures.Furnace furnace : forge.required()) {
            data.forge(def.number(), furnace.id());
        }
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            reconcile(tower, def);
        }
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    /** 管理者：その炉を鍛え上がったことにする（物語の印があれば、その場の人にできごとを流す）。 */
    public static boolean forgeNow(MinecraftServer server, FloorDef def, String furnaceId, List<ServerPlayer> players) {
        FloorFeatures.Forge forge = def.features().forge();
        FloorFeatures.Furnace furnace = forge == null ? null : forge.furnace(furnaceId);
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (furnace == null || tower == null) {
            return false;
        }
        Session session = new Session(def.number(), furnaceId, tower.getGameTime());
        for (ServerPlayer p : players) {
            session.players.add(p.getUUID());
        }
        forged(tower, def, forge, furnace, session);
        return true;
    }

    /** 進行日が変わった（管理者のリセットからも）：鍵は冷め、戸と門は閉じる。 */
    public static void onDayChanged(MinecraftServer server) {
        Data.get(server).clear();
        SESSIONS.clear();
        ServerLevel tower = FloorDefs.towerLevel(server);
        if (tower != null) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().forge() != null) {
                    reconcile(tower, def);
                }
            }
        }
        jp.amemaru.lostconnection.tower.mine.TrackService.resyncStory(server);
    }

    // ================================================================ 毎 tick（拍の音・冷める・戸を合わせる）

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
    private static final Perf.Key PERF_TICK = Perf.key(ForgeService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ServerLevel tower = FloorDefs.towerLevel(event.getServer());
        if (tower == null) {
            return;
        }
        tick(tower, tower.getGameTime());
    }

    /** 1 tick 進める（自動テストからも）。 */
    public static void tick(ServerLevel tower, long now) {
        if (!SESSIONS.isEmpty()) {
            for (Session session : new ArrayList<>(SESSIONS.values())) {
                FloorDef def = FloorDefs.byNumber(session.floor);
                FloorFeatures.Forge forge = def == null ? null : def.features().forge();
                FloorFeatures.Furnace furnace = forge == null ? null : forge.furnace(session.furnace);
                if (furnace == null) {
                    SESSIONS.remove(key(session.floor, session.furnace));
                    continue;
                }
                int tempo = tempoTicks(forge);
                long dt = now - session.start;
                if (dt >= 0 && dt % tempo == 0) {
                    int index = (int) (dt / tempo);
                    if (index != session.lastBeatSounded) {
                        session.lastBeatSounded = index;
                        beatFx(tower, def, furnace, session, index);
                    }
                }
                if (now - session.lastHit > (long) forge.idleBeats() * tempo) {
                    // 誰も打たない：炉は冷める
                    SESSIONS.remove(key(session.floor, session.furnace));
                    session.progress = 0;
                    session.result = RESULT_NONE;
                    for (ServerPlayer player : near(tower, def, furnace)) {
                        player.displayClientMessage(Component.translatable("message.amemaru.forge.cooled", furnace.name())
                                .withStyle(ChatFormatting.GRAY), true);
                    }
                    clearHud(tower, def, furnace);
                }
            }
        }
        if (now % 100 == 0) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().forge() != null && tower.isLoaded(def.world(def.features().forge().furnaces().isEmpty()
                        ? BlockPos.ZERO : def.features().forge().furnaces().get(0).furnace()))) {
                    reconcile(tower, def);
                }
            }
        }
        if (now % 40 == 20) {
            for (FloorDef def : FloorDefs.all()) {
                if (def.features().forge() != null) {
                    tickEchoes(tower, def, now);
                }
            }
        }
    }

    /** 拍の音と、炉の光（ひとりのときは、ふいごがひとりでに動く）。 */
    private static void beatFx(ServerLevel level, FloorDef def, FloorFeatures.Furnace furnace, Session session, int index) {
        Vec3 fc = center(def, furnace);
        level.playSound(null, fc.x, fc.y, fc.z, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.BLOCKS, 1.0F, index % 4 == 0 ? 0.8F : 1.0F);
        level.sendParticles(ParticleTypes.FLAME, fc.x, fc.y + 1.8, fc.z, 6, 0.4, 0.2, 0.4, 0.01);
        if (session.solo) {
            Vec3 b = Vec3.atCenterOf(def.world(furnace.bellows()));
            session.bellows.putIfAbsent(index, UUID.nameUUIDFromBytes("amemaru-auto-bellows".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            level.playSound(null, b.x, b.y, b.z, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.3F, 1.8F);
            level.sendParticles(ParticleTypes.SMOKE, b.x, b.y + 0.6, b.z, 4, 0.2, 0.1, 0.2, 0.02);
        }
    }

    // ================================================================ 画面（HUD）

    private static void sync(ServerLevel level, FloorDef def, FloorFeatures.Forge forge, FloorFeatures.Furnace furnace, Session session, long now) {
        for (ServerPlayer player : near(level, def, furnace)) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("floor", def.number());
            tag.putString("furnace", furnace.id());
            tag.putString("name", furnace.name());
            tag.putLong("start", session.start);
            tag.putInt("tempo", tempoTicks(forge));
            boolean smith = smith(player);
            double bonus = rhythmBonus(player);
            tag.putInt("early", earlyTicks(forge, smith, bonus));
            tag.putInt("late", lateTicks(forge, smith, bonus));
            tag.putInt("progress", session.progress);
            tag.putInt("beats", forge.beats());
            tag.putBoolean("solo", session.solo);
            tag.putBoolean("smith", smith);
            tag.putInt("result", session.result);
            tag.putLong("result_at", session.resultAt);
            Vec3 c = center(def, furnace);
            tag.putDouble("x", c.x);
            tag.putDouble("y", c.y);
            tag.putDouble("z", c.z);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ForgeS2C(tag));
        }
    }

    private static void clearHud(ServerLevel level, FloorDef def, FloorFeatures.Furnace furnace) {
        CompoundTag tag = new CompoundTag();
        tag.putString("furnace", furnace.id());
        tag.putBoolean("clear", true);
        for (ServerPlayer player : near(level, def, furnace)) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ForgeS2C(tag));
        }
    }

    private static List<ServerPlayer> near(ServerLevel level, FloorDef def, FloorFeatures.Furnace furnace) {
        Vec3 c = center(def, furnace);
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.position().distanceTo(c) <= HUD_RANGE) {
                out.add(player);
            }
        }
        return out;
    }

    /** 炉のまん中（ふいごと金床のあいだ）。 */
    private static Vec3 center(FloorDef def, FloorFeatures.Furnace furnace) {
        Vec3 b = Vec3.atCenterOf(def.world(furnace.bellows()));
        Vec3 a = Vec3.atCenterOf(def.world(furnace.anvil()));
        return b.add(a).scale(0.5);
    }

    /** 自動テスト：打っている炉のそろった拍の数（なければ -1）。 */
    public static int progress(int floor, String furnace) {
        Session session = SESSIONS.get(key(floor, furnace));
        return session == null ? -1 : session.progress;
    }

    /** 自動テスト：打っている炉の拍0の tick（なければ -1）。 */
    public static long startOf(int floor, String furnace) {
        Session session = SESSIONS.get(key(floor, furnace));
        return session == null ? -1L : session.start;
    }

    /** 自動テスト：打っている炉を消す。 */
    public static void resetSessions() {
        SESSIONS.clear();
    }

    /**
     * CIの写真：その人が、その炉の金床を、次の拍から {@code count} 拍ぶん打つ（拍の時刻は早回し。まだ打っていなければ、今が拍0）。
     */
    public static void ciHits(ServerPlayer player, int floor, String furnaceId, int count) {
        FloorDef def = FloorDefs.byNumber(floor);
        FloorFeatures.Forge forge = def == null ? null : def.features().forge();
        if (forge == null) {
            return;
        }
        int tempo = tempoTicks(forge);
        long now = player.serverLevel().getGameTime();
        Session session = SESSIONS.get(key(floor, furnaceId));
        long first = now;
        if (session != null) {
            long next = Math.max(0L, (now - session.start + tempo - 1) / tempo);
            for (int k : session.anvil.keySet()) {
                next = Math.max(next, k + 1L);
            }
            first = session.start + next * tempo;
        }
        for (int i = 0; i < count; i++) {
            hit(player, floor, furnaceId, true, first + (long) i * tempo);
        }
    }

    /** 自動テスト：ひとりとして打つか（null で、ふだんの決め方に戻す）。 */
    public static void testSolo(@Nullable Boolean value) {
        testSolo = value;
    }

    @Nullable
    static Session session(int floor, String furnace) {
        return SESSIONS.get(key(floor, furnace));
    }
}
