package jp.amemaru.lostconnection.party;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ギルドスタッシュ（12月22日のご指示「ギルドスタッシュ追加　パーティー共有のスタッシュを追加する」。ご回答：ギルドで開く・27枠から
 * 広げる）。パーティごとに1つ（パーティの番号で持つ。ワールドの {@code amemaru_guild_stash.dat}）。
 *
 * <ul>
 *   <li>ページ数（はじめは1ページ＝27枠。メンバーのだれでも、ノットで1ページずつ増やせる。{@link GuildStashService#expand}）</li>
 *   <li>中身（ページ数×27枠）</li>
 *   <li>出し入れの記録（だれが・何を・いくつ。新しい順に {@link #LOG_MAX} 件まで。画面の「記録」で見る）</li>
 *   <li>覚えているメンバー（パーティが見つからなくなったとき、品をだれに届けるか）</li>
 * </ul>
 */
public final class GuildStashData extends SavedData {
    private static final String NAME = "amemaru_guild_stash";
    /** 1ページの枠の数 */
    public static final int PAGE_SIZE = 27;
    /** 記録を何件まで残すか */
    public static final int LOG_MAX = 40;

    /** 出し入れの記録の1件（{@code delta} が正なら入れた、負なら出した。品は1個にして持つ） */
    public record LogEntry(int day, String name, ItemStack item, int delta) {
        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("day", day);
            tag.putString("name", name);
            tag.put("item", item.save(new CompoundTag()));
            tag.putInt("delta", delta);
            return tag;
        }

        @Nullable
        static LogEntry load(CompoundTag tag) {
            ItemStack item = ItemStack.of(tag.getCompound("item"));
            if (item.isEmpty() || tag.getInt("delta") == 0) {
                return null;
            }
            return new LogEntry(tag.getInt("day"), tag.getString("name"), item, tag.getInt("delta"));
        }
    }

    /** 1つのパーティのスタッシュ */
    public static final class Stash {
        private int pages = 1;
        private final List<ItemStack> items = new ArrayList<>();
        /** 記録（古い順） */
        private final List<LogEntry> log = new ArrayList<>();
        /** 覚えているメンバー（番号 → 名前。先頭がリーダー） */
        private final Map<UUID, String> members = new LinkedHashMap<>();
        /** 解散して、もう使えない */
        private boolean closed;

        Stash() {
            fill();
        }

        public int pages() {
            return pages;
        }

        public int capacity() {
            return pages * PAGE_SIZE;
        }

        public ItemStack get(int index) {
            return index >= 0 && index < items.size() && index < capacity() ? items.get(index) : ItemStack.EMPTY;
        }

        public void set(int index, ItemStack stack) {
            if (!closed && index >= 0 && index < capacity()) {
                fill();
                items.set(index, stack == null ? ItemStack.EMPTY : stack);
            }
        }

        /** 中身（ページ数×27枠。読むだけ） */
        public List<ItemStack> items() {
            return Collections.unmodifiableList(items.subList(0, Math.min(items.size(), capacity())));
        }

        /** 使っている枠の数 */
        public int used() {
            int used = 0;
            for (ItemStack stack : items()) {
                if (!stack.isEmpty()) {
                    used++;
                }
            }
            return used;
        }

        /** ページを1つ増やす（減らすことはない）。 */
        void addPage() {
            pages++;
            fill();
        }

        void setPages(int value) {
            pages = Math.max(1, Math.max(pages, value));
            fill();
        }

        private void fill() {
            while (items.size() < pages * PAGE_SIZE) {
                items.add(ItemStack.EMPTY);
            }
        }

        /** 記録（新しい順） */
        public List<LogEntry> log() {
            List<LogEntry> list = new ArrayList<>(log);
            Collections.reverse(list);
            return list;
        }

        void addLog(LogEntry entry) {
            log.add(entry);
            while (log.size() > LOG_MAX) {
                log.remove(0);
            }
        }

        public Map<UUID, String> members() {
            return Collections.unmodifiableMap(members);
        }

        void rememberMembers(Party party) {
            members.clear();
            members.put(party.leader(), party.name(party.leader()));
            for (UUID member : party.members()) {
                members.putIfAbsent(member, party.name(member));
            }
        }

        public boolean closed() {
            return closed;
        }

        /** 空でない品を取り出して、空にする（解散のとき）。 */
        List<ItemStack> takeAll() {
            List<ItemStack> out = new ArrayList<>();
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                if (!stack.isEmpty()) {
                    out.add(stack);
                }
                items.set(i, ItemStack.EMPTY);
            }
            return out;
        }

        void close() {
            closed = true;
        }
    }

    private final Map<UUID, Stash> stashes = new HashMap<>();

    public static GuildStashData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(GuildStashData::load, GuildStashData::new, NAME);
    }

    /** そのパーティのスタッシュ（なければ作る。1ページ）。 */
    public Stash stash(UUID party) {
        Stash stash = stashes.get(party);
        if (stash == null) {
            stash = new Stash();
            stashes.put(party, stash);
            setDirty();
        }
        return stash;
    }

    /** そのパーティのスタッシュ（なければ null。作らない）。 */
    @Nullable
    public Stash peek(UUID party) {
        return stashes.get(party);
    }

    /** スタッシュをなくす（解散のとき。もう使えないようにする）。 */
    @Nullable
    Stash remove(UUID party) {
        Stash stash = stashes.remove(party);
        if (stash != null) {
            stash.close();
            setDirty();
        }
        return stash;
    }

    Set<UUID> parties() {
        return Set.copyOf(stashes.keySet());
    }

    /** 自動テスト用：保存した形から読む。 */
    public static GuildStashData fromTag(CompoundTag tag) {
        return load(tag);
    }

    static GuildStashData load(CompoundTag tag) {
        GuildStashData data = new GuildStashData();
        ListTag list = tag.getList("stashes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.hasUUID("party")) {
                continue;
            }
            Stash stash = new Stash();
            stash.setPages(entry.getInt("pages"));
            ListTag items = entry.getList("items", Tag.TAG_COMPOUND);
            for (int j = 0; j < items.size(); j++) {
                CompoundTag item = items.getCompound(j);
                stash.set(item.getInt("Slot"), ItemStack.of(item));
            }
            ListTag log = entry.getList("log", Tag.TAG_COMPOUND);
            for (int j = 0; j < log.size(); j++) {
                LogEntry one = LogEntry.load(log.getCompound(j));
                if (one != null) {
                    stash.addLog(one);
                }
            }
            ListTag members = entry.getList("members", Tag.TAG_COMPOUND);
            for (int j = 0; j < members.size(); j++) {
                CompoundTag member = members.getCompound(j);
                if (member.hasUUID("id")) {
                    stash.members.put(member.getUUID("id"), member.getString("name"));
                }
            }
            data.stashes.put(entry.getUUID("party"), stash);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Stash> e : stashes.entrySet()) {
            Stash stash = e.getValue();
            CompoundTag entry = new CompoundTag();
            entry.putUUID("party", e.getKey());
            entry.putInt("pages", stash.pages);
            ListTag items = new ListTag();
            for (int i = 0; i < stash.items.size() && i < stash.capacity(); i++) {
                ItemStack stack = stash.items.get(i);
                if (!stack.isEmpty()) {
                    CompoundTag item = stack.save(new CompoundTag());
                    item.putInt("Slot", i);
                    items.add(item);
                }
            }
            entry.put("items", items);
            ListTag log = new ListTag();
            for (LogEntry one : stash.log) {
                log.add(one.save());
            }
            entry.put("log", log);
            ListTag members = new ListTag();
            for (Map.Entry<UUID, String> member : stash.members.entrySet()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("id", member.getKey());
                one.putString("name", member.getValue());
                members.add(one);
            }
            entry.put("members", members);
            list.add(entry);
        }
        tag.put("stashes", list);
        return tag;
    }
}
