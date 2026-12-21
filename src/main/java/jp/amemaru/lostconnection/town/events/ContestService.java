package jp.amemaru.lostconnection.town.events;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.accessory.AccessoryData;
import jp.amemaru.lostconnection.accessory.AccessoryItem;
import jp.amemaru.lostconnection.equipment.GearData;
import jp.amemaru.lostconnection.equipment.GearItem;
import jp.amemaru.lostconnection.equipment.GearSlot;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.town.FestivalService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 職人週間と生産品評会（12月21日。Phase 0-A 11章の8日目「職人週間（生産品評会の募集）」・12日目「生産品評会（投票・表彰）」、
 * 15章「生産品評会：12日目。武器・防具・アクセサリーの部門ごとに出品し、全員の投票で表彰。戦闘が苦手な人の役割：主役（生産職）」）。
 *
 * <ul>
 *   <li>出品（8日目から、投票が始まるまで）：ギルドの「催し」の画面の「品評会」で、手に持っている品を出品する。出せるのは、
 *       自分で作った武器・防具（盾を含む）・アクセサリー（作り手の印が本人のもの）。部門ごとに一人1品（出しなおせる・取り下げられる）。
 *       品は手元に残る（出品するのは、その時の姿の写し）</li>
 *   <li>投票（12日目の朝に自動で始まる。管理者の {@code event start contest} で早めにも）：部門ごとに一人1票。自分の品には入れられない。
 *       締め切りまで入れなおせる</li>
 *   <li>表彰（管理者の {@code event stop contest}。しなければ13日目の朝）：部門ごとに票の多い順（同じ票なら先に出した品）。1票以上の
 *       一等に、部門ごとの限定称号。結果をみんなに知らせ、冒険日誌に残す</li>
 *   <li>出品した人・投票した人に、13章「イベント参加」のCP（1日1回）</li>
 * </ul>
 */
public final class ContestService {
    /** 出品が始まる日（職人週間）。 */
    public static final int ENTRY_DAY = 8;
    /** 投票の日（生産品評会）。 */
    public static final int VOTE_DAY = 12;
    /** 結果で名前を出す順位。 */
    static final int SHOW_RANK = 3;

    /** 部門。 */
    public enum Category {
        WEAPON, ARMOR, ACCESSORY;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public String key() {
            return "town_event.amemaru.contest.category." + id();
        }

        @Nullable
        public static Category byId(String id) {
            for (Category c : values()) {
                if (c.id().equals(id)) {
                    return c;
                }
            }
            return null;
        }
    }

    private ContestService() {
    }

    // ================================================================ 台帳

    /** 出品ひとつ。 */
    public record Entry(UUID who, String name, CompoundTag item, String itemName, long at) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("who", who);
            tag.putString("name", name);
            tag.put("item", item);
            tag.putString("itemName", itemName);
            tag.putLong("at", at);
            return tag;
        }

        static Entry load(CompoundTag tag) {
            return new Entry(tag.getUUID("who"), tag.getString("name"), tag.getCompound("item"), tag.getString("itemName"), tag.getLong("at"));
        }
    }

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_contest";
        final Map<Category, Map<UUID, Entry>> entries = new EnumMap<>(Category.class);
        final Map<Category, Map<UUID, UUID>> votes = new EnumMap<>(Category.class);
        boolean voting;
        boolean done;
        boolean autoOpened;
        boolean announced;
        long voteEnd;
        int doneDay;
        /** 結果（部門ごとの、出品の持ち主と票の数。票の多い順）。 */
        final Map<Category, List<CompoundTag>> results = new EnumMap<>(Category.class);
        final Set<UUID> entered = new LinkedHashSet<>();
        final Set<UUID> voted = new LinkedHashSet<>();

        Data() {
            for (Category c : Category.values()) {
                entries.put(c, new LinkedHashMap<>());
                votes.put(c, new HashMap<>());
                results.put(c, new ArrayList<>());
            }
        }

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            for (Category c : Category.values()) {
                for (Tag t : tag.getList("entries_" + c.id(), Tag.TAG_COMPOUND)) {
                    CompoundTag one = (CompoundTag) t;
                    if (one.hasUUID("who")) {
                        Entry e = Entry.load(one);
                        data.entries.get(c).put(e.who(), e);
                    }
                }
                for (Tag t : tag.getList("votes_" + c.id(), Tag.TAG_COMPOUND)) {
                    CompoundTag one = (CompoundTag) t;
                    if (one.hasUUID("voter") && one.hasUUID("target")) {
                        data.votes.get(c).put(one.getUUID("voter"), one.getUUID("target"));
                    }
                }
                for (Tag t : tag.getList("results_" + c.id(), Tag.TAG_COMPOUND)) {
                    data.results.get(c).add((CompoundTag) t);
                }
            }
            data.voting = tag.getBoolean("voting");
            data.done = tag.getBoolean("done");
            data.autoOpened = tag.getBoolean("autoOpened");
            data.announced = tag.getBoolean("announced");
            data.voteEnd = tag.getLong("voteEnd");
            data.doneDay = tag.getInt("doneDay");
            TownEvents.readUuids(tag.getList("entered", Tag.TAG_COMPOUND), data.entered);
            TownEvents.readUuids(tag.getList("voted", Tag.TAG_COMPOUND), data.voted);
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            for (Category c : Category.values()) {
                ListTag list = new ListTag();
                entries.get(c).values().forEach(e -> list.add(e.save()));
                tag.put("entries_" + c.id(), list);
                ListTag votesTag = new ListTag();
                for (Map.Entry<UUID, UUID> v : votes.get(c).entrySet()) {
                    CompoundTag one = new CompoundTag();
                    one.putUUID("voter", v.getKey());
                    one.putUUID("target", v.getValue());
                    votesTag.add(one);
                }
                tag.put("votes_" + c.id(), votesTag);
                ListTag resultTag = new ListTag();
                resultTag.addAll(results.get(c));
                tag.put("results_" + c.id(), resultTag);
            }
            tag.putBoolean("voting", voting);
            tag.putBoolean("done", done);
            tag.putBoolean("autoOpened", autoOpened);
            tag.putBoolean("announced", announced);
            tag.putLong("voteEnd", voteEnd);
            tag.putInt("doneDay", doneDay);
            tag.put("entered", TownEvents.writeUuids(entered));
            tag.put("voted", TownEvents.writeUuids(voted));
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public Map<UUID, Entry> entries(Category c) {
            return entries.get(c);
        }

        public Map<UUID, UUID> votes(Category c) {
            return votes.get(c);
        }
    }

    // ================================================================ 状態

    /** 状態：before（8日目の前）・entry（出品の受付）・voting（投票）・done（表彰のあと）。 */
    public static String phase(MinecraftServer server) {
        Data data = Data.get(server);
        if (data.done) {
            return "done";
        }
        if (data.voting) {
            return "voting";
        }
        return TownEvents.day(server) >= ENTRY_DAY ? "entry" : "before";
    }

    public static boolean voting(MinecraftServer server) {
        return Data.get(server).voting;
    }

    /** 品の部門（出せない品なら null）。武器は武器、盾と防具は防具、アクセサリーはアクセサリー。 */
    @Nullable
    public static Category categoryOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof AccessoryItem) {
            return Category.ACCESSORY;
        }
        if (stack.getItem() instanceof GearItem gear) {
            return gear.gearSlot() == GearSlot.WEAPON ? Category.WEAPON : Category.ARMOR;
        }
        return null;
    }

    /** 作り手のUUID（工房の店主が作った品・ドロップの品は null）。 */
    @Nullable
    public static UUID crafterOf(ItemStack stack) {
        if (stack.getItem() instanceof AccessoryItem) {
            CompoundTag tag = stack.getTagElement(AccessoryData.TAG);
            return tag != null && tag.hasUUID("crafterId") ? tag.getUUID("crafterId") : null;
        }
        return GearData.crafterId(stack);
    }

    // ================================================================ 出品・投票

    /** 手に持っている品を出品する。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String enter(ServerPlayer player) {
        MinecraftServer server = player.server;
        String phase = phase(server);
        if (!"entry".equals(phase)) {
            return "before".equals(phase) ? "town_event.amemaru.error.contest_not_yet" : "town_event.amemaru.error.contest_entry_closed";
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return "town_event.amemaru.error.contest_empty_hand";
        }
        Category category = categoryOf(stack);
        if (category == null) {
            return "town_event.amemaru.error.contest_kind";
        }
        if (!player.getUUID().equals(crafterOf(stack))) {
            return "town_event.amemaru.error.contest_not_mine";
        }
        Data data = Data.get(server);
        String itemName = stack.getHoverName().getString();
        boolean again = data.entries(category).containsKey(player.getUUID());
        data.entries(category).put(player.getUUID(), new Entry(player.getUUID(), player.getGameProfile().getName(),
                stack.copyWithCount(1).save(new CompoundTag()), itemName, System.currentTimeMillis()));
        data.setDirty();
        player.sendSystemMessage(Component.translatable(again ? "town_event.amemaru.contest.entered_again" : "town_event.amemaru.contest.entered",
                Component.translatable(category.key()), itemName).withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
        if (data.entered.add(player.getUUID())) {
            data.setDirty();
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.entered_all", player.getGameProfile().getName(),
                    Component.translatable(category.key()), itemName).withStyle(ChatFormatting.YELLOW));
        }
        TownEvents.award(player, "contest_entry");
        return null;
    }

    /** 出品を取り下げる（出品の受付の間）。 */
    @Nullable
    public static String withdraw(ServerPlayer player, @Nullable Category category) {
        if (category == null) {
            return "town_event.amemaru.error.contest_unknown";
        }
        if (!"entry".equals(phase(player.server))) {
            return "town_event.amemaru.error.contest_entry_closed";
        }
        Data data = Data.get(player.server);
        if (data.entries(category).remove(player.getUUID()) == null) {
            return "town_event.amemaru.error.contest_unknown";
        }
        data.setDirty();
        player.sendSystemMessage(Component.translatable("town_event.amemaru.contest.withdrawn", Component.translatable(category.key()))
                .withStyle(ChatFormatting.YELLOW));
        return null;
    }

    /** 投票する（入れなおせる）。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String vote(ServerPlayer player, @Nullable Category category, UUID target) {
        MinecraftServer server = player.server;
        if (category == null) {
            return "town_event.amemaru.error.contest_unknown";
        }
        if (!voting(server)) {
            return "done".equals(phase(server)) ? "town_event.amemaru.error.contest_done" : "town_event.amemaru.error.contest_vote_not_yet";
        }
        Data data = Data.get(server);
        Entry entry = data.entries(category).get(target);
        if (entry == null) {
            return "town_event.amemaru.error.contest_unknown";
        }
        if (target.equals(player.getUUID())) {
            return "town_event.amemaru.error.contest_own";
        }
        data.votes(category).put(player.getUUID(), target);
        data.setDirty();
        player.sendSystemMessage(Component.translatable("town_event.amemaru.contest.voted", Component.translatable(category.key()),
                entry.itemName(), entry.name()).withStyle(ChatFormatting.GOLD));
        player.level().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 1.4F);
        if (data.voted.add(player.getUUID())) {
            data.setDirty();
        }
        TownEvents.award(player, "contest_vote");
        return null;
    }

    /** その出品の票の数。 */
    public static int votesFor(Data data, Category category, UUID target) {
        int n = 0;
        for (UUID t : data.votes(category).values()) {
            if (t.equals(target)) {
                n++;
            }
        }
        return n;
    }

    // ================================================================ 投票をひらく・表彰

    /** 投票をひらく（出品の受付を締め切る）。{@code minutes} があれば、その分のあとに表彰。ひらけなければ false。 */
    public static boolean openVoting(MinecraftServer server, int minutes) {
        Data data = Data.get(server);
        if (data.voting || data.done || TownEvents.day(server) < ENTRY_DAY) {
            return false;
        }
        data.voting = true;
        data.voteEnd = minutes > 0 ? System.currentTimeMillis() + minutes * 60_000L : 0L;
        data.setDirty();
        int count = 0;
        for (Category c : Category.values()) {
            count += data.entries(c).size();
        }
        TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.vote_start", count).withStyle(ChatFormatting.GOLD));
        TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.vote_how").withStyle(ChatFormatting.YELLOW));
        TownEvents.titleAll(server, Component.translatable("town_event.amemaru.contest.title").withStyle(ChatFormatting.GOLD),
                Component.translatable("town_event.amemaru.contest.vote_subtitle").withStyle(ChatFormatting.YELLOW));
        TownEvents.chime(server);
        AmemaruMod.LOGGER.info("[amemaru][contest] voting opened ({} entries, {} minutes)", count, minutes);
        return true;
    }

    /** 投票を締め切って表彰する。ひらいていなければ false。 */
    public static boolean closeVoting(MinecraftServer server) {
        Data data = Data.get(server);
        if (!data.voting) {
            return false;
        }
        data.voting = false;
        data.voteEnd = 0;
        data.done = true;
        data.doneDay = TownEvents.day(server);
        data.setDirty();
        TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.result_head").withStyle(ChatFormatting.GOLD));
        List<String> winners = new ArrayList<>();
        for (Category c : Category.values()) {
            List<Entry> ranked = new ArrayList<>(data.entries(c).values());
            ranked.sort((a, b) -> {
                int byVotes = Integer.compare(votesFor(data, c, b.who()), votesFor(data, c, a.who()));
                return byVotes != 0 ? byVotes : Long.compare(a.at(), b.at());
            });
            List<CompoundTag> result = data.results.get(c);
            result.clear();
            for (Entry e : ranked) {
                CompoundTag one = new CompoundTag();
                one.putUUID("who", e.who());
                one.putString("name", e.name());
                one.putString("itemName", e.itemName());
                one.putInt("votes", votesFor(data, c, e.who()));
                result.add(one);
            }
            if (ranked.isEmpty()) {
                TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.result_none", Component.translatable(c.key()))
                        .withStyle(ChatFormatting.GRAY));
                continue;
            }
            for (int i = 0; i < Math.min(SHOW_RANK, ranked.size()); i++) {
                Entry e = ranked.get(i);
                TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.result_line", Component.translatable(c.key()),
                        i + 1, e.name(), e.itemName(), votesFor(data, c, e.who())).withStyle(i == 0 ? ChatFormatting.YELLOW : ChatFormatting.WHITE));
            }
            Entry top = ranked.get(0);
            if (votesFor(data, c, top.who()) > 0) {
                winners.add(top.name());
                // 部門ごとの限定称号（いない人には、次に入ったときに渡る）
                TitleService.onFirst(server, "contest_" + c.id(), List.of(top.who()), List.of(top.name()));
                TownEvents.chronicle(server, "chronicle.amemaru.contest_winner", List.of(Component.translatable(c.key()).getString(),
                        top.name(), top.itemName()));
            }
        }
        TownEvents.titleAll(server, Component.translatable("town_event.amemaru.contest.result_title").withStyle(ChatFormatting.GOLD),
                Component.literal(winners.isEmpty() ? "" : String.join("・", winners)).withStyle(ChatFormatting.YELLOW));
        FestivalService.fireworks(server, 6);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.6F, 1.0F);
        }
        AmemaruMod.LOGGER.info("[amemaru][contest] awarded on day {} (winners: {})", data.doneDay, winners);
        return true;
    }

    /** 時が来たら表彰（管理者が分を書いて投票をひらいたとき）。 */
    static void tick(MinecraftServer server, long now) {
        Data data = Data.get(server);
        if (data.voting && data.voteEnd > 0 && now >= data.voteEnd) {
            closeVoting(server);
        }
    }

    static void onDayChanged(MinecraftServer server, int before, int now) {
        Data data = Data.get(server);
        if (data.done) {
            return;
        }
        if (now >= ENTRY_DAY && now < VOTE_DAY && !data.announced) {
            // 職人週間：品評会の出品の受付
            data.announced = true;
            data.setDirty();
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.week_start").withStyle(ChatFormatting.GOLD));
            TownEvents.broadcast(server, Component.translatable("town_event.amemaru.contest.week_how", VOTE_DAY).withStyle(ChatFormatting.YELLOW));
            TownEvents.titleAll(server, Component.translatable("town_event.amemaru.contest.week_title").withStyle(ChatFormatting.GOLD),
                    Component.translatable("town_event.amemaru.contest.week_subtitle").withStyle(ChatFormatting.YELLOW));
        }
        if (now >= VOTE_DAY + 1 && data.voting) {
            closeVoting(server);
        } else if (now >= VOTE_DAY && !data.voting && !data.autoOpened) {
            data.autoOpened = true;
            data.setDirty();
            openVoting(server, 0);
        }
    }

    static void onLoggedIn(ServerPlayer player) {
        String phase = phase(player.server);
        if ("voting".equals(phase)) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.contest.vote_how").withStyle(ChatFormatting.YELLOW));
        } else if ("entry".equals(phase) && TownEvents.day(player.server) < VOTE_DAY) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.contest.week_how", VOTE_DAY).withStyle(ChatFormatting.YELLOW));
        }
    }

    // ================================================================ 画面

    static CompoundTag screenTag(ServerPlayer player) {
        MinecraftServer server = player.server;
        Data data = Data.get(server);
        CompoundTag tag = new CompoundTag();
        tag.putString("phase", phase(server));
        tag.putInt("entryDay", ENTRY_DAY);
        tag.putInt("voteDay", VOTE_DAY);
        boolean showVotes = data.done;
        for (Category c : Category.values()) {
            ListTag list = new ListTag();
            List<Entry> entries = new ArrayList<>(data.entries(c).values());
            if (showVotes) {
                entries.sort((a, b) -> Integer.compare(votesFor(data, c, b.who()), votesFor(data, c, a.who())));
            }
            UUID myVote = data.votes(c).get(player.getUUID());
            for (Entry e : entries) {
                CompoundTag one = new CompoundTag();
                one.putUUID("who", e.who());
                one.putString("name", e.name());
                one.putString("itemName", e.itemName());
                one.put("item", e.item());
                one.putBoolean("mine", e.who().equals(player.getUUID()));
                one.putBoolean("myVote", e.who().equals(myVote));
                if (showVotes) {
                    one.putInt("votes", votesFor(data, c, e.who()));
                }
                list.add(one);
            }
            tag.put(c.id(), list);
        }
        return tag;
    }

    // ================================================================ 管理者

    /** 管理者：その人の出品を外す（ふさわしくない名前の品など）。外したら true。 */
    public static boolean adminRemove(MinecraftServer server, UUID who, @Nullable Category category) {
        Data data = Data.get(server);
        boolean removed = false;
        for (Category c : Category.values()) {
            if ((category == null || category == c) && data.entries(c).remove(who) != null) {
                data.votes(c).values().removeIf(t -> t.equals(who));
                removed = true;
            }
        }
        if (removed) {
            data.setDirty();
        }
        return removed;
    }

    /** 管理者・自動テスト：品評会を初めに戻す（称号はそのまま）。 */
    public static void reset(MinecraftServer server) {
        Data data = Data.get(server);
        for (Category c : Category.values()) {
            data.entries(c).clear();
            data.votes(c).clear();
            data.results.get(c).clear();
        }
        data.voting = false;
        data.done = false;
        data.autoOpened = false;
        data.announced = false;
        data.voteEnd = 0;
        data.doneDay = 0;
        data.entered.clear();
        data.voted.clear();
        data.setDirty();
    }
}
