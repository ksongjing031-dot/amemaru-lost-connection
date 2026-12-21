package jp.amemaru.lostconnection.tower.finale;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jp.amemaru.lostconnection.AmemaruMod;
import jp.amemaru.lostconnection.connection.ConnectionCategory;
import jp.amemaru.lostconnection.connection.ConnectionData;
import jp.amemaru.lostconnection.fishing.FishDef;
import jp.amemaru.lostconnection.fishing.FishDefs;
import jp.amemaru.lostconnection.fishing.FishingRecord;
import jp.amemaru.lostconnection.guild.GuildCounters;
import jp.amemaru.lostconnection.guild.GuildState;
import jp.amemaru.lostconnection.guild.TitleDef;
import jp.amemaru.lostconnection.guild.TitleService;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.FinaleS2C;
import jp.amemaru.lostconnection.npc.NpcDef;
import jp.amemaru.lostconnection.npc.NpcDefs;
import jp.amemaru.lostconnection.player.PlayerData;
import jp.amemaru.lostconnection.player.PlayerDataCapability;
import jp.amemaru.lostconnection.town.TownData;
import jp.amemaru.lostconnection.core.perf.Perf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * エンディングのスタッフロール（12月7日。その19の3の2。Phase 0-A 13章「個人の貢献記録とスタッフロール」・17章「スタッフロール：
 * 全プレイヤーの名前・称号・『その人らしい一行』（13章）、寄付者の銘板、NPC、制作者」「スタッフロールの後：リンク・コアの記録に一瞬だけ
 * 『∅』が浮かび、消える（伏線2）」・22章「エンディングのスタッフロールでは、名前と一緒に称号を表示する【確定】」）。
 *
 * <ul>
 *   <li>名前：分野ごとのCP（{@link ConnectionData} の人ごとの累計。いない人も）に名前が残っている人と、台帳にいる人。はじめて街で
 *       CP を得た順【補完】</li>
 *   <li>称号：その人が表示している称号（台帳の写し。表示していなければ、なし）。限定とユニークは太字</li>
 *   <li>その人らしい一行（13章）：その人がサーバーの中で一番上位にいる分野（同じなら戦闘以外の分野）を選び、文の型に数字を入れる。
 *       その分野の数が0なら、次に上位の分野。どの分野にもなければ【補完】の一行</li>
 *   <li>台帳（{@link Ledger}）：代表的な数（倒した魔物・ほかの人のために作った人と数・取引・起こした仲間・釣った魚と記憶魚・
 *       古代記録）と、表示している称号。入ったとき・出たとき・5分ごと・スタッフロールの前に、いる人の分を写す。ほかの人のための
 *       制作・修理・厳選は、そのときに相手を数える（{@link #helped}）</li>
 *   <li>寄付者の銘板：共同事業と露店の区画の寄付（同じ人は合計。多い順）</li>
 *   <li>NPC：物語の人々（主な人から。同じ名前はひとつ）と、リンク・コア・NULL</li>
 *   <li>制作者：データ {@code data/amemaru/amemaru/credits/creators.json}（運営がデータパックで書きかえられる）</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = AmemaruMod.MOD_ID)
public final class CreditsService {
    /** 制作者の一覧（データ）。 */
    public static final ResourceLocation CREATORS = AmemaruMod.id("amemaru/credits/creators.json");
    /** 台帳を写す間（tick。5分）。 */
    public static final int SNAPSHOT_TICKS = 6000;
    /**
     * 主な人（NPC の並びのはじめ）。12月21日：設計書（Phase 0-A 8章「補完したNPC」）の施設の担当（ベルタ・オーレリアン・ハーヴィ・
     * マルタ・フィン・ティナ）も、商店街の店の人より先に並べる。
     */
    static final List<String> MAIN_CAST = List.of("lilia", "gard", "doran", "serena", "ernesto", "noa", "marguerite", "bard", "pokka",
            "gisele", "petra", "yuno", "berta", "aurelian", "harvey", "marta", "fin", "tina");
    /** 同じ順位のとき、先に選ぶ分野（戦闘以外が先。0-A 13章「並んだら戦闘以外の分野を優先する」）。 */
    static final List<ConnectionCategory> PREFER = List.of(ConnectionCategory.PRODUCTION, ConnectionCategory.TRADE,
            ConnectionCategory.SOCIAL, ConnectionCategory.PLAY, ConnectionCategory.TOWN, ConnectionCategory.STORY, ConnectionCategory.COMBAT);

    private CreditsService() {
    }

    // ================================================================ 台帳

    /** 人ごとの代表的な数と、表示している称号（サーバーにひとつ）。 */
    public static final class Ledger extends SavedData {
        private static final String NAME = "amemaru_credits";
        private final Map<UUID, CompoundTag> people = new LinkedHashMap<>();

        public static Ledger get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(Ledger::load, Ledger::new, NAME);
        }

        /** その人の記録（なければ作る）。 */
        CompoundTag of(UUID who) {
            return people.computeIfAbsent(who, k -> new CompoundTag());
        }

        @Nullable
        public CompoundTag get(UUID who) {
            CompoundTag tag = people.get(who);
            return tag == null ? null : tag.copy();
        }

        public Collection<UUID> people() {
            return List.copyOf(people.keySet());
        }

        public void clear() {
            people.clear();
            setDirty();
        }

        /** 自動テスト：その人の記録を消す。 */
        public void forget(UUID who) {
            if (people.remove(who) != null) {
                setDirty();
            }
        }

        public static Ledger load(CompoundTag tag) {
            Ledger ledger = new Ledger();
            CompoundTag all = tag.getCompound("People");
            for (String key : all.getAllKeys()) {
                try {
                    ledger.people.put(UUID.fromString(key), all.getCompound(key).copy());
                } catch (IllegalArgumentException ignored) {
                    // 壊れた記録は飛ばす
                }
            }
            return ledger;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag all = new CompoundTag();
            people.forEach((who, t) -> all.put(who.toString(), t.copy()));
            tag.put("People", all);
            return tag;
        }
    }

    /** いる人の今の数と、表示している称号を、台帳に写す。 */
    public static void snapshot(ServerPlayer player) {
        PlayerData data = PlayerDataCapability.get(player).orElse(null);
        if (data == null) {
            return;
        }
        Ledger ledger = Ledger.get(player.server);
        CompoundTag tag = ledger.of(player.getUUID());
        tag.putString("name", player.getGameProfile().getName());
        tag.putLong("kills", data.getAdventure().totalKills());
        tag.putLong("trades", data.getGuild().counter(GuildCounters.TRADES));
        tag.putLong("revives", data.getReviveCount());
        FishingRecord fishing = data.getFishing();
        long memories = 0;
        for (Map.Entry<String, FishingRecord.Entry> e : fishing.dex().entrySet()) {
            FishDef def = FishDefs.get(ResourceLocation.tryParse(e.getKey()));
            if (def != null && def.isMemory()) {
                memories += e.getValue().count();
            }
        }
        tag.putLong("fish", fishing.total());
        tag.putLong("memories", memories);
        tag.putLong("records", data.getGuild().records().size());
        ResourceLocation shown = data.getGuild().displayedTitle();
        tag.putString("title", shown == null ? "" : shown.toString());
        ledger.setDirty();
    }

    /** ほかの人のための制作・修理・厳選（{@code crafter} が {@code recipient} のために）。作った数と、相手の人数を数える。 */
    public static void helped(MinecraftServer server, @Nullable UUID crafter, @Nullable UUID recipient) {
        if (crafter == null || recipient == null || crafter.equals(recipient)) {
            return;
        }
        Ledger ledger = Ledger.get(server);
        CompoundTag tag = ledger.of(crafter);
        tag.putLong("helped", tag.getLong("helped") + 1L);
        ListTag list = tag.getList("helpedFor", Tag.TAG_STRING);
        String id = recipient.toString();
        boolean known = false;
        for (Tag t : list) {
            if (id.equals(t.getAsString())) {
                known = true;
                break;
            }
        }
        if (!known) {
            list.add(StringTag.valueOf(id));
            tag.put("helpedFor", list);
        }
        ledger.setDirty();
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            snapshot(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            snapshot(player);
        }
    }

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
    private static final Perf.Key PERF_TICK = Perf.key(CreditsService.class);

    private static void onServerTickTimed(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().overworld().getGameTime() % SNAPSHOT_TICKS != 37) {
            return;
        }
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            snapshot(p);
        }
    }

    // ================================================================ その人らしい一行

    /** スタッフロールの一人分（名前・称号・その人らしい一行と、その分野）。 */
    public record Entry(UUID who, String name, String title, int titleColor, boolean titleBold, String line, String field) {
    }

    /** 代表的な数（分野ごと。数が0なら、その分野の一行は使わない）。 */
    static long[] numbers(MinecraftServer server, UUID who, @Nullable CompoundTag tag, Map<UUID, Long> donated) {
        CompoundTag t = tag == null ? new CompoundTag() : tag;
        return new long[]{
                t.getLong("kills"),
                t.getList("helpedFor", Tag.TAG_STRING).size(), t.getLong("helped"),
                t.getLong("trades"),
                t.getLong("revives"),
                t.getLong("fish"), t.getLong("memories"),
                donated.getOrDefault(who, 0L),
                t.getLong("records")
        };
    }

    /**
     * その人らしい一行の分野の並び（上位の順）。分野ごとの CP でのサーバーの中の順位（1が一番）を出し、順位の小さい順。同じなら
     * {@link #PREFER} の順（戦闘以外が先）。CP が0の分野は入れない。
     */
    public static List<ConnectionCategory> ranking(Map<UUID, long[]> all, UUID who) {
        long[] me = all.get(who);
        List<ConnectionCategory> out = new ArrayList<>();
        if (me == null) {
            return out;
        }
        Map<ConnectionCategory, Integer> ranks = new LinkedHashMap<>();
        for (ConnectionCategory c : PREFER) {
            long mine = me[c.ordinal()];
            if (mine <= 0) {
                continue;
            }
            int above = 0;
            for (long[] other : all.values()) {
                if (other[c.ordinal()] > mine) {
                    above++;
                }
            }
            ranks.put(c, above + 1);
            out.add(c);
        }
        out.sort((a, b) -> {
            int r = Integer.compare(ranks.get(a), ranks.get(b));
            return r != 0 ? r : Integer.compare(PREFER.indexOf(a), PREFER.indexOf(b));
        });
        return out;
    }

    /** 人ごとの分野別の CP（並びは {@link ConnectionCategory} の順）。 */
    static Map<UUID, long[]> table(Map<UUID, ConnectionData.Contributor> all) {
        Map<UUID, long[]> out = new LinkedHashMap<>();
        all.forEach((who, c) -> {
            long[] row = new long[ConnectionCategory.values().length];
            for (ConnectionCategory cat : ConnectionCategory.values()) {
                row[cat.ordinal()] = c.get(cat);
            }
            out.put(who, row);
        });
        return out;
    }

    /**
     * 分野の一行（数がなければ null）。{@code n}：倒した魔物・作ってあげた人・作った数・取引・起こした仲間・釣った魚・記憶魚・寄付・
     * 古代記録。
     */
    @Nullable
    public static String line(ConnectionCategory c, long[] n) {
        String key = "credits.amemaru.line." + c.key();
        return switch (c) {
            case COMBAT -> n[0] > 0 ? Component.translatable(key, n[0]).getString() : null;
            case PRODUCTION -> n[1] > 0 && n[2] > 0 ? Component.translatable(key, n[1], n[2]).getString() : null;
            case TRADE -> n[3] > 0 ? Component.translatable(key, n[3]).getString() : null;
            case SOCIAL -> n[4] > 0 ? Component.translatable(key, n[4]).getString() : null;
            // 記憶魚を釣っていなければ「〇〇匹の魚を釣り上げた」【補完】
            case PLAY -> n[5] <= 0 ? null : n[6] > 0 ? Component.translatable(key, n[5], n[6]).getString()
                    : Component.translatable(key + "_fish", n[5]).getString();
            case TOWN -> n[7] > 0 ? Component.translatable(key, n[7]).getString() : null;
            case STORY -> n[8] > 0 ? Component.translatable(key, n[8]).getString() : null;
        };
    }

    /** 寄付した額（共同事業と露店の区画。同じ人は合計）。 */
    static Map<UUID, Long> donations(MinecraftServer server) {
        Map<UUID, Long> out = new LinkedHashMap<>();
        for (TownData.Donor d : TownData.get(server).allDonors()) {
            out.merge(d.who(), d.amount(), Long::sum);
        }
        GuildState.get(server).stallDonors().forEach((who, amount) -> out.merge(who, amount, Long::sum));
        return out;
    }

    /** 名前の並び（はじめて街で CP を得た順。台帳だけにいる人は、そのあと）。 */
    public static List<Entry> roll(MinecraftServer server) {
        ConnectionData connection = ConnectionData.get(server);
        Map<UUID, ConnectionData.Contributor> all = connection.contributors();
        Map<UUID, long[]> cps = table(all);
        Ledger ledger = Ledger.get(server);
        Map<UUID, Long> donated = donations(server);
        Set<UUID> order = new LinkedHashSet<>(all.keySet());
        order.addAll(ledger.people());
        List<Entry> out = new ArrayList<>();
        for (UUID who : order) {
            CompoundTag tag = ledger.get(who);
            String name = tag != null && !tag.getString("name").isEmpty() ? tag.getString("name")
                    : all.containsKey(who) && !all.get(who).name().isEmpty() ? all.get(who).name() : connection.nameOf(who);
            if (name == null || name.isEmpty()) {
                continue;
            }
            long[] n = numbers(server, who, tag, donated);
            String line = null;
            String field = "";
            for (ConnectionCategory c : ranking(cps, who)) {
                line = line(c, n);
                if (line != null) {
                    field = c.key();
                    break;
                }
            }
            if (line == null) {
                line = Component.translatable("credits.amemaru.line.none").getString();
            }
            String title = "";
            int color = 0xFFFFFF;
            boolean bold = false;
            ResourceLocation titleId = tag == null ? null : ResourceLocation.tryParse(tag.getString("title"));
            TitleDef def = titleId == null ? null : TitleService.def(server, titleId);
            if (def != null) {
                title = "【" + def.name() + "】";
                color = def.color();
                bold = def.kind() == TitleDef.Kind.LIMITED || def.kind() == TitleDef.Kind.UNIQUE;
            }
            out.add(new Entry(who, name, title, color, bold, line, field));
        }
        return out;
    }

    // ================================================================ 送る

    /** スタッフロールの中身（見出し・冒険者・寄付者の銘板・NPC・制作者）。 */
    public static CompoundTag payload(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            snapshot(p);
        }
        CompoundTag tag = new CompoundTag();
        tag.putString("event", "credits");
        tag.putString("header", Component.translatable("credits.amemaru.header").getString());
        ListTag people = new ListTag();
        for (Entry e : roll(server)) {
            CompoundTag p = new CompoundTag();
            p.putString("name", e.name());
            p.putString("title", e.title());
            p.putInt("color", e.titleColor());
            p.putBoolean("bold", e.titleBold());
            p.putString("line", e.line());
            people.add(p);
        }
        tag.put("people", people);
        ListTag donors = new ListTag();
        Map<UUID, Long> donated = donations(server);
        List<Map.Entry<UUID, Long>> sorted = new ArrayList<>(donated.entrySet());
        sorted.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        for (Map.Entry<UUID, Long> e : sorted) {
            String name = donorName(server, e.getKey());
            if (name.isEmpty() || e.getValue() <= 0) {
                continue;
            }
            CompoundTag d = new CompoundTag();
            d.putString("name", name);
            d.putString("line", Component.translatable("credits.amemaru.donated", e.getValue()).getString());
            donors.add(d);
        }
        tag.put("donors", donors);
        tag.put("cast", cast());
        tag.put("creators", creators(server));
        return tag;
    }

    private static String donorName(MinecraftServer server, UUID who) {
        for (TownData.Donor d : TownData.get(server).allDonors()) {
            if (d.who().equals(who)) {
                return d.name();
            }
        }
        String stall = GuildState.get(server).stallDonorName(who);
        return stall == null ? "" : stall;
    }

    /** 物語の人々（主な人から。同じ名前はひとつ）と、リンク・コア・NULL。 */
    static ListTag cast() {
        ListTag out = new ListTag();
        Set<String> names = new HashSet<>();
        List<NpcDef> defs = new ArrayList<>();
        for (String id : MAIN_CAST) {
            NpcDef def = NpcDefs.get(AmemaruMod.id(id));
            if (def != null) {
                defs.add(def);
            }
        }
        List<NpcDef> rest = new ArrayList<>(NpcDefs.all().values());
        rest.sort((a, b) -> a.id().toString().compareTo(b.id().toString()));
        defs.addAll(rest);
        for (NpcDef def : defs) {
            if (!names.add(def.name())) {
                continue;
            }
            CompoundTag c = new CompoundTag();
            c.putString("name", def.name());
            c.putString("line", def.title());
            out.add(c);
        }
        for (String key : List.of("credits.amemaru.cast.core", "credits.amemaru.cast.null")) {
            CompoundTag c = new CompoundTag();
            c.putString("name", Component.translatable(key).getString());
            c.putString("line", "");
            out.add(c);
        }
        return out;
    }

    /** 制作者（データ。読めなければ、言葉の決まりの一行）。 */
    static ListTag creators(MinecraftServer server) {
        ListTag out = new ListTag();
        Optional<Resource> resource = server.getResourceManager().getResource(CREATORS);
        if (resource.isPresent()) {
            try (Reader reader = resource.get().openAsReader()) {
                JsonElement root = JsonParser.parseReader(reader);
                JsonArray lines = root.isJsonObject() && root.getAsJsonObject().has("lines")
                        ? root.getAsJsonObject().getAsJsonArray("lines") : new JsonArray();
                for (JsonElement e : lines) {
                    if (!e.isJsonObject()) {
                        continue;
                    }
                    JsonObject o = e.getAsJsonObject();
                    CompoundTag c = new CompoundTag();
                    c.putString("name", o.has("names") ? String.join("・", jsonStrings(o.getAsJsonArray("names"))) : "");
                    c.putString("line", o.has("role") ? o.get("role").getAsString() : "");
                    out.add(c);
                }
            } catch (Exception e) {
                AmemaruMod.LOGGER.warn("[amemaru] Could not read the credits creators ({})", e.toString());
            }
        }
        if (out.isEmpty()) {
            CompoundTag c = new CompoundTag();
            c.putString("name", Component.translatable("credits.amemaru.creators.default").getString());
            c.putString("line", "");
            out.add(c);
        }
        return out;
    }

    private static List<String> jsonStrings(JsonArray array) {
        List<String> out = new ArrayList<>();
        for (JsonElement e : array) {
            if (e.isJsonPrimitive()) {
                out.add(e.getAsString());
            }
        }
        return out;
    }

    /** スタッフロールを流す（いる人へ。{@code players} が空ならいる人すべて）。送った人数。 */
    public static int send(MinecraftServer server, Collection<ServerPlayer> players) {
        CompoundTag tag = payload(server);
        Collection<ServerPlayer> to = players.isEmpty() ? server.getPlayerList().getPlayers() : players;
        for (ServerPlayer p : to) {
            ModNetwork.sendTo(p, new FinaleS2C(tag));
        }
        AmemaruMod.LOGGER.info("[amemaru] Credits sent to {} players ({} names)", to.size(), tag.getList("people", Tag.TAG_COMPOUND).size());
        return to.size();
    }
}
