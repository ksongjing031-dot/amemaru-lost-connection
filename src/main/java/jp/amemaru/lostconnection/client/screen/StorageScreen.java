package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.ClientPlayerState;
import jp.amemaru.lostconnection.client.ClientStorage;
import jp.amemaru.lostconnection.economy.StorageData;
import jp.amemaru.lostconnection.economy.StorageMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * 個人倉庫の画面（Phase 6）。上にページの札（1〜10）と「契約」、右上に「さがす」。
 *
 * <p>12月22日：1ページを54枠（6段）にしたので、画面は横に広げ、ボタン（並べ替え・受け取り箱・ページを増やす）は枠の右に縦に並べる
 * （高さを240に収め、小さい画面でもはみ出さないように）。契約していない人には、契約の案内を出す。</p>
 */
public class StorageScreen extends AbstractContainerScreen<StorageMenu> {
    /** 画面の大きさ（ギルドスタッシュの画面も同じ） */
    public static final int WIDTH = 276;
    public static final int HEIGHT = 240;
    private static final int TAB_Y = 19;
    /** ページの札の幅と間隔 */
    private static final int TAB_W = 16;
    private static final int TAB_STEP = 17;
    /** 枠の右の、ボタンの列 */
    private static final int SIDE_X = StorageMenu.GRID_X + 9 * 18 + 8;
    private static final int SIDE_W = WIDTH - 8 - SIDE_X;
    private static final int SLOT_BG = 0xFF1B2238;
    private static final int SLOT_EDGE = 0xFF0A0E18;
    private static final int MATCH = 0xFFFFD36A;

    private EditBox search;
    private String query = "";
    private int builtPage = Integer.MIN_VALUE;
    private int builtPages = -1;
    private int builtVersion = -1;
    private int builtReceived = -1;
    private final List<Button> dynamic = new ArrayList<>();

    public StorageScreen(StorageMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        titleLabelX = 8;
        titleLabelY = 6;
        inventoryLabelX = StorageMenu.INVENTORY_X;
        inventoryLabelY = StorageMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + imageWidth - 108, topPos + 4, 100, 12, Component.translatable("screen.amemaru.storage.search"));
        search.setMaxLength(32);
        search.setValue(query);
        search.setResponder(text -> query = text);
        addRenderableWidget(search);
        builtPage = Integer.MIN_VALUE;
        rebuildButtons();
    }

    /** ページ・ページ数・中身が変わったら、札とボタンを作り直す。 */
    private void rebuildButtons() {
        for (Button button : dynamic) {
            removeWidget(button);
        }
        dynamic.clear();
        builtPage = menu.page();
        builtPages = menu.pages();
        builtVersion = ClientStorage.version();
        builtReceived = menu.receivedCount();

        // ページの札と「契約」
        int x = leftPos + 8;
        for (int i = 0; i < menu.pages(); i++) {
            int page = i;
            Button tab = add(new CrystalButton(x, topPos + TAB_Y, TAB_W, 14, Component.literal(Integer.toString(i + 1)),
                    b -> press(StorageMenu.BUTTON_PAGE + page)));
            tab.active = menu.page() != page;
            x += TAB_STEP;
        }
        Button info = add(new CrystalButton(x + (menu.pages() > 0 ? 3 : 0), topPos + TAB_Y, 36, 14,
                Component.translatable("screen.amemaru.storage.contract_tab"), b -> press(StorageMenu.BUTTON_CONTRACT_INFO)));
        info.active = !menu.onContractPage();

        // 枠の右のボタン
        int sx = leftPos + SIDE_X;
        int y = topPos + StorageMenu.GRID_Y;
        long price = ClientStorage.nextPrice();
        long knots = ClientPlayerState.get().knots();
        if (menu.onStoragePage()) {
            add(new CrystalButton(sx, y, SIDE_W, 14, Component.translatable("screen.amemaru.storage.sort"), b -> press(StorageMenu.BUTTON_SORT)));
            addReceiveButton(sx, y + 18);
            if (price >= 0) {
                Button expand = add(new CrystalButton(sx, y + 66, SIDE_W, 14, Component.translatable("screen.amemaru.storage.expand_button"),
                        b -> press(StorageMenu.BUTTON_EXPAND)));
                expand.active = knots >= price;
            }
        } else if (menu.onReceivePage()) {
            Button takeAll = add(new CrystalButton(sx, y, SIDE_W, 14, Component.translatable("screen.amemaru.storage.take_all"),
                    b -> press(StorageMenu.BUTTON_TAKE_ALL)));
            takeAll.active = menu.receivedCount() > 0;
            int receivePages = receivePages();
            if (receivePages > 1) {
                int current = menu.page() - StorageMenu.RECEIVE_PAGE_BASE;
                Button prev = add(new CrystalButton(sx, y + 18, 20, 14, Component.literal("<"),
                        b -> press(StorageMenu.BUTTON_RECEIVE + current - 1)));
                Button next = add(new CrystalButton(sx + SIDE_W - 20, y + 18, 20, 14, Component.literal(">"),
                        b -> press(StorageMenu.BUTTON_RECEIVE + current + 1)));
                prev.active = current > 0;
                next.active = current < receivePages - 1;
            }
        } else {
            // 契約の案内：契約する・ページを増やす
            if (menu.pages() == 0) {
                Button contract = add(new CrystalButton(sx, y, SIDE_W, 14, Component.translatable("screen.amemaru.storage.contract_button"),
                        b -> press(StorageMenu.BUTTON_CONTRACT)));
                contract.active = price >= 0 && knots >= price;
            } else if (price >= 0) {
                Button expand = add(new CrystalButton(sx, y, SIDE_W, 14, Component.translatable("screen.amemaru.storage.expand_button"),
                        b -> press(StorageMenu.BUTTON_EXPAND)));
                expand.active = knots >= price;
            }
            addReceiveButton(sx, y + 40);
        }
    }

    private void addReceiveButton(int x, int y) {
        Button receive = add(new CrystalButton(x, y, SIDE_W, 14,
                Component.translatable("screen.amemaru.storage.receive_tab", menu.receivedCount()),
                b -> press(StorageMenu.BUTTON_RECEIVE)));
        receive.active = !menu.onReceivePage();
    }

    private Button add(Button button) {
        dynamic.add(button);
        return addRenderableWidget(button);
    }

    private int receivePages() {
        int size = ClientStorage.received(menu.containerId).size();
        return Math.max(1, Math.min(StorageMenu.RECEIVE_PAGES, (size + StorageData.PAGE_SIZE - 1) / StorageData.PAGE_SIZE));
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null && minecraft.player != null) {
            menu.clickMenuButton(minecraft.player, id);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (search != null) {
            search.tick();
        }
        if (builtPage != menu.page() || builtPages != menu.pages() || builtVersion != ClientStorage.version()
                || builtReceived != menu.receivedCount()) {
            rebuildButtons();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 && minecraft != null && minecraft.player != null) {
            minecraft.player.closeContainer();
            return true;
        }
        if (search != null && search.isFocused()) {
            return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput() || true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // ---------------------------------------------------------------- さがす

    private boolean matches(ItemStack stack) {
        if (query.isBlank() || stack.isEmpty()) {
            return false;
        }
        String q = query.toLowerCase(Locale.ROOT);
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q);
    }

    /** 見つかったページ（1から。受け取り箱は0）。 */
    private Set<Integer> matchedPages() {
        Set<Integer> pages = new TreeSet<>();
        if (query.isBlank()) {
            return pages;
        }
        List<ItemStack> items = ClientStorage.items(menu.containerId);
        for (int i = 0; i < items.size(); i++) {
            if (matches(items.get(i))) {
                pages.add(i / StorageData.PAGE_SIZE + 1);
            }
        }
        for (ItemStack stack : ClientStorage.received(menu.containerId)) {
            if (matches(stack)) {
                pages.add(0);
                break;
            }
        }
        return pages;
    }

    // ---------------------------------------------------------------- 描画

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        UiStyle.panel(graphics, leftPos, topPos, leftPos + imageWidth, topPos + imageHeight);
        UiStyle.divider(graphics, leftPos + 8, leftPos + imageWidth - 8, topPos + 17);
        // 選んでいる札の下に金の線
        if (menu.onStoragePage()) {
            int tabX = leftPos + 8 + menu.page() * TAB_STEP;
            graphics.fill(tabX, topPos + TAB_Y + 15, tabX + TAB_W, topPos + TAB_Y + 16, MATCH);
        }
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) {
                continue;
            }
            int x = leftPos + slot.x - 1;
            int y = topPos + slot.y - 1;
            graphics.fill(x, y, x + 18, y + 18, SLOT_EDGE);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
            if (slot.index < StorageData.PAGE_SIZE && matches(slot.getItem())) {
                graphics.renderOutline(x, y, 18, 18, MATCH);
            }
        }
        if (menu.onContractPage()) {
            renderContract(graphics);
        }
    }

    private void renderContract(GuiGraphics graphics) {
        int x = leftPos + StorageMenu.GRID_X + 2;
        int y = topPos + StorageMenu.GRID_Y + 3;
        int width = SIDE_X - StorageMenu.GRID_X - 12;
        String head;
        if (menu.pages() == 0) {
            head = Component.translatable("screen.amemaru.storage.contract_head").getString();
        } else {
            head = Component.translatable("screen.amemaru.storage.contract_now", menu.pages(), menu.pages() * StorageData.PAGE_SIZE,
                    ClientStorage.maxPages(), ClientStorage.maxPages() * StorageData.PAGE_SIZE).getString();
        }
        y += UiStyle.wrapped(graphics, font, head, x, y, width, UiStyle.TEXT, 4) * 10 + 4;
        UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.storage.contract_body").getString(), x, y, width,
                UiStyle.TEXT_DIM, 6);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, UiStyle.TEXT_HEADER, true);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, UiStyle.TEXT_DIM, true);
        int y = StorageMenu.GRID_Y;
        long price = ClientStorage.nextPrice();
        if (menu.onStoragePage()) {
            int used = 0;
            List<ItemStack> items = ClientStorage.items(menu.containerId);
            for (ItemStack stack : items) {
                if (!stack.isEmpty()) {
                    used++;
                }
            }
            graphics.drawString(font, Component.translatable("screen.amemaru.storage.used_head"), SIDE_X, y + 38, UiStyle.TEXT_DIM, true);
            graphics.drawString(font, Component.translatable("screen.amemaru.storage.used", used, menu.pages() * StorageData.PAGE_SIZE),
                    SIDE_X, y + 49, UiStyle.TEXT, true);
            drawPrice(graphics, price, y + 84, y + 66);
        } else if (menu.onReceivePage()) {
            int receivePages = receivePages();
            if (receivePages > 1) {
                String pageText = (menu.page() - StorageMenu.RECEIVE_PAGE_BASE + 1) + "／" + receivePages;
                graphics.drawString(font, pageText, SIDE_X + (SIDE_W - font.width(pageText)) / 2, y + 21, UiStyle.TEXT, true);
            }
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.storage.receive_hint").getString(), SIDE_X, y + 40, SIDE_W,
                    UiStyle.TEXT_DIM, 6);
        } else {
            drawPrice(graphics, price, y + 18, y);
        }
        Set<Integer> pages = matchedPages();
        if (!query.isBlank()) {
            String found;
            if (pages.isEmpty()) {
                found = Component.translatable("screen.amemaru.storage.search_none").getString();
            } else {
                List<String> names = new ArrayList<>();
                for (int page : pages) {
                    names.add(page == 0 ? Component.translatable("screen.amemaru.storage.search_receive").getString() : Integer.toString(page));
                }
                found = Component.translatable("screen.amemaru.storage.search_found", String.join("・", names)).getString();
            }
            UiStyle.wrapped(graphics, font, found, SIDE_X, StorageMenu.INVENTORY_Y, SIDE_W, MATCH, 5);
        }
    }

    /** ページを増やす（契約する）値段。上限なら、そう書く。 */
    private void drawPrice(GuiGraphics graphics, long price, int priceY, int maxY) {
        if (price >= 0) {
            boolean enough = ClientPlayerState.get().knots() >= price;
            graphics.drawString(font, Component.translatable("screen.amemaru.storage.price", String.format(Locale.ROOT, "%,d", price)),
                    SIDE_X, priceY, enough ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM, true);
        } else if (menu.pages() > 0) {
            UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.storage.max_pages", ClientStorage.maxPages()).getString(),
                    SIDE_X, maxY, SIDE_W, UiStyle.TEXT_DIM, 3);
        }
    }
}
