package jp.amemaru.lostconnection.town.events;

import com.google.gson.JsonObject;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.EventCommands;
import jp.amemaru.lostconnection.connection.ConnectionActions;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.core.data.DefinitionException;
import jp.amemaru.lostconnection.core.data.Json;
import jp.amemaru.lostconnection.guild.GuildService;
import jp.amemaru.lostconnection.guild.GuildState;
import jp.amemaru.lostconnection.job.def.JobDef;
import jp.amemaru.lostconnection.job.def.SkillRegistry;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.GuildS2C;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.story.DialogueManager;
import jp.amemaru.lostconnection.story.StoryEventManager;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.FestivalService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 12月21日：日程表の催し（Phase 0-A 11章「20日間の進行」の交流・イベントの列と、15章「週替わりのイベント」「交流の催し」）。
 *
 * <ul>
 *   <li>週ごとの全員納品（1〜3週目）：{@link DeliveryService}</li>
 *   <li>職人週間（8日目。生産品評会の募集）と生産品評会（12日目。投票・表彰）：{@link ContestService}（催し {@code contest}）</li>
 *   <li>「結びの祭り」の出し物募集（16日目）：{@link ProgramService}</li>
 *   <li>記憶の帰還祭（10日目。戻ってきた記憶を祝う祭り。NPCが思い出話をする）：催し {@code memory_festival}。ひらいている間、
 *       サーバーの印 {@link #MEMORY_FLAG} が立ち、街の人に話しかけると思い出話が聞ける（一人一話ずつ）</li>
 *   <li>転職のお披露目（11日目）：催し {@code job_showcase}。ひらいている間、上位職になった人がお披露目できる
 *       （ギルドの「催し」・ガルド。サーバー全体に知らせ、本人のまわりに光）</li>
 *   <li>エルネストの講義（13日目。これまでの振り返り。途中参加者が追いつける）：催し {@code ernesto_lecture}。ひらくと、街にいる人の
 *       画面で講義（演出 {@code town/ernesto_lecture}）が流れる。ひらいている間は「催し」から聞ける。終わったあとも、大結晶の
 *       記憶の再生で見返せる</li>
 *   <li>15日目の夜、大結晶前で全員参加の会話：催し {@code crystal_night}。ひらくと、街にいる人の画面で会話の場面
 *       （{@code town/crystal_night}）が流れ、最後にガルドの問い「これから、どうする？」に一人ひとりが答える。おひらきで、答えの数を
 *       みんなに知らせる</li>
 * </ul>
 *
 * <p>催しは、ほかの催しと同じく管理者がひらく（{@code /amemaru admin event start <名前>}）。その日より前・物語の印がまだのときは
 * ひらけない。日が変わると、一日の催し（帰還祭・お披露目・講義・大結晶前の会話）はおひらきになる。参加した人には、13章の
 * 「イベント参加」のCP（催しごとに1日1回）。ギルドの窓口の画面の「催し」から、催しの受付の画面（{@code town_events}）が開く。</p>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class TownEvents {
    public static final String SCREEN = "town_events";
    /** 受付の画面のタブ。 */
    public static final List<String> TABS = List.of("delivery", "contest", "program", "today");

    // 催しの名前（/amemaru admin event start <名前>）
    public static final String CONTEST = "contest";
    public static final String MEMORY_FESTIVAL = "memory_festival";
    public static final String JOB_SHOWCASE = "job_showcase";
    public static final String LECTURE = "ernesto_lecture";
    public static final String CRYSTAL_NIGHT = "crystal_night";

    /** 催しの日（Phase 0-A 11章）。その日から、ひらける。 */
    public static final int MEMORY_DAY = 10;
    public static final int SHOWCASE_DAY = 11;
    public static final int LECTURE_DAY = 13;
    public static final int CRYSTAL_DAY = 15;

    /** 記憶の帰還祭の最中（サーバー全体の印。街の人の思い出話の会話の条件）。 */
    public static final ResourceLocation MEMORY_FLAG = AmemaruMod.id("event/memory_festival");
    /** 転職のお披露目の最中。 */
    public static final ResourceLocation SHOWCASE_FLAG = AmemaruMod.id("event/job_showcase");
    /** 大結晶前の会話の最中（ガルドの問いの会話の条件）。 */
    public static final ResourceLocation CRYSTAL_FLAG = AmemaruMod.id("event/crystal_night");
    /** 10階の女王を初めて倒した（街の記憶が戻った）。 */
    public static final ResourceLocation QUEEN_DOWN = AmemaruMod.id("ch2/queen_down");
    /** 15階の観測所で召喚の真相が明かされた。 */
    public static final ResourceLocation SUMMON_TRUTH = AmemaruMod.id("ch3/summon_truth");
    public static final ResourceLocation LECTURE_EVENT = AmemaruMod.id("town/ernesto_lecture");
    public static final ResourceLocation CRYSTAL_EVENT = AmemaruMod.id("town/crystal_night");
    /** 会話の条件の、立てる印ではない様子（{@code amemaru:town_event/...}）。 */
    static final String FLAG_PREFIX = "town_event/";
    /** 講義をひらいておく長さ（分。管理者が分を書かなかったとき）。 */
    public static final int LECTURE_MINUTES = 30;
    /** ガルドの問いの答えの数。 */
    public static final int ANSWERS = 4;
    /** 受付の画面を開いてから、操作できる長さと、離れてよい距離。 */
    static final int OPEN_TICKS = 20 * 60 * 10;
    static final double OPEN_RANGE = 24.0;
    /** 場面を流す「街にいる人」の、大結晶からの距離（ブロック）。塔の中・遠くにいる人には知らせだけ。 */
    static final double TOWN_RANGE = 160.0;

    private static final Map<UUID, Open> OPEN = new HashMap<>();

    private record Open(Vec3 at, int tick) {
    }

    private TownEvents() {
    }

    // ================================================================ 台帳

    /** 一日の催しの台帳（サーバー全体）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_town_events";
        boolean memoryOn;
        long memoryEnd;
        int memoryHeld;
        final Set<UUID> memoryHeard = new LinkedHashSet<>();
        int memoryTalks;
        boolean showcaseOn;
        long showcaseEnd;
        final Map<UUID, String> showcased = new LinkedHashMap<>();
        boolean lectureOn;
        long lectureEnd;
        boolean lectureHeld;
        final Set<UUID> lectureWatched = new LinkedHashSet<>();
        boolean crystalOn;
        long crystalEnd;
        int crystalHeld;
        final Map<UUID, Integer> answers = new LinkedHashMap<>();

        public static Ledger load(CompoundTag tag) {
            Ledger data = new Ledger();
            data.memoryOn = tag.getBoolean("memoryOn");
            data.memoryEnd = tag.getLong("memoryEnd");
            data.memoryHeld = tag.getInt("memoryHeld");
            readUuids(tag.getList("memoryHeard", Tag.TAG_COMPOUND), data.memoryHeard);
            data.memoryTalks = tag.getInt("memoryTalks");
            data.showcaseOn = tag.getBoolean("showcaseOn");
            data.showcaseEnd = tag.getLong("showcaseEnd");
            for (Tag t : tag.getList("showcased", Tag.TAG_COMPOUND)) {
                CompoundTag one = (CompoundTag) t;
                if (one.hasUUID("id")) {
                    data.showcased.put(one.getUUID("id"), one.getString("name"));
                }
            }
            data.lectureOn = tag.getBoolean("lectureOn");
            data.lectureEnd = tag.getLong("lectureEnd");
            data.lectureHeld = tag.getBoolean("lectureHeld");
            readUuids(tag.getList("lectureWatched", Tag.TAG_COMPOUND), data.lectureWatched);
            data.crystalOn = tag.getBoolean("crystalOn");
            data.crystalEnd = tag.getLong("crystalEnd");
            data.crystalHeld = tag.getInt("crystalHeld");
            for (Tag t : tag.getList("answers", Tag.TAG_COMPOUND)) {
                CompoundTag one = (CompoundTag) t;
                if (one.hasUUID("id")) {
                    data.answers.put(one.getUUID("id"), one.getInt("answer"));
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            tag.putBoolean("memoryOn", memoryOn);
            tag.putLong("memoryEnd", memoryEnd);
            tag.putInt("memoryHeld", memoryHeld);
            tag.put("memoryHeard", writeUuids(memoryHeard));
            tag.putInt("memoryTalks", memoryTalks);
            tag.putBoolean("showcaseOn", showcaseOn);
            tag.putLong("showcaseEnd", showcaseEnd);
            ListTag list = new ListTag();
            for (Map.Entry<UUID, String> e : showcased.entrySet()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("id", e.getKey());
                one.putString("name", e.getValue());
                list.add(one);
            }
            tag.put("showcased", list);
            tag.putBoolean("lectureOn", lectureOn);
            tag.putLong("lectureEnd", lectureEnd);
            tag.putBoolean("lectureHeld", lectureHeld);
            tag.put("lectureWatched", writeUuids(lectureWatched));
            tag.putBoolean("crystalOn", crystalOn);
            tag.putLong("crystalEnd", crystalEnd);
            tag.putInt("crystalHeld", crystalHeld);
            ListTag answerList = new ListTag();
            for (Map.Entry<UUID, Integer> e : answers.entrySet()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("id", e.getKey());
                one.putInt("answer", e.getValue());
                answerList.add(one);
            }
            tag.put("answers", answerList);
            return tag;
        }

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        void clear() {
            memoryOn = false;
            memoryEnd = 0;
            memoryHeld = 0;
            memoryHeard.clear();
            memoryTalks = 0;
            showcaseOn = false;
            showcaseEnd = 0;
            showcased.clear();
            lectureOn = false;
            lectureEnd = 0;
            lectureHeld = false;
            lectureWatched.clear();
            crystalOn = false;
            crystalEnd = 0;
            crystalHeld = 0;
            answers.clear();
            setDirty();
        }
    }

    static void readUuids(ListTag list, Set<UUID> out) {
        for (Tag t : list) {
            CompoundTag one = (CompoundTag) t;
            if (one.hasUUID("id")) {
                out.add(one.getUUID("id"));
            }
        }
    }

    static ListTag writeUuids(Set<UUID> set) {
        ListTag list = new ListTag();
        for (UUID id : set) {
            CompoundTag one = new CompoundTag();
            one.putUUID("id", id);
            list.add(one);
        }
        return list;
    }

    // ================================================================ 管理者の催し（/amemaru admin event）

    /** {@link EventCommands} の決まりの催しに、日程表の催しを足す（EventCommands の初めに呼ぶ）。 */
    public static void registerAdminEvents() {
        EventCommands.register(CONTEST, new EventCommands.AdminEvent() {
            @Override
            public boolean running(MinecraftServer server) {
                return ContestService.voting(server);
            }

            @Override
            public boolean start(MinecraftServer server, int minutes) {
                return ContestService.openVoting(server, minutes);
            }

            @Override
            public boolean stop(MinecraftServer server) {
                return ContestService.closeVoting(server);
            }
        });
        EventCommands.register(MEMORY_FESTIVAL, new EventCommands.AdminEvent() {
            @Override
            public boolean running(MinecraftServer server) {
                return Ledger.get(server).memoryOn;
            }

            @Override
            public boolean start(MinecraftServer server, int minutes) {
                return startMemory(server, minutes);
            }

            @Override
            public boolean stop(MinecraftServer server) {
                return stopMemory(server);
            }
        });
        EventCommands.register(JOB_SHOWCASE, new EventCommands.AdminEvent() {
            @Override
            public boolean running(MinecraftServer server) {
                return Ledger.get(server).showcaseOn;
            }

            @Override
            public boolean start(MinecraftServer server, int minutes) {
                return startShowcase(server, minutes);
            }

            @Override
            public boolean stop(MinecraftServer server) {
                return stopShowcase(server);
            }
        });
        EventCommands.register(LECTURE, new EventCommands.AdminEvent() {
            @Override
            public boolean running(MinecraftServer server) {
                return Ledger.get(server).lectureOn;
            }

            @Override
            public boolean start(MinecraftServer server, int minutes) {
                return startLecture(server, minutes);
            }

            @Override
            public boolean stop(MinecraftServer server) {
                return stopLecture(server);
            }
        });
        EventCommands.register(CRYSTAL_NIGHT, new EventCommands.AdminEvent() {
            @Override
            public boolean running(MinecraftServer server) {
                return Ledger.get(server).crystalOn;
            }

            @Override
            public boolean start(MinecraftServer server, int minutes) {
                return startCrystal(server, minutes);
            }

            @Override
            public boolean stop(MinecraftServer server) {
                return stopCrystal(server);
            }
        });
    }

    static int day(MinecraftServer server) {
        return ProgressionData.currentDay(server);
    }

    private static long endAt(int minutes) {
        return minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0L;
    }

    // ---------------------------------------------------------------- 記憶の帰還祭（10日目）

    /** 記憶の帰還祭をひらく（10日目から。10階の女王を倒したあと）。 */
    public static boolean startMemory(MinecraftServer server, int minutes) {
        Ledger data = Ledger.get(server);
        StoryState state = StoryState.get(server);
        if (data.memoryOn || day(server) < MEMORY_DAY || !state.has(QUEEN_DOWN)) {
            return false;
        }
        data.memoryOn = true;
        data.memoryEnd = endAt(minutes);
        data.memoryHeld++;
        data.memoryHeard.clear();
        data.memoryTalks = 0;
        data.setDirty();
        state.add(MEMORY_FLAG);
        broadcast(server, Component.translatable("town_event.amemaru.memory.start").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.translatable("town_event.amemaru.memory.start2").withStyle(ChatFormatting.YELLOW));
        titleAll(server, Component.translatable("town_event.amemaru.memory.title").withStyle(ChatFormatting.GOLD),
                Component.translatable("town_event.amemaru.memory.subtitle").withStyle(ChatFormatting.YELLOW));
        chime(server);
        FestivalService.fireworks(server, 4);
        chronicle(server, "chronicle.amemaru.memory_festival", List.of());
        AmemaruMod.LOGGER.info("[amemaru][town_event] memory festival started (#{}, {} minutes)", data.memoryHeld, minutes);
        return true;
    }

    public static boolean stopMemory(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        if (!data.memoryOn) {
            return false;
        }
        data.memoryOn = false;
        data.memoryEnd = 0;
        data.setDirty();
        StoryState.get(server).remove(MEMORY_FLAG);
        broadcast(server, Component.translatable("town_event.amemaru.memory.end", data.memoryHeard.size(), data.memoryTalks)
                .withStyle(ChatFormatting.GOLD));
        AmemaruMod.LOGGER.info("[amemaru][town_event] memory festival finished ({} listeners, {} talks)", data.memoryHeard.size(),
                data.memoryTalks);
        return true;
    }

    /** 街の人の思い出話を聞いた（会話の処理 {@code amemaru:town_event} の {@code memory_talk}）。 */
    public static void memoryTalk(ServerPlayer player) {
        Ledger data = Ledger.get(player.server);
        if (!data.memoryOn) {
            return;
        }
        data.memoryHeard.add(player.getUUID());
        data.memoryTalks++;
        data.setDirty();
        award(player, MEMORY_FESTIVAL);
    }

    // ---------------------------------------------------------------- 転職のお披露目（11日目）

    public static boolean startShowcase(MinecraftServer server, int minutes) {
        Ledger data = Ledger.get(server);
        if (data.showcaseOn || day(server) < SHOWCASE_DAY) {
            return false;
        }
        data.showcaseOn = true;
        data.showcaseEnd = endAt(minutes);
        data.showcased.clear();
        data.setDirty();
        StoryState.get(server).add(SHOWCASE_FLAG);
        broadcast(server, Component.translatable("town_event.amemaru.showcase.start").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.translatable("town_event.amemaru.showcase.start2").withStyle(ChatFormatting.YELLOW));
        titleAll(server, Component.translatable("town_event.amemaru.showcase.title").withStyle(ChatFormatting.GOLD),
                Component.translatable("town_event.amemaru.showcase.subtitle").withStyle(ChatFormatting.YELLOW));
        chime(server);
        AmemaruMod.LOGGER.info("[amemaru][town_event] job showcase started ({} minutes)", minutes);
        return true;
    }

    public static boolean stopShowcase(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        if (!data.showcaseOn) {
            return false;
        }
        data.showcaseOn = false;
        data.showcaseEnd = 0;
        data.setDirty();
        StoryState.get(server).remove(SHOWCASE_FLAG);
        broadcast(server, Component.translatable("town_event.amemaru.showcase.end", data.showcased.size()).withStyle(ChatFormatting.GOLD));
        if (!data.showcased.isEmpty()) {
            chronicle(server, "chronicle.amemaru.job_showcase", List.of(String.valueOf(data.showcased.size()),
                    String.join("・", data.showcased.values().stream().limit(10).toList())));
        }
        return true;
    }

    /** 上位職の名前（昇格していなければ null）。 */
    @Nullable
    public static String upperName(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null || !data.isPromoted()) {
            return null;
        }
        JobDef job = SkillRegistry.get().job(data.getCombatJob());
        return job == null || job.upper() == null ? null : job.upper().name();
    }

    /** お披露目する。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String showcase(ServerPlayer player) {
        MinecraftServer server = player.server;
        Ledger data = Ledger.get(server);
        if (!data.showcaseOn) {
            return "town_event.amemaru.error.showcase_closed";
        }
        String upper = upperName(player);
        if (upper == null) {
            return "town_event.amemaru.error.not_promoted";
        }
        if (data.showcased.containsKey(player.getUUID())) {
            return "town_event.amemaru.error.showcased";
        }
        data.showcased.put(player.getUUID(), player.getGameProfile().getName());
        data.setDirty();
        broadcast(server, Component.translatable("town_event.amemaru.showcase.done", player.getGameProfile().getName(), upper)
                .withStyle(ChatFormatting.GOLD));
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 60, 0.6, 1.0, 0.6, 0.3);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.8, 1.2, 0.8, 0.05);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.2F);
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player && other.level() == player.level() && other.distanceToSqr(player) < 48 * 48) {
                other.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 0.6F, 1.3F);
            }
        }
        award(player, JOB_SHOWCASE);
        return null;
    }

    // ---------------------------------------------------------------- エルネストの講義（13日目）

    public static boolean startLecture(MinecraftServer server, int minutes) {
        Ledger data = Ledger.get(server);
        if (data.lectureOn || day(server) < LECTURE_DAY || StoryEventManager.get(LECTURE_EVENT) == null) {
            return false;
        }
        data.lectureOn = true;
        data.lectureHeld = true;
        data.lectureEnd = endAt(minutes > 0 ? minutes : LECTURE_MINUTES);
        data.setDirty();
        broadcast(server, Component.translatable("town_event.amemaru.lecture.start").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.translatable("town_event.amemaru.lecture.start2").withStyle(ChatFormatting.YELLOW));
        int shown = playToTown(server, LECTURE_EVENT);
        chronicle(server, "chronicle.amemaru.ernesto_lecture", List.of());
        AmemaruMod.LOGGER.info("[amemaru][town_event] lecture started ({} viewers at once)", shown);
        return true;
    }

    public static boolean stopLecture(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        if (!data.lectureOn) {
            return false;
        }
        data.lectureOn = false;
        data.lectureEnd = 0;
        data.setDirty();
        broadcast(server, Component.translatable("town_event.amemaru.lecture.end", data.lectureWatched.size()).withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** 講義を聞く（ひらいている間は参加、そのあとは見返し）。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String watchLecture(ServerPlayer player) {
        Ledger data = Ledger.get(player.server);
        if (!data.lectureHeld) {
            return "town_event.amemaru.error.lecture_not_yet";
        }
        if (StoryEventManager.isPlaying(player)) {
            return "town_event.amemaru.error.busy";
        }
        return StoryEventManager.play(player, LECTURE_EVENT, !data.lectureOn) ? null : "town_event.amemaru.error.busy";
    }

    // ---------------------------------------------------------------- 15日目の夜、大結晶前で全員参加の会話

    public static boolean startCrystal(MinecraftServer server, int minutes) {
        Ledger data = Ledger.get(server);
        StoryState state = StoryState.get(server);
        if (data.crystalOn || day(server) < CRYSTAL_DAY || !state.has(SUMMON_TRUTH) || StoryEventManager.get(CRYSTAL_EVENT) == null) {
            return false;
        }
        data.crystalOn = true;
        data.crystalEnd = endAt(minutes);
        data.crystalHeld++;
        data.answers.clear();
        data.setDirty();
        state.add(CRYSTAL_FLAG);
        broadcast(server, Component.translatable("town_event.amemaru.crystal.start").withStyle(ChatFormatting.GOLD));
        broadcast(server, Component.translatable("town_event.amemaru.crystal.start2").withStyle(ChatFormatting.YELLOW));
        int shown = playToTown(server, CRYSTAL_EVENT);
        AmemaruMod.LOGGER.info("[amemaru][town_event] crystal night started ({} viewers at once)", shown);
        return true;
    }

    /** 大結晶前の会話のおひらき：答えの数を、みんなに知らせる。 */
    public static boolean stopCrystal(MinecraftServer server) {
        Ledger data = Ledger.get(server);
        if (!data.crystalOn) {
            return false;
        }
        data.crystalOn = false;
        data.crystalEnd = 0;
        data.setDirty();
        StoryState.get(server).remove(CRYSTAL_FLAG);
        int[] counts = answerCounts(data);
        broadcast(server, Component.translatable("town_event.amemaru.crystal.end", data.answers.size()).withStyle(ChatFormatting.GOLD));
        for (int i = 1; i <= ANSWERS; i++) {
            broadcast(server, Component.translatable("town_event.amemaru.crystal.tally",
                    Component.translatable("town_event.amemaru.crystal.answer." + i), counts[i]).withStyle(ChatFormatting.YELLOW));
        }
        broadcast(server, Component.translatable("town_event.amemaru.crystal.closing").withStyle(ChatFormatting.AQUA));
        titleAll(server, Component.translatable("town_event.amemaru.crystal.end_title").withStyle(ChatFormatting.GOLD),
                Component.translatable("town_event.amemaru.crystal.end_subtitle").withStyle(ChatFormatting.YELLOW));
        FestivalService.fireworks(server, 3);
        chronicle(server, "chronicle.amemaru.crystal_night", List.of(String.valueOf(data.answers.size())));
        return true;
    }

    static int[] answerCounts(Ledger data) {
        int[] counts = new int[ANSWERS + 1];
        for (int a : data.answers.values()) {
            if (a >= 1 && a <= ANSWERS) {
                counts[a]++;
            }
        }
        return counts;
    }

    /** 会話に加わる（ひらいている間。場面をはじめから）。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String joinCrystal(ServerPlayer player) {
        if (!Ledger.get(player.server).crystalOn) {
            return "town_event.amemaru.error.crystal_closed";
        }
        if (StoryEventManager.isPlaying(player) || DialogueManager.isTalking(player)) {
            return "town_event.amemaru.error.busy";
        }
        return StoryEventManager.play(player, CRYSTAL_EVENT, false) ? null : "town_event.amemaru.error.busy";
    }

    /** ガルドの問いに答えた（会話の処理 {@code crystal_answer}。1〜4。答えなおせる）。 */
    public static void answer(ServerPlayer player, int answer) {
        Ledger data = Ledger.get(player.server);
        if (!data.crystalOn || answer < 1 || answer > ANSWERS) {
            return;
        }
        data.answers.put(player.getUUID(), answer);
        data.setDirty();
        award(player, CRYSTAL_NIGHT);
    }

    // ---------------------------------------------------------------- 場面を流す

    /**
     * 街にいる人（地上の、大結晶から {@link #TOWN_RANGE} の中。演出や会話の途中でない人）の画面で場面を流す。ほかの人には知らせだけ
     * （受付の画面の「催し」から見られる）。流した人の数。
     */
    static int playToTown(MinecraftServer server, ResourceLocation event) {
        Vec3 crystal = jp.amemaru.lostconnection.town.MessageBoardService.crystal(server).orElse(null);
        int n = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player instanceof FakePlayer) {
                continue;
            }
            boolean inTown = player.level().dimension() == Level.OVERWORLD
                    && (crystal == null || player.position().distanceToSqr(crystal) <= TOWN_RANGE * TOWN_RANGE);
            if (inTown && !StoryEventManager.isPlaying(player) && !DialogueManager.isTalking(player)
                    && StoryEventManager.play(player, event, false)) {
                n++;
            } else {
                player.sendSystemMessage(Component.translatable("town_event.amemaru.watch_later").withStyle(ChatFormatting.AQUA));
            }
        }
        return n;
    }

    /** 演出を見終えた（{@code StoryEventManager}）。講義を最後まで聞いた人にCP。 */
    public static void onSceneFinished(ServerPlayer player, ResourceLocation event, boolean replay) {
        if (replay || !LECTURE_EVENT.equals(event)) {
            return;
        }
        Ledger data = Ledger.get(player.server);
        if (data.lectureOn && data.lectureWatched.add(player.getUUID())) {
            data.setDirty();
            award(player, LECTURE);
        }
    }

    // ================================================================ 会話の条件（立てる印ではない様子）

    /**
     * {@code amemaru:town_event/promoted}（上位職になっている）・{@code showcased}（今のお披露目でお披露目した）・
     * {@code answered}（今の大結晶前の会話で答えた）。ほかの印なら null。
     */
    @Nullable
    public static Boolean flag(MinecraftServer server, @Nullable ServerPlayer player, ResourceLocation flag) {
        if (!AmemaruMod.MOD_ID.equals(flag.getNamespace()) || !flag.getPath().startsWith(FLAG_PREFIX)) {
            return null;
        }
        Ledger data = Ledger.get(server);
        return switch (flag.getPath().substring(FLAG_PREFIX.length())) {
            case "promoted" -> player != null && upperName(player) != null;
            case "showcased" -> player != null && data.showcased.containsKey(player.getUUID());
            case "answered" -> player != null && data.answers.containsKey(player.getUUID());
            default -> false;
        };
    }

    // ================================================================ 会話の処理（amemaru:town_event）

    /** 会話の処理の {@code do}。 */
    public static final Set<String> DOS = Set.of("open", "memory_talk", "showcase", "lecture", "crystal_answer");

    /** 定義を読むとき：{@code do} と、その中身を確かめる。 */
    public static void checkAction(JsonObject json) {
        String what = Json.string(json, "do");
        if (!DOS.contains(what)) {
            throw new DefinitionException("「amemaru:town_event」の「do」は " + String.join("・", DOS) + " のどれかです（「" + what + "」）");
        }
        if ("open".equals(what) && !TABS.contains(Json.optionalString(json, "tab", "delivery"))) {
            throw new DefinitionException("「amemaru:town_event」の「tab」は " + String.join("・", TABS) + " のどれかです");
        }
        if ("crystal_answer".equals(what)) {
            Json.intInRange(json, "answer", 1, ANSWERS);
        }
    }

    /** 会話の処理を行う。 */
    public static void runAction(ServerPlayer player, JsonObject json) {
        switch (Json.optionalString(json, "do", "")) {
            case "open" -> open(player, Json.optionalString(json, "tab", "delivery"), true);
            case "memory_talk" -> memoryTalk(player);
            case "showcase" -> tell(player, showcase(player));
            case "lecture" -> tell(player, watchLecture(player));
            case "crystal_answer" -> answer(player, Json.optionalInt(json, "answer", 1, 1, ANSWERS));
            default -> {
            }
        }
    }

    private static void tell(ServerPlayer player, @Nullable String error) {
        if (error != null) {
            player.displayClientMessage(Component.translatable(error).withStyle(ChatFormatting.RED), true);
        }
    }

    // ================================================================ 受付の画面

    /**
     * 受付の画面を開く（{@code tab}：delivery・contest・program・today）。{@code fromNpc} なら、どこでも開ける（NPCのそば）。
     * ギルドの窓口から開くときは、ギルドの中で。
     */
    public static void open(ServerPlayer player, String tab, boolean fromNpc) {
        if (!fromNpc && !GuildService.inGuild(player)) {
            player.displayClientMessage(Component.translatable("message.amemaru.guild.not_here").withStyle(ChatFormatting.RED), true);
            return;
        }
        OPEN.put(player.getUUID(), new Open(player.position(), player.server.getTickCount()));
        send(player, TABS.contains(tab) ? tab : "delivery", false);
    }

    static boolean canUse(ServerPlayer player) {
        Open open = OPEN.get(player.getUUID());
        if (open == null || player.server.getTickCount() - open.tick() > OPEN_TICKS) {
            return false;
        }
        return player.isCreative() || player.position().distanceTo(open.at()) <= OPEN_RANGE;
    }

    /** 画面の中身を送る（{@code refresh} なら、開いている画面を作り直す）。 */
    static void send(ServerPlayer player, String tab, boolean refresh) {
        CompoundTag tag = screenTag(player);
        tag.putString("tab", tab);
        tag.putBoolean("refresh", refresh);
        ModNetwork.sendTo(player, new GuildS2C("screen", tag));
    }

    /** 画面の中身。 */
    public static CompoundTag screenTag(ServerPlayer player) {
        MinecraftServer server = player.server;
        CompoundTag tag = new CompoundTag();
        tag.putString("screen", SCREEN);
        tag.putInt("day", day(server));
        tag.put("delivery", DeliveryService.screenTag(player));
        tag.put("contest", ContestService.screenTag(player));
        tag.put("program", ProgramService.screenTag(player));
        tag.put("today", todayTag(player));
        return tag;
    }

    /** 今日までの催し（まだの日の催しは出さない）。 */
    static ListTag todayTag(ServerPlayer player) {
        MinecraftServer server = player.server;
        Ledger data = Ledger.get(server);
        StoryState state = StoryState.get(server);
        int day = day(server);
        ListTag list = new ListTag();
        if (day >= MEMORY_DAY) {
            list.add(row(MEMORY_FESTIVAL, MEMORY_DAY, data.memoryOn, data.memoryHeld > 0, ""));
        }
        if (day >= SHOWCASE_DAY) {
            String button = data.showcaseOn && upperName(player) != null && !data.showcased.containsKey(player.getUUID()) ? "showcase" : "";
            CompoundTag row = row(JOB_SHOWCASE, SHOWCASE_DAY, data.showcaseOn, !data.showcased.isEmpty(), button);
            row.putBoolean("promoted", upperName(player) != null);
            row.putBoolean("mine", data.showcased.containsKey(player.getUUID()));
            list.add(row);
        }
        if (day >= LECTURE_DAY) {
            list.add(row(LECTURE, LECTURE_DAY, data.lectureOn, data.lectureHeld, data.lectureHeld ? "lecture" : ""));
        }
        if (day >= CRYSTAL_DAY && state.has(SUMMON_TRUTH)) {
            CompoundTag row = row(CRYSTAL_NIGHT, CRYSTAL_DAY, data.crystalOn, data.crystalHeld > 0, data.crystalOn ? "crystal" : "");
            Integer mine = data.answers.get(player.getUUID());
            row.putInt("answer", mine == null ? 0 : mine);
            list.add(row);
        }
        return list;
    }

    private static CompoundTag row(String id, int day, boolean on, boolean held, String button) {
        CompoundTag row = new CompoundTag();
        row.putString("id", id);
        row.putInt("day", day);
        row.putBoolean("on", on);
        row.putBoolean("held", held);
        row.putString("button", button);
        return row;
    }

    /** 画面の操作（ギルドの操作 {@link GuildService#onAction} の、知らない名前のもの）。 */
    public static void onAction(ServerPlayer player, String action, CompoundTag args) {
        if (SCREEN.equals(action)) {
            open(player, args.getString("tab"), false);
            return;
        }
        if (!action.startsWith("te_")) {
            return;
        }
        if (!canUse(player)) {
            player.displayClientMessage(Component.translatable("town_event.amemaru.error.far").withStyle(ChatFormatting.RED), true);
            return;
        }
        String tab = args.getString("tab");
        String error = switch (action) {
            case "te_delivery_give" -> DeliveryService.give(player);
            case "te_contest_enter" -> ContestService.enter(player);
            case "te_contest_withdraw" -> ContestService.withdraw(player, ContestService.Category.byId(args.getString("category")));
            case "te_contest_vote" -> args.hasUUID("target")
                    ? ContestService.vote(player, ContestService.Category.byId(args.getString("category")), args.getUUID("target"))
                    : "town_event.amemaru.error.contest_unknown";
            case "te_program_set" -> ProgramService.register(player, args.getString("text"));
            case "te_program_clear" -> ProgramService.withdraw(player);
            case "te_showcase" -> showcase(player);
            case "te_lecture" -> watchLecture(player);
            case "te_crystal" -> joinCrystal(player);
            default -> null;
        };
        tell(player, error);
        if (!"te_lecture".equals(action) && !"te_crystal".equals(action) || error != null) {
            send(player, TABS.contains(tab) ? tab : "delivery", true);
        }
    }

    // ================================================================ 日・時・入る

    /** 進行日が変わった（{@code ProgressionService.setDay}）。 */
    public static void onDayChanged(MinecraftServer server, int before, int now) {
        DeliveryService.onDayChanged(server, before, now);
        ContestService.onDayChanged(server, before, now);
        ProgramService.onDayChanged(server, before, now);
        if (now != before) {
            // 一日の催しは、日が変わるとおひらき
            stopMemory(server);
            stopShowcase(server);
            stopLecture(server);
            stopCrystal(server);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 13) {
            return;
        }
        MinecraftServer server = event.getServer();
        long now = System.currentTimeMillis();
        Ledger data = Ledger.get(server);
        if (data.memoryOn && data.memoryEnd > 0 && now >= data.memoryEnd) {
            stopMemory(server);
        }
        if (data.showcaseOn && data.showcaseEnd > 0 && now >= data.showcaseEnd) {
            stopShowcase(server);
        }
        if (data.lectureOn && data.lectureEnd > 0 && now >= data.lectureEnd) {
            stopLecture(server);
        }
        if (data.crystalOn && data.crystalEnd > 0 && now >= data.crystalEnd) {
            stopCrystal(server);
        }
        ContestService.tick(server, now);
        if (server.getTickCount() % 200 == 13) {
            DeliveryService.tick(server);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        DeliveryService.onLoggedIn(player);
        Ledger data = Ledger.get(player.server);
        if (data.memoryOn) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.memory.start2").withStyle(ChatFormatting.YELLOW));
        }
        if (data.showcaseOn) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.showcase.start2").withStyle(ChatFormatting.YELLOW));
        }
        if (data.lectureOn || data.crystalOn) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.watch_later").withStyle(ChatFormatting.AQUA));
        }
        ContestService.onLoggedIn(player);
        ProgramService.onLoggedIn(player);
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        OPEN.remove(event.getEntity().getUUID());
    }

    // ================================================================ 共通

    /** 13章「イベント参加」のCP（催しごとに1日1回）。 */
    static void award(ServerPlayer player, String key) {
        ConnectionService.award(player, ConnectionActions.EVENT_JOIN, eventKey(player.server, key), 1);
    }

    /** いないかもしれない人に、13章「イベント参加」のCP。 */
    static void awardLater(MinecraftServer server, UUID who, String key) {
        ConnectionService.awardLater(server, who, ConnectionActions.EVENT_JOIN, eventKey(server, key), 1);
    }

    static UUID eventKey(MinecraftServer server, String key) {
        return UUID.nameUUIDFromBytes(("amemaru-town-event:" + key + ":" + day(server)).getBytes(StandardCharsets.UTF_8));
    }

    static void broadcast(MinecraftServer server, Component line) {
        server.getPlayerList().broadcastSystemMessage(line, false);
    }

    static void titleAll(MinecraftServer server, Component title, Component subtitle) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            player.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
            player.connection.send(new ClientboundSetTitleTextPacket(title));
        }
    }

    static void chime(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.8F, 1.2F);
        }
    }

    static void chronicle(MinecraftServer server, String key, List<String> args) {
        GuildState.get(server).chronicle(day(server), System.currentTimeMillis(), key, args);
    }

    /** 管理者・自動テスト：一日の催しの台帳と、催しの印を消す。 */
    public static void reset(MinecraftServer server) {
        Ledger.get(server).clear();
        StoryState state = StoryState.get(server);
        state.remove(MEMORY_FLAG);
        state.remove(SHOWCASE_FLAG);
        state.remove(CRYSTAL_FLAG);
    }
}
