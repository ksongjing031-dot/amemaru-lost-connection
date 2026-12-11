package jp.amemaru.lostconnection.raid;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.core.registry.ModBlocks;
import jp.amemaru.lostconnection.core.registry.ModItems;
import jp.amemaru.lostconnection.enemy.AmemaruMob;
import jp.amemaru.lostconnection.enemy.EnemyDef;
import jp.amemaru.lostconnection.enemy.raid.LampSnuffer;
import jp.amemaru.lostconnection.enemy.raid.LostHerald;
import jp.amemaru.lostconnection.enemy.raid.MistArcher;
import jp.amemaru.lostconnection.enemy.raid.RaidEnemy;
import jp.amemaru.lostconnection.guild.GuildState;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.job.HealService;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.RaidS2C;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.player.DownHandler;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 街の襲撃（Phase 8。Phase 0-A 15章「街の襲撃イベント」・Phase 0-B 4.2「TownRaidEvent：街の襲撃（波と結界の耐久）」）。
 *
 * <p>0-A の決まり：結界は人々の糸で保たれている。ロストの波が強まると結界が揺らぎ、魔物が入り込む。物語に合わせた3回
 * （9・14・18日目の夜）と、管理者のコマンド（{@code event start town_raid}。始める前に、全員の画面に予告とカウントダウン）。
 * 15分間、大結晶の耐久を守りきれば勝ち。輝き段階＝結界の強さで、敵の数と強さが変わる。役割は、戦う（城壁の外と街路）・
 * 結界の柱を修理する（しゃがんで修理、戦闘不要。柱は街の8本）・物資を運ぶ（回復薬を前線の箱へ）・灯をともす（暗くなった街路の
 * 結晶灯をつけると、敵が湧きにくくなる）。報酬は全員に記念品とCP、役割ごとの貢献上位に称号。失敗したら、大結晶の輝きが一晩だけ
 * 一段下がる（翌朝戻る）。重い罰は与えない。輝き段階5・9で、襲撃時の結界の耐久+20%・+40%。段階2から、結界が塔前広場まで
 * 広がる。</p>
 *
 * <p>【補完】の仕組み（数は {@code events/town_raid_*.json}、場所は {@code raid_city/conelia.json}）：</p>
 * <ul>
 *   <li>外の軍勢：塔前広場の北のはし（塔の門の前の白い霧）から、波ごとに現れ、北門から塔の道を下って、北の柱と大結晶へ。
 *       結界が塔前広場まで届いている（段階2から）と、広場の中では結界に押されて遅くなる</li>
 *   <li>街路の入り込み：消えた結晶灯のそばから、決まった間ごとに少しずつ入り込む（近くにともった灯が多いほど入り込みにくい）。
 *       灯消しは、ともった灯を消してまわる。灯は右クリックで、少しの間そばにいるとともる</li>
 *   <li>柱：敵に叩かれると削れ、0で折れる（頭の光が消え、大結晶をじわじわ削る）。しゃがんで直すと戻り、決まった耐久で立ち直る。
 *       直している人は、柱の光に守られて受けるダメージが減る</li>
 *   <li>物資：大結晶の前の「ギルドの補給所」で荷を受け取り、前線の箱へ入れる。箱を右クリックすると、回復薬でHPとMPが戻る</li>
 *   <li>最後の波の頭（白い角笛の旗手）を倒すと、外の軍勢が散り、大結晶の光が少し戻る</li>
 *   <li>襲撃の間に倒れたときの代価と衰弱は、ふだんどおり（0-A の決まり）。襲撃の間だけなくす案は【提案】（docs/phase8_raid.md）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TownRaidEvent {
    /** 催しの名前（{@code event start town_raid}）。 */
    public static final String EVENT_ID = "town_raid";
    /** 襲撃に加わっているとみなす、中央広場の真ん中からの距離（城壁の外の塔前広場まで）。 */
    public static final double CITY_RADIUS = 160.0;
    /** 外の軍勢が待つ所（霧の射手）。 */
    private static final List<String> HOLD_NODES = List.of("north_gate", "tower_1", "north_3");
    /** 役割（上位の称号と、画面の名前）。 */
    public static final List<String> ROLES = List.of("fight", "repair", "carry", "light");

    @Nullable
    private static Raid raid;
    @Nullable
    private static BlockPos testOrigin;
    /** 自動テスト：ワールドに入っていない人（FakePlayer）も、街にいる人として数える。 */
    private static final List<ServerPlayer> testPlayers = new ArrayList<>();

    private TownRaidEvent() {
    }

    // ================================================================ 状態

    enum Phase {
        COUNTDOWN, RUNNING
    }

    static final class PillarState {
        final RaidCity.Pillar def;
        final BlockPos head;
        double hp;
        boolean broken;

        PillarState(RaidCity.Pillar def, BlockPos head, double hp) {
            this.def = def;
            this.head = head;
            this.hp = hp;
        }
    }

    static final class BoxState {
        final RaidCity.Box def;
        final BlockPos pos;
        int stock;
        boolean placed;

        BoxState(RaidCity.Box def, BlockPos pos) {
            this.def = def;
            this.pos = pos;
        }
    }

    /** ひとりの役割の貢献。 */
    public static final class Contribution {
        String name;
        double fight;
        int kills;
        double repair;
        int carry;
        int light;
        int presence;
        double cpRepair;

        Contribution(String name) {
            this.name = name;
        }

        public double fight() {
            return fight;
        }

        public int kills() {
            return kills;
        }

        public double repair() {
            return repair;
        }

        public int carry() {
            return carry;
        }

        public int light() {
            return light;
        }

        public String name() {
            return name;
        }

        double score(String role) {
            return switch (role) {
                case "fight" -> fight;
                case "repair" -> repair;
                case "carry" -> carry;
                default -> light;
            };
        }
    }

    private record Lighting(int lamp, long start) {
    }

    static final class Raid {
        final RaidDef def;
        final RaidCity city;
        final BlockPos origin;
        final ServerLevel level;
        final int number;
        final int seconds;
        Phase phase = Phase.COUNTDOWN;
        long countdownEnd;
        long start;
        double crystal;
        double crystalMax;
        double strength = 1.0;
        int stage = 1;
        final Map<String, PillarState> pillars = new LinkedHashMap<>();
        /** 消える灯の候補（守られた場所を除く、頭のある灯）。 */
        final List<Integer> lamps = new ArrayList<>();
        final Set<Integer> dark = new LinkedHashSet<>();
        /** 灯の柱の (x, z) → 灯の番号（右クリックの判定）。 */
        final Map<Long, Integer> lampColumns = new HashMap<>();
        final Map<String, BoxState> boxes = new LinkedHashMap<>();
        final Map<UUID, Contribution> people = new LinkedHashMap<>();
        final Set<UUID> mobs = new LinkedHashSet<>();
        final Map<UUID, Lighting> lighting = new HashMap<>();
        final Map<UUID, Long> boxCooldown = new HashMap<>();
        int wavesDone;
        long nextFray;
        boolean halfTold;
        boolean lowTold;
        @Nullable
        UUID leader;
        boolean leaderDown;
        boolean capTold;
        int lastCountdown = -1;
        String lineName = "";
        String lineText = "";
        long lineAt = -1L;
        boolean dirty;
        /** 12月7日：最終決戦の白の侵攻（{@link #startInvasion}）。次の波の時刻と、出した波の数。 */
        boolean invasion;
        long nextInvasion;
        int invasionDone;
        /** 12月7日：最終決戦の、教会で祈っている人の数（半秒ごとに数え直す）。 */
        int praying;

        Raid(RaidDef def, RaidCity city, BlockPos origin, ServerLevel level, int number, int seconds) {
            this.def = def;
            this.city = city;
            this.origin = origin;
            this.level = level;
            this.number = number;
            this.seconds = seconds;
        }

        long now() {
            return level.getGameTime();
        }

        int elapsed() {
            return phase == Phase.RUNNING ? (int) ((now() - start) / 20L) : 0;
        }

        Vec3 world(BlockPos local) {
            return Vec3.atBottomCenterOf(origin.offset(local));
        }

        BlockPos abs(BlockPos local) {
            return origin.offset(local);
        }

        Contribution person(ServerPlayer player) {
            return people.computeIfAbsent(player.getUUID(), k -> new Contribution(player.getGameProfile().getName()));
        }
    }

    // ================================================================ 街の記録（TownData の raid）

    private static CompoundTag record(MinecraftServer server) {
        return jp.amemaru.lostconnection.town.TownData.get(server).raid();
    }

    private static void saveRecord(MinecraftServer server, CompoundTag record) {
        jp.amemaru.lostconnection.town.TownData.get(server).setRaid(record);
    }

    /** 自動テスト・管理者：これまでに襲撃した回数（定義ごと）。 */
    public static int heldCount(MinecraftServer server, ResourceLocation id) {
        return record(server).getCompound("held").getInt(id.toString());
    }

    // ================================================================ 読む

    /** 12月7日：襲撃が終わったときの知らせ（最終決戦の「大結晶の防衛」）。 */
    public interface FinishListener {
        void onFinished(MinecraftServer server, RaidDef def, boolean held);
    }

    private static final List<FinishListener> FINISH_LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void onFinish(FinishListener listener) {
        if (!FINISH_LISTENERS.contains(listener)) {
            FINISH_LISTENERS.add(listener);
        }
    }

    /**
     * 12月7日：最終決戦の段階2「白の侵攻」を始める（今の襲撃が「大結晶の防衛」のときだけ）。決まった間ごとに、白の侵攻の波が
     * 来るようになる。始めたら true。
     */
    public static boolean startInvasion(MinecraftServer server) {
        Raid r = raid;
        if (r == null || r.def.finale() == null || r.invasion) {
            return false;
        }
        if (r.phase == Phase.COUNTDOWN) {
            begin(server, r);
        }
        r.invasion = true;
        r.nextInvasion = r.now();
        syncAll(server);
        return true;
    }

    /** 白の侵攻の最中か。 */
    public static boolean invasion() {
        return raid != null && raid.invasion;
    }

    /** 白の侵攻の波を、いくつ出したか。 */
    public static int invasionWaves() {
        return raid == null ? 0 : raid.invasionDone;
    }

    /**
     * 12月7日：NULL の零化の波が、大結晶を打つ（{@code amount} だけ削る。祈りで減らしたあとの量を渡す）。打てたら true
     * （「大結晶の防衛」をしていない・始まる前なら false）。
     */
    public static boolean zeroWave(MinecraftServer server, double amount) {
        Raid r = raid;
        if (r == null || r.def.finale() == null || r.phase != Phase.RUNNING) {
            return false;
        }
        Vec3 c = r.world(BlockPos.containing(r.city.crystal()));
        r.level.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 4.0, c.z, 120, 3.0, 4.0, 3.0, 0.08);
        r.level.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y, c.z, 200, 6.0, 4.0, 6.0, 0.02);
        r.level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 3.0F, 0.6F);
        if (amount > 0.0) {
            damageCrystal(server, r, amount);
        }
        return true;
    }

    /** 12月7日：最終決戦から、街の人の一言を言わせる（{@code zero_wave}・{@code prayer} など。襲撃していなければ何もしない）。 */
    public static void sayLine(String moment) {
        if (raid != null) {
            say(raid, moment, "");
        }
    }

    /** 12月7日：最終決戦の、教会で祈っている人の数（「大結晶の防衛」をしていなければ 0）。 */
    public static int praying() {
        return raid == null || raid.def.finale() == null ? 0 : raid.praying;
    }

    /** 襲撃の最中か（予告のカウントダウンも含む）。 */
    public static boolean running(MinecraftServer server) {
        return raid != null;
    }

    /** 襲撃が始まって、敵が来ている最中か（カウントダウンは含まない）。 */
    public static boolean fighting() {
        return raid != null && raid.phase == Phase.RUNNING;
    }

    @Nullable
    public static RaidDef current() {
        return raid == null ? null : raid.def;
    }

    /** 大結晶の耐久（0〜1。襲撃していなければ -1）。 */
    public static double crystalRatio() {
        return raid == null || raid.crystalMax <= 0 ? -1.0 : raid.crystal / raid.crystalMax;
    }

    public static double crystalMax() {
        return raid == null ? 0.0 : raid.crystalMax;
    }

    /** 柱の耐久（0〜1。ない・建っていない柱は -1）。 */
    public static double pillarRatio(String id) {
        PillarState p = raid == null ? null : raid.pillars.get(id);
        return p == null ? -1.0 : p.hp / raid.def.pillar().hp();
    }

    public static boolean pillarBroken(String id) {
        PillarState p = raid == null ? null : raid.pillars.get(id);
        return p != null && p.broken;
    }

    public static int darkLamps() {
        return raid == null ? 0 : raid.dark.size();
    }

    public static int lampCount() {
        return raid == null ? 0 : raid.lamps.size();
    }

    public static int liveMobs() {
        return raid == null ? 0 : raid.mobs.size();
    }

    public static int boxStock(String id) {
        BoxState box = raid == null ? null : raid.boxes.get(id);
        return box == null ? -1 : box.stock;
    }

    @Nullable
    public static Contribution contribution(UUID who) {
        return raid == null ? null : raid.people.get(who);
    }

    @Nullable
    public static UUID leader() {
        return raid == null ? null : raid.leader;
    }

    /** 自動テスト：街を建てていなくても、ここを中央広場の真ん中として襲撃する（null で戻す）。 */
    public static void setOriginForTest(@Nullable BlockPos origin) {
        testOrigin = origin == null ? null : origin.immutable();
    }

    @Nullable
    static BlockPos origin(MinecraftServer server) {
        if (testOrigin != null) {
            return testOrigin;
        }
        return CityCommands.builtOrigin(server.overworld()).orElse(null);
    }

    /** 自動テスト：ワールドに入っていない人（FakePlayer）を、街にいる人として数える（{@link #clearTestPlayers} で戻す）。 */
    public static void addTestPlayer(ServerPlayer player) {
        if (!testPlayers.contains(player)) {
            testPlayers.add(player);
        }
    }

    public static void clearTestPlayers() {
        testPlayers.clear();
    }

    /** 襲撃のワールドにいる人（自動テストの人も）。 */
    private static List<ServerPlayer> players(Raid r) {
        if (testPlayers.isEmpty()) {
            return r.level.players();
        }
        List<ServerPlayer> out = new ArrayList<>(r.level.players());
        for (ServerPlayer player : testPlayers) {
            if (player.level() == r.level && !out.contains(player)) {
                out.add(player);
            }
        }
        return out;
    }

    /** 入っている人（自動テストの人も）。 */
    @Nullable
    private static ServerPlayer online(MinecraftServer server, UUID id) {
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            for (ServerPlayer test : testPlayers) {
                if (test.getUUID().equals(id)) {
                    return test;
                }
            }
        }
        return player;
    }

    // ================================================================ 始める・終える

    /**
     * 予告して、カウントダウンのあとに始める（{@code def} が null なら、今の進行日に合う襲撃）。{@code minutes} が0なら定義の長さ、
     * {@code countdown} が負なら定義の秒。始められたら true（街がない・もう襲撃している・定義がないときは false）。
     */
    public static boolean start(MinecraftServer server, @Nullable RaidDef def, int minutes, int countdown) {
        if (raid != null) {
            return false;
        }
        BlockPos origin = origin(server);
        RaidCity city = RaidCity.current();
        RaidDef chosen = def != null ? def : RaidDefs.forDay(ProgressionData.currentDay(server));
        if (origin == null || city == null || chosen == null) {
            AmemaruMod.LOGGER.warn("[amemaru][raid] cannot start: origin {} city {} def {}", origin, city != null, chosen != null);
            return false;
        }
        CompoundTag record = record(server);
        int number = record.getCompound("held").getInt(chosen.id().toString()) + 1;
        int seconds = (minutes > 0 ? minutes : chosen.minutes()) * 60;
        Raid r = new Raid(chosen, city, origin, server.overworld(), number, seconds);
        int count = countdown >= 0 ? countdown : chosen.countdownSeconds();
        r.countdownEnd = r.now() + count * 20L;
        raid = r;
        record.putBoolean("active", true);
        record.putString("id", chosen.id().toString());
        saveRecord(server, record);
        // 12月7日：最終決戦の「大結晶の防衛」は、カウントダウンなしで始まり、本隊が戦いを終えるまで続く
        ProgressionService.broadcast(server, chosen.finale() != null
                ? Component.translatable("message.amemaru.raid.announce_finale", chosen.name())
                : Component.translatable("message.amemaru.raid.announce", chosen.name(), count, seconds / 60), AnnouncementS2C.Kind.EVENT);
        if (count > 0) {
            titleAll(server, Component.translatable("message.amemaru.raid.announce_title").withStyle(ChatFormatting.AQUA),
                    Component.translatable("message.amemaru.raid.announce_sub", chosen.name(), count));
        }
        say(r, "announce", "");
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (chosen.finale() == null || player.level() == server.overworld()) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.0F, 0.6F);
            }
        }
        // 物語の演出（霧が流れこむ）：予告のカウントダウンの間に、街にいる人の画面で流す（塔の中で戦っている人は止めない）
        StoryEventManager.triggerRaid(server, "raid_start", chosen.id(), near(server.overworld(), origin));
        AmemaruMod.LOGGER.info("[amemaru][raid] {} #{} announced ({} s, starts in {} s)", chosen.id(), number, seconds, count);
        if (count <= 0) {
            begin(server, r);
        }
        syncAll(server);
        return true;
    }

    /** 取りやめる（報酬なし）。やっていなければ false。 */
    public static boolean cancel(MinecraftServer server) {
        if (raid == null) {
            return false;
        }
        Raid r = raid;
        cleanup(server, r);
        raid = null;
        ProgressionService.broadcast(server, Component.translatable("message.amemaru.raid.cancelled", r.def.name()), AnnouncementS2C.Kind.EVENT);
        syncAll(server);
        AmemaruMod.LOGGER.info("[amemaru][raid] {} #{} cancelled", r.def.id(), r.number);
        return true;
    }

    /** 管理者・自動テスト：今すぐ終える（守りきった・破られた。報酬あり）。 */
    public static boolean finishNow(MinecraftServer server, boolean held) {
        if (raid == null) {
            return false;
        }
        if (raid.phase == Phase.COUNTDOWN) {
            begin(server, raid);
        }
        finish(server, raid, held);
        return true;
    }

    /** カウントダウンが終わった：灯と柱と箱を整えて、始める。 */
    private static void begin(MinecraftServer server, Raid r) {
        r.phase = Phase.RUNNING;
        r.start = r.now();
        ServerLevel level = r.level;
        // 柱（建っているものだけ。古い街の形で建っていない柱は使わない）
        for (RaidCity.Pillar p : r.city.pillars()) {
            BlockPos head = r.abs(p.head());
            BlockState state = level.getBlockState(head);
            if (state.is(Blocks.SEA_LANTERN) || state.is(Blocks.TINTED_GLASS)) {
                if (state.is(Blocks.TINTED_GLASS)) {
                    level.setBlock(head, Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
                }
                r.pillars.put(p.id(), new PillarState(p, head, r.def.pillar().hp()));
            }
        }
        if (r.pillars.size() < r.city.pillars().size()) {
            AmemaruMod.LOGGER.warn("[amemaru][raid] only {} of {} barrier pillars stand (rebuild the city to add the rest)", r.pillars.size(),
                    r.city.pillars().size());
            for (ServerPlayer op : server.getPlayerList().getPlayers()) {
                if (op.hasPermissions(2)) {
                    op.sendSystemMessage(Component.translatable("message.amemaru.raid.pillars_missing", r.pillars.size(), r.city.pillars().size())
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        }
        // 灯（頭のある灯。守られた場所は消えない）
        for (RaidCity.Lamp lamp : r.city.lamps()) {
            BlockPos head = r.abs(lamp.head());
            BlockState state = level.getBlockState(head);
            if (!state.is(Blocks.SEA_LANTERN) && !state.is(Blocks.TINTED_GLASS)) {
                continue;
            }
            if (state.is(Blocks.TINTED_GLASS)) {
                level.setBlock(head, Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
            }
            r.lampColumns.put(column(head.getX(), head.getZ()), lamp.index());
            if (!r.def.lamp().protectedAreas().contains(lamp.area())) {
                r.lamps.add(lamp.index());
            }
        }
        // 前線の箱と補給所
        for (RaidCity.Box box : r.city.boxes()) {
            BoxState state = new BoxState(box, r.abs(box.pos()));
            state.stock = box.depot() ? 0 : r.def.supply().startStock();
            BlockState here = level.getBlockState(state.pos);
            if (here.isAir() || here.canBeReplaced()) {
                level.setBlock(state.pos, ModBlocks.RAID_CRATE.get().defaultBlockState()
                        .setValue(RaidCrateBlock.DEPOT, box.depot()), Block.UPDATE_ALL);
                state.placed = true;
            } else if (here.is(ModBlocks.RAID_CRATE.get())) {
                state.placed = true;
            } else {
                AmemaruMod.LOGGER.warn("[amemaru][raid] {} at {} is blocked by {} (not placed)", box.id(), state.pos, here);
            }
            r.boxes.put(box.id(), state);
        }
        // 大結晶の耐久（段階5・9で+20%・+40%）と、敵の強さ（段階が高いほど弱い）
        r.stage = ConnectionService.stage(server);
        r.crystalMax = r.def.crystalDurability() * (1.0 + ConnectionService.barrierBonusPercent(server) / 100.0);
        r.crystal = r.crystalMax;
        r.strength = r.def.scaling().strengthAt(r.stage);
        // はじめに消える灯
        darken(r, (int) Math.round(r.lamps.size() * r.def.lamp().startDark()), null);
        r.nextFray = r.start + r.def.frays().intervalSeconds() * 20L;
        r.dirty = true;
        persist(server, r);
        titleAll(server, Component.literal(r.def.name()).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), r.def.finale() != null
                ? Component.translatable("message.amemaru.raid.start_sub_finale")
                : Component.translatable("message.amemaru.raid.start_sub", r.seconds / 60));
        hornAll(server, 1.0F);
        say(r, "start", "");
        AmemaruMod.LOGGER.info("[amemaru][raid] {} #{} began (stage {}, crystal {}, strength {}, {} pillars, {} lamps)", r.def.id(), r.number,
                r.stage, Math.round(r.crystalMax), String.format(Locale.ROOT, "%.2f", r.strength), r.pillars.size(), r.lamps.size());
    }

    /** 終える（守りきった・破られた）：片づけて、報酬と記録と物語。 */
    private static void finish(MinecraftServer server, Raid r, boolean held) {
        double ratio = r.crystalMax > 0 ? Math.max(0.0, r.crystal / r.crystalMax) : 0.0;
        cleanup(server, r);
        raid = null;
        int day = ProgressionData.currentDay(server);
        // 加わった人（何か働いた人と、街に決まった秒数いた人）
        List<Map.Entry<UUID, Contribution>> joined = new ArrayList<>();
        for (Map.Entry<UUID, Contribution> e : r.people.entrySet()) {
            Contribution c = e.getValue();
            if (c.fight > 0 || c.repair > 0 || c.carry > 0 || c.light > 0 || c.presence >= r.def.rewards().presenceSeconds() * 20) {
                joined.add(e);
            }
        }
        UUID eventKey = UUID.nameUUIDFromBytes(("amemaru-town-raid:" + r.def.id() + ":" + r.number).getBytes(StandardCharsets.UTF_8));
        CompoundTag record = record(server);
        ListTag owed = record.getList("owed", Tag.TAG_COMPOUND);
        for (Map.Entry<UUID, Contribution> e : joined) {
            ConnectionService.awardLater(server, e.getKey(), ConnectionActions.EVENT_JOIN, eventKey, 1);
            ServerPlayer player = online(server, e.getKey());
            if (player != null) {
                giveBadge(player, r.def, r.number, held, day);
            } else {
                CompoundTag one = new CompoundTag();
                one.putUUID("who", e.getKey());
                one.putString("raid", r.def.id().toString());
                one.putInt("number", r.number);
                one.putBoolean("held", held);
                one.putInt("day", day);
                owed.add(one);
            }
        }
        record.put("owed", owed);
        // 役割ごとの上位（称号「街の守り手」）
        Map<String, List<String>> tops = new LinkedHashMap<>();
        for (String role : ROLES) {
            List<Map.Entry<UUID, Contribution>> ranked = new ArrayList<>(r.people.entrySet());
            ranked.removeIf(e -> e.getValue().score(role) < minimum(r.def, role));
            ranked.sort(Comparator.comparingDouble((Map.Entry<UUID, Contribution> e) -> e.getValue().score(role)).reversed());
            List<String> names = new ArrayList<>();
            for (int i = 0; i < Math.min(r.def.rewards().topPerRole(), ranked.size()); i++) {
                UUID who = ranked.get(i).getKey();
                names.add(ranked.get(i).getValue().name);
                ServerPlayer player = online(server, who);
                if (player != null) {
                    TitleService.onEvent(player, "raid_defense_top");
                } else {
                    CompoundTag pending = new CompoundTag();
                    pending.putString("type", "event");
                    pending.putString("event", "raid_defense_top");
                    GuildState.get(server).addPending(who, pending);
                }
            }
            tops.put(role, names);
        }
        // 記録・物語の印・失敗の罰（一晩だけ一段下がる）
        CompoundTag heldCount = record.getCompound("held");
        heldCount.putInt(r.def.id().toString(), r.number);
        record.put("held", heldCount);
        ListTag history = record.getList("history", Tag.TAG_COMPOUND);
        CompoundTag one = new CompoundTag();
        one.putString("raid", r.def.id().toString());
        one.putInt("number", r.number);
        one.putBoolean("held", held);
        one.putInt("day", day);
        one.putDouble("crystal", ratio);
        one.putLong("at", System.currentTimeMillis());
        one.putInt("people", joined.size());
        history.add(one);
        record.put("history", history);
        saveRecord(server, record);
        StoryState story = StoryState.get(server);
        if (r.def.flags().done() != null) {
            story.add(r.def.flags().done());
        }
        ResourceLocation flag = held ? r.def.flags().held() : r.def.flags().failed();
        if (flag != null) {
            story.add(flag);
        }
        boolean finaleDefense = r.def.finale() != null;
        // 12月7日：最終決戦の「大結晶の防衛」は、破られても輝きを下げない（本隊の加護が弱まる。FinaleService）
        if (!held && !finaleDefense) {
            ConnectionService.dimUntilMorning(server);
        }
        String pct = String.format(Locale.ROOT, "%d", Math.round(ratio * 100.0));
        GuildState.get(server).chronicle(day, System.currentTimeMillis(), held ? "chronicle.amemaru.town_raid_held" : "chronicle.amemaru.town_raid_failed",
                List.of(String.valueOf(r.number), r.def.name(), pct, String.valueOf(joined.size())));
        // 知らせ（結果と、役割ごとの上位）
        Component result = held ? Component.translatable("message.amemaru.raid.held", r.def.name(), pct)
                : Component.translatable("message.amemaru.raid.failed", r.def.name());
        ProgressionService.broadcast(server, result, AnnouncementS2C.Kind.EVENT);
        for (String role : ROLES) {
            List<String> names = tops.get(role);
            server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.top",
                    Component.translatable("raid.amemaru.role." + role), names.isEmpty() ? "―" : String.join("・", names))
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        if (!held && !finaleDefense) {
            server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.dimmed").withStyle(ChatFormatting.GRAY),
                    false);
        }
        say(r, held ? "held" : "failed", "");
        for (FinishListener listener : FINISH_LISTENERS) {
            listener.onFinished(server, r.def, held);
        }
        if (finaleDefense) {
            // 最終決戦のさなかなので、題と結果の画面と場面は出さない（本隊の画面をふさがない。結果はチャットと決戦の札で）
            syncAll(server);
            AmemaruMod.LOGGER.info("[amemaru][raid] {} #{} {} (crystal {}%, {} joined)", r.def.id(), r.number, held ? "held" : "failed", pct,
                    joined.size());
            return;
        }
        titleAll(server, Component.translatable(held ? "message.amemaru.raid.held_title" : "message.amemaru.raid.failed_title")
                        .withStyle(held ? ChatFormatting.GOLD : ChatFormatting.GRAY),
                Component.translatable(held ? "message.amemaru.raid.held_sub" : "message.amemaru.raid.failed_sub", pct));
        StoryEventManager.triggerRaid(server, held ? "raid_held" : "raid_failed", r.def.id(), near(r.level, r.origin));
        // 画面：結果（しばらく出す）
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("on", false);
        tag.putString("phase", "ended");
        tag.putString("name", r.def.name());
        tag.putInt("number", r.number);
        tag.putBoolean("held", held);
        tag.putDouble("crystal", ratio);
        CompoundTag topTag = new CompoundTag();
        tops.forEach((role, names) -> {
            ListTag list = new ListTag();
            names.forEach(n -> list.add(StringTag.valueOf(n)));
            topTag.put(role, list);
        });
        tag.put("tops", topTag);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            CompoundTag mine = tag.copy();
            Contribution c = r.people.get(player.getUUID());
            if (c != null) {
                mine.put("mine", mineTag(c));
            }
            ModNetwork.sendTo(player, new RaidS2C(mine));
        }
        AmemaruMod.LOGGER.info("[amemaru][raid] {} #{} {} (crystal {}%, {} joined)", r.def.id(), r.number, held ? "held" : "failed", pct,
                joined.size());
    }

    private static double minimum(RaidDef def, String role) {
        return switch (role) {
            case "fight" -> def.rewards().minFight();
            case "repair" -> def.rewards().minRepair();
            case "carry" -> def.rewards().minCarry();
            default -> def.rewards().minLight();
        };
    }

    /** 片づけ：敵を霧に戻し、灯と柱の頭を戻し、箱をしまい、荷を消す。 */
    private static void cleanup(MinecraftServer server, Raid r) {
        ServerLevel level = r.level;
        for (UUID id : r.mobs) {
            Entity e = level.getEntity(id);
            if (e != null) {
                level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 10, 0.3, 0.5, 0.3, 0.02);
                e.discard();
            }
        }
        r.mobs.clear();
        for (int index : r.dark) {
            RaidCity.Lamp lamp = r.city.lamps().get(index);
            setHead(level, r.abs(lamp.head()), true);
        }
        r.dark.clear();
        for (PillarState p : r.pillars.values()) {
            setHead(level, p.head, true);
        }
        for (BoxState box : r.boxes.values()) {
            if (box.placed && level.getBlockState(box.pos).is(ModBlocks.RAID_CRATE.get())) {
                level.setBlock(box.pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
            box.placed = false;
        }
        r.lighting.clear();
        List<ServerPlayer> everyone = new ArrayList<>(server.getPlayerList().getPlayers());
        testPlayers.stream().filter(p -> !everyone.contains(p)).forEach(everyone::add);
        for (ServerPlayer player : everyone) {
            removePacks(player);
        }
        CompoundTag record = record(server);
        record.putBoolean("active", false);
        record.remove("dark");
        record.remove("pillars");
        record.remove("crates");
        saveRecord(server, record);
    }

    private static void setHead(ServerLevel level, BlockPos head, boolean lit) {
        BlockState state = level.getBlockState(head);
        if (lit && state.is(Blocks.TINTED_GLASS)) {
            level.setBlock(head, Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        } else if (!lit && state.is(Blocks.SEA_LANTERN)) {
            level.setBlock(head, Blocks.TINTED_GLASS.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** 消した灯・折れた柱の頭・置いた箱の場所を、街の記録に残す（サーバーが止まっても戻せるように）。 */
    private static void persist(MinecraftServer server, Raid r) {
        if (!r.dirty) {
            return;
        }
        r.dirty = false;
        CompoundTag record = record(server);
        ListTag dark = new ListTag();
        for (int index : r.dark) {
            dark.add(posTag(r.abs(r.city.lamps().get(index).head())));
        }
        ListTag pillars = new ListTag();
        for (PillarState p : r.pillars.values()) {
            pillars.add(posTag(p.head));
        }
        ListTag crates = new ListTag();
        for (BoxState box : r.boxes.values()) {
            if (box.placed) {
                crates.add(posTag(box.pos));
            }
        }
        record.put("dark", dark);
        record.put("pillars", pillars);
        record.put("crates", crates);
        saveRecord(server, record);
    }

    private static IntArrayTag posTag(BlockPos pos) {
        return new IntArrayTag(new int[]{pos.getX(), pos.getY(), pos.getZ()});
    }

    private static BlockPos fromTag(Tag tag) {
        int[] a = ((IntArrayTag) tag).getAsIntArray();
        return new BlockPos(a[0], a[1], a[2]);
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
    private static final Perf.Key PERF_TICK = Perf.key(TownRaidEvent.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || raid == null) {
            return;
        }
        MinecraftServer server = event.getServer();
        Raid r = raid;
        long now = r.now();
        if (r.phase == Phase.COUNTDOWN) {
            int left = (int) Math.ceil((r.countdownEnd - now) / 20.0);
            if (left != r.lastCountdown && left > 0 && (left <= 5 || left == 10 || left == 30)) {
                r.lastCountdown = left;
                if (left <= 5) {
                    titleAll(server, Component.literal(String.valueOf(left)).withStyle(ChatFormatting.AQUA), Component.empty());
                } else {
                    server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.countdown", r.def.name(), left)
                            .withStyle(ChatFormatting.AQUA), false);
                }
            }
            if (now >= r.countdownEnd) {
                begin(server, r);
                syncAll(server);
            } else if (now % 20 == 0) {
                syncAll(server);
            }
            return;
        }
        if (now % 10 == 0) {
            step(server, r);
            if (raid == null) {
                return;
            }
        }
        if (now % 20 == 5) {
            persist(server, r);
            syncAll(server);
        }
    }

    /** 半秒ごと：波・入り込み・削り・直し・灯・時間。 */
    static void step(MinecraftServer server, Raid r) {
        ServerLevel level = r.level;
        int elapsed = r.elapsed();
        // 1. 外の軍勢の波
        while (r.wavesDone < r.def.waves().size() && r.def.waves().get(r.wavesDone).at() <= elapsed) {
            spawnWave(server, r, r.def.waves().get(r.wavesDone), r.wavesDone);
            r.wavesDone++;
        }
        // 1b. 12月7日：最終決戦の白の侵攻の波（FinaleService が始める）
        RaidDef.Finale fin = r.def.finale();
        if (fin != null && r.invasion && r.now() >= r.nextInvasion) {
            RaidDef.Wave wave = fin.invasionWaves().get(r.invasionDone % fin.invasionWaves().size());
            spawnWave(server, r, wave, -1 - r.invasionDone);
            r.invasionDone++;
            r.nextInvasion = r.now() + fin.invasionInterval() * 20L;
        }
        // 2. 消えた灯からの入り込み
        if (r.now() >= r.nextFray) {
            r.nextFray = r.now() + r.def.frays().intervalSeconds() * 20L;
            fray(server, r);
        }
        // 3. 敵：生きているか・塔前広場の結界・柱と大結晶の削り
        boolean plazaBarrier = ConnectionService.plazaInBarrier(server);
        double crystalLoss = 0.0;
        Map<String, Double> pillarLoss = new HashMap<>();
        List<UUID> gone = new ArrayList<>();
        for (UUID id : r.mobs) {
            Entity e = level.getEntity(id);
            if (!(e instanceof RaidEnemy mob) || !mob.isAlive()) {
                gone.add(id);
                continue;
            }
            if (plazaBarrier && mob.outside()) {
                Vec3 local = mob.position().subtract(Vec3.atLowerCornerOf(r.origin));
                if (r.city.inPlazaBarrier(local.x, local.z)) {
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
                    if (mob.tickCount % 20 < 10) {
                        level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(), 1, 0.3, 0.4, 0.3,
                                0.0);
                    }
                }
            }
            if (!mob.atObjective() || mob.getTarget() != null) {
                continue;
            }
            EnemyDef def = mob.def();
            if (def == null) {
                continue;
            }
            if (mob.objective() == RaidEnemy.Objective.PILLAR) {
                pillarLoss.merge(mob.objectiveKey(), def.behavior("pillar_wear", 1.0) * r.strength * 0.5, Double::sum);
            } else if (mob.objective() == RaidEnemy.Objective.CRYSTAL) {
                crystalLoss += def.behavior("crystal_wear", 2.0) * r.strength * 0.5;
            }
        }
        gone.forEach(r.mobs::remove);
        pillarLoss.forEach((id, loss) -> damagePillar(server, r, id, loss));
        // 4. 折れた柱が、大結晶をじわじわ削る
        long broken = r.pillars.values().stream().filter(p -> p.broken).count();
        crystalLoss += broken * r.def.pillar().crystalDrain() * 0.5;
        if (crystalLoss > 0) {
            damageCrystal(server, r, crystalLoss);
            if (raid == null) {
                return;
            }
        }
        // 5. しゃがんで柱を直す
        repair(server, r);
        // 5b. 12月7日：最終決戦の、教会の祈り（結界を支える。大結晶が少しずつ戻る）
        if (fin != null) {
            pray(server, r, fin);
        }
        // 6. 灯をともしている人
        tickLighting(server, r);
        // 7. 街にいる人（参加に数える）
        for (ServerPlayer player : players(r)) {
            if (player.isAlive() && !player.isSpectator() && inCity(r, player)) {
                r.person(player).presence += 10;
            }
        }
        // 8. 時間
        if (elapsed >= r.seconds) {
            finish(server, r, true);
        }
    }

    // ================================================================ 敵を出す

    /** 襲撃に加わっている人の数（街と塔前広場にいる人。1から）。 */
    static int participants(Raid r) {
        int n = 0;
        for (ServerPlayer player : players(r)) {
            if (player.isAlive() && !player.isSpectator() && inCity(r, player)) {
                n++;
            }
        }
        return Math.max(1, n);
    }

    static boolean inCity(Raid r, Entity e) {
        if (e.level() != r.level) {
            return false;
        }
        double dx = e.getX() - (r.origin.getX() + 0.5);
        double dz = e.getZ() - (r.origin.getZ() + 0.5);
        return dx * dx + dz * dz <= CITY_RADIUS * CITY_RADIUS && Math.abs(e.getY() - r.origin.getY()) < 48.0;
    }

    /** 街と塔前広場にいる人（物語の演出を見せる人。塔の中や遠くにいる人は止めない）。 */
    private static List<ServerPlayer> near(ServerLevel level, BlockPos origin) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - (origin.getX() + 0.5);
            double dz = player.getZ() - (origin.getZ() + 0.5);
            if (player.isAlive() && !player.isSpectator() && dx * dx + dz * dz <= CITY_RADIUS * CITY_RADIUS
                    && Math.abs(player.getY() - origin.getY()) < 48.0) {
                out.add(player);
            }
        }
        return out;
    }

    private static int cap(Raid r) {
        return r.def.cap().at(participants(r));
    }

    private static boolean full(Raid r) {
        if (r.mobs.size() < cap(r)) {
            return false;
        }
        if (!r.capTold) {
            r.capTold = true;
            AmemaruMod.LOGGER.info("[amemaru][raid] enemy cap {} reached", cap(r));
        }
        return true;
    }

    /** 外の軍勢の波（12月7日：{@code index} が負なら、最終決戦の白の侵攻の波。−1 が1つ目）。 */
    private static void spawnWave(MinecraftServer server, Raid r, RaidDef.Wave wave, int index) {
        RandomSource random = r.level.random;
        int players = participants(r);
        double mul = r.def.scaling().players(players) * r.def.scaling().countAt(r.stage);
        if (wave.leader() != null) {
            say(r, "leader", "");
        } else if (index > 0 || index < 0) {
            say(r, index < 0 ? "invasion" : "wave", "");
        }
        if (index < 0) {
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.raid.invasion_wave", -index),
                    AnnouncementS2C.Kind.EVENT);
            hornAll(server, 0.7F);
        } else if (index > 0) {
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.raid.wave", index + 1, r.def.waves().size()),
                    AnnouncementS2C.Kind.EVENT);
            hornAll(server, 0.9F);
        }
        darken(r, wave.darkLamps(), null);
        int snuffers = wave.snuffers() <= 0 ? 0 : Math.max(1, (int) Math.round(wave.snuffers() * Math.sqrt(mul)));
        for (int i = 0; i < snuffers && !full(r); i++) {
            BlockPos at = r.city.outside().get(random.nextInt(r.city.outside().size()));
            spawn(r, AmemaruMod.id("lamp_snuffer"), r.world(at).add(0.0, 2.0, 0.0), true, "tower_3", List.of());
        }
        for (RaidDef.Spawn spawn : wave.outside()) {
            int count = spawn.count() <= 0 ? 0 : Math.max(1, (int) Math.round(spawn.count() * mul));
            for (int i = 0; i < count && !full(r); i++) {
                BlockPos at = r.city.outside().get(random.nextInt(r.city.outside().size()));
                Vec3 pos = r.world(at).add((random.nextDouble() - 0.5) * 1.5, 0.0, (random.nextDouble() - 0.5) * 1.5);
                spawn(r, spawn.enemy(), pos, true, "tower_3", List.of());
            }
        }
        if (wave.leader() != null) {
            BlockPos at = r.city.outside().get(r.city.outside().size() / 2);
            RaidEnemy leader = spawn(r, wave.leader(), r.world(at), true, "tower_3", List.of());
            if (leader != null) {
                leader.setHpMultiplier(r.strength * r.def.scaling().leader(players));
                leader.setEnemyHp(leader.getEnemyMaxHp());
                r.leader = leader.getUUID();
                // 12月7日：最終決戦の白の侵攻では、頭のいる波がくり返し来る（新しい頭を追う）
                r.leaderDown = false;
                ProgressionService.broadcast(server, Component.translatable("message.amemaru.raid.leader", leader.getDisplayName()),
                        AnnouncementS2C.Kind.EVENT);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru][raid] wave {} ({} players, x{}): {} enemies alive", index + 1, players,
                String.format(Locale.ROOT, "%.2f", mul), r.mobs.size());
    }

    /** 消えた灯のそばから入り込む（近くに人がいる灯だけ。近くにともった灯が多いほど入り込みにくい）。 */
    private static void fray(MinecraftServer server, Raid r) {
        RandomSource random = r.level.random;
        int players = participants(r);
        double near = r.def.frays().nearPlayer();
        List<Integer> candidates = new ArrayList<>();
        for (int index : r.dark) {
            Vec3 spawn = r.world(r.city.lamps().get(index).spawn());
            for (ServerPlayer player : players(r)) {
                if (player.isAlive() && !player.isSpectator() && player.position().distanceToSqr(spawn) <= near * near) {
                    candidates.add(index);
                    break;
                }
            }
        }
        int pulses = r.def.frays().lampsBase() + (int) Math.floor(r.def.frays().lampsPerPlayer() * players);
        double mul = Math.min(2.0, r.def.scaling().players(players) * r.def.scaling().countAt(r.stage));
        for (int k = 0; k < pulses && !candidates.isEmpty() && !full(r); k++) {
            int index = candidates.remove(random.nextInt(candidates.size()));
            RaidCity.Lamp lamp = r.city.lamps().get(index);
            Vec3 spawnAt = r.world(lamp.spawn());
            int lit = 0;
            double radius = r.def.lamp().suppressRadius();
            for (int other : r.lamps) {
                if (!r.dark.contains(other) && r.world(r.city.lamps().get(other).head()).distanceToSqr(spawnAt) <= radius * radius) {
                    lit++;
                }
            }
            if (random.nextDouble() > Math.pow(1.0 - r.def.lamp().suppressFactor(), lit)) {
                continue;
            }
            RaidDef.Group group = pick(r.def.frays().groups(), random);
            int count = Math.max(1, (int) Math.round(group.count() * mul));
            for (int i = 0; i < count && !full(r); i++) {
                Vec3 pos = spawnAt.add((random.nextDouble() - 0.5) * 2.0, 0.0, (random.nextDouble() - 0.5) * 2.0);
                spawn(r, group.enemy(), pos, false, lamp.node(), lamp.route());
            }
            r.level.sendParticles(ParticleTypes.CLOUD, spawnAt.x, spawnAt.y + 1.0, spawnAt.z, 20, 0.8, 0.8, 0.8, 0.02);
            r.level.playSound(null, spawnAt.x, spawnAt.y, spawnAt.z, SoundEvents.SOUL_ESCAPE, SoundSource.HOSTILE, 1.4F, 0.6F);
        }
    }

    private static RaidDef.Group pick(List<RaidDef.Group> groups, RandomSource random) {
        int total = 0;
        for (RaidDef.Group g : groups) {
            total += g.weight();
        }
        int roll = random.nextInt(Math.max(1, total));
        for (RaidDef.Group g : groups) {
            roll -= g.weight();
            if (roll < 0) {
                return g;
            }
        }
        return groups.get(0);
    }

    /**
     * 敵を1体出す（強さの倍率・狙いと道筋）。{@code fromNode} は歩き始める道の点、{@code firstLeg} は点までの曲がり角（入り込む灯の
     * 道筋。中央広場の真ん中からの位置）。出せなければ null。
     */
    @Nullable
    static RaidEnemy spawn(Raid r, ResourceLocation enemy, Vec3 at, boolean outside, String fromNode, List<BlockPos> firstLeg) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(enemy);
        if (type == null || !r.level.isLoaded(BlockPos.containing(at))) {
            return null;
        }
        Entity entity = type.create(r.level);
        if (!(entity instanceof RaidEnemy mob)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        mob.moveTo(at.x, at.y, at.z, r.level.random.nextFloat() * 360.0F, 0.0F);
        mob.setOutside(outside);
        mob.setHome(BlockPos.containing(at));
        r.level.addFreshEntity(mob);
        mob.setHpMultiplier(r.strength);
        mob.setEnemyHp(mob.getEnemyMaxHp());
        mob.setAttackMultiplier(r.strength);
        r.mobs.add(mob.getUUID());
        if (mob instanceof LampSnuffer snuffer) {
            nextLamp(snuffer);
        } else {
            List<Vec3> leg = new ArrayList<>();
            for (BlockPos p : firstLeg) {
                leg.add(r.world(p));
            }
            order(r, mob, fromNode, leg);
        }
        r.level.sendParticles(ParticleTypes.WHITE_ASH, at.x, at.y + 1.0, at.z, 16, 0.4, 0.8, 0.4, 0.0);
        return mob;
    }

    /** 狙いを決めて、道筋をつける（霧の射手は待つ所、ほかは近い柱か大結晶）。 */
    private static void order(Raid r, RaidEnemy mob, String fromNode, List<Vec3> leg) {
        List<Vec3> route = new ArrayList<>(leg);
        if (mob instanceof MistArcher) {
            String hold = mob.outside() ? HOLD_NODES.get(r.level.random.nextInt(HOLD_NODES.size())) : fromNode;
            for (String node : r.city.path(fromNode, hold)) {
                route.add(r.world(r.city.nodes().get(node)));
            }
            mob.setOrders(route, RaidEnemy.Objective.HOLD, hold, null);
            return;
        }
        // いちばん近い、立っている柱（大結晶までの道のりは1.3倍に数えて、柱を先に狙う）
        PillarState best = null;
        double bestLength = r.city.pathLength(fromNode, r.city.crystalNode(fromNode)) * 1.3;
        if (mob instanceof LostHerald) {
            bestLength = 0.0;    // 頭は、まっすぐ大結晶へ
        }
        for (PillarState p : r.pillars.values()) {
            if (p.broken) {
                continue;
            }
            double length = r.city.pathLength(fromNode, p.def.node());
            if (length < bestLength) {
                bestLength = length;
                best = p;
            }
        }
        if (best != null) {
            for (String node : r.city.path(fromNode, best.def.node())) {
                route.add(r.world(r.city.nodes().get(node)));
            }
            for (BlockPos p : best.def.route()) {
                route.add(r.world(p));
            }
            route.add(r.world(best.def.hit()));
            mob.setOrders(route, RaidEnemy.Objective.PILLAR, best.def.id(), Vec3.atCenterOf(best.head.below(4)));
        } else {
            orderToCrystal(r, mob, fromNode, route);
        }
    }

    private static void orderToCrystal(Raid r, RaidEnemy mob, String fromNode, List<Vec3> route) {
        String target = r.city.crystalNode(fromNode);
        for (String node : r.city.path(fromNode, target)) {
            route.add(r.world(r.city.nodes().get(node)));
        }
        Vec3 crystal = r.world(BlockPos.containing(r.city.crystal())).add(0.0, 0.0, 0.0);
        mob.setOrders(route, RaidEnemy.Objective.CRYSTAL, "crystal", crystal);
    }

    /** 戦いのあとで道筋から離れた敵：いちばん近い道の点から、狙いを決め直して歩き直す。 */
    public static void replan(RaidEnemy mob) {
        Raid r = raid;
        if (r == null || r.phase != Phase.RUNNING || mob.level() != r.level) {
            return;
        }
        Vec3 local = mob.position().subtract(Vec3.atLowerCornerOf(r.origin));
        String from = r.city.nearestNode(local);
        List<Vec3> route = new ArrayList<>();
        route.add(r.world(r.city.nodes().get(from)));
        if (mob.objective() == RaidEnemy.Objective.CRYSTAL) {
            orderToCrystal(r, mob, from, route);
        } else {
            order(r, mob, from, route);
        }
    }

    // ================================================================ 柱と大結晶

    private static void damagePillar(MinecraftServer server, Raid r, String id, double amount) {
        PillarState p = r.pillars.get(id);
        if (p == null || p.broken || amount <= 0) {
            return;
        }
        p.hp = Math.max(0.0, p.hp - amount);
        if (r.level.random.nextInt(3) == 0) {
            Vec3 c = Vec3.atCenterOf(p.head.below(3));
            r.level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, 0.4, 1.2, 0.4, 0.05);
            r.level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        if (p.hp > 0) {
            return;
        }
        // 折れた
        p.broken = true;
        setHead(r.level, p.head, false);
        r.dirty = true;
        Vec3 c = Vec3.atCenterOf(p.head);
        r.level.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 40, 0.6, 1.5, 0.6, 0.05);
        r.level.playSound(null, c.x, c.y, c.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
        r.level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2.0F, 0.8F);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.pillar_broken", p.def.name())
                .withStyle(ChatFormatting.RED), false);
        say(r, "pillar_broken", p.def.name());
        // その柱へ向かっていた敵は、大結晶へ
        for (UUID uuid : r.mobs) {
            if (r.level.getEntity(uuid) instanceof RaidEnemy mob && mob.objective() == RaidEnemy.Objective.PILLAR
                    && mob.objectiveKey().equals(id)) {
                List<Vec3> route = new ArrayList<>();
                orderToCrystal(r, mob, p.def.node(), route);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru][raid] pillar {} broke at {}s", id, r.elapsed());
    }

    private static void damageCrystal(MinecraftServer server, Raid r, double amount) {
        r.crystal = Math.max(0.0, r.crystal - amount);
        double ratio = r.crystal / r.crystalMax;
        if (amount >= 0.5 && r.level.random.nextInt(4) == 0) {
            Vec3 c = r.world(BlockPos.containing(r.city.crystal()));
            r.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 8, 1.5, 3.0, 1.5, 0.1);
        }
        if (!r.halfTold && ratio <= 0.5) {
            r.halfTold = true;
            server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.crystal_half").withStyle(ChatFormatting.GOLD),
                    false);
            say(r, "crystal_half", "");
        }
        if (!r.lowTold && ratio <= 0.25) {
            r.lowTold = true;
            server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.crystal_low").withStyle(ChatFormatting.RED),
                    false);
            say(r, "crystal_low", "");
        }
        if (r.crystal <= 0.0) {
            finish(server, r, false);
        }
    }

    /**
     * 12月7日：最終決戦の、教会の祈り（Phase 0-A 17章の支援隊「教会で結界を支える祈り」）【補完】。祈る所（礼拝堂の身廊と内陣）で
     * しゃがんでいる人を数え、満ちる人数までは、ひとりにつき毎秒 {@code restore_per_second} だけ大結晶が戻る。祈った人は「柱を直す」
     * 役に数える。零化の波を防ぐ割合は {@link #praying} を見て、最終決戦が決める。
     */
    private static void pray(MinecraftServer server, Raid r, RaidDef.Finale fin) {
        int count = 0;
        for (ServerPlayer player : players(r)) {
            if (!player.isAlive() || player.isSpectator() || !player.isShiftKeyDown() || player.level() != r.level) {
                continue;
            }
            Vec3 local = player.position().subtract(Vec3.atLowerCornerOf(r.origin));
            if (!fin.inPrayer(local.x, local.y, local.z)) {
                continue;
            }
            count++;
            r.person(player).repair += 0.5;
            if (r.now() % 20 < 10) {
                r.level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.6, player.getZ(), 1, 0.2, 0.3, 0.2, 0.02);
            }
        }
        r.praying = count;
        if (count > 0 && r.phase == Phase.RUNNING && r.crystal < r.crystalMax) {
            r.crystal = Math.min(r.crystalMax, r.crystal + Math.min(count, fin.prayerFull()) * fin.prayerRestore() * 0.5);
        }
    }

    /** しゃがんで柱を直す（そばでしゃがんでいる人の数で速くなる）。 */
    private static void repair(MinecraftServer server, Raid r) {
        RaidDef.PillarRules rules = r.def.pillar();
        for (PillarState p : r.pillars.values()) {
            if (p.hp >= rules.hp()) {
                continue;
            }
            List<ServerPlayer> helpers = repairers(r, p);
            if (helpers.isEmpty()) {
                continue;
            }
            int k = Math.min(helpers.size(), rules.helpersMax());
            double add = Math.min(rules.hp() - p.hp, rules.repairPerSecond() * (1.0 + rules.helperBonus() * (k - 1)) * 0.5);
            p.hp += add;
            double each = add / helpers.size();
            for (ServerPlayer player : helpers) {
                Contribution c = r.person(player);
                c.repair += each;
                c.cpRepair += each;
                if (c.cpRepair >= 10.0) {
                    int times = (int) (c.cpRepair / 10.0);
                    c.cpRepair -= times * 10.0;
                    ConnectionService.award(player, ConnectionActions.RAID_SUPPORT, null, times);
                }
                player.displayClientMessage(Component.translatable("message.amemaru.raid.repairing", p.def.name(),
                        Math.round(p.hp * 100.0 / rules.hp())).withStyle(ChatFormatting.AQUA), true);
            }
            Vec3 c = Vec3.atCenterOf(p.head.below(4));
            r.level.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 3 + k, 0.5, 1.6, 0.5, 0.02);
            if (r.level.random.nextInt(3) == 0) {
                r.level.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
            if (p.broken && p.hp >= rules.standBack()) {
                p.broken = false;
                setHead(r.level, p.head, true);
                r.dirty = true;
                server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.raid.pillar_restored", p.def.name())
                        .withStyle(ChatFormatting.AQUA), false);
                say(r, "pillar_restored", p.def.name());
                r.level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.6F, 1.2F);
            }
        }
    }

    /** 柱のそばでしゃがんでいる人（倒れていない人）。 */
    private static List<ServerPlayer> repairers(Raid r, PillarState p) {
        double radius = r.def.pillar().repairRadius();
        double cx = p.head.getX() + 0.5;
        double cz = p.head.getZ() + 0.5;
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : players(r)) {
            if (!player.isAlive() || player.isSpectator() || !player.isCrouching() || DownHandler.isDown(player)) {
                continue;
            }
            double dx = player.getX() - cx;
            double dz = player.getZ() - cz;
            if (dx * dx + dz * dz <= radius * radius && Math.abs(player.getY() - (p.head.getY() - 7)) < 4.0) {
                out.add(player);
            }
        }
        return out;
    }

    /** 柱を直している人が受けるダメージの倍率（柱の光に守られる。{@code CombatService}）。 */
    public static double incomingMultiplier(ServerPlayer player) {
        Raid r = raid;
        if (r == null || r.phase != Phase.RUNNING || player.level() != r.level || !player.isCrouching()) {
            return 1.0;
        }
        for (PillarState p : r.pillars.values()) {
            if (repairers(r, p).contains(player)) {
                return r.def.pillar().guard();
            }
        }
        return 1.0;
    }

    /** 柱かじりの大かじり。 */
    public static void bigBite(RaidEnemy mob, double amount) {
        Raid r = raid;
        if (r == null || mob.objective() != RaidEnemy.Objective.PILLAR) {
            return;
        }
        damagePillar(mob.getServer(), r, mob.objectiveKey(), amount);
    }

    // ================================================================ 灯

    private static long column(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    /** 灯を消す（{@code count} だけ。ともっている灯から、でたらめに）。 */
    private static void darken(Raid r, int count, @Nullable Integer only) {
        List<Integer> lit = new ArrayList<>();
        for (int index : r.lamps) {
            if (!r.dark.contains(index)) {
                lit.add(index);
            }
        }
        for (int k = 0; k < count && !lit.isEmpty(); k++) {
            int index = only != null ? only : lit.remove(r.level.random.nextInt(lit.size()));
            if (r.dark.add(index)) {
                BlockPos head = r.abs(r.city.lamps().get(index).head());
                setHead(r.level, head, false);
                r.level.sendParticles(ParticleTypes.SMOKE, head.getX() + 0.5, head.getY() + 0.8, head.getZ() + 0.5, 10, 0.2, 0.3, 0.2, 0.02);
                r.dirty = true;
            }
            if (only != null) {
                break;
            }
        }
    }

    /** その灯が、ともっているか（灯消しが見る）。 */
    public static boolean lampLit(String key) {
        Raid r = raid;
        int index = lampIndex(key);
        return r != null && index >= 0 && r.lamps.contains(index) && !r.dark.contains(index);
    }

    private static int lampIndex(String key) {
        try {
            return Integer.parseInt(key);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** 灯消しの次の灯（近くの、ともっていて、ほかの灯消しが狙っていない灯）。見つかったら true。 */
    public static boolean nextLamp(LampSnuffer mob) {
        Raid r = raid;
        if (r == null || r.phase != Phase.RUNNING) {
            return false;
        }
        EnemyDef def = mob.def();
        double range = def == null ? 48.0 : def.behavior("seek_range", 48.0);
        Set<String> taken = new java.util.HashSet<>();
        for (UUID uuid : r.mobs) {
            if (r.level.getEntity(uuid) instanceof LampSnuffer other && other != mob && other.objective() == RaidEnemy.Objective.LAMP) {
                taken.add(other.objectiveKey());
            }
        }
        int best = -1;
        double bestDistance = range * range;
        for (int index : r.lamps) {
            if (r.dark.contains(index) || taken.contains(String.valueOf(index))) {
                continue;
            }
            double d = r.world(r.city.lamps().get(index).head()).distanceToSqr(mob.position());
            if (d < bestDistance) {
                bestDistance = d;
                best = index;
            }
        }
        if (best < 0) {
            return false;
        }
        BlockPos head = r.abs(r.city.lamps().get(best).head());
        mob.setOrders(List.of(), RaidEnemy.Objective.LAMP, String.valueOf(best), Vec3.atCenterOf(head));
        return true;
    }

    /** 灯消しが灯を消した。 */
    public static void snuffLamp(LampSnuffer mob, String key) {
        Raid r = raid;
        int index = lampIndex(key);
        if (r == null || index < 0 || !lampLit(key)) {
            return;
        }
        darken(r, 1, index);
        BlockPos head = r.abs(r.city.lamps().get(index).head());
        for (ServerPlayer player : r.level.getEntitiesOfClass(ServerPlayer.class, new net.minecraft.world.phys.AABB(head).inflate(24.0))) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.snuffed").withStyle(ChatFormatting.GRAY), true);
        }
        r.level.playSound(null, head, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    /** 結晶灯を右クリック：消えていれば、ともし始める。 */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Raid r = raid;
        if (r == null || r.phase != Phase.RUNNING || !(event.getEntity() instanceof ServerPlayer player) || player.level() != r.level
                || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) {
            return;
        }
        BlockPos pos = event.getPos();
        Integer index = r.lampColumns.get(column(pos.getX(), pos.getZ()));
        if (index == null) {
            return;
        }
        BlockPos head = r.abs(r.city.lamps().get(index).head());
        if (pos.getY() > head.getY() || pos.getY() < head.getY() - 4) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (!r.dark.contains(index)) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.lamp_lit").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        Lighting now = r.lighting.get(player.getUUID());
        if (now != null && now.lamp() == index) {
            return;
        }
        r.lighting.put(player.getUUID(), new Lighting(index, r.now()));
        player.displayClientMessage(Component.translatable("message.amemaru.raid.lighting", 0).withStyle(ChatFormatting.YELLOW), true);
        player.level().playSound(null, head, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    private static void tickLighting(MinecraftServer server, Raid r) {
        long now = r.now();
        int needed = (int) Math.round(r.def.lamp().lightSeconds() * 20.0);
        double radius = r.def.lamp().lightRadius();
        for (Map.Entry<UUID, Lighting> e : new ArrayList<>(r.lighting.entrySet())) {
            ServerPlayer player = online(server, e.getKey());
            Lighting lighting = e.getValue();
            BlockPos head = r.abs(r.city.lamps().get(lighting.lamp()).head());
            if (player == null || !player.isAlive() || player.level() != r.level || !r.dark.contains(lighting.lamp())
                    || player.position().distanceToSqr(Vec3.atCenterOf(head.below(3))) > radius * radius) {
                r.lighting.remove(e.getKey());
                if (player != null && r.dark.contains(lighting.lamp())) {
                    player.displayClientMessage(Component.translatable("message.amemaru.raid.lighting_stopped").withStyle(ChatFormatting.GRAY), true);
                }
                continue;
            }
            int done = (int) (now - lighting.start());
            if (done < needed) {
                player.displayClientMessage(Component.translatable("message.amemaru.raid.lighting", Math.min(99, done * 100 / Math.max(1, needed)))
                        .withStyle(ChatFormatting.YELLOW), true);
                r.level.sendParticles(ParticleTypes.FLAME, head.getX() + 0.5, head.getY() + 0.5, head.getZ() + 0.5, 2, 0.15, 0.15, 0.15, 0.0);
                continue;
            }
            r.lighting.remove(e.getKey());
            r.dark.remove(lighting.lamp());
            setHead(r.level, head, true);
            r.dirty = true;
            Contribution c = r.person(player);
            c.light++;
            ConnectionService.award(player, ConnectionActions.RAID_SUPPORT, null, 1);
            player.displayClientMessage(Component.translatable("message.amemaru.raid.lit", c.light).withStyle(ChatFormatting.GOLD), true);
            r.level.sendParticles(ParticleTypes.END_ROD, head.getX() + 0.5, head.getY() + 0.5, head.getZ() + 0.5, 16, 0.3, 0.3, 0.3, 0.05);
            r.level.playSound(null, head, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
    }

    /** 打たれると、灯をともすのが止まる。 */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        Raid r = raid;
        if (r == null || !(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) {
            return;
        }
        if (r.lighting.remove(player.getUUID()) != null) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.lighting_hit").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ================================================================ 物資

    /** 補給所・前線の箱を右クリック（{@link RaidCrateBlock}）。 */
    public static void onCrateUse(ServerPlayer player, BlockPos pos) {
        Raid r = raid;
        if (r == null || r.phase != Phase.RUNNING) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.crate_idle").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        BoxState box = null;
        for (BoxState b : r.boxes.values()) {
            if (b.pos.equals(pos)) {
                box = b;
                break;
            }
        }
        if (box == null) {
            return;
        }
        RaidDef.SupplyRules rules = r.def.supply();
        if (box.def.depot()) {
            if (packCount(player) > 0) {
                player.displayClientMessage(Component.translatable("message.amemaru.raid.pack_have").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            ItemStack pack = new ItemStack(ModItems.SUPPLY_PACK.get());
            if (!player.getInventory().add(pack)) {
                player.displayClientMessage(Component.translatable("message.amemaru.raid.pack_full").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            player.displayClientMessage(Component.translatable("message.amemaru.raid.pack_taken").withStyle(ChatFormatting.GOLD), true);
            player.level().playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 1.0F, 1.0F);
            return;
        }
        if (packCount(player) > 0) {
            takePack(player);
            box.stock = Math.min(rules.maxStock(), box.stock + rules.pack());
            Contribution c = r.person(player);
            c.carry++;
            ConnectionService.award(player, ConnectionActions.RAID_SUPPORT, null, 1);
            player.displayClientMessage(Component.translatable("message.amemaru.raid.delivered", box.def.name(), box.stock).withStyle(ChatFormatting.GOLD),
                    true);
            player.level().playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 1.0F, 1.1F);
            return;
        }
        if (box.stock <= 0) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.box_empty").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long now = r.now();
        Long until = r.boxCooldown.get(player.getUUID());
        if (until != null && now < until) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.box_wait", (until - now + 19) / 20).withStyle(ChatFormatting.GRAY),
                    true);
            return;
        }
        PlayerDataCapability.get(player).ifPresent(data -> {
            HealService.heal(player, data, data.getStats().maxHp() * rules.heal());
            data.setMp(Math.min(data.getStats().maxMp(), data.getMp() + data.getStats().maxMp() * rules.mana()));
        });
        box.stock--;
        r.boxCooldown.put(player.getUUID(), now + rules.cooldownSeconds() * 20L);
        player.displayClientMessage(Component.translatable("message.amemaru.raid.box_drink", box.stock).withStyle(ChatFormatting.GREEN), true);
        player.level().playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 1.0F, 1.1F);
    }

    private static int packCount(ServerPlayer player) {
        int n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.SUPPLY_PACK.get())) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static void takePack(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(ModItems.SUPPLY_PACK.get())) {
                stack.shrink(1);
                return;
            }
        }
    }

    /** 補給の荷を消す（襲撃が終わった・入ったとき襲撃していない）。 */
    static void removePacks(ServerPlayer player) {
        boolean removed = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.SUPPLY_PACK.get())) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
                removed = true;
            }
        }
        if (removed) {
            player.displayClientMessage(Component.translatable("message.amemaru.raid.pack_gone").withStyle(ChatFormatting.GRAY), false);
        }
    }

    // ================================================================ 戦い

    public static void onRaidMobDamaged(RaidEnemy mob, ServerPlayer player, double amount) {
        Raid r = raid;
        if (r == null || !r.mobs.contains(mob.getUUID()) || amount <= 0) {
            return;
        }
        r.person(player).fight += Math.min(amount, mob.getEnemyMaxHp());
    }

    public static void onRaidMobDied(RaidEnemy mob, DamageSource source) {
        Raid r = raid;
        if (r == null || !r.mobs.remove(mob.getUUID())) {
            return;
        }
        if (source.getEntity() instanceof ServerPlayer killer) {
            r.person(killer).kills++;
        }
        if (mob.getUUID().equals(r.leader) && !r.leaderDown) {
            r.leaderDown = true;
            MinecraftServer server = mob.getServer();
            // 外の軍勢が散っていき、大結晶の光が少し戻る
            for (UUID uuid : new ArrayList<>(r.mobs)) {
                if (r.level.getEntity(uuid) instanceof RaidEnemy other && other.outside()) {
                    r.level.sendParticles(ParticleTypes.CLOUD, other.getX(), other.getY() + 1.0, other.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
                    other.discard();
                    r.mobs.remove(uuid);
                }
            }
            r.crystal = Math.min(r.crystalMax, r.crystal + r.crystalMax * r.def.rewards().leaderHeal());
            if (server != null) {
                ProgressionService.broadcast(server, Component.translatable("message.amemaru.raid.leader_down", mob.getDisplayName()),
                        AnnouncementS2C.Kind.EVENT);
                hornAll(server, 1.3F);
            }
            say(r, "leader_down", "");
        }
    }

    /** 白い角笛：まわりの軍勢が奮い立ち、兵を呼ぶ。 */
    public static void heraldHorn(LostHerald herald, double range, double power, int ticks, int call) {
        Raid r = raid;
        if (r == null) {
            return;
        }
        for (UUID uuid : r.mobs) {
            if (r.level.getEntity(uuid) instanceof RaidEnemy mob && mob.distanceToSqr(herald) <= range * range) {
                mob.empower(power, ticks);
            }
        }
        Vec3 local = herald.position().subtract(Vec3.atLowerCornerOf(r.origin));
        String from = r.city.nearestNode(local);
        for (int i = 0; i < call && !full(r); i++) {
            Vec3 at = herald.position().add((r.level.random.nextDouble() - 0.5) * 4.0, 0.0, (r.level.random.nextDouble() - 0.5) * 4.0);
            RaidEnemy soldier = spawn(r, herald.callEnemy(), at, true, from, List.of());
            if (soldier != null) {
                soldier.empower(power, ticks);
            }
        }
        for (ServerPlayer player : r.level.getEntitiesOfClass(ServerPlayer.class, herald.getBoundingBox().inflate(48.0))) {
            player.displayClientMessage(Component.translatable(herald.hornMessage()).withStyle(ChatFormatting.RED), true);
        }
    }

    // ================================================================ 台詞・知らせ

    /** 街の人の一言（場面ごとの台詞から順に。{@code {pillar}} は柱の名前）。 */
    private static void say(Raid r, String moment, String pillar) {
        List<RaidDef.Line> lines = r.def.lines(moment);
        if (lines.isEmpty()) {
            return;
        }
        int pick = moment.equals("wave") ? Math.max(0, r.wavesDone - 1) % lines.size()
                : moment.equals("invasion") ? Math.max(0, r.invasionDone) % lines.size() : r.level.random.nextInt(lines.size());
        RaidDef.Line line = lines.get(pick);
        NpcDef npc = NpcDefs.get(line.npc());
        String name = npc == null ? line.npc().getPath() : npc.name();
        String text = line.text().replace("{pillar}", pillar);
        r.lineName = name;
        r.lineText = text;
        r.lineAt = r.now();
        MinecraftServer server = r.level.getServer();
        server.getPlayerList().broadcastSystemMessage(Component.translatable("message.amemaru.bond.says", name, text)
                .withStyle(ChatFormatting.WHITE), false);
    }

    private static void titleAll(MinecraftServer server, Component title, Component subtitle) {
        // 12月7日：最終決戦の「大結晶の防衛」の題は、地上にいる人にだけ（塔で戦う本隊の画面をふさがない）
        boolean townOnly = raid != null && raid.def.finale() != null;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (townOnly && player.level() != server.overworld()) {
                continue;
            }
            player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 15));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }

    /** 低い角笛（襲撃の角笛。波の始まり）を、街にいる人に。 */
    private static void hornAll(MinecraftServer server, float pitch) {
        for (ServerPlayer player : server.overworld().players()) {
            player.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.4F, pitch);
        }
    }

    // ================================================================ 記念品

    static void giveBadge(ServerPlayer player, RaidDef def, int number, boolean held, int day) {
        if (def.rewards().badge() == null) {
            return;
        }
        net.minecraft.world.item.Item item = ForgeRegistries.ITEMS.getValue(def.rewards().badge());
        if (item == null) {
            return;
        }
        ItemStack stack = new ItemStack(item);
        RaidBadgeItem.stamp(stack, def.name(), number, held, day);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.sendSystemMessage(Component.translatable("message.amemaru.raid.badge", stack.getHoverName()).withStyle(ChatFormatting.GOLD));
    }

    // ================================================================ 画面（HUD）

    private static CompoundTag mineTag(Contribution c) {
        CompoundTag mine = new CompoundTag();
        mine.putLong("fight", Math.round(c.fight));
        mine.putInt("kills", c.kills);
        mine.putInt("repair", (int) Math.round(c.repair));
        mine.putInt("carry", c.carry);
        mine.putInt("light", c.light);
        return mine;
    }

    /** 全員に、今の襲撃のようす（襲撃していなければ「なし」）を送る。 */
    public static void syncAll(MinecraftServer server) {
        Raid r = raid;
        if (r == null) {
            CompoundTag off = new CompoundTag();
            off.putBoolean("on", false);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ModNetwork.sendTo(player, new RaidS2C(off));
            }
            return;
        }
        CompoundTag common = commonTag(r);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ModNetwork.sendTo(player, new RaidS2C(personal(r, common, player)));
        }
    }

    private static CompoundTag commonTag(Raid r) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("on", true);
        tag.putString("phase", r.phase == Phase.COUNTDOWN ? "countdown" : "running");
        tag.putString("name", r.def.name());
        tag.putInt("number", r.number);
        long now = r.now();
        if (r.phase == Phase.COUNTDOWN) {
            tag.putLong("startIn", Math.max(0, (r.countdownEnd - now) * 50L));
            return tag;
        }
        tag.putLong("left", Math.max(0, (r.start + r.seconds * 20L - now) * 50L));
        tag.putInt("wave", r.wavesDone);
        tag.putInt("waves", r.def.waves().size());
        tag.putDouble("crystal", r.crystalMax > 0 ? r.crystal / r.crystalMax : 0.0);
        ListTag pillars = new ListTag();
        for (PillarState p : r.pillars.values()) {
            CompoundTag one = new CompoundTag();
            one.putString("id", p.def.id());
            one.putString("name", p.def.name());
            one.putDouble("hp", p.hp / r.def.pillar().hp());
            one.putBoolean("broken", p.broken);
            pillars.add(one);
        }
        tag.put("pillars", pillars);
        tag.putInt("lamps", r.lamps.size());
        tag.putInt("lit", r.lamps.size() - (int) r.dark.stream().filter(r.lamps::contains).count());
        ListTag boxes = new ListTag();
        for (BoxState b : r.boxes.values()) {
            if (b.def.depot()) {
                continue;
            }
            CompoundTag one = new CompoundTag();
            one.putString("name", b.def.name());
            one.putInt("stock", b.stock);
            boxes.add(one);
        }
        tag.put("boxes", boxes);
        tag.putInt("enemies", r.mobs.size());
        if (r.def.finale() != null) {
            // 12月7日：最終決戦の「大結晶の防衛」（白の侵攻の最中か・教会で祈っている人の数と、満ちる人数）
            tag.putBoolean("finale", true);
            tag.putBoolean("invasion", r.invasion);
            tag.putInt("invasionWave", r.invasionDone);
            tag.putInt("praying", r.praying);
            tag.putInt("prayerFull", r.def.finale().prayerFull());
        }
        if (r.leader != null && !r.leaderDown && r.level.getEntity(r.leader) instanceof AmemaruMob leader && leader.isAlive()) {
            CompoundTag l = new CompoundTag();
            l.putString("name", leader.getDisplayName().getString());
            l.putDouble("hp", leader.getEnemyHp() / leader.getEnemyMaxHp());
            tag.put("leader", l);
        }
        if (r.lineAt >= 0 && now - r.lineAt < 160) {
            CompoundTag line = new CompoundTag();
            line.putString("npc", r.lineName);
            line.putString("text", r.lineText);
            line.putLong("age", (now - r.lineAt) * 50L);
            tag.put("line", line);
        }
        return tag;
    }

    /** ひとりぶん：自分の貢献と、近くの用事の手がかり。 */
    private static CompoundTag personal(Raid r, CompoundTag common, ServerPlayer player) {
        CompoundTag tag = common.copy();
        if (r.phase != Phase.RUNNING) {
            return tag;
        }
        Contribution c = r.people.get(player.getUUID());
        if (c != null) {
            tag.put("mine", mineTag(c));
        }
        if (player.level() != r.level) {
            return tag;
        }
        Vec3 at = player.position();
        String key = "";
        List<String> args = new ArrayList<>();
        if (packCount(player) > 0) {
            BoxState best = null;
            double bestD = Double.MAX_VALUE;
            for (BoxState b : r.boxes.values()) {
                if (b.def.depot()) {
                    continue;
                }
                double d = Vec3.atCenterOf(b.pos).distanceTo(at);
                if (d < bestD) {
                    bestD = d;
                    best = b;
                }
            }
            if (best != null) {
                key = "raid.amemaru.hint.carry";
                args.add(best.def.name());
                args.add(String.valueOf(Math.round(bestD)));
            }
        }
        if (key.isEmpty()) {
            PillarState best = null;
            double bestD = 110.0;
            for (PillarState p : r.pillars.values()) {
                if (!p.broken && p.hp > r.def.pillar().hp() * 0.6) {
                    continue;
                }
                double d = Vec3.atCenterOf(p.head).distanceTo(at);
                if (d < bestD) {
                    bestD = d;
                    best = p;
                }
            }
            if (best != null) {
                key = best.broken ? "raid.amemaru.hint.broken" : "raid.amemaru.hint.weak";
                args.add(best.def.name());
                args.add(String.valueOf(Math.round(bestD)));
            }
        }
        if (key.isEmpty()) {
            double bestD = 40.0;
            for (int index : r.dark) {
                double d = r.world(r.city.lamps().get(index).head()).distanceTo(at);
                if (d < bestD) {
                    bestD = d;
                    key = "raid.amemaru.hint.lamp";
                    args.clear();
                    args.add(String.valueOf(Math.round(d)));
                }
            }
        }
        if (!key.isEmpty()) {
            tag.putString("hint", key);
            ListTag list = new ListTag();
            args.forEach(a -> list.add(StringTag.valueOf(a)));
            tag.put("hintArgs", list);
        }
        return tag;
    }

    // ================================================================ サーバーの始まりと終わり・入ったとき

    /** 止まる前：襲撃を取りやめて、灯と柱と箱を戻す（報酬なし）。 */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        if (raid != null) {
            Raid r = raid;
            cleanup(event.getServer(), r);
            raid = null;
            AmemaruMod.LOGGER.info("[amemaru][raid] {} #{} stopped with the server", r.def.id(), r.number);
        }
    }

    /** 始まったとき：前に止まったときの襲撃の名残（消えたままの灯・折れたままの柱の頭・置いたままの箱）を戻す。 */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        raid = null;
        MinecraftServer server = event.getServer();
        CompoundTag record = record(server);
        if (!record.getBoolean("active") && !record.contains("dark") && !record.contains("crates")) {
            return;
        }
        ServerLevel level = server.overworld();
        int restored = 0;
        for (Tag t : record.getList("dark", Tag.TAG_INT_ARRAY)) {
            setHead(level, fromTag(t), true);
            restored++;
        }
        for (Tag t : record.getList("pillars", Tag.TAG_INT_ARRAY)) {
            setHead(level, fromTag(t), true);
        }
        for (Tag t : record.getList("crates", Tag.TAG_INT_ARRAY)) {
            BlockPos pos = fromTag(t);
            if (level.getBlockState(pos).is(ModBlocks.RAID_CRATE.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        record.putBoolean("active", false);
        record.remove("dark");
        record.remove("pillars");
        record.remove("crates");
        saveRecord(server, record);
        AmemaruMod.LOGGER.info("[amemaru][raid] cleaned up an unfinished raid ({} lamps relit)", restored);
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.server;
        if (raid == null) {
            removePacks(player);
        }
        // いない間に終わった襲撃の記念品
        CompoundTag record = record(server);
        ListTag owed = record.getList("owed", Tag.TAG_COMPOUND);
        ListTag keep = new ListTag();
        boolean changed = false;
        for (Tag t : owed) {
            CompoundTag one = (CompoundTag) t;
            if (one.hasUUID("who") && one.getUUID("who").equals(player.getUUID())) {
                RaidDef def = RaidDefs.get(ResourceLocation.tryParse(one.getString("raid")));
                if (def != null) {
                    giveBadge(player, def, one.getInt("number"), one.getBoolean("held"), one.getInt("day"));
                }
                changed = true;
            } else {
                keep.add(one);
            }
        }
        if (changed) {
            record.put("owed", keep);
            saveRecord(server, record);
        }
        if (raid != null) {
            CompoundTag common = commonTag(raid);
            ModNetwork.sendTo(player, new RaidS2C(personal(raid, common, player)));
        }
    }

    // ================================================================ 管理者・自動テスト

    /** 管理者：大結晶の耐久を決める（割合）。 */
    public static boolean setCrystal(MinecraftServer server, double ratio) {
        if (raid == null || raid.phase != Phase.RUNNING) {
            return false;
        }
        raid.crystal = Math.max(0.0, Math.min(1.0, ratio)) * raid.crystalMax;
        if (raid.crystal <= 0) {
            finish(server, raid, false);
        }
        return true;
    }

    /** 管理者：柱の耐久を決める（割合。0で折る）。 */
    public static boolean setPillar(MinecraftServer server, String id, double ratio) {
        if (raid == null || raid.phase != Phase.RUNNING) {
            return false;
        }
        PillarState p = raid.pillars.get(id);
        if (p == null) {
            return false;
        }
        double hp = Math.max(0.0, Math.min(1.0, ratio)) * raid.def.pillar().hp();
        if (hp <= 0) {
            damagePillar(server, raid, id, p.hp + 1.0);
        } else {
            p.hp = hp;
            if (p.broken && hp >= raid.def.pillar().standBack()) {
                p.broken = false;
                setHead(raid.level, p.head, true);
                raid.dirty = true;
            }
        }
        return true;
    }

    /** 管理者：灯を消す（count）・すべてともす（count が負）。 */
    public static boolean setLamps(MinecraftServer server, int count) {
        if (raid == null || raid.phase != Phase.RUNNING) {
            return false;
        }
        if (count < 0) {
            for (int index : new ArrayList<>(raid.dark)) {
                setHead(raid.level, raid.abs(raid.city.lamps().get(index).head()), true);
            }
            raid.dark.clear();
            raid.dirty = true;
        } else {
            darken(raid, count, null);
        }
        return true;
    }

    /** 管理者：次の波を今すぐ出す。出したら true。 */
    public static boolean nextWave(MinecraftServer server) {
        if (raid == null || raid.phase != Phase.RUNNING || raid.wavesDone >= raid.def.waves().size()) {
            return false;
        }
        spawnWave(server, raid, raid.def.waves().get(raid.wavesDone), raid.wavesDone);
        raid.wavesDone++;
        return true;
    }

    /** 自動テスト：時を進める（tick）。 */
    public static void testElapse(long ticks) {
        if (raid != null) {
            raid.start -= ticks;
            raid.countdownEnd -= ticks;
            raid.nextFray -= ticks;
        }
    }

    /** 自動テスト：半秒の働きを今すぐ1回。 */
    public static void testStep(MinecraftServer server) {
        if (raid != null && raid.phase == Phase.RUNNING) {
            step(server, raid);
        }
    }

    /** 自動テスト：補給の荷を持たせずに、前線の箱の数を決める。 */
    public static boolean setBoxStock(String id, int stock) {
        BoxState box = raid == null ? null : raid.boxes.get(id);
        if (box == null) {
            return false;
        }
        box.stock = stock;
        return true;
    }

    /** 自動テスト：前線の箱・補給所の場所（世界の位置）。 */
    @Nullable
    public static BlockPos boxPos(String id) {
        BoxState box = raid == null ? null : raid.boxes.get(id);
        return box == null ? null : box.pos;
    }

    /** 自動テスト：灯の頭の場所（世界の位置）と、消えているか。 */
    @Nullable
    public static BlockPos lampHead(int index) {
        return raid == null ? null : raid.abs(raid.city.lamps().get(index).head());
    }

    public static boolean lampDark(int index) {
        return raid != null && raid.dark.contains(index);
    }

    /** 自動テスト：消える灯の候補の番号。 */
    public static List<Integer> lampIndices() {
        return raid == null ? List.of() : List.copyOf(raid.lamps);
    }

    /** 自動テスト：今いる襲撃の敵。 */
    public static List<RaidEnemy> mobs() {
        List<RaidEnemy> out = new ArrayList<>();
        if (raid != null) {
            for (UUID uuid : raid.mobs) {
                if (raid.level.getEntity(uuid) instanceof RaidEnemy mob) {
                    out.add(mob);
                }
            }
        }
        return out;
    }

    /** 自動テスト：敵を出す（世界の位置）。 */
    @Nullable
    public static RaidEnemy testSpawn(ResourceLocation enemy, Vec3 at, boolean outside, String fromNode) {
        return raid == null ? null : spawn(raid, enemy, at, outside, fromNode, List.of());
    }

    /** 自動テスト：柱の頭の場所（世界の位置）。 */
    @Nullable
    public static BlockPos pillarHead(String id) {
        PillarState p = raid == null ? null : raid.pillars.get(id);
        return p == null ? null : p.head;
    }
}
