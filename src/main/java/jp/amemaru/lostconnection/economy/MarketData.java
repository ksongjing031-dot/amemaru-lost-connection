package jp.amemaru.lostconnection.economy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * フリーマーケットの台帳（Phase 0-B 8章 MarketData「出品（出品者・品物・価格・期限）、品物ごとの取引の履歴と相場」。Phase 6）。
 * ワールドの data の {@code amemaru_market.dat}。
 *
 * <ul>
 *   <li>出品：番号・出品者・品物（数ごと）・1個の値段・出品した日・下がる日</li>
 *   <li>売上：売り手ごとの、まだ受け取っていない額（手数料を引いたあと）</li>
 *   <li>取引：品ごとの最近の取引（日・1個の値段・数）。相場の変動と「最近の取引価格」に使う</li>
 *   <li>相場：品ごとの倍率（相場の変動で動いた分。相場＝{@link MarketPrices} の基準価格×倍率）</li>
 *   <li>履歴：人ごとの最近の出品・売れた・買った・取り消し・受け取り</li>
 *   <li>露店：区画ごとの借りている人・店名・最後の日。寄付で区画が増えたか</li>
 *   <li>12月5日：品物との交換の出品（求める品と数）・交換で受け取る品（売り手ごと）・ほしい物（人ごとの品のID）</li>
 * </ul>
 */
public class MarketData extends SavedData {
    private static final String NAME = "amemaru_market";
    /** 品ごとに残す取引の数 */
    public static final int TRADES_PER_ITEM = 60;
    /** 人ごとに残す履歴の数 */
    public static final int HISTORY_PER_PLAYER = 40;
    /** ほしい物の数の上限（人ごと） */
    public static final int WISHES_PER_PLAYER = 60;

    /**
     * 交換で求める品（12月5日のご要望「品物との交換」【補完】）。品のIDと数（出品ぜんぶに対して）。求められるのは、ふつうの品
     * （素材・消耗品など。抽選や強化のある装備・アクセサリーは求められない）なので、IDと数だけで足りる。
     */
    public record Need(ResourceLocation item, int count) {
        public Item itemType() {
            Item type = BuiltInRegistries.ITEM.get(item);
            return type == null ? Items.AIR : type;
        }

        /** 見せるための品（数は1。数は {@link #count}）。 */
        public ItemStack icon() {
            return new ItemStack(itemType());
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putString("item", item.toString());
            tag.putInt("count", count);
            return tag;
        }

        @Nullable
        static Need load(CompoundTag tag) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("item"));
            int count = tag.getInt("count");
            return id == null || count <= 0 ? null : new Need(id, count);
        }
    }

    /** 出品 */
    public static final class Listing {
        public final long id;
        public final UUID seller;
        public String sellerName;
        public final ItemStack item;
        public final long unitPrice;
        public final int listedDay;
        /** この日の朝に下がる（0なら下げない） */
        public int expiresDay;
        public final long listedAt;
        /** 12月5日：品物との交換の出品なら、求める品（空ならノットで売る出品。そのとき unitPrice は1個の値段、交換なら0） */
        public final List<Need> barter;

        public Listing(long id, UUID seller, String sellerName, ItemStack item, long unitPrice, int listedDay, int expiresDay, long listedAt) {
            this(id, seller, sellerName, item, unitPrice, listedDay, expiresDay, listedAt, List.of());
        }

        public Listing(long id, UUID seller, String sellerName, ItemStack item, long unitPrice, int listedDay, int expiresDay, long listedAt,
                       List<Need> barter) {
            this.id = id;
            this.seller = seller;
            this.sellerName = sellerName;
            this.item = item;
            this.unitPrice = unitPrice;
            this.listedDay = listedDay;
            this.expiresDay = expiresDay;
            this.listedAt = listedAt;
            this.barter = List.copyOf(barter);
        }

        /** 品物との交換の出品か。 */
        public boolean isBarter() {
            return !barter.isEmpty();
        }

        public long total() {
            return Wallet.saturatedMultiply(unitPrice, item.getCount());
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("id", id);
            tag.putUUID("seller", seller);
            tag.putString("sellerName", sellerName);
            tag.put("item", item.save(new CompoundTag()));
            tag.putLong("unitPrice", unitPrice);
            tag.putInt("listedDay", listedDay);
            tag.putInt("expiresDay", expiresDay);
            tag.putLong("listedAt", listedAt);
            if (!barter.isEmpty()) {
                ListTag needs = new ListTag();
                for (Need need : barter) {
                    needs.add(need.save());
                }
                tag.put("barter", needs);
            }
            return tag;
        }

        static Listing load(CompoundTag tag) {
            List<Need> barter = new ArrayList<>();
            ListTag needs = tag.getList("barter", Tag.TAG_COMPOUND);
            for (int i = 0; i < needs.size(); i++) {
                Need need = Need.load(needs.getCompound(i));
                if (need != null) {
                    barter.add(need);
                }
            }
            return new Listing(tag.getLong("id"), tag.getUUID("seller"), tag.getString("sellerName"), ItemStack.of(tag.getCompound("item")),
                    tag.getLong("unitPrice"), tag.getInt("listedDay"), tag.getInt("expiresDay"), tag.getLong("listedAt"), barter);
        }
    }

    /** 1件の取引（base は、そのときの相場表の基準価格。相場の変動で、値段との比を見る） */
    public record Trade(int day, long unitPrice, int count, long base) {
    }

    /** 履歴の種類 */
    public enum Kind {
        LISTED, SOLD, BOUGHT, CANCELLED, EXPIRED, COLLECTED, RENTED,
        // 12月5日：品物との交換（交換で売れた・交換で買った・交換の品を受け取った。受け取りは amount に数）
        BARTER_SOLD, BARTER_BOUGHT, BARTER_COLLECTED
    }

    /** 履歴の1行（品は数ごと。受け取り・借りたときは空） */
    public record History(int day, Kind kind, ItemStack item, long amount, long fee, String other) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("day", day);
            tag.putString("kind", kind.name());
            if (!item.isEmpty()) {
                tag.put("item", item.save(new CompoundTag()));
            }
            tag.putLong("amount", amount);
            tag.putLong("fee", fee);
            tag.putString("other", other);
            return tag;
        }

        static History load(CompoundTag tag) {
            Kind kind;
            try {
                kind = Kind.valueOf(tag.getString("kind"));
            } catch (IllegalArgumentException e) {
                kind = Kind.LISTED;
            }
            return new History(tag.getInt("day"), kind, tag.contains("item") ? ItemStack.of(tag.getCompound("item")) : ItemStack.EMPTY,
                    tag.getLong("amount"), tag.getLong("fee"), tag.getString("other"));
        }
    }

    /** 借りている露店 */
    public static final class StallRent {
        public final UUID owner;
        public String ownerName;
        public String name;
        /** 借りている最後の日（この日まで） */
        public int lastDay;
        /** 管理者が店名を隠したか */
        public boolean hidden;
        /** 露店の画面を開いた人の数（来客） */
        public int visitors;

        public StallRent(UUID owner, String ownerName, String name, int lastDay) {
            this.owner = owner;
            this.ownerName = ownerName;
            this.name = name;
            this.lastDay = lastDay;
        }
    }

    private long nextId = 1;
    private final Map<Long, Listing> listings = new LinkedHashMap<>();
    private final Map<UUID, Long> proceeds = new HashMap<>();
    private final Map<String, Deque<Trade>> trades = new HashMap<>();
    /** 品ごとの相場の倍率（相場表の基準価格に対して。なければ1.0） */
    private final Map<String, Double> factors = new HashMap<>();
    private final Map<UUID, Deque<History>> history = new HashMap<>();
    private final Map<Integer, StallRent> stalls = new TreeMap<>();
    /** 12月5日：交換で売れたとき、売り手が受け取る品（売上と同じく、取引所の「売上と履歴」で受け取る） */
    private final Map<UUID, List<Need>> owed = new HashMap<>();
    /** 12月5日：ほしい物（人ごとの品のID。取引所の「ほしい物」で、その品の出品だけを見る） */
    private final Map<UUID, LinkedHashSet<String>> wishes = new HashMap<>();
    /** 寄付で露店の区画が20に増えたか */
    private boolean expanded;
    /** 1件でも取引が成立したか（称号「市場の開拓者」のため） */
    private boolean firstTradeDone;
    /** 最初の取引の売り手と買い手（Phase 0-A 22章の称号「市場の開拓者」。称号は Phase 6 の3番目で渡す） */
    @Nullable
    private UUID firstSeller;
    @Nullable
    private UUID firstBuyer;

    public static MarketData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(MarketData::load, MarketData::new, NAME);
    }

    // ---------------------------------------------------------------- 出品

    public Listing add(UUID seller, String sellerName, ItemStack item, long unitPrice, int day, int expiresDay, long now) {
        return add(seller, sellerName, item, unitPrice, day, expiresDay, now, List.of());
    }

    /** 出品を足す（barter が空でなければ、品物との交換の出品。そのとき unitPrice は0）。 */
    public Listing add(UUID seller, String sellerName, ItemStack item, long unitPrice, int day, int expiresDay, long now, List<Need> barter) {
        Listing listing = new Listing(nextId++, seller, sellerName, item.copy(), barter.isEmpty() ? unitPrice : 0L, day, expiresDay, now,
                barter);
        listings.put(listing.id, listing);
        setDirty();
        return listing;
    }

    @Nullable
    public Listing listing(long id) {
        return listings.get(id);
    }

    @Nullable
    public Listing remove(long id) {
        Listing removed = listings.remove(id);
        if (removed != null) {
            setDirty();
        }
        return removed;
    }

    public List<Listing> listings() {
        return new ArrayList<>(listings.values());
    }

    public List<Listing> listingsOf(UUID seller) {
        List<Listing> list = new ArrayList<>();
        for (Listing listing : listings.values()) {
            if (listing.seller.equals(seller)) {
                list.add(listing);
            }
        }
        return list;
    }

    public int countOf(UUID seller) {
        int n = 0;
        for (Listing listing : listings.values()) {
            if (listing.seller.equals(seller)) {
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- 売上

    public long proceeds(UUID seller) {
        return proceeds.getOrDefault(seller, 0L);
    }

    public void addProceeds(UUID seller, long amount) {
        if (amount > 0) {
            proceeds.merge(seller, amount, Wallet::saturatedAdd);
            setDirty();
        }
    }

    /** 売上を全部取り出す（取り出した額を返す）。 */
    public long takeProceeds(UUID seller) {
        Long amount = proceeds.remove(seller);
        if (amount != null) {
            setDirty();
        }
        return amount == null ? 0 : amount;
    }

    // ---------------------------------------------------------------- 交換で受け取る品（12月5日）

    /** 交換で受け取る品（品ごとにまとめた数）。 */
    public List<Need> owed(UUID seller) {
        List<Need> list = owed.get(seller);
        return list == null ? List.of() : List.copyOf(list);
    }

    public void addOwed(UUID seller, List<Need> needs) {
        if (needs.isEmpty()) {
            return;
        }
        List<Need> list = owed.computeIfAbsent(seller, k -> new ArrayList<>());
        for (Need need : needs) {
            boolean merged = false;
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).item().equals(need.item())) {
                    list.set(i, new Need(need.item(), (int) Math.min(Integer.MAX_VALUE, (long) list.get(i).count() + need.count())));
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                list.add(need);
            }
        }
        setDirty();
    }

    /** 受け取る品を置きかえる（受け取れなかった残り。空なら消す）。 */
    public void setOwed(UUID seller, List<Need> rest) {
        if (rest.isEmpty()) {
            owed.remove(seller);
        } else {
            owed.put(seller, new ArrayList<>(rest));
        }
        setDirty();
    }

    // ---------------------------------------------------------------- ほしい物（12月5日）

    /** ほしい物（足した順の品のID）。 */
    public List<String> wishes(UUID player) {
        LinkedHashSet<String> set = wishes.get(player);
        return set == null ? List.of() : List.copyOf(set);
    }

    /** ほしい物に足す・はずす。足したら true。上限を超えるときは、いちばん古いものをはずす。 */
    public boolean toggleWish(UUID player, String itemId) {
        LinkedHashSet<String> set = wishes.computeIfAbsent(player, k -> new LinkedHashSet<>());
        boolean added;
        if (set.remove(itemId)) {
            added = false;
        } else {
            set.add(itemId);
            while (set.size() > WISHES_PER_PLAYER) {
                set.remove(set.iterator().next());
            }
            added = true;
        }
        if (set.isEmpty()) {
            wishes.remove(player);
        }
        setDirty();
        return added;
    }

    /** まだ受け取られていない売上の合計（世界にあるノットの一部）。 */
    public long pendingProceeds() {
        long sum = 0;
        for (long amount : proceeds.values()) {
            sum = Wallet.saturatedAdd(sum, amount);
        }
        return sum;
    }

    // ---------------------------------------------------------------- 取引と相場

    public void recordTrade(String key, Trade trade) {
        Deque<Trade> deque = trades.computeIfAbsent(key, k -> new ArrayDeque<>());
        deque.addFirst(trade);
        while (deque.size() > TRADES_PER_ITEM) {
            deque.removeLast();
        }
        firstTradeDone = true;
        setDirty();
    }

    /** 新しい順の取引。 */
    public List<Trade> trades(String key) {
        Deque<Trade> deque = trades.get(key);
        return deque == null ? List.of() : new ArrayList<>(deque);
    }

    public Map<String, Deque<Trade>> allTrades() {
        return trades;
    }

    /** 相場の倍率（なければ1.0）。 */
    public double factor(String key) {
        return factors.getOrDefault(key, 1.0);
    }

    public void setFactor(String key, double value) {
        if (Math.abs(value - 1.0) < 1.0E-9) {
            factors.remove(key);
        } else {
            factors.put(key, value);
        }
        setDirty();
    }

    public Map<String, Double> factors() {
        return factors;
    }

    public boolean firstTradeDone() {
        return firstTradeDone;
    }

    /** 最初の取引の2人を控える（もう控えていれば何もしない）。 */
    public void markFirstTrade(UUID seller, UUID buyer) {
        if (firstSeller == null && firstBuyer == null) {
            firstSeller = seller;
            firstBuyer = buyer;
            setDirty();
        }
    }

    @Nullable
    public UUID firstSeller() {
        return firstSeller;
    }

    @Nullable
    public UUID firstBuyer() {
        return firstBuyer;
    }

    // ---------------------------------------------------------------- 履歴

    public void addHistory(UUID player, History line) {
        Deque<History> deque = history.computeIfAbsent(player, k -> new ArrayDeque<>());
        deque.addFirst(line);
        while (deque.size() > HISTORY_PER_PLAYER) {
            deque.removeLast();
        }
        setDirty();
    }

    /** 新しい順。 */
    public List<History> history(UUID player) {
        Deque<History> deque = history.get(player);
        return deque == null ? List.of() : new ArrayList<>(deque);
    }

    // ---------------------------------------------------------------- 露店

    @Nullable
    public StallRent stall(int num) {
        return stalls.get(num);
    }

    public Map<Integer, StallRent> stalls() {
        return stalls;
    }

    /** その人が借りている区画の番号（なければ0）。 */
    public int stallOf(UUID owner) {
        for (Map.Entry<Integer, StallRent> entry : stalls.entrySet()) {
            if (entry.getValue().owner.equals(owner)) {
                return entry.getKey();
            }
        }
        return 0;
    }

    public void setStall(int num, @Nullable StallRent rent) {
        if (rent == null) {
            stalls.remove(num);
        } else {
            stalls.put(num, rent);
        }
        setDirty();
    }

    public boolean expanded() {
        return expanded;
    }

    public void setExpanded(boolean value) {
        expanded = value;
        setDirty();
    }

    // ---------------------------------------------------------------- 保存

    public static MarketData fromTag(CompoundTag tag) {
        return load(tag);
    }

    static MarketData load(CompoundTag tag) {
        MarketData data = new MarketData();
        data.nextId = Math.max(1, tag.getLong("nextId"));
        ListTag list = tag.getList("listings", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Listing listing = Listing.load(list.getCompound(i));
            if (!listing.item.isEmpty()) {
                data.listings.put(listing.id, listing);
                data.nextId = Math.max(data.nextId, listing.id + 1);
            }
        }
        CompoundTag proceeds = tag.getCompound("proceeds");
        for (String key : proceeds.getAllKeys()) {
            try {
                data.proceeds.put(UUID.fromString(key), proceeds.getLong(key));
            } catch (IllegalArgumentException ignored) {
                // 読めない人の番号は飛ばす
            }
        }
        CompoundTag trades = tag.getCompound("trades");
        for (String key : trades.getAllKeys()) {
            ListTag entries = trades.getList(key, Tag.TAG_COMPOUND);
            Deque<Trade> deque = new ArrayDeque<>();
            for (int i = 0; i < entries.size(); i++) {
                CompoundTag t = entries.getCompound(i);
                deque.addLast(new Trade(t.getInt("day"), t.getLong("price"), Math.max(1, t.getInt("count")), t.getLong("base")));
            }
            data.trades.put(key, deque);
        }
        CompoundTag factors = tag.getCompound("factors");
        for (String key : factors.getAllKeys()) {
            data.factors.put(key, factors.getDouble(key));
        }
        CompoundTag history = tag.getCompound("history");
        for (String key : history.getAllKeys()) {
            try {
                UUID owner = UUID.fromString(key);
                ListTag entries = history.getList(key, Tag.TAG_COMPOUND);
                Deque<History> deque = new ArrayDeque<>();
                for (int i = 0; i < entries.size(); i++) {
                    deque.addLast(History.load(entries.getCompound(i)));
                }
                data.history.put(owner, deque);
            } catch (IllegalArgumentException ignored) {
                // 読めない人の番号は飛ばす
            }
        }
        ListTag stalls = tag.getList("stalls", Tag.TAG_COMPOUND);
        for (int i = 0; i < stalls.size(); i++) {
            CompoundTag s = stalls.getCompound(i);
            StallRent rent = new StallRent(s.getUUID("owner"), s.getString("ownerName"), s.getString("name"), s.getInt("lastDay"));
            rent.hidden = s.getBoolean("hidden");
            rent.visitors = s.getInt("visitors");
            data.stalls.put(s.getInt("num"), rent);
        }
        CompoundTag owedTag = tag.getCompound("owed");
        for (String key : owedTag.getAllKeys()) {
            try {
                UUID owner = UUID.fromString(key);
                ListTag entries = owedTag.getList(key, Tag.TAG_COMPOUND);
                List<Need> needs = new ArrayList<>();
                for (int i = 0; i < entries.size(); i++) {
                    Need need = Need.load(entries.getCompound(i));
                    if (need != null) {
                        needs.add(need);
                    }
                }
                if (!needs.isEmpty()) {
                    data.owed.put(owner, needs);
                }
            } catch (IllegalArgumentException ignored) {
                // 読めない人の番号は飛ばす
            }
        }
        CompoundTag wishTag = tag.getCompound("wishes");
        for (String key : wishTag.getAllKeys()) {
            try {
                UUID owner = UUID.fromString(key);
                ListTag entries = wishTag.getList(key, Tag.TAG_STRING);
                LinkedHashSet<String> set = new LinkedHashSet<>();
                for (int i = 0; i < entries.size(); i++) {
                    set.add(entries.getString(i));
                }
                if (!set.isEmpty()) {
                    data.wishes.put(owner, set);
                }
            } catch (IllegalArgumentException ignored) {
                // 読めない人の番号は飛ばす
            }
        }
        data.expanded = tag.getBoolean("expanded");
        data.firstTradeDone = tag.getBoolean("firstTradeDone");
        if (tag.hasUUID("firstSeller")) {
            data.firstSeller = tag.getUUID("firstSeller");
        }
        if (tag.hasUUID("firstBuyer")) {
            data.firstBuyer = tag.getUUID("firstBuyer");
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("nextId", nextId);
        ListTag list = new ListTag();
        for (Listing listing : listings.values()) {
            list.add(listing.save());
        }
        tag.put("listings", list);
        CompoundTag proceedsTag = new CompoundTag();
        for (Map.Entry<UUID, Long> entry : proceeds.entrySet()) {
            proceedsTag.putLong(entry.getKey().toString(), entry.getValue());
        }
        tag.put("proceeds", proceedsTag);
        CompoundTag tradesTag = new CompoundTag();
        for (Map.Entry<String, Deque<Trade>> entry : trades.entrySet()) {
            ListTag entries = new ListTag();
            for (Trade trade : entry.getValue()) {
                CompoundTag t = new CompoundTag();
                t.putInt("day", trade.day());
                t.putLong("price", trade.unitPrice());
                t.putInt("count", trade.count());
                t.putLong("base", trade.base());
                entries.add(t);
            }
            tradesTag.put(entry.getKey(), entries);
        }
        tag.put("trades", tradesTag);
        CompoundTag factorsTag = new CompoundTag();
        for (Map.Entry<String, Double> entry : factors.entrySet()) {
            factorsTag.putDouble(entry.getKey(), entry.getValue());
        }
        tag.put("factors", factorsTag);
        CompoundTag historyTag = new CompoundTag();
        for (Map.Entry<UUID, Deque<History>> entry : history.entrySet()) {
            ListTag entries = new ListTag();
            for (History line : entry.getValue()) {
                entries.add(line.save());
            }
            historyTag.put(entry.getKey().toString(), entries);
        }
        tag.put("history", historyTag);
        ListTag stallsTag = new ListTag();
        for (Map.Entry<Integer, StallRent> entry : stalls.entrySet()) {
            CompoundTag s = new CompoundTag();
            s.putInt("num", entry.getKey());
            s.putUUID("owner", entry.getValue().owner);
            s.putString("ownerName", entry.getValue().ownerName);
            s.putString("name", entry.getValue().name);
            s.putInt("lastDay", entry.getValue().lastDay);
            s.putBoolean("hidden", entry.getValue().hidden);
            s.putInt("visitors", entry.getValue().visitors);
            stallsTag.add(s);
        }
        tag.put("stalls", stallsTag);
        CompoundTag owedTag = new CompoundTag();
        for (Map.Entry<UUID, List<Need>> entry : owed.entrySet()) {
            ListTag entries = new ListTag();
            for (Need need : entry.getValue()) {
                entries.add(need.save());
            }
            owedTag.put(entry.getKey().toString(), entries);
        }
        tag.put("owed", owedTag);
        CompoundTag wishTag = new CompoundTag();
        for (Map.Entry<UUID, LinkedHashSet<String>> entry : wishes.entrySet()) {
            ListTag entries = new ListTag();
            for (String id : entry.getValue()) {
                entries.add(net.minecraft.nbt.StringTag.valueOf(id));
            }
            wishTag.put(entry.getKey().toString(), entries);
        }
        tag.put("wishes", wishTag);
        tag.putBoolean("expanded", expanded);
        tag.putBoolean("firstTradeDone", firstTradeDone);
        if (firstSeller != null) {
            tag.putUUID("firstSeller", firstSeller);
        }
        if (firstBuyer != null) {
            tag.putUUID("firstBuyer", firstBuyer);
        }
        return tag;
    }
}
