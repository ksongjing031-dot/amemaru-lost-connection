package jp.amemaru.lostconnection.client.screen;

import jp.amemaru.lostconnection.client.ClientGuildStash;
import jp.amemaru.lostconnection.client.ClientPlayerState;
import jp.amemaru.lostconnection.network.s2c.GuildStashS2C;
import jp.amemaru.lostconnection.party.GuildStashData;
import jp.amemaru.lostconnection.party.GuildStashMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * ギルドスタッシュの画面（12月22日）。個人倉庫の画面と同じ並び：上にページの札（1〜6）と「記録」、右上に「さがす」、
 * 枠の右に並べ替え・使っている枠・ページを増やす。「記録」では、枠と持ち物を隠して、出し入れの記録を大きく出す（ホイールで送る）。
 */
public class GuildStashScreen extends AbstractContainerScreen<GuildStashMenu> {
    private static final int TAB_Y = 19;
    private static final int TAB_W = 16;
    private static final int TAB_STEP = 17;
    private static final int SIDE_X = GuildStashMenu.GRID_X + 9 * 18 + 8;
    private static final int SIDE_W = StorageScreen.WIDTH - 8 - SIDE_X;
    private static final int LOG_TOP = GuildStashMenu.GRID_Y + 12;
    private static final int LOG_ROW = 11;
    private static final int SLOT_BG = 0xFF1B2238;
    private static final int SLOT_EDGE = 0xFF0A0E18;
    private static final int MATCH = 0xFFFFD36A;
    private static final int LOG_IN = 0x9CFFB0;
    private static final int LOG_OUT = 0xFFB08A;

    private EditBox search;
    private String query = "";
    private int builtPage = Integer.MIN_VALUE;
    private int builtPages = -1;
    private int builtVersion = -1;
    private int logScroll;
    private final List<Button> dynamic = new ArrayList<>();

    public GuildStashScreen(GuildStashMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = StorageScreen.WIDTH;
        imageHeight = GuildStashMenu.INVENTORY_Y + 58 + 18 + 7;
        titleLabelX = 8;
        titleLabelY = 6;
        inventoryLabelX = GuildStashMenu.INVENTORY_X;
        inventoryLabelY = GuildStashMenu.INVENTORY_Y - 11;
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

    private void rebuildButtons() {
        for (Button button : dynamic) {
            removeWidget(button);
        }
        dynamic.clear();
        builtPage = menu.page();
        builtPages = menu.pages();
        builtVersion = ClientGuildStash.version();

        int x = leftPos + 8;
        for (int i = 0; i < menu.pages(); i++) {
            int page = i;
            Button tab = add(new CrystalButton(x, topPos + TAB_Y, TAB_W, 14, Component.literal(Integer.toString(i + 1)),
                    b -> press(GuildStashMenu.BUTTON_PAGE + page)));
            tab.active = menu.page() != page;
            x += TAB_STEP;
        }
        Button log = add(new CrystalButton(x + 3, topPos + TAB_Y, 36, 14, Component.translatable("screen.amemaru.stash.log_tab"),
                b -> {
                    logScroll = 0;
                    press(GuildStashMenu.BUTTON_LOG);
                }));
        log.active = !menu.onLogPage();

        if (!menu.onLogPage()) {
            int sx = leftPos + SIDE_X;
            int y = topPos + GuildStashMenu.GRID_Y;
            add(new CrystalButton(sx, y, SIDE_W, 14, Component.translatable("screen.amemaru.storage.sort"), b -> press(GuildStashMenu.BUTTON_SORT)));
            long price = ClientGuildStash.nextPrice();
            if (price >= 0) {
                Button expand = add(new CrystalButton(sx, y + 47, SIDE_W, 14, Component.translatable("screen.amemaru.storage.expand_button"),
                        b -> press(GuildStashMenu.BUTTON_EXPAND)));
                expand.active = ClientPlayerState.get().knots() >= price;
            }
        }
    }

    private Button add(Button button) {
        dynamic.add(button);
        return addRenderableWidget(button);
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
        if (builtPage != menu.page() || builtPages != menu.pages() || builtVersion != ClientGuildStash.version()) {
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

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (menu.onLogPage()) {
            int lines = ClientGuildStash.log(menu.containerId).size();
            logScroll = Mth.clamp(logScroll - (int) Math.signum(delta) * 3, 0, Math.max(0, lines - logRows()));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private int logRows() {
        return (imageHeight - 8 - LOG_TOP) / LOG_ROW;
    }

    // ---------------------------------------------------------------- さがす

    private boolean matches(ItemStack stack) {
        if (query.isBlank() || stack.isEmpty()) {
            return false;
        }
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }

    private Set<Integer> matchedPages() {
        Set<Integer> pages = new TreeSet<>();
        if (query.isBlank()) {
            return pages;
        }
        List<ItemStack> items = ClientGuildStash.items(menu.containerId);
        for (int i = 0; i < items.size(); i++) {
            if (matches(items.get(i))) {
                pages.add(i / GuildStashData.PAGE_SIZE + 1);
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
        if (!menu.onLogPage() && menu.page() >= 0) {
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
            if (slot.index < GuildStashData.PAGE_SIZE && matches(slot.getItem())) {
                graphics.renderOutline(x, y, 18, 18, MATCH);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String name = ClientGuildStash.partyName();
        String head = name.isEmpty() ? title.getString() : Component.translatable("screen.amemaru.stash.title_named", name).getString();
        graphics.drawString(font, UiStyle.clip(font, head, imageWidth - 124), titleLabelX, titleLabelY, UiStyle.TEXT_HEADER, true);
        if (menu.onLogPage()) {
            renderLog(graphics);
            return;
        }
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, UiStyle.TEXT_DIM, true);
        int y = GuildStashMenu.GRID_Y;
        int used = 0;
        for (ItemStack stack : ClientGuildStash.items(menu.containerId)) {
            if (!stack.isEmpty()) {
                used++;
            }
        }
        graphics.drawString(font, Component.translatable("screen.amemaru.storage.used_head"), SIDE_X, y + 20, UiStyle.TEXT_DIM, true);
        graphics.drawString(font, Component.translatable("screen.amemaru.storage.used", used, menu.pages() * GuildStashData.PAGE_SIZE),
                SIDE_X, y + 31, UiStyle.TEXT, true);
        long price = ClientGuildStash.nextPrice();
        int hintY;
        if (price >= 0) {
            boolean enough = ClientPlayerState.get().knots() >= price;
            graphics.drawString(font, Component.translatable("screen.amemaru.storage.price", String.format(Locale.ROOT, "%,d", price)),
                    SIDE_X, y + 64, enough ? UiStyle.TEXT_GOLD : UiStyle.TEXT_DIM, true);
            hintY = y + 80;
        } else {
            int lines = UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.storage.max_pages",
                    ClientGuildStash.maxPages()).getString(), SIDE_X, y + 47, SIDE_W, UiStyle.TEXT_DIM, 3);
            hintY = y + 47 + lines * 10 + 6;
        }
        int hintLines = Math.max(1, (imageHeight - 6 - hintY) / 10);
        UiStyle.wrapped(graphics, font, Component.translatable("screen.amemaru.stash.hint").getString(), SIDE_X, hintY, SIDE_W,
                UiStyle.TEXT_DIM, hintLines);
        // さがした結果（札の右）
        if (!query.isBlank()) {
            Set<Integer> pages = matchedPages();
            String found;
            if (pages.isEmpty()) {
                found = Component.translatable("screen.amemaru.storage.search_none").getString();
            } else {
                List<String> names = new ArrayList<>();
                for (int page : pages) {
                    names.add(Integer.toString(page));
                }
                found = Component.translatable("screen.amemaru.storage.search_found", String.join("・", names)).getString();
            }
            int x = 8 + menu.pages() * TAB_STEP + 3 + 36 + 6;
            graphics.drawString(font, UiStyle.clip(font, found, imageWidth - 8 - x), x, TAB_Y + 3, MATCH, true);
        }
    }

    /** 出し入れの記録（新しい順）。 */
    private void renderLog(GuiGraphics graphics) {
        List<GuildStashS2C.Line> log = ClientGuildStash.log(menu.containerId);
        int x = GuildStashMenu.GRID_X;
        int width = imageWidth - 8 - x;
        graphics.drawString(font, Component.translatable("screen.amemaru.stash.log_head", GuildStashData.LOG_MAX), x,
                GuildStashMenu.GRID_Y, UiStyle.TEXT_HEADER, true);
        if (log.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.amemaru.stash.log_empty"), x, LOG_TOP, UiStyle.TEXT_DIM, true);
            return;
        }
        int rows = logRows();
        logScroll = Mth.clamp(logScroll, 0, Math.max(0, log.size() - rows));
        int y = LOG_TOP;
        for (int i = logScroll; i < Math.min(log.size(), logScroll + rows); i++) {
            GuildStashS2C.Line line = log.get(i);
            boolean in = line.delta() > 0;
            String text = Component.translatable(in ? "screen.amemaru.stash.log_in" : "screen.amemaru.stash.log_out", line.day(), line.name(),
                    line.item().getHoverName().getString(), Math.abs(line.delta())).getString();
            graphics.drawString(font, UiStyle.clip(font, text, width), x, y, in ? LOG_IN : LOG_OUT, true);
            y += LOG_ROW;
        }
        if (log.size() > rows) {
            String more = (logScroll + 1) + "–" + Math.min(log.size(), logScroll + rows) + "／" + log.size();
            graphics.drawString(font, more, imageWidth - 8 - font.width(more), GuildStashMenu.GRID_Y, UiStyle.TEXT_DIM, true);
        }
    }
}
