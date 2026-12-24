package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.ClientPlayerState;
import jp.amemaru.lostconnection.economy.ShopDef;
import jp.amemaru.lostconnection.network.ModNetwork;
import jp.amemaru.lostconnection.network.c2s.ShopActionC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * 店の画面（Phase 6。11月22日に決定：施設は右クリックでGUIを開いて使う）。カウンターの呼び鈴を右クリックで開く。
 *
 * <ul>
 *   <li>「買う」「売る」のタブ。品の行をクリックして選び、数（−10・−1・+1・+10・最大）を決めて「買う」「売る」</li>
 *   <li>「売る」は、持っている数を行に出す（名前を付けた品は売らない）</li>
 *   <li>値段・所持金・持ち物の空きは、サーバーで確かめる。結果は画面の下の行（とチャット）に出る</li>
 *   <li>12月14日の2回目【補完】：「売る」のタブには、持っている品だけを出す（雑貨屋が敵の落とす素材をすべて買い取るようになり、
 *       行が多くなったため）。塔の素材を買い取る店（雑貨屋）には「まとめて売る」（2回押すと、買い取る素材を全部売る）</li>
 * </ul>
 */
public class ShopScreen extends Screen {
    private static final int PANEL_WIDTH = 288;
    /** 画面の高さ（GUIの倍率2で、高さ480の窓（240）に収める） */
    private static final int PANEL_HEIGHT = 234;
    private static final int ROW = 20;
    private static final int PER_PAGE = 6;
    private static final int LIST_TOP = 46;
    /** 数の行（−10・−1・数・+1・+10・最大。右に合計） */
    private static final int COUNT_Y = PANEL_HEIGHT - 52;
    /** 「買う」「売る」と「閉じる」の行 */
    private static final int BUTTON_Y = PANEL_HEIGHT - 26;

    /** 「まとめて売る」を押してから、もう一度押すのを待つ時間（tick） */
    private static final int CONFIRM_TICKS = 100;

    private final BlockPos pos;
    private final ShopDef shop;
    /** 塔の素材を買い取る店か（「まとめて売る」を出す） */
    private final boolean canSellAll;
    private boolean selling;
    /** 選んだ品（店の定義の、元の番号。-1 は選んでいない） */
    private int selected = -1;
    /** いまのタブに出す品の、元の番号（「売る」は持っている品だけ） */
    private int[] rows = new int[0];
    private int ticks;
    /** 「まとめて売る」を1回押した時刻（-1 は押していない） */
    private int sellAllArmedAt = -1;
    private int page;
    private int count = 1;
    @Nullable
    private Component status;
    private boolean statusOk;

    private int left;
    private int top;
    @Nullable
    private Button buyTab;
    @Nullable
    private Button sellTab;
    @Nullable
    private Button actionButton;
    @Nullable
    private Button sellAllButton;
    @Nullable
    private Button prevButton;
    @Nullable
    private Button nextButton;

    public ShopScreen(BlockPos pos, ShopDef shop) {
        super(Component.literal(shop.name()));
        this.pos = pos;
        this.shop = shop;
        this.selling = shop.sells().isEmpty() && !shop.buys().isEmpty();
        boolean materials = false;
        for (ShopDef.Entry entry : shop.buys()) {
            materials |= item(entry) instanceof jp.amemaru.lostconnection.item.MaterialItem;
        }
        this.canSellAll = materials;
    }

    public BlockPos pos() {
        return pos;
    }

    /** サーバーからの結果（買えた・足りないなど）を、画面の下の行に出す。 */
    public void showResult(Component message, boolean ok) {
        status = message;
        statusOk = ok;
        refreshRows();
        clampCount();
    }

    @Override
    protected void init() {
        left = (width - PANEL_WIDTH) / 2;
        top = (height - PANEL_HEIGHT) / 2;
        buyTab = addRenderableWidget(new CrystalButton(left + 14, top + 27, 56, 14, Component.translatable("screen.amemaru.shop.buy_tab"),
                b -> switchTab(false)));
        sellTab = addRenderableWidget(new CrystalButton(left + 74, top + 27, 56, 14, Component.translatable("screen.amemaru.shop.sell_tab"),
                b -> switchTab(true)));

        int arrowsY = top + LIST_TOP + PER_PAGE * ROW + 1;
        prevButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 62, arrowsY, 20, 12, Component.literal("<"), b -> turn(-1)));
        nextButton = addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 36, arrowsY, 20, 12, Component.literal(">"), b -> turn(1)));

        int countY = top + COUNT_Y;
        addRenderableWidget(new CrystalButton(left + 14, countY, 20, 14, Component.literal("-10"), b -> addCount(-10)));
        addRenderableWidget(new CrystalButton(left + 36, countY, 20, 14, Component.literal("-1"), b -> addCount(-1)));
        addRenderableWidget(new CrystalButton(left + 90, countY, 20, 14, Component.literal("+1"), b -> addCount(1)));
        addRenderableWidget(new CrystalButton(left + 112, countY, 20, 14, Component.literal("+10"), b -> addCount(10)));
        addRenderableWidget(new CrystalButton(left + 134, countY, 32, 14, Component.translatable("screen.amemaru.shop.max"), b -> {
            count = maxCount();
            clampCount();
        }));

        int buttonY = top + BUTTON_Y;
        actionButton = addRenderableWidget(new CrystalButton(left + 14, buttonY, 56, 16, Component.translatable("screen.amemaru.shop.buy"),
                b -> act()));
        sellAllButton = addRenderableWidget(new CrystalButton(left + 74, buttonY, 70, 16,
                Component.translatable("screen.amemaru.shop.sell_all"), b -> sellAll()));
        sellAllButton.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.amemaru.shop.sell_all_tip")));
        refreshRows();
        addRenderableWidget(new CrystalButton(left + PANEL_WIDTH - 54, buttonY, 42, 16, Component.translatable("screen.amemaru.status.close"),
                b -> onClose()));
        updateButtons();
    }

    private List<ShopDef.Entry> entries() {
        return selling ? shop.buys() : shop.sells();
    }


    private void switchTab(boolean sell) {
        if (selling != sell) {
            selling = sell;
            selected = -1;
            page = 0;
            count = 1;
            status = null;
            sellAllArmedAt = -1;
        }
        refreshRows();
        updateButtons();
    }

    /** いまのタブに出す品を決め直す（「売る」は持っている品だけ。選んだ品を売り切ったら、選びなおし）。 */
    private void refreshRows() {
        List<ShopDef.Entry> list = entries();
        Inventory inventory = minecraft == null || minecraft.player == null ? null : minecraft.player.getInventory();
        int[] next = new int[list.size()];
        int n = 0;
        for (int i = 0; i < list.size(); i++) {
            if (!selling || inventory == null || owned(inventory, item(list.get(i))) > 0) {
                next[n++] = i;
            }
        }
        rows = java.util.Arrays.copyOf(next, n);
        if (selected >= 0 && java.util.Arrays.stream(rows).noneMatch(i -> i == selected)) {
            selected = -1;
            count = 1;
        }
        page = Mth.clamp(page, 0, pages() - 1);
    }

    private int pages() {
        return Math.max(1, (rows.length + PER_PAGE - 1) / PER_PAGE);
    }

    private void turn(int delta) {
        page = Mth.clamp(page + delta, 0, pages() - 1);
        updateButtons();
    }

    private void addCount(int delta) {
        count += delta;
        clampCount();
    }

    private void clampCount() {
        count = Mth.clamp(count, 1, Math.max(1, maxCount()));
        updateButtons();
    }

    @Nullable
    private ShopDef.Entry selectedEntry() {
        List<ShopDef.Entry> list = entries();
        return selected >= 0 && selected < list.size() ? list.get(selected) : null;
    }

    private static Item item(ShopDef.Entry entry) {
        Item item = ForgeRegistries.ITEMS.getValue(entry.item());
        return item == null ? Items.AIR : item;
    }

    /** 選んだ品で、いま買える・売れる数の上限。 */
    private int maxCount() {
        ShopDef.Entry entry = selectedEntry();
        if (entry == null || minecraft == null || minecraft.player == null) {
            return 1;
        }
        Item item = item(entry);
        Inventory inventory = minecraft.player.getInventory();
        if (selling) {
            return Math.min(owned(inventory, item), 64 * 36);
        }
        long price = Math.max(1L, entry.price());
        long affordable = ClientPlayerState.get().knots() / price;
        int room = room(inventory, new ItemStack(item));
        return (int) Math.max(0L, Math.min(Math.min(64L, affordable), room));
    }

    private static int owned(Inventory inventory, Item item) {
        int n = 0;
        for (ItemStack stack : inventory.items) {
            if (!stack.isEmpty() && stack.is(item) && !stack.hasCustomHoverName()) {
                n += stack.getCount();
            }
        }
        return n;
    }

    private static int room(Inventory inventory, ItemStack sample) {
        if (sample.isEmpty()) {
            return 0;
        }
        int room = 0;
        for (ItemStack stack : inventory.items) {
            if (stack.isEmpty()) {
                room += sample.getMaxStackSize();
            } else if (ItemStack.isSameItemSameTags(stack, sample)) {
                room += Math.max(0, stack.getMaxStackSize() - stack.getCount());
            }
        }
        return room;
    }

    private void act() {
        ShopDef.Entry entry = selectedEntry();
        if (entry == null || count < 1 || count > maxCount()) {
            return;
        }
        sellAllArmedAt = -1;
        ModNetwork.sendToServer(new ShopActionC2S(pos, shop.id(), selling, selected, count));
    }

    /** 「まとめて売る」：1回目は、売る数と受け取るノットを出して待つ。もう一度押すと売る（サーバーで確かめて売る）。 */
    private void sellAll() {
        if (sellAllArmedAt >= 0) {
            sellAllArmedAt = -1;
            ModNetwork.sendToServer(new ShopActionC2S(pos, shop.id(), true, ShopActionC2S.SELL_ALL, 0));
            updateButtons();
            return;
        }
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        Inventory inventory = minecraft.player.getInventory();
        java.util.Set<Item> done = new java.util.HashSet<>();
        int kinds = 0;
        int pieces = 0;
        long total = 0L;
        for (ShopDef.Entry entry : shop.buys()) {
            Item item = item(entry);
            int have = item instanceof jp.amemaru.lostconnection.item.MaterialItem && done.add(item) ? owned(inventory, item) : 0;
            if (have > 0) {
                kinds++;
                pieces += have;
                total += entry.price() * have;
            }
        }
        if (pieces == 0) {
            status = Component.translatable("message.amemaru.shop.nothing_to_sell_all");
            statusOk = false;
        } else {
            sellAllArmedAt = ticks;
            status = Component.translatable("screen.amemaru.shop.sell_all_confirm", kinds, pieces, knots(total));
            statusOk = true;
        }
        updateButtons();
    }

    private void updateButtons() {
        page = Mth.clamp(page, 0, pages() - 1);
        if (buyTab != null && sellTab != null) {
            buyTab.active = selling && !shop.sells().isEmpty();
            sellTab.active = !selling && !shop.buys().isEmpty();
        }
        if (actionButton != null) {
            actionButton.setMessage(Component.translatable(selling ? "screen.amemaru.shop.sell" : "screen.amemaru.shop.buy"));
            actionButton.active = selectedEntry() != null && maxCount() >= 1 && count <= maxCount();
        }
        if (sellAllButton != null) {
            sellAllButton.visible = selling && canSellAll;
            sellAllButton.active = rows.length > 0;
            sellAllButton.setMessage(Component.translatable(sellAllArmedAt >= 0 ? "screen.amemaru.shop.sell_all_sure"
                    : "screen.amemaru.shop.sell_all"));
        }
        if (prevButton != null && nextButton != null) {
            prevButton.visible = nextButton.visible = pages() > 1;
            prevButton.active = page > 0;
            nextButton.active = page < pages() - 1;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int y = top + LIST_TOP;
            for (int r = page * PER_PAGE; r < Math.min(rows.length, (page + 1) * PER_PAGE); r++) {
                int i = rows[r];
                if (mouseX >= left + 14 && mouseX < left + PANEL_WIDTH - 14 && mouseY >= y && mouseY < y + ROW - 2) {
                    if (selected != i) {
                        selected = i;
                        count = 1;
                    }
                    sellAllArmedAt = -1;
                    clampCount();
                    return true;
                }
                y += ROW;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void tick() {
        super.tick();
        ticks++;
        if (minecraft != null && minecraft.player != null
                && minecraft.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 12.0 * 12.0) {
            onClose();
            return;
        }
        if (sellAllArmedAt >= 0 && ticks - sellAllArmedAt > CONFIRM_TICKS) {
            sellAllArmedAt = -1;
            status = null;
        }
        refreshRows();
        updateButtons();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String knots(long value) {
        return String.format(Locale.ROOT, "%,d", value);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        UiStyle.panel(graphics, left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT);
        Component heading = shop.keeper().isBlank() ? title
                : Component.translatable("screen.amemaru.shop.title", shop.name(), shop.keeper());
        graphics.drawCenteredString(font, heading, width / 2, top + 7, UiStyle.TEXT_HEADER);
        UiStyle.divider(graphics, left + 12, left + PANEL_WIDTH - 12, top + 19);
        long balance = ClientPlayerState.get().knots();
        Component wallet = Component.translatable("screen.amemaru.transfer.balance", knots(balance));
        graphics.drawString(font, wallet, left + PANEL_WIDTH - 14 - font.width(wallet), top + 30, UiStyle.TEXT_GOLD, true);

        List<ShopDef.Entry> list = entries();
        Inventory inventory = minecraft == null || minecraft.player == null ? null : minecraft.player.getInventory();
        int y = top + LIST_TOP;
        ItemStack hovered = ItemStack.EMPTY;
        for (int r = page * PER_PAGE; r < Math.min(rows.length, (page + 1) * PER_PAGE); r++) {
            int i = rows[r];
            ShopDef.Entry entry = list.get(i);
            ItemStack stack = entry.stack(item(entry), 1);
            boolean chosen = i == selected;
            boolean hover = mouseX >= left + 14 && mouseX < left + PANEL_WIDTH - 14 && mouseY >= y && mouseY < y + ROW - 2;
            UiStyle.card(graphics, left + 14, y, left + PANEL_WIDTH - 14, y + ROW - 2, chosen ? 0xFFFFD36A : 0xFF8FD3FF, chosen || hover);
            graphics.renderItem(stack, left + 17, y + 1);
            // 1行目は名前、2行目は使い道（11月23日の直し：「どこで使うかわからない」品をなくす）
            Component use = jp.amemaru.lostconnection.client.ItemUseTooltips.use(stack);
            int nameY = use == null ? y + 5 : y + 1;
            // 12月24日：値段が長い（祈願の★5の買い取りなど、万の位）ときも、持っている数・名前と重ならないように、値段の左へ詰める
            String price = Component.translatable("screen.amemaru.shop.price", knots(entry.price())).getString();
            int priceX = left + PANEL_WIDTH - 20 - font.width(price);
            int nameWidth = 132;
            String have = null;
            int haveX = 0;
            if (selling && inventory != null) {
                have = Component.translatable("screen.amemaru.shop.have", owned(inventory, stack.getItem())).getString();
                haveX = Math.min(left + 176, priceX - 6 - font.width(have));
                nameWidth = Math.min(nameWidth, haveX - 4 - (left + 38));
            }
            graphics.drawString(font, UiStyle.clip(font, stack.getHoverName().getString(), Math.max(24, nameWidth)), left + 38, nameY,
                    chosen ? UiStyle.TEXT_GOLD : UiStyle.TEXT, true);
            if (use != null) {
                graphics.drawString(font, UiStyle.clip(font, use.getString(), 222), left + 38, y + 10, 0xFF9FD8C8, false);
            }
            if (have != null) {
                graphics.drawString(font, have, haveX, nameY, UiStyle.TEXT_DIM, true);
            }
            graphics.drawString(font, price, priceX, nameY,
                    !selling && entry.price() > balance ? UiStyle.TEXT_BAD : UiStyle.TEXT_GOLD, true);
            if (mouseX >= left + 16 && mouseX < left + 34 && mouseY >= y && mouseY < y + 18) {
                hovered = stack;
            }
            y += ROW;
        }
        if (rows.length == 0) {
            String empty = list.isEmpty() ? (selling ? "screen.amemaru.shop.no_buys" : "screen.amemaru.shop.no_sells")
                    : "screen.amemaru.shop.nothing_owned";
            graphics.drawString(font, Component.translatable(empty), left + 16, top + LIST_TOP + 4, UiStyle.TEXT_DIM, true);
        }

        int countY = top + COUNT_Y;
        graphics.drawCenteredString(font, "×" + count, left + 73, countY + 3, UiStyle.TEXT);
        // 下の行の説明（「まとめて売る」があるときは、その右）
        int hintX = sellAllButton != null && sellAllButton.visible ? left + 148 : left + 74;
        int hintWidth = left + PANEL_WIDTH - 58 - hintX;
        ShopDef.Entry entry = selectedEntry();
        if (entry != null) {
            long total = entry.price() * count;
            String totalText = Component.translatable(selling ? "screen.amemaru.shop.total_sell" : "screen.amemaru.shop.total_buy",
                    knots(total)).getString();
            graphics.drawString(font, totalText, left + PANEL_WIDTH - 14 - font.width(totalText), countY + 3,
                    !selling && total > balance ? UiStyle.TEXT_BAD : UiStyle.TEXT_GOLD, true);
            if (maxCount() < 1) {
                String why = Component.translatable(selling ? "screen.amemaru.shop.none_to_sell" : "screen.amemaru.shop.cannot_buy").getString();
                graphics.drawString(font, UiStyle.clip(font, why, hintWidth), hintX, top + BUTTON_Y + 4, UiStyle.TEXT_BAD, true);
            }
        } else if (rows.length > 0) {
            graphics.drawString(font, UiStyle.clip(font, Component.translatable("screen.amemaru.shop.pick").getString(), hintWidth),
                    hintX, top + BUTTON_Y + 4, UiStyle.TEXT_DIM, true);
        }
        if (status != null) {
            // 結果の行（ページの矢印の左）
            graphics.drawString(font, UiStyle.clip(font, status.getString(), PANEL_WIDTH - 92), left + 14, top + LIST_TOP + PER_PAGE * ROW + 4,
                    statusOk ? UiStyle.TEXT_GOOD : UiStyle.TEXT_BAD, true);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    /** 自動の写真用（12月24日）：「売る」のタブにして、いちばん上の品を選ぶ。 */
    public void ciSellFirst() {
        switchTab(true);
        if (rows.length > 0) {
            selected = rows[0];
            count = 1;
        }
        updateButtons();
    }
}
