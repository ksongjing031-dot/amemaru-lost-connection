package jp.amemaru.lostconnection.town.events;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.admin.CityCommands;
import jp.amemaru.lostconnection.connection.ConnectionService;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleDefs;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.story.StoryState;
import jp.amemaru.lostconnection.town.FestivalService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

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
 * 週ごとの全員納品（12月21日。Phase 0-A 15章「週替わりのイベント」のサーバー目標。11章の6日目「第1週の全員納品の追い込み
 * （7日目が締め切り。達成すると記念碑の除幕）」・8日目「第2週の全員納品『霜銀と灼鋼』開始」・16日目「第3週の全員納品『光の糸』開始」）。
 *
 * <ul>
 *   <li>定義は {@code deliveries/*.json}（{@link DeliveryDef}）。目標の数は25人基準で、13章の人数補正（{@link ConnectionService#scale}。
 *       共同事業の目標と同じ）をかける</li>
 *   <li>受付の期間（{@code start_day}〜{@code end_day}）の間、ギルドの「催し」の画面の「手持ちを納める」で、手持ちの納める品を
 *       目標の残りまで納める（品はなくなる）。納めた数は、だれがいくつ納めたかと一緒に残る</li>
 *   <li>25%・50%・75%で、みんなに知らせる。締め切りの前の日は「追い込み」、締め切りの日は「最終日」を知らせる</li>
 *   <li>目標に届くと：物語の印（{@code flag}）・街に「育ったあとの形」を重ねる（{@code overlay}。1週目は塔前広場の記念碑の除幕）・
 *       みんなに知らせて、全員に記念品と称号（その場にいなかった人・あとから入った人にも、入ったときに渡す）</li>
 *   <li>締め切りの日が過ぎても届かなければ、受付を閉じる（品は戻らない。記念品と称号もない）</li>
 * </ul>
 */
public final class DeliveryService {
    /** 知らせる割合（%）。 */
    static final int[] MILESTONES = {25, 50, 75};
    /** 画面に出す、たくさん納めた人の数。 */
    static final int TOP = 5;
    /** 自動テストの間は、街に形を重ねない（街を建てるテストと重ならないように）。 */
    private static boolean testMode;

    private DeliveryService() {
    }

    public static void setTestMode(boolean value) {
        testMode = value;
    }

    // ================================================================ 台帳

    /** 全員納品ひとつの記録。 */
    public static final class Entry {
        final Map<ResourceLocation, Long> delivered = new LinkedHashMap<>();
        final Map<UUID, Long> by = new LinkedHashMap<>();
        final Map<UUID, String> names = new HashMap<>();
        final Set<UUID> rewarded = new LinkedHashSet<>();
        boolean done;
        int doneDay;
        boolean closed;
        int closedDay;
        int milestones;
        boolean started;
        boolean pushed;
        boolean lastDay;

        public long delivered(ResourceLocation item) {
            return delivered.getOrDefault(item, 0L);
        }

        public long by(UUID who) {
            return by.getOrDefault(who, 0L);
        }

        public boolean done() {
            return done;
        }

        public boolean rewarded(UUID who) {
            return rewarded.contains(who);
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            CompoundTag items = new CompoundTag();
            delivered.forEach((k, v) -> items.putLong(k.toString(), v));
            tag.put("delivered", items);
            ListTag people = new ListTag();
            for (Map.Entry<UUID, Long> e : by.entrySet()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("id", e.getKey());
                one.putString("name", names.getOrDefault(e.getKey(), "?"));
                one.putLong("amount", e.getValue());
                people.add(one);
            }
            tag.put("by", people);
            tag.put("rewarded", TownEvents.writeUuids(rewarded));
            tag.putBoolean("done", done);
            tag.putInt("doneDay", doneDay);
            tag.putBoolean("closed", closed);
            tag.putInt("closedDay", closedDay);
            tag.putInt("milestones", milestones);
            tag.putBoolean("started", started);
            tag.putBoolean("pushed", pushed);
            tag.putBoolean("lastDay", lastDay);
            return tag;
        }

        static Entry load(CompoundTag tag) {
            Entry e = new Entry();
            CompoundTag items = tag.getCompound("delivered");
            for (String key : items.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    e.delivered.put(id, items.getLong(key));
                }
            }
            for (Tag t : tag.getList("by", Tag.TAG_COMPOUND)) {
                CompoundTag one = (CompoundTag) t;
                if (one.hasUUID("id")) {
                    e.by.put(one.getUUID("id"), one.getLong("amount"));
                    e.names.put(one.getUUID("id"), one.getString("name"));
                }
            }
            TownEvents.readUuids(tag.getList("rewarded", Tag.TAG_COMPOUND), e.rewarded);
            e.done = tag.getBoolean("done");
            e.doneDay = tag.getInt("doneDay");
            e.closed = tag.getBoolean("closed");
            e.closedDay = tag.getInt("closedDay");
            e.milestones = tag.getInt("milestones");
            e.started = tag.getBoolean("started");
            e.pushed = tag.getBoolean("pushed");
            e.lastDay = tag.getBoolean("lastDay");
            return e;
        }
    }

    public static final class Data extends SavedData {
        private static final String NAME = "amemaru_deliveries";
        private final Map<ResourceLocation, Entry> entries = new HashMap<>();

        public static Data load(CompoundTag tag) {
            Data data = new Data();
            CompoundTag all = tag.getCompound("entries");
            for (String key : all.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    data.entries.put(id, Entry.load(all.getCompound(key)));
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag all = new CompoundTag();
            entries.forEach((k, v) -> all.put(k.toString(), v.save()));
            tag.put("entries", all);
            return tag;
        }

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, NAME);
        }

        public Entry entry(ResourceLocation id) {
            return entries.computeIfAbsent(id, k -> new Entry());
        }
    }

    // ================================================================ 状態

    /** 今の目標の数（25人基準 × 人数補正。13章）。 */
    public static long goal(MinecraftServer server, DeliveryDef.Goal goal) {
        return Math.max(1L, Math.round(goal.goal() * ConnectionService.scale(server)));
    }

    /** 状態：locked（受付前）・open（受付中）・done（達成）・closed（締め切りを過ぎた。届かなかった）。 */
    public static String status(MinecraftServer server, DeliveryDef def) {
        Entry e = Data.get(server).entry(def.id());
        if (e.done) {
            return "done";
        }
        int day = TownEvents.day(server);
        if (e.closed || day > def.endDay()) {
            return "closed";
        }
        return day < def.startDay() ? "locked" : "open";
    }

    /** 達成した全員納品の、育ったあとの形（街を建て直しても重ねる。{@code CityCommands}）。 */
    public static Set<String> builtOverlays(MinecraftServer server) {
        Set<String> out = new LinkedHashSet<>();
        Data data = Data.get(server);
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            if (!def.overlay().isEmpty() && data.entry(def.id()).done) {
                out.add(def.overlay());
            }
        }
        return out;
    }

    /** 受付中の全員納品（なければ null）。 */
    @Nullable
    public static DeliveryDef current(MinecraftServer server) {
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            if ("open".equals(status(server, def))) {
                return def;
            }
        }
        return null;
    }

    /** 進み具合（0〜100。品ごとに目標までで数え、全体の目標の合計で割る）。 */
    public static int percent(MinecraftServer server, DeliveryDef def) {
        Entry e = Data.get(server).entry(def.id());
        long sum = 0;
        long goal = 0;
        for (DeliveryDef.Goal g : def.items()) {
            long target = goal(server, g);
            sum += Math.min(target, e.delivered(g.item()));
            goal += target;
        }
        return goal <= 0 ? 0 : (int) Math.min(100L, sum * 100L / goal);
    }

    public static boolean reached(MinecraftServer server, DeliveryDef def) {
        Entry e = Data.get(server).entry(def.id());
        for (DeliveryDef.Goal g : def.items()) {
            if (e.delivered(g.item()) < goal(server, g)) {
                return false;
            }
        }
        return true;
    }

    static Item item(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null ? Items.AIR : item;
    }

    static Component itemName(ResourceLocation id) {
        return new ItemStack(item(id)).getHoverName();
    }

    /** 手持ち（持ち物の36マス）の、その品の数。 */
    static long count(ServerPlayer player, Item item) {
        long n = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(item)) {
                n += stack.getCount();
            }
        }
        return n;
    }

    /** 手持ちから、その品を max まで取る。取った数。 */
    static long take(ServerPlayer player, Item item, long max) {
        long taken = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (taken >= max) {
                break;
            }
            if (!stack.isEmpty() && stack.is(item)) {
                int n = (int) Math.min(stack.getCount(), max - taken);
                stack.shrink(n);
                taken += n;
            }
        }
        if (taken > 0) {
            player.getInventory().setChanged();
        }
        return taken;
    }

    // ================================================================ 納める

    /** 手持ちの納める品を、目標の残りまで納める。できなければ、わけの翻訳キー。 */
    @Nullable
    public static String give(ServerPlayer player) {
        MinecraftServer server = player.server;
        DeliveryDef def = current(server);
        if (def == null) {
            return "town_event.amemaru.error.delivery_closed";
        }
        Data data = Data.get(server);
        Entry e = data.entry(def.id());
        long total = 0;
        for (DeliveryDef.Goal g : def.items()) {
            long left = goal(server, g) - e.delivered(g.item());
            if (left <= 0) {
                continue;
            }
            long taken = take(player, item(g.item()), left);
            if (taken > 0) {
                e.delivered.merge(g.item(), taken, Long::sum);
                total += taken;
                player.sendSystemMessage(Component.translatable("town_event.amemaru.delivery.gave", itemName(g.item()), taken,
                        e.delivered(g.item()), goal(server, g)).withStyle(ChatFormatting.GOLD));
            }
        }
        if (total <= 0) {
            return "town_event.amemaru.error.delivery_nothing";
        }
        e.by.merge(player.getUUID(), total, Long::sum);
        e.names.put(player.getUUID(), player.getGameProfile().getName());
        data.setDirty();
        player.sendSystemMessage(Component.translatable("town_event.amemaru.delivery.thanks", def.name(), e.by(player.getUUID()))
                .withStyle(ChatFormatting.YELLOW));
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.1F);
        TownEvents.award(player, "delivery:" + def.id().getPath());
        check(server, def);
        return null;
    }

    /** 管理者・自動テスト：納めたことにする（手持ちは減らさない。だれの分にも数えない）。 */
    public static void adminAdd(MinecraftServer server, DeliveryDef def, ResourceLocation itemId, long amount) {
        Data data = Data.get(server);
        Entry e = data.entry(def.id());
        e.delivered.merge(itemId, amount, Long::sum);
        if (e.delivered(itemId) < 0) {
            e.delivered.put(itemId, 0L);
        }
        data.setDirty();
        check(server, def);
    }

    /** 区切りの知らせと、目標に届いたかを確かめる。 */
    static void check(MinecraftServer server, DeliveryDef def) {
        Data data = Data.get(server);
        Entry e = data.entry(def.id());
        if (e.done || e.closed) {
            return;
        }
        int percent = percent(server, def);
        for (int i = 0; i < MILESTONES.length; i++) {
            int bit = 1 << i;
            if (percent >= MILESTONES[i] && (e.milestones & bit) == 0) {
                e.milestones |= bit;
                data.setDirty();
                if (percent < 100) {
                    TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.milestone", def.name(), MILESTONES[i])
                            .withStyle(ChatFormatting.AQUA));
                }
            }
        }
        if (reached(server, def)) {
            complete(server, def);
        }
    }

    /** 達成：印・街の形・知らせ・全員に記念品と称号。 */
    public static boolean complete(MinecraftServer server, DeliveryDef def) {
        Data data = Data.get(server);
        Entry e = data.entry(def.id());
        if (e.done) {
            return false;
        }
        e.done = true;
        e.closed = false;
        e.doneDay = TownEvents.day(server);
        data.setDirty();
        StoryState.get(server).add(def.flag());
        boolean placed = !testMode && !def.overlay().isEmpty() && CityCommands.placeOverlay(server.overworld(), def.overlay());
        TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.done", def.name(), def.result())
                .withStyle(ChatFormatting.GOLD));
        TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.done2", e.by.size()).withStyle(ChatFormatting.YELLOW));
        TownEvents.titleAll(server, Component.translatable("town_event.amemaru.delivery.done_title").withStyle(ChatFormatting.GOLD),
                Component.literal(def.result()).withStyle(ChatFormatting.YELLOW));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.6F, 1.0F);
        }
        FestivalService.fireworks(server, 6);
        TownEvents.chronicle(server, "chronicle.amemaru.delivery_done", List.of(def.name(), def.result()));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            reward(player, def);
        }
        AmemaruMod.LOGGER.info("[amemaru][delivery] {} reached on day {} (overlay {}: {})", def.id(), e.doneDay, def.overlay(), placed);
        return true;
    }

    /** 記念品と称号を渡す（まだなら）。渡したら true。 */
    public static boolean reward(ServerPlayer player, DeliveryDef def) {
        if (player instanceof net.minecraftforge.common.util.FakePlayer && !testMode) {
            return false;
        }
        Data data = Data.get(player.server);
        Entry e = data.entry(def.id());
        if (!e.done || !e.rewarded.add(player.getUUID())) {
            return false;
        }
        data.setDirty();
        ItemStack memento = new ItemStack(item(def.memento()));
        Component mementoName = memento.getHoverName();
        if (!memento.isEmpty() && !player.getInventory().add(memento)) {
            player.drop(memento, false);
        }
        TitleService.onEvent(player, def.title().getPath());
        TitleDef title = TitleDefs.get(def.title());
        player.sendSystemMessage(Component.translatable("town_event.amemaru.delivery.reward", def.name(), mementoName,
                title == null ? def.title().toString() : title.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** 入ったとき：達成した全員納品の記念品と称号（まだなら）と、受付中の全員納品の進み具合。 */
    static void onLoggedIn(ServerPlayer player) {
        MinecraftServer server = player.server;
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            if (Data.get(server).entry(def.id()).done) {
                reward(player, def);
            }
        }
        DeliveryDef open = current(server);
        if (open != null) {
            player.sendSystemMessage(Component.translatable("town_event.amemaru.delivery.login", open.name(), percent(server, open),
                    open.endDay()).withStyle(ChatFormatting.AQUA));
        }
    }

    // ================================================================ 日が変わる

    /**
     * 受付中なのに、まだ始まりを知らせていなければ知らせる（サーバーを1日目のまま開いたときなど、日が変わらずに受付が始まったとき）。
     * 人がいるときだけ。
     */
    static void tick(MinecraftServer server) {
        if (server.getPlayerList().getPlayerCount() <= 0) {
            return;
        }
        DeliveryDef def = current(server);
        if (def != null && !Data.get(server).entry(def.id()).started) {
            onDayChanged(server, def.startDay() - 1, TownEvents.day(server));
        }
    }

    static void onDayChanged(MinecraftServer server, int before, int now) {
        Data data = Data.get(server);
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            Entry e = data.entry(def.id());
            if (e.done) {
                continue;
            }
            if (now > def.endDay()) {
                if (!e.closed) {
                    e.closed = true;
                    e.closedDay = now;
                    data.setDirty();
                    TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.missed", def.name(),
                            percent(server, def)).withStyle(ChatFormatting.AQUA));
                    TownEvents.chronicle(server, "chronicle.amemaru.delivery_missed", List.of(def.name()));
                }
                continue;
            }
            if (now < def.startDay()) {
                continue;
            }
            if (!e.started) {
                e.started = true;
                data.setDirty();
                TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.start", def.name(), goalsText(server, def),
                        def.result(), def.endDay()).withStyle(ChatFormatting.GOLD));
                TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.how").withStyle(ChatFormatting.YELLOW));
            }
            if (now == def.endDay() - 1 && def.endDay() - 1 > def.startDay() && !e.pushed) {
                // 0-A 11章の6日目「第1週の全員納品の追い込み（7日目が締め切り）」
                e.pushed = true;
                data.setDirty();
                TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.push", def.name(), percent(server, def),
                        def.endDay(), def.result()).withStyle(ChatFormatting.GOLD));
            }
            if (now == def.endDay() && !e.lastDay) {
                e.lastDay = true;
                data.setDirty();
                TownEvents.broadcast(server, Component.translatable("town_event.amemaru.delivery.last_day", def.name(), percent(server, def))
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /** 「古代石 5,000個」など（今の目標）。 */
    static Component goalsText(MinecraftServer server, DeliveryDef def) {
        Component out = Component.empty();
        boolean first = true;
        for (DeliveryDef.Goal g : def.items()) {
            if (!first) {
                out = out.copy().append(Component.translatable("town_event.amemaru.delivery.and"));
            }
            out = out.copy().append(Component.translatable("town_event.amemaru.delivery.goal", itemName(g.item()),
                    String.format("%,d", goal(server, g))));
            first = false;
        }
        return out;
    }

    // ================================================================ 画面

    static CompoundTag screenTag(ServerPlayer player) {
        MinecraftServer server = player.server;
        Data data = Data.get(server);
        CompoundTag tag = new CompoundTag();
        DeliveryDef cur = current(server);
        tag.putString("current", cur == null ? "" : cur.id().toString());
        ListTag list = new ListTag();
        for (DeliveryDef def : DeliveryDefs.ordered()) {
            Entry e = data.entry(def.id());
            CompoundTag one = new CompoundTag();
            one.putString("id", def.id().toString());
            one.putInt("order", def.order());
            one.putString("name", def.name());
            one.putString("theme", def.theme());
            one.putString("result", def.result());
            one.putInt("start", def.startDay());
            one.putInt("end", def.endDay());
            one.putString("status", status(server, def));
            one.putInt("percent", percent(server, def));
            one.putInt("doneDay", e.doneDay);
            one.putLong("mine", e.by(player.getUUID()));
            one.putInt("people", e.by.size());
            ListTag items = new ListTag();
            for (DeliveryDef.Goal g : def.items()) {
                CompoundTag it = new CompoundTag();
                it.putString("item", g.item().toString());
                it.putLong("goal", goal(server, g));
                it.putLong("delivered", e.delivered(g.item()));
                it.putLong("have", count(player, item(g.item())));
                items.add(it);
            }
            one.put("items", items);
            List<Map.Entry<UUID, Long>> top = new ArrayList<>(e.by.entrySet());
            top.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
            ListTag people = new ListTag();
            for (int i = 0; i < Math.min(TOP, top.size()); i++) {
                CompoundTag p = new CompoundTag();
                p.putString("name", e.names.getOrDefault(top.get(i).getKey(), "?"));
                p.putLong("amount", top.get(i).getValue());
                people.add(p);
            }
            one.put("top", people);
            list.add(one);
        }
        tag.put("list", list);
        return tag;
    }

    // ================================================================ 管理者

    /** 管理者・自動テスト：その全員納品の記録を消し、印を外す（重ねた街の形は、そのまま）。 */
    public static void reset(MinecraftServer server, DeliveryDef def) {
        Data data = Data.get(server);
        data.entries.remove(def.id());
        data.setDirty();
        StoryState.get(server).remove(def.flag());
    }
}
