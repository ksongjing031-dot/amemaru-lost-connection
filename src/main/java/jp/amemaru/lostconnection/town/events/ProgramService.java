package jp.amemaru.lostconnection.town.events;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.FestivalService;
import jp.amemaru.lostconnection.town.MessageBoardService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 「結びの祭り」の出し物募集（12月21日。Phase 0-A 11章の16日目「『結びの祭り』の出し物募集」・15章の3週目「結びの週：結びの祭りの準備、
 * 寄せ書き、前夜祭（19日目）」）。
 *
 * <ul>
 *   <li>16日目から前夜祭のおひらきまで、ギルドの「催し」の画面の「出し物」で、前夜祭で披露する出し物を一人ひとつ書く（{@link #MAX_LENGTH}
 *       字まで。歌・踊り・釣った魚の展示・料理のふるまい など）。書きなおせる・取り下げられる。不適切な語は寄せ書きと同じく＊で伏せる</li>
 *   <li>前夜祭がひらくと、出し物の一覧をみんなに知らせる。管理者の {@code /amemaru admin townevent program next} で、次の出し物を
 *       全員の画面に出す（順番は書いた順。出した人に13章「イベント参加」のCP）</li>
 *   <li>管理者は {@code program hide <名前>} で一覧から隠せる（{@code show} で戻す）</li>
 * </ul>
 */
public final class ProgramService {
    /** 受付が始まる日。 */
    public static final int OPEN_DAY = 16;
    /** 出し物の字数。 */
    public static final int MAX_LENGTH = 30;
    /** 書きなおすまでの間（ミリ秒）。 */
    static final long COOLDOWN_MILLIS = 20_000L;
    /** 前夜祭がひらいたときに知らせる数。 */
    static final int ANNOUNCE = 12;

    private ProgramService() {
    }

    /** 出し物ひとつ。 */
    public static final class Program {
        final UUID who;
        String name;
        String text;
        long at;
        boolean hidden;
        boolean presented;

        Program(UUID who, String name, String text, long at) {
            this.who = who;
            this.name = name;
            this.text = text;
            this.at = at;
        }

        public String name() {
            return name;
        }

        public String text() {
            return text;
        }

        public boolean hidden() {
            return hidden;
        }

        public boolean presented() {
            return presented;
        }
    }

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_festival_programs";
        final Map<UUID, Program> programs = new LinkedHashMap<>();
        final Map<UUID, Long> lastWrite = new HashMap<>();
        boolean announced;

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            for (Tag t : tag.getList("programs", Tag.TAG_COMPOUND)) {
                CompoundTag one = (CompoundTag) t;
                if (one.hasUUID("who")) {
                    Program p = new Program(one.getUUID("who"), one.getString("name"), one.getString("text"), one.getLong("at"));
                    p.hidden = one.getBoolean("hidden");
                    p.presented = one.getBoolean("presented");
                    data.programs.put(p.who, p);
                }
            }
            data.announced = tag.getBoolean("announced");
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Program p : programs.values()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("who", p.who);
                one.putString("name", p.name);
                one.putString("text", p.text);
                one.putLong("at", p.at);
                one.putBoolean("hidden", p.hidden);
                one.putBoolean("presented", p.presented);
                list.add(one);
            }
            tag.put("programs", list);
            tag.putBoolean("announced", announced);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }
    }

    /** 状態：before（16日目の前）・open（受付中）・closed（前夜祭のおひらきのあと）。 */
    public static String phase(MinecraftServer server) {
        if (StoryState.get(server).has(FestivalService.DONE)) {
            return "closed";
        }
        return TownEvents.day(server) >= OPEN_DAY ? "open" : "before";
    }

    /** 書いた順の出し物（隠したものも）。 */
    public static List<Program> ordered(MinecraftServer server) {
        List<Program> list = new ArrayList<>(Data.get(server).programs.values());
        list.sort(Comparator.comparingLong(p -> p.at));
        return list;
    }

    /** 出し物を書く（書きなおし）。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String register(ServerPlayer player, String raw) {
        MinecraftServer server = player.server;
        String phase = phase(server);
        if (!"open".equals(phase)) {
            return "before".equals(phase) ? "town_event.amemaru.error.program_not_yet" : "town_event.amemaru.error.program_closed";
        }
        String text = raw == null ? "" : raw.replaceAll("[\\p{Cntrl}§]", "").strip();
        if (text.isEmpty()) {
            return "town_event.amemaru.error.program_empty";
        }
        if (text.codePointCount(0, text.length()) > MAX_LENGTH) {
            return "town_event.amemaru.error.program_long";
        }
        Data data = Data.get(server);
        long now = System.currentTimeMillis();
        Long last = data.lastWrite.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_MILLIS) {
            return "town_event.amemaru.error.program_wait";
        }
        data.lastWrite.put(player.getUUID(), now);
        String masked = MessageBoardService.mask(text);
        Program p = data.programs.get(player.getUUID());
        boolean first = p == null;
        if (first) {
            p = new Program(player.getUUID(), player.getGameProfile().getName(), masked, now);
            data.programs.put(p.who, p);
        } else {
            p.name = player.getGameProfile().getName();
            p.text = masked;
            p.presented = false;
        }
        data.setDirty();
        player.sendSystemMessage(Component.translatable(first ? "town_event.amemaru.program.registered" : "town_event.amemaru.program.updated",
                masked).withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        TownEvents.award(player, "program");
        return null;
    }

    /** 出し物を取り下げる。 */
    @Nullable
    public static String withdraw(ServerPlayer player) {
        Data data = Data.get(player.server);
        if (!"open".equals(phase(player.server))) {
            return "town_event.amemaru.error.program_closed";
        }
        if (data.programs.remove(player.getUUID()) == null) {
            return "town_event.amemaru.error.program_none";
        }
        data.setDirty();
        player.sendSystemMessage(Component.translatable("town_event.amemaru.program.withdrawn").withStyle(ChatFormatting.YELLOW));
        return null;
    }

    /** 前夜祭がひらいた（{@code FestivalService.start}）：出し物の一覧を知らせる。 */
    public static void onFestivalStart(MinecraftServer server) {
        List<Program> shown = new ArrayList<>();
        for (Program p : ordered(server)) {
            if (!p.hidden) {
                shown.add(p);
            }
        }
        if (shown.isEmpty()) {
            return;
        }
        TownEvents.broadcast(server, Component.translatable("town_event.amemaru.program.festival_head", shown.size())
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        for (int i = 0; i < Math.min(ANNOUNCE, shown.size()); i++) {
            Program p = shown.get(i);
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.program.festival_line", i + 1, p.name, p.text)
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (shown.size() > ANNOUNCE) {
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.program.festival_more", shown.size() - ANNOUNCE)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** 管理者：次の出し物を、みんなの画面に出す。もうなければ null。 */
    @Nullable
    public static Program next(MinecraftServer server) {
        Data data = Data.get(server);
        for (Program p : ordered(server)) {
            if (p.hidden || p.presented) {
                continue;
            }
            p.presented = true;
            data.setDirty();
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.program.next", p.name, p.text).withStyle(ChatFormatting.GOLD));
            TownEvents.titleAll(server, Component.translatable("town_event.amemaru.program.next_title", p.name).withStyle(ChatFormatting.GOLD),
                    Component.literal(p.text).withStyle(ChatFormatting.YELLOW));
            TownEvents.chime(server);
            TownEvents.awardLater(server, p.who, "program_stage");
            AmemaruMod.LOGGER.info("[amemaru][program] presented {}", p.name);
            return p;
        }
        return null;
    }

    /** 管理者：名前で隠す・戻す。見つかれば true。 */
    public static boolean setHidden(MinecraftServer server, String name, boolean hidden) {
        Data data = Data.get(server);
        for (Program p : data.programs.values()) {
            if (p.name.equalsIgnoreCase(name)) {
                p.hidden = hidden;
                data.setDirty();
                return true;
            }
        }
        return false;
    }

    static void onDayChanged(MinecraftServer server, int before, int now) {
        Data data = Data.get(server);
        if (now >= OPEN_DAY && !data.announced && "open".equals(phase(server))) {
            data.announced = true;
            data.setDirty();
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.program.start", MAX_LENGTH).withStyle(ChatFormatting.GOLD));
        }
    }

    static void onLoggedIn(ServerPlayer player) {
        MinecraftServer server = player.server;
        if ("open".equals(phase(server)) && !Data.get(server).programs.containsKey(player.getUUID())
                && !FestivalService.running(server)) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.program.start", MAX_LENGTH).withStyle(ChatFormatting.YELLOW));
        }
    }

    static CompoundTag screenTag(ServerPlayer player) {
        MinecraftServer server = player.server;
        CompoundTag tag = new CompoundTag();
        tag.putString("phase", phase(server));
        tag.putInt("openDay", OPEN_DAY);
        tag.putInt("max", MAX_LENGTH);
        Program mine = Data.get(server).programs.get(player.getUUID());
        tag.putString("mine", mine == null ? "" : mine.text);
        ListTag list = new ListTag();
        for (Program p : ordered(server)) {
            if (p.hidden && !p.who.equals(player.getUUID())) {
                continue;
            }
            CompoundTag one = new CompoundTag();
            one.putString("name", p.name);
            one.putString("text", p.text);
            one.putBoolean("presented", p.presented);
            one.putBoolean("mine", p.who.equals(player.getUUID()));
            list.add(one);
        }
        tag.put("list", list);
        return tag;
    }

    /** 管理者・自動テスト：出し物を空にする。 */
    public static void reset(MinecraftServer server) {
        Data data = Data.get(server);
        data.programs.clear();
        data.lastWrite.clear();
        data.announced = false;
        data.setDirty();
    }
}
