package jp.amemaru.lostconnection.town;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.equipment.EquipmentDef;
import jp.amemaru.lostconnection.equipment.EquipmentDefs;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.Rarity;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.SpecialMomentS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.npc.NpcEntity;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.workshop.WorkshopType;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 14日目の剣の仕上げ（12月1日。Phase 0-A 8章のドラン「14日目 武器職人のプレイヤーと二人打ちで剣を完成」・9章の14階「ドランと武器職人の
 * プレイヤーが剣を完成させる」・23章のユニーク「結び打ちの剣『ふたつ名』」「鍛冶の金槌『エミルの一打』」）【補完】。
 *
 * <ul>
 *   <li>二人打ち：12階のクエスト「二人打ち」を終えた（{@code ch3/twin_strike_ready}）武器職人が、14日目からドランに話しかけると始まる。
 *       ドランが武器工房の炉の間の「二人打ちの金床」へ移り、槌を打つ。槌が鳴ったら、次の拍までの間（拍のまん中のまわり）に金床を
 *       右クリックして回路を刻む。{@link #BEATS} 拍のうちに {@link #NEED} 回刻めば、剣が打ち上がる（しくじっても、また話しかければやり直せる）</li>
 *   <li>サーバーに一本だけ（23章：ユニーク）。最初に打ち上げた武器職人が、贈る前の剣（{@link #BLADE}）と、エミルの金槌（{@link #HAMMER}。
 *       本人のもの。取引できない）を受け取る。物語フラグ {@code ch3/futatsuna_forged}（サーバー全体）</li>
 *   <li>贈る：贈る前の剣を持ってしゃがみ、ほかの人を右クリックすると、その人の戦う職業に合わせた6つの形のどれかになって渡る（贈られた人が
 *       持ち主。23章「自分以外の誰かに贈る」「譲渡のみ可（最初の一回だけ）」。そのあとは取引できない）</li>
 *   <li>ほかの人：剣が打ち上がったあと、14日目からドランに話しかけると、打ち上がった剣の話を聞いて、物語が進む（{@code ch3/twin_strike_done}）。
 *       武器職人でない人には、ドランが「刻むのは武器職人の手だ」と言う（生産職は変えられる。12月20日から、4日目からはノットがかかる）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TwinForgeService {
    public static final ResourceLocation BLADE = AmemaruMod.id("futatsuna_blade");
    public static final ResourceLocation HAMMER = AmemaruMod.id("emil_strike_hammer");
    public static final ResourceLocation DORAN = AmemaruMod.id("doran");
    public static final ResourceLocation WEAPONSMITH = AmemaruMod.id("weaponsmith");
    public static final ResourceLocation READY = AmemaruMod.id("ch3/twin_strike_ready");
    public static final ResourceLocation DONE = AmemaruMod.id("ch3/twin_strike_done");
    /** 剣が打ち上がった（サーバー全体）。 */
    public static final ResourceLocation FORGED = AmemaruMod.id("ch3/futatsuna_forged");
    /** 剣が贈られた（サーバー全体）。 */
    public static final ResourceLocation GIFTED = AmemaruMod.id("ch3/futatsuna_gifted");
    public static final ResourceLocation SMITH_FLAG = AmemaruMod.id("story/futatsuna_smith");
    public static final ResourceLocation OWNER_FLAG = AmemaruMod.id("story/futatsuna_owner");
    public static final ResourceLocation DONE_EVENT = AmemaruMod.id("town/twin_forge_done");
    /** 剣を打てる日（14日目から）。 */
    public static final int DAY = 14;
    /** 二人打ちの金床（街の中心からの所。武器工房の炉の間。tools/mapgen/build_weapon.py の「二人打ちの金床」）。 */
    public static final BlockPos ANVIL = new BlockPos(94, 1, -18);
    /** 二人打ちの間、ドランの立つ所（金床の南。北の金床と古代炉を向く）。 */
    public static final Vec3 DORAN_SPOT = new Vec3(94.5, 1.0, -16.5);
    /** 1拍の tick（0.8秒）。 */
    public static final int BEAT = 16;
    /** 刻む間（拍のまん中から前後の tick）。 */
    public static final int WINDOW = 4;
    /** 打ち上げるのに要る刻み。 */
    public static final int NEED = 8;
    /** ドランの打つ拍の数。 */
    public static final int BEATS = 16;
    /** 金床へ来るのを待つ tick（60秒）。 */
    static final int WAIT_TICKS = 20 * 60;
    /** 手引きの台詞のあいだ。 */
    static final int INTRO_TICKS = 100;
    /** 金床から離れすぎると、やめる（ブロック）。 */
    static final double LEAVE = 10.0;
    /** 金床のそばに来たとみなす（ブロック）。 */
    static final double NEAR = 4.5;
    /** 名工の一打：武器の「大成功」の確率に足す（%）。 */
    public static final double HAMMER_GREAT_BONUS = 10.0;
    /** 戦う職業 → 剣の形（品のID）。 */
    public static final Map<ResourceLocation, ResourceLocation> FORMS = Map.of(
            AmemaruMod.id("knight"), AmemaruMod.id("futatsuna_sword"),
            AmemaruMod.id("wizard"), AmemaruMod.id("futatsuna_tome"),
            AmemaruMod.id("healer"), AmemaruMod.id("futatsuna_bell_staff"),
            AmemaruMod.id("archer"), AmemaruMod.id("futatsuna_bow"),
            AmemaruMod.id("rogue"), AmemaruMod.id("futatsuna_daggers"),
            AmemaruMod.id("monk"), AmemaruMod.id("futatsuna_gauntlets"));

    private static final DustParticleOptions SILVER = new DustParticleOptions(new Vector3f(0.86F, 0.9F, 0.96F), 1.1F);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.35F, 0.65F, 1.0F), 1.2F);

    /** 進んでいる二人打ち（人 → ようす）。 */
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private TwinForgeService() {
    }

    // ================================================================ 台帳（サーバーに一本）

    /** 結び打ちの剣の台帳（だれが打ち、だれに贈ったか）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_futatsuna";
        @Nullable
        private UUID smith;
        private String smithName = "";
        private int forgedDay;
        @Nullable
        private UUID owner;
        private String ownerName = "";
        private String ownerForm = "";
        private int giftedDay;

        public static Ledger load(CompoundTag tag) {
            Ledger ledger = new Ledger();
            if (tag.hasUUID("smith")) {
                ledger.smith = tag.getUUID("smith");
            }
            ledger.smithName = tag.getString("smith_name");
            ledger.forgedDay = tag.getInt("forged_day");
            if (tag.hasUUID("owner")) {
                ledger.owner = tag.getUUID("owner");
            }
            ledger.ownerName = tag.getString("owner_name");
            ledger.ownerForm = tag.getString("owner_form");
            ledger.giftedDay = tag.getInt("gifted_day");
            return ledger;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (smith != null) {
                tag.putUUID("smith", smith);
            }
            tag.putString("smith_name", smithName);
            tag.putInt("forged_day", forgedDay);
            if (owner != null) {
                tag.putUUID("owner", owner);
            }
            tag.putString("owner_name", ownerName);
            tag.putString("owner_form", ownerForm);
            tag.putInt("gifted_day", giftedDay);
            return tag;
        }

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        public boolean forged() {
            return smith != null;
        }

        public boolean gifted() {
            return owner != null;
        }

        @Nullable
        public UUID smith() {
            return smith;
        }

        public String smithName() {
            return smithName;
        }

        @Nullable
        public UUID owner() {
            return owner;
        }

        public String ownerName() {
            return ownerName;
        }

        public String ownerForm() {
            return ownerForm;
        }

        public int forgedDay() {
            return forgedDay;
        }

        void forge(ServerPlayer player, int day) {
            smith = player.getUUID();
            smithName = player.getGameProfile().getName();
            forgedDay = day;
            setDirty();
        }

        void gift(ServerPlayer player, ResourceLocation form, int day) {
            owner = player.getUUID();
            ownerName = player.getGameProfile().getName();
            ownerForm = form.toString();
            giftedDay = day;
            setDirty();
        }

        /** 管理者：台帳を空にする（確かめ用）。 */
        public void clear() {
            smith = null;
            smithName = "";
            forgedDay = 0;
            owner = null;
            ownerName = "";
            ownerForm = "";
            giftedDay = 0;
            setDirty();
        }
    }

    // ================================================================ 二人打ちのようす

    /** 二人打ちの段階。 */
    public enum Stage { WAIT, INTRO, RHYTHM }

    /** 一人の二人打ち。{@code anvil}・{@code doranSpot} は世界の所。{@code manual}：自動テストが時を進める（毎 tick では動かさない）。 */
    public static final class Session {
        final UUID player;
        final BlockPos anvil;
        final Vec3 doranSpot;
        final boolean manual;
        Stage stage = Stage.WAIT;
        long stageStart;
        long lastStrike = Long.MIN_VALUE;
        int strikes;
        int carved;
        int misses;
        int carvedBeat = -1;
        boolean auto;
        @Nullable
        UUID doran;
        @Nullable
        Vec3 doranHome;
        float doranYaw;

        Session(UUID player, BlockPos anvil, Vec3 doranSpot, long now, boolean manual) {
            this.player = player;
            this.anvil = anvil;
            this.doranSpot = doranSpot;
            this.manual = manual;
            this.stageStart = now;
        }

        public Stage stage() {
            return stage;
        }

        public int carved() {
            return carved;
        }

        public int misses() {
            return misses;
        }

        public int strikes() {
            return strikes;
        }

        public long lastStrike() {
            return lastStrike;
        }
    }

    /** 進んでいる二人打ち（なければ null）。 */
    @Nullable
    public static Session session(ServerPlayer player) {
        return SESSIONS.get(player.getUUID());
    }

    // ================================================================ 始める

    /** その人が、今ドランと剣を打てるか（理由のキー。打てるなら null）。 */
    @Nullable
    public static String refuse(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return "message.amemaru.twin_forge.not_ready";
        }
        if (Ledger.get(player.server).forged()) {
            return "message.amemaru.twin_forge.already";
        }
        if (ProgressionData.get(player.server).day() < DAY || !data.getStory().has(READY) || data.getStory().has(DONE)) {
            return "message.amemaru.twin_forge.not_ready";
        }
        if (!WEAPONSMITH.equals(data.getAdventure().productionJob())) {
            return "message.amemaru.twin_forge.need_smith";
        }
        if (SESSIONS.containsKey(player.getUUID())) {
            return "message.amemaru.twin_forge.busy";
        }
        return null;
    }

    /** ドランとの会話から：二人打ちを始める（武器工房の炉の間の金床で）。始めたら true。 */
    public static boolean start(ServerPlayer player) {
        String why = refuse(player);
        if (why != null) {
            player.displayClientMessage(Component.translatable(why).withStyle(ChatFormatting.GRAY), false);
            return false;
        }
        ServerLevel level = player.server.overworld();
        BlockPos origin = CityCommands.builtOrigin(level).orElse(null);
        if (origin == null) {
            player.displayClientMessage(Component.translatable("message.amemaru.twin_forge.no_city").withStyle(ChatFormatting.GRAY), false);
            return false;
        }
        BlockPos anvil = origin.offset(ANVIL);
        Vec3 spot = new Vec3(origin.getX() + DORAN_SPOT.x, origin.getY() + DORAN_SPOT.y, origin.getZ() + DORAN_SPOT.z);
        Session session = new Session(player.getUUID(), anvil, spot, level.getGameTime(), false);
        SESSIONS.put(player.getUUID(), session);
        moveDoran(level, session);
        player.displayClientMessage(Component.translatable("message.amemaru.twin_forge.go").withStyle(ChatFormatting.GOLD), false);
        AmemaruMod.LOGGER.info("[amemaru] Twin forge started by {}", player.getGameProfile().getName());
        return true;
    }

    /** 自動テスト：決めた金床で始める（ドランは動かさない。時は {@link #tick(MinecraftServer, Session, long)} で進める）。 */
    public static Session startForTest(ServerPlayer player, BlockPos anvil, long now) {
        Session session = new Session(player.getUUID(), anvil, Vec3.atCenterOf(anvil), now, true);
        SESSIONS.put(player.getUUID(), session);
        return session;
    }

    /** CI：拍に合わせて、ひとりでに刻む（写真を撮るため。手引きの台詞のあいだなら、すぐ槌を打ちはじめる）。 */
    public static void ciAuto(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null) {
            session.auto = true;
            if (session.stage == Stage.INTRO) {
                session.stageStart = Math.min(session.stageStart, player.server.overworld().getGameTime() - INTRO_TICKS + 10);
            }
        }
    }

    private static void moveDoran(ServerLevel level, Session session) {
        NpcEntity doran = findDoran(level, session.anvil);
        if (doran == null) {
            return;
        }
        session.doran = doran.getUUID();
        session.doranHome = doran.home();
        session.doranYaw = doran.homeYaw();
        level.sendParticles(ParticleTypes.POOF, doran.getX(), doran.getY() + 1.0, doran.getZ(), 12, 0.3, 0.6, 0.3, 0.02);
        doran.setHome(session.doranSpot, 180.0F);
        doran.moveTo(session.doranSpot.x, session.doranSpot.y, session.doranSpot.z, 180.0F, 0.0F);
        doran.setYBodyRot(180.0F);
        doran.setYHeadRot(180.0F);
    }

    private static void returnDoran(MinecraftServer server, Session session) {
        if (session.doran == null || session.doranHome == null) {
            return;
        }
        if (server.overworld().getEntity(session.doran) instanceof NpcEntity doran) {
            doran.setHome(session.doranHome, session.doranYaw);
            doran.moveTo(session.doranHome.x, session.doranHome.y, session.doranHome.z, session.doranYaw, 0.0F);
        }
        session.doran = null;
    }

    @Nullable
    private static NpcEntity findDoran(ServerLevel level, BlockPos near) {
        for (NpcEntity npc : level.getEntitiesOfClass(NpcEntity.class, new AABB(near).inflate(48.0, 24.0, 48.0),
                n -> DORAN.equals(n.npcId()))) {
            return npc;
        }
        return null;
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
    private static final Perf.Key PERF_TICK = Perf.key(TwinForgeService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SESSIONS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        for (Session session : new ArrayList<>(SESSIONS.values())) {
            if (!session.manual) {
                tick(server, session, now);
            }
        }
    }

    /** 二人打ちを1 tick 進める（自動テストからも）。 */
    public static void tick(MinecraftServer server, Session session, long now) {
        ServerPlayer player = server.getPlayerList().getPlayer(session.player);
        if (player == null && !session.manual) {
            end(server, session, false, "message.amemaru.twin_forge.left");
            return;
        }
        ServerLevel level = server.overworld();
        if (!session.manual && player != null) {
            double d = player.position().distanceTo(Vec3.atCenterOf(session.anvil));
            if (session.stage != Stage.WAIT && (d > LEAVE || player.level() != level)) {
                end(server, session, false, "message.amemaru.twin_forge.left");
                return;
            }
            if (session.stage == Stage.WAIT) {
                if (now - session.stageStart > WAIT_TICKS) {
                    end(server, session, false, "message.amemaru.twin_forge.timeout");
                    return;
                }
                if (d <= NEAR && player.level() == level) {
                    beginIntro(server, session, player, now);
                } else if ((now - session.stageStart) % 100 == 0) {
                    level.sendParticles(BLUE, session.anvil.getX() + 0.5, session.anvil.getY() + 1.3, session.anvil.getZ() + 0.5,
                            10, 0.25, 0.25, 0.25, 0.0);
                }
                return;
            }
        } else if (session.stage == Stage.WAIT) {
            beginIntro(server, session, player, now);
        }
        if (session.stage == Stage.INTRO) {
            if (!session.manual && player != null && now - session.stageStart == 50) {
                say(player, "message.amemaru.twin_forge.line2", 90);
            }
            if (now - session.stageStart >= (session.manual ? 0 : INTRO_TICKS)) {
                session.stage = Stage.RHYTHM;
                session.stageStart = now;
                session.lastStrike = Long.MIN_VALUE;
            } else {
                return;
            }
        }
        // 拍：ドランが槌を打つ
        if (session.lastStrike == Long.MIN_VALUE || now - session.lastStrike >= BEAT) {
            if (session.strikes >= BEATS) {
                finish(server, session, player);
                return;
            }
            strike(level, session, now);
        }
        if (session.auto && player != null && now - session.lastStrike == BEAT / 2) {
            carve(player, now);
        }
        if (player != null && !session.manual && (now - session.lastStrike) % 4 == 0) {
            player.displayClientMessage(Component.translatable("hud.amemaru.twin_forge.progress", session.carved, NEED,
                    Math.max(0, BEATS - session.strikes)).withStyle(ChatFormatting.AQUA), true);
        }
    }

    private static void beginIntro(MinecraftServer server, Session session, @Nullable ServerPlayer player, long now) {
        session.stage = Stage.INTRO;
        session.stageStart = now;
        if (player != null && !session.manual) {
            say(player, "message.amemaru.twin_forge.line1", 70);
        }
    }

    private static void say(ServerPlayer player, String key, int ticks) {
        jp.amemaru.lostconnection.npc.NpcDef def = jp.amemaru.lostconnection.npc.NpcDefs.get(DORAN);
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.SUBTITLE, def == null ? "" : def.name(),
                Component.translatable(key).getString(), ticks));
    }

    /** ドランが槌を打つ（金床に火花と音。ドランが腕を振る）。 */
    private static void strike(ServerLevel level, Session session, long now) {
        session.lastStrike = now;
        session.strikes++;
        Vec3 at = Vec3.atCenterOf(session.anvil).add(0.0, 0.55, 0.0);
        if (level.isLoaded(session.anvil)) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 0.9F + 0.05F * (session.strikes % 3));
            level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.15, 0.05, 0.15, 0.25);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 2, 0.1, 0.0, 0.1, 0.0);
        }
        if (session.doran != null && level.getEntity(session.doran) instanceof NpcEntity doran) {
            doran.swing(InteractionHand.MAIN_HAND, true);
        }
    }

    // ================================================================ 刻む（金床を右クリック）

    /** 刻む時の当たり（拍のまん中のまわりか）。{@code sinceStrike}：最後に槌が鳴ってからの tick。 */
    public static boolean inWindow(long sinceStrike) {
        return Math.abs(sinceStrike - BEAT / 2) <= WINDOW;
    }

    /** 金床を右クリックした：回路を刻む。刻めたら true（自動テストからも）。 */
    public static boolean carve(ServerPlayer player, long now) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.stage != Stage.RHYTHM || session.lastStrike == Long.MIN_VALUE) {
            return false;
        }
        ServerLevel level = player.server.overworld();
        Vec3 at = Vec3.atCenterOf(session.anvil).add(0.0, 0.6, 0.0);
        long since = now - session.lastStrike;
        if (!inWindow(since) || session.carvedBeat == session.strikes) {
            session.misses++;
            level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8F, 0.6F);
            player.displayClientMessage(Component.translatable(since < BEAT / 2 ? "message.amemaru.twin_forge.early"
                    : "message.amemaru.twin_forge.late").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        session.carvedBeat = session.strikes;
        session.carved++;
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F,
                0.8F + 0.08F * session.carved);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 14, 0.18, 0.08, 0.18, 0.12);
        level.sendParticles(BLUE, at.x, at.y + 0.1, at.z, 8, 0.2, 0.05, 0.2, 0.0);
        if (session.carved >= NEED) {
            finish(player.server, session, player);
        }
        return true;
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || !event.getPos().equals(session.anvil)) {
            return;
        }
        // 二人打ちの間は、金床の画面を開かずに刻む
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND) {
            carve(player, player.server.overworld().getGameTime());
        }
    }

    // ================================================================ 終わる

    private static void finish(MinecraftServer server, Session session, @Nullable ServerPlayer player) {
        if (session.carved >= NEED && player != null) {
            end(server, session, true, null);
            forge(player);
        } else {
            end(server, session, false, "message.amemaru.twin_forge.failed");
        }
    }

    private static void end(MinecraftServer server, Session session, boolean success, @Nullable String message) {
        SESSIONS.remove(session.player);
        returnDoran(server, session);
        ServerPlayer player = server.getPlayerList().getPlayer(session.player);
        if (player != null && message != null) {
            if (!session.manual && !success) {
                say(player, message, 100);
            }
            player.displayClientMessage(Component.translatable(message).withStyle(ChatFormatting.GRAY), false);
        }
    }

    /** 剣が打ち上がる：台帳・物語フラグ・贈る前の剣とエミルの金槌・告知・場面。打ち上がったら true（自動テストからも）。 */
    public static boolean forge(ServerPlayer player) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        if (ledger.forged()) {
            return false;
        }
        int day = ProgressionData.get(server).day();
        ledger.forge(player, day);
        StoryState.get(server).add(FORGED);
        PlayerDataCapability.get(player).ifPresent(data -> {
            data.getStory().add(DONE);
            data.getStory().add(SMITH_FLAG);
        });
        ItemStack blade = make(BLADE, player);
        ItemStack hammer = make(HAMMER, player);
        give(player, blade.copy());
        give(player, hammer);
        ModNetwork.sendTo(player, new SpecialMomentS2C(SpecialMomentS2C.Kind.RARE_DROP, blade));
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.twin_forge.forged", player.getDisplayName()),
                AnnouncementS2C.Kind.STORY);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 1.4F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(SILVER, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.6, 0.8, 0.6, 0.0);
        StoryEventManager.play(player, DONE_EVENT, false);
        AmemaruMod.LOGGER.info("[amemaru] {} forged the Futatsuna with Doran (day {})", player.getGameProfile().getName(), day);
        return true;
    }

    /** 贈る前の剣・エミルの金槌を作る（取引できない。刻まれた名前と、打った人）。 */
    static ItemStack make(ResourceLocation id, ServerPlayer smith) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(GearData.BOUND, true);
        CompoundTag own = new CompoundTag();
        own.putString("smith", smith.getGameProfile().getName());
        own.putInt("day", ProgressionData.get(smith.server).day());
        tag.put("Futatsuna", own);
        return stack;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ================================================================ 贈る

    /** 贈れるか（理由のキー。贈れるなら null）。 */
    @Nullable
    public static String refuseGift(ServerPlayer giver, ServerPlayer target) {
        if (giver == target || giver.getUUID().equals(target.getUUID())) {
            return "message.amemaru.futatsuna.self";
        }
        Ledger ledger = Ledger.get(giver.server);
        if (ledger.gifted()) {
            return "message.amemaru.futatsuna.gifted";
        }
        PlayerData data = PlayerDataCapability.get(target).orElse(null);
        if (data == null || data.getCombatJob() == null || !FORMS.containsKey(data.getCombatJob())) {
            return "message.amemaru.futatsuna.no_job";
        }
        return null;
    }

    /**
     * 贈る：贈る前の剣を、相手の戦う職業の形に打ち上げて渡す（贈られた人が持ち主。そのあとは取引できない）。渡したら true。
     * {@code blade} は贈る人の持っている剣（使うと消える）。
     */
    public static boolean gift(ServerPlayer giver, ServerPlayer target, ItemStack blade) {
        String why = refuseGift(giver, target);
        if (why != null) {
            giver.displayClientMessage(Component.translatable(why, target.getDisplayName()).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        PlayerData data = PlayerDataCapability.get(target).orElseThrow();
        ResourceLocation formId = FORMS.get(data.getCombatJob());
        ItemStack form = form(formId, giver, target);
        if (form.isEmpty()) {
            return false;
        }
        MinecraftServer server = giver.server;
        int day = ProgressionData.get(server).day();
        Ledger.get(server).gift(target, formId, day);
        StoryState.get(server).add(GIFTED);
        data.getStory().add(OWNER_FLAG);
        blade.shrink(1);
        give(target, form.copy());
        ModNetwork.sendTo(target, new SpecialMomentS2C(SpecialMomentS2C.Kind.RARE_DROP, form));
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.futatsuna.gifted_all", giver.getDisplayName(),
                target.getDisplayName()), AnnouncementS2C.Kind.STORY);
        target.displayClientMessage(Component.translatable("message.amemaru.futatsuna.received", giver.getDisplayName())
                .withStyle(ChatFormatting.GOLD), false);
        ServerLevel level = target.serverLevel();
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2F, 0.8F);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.6F);
        Vec3 from = giver.position().add(0.0, 1.2, 0.0);
        Vec3 to = target.position().add(0.0, 1.2, 0.0);
        for (int i = 0; i <= 12; i++) {
            Vec3 p = from.lerp(to, i / 12.0);
            level.sendParticles(i % 2 == 0 ? SILVER : BLUE, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }
        AmemaruMod.LOGGER.info("[amemaru] {} gave the Futatsuna to {} ({})", giver.getGameProfile().getName(),
                target.getGameProfile().getName(), formId);
        return true;
    }

    /** 剣の形を打ち上げる（ユニーク・数値は決まった値・取引できない・刻まれた名前）。 */
    public static ItemStack form(ResourceLocation formId, ServerPlayer smith, ServerPlayer owner) {
        Item item = ForgeRegistries.ITEMS.getValue(formId);
        if (item == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        EquipmentDefs.Snapshot snapshot = EquipmentDefs.server();
        EquipmentDef def = snapshot.get(stack);
        if (def != null) {
            GearData.roll(stack, def, snapshot.rules(), smith.getRandom(), Rarity.UNIQUE, false, smith);
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(GearData.BOUND, true);
        CompoundTag own = new CompoundTag();
        Ledger ledger = Ledger.get(smith.server);
        own.putString("smith", ledger.smithName().isEmpty() ? smith.getGameProfile().getName() : ledger.smithName());
        own.putString("owner", owner.getGameProfile().getName());
        own.putInt("day", ProgressionData.get(smith.server).day());
        tag.put("Futatsuna", own);
        return stack;
    }

    // ================================================================ 名工の一打（エミルの金槌）

    /** 持ち物に、エミルの金槌があるか。 */
    public static boolean hasHammer(ServerPlayer player) {
        Item hammer = ForgeRegistries.ITEMS.getValue(HAMMER);
        if (hammer == null) {
            return false;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(hammer)) {
                return true;
            }
        }
        return player.getOffhandItem().is(hammer);
    }

    /** 名工の一打：武器を作るとき、「大成功」の確率に足す（%。エミルの金槌を持っていなければ0）。 */
    public static double greatBonus(ServerPlayer player, WorkshopType type) {
        if (type != WorkshopType.WEAPON || !hasHammer(player)) {
            return 0.0;
        }
        // 12月7日（その19の3の6）：共鳴の段階で、名工の一打が強まる
        return HAMMER_GREAT_BONUS * jp.amemaru.lostconnection.equipment.UniqueResonance.power(hammerOf(player));
    }

    /** 持ち物の金槌（なければ空）。 */
    public static ItemStack hammerOf(ServerPlayer player) {
        Item hammer = ForgeRegistries.ITEMS.getValue(HAMMER);
        if (hammer == null) {
            return ItemStack.EMPTY;
        }
        if (player.getOffhandItem().is(hammer)) {
            return player.getOffhandItem();
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(hammer)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** 名工の一打：武器を作ったとき、青い火花が散る。 */
    public static void hammerSparks(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.1, player.getZ(), 16, 0.35, 0.3, 0.35, 0.15);
        level.sendParticles(BLUE, player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.35, 0.3, 0.35, 0.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.4F, 1.8F);
    }

    // ================================================================ 会話の文・管理者

    /** 会話の文の {futatsuna_smith}・{futatsuna_owner} を、台帳の名前に直す。 */
    public static String fill(MinecraftServer server, String text) {
        if (!text.contains("{futatsuna_")) {
            return text;
        }
        Ledger ledger = Ledger.get(server);
        return text.replace("{futatsuna_smith}", ledger.smithName().isEmpty() ? "？？？" : ledger.smithName())
                .replace("{futatsuna_owner}", ledger.ownerName().isEmpty() ? "？？？" : ledger.ownerName());
    }

    /** 管理者・自動テスト：台帳とサーバー全体のフラグを消し、二人打ちをやめる。 */
    public static void reset(MinecraftServer server) {
        for (Session session : new ArrayList<>(SESSIONS.values())) {
            end(server, session, false, null);
        }
        SESSIONS.clear();
        Ledger.get(server).clear();
        StoryState.get(server).remove(FORGED);
        StoryState.get(server).remove(GIFTED);
    }

    /** 二人打ちのようす（管理者）。 */
    public static List<String> describe(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        List<String> out = new ArrayList<>();
        out.add(ledger.forged() ? "打った人：" + ledger.smithName() + "（" + ledger.forgedDay() + "日目）" : "まだ打たれていない");
        out.add(ledger.gifted() ? "持ち主：" + ledger.ownerName() + "（" + ledger.ownerForm() + "）" : "まだ贈られていない");
        for (Session session : SESSIONS.values()) {
            out.add("二人打ち中：" + session.player + " " + session.stage + " 刻み " + session.carved + "/" + NEED + " 拍 " + session.strikes);
        }
        return out;
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Session session = SESSIONS.get(player.getUUID());
            if (session != null) {
                end(player.server, session, false, null);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (Session session : new ArrayList<>(SESSIONS.values())) {
            end(event.getServer(), session, false, null);
        }
        SESSIONS.clear();
    }
}
