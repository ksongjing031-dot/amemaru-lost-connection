package jp.amemaru.lostconnection.equipment;

import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.AnnouncementS2C;
import jp.amemaru.lostconnection.network.s2c.StoryTextS2C;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.progression.ProgressionService;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ユニーク装備の共通の決まり（12月7日。その19の3の4。Phase 0-A 23章「共通のルール」）。
 *
 * <ul>
 *   <li>唯一性【確定】：台帳（{@link Ledger}。サーバーにひとつ）に「どのユニーク装備を、誰が持っているか」を記録し、品ごとに固有の番号を
 *       付ける。台帳にない複製（番号のちがう品・番号のない2つ目）は、見つけ次第消え、管理者に記録が届く（いる人の持ち物を5秒ごとに見る）</li>
 *   <li>名前の刻印【確定】：品に「〇〇が手にした（n日目）」。譲渡されると「〇〇から△△へ（n日目）」と書き足されていく（持ち物の説明）</li>
 *   <li>入手の演出【確定】：本人の画面に専用の演出・サーバー全体に告知・ちなんだ称号「〇〇の継承者」</li>
 *   <li>取引【確定】：品ごとに「取引不可」「譲渡のみ可」「譲渡のみ可（最初の一回だけ）」。譲渡のみ可の品は、手渡し（ほかの人の持ち物に
 *       入る）で持ち主が替わる（フリマには出せない）</li>
 *   <li>失わない・倉庫【確定】：ダウンやデスペナルティでは持ち物は失わない（Phase 1 から）。倉庫には預けられる</li>
 *   <li>復元【確定】：管理者が台帳から作り直せる（新しい番号。前の品は、見つかると複製として消える）</li>
 *   <li>図鑑【確定】：すべてのユニーク装備と今の持ち主を、だれでもギルドの窓口で見られる。未入手は「？？？」</li>
 * </ul>
 * 一覧は 0-A 23章の17（{@link #ENTRIES}）。まだ作っていないもの（品がない）も、図鑑には「？？？」で並ぶ。
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class UniqueService {
    /** 品の NBT（台帳の番号・持ち主・譲渡の記録）。 */
    public static final String TAG = "AmemaruUnique";
    /** 持ち物を見る間（tick）。 */
    public static final int SCAN_TICKS = 100;

    /** 取引の決まり。 */
    public enum Trade {
        BOUND("bound"), GIVE("give"), GIVE_ONCE("give_once");

        private final String key;

        Trade(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /**
     * ユニーク装備ひとつ（23章の一覧の1行）。{@code items}：その品（形がいくつかあるものは、どれか1つ。剣と盾のように組のものは、
     * すべてで1つ）。{@code stamped}：その品を渡すところが、すでに持ち主の名前を説明に書いている（共通の「〇〇が手にした」を重ねない）。
     */
    public record Entry(String id, List<ResourceLocation> items, Trade trade, boolean set, boolean stamped) {
        public Component name() {
            return Component.translatable("unique.amemaru." + id);
        }

        public Component how() {
            return Component.translatable("unique.amemaru." + id + ".how");
        }

        /** ちなんだ称号「〇〇の継承者」。 */
        public ResourceLocation title() {
            return AmemaruMod.id("heir_" + id);
        }
    }

    private static List<ResourceLocation> ids(String... names) {
        List<ResourceLocation> out = new ArrayList<>();
        for (String n : names) {
            out.add(AmemaruMod.id(n));
        }
        return List.copyOf(out);
    }

    /** 0-A 23章の17のユニーク装備（一覧の順）。 */
    public static final List<Entry> ENTRIES = List.of(
            new Entry("futatsuna", ids("futatsuna_sword", "futatsuna_bow", "futatsuna_daggers", "futatsuna_gauntlets", "futatsuna_tome",
                    "futatsuna_bell_staff"), Trade.GIVE_ONCE, false, true),
            new Entry("emil_hammer", ids("emil_strike_hammer"), Trade.BOUND, false, true),
            new Entry("gate_key", ids("seventh_gate_key"), Trade.BOUND, false, false),
            new Entry("izelna_drop", ids("izelna_drop"), Trade.BOUND, false, false),
            new Entry("unbroken_spool", ids("unbroken_spool"), Trade.BOUND, false, false),
            new Entry("observer_gaze", ids("observer_gaze"), Trade.GIVE, false, false),
            new Entry("recall_bell", ids("recall_bell"), Trade.BOUND, false, true),
            new Entry("ember_oath", ids("ember_oath_sword", "ember_oath_shield"), Trade.BOUND, true, true),
            new Entry("okaeri_bookmark", ids("okaeri_bookmark"), Trade.BOUND, false, false),
            new Entry("heaven_feather", ids("heaven_feather"), Trade.BOUND, false, true),
            new Entry("pokka_rod", ids("pokka_rod"), Trade.GIVE, false, false),
            new Entry("lucky_knot", ids("lucky_knot"), Trade.GIVE, false, false),
            new Entry("true_eye_loupe", ids("true_eye_loupe"), Trade.BOUND, false, false),
            new Entry("first_page", ids("first_page"), Trade.BOUND, false, false),
            new Entry("zero_shard", ids("zero_shard"), Trade.BOUND, false, false),
            new Entry("rainbow_banner", ids("rainbow_banner"), Trade.GIVE, false, false),
            new Entry("festival_lantern", ids("festival_lantern"), Trade.GIVE, false, true));

    private UniqueService() {
    }

    @Nullable
    public static Entry entry(String id) {
        for (Entry e : ENTRIES) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return null;
    }

    /** その品のユニーク装備（一覧にない品なら null。祈願の★5 はユニークの色でも、ここには入らない）。 */
    @Nullable
    public static Entry entryOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        for (Entry e : ENTRIES) {
            if (e.items().contains(id)) {
                return e;
            }
        }
        return null;
    }

    // ================================================================ 台帳

    /** だれが、どのユニーク装備を持っているか（サーバーにひとつ）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_uniques";
        private final Map<String, CompoundTag> records = new LinkedHashMap<>();
        private long nextSerial = 1L;

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        /** その品の記録（番号・持ち主・入手の日・譲渡の記録）。まだなら null。 */
        @Nullable
        public CompoundTag record(String id) {
            CompoundTag tag = records.get(id);
            return tag == null ? null : tag.copy();
        }

        @Nullable
        public UUID holder(String id) {
            CompoundTag tag = records.get(id);
            return tag != null && tag.hasUUID("holder") ? tag.getUUID("holder") : null;
        }

        long serial(String id) {
            CompoundTag tag = records.get(id);
            return tag == null ? 0L : tag.getLong("serial");
        }

        long newSerial() {
            setDirty();
            return nextSerial++;
        }

        void put(String id, CompoundTag tag) {
            records.put(id, tag.copy());
            setDirty();
        }

        public void forget(String id) {
            if (records.remove(id) != null) {
                setDirty();
            }
        }

        public static Ledger load(CompoundTag tag) {
            Ledger ledger = new Ledger();
            CompoundTag all = tag.getCompound("Records");
            for (String key : all.getAllKeys()) {
                ledger.records.put(key, all.getCompound(key).copy());
            }
            ledger.nextSerial = Math.max(1L, tag.getLong("NextSerial"));
            return ledger;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag all = new CompoundTag();
            records.forEach((k, v) -> all.put(k, v.copy()));
            tag.put("Records", all);
            tag.putLong("NextSerial", nextSerial);
            return tag;
        }
    }

    // ================================================================ 入手

    /**
     * ユニーク装備を手にした（それぞれの品を渡すところから、渡す前に呼ぶ）。台帳に新しい番号と持ち主を書き、品に刻み、本人の画面の演出と、
     * ちなんだ称号「〇〇の継承者」。{@code announce} が true なら、サーバー全体にも告知する（渡すところが告知するなら false）。
     * 組の品（剣と盾）は、同じ番号をすべてに刻む。
     */
    public static void obtain(ServerPlayer player, List<ItemStack> stacks, String id, boolean announce) {
        Entry entry = entry(id);
        if (entry == null) {
            return;
        }
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        int day = ProgressionData.currentDay(server);
        CompoundTag record = new CompoundTag();
        record.putLong("serial", ledger.newSerial());
        record.putUUID("holder", player.getUUID());
        record.putString("holderName", player.getGameProfile().getName());
        record.putString("first", player.getGameProfile().getName());
        record.putInt("day", day);
        ListTag forms = new ListTag();
        for (ItemStack stack : stacks) {
            ResourceLocation item = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (item != null) {
                forms.add(net.minecraft.nbt.StringTag.valueOf(item.toString()));
            }
        }
        record.put("items", forms);
        record.put("history", new ListTag());
        ledger.put(id, record);
        for (ItemStack stack : stacks) {
            stamp(stack, id, record);
        }
        celebrate(player, entry);
        TitleService.grant(player, entry.title(), "unique:" + id);
        if (announce) {
            ProgressionService.broadcast(server, Component.translatable("message.amemaru.unique.obtained_all", player.getDisplayName(),
                    entry.name()), AnnouncementS2C.Kind.STORY);
        }
        AmemaruMod.LOGGER.info("[amemaru] Unique {} #{} -> {} (day {})", id, record.getLong("serial"), player.getGameProfile().getName(), day);
    }

    /** 品に台帳の番号・持ち主・譲渡の記録を刻む。 */
    static void stamp(ItemStack stack, String id, CompoundTag record) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putLong("serial", record.getLong("serial"));
        tag.putString("first", record.getString("first"));
        tag.putInt("day", record.getInt("day"));
        tag.put("history", record.getList("history", Tag.TAG_COMPOUND).copy());
        // 12月7日（その19の3の6）：共鳴の段階と、一緒に使った仲間の数（台帳から）
        if (record.getInt(UniqueResonance.STAGE) > 1) {
            tag.putInt(UniqueResonance.STAGE, record.getInt(UniqueResonance.STAGE));
        }
        int allies = record.getList("allies", Tag.TAG_STRING).size();
        if (allies > 0) {
            tag.putInt(UniqueResonance.TOGETHER, allies);
        }
        stack.getOrCreateTag().put(TAG, tag);
        Entry entry = entry(id);
        if (entry != null && entry.trade() == Trade.BOUND) {
            stack.getOrCreateTag().putBoolean(GearData.BOUND, true);
        }
    }

    /** 本人の画面の演出（真ん中に大きく・音・光の粒）。 */
    private static void celebrate(ServerPlayer player, Entry entry) {
        ModNetwork.sendTo(player, new StoryTextS2C(StoryTextS2C.Kind.TITLE, Component.translatable("message.amemaru.unique.title").getString(),
                entry.name().getString(), 100));
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 40, 0.6, 0.8, 0.6, 0.05);
    }

    // ================================================================ 唯一性（持ち物を見る）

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
    private static final Perf.Key PERF_TICK = Perf.key(UniqueService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().overworld().getGameTime() % SCAN_TICKS != 23) {
            return;
        }
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            scan(player);
        }
    }

    /** その人の持ち物のユニーク装備を、台帳と照らす（複製を消す・番号のない品を台帳に入れる・譲渡を書き足す）。 */
    public static void scan(ServerPlayer player) {
        List<ItemStack> all = new ArrayList<>(player.getInventory().items);
        all.addAll(player.getInventory().armor);
        all.addAll(player.getInventory().offhand);
        for (ItemStack stack : all) {
            Entry entry = entryOf(stack);
            if (entry != null) {
                check(player, stack, entry);
            }
        }
    }

    /** 照らした結果（自動テスト）。 */
    public enum Result { OK, ADOPTED, STAMPED, TRANSFERRED, REMOVED, MISPLACED }

    public static Result check(ServerPlayer player, ItemStack stack, Entry entry) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        CompoundTag record = ledger.record(entry.id());
        CompoundTag mark = stack.getTagElement(TAG);
        if (mark == null) {
            if (record == null) {
                // 台帳ができる前に渡った品：この人を持ち主として、台帳に入れる（告知はしない）
                obtainQuiet(player, stack, entry);
                return Result.ADOPTED;
            }
            if (player.getUUID().equals(ledger.holder(entry.id()))) {
                stamp(stack, entry.id(), record);
                return Result.STAMPED;
            }
            remove(player, stack, entry, "no serial");
            return Result.REMOVED;
        }
        if (record == null || mark.getLong("serial") != record.getLong("serial")) {
            remove(player, stack, entry, "serial " + mark.getLong("serial") + " (ledger " + (record == null ? "-" : record.getLong("serial")) + ")");
            return Result.REMOVED;
        }
        UUID holder = ledger.holder(entry.id());
        if (player.getUUID().equals(holder)) {
            if (!record.getString("holderName").equals(player.getGameProfile().getName())) {
                record.putString("holderName", player.getGameProfile().getName());
                ledger.put(entry.id(), record);
            }
            return Result.OK;
        }
        ListTag history = record.getList("history", Tag.TAG_COMPOUND);
        boolean may = entry.trade() == Trade.GIVE || entry.trade() == Trade.GIVE_ONCE && history.isEmpty();
        if (!may) {
            // 取引できない品が、ほかの人の持ち物にある（管理者が動かしたなど）。消さずに、管理者に知らせる
            report(server, Component.translatable("message.amemaru.unique.misplaced", entry.name(), player.getDisplayName(),
                    record.getString("holderName")));
            return Result.MISPLACED;
        }
        // 譲渡：「〇〇から△△へ」を書き足す
        CompoundTag move = new CompoundTag();
        move.putString("from", record.getString("holderName"));
        move.putString("to", player.getGameProfile().getName());
        move.putInt("day", ProgressionData.currentDay(server));
        history.add(move);
        record.put("history", history);
        record.putUUID("holder", player.getUUID());
        record.putString("holderName", player.getGameProfile().getName());
        ledger.put(entry.id(), record);
        stamp(stack, entry.id(), record);
        celebrate(player, entry);
        TitleService.grant(player, entry.title(), "unique transfer:" + entry.id());
        player.sendSystemMessage(Component.translatable("message.amemaru.unique.received", entry.name(), move.getString("from"))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        AmemaruMod.LOGGER.info("[amemaru] Unique {} #{} handed from {} to {}", entry.id(), record.getLong("serial"), move.getString("from"),
                move.getString("to"));
        return Result.TRANSFERRED;
    }

    private static void obtainQuiet(ServerPlayer player, ItemStack stack, Entry entry) {
        MinecraftServer server = player.server;
        Ledger ledger = Ledger.get(server);
        CompoundTag record = new CompoundTag();
        record.putLong("serial", ledger.newSerial());
        record.putUUID("holder", player.getUUID());
        record.putString("holderName", player.getGameProfile().getName());
        record.putString("first", player.getGameProfile().getName());
        record.putInt("day", ProgressionData.currentDay(server));
        record.put("history", new ListTag());
        ledger.put(entry.id(), record);
        stamp(stack, entry.id(), record);
        TitleService.grant(player, entry.title(), "unique ledger:" + entry.id());
        AmemaruMod.LOGGER.info("[amemaru] Unique {} adopted into the ledger for {}", entry.id(), player.getGameProfile().getName());
    }

    /** 台帳にない複製を消し、管理者に知らせる。 */
    private static void remove(ServerPlayer player, ItemStack stack, Entry entry, String why) {
        stack.setCount(0);
        player.sendSystemMessage(Component.translatable("message.amemaru.unique.removed", entry.name()).withStyle(ChatFormatting.GRAY));
        report(player.server, Component.translatable("message.amemaru.unique.removed_admin", entry.name(), player.getDisplayName(), why));
        AmemaruMod.LOGGER.warn("[amemaru] Removed a copy of unique {} from {} ({})", entry.id(), player.getGameProfile().getName(), why);
    }

    private static void report(MinecraftServer server, Component message) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.hasPermissions(2)) {
                p.sendSystemMessage(message.copy().withStyle(ChatFormatting.GOLD));
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] {}", message.getString());
    }

    // ================================================================ 復元・図鑑

    /**
     * 管理者：台帳から作り直す（新しい番号。前の品は、見つかると複製として消える）。{@code to} が持ち主と違えば、持ち主も替わる。
     * 作った品の数（品がないユニークなら0）。
     */
    public static int restore(ServerPlayer to, String id) {
        Entry entry = entry(id);
        CompoundTag record = Ledger.get(to.server).record(id);
        if (entry == null || entry.items().isEmpty()) {
            return 0;
        }
        List<ResourceLocation> items = new ArrayList<>();
        if (record != null) {
            for (Tag t : record.getList("items", Tag.TAG_STRING)) {
                ResourceLocation rl = ResourceLocation.tryParse(t.getAsString());
                if (rl != null && entry.items().contains(rl)) {
                    items.add(rl);
                }
            }
        }
        if (items.isEmpty()) {
            items = entry.set() ? entry.items() : List.of(entry.items().get(0));
        }
        List<ItemStack> stacks = new ArrayList<>();
        for (ResourceLocation rl : items) {
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item != null) {
                ItemStack stack = new ItemStack(item);
                jp.amemaru.lostconnection.accessory.AccessoryService.ensureRolled(stack, to.getRandom());
                stacks.add(stack);
            }
        }
        if (stacks.isEmpty()) {
            return 0;
        }
        CompoundTag keep = record == null ? null : record.copy();
        obtain(to, stacks, id, false);
        if (keep != null) {
            // はじめの持ち主・入手の日・譲渡の記録は残す（番号だけ新しく）
            Ledger ledger = Ledger.get(to.server);
            CompoundTag now = ledger.record(id);
            if (now != null) {
                now.putString("first", keep.getString("first"));
                now.putInt("day", keep.getInt("day"));
                ListTag history = keep.getList("history", Tag.TAG_COMPOUND).copy();
                if (keep.hasUUID("holder") && !keep.getUUID("holder").equals(to.getUUID())) {
                    CompoundTag move = new CompoundTag();
                    move.putString("from", keep.getString("holderName"));
                    move.putString("to", to.getGameProfile().getName());
                    move.putInt("day", ProgressionData.currentDay(to.server));
                    history.add(move);
                }
                now.put("history", history);
                // 12月7日（その19の3の6）：共鳴（一緒に使った仲間と段階）と、鍛え直し（世代の更新）も、作り直した品に戻す
                for (String key : new String[]{"allies", "reforged"}) {
                    if (keep.contains(key)) {
                        now.put(key, keep.get(key).copy());
                    }
                }
                if (keep.contains(UniqueResonance.STAGE)) {
                    now.putInt(UniqueResonance.STAGE, keep.getInt(UniqueResonance.STAGE));
                }
                if (keep.contains("reforge")) {
                    now.put("reforge", keep.getCompound("reforge").copy());
                }
                ledger.put(id, now);
                for (ItemStack stack : stacks) {
                    stamp(stack, id, now);
                    if (now.contains("reforge")) {
                        CompoundTag r = now.getCompound("reforge");
                        UniqueReforge.apply(stack, r.getInt("gen"), r.getDouble("bonus"), r.getString("smith"), r.getInt("day"));
                    }
                }
            }
        }
        for (ItemStack stack : stacks) {
            if (!to.getInventory().add(stack)) {
                to.drop(stack, false);
            }
        }
        AmemaruMod.LOGGER.info("[amemaru] Unique {} restored for {}", id, to.getGameProfile().getName());
        return stacks.size();
    }

    /** 図鑑（ギルドの窓口）：17のユニーク装備の名前・今の持ち主（未入手は「？？？」）・入手の手がかり・取引。 */
    public static ListTag codex(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        ListTag out = new ListTag();
        for (Entry e : ENTRIES) {
            CompoundTag one = new CompoundTag();
            CompoundTag record = ledger.record(e.id());
            boolean known = record != null;
            one.putString("name", known ? e.name().getString() : "？？？");
            one.putString("holder", known ? record.getString("holderName") : "");
            one.putInt("day", known ? record.getInt("day") : 0);
            one.putString("how", e.how().getString());
            one.putString("trade", Component.translatable("unique.amemaru.trade." + e.trade().key()).getString());
            out.add(one);
        }
        return out;
    }

    /** 管理者の {@code unique status}：番号・持ち主・譲渡の数。 */
    public static List<Component> describe(MinecraftServer server) {
        Ledger ledger = Ledger.get(server);
        List<Component> out = new ArrayList<>();
        for (Entry e : ENTRIES) {
            CompoundTag r = ledger.record(e.id());
            out.add(r == null ? Component.translatable("commands.amemaru.unique.none", e.id(), e.name())
                    : Component.translatable("commands.amemaru.unique.row", e.id(), e.name(), r.getLong("serial"), r.getString("holderName"),
                    r.getInt("day"), r.getList("history", Tag.TAG_COMPOUND).size()));
        }
        return out;
    }
}
