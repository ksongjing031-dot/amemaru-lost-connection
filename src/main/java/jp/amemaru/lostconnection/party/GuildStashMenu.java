package jp.amemaru.lostconnection.party;

import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.s2c.GuildStashS2C;
import jp.amemaru.lostconnection.progression.ProgressionData;
import jp.amemaru.lostconnection.workshop.ModMenus;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ギルドスタッシュの画面の中身（12月22日。サーバーとクライアントで同じ形）：27枠（いま見ているページ）と持ち物。
 *
 * <p>ページの切り替え・並べ替え・ページを増やす・記録を見る、は画面のボタン（{@link #clickMenuButton}）でサーバーに頼む。
 * 品の出し入れは、ふつうの箱と同じく、サーバーが1つずつ確かめて行う。何人で開いても、同じ品の並びを見る。</p>
 */
public class GuildStashMenu extends AbstractContainerMenu {
    /** 記録のページ（枠を出さない） */
    public static final int LOG_PAGE = -1;

    /** ボタン：ページ（0〜19） */
    public static final int BUTTON_PAGE = 0;
    public static final int BUTTON_SORT = 40;
    public static final int BUTTON_EXPAND = 42;
    public static final int BUTTON_LOG = 44;

    /** 枠の場所（画面の中の座標。個人倉庫の画面と同じ並び） */
    public static final int GRID_X = 10;
    public static final int GRID_Y = 37;
    public static final int ROWS = GuildStashData.PAGE_SIZE / 9;
    public static final int INVENTORY_X = 10;
    public static final int INVENTORY_Y = GRID_Y + ROWS * 18 + 14;

    private static final int DATA_PAGES = 0;
    private static final int DATA_PAGE = 1;
    private static final int DATA_COUNT = 2;
    /** 出し入れを記録に書くまでの、動きのない時間（tick。品を手に持っている間は書かない） */
    private static final int LOG_QUIET_TICKS = 100;

    private final UUID party;
    private final Container view;
    private final ContainerData data;
    @Nullable
    private final GuildStashData stashData;
    @Nullable
    private final GuildStashData.Stash stash;
    @Nullable
    private final Player owner;
    /** サーバー：いま見ているページ（記録は {@link #LOG_PAGE}） */
    private int page;
    /** サーバー：一覧（さがす・記録）を送り直す */
    private boolean contentsDirty = true;
    /** サーバー：この画面で、まだ記録に書いていない出し入れ（品の種類 → 増えた数） */
    private final Map<String, Pending> pending = new LinkedHashMap<>();
    private long lastChange;

    private static final class Pending {
        final ItemStack sample;
        int delta;

        Pending(ItemStack sample) {
            this.sample = sample;
        }
    }

    /** サーバー側。 */
    public GuildStashMenu(int id, Inventory inventory, GuildStashData stashData, GuildStashData.Stash stash, UUID party, int page) {
        super(ModMenus.GUILD_STASH.get(), id);
        this.party = party;
        this.stashData = stashData;
        this.stash = stash;
        this.owner = inventory.player;
        this.page = page;
        this.view = new PageView();
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case DATA_PAGES -> stash.pages();
                    case DATA_PAGE -> GuildStashMenu.this.page;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
        addSlots(inventory);
        GuildStashService.opened(party, this);
    }

    /** クライアント側。 */
    private GuildStashMenu(int id, Inventory inventory, UUID party, int page) {
        super(ModMenus.GUILD_STASH.get(), id);
        this.party = party;
        this.stashData = null;
        this.stash = null;
        this.owner = null;
        this.page = page;
        this.view = new SimpleContainer(GuildStashData.PAGE_SIZE);
        this.data = new SimpleContainerData(DATA_COUNT);
        this.data.set(DATA_PAGE, page);
        addSlots(inventory);
    }

    public static GuildStashMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buf) {
        UUID party = buf.readUUID();
        int page = buf.readVarInt();
        return new GuildStashMenu(id, inventory, party, page);
    }

    private void addSlots(Inventory inventory) {
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new StashSlot(view, column + row * 9, GRID_X + column * 18, GRID_Y + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new InventorySlot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new InventorySlot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    // ---------------------------------------------------------------- 状態（画面が読む）

    public UUID party() {
        return party;
    }

    public int pages() {
        return data.get(DATA_PAGES);
    }

    public int page() {
        return data.get(DATA_PAGE);
    }

    public boolean onLogPage() {
        return page() == LOG_PAGE;
    }

    /** サーバー：中身か記録が変わった（ほかの人が動かした）。 */
    void markContentsChanged() {
        contentsDirty = true;
    }

    // ---------------------------------------------------------------- ボタン

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (stash == null || !(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        if (id >= BUTTON_PAGE && id < BUTTON_PAGE + 20) {
            if (id - BUTTON_PAGE < stash.pages()) {
                page = id - BUTTON_PAGE;
                changed(false);
                return true;
            }
            return false;
        }
        switch (id) {
            case BUTTON_SORT -> {
                if (!stash.closed()) {
                    GuildStashService.sort(stash);
                    changed(true);
                }
                return true;
            }
            case BUTTON_EXPAND -> {
                if (!stash.closed() && GuildStashService.expand(serverPlayer, stash, party) == GuildStashService.Result.OK) {
                    page = stash.pages() - 1;
                    changed(true);
                }
                return true;
            }
            case BUTTON_LOG -> {
                flushLog();
                page = LOG_PAGE;
                changed(false);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    /** 変わった。{@code shared} なら、同じパーティのほかの画面にも一覧を送り直す。 */
    private void changed(boolean shared) {
        if (stashData != null) {
            stashData.setDirty();
        }
        contentsDirty = true;
        if (shared) {
            GuildStashService.contentsChanged(party);
        }
        broadcastChanges();
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (owner != null && !pending.isEmpty() && getCarried().isEmpty()
                && owner.level().getGameTime() - lastChange >= LOG_QUIET_TICKS) {
            flushLog();
        }
        if (contentsDirty && stash != null && owner instanceof ServerPlayer serverPlayer
                && !(owner instanceof net.minecraftforge.common.util.FakePlayer)) {
            contentsDirty = false;
            Party current = PartyManager.get(serverPlayer.server).party(party);
            List<GuildStashS2C.Line> log = new ArrayList<>();
            for (GuildStashData.LogEntry entry : stash.log()) {
                log.add(new GuildStashS2C.Line(entry.day(), entry.name(), entry.item(), entry.delta()));
            }
            ModNetwork.sendTo(serverPlayer, new GuildStashS2C(containerId, new ArrayList<>(stash.items()),
                    GuildStashService.nextPrice(stash.pages()), GuildStashService.maxPages(),
                    current == null ? "" : current.partyName(), log));
        }
    }

    // ---------------------------------------------------------------- 出し入れの記録

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (stash == null) {
            super.clicked(slotId, button, clickType, player);
            return;
        }
        Map<String, Integer> before = counts();
        super.clicked(slotId, button, clickType, player);
        Map<String, Integer> after = counts();
        boolean moved = false;
        for (String key : union(before, after)) {
            int delta = after.getOrDefault(key, 0) - before.getOrDefault(key, 0);
            if (delta != 0) {
                Pending one = pending.get(key);
                if (one == null) {
                    one = new Pending(sample(key));
                    pending.put(key, one);
                }
                one.delta += delta;
                moved = true;
            }
        }
        if (moved) {
            lastChange = player.level().getGameTime();
            pending.values().removeIf(p -> p.delta == 0 || p.sample.isEmpty());
        }
    }

    /** 見本（品の種類ごとに、いま見つかる1個。出しきった品は、前に覚えた見本）。 */
    private final Map<String, ItemStack> samples = new HashMap<>();

    private ItemStack sample(String key) {
        ItemStack known = samples.get(key);
        return known == null ? ItemStack.EMPTY : known;
    }

    /** スタッシュの中の、品の種類ごとの数（見本も覚える）。 */
    private Map<String, Integer> counts() {
        Map<String, Integer> counts = new HashMap<>();
        if (stash == null) {
            return counts;
        }
        for (ItemStack stack : stash.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            String key = key(stack);
            counts.merge(key, stack.getCount(), Integer::sum);
            samples.computeIfAbsent(key, k -> stack.copyWithCount(1));
        }
        return counts;
    }

    private static java.util.Set<String> union(Map<String, Integer> a, Map<String, Integer> b) {
        java.util.Set<String> keys = new java.util.LinkedHashSet<>(a.keySet());
        keys.addAll(b.keySet());
        return keys;
    }

    static String key(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()) + (stack.getTag() == null ? "" : stack.getTag().toString());
    }

    /** まだ書いていない出し入れを、記録に書く。 */
    void flushLog() {
        if (stash == null || owner == null || pending.isEmpty()) {
            pending.clear();
            return;
        }
        String name = owner.getGameProfile().getName();
        int day = owner instanceof ServerPlayer serverPlayer ? ProgressionData.get(serverPlayer.server).day() : 0;
        boolean wrote = false;
        for (Pending one : pending.values()) {
            if (one.delta != 0 && !one.sample.isEmpty()) {
                stash.addLog(new GuildStashData.LogEntry(day, name, one.sample.copyWithCount(1), one.delta));
                wrote = true;
            }
        }
        pending.clear();
        if (wrote) {
            if (stashData != null) {
                stashData.setDirty();
            }
            GuildStashService.contentsChanged(party);
        }
    }

    // ---------------------------------------------------------------- 持ち物との出し入れ

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int stashEnd = GuildStashData.PAGE_SIZE;
        if (index < stashEnd) {
            if (!slot.mayPickup(player) || !moveItemStackTo(stack, stashEnd, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (onLogPage() || stash == null || stash.closed() || !moveItemStackTo(stack, 0, stashEnd, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (stash == null) {
            return true;
        }
        if (stash.closed()) {
            return false;
        }
        return player instanceof ServerPlayer serverPlayer && GuildStashService.canUse(serverPlayer, party);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (stash != null) {
            flushLog();
            GuildStashService.closed(party, this);
            if (stashData != null) {
                stashData.setDirty();
            }
        }
    }

    // ---------------------------------------------------------------- 枠

    /** スタッシュの枠：記録のページでは出さない。解散したスタッシュには置けない。 */
    private final class StashSlot extends Slot {
        StashSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !onLogPage() && (stash == null || !stash.closed());
        }

        @Override
        public boolean mayPickup(Player player) {
            return !onLogPage() && (stash == null || !stash.closed());
        }

        @Override
        public boolean isActive() {
            return !onLogPage();
        }
    }

    /** 持ち物の枠：記録のページでは隠す（記録を大きく出すため）。 */
    private final class InventorySlot extends Slot {
        InventorySlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean isActive() {
            return !onLogPage();
        }
    }

    /** サーバーの、いま見ているページ（スタッシュの27枠）。 */
    private final class PageView implements Container {
        private int index(int slot) {
            return Math.max(0, page) * GuildStashData.PAGE_SIZE + slot;
        }

        @Override
        public int getContainerSize() {
            return GuildStashData.PAGE_SIZE;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < getContainerSize(); i++) {
                if (!getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            if (stash == null || stash.closed() || page == LOG_PAGE) {
                return ItemStack.EMPTY;
            }
            return stash.get(index(slot));
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack split = stack.split(amount);
            if (stack.isEmpty()) {
                setItem(slot, ItemStack.EMPTY);
            } else {
                setChanged();
            }
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack stack = getItem(slot);
            setItem(slot, ItemStack.EMPTY);
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            if (stash == null || stash.closed() || page == LOG_PAGE) {
                return;
            }
            stash.set(index(slot), stack);
            setChanged();
        }

        @Override
        public void setChanged() {
            if (stashData != null) {
                stashData.setDirty();
            }
            GuildStashService.contentsChanged(party);
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }
}
